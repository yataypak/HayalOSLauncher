package com.hayalos.launcher

import com.android.apksig.ApkVerifier

import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.jar.JarFile

internal data class HayalUpdateRelease(
    val tag: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String,
    val publishedAt: String,
    val apkSize: Long,
    val sha256: String,
    /** GitHub asset API endpoint used if the browser CDN returns a transient 404. */
    val assetApiUrl: String = ""
)

internal data class HayalUpdateCheck(
    val release: HayalUpdateRelease?,
    val message: String,
    val fromCache: Boolean = false,
    val failed: Boolean = false
)

internal object HayalUpdateManager {
    private const val PREFS = "hayalos_update"
    private const val MAX_APK_BYTES = 350L * 1024L * 1024L
    private const val MAX_CATALOG_BYTES = 8 * 1024 * 1024
    private const val WORK_NAME = "hayalos_update_check_v2"
    private const val STARTUP_WORK_NAME = "hayalos_update_startup_v2"
    private const val LEGACY_WORK_NAME = "hayalos_github_release_watch"
    private const val LEGACY_STARTUP_WORK_NAME = "hayalos_github_release_watch_startup"
    private const val NOTIFICATION_CHANNEL = "hayalos_updates_v2"
    private const val INSTALL_NOTIFICATION_CHANNEL = "hayalos_install_v2"
    private val allowedIntervals = setOf(15, 30, 60, 180, 360, 720, 1440)

    fun compareVersions(left: String, right: String): Int {
        val a = Regex("[0-9]+").findAll(left).mapNotNull { it.value.toLongOrNull() }.toList()
        val b = Regex("[0-9]+").findAll(right).mapNotNull { it.value.toLongOrNull() }.toList()
        for (index in 0 until maxOf(a.size, b.size)) {
            val first = a.getOrElse(index) { 0L }
            val second = b.getOrElse(index) { 0L }
            if (first != second) return first.compareTo(second)
        }
        return 0
    }

    suspend fun checkForUpdate(context: Context, forceRefresh: Boolean = false): HayalUpdateCheck = withContext(Dispatchers.IO) {
        try {
            val debugChannel = BuildConfig.DEBUG || context.packageName.endsWith(".debug")
            val channel = if (debugChannel) "debug" else "ci"
            val (catalog, fromCache) = requestCatalog(context, channel, forceRefresh)
            val tagPattern = Regex("^v(\\d+(?:\\.\\d+){1,3})-${channel}\\.([0-9]+)$")
            var newest: HayalUpdateRelease? = null
            var newestRun = -1L

            for (index in 0 until catalog.length()) {
                val item = catalog.optJSONObject(index) ?: continue
                if (item.optBoolean("draft", false)) continue
                val tag = item.optString("tag_name").trim()
                val match = tagPattern.matchEntire(tag) ?: continue
                val run = match.groupValues.getOrNull(2)?.toLongOrNull() ?: continue
                val assets = item.optJSONArray("assets") ?: continue
                val releaseVersion = match.groupValues.getOrNull(1) ?: continue
                // CI publishes APKs under the HayalOS product filename; retain legacy names too.
                val expectedAssetNames = setOf(
                    if (debugChannel) "HayalOS-debug-$releaseVersion-ci.$run.apk" else "HayalOS-$releaseVersion-ci.$run.apk",
                    if (debugChannel) "HayalOS-latest-debug.apk" else "HayalOS-latest.apk",
                    if (debugChannel) "app-debug.apk" else "app-release.apk"
                )
                var selected: HayalUpdateRelease? = null

                for (assetIndex in 0 until assets.length()) {
                    val asset = assets.optJSONObject(assetIndex) ?: continue
                    if (asset.optString("name") !in expectedAssetNames) continue
                    if (asset.optString("state") != "uploaded") continue
                    val size = asset.optLong("size", 0L)
                    val digest = asset.optString("digest").removePrefix("sha256:").lowercase()
                    val url = asset.optString("browser_download_url")
                    if (size !in 1L..MAX_APK_BYTES || !digest.matches(Regex("[a-f0-9]{64}")) || !isTrustedAsset(url)) continue
                    val pageUrl = item.optString("html_url")
                    if (!isTrustedReleasePage(pageUrl)) continue
                    selected = HayalUpdateRelease(
                        tag = tag,
                        title = item.optString("name").ifBlank { tag },
                        notes = item.optString("body"),
                        pageUrl = pageUrl,
                        apkUrl = url,
                        publishedAt = item.optString("published_at"),
                        apkSize = size,
                        sha256 = digest,
                        assetApiUrl = asset.optString("url")
                    )
                    break
                }
                if (selected != null && (newest == null || compareVersions(selected.tag, newest!!.tag) > 0 ||
                        (compareVersions(selected.tag, newest!!.tag) == 0 && run > newestRun))) {
                    newest = selected
                    newestRun = run
                }
            }

            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("last_check_time", System.currentTimeMillis())
                .putString("last_check_message", if (newest == null) "Bu kanal için uygun APK yayını bulunamadı." else "Yayın kataloğu doğrulandı.")
                .apply()

            HayalUpdateCheck(
                release = newest,
                message = if (newest == null) "Bu kanal için uygun APK yayını bulunamadı." else if (fromCache) "Son doğrulanmış yayın kataloğu kullanıldı." else "GitHub yayın kataloğu doğrulandı.",
                fromCache = fromCache
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            val message = error.message?.takeIf { it.isNotBlank() } ?: "Bağlantı kurulamadı."
            HayalUpdateCheck(null, "Güncelleme kontrol edilemedi: $message", failed = true)
        }
    }

    /**
     * Reads one deterministic release-channel endpoint instead of scanning hundreds of
     * historical CI releases. The workflow maintains the two moving aliases:
     *   latest       -> signed production/CI APK
     *   latest-debug -> signed debug APK
     *
     * The alias release title is the canonical version contract, e.g.
     * "HayalOS 4.4.0-ci.1839" or "HayalOS 4.4.0-debug.1839".
     * APK assets still carry GitHub's SHA-256 digest and are re-verified before install.
     */
    private fun requestCatalog(context: Context, channel: String, forceRefresh: Boolean): Pair<JSONArray, Boolean> {
        require(channel == "ci" || channel == "debug") { "Bilinmeyen güncelleme kanalı." }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val alias = if (channel == "debug") "latest-debug" else "latest"
        val cachedRaw = prefs.getString("v4_release_catalog", null)
        val cachedChannel = prefs.getString("v4_release_catalog_channel", "")
        val cachedCatalog = if (cachedChannel == channel) runCatching { JSONArray(cachedRaw.orEmpty()) }.getOrNull() else null
        val cachedAt = prefs.getLong("v4_release_catalog_saved_at", 0L)
        // Reopening the update center should not wait for two GitHub API round-trips when
        // the exact same verified immutable release was checked moments ago. The refresh
        // button explicitly bypasses this short cache.
        if (!forceRefresh && cachedChannel == channel && cachedCatalog != null &&
            cachedCatalog.length() == 1 && cachedAt > 0L &&
            System.currentTimeMillis() - cachedAt <= 90_000L
        ) {
            return cachedCatalog to true
        }
        try {
            // The moving alias is metadata only. Never download its mutable APK asset:
            // GitHub replaces that asset by deleting and re-uploading it, which creates
            // a short HTTP 404 window for devices checking or downloading at that moment.
            val aliasUrl = "https://api.github.com/repos/yataypak/HayalOSLauncher/releases/tags/$alias"
            val aliasRelease = fetchReleaseJson(aliasUrl)
            require(!aliasRelease.optBoolean("draft", true)) { "Güncelleme yayını henüz taslak durumda." }

            val title = aliasRelease.optString("name").trim()
            val versionMatch = Regex("^HayalOS\\s+(\\d+(?:\\.\\d+){1,3}-(?:ci|debug)\\.\\d+)$")
                .matchEntire(title)
                ?: throw IllegalStateException("Yayın sürüm başlığı geçersiz. Beklenen: HayalOS 4.4.0-$channel.numara")
            val version = versionMatch.groupValues[1]
            require(version.substringAfterLast('-').substringBefore('.') == channel) {
                "Yayın kanalı kurulu uygulama kanalıyla eşleşmiyor."
            }
            val run = version.substringAfterLast('.').toLongOrNull()
                ?: throw IllegalStateException("Yayın derleme numarası okunamadı.")
            require(run > 0L) { "Yayın derleme numarası geçersiz." }

            // Resolve the immutable, versioned release before selecting its APK.
            // This avoids the mutable latest/latest-debug asset replacement race.
            val versionTag = "v$version"
            val versionedUrl = "https://api.github.com/repos/yataypak/HayalOSLauncher/releases/tags/$versionTag"
            val release = fetchReleaseJson(versionedUrl)
            require(!release.optBoolean("draft", true)) { "Sürüm APK yayını henüz hazır değil." }
            require(release.optString("tag_name") == versionTag) { "Sürüm etiketi doğrulanamadı." }

            val expectedAsset = if (channel == "debug") {
                "HayalOS-debug-4.4.0-ci.$run.apk"
            } else {
                "HayalOS-4.4.0-ci.$run.apk"
            }
            val assets = release.optJSONArray("assets") ?: JSONArray()
            var validAsset: org.json.JSONObject? = null
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val digest = asset.optString("digest").removePrefix("sha256:").lowercase()
                if (asset.optString("name") == expectedAsset &&
                    asset.optString("state") == "uploaded" &&
                    asset.optLong("size", 0L) in 1L..MAX_APK_BYTES &&
                    digest.matches(Regex("[a-f0-9]{64}")) &&
                    isTrustedAsset(asset.optString("browser_download_url"))
                ) {
                    validAsset = asset
                    break
                }
            }
            require(validAsset != null) {
                "Sürüm APK dosyası henüz yüklenmemiş veya SHA-256 bilgisi geçersiz. Biraz sonra tekrar dene."
            }
            val pageUrl = release.optString("html_url")
            require(isTrustedReleasePage(pageUrl)) { "Güncelleme yayın adresi güvenilir değil." }

            release.put("assets", JSONArray().put(validAsset))
            val normalized = JSONArray().put(release)
            prefs.edit()
                .putString("v4_release_catalog", normalized.toString())
                .putString("v4_release_catalog_channel", channel)
                .putLong("v4_release_catalog_saved_at", System.currentTimeMillis())
                .apply()
            return normalized to false
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // A previously verified immutable release URL remains usable during
            // temporary GitHub API outages; it is never the mutable "latest" asset.
            val savedAt = prefs.getLong("v4_release_catalog_saved_at", 0L)
            if (cachedChannel == channel && isFreshCache(cachedRaw, savedAt)) {
                if (cachedCatalog != null && cachedCatalog.length() == 1) {
                    prefs.edit().putString(
                        "last_check_message",
                        "GitHub'a ulaşılamadı; son doğrulanmış sürüm kataloğu kullanılıyor."
                    ).apply()
                    return cachedCatalog to true
                }
            }
            throw error
        }
    }

    private fun fetchReleaseJson(endpoint: String): org.json.JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 18000
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "HayalOS-Updater/7")
            setRequestProperty("Cache-Control", "no-cache, no-store")
            setRequestProperty("Pragma", "no-cache")
        }
        try {
            val code = connection.responseCode
            if (code == 403 || code == 429) {
                throw IllegalStateException("GitHub geçici istek sınırına ulaşıldı (HTTP $code). Biraz sonra tekrar dene.")
            }
            require(code == HttpURLConnection.HTTP_OK) {
                if (code == HttpURLConnection.HTTP_NOT_FOUND) "Yayın bulunamadı (HTTP 404): $endpoint"
                else "Güncelleme kataloğu alınamadı (HTTP $code)."
            }
            val raw = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            require(raw.length in 2..MAX_CATALOG_BYTES) { "Güncelleme kataloğu boş veya beklenenden büyük." }
            return org.json.JSONObject(raw)
        } finally {
            connection.disconnect()
        }
    }

    private fun isFreshCache(cached: String?, savedAt: Long): Boolean =
        !cached.isNullOrBlank() && savedAt > 0L &&
            System.currentTimeMillis() - savedAt <= 7L * 24L * 60L * 60L * 1000L

    private fun isTrustedAsset(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        val path = uri.path.orEmpty()
        return (uri.host.equals("github.com", true) &&
            path.startsWith("/yataypak/HayalOSLauncher/releases/download/")) ||
            (uri.host.equals("api.github.com", true) &&
                Regex("^/repos/yataypak/HayalOSLauncher/releases/assets/[0-9]+$").matches(path))
    }

    private fun isTrustedReleasePage(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host.equals("github.com", true) &&
            uri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/tag/")
    }

    fun downloadApkToDownloads(context: Context, release: HayalUpdateRelease): Long {
        require(isTrustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
        require(release.apkSize in 1L..MAX_APK_BYTES) { "Yayın APK boyutu geçersiz." }
        require(release.sha256.matches(Regex("[a-f0-9]{64}"))) { "APK doğrulama bilgisi eksik." }
        val fileName = "HayalOS-${release.tag}.apk".replace(Regex("[^A-Za-z0-9._-]"), "_")
        val useAssetApi = isTrustedAsset(release.assetApiUrl)
        val downloadUrl = if (useAssetApi) release.assetApiUrl else release.apkUrl
        val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
            if (useAssetApi) addRequestHeader("Accept", "application/octet-stream")
            setTitle(fileName)
            setDescription("HayalOS APK • ${release.tag}")
            setMimeType("application/vnd.android.package-archive")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(false)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = manager.enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("external_apk_download_id", id).putString("external_apk_download_tag", release.tag).apply()
        recordHistory(context, release, "downloading", "APK İndirilenler klasörüne indiriliyor.", 0)
        return id
    }

    suspend fun downloadAndInstall(
        context: Context,
        release: HayalUpdateRelease,
        onProgress: (Int) -> Unit
    ): String = HayalUpdaterEngine.downloadAndInstall(context, release, onProgress)

    internal fun downloadVerifiedApk(release: HayalUpdateRelease, destination: File, onProgress: (Int) -> Unit) {
        require(isTrustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
        require(release.apkSize in 1L..MAX_APK_BYTES) { "Yayın APK boyutu geçersiz." }
        require(release.sha256.matches(Regex("[a-f0-9]{64}"))) { "SHA-256 doğrulama bilgisi bulunamadı." }
        destination.parentFile?.let { parent -> require(parent.exists() || parent.mkdirs()) { "Güncelleme klasörü oluşturulamadı." } }
        var attempt = 0
        var integrityRetries = 0
        var useAssetApi = false
        while (true) {
            try {
                val downloadRelease = if (useAssetApi) release.copy(apkUrl = release.assetApiUrl) else release
                downloadToFile(downloadRelease, destination, onProgress)
                return
            } catch (error: Exception) {
                val message = error.message.orEmpty()
                when {
                    message.contains("sha-256", ignoreCase = true) ||
                        message.contains("bütünlük", ignoreCase = true) ||
                        message.contains("digest", ignoreCase = true) -> {
                        // A resumed partial file can be damaged by vendor TV download/storage
                        // stacks. Never keep appending to a file that failed its digest:
                        // discard it and retry from byte zero. On the second retry, switch
                        // to GitHub's immutable asset API URL when it is available.
                        if (integrityRetries >= 2) throw error
                        destination.delete()
                        integrityRetries++
                        if (integrityRetries == 2 && isTrustedAsset(release.assetApiUrl)) {
                            useAssetApi = true
                        }
                        Thread.sleep(1200L)
                    }
                    message.contains("HTTP 416") && destination.length() > 0L -> {
                        destination.delete()
                    }
                    message.contains("HTTP 404") && !useAssetApi && isTrustedAsset(release.assetApiUrl) -> {
                        // Browser-download CDN can briefly return 404 while the immutable
                        // release asset is still available through GitHub's asset API.
                        destination.delete()
                        useAssetApi = true
                        attempt = 0
                        Thread.sleep(1500L)
                    }
                    message.contains("HTTP 404") && attempt < 4 -> {
                        destination.delete()
                        Thread.sleep(2000L * (attempt + 1))
                        attempt++
                    }
                    else -> throw error
                }
            }
        }
    }

    private fun downloadToFile(release: HayalUpdateRelease, destination: File, onProgress: (Int) -> Unit) {
        var connection: HttpURLConnection? = null
        try {
            val offset = if (destination.isFile) destination.length() else 0L
            require(offset < release.apkSize) { "İndirme parçası beklenen dosya boyutuna ulaştı; doğrulama yeniden denenmeli." }
            val active = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 90000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HayalOS-Updater/3")
                setRequestProperty(
                    "Accept",
                    if (release.apkUrl.startsWith("https://api.github.com/repos/yataypak/HayalOSLauncher/releases/assets/"))
                        "application/octet-stream"
                    else "application/vnd.android.package-archive"
                )
                setRequestProperty("Cache-Control", "no-cache")
                if (offset > 0L) setRequestProperty("Range", "bytes=$offset-")
            }
            connection = active
            val response = active.responseCode
            val append = offset > 0L && response == HttpURLConnection.HTTP_PARTIAL
            require(response == HttpURLConnection.HTTP_OK || append) {
                if (response == 416) "HTTP 416: Sunucu devam aralığını kabul etmedi; indirme baştan başlatılmalı."
                else "APK sunucusu yanıt vermedi (HTTP $response)."
            }
            if (offset > 0L && response == HttpURLConnection.HTTP_OK) {
                // Server ignored Range; restart safely instead of appending a second copy.
                destination.delete()
            }
            if (append) {
                val contentRange = active.getHeaderField("Content-Range").orEmpty()
                require(contentRange.startsWith("bytes $offset-", true)) {
                    "Content-Range hatası: sunucu beklenen bayttan devam etmedi."
                }
            }
            val finalUri = Uri.parse(active.url.toString())
            val allowedHosts = setOf("github.com", "api.github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
            require(finalUri.scheme == "https" && allowedHosts.any { finalUri.host.equals(it, true) }) {
                "APK indirme güvenli olmayan bir sunucuya yönlendirildi."
            }
            val remoteLength = active.contentLengthLong
            require(remoteLength <= 0L || remoteLength + (if (append) offset else 0L) == release.apkSize) {
                "Sunucudaki APK boyutu yayın bilgisiyle eşleşmiyor."
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            if (append && destination.isFile) {
                FileInputStream(destination).use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        digest.update(buffer, 0, count)
                        total += count
                    }
                }
            }
            FileOutputStream(destination, append).use { output ->
                active.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= release.apkSize) { "İndirilen dosya beklenen boyutu aştı." }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        onProgress(((total * 80L) / release.apkSize).toInt().coerceIn(0, 80))
                    }
                }
                output.fd.sync()
            }
            require(total == release.apkSize) { "APK eksik indirildi. İndirme geçmişinden devam ettirebilirsin." }
            val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(actual.equals(release.sha256, ignoreCase = true)) { "APK SHA-256 doğrulaması başarısız. Kurulum engellendi." }
        } finally {
            connection?.disconnect()
        }
    }

    internal fun sha256(file: File): String {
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
    internal fun verifyApk(context: Context, file: File) {
        val pm = context.packageManager
        // Some Android TV / Mi Box firmware builds return PackageInfo without signingInfo
        // for archive queries, even when GET_SIGNING_CERTIFICATES was requested. Retry with
        // the legacy flag and read both representations before deciding that a signer is absent.
        val modernFlags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else 0
        val legacyFlags = PackageManager.GET_SIGNATURES
        val candidate = pm.getPackageArchiveInfo(file.absolutePath, modernFlags)
            ?: pm.getPackageArchiveInfo(file.absolutePath, legacyFlags)
            ?: throw IllegalStateException("İndirilen dosya geçerli bir Android APK paketi değil.")
        require(candidate.packageName == context.packageName) { "İndirilen APK başka bir uygulamaya ait." }
        val installed = if (Build.VERSION.SDK_INT >= 28) {
            pm.getPackageInfo(context.packageName, modernFlags)
        } else {
            pm.getPackageInfo(context.packageName, legacyFlags)
        }
        val candidateVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
        val installedVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        require(candidateVersion > installedVersion) { "İndirilen sürüm yüklü sürümden yeni değil." }
        // Parse the APK signing block directly instead of relying on vendor PackageManager.
        // Several Android TV / Mi Box ROMs return a valid PackageInfo but omit archive signatures.
        val candidateSigners = apkSignerDigests(file).ifEmpty {
            signerDigests(candidate).ifEmpty {
                signerDigests(pm.getPackageArchiveInfo(file.absolutePath, legacyFlags) ?: candidate)
            }
        }
        val installedSigners = signerDigests(installed).ifEmpty {
            signerDigests(pm.getPackageInfo(context.packageName, legacyFlags))
        }
        if (candidateSigners.isEmpty() || installedSigners.isEmpty() || candidateSigners != installedSigners) {
            val installedFingerprint = installedSigners.sorted().joinToString(", ").ifBlank { "okunamadı" }
            val candidateFingerprint = candidateSigners.sorted().joinToString(", ").ifBlank { "okunamadı" }
            throw IllegalStateException(
                "APK imzası kurulu HayalOS ile eşleşmiyor. " +
                    "Kurulu imza SHA-256: $installedFingerprint. " +
                    "İndirilen APK imza SHA-256: $candidateFingerprint. Kurulum engellendi."
            )
        }
    }

    private fun apkSignerDigests(file: File): Set<String> {
        val result = ApkVerifier.Builder(file).build().verify()
        require(result.isVerified) {
            "İndirilen APK imzası doğrulanamadı: " +
                result.errors.take(3).joinToString("; ").ifBlank { "APK imza doğrulaması başarısız." }
        }
        val blockSigners = result.signerCertificates.map { certificate ->
            MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
        if (blockSigners.isNotEmpty()) return blockSigners

        // Some vendor Android TV PackageManager builds omit archive signing metadata.
        // If apksig verifies the APK but exposes no certificate list, inspect the
        // APK's v1/JAR signing records as an additional certificate source. Every
        // signed entry is fully read before its certificates are trusted.
        val jarSigners = linkedSetOf<String>()
        JarFile(file, true).use { jar ->
            val entries = jar.entries()
            val buffer = ByteArray(16 * 1024)
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || entry.name.startsWith("META-INF/", ignoreCase = true)) continue
                jar.getInputStream(entry).use { input ->
                    while (input.read(buffer) != -1) { /* consume entry to trigger JAR signature verification */ }
                }
                entry.certificates?.forEach { certificate ->
                    jarSigners += MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
                        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
                }
            }
        }
        return jarSigners
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        val modern = if (Build.VERSION.SDK_INT >= 28) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
                else signingInfo.signingCertificateHistory
            } else emptyArray()
        } else emptyArray()
        // Legacy signatures are intentionally used as a fallback for vendor PackageManager
        // implementations that omit SigningInfo on Android TV despite the modern query flag.
        val signatures = modern.takeIf { it.isNotEmpty() } ?: info.signatures ?: return emptySet()
        return signatures.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
    }

    internal data class DownloadHistoryEntry(val tag: String, val state: String, val message: String, val updatedAt: Long, val progress: Int)
internal data class ExternalApkDownloadStatus(val progress: Int, val state: String, val message: String, val finished: Boolean)

    internal fun recordHistory(context: Context, release: HayalUpdateRelease, state: String, message: String, progress: Int = 0) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rows = runCatching { org.json.JSONArray(prefs.getString("download_history_json", "[]")) }.getOrDefault(org.json.JSONArray())
        val now = System.currentTimeMillis()
        val terminalStates = setOf("completed", "failed", "paused", "cancelled")
        val latest = rows.optJSONObject(0)
        // Update the current attempt through download, verification, Android confirmation and final result.
        // A later retry after a terminal state starts a separate history row.
        val updateLatest = latest != null && latest.optString("tag") == release.tag && latest.optString("state") !in terminalStates
        val next = org.json.JSONArray()
        val entry = if (updateLatest) latest!! else org.json.JSONObject()
        if (!updateLatest) {
            entry.put("tag", release.tag).put("createdAt", now)
            next.put(entry)
        }
        entry.put("state", state).put("message", message.take(500)).put("updatedAt", now).put("progress", progress.coerceIn(0, 100))
        if (updateLatest) next.put(entry)
        val start = if (updateLatest) 1 else 0
        for (i in start until minOf(rows.length(), 30 - next.length())) {
            val row = rows.optJSONObject(i) ?: continue
            next.put(row)
        }
        prefs.edit().putString("download_history_json", next.toString()).apply()
    }

    internal fun externalApkDownloadStatus(context: Context): ExternalApkDownloadStatus? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getLong("external_apk_download_id", -1L)
        if (id <= 0L) return null
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
        return runCatching {
            manager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)).coerceAtLeast(0L)
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)).coerceAtLeast(0L)
                val progress = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> ExternalApkDownloadStatus(100, "completed", "APK İndirilenler klasörüne kaydedildi.", true)
                    DownloadManager.STATUS_FAILED -> ExternalApkDownloadStatus(progress, "failed", "Android İndirme Yöneticisi indirmeyi tamamlayamadı (kod ${cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))}).", true)
                    DownloadManager.STATUS_PAUSED -> ExternalApkDownloadStatus(progress, "paused", "APK indirmesi duraklatıldı; Android İndirme Yöneticisi devam ettirecek.", false)
                    else -> ExternalApkDownloadStatus(progress, "downloading", "APK İndirilenler klasörüne indiriliyor.", false)
                }
            }
        }.getOrNull()
    }

    internal fun recordInstallOutcome(context: Context, state: String, message: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rows = runCatching { org.json.JSONArray(prefs.getString("download_history_json", "[]")) }.getOrDefault(org.json.JSONArray())
        if (rows.length() == 0) return
        val first = rows.optJSONObject(0) ?: return
        first.put("state", state).put("message", message.take(500)).put("updatedAt", System.currentTimeMillis())
        prefs.edit().putString("download_history_json", rows.toString()).apply()
    }
    internal fun downloadHistory(context: Context): List<DownloadHistoryEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("download_history_json", "[]")
        val rows = runCatching { org.json.JSONArray(raw) }.getOrDefault(org.json.JSONArray())
        return (0 until rows.length()).mapNotNull { index ->
            runCatching {
                val item = rows.getJSONObject(index)
                DownloadHistoryEntry(item.optString("tag"), item.optString("state"), item.optString("message"),
                    item.optLong("updatedAt"), item.optInt("progress"))
            }.getOrNull()
        }
    }

    internal fun errorCode(error: Throwable): String {
        val message = error.message.orEmpty().lowercase()
        return when {
            message.contains("http 403") || message.contains("http 429") -> "UPD-HTTP-RATE-LIMIT"
            message.contains("http 404") -> "UPD-HTTP-NOT-FOUND"
            message.contains("http") -> "UPD-HTTP-RESPONSE"
            message.contains("imza") || message.contains("sign") -> "UPD-SIGNATURE"
            message.contains("sha-256") || message.contains("digest") -> "UPD-INTEGRITY"
            message.contains("depolama") || message.contains("storage") || message.contains("space") -> "UPD-STORAGE"
            message.contains("izin") || message.contains("permission") -> "UPD-PERMISSION"
            message.contains("content-range") || message.contains("416") -> "UPD-RESUME"
            message.contains("timeout") || message.contains("zaman aşımı") -> "UPD-TIMEOUT"
            message.contains("resolve") || message.contains("network") || message.contains("bağlant") -> "UPD-NETWORK"
            else -> "UPD-UNKNOWN"
        }
    }

    internal fun errorExplanation(code: String): String = when (code) {
        "UPD-HTTP-RATE-LIMIT" -> "GitHub istek sınırı: Çok kısa sürede fazla istek yapıldı. Birkaç dakika sonra tekrar dene."
        "UPD-HTTP-NOT-FOUND" -> "HTTP 404: Yayın veya APK bağlantısı bulunamadı. Yayın varlıklarını kontrol et."
        "UPD-HTTP-RESPONSE" -> "Sunucu beklenmeyen HTTP yanıtı verdi. Bağlantıyı ve yayın adresini kontrol et."
        "UPD-INTEGRITY" -> "Dosya bütünlüğü doğrulanamadı. Güvenlik için kurulum durduruldu; dosya yeniden indirilmelidir."
        "UPD-SIGNATURE" -> "APK imzası kurulu HayalOS imzasıyla aynı değil. Bu dosya mevcut uygulamanın üzerine kurulamaz."
        "UPD-STORAGE" -> "Cihazda yeterli boş alan yok veya güncelleme önbelleğine yazılamıyor."
        "UPD-PERMISSION" -> "Android, HayalOS için bilinmeyen kaynaklardan uygulama yükleme izni istiyor."
        "UPD-RESUME" -> "Sunucu indirmeye kaldığı yerden devam etmeyi kabul etmedi. Güvenli indirme baştan başlatılacak."
        "UPD-TIMEOUT" -> "Sunucu yanıtı zaman aşımına uğradı. Ağ bağlantısı düzelince devam ettir."
        "UPD-NETWORK" -> "İnternet bağlantısı kesildi veya sunucuya ulaşılamadı. Kısmi dosya korunur."
        "UPD-INSTALL-BLOCKED" -> "Android güvenlik politikası kurulumu engelledi. Cihaz yöneticisi veya üretici güvenlik ayarlarını kontrol et."
        "UPD-INSTALL-ABORTED" -> "Kurulum kullanıcı veya sistem tarafından iptal edildi. Güncellemeyi yeniden başlatabilirsin."
        "UPD-APK-INVALID" -> "APK paketi bozuk veya Android tarafından geçerli uygulama paketi olarak tanınmadı."
        "UPD-INSTALL-CONFLICT" -> "Paket adı, sürüm veya imza çakışması var. Kurulu uygulama imzasıyla aynı dağıtım kanalını kullan."
        "UPD-INCOMPATIBLE" -> "Bu APK Android sürümü, cihaz mimarisi veya kurulu sürümle uyumlu değil."
        "UPD-INSTALL-FAILED" -> "Android Paket Yükleyicisi beklenmeyen bir hata döndürdü."
        "UPD-INSTALL-SESSION-BUSY" -> "Android aynı kurulum oturumunun dosyalarını hâlâ kullanıyor. Önceki kurulum isteği tamamlanmadan ikinci istek gönderilmiş olabilir. Bekleyen oturum temizlendi; yeniden denemeden önce kurulum onayının kapanmasını bekle."
        else -> "Beklenmeyen bir güncelleme hatası oluştu. Ayrıntı ve kod tanılama geçmişine kaydedildi."
    }

    internal fun notifyProgress(context: Context, title: String, detail: String, progress: Int, ongoing: Boolean) {
        if (!notificationsEnabled(context)) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createUpdateChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.putExtra("open_update_center", true)
        launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(context, 4303, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL)
            .setSmallIcon(R.drawable.ic_hayalos)
            .setContentTitle(title).setContentText(detail)
            .setContentIntent(pending).setOnlyAlertOnce(true).setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if (progress in 0..100 && ongoing) builder.setProgress(100, progress, false)
        NotificationManagerCompat.from(context).notify(4303, builder.build())
    }

    private fun saveInstallState(prefs: android.content.SharedPreferences, state: String, message: String) {
        prefs.edit().putString("install_state", state).putString("install_message", message).apply()
    }

    fun checkIntervalMinutes(context: Context): Int {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("check_interval_minutes", 360)
        return if (saved in allowedIntervals) saved else 360
    }

    fun setCheckIntervalMinutes(context: Context, minutes: Int) {
        val safe = if (minutes in allowedIntervals) minutes else 360
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("check_interval_minutes", safe).apply()
        schedule(context)
    }

    fun wifiOnly(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("wifi_only", false)

    fun setWifiOnly(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("wifi_only", enabled).apply()
        schedule(context)
    }

    fun checkOnStartup(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("check_on_startup", true)

    fun setCheckOnStartup(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("check_on_startup", enabled).apply()
        schedule(context)
    }

    fun notificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("notify_updates", true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("notify_updates", enabled).apply()
    }

    @Deprecated("Network changes must never start an update check.")
    fun scheduleImmediateCheck(context: Context) {
        // Intentionally disabled. Wi-Fi/mobile network broadcasts are not update commands.
        // Checks run only on the configured schedule, app startup, or explicit user action.
    }

    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val manager = WorkManager.getInstance(context)
        manager.cancelUniqueWork(LEGACY_WORK_NAME)
        manager.cancelUniqueWork(LEGACY_STARTUP_WORK_NAME)
        if (!prefs.getBoolean("auto_check", true)) {
            manager.cancelUniqueWork(WORK_NAME)
            manager.cancelUniqueWork(STARTUP_WORK_NAME)
            return
        }
        createUpdateChannel(context)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly(context)) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        if (checkOnStartup(context)) {
            manager.enqueueUniqueWork(
                STARTUP_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<HayalUpdateWorker>().setConstraints(constraints).build()
            )
        } else manager.cancelUniqueWork(STARTUP_WORK_NAME)

        val request = PeriodicWorkRequestBuilder<HayalUpdateWorker>(checkIntervalMinutes(context).toLong(), TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        manager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun setAutomaticCheck(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("auto_check", enabled).apply()
        if (enabled) schedule(context) else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(STARTUP_WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(LEGACY_STARTUP_WORK_NAME)
        }
    }

    private fun createUpdateChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(NOTIFICATION_CHANNEL, "HayalOS güncellemeleri", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Yeni HayalOS sürümleri yayımlandığında haber verir."
                }
            )
        }
    }

    internal fun notifyUpdate(context: Context, release: HayalUpdateRelease): Boolean {
        if (!notificationsEnabled(context)) return false
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        createUpdateChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
        launch.putExtra("open_update_center", true)
        launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(context, 4302, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val text = "${release.title} (${release.tag}) yayımlandı. Yenilikleri incelemek için Güncelleme Merkezi'ni aç."
        val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL)
            .setSmallIcon(R.drawable.ic_hayalos)
            .setContentTitle("Yeni HayalOS sürümü")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(4302, notification)
        return true
    }

    internal fun notifyInstallConfirmation(context: Context, confirmation: Intent) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(INSTALL_NOTIFICATION_CHANNEL, "HayalOS kurulum onayı", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Android uygulama güncellemesinin kurulum onayını açar."
                }
            )
        }
        val pending = PendingIntent.getActivity(context, 7302, confirmation, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, INSTALL_NOTIFICATION_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("HayalOS güncellemesi hazır")
            .setContentText("Kurulumu tamamlamak için Android onayını aç.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("HayalOS güncellemesi indirildi. Bu bildirime dokunarak Android kurulum onayını aç ve Güncelle'yi seç."))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(7302, notification)
    }
}

class HayalUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val prefs = app.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_check", true)) return Result.success()
        val check = HayalUpdateManager.checkForUpdate(app)
        if (check.failed) return Result.retry()
        val release = check.release ?: return Result.success()
        prefs.edit().putLong("last_auto_check", System.currentTimeMillis()).apply()
        if (HayalUpdateManager.compareVersions(release.tag, BuildConfig.VERSION_NAME) > 0) {
            val previous = prefs.getString("last_notified_tag_v2", "").orEmpty()
            if (release.tag != previous && HayalUpdateManager.notifyUpdate(app, release)) {
                prefs.edit().putString("last_notified_tag_v2", release.tag).apply()
            }
        }
        return Result.success()
    }
}

class HayalUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            prefs.edit().remove("install_confirmation_intent").remove("install_session_id").remove("pending_apk_path").remove("pending_install_tag").putString("install_state", "completed")
                .putString("install_message", "Android yeni HayalOS sürümünü kurdu ve uygulamayı değiştirdi.")
                .putInt("install_status_code", PackageInstaller.STATUS_SUCCESS).apply()
            HayalUpdateManager.recordInstallOutcome(context, "completed", "Android yeni HayalOS sürümünü kurdu ve uygulamayı değiştirdi.")
            HayalUpdateManager.notifyProgress(context, "HayalOS güncellendi", "Yeni sürüm başarıyla etkinleştirildi.", 100, false)
            return
        }
        if (intent.action != ACTION_INSTALL_STATUS) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        prefs.edit().putInt("install_status_code", status).putString("install_status_detail", detail).apply()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmation == null) {
                    save(prefs, "confirmation_missing", "Android kurulum onayı alınamadı. Güncellemeyi yeniden başlat.")
                    return
                }
                prefs.edit().putString("install_confirmation_intent", confirmation.toUri(Intent.URI_INTENT_SCHEME)).apply()
                // Use one confirmation route. Opening the system dialog and also
                // sending a second PendingIntent to the same dialog can double-submit a session.
                prefs.edit().putLong("install_confirmation_launch_at", 0L).apply()
                save(prefs, "awaiting_confirmation", "Android kurulum onayı hazır. Güncelleme Merkezi içindeki Onayı aç düğmesini bir kez kullan.")
                HayalUpdateManager.recordInstallOutcome(context, "awaiting_confirmation", "Android kurulum onayı bekleniyor.")
                HayalUpdateManager.notifyProgress(context, "HayalOS kuruluma hazır", "Güncelleme Merkezi'ni açıp Android kurulum onayını tamamla.", 100, false)
            }
            PackageInstaller.STATUS_SUCCESS -> {
                prefs.edit().remove("install_confirmation_intent").remove("install_session_id").apply()
                save(prefs, "completed", "HayalOS güncellemesi başarıyla kuruldu.")
                HayalUpdateManager.recordInstallOutcome(context, "completed", "HayalOS güncellemesi başarıyla kuruldu.")
                HayalUpdateManager.notifyProgress(context, "HayalOS güncellendi", "Kurulum başarıyla tamamlandı.", 100, false)
                runCatching {
                    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    if (launch != null) context.startActivity(launch)
                }
            }
            else -> {
                val errorCode = when (status) {
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "UPD-INSTALL-BLOCKED"
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "UPD-INSTALL-ABORTED"
                    PackageInstaller.STATUS_FAILURE_INVALID -> "UPD-APK-INVALID"
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "UPD-INSTALL-CONFLICT"
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "UPD-INCOMPATIBLE"
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "UPD-STORAGE"
                    PackageInstaller.STATUS_FAILURE_TIMEOUT -> "UPD-TIMEOUT"
                    else -> if (detail.contains("Session files in use", true)) "UPD-INSTALL-SESSION-BUSY" else "UPD-INSTALL-FAILED"
                }
                val reason = HayalUpdateManager.errorExplanation(errorCode)
                prefs.edit().remove("install_confirmation_intent").remove("install_session_id").apply()
                val message = "$errorCode • $reason" + if (detail.isNotBlank()) " Ayrıntı: $detail" else ""
                save(prefs, "failed", message)
                HayalUpdateManager.recordInstallOutcome(context, "failed", message)
                HayalUpdateManager.notifyProgress(context, "HayalOS kurulumu başarısız", message, 0, false)
            }
        }
    }

    private fun save(prefs: android.content.SharedPreferences, state: String, message: String) {
        prefs.edit().putString("install_state", state).putString("install_message", message).apply()
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.UPDATE_INSTALL_STATUS_V2"
    }
}


/**
 * Geçiş uyumluluğu: önceki sürümden WorkManager veritabanında kalmış işler
 * yeni zamanlayıcı tarafından iptal edilene kadar güvenli biçimde tamamlanır.
 */
@Deprecated("Eski zamanlanmış işleri karşılamak için geçici uyumluluk sınıfı.")
class HayalReleaseWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = Result.success()
}

/**
 * Önceki sürümde açık kalmış PackageInstaller oturumlarının callback hedefi.
 * Yeni alıcıya aktarır; eski güncelleme motorunu yeniden çalıştırmaz.
 */
@Deprecated("Eski kurulum oturumları için geçici uyumluluk alıcısı.")
class HayalInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        val forwarded = Intent(intent)
            .setClass(context, HayalUpdateInstallReceiver::class.java)
            .setAction(HayalUpdateInstallReceiver.ACTION_INSTALL_STATUS)
        HayalUpdateInstallReceiver().onReceive(context, forwarded)
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "com.hayalos.launcher.UPDATE_INSTALL_STATUS"
    }
}
