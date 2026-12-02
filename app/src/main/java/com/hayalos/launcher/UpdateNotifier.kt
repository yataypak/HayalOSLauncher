package com.hayalos.launcher

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

object HayalUpdateNotifier {
    private const val CHANNEL = "hayalos_updates"
    private const val WORK = "hayalos_github_release_watch"

    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_check", true)) {
            WorkManager.getInstance(context).apply { cancelUniqueWork(WORK); cancelUniqueWork("${WORK}_startup") }
            return
        }
        createChannel(context)
        // WorkManager periyodik işlerde en az 15 dakika aralığına izin verir.
        val request = PeriodicWorkRequestBuilder<HayalReleaseWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        val manager = WorkManager.getInstance(context)
        manager.enqueueUniqueWork(
            "${WORK}_startup",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<HayalReleaseWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
        )
        manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun setAutomaticCheck(context: Context, enabled: Boolean) {
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).edit().putBoolean("auto_check", enabled).apply()
        if (enabled) schedule(context) else WorkManager.getInstance(context).apply { cancelUniqueWork(WORK); cancelUniqueWork("${WORK}_startup") }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "HayalOS güncellemeleri", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "GitHub'da yeni HayalOS derlemesi yayımlandığında bildirim verir"
            })
        }
    }

    internal fun notifyUpdate(context: Context, tag: String, title: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        createChannel(context)
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            putExtra("open_update_center", true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        } ?: return false
        val pending = PendingIntent.getActivity(context, 4301, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_hayalos)
            .setContentTitle("Yeni HayalOS güncellemesi")
            .setContentText("$title ($tag) yayımlandı. İstersen şimdi inceleyip güncelleyebilirsin.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title ($tag) GitHub'da yayımlandı. Güncelleme Merkezi'nden yenilikleri inceleyip uygulama içinden güvenli güncellemeyi başlatabilirsin."))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(4301, notification)
        return true
    }
}

class HayalReleaseWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = applicationContext.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val debugBuild = BuildConfig.DEBUG || applicationContext.packageName.endsWith(".debug")
        val baseVersion = BuildConfig.VERSION_NAME.substringBefore("-")
        val expectedPrefix = "v$baseVersion-" + if (debugBuild) "debug." else "ci."
        try {
            var matchingRelease: JSONObject? = null
            // Çok sayıda debug yayını, imzalı CI yayınlarını ilk sayfanın dışına iter.
            for (page in 1..10) {
                var connection: HttpURLConnection? = null
                val releases = try {
                    connection = (URL("https://api.github.com/repos/yataypak/HayalOSLauncher/releases?per_page=100&page=$page").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12000
                        readTimeout = 15000
                        instanceFollowRedirects = true
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "HayalOS-Update-Notifier/2")
                        setRequestProperty("Cache-Control", "no-cache")
                    }
                    if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext Result.retry()
                    JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                } finally {
                    connection?.disconnect()
                }
                if (releases.length() == 0) break
                matchingRelease = (0 until releases.length()).asSequence()
                    .mapNotNull { releases.optJSONObject(it) }
                    .firstOrNull { candidate ->
                        if (candidate.optBoolean("draft", false)) return@firstOrNull false
                        if (!candidate.optString("tag_name").startsWith(expectedPrefix, ignoreCase = true)) return@firstOrNull false
                        val assets = candidate.optJSONArray("assets") ?: return@firstOrNull false
                        (0 until assets.length()).any { index ->
                            val asset = assets.optJSONObject(index) ?: return@any false
                            val name = asset.optString("name")
                            name.endsWith(".apk", true) && name.contains("debug", true) == debugBuild
                        }
                    }
                if (matchingRelease != null) break
            }
            prefs.edit().putLong("last_auto_check", System.currentTimeMillis()).apply()
            val release = matchingRelease ?: return@withContext Result.success()
            val tag = release.optString("tag_name")
            val current = BuildConfig.VERSION_NAME
            val numbers = Regex("[0-9]+")
            fun version(value: String) = numbers.findAll(value).mapNotNull { it.value.toIntOrNull() }.toList()
            val remote = version(tag)
            val installed = version(current)
            var newer = false
            for (i in 0 until maxOf(remote.size, installed.size)) {
                val a = remote.getOrElse(i) { 0 }
                val b = installed.getOrElse(i) { 0 }
                if (a != b) { newer = a > b; break }
            }
            val notified = prefs.getString("last_notified_tag", "") ?: ""
            if (newer && tag != notified) {
                val posted = HayalUpdateNotifier.notifyUpdate(applicationContext, tag, release.optString("name", tag))
                if (posted) prefs.edit().putString("last_notified_tag", tag).apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
