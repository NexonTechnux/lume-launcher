package app.lume.launcher

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Accent(val name: String, val color: Color)

val accents = listOf(
    Accent("Aurora", Color(0xFF7C9BFF)),
    Accent("Coral", Color(0xFFFF8A7A)),
    Accent("Mint", Color(0xFF6FE3C1)),
    Accent("Amber", Color(0xFFFFC46B)),
    Accent("Violet", Color(0xFFC08BFF)),
    Accent("Rose", Color(0xFFFF7EB6)),
    Accent("Ice", Color(0xFF8CE1FF)),
)

class Strings(val lang: String) {
    fun t(key: String, vararg args: Any): String = I18n.t(lang, key, *args)
}

val LocalStrings = staticCompositionLocalOf { Strings("en") }
val LocalAccent = staticCompositionLocalOf { accents[0].color }
val LocalDark = staticCompositionLocalOf { true }
val LocalGlass = staticCompositionLocalOf { 0.7f }
val LocalThemeStyle = staticCompositionLocalOf { 0 }
val LocalAmoled = staticCompositionLocalOf { false }
val LocalWallpaper = staticCompositionLocalOf { wallpapers[0] }
val LocalWallSize = staticCompositionLocalOf { IntSize.Zero }

fun fg(dark: Boolean): Color = if (dark) Color(0xFFF4F4F8) else Color(0xFF101014)
fun muted(dark: Boolean): Color = if (dark) Color(0xFFA9AAB4) else Color(0xFF616269)

private val LumeTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 68.sp, letterSpacing = (-2.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.8).sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.2.sp),
)

private val LumeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun LumeTheme(prefs: Prefs, wallpaperIndex: Int = prefs.wallpaper, content: @Composable () -> Unit) {
    val accent = accents[prefs.accent.coerceIn(0, accents.lastIndex)].color
    val scheme = if (prefs.dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0A0A10),
            secondary = accent,
            background = if (prefs.amoled) Color.Black else Color(0xFF07070B),
            onBackground = Color(0xFFF4F4F8),
            surface = Color(0xFF101016),
            onSurface = Color(0xFFF4F4F8),
            surfaceVariant = Color(0xFF1A1A22),
            onSurfaceVariant = Color(0xFFC6C7CF),
            outline = Color(0xFF3A3A44),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = accent,
            background = Color(0xFFF7F5F2),
            onBackground = Color(0xFF101014),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF101014),
            surfaceVariant = Color(0xFFEFEDEA),
            onSurfaceVariant = Color(0xFF47474D),
            outline = Color(0xFFC9C6C1),
        )
    }
    CompositionLocalProvider(
        LocalStrings provides Strings(prefs.language),
        LocalAccent provides accent,
        LocalDark provides prefs.dark,
        LocalGlass provides prefs.glass,
        LocalThemeStyle provides prefs.themeStyle,
        LocalAmoled provides prefs.amoled,
        LocalWallpaper provides wallpapers[wallpaperIndex.coerceIn(0, wallpapers.lastIndex)],
        LocalLayoutDirection provides if (I18n.isRtl(prefs.language)) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(colorScheme = scheme, typography = LumeTypography, shapes = LumeShapes, content = content)
    }
}
