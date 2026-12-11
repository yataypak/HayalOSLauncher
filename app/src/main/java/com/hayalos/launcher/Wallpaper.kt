package com.hayalos.launcher

import androidx.compose.material.icons.rounded.Refresh
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object WallpaperState {
    var uri by mutableStateOf<String?>(null)
        private set

    fun load(context: Context) {
        if (uri == null) uri = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE).getString("wallpaper_uri", null)
    }

    fun setRemote(context: Context, value: String) {
        // Remote wallpaper is cached inside app storage so it survives process restarts,
        // temporary network loss and Wikimedia thumbnail URL changes.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val cached = File(context.filesDir, "wallpaper_${value.hashCode().toUInt().toString(16)}.img")
            val localUri = runCatching {
                if (!cached.exists() || cached.length() == 0L) {
                    val connection = (URL(value).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12000; readTimeout = 20000; instanceFollowRedirects = true
                    }
                    try {
                        if (connection.responseCode !in 200..299) throw IllegalStateException("Wallpaper download failed")
                        connection.inputStream.use { input -> cached.outputStream().use { output -> input.copyTo(output) } }
                    } finally { connection.disconnect() }
                }
                if (cached.length() > 0L) Uri.fromFile(cached).toString() else value
            }.getOrDefault(value)
            withContext(Dispatchers.Main) {
                uri = localUri
                context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE).edit()
                    .putString("wallpaper_uri", localUri).apply()
            }
        }
    }

    fun set(context: Context, value: Uri?) {
        uri = value?.toString()
        context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE).edit()
            .putString("wallpaper_uri", uri).apply()
    }
}

@Composable
private fun rememberWallpaperBitmap(uri: String?): ImageBitmap? {
    val ctx = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = if (uri.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val parsed = Uri.parse(uri)
                when (parsed.scheme?.lowercase()) {
                    "http", "https" -> {
                        val connection = URL(uri).openConnection() as HttpURLConnection
                        connection.connectTimeout = 12000
                        connection.readTimeout = 15000
                        connection.instanceFollowRedirects = true
                        try {
                            if (connection.responseCode in 200..299) {
                                connection.inputStream.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                            } else null
                        } finally {
                            connection.disconnect()
                        }
                    }
                    "content", "file", "android.resource" ->
                        ctx.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                    else -> null
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/** Home sayfası arkasında, tema katmanının üstünde ve içeriklerin altında çizilir. */
@Composable
fun WallpaperLayer() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { WallpaperState.load(ctx) }
    val image = rememberWallpaperBitmap(WallpaperState.uri)
    if (image != null) {
        Image(image, contentDescription = "Özel duvar kâğıdı", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.22f)
    }
}


/** 30 adet dünya teması için konuya özel, CC0 lisanslı gerçek görsel dosyaları. */
data class ThemeArtwork(val url: String, val credit: String)

object ThemeArtworkCatalog {
    private const val ROOT = "https://raw.githubusercontent.com/Sermoris/sermor-ai-wallpapers/main/"
    private const val CREDIT = "Sermoris • CC0-1.0"
    private val entries = mapOf(
        "world-cosmos" to ThemeArtwork(ROOT + "GalaxyView_1920x1080.png", CREDIT),
        "world-wild-nature" to ThemeArtwork(ROOT + "AGreenForest_1920x1080.png", CREDIT),
        "world-living" to ThemeArtwork(ROOT + "TavernInn01_1920x1080.png", CREDIT),
        "world-nexus-tech" to ThemeArtwork(ROOT + "MinimalTechGreen_1920x1080.png", CREDIT),
        "world-ancient-world" to ThemeArtwork(ROOT + "ViewOfAncientRome_1920x1080.png", CREDIT),
        "world-movie-studio" to ThemeArtwork(ROOT + "CinematicCitySkyline_3072x1728.png", CREDIT),
        "world-anime-world" to ThemeArtwork(ROOT + "EtherealAnimeGirl_4096x2304.png", CREDIT),
        "world-gameverse" to ThemeArtwork(ROOT + "FuturisticMinimalAbstractDesign_1920x1080.png", CREDIT),
        "world-art-gallery" to ThemeArtwork(ROOT + "NistyleInkIntricate_1920x1080.png", CREDIT),
        "world-love-story" to ThemeArtwork(ROOT + "ElvishCouple_4096x2304.png", CREDIT),
        "world-emotions" to ThemeArtwork(ROOT + "SilhouetteArtwork_1920x1080.png", CREDIT),
        "world-ocean-deep" to ThemeArtwork(ROOT + "TheSilentBay_4096x2304.png", CREDIT),
        "world-landscape" to ThemeArtwork(ROOT + "WidePanoramicLandscapeRollingGreenHill_1920x1080.png", CREDIT),
        "world-four-seasons" to ThemeArtwork(ROOT + "RedForestCascade_1920x1080.png", CREDIT),
        "world-dreamscape" to ThemeArtwork(ROOT + "NebulaDreamscape_4096x2304.png", CREDIT),
        "world-cosmic-cinema" to ThemeArtwork(ROOT + "OrbitalView_4096x2304.png", CREDIT),
        "world-forest-retreat" to ThemeArtwork(ROOT + "MistyRuinsForest_1920x1080.png", CREDIT),
        "world-future-city" to ThemeArtwork(ROOT + "FuturisticCityCyberpunk01_3072x1728.png", CREDIT),
        "world-imperial-history" to ThemeArtwork(ROOT + "OldRuinArchView_1920x1080.png", CREDIT),
        "world-anime-neon" to ThemeArtwork(ROOT + "CyberpunkCitGirl01_1920x1080.png", CREDIT),
        "world-game-arena" to ThemeArtwork(ROOT + "CrimsonFury_4096x2304.png", CREDIT),
        "world-cinema-noir" to ThemeArtwork(ROOT + "NeoNoirCityscape_1920x1080.png", CREDIT),
        "world-modern-art" to ThemeArtwork(ROOT + "DigitalArtworkPortrait01_3072x1728.png", CREDIT),
        "world-romance" to ThemeArtwork(ROOT + "GirlinAmediterraneanBackground01_3072x1728.png", CREDIT),
        "world-blue-planet" to ThemeArtwork(ROOT + "CoastalScene01_4096x2304.png", CREDIT),
        "world-mountain-peak" to ThemeArtwork(ROOT + "MountainLandscape01_1920x1080.png", CREDIT),
        "world-autumn-mood" to ThemeArtwork(ROOT + "GoldenHorizon_4096x2304.png", CREDIT),
        "world-winter-aurora" to ThemeArtwork(ROOT + "SereneLandscapeWithAurora_1920x1080.png", CREDIT),
        "world-spring-bloom" to ThemeArtwork(ROOT + "PicturesqueView_1920x1080.png", CREDIT),
        "world-summer-escape" to ThemeArtwork(ROOT + "HorizonShoreline_4096x2304.png", CREDIT)
    )
    private val photoQueries = mapOf(
        "world-cosmos" to "Milky Way galaxy night sky astrophotography photograph",
        "world-wild-nature" to "lush green forest sunlight nature photography",
        "world-living" to "cozy wooden cabin warm interior fireplace photography",
        "world-nexus-tech" to "modern data center server racks technology photography",
        "world-ancient-world" to "ancient Roman ruins stone architecture photograph",
        "world-movie-studio" to "cinema theater movie screen auditorium photography",
        "world-anime-world" to "Japanese city street cherry blossoms photography",
        "world-gameverse" to "gaming setup RGB computer desk photography",
        "world-art-gallery" to "modern art gallery museum interior photography",
        "world-love-story" to "romantic cherry blossom garden sunset photography",
        "world-emotions" to "quiet ocean sunset moody sky landscape photography",
        "world-ocean-deep" to "underwater coral reef blue ocean photography",
        "world-landscape" to "rolling green hills wide landscape photography",
        "world-four-seasons" to "autumn forest colorful trees landscape photography",
        "world-dreamscape" to "misty mountain valley clouds sunrise photography",
        "world-cosmic-cinema" to "observatory star trails night sky photography",
        "world-forest-retreat" to "misty woodland forest lake cabin photography",
        "world-future-city" to "Tokyo skyline futuristic city night photography",
        "world-imperial-history" to "historic palace monumental architecture photography",
        "world-anime-neon" to "Tokyo neon street night rain photography",
        "world-game-arena" to "esports arena gaming tournament stage photography",
        "world-cinema-noir" to "black and white rainy city street night photography",
        "world-modern-art" to "modern architecture geometric building photography",
        "world-romance" to "Mediterranean coastline golden hour photography",
        "world-blue-planet" to "Earth planet from space NASA photograph",
        "world-mountain-peak" to "snow covered mountain summit landscape photography",
        "world-autumn-mood" to "golden autumn forest leaves photography",
        "world-winter-aurora" to "northern lights aurora borealis Iceland photograph",
        "world-spring-bloom" to "spring cherry blossom flowers photography",
        "world-summer-escape" to "tropical beach turquoise sea palm trees photography"
    )
    fun get(themeId: String): ThemeArtwork? = entries[themeId]
    fun photoQuery(themeId: String): String? = photoQueries[themeId]
}

@Composable
fun ThemeWallpaperLayer(theme: AppTheme) {
    val context = LocalContext.current
    val artwork = remember(theme.id) { ThemeArtworkCatalog.get(theme.id) } ?: return
    val photoQuery = remember(theme.id) { ThemeArtworkCatalog.photoQuery(theme.id) }
    val photoUrl by produceState<String?>(null, theme.id) {
        val preferences = context.getSharedPreferences("hayalos_theme_wallpapers", Context.MODE_PRIVATE)
        val saved = preferences.getString(theme.id, null)
        value = saved ?: withContext(Dispatchers.IO) {
            runCatching {
                photoQuery?.let { query ->
                    FreeWallpaperCatalog.fetch(query).firstOrNull { item ->
                        item.license.contains("CC0", ignoreCase = true) ||
                            item.license.contains("Public domain", ignoreCase = true)
                    }?.url
                }
            }.getOrNull()
        }
        if (!value.isNullOrBlank() && value != saved) {
            preferences.edit().putString(theme.id, value).apply()
        }
    }
    // Önce gerçek fotoğraf aranır; bağlantı/Commons sonucu yoksa temanın CC0 görseli yedek kalır.
    val imageUrl = photoUrl ?: artwork.url
    val request = remember(imageUrl) {
        coil.request.ImageRequest.Builder(context)
            .data(imageUrl)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }
    Box(Modifier.fillMaxSize()) {
        coil.compose.AsyncImage(
            model = request,
            contentDescription = "Tema duvar kâğıdı: ${theme.title}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.92f
        )
        Box(Modifier.fillMaxSize().background(Color(0x26060B14)))
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.58f to Color(0x18060B14),
                1f to Color(0x70060B14)
            )
        ))
    }
}

data class WallpaperItem(val url: String, val title: String, val license: String)
object FreeWallpaperCatalog {
    private val defaultCategories = listOf(
        "Doğa" to "nature landscape forest mountain",
        "Manzara" to "beautiful landscape sea sunset",
        "İslami" to "mosque islamic architecture",
        "Bayrak & vatan" to "Turkey flag Turkish flag",
        "Duygusal" to "sunset sky peaceful landscape",
        "Taraftar" to "football stadium supporters crowd"
    )

    fun categories(context: Context): List<Pair<String, String>> {
        val raw = RemoteContentUpdates.readText(context, "wallpaper_categories") ?: return defaultCategories
        return runCatching {
            val entries = JSONObject(raw).getJSONArray("categories")
            val remote = (0 until entries.length()).mapNotNull { index ->
                val item = entries.optJSONObject(index) ?: return@mapNotNull null
                val title = item.optString("title").trim()
                val query = item.optString("query").trim()
                if (title.isBlank() || query.isBlank()) null else title.take(32) to query.take(160)
            }.take(12)
            remote.ifEmpty { defaultCategories }
        }.getOrDefault(defaultCategories)
    }
    fun fetch(query: String): List<WallpaperItem> {
        val q = URLEncoder.encode(query, "UTF-8")
        val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$q&gsrnamespace=6&gsrlimit=14&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=1400&format=json"
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        connection.setRequestProperty("User-Agent", "HayalOSLauncher/4.2 (wallpaper browser)")
        return try {
            if (connection.responseCode !in 200..299) return emptyList()
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            pages.keys().asSequence().mapNotNull { key ->
                val page = pages.optJSONObject(key) ?: return@mapNotNull null
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@mapNotNull null
                val meta = info.optJSONObject("extmetadata")
                val license = meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                val imageUrl = info.optString("thumburl").ifBlank { info.optString("url") }
                if (!imageUrl.startsWith("https://")) null
                else WallpaperItem(imageUrl, page.optString("title"), license)
            }.distinctBy { it.url }.toList()
        } finally { connection.disconnect() }
    }
}

@Composable
fun WallpaperCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf(WallpaperState.uri) }
    LaunchedEffect(Unit) { WallpaperState.load(ctx); uri = WallpaperState.uri }
    var category by remember { mutableIntStateOf(0) }
    var selectedCredit by remember { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    val categories = remember { FreeWallpaperCatalog.categories(ctx) }
    var loading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    val wallpapers by produceState<List<WallpaperItem>>(emptyList(), category, retry) {
        loading = true
        loadFailed = false
        value = withContext(Dispatchers.IO) {
            runCatching { FreeWallpaperCatalog.fetch(categories[category].second) }
                .onFailure { loadFailed = true }
                .getOrDefault(emptyList())
        }
        loading = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked: Uri? ->
        if (picked != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            WallpaperState.set(ctx, picked); uri = picked.toString(); selectedCredit = "Kişisel galeri görseli"
        }
    }
    val preview = rememberWallpaperBitmap(uri)
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Wallpaper Center", "Ücretsiz Wikimedia Commons görsellerini kategoriye göre keşfet; otomatik indir ve tema arka planı yap.", onBack)
        Panel(Modifier.fillMaxWidth(), "Kategoriler") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(categories) { index, item ->
                    GlassButton(item.first, Icons.Rounded.Image, selected = category == index) { category = index }
                }
            }
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "Ücretsiz arka planlar • ${categories[category].first}") {
            if (loading) {
                Text("Wikimedia Commons görselleri yükleniyor…", color = Ink.muted, fontSize = 10.sp)
            } else if (wallpapers.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (loadFailed) "Görseller alınamadı. İnternet bağlantısını kontrol edip yeniden dene." else "Bu kategoride şu anda uygun görsel bulunamadı.", color = Ink.muted, fontSize = 10.sp)
                    GlassButton("Yeniden dene", Icons.Rounded.Refresh) { retry++ }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(wallpapers) { item ->
                    val image = rememberWallpaperBitmap(item.url)
                    FocusBox(Modifier.width(210.dp).height(126.dp), RoundedCornerShape(12.dp), onClick = {
                        WallpaperState.setRemote(ctx, item.url); uri = item.url; selectedCredit = item.title + if (item.license.isNotBlank()) " • " + item.license else ""
                    }) {
                        Box(Modifier.fillMaxSize()) {
                            if (image != null) Image(image, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else Text("Görsel yükleniyor…", color = Ink.muted, modifier = Modifier.align(Alignment.Center))
                            Text(item.title.removePrefix("File:"), color = Color.White, fontSize = 8.sp, maxLines = 2, modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xAA000000)).padding(5.dp))
                        }
                    }
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Seçili arka plan") {
            if (preview != null) Image(preview, contentDescription = "Duvar kâğıdı önizlemesi", modifier = Modifier.fillMaxWidth().height(115.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
            Text(selectedCredit.ifBlank { "Henüz arka plan seçilmedi" }, color = Ink.muted, fontSize = 8.sp, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Galeriden seç", Icons.Rounded.PhotoLibrary) { picker.launch(arrayOf("image/*")) }
                GlassButton("Temaya dön", Icons.Rounded.Delete) { WallpaperState.set(ctx, null); uri = null; selectedCredit = "" }
            }
        }
        Text("Görseller Wikimedia Commons üzerinden alınır. Lisans ve kaynak bilgisi görsel kartında gösterilir; bazı görsellerin kullanım koşulları farklı olabilir.", color = Ink.muted, fontSize = 8.sp)
    }
}
