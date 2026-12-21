package app.lume.launcher

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Everything the launcher remembers between launches. */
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
    val smartWallpaper: Boolean = false,
    val amoled: Boolean = false,
    val timezone: String = "",
    val city: String = "",
    val lat: Float = Float.NaN,
    val lon: Float = Float.NaN,
    val useLocation: Boolean = false,
    val widgets: String = "",
    val themeStyle: Int = 0,
    val searchEngine: Int = 0,
    val aiProvider: String = "",
    val aiKeys: String = "{}",
    val aiModel: String = "",
    val homeItems: String = "",
    val folders: String = "",
    val lastVersion: String = "",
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
            smartWallpaper = sp.getBoolean("smartWallpaper", false),
            amoled = sp.getBoolean("amoled", false),
            timezone = sp.getString("timezone", "") ?: "",
            city = sp.getString("city", "") ?: "",
            lat = sp.getFloat("lat", Float.NaN),
            lon = sp.getFloat("lon", Float.NaN),
            useLocation = sp.getBoolean("useLocation", false),
            widgets = sp.getString("widgets", "") ?: "",
            themeStyle = sp.getInt("themeStyle", 0),
            searchEngine = sp.getInt("searchEngine", 0),
            aiProvider = sp.getString("aiProvider", "") ?: "",
            aiKeys = sp.getString("aiKeys", "{}") ?: "{}",
            aiModel = sp.getString("aiModel", "") ?: "",
            homeItems = sp.getString("homeItems", "") ?: "",
            folders = sp.getString("folders", "") ?: "",
            lastVersion = sp.getString("lastVersion", "") ?: "",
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
            .putBoolean("smartWallpaper", next.smartWallpaper)
            .putBoolean("amoled", next.amoled)
            .putString("timezone", next.timezone)
            .putString("city", next.city)
            .putFloat("lat", next.lat)
            .putFloat("lon", next.lon)
            .putBoolean("useLocation", next.useLocation)
            .putString("widgets", next.widgets)
            .putInt("themeStyle", next.themeStyle)
            .putInt("searchEngine", next.searchEngine)
            .putString("aiProvider", next.aiProvider)
            .putString("aiKeys", next.aiKeys)
            .putString("aiModel", next.aiModel)
            .putString("homeItems", next.homeItems)
            .putString("folders", next.folders)
            .putString("lastVersion", next.lastVersion)
            .apply()
    }

    fun set(block: (Prefs) -> Prefs) = update(block)
}
