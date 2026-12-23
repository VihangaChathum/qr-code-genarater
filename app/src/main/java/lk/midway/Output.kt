package lk.midway

import android.graphics.*
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import kotlin.math.roundToInt

fun export(image:Bitmap,c:Config,pdf:Boolean,out:OutputStream) {
    if(!pdf) {
        check(image.compress(Bitmap.CompressFormat.PNG,100,out))
        return
    }
    val doc=PdfDocument()
    try {
        val w=(c.width*72/2.54).roundToInt()
        val h=(c.length*72/2.54).roundToInt()
        val page=doc.startPage(PdfDocument.PageInfo.Builder(w,h,1).create())
        page.canvas.drawBitmap(image,null,Rect(0,0,w,h),null)
        doc.finishPage(page)
        doc.writeTo(out)
    } finally { doc.close() }
}

fun Config.hardwareError():String? = when {
    roll!=width -> "Paper must match the configured roll"
    dpi!=printerDpi -> "Match ticket DPI to printer DPI"
    printable%8!=0 || printable>dots(width) -> "Printable dots must fit roll and be divisible by 8"
    minOf(dots(left),dots(right))<(dots(width)-printable+1)/2 -> "Increase side margins for this print head"
    else -> null
}

/** GS v 0, normal density, bounded strips. Never retry a partially delivered job. */
fun raster(image:Bitmap,c:Config,send:(ByteArray)->Unit) {
    require(c.hardwareError()==null)
    val bytes=c.printable/8
    val x=(image.width-c.printable)/2
    val row=IntArray(c.printable)
    send(byteArrayOf(27,64))
    for(y in 0 until image.height step 64) {
        val n=minOf(64,image.height-y)
        val data=ByteArray(8+bytes*n)
        byteArrayOf(29,118,48,0,bytes.toByte(),(bytes shr 8).toByte(),n.toByte(),0).copyInto(data)
        repeat(n) { j ->
            image.getPixels(row,0,row.size,x,y+j,row.size,1)
            for(i in row.indices) {
                val index=8+j*bytes+i/8
                val threshold=96+((i*13+j*7)%16)*9
                if(Color.red(row[i])<threshold) data[index]=(data[index].toInt() or (128 shr (i%8))).toByte()
            }
        }
        send(data)
    }
    var remaining=c.dots(c.feed)
    while(remaining>0) {
        send(byteArrayOf(27,74,minOf(255,remaining).toByte()))
        remaining-=255
    }
}
