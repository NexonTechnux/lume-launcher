package app.lume.launcher

import android.app.role.RoleManager
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private const val SETUP_STEPS = 8

@Composable
fun SetupFlow(prefs: Prefs, store: PrefsStore, onDone: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    BackHandler(enabled = step > 0) { step-- }
    val wall = LocalWallpaper.current
    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = wall, animationSpec = tween(700), label = "setupWall") { spec ->
            Wallpaper(spec, Modifier.fillMaxSize().blur(30.dp))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.62f))
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            if (step > 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .pressable { step-- },
                        contentAlignment = Alignment.Center,
                    ) { LumeIcon(LIcon.CHEVRON_LEFT, Color.White, Modifier.size(18.dp)) }
                    Spacer(Modifier.width(16.dp))
                    StepProgress(step - 1, SETUP_STEPS, Modifier.weight(1f))
                    Spacer(Modifier.width(14.dp))
                    Text("$step/$SETUP_STEPS", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
                }
            }
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (slideInHorizontally(tween(420)) { it / 3 } + fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(180)))
                },
                label = "setupStep",
                modifier = Modifier.weight(1f),
            ) { st ->
                when (st) {
                    0 -> WelcomeStep { step++ }
                    1 -> LanguageStep(prefs, store) { step++ }
                    2 -> PlaceStep(prefs, store) { step++ }
                    3 -> WallpaperStep(prefs, store) { step++ }
                    4 -> StyleStep(prefs, store) { step++ }
                    5 -> HomeSetupStep { step++ }
                    6 -> SupportStep { step++ }
                    7 -> TelegramStep { step++ }
                    else -> ReadyStep {
                        store.set { it.copy(setupDone = true) }
                        onDone()
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupTitle(text: String) {
    Text(
        text,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
    )
}

@Composable
private fun SetupSub(text: String) {
    Text(text, fontSize = 15.sp, color = Color.White.copy(alpha = 0.62f), lineHeight = 22.sp)
}

// ------------------------------------------------------------------ welcome

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    val s = LocalStrings.current
    var lumeShown by remember { mutableStateOf(false) }
    var zoomed by remember { mutableStateOf(false) }
    var showText by remember { mutableStateOf(false) }
    val zoom = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(Unit) {
        delay(800)
        lumeShown = true
        delay(1700)
        zoom.animateTo(7f, tween(1100, easing = FastOutSlowInEasing))
        zoomed = true
        showText = true
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(420.dp), contentAlignment = Alignment.Center) {
            if (!zoomed) {
                PhoneMock(
                    lume = lumeShown,
                    modifier = Modifier
                        .size(198.dp, 380.dp)
                        .graphicsLayer {
                            scaleX = zoom.value
                            scaleY = zoom.value
                            alpha = (1f - (zoom.value - 1f) / 6f).coerceIn(0f, 1f)
                        },
                )
            } else {
                LumeOrb(120.dp)
            }
        }
        AnimatedVisibility(
            showText,
            enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Lume", fontSize = 52.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = (-2).sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    s.t("tagline"),
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            showText,
            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 2 },
        ) {
            Column(Modifier.fillMaxWidth()) {
                PillButton(s.t("get_started"), onClick = onNext)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** A little phone: a generic launcher first, then Lume. */
@Composable
private fun PhoneMock(lume: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(36.dp)
    Box(
        modifier
            .clip(shape)
            .background(Color(0xFF0B0B10))
            .border(2.dp, Color.White.copy(alpha = 0.18f), shape)
    ) {
        AnimatedContent(
            targetState = lume,
            transitionSpec = {
                (slideInVertically(tween(700)) { it } + fadeIn(tween(500))) togetherWith
                    (slideOutVertically(tween(700)) { -it } + fadeOut(tween(400)))
            },
            label = "phoneScreen",
        ) { isLume ->
            if (isLume) LumeMiniHome() else GenericMiniHome()
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 9.dp)
                .size(46.dp, 11.dp)
                .clip(CircleShape)
                .background(Color.Black)
        )
    }
}

@Composable
private fun GenericMiniHome() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF121218))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("09:41", fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.weight(1f))
            repeat(3) {
                Box(Modifier.padding(start = 4.dp).size(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
            }
        }
        Spacer(Modifier.height(26.dp))
        repeat(4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(4) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.10f)))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.18f)))
            }
        }
    }
}

@Composable
private fun LumeMiniHome() {
    val wall = LocalWallpaper.current
    val textColor = if (wall.light) Color(0xFF101014) else Color.White
    val apps = AppRepository.apps.take(8)
    Box(Modifier.fillMaxSize()) {
        Wallpaper(wall)
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("09:41", fontSize = 8.sp, color = textColor.copy(alpha = 0.7f))
                Spacer(Modifier.weight(1f))
                repeat(3) {
                    Box(Modifier.padding(start = 4.dp).size(5.dp).clip(CircleShape).background(textColor.copy(alpha = 0.5f)))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("09:41", fontSize = 30.sp, fontWeight = FontWeight.Light, color = textColor, letterSpacing = (-1).sp)
            Text("Lume", fontSize = 8.sp, color = textColor.copy(alpha = 0.6f))
            Spacer(Modifier.height(20.dp))
            apps.chunked(4).take(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { RealAppIcon(it, 28.dp) }
                    repeat(4 - row.size) {
                        Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(textColor.copy(alpha = 0.12f)))
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (wall.light) Color.White.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.14f)),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                apps.take(4).forEach { RealAppIcon(it, 20.dp) }
            }
        }
    }
}

@Composable
fun LumeOrb(size: Dp) {
    val accent = LocalAccent.current
    val t = rememberInfiniteTransition(label = "orb")
    val rot by t.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "rot"
    )
    val breathe by t.animateFloat(
        0.96f, 1.04f,
        infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    Canvas(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            }
    ) {
        val c = center
        val r = this.size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(
                listOf(accent.copy(alpha = 0.95f), Color(0xFF7B5CFF).copy(alpha = 0.30f), Color.Transparent),
                center = c,
                radius = r,
            ),
            radius = r,
            center = c,
        )
        rotate(rot, c) {
            drawArc(
                Color.White.copy(alpha = 0.9f),
                20f, 80f, false,
                topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.78f),
                size = Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = 2.4f * density, cap = StrokeCap.Round),
            )
            drawCircle(Color.White, 3f * density, Offset(c.x + r * 0.78f * cos(Math.toRadians(20.0)).toFloat(), c.y + r * 0.78f * sin(Math.toRadians(20.0)).toFloat()))
        }
        drawCircle(Color.White.copy(alpha = 0.9f), 2.2f * density, Offset(c.x, c.y))
    }
}

// ----------------------------------------------------------------- language

@Composable
private fun LanguageStep(prefs: Prefs, store: PrefsStore, onNext: () -> Unit) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("lang_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("lang_sub"))
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            I18n.languages.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { lang ->
                        LanguageCard(
                            lang,
                            selected = prefs.language == lang.code,
                            modifier = Modifier.weight(1f),
                        ) { store.set { it.copy(language = lang.code) } }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PillButton(s.t("continue"), onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

// -------------------------------------------------------------------- place

@Composable
private fun PlaceStep(prefs: Prefs, store: PrefsStore, onNext: () -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var denied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val loc = lastKnownLocation(context)
            if (loc != null) {
                store.set {
                    it.copy(
                        lat = loc.first,
                        lon = loc.second,
                        city = "GPS",
                        useLocation = true,
                    )
                }
            } else {
                denied = true
            }
        } else {
            denied = true
        }
    }
    val results = remember(query) { findPlace(query) }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("place_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("place_sub"))
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LumeIcon(LIcon.SEARCH, Color.White.copy(alpha = 0.6f), Modifier.size(17.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("Roma, Tokyo, New York…", color = Color.White.copy(alpha = 0.4f), fontSize = 14.sp)
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            results.forEach { place ->
                val selected = prefs.city == place.city && prefs.timezone == place.zone
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f))
                        .pressable(scaleDown = 0.97f) {
                            store.set {
                                it.copy(
                                    city = place.city,
                                    timezone = place.zone,
                                    lat = place.lat,
                                    lon = place.lon,
                                    useLocation = false,
                                )
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(place.city, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White)
                        Text("${place.country} · ${place.zone}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f))
                    }
                    if (selected) LumeIcon(LIcon.CHECK, accent, Modifier.size(16.dp))
                }
            }
        }
        if (denied) {
            Text(
                s.t("location_denied"),
                fontSize = 11.5.sp,
                color = Color(0xFFFFB4B4),
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        PillButton(s.t("use_location"), primary = false, onClick = {
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        })
        Spacer(Modifier.height(8.dp))
        PillButton(s.t("continue"), onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

private fun lastKnownLocation(context: android.content.Context): Pair<Float, Float>? = try {
    val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
    lm?.let { manager ->
        listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider ->
                try {
                    manager.getLastKnownLocation(provider)
                } catch (_: SecurityException) {
                    null
                }
            }
            .maxByOrNull { it.time }
            ?.let { it.latitude.toFloat() to it.longitude.toFloat() }
    }
} catch (_: Exception) {
    null
}

// ---------------------------------------------------------------- wallpaper
@Composable
private fun WallpaperStep(prefs: Prefs, store: PrefsStore, onNext: () -> Unit) {
    val s = LocalStrings.current
    val pager = rememberPagerState(initialPage = prefs.wallpaper) { wallpapers.size }
    LaunchedEffect(pager.currentPage) {
        store.set { it.copy(wallpaper = pager.currentPage) }
    }
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("wall_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("wall_sub"))
        Spacer(Modifier.height(20.dp))
        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            pageSpacing = 14.dp,
        ) { page ->
            val shape = RoundedCornerShape(30.dp)
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            ) {
                Wallpaper(wallpapers[page])
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        wallpapers[page].name,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            WallDots(pager.currentPage)
        }
        Spacer(Modifier.height(16.dp))
        PillButton(s.t("continue"), onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WallDots(selected: Int) {
    val accent = LocalAccent.current
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        wallpapers.indices.forEach { i ->
            val w by androidx.compose.animation.core.animateDpAsState(
                if (i == selected) 16.dp else 5.dp,
                androidx.compose.animation.core.spring(),
                label = "wd",
            )
            Box(
                Modifier
                    .height(5.dp)
                    .width(w)
                    .clip(CircleShape)
                    .background(if (i == selected) accent else Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

// -------------------------------------------------------------------- style

@Composable
private fun StyleStep(prefs: Prefs, store: PrefsStore, onNext: () -> Unit) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("style_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("style_sub"))
        Spacer(Modifier.height(20.dp))
        GlassCard(Modifier.fillMaxWidth(), corner = 28.dp) {
            Text(s.t("appearance"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(8.dp))
            Segmented(listOf(s.t("light"), s.t("dark")), if (prefs.dark) 1 else 0) {
                store.set { p -> p.copy(dark = it == 1) }
            }
            Spacer(Modifier.height(10.dp))
            Segmented(listOf(s.t("theme_glass"), s.t("theme_material")), prefs.themeStyle) { index ->
                store.set { p -> p.copy(themeStyle = index) }
            }
            Spacer(Modifier.height(18.dp))
            Text(s.t("accent_color"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                accents.forEachIndexed { i, a ->
                    AccentSwatch(a.color, prefs.accent == i) { store.set { it.copy(accent = i) } }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(s.t("search_engine"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                searchEngines.forEachIndexed { i, engine ->
                    val selected = prefs.searchEngine == i
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (selected) LocalAccent.current.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (selected) LocalAccent.current else Color.White.copy(alpha = 0.10f), CircleShape)
                            .pressable(scaleDown = 0.95f) { store.set { it.copy(searchEngine = i) } }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(engine.name, fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        MiniHomePreview(prefs)
        Spacer(Modifier.weight(1f))
        PillButton(s.t("continue"), onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun MiniHomePreview(prefs: Prefs) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
    ) {
        Wallpaper(wallpapers[prefs.wallpaper])
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (prefs.dark) 0.25f else 0.05f)))
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("09:41", fontSize = 30.sp, fontWeight = FontWeight.Light, color = Color.White, letterSpacing = (-1).sp)
            Text("Lume · prototype", fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val previewApps = AppRepository.apps.take(5)
                if (previewApps.isEmpty()) {
                    repeat(5) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.White.copy(alpha = 0.25f))
                        )
                    }
                } else {
                    previewApps.forEach { RealAppIcon(it, 30.dp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(4) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.5f)))
                }
            }
        }
    }
}

// --------------------------------------------------------------- home setup

@Composable
private fun HomeSetupStep(onNext: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val accent = LocalAccent.current
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onNext() }

    val requestHome: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (rm.isRoleHeld(RoleManager.ROLE_HOME)) onNext()
                else roleRequest.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
            } else {
                try {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                } catch (_: Exception) {
                }
                onNext()
            }
        } else {
            try {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
            }
            onNext()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("home_setup_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("home_setup_sub"))
        Spacer(Modifier.weight(0.6f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GlassCard(Modifier.fillMaxWidth(), corner = 32.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) { LumeIcon(LIcon.HOME, accent, Modifier.size(30.dp)) }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Lume", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(s.t("home_screen"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
                    }
                    Spacer(Modifier.weight(1f))
                    LumeIcon(LIcon.SHIELD, Color.White.copy(alpha = 0.4f), Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        PillButton(s.t("home_setup_button"), onClick = requestHome)
        Spacer(Modifier.height(10.dp))
        PillButton(s.t("home_setup_later"), primary = false, onClick = onNext)
        Spacer(Modifier.height(14.dp))
        Text(
            s.t("home_setup_note"),
            Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.45f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
    }
}

// ------------------------------------------------------------------ support

@Composable
private fun PulsingBadge(icon: LIcon, colors: List<Color>) {
    val t = rememberInfiniteTransition(label = "badge")
    val pulse by t.animateFloat(
        1f, 1.06f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(92.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center,
        ) { LumeIcon(icon, Color.White, Modifier.size(42.dp)) }
    }
}

@Composable
private fun SupportStep(onNext: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val accent = LocalAccent.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("support_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("support_sub"))
        Spacer(Modifier.weight(0.5f))
        GlassCard(Modifier.fillMaxWidth(), corner = 30.dp) {
            PulsingBadge(LIcon.HEART, listOf(accent, Color(0xFF8B5CF6)))
            Spacer(Modifier.height(14.dp))
            Text(
                "github.com/NexonTechnux/lume-launcher",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.55f),
            )
            Spacer(Modifier.height(16.dp))
            PillButton(s.t("star_button"), onClick = {
                launchIntent(
                    context,
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/NexonTechnux/lume-launcher")),
                )
            })
        }
        Spacer(Modifier.weight(1f))
        PillButton(s.t("continue"), primary = false, onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TelegramStep(onNext: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(18.dp))
        SetupTitle(s.t("telegram_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("telegram_sub"))
        Spacer(Modifier.weight(0.5f))
        GlassCard(Modifier.fillMaxWidth(), corner = 30.dp) {
            PulsingBadge(LIcon.MESSAGE, listOf(Color(0xFF37BBFE), Color(0xFF1C7ED6)))
            Spacer(Modifier.height(14.dp))
            Text(
                "t.me/LumeLauncher",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.55f),
            )
            Spacer(Modifier.height(16.dp))
            PillButton(s.t("join_button"), onClick = {
                launchIntent(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/LumeLauncher")))
            })
        }
        Spacer(Modifier.weight(1f))
        PillButton(s.t("continue"), primary = false, onClick = onNext)
        Spacer(Modifier.height(16.dp))
    }
}

// -------------------------------------------------------------------- ready

@Composable
private fun ReadyStep(onDone: () -> Unit) {
    val s = LocalStrings.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        ConfettiCheck()
        Spacer(Modifier.height(24.dp))
        SetupTitle(s.t("ready_title"))
        Spacer(Modifier.height(8.dp))
        SetupSub(s.t("ready_sub"))
        Spacer(Modifier.weight(1f))
        PillButton(s.t("start_using"), onClick = onDone)
        Spacer(Modifier.height(16.dp))
    }
}

private data class Confetto(val angle: Float, val distance: Float, val color: Color, val size: Float)

private val confetti = listOf(
    Confetto(15f, 0.95f, Color(0xFFFFD36B), 9f),
    Confetto(48f, 0.75f, Color(0xFF7C9BFF), 7f),
    Confetto(82f, 0.9f, Color(0xFFFF7EB6), 8f),
    Confetto(120f, 0.8f, Color(0xFF6FE3C1), 7f),
    Confetto(150f, 0.95f, Color(0xFFFF8A7A), 9f),
    Confetto(185f, 0.7f, Color(0xFFC08BFF), 6f),
    Confetto(215f, 0.88f, Color(0xFFFFD36B), 8f),
    Confetto(250f, 0.78f, Color(0xFF7C9BFF), 7f),
    Confetto(285f, 0.92f, Color(0xFFFF7EB6), 9f),
    Confetto(320f, 0.72f, Color(0xFF6FE3C1), 6f),
    Confetto(350f, 0.85f, Color(0xFFFF8A7A), 8f),
)

@Composable
private fun ConfettiCheck() {
    val accent = LocalAccent.current
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(140)
        go = true
    }
    val p by animateFloatAsState(if (go) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "check")
    Canvas(Modifier.size(190.dp)) {
        val c = center
        val r = this.size.minDimension * 0.28f
        drawCircle(accent.copy(alpha = 0.14f), r * 1.2f, c)
        drawCircle(accent.copy(alpha = 0.10f), r * 1.62f, c)
        val check = Path().apply {
            moveTo(c.x - r * 0.6f, c.y + r * 0.02f)
            lineTo(c.x - r * 0.12f, c.y + r * 0.48f)
            lineTo(c.x + r * 0.66f, c.y - r * 0.46f)
        }
        val pm = PathMeasure()
        pm.setPath(check, false)
        val dst = Path()
        pm.getSegment(0f, pm.length * p.coerceIn(0f, 1f), dst, true)
        drawPath(dst, accent, style = Stroke(width = 5.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))

        if (p > 0.4f) {
            val cp = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
            confetti.forEach { cf ->
                val a = Math.toRadians(cf.angle.toDouble())
                val dist = cf.distance * cp
                val x = c.x + cos(a).toFloat() * dist * this.size.width * 0.5f
                val y = c.y + sin(a).toFloat() * dist * this.size.height * 0.5f
                rotate(cf.angle + cp * 200f, Offset(x, y)) {
                    drawRoundRect(
                        cf.color.copy(alpha = 1f - cp),
                        topLeft = Offset(x - cf.size / 2, y - cf.size / 4),
                        size = Size(cf.size * density, cf.size * 0.5f * density),
                        cornerRadius = CornerRadius(1.5f * density),
                    )
                }
            }
        }
    }
}
