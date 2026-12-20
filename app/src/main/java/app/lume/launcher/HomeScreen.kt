package app.lume.launcher

import android.content.Context
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    prefs: Prefs,
    onOpenDemo: (DemoApp, Rect) -> Unit,
    onOpenQuick: (QuickApp, Rect) -> Unit,
    onOpenDrawer: () -> Unit,
    onLock: () -> Unit,
) {
    val s = LocalStrings.current
    val wall = LocalWallpaper.current
    val darkText = wall.light
    val motion = rememberMotionScale()

    Box(Modifier.fillMaxSize()) {
        AnimatedWallpaper(wall)

        var drag by remember { mutableStateOf(0f) }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(prefs.swipeUp) {
                    if (!prefs.swipeUp) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = { if (drag < -60f) onOpenDrawer(); drag = 0f },
                    ) { _, amount -> drag += amount }
                }
                .pointerInput(prefs.doubleTap, onLock) {
                    detectTapGestures(
                        onDoubleTap = { if (prefs.doubleTap) onLock() }
                    )
                }
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Greeting(darkText)
                Spacer(Modifier.height(6.dp))
                ClockWidget(darkText)
                Spacer(Modifier.height(20.dp))
                SearchPill(darkText, onClick = onOpenDrawer)
                Spacer(Modifier.weight(1f))
                val columns = if (prefs.grid == 0) 4 else 5
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    demoApps.chunked(columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { app ->
                                val index = demoApps.indexOf(app)
                                AppCell(
                                    app = app,
                                    darkText = darkText,
                                    showLabel = prefs.labels,
                                    iconSize = if (columns == 4) 56.dp else 50.dp,
                                    index = index,
                                    motion = motion,
                                    modifier = Modifier.weight(1f),
                                    onOpen = onOpenDemo,
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (prefs.dock) Dock(darkText, onOpenQuick)
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun Greeting(darkText: Boolean) {
    val s = LocalStrings.current
    val hour = remember { LocalTime.now().hour }
    val key = when {
        hour in 5..11 -> "greeting_morning"
        hour in 12..17 -> "greeting_afternoon"
        else -> "greeting_evening"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            s.t(key),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (darkText) Color(0xFF101014).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.75f),
            modifier = Modifier.weight(1f),
        )
        Text(
            s.t("weather_clear"),
            fontSize = 13.sp,
            color = if (darkText) Color(0xFF101014).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.6f),
        )
    }
}

@Composable
fun ClockWidget(darkText: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            date = LocalDate.now()
            delay(1000)
        }
    }
    val locale = Locale.getDefault()
    val is24 = remember { DateFormat.is24HourFormat(context) }
    val timePattern = if (is24) "HH:mm" else "h:mm"
    val time = remember(now, is24) { now.format(DateTimeFormatter.ofPattern(timePattern, locale)) }
    val dateText = remember(date) {
        val raw = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
        raw.replaceFirstChar { it.titlecase(locale) }
    }
    val textColor = if (darkText) Color(0xFF0E0E12) else Color.White
    Column(modifier) {
        Text(
            time,
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-2.5).sp,
            color = textColor,
            style = androidx.compose.material3.LocalTextStyle.current.copy(
                fontFeatureSettings = "tnum"
            ),
        )
        Text(
            dateText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = textColor.copy(alpha = 0.65f),
        )
    }
}

@Composable
private fun SearchPill(darkText: Boolean, onClick: () -> Unit) {
    val s = LocalStrings.current
    val fgColor = if (darkText) Color(0xFF101014) else Color.White
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .pressable(onClick = onClick)
            .clip(CircleShape)
            .background(if (darkText) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumeIcon(LIcon.SEARCH, fgColor.copy(alpha = 0.7f), Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(s.t("search_apps"), fontSize = 14.sp, color = fgColor.copy(alpha = 0.6f))
    }
}

@Composable
private fun AppCell(
    app: DemoApp,
    darkText: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    index: Int,
    motion: Float,
    modifier: Modifier = Modifier,
    onOpen: (DemoApp, Rect) -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 28L * motion).toLong())
        shown = true
    }
    val p by animateFloatAsState(
        if (shown) 1f else 0f,
        tween(durationMillis = (420 * motion).toInt().coerceAtLeast(1)),
        label = "cellIn",
    )
    var rect by remember { mutableStateOf(Rect.Zero) }
    val s = LocalStrings.current
    Column(
        modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 28f
                val sc = 0.9f + 0.1f * p
                scaleX = sc
                scaleY = sc
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .onGloballyPositioned { c ->
                    rect = Rect(
                        offset = c.positionInRoot(),
                        size = Size(c.size.width.toFloat(), c.size.height.toFloat()),
                    )
                }
                .pressable { onOpen(app, rect) }
        ) {
            AppIcon(app, iconSize)
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            AppLabel(s.t(app.labelKey), darkText, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Dock(darkText: Boolean, onOpenQuick: (QuickApp, Rect) -> Unit) {
    val context = LocalContext.current
    val shape = CircleShape
    Row(
        Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(shape)
            .background(if (darkText) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        quickApps.forEach { q ->
            var rect by remember { mutableStateOf(Rect.Zero) }
            Box(
                Modifier
                    .onGloballyPositioned { c ->
                        rect = Rect(c.positionInRoot(), Size(c.size.width.toFloat(), c.size.height.toFloat()))
                    }
                    .pressable {
                        val intent = q.intent(context)
                        if (resolveIntent(context, intent)) launch(context, intent)
                        else onOpenQuick(q, rect)
                    }
            ) {
                QuickIcon(q, 52.dp)
            }
        }
    }
}

@Composable
fun QuickIcon(q: QuickApp, size: Dp) {
    Canvas(Modifier.size(size)) {
        val d = this.size.minDimension
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                q.colors,
                start = Offset.Zero,
                end = Offset(d, d),
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(d * 0.30f),
        )
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                start = Offset.Zero,
                end = Offset(d * 0.7f, d * 0.7f),
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(d * 0.30f),
        )
        val sc = d / 24f * 0.5f
        translate(left = (d - 24f * sc) / 2f, top = (d - 24f * sc) / 2f) {
            scale(sc, sc, pivot = Offset.Zero) {
                drawGlyph(q.icon, Color.White)
            }
        }
    }
}

/** The wallpaper, slowly breathing - a quiet, synced motion. */
@Composable
fun AnimatedWallpaper(spec: WallpaperSpec, modifier: Modifier = Modifier) {
    val motion = rememberMotionScale()
    val transition = rememberInfiniteTransition(label = "wall")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween((28000 * motion).toInt().coerceAtLeast(1), easing = LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "drift",
    )
    Box(modifier.fillMaxSize()) {
        Wallpaper(
            spec,
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sc = 1.06f
                    scaleX = sc
                    scaleY = sc
                    translationX = (drift - 0.5f) * 36f
                    translationY = (drift - 0.5f) * 26f
                }
        )
    }
}
