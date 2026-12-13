@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.MotionEvent
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Xml
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.net.HttpURLConnection
import java.text.SimpleDateFormat
import java.net.URL
import java.security.KeyStore
import java.util.UUID
import java.util.Calendar
import java.util.Locale
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

internal data class IptvSource(
    val id: String,
    val name: String,
    val type: String,
    val address: String,
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val userAgent: String = "",
    val referer: String = "",
    val customHeaders: String = "",
    val timeoutSeconds: Int = 20
)

internal data class IptvProgram(
    val channelId: String,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val sourceId: String = ""
)

internal data class IptvEntry(
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String = "",
    val logo: String = "",
    val kind: String = "live",
    val seriesId: String = "",
    val description: String = "",
    val versionLabel: String = "",
    val imdbRating: String = "",
    val releaseYear: String = "",
    val releaseDate: String = "",
    val cast: String = "",
    val director: String = "",
    val genre: String = "",
    val imdbId: String = "",
    val epgId: String = "",
    val sourceId: String = "",
    /** Stalker portal command is kept separate from user-facing plot/description. */
    val sourceCommand: String = ""
)

/**
 * Radio Browser topluluk kataloğu. Yayın adresleri istasyonların kendi akışlarıdır;
 * katalog yalnızca istasyon keşfi sağlar ve hiçbir akışı barındırmaz.
 */
internal object RadioBrowserCatalog {
    @Volatile private var cachedAt = 0L
    @Volatile private var cachedEntries: List<IptvEntry> = emptyList()

    private fun parseStations(body: String): List<IptvEntry> {
        val array = JSONArray(body)
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val stream = item.optString("url_resolved").ifBlank { item.optString("url") }
                val name = item.optString("name").trim()
                if (name.isBlank() || !stream.startsWith("http", true)) continue
                val country = item.optString("country").ifBlank {
                    item.optString("countrycode").uppercase(Locale.ROOT).ifBlank { "Uluslararası" }
                }
                val uuid = item.optString("stationuuid").ifBlank { (name + stream).hashCode().toString() }
                add(IptvEntry(
                    id = "radio:$uuid", name = name, streamUrl = stream,
                    group = "Radyo • $country", logo = item.optString("favicon"),
                    kind = "live", description = item.optString("language"),
                    genre = item.optString("tags"), epgId = item.optString("countrycode"),
                    sourceId = "radio-browser"
                ))
            }
        }.distinctBy { it.id }
    }

    suspend fun load(): List<IptvEntry> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (cachedEntries.isNotEmpty() && now - cachedAt < 6L * 60L * 60L * 1000L) return@withContext cachedEntries
        val hosts = listOf("https://de1.api.radio-browser.info", "https://nl1.api.radio-browser.info", "https://at1.api.radio-browser.info")
        var parsed: List<IptvEntry> = emptyList()
        for (host in hosts) {
            val found = mutableListOf<IptvEntry>()
            val queries = listOf(
                "/json/stations/search?countrycode=TR&limit=500&hidebroken=true&order=votes&reverse=true",
                "/json/stations/search?limit=1000&hidebroken=true&order=votes&reverse=true"
            )
            for (query in queries) {
                val connection = runCatching {
                    (URL(host + query).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 9000
                        readTimeout = 12000
                        setRequestProperty("User-Agent", "HayalOS/4.x RadioDirectory")
                        setRequestProperty("Accept", "application/json")
                    }
                }.getOrNull() ?: continue
                try {
                    val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText().take(8 * 1024 * 1024) }
                    found += parseStations(body)
                } catch (_: Exception) {
                    // Sonraki sorgu veya Radio Browser aynası denenir.
                } finally {
                    connection.disconnect()
                }
            }
            parsed = found.distinctBy { it.id }
            if (parsed.isNotEmpty()) break
        }
        if (parsed.isNotEmpty()) {
            cachedEntries = parsed
            cachedAt = now
        }
        parsed.ifEmpty { cachedEntries }
    }
}

/** Ana ekran rafı için güvenli katalog özeti; yayın URL'leri ve hesap bilgileri burada tutulmaz. */
data class IptvHomeItem(
    val id: String,
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val group: String,
    val logo: String,
    val kind: String,
    val description: String,
    val genre: String = "",
    val releaseYear: String = "",
    val rating: String = "",
    val imdbId: String = ""
)

object IptvHomeContentRepository {
    private const val PREFS = "hayalos_iptv_home_cache"
    // v3 preserves genre/year/rating from catalog providers; old cache records omitted them.
    private const val KEY_ITEMS = "catalog_items_v3"
    private const val KEY_SOURCE_REFRESH_PREFIX = "catalog_refreshed_at_"
    private const val KEY_SOURCE_REFRESH_SUCCESS_PREFIX = "catalog_refresh_success_"
    private const val CATALOG_REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
    private const val CATALOG_FAILURE_RETRY_MS = 30L * 60L * 1000L
    private const val BUILTIN_CINEMETA_ID = "builtin-stremio-cinemeta"
    private const val BUILTIN_CINEMETA_MANIFEST = "https://v3-cinemeta.strem.io/manifest.json"

    private const val KEY_HOME_LIVE_CHANNELS = "home_live_channel_ids"
    private const val KEY_PENDING_OPEN_SOURCE = "pending_open_source"
    private const val KEY_PENDING_OPEN_ITEM = "pending_open_item"

    /** Ana sayfadaki film/dizi kartını, kaynak URL'sini önbelleğe yazmadan oynatıcıya aktarır. */
    fun requestOpen(context: Context, sourceId: String, itemId: String) {
        if (sourceId.isBlank() || itemId.isBlank()) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PENDING_OPEN_SOURCE, sourceId)
            .putString(KEY_PENDING_OPEN_ITEM, itemId)
            .apply()
    }

    /** İstek tek kullanımlıktır; IPTV sayfası açıldığında tüketilir. */
    fun consumePendingOpen(context: Context): Pair<String, String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val sourceId = prefs.getString(KEY_PENDING_OPEN_SOURCE, null).orEmpty()
        val itemId = prefs.getString(KEY_PENDING_OPEN_ITEM, null).orEmpty()
        prefs.edit().remove(KEY_PENDING_OPEN_SOURCE).remove(KEY_PENDING_OPEN_ITEM).apply()
        return if (sourceId.isNotBlank() && itemId.isNotBlank()) sourceId to itemId else null
    }

    /** null: kullanıcı henüz seçim yapmadı ve tüm kanallar gösterilir. */
    fun selectedHomeLiveChannels(context: Context): Set<String>? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_HOME_LIVE_CHANNELS)) return null
        return prefs.getStringSet(KEY_HOME_LIVE_CHANNELS, emptySet()).orEmpty().toSet().takeIf { it.isNotEmpty() }
    }

    fun saveHomeLiveChannels(context: Context, ids: Set<String>) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (ids.isEmpty()) editor.remove(KEY_HOME_LIVE_CHANNELS)
        else editor.putStringSet(KEY_HOME_LIVE_CHANNELS, ids.toSet())
        editor.apply()
    }

    /**
     * Ana ekran katalogları: herkese açık Cinemeta kataloğu + kullanıcının eklediği
     * Stremio/Nuvio uyumlu manifest kaynakları. Kaynaklar 12 saatte bir yenilenir;
     * 30 saniyelik ana ekran yenilemesi ağdan tekrar tekrar katalog indirmez.
     */
    suspend fun refreshIfEmpty(context: Context) = refreshCatalogsIfStale(context)

    suspend fun refreshCatalogsIfStale(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val builtin = IptvSource(
            id = BUILTIN_CINEMETA_ID,
            name = "Stremio • Cinemeta",
            type = "stremio",
            address = BUILTIN_CINEMETA_MANIFEST
        )
        // Automatically discover video-catalog addons from Stremio's official GitHub index.
        // Only HTTPS manifests advertising movie/series catalogs enter the home feed.
        val officialAddonsIndex = "https://raw.githubusercontent.com/Stremio/stremio-official-addons/master/index.json"
        val discoveredOfficial: List<IptvSource> = runCatching {
            val index = JSONArray(IptvRepository.downloadText(officialAddonsIndex, builtin))
            buildList<IptvSource> {
                for (i in 0 until minOf(index.length(), 120)) {
                    val descriptor: JSONObject = index.optJSONObject(i) ?: continue
                    val manifest: JSONObject = descriptor.optJSONObject("manifest") ?: continue
                    val transportUrl = descriptor.optString("transportUrl").trim()
                    // Stremio addon transportUrl may be a manifest path or a versioned
                    // base path (for example /stremio/v1); the protocol appends resources
                    // to either form, so do not discard valid non-manifest suffixes.
                    if (!transportUrl.startsWith("https://", true) ||
                        Uri.parse(transportUrl).host.isNullOrBlank()) continue
                    val catalogs: JSONArray = manifest.optJSONArray("catalogs") ?: continue
                    val hasVideoCatalog = (0 until catalogs.length()).any { catalogIndex ->
                        val catalog: JSONObject = catalogs.optJSONObject(catalogIndex) ?: return@any false
                        catalog.optString("type") == "movie" || catalog.optString("type") == "series"
                    }
                    if (!hasVideoCatalog) continue
                    val addonId = manifest.optString("id").ifBlank { transportUrl }
                    if (addonId == "com.linvo.cinemeta") continue
                    add(IptvSource(
                        id = "stremio-official-" + addonId.hashCode(),
                        name = "Stremio • " + manifest.optString("name").ifBlank { "Eklenti" },
                        type = "stremio",
                        address = transportUrl
                    ))
                }
            }
        }.getOrDefault(emptyList())

        val sources = buildList {
            add(builtin)
            addAll(discoveredOfficial)
            addAll(IptvVault.load(appContext).filter { it.type.equals("stremio", true) })
        }.distinctBy { it.id }.take(32)
        val now = System.currentTimeMillis()
        for (source in sources) {
            val stampKey = KEY_SOURCE_REFRESH_PREFIX + source.id.hashCode()
            val successKey = KEY_SOURCE_REFRESH_SUCCESS_PREFIX + source.id.hashCode()
            val refreshedAt = preferences.getLong(stampKey, 0L)
            val wasSuccessful = preferences.getBoolean(successKey, false)
            val retryAfter = if (wasSuccessful) CATALOG_REFRESH_INTERVAL_MS else CATALOG_FAILURE_RETRY_MS
            if (refreshedAt > 0L && now - refreshedAt in 0 until retryAfter) continue

            val loaded = runCatching { IptvRepository.load(appContext, source) }.getOrNull()
            if (!loaded.isNullOrEmpty()) save(appContext, source, loaded)
            // Failed requests are throttled too, so a disconnected TV does not retry every 30 seconds.
            preferences.edit()
                .putLong(stampKey, now)
                .putBoolean(successKey, !loaded.isNullOrEmpty())
                .apply()
        }
    }
    fun read(context: Context): List<IptvHomeItem> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, "[]") ?: "[]"
        val json = JSONArray(raw)
        buildList {
            for (i in 0 until json.length()) {
                val item = json.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val title = item.optString("title")
                if (id.isBlank() || title.isBlank()) continue
                add(IptvHomeItem(
                    id = id,
                    sourceId = item.optString("sourceId"),
                    sourceName = item.optString("sourceName"),
                    title = title,
                    group = item.optString("group"),
                    logo = item.optString("logo"),
                    kind = item.optString("kind", "live"),
                    description = item.optString("description"),
                    genre = item.optString("genre"),
                    releaseYear = item.optString("releaseYear"),
                    rating = item.optString("rating"),
                    imdbId = item.optString("imdbId")
                ))
            }
        }
    }.getOrDefault(emptyList())

    internal fun save(context: Context, source: IptvSource, entries: List<IptvEntry>) {
        runCatching {
            val merged = read(context).filterNot { it.sourceId == source.id }.toMutableList()
            entries.asSequence()
                .filter { it.kind in setOf("live", "movie", "series") }
                .distinctBy { it.id }
                .forEach { entry ->
                    merged.add(IptvHomeItem(
                        id = entry.id,
                        sourceId = source.id,
                        sourceName = source.name,
                        title = entry.name,
                        group = entry.group,
                        logo = entry.logo,
                        kind = entry.kind,
                        description = entry.description,
                        genre = entry.genre,
                        releaseYear = entry.releaseYear,
                        rating = entry.imdbRating,
                        imdbId = entry.imdbId.ifBlank {
                            entry.seriesId.takeIf { it.startsWith("tt") }.orEmpty()
                        }
                    ))
                }
            val json = JSONArray()
            merged.takeLast(1500).forEach { item ->
                json.put(JSONObject()
                    .put("id", item.id)
                    .put("sourceId", item.sourceId)
                    .put("sourceName", item.sourceName)
                    .put("title", item.title)
                    .put("group", item.group)
                    .put("logo", item.logo)
                    .put("kind", item.kind)
                    .put("description", item.description)
                    .put("genre", item.genre)
                    .put("releaseYear", item.releaseYear)
                    .put("rating", item.rating)
                    .put("imdbId", item.imdbId))
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_ITEMS, json.toString()).apply()
        }
    }

    fun removeSource(context: Context, sourceId: String) {
        runCatching {
            val json = JSONArray()
            read(context).filterNot { it.sourceId == sourceId }.forEach { item ->
                json.put(JSONObject()
                    .put("id", item.id)
                    .put("sourceId", item.sourceId)
                    .put("sourceName", item.sourceName)
                    .put("title", item.title)
                    .put("group", item.group)
                    .put("logo", item.logo)
                    .put("kind", item.kind)
                    .put("description", item.description)
                    .put("genre", item.genre)
                    .put("releaseYear", item.releaseYear)
                    .put("rating", item.rating)
                    .put("imdbId", item.imdbId))
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_ITEMS, json.toString()).apply()
        }
    }
}

internal object IptvVault {
    private const val PREFS = "hayalos_iptv_secure"
    private const val DATA = "sources_enc"
    private const val KEY_ALIAS = "hayalos_iptv_aes_v1"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun seal(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val packed = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun open(value: String): String {
        val packed = Base64.decode(value, Base64.NO_WRAP)
        require(packed.size > 12) { "Şifreli IPTV kayıt verisi geçersiz." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = packed.copyOfRange(0, 12)
        cipher.init(Cipher.DECRYPT_MODE, key(), javax.crypto.spec.GCMParameterSpec(128, iv))
        return cipher.doFinal(packed.copyOfRange(12, packed.size)).toString(Charsets.UTF_8)
    }

    fun load(context: Context): List<IptvSource> = runCatching {
        val encrypted = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(DATA, null) ?: return emptyList()
        val array = JSONArray(open(encrypted))
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    IptvSource(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        type = item.optString("type"),
                        address = item.optString("address"),
                        username = item.optString("username"),
                        password = item.optString("password"),
                        epgUrl = item.optString("epgUrl"),
                        userAgent = item.optString("userAgent"),
                        referer = item.optString("referer"),
                        customHeaders = item.optString("customHeaders"),
                        timeoutSeconds = item.optInt("timeoutSeconds", 20).coerceIn(5, 60)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun add(context: Context, current: List<IptvSource>, source: IptvSource): List<IptvSource> {
        val persisted = load(context)
        val merged = (persisted + current + source).distinctBy { it.id }
        save(context, merged)
        return merged
    }

    fun save(context: Context, sources: List<IptvSource>) {
        val array = JSONArray()
        sources.forEach { source ->
            array.put(
                JSONObject()
                    .put("id", source.id)
                    .put("name", source.name)
                    .put("type", source.type)
                    .put("address", source.address)
                    .put("username", source.username)
                    .put("password", source.password)
                    .put("epgUrl", source.epgUrl)
                    .put("userAgent", source.userAgent)
                    .put("referer", source.referer)
                    .put("customHeaders", source.customHeaders)
                    .put("timeoutSeconds", source.timeoutSeconds.coerceIn(5, 60))
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(DATA, seal(array.toString())).apply()
    }

    /**
     * Portable, password-protected backup. Unlike Android Keystore ciphertext, this
     * envelope can be restored on another device. Source credentials are encrypted
     * with a passphrase-derived AES-256 key and authenticated with GCM.
     */
    fun exportBackup(context: Context, passphrase: String): String {
        require(passphrase.length >= 8) { "Yedek parolası en az 8 karakter olmalı." }
        val sourceArray = JSONArray()
        load(context).forEach { source ->
            if (source.type == "file" && source.address.startsWith("content://")) return@forEach
            sourceArray.put(JSONObject()
                .put("id", source.id).put("name", source.name).put("type", source.type)
                .put("address", source.address).put("username", source.username)
                .put("password", source.password).put("epgUrl", source.epgUrl)
                .put("userAgent", source.userAgent).put("referer", source.referer)
                .put("customHeaders", source.customHeaders).put("timeoutSeconds", source.timeoutSeconds))
        }
        val payload = JSONObject()
            .put("sources", sourceArray)
            .put("favorites", JSONArray(favorites(context).toList()))
            .put("favoriteOrder", context.getSharedPreferences("haytv_player", Context.MODE_PRIVATE).getString("favorite_order", "").orEmpty())
            .put("startWithFavorites", context.getSharedPreferences("haytv_player", Context.MODE_PRIVATE).getBoolean("start_with_favorites", false))
            .put("createdAt", System.currentTimeMillis())
            .toString()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 210_000, 256)
        val rawKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(rawKey, "AES"), javax.crypto.spec.GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("format", "haytv-encrypted-backup")
            .put("version", 1)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .put("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .toString(2)
    }

    fun importBackup(context: Context, backup: String, passphrase: String): Int {
        require(passphrase.length >= 8) { "Yedek parolası en az 8 karakter olmalı." }
        val envelope = JSONObject(backup)
        require(envelope.optString("format") == "haytv-encrypted-backup" && envelope.optInt("version") == 1) {
            "Bu dosya desteklenen bir HayTv yedeği değil."
        }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val encrypted = Base64.decode(envelope.getString("data"), Base64.NO_WRAP)
        require(salt.size == 16 && iv.size == 12 && encrypted.size in 17..(8 * 1024 * 1024)) {
            "Yedek dosyasının boyutu veya şifreleme bilgisi geçersiz."
        }
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 210_000, 256)
        val rawKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, javax.crypto.spec.SecretKeySpec(rawKey, "AES"), javax.crypto.spec.GCMParameterSpec(128, iv))
        val payload = JSONObject(cipher.doFinal(encrypted).toString(Charsets.UTF_8))
        val array = payload.optJSONArray("sources") ?: JSONArray()
        val restored = buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val type = item.optString("type")
                val address = item.optString("address")
                if (type !in setOf("m3u", "url", "xtream", "stremio", "stalker", "json", "file")) continue
                if (address.isBlank() || (type == "file" && address.startsWith("content://"))) continue
                add(IptvSource(
                    id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    name = item.optString("name").ifBlank { "İçe aktarılan kaynak" },
                    type = type, address = address, username = item.optString("username"),
                    password = item.optString("password"), epgUrl = item.optString("epgUrl"),
                    userAgent = item.optString("userAgent"), referer = item.optString("referer"),
                    customHeaders = item.optString("customHeaders"),
                    timeoutSeconds = item.optInt("timeoutSeconds", 20).coerceIn(5, 60)
                ))
            }
        }
        require(restored.isNotEmpty() || array.length() == 0) { "Yedekte aktarılabilir kaynak bulunamadı." }
        val merged = (load(context) + restored).associateBy { it.id }.values.toList()
        save(context, merged)
        val incomingFavorites = payload.optJSONArray("favorites") ?: JSONArray()
        val currentFavorites = favorites(context).toMutableSet()
        for (i in 0 until incomingFavorites.length()) {
            incomingFavorites.optString(i).takeIf { it.isNotBlank() && it.length <= 1024 }?.let(currentFavorites::add)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet("favorites", currentFavorites).apply()
        context.getSharedPreferences("haytv_player", Context.MODE_PRIVATE).edit()
            .putString("favorite_order", payload.optString("favoriteOrder"))
            .putBoolean("start_with_favorites", payload.optBoolean("startWithFavorites", false))
            .apply()
        return restored.size
    }

    fun favorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet("favorites", emptySet()).orEmpty().toSet()

    fun isFavorite(favorites: Set<String>, id: String, sourceId: String): Boolean {
        val key = if (sourceId.isBlank()) id else "$sourceId|$id"
        // Eski sürümlerde yalnızca kanal kimliği saklanıyordu; mevcut kayıtlarla geriye uyumlu kal.
        return key in favorites || id in favorites
    }

    fun toggleFavorite(context: Context, id: String, sourceId: String = ""): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getStringSet("favorites", emptySet()).orEmpty().toMutableSet()
        val key = if (sourceId.isBlank()) id else "$sourceId|$id"
        when {
            key in next -> next.remove(key)
            id in next -> next.remove(id) // Eski tekil kayıt seçildi: favoriden çıkar.
            else -> next.add(key)
        }
        prefs.edit().putStringSet("favorites", next).apply()
        return next
    }
}

internal object IptvPreferences {
    private const val FILE = "hayalos_iptv_preferences"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun autoPlay(context: Context) = prefs(context).getBoolean("auto_play", true)
    fun setAutoPlay(context: Context, value: Boolean) { prefs(context).edit().putBoolean("auto_play", value).apply() }
    fun preferTurkish(context: Context) = prefs(context).getBoolean("prefer_turkish", true)
    fun setPreferTurkish(context: Context, value: Boolean) { prefs(context).edit().putBoolean("prefer_turkish", value).apply() }
    fun fillScreen(context: Context) = prefs(context).getBoolean("fill_screen", false)
    fun setFillScreen(context: Context, value: Boolean) { prefs(context).edit().putBoolean("fill_screen", value).apply() }
    fun zapInfo(context: Context) = prefs(context).getBoolean("zap_info", true)
    fun setZapInfo(context: Context, value: Boolean) { prefs(context).edit().putBoolean("zap_info", value).apply() }
    fun hideAdult(context: Context) = prefs(context).getBoolean("hide_adult", false)
    fun setHideAdult(context: Context, value: Boolean) { prefs(context).edit().putBoolean("hide_adult", value).apply() }
    fun sortAz(context: Context) = prefs(context).getBoolean("sort_az", false)
    fun setSortAz(context: Context, value: Boolean) { prefs(context).edit().putBoolean("sort_az", value).apply() }
    fun autoNext(context: Context) = prefs(context).getBoolean("auto_next", true)
    fun setAutoNext(context: Context, value: Boolean) { prefs(context).edit().putBoolean("auto_next", value).apply() }
    fun autoReconnect(context: Context) = prefs(context).getBoolean("auto_reconnect", true)
    fun setAutoReconnect(context: Context, value: Boolean) { prefs(context).edit().putBoolean("auto_reconnect", value).apply() }
    fun refreshMinutes(context: Context) = prefs(context).getInt("refresh_minutes", 0)
    fun setRefreshMinutes(context: Context, value: Int) { prefs(context).edit().putInt("refresh_minutes", value).apply() }
    fun bufferProfile(context: Context) = prefs(context).getString("buffer_profile", "balanced").orEmpty()
    fun setBufferProfile(context: Context, value: String) { prefs(context).edit().putString("buffer_profile", value).apply() }
    fun controlsTimeoutSeconds(context: Context) = prefs(context).getInt("controls_timeout_seconds", 6).coerceIn(0, 30)
    fun setControlsTimeoutSeconds(context: Context, value: Int) { prefs(context).edit().putInt("controls_timeout_seconds", value.coerceIn(0, 30)).apply() }
    private fun languageList(context: Context, key: String): List<String> =
        prefs(context).getString(key, "").orEmpty().split(',').map { it.trim() }.filter { it.matches(Regex("^[a-z]{2,3}(-[A-Z]{2})?$")) }.distinct()
    fun preferredAudioLanguages(context: Context): List<String> = languageList(context, "preferred_audio_languages")
    fun preferredTextLanguages(context: Context): List<String> {
        val store = prefs(context)
        return if (store.contains("preferred_text_languages")) {
            languageList(context, "preferred_text_languages")
        } else if (preferTurkish(context)) listOf("tr", "tur") else emptyList()
    }
    fun togglePreferredLanguage(context: Context, audio: Boolean, code: String, enabled: Boolean) {
        if (!code.matches(Regex("^[a-z]{2,3}(-[A-Z]{2})?$"))) return
        val key = if (audio) "preferred_audio_languages" else "preferred_text_languages"
        val current = languageList(context, key).toMutableList()
        if (enabled && code !in current) current.add(code)
        if (!enabled) current.remove(code)
        prefs(context).edit().putString(key, current.joinToString(",")).apply()
    }

    private fun legacyPinHash(pin: String): String = android.util.Base64.encodeToString(
        java.security.MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8)),
        android.util.Base64.NO_WRAP
    )
    private fun pinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
    fun hasParentalPin(context: Context) = prefs(context).contains("parental_pin_hash")
    fun setParentalPin(context: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val encodedSalt = android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP)
        val encodedHash = android.util.Base64.encodeToString(pinHash(pin, salt), android.util.Base64.NO_WRAP)
        prefs(context).edit()
            .putString("parental_pin_salt", encodedSalt)
            .putString("parental_pin_hash", encodedHash)
            .apply()
    }
    fun verifyParentalPin(context: Context, pin: String): Boolean {
        val stored = prefs(context).getString("parental_pin_hash", null) ?: return false
        val encodedSalt = prefs(context).getString("parental_pin_salt", null)
        if (encodedSalt.isNullOrBlank()) return stored == legacyPinHash(pin)
        return runCatching {
            val salt = android.util.Base64.decode(encodedSalt, android.util.Base64.NO_WRAP)
            val expected = android.util.Base64.decode(stored, android.util.Base64.NO_WRAP)
            java.security.MessageDigest.isEqual(expected, pinHash(pin, salt))
        }.getOrDefault(false)
    }
}

private const val IPTV_DEFAULT_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private object IptvRepository {
    fun requestHeaders(source: IptvSource): Map<String, String> = buildMap {
        if (source.type in setOf("enigma2", "tvheadend") && source.username.isNotBlank()) {
            val credentials = Base64.encodeToString(
                (source.username + ":" + source.password).toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            put("Authorization", "Basic " + credentials)
        }
        source.referer.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
        source.customHeaders.lineSequence().forEach { line ->
            val separator = line.indexOf(':')
            if (separator > 0) {
                val name = line.substring(0, separator).trim()
                val value = line.substring(separator + 1).trim()
                if (name.matches(Regex("[A-Za-z0-9-]{1,64}")) && value.length <= 4096 && !value.contains('\r') && !value.contains('\n')) {
                    put(name, value)
                }
            }
        }
    }

    /** Detect HLS/DASH returned by extensionless Cloudflare Worker stream endpoints. */
    fun detectStreamMimeType(address: String, source: IptvSource?): String? = runCatching {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = ((source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            readTimeout = ((source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", source?.userAgent?.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_USER_AGENT)
            setRequestProperty("Accept", "application/vnd.apple.mpegurl, application/x-mpegURL, application/dash+xml, */*")
            setRequestProperty("Range", "bytes=0-2047")
            source?.let { requestHeaders(it) }?.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val type = connection.contentType.orEmpty().substringBefore(';').trim().lowercase(Locale.ROOT)
            when {
                type.contains("mpegurl") -> return@runCatching MimeTypes.APPLICATION_M3U8
                type.contains("dash+xml") || type.contains("dash") -> return@runCatching MimeTypes.APPLICATION_MPD
            }
            val bytes = ByteArray(2048)
            val count = connection.inputStream.use { it.read(bytes) }.coerceAtLeast(0)
            val prefix = String(bytes, 0, count, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\r', '\n', '\t')
            when {
                prefix.startsWith("#EXTM3U", ignoreCase = true) && prefix.contains("#EXT-X-", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
                prefix.startsWith("<?xml", ignoreCase = true) && prefix.contains("<MPD", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
                prefix.startsWith("<MPD", ignoreCase = true) -> MimeTypes.APPLICATION_MPD
                else -> null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    /** Convert repository web-view links to direct raw files before downloading playlists. */
    private fun normalizeRepositoryRawUrl(address: String): String {
        // Tek noktadan GitHub/GitLab blob, raw ve sahip/depo@dal/dosya.m3u
        // kısa biçimlerini destekle; playlist indirme kodu da aynı normalizasyonu kullanır.
        return normalizeCommunityPlaylistAddress(address)
    }

    suspend fun load(context: Context, source: IptvSource): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            when (source.type) {
                "url" -> {
                    val address = source.address.trim()
                    require(address.startsWith("http://", true) || address.startsWith("https://", true)) {
                        "Yayın adresi http:// veya https:// ile başlamalı."
                    }
                    val name = Uri.parse(address).lastPathSegment
                        ?.substringBefore('?')?.substringBeforeLast('.')
                        ?.replace(Regex("[-_]+"), " ")?.ifBlank { "Tekil yayın" } ?: "Tekil yayın"
                    listOf(IptvEntry(
                        id = "url-" + address.hashCode(),
                        name = name,
                        streamUrl = address,
                        group = "Tekil yayınlar",
                        kind = "live",
                        versionLabel = Uri.parse(address).lastPathSegment.orEmpty()
                            .substringAfterLast('.', "").uppercase(Locale.ROOT).ifBlank { "AKIŞ" }
                    ))
                }
                "rtsp" -> {
                    val address = source.address.trim()
                    require(address.startsWith("rtsp://", true)) {
                        "RTSP kaynağı rtsp:// ile başlamalı."
                    }
                    val uri = Uri.parse(address)
                    require(!uri.host.isNullOrBlank()) { "RTSP yayın adresi geçersiz." }
                    val name = uri.lastPathSegment?.substringBefore('?')?.substringBeforeLast('.')
                        ?.replace(Regex("[-_]+"), " ")?.ifBlank { "RTSP Yayını" } ?: "RTSP Yayını"
                    listOf(IptvEntry(
                        id = "rtsp-" + address.hashCode(),
                        name = name,
                        streamUrl = address,
                        group = "RTSP yayınları",
                        kind = "live",
                        versionLabel = "RTSP"
                    ))
                }
                "xtream" -> loadXtream(source)
                "stremio" -> loadStremio(source)
                "stalker" -> loadStalkerCatalog(source)
                "enigma2" -> loadEnigma2(source)
                "tvheadend" -> loadTvHeadend(source)
                "archive" -> parseImportedBytes(readResponseBytes(normalizeRepositoryRawUrl(source.address), source), source.address)
                "file" -> {
                    val uri = Uri.parse(source.address)
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Seçilen liste dosyası açılamadı.")
                    input.use { parseImportedBytes(it.readBytes(), source.address) }
                }
                "json" -> {
                    val value = source.address.trim()
                    if (value.startsWith("http://", true) || value.startsWith("https://", true)) {
                        val downloaded = downloadText(normalizeRepositoryRawUrl(value), source).removePrefix("\uFEFF").trim()
                        if (downloaded.startsWith("{") || downloaded.startsWith("[")) parseJsonPlaylist(downloaded, source.address)
                        else parsePlaylist(downloaded, source.address)
                    } else {
                        parseJsonPlaylist(value)
                    }
                }
                else -> parsePlaylist(downloadText(normalizeRepositoryRawUrl(source.address), source), source.address)
            }
        }

    /**
     * TVHeadend exposes an M3U channel export at /playlist/channels.
     * Optional Basic Auth is shared with playback through requestHeaders().
     */
    private fun loadTvHeadend(source: IptvSource): List<IptvEntry> {
        val base = source.address.trim().trimEnd('/')
        require(base.startsWith("http://", true) || base.startsWith("https://", true)) {
            "TVHeadend sunucu adresi http:// veya https:// ile başlamalı."
        }
        val host = Uri.parse(base).host?.takeIf { it.isNotBlank() }
            ?: error("TVHeadend sunucu adresi geçersiz.")
        val playlistUrl = if (Uri.parse(base).path.orEmpty().endsWith("/playlist/channels", true)) base
            else "$base/playlist/channels"
        val playlist = readResponse(playlistUrl, source)
        val parsed = parsePlaylist(playlist, playlistUrl)
        if (parsed.isEmpty()) error("TVHeadend kanal listesi boş. Kullanıcı yetkilerini ve IPTV ağı kanal erişimini kontrol et.")
        return parsed.map { entry ->
            val stream = runCatching { Uri.parse(entry.streamUrl) }.getOrNull()
            if (stream != null && stream.host.isNullOrBlank()) {
                entry.copy(streamUrl = "http://$host:9981" + entry.streamUrl)
            } else entry
        }
    }

    /**
     * OpenWebif / Enigma2 receiver integration. The XML service reference is resolved
     * by the receiver's streaming port; direct HTTP references embedded in bouquet
     * entries are kept unchanged.
     */
    private fun loadEnigma2(source: IptvSource): List<IptvEntry> {
        val base = source.address.trim().trimEnd('/')
        require(base.startsWith("http://", true) || base.startsWith("https://", true)) {
            "Enigma2/OpenWebif adresi http:// veya https:// ile başlamalı."
        }
        val host = Uri.parse(base).host?.takeIf { it.isNotBlank() }
            ?: error("Enigma2 sunucu adresi geçersiz.")
        val response = readResponse("$base/web/getallservices", source)
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(response))
        val result = ArrayList<IptvEntry>()
        var event = parser.eventType
        var currentName = ""
        var currentReference = ""
        var currentTag = ""
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase(Locale.ROOT)
                    if (currentTag == "e2service") {
                        currentName = ""
                        currentReference = ""
                    }
                }
                org.xmlpull.v1.XmlPullParser.TEXT -> {
                    when (currentTag) {
                        "e2servicename" -> currentName = parser.text?.trim().orEmpty()
                        "e2servicereference" -> currentReference = parser.text?.trim().orEmpty()
                    }
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> {
                    if (parser.name.equals("e2service", true) && currentReference.isNotBlank() &&
                        !currentReference.contains("FROM BOUQUET", true) &&
                        !currentReference.startsWith("1:7:")) {
                        val embedded = Regex("""(?i)https?%3a(?:%2f|/)(?:%2f|/)[^\s]+|https?://[^\s]+""")
                            .find(currentReference)?.value?.let { Uri.decode(it) }
                        val stream = embedded?.takeIf {
                            val uri = runCatching { Uri.parse(it) }.getOrNull()
                            uri != null && (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()
                        } ?: run {
                            val serviceRef = Uri.encode(currentReference, ":")
                            "http://$host:8001/$serviceRef"
                        }
                        if (currentName.isNotBlank()) {
                            result += IptvEntry(
                                id = "enigma2-" + currentReference.hashCode(),
                                name = currentName,
                                streamUrl = stream,
                                group = "Enigma2",
                                kind = "live",
                                versionLabel = "ENIGMA2"
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        if (result.isEmpty()) error("OpenWebif kanal listesi boş döndü. Web arayüzü erişimini, kullanıcı bilgilerini ve alıcının açık olduğunu kontrol et.")
        return result.distinctBy { it.id }
    }

    private fun stalkerPortalUrl(source: IptvSource, parameters: Map<String, String>): String {
        val base = source.address.trim().trimEnd('/')
        require(base.startsWith("http://", true) || base.startsWith("https://", true)) { "Stalker portal adresi http:// veya https:// ile başlamalı." }
        val uri = Uri.parse(base)
        require(!uri.host.isNullOrBlank()) { "Stalker portal adresi geçersiz." }
        val endpoint = if (uri.path.orEmpty().endsWith(".php", true)) base else base + "/portal.php"
        val query = parameters.entries.joinToString("&") { (key, value) -> Uri.encode(key) + "=" + Uri.encode(value) }
        return endpoint + (if (endpoint.contains('?')) "&" else "?") + query
    }

    private fun stalkerRequest(source: IptvSource, token: String, parameters: Map<String, String>): JSONObject {
        val mac = source.username.trim().uppercase(Locale.ROOT)
        require(Regex("^[0-9A-F]{2}(:[0-9A-F]{2}){5}$").matches(mac)) { "Stalker MAC adresi AA:BB:CC:DD:EE:FF biçiminde olmalı." }
        val url = stalkerPortalUrl(source, parameters + mapOf("JsHttpRequest" to "1-xml"))
        val connection = URL(url).openConnection() as HttpURLConnection
        val timeout = source.timeoutSeconds.coerceIn(5, 60) * 1000
        connection.connectTimeout = timeout
        connection.readTimeout = timeout
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", source.userAgent.ifBlank { "Mozilla/5.0 (QtEmbedded; U; Linux; C) MAG250" })
        connection.setRequestProperty("X-User-Agent", "Model: MAG250; Link: Ethernet")
        connection.setRequestProperty("Cookie", "mac=$mac; stb_lang=en; timezone=Europe%2FIstanbul")
        if (token.isNotBlank()) connection.setRequestProperty("Authorization", "Bearer $token")
        requestHeaders(source).forEach { (name, value) -> connection.setRequestProperty(name, value) }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Stalker portal HTTP $status yanıtı verdi.")
            val payload = JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
            return payload.optJSONObject("js") ?: payload
        } finally { connection.disconnect() }
    }

    private fun stalkerHandshake(source: IptvSource): String {
        val response = stalkerRequest(source, "", mapOf("type" to "stb", "action" to "handshake"))
        return response.optString("token").takeIf { it.isNotBlank() }
            ?: error("Stalker portal oturum anahtarı döndürmedi. MAC yetkisini ve portal adresini kontrol et.")
    }

    private fun stalkerData(response: JSONObject): JSONArray =
        response.optJSONArray("data")
            ?: response.optJSONObject("data")?.optJSONArray("data")
            ?: response.optJSONObject("data")?.optJSONArray("items")
            ?: JSONArray()

    private fun loadStalkerCatalog(source: IptvSource): List<IptvEntry> {
        val token = stalkerHandshake(source)
        val result = ArrayList<IptvEntry>()

        val liveResponse = stalkerRequest(source, token, mapOf(
            "type" to "itv", "action" to "get_all_channels", "force_ch_link_check" to "0"
        ))
        val live = stalkerData(liveResponse)
        for (i in 0 until live.length()) {
            val item = live.optJSONObject(i) ?: continue
            val id = item.optString("id").ifBlank { item.optString("ch_id") }
            val cmd = item.optString("cmd").ifBlank { item.optString("url") }
            if (id.isBlank() || cmd.isBlank()) continue
            result.add(IptvEntry(
                id = "stalker:" + id,
                name = item.optString("name").ifBlank { "Kanal " + id },
                streamUrl = "",
                group = item.optString("tv_genre_title").ifBlank { item.optString("genre_title", "Canlı TV") },
                logo = item.optString("logo").ifBlank { item.optString("screenshot_uri") },
                kind = "live", epgId = item.optString("xmltv_id"), description = "", sourceCommand = cmd
            ))
        }

        // VOD categories are optional: some portals expose one default category only.
        val categoryResponse = runCatching {
            stalkerRequest(source, token, mapOf("type" to "vod", "action" to "get_categories"))
        }.getOrNull()
        val categories = categoryResponse?.let { stalkerData(it) } ?: JSONArray()
        val categoryPairs = buildList {
            for (i in 0 until minOf(categories.length(), 80)) {
                val category = categories.optJSONObject(i) ?: continue
                val id = category.optString("id").ifBlank { category.optString("category_id") }
                if (id.isNotBlank()) add(id to category.optString("title").ifBlank { category.optString("name", "Filmler") })
            }
        }
        val vodCategories = if (categoryPairs.isEmpty()) listOf("0" to "Filmler") else categoryPairs
        for ((categoryId, categoryName) in vodCategories) {
            val response = runCatching {
                stalkerRequest(source, token, mapOf("type" to "vod", "action" to "get_ordered_list", "category" to categoryId, "sortby" to "added"))
            }.getOrNull() ?: continue
            val items = stalkerData(response)
            for (i in 0 until minOf(items.length(), 2500)) {
                val item = items.optJSONObject(i) ?: continue
                val id = item.optString("id").ifBlank { item.optString("movie_id") }
                val cmd = item.optString("cmd").ifBlank { item.optString("url") }
                if (id.isBlank() || cmd.isBlank()) continue
                val isSeries = item.optString("is_series") == "1" || item.optString("type").equals("series", true) || item.optString("item_type").equals("series", true)
                val info = item.optJSONObject("info") ?: item
                result.add(IptvEntry(
                    id = (if (isSeries) "stalker-series:" else "stalker-vod:") + id,
                    name = item.optString("name").ifBlank { item.optString("title") }.ifBlank { if (isSeries) "Dizi " + id else "Film " + id },
                    streamUrl = "", group = item.optString("category_name").ifBlank { categoryName },
                    logo = item.optString("screenshot_uri").ifBlank { item.optString("cover").ifBlank { item.optString("logo") } },
                    kind = if (isSeries) "series" else "movie", seriesId = if (isSeries) id else "",
                    description = info.optString("description").ifBlank { info.optString("plot") },
                    sourceCommand = cmd,
                    imdbRating = info.optString("rating"), releaseYear = info.optString("year").take(4).filter(Char::isDigit),
                    releaseDate = info.optString("releasedate"), cast = info.optString("actors").ifBlank { info.optString("cast") },
                    director = info.optString("director"), genre = info.optString("genre"), imdbId = info.optString("imdb_id")
                ))
            }
        }
        val unique = result.distinctBy { it.id }
        if (unique.isEmpty()) error("Stalker portal kanal veya VOD kataloğu döndürmedi. MAC yetkisini ve portalın MAG API desteğini kontrol et.")
        return unique
    }
    private suspend fun resolveStalkerStream(source: IptvSource, entry: IptvEntry): IptvEntry = withContext(Dispatchers.IO) {
        val isLive = entry.id.startsWith("stalker:")
        val isEpisode = entry.kind == "episode" || entry.id.startsWith("stalker-episode:")
        val validId = isLive || entry.id.startsWith("stalker-vod:") ||
            entry.id.startsWith("stalker-series:") || entry.id.startsWith("stalker-episode:")
        require(validId) { "Stalker içerik kimliği geçersiz." }
        val token = stalkerHandshake(source)
        val cmd = entry.sourceCommand.ifBlank { entry.description }
        if (cmd.isBlank()) error("Stalker yayın komutu bulunamadı. Kataloğu yenile.")
        val created = stalkerRequest(source, token, mapOf(
            "type" to if (isLive) "itv" else "vod",
            "action" to "create_link",
            "cmd" to cmd,
            "series" to if (isEpisode) "1" else "0",
            "forced_storage" to "0",
            "disable_ad" to "0"
        ))
        val raw = created.optString("cmd").ifBlank { created.optString("url") }
            .removePrefix("ffmpeg ").removePrefix("auto ").trim()
        require(raw.startsWith("http://", true) || raw.startsWith("https://", true)) {
            "Stalker portal oynatılabilir HTTP(S) bağlantısı döndürmedi."
        }
        entry.copy(streamUrl = raw)
    }
    private fun stremioEndpoint(manifestUrl: String, resourcePath: String): String {
        val clean = manifestUrl.substringBefore('?').removeSuffix("/manifest.json").trimEnd('/')
        val query = manifestUrl.substringAfter('?', "")
        return "$clean/$resourcePath" + if (query.isNotBlank()) "?$query" else ""
    }

    private suspend fun loadStremio(source: IptvSource): List<IptvEntry> = coroutineScope {
        require(source.address.startsWith("https://", true) || source.address.startsWith("http://", true)) {
            "Stremio manifest adresi http:// veya https:// ile başlamalı."
        }
        require(Uri.parse(source.address).host?.isNotBlank() == true) {
            "Stremio eklenti adresi geçerli bir sunucu adresi olmalı."
        }
        val manifest = jsonRequest(source.address, source)
        val addonName = manifest.optString("name").ifBlank { source.name }
        val catalogs = manifest.optJSONArray("catalogs") ?: JSONArray()
        if (catalogs.length() == 0) error("Bu Stremio eklentisi katalog sunmuyor; doğrudan yayın kaynağı olarak kullanılamaz.")

        data class CatalogRequest(
            val type: String,
            val catalogId: String,
            val catalogName: String,
            val genre: String? = null,
            val skip: Int = 0,
            val maxItems: Int = 100
        )

        fun stringArray(array: JSONArray?): List<String> =
            if (array == null) emptyList() else (0 until array.length())
                .map { array.optString(it).trim() }.filter { it.isNotBlank() }

        val requests = mutableListOf<CatalogRequest>()
        for (index in 0 until minOf(catalogs.length(), 12)) {
            val catalog = catalogs.optJSONObject(index) ?: continue
            val type = catalog.optString("type").ifBlank { "movie" }
            val catalogId = catalog.optString("id")
            if (catalogId.isBlank() || type !in setOf("movie", "series", "tv")) continue

            val extraDefinitions = catalog.optJSONArray("extra")
            val supported = stringArray(catalog.optJSONArray("extraSupported")).toMutableSet()
            if (extraDefinitions != null) {
                for (extraIndex in 0 until extraDefinitions.length()) {
                    extraDefinitions.optJSONObject(extraIndex)?.optString("name")
                        ?.takeIf { it.isNotBlank() }?.let(supported::add)
                }
            }
            val required = buildSet {
                val array = catalog.optJSONArray("extraRequired") ?: return@buildSet
                for (requiredIndex in 0 until array.length()) {
                    val value = array.opt(requiredIndex)
                    when (value) {
                        is String -> value.takeIf { it.isNotBlank() }?.let(::add)
                        is JSONObject -> value.optString("name").takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
            }
            // Sadece tür seçimi gerektiren katalogları da kullanabiliriz. Arama/hesap
            // kimliği gibi başka zorunlu parametreleri tahmin ederek göndermiyoruz.
            if (required.any { it != "genre" }) continue

            val supportsSkip = "skip" in supported
            val supportsGenre = "genre" in supported || "genre" in required
            val catalogName = catalog.optString("name").ifBlank { addonName }

            if (required.isEmpty()) {
                val basePages = if (supportsSkip) 3 else 1
                for (page in 0 until basePages) {
                    requests += CatalogRequest(
                        type = type,
                        catalogId = catalogId,
                        catalogName = catalogName,
                        skip = page * 100,
                        maxItems = 100
                    )
                }
            }

            if (supportsGenre) {
                val optionsFromCatalog = stringArray(catalog.optJSONArray("genres"))
                val optionsFromExtra = if (extraDefinitions == null) emptyList() else buildList {
                    for (extraIndex in 0 until extraDefinitions.length()) {
                        val definition = extraDefinitions.optJSONObject(extraIndex) ?: continue
                        if (definition.optString("name") == "genre") {
                            addAll(stringArray(definition.optJSONArray("options")))
                        }
                    }
                }
                val genreOptions = (optionsFromCatalog + optionsFromExtra).distinct()
                val selectedOptions = if (required.contains("genre") &&
                    genreOptions.all { it.matches(Regex("[0-9]{4}")) }
                ) genreOptions.take(6) else genreOptions.take(24)

                selectedOptions.forEach { genre ->
                    requests += CatalogRequest(
                        type = type,
                        catalogId = catalogId,
                        catalogName = catalogName,
                        genre = genre,
                        maxItems = 20
                    )
                }
            }
            if (requests.size >= 80) break
        }

        if (requests.isEmpty()) {
            error("Eklenti manifestinde kullanılabilir film/dizi kataloğu veya isteğe bağlı tür filtresi bulunamadı.")
        }

        fun requestUrl(request: CatalogRequest): String {
            val pathParts = buildList {
                request.genre?.let { add("genre=${Uri.encode(it)}") }
                if (request.skip > 0) add("skip=${request.skip}")
            }
            val suffix = if (pathParts.isEmpty()) ".json" else "/" + pathParts.joinToString("/") + ".json"
            return stremioEndpoint(
                source.address,
                "catalog/${request.type}/${Uri.encode(request.catalogId)}$suffix"
            )
        }

        // Katalog çağrıları sınırlı paralellikle yapılır; TV ana ekranının tek tek 40
        // HTTP isteğini seri şekilde beklemesi engellenir.
        val semaphore = Semaphore(4)
        val responses = requests.map { request ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    runCatching { jsonRequest(requestUrl(request), source) }
                        .getOrNull()?.let { request to it }
                }
            }
        }.awaitAll().filterNotNull()

        val result = ArrayList<IptvEntry>()
        for ((request, response) in responses) {
            val metas = response.optJSONArray("metas") ?: continue
            for (metaIndex in 0 until minOf(metas.length(), request.maxItems)) {
                val meta = metas.optJSONObject(metaIndex) ?: continue
                val id = meta.optString("id")
                val title = meta.optString("name")
                if (id.isBlank() || title.isBlank()) continue
                val contentType = meta.optString("type").ifBlank { request.type }
                val kind = when (contentType) {
                    "series" -> "series"
                    "tv" -> "live"
                    else -> "movie"
                }
                val year = meta.optString("releaseInfo").take(4).filter(Char::isDigit)
                    .ifBlank { meta.optString("year").take(4).filter(Char::isDigit) }
                val genres = meta.optJSONArray("genres")?.let { array ->
                    (0 until array.length()).map { array.optString(it).trim() }
                        .filter { it.isNotBlank() }.distinct().joinToString(" • ")
                }.orEmpty()
                result.add(IptvEntry(
                    id = "stremio:$contentType:$id",
                    name = title,
                    streamUrl = "",
                    group = request.catalogName,
                    logo = meta.optString("poster").ifBlank { meta.optString("background") },
                    kind = kind,
                    description = meta.optString("description").ifBlank { meta.optString("overview") },
                    imdbRating = meta.optString("imdbRating"),
                    releaseYear = year,
                    genre = genres,
                    imdbId = id.takeIf { it.startsWith("tt") }.orEmpty(),
                    seriesId = id,
                    epgId = contentType
                ))
            }
        }
        if (result.isEmpty()) error("Stremio manifest okundu ancak desteklenen film, dizi veya TV kataloğu bulunamadı.")
        result.distinctBy { it.id }.take(2000)
    }

    suspend fun resolvePortalStream(source: IptvSource, entry: IptvEntry): IptvEntry =
        if (source.type == "stalker") resolveStalkerStream(source, entry) else resolveStremioStream(source, entry)

    suspend fun resolveStremioStream(source: IptvSource, entry: IptvEntry): IptvEntry =
        withContext(Dispatchers.IO) {
            val parts = entry.id.split(":", limit = 3)
            require(parts.size == 3 && parts[0] == "stremio") { "Stremio içerik kimliği geçersiz." }
            val type = parts[1]
            val contentId = parts[2]
            val url = stremioEndpoint(source.address, "stream/$type/${Uri.encode(contentId)}.json")
            val response = jsonRequest(url, source)
            val streams = response.optJSONArray("streams") ?: JSONArray()
            val selected = (0 until streams.length()).asSequence()
                .mapNotNull { streams.optJSONObject(it) }
                .firstOrNull { candidate ->
                    val stream = candidate.optString("url")
                    stream.startsWith("https://", true) || stream.startsWith("http://", true)
                } ?: error("Eklenti bu içerik için doğrudan HTTP(S) yayını döndürmedi. Harici bağlantı veya P2P akışı otomatik oynatılamaz.")
            entry.copy(streamUrl = selected.optString("url"), versionLabel = selected.optString("name"))
        }

    suspend fun loadStremioEpisodes(source: IptvSource, series: IptvEntry): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            val url = stremioEndpoint(source.address, "meta/series/${Uri.encode(series.seriesId)}.json")
            val response = jsonRequest(url, source)
            val meta = response.optJSONObject("meta") ?: response
            val videos = meta.optJSONArray("videos") ?: JSONArray()
            buildList {
                for (i in 0 until minOf(videos.length(), 500)) {
                    val video = videos.optJSONObject(i) ?: continue
                    val id = video.optString("id")
                    if (id.isBlank()) continue
                    val season = video.optInt("season", 0)
                    val episode = video.optInt("episode", i + 1)
                    add(IptvEntry(
                        id = "stremio:series:$id",
                        name = video.optString("title").ifBlank { "Bölüm $episode" },
                        streamUrl = "",
                        group = "Sezon $season",
                        logo = video.optString("thumbnail").ifBlank { series.logo },
                        kind = "episode",
                        seriesId = series.seriesId,
                        description = video.optString("overview"),
                        epgId = "series"
                    ))
                }
            }
        }

    suspend fun loadEpg(source: IptvSource): List<IptvProgram> = withContext(Dispatchers.IO) {
        if (source.epgUrl.isBlank()) return@withContext emptyList()
        val xml = downloadText(source.epgUrl, source)
        val parser = android.util.Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val result = ArrayList<IptvProgram>()
        var channel = ""
        var title = ""
        var start = ""
        var stop = ""
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "programme" -> {
                        channel = parser.getAttributeValue(null, "channel").orEmpty()
                        start = parser.getAttributeValue(null, "start").orEmpty()
                        stop = parser.getAttributeValue(null, "stop").orEmpty()
                        title = ""
                    }
                    "title" -> if (channel.isNotBlank()) title = parser.nextText().trim()
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name.equals("programme", true)) {
                    val startMs = parseXmlTvDate(start)
                    val endMs = parseXmlTvDate(stop)
                    if (channel.isNotBlank() && title.isNotBlank() && startMs != null && endMs != null && endMs > startMs) {
                        result.add(IptvProgram(channel, title, startMs, endMs, source.id))
                    }
                    channel = ""
                }
            }
            event = parser.next()
        }
        result
    }

    private fun parseXmlTvDate(value: String): Long? = runCatching {
        val normalized = value.trim()
        val hasZone = normalized.length >= 19 && normalized.substring(14).trim().matches(Regex("[+-]\\d{4}"))
        val format = if (hasZone) SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
        else SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
        format.parse(normalized)?.time
    }.getOrNull()

    fun downloadText(address: String, source: IptvSource? = null): String {
        require(address.startsWith("http://", true) || address.startsWith("https://", true)) {
            "M3U adresi http:// veya https:// ile başlamalı."
        }
        val connection = URL(address).openConnection() as HttpURLConnection
        val timeout = (source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000
        connection.connectTimeout = timeout
        connection.readTimeout = timeout
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", source?.userAgent?.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_USER_AGENT)
        connection.setRequestProperty("Accept", "application/vnd.apple.mpegurl, application/x-mpegURL, application/json, text/plain, */*")
        source?.let { requestHeaders(it) }?.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Liste sunucusu HTTP " + status + " yanıtı verdi.")
            require(connection.url.protocol.equals("http", true) || connection.url.protocol.equals("https", true)) {
                "Yönlendirme güvenli olmayan bir bağlantı türüne gidiyor."
            }
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 50 * 1024 * 1024) error("M3U dosyası 50 MB sınırını aşıyor.")
                    out.write(buffer, 0, count)
                }
            }
            return out.toString("UTF-8")
        } finally {
            connection.disconnect()
        }
    }

    private fun parseImportedBytes(bytes: ByteArray, baseAddress: String = ""): List<IptvEntry> {
        require(bytes.size <= 50 * 1024 * 1024) { "Liste dosyası 50 MB sınırını aşıyor." }
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (text.lineSequence().any { it.trimStart().startsWith("#SERVICE ", true) }) {
            return parseEnigma2Bouquet(text)
        }
        if (text.startsWith("PK")) {
            java.util.zip.ZipInputStream(bytes.inputStream()).use { archive ->
                var entry = archive.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.substringAfterLast('.', "").lowercase() in setOf("m3u", "m3u8", "json", "txt", "tv", "radio")) {
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = archive.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 50 * 1024 * 1024) { "ZIP içindeki liste 50 MB sınırını aşıyor." }
                            out.write(buffer, 0, count)
                        }
                        val imported = out.toString("UTF-8").removePrefix("\uFEFF").trim()
                        return when {
                            entry.name.substringAfterLast('.', "").lowercase() in setOf("tv", "radio") ||
                                imported.lineSequence().any { it.trimStart().startsWith("#SERVICE ", true) } -> parseEnigma2Bouquet(imported)
                            entry.name.substringAfterLast('.', "").equals("json", true) ||
                                imported.startsWith("{") || imported.startsWith("[") -> parseJsonPlaylist(imported, baseAddress)
                            else -> parsePlaylist(imported, baseAddress)
                        }
                    }
                    archive.closeEntry()
                    entry = archive.nextEntry
                }
            }
            error("ZIP içinde desteklenen M3U veya JSON listesi bulunamadı.")
        }
        return if (text.startsWith("{") || text.startsWith("[")) parseJsonPlaylist(text, baseAddress)
        else parsePlaylist(text, baseAddress)
    }

    /**
     * Enigma2 bouquet (.tv/.radio) dosyaları: yalnızca satırda gerçek HTTP(S) akış
     * adresi bulunan servis referanslarını içe aktarır. DVB servis kimliklerini
     * rastgele URL'ye dönüştürmez; bunlar ayrıca tuner/receiver bağlamı gerektirir.
     */
    private fun parseEnigma2Bouquet(text: String): List<IptvEntry> {
        val result = ArrayList<IptvEntry>()
        var pendingName = ""
        var index = 0
        val streamPattern = Regex("""(?i)https?%3a(?:%2f|/)(?:%2f|/)[^\s]+|https?://[^\s]+""")
        text.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("\uFEFF")
            when {
                line.startsWith("#DESCRIPTION ", true) -> {
                    pendingName = line.substringAfter(' ').trim()
                }
                line.startsWith("#SERVICE ", true) -> {
                    val reference = line.substringAfter(' ').trim()
                    val match = streamPattern.find(reference)
                    if (match != null) {
                        val stream = Uri.decode(match.value)
                            .trimEnd(',', ';', ')', ']', '"', '\'')
                        val uri = runCatching { Uri.parse(stream) }.getOrNull()
                        if (uri != null && (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) && !uri.host.isNullOrBlank()) {
                            index++
                            val fallbackName = uri.lastPathSegment?.substringBefore('?')
                                ?.substringBeforeLast('.')?.replace(Regex("[-_]+"), " ")
                                ?.ifBlank { "Enigma2 Kanal $index" } ?: "Enigma2 Kanal $index"
                            result += IptvEntry(
                                id = "enigma2-" + stream.hashCode(),
                                name = pendingName.ifBlank { fallbackName },
                                streamUrl = stream,
                                group = "Enigma2 Bouquet",
                                kind = "live",
                                versionLabel = uri.lastPathSegment.orEmpty().substringAfterLast('.', "")
                                    .uppercase(Locale.ROOT).ifBlank { "AKIŞ" }
                            )
                        }
                    }
                    pendingName = ""
                }
            }
        }
        if (result.isEmpty()) error("Enigma2 bouquet dosyasında doğrudan HTTP(S) yayın adresi bulunamadı. DVB servis referansları tek başına akış URL'si değildir.")
        return result.distinctBy { it.streamUrl }
    }

    /** GitHub ve GitLab dosya sayfalarını doğrudan indirilebilir ham dosya adreslerine dönüştürür. */
internal fun normalizeCommunityPlaylistAddress(input: String): String {
    val value = input.trim()
    if (value.isBlank()) return value

    val github = Regex(
        """^https?://github\.com/([^/]+)/([^/]+)/(?:blob|raw)/([^/]+)/(.+?)(?:\?.*)?$""",
        RegexOption.IGNORE_CASE
    ).matchEntire(value)
    if (github != null) {
        val (owner, repo, branch, filePath) = github.destructured
        return "https://raw.githubusercontent.com/" + owner + "/" + repo + "/" + branch + "/" + filePath
    }

    // GitLab dosya görünümü: /-/blob/ yolunu doğrudan indirilebilir /-/raw/ yoluna çevir.
    val gitlab = Regex(
        """^(https?://gitlab\.com/.+?)/-/blob/([^/]+)/(.+?)(?:\?.*)?$""",
        RegexOption.IGNORE_CASE
    ).matchEntire(value)
    if (gitlab != null) {
        val (projectUrl, branch, filePath) = gitlab.destructured
        return projectUrl + "/-/raw/" + branch + "/" + filePath
    }

    // Kısa biçim: sahip/depo@dal/liste.m3u veya sahip/depo/liste.m3u (varsayılan dal: main).
    val shorthand = Regex("""^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:@([A-Za-z0-9_.-]+))?/(.+)$""").matchEntire(value)
    if (shorthand != null) {
        val (owner, repo, branch, filePath) = shorthand.destructured
        if (filePath.substringAfterLast('/').contains('.')) {
            return "https://raw.githubusercontent.com/" + owner + "/" + repo + "/" +
                (if (branch.isBlank()) "main" else branch) + "/" + filePath
        }
    }
    return value
}
private fun parsePlaylist(text: String, baseAddress: String = ""): List<IptvEntry> {
        val normalized = text.trim().removePrefix("\uFEFF")
        val preview = normalized.take(240).lowercase(Locale.ROOT)
        if (preview.startsWith("<!doctype html") || preview.startsWith("<html") || preview.startsWith("<head")) {
            error("Kaynak M3U yerine HTML sayfası döndürdü. Cloudflare Worker yanıtını, erişim kuralını ve yönlendirmeyi kontrol et.")
        }
        val parsed: List<IptvEntry> = when {
            normalized.startsWith("#EXTM3U", true) ||
                normalized.lineSequence().any { it.trim().startsWith("#EXTINF", true) } ->
                runCatching { parseM3u(normalized, baseAddress) }.getOrNull()
                    ?: parsePlainTextPlaylist(normalized)
                    ?: error("M3U içinde oynatılabilir yayın URL'si bulunamadı.")
            normalized.startsWith("{") || normalized.startsWith("[") -> parseJsonPlaylist(normalized, baseAddress)
            else -> parsePlainTextPlaylist(normalized)
                ?: error("TXT listesinde geçerli http:// veya https:// yayın adresi bulunamadı.")
        }
        if (parsed.isEmpty()) {
            error("Liste başlığı okundu ancak oynatılabilir yayın adresi bulunamadı. M3U içindeki #EXTINF ve URL satırlarını kontrol et.")
        }
        return parsed
    }


    /** Plain TXT playlists: one URL per line, or name|URL / name,URL rows. */
    private fun parsePlainTextPlaylist(text: String): List<IptvEntry>? {
        fun isHttp(value: String) =
            value.startsWith("http://", true) || value.startsWith("https://", true)

        val rows = text.lineSequence()
            .map { it.trim().removeSurrounding("\"") }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .toList()
        if (rows.isEmpty()) return null

        val result = rows.mapIndexedNotNull { index, row ->
            val pair = when {
                row.contains('|') -> row.split('|', limit = 2).map { it.trim() }
                row.contains(',') && !isHttp(row.substringBefore(',')) ->
                    row.split(',', limit = 2).map { it.trim() }
                else -> listOf(row)
            }
            val url = when {
                pair.size == 1 && isHttp(pair[0]) -> pair[0]
                pair.size == 2 && isHttp(pair[1]) -> pair[1]
                pair.size == 2 && isHttp(pair[0]) -> pair[0]
                else -> return@mapIndexedNotNull null
            }
            val title = when {
                pair.size == 2 && isHttp(pair[1]) -> pair[0]
                pair.size == 2 && isHttp(pair[0]) -> pair[1]
                else -> Uri.parse(url).lastPathSegment.orEmpty().ifBlank { "Yayın" }
            }.ifBlank { "Yayın" }
            val ext = Uri.parse(url).path.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)
            val explicitHint = when {
                title.startsWith("Film:", true) || title.startsWith("Movie:", true) -> "movie"
                title.startsWith("Dizi:", true) || title.startsWith("Series:", true) -> "series"
                else -> ""
            }
            val kind = classifyHomeMediaKind(explicitHint, "", title, url)
            IptvEntry(
                id = "txt-" + index + "-" + url.hashCode(),
                name = title,
                streamUrl = url,
                group = "TXT listesi",
                kind = kind,
                versionLabel = ext.uppercase(Locale.ROOT)
            )
        }
        return result.takeIf { it.isNotEmpty() }
    }

    /**
     * Kanal adında/kategorisinde geçen 'Dizi' veya 'Film' kelimesi tek başına içerik türü değildir.
     * Önce açık tür ve Xtream URL yolu, sonra canlı akış uzantısı, en son VOD kategorisi değerlendirilir.
     */
    private fun classifyHomeMediaKind(typeHint: String, group: String, name: String, rawUrl: String): String {
        val hint = typeHint.trim().lowercase(Locale.ROOT).replace('_', ' ').replace('-', ' ')
        val groupText = group.trim().lowercase(Locale.ROOT).replace('_', ' ').replace('-', ' ')
        val cleanUrl = rawUrl.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val path = runCatching { Uri.parse(cleanUrl).path.orEmpty() }.getOrDefault(cleanUrl)
        val extension = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (hint in setOf("live", "channel", "tv", "tv channel", "linear", "canli", "canlı")) return "live"
        if (hint in setOf("movie", "film", "vod", "video on demand")) return "movie"
        if (hint in setOf("series", "tv show", "show", "episode", "season", "dizi")) return "series"
        if (Regex("(^|/)live(/|$)").containsMatchIn(path)) return "live"
        if (Regex("(^|/)movie(/|$)").containsMatchIn(path)) return "movie"
        if (Regex("(^|/)series(/|$)").containsMatchIn(path)) return "series"
        if (extension in setOf("ts", "m3u8", "aac", "mp3", "mpd")) return "live"
        if (Regex("(?i)(^|[ ._-])(S[0-9]{1,2}E[0-9]{1,3}|[0-9]{1,2}x[0-9]{1,3})([ ._-]|$)").containsMatchIn(name)) return "series"
        val isSeriesGroup = listOf("series", "dizi", "season", "sezon", "tv show").any { groupText.contains(it) }
        val isMovieGroup = listOf("movie", "film", "filmler", "vod", "sinema", "video on demand").any { groupText.contains(it) }
        val videoExtension = extension in setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "webm")
        if (isSeriesGroup && (videoExtension || extension.isBlank() || extension == "php")) return "series"
        if (isMovieGroup && (videoExtension || extension.isBlank() || extension == "php")) return "movie"
        if (videoExtension) return "movie"
        return "live"
    }
/** M3U/JSON logoları göreli verilmişse kaynak adresine göre mutlaklaştır. */
    private fun resolvePlaylistLogo(baseAddress: String, rawLogo: String): String {
        val logo = rawLogo.trim()
        if (logo.isBlank()) return ""
        if (logo.startsWith("https://", true) || logo.startsWith("http://", true)) return logo
        if (baseAddress.isBlank()) return logo
        return runCatching {
            val resolved = URL(URL(baseAddress), logo)
            if (resolved.protocol.equals("http", true) || resolved.protocol.equals("https", true)) resolved.toString() else ""
        }.getOrDefault(logo)
    }

        private fun parseJsonPlaylist(text: String, baseAddress: String = ""): List<IptvEntry> {
        val root: Any = try {
            if (text.trimStart().startsWith("[")) JSONArray(text) else JSONObject(text)
        } catch (_: Exception) { error("JSON biçimi geçersiz veya eksik.") }
        val result = ArrayList<IptvEntry>()
        val visited = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>())
        fun field(obj: JSONObject, keys: List<String>): String {
            for (key in keys) {
                val value = obj.opt(key)
                if (value is String && value.isNotBlank() && value != "null") return value.trim()
                if (value is Number) return value.toString()
            }
            return ""
        }
        fun walk(value: Any, inheritedGroup: String = "", depth: Int = 0) {
            if (depth > 12 || result.size >= 100000 || !visited.add(value)) return
            when (value) {
                is JSONArray -> for (i in 0 until value.length()) {
                    val child = value.opt(i) ?: continue
                    if (child is JSONObject || child is JSONArray) walk(child, inheritedGroup, depth + 1)
                }
                is JSONObject -> {
                    val group = field(value, listOf("group-title", "group", "category", "category_name", "genre", "folder", "section", "country", "region")).ifBlank { inheritedGroup }
                    val name = field(value, listOf("name", "title", "channel_name", "stream_name", "label", "displayName"))
                    val url = field(value, listOf("url", "stream_url", "streamUrl", "link", "file", "play_url", "playUrl", "src", "source"))
                    val logo = field(value, listOf("tvg-logo", "logo", "icon", "thumbnail", "poster", "cover", "image"))
                    val quality = field(value, listOf("quality", "resolution", "format"))
                    val channelId = field(value, listOf("channel", "channel_id", "tvg-id", "tvg_id", "epg_id"))
                    val hint = field(value, listOf("type", "kind", "media_type", "content_type")).lowercase()
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        val kind = classifyHomeMediaKind(hint, group, name, url)
                        result.add(IptvEntry(
                            id = "json-" + result.size + "-" + url.hashCode(),
                            name = name.ifBlank { url.substringAfterLast('/').substringBefore('?').ifBlank { "İçerik " + (result.size + 1) } },
                            streamUrl = url, group = group, logo = resolvePlaylistLogo(baseAddress, logo), kind = kind,
                            description = field(value, listOf("description", "plot", "overview", "summary")),
                            versionLabel = quality,
                            epgId = channelId
                        ))
                    }
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val child = value.opt(key) ?: continue
                        if (child is JSONObject || child is JSONArray) {
                            val nextGroup = if (key.lowercase() in setOf("channels", "live", "movies", "vod", "series", "items", "streams", "data", "results")) group else key
                            walk(child, nextGroup, depth + 1)
                        }
                    }
                }
            }
        }
        walk(root)
        if (result.isEmpty()) error("JSON okundu ancak yayın URL'si bulunamadı. name/title ve url/stream_url/link alanları aranır.")
        return normalizeSeriesEpisodes(result.distinctBy { it.streamUrl })
    }

    /** Playlist içindeki S01E02 ve 1x02 adlarını dizi, sezon ve bölüm yapısına dönüştürür. */
    private fun normalizeSeriesEpisodes(entries: List<IptvEntry>): List<IptvEntry> {
        data class ParsedEpisode(val entry: IptvEntry, val title: String, val season: Int, val episode: Int)
        val patterns = listOf(
            Regex("(?i)^(.+?)[ ._-]+S([0-9]{1,2})E([0-9]{1,3}).*$"),
            Regex("(?i)^(.+?)[ ._-]+([0-9]{1,2})x([0-9]{1,3}).*$"),
            Regex("(?i)^(.+?)[ ._-]+(?:Sezon|Season)[ ]*([0-9]{1,2})[ ._-]*(?:Bölüm|Bolum|Episode|Ep)[ ]*([0-9]{1,3}).*$")
        )
        val grouped = linkedMapOf<String, MutableList<ParsedEpisode>>()
        entries.forEach { entry ->
            if (entry.kind != "series" || entry.streamUrl.isBlank()) return@forEach
            val match = patterns.firstNotNullOfOrNull { it.find(entry.name) } ?: return@forEach
            val title = match.groupValues[1].trim().trim('-', '_', '.', ' ')
            val season = match.groupValues[2].toIntOrNull() ?: return@forEach
            val episode = match.groupValues[3].toIntOrNull() ?: return@forEach
            if (title.isBlank()) return@forEach
            val key = title.lowercase(Locale.ROOT)
            grouped.getOrPut(key) { mutableListOf() }.add(ParsedEpisode(entry, title, season, episode))
        }
        if (grouped.isEmpty()) return entries
        val convertedIds = grouped.values.flatten().map { it.entry.id }.toSet()
        val output = entries.filterNot { it.id in convertedIds }.toMutableList()
        grouped.forEach { (key, episodes) ->
            val first = episodes.first().entry
            val seriesId = "playlist-series-" + key.hashCode()
            output += IptvEntry(id = seriesId, name = episodes.first().title, streamUrl = "", group = first.group.ifBlank { "Diziler" }, logo = first.logo, kind = "series", seriesId = seriesId, description = first.description)
            episodes.sortedWith(compareBy<ParsedEpisode> { it.season }.thenBy { it.episode }).forEach { parsed ->
                output += parsed.entry.copy(kind = "episode", seriesId = seriesId, group = "Sezon ${parsed.season}")
            }
        }
        return output
    }

    private fun parseM3u(text: String, baseAddress: String = ""): List<IptvEntry> {
        val result = ArrayList<IptvEntry>()
        var info = ""
        var group = ""
        var logo = ""
        var tvgId = ""
        var channelName = ""
        val attrRegex = Regex("""([\w-]+)\s*=\s*["']([^"']*)["']""")
        text.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("\uFEFF")
            when {
                line.startsWith("#EXTINF", true) -> {
                    info = line
                    val comma = line.lastIndexOf(',')
                    channelName = if (comma >= 0) line.substring(comma + 1).trim()
                    else line.substringAfterLast(' ')
                    val attrs = attrRegex.findAll(line).associate {
                        it.groupValues[1].lowercase() to it.groupValues[2]
                    }
                    group = attrs["group-title"].orEmpty()
                    logo = attrs["tvg-logo"].orEmpty()
                    tvgId = attrs["tvg-id"].orEmpty()
                }
                line.isNotBlank() && !line.startsWith("#") && info.isNotBlank() -> {
                    // Bazı M3U kaynakları VOD/dizi türünü URL uzantısında değil EXTINF
                    // niteliklerinde belirtir; bu bilgileri de sınıflandırmaya dahil et.
                    val metadata = attrRegex.findAll(info).associate {
                        it.groupValues[1].lowercase(Locale.ROOT) to it.groupValues[2].lowercase(Locale.ROOT)
                    }
                    val typeHint = listOf("type", "tvg-type", "media-type", "content-type", "kind")
                        .mapNotNull { metadata[it] }.joinToString(" ")
                    val kind = classifyHomeMediaKind(typeHint, group, channelName, line)
                    val extension = line.substringBefore('?').substringBefore('#')
                        .substringAfterLast('.', "").takeIf { it.length <= 8 }.orEmpty()
                    result.add(
                        IptvEntry(
                            id = "m3u-" + result.size + "-" + line.hashCode(),
                            name = channelName.ifBlank { line.substringAfterLast('/') },
                            streamUrl = line,
                            group = group,
                            logo = resolvePlaylistLogo(baseAddress, logo),
                            kind = kind,
                            epgId = tvgId,
                            versionLabel = extension.uppercase().ifBlank { "Akış" }
                        )
                    )
                    info = ""
                    group = ""
                    logo = ""
                    channelName = ""
                }
            }
        }
        if (result.isEmpty()) {
            error("M3U dosyasında #EXTINF sonrasında http:// veya https:// yayın adresi bulunamadı.")
        }
        return normalizeSeriesEpisodes(result)
    }

    private fun xtreamUrl(source: IptvSource, action: String? = null): String {
        val credentials = "username=" + Uri.encode(source.username) +
            "&password=" + Uri.encode(source.password)
        val actionPart = action?.let { "&action=" + Uri.encode(it) }.orEmpty()
        return source.address.trimEnd('/') + "/player_api.php?" + credentials + actionPart
    }

    private fun readResponse(address: String, source: IptvSource): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        val timeout = source.timeoutSeconds.coerceIn(5, 60) * 1000
        connection.connectTimeout = timeout
        connection.readTimeout = timeout
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", source.userAgent.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_USER_AGENT)
        requestHeaders(source).forEach { (name, value) -> connection.setRequestProperty(name, value) }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("IPTV sunucusu HTTP " + status + " yanıtı verdi.")
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 32 * 1024 * 1024) error("Sunucu yanıtı çok büyük.")
                    out.write(buffer, 0, count)
                }
            }
            return out.toString("UTF-8")
        } finally {
            connection.disconnect()
        }
    }

    private fun readResponseBytes(address: String, source: IptvSource): ByteArray {
        val connection = URL(address).openConnection() as HttpURLConnection
        val timeout = source.timeoutSeconds.coerceIn(5, 60) * 1000
        connection.connectTimeout = timeout
        connection.readTimeout = timeout
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", source.userAgent.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_USER_AGENT)
        requestHeaders(source).forEach { (name, value) -> connection.setRequestProperty(name, value) }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Kaynak sunucusu HTTP $status yanıtı verdi.")
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 50 * 1024 * 1024) error("İndirilen arşiv 50 MB sınırını aşıyor.")
                    out.write(buffer, 0, count)
                }
            }
            return out.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

    private fun jsonRequest(address: String, source: IptvSource): JSONObject = JSONObject(readResponse(address, source))
    private fun arrayRequest(source: IptvSource, action: String): JSONArray =
        JSONArray(readResponse(xtreamUrl(source, action), source))

    private fun loadXtream(source: IptvSource): List<IptvEntry> {
        require(source.address.startsWith("http://", true) || source.address.startsWith("https://", true)) {
            "Xtream sunucu adresi http:// veya https:// ile başlamalı."
        }
        val auth = jsonRequest(xtreamUrl(source), source)
        val userInfo = auth.optJSONObject("user_info")
        if (auth.optInt("auth", 1) == 0 ||
            userInfo?.optString("status")?.equals("Disabled", true) == true
        ) error("Xtream hesabı etkin değil veya kullanıcı bilgileri hatalı.")

        val live = arrayRequest(source, "get_live_streams")
        val movies = arrayRequest(source, "get_vod_streams")
        val series = arrayRequest(source, "get_series")
        val result = ArrayList<IptvEntry>(live.length() + movies.length() + series.length())

        for (i in 0 until live.length()) {
            val item = live.optJSONObject(i) ?: continue
            val id = item.optString("stream_id")
            if (id.isBlank()) continue
            val extension = item.optString("container_extension").ifBlank { "ts" }
            result.add(
                IptvEntry(
                    id = "live-" + id,
                    name = item.optString("name", "Kanal " + id),
                    streamUrl = source.address.trimEnd('/') + "/live/" +
                        Uri.encode(source.username) + "/" + Uri.encode(source.password) +
                        "/" + id + "." + extension,
                    group = item.optString("category_name", "Canlı TV"),
                    logo = item.optString("stream_icon"),
                    kind = "live",
                    epgId = item.optString("epg_channel_id")
                )
            )
        }
        for (i in 0 until movies.length()) {
            val item = movies.optJSONObject(i) ?: continue
            val id = item.optString("stream_id")
            if (id.isBlank()) continue
            val extension = item.optString("container_extension").ifBlank { "mp4" }
            val info = item.optJSONObject("info") ?: JSONObject()
            result.add(
                IptvEntry(
                    id = "movie-" + id,
                    name = item.optString("name", "Film " + id),
                    streamUrl = source.address.trimEnd('/') + "/movie/" +
                        Uri.encode(source.username) + "/" + Uri.encode(source.password) +
                        "/" + id + "." + extension,
                    group = item.optString("category_name", "Filmler"),
                    logo = item.optString("stream_icon"),
                    kind = "movie",
                    description = info.optString("plot").ifBlank { item.optString("plot") },
                    versionLabel = listOf(
                        extension.uppercase(),
                        info.optString("video"),
                        info.optString("audio")
                    ).filter { it.isNotBlank() && it != "null" }.distinct().joinToString(" · "),
                    imdbRating = info.optString("rating").ifBlank { info.optString("imdb_rating") }
                        .ifBlank { item.optString("rating") },
                    releaseYear = (info.optString("releasedate").ifBlank { item.optString("releaseDate") })
                        .take(4).filter { it.isDigit() },
                    releaseDate = info.optString("releasedate").ifBlank { item.optString("releaseDate") },
                    cast = info.optString("cast").ifBlank { item.optString("cast") },
                    director = info.optString("director").ifBlank { item.optString("director") },
                    genre = info.optString("genre").ifBlank { item.optString("genre") },
                    imdbId = info.optString("imdb_id").ifBlank { item.optString("imdb_id") }
                )
            )
        }
        for (i in 0 until series.length()) {
            val item = series.optJSONObject(i) ?: continue
            val id = item.optString("series_id")
            if (id.isBlank()) continue
            val info = item.optJSONObject("info") ?: JSONObject()
            result.add(
                IptvEntry(
                    id = "series-" + id,
                    name = item.optString("name", "Dizi " + id),
                    streamUrl = "",
                    group = item.optString("category_name", "Diziler"),
                    logo = item.optString("cover"),
                    kind = "series",
                    seriesId = id,
                    description = info.optString("plot").ifBlank { item.optString("plot") },
                    imdbRating = info.optString("rating").ifBlank { info.optString("imdb_rating") }
                        .ifBlank { item.optString("rating") },
                    releaseYear = (info.optString("releaseDate").ifBlank { item.optString("releaseDate") })
                        .take(4).filter { it.isDigit() },
                    releaseDate = info.optString("releaseDate").ifBlank { item.optString("releaseDate") },
                    cast = info.optString("cast").ifBlank { item.optString("cast") },
                    director = info.optString("director").ifBlank { item.optString("director") },
                    genre = info.optString("genre").ifBlank { item.optString("genre") },
                    imdbId = info.optString("imdb_id").ifBlank { item.optString("imdb_id") }
                )
            )
        }
        return result
    }

    private fun loadStalkerEpisodes(source: IptvSource, seriesId: String): List<IptvEntry> {
        val cleanId = seriesId.removePrefix("stalker-series:")
        require(cleanId.isNotBlank()) { "Stalker dizi kimliği geçersiz." }
        val token = stalkerHandshake(source)
        val responses = listOf(
            mapOf("type" to "series", "action" to "get_ordered_list", "category" to cleanId),
            mapOf("type" to "vod", "action" to "get_ordered_list", "category" to cleanId)
        )
        val data = responses.asSequence().mapNotNull { parameters ->
            runCatching { stalkerData(stalkerRequest(source, token, parameters)) }.getOrNull()
        }.firstOrNull { it.length() > 0 } ?: JSONArray()
        val result = ArrayList<IptvEntry>()
        for (i in 0 until minOf(data.length(), 1500)) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").ifBlank { item.optString("episode_id") }
            val cmd = item.optString("cmd").ifBlank { item.optString("url") }
            if (id.isBlank() || cmd.isBlank()) continue
            val season = item.optString("season").ifBlank { item.optString("season_number", "1") }
            val episode = item.optString("episode").ifBlank { item.optString("episode_number", (i + 1).toString()) }
            result.add(IptvEntry(
                id = "stalker-episode:" + id,
                name = item.optString("name").ifBlank { item.optString("title") }.ifBlank { "Bölüm " + episode },
                streamUrl = "",
                group = "Sezon " + season,
                logo = item.optString("screenshot_uri").ifBlank { item.optString("logo") },
                kind = "episode",
                seriesId = cleanId,
                description = "",
                sourceCommand = cmd,
                releaseYear = item.optString("year").take(4).filter(Char::isDigit)
            ))
        }
        if (result.isEmpty()) error("Stalker portal bu dizi için bölüm listesi döndürmedi veya portal dizi API'sini desteklemiyor.")
        return result
    }

    suspend fun loadEpisodes(source: IptvSource, seriesId: String): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            if (source.type == "stalker") return@withContext loadStalkerEpisodes(source, seriesId)
            val url = xtreamUrl(source, "get_series_info") + "&series_id=" + Uri.encode(seriesId)
            val data = jsonRequest(url, source)
            val episodes = data.optJSONObject("episodes") ?: return@withContext emptyList()
            val result = ArrayList<IptvEntry>()
            val seasons = episodes.keys()
            while (seasons.hasNext()) {
                val seasonKey = seasons.next()
                val items = episodes.optJSONArray(seasonKey) ?: continue
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    val extension = item.optString("container_extension").ifBlank { "mp4" }
                    result.add(
                        IptvEntry(
                            id = "episode-" + id,
                            name = item.optString("title", "Bölüm " + id),
                            streamUrl = source.address.trimEnd('/') + "/series/" +
                                Uri.encode(source.username) + "/" + Uri.encode(source.password) +
                                "/" + id + "." + extension,
                            group = "Sezon " + seasonKey,
                            kind = "episode",
                            description = item.optJSONObject("info")?.optString("plot").orEmpty(),
                            imdbRating = item.optJSONObject("info")?.optString("rating").orEmpty(),
                            releaseYear = item.optJSONObject("info")?.optString("releasedate").orEmpty().take(4).filter { it.isDigit() },
                            releaseDate = item.optJSONObject("info")?.optString("releasedate").orEmpty(),
                            cast = item.optJSONObject("info")?.optString("cast").orEmpty(),
                            director = item.optJSONObject("info")?.optString("director").orEmpty(),
                            genre = item.optJSONObject("info")?.optString("genre").orEmpty(),
                            imdbId = item.optJSONObject("info")?.optString("imdb_id").orEmpty(),
                            versionLabel = listOf(
                                extension.uppercase(),
                                item.optJSONObject("info")?.optString("video").orEmpty()
                            ).filter { it.isNotBlank() && it != "null" }.distinct().joinToString(" · ")
                        )
                    )
                }
            }
            result
        }
}


private data class IptvGenre(val id: String, val title: String, val emoji: String, val terms: List<String>)
private data class IptvCountry(val id: String, val title: String, val flag: String, val terms: List<String>)

private val iptvLiveGenres = listOf(
    IptvGenre("national", "Ulusal", "🇹🇷", listOf("ulusal", "national", "yerel", "ulusal kanal")),
    IptvGenre("sports", "Spor", "⚽", listOf("spor", "sport", "sports", "football", "futbol")),
    IptvGenre("news", "Haber", "📰", listOf("haber", "news", "son dakika")),
    IptvGenre("series", "Dizi", "🎭", listOf("dizi", "series", "drama", "serial")),
    IptvGenre("films", "Film", "🎬", listOf("film", "movie", "sinema", "cinema")),
    IptvGenre("documentary", "Belgesel", "🌍", listOf("belgesel", "documentary", "docu")),
    IptvGenre("kids", "Çocuk", "🧸", listOf("çocuk", "cocuk", "kids", "cartoon", "animation")),
    IptvGenre("music", "Müzik", "🎵", listOf("müzik", "muzik", "music"))
)

private val iptvCountries = listOf(
    IptvCountry("tr", "Türkiye", "🇹🇷", listOf("türkiye", "turkiye", "turkey", "turkish", "türk", "turk")),
    IptvCountry("az", "Azerbaycan", "🇦🇿", listOf("azerbaycan", "azerbaijan", "azeri")),
    IptvCountry("ru", "Rusya", "🇷🇺", listOf("rusya", "russia", "russian")),
    IptvCountry("de", "Almanya", "🇩🇪", listOf("almanya", "germany", "german", "deutsch")),
    IptvCountry("uk", "Birleşik Krallık", "🇬🇧", listOf("ingiltere", "united kingdom", "british", "uk")),
    IptvCountry("us", "ABD", "🇺🇸", listOf("abd", "usa", "united states", "american")),
    IptvCountry("fr", "Fransa", "🇫🇷", listOf("fransa", "france", "french")),
    IptvCountry("it", "İtalya", "🇮🇹", listOf("italya", "italy", "italian")),
    IptvCountry("es", "İspanya", "🇪🇸", listOf("ispanya", "spain", "spanish")),
    IptvCountry("ir", "İran", "🇮🇷", listOf("iran", "persian", "farsi")),
    IptvCountry("nl", "Hollanda", "🇳🇱", listOf("hollanda", "netherlands", "dutch")),
    IptvCountry("gr", "Yunanistan", "🇬🇷", listOf("yunanistan", "greece", "greek")),
    IptvCountry("pl", "Polonya", "🇵🇱", listOf("polonya", "poland", "polish")),
    IptvCountry("ua", "Ukrayna", "🇺🇦", listOf("ukrayna", "ukraine", "ukrainian"))
)

private fun iptvMatchesGenre(entry: IptvEntry, category: IptvGenre?): Boolean {
    if (category == null) return false
    val haystack = (entry.group + " " + entry.name).lowercase()
    return category.terms.any { haystack.contains(it) }
}

private fun iptvMatchesCountry(entry: IptvEntry, country: IptvCountry?): Boolean {
    if (country == null) return false
    val haystack = (entry.group + " " + entry.name).lowercase()
    return country.terms.any { haystack.contains(it) }
}

@Composable
fun IptvPage(ui: UiCtx, onBack: () -> Unit, settingsOnly: Boolean = false) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val scope = rememberCoroutineScope()
    var pendingHomeOpen by remember(context) { mutableStateOf(IptvHomeContentRepository.consumePendingOpen(context)) }
    var sources by remember { mutableStateOf(IptvVault.load(context)) }
    var activeSourceId by remember {
        mutableStateOf(
            pendingHomeOpen?.first?.takeIf { sourceId -> sources.any { it.id == sourceId } }
                ?: sources.firstOrNull()?.id.orEmpty()
        )
    }
    var entries by remember { mutableStateOf(emptyList<IptvEntry>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(if (settingsOnly) "settings" else "live") }
    var query by remember { mutableStateOf("") }
    var activeGroup by remember { mutableStateOf("Tümü") }
    var selectedSeriesId by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(IptvVault.favorites(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCloudStreamRepoDialog by remember { mutableStateOf(false) }
    var cloudStreamRepoUrl by remember { mutableStateOf("") }
    var sourceType by remember { mutableStateOf("m3u") }
    var sourceName by remember { mutableStateOf("") }
    var sourceAddress by remember { mutableStateOf("") }
    var sourceUser by remember { mutableStateOf("") }
    var sourcePassword by remember { mutableStateOf("") }
    var sourceEpgUrl by remember { mutableStateOf("") }
    var sourceUserAgent by remember { mutableStateOf("") }
    var sourceReferer by remember { mutableStateOf("") }
    var sourceCustomHeaders by remember { mutableStateOf("") }
    var sourceTimeout by remember { mutableStateOf("20") }
    var editingSource by remember { mutableStateOf<IptvSource?>(null) }
    var editName by remember { mutableStateOf("") }
    var editEpgUrl by remember { mutableStateOf("") }
    var editUserAgent by remember { mutableStateOf("") }
    var editReferer by remember { mutableStateOf("") }
    var editCustomHeaders by remember { mutableStateOf("") }
    var editTimeout by remember { mutableStateOf("20") }
    var sourceTestId by remember { mutableStateOf("") }
    var sourceTestMessage by remember { mutableStateOf("") }
    var epgPrograms by remember { mutableStateOf(emptyList<IptvProgram>()) }
    var selectedGuideProgram by remember { mutableStateOf<Pair<IptvEntry, IptvProgram>?>(null) }
    var epgStatus by remember { mutableStateOf("EPG bağlantısı yapılandırılmadı") }
    var guideDayOffset by rememberSaveable { mutableStateOf(0) }
    var refreshInterval by remember { mutableStateOf(IptvPreferences.refreshMinutes(context)) }
    var playerEntry by remember { mutableStateOf<IptvEntry?>(null) }
    var highlightedLiveId by remember { mutableStateOf("") }
    var liveClockMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var addError by remember { mutableStateOf("") }
    var pendingCommunitySource by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val displayPrefs = remember(context) { context.getSharedPreferences("hayalos_iptv_display", Context.MODE_PRIVATE) }
    var sourceDisplayMode by remember {
        mutableStateOf(if (pendingHomeOpen != null) "active" else displayPrefs.getString("mode", "active") ?: "active")
    }
    var selectedSourceIds by remember {
        mutableStateOf(displayPrefs.getStringSet("selected_sources", emptySet()).orEmpty().toSet())
    }
    val currentSource = sources.firstOrNull { it.id == activeSourceId }
    val playerSource = sources.firstOrNull { it.id == playerEntry?.sourceId } ?: currentSource

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val source = IptvSource(
                id = UUID.randomUUID().toString(),
                name = sourceName.ifBlank { uri.lastPathSegment?.substringAfterLast('/') ?: "Yerel M3U" },
                type = "file",
                address = uri.toString(),
                epgUrl = sourceEpgUrl.trim(),
                userAgent = sourceUserAgent.trim(),
                referer = sourceReferer.trim(),
                timeoutSeconds = sourceTimeout.toIntOrNull()?.coerceIn(5, 60) ?: 20
            )
            sources = IptvVault.add(context, sources, source)
            activeSourceId = source.id
            tab = "live"
            showAddDialog = false
        }
    }

    fun refresh() {
        val targets = when (sourceDisplayMode) {
            "all" -> sources
            "selected" -> sources.filter { it.id in selectedSourceIds }
            else -> sources.firstOrNull { it.id == activeSourceId }?.let { listOf(it) }.orEmpty()
        }
        if (targets.isEmpty()) {
            entries = emptyList()
            loading = false
            error = if (sourceDisplayMode == "selected") "Önce Kaynak gösterimi bölümünden en az bir kaynak seç."
                else "Önce bir M3U bağlantısı, dosyası veya Xtream hesabı ekle."
            return
        }
        scope.launch {
            loading = true
            error = ""
            val loaded = mutableListOf<Pair<IptvSource, List<IptvEntry>>>()
            val failed = mutableListOf<String>()
            for (target in targets) {
                val result = runCatching { IptvRepository.load(context, target) }
                result.onSuccess { items ->
                    loaded += target to items
                    IptvHomeContentRepository.save(context, target, items)
                }.onFailure { failed += target.name }
            }
            // Başarılı kaynakları yenile; geçici bağlantı hatası yaşayanların
            // daha önce yüklenmiş kataloğunu ekranda tut.
            val successfulIds = loaded.map { it.first.id }.toSet()
            val failedIds = targets.filterNot { it.id in successfulIds }.map { it.id }.toSet()
            val refreshedEntries = loaded.flatMap { (target, items) -> items.map { it.copy(sourceId = target.id) } }
            val retainedEntries = entries.filter { it.sourceId in failedIds }
            entries = (refreshedEntries + retainedEntries)
                .distinctBy { "${it.sourceId}|${it.id}|${it.kind}|${it.seriesId}" }
            activeGroup = "Tümü"
            selectedSeriesId = ""
            if (loaded.isEmpty()) error = "Kaynaklar yenilenemedi; önceki kanal listesi korunuyor: " + failed.joinToString(", ")
            else if (failed.isNotEmpty()) error = "Bazı kaynaklar yenilenemedi; önceki içerikleri korundu: " + failed.joinToString(", ")
            else if (entries.isEmpty()) error = "Kaynaklar açıldı ancak oynatılabilir içerik bulunamadı."
            // Her başarılı IPTV kaynağının EPG'si kendi sourceId değeriyle birleştirilir.
            // Böylece aynı tvg-id farklı sağlayıcılarda kullanılsa bile programlar karışmaz.
            val epgTargets = loaded.map { it.first }.filter { it.epgUrl.isNotBlank() }
            if (epgTargets.isNotEmpty()) {
                epgStatus = "EPG rehberleri yükleniyor…"
                val mergedPrograms = mutableListOf<IptvProgram>()
                val epgFailures = mutableListOf<String>()
                epgTargets.forEach { epgSource ->
                    runCatching { IptvRepository.loadEpg(epgSource) }
                        .onSuccess { mergedPrograms += it }
                        .onFailure { epgFailures += epgSource.name }
                }
                epgPrograms = mergedPrograms.distinctBy { "${it.sourceId}|${it.channelId}|${it.startMillis}|${it.endMillis}" }
                epgStatus = when {
                    epgFailures.isEmpty() && mergedPrograms.isNotEmpty() -> "${mergedPrograms.size} program, ${epgTargets.size} kaynak rehbere yüklendi"
                    mergedPrograms.isNotEmpty() -> "${mergedPrograms.size} program yüklendi; EPG alınamayan kaynaklar: ${epgFailures.joinToString(", ")}"
                    else -> "EPG verisi alınamadı: ${epgFailures.joinToString(", ")}"
                }
            } else {
                epgPrograms = emptyList()
                epgStatus = "Seçili IPTV kaynaklarında XMLTV / EPG adresi eklenmedi"
            }
            loading = false
        }
    }

    LaunchedEffect(activeSourceId, sources, sourceDisplayMode, selectedSourceIds) {
        if (sources.isNotEmpty()) refresh() else entries = emptyList()
    }

    LaunchedEffect(tab) {
        if (tab == "live" || tab == "guide") {
            while (true) {
                liveClockMillis = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }


    LaunchedEffect(entries, loading, pendingHomeOpen) {
        val pending = pendingHomeOpen ?: return@LaunchedEffect
        if (loading || entries.isEmpty()) return@LaunchedEffect
        val target = entries.firstOrNull { it.sourceId == pending.first && it.id == pending.second }
            ?: return@LaunchedEffect
        val targetSource = sources.firstOrNull { it.id == target.sourceId } ?: return@LaunchedEffect
        // Aynı kayıt sonraki liste/episode güncellemelerinde yeniden otomatik açılmasın.
        pendingHomeOpen = null

        if (target.kind == "series" && target.seriesId.isNotBlank()) {
            if (targetSource.type == "xtream") {
                scope.launch {
                    loading = true
                    error = ""
                    runCatching { IptvRepository.loadEpisodes(targetSource, target.seriesId) }
                        .onSuccess { episodes ->
                            if (episodes.isEmpty()) {
                                error = "Bu dizi için sezon veya bölüm bulunamadı."
                            } else {
                                entries = entries.filterNot { it.kind == "episode" && it.seriesId == target.seriesId } +
                                    episodes.map { it.copy(sourceId = target.sourceId, seriesId = target.seriesId) }
                                playerEntry = episodes.first().copy(sourceId = target.sourceId, seriesId = target.seriesId)
                                activeGroup = "Tümü"
                            }
                        }
                        .onFailure { error = it.message ?: "Dizi bölümleri alınamadı." }
                    loading = false
                }
            } else {
                selectedSeriesId = target.seriesId
                tab = "episode"
                activeGroup = "Tümü"
            }
        } else if (target.streamUrl.isNotBlank()) {
            tab = target.kind
            playerEntry = target
        }
    }

    LaunchedEffect(activeSourceId, playerEntry, refreshInterval, sourceDisplayMode, selectedSourceIds) {
        val minutes = refreshInterval
        if (minutes > 0 && activeSourceId.isNotBlank() && playerEntry == null) {
            while (true) {
                delay(minutes * 60_000L)
                if (playerEntry == null) refresh()
            }
        }
    }

    fun testSource(source: IptvSource) {
        scope.launch {
            sourceTestId = source.id
            sourceTestMessage = "Bağlantı ve liste kontrol ediliyor…"
            try {
                // Playlist is the primary connection test. An optional EPG failure
                // must not turn a working channel list into a failed source.
                val catalog = runCatching { IptvRepository.load(context, source) }
                if (catalog.isFailure) {
                    sourceTestMessage = "${source.name}: ${catalog.exceptionOrNull()?.message ?: "liste bağlantısı başarısız"}"
                } else {
                    val guideResult = if (source.epgUrl.isNotBlank()) {
                        runCatching { IptvRepository.loadEpg(source).size }
                    } else null
                    val guideStatus = when {
                        guideResult == null -> "EPG adresi eklenmemiş"
                        guideResult.isSuccess -> "${guideResult.getOrThrow()} EPG programı"
                        else -> "EPG alınamadı: ${guideResult.exceptionOrNull()?.message ?: "bilinmeyen hata"}"
                    }
                    sourceTestMessage = "${source.name}: bağlantı başarılı • ${catalog.getOrThrow().size} içerik • ${guideStatus}"
                }
            } catch (error: Exception) {
                sourceTestMessage = "${source.name}: ${error.message ?: "bağlantı testi başarısız"}"
            } finally {
                sourceTestId = ""
            }
        }
    }

    fun beginEditSource(source: IptvSource) {
        editingSource = source
        editName = source.name
        editEpgUrl = source.epgUrl
        editUserAgent = source.userAgent
        editReferer = source.referer
        editCustomHeaders = source.customHeaders
        editTimeout = source.timeoutSeconds.toString()
    }

    fun saveEditedSource() {
        val current = editingSource ?: return
        val updated = current.copy(
            name = editName.trim().ifBlank { current.name },
            epgUrl = editEpgUrl.trim(),
            userAgent = editUserAgent.trim(),
            referer = editReferer.trim(),
            customHeaders = editCustomHeaders.trim(),
            timeoutSeconds = editTimeout.toIntOrNull()?.coerceIn(5, 60) ?: 20
        )
        sources = sources.map { if (it.id == current.id) updated else it }
        IptvVault.save(context, sources)
        editingSource = null
        if (activeSourceId == updated.id) {
            epgPrograms = emptyList()
        }
    }

    fun saveSource() {
        val name = sourceName.trim().ifBlank {
            when (sourceType) { "xtream" -> "Xtream kaynağı"; "json" -> "JSON listesi"; "stremio" -> "Stremio / Nuvio kataloğu"; else -> "M3U listesi" }
        }
        if (sourceAddress.isBlank()) {
            addError = if (sourceType == "json") "JSON URL veya içeriğini gir." else "Sunucu veya M3U adresini gir."
            return
        }
        val resolvedAddress = if (sourceType == "m3u") IptvRepository.normalizeCommunityPlaylistAddress(sourceAddress) else sourceAddress.trim()
        if (sourceType == "m3u") {
            val playlistUri = runCatching { Uri.parse(resolvedAddress) }.getOrNull()
            if (playlistUri == null ||
                !(playlistUri.scheme.equals("http", true) || playlistUri.scheme.equals("https", true)) ||
                playlistUri.host.isNullOrBlank()) {
                addError = "M3U için geçerli bir http:// veya https:// adresi, GitHub/GitLab dosya bağlantısı ya da sahip/depo@dal/dosya.m3u kısa kodu gir."
                return
            }
        }
        if (sourceEpgUrl.isNotBlank()) {
            val epgUri = runCatching { Uri.parse(sourceEpgUrl.trim()) }.getOrNull()
            if (epgUri == null ||
                !(epgUri.scheme.equals("http", true) || epgUri.scheme.equals("https", true)) ||
                epgUri.host.isNullOrBlank()) {
                addError = "EPG adresi geçerli bir http:// veya https:// bağlantısı olmalı."
                return
            }
        }
        if (sourceType == "stremio") {
            val candidate = sourceAddress.trim()
            if (!(candidate.startsWith("https://", true) || candidate.startsWith("http://", true)) ||
                !candidate.substringBefore('?').endsWith("/manifest.json", true)) {
                addError = "Stremio eklenti adresi https://.../manifest.json biçiminde olmalı."
                return
            }
        }
        if (sourceType == "json") {
            val candidate = sourceAddress.trim()
            val isUrl = candidate.startsWith("http://", true) || candidate.startsWith("https://", true)
            val isJsonText = candidate.startsWith("{") || candidate.startsWith("[")
            if (!isUrl && !isJsonText) {
                addError = "Geçerli bir JSON URL'si veya JSON nesnesi/dizisi gir."
                return
            }
        }
        if (sourceType == "json" && sourceAddress.trim().startsWith("https://", true).not() &&
            sourceAddress.trim().startsWith("http://", true).not() &&
            !(sourceAddress.trimStart().startsWith("{") || sourceAddress.trimStart().startsWith("["))) {
            addError = "Geçerli bir JSON URL'si veya JSON nesnesi/dizisi gir."
            return
        }
        var normalizedAddress = resolvedAddress
        var normalizedUser = sourceUser.trim()
        var normalizedPassword = sourcePassword
        if (sourceType == "xtream") {
            val parsed = runCatching { Uri.parse(normalizedAddress) }.getOrNull()
            if (parsed != null && parsed.scheme != null && parsed.host != null) {
                if (normalizedUser.isBlank()) normalizedUser = parsed.getQueryParameter("username").orEmpty()
                if (normalizedPassword.isBlank()) normalizedPassword = parsed.getQueryParameter("password").orEmpty()
                var path = parsed.path.orEmpty()
                if (path.endsWith("/player_api.php", true)) path = path.removeSuffix("/player_api.php")
                if (path.endsWith("/get.php", true)) path = path.removeSuffix("/get.php")
                normalizedAddress = Uri.Builder()
                    .scheme(parsed.scheme)
                    .encodedAuthority(parsed.encodedAuthority)
                    .encodedPath(path.trimEnd('/'))
                    .build()
                    .toString()
                    .trimEnd('/')
            }
            if (normalizedUser.isBlank() || normalizedPassword.isBlank()) {
                addError = "Xtream kullanıcı adı ve şifresi gerekli. Tam player_api.php URL'sini de yapıştırabilirsin."
                return
            }
        }
        val source = IptvSource(
            id = UUID.randomUUID().toString(),
            name = name,
            type = sourceType,
            address = normalizedAddress,
            username = normalizedUser,
            password = normalizedPassword,
            epgUrl = sourceEpgUrl.trim(),
            userAgent = sourceUserAgent.trim(),
            referer = sourceReferer.trim(),
            customHeaders = sourceCustomHeaders.trim(),
            timeoutSeconds = sourceTimeout.toIntOrNull()?.coerceIn(5, 60) ?: 20
        )
        sources = IptvVault.add(context, sources, source)
        activeSourceId = source.id
        tab = "live"
        sourceName = ""
        sourceAddress = ""
        sourceUser = ""
        sourcePassword = ""
        sourceEpgUrl = ""
        sourceUserAgent = ""
        sourceReferer = ""
        sourceCustomHeaders = ""
        sourceTimeout = "20"
        addError = ""
        showAddDialog = false
    }

    BackHandler(enabled = playerEntry != null) { playerEntry = null }

    if (playerEntry != null) {
        if (extractYouTubeVideoId(playerEntry!!.streamUrl) != null) {
            IptvPlayerScreen(
            entry = playerEntry!!,
            entries = entries,
            source = playerSource,
            epgPrograms = epgPrograms,
            favorites = favorites,
            onFavorite = { id, sourceId -> favorites = IptvVault.toggleFavorite(context, id, sourceId) },
            onSelect = { item ->
                val itemSource = sources.firstOrNull { it.id == item.sourceId } ?: currentSource
                if (item.kind == "series" && item.seriesId.isNotBlank() && itemSource?.type == "xtream") {
                    scope.launch {
                        loading = true
                        runCatching { IptvRepository.loadEpisodes(itemSource, item.seriesId) }
                            .onSuccess { episodes ->
                                if (episodes.isEmpty()) {
                                    error = "Bu dizi için kaynakta sezon veya bölüm bulunamadı."
                                } else {
                                    entries = entries.filterNot { it.kind == "episode" && it.seriesId == item.seriesId } +
                                        episodes.map { it.copy(sourceId = item.sourceId, seriesId = item.seriesId) }
                                    playerEntry = episodes.first().copy(sourceId = item.sourceId, seriesId = item.seriesId)
                                    activeGroup = "Tümü"
                                }
                            }
                            .onFailure { error = it.message ?: "Dizi bölümleri alınamadı." }
                        loading = false
                    }
                } else if (item.id.startsWith("stremio:") && item.streamUrl.isBlank() && itemSource != null) {
                    scope.launch {
                        loading = true
                        runCatching { IptvRepository.resolveStremioStream(itemSource, item) }
                            .onSuccess { playerEntry = it.copy(sourceId = item.sourceId) }
                            .onFailure { error = it.message ?: "Stremio yayını açılamadı." }
                        loading = false
                    }
                } else if (item.streamUrl.isNotBlank()) {
                    playerEntry = item
                }
            },
            onBack = { playerEntry = null }
        )
        } else {
            LiveTvCinemaPlayerModern(
                entry = playerEntry!!,
                entries = entries,
                source = playerSource,
                favorites = favorites,
                programs = epgPrograms,
                onFavorite = { id, sourceId -> favorites = IptvVault.toggleFavorite(context, id, sourceId) },
                onSelect = { item ->
                    val itemSource = sources.firstOrNull { it.id == item.sourceId } ?: currentSource
                    if (itemSource != null && item.kind == "series" && item.seriesId.isNotBlank() && itemSource.type in setOf("xtream", "stremio")) {
                        scope.launch {
                            loading = true
                            val episodeResult = runCatching {
                                if (itemSource.type == "stremio") IptvRepository.loadStremioEpisodes(itemSource, item)
                                else IptvRepository.loadEpisodes(itemSource, item.seriesId)
                            }
                            episodeResult
                                .onSuccess { episodes ->
                                    if (episodes.isEmpty()) error = "Bu dizi için sezon veya bölüm bulunamadı."
                                    else {
                                        entries = entries.filterNot { it.kind == "episode" && it.seriesId == item.seriesId && it.sourceId == item.sourceId } +
                                            episodes.map { it.copy(sourceId = item.sourceId, seriesId = item.seriesId) }
                                        val first = episodes.first().copy(sourceId = item.sourceId, seriesId = item.seriesId)
                                        if (first.id.startsWith("stremio:") && first.streamUrl.isBlank()) {
                                            runCatching { IptvRepository.resolveStremioStream(itemSource, first) }
                                                .onSuccess { playerEntry = it.copy(sourceId = item.sourceId) }
                                                .onFailure { error = it.message ?: "Bölüm yayını açılamadı." }
                                        } else playerEntry = first
                                        activeGroup = "Tümü"
                                    }
                                }
                                .onFailure { error = it.message ?: "Dizi bölümleri alınamadı." }
                            loading = false
                        }
                    } else if (item.id.startsWith("stremio:") && item.streamUrl.isBlank() && itemSource != null) {
                        scope.launch {
                            loading = true
                            runCatching { IptvRepository.resolveStremioStream(itemSource, item) }
                                .onSuccess { playerEntry = it.copy(sourceId = item.sourceId) }
                                .onFailure { error = it.message ?: "Stremio yayını açılamadı." }
                            loading = false
                        }
                    } else if (item.streamUrl.isNotBlank()) playerEntry = item
                },
                onBack = { playerEntry = null }
            )
        }
        return
    }

    if (true) {
        LiveTvExperience(
            entries = entries,
            sources = sources,
            programs = epgPrograms,
            nowMillis = liveClockMillis,
            activeSourceId = activeSourceId,
            settingsOnly = settingsOnly,
            favorites = favorites,
            loading = loading,
            error = error,
            sourceTestId = sourceTestId,
            sourceTestMessage = sourceTestMessage,
            onBack = onBack,
            onAddSource = { showAddDialog = true },
            onCreateSource = { source ->
                sources = IptvVault.add(context, sources, source)
                activeSourceId = source.id
                tab = "live"
            },
            onUpdateSource = { updated ->
                sources = sources.map { if(it.id == updated.id) updated else it }
                IptvVault.save(context, sources)
            },
            onRefresh = { refresh() },
            onSelectSource = { activeSourceId = it },
            onEditSource = { beginEditSource(it) },
            onTestSource = { testSource(it) },
            onRemoveSource = { id ->
                sources = sources.filterNot { it.id == id }
                selectedSourceIds = selectedSourceIds - id
                displayPrefs.edit().putStringSet("selected_sources", selectedSourceIds).apply()
                IptvVault.save(context, sources)
                IptvHomeContentRepository.removeSource(context, id)
                if (activeSourceId == id) {
                    activeSourceId = sources.firstOrNull()?.id.orEmpty()
                    entries = emptyList()
                }
            },
            onLoadEpisodes = { item ->
                val itemSource = sources.firstOrNull { it.id == item.sourceId } ?: currentSource
                if (itemSource != null && item.seriesId.isNotBlank()) {
                    val localEpisodesExist = entries.any {
                        it.kind == "episode" && it.seriesId == item.seriesId && it.sourceId == item.sourceId
                    }
                    when (itemSource.type) {
                        "stremio", "xtream" -> scope.launch {
                            loading = true
                            error = ""
                            val episodeResult = runCatching {
                                if (itemSource.type == "stremio") IptvRepository.loadStremioEpisodes(itemSource, item)
                                else IptvRepository.loadEpisodes(itemSource, item.seriesId)
                            }
                            episodeResult
                                .onSuccess { episodes ->
                                    if (episodes.isEmpty()) error = "Bu dizi için sezon veya bölüm bulunamadı."
                                    else entries = entries.filterNot {
                                        it.kind == "episode" && it.seriesId == item.seriesId && it.sourceId == item.sourceId
                                    } + episodes.map { it.copy(sourceId = item.sourceId, seriesId = item.seriesId) }
                                }
                                .onFailure { error = it.message ?: "Dizi bölümleri alınamadı." }
                            loading = false
                        }
                        else -> if (!localEpisodesExist) error = "Bu listede diziye ait oynatılabilir bölüm bulunamadı."
                    }
                }
            },
            onPlay = { item ->
                val itemSource = sources.firstOrNull { it.id == item.sourceId } ?: currentSource
                if (item.id.startsWith("stremio:") && item.streamUrl.isBlank() && itemSource != null) {
                    scope.launch {
                        loading = true
                        runCatching { IptvRepository.resolveStremioStream(itemSource, item) }
                            .onSuccess { playerEntry = it.copy(sourceId = item.sourceId) }
                            .onFailure { error = it.message ?: "Stremio yayını açılamadı." }
                        loading = false
                    }
                } else if (item.streamUrl.isNotBlank()) playerEntry = item
            },

            onFavorite = { id, sourceId -> favorites = IptvVault.toggleFavorite(context, id, sourceId) }
        )
    } else {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Telefon yatay konumda geniş görünse de kullanılabilir yükseklik sınırlıdır.
        val compact = maxWidth < 900.dp || maxHeight < 600.dp
        Column(Modifier.fillMaxSize().padding(if (compact) 10.dp else 16.dp)) {
            HayalSectionHeader(
                if (settingsOnly || tab == "settings") "Canlı TV Ayarları" else "Canlı TV",
                "M3U, M3U8, Xtream kaynakları • ${entries.size} içerik",
                onBack
            )
            Spacer(Modifier.height(8.dp))
            if (!settingsOnly) {
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (compact) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple("Canlı TV", Icons.Rounded.LiveTv, "live"),
                        Triple("TV Rehberi", Icons.Rounded.Info, "guide"),
                        Triple("Filmler", Icons.Rounded.Movie, "movie"),
                        Triple("Diziler", Icons.Rounded.Movie, "series"),
                        Triple("Favoriler", Icons.Rounded.Favorite, "favorites"),
                        Triple("Kaynaklar", Icons.Rounded.FolderOpen, "sources"),
                        Triple("IPTV Ayarları", Icons.Rounded.Settings, "settings")
                    ).forEach { (label, icon, key) ->
                        FocusBox(
                            Modifier.height(if (compact) 40.dp else 48.dp).widthIn(min = if (compact) 82.dp else 112.dp),
                            RoundedCornerShape(12.dp),
                            selected = tab == key,
                            onClick = { tab = key; activeGroup = "Tümü" }
                        ) { focused ->
                            Row(
                                Modifier.fillMaxSize().padding(horizontal = if (compact) 9.dp else 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                androidx.compose.material3.Icon(icon, null,
                                    tint = if (focused || tab == key) LocalTheme.current.hues.a else Ink.muted,
                                    modifier = Modifier.size(if (compact) 15.dp else 18.dp))
                                Text(label, color = if (focused || tab == key) Ink.text else Ink.muted,
                                    fontSize = if (compact) 8.sp else 11.sp,
                                    fontWeight = if (focused || tab == key) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(if (compact) 5.dp else 10.dp))
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {

                    Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (settingsOnly || tab == "settings") {
                        IptvSettingsContent(
                            context = context,
                            sources = sources,
                            activeSourceId = activeSourceId,
                            onAdd = { showAddDialog = true },
                            onCloudStreamRepo = { showCloudStreamRepoDialog = true },
                            onAddCommunity = { name, address, epg ->
                                pendingCommunitySource = Triple(name, address, epg)
                            },
                            onSelect = { activeSourceId = it },
                            onEdit = { beginEditSource(it) },
                            onTest = { testSource(it) },
                            testingSourceId = sourceTestId,
                            testMessage = sourceTestMessage,
                            epgStatus = epgStatus,
                            onRefreshIntervalChanged = { refreshInterval = it },
                            onRemove = { id ->
                                sources = sources.filterNot { it.id == id }
                                selectedSourceIds = selectedSourceIds - id
                                displayPrefs.edit().putStringSet("selected_sources", selectedSourceIds).apply()
                                IptvVault.save(context, sources)
                                IptvHomeContentRepository.removeSource(context, id)
                                if (activeSourceId == id) {
                                    activeSourceId = sources.firstOrNull()?.id.orEmpty()
                                    entries = emptyList()
                                }
                            },
                            onRefresh = { refresh() }
                        )
                    } else if (tab == "sources") {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("İçeriklerin hangi kaynaklardan gösterileceğini seç.", color = Ink.muted, fontSize = 11.sp)
                            Panel(Modifier.fillMaxWidth()) {
                                Text("Kaynak görünümü", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                GlassButton("Yalnızca etkin kaynak", Icons.Rounded.LiveTv, selected = sourceDisplayMode == "active") {
                                    sourceDisplayMode = "active"
                                    displayPrefs.edit().putString("mode", "active").apply()
                                }
                                GlassButton("Tüm kaynaklar", Icons.Rounded.FolderOpen, selected = sourceDisplayMode == "all") {
                                    sourceDisplayMode = "all"
                                    displayPrefs.edit().putString("mode", "all").apply()
                                }
                                GlassButton("Seçtiğim kaynaklar", Icons.Rounded.FolderOpen, selected = sourceDisplayMode == "selected") {
                                    sourceDisplayMode = "selected"
                                    displayPrefs.edit().putString("mode", "selected").apply()
                                }
                                Text(
                                    when (sourceDisplayMode) {
                                        "all" -> "Canlı TV, film ve dizi listeleri eklediğin tüm kaynaklardan birleştirilir."
                                        "selected" -> "Yalnızca aşağıda işaretlediğin kaynakların içerikleri listelenir."
                                        else -> "Listelerde yalnızca üstte seçili olan kaynak gösterilir."
                                    },
                                    color = Ink.muted, fontSize = 10.sp
                                )
                            }
                            Panel(Modifier.fillMaxWidth()) {
                                Text("Kaynak listesi", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (sources.isEmpty()) Text("Henüz kaynak eklenmedi.", color = Ink.muted, fontSize = 11.sp)
                                sources.forEach { source ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        androidx.compose.material3.Checkbox(
                                            checked = source.id in selectedSourceIds,
                                            onCheckedChange = { checked ->
                                                val updated = selectedSourceIds.toMutableSet().apply {
                                                    if (checked) add(source.id) else remove(source.id)
                                                }
                                                selectedSourceIds = updated
                                                displayPrefs.edit().putStringSet("selected_sources", updated).apply()
                                            }
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(source.name, color = Ink.text, fontSize = 12.sp)
                                            Text(source.type.uppercase(), color = Ink.muted, fontSize = 9.sp)
                                        }
                                        if (source.id == activeSourceId) Text("Etkin", color = LocalTheme.current.hues.a, fontSize = 9.sp)
                                    }
                                }
                            }
                            GlassButton("İçeriklere dön", Icons.Rounded.LiveTv) { tab = "live" }
                        }
                    } else {
                        if (sources.isNotEmpty()) {
                            val (queryEditing, queryKeyboardGate) = rememberTvKeyboardGate()
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                readOnly = !queryEditing,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp).then(queryKeyboardGate),
                                singleLine = true,
                                label = { Text("Kanal, film veya dizi ara") },
                                leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Search, null) }
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(Modifier.widthIn(min = 72.dp, max = 118.dp)) {
                                Text(
                                    when (sourceDisplayMode) { "all" -> "Tüm kaynaklar"; "selected" -> "Seçili kaynaklar"; else -> currentSource?.name ?: "Kaynak seçilmedi" },
                                    color = Ink.text, fontSize = 12.sp, maxLines = 1
                                )
                                Text(entries.size.toString() + " içerik", color = Ink.muted, fontSize = 9.sp)
                            }
                            GlassButton("Kaynak ekle", Icons.Rounded.Add) { showAddDialog = true }
                            GlassButton("Yenile", Icons.Rounded.Refresh) { refresh() }
                        }
                        if (sources.isEmpty()) {
                            Panel(Modifier.fillMaxWidth().weight(1f)) {
                                Text("İzlemeye başlamak için bir kaynak ekle.", color = Ink.text, fontSize = 18.sp)
                                Text("Birden fazla M3U / M3U8 listesi, JSON kaynağı, yerel dosya ve sana ait Xtream Codes hesabı ekleyebilirsin. Her hesabın bilgileri ayrı saklanır.", color = Ink.muted, fontSize = 12.sp)
                                GlassButton("İlk kaynağı ekle", Icons.Rounded.Add) { showAddDialog = true }
                            }
                        } else {
                            val catalogEntries = entries.distinctBy { it.sourceId + "|" + it.id }.filterNot { item ->
                                IptvPreferences.hideAdult(context) &&
                                    (item.name + " " + item.group).contains(Regex("(?i)(\\bxxx\\b|\\badult\\b|18\\+|porn|porno|erotik|\\bsex\\b|\\bhot\\b)"))
                            }
                            val liveItems = catalogEntries.filter { it.kind == "live" }
                            val liveGenres = iptvLiveGenres.filter { category ->
                                liveItems.any { iptvMatchesGenre(it, category) }
                            }
                            val liveCountries = iptvCountries.filter { country ->
                                liveItems.any { iptvMatchesCountry(it, country) }
                            }
                            val matchingUnsorted = catalogEntries.filter { item ->
                                (tab == "favorites" && IptvVault.isFavorite(favorites, item.id, item.sourceId) ||
                                    tab == "episode" && item.kind == "episode" && (selectedSeriesId.isBlank() || item.seriesId == selectedSeriesId) ||
                                    tab != "favorites" && tab != "episode" && item.kind == tab) &&
                                    (query.isBlank() || item.name.contains(query, true) || item.group.contains(query, true)) &&
                                    when {
                                        activeGroup == "Tümü" -> true
                                        tab == "live" && activeGroup.startsWith("genre:") ->
                                            iptvMatchesGenre(item, iptvLiveGenres.firstOrNull { "genre:" + it.id == activeGroup })
                                        tab == "live" && activeGroup.startsWith("country:") ->
                                            iptvMatchesCountry(item, iptvCountries.firstOrNull { "country:" + it.id == activeGroup })
                                        else -> item.group == activeGroup
                                    }
                            }
                            val matching = if (IptvPreferences.sortAz(context)) matchingUnsorted.sortedBy { it.name.lowercase() } else matchingUnsorted
                            if (tab == "live") {
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("CANLI YAYIN MERKEZİ", color = Ink.text, fontSize = 11.sp,
                                            fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                                        Text("${liveItems.size} kanal • ${epgPrograms.size} EPG programı",
                                            color = Ink.muted, fontSize = 9.sp)
                                    }
                                    Box(Modifier.clip(RoundedCornerShape(20.dp))
                                        .background(Color(0x1F43D6A0))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF43D6A0)))
                                            Text("YAYIN HAZIR", color = Color(0xFF70E0B3),
                                                fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                ) {
                                    item {
                                        HayalCategoryChip("Tüm kanallar", selected = activeGroup == "Tümü", onClick = {
                                            activeGroup = "Tümü"
                                        })
                                    }
                                    items(liveGenres, key = { "genre:" + it.id }) { category ->
                                        val key = "genre:" + category.id
                                        HayalCategoryChip(category.emoji + "  " + category.title,
                                            selected = activeGroup == key, onClick = { activeGroup = key })
                                    }
                                    items(liveCountries, key = { "country:" + it.id }) { country ->
                                        val key = "country:" + country.id
                                        HayalCategoryChip(country.flag + "  " + country.title,
                                            selected = activeGroup == key, onClick = { activeGroup = key })
                                    }
                                }
                            } else {
                                val groups = listOf("Tümü") + catalogEntries
                                    .filter { it.kind == if (tab == "favorites") "live" else tab }
                                    .map { it.group }.filter { it.isNotBlank() }.distinct().sorted()
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 5.dp)) {
                                    items(groups) { group ->
                                        GlassButton(group, Icons.Rounded.Movie, selected = activeGroup == group) {
                                            activeGroup = group
                                        }
                                    }
                                }
                            }
                            if (tab == "guide") {
                                val guideItems = liveItems.filter { item ->
                                    query.isBlank() || item.name.contains(query, true) || item.group.contains(query, true)
                                }
                                val dayStart = remember(guideDayOffset) {
                                    java.util.Calendar.getInstance().apply {
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                        add(java.util.Calendar.DAY_OF_YEAR, guideDayOffset)
                                    }.timeInMillis
                                }
                                val dayEnd = dayStart + 24L * 60L * 60L * 1000L
                                val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Panel(Modifier.fillMaxWidth()) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("ELEKTRONİK TV REHBERİ", color = Ink.text,
                                                    fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(epgStatus, color = Ink.muted, fontSize = 9.sp)
                                            }
                                            Text("${epgPrograms.size} program", color = LocalTheme.current.hues.a,
                                                fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        listOf(0 to "Bugün", 1 to "Yarın", 2 to "Sonraki gün").forEach { (offset, label) ->
                                            GlassButton(label, Icons.Rounded.Info, selected = guideDayOffset == offset) {
                                                guideDayOffset = offset
                                            }
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(timeFormat.format(java.util.Date(dayStart)) + " • 24 SAAT",
                                            color = Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (epgPrograms.isEmpty()) {
                                        Panel(Modifier.fillMaxWidth()) {
                                            Text("Program bilgisi henüz yok", color = Ink.text,
                                                fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("Kaynak ayarlarından XMLTV / EPG adresi ekle ve listeyi yenile.",
                                                color = Ink.muted, fontSize = 10.sp)
                                            GlassButton("Kaynak ayarları", Icons.Rounded.Settings) { tab = "settings" }
                                        }
                                    } else {
                                        Row(Modifier.fillMaxWidth().height(30.dp)
                                            .clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = .045f)),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(165.dp).padding(start = 12.dp)) {
                                                Text("KANAL", color = Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                                (0..12).forEach { slot ->
                                                    val time = dayStart + slot * 2L * 60L * 60L * 1000L
                                                    Box(Modifier.width(162.dp), contentAlignment = Alignment.CenterStart) {
                                                        Text(timeFormat.format(java.util.Date(time)),
                                                            color = if (slot == 0) LocalTheme.current.hues.a else Ink.muted,
                                                            fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        if (guideItems.isEmpty()) {
                                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                Text("Rehberde gösterilecek kanal bulunamadı.", color = Ink.muted, fontSize = 11.sp)
                                            }
                                        } else {
                                            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                                contentPadding = PaddingValues(bottom = 16.dp)) {
                                                items(guideItems, key = { "epg-grid-${it.sourceId}-${it.id}" }) { channel ->
                                                    val channelPrograms = epgPrograms.filter { program ->
                                                        epgMatches(channel, program) &&
                                                            program.startMillis < dayEnd && program.endMillis > dayStart
                                                    }.sortedBy { it.startMillis }
                                                    Row(Modifier.fillMaxWidth().height(76.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(Color(0xFF111E2D))
                                                        .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(9.dp)),
                                                        verticalAlignment = Alignment.CenterVertically) {
                                                        Row(Modifier.width(165.dp).fillMaxHeight().padding(horizontal = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                            if (channel.logo.isNotBlank()) {
                                                                AsyncImage(model = channel.logo, contentDescription = channel.name,
                                                                    modifier = Modifier.size(35.dp).clip(RoundedCornerShape(7.dp)),
                                                                    contentScale = ContentScale.Fit)
                                                            } else {
                                                                Box(Modifier.size(35.dp).clip(RoundedCornerShape(7.dp))
                                                                    .background(Color(0xFF0A1420)), contentAlignment = Alignment.Center) {
                                                                    androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null,
                                                                        tint = LocalTheme.current.hues.a, modifier = Modifier.size(18.dp))
                                                                }
                                                            }
                                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                Text(channel.name, color = Color.White, fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold, maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis)
                                                                Text(channel.group.ifBlank { "Canlı yayın" }, color = Ink.muted,
                                                                    fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                        }
                                                        if (channelPrograms.isEmpty()) {
                                                            Box(Modifier.weight(1f).fillMaxHeight().padding(5.dp)
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .background(Color.White.copy(alpha = .035f)),
                                                                contentAlignment = Alignment.CenterStart) {
                                                                Text("Bu gün için yayın akışı bulunamadı",
                                                                    color = Ink.muted, fontSize = 8.sp,
                                                                    modifier = Modifier.padding(horizontal = 9.dp))
                                                            }
                                                        } else {
                                                            Row(Modifier.weight(1f).fillMaxHeight()
                                                                .horizontalScroll(rememberScrollState()),
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                verticalAlignment = Alignment.CenterVertically) {
                                                                channelPrograms.forEach { program ->
                                                                    val duration = ((program.endMillis - program.startMillis) / 60_000f * 1.35f)
                                                                        .coerceIn(78f, 300f)
                                                                    val isNow = liveClockMillis >= program.startMillis && liveClockMillis < program.endMillis
                                                                    FocusBox(Modifier.width(duration.dp).fillMaxHeight(.88f),
                                                                        RoundedCornerShape(7.dp), selected = isNow,
                                                                        onClick = { playerEntry = channel }) { focused ->
                                                                        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                                                                            .background(if (focused || isNow)
                                                                                LocalTheme.current.hues.a.copy(alpha = .20f)
                                                                                else Color.White.copy(alpha = .045f))
                                                                            .border(if (focused) 2.dp else 1.dp,
                                                                                if (focused) LocalTheme.current.hues.a
                                                                                else Color.White.copy(alpha = .06f),
                                                                                RoundedCornerShape(7.dp))
                                                                            .padding(horizontal = 7.dp, vertical = 5.dp),
                                                                            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                            Text(timeFormat.format(java.util.Date(program.startMillis)) + " – " +
                                                                                timeFormat.format(java.util.Date(program.endMillis)),
                                                                                color = if (isNow) LocalTheme.current.hues.a else Ink.muted,
                                                                                fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                                            Text(program.title, color = Color.White, fontSize = 8.sp,
                                                                                fontWeight = if (focused || isNow) FontWeight.Bold else FontWeight.Medium,
                                                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else if (loading) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = LocalTheme.current.hues.a)
                                }
                            } else if (error.isNotBlank()) {
                                Text(error, color = themeColor(Color(0xFFFFB4A9), LocalTheme.current), fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                            } else if (matching.isEmpty()) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Text("Bu kategoride içerik bulunamadı.", color = Ink.muted, fontSize = 12.sp)
                                }
                            } else if (tab == "live") {
                                val featuredChannel = matching.firstOrNull {
                                    it.sourceId + "|" + it.id == highlightedLiveId
                                } ?: matching.firstOrNull()
                                val featuredNow = featuredChannel?.let { channel ->
                                    epgPrograms.firstOrNull { program ->
                                        epgMatches(channel, program) &&
                                            liveClockMillis >= program.startMillis && liveClockMillis < program.endMillis
                                    }
                                }
                                val featuredNext = featuredChannel?.let { channel ->
                                    epgPrograms.filter { program ->
                                        epgMatches(channel, program) &&
                                            program.startMillis >= (featuredNow?.endMillis ?: liveClockMillis)
                                    }.minByOrNull { it.startMillis }
                                }
                                val featuredSchedule = featuredChannel?.let { channel ->
                                    epgPrograms.filter { program ->
                                        epgMatches(channel, program) &&
                                            program.endMillis > liveClockMillis - 30 * 60_000L &&
                                            program.startMillis < liveClockMillis + 4 * 60 * 60_000L
                                    }.sortedBy { it.startMillis }
                                }.orEmpty()
                                Column(Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.weight(0.45f).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(Modifier.weight(0.92f).fillMaxHeight(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically) {
                                                Text("KANAL LİSTESİ", color = Ink.text, fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                                                Spacer(Modifier.weight(1f))
                                                Text("${matching.size} sonuç", color = Ink.muted, fontSize = 8.sp)
                                            }
                                            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                                contentPadding = PaddingValues(bottom = 12.dp)) {
                                                items(matching, key = { "hub-${it.sourceId}-${it.id}" }) { channel ->
                                                    val key = channel.sourceId + "|" + channel.id
                                                    val selected = featuredChannel?.let {
                                                        it.id == channel.id && it.sourceId == channel.sourceId
                                                    } == true
                                                    val now = epgPrograms.firstOrNull { program ->
                                                        epgMatches(channel, program) &&
                                                            liveClockMillis >= program.startMillis && liveClockMillis < program.endMillis
                                                    }
                                                    FocusBox(
                                                        Modifier.fillMaxWidth().height(68.dp)
                                                            .onFocusChanged { if (it.isFocused) highlightedLiveId = key },
                                                        RoundedCornerShape(11.dp), selected = selected,
                                                        onClick = { highlightedLiveId = key; playerEntry = channel }
                                                    ) { focused ->
                                                        Row(Modifier.fillMaxSize()
                                                            .clip(RoundedCornerShape(11.dp))
                                                            .background(if (focused || selected) Color(0xFF1C3044) else Color(0xFF101B29))
                                                            .border(if (focused) 2.dp else 1.dp,
                                                                if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .07f),
                                                                RoundedCornerShape(11.dp))
                                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                                            Box(Modifier.size(43.dp).clip(RoundedCornerShape(8.dp))
                                                                .background(Color(0xFF09131F)),
                                                                contentAlignment = Alignment.Center) {
                                                                if (channel.logo.isNotBlank()) AsyncImage(
                                                                    model = channel.logo, contentDescription = channel.name,
                                                                    modifier = Modifier.fillMaxSize().padding(5.dp),
                                                                    contentScale = ContentScale.Fit
                                                                ) else androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null,
                                                                    tint = LocalTheme.current.hues.a, modifier = Modifier.size(21.dp))
                                                            }
                                                            Column(Modifier.weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                Text(channel.name, color = Color.White, fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold, maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis)
                                                                Text(now?.title ?: channel.group.ifBlank { "Canlı yayın" },
                                                                    color = themeColor(Color(0xFFB8C4D3), LocalTheme.current),
                                                                    fontSize = 8.sp, maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis)
                                                                if (now != null) {
                                                                    val channelProgress = ((liveClockMillis - now.startMillis).toFloat() /
                                                                        (now.endMillis - now.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                                                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                                                                        .background(Color.White.copy(alpha = .12f))) {
                                                                        Box(Modifier.fillMaxWidth(channelProgress).fillMaxHeight()
                                                                            .background(LocalTheme.current.hues.a, CircleShape))
                                                                    }
                                                                }
                                                            }
                                                            if (IptvVault.isFavorite(favorites, channel.id, channel.sourceId)) {
                                                                Text("★", color = Color(0xFFFFD36F), fontSize = 11.sp)
                                                            }
                                                            Text("▶", color = if (focused || selected) LocalTheme.current.hues.a else Ink.muted,
                                                                fontSize = 10.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Column(Modifier.weight(1.08f).fillMaxHeight()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Brush.verticalGradient(listOf(Color(0xFF1B2B3D), Color(0xFF0D1724))))
                                            .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(18.dp))
                                            .padding(if (compact) 12.dp else 18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Text("ŞİMDİ YAYINDA", color = Color(0xFF63DDA9), fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                                Spacer(Modifier.weight(1f))
                                                Text("LIVE", color = Color.White, fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.clip(RoundedCornerShape(5.dp))
                                                        .background(Color(0xFFB83C48)).padding(horizontal = 7.dp, vertical = 4.dp))
                                            }
                                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Box(Modifier.size(if (compact) 64.dp else 82.dp)
                                                    .clip(RoundedCornerShape(14.dp)).background(Color(0xFF08121E)),
                                                    contentAlignment = Alignment.Center) {
                                                    if (featuredChannel?.logo?.isNotBlank() == true) AsyncImage(
                                                        model = featuredChannel.logo, contentDescription = featuredChannel.name,
                                                        modifier = Modifier.fillMaxSize().padding(9.dp), contentScale = ContentScale.Fit
                                                    ) else androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null,
                                                        tint = LocalTheme.current.hues.a, modifier = Modifier.size(34.dp))
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Text(featuredChannel?.name ?: "Kanal seç",
                                                        color = Color.White, fontSize = if (compact) 14.sp else 19.sp,
                                                        fontWeight = FontWeight.Black, maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis)
                                                    Text(featuredChannel?.group ?: "Listeden bir kanal seçerek yayını başlat",
                                                        color = Ink.muted, fontSize = 9.sp, maxLines = 2)
                                                }
                                            }
                                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .10f)))
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text("ŞU ANDA", color = LocalTheme.current.hues.a,
                                                    fontSize = 8.sp, fontWeight = FontWeight.Black)
                                                Text(featuredNow?.title ?: "Program bilgisi bulunmuyor",
                                                    color = Color.White, fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold, maxLines = 2)
                                                if (featuredNow != null) {
                                                    val progress = ((liveClockMillis - featuredNow.startMillis).toFloat() /
                                                        (featuredNow.endMillis - featuredNow.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                                                        .background(Color.White.copy(alpha = .13f))) {
                                                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                                                            .background(LocalTheme.current.hues.a, CircleShape))
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text("SIRADAKİ PROGRAM", color = LocalTheme.current.hues.a,
                                                    fontSize = 8.sp, fontWeight = FontWeight.Black)
                                                Text(featuredNext?.title ?: "Sonraki yayın bilgisi yok",
                                                    color = Color.White.copy(alpha = .88f), fontSize = 10.sp,
                                                    maxLines = 2)
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                                GlassButton("▶  İzle", Icons.Rounded.PlayArrow,
                                                    selected = false, modifier = Modifier.weight(1f)) {
                                                    featuredChannel?.let { playerEntry = it }
                                                }
                                                GlassButton(if (featuredChannel != null &&
                                                    IptvVault.isFavorite(favorites, featuredChannel.id, featuredChannel.sourceId))
                                                    "★ Favoride" else "☆ Favori",
                                                    Icons.Rounded.Favorite,
                                                    modifier = Modifier.weight(1f)) {
                                                    featuredChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) }
                                                }
                                            }
                                        }
                                    }
                                    Column(Modifier.weight(0.55f).fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0C1724))
                                        .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        var guideDayOffset by remember { mutableStateOf(0) }
                                        val guideHeaderScroll = rememberScrollState()
                                        val guideTimelineScroll = rememberScrollState()
                                        LaunchedEffect(guideHeaderScroll, guideTimelineScroll) {
                                            snapshotFlow { guideHeaderScroll.value }.collect { value ->
                                                if (guideTimelineScroll.value != value) guideTimelineScroll.scrollTo(value)
                                            }
                                        }
                                        LaunchedEffect(guideTimelineScroll, guideHeaderScroll) {
                                            snapshotFlow { guideTimelineScroll.value }.collect { value ->
                                                if (guideHeaderScroll.value != value) guideHeaderScroll.scrollTo(value)
                                            }
                                        }
                                        val guideHourStart = liveClockMillis - (liveClockMillis % 3_600_000L)
                                        val guideStart = remember(guideHourStart, guideDayOffset) {
                                            java.util.Calendar.getInstance().apply {
                                                timeInMillis = guideHourStart
                                                add(java.util.Calendar.DAY_OF_YEAR, guideDayOffset)
                                            }.timeInMillis
                                        }
                                        val guideEnd = guideStart + 4L * 60L * 60L * 1000L
                                        val guideChannels = matching.take(10)
                                        val guideClock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                                        val guideDate = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text("ÇOK KANALLI YAYIN REHBERİ", color = Ink.text, fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                                                Text("${guideDate.format(java.util.Date(guideStart))} • 4 saatlik yayın akışı",
                                                    color = Ink.muted, fontSize = 7.sp)
                                            }
                                            GlassButton("ÖNCEKİ", Icons.Rounded.ChevronLeft,
                                                onClick = { guideDayOffset-- })
                                            GlassButton("BUGÜN", Icons.Rounded.Refresh, selected = guideDayOffset == 0,
                                                onClick = { guideDayOffset = 0 })
                                            GlassButton("SONRAKİ", Icons.Rounded.ChevronRight,
                                                onClick = { guideDayOffset++ })
                                        }
                                        Row(Modifier.fillMaxWidth().height(22.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.width(112.dp).padding(start = 5.dp)) {
                                                Text("KANAL", color = Ink.muted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Row(Modifier.weight(1f).horizontalScroll(guideHeaderScroll)) {
                                                (0..4).forEach { hour ->
                                                    Box(Modifier.width(170.dp), contentAlignment = Alignment.CenterStart) {
                                                        Text(guideClock.format(java.util.Date(guideStart + hour * 3_600_000L)),
                                                            color = if (hour == 0) LocalTheme.current.hues.a else Ink.muted,
                                                            fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        if (epgPrograms.isEmpty()) {
                                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                Text("Çok kanallı rehber için XMLTV / EPG kaynağı ekleyin.",
                                                    color = Ink.muted, fontSize = 8.sp)
                                            }
                                        } else {
                                            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                items(guideChannels, key = { "timeline-${it.sourceId}-${it.id}" }) { channel ->
                                                    val channelPrograms = epgPrograms.filter { program ->
                                                        epgMatches(channel, program) &&
                                                            program.endMillis > guideStart && program.startMillis < guideEnd
                                                    }.sortedBy { it.startMillis }
                                                    Row(Modifier.fillMaxWidth().height(43.dp),
                                                        verticalAlignment = Alignment.CenterVertically) {
                                                        Row(Modifier.width(112.dp).padding(end = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                            Box(Modifier.size(25.dp).clip(RoundedCornerShape(5.dp))
                                                                .background(Color(0xFF09131F)), contentAlignment = Alignment.Center) {
                                                                if (channel.logo.isNotBlank()) AsyncImage(
                                                                    model = channel.logo, contentDescription = channel.name,
                                                                    modifier = Modifier.fillMaxSize().padding(3.dp),
                                                                    contentScale = ContentScale.Fit
                                                                ) else androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null,
                                                                    tint = LocalTheme.current.hues.a, modifier = Modifier.size(13.dp))
                                                            }
                                                            Text(channel.name, color = Color.White, fontSize = 7.sp,
                                                                fontWeight = FontWeight.Bold, maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f))
                                                        }
                                                        Row(Modifier.weight(1f).horizontalScroll(guideTimelineScroll),
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            if (channelPrograms.isEmpty()) {
                                                                Box(Modifier.width(160.dp).height(36.dp)
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(Color.White.copy(alpha = .035f)),
                                                                    contentAlignment = Alignment.CenterStart) {
                                                                    Text("EPG bilgisi yok", color = Ink.muted,
                                                                        fontSize = 7.sp, modifier = Modifier.padding(horizontal = 7.dp))
                                                                }
                                                            } else channelPrograms.forEachIndexed { programIndex, program ->
                                                                val clippedStart = maxOf(program.startMillis, guideStart)
                                                                val clippedEnd = minOf(program.endMillis, guideEnd)
                                                                val previousEnd = if (programIndex == 0) guideStart else
                                                                    channelPrograms.take(programIndex).maxOf { minOf(it.endMillis, guideEnd) }
                                                                val gapMinutes = ((clippedStart - previousEnd).coerceAtLeast(0L) / 60_000L)
                                                                if (gapMinutes > 0L) Spacer(Modifier.width((gapMinutes * 170L / 60L).toInt().dp))
                                                                val durationMinutes = ((clippedEnd - clippedStart) / 60_000L).coerceAtLeast(1L)
                                                                val blockWidth = (durationMinutes * 170L / 60L).coerceIn(58L, 340L).toInt()
                                                                val isNow = liveClockMillis >= program.startMillis && liveClockMillis < program.endMillis
                                                                FocusBox(Modifier.width(blockWidth.dp).height(36.dp),
                                                                    RoundedCornerShape(6.dp), selected = isNow,
                                                                    onClick = {
                                                                        highlightedLiveId = channel.sourceId + "|" + channel.id
                                                                        selectedGuideProgram = channel to program
                                                                    }) { focused ->
                                                                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
                                                                        .background(if (focused || isNow)
                                                                            LocalTheme.current.hues.a.copy(alpha = .20f)
                                                                            else Color.White.copy(alpha = .055f))
                                                                        .border(if (focused) 2.dp else 1.dp,
                                                                            if (focused) LocalTheme.current.hues.a
                                                                            else if (isNow) LocalTheme.current.hues.a.copy(alpha = .5f)
                                                                            else Color.White.copy(alpha = .06f),
                                                                            RoundedCornerShape(6.dp))
                                                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                                                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                        Text(guideClock.format(java.util.Date(program.startMillis)) +
                                                                            "  " + program.title,
                                                                            color = Color.White, fontSize = 7.sp,
                                                                            fontWeight = if (isNow || focused) FontWeight.Bold else FontWeight.Medium,
                                                                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                                        if (isNow) {
                                                                            val progress = ((liveClockMillis - program.startMillis).toFloat() /
                                                                                (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                                                            Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape)
                                                                                .background(Color.White.copy(alpha = .14f))) {
                                                                                Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                                                                                    .background(LocalTheme.current.hues.a, CircleShape))
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    items(matching, key = { it.sourceId + "|" + it.id }) { item ->
                                        IptvEntryRow(
                                            item = item,
                                            epgLine = iptvEpgLine(item, epgPrograms),
                                            epgPrograms = epgPrograms,
                                            allEntries = catalogEntries,
                                            favorite = IptvVault.isFavorite(favorites, item.id, item.sourceId),
                                            onFavorite = { favorites = IptvVault.toggleFavorite(context, item.id, item.sourceId) },
                                            onClick = {
                                                val itemSource = sources.firstOrNull { it.id == item.sourceId } ?: currentSource
                                                if (item.kind == "series" && item.seriesId.isNotBlank() && itemSource?.type == "xtream") {
                                                    scope.launch {
                                                        loading = true
                                                        error = ""
                                                        runCatching {
                                                            IptvRepository.loadEpisodes(itemSource, item.seriesId)
                                                        }.onSuccess { episodes ->
                                                            entries = entries.filterNot { it.kind == "episode" && it.seriesId == item.seriesId } + episodes.map { it.copy(sourceId = item.sourceId, seriesId = item.seriesId) }
                                                            selectedSeriesId = item.seriesId
                                                            tab = "episode"
                                                            activeGroup = "Tümü"
                                                        }.onFailure {
                                                            error = it.message ?: "Dizi bölümleri alınamadı."
                                                        }
                                                        loading = false
                                                    }
                                                } else if (item.kind == "series" && item.seriesId.isNotBlank() && itemSource?.type == "stremio") {
                                                    scope.launch {
                                                        loading = true
                                                        error = ""
                                                        runCatching { IptvRepository.loadStremioEpisodes(itemSource, item) }
                                                            .onSuccess { episodes ->
                                                                if (episodes.isEmpty()) error = "Bu eklenti dizinin bölüm listesini sunmuyor."
                                                                else {
                                                                    entries = entries.filterNot { it.kind == "episode" && it.seriesId == item.seriesId } + episodes.map { it.copy(sourceId = item.sourceId) }
                                                                    selectedSeriesId = item.seriesId
                                                                    tab = "episode"
                                                                    activeGroup = "Tümü"
                                                                }
                                                            }
                                                            .onFailure { error = it.message ?: "Dizi bölümleri alınamadı." }
                                                        loading = false
                                                    }
                                                } else if (item.kind == "series" && item.seriesId.isNotBlank() && item.streamUrl.isBlank()) {
                                                    selectedSeriesId = item.seriesId
                                                    tab = "episode"
                                                    activeGroup = "Tümü"
                                                } else if (item.id.startsWith("stremio:") && item.streamUrl.isBlank() && itemSource != null) {
                                                    scope.launch {
                                                        loading = true
                                                        runCatching { IptvRepository.resolveStremioStream(itemSource, item) }
                                                            .onSuccess { playerEntry = it.copy(sourceId = item.sourceId) }
                                                            .onFailure { error = it.message ?: "Stremio yayını açılamadı." }
                                                        loading = false
                                                    }
                                                } else if (item.streamUrl.isNotBlank()) {
                                                    playerEntry = item
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            if (tab == "episode") {
                                GlassButton("Dizi listesine dön", Icons.Rounded.Home) { selectedSeriesId = ""; tab = "series"; activeGroup = "Tümü" }
                            }
                        }
                    }
                }
            }
        }
    }

    }
    selectedGuideProgram?.let { (guideChannel, guideProgram) ->
        val guideTimeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val guideDateFormat = remember { SimpleDateFormat("d MMMM yyyy", Locale.getDefault()) }
        val programDuration = (guideProgram.endMillis - guideProgram.startMillis).coerceAtLeast(1L)
        val programProgress = ((liveClockMillis - guideProgram.startMillis).toFloat() / programDuration.toFloat()).coerceIn(0f, 1f)
        val isProgramLive = liveClockMillis in guideProgram.startMillis until guideProgram.endMillis
        AlertDialog(
            onDismissRequest = { selectedGuideProgram = null },
            containerColor = Color(0xFF142235),
            title = {
                Text(guideProgram.title, color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(guideChannel.name, color = LocalTheme.current.hues.a, fontWeight = FontWeight.Bold)
                    Text(
                        "${guideDateFormat.format(java.util.Date(guideProgram.startMillis))} • ${guideTimeFormat.format(java.util.Date(guideProgram.startMillis))} – ${guideTimeFormat.format(java.util.Date(guideProgram.endMillis))}",
                        color = Color.White.copy(alpha = .78f), fontSize = 13.sp
                    )
                    if (isProgramLive) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF5252)))
                            Text("ŞU ANDA YAYINDA", color = Color(0xFFFF7777), fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        LinearProgressIndicator(
                            progress = { programProgress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(8.dp)),
                            color = LocalTheme.current.hues.a,
                            trackColor = Color.White.copy(alpha = .12f)
                        )
                    } else {
                        Text(
                            if (liveClockMillis < guideProgram.startMillis) "Yayın henüz başlamadı"
                            else "Bu program sona erdi",
                            color = Color.White.copy(alpha = .65f), fontSize = 11.sp
                        )
                    }
                    Text("Program açıklaması bu EPG kaynağında sağlanmıyor.", color = Color.White.copy(alpha = .48f), fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    playerEntry = guideChannel
                    selectedGuideProgram = null
                }) {
                    Text("KANALI AÇ", color = LocalTheme.current.hues.a, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedGuideProgram = null }) {
                    Text("KAPAT", color = Color.White.copy(alpha = .75f))
                }
            }
        )
    }

    if (editingSource != null) {
        val (editInputEnabled, editInputGate) = rememberTvKeyboardGate()
        AlertDialog(
            onDismissRequest = { editingSource = null },
            title = { Text("Kaynak ayarları") },
            text = {
                Column(
                    Modifier.heightIn(max = 430.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("Kaynak adı") }, singleLine = true)
                    Text("EPG ve yayın sunucusu seçenekleri", color = Ink.text, fontSize = 12.sp)
                    OutlinedTextField(value = editEpgUrl, onValueChange = { editEpgUrl = it }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("XMLTV / EPG URL") }, singleLine = true)
                    OutlinedTextField(value = editUserAgent, onValueChange = { editUserAgent = it }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("User-Agent") }, singleLine = true)
                    OutlinedTextField(value = editReferer, onValueChange = { editReferer = it }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("Referer") }, singleLine = true)
                    OutlinedTextField(value = editCustomHeaders, onValueChange = { editCustomHeaders = it }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("Özel HTTP başlıkları • Her satır: Ad: Değer") }, minLines = 2, maxLines = 4)
                    OutlinedTextField(value = editTimeout, onValueChange = { editTimeout = it.filter(Char::isDigit).take(2) }, readOnly = !editInputEnabled, modifier = Modifier.fillMaxWidth().then(editInputGate), label = { Text("Zaman aşımı (5–60 saniye)") }, singleLine = true)
                    Text("Bu başlıklar liste indirme, Xtream API istekleri ve oynatıcı yayın bağlantılarında kullanılır.", color = Ink.muted, fontSize = 10.sp)
                }
            },
            confirmButton = { TextButton(onClick = { saveEditedSource() }) { Text("Kaydet") } },
            dismissButton = { TextButton(onClick = { editingSource = null }) { Text("Vazgeç") } }
        )
    }

    pendingCommunitySource?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingCommunitySource = null },
            containerColor = themeColor(Color(0xFF182538), LocalTheme.current),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Topluluk kaynağı ekleme uyarısı", color = Ink.text)
                    Text(pending.first, color = LocalTheme.current.hues.a, fontSize = 12.sp)
                }
            },
            text = {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Bu liste, HayalOS tarafından işletilmeyen üçüncü taraf bir GitHub projesinden alınır. HayalOS yalnızca bağlantıyı ekler; listedeki yayınları barındırmaz, doğrulamaz veya kontrol etmez.",
                        color = Ink.text,
                        fontSize = 12.sp
                    )
                    Panel(Modifier.fillMaxWidth()) {
                        Text("ÖNEMLİ BİLGİLENDİRME", color = themeColor(Color(0xFFFFC36B), LocalTheme.current), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Kaynağın güvenilirliğini, yayınların çalışırlığını, içeriklerin doğruluğunu ve bulunduğun ülkedeki yasal uygunluğunu kontrol etmek tamamen kullanıcının sorumluluğundadır. Yalnızca izleme ve erişim hakkına sahip olduğun içerikleri kullanmalısın.",
                            color = Ink.text,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        "Üçüncü taraf bağlantılar değişebilir, kapanabilir veya istenmeyen içerik barındırabilir. Kaynağı ekleyerek bu riskleri kabul etmiş olursun. HayalOS, üçüncü taraf yayınların içeriği veya kullanımından sorumlu değildir.",
                        color = Ink.muted,
                        fontSize = 10.sp
                    )
                    Text("Kaynak: ${pending.second}", color = Ink.muted, fontSize = 9.sp, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val selected = pendingCommunitySource
                    pendingCommunitySource = null
                    if (selected != null) {
                        val address = IptvRepository.normalizeCommunityPlaylistAddress(selected.second)
                        val existing = sources.firstOrNull { it.type == "m3u" && it.address == address }
                        if (existing != null) {
                            activeSourceId = existing.id
                            tab = "live"
                        } else {
                            val communitySource = IptvSource(
                                id = UUID.randomUUID().toString(),
                                name = selected.first,
                                type = "m3u",
                                address = address,
                                epgUrl = selected.third
                            )
                            sources = IptvVault.add(context, sources, communitySource)
                            activeSourceId = communitySource.id
                            tab = "live"
                        }
                    }
                }) { Text("Kabul et ve kaynağı ekle") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCommunitySource = null }) { Text("Vazgeç") }
            }
        )
    }

    if (showCloudStreamRepoDialog) {
        val (repoInputEnabled, repoInputGate) = rememberTvKeyboardGate()
        AlertDialog(
            onDismissRequest = { showCloudStreamRepoDialog = false },
            title = { Text("CloudStream deposu ekle", color = Color.White, fontWeight = FontWeight.Bold) },
            containerColor = themeColor(Color(0xFF182538), LocalTheme.current),
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CloudStream repo.json adresini HTTPS olarak gir. HayalOS bu adresi CloudStream uygulamasına aktarır; eklentiler CloudStream içinde yönetilir.", color = Ink.muted, fontSize = 11.sp)
                    OutlinedTextField(
                        value = cloudStreamRepoUrl,
                        onValueChange = { cloudStreamRepoUrl = it },
                        readOnly = !repoInputEnabled,
                        modifier = Modifier.fillMaxWidth().then(repoInputGate),
                        singleLine = true,
                        label = { Text("HTTPS depo adresi") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val raw = cloudStreamRepoUrl.trim()
                    val parsed = runCatching { Uri.parse(raw) }.getOrNull()
                    if (parsed != null && parsed.scheme.equals("https", true) && !parsed.host.isNullOrBlank()) {
                        val hostPath = raw.removePrefix("https://").trimEnd('/')
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("cloudstreamrepo://$hostPath"))
                        val opened = runCatching { context.startActivity(intent); true }.getOrDefault(false)
                        if (!opened) {
                            android.widget.Toast.makeText(context, "CloudStream bulunamadı. Depoyu eklemek için CloudStream'u yükle.", android.widget.Toast.LENGTH_LONG).show()
                        }
                        showCloudStreamRepoDialog = false
                        cloudStreamRepoUrl = ""
                    } else {
                        android.widget.Toast.makeText(context, "Geçerli bir HTTPS depo adresi gir.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) { Text("CloudStream'e aktar") }
            },
            dismissButton = {
                TextButton(onClick = { showCloudStreamRepoDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showAddDialog) {
        val (sourceInputEnabled, sourceInputGate) = rememberTvKeyboardGate()
        AlertDialog(
            onDismissRequest = { showAddDialog = false; addError = "" },
            title = { Text("IPTV kaynağı ekle", color = Color.White, fontWeight = FontWeight.Bold) },
            containerColor = themeColor(Color(0xFF182538), LocalTheme.current),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            text = {
                Column(
                    Modifier.heightIn(max = 430.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sourceType == "m3u", onClick = { sourceType = "m3u"; addError = "" })
                        Text("M3U URL")
                        RadioButton(selected = sourceType == "xtream", onClick = { sourceType = "xtream"; addError = "" })
                        Text("Xtream")
                        RadioButton(selected = sourceType == "json", onClick = { sourceType = "json"; addError = "" })
                        Text("JSON")
                        RadioButton(selected = sourceType == "stremio", onClick = { sourceType = "stremio"; addError = "" })
                        Text("Stremio / Nuvio")
                    }
                    if (sourceType == "m3u") {
                        Text("HAZIR KAYNAK KÜTÜPHANESİ", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                        Text("Canlı TV ayarlarında bulunan hazır kaynak adresleri burada toplandı. Birini seçtiğinde bağlantı kontrol ve onay ekranına geçilir.", color = Ink.muted, fontSize = 9.sp)
                        val communitySources = listOf(
                            Triple("IPTV-ORG • Dünya kanalları", "https://iptv-org.github.io/iptv/index.m3u", ""),
                            Triple("IPTV-ORG • Türkiye kanalları", "https://iptv-org.github.io/iptv/countries/tr.m3u", "https://iptv-org.github.io/epg/guides/tr.xml"),
                            Triple("IPTV-ORG • Spor", "https://iptv-org.github.io/iptv/categories/sports.m3u", ""),
                            Triple("IPTV Nexus • Türkiye", "https://dearbulut.github.io/iptv/playlists/country/tr.m3u", ""),
                            Triple("IPTV Nexus • Filmler", "https://dearbulut.github.io/iptv/playlists/vod/movies.m3u", ""),
                            Triple("IPTV Nexus • Diziler", "https://dearbulut.github.io/iptv/playlists/vod/series.m3u", "")
                        )
                        communitySources.chunked(6).forEach { sourceRow ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                sourceRow.forEach { sourceChoice ->
                                    FocusBox(Modifier.weight(1f).height(43.dp), RoundedCornerShape(8.dp), onClick = {
                                        pendingCommunitySource = Triple("Açık kaynak • ${sourceChoice.first}", sourceChoice.second, sourceChoice.third)
                                    }) { focused ->
                                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                            .background(if (focused) LocalTheme.current.hues.a.copy(alpha = .24f) else Color.White.copy(alpha = .045f))
                                            .border(1.dp, if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .09f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                                            Text(sourceChoice.first, color = Color.White, fontSize = 8.sp, fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                        }
                                    }
                                }
                                repeat(6 - sourceRow.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Text("GitHub / GitLab bağlantısı veya kendi M3U adresin için aşağıdaki adres alanını kullanabilirsin.", color = Ink.muted, fontSize = 9.sp)
                    }
                    OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Kaynak adı") }, singleLine = true)
                    OutlinedTextField(
                        value = sourceAddress,
                        onValueChange = { sourceAddress = it; addError = "" },
                        readOnly = !sourceInputEnabled,
                        modifier = Modifier.fillMaxWidth().then(sourceInputGate),
                        label = { Text(when (sourceType) { "xtream" -> "Sunucu adresi"; "json" -> "JSON URL veya JSON kodu (yapıştır)"; "stremio" -> "Stremio / Nuvio uyumlu manifest.json adresi"; else -> "M3U / M3U8 / Worker bağlantısı" }) },
                        singleLine = sourceType != "json",
                        minLines = if (sourceType == "json") 5 else 1,
                        maxLines = if (sourceType == "json") 8 else 1
                    )
                    if (sourceType == "xtream") {
                        OutlinedTextField(value = sourceUser, onValueChange = { sourceUser = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Kullanıcı adı") }, singleLine = true)
                        OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Şifre") }, singleLine = true)
                    }
                    Text("Gelişmiş kaynak seçenekleri", color = Ink.text, fontSize = 12.sp)
                    OutlinedTextField(value = sourceEpgUrl, onValueChange = { sourceEpgUrl = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("XMLTV / EPG adresi (isteğe bağlı)") }, singleLine = true)
                    OutlinedTextField(value = sourceUserAgent, onValueChange = { sourceUserAgent = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Özel User-Agent") }, singleLine = true)
                    OutlinedTextField(value = sourceReferer, onValueChange = { sourceReferer = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Referer adresi") }, singleLine = true)
                    OutlinedTextField(value = sourceCustomHeaders, onValueChange = { sourceCustomHeaders = it }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Özel HTTP başlıkları • Her satır: Ad: Değer") }, minLines = 2, maxLines = 4)
                    OutlinedTextField(value = sourceTimeout, onValueChange = { sourceTimeout = it.filter(Char::isDigit).take(2) }, readOnly = !sourceInputEnabled, modifier = Modifier.fillMaxWidth().then(sourceInputGate), label = { Text("Bağlantı zaman aşımı (5–60 sn)") }, singleLine = true)
                    if (addError.isNotBlank()) Text(addError, color = themeColor(Color(0xFFFFB4A9), LocalTheme.current), fontSize = 11.sp)
                    Text(
                        when (sourceType) {
                            "xtream" -> "Sunucu adresi ve kullanıcı bilgileri gir; tam player_api.php URL'sini de yapıştırabilirsin."
                            "json" -> "JSON içeriği doğrudan kaydedilir; Dosya seç ile JSON dosyası da eklenebilir."
                            "stremio" -> "Stremio protokolü uyumlu Nuvio eklentileri de eklenebilir. Katalog, afiş, tür ve açıklama verileri alınır. Özel Nuvio QuickJS eklentileri ve uygulamanın özel verileri otomatik okunmaz."
                            else -> "M3U / M3U8 URL'si veya Dosya seç. Uzantısız Worker bağlantıları da denenir."
                        },
                        color = Ink.muted, fontSize = 10.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { saveSource() }) { Text("Kaydet") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showAddDialog = false
                        filePicker.launch(arrayOf("audio/x-mpegurl", "application/x-mpegURL", "audio/mpegurl", "application/octet-stream", "*/*"))
                    }) { Text("Dosya seç") }
                    TextButton(onClick = { showAddDialog = false; addError = "" }) { Text("Vazgeç") }
                }
            }
        )
    }
}

private fun epgMatches(entry: IptvEntry, program: IptvProgram): Boolean =
    (entry.sourceId.isBlank() || program.sourceId == entry.sourceId) &&
        (if (entry.epgId.isNotBlank()) program.channelId.equals(entry.epgId, true)
        else program.channelId.equals(entry.name.trim(), true))

private fun iptvEpgLine(entry: IptvEntry, programs: List<IptvProgram>, dayOffset: Int = 0): String {
    if (entry.kind != "live" || programs.isEmpty()) return ""
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, dayOffset)
    }
    val dayStart = calendar.timeInMillis
    calendar.add(Calendar.DAY_OF_YEAR, 1)
    val dayEnd = calendar.timeInMillis
    val matching = programs.filter {
        epgMatches(entry, it) &&
            it.startMillis < dayEnd && it.endMillis > dayStart
    }.sortedBy { it.startMillis }
    if (dayOffset == 0) {
        val now = System.currentTimeMillis()
        val current = matching.firstOrNull { now >= it.startMillis && now < it.endMillis }
        val next = matching.firstOrNull { it.startMillis >= now }
        return buildList {
            current?.let { add("Şimdi: ${it.title}") }
            next?.let { add("Sonra: ${it.title}") }
        }.joinToString("  •  ")
    }
    return buildList {
        matching.getOrNull(0)?.let { add("İlk: ${it.title}") }
        matching.getOrNull(1)?.let { add("Sonra: ${it.title}") }
    }.joinToString("  •  ")
}

@Composable
private fun IptvEntryRow(
    item: IptvEntry,
    epgLine: String = "",
    epgPrograms: List<IptvProgram> = emptyList(),
    guideDayOffset: Int = 0,
    allEntries: List<IptvEntry> = emptyList(),
    favorite: Boolean,
    onFavorite: () -> Unit,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val poster = item.kind == "movie" || item.kind == "series"
    val accent = LocalTheme.current.hues.a
    var focused by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    val todayPrograms = remember(item.id, epgPrograms, guideDayOffset) {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, guideDayOffset)
        }
        val dayStart = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val dayEnd = calendar.timeInMillis
        epgPrograms.filter {
            ((item.epgId.isNotBlank() && it.channelId.equals(item.epgId, true)) ||
                (item.epgId.isBlank() && it.channelId.equals(item.name.trim(), true))) &&
                it.startMillis < dayEnd && it.endMillis > dayStart
        }.sortedBy { it.startMillis }
    }
    val seriesEpisodes = allEntries.filter { it.kind == "episode" && it.seriesId == item.seriesId }
    val seasonCount = seriesEpisodes.map { it.group }.filter { it.isNotBlank() }.distinct().size
    Row(
        Modifier.fillMaxWidth()
            .clip(androidx.compose.foundation.shape.CutCornerShape(12.dp))
            .background(if (focused) accent.copy(alpha = .24f) else themeColor(Color(0xAA172438), LocalTheme.current))
            .border(if (focused) 3.dp else 1.dp, if (focused) Color.White else Color.White.copy(alpha = .10f), androidx.compose.foundation.shape.CutCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() }
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (item.logo.isNotBlank()) {
            AsyncImage(
                model = item.logo,
                contentDescription = item.name,
                modifier = Modifier.size(
                    width = if (poster) 66.dp else 54.dp,
                    height = if (poster) 94.dp else 54.dp
                ).clip(RoundedCornerShape(if (poster) 8.dp else 12.dp))
                    .background(themeColor(Color(0xFF162235), LocalTheme.current)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                Modifier.size(width = if (poster) 66.dp else 54.dp, height = if (poster) 94.dp else 54.dp)
                    .clip(RoundedCornerShape(if (poster) 8.dp else 12.dp))
                    .background(themeColor(Color(0xFF162235), LocalTheme.current)),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    if (poster) Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                    null,
                    tint = accent,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.name, color = Color.White, fontSize = 13.sp, fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium, maxLines = 2)
            Text(item.group.ifBlank { if (poster) "Film / dizi" else "Canlı yayın" }, color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 10.sp, maxLines = 1)
            if (item.description.isNotBlank() && poster) {
                Text(item.description, color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 9.sp, maxLines = 2)
            }
            if (item.versionLabel.isNotBlank() && poster) {
                Text(item.versionLabel, color = accent, fontSize = 9.sp, maxLines = 1)
            }
            if (epgLine.isNotBlank()) {
                Text(epgLine, color = accent, fontSize = 9.sp, maxLines = 1)
            }
        }
        FocusBox(Modifier.size(36.dp), RoundedCornerShape(10.dp), selected = showDetails, onClick = { showDetails = true }) { infoFocused ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Icons.Rounded.Info, contentDescription = "Tüm yayın / içerik bilgileri",
                    tint = if (infoFocused || showDetails) accent else themeColor(Color(0xFFB8C4D3), LocalTheme.current))
            }
        }
        FocusBox(Modifier.size(36.dp), RoundedCornerShape(10.dp), selected = favorite, onClick = onFavorite) { favoriteFocused ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Icons.Rounded.Favorite, contentDescription = "Favori",
                    tint = if (favorite) LocalTheme.current.hues.a else if (favoriteFocused) Color.White else themeColor(Color(0xFFB8C4D3), LocalTheme.current))
            }
        }
        androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = "Oynat", tint = accent)
    }
    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            containerColor = themeColor(Color(0xFF182538), LocalTheme.current),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (item.logo.isNotBlank()) AsyncImage(model = item.logo, contentDescription = item.name,
                        modifier = Modifier.size(width = 58.dp, height = 78.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Column {
                        Text(item.name, color = Ink.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(if (item.kind == "live") "GÜNLÜK YAYIN AKIŞI" else if (item.kind == "movie") "FİLM BİLGİLERİ" else "DİZİ BİLGİLERİ",
                            color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (item.kind == "live") {
                        val now = System.currentTimeMillis()
                        if (todayPrograms.isEmpty()) {
                            Text("Bu kanal için bugüne ait EPG programı bulunamadı.", color = Ink.muted, fontSize = 12.sp)
                        }
                        todayPrograms.forEach { program ->
                            val isCurrent = now >= program.startMillis && now < program.endMillis
                            val progress = ((now - program.startMillis).toFloat() /
                                (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) accent.copy(alpha = .16f) else themeColor(Color(0x221B2B40), LocalTheme.current))
                                .border(if (isCurrent) 1.5.dp else 1.dp,
                                    if (isCurrent) accent.copy(alpha = .85f) else accent.copy(alpha = .16f),
                                    RoundedCornerShape(12.dp))
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(program.startMillis))} – ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date(program.endMillis))}",
                                        color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.weight(1f))
                                    if (isCurrent) Text("ŞİMDİ YAYINDA", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                                Text(program.title, color = Ink.text, fontSize = 12.sp, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium)
                                if (isCurrent) {
                                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                                        .background(accent.copy(alpha = .20f))) {
                                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
                                    }
                                }
                            }
                        }
                    } else {
                        val type = item.genre.ifBlank { item.group }.ifBlank { "Tür bilgisi yok" }
                        Text(type, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (item.imdbRating.isNotBlank()) Text("IMDb ★ ${item.imdbRating}", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        listOf("Yayın yılı" to item.releaseYear, "Yayın tarihi" to item.releaseDate, "Teknik / ses bilgisi" to item.versionLabel,
                            "Yönetmen" to item.director, "Oyuncular" to item.cast, "IMDb kimliği" to item.imdbId)
                            .filter { it.second.isNotBlank() }.forEach { (label, value) ->
                                Text("$label: $value", color = Ink.text, fontSize = 11.sp)
                            }
                        if (item.kind == "series") {
                            Text("Sezon: ${if (seasonCount > 0) seasonCount else "Kaynakta belirtilmemiş"}  •  Bölüm: ${if (seriesEpisodes.isNotEmpty()) seriesEpisodes.size else "Kaynakta belirtilmemiş"}",
                                color = Ink.text, fontSize = 11.sp)
                        }
                        Text(item.description.ifBlank { "Özet bilgisi kaynakta bulunmuyor." }, color = Ink.muted, fontSize = 11.sp)
                        Text("Afiş ve diğer bilgiler IPTV sağlayıcısının sunduğu verilerle sınırlıdır.", color = Ink.muted, fontSize = 9.sp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDetails = false }) { Text("Kapat") } }
        )
    }
}

@Composable
private fun IptvSettingsContent(
    context: Context,
    sources: List<IptvSource>,
    activeSourceId: String,
    onAdd: () -> Unit,
    onCloudStreamRepo: () -> Unit,
    onAddCommunity: (String, String, String) -> Unit,
    onSelect: (String) -> Unit,
    onEdit: (IptvSource) -> Unit,
    onTest: (IptvSource) -> Unit,
    testingSourceId: String,
    testMessage: String,
    epgStatus: String,
    onRefreshIntervalChanged: (Int) -> Unit,
    onRemove: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var autoPlay by remember { mutableStateOf(IptvPreferences.autoPlay(context)) }
    var preferTurkish by remember { mutableStateOf(IptvPreferences.preferTurkish(context)) }
    var fillScreen by remember { mutableStateOf(IptvPreferences.fillScreen(context)) }
    var zapInfo by remember { mutableStateOf(IptvPreferences.zapInfo(context)) }
    var hideAdult by remember { mutableStateOf(IptvPreferences.hideAdult(context)) }
    var sortAz by remember { mutableStateOf(IptvPreferences.sortAz(context)) }
    var autoNext by remember { mutableStateOf(IptvPreferences.autoNext(context)) }
    var autoReconnect by remember { mutableStateOf(IptvPreferences.autoReconnect(context)) }
    var refreshMinutes by remember { mutableStateOf(IptvPreferences.refreshMinutes(context)) }
    var bufferProfile by remember { mutableStateOf(IptvPreferences.bufferProfile(context)) }
    var controlsTimeoutSeconds by remember { mutableStateOf(IptvPreferences.controlsTimeoutSeconds(context)) }
    var preferredAudioLanguages by remember { mutableStateOf(IptvPreferences.preferredAudioLanguages(context)) }
    var preferredTextLanguages by remember { mutableStateOf(IptvPreferences.preferredTextLanguages(context)) }
    var languageMenuType by remember { mutableStateOf("") }
    var languageSearch by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var pinMode by remember { mutableStateOf("set") }
    var unlockAdultAfterPin by remember { mutableStateOf(false) }
    var settingsSection by remember { mutableStateOf("all") }
    val settingsSections = listOf(
        "all" to "Genel",
        "sources" to "Kaynaklar",
        "player" to "Oynatıcı",
        "catalog" to "Liste ve ebeveyn",
        "network" to "Ağ ve yenileme",
        "security" to "Güvenlik"
    )

    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            items(settingsSections, key = { it.first }) { section ->
                val sectionIcon = when (section.first) {
                    "sources" -> Icons.Rounded.FolderOpen
                    "player" -> Icons.Rounded.PlayArrow
                    "catalog" -> Icons.Rounded.Movie
                    "network" -> Icons.Rounded.Refresh
                    "security" -> Icons.Rounded.Info
                    else -> Icons.Rounded.Settings
                }
                GlassButton(section.second, sectionIcon, selected = settingsSection == section.first) {
                    settingsSection = section.first
                }
            }
        }
        if (settingsSection == "all" || settingsSection == "sources") {
        Panel(Modifier.fillMaxWidth()) {
            Text("CLOUDSTREAM EKLENTİ DEPOSU", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("CloudStream yüklüyse HTTPS depo adresini doğrudan onun depo ekleme ekranına aktar. Bu işlem HayalOS IPTV kaynaklarını değiştirmez.", color = Ink.muted, fontSize = 10.sp)
            GlassButton("CloudStream deposu ekle", Icons.Rounded.Add, onClick = onCloudStreamRepo)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kayıtlı kaynaklar", color = Ink.text, fontSize = 18.sp)
                Text("Eklediğin yayın listelerini ve hesapları buradan yönet. Hazır depo bağlantıları yalnızca Kaynak ekle penceresindedir.", color = Ink.muted, fontSize = 11.sp)
            }
            GlassButton("Kaynak ekle", Icons.Rounded.Add, onClick = onAdd)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Panel(Modifier.weight(1f)) {
                Text("KAYNAK", color = Ink.muted, fontSize = 9.sp)
                Text("${sources.size}", color = Ink.text, fontSize = 20.sp)
                Text("Kayıtlı bağlantı", color = Ink.muted, fontSize = 9.sp)
            }
            Panel(Modifier.weight(1f)) {
                Text("ETKİN", color = Ink.muted, fontSize = 9.sp)
                Text(if (activeSourceId.isBlank()) "Yok" else "Seçili", color = Ink.text, fontSize = 16.sp)
                Text("Seçili kaynak", color = Ink.muted, fontSize = 9.sp)
            }
        }
        if (sources.isEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Text("Henüz IPTV kaynağı eklenmedi.", color = Ink.text, fontSize = 13.sp)
                GlassButton("M3U veya Xtream ekle", Icons.Rounded.Add, onClick = onAdd)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 230.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(sources, key = { it.id }) { source ->
                    Panel(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Column(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(source.name, color = Ink.text, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                    if (activeSourceId == source.id) {
                                        Text("ETKİN", color = LocalTheme.current.hues.a, fontSize = 8.sp)
                                    }
                                }
                                Text(when (source.type) {
                                    "xtream" -> "Xtream Codes"
                                    "file" -> "Yerel liste dosyası"
                                    "json" -> "JSON URL / metin"
                                    else -> "M3U / M3U8 URL"
                                }, color = Ink.muted, fontSize = 10.sp)
                                Text(
                                    when (source.type) {
                                        "file" -> "Cihazdaki dosya"
                                        "json" -> if (source.address.trim().startsWith("http", true)) source.address else "Yapıştırılmış JSON içeriği"
                                        else -> source.address
                                    },
                                    color = Ink.muted, fontSize = 9.sp, maxLines = 1
                                )
                                Text(
                                    buildString {
                                        append("Zaman aşımı: ${source.timeoutSeconds} sn")
                                        if (source.epgUrl.isNotBlank()) append(" • EPG")
                                        if (source.userAgent.isNotBlank()) append(" • User-Agent")
                                        if (source.referer.isNotBlank()) append(" • Referer")
                                        if (source.customHeaders.isNotBlank()) append(" • Özel başlıklar")
                                    },
                                    color = Ink.muted, fontSize = 9.sp, maxLines = 1
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                item { GlassButton(if (activeSourceId == source.id) "Etkin" else "Seç", Icons.Rounded.LiveTv) { onSelect(source.id) } }
                                item { GlassButton("Ayarlar", Icons.Rounded.Settings) { onEdit(source) } }
                                item { GlassButton(if (testingSourceId == source.id) "Test…" else "Test et", Icons.Rounded.PlayArrow, selected = testingSourceId == source.id) { onTest(source) } }
                                item { GlassButton("Yenile", Icons.Rounded.Refresh) { if (activeSourceId == source.id) onRefresh() else onSelect(source.id) } }
                                item { GlassButton("Sil", Icons.Rounded.Delete) { onRemove(source.id) } }
                            }
                        }
                    }
                }
            }
            if (testMessage.isNotBlank()) {
                Panel(Modifier.fillMaxWidth()) {
                    Text(testMessage, color = if (testMessage.contains("başarılı")) LocalTheme.current.hues.a else Ink.muted, fontSize = 10.sp)
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Text("EPG / TV rehberi", color = Ink.text, fontSize = 12.sp)
                Text(epgStatus, color = Ink.muted, fontSize = 10.sp)
                Text("Her kaynağa ayrı XMLTV adresi ekle; M3U kaynaklarında tvg-id üzerinden eşleşir.", color = Ink.muted, fontSize = 9.sp)
            }
        }

        }
        if (settingsSection == "all" || settingsSection == "player") {
        Text("Oynatıcı tercihleri", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            IptvPreferenceSwitch("Otomatik oynatmayı başlat", "İçerik seçildiğinde oynatmayı otomatik başlatır.", autoPlay) {
                autoPlay = it; IptvPreferences.setAutoPlay(context, it)
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.line)
            IptvPreferenceSwitch("Türkçe altyazıyı tercih et", "Yayın Türkçe altyazı sunuyorsa otomatik seçer.", preferTurkish) {
                preferTurkish = it; IptvPreferences.setPreferTurkish(context, it)
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.line)
            IptvPreferenceSwitch("Kanal değişim bilgisini göster", "Kanal değiştirildiğinde adını kısa süre ekranda gösterir.", zapInfo) {
                zapInfo = it; IptvPreferences.setZapInfo(context, it)
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.line)
            IptvPreferenceSwitch("Görüntüyü ekrana yay", "Kapalı: oranı koruyarak sığdırır. Açık: ekranı doldurur, kenarlardan kırpabilir.", fillScreen) {
                fillScreen = it; IptvPreferences.setFillScreen(context, it)
            }
        }
        Text("Oynatıcı kontrol paneli", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            Text("Kontrollerin otomatik gizlenme süresi", color = Ink.text, fontSize = 12.sp)
            Text("Kumanda veya dokunmatik etkileşimden sonra panelin ekranda kalacağı süre. 0 seçeneği otomatik gizlemeyi kapatır.", color = Ink.muted, fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(3 to "3 sn", 6 to "6 sn", 10 to "10 sn", 0 to "Gizleme").forEach { option ->
                    GlassButton(option.second, Icons.Rounded.Settings, selected = controlsTimeoutSeconds == option.first) {
                        controlsTimeoutSeconds = option.first
                        IptvPreferences.setControlsTimeoutSeconds(context, option.first)
                    }
                }
            }
        }
        Text("Ses dili öncelikleri", color = Ink.text, fontSize = 16.sp)
        Text("Dil listesini açıp istediğin dilleri seç. Seçim sırası yayın içindeki ses izlerine uygulanır.", color = Ink.muted, fontSize = 10.sp)
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seçili ses dilleri", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(preferredAudioLanguages.mapNotNull { code -> iptvLanguageChoices.firstOrNull { it.first == code }?.second }.ifEmpty { listOf("Otomatik") }.joinToString(" • "), color = Ink.muted, fontSize = 9.sp, maxLines = 2)
                }
                GlassButton(if (languageMenuType == "audio") "Kapat" else "Dil seç", Icons.Rounded.VolumeUp) {
                    languageMenuType = if (languageMenuType == "audio") "" else "audio"
                }
            }
            if (languageMenuType.isNotBlank()) {
                val audioMode = languageMenuType == "audio"
                val selectedLanguages = if (audioMode) preferredAudioLanguages else preferredTextLanguages
                val filteredLanguages = iptvLanguageChoices.filter { (code, label) ->
                    languageSearch.isBlank() || label.contains(languageSearch, true) || code.contains(languageSearch, true)
                }
                AlertDialog(
                    onDismissRequest = { languageMenuType = ""; languageSearch = "" },
                    containerColor = Color(0xFF101B2A),
                    titleContentColor = Color.White,
                    textContentColor = Color.White,
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (audioMode) "Ses dili tercihleri" else "Altyazı dili tercihleri", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${selectedLanguages.size} dil seçildi • Birden fazla seçim yapabilirsin", color = themeColor(Color(0xFF9EADBF), LocalTheme.current), fontSize = 10.sp)
                        }
                    },
                    text = {
                        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = languageSearch, onValueChange = { languageSearch = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Dil ara") }, placeholder = { Text("Türkçe, İngilizce…") })
                            Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                filteredLanguages.chunked(6).forEach { languageRow ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        languageRow.forEach { (code, label) ->
                                            val selected = code in selectedLanguages
                                            FocusBox(Modifier.weight(1f).height(39.dp), RoundedCornerShape(7.dp), selected = selected, onClick = {
                                                IptvPreferences.togglePreferredLanguage(context, audioMode, code, !selected)
                                                if (audioMode) preferredAudioLanguages = IptvPreferences.preferredAudioLanguages(context)
                                                else preferredTextLanguages = IptvPreferences.preferredTextLanguages(context)
                                            }) { focused ->
                                                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp))
                                                    .background(if (selected || focused) LocalTheme.current.hues.a.copy(alpha = if (focused) .30f else .18f) else Color.White.copy(alpha = .035f))
                                                    .border(1.dp, if (selected || focused) LocalTheme.current.hues.a.copy(alpha = .75f) else Color.White.copy(alpha = .08f), RoundedCornerShape(7.dp))
                                                    .padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
                                                    Text((if (selected) "✓ " else "") + label, color = Color.White, fontSize = 8.sp, fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Normal, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                                }
                                            }
                                        }
                                        repeat(6 - languageRow.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                                if (filteredLanguages.isEmpty()) Text("Aramayla eşleşen dil bulunamadı.", color = Ink.muted, fontSize = 11.sp)
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { languageMenuType = ""; languageSearch = "" }) { Text("Tamam") } },
                    dismissButton = { TextButton(onClick = {
                        if (audioMode) { IptvPreferences.togglePreferredLanguage(context, true, "tr", false); preferredAudioLanguages = IptvPreferences.preferredAudioLanguages(context) }
                        else { IptvPreferences.togglePreferredLanguage(context, false, "tr", false); preferredTextLanguages = IptvPreferences.preferredTextLanguages(context) }
                    }) { Text("Türkçeyi kaldır") } }
                )
            }
        }
        Text("Altyazı dili öncelikleri", color = Ink.text, fontSize = 16.sp)
        Text("Altyazı tercihlerini ses dillerinden bağımsız seçebilirsin.", color = Ink.muted, fontSize = 10.sp)
        Panel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Seçili altyazı dilleri", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(preferredTextLanguages.mapNotNull { code -> iptvLanguageChoices.firstOrNull { it.first == code }?.second }.ifEmpty { listOf("Otomatik / Türkçe") }.joinToString(" • "), color = Ink.muted, fontSize = 9.sp, maxLines = 2)
                }
                GlassButton(if (languageMenuType == "text") "Kapat" else "Dil seç", Icons.Rounded.Info) {
                    languageSearch = ""
                    languageMenuType = if (languageMenuType == "text") "" else "text"
                }
            }
        }
        }
        if (settingsSection == "all" || settingsSection == "catalog") {
        Text("İçerik ve liste yönetimi", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            IptvPreferenceSwitch("Yetişkin içerikleri gizle", "Yetişkin içerikleri listelerden saklar. Gizlemeyi kapatmak için PIN gerekir.", hideAdult) {
                if (it) {
                    hideAdult = true
                    IptvPreferences.setHideAdult(context, true)
                } else {
                    unlockAdultAfterPin = true
                    pinMode = if (IptvPreferences.hasParentalPin(context)) "verify" else "set"
                    pinInput = ""
                    pinError = ""
                    settingsSection = "security"
                    showPinDialog = true
                }
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.line)
            IptvPreferenceSwitch("Kanal ve içerikleri A–Z sırala", "Listeleri ada göre alfabetik sıralar.", sortAz) {
                sortAz = it; IptvPreferences.setSortAz(context, it)
            }
        }
        }
        if (settingsSection == "all" || settingsSection == "network") {
        Text("Otomatik liste yenileme", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            Text("Kaynak yenileme aralığı", color = Ink.text, fontSize = 12.sp)
            Text("Uygulama açıkken seçili IPTV listesini belirlenen sürede yeniden yükler.", color = Ink.muted, fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Kapalı", 15 to "15 dk", 30 to "30 dk", 60 to "1 saat").forEach { option ->
                    GlassButton(option.second, Icons.Rounded.Refresh, selected = refreshMinutes == option.first) {
                        refreshMinutes = option.first
                        IptvPreferences.setRefreshMinutes(context, option.first)
                        onRefreshIntervalChanged(option.first)
                    }
                }
            }
        }
        Text("Görüntü akışı ve ağ performansı", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            Text("Tamponlama profili", color = Ink.text, fontSize = 12.sp)
            Text("Ağ durumuna göre başlangıç gecikmesi ve yeniden tamponlama dengesi.", color = Ink.muted, fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("fast" to "Hızlı zap", "balanced" to "Dengeli", "stable" to "Zayıf ağ").forEach { option ->
                    GlassButton(option.second, Icons.Rounded.Settings, selected = bufferProfile == option.first) {
                        bufferProfile = option.first
                        IptvPreferences.setBufferProfile(context, option.first)
                    }
                }
            }
        }
        Text("DNS ve VPN bağlantı araçları", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            Text("Ağ erişim sorunlarını gider", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("Özel DNS yalnızca alan adı çözümlemesini etkiler. Çalışmayan, süresi dolmuş veya yetkisiz yayın adreslerini düzeltmez. VPN kullanımı cihazın tüm ağ bağlantılarını etkileyebilir; yalnızca güvendiğin sağlayıcıyı seç.", color = Ink.muted, fontSize = 9.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                GlassButton("Özel DNS ayarları", Icons.Rounded.Settings) {
                    runCatching {
                        val action = if (android.os.Build.VERSION.SDK_INT >= 28)
                            "android.settings.PRIVATE_DNS_SETTINGS"
                        else android.provider.Settings.ACTION_WIRELESS_SETTINGS
                        context.startActivity(android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
                GlassButton("VPN ayarları", Icons.Rounded.Settings) {
                    runCatching {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_VPN_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            }
        }
        Text("Otomatik oynatma ve bağlantı", color = Ink.text, fontSize = 16.sp)
        Panel(Modifier.fillMaxWidth()) {
            IptvPreferenceSwitch("Sonraki bölümü otomatik oynat", "Bölüm bittiğinde listedeki bir sonraki bölümü başlatır.", autoNext) {
                autoNext = it; IptvPreferences.setAutoNext(context, it)
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.line)
            IptvPreferenceSwitch("Yayın hatasında otomatik yeniden bağlan", "Bağlantı kesilirse oynatmayı en fazla 3 kez yeniden dener.", autoReconnect) {
                autoReconnect = it; IptvPreferences.setAutoReconnect(context, it)
            }
        }
        }
        if (settingsSection == "all" || settingsSection == "security") {
        Panel(Modifier.fillMaxWidth()) {
            Text("Ebeveyn PIN koruması", color = Ink.text, fontSize = 13.sp)
            Text(
                if (IptvPreferences.hasParentalPin(context)) "PIN etkin • yetişkin içerik filtresini değiştirmek için doğrulama gerekir."
                else "En az 4 haneli PIN belirleyerek içerik filtresini koru.",
                color = Ink.muted, fontSize = 10.sp
            )
            GlassButton(if (IptvPreferences.hasParentalPin(context)) "PIN değiştir" else "PIN belirle", Icons.Rounded.Settings) {
                unlockAdultAfterPin = false
                pinMode = if (IptvPreferences.hasParentalPin(context)) "verify" else "set"
                pinInput = ""
                pinError = ""
                settingsSection = "security"
                showPinDialog = true
            }
        }
        if (showPinDialog) {
            val (parentalPinEditing, parentalPinGate) = rememberTvKeyboardGate()
            AlertDialog(
                onDismissRequest = { showPinDialog = false; pinInput = "" },
                title = { Text(if (pinMode == "verify") "Ebeveyn PIN doğrulama" else "Ebeveyn PIN belirle") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (pinMode == "verify") "Yetişkin içerik filtresini kapatmak için mevcut PIN'i gir." else "En az 4 karakterli bir PIN belirle. Bu PIN yalnızca bu cihazda saklanır.")
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter(Char::isDigit).take(8); pinError = "" },
                            readOnly = !parentalPinEditing,
                            modifier = Modifier.fillMaxWidth().then(parentalPinGate),
                            singleLine = true,
                            label = { Text("PIN") }
                        )
                        if (pinError.isNotBlank()) Text(pinError, color = themeColor(Color(0xFFFF8A80), LocalTheme.current), fontSize = 11.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        when (pinMode) {
                            "verify" -> {
                                if (IptvPreferences.verifyParentalPin(context, pinInput)) {
                                    if (unlockAdultAfterPin) {
                                        hideAdult = false
                                        IptvPreferences.setHideAdult(context, false)
                                        showPinDialog = false
                                    } else {
                                        pinMode = "set"
                                        pinInput = ""
                                        pinError = "Doğrulandı. Şimdi yeni PIN'i gir."
                                    }
                                } else pinError = "PIN hatalı."
                            }
                            else -> {
                                if (pinInput.length < 4) pinError = "PIN en az 4 haneli olmalı."
                                else {
                                    IptvPreferences.setParentalPin(context, pinInput)
                                    showPinDialog = false
                                    if (unlockAdultAfterPin) {
                                        hideAdult = false
                                        IptvPreferences.setHideAdult(context, false)
                                    }
                                }
                            }
                        }
                    }) { Text(if (pinMode == "verify") "Doğrula" else "Kaydet") }
                },
                dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Vazgeç") } }
            )
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Bağlantı ve yayın bilgileri", color = Ink.text, fontSize = 13.sp)
            Text("• Xtream kullanıcı adı ve şifresi Android Keystore ile şifrelenerek saklanır.", color = Ink.muted, fontSize = 10.sp)
            Text("• HTTPS kullanılması önerilir. Bazı eski IPTV sunucuları HTTP gerektirebilir.", color = Ink.muted, fontSize = 10.sp)
            Text("• EPG, catch-up, arşiv ve alternatif kalite seçenekleri sağlayıcının sunduğu verilere bağlıdır.", color = Ink.muted, fontSize = 10.sp)
            Text("• HayalOS yayın veya abonelik sağlamaz; yalnızca eklediğin ve erişim hakkına sahip olduğun kaynakları oynatır.", color = Ink.muted, fontSize = 10.sp)
        }
        }
    }
}


private val iptvLanguageChoices = listOf(
    "af" to "Afrikaanca", "sq" to "Arnavutça", "am" to "Amharca", "ar" to "Arapça",
    "hy" to "Ermenice", "az" to "Azerice", "eu" to "Baskça", "be" to "Belarusça",
    "bn" to "Bengalce", "bs" to "Boşnakça", "bg" to "Bulgarca", "my" to "Burmaca",
    "ca" to "Katalanca", "zh" to "Çince", "hr" to "Hırvatça", "cs" to "Çekçe",
    "da" to "Danca", "nl" to "Felemenkçe", "en" to "İngilizce", "et" to "Estonca",
    "fi" to "Fince", "fr" to "Fransızca", "gl" to "Galiçyaca", "ka" to "Gürcüce",
    "de" to "Almanca", "el" to "Yunanca", "gu" to "Guceratça", "he" to "İbranice",
    "hi" to "Hintçe", "hu" to "Macarca", "is" to "İzlandaca", "id" to "Endonezce",
    "ga" to "İrlandaca", "it" to "İtalyanca", "ja" to "Japonca", "jv" to "Cavaca",
    "kn" to "Kannada", "kk" to "Kazakça", "km" to "Kmerce", "ko" to "Korece",
    "lo" to "Laoca", "lv" to "Letonca", "lt" to "Litvanca", "mk" to "Makedonca",
    "ms" to "Malayca", "ml" to "Malayalam", "mr" to "Marathice", "mn" to "Moğolca",
    "ne" to "Nepalce", "tr" to "Türkçe"
)

@Composable
private fun IptvPreferenceSwitch(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Ink.text, fontSize = 12.sp)
            Text(detail, color = Ink.muted, fontSize = 9.sp)
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


/** YouTube sayfa adreslerinden video kimliğini çıkarır; kanal/playlist sayfalarını tahmin etmez. */
private fun extractYouTubeVideoId(rawUrl: String): String? = runCatching {
    val uri = Uri.parse(rawUrl.trim())
    val host = uri.host?.lowercase(Locale.ROOT) ?: return@runCatching null
    val isYouTubeHost = host == "youtu.be" ||
        host == "youtube.com" || host.endsWith(".youtube.com") ||
        host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com")
    if (!isYouTubeHost) return@runCatching null
    val segments = uri.pathSegments
    val candidate = when {
        host == "youtu.be" -> segments.firstOrNull()
        !uri.getQueryParameter("v").isNullOrBlank() -> uri.getQueryParameter("v")
        segments.firstOrNull() in setOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
        else -> null
    }
    candidate?.takeIf { Regex("^[A-Za-z0-9_-]{6,20}$").matches(it) }
}.getOrNull()

@Composable
private fun YouTubeStreamSurface(
    videoId: String,
    autoPlay: Boolean,
    onPlayerReady: (YouTubePlayer) -> Unit,
    onPlayerError: (String) -> Unit,
    onTap: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var playerView by remember { mutableStateOf<YouTubePlayerView?>(null) }
    var player by remember { mutableStateOf<YouTubePlayer?>(null) }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            YouTubePlayerView(viewContext).apply {
                enableAutomaticInitialization = false
                isFocusable = true
                isFocusableInTouchMode = true
                keepScreenOn = true
                lifecycleOwner.lifecycle.addObserver(this)
                val options = IFramePlayerOptions.Builder(viewContext)
                    .controls(1)
                    .fullscreen(0)
                    .autoplay(0)
                    .build()
                initialize(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        player = youTubePlayer
                        onPlayerReady(youTubePlayer)
                    }

                    override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                        onPlayerError(error.name)
                    }
                }, options)
                setOnClickListener { onTap() }
                playerView = this
            }
        },
        update = { view -> view.setOnClickListener { onTap() } }
    )

    LaunchedEffect(player, videoId, autoPlay) {
        player?.let {
            if (autoPlay) it.loadVideo(videoId, 0f) else it.cueVideo(videoId, 0f)
        }
    }

    DisposableEffect(playerView, lifecycleOwner) {
        val view = playerView
        onDispose {
            view?.let {
                lifecycleOwner.lifecycle.removeObserver(it)
                it.release()
            }
            player = null
        }
    }
}


@Composable
private fun IptvPlayerAction(
    label: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = LocalTheme.current.hues.a
    FocusBox(modifier.height(32.dp), RoundedCornerShape(9.dp), selected = selected, onClick = onClick) { focused ->
        Box(
            Modifier.fillMaxSize()
                .background(if (focused || selected) accent.copy(alpha = if (focused) .42f else .22f) else Color.White.copy(alpha = .055f), RoundedCornerShape(9.dp))
                .border(1.dp, if (focused || selected) accent.copy(alpha = .70f) else Color.White.copy(alpha = .09f), RoundedCornerShape(9.dp))
                .padding(horizontal = 7.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun IptvPlayerScreen(
    entry: IptvEntry,
    entries: List<IptvEntry>,
    source: IptvSource?,
    epgPrograms: List<IptvProgram>,
    favorites: Set<String>,
    onFavorite: (String, String) -> Unit,
    onSelect: (IptvEntry) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val audio = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    }
    // Player ve track selector içerik değişirken korunur; yalnızca medya kaynağı değiştirilir.
    val preferredAudioLanguages = IptvPreferences.preferredAudioLanguages(context)
    val preferredTextLanguages = IptvPreferences.preferredTextLanguages(context)
    val trackSelector = remember(context, preferredAudioLanguages, preferredTextLanguages) {
        DefaultTrackSelector(context).apply {
            // Dil tercihleri değiştiğinde yeni seçici oluşturulur; eski parça seçimi takılı kalmaz.
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguages(*preferredAudioLanguages.toTypedArray())
                    .setPreferredTextLanguages(*preferredTextLanguages.toTypedArray())
                    .build()
            )
        }
    }
    val bufferProfile = IptvPreferences.bufferProfile(context)
    val mediaDataSourceFactory = remember(context, source?.userAgent, source?.referer, source?.timeoutSeconds) {
        val headers = source?.let { IptvRepository.requestHeaders(it) }.orEmpty()
        val timeoutMs = (source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(source?.userAgent?.takeIf { it.isNotBlank() } ?: IPTV_DEFAULT_USER_AGENT)
            .setConnectTimeoutMs(timeoutMs)
            .setReadTimeoutMs(timeoutMs)
            .setDefaultRequestProperties(headers)
        DefaultDataSource.Factory(context, httpFactory)
    }
    val loadControl = remember(bufferProfile) {
        val values = when (bufferProfile) {
            "fast" -> intArrayOf(2_000, 12_000, 500, 1_000)
            "stable" -> intArrayOf(30_000, 90_000, 2_500, 5_000)
            else -> intArrayOf(15_000, 50_000, 1_500, 3_000)
        }
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(values[0], values[1], values[2], values[3])
            .build()
    }
    val exoPlayer = remember(context, source?.id, source?.userAgent, source?.referer, source?.timeoutSeconds, bufferProfile) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(mediaDataSourceFactory))
            .build()
    }
    val youtubeVideoId = remember(entry.streamUrl) { extractYouTubeVideoId(entry.streamUrl) }
    var youtubePlayer by remember(entry.id) { mutableStateOf<YouTubePlayer?>(null) }
    var youtubeCurrentSecond by remember(entry.id) { mutableStateOf(0f) }
    var youtubePlaybackError by remember(entry.id) { mutableStateOf("") }
    var overlayVisible by remember { mutableStateOf(false) }
    var overlayActivity by remember { mutableStateOf(0) }
    var epgClockMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val controlsFocusRequester = remember { FocusRequester() }
    val listFocusRequester = remember { FocusRequester() }
    val playerRootFocusRequester = remember { FocusRequester() }
    var playerFocusTarget by remember { mutableStateOf("list") }
    LaunchedEffect(entry.id, entry.kind, epgPrograms, overlayVisible) {
        if (entry.kind == "live" && overlayVisible && epgPrograms.isNotEmpty()) {
            while (true) {
                epgClockMillis = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { playerRootFocusRequester.requestFocus() }
    }
    LaunchedEffect(overlayVisible, playerFocusTarget) {
        if (overlayVisible) {
            delay(180)
            if (playerFocusTarget == "controls") {
                runCatching { controlsFocusRequester.requestFocus() }
                    .onFailure { runCatching { listFocusRequester.requestFocus() } }
            } else {
                runCatching { listFocusRequester.requestFocus() }
                    .onFailure { runCatching { controlsFocusRequester.requestFocus() } }
            }
        } else {
            delay(80)
            runCatching { playerRootFocusRequester.requestFocus() }
        }
    }
    // Oynatıcı bilgi ve kontrol katmanı, kumanda etkileşimi kesilince kendini gizler.
    LaunchedEffect(overlayVisible, overlayActivity, entry.id) {
        if (overlayVisible) {
            delay(7_000L)
            overlayVisible = false
        }
    }
    var zapInfoVisible by remember { mutableStateOf(false) }
    LaunchedEffect(entry.id, zapInfoVisible) { if (zapInfoVisible) { delay(1800); zapInfoVisible = false } }
    var selectedKind by remember { mutableStateOf(if (entry.kind == "episode") "episode" else entry.kind) }
    var playerChannelGroup by remember(entry.id) { mutableStateOf("Tümü") }
    var playerChannelQuery by remember(entry.id) { mutableStateOf("") }
    val recentLiveChannels = remember { androidx.compose.runtime.mutableStateListOf<IptvEntry>() }
    var selectedSeason by remember { mutableStateOf("Tümü") }
    var selectedSeriesId by remember(entry.id) { mutableStateOf(entry.seriesId) }
    var muted by remember { mutableStateOf(false) }
    var volumeLevel by remember { mutableStateOf(audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)) }
    var volumeVisible by remember { mutableStateOf(false) }
    var showQualityInfo by remember { mutableStateOf(false) }
    var showProgramInfo by remember { mutableStateOf(false) }
    var showChannelActions by remember { mutableStateOf(false) }
    var lastChannel by remember { mutableStateOf<IptvEntry?>(null) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableStateOf(0) }
    val maxVolume = remember(audio) { audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val adjustVolume: (Int) -> Unit = { direction ->
        audio.adjustStreamVolume(
            android.media.AudioManager.STREAM_MUSIC,
            if (direction > 0) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER,
            android.media.AudioManager.FLAG_SHOW_UI
        )
        volumeLevel = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        muted = volumeLevel == 0
        volumeVisible = true
    }
    LaunchedEffect(volumeVisible, volumeLevel) {
        if (volumeVisible) { delay(1900); volumeVisible = false }
    }
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60_000L)
            if (youtubeVideoId != null) youtubePlayer?.pause() else exoPlayer.pause()
            sleepMinutes = 0
            overlayVisible = true
        }
    }
    LaunchedEffect(entry.kind, entry.seriesId) {
        selectedKind = if (entry.kind == "episode") "episode" else entry.kind
        if (entry.kind == "episode") selectedSeriesId = entry.seriesId
    }

    LaunchedEffect(entry.streamUrl, youtubeVideoId) {
        youtubePlaybackError = ""
        youtubePlayer = null
        if (youtubeVideoId == null && entry.streamUrl.isNotBlank()) {
            val path = runCatching { Uri.parse(entry.streamUrl).path.orEmpty() }.getOrDefault("")
            val extension = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val explicitType = when (extension) {
                "m3u8" -> MimeTypes.APPLICATION_M3U8
                "mpd" -> MimeTypes.APPLICATION_MPD
                else -> null
            }
            val detectedType = explicitType ?: if (extension.isBlank()) {
                withContext(Dispatchers.IO) { IptvRepository.detectStreamMimeType(entry.streamUrl, source) }
            } else null
            val mediaItem = MediaItem.Builder()
                .setUri(entry.streamUrl)
                .apply { detectedType?.let { setMimeType(it) } }
                .build()
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = IptvPreferences.autoPlay(context)
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }
    DisposableEffect(youtubePlayer) {
        val activePlayer = youtubePlayer
        val listener = object : AbstractYouTubePlayerListener() {
            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                youtubeCurrentSecond = second
            }
        }
        activePlayer?.addListener(listener)
        onDispose { activePlayer?.removeListener(listener) }
    }
    BackHandler {
        if (overlayVisible) overlayVisible = false else onBack()
    }

    fun seekBy(deltaMillis: Long) {
        if (youtubeVideoId != null) {
            youtubePlayer?.seekTo((youtubeCurrentSecond + deltaMillis / 1000f).coerceAtLeast(0f))
        } else {
            val target = (exoPlayer.currentPosition + deltaMillis).coerceAtLeast(0L)
            val duration = exoPlayer.duration
            exoPlayer.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
        }
        overlayVisible = true
        overlayActivity++
    }

    val availableKinds = listOf("live", "movie", "series", "episode")
        .filter { kind -> entries.any { it.kind == kind } }
    val selectedSeriesEpisodes = entries.filter {
        it.kind == "episode" && (selectedSeriesId.isBlank() || it.seriesId == selectedSeriesId)
    }
    val availableSeasons = selectedSeriesEpisodes.map { it.group }.filter { it.isNotBlank() }.distinct()
        .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: Int.MAX_VALUE }
    val initialCategory = when {
        entries.any { it.kind == "live" } -> "live"
        entries.any { it.kind == "movie" } -> "movie"
        else -> "series"
    }
    val visibleItems = entries.distinctBy { it.sourceId + "|" + it.id }.filter { item ->
        when (selectedKind) {
            "episode" -> item.kind == "episode" &&
                (selectedSeriesId.isBlank() || item.seriesId == selectedSeriesId) &&
                (selectedSeason == "Tümü" || item.group == selectedSeason)
            "series" -> item.kind == "series"
            else -> item.kind == selectedKind
        }
    }.filterNot { item ->
        IptvPreferences.hideAdult(context) &&
            (item.name + " " + item.group).contains(Regex("(?i)(\\bxxx\\b|\\badult\\b|18\\+|porn|porno|erotik|\\bsex\\b|\\bhot\\b)"))
    }
    val currentIndex = visibleItems.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }.coerceAtLeast(0)
    val playerChannelGroups = remember(visibleItems, selectedKind, favorites) {
        val groups = visibleItems.filter { it.kind == "live" }
            .map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
        buildList {
            add("Tümü")
            if (visibleItems.any { it.kind == "live" && IptvVault.isFavorite(favorites, it.id, it.sourceId) }) add("Favoriler")
            addAll(groups)
        }
    }
    val playerVisibleItems = remember(visibleItems, selectedKind, playerChannelGroup, favorites) {
        when {
            selectedKind != "live" || playerChannelGroup == "Tümü" -> visibleItems
            playerChannelGroup == "Favoriler" -> visibleItems.filter {
                it.kind == "live" && IptvVault.isFavorite(favorites, it.id, it.sourceId)
            }
            else -> visibleItems.filter { it.kind != "live" || it.group.ifBlank { "Diğer" } == playerChannelGroup }
        }
    }
    val playerFilteredItems = remember(playerVisibleItems, playerChannelQuery) {
        if (playerChannelQuery.isBlank()) playerVisibleItems
        else playerVisibleItems.filter { item ->
            item.name.contains(playerChannelQuery.trim(), ignoreCase = true) ||
                item.group.contains(playerChannelQuery.trim(), ignoreCase = true) ||
                iptvEpgLine(item, epgPrograms).contains(playerChannelQuery.trim(), ignoreCase = true)
        }
    }
    val playbackItems = visibleItems.filter { it.streamUrl.isNotBlank() }
    val playbackIndex = playbackItems.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val selectChannel: (IptvEntry) -> Unit = { nextEntry ->
        if (nextEntry.id != entry.id || nextEntry.sourceId != entry.sourceId) {
            if (entry.kind == "live") {
                lastChannel = entry
                recentLiveChannels.removeAll { it.id == entry.id && it.sourceId == entry.sourceId }
                recentLiveChannels.add(0, entry)
                while (recentLiveChannels.size > 8) recentLiveChannels.removeAt(recentLiveChannels.lastIndex)
            }
            onSelect(nextEntry)
        }
    }
    val stepPlayback: (Int) -> Unit = { step ->
        val candidates = if (selectedKind == "live") {
            visibleItems.filter { it.kind == "live" && it.streamUrl.isNotBlank() }
        } else playbackItems
        val index = candidates.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
        if (index >= 0) candidates.getOrNull(index + step)?.let(selectChannel)
    }
    // Native PlayerView dokunma olaylarını doğrudan alır; Compose katmanına
    // bağlı kalmadan gerçek parmak hareketinden kanal/medya eylemi üretir.
    val playerTouchOrigin = remember(entry.id) { FloatArray(2) }
    var playerTouchMoved by remember(entry.id) { mutableStateOf(false) }
    val handlePlayerSwipe: (Float, Float) -> Unit = { dx, dy ->
        when {
            selectedKind == "live" -> {
                val step = if (kotlin.math.abs(dy) >= kotlin.math.abs(dx)) {
                    if (dy < 0f) 1 else -1
                } else {
                    if (dx < 0f) 1 else -1
                }
                stepPlayback(step)
                zapInfoVisible = IptvPreferences.zapInfo(context)
            }
            kotlin.math.abs(dx) >= kotlin.math.abs(dy) && selectedKind == "episode" -> {
                stepPlayback(if (dx < 0f) 1 else -1)
                overlayVisible = true
                playerFocusTarget = "controls"
            }
            kotlin.math.abs(dx) >= kotlin.math.abs(dy) -> {
                seekBy(if (dx < 0f) 10_000L else -10_000L)
            }
            else -> {
                overlayVisible = true
                playerFocusTarget = "controls"
                overlayActivity++
            }
        }
    }
    val nativePlayerTouch: (MotionEvent) -> Boolean = { event ->
        val threshold = 48f * context.resources.displayMetrics.density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                playerTouchOrigin[0] = event.x
                playerTouchOrigin[1] = event.y
                playerTouchMoved = false
                true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - playerTouchOrigin[0]
                val dy = event.y - playerTouchOrigin[1]
                if (!playerTouchMoved && maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) > threshold) {
                    playerTouchMoved = true
                    handlePlayerSwipe(dx, dy)
                }
                true
            }
            MotionEvent.ACTION_UP -> {
                if (!playerTouchMoved) overlayVisible = !overlayVisible
                true
            }
            MotionEvent.ACTION_CANCEL -> true
            else -> true
        }
    }
    val currentEpgProgram = remember(entry.id, entry.epgId, entry.name, epgPrograms, epgClockMillis) {
        if (entry.kind != "live") null else epgPrograms.firstOrNull { program ->
            epgMatches(entry, program) &&
                epgClockMillis >= program.startMillis && epgClockMillis < program.endMillis
        }
    }
    val nextEpgProgram = remember(entry.id, entry.epgId, entry.name, epgPrograms, currentEpgProgram) {
        if (entry.kind != "live") null else epgPrograms.filter { program ->
            epgMatches(entry, program) &&
                program.startMillis >= (currentEpgProgram?.endMillis ?: epgClockMillis)
        }.minByOrNull { it.startMillis }
    }
    var retryCount by remember(entry.streamUrl) { mutableStateOf(0) }
    DisposableEffect(exoPlayer, entry.id, visibleItems) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_ENDED &&
                    entry.kind == "episode" && IptvPreferences.autoNext(context)) {
                    visibleItems.getOrNull(currentIndex + 1)?.takeIf { it.streamUrl.isNotBlank() }?.let(selectChannel)
                }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if (IptvPreferences.autoReconnect(context) && retryCount < 3) {
                    retryCount++
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (exoPlayer.isPlaying || exoPlayer.playbackState != androidx.media3.common.Player.STATE_IDLE) {
                            exoPlayer.seekTo(0)
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        } else {
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    }, 1500L)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .focusRequester(playerRootFocusRequester)
            .focusable()
            .pointerInput(entry.id, selectedKind, youtubeVideoId) {
                // YouTube web görünümü alt WebView tarafından yönetilir; burada
                // Compose Initial pass üzerinden hareketleri yakalamaya devam et.
                if (youtubeVideoId != null) {
                    awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    var dragX = 0f
                    var dragY = 0f
                    var actionDone = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.position - change.previousPosition
                        dragX += delta.x
                        dragY += delta.y
                        val horizontal = kotlin.math.abs(dragX)
                        val vertical = kotlin.math.abs(dragY)
                        if (!actionDone && maxOf(horizontal, vertical) > 48f) {
                            change.consume()
                            when {
                                selectedKind == "live" -> {
                                    // Canlı TV: dört yöndeki kaydırma kanal değiştirir.
                                    val step = if (vertical >= horizontal) {
                                        if (dragY < 0f) 1 else -1
                                    } else {
                                        if (dragX < 0f) 1 else -1
                                    }
                                    stepPlayback(step)
                                    zapInfoVisible = IptvPreferences.zapInfo(context)
                                }
                                horizontal >= vertical && selectedKind == "episode" -> {
                                    stepPlayback(if (dragX < 0f) 1 else -1)
                                    overlayVisible = true
                                    playerFocusTarget = "controls"
                                }
                                horizontal >= vertical -> {
                                    seekBy(if (dragX < 0f) 10_000L else -10_000L)
                                }
                                else -> {
                                    overlayVisible = true
                                    playerFocusTarget = "controls"
                                    overlayActivity++
                                }
                            }
                            actionDone = true
                        }
                    }
                    }
                }
            }
            .onPreviewKeyEvent { event: androidx.compose.ui.input.key.KeyEvent ->
                if (event.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                    false
                } else {
                    if (overlayVisible) overlayActivity++
                    when (event.key) {
                        androidx.compose.ui.input.key.Key.VolumeUp -> { adjustVolume(1); true }
                        androidx.compose.ui.input.key.Key.VolumeDown -> { adjustVolume(-1); true }
                        androidx.compose.ui.input.key.Key.VolumeMute -> {
                            muted = !muted
                            audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,
                                if (muted) android.media.AudioManager.ADJUST_MUTE else android.media.AudioManager.ADJUST_UNMUTE,
                                android.media.AudioManager.FLAG_SHOW_UI)
                            volumeLevel = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                            volumeVisible = true
                            true
                        }
                        androidx.compose.ui.input.key.Key.ChannelUp,
                        androidx.compose.ui.input.key.Key.MediaNext -> {
                            if (selectedKind == "live") {
                                stepPlayback(1)
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                zapInfoVisible = IptvPreferences.zapInfo(context)
                                true
                            } else {
                                stepPlayback(1)
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.ChannelDown,
                        androidx.compose.ui.input.key.Key.MediaPrevious -> {
                            if (selectedKind == "live") {
                                // Kanal aşağı / önceki kanal her zaman listedeki bir önceki kanala gider.
                                // Son izlenen kanala atlama davranışı ayrı bir kısayol olarak kalmalıdır.
                                stepPlayback(-1)
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                zapInfoVisible = IptvPreferences.zapInfo(context)
                                true
                            } else {
                                stepPlayback(-1)
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.DirectionUp,
                        androidx.compose.ui.input.key.Key.DirectionDown -> {
                            if (overlayVisible) false
                            else if (selectedKind == "live") {
                                stepPlayback(if (event.key == androidx.compose.ui.input.key.Key.DirectionDown) 1 else -1)
                                zapInfoVisible = IptvPreferences.zapInfo(context)
                                true
                            } else {
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.DirectionLeft -> {
                            if (overlayVisible) false
                            else if (selectedKind == "live") {
                                playerFocusTarget = "list"
                                overlayVisible = true
                                true
                            } else if (selectedKind == "episode") {
                                stepPlayback(-1)
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                true
                            } else {
                                playerFocusTarget = "controls"
                                seekBy(-10_000L)
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.DirectionRight -> {
                            if (overlayVisible) false
                            else if (selectedKind == "live") {
                                playerFocusTarget = "controls"
                                overlayVisible = true
                                true
                            } else if (selectedKind == "episode") {
                                stepPlayback(1)
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                true
                            } else {
                                playerFocusTarget = "controls"
                                seekBy(10_000L)
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.MediaPlayPause -> {
                            if (youtubeVideoId != null) {
                                if (youtubePlayer != null) {
                                    if (exoPlayer.isPlaying) youtubePlayer?.pause() else youtubePlayer?.play()
                                }
                            } else if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            overlayVisible = true
                            playerFocusTarget = "controls"
                            true
                        }
                        androidx.compose.ui.input.key.Key.MediaPlay -> {
                            if (youtubeVideoId != null) youtubePlayer?.play() else exoPlayer.play()
                            overlayVisible = true
                            playerFocusTarget = "controls"
                            true
                        }
                        androidx.compose.ui.input.key.Key.MediaPause,
                        androidx.compose.ui.input.key.Key.MediaStop -> {
                            if (youtubeVideoId != null) youtubePlayer?.pause() else exoPlayer.pause()
                            overlayVisible = true
                            playerFocusTarget = "controls"
                            true
                        }
                        androidx.compose.ui.input.key.Key.Enter,
                        androidx.compose.ui.input.key.Key.DirectionCenter -> {
                            if (overlayVisible) false
                            else {
                                overlayVisible = true
                                playerFocusTarget = "controls"
                                true
                            }
                        }
                        androidx.compose.ui.input.key.Key.Menu,
                        androidx.compose.ui.input.key.Key.Info -> {
                            playerFocusTarget = "list"
                            overlayVisible = true
                            true
                        }
                        else -> false
                    }
                }
            }
    ) {
        if (youtubeVideoId != null) {
            key(entry.id) {
                YouTubeStreamSurface(
                    videoId = youtubeVideoId,
                    autoPlay = IptvPreferences.autoPlay(context),
                    onPlayerReady = { youtubePlayer = it },
                    onPlayerError = { youtubePlaybackError = "YouTube oynatma hatası: $it" },
                    onTap = { overlayVisible = !overlayVisible }
                )
            }
            if (youtubePlaybackError.isNotBlank()) {
                Text(
                    youtubePlaybackError,
                    color = themeColor(Color(0xFFFFB4AB), LocalTheme.current),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(themeColor(Color(0xDD251C1C), LocalTheme.current))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        } else {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        setPlayer(exoPlayer)
                        useController = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnClickListener { overlayVisible = !overlayVisible }
                        // Hem gerçek video yüzeyi hem PlayerView aynı hareket işleyicisini kullanır.
                        videoSurfaceView?.setOnTouchListener { _, event -> nativePlayerTouch(event) }
                        setOnTouchListener { _, event -> nativePlayerTouch(event) }
                        resizeMode = if (IptvPreferences.fillScreen(context)) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = true
                    }
                },
                update = {
                    it.setPlayer(exoPlayer)
                    it.resizeMode = if (IptvPreferences.fillScreen(context)) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
                    it.setOnClickListener { overlayVisible = !overlayVisible }
                    it.videoSurfaceView?.setOnTouchListener { _, event -> nativePlayerTouch(event) }
                    it.setOnTouchListener { _, event -> nativePlayerTouch(event) }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (volumeVisible) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                    .width(210.dp).height(34.dp).clip(RoundedCornerShape(9.dp))
                    .background(themeColor(Color(0x9916202D), LocalTheme.current))
                    .border(1.dp, LocalTheme.current.hues.a.copy(alpha = .22f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Icon(
                    if (muted || volumeLevel == 0) Icons.Rounded.VolumeOff
                    else if (volumeLevel < maxVolume / 2) Icons.Rounded.VolumeDown else Icons.Rounded.VolumeUp,
                    contentDescription = "Ses seviyesi", tint = Color.White, modifier = Modifier.size(17.dp)
                )
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(8.dp)).background(themeColor(Color(0xFF465365), LocalTheme.current)),
                    contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.fillMaxWidth((volumeLevel.toFloat() / maxVolume).coerceIn(0f, 1f))
                        .fillMaxHeight().clip(RoundedCornerShape(8.dp))
                        .background(LocalTheme.current.hues.a))
                }
                Text("${(volumeLevel * 100 / maxVolume)}%", color = Color.White, fontSize = 9.sp)
            }
        }
        if (showSleepDialog) {
            AlertDialog(
                onDismissRequest = { showSleepDialog = false },
                title = { Text("Uyku zamanlayıcısı") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Süre dolduğunda yayın duraklatılır.", color = Ink.muted, fontSize = 11.sp)
                        listOf(0 to "Kapalı", 15 to "15 dakika", 30 to "30 dakika", 45 to "45 dakika", 60 to "1 saat", 90 to "1,5 saat").forEach { option ->
                            TextButton(onClick = {
                                sleepMinutes = option.first
                                showSleepDialog = false
                            }) {
                                Text(if (sleepMinutes == option.first) "✓ ${option.second}" else option.second, color = Color.White)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Tamam") } }
            )
        }
        if (showQualityInfo) {
            AlertDialog(
                onDismissRequest = { showQualityInfo = false },
                title = { Text("Görüntü kalitesi") },
                text = { Text("Bu yayında ayrı kalite seçenekleri sunulmuyor. Kalite seçenekleri yayın kaynağının sağladığı görüntü izlerine bağlıdır.") },
                confirmButton = { TextButton(onClick = { showQualityInfo = false }) { Text("Tamam") } }
            )
        }
        if (showChannelActions && selectedKind == "live") {
            AlertDialog(
                onDismissRequest = { showChannelActions = false },
                title = { Text("Kanal işlemleri") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(entry.name, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(entry.group.ifBlank { "Kategori bilgisi yok" }, color = Ink.muted, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            onFavorite(entry.id, entry.sourceId)
                            showChannelActions = false
                        }) { Text(if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) "Favorilerden çıkar" else "Favorilere ekle") }
                        TextButton(onClick = {
                            showChannelActions = false
                            showProgramInfo = true
                        }) { Text("Program rehberi") }
                    }
                },
                dismissButton = { TextButton(onClick = { showChannelActions = false }) { Text("Kapat") } }
            )
        }
        if (showProgramInfo && selectedKind == "live") {
            val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
            AlertDialog(
                onDismissRequest = { showProgramInfo = false },
                title = { Text(entry.name, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ŞİMDİ", color = LocalTheme.current.hues.a, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(currentEpgProgram?.title ?: "Şu anki program bilgisi bulunmuyor.", color = Color.White)
                        currentEpgProgram?.let { program ->
                            Text("${timeFormat.format(java.util.Date(program.startMillis))} – ${timeFormat.format(java.util.Date(program.endMillis))}", color = Ink.muted, fontSize = 11.sp)
                            val progress = ((epgClockMillis - program.startMillis).toFloat() / (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .14f))) {
                                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(LocalTheme.current.hues.a, RoundedCornerShape(5.dp)))
                            }
                        }
                        Text("SIRADAKİ PROGRAM", color = LocalTheme.current.hues.a, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(nextEpgProgram?.title ?: "Sıradaki program bilgisi bulunmuyor.", color = Color.White)
                        nextEpgProgram?.let { program ->
                            Text("${timeFormat.format(java.util.Date(program.startMillis))} – ${timeFormat.format(java.util.Date(program.endMillis))}", color = Ink.muted, fontSize = 11.sp)
                        }
                        if (entry.group.isNotBlank()) Text("Kategori: ${entry.group}", color = Ink.muted, fontSize = 11.sp)
                    }
                },
                confirmButton = { TextButton(onClick = { showProgramInfo = false }) { Text("Kapat") } }
            )
        }
        if (zapInfoVisible) {
            Row(
                Modifier.align(Alignment.TopStart).padding(14.dp)
                    .clip(RoundedCornerShape(10.dp)).background(themeColor(Color(0xCC101722), LocalTheme.current))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (entry.logo.isNotBlank()) AsyncImage(model = entry.logo, contentDescription = entry.name,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                Column {
                    Text(entry.name, color = Color.White, fontSize = 12.sp, maxLines = 1)
                    Text(iptvEpgLine(entry, epgPrograms).ifBlank { "Kanal değiştirildi" }, color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 9.sp, maxLines = 1)
                }
            }
        }
        if (overlayVisible) {
            // Yayın bilgisi HUD'u: video kapanmadan kanal ve program bilgisi görünür.
            Row(
                Modifier.align(Alignment.TopEnd)
                    .padding(start = if (selectedKind == "live") 204.dp else 350.dp, top = 16.dp, end = 18.dp)
                    .widthIn(max = if (screenWidth >= 1200) 620.dp else 430.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xE6101926), Color(0xB8101722))))
                    .border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(15.dp))
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                if (entry.logo.isNotBlank()) {
                    AsyncImage(model = entry.logo, contentDescription = entry.name,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF101A29)), contentScale = ContentScale.Fit)
                } else {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF26364A)), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null,
                            tint = LocalTheme.current.hues.a, modifier = Modifier.size(22.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (entry.kind == "live") "CANLI YAYIN" else "ŞİMDİ OYNATILIYOR",
                            color = LocalTheme.current.hues.a, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        Text(entry.name, color = Color.White, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(currentEpgProgram?.title ?: iptvEpgLine(entry, epgPrograms).ifBlank { "Program bilgisi bulunmuyor" },
                        color = themeColor(Color(0xFFD4DCE7), LocalTheme.current), fontSize = 9.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (currentEpgProgram != null) {
                        val program = currentEpgProgram
                        val progress = ((epgClockMillis - program.startMillis).toFloat() /
                            (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = .16f))) {
                            Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                                .background(LocalTheme.current.hues.a, RoundedCornerShape(5.dp)))
                        }
                    }
                }
                Text(if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) "★" else "●",
                    color = if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) Color(0xFFFFD36F) else Color(0xFF43D39E),
                    fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            // İnce sağ içerik gezgini: kanal, film, dizi, sezon ve bölüm listesi.
            Column(
                Modifier.align(Alignment.CenterStart)
                    .padding(start = 9.dp, top = 8.dp, bottom = 8.dp)
                    .width(if (selectedKind == "live") { if (screenWidth >= 1200) 316.dp else 258.dp } else { if (screenWidth >= 1200) 340.dp else 270.dp })
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(if (selectedKind == "live") 14.dp else 20.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xF20A1420), Color(0xD9142232))))
                    .border(1.dp, LocalTheme.current.hues.a.copy(alpha = if (selectedKind == "live") .68f else .34f), RoundedCornerShape(if (selectedKind == "live") 10.dp else 16.dp))
                    .padding(horizontal = if (selectedKind == "live") 10.dp else 14.dp, vertical = 12.dp)
                    .focusGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when (selectedKind) {
                            "live" -> "KANALLAR"
                            "movie" -> "FİLM BİLGİLERİ"
                            "series", "episode" -> "DİZİ REHBERİ"
                            else -> "İÇERİKLER"
                        },
                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.weight(1f))
                    Text(if (selectedKind == "episode") "${visibleItems.size} bölüm" else "${visibleItems.size} içerik",
                        color = themeColor(Color(0xFF8DE1D2), LocalTheme.current), fontSize = 7.sp)
                }
                Text(entry.name, color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 8.sp, maxLines = 1)
                if (selectedKind == "live" && currentEpgProgram != null) {
                    val program = currentEpgProgram
                    val progress = ((epgClockMillis - program.startMillis).toFloat() /
                        (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(LocalTheme.current.hues.a.copy(alpha = .12f))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("ŞİMDİ", color = LocalTheme.current.hues.a, fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Text(program.title, color = Color.White, fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(timeFormat.format(java.util.Date(program.startMillis)), color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp)
                            Spacer(Modifier.weight(1f))
                            Text(timeFormat.format(java.util.Date(program.endMillis)), color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp)
                        }
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = .14f))) {
                            Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                                .background(LocalTheme.current.hues.a, RoundedCornerShape(5.dp)))
                        }
                    }
                }
                if (selectedKind == "live" && nextEpgProgram != null) {
                    val nextProgram = nextEpgProgram
                    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                            .background(Color.White.copy(alpha = .055f))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("SIRADAKİ PROGRAM", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current),
                            fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Text(nextProgram.title, color = Color.White, fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(timeFormat.format(java.util.Date(nextProgram.startMillis)) + " – " +
                            timeFormat.format(java.util.Date(nextProgram.endMillis)),
                            color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp)
                    }
                } else if (selectedKind == "live" && currentEpgProgram == null) {
                    Text("Şu anda yayınlanan program bilgisi bulunamadı.",

                        color = themeColor(Color(0xFF9EADBF), LocalTheme.current), fontSize = 7.sp,
                        maxLines = 2)
                }
                if (selectedKind == "movie" || selectedKind == "series" || selectedKind == "episode") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = .055f)).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val genre = entry.genre.ifBlank { entry.group }.ifBlank { "Tür bilgisi kaynakta yok" }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(genre, color = themeColor(Color(0xFF8DE1D2), LocalTheme.current),
                                fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
                            if (entry.imdbRating.isNotBlank()) {
                                Text("IMDb ★ ${entry.imdbRating}", color = themeColor(Color(0xFFFFD36F), LocalTheme.current),
                                    fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (entry.releaseYear.isNotBlank() || entry.versionLabel.isNotBlank()) {
                            Text(listOf(entry.releaseYear, entry.versionLabel).filter { it.isNotBlank() }.joinToString(" · "),
                                color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp)
                        }
                        Text(entry.description.ifBlank { "İçerik konusu kaynak tarafından sağlanmamış." },
                            color = Color.White.copy(alpha = .9f), fontSize = 8.sp, maxLines = 5)
                        if (entry.director.isNotBlank()) Text("Yönetmen: ${entry.director}",
                            color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp, maxLines = 1)
                        if (entry.cast.isNotBlank()) Text("Oyuncular: ${entry.cast}",
                            color = themeColor(Color(0xFFB8C4D3), LocalTheme.current), fontSize = 7.sp, maxLines = 2)
                        if (entry.imdbId.isNotBlank()) Text("IMDb: ${entry.imdbId}",
                            color = themeColor(Color(0xFF9AA9BC), LocalTheme.current), fontSize = 6.sp, maxLines = 1)
                    }
                }
                if (selectedKind != "live") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (entries.any { it.kind == "movie" }) IptvPlayerAction("Filmler", selectedKind == "movie", Modifier.weight(1f)) {
                            selectedKind = "movie"; selectedSeason = "Tümü"; selectedSeriesId = ""
                        }
                        if (entries.any { it.kind == "series" || it.kind == "episode" }) IptvPlayerAction("Diziler", selectedKind == "series" || selectedKind == "episode", Modifier.weight(1f)) {
                            selectedKind = "series"; selectedSeason = "Tümü"; selectedSeriesId = ""
                        }
                    }
                }
                if (selectedKind == "episode" && availableSeasons.isNotEmpty()) {
                    Text("SEZON", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        item {
                            IptvPlayerAction("Tümü", selectedSeason == "Tümü") { selectedSeason = "Tümü" }
                        }
                        items(availableSeasons) { season ->
                            IptvPlayerAction(season, selectedSeason == season) { selectedSeason = season }
                        }
                    }
                    Text("BÖLÜM SEÇ", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
                if (selectedKind == "live") {
                    androidx.compose.material3.OutlinedTextField(
                        value = playerChannelQuery,
                        onValueChange = { playerChannelQuery = it },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        singleLine = true,
                        placeholder = { Text("Kanal veya program ara", fontSize = 9.sp, color = Ink.muted) },
                        leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Search, null,
                            tint = LocalTheme.current.hues.a, modifier = Modifier.size(15.dp)) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 10.sp),
                        shape = RoundedCornerShape(9.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LocalTheme.current.hues.a,
                            unfocusedBorderColor = Color.White.copy(alpha = .12f),
                            focusedContainerColor = Color.White.copy(alpha = .045f),
                            unfocusedContainerColor = Color.White.copy(alpha = .035f),
                            cursorColor = LocalTheme.current.hues.a
                        )
                    )
                    if (playerChannelQuery.isBlank() && recentLiveChannels.isNotEmpty()) {
                        Text("SON KANALLAR", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current),
                            fontSize = 7.sp, fontWeight = FontWeight.Black)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(recentLiveChannels, key = { "recent-${it.sourceId}-${it.id}" }) { recent ->
                                IptvPlayerAction(recent.name, false) { selectChannel(recent) }
                            }
                        }
                    }
                }
                if (selectedKind == "live" && playerChannelGroups.size > 1) {
                    Text("KANAL GRUPLARI", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current),
                        fontSize = 7.sp, fontWeight = FontWeight.Black)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        items(playerChannelGroups) { group ->
                            IptvPlayerAction(group, playerChannelGroup == group) {
                                playerChannelGroup = group
                            }
                        }
                    }
                    Text("${playerFilteredItems.count { it.kind == "live" }} kanal",
                        color = themeColor(Color(0xFF9EADBF), LocalTheme.current), fontSize = 7.sp)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(playerFilteredItems, key = { it.sourceId + "|" + it.id }) { item ->
                        val selected = item.id == entry.id && item.sourceId == entry.sourceId
                        val episodeCount = if (item.kind == "series") entries.count {
                            it.kind == "episode" && it.seriesId == item.seriesId
                        } else 0
                        val rowNowProgram = if (item.kind == "live") epgPrograms.firstOrNull { program ->
                            epgMatches(item, program) &&
                                epgClockMillis >= program.startMillis && epgClockMillis < program.endMillis
                        } else null
                        val rowNextProgram = if (item.kind == "live") epgPrograms.filter { program ->
                            epgMatches(item, program) &&
                                program.startMillis >= (rowNowProgram?.endMillis ?: epgClockMillis)
                        }.minByOrNull { it.startMillis } else null
                        FocusBox(
                            Modifier.fillMaxWidth().height(if (item.kind == "series") 64.dp else if (screenWidth >= 1200) 58.dp else 50.dp)
                                .then(if (item == playerFilteredItems.firstOrNull()) Modifier.focusRequester(listFocusRequester) else Modifier),
                            RoundedCornerShape(8.dp),
                            selected = selected,
                            onClick = {
                                if (item.kind == "series") {
                                    selectedSeriesId = item.seriesId
                                    selectedKind = "episode"
                                    selectedSeason = "Tümü"
                                    selectChannel(item)
                                } else selectChannel(item)
                            }
                        ) { focused ->
                            Row(
                                Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (item.logo.isNotBlank()) {
                                    AsyncImage(
                                        model = item.logo,
                                        contentDescription = item.name,
                                        modifier = Modifier.size(if (screenWidth >= 1200) 42.dp else 34.dp).clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        Modifier.size(if (screenWidth >= 1200) 40.dp else 32.dp).clip(RoundedCornerShape(8.dp)).background(themeColor(Color(0xFF26364A), LocalTheme.current)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.material3.Icon(
                                            if (item.kind == "movie" || item.kind == "series") Icons.Rounded.Movie else Icons.Rounded.LiveTv,
                                            null, tint = Color.White, modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(item.name, color = Color.White, fontSize = if (screenWidth >= 1200) 11.sp else 9.sp,
                                        fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 2)
                                    val subtitle = when {
                                        item.kind == "series" && episodeCount > 0 -> "$episodeCount bölüm • Sezonları aç"
                                        item.kind == "series" -> "Sezon ve bölümleri aç"
                                        item.kind == "episode" -> item.group
                                        item.kind == "live" -> iptvEpgLine(item, epgPrograms).ifBlank { item.group.ifBlank { "Canlı yayın" } }
                                        else -> item.group.ifBlank { item.versionLabel }
                                    }
                                    if (subtitle.isNotBlank()) Text(
                                        if (item.kind == "live" && rowNowProgram != null) rowNowProgram.title else subtitle,
                                        color = if (item.kind == "live" && rowNowProgram != null)
                                            themeColor(Color(0xFF8DE1D2), LocalTheme.current)
                                        else themeColor(Color(0xFFB8C4D3), LocalTheme.current),
                                        fontSize = 7.sp, maxLines = 1)
                                    if (item.kind == "live" && rowNowProgram != null) {
                                        val rowProgress = ((epgClockMillis - rowNowProgram.startMillis).toFloat() /
                                            (rowNowProgram.endMillis - rowNowProgram.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                        Box(Modifier.fillMaxWidth().height(2.dp).clip(CircleShape)
                                            .background(Color.White.copy(alpha = .12f))) {
                                            Box(Modifier.fillMaxWidth(rowProgress).fillMaxHeight()
                                                .background(LocalTheme.current.hues.a, CircleShape))
                                        }
                                    } else if (item.kind == "live" && rowNextProgram != null) {
                                        Text("Sıradaki: ${rowNextProgram.title}", color = Ink.muted,
                                            fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (selected) Text("▶", color = themeColor(Color(0xFF8DE1D2), LocalTheme.current), fontSize = 9.sp)
                            }
                        }
                    }
                }
            }

            // Sinematik alt kontrol paneli: yayın bilgisi, oynatma ve ses/görüntü araçları.
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .padding(
                        start = if (selectedKind == "live") { if (screenWidth >= 1200) 330.dp else 270.dp } else { if (screenWidth >= 1200) 360.dp else 286.dp },
                        end = if (screenWidth >= 1200) 28.dp else 14.dp,
                        bottom = if (screenWidth >= 1200) 22.dp else 12.dp
                    )
                    .fillMaxWidth()
                    .widthIn(max = if (screenWidth >= 1200) 1120.dp else 820.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xD9101D2B), Color(0xF5081019))))
                    .border(1.dp, Color.White.copy(alpha = .17f), RoundedCornerShape(20.dp))
                    .padding(horizontal = if (screenWidth >= 1200) 20.dp else 12.dp,
                        vertical = if (screenWidth >= 1200) 14.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(if (screenWidth >= 1200) 10.dp else 7.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(6.dp))
                            .background(if (selectedKind == "live") Color(0xFFB83C48) else LocalTheme.current.hues.a)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(if (selectedKind == "live") "CANLI" else "ŞİMDİ OYNATILIYOR",
                            color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(entry.name, color = Color.White,
                            fontSize = if (screenWidth >= 1200) 14.sp else 11.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (selectedKind == "live") currentEpgProgram?.title ?: "Canlı yayın"
                            else entry.description.ifBlank { entry.group.ifBlank { "Oynatılıyor" } },
                            color = Color.White.copy(alpha = .76f), fontSize = 8.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selectedKind == "live" && nextEpgProgram != null) {
                        Column(Modifier.widthIn(max = 190.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("SIRADAKİ", color = LocalTheme.current.hues.a,
                                fontSize = 6.sp, fontWeight = FontWeight.Black)
                            Text(nextEpgProgram.title, color = Color.White.copy(alpha = .82f),
                                fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IptvPlayerAction(
                        if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) "★ Favori" else "☆ Favori",
                        IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
                    ) { onFavorite(entry.id, entry.sourceId) }
                    if (selectedKind == "live") {
                        lastChannel?.takeIf { it.kind == "live" }?.let { previous ->
                            IptvPlayerAction("↶ Son kanal", false) { selectChannel(previous) }
                        }
                        IptvPlayerAction("Bilgi", false) { showProgramInfo = true }
                        IptvPlayerAction("⋯", false) { showChannelActions = true }
                    }
                    IptvPlayerAction("✕", false) { overlayVisible = false }
                }
                if (selectedKind == "live" && currentEpgProgram != null) {
                    val program = currentEpgProgram
                    val progress = ((epgClockMillis - program.startMillis).toFloat() /
                        (program.endMillis - program.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                        .background(Color.White.copy(alpha = .14f))) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                            .background(LocalTheme.current.hues.a, CircleShape))
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedKind == "live") {
                        IptvPlayerAction("◀ Önceki kanal", false,
                            Modifier.weight(1.15f).focusRequester(controlsFocusRequester)) {
                            stepPlayback(-1)
                        }
                        IptvPlayerAction("Kanal listesi", false, Modifier.weight(1f)) {
                            overlayVisible = true
                            listFocusRequester.requestFocus()
                        }
                        IptvPlayerAction("Sonraki kanal ▶", false, Modifier.weight(1.15f)) {
                            stepPlayback(1)
                        }
                    } else {
                        IptvPlayerAction("−10 sn", false, Modifier.weight(1f)) {
                            if (youtubeVideoId != null) youtubePlayer?.let { it.seekTo((youtubeCurrentSecond - 10f).coerceAtLeast(0f)) }
                            else exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                        IptvPlayerAction("▶ Oynat", false, Modifier.weight(1f)) {
                            if (youtubeVideoId != null) youtubePlayer?.play() else exoPlayer.play()
                        }
                        IptvPlayerAction("Duraklat", false, Modifier.weight(1f)) {
                            if (youtubeVideoId != null) youtubePlayer?.pause() else exoPlayer.pause()
                        }
                        IptvPlayerAction("+10 sn", false, Modifier.weight(1f)) {
                            if (youtubeVideoId != null) youtubePlayer?.let { it.seekTo(youtubeCurrentSecond + 10f) }
                            else exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                        }
                        IptvPlayerAction("Sonraki içerik", false, Modifier.weight(1f)) {
                            playbackItems.getOrNull(playbackIndex + 1)?.let(selectChannel)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IptvPlayerAction(if (muted) "Sesi aç" else "Sessiz", muted, Modifier.weight(1f)) {
                        muted = !muted
                        audio.adjustStreamVolume(
                            android.media.AudioManager.STREAM_MUSIC,
                            if (muted) android.media.AudioManager.ADJUST_MUTE else android.media.AudioManager.ADJUST_UNMUTE,
                            android.media.AudioManager.FLAG_SHOW_UI
                        )
                        volumeLevel = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                        volumeVisible = true
                    }
                    IptvPlayerAction("CC  Altyazı", false, Modifier.weight(1f)) {
                        TrackSelectionDialogBuilder(context, "Altyazı dili", exoPlayer, C.TRACK_TYPE_TEXT)
                            .setShowDisableOption(true).build().show()
                    }
                    IptvPlayerAction("♫  Ses dili", false, Modifier.weight(1f)) {
                        TrackSelectionDialogBuilder(context, "Ses dili", exoPlayer, C.TRACK_TYPE_AUDIO)
                            .setShowDisableOption(false).build().show()
                    }
                    IptvPlayerAction("HD  Kalite", false, Modifier.weight(1f)) {
                        val videoGroups = trackSelector.currentMappedTrackInfo?.getTrackGroups(C.TRACK_TYPE_VIDEO)
                        if (videoGroups == null || videoGroups.length == 0) showQualityInfo = true
                        else TrackSelectionDialogBuilder(context, "Görüntü kalitesi", exoPlayer, C.TRACK_TYPE_VIDEO)
                            .setShowDisableOption(false).build().show()
                    }
                    IptvPlayerAction("Uyku zamanlayıcı", sleepMinutes > 0, Modifier.weight(1.15f)) {
                        showSleepDialog = true
                    }
                }
            } 
        }
    }
}


/** HayTv Player için IPTV kaynak ayrıştırıcısına kontrollü erişim. */
internal suspend fun loadHayTvEntries(context: Context, source: IptvSource): List<IptvEntry> {
    val entries = IptvRepository.load(context, source)
    return HayTvLogoCatalog.enrich(context, entries)
}

/**
 * Fills missing playlist logos from the public IPTV-ORG channel/logo catalog.
 * The catalog is cached on disk for seven days; source logos always take precedence.
 * Unknown/private channels keep the player's designed initials fallback rather than a broken image.
 */
private object HayTvLogoCatalog {
    private const val CACHE_MAX_AGE = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_CATALOG_BYTES = 12 * 1024 * 1024
    @Volatile private var logoByChannel: Map<String, String>? = null
    @Volatile private var channelByName: Map<String, String>? = null

    suspend fun enrich(context: Context, entries: List<IptvEntry>): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            if (entries.none { it.kind == "live" && it.logo.isBlank() }) return@withContext entries
            val index = runCatching { loadIndex(context) }.getOrNull()
                ?: return@withContext entries
            entries.map { entry ->
                if (entry.kind != "live" || entry.logo.isNotBlank()) return@map entry
                val epgId = entry.epgId.trim()
                val channelId = epgId.substringBefore("@").takeIf { it.isNotBlank() && it in index.first }
                    ?: nameKeys(entry.name).firstNotNullOfOrNull { index.second[it] }
                val feedKey = if (epgId.contains("@")) epgId else ""
                val logo = (if (feedKey.isNotBlank()) index.first[feedKey] else null)
                    ?: channelId?.let { index.first[it] }
                    ?: nameKeys(entry.name).firstNotNullOfOrNull { index.second[it]?.let(index.first::get) }
                if (logo.isNullOrBlank()) entry else entry.copy(logo = logo)
            }
        }

    private fun loadIndex(context: Context): Pair<Map<String, String>, Map<String, String>> {
        logoByChannel?.let { logos -> channelByName?.let { names -> return logos to names } }
        val channelsText = cachedCatalog(context, "channels.json", "https://iptv-org.github.io/api/channels.json")
        val logosText = cachedCatalog(context, "logos.json", "https://iptv-org.github.io/api/logos.json")
        val names = HashMap<String, String>()
        val channels = JSONArray(channelsText)
        for (i in 0 until channels.length()) {
            val item = channels.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isBlank()) continue
            nameKeys(item.optString("name")).forEach { names.putIfAbsent(it, id) }
            val aliases = item.optJSONArray("alt_names") ?: JSONArray()
            for (j in 0 until aliases.length()) nameKeys(aliases.optString(j)).forEach { names.putIfAbsent(it, id) }
        }
        data class Candidate(val url: String, val inUse: Boolean, val format: String, val area: Int)
        val candidates = HashMap<String, MutableList<Candidate>>()
        val logos = JSONArray(logosText)
        for (i in 0 until logos.length()) {
            val item = logos.optJSONObject(i) ?: continue
            val channel = item.optString("channel").trim()
            val url = item.optString("url").trim()
            val format = item.optString("format").uppercase(Locale.ROOT)
            if (channel.isBlank() || !url.startsWith("https://", true)) continue
            if (format !in setOf("PNG", "JPEG", "JPG", "WEBP", "GIF", "AVIF", "APNG")) continue
            val feed = item.optString("feed").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val key = if (feed.isBlank()) channel else "$channel@$feed"
            candidates.getOrPut(key) { mutableListOf() }.add(
                Candidate(url, item.optBoolean("in_use", false), format,
                    kotlin.math.abs(512 - item.optInt("width", 512)) + kotlin.math.abs(512 - item.optInt("height", 512)))
            )
        }
        val selected = candidates.mapValues { (_, list) ->
            list.sortedWith(compareByDescending<Candidate> { it.inUse }
                .thenBy { if (it.format == "PNG" || it.format == "WEBP") 0 else 1 }
                .thenBy { it.area }).first().url
        }
        logoByChannel = selected
        channelByName = names
        return selected to names
    }

    private fun cachedCatalog(context: Context, fileName: String, address: String): String {
        val directory = File(context.cacheDir, "haytv-logo-catalog").apply { mkdirs() }
        val file = File(directory, fileName)
        if (file.isFile && System.currentTimeMillis() - file.lastModified() <= CACHE_MAX_AGE) {
            return file.readText(Charsets.UTF_8)
        }
        return try {
            val connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "HayalOS-HayTv/1")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val responseCode = connection.responseCode
                require(responseCode == HttpURLConnection.HTTP_OK) {
                    "Kanal logo kataloğu alınamadı (HTTP $responseCode)."
                }
                val bytes = connection.inputStream.use { it.readBytes() }
                require(bytes.size in 2..MAX_CATALOG_BYTES) { "Kanal logo kataloğu boyutu geçersiz." }
                file.writeBytes(bytes)
                bytes.toString(Charsets.UTF_8)
            } finally {
                connection.disconnect()
            }
        } catch (error: Exception) {
            if (file.isFile && file.length() in 2..MAX_CATALOG_BYTES.toLong()) file.readText(Charsets.UTF_8)
            else throw error
        }
    }

    private fun nameKeys(value: String): List<String> {
        val normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "")
        if (normalized.isBlank()) return emptyList()
        val trimmed = normalized.replace(Regex("(uhd|fhd|hd|4k)$"), "")
        return listOf(normalized, trimmed).distinct()
    }
}


/** HayTv Player için XMLTV program rehberi yükleyicisi. */
internal suspend fun loadHayTvEpg(source: IptvSource): List<IptvProgram> =
    IptvRepository.loadEpg(source)

/** HayTv Player için Xtream sezon/bölüm kataloğu. */
internal suspend fun loadHayTvEpisodes(source: IptvSource, series: IptvEntry): List<IptvEntry> =
    IptvRepository.loadEpisodes(source, series.seriesId)

/** HayTv Player için Stremio dizi bölüm kataloğu. */
internal suspend fun loadHayTvStremioEpisodes(source: IptvSource, series: IptvEntry): List<IptvEntry> =
    IptvRepository.loadStremioEpisodes(source, series)

/** HayTv Player için Stremio film/bölüm akış çözümleyicisi. */
internal suspend fun resolveHayTvStream(source: IptvSource, entry: IptvEntry): IptvEntry =
    IptvRepository.resolvePortalStream(source, entry)
