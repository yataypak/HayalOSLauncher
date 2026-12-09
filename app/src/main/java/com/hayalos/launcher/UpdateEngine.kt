package com.hayalos.launcher

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

internal data class HayalUpdateRelease(
    val tag: String, val title: String, val notes: String,
    val pageUrl: String, val apkUrl: String, val publishedAt: String
)

internal object HayalUpdateEngine {
    private const val API = "https://api.github.com/repos/yataypak/HayalOSLauncher"
    private const val PREFS = "hayalos_update"
    private const val MAX_APK = 350L * 1024L * 1024L
    private val installMutex = Mutex()

    fun compareVersions(left: String, right: String): Int {
        val a = Regex("[0-9]+").findAll(left).mapNotNull { it.value.toLongOrNull() }.toList()
        val b = Regex("[0-9]+").findAll(right).mapNotNull { it.value.toLongOrNull() }.toList()
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0L }; val y = b.getOrElse(i) { 0L }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    fun findLatest(debug: Boolean): HayalUpdateRelease? {
        val channel = if (debug) "debug" else "ci"
        val assetName = if (debug) "app-debug.apk" else "app-release.apk"
        val pattern = Regex("^v(\\d+(?:\\.\\d+){1,3})-" + channel + "\\.(\\d+)$", RegexOption.IGNORE_CASE)
        var best: HayalUpdateRelease? = null
        for (page in 1..5) {
            val releases = requestPage(page)
            if (releases.length() == 0) break
            for (i in 0 until releases.length()) {
                val item = releases.optJSONObject(i) ?: continue
                if (item.optBoolean("draft", false)) continue
                val tag = item.optString("tag_name").trim()
                if (!pattern.matches(tag)) continue
                val assets = item.optJSONArray("assets") ?: continue
                var apk: String? = null
                for (j in 0 until assets.length()) {
                    val file = assets.optJSONObject(j) ?: continue
                    val url = file.optString("browser_download_url")
                    if (file.optString("name") == assetName && file.optString("state") == "uploaded" &&
                        file.optLong("size", 0L) in 1L..MAX_APK && trustedAsset(url)) {
                        apk = url; break
                    }
                }
                val pageUrl = item.optString("html_url")
                if (apk == null || !trustedPage(pageUrl)) continue
                val found = HayalUpdateRelease(tag, item.optString("name").ifBlank { tag },
                    item.optString("body"), pageUrl, apk, item.optString("published_at"))
                if (best == null || compareVersions(found.tag, best!!.tag) > 0) best = found
            }
        }
        return best
    }

    private fun requestPage(page: Int): JSONArray {
        var c: HttpURLConnection? = null
        try {
            val active = (URL(API + "/releases?per_page=100&page=" + page).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000; readTimeout = 25000; instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "HayalOS-Update-Engine/1")
                setRequestProperty("Cache-Control", "no-cache")
            }
            c = active
            val code = active.responseCode
            if (code != 200) throw IllegalStateException(when (code) {
                403, 429 -> "GitHub istek sınırı doldu; birkaç dakika sonra tekrar dene."
                404 -> "HayalOS yayın deposu bulunamadı."
                else -> "Sürüm sunucusu yanıt vermedi (HTTP " + code + ")."
            })
            val body = active.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            require(body.length <= 8 * 1024 * 1024) { "Sürüm listesi beklenenden büyük." }
            return JSONArray(body)
        } finally { c?.disconnect() }
    }

    private fun trustedAsset(raw: String): Boolean {
        val u = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return u.scheme == "https" && u.host.equals("github.com", true) &&
            u.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/download/")
    }

    private fun trustedPage(raw: String): Boolean {
        val u = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return u.scheme == "https" && u.host.equals("github.com", true) &&
            u.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/tag/")
    }

    suspend fun downloadAndInstall(context: Context, release: HayalUpdateRelease, progress: (Int) -> Unit): String =
        installMutex.withLock {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                val message = "APK yükleme izni gerekli. Android ayarlarından HayalOS için izin ver, sonra yeniden dene."
                prefs.edit().putString("install_state", "permission_required").putString("install_message", message).apply()
                runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return@withContext message
            }
            var c: HttpURLConnection? = null
            var sessionId = -1
            try {
                require(trustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
                val activeConnection = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000; readTimeout = 60000; instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "HayalOS-Update-Engine/1")
                    setRequestProperty("Accept", "application/vnd.android.package-archive")
                    setRequestProperty("Cache-Control", "no-cache")
                }
                c = activeConnection
                val code = activeConnection.responseCode
                require(code == 200) { "APK sunucusu yanıt vermedi (HTTP " + code + ")." }
                val length = activeConnection.contentLengthLong
                require(length in 1L..MAX_APK) { "APK boyutu geçersiz veya sunucu boyutu bildirmedi." }
                val installer = context.packageManager.packageInstaller
                // Önceki başarısız/yarım kalmış HayalOS kurulum oturumları dosyaları kilitli bırakabilir.
                installer.mySessions
                    .filter { it.appPackageName == context.packageName }
                    .forEach { stale -> runCatching { installer.abandonSession(stale.sessionId) } }
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName); setSize(length)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
                sessionId = installer.createSession(params)
                installer.openSession(sessionId).use { session ->
                    session.openWrite("base.apk", 0, length).use { output ->
                        activeConnection.inputStream.use { input ->
                            val buffer = ByteArray(64 * 1024); var total = 0L; var old = -1
                            while (true) {
                                val count = input.read(buffer); if (count < 0) break
                                total += count
                                require(total <= length) { "İndirilen dosya beklenen boyutu aştı." }
                                output.write(buffer, 0, count)
                                val pct = ((total * 100L) / length).toInt().coerceIn(0, 99)
                                if (pct != old) { old = pct; progress(pct) }
                            }
                            require(total == length) { "APK eksik indirildi. Yeniden dene." }
                        }
                        session.fsync(output)
                    }
                    val callback = Intent(context, HayalInstallStatusReceiver::class.java)
                        .setAction(HayalInstallStatusReceiver.ACTION_INSTALL_STATUS)
                    val pending = PendingIntent.getBroadcast(context, sessionId, callback,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                    val message = "APK hazır. Güncellemeyi tamamlamak için Android kurulum onayını ver."
                    prefs.edit().putString("install_state", "submitted").putString("install_message", message).apply()
                    session.commit(pending.intentSender)
                    session.close()
                    progress(100); message
                }
            } catch (e: Exception) {
                if (sessionId >= 0) runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
                val message = "Güncelleme başarısız: " + (e.message ?: "bilinmeyen hata")
                prefs.edit().putString("install_state", "failed").putString("install_message", message).apply()
                message
            } finally { c?.disconnect() }
        }
        }
}