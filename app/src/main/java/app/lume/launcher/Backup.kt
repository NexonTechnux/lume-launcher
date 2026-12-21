package app.lume.launcher

import android.content.Context
import android.net.Uri
import org.json.JSONObject

/**
 * Backups are `.lume` files: a small JSON document with a magic header, so only
 * Lume recognises (and restores) them. API keys are never written to a backup.
 */
object LumeBackup {

    private const val MAGIC = "LUME-BACKUP-1"

    fun export(context: Context, prefs: Prefs, uri: Uri): Boolean = try {
        val json = JSONObject()
            .put("magic", MAGIC)
            .put("app", BuildConfig.VERSION_NAME)
            .put("language", prefs.language)
            .put("wallpaper", prefs.wallpaper)
            .put("accent", prefs.accent)
            .put("dark", prefs.dark)
            .put("setupDone", prefs.setupDone)
            .put("grid", prefs.grid)
            .put("labels", prefs.labels)
            .put("dock", prefs.dock)
            .put("swipeUp", prefs.swipeUp)
            .put("doubleTap", prefs.doubleTap)
            .put("glass", prefs.glass.toDouble())
            .put("smartWallpaper", prefs.smartWallpaper)
            .put("themeStyle", prefs.themeStyle)
            .put("searchEngine", prefs.searchEngine)
            .put("aiProvider", prefs.aiProvider)
            .put("aiModel", prefs.aiModel)
            .put("homeItems", prefs.homeItems)
            .put("folders", prefs.folders)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toString().toByteArray(Charsets.UTF_8))
        }
        true
    } catch (_: Exception) {
        false
    }

    fun import(context: Context, uri: Uri): Prefs? {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return null
            val json = JSONObject(text)
            if (json.optString("magic") != MAGIC) return null
            val language = json.optString("language", "en")
                .takeIf { code -> I18n.languages.any { it.code == code } } ?: "en"
            Prefs(
                language = language,
                wallpaper = json.optInt("wallpaper", 0).coerceIn(0, wallpapers.lastIndex),
                accent = json.optInt("accent", 0).coerceIn(0, accents.lastIndex),
                dark = json.optBoolean("dark", true),
                setupDone = json.optBoolean("setupDone", true),
                grid = json.optInt("grid", 0).coerceIn(0, 2),
                labels = json.optBoolean("labels", true),
                dock = json.optBoolean("dock", true),
                swipeUp = json.optBoolean("swipeUp", true),
                doubleTap = json.optBoolean("doubleTap", false),
                glass = json.optDouble("glass", 0.7).toFloat().coerceIn(0f, 1f),
                smartWallpaper = json.optBoolean("smartWallpaper", false),
                themeStyle = json.optInt("themeStyle", 0).coerceIn(0, 1),
                searchEngine = json.optInt("searchEngine", 0).coerceIn(0, searchEngines.lastIndex),
                aiProvider = json.optString("aiProvider", ""),
                aiKeys = "{}",
                aiModel = json.optString("aiModel", ""),
                homeItems = json.optString("homeItems", ""),
                folders = json.optString("folders", ""),
                lastVersion = BuildConfig.VERSION_NAME,
            )
        } catch (_: Exception) {
            null
        }
    }
}
