package com.hayalos.launcher

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL

private val Context.hayalDataStore by preferencesDataStore(
    name = "hayalos_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    produceMigrations = { context ->
        fun migration(name: String, excluded: Set<String> = emptySet()) =
            SharedPreferencesMigration(
                context,
                name,
                context.getSharedPreferences(name, Context.MODE_PRIVATE).all.keys - excluded
            )
        val mainPrefs = context.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE)
        val storeKeys = mainPrefs.all.keys.filter { key ->
            key in setOf("fav", "hidden", "dock", "app_widgets") ||
                key.startsWith("cnt.") || key.startsWith("last.") || key.startsWith("name.")
        }.toSet()
        listOf(
            migration("hayalos_v2", storeKeys),
            migration("hayalos_advanced", setOf("pin_hash", "pin_salt", "wallpaper_uri")),
            migration("hayalos_widget_layout", emptySet())
        )
    }
)

enum class DockOrientation { HORIZONTAL, VERTICAL }

class HayalSettingsRepository(private val context: Context) {
    private fun orientationKey(themeId: String) = stringPreferencesKey("dock_orientation_$themeId")
    private val legacyOrientationKey = stringPreferencesKey("dock_orientation")
    private val perThemeKey = booleanPreferencesKey("theme_independent_layouts")
    fun dockOrientation(themeId: String): Flow<DockOrientation> = context.hayalDataStore.data.map {
        runCatching { DockOrientation.valueOf(it[orientationKey(themeId)] ?: it[legacyOrientationKey] ?: "HORIZONTAL") }.getOrDefault(DockOrientation.HORIZONTAL)
    }
    val independentLayouts: Flow<Boolean> = context.hayalDataStore.data.map { it[perThemeKey] ?: true }
    suspend fun setDockOrientation(themeId: String, value: DockOrientation) {
        context.hayalDataStore.edit { it[orientationKey(themeId)] = value.name }
    }
    suspend fun setIndependentLayouts(value: Boolean) {
        context.hayalDataStore.edit { it[perThemeKey] = value }
    }

    fun configValues(): Flow<Map<String, Any>> = context.hayalDataStore.data.map { prefs ->
        prefs.asMap().entries.associate { it.key.name to it.value }
    }

    suspend fun setConfigValue(key: String, value: Any, scopedKey: String? = null) {
        context.hayalDataStore.edit { prefs ->
            putConfigValue(prefs, key, value)
            if (scopedKey != null) putConfigValue(prefs, scopedKey, value)
        }
    }

    suspend fun removeConfigValues(keys: Set<String>) {
        context.hayalDataStore.edit { prefs ->
            prefs.asMap().keys.filter { it.name in keys }.forEach { prefs.remove(it) }
        }
    }

    suspend fun setWidgetLayout(themeId: String, order: String, sizes: Map<String, Int>) {
        context.hayalDataStore.edit { prefs ->
            prefs[stringPreferencesKey("widget_order_$themeId")] = order
            sizes.forEach { (key, size) -> prefs[intPreferencesKey("widget_size_${themeId}_$key")] = size.coerceIn(1, 2) }
        }
    }

    private fun putConfigValue(prefs: androidx.datastore.preferences.core.MutablePreferences, key: String, value: Any) {
        when (value) {
            is Boolean -> prefs[booleanPreferencesKey(key)] = value
            is Int -> prefs[intPreferencesKey(key)] = value
            is Long -> prefs[longPreferencesKey(key)] = value
            is Float -> prefs[floatPreferencesKey(key)] = value
            is String -> prefs[stringPreferencesKey(key)] = value
            is Set<*> -> prefs[stringSetPreferencesKey(key)] = value.filterIsInstance<String>().toSet()
        }
    }

    suspend fun restoreConfigValues(values: Map<String, Any>) {
        context.hayalDataStore.edit { prefs ->
            val existing = prefs.asMap().keys.filter { key ->
                key.name in setOf(
                    "palette", "bg", "sort",
                    "anim", "boot", "clock24", "showDate", "showStats", "favFirst", "theme",
                    "city", "glass", "focusGrow", "bigText", "note", "brand_name", "brand_mark",
                    "brand_tagline", "lite", "feedRefreshMinutes", "profile", "boot_sound",
                    "sound_profile", "dock_rows", "remote_profile", "child_allowed",
                    "dock_orientation", "theme_independent_layouts"
                ) || key.name.startsWith("module.") || key.name.startsWith("w") || key.name.startsWith("theme.") ||
                    key.name.startsWith("module.") || key.name.startsWith("remote_") || key.name.startsWith("dock_rows.") ||
                    key.name.startsWith("dock_orientation_") || key.name.startsWith("order.") ||
                    key.name.startsWith("visible.") || key.name.startsWith("size.") ||
                    key.name.startsWith("width.") || key.name.startsWith("height.") ||
                    key.name.startsWith("accent.") || key.name.startsWith("shape.") ||
                    key.name.startsWith("surfaceAlpha.") || key.name.startsWith("surfaceEnabled.")
            }
            existing.forEach { prefs.remove(it) }
            values.forEach { (key, value) -> putConfigValue(prefs, key, value) }
        }
    }

    suspend fun resetConfig() {
        context.hayalDataStore.edit { prefs ->
            val remove = prefs.asMap().keys.filter { key ->
                key.name in setOf(
                    "palette", "bg", "sort", "anim", "boot", "clock24", "showDate", "showStats",
                    "favFirst", "theme", "city", "glass", "focusGrow", "bigText", "note",
                    "brand_name", "brand_mark", "brand_tagline", "lite", "feedRefreshMinutes",
                    "dock_orientation", "theme_independent_layouts"
                ) || key.name.startsWith("module.") || key.name.startsWith("w") || key.name.startsWith("theme.") ||
                    key.name.startsWith("dock_orientation_")
            }
            remove.forEach { prefs.remove(it) }
        }
    }
}


@Entity(tableName = "app_usage")
data class AppUsageEntity(
    @PrimaryKey val packageName: String,
    val launchCount: Int = 0,
    val lastLaunched: Long = 0L,
    val customName: String = "",
    val favorite: Boolean = false,
    val hidden: Boolean = false,
    val dockPosition: Int = -1
)

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage")
    suspend fun all(): List<AppUsageEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppUsageEntity>)
    @Query("DELETE FROM app_usage")
    suspend fun clear()
}

@Entity(tableName = "feed_cache")
data class FeedCacheEntity(
    @PrimaryKey val cacheKey: String,
    val title: String,
    val subtitle: String,
    val payload: String,
    val fetchedAt: Long
)

@Dao
interface FeedCacheDao {
    @Query("SELECT * FROM feed_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun get(key: String): FeedCacheEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: FeedCacheEntity)
    @Query("DELETE FROM feed_cache WHERE fetchedAt < :before")
    suspend fun prune(before: Long)
}

@Database(entities = [FeedCacheEntity::class, AppUsageEntity::class], version = 1, exportSchema = false)
abstract class HayalDatabase : RoomDatabase() {
    abstract fun feedCache(): FeedCacheDao
    abstract fun appUsage(): AppUsageDao
    companion object {
        @Volatile private var instance: HayalDatabase? = null
        fun get(context: Context): HayalDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, HayalDatabase::class.java, "hayalos.db")
                .fallbackToDestructiveMigration()
                .build().also { instance = it }
        }
    }
}

data class FeedItem(val title: String, val detail: String, val link: String = "", val imageUrl: String = "")
data class FeedSnapshot(val items: List<FeedItem> = emptyList(), val updatedAt: Long = 0L, val error: String? = null)

class HayalFeedRepository(context: Context) {
    private val dao = HayalDatabase.get(context).feedCache()
    private val feedPrefs = context.getSharedPreferences("hayalos_feed_sources", Context.MODE_PRIVATE)
    private fun configuredSources(key: String): List<String> =
        (feedPrefs.getString(key, "") ?: "").lines().map { it.trim() }.filter { it.startsWith("https://") || it.startsWith("http://") }.distinct().take(10)

    private fun uniqueFeedItems(items: List<FeedItem>): List<FeedItem> =
        items.distinctBy { item ->
            item.title.trim().lowercase(java.util.Locale("tr"))
                .replace(Regex("[^\\p{L}\\p{N}]"), "")
                .ifBlank { item.link.substringBefore("?").trimEnd('/').lowercase(java.util.Locale.ROOT) }
        }

    suspend fun news(refreshMinutes: Int = 1): FeedSnapshot = cached("rss_tr", refreshMinutes) {
        // Public publisher RSS feeds; sources with restrictive photo reuse terms are intentionally excluded.
        val defaults = listOf(
            "https://www.trthaber.com/sondakika_articles.rss",
            "https://www.trthaber.com/manset_articles.rss",
            "https://www.trthaber.com/gundem_articles.rss",
            "https://www.ntv.com.tr/son-dakika.rss",
            "https://www.haberturk.com/rss/manset.xml",
            "https://www.sozcu.com.tr/feeds-haberler"
        )
        val feeds = configuredSources("news").ifEmpty { defaults }
        val combined = mutableListOf<FeedItem>()
        feeds.forEach { feedUrl ->
            runCatching { parseRss(request(feedUrl)) }.getOrNull()?.let { items ->
                val sourceName = runCatching { java.net.URL(feedUrl).host.removePrefix("www.") }.getOrDefault("Haber kaynağı")
                combined.addAll(items.map { item ->
                    item.copy(detail = listOf(sourceName, item.detail).filter { it.isNotBlank() }.joinToString(" • ").take(180))
                })
            }
        }
        uniqueFeedItems(combined).take(20)
    }

    suspend fun sports(refreshMinutes: Int = 5): FeedSnapshot = cached("sports", refreshMinutes) {
        val custom = configuredSources("sports")
        if (custom.isNotEmpty()) {
            val items = mutableListOf<FeedItem>()
            custom.forEach { source -> runCatching { parseRss(request(source)) }.getOrNull()?.let { items.addAll(it) } }
            return@cached uniqueFeedItems(items).take(24)
        }
        val leagues = listOf("tur.1", "eng.1", "uefa.champions")
        val matches = mutableListOf<FeedItem>()
        leagues.forEach { league ->
            runCatching {
                val json = JSONObject(request("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard"))
                val events = json.optJSONArray("events") ?: return@runCatching
                for (i in 0 until events.length()) {
                    val event = events.optJSONObject(i) ?: continue
                    val comp = event.optJSONArray("competitions")?.optJSONObject(0)
                    val competitors = comp?.optJSONArray("competitors")
                    val names = if (competitors != null) (0 until competitors.length()).mapNotNull { competitors.optJSONObject(it)?.optJSONObject("team")?.optString("displayName") } else emptyList()
                    val scores = if (competitors != null) (0 until competitors.length()).mapNotNull { competitors.optJSONObject(it)?.optString("score") } else emptyList()
                    val status = comp?.optJSONObject("status")?.optJSONObject("type")?.optString("shortDetail").orEmpty()
                    val scoreText = names.zip(scores).joinToString("  •  ") { it.first + " " + it.second }
                    val detail = when {
                        scoreText.isNotBlank() -> scoreText + if (status.isNotBlank()) "  •  $status" else ""
                        status.isNotBlank() -> status
                        else -> event.optString("status", "Fikstür")
                    }
                    val logo = competitors?.optJSONObject(0)?.optJSONObject("team")?.optString("logo", "").orEmpty()
                    val link = event.optJSONArray("links")?.optJSONObject(0)?.optString("href", "").orEmpty()
                    matches += FeedItem(event.optString("name", "Maç"), detail, link, logo)
                }
            }
        }
        uniqueFeedItems(matches).take(24)
    }

    suspend fun exchange(refreshMinutes: Int = 5): FeedSnapshot = cached("fx_try", refreshMinutes) {
        val primaryRates = runCatching {
            JSONObject(request("https://api.frankfurter.dev/v1/latest?base=TRY&symbols=USD,EUR,GBP"))
                .optJSONObject("rates")
        }.getOrNull()
        val rates = primaryRates ?: runCatching {
            val usdRates = JSONObject(request("https://open.er-api.com/v6/latest/USD"))
                .optJSONObject("rates") ?: JSONObject()
            val usdTry = usdRates.optDouble("TRY", 0.0)
            if (usdTry <= 0.0) JSONObject() else JSONObject().apply {
                put("USD", 1.0 / usdTry)
                listOf("EUR", "GBP").forEach { code ->
                    val perUsd = usdRates.optDouble(code, 0.0)
                    if (perUsd > 0.0) put(code, perUsd / usdTry)
                }
            }
        }.getOrDefault(JSONObject())
        val usdTry = rates.optDouble("USD", 0.0).takeIf { it > 0.0 }?.let { 1.0 / it }
        val forexItems = listOf(
            "USD" to "Dolar",
            "EUR" to "Euro",
            "GBP" to "Sterlin"
        ).mapNotNull { (code, title) ->
            val foreignPerTry = rates.optDouble(code, 0.0)
            if (foreignPerTry <= 0.0) null else {
                val tryPerForeign = 1.0 / foreignPerTry
                FeedItem(title, String.format(java.util.Locale("tr", "TR"), "%.4f TL", tryPerForeign), "https://frankfurter.dev/")
            }
        }
        val goldTryPerGram = runCatching {
            val priceUsdPerOunce = JSONObject(request("https://api.gold-api.com/price/XAU", timeoutMs = 3000))
                .optDouble("price", Double.NaN)
            if (priceUsdPerOunce.isFinite() && priceUsdPerOunce > 0.0 && usdTry != null) {
                priceUsdPerOunce * usdTry / 31.1034768
            } else null
        }.getOrNull()
        val bitcoinTry = runCatching {
            val priceUsd = JSONObject(request("https://api.gold-api.com/price/BTC", timeoutMs = 4000))
                .optDouble("price", Double.NaN)
            if (priceUsd.isFinite() && priceUsd > 0.0 && usdTry != null) priceUsd * usdTry else null
        }.getOrNull()
        val ethereumTry = runCatching {
            val priceUsd = JSONObject(request("https://api.gold-api.com/price/ETH", timeoutMs = 4000))
                .optDouble("price", Double.NaN)
            if (priceUsd.isFinite() && priceUsd > 0.0 && usdTry != null) priceUsd * usdTry else null
        }.getOrNull()
        val bist100 = runCatching {
            val chart = JSONObject(request(
                "https://query1.finance.yahoo.com/v8/finance/chart/%5EXU100?range=1d&interval=1d",
                timeoutMs = 4000
            )).optJSONObject("chart")
            val quote = chart?.optJSONArray("result")?.optJSONObject(0) ?: JSONObject()
            val meta = quote.optJSONObject("meta") ?: JSONObject()
            val price = meta.optDouble("regularMarketPrice", Double.NaN)
            val previous = meta.optDouble("chartPreviousClose",
                meta.optDouble("previousClose", Double.NaN))
            if (price.isFinite() && price > 0.0) {
                val change = if (previous.isFinite() && previous > 0.0)
                    " (%+.2f%%)".format(java.util.Locale.US, (price - previous) / previous * 100.0)
                else ""
                String.format(java.util.Locale("tr", "TR"), "%,.2f", price) + change
            } else null
        }.getOrNull()
        buildList {
            addAll(forexItems)
            goldTryPerGram?.let {
                add(FeedItem("Altın", String.format(java.util.Locale("tr", "TR"), "%.2f TL / gr", it), "https://www.gold-api.com/"))
            }
            bitcoinTry?.let {
                add(FeedItem("Bitcoin", String.format(java.util.Locale("tr", "TR"), "%,.0f TL", it), "https://www.gold-api.com/"))
            }
            ethereumTry?.let {
                add(FeedItem("Ethereum", String.format(java.util.Locale("tr", "TR"), "%,.0f TL", it), "https://www.gold-api.com/"))
            }
            bist100?.let {
                add(FeedItem("Borsa İstanbul 100", it + " puan", "https://www.borsaistanbul.com/"))
            }
        }
    }

    private suspend fun cached(key: String, refreshMinutes: Int = 5, loader: suspend () -> List<FeedItem>): FeedSnapshot {
        val now = System.currentTimeMillis()
        return try {
            val old = dao.get(key)
            val previous = old?.let { decode(it.payload) }.orEmpty()
            if (old != null && previous.isNotEmpty() &&
                now - old.fetchedAt < refreshMinutes.coerceIn(1, 60) * 60_000L
            ) {
                FeedSnapshot(previous, old.fetchedAt)
            } else {
                val items = loader()
                if (items.isEmpty()) {
                    if (previous.isNotEmpty()) {
                        return FeedSnapshot(previous, old?.fetchedAt ?: now, "Güncelleme alınamadı • kayıtlı içerik gösteriliyor")
                    }
                    // Boş yanıtı başarılı önbellek sayma; sonraki yenilemede yeniden dene.
                    return FeedSnapshot(error = "Veri şu anda alınamadı; yeniden denenecek.")
                }
                dao.put(FeedCacheEntity(key, key, "", encode(items), now))
                dao.prune(now - 30L * 24 * 60 * 60 * 1000)
                FeedSnapshot(items, now)
            }
        } catch (e: Exception) {
            val old = runCatching { dao.get(key) }.getOrNull()
            if (old != null) FeedSnapshot(decode(old.payload), old.fetchedAt, "Çevrimdışı • önbellek")
            else FeedSnapshot(error = e.message ?: "Veri alınamadı")
        }
    }

    private fun encode(items: List<FeedItem>) = org.json.JSONArray().also { a ->
        items.forEach { a.put(JSONObject().put("title", it.title).put("detail", it.detail).put("link", it.link).put("image", it.imageUrl)) }
    }.toString()

    private fun decode(payload: String): List<FeedItem> {
        val a = org.json.JSONArray(payload)
        return (0 until a.length()).map { i -> a.getJSONObject(i).let { FeedItem(it.optString("title"), it.optString("detail"), it.optString("link"), it.optString("image")) } }
    }

    private fun request(url: String, timeoutMs: Int = 8000): String {
        require(url.startsWith("https://", ignoreCase = true)) { "Yalnızca güvenli HTTPS veri kaynakları desteklenir." }
        val timeout = timeoutMs.coerceIn(1000, 15000)
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeout
            readTimeout = timeout
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HayalOS/4.3")
            setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/json, application/xml, text/xml")
            setRequestProperty("Accept-Encoding", "identity")
        }
        return try {
            val code = c.responseCode
            require(code in 200..299) { "Veri kaynağı HTTP $code yanıtı verdi." }
            val declared = c.contentLengthLong
            require(declared <= 2L * 1024 * 1024) { "Veri kaynağı yanıtı 2 MB sınırını aşıyor." }
            val output = java.io.ByteArrayOutputStream()
            c.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 2 * 1024 * 1024) { "Veri kaynağı yanıtı 2 MB sınırını aşıyor." }
                    output.write(buffer, 0, count)
                }
            }
            output.toString(Charsets.UTF_8.name())
        } finally {
            c.disconnect()
        }
    }

    private fun parseRss(xml: String): List<FeedItem> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(xml.reader())
        val out = mutableListOf<FeedItem>()
        var title = ""; var link = ""; var description = ""; var image = ""; var tag = ""
        while (parser.eventType != XmlPullParser.END_DOCUMENT && out.size < 20) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name
                    if (tag.endsWith("thumbnail", true) || tag == "enclosure" || tag.endsWith("content", true)) {
                        val candidate = parser.getAttributeValue(null, "url")
                            ?: parser.getAttributeValue(null, "href")
                            ?: parser.getAttributeValue("http://search.yahoo.com/mrss/", "url")
                        if (!candidate.isNullOrBlank() && image.isBlank()) image = candidate
                    }
                }
                XmlPullParser.TEXT -> when (tag) {
                    "title" -> title += parser.text
                    "link" -> link += parser.text
                    "description" -> description += parser.text
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    if (title.isNotBlank()) { val htmlImage = Regex("""<img[^>]+src=["']([^"']+)""", RegexOption.IGNORE_CASE).find(description)?.groupValues?.getOrNull(1); out += FeedItem(title.trim(), description.replace(Regex("<[^>]*>"), "").take(180), link.trim(), image.ifBlank { htmlImage ?: "" }) }
                    title = ""; link = ""; description = ""; image = ""
                }
            }
            parser.next()
        }
        return out
    }
}
