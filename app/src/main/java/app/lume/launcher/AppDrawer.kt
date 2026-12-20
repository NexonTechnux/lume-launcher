package app.lume.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun AppDrawer(
    visible: Boolean,
    prefs: Prefs,
    onClose: () -> Unit,
    onOpenApp: (InstalledApp) -> Unit,
) {
    val motion = rememberMotionScale()
    BackHandler(enabled = visible) { onClose() }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(scaled(220, motion))) +
            slideInVertically(tween(scaled(400, motion), easing = FastOutSlowInEasing)) { it / 3 },
        exit = fadeOut(tween(scaled(160, motion))) +
            slideOutVertically(tween(scaled(300, motion), easing = FastOutLinearInEasing)) { it / 3 },
    ) {
        DrawerContent(prefs, onClose, onOpenApp)
    }
}

@Composable
private fun DrawerContent(
    prefs: Prefs,
    onClose: () -> Unit,
    onOpenApp: (InstalledApp) -> Unit,
) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    val apps = AppRepository.apps
    var query by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current

    Box(Modifier.fillMaxSize()) {
        Wallpaper(LocalWallpaper.current, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)))

        var drag by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragEnd = { if (drag > 70f) onClose(); drag = 0f },
                        ) { _, amount -> drag += amount }
                    }
            ) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f))
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.t("all_apps"),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        apps.size.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .pressable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) { LumeIcon(LIcon.CLOSE, Color.White.copy(alpha = 0.8f), Modifier.size(16.dp)) }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LumeIcon(LIcon.SEARCH, Color.White.copy(alpha = 0.6f), Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(s.t("search_apps"), color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        LumeIcon(
                            LIcon.CLOSE,
                            Color.White.copy(alpha = 0.6f),
                            Modifier.size(16.dp).pressable {
                                query = ""
                                keyboard?.hide()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            val filtered = apps.filter { it.label.contains(query, ignoreCase = true) }
            if (filtered.isEmpty()) {
                Spacer(Modifier.height(40.dp))
                Text(
                    if (apps.isEmpty()) "…" else LocalStrings.current.t("no_apps"),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (prefs.grid == 0) 4 else 5),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.key }) { app ->
                    DrawerAppCell(app, filtered.indexOf(app), onOpenApp)
                }
            }
        }
    }
}

@Composable
private fun DrawerAppCell(app: InstalledApp, index: Int, onOpen: (InstalledApp) -> Unit) {
    val motion = rememberMotionScale()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 22L * motion).toLong())
        shown = true
    }
    val p by animateFloatAsState(
        if (shown) 1f else 0f,
        tween(durationMillis = scaled(380, motion)),
        label = "drawerCell",
    )
    Column(
        Modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 18f
                val sc = 0.92f + 0.08f * p
                scaleX = sc
                scaleY = sc
            }
            .gesturePressable(onTap = { onOpen(app) }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RealAppIcon(app, 54.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
