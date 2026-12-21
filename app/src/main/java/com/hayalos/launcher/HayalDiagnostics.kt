package com.hayalos.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-first diagnostics. Nothing is uploaded automatically.
 * Sharing is launched only after the user explicitly enables consent and taps Share.
 */
internal object HayalDiagnostics {
    private const val PREFS = "hayalos_diagnostics"
    private const val CRASH_FILE = "hayalos-last-crash.txt"
    private const val MAX_REPORT_CHARS = 24000

    fun installCrashHandler(context: Context) {
        val app = context.applicationContext
        collectPreviousExitReasons(app)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is HandlerMarker) return
        Thread.setDefaultUncaughtExceptionHandler(HandlerMarker { thread, error ->
            runCatching { recordCrash(app, thread, error) }
            previous?.uncaughtException(thread, error)
        })
    }

    private class HandlerMarker(val action: (Thread, Throwable) -> Unit) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, error: Throwable) = action(thread, error)
    }

    private fun recordCrash(context: Context, thread: Thread, error: Throwable) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        val stack = error.stackTraceToString().take(16000)
        val text = buildString {
            appendLine("HayalOS çökme raporu")
            appendLine("Tarih: $stamp")
            appendLine("Sürüm: ${BuildConfig.VERSION_NAME}")
            appendLine("Android: ${Build.VERSION.SDK_INT}")
            appendLine("Cihaz: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("İş parçacığı: ${thread.name}")
            appendLine("Hata: ${error.javaClass.name}: ${error.message.orEmpty()}")
            appendLine()
            append(stack)
        }
        val reportFile = File(context.filesDir, CRASH_FILE)
        val previous = runCatching { reportFile.takeIf { it.isFile }?.readText().orEmpty() }.getOrDefault("")
        val combined = buildString { appendLine(redactSensitiveDiagnostics(text)); if (previous.isNotBlank()) { appendLine(); appendLine("--- Önceki çökme kayıtları ---"); append(previous) } }
        reportFile.writeText(combined.take(MAX_REPORT_CHARS))
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val timestamps = CrashLoopPolicy.appendTimestamp(prefs.getString("crash_timestamps", "").orEmpty(), now)
        val alreadySafe = prefs.getBoolean("safe_mode_active", false)
        val enterSafeMode = CrashLoopPolicy.canEnterSafeMode(timestamps, now, alreadySafe)
        prefs.edit()
            .putLong("last_crash_at", now)
            .putString("last_crash_type", error.javaClass.simpleName.take(120))
            .putString("crash_timestamps", timestamps.joinToString(","))
            .apply {
                if (enterSafeMode) putBoolean("safe_mode_active", true)
            }
            .apply()
    }

    fun isSafeModeActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("safe_mode_active", false)

    fun exitSafeMode(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("safe_mode_active", false)
            .remove("crash_timestamps")
            .apply()
    }

    fun crashCountInWindow(context: Context): Int {
        val now = System.currentTimeMillis()
        val csv = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("crash_timestamps", "").orEmpty()
        return csv.split(',').mapNotNull { it.trim().toLongOrNull() }.count { now - it in 0L..CrashLoopPolicy.WINDOW_MS }
    }

    /** Başarılı ve çökmesiz açılıştan sonra eski çökme zaman damgalarını temizler; kullanıcı verilerine dokunmaz. */
    fun markCleanStart(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("safe_mode_active", false)) {
            prefs.edit().remove("crash_timestamps").apply()
        }
    }

    /** Güvenli başlangıç modunda sorunlu olabilecek ağır widget'ları geçici olarak devre dışı bırakır. */
    fun isWidgetTempDisabled(context: Context): Boolean = isSafeModeActive(context)

    private fun collectPreviousExitReasons(context: Context) {
        if (Build.VERSION.SDK_INT < 30) return
        runCatching {
            val manager = context.getSystemService(ActivityManager::class.java) ?: return@runCatching
            val entries = manager.getHistoricalProcessExitReasons(context.packageName, 0, 8)
            if (entries.isEmpty()) return@runCatching
            val history = entries.joinToString("\n\n") { entry ->
                val reason = when (entry.reason) {
                    1 -> "Uygulama kendi isteğiyle çıktı"
                    2 -> "Sistem sinyaliyle sonlandırıldı"
                    3 -> "Bellek yetersizliği"
                    4 -> "Java/Kotlin çökmesi"
                    5 -> "Yerel (native) çökme"
                    6 -> "ANR / uygulama yanıt vermedi"
                    7 -> "Başlatma hatası"
                    8 -> "İzin değişikliği"
                    9 -> "Aşırı kaynak kullanımı"
                    10 -> "Kullanıcı isteği"
                    else -> "Diğer sistem çıkışı (kod: ${entry.reason})"
                }
                "Tarih: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(entry.timestamp))}\nTür: $reason\nSüreç: ${entry.processName}\nAçıklama: ${entry.description.orEmpty().take(500)}"
            }
            val realCrashCount = entries.count { CrashLoopPolicy.isRealCrashExitReason(it.reason) }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("last_exit_real_crash_count", realCrashCount)
                .apply()
            File(context.filesDir, "hayalos-exit-history.txt").writeText(history.take(8000))
        }
    }

    fun hasCrashReport(context: Context): Boolean =
        File(context.filesDir, CRASH_FILE).isFile || File(context.filesDir, "hayalos-exit-history.txt").isFile

    fun crashReport(context: Context): String = runCatching {
        val crash = File(context.filesDir, CRASH_FILE).takeIf { it.isFile }?.readText().orEmpty()
        val exits = File(context.filesDir, "hayalos-exit-history.txt").takeIf { it.isFile }?.readText().orEmpty()
        val joined = listOf(crash, exits).filter { it.isNotBlank() }.joinToString("\n\n--- Önceki Android süreç çıkışları ---\n\n")
        redactSensitiveDiagnostics(joined).take(MAX_REPORT_CHARS)
    }.getOrDefault("Henüz çökme raporu bulunmuyor.")

    fun shareConsent(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("share_consent", false)

    fun setShareConsent(context: Context, allowed: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("share_consent", allowed).apply()
    }

    fun createShareIntent(context: Context): Intent {
        check(shareConsent(context)) { "Rapor paylaşım izni verilmedi." }
        val updateHistory = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
            .getString("download_history_json", "[]").orEmpty()
        val network = readNetworkSnapshot(context)
        val audio = readAudioCapabilities(context)
        val display = readDisplayCapabilities(context)
        val inputs = readConnectedInputDevices()
        val systemSummary = buildString {
            appendLine("HayalOS anonim sistem özeti")
            appendLine("Sürüm: ${BuildConfig.VERSION_NAME} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Cihaz ailesi: ${detectDeviceFamily(context)} • ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Ağ: ${network.transportLabel} • İnternet: ${if (network.hasInternet) "var" else "yok"} • Ölçülü: ${if (network.isMetered) "evet" else "hayır"}")
            appendLine("Ekran: ${display.widthPx}x${display.heightPx} @ ${"%.1f".format(Locale.US, display.refreshRateHz)} Hz • HDR: ${display.hdrLabels.joinToString().ifBlank { "desteklenmiyor" }}")
            appendLine("Ses çıkışları: ${audio.outputLabels.joinToString()} • Surround: ${audio.surroundFormats.joinToString().ifBlank { "yok / bildirilmedi" }}")
            appendLine("Bağlı giriş cihazları: ${inputs.size} (${inputs.take(6).joinToString { it.category }})")
            appendLine("Performans bütçesi: ${HayalImageCache.currentBudget.profile.label} • Coil disk: ${HayalImageCache.diskUsedBytes(context) / 1048576} MB / ${HayalImageCache.currentBudget.coilDiskCacheMb} MB")
            appendLine("Güvenli mod: ${if (isSafeModeActive(context)) "evet" else "hayır"} • Aktif arka plan görevleri: ${HayalBackgroundTasks.activeTasks().joinToString().ifBlank { "yok" }}")
            appendLine("Son odak geçişleri: ${HayalFocusHub.recentTransitions().take(8).joinToString(" -> ").ifBlank { "yok" }}")
        }
        val report = redactSensitiveDiagnostics(
            buildString {
                appendLine(systemSummary)
                appendLine()
                appendLine(crashReport(context))
                appendLine()
                appendLine("Güncelleme geçmişi (yerel kayıt):")
                append(updateHistory.take(4000))
            }
        ).take(MAX_REPORT_CHARS)
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "HayalOS anonim tanılama raporu")
                putExtra(Intent.EXTRA_TEXT, report)
            },
            "Tanılama raporunu paylaş"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
