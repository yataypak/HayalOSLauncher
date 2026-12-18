@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hayalos.launcher

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.app.PictureInPictureParams
import android.util.Rational
import android.util.TypedValue
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer


private val HayPurple = Color(0xFF8B35F5)
private val HayPurpleBright = Color(0xFFA64BFF)
private val HayPanel = Color(0xD9090B12)
private val HayLine = Color.White.copy(alpha = .16f)
private val HayTextMuted = Color(0xFFD0D1DA)

internal fun Modifier.hideHayTvKeyboardOnFocus(isTelevision: Boolean, keyboardController: SoftwareKeyboardController?): Modifier =
    onFocusChanged { if (isTelevision && it.isFocused) keyboardController?.hide() }

private data class HayCategory(val title: String, val icon: ImageVector, val count: Int = 0, val accent: Color = HayPurpleBright, val filterKey: String = title)
private data class HayTvTrackChoice(val groupIndex: Int, val trackIndex: Int, val label: String)

private fun hayTranslateCategoryTitle(raw: String): String {
    val key = raw.trim().lowercase(Locale("tr", "TR"))
    return when (key) {
        "all", "everything", "tümü" -> "Tümü"
        "favorites", "favourites", "favorite", "favoriler" -> "Favoriler"
        "news", "haber", "haberler" -> "Haber"
        "sports", "sport", "spor" -> "Spor"
        "movies", "movie", "film", "films", "cinema" -> "Film"
        "series", "tv series", "shows", "dizi" -> "Dizi"
        "documentary", "documentaries", "belgesel" -> "Belgesel"
        "kids", "children", "child", "çocuk" -> "Çocuk"
        "music", "müzik", "muzik" -> "Müzik"
        "local", "regional", "yerel" -> "Yerel"
        "economy", "business", "finance", "ekonomi" -> "Ekonomi"
        "world", "international", "dünya" -> "Dünya"
        "entertainment", "variety", "eğlence" -> "Eğlence"
        "radio", "radyo" -> "Radyo"
        "education", "educational", "eğitim" -> "Eğitim"
        "general", "national", "ulusal" -> "Ulusal"
        else -> raw.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("tr", "TR")) else it.toString() }
    }
}

private fun hayEpgChannelMatches(program: IptvProgram, entry: IptvEntry): Boolean {
    if (program.sourceId.isNotBlank() && entry.sourceId.isNotBlank() &&
        !program.sourceId.equals(entry.sourceId, true)) return false
    val programId = program.channelId.trim()
    if (programId.isBlank()) return false
    if (entry.epgId.isNotBlank() && programId.equals(entry.epgId.trim(), true)) return true
    if (programId.equals(entry.id.trim(), true)) return true
    fun normalize(value: String): String = value.lowercase(Locale.ROOT)
        .filter { it.isLetterOrDigit() }
    val normalizedProgram = normalize(programId)
    val normalizedName = normalize(entry.name)
    return normalizedProgram.isNotBlank() && normalizedProgram == normalizedName
}

private fun hayIsRadioEntry(entry: IptvEntry): Boolean =
    entry.kind.equals("radio", true) || entry.group.contains("radio", true) || entry.group.contains("radyo", true)

private fun hayIsImageStream(context: android.content.Context, raw: String): Boolean {
    if (raw.isBlank()) return false
    val mime = runCatching { context.contentResolver.getType(android.net.Uri.parse(raw)) }.getOrNull().orEmpty()
    if (mime.startsWith("image/", true)) return true
    val path = runCatching { android.net.Uri.parse(raw).lastPathSegment.orEmpty().substringBefore('?').lowercase(Locale.ROOT) }.getOrDefault("")
    return listOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp").any(path::endsWith)
}

private fun hayLiveCategoryMatches(entry: IptvEntry, selected: String): Boolean {
    val group = entry.group.lowercase(Locale("tr", "TR"))
    val aliases = when (selected) {
        "Ulusal" -> listOf("ulusal", "national", "genel", "ülke", "ulke", "turkey", "türkiye")
        "Haber" -> listOf("haber", "news", "breaking")
        "Spor" -> listOf("spor", "sport", "beinsport", "tivibu sport")
        "Film" -> listOf("film", "movie", "cinema")
        "Dizi" -> listOf("dizi", "series", "tv show")
        "Belgesel" -> listOf("belgesel", "documentary", "docu")
        "Çocuk" -> listOf("çocuk", "cocuk", "kids", "children")
        "Müzik" -> listOf("müzik", "muzik", "music")
        "Yerel" -> listOf("yerel", "local", "regional")
        "Ekonomi" -> listOf("ekonomi", "economy", "business", "finance")
        "Dünya" -> listOf("dünya", "dunya", "world", "international")
        "Eğlence" -> listOf("eğlence", "eglence", "entertainment", "variety")
        "Radyo" -> listOf("radyo", "radio")
        "Eğitim" -> listOf("eğitim", "egitim", "education")
        else -> emptyList()
    }
    return aliases.any { group.contains(it) }
}

private fun hayCategoryAccent(title: String): Color = when (title) {
    "Tümü" -> Color(0xFF42C7F5)
    "Favoriler", "Favori TV", "Favori Radyo" -> Color(0xFFFFC857)
    "Ulusal" -> Color(0xFF39D6A5)
    "Haber" -> Color(0xFFFF6B6B)
    "Spor" -> Color(0xFF58A6FF)
    "Film" -> Color(0xFFB58CFF)
    "Dizi" -> Color(0xFFFF8AC7)
    "Belgesel" -> Color(0xFF66D9C2)
    "Çocuk" -> Color(0xFFFFB86B)
    "Müzik" -> Color(0xFFD68CFF)
    "Yerel" -> Color(0xFF8BD17C)
    "Ekonomi" -> Color(0xFF7BC8FF)
    "Dünya" -> Color(0xFF80CBC4)
    "Eğlence" -> Color(0xFFFF9F68)
    "Radyo" -> Color(0xFFE0A8FF)
    "Eğitim" -> Color(0xFFA5D6A7)
    "Diğer" -> Color(0xFFB0BEC5)
    else -> Color(0xFFB7A0FF)
}

private fun hayCategoryIcon(title: String, mode: String): ImageVector {
    val key = title.lowercase(Locale("tr", "TR"))
    return when {
        key == "tümü" -> Icons.Rounded.GridView
        key == "favoriler" -> Icons.Rounded.Star
        key == "favori tv" -> Icons.Rounded.Tv
        key == "favori radyo" -> Icons.Rounded.Radio
        key == "ulusal" -> Icons.Rounded.Public
        key == "spor" -> Icons.Rounded.Sports
        key == "film" -> Icons.Rounded.Movie
        key == "dizi" -> Icons.Rounded.Theaters
        key == "belgesel" -> Icons.Rounded.Explore
        key == "haber" -> Icons.Rounded.Newspaper
        key == "ekonomi" -> Icons.Rounded.TrendingUp
        key == "dünya" || key == "dunya" -> Icons.Rounded.Public
        key == "eğlence" || key == "eglence" -> Icons.Rounded.EmojiEmotions
        key == "radyo" -> Icons.Rounded.Radio
        key == "eğitim" || key == "egitim" -> Icons.Rounded.School
        key == "diğer" -> Icons.Rounded.Category
        key == "çocuk" || key == "cocuk" -> Icons.Rounded.ChildCare
        key == "müzik" || key == "muzik" -> Icons.Rounded.MusicNote
        key == "yerel" -> Icons.Rounded.Place
        key.startsWith("sezon") -> Icons.Rounded.DateRange
        mode == "live" -> Icons.Rounded.LiveTv
        mode == "movie" -> Icons.Rounded.Movie
        else -> Icons.Rounded.Theaters
    }
}

object HayTvRemoteActionBus {
    @Volatile var capturingKey: Boolean = false
    private val actionFlow = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 16)
    val actions = actionFlow

    fun dispatch(action: String) {
        actionFlow.tryEmit(action)
    }
}

@Composable
internal fun HayTvPlayerPage(
    onBack: () -> Unit,
    initialStreamUrl: String = "",
    onOpenApps: (() -> Unit)? = null,
    onOpenHayCast: (() -> Unit)? = null,
    initialEntry: IptvEntry? = null,
    initialCatalog: List<IptvEntry>? = null,
    initialSources: List<IptvSource>? = null,
    initialPrograms: List<IptvProgram>? = null
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        onDispose { HayTvRemoteActionBus.capturingKey = false }
    }
    val playerActivity = context as? Activity
    val originalScreenBrightness = remember(context) { playerActivity?.window?.attributes?.screenBrightness ?: -1f }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val isTelevisionDevice = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) }
    val playerRootFocusRequester = remember { FocusRequester() }
    val channelEntryFocusRequester = remember { FocusRequester() }
    val toolsFirstFocusRequester = remember { FocusRequester() }
    val libraryFirstFocusRequester = remember { FocusRequester() }
    val sourceListFocusRequester = remember { FocusRequester() }
    val sourceFormFocusRequester = remember { FocusRequester() }
    val prefs = remember { context.getSharedPreferences("haytv_player", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val httpDataSourceFactory = remember(context) {
        DefaultHttpDataSource.Factory()
            .setUserAgent("HayalOS/4.4.0 (Android TV)")
            .setAllowCrossProtocolRedirects(true)
    }
    val player = remember(context) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpDataSourceFactory)))
            .build()
    }
    val playerLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(playerLifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // HOME tuşu, uygulama değiştirme veya ekran kapanması durumunda sesi kes.
                runCatching { player.playWhenReady = false; player.pause() }
            }
        }
        playerLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            playerLifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { player.playWhenReady = false; player.pause() }
            runCatching {
                playerActivity?.window?.let { window ->
                    val attributes = window.attributes
                    attributes.screenBrightness = originalScreenBrightness
                    window.attributes = attributes
                }
            }
        }
    }

    var allEntries by remember { mutableStateOf(initialCatalog.orEmpty()) }
    var channels by remember { mutableStateOf<List<IptvEntry>>(emptyList()) }
    var channelIndex by remember { mutableIntStateOf(0) }
    var remotePendingEntry by remember { mutableStateOf<IptvEntry?>(null) }
    var remotePendingEntryKey by remember { mutableStateOf("") }
    var mediaMode by remember { mutableStateOf("live") }
    var selectedSeries by remember { mutableStateOf<IptvEntry?>(null) }
    var category by remember { mutableStateOf("Tümü") }
    var favorites by remember { mutableStateOf(IptvVault.favorites(context)) }
    var favoriteOrderKeys by remember { mutableStateOf(prefs.getString("favorite_order", "").orEmpty().split("\n").filter { it.isNotBlank() }) }
    var hiddenCategories by remember { mutableStateOf(prefs.getStringSet("hidden_categories", emptySet()).orEmpty().toSet()) }
    var startWithFavorites by remember { mutableStateOf(prefs.getBoolean("start_with_favorites", false)) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var radioScreenOff by remember { mutableStateOf(prefs.getBoolean("radio_screen_off", false)) }
    var sources by remember { mutableStateOf(initialSources ?: (HAYALOS_BUILTIN_IPTV_SOURCES + IptvVault.load(context))) }
    var activeSourceId by remember { mutableStateOf("") }
    var programs by remember { mutableStateOf(initialPrograms.orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf("") }
    var playbackError by remember { mutableStateOf("") }
    var trackDialogType by remember { mutableIntStateOf(C.TRACK_TYPE_UNKNOWN) }
    var trackDialogTitle by remember { mutableStateOf("") }
    var trackChoices by remember { mutableStateOf<List<HayTvTrackChoice>>(emptyList()) }
    var reconnectAttempts by remember { mutableIntStateOf(0) }
    var reconnectJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var sourceDialog by remember { mutableStateOf(false) }
    var sourceCenterVisible by remember { mutableStateOf(false) }
    var sourceCenterLoading by remember { mutableStateOf(false) }
    var sourceCenterError by remember { mutableStateOf("") }
    var editingSourceId by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("HayTv Kaynağı") }
    var deleteSourceId by remember { mutableStateOf("") }
    var sourceListDialog by remember { mutableStateOf(false) }
    var searchDialog by remember { mutableStateOf(false) }
    var epgDialog by remember { mutableStateOf(false) }
    var settingsDialog by remember { mutableStateOf(false) }
    var quickMenuDialog by remember { mutableStateOf(false) }
    var backupDialog by remember { mutableStateOf(false) }
    var multiViewDialog by remember { mutableStateOf(false) }
    val remoteLongOnlyKeys = LocalRemoteLongPressKeys.current
    var keyCaptureAction by remember { mutableStateOf<String?>(null) }
    var capturedRemoteKeyCode by remember { mutableIntStateOf(-1) }
    var remoteKeyMappings by remember { mutableStateOf<Map<String, Int>>(runCatching {
        prefs.getString("remote_key_mappings", "").orEmpty().split(";")
            .mapNotNull { part ->
                val pair = part.split(":", limit = 2)
                val action = pair.getOrNull(0)?.takeIf { it.isNotBlank() }
                val code = pair.getOrNull(1)?.toIntOrNull()
                if (action != null && code != null && code > 0) action to code else null
            }
            .distinctBy { it.second }
            .toMap()
    }.getOrDefault(emptyMap())) }
    var captionDialog by remember { mutableStateOf(false) }
    var captionEnabled by remember { mutableStateOf(false) }
    var captionPermissionGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    var captionTarget by remember { mutableStateOf("en") }
    var captionStatus by remember { mutableStateOf("") }
    var captionPartial by remember { mutableStateOf("") }
    var captionOriginal by remember { mutableStateOf("") }
    var captionTranslated by remember { mutableStateOf("") }
    val captionEngine = remember(context) { HayTvLiveCaptionEngine(context) }
    var resumeAfterMultiView by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }
    val channelRailVertical = false
    var infoDialog by remember { mutableStateOf(false) }
    var historyDialog by remember { mutableStateOf(false) }
    var libraryDialog by remember { mutableStateOf(false) }
    var receivedMediaFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var receivedMediaFilter by remember { mutableStateOf("Tümü") }
    var receivedPreviewImage by remember { mutableStateOf<File?>(null) }
    var receivedDeleteCandidate by remember { mutableStateOf<File?>(null) }
    val receivedMediaBytes = remember(receivedMediaFiles) { receivedMediaFiles.sumOf { it.length() } }
    val filteredReceivedMediaFiles = remember(receivedMediaFiles, receivedMediaFilter) {
        receivedMediaFiles.filter { file ->
            val ext = file.extension.lowercase(Locale.ROOT)
            when (receivedMediaFilter) {
                "Video" -> ext in setOf("mp4", "m4v", "mkv", "webm", "mov", "avi", "ts", "mpeg", "mpg")
                "Ses" -> ext in setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")
                "Görsel" -> ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
                else -> true
            }
        }
    }
    var toolsDrawer by remember { mutableStateOf(false) }
    var pinDialog by remember { mutableStateOf(false) }
    var pinSetupDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var pendingLockedEntry by remember { mutableStateOf<IptvEntry?>(null) }
    var pendingUnlockKey by remember { mutableStateOf("") }
    var authorizedUnlockKey by remember { mutableStateOf("") }
    var lockedChannelKeys by remember { mutableStateOf(prefs.getStringSet("locked_channels", emptySet()).orEmpty().toSet()) }
    var recentEntryKeys by remember { mutableStateOf(prefs.getString("recent_entries_ordered", "").orEmpty().split("\n").filter { it.isNotBlank() }) }
    var sourceType by remember { mutableStateOf("m3u") }
    var sourceUrl by remember { mutableStateOf(prefs.getString("source_url", "") ?: "") }
    var sourceUsername by remember { mutableStateOf("") }
    var sourcePassword by remember { mutableStateOf("") }
    var epgAddress by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    val captionPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        captionPermissionGranted = granted
        if (granted) captionEnabled = true else captionStatus = "Canlı altyazı için mikrofon izni gerekli."
    }
    LaunchedEffect(captionEnabled, captionPermissionGranted, captionTarget) {
        if (captionEnabled && captionPermissionGranted) {
            captionEngine.start(
                targetLanguageTag = captionTarget,
                onPartial = { captionPartial = it },
                onCaption = { captionOriginal = it; captionPartial = "" },
                onTranslation = { captionTranslated = it },
                onStatus = { captionStatus = it },
                onError = { captionStatus = it; captionEnabled = false }
            )
        } else {
            captionEngine.stop()
            captionPartial = ""
        }
    }
    DisposableEffect(captionEngine) { onDispose { captionEngine.stop() } }

    val exportBackupFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            backupStatus = runCatching {
                val data = IptvVault.exportBackup(context, backupPassphrase)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(data) }
                    ?: error("Yedek dosyası oluşturulamadı.")
                "Kaynak ve favori yedeği güvenli biçimde kaydedildi."
            }.getOrElse { it.message ?: "Yedek oluşturulamadı." }
        }
    }
    val importBackupFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            backupStatus = runCatching {
                val data = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Yedek dosyası okunamadı.")
                val count = IptvVault.importBackup(context, data, backupPassphrase)
                sources = IptvVault.load(context)
                favorites = IptvVault.favorites(context)
                favoriteOrderKeys = prefs.getString("favorite_order", "").orEmpty().split("\n").filter { it.isNotBlank() }
                startWithFavorites = prefs.getBoolean("start_with_favorites", false)
                "$count kaynak ve favoriler geri yüklendi."
            }.getOrElse { it.message ?: "Yedek geri yüklenemedi." }
        }
    }
    val choosePlaylistFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            sourceUrl = uri.toString()
            sourceError = ""
        }
    }
    var volume by remember { mutableFloatStateOf(1f) }
    var aspect by remember { mutableIntStateOf(prefs.getInt("player_aspect_mode", 0).coerceIn(0, 2)) }
    var muted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var playerControlsLocked by remember { mutableStateOf(false) }
    var subtitleTextSize by remember { mutableFloatStateOf(prefs.getFloat("subtitle_text_size", 18f).coerceIn(12f, 32f)) }
    var subtitleTextColor by remember { mutableIntStateOf(prefs.getInt("subtitle_text_color", android.graphics.Color.WHITE)) }
    var infoPanelPosition by remember { mutableStateOf(prefs.getString("info_panel_position", "left") ?: "left") }
    var infoPanelScale by remember { mutableFloatStateOf(prefs.getFloat("info_panel_scale", 1f).coerceIn(.8f, 1.2f)) }
    var controlsVisible by remember { mutableStateOf(false) }
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) { toolsDrawer = false; libraryDialog = false }
    }
    var browseChannelIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var youtubePlayer by remember { mutableStateOf<YouTubePlayer?>(null) }
    var youtubeIsPlaying by remember { mutableStateOf(false) }
    var youtubeCurrentSecond by remember { mutableFloatStateOf(0f) }
    var youtubePlaybackError by remember { mutableStateOf("") }
    LaunchedEffect(controlsVisible, isPlaying, playerControlsLocked, browseChannelIndex, toolsDrawer, libraryDialog, sourceListDialog, searchDialog, epgDialog, settingsDialog, quickMenuDialog, multiViewDialog) {
        if (controlsVisible && isPlaying && !playerControlsLocked && !toolsDrawer && !libraryDialog && !sourceListDialog && !searchDialog &&
            !epgDialog && !settingsDialog && !quickMenuDialog && !multiViewDialog) {
            delay(8500L)
            controlsVisible = false
        }
    }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var radioNowPlaying by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf("--:--") }
    var lastResumeSavedBucket by remember { mutableLongStateOf(-1L) }
    val pendingHomeOpen = remember(context) { IptvHomeContentRepository.consumePendingOpen(context) }

    val currentChannel = channels.getOrNull(channelIndex)
    val youtubeVideoId = remember(currentChannel?.streamUrl) {
        extractYouTubeVideoId(currentChannel?.streamUrl.orEmpty())
    }
    fun activePlayerIsPlaying(): Boolean = if (youtubeVideoId != null) youtubeIsPlaying else player.isPlaying
    fun playActivePlayer() {
        if (youtubeVideoId != null) { youtubePlayer?.play(); youtubeIsPlaying = true } else player.play()
    }
    fun pauseActivePlayer() {
        if (youtubeVideoId != null) { youtubePlayer?.pause(); youtubeIsPlaying = false } else player.pause()
    }
    LaunchedEffect(allEntries) {
        HayTvPhoneRemote.updateContentCatalog(context,
            allEntries.asSequence()
                .filter { it.kind in setOf("live", "radio", "movie", "series", "episode") }
                .map { HayCastRemoteItem(it.sourceId, it.id, it.name, it.kind, it.group) }
                .toList()
        )
    }
    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id) { radioNowPlaying = "" }
    fun openTrackPicker(type: Int, title: String) {
        val choices = buildList {
            add(HayTvTrackChoice(-1, -1, "Otomatik"))
            player.currentTracks.groups.forEachIndexed { groupIndex, group ->
                if (group.type == type) {
                    for (trackIndex in 0 until group.length) {
                        if (!group.isTrackSupported(trackIndex)) continue
                        val format = group.getTrackFormat(trackIndex)
                        val label = when (type) {
                            C.TRACK_TYPE_AUDIO -> listOfNotNull(
                                format.language?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT),
                                format.label?.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { "Ses ${trackIndex + 1}" }
                            C.TRACK_TYPE_VIDEO -> buildString {
                                append(if (format.height > 0) "${format.height}p" else "Video ${trackIndex + 1}")
                                if (format.bitrate > 0) append(" • ${format.bitrate / 1000} kbps")
                            }
                            else -> format.label?.takeIf { it.isNotBlank() } ?: "Parça ${trackIndex + 1}"
                        }
                        add(HayTvTrackChoice(groupIndex, trackIndex, label))
                    }
                }
            }
        }
        if (choices.size <= 1) {
            playbackError = if (type == C.TRACK_TYPE_AUDIO)
                "Bu yayında henüz seçilebilir başka ses parçası bulunamadı."
            else "Bu yayında çözünürlük seçenekleri henüz yüklenmedi veya yayın tek kalite sunuyor."
            return
        }
        trackChoices = choices
        trackDialogTitle = title
        trackDialogType = type
    }
    val recentEntries = remember(allEntries, recentEntryKeys) {
        recentEntryKeys.mapNotNull { key ->
            val sourceId = key.substringBefore("|")
            val entryId = key.substringAfter("|", "")
            allEntries.firstOrNull { it.sourceId == sourceId && it.id == entryId }
        }.take(12)
    }
    fun isEntryLocked(entry: IptvEntry): Boolean = (entry.sourceId + "|" + entry.id) in lockedChannelKeys
    val currentChannelIdForRetry = rememberUpdatedState(currentChannel?.let { "${it.sourceId}|${it.id}|${it.streamUrl}" })
    val currentChannelForTracks = rememberUpdatedState(currentChannel)
    val currentChannelKeyForEpg = rememberUpdatedState(currentChannel?.let { it.sourceId + "|" + it.id })
    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id, currentChannel?.streamUrl) {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
    }
    val isLiveContent = currentChannel?.kind == "live"
    val currentProgram = programs.firstOrNull { program ->
        isLiveContent && currentChannel?.let { channel ->
            hayEpgChannelMatches(program, channel)
        } == true && program.startMillis <= System.currentTimeMillis() &&
            program.endMillis > System.currentTimeMillis()
    }
    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id, programs) {
        val item = currentChannel ?: return@LaunchedEffect
        val source = sources.firstOrNull { it.id == item.sourceId } ?: return@LaunchedEffect
        if (source.type == "nexus" && programs.none { hayEpgChannelMatches(it, item) }) {
            val channelGuide = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                .filter { program -> hayEpgChannelMatches(program, item) }
            if (currentChannelKeyForEpg.value != item.sourceId + "|" + item.id) return@LaunchedEffect
            if (channelGuide.isNotEmpty()) {
                programs = (programs + channelGuide)
                    .distinctBy { it.sourceId + "|" + it.channelId + "|" + it.startMillis + "|" + it.endMillis }
            }
        }
    }

    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id, currentChannel?.name, currentChannel?.kind, currentProgram?.title, isPlaying) {
        HayTvPhoneRemote.updatePlayerStatus(
            title = currentChannel?.name.orEmpty(),
            kind = currentChannel?.kind.orEmpty(),
            program = currentProgram?.title.orEmpty(),
            playing = isPlaying
        )
    }

    val nextProgram = programs
        .filter { program ->
            isLiveContent && currentChannel?.let { hayEpgChannelMatches(program, it) } == true &&
                program.startMillis > System.currentTimeMillis()
        }
        .minByOrNull { it.startMillis }
    val guideProgramItems = remember(programs, currentChannel?.id, currentChannel?.epgId, clock, currentProgram) {
        val now = System.currentTimeMillis()
        programs.filter { program ->
            isLiveContent && currentChannel?.let { hayEpgChannelMatches(program, it) } == true &&
                program.endMillis > now
        }.sortedBy { it.startMillis }.take(4)
    }

    val categoryItems = remember(mediaMode, channels, selectedSeries, favorites) {
        if (mediaMode == "live" || mediaMode == "radio") {
            val liveOrder = listOf("Ulusal", "Haber", "Spor", "Film", "Dizi", "Belgesel", "Çocuk", "Müzik", "Yerel", "Ekonomi", "Dünya", "Eğlence", "Radyo", "Eğitim")
            val recognized = channels.filter { entry -> liveOrder.any { hayLiveCategoryMatches(entry, it) } }
            val liveTitles = listOf("Tümü", "Favori TV", "Favori Radyo") +
                liveOrder.filter { title -> channels.any { hayLiveCategoryMatches(it, title) } } +
                listOfNotNull("Diğer".takeIf { recognized.size < channels.size })
            liveTitles.map { title ->
                val count = when (title) {
                    "Tümü" -> channels.size
                    "Favori TV" -> channels.count { IptvVault.isFavorite(favorites, it.id, it.sourceId) && !hayIsRadioEntry(it) }
                    "Favori Radyo" -> channels.count { IptvVault.isFavorite(favorites, it.id, it.sourceId) && hayIsRadioEntry(it) }
                    "Diğer" -> channels.count { entry -> liveOrder.none { hayLiveCategoryMatches(entry, it) } }
                    else -> channels.count { entry -> hayLiveCategoryMatches(entry, title) }
                }
                HayCategory(title, hayCategoryIcon(title, mediaMode), count, hayCategoryAccent(title))
            }
        } else {
            val dynamic = if (mediaMode == "series" && selectedSeries != null) {
                channels.map { it.group.trim() }.filter { it.isNotBlank() }.distinct()
                    .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: Int.MAX_VALUE }
            } else {
                channels.flatMap { entry -> (entry.genre.ifBlank { entry.group }).split(",", "|", ";") }
                    .map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
            }
            (listOf("Tümü", "Favoriler") + dynamic).distinct().map { rawTitle ->
                val title = hayTranslateCategoryTitle(rawTitle)
                HayCategory(title, hayCategoryIcon(title, mediaMode),
                    channels.count { entry ->
                        when (rawTitle) {
                            "Tümü" -> true
                            "Favoriler" -> IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
                            else -> entry.group.contains(rawTitle, true) || entry.genre.contains(rawTitle, true)
                        }
                    }, hayCategoryAccent(title), rawTitle)
            }
        }
    }

    fun belongsToCategory(entry: IptvEntry, selected: String): Boolean {
        if (selected == "Tümü") return true
        if (selected == "Favori TV") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId) && !hayIsRadioEntry(entry)
        if (selected == "Favori Radyo") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId) && hayIsRadioEntry(entry)
        if (mediaMode == "live" || mediaMode == "radio") {
            return if (selected == "Diğer") {
                listOf("Ulusal", "Haber", "Spor", "Film", "Dizi", "Belgesel", "Çocuk", "Müzik", "Yerel", "Ekonomi", "Dünya", "Eğlence", "Radyo", "Eğitim")
                    .none { hayLiveCategoryMatches(entry, it) }
            } else hayLiveCategoryMatches(entry, selected)
        }
        return entry.group.contains(selected, true) || entry.genre.contains(selected, true)
    }

    val visibleCategoryItems = categoryItems.filter { it.title == "Tümü" || it.filterKey !in hiddenCategories }
    val filteredChannels = remember(channels, category, favorites, mediaMode, selectedSeries, favoriteOrderKeys) {
        val filtered = channels.filter { belongsToCategory(it, category) }
        if (category == "Favori TV" || category == "Favori Radyo") filtered.sortedWith(compareBy<IptvEntry> {
            val key = it.sourceId + "|" + it.id
            favoriteOrderKeys.indexOf(key).let { index -> if (index < 0) Int.MAX_VALUE else index }
        }.thenBy { it.name.lowercase(Locale("tr", "TR")) }) else filtered
    }
    val shownChannels = remember(filteredChannels, searchText) {
        if (searchText.isBlank()) filteredChannels else filteredChannels.filter {
            it.name.contains(searchText, true) || it.group.contains(searchText, true) ||
                it.genre.contains(searchText, true) || it.description.contains(searchText, true)
        }
    }
    val selectedChannelPosition = shownChannels.indexOf(currentChannel).coerceAtLeast(0)
    LaunchedEffect(shownChannels, currentChannel?.id, currentChannel?.sourceId) {
        browseChannelIndex = selectedChannelPosition
    }
    // Keep the complete channel sequence available to D-pad focus traversal.
    // The old fixed 6/8-item window caused focus to wrap back to the first items.
    val firstVisibleChannel = 0
    val visibleChannels = shownChannels

    fun setMediaMode(mode: String) {
        mediaMode = mode
        selectedSeries = null
        category = "Tümü"
        channels = when (mode) {
            "live" -> allEntries.filter { it.kind == "live" && !hayIsRadioEntry(it) }
            "radio" -> allEntries.filter { it.kind == "live" && hayIsRadioEntry(it) }
            "movie" -> allEntries.filter { it.kind == "movie" }
            else -> allEntries.filter { it.kind == "series" }
        }
        channelIndex = 0
        if (mode == "live" && startWithFavorites) {
            val firstFavorite = channels.indexOfFirst { IptvVault.isFavorite(favorites, it.id, it.sourceId) }
            if (firstFavorite >= 0) {
                channelIndex = firstFavorite
                category = "Favori TV"
            }
        }
        controlsVisible = true
    }

    LaunchedEffect(mediaMode, sources) {
        if (mediaMode == "radio") {
            val radioSource = sources.firstOrNull { it.type == "radio-browser" } ?: HAYALOS_BUILTIN_IPTV_SOURCES.last()
            loading = true
            try {
                val directory = runCatching { RadioBrowserCatalog.load() }
                    .getOrDefault(emptyList())
                    .map { it.copy(sourceId = radioSource.id) }
                if (directory.isNotEmpty()) {
                    IptvHomeContentRepository.save(context, radioSource, directory)
                    val merged = (allEntries.filterNot {
                        it.sourceId == "radio-browser" || it.sourceId == radioSource.id
                    } + directory).distinctBy { it.sourceId + "|" + it.id }
                    allEntries = merged
                    activeSourceId = radioSource.id
                    programs = emptyList()
                    sourceError = ""
                    channels = merged.filter { it.sourceId == radioSource.id && it.kind == "live" && hayIsRadioEntry(it) }
                    if (channels.isNotEmpty()) {
                        val requestedRadioId = pendingHomeOpen?.takeIf { it.first == radioSource.id }?.second
                        channelIndex = channels.indexOfFirst { it.id == requestedRadioId }.takeIf { it >= 0 } ?: 0
                    }
                } else {
                    sourceError = "Türkiye radyo kataloğu şu anda alınamadı. İnternet bağlantısını kontrol edip yeniden deneyin."
                }
            } finally {
                loading = false
            }
        }
    }

    fun importSourceFromCenter(name: String, address: String, type: String, username: String, password: String, epg: String) {
        scope.launch {
            sourceCenterLoading = true
            sourceCenterError = ""
            val builtIn = HAYALOS_BUILTIN_IPTV_SOURCES.firstOrNull {
                it.type == type && (it.address == address.trim() || type == "radio-browser")
            }
            if (builtIn != null) {
                sourceCenterVisible = false
                activeSourceId = builtIn.id
                if (builtIn.type == "radio-browser") {
                    setMediaMode("radio")
                    sourceCenterLoading = false
                    return@launch
                }
                var builtInEntries = allEntries.filter { it.sourceId == builtIn.id }
                if (builtInEntries.isEmpty()) {
                    builtInEntries = runCatching {
                        loadHayTvEntries(context, builtIn).map { it.copy(sourceId = builtIn.id) }
                    }.getOrDefault(emptyList())
                    if (builtInEntries.isNotEmpty()) {
                        allEntries = allEntries.filterNot { it.sourceId == builtIn.id } + builtInEntries
                        programs = runCatching { loadHayTvEpg(builtIn) }.getOrDefault(emptyList())
                    }
                }
                if (builtInEntries.isNotEmpty()) setMediaMode("live")
                else sourceCenterError = "Türkiye TV kataloğu şu anda alınamadı. Daha sonra yeniden deneyin."
                sourceCenterLoading = false
                return@launch
            }
            val source = IptvSource(
                id = "haytv-" + (address + username).hashCode(),
                name = name.trim().ifBlank { "HayTv Kaynağı" },
                type = type,
                address = address.trim(),
                username = username,
                password = password,
                epgUrl = epg
            )
            runCatching {
                require(source.address.isNotBlank()) { "Kaynak adresi boş olamaz." }
                require(source.type != "xtream" || (source.username.isNotBlank() && source.password.isNotBlank())) {
                    "Xtream kullanıcı adı ve şifresi gerekli."
                }
                val entries = loadHayTvEntries(context, source)
                require(entries.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                    "Kaynakta içe aktarılabilir TV, film veya dizi içeriği bulunamadı."
                }
                val taggedEntries = entries.map { it.copy(sourceId = source.id) }
                IptvHomeContentRepository.save(context, source, entries)
                val saved = IptvVault.load(context).filterNot { it.id == source.id } + source
                IptvVault.save(context, saved)
                sources = HAYALOS_BUILTIN_IPTV_SOURCES + saved
                activeSourceId = source.id
                allEntries = allEntries.filterNot { it.sourceId == source.id } + taggedEntries
                programs = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                val initialMode = when {
                    taggedEntries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                    taggedEntries.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                    taggedEntries.any { it.kind == "movie" } -> "movie"
                    else -> "series"
                }
                setMediaMode(initialMode)
                sourceCenterVisible = false
            }.onFailure {
                sourceCenterError = it.message ?: "Kaynak içe aktarılamadı."
            }
            sourceCenterLoading = false
        }
    }

    fun hasParentalPinConfigured(): Boolean {
        if (IptvPreferences.hasParentalPin(context)) return true
        val legacyPin = prefs.getString("parental_pin", "").orEmpty()
        if (legacyPin.isBlank()) return false
        IptvPreferences.setParentalPin(context, legacyPin)
        prefs.edit().remove("parental_pin").apply()
        return true
    }
    fun verifyParentalPin(input: String): Boolean {
        if (IptvPreferences.hasParentalPin(context)) return IptvPreferences.verifyParentalPin(context, input)
        val legacyPin = prefs.getString("parental_pin", "").orEmpty()
        if (legacyPin.isBlank() || legacyPin != input) return false
        IptvPreferences.setParentalPin(context, legacyPin)
        prefs.edit().remove("parental_pin").apply()
        return true
    }
    fun openEntry(entry: IptvEntry) {
        val entryKey = entry.sourceId + "|" + entry.id
        if (entryKey in lockedChannelKeys && authorizedUnlockKey != entryKey) {
            pendingLockedEntry = entry
            pinInput = ""
            pinError = ""
            if (!hasParentalPinConfigured()) pinSetupDialog = true else pinDialog = true
            return
        }
        if (authorizedUnlockKey == entryKey) authorizedUnlockKey = ""
        recentEntryKeys = (listOf(entryKey) + recentEntryKeys.filterNot { it == entryKey }).take(12)
        prefs.edit().putString("recent_entries_ordered", recentEntryKeys.joinToString("\n")).apply()
        val source = sources.firstOrNull { it.id == entry.sourceId }
        if (activeSourceId != entry.sourceId) {
            activeSourceId = entry.sourceId
            if (source != null) {
                scope.launch {
                    programs = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                }
            }
        }
        if (entry.kind == "series") {
            val seriesId = entry.seriesId.ifBlank {
                entry.id.substringAfter("stremio:series:", "").ifBlank { entry.id }
            }
            mediaMode = "series"
            selectedSeries = entry
            category = "Tümü"
            controlsVisible = true
            scope.launch {
                loading = true
                sourceError = ""
                runCatching {
                    val loaded = when (source?.type) {
                        "xtream" -> source?.let { loadHayTvEpisodes(it, entry) }.orEmpty()
                        "stremio" -> source?.let { loadHayTvStremioEpisodes(it, entry.copy(seriesId = seriesId)) }.orEmpty()
                        else -> allEntries.filter { it.kind == "episode" && it.seriesId == seriesId }
                    }
                    loaded.map { it.copy(sourceId = entry.sourceId, seriesId = seriesId) }
                        .sortedWith(
                            compareBy<IptvEntry>(
                                { Regex("\\d+").find(it.group)?.value?.toIntOrNull() ?: Int.MAX_VALUE },
                                {
                                    Regex("(?i)(?:S\\d+\\s*E|E)\\s*(\\d+)").find(it.name)
                                        ?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: Regex("\\b(\\d+)\\b").find(it.name)?.groupValues?.getOrNull(1)?.toIntOrNull()
                                        ?: Int.MAX_VALUE
                                },
                                { it.name.lowercase(Locale("tr", "TR")) }
                            )
                        )
                }.onSuccess { episodes ->
                    if (episodes.isEmpty()) {
                        sourceError = "Bu dizi için sezon veya bölüm bulunamadı."
                        channels = emptyList()
                        channelIndex = 0
                    } else {
                        allEntries = allEntries.filterNot {
                            it.kind == "episode" && it.sourceId == entry.sourceId && it.seriesId == seriesId
                        } + episodes
                        channels = episodes
                        channelIndex = 0
                    }
                }.onFailure { sourceError = it.message ?: "Dizi bölümleri yüklenemedi." }
                loading = false
            }
            return
        }

        val targetMode = when (entry.kind) {
            "movie" -> "movie"
            "episode" -> "series"
            else -> "live"
        }
        mediaMode = targetMode
        category = "Tümü"
        if (entry.kind == "episode") {
            if (selectedSeries == null) {
                selectedSeries = allEntries.firstOrNull {
                    it.kind == "series" && it.sourceId == entry.sourceId && it.seriesId == entry.seriesId
                }
            }
            val episodeList = allEntries.filter {
                it.kind == "episode" && it.sourceId == entry.sourceId && it.seriesId == entry.seriesId
            }
            if (episodeList.isNotEmpty()) channels = episodeList
        } else {
            selectedSeries = null
            channels = if (targetMode == "movie") allEntries.filter { it.kind == "movie" } else allEntries.filter { it.kind == "live" }
        }

        val index = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
        if (entry.streamUrl.isBlank() && source?.type in setOf("stremio", "stalker")) {
            scope.launch {
                loading = true
                sourceError = ""
                runCatching { source?.let { resolveHayTvStream(it, entry) } ?: error("Kaynak bulunamadı.") }
                    .onSuccess { resolved ->
                        allEntries = allEntries.map {
                            if (it.id == resolved.id && it.sourceId == resolved.sourceId) resolved else it
                        }
                        channels = channels.map {
                            if (it.id == resolved.id && it.sourceId == resolved.sourceId) resolved else it
                        }
                        channelIndex = channels.indexOfFirst {
                            it.id == resolved.id && it.sourceId == resolved.sourceId
                        }.coerceAtLeast(0)
                    }
                    .onFailure { sourceError = it.message ?: "İçerik akışı çözümlenemedi." }
                loading = false
            }
        } else if (entry.streamUrl.isNotBlank()) {
            channelIndex = index.coerceAtLeast(0)
        } else {
            sourceError = "Bu içerik için oynatılabilir yayın adresi bulunamadı."
        }
    }

    fun selectChannel(index: Int) {
        if (shownChannels.isEmpty()) return
        val safeIndex = index.coerceIn(0, shownChannels.lastIndex)
        val target = shownChannels[safeIndex]
        val sameItem = target.id == currentChannel?.id && target.sourceId == currentChannel?.sourceId
        browseChannelIndex = safeIndex
        if (sameItem) controlsVisible = false else openEntry(target)
    }

    fun moveBrowseChannel(delta: Int) {
        if (shownChannels.isEmpty()) return
        browseChannelIndex = (browseChannelIndex + delta).coerceIn(0, shownChannels.lastIndex)
        controlsVisible = true
    }

    fun stepChannel(delta: Int) {
        val navigationItems = if (mediaMode == "series" && selectedSeries != null) channels else shownChannels
        if (navigationItems.isEmpty()) return
        val currentPosition = navigationItems.indexOf(currentChannel).let { if (it < 0) 0 else it }
        val item = navigationItems[(currentPosition + delta).coerceIn(0, navigationItems.lastIndex)]
        openEntry(item)
        // Playback navigation must not force the overlay/menu open.
    }

    fun stepChannelPage(delta: Int) {
        val navigationItems = if (mediaMode == "series" && selectedSeries != null) channels else shownChannels
        if (navigationItems.isEmpty()) return
        val currentPosition = navigationItems.indexOf(currentChannel).let { if (it < 0) 0 else it }
        val item = navigationItems[(currentPosition + delta * 10).coerceIn(0, navigationItems.lastIndex)]
        openEntry(item)
    }

    fun seekBy(delta: Long) {
        if (youtubeVideoId != null) {
            youtubePlayer?.seekTo((youtubeCurrentSecond + delta / 1000f).coerceAtLeast(0f))
        } else if (duration > 0L && (mediaMode != "live" || player.isCurrentMediaItemSeekable)) {
            player.seekTo((player.currentPosition + delta).coerceIn(0L, duration))
        }
    }

    fun adjustVolume(delta: Float) {
        volume = (volume + delta).coerceIn(0f, 1f)
        muted = false
        player.volume = volume
    }

    fun cycleAspectMode() {
        aspect = (aspect + 1) % 3
        prefs.edit().putInt("player_aspect_mode", aspect).apply()
    }

    fun toggleMute() {
        muted = !muted
        player.volume = if (muted) 0f else volume.coerceIn(0f, 1f)
    }

    LaunchedEffect(player) {
        HayTvRemoteActionBus.actions.collect { action ->
            when (action) {
                "volume_up" -> adjustVolume(.05f)
                "volume_down" -> adjustVolume(-.05f)
                "mute" -> toggleMute()
                "media_toggle" -> if (activePlayerIsPlaying()) pauseActivePlayer() else playActivePlayer()
                "media_play" -> playActivePlayer()
                "media_pause" -> pauseActivePlayer()
                "media_stop" -> { pauseActivePlayer(); if (youtubeVideoId == null) player.seekToDefaultPosition() else youtubePlayer?.seekTo(0f) }
                "media_rewind" -> seekBy(-30_000L)
                "media_fast_forward" -> seekBy(30_000L)
                "media_next" -> stepChannel(1)
                "media_previous" -> stepChannel(-1)
            }
            controlsVisible = true
        }
    }

    fun exitPlayerPlayback() {
        runCatching { player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems() }
        onBack()
    }

    fun handlePlayerBack() {
        when {
            toolsDrawer -> toolsDrawer = false
            libraryDialog -> libraryDialog = false
            selectedSeries != null -> {
                selectedSeries = null
                channels = allEntries.filter { it.kind == "series" }
                channelIndex = 0
                category = "Tümü"
                player.pause()
                controlsVisible = true
            }
            controlsVisible -> controlsVisible = false
            else -> {
                // Sayfadan tamamen çıkarken yayın arka planda yaşamaya devam etmesin.
                exitPlayerPlayback()
            }
        }
    }

    LaunchedEffect(Unit) {
        clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        while (true) {
            clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            position = if (youtubeVideoId != null) (youtubeCurrentSecond * 1000f).toLong() else player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            isPlaying = activePlayerIsPlaying()
            delay(500L)
        }
    }
    LaunchedEffect(initialStreamUrl, initialEntry?.id, initialEntry?.sourceId, initialEntry?.streamUrl) {
        if (initialEntry != null && initialCatalog != null && initialSources != null) {
            sources = initialSources
            allEntries = (initialCatalog + initialEntry).distinctBy { it.sourceId + "|" + it.id }
            activeSourceId = initialEntry.sourceId
            programs = initialPrograms.orEmpty()
            sourceCenterVisible = false
            sourceError = ""
            playbackError = ""
            openEntry(initialEntry)
            loading = false
            return@LaunchedEffect
        }
        val savedSources = IptvVault.load(context)
        val allSources = (HAYALOS_BUILTIN_IPTV_SOURCES + savedSources).distinctBy { it.id }
        val loadableSources = allSources.filterNot { it.type == "radio-browser" }
        sources = allSources
        val requestedSourceId = pendingHomeOpen?.first
        val preferredSource = loadableSources.firstOrNull { it.id == requestedSourceId }
            ?: loadableSources.firstOrNull()
        // Harici uygulamadan paylaşılan video varsa IPTV kataloglarını bekletme;
        // doğrudan paylaşılan bağlantıyı aç ve kullanıcı isterse kaynaklara sonra döner.
        if (initialStreamUrl.isBlank() && loadableSources.isNotEmpty()) {
            // Cache-first: render the last encrypted catalog immediately; network refresh below
            // continues independently while the already-known channels remain usable.
            val cachedSourceResults = loadableSources.mapNotNull { source ->
                IptvVault.loadCatalogCache(context, source.id).takeIf { it.isNotEmpty() }
                    ?.let { source to it.map { entry -> entry.copy(sourceId = source.id) } }
            }
            if (cachedSourceResults.isNotEmpty()) {
                allEntries = cachedSourceResults.flatMap { it.second }
                    .distinctBy { it.sourceId + "|" + it.id }
                val cachedActiveSource = cachedSourceResults.firstOrNull { it.first.id == preferredSource?.id }
                    ?: cachedSourceResults.first()
                activeSourceId = cachedActiveSource.first.id
                val cachedRequested = pendingHomeOpen?.takeIf { it.first == cachedActiveSource.first.id }?.second
                    ?.let { id -> allEntries.firstOrNull { it.sourceId == cachedActiveSource.first.id && it.id == id } }
                if (cachedRequested != null) openEntry(cachedRequested)
                else setMediaMode(when {
                    allEntries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                    allEntries.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                    allEntries.any { it.kind == "movie" } -> "movie"
                    else -> "series"
                })
                loading = false
            } else loading = true
            val sourceResults = coroutineScope {
                loadableSources.map { source ->
                    async(Dispatchers.IO) {
                        source to runCatching {
                            val entries = loadHayTvEntries(context, source)
                                .map { it.copy(sourceId = source.id) }
                            require(entries.isNotEmpty()) { "Kaynak boş içerik döndürdü." }
                            entries
                        }
                    }
                }.awaitAll()
            }
            val successfulSources = sourceResults.filter { it.second.isSuccess }.map { it.first }
            sourceResults.forEach { (source, result) ->
                result.getOrNull()?.let {
                    IptvHomeContentRepository.save(context, source, it)
                    IptvVault.saveCatalogCache(context, source.id, it)
                }
            }
            val failures = sourceResults.filter { it.second.isFailure }.map { (source, result) ->
                source.name + ": " + (result.exceptionOrNull()?.message ?: "Yüklenemedi.")
            }
            allEntries = sourceResults.flatMap { it.second.getOrDefault(emptyList()) }
                .distinctBy { it.sourceId + "|" + it.id }
            val activeSource = successfulSources.firstOrNull { it.id == preferredSource?.id }
                ?: successfulSources.firstOrNull()
            if (activeSource != null) {
                activeSourceId = activeSource.id
                programs = runCatching { loadHayTvEpg(activeSource) }.getOrDefault(emptyList())
                val requestedItemId = pendingHomeOpen?.takeIf { it.first == activeSource.id }?.second
                val requestedEntry = allEntries.firstOrNull {
                    it.sourceId == activeSource.id && it.id == requestedItemId
                }
                val lastEntry = recentEntryKeys.firstOrNull()?.let { key ->
                    val sourceKey = key.substringBefore("|")
                    val entryKey = key.substringAfter("|", "")
                    allEntries.firstOrNull { it.sourceId == sourceKey && it.id == entryKey }
                }
                val initialMode = when {
                    allEntries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                    allEntries.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                    allEntries.any { it.kind == "movie" } -> "movie"
                    else -> "series"
                }
                val radioSourceId = allSources.firstOrNull { it.type == "radio-browser" }?.id
                if (pendingHomeOpen?.first == radioSourceId) {
                    setMediaMode("radio")
                    category = "Favori Radyo"
                } else if (requestedEntry != null) openEntry(requestedEntry)
                else if (startWithFavorites && initialMode == "live" && allEntries.any { it.kind == "live" && IptvVault.isFavorite(favorites, it.id, it.sourceId) }) {
                    setMediaMode("live")
                } else if (lastEntry != null) {
                    setMediaMode(when (lastEntry.kind) { "movie" -> "movie"; "series", "episode" -> "series"; else -> initialMode })
                } else setMediaMode(initialMode)
                if (failures.isNotEmpty()) sourceError = failures.joinToString("\n")
            } else if (failures.isNotEmpty()) {
                sourceError = failures.joinToString("\n")
            }
            loading = false
        } else {
            if (pendingHomeOpen != null) {
                sourceError = "İstenen içerik için kayıtlı kaynak bulunamadı. Önce kaynağı ekleyin."
            }
            if (initialStreamUrl.isBlank() && allEntries.isEmpty() && !prefs.getBoolean("source_center_welcome_shown", false)) {
                sourceCenterVisible = true
                prefs.edit().putBoolean("source_center_welcome_shown", true).apply()
            }
        }
        if (initialStreamUrl.startsWith("https://", true) || initialStreamUrl.startsWith("http://", true) || initialStreamUrl.startsWith("content://", true)) {
            val directSharedUrl = if (
                initialStreamUrl.startsWith("http://", true) || initialStreamUrl.startsWith("https://", true)
            ) {
                withContext(Dispatchers.IO) { HayCastMediaResolver.resolve(initialStreamUrl) }
            } else initialStreamUrl
            if (directSharedUrl.isNullOrBlank()) {
                val message = "Bu sayfada açık bir video veya ses akışı bulunamadı. DRM korumalı, oturum gerektiren ya da yalnızca uygulama içinde çalışan içerikler desteklenmez."
                sourceError = message
                playbackError = message
                channels = emptyList()
                channelIndex = 0
                allEntries = allEntries.filterNot { it.sourceId == "external-share" }
                sourceCenterVisible = true
                loading = false
                controlsVisible = true
                return@LaunchedEffect
            }
            val externalEntry = IptvEntry(
                id = "shared-" + directSharedUrl.hashCode().toUInt().toString(16),
                name = android.net.Uri.parse(directSharedUrl).lastPathSegment
                    ?.substringBefore('?')?.take(72)?.ifBlank { "Paylaşılan video" } ?: "Paylaşılan video",
                streamUrl = directSharedUrl,
                group = "Paylaşılan bağlantılar",
                kind = "movie",
                sourceId = "external-share"
            )
            allEntries = allEntries.filterNot { it.sourceId == "external-share" } + externalEntry
            activeSourceId = "external-share"
            programs = emptyList()
            selectedSeries = null
            channels = listOf(externalEntry)
            channelIndex = 0
            mediaMode = "movie"
            category = "Tümü"
            sourceCenterVisible = false
            sourceError = ""
            playbackError = ""
            controlsVisible = true
        }
    }
    LaunchedEffect(currentChannel?.id, currentChannel?.streamUrl, currentChannel?.sourceId) {
        val item = currentChannel ?: return@LaunchedEffect
        reconnectAttempts = 0
        val stream = item.streamUrl
        if (stream.isBlank()) {
            player.pause()
            youtubePlayer = null
            youtubeIsPlaying = false
            return@LaunchedEffect
        }
        if (extractYouTubeVideoId(stream) != null) {
            player.pause()
            player.clearMediaItems()
            youtubePlaybackError = ""
            youtubeCurrentSecond = 0f
            return@LaunchedEffect
        }
        youtubePlayer = null
        youtubeIsPlaying = false
        if (hayIsImageStream(context, stream)) {
            player.pause()
            playbackError = ""
            return@LaunchedEffect
        }
        playbackError = ""
        position = 0L
        duration = 0L
        val source = sources.firstOrNull { it.id == item.sourceId }
        val requestHeaders = linkedMapOf<String, String>()
        val referer = source?.referer.orEmpty()
        if (referer.isNotBlank()) requestHeaders["Referer"] = referer
        source?.customHeaders?.lineSequence()?.forEach { line ->
            val separator = line.indexOf(':')
            if (separator > 0) {
                val headerName = line.substring(0, separator).trim()
                val headerValue = line.substring(separator + 1).trim()
                if (headerName.matches(Regex("[A-Za-z0-9-]{1,64}")) && headerValue.length <= 4096 &&
                    headerValue.none { it == 13.toChar() || it == 10.toChar() }) {
                    requestHeaders[headerName] = headerValue
                }
            }
        }
        httpDataSourceFactory.setUserAgent(
            source?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS/4.4.0 (Android TV)"
        )
        httpDataSourceFactory.setDefaultRequestProperties(requestHeaders)
        val lowerStream = stream.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val explicitStreamMime = when {
            lowerStream.endsWith(".m3u8") -> androidx.media3.common.MimeTypes.APPLICATION_M3U8
            lowerStream.endsWith(".mpd") -> androidx.media3.common.MimeTypes.APPLICATION_MPD
            else -> null
        }
        val sharedMimeType = when {
            stream.startsWith("content://", true) -> {
                val contentMime = context.contentResolver.getType(android.net.Uri.parse(stream))
                    .orEmpty().substringBefore(';').trim().lowercase(Locale.ROOT)
                when (contentMime) {
                    "application/vnd.apple.mpegurl", "application/x-mpegurl" -> androidx.media3.common.MimeTypes.APPLICATION_M3U8
                    "application/dash+xml" -> androidx.media3.common.MimeTypes.APPLICATION_MPD
                    else -> contentMime.takeIf { it.startsWith("audio/") || it.startsWith("video/") }
                }
            }
            explicitStreamMime != null -> explicitStreamMime
            lowerStream.substringAfterLast('.', "").isBlank() &&
                (stream.startsWith("http://", true) || stream.startsWith("https://", true)) ->
                withContext(Dispatchers.IO) { detectIptvStreamMimeType(stream, source) }
            else -> null
        }
        val mediaItem = MediaItem.Builder().setUri(stream).apply {
            sharedMimeType?.let { setMimeType(it) }
        }.build()
        player.setMediaItem(mediaItem)
        player.prepare()
        if (item.kind != "live") {
            val resumeAt = prefs.getLong("resume_${item.sourceId}_${item.id}", 0L)
            if (resumeAt > 15_000L) player.seekTo(resumeAt)
        }
        player.setPlaybackSpeed(playbackSpeed)
        player.playWhenReady = true
    }
    LaunchedEffect(currentChannel?.id) {
        lastResumeSavedBucket = -1L
    }
    LaunchedEffect(currentChannel?.id, position, mediaMode) {
        val item = currentChannel ?: return@LaunchedEffect
        val bucket = position / 5_000L
        if (item.kind != "live" && position > 0L && duration > 0L && bucket != lastResumeSavedBucket) {
            if (position >= duration - 30_000L) {
                prefs.edit().remove("resume_${item.sourceId}_${item.id}").apply()
            } else {
                prefs.edit().putLong("resume_${item.sourceId}_${item.id}", position).apply()
            }
            lastResumeSavedBucket = bucket
        }
    }

    // Menü modu kullanıcı tarafından OK/Back ile kapatılır; odak gezinirken otomatik kapanmaz.
    val onEpisodeEnded = rememberUpdatedState {
        if (currentChannel?.kind == "episode") stepChannel(1)
    }
    fun movePlayerFocus(direction: FocusDirection): Boolean {
        val moved = runCatching { focusManager.moveFocus(direction) }.getOrDefault(false)
        if (moved) return true
        // Sınırda kalındığında odak çekmeceden/oynatıcıdan dışarı kaçmasın.
        when {
            toolsDrawer -> runCatching { toolsFirstFocusRequester.requestFocus() }
            libraryDialog -> runCatching { libraryFirstFocusRequester.requestFocus() }
            sourceListDialog -> runCatching { sourceListFocusRequester.requestFocus() }
            sourceDialog -> runCatching { sourceFormFocusRequester.requestFocus() }
            direction == FocusDirection.Up || direction == FocusDirection.Down -> {
                if (shownChannels.isNotEmpty()) {
                    moveBrowseChannel(if (direction == FocusDirection.Up) -1 else 1)
                    runCatching { channelEntryFocusRequester.requestFocus() }
                }
            }
            direction == FocusDirection.Left || direction == FocusDirection.Right -> {
                if (shownChannels.isNotEmpty()) {
                    moveBrowseChannel(if (direction == FocusDirection.Left) -1 else 1)
                    runCatching { channelEntryFocusRequester.requestFocus() }
                } else if (mediaMode != "live" && mediaMode != "radio") {
                    seekBy(if (direction == FocusDirection.Left) -10_000L else 10_000L)
                }
            }
        }
        return true
    }


    LaunchedEffect(Unit) {
        HayTvPhoneRemote.commands.collect { action ->
            when (action) {
                "home" -> onBack()
                "apps" -> onOpenApps?.invoke() ?: onBack()
                "up" -> if (controlsVisible) movePlayerFocus(FocusDirection.Up) else if (mediaMode == "live" || mediaMode == "radio") stepChannel(-1) else adjustVolume(.05f)
                "down" -> if (controlsVisible) movePlayerFocus(FocusDirection.Down) else if (mediaMode == "live" || mediaMode == "radio") stepChannel(1) else adjustVolume(-.05f)
                "left" -> if (controlsVisible) movePlayerFocus(FocusDirection.Left) else seekBy(-10_000L)
                "right" -> if (controlsVisible) movePlayerFocus(FocusDirection.Right) else seekBy(10_000L)
                "ok", "select", "a" -> {
                    if (controlsVisible) {
                        val target = shownChannels.getOrNull(browseChannelIndex)
                        if (target != null && (target.id != currentChannel?.id || target.sourceId != currentChannel?.sourceId)) selectChannel(shownChannels.indexOf(target))
                        else controlsVisible = false
                    } else controlsVisible = true
                }
                "back", "b" -> handlePlayerBack()
                "menu", "start" -> { controlsVisible = true; quickMenuDialog = true }
                "vol_up" -> adjustVolume(.05f)
                "vol_down" -> adjustVolume(-.05f)
                "play_pause" -> if (activePlayerIsPlaying()) pauseActivePlayer() else playActivePlayer()
                "prev" -> stepChannel(-1)
                "next" -> stepChannel(1)
                "channel_prev" -> if (mediaMode == "live" || mediaMode == "radio") stepChannel(-1)
                "channel_next" -> if (mediaMode == "live" || mediaMode == "radio") stepChannel(1)
                "item_prev" -> if (mediaMode != "live" && mediaMode != "radio") stepChannel(-1)
                "item_next" -> if (mediaMode != "live" && mediaMode != "radio") stepChannel(1)
                "seek_back" -> seekBy(-10_000L)
                "seek_forward" -> seekBy(10_000L)
                "mute" -> toggleMute()
                "exit" -> exitPlayerPlayback()
                "info" -> { controlsVisible = true; infoDialog = true }
                "favorite_toggle" -> currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) }
                "stop" -> { player.pause(); player.seekToDefaultPosition() }
                "page_next" -> stepChannelPage(1)
                "page_prev" -> stepChannelPage(-1)
                "subtitle_toggle" -> {
                    val subtitleGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    val subtitleEnabled = subtitleGroups.any { group -> (0 until group.length).any { group.isTrackSelected(it) } }
                    if (subtitleEnabled) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        android.widget.Toast.makeText(context, "Altyazı kapatıldı", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val choice = subtitleGroups.firstNotNullOfOrNull { group ->
                            (0 until group.length).firstOrNull { group.isTrackSupported(it) }?.let { group to it }
                        }
                        if (choice != null) {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .addOverride(TrackSelectionOverride(choice.first.mediaTrackGroup, listOf(choice.second)))
                                .build()
                            android.widget.Toast.makeText(context, "Altyazı açıldı", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
                                .onFailure { playbackError = it.message ?: "Bu yayında altyazı bulunamadı." }
                        }
                    }
                }
                "audio_track" -> openTrackPicker(C.TRACK_TYPE_AUDIO, "Ses dili")
                "sleep_timer" -> { sleepTimerMinutes = when (sleepTimerMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; 60 -> 90; 90 -> 120; else -> 0 }; android.widget.Toast.makeText(context, if (sleepTimerMinutes == 0) "Uyku zamanlayıcısı kapatıldı" else "Uyku zamanlayıcısı: $sleepTimerMinutes dakika", android.widget.Toast.LENGTH_SHORT).show() }
                "color_red" -> { controlsVisible = true; sourceListDialog = true }
                "color_green" -> { controlsVisible = true; epgDialog = true }
                "color_yellow" -> { controlsVisible = true; searchDialog = true }
                "color_blue" -> { controlsVisible = true; settingsDialog = true }
                "aspect" -> cycleAspectMode()
                "speed" -> {
                    playbackSpeed = when (playbackSpeed) { .5f -> .75f; .75f -> 1f; 1f -> 1.25f; 1.25f -> 1.5f; 1.5f -> 2f; 2f -> .5f; else -> 1f }
                    player.setPlaybackSpeed(playbackSpeed)
                    android.widget.Toast.makeText(context, "Oynatma hızı: ${playbackSpeed}x", android.widget.Toast.LENGTH_SHORT).show()
                }
                "quality" -> openTrackPicker(C.TRACK_TYPE_VIDEO, "Görüntü kalitesi")
                "lock_controls" -> { playerControlsLocked = !playerControlsLocked; android.widget.Toast.makeText(context, if (playerControlsLocked) "Oynatıcı kontrolleri kilitlendi" else "Oynatıcı kontrolleri açıldı", android.widget.Toast.LENGTH_SHORT).show() }
                "epg" -> epgDialog = true
                "pip" -> {
                    if (android.os.Build.VERSION.SDK_INT >= 26 && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                        controlsVisible = false
                        runCatching {
                            (context as? Activity)?.enterPictureInPictureMode(
                                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
                            )
                        }.onFailure { playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." }
                    } else playbackError = "Mini oynatıcı bu cihazda desteklenmiyor."
                }
                "sources" -> sourceListDialog = true
                "tools" -> { controlsVisible = true; toolsDrawer = !toolsDrawer; libraryDialog = false }
                "library" -> { controlsVisible = true; libraryDialog = !libraryDialog; toolsDrawer = false }
                "settings" -> settingsDialog = true
                "search" -> searchDialog = true
                "quick_settings" -> { controlsVisible = true; quickMenuDialog = true }
            }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.contentRequests.collect { key ->
            remotePendingEntryKey = key
        }
    }
    LaunchedEffect(allEntries, remotePendingEntryKey) {
        if (remotePendingEntryKey.isNotBlank()) {
            val sourceId = remotePendingEntryKey.substringBefore("|")
            val entryId = remotePendingEntryKey.substringAfter("|", "")
            val entry = allEntries.firstOrNull { it.sourceId == sourceId && it.id == entryId }
            if (entry != null) {
                remotePendingEntry = entry
                remotePendingEntryKey = ""
            }
        }
    }
    DisposableEffect(Unit) { onDispose { HayTvPhoneRemote.updatePlayerStatus("", "", "", false) } }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val itemKey = currentChannelIdForRetry.value
                val resumePosition = player.currentPosition.coerceAtLeast(0L)
                if (IptvPreferences.autoReconnect(context) && reconnectAttempts < 3 && itemKey != null) {
                    reconnectAttempts += 1
                    val attempt = reconnectAttempts
                    playbackError = "Yayın bağlantısı koptu. Yeniden bağlanılıyor ($attempt/3)…"
                    reconnectJob?.cancel()
                    reconnectJob = scope.launch {
                        delay(attempt * 1_500L)
                        // Kanal veya yayın adresi değiştiyse eski bağlantı denemesini uygulama.
                        if (currentChannelIdForRetry.value == itemKey) {
                            if (player.isCurrentMediaItemSeekable) player.seekTo(resumePosition)
                            player.prepare()
                            player.playWhenReady = true
                        }
                        reconnectJob = null
                    }
                } else {
                    playbackError = error.message ?: "Yayın oynatılamadı. Kaynak adresini kontrol edin."
                }
            }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val entry = currentChannelForTracks.value ?: return
                fun languageLabel(format: androidx.media3.common.Format, index: Int, typeLabel: String): String {
                    val raw = format.language?.takeIf { it.isNotBlank() && !it.equals("und", true) }
                    val language = raw?.let { Locale.forLanguageTag(it).getDisplayName(Locale("tr", "TR")) }
                        ?.takeIf { it.isNotBlank() && !it.equals("und", true) }
                    return language ?: format.label?.takeIf { it.isNotBlank() } ?: "$typeLabel ${index + 1}"
                }
                val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.flatMap { group ->
                    (0 until group.length).filter { group.isTrackSupported(it) }
                        .map { index -> languageLabel(group.getTrackFormat(index), index, "Ses") }
                }.distinct()
                val subtitles = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }.flatMap { group ->
                    (0 until group.length).filter { group.isTrackSupported(it) }
                        .map { index -> languageLabel(group.getTrackFormat(index), index, "Altyazı") }
                }.distinct()
                HayTvStreamLanguageCache.save(context, entry.sourceId, entry.id, audio, subtitles)
            }
            override fun onMetadata(metadata: Metadata) {
                for (index in 0 until metadata.length()) {
                    val icy = metadata.get(index) as? IcyInfo ?: continue
                    val title = icy.title?.trim().orEmpty()
                    if (title.isNotBlank() && (mediaMode == "radio" || currentChannel?.let(::hayIsRadioEntry) == true)) {
                        radioNowPlaying = title
                        break
                    }
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    reconnectAttempts = 0
                    playbackError = ""
                }
                if (playbackState == Player.STATE_ENDED) onEpisodeEnded.value.invoke()
            }
        }
        player.addListener(listener)
        onDispose { reconnectJob?.cancel(); player.removeListener(listener); player.release() }
    }
    LaunchedEffect(sleepTimerMinutes) {
        val minutes = sleepTimerMinutes
        if (minutes > 0) {
            delay(minutes * 60_000L)
            player.pause()
            sleepTimerMinutes = 0
        }
    }
    LaunchedEffect(controlsVisible) {
        if (!controlsVisible) {
            kotlinx.coroutines.yield()
            runCatching { playerRootFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(controlsVisible, browseChannelIndex, shownChannels.size, channelRailVertical, toolsDrawer, libraryDialog) {
        if (controlsVisible && !toolsDrawer && !libraryDialog && shownChannels.isNotEmpty()) {
            kotlinx.coroutines.yield()
            runCatching { channelEntryFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(toolsDrawer) {
        if (toolsDrawer) { kotlinx.coroutines.yield(); runCatching { toolsFirstFocusRequester.requestFocus() } }
    }
    LaunchedEffect(libraryDialog) {
        if (libraryDialog) {
            receivedMediaFiles = HayTvPhoneRemote.receivedMediaFiles()
            kotlinx.coroutines.yield()
            runCatching { libraryFirstFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(sourceListDialog) {
        if (sourceListDialog) { kotlinx.coroutines.yield(); runCatching { sourceListFocusRequester.requestFocus() } }
    }
    LaunchedEffect(sourceDialog) {
        if (sourceDialog) { kotlinx.coroutines.yield(); runCatching { sourceFormFocusRequester.requestFocus() } }
    }

    // Çekmece kapandığında odak kaybolmasın; her modal kendi ilk kontrolüne,
    // kapanınca oynatıcıdaki son güvenli hedefe geri dönsün.
    LaunchedEffect(
        toolsDrawer, libraryDialog, sourceListDialog, sourceDialog, searchDialog,
        epgDialog, settingsDialog, quickMenuDialog, multiViewDialog, controlsVisible
    ) {
        val modalOpen = toolsDrawer || libraryDialog || sourceListDialog || sourceDialog ||
            searchDialog || epgDialog || settingsDialog || quickMenuDialog || multiViewDialog
        if (!modalOpen) {
            kotlinx.coroutines.yield()
            if (controlsVisible && shownChannels.isNotEmpty()) {
                runCatching { channelEntryFocusRequester.requestFocus() }
            } else {
                runCatching { playerRootFocusRequester.requestFocus() }
            }
        }
    }


    BackHandler(onBack = ::handlePlayerBack)

    var playerClockText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            playerClockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(30_000L)
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black)
            .focusRequester(playerRootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val pressedKeyCode = event.nativeKeyEvent.keyCode
                if (event.type == KeyEventType.KeyUp && pressedKeyCode == capturedRemoteKeyCode) {
                    capturedRemoteKeyCode = -1
                    HayTvRemoteActionBus.capturingKey = false
                    return@onPreviewKeyEvent true
                }
                if (event.type == KeyEventType.KeyDown && pressedKeyCode == capturedRemoteKeyCode) {
                    return@onPreviewKeyEvent true
                }
                val captureAction = keyCaptureAction
                if (event.type == KeyEventType.KeyDown && captureAction != null) {
                    val reservedCodes = setOf(
                        android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                        android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_HOME,
                        android.view.KeyEvent.KEYCODE_POWER, android.view.KeyEvent.KEYCODE_VOLUME_UP,
                        android.view.KeyEvent.KEYCODE_VOLUME_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_MUTE,
                        android.view.KeyEvent.KEYCODE_MENU, android.view.KeyEvent.KEYCODE_APP_SWITCH,
                        android.view.KeyEvent.KEYCODE_TV_POWER, android.view.KeyEvent.KEYCODE_SLEEP
                    )
                    if (pressedKeyCode <= 0 || pressedKeyCode in reservedCodes) {
                        playbackError = "Yön, geri, ana ekran, ses ve güç tuşları sistem gezinmesi için korunur. Başka bir tuş deneyin."
                        return@onPreviewKeyEvent true
                    }
                    capturedRemoteKeyCode = pressedKeyCode
                    remoteKeyMappings = remoteKeyMappings.filterValues { it != pressedKeyCode } + (captureAction to pressedKeyCode)
                    prefs.edit().putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
                    keyCaptureAction = null
                    return@onPreviewKeyEvent true
                }
                val unlockKeyCode = remoteKeyMappings["lock_controls"]
                if (playerControlsLocked &&
                    pressedKeyCode !in setOf(
                        android.view.KeyEvent.KEYCODE_MENU,
                        android.view.KeyEvent.KEYCODE_BACK,
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_BUTTON_A
                    ) &&
                    !(event.type == KeyEventType.KeyDown && unlockKeyCode == pressedKeyCode)
                ) return@onPreviewKeyEvent true
                if (event.type == KeyEventType.KeyUp && pressedKeyCode in remoteLongOnlyKeys) {
                    when (pressedKeyCode) {
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> if (activePlayerIsPlaying()) pauseActivePlayer() else playActivePlayer()
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> playActivePlayer()
                        android.view.KeyEvent.KEYCODE_MEDIA_PAUSE, android.view.KeyEvent.KEYCODE_MEDIA_STOP -> pauseActivePlayer()
                        android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> seekBy(-30_000L)
                        android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> seekBy(30_000L)
                        android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> stepChannel(1)
                        android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> stepChannel(-1)
                        android.view.KeyEvent.KEYCODE_CHANNEL_UP -> if (controlsVisible) moveBrowseChannel(-1) else stepChannel(-1)
                        android.view.KeyEvent.KEYCODE_CHANNEL_DOWN -> if (controlsVisible) moveBrowseChannel(1) else stepChannel(1)
                        android.view.KeyEvent.KEYCODE_INFO -> {
                            controlsVisible = true
                            toolsDrawer = !toolsDrawer
                            libraryDialog = false
                        }
                    }
                    controlsVisible = true
                    return@onPreviewKeyEvent true
                }
                if (event.type == KeyEventType.KeyDown && pressedKeyCode in remoteLongOnlyKeys &&
                    pressedKeyCode !in setOf(
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_BUTTON_A
                    )
                ) return@onPreviewKeyEvent true
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val mappedAction = remoteKeyMappings.entries.firstOrNull { it.value == pressedKeyCode }?.key
                if (mappedAction != null) {
                    when (mappedAction) {
                        "play_pause" -> if (player.isPlaying) player.pause() else player.play()
                        "controls" -> {
                            controlsVisible = !controlsVisible
                            if (controlsVisible) browseChannelIndex = selectedChannelPosition
                        }
                        "channel_prev" -> stepChannel(-1)
                        "channel_next" -> stepChannel(1)
                        "volume_up" -> adjustVolume(.05f)
                        "volume_down" -> adjustVolume(-.05f)
                        "seek_back" -> seekBy(-10_000L)
                        "seek_forward" -> seekBy(10_000L)
                        "tools" -> { controlsVisible = true; toolsDrawer = !toolsDrawer; libraryDialog = false }
                        "library" -> { controlsVisible = true; libraryDialog = !libraryDialog; toolsDrawer = false }
                        "mini_player" -> {
                            if (android.os.Build.VERSION.SDK_INT >= 26 && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                                controlsVisible = false
                                runCatching { (context as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
                                    .onFailure { playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." }
                            }
                        }
                        "back" -> handlePlayerBack()
                    }
                    return@onPreviewKeyEvent true
                }
                val repeatStep = 1 + (event.nativeKeyEvent.repeatCount / 3).coerceIn(0, 6)
                when (event.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_MENU,
                    android.view.KeyEvent.KEYCODE_INFO -> {
                        controlsVisible = true
                        toolsDrawer = !toolsDrawer
                        libraryDialog = false
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_CHANNEL_UP -> {
                        if (controlsVisible) moveBrowseChannel(-repeatStep) else stepChannel(-repeatStep)
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        if (controlsVisible) moveBrowseChannel(repeatStep) else stepChannel(repeatStep)
                        return@onPreviewKeyEvent true
                    }
                }
                when (event.key) {
                    Key.DirectionUp -> {
                        if (controlsVisible) movePlayerFocus(FocusDirection.Up)
                        else { stepChannel(-repeatStep); true }
                    }
                    Key.DirectionDown -> {
                        if (controlsVisible) movePlayerFocus(FocusDirection.Down)
                        else { stepChannel(repeatStep); true }
                    }
                    Key.DirectionLeft -> {
                        if (controlsVisible) movePlayerFocus(FocusDirection.Left)
                        else if ((mediaMode == "live" || mediaMode == "radio") && player.isCurrentMediaItemSeekable) {
                            seekBy(-10_000L * repeatStep); true
                        } else if (mediaMode == "live" || mediaMode == "radio") true
                        else { seekBy(-10_000L * repeatStep); true }
                    }
                    Key.DirectionRight -> {
                        if (controlsVisible) movePlayerFocus(FocusDirection.Right)
                        else if ((mediaMode == "live" || mediaMode == "radio") && player.isCurrentMediaItemSeekable) {
                            seekBy(10_000L * repeatStep); true
                        } else if (mediaMode == "live" || mediaMode == "radio") true
                        else { seekBy(10_000L * repeatStep); true }
                    }
                    Key.Enter, Key.DirectionCenter -> {
                        if (!controlsVisible) {
                            controlsVisible = true
                            browseChannelIndex = selectedChannelPosition
                            true
                        } else false
                    }
                    Key.MediaNext -> { stepChannel(1); true }
                    Key.MediaPrevious -> { stepChannel(-1); true }
                    Key.MediaPlayPause -> { if (activePlayerIsPlaying()) pauseActivePlayer() else playActivePlayer(); true }
                    Key.MediaPlay -> { playActivePlayer(); true }
                    Key.MediaPause -> { pauseActivePlayer(); true }
                    Key.MediaFastForward -> { if (mediaMode != "live" && mediaMode != "radio") seekBy(30_000L); true }
                    Key.MediaRewind -> { if (mediaMode != "live" && mediaMode != "radio") seekBy(-30_000L); true }
                    Key.Back, Key.Escape -> {
                        when {
                            toolsDrawer -> toolsDrawer = false
                            libraryDialog -> libraryDialog = false
                            controlsVisible -> controlsVisible = false
                            else -> handlePlayerBack()
                        }
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(channelIndex, shownChannels, mediaMode, duration, controlsVisible, channelRailVertical) {
                var dragX = 0f
                var dragY = 0f
                var dragStartX = 0f
                var controlsWereVisible = controlsVisible
                detectDragGestures(
                    onDragStart = { start ->
                        dragX = 0f
                        dragY = 0f
                        dragStartX = start.x
                        controlsWereVisible = controlsVisible
                    },
                    onDrag = { change, amount ->
                        if (playerControlsLocked) return@detectDragGestures
                        val belongsToChannelRail = channelRailVertical && controlsWereVisible &&
                            dragStartX >= size.width * .76f
                        if (!belongsToChannelRail) {
                            dragX += amount.x
                            dragY += amount.y
                            change.consume()
                        }
                    },
                    onDragEnd = {
                        if (playerControlsLocked) return@detectDragGestures
                        val threshold = 45f
                        // Sağdaki açık kanal listesindeki dikey hareketleri ana oynatıcı
                        // yakalamaz; kaydırma listeye bırakılır.
                        val inChannelRail = channelRailVertical && controlsWereVisible &&
                            dragStartX >= size.width * .76f
                        if (inChannelRail && kotlin.math.abs(dragY) > kotlin.math.abs(dragX)) return@detectDragGestures
                        if (kotlin.math.max(kotlin.math.abs(dragX), kotlin.math.abs(dragY)) <= threshold) return@detectDragGestures
                        if (kotlin.math.abs(dragX) > kotlin.math.abs(dragY)) {
                            if (mediaMode == "live" || mediaMode == "radio") {
                                val steps = (kotlin.math.abs(dragX) / 110f).toInt().coerceAtLeast(1)
                                stepChannel(if (dragX > 0f) -steps else steps)
                            } else {
                                val ratio = (kotlin.math.abs(dragX) / size.width.coerceAtLeast(1)).coerceIn(.03f, .35f)
                                val jump = if (duration > 0L) (duration * ratio).toLong() else 10_000L
                                seekBy(if (dragX > 0f) -jump else jump)
                            }
                        } else if (!controlsWereVisible) {
                            val leftSide = dragStartX < size.width / 2f
                            if (leftSide) {
                                val activity = context as? Activity
                                activity?.window?.let { window ->
                                    val current = window.attributes.screenBrightness.takeIf { it >= 0f } ?: .5f
                                    val updated = (current - dragY / size.height.coerceAtLeast(1) * .8f).coerceIn(.05f, 1f)
                                    val attributes = window.attributes
                                    attributes.screenBrightness = updated
                                    window.attributes = attributes
                                }
                            } else {
                                adjustVolume(-dragY / size.height.coerceAtLeast(1) * 1.2f)
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        // Mouse hover reveals controls; touch-down is left for tap/drag recognition.
                        if (!playerControlsLocked && event.type == PointerEventType.Move) controlsVisible = true
                    }
                }
            }
            .pointerInput(mediaMode, duration, playerControlsLocked) {
                detectTapGestures(
                    onTap = { if (!playerControlsLocked) controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (!playerControlsLocked) {
                            val backward = offset.x < size.width / 2f
                            if (mediaMode != "live" && mediaMode != "radio") {
                                seekBy(if (backward) -10_000L else 10_000L)
                            } else if (player.isCurrentMediaItemSeekable) {
                                seekBy(if (backward) -10_000L else 10_000L)
                            }
                            controlsVisible = true
                        }
                    },
                    onLongPress = {
                        if (!playerControlsLocked) {
                            controlsVisible = true
                            quickMenuDialog = true
                        }
                    }
                )
            }
    ) {
        val playerMaxWidth = maxWidth
        val compactPortrait = maxHeight > maxWidth
        val uiScale = (minOf(maxWidth / 360.dp, maxHeight / 200.dp)).coerceIn(.55f, 1.15f)
        val wide = maxWidth >= 720.dp && !compactPortrait && maxWidth / maxHeight >= 1.35f
        val screenHeight = maxHeight
        val horizontal = maxWidth * 0.02f
        val topBarHeight = (maxHeight * 0.035f).coerceIn(25.dp, 34.dp) * uiScale
        val infoPanelWidth = if (compactPortrait) maxWidth * 0.94f else maxWidth * 0.39f
        val infoPanelHeight = (maxHeight * 0.078f).coerceIn(42.dp, 64.dp) * 1.25f * uiScale
        val compactLandscape = maxWidth > maxHeight && maxHeight < 600.dp
        val categoryHeight = (maxHeight * 0.052f).coerceIn(28.dp, 42.dp) * uiScale
        val bottomBarHeight = (maxHeight * 0.07f).coerceIn(38.dp, 64.dp) * uiScale
        val channelStripHeight = (maxHeight * 0.12f).coerceIn(62.dp, 94.dp) * uiScale
        val modeRowHeight = (maxHeight * 0.05f).coerceIn(28.dp, 46.dp) * uiScale
        val channelCardWidth = if (wide) ((maxWidth - horizontal * 2 - 60.dp) / 12f).coerceIn(56.dp, 92.dp) else (maxWidth * 0.064f).coerceIn(64.dp, 104.dp) * uiScale
        val channelLogoSize = (channelCardWidth * 0.49f).coerceIn(28.dp * uiScale, 48.dp * uiScale)
        val imageStream = currentChannel?.streamUrl?.let { hayIsImageStream(context, it) } == true

        // Live video is always the full-screen background, never a small embedded window.
        if (youtubeVideoId != null) {
            YouTubeStreamSurface(
                videoId = youtubeVideoId,
                autoPlay = IptvPreferences.autoPlay(context),
                onPlayerReady = { active -> youtubePlayer = active },
                onPlayerError = { message -> youtubePlaybackError = "YouTube oynatma hatası: $message" },
                onTap = { controlsVisible = !controlsVisible },
                onPlayingChanged = { playing -> youtubeIsPlaying = playing; isPlaying = playing },
                onCurrentSecond = { second -> youtubeCurrentSecond = second; position = (second * 1000f).toLong() }
            )
            if (youtubePlaybackError.isNotBlank()) {
                Text(
                    youtubePlaybackError,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopCenter).padding(14.dp)
                        .clip(RoundedCornerShape(9.dp)).background(Color(0xDD251C1C))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        } else {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    this.player = player
                    useController = false
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setKeepContentOnPlayerReset(true)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { view ->
                view.player = player
                view.resizeMode = when (aspect) {
                    1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                view.requestLayout()
                view.subtitleView?.apply {
                    setApplyEmbeddedStyles(false)
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleTextSize)
                    setStyle(CaptionStyleCompat(
                        subtitleTextColor,
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                        android.graphics.Color.BLACK,
                        null
                    ))
                }
            },
            modifier = Modifier.fillMaxSize().then(
                if (imageStream || (radioScreenOff && currentChannel?.let { hayIsRadioEntry(it) } == true)) Modifier.alpha(0f) else Modifier
            )
        )
        }
        if (imageStream) {
            AsyncImage(
                model = currentChannel?.streamUrl,
                contentDescription = currentChannel?.name ?: "Paylaşılan görsel",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x99060910), .20f to Color.Transparent,
            .58f to Color.Transparent, .76f to Color(0x55060910), 1f to Color(0xE6090B10)
        )))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0x30000000), .35f to Color.Transparent, .85f to Color.Transparent, 1f to Color(0x44000000)
        )))

        if (controlsVisible) {
        // Üst sol HayalOS markası; ortadaki EPG şeridiyle çakışmayan sabit başlık.
        Row(
            Modifier.align(Alignment.TopStart)
                .padding(start = horizontal, top = maxHeight * 0.035f)
                .height(topBarHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(if (wide) 25.dp else 17.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = HayPurpleBright,
                    modifier = Modifier.size(if (wide) 25.dp else 17.dp))
            }
            Spacer(Modifier.width(if (wide) 6.dp else 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Text("HAYALOS", color = Color.White,
                    fontSize = if (wide) 16.sp else 10.sp,
                    fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                Text("TV • FİLM • DİZİ", color = Color.White.copy(.78f),
                    fontSize = if (wide) 8.sp else 6.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
            }
        }

        // Saat alanı yerine hızlı erişim: kaynak ekleme ve EPG.
        Row(
            Modifier.align(Alignment.TopEnd)
                .padding(end = horizontal, top = maxHeight * 0.038f),
            horizontalArrangement = Arrangement.spacedBy(if (wide) 9.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerTopAction(Icons.Rounded.PlaylistAdd, "Kaynaklar", wide) {
                sourceCenterError = ""
                sourceCenterVisible = true
            }
            if (mediaMode == "live") {
                PlayerTopAction(Icons.Rounded.CalendarMonth, "EPG", wide) {
                    epgDialog = true
                }
            }
        }

        // TOP EPG STRIP — aligned between brand and clock, matching the reference.
        Box(
            Modifier.align(Alignment.TopCenter)
                .padding(top = maxHeight * 0.02f)
                .width(minOf(maxWidth * 0.46f, maxWidth - 190.dp))
                .height(topBarHeight * 1.25f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xD90B101B))
                .border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(18.dp))
                .padding(horizontal = if (wide) 12.dp else 6.dp, vertical = 4.dp)
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (wide) 10.dp else 6.dp)) {
                Box(Modifier.size(if (wide) 28.dp else 20.dp).clip(CircleShape)
                    .border(1.dp, Color(0xFFFFB72B), CircleShape)
                    .background(Color.White.copy(.05f)), contentAlignment = Alignment.Center) {
                    val logoUrl = currentChannel?.let(::hayChannelLogoUrl).orEmpty()
                    if (logoUrl.isNotBlank()) AsyncImage(model = logoUrl, contentDescription = currentChannel?.name,
                        contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(2.dp))
                    else Icon(Icons.Rounded.LiveTv, null, tint = Color(0xFFFFC247), modifier = Modifier.size(if (wide) 16.dp else 12.dp))
                }
                if (mediaMode == "live") {
                    val nowProgram = currentProgram ?: guideProgramItems.firstOrNull()
                    val nextProgram = guideProgramItems.firstOrNull { it.startMillis > System.currentTimeMillis() }
                        ?: guideProgramItems.getOrNull(1)
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                        Text("ŞİMDİ", color = HayPurpleBright, fontSize = if (wide) 8.sp else 6.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(nowProgram?.title ?: "Program bilgisi yok", color = Color.White,
                            fontSize = if (wide) 11.sp else 7.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight(.62f).background(Color.White.copy(.20f)))
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                        Text("SONRA", color = HayTextMuted, fontSize = if (wide) 8.sp else 6.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(nextProgram?.title ?: "Sonraki içerik yok", color = Color.White,
                            fontSize = if (wide) 11.sp else 7.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text("ŞİMDİ", color = HayPurpleBright, fontSize = if (wide) 8.sp else 6.sp, fontWeight = FontWeight.Bold)
                        Text(currentChannel?.name ?: "İçerik", color = Color.White,
                            fontSize = if (wide) 11.sp else 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Row(
            Modifier.align(Alignment.BottomCenter)
                .width(if (compactPortrait) maxWidth * 0.96f else maxWidth * 0.54f)
                .padding(bottom = bottomBarHeight + channelStripHeight + 56.dp)
                .height((modeRowHeight * 0.975f).coerceAtLeast(42.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xE609111D), Color(0xE60B111C), Color(0xE609111D))))
                .border(1.dp, Color.White.copy(.20f), RoundedCornerShape(16.dp))
                .padding(horizontal = 7.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaModePill("TV", Icons.Rounded.LiveTv, allEntries.count { it.kind == "live" && !hayIsRadioEntry(it) }, mediaMode == "live",
                allEntries.any { it.kind == "live" && !hayIsRadioEntry(it) }, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("live") }
            MediaModePill("DİZİ", Icons.Rounded.Theaters,
                allEntries.count { it.kind == "series" || it.kind == "episode" }, mediaMode == "series",
                allEntries.any { it.kind == "series" || it.kind == "episode" }, wide, 0.65f, Modifier.weight(1f)) {
                if (selectedSeries != null) {
                    channels = allEntries.filter { it.kind == "series" }
                    selectedSeries = null
                    channelIndex = 0
                    category = "Tümü"
                    player.pause()
                } else setMediaMode("series")
            }
            MediaModePill("FİLM", Icons.Rounded.Movie, allEntries.count { it.kind == "movie" }, mediaMode == "movie",
                allEntries.any { it.kind == "movie" }, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("movie") }
            MediaModePill("RADYO", Icons.Rounded.Radio, allEntries.count { it.kind == "live" && hayIsRadioEntry(it) }, mediaMode == "radio",
                allEntries.any { it.kind == "live" && hayIsRadioEntry(it) }, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("radio") }
            MediaModePill("FAVORİ TV", Icons.Rounded.Star,
                allEntries.count { it.kind == "live" && !hayIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) },
                mediaMode == "live" && category == "Favori TV",
                allEntries.any { it.kind == "live" && !hayIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) },
                wide, 0.65f, Modifier.weight(1f)) {
                setMediaMode("live")
                category = "Favori TV"
            }
            MediaModePill("FAVORİ RADYO", Icons.Rounded.Star,
                allEntries.count { it.kind == "live" && hayIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) },
                mediaMode == "radio" && category == "Favori Radyo",
                allEntries.any { it.kind == "live" && hayIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) },
                wide, 0.65f, Modifier.weight(1f)) {
                setMediaMode("radio")
                category = "Favori Radyo"
            }
        }

        // Kategori şeridi: TV/Film/Dizi modlarının hemen altında, kanal kartlarının hemen üstünde kalır.
        if (visibleCategoryItems.isNotEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .width(if (compactPortrait) maxWidth * 0.96f else maxWidth * 0.72f)
                    .padding(bottom = bottomBarHeight + channelStripHeight + 7.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xD90B101B))
                    .border(1.dp, Color.White.copy(.18f), RoundedCornerShape(14.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                visibleCategoryItems.forEach { item ->
                    val selected = category == item.title
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) item.accent.copy(alpha = .28f) else Color.White.copy(.055f))
                            .border(if (selected) 1.2.dp else .6.dp,
                                if (selected) item.accent else Color.White.copy(.14f), RoundedCornerShape(10.dp))
                            .clickable {
                                category = item.title
                                channelIndex = 0
                                browseChannelIndex = 0
                            }
                            .focusable()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(item.icon, null, tint = if (selected) item.accent else Color.White.copy(.78f),
                            modifier = Modifier.size(13.dp))
                        Text(item.title, color = if (selected) Color.White else Color.White.copy(.82f),
                            fontSize = if (wide) 10.sp else 8.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1)
                        Text(item.count.toString(), color = if (selected) item.accent else HayTextMuted,
                            fontSize = if (wide) 8.sp else 7.sp, maxLines = 1)
                    }
                }
            }
        }

        // Channel rail supports the original horizontal layout and an optional compact vertical list.
        if (channelRailVertical) {
            LazyColumn(
                Modifier.align(Alignment.CenterEnd)
                    .padding(end = horizontal, top = if (compactLandscape) topBarHeight + 58.dp else screenHeight * 0.19f, bottom = bottomBarHeight + 8.dp)
                    .width(if (wide) 154.dp else 112.dp)
                    .heightIn(max = screenHeight * if (compactLandscape) 0.42f else 0.62f)
                    .focusRestorer().focusGroup()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD9090C14))
                    .border(1.dp, Color.White.copy(.16f), RoundedCornerShape(18.dp))
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                item(key = "channel-rail-up") {
                    IconButton(onClick = { stepChannel(-1) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowUp, "Önceki kanal", tint = Color.White)
                    }
                }
                itemsIndexed(visibleChannels, key = { _, item -> item.sourceId + "|" + item.id }) { visibleIndex, entry ->
                    val absoluteIndex = firstVisibleChannel + visibleIndex
                    val selected = absoluteIndex == browseChannelIndex
                    var remoteFocused by remember(entry.sourceId, entry.id) { mutableStateOf(false) }
                    val itemBringIntoView = remember(entry.sourceId, entry.id) { BringIntoViewRequester() }
                    Row(
                        Modifier.then(if (absoluteIndex == browseChannelIndex) Modifier.focusRequester(channelEntryFocusRequester) else Modifier)
                            .bringIntoViewRequester(itemBringIntoView)
                            .onFocusChanged { state ->
                                remoteFocused = state.isFocused
                                if (state.isFocused) {
                                    browseChannelIndex = absoluteIndex
                                    scope.launch { delay(60); runCatching { itemBringIntoView.bringIntoView() } }
                                }
                            }
                             .fillMaxWidth().height(if (wide) 30.dp else 27.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected || remoteFocused) Color(0xD9231239) else Color(0x99131822))
                            .border(if (remoteFocused) 2.dp else if (selected) 1.5.dp else .6.dp, if (remoteFocused) Color.White else if (selected) HayPurpleBright else Color.White.copy(.12f), RoundedCornerShape(10.dp))
                            .onFocusChanged { remoteFocused = it.isFocused; if (it.isFocused) browseChannelIndex = absoluteIndex }
                            .clickable { selectChannel(absoluteIndex) }.focusable().padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(if (wide) 15.dp else 14.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF302345)), contentAlignment = Alignment.Center) {
                            Text(entry.name.trim().take(1).uppercase(Locale("tr", "TR")), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            if (hayChannelLogoUrl(entry).isNotBlank()) AsyncImage(model = hayChannelLogoUrl(entry), contentDescription = entry.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            Text(entry.name, color = Color.White, fontSize = if (wide) 8.sp else 7.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${absoluteIndex + 1}",
                                color = HayPurpleBright, fontSize = 6.sp, maxLines = 1)
                        }
                        if (selected) Icon(Icons.Rounded.PlayArrow, null, tint = HayPurpleBright, modifier = Modifier.size(15.dp))
                    }
                }
                item(key = "channel-rail-down") {
                    IconButton(onClick = { stepChannel(1) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Sonraki kanal", tint = Color.White)
                    }
                }
            }
        } else {
            LazyRow(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(start = horizontal, end = horizontal, bottom = bottomBarHeight + 4.dp)
                    .height(channelStripHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xD90D1523), Color(0xC9080D16), Color(0xE6101724))))
                    .border(1.1.dp, Color.White.copy(.18f), RoundedCornerShape(18.dp))
                    .focusRestorer().focusGroup(),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (wide) 5.dp else 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(visibleChannels, key = { _, item -> item.sourceId + "|" + item.id }) { visibleIndex, entry ->
                    val absoluteIndex = firstVisibleChannel + visibleIndex
                    val selected = absoluteIndex == browseChannelIndex
                    var remoteFocused by remember(entry.sourceId, entry.id) { mutableStateOf(false) }
                    val itemBringIntoView = remember(entry.sourceId, entry.id) { BringIntoViewRequester() }
                    Column(
                        Modifier.then(if (absoluteIndex == browseChannelIndex) Modifier.focusRequester(channelEntryFocusRequester) else Modifier)
                            .bringIntoViewRequester(itemBringIntoView)
                            .onFocusChanged { state ->
                                remoteFocused = state.isFocused
                                if (state.isFocused) {
                                    browseChannelIndex = absoluteIndex
                                    scope.launch { delay(60); runCatching { itemBringIntoView.bringIntoView() } }
                                }
                            }
                            .width(channelCardWidth).fillMaxHeight().shadow(if (selected || remoteFocused) 8.dp else 0.dp, RoundedCornerShape(9.dp))
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (selected || remoteFocused)
                                Brush.linearGradient(listOf(Color(0xD9234F88), Color(0xE51C2945), Color(0xD90D1422)))
                            else Brush.linearGradient(listOf(Color(0xD91A1D2A), Color(0xC90A0C12))))
                            .border(if (remoteFocused) 2.dp else if (selected) 1.8.dp else 1.dp,
                                if (remoteFocused) Color.White else if (selected) Color(0xFF438EFF) else Color.White.copy(.17f),
                                RoundedCornerShape(15.dp))
                            .onFocusChanged { remoteFocused = it.isFocused; if (it.isFocused) browseChannelIndex = absoluteIndex }
                            .clickable { selectChannel(absoluteIndex) }.focusable().padding(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.size(channelLogoSize).clip(RoundedCornerShape(7.dp)).background(Color(0xFF302345)), contentAlignment = Alignment.Center) {
                            if (hayChannelLogoUrl(entry).isNotBlank()) AsyncImage(model = hayChannelLogoUrl(entry), contentDescription = entry.name, contentScale = if (entry.kind == "live") ContentScale.Fit else ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp)).padding(2.dp))
                            else Text(entry.name.trim().take(2).uppercase(Locale("tr", "TR")), color = Color.White, fontSize = if (wide) 13.sp else 10.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 1)
                        }
                        Text(entry.name, color = Color.White, fontSize = if (wide) 10.sp else 8.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)

                    }
                }
        }

        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = horizontal)
                .height(bottomBarHeight)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xE6090D17), Color(0xF5070A12), Color(0xF20B0D17))))
                .border(1.dp, Color.White.copy(.20f), RoundedCornerShape(18.dp))
                .shadow(14.dp, RoundedCornerShape(18.dp))
                .padding(horizontal = if (wide) 12.dp else 6.dp, vertical = 3.dp)
                ,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 2.dp else 1.dp)
        ) {
            PlayerTransportButton(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", wide, 40.dp, 30.dp, enabled = !playerControlsLocked) { if (activePlayerIsPlaying()) pauseActivePlayer() else playActivePlayer() }
            if (mediaMode != "live" && mediaMode != "radio") {
                PlayerTransportButton(Icons.Rounded.SkipPrevious, "Önceki bölüm / içerik", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(-1) }
                PlayerTransportButton(Icons.Rounded.Replay10, "10 saniye geri sar", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(-10_000L) }
            }
            if (mediaMode == "live" || mediaMode == "radio") {
                PlayerTransportButton(Icons.Rounded.SkipPrevious, "Önceki kanal", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(-1) }
                PlayerTransportButton(Icons.Rounded.Replay10, "10 saniye geri", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(-10_000L) }
                PlayerTransportButton(Icons.Rounded.Forward10, "10 saniye ileri", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(10_000L) }
                PlayerTransportButton(Icons.Rounded.SkipNext, "Sonraki kanal", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(1) }
                Box(Modifier.width(1.dp).height(24.dp).background(Color.White.copy(.20f)))
                PlayerMuteButton(muted, wide, ::toggleMute, enabled = !playerControlsLocked)
                Slider(
                    value = volume.coerceIn(0f, 1f),
                    onValueChange = { volume = it; muted = false; player.volume = it },
                    enabled = !playerControlsLocked,
                    modifier = Modifier.width(if (wide) 76.dp else 42.dp).height(24.dp),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = HayPurpleBright, inactiveTrackColor = Color.White.copy(.24f))
                )
                Spacer(Modifier.width(if (compactPortrait) 8.dp else 10.dp))
                PlayerBottomControls(
                    wide = wide, modifier = Modifier.weight(1f), speed = playbackSpeed,
                    aspectLabel = "Ekran: " + listOf("Sığdır", "Yakınlaştır", "Doldur")[aspect.coerceIn(0, 2)],
                    onPip = { if (android.os.Build.VERSION.SDK_INT >= 26 && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) { controlsVisible = false; runCatching { (context as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }.onFailure { playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." } } else playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." },
                    onEpg = { epgDialog = true },
                    onLibrary = { controlsVisible = true; libraryDialog = true },
                    onMultiView = {
                        val liveEntries = allEntries.filter { it.kind == "live" && !hayIsRadioEntry(it) && it.streamUrl.isNotBlank() }
                        if (liveEntries.size >= 2) {
                            resumeAfterMultiView = activePlayerIsPlaying()
                            player.pause()
                            multiViewDialog = true
                        } else playbackError = "Çoklu ekran için en az iki canlı kanal gerekli."
                    },
                    onFavorite = { currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) } },
                    onAspect = ::cycleAspectMode,
                    onSubtitles = { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() } },
                    onAudio = { openTrackPicker(C.TRACK_TYPE_AUDIO, "Ses dili") },
                    onSpeed = {
                        playbackSpeed = when (playbackSpeed) {
                            .5f -> .75f; .75f -> 1f; 1f -> 1.25f; 1.25f -> 1.5f
                            1.5f -> 2f; 2f -> .5f; else -> 1f
                        }
                        player.setPlaybackSpeed(playbackSpeed)
                    },
                    onQuality = { openTrackPicker(C.TRACK_TYPE_VIDEO, "Görüntü kalitesi") },
                    onInfo = { infoDialog = true },
                    locked = playerControlsLocked,
                    onLock = { playerControlsLocked = !playerControlsLocked },
                    onSettings = { controlsVisible = true; toolsDrawer = true; libraryDialog = false },
                    live = mediaMode == "live"
                )
            } else {
                Slider(
                    value = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                    onValueChange = { if (duration > 0L) player.seekTo((duration * it).toLong()) },
                    modifier = Modifier.width(if (wide) 180.dp else 90.dp).height(30.dp),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = HayPurpleBright, inactiveTrackColor = Color.White.copy(.28f))
                )
                Text(if (duration > 0L) "${timeLabel(position)} / ${timeLabel(duration)}" else "00:00 / --:--",
                    color = Color.White, fontSize = if (wide) 13.sp else 9.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.widthIn(min = if (wide) 95.dp else 48.dp), maxLines = 1)
                PlayerTransportButton(Icons.Rounded.Forward10, "10 saniye ileri sar", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(10_000L) }
                PlayerTransportButton(Icons.Rounded.SkipNext, "Sonraki bölüm / içerik", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(1) }
                Box(Modifier.width(1.dp).height(24.dp).background(Color.White.copy(.20f)))
                PlayerMuteButton(muted, wide, ::toggleMute, enabled = !playerControlsLocked)
                Slider(
                    value = volume.coerceIn(0f, 1f),
                    onValueChange = { volume = it; muted = false; player.volume = it },
                    enabled = !playerControlsLocked,
                    modifier = Modifier.width(if (wide) 76.dp else 42.dp).height(24.dp),
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = HayPurpleBright, inactiveTrackColor = Color.White.copy(.24f))
                )
                if (compactPortrait) Spacer(Modifier.width(12.dp)) else Spacer(Modifier.weight(1f))
                PlayerBottomControls(
                    wide = wide, modifier = Modifier.weight(1f), speed = playbackSpeed,
                    aspectLabel = "Ekran: " + listOf("Sığdır", "Yakınlaştır", "Doldur")[aspect.coerceIn(0, 2)],
                    onPip = { if (android.os.Build.VERSION.SDK_INT >= 26 && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) { controlsVisible = false; runCatching { (context as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }.onFailure { playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." } } else playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." },
                    onEpg = { epgDialog = true },
                    onLibrary = { controlsVisible = true; libraryDialog = true },
                    onMultiView = { },
                    onFavorite = { currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) } },
                    onAspect = { aspect = (aspect + 1) % 3 },
                    onSubtitles = { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() } },
                    onAudio = { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() } },
                    onSpeed = {
                        playbackSpeed = when (playbackSpeed) {
                            .5f -> .75f; .75f -> 1f; 1f -> 1.25f; 1.25f -> 1.5f
                            1.5f -> 2f; 2f -> .5f; else -> 1f
                        }
                        player.setPlaybackSpeed(playbackSpeed)
                    },
                    onQuality = {
                        runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).setShowDisableOption(false).build().show() }
                            .onFailure { playbackError = "Bu yayında ayrı görüntü kalitesi seçeneği bulunmuyor." }
                    },
                    onInfo = { infoDialog = true },
                    locked = playerControlsLocked,
                    onLock = { playerControlsLocked = !playerControlsLocked },
                    onSettings = { controlsVisible = true; toolsDrawer = true; libraryDialog = false },
                    live = false
                )
            }
        }
            }
        }

        if (sourceListDialog) AlertDialog(
            onDismissRequest = { sourceListDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Kaynak seç", color = Color.White) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sources.isEmpty()) Text("Henüz kayıtlı kaynak yok.", color = HayTextMuted)
                    if (loading) CircularProgressIndicator(color = HayPurple)
                    if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A))
                    sources.forEach { item ->
                        val isBuiltInSource = item.id.startsWith("hayalos-builtin-")
                        var sourceRowFocused by remember(item.id) { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            scope.launch {
                                loading = true; sourceError = ""
                                runCatching {
                                    val entries = loadHayTvEntries(context, item)
                                    IptvHomeContentRepository.save(context, item, entries)
                                    programs = runCatching { loadHayTvEpg(item) }.getOrDefault(emptyList())
                                    val loaded = entries.map { it.copy(sourceId = item.id) }
                                    require(loaded.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                        "Bu kaynakta TV, film veya dizi içeriği bulunamadı."
                                    }
                                    allEntries = loaded
                                    activeSourceId = item.id
                                    val initialMode = when {
                                        loaded.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                                        loaded.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                                        loaded.any { it.kind == "movie" } -> "movie"
                                        else -> "series"
                                    }
                                    setMediaMode(initialMode)
                                }.onFailure { sourceError = it.message ?: "Kaynak açılamadı." }
                                loading = false
                                if (sourceError.isBlank()) sourceListDialog = false
                            }
                        }, modifier = Modifier.weight(1f)
                            .then(if (item == sources.firstOrNull()) Modifier.focusRequester(sourceListFocusRequester) else Modifier)
                            .onFocusChanged { sourceRowFocused = it.isFocused }
                            .border(if (sourceRowFocused) 1.5.dp else 1.dp, if (sourceRowFocused) HayPurpleBright else Color.Transparent, RoundedCornerShape(9.dp)), enabled = !loading) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(item.name + if (item.id == activeSourceId) " • ETKİN" else "", color = Color.White)
                                Text(when (item.type) { "nexus" -> "TV • JSON / XMLTV"; "radio-browser" -> "RADYO • API"; "xtream" -> "Xtream"; else -> item.type.uppercase() }, color = HayTextMuted, fontSize = 11.sp)
                            }
                        }
                        if (!isBuiltInSource) {
                        IconButton(onClick = {
                            editingSourceId = item.id
                            sourceName = item.name
                            sourceType = item.type
                            sourceUrl = item.address
                            sourceUsername = item.username
                            sourcePassword = item.password
                            epgAddress = item.epgUrl
                            sourceError = ""
                            sourceListDialog = false
                            sourceDialog = true
                        }, enabled = !loading) {
                            Icon(Icons.Rounded.Settings, "Kaynağı düzenle", tint = HayTextMuted)
                        }
                        IconButton(onClick = { deleteSourceId = item.id }, enabled = !loading) {
                            Icon(Icons.Rounded.Delete, "Kaynağı sil", tint = Color(0xFFFF8A8A))
                        }
                        }
                        IconButton(onClick = {
                            scope.launch {
                                loading = true
                                sourceError = ""
                                runCatching {
                                    val entries = loadHayTvEntries(context, item)
                                    require(entries.isNotEmpty()) { "Kaynak boş içerik döndürdü." }
                                    IptvHomeContentRepository.save(context, item, entries)
                                    allEntries = allEntries.filterNot { it.sourceId == item.id } +
                                        entries.map { it.copy(sourceId = item.id) }
                                    if (item.id == activeSourceId) setMediaMode(mediaMode)
                                }.onFailure { sourceError = item.name + ": " + (it.message ?: "Yenilenemedi.") }
                                loading = false
                            }
                        }, enabled = !loading) {
                            Icon(Icons.Rounded.Refresh, "Kaynağı yenile", tint = HayPurpleBright)
                        }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                editingSourceId = ""
                sourceName = "HayTv Kaynağı"
                sourceType = "m3u"
                sourceUrl = ""
                sourceUsername = ""
                sourcePassword = ""
                epgAddress = ""
                sourceError = ""
                sourceListDialog = false
                sourceCenterError = ""
                sourceCenterVisible = true
            }, modifier = if (sources.isEmpty()) Modifier.focusRequester(sourceListFocusRequester) else Modifier) { Text("Kaynak ekle") } },
            dismissButton = { TextButton(onClick = { sourceListDialog = false }) { Text("Kapat") } }
        )
        if (sourceCenterVisible) {
            HayTvSourceCenter(
                onClose = { sourceCenterVisible = false },
                onImport = ::importSourceFromCenter,
                onPickFile = {
                    sourceUrl = ""
                    choosePlaylistFile.launch(arrayOf("application/*", "text/*", "application/zip"))
                },
                selectedFileUri = sourceUrl,
                savedSources = sources,
                activeSourceId = activeSourceId,
                loading = sourceCenterLoading,
                error = sourceCenterError,
                onSelectSource = { item ->
                    scope.launch {
                        sourceCenterLoading = true
                        sourceCenterError = ""
                        runCatching {
                            val entries = loadHayTvEntries(context, item)
                            IptvHomeContentRepository.save(context, item, entries)
                            programs = runCatching { loadHayTvEpg(item) }.getOrDefault(emptyList())
                            val loaded = entries.map { it.copy(sourceId = item.id) }
                            require(loaded.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                "Bu kaynakta TV, film veya dizi içeriği bulunamadı."
                            }
                            allEntries = loaded
                            activeSourceId = item.id
                            val initialMode = when {
                                loaded.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                                loaded.any { it.kind == "live" } -> "live"
                                loaded.any { it.kind == "movie" } -> "movie"
                                else -> "series"
                            }
                            setMediaMode(initialMode)
                            sourceCenterVisible = false
                        }.onFailure { sourceCenterError = it.message ?: "Kaynak açılamadı." }
                        sourceCenterLoading = false
                    }
                },
                onEditSource = { item ->
                    editingSourceId = item.id
                    sourceName = item.name
                    sourceType = item.type
                    sourceUrl = item.address
                    sourceUsername = item.username
                    sourcePassword = item.password
                    epgAddress = item.epgUrl
                    sourceCenterVisible = false
                    sourceDialog = true
                },
                onDeleteSource = { item -> deleteSourceId = item.id }
            )
        }
        if (sourceDialog) AlertDialog(
            onDismissRequest = { sourceDialog = false }, containerColor = Color(0xFF171522),
            modifier = Modifier.fillMaxWidth(.92f),
            title = { Text("Kaynak ekle", color = Color.White) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Kaynağını tanımla ve bağlantı bilgilerini gir. Alanlar dar ekranda kesilmeden kaydırılabilir.", color = HayTextMuted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = sourceName, onValueChange = { sourceName = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(sourceFormFocusRequester).hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Kaynak adı") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedLabelColor = HayPurpleBright, unfocusedLabelColor = HayTextMuted, cursorColor = HayPurpleBright)
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("m3u" to "M3U", "xtream" to "Xtream", "url" to "Tekil URL", "json" to "JSON", "file" to "Dosya", "stremio" to "Stremio")
                            .forEach { (value, label) ->
                                FilterChip(selected = sourceType == value, onClick = { sourceType = value; sourceError = "" }, label = { Text(label) })
                            }
                    }
                    if (sourceType == "file") {
                        TextButton(onClick = { choosePlaylistFile.launch(arrayOf("application/*", "text/*", "application/zip")) }) {
                            Text(if (sourceUrl.startsWith("content://")) "Dosya seçildi • Değiştir" else "M3U / JSON / TXT / ZIP dosyası seç")
                        }
                        if (sourceUrl.startsWith("content://")) Text(sourceUrl.substringAfterLast('/'), color = HayTextMuted, fontSize = 11.sp)
                    } else {
                        OutlinedTextField(
                            value = sourceUrl,
                            modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController),
                            onValueChange = { sourceUrl = it; sourceError = "" },
                            label = { Text(when (sourceType) {
                                "xtream" -> "Xtream sunucu adresi"
                                "url" -> "Yayın adresi"
                                "json" -> "JSON URL veya JSON içeriği"
                                "stremio" -> "Stremio manifest adresi"
                                else -> "M3U liste adresi"
                            }) },
                            minLines = if (sourceType == "json") 4 else 1,
                            maxLines = if (sourceType == "json") 8 else 1,
                            singleLine = sourceType != "json",
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedLabelColor = HayPurpleBright, unfocusedLabelColor = HayTextMuted, cursorColor = HayPurpleBright)
                        )
                    }
                    if (sourceType == "xtream") {
                        OutlinedTextField(value = sourceUsername, onValueChange = { sourceUsername = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Kullanıcı adı") }, singleLine = true)
                        OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Şifre") }, singleLine = true)
                    }
                    OutlinedTextField(value = epgAddress, onValueChange = { epgAddress = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true)
                    if (loading) CircularProgressIndicator(color = HayPurple)
                    if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val address = sourceUrl.trim()
                    val uri = runCatching { android.net.Uri.parse(address) }.getOrNull()
                    val isValidAddress = when (sourceType) {
                        "file" -> address.startsWith("content://")
                        "json" -> (address.startsWith("http://", true) || address.startsWith("https://", true) ||
                            address.trimStart().startsWith("{") || address.trimStart().startsWith("["))
                        else -> uri != null && uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank()
                    }
                    if (isValidAddress && !loading) {
                        scope.launch {
                            loading = true; sourceError = ""
                            val source = IptvSource(
                                id = editingSourceId.ifBlank { "haytv-" + (address + sourceUsername).hashCode() },
                                name = sourceName.trim().ifBlank { "HayTv Kaynağı" },
                                type = sourceType, address = address, username = sourceUsername.trim(),
                                password = sourcePassword, epgUrl = epgAddress.trim()
                            )
                            runCatching {
                                require(source.type != "xtream" || (source.username.isNotBlank() && source.password.isNotBlank())) { "Xtream kullanıcı adı ve şifresi gerekli." }
                                val entries = loadHayTvEntries(context, source)
                                require(entries.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                    "Kaynakta TV, film veya dizi içeriği bulunamadı."
                                }
                                IptvHomeContentRepository.save(context, source, entries)
                                programs = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                                val saved = IptvVault.load(context).filterNot { it.id == source.id } + source
                                IptvVault.save(context, saved); sources = HAYALOS_BUILTIN_IPTV_SOURCES + saved; activeSourceId = source.id
                                editingSourceId = ""
                                prefs.edit().putString("source_url", address).apply()
                                allEntries = allEntries.filterNot { it.sourceId == source.id } +
                                    entries.map { it.copy(sourceId = source.id) }
                                val initialMode = when {
                                    allEntries.any { it.kind == "live" } -> "live"
                                    allEntries.any { it.kind == "movie" } -> "movie"
                                    else -> "series"
                                }
                                setMediaMode(initialMode)
                                sourceDialog = false
                            }.onFailure { sourceError = it.message ?: "Kaynak içe aktarılamadı." }
                            loading = false
                        }
                    } else if (!loading) sourceError = if (sourceType == "file") "Önce desteklenen bir liste dosyası seçin." else "Geçerli bir http:// veya https:// adresi ya da JSON içeriği girin."
                }) { Text(if (loading) "Yükleniyor…" else "Kaydet ve içe aktar") }
            },
            dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Kapat") } }
        )
        if (deleteSourceId.isNotBlank()) {
            val target = sources.firstOrNull { it.id == deleteSourceId }
            AlertDialog(
                onDismissRequest = { deleteSourceId = "" },
                containerColor = Color(0xFF171522),
                title = { Text("Kaynağı sil?", color = Color.White) },
                text = { Text((target?.name ?: "Bu kaynak") + " ve kayıtlı ana ekran içerikleri silinecek. Bu işlem geri alınamaz.", color = HayTextMuted) },
                confirmButton = {
                    TextButton(onClick = {
                        val remaining = sources.filterNot { it.id == deleteSourceId }
                        IptvVault.save(context, remaining)
                        IptvHomeContentRepository.removeSource(context, deleteSourceId)
                        sources = remaining
                        allEntries = allEntries.filterNot { it.sourceId == deleteSourceId }
                        if (activeSourceId == deleteSourceId) {
                            val nextSource = remaining.firstOrNull()
                            activeSourceId = nextSource?.id.orEmpty()
                            if (nextSource != null) {
                                scope.launch {
                                    programs = runCatching { loadHayTvEpg(nextSource) }.getOrDefault(emptyList())
                                }
                            } else {
                                programs = emptyList()
                            }
                            if (allEntries.isNotEmpty()) setMediaMode(mediaMode)
                            else {
                                channels = emptyList()
                                player.stop()
                            }
                        }
                        deleteSourceId = ""
                    }) { Text("Sil", color = Color(0xFFFF8A8A)) }
                },
                dismissButton = { TextButton(onClick = { deleteSourceId = "" }) { Text("Vazgeç") } }
            )
        }
        if (searchDialog) AlertDialog(
            onDismissRequest = { searchDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("İçerik ara", color = Color.White) },
            text = { OutlinedTextField(value = searchText, onValueChange = { searchText = it }, modifier = Modifier.hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Kanal, film, dizi veya tür") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { searchDialog = false }) { Text("Tamam") } }
        )
        if (epgDialog && mediaMode == "live") {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = .20f))
                        .clickable { epgDialog = false }
                        .focusProperties { canFocus = false }
                )
                Column(
                    Modifier.align(Alignment.CenterEnd)
                        .padding(end = if (wide) 22.dp else 10.dp, top = topBarHeight + 12.dp, bottom = bottomBarHeight + 12.dp)
                        .fillMaxHeight(.82f)
                        .width(if (wide) 340.dp else 270.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xD9161722))
                        .border(1.dp, Color.White.copy(.20f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 17.dp, vertical = 15.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("YAYIN AKIŞI", color = Color.White, fontSize = if (wide) 15.sp else 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text(currentChannel?.name ?: "Kanal seçilmedi", color = HayPurpleBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { epgDialog = false }) {
                            Icon(Icons.Rounded.Close, "EPG'yi kapat", tint = Color.White)
                        }
                    }
                    Divider(color = Color.White.copy(.16f))
                    Spacer(Modifier.height(10.dp))
                    if (currentProgram != null) {
                        Text("ŞİMDİ YAYINDA", color = Color(0xFF75DDBA), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(currentProgram.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentProgram.startMillis))} – ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(currentProgram.endMillis))}",
                            color = HayTextMuted, fontSize = 10.sp
                        )
                    } else {
                        Text("Şu anda yayın bilgisi yok.", color = HayTextMuted, fontSize = 11.sp)
                    }
                    if (nextProgram != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(.06f)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SkipNext, null, tint = HayPurpleBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("SIRADAKİ", color = HayPurpleBright, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                Text(nextProgram.title, color = Color.White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Divider(color = Color.White.copy(.12f))
                    Spacer(Modifier.height(8.dp))
                    Text("PROGRAM AKIŞI", color = HayTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                    Spacer(Modifier.height(7.dp))
                    val channelPrograms = programs
                        .filter { currentChannel?.let { channel -> hayEpgChannelMatches(it, channel) } == true }
                        .sortedBy { it.startMillis }
                        .take(60)
                    if (channelPrograms.isEmpty()) {
                        Text("Bu kanal için EPG programı bulunamadı.", color = HayTextMuted, fontSize = 11.sp)
                    } else {
                        Column(
                            Modifier.weight(1f).fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = .12f))
                                .focusGroup()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            channelPrograms.forEach { program ->
                                var programFocused by remember(program.channelId, program.startMillis) { mutableStateOf(false) }
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            when {
                                                programFocused -> Color(0x553F2B68)
                                                program == currentProgram -> Color(0x222FBD91)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            if (programFocused) 1.dp else 0.dp,
                                            if (programFocused) HayPurpleBright.copy(alpha = .8f) else Color.Transparent,
                                            RoundedCornerShape(9.dp)
                                        )
                                        .onFocusChanged { programFocused = it.isFocused }
                                        .focusable()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(program.startMillis)),
                                        color = if (program == currentProgram) Color(0xFF75DDBA) else HayPurpleBright,
                                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(43.dp)
                                    )
                                    Box(
                                        Modifier.width(2.dp).height(24.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (program == currentProgram) Color(0xFF75DDBA) else Color.White.copy(.14f))
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        program.title,
                                        color = if (program == currentProgram) Color.White else HayTextMuted,
                                        fontSize = 11.sp, fontWeight = if (program == currentProgram) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (controlsVisible && toolsDrawer) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)).clickable { toolsDrawer = false }.focusProperties { canFocus = false })
                Column(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        .width(minOf(playerMaxWidth * .90f, (if (wide) 330.dp else 278.dp) * uiScale))
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xF02B1D45), Color(0xF00D1320), Color(0xF01B1630))))
                        .border(1.2.dp, HayPurpleBright.copy(.48f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .shadow(18.dp, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .padding(horizontal = 15.dp, vertical = 14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("PLAYER ARAÇLARI", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                            Text("Seyrek kullanılan işlemler", color = HayTextMuted, fontSize = 10.sp)
                        }
                        IconButton(onClick = { toolsDrawer = false }) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
                    }
                    Divider(color = Color.White.copy(.12f))
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        @Composable
                        fun ToolAction(icon: ImageVector, title: String, subtitle: String = "", action: () -> Unit) {
                            var focused by remember(title) { mutableStateOf(false) }
                            TextButton(onClick = { toolsDrawer = false; action() },
                                modifier = Modifier.fillMaxWidth()
                                    .then(if (title == "Kaynak seç") Modifier.focusRequester(toolsFirstFocusRequester) else Modifier)
                                    .onFocusChanged { focused = it.isFocused }
                                    .background(if (focused) HayPurple.copy(.20f) else Color.White.copy(.025f), RoundedCornerShape(10.dp))
                                    .border(if (focused) 1.5.dp else .6.dp, if (focused) Color.White else HayPurpleBright.copy(.16f), RoundedCornerShape(10.dp)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                    Icon(icon, null, tint = HayPurpleBright, modifier = Modifier.size(20.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        if (subtitle.isNotBlank()) Text(subtitle, color = HayTextMuted, fontSize = 9.sp)
                                    }
                                    Icon(Icons.Rounded.ChevronRight, null, tint = HayTextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        ToolAction(Icons.Rounded.PlaylistAdd, "Kaynaklar ve ekle", "Kayıtlı kaynaklar, hazır kataloglar ve yeni bağlantı") { sourceCenterError = ""; sourceCenterVisible = true }
                        ToolAction(Icons.Rounded.Search, "Ara", "Kanal, film ve dizi") { searchDialog = true }
                        ToolAction(Icons.Rounded.History, "İzleme geçmişi", "Son izlenen içerikler") { historyDialog = true }
                        ToolAction(Icons.Rounded.Settings, "Player ayarları", "Oynatma ve görünüm seçenekleri") { settingsDialog = true }
                    }
                    Divider(color = Color.White.copy(.12f))
                    Text("KUMANDA: MENU / INFO tuşuyla aç-kapat", color = HayTextMuted, fontSize = 9.sp,
                        modifier = Modifier.fillMaxWidth().padding(top = 9.dp))
                    Text("Dokunmatik / fare: sol kenardaki ARAÇLAR sekmesi", color = HayTextMuted, fontSize = 9.sp)
                }
            }
        }
        if (controlsVisible && libraryDialog) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.48f)).clickable { libraryDialog = false }.focusProperties { canFocus = false })
                Column(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        .width(minOf(playerMaxWidth * .90f, (if (wide) 390.dp else 310.dp) * uiScale))
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xF02B1D45), Color(0xF00D1320), Color(0xF01B1630))))
                        .border(1.2.dp, HayPurpleBright.copy(.48f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .shadow(18.dp, RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .padding(horizontal = 15.dp, vertical = 14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("KÜTÜPHANEM", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                            Text("İçeriklerin ve kayıtlı kaynakların", color = HayTextMuted, fontSize = 10.sp)
                        }
                        IconButton(onClick = { libraryDialog = false }, modifier = Modifier.focusRequester(libraryFirstFocusRequester)) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
                    }
                    Divider(color = Color.White.copy(.12f))
                    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("HAYCAST İLE GELEN DOSYALAR", color = HayPurpleBright, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        val storageLimit = HayCastFileTransferStore.MAX_STORED_BYTES.toFloat()
                        Text("Depolama  •  ${"%.1f".format(Locale.getDefault(), receivedMediaBytes / (1024f * 1024f))} MB / 1024 MB", color = HayTextMuted, fontSize = 10.sp)
                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(.10f))) {
                            Box(Modifier.fillMaxWidth((receivedMediaBytes.toFloat() / storageLimit).coerceIn(0f, 1f)).fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(HayPurple, HayPurpleBright))))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("Tümü", "Video", "Ses", "Görsel").forEach { filter ->
                                TextButton(
                                    onClick = { receivedMediaFilter = filter },
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(filter, color = if (receivedMediaFilter == filter) HayPurpleBright else HayTextMuted,
                                        fontSize = 9.sp, fontWeight = if (receivedMediaFilter == filter) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        if (receivedMediaFiles.isEmpty()) {
                            Text("Telefonundan aktardığın medya dosyaları burada görünür.", color = HayTextMuted, fontSize = 11.sp)
                        } else if (filteredReceivedMediaFiles.isEmpty()) {
                            Text("Bu kategoride dosya yok.", color = HayTextMuted, fontSize = 11.sp)
                        } else {
                            filteredReceivedMediaFiles.forEach { file ->
                                val extension = file.extension.lowercase(Locale.ROOT)
                                val isImageFile = extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (isImageFile) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = file.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(width = 58.dp, height = 42.dp).clip(RoundedCornerShape(7.dp))
                                        )
                                    } else {
                                        Box(Modifier.size(width = 58.dp, height = 42.dp).clip(RoundedCornerShape(7.dp))
                                            .background(Color.White.copy(.08f)), contentAlignment = Alignment.Center) {
                                            Text(if (extension in setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac")) "♫" else "▶",
                                                color = HayPurpleBright, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            if (isImageFile) {
                                                receivedPreviewImage = file
                                            } else {
                                                libraryDialog = false
                                                mediaMode = "movie"
                                                selectedSeries = null
                                                player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(file)))
                                                player.prepare()
                                                player.playWhenReady = true
                                                controlsVisible = false
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.fillMaxWidth()) {
                                            Text(file.name.substringAfter('-', file.name), color = Color.White, maxLines = 1)
                                            Text("${(file.length() / (1024 * 1024)).coerceAtLeast(1)} MB • Oynatmak için seç", color = HayTextMuted, fontSize = 9.sp)
                                        }
                                    }
                                    TextButton(onClick = { receivedDeleteCandidate = file }) {
                                        Text("Sil", color = Color(0xFFFF9A9A), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Text("${filteredReceivedMediaFiles.size} dosya", color = HayTextMuted, fontSize = 9.sp,
                                modifier = Modifier.align(Alignment.CenterVertically))
                            TextButton(onClick = { receivedMediaFiles = HayTvPhoneRemote.receivedMediaFiles() }) {
                                Text("Listeyi yenile", color = HayPurpleBright, fontSize = 10.sp)
                            }
                        }
                        Divider(color = Color.White.copy(.12f))
                        Text("İZLEMEYE DEVAM ET", color = HayPurpleBright, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        val continueItems = recentEntries.filter { it.kind == "movie" || it.kind == "episode" }
                        if (continueItems.isEmpty()) Text("Henüz devam eden film veya dizi yok.", color = HayTextMuted, fontSize = 11.sp)
                        continueItems.forEach { entry ->
                            TextButton(onClick = { libraryDialog = false; openEntry(entry) }, modifier = Modifier.fillMaxWidth()) {
                                Text(entry.name + "  •  Devam et", color = Color.White, modifier = Modifier.fillMaxWidth(), maxLines = 1)
                            }
                        }
                        Divider(color = Color.White.copy(.12f))
                        Text("FİLM VE DİZİ KATALOGLARI", color = HayPurpleBright, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        val catalogItems = allEntries.filter { it.kind == "movie" || it.kind == "series" }.distinctBy { it.sourceId + "|" + it.id }
                        if (catalogItems.isEmpty()) Text("Katalog içeriği bulunamadı. Kaynak ekleyin veya seçin.", color = HayTextMuted, fontSize = 11.sp)
                        catalogItems.take(100).forEach { entry ->
                            TextButton(onClick = { libraryDialog = false; openEntry(entry) }, modifier = Modifier.fillMaxWidth()) {
                                Text((if (entry.kind == "series") "Dizi • " else "Film • ") + entry.name, color = Color.White, modifier = Modifier.fillMaxWidth(), maxLines = 1)
                            }
                        }
                        Divider(color = Color.White.copy(.12f))
                        Text("KAYNAKLAR", color = HayPurpleBright, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        if (sources.isEmpty()) Text("Henüz kayıtlı kaynak yok.", color = HayTextMuted, fontSize = 11.sp)
                        sources.forEach { source ->
                            TextButton(onClick = {
                                activeSourceId = source.id
                                channels = when (mediaMode) {
                                    "movie" -> allEntries.filter { it.sourceId == source.id && it.kind == "movie" }
                                    "series" -> allEntries.filter { it.sourceId == source.id && it.kind == "series" }
                                    "radio" -> allEntries.filter { it.sourceId == source.id && it.kind == "live" && hayIsRadioEntry(it) }
                                    else -> allEntries.filter { it.sourceId == source.id && it.kind == "live" && !hayIsRadioEntry(it) }
                                }
                                category = "Tümü"
                                channelIndex = 0
                                libraryDialog = false
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text(source.name + if (source.id == activeSourceId) "  •  Seçili" else "", color = Color.White, modifier = Modifier.fillMaxWidth(), maxLines = 1)
                            }
                        }
                    }
                    Divider(color = Color.White.copy(.12f))
                    TextButton(onClick = { libraryDialog = false; sourceCenterError = ""; sourceCenterVisible = true }, modifier = Modifier.fillMaxWidth()) { Text("＋  Yeni kaynak ekle", color = HayPurpleBright) }
                    TextButton(onClick = { libraryDialog = false; sourceListDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Kaynakları yönet", color = HayPurpleBright) }
                    TextButton(onClick = { libraryDialog = false; historyDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("İzleme geçmişi", color = HayPurpleBright) }
                }
            }
        }
        receivedPreviewImage?.let { previewFile ->
            AlertDialog(
                onDismissRequest = { receivedPreviewImage = null },
                containerColor = Color(0xFF171522),
                title = { Text(previewFile.name.substringAfter('-', previewFile.name), color = Color.White, maxLines = 1) },
                text = {
                    AsyncImage(
                        model = previewFile,
                        contentDescription = previewFile.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                    )
                },
                confirmButton = { TextButton(onClick = { receivedPreviewImage = null }) { Text("Kapat") } }
            )
        }
        receivedDeleteCandidate?.let { candidate ->
            AlertDialog(
                onDismissRequest = { receivedDeleteCandidate = null },
                containerColor = Color(0xFF171522),
                title = { Text("Dosya silinsin mi?", color = Color.White) },
                text = { Text(candidate.name.substringAfter('-', candidate.name), color = HayTextMuted) },
                confirmButton = {
                    TextButton(onClick = {
                        val storedName = candidate.name.substringAfter('-', candidate.name)
                        runCatching { HayTvPhoneRemote.deleteReceivedMediaFile(storedName) }
                        receivedMediaFiles = HayTvPhoneRemote.receivedMediaFiles()
                        receivedDeleteCandidate = null
                    }) { Text("Sil", color = Color(0xFFFF9A9A)) }
                },
                dismissButton = { TextButton(onClick = { receivedDeleteCandidate = null }) { Text("Vazgeç") } }
            )
        }
        if (historyDialog) AlertDialog(
            onDismissRequest = { historyDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Son izlenenler", color = Color.White) },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (recentEntries.isEmpty()) Text("Henüz izleme geçmişi yok.", color = HayTextMuted)
                recentEntries.forEachIndexed { index, entry ->
                    TextButton(onClick = { historyDialog = false; openEntry(entry) }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}.", color = HayPurpleBright, modifier = Modifier.width(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, color = Color.White, maxLines = 1)
                                Text(entry.group.ifBlank { entry.kind.uppercase() }, color = HayTextMuted, fontSize = 10.sp)
                            }
                            if (entry.kind != "live") Text("Devam et", color = HayPurpleBright, fontSize = 10.sp)
                        }
                    }
                }
            } },
            confirmButton = { TextButton(onClick = { recentEntryKeys = emptyList(); prefs.edit().remove("recent_entries_ordered").apply() }) { Text("Geçmişi temizle") } },
            dismissButton = { TextButton(onClick = { historyDialog = false }) { Text("Kapat") } }
        )
        if (pinSetupDialog) AlertDialog(
            onDismissRequest = { pinSetupDialog = false; pendingLockedEntry = null },
            containerColor = Color(0xFF171522),
            title = { Text("Ebeveyn PIN'i oluştur", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Kilitli kanallar için 4-8 haneli PIN belirle.", color = HayTextMuted)
                OutlinedTextField(value = pinInput, onValueChange = { pinInput = it.filter(Char::isDigit).take(8) }, modifier = Modifier.hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Yeni PIN") }, singleLine = true)
                if (pinError.isNotBlank()) Text(pinError, color = Color(0xFFFF8A8A))
            } },
            confirmButton = { TextButton(onClick = {
                if (pinInput.length in 4..8) {
                    IptvPreferences.setParentalPin(context, pinInput)
                    prefs.edit().remove("parental_pin").apply()
                    pinSetupDialog = false
                    pinInput = ""
                    pendingLockedEntry?.let { pending ->
                        authorizedUnlockKey = pending.sourceId + "|" + pending.id
                        pendingLockedEntry = null
                        openEntry(pending)
                    }
                } else pinError = "PIN 4-8 haneli olmalı."
            }) { Text("Kaydet") } },
            dismissButton = { TextButton(onClick = { pinSetupDialog = false; pendingLockedEntry = null }) { Text("Vazgeç") } }
        )
        if (pinDialog) AlertDialog(
            onDismissRequest = { pinDialog = false; pendingLockedEntry = null },
            containerColor = Color(0xFF171522),
            title = { Text("Ebeveyn kilidi", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Bu kanal PIN korumasında.", color = HayTextMuted)
                OutlinedTextField(value = pinInput, onValueChange = { pinInput = it.filter(Char::isDigit).take(8) }, modifier = Modifier.hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("PIN") }, singleLine = true)
                if (pinError.isNotBlank()) Text(pinError, color = Color(0xFFFF8A8A))
            } },
            confirmButton = { TextButton(onClick = {
                if (verifyParentalPin(pinInput)) {
                    pinDialog = false
                    if (pendingUnlockKey.isNotBlank()) {
                        lockedChannelKeys = lockedChannelKeys - pendingUnlockKey
                        prefs.edit().putStringSet("locked_channels", lockedChannelKeys).apply()
                        pendingUnlockKey = ""
                    }
                    pendingLockedEntry?.let { pending ->
                        authorizedUnlockKey = pending.sourceId + "|" + pending.id
                        pendingLockedEntry = null
                        openEntry(pending)
                    }
                    pinInput = ""
                } else pinError = "PIN yanlış."
            }) { Text("Aç") } },
            dismissButton = { TextButton(onClick = { pinDialog = false; pendingLockedEntry = null; pendingUnlockKey = "" }) { Text("Vazgeç") } }
        )
        if (trackDialogType != C.TRACK_TYPE_UNKNOWN) AlertDialog(
            onDismissRequest = { trackDialogType = C.TRACK_TYPE_UNKNOWN },
            containerColor = Color(0xFF171522),
            title = { Text(trackDialogTitle, color = Color.White) },
            text = {
                Column(
                    Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    trackChoices.forEach { choice ->
                        TextButton(
                            onClick = {
                                if (choice.groupIndex < 0) {
                                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                        .setTrackTypeDisabled(trackDialogType, false)
                                        .clearOverridesOfType(trackDialogType)
                                        .build()
                                } else {
                                    val group = player.currentTracks.groups.getOrNull(choice.groupIndex)
                                    if (group != null) {
                                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                            .setTrackTypeDisabled(trackDialogType, false)
                                            .clearOverridesOfType(trackDialogType)
                                            .addOverride(TrackSelectionOverride(group.mediaTrackGroup, choice.trackIndex))
                                            .build()
                                    }
                                }
                                trackDialogType = C.TRACK_TYPE_UNKNOWN
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(choice.label, color = Color.White, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackDialogType = C.TRACK_TYPE_UNKNOWN }) { Text("Kapat") }
            }
        )
        if (quickMenuDialog) AlertDialog(
            onDismissRequest = { quickMenuDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("HayTv hızlı menü", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { quickMenuDialog = false; settingsDialog = true }) { Text("Player ayarları") }
               
                TextButton(onClick = { quickMenuDialog = false; sourceCenterError = ""; sourceCenterVisible = true }) { Text("Kaynaklar ve ekle") }
                TextButton(onClick = { quickMenuDialog = false; historyDialog = true }) { Text("İzleme geçmişi") }
                TextButton(onClick = { quickMenuDialog = false; backupDialog = true; backupStatus = "" }) { Text("Kaynak ve favori yedekleme") }
                TextButton(onClick = { quickMenuDialog = false; onOpenHayCast?.invoke() ?: onBack() }) { Text("HayCast bağlantı ve izinleri") }
                TextButton(onClick = { quickMenuDialog = false; captionDialog = true }) { Text("Canlı altyazı ve çeviri") }
                TextButton(onClick = {
                    quickMenuDialog = false
                    openTrackPicker(C.TRACK_TYPE_VIDEO, "Görüntü kalitesi")
                }) { Text("Görüntü kalitesi") }
                TextButton(onClick = {
                    quickMenuDialog = false
                    runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
                }) { Text("Altyazı ve ses") }
            } },
            confirmButton = { TextButton(onClick = { quickMenuDialog = false }) { Text("Kapat") } }
        )
        if (captionEnabled && captionOriginal.isNotBlank()) {
            Box(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 90.dp), contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth(.82f).clip(RoundedCornerShape(14.dp)).background(Color(0xD9080A12)).padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(captionOriginal, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    if (captionTranslated.isNotBlank()) Text(captionTranslated, color = Color(0xFFD6C4FF), fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }
        }
        if (captionDialog) AlertDialog(
            onDismissRequest = { captionDialog = false },
            containerColor = Color(0xFF171522),
            title = { Text("Canlı altyazı ve çeviri", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Türkçe konuşmayı cihaz mikrofonundan algılar. TV hoparlörünün sesi duyulabilir olmalı; bu özellik korumalı uygulama sesini doğrudan yakalamaz. İlk kullanımda çevrimdışı Türkçe model ve seçilen çeviri modeli indirilir.", color = HayTextMuted, fontSize = 12.sp)
                    Text("Çeviri dili", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("en" to "İngilizce", "ar" to "Arapça", "de" to "Almanca", "fr" to "Fransızca", "es" to "İspanyolca").forEach { (code, label) ->
                            FilterChip(selected = captionTarget == code, onClick = { captionTarget = code }, label = { Text(label, fontSize = 10.sp) })
                        }
                    }
                    if (captionPartial.isNotBlank()) Text("Dinleniyor: $captionPartial", color = Color(0xFFBDA4FF), fontSize = 12.sp)
                    if (captionOriginal.isNotBlank()) Text("Algılanan: $captionOriginal", color = Color.White, fontSize = 12.sp)
                    if (captionTranslated.isNotBlank()) Text("Çeviri: $captionTranslated", color = Color(0xFFD6C4FF), fontSize = 12.sp)
                    if (captionStatus.isNotBlank()) Text(captionStatus, color = Color(0xFFBDA4FF), fontSize = 11.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = {
                        if (captionEnabled) { captionEnabled = false; captionStatus = "Canlı altyazı durduruldu." }
                        else if (captionPermissionGranted) captionEnabled = true
                        else captionPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text(if (captionEnabled) "Durdur" else "Başlat") }
                    TextButton(onClick = { captionDialog = false }) { Text("Kapat") }
                }
            }
        )
        remotePendingEntry?.let { requestedEntry ->
            AlertDialog(
                onDismissRequest = { remotePendingEntry = null },
                title = { Text("Telefondan gelen içerik") },
                text = { Text("${requestedEntry.name}\n\nBu içeriği TV'de açmak mevcut oynatmayı değiştirebilir. Devam edilsin mi?") },
                confirmButton = {
                    TextButton(onClick = {
                        remotePendingEntry = null
                        openEntry(requestedEntry)
                    }) { Text("TV'de oynat") }
                },
                dismissButton = {
                    TextButton(onClick = { remotePendingEntry = null }) { Text("Vazgeç") }
                }
            )
        }
        if (multiViewDialog) HayTvMultiViewDialog(
            entries = allEntries.filter { it.kind == "live" && it.streamUrl.isNotBlank() },
            favoriteEntries = allEntries.filter { it.kind == "live" && it.streamUrl.isNotBlank() && IptvVault.isFavorite(favorites, it.id, it.sourceId) },
            initialEntry = currentChannel?.takeIf { it.kind == "live" },
            sourceNames = sources.associate { it.id to it.name },
            onClose = {
                multiViewDialog = false
                if (resumeAfterMultiView) playActivePlayer()
                resumeAfterMultiView = false
            }
        )
        if (backupDialog) AlertDialog(
            onDismissRequest = { backupDialog = false; backupStatus = "" },
            containerColor = Color(0xFF171522),
            title = { Text("Şifreli kaynak yedeği", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Xtream kullanıcı bilgileri dahil kaynaklar ve favoriler, yalnızca senin belirlediğin parola ile şifrelenir. Yedek parolasını unutma; başka cihazda geri yüklemek için aynı parola gerekir.", color = HayTextMuted, fontSize = 12.sp)
                OutlinedTextField(value = backupPassphrase, onValueChange = { backupPassphrase = it.take(128) }, modifier = Modifier.hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController),
                    label = { Text("Yedek parolası (en az 8 karakter)") }, singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                if (backupStatus.isNotBlank()) Text(backupStatus, color = if (backupStatus.contains("kaydedildi") || backupStatus.contains("geri yüklendi")) Color(0xFF75D6AD) else Color(0xFFFFA0A0), fontSize = 11.sp)
            } },
            confirmButton = { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(enabled = backupPassphrase.length >= 8, onClick = {
                    backupStatus = ""
                    exportBackupFile.launch("HayTv-Yedek-${System.currentTimeMillis()}.json")
                }) { Text("Dışa aktar") }
                TextButton(enabled = backupPassphrase.length >= 8, onClick = {
                    backupStatus = ""
                    importBackupFile.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                }) { Text("Geri yükle") }
            } },
            dismissButton = { TextButton(onClick = { backupDialog = false; backupStatus = "" }) { Text("Kapat") } }
        )
        if (settingsDialog) Dialog(
            onDismissRequest = {
                settingsDialog = false
                keyCaptureAction = null
                HayTvRemoteActionBus.capturingKey = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                Modifier.fillMaxWidth(.97f).fillMaxHeight(.94f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xF02A3548), Color(0xF0182435), Color(0xF0101928))))
                    .border(1.dp, Brush.linearGradient(listOf(Color(0x887F9FC4), Color(0x447D8EAA), Color(0x665C79A0))), RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("PLAYER AYARLARI", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                        Text("Oynatma • Kumanda • Görünüm • Kişiselleştirme", color = Color(0xFFB7C6D9), fontSize = 11.sp)
                    }
                    IconButton(onClick = {
                        settingsDialog = false
                        keyCaptureAction = null
                        HayTvRemoteActionBus.capturingKey = false
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Ayarları kapat", tint = Color.White)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x667E9AB8), Color.Transparent))))
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).onPreviewKeyEvent { event ->
                    val captureAction = keyCaptureAction
                    if (event.type == KeyEventType.KeyDown && captureAction != null) {
                        remoteKeyMappings = remoteKeyMappings.filterValues { it != event.nativeKeyEvent.keyCode } + (captureAction to event.nativeKeyEvent.keyCode)
                        prefs.edit().putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
                        keyCaptureAction = null
                        true
                    } else false
                },
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("Görüntü modu: " + listOf("Sığdır", "Yakınlaştır", "Doldur")[aspect], color = Color.White)
                Text("Etkin kaynak: " + (sources.firstOrNull { it.id == activeSourceId }?.name ?: "Yok"), color = HayTextMuted)
                Text("Ses, altyazı ve görüntü seçenekleri sağ kontrol panelindedir.", color = HayTextMuted)
                Text("Akıllı yön tuşları", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                Text("Kontroller kapalıyken ↑ / ↓ önceki-sonraki kanal veya içeriğe gider; film ve dizide ← / → 10 saniye geri-ileri sarar. Canlı TV ve radyoda yatay yönler kanal değiştirmez. OK kontrol listesini açar; liste açıkken yön tuşları odaklı öğeler arasında gezinir. Geri önceki panele veya oynatmaya döner.", color = HayTextMuted, fontSize = 11.sp)
                Text("Kumanda eşlemesi", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                Text(
                    if (keyCaptureAction == null) "Bir işlev için 'Tuş ata' seçip kumandada kullanmak istediğin tuşa bas." else "Şimdi kumandada bir tuşa bas: " + when (keyCaptureAction) {
                        "play_pause" -> "Oynat / Duraklat"
                        "controls" -> "Kontrolleri göster / gizle"
                        "channel_prev" -> "Önceki kanal / içerik"
                        "channel_next" -> "Sonraki kanal / içerik"
                        "volume_up" -> "Sesi artır"
                        "volume_down" -> "Sesi azalt"
                        "tools" -> "Araçlar menüsü"
                        "library" -> "Kütüphanem"
                        "seek_back" -> "10 saniye geri sar"
                        "seek_forward" -> "10 saniye ileri sar"
                        "mini_player" -> "Mini oynatıcı"
                        else -> "Geri"
                    },
                    color = if (keyCaptureAction == null) HayTextMuted else HayPurpleBright,
                    fontSize = 11.sp
                )
                listOf(
                    "play_pause" to "Oynat / Duraklat",
                    "controls" to "Kontrolleri göster / gizle",
                    "channel_prev" to "Önceki kanal / içerik",
                    "channel_next" to "Sonraki kanal / içerik",
                    "volume_up" to "Sesi artır",
                    "volume_down" to "Sesi azalt",
                    "tools" to "Araçlar menüsü",
                    "library" to "Kütüphanem",
                    "seek_back" to "10 saniye geri sar",
                    "seek_forward" to "10 saniye ileri sar",
                    "mini_player" to "Mini oynatıcı",
                    "back" to "Geri"
                ).forEach { (action, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        val assignedCode = remoteKeyMappings[action]
                        Text(
                            assignedCode?.let { android.view.KeyEvent.keyCodeToString(it).removePrefix("KEYCODE_") } ?: "Varsayılan",
                            color = HayTextMuted,
                            fontSize = 10.sp
                        )
                        TextButton(onClick = {
                            keyCaptureAction = action
                            HayTvRemoteActionBus.capturingKey = true
                        }) { Text("Tuş ata") }
                        if (assignedCode != null) {
                            TextButton(onClick = {
                                remoteKeyMappings = remoteKeyMappings - action
                                prefs.edit().putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
                            }) { Text("Sıfırla") }
                        }
                    }
                }
                TextButton(onClick = {
                    runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).setShowDisableOption(false).build().show() }
                        .onFailure { playbackError = "Bu yayında görüntü kalitesi seçimi desteklenmiyor." }
                }) { Text("Görüntü kalitesini seç") }
                Text("Kanal şeridi: Referans düzeninde yatay", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                Text("Bilgi paneli konumu: Sol üst", color = HayTextMuted, fontSize = 11.sp)
                Text("Bilgi paneli boyutu: ${(infoPanelScale * 100).toInt()}%", color = Color.White)
                Slider(value = infoPanelScale, onValueChange = {
                    infoPanelScale = it.coerceIn(.8f, 1.2f)
                    prefs.edit().putFloat("info_panel_scale", infoPanelScale).apply()
                }, valueRange = .8f..1.2f)
                Text("Kilitli kanal: ${lockedChannelKeys.size} • İzleme geçmişi: ${recentEntryKeys.size}", color = HayTextMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Favorilerle başlat", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = startWithFavorites, onCheckedChange = { enabled ->
                        startWithFavorites = enabled
                        prefs.edit().putBoolean("start_with_favorites", enabled).apply()
                        if (enabled && channels.any { IptvVault.isFavorite(favorites, it.id, it.sourceId) }) category = "Favoriler"
                    })
                }
                Text("Altyazı boyutu: ${subtitleTextSize.toInt()} sp", color = Color.White)
                Slider(value = subtitleTextSize, onValueChange = {
                    subtitleTextSize = it
                    prefs.edit().putFloat("subtitle_text_size", it).apply()
                }, valueRange = 12f..32f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Radyo ekranını karart", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = radioScreenOff, onCheckedChange = {
                        radioScreenOff = it
                        prefs.edit().putBoolean("radio_screen_off", it).apply()
                    })
                }
                Text("Altyazı rengi", color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Beyaz" to android.graphics.Color.WHITE,
                        "Sarı" to android.graphics.Color.YELLOW,
                        "Camgöbeği" to android.graphics.Color.CYAN
                    ).forEach { (label, colorValue) ->
                        FilterChip(selected = subtitleTextColor == colorValue, onClick = {
                            subtitleTextColor = colorValue
                            prefs.edit().putInt("subtitle_text_color", colorValue).apply()
                        }, label = { Text(label) })
                    }
                }
                Text("Kategori görünürlüğü", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                categoryItems.filter { it.title !in setOf("Tümü", "Favoriler") }.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, color = Color.White, modifier = Modifier.weight(1f))
                        Checkbox(checked = item.filterKey !in hiddenCategories, onCheckedChange = { visible ->
                            hiddenCategories = if (visible) hiddenCategories - item.filterKey else hiddenCategories + item.filterKey
                            prefs.edit().putStringSet("hidden_categories", hiddenCategories).apply()
                            if (!visible && category == item.filterKey) category = "Tümü"
                        })
                    }
                }
                Text("Favori kanal sıralaması", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                val favoriteSettingsEntries = channels.filter { IptvVault.isFavorite(favorites, it.id, it.sourceId) }
                    .sortedWith(compareBy<IptvEntry> {
                        val key = it.sourceId + "|" + it.id
                        favoriteOrderKeys.indexOf(key).let { index -> if (index < 0) Int.MAX_VALUE else index }
                    }.thenBy { it.name.lowercase(Locale("tr", "TR")) })
                if (favoriteSettingsEntries.isEmpty()) {
                    Text("Bu kategoride henüz favori kanal yok.", color = HayTextMuted, fontSize = 11.sp)
                }
                favoriteSettingsEntries.take(12).forEach { entry ->
                    val key = entry.sourceId + "|" + entry.id
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                        IconButton(onClick = {
                            val order = favoriteSettingsEntries.map { it.sourceId + "|" + it.id }.toMutableList()
                            val index = order.indexOf(key)
                            if (index > 0) {
                                val previous = order[index - 1]
                                order[index - 1] = order[index]
                                order[index] = previous
                                favoriteOrderKeys = order
                                prefs.edit().putString("favorite_order", order.joinToString("\n")).apply()
                            }
                        }) { Icon(Icons.Rounded.ArrowUpward, "Yukarı taşı", tint = Color.White) }
                        IconButton(onClick = {
                            val order = favoriteSettingsEntries.map { it.sourceId + "|" + it.id }.toMutableList()
                            val index = order.indexOf(key)
                            if (index >= 0 && index < order.lastIndex) {
                                val next = order[index + 1]
                                order[index + 1] = order[index]
                                order[index] = next
                                favoriteOrderKeys = order
                                prefs.edit().putString("favorite_order", order.joinToString("\\n")).apply()
                            }
                        }) { Icon(Icons.Rounded.ArrowDownward, "Aşağı taşı", tint = Color.White) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (sleepTimerMinutes == 0) "Uyku zamanlayıcısı: Kapalı" else "Uyku zamanlayıcısı: ${sleepTimerMinutes} dk", color = Color.White, modifier = Modifier.weight(1f))
                    listOf(0, 15, 30, 60, 90).forEach { minutes ->
                        TextButton(onClick = { sleepTimerMinutes = minutes }) { Text(if (minutes == 0) "Kapat" else minutes.toString(), color = if (sleepTimerMinutes == minutes) HayPurpleBright else Color.White) }
                    }
                }
                TextButton(onClick = { pinInput = ""; pinError = ""; pinSetupDialog = true }) { Text("Ebeveyn PIN'ini ayarla / değiştir") }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .10f)))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Değişiklikler otomatik kaydedilir", color = Color(0xFFAAB9CC), fontSize = 10.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { settingsDialog = false }) { Text("TAMAM", color = Color(0xFFC5D8F2), fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (infoDialog) AlertDialog(
            onDismissRequest = { infoDialog = false }, containerColor = Color(0xFF171522),
            title = { Text(
                when {
                    isLiveContent -> "Kanal bilgisi"
                    currentChannel?.kind == "episode" -> "Dizi ve bölüm bilgisi"
                    else -> "Film bilgisi"
                }, color = Color.White
            ) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(currentChannel?.name ?: "İçerik seçilmedi", color = Color.White)
                if (selectedSeries != null) Text("Dizi: ${selectedSeries?.name}", color = HayTextMuted)
                Text(currentChannel?.group ?: "Kategori bilgisi yok", color = HayTextMuted)
                Text(currentProgram?.title ?: currentChannel?.description ?: "Program bilgisi bulunamadı", color = HayTextMuted)
                if (currentChannel?.genre?.isNotBlank() == true) Text("Tür: ${currentChannel?.genre}", color = HayTextMuted)
                if (currentChannel?.releaseYear?.isNotBlank() == true) Text("Yıl: ${currentChannel?.releaseYear}", color = HayTextMuted)
                if (playbackError.isNotBlank()) Text(playbackError, color = Color(0xFFFF9A9A))
            } },
            confirmButton = {
                Row {
                    currentChannel?.let { item ->
                        TextButton(onClick = {
                            val key = item.sourceId + "|" + item.id
                            if (key in lockedChannelKeys) {
                                if (!hasParentalPinConfigured()) {
                                    pinError = "Kilidi kaldırmak için önce ebeveyn PIN'i oluştur."
                                    pinInput = ""
                                    pinSetupDialog = true
                                } else {
                                    pendingUnlockKey = key
                                    pinInput = ""
                                    pinError = ""
                                    pinDialog = true
                                }
                            } else {
                                lockedChannelKeys = lockedChannelKeys + key
                                prefs.edit().putStringSet("locked_channels", lockedChannelKeys).apply()
                                if (!hasParentalPinConfigured()) {
                                    pinInput = ""
                                    pinError = ""
                                    pinSetupDialog = true
                                }
                            }
                        }) { Text(if (currentChannel?.let { isEntryLocked(it) } == true) "Kilidi kaldır" else "Kanalı kilitle") }
                    }
                    TextButton(onClick = { infoDialog = false }) { Text("Kapat") }
                }
            }
        )
    }
}

@Composable
private fun MediaModePill(
    title: String, icon: ImageVector, count: Int,
    selected: Boolean, enabled: Boolean, wide: Boolean, scale: Float = 1f, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    var remoteFocused by remember { mutableStateOf(false) }
    Row(
        modifier.then(Modifier.onFocusChanged { remoteFocused = it.isFocused })
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected || remoteFocused)
                Brush.horizontalGradient(listOf(Color(0xFF11B7E8), Color(0xFF3476D8)))
            else Brush.horizontalGradient(listOf(Color(0x222B2140), Color(0x10131826))))
            .border(if (remoteFocused) 2.dp else if (selected) 1.4.dp else .7.dp,
                if (remoteFocused) Color.White else if (selected) Color(0xFF438EFF) else Color.White.copy(.10f), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .padding(horizontal = (if (wide) 10.8.dp else 7.2.dp) * scale * 0.5f, vertical = 4.5.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (wide) 4.dp else 3.dp)
    ) {
        Icon(icon, null, tint = if (enabled) Color.White else HayTextMuted.copy(.35f), modifier = Modifier.size((if (wide) 13.2.dp else 10.8.dp) * scale))
        Text(title, color = if (enabled) Color.White else HayTextMuted.copy(.35f),
            fontSize = (if (wide) 9.sp else 7.2.sp) * scale, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        Text(count.toString(), color = if (enabled) Color.White.copy(.80f) else HayTextMuted.copy(.30f),
            fontSize = (if (wide) 6.6.sp else 5.4.sp) * scale, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TopPill(icon: androidx.compose.ui.graphics.vector.ImageVector?, label: String, wide: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.onFocusChanged { focused = it.isFocused }
            .clip(CircleShape).background(if (focused) HayPurple.copy(alpha = .36f) else Color(0xD9101118))
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.White.copy(.13f), CircleShape)
            .clickable(onClick = onClick).focusable().padding(horizontal = if (wide) 16.dp else 9.dp, vertical = if (wide) 10.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(if (wide) 19.dp else 14.dp))
        Text(label, color = Color.White, fontSize = if (wide) 14.sp else 9.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun TopCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, wide: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.size(if (wide) 48.dp else 34.dp).onFocusChanged { focused = it.isFocused }
            .clip(CircleShape).background(if (focused) HayPurple.copy(alpha = .36f) else Color(0xD9101118))
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.White.copy(.13f), CircleShape)
            .clickable(onClick = onClick).focusable(),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(if (wide) 22.dp else 16.dp)) }
}

@Composable
private fun PlayerTopAction(
    icon: ImageVector,
    label: String,
    wide: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.height(if (wide) 34.dp else 27.dp)
            .clip(shape)
            .background(if (focused) HayPurple.copy(alpha = .42f) else Color(0xB80D101A))
            .border(if (focused) 1.5.dp else .8.dp,
                if (focused) Color.White else HayPurpleBright.copy(alpha = .42f), shape)
            .clickable(onClick = onClick)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .padding(horizontal = if (wide) 11.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(if (wide) 6.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = HayPurpleBright,
            modifier = Modifier.size(if (wide) 17.dp else 14.dp))
        Text(label, color = Color.White, fontSize = if (wide) 11.sp else 8.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun PlayerBottomControls(
    wide: Boolean,
    modifier: Modifier = Modifier,
    speed: Float,
    aspectLabel: String,
    onPip: () -> Unit,
    onEpg: () -> Unit,
    onMultiView: () -> Unit,
    onFavorite: () -> Unit,
    onAspect: () -> Unit,
    onSubtitles: () -> Unit,
    onAudio: () -> Unit,
    onSpeed: () -> Unit,
    onQuality: () -> Unit,
    onInfo: () -> Unit,
    onLibrary: () -> Unit,
    locked: Boolean,
    onLock: () -> Unit,
    onSettings: () -> Unit,
    live: Boolean = true
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (wide) 7.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Yardımcı kontroller: yayın bilgisi üst çubukta; alt sıra oynatma araçlarına ayrıldı.
        PlayerBottomIcon(Icons.Rounded.Star, "Favori", wide, onFavorite, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.Tv, aspectLabel, wide, onAspect, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.ClosedCaption, "Altyazı", wide, onSubtitles, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.Audiotrack, "Ses dili", wide, onAudio, enabled = !locked)
        PlayerSpeedButton(speed = speed, wide = wide, onClick = onSpeed, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.HighQuality, "Görüntü kalitesi", wide, onQuality, enabled = !locked)
        if (live) {
            PlayerBottomIcon(Icons.Rounded.EventNote, "EPG rehberi", wide, onEpg, enabled = !locked)
            PlayerBottomIcon(Icons.Rounded.GridView, "Çoklu ekran", wide, onMultiView, enabled = !locked)
        }
        PlayerBottomIcon(Icons.Rounded.PictureInPictureAlt, "Mini oynatıcı", wide, onPip, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.List, "Kütüphane / kanal listesi", wide, onLibrary, enabled = !locked)
        PlayerBottomIcon(if (locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
            if (locked) "Kontrol kilidini aç" else "Kontrolleri kilitle", wide, onLock)
        PlayerBottomIcon(Icons.Rounded.Info, "Bilgi", wide, onInfo, enabled = !locked)
        PlayerBottomIcon(Icons.Rounded.Settings, "Araçlar ve ayarlar", wide, onSettings, enabled = !locked)
    }
}

@Composable
private fun PlayerTransportButton(
    icon: ImageVector,
    description: String,
    wide: Boolean,
    largeSize: androidx.compose.ui.unit.Dp,
    compactSize: androidx.compose.ui.unit.Dp,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val size = if (wide) largeSize else compactSize
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.size(size)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) Brush.linearGradient(listOf(Color(0xFF7540B8), Color(0xFF34204F)))
                else Brush.linearGradient(listOf(Color(0x332C2340), Color(0x22101420))))
            .border(if (focused) 1.6.dp else .6.dp,
                if (focused) Color.White else Color.White.copy(.10f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Color.White,
            modifier = Modifier.size(if (wide) 24.dp else 18.dp))
    }
}

@Composable
private fun PlayerMuteButton(muted: Boolean, wide: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.size(if (wide) 30.dp else 24.dp)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) HayPurple.copy(alpha = .32f) else Color.Transparent)
            .border(if (focused) 1.4.dp else 0.dp, if (focused) Color.White else Color.Transparent, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Icon(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            if (muted) "Sesi aç" else "Sesi kapat", tint = Color.White,
            modifier = Modifier.size(if (wide) 21.dp else 17.dp))
    }
}

@Composable
private fun PlayerSpeedButton(speed: Float, wide: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    val size = if (wide) 34.dp else 27.dp
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.height(size).onFocusChanged { focused = it.isFocused }.clip(shape)
            .background(if (focused) HayPurple.copy(alpha = .36f) else Color.White.copy(alpha = .09f))
            .border(if (focused) 1.8.dp else 1.dp, if (focused) Color.White else Color.White.copy(alpha = .14f), shape)
            .clickable(enabled = enabled, onClick = onClick).focusable()
            .padding(horizontal = if (wide) 7.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(Icons.Rounded.Speed, "Oynatma hızı", tint = Color.White,
            modifier = Modifier.size(if (wide) 17.dp else 14.dp))
        Text(text = "Hız " + speed.toString() + "x", color = Color.White,
            fontSize = if (wide) 10.sp else 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PlayerBottomIcon(
    icon: ImageVector,
    description: String,
    wide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val size = if (wide) 28.dp else 23.dp
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier.size(size)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(Brush.linearGradient(if (focused) listOf(Color(0xFF7540B8), Color(0xFF34204F)) else listOf(Color.White.copy(.055f), Color.White.copy(.055f))))
            .border(if (focused) 1.3.dp else .6.dp,
                if (focused) Color.White else HayPurpleBright.copy(.18f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .focusable(),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Color.White,
            modifier = Modifier.size(if (wide) 18.dp else 14.dp))
    }
}

@Composable
private fun RailAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, wide: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(11.dp)
    Column(
        Modifier.fillMaxWidth().height(if (wide) 48.dp else 42.dp)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) HayPurple.copy(alpha = .30f) else Color.White.copy(alpha = .035f))
            .border(
                if (focused) 1.4.dp else .7.dp,
                if (focused) HayPurpleBright else Color.White.copy(alpha = .12f),
                shape
            )
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 2.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(if (wide) 27.dp else 23.dp).clip(CircleShape)
                .background(if (focused) HayPurple.copy(alpha = .48f) else Color.White.copy(alpha = .075f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(if (wide) 18.dp else 15.dp))
        }
        Text(
            label,
            color = if (focused) Color.White else HayTextMuted,
            fontSize = if (wide) 7.5.sp else 5.5.sp,
            fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun timeLabel(milliseconds: Long): String {
    val total = (milliseconds / 1000L).coerceAtLeast(0L)
    return String.format(Locale.getDefault(), "%02d:%02d", total / 60L, total % 60L)
}
 
@Composable
internal fun HayTvMultiViewDialog(
    entries: List<IptvEntry>,
    favoriteEntries: List<IptvEntry>,
    initialEntry: IptvEntry?,
    sourceNames: Map<String, String>,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var appInForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> appInForeground = true
                Lifecycle.Event.ON_STOP -> appInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val multiPrefs = remember(context) { context.getSharedPreferences("haytv_multiview", android.content.Context.MODE_PRIVATE) }
    var slotCount by remember { mutableIntStateOf(multiPrefs.getInt("slot_count", 2).coerceIn(2, 4)) }
    var maximizedSlot by remember { mutableIntStateOf(-1) }
    var focusedSlot by remember { mutableIntStateOf(0) }
    var refreshGeneration by remember { mutableIntStateOf(0) }
    val slotRefreshGenerations = remember { androidx.compose.runtime.mutableStateListOf(0, 0, 0, 0) }
    val slotFocusRequesters = remember { List(4) { FocusRequester() } }
    val selectedIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    var channelsRestored by remember { mutableStateOf(false) }
    var allMuted by remember(multiPrefs) { mutableStateOf(multiPrefs.getBoolean("all_muted", false)) }
    val mutedSlots = remember(multiPrefs) {
        androidx.compose.runtime.mutableStateListOf(*((0..3).map { index ->
            multiPrefs.getBoolean("slot_muted_$index", false)
        }).toTypedArray())
    }
    val slotVolumes = remember(multiPrefs) {
        androidx.compose.runtime.mutableStateListOf(*((0..3).map { index ->
            multiPrefs.getFloat("slot_volume_$index", 1f).coerceIn(0f, 1f)
        }).toTypedArray())
    }
    val slotResizeModes = remember(multiPrefs) {
        androidx.compose.runtime.mutableStateListOf(*((0..3).map { index ->
            multiPrefs.getInt("slot_resize_$index", 0).coerceIn(0, 2)
        }).toTypedArray())
    }
    fun entryKey(entry: IptvEntry): String = "${entry.sourceId}|${entry.id}"
    LaunchedEffect(entries, initialEntry?.sourceId, initialEntry?.id) {
        selectedIds.clear()
        val availableKeys = entries.map(::entryKey).toSet()
        val savedKeys = multiPrefs.getString("slot_channels", "").orEmpty()
            .split("\n").filter { it.isNotBlank() && it in availableKeys }
        val ordered = (listOfNotNull(initialEntry?.let(::entryKey)) + savedKeys + entries.map(::entryKey)).distinct()
        selectedIds.addAll(ordered.take(4))
        while (selectedIds.size < 4) selectedIds.add("")
        channelsRestored = true
    }
    LaunchedEffect(selectedIds.toList(), channelsRestored) {
        if (channelsRestored) multiPrefs.edit().putString("slot_channels", selectedIds.joinToString("\n")).apply()
    }
    LaunchedEffect(slotCount) {
        multiPrefs.edit().putInt("slot_count", slotCount).apply()
    }
    LaunchedEffect(slotVolumes.toList()) {
        multiPrefs.edit().apply {
            slotVolumes.forEachIndexed { index, volume -> putFloat("slot_volume_$index", volume.coerceIn(0f, 1f)) }
        }.apply()
    }
    LaunchedEffect(mutedSlots.toList()) {
        multiPrefs.edit().apply {
            mutedSlots.forEachIndexed { index, muted -> putBoolean("slot_muted_$index", muted) }
        }.apply()
    }
    LaunchedEffect(slotResizeModes.toList()) {
        multiPrefs.edit().apply {
            slotResizeModes.forEachIndexed { index, mode -> putInt("slot_resize_$index", mode.coerceIn(0, 2)) }
        }.apply()
    }
    LaunchedEffect(allMuted) {
        multiPrefs.edit().putBoolean("all_muted", allMuted).apply()
    }
    LaunchedEffect(focusedSlot, maximizedSlot, slotCount) {
        val targetSlot = (if (maximizedSlot >= 0) maximizedSlot else focusedSlot).coerceIn(0, slotCount - 1)
        delay(80)
        runCatching { slotFocusRequesters[targetSlot].requestFocus() }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF070910)) {
            Column(Modifier.fillMaxSize().padding(12.dp).focusGroup().onPreviewKeyEvent { event ->
                val key = event.nativeKeyEvent
                if (key.action == android.view.KeyEvent.ACTION_DOWN) {
                    val directSlot = when (key.keyCode) {
                        android.view.KeyEvent.KEYCODE_1 -> 0
                        android.view.KeyEvent.KEYCODE_2 -> 1
                        android.view.KeyEvent.KEYCODE_3 -> 2
                        android.view.KeyEvent.KEYCODE_4 -> 3
                        else -> -1
                    }
                    if (directSlot >= 0 && directSlot < slotCount) {
                        focusedSlot = directSlot
                        maximizedSlot = -1
                        slotFocusRequesters[directSlot].requestFocus()
                        true
                    } else false
                } else false
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("HAYTV • ÇOKLU EKRAN", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        Text("Pencereyi seç, kanal ata veya ekranları yer değiştir.", color = Color(0xFFB8BDCE), fontSize = 10.sp)
                    }
                    FilterChip(selected = slotCount == 2, onClick = { slotCount = 2; maximizedSlot = -1 }, label = { Text("2 ekran") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = slotCount == 3, onClick = { slotCount = 3; maximizedSlot = -1 }, label = { Text("3 ekran") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = slotCount == 4, onClick = { slotCount = 4; maximizedSlot = -1 }, label = { Text("4 ekran") })
                    TextButton(onClick = { refreshGeneration++ }) {
                        Text("Yayınları yenile", color = Color.White, fontSize = 10.sp)
                    }
                    TextButton(onClick = { allMuted = !allMuted }) {
                        Text(if (allMuted) "Tüm sesi aç" else "Tüm sesi kapat", color = if (allMuted) HayPurpleBright else Color.White, fontSize = 10.sp)
                    }
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Kapat", tint = Color.White) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("PENCEREYE GEÇ:", color = Color(0xFFB8BDCE), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    repeat(slotCount) { slot ->
                        FilterChip(
                            selected = focusedSlot == slot,
                            onClick = {
                                focusedSlot = slot
                                maximizedSlot = -1
                                slotFocusRequesters[slot].requestFocus()
                            },
                            label = { Text("Ekran ${slot + 1}", fontSize = 10.sp) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Kumandada 1–4 tuşlarıyla doğrudan geçiş", color = Color(0xFF9BA9BD), fontSize = 8.sp)
                }
                Spacer(Modifier.height(6.dp))
                val visibleSlots = if (maximizedSlot >= 0) listOf(maximizedSlot) else (0 until slotCount).toList()
                visibleSlots.chunked(2).forEach { rowSlots ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowSlots.forEach { slotIndex ->
                            key(slotIndex) {
                                val selectedId = selectedIds.getOrNull(slotIndex).orEmpty()
                                val entry = entries.firstOrNull { entryKey(it) == selectedId }
                                var menuOpen by remember { mutableStateOf(false) }
                                var pickerSearch by remember { mutableStateOf("") }
                                var pickerFavoritesOnly by remember { mutableStateOf(false) }
                                var swapMenuOpen by remember { mutableStateOf(false) }
                                var slotFocused by remember { mutableStateOf(false) }
                                var tileError by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableStateOf(false) }
                                var tileErrorMessage by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableStateOf("") }
                                var tileBuffering by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableStateOf(entry != null) }
                                var tileRetryCount by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableIntStateOf(0) }
                                var lastPositionMs by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableLongStateOf(-1L) }
                                var stalledSamples by remember(entry?.sourceId, entry?.id, entry?.streamUrl) { mutableIntStateOf(0) }
                                var trackMenuType by remember { mutableIntStateOf(C.TRACK_TYPE_UNKNOWN) }
                                var swipeDistance by remember { mutableFloatStateOf(0f) }
                                Column(Modifier.weight(1f).fillMaxHeight().focusGroup().clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151927))
                                    .border(if (slotFocused) 2.dp else 1.dp, if (slotFocused) HayPurpleBright else Color.White.copy(.15f), RoundedCornerShape(12.dp))
                                    .padding(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Row(Modifier.weight(1f)
                                            .focusRequester(slotFocusRequesters[slotIndex])
                                            
                                            .clickable { focusedSlot = slotIndex; menuOpen = true }
                                            .focusable()
                                            .onFocusChanged {
                                                slotFocused = it.isFocused
                                                if (it.isFocused) focusedSlot = slotIndex
                                            }
                                            .padding(5.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text("${slotIndex + 1}. " + (entry?.let { item ->
                                                val sourceLabel = sourceNames[item.sourceId].orEmpty()
                                                if (sourceLabel.isBlank()) item.name else item.name + " • " + sourceLabel
                                            } ?: "Boş pencere • Kanal seç"),
                                                color = Color.White, modifier = Modifier.weight(1f), maxLines = 1,
                                                overflow = TextOverflow.Ellipsis, fontSize = 11.sp)
                                            Icon(Icons.Rounded.ExpandMore, null, tint = Color.White)
                                        }
                                        TextButton(
                                            onClick = {
                                                focusedSlot = slotIndex
                                                maximizedSlot = if (maximizedSlot == slotIndex) -1 else slotIndex
                                                slotFocusRequesters[slotIndex].requestFocus()
                                            },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                        ) { Text(if (maximizedSlot == slotIndex) "Küçült" else "Büyüt", color = HayPurpleBright, fontSize = 9.sp) }
                                        Box {
                                            TextButton(
                                                onClick = { focusedSlot = slotIndex; swapMenuOpen = true },
                                                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)
                                            ) { Text("⇄", color = Color.White, fontSize = 15.sp) }
                                            DropdownMenu(expanded = swapMenuOpen, onDismissRequest = { swapMenuOpen = false; slotFocusRequesters[slotIndex].requestFocus() }) {
                                                (0 until slotCount).filter { it != slotIndex }.forEach { targetSlot ->
                                                    DropdownMenuItem(
                                                        text = { Text("${targetSlot + 1}. pencereyle değiştir") },
                                                        onClick = {
                                                            val current = selectedIds[slotIndex]
                                                            selectedIds[slotIndex] = selectedIds[targetSlot]
                                                            selectedIds[targetSlot] = current
                                                            focusedSlot = targetSlot
                                                            swapMenuOpen = false
                                                            slotFocusRequesters[targetSlot].requestFocus()
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        Box {
                                            var resizeMenuOpen by remember { mutableStateOf(false) }
                                            TextButton(
                                                onClick = { focusedSlot = slotIndex; resizeMenuOpen = true },
                                                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)
                                            ) { Text("Görünüm", color = if (slotResizeModes[slotIndex] == 0) Color.White else HayPurpleBright, fontSize = 9.sp) }
                                            DropdownMenu(
                                                expanded = resizeMenuOpen,
                                                onDismissRequest = { resizeMenuOpen = false; slotFocusRequesters[slotIndex].requestFocus() }
                                            ) {
                                                listOf("Sığdır", "Doldur", "Yakınlaştır").forEachIndexed { mode, label ->
                                                    DropdownMenuItem(
                                                        text = { Text(if (slotResizeModes[slotIndex] == mode) "✓ $label" else label) },
                                                        onClick = {
                                                            slotResizeModes[slotIndex] = mode
                                                            focusedSlot = slotIndex
                                                            resizeMenuOpen = false
                                                            slotFocusRequesters[slotIndex].requestFocus()
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                tileError = false
                                                tileErrorMessage = ""
                                                tileBuffering = entry != null
                                                tileRetryCount = 0
                                                stalledSamples = 0
                                                lastPositionMs = -1L
                                                slotRefreshGenerations[slotIndex]++
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, "Bu pencerenin yayınını yenile", tint = HayPurpleBright, modifier = Modifier.size(17.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                focusedSlot = slotIndex
                                                mutedSlots[slotIndex] = !mutedSlots[slotIndex]
                                                slotFocusRequesters[slotIndex].requestFocus()
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                if (mutedSlots[slotIndex]) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                                "Pencere sesini aç/kapat",
                                                tint = if (mutedSlots[slotIndex]) Color(0xFFFFB86B) else Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                if (slotIndex < selectedIds.size) selectedIds[slotIndex] = ""
                                                if (maximizedSlot == slotIndex) maximizedSlot = -1
                                                focusedSlot = slotIndex
                                                slotFocusRequesters[slotIndex].requestFocus()
                                            },
                                            contentPadding = PaddingValues(horizontal = 3.dp, vertical = 0.dp)
                                        ) { Text("×", color = Color(0xFFFF8A8A), fontSize = 16.sp) }
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false; pickerSearch = ""; pickerFavoritesOnly = false; slotFocusRequesters[slotIndex].requestFocus() }) {
                                        androidx.compose.material3.OutlinedTextField(
                                            value = pickerSearch,
                                            onValueChange = { pickerSearch = it },
                                            modifier = Modifier.width(260.dp).padding(horizontal = 10.dp),
                                            singleLine = true,
                                            placeholder = { Text("Kanal veya kaynak ara") }
                                        )
                                        FilterChip(
                                            selected = pickerFavoritesOnly,
                                            onClick = { pickerFavoritesOnly = !pickerFavoritesOnly },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            label = { Text("★ Favoriler (${favoriteEntries.size})") }
                                        )
                                        (if (pickerFavoritesOnly) favoriteEntries else entries).asSequence()
                                            .filter { candidate ->
                                                val candidateKey = entryKey(candidate)
                                                val available = candidateKey == selectedId || selectedIds.withIndex().none { (otherIndex, otherKey) ->
                                                    otherIndex != slotIndex && otherKey == candidateKey
                                                }
                                                val searchable = (candidate.name + " " + candidate.group + " " + sourceNames[candidate.sourceId].orEmpty())
                                                    .contains(pickerSearch.trim(), ignoreCase = true)
                                                available && searchable
                                            }
                                            .take(250)
                                            .forEach { candidate ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(sourceNames[candidate.sourceId]?.let { candidate.name + " • " + it } ?: candidate.name,
                                                            maxLines = 1)
                                                    },
                                                    onClick = {
                                                        selectedIds[slotIndex] = entryKey(candidate)
                                                        focusedSlot = slotIndex
                                                        menuOpen = false
                                                        pickerSearch = ""
                                                        pickerFavoritesOnly = false
                                                        slotFocusRequesters[slotIndex].requestFocus()
                                                    }
                                                )
                                            }
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().height(24.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("SES", color = Color(0xFFB8BDCE), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Slider(
                                            value = slotVolumes[slotIndex],
                                            onValueChange = {
                                                focusedSlot = slotIndex
                                                slotVolumes[slotIndex] = it
                                            },
                                            modifier = Modifier.weight(1f).height(22.dp),
                                            enabled = focusedSlot == slotIndex
                                        )
                                        Text("${(slotVolumes[slotIndex] * 100).toInt()}%", color = Color.White,
                                            fontSize = 9.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.End)
                                    }
                                    val streamPlayer = remember(entry?.sourceId, entry?.id, entry?.streamUrl, slotIndex, refreshGeneration, slotRefreshGenerations[slotIndex]) {
                                        entry?.let {
                                            ExoPlayer.Builder(context).build().apply {
                                                volume = if (!allMuted && slotIndex == focusedSlot && !mutedSlots[slotIndex]) slotVolumes[slotIndex] else 0f
                                                setMediaItem(MediaItem.fromUri(it.streamUrl))
                                                playWhenReady = appInForeground
                                                prepare()
                                            }
                                        }
                                    }
                                    LaunchedEffect(streamPlayer, focusedSlot, slotIndex, mutedSlots[slotIndex], slotVolumes[slotIndex], allMuted) {
                                        streamPlayer?.volume = if (!allMuted && slotIndex == focusedSlot && !mutedSlots[slotIndex]) slotVolumes[slotIndex] else 0f
                                    }
                                    LaunchedEffect(streamPlayer, appInForeground) {
                                        streamPlayer?.playWhenReady = appInForeground
                                    }
                                    LaunchedEffect(streamPlayer, tileError, tileRetryCount, appInForeground) {
                                        val retryUrl = entry?.streamUrl
                                        if (tileError && streamPlayer != null && retryUrl != null && tileRetryCount < 3 && appInForeground) {
                                            delay(1200L * (tileRetryCount + 1))
                                            if (appInForeground) {
                                                tileRetryCount += 1
                                                tileError = false
                                                tileErrorMessage = ""
                                                tileBuffering = true
                                                lastPositionMs = -1L
                                                stalledSamples = 0
                                                streamPlayer.setMediaItem(MediaItem.fromUri(retryUrl))
                                                streamPlayer.playWhenReady = true
                                                streamPlayer.prepare()
                                            }
                                        }
                                    }
                                    LaunchedEffect(streamPlayer, appInForeground, tileBuffering) {
                                        if (streamPlayer != null && entry != null && appInForeground && tileBuffering) {
                                            delay(45_000L)
                                            if (appInForeground && tileBuffering &&
                                                streamPlayer.playbackState == Player.STATE_BUFFERING) {
                                                tileError = true
                                            }
                                        }
                                    }
                                    LaunchedEffect(streamPlayer) {
                                        while (streamPlayer != null) {
                                            delay(10_000L)
                                            val activePlayer = streamPlayer ?: break
                                            if (appInForeground && activePlayer.isPlaying && activePlayer.playbackState == Player.STATE_READY) {
                                                val position = activePlayer.currentPosition
                                                if (lastPositionMs >= 0L && position <= lastPositionMs) {
                                                    stalledSamples += 1
                                                } else {
                                                    stalledSamples = 0
                                                }
                                                lastPositionMs = position
                                                if (stalledSamples >= 3) {
                                                    stalledSamples = 0
                                                    tileError = true
                                                }
                                            } else {
                                                lastPositionMs = activePlayer.currentPosition
                                                stalledSamples = 0
                                            }
                                        }
                                    }
                                    DisposableEffect(streamPlayer) {
                                        val listener = object : Player.Listener {
                                            override fun onPlayerError(error: PlaybackException) {
                                                tileError = true
                                                val detail = error.message.orEmpty().lowercase(Locale.ROOT)
                                                tileErrorMessage = when {
                                                    detail.contains("behind live window") -> "Canlı yayın akışı yenilenmeli."
                                                    detail.contains("404") || detail.contains("403") || detail.contains("http") ->
                                                        "Yayın kaynağına erişilemiyor."
                                                    detail.contains("decoder") || detail.contains("decode") ->
                                                        "Bu yayın biçimi cihazda açılamıyor."
                                                    detail.contains("timeout") || detail.contains("timed out") ->
                                                        "Bağlantı zaman aşımına uğradı."
                                                    else -> "Yayın oynatılamadı. Kaynağı veya internet bağlantısını kontrol edin."
                                                }
                                                tileBuffering = false
                                            }
                                            override fun onPlaybackStateChanged(playbackState: Int) {
                                                when (playbackState) {
                                                    Player.STATE_BUFFERING -> { tileBuffering = true; tileError = false }
                                                    Player.STATE_READY -> { tileBuffering = false; tileError = false }
                                                    Player.STATE_IDLE -> tileBuffering = false
                                                }
                                            }
                                        }
                                        streamPlayer?.addListener(listener)
                                        onDispose {
                                            streamPlayer?.removeListener(listener)
                                            streamPlayer?.release()
                                        }
                                    }
                                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black)
                                        .pointerInput(slotIndex) {
                                            detectTapGestures(
                                                onTap = {
                                                    focusedSlot = slotIndex
                                                    slotFocusRequesters[slotIndex].requestFocus()
                                                },
                                                onDoubleTap = {
                                                    focusedSlot = slotIndex
                                                    maximizedSlot = if (maximizedSlot == slotIndex) -1 else slotIndex
                                                    slotFocusRequesters[slotIndex].requestFocus()
                                                }
                                            )
                                        }
                                        .pointerInput(slotIndex, entry?.sourceId, entry?.id, entries) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { swipeDistance = 0f },
                                                onHorizontalDrag = { _, amount -> swipeDistance += amount },
                                                onDragEnd = {
                                                    if (kotlin.math.abs(swipeDistance) > 55f) {
                                                        val currentIndex = entries.indexOfFirst { entryKey(it) == selectedIds[slotIndex] }
                                                        val direction = if (swipeDistance < 0f) 1 else -1
                                                        val available = entries.withIndex().filter { (_, candidate) ->
                                                            selectedIds.withIndex().none { (otherIndex, key) ->
                                                                otherIndex != slotIndex && key == entryKey(candidate)
                                                            }
                                                        }
                                                        val directional = available.filter { (index, _) ->
                                                            currentIndex < 0 || if (direction > 0) index > currentIndex else index < currentIndex
                                                        }
                                                        // Channel swipe wraps at the end of the list instead of silently doing nothing.
                                                        val next = (if (direction > 0) directional.firstOrNull() else directional.lastOrNull())
                                                            ?: if (direction > 0) available.firstOrNull() else available.lastOrNull()
                                                        if (next != null && entryKey(next.value) != selectedIds[slotIndex]) {
                                                            selectedIds[slotIndex] = entryKey(next.value)
                                                            focusedSlot = slotIndex
                                                            slotFocusRequesters[slotIndex].requestFocus()
                                                        }
                                                    }
                                                    swipeDistance = 0f
                                                },
                                                onDragCancel = { swipeDistance = 0f }
                                            )
                                        }) {
                                        AndroidView(
                                            factory = { viewContext ->
                                                PlayerView(viewContext).apply {
                                                    this.player = streamPlayer
                                                    useController = false
                                                    resizeMode = when (slotResizeModes[slotIndex]) {
                                                        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                                        2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                    }
                                                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                                                }
                                            },
                                            update = {
                                                it.player = streamPlayer
                                                it.resizeMode = when (slotResizeModes[slotIndex]) {
                                                    1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                                    2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Row(
                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                                .background(Color(0xCC080B14), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(Modifier.size(6.dp).background(
                                                when {
                                                    tileError -> Color(0xFFFF6262)
                                                    tileBuffering -> Color(0xFFFFC857)
                                                    entry == null -> Color.Gray
                                                    else -> Color(0xFF39D6A5)
                                                }, CircleShape
                                            ))
                                            Text(
                                                when {
                                                    tileError -> "Bağlantı hatası"
                                                    tileBuffering -> "Bağlanıyor"
                                                    entry == null -> "Boş"
                                                    else -> "Yayında"
                                                },
                                                color = Color.White, fontSize = 9.sp
                                            )
                                        }
                                        if (entry != null) {
                                            Text(
                                                when {
                                                    allMuted || mutedSlots[slotIndex] -> "SESSİZ"
                                                    focusedSlot == slotIndex -> "SES AKTİF"
                                                    else -> "SESSİZ"
                                                },
                                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                                                    .background(Color(0xCC080B14), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                                color = if (!allMuted && !mutedSlots[slotIndex] && focusedSlot == slotIndex)
                                                    Color(0xFF39D6A5) else Color(0xFFFFB86B),
                                                fontSize = 9.sp, fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (entry != null && streamPlayer != null) {
                                        Row(
                                            modifier = Modifier.align(Alignment.BottomStart)
                                                .padding(6.dp)
                                                .background(Color(0xCC080B14), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            listOf(
                                                Triple(C.TRACK_TYPE_AUDIO, "Ses", Icons.Rounded.VolumeUp),
                                                Triple(C.TRACK_TYPE_TEXT, "Altyazı", Icons.Rounded.Subtitles),
                                                Triple(C.TRACK_TYPE_VIDEO, "Kalite", Icons.Rounded.HighQuality)
                                            ).forEach { (type, label, icon) ->
                                                Box {
                                                    TextButton(
                                                        onClick = {
                                                            focusedSlot = slotIndex
                                                            trackMenuType = if (trackMenuType == type) C.TRACK_TYPE_UNKNOWN else type
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                                                    ) {
                                                        Icon(icon, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(label, color = Color.White, fontSize = 9.sp)
                                                    }
                                                    DropdownMenu(
                                                        expanded = trackMenuType == type,
                                                        onDismissRequest = { trackMenuType = C.TRACK_TYPE_UNKNOWN }
                                                    ) {
                                                        if (type == C.TRACK_TYPE_TEXT) {
                                                            DropdownMenuItem(
                                                                text = { Text("Altyazı kapalı") },
                                                                onClick = {
                                                                    streamPlayer?.let { active ->
                                                                        active.trackSelectionParameters = active.trackSelectionParameters
                                                                            .buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                                            .clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
                                                                    }
                                                                    trackMenuType = C.TRACK_TYPE_UNKNOWN
                                                                }
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text("Otomatik") },
                                                            onClick = {
                                                                streamPlayer?.let { active ->
                                                                    active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
                                                                        .setTrackTypeDisabled(type, false)
                                                                        .clearOverridesOfType(type).build()
                                                                }
                                                                trackMenuType = C.TRACK_TYPE_UNKNOWN
                                                            }
                                                        )
                                                        streamPlayer?.currentTracks?.groups?.forEach { group ->
                                                            if (group.type == type) {
                                                                for (trackIndex in 0 until group.length) {
                                                                    if (!group.isTrackSupported(trackIndex)) continue
                                                                    val format = group.getTrackFormat(trackIndex)
                                                                    val optionLabel = when (type) {
                                                                        C.TRACK_TYPE_VIDEO -> buildString {
                                                                            append(if (format.height > 0) "${format.height}p" else "Video")
                                                                            if (format.bitrate > 0) append(" • ${format.bitrate / 1000} kbps")
                                                                        }
                                                                        else -> listOfNotNull(
                                                                            format.language?.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT),
                                                                            format.label?.takeIf { it.isNotBlank() }
                                                                        ).joinToString(" • ").ifBlank { if (type == C.TRACK_TYPE_AUDIO) "Ses" else "Altyazı" }
                                                                    }
                                                                    DropdownMenuItem(
                                                                        text = { Text(optionLabel) },
                                                                        onClick = {
                                                                            streamPlayer?.let { active ->
                                                                                active.trackSelectionParameters = active.trackSelectionParameters.buildUpon()
                                                                                    .setTrackTypeDisabled(type, false)
                                                                                    .clearOverridesOfType(type)
                                                                                    .addOverride(TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex)))
                                                                                    .build()
                                                                            }
                                                                            trackMenuType = C.TRACK_TYPE_UNKNOWN
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        }
                                        if (tileError) {
                                            Column(
                                                modifier = Modifier.align(Alignment.Center)
                                                    .background(Color(0xE67A1824), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    if (tileRetryCount >= 3) "Yayın açılamadı • 3/3" else "Yeniden bağlanıyor • $tileRetryCount/3",
                                                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                                                )
                                                if (tileErrorMessage.isNotBlank()) {
                                                    Text(tileErrorMessage, color = Color.White.copy(.78f), fontSize = 9.sp,
                                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                                if (tileRetryCount >= 3) {
                                                    TextButton(
                                                        onClick = {
                                                            tileError = false
                                                            tileErrorMessage = ""
                                                            tileRetryCount = 0
                                                            tileBuffering = true
                                                            lastPositionMs = -1L
                                                            stalledSamples = 0
                                                            streamPlayer?.let { active ->
                                                                entry?.streamUrl?.let { url ->
                                                                    active.stop()
                                                                    active.setMediaItem(MediaItem.fromUri(url))
                                                                    active.prepare()
                                                                    active.playWhenReady = appInForeground
                                                                }
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                                    ) { Text("Tekrar dene", color = Color.White, fontSize = 11.sp) }
                                                }
                                            }
                                        } else if (tileBuffering && entry != null) {
                                            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CircularProgressIndicator(Modifier.size(24.dp), color = HayPurpleBright, strokeWidth = 2.dp)
                                                Text("Yayın yükleniyor", color = Color.White.copy(.85f), fontSize = 10.sp)
                                            }
                                        } else if (entry == null) {
                                            Text("Kanal seçilmedi", color = Color.White.copy(.65f), fontSize = 11.sp,
                                                modifier = Modifier.align(Alignment.Center))
                                        }
                                    }
                                }
                            }
                        }
                        if (rowSlots.size == 1 && maximizedSlot < 0) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}