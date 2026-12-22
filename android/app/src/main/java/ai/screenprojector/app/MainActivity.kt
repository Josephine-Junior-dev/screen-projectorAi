package ai.screenprojector.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.google.android.gms.cast.framework.CastContext
import com.google.ar.core.ArCoreApk

class MainActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null
    private lateinit var status: TextView
    private lateinit var videoView: PlayerView
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION); play(it) }
    }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); buildUi(); checkGoogleServices() }
    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 28, 22, 20); setBackgroundColor(0xFF080D18.toInt()) }
        fun text(s: String, size: Float, color: Int) = TextView(this).apply { text=s; textSize=size; setTextColor(color); setPadding(0,8,0,8) }
        root.addView(text("SCREEN PROJECTOR AI",24f,0xFF46D9FF.toInt()))
        root.addView(text("Your intelligent portable cinema",15f,0xFFB8C5D8.toInt()))
        status=text("Checking Google services…",14f,0xFFFFFFFF.toInt()); root.addView(status)
        root.addView(Button(this).apply { text="SELECT VIDEO"; setOnClickListener { picker.launch(arrayOf("video/*")) } }, params())
        videoView=PlayerView(this).apply { useController=true }; root.addView(videoView, LinearLayout.LayoutParams(-1,230))
        root.addView(Button(this).apply { text="GOOGLE CAST COMPATIBILITY"; setOnClickListener { castInfo() } },params())
        root.addView(Button(this).apply { text="CHECK ARCORE WALL SCAN SUPPORT"; setOnClickListener { checkArCore(true) } },params())
        root.addView(text("REAL WALL PROJECTION",19f,0xFF46D9FF.toInt()))
        root.addView(text("ARCore can help understand surfaces. Google Cast sends video to a compatible receiver. Neither turns the phone camera or flash into a projector: physical projection still needs optical projector hardware.",13f,0xFFB8C5D8.toInt()))
        setContentView(root)
    }
    private fun params()=LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin=8 }
    private fun checkGoogleServices(){ try { CastContext.getSharedInstance(this); status.text="Google Cast SDK initialized. Checking ARCore device support…" } catch(e:Exception){ status.text="Cast services unavailable; checking ARCore…" }; checkArCore(false) }
    private fun checkArCore(show:Boolean){ try { when(ArCoreApk.getInstance().checkAvailability(this)) {
        ArCoreApk.Availability.SUPPORTED_INSTALLED -> status.text="ARCore supported and installed. Device can use supported AR surface features."
        ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED, ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD -> status.text="ARCore device support detected; Google Play Services for AR needs installation/update."
        else -> status.text="ARCore surface tracking is not supported or not confirmed on this device."
    }; if(show) Toast.makeText(this,status.text,Toast.LENGTH_LONG).show() } catch(e:Exception){ status.text="ARCore compatibility could not be checked." } }
    private fun castInfo(){ try { CastContext.getSharedInstance(this); Toast.makeText(this,"Cast SDK is integrated. To watch on a screen, a compatible Google Cast receiver and sender playback integration are still required.",Toast.LENGTH_LONG).show() } catch(e:Exception){ Toast.makeText(this,"Google Cast services are unavailable on this device.",Toast.LENGTH_LONG).show() } }
    private fun play(uri:Uri){ if(player==null) player=ExoPlayer.Builder(this).build().also { videoView.player=it }; player?.setMediaItem(MediaItem.fromUri(uri)); player?.prepare(); player?.playWhenReady=true }
    override fun onStop(){ super.onStop(); player?.release(); player=null }
}
