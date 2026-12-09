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

    private val allowedIntervals = setOf(15, 30, 60, 180, 360, 720, 1440)

    fun checkIntervalMinutes(context: Context): Int {
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val saved = prefs.getInt("check_interval_minutes", 60)
        return if (saved in allowedIntervals) saved else 60
    }

    fun setCheckIntervalMinutes(context: Context, minutes: Int) {
        val safe = if (minutes in allowedIntervals) minutes else 60
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).edit()
            .putInt("check_interval_minutes", safe).apply()
        schedule(context)
    }

    fun wifiOnly(context: Context): Boolean =
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).getBoolean("wifi_only", false)

    fun setWifiOnly(context: Context, enabled: Boolean) {
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).edit().putBoolean("wifi_only", enabled).apply()
        schedule(context)
    }

    fun checkOnStartup(context: Context): Boolean =
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).getBoolean("check_on_startup", true)

    fun setCheckOnStartup(context: Context, enabled: Boolean) {
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).edit().putBoolean("check_on_startup", enabled).apply()
        schedule(context)
    }

    fun notificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).getBoolean("notify_updates", true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE).edit().putBoolean("notify_updates", enabled).apply()
    }

    fun schedule(context: Context) {
        val prefs = context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        val manager = WorkManager.getInstance(context)
        if (!prefs.getBoolean("auto_check", true)) {
            manager.apply { cancelUniqueWork(WORK); cancelUniqueWork("${WORK}_startup") }
            return
        }
        createChannel(context)
        // WorkManager periyodik işlerde en az 15 dakika aralığına izin verir.
        val interval = checkIntervalMinutes(context).toLong()
        val networkType = if (wifiOnly(context)) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder().setRequiredNetworkType(networkType).build()
        val request = PeriodicWorkRequestBuilder<HayalReleaseWorker>(interval, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        if (checkOnStartup(context)) {
            manager.enqueueUniqueWork(
                "${WORK}_startup",
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<HayalReleaseWorker>()
                    .setConstraints(constraints)
                    .build()
            )
        } else {
            manager.cancelUniqueWork("${WORK}_startup")
        }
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
        if (!notificationsEnabled(context)) return false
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
        val app = applicationContext
        val prefs = app.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_check", true)) return@withContext Result.success()
        try {
            val debug = BuildConfig.DEBUG || app.packageName.endsWith(".debug")
            val release = HayalUpdateEngine.findLatest(debug, app) ?: return@withContext Result.success()
            prefs.edit().putLong("last_auto_check", System.currentTimeMillis()).apply()
            val newer = HayalUpdateEngine.compareVersions(release.tag, BuildConfig.VERSION_NAME) > 0
            val notified = prefs.getString("last_notified_tag", "").orEmpty()
            if (newer && release.tag != notified &&
                HayalUpdateNotifier.notifyUpdate(app, release.tag, release.title)) {
                prefs.edit().putString("last_notified_tag", release.tag).apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}