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
import androidx.compose.animation.core.*
import android.widget.Toast

@Composable fun receiptState(c:Config,t:Ticket,duplicate:Boolean=false):Receipt? {
    var page by remember(c,t,duplicate) { mutableStateOf<Receipt?>(null) }
    LaunchedEffect(c,t,duplicate) {
        if(c.error==null) page=withContext(Dispatchers.Default) { render(c,t,duplicate) }
    }
    return page
}

@Composable fun Mini(c:Config,r:Ride) {
    val t=remember(r,c.counter) { issue(c,r) }
    val page=receiptState(c,t)
    Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.width(112.dp).height(156.dp),contentAlignment=Alignment.Center) {
            if(page!=null) Image(page.image.asImageBitmap(),"Live sample",Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f)) {
            Note("SAMPLE — NOT VALID",green)
            Note(c.dimensions)
            Note(r.name+"  ·  "+money(r.cents))
            (c.error ?: page?.warning)?.let { Note(it,orange) }
        }
    }
}

@Composable fun Preview(c:Config,t:Ticket,duplicate:Boolean,busy:Boolean,regen:()->Unit,edit:()->Unit,back:()->Unit) {
    check(t.sample)
    val page=receiptState(c,t,duplicate)
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var zoom by remember { mutableFloatStateOf(1f) }
    var feed by remember { mutableIntStateOf(0) }
    val progress=remember { Animatable(0f) }
    LaunchedEffect(page,feed) {
        progress.snapTo(0f)
        if(page!=null) progress.animateTo(1f,tween(560))
    }
    fun save(uri:android.net.Uri?,pdf:Boolean) {
        if(uri==null || page==null) return
        scope.launch {
            val result=runCatching {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri)).use { export(page.image,c,pdf,it) }
                }
            }
            Toast.makeText(context,if(result.isSuccess) "Sample saved" else "Could not save file",Toast.LENGTH_SHORT).show()
        }
    }
    val png=rememberLauncherForActivityResult(CreateDocument("image/png")) {save(it,false)}
    val pdf=rememberLauncherForActivityResult(CreateDocument("application/pdf")) {save(it,true)}
    Column(Modifier.fillMaxSize().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(back) { Icon(Icons.Default.ArrowBack,"Back") }
            Column(Modifier.weight(1f)) { Heading("Sample preview");Note(c.dimensions) }
            IconButton({zoom=maxOf(.5f,zoom-.25f)}) {Icon(Icons.Default.ZoomOut,"Zoom out")}
            IconButton({zoom=minOf(4f,zoom+.25f)}) {Icon(Icons.Default.ZoomIn,"Zoom in")}
        }
        page?.warning?.let {Note(it,orange)}
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(round).background(Color(0xFF262D38))) {
            val width=minOf(maxWidth-28.dp,(maxHeight-28.dp)*c.width/c.length).coerceAtLeast(100.dp)*zoom
            if(page!=null) Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())
                .padding(14.dp).sizeIn(minWidth=maxWidth-28.dp,minHeight=maxHeight-28.dp),contentAlignment=Alignment.Center) {
                Image(page.image.asImageBitmap(),"Sample ${t.name}",Modifier.width(width).aspectRatio(c.width/c.length)
                    .graphicsLayer { translationY=(progress.value-1f)*size.height }.shadow(9.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Action("Print Sample",page!=null && !progress.isRunning) {feed++}
        Row {
            TextButton(regen,Modifier.weight(1.35f),enabled=!busy) {Text("Regenerate Sample")}
            TextButton({png.launch("${t.number}.png")},Modifier.weight(1f),enabled=page!=null) {Text("Save as PNG")}
            TextButton({pdf.launch("${t.number}.pdf")},Modifier.weight(1f),enabled=page!=null) {Text("Save as PDF")}
        }
        Row {
            OutlinedButton(edit) { Text("Edit Ticket") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(back) { Text("Back to Counter") }
        }
    }
}
