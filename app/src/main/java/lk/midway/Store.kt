package lk.midway

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import com.google.gson.Gson
import kotlinx.coroutines.flow.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.*
import kotlin.math.roundToInt

val json = Gson()
val Context.store by preferencesDataStore("counter")
val configKey = stringPreferencesKey("profile")
fun Context.settings() = store.data.map { it[configKey]?.let { raw -> readSettings(raw) } ?: Config() }
suspend fun Context.persist(c: Config) = store.edit { it[configKey] = json.toJson(c) }

data class Config(
    val namesVersion:Int=3, val projectBrand:String="OGF FACE CHRISTMAS CARNIVAL",
    val projectCompany:String="VC CARNIVAL RIDES", val ready:Boolean=false, val event:String="MIDWAY CHRISTMAS CARNIVAL",
    val year:String="2026", val dates:String="28th Nov - 3rd Jan", val company:String="MIDWAY RIDES",
    val footer:String="Keep this ticket - hand it to the ride operator.", val counter:String="4",
    val active:String="", val width:Float=8f, val length:Float=11f, val dpi:Int=203,
    val top:Float=.35f, val bottom:Float=.25f, val left:Float=.45f, val right:Float=.45f,
    val font:Float=10.5f, val header:Float=14.5f, val game:Float=21f, val qr:Float=3f,
    val spacing:Float=1f, val darkness:Int=100, val feed:Float=.4f,
    val mode:Int=1, val density:Int=100, val fade:Float=2.8f, val offset:Float=0f,
    val streak:Int=65, val noise:Int=55, val random:Int=65, val reverse:Boolean=false,
    val usb:Boolean=false, val device:String="", val roll:Float=8f, val printable:Int=576,
    val printerDpi:Int=203, val keepAwake:Boolean=true
) {
    fun dots(cm:Float) = (cm / 2.54 * dpi).roundToInt()
    val dimensions get() = "$width × $length cm  ·  $dpi dpi"
    val error get() = when {
        projectBrand.isBlank() -> "Enter a brand name"
        projectCompany.isBlank() -> "Enter a company name"
        listOf(event,dates,company).any { it.isBlank() } -> "Enter event, dates and company"
        !year.matches(Regex("[0-9]{4}")) -> "Use a four-digit year"
        !counter.matches(Regex("[1-9][0-9]{0,3}")) -> "Counter must be 1–9999"
        width-left-right < 3 || length-top-bottom < 4 -> "Leave at least 3 × 4 cm inside margins"
        else -> null
    }
}

@Entity
data class Ride(@PrimaryKey val id:String=UUID.randomUUID().toString(), val name:String="TEMPEST",
    val cents:Long=50000, val photo:String="", val enabled:Boolean=true)

fun money(cents:Long) = String.format(Locale.US,"Rs. %d.%02d", cents/100,cents%100)
fun now() = ZonedDateTime.now(ZoneId.of("Asia/Colombo")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm:ss",Locale.US))

@Entity(indices=[Index(value=["code"],unique=true)])
data class Ticket(@PrimaryKey(autoGenerate=true) val id:Long=0, val code:String=UUID.randomUUID().toString(),
    val name:String, val cents:Long, val counter:String, val stamp:String=now(),
    val sample:Boolean, val profile:String, val status:String=if(sample) "Preview" else "Pending",
    val voided:Boolean=false, val copies:Int=0) {
    val number get() = (if(sample) "S" else "M") + "C$counter-" + id.toString().padStart(4,'0')
    val ref get() = code.take(8).uppercase()
    val payload get() = (if(sample) "DEMO:NOT_VALID:" else "MIDWAY:") + code
    val valid get() = !sample && !voided && status in listOf("Sent","Confirmed")
}
fun issue(c:Config,r:Ride,sample:Boolean=true) = Ticket(name=r.name,cents=r.cents,counter=c.counter,sample=sample,profile=json.toJson(c))

@Dao
interface Ledger {
    @Query("SELECT * FROM Ride ORDER BY name") fun rides():Flow<List<Ride>>
    @Upsert suspend fun save(r:Ride)
    @Delete suspend fun remove(r:Ride)
    @Query("SELECT * FROM Ticket ORDER BY id DESC") fun history():Flow<List<Ticket>>
    @Insert suspend fun insert(t:Ticket):Long
    @Query("UPDATE Ticket SET voided=1 WHERE id=:id") suspend fun voidTicket(id:Long)
    @Query("UPDATE Ticket SET status=:status WHERE id=:id AND voided=0") suspend fun status(id:Long,status:String)
    @Query("UPDATE Ticket SET copies=copies+1 WHERE id=:id AND voided=0") suspend fun duplicate(id:Long)
}
@Database(entities=[Ride::class,Ticket::class],version=1,exportSchema=false)
abstract class LocalDb:RoomDatabase() { abstract fun ledger():Ledger }

// Upgrade only the current settings. Saved tickets keep their original profile.
internal fun readSettings(raw:String):Config {
    val obj=com.google.gson.JsonParser.parseString(raw).asJsonObject
    val saved=json.fromJson(obj,Config::class.java)
    if(obj.has("namesVersion")) {
        if(saved.namesVersion>=3) return saved
        val current=Config()
        return saved.copy(
            namesVersion=current.namesVersion,
            projectBrand=if(saved.projectBrand=="ORBIT CARNIVAL") current.projectBrand else saved.projectBrand,
            projectCompany=if(saved.projectCompany=="STARLIGHT RIDES") current.projectCompany else saved.projectCompany
        )
    }
    val defaults=Config()
    val brand=when {
        obj.has("projectCompany") -> saved.projectBrand
        obj.has("projectBrand") && !saved.projectBrand.equals("MIDWAY",true) -> saved.projectBrand
        !saved.event.equals(defaults.event,true) -> saved.event
        else -> defaults.projectBrand
    }
    val operator=when {
        obj.has("projectCompany") -> saved.projectCompany
        saved.company.equals(defaults.company,true) -> defaults.projectCompany
        else -> saved.company
    }
    // Migrate each previous default independently. Future edits always win.
    return saved.copy(
        projectBrand=if(brand=="GALLE FACE CHRISTMAS CARNIVAL") defaults.projectBrand else brand,
        projectCompany=if(operator=="DC CARNIVAL RIDES") defaults.projectCompany else operator
    )
}
