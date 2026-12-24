package lk.midway

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import kotlinx.coroutines.*
import coil.compose.AsyncImage
import android.content.Intent
import android.widget.Toast

@Composable fun RideFields(r:Ride,update:(Ride)->Unit):Boolean {
    val context=LocalContext.current
    var price by remember(r.id) { mutableStateOf(money(r.cents).removePrefix("Rs. ").removeSuffix(".00")) }
    val gallery=rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if(uri!=null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            update(r.copy(photo=uri.toString()))
        }.onFailure {Toast.makeText(context,"Choose a local image",Toast.LENGTH_SHORT).show()}
    }
    Field("Ride name",r.name,30,invalid=r.name.isBlank()) { update(r.copy(name=it)) }
    fun cents(s:String)=if(s.matches(Regex("[0-9]{1,7}([.][0-9]{0,2})?"))) s.toBigDecimal().movePointRight(2).toLong() else 0L
    Field("Ticket price • Rs.",price,10,true,cents(price)<=0) {
        price=it
        if(cents(it)>0) update(r.copy(cents=cents(it)))
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        RideImage(r,Modifier.size(76.dp).clip(round))
        TextButton({gallery.launch(arrayOf("image/*"))}) {Text("Choose photograph")}
        if(r.photo.isNotBlank()) TextButton({update(r.copy(photo=""))}) {Text("Reset")}
    }
    return r.name.isNotBlank() && cents(price)>0
}

@Composable fun Games(rides:List<Ride>,active:String,save:(Ride,Boolean)->Unit,delete:(Ride)->Unit,back:()->Unit) {
    var edit by remember { mutableStateOf<Ride?>(null) }
    var remove by remember { mutableStateOf<Ride?>(null) }
    remove?.let { Confirm("Delete ${it.name}? History is kept.",{remove=null}) {delete(it);remove=null} }
    Stack {
        TextButton(back) {Text("← Counter")}
        Heading("Game Settings")
        val current=edit
        if(current!=null) Panel {
            val valid=RideFields(current) {edit=it}
            Toggle("Enabled",current.enabled) {edit=current.copy(enabled=it)}
            Action("Save ride",valid) {save(current,false);edit=null}
            TextButton({edit=null}) {Text("Cancel")}
        } else {
            Action("Add game") {edit=Ride()}
            for(r in rides) Panel {
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    RideImage(r,Modifier.size(68.dp).clip(round))
                    Column { Heading(r.name);Note(money(r.cents),green) }
                }
                Toggle("Enabled",r.enabled) {save(r.copy(enabled=it),false)}
                Row {
                    TextButton({save(r,true)},enabled=r.enabled && active!=r.id) {Text(if(active==r.id) "Active" else "Select")}
                    TextButton({edit=r}) {Text("Edit")}
                    TextButton({remove=r}) {Text("Delete",color=red)}
                }
            }
        }
    }
}

@Composable fun Editor(initial:Config,ride:Ride?,printer:Boolean,u:Usb,busy:Boolean,
    save:(Config,Ride?)->Unit,open:(String)->Unit,test:(Config)->Unit) {
    var c by remember { mutableStateOf(initial) }
    var r by remember { mutableStateOf(ride ?: Ride()) }
    var section by remember { mutableStateOf(if(printer) "Printer Settings" else "") }
    val setup=!initial.ready
    var rideValid by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp)) {
        Heading(if(setup) "Set up your counter" else "Settings")
        Mini(c,r)
        Box(Modifier.weight(1f)) {
            Stack {
                if(setup || ride!=null) Panel {
                    Heading("Game Settings")
                    rideValid=RideFields(r) {r=it}
                    if(!setup) TextButton({open("Games")}) {Text("Manage games")}
                } else Action("Game Settings") {open("Games")}
                for(title in listOf("Event Settings","Counter Settings","Paper Dimensions","Ticket Design",
                    "Thermal Effect Simulation","Printer Settings","Application Settings")) key(title) {
                    val mandatory=setup && title in listOf("Event Settings","Counter Settings","Paper Dimensions")
                    Panel {
                        if(mandatory) Heading(title) else TextButton({section=if(section==title) "" else title},Modifier.fillMaxWidth()) {
                            Text(title,Modifier.weight(1f),fontSize=16.sp)
                            Text(if(section==title) "−" else "+")
                        }
                        if(section==title || mandatory) when(title) {
                            "Event Settings" -> {
                                Field("Brand name",c.projectBrand,44,invalid=c.projectBrand.isBlank()) {c=c.copy(projectBrand=it)}
                                Field("Company name",c.projectCompany,44,invalid=c.projectCompany.isBlank()) {c=c.copy(projectCompany=it)}
                                Note("Live ticket details")
                                Field("Live event name",c.event,44) {c=c.copy(event=it)}
                                Field("Year",c.year,4,true) {c=c.copy(year=it)}
                                Field("Date range",c.dates,34) {c=c.copy(dates=it)}
                                Field("Live company",c.company,34) {c=c.copy(company=it)}
                                Field("Footer",c.footer,64) {c=c.copy(footer=it)}
                            }
                            "Counter Settings" -> Field("Counter number",c.counter,4,true) {c=c.copy(counter=it)}
                            "Paper Dimensions" -> {
                                Row { for(v in listOf(5.8f,8f)) TextButton({c=c.copy(width=v)}) {Text("$v cm")} }
                                Step("Width • cm",c.width,4f,12f) {c=c.copy(width=it)}
                                Row(Modifier.horizontalScroll(rememberScrollState())) {
                                    for(v in listOf(5,7,10,12,15)) TextButton({c=c.copy(length=v.toFloat())}) {Text("$v cm")}
                                }
                                Step("Length • cm",c.length,5f,30f) {c=c.copy(length=it)}
                                Step("DPI",c.dpi.toFloat(),150f,300f,1f) {c=c.copy(dpi=it.toInt())}
                                Note("${c.dots(c.width)} × ${c.dots(c.length)} dots")
                            }
                            "Ticket Design" -> {
                                Step("Top • cm",c.top,0f,4f) {c=c.copy(top=it)}
                                Step("Bottom • cm",c.bottom,0f,4f) {c=c.copy(bottom=it)}
                                Step("Left • cm",c.left,0f,4f) {c=c.copy(left=it)}
                                Step("Right • cm",c.right,0f,4f) {c=c.copy(right=it)}
                                Step("Font • pt",c.font,7f,16f) {c=c.copy(font=it)}
                                Step("Header • pt",c.header,9f,24f) {c=c.copy(header=it)}
                                Step("Game • pt",c.game,12f,32f) {c=c.copy(game=it)}
                                Step("QR • cm",c.qr,1.5f,6f) {c=c.copy(qr=it)}
                                Step("Line spacing",c.spacing,1f,2f) {c=c.copy(spacing=it)}
                                Step("Darkness %",c.darkness.toFloat(),45f,100f,1f) {c=c.copy(darkness=it.toInt())}
                                Step("Feed • cm",c.feed,0f,5f) {c=c.copy(feed=it)}
                            }
                            "Thermal Effect Simulation" -> {
                                Note("THERMAL PRINT FAILURE SIMULATION",orange)
                                Toggle("Enable failure",c.mode==1) {c=c.copy(mode=if(it) 1 else 0)}
                                listOf("Normal thermal receipt","Thermal failure simulation","Blank area below QR").forEachIndexed { i,label ->
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        RadioButton(c.mode==i,{c=c.copy(mode=i)})
                                        Text(label)
                                    }
                                }
                                if(c.mode==1) {
                                    Step("Black density %",c.density.toFloat(),0f,100f,1f) {c=c.copy(density=it.toInt())}
                                    Step("Fade length • cm",c.fade,.1f,30f) {c=c.copy(fade=it)}
                                    Step("Start below QR • cm",c.offset,0f,30f) {c=c.copy(offset=it)}
                                    Step("Horizontal streaks",c.streak.toFloat(),0f,100f,1f) {c=c.copy(streak=it.toInt())}
                                    Step("Noise",c.noise.toFloat(),0f,100f,1f) {c=c.copy(noise=it.toInt())}
                                    Step("Randomness",c.random.toFloat(),0f,100f,1f) {c=c.copy(random=it.toInt())}
                                    Toggle("Reverse fade direction",c.reverse) {c=c.copy(reverse=it)}
                                }
                            }
                            "Application Settings" -> Toggle("Keep screen awake",c.keepAwake) {c=c.copy(keepAwake=it)}
                            "Printer Settings" -> {
                                Status(c,u)
                                Toggle("USB OTG Printer Mode",c.usb) {c=c.copy(usb=it)}
                                if(c.usb) {
                                    Note("Select only a verified ESC/POS raster printer. Connected taps issue live tickets.",orange)
                                    TextButton({u.scan()}) {Text("Scan USB")}
                                    for(p in u.ports) OutlinedButton({c=c.copy(device=p.key);u.authorize(p)}) {
                                        Text((if(u.selected(c)==p) "✓ " else "")+p.label)
                                    }
                                    if(u.denied) Note("Access denied • select the device to retry",red)
                                    Row {
                                        TextButton({c=c.copy(roll=5.8f,printable=384)}) {Text("58 mm")}
                                        TextButton({c=c.copy(roll=8f,printable=576)}) {Text("80 mm")}
                                    }
                                    Step("Roll • cm",c.roll,4f,12f) {c=c.copy(roll=it)}
                                    Step("Printable dots",c.printable.toFloat(),192f,1408f,8f) {c=c.copy(printable=it.toInt())}
                                    Step("Head DPI",c.printerDpi.toFloat(),150f,300f,1f) {c=c.copy(printerDpi=it.toInt())}
                                    c.hardwareError()?.let {Note(it,orange)}
                                    Action("Print project ticket via USB",!busy && u.connected(c) && c.hardwareError()==null && c.error==null) {test(c)}
                                }
                            }
                        }
                    }
                }
                if(!setup) OutlinedButton({open("History")},Modifier.fillMaxWidth()) {Text("Ticket History")}
            }
        }
        Action(if(setup) "Save & open counter" else "Save settings",!busy && rideValid && c.error==null) {
            save(c.copy(ready=true),if(setup || ride!=null) r else null)
        }
    }
}
