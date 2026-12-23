package lk.midway

import android.graphics.Bitmap
import android.graphics.Color
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream

class ReceiptTest {
    private val c=Config()
    private val t=issue(c,Ride())
    private fun Bitmap.band(start:Int,end:Int)=Bitmap.createBitmap(this,0,start,width,end-start)
    private fun Bitmap.white()=(0 until height).all { y -> (0 until width).all { x -> getPixel(x,y)==Color.WHITE } }

    @Test fun sampleWithoutPrinter() {
        assertFalse(c.usb)
        assertFalse(t.valid)
        assertTrue(t.payload.startsWith("DEMO:NOT_VALID:"))
        assertNotEquals(t.payload,issue(c,Ride()).payload)
        for(width in listOf(5.8f,8f,7.35f)) for(length in listOf(5f,7f,10f,11f,12f,15f)) {
            val p=c.copy(width=width,length=length)
            val receipt=render(p,t)
            assertEquals(p.dots(width),receipt.image.width)
            assertEquals(p.dots(length),receipt.image.height)
            assertTrue(receipt.qrEnd in 1 until receipt.image.height)
        }
        assertEquals(639,c.dots(8f))
        val sample=render(c,t)
        val renamed=render(c,t.copy(name="SKY SWING"))
        assertFalse(sample.image.sameAs(renamed.image))
        val image=sample.image.band(0,sample.qrEnd)
        val pixels=IntArray(image.width*image.height)
        image.getPixels(pixels,0,image.width,0,0,image.width,image.height)
        val source=RGBLuminanceSource(image.width,image.height,pixels)
        assertEquals(t.payload,MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source))).text)
    }

    @Test fun fadeBoundaryAndLiveIsolation() {
        val page=render(c,t)
        val normal=render(c.copy(mode=1,density=0),t)
        val blank=render(c.copy(mode=2),t)
        val y=page.qrEnd
        assertTrue(page.image.band(0,y).sameAs(normal.image.band(0,y)))
        assertFalse(page.image.band(y,y+1).white())
        assertTrue(page.image.band(y+c.dots(c.fade),page.image.height).white())
        assertTrue(blank.image.band(y,page.image.height).white())
        val live=issue(c,Ride(),false)
        assertTrue(render(c,live).image.sameAs(render(c.copy(mode=0),live).image))
        assertFalse(render(c,live).image.band(y,page.image.height).white())
        assertFalse(render(c,live,true).image.sameAs(render(c,live).image))
    }

    @Test fun shortProjectLayout() {
        val project=c.copy(offset=0.4f)
        val page=render(project,t)
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        context.openFileOutput("project.png",0).use { export(render(c,t).image,c,false,it) }
        val changed=t.copy(id=429,cents=100,stamp="01/01/2000, 01:01:01")
        assertTrue(page.image.sameAs(render(project,changed).image))
        assertTrue(page.image.band(page.qrEnd,page.qrEnd+project.dots(project.offset)).white())
        assertFalse(page.image.sameAs(render(project,t,true).image))
        assertFalse(render(c.copy(mode=0),t).image.sameAs(render(c.copy(mode=0),changed).image))
    }

    @Test fun editableBrand() {
        val old=json.fromJson("""{"company":"MIDWAY RIDES"}""",Config::class.java)
        assertEquals("MIDWAY",old.projectBrand)
        val updated=old.copy(projectBrand="ORBIT")
        assertEquals("ORBIT CHRISTMAS CARNIVAL" to "ORBIT RIDES",updated.receiptNames(true))
        assertEquals("MIDWAY CHRISTMAS CARNIVAL" to "MIDWAY RIDES",updated.receiptNames(false))
        assertEquals("Expo" to "ORBIT · Wheels",updated.copy(event="Expo",company="Wheels").receiptNames(true))
        assertEquals("ORBIT Wheels",updated.copy(company="ORBIT Wheels").receiptNames(true).second)
        assertNotNull(updated.copy(projectBrand=" ").error)
        val restored=json.fromJson(json.toJson(updated),Config::class.java)
        val page=render(restored,t)
        assertFalse(page.image.sameAs(render(old,t).image))
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        context.openFileOutput("orbit.png",0).use { export(page.image,restored,false,it) }
        val pdf=ByteArrayOutputStream()
        export(page.image,restored,true,pdf)
        assertTrue(pdf.size()>1000)
    }

    @Test fun outputFormats() {
        val page=render(c,t)
        for(pdf in listOf(false,true)) {
            val out=ByteArrayOutputStream()
            export(page.image,c,pdf,out)
            assertTrue(out.size()>1000)
        }
        assertNull(c.hardwareError())
        assertNotNull(c.copy(width=5.8f).hardwareError())
        val chunks=mutableListOf<ByteArray>()
        raster(page.image,c) {chunks.add(it)}
        assertArrayEquals(byteArrayOf(27,64),chunks.first())
        assertEquals(72,chunks[1][4].toInt())
    }

    @Test fun ledgerDoesNotRecycleVoids()=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(context,LocalDb::class.java).build()
        try {
            val dao=db.ledger()
            val live=issue(c,Ride(),false)
            val id=dao.insert(live)
            dao.status(id,"Sent")
            dao.duplicate(id)
            dao.insert(t)
            assertEquals(1,dao.history().first().count {it.valid})
            dao.voidTicket(id)
            assertTrue(dao.insert(issue(c,Ride(),false))>id)
            assertEquals(0,dao.history().first().count {it.valid})
        } finally {db.close()}
    }
}
