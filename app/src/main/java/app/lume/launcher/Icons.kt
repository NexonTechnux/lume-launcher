package app.lume.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

/** A small hand-drawn icon set, so the launcher needs no icon dependency. */
enum class LIcon {
    SEARCH, CLOSE, CHECK, CHEVRON_RIGHT, CHEVRON_LEFT, CHEVRON_DOWN, SUN, MOON, PALETTE,
    IMAGE, GRID, GESTURE, GLOBE, INFO, LOCK, SPARKLE, SETTINGS, PHONE, MESSAGE, CAMERA,
    BROWSER, MUSIC, MAIL, CALENDAR, NOTES, WEATHER, PHOTOS, CALCULATOR, FILES, STORE,
    CLOCK, HOME, SHIELD, HEART,
}

@Composable
fun LumeIcon(icon: LIcon, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) { drawGlyph(icon, tint) }
    }
}

fun DrawScope.drawGlyph(icon: LIcon, color: Color) {
    val sw = 1.7f
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = sw, cap = StrokeCap.Round)
    fun poly(vararg points: Float, close: Boolean = false, fill: Boolean = false) {
        val p = Path()
        var i = 0
        while (i < points.size) {
            if (i == 0) p.moveTo(points[i], points[i + 1]) else p.lineTo(points[i], points[i + 1])
            i += 2
        }
        if (close) p.close()
        if (fill) drawPath(p, color) else drawPath(p, color, style = stroke)
    }
    fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) {
        if (fill) drawCircle(color, r, Offset(cx, cy))
        else drawCircle(color, r, Offset(cx, cy), style = stroke)
    }
    fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float) =
        drawArc(color, start, sweep, false, Offset(x, y), Size(w, h), style = stroke)

    when (icon) {
        LIcon.SEARCH -> { circle(10.5f, 10.5f, 6f); line(15f, 15f, 20f, 20f) }
        LIcon.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        LIcon.CHECK -> poly(5f, 12.5f, 10f, 17.5f, 19f, 7.5f)
        LIcon.CHEVRON_RIGHT -> poly(9f, 5f, 16f, 12f, 9f, 19f)
        LIcon.CHEVRON_LEFT -> poly(15f, 5f, 8f, 12f, 15f, 19f)
        LIcon.CHEVRON_DOWN -> poly(5f, 9f, 12f, 16f, 19f, 9f)
        LIcon.SUN -> {
            circle(12f, 12f, 4f)
            for (a in 0 until 8) {
                val ang = Math.toRadians((a * 45).toDouble())
                val dx = Math.cos(ang).toFloat(); val dy = Math.sin(ang).toFloat()
                line(12 + dx * 6.8f, 12 + dy * 6.8f, 12 + dx * 9f, 12 + dy * 9f)
            }
        }
        LIcon.MOON -> {
            val p = Path().apply {
                moveTo(14.5f, 3.5f)
                cubicTo(9f, 5f, 7f, 9f, 7f, 12f)
                cubicTo(7f, 16f, 10f, 19.5f, 14.5f, 20.5f)
                cubicTo(9.5f, 20.5f, 4.5f, 17f, 4.5f, 12f)
                cubicTo(4.5f, 7f, 9.5f, 3.5f, 14.5f, 3.5f)
                close()
            }
            drawPath(p, color)
        }
        LIcon.PALETTE -> {
            circle(12f, 12f, 8.5f)
            circle(8.5f, 9f, 1.1f, fill = true)
            circle(12.5f, 7.5f, 1.1f, fill = true)
            circle(16f, 10.5f, 1.1f, fill = true)
            circle(15f, 15f, 1.1f, fill = true)
            line(9f, 17.5f, 13f, 17.5f)
        }
        LIcon.IMAGE -> {
            drawRoundRect(color, Offset(3.5f, 5.5f), Size(17f, 13f), CornerRadius(2.5f), style = stroke)
            circle(9f, 10.5f, 1.4f, fill = true)
            poly(5f, 16.5f, 10f, 12f, 13.5f, 15f, 16.5f, 11.5f, 19f, 15.5f)
        }
        LIcon.GRID -> {
            for (x in listOf(4f, 13f)) for (y in listOf(4f, 13f))
                drawRoundRect(color, Offset(x, y), Size(7f, 7f), CornerRadius(2f), style = stroke)
        }
        LIcon.GESTURE -> {
            val p = Path().apply {
                moveTo(6f, 20f)
                cubicTo(6f, 14f, 10f, 16f, 12f, 12f)
                cubicTo(14f, 8f, 10f, 6f, 12f, 4f)
            }
            drawPath(p, color, style = stroke)
            poly(9.5f, 4.5f, 12f, 4f, 11.5f, 6.5f)
        }
        LIcon.GLOBE -> { circle(12f, 12f, 8.5f); drawOval(color, Offset(8f, 3.5f), Size(8f, 17f), style = stroke); line(3.5f, 12f, 20.5f, 12f); line(5f, 7.5f, 19f, 7.5f); line(5f, 16.5f, 19f, 16.5f) }
        LIcon.INFO -> { circle(12f, 12f, 8.5f); line(12f, 11f, 12f, 16f); circle(12f, 8f, 1.1f, fill = true) }
        LIcon.LOCK -> {
            drawRoundRect(color, Offset(5.5f, 10.5f), Size(13f, 10f), CornerRadius(2.5f), style = stroke)
            arc(8.5f, 4f, 7f, 9f, 180f, 180f)
            circle(12f, 15.5f, 1.3f, fill = true)
        }
        LIcon.SPARKLE -> {
            val p = Path().apply {
                moveTo(12f, 3f)
                cubicTo(12.8f, 8f, 15.2f, 10.4f, 20f, 11f)
                cubicTo(15.2f, 11.6f, 12.8f, 14f, 12f, 19f)
                cubicTo(11.2f, 14f, 8.8f, 11.6f, 4f, 11f)
                cubicTo(8.8f, 10.4f, 11.2f, 8f, 12f, 3f)
                close()
            }
            drawPath(p, color)
            circle(19f, 4.5f, 1.2f, fill = true)
        }
        LIcon.SETTINGS -> {
            circle(12f, 12f, 3.2f)
            circle(12f, 12f, 7f)
            for (a in 0 until 8) {
                val ang = Math.toRadians((a * 45).toDouble())
                val dx = Math.cos(ang).toFloat(); val dy = Math.sin(ang).toFloat()
                line(12 + dx * 7f, 12 + dy * 7f, 12 + dx * 9.3f, 12 + dy * 9.3f)
            }
        }
        LIcon.PHONE -> {
            val p = Path().apply {
                moveTo(6.5f, 3f)
                lineTo(9.5f, 3f)
                lineTo(11.3f, 8f)
                lineTo(9f, 9.6f)
                cubicTo(10f, 12.6f, 11.6f, 14.2f, 14.4f, 15.2f)
                lineTo(16f, 12.9f)
                lineTo(21f, 14.7f)
                lineTo(21f, 17.7f)
                cubicTo(21f, 19.2f, 19.6f, 20.3f, 18.1f, 20.2f)
                cubicTo(10.3f, 19.6f, 4.4f, 13.7f, 3.8f, 5.9f)
                cubicTo(3.7f, 4.4f, 4.8f, 3f, 6.5f, 3f)
                close()
            }
            drawPath(p, color)
        }
        LIcon.MESSAGE -> {
            drawRoundRect(color, Offset(3f, 4.5f), Size(18f, 13f), CornerRadius(4f), style = stroke)
            poly(8f, 17.5f, 8f, 21f, 12.5f, 17.5f, fill = true)
            circle(8.5f, 11f, 1f, fill = true); circle(12f, 11f, 1f, fill = true); circle(15.5f, 11f, 1f, fill = true)
        }
        LIcon.CAMERA -> {
            drawRoundRect(color, Offset(3f, 7f), Size(18f, 13f), CornerRadius(3f), style = stroke)
            poly(8.5f, 7f, 9.5f, 4.5f, 14.5f, 4.5f, 15.5f, 7f)
            circle(12f, 13.5f, 4f)
        }
        LIcon.BROWSER -> {
            circle(12f, 12f, 8.5f)
            drawOval(color, Offset(8f, 3.5f), Size(8f, 17f), style = stroke)
            line(3.5f, 12f, 20.5f, 12f)
        }
        LIcon.MUSIC -> {
            circle(7f, 17.5f, 2.4f, fill = true)
            circle(16.5f, 15.5f, 2.4f, fill = true)
            line(9.4f, 17.5f, 9.4f, 6.5f)
            line(18.9f, 15.5f, 18.9f, 4.5f)
            poly(9.4f, 5.5f, 18.9f, 3.5f, 18.9f, 6.5f, 9.4f, 8.5f, fill = true, close = true)
        }
        LIcon.MAIL -> {
            drawRoundRect(color, Offset(3f, 5f), Size(18f, 14f), CornerRadius(2.5f), style = stroke)
            poly(4f, 7f, 12f, 13.5f, 20f, 7f)
        }
        LIcon.CALENDAR -> {
            drawRoundRect(color, Offset(3.5f, 5f), Size(17f, 16f), CornerRadius(2.5f), style = stroke)
            line(3.5f, 10f, 20.5f, 10f)
            line(8f, 3f, 8f, 7f); line(16f, 3f, 16f, 7f)
            circle(8f, 14.5f, 0.9f, fill = true); circle(12f, 14.5f, 0.9f, fill = true); circle(16f, 14.5f, 0.9f, fill = true)
            circle(8f, 18f, 0.9f, fill = true); circle(12f, 18f, 0.9f, fill = true)
        }
        LIcon.NOTES -> {
            drawRoundRect(color, Offset(4f, 3f), Size(16f, 18f), CornerRadius(2.5f), style = stroke)
            line(8f, 8f, 16f, 8f); line(8f, 12f, 16f, 12f); line(8f, 16f, 13f, 16f)
        }
        LIcon.WEATHER -> {
            circle(9f, 9.5f, 3.4f)
            val p = Path().apply {
                moveTo(7.5f, 19f)
                cubicTo(3.5f, 19f, 3.5f, 13f, 8f, 13f)
                cubicTo(8.5f, 9.5f, 14f, 9f, 15.5f, 12.5f)
                cubicTo(19.5f, 11.8f, 21f, 16f, 18.5f, 17.8f)
                cubicTo(17.5f, 18.7f, 17f, 19f, 16f, 19f)
                close()
            }
            drawPath(p, color, style = stroke)
        }
        LIcon.PHOTOS -> {
            drawRoundRect(color, Offset(3.5f, 4.5f), Size(17f, 15f), CornerRadius(3f), style = stroke)
            circle(9f, 10f, 1.6f, fill = true)
            poly(5f, 17.5f, 10.5f, 12f, 14f, 15.5f, 16.5f, 13f, 19f, 16f)
        }
        LIcon.CALCULATOR -> {
            drawRoundRect(color, Offset(5f, 3f), Size(14f, 18f), CornerRadius(2.5f), style = stroke)
            line(8f, 8f, 16f, 8f)
            circle(8.5f, 12.5f, 1f, fill = true); circle(12f, 12.5f, 1f, fill = true); circle(15.5f, 12.5f, 1f, fill = true)
            circle(8.5f, 16.5f, 1f, fill = true); circle(12f, 16.5f, 1f, fill = true); circle(15.5f, 16.5f, 1f, fill = true)
        }
        LIcon.FILES -> {
            val p = Path().apply {
                moveTo(3f, 7f)
                lineTo(6f, 7f)
                lineTo(8.5f, 9.5f)
                lineTo(19f, 9.5f)
                cubicTo(20.1f, 9.5f, 21f, 10.4f, 21f, 11.5f)
                lineTo(21f, 18.5f)
                cubicTo(21f, 19.6f, 20.1f, 20.5f, 19f, 20.5f)
                lineTo(5f, 20.5f)
                cubicTo(3.9f, 20.5f, 3f, 19.6f, 3f, 18.5f)
                close()
            }
            drawPath(p, color, style = stroke)
        }
        LIcon.STORE -> {
            poly(5.5f, 8f, 18.5f, 8f, 19.5f, 20.5f, 4.5f, 20.5f, close = true)
            arc(8.5f, 4f, 7f, 8f, 180f, 180f)
        }
        LIcon.CLOCK -> { circle(12f, 12f, 8.5f); line(12f, 12f, 12f, 6.5f); line(12f, 12f, 16f, 13.5f) }
        LIcon.HOME -> poly(4f, 11f, 12f, 4f, 20f, 11f, 20f, 20f, 14f, 20f, 14f, 14f, 10f, 14f, 10f, 20f, 4f, 20f, close = true)
        LIcon.SHIELD -> {
            val p = Path().apply {
                moveTo(12f, 3f); lineTo(20f, 6f); lineTo(20f, 12f)
                cubicTo(20f, 16.5f, 16.5f, 19.8f, 12f, 21f)
                cubicTo(7.5f, 19.8f, 4f, 16.5f, 4f, 12f)
                lineTo(4f, 6f); close()
            }
            drawPath(p, color, style = stroke)
            poly(8.5f, 12f, 11f, 14.5f, 15.5f, 9.5f)
        }
        LIcon.HEART -> {
            val p = Path().apply {
                moveTo(12f, 20f)
                cubicTo(5f, 15f, 3f, 11.5f, 3f, 8.5f)
                cubicTo(3f, 5.5f, 6.5f, 4f, 8.5f, 4f)
                cubicTo(10f, 4f, 11.3f, 5f, 12f, 6.5f)
                cubicTo(12.7f, 5f, 14f, 4f, 15.5f, 4f)
                cubicTo(17.5f, 4f, 21f, 5.5f, 21f, 8.5f)
                cubicTo(21f, 11.5f, 19f, 15f, 12f, 20f)
                close()
            }
            drawPath(p, color)
        }
    }
}

/** A demo app icon: a soft gradient squircle with a white glyph. */
@Composable
fun AppIcon(demo: DemoApp, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        drawRoundRect(
            brush = Brush.linearGradient(demo.colors, start = Offset.Zero, end = Offset(d, d)),
            cornerRadius = CornerRadius(d * 0.30f)
        )
        // a faint highlight in the top-left corner
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                start = Offset.Zero, end = Offset(d * 0.7f, d * 0.7f)
            ),
            cornerRadius = CornerRadius(d * 0.30f)
        )
        val s = d / 24f * 0.52f
        translate(left = (d - 24f * s) / 2f, top = (d - 24f * s) / 2f) {
            scale(s, s, pivot = Offset.Zero) { drawGlyph(demo.icon, Color.White) }
        }
    }
}
