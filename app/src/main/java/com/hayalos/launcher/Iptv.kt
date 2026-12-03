package com.hayalos.launcher

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private data class IptvSource(
    val id: String,
    val name: String,
    val type: String,
    val address: String,
    val username: String = "",
    val password: String = ""
)

private data class IptvEntry(
    val id: String,
    val name: String,
    val streamUrl: String,
    val group: String = "",
    val logo: String = "",
    val kind: String = "live",
    val seriesId: String = "",
    val description: String = ""
)

private object IptvVault {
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
                        password = item.optString("password")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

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
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(DATA, seal(array.toString())).apply()
    }

    fun favorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet("favorites", emptySet()).orEmpty().toSet()

    fun toggleFavorite(context: Context, id: String): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = prefs.getStringSet("favorites", emptySet()).orEmpty().toMutableSet()
        if (!next.add(id)) next.remove(id)
        prefs.edit().putStringSet("favorites", next).apply()
        return next
    }
}

private object IptvRepository {
    suspend fun load(context: Context, source: IptvSource): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            when (source.type) {
                "xtream" -> loadXtream(source)
                "file" -> {
                    val uri = Uri.parse(source.address)
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Seçilen M3U dosyası açılamadı.")
                    input.use { parseM3u(it.readBytes().toString(Charsets.UTF_8)) }
                }
                else -> parseM3u(downloadText(source.address))
            }
        }

    private fun downloadText(address: String): String {
        require(address.startsWith("http://", true) || address.startsWith("https://", true)) {
            "M3U adresi http:// veya https:// ile başlamalı."
        }
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 18_000
        connection.readTimeout = 25_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "HayalOS-IPTV/1.0")
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Liste sunucusu HTTP " + status + " yanıtı verdi.")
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

    private fun parseM3u(text: String): List<IptvEntry> {
        val result = ArrayList<IptvEntry>()
        var info = ""
        var group = ""
        var logo = ""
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
                }
                line.isNotBlank() && !line.startsWith("#") && info.isNotBlank() -> {
                    val lower = (group + " " + channelName + " " + line).lowercase()
                    val extension = line.substringBefore('?').substringAfterLast('.', "").lowercase()
                    val kind = when {
                        listOf("series", "dizi", "sezon", "episode", "bölüm").any { lower.contains(it) } -> "series"
                        listOf("movie", "film", "vod", "sinema").any { lower.contains(it) } ||
                            extension in setOf("mp4", "mkv", "avi", "mov", "m4v") -> "movie"
                        else -> "live"
                    }
                    result.add(
                        IptvEntry(
                            id = "m3u-" + result.size + "-" + line.hashCode(),
                            name = channelName.ifBlank { line.substringAfterLast('/') },
                            streamUrl = line,
                            group = group,
                            logo = logo,
                            kind = kind
                        )
                    )
                    info = ""
                    group = ""
                    logo = ""
                    channelName = ""
                }
            }
        }
        return result
    }

    private fun xtreamUrl(source: IptvSource, action: String? = null): String {
        val credentials = "username=" + Uri.encode(source.username) +
            "&password=" + Uri.encode(source.password)
        val actionPart = action?.let { "&action=" + Uri.encode(it) }.orEmpty()
        return source.address.trimEnd('/') + "/player_api.php?" + credentials + actionPart
    }

    private fun readResponse(address: String): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 18_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "HayalOS-IPTV/1.0")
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

    private fun jsonRequest(address: String): JSONObject = JSONObject(readResponse(address))
    private fun arrayRequest(source: IptvSource, action: String): JSONArray =
        JSONArray(readResponse(xtreamUrl(source, action)))

    private fun loadXtream(source: IptvSource): List<IptvEntry> {
        require(source.address.startsWith("http://", true) || source.address.startsWith("https://", true)) {
            "Xtream sunucu adresi http:// veya https:// ile başlamalı."
        }
        val auth = jsonRequest(xtreamUrl(source))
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
                    kind = "live"
                )
            )
        }
        for (i in 0 until movies.length()) {
            val item = movies.optJSONObject(i) ?: continue
            val id = item.optString("stream_id")
            if (id.isBlank()) continue
            val extension = item.optString("container_extension").ifBlank { "mp4" }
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
                    description = item.optString("plot")
                )
            )
        }
        for (i in 0 until series.length()) {
            val item = series.optJSONObject(i) ?: continue
            val id = item.optString("series_id")
            if (id.isBlank()) continue
            result.add(
                IptvEntry(
                    id = "series-" + id,
                    name = item.optString("name", "Dizi " + id),
                    streamUrl = "",
                    group = item.optString("category_name", "Diziler"),
                    logo = item.optString("cover"),
                    kind = "series",
                    seriesId = id,
                    description = item.optString("plot")
                )
            )
        }
        return result
    }

    suspend fun loadEpisodes(source: IptvSource, seriesId: String): List<IptvEntry> =
        withContext(Dispatchers.IO) {
            val url = xtreamUrl(source, "get_series_info") + "&series_id=" + Uri.encode(seriesId)
            val data = jsonRequest(url)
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
                            description = item.optJSONObject("info")?.optString("plot").orEmpty()
                        )
                    )
                }
            }
            result
        }
}

@Composable
fun IptvPage(ui: UiCtx, onBack: () -> Unit, settingsOnly: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sources by remember { mutableStateOf(IptvVault.load(context)) }
    var activeSourceId by remember { mutableStateOf(sources.firstOrNull()?.id.orEmpty()) }
    var entries by remember { mutableStateOf(emptyList<IptvEntry>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(if (settingsOnly) "settings" else "live") }
    var query by remember { mutableStateOf("") }
    var activeGroup by remember { mutableStateOf("Tümü") }
    var favorites by remember { mutableStateOf(IptvVault.favorites(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var sourceType by remember { mutableStateOf("m3u") }
    var sourceName by remember { mutableStateOf("") }
    var sourceAddress by remember { mutableStateOf("") }
    var sourceUser by remember { mutableStateOf("") }
    var sourcePassword by remember { mutableStateOf("") }
    var playerEntry by remember { mutableStateOf<IptvEntry?>(null) }
    var addError by remember { mutableStateOf("") }
    val currentSource = sources.firstOrNull { it.id == activeSourceId }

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
                address = uri.toString()
            )
            sources = sources + source
            IptvVault.save(context, sources)
            activeSourceId = source.id
            tab = "live"
            showAddDialog = false
        }
    }

    fun refresh() {
        val source = sources.firstOrNull { it.id == activeSourceId } ?: run {
            error = "Önce bir M3U bağlantısı, dosyası veya Xtream hesabı ekle."
            return
        }
        scope.launch {
            loading = true
            error = ""
            val result = runCatching { IptvRepository.load(context, source) }
            result.onSuccess {
                entries = it
                activeGroup = "Tümü"
                if (it.isEmpty()) error = "Kaynak açıldı ancak oynatılabilir içerik bulunamadı."
            }.onFailure {
                error = it.message ?: "IPTV kaynağı yüklenemedi."
            }
            loading = false
        }
    }

    LaunchedEffect(activeSourceId, sources) {
        if (activeSourceId.isNotBlank()) refresh() else entries = emptyList()
    }

    fun saveSource() {
        val name = sourceName.trim().ifBlank {
            if (sourceType == "xtream") "Xtream kaynağı" else "M3U listesi"
        }
        if (sourceAddress.isBlank()) {
            addError = "Sunucu veya M3U adresini gir."
            return
        }
        var normalizedAddress = sourceAddress.trim()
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
            password = normalizedPassword
        )
        sources = sources + source
        IptvVault.save(context, sources)
        activeSourceId = source.id
        tab = "live"
        sourceName = ""
        sourceAddress = ""
        sourceUser = ""
        sourcePassword = ""
        addError = ""
        showAddDialog = false
    }

    BackHandler(enabled = playerEntry != null) { playerEntry = null }

    if (playerEntry != null) {
        IptvPlayerScreen(entry = playerEntry!!, onBack = { playerEntry = null })
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 760.dp
        Column(Modifier.fillMaxSize().padding(if (compact) 12.dp else 20.dp)) {
            PageHeader(
                if (settingsOnly || tab == "settings") "IPTV / Akış Ayarları" else "Canlı TV",
                "Kendi M3U, M3U8 veya Xtream kaynağını ekle",
                onBack
            )
            if (compact) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    item { GlassButton("Ana ekran", Icons.Rounded.Home) { onBack() } }
                    item { GlassButton("Canlı TV", Icons.Rounded.LiveTv, selected = tab == "live") { tab = "live" } }
                    item { GlassButton("Filmler", Icons.Rounded.Movie, selected = tab == "movie") { tab = "movie" } }
                    item { GlassButton("Diziler", Icons.Rounded.Movie, selected = tab == "series") { tab = "series" } }
                    item { GlassButton("Favoriler", Icons.Rounded.Favorite, selected = tab == "favorites") { tab = "favorites" } }
                    item { GlassButton("Ayarlar", Icons.Rounded.Settings, selected = tab == "settings") { tab = "settings" } }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!compact) {
                    Column(Modifier.width(156.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        GlassButton("Ana ekran", Icons.Rounded.Home, Modifier.fillMaxWidth()) { onBack() }
                        GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth(), selected = tab == "live") { tab = "live" }
                        GlassButton("Filmler", Icons.Rounded.Movie, Modifier.fillMaxWidth(), selected = tab == "movie") { tab = "movie" }
                        GlassButton("Diziler", Icons.Rounded.Movie, Modifier.fillMaxWidth(), selected = tab == "series") { tab = "series" }
                        GlassButton("Favoriler", Icons.Rounded.Favorite, Modifier.fillMaxWidth(), selected = tab == "favorites") { tab = "favorites" }
                        Spacer(Modifier.weight(1f))
                        GlassButton("IPTV Ayarları", Icons.Rounded.Settings, Modifier.fillMaxWidth(), selected = tab == "settings") { tab = "settings" }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (settingsOnly || tab == "settings") {
                        IptvSettingsContent(
                            sources = sources,
                            activeSourceId = activeSourceId,
                            onAdd = { showAddDialog = true },
                            onSelect = { activeSourceId = it },
                            onRemove = { id ->
                                sources = sources.filterNot { it.id == id }
                                IptvVault.save(context, sources)
                                if (activeSourceId == id) {
                                    activeSourceId = sources.firstOrNull()?.id.orEmpty()
                                    entries = emptyList()
                                }
                            },
                            onRefresh = { refresh() }
                        )
                    } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(currentSource?.name ?: "Kaynak seçilmedi", color = Ink.text, fontSize = 13.sp, maxLines = 1)
                                Text(entries.size.toString() + " içerik", color = Ink.muted, fontSize = 9.sp)
                            }
                            GlassButton("Kaynak ekle", Icons.Rounded.Add) { showAddDialog = true }
                            GlassButton("Yenile", Icons.Rounded.Refresh) { refresh() }
                        }
                        if (currentSource == null) {
                            Panel(Modifier.fillMaxWidth().weight(1f)) {
                                Text("İzlemeye başlamak için bir kaynak ekle.", color = Ink.text, fontSize = 18.sp)
                                Text("M3U / M3U8 bağlantısı, cihazdan .m3u dosyası veya Xtream Codes bilgileri ekleyebilirsin.", color = Ink.muted, fontSize = 12.sp)
                                GlassButton("İlk kaynağı ekle", Icons.Rounded.Add) { showAddDialog = true }
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                                listOf("live" to "Canlı TV", "movie" to "Filmler", "series" to "Diziler", "favorites" to "Favoriler").forEach { pair ->
                                    item {
                                        GlassButton(pair.second, Icons.Rounded.LiveTv, selected = tab == pair.first) {
                                            tab = pair.first
                                            activeGroup = "Tümü"
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Kanal, film veya dizi ara") },
                                leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Search, null) }
                            )
                            val matching = entries.filter { item ->
                                (tab == "favorites" && item.id in favorites ||
                                    tab != "favorites" && item.kind == tab) &&
                                    (query.isBlank() || item.name.contains(query, true) || item.group.contains(query, true)) &&
                                    (activeGroup == "Tümü" || item.group == activeGroup)
                            }
                            val groups = listOf("Tümü") + entries
                                .filter { it.kind == if (tab == "favorites") "live" else tab }
                                .map { it.group }.filter { it.isNotBlank() }.distinct().sorted()
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 5.dp)) {
                                items(groups) { group ->
                                    GlassButton(group, Icons.Rounded.Movie, selected = activeGroup == group) {
                                        activeGroup = group
                                    }
                                }
                            }
                            if (loading) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = LocalTheme.current.hues.a)
                                }
                            } else if (error.isNotBlank()) {
                                Text(error, color = Color(0xFFFFB4A9), fontSize = 11.sp, modifier = Modifier.padding(8.dp))
                            } else if (matching.isEmpty()) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                    Text("Bu kategoride içerik bulunamadı.", color = Ink.muted, fontSize = 12.sp)
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    items(matching, key = { it.id }) { item ->
                                        IptvEntryRow(
                                            item = item,
                                            favorite = item.id in favorites,
                                            onFavorite = { favorites = IptvVault.toggleFavorite(context, item.id) },
                                            onClick = {
                                                if (item.kind == "series" && item.seriesId.isNotBlank() &&
                                                    currentSource?.type == "xtream"
                                                ) {
                                                    scope.launch {
                                                        loading = true
                                                        error = ""
                                                        runCatching {
                                                            IptvRepository.loadEpisodes(currentSource, item.seriesId)
                                                        }.onSuccess { episodes ->
                                                            entries = entries.filterNot { it.kind == "episode" } + episodes
                                                            tab = "episode"
                                                            activeGroup = "Tümü"
                                                        }.onFailure {
                                                            error = it.message ?: "Dizi bölümleri alınamadı."
                                                        }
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
                                GlassButton("Dizi listesine dön", Icons.Rounded.Home) { tab = "series" }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false; addError = "" },
            title = { Text("IPTV kaynağı ekle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = sourceType == "m3u", onClick = { sourceType = "m3u"; addError = "" })
                        Text("M3U URL")
                        RadioButton(selected = sourceType == "xtream", onClick = { sourceType = "xtream"; addError = "" })
                        Text("Xtream")
                    }
                    OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, label = { Text("Kaynak adı") }, singleLine = true)
                    OutlinedTextField(
                        value = sourceAddress,
                        onValueChange = { sourceAddress = it; addError = "" },
                        label = { Text(if (sourceType == "xtream") "Sunucu adresi" else "M3U / M3U8 bağlantısı") },
                        singleLine = true
                    )
                    if (sourceType == "xtream") {
                        OutlinedTextField(value = sourceUser, onValueChange = { sourceUser = it }, label = { Text("Kullanıcı adı") }, singleLine = true)
                        OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, label = { Text("Şifre") }, singleLine = true)
                    }
                    if (addError.isNotBlank()) Text(addError, color = Color(0xFFFFB4A9), fontSize = 11.sp)
                    Text(
                        if (sourceType == "xtream") "Sunucu adresi ve kullanıcı bilgileri gir; tam player_api.php URL'sini de yapıştırabilirsin."
                        else "M3U dosyası için aşağıdaki Dosya seç düğmesini kullan.",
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

@Composable
private fun IptvEntryRow(
    item: IptvEntry,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Panel(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (item.logo.isNotBlank()) {
                AsyncImage(
                    model = item.logo,
                    contentDescription = item.name,
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF162235)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    Modifier.size(58.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF162235)),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.LiveTv, null, tint = LocalTheme.current.hues.a)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.name, color = Ink.text, fontSize = 13.sp, maxLines = 2)
                Text(item.group.ifBlank { item.kind.uppercase() }, color = Ink.muted, fontSize = 10.sp, maxLines = 1)
            }
            TextButton(onClick = onFavorite) {
                androidx.compose.material3.Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = "Favori",
                    tint = if (favorite) LocalTheme.current.hues.a else Ink.muted
                )
            }
            androidx.compose.material3.Icon(Icons.Rounded.PlayArrow, contentDescription = "Oynat", tint = LocalTheme.current.hues.a)
        }
    }
}

@Composable
private fun IptvSettingsContent(
    sources: List<IptvSource>,
    activeSourceId: String,
    onAdd: () -> Unit,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kaynak yönetimi", color = Ink.text, fontSize = 18.sp)
                Text("M3U URL, yerel liste dosyası ve Xtream hesabını yönet.", color = Ink.muted, fontSize = 11.sp)
            }
            GlassButton("Kaynak ekle", Icons.Rounded.Add, onClick = onAdd)
        }
        Text("Xtream hesap bilgileri Android Keystore ile şifrelenerek saklanır.", color = Ink.muted, fontSize = 10.sp)
        if (sources.isEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Text("Henüz IPTV kaynağı eklenmedi.", color = Ink.text, fontSize = 13.sp)
                GlassButton("M3U veya Xtream ekle", Icons.Rounded.Add, onClick = onAdd)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(sources, key = { it.id }) { source ->
                    Panel(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(source.name, color = Ink.text, fontSize = 13.sp)
                                Text(
                                    when (source.type) {
                                        "xtream" -> "Xtream Codes"
                                        "file" -> "Yerel M3U dosyası"
                                        else -> "M3U / M3U8 URL"
                                    },
                                    color = Ink.muted, fontSize = 10.sp
                                )
                                Text(if (source.type == "file") "Cihazdaki dosya" else source.address, color = Ink.muted, fontSize = 9.sp, maxLines = 1)
                            }
                            GlassButton(if (activeSourceId == source.id) "Etkin" else "Seç", Icons.Rounded.LiveTv) {
                                onSelect(source.id)
                            }
                            GlassButton("Yenile", Icons.Rounded.Refresh, onClick = onRefresh)
                            GlassButton("Sil", Icons.Rounded.Delete) { onRemove(source.id) }
                        }
                    }
                }
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Oynatma ve kaynak notları", color = Ink.text, fontSize = 13.sp)
            Text("• HayalOS kanal, film veya dizi aboneliği sağlamaz; yalnızca eklediğin kaynakları oynatır.", color = Ink.muted, fontSize = 10.sp)
            Text("• HTTPS kullanılması önerilir. Bazı eski IPTV sunucuları HTTP gerektirebilir.", color = Ink.muted, fontSize = 10.sp)
            Text("• EPG, catch-up ve arşiv erişimi sağlayıcının sunduğu veriye bağlıdır.", color = Ink.muted, fontSize = 10.sp)
            Text("• Kaynağı yalnızca erişim hakkına sahip olduğun yayınlarda kullan.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun IptvPlayerScreen(entry: IptvEntry, onBack: () -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember(entry.streamUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(entry.streamUrl))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassButton("Geri", Icons.Rounded.Home, onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(entry.name, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
        }
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    setPlayer(exoPlayer)
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                }
            },
            update = { it.setPlayer(exoPlayer) },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}
