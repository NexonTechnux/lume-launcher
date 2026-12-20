package app.lume.launcher

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri

data class SearchEngine(val name: String, val id: String)

val searchEngines = listOf(
    SearchEngine("Google", "google"),
    SearchEngine("DuckDuckGo", "duckduckgo"),
    SearchEngine("Bing", "bing"),
    SearchEngine("Brave", "brave"),
    SearchEngine("Ecosia", "ecosia"),
    SearchEngine("Startpage", "startpage"),
    SearchEngine("Firefox", "firefox"),
)

fun engineName(index: Int): String = searchEngines.getOrElse(index) { searchEngines[0] }.name

/**
 * Google is "optimized": when the Google app is installed the query goes
 * straight to it, otherwise to the web. Firefox is used when present.
 */
fun webSearchIntent(context: Context, engineIndex: Int, query: String): Intent {
    val q = Uri.encode(query)
    val engine = searchEngines.getOrElse(engineIndex) { searchEngines[0] }
    val pm = context.packageManager
    fun has(intent: Intent) = try {
        pm.resolveActivity(intent, 0) != null
    } catch (_: Exception) {
        false
    }

    if (engine.id == "google") {
        val app = Intent(Intent.ACTION_WEB_SEARCH)
            .setPackage("com.google.android.googlequicksearchbox")
            .putExtra(SearchManager.QUERY, query)
        if (has(app)) return app
    }
    if (engine.id == "firefox") {
        val firefox = Intent(Intent.ACTION_WEB_SEARCH)
            .setPackage("org.mozilla.firefox")
            .putExtra(SearchManager.QUERY, query)
        if (has(firefox)) return firefox
    }
    val url = when (engine.id) {
        "duckduckgo" -> "https://duckduckgo.com/?q=$q"
        "bing" -> "https://www.bing.com/search?q=$q"
        "brave" -> "https://search.brave.com/search?q=$q"
        "ecosia" -> "https://www.ecosia.org/search?q=$q"
        "startpage" -> "https://www.startpage.com/sp/search?query=$q"
        else -> "https://www.google.com/search?q=$q"
    }
    return Intent(Intent.ACTION_VIEW, Uri.parse(url))
}
