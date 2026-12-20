package app.lume.launcher

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {

    private lateinit var store: PrefsStore
    private var homeRequests by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            AppRepository.refresh(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = PrefsStore(this)
        AppRepository.ensure(this)
        UpdateCenter.checkInBackground(this)
        setContent {
            val prefs = store.value
            LumeTheme(prefs) {
                var rootSize by remember { mutableStateOf(IntSize.Zero) }
                var inSetup by remember { mutableStateOf(!prefs.setupDone) }
                var drawer by remember { mutableStateOf(false) }
                var opened by remember { mutableStateOf<OpenTarget?>(null) }
                val context = LocalContext.current

                // Pressing Home always lands on the home screen, even from a window.
                LaunchedEffect(homeRequests) {
                    if (homeRequests > 0) {
                        opened = null
                        drawer = false
                    }
                }

                val view = LocalView.current
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    val lightIcons = !inSetup && opened == null && !drawer &&
                        wallpapers[prefs.wallpaper.coerceIn(0, wallpapers.lastIndex)].light
                    controller.isAppearanceLightStatusBars = lightIcons
                    controller.isAppearanceLightNavigationBars = lightIcons
                    // The starting window already wears the wallpaper's own
                    // colors, so coming back from an app never flashes the
                    // system background first.
                    syncWindowBackground(wallpapers[prefs.wallpaper.coerceIn(0, wallpapers.lastIndex)])
                }

                CompositionLocalProvider(LocalWallSize provides rootSize) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .onSizeChanged { rootSize = it }
                    ) {
                        if (inSetup) {
                            SetupFlow(prefs, store) { inSetup = false }
                        } else {
                            HomeScreen(
                                prefs = prefs,
                                drawerOpen = drawer,
                                onOpenApp = { app -> launchIntent(context, app.launchIntent()) },
                                onOpenScreen = { screen, rect -> opened = OpenTarget(screen, rect) },
                                onOpenDrawer = { drawer = true },
                                onLock = {
                                    val service = LockService.instance
                                    if (service != null) {
                                        service.lockScreen()
                                    } else {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                        } catch (_: Exception) {
                                        }
                                    }
                                },
                            )
                            AppDrawer(
                                visible = drawer,
                                prefs = prefs,
                                onClose = { drawer = false },
                                onOpenApp = { app -> launchIntent(context, app.launchIntent()) },
                            )
                            AppWindowHost(
                                target = opened,
                                prefs = prefs,
                                store = store,
                                onReplaySetup = { inSetup = true },
                                onDismiss = { opened = null },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Fresh app list without dropping what is already on screen.
        AppRepository.ensure(this)
    }

    override fun onStart() {
        super.onStart()
        try {
            registerReceiver(
                packageReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addDataScheme("package")
                },
            )
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeRequests++
    }

    private var windowBackground: Pair<Int, Int>? = null

    /** Keeps the pre-draw window in the wallpaper's colors. */
    private fun syncWindowBackground(spec: WallpaperSpec) {
        val colors = spec.colors[0].toArgb() to spec.colors[1].toArgb()
        if (windowBackground == colors) return
        windowBackground = colors
        window.setBackgroundDrawable(
            android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(colors.first, colors.second),
            )
        )
    }
}
