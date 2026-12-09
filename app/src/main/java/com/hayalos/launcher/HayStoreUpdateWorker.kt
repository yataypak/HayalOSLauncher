package com.hayalos.launcher

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** HayStore kataloğunu arka planda denetler ve yeni sürümleri bildirir. */
class HayStoreUpdateWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences("haystore", Context.MODE_PRIVATE)
            val activeSource = prefs.getString("tv_catalog_source", TvStoreSourcePresets.firstOrNull()?.url.orEmpty()).orEmpty()
            val sources = (prefs.getStringSet("tv_catalog_sources", emptySet()).orEmpty() + activeSource)
                .filter { it.startsWith("https://", true) }
                .distinct()
            if (sources.isEmpty()) return Result.success()
            val catalog = sources.flatMap { source ->
                runCatching { TvStoreCatalog.load(applicationContext, source) }.getOrDefault(emptyList())
            }.groupBy { it.packageName.ifBlank { it.id }.lowercase(java.util.Locale.ROOT) }
                .values
                .mapNotNull { candidates ->
                    candidates.maxWithOrNull(
                        compareBy<TvStoreCatalogApp> { it.versionCode }
                            .thenBy { it.releases.size }
                            .thenBy { it.apks.size }
                    )
                }
            if (catalog.isEmpty()) error("HayStore katalog kaynaklarına ulaşılamadı.")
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
