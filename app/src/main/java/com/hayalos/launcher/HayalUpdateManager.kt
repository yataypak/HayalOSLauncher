package com.hayalos.launcher

import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.provider.MediaStore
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
import java.util.concurrent.TimeUnit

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

internal data class HayalUpdateCheck(
    val release: HayalUpdateRelease?,
    val message: String,
    val fromCache: Boolean = false,
    val failed: Boolean = false
)

internal object HayalUpdateManager {
    private const val PREFS = "hayalos_update"
    private const val API_URL = "https://api.github.com/repos/yataypak/HayalOSLauncher/releases?per_page=100"
    private const val MAX_APK_BYTES = 350L * 1024L * 1024L
    private const val MAX_CATALOG_BYTES = 8 * 1024 * 1024
    private const val WORK_NAME = "hayalos_update_check_v2"
    private const val STARTUP_WORK_NAME = "hayalos_update_startup_v2"
    private const val LEGACY_WORK_NAME = "hayalos_github_release_watch"
    private const val LEGACY_STARTUP_WORK_NAME = "hayalos_github_release_watch_startup"
    private const val NOTIFICATION_CHANNEL = "hayalos_updates_v2"
    private const val INSTALL_NOTIFICATION_CHANNEL = "hayalos_install_v2"
    private val installMutex = Mutex()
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

    suspend fun checkForUpdate(context: Context): HayalUpdateCheck = withContext(Dispatchers.IO) {
        try {
            val (catalog, fromCache) = requestCatalog(context)
            val debugChannel = BuildConfig.DEBUG || context.packageName.endsWith(".debug")
            val channel = if (debugChannel) "debug" else "ci"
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
                        sha256 = digest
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

    private fun requestCatalog(context: Context): Pair<JSONArray, Boolean> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString("v2_release_catalog", null)
        val savedAt = prefs.getLong("v2_release_catalog_saved_at", 0L)
        var connection: HttpURLConnection? = null
        try {
            val active = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 18000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "HayalOS-Updater/2")
                setRequestProperty("Cache-Control", "no-cache")
                prefs.getString("v2_release_catalog_etag", null)?.takeIf { it.isNotBlank() }?.let {
                    setRequestProperty("If-None-Match", it)
                }
            }
            connection = active
            when (val code = active.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    require(!cached.isNullOrBlank()) { "GitHub önbelleği doğruladı ancak cihazda kayıtlı katalog bulunamadı. Yeniden kontrol et." }
                    return JSONArray(cached) to true
                }
                HttpURLConnection.HTTP_OK -> {
                    val body = active.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    require(body.length in 2..MAX_CATALOG_BYTES) { "GitHub yayın kataloğu boş veya beklenenden büyük." }
                    val parsed = JSONArray(body)
                    prefs.edit()
                        .putString("v2_release_catalog", body)
                        .putString("v2_release_catalog_etag", active.getHeaderField("ETag").orEmpty())
                        .putLong("v2_release_catalog_saved_at", System.currentTimeMillis())
                        .apply()
                    return parsed to false
                }
                403, 429 -> {
                    if (isFreshCache(cached, savedAt)) return JSONArray(cached!!) to true
                    throw IllegalStateException("GitHub geçici istek sınırına ulaşıldı. Bir süre sonra yeniden dene.")
                }
                else -> {
                    if (isFreshCache(cached, savedAt)) return JSONArray(cached!!) to true
                    throw IllegalStateException("GitHub yanıt vermedi (HTTP $code).")
                }
            }
        } catch (error: Exception) {
            if (error is IllegalStateException && error.message?.contains("önbelleği doğruladı") == true) throw error
            if (isFreshCache(cached, savedAt)) return JSONArray(cached!!) to true
            throw error
        } finally {
            connection?.disconnect()
        }
    }

    private fun isFreshCache(cached: String?, savedAt: Long): Boolean =
        !cached.isNullOrBlank() && savedAt > 0L &&
            System.currentTimeMillis() - savedAt <= 7L * 24L * 60L * 60L * 1000L

    private fun isTrustedAsset(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host.equals("github.com", true) &&
            uri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/download/")
    }

    private fun isTrustedReleasePage(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return uri.scheme == "https" && uri.host.equals("github.com", true) &&
            uri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/tag/")
    }

    suspend fun downloadApkToDownloads(
        context: Context,
        release: HayalUpdateRelease,
        onProgress: (Int) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        require(isTrustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
        require(release.apkSize in 1L..MAX_APK_BYTES) { "Yayın APK boyutu geçersiz." }
        require(release.sha256.matches(Regex("[a-f0-9]{64}"))) { "APK doğrulama bilgisi eksik." }
        val fileName = "HayalOS-${release.tag}.apk".replace(Regex("[^A-Za-z0-9._-]"), "_")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "HayalOS"
            ).apply {
                if (!exists()) require(mkdirs()) { "İndirilenler/HayalOS klasörü oluşturulamadı." }
                require(isDirectory && canWrite()) { "İndirilenler klasörüne yazma izni yok." }
            }
            val targetFile = File(targetDir, fileName)
            val tempFile = File(targetDir, "$fileName.part")
            try {
                downloadToFile(release, tempFile, onProgress)
                require(tempFile.length() == release.apkSize && sha256(tempFile).equals(release.sha256, true)) {
                    "İndirilen APK doğrulanamadı; dosya kaydedilmedi."
                }
                if (targetFile.exists()) require(targetFile.delete()) { "Önceki APK dosyası değiştirilemedi." }
                require(tempFile.renameTo(targetFile)) { "Doğrulanmış APK İndirilenler klasörüne taşınamadı." }
                android.media.MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    arrayOf("application/vnd.android.package-archive"),
                    null
                )
                onProgress(100)
                return@withContext "Doğrulanmış APK İndirilenler/HayalOS klasörüne kaydedildi."
            } finally {
                tempFile.delete()
            }
        }

        val cacheDir = File(context.cacheDir, "hayalos-downloads").apply {
            if (!exists()) require(mkdirs()) { "İndirme önbelleği oluşturulamadı." }
        }
        val tempFile = File(cacheDir, "$fileName.part")
        try {
            downloadToFile(release, tempFile, onProgress)
            require(tempFile.length() == release.apkSize && sha256(tempFile).equals(release.sha256, true)) {
                "İndirilen APK doğrulanamadı; Dosyalar'a kaydedilmedi."
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HayalOS")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("İndirilenler klasöründe dosya oluşturulamadı.")
            try {
                resolver.openOutputStream(uri, "w")?.use { output ->
                    FileInputStream(tempFile).use { input -> input.copyTo(output, 64 * 1024) }
                } ?: throw IllegalStateException("İndirilenler dosyası yazılamadı.")
                val published = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                require(resolver.update(uri, published, null, null) == 1) {
                    "APK İndirilenler klasöründe yayımlanamadı."
                }
            } catch (error: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw error
            }
            onProgress(100)
            tempFile.delete()
            "Doğrulanmış APK İndirilenler/HayalOS klasörüne kaydedildi."
        } finally {
            tempFile.delete()
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        release: HayalUpdateRelease,
        onProgress: (Int) -> Unit
    ): String = installMutex.withLock {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            var sessionId = -1
            try {
                require(isTrustedAsset(release.apkUrl)) { "Güvenli APK bağlantısı doğrulanamadı." }
                require(release.apkSize in 1L..MAX_APK_BYTES) { "Yayın APK boyutu geçersiz." }
                require(release.sha256.matches(Regex("[a-f0-9]{64}"))) { "SHA-256 doğrulama bilgisi bulunamadı. Kurulum güvenlik nedeniyle durduruldu." }

                if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                    val message = "APK yükleme izni gerekli. Ayarlar bölümünden HayalOS için izin ver, ardından yeniden dene."
                    saveInstallState(prefs, "permission_required", message)
                    return@withContext message
                }

                val directory = File(context.cacheDir, "hayalos-updates-v2").apply {
                    if (!exists()) require(mkdirs()) { "Güncelleme önbelleği oluşturulamadı." }
                }
                val safeTag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val apkFile = File(directory, "$safeTag.apk")
                val partFile = File(directory, "$safeTag.apk.part")
                val cachedValid = apkFile.isFile && apkFile.length() == release.apkSize &&
                    sha256(apkFile).equals(release.sha256, ignoreCase = true)

                if (!cachedValid) {
                    apkFile.delete()
                    partFile.delete()
                    var lastError: Exception? = null
                    var downloaded = false
                    for (attempt in 1..3) {
                        try {
                            downloadToFile(release, partFile, onProgress)
                            require(partFile.length() == release.apkSize) { "İndirilen APK boyutu yayın bilgisiyle eşleşmiyor." }
                            require(sha256(partFile).equals(release.sha256, ignoreCase = true)) { "APK SHA-256 doğrulaması başarısız. Dosya kurulmayacak." }
                            require(partFile.renameTo(apkFile)) { "Doğrulanan APK kurulum önbelleğine taşınamadı." }
                            downloaded = true
                            break
                        } catch (error: Exception) {
                            lastError = error
                            partFile.delete()
                            if (attempt < 3) delay(1000L * attempt)
                        }
                    }
                    if (!downloaded) throw (lastError ?: IllegalStateException("APK indirilemedi."))
                } else onProgress(82)

                onProgress(86)
                verifyApk(context, apkFile)
                onProgress(92)

                val installer = context.packageManager.packageInstaller
                installer.mySessions.filter { it.appPackageName == context.packageName }
                    .forEach { runCatching { installer.abandonSession(it.sessionId) } }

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
                    // PackageInstaller can launch this explicit Activity as its
                    // user-action callback. This avoids starting the installer UI
                    // from a background BroadcastReceiver on Android TV.
                    val callback = Intent(context, HayalUpdateInstallActivity::class.java)
                        .setAction(HayalUpdateInstallActivity.ACTION_INSTALL_STATUS)
                    val pendingIntent = PendingIntent.getActivity(
                        context, sessionId, callback,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    )
                    saveInstallState(prefs, "submitted", "APK doğrulandı. Android'in güvenli kurulum onayı bekleniyor.")
                    session.commit(pendingIntent.intentSender)
                    onProgress(100)
                    "APK doğrulandı ve Android kurulum sistemine gönderildi."
                }
            } catch (cancel: CancellationException) {
                if (sessionId >= 0) runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
                throw cancel
            } catch (error: Exception) {
                if (sessionId >= 0) runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
                val message = "Güncelleme başarısız: ${error.message ?: "beklenmeyen hata"}"
                saveInstallState(prefs, "failed", message)
                message
            }
        }
    }

    private fun downloadToFile(release: HayalUpdateRelease, destination: File, onProgress: (Int) -> Unit) {
        var connection: HttpURLConnection? = null
        try {
            val active = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 90000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HayalOS-Updater/2")
                setRequestProperty("Accept", "application/vnd.android.package-archive")
                setRequestProperty("Cache-Control", "no-cache")
            }
            connection = active
            require(active.responseCode == HttpURLConnection.HTTP_OK) { "APK sunucusu yanıt vermedi (HTTP ${active.responseCode})." }
            val finalUri = Uri.parse(active.url.toString())
            val allowedHosts = setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
            require(finalUri.scheme == "https" && allowedHosts.any { finalUri.host.equals(it, true) }) {
                "APK indirme güvenli olmayan bir sunucuya yönlendirildi."
            }
            val remoteLength = active.contentLengthLong
            require(remoteLength <= 0L || remoteLength == release.apkSize) { "Sunucudaki APK boyutu yayın bilgisiyle eşleşmiyor." }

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
                        onProgress(((total * 80L) / release.apkSize).toInt().coerceIn(0, 80))
                    }
                }
                output.fd.sync()
            }
            require(total == release.apkSize) { "APK eksik indirildi. Yeniden dene." }
            val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(actual.equals(release.sha256, ignoreCase = true)) { "APK SHA-256 doğrulaması başarısız. Kurulum engellendi." }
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
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val candidate = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalStateException("İndirilen dosya geçerli bir Android APK paketi değil.")
        require(candidate.packageName == context.packageName) { "İndirilen APK başka bir uygulamaya ait." }
        val installed = pm.getPackageInfo(context.packageName, flags)
        val candidateVersion = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
        val installedVersion = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        require(candidateVersion > installedVersion) { "İndirilen sürüm yüklü sürümden yeni değil." }
        val candidateSigners = signerDigests(candidate)
        val installedSigners = signerDigests(installed)
        val multipleSigners = Build.VERSION.SDK_INT >= 28 &&
            (candidate.signingInfo?.hasMultipleSigners() == true || installed.signingInfo?.hasMultipleSigners() == true)
        // Tek imzalı APK'larda Android'in imza rotasyonu geçmişi geçerli bir ortak
        // sertifika içerebilir. Çoklu imza kullanan paketlerde ise tam küme eşleşmesi gerekir.
        val signerCompatible = if (Build.VERSION.SDK_INT >= 28 && !multipleSigners) {
            candidateSigners.intersect(installedSigners).isNotEmpty()
        } else {
            candidateSigners == installedSigners
        }
        if (candidateSigners.isEmpty() || installedSigners.isEmpty() || !signerCompatible) {
            val installedFingerprint = installedSigners.sorted().joinToString(", ").ifBlank { "okunamadı" }
            val candidateFingerprint = candidateSigners.sorted().joinToString(", ").ifBlank { "okunamadı" }
            throw IllegalStateException(
                "APK imzası kurulu HayalOS ile güvenilir biçimde eşleşmiyor. " +
                    "Kurulu imza SHA-256: $installedFingerprint. " +
                    "İndirilen APK SHA-256: $candidateFingerprint. Kurulum engellendi."
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else info.signatures ?: return emptySet()
        return signatures.map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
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
        if (intent.action != ACTION_INSTALL_STATUS) return
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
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
                confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                save(prefs, "awaiting_confirmation", "Android kurulum onayı bekleniyor.")
                runCatching { context.startActivity(confirmation) }.onFailure {
                    save(prefs, "confirmation_blocked", "Android kurulum ekranı açılamadı. Bildirimden veya Güncelleme Merkezi'nden devam et.")
                }
                runCatching { HayalUpdateManager.notifyInstallConfirmation(context, confirmation) }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                prefs.edit().remove("install_confirmation_intent").apply()
                save(prefs, "completed", "HayalOS güncellemesi başarıyla kuruldu.")
                runCatching {
                    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    launch?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    if (launch != null) context.startActivity(launch)
                }
            }
            else -> {
                val reason = when (status) {
                    PackageInstaller.STATUS_FAILURE_BLOCKED -> "Android güvenlik politikası kurulumu engelledi."
                    PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulum iptal edildi."
                    PackageInstaller.STATUS_FAILURE_INVALID -> "APK geçersiz veya bozuk."
                    PackageInstaller.STATUS_FAILURE_CONFLICT -> "Paket veya imza çakışması oluştu."
                    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK cihazla veya kurulu sürümle uyumlu değil."
                    PackageInstaller.STATUS_FAILURE_STORAGE -> "Kurulum için yeterli depolama alanı yok."
                    PackageInstaller.STATUS_FAILURE_TIMEOUT -> "Android kurulum işlemi zaman aşımına uğradı."
                    else -> "Android kurulumu başarısız oldu (kod: $status)."
                }
                prefs.edit().remove("install_confirmation_intent").apply()
                save(prefs, "failed", reason + if (detail.isNotBlank()) " Ayrıntı: $detail" else "")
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
