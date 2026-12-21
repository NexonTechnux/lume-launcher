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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private lateinit var store: PrefsStore
    private var homeRequests by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            AppIconCache.invalidate()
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
            var hourNow by remember { mutableStateOf(java.time.LocalTime.now().hour) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(30_000)
                    hourNow = java.time.LocalTime.now().hour
                }
            }
            val effectiveWall = remember(prefs.smartWallpaper, hourNow, prefs.wallpaper) {
                if (prefs.smartWallpaper) smartWallpaperIndex(hourNow) else prefs.wallpaper
            }
            LumeTheme(prefs, wallpaperIndex = effectiveWall) {
                var rootSize by remember { mutableStateOf(IntSize.Zero) }
                var inSetup by remember { mutableStateOf(!prefs.setupDone) }
                var whatsNew by remember { mutableStateOf(false) }
                var drawer by remember { mutableStateOf(false) }
                var opened by remember { mutableStateOf<OpenTarget?>(null) }
                val context = LocalContext.current
                val apps = AppRepository.apps
                val widgetHost = remember { android.appwidget.AppWidgetHost(context, 1024) }
                androidx.compose.runtime.DisposableEffect(widgetHost) {
                    widgetHost.startListening()
                    onDispose { widgetHost.stopListening() }
                }
                // Weather for the chosen place (or the phone's position).
                LaunchedEffect(prefs.lat, prefs.lon, prefs.city) {
                    if (!prefs.lat.isNaN() && !prefs.lon.isNaN()) {
                        WeatherRepository.refresh(context, prefs.lat, prefs.lon, prefs.city)
                    }
                }

                // First launch after an update: tell what changed.
                LaunchedEffect(Unit) {
                    if (prefs.setupDone) {
                        val seen = prefs.lastVersion
                        val current = BuildConfig.VERSION_NAME
                        when {
                            seen.isEmpty() -> if (UpdateCenter.isNewer(current, "1.0.0")) whatsNew = true
                                else store.set { it.copy(lastVersion = current) }
                            UpdateCenter.isNewer(current, seen) -> whatsNew = true
                        }
                    }
                }

                // The phone's wallpaper follows the launcher's (debounced while swiping).
                var lastWall by remember { mutableStateOf(prefs.wallpaper) }
                LaunchedEffect(prefs.wallpaper) {
                    if (prefs.wallpaper != lastWall) {
                        delay(700)
                        lastWall = prefs.wallpaper
                        setSystemWallpaper(context, wallpapers[prefs.wallpaper.coerceIn(0, wallpapers.lastIndex)])
                    }
                }

                // Warm every icon once, so grids are never full of holes.
                LaunchedEffect(apps) {
                    if (apps.isNotEmpty()) {
                        withContext(Dispatchers.IO) { AppIconCache.preload(context, apps) }
                    }
                }

                // Pressing Home always lands on the home screen, even from a window.
                LaunchedEffect(homeRequests) {
                    if (homeRequests > 0) {
                        opened = null
                        drawer = false
                        whatsNew = false
                    }
                }

                val view = LocalView.current
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    val lightIcons = !inSetup && opened == null && !drawer &&
                        wallpapers[effectiveWall.coerceIn(0, wallpapers.lastIndex)].light
                    controller.isAppearanceLightStatusBars = lightIcons
                    controller.isAppearanceLightNavigationBars = lightIcons
                    // The starting window already wears the wallpaper's own
                    // colors, so coming back from an app never flashes the
                    // system background first.
                    syncWindowBackground(wallpapers[effectiveWall.coerceIn(0, wallpapers.lastIndex)])
                }

                fun openScreen(screen: LumeScreen, rect: Rect) {
                    opened = OpenTarget(screen, rect)
                }

                CompositionLocalProvider(LocalWallSize provides rootSize) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .onSizeChanged { rootSize = it }
                    ) {
                        if (inSetup) {
                            SetupFlow(prefs, store) {
                                inSetup = false
                                store.set { it.copy(lastVersion = BuildConfig.VERSION_NAME) }
                            }
                        } else if (whatsNew) {
                            WhatsNewScreen(store) { whatsNew = false }
                        } else {
                            HomeScreen(
                                prefs = prefs,
                                store = store,
                                widgetHost = widgetHost,
                                drawerOpen = drawer,
                                onOpenApp = { app -> launchIntent(context, app.launchIntent()) },
                                onOpenScreen = { screen, rect -> openScreen(screen, rect) },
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
                                onOpenLumeAi = {
                                    drawer = false
                                    val w = rootSize.width.toFloat().coerceAtLeast(1f)
                                    val h = rootSize.height.toFloat().coerceAtLeast(1f)
                                    openScreen(
                                        LumeScreen.LUME_AI,
                                        Rect(Offset(w / 2f - 60f, h - 200f), Size(120f, 120f)),
                                    )
                                },
                            )
                            AppWindowHost(
                                target = opened,
                                prefs = prefs,
                                store = store,
                                widgetHost = widgetHost,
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
