package com.screenprojectorai

import android.content.ContentResolver
import android.net.Uri
import fi.iki.elonen.NanoHTTPD
import java.io.InputStream

class LocalMediaServer(
    private val resolver: ContentResolver,
    private val mediaUri: Uri,
    private val contentType: String
) : NanoHTTPD("0.0.0.0", 8765) {

    override fun serve(session: IHTTPSession): Response {
        if (session.method != Method.GET && session.method != Method.HEAD) {
            return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, MIME_PLAINTEXT, "Method not allowed")
        }
        val descriptor = try {
            resolver.openAssetFileDescriptor(mediaUri, "r")
        } catch (_: Exception) {
            null
        } ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Media unavailable")

        val total = descriptor.length
        if (total <= 0L) {
            descriptor.close()
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, MIME_PLAINTEXT, "File size unavailable")
        }

        val range = session.headers["range"]
        var start = 0L
        var end = total - 1
        var status = Response.Status.OK
        if (range != null && range.startsWith("bytes=")) {
            val parts = range.removePrefix("bytes=").split("-", limit = 2)
            start = parts[0].toLongOrNull() ?: 0L
            end = parts.getOrNull(1)?.toLongOrNull() ?: (total - 1)
            if (start < 0 || start >= total || end < start) {
                descriptor.close()
                return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, MIME_PLAINTEXT, "Invalid range")
            }
            end = minOf(end, total - 1)
            status = Response.Status.PARTIAL_CONTENT
        }

        val length = end - start + 1
        val stream: InputStream = descriptor.createInputStream()
        var remaining = start
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped <= 0) break
            remaining -= skipped
        }
        val response = newFixedLengthResponse(status, contentType, if (session.method == Method.HEAD) null else stream, if (session.method == Method.HEAD) 0 else length)
        response.addHeader("Accept-Ranges", "bytes")
        response.addHeader("Cache-Control", "no-store")
        if (status == Response.Status.PARTIAL_CONTENT) {
            response.addHeader("Content-Range", "bytes $start-$end/$total")
        }
        return response
    }
}
