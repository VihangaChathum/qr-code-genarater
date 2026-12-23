package lk.midway

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.unit.dp

private fun symbol(name:String,data:String)=ImageVector.Builder(name,24.dp,24.dp,24f,24f).apply {
    addPath(PathParser().parsePathString(data).toNodes(),stroke=SolidColor(Color.Black),
        strokeLineWidth=1.8f,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round)
}.build()

val Icons.Filled.Print by lazyIcon("Printer","M6 8V3H18V8 M6 17H3V8H21V17H18 M6 14H18V21H6Z M17 11H18")
val Icons.Filled.LocalPrintshop get()=Print
val Icons.Filled.NotificationsActive by lazyIcon("Alert","M6 17V12A6 6 0 0 1 18 12V17 M4 18H20 M11 21H13 M12 2V3 M3 5L5 7 M21 5L19 7 M9 13V11")
val Icons.Filled.Logout by lazyIcon("Exit","M10 4H4V20H10 M9 12H21 M16 7L21 12L16 17")
val Icons.Filled.QrCode by lazyIcon("QR","M3 3H9V9H3Z M15 3H21V9H15Z M3 15H9V21H3Z M14 14H17V17H21V21 M14 19V21H16 M21 14V15")
val Icons.Filled.Remove by lazyIcon("Minus","M5 12H19")
val Icons.Filled.ZoomIn by lazyIcon("Zoom in","M16 16L21 21 M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10 M7 10H13 M10 7V13")
val Icons.Filled.ZoomOut by lazyIcon("Zoom out","M16 16L21 21 M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10 M7 10H13")
private fun lazyIcon(name:String,path:String)=lazy {symbol(name,path)}
