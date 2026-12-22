package ai.screenprojector

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.view.Display
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.setPadding
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : Activity(), DisplayManager.DisplayListener {
    private lateinit var displayManager: DisplayManager
    private lateinit var status: TextView
    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private var externalDisplays: List<Display> = emptyList()

    private val pickVideo = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            play(uri)
            status.text = "Video selected and ready to play"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.registerDisplayListener(this, null)
        buildScreen()
        refreshDisplayStatus()
    }

    private fun buildScreen() {
        window.statusBarColor = Color.rgb(7, 13, 25)
        window.navigationBarColor = Color.rgb(7, 13, 25)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22)
            setBackgroundColor(Color.rgb(7, 13, 25))
        }
        val title = TextView(this).apply {
            text = "SCREEN PROJECTOR AI"
            textSize = 23f
            setTextColor(Color.WHITE)
            setPadding(0, 18, 0, 4)
        }
        val subtitle = TextView(this).apply {
            text = "Your intelligent cinema control centre"
            textSize = 14f
            setTextColor(Color.rgb(157, 177, 202))
            setPadding(0, 0, 0, 18)
        }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(100, 224, 205))
            setPadding(14)
            setBackgroundColor(Color.rgb(17, 31, 49))
        }
        playerView = PlayerView(this).apply {
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            setBackgroundColor(Color.BLACK)
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(playerView, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 18; bottomMargin = 12 })
        root.addView(actionButton("CHOOSE A VIDEO") { pickVideo.launch(arrayOf("video/*")) })
        root.addView(actionButton("PROJECT / CONNECT DISPLAY") { showProjectionOptions() })
        root.addView(actionButton("CHECK PROJECTION HARDWARE") { refreshDisplayStatus(); showHardwareReport() })
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 13f
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(0, 145, 155))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 }
    }

    private fun play(uri: Uri) {
        if (player == null) player = ExoPlayer.Builder(this).build().also { playerView.player = it }
        player?.apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }

    private fun refreshDisplayStatus() {
        externalDisplays = displayManager.displays.filter {
            it.displayId != Display.DEFAULT_DISPLAY && (it.flags and Display.FLAG_PRESENTATION) == Display.FLAG_PRESENTATION
        }
        status.text = if (externalDisplays.isEmpty()) {
            "No external projector/display detected. Built-in projector support is manufacturer-specific."
        } else {
            "External presentation display detected: " + externalDisplays.size
        }
    }

    private fun showProjectionOptions() {
        refreshDisplayStatus()
        if (externalDisplays.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("No projection hardware detected")
                .setMessage("Android has not exposed a projector or external presentation display. This app can play video, but a normal phone screen, camera or flash cannot project a movie onto a wall. Actual projection requires an optical engine built into the phone or a compatible optical accessory.")
                .setPositiveButton("OK", null).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Available presentation displays")
            .setItems(externalDisplays.map { it.name }.toTypedArray()) { _, index ->
                AlertDialog.Builder(this).setTitle(externalDisplays[index].name)
                    .setMessage("Android reports this as a presentation display. Video routing still depends on the display and device firmware.")
                    .setPositiveButton("OK", null).show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showHardwareReport() {
        val displays = if (externalDisplays.isEmpty()) "None exposed by Android" else externalDisplays.joinToString { it.name }
        AlertDialog.Builder(this)
            .setTitle("Device compatibility")
            .setMessage("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL +
                "\nAndroid: " + android.os.Build.VERSION.RELEASE +
                "\nPresentation displays: " + displays +
                "\n\nBuilt-in projector controls are OEM-specific. This release does not send undocumented hardware commands.")
            .setPositiveButton("OK", null).show()
    }

    override fun onDisplayAdded(displayId: Int) = refreshDisplayStatus()
    override fun onDisplayRemoved(displayId: Int) = refreshDisplayStatus()
    override fun onDisplayChanged(displayId: Int) = refreshDisplayStatus()

    override fun onDestroy() {
        displayManager.unregisterDisplayListener(this)
        player?.release()
        player = null
        super.onDestroy()
    }
}
