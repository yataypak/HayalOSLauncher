package com.hayalos.launcher

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

internal data class HayalUpdateRelease(
    val tag: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String,
    val publishedAt: String,
    val apkSize: Long,
    val sha256: String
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
            val x = a.getOrElse(i) { 0L }
            val y = b.getOrElse(i) { 0L }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    fun findLatest(debug: Boolean, context: Context): HayalUpdateRelease? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("catalog_using_cache", false).apply()
        val channel = if (debug) "debug" else "ci"
        val assetName = if (debug) "app-debug.apk" else "app-release.apk"
        val pattern = Regex("^v(\\d+(?:\\.\\d+){1,3})-" + channel + "\\.(\\d+)$", RegexOption.IGNORE_CASE)
        var best: HayalUpdateRelease? = null
        for (page in 1..1) {
            val releases = requestPage(page, context)
            if (releases.length() == 0) break
            for (i in 0 until releases.length()) {
                val item = releases.optJSONObject(i) ?: continue
                if (item.optBoolean("draft", false)) continue
                val tag = item.optString("tag_name").trim()
                if (!pattern.matches(tag)) continue
                val assets = item.optJSONArray("assets") ?: continue
                var apkUrl: String? = null
                var apkSize = 0L
                var digest = ""
                for (j in 0 until assets.length()) {
                    val asset = assets.optJSONObject(j) ?: continue
                    val url = asset.optString("browser_download_url")
                    val size = asset.optLong("size", 0L)
                    val rawDigest = asset.optString("digest")
                    val hash = rawDigest.removePrefix("sha256:").lowercase(Locale.ROOT)
                    if (asset.optString("name") == assetName &&
                        asset.optString("state") == "uploaded" &&
                        size in 1L..MAX_APK &&
                        hash.matches(Regex("[a-f0-9]{64}")) &&
                        trustedAsset(url)
                    ) {
                        apkUrl = url
                        apkSize = size
                        digest = hash
                        break
                    }
                }
                val pageUrl = item.optString("html_url")
                if (apkUrl == null || !trustedPage(pageUrl)) continue
                val found = HayalUpdateRelease(
                    tag = tag,
                    title = item.optString("name").ifBlank { tag },
                    notes = item.optString("body"),
                    pageUrl = pageUrl,
                    apkUrl = apkUrl,
                    publishedAt = item.optString("published_at"),
                    apkSize = apkSize,
                    sha256 = digest
                )
                if (best == null || compareVersions(found.tag, best!!.tag) > 0) best = found
            }
        }
        return best
    }

    /**
     * Tek sayfalık, ETag destekli yayın kataloğu.
     * GitHub API anonim istek sınırı 60/saat olduğundan eski tasarımdaki
     * beş sayfalı tarama her kontrolü gereksiz yere 5 isteğe çıkarıyordu.
     * 100 son yayın, CI/debug kanallarımızın en güncel derlemesini bulmak için yeterlidir.
     */
    private fun requestPage(page: Int, context: Context): JSONArray {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cacheKey = "release_catalog_page_$page"
        val etagKey = "release_catalog_etag_$page"
        val cached = prefs.getString(cacheKey, null)
        var connection: HttpURLConnection? = null
        try {
            val active = (URL("$API/releases?per_page=100&page=$page").openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 18000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "HayalOS-Update-Center/3")
                setRequestProperty("Cache-Control", "no-cache")
                prefs.getString(etagKey, null)?.takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("If-None-Match", it)
                }
            }
            connection = active
            when (val code = active.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    require(!cached.isNullOrBlank()) { "GitHub kataloğu 304 döndürdü ancak yerel sürüm önbelleği bulunamadı." }
                    prefs.edit().putBoolean("catalog_using_cache", true).apply()
                    return JSONArray(cached)
                }
                HttpURLConnection.HTTP_OK -> {
                    val body = active.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    require(body.length in 2..(8 * 1024 * 1024)) { "Sürüm kataloğu boş veya beklenenden büyük." }
                    val parsed = JSONArray(body)
                    prefs.edit()
                        .putString(cacheKey, body)
                        .putString(etagKey, active.getHeaderField("ETag").orEmpty())
                        .putLong("release_catalog_saved_at", System.currentTimeMillis())
                        .putBoolean("catalog_using_cache", false)
                        .apply()
                    return parsed
                }
                403, 429 -> {
                    if (!cached.isNullOrBlank()) {
                        prefs.edit().putBoolean("catalog_using_cache", true).apply()
                        return JSONArray(cached)
                    }
                    throw IllegalStateException("GitHub geçici istek sınırına ulaşıldı. İnternet bağlantını kontrol edip daha sonra yeniden dene.")
                }
                404 -> throw IllegalStateException("HayalOS yayın deposu bulunamadı.")
                else -> {
                    if (!cached.isNullOrBlank()) {
                        prefs.edit().putBoolean("catalog_using_cache", true).apply()
                        return JSONArray(cached)
                    }
                    throw IllegalStateException("Sürüm sunucusu yanıt vermedi (HTTP $code).")
                }
            }
        } catch (error: Exception) {
            val cachedAt = prefs.getLong("release_catalog_saved_at", 0L)
            val cacheIsUsable = !cached.isNullOrBlank() &&
                cachedAt > 0L &&
                System.currentTimeMillis() - cachedAt < 30L * 24L * 60L * 60L * 1000L
            if (cacheIsUsable) {
                prefs.edit().putBoolean("catalog_using_cache", true).apply()
                return JSONArray(cached)
            }
            throw error
        } finally {
            connection?.disconnect()
        }
    }

    private fun trustedAsset(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" &&
            uri.host.equals("github.com", true) &&
            uri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/download/")
    }

    private fun trustedPage(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" &&
            uri.host.equals("github.com", true) &&
            uri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/tag/")
    }

    suspend fun downloadAndInstall(
        context: Context,
        release: HayalUpdateRelease,
        progress: (Int) -> Unit
    ): String = installMutex.withLock {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            var sessionId = -1
            try {
                require(trustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
                require(release.apkSize in 1L..MAX_APK) { "Yayın APK boyutu geçersiz." }
                require(release.sha256.matches(Regex("[a-f0-9]{64}"))) {
                    "GitHub SHA-256 doğrulama bilgisi bulunamadı. Güvenlik nedeniyle kurulum durduruldu."
                }

                if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                    val message = "APK yükleme izni gerekli. Android ayarlarından HayalOS için izin ver, sonra yeniden dene."
                    prefs.edit().putString("install_state", "permission_required")
                        .putString("install_message", message).apply()
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + context.packageName)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    return@withContext message
                }

                val updateDirectory = File(context.cacheDir, "hayalos-update").apply {
                    if (!exists()) require(mkdirs()) { "Güncelleme önbelleği oluşturulamadı." }
                }
                val safeTag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val apkFile = File(updateDirectory, "$safeTag.apk")
                val partFile = File(updateDirectory, "$safeTag.apk.part")

                val cachedValid = apkFile.isFile &&
                    apkFile.length() == release.apkSize &&
                    sha256(apkFile).equals(release.sha256, ignoreCase = true)

                if (!cachedValid) {
                    apkFile.delete()
                    partFile.delete()
                    var lastError: Exception? = null
                    var downloaded = false
                    for (attempt in 1..3) {
                        try {
                            downloadToFile(release, partFile, progress)
                            require(partFile.length() == release.apkSize) {
                                "İndirilen APK boyutu doğrulanamadı. Bağlantını kontrol edip yeniden dene."
                            }
                            require(sha256(partFile).equals(release.sha256, ignoreCase = true)) {
                                "APK SHA-256 doğrulaması başarısız. Dosya güvenlik nedeniyle kurulmadı."
                            }
                            require(partFile.renameTo(apkFile)) { "Doğrulanan APK önbelleğe taşınamadı." }
                            downloaded = true
                            break
                        } catch (error: Exception) {
                            lastError = error
                            partFile.delete()
                            if (attempt < 3) delay(900L * attempt)
                        }
                    }
                    if (!downloaded) throw (lastError ?: IllegalStateException("APK indirilemedi."))
                } else {
                    progress(82)
                }

                progress(86)
                verifyApk(context, apkFile)
                progress(91)

                val installer = context.packageManager.packageInstaller
                installer.mySessions
                    .filter { it.appPackageName == context.packageName }
                    .forEach { stale -> runCatching { installer.abandonSession(stale.sessionId) } }

                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName)
                    setSize(apkFile.length())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                    }
                }
                sessionId = installer.createSession(params)
                installer.openSession(sessionId).use { session ->
                    session.openWrite("base.apk", 0, apkFile.length()).use { output ->
                        FileInputStream(apkFile).use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                            }
                        }
                        session.fsync(output)
                    }
                    val callback = Intent(context, HayalInstallStatusReceiver::class.java)
                        .setAction(HayalInstallStatusReceiver.ACTION_INSTALL_STATUS)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        sessionId,
                        callback,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    )
                    val message = "APK indirildi ve SHA-256, paket adı, sürüm ve imza doğrulandı. Android kurulum onayı bekleniyor."
                    prefs.edit().putString("install_state", "submitted")
                        .putString("install_message", message)
                        .putString("verified_apk_path", apkFile.absolutePath)
                        .apply()
                    session.commit(pendingIntent.intentSender)
                    progress(100)
                    message
                }
            } catch (error: Exception) {
                if (sessionId >= 0) {
                    runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
                }
                val message = "Güncelleme başarısız: " + (error.message ?: "bilinmeyen hata")
                prefs.edit().putString("install_state", "failed").putString("install_message", message).apply()
                message
            }
        }
    }

    private fun downloadToFile(
        release: HayalUpdateRelease,
        destination: File,
        progress: (Int) -> Unit
    ) {
        var connection: HttpURLConnection? = null
        try {
            val active = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 90000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HayalOS-Update-Engine/2")
                setRequestProperty("Accept", "application/vnd.android.package-archive")
                setRequestProperty("Cache-Control", "no-cache")
            }
            connection = active
            val code = active.responseCode
            require(code == HttpURLConnection.HTTP_OK) { "APK sunucusu yanıt vermedi (HTTP $code)." }
            val finalUri = Uri.parse(active.url.toString())
            val allowedHosts = setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
            require(finalUri.scheme == "https" && allowedHosts.any { finalUri.host.equals(it, true) }) {
                "APK indirme güvenli olmayan bir sunucuya yönlendirildi."
            }
            val remoteLength = active.contentLengthLong
            require(remoteLength <= 0L || remoteLength == release.apkSize) {
                "Sunucudaki APK boyutu yayın bilgisiyle eşleşmiyor."
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            FileOutputStream(destination).use { output ->
                active.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= release.apkSize) { "İndirilen dosya beklenen boyutu aştı." }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        progress(((total * 80L) / release.apkSize).toInt().coerceIn(0, 80))
                    }
                }
                output.fd.sync()
            }
            require(total == release.apkSize) { "APK eksik indirildi. Yeniden dene." }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(actualHash.equals(release.sha256, ignoreCase = true)) {
                "APK SHA-256 doğrulaması başarısız. Dosya kurulmayacak."
            }
        } finally {
            connection?.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    @Suppress("DEPRECATION")
    private fun verifyApk(context: Context, file: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val candidate = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalStateException("İndirilen dosya geçerli bir Android APK paketi değil.")
        require(candidate.packageName == context.packageName) {
            "İndirilen APK başka bir uygulamaya ait. Kurulum engellendi."
        }
        val installed = pm.getPackageInfo(context.packageName, flags)
        val candidateVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
        val installedVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        require(candidateVersion > installedVersion) {
            "İndirilen sürüm yüklü sürümden yeni değil. Kurulum engellendi."
        }
        val candidateSigners = signerDigests(candidate)
        val installedSigners = signerDigests(installed)
        require(candidateSigners.isNotEmpty() && candidateSigners == installedSigners) {
            "APK imzası yüklü HayalOS ile eşleşmiyor. Güvenlik nedeniyle kurulum engellendi."
        }
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            info.signatures ?: return emptySet()
        }
        return signatures.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
    }
}
