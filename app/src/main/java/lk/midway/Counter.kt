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

@Composable fun Counter(c:Config,ride:Ride?,last:Ticket?,u:Usb,busy:Boolean,
    open:(String)->Unit,print:(Boolean)->Unit,confirm:(Ticket)->Unit,void:(Ticket)->Unit) {
    var alert by remember { mutableStateOf(false) }
    val sample=!c.usb || !u.connected(c)
    if(alert) AlertDialog(onDismissRequest={alert=false},title={Text("Counter alerts")},text={
        Column {
            Status(c,u)
            Text(when {
                ride==null -> "Enable a ride in Game Settings."
                last?.status in listOf("Pending","Failed") -> "Check the last print before issuing a new ticket."
                sample -> "Project QR codes are for preview only. No sale is recorded."
                else -> c.hardwareError() ?: "USB mode • each tap issues a live ticket."
            })
        }
    },confirmButton={TextButton({ alert=false;open("History") }) { Text("History") }},
        dismissButton={TextButton({alert=false}) { Text("Close") }})
    BoxWithConstraints {
        val cardHeight=(maxHeight-390.dp).coerceIn(280.dp,maxOf(300.dp,maxWidth*1.28f))
        Stack {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text("COUNTER  ${c.counter}",Modifier.border(1.dp,green.copy(.5f),round).clickable { open("Settings") }
                    .padding(7.dp,8.dp),fontSize=11.sp,color=green,fontWeight=FontWeight.Bold)
                Tool(Icons.Default.NotificationsActive,"Alerts",red) { alert=true }
                Tool(Icons.Default.Print,"Printer",if(!c.usb) orange else if(sample) red else green) { open("Printer") }
                Tool(Icons.Default.LocalPrintshop,"Print ticket",Color.White) { if(!busy && ride!=null) print(sample) }
                Tool(Icons.Default.Refresh,"Refresh USB",orange) { open("Refresh") }
                Tool(Icons.Default.Lock,"Lock",green) { open("Locked") }
                Tool(Icons.Default.Logout,"Logout",Color.White) { open("Exit") }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Status(c,u)
                TextButton({open("History")}) { Text("History") }
                TextButton({open("Settings")}) { Icon(Icons.Default.Settings,null,Modifier.size(18.dp));Text(" Settings") }
            }
            Panel {
                Note(if(last==null) "Last ticket    •    No tickets yet" else
                    "Last ticket No. ${last.number}  ·  #${last.ref} — ${last.name}  ·  ${if(last.voided) "VOID" else last.status}",Color.White)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    TextButton({last?.let(confirm)},enabled=last!=null && !busy && !last.voided && last.status!="Confirmed") {Text("Printed fine")}
                    OutlinedButton({last?.let(void)},enabled=last!=null && !busy && !last.voided,border=BorderStroke(1.dp,orange.copy(.55f))) {
                        Text("Didn't print — void",color=if(last!=null && !last.voided) orange else muted)
                    }
                }
            }
            Text("TAP A RIDE TO SELL A TICKET",Modifier.align(Alignment.CenterHorizontally),letterSpacing=2.sp,fontSize=11.sp,fontWeight=FontWeight.Bold)
            if(ride==null) Action("Choose a ride") {open("Games")} else {
                Box(Modifier.fillMaxWidth().height(cardHeight).clip(round).border(1.dp,edge,round).clickable(!busy) { print(sample) }) {
                    RideImage(ride,Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent,.42f to Color.Transparent,1f to navy)))
                    Text(ride.name.uppercase(),Modifier.padding(12.dp).background(navy.copy(.8f),round).padding(12.dp,8.dp),fontSize=12.sp,fontWeight=FontWeight.Bold)
                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.QrCode,null,Modifier.size(18.dp)); Note("  QR",Color.White) }
                        Heading(ride.name)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.Bottom) {
                            Text(money(ride.cents).removeSuffix(".00"),color=green,fontSize=29.sp,fontWeight=FontWeight.Black)
                            Note(last?.number ?: "C${c.counter}")
                        }
                    }
                }
                Action(if(c.usb && sample) "PREVIEW TICKET" else "PRINT TICKET",!busy) { print(sample) }
                OutlinedButton({open("Games")},Modifier.fillMaxWidth()) {Text("Change or edit ride")}
            }
        }
    }
}

@Composable fun RideImage(r:Ride,m:Modifier) {
    AsyncImage(model=if(r.photo.isEmpty()) R.drawable.ride else r.photo,contentDescription=r.name,modifier=m,
        error=androidx.compose.ui.res.painterResource(R.drawable.ride),contentScale=ContentScale.Crop)
}
