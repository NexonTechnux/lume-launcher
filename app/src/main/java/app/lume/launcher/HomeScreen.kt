package app.lume.launcher

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import kotlin.math.abs

@Composable
fun HomeScreen(
    prefs: Prefs,
    drawerOpen: Boolean,
    onOpenApp: (InstalledApp) -> Unit,
    onOpenScreen: (LumeScreen, Rect) -> Unit,
    onOpenDrawer: () -> Unit,
    onLock: () -> Unit,
) {
    val s = LocalStrings.current
    val wall = LocalWallpaper.current
    val darkText = wall.light
    val context = LocalContext.current
    val apps = AppRepository.apps
    val motion = rememberMotionScale()
    val columns = if (prefs.grid == 0) 4 else 5
    val perPage = columns * 5
    val pages = ((apps.size + perPage - 1) / perPage).coerceAtLeast(1)
    val pager = rememberPagerState { pages }
    val dock = rememberDockApps()
    var menuApp by remember { mutableStateOf<InstalledApp?>(null) }

    LaunchedEffect(pages) {
        if (pager.currentPage > pages - 1) pager.scrollToPage(pages - 1)
    }

    val homeScale by animateFloatAsState(
        if (drawerOpen) 0.93f else 1f,
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "homeScale",
    )
    val homeAlpha by animateFloatAsState(
        if (drawerOpen) 0.45f else 1f,
        tween(scaled(260, motion)),
        label = "homeAlpha",
    )

    Box(Modifier.fillMaxSize()) {
        AnimatedWallpaper(wall, parallax = pager.currentPageOffsetFraction)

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
                    detectTapGestures(onDoubleTap = { if (prefs.doubleTap) onLock() })
                }
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        scaleX = homeScale
                        scaleY = homeScale
                        alpha = homeAlpha
                    }
            ) {
                Spacer(Modifier.height(8.dp))
                Enter(0) { HomeHeader(darkText) { rect -> onOpenScreen(LumeScreen.SETTINGS, rect) } }
                Enter(70) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        ClockWidget(darkText)
                    }
                }
                Enter(140) {
                    Column {
                        Spacer(Modifier.height(18.dp))
                        SearchPill(darkText, onClick = onOpenDrawer)
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    HomePage(
                        apps = apps,
                        page = page,
                        pager = pager,
                        columns = columns,
                        perPage = perPage,
                        showLabels = prefs.labels,
                        darkText = darkText,
                        onOpen = onOpenApp,
                        onLongPress = { app -> menuApp = app },
                    )
                }
                if (pages > 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        PageDots(count = pages, selected = pager.currentPage, onLight = darkText)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                UpdateBanner()
                Spacer(Modifier.height(12.dp))
                Dock(dock, darkText, drawerOpen)
                Spacer(Modifier.height(10.dp))
            }
        }

        AppMenuHost(menuApp) { menuApp = null }
    }
}

/** Entrance for a block of the home screen: fade and rise, a beat after the one before. */
@Composable
private fun Enter(delayMs: Int, content: @Composable () -> Unit) {
    val motion = rememberMotionScale()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((delayMs * motion).toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(scaled(460, motion))) +
            slideInVertically(tween(scaled(460, motion))) { it / 4 },
    ) { content() }
}

@Composable
private fun HomeHeader(darkText: Boolean, onSettings: (Rect) -> Unit) {
    val s = LocalStrings.current
    val hour = remember { LocalTime.now().hour }
    val key = when {
        hour in 5..11 -> "greeting_morning"
        hour in 12..17 -> "greeting_afternoon"
        else -> "greeting_evening"
    }
    var rect by remember { mutableStateOf(Rect.Zero) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                s.t(key),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (darkText) Color(0xFF101014).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f),
            )
            Text(
                s.t("weather_clear"),
                fontSize = 12.sp,
                color = if (darkText) Color(0xFF101014).copy(alpha = 0.5f) else Color.White.copy(alpha = 0.55f),
            )
        }
        Box(
            Modifier
                .onGloballyPositioned { c ->
                    rect = Rect(c.positionInRoot(), Size(c.size.width.toFloat(), c.size.height.toFloat()))
                }
                .size(38.dp)
                .clip(CircleShape)
                .background(if (darkText) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f))
                .pressable { onSettings(rect) },
            contentAlignment = Alignment.Center,
        ) {
            LumeIcon(LIcon.SETTINGS, if (darkText) Color(0xFF101014) else Color.White, Modifier.size(18.dp))
        }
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
    val time = remember(now.hour, now.minute, is24) {
        now.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", locale))
    }
    val dateText = remember(date) {
        val raw = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
        raw.replaceFirstChar { it.titlecase(locale) }
    }
    val textColor = if (darkText) Color(0xFF0E0E12) else Color.White
    Column(modifier) {
        AnimatedContent(
            targetState = time,
            transitionSpec = {
                (slideInVertically(tween(380)) { it } + fadeIn(tween(260))) togetherWith
                    (slideOutVertically(tween(380)) { -it } + fadeOut(tween(180)))
            },
            label = "clock",
        ) { value ->
            Text(
                value,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2.5).sp,
                color = textColor,
                style = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
        }
        Text(dateText, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textColor.copy(alpha = 0.65f))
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
private fun HomePage(
    apps: List<InstalledApp>,
    page: Int,
    pager: PagerState,
    columns: Int,
    perPage: Int,
    showLabels: Boolean,
    darkText: Boolean,
    onOpen: (InstalledApp) -> Unit,
    onLongPress: (InstalledApp) -> Unit,
) {
    val pageApps = apps.drop(page * perPage).take(perPage)
    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rowHeight = maxHeight / 5
        val iconSize = (rowHeight - 24.dp).coerceIn(34.dp, 58.dp)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = -offset * size.width * 0.3f
                    alpha = (1f - abs(offset) * 0.55f).coerceIn(0f, 1f)
                    val sc = 1f - abs(offset) * 0.07f
                    scaleX = sc
                    scaleY = sc
                }
        ) {
            pageApps.chunked(columns).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                    row.forEachIndexed { colIndex, app ->
                        HomeAppCell(
                            app = app,
                            index = rowIndex * columns + colIndex,
                            iconSize = iconSize,
                            showLabel = showLabels,
                            darkText = darkText,
                            modifier = Modifier.weight(1f),
                            onOpen = onOpen,
                            onLongPress = onLongPress,
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HomeAppCell(
    app: InstalledApp,
    index: Int,
    iconSize: Dp,
    showLabel: Boolean,
    darkText: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (InstalledApp) -> Unit,
    onLongPress: (InstalledApp) -> Unit,
) {
    val motion = rememberMotionScale()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 30L * motion).toLong())
        shown = true
    }
    val p by animateFloatAsState(
        if (shown) 1f else 0f,
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "cell",
    )
    var rect by remember { mutableStateOf(Rect.Zero) }
    Column(
        modifier.graphicsLayer {
            alpha = p
            translationY = (1f - p) * 34f
            val sc = 0.86f + 0.14f * p
            scaleX = sc
            scaleY = sc
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .onGloballyPositioned { c ->
                    rect = Rect(c.positionInRoot(), Size(c.size.width.toFloat(), c.size.height.toFloat()))
                }
                .gesturePressable(
                    onTap = { onOpen(app) },
                    onLongPress = { onLongPress(app) },
                )
        ) {
            RealAppIcon(app, iconSize)
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            AppLabel(app.label, darkText, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Dock(entries: List<DockEntry>, darkText: Boolean, drawerOpen: Boolean) {
    if (entries.isEmpty()) return
    val context = LocalContext.current
    val bounce by animateFloatAsState(
        if (drawerOpen) 0.9f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "dockBounce",
    )
    val lift by animateDpAsState(
        if (drawerOpen) 12.dp else 0.dp,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "dockLift",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(74.dp)
            .graphicsLayer {
                scaleX = bounce
                scaleY = bounce
                translationY = lift.toPx()
            }
            .clip(CircleShape)
            .background(if (darkText) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEachIndexed { index, entry ->
            DockIcon(entry, index)
        }
    }
}

@Composable
private fun DockIcon(entry: DockEntry, index: Int) {
    val context = LocalContext.current
    val motion = rememberMotionScale()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((180L + index * 60L) * motion.toLong())
        shown = true
    }
    val p by animateFloatAsState(
        if (shown) 1f else 0f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "dockIcon",
    )
    Box(
        Modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 40f
                scaleX = 0.8f + 0.2f * p
                scaleY = 0.8f + 0.2f * p
            }
            .gesturePressable(onTap = { launchIntent(context, entry.intent) })
    ) {
        val shape = RoundedCornerShape(16.dp)
        if (entry.icon != null) {
            Image(
                entry.icon,
                contentDescription = entry.label,
                modifier = Modifier.size(52.dp).clip(shape),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(
                Modifier.size(52.dp).clip(shape).background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(entry.label.take(1).uppercase(), fontSize = 20.sp, color = Color.White)
            }
        }
    }
}

/** A quiet strip that appears when an update is downloading or ready. */
@Composable
fun UpdateBanner() {
    val s = LocalStrings.current
    val context = LocalContext.current
    val state = UpdateCenter.state
    val visible = state is UpdateCenter.State.Ready || state is UpdateCenter.State.Downloading
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + slideInVertically(tween(380)) { it } + scaleIn(tween(380), initialScale = 0.9f),
        exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it } + scaleOut(tween(240)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (val st = state) {
                is UpdateCenter.State.Ready -> {
                    LumeIcon(LIcon.CHECK, LocalAccent.current, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.t("update_ready"), Modifier.weight(1f), fontSize = 12.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(LocalAccent.current)
                            .pressable { UpdateCenter.install(context) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(s.t("install"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0C0C12))
                    }
                }
                is UpdateCenter.State.Downloading -> {
                    SmallSpinner()
                    Spacer(Modifier.width(10.dp))
                    Text(s.t("update_downloading"), fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.85f))
                }
                else -> {}
            }
        }
    }
}

@Composable
fun SmallSpinner(modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "angle",
    )
    Canvas(modifier.size(14.dp)) {
        drawArc(
            accent, angle, 270f, false,
            topLeft = Offset(1f, 1f),
            size = Size(size.width - 2f, size.height - 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
    }
}

/** The wallpaper, slowly breathing - and drifting a little with the pages. */
@Composable
fun AnimatedWallpaper(spec: WallpaperSpec, modifier: Modifier = Modifier, parallax: Float = 0f) {
    val motion = rememberMotionScale()
    val transition = rememberInfiniteTransition(label = "wall")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween((28000 * motion).toInt().coerceAtLeast(1), easing = LinearEasing),
            RepeatMode.Reverse,
        ),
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
                    translationX = (drift - 0.5f) * 36f - parallax * 60f
                    translationY = (drift - 0.5f) * 26f
                }
        )
    }
}
