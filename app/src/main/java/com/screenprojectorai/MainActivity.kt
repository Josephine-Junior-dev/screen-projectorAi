package com.screenprojectorai

import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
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
    private lateinit var foundDevices: TextView
    private lateinit var nsdManager: NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val devices = linkedMapOf<String, String>()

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
        nsdManager = getSystemService(NSD_SERVICE) as NsdManager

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
            setPadding(0, 10, 0, 10)
        }
        val choose = makeButton("＋  Choose a video")
        choose.setOnClickListener { pickVideo.launch(arrayOf("video/*")) }
        val scan = makeButton("⌕  Find Chromecast / Google Cast devices")
        scan.setOnClickListener { discoverCastDevices() }
        val displays = makeButton("↻  Check connected displays")
        displays.setOnClickListener { updateDeviceStatus() }
        foundDevices = TextView(this).apply {
            text = "NEARBY CAST DEVICES\nNot scanned yet"
            textSize = 13f
            setTextColor(android.graphics.Color.rgb(90, 205, 185))
            setPadding(0, 8, 0, 12)
        }
        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(choose, matchWidth())
        root.addView(scan, matchWidth())
        root.addView(displays, matchWidth())
        root.addView(deviceStatus)
        root.addView(foundDevices)
        root.addView(playerView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = 8 })
        setContentView(root)
        updateDeviceStatus()
        checkArSupport()
    }

    private fun makeButton(label: String) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 6 }

    private fun playVideo(uri: Uri) {
        if (player == null) {
            player = ExoPlayer.Builder(this).build().also { playerView.player = it }
        }
        player?.setMediaItem(MediaItem.fromUri(uri))
        player?.prepare()
        player?.playWhenReady = true
    }

    private fun discoverCastDevices() {
        stopDiscovery()
        devices.clear()
        foundDevices.text = "SEARCHING YOUR WI-FI NETWORK…"
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (serviceInfo.serviceType.contains("_googlecast")) {
                    runOnUiThread { foundDevices.text = "CAST DEVICE FOUND: ${serviceInfo.serviceName}\nChecking device address…" }
                    runCatching {
                        nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                                runOnUiThread {
                                    devices[info.serviceName] = "Found on network (address unavailable)"
                                    renderDevices()
                                }
                            }
                            override fun onServiceResolved(info: NsdServiceInfo) {
                                val host = info.host?.hostAddress ?: "Address unavailable"
                                val port = info.port
                                runOnUiThread {
                                    devices[info.serviceName] = "$host:$port"
                                    renderDevices()
                                }
                            }
                        })
                    }
                }
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                runOnUiThread {
                    devices.remove(serviceInfo.serviceName)
                    renderDevices()
                }
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                stopDiscovery()
                runOnUiThread { foundDevices.text = "SCAN FAILED (code $errorCode). Check Wi-Fi and try again." }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { stopDiscovery() }
        }
        discoveryListener = listener
        runCatching {
            nsdManager.discoverServices("_googlecast._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            foundDevices.text = "Could not start network scan: ${it.message}"
        }
        foundDevices.postDelayed({
            if (discoveryListener === listener) {
                stopDiscovery()
                if (devices.isEmpty()) foundDevices.text =
                    "No Google Cast device found. Ensure the TV/receiver and phone use the same Wi-Fi. Some TVs do not advertise Google Cast."
            }
        }, 15000)
    }

    private fun renderDevices() {
        foundDevices.text = if (devices.isEmpty()) "No compatible Cast devices found yet." else
            "FOUND ON YOUR NETWORK\n" + devices.entries.joinToString("\n") { "• ${it.key}\n  ${it.value}" } +
                "\n\nDiscovery only: sending video requires a compatible Cast receiver."
    }

    private fun stopDiscovery() {
        discoveryListener?.let { listener ->
            runCatching { nsdManager.stopServiceDiscovery(listener) }
        }
        discoveryListener = null
    }

    private fun updateDeviceStatus() {
        val manager = getSystemService(DISPLAY_SERVICE) as DisplayManager
        val external = manager.displays.filter { it.displayId != android.view.Display.DEFAULT_DISPLAY }
        deviceStatus.text = if (external.isEmpty()) {
            "DISPLAY STATUS: No wired external display detected."
        } else {
            "DISPLAY STATUS: ${external.size} external display(s): " + external.joinToString { it.name }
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
        stopDiscovery()
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        stopDiscovery()
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }
}
