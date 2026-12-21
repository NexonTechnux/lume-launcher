package app.lume.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate

enum class WallStyle {
    AURORA, DUNE, MONO, BLOOM, TIDE, ORBIT, EMBER,
    FROST, MEADOW, NOON, INK, NEBULA, SANDSTONE, GLACIER, NOIR,
    LAGOON, ECLIPSE, LINEN, PETAL, SUMMIT,
    SAKURA, COBALT, AMBER, MIST, LUME,
}

/**
 * A wallpaper is drawn, not shipped: a handful of numbers and a style, painted
 * at any resolution. That keeps the APK small and every screen sharp.
 */
data class WallpaperSpec(
    val name: String,
    val light: Boolean,
    val style: WallStyle,
    val colors: List<Color>,
)

val wallpapers: List<WallpaperSpec> = listOf(
    WallpaperSpec("Aurora", false, WallStyle.AURORA, listOf(Color(0xFF070B18), Color(0xFF0B1230), Color(0xFF35E0C4), Color(0xFF7B5CFF))),
    WallpaperSpec("Dune", true, WallStyle.DUNE, listOf(Color(0xFFF7EBDD), Color(0xFFE9CFB2), Color(0xFFC79771), Color(0xFFB07E58))),
    WallpaperSpec("Mono", false, WallStyle.MONO, listOf(Color(0xFF0E0E10), Color(0xFF09090B))),
    WallpaperSpec("Bloom", false, WallStyle.BLOOM, listOf(Color(0xFF1A0A14), Color(0xFF0C050A), Color(0xFFFF4D8D), Color(0xFFFFB36B))),
    WallpaperSpec("Tide", false, WallStyle.TIDE, listOf(Color(0xFF04161A), Color(0xFF02090C), Color(0xFF1A8C8C), Color(0xFFD8F6F2))),
    WallpaperSpec("Orbit", false, WallStyle.ORBIT, listOf(Color(0xFF06070D), Color(0xFF030409), Color(0xFF9FC3FF))),
    WallpaperSpec("Ember", false, WallStyle.EMBER, listOf(Color(0xFF120505), Color(0xFF050202), Color(0xFFFF5A2B), Color(0xFFFFB15E))),
    WallpaperSpec("Frost", true, WallStyle.FROST, listOf(Color(0xFFEFF6FF), Color(0xFFD8E8FA), Color(0xFFA9C8EA))),
    WallpaperSpec("Meadow", true, WallStyle.MEADOW, listOf(Color(0xFFEFF7E8), Color(0xFFD7EBC9), Color(0xFF6FAF71), Color(0xFFFFF2C4))),
    WallpaperSpec("Noon", true, WallStyle.NOON, listOf(Color(0xFFFFF6E6), Color(0xFFFFE5C0), Color(0xFFFFD79A))),
    WallpaperSpec("Ink", true, WallStyle.INK, listOf(Color(0xFFF7F5EF), Color(0xFFEFEBE2), Color(0xFF151515))),
    WallpaperSpec("Nebula", false, WallStyle.NEBULA, listOf(Color(0xFF080414), Color(0xFF04020A), Color(0xFF7A4DFF), Color(0xFFFF4DB8))),
    WallpaperSpec("Sandstone", true, WallStyle.SANDSTONE, listOf(Color(0xFFEBD8C7), Color(0xFFD9B9A1), Color(0xFFC89A79))),
    WallpaperSpec("Glacier", false, WallStyle.GLACIER, listOf(Color(0xFF0A111E), Color(0xFF050810), Color(0xFF4D7CFF), Color(0xFF7FE0FF))),
    WallpaperSpec("Noir", false, WallStyle.NOIR, listOf(Color(0xFF000000), Color(0xFF050505))),
    WallpaperSpec("Lagoon", false, WallStyle.LAGOON, listOf(Color(0xFF032226), Color(0xFF010708))),
    WallpaperSpec("Eclipse", false, WallStyle.ECLIPSE, listOf(Color(0xFF0A0608), Color(0xFF030203))),
    WallpaperSpec("Linen", true, WallStyle.LINEN, listOf(Color(0xFFF3EEE6), Color(0xFFE7DFD3))),
    WallpaperSpec("Petal", true, WallStyle.PETAL, listOf(Color(0xFFFBEFF4), Color(0xFFF3D9E6))),
    WallpaperSpec("Summit", true, WallStyle.SUMMIT, listOf(Color(0xFFE8EEF4), Color(0xFFC9D6E3))),
    WallpaperSpec("Sakura", true, WallStyle.SAKURA, listOf(Color(0xFFFBEDF2), Color(0xFFF3DCE6))),
    WallpaperSpec("Cobalt", false, WallStyle.COBALT, listOf(Color(0xFF06102E), Color(0xFF020617))),
    WallpaperSpec("Amber", false, WallStyle.AMBER, listOf(Color(0xFF1A0F05), Color(0xFF0A0502))),
    WallpaperSpec("Mist", true, WallStyle.MIST, listOf(Color(0xFFF0F2F5), Color(0xFFDDE2E8))),
    WallpaperSpec("Lume", false, WallStyle.LUME, listOf(Color(0xFF0B0705), Color(0xFF050302))),
)

@Composable
fun Wallpaper(spec: WallpaperSpec, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) { drawWallpaper(spec) }
}

@Composable
fun WallpaperBox(spec: WallpaperSpec, modifier: Modifier = Modifier) = Box(modifier) { Wallpaper(spec) }

/**
 * Paints [spec] with all proportions relative to [w] x [h] (the full screen),
 * so a glass card can translate the same painting under itself and blur it.
 */
fun DrawScope.drawWallpaper(spec: WallpaperSpec, w: Float = size.width, h: Float = size.height) {
    val c = spec.colors
    when (spec.style) {
        WallStyle.AURORA -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.40f), w * 0.18f, h * 0.20f, w * 0.75f)
            blob(c[3].copy(alpha = 0.45f), w * 0.86f, h * 0.28f, w * 0.85f)
            blob(Color(0xFF2A4CFF).copy(alpha = 0.30f), w * 0.45f, h * 0.92f, w * 0.95f)
            stars(w, h, 42, 7L)
        }
        WallStyle.DUNE -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFFF6D7AE).copy(alpha = 0.9f), w * 0.74f, h * 0.20f, w * 0.34f)
            sun(w * 0.74f, h * 0.20f, w * 0.11f, Color(0xFFFFE7C4))
            dune(w, h, h * 0.62f, c[3].copy(alpha = 0.45f), 0)
            dune(w, h, h * 0.72f, c[2].copy(alpha = 0.7f), 1)
            dune(w, h, h * 0.84f, c[3], 2)
        }
        WallStyle.MONO -> {
            base(c[0], c[1], w, h)
            val cx = w * 0.82f
            val cy = h * 0.28f
            var r = w * 0.18f
            while (r < w * 1.7f) {
                drawCircle(Color.White.copy(alpha = 0.055f), r, Offset(cx, cy), style = Stroke(width = 1.4f))
                r += w * 0.14f
            }
            drawCircle(Color.White.copy(alpha = 0.85f), w * 0.006f, Offset(w * 0.22f, h * 0.66f))
        }
        WallStyle.BLOOM -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.42f), w * 0.28f, h * 0.78f, w * 0.95f)
            blob(c[3].copy(alpha = 0.30f), w * 0.88f, h * 0.22f, w * 0.6f)
            blob(Color(0xFF8A4DFF).copy(alpha = 0.30f), w * 0.72f, h * 0.6f, w * 0.7f)
        }
        WallStyle.TIDE -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.20f), w * 0.8f, h * 0.15f, w * 0.5f)
            drawCircle(c[3].copy(alpha = 0.75f), w * 0.05f, Offset(w * 0.78f, h * 0.16f))
            waveBand(w, h, h * 0.66f, Color(0xFF0E4A52).copy(alpha = 0.9f), 1)
            waveBand(w, h, h * 0.76f, Color(0xFF12626C).copy(alpha = 0.95f), 2)
            waveBand(w, h, h * 0.87f, Color(0xFF1A8C8C), 3)
        }
        WallStyle.ORBIT -> {
            base(c[0], c[1], w, h)
            val cx = w * 0.5f
            val cy = h * 0.52f
            rotate(-18f, Offset(cx, cy)) {
                drawOval(Color.White.copy(alpha = 0.10f), Offset(cx - w * 0.72f, cy - h * 0.24f), androidx.compose.ui.geometry.Size(w * 1.44f, h * 0.48f), style = Stroke(width = 1.6f))
            }
            rotate(22f, Offset(cx, cy)) {
                drawOval(Color.White.copy(alpha = 0.07f), Offset(cx - w * 0.52f, cy - h * 0.36f), androidx.compose.ui.geometry.Size(w * 1.04f, h * 0.72f), style = Stroke(width = 1.6f))
            }
            blob(c[2].copy(alpha = 0.5f), w * 0.70f, h * 0.44f, w * 0.18f)
            drawCircle(c[2], w * 0.018f, Offset(w * 0.70f, h * 0.44f))
            drawCircle(Color.White.copy(alpha = 0.9f), w * 0.012f, Offset(cx, cy))
        }
        WallStyle.EMBER -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.5f), w * 0.5f, h * 1.02f, w * 0.85f)
            blob(c[3].copy(alpha = 0.30f), w * 0.5f, h * 0.98f, w * 0.42f)
            blob(Color(0xFFFF3D00).copy(alpha = 0.18f), w * 0.2f, h * 0.7f, w * 0.4f)
        }
        WallStyle.FROST -> {
            base(c[0], c[1], w, h)
            blob(Color.White.copy(alpha = 0.85f), w * 0.2f, h * 0.2f, w * 0.8f)
            blob(c[2].copy(alpha = 0.55f), w * 0.85f, h * 0.12f, w * 0.6f)
            blob(c[2].copy(alpha = 0.4f), w * 0.6f, h * 0.92f, w * 0.9f)
            blob(Color.White.copy(alpha = 0.6f), w * 0.1f, h * 0.75f, w * 0.5f)
        }
        WallStyle.MEADOW -> {
            base(c[0], c[1], w, h)
            sun(w * 0.25f, h * 0.18f, w * 0.1f, c[3])
            hill(w, h, h * 0.58f, Color(0xFFB9DCA4), 10f)
            hill(w, h, h * 0.68f, Color(0xFF93C887), 22f)
            hill(w, h, h * 0.8f, c[2], 35f)
        }
        WallStyle.NOON -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.55f), w * 0.5f, h * 0.4f, w * 0.55f)
            drawCircle(c[2], w * 0.22f, Offset(w * 0.5f, h * 0.4f))
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFE8C79B).copy(alpha = 0.35f)), startY = h * 0.7f, endY = h),
                topLeft = Offset(0f, h * 0.7f), size = androidx.compose.ui.geometry.Size(w, h * 0.3f)
            )
        }
        WallStyle.INK -> {
            base(c[0], c[1], w, h)
            val p = Path().apply {
                moveTo(w * 0.62f, h * 0.30f)
                cubicTo(w * 0.95f, h * 0.22f, w * 1.05f, h * 0.58f, w * 0.74f, h * 0.70f)
                cubicTo(w * 0.48f, h * 0.80f, w * 0.35f, h * 0.52f, w * 0.62f, h * 0.30f)
                close()
            }
            drawPath(p, c[2].copy(alpha = 0.92f))
            drawCircle(c[2], w * 0.012f, Offset(w * 0.28f, h * 0.7f))
            drawCircle(c[2].copy(alpha = 0.25f), w * 0.006f, Offset(w * 0.34f, h * 0.62f))
        }
        WallStyle.NEBULA -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.4f), w * 0.3f, h * 0.28f, w * 0.9f)
            blob(c[3].copy(alpha = 0.28f), w * 0.76f, h * 0.48f, w * 0.7f)
            blob(Color(0xFF2E7BFF).copy(alpha = 0.32f), w * 0.5f, h * 0.86f, w * 0.8f)
            stars(w, h, 80, 42L)
        }
        WallStyle.SANDSTONE -> {
            base(c[0], c[1], w, h)
            drawCircle(c[2].copy(alpha = 0.30f), w * 0.55f, Offset(w * 0.9f, h * 0.35f), style = Stroke(width = 2f))
            drawCircle(c[2].copy(alpha = 0.18f), w * 0.75f, Offset(w * 0.9f, h * 0.35f), style = Stroke(width = 2f))
            val p = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.72f)
                cubicTo(w * 0.3f, h * 0.60f, w * 0.7f, h * 0.86f, w, h * 0.70f)
                lineTo(w, h)
                close()
            }
            drawPath(p, Brush.verticalGradient(listOf(c[2].copy(alpha = 0.55f), c[2].copy(alpha = 0.9f)), startY = h * 0.6f, endY = h))
        }
        WallStyle.GLACIER -> {
            base(c[0], c[1], w, h)
            blob(c[2].copy(alpha = 0.28f), w * 0.72f, h * 0.12f, w * 0.7f)
            blob(c[3].copy(alpha = 0.22f), w * 0.18f, h * 0.72f, w * 0.6f)
            val beam = Path().apply {
                moveTo(w * 0.1f, 0f)
                lineTo(w * 0.35f, 0f)
                lineTo(w * 0.75f, h)
                lineTo(w * 0.5f, h)
                close()
            }
            drawPath(beam, Color.White.copy(alpha = 0.035f))
        }
        WallStyle.NOIR -> {
            base(c[0], c[1], w, h)
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    startX = w * 0.2f, endX = w * 0.46f
                ),
                topLeft = Offset(w * 0.2f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h)
            )
            drawCircle(Color.White.copy(alpha = 0.5f), w * 0.004f, Offset(w * 0.33f, h * 0.3f))
        }
        WallStyle.LAGOON -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFF2DD4BF).copy(alpha = 0.32f), w * 0.30f, h * 0.82f, w * 0.9f)
            blob(Color(0xFF38BDF8).copy(alpha = 0.22f), w * 0.85f, h * 0.22f, w * 0.7f)
            for (i in 0..2) {
                val y = h * (0.50f + i * 0.06f)
                val line = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.3f, y - h * 0.025f, w * 0.6f, y + h * 0.025f, w, y - h * 0.01f)
                }
                drawPath(line, Color.White.copy(alpha = 0.055f), style = Stroke(width = 1.3f))
            }
            drawCircle(Color(0xFFD8F6F2).copy(alpha = 0.75f), w * 0.03f, Offset(w * 0.18f, h * 0.20f))
        }
        WallStyle.ECLIPSE -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFFFF8A5C).copy(alpha = 0.38f), w * 0.5f, h * 0.42f, w * 0.6f)
            drawCircle(Color(0xFF070409), w * 0.24f, Offset(w * 0.5f, h * 0.42f))
            drawCircle(Color(0xFFFFB38A).copy(alpha = 0.55f), w * 0.255f, Offset(w * 0.5f, h * 0.42f), style = Stroke(width = 1.5f))
            blob(Color(0xFFFF6B3D).copy(alpha = 0.16f), w * 0.5f, h * 0.86f, w * 0.7f)
        }
        WallStyle.LINEN -> {
            base(c[0], c[1], w, h)
            blob(Color.White.copy(alpha = 0.6f), w * 0.2f, h * 0.1f, w * 0.8f)
            var x = 0f
            while (x < w) {
                drawLine(Color(0xFFD8CEBF).copy(alpha = 0.22f), Offset(x, 0f), Offset(x, h), 1f)
                x += w * 0.055f
            }
            var y = 0f
            while (y < h) {
                drawLine(Color(0xFFD8CEBF).copy(alpha = 0.13f), Offset(0f, y), Offset(w, y), 1f)
                y += h * 0.055f
            }
            blob(Color(0xFFFFFBF5).copy(alpha = 0.5f), w * 0.85f, h * 0.9f, w * 0.7f)
        }
        WallStyle.PETAL -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFFF7B8D0).copy(alpha = 0.55f), w * 0.22f, h * 0.78f, w * 0.9f)
            blob(Color(0xFFC9B8F5).copy(alpha = 0.35f), w * 0.88f, h * 0.18f, w * 0.75f)
            blob(Color.White.copy(alpha = 0.7f), w * 0.5f, h * 0.02f, w * 0.9f)
        }
        WallStyle.SUMMIT -> {
            base(c[0], c[1], w, h)
            blob(Color.White.copy(alpha = 0.5f), w * 0.5f, h * 0.12f, w * 0.8f)
            val back = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.66f)
                lineTo(w * 0.28f, h * 0.42f)
                lineTo(w * 0.5f, h * 0.62f)
                lineTo(w * 0.72f, h * 0.38f)
                lineTo(w, h * 0.6f)
                lineTo(w, h)
                close()
            }
            drawPath(back, Color(0xFFA9BCCF))
            val front = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.8f)
                lineTo(w * 0.22f, h * 0.66f)
                lineTo(w * 0.45f, h * 0.8f)
                lineTo(w * 0.68f, h * 0.62f)
                lineTo(w, h * 0.82f)
                lineTo(w, h)
                close()
            }
            drawPath(front, Color(0xFF6B8299))
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFFE8EEF4).copy(alpha = 0.75f)),
                    startY = h * 0.72f, endY = h
                ),
                topLeft = Offset(0f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w, h * 0.28f)
            )
        }
        WallStyle.SAKURA -> {
            base(c[0], c[1], w, h)
            blob(Color.White.copy(alpha = 0.8f), w * 0.3f, h * 0.15f, w * 0.9f)
            blob(Color(0xFFF7C1D4).copy(alpha = 0.5f), w * 0.8f, h * 0.7f, w * 0.8f)
            // petals
            var seed = 11L
            fun rnd(): Float {
                seed = seed * 6364136223846793005L + 1442695040888963407L
                return ((seed ushr 33).toInt() and 0x7FFFFFFF) / 2147483647f
            }
            repeat(7) {
                val cx = rnd() * w
                val cy = rnd() * h
                val r = w * (0.02f + rnd() * 0.03f)
                drawCircle(Color(0xFFEBA6BF).copy(alpha = 0.5f), r, Offset(cx, cy))
                drawCircle(Color(0xFFF7C1D4).copy(alpha = 0.45f), r * 0.7f, Offset(cx + r * 0.5f, cy + r * 0.3f))
            }
        }
        WallStyle.COBALT -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFF2E5BFF).copy(alpha = 0.35f), w * 0.5f, h * 0.9f, w * 0.95f)
            blob(Color(0xFF4D9BFF).copy(alpha = 0.16f), w * 0.85f, h * 0.2f, w * 0.6f)
            var x = w * 0.08f
            while (x < w) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(x, 0f), Offset(x, h), 1f)
                x += w * 0.09f
            }
            drawCircle(Color.White.copy(alpha = 0.85f), w * 0.004f, Offset(w * 0.24f, h * 0.22f))
        }
        WallStyle.AMBER -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFFFFA53D).copy(alpha = 0.38f), w * 0.5f, h * 0.62f, w * 0.75f)
            blob(Color(0xFFFF6B2B).copy(alpha = 0.20f), w * 0.5f, h * 0.9f, w * 0.6f)
            drawCircle(Color(0xFFFFD9A0).copy(alpha = 0.10f), w * 0.3f, Offset(w * 0.5f, h * 0.62f), style = Stroke(width = 1.2f))
            drawCircle(Color(0xFFFFD9A0).copy(alpha = 0.07f), w * 0.45f, Offset(w * 0.5f, h * 0.62f), style = Stroke(width = 1.2f))
        }
        WallStyle.MIST -> {
            base(c[0], c[1], w, h)
            blob(Color.White.copy(alpha = 0.85f), w * 0.2f, h * 0.3f, w * 0.9f)
            blob(Color(0xFFC9D3DE).copy(alpha = 0.5f), w * 0.85f, h * 0.15f, w * 0.7f)
            blob(Color.White.copy(alpha = 0.7f), w * 0.7f, h * 0.9f, w * 0.8f)
            blob(Color(0xFFB9C6D4).copy(alpha = 0.35f), w * 0.1f, h * 0.85f, w * 0.6f)
        }
        WallStyle.LUME -> {
            base(c[0], c[1], w, h)
            blob(Color(0xFFFFB35C).copy(alpha = 0.30f), w * 0.32f, h * 0.74f, w * 0.85f)
            blob(Color(0xFFFF7E7E).copy(alpha = 0.16f), w * 0.82f, h * 0.22f, w * 0.6f)
            blob(Color(0xFF8CE1FF).copy(alpha = 0.10f), w * 0.15f, h * 0.15f, w * 0.5f)
            stars(w, h, 28, 99L)
        }
    }
}

// ---------------------------------------------------------------- helpers

/** Morning light, afternoon anything, evening and night dark. */
fun smartWallpaperIndex(hour: Int, daySeed: Int = java.time.LocalDate.now().dayOfYear): Int {
    val light = wallpapers.indices.filter { wallpapers[it].light }
    val dark = wallpapers.indices.filter { !wallpapers[it].light }
    val pool = when {
        hour in 4..10 -> light
        hour in 11..16 -> wallpapers.indices.toList()
        hour in 17..20 -> dark
        else -> dark
    }
    if (pool.isEmpty()) return 0
    return pool[Math.floorMod(daySeed + hour, pool.size)]
}

/** Paints [spec] into the system wallpaper, so the phone matches the launcher. */
fun setSystemWallpaper(context: Context, spec: WallpaperSpec) {
    val appContext = context.applicationContext
    Thread {
        try {
            val wm = android.app.WallpaperManager.getInstance(appContext)
            if (wm.isSetWallpaperAllowed) {
                val metrics = appContext.resources.displayMetrics
                val w = metrics.widthPixels.coerceAtLeast(1)
                val h = metrics.heightPixels.coerceAtLeast(1)
                val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = androidx.compose.ui.graphics.Canvas(android.graphics.Canvas(bitmap))
                androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(
                    androidx.compose.ui.unit.Density(metrics.density, metrics.scaledDensity / metrics.density),
                    androidx.compose.ui.unit.LayoutDirection.Ltr,
                    canvas,
                    androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat()),
                ) {
                    drawWallpaper(spec, w.toFloat(), h.toFloat())
                }
                try {
                    wm.setBitmap(bitmap, null, true, android.app.WallpaperManager.FLAG_SYSTEM)
                } catch (_: Exception) {
                }
                try {
                    wm.setBitmap(bitmap, null, true, android.app.WallpaperManager.FLAG_LOCK)
                } catch (_: Exception) {
                }
                bitmap.recycle()
            }
        } catch (_: Exception) {
        }
    }.start()
}

private fun DrawScope.base(top: Color, bottom: Color, w: Float, h: Float) {
    drawRect(
        Brush.linearGradient(listOf(top, bottom), start = Offset(0f, 0f), end = Offset(w, h)),
        topLeft = Offset(0f, 0f),
        size = androidx.compose.ui.geometry.Size(w, h)
    )
}

private fun DrawScope.blob(color: Color, cx: Float, cy: Float, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset(cx, cy), radius = r),
        radius = r,
        center = Offset(cx, cy)
    )
}

private fun DrawScope.sun(cx: Float, cy: Float, r: Float, color: Color) {
    blob(color.copy(alpha = 0.35f), cx, cy, r * 3f)
    drawCircle(color, r, Offset(cx, cy))
}

private fun DrawScope.dune(w: Float, h: Float, y: Float, color: Color, seed: Int) {
    val p = Path().apply {
        moveTo(0f, h)
        lineTo(0f, y)
        cubicTo(w * 0.25f, y - h * (0.05f + seed * 0.02f), w * 0.5f, y + h * 0.06f, w * 0.72f, y - h * 0.02f)
        cubicTo(w * 0.86f, y - h * 0.06f, w * 0.95f, y + h * 0.02f, w, y - h * 0.01f)
        lineTo(w, h)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.hill(w: Float, h: Float, y: Float, color: Color, lift: Float) {
    val p = Path().apply {
        moveTo(0f, h)
        lineTo(0f, y + lift)
        cubicTo(w * 0.3f, y - lift, w * 0.55f, y + lift * 2f, w, y - lift * 0.5f)
        lineTo(w, h)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.waveBand(w: Float, h: Float, y: Float, color: Color, seed: Int) {
    val p = Path().apply {
        moveTo(0f, h)
        lineTo(0f, y)
        cubicTo(w * 0.2f, y - h * 0.03f, w * 0.35f, y + h * 0.035f, w * 0.55f, y - h * 0.01f)
        cubicTo(w * 0.75f, y - h * 0.045f, w * 0.9f, y + h * 0.02f, w, y - h * 0.015f)
        lineTo(w, h)
        close()
    }
    drawPath(p, color)
    if (seed == 3) {
        // a thin light line on the crest
        val line = Path().apply {
            moveTo(0f, y)
            cubicTo(w * 0.2f, y - h * 0.03f, w * 0.35f, y + h * 0.035f, w * 0.55f, y - h * 0.01f)
            cubicTo(w * 0.75f, y - h * 0.045f, w * 0.9f, y + h * 0.02f, w, y - h * 0.015f)
        }
        drawPath(line, Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.5f))
    }
}

private fun DrawScope.stars(w: Float, h: Float, count: Int, seed: Long) {
    var s = seed
    fun rnd(): Float {
        s = s * 6364136223846793005L + 1442695040888963407L
        return ((s ushr 33).toInt() and 0x7FFFFFFF) / 2147483647f
    }
    repeat(count) {
        val x = rnd() * w
        val y = rnd() * h
        val r = (0.2f + rnd() * 0.8f) * (w * 0.0022f).coerceAtLeast(0.7f)
        drawCircle(Color.White.copy(alpha = 0.12f + rnd() * 0.5f), r, Offset(x, y))
    }
}
