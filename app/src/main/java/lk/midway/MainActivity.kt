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
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.room.Room
import androidx.compose.ui.platform.LocalView

class MainActivity:ComponentActivity() {
    private val usb by lazy { Usb(this) }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        usb.start()
        val dao=database(applicationContext).ledger()
        setContent {
            MaterialTheme(colorScheme=lk.midway.theme) {
                Surface(Modifier.fillMaxSize(),color=navy,contentColor=Color.White) {
                    Box(Modifier.safeDrawingPadding().imePadding()) { App(dao,usb) {finish()} }
                }
            }
        }
    }
    override fun onResume() {super.onResume();usb.scan()}
    override fun onDestroy() {unregisterReceiver(usb);super.onDestroy()}

    companion object {
        private var instance:LocalDb?=null
        @Synchronized fun database(ctx:android.content.Context)=instance ?:
            Room.databaseBuilder(ctx,LocalDb::class.java,"tickets.db").build().also {instance=it}
    }
}

@Composable fun App(db:Ledger,u:Usb,exit:()->Unit) {
    val ctx=LocalContext.current
    val config by remember {ctx.settings()}.collectAsState(initial=null)
    val library by remember {db.rides()}.collectAsState(initial=null)
    val history by remember {db.history()}.collectAsState(initial=emptyList())
    val c=config ?: return
    val rides=library ?: return
    val ride=rides.find { it.enabled && it.id==c.active } ?: rides.firstOrNull {it.enabled}
    val view=LocalView.current
    SideEffect {view.keepScreenOn=c.keepAwake}
    val scope=rememberCoroutineScope()
    var screen by remember {mutableStateOf("Counter")}
    var busy by remember {mutableStateOf(false)}
    var lastTap by remember {mutableLongStateOf(-2000L)}
    var sample by remember {mutableStateOf<Ticket?>(null)}
    var copy by remember {mutableStateOf(false)}
    var voiding by remember {mutableStateOf<Ticket?>(null)}
    var exiting by remember {mutableStateOf(false)}
    fun message(s:String) {Toast.makeText(ctx,s,Toast.LENGTH_LONG).show()}
    fun task(action:suspend ()->Unit) {
        if(busy) return
        busy=true
        scope.launch {
            try {action()} catch(e:Exception) {
                if(e is CancellationException) throw e
                message(e.message ?: "Operation failed")
            } finally {busy=false}
        }
    }
    fun open(target:String) {
        when(target) {
            "Refresh" -> {u.scan();message("Counter refreshed")}
            "Exit" -> exiting=true
            else -> screen=target
        }
    }
    fun home() {screen="Counter"}
    fun print(isSample:Boolean,original:Ticket?=null,test:Config?=null) {
        val time=SystemClock.elapsedRealtime()
        if(busy || time-lastTap<900) return
        lastTap=time
        task {
            val cfg=test ?: original?.let {json.fromJson(it.profile,Config::class.java)} ?: c
            val raw=original ?: issue(cfg,ride ?: Ride(name="TEST"),isSample)
            if(isSample && test==null) {
                sample=original ?: raw.copy(id=db.insert(raw))
                copy=original!=null
                if(original!=null) db.duplicate(original.id)
                screen="Preview"
                return@task
            }
            val printer=test ?: c
            check(printer.usb && u.connected(printer)) {"Select a connected USB printer first"}
            val layout=cfg.copy(device=printer.device,roll=printer.roll,printable=printer.printable,printerDpi=printer.printerDpi,mode=if(test!=null) cfg.mode else 0)
            layout.hardwareError()?.let {error(it)}
            val t=if(original!=null || test!=null) raw else raw.copy(id=db.insert(raw))
            try {
                withContext(Dispatchers.IO) {
                    val page=render(layout,t,original!=null)
                    check(page.warning==null || page.warning.startsWith("Layout reduced")) {page.warning.orEmpty()}
                    u.send(layout,page)
                }
                if(test==null) {
                    if(original!=null) db.duplicate(t.id)
                    if(t.status!="Confirmed") db.status(t.id,"Sent")
                }
                message("Sent to printer • check paper")
            } catch(e:Exception) {
                if(original==null && test==null) db.status(t.id,"Failed")
                throw e
            }
        }
    }
    val route=if(!c.ready) "Setup" else screen
    BackHandler(route!="Counter" && c.ready) {if(route!="Locked") home()}
    key(route) {
        when(route) {
            "Counter" -> Counter(c,ride,history.firstOrNull(),u,busy,::open,{print(it)},
                {task {db.status(it.id,"Confirmed")}},{voiding=it})
            "Games" -> Games(rides,ride?.id.orEmpty(),{r,select ->
                task {
                    db.save(r)
                    if(select || ride==null) ctx.persist(c.copy(active=r.id))
                    if(select) home()
                }
            },{task {db.remove(it)}},::home)
            "History" -> History(history,busy,::home,{print(it.sample,it)},{voiding=it})
            "Locked" -> Box(Modifier.fillMaxSize().padding(32.dp),contentAlignment=Alignment.Center) {
                Action("Unlock counter") {home()}
            }
            "Preview" -> sample?.let { t ->
                Preview(json.fromJson(t.profile,Config::class.java),t,copy,busy,
                    {if(ride!=null) print(true) else open("Games")},{open("Edit")},::home)
            }
            else -> Editor(c,ride,route=="Printer",u,busy,{updated,r ->
                task {
                    if(r!=null) db.save(r)
                    val saved=updated.copy(active=r?.id.orEmpty())
                    ctx.persist(saved)
                    if(route=="Edit" && r!=null) {
                        val next=issue(saved,r)
                        sample=next.copy(id=db.insert(next))
                        copy=false
                        screen="Preview"
                    } else home()
                }
            },::open,{print(true,test=it)})
        }
    }
    voiding?.let {t -> Confirm("Void ${t.number} permanently?",{voiding=null}) {
        task {db.voidTicket(t.id)}
        voiding=null
    }}
    if(exiting) Confirm("Close this offline session?",{exiting=false},exit)
}
