package com.screenprojectorai

import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.google.ar.core.ArCoreApk

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var deviceStatus: TextView

    private val pickVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching {
                contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            playVideo(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 18, 28)
        window.navigationBarColor = android.graphics.Color.rgb(8, 18, 28)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22)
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
            setPadding(0, 8, 0, 18)
        }
        deviceStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(0, 10, 0, 14)
        }
        val choose = makeButton("＋  Choose a video")
        choose.setOnClickListener { pickVideo.launch(arrayOf("video/*")) }
        val refresh = makeButton("↻  Check connected displays")
        refresh.setOnClickListener { updateDeviceStatus() }
        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(choose, matchWidth())
        root.addView(refresh, matchWidth())
        root.addView(deviceStatus)
        root.addView(playerView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = 12 })
        val note = TextView(this).apply {
            text = "Native Android media player. Wireless receiver protocols and remote screen capture are integrated in the full application build; availability depends on the TV and Android version."
            textSize = 12f
            setTextColor(android.graphics.Color.rgb(175, 190, 200))
            setPadding(0, 16, 0, 8)
        }
        root.addView(note)
        setContentView(root)
        updateDeviceStatus()
        checkArSupport()
    }

    private fun makeButton(label: String) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 8 }

    private fun playVideo(uri: Uri) {
        if (player == null) {
            player = ExoPlayer.Builder(this).build().also { playerView.player = it }
        }
        player?.setMediaItem(MediaItem.fromUri(uri))
        player?.prepare()
        player?.playWhenReady = true
    }

    private fun updateDeviceStatus() {
        val manager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        val external = manager.displays.filter { it.displayId != android.view.Display.DEFAULT_DISPLAY }
        deviceStatus.text = if (external.isEmpty()) {
            "DISPLAY STATUS: No external display detected. Connect a supported HDMI/USB-C display or wireless receiver."
        } else {
            "DISPLAY STATUS: ${external.size} external display(s) detected: " +
                external.joinToString { it.name }
        }
    }

    private fun checkArSupport() {
        ArCoreApk.getInstance().checkAvailabilityAsync(this) { availability ->
            val status = when {
                availability.isSupported -> "ARCore supported"
                availability.isTransient -> "ARCore checking availability"
                else -> "ARCore not supported on this device"
            }
            runOnUiThread { deviceStatus.append("\nDEVICE CAPABILITY: $status") }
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
