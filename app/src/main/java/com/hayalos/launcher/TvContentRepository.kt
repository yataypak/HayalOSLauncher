package com.hayalos.launcher

import android.content.Context
import android.media.tv.TvContract
import android.content.pm.PackageManager

data class TvContentItem(
    val id: String,
    val packageName: String,
    val title: String,
    val description: String,
    val posterUri: String,
    val intentUri: String,
    val lastEngagement: Long,
    val watchNext: Boolean
)

/**
 * Reads only content which installed TV apps explicitly publish to Android's TV Provider.
 * READ_TV_LISTINGS exposes searchable preview rows and watch-next rows without privileged access.
 */
object TvContentRepository {
    fun readPublishedPrograms(context: Context): List<TvContentItem> {
        if (context.checkSelfPermission("android.permission.READ_TV_LISTINGS") != PackageManager.PERMISSION_GRANTED) return emptyList()
        val resolver = context.contentResolver
        val found = LinkedHashMap<String, TvContentItem>()
        readTable(resolver, TvContract.WatchNextPrograms.CONTENT_URI, true, found)
        readTable(resolver, TvContract.PreviewPrograms.CONTENT_URI, false, found)
        return found.values
            .filter { it.title.isNotBlank() && it.intentUri.isNotBlank() }
            .sortedWith(compareByDescending<TvContentItem> { it.watchNext }.thenByDescending { it.lastEngagement })
            .take(120)
    }

    private fun readTable(
        resolver: android.content.ContentResolver,
        uri: android.net.Uri,
        watchNext: Boolean,
        output: LinkedHashMap<String, TvContentItem>
    ) {
        try {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val idIndex = cursor.getColumnIndex("_id")
                val packageIndex = cursor.getColumnIndex("package_name")
                val titleIndex = cursor.getColumnIndex("title")
                val descriptionIndex = cursor.getColumnIndex("description")
                val posterIndex = cursor.getColumnIndex("poster_art_uri")
                val thumbnailIndex = cursor.getColumnIndex("thumbnail_uri")
                val intentIndex = cursor.getColumnIndex("intent_uri")
                val engagementIndex = cursor.getColumnIndex("last_engagement_time_utc_millis")
                while (cursor.moveToNext()) {
                    val pkg = if (packageIndex >= 0) cursor.getString(packageIndex).orEmpty() else ""
                    val title = if (titleIndex >= 0) cursor.getString(titleIndex).orEmpty() else ""
                    val intent = if (intentIndex >= 0) cursor.getString(intentIndex).orEmpty() else ""
                    if (title.isBlank() || intent.isBlank()) continue
                    val id = if (idIndex >= 0) cursor.getString(idIndex).orEmpty() else ""
                    val description = if (descriptionIndex >= 0) cursor.getString(descriptionIndex).orEmpty() else ""
                    val poster = if (posterIndex >= 0) cursor.getString(posterIndex).orEmpty()
                        else if (thumbnailIndex >= 0) cursor.getString(thumbnailIndex).orEmpty() else ""
                    val engagement = if (engagementIndex >= 0 && !cursor.isNull(engagementIndex)) cursor.getLong(engagementIndex) else 0L
                    val key = "$pkg|$title|$intent"
                    val item = TvContentItem("$pkg:$id:$watchNext", pkg, title, description, poster, intent, engagement, watchNext)
                    val old = output[key]
                    if (old == null || (item.posterUri.isNotBlank() && old.posterUri.isBlank()) || (item.watchNext && !old.watchNext)) output[key] = item
                }
            }
        } catch (_: SecurityException) {
            // The device may expose only the caller's own rows until the user grants the permission.
        } catch (_: IllegalArgumentException) {
            // Some vendor TV providers omit one of the optional program columns.
        } catch (_: Exception) {
            // A non-TV Android device may not have the TV Provider installed.
        }
    }
}
