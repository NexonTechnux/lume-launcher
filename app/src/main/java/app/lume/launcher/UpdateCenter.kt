package app.lume.launcher

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks the project's GitHub releases on every start, downloads a newer APK
 * in the background through the system DownloadManager, and lets the user
 * install it when it is ready.
 */
object UpdateCenter {

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data object UpToDate : State
        data class Downloading(val version: String) : State
        data class Ready(val version: String, val file: File) : State
        data class Failed(val reason: String) : State
    }

    var state by mutableStateOf<State>(State.Idle)
        private set

    private const val REPO = "NexonTechnux/lume-launcher"
    private val main = Handler(Looper.getMainLooper())
    private var started = false

    /** Called once per process, on start. */
    fun checkInBackground(context: Context) {
        if (started) return
        started = true
        check(context)
    }

    /** Called by the user from Settings. */
    fun checkNow(context: Context) = check(context)

    private fun check(context: Context) {
        val appContext = context.applicationContext
        main.post {
            if (state !is State.Ready && state !is State.Downloading) state = State.Checking
        }
        Thread {
            try {
                val conn = URL("https://api.github.com/repos/$REPO/releases").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "Lume-Launcher")
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val releases = JSONArray(body)
                var newest: Pair<String, String>? = null
                for (i in 0 until releases.length()) {
                    val rel = releases.getJSONObject(i)
                    if (rel.optBoolean("draft") || rel.optBoolean("prerelease")) continue
                    val tag = rel.optString("tag_name").removePrefix("v").removePrefix("V")
                    if (tag.isEmpty()) continue
                    val assets = rel.optJSONArray("assets")
                    var apkUrl: String? = null
                    if (assets != null) {
                        for (j in 0 until assets.length()) {
                            val asset = assets.getJSONObject(j)
                            if (asset.optString("name").endsWith(".apk")) {
                                apkUrl = asset.optString("browser_download_url")
                                break
                            }
                        }
                    }
                    if (apkUrl == null) continue
                    // Newest first: the first stable release decides.
                    if (isNewer(tag, BuildConfig.VERSION_NAME)) newest = tag to apkUrl
                    break
                }
                if (newest == null) {
                    main.post { state = State.UpToDate }
                } else {
                    download(appContext, newest.first, newest.second)
                }
            } catch (e: Exception) {
                main.post { state = State.Failed(e.message ?: "network error") }
            }
        }.start()
    }

    private fun download(context: Context, version: String, url: String) {
        main.post { state = State.Downloading(version) }
        val fileName = "Lume-$version.apk"
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "updates").apply { mkdirs() }
        val file = File(dir, fileName)
        if (file.exists() && file.length() > 1024) {
            main.post { state = State.Ready(version, file) }
            return
        }
        val dm = context.getSystemService(DownloadManager::class.java)
        if (dm == null) {
            main.post { state = State.Failed("no download manager") }
            return
        }
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Lume $version")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        val id = try {
            dm.enqueue(request)
        } catch (e: Exception) {
            main.post { state = State.Failed(e.message ?: "download failed") }
            return
        }
        Thread {
            while (true) {
                var status = -1
                try {
                    val cursor = dm.query(DownloadManager.Query().setFilterById(id))
                    if (cursor.moveToFirst()) {
                        status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    }
                    cursor.close()
                } catch (_: Exception) {
                }
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        main.post { state = State.Ready(version, file) }
                        return@Thread
                    }
                    DownloadManager.STATUS_FAILED -> {
                        main.post { state = State.Failed("download failed") }
                        return@Thread
                    }
                }
                try {
                    Thread.sleep(1500)
                } catch (_: InterruptedException) {
                    return@Thread
                }
            }
        }.start()
    }

    /** Opens the system installer for the downloaded APK. */
    fun install(context: Context) {
        val ready = state as? State.Ready ?: return
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", ready.file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            state = State.Failed(e.message ?: "install failed")
        }
    }

    /** "1.2.0" > "1.1.9", tolerant of tags like v1.2.0 and suffixes like -prototype. */
    fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').split('.')
            .map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
