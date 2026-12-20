package app.lume.launcher

import android.app.Activity
import android.content.Intent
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {

    private lateinit var store: PrefsStore
    private var homeRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = PrefsStore(this)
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
                                onOpenDemo = { app, rect -> opened = OpenTarget.Demo(app, rect) },
                                onOpenQuick = { q, rect -> opened = OpenTarget.Quick(q, rect) },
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
                                onOpenDemo = { app, rect ->
                                    drawer = false
                                    opened = OpenTarget.Demo(app, rect)
                                },
                                onOpenInstalled = { app -> launch(context, app.intent) },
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeRequests++
    }
}
