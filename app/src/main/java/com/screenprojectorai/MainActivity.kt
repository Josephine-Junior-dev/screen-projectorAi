package com.screenprojectorai

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.MediaRouteButtonFactory
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.mediarouter.app.MediaRouteButton

@UnstableApi
class MainActivity : FragmentActivity() {
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView
    private lateinit var player: CastPlayer
    private lateinit var displayManager: DisplayManager
    private var cinemaMode = false
    private var currentUri: Uri? = null

    private val chooseVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            currentUri = uri
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            player.setMediaItem(MediaItem.fromUri(uri))
            player.prepare()
            player.play()
            status.text = "Video playing. Connect your projector using HDMI/USB-C or the wireless projector button."
            enterCinemaMode()
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) { refreshDisplayStatus() }
        override fun onDisplayRemoved(displayId: Int) { refreshDisplayStatus() }
        override fun onDisplayChanged(displayId: Int) { refreshDisplayStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

        val exo = ExoPlayer.Builder(this).build()
        player = CastPlayer.Builder(this).setLocalPlayer(exo).build()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 20, 22, 16)
            setBackgroundColor(android.graphics.Color.rgb(8, 14, 24))
        }
        val title = TextView(this).apply {
            text = "WALL CINEMA"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "PLAY YOUR PHONE VIDEOS ON A BIG SCREEN"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(android.graphics.Color.rgb(70, 220, 185))
            setPadding(0, 8, 0, 22)
        }
        val pick = Button(this).apply {
            text = "CHOOSE A VIDEO"
            textSize = 16f
            setOnClickListener { chooseVideo.launch(arrayOf("video/*")) }
        }
        val connectRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 8)
        }
        val castText = TextView(this).apply {
            text = "CONNECT PROJECTOR"
            textSize = 13f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val castButton = MediaRouteButton(this).apply { contentDescription = "Connect to Chromecast projector" }
        connectRow.addView(castText)
        connectRow.addView(castButton, LinearLayout.LayoutParams(64, 56))
        MediaRouteButtonFactory.setUpMediaRouteButton(this, castButton)

        val wireless = Button(this).apply {
            text = "WIRELESS PROJECTOR / SMART VIEW"
            setOnClickListener {
                val opened = listOf("android.settings.CAST_SETTINGS", "android.settings.WIFI_DISPLAY_SETTINGS").any { action ->
                    runCatching { startActivity(Intent(action)); true }.getOrDefault(false)
                }
                if (!opened) Toast.makeText(this@MainActivity, "Open Quick Settings > Smart View / Cast", Toast.LENGTH_LONG).show()
                status.text = "Choose your wireless projector or display in Android settings. Keep both devices on the same Wi-Fi where required."
            }
        }
        val cinema = Button(this).apply {
            text = "FULL-SCREEN WALL CINEMA"
            setOnClickListener { if (currentUri == null) chooseVideo.launch(arrayOf("video/*")) else enterCinemaMode() }
        }
        val brightnessLabel = TextView(this).apply {
            text = "PHONE SCREEN BRIGHTNESS (for viewing the controls)"
            textSize = 11f
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(0, 12, 0, 2)
        }
        val brightness = SeekBar(this).apply {
            max = 100
            progress = 85
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) window.attributes = window.attributes.apply { screenBrightness = (value.coerceAtLeast(5) / 100f) }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        status = TextView(this).apply {
            text = "Ready. Connect a projector, then choose a video."
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(90, 225, 190))
            setPadding(2, 14, 2, 12)
        }
        playerView = PlayerView(this).apply {
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            setBackgroundColor(android.graphics.Color.BLACK)
            player = this@MainActivity.player
        }

        root.addView(title, match())
        root.addView(subtitle, match())
        root.addView(pick, matchTop(6))
        root.addView(connectRow, match())
        root.addView(wireless, matchTop(4))
        root.addView(cinema, matchTop(4))
        root.addView(brightnessLabel, match())
        root.addView(brightness, match())
        root.addView(status, match())
        root.addView(playerView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        refreshDisplayStatus()
    }

    private fun enterCinemaMode() {
        cinemaMode = true
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        playerView.visibility = View.VISIBLE
        playerView.useController = true
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).hide(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
        )
        status.text = "Cinema mode. Tap the video to show playback controls."
        player.playWhenReady = true
    }

    private fun leaveCinemaMode() {
        cinemaMode = false
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).show(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
        )
    }

    private fun refreshDisplayStatus() {
        val external = displayManager.displays.filter { it.displayId != android.view.Display.DEFAULT_DISPLAY }
        runOnUiThread {
            if (external.isNotEmpty()) status.text = "External display detected: ${external.joinToString { it.name }}. Play a video to show it on the projector."
            else status.text = "No wired display detected. Use CONNECT PROJECTOR or WIRELESS PROJECTOR / SMART VIEW."
        }
    }

    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun matchTop(top: Int) = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = top }

    override fun onStart() {
        super.onStart()
        displayManager.registerDisplayListener(displayListener, null)
    }

    override fun onStop() {
        displayManager.unregisterDisplayListener(displayListener)
        super.onStop()
        player.pause()
    }

    override fun onBackPressed() {
        if (cinemaMode) leaveCinemaMode() else super.onBackPressed()
    }

    override fun onDestroy() {
        playerView.player = null
        player.release()
        super.onDestroy()
    }
}
