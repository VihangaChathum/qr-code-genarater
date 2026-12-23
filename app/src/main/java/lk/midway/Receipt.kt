package lk.midway

import android.graphics.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.*

data class Receipt(val image:Bitmap,val qrEnd:Int,val warning:String?)

fun render(c:Config,t:Ticket,duplicate:Boolean=false):Receipt {
    require(c.error==null)
    val w=c.dots(c.width)
    val h=c.dots(c.length)
    val x=c.dots(c.left)
    val area=w-x-c.dots(c.right)
    val room=h-c.dots(c.top)-c.dots(c.bottom)
    val page=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(page)
    canvas.drawColor(Color.WHITE)
    val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign=Paint.Align.CENTER
        typeface=Typeface.MONOSPACE
    }
    // Only project output uses the short layout. Keep old saved profiles intact.
    val project=t.sample && c.mode!=0
    val (event,company)=c.receiptNames(project)
    val title=event.uppercase().split(" ")
    val cut=if(event.length>20 && title.size>1) title.indices.drop(1).minBy {
        abs(title.take(it).joinToString(" ").length-19)
    } else title.size
    val lines=buildList<Pair<String,Float>> {
        if(t.sample && !project) add("PROJECT RECEIPT" to 12f)
        if(duplicate) add("DUPLICATE" to 12f)
        add(title.take(cut).joinToString(" ") to c.header)
        if(cut<title.size) add(title.drop(cut).joinToString(" ") to c.header)
        for(s in listOf(c.year,c.dates,company)) add(s to c.font)
        add("" to 7f)
        add(t.name.uppercase() to c.game)
        add("CUSTOMER RECEIPT" to c.font)
        add("" to 0f)
        if(project) return@buildList
        add("No." to c.font)
        add(t.number to c.game)
        add("TICKET CODE" to c.font)
        add(t.ref to c.game)
        add((money(t.cents)+" - CASH") to c.font)
        add(t.stamp to c.font)
        add("" to 5f)
        if(c.footer.isNotBlank()) add(c.footer to c.font)
    }
    val unit=c.dpi/72f
    val reserved=if(project) c.dots(if(c.mode==1) min(c.fade+c.offset,c.length*.32f) else c.length*.25f) else 0
    val requested=lines.sumOf { it.second.toDouble() }.toFloat()*unit*c.spacing + c.dots(c.qr)
    val fit=min(1f,(room-reserved.coerceAtMost(room/3))/requested)
    var y=c.dots(c.top).toFloat()
    var end=0
    var warn=if(fit<.99f) "Layout reduced to ${(fit*100).toInt()}% to fit length" else null
    for((s,pt) in lines) {
        val height=pt*unit*fit*c.spacing
        if(pt==0f) {
            val size=min(area,(c.dots(c.qr)*fit).roundToInt())
            val matrix=QRCodeWriter().encode(t.payload,BarcodeFormat.QR_CODE,0,0)
            val module=size/matrix.width
            if(module<3 || size<c.dots(c.qr)*fit-1) warn="QR reduced • increase paper or QR size"
            val side=max(1,module)
            ink.color=Color.BLACK
            val left=x+(area-matrix.width*side)/2
            val top=y.roundToInt()+(size-matrix.height*side)/2
            for(j in 0 until matrix.height) for(i in 0 until matrix.width) if(matrix[i,j]) {
                val a=left+i*side
                val b=top+j*side
                canvas.drawRect(Rect(a,b,a+side,b+side),ink)
            }
            y+=size
            end=y.roundToInt()
        } else if(s.isEmpty()) {
            ink.color=Color.BLACK
            val dash=max(3,(unit*4).roundToInt())
            for(i in 0 until area step dash) for(k in if(end==0) listOf(.28f,.72f) else listOf(.5f)) {
                canvas.drawRect((x+i).toFloat(),y+k*height,x+min(area.toFloat(),i+dash*.66f),y+k*height+max(1f,unit*.7f),ink)
            }
            y+=height
        } else {
            val label=s=="PROJECT RECEIPT" || s=="DUPLICATE"
            val shade=if(label) 0 else (100-c.darkness)*2
            ink.color=Color.rgb(shade,shade,shade)
            ink.isFakeBoldText=label || pt>=c.header || pt==c.game
            ink.textSize=pt*unit*fit
            ink.textScaleX=.76f
            ink.textScaleX*=min(1f,area/ink.measureText(s))
            if(ink.textScaleX<.36f || ink.textSize<12) warn="Text too small • shorten text or increase paper size"
            canvas.drawText(s,x+area/2f,y+(height-ink.ascent()-ink.descent())/2,ink)
            y+=height
        }
    }
    if(t.sample && c.mode==1 && end+c.dots(c.offset)>=h) warn="Start position is beyond the paper"
    if(t.sample) simulate(page,end,c,t.code.hashCode())
    return Receipt(page,end,warn)
}

internal fun Config.receiptNames(project:Boolean):Pair<String,String> {
    if(!project) return event.trim() to company
    val brand=projectBrand.trim()
    val title=when {
        event.trim().equals("GALLE FACE CHRISTMAS CARNIVAL",true) -> "$brand CHRISTMAS CARNIVAL"
        event.trim().equals("MIDWAY CHRISTMAS CARNIVAL",true) -> "$brand CHRISTMAS CARNIVAL"
        else -> event.trim()
    }
    val operator=company.trim()
    val line=when {
        operator.equals("DC CARNIVAL RIDES",true) -> "$brand RIDES"
        operator.equals("MIDWAY",true) -> brand
        operator.startsWith("MIDWAY ",true) -> brand+operator.drop(6)
        operator.equals(brand,true) || operator.startsWith("$brand ",true) -> operator
        else -> "$brand · $operator"
    }
    return title to line
}
