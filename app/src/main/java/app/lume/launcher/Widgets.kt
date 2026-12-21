package app.lume.launcher

import android.app.Activity
import android.app.AlarmManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** The 20 widgets Lume ships, all hand-drawn in Compose. */
enum class LumeWidgetType(val key: String, val icon: LIcon) {
    CLOCK("clock", LIcon.CLOCK),
    ANALOG("analog", LIcon.CLOCK),
    DATE("date", LIcon.CALENDAR),
    GREETING("greeting", LIcon.SUN),
    WEATHER("weather", LIcon.WEATHER),
    WEATHER_HOURS("weather_hours", LIcon.WEATHER),
    CALENDAR("calendar", LIcon.CALENDAR),
    QUOTE("quote", LIcon.NOTES),
    BATTERY("battery", LIcon.SHIELD),
    STORAGE("storage", LIcon.FILES),
    DEVICE("device", LIcon.INFO),
    APP_COUNT("app_count", LIcon.GRID),
    LUME_AI("lume_ai", LIcon.SPARKLE),
    NOTES("notes", LIcon.NOTES),
    QUICK_APPS("quick_apps", LIcon.HOME),
    SEARCH("search", LIcon.SEARCH),
    UPDATE("update", LIcon.SHIELD),
    WALLPAPER("wallpaper", LIcon.IMAGE),
    ALARM("alarm", LIcon.CLOCK),
    WORLD_CLOCK("world_clock", LIcon.GLOBE),
    ;

    companion object {
        fun byKey(key: String): LumeWidgetType? = entries.firstOrNull { it.key == key }
    }
}

fun widgetEntries(json: String): MutableList<String> {
    val out = mutableListOf<String>()
    if (json.isBlank()) return out
    try {
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) out += arr.getString(i)
    } catch (_: Exception) {
    }
    return out
}

fun encodeWidgets(list: List<String>): String {
    val arr = JSONArray()
    list.forEach { arr.put(it) }
    return arr.toString()
}

fun zoneOf(prefs: Prefs): ZoneId = try {
    if (prefs.timezone.isBlank()) ZoneId.systemDefault() else ZoneId.of(prefs.timezone)
} catch (_: Exception) {
    ZoneId.systemDefault()
}

class WidgetActions(
    val weather: () -> Unit,
    val ai: () -> Unit,
    val drawer: () -> Unit,
    val wallpaper: () -> Unit,
    val update: () -> Unit,
)

// ------------------------------------------------------------ our widgets

@Composable
fun LumeWidgetContent(type: LumeWidgetType, prefs: Prefs, actions: WidgetActions) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val dark = LocalDark.current
    val accent = LocalAccent.current
    val zone = zoneOf(prefs)
    var now by remember { mutableStateOf(LocalTime.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            now = LocalTime.now(zone)
            delay(1000)
        }
    }
    when (type) {
        LumeWidgetType.CLOCK -> Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 40.sp, fontWeight = FontWeight.Light, color = fg(dark), letterSpacing = (-1.5).sp)
                Text(prefs.city.ifBlank { zone.id.substringAfterLast('/') }, fontSize = 11.sp, color = muted(dark))
            }
            Text(now.format(DateTimeFormatter.ofPattern("ss")), fontSize = 13.sp, color = accent)
        }
        LumeWidgetType.ANALOG -> Row(verticalAlignment = Alignment.CenterVertically) {
            AnalogClock(now, 74.dp, accent, fg(dark))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 26.sp, fontWeight = FontWeight.Light, color = fg(dark))
                Text(prefs.city.ifBlank { zone.id.substringAfterLast('/') }, fontSize = 11.sp, color = muted(dark))
            }
        }
        LumeWidgetType.DATE -> {
            val date = LocalDate.now(zone)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${date.dayOfMonth}", fontSize = 46.sp, fontWeight = FontWeight.Bold, color = fg(dark))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).replaceFirstChar { it.titlecase(Locale.getDefault()) }, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text(date.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), fontSize = 12.sp, color = muted(dark))
                }
            }
        }
        LumeWidgetType.GREETING -> {
            val hour = now.hour
            val key = when (hour) {
                in 4..10 -> "greeting_morning"
                in 11..13 -> "greeting_lunch"
                in 14..16 -> "greeting_afternoon"
                in 17..20 -> "greeting_evening"
                else -> "greeting_night"
            }
            Text(s.t(key), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
            Text(s.t("weather_clear"), fontSize = 12.sp, color = muted(dark))
        }
        LumeWidgetType.WEATHER -> WeatherWidget(onOpen = actions.weather)
        LumeWidgetType.WEATHER_HOURS -> WeatherHoursWidget(onOpen = actions.weather)
        LumeWidgetType.CALENDAR -> {
            val date = LocalDate.now(zone)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(date.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase(), fontSize = 9.sp, color = accent)
                        Text("${date.dayOfMonth}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).replaceFirstChar { it.titlecase(Locale.getDefault()) }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())), fontSize = 12.sp, color = muted(dark))
                }
            }
        }
        LumeWidgetType.QUOTE -> {
            val quote = quotes[LocalDate.now().dayOfYear % quotes.size]
            Column {
                LumeIcon(LIcon.SPARKLE, accent, Modifier.size(16.dp))
                Spacer(Modifier.height(8.dp))
                Text("\"${quote.first}\"", fontSize = 14.sp, color = fg(dark), lineHeight = 20.sp)
                Spacer(Modifier.height(6.dp))
                Text("- ${quote.second}", fontSize = 11.5.sp, color = muted(dark))
            }
        }
        LumeWidgetType.BATTERY -> {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 0
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ring(level / 100f, accent, 52.dp) {
                    Text("$level", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Battery", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text("$level%", fontSize = 12.sp, color = muted(dark))
                }
            }
        }
        LumeWidgetType.STORAGE -> {
            val stat = remember { StatFs(context.filesDir.path) }
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = total - free
            val fraction = if (total > 0) used.toFloat() / total else 0f
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ring(fraction, accent, 52.dp) {
                    Text("${(fraction * 100).roundToInt()}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Storage", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text("${gb(free)} free of ${gb(total)}", fontSize = 12.sp, color = muted(dark))
                }
            }
        }
        LumeWidgetType.DEVICE -> Column {
            Text("${Build.MANUFACTURER} ${Build.MODEL}".trim(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
            Text("Android ${Build.VERSION.RELEASE}", fontSize = 12.sp, color = muted(dark))
        }
        LumeWidgetType.APP_COUNT -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${AppRepository.apps.size}", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(Modifier.width(10.dp))
            Text(s.t("all_apps"), fontSize = 14.sp, color = fg(dark))
        }
        LumeWidgetType.LUME_AI -> Row(
            Modifier.fillMaxWidth().pressable(onClick = actions.ai),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LumeAiIcon(40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("LumeAI", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                Text(s.t("coming_soon_body").substringBefore('.'), fontSize = 11.sp, color = muted(dark), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            LumeIcon(LIcon.CHEVRON_RIGHT, muted(dark), Modifier.size(16.dp))
        }
        LumeWidgetType.NOTES -> {
            val sp = remember { context.getSharedPreferences("lume_widgets", Context.MODE_PRIVATE) }
            var note by remember { mutableStateOf(sp.getString("note", "") ?: "") }
            Column {
                Text(s.t("notes"), fontSize = 12.sp, color = muted(dark))
                Spacer(Modifier.height(6.dp))
                Box {
                    if (note.isEmpty()) Text("✎", fontSize = 13.sp, color = muted(dark).copy(alpha = 0.5f))
                    BasicTextField(
                        value = note,
                        onValueChange = {
                            note = it
                            sp.edit().putString("note", it).apply()
                        },
                        textStyle = TextStyle(color = fg(dark), fontSize = 13.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        LumeWidgetType.QUICK_APPS -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AppRepository.apps.take(4).forEach { RealAppIcon(it, 42.dp) }
        }
        LumeWidgetType.SEARCH -> Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                .pressable(onClick = actions.drawer)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LumeIcon(LIcon.SEARCH, muted(dark), Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(s.t("search_apps"), fontSize = 12.5.sp, color = muted(dark))
        }
        LumeWidgetType.UPDATE -> {
            val state = UpdateCenter.state
            Row(verticalAlignment = Alignment.CenterVertically) {
                LumeIcon(LIcon.SHIELD, accent, Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.t("updates"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text(
                        when (state) {
                            is UpdateCenter.State.Ready -> s.t("update_ready")
                            is UpdateCenter.State.Downloading -> s.t("update_downloading")
                            is UpdateCenter.State.UpToDate -> s.t("up_to_date")
                            else -> "Lume ${BuildConfig.VERSION_NAME}"
                        },
                        fontSize = 11.sp, color = muted(dark),
                    )
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        .pressable(onClick = actions.update)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) { Text(s.t("check_updates").substringBefore(' '), fontSize = 10.5.sp, color = accent) }
            }
        }
        LumeWidgetType.WALLPAPER -> {
            val wall = LocalWallpaper.current
            Row(
                Modifier.fillMaxWidth().pressable(onClick = actions.wallpaper),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp))) {
                    Wallpaper(wall, Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.t("wallpaper"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text(wall.name, fontSize = 12.sp, color = muted(dark))
                }
                LumeIcon(LIcon.CHEVRON_RIGHT, muted(dark), Modifier.size(16.dp))
            }
        }
        LumeWidgetType.ALARM -> {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val next = am?.nextAlarmClock
            Row(verticalAlignment = Alignment.CenterVertically) {
                LumeIcon(LIcon.CLOCK, accent, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(s.t("alarm"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg(dark))
                    Text(
                        next?.let {
                            java.time.Instant.ofEpochMilli(it.triggerTime).atZone(zone)
                                .format(DateTimeFormatter.ofPattern("HH:mm"))
                        } ?: "-",
                        fontSize = 12.sp, color = muted(dark),
                    )
                }
            }
        }
        LumeWidgetType.WORLD_CLOCK -> Column {
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 30.sp, fontWeight = FontWeight.Light, color = fg(dark))
            Text(
                prefs.city.ifBlank { zone.id.substringAfterLast('/') } + " · " + zone.id,
                fontSize = 11.sp, color = muted(dark),
            )
        }
    }
}

@Composable
fun WidgetCard(type: LumeWidgetType, prefs: Prefs, actions: WidgetActions) {
    GlassCard(Modifier.fillMaxWidth(), corner = 24.dp) {
        LumeWidgetContent(type, prefs, actions)
    }
}

private val quotes = listOf(
    "Simplicity is the soul of efficiency." to "Austin Freeman",
    "Make it work, make it right, make it fast." to "Kent Beck",
    "The details are not the details. They make the design." to "Charles Eames",
    "Light thinks it travels faster than anything but it is wrong." to "Terry Pratchett",
    "What we think, we become." to "Buddha",
    "Il meglio è nemico del bene." to "Voltaire",
)

private fun gb(bytes: Long): String = String.format(Locale.ROOT, "%.0f GB", bytes / 1_073_741_824.0)

@Composable
private fun AnalogClock(now: LocalTime, size: androidx.compose.ui.unit.Dp, accent: Color, fg: Color) {
    val minute = now.minute + now.second / 60f
    val hour = now.hour % 12 + minute / 60f
    Canvas(Modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f
        drawCircle(fg.copy(alpha = 0.08f), r, c)
        drawCircle(fg.copy(alpha = 0.18f), r, c, style = Stroke(width = 1.5f * density))
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90)
            val inner = r * 0.82f
            val outer = r * 0.9f
            drawLine(
                fg.copy(alpha = 0.35f),
                Offset(c.x + kotlin.math.cos(a).toFloat() * inner, c.y + kotlin.math.sin(a).toFloat() * inner),
                Offset(c.x + kotlin.math.cos(a).toFloat() * outer, c.y + kotlin.math.sin(a).toFloat() * outer),
                strokeWidth = 1.4f * density,
                cap = StrokeCap.Round,
            )
        }
        fun hand(angleDeg: Float, length: Float, width: Float, color: Color) {
            val a = Math.toRadians(angleDeg.toDouble() - 90)
            drawLine(
                color,
                c,
                Offset(c.x + kotlin.math.cos(a).toFloat() * length, c.y + kotlin.math.sin(a).toFloat() * length),
                strokeWidth = width,
                cap = StrokeCap.Round,
            )
        }
        hand(hour * 30f, r * 0.45f, 3.4f * density, fg)
        hand(minute * 6f, r * 0.62f, 2.2f * density, fg.copy(alpha = 0.8f))
        hand(now.second * 6f, r * 0.7f, 1.2f * density, accent)
        drawCircle(accent, r * 0.05f, c)
    }
}

@Composable
fun Ring(fraction: Float, color: Color, size: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f - 2f
            drawCircle(color.copy(alpha = 0.14f), r, style = Stroke(width = 4f * density))
            drawArc(
                color, -90f, 360f * fraction.coerceIn(0f, 1f), false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = 4f * density, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

// --------------------------------------------------------- widgets on home

@Composable
fun WidgetsPage(
    prefs: Prefs,
    store: PrefsStore,
    host: AppWidgetHost?,
    actions: WidgetActions,
    onAddWidget: () -> Unit,
    darkText: Boolean,
) {
    val s = LocalStrings.current
    val entries = widgetEntries(prefs.widgets)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (entries.isEmpty()) {
            GlassCard(Modifier.fillMaxWidth(), corner = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    LumeIcon(LIcon.SPARKLE, LocalAccent.current, Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(s.t("widgets"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = fg(LocalDark.current))
                    Text(s.t("widgets_empty"), fontSize = 12.sp, color = muted(LocalDark.current), textAlign = TextAlign.Center)
                }
            }
        }
        entries.forEach { entry ->
            Box {
                when {
                    entry.startsWith("lume:") -> {
                        val type = LumeWidgetType.byKey(entry.removePrefix("lume:"))
                        if (type != null) WidgetCard(type, prefs, actions)
                    }
                    entry.startsWith("sys:") -> {
                        val id = entry.removePrefix("sys:").toIntOrNull()
                        if (id != null) HostedAndroidWidget(host, id, Modifier.fillMaxWidth().height(220.dp))
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .pressable(scaleDown = 0.85f) {
                            store.set { it.copy(widgets = encodeWidgets(widgetEntries(it.widgets).filterNot { w -> w == entry })) }
                        },
                    contentAlignment = Alignment.Center,
                ) { LumeIcon(LIcon.CLOSE, Color.White.copy(alpha = 0.8f), Modifier.size(12.dp)) }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(90.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                .pressable(onClick = onAddWidget),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LumeIcon(LIcon.SPARKLE, if (darkText) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.7f), Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    s.t("add_widget"),
                    fontSize = 13.sp,
                    color = if (darkText) Color.Black.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.7f),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun HostedAndroidWidget(host: AppWidgetHost?, id: Int, modifier: Modifier = Modifier) {
    if (host == null) return
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val info = remember(id) { manager.getAppWidgetInfo(id) }
    if (info == null) {
        Box(modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            Text("Widget", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
        }
        return
    }
    AndroidView(
        factory = { ctx ->
            try {
                host.createView(ctx, id, info)
            } catch (_: Exception) {
                android.widget.TextView(ctx).apply {
                    text = "Widget"
                    setTextColor(0x66FFFFFF.toInt())
                    gravity = android.view.Gravity.CENTER
                }
            }
        },
        modifier = modifier.clip(RoundedCornerShape(20.dp)),
    )
}

// ----------------------------------------------------------- widget gallery

@Composable
fun WidgetGallery(prefs: Prefs, store: PrefsStore, host: AppWidgetHost?, onClose: () -> Unit) {
    val s = LocalStrings.current
    val dark = LocalDark.current
    val accent = LocalAccent.current
    val context = LocalContext.current
    val entries = widgetEntries(prefs.widgets)
    var pendingBind by remember { mutableStateOf(-1) }

    fun addWidget(entry: String) {
        val list = widgetEntries(store.value.widgets)
        if (list.none { it == entry }) {
            store.set { it.copy(widgets = encodeWidgets(list + entry)) }
        }
    }

    val bindLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingBind != -1) {
            addWidget("sys:$pendingBind")
        }
        pendingBind = -1
    }
    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            if (id != -1) {
                val manager = AppWidgetManager.getInstance(context)
                val info = manager.getAppWidgetInfo(id)
                if (info != null && !manager.bindAppWidgetIdIfAllowed(id, info.provider)) {
                    pendingBind = id
                    bindLauncher.launch(
                        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    )
                } else {
                    addWidget("sys:$id")
                }
            }
        }
    }

    AppChrome(s.t("widgets"), onClose) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Text(
                s.t("widgets_mine"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = Color.White.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(10.dp))
            LumeWidgetType.entries.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { type ->
                        val added = entries.contains("lume:${type.key}")
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (added) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f))
                                .border(1.dp, if (added) accent else Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                                .pressable(scaleDown = 0.95f) {
                                    if (added) {
                                        store.set { p -> p.copy(widgets = encodeWidgets(widgetEntries(p.widgets).filterNot { it == "lume:${type.key}" })) }
                                    } else {
                                        addWidget("lume:${type.key}")
                                    }
                                }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) { LumeIcon(type.icon, accent, Modifier.size(20.dp)) }
                            Spacer(Modifier.height(8.dp))
                            Text(widgetName(type, s), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White)
                            Text(
                                if (added) s.t("added") else s.t("add_widget_short"),
                                fontSize = 10.sp,
                                color = if (added) accent else Color.White.copy(alpha = 0.4f),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                s.t("widgets_android"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = Color.White.copy(alpha = 0.45f),
            )
            Spacer(Modifier.height(10.dp))
            PillButton(s.t("add_android_widget"), primary = false, onClick = {
                val id = host?.allocateAppWidgetId() ?: return@PillButton
                pickLauncher.launch(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                )
            })
            Spacer(Modifier.height(10.dp))
            Text(
                s.t("widgets_android_note"),
                fontSize = 11.5.sp,
                color = Color.White.copy(alpha = 0.4f),
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

private fun widgetName(type: LumeWidgetType, s: Strings): String = when (type) {
    LumeWidgetType.CLOCK -> "Clock"
    LumeWidgetType.ANALOG -> "Analog clock"
    LumeWidgetType.DATE -> "Date"
    LumeWidgetType.GREETING -> "Greeting"
    LumeWidgetType.WEATHER -> "Weather"
    LumeWidgetType.WEATHER_HOURS -> "Next hours"
    LumeWidgetType.CALENDAR -> "Calendar"
    LumeWidgetType.QUOTE -> "Quote"
    LumeWidgetType.BATTERY -> "Battery"
    LumeWidgetType.STORAGE -> "Storage"
    LumeWidgetType.DEVICE -> "Device"
    LumeWidgetType.APP_COUNT -> "Apps"
    LumeWidgetType.LUME_AI -> "LumeAI"
    LumeWidgetType.NOTES -> "Notes"
    LumeWidgetType.QUICK_APPS -> "Quick apps"
    LumeWidgetType.SEARCH -> "Search"
    LumeWidgetType.UPDATE -> "Updates"
    LumeWidgetType.WALLPAPER -> "Wallpaper"
    LumeWidgetType.ALARM -> "Alarm"
    LumeWidgetType.WORLD_CLOCK -> "World clock"
}
