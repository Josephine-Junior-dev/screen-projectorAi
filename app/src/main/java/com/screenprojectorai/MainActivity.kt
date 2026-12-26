package com.screenprojectorai

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.cast.CastPlayer
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.mediarouter.app.MediaRouteButton
import androidx.media3.cast.MediaRouteButtonFactory
import com.google.ar.core.ArCoreApk

class MainActivity : FragmentActivity() {
    private var player: CastPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var status: TextView

    private val pickVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            playVideo(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 18, 28)
        window.navigationBarColor = android.graphics.Color.rgb(8, 18, 28)

        val localPlayer = ExoPlayer.Builder(this).build()
        player = CastPlayer.Builder(this).setLocalPlayer(localPlayer).build()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20)
            setBackgroundColor(android.graphics.Color.rgb(8, 18, 28))
        }
        val title = TextView(this).apply {
            text = "SCREEN PROJECTOR AI"
            textSize = 21f
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
        }
        val subtitle = TextView(this).apply {
            text = "WIRELESS MEDIA • SMART DISPLAY • AI CINEMA"
            textSize = 11f
            setTextColor(android.graphics.Color.rgb(90, 205, 185))
            setPadding(0, 8, 0, 12)
        }
        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val castLabel = TextView(this).apply {
            text = "CAST TO TV / PROJECTOR"
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val castButton = MediaRouteButton(this)
        castButton.contentDescription = "Choose a Cast device"
        castRow.addView(castLabel)
        castRow.addView(castButton, LinearLayout.LayoutParams(56, 52))
        MediaRouteButtonFactory.setUpMediaRouteButton(this, castButton)

        val choose = Button(this).apply {
            text = "＋  Choose a video"
            isAllCaps = false
            setOnClickListener { pickVideo.launch(arrayOf("video/*")) }
        }
        status = TextView(this).apply {
            text = "CAST READY: Tap the Cast icon to find compatible TVs and Chromecast devices on your Wi-Fi."
            textSize = 13f
            setTextColor(android.graphics.Color.rgb(90, 205, 185))
            setPadding(0, 12, 0, 12)
        }
        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(android.graphics.Color.BLACK)
            player = this@MainActivity.player
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(castRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(choose, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(status)
        root.addView(playerView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = 8 })
        setContentView(root)
        checkArSupport()
    }

    private fun playVideo(uri: Uri) {
        val item = MediaItem.fromUri(uri)
        player?.setMediaItem(item)
        player?.prepare()
        player?.play()
        status.text = "VIDEO READY. Choose a Cast device to transfer playback. Some local phone files need a network-streaming bridge before a TV can play them."
    }

    private fun checkArSupport() {
        ArCoreApk.getInstance().checkAvailabilityAsync(this) { availability ->
            val result = if (availability.isSupported) "ARCore supported" else "ARCore not supported on this phone"
            runOnUiThread { status.append("\nDEVICE: $result") }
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
        super.onDestroy()
    }
}
