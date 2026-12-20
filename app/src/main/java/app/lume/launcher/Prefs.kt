package app.lume.launcher

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Everything the prototype remembers between launches. */
data class Prefs(
    val language: String = "en",
    val wallpaper: Int = 0,
    val accent: Int = 0,
    val dark: Boolean = true,
    val setupDone: Boolean = false,
    val grid: Int = 0,
    val labels: Boolean = true,
    val dock: Boolean = true,
    val swipeUp: Boolean = true,
    val doubleTap: Boolean = false,
    val glass: Float = 0.7f,
)

class PrefsStore(context: Context) {

    private val app = context.applicationContext
    private val sp = app.getSharedPreferences("lume", Context.MODE_PRIVATE)

    var value by mutableStateOf(load())
        private set

    private fun load(): Prefs {
        val systemLang = Locale.getDefault().language
        val supported = I18n.languages.any { it.code == systemLang }
        val night = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return Prefs(
            language = sp.getString("language", null) ?: if (supported) systemLang else "en",
            wallpaper = sp.getInt("wallpaper", 0),
            accent = sp.getInt("accent", 0),
            dark = sp.getBoolean("dark", night),
            setupDone = sp.getBoolean("setupDone", false),
            grid = sp.getInt("grid", 0),
            labels = sp.getBoolean("labels", true),
            dock = sp.getBoolean("dock", true),
            swipeUp = sp.getBoolean("swipeUp", true),
            doubleTap = sp.getBoolean("doubleTap", false),
            glass = sp.getFloat("glass", 0.7f),
        )
    }

    fun update(block: (Prefs) -> Prefs) {
        val next = block(value)
        if (next == value) return
        value = next
        sp.edit()
            .putString("language", next.language)
            .putInt("wallpaper", next.wallpaper)
            .putInt("accent", next.accent)
            .putBoolean("dark", next.dark)
            .putBoolean("setupDone", next.setupDone)
            .putInt("grid", next.grid)
            .putBoolean("labels", next.labels)
            .putBoolean("dock", next.dock)
            .putBoolean("swipeUp", next.swipeUp)
            .putBoolean("doubleTap", next.doubleTap)
            .putFloat("glass", next.glass)
            .apply()
    }

    fun set(block: (Prefs) -> Prefs) = update(block)
}
