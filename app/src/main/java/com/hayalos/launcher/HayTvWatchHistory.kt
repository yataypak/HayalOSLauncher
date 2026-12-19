package com.hayalos.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class HayTvWatchedItem(val sourceId: String,val itemId: String,val seriesId: String,val title: String,val subtitle: String,val artwork: String,val kind: String,val positionMs: Long,val durationMs: Long,val watchedAt: Long)

/** Playback metadata only; never persist stream URLs or source credentials here. */
internal object HayTvWatchHistory {
    private const val KEY = "home_watch_history_v1"
    private fun prefs(context: Context) = context.getSharedPreferences("haytv_player",Context.MODE_PRIVATE)
    @Synchronized
    fun read(context: Context): List<HayTvWatchedItem> = runCatching {
        val a = JSONArray(prefs(context).getString(KEY,"[]") ?: "[]")
        (0 until a.length()).mapNotNull { i ->
            val j = a.optJSONObject(i) ?: return@mapNotNull null
            val s = j.optString("source");val id = j.optString("item");val t = j.optString("title")
            if(s.isBlank() || id.isBlank() || t.isBlank()) return@mapNotNull null
            HayTvWatchedItem(s,id,j.optString("series"),t,j.optString("subtitle"),j.optString("art"),j.optString("kind"),j.optLong("position"),j.optLong("duration"),j.optLong("time"))
        }.sortedByDescending { it.watchedAt }
    }.getOrDefault(emptyList())
    private fun write(context: Context, items: List<HayTvWatchedItem>) {
        val a = JSONArray()
        items.take(60).forEach { e -> a.put(JSONObject().put("source",e.sourceId).put("item",e.itemId).put("series",e.seriesId).put("title",e.title).put("subtitle",e.subtitle).put("art",e.artwork).put("kind",e.kind).put("position",e.positionMs).put("duration",e.durationMs).put("time",e.watchedAt)) }
        prefs(context).edit().putString(KEY,a.toString()).apply()
    }
    @Synchronized
    fun record(context: Context,item: IptvEntry,seriesTitle: String?,position: Long,duration: Long) {
        if(item.sourceId.isBlank() || item.id.isBlank() || item.name.isBlank() || item.sourceId in setOf("external-share","haytv-recording") || item.kind !in setOf("movie","episode","live")) return
        val remaining=read(context).filterNot { it.sourceId==item.sourceId && it.itemId==item.id }
        if(item.kind!="live" && duration>0L && position>=duration-minOf(30_000L,duration/20)) {write(context,remaining);return}
        val title=if(item.kind=="episode" && !seriesTitle.isNullOrBlank() && !item.name.contains(seriesTitle,true)) "$seriesTitle • ${item.name}" else item.name
        val row=HayTvWatchedItem(item.sourceId,item.id,item.seriesId,title,item.group,item.logo.takeIf { it.startsWith("https://",true)||it.startsWith("http://",true) }.orEmpty(),item.kind,position.coerceAtLeast(0L),duration.coerceAtLeast(0L),System.currentTimeMillis())
        write(context,listOf(row)+remaining)
    }
    @Synchronized
    fun clear(context: Context) { prefs(context).edit().remove(KEY).apply() }
}
