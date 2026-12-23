package lk.midway

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.random.Random

/** Replace only the sample area beyond the QR quiet zone. */
fun simulate(page:Bitmap, qrEnd:Int, c:Config, seed:Int) {
    if(c.mode==0) return
    val w=page.width
    val start=qrEnd + if(c.mode==1) c.dots(c.offset) else 0
    val length=c.dots(c.fade).coerceAtLeast(1)
    val rng=Random(seed)
    val row=IntArray(w)
    val variation=c.random/100f
    val grain=c.noise/100f
    val streak=c.streak/100f
    val head=FloatArray(w) { (rng.nextFloat()-.5f)*variation*.23f }
    var band=0f
    for(y in start until page.height) {
        row.fill(Color.WHITE)
        if(c.mode==1 && y-start<length && c.density>0) {
            val t=(y-start)/length.toFloat()
            val power=if(c.reverse) t else 1f-t
            band=band*.66f+(rng.nextFloat()-.5f)*.32f
            val line=streak*(band+(rng.nextFloat()-.5f)*.48f)
            var run=0f
            var gap=0
            for(x in 0 until w) {
                if(rng.nextFloat()<.055f) run=(rng.nextFloat()-.5f)*streak*.42f
                if(rng.nextFloat()<variation*.003f) gap=rng.nextInt(2,10)
                val d=power+(head[x]+run+line)*power*(1.15f-power)*3f
                val threshold=.5f+(rng.nextFloat()-.5f)*(.45f+grain*.65f)
                if(gap--<=0 && d.coerceIn(0f,1f)*c.density/100f>threshold) row[x]=Color.BLACK
            }
        }
        page.setPixels(row,0,w,0,y,w,1)
    }
}
