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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

@Composable fun History(tickets:List<Ticket>,busy:Boolean,back:()->Unit,reprint:(Ticket)->Unit,void:(Ticket)->Unit) {
    val today=now().take(10)
    var date by remember {mutableStateOf("")}
    var search by remember {mutableStateOf("")}
    val day=date.ifBlank {today}
    val daily=tickets.filter { !it.sample && it.stamp.startsWith(day) }
    val valid=daily.filter { it.valid }
    val filtered=tickets.filter {
        it.stamp.startsWith(date) && "${it.name} ${it.number} ${it.ref} ${it.status}".contains(search.trim(),true)
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(back) {Text("← Counter")}
            Heading("Ticket History")
            Field("Search number, code or ride",search) {search=it}
            Field("Filter date • dd/MM/yyyy",date,10) {date=it}
        }
        item {
            Panel {
                Note("LIVE SALES  •  $day")
                Heading(money(valid.sumOf {it.cents}))
                Note("${valid.size} valid   /   ${daily.count {it.voided}} voided   /   ${daily.count {!it.valid && !it.voided}} unresolved")
            }
        }
        if(filtered.isEmpty()) item {Note("No matching tickets")}
        items(filtered,key={it.id}) {t ->
            Panel {
                Note("${t.number}    #${t.ref}    ${if(t.sample) "PROJECT" else "LIVE"}",if(t.sample) orange else green)
                Heading(t.name+"   "+money(t.cents))
                Note("${t.stamp}  ·  Counter ${t.counter}")
                Note("${t.status}  ·  ${if(t.voided) "VOID" else "Not voided"}  ·  ${t.copies} duplicates")
                if(!t.voided) Row {
                    TextButton({reprint(t)},enabled=!busy) {Text("Reprint duplicate")}
                    TextButton({void(t)},enabled=!busy) {Text("Void",color=orange)}
                }
            }
        }
    }
}
