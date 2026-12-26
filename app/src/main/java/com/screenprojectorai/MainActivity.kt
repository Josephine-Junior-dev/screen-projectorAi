package com.screenprojectorai

import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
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

@UnstableApi
class MainActivity : FragmentActivity() {
    private var player: CastPlayer? = null
    private var mediaServer: LocalMediaServer? = null
    private lateinit var playerView: PlayerView
    private lateinit var photoView: ImageView
    private lateinit var status: TextView

    private val pickVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { keepPermission(it); playMedia(it, "video") }
    }
    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { keepPermission(it); playMedia(it, "audio") }
    }
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            keepPermission(it)
            photoView.setImageURI(it)
            photoView.visibility = View.VISIBLE
            playerView.visibility = View.GONE
            status.text = "PHOTO OPENED. Connect a compatible Cast receiver to share media."
            startMediaServer(it, contentResolver.getType(it) ?: "image/jpeg")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 17, 29)
        window.navigationBarColor = android.graphics.Color.rgb(7, 17, 29)

        val exo = ExoPlayer.Builder(this).build()
        player = CastPlayer.Builder(this).setLocalPlayer(exo).build()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18)
            setBackgroundColor(android.graphics.Color.rgb(7, 17, 29))
        }
        val title = TextView(this).apply {
            text = "SCREEN PROJECTOR AI"
            textSize = 22f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        val subtitle = TextView(this).apply {
            text = "MIRROR • CAST MEDIA • CONTROL"
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(70, 210, 185))
            setPadding(0, 5, 0, 14)
        }

        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12)
            setBackgroundColor(android.graphics.Color.rgb(20, 39, 54))
        }
        val castLabel = TextView(this).apply {
            text = "CONNECT TO TV / PROJECTOR"
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val castButton = MediaRouteButton(this).apply {
            contentDescription = "Find and connect to a Cast TV"
        }
        castRow.addView(castLabel)
        castRow.addView(castButton, LinearLayout.LayoutParams(58, 54))
        MediaRouteButtonFactory.setUpMediaRouteButton(this, castButton)

        val mediaButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        mediaButtons.addView(actionButton("VIDEO") { pickVideo.launch(arrayOf("video/*")) }, weighted())
        mediaButtons.addView(actionButton("PHOTOS") { pickPhoto.launch(arrayOf("image/*")) }, weighted())
        mediaButtons.addView(actionButton("MUSIC") { pickAudio.launch(arrayOf("audio/*")) }, weighted())

        val mirrorButton = actionButton("MIRROR PHONE SCREEN") {
            try {
                startActivity(Intent("android.settings.CAST_SETTINGS"))
                status.text = "Android screen-casting settings opened. Choose your wireless display if your phone and TV support it."
            } catch (_: Exception) {
                status.text = "Screen mirroring is available through your Android phone's Cast / Smart View quick setting."
                Toast.makeText(this, "Open Quick Settings and tap Cast or Smart View", Toast.LENGTH_LONG).show()
            }
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(actionButton("PLAY / PAUSE") { player?.let { if (it.isPlaying) it.pause() else it.play() } }, weighted())
        controls.addView(actionButton("STOP") { player?.stop() }, weighted())
        controls.addView(actionButton("DISCONNECT") { player?.stop(); status.text = "Playback stopped. Use the Cast icon to disconnect or choose another display." }, weighted())

        status = TextView(this).apply {
            text = "Ready. Connect a TV, then choose a video, photo or music file."
            textSize = 13f
            setTextColor(android.graphics.Color.rgb(100, 220, 195))
            setPadding(2, 12, 2, 12)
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
        root.addView(castRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(mediaButtons, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 12 })
        root.addView(mirrorButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 8 })
        root.addView(controls, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 6 })
        root.addView(status)
        root.addView(playerView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = 8 })
        root.addView(photoView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        checkArSupport()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
    }

    private fun weighted() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun keepPermission(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun playMedia(uri: Uri, kind: String) {
        photoView.visibility = View.GONE
        playerView.visibility = View.VISIBLE
        val mime = contentResolver.getType(uri) ?: if (kind == "audio") "audio/*" else "video/*"
        startMediaServer(uri, mime)
        val address = wifiAddress()
        val remoteUri = if (address != null && mediaServer != null) {
            Uri.parse("http://$address:8765/media")
        } else uri
        player?.setMediaItem(MediaItem.Builder().setUri(remoteUri).setMimeType(mime).build())
        player?.prepare()
        player?.play()
        status.text = if (remoteUri != uri) {
            "PLAYING $kind. Local Wi-Fi stream is ready for a compatible Cast TV. Use the Cast icon to select your display."
        } else {
            "PLAYING $kind on this phone. Connect to the same Wi-Fi as your TV to cast."
        }
    }

    private fun startMediaServer(uri: Uri, mime: String) {
        runCatching { mediaServer?.stop() }
        mediaServer = runCatching {
            LocalMediaServer(contentResolver, uri, mime).also {
                it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            }
        }.getOrNull()
    }

    private fun wifiAddress(): String? {
        val wifi = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager ?: return null
        val ip = wifi.connectionInfo?.ipAddress ?: 0
        if (ip == 0) return null
        return listOf(ip and 0xff, ip shr 8 and 0xff, ip shr 16 and 0xff, ip shr 24 and 0xff).joinToString(".")
    }

    private fun checkArSupport() {
        ArCoreApk.getInstance().checkAvailabilityAsync(this) { availability ->
            runOnUiThread {
                if (availability.isSupported) status.append("\nAR features supported on this phone.")
            }
        }
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        playerView.player = null
        player?.release()
        player = null
        runCatching { mediaServer?.stop() }
        mediaServer = null
        super.onDestroy()
    }
}
