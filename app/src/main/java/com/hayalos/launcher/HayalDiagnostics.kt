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
        val combined = buildString { appendLine(text); if (previous.isNotBlank()) { appendLine(); appendLine("--- Önceki çökme kayıtları ---"); append(previous) } }
        reportFile.writeText(combined.take(MAX_REPORT_CHARS))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("last_crash_at", System.currentTimeMillis())
            .putString("last_crash_type", error.javaClass.simpleName.take(120))
            .apply()
    }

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
            File(context.filesDir, "hayalos-exit-history.txt").writeText(history.take(8000))
        }
    }

    fun hasCrashReport(context: Context): Boolean =
        File(context.filesDir, CRASH_FILE).isFile || File(context.filesDir, "hayalos-exit-history.txt").isFile

    fun crashReport(context: Context): String = runCatching {
        val crash = File(context.filesDir, CRASH_FILE).takeIf { it.isFile }?.readText().orEmpty()
        val exits = File(context.filesDir, "hayalos-exit-history.txt").takeIf { it.isFile }?.readText().orEmpty()
        listOf(crash, exits).filter { it.isNotBlank() }.joinToString("\n\n--- Önceki Android süreç çıkışları ---\n\n").take(MAX_REPORT_CHARS)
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
        val report = buildString {
            appendLine(crashReport(context))
            appendLine()
            appendLine("Güncelleme geçmişi (yerel kayıt):")
            append(updateHistory.take(6000))
        }.take(MAX_REPORT_CHARS)
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "HayalOS tanılama raporu")
                putExtra(Intent.EXTRA_TEXT, report)
            },
            "Tanılama raporunu paylaş"
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
