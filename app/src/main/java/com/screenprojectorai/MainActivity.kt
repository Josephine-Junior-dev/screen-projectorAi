package com.screenprojectorai

import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.setPadding
import androidx.fragment.app.FragmentActivity
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.MediaRouteButtonFactory
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.mediarouter.app.MediaRouteButton
import com.google.ar.core.ArCoreApk
import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.Executors

@UnstableApi
class MainActivity : FragmentActivity() {
    private var player: CastPlayer? = null
    private var mediaServer: LocalMediaServer? = null
    private lateinit var playerView: PlayerView
    private lateinit var photoView: ImageView
    private lateinit var status: TextView
    private lateinit var dlna: DlnaController
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeMediaUri: Uri? = null
    private var activeMime: String = "video/mp4"
    private var selectedDlna: DlnaDevice? = null

    private val pickVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { keepPermission(it); activeMediaUri = it; activeMime = contentResolver.getType(it) ?: "video/*"; playMedia(it, "video") }
    }
    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { keepPermission(it); activeMediaUri = it; activeMime = contentResolver.getType(it) ?: "audio/*"; playMedia(it, "audio") }
    }
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            keepPermission(it); activeMediaUri = it; activeMime = contentResolver.getType(it) ?: "image/jpeg"
            photoView.setImageURI(it); photoView.visibility = View.VISIBLE; playerView.visibility = View.GONE
            status.text = "PHOTO READY. Choose Cast or Find DLNA TVs to send it to a compatible display."
            startMediaServer(it, activeMime)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dlna = DlnaController(this)
        window.statusBarColor = android.graphics.Color.rgb(7, 17, 29)
        window.navigationBarColor = android.graphics.Color.rgb(7, 17, 29)
        val exo = ExoPlayer.Builder(this).build()
        player = CastPlayer.Builder(this).setLocalPlayer(exo).build()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16)
            setBackgroundColor(android.graphics.Color.rgb(7, 17, 29))
        }
        val title = TextView(this).apply {
            text = "SCREEN PROJECTOR AI"
            textSize = 22f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        val subtitle = TextView(this).apply {
            text = "WIRELESS DISPLAY • VIDEO • PHOTOS • MUSIC"
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(70, 210, 185))
            setPadding(0, 5, 0, 12)
        }
        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10)
            setBackgroundColor(android.graphics.Color.rgb(20, 39, 54))
        }
        val castLabel = TextView(this).apply {
            text = "GOOGLE CAST / CHROMECAST"
            textSize = 13f
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val castButton = MediaRouteButton(this).apply { contentDescription = "Find and connect to a Google Cast TV" }
        castRow.addView(castLabel)
        castRow.addView(castButton, LinearLayout.LayoutParams(58, 52))
        MediaRouteButtonFactory.setUpMediaRouteButton(this, castButton)

        val mediaButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        mediaButtons.addView(actionButton("VIDEO") { pickVideo.launch(arrayOf("video/*")) }, weighted())
        mediaButtons.addView(actionButton("PHOTOS") { pickPhoto.launch(arrayOf("image/*")) }, weighted())
        mediaButtons.addView(actionButton("MUSIC") { pickAudio.launch(arrayOf("audio/*")) }, weighted())

        val dlnaRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        dlnaRow.addView(actionButton("FIND DLNA TVs") { discoverDlna() }, weighted())
        dlnaRow.addView(actionButton("CAST SELECTED MEDIA") { castToDlna() }, weighted())

        val mirrorButton = actionButton("MIRROR PHONE SCREEN") {
            try {
                startActivity(Intent("android.settings.CAST_SETTINGS"))
                status.text = "Android screen-casting settings opened. Select your TV / Smart View display. Screen mirroring is handled by Android."
            } catch (_: Exception) {
                status.text = "Open Quick Settings and choose Cast or Smart View. Your phone and TV must support wireless display."
                Toast.makeText(this, "Open Quick Settings > Cast / Smart View", Toast.LENGTH_LONG).show()
            }
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionButton("PLAY") { selectedDlna?.let { runDlnaAction("Playing on TV") { dlna.play(it) } } ?: player?.play() }, weighted())
        controls.addView(actionButton("PAUSE") { selectedDlna?.let { runDlnaAction("Paused on TV") { dlna.pause(it) } } ?: player?.pause() }, weighted())
        controls.addView(actionButton("STOP") { selectedDlna?.let { runDlnaAction("Stopped on TV") { dlna.stop(it) } } ?: player?.stop() }, weighted())

        status = TextView(this).apply {
            text = "Ready. Connect to the same Wi-Fi as your TV. Select media, then cast."
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(100, 220, 195))
            setPadding(2, 8, 2, 8)
        }
        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(android.graphics.Color.BLACK)
            player = this@MainActivity.player
        }
        photoView = ImageView(this).apply {
            visibility = View.GONE
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(castRow, match())
        root.addView(mediaButtons, matchTop(8))
        root.addView(dlnaRow, matchTop(4))
        root.addView(mirrorButton, matchTop(4))
        root.addView(controls, matchTop(4))
        root.addView(status)
        root.addView(playerView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = 4 })
        root.addView(photoView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        checkArSupport()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 11f
        setOnClickListener { action() }
    }
    private fun weighted() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun matchTop(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = top }

    private fun keepPermission(uri: Uri) {
        runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun playMedia(uri: Uri, kind: String) {
        photoView.visibility = View.GONE; playerView.visibility = View.VISIBLE
        val mime = activeMime.ifBlank { if (kind == "audio") "audio/*" else "video/*" }
        startMediaServer(uri, mime)
        val address = wifiAddress()
        val remoteUri = if (address != null && mediaServer != null) Uri.parse("http://$address:8765/media") else uri
        player?.setMediaItem(MediaItem.Builder().setUri(remoteUri).setMimeType(mime).build())
        player?.prepare(); player?.play()
        status.text = "Playing $kind. Choose the Google Cast icon or Find DLNA TVs to send it to your display."
    }

    private fun startMediaServer(uri: Uri, mime: String) {
        runCatching { mediaServer?.stop() }
        mediaServer = runCatching {
            LocalMediaServer(contentResolver, uri, mime).also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
        }.getOrNull()
    }

    private fun discoverDlna() {
        status.text = "Searching your Wi-Fi network for DLNA / UPnP televisions…"
        worker.execute {
            val devices = runCatching { dlna.discover() }.getOrElse { emptyList() }
            mainHandler.post {
                if (devices.isEmpty()) {
                    status.text = "No DLNA TV found. Check same Wi-Fi, TV network settings and enable media / screen sharing."
                    Toast.makeText(this, "No compatible DLNA display found", Toast.LENGTH_LONG).show()
                } else {
                    val labels = devices.map { it.name + "  •  " + it.location.substringAfter("://").substringBefore("/") }.toTypedArray()
                    AlertDialog.Builder(this).setTitle("Choose your TV").setItems(labels) { _, which ->
                        selectedDlna = devices[which]
                        status.text = "Connected target selected: " + devices[which].name + ". Choose media, then tap CAST SELECTED MEDIA."
                    }.setNegativeButton("Cancel", null).show()
                }
            }
        }
    }

    private fun castToDlna() {
        val device = selectedDlna
        val uri = activeMediaUri
        if (device == null) { status.text = "First tap FIND DLNA TVs and select your television."; return }
        if (uri == null) { status.text = "Choose a video, photo or music file first."; return }
        val address = wifiAddress()
        if (address == null || mediaServer == null) {
            status.text = "Connect your phone to Wi-Fi and select the media again."
            return
        }
        val url = "http://$address:8765/media"
        status.text = "Sending media to " + device.name + "…"
        worker.execute {
            val result = runCatching { dlna.setAndPlay(device, url, activeMime) }
            mainHandler.post {
                status.text = if (result.isSuccess) "Casting to " + device.name + ". Use PLAY, PAUSE and STOP to control playback."
                else "TV could not play this file. The TV may not support its format or DLNA playback."
                result.exceptionOrNull()?.let { Toast.makeText(this, it.message ?: "DLNA playback failed", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun runDlnaAction(message: String, action: () -> Unit) {
        worker.execute {
            val result = runCatching { action() }
            mainHandler.post { status.text = if (result.isSuccess) message else "TV control command failed. Reconnect to the TV."; }
        }
    }

    private fun wifiAddress(): String? {
        val wifi = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager ?: return null
        val ip = wifi.connectionInfo?.ipAddress ?: 0
        if (ip == 0) return null
        return listOf(ip and 0xff, ip shr 8 and 0xff, ip shr 16 and 0xff, ip shr 24 and 0xff).joinToString(".")
    }

    private fun checkArSupport() {
        ArCoreApk.getInstance().checkAvailabilityAsync(this) { availability ->
            runOnUiThread { if (availability.isSupported) status.append("\nAR features supported on this phone.") }
        }
    }

    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() {
        playerView.player = null; player?.release(); player = null
        runCatching { mediaServer?.stop() }; mediaServer = null
        worker.shutdownNow()
        super.onDestroy()
    }
}
