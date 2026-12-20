package app.lume.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A folder on the home screen. [auto] folders follow the installed apps. */
data class FolderSpec(
    val id: String,
    val name: String,
    val apps: List<String>,
    val auto: String = "",
)

data class HomeData(
    val items: List<String>,
    val folders: List<FolderSpec>,
    val needsSave: Boolean,
)

/**
 * The smart home: messaging apps gather in a Messages folder, social apps in
 * Social, and the rest is what the user pinned. Everything is stored as two
 * small JSON strings in the preferences.
 */
object HomeLayout {

    const val LUME_AI = "lumeai"

    private val messagingHints = listOf(
        "whatsapp", "telegram", "signal", "messenger", "discord", "viber", "line",
        "wechat", "kakao", "snapchat", "messages", "sms", ".chat",
    )
    private val socialHints = listOf(
        "instagram", "facebook", "tiktok", "twitter", "x.android", "reddit", "threads",
        "pinterest", "linkedin", "youtube", "tumblr", "mastodon", "bluesky",
    )

    fun classify(packageName: String): String? {
        val p = packageName.lowercase()
        return when {
            messagingHints.any { p.contains(it) } -> "messages"
            socialHints.any { p.contains(it) } -> "social"
            else -> null
        }
    }

    fun folderName(folder: FolderSpec, strings: Strings): String = when (folder.auto) {
        "messages" -> strings.t("folder_messages")
        "social" -> strings.t("folder_social")
        else -> folder.name
    }

    fun resolve(context: Context, apps: List<InstalledApp>, foldersJson: String, itemsJson: String): HomeData {
        val installed = apps.map { it.packageName }.toSet()
        val folders = parseFolders(foldersJson).toMutableList()

        // Auto folders always follow what is installed.
        for (auto in listOf("messages", "social")) {
            val members = apps.filter { classify(it.packageName) == auto }.map { it.packageName }
            val index = folders.indexOfFirst { it.auto == auto }
            when {
                index >= 0 -> folders[index] = folders[index].copy(
                    // Classified apps plus anything the user dropped in.
                    apps = (members + folders[index].apps).distinct().filter { it in installed }
                )
                members.isNotEmpty() -> folders.add(FolderSpec("auto-$auto", "", members, auto))
            }
        }
        folders.replaceAll { f ->
            if (f.auto.isEmpty()) f.copy(apps = f.apps.filter { it in installed }) else f
        }

        var items: List<String> = parseItems(itemsJson)
        var needsSave = false
        if (items.isEmpty()) {
            items = defaultItems(context, apps, folders)
            needsSave = true
        }
        val pruned = items.filter { entry ->
            when {
                entry == LUME_AI -> true
                entry.startsWith("folder:") ->
                    folders.any { it.id == entry.removePrefix("folder:") && it.apps.isNotEmpty() }
                entry.startsWith("app:") -> entry.removePrefix("app:") in installed
                else -> false
            }
        }
        if (pruned != items) {
            items = pruned
            needsSave = true
        }
        if (items.isEmpty()) {
            items = defaultItems(context, apps, folders)
            needsSave = true
        }
        return HomeData(items, folders, needsSave)
    }

    private fun defaultItems(context: Context, apps: List<InstalledApp>, folders: List<FolderSpec>): List<String> {
        val out = mutableListOf<String>()
        folders.firstOrNull { it.auto == "messages" && it.apps.isNotEmpty() }?.let { out += "folder:${it.id}" }
        folders.firstOrNull { it.auto == "social" && it.apps.isNotEmpty() }?.let { out += "folder:${it.id}" }
        out += LUME_AI
        listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        ).forEach { intent ->
            val pkg = resolvePackage(context, intent) ?: return@forEach
            if (apps.any { it.packageName == pkg } && out.none { it == "app:$pkg" }) out += "app:$pkg"
        }
        return out
    }

    fun resolvePackage(context: Context, intent: Intent): String? = try {
        context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
    } catch (_: Exception) {
        null
    }

    // ---------------------------------------------------------- persistence

    fun parseFolders(json: String): MutableList<FolderSpec> {
        val out = mutableListOf<FolderSpec>()
        if (json.isBlank()) return out
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val apps = mutableListOf<String>()
                val appsArr = o.optJSONArray("apps") ?: JSONArray()
                for (j in 0 until appsArr.length()) apps += appsArr.getString(j)
                out += FolderSpec(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    apps = apps,
                    auto = o.optString("auto"),
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun encodeFolders(folders: List<FolderSpec>): String {
        val arr = JSONArray()
        folders.forEach { f ->
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("auto", f.auto)
                    .put("apps", JSONArray(f.apps))
            )
        }
        return arr.toString()
    }

    fun parseItems(json: String): MutableList<String> {
        val out = mutableListOf<String>()
        if (json.isBlank()) return out
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) out += arr.getString(i)
        } catch (_: Exception) {
        }
        return out
    }

    fun encodeItems(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    /** A stable id for a new user folder. */
    fun newFolderId(): String = "u-" + UUID.randomUUID().toString().take(8)
}
