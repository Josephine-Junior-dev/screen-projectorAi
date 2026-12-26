package com.screenprojectorai
import android.content.Context
import android.net.wifi.WifiManager
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.net.*
import java.nio.charset.StandardCharsets

data class DlnaDevice(val name:String,val location:String,val controlUrl:String,val serviceType:String)

class DlnaController(private val context:Context) {
 fun discover(timeoutMs:Long=3500):List<DlnaDevice> {
  val wifi=context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
  val lock=wifi.createMulticastLock("screenprojectorai-ssdp"); lock.setReferenceCounted(false); lock.acquire()
  val found=LinkedHashMap<String,DlnaDevice>()
  try {
   MulticastSocket().use { socket ->
    socket.soTimeout=350
    val target=InetAddress.getByName("239.255.255.250")
    val query="M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: ssdp:all\r\n\r\n"
    val bytes=query.toByteArray(StandardCharsets.US_ASCII)
    socket.send(DatagramPacket(bytes,bytes.size,target,1900))
    val until=System.currentTimeMillis()+timeoutMs
    while(System.currentTimeMillis()<until) try {
     val buffer=ByteArray(8192); val packet=DatagramPacket(buffer,buffer.size); socket.receive(packet)
     val headers=String(packet.data,0,packet.length,StandardCharsets.UTF_8)
     val location=Regex("(?im)^LOCATION:\\s*(.+?)\\s*$").find(headers)?.groupValues?.get(1) ?: continue
     if(!found.containsKey(location)) readDevice(location)?.let { found[location]=it }
    } catch(_:SocketTimeoutException) {}
   }
  } finally { if(lock.isHeld) lock.release() }
  return found.values.toList()
 }
 private fun readDevice(location:String):DlnaDevice? {
  val c=URL(location).openConnection() as HttpURLConnection; c.connectTimeout=2500; c.readTimeout=2500
  return try {
   val xml=c.inputStream.bufferedReader().use{it.readText()}
   val p=Xml.newPullParser(); p.setInput(ByteArrayInputStream(xml.toByteArray()),"UTF-8")
   var friendly="DLNA TV / Renderer"; var st:String?=null; var cp:String?=null; var inAv=false; var e=p.eventType
   while(e!=XmlPullParser.END_DOCUMENT) {
    when(e) {
     XmlPullParser.START_TAG -> when(p.name) {
      "service"->{inAv=false;st=null;cp=null}
      "friendlyName"->friendly=p.nextText()
      "serviceType"->{val v=p.nextText();if(v.contains(":AVTransport:")){st=v;inAv=true}}
      "controlURL"->if(inAv&&cp==null)cp=p.nextText()
     }
     XmlPullParser.END_TAG -> if(p.name=="service"&&st!=null&&cp!=null) return DlnaDevice(friendly,location,URL(URL(location),cp).toString(),st!!)
    }; e=p.next()
   }; null
  } catch(_:Exception){null} finally{c.disconnect()}
 }
 fun setAndPlay(d:DlnaDevice,url:String,mime:String) {
  val meta="""<DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/"><item id="0" parentID="0" restricted="1"><dc:title>Screen Projector AI media</dc:title><upnp:class>object.item</upnp:class><res protocolInfo="http-get:*:$mime:*">$url</res></item></DIDL-Lite>"""
  val escaped=meta.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
  action(d,"SetAVTransportURI","<InstanceID>0</InstanceID><CurrentURI>$url</CurrentURI><CurrentURIMetaData>$escaped</CurrentURIMetaData>")
  play(d)
 }
 fun play(d:DlnaDevice)=action(d,"Play","<InstanceID>0</InstanceID><Speed>1</Speed>")
 fun pause(d:DlnaDevice)=action(d,"Pause","<InstanceID>0</InstanceID>")
 fun stop(d:DlnaDevice)=action(d,"Stop","<InstanceID>0</InstanceID>")
 private fun action(d:DlnaDevice,name:String,args:String) {
  val body="<?xml version=\"1.0\" encoding=\"utf-8\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body><u:"+name+" xmlns:u=\""+d.serviceType+"\">"+args+"</u:"+name+"></s:Body></s:Envelope>"
  val c=URL(d.controlUrl).openConnection() as HttpURLConnection
  c.requestMethod="POST";c.connectTimeout=5000;c.readTimeout=5000;c.doOutput=true
  c.setRequestProperty("Content-Type","text/xml; charset=\"utf-8\"")
  c.setRequestProperty("SOAPAction","\""+d.serviceType+"#"+name+"\"")
  val b=body.toByteArray(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(b.size);c.outputStream.use{it.write(b)}
  try{if(c.responseCode>=400)throw IllegalStateException("TV returned HTTP "+c.responseCode)}finally{c.disconnect()}
 }
}