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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.vector.ImageVector

val green=Color(0xFF00E59B)
val orange=Color(0xFFFFB945)
val red=Color(0xFFFF4266)
val navy=Color(0xFF0D1017)
val panel=Color(0xFF191E29)
val muted=Color(0xFFACB5C8)
val edge=Color(0xFF323949)
val round=RoundedCornerShape(18.dp)
val theme=darkColorScheme(primary=green,onPrimary=navy,background=navy,surface=panel,onSurface=Color.White,outline=edge)

@Composable fun Stack(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}
@Composable fun Panel(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().background(panel,round).border(1.dp,edge,round).padding(14.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Heading(s:String)=Text(s,fontWeight=FontWeight.Bold,fontSize=21.sp)
@Composable fun Note(s:String,tint:Color=muted)=Text(s,color=tint,fontSize=13.sp)
@Composable fun Action(s:String,enabled:Boolean=true,click:()->Unit) {
    Button(click,Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=enabled,shape=RoundedCornerShape(14.dp)) {
        Text(s,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
    }
}
@Composable fun Tool(icon:ImageVector,label:String,color:Color,click:()->Unit) {
    IconButton(click,Modifier.size(42.dp).background(if(color==red) red else panel,RoundedCornerShape(12.dp))) {
        Icon(icon,label,tint=if(color==red) Color.White else color)
    }
}
@Composable fun Toggle(title:String,on:Boolean,change:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(title,Modifier.weight(1f))
        Switch(on,change)
    }
}
@Composable fun Field(title:String,s:String,max:Int=50,numeric:Boolean=false,invalid:Boolean=false,change:(String)->Unit) {
    OutlinedTextField(s,{ if(it.length<=max) change(it) },Modifier.fillMaxWidth(),label={Text(title)},
        singleLine=true,isError=invalid,shape=RoundedCornerShape(12.dp),
        keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text))
}

@Composable fun Step(title:String,v:Float,min:Float,max:Float,step:Float=.1f,change:(Float)->Unit) {
    fun fmt(n:Float)=java.math.BigDecimal(n.toString()).setScale(2,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    var raw by remember { mutableStateOf(fmt(v)) }
    LaunchedEffect(v) { if(raw.toFloatOrNull()!=v) raw=fmt(v) }
    fun valid(n:Float?)=n!=null && n in min..max && (step<1 || n%1f==0f)
    fun adjust(by:Float) {
        raw=fmt((v+by).coerceIn(min,max))
        change(raw.toFloat())
    }
    Row(verticalAlignment=Alignment.CenterVertically) {
        IconButton({adjust(-step)}) { Icon(Icons.Default.Remove,"Decrease $title") }
        Box(Modifier.weight(1f)) {
            Field(title,raw,8,true,!valid(raw.toFloatOrNull())) {
                raw=it
                it.toFloatOrNull()?.takeIf(::valid)?.let(change)
            }
        }
        IconButton({adjust(step)}) { Icon(Icons.Default.Add,"Increase $title") }
    }
    if(!valid(raw.toFloatOrNull())) Note("Use $min to $max • keeping $v",orange)
}

@Composable fun Confirm(message:String,dismiss:()->Unit,accept:()->Unit) {
    AlertDialog(onDismissRequest=dismiss,title={Text(message)},confirmButton={
        TextButton(accept) { Text("Confirm",color=orange) }
    },dismissButton={TextButton(dismiss) { Text("Cancel") }})
}

@Composable fun Status(c:Config,u:Usb) {
    when {
        !c.usb -> Note("●  Project Mode",orange)
        u.connected(c) -> Note("●  Printer Connected",green)
        else -> Note("●  Printer Disconnected",red)
    }
}
