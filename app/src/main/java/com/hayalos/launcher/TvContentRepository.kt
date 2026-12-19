package com.hayalos.launcher

import android.content.Context
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.tv.TvContract
import android.provider.Settings
import com.hayalos.launcher.service.HayalNotificationListener
import org.json.JSONArray
import org.json.JSONObject

data class MediaFeedApp(val packageName: String, val label: String)

/** Ana ekrandaki medya kartlarının hangi uygulamalardan besleneceğini yönetir. */
object MediaCardFeedPreferences {
    private const val PREFS = "hayalos_media_card_feed"
    private const val KEY_CUSTOM = "custom_selection"
    private const val KEY_PACKAGES = "selected_packages"

    /** null: otomatik olarak tüm uyumlu uygulamalar; dolu set: yalnızca seçilenler. */
    fun selectedPackages(context: Context): Set<String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_CUSTOM, false)) return null
        return prefs.getStringSet(KEY_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }
    fun includes(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val selected = selectedPackages(context) ?: return true
        return packageName in selected
    }
    fun setSelectedPackages(context: Context, packages: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_CUSTOM, true).putStringSet(KEY_PACKAGES, packages.toSet()).apply()
    }
    fun useAllApps(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_CUSTOM, false).remove(KEY_PACKAGES).apply()
    }
    /** Yalnızca cihazda gerçekten kurulu ve başlatılabilir uygulamaları listeler. */
    fun installedApps(context: Context): List<MediaFeedApp> {
        val pm = context.packageManager
        val launchers = listOf(
            android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory("android.intent.category.LEANBACK_LAUNCHER")
        )
        val packages = linkedSetOf<String>()
        launchers.forEach { intent ->
            runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList()).forEach { resolve ->
                resolve.activityInfo?.packageName?.takeIf { it != context.packageName }?.let(packages::add)
            }
        }
        return packages.mapNotNull { pkg -> runCatching {
            val app = pm.getApplicationInfo(pkg, 0)
            MediaFeedApp(pkg, pm.getApplicationLabel(app).toString().ifBlank { pkg.substringAfterLast('.') })
        }.getOrNull() }.sortedWith(compareBy<MediaFeedApp> { it.label.lowercase(java.util.Locale.ROOT) }.thenBy { it.packageName })
    }
}

data class CustomHomeShelfCard(
    val id: String,
    val title: String,
    val kind: String,
    val posterUrl: String,
    val targetUrl: String,
    val sourceLabel: String = "Kullanıcı"
)

/** Kullanıcının raflara elle eklediği afiş ve açılış bağlantılarını saklar. */
object CustomHomeShelfPreferences {
    private const val PREFS = "hayalos_custom_home_shelves"
    private const val KEY_CARDS = "cards"

    fun load(context: Context): List<CustomHomeShelfCard> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CARDS, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val url = item.optString("url").trim()
                    if (title.isBlank() || url.isBlank()) continue
                    add(CustomHomeShelfCard(
                        id = item.optString("id").ifBlank { "custom-$i" },
                        title = title,
                        kind = item.optString("kind", "movie"),
                        posterUrl = item.optString("poster"),
                        targetUrl = url,
                        sourceLabel = item.optString("source", "Kullanıcı")
                    ))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, cards: List<CustomHomeShelfCard>) {
        val array = JSONArray()
        cards.take(200).forEach { card ->
            array.put(JSONObject().put("id", card.id).put("title", card.title)
                .put("kind", card.kind).put("poster", card.posterUrl)
                .put("url", card.targetUrl).put("source", card.sourceLabel))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CARDS, array.toString()).apply()
    }
}

data class TvContentItem(
    val id: String,
    val packageName: String,
    val title: String,
    val description: String,
    val posterUri: String,
    val intentUri: String,
    val lastEngagement: Long,
    val watchNext: Boolean,
    val contentType: String = "",
    val genres: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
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
            // Bazı uygulamalar poster ve başlığı yayımlıyor ancak deep-link URI eklemiyor.
            // Kartı yine göster; tıklamada HayalOS ilgili uygulamayı açabilir.
            .filter { it.title.isNotBlank() }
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
                val typeIndex = cursor.getColumnIndex("type")
                val genreIndex = cursor.getColumnIndex("canonical_genre")
                val positionIndex = cursor.getColumnIndex("last_playback_position_millis")
                val durationIndex = cursor.getColumnIndex("duration_millis")
                while (cursor.moveToNext()) {
                    val pkg = if (packageIndex >= 0) cursor.getString(packageIndex).orEmpty() else ""
                    val title = if (titleIndex >= 0) cursor.getString(titleIndex).orEmpty() else ""
                    val intent = if (intentIndex >= 0) cursor.getString(intentIndex).orEmpty() else ""
                    if (title.isBlank()) continue
                    val id = if (idIndex >= 0) cursor.getString(idIndex).orEmpty() else ""
                    val description = if (descriptionIndex >= 0) cursor.getString(descriptionIndex).orEmpty() else ""
                    val poster = (if (posterIndex >= 0) cursor.getString(posterIndex).orEmpty() else "")
                        .takeIf { it.isNotBlank() }
                        ?: (if (thumbnailIndex >= 0) cursor.getString(thumbnailIndex).orEmpty() else "")
                    val engagement = if (engagementIndex >= 0 && !cursor.isNull(engagementIndex)) cursor.getLong(engagementIndex) else 0L
                    val contentType = if (typeIndex >= 0 && !cursor.isNull(typeIndex)) when (cursor.getInt(typeIndex)) {
                        TvContract.PreviewPrograms.TYPE_MOVIE -> "movie"
                        TvContract.PreviewPrograms.TYPE_TV_SERIES,
                        TvContract.PreviewPrograms.TYPE_TV_SEASON,
                        TvContract.PreviewPrograms.TYPE_TV_EPISODE -> "series"
                        else -> ""
                    } else ""
                    val genres = if (genreIndex >= 0) cursor.getString(genreIndex).orEmpty() else ""
                    val key = "$pkg|$title|$intent"
                    // Bazı üretici TV sağlayıcıları _id alanını boş bırakır. Bu durumda
                    // aynı uygulamadaki farklı içeriklere ortak kimlik verilmesi LazyRow'da
                    // içeriklerin tekilleştirme sırasında kaybolmasına neden olur.
                    val stableId = id.takeIf { it.isNotBlank() } ?: key.hashCode().toString()
                    val item = TvContentItem("$pkg:$stableId:$watchNext", pkg, title, description, poster, intent, engagement, watchNext, contentType, genres, if(positionIndex>=0) cursor.getLong(positionIndex).coerceAtLeast(0L) else 0L, if(durationIndex>=0) cursor.getLong(durationIndex).coerceAtLeast(0L) else 0L)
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

/**
 * Uygulamaların paylaşmadığı afişler için herkese açık iTunes katalog araması.
 * API anahtarı istemez; bulunan görseller 14 gün yerel olarak saklanır.
 */
/**
 * Gerçek film/dizi afişleri için önce Stremio Cinemeta'nın herkese açık metadata kataloğunu,
 * ardından iTunes aramasını kullanır. Başlık + içerik türü eşleştirilir; uygulama kataloğu
 * okunabiliyormuş gibi davranılmaz. Bulunan poster URL'leri 30 gün önbelleğe alınır.
 */
object HayalPosterRepository {
    private const val PREFS = "hayalos_poster_cache"
    private const val CACHE_MS = 30L * 24L * 60L * 60L * 1000L
    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 7000

    fun findPoster(context: Context, title: String, kind: String = "media"): String? {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.length < 2) return null
        val normalized = normalizeTitle(cleanTitle)
        if (normalized.length < 2) return null
        val mediaKinds = when (kind.lowercase(java.util.Locale.ROOT)) {
            "movie" -> listOf("movie")
            "series" -> listOf("series")
            else -> listOf("movie", "series")
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = "poster_v2_" + kind + "_" + normalized.hashCode()
        val now = System.currentTimeMillis()
        val savedAt = prefs.getLong(key + "_at", 0L)
        val cached = prefs.getString(key, null)
        val cacheAge = now - savedAt
        if (cached != null && cacheAge >= 0L &&
            ((cached == "!" && cacheAge < 6L * 60L * 60L * 1000L) ||
                (cached != "!" && cacheAge < CACHE_MS))) {
            return cached.takeUnless { it == "!" }
        }

        val poster = runCatching {
            mediaKinds.firstNotNullOfOrNull { mediaKind ->
                searchCinemeta(cleanTitle, normalized, mediaKind)
            } ?: searchItunes(cleanTitle, normalized, mediaKinds)
        }.getOrNull()

        runCatching {
            prefs.edit().putString(key, poster ?: "!").putLong(key + "_at", now).apply()
        }
        return poster
    }

    private fun searchCinemeta(title: String, normalized: String, type: String): String? {
        val term = java.net.URLEncoder.encode(title, Charsets.UTF_8.name())
        val url = "https://v3-cinemeta.strem.io/catalog/" + type + "/top/search=" + term + ".json"
        val json = requestJson(url) ?: return null
        val metas = json.optJSONArray("metas") ?: return null
        var bestUrl: String? = null
        var bestScore = 0
        for (i in 0 until metas.length()) {
            val item = metas.optJSONObject(i) ?: continue
            val candidate = normalizeTitle(item.optString("name"))
            val score = titleMatchScore(normalized, candidate)
            if (score > bestScore) {
                val poster = item.optString("poster").takeIf { it.startsWith("https://") }
                if (poster != null) {
                    bestScore = score
                    bestUrl = poster
                }
            }
        }
        return bestUrl.takeIf { bestScore >= 80 }
    }

    private fun searchItunes(title: String, normalized: String, kinds: List<String>): String? {
        val term = java.net.URLEncoder.encode(title, Charsets.UTF_8.name())
        val entities = if (kinds == listOf("series")) {
            listOf("tvShow", "tvSeason", "movie")
        } else {
            listOf("movie", "tvShow", "tvSeason")
        }
        for (entity in entities) {
            val url = "https://itunes.apple.com/search?term=" + term + "&entity=" + entity + "&limit=15&country=tr"
            val json = requestJson(url) ?: continue
            val results = json.optJSONArray("results") ?: continue
            var bestUrl: String? = null
            var bestScore = 0
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val candidate = normalizeTitle(
                    item.optString("trackName").ifBlank { item.optString("collectionName") }
                )
                val score = titleMatchScore(normalized, candidate)
                if (score > bestScore) {
                    val artwork = item.optString("artworkUrl600")
                        .ifBlank { item.optString("artworkUrl100") }
                        .replace("100x100bb", "600x600bb")
                        .takeIf { it.startsWith("https://") }
                    if (artwork != null) {
                        bestScore = score
                        bestUrl = artwork
                    }
                }
            }
            if (bestScore >= 80 && bestUrl != null) return bestUrl
        }
        return null
    }

    private fun requestJson(url: String): JSONObject? {
        var connection: java.net.HttpURLConnection? = null
        return try {
            connection = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HayalOS/4.4")
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) null
            else JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun normalizeTitle(raw: String): String {
        return raw.trim()
            .replace(Regex("""\bS\d{1,2}\s*E\d{1,2}\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\b(19|20)\d{2}\b"""), " ")
            .lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]"), "")
    }

    private fun titleMatchScore(query: String, candidate: String): Int {
        if (query.isBlank() || candidate.isBlank()) return 0
        if (query == candidate) return 100
        if (candidate.startsWith(query) || query.startsWith(candidate)) return 88
        if (candidate.contains(query) || query.contains(candidate)) return 82
        return 0
    }
}

/**
 * Telefonlarda TV Provider bulunmadığı için destekleyen uygulamaların aktif MediaSession
 * ve MediaStyle bildirimlerinden gerçek oynatılan başlıkları toplar. Bu, uygulamanın tüm
 * kataloğu değildir; uygulamanın Android'e açtığı medya bilgisidir.
 */
data class MobileMediaContent(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val subtitle: String,
    val artUri: String,
    val durationMs: Long,
    val positionMs: Long,
    val lastPlayedAt: Long,
    val playing: Boolean,
    val artBitmap: Bitmap? = null
)

data class MobileMediaSnapshot(
    val items: List<MobileMediaContent>,
    val listenerAccess: Boolean,
    val activeSessionCount: Int
)

object MobileMediaContentRepository {
    private const val PREFS = "hayalos_mobile_media_content"
    private const val KEY_HISTORY = "recent_items"
    private const val MAX_ITEMS = 24
    private const val MAX_AGE_MS = 30L * 24L * 60L * 60L * 1000L

    fun refresh(context: Context): MobileMediaSnapshot {
        val safe = context.applicationContext
        val history = readHistory(safe)
        val listener = ComponentName(safe, HayalNotificationListener::class.java)
        val enabled = Settings.Secure.getString(
            safe.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty().split(':').any { raw ->
            ComponentName.unflattenFromString(raw) == listener
        }
        if (!enabled) {
            val noticeItems = readMediaNotices(safe)
            val merged = merge(history, noticeItems, emptyList())
            persist(safe, merged)
            return MobileMediaSnapshot(merged, false, 0)
        }

        val controllers = runCatching {
            val manager = safe.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.getActiveSessions(listener)
        }.getOrElse {
            // Erişim izni açık olup üretici servisi henüz bağlamadıysa izin durumunu
            // kapalı göstermeyiz; bildirim köprüsünden ve yerel geçmişten kartları sun.
            val noticeItems = readMediaNotices(safe)
            val merged = merge(history, noticeItems, emptyList())
            persist(safe, merged)
            return MobileMediaSnapshot(merged, enabled, 0)
        }

        val now = System.currentTimeMillis()
        val active = controllers.mapNotNull { controller ->
            runCatching {
                val metadata = controller.metadata ?: return@mapNotNull null
                val description = metadata.description
                val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.trim().orEmpty()
                    .ifBlank { metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.trim().orEmpty() }
                    .ifBlank { description?.title?.toString()?.trim().orEmpty() }
                if (title.isBlank()) return@mapNotNull null
                val packageName = controller.packageName
                val appName = runCatching {
                    safe.packageManager.getApplicationLabel(
                        safe.packageManager.getApplicationInfo(packageName, 0)
                    ).toString()
                }.getOrDefault(packageName.substringAfterLast('.'))
                val playback = controller.playbackState
                val artUri = listOf(
                    MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
                    MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
                    MediaMetadata.METADATA_KEY_ART_URI
                ).firstNotNullOfOrNull { key ->
                    metadata.getString(key)?.takeIf { it.isNotBlank() }
                } ?: description?.iconUri?.toString()?.takeIf { it.isNotBlank() }.orEmpty()
                val bitmap = runCatching {
                    metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                        ?: description?.iconBitmap
                }.getOrNull()
                val state = playback?.state ?: 0
                val rawPosition = playback?.position?.coerceAtLeast(0L) ?: 0L
                // PlaybackState.position tek başına sabit bir anlık değerdir. Oynatma
                // sürüyorsa son güncellemeden beri geçen süreyi ekleyerek gerçek konumu hesapla.
                val position = if (state == android.media.session.PlaybackState.STATE_PLAYING && playback != null) {
                    val elapsed = (android.os.SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime).coerceAtLeast(0L)
                    (rawPosition + (elapsed * playback.playbackSpeed).toLong()).coerceAtLeast(0L)
                } else rawPosition
                val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
                MobileMediaContent(
                    id = mobileContentId(packageName, title),
                    packageName = packageName,
                    appName = appName,
                    title = title,
                    subtitle = description?.subtitle?.toString()?.takeIf { it.isNotBlank() }
                        ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf { it.isNotBlank() }
                        ?: metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                        ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
                    artUri = artUri,
                    durationMs = duration,
                    positionMs = position,
                    lastPlayedAt = now,
                    playing = state == android.media.session.PlaybackState.STATE_PLAYING ||
                        state == android.media.session.PlaybackState.STATE_BUFFERING,
                    artBitmap = bitmap
                )
            }.getOrNull()
        }.sortedWith(compareByDescending<MobileMediaContent> { it.playing }.thenByDescending { it.lastPlayedAt })

        val noticeItems = readMediaNotices(safe)
        val merged = merge(history, noticeItems, active)
        persist(safe, merged)
        return MobileMediaSnapshot(merged, true, controllers.size)
    }

    /**
     * Ana ekrandaki izlemeye devam kartından, hâlâ kayıtlı medya oturumu varsa
     * doğrudan oynatmayı sürdürür. Oturum kapanmışsa çağıran uygulama açılışına düşer.
     */
    fun resume(context: Context, packageName: String, title: String): Boolean {
        if (packageName.isBlank()) return false
        val listener = ComponentName(context.applicationContext, HayalNotificationListener::class.java)
        val controllers = runCatching {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.getActiveSessions(listener)
        }.getOrDefault(emptyList())
        val normalizedTitle = title.trim().lowercase(java.util.Locale.ROOT)
        val controller = controllers.firstOrNull { candidate ->
            if (candidate.packageName != packageName) return@firstOrNull false
            val metadata = candidate.metadata ?: return@firstOrNull true
            val candidateTitle = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: metadata.description?.title?.toString().orEmpty()
            candidateTitle.trim().lowercase(java.util.Locale.ROOT) == normalizedTitle
        } ?: return false
        return runCatching {
            controller.sessionActivity?.send()
            controller.transportControls.play()
            true
        }.getOrDefault(false)
    }

    private fun readMediaNotices(context: Context): List<MobileMediaContent> =
        HayalNotificationListener.items.asSequence()
            .filter { it.isMediaPlayback && it.title.isNotBlank() }
            .map { notice ->
                val appName = runCatching {
                    context.packageManager.getApplicationLabel(
                        context.packageManager.getApplicationInfo(notice.packageName, 0)
                    ).toString()
                }.getOrDefault(notice.packageName.substringAfterLast('.'))
                MobileMediaContent(
                    id = mobileContentId(notice.packageName, notice.title),
                    packageName = notice.packageName,
                    appName = appName,
                    title = notice.title,
                    subtitle = notice.body,
                    artUri = "",
                    durationMs = 0L,
                    positionMs = 0L,
                    lastPlayedAt = notice.time,
                    playing = false,
                    artBitmap = notice.image
                )
            }.toList()

    private fun merge(
        history: List<MobileMediaContent>,
        notices: List<MobileMediaContent>,
        active: List<MobileMediaContent>
    ): List<MobileMediaContent> {
        val merged = LinkedHashMap<String, MobileMediaContent>()
        (history.map { it.copy(playing = false, artBitmap = null) } + notices + active)
            .filter { it.title.isNotBlank() && System.currentTimeMillis() - it.lastPlayedAt <= MAX_AGE_MS }
            .sortedWith(compareByDescending<MobileMediaContent> { it.playing }.thenByDescending { it.lastPlayedAt })
            .forEach { item ->
                val old = merged[item.id]
                // Aynı başlık tekrar okunduğunda en yeni oynatma konumu ve zaman damgası
                // korunmalı. Eski koşul yalnızca oynatılan/kapaklı kayıtları değiştiriyor,
                // duraklatılmış oturumların ilerleme bilgisini önbellekte eski bırakıyordu.
                val isNewer = old == null || item.lastPlayedAt > old.lastPlayedAt
                val sameTimeHasBetterData = old != null && item.lastPlayedAt == old.lastPlayedAt &&
                    ((item.playing && !old.playing) ||
                        (item.artBitmap != null && old.artBitmap == null) ||
                        (old.artUri.isBlank() && item.artUri.isNotBlank()))
                if (isNewer || sameTimeHasBetterData) merged[item.id] = item
            }
        return merged.values.sortedWith(
            compareByDescending<MobileMediaContent> { it.playing }
                .thenByDescending { it.lastPlayedAt }
        ).take(MAX_ITEMS)
    }

    private fun readHistory(context: Context): List<MobileMediaContent> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, "[]") ?: "[]"
        val json = JSONArray(raw)
        buildList {
            for (i in 0 until json.length()) {
                val item = json.optJSONObject(i) ?: continue
                val pkg = item.optString("package")
                val title = item.optString("title")
                if (pkg.isBlank() || title.isBlank()) continue
                add(
                    MobileMediaContent(
                        id = item.optString("id", mobileContentId(pkg, title)),
                        packageName = pkg,
                        appName = item.optString("app"),
                        title = title,
                        subtitle = item.optString("subtitle"),
                        artUri = item.optString("artUri"),
                        durationMs = item.optLong("duration"),
                        positionMs = item.optLong("position"),
                        lastPlayedAt = item.optLong("lastPlayedAt"),
                        playing = false
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun persist(context: Context, items: List<MobileMediaContent>) {
        runCatching {
            val json = JSONArray()
            items.forEach { item ->
                json.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("package", item.packageName)
                        .put("app", item.appName)
                        .put("title", item.title)
                        .put("subtitle", item.subtitle)
                        .put("artUri", item.artUri)
                        .put("duration", item.durationMs)
                        .put("position", item.positionMs)
                        .put("lastPlayedAt", item.lastPlayedAt)
                )
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_HISTORY, json.toString()).apply()
        }
    }

    private fun mobileContentId(packageName: String, title: String): String =
        packageName + ":" + title.trim().lowercase().hashCode()
}

