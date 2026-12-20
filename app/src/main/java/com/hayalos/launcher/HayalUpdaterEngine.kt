package com.hayalos.launcher

import android.content.Context
import android.os.Build
import dev.veneranative.updater.InstallResult
import dev.veneranative.updater.Updater
import dev.veneranative.updater.UpdaterConfig
import dev.veneranative.updater.UpdaterStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * HayalOS adapter for the Apache-2.0 github-updater-android engine.
 * Release discovery remains on HayalUpdateManager so debug/stable channels, SHA-256,
 * signing-certificate checks and Turkish release notes keep using HayalOS's release contract.
 * Download and release validation stay in HayalUpdateManager; the updater module performs only
 * the final Android system-installer hand-off through its FileProvider.
 */
internal object HayalUpdaterEngine {
    private val installMutex = Mutex()

    data class Transfer(val tag: String = "", val bytes: Long = 0L, val total: Long = 0L,
                        val bytesPerSecond: Double = 0.0, val phase: String = "")
    private val _transfer = kotlinx.coroutines.flow.MutableStateFlow(Transfer())
    val transfer: kotlinx.coroutines.flow.StateFlow<Transfer> = _transfer

    private class Meter(private val release: HayalUpdateRelease) {
        private var lastTime = android.os.SystemClock.elapsedRealtime()
        private var lastBytes = 0L
        private var speed = 0.0
        private var firstSample = true
        init { _transfer.value = Transfer(release.tag, 0, release.apkSize, 0.0, "İndiriliyor") }
        @Synchronized fun bytes(value: Long) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (firstSample) { firstSample = false; lastBytes = value; lastTime = now; publish(value); return }
            if (value < lastBytes) { lastBytes = value; lastTime = now; speed = 0.0; publish(value); return }
            val elapsed = now - lastTime
            if (elapsed >= 500 || value == release.apkSize) {
                if (elapsed > 0) {
                    val measured = (value - lastBytes) * 1000.0 / elapsed
                    speed = if (speed == 0.0) measured else speed * .60 + measured * .40
                }
                lastBytes = value
                lastTime = now
                publish(value)
            }
        }
        private fun publish(value: Long) {
            _transfer.value = Transfer(release.tag, value.coerceIn(0, release.apkSize), release.apkSize, speed, "İndiriliyor")
        }
        fun phase(label: String) {
            val current = _transfer.value
            _transfer.value = current.copy(phase = label, bytesPerSecond = 0.0,
                bytes = if (label == "Doğrulanıyor" || label == "Kaydediliyor" || label == "Hazır") release.apkSize else current.bytes)
        }
    }

    /** Export uses the same authenticated, resumable downloader as the installer. */
    suspend fun saveVerifiedApk(context: Context, release: HayalUpdateRelease, target: android.net.Uri?, onProgress: (Int) -> Unit): String =
        installMutex.withLock {
            withContext(Dispatchers.IO) {
                val meter = Meter(release)
                var outputUri: android.net.Uri? = target
                var ownsMediaStoreRow = false
                try {
                    require(release.apkSize in 1L..350L * 1024L * 1024L)
                    require(release.sha256.matches(Regex("[a-f0-9]{64}")))
                    val dir = File(context.cacheDir, "hayalos-updates").apply { require(exists() || mkdirs()) }
                    val tag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val apk = File(dir, "$tag.apk")
                    val partial = File(dir, "$tag.apk.part")
                    if (!apk.isFile || apk.length() != release.apkSize || !HayalUpdateManager.sha256(apk).equals(release.sha256, true)) {
                        if (apk.exists()) require(apk.delete())
                        HayalUpdateManager.downloadVerifiedApk(release, partial, meter::bytes, onProgress)
                        require(partial.renameTo(apk)) { "APK dosyası kaydedilemedi." }
                    }
                    meter.phase("Doğrulanıyor")
                    HayalUpdateManager.verifyApk(context, apk)
                    if (outputUri == null) {
                        require(Build.VERSION.SDK_INT >= 29) { "Bu Android sürümünde dosya konumu seçilmelidir." }
                        val values = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "HayalOS-$tag.apk")
                            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                        outputUri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                            ?: error("İndirilenler klasöründe dosya oluşturulamadı.")
                        ownsMediaStoreRow = true
                    }
                    val uri = requireNotNull(outputUri)
                    meter.phase("Kaydediliyor")
                    val copied = context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        apk.inputStream().use { it.copyTo(out, 256 * 1024) }
                    } ?: error("Dosya yazılamadı.")
                    require(copied == release.apkSize) { "Kaydedilen APK boyutu eşleşmiyor." }
                    if (ownsMediaStoreRow && Build.VERSION.SDK_INT >= 29) {
                        context.contentResolver.update(uri, android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                        }, null, null)
                    }
                    meter.phase("Hazır")
                    onProgress(100)
                    HayalUpdateManager.recordHistory(context, release, "completed", "APK doğrulandı ve dosya olarak kaydedildi.", 100)
                    "APK doğrulandı ve kaydedildi."
                } catch (error: Exception) {
                    outputUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                    meter.phase("Başarısız")
                    throw error
                }
            }
        }
    @Volatile private var instance: Updater? = null

    private fun updater(context: Context): Updater {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: Updater.create(
                context.applicationContext,
                UpdaterConfig(
                    owner = "yataypak",
                    repository = "HayalOSLauncher",
                    fileProviderAuthority = "${context.packageName}.updater",
                    scope = "hayalos-${context.packageName.replace('.', '-')}",
                    strings = UpdaterStrings(
                        channelName = "HayalOS güncellemesi",
                        channelDescription = "APK indirme ilerlemesi ve kalan işlem bilgisi",
                        downloadTitle = "HayalOS APK indiriliyor",
                        progressFormat = "İndiriliyor: %d%%"
                    )
                )
            ).also { instance = it }
        }
    }

    fun launchPendingInstall(context: Context): String {
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val message = "APK yükleme izni henüz verilmedi. Ayarlar bölümünden HayalOS için izin ver."
            prefs.edit().putString("install_state", "permission_required").putString("install_message", message).apply()
            return message
        }
        val path = prefs.getString("pending_apk_path", null)
            ?: return "Doğrulanmış APK bulunamadı. Güncellemeyi yeniden indir."
        val apk = File(path)
        if (!apk.isFile) {
            prefs.edit().remove("pending_apk_path").putString("install_state", "failed")
                .putString("install_message", "İndirilen APK dosyası bulunamadı. Güncellemeyi yeniden indir.").apply()
            return "İndirilen APK dosyası bulunamadı. Güncellemeyi yeniden indir."
        }
        return try {
            // Re-validate immediately before every installer hand-off. A cached path alone is never trusted.
            HayalUpdateManager.verifyApk(context, apk)
            when (val result = updater(context).install(apk)) {
                InstallResult.Launched -> {
                    val message = "APK yeniden doğrulandı. Android kurulum ekranı açıldı; güncellemeyi onayla."
                    prefs.edit().putString("install_state", "awaiting_confirmation").putString("install_message", message).apply()
                    message
                }
                is InstallResult.Failure -> {
                    val message = "APK doğrulandı ancak Android kurulum ekranı açılamadı: " + result.message
                    prefs.edit().putString("install_state", "failed").putString("install_message", message).apply()
                    message
                }
            }
        } catch (error: Exception) {
            val message = "Kurulum öncesi APK doğrulaması başarısız: ${error.message ?: error.javaClass.simpleName}"
            prefs.edit().remove("pending_apk_path").putString("install_state", "failed")
                .putString("install_message", message).apply()
            message
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        release: HayalUpdateRelease,
        onProgress: (Int) -> Unit
    ): String = installMutex.withLock {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
            val meter = Meter(release)
            try {
                require(release.apkSize in 1L..350L * 1024L * 1024L) {
                    "Yayın APK boyutu geçersiz."
                }
                require(release.sha256.matches(Regex("[a-f0-9]{64}"))) {
                    "SHA-256 doğrulama bilgisi bulunamadı. Kurulum güvenlik nedeniyle durduruldu."
                }
                val client = updater(context)
                HayalUpdateManager.recordHistory(context, release, "downloading", "APK güvenli indirme motoruyla indiriliyor.", 0)
                HayalUpdateManager.notifyProgress(context, "HayalOS APK indiriliyor", release.tag, 0, true)

                // Download directly to app cache with resumable HTTP Range support.
                // This avoids WorkManager/library scheduling races when the user presses Güncelle.
                val updateDir = File(context.cacheDir, "hayalos-updates").apply {
                    require(exists() || mkdirs()) { "Güncelleme klasörü oluşturulamadı." }
                }
                val safeTag = release.tag.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val partialApk = File(updateDir, "$safeTag.apk.part")
                val apk = File(updateDir, "$safeTag.apk")
                // Hash a previously completed APK only once. The old flow hashed a valid
                // cached APK twice before even reaching installation.
                var apkVerified = false
                if (apk.isFile) {
                    apkVerified = apk.length() == release.apkSize &&
                        HayalUpdateManager.sha256(apk).equals(release.sha256, ignoreCase = true)
                    if (!apkVerified) apk.delete()
                }
                if (apkVerified) {
                    onProgress(80)
                } else {
                    // A previous interrupted attempt may have left a full-length .part.
                    // Validate it once; otherwise discard it because Range cannot resume at EOF.
                    if (partialApk.isFile && partialApk.length() >= release.apkSize) {
                        val completePartIsValid = partialApk.length() == release.apkSize &&
                            HayalUpdateManager.sha256(partialApk).equals(release.sha256, ignoreCase = true)
                        if (completePartIsValid) {
                            require(partialApk.renameTo(apk)) { "Doğrulanmış APK tamamlandı ancak dosya kaydedilemedi." }
                            apkVerified = true
                            onProgress(80)
                        } else {
                            partialApk.delete()
                        }
                    }
                    if (!apkVerified) {
                        // Persist progress/history/notifications at most once per percentage point.
                        // Updating SharedPreferences and notifications for every 64 KB chunk was
                        // adding thousands of unnecessary writes during a large APK transfer.
                        var lastPersistedPercent = -1
                        HayalUpdateManager.downloadVerifiedApk(release, partialApk, meter::bytes) { percent ->
                            if (percent != lastPersistedPercent) {
                                lastPersistedPercent = percent
                                onProgress(percent)
                                HayalUpdateManager.recordHistory(context, release, "downloading", "APK indiriliyor.", percent)
                                HayalUpdateManager.notifyProgress(context, "HayalOS APK indiriliyor", "$percent% • ${release.tag}", percent, true)
                            }
                        }
                        require(partialApk.renameTo(apk)) { "İndirilen APK tamamlandı ancak dosya kaydedilemedi." }
                        // downloadVerifiedApk returns only after checking the complete SHA-256.
                        apkVerified = true
                    }
                }
                require(apk.isFile && apk.length() == release.apkSize) {
                    "İndirilen APK boyutu yayın bilgisiyle eşleşmiyor."
                }
                if (!apkVerified) {
                    require(HayalUpdateManager.sha256(apk).equals(release.sha256, ignoreCase = true)) {
                        "APK SHA-256 doğrulaması başarısız. Dosya kurulmayacak."
                    }
                }
                meter.phase("Doğrulanıyor")
                HayalUpdateManager.verifyApk(context, apk)
                meter.phase("Hazır")
                onProgress(100)

                prefs.edit()
                    .putString("pending_apk_path", apk.absolutePath)
                    .putString("pending_install_tag", release.tag)
                    .remove("install_confirmation_intent")
                    .apply()

                // Unknown-app permission is required for installation, never for downloading.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    val message = "APK indirildi ve doğrulandı. Kurmak için Ayarlar bölümünden HayalOS'a APK yükleme izni ver, ardından Güncelle düğmesine bas."
                    prefs.edit().putString("install_state", "permission_required")
                        .putString("install_message", message).apply()
                    HayalUpdateManager.recordHistory(context, release, "awaiting_confirmation", message, 100)
                    return@withContext message
                }

                when (val result = client.install(apk)) {
                    InstallResult.Launched -> {
                        val message = "APK doğrulandı. Android kurulum ekranında HayalOS güncellemesini onayla."
                        prefs.edit().putString("install_state", "awaiting_confirmation")
                            .putString("install_message", message).apply()
                        HayalUpdateManager.recordHistory(context, release, "awaiting_confirmation", message, 100)
                        HayalUpdateManager.notifyProgress(context, "HayalOS kuruluma hazır", "Android kurulum ekranında onay bekleniyor.", 100, false)
                        message
                    }
                    is InstallResult.Failure -> {
                        // APK is verified already: preserve it so a retry only reopens the installer.
                        val message = "APK doğrulandı ancak Android kurulum ekranı açılamadı: " + result.message + " Güncelle düğmesine tekrar bas."
                        prefs.edit().putString("install_state", "awaiting_confirmation")
                            .putString("install_message", message).apply()
                        HayalUpdateManager.recordHistory(context, release, "awaiting_confirmation", message, 100)
                        message
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                meter.phase("Başarısız")
                val code = HayalUpdateManager.errorCode(error)
                val message = "$code • ${HayalUpdateManager.errorExplanation(code)} ${error.message.orEmpty()}".trim()
                val state = if (code == "UPD-NETWORK" || code == "UPD-TIMEOUT") "paused" else "failed"
                prefs.edit().putString("install_state", state).putString("install_message", message).apply()
                HayalUpdateManager.recordHistory(context, release, state, message)
                HayalUpdateManager.notifyProgress(
                    context,
                    if (state == "paused") "HayalOS indirmesi duraklatıldı" else "HayalOS güncellemesi başarısız",
                    message,
                    0,
                    false
                )
                message
            }
        }
    }
}
