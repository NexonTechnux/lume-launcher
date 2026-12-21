package app.lume.launcher

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class WeatherKind { CLEAR, PARTLY, CLOUDY, RAIN, SNOW, THUNDER, FOG }

data class HourForecast(val hour: String, val temp: Float, val kind: WeatherKind)

data class WeatherData(
    val city: String,
    val temp: Float,
    val feels: Float,
    val kind: WeatherKind,
    val isDay: Boolean,
    val hours: List<HourForecast>,
)

fun kindOf(code: Int): WeatherKind = when (code) {
    0 -> WeatherKind.CLEAR
    1, 2 -> WeatherKind.PARTLY
    3 -> WeatherKind.CLOUDY
    45, 48 -> WeatherKind.FOG
    in 51..67, in 80..82 -> WeatherKind.RAIN
    in 71..77, in 85..86 -> WeatherKind.SNOW
    in 95..99 -> WeatherKind.THUNDER
    else -> WeatherKind.CLOUDY
}

fun weatherLabel(kind: WeatherKind, s: Strings): String = s.t(
    when (kind) {
        WeatherKind.CLEAR -> "wx_clear"
        WeatherKind.PARTLY -> "wx_partly"
        WeatherKind.CLOUDY -> "wx_cloudy"
        WeatherKind.RAIN -> "wx_rain"
        WeatherKind.SNOW -> "wx_snow"
        WeatherKind.THUNDER -> "wx_thunder"
        WeatherKind.FOG -> "wx_fog"
    }
)

/** Fetches the weather from Open-Meteo (no API key) and shares it with every widget. */
object WeatherRepository {

    var data by mutableStateOf<WeatherData?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val main = Handler(Looper.getMainLooper())
    private var lastKey: String? = null
    private var lastFetch = 0L

    fun refresh(context: Context, lat: Float, lon: Float, city: String, force: Boolean = false) {
        if (lat.isNaN() || lon.isNaN()) return
        val key = "$lat,$lon"
        if (!force && key == lastKey && System.currentTimeMillis() - lastFetch < 30 * 60_000L) return
        lastKey = key
        lastFetch = System.currentTimeMillis()
        loading = true
        Thread {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,apparent_temperature,weather_code,is_day" +
                    "&hourly=temperature_2m,weather_code&forecast_days=2&timezone=auto"
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty("User-Agent", "Lume-Launcher")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val root = JSONObject(body)
                val cur = root.getJSONObject("current")
                val hourly = root.getJSONObject("hourly")
                val times = hourly.getJSONArray("time")
                val temps = hourly.getJSONArray("temperature_2m")
                val codes = hourly.getJSONArray("weather_code")
                val nowIso = cur.optString("time", "")
                val prefix = if (nowIso.length >= 13) nowIso.substring(0, 13) else ""
                val hours = mutableListOf<HourForecast>()
                for (i in 0 until times.length()) {
                    val t = times.getString(i)
                    if (prefix.isNotEmpty() && t.length >= 13 && t.substring(0, 13) < prefix) continue
                    val label = if (t.length >= 16) t.substring(11, 16) else t
                    hours += HourForecast(label, temps.getDouble(i).toFloat(), kindOf(codes.getInt(i)))
                    if (hours.size == 12) break
                }
                val result = WeatherData(
                    city = city.ifBlank { "Weather" },
                    temp = cur.getDouble("temperature_2m").toFloat(),
                    feels = cur.getDouble("apparent_temperature").toFloat(),
                    kind = kindOf(cur.getInt("weather_code")),
                    isDay = cur.optInt("is_day", 1) == 1,
                    hours = hours,
                )
                main.post {
                    data = result
                    loading = false
                    error = null
                }
            } catch (e: Exception) {
                main.post {
                    loading = false
                    error = e.message ?: "weather error"
                }
            }
        }.start()
    }
}

/** Sun, clouds, moon, rain, snow, thunder or fog - drawn and gently animated. */
@Composable
fun WeatherIcon(
    kind: WeatherKind,
    isDay: Boolean,
    size: Dp,
    temp: Float = 18f,
    animated: Boolean = true,
) {
    val warm = ((temp - 4f) / 32f).coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "wx")
    val spin by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(26000, easing = LinearEasing)),
        label = "spin",
    )
    val drift by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift",
    )
    val fall by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1700, easing = LinearEasing)),
        label = "fall",
    )
    val d = if (animated) drift else 0.5f
    val f = if (animated) fall else 0.3f
    val rot = if (animated) spin else 0f

    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val cx = s / 2f
        val cy = s / 2f
        val sunColor = lerp(Color(0xFFFFE08A), Color(0xFFFF9E4D), warm)

        fun sun(x: Float, y: Float, r: Float) {
            drawCircle(
                Brush.radialGradient(
                    listOf(sunColor.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(x, y), radius = r * 2.3f
                ),
                r * 2.3f, Offset(x, y)
            )
            rotate(rot, Offset(x, y)) {
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val dx = cos(a).toFloat()
                    val dy = sin(a).toFloat()
                    drawLine(
                        sunColor.copy(alpha = 0.85f),
                        Offset(x + dx * r * 1.5f, y + dy * r * 1.5f),
                        Offset(x + dx * r * 2f, y + dy * r * 2f),
                        strokeWidth = r * 0.17f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFF6D0), sunColor),
                    center = Offset(x - r * 0.25f, y - r * 0.25f),
                    radius = r * 1.5f
                ),
                r, Offset(x, y)
            )
        }

        fun moon(x: Float, y: Float, r: Float) {
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFBFCBFF).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(x, y), radius = r * 2.2f
                ),
                r * 2.2f, Offset(x, y)
            )
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(Offset(x - r, y - r), Size(2 * r, 2 * r)))
                addOval(Rect(Offset(x - r * 0.1f, y - r * 0.95f), Size(1.9f * r, 1.9f * r)))
            }
            drawPath(path, Color(0xFFE9ECFF))
            drawCircle(Color.White.copy(alpha = 0.9f), r * 0.07f, Offset(x + r * 1.15f, y - r * 0.85f))
            drawCircle(Color.White.copy(alpha = 0.5f), r * 0.05f, Offset(x + r * 0.55f, y - r * 1.35f))
        }

        fun cloud(x: Float, y: Float, r: Float, alpha: Float = 0.96f, color: Color = Color.White) {
            val dx = (d - 0.5f) * r * 0.5f
            val ox = x + dx
            drawCircle(color.copy(alpha = alpha), r * 0.5f, Offset(ox - r * 0.52f, y + r * 0.1f))
            drawCircle(color.copy(alpha = alpha), r * 0.7f, Offset(ox, y - r * 0.22f))
            drawCircle(color.copy(alpha = alpha), r * 0.48f, Offset(ox + r * 0.58f, y + r * 0.08f))
            drawRoundRect(
                color.copy(alpha = alpha),
                Offset(ox - r * 0.98f, y + r * 0.02f),
                Size(r * 2f, r * 0.6f),
                CornerRadius(r * 0.3f),
            )
        }

        fun drops(x: Float, y: Float, r: Float, count: Int) {
            for (i in 0 until count) {
                val px = x - r * 0.75f + i * (r * 1.5f / (count - 1).coerceAtLeast(1))
                val phase = ((f + i * 0.19f) % 1f)
                val py = y + r * 0.65f + phase * r * 1.1f
                drawLine(
                    Color(0xFF9BD6FF).copy(alpha = 0.9f * (1f - phase)),
                    Offset(px, py),
                    Offset(px - r * 0.05f, py + r * 0.18f),
                    strokeWidth = r * 0.09f,
                    cap = StrokeCap.Round,
                )
            }
        }

        fun flakes(x: Float, y: Float, r: Float) {
            for (i in 0 until 5) {
                val phase = ((f + i * 0.21f) % 1f)
                val px = x - r * 0.7f + i * (r * 1.4f / 4f) + sin((phase + i) * 6.28f) * r * 0.08f
                val py = y + r * 0.6f + phase * r * 1.0f
                drawCircle(Color.White.copy(alpha = 0.9f * (1f - phase)), r * 0.06f, Offset(px, py))
            }
        }

        fun bolt(x: Float, y: Float, r: Float) {
            val flash = if (f < 0.22f) 1f else 0.22f
            val path = Path().apply {
                moveTo(x + r * 0.12f, y)
                lineTo(x - r * 0.22f, y + r * 0.5f)
                lineTo(x + r * 0.05f, y + r * 0.5f)
                lineTo(x - r * 0.08f, y + r * 0.95f)
                lineTo(x + r * 0.32f, y + r * 0.32f)
                lineTo(x + r * 0.02f, y + r * 0.32f)
                close()
            }
            drawPath(path, Color(0xFFFFD84D).copy(alpha = flash))
        }

        when (kind) {
            WeatherKind.CLEAR -> if (isDay) sun(cx, cy, s * 0.17f) else moon(cx, cy, s * 0.19f)
            WeatherKind.PARTLY -> {
                if (isDay) sun(cx - s * 0.10f, cy - s * 0.14f, s * 0.13f)
                else moon(cx - s * 0.10f, cy - s * 0.16f, s * 0.14f)
                cloud(cx + s * 0.05f, cy + s * 0.14f, s * 0.17f)
            }
            WeatherKind.CLOUDY -> {
                cloud(cx - s * 0.10f, cy - s * 0.08f, s * 0.15f, alpha = 0.5f)
                cloud(cx + s * 0.06f, cy + s * 0.10f, s * 0.18f)
            }
            WeatherKind.RAIN -> {
                cloud(cx, cy - s * 0.08f, s * 0.18f)
                drops(cx, cy + s * 0.02f, s * 0.18f, 4)
            }
            WeatherKind.SNOW -> {
                cloud(cx, cy - s * 0.08f, s * 0.18f)
                flakes(cx, cy + s * 0.02f, s * 0.18f)
            }
            WeatherKind.THUNDER -> {
                cloud(cx, cy - s * 0.10f, s * 0.18f)
                drops(cx - s * 0.12f, cy, s * 0.18f, 2)
                bolt(cx + s * 0.10f, cy + s * 0.02f, s * 0.18f)
            }
            WeatherKind.FOG -> {
                cloud(cx, cy - s * 0.12f, s * 0.16f, alpha = 0.45f)
                for (i in 0 until 3) {
                    val y = cy + s * (0.08f + i * 0.09f)
                    drawRoundRect(
                        Color.White.copy(alpha = 0.5f - i * 0.12f),
                        Offset(cx - s * 0.2f + (d - 0.5f) * s * 0.06f, y),
                        Size(s * 0.4f, s * 0.035f),
                        CornerRadius(s * 0.02f),
                    )
                }
            }
        }
    }
}

// --------------------------------------------------------------- widgets/app

@Composable
fun WeatherWidget(onOpen: () -> Unit) {
    val s = LocalStrings.current
    val data = WeatherRepository.data
    GlassCard(Modifier.fillMaxWidth().pressable(onClick = onOpen), corner = 26.dp) {
        if (data == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(WeatherKind.PARTLY, true, 52.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(s.t("weather"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text(
                        if (WeatherRepository.loading) "…" else s.t("place_sub"),
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.5f),
                    )
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherIcon(data.kind, data.isDay, 56.dp, data.temp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("${data.temp.roundToInt()}°", fontSize = 34.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = (-1).sp)
                    Text(weatherLabel(data.kind, s), fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                    Text(data.city, fontSize = 11.sp, color = Color.White.copy(alpha = 0.4f))
                }
                LumeIcon(LIcon.CHEVRON_RIGHT, Color.White.copy(alpha = 0.4f), Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun WeatherHoursWidget(onOpen: () -> Unit) {
    val s = LocalStrings.current
    val data = WeatherRepository.data
    GlassCard(Modifier.fillMaxWidth().pressable(onClick = onOpen), corner = 26.dp) {
        Text(s.t("next_hours"), fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
        Spacer(Modifier.height(10.dp))
        if (data == null || data.hours.isEmpty()) {
            Text("…", fontSize = 13.sp, color = Color.White.copy(alpha = 0.4f))
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                data.hours.forEach { hour ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(hour.hour, fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.55f))
                        Spacer(Modifier.height(6.dp))
                        WeatherIcon(hour.kind, true, 24.dp, hour.temp, animated = false)
                        Spacer(Modifier.height(4.dp))
                        Text("${hour.temp.roundToInt()}°", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherApp(prefs: Prefs, onClose: () -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    val data = WeatherRepository.data
    val context = androidx.compose.ui.platform.LocalContext.current
    AppChrome(
        s.t("weather"),
        onClose,
        trailing = {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .pressable {
                        WeatherRepository.refresh(
                            context,
                            prefs.lat,
                            prefs.lon,
                            prefs.city,
                            force = true,
                        )
                    },
                contentAlignment = Alignment.Center,
            ) { SmallSpinner() }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            if (data == null) {
                Spacer(Modifier.height(60.dp))
                WeatherIcon(WeatherKind.PARTLY, true, 110.dp)
                Spacer(Modifier.height(18.dp))
                Text(
                    if (WeatherRepository.loading) s.t("checking_updates") else s.t("place_sub"),
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                WeatherRepository.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 11.sp, color = Color(0xFFFFB4B4), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            } else {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(10.dp))
                    WeatherIcon(data.kind, data.isDay, 140.dp, data.temp)
                    Text(
                        "${data.temp.roundToInt()}°",
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        letterSpacing = (-3).sp,
                    )
                    Text(weatherLabel(data.kind, s), fontSize = 15.sp, color = Color.White.copy(alpha = 0.7f))
                    Text(
                        "${data.city} · ${s.t("feels_like")} ${data.feels.roundToInt()}°",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.45f),
                    )
                }
                Spacer(Modifier.height(22.dp))
                GlassCard(Modifier.fillMaxWidth(), corner = 26.dp) {
                    Text(s.t("next_hours"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        data.hours.forEach { hour ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(hour.hour, fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.5f))
                                Spacer(Modifier.height(6.dp))
                                WeatherIcon(hour.kind, true, 30.dp, hour.temp, animated = false)
                                Spacer(Modifier.height(4.dp))
                                Text("${hour.temp.roundToInt()}°", fontSize = 11.5.sp, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                GlassCard(Modifier.fillMaxWidth(), corner = 26.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LumeIcon(LIcon.GLOBE, accent, Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.t("weather_source"),
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.45f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
