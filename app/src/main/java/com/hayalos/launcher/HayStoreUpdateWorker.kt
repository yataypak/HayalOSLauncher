package com.hayalos.launcher

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** HayStore kataloğunu arka planda denetler ve yeni sürümleri bildirir. */
class HayStoreUpdateWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences("haystore", Context.MODE_PRIVATE)
            val source = prefs.getString("tv_catalog_source", TvStoreSourcePresets.firstOrNull()?.url.orEmpty()).orEmpty()
            if (source.isBlank()) return Result.success()
            val catalog = TvStoreCatalog.load(applicationContext, source)
            val updates = catalog.filter { app ->
                val installed = installedHayStoreVersionCode(applicationContext, app.packageName)
                installed != null && app.versionCode > 0L && app.versionCode > installed
            }
            notifyHayStoreUpdates(applicationContext, updates)
            Result.success()
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
