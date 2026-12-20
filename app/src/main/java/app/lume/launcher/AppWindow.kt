package app.lume.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Something opening from an icon: a demo app or a dock shortcut. */
sealed interface OpenTarget {
    val bounds: Rect
    data class Demo(val app: DemoApp, override val bounds: Rect) : OpenTarget
    data class Quick(val app: QuickApp, override val bounds: Rect) : OpenTarget
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * The open/close animation: the window grows out of the icon's exact bounds,
 * corners rounding away, and shrinks back into it on close. Duration follows
 * the phone's animation scale.
 */
@Composable
fun AppWindowHost(
    target: OpenTarget?,
    prefs: Prefs,
    store: PrefsStore,
    onReplaySetup: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (target == null) return
    val root = LocalWallSize.current
    val motion = rememberMotionScale()
    val progress = remember(target) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember(target) { mutableStateOf(false) }

    LaunchedEffect(target) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(scaled(380, motion), easing = CubicBezierEasing(0.18f, 0f, 0f, 1f)))
    }

    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                progress.animateTo(0f, tween(scaled(280, motion), easing = CubicBezierEasing(0.3f, 0f, 0.85f, 0.55f)))
                onDismiss()
            }
        }
    }
    BackHandler(enabled = true) { close() }

    val p = progress.value
    val rw = root.width.toFloat().coerceAtLeast(1f)
    val rh = root.height.toFloat().coerceAtLeast(1f)
    val b = target.bounds
    val density = LocalDensity.current

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.32f * p)))
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = lerp(b.width / rw, 1f, p)
                    scaleY = lerp(b.height / rh, 1f, p)
                    translationX = lerp(b.center.x - rw / 2f, 0f, p)
                    translationY = lerp(b.center.y - rh / 2f, 0f, p)
                    shape = RoundedCornerShape((26f * (1f - p)).dp)
                    clip = true
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f) }
            ) {
                when (target) {
                    is OpenTarget.Demo -> DemoAppWindow(target.app, prefs, store, close, onReplaySetup)
                    is OpenTarget.Quick -> QuickWindow(target.app, close)
                }
            }
        }
    }
}

@Composable
private fun DemoAppWindow(
    app: DemoApp,
    prefs: Prefs,
    store: PrefsStore,
    onClose: () -> Unit,
    onReplaySetup: () -> Unit,
) {
    when (app.kind) {
        DemoKind.SETTINGS -> SettingsApp(prefs, store, onClose, onReplaySetup)
        DemoKind.WALLPAPERS, DemoKind.PHOTOS -> GalleryWindow(app, prefs, store, onClose)
        DemoKind.CLOCK -> AppChrome(LocalStrings.current.t("clock"), onClose) { ClockApp() }
        DemoKind.GENERIC -> AppChrome(LocalStrings.current.t(app.labelKey), onClose) { GenericAppPreview(app) }
    }
}

@Composable
private fun GalleryWindow(app: DemoApp, prefs: Prefs, store: PrefsStore, onClose: () -> Unit) {
    val s = LocalStrings.current
    val title = s.t(if (app.kind == DemoKind.PHOTOS) "photos" else "wallpapers")
    AppChrome(title, onClose) {
        WallpaperGallery(prefs, store, contentPadding = PaddingValues(20.dp))
    }
}

@Composable
private fun QuickWindow(app: QuickApp, onClose: () -> Unit) {
    val s = LocalStrings.current
    AppChrome(s.t(app.labelKey), onClose) {
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(70.dp))
            QuickIcon(app, 92.dp)
            Spacer(Modifier.height(18.dp))
            Text(s.t(app.labelKey), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text(s.t("coming_soon_body"), fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

/** Wallpaper, a readable scrim, and a glass back button with a title. */
@Composable
fun AppChrome(
    title: String,
    onClose: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Wallpaper(LocalWallpaper.current, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.30f), Color.Black.copy(alpha = 0.55f))
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .pressable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { LumeIcon(LIcon.CHEVRON_LEFT, Color.White, Modifier.size(20.dp)) }
                Spacer(Modifier.width(14.dp))
                Text(
                    title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}
