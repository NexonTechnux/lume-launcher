package app.lume.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.withContext

/** A launchable app on the phone. */
data class InstalledApp(
    val label: String,
    val packageName: String,
    val activityName: String,
) {
    val key: String get() = "$packageName/$activityName"

    fun launchIntent(): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(packageName, activityName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/**
 * Keeps the app list in memory, so returning from an app paints the launcher
 * instantly instead of waiting for a fresh PackageManager scan.
 */
object AppRepository {

    var apps by mutableStateOf<List<InstalledApp>>(emptyList())
        private set

    private var loadedOnce = false
    private var loading = false
    private val main = Handler(Looper.getMainLooper())

    fun ensure(context: Context) = load(context, force = false)
    fun refresh(context: Context) = load(context, force = true)

    private fun load(context: Context, force: Boolean) {
        if (loading) return
        if (!force && loadedOnce) return
        loading = true
        val appContext = context.applicationContext
        Thread {
            val list = query(appContext)
            main.post {
                if (list != apps) apps = list
                loadedOnce = true
                loading = false
            }
        }.start()
    }

    private fun query(context: Context): List<InstalledApp> = try {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale.getDefault())
        pm.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map {
                InstalledApp(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName,
                    activityName = it.activityInfo.name,
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareBy(collator) { it.label })
            .toList()
    } catch (_: Exception) {
        emptyList()
    }
}

/** Icons: memory first, then a small disk cache, so nothing blinks empty. */
object AppIconCache {

    private const val PX = 192
    private val memory = LruCache<String, ImageBitmap>(240)

    private fun key(app: InstalledApp) = app.key.replace('/', '_')

    fun invalidate() {
        memory.evictAll()
    }

    fun cached(context: Context, app: InstalledApp): ImageBitmap? {
        val key = key(app)
        memory.get(key)?.let { return it }
        val file = java.io.File(context.cacheDir, "icons/$key.png")
        if (!file.isFile) return null
        return try {
            android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                ?.asImageBitmap()
                ?.also { memory.put(key, it) }
        } catch (_: Exception) {
            null
        }
    }

    fun load(context: Context, app: InstalledApp): ImageBitmap? {
        cached(context, app)?.let { return it }
        val bitmap = try {
            val drawable = context.packageManager.getActivityIcon(
                ComponentName(app.packageName, app.activityName)
            )
            drawable.toImageBitmap(PX)
        } catch (_: Exception) {
            null
        } ?: return null
        memory.put(key(app), bitmap)
        try {
            val dir = java.io.File(context.cacheDir, "icons").apply { mkdirs() }
            java.io.FileOutputStream(java.io.File(dir, key(app) + ".png")).use { out ->
                bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
        }
        return bitmap
    }

    /** Warms the whole list, so pages are full the moment they appear. */
    fun preload(context: Context, apps: List<InstalledApp>) {
        apps.forEach { load(context, it) }
    }
}

internal fun Drawable.toImageBitmap(size: Int): ImageBitmap? = try {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    setBounds(0, 0, size, size)
    draw(canvas)
    bmp.asImageBitmap()
} catch (_: Exception) {
    null
}

@Composable
fun rememberAppIcon(app: InstalledApp): ImageBitmap? {
    val context = LocalContext.current
    var icon by remember(app) { mutableStateOf(AppIconCache.cached(context, app)) }
    LaunchedEffect(app) {
        if (icon == null) {
            icon = withContext(kotlinx.coroutines.Dispatchers.IO) { AppIconCache.load(context, app) }
        }
    }
    return icon
}

@Composable
fun RealAppIcon(app: InstalledApp, size: Dp, modifier: Modifier = Modifier) {
    val icon = rememberAppIcon(app)
    val shape = RoundedCornerShape(size * 0.26f)
    if (icon != null) {
        Image(
            icon,
            contentDescription = app.label,
            modifier = modifier.size(size).clip(shape),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(
            modifier.size(size).clip(shape).background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(app.label.take(1).uppercase(), fontSize = (size.value * 0.4f).sp, color = Color.White)
        }
    }
}

// ------------------------------------------------------------------------ dock

data class DockEntry(val label: String, val icon: ImageBitmap?, val intent: Intent)

/** Phone, messages, browser, camera - whatever the phone actually has. */
@Composable
fun rememberDockApps(): List<DockEntry> {
    val context = LocalContext.current
    return remember(context) {
        val pm = context.packageManager
        listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        ).mapNotNull { intent ->
            val resolved = try {
                pm.resolveActivity(intent, 0)
            } catch (_: Exception) {
                null
            } ?: return@mapNotNull null
            DockEntry(
                label = resolved.loadLabel(pm).toString(),
                icon = resolved.loadIcon(pm).toImageBitmap(144),
                intent = intent,
            )
        }
    }
}

// -------------------------------------------------------------- context menu

fun appInfoIntent(app: InstalledApp): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))

fun uninstallIntent(app: InstalledApp): Intent =
    Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))

/** Starts an intent and swallows the case where nothing can handle it. */
fun launchIntent(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

/**
 * A glass sheet for a long-pressed app. It stays composed while it animates
 * out, so the menu never blinks away.
 */
@Composable
fun AppMenuHost(app: InstalledApp?, onDismiss: () -> Unit) {
    var held by remember { mutableStateOf<InstalledApp?>(null) }
    LaunchedEffect(app) { if (app != null) held = app }
    AnimatedVisibility(
        visible = app != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(320)) { it / 3 } + scaleIn(tween(320), initialScale = 0.92f),
        exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it / 4 } + scaleOut(tween(220), targetScale = 0.94f),
    ) {
        held?.let { AppMenuCard(it, onDismiss) }
    }
}

@Composable
private fun AppMenuCard(app: InstalledApp, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val dark = LocalDark.current
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .fillMaxWidth()
        ) {
            GlassCard(Modifier.fillMaxWidth(), corner = 32.dp, contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RealAppIcon(app, 54.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = fg(dark), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, fontSize = 11.5.sp, color = muted(dark), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(14.dp))
                MenuAction(LIcon.INFO, s.t("app_info")) {
                    onDismiss()
                    try {
                        context.startActivity(appInfoIntent(app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                    }
                }
                MenuAction(LIcon.CLOSE, s.t("uninstall")) {
                    onDismiss()
                    try {
                        context.startActivity(uninstallIntent(app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuAction(icon: LIcon, label: String, onClick: () -> Unit) {
    val dark = LocalDark.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pressable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumeIcon(icon, muted(dark), Modifier.size(19.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 15.sp, color = fg(dark))
    }
}
