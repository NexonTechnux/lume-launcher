package app.lume.launcher

import android.app.WallpaperManager
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    prefs: Prefs,
    store: PrefsStore,
    widgetHost: android.appwidget.AppWidgetHost?,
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
    val byPkg = remember(apps) { apps.associateBy { it.packageName } }
    val motion = rememberMotionScale()
    val columns = if (prefs.grid == 0) 4 else 5
    val perPage = columns * 4
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val homeData = remember(apps, prefs.homeItems, prefs.folders) {
        HomeLayout.resolve(context, apps, prefs.folders, prefs.homeItems)
    }
    val pages = ((homeData.items.size + perPage - 1) / perPage).coerceAtLeast(1) + 1 // last page: widgets
    val pager = rememberPagerState { pages }
    val dock = rememberDockApps()

    var folderOpen by remember { mutableStateOf<FolderSpec?>(null) }
    var naming by remember { mutableStateOf(false) }
    var nameHint by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var editorOrigin by remember { mutableStateOf(Offset.Zero) }
    val dropAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    BackHandler(enabled = folderOpen != null) {
        folderOpen = null
        nameHint = false
    }

    // Drag & drop state
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var dragged by remember { mutableStateOf<InstalledApp?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var hover by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(homeData.needsSave, apps) {
        if (apps.isNotEmpty() && homeData.needsSave) {
            store.set {
                it.copy(
                    homeItems = HomeLayout.encodeItems(homeData.items),
                    folders = HomeLayout.encodeFolders(homeData.folders),
                )
            }
        }
    }
    LaunchedEffect(pages) {
        if (pager.currentPage > pages - 1) pager.scrollToPage(pages - 1)
    }

    fun persist(items: List<String>, folders: List<FolderSpec>) {
        store.set {
            it.copy(
                homeItems = HomeLayout.encodeItems(items),
                folders = HomeLayout.encodeFolders(folders),
            )
        }
    }

    fun targetAt(pos: Offset, exclude: String?): String? =
        bounds.entries.firstOrNull { (key, rect) ->
            key != exclude && key != HomeLayout.LUME_AI && rect.contains(pos)
        }?.key

    fun drop() {
        val app = dragged
        val target = hover
        dragged = null
        hover = null
        if (app == null || target == null) return
        val draggedEntry = "app:${app.packageName}"
        if (draggedEntry == target) return
        val folders = homeData.folders.toMutableList()
        var items = homeData.items.toMutableList()
        when {
            target.startsWith("folder:") -> {
                val id = target.removePrefix("folder:")
                val index = folders.indexOfFirst { it.id == id }
                if (index < 0) return
                val folder = folders[index]
                if (folder.apps.contains(app.packageName)) return
                folders[index] = folder.copy(apps = folder.apps + app.packageName)
                items = items.filterNot { it == draggedEntry }.toMutableList()
                persist(items, folders)
            }
            target.startsWith("app:") -> {
                val targetPkg = target.removePrefix("app:")
                if (targetPkg == app.packageName) return
                val id = HomeLayout.newFolderId()
                folders.add(FolderSpec(id, s.t("folder"), listOf(targetPkg, app.packageName)))
                items = items.map { if (it == target) "folder:$id" else it }
                    .filterNot { it == draggedEntry }
                    .toMutableList()
                persist(items, folders)
                folderOpen = folders.first { it.id == id }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    fun renameWithAi(folder: FolderSpec) {
        val config = AiConfigStore.read(prefs)
        if (config == null) {
            nameHint = true
            return
        }
        nameHint = false
        naming = true
        scope.launch {
            try {
                val labels = folder.apps.mapNotNull { pkg -> byPkg[pkg]?.label }
                val name = AiClient.suggestFolderName(config, labels)
                val newId = if (folder.auto.isNotEmpty()) HomeLayout.newFolderId() else folder.id
                val folders = homeData.folders.map {
                    if (it.id == folder.id) it.copy(id = newId, name = name, auto = "") else it
                }
                val items = homeData.items.map {
                    if (it == "folder:${folder.id}") "folder:$newId" else it
                }
                persist(items, folders)
                folderOpen = folders.firstOrNull { it.id == newId }
            } catch (_: Exception) {
                nameHint = true
            } finally {
                naming = false
            }
        }
    }

    val homeScale by animateFloatAsState(
        if (drawerOpen) 0.93f else 1f,
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "homeScale",
    )
    val homeAlpha by animateFloatAsState(if (drawerOpen) 0.45f else 1f, tween(scaled(260, motion)), label = "homeAlpha")

    val rootSize = LocalWallSize.current
    val defaultRect = Rect(
        Offset(rootSize.width / 2f - 40f, rootSize.height - 220f),
        Size(80f, 80f),
    )
    val widgetActions = WidgetActions(
        weather = { onOpenScreen(LumeScreen.WEATHER, defaultRect) },
        ai = { onOpenScreen(LumeScreen.LUME_AI, defaultRect) },
        drawer = onOpenDrawer,
        wallpaper = { onOpenScreen(LumeScreen.WALLPAPERS, defaultRect) },
        update = {
            if (UpdateCenter.state is UpdateCenter.State.Ready) UpdateCenter.install(context)
            else UpdateCenter.checkNow(context)
        },
    )

    Box(Modifier.fillMaxSize()) {
        AnimatedWallpaper(wall, parallax = { pager.currentPageOffsetFraction })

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
                var topOrigin by remember { mutableStateOf(Offset.Zero) }
                Box(
                    Modifier
                        .onGloballyPositioned { topOrigin = it.positionInRoot() }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = { pos ->
                                    editorOrigin = topOrigin + pos
                                    editorOpen = true
                                    scope.launch {
                                        dropAnim.snapTo(0f)
                                        dropAnim.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
                                    }
                                }
                            )
                        }
                ) {
                    Column {
                        Enter(0) { HomeHeader(darkText) { rect -> onOpenScreen(LumeScreen.SETTINGS, rect) } }
                        Enter(70) {
                            Column {
                                Spacer(Modifier.height(8.dp))
                                ClockWidget(darkText, zone = zoneOf(prefs))
                            }
                        }
                        Enter(140) {
                            Column {
                                Spacer(Modifier.height(18.dp))
                                SearchPill(darkText, onClick = onOpenDrawer)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    beyondViewportPageCount = 1,
                ) { page ->
                    if (page < pages - 1) {
                        HomePage(
                            allItems = homeData.items,
                            folders = homeData.folders,
                            byPkg = byPkg,
                            page = page,
                            pager = pager,
                            columns = columns,
                            perPage = perPage,
                            showLabels = prefs.labels,
                            darkText = darkText,
                            bounds = bounds,
                            hover = hover,
                            draggedKey = dragged?.let { "app:${it.packageName}" },
                            onApp = onOpenApp,
                            onFolder = { folderOpen = it },
                            onLumeAi = { onOpenScreen(LumeScreen.LUME_AI, defaultRect) },
                            onDragStart = { app, local ->
                                bounds["app:${app.packageName}"]?.let { b ->
                                    dragged = app
                                    pointer = b.topLeft + local
                                    hover = null
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragBy = { amount ->
                                pointer += amount
                                hover = targetAt(pointer, exclude = dragged?.let { "app:${it.packageName}" })
                            },
                            onDrop = { drop() },
                            onCancel = { dragged = null; hover = null },
                        )
                    } else {
                        WidgetsPage(
                            prefs = prefs,
                            store = store,
                            host = widgetHost,
                            actions = widgetActions,
                            onAddWidget = { onOpenScreen(LumeScreen.WIDGETS, defaultRect) },
                            darkText = darkText,
                        )
                    }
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

        // The icon following the finger
        val dragApp = dragged
        if (dragApp != null) {
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (pointer.x - 34.dp.toPx()).roundToInt(),
                            (pointer.y - 34.dp.toPx()).roundToInt(),
                        )
                    }
                    .zIndex(10f)
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                        alpha = 0.95f
                    }
            ) {
                RealAppIcon(dragApp, 64.dp)
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 70.dp)
            ) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LumeIcon(LIcon.GESTURE, Color.White, Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.t("drag_hint"), fontSize = 11.5.sp, color = Color.White)
                }
            }
        }

        FolderHost(
            folder = folderOpen,
            byPkg = byPkg,
            naming = naming,
            nameHint = nameHint,
            onOpen = { app ->
                folderOpen = null
                nameHint = false
                onOpenApp(app)
            },
            onClose = { folderOpen = null; nameHint = false },
            onRenameAi = { folder -> renameWithAi(folder) },
        )

        // Long press on the home: a drop falls, ripples, and the editor rises.
        var editorSheet by remember { mutableStateOf(false) }
        LaunchedEffect(editorOpen) {
            if (editorOpen) {
                delay(160)
                editorSheet = true
            } else {
                editorSheet = false
            }
        }
        if (editorOpen) {
            Canvas(Modifier.fillMaxSize()) {
                val p = dropAnim.value
                val fallP = (p / 0.35f).coerceIn(0f, 1f)
                val rippleP = ((p - 0.30f) / 0.70f).coerceIn(0f, 1f)
                val dropY = editorOrigin.y - (1f - fallP) * 70.dp.toPx()
                if (p < 0.98f) {
                    drawCircle(
                        Color.White.copy(alpha = 0.4f * (1f - fallP * 0.5f)),
                        5.dp.toPx() * (1f - fallP * 0.4f),
                        Offset(editorOrigin.x, dropY),
                    )
                }
                if (rippleP > 0f && rippleP < 1f) {
                    val r = (rippleP * 420.dp.toPx()).coerceAtLeast(1f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.20f * (1f - rippleP)), Color.Transparent),
                            center = editorOrigin,
                            radius = r,
                        ),
                        r, editorOrigin,
                    )
                    drawCircle(
                        Color.White.copy(alpha = 0.22f * (1f - rippleP)),
                        r * 0.5f, editorOrigin,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = editorOpen && editorSheet,
            enter = fadeIn(tween(200)) + slideInVertically(tween(340)) { it },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { editorOpen = false }
                )
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    GlassCard(Modifier.fillMaxWidth(), corner = 32.dp) {
                        Text(
                            s.t("editor_title"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = fg(LocalDark.current),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorTile(LIcon.GRID, s.t("widget"), Modifier.weight(1f)) {
                                editorOpen = false
                                onOpenScreen(
                                    LumeScreen.WIDGETS,
                                    Rect(editorOrigin - Offset(30f, 30f), Size(60f, 60f)),
                                )
                            }
                            EditorTile(LIcon.IMAGE, s.t("wallpaper"), Modifier.weight(1f)) {
                                editorOpen = false
                                onOpenScreen(
                                    LumeScreen.WALLPAPERS,
                                    Rect(editorOrigin - Offset(30f, 30f), Size(60f, 60f)),
                                )
                            }
                            EditorTile(LIcon.SETTINGS, s.t("settings"), Modifier.weight(1f)) {
                                editorOpen = false
                                onOpenScreen(
                                    LumeScreen.SETTINGS,
                                    Rect(editorOrigin - Offset(30f, 30f), Size(60f, 60f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTile(icon: LIcon, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .pressable(scaleDown = 0.93f, onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) { LumeIcon(icon, accent, Modifier.size(22.dp)) }
        Spacer(Modifier.height(7.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = fg(LocalDark.current),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    val key = when (hour) {
        in 4..10 -> "greeting_morning"
        in 11..13 -> "greeting_lunch"
        in 14..16 -> "greeting_afternoon"
        in 17..20 -> "greeting_evening"
        else -> "greeting_night"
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
fun ClockWidget(darkText: Boolean, modifier: Modifier = Modifier, zone: ZoneId = ZoneId.systemDefault()) {
    val context = LocalContext.current
    var now by remember(zone) { mutableStateOf(LocalTime.now(zone)) }
    var date by remember(zone) { mutableStateOf(LocalDate.now(zone)) }
    LaunchedEffect(zone) {
        while (true) {
            now = LocalTime.now(zone)
            date = LocalDate.now(zone)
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
    allItems: List<String>,
    folders: List<FolderSpec>,
    byPkg: Map<String, InstalledApp>,
    page: Int,
    pager: PagerState,
    columns: Int,
    perPage: Int,
    showLabels: Boolean,
    darkText: Boolean,
    bounds: MutableMap<String, Rect>,
    hover: String?,
    draggedKey: String?,
    onApp: (InstalledApp) -> Unit,
    onFolder: (FolderSpec) -> Unit,
    onLumeAi: () -> Unit,
    onDragStart: (InstalledApp, Offset) -> Unit,
    onDragBy: (Offset) -> Unit,
    onDrop: () -> Unit,
    onCancel: () -> Unit,
) {
    val pageItems = allItems.drop(page * perPage).take(perPage)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rowHeight = maxHeight / 4
        val iconSize = (rowHeight - 26.dp).coerceIn(40.dp, 58.dp)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Read the pager state inside the layer: no recomposition per frame.
                    val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                    translationX = -offset * size.width * 0.3f
                    alpha = (1f - abs(offset) * 0.55f).coerceIn(0f, 1f)
                    val sc = 1f - abs(offset) * 0.07f
                    scaleX = sc
                    scaleY = sc
                }
        ) {
            pageItems.chunked(columns).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                    row.forEachIndexed { colIndex, entry ->
                        val index = rowIndex * columns + colIndex
                        HomeCell(
                            entry = entry,
                            index = index,
                            iconSize = iconSize,
                            showLabel = showLabels,
                            darkText = darkText,
                            folder = folders.firstOrNull { "folder:${it.id}" == entry },
                            app = entry.removePrefix("app:").takeIf { entry.startsWith("app:") }?.let { byPkg[it] },
                            byPkg = byPkg,
                            hovered = hover == entry,
                            modifier = Modifier.weight(1f),
                            onApp = onApp,
                            onFolder = onFolder,
                            onLumeAi = onLumeAi,
                            onBounds = { rect -> bounds[entry] = rect },
                            onDragStart = onDragStart,
                            onDragBy = onDragBy,
                            onDrop = onDrop,
                            onCancel = onCancel,
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HomeCell(
    entry: String,
    index: Int,
    iconSize: Dp,
    showLabel: Boolean,
    darkText: Boolean,
    folder: FolderSpec?,
    app: InstalledApp?,
    byPkg: Map<String, InstalledApp>,
    hovered: Boolean,
    modifier: Modifier = Modifier,
    onApp: (InstalledApp) -> Unit,
    onFolder: (FolderSpec) -> Unit,
    onLumeAi: () -> Unit,
    onBounds: (Rect) -> Unit,
    onDragStart: (InstalledApp, Offset) -> Unit,
    onDragBy: (Offset) -> Unit,
    onDrop: () -> Unit,
    onCancel: () -> Unit,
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
    val hoverScale by animateFloatAsState(if (hovered) 1.1f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "hover")
    val label = when {
        entry == HomeLayout.LUME_AI -> "LumeAI"
        folder != null -> HomeLayout.folderName(folder, LocalStrings.current)
        app != null -> app.label
        else -> ""
    }
    var rect by remember { mutableStateOf(Rect.Zero) }
    var lastDragEnd by remember { mutableStateOf(0L) }

    Column(
        modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 34f
                val sc = (0.86f + 0.14f * p) * hoverScale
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
                    onBounds(rect)
                }
                .then(
                    if (app != null) {
                        Modifier.pointerInput(app) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { local -> onDragStart(app, local) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    onDragBy(amount)
                                },
                                onDragEnd = {
                                    lastDragEnd = System.currentTimeMillis()
                                    onDrop()
                                },
                                onDragCancel = {
                                    lastDragEnd = System.currentTimeMillis()
                                    onCancel()
                                },
                            )
                        }.pointerInput(app) {
                            detectTapGestures(onTap = {
                                // A long-press drag must not also open the app.
                                if (System.currentTimeMillis() - lastDragEnd > 350) onApp(app)
                            })
                        }
                    } else {
                        Modifier.pressable(scaleDown = 0.88f) {
                            when {
                                folder != null -> onFolder(folder)
                                entry == HomeLayout.LUME_AI -> onLumeAi()
                            }
                        }
                    }
                )
                .then(
                    if (hovered) Modifier.border(2.dp, LocalAccent.current, RoundedCornerShape(20.dp))
                    else Modifier
                )
        ) {
            when {
                entry == HomeLayout.LUME_AI -> LumeAiIcon(iconSize)
                folder != null -> FolderIcon(folder, byPkg, iconSize)
                app != null -> RealAppIcon(app, iconSize)
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            AppLabel(label, darkText, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun LumeAiIcon(size: Dp) {
    val accent = LocalAccent.current
    Canvas(Modifier.size(size)) {
        val d = this.size.minDimension
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(accent, Color(0xFF8B5CF6)),
                start = Offset.Zero,
                end = Offset(d, d),
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(d * 0.30f),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                start = Offset.Zero,
                end = Offset(d * 0.7f, d * 0.7f),
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(d * 0.30f),
        )
        val sc = d / 24f * 0.52f
        translate(left = (d - 24f * sc) / 2f, top = (d - 24f * sc) / 2f) {
            scale(sc, sc, pivot = Offset.Zero) {
                drawGlyph(LIcon.SPARKLE, Color.White)
            }
        }
    }
}

@Composable
fun FolderIcon(folder: FolderSpec, byPkg: Map<String, InstalledApp>, size: Dp) {
    val members = folder.apps.mapNotNull { byPkg[it] }.take(4)
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(size * 0.11f),
        contentAlignment = Alignment.Center,
    ) {
        when {
            members.size == 1 -> RealAppIcon(members[0], size * 0.78f)
            members.isEmpty() -> LumeIcon(LIcon.GRID, Color.White.copy(alpha = 0.6f), Modifier.size(size * 0.4f))
            else -> {
                val mini = size * 0.35f
                Column(verticalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                    members.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(size * 0.06f)) {
                            row.forEach { RealAppIcon(it, mini) }
                            repeat(2 - row.size) {
                                Box(Modifier.size(mini).clip(RoundedCornerShape(mini * 0.3f)).background(Color.White.copy(alpha = 0.10f)))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderHost(
    folder: FolderSpec?,
    byPkg: Map<String, InstalledApp>,
    naming: Boolean,
    nameHint: Boolean,
    onOpen: (InstalledApp) -> Unit,
    onClose: () -> Unit,
    onRenameAi: (FolderSpec) -> Unit,
) {
    var held by remember { mutableStateOf<FolderSpec?>(null) }
    LaunchedEffect(folder) { if (folder != null) held = folder }
    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn(tween(180)) + scaleIn(tween(320), initialScale = 0.9f),
        exit = fadeOut(tween(140)) + scaleOut(tween(220), targetScale = 0.94f),
    ) {
        val shown = held ?: return@AnimatedVisibility
        val s = LocalStrings.current
        val dark = LocalDark.current
        val accent = LocalAccent.current
        val members = shown.apps.mapNotNull { byPkg[it] }
        var expanded by remember(shown.id) { mutableStateOf(false) }
        val heightFactor by animateFloatAsState(
            if (expanded) 0.92f else 0.52f,
            spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
            label = "folderHeight",
        )
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onClose() }
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(heightFactor)
            ) {
                GlassCard(Modifier.fillMaxSize(), corner = 32.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .pressable(scaleDown = 1f) { expanded = !expanded },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (dark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.15f))
                        )
                        Spacer(Modifier.width(8.dp))
                        LumeIcon(
                            LIcon.CHEVRON_DOWN,
                            muted(dark).copy(alpha = 0.7f),
                            Modifier.size(14.dp).graphicsLayer { rotationZ = if (expanded) 0f else 180f },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FolderIcon(shown, byPkg, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                HomeLayout.folderName(shown, s),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg(dark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${members.size} app",
                                fontSize = 12.sp,
                                color = muted(dark),
                            )
                        }
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .pressable(scaleDown = 0.9f) { onRenameAi(shown) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (naming) {
                                SmallSpinner()
                            } else {
                                LumeIcon(LIcon.SPARKLE, accent, Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (dark) 0.10f else 0.5f))
                                .pressable(scaleDown = 0.9f, onClick = onClose),
                            contentAlignment = Alignment.Center,
                        ) { LumeIcon(LIcon.CLOSE, fg(dark), Modifier.size(16.dp)) }
                    }
                    if (nameHint) {
                        Spacer(Modifier.height(8.dp))
                        Text(s.t("ai_not_configured"), fontSize = 11.5.sp, color = muted(dark))
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        members.chunked(4).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { member ->
                                    Column(
                                        Modifier.weight(1f).pressable(scaleDown = 0.9f) { onOpen(member) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        RealAppIcon(member, 48.dp)
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            member.label,
                                            fontSize = 10.5.sp,
                                            color = fg(dark),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        s.t("name_with_ai") + " ✦",
                        fontSize = 10.5.sp,
                        color = muted(dark).copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

private fun Modifier.heightInMax(): Modifier = this.heightIn(max = 360.dp)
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
        entries.forEachIndexed { index, entry -> DockIcon(entry, index) }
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
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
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
            when (state) {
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
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
    }
}

/** The wallpaper, slowly breathing - and drifting a little with the pages. */
@Composable
fun AnimatedWallpaper(spec: WallpaperSpec, modifier: Modifier = Modifier, parallax: () -> Float = { 0f }) {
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
                    translationX = (drift - 0.5f) * 36f - parallax() * 60f
                    translationY = (drift - 0.5f) * 26f
                }
        )
    }
}
