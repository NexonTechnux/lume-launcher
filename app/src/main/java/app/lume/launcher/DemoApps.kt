package app.lume.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DemoKind { SETTINGS, WALLPAPERS, CLOCK, PHOTOS, GENERIC }

data class DemoApp(
    val id: String,
    val labelKey: String,
    val icon: LIcon,
    val colors: List<Color>,
    val kind: DemoKind = DemoKind.GENERIC,
)

val demoApps = listOf(
    DemoApp("settings", "lume_settings", LIcon.SETTINGS, listOf(Color(0xFF8CA5FF), Color(0xFF4E5DF5)), DemoKind.SETTINGS),
    DemoApp("wallpapers", "wallpapers", LIcon.IMAGE, listOf(Color(0xFFFFB36B), Color(0xFFFF6B8A)), DemoKind.WALLPAPERS),
    DemoApp("clock", "clock", LIcon.CLOCK, listOf(Color(0xFF4A5068), Color(0xFF14161F)), DemoKind.CLOCK),
    DemoApp("photos", "photos", LIcon.PHOTOS, listOf(Color(0xFFFF8FB1), Color(0xFFFF5D8F)), DemoKind.PHOTOS),
    DemoApp("music", "music", LIcon.MUSIC, listOf(Color(0xFFFF7A7A), Color(0xFFE13B5A))),
    DemoApp("mail", "mail", LIcon.MAIL, listOf(Color(0xFF6BC5FF), Color(0xFF2F7CF6))),
    DemoApp("weather", "weather", LIcon.WEATHER, listOf(Color(0xFFFFD36B), Color(0xFFFF9B3D))),
    DemoApp("calendar", "calendar", LIcon.CALENDAR, listOf(Color(0xFFFF9A9A), Color(0xFFE84545))),
    DemoApp("notes", "notes", LIcon.NOTES, listOf(Color(0xFFFFE27A), Color(0xFFFFB84D))),
    DemoApp("calculator", "calculator", LIcon.CALCULATOR, listOf(Color(0xFF6FE3C1), Color(0xFF2BB89A))),
    DemoApp("files", "files", LIcon.FILES, listOf(Color(0xFF9B8BFF), Color(0xFF6A5AF0))),
    DemoApp("store", "store", LIcon.STORE, listOf(Color(0xFFC08BFF), Color(0xFF8B5CF6))),
)

fun demoApp(id: String): DemoApp = demoApps.first { it.id == id }
val settingsApp = demoApp("settings")

/** Dock shortcuts: real intents when the phone has a handler. */
data class QuickApp(
    val labelKey: String,
    val icon: LIcon,
    val colors: List<Color>,
    val intent: (Context) -> Intent,
)

val quickApps = listOf(
    QuickApp("phone", LIcon.PHONE, listOf(Color(0xFF7BE08A), Color(0xFF22A455)), { Intent(Intent.ACTION_DIAL) }),
    QuickApp("messages", LIcon.MESSAGE, listOf(Color(0xFF7BDFFF), Color(0xFF2E8BF5)), { Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")) }),
    QuickApp("browser", LIcon.BROWSER, listOf(Color(0xFFFFC46B), Color(0xFFFF7A45)), { Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")) }),
    QuickApp("camera", LIcon.CAMERA, listOf(Color(0xFFB9BCCB), Color(0xFF4A4D5C)), { Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }),
)

fun resolveIntent(context: Context, intent: Intent): Boolean =
    try {
        context.packageManager.resolveActivity(intent, 0) != null
    } catch (_: Exception) {
        false
    }

fun launch(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        // nothing to open on this phone
    }
}

/** An app that actually exists on the phone. */
data class InstalledApp(
    val label: String,
    val icon: ImageBitmap?,
    val intent: Intent,
)

@Composable
fun rememberInstalledApps(): List<InstalledApp> {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<InstalledApp>()) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            try {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, 0)
                    .filter { it.activityInfo.packageName != context.packageName }
                    .map { ri ->
                        val launch = Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_LAUNCHER)
                            .setComponent(ComponentName(ri.activityInfo.packageName, ri.activityInfo.name))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        InstalledApp(
                            label = ri.loadLabel(pm).toString(),
                            icon = ri.loadIcon(pm)?.toImageBitmap(144),
                            intent = launch,
                        )
                    }
                    .distinctBy { it.label.lowercase() + it.intent.component?.packageName }
                    .sortedBy { it.label.lowercase(Locale.getDefault()) }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
    return apps
}

private fun Drawable.toImageBitmap(size: Int): ImageBitmap? = try {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    setBounds(0, 0, size, size)
    draw(canvas)
    bmp.asImageBitmap()
} catch (_: Exception) {
    null
}

@Composable
fun RealAppIcon(app: InstalledApp, size: androidx.compose.ui.unit.Dp) {
    val shape = RoundedCornerShape(size * 0.26f)
    if (app.icon != null) {
        Image(
            app.icon,
            contentDescription = app.label,
            modifier = Modifier.size(size).clip(shape),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(
            Modifier
                .size(size)
                .clip(shape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(app.label.take(1).uppercase(), fontSize = (size.value * 0.4f).sp, color = Color.White)
        }
    }
}

// ------------------------------------------------------------ demo screens

@Composable
fun WallpaperGallery(prefs: Prefs, store: PrefsStore, modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(20.dp)) {
    val s = LocalStrings.current
    val dark = LocalDark.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(wallpapers) { i, spec ->
            Column {
                WallpaperThumb(spec, selected = prefs.wallpaper == i, modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    store.set { it.copy(wallpaper = i) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    spec.name,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (prefs.wallpaper == i) LocalAccent.current else muted(dark),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ClockApp() {
    val dark = LocalDark.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            kotlinx.coroutines.delay(1000)
        }
    }
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE d MMMM", Locale.getDefault()) }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(fmt.format(now), fontSize = 64.sp, fontWeight = FontWeight.Light, color = fg(dark), letterSpacing = (-2).sp)
        Text(dateFmt.format(now), fontSize = 15.sp, color = muted(dark))
        Spacer(Modifier.height(32.dp))
        GlassCard(Modifier.fillMaxWidth(), corner = 22.dp) {
            listOf("Roma" to "08:41", "Tokyo" to "16:41", "San Francisco" to "23:41").forEach { (city, time) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(city, Modifier.weight(1f), fontSize = 14.sp, color = fg(dark))
                    Text(time, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = muted(dark))
                }
            }
        }
    }
}

@Composable
fun GenericAppPreview(app: DemoApp) {
    val s = LocalStrings.current
    val dark = LocalDark.current
    val wall = LocalWallpaper.current
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppIcon(app, 92.dp)
        Spacer(Modifier.height(20.dp))
        Text(s.t(app.labelKey), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = fg(dark))
        Spacer(Modifier.height(8.dp))
        Text(
            s.t("coming_soon_body"),
            fontSize = 14.sp,
            color = muted(dark),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(24.dp))
        GlassCard(Modifier.fillMaxWidth(), corner = 22.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(LocalAccent.current.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) { LumeIcon(LIcon.SPARKLE, LocalAccent.current, Modifier.size(18.dp)) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(s.t("coming_soon"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text("Lume · ${wall.name}", fontSize = 12.sp, color = muted(dark))
                }
            }
        }
    }
}
