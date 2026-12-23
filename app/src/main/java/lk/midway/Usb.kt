package lk.midway

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import androidx.core.content.ContextCompat
import androidx.compose.runtime.*

data class Port(val device:UsbDevice,val face:UsbInterface,val endpoint:UsbEndpoint) {
    val key get()="${device.vendorId}:${device.productId}:${face.id}"
    val label get()="${device.productName ?: "USB"} • $key • ${device.deviceName.substringAfterLast('/')}"
}

class Usb(private val context:Context):BroadcastReceiver() {
    private val manager=context.getSystemService(UsbManager::class.java)
    private val action=context.packageName+".USB"
    var ports by mutableStateOf<List<Port>>(emptyList())
    var ready by mutableStateOf(setOf<String>())
    var selection by mutableStateOf("")
    var denied by mutableStateOf(false)
    fun start() {
        ContextCompat.registerReceiver(context,this,IntentFilter(action).apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        },ContextCompat.RECEIVER_NOT_EXPORTED)
        scan()
    }
    override fun onReceive(ctx:Context,intent:Intent) {
        if(intent.action==action) denied=!intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)
        scan()
    }
    fun scan() {
        ports=buildList {
            for(d in manager?.deviceList?.values.orEmpty()) for(i in 0 until d.interfaceCount) {
                val f=d.getInterface(i)
                if(f.interfaceClass !in listOf(7,255)) continue
                val out=(0 until f.endpointCount).map(f::getEndpoint).firstOrNull {
                    it.type==UsbConstants.USB_ENDPOINT_XFER_BULK && it.direction==UsbConstants.USB_DIR_OUT
                } ?: continue
                add(Port(d,f,out))
            }
        }
        ready=ports.filter { manager?.hasPermission(it.device)==true }.map { it.label }.toSet()
    }
    fun selected(c:Config):Port? {
        val matches=ports.filter { it.key==c.device }
        return matches.singleOrNull() ?: matches.find { it.label==selection }
    }
    fun connected(c:Config)=selected(c)?.label in ready
    fun authorize(p:Port) {
        selection=p.label
        denied=false
        manager?.requestPermission(p.device,PendingIntent.getBroadcast(context,0,
            Intent(action).setPackage(context.packageName),PendingIntent.FLAG_IMMUTABLE))
        scan()
    }
    fun send(c:Config,page:Receipt) {
        val port=checkNotNull(selected(c)) { "Select USB printer" }
        val m=checkNotNull(manager)
        check(m.hasPermission(port.device)) { "Grant USB access" }
        repeat(3) {
            val link=m.openDevice(port.device)
            if(link!=null) try {
                if(link.claimInterface(port.face,true)) {
                    try {
                        raster(page.image,c) { block ->
                            var pos=0
                            while(pos<block.size) {
                                val n=link.bulkTransfer(port.endpoint,block,pos,block.size-pos,5000)
                                check(n>0) { "Transfer interrupted. Check paper before reprinting." }
                                pos+=n
                            }
                        }
                    } finally { link.releaseInterface(port.face) }
                    return
                }
            } finally { link.close() }
            Thread.sleep(200)
        }
        error("Could not open USB printer")
    }
}
