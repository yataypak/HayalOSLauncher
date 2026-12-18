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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
    val playerFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val focusManager = LocalFocusManager.current
    val isTelevisionDevice = remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) }
    val playerRootFocusRequester = remember { FocusRequester() }
    val topSourceFocusRequester = remember { FocusRequester() }
    val epgCloseFocusRequester = remember { FocusRequester() }
    var remoteNavigationPulse by remember { mutableIntStateOf(0) }
    var remoteChannelDigits by remember { mutableStateOf("") }
    val consumedPlaybackKeys = remember { mutableSetOf<Int>() }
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
    var bufferProfile by remember { mutableStateOf(IptvPreferences.bufferProfile(context)) }
    val initialBufferProfile = remember { bufferProfile }
    var autoRecover by remember { mutableStateOf(IptvPreferences.autoReconnect(context)) }
    val player = remember(context) {
        val buffer = when (initialBufferProfile) {
            "fast" -> intArrayOf(2_000, 12_000, 500, 1_000)
            "stable" -> intArrayOf(30_000, 90_000, 2_500, 5_000)
            else -> intArrayOf(15_000, 50_000, 1_500, 3_000)
        }
        ExoPlayer.Builder(context)
            .setLoadControl(androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(buffer[0], buffer[1], buffer[2], buffer[3]).build())
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpDataSourceFactory)))
            .setAudioAttributes(androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .setHandleAudioBecomingNoisy(true)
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
    var epgSnapshot by remember { mutableStateOf<Pair<IptvSource, List<IptvProgram>>?>(null) }
    val epgCache = remember { linkedMapOf<IptvSource, Pair<Long, List<IptvProgram>>>() }
    var epgRefreshSignal by remember { mutableIntStateOf(0) }
    var epgLoading by remember { mutableStateOf(false) }
    var epgError by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var startupRemaining by remember { mutableIntStateOf(0) }
    var controlsHideSeconds by remember { mutableIntStateOf(prefs.getInt("controls_hide_seconds", 8).coerceIn(0, 60)) }
    var manualSelectionGeneration by remember { mutableIntStateOf(0) }
    var browseFocusSignal by remember { mutableIntStateOf(0) }
    var categoryDialog by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf("") }
    var playbackError by remember { mutableStateOf("") }
    var playbackStatsDialog by remember { mutableStateOf(false) }
    var recordingsDialog by remember { mutableStateOf(false) }
    var recordings by remember { mutableStateOf<List<HayTvRecording>>(emptyList()) }
    var recordingDelete by remember { mutableStateOf<HayTvRecording?>(null) }
    var recordingRevision by remember { mutableIntStateOf(0) }
    LaunchedEffect(recordingsDialog, recordingRevision) {
        if (recordingsDialog) recordings = withContext(Dispatchers.IO) { HayTvRecordings.list(context) }
    }
    var playbackStats by remember { mutableStateOf("") }
    var playbackErrorCode by remember { mutableStateOf("") }
    var seekSeconds by remember { mutableIntStateOf(prefs.getInt("seek_seconds", 10).coerceIn(5, 60)) }
    var trackDialogType by remember { mutableIntStateOf(C.TRACK_TYPE_UNKNOWN) }
    var trackDialogTitle by remember { mutableStateOf("") }
    var trackChoices by remember { mutableStateOf<List<HayTvTrackChoice>>(emptyList()) }
    var reconnectAttempts by remember { mutableIntStateOf(0) }
    var reconnectJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var playbackRequested by remember { mutableStateOf(true) }
    val latestPlaybackRequested = rememberUpdatedState(playbackRequested)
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
    var fullGuideDialog by remember { mutableStateOf(false) }
    var fullGuideSearch by remember { mutableStateOf("") }
    var guideDayOffset by remember { mutableIntStateOf(0) }
    var guideSearch by remember { mutableStateOf("") }
    var settingsDialog by remember { mutableStateOf(false) }
    var quickMenuDialog by remember { mutableStateOf(false) }
    var backupDialog by remember { mutableStateOf(false) }
    var multiViewDialog by remember { mutableStateOf(false) }
    val remoteLongOnlyKeys = LocalRemoteLongPressKeys.current
    var keyCaptureAction by remember { mutableStateOf<String?>(null) }
    var remotePressMode by remember { mutableStateOf("short") }
    var remoteProfile by remember { mutableStateOf(prefs.getString("remote_active_profile", "tv").orEmpty().takeIf { it in listOf("tv", "box", "universal", "gamepad") } ?: "tv") }
    var remoteLongMs by remember { mutableStateOf(prefs.getInt("remote_long_ms", 550).coerceIn(350, 1200)) }
    var remoteDoubleMs by remember { mutableStateOf(prefs.getInt("remote_double_ms", 300).coerceIn(200, 600)) }
    var remoteAutoDetect by remember { mutableStateOf(prefs.getBoolean("remote_auto_detect", false)) }
    var remoteJoystickEnabled by remember { mutableStateOf(prefs.getBoolean("remote_joystick_enabled", true)) }
    var remoteJoystickThreshold by remember { mutableStateOf(prefs.getFloat("remote_joystick_threshold", .60f).coerceIn(.40f, .85f)) }
    var remoteBackupStatus by remember { mutableStateOf("") }
    var remoteResetConfirm by remember { mutableStateOf(false) }
    var remoteTestMode by remember { mutableStateOf(false) }
    var remoteTestResult by remember { mutableStateOf("Henüz tuşa basılmadı.") }
    val remotePendingTaps = remember { mutableMapOf<Int, kotlinx.coroutines.Job>() }
    val remoteHandledLong = remember { mutableSetOf<Int>() }
    val remoteActiveKeys = remember { mutableSetOf<Int>() }
    var capturedRemoteKeyCode by remember { mutableIntStateOf(-1) }
    var remoteKeyMappings by remember { mutableStateOf<Map<String, Int>>(runCatching {
        prefs.getString("remote_key_mappings", "").orEmpty().split(";")
            .mapNotNull { part ->
                val pair = part.split(":", limit = 2)
                val action = pair.getOrNull(0)?.takeIf { it.isNotBlank() }
                val code = pair.getOrNull(1)?.toIntOrNull()
                if (action != null && code != null && code > 0) action to code else null
            }
            .distinctBy { (key, code) -> key.substringBefore("/", "short") to code }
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
    var sourcePortalProfile by remember { mutableStateOf(HayTvPortalProfile()) }
    var portalTestReport by remember { mutableStateOf<String?>(null) }
    fun testPortal(source: IptvSource) {
        scope.launch {
            portalTestReport = "Portal bağlantısı kontrol ediliyor…"
            portalTestReport = try { withContext(Dispatchers.IO) { IptvRepository.portalDiagnostics(source) } }
            catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
            catch (_: Exception) { "Portal bağlantısı başarısız. Adresi, yetkili MAC/cihaz bilgilerini ve ağ bağlantısını kontrol edin." }
        }
    }
    var sourceUrl by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { prefs.edit().remove("source_url").apply() }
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
    var subtitleTextSize by remember { mutableFloatStateOf(prefs.getFloat("subtitle_text_size", 18f).coerceIn(12f, 32f)) }
    var subtitleTextColor by remember { mutableIntStateOf(prefs.getInt("subtitle_text_color", android.graphics.Color.WHITE)) }
    var infoPanelPosition by remember { mutableStateOf(prefs.getString("info_panel_position", "left") ?: "left") }
    var infoPanelScale by remember { mutableFloatStateOf(prefs.getFloat("info_panel_scale", 1f).coerceIn(.8f, 1.2f)) }
    var playerControlsLocked by remember { mutableStateOf(false) }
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
    LaunchedEffect(controlsVisible, browseChannelIndex, remoteNavigationPulse, toolsDrawer, libraryDialog, sourceListDialog, searchDialog, epgDialog, settingsDialog, quickMenuDialog, multiViewDialog, categoryDialog, sourceCenterVisible, sourceDialog, controlsHideSeconds, playbackStatsDialog, fullGuideDialog, recordingsDialog) {
        if (controlsVisible && !toolsDrawer && !libraryDialog && !sourceListDialog && !searchDialog && !categoryDialog && !sourceCenterVisible && !sourceDialog &&
            !epgDialog && !settingsDialog && !quickMenuDialog && !multiViewDialog && !playbackStatsDialog && !fullGuideDialog && !recordingsDialog) {
            if (controlsHideSeconds > 0) {
                delay(controlsHideSeconds * 1000L)
                controlsVisible = false
            }
        }
    }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var radioNowPlaying by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf("--:--") }
    var lastResumeSavedBucket by remember { mutableLongStateOf(-1L) }
    val pendingHomeOpen = remember(context) { IptvHomeContentRepository.consumePendingOpen(context) }

    val currentChannel = channels.getOrNull(channelIndex)
    val entryPlaybackKey = currentChannel?.let { "${it.sourceId}|${it.id}" }.orEmpty()
    var externalSubtitle by remember(entryPlaybackKey) { mutableStateOf<Pair<android.net.Uri, String>?>(null) }
    var subtitleResumePosition by remember(entryPlaybackKey) { mutableStateOf<Long?>(null) }
    val latestSubtitleKey = rememberUpdatedState(entryPlaybackKey)
    var subtitlePickKey by remember { mutableStateOf("") }
    val externalSubtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && subtitlePickKey == latestSubtitleKey.value) {
            val name = runCatching { context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } }.getOrNull().orEmpty()
            val mime = when (name.substringAfterLast(".").lowercase(Locale.ROOT)) {
                "srt" -> androidx.media3.common.MimeTypes.APPLICATION_SUBRIP
                "ass", "ssa" -> androidx.media3.common.MimeTypes.TEXT_SSA
                "vtt" -> androidx.media3.common.MimeTypes.TEXT_VTT
                "ttml", "dfxp" -> androidx.media3.common.MimeTypes.APPLICATION_TTML
                else -> context.contentResolver.getType(uri)?.takeIf { it in setOf(androidx.media3.common.MimeTypes.APPLICATION_SUBRIP, androidx.media3.common.MimeTypes.TEXT_SSA, androidx.media3.common.MimeTypes.TEXT_VTT, androidx.media3.common.MimeTypes.APPLICATION_TTML) }
            }
            if (mime == null) playbackError = "Desteklenen altyazılar: SRT, ASS, SSA, VTT, TTML."
            else {
                subtitleResumePosition = player.currentPosition.coerceAtLeast(0L)
                externalSubtitle = uri to mime
            }
        }
    }
    var archiveSelection by remember(entryPlaybackKey) { mutableStateOf<Pair<String, String>?>(null) }
    val selectedPortalSource = sources.firstOrNull { it.id == currentChannel?.sourceId }
    val needsPortalResolution = currentChannel != null && currentChannel.kind != "series" && selectedPortalSource?.type in setOf("stalker", "stremio")
    var resolvedPortalEntry by remember(entryPlaybackKey, selectedPortalSource) { mutableStateOf<IptvEntry?>(null) }
    var portalResolutionAttempt by remember(entryPlaybackKey) { mutableIntStateOf(0) }
    var portalAutoRefreshed by remember(entryPlaybackKey) { mutableStateOf(false) }
    var portalResolving by remember(entryPlaybackKey) { mutableStateOf(false) }
    var unlockedPlaybackKey by remember { mutableStateOf("") }
    val mayPlaySelectedEntry = entryPlaybackKey !in lockedChannelKeys || unlockedPlaybackKey == entryPlaybackKey
    LaunchedEffect(entryPlaybackKey, selectedPortalSource, portalResolutionAttempt, mayPlaySelectedEntry) {
        val item = currentChannel ?: return@LaunchedEffect
        val source = selectedPortalSource ?: return@LaunchedEffect
        if (!needsPortalResolution || !mayPlaySelectedEntry) return@LaunchedEffect
        resolvedPortalEntry = null
        portalResolving = true
        try { resolvedPortalEntry = resolveHayTvStream(source, item) }
        catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
        catch (_: Exception) { sourceError = "Portal yayın bağlantısı alınamadı. Hesap yetkisini ve ağı kontrol edin." }
        finally { portalResolving = false }
    }
    val playableEntry = if (needsPortalResolution) resolvedPortalEntry else currentChannel
    var alternateIndex by remember(entryPlaybackKey, playableEntry?.streamUrl) { mutableIntStateOf(0) }
    val playbackUrls = listOfNotNull(playableEntry?.streamUrl?.takeIf { it.isNotBlank() }) + playableEntry?.alternateUrls.orEmpty()
    var localTimeshiftEnabled by remember(entryPlaybackKey) { mutableStateOf(false) }
    var recordingActive by remember(entryPlaybackKey) { mutableStateOf(false) }
    var localTimeshiftUrl by remember(entryPlaybackKey) { mutableStateOf<String?>(null) }
    val providerPlaybackUrl = playbackUrls.getOrNull(alternateIndex).orEmpty()
    val activePlaybackUrl = localTimeshiftUrl ?: archiveSelection?.first ?: providerPlaybackUrl
    val localTimeshiftSource = sources.firstOrNull { it.id == currentChannel?.sourceId }
    val canLocalTimeshift = currentChannel?.kind == "live" && currentChannel?.let(::hayIsRadioEntry) != true && archiveSelection == null &&
        (localTimeshiftSource?.type == "hls" || currentChannel?.versionLabel.equals("HLS", true) || providerPlaybackUrl.substringBefore('?').endsWith(".m3u8", true))
    LaunchedEffect(recordingActive, entryPlaybackKey, providerPlaybackUrl, archiveSelection, mayPlaySelectedEntry, entryPlaybackKey in lockedChannelKeys) {
        if (!recordingActive) return@LaunchedEffect
        if (!canLocalTimeshift || !mayPlaySelectedEntry || entryPlaybackKey in lockedChannelKeys || currentChannel == null) { recordingActive = false; return@LaunchedEffect }
        try {
            HayTvLocalTimeshift(context, providerPlaybackUrl, localTimeshiftSource,
                maxWindowSeconds = 7200, maxBytes = 2L * 1024 * 1024 * 1024, recordingTitle = currentChannel.name).record { }
        } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
        catch (_: Exception) { android.widget.Toast.makeText(context, "Kayıt durdu. Varsa tamamlanan bölümler Kayıtlarım bölümünde saklandı.", android.widget.Toast.LENGTH_LONG).show() }
        finally { recordingActive = false; recordingRevision += 1 }
    }
    LaunchedEffect(localTimeshiftEnabled, entryPlaybackKey, providerPlaybackUrl, archiveSelection, mayPlaySelectedEntry) {
        if (!localTimeshiftEnabled || !canLocalTimeshift || !mayPlaySelectedEntry) { localTimeshiftUrl = null; return@LaunchedEffect }
        try {
            HayTvLocalTimeshift(context, providerPlaybackUrl, localTimeshiftSource).record { url -> localTimeshiftUrl = url }
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (e: Exception) {
            localTimeshiftUrl = null
            localTimeshiftEnabled = false
            android.widget.Toast.makeText(context, "Yerel Timeshift başlatılamadı veya durdu: " + (e.message?.takeIf { !it.contains("://") } ?: "Yayın hatası"), android.widget.Toast.LENGTH_LONG).show()
        }
    }
    DisposableEffect(playerLifecycleOwner, entryPlaybackKey) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { recordingActive = false; localTimeshiftEnabled = false; localTimeshiftUrl = null }
        }
        playerLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { playerLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val latestLocalTimeshiftFailure = rememberUpdatedState<() -> Boolean> {
        if (localTimeshiftUrl != null) {
            localTimeshiftUrl = null
            localTimeshiftEnabled = false
            true
        } else false
    }
    val latestAlternate = rememberUpdatedState<() -> Boolean> {
        if (archiveSelection == null && !localTimeshiftEnabled && alternateIndex + 1 < playbackUrls.size) {
            alternateIndex += 1
            true
        } else false
    }
    val youtubeVideoId = remember(activePlaybackUrl) {
        extractYouTubeVideoId(activePlaybackUrl)
    }
    fun activePlayerIsPlaying(): Boolean = if (youtubeVideoId != null) youtubeIsPlaying else player.isPlaying
    fun playActivePlayer() {
        playbackRequested = true
        if (youtubeVideoId != null) { youtubePlayer?.play(); youtubeIsPlaying = true } else player.play()
    }
    fun pauseActivePlayer() {
        playbackRequested = false
        reconnectJob?.cancel(); reconnectJob = null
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
    fun togglePlayback() { if (playbackRequested) pauseActivePlayer() else playActivePlayer() }
    val latestPlayerPosition = rememberUpdatedState(if (youtubeVideoId != null) (youtubeCurrentSecond * 1000f).toLong() else player.currentPosition.coerceAtLeast(0L))
    val latestYoutubeId = rememberUpdatedState(youtubeVideoId)
    val latestYoutubeSecond = rememberUpdatedState(youtubeCurrentSecond)
    val latestYoutubePlaying = rememberUpdatedState(youtubeIsPlaying)
    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id) { radioNowPlaying = "" }
    fun openTrackPicker(type: Int, title: String) {
        val choices = buildList {
            add(HayTvTrackChoice(-1, -1, "Otomatik"))
            if (type == C.TRACK_TYPE_TEXT) add(HayTvTrackChoice(-2, -1, "Altyazıyı kapat"))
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
            else if (type == C.TRACK_TYPE_TEXT) "Bu yayında seçilebilir altyazı bulunamadı."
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
    val currentChannelIdForRetry = rememberUpdatedState(currentChannel?.let { "${it.sourceId}|${it.id}|$activePlaybackUrl" })
    val currentChannelForTracks = rememberUpdatedState(currentChannel)
    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id, activePlaybackUrl) {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
    }
    val isLiveContent = currentChannel?.kind == "live" && currentChannel?.let(::hayIsRadioEntry) != true
    val guideSource = if (isLiveContent) sources.firstOrNull { it.id == currentChannel?.sourceId } else null
    val programs = epgSnapshot?.takeIf { it.first == guideSource }?.second ?: initialPrograms.orEmpty().filter { it.sourceId == guideSource?.id }
    LaunchedEffect(guideSource, epgRefreshSignal) {
        val source = guideSource
        epgLoading = false
        epgError = ""
        epgSnapshot = null
        if (source == null) return@LaunchedEffect
        while (true) {
            val cached = epgCache[source]
            val age = cached?.let { android.os.SystemClock.elapsedRealtime() - it.first } ?: Long.MAX_VALUE
            if (cached != null) epgSnapshot = source to cached.second
            if (age >= 15 * 60_000L) {
                epgLoading = true
                try {
                    val loaded = withContext(Dispatchers.IO) { loadHayTvEpg(source) }
                        .filter { it.endMillis > System.currentTimeMillis() - 7 * 24 * 60 * 60_000L && it.endMillis > it.startMillis }
                        .distinctBy { Triple(it.channelId, it.startMillis, it.endMillis) }
                    if (loaded.isNotEmpty()) {
                        epgCache.remove(source)
                        epgCache[source] = android.os.SystemClock.elapsedRealtime() to loaded
                        while (epgCache.size > 4) epgCache.remove(epgCache.keys.first())
                        epgSnapshot = source to loaded
                        epgError = ""
                    } else epgError = "Kaynak program bilgisi döndürmedi."
                } catch (cancel: kotlinx.coroutines.CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    epgError = "Program rehberi yüklenemedi."
                } finally {
                    epgLoading = false
                }
            }
            delay(if (epgError.isNotBlank()) 2 * 60_000L else 15 * 60_000L)
        }
    }
    val epgIndex = remember(programs) { programs.groupBy { it.channelId.trim().lowercase(Locale.ROOT) } }
    val epgNameIndex = remember(epgIndex) { epgIndex.keys.groupBy { key -> key.filter(Char::isLetterOrDigit) } }
    val channelPrograms = remember(epgIndex, currentChannel?.sourceId, currentChannel?.id, currentChannel?.epgId, currentChannel?.name) {
        val entry = currentChannel
        if (entry == null) emptyList() else {
            val exact = listOf(entry.epgId, entry.id).filter { it.isNotBlank() }.distinct().flatMap { epgIndex[it.trim().lowercase(Locale.ROOT)].orEmpty() }
            val matched = if (exact.isNotEmpty()) exact else epgNameIndex[entry.name.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)].orEmpty().flatMap { epgIndex[it].orEmpty() }
            matched.distinctBy { Triple(it.channelId, it.startMillis, it.endMillis) }.sortedBy { it.startMillis }
        }
    }
    val guideNow = System.currentTimeMillis()
    val currentProgram = channelPrograms.firstOrNull { it.startMillis <= guideNow && it.endMillis > guideNow }
    val nextProgram = channelPrograms.firstOrNull { it.startMillis > guideNow }
    val guideProgramItems = channelPrograms.filter { it.endMillis > guideNow }.take(4)
    val guideDayStart = remember(guideDayOffset, clock.substringBefore(":")) {
        java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0); add(java.util.Calendar.DAY_OF_YEAR, guideDayOffset) }.timeInMillis
    }
    val guideDayEnd = remember(guideDayStart) { java.util.Calendar.getInstance().apply { timeInMillis = guideDayStart; add(java.util.Calendar.DAY_OF_YEAR, 1) }.timeInMillis }
    val selectedDayPrograms = remember(channelPrograms, guideDayStart, guideDayEnd, guideSearch) {
        channelPrograms.filter { it.startMillis < guideDayEnd && it.endMillis > guideDayStart && it.title.contains(guideSearch.trim(), true) }
    }
    val fullGuideEntries = remember(channels, guideSource, epgIndex, epgNameIndex, fullGuideSearch, guideDayStart, guideDayEnd, fullGuideDialog) {
        if (!fullGuideDialog) emptyList() else channels.asSequence().filter { it.sourceId == guideSource?.id && it.kind == "live" && !hayIsRadioEntry(it) }
            .map { entry ->
                val exact = listOf(entry.epgId, entry.id).filter { it.isNotBlank() }.distinct().flatMap { epgIndex[it.trim().lowercase(Locale.ROOT)].orEmpty() }
                val available = if (exact.isNotEmpty()) exact else epgNameIndex[entry.name.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)].orEmpty().flatMap { epgIndex[it].orEmpty() }
                entry to available.filter { it.startMillis < guideDayEnd && it.endMillis > guideDayStart && (entry.name.contains(fullGuideSearch.trim(), true) || it.title.contains(fullGuideSearch.trim(), true)) }.sortedBy { it.startMillis }
            }.filter { it.second.isNotEmpty() }.toList()
    }

    LaunchedEffect(currentChannel?.sourceId, currentChannel?.id, currentChannel?.name, currentChannel?.kind, currentProgram?.title, isPlaying) {
        HayTvPhoneRemote.updatePlayerStatus(
            title = currentChannel?.name.orEmpty(),
            kind = currentChannel?.kind.orEmpty(),
            program = currentProgram?.title.orEmpty(),
            playing = isPlaying
        )
    }

    val categoryItems = remember(mediaMode, channels, selectedSeries, favorites) {
        val counts = linkedMapOf<String, Int>()
        fun count(key: String) { if (key.isNotBlank()) counts[key] = (counts[key] ?: 0) + 1 }
        val liveOrder = listOf("Ulusal", "Haber", "Spor", "Film", "Dizi", "Belgesel", "Çocuk", "Müzik", "Yerel", "Ekonomi", "Dünya", "Eğlence", "Radyo", "Eğitim")
        val liveMode = mediaMode == "live" || mediaMode == "radio"
        counts["Tümü"] = channels.size
        if (liveMode) { counts["Favori TV"] = 0; counts["Favori Radyo"] = 0 } else counts["Favoriler"] = 0
        channels.forEach { entry ->
            val keys = linkedSetOf<String>()
            if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) {
                keys.add(if (!liveMode) "Favoriler" else if (hayIsRadioEntry(entry)) "Favori Radyo" else "Favori TV")
            }
            if (liveMode) {
                val matched = liveOrder.filter { hayLiveCategoryMatches(entry, it) }
                keys.addAll(matched)
                if (matched.isEmpty()) keys.add("Diğer")
                keys.add(entry.group.trim())
            } else {
                keys.add(entry.group.trim())
                if (selectedSeries == null) keys.addAll(entry.genre.split(",", "|", ";", "•").map { it.trim() })
            }
            keys.remove("Tümü")
            keys.forEach(::count)
        }
        val order = if (liveMode) (listOf("Tümü", "Favori TV", "Favori Radyo") + liveOrder.filter { it in counts } + counts.keys).distinct()
            else if (selectedSeries != null) listOf("Tümü", "Favoriler") + counts.keys.filterNot { it in setOf("Tümü", "Favoriler") }
                .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: Int.MAX_VALUE }
            else counts.keys.toList()
        order.map { key ->
            val title = if (key in setOf("Tümü", "Favoriler", "Favori TV", "Favori Radyo")) key else hayTranslateCategoryTitle(key)
            HayCategory(title, hayCategoryIcon(title, mediaMode), counts[key] ?: 0, hayCategoryAccent(title), key)
        }
    }

    fun belongsToCategory(entry: IptvEntry, selected: String): Boolean {
        if (selected == "Tümü") return true
        if (selected == "Favoriler") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
        if (selected == "Favori TV") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId) && !hayIsRadioEntry(entry)
        if (selected == "Favori Radyo") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId) && hayIsRadioEntry(entry)
        if (mediaMode == "live" || mediaMode == "radio") {
            return if (selected == "Diğer") {
                listOf("Ulusal", "Haber", "Spor", "Film", "Dizi", "Belgesel", "Çocuk", "Müzik", "Yerel", "Ekonomi", "Dünya", "Eğlence", "Radyo", "Eğitim")
                    .none { hayLiveCategoryMatches(entry, it) }
            } else hayLiveCategoryMatches(entry, selected) || entry.group.equals(selected, true)
        }
        return entry.group.equals(selected, true) || entry.genre.split(",", "|", ";", "•").any { it.trim().equals(selected, true) }
    }

    val visibleCategoryItems = remember(categoryItems, hiddenCategories) { categoryItems.filter { it.title == "Tümü" || it.filterKey !in hiddenCategories } }
    val filteredChannels = remember(channels, category, favorites, mediaMode, selectedSeries, favoriteOrderKeys) {
        val filtered = channels.filter { belongsToCategory(it, category) }
        if (category in setOf("Favoriler", "Favori TV", "Favori Radyo")) {
            val order = favoriteOrderKeys.withIndex().associate { it.value to it.index }
            filtered.sortedWith(compareBy<IptvEntry> { order[it.sourceId + "|" + it.id] ?: Int.MAX_VALUE }.thenBy { it.name.lowercase(Locale("tr", "TR")) })
        } else filtered
    }
    val modeCounts = remember(allEntries, favorites) {
        val result = IntArray(6)
        allEntries.forEach { item ->
            when (item.kind) {
                "live", "radio" -> if (hayIsRadioEntry(item)) { result[3]++; if (IptvVault.isFavorite(favorites, item.id, item.sourceId)) result[5]++ }
                    else { result[0]++; if (IptvVault.isFavorite(favorites, item.id, item.sourceId)) result[4]++ }
                "movie" -> result[2]++
                "series", "episode" -> result[1]++
            }
        }
        result
    }
    val shownChannels = remember(filteredChannels, searchText) {
        if (searchText.isBlank()) filteredChannels else filteredChannels.filter {
            it.name.contains(searchText, true) || it.group.contains(searchText, true) ||
                it.genre.contains(searchText, true) || it.description.contains(searchText, true)
        }
    }
    val selectedChannelPosition = remember(shownChannels, currentChannel?.id, currentChannel?.sourceId) {
        shownChannels.indexOfFirst { it.id == currentChannel?.id && it.sourceId == currentChannel?.sourceId }.coerceAtLeast(0)
    }
    LaunchedEffect(shownChannels, currentChannel?.id, currentChannel?.sourceId) {
        browseChannelIndex = selectedChannelPosition
    }
    // Keep the complete channel sequence available to D-pad focus traversal.
    // The old fixed 6/8-item window caused focus to wrap back to the first items.
    val visibleChannels = shownChannels
    val channelRailState = rememberLazyListState()

    var selectedRadioSource by remember { mutableStateOf<String?>(null) }
    var radioReloadSignal by remember { mutableIntStateOf(0) }
    fun setMediaMode(mode: String, sourceId: String? = null) {
        manualSelectionGeneration += 1
        playbackRequested = true
        browseFocusSignal += 1
        if (mode == "radio") { selectedRadioSource = sourceId; radioReloadSignal += 1 }
        mediaMode = mode
        selectedSeries = null
        category = "Tümü"
        val available = if (sourceId == null) allEntries else allEntries.filter { it.sourceId == sourceId }
        channels = when (mode) {
            "live" -> available.filter { it.kind == "live" && !hayIsRadioEntry(it) }
            "radio" -> available.filter { hayIsRadioEntry(it) }
            "movie" -> available.filter { it.kind == "movie" }
            else -> available.filter { it.kind == "series" }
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

    LaunchedEffect(mediaMode, selectedRadioSource, radioReloadSignal) {
        if (mediaMode == "radio") {
            val radioSource = sources.firstOrNull { it.type == "radio-browser" } ?: HAYALOS_BUILTIN_IPTV_SOURCES.last()
            if (selectedRadioSource != null && selectedRadioSource != radioSource.id) return@LaunchedEffect
            if (channels.isNotEmpty() && selectedRadioSource == null) return@LaunchedEffect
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
                    sourceError = ""
                    channels = merged.filter { (selectedRadioSource == null || it.sourceId == radioSource.id) && hayIsRadioEntry(it) }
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

    fun importSourceFromCenter(name: String, address: String, type: String, username: String, password: String, epg: String, profile: HayTvPortalProfile) {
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
                    setMediaMode("radio", builtIn.id)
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
                    }
                }
                if (builtInEntries.isNotEmpty()) { setMediaMode("live", builtIn.id); sourceCenterVisible = false }
                else { sourceCenterVisible = true; sourceCenterError = "Türkiye TV kataloğu şu anda alınamadı. Daha sonra yeniden deneyin." }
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
                epgUrl = epg, portalModel = profile.model, portalSerial = profile.serial,
                portalDeviceId = profile.deviceId, portalTimeZone = profile.zone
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
                val initialMode = when {
                    taggedEntries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                    taggedEntries.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                    taggedEntries.any { it.kind == "movie" } -> "movie"
                    else -> "series"
                }
                setMediaMode(initialMode, source.id)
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
        manualSelectionGeneration += 1
        val entryKey = entry.sourceId + "|" + entry.id
        if (entryKey in lockedChannelKeys && authorizedUnlockKey != entryKey && unlockedPlaybackKey != entryKey) {
            pendingLockedEntry = entry
            pinInput = ""
            pinError = ""
            if (!hasParentalPinConfigured()) pinSetupDialog = true else pinDialog = true
            return
        }
        if (authorizedUnlockKey == entryKey) { unlockedPlaybackKey = entryKey; authorizedUnlockKey = "" } else if (unlockedPlaybackKey != entryKey) unlockedPlaybackKey = ""
        playbackRequested = true
        recentEntryKeys = (listOf(entryKey) + recentEntryKeys.filterNot { it == entryKey }).take(12)
        prefs.edit().putString("recent_entries_ordered", recentEntryKeys.joinToString("\n")).apply()
        val source = sources.firstOrNull { it.id == entry.sourceId }
        if (activeSourceId != entry.sourceId) activeSourceId = entry.sourceId
        if (entry.kind == "series") {
            val selectionGeneration = manualSelectionGeneration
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
                        "xtream", "stalker" -> source?.let { loadHayTvEpisodes(it, entry) }.orEmpty()
                        "stremio" -> source?.let { loadHayTvStremioEpisodes(it, entry.copy(seriesId = seriesId)) }.orEmpty()
                        else -> allEntries.filter { it.kind == "episode" && it.seriesId == seriesId && it.sourceId == entry.sourceId }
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
                    if (selectionGeneration != manualSelectionGeneration) return@onSuccess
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
                }.onFailure { if (selectionGeneration == manualSelectionGeneration) sourceError = "Dizi bölümleri yüklenemedi." }
                loading = false
            }
            return
        }

        val targetMode = when {
            entry.kind == "movie" -> "movie"
            entry.kind == "episode" -> "series"
            hayIsRadioEntry(entry) -> "radio"
            else -> "live"
        }
        val keepCurrentList = mediaMode == targetMode && channels.any { it.id == entry.id && it.sourceId == entry.sourceId }
        mediaMode = targetMode
        if (!keepCurrentList) category = "Tümü"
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
            if (!keepCurrentList) channels = when (targetMode) {
                "movie" -> allEntries.filter { it.kind == "movie" }
                "radio" -> allEntries.filter { hayIsRadioEntry(it) }
                else -> allEntries.filter { it.kind == "live" && !hayIsRadioEntry(it) }
            }
        }

        val index = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
        if (source?.type in setOf("stremio", "stalker") || entry.streamUrl.isNotBlank()) {
            if (index >= 0) channelIndex = index
            else {
                channels = channels + entry
                channelIndex = channels.lastIndex
            }
            if (entryKey == entryPlaybackKey && needsPortalResolution && resolvedPortalEntry == null && !portalResolving) portalResolutionAttempt += 1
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
        if (sameItem && mayPlaySelectedEntry && (!needsPortalResolution || resolvedPortalEntry != null || portalResolving)) controlsVisible = false else openEntry(target)
    }

    fun moveBrowseChannel(delta: Int) {
        if (shownChannels.isEmpty()) return
        browseChannelIndex = (browseChannelIndex + delta).coerceIn(0, shownChannels.lastIndex)
        browseFocusSignal += 1
        controlsVisible = true
    }

    fun stepChannel(delta: Int) {
        val navigationItems = if (mediaMode == "series" && selectedSeries != null) channels else shownChannels
        if (navigationItems.isEmpty()) return
        val active = channels.getOrNull(channelIndex) ?: currentChannel
        val currentPosition = navigationItems.indexOfFirst { it.id == active?.id && it.sourceId == active?.sourceId }
        val nextPosition = hayTvNextChannelIndex(currentPosition, delta, navigationItems.size)
        val item = navigationItems[nextPosition]
        if (item.id != active?.id || item.sourceId != active?.sourceId) openEntry(item)
        // Playback navigation must not force the overlay/menu open.
    }

    LaunchedEffect(remoteChannelDigits, shownChannels) {
        if (remoteChannelDigits.isNotEmpty()) {
            delay(850)
            val number = remoteChannelDigits.toIntOrNull()
            remoteChannelDigits = ""
            if (number != null && number in 1..shownChannels.size) openEntry(shownChannels[number - 1])
            else android.widget.Toast.makeText(context, "Kanal numarası bu listede yok.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun stepChannelPage(delta: Int) {
        val navigationItems = if (mediaMode == "series" && selectedSeries != null) channels else shownChannels
        if (navigationItems.isEmpty()) return
        val currentPosition = navigationItems.indexOf(currentChannel).let { if (it < 0) 0 else it }
        val item = navigationItems[(currentPosition + delta * 10).coerceIn(0, navigationItems.lastIndex)]
        openEntry(item)
    }

    fun seekBy(delta: Long) {
        if (youtubeVideoId != null) { youtubePlayer?.seekTo((youtubeCurrentSecond + delta / 1000f).coerceAtLeast(0f)); return }
        val length = player.duration
        if (length > 0L && player.isCurrentMediaItemSeekable) {
            player.seekTo((player.currentPosition + delta).coerceIn(0L, length))
        } else if (mediaMode == "live") {
            playbackError = "Bu yayın geri/ileri sarmayı desteklemiyor."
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

    fun exitPlayerPlayback() {
        pauseActivePlayer()
        runCatching { player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems() }
        onBack()
    }

    fun handlePlayerBack() {
        when {
            recordingDelete != null -> recordingDelete = null
            recordingsDialog -> recordingsDialog = false
            fullGuideDialog -> fullGuideDialog = false
            playbackStatsDialog -> playbackStatsDialog = false
            pinDialog -> { pinDialog = false; pendingLockedEntry = null; pendingUnlockKey = "" }
            pinSetupDialog -> { pinSetupDialog = false; pendingLockedEntry = null }
            settingsDialog -> settingsDialog = false
            quickMenuDialog -> quickMenuDialog = false
            multiViewDialog -> multiViewDialog = false
            backupDialog -> backupDialog = false
            captionDialog -> captionDialog = false
            historyDialog -> historyDialog = false
            infoDialog -> infoDialog = false
            categoryDialog -> categoryDialog = false
            sourceCenterVisible -> sourceCenterVisible = false
            sourceListDialog -> sourceListDialog = false
            sourceDialog -> sourceDialog = false
            searchDialog -> searchDialog = false
            epgDialog -> epgDialog = false
            toolsDrawer -> toolsDrawer = false
            libraryDialog -> libraryDialog = false
            controlsVisible -> controlsVisible = false
            selectedSeries != null -> {
                selectedSeries = null
                channels = allEntries.filter { it.kind == "series" }
                channelIndex = 0
                category = "Tümü"
                player.pause()
                controlsVisible = true
            }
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
            position = if (latestYoutubeId.value != null) (latestYoutubeSecond.value * 1000f).toLong() else player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            isPlaying = if (latestYoutubeId.value != null) latestYoutubePlaying.value else player.isPlaying
            delay(500L)
        }
    }
    LaunchedEffect(initialStreamUrl, initialEntry?.id, initialEntry?.sourceId, initialEntry?.streamUrl) {
        if (initialEntry != null && initialCatalog != null && initialSources != null) {
            sources = initialSources
            allEntries = (initialCatalog + initialEntry).distinctBy { it.sourceId + "|" + it.id }
            activeSourceId = initialEntry.sourceId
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
        val lastKey = prefs.getString("last_successful_entry", null) ?: recentEntryKeys.firstOrNull()
        val preferredSource = loadableSources.firstOrNull { it.id == requestedSourceId }
            ?: loadableSources.firstOrNull { it.id == lastKey?.substringBefore("|") }
            ?: loadableSources.firstOrNull { !it.id.startsWith("hayalos-builtin-") }
            ?: loadableSources.firstOrNull()
        // Harici uygulamadan paylaşılan video varsa IPTV kataloglarını bekletme;
        // doğrudan paylaşılan bağlantıyı aç ve kullanıcı isterse kaynaklara sonra döner.
        if (initialStreamUrl.isBlank() && loadableSources.isNotEmpty()) {
            loading = true
            val initialGeneration = manualSelectionGeneration
            val ordered = listOfNotNull(preferredSource) + loadableSources.filterNot { it.id == preferredSource?.id }
            val results = kotlinx.coroutines.channels.Channel<Pair<IptvSource, Result<List<IptvEntry>>>>(2)
            val failures = mutableListOf<String>()
            val radioSourceId = allSources.firstOrNull { it.type == "radio-browser" }?.id
            var initialOpened = false
            if (pendingHomeOpen?.first == radioSourceId && radioSourceId != null) {
                setMediaMode("radio", radioSourceId)
                category = "Favori Radyo"
                initialOpened = true
                loading = false
            }
            startupRemaining = ordered.size
            coroutineScope {
                val queue = kotlinx.coroutines.channels.Channel<IptvSource>(ordered.size)
                ordered.forEach { queue.trySend(it) }
                queue.close()
                repeat(minOf(3, ordered.size)) {
                    launch(Dispatchers.IO) {
                        for (source in queue) {
                            val result = try {
                                val entries = loadHayTvEntries(context, source, preferCache = true).map { it.copy(sourceId = source.id) }
                                require(entries.isNotEmpty()) { "Kaynak boş içerik döndürdü." }
                                Result.success(entries)
                            } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                            catch (e: Exception) { Result.failure<List<IptvEntry>>(e) }
                            results.send(source to result)
                        }
                    }
                }
                repeat(ordered.size) {
                    val (source, result) = results.receive()
                    startupRemaining -= 1
                    if (source !in sources) return@repeat
                    val entries = result.getOrNull()
                    if (entries == null) {
                        failures.add(source.name + ": Kaynak yüklenemedi.")
                    } else {
                        if (allEntries.none { it.sourceId == source.id }) {
                            allEntries = allEntries + entries
                            launch(Dispatchers.IO) { IptvHomeContentRepository.save(context, source, entries) }
                        }
                        if (!initialOpened && manualSelectionGeneration == initialGeneration &&
                            (source.id == preferredSource?.id || preferredSource == null || startupRemaining == 0)) {
                            val requested = pendingHomeOpen?.takeIf { it.first == source.id }?.second
                            val lastId = lastKey?.takeIf { it.substringBefore("|") == source.id }?.substringAfter("|")
                            val selected = entries.firstOrNull { it.id == requested }
                                ?: entries.firstOrNull { it.id == lastId }
                            activeSourceId = source.id
                            if (selected != null) openEntry(selected)
                            else {
                                val mode = when {
                                    entries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                                    entries.any { hayIsRadioEntry(it) } -> "radio"
                                    entries.any { it.kind == "movie" } -> "movie"
                                    else -> "series"
                                }
                                setMediaMode(mode, source.id)
                            }
                            initialOpened = true
                            loading = false
                        }
                    }
                }
            }
            results.close()
            if (!initialOpened && manualSelectionGeneration == initialGeneration && allEntries.isNotEmpty()) {
                val fallback = allEntries.firstOrNull { it.kind == "live" && !hayIsRadioEntry(it) } ?: allEntries.first()
                openEntry(fallback)
            }
            if (failures.isNotEmpty()) sourceError = failures.joinToString("\n")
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
    LaunchedEffect(currentChannel?.id, activePlaybackUrl, currentChannel?.sourceId, mayPlaySelectedEntry, externalSubtitle) {
        val item = currentChannel ?: run { player.stop(); player.clearMediaItems(); return@LaunchedEffect }
        reconnectAttempts = 0
        val stream = activePlaybackUrl
        if (stream.isBlank() || !mayPlaySelectedEntry) {
            player.stop()
            player.clearMediaItems()
            youtubePlayer = null
            youtubeIsPlaying = false
            return@LaunchedEffect
        }
        if (extractYouTubeVideoId(stream) != null) {
            player.stop(); player.clearMediaItems()
            youtubePlaybackError = ""; youtubeCurrentSecond = 0f
            return@LaunchedEffect
        }
        youtubePlayer = null; youtubeIsPlaying = false
        if (hayIsImageStream(context, stream)) {
            player.stop(); player.clearMediaItems(); playbackError = ""
            return@LaunchedEffect
        }
        playbackError = ""
        position = 0L
        duration = 0L
        val source = sources.firstOrNull { it.id == item.sourceId }
        val requestHeaders = linkedMapOf<String, String>()
        if (source != null) requestHeaders.putAll(IptvRepository.requestHeaders(source))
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
        val timeoutMs = (source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000
        httpDataSourceFactory.setConnectTimeoutMs(timeoutMs).setReadTimeoutMs(timeoutMs)
        val lowerStream = stream.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        val explicitStreamMime = when {
            lowerStream.endsWith(".m3u8") -> androidx.media3.common.MimeTypes.APPLICATION_M3U8
            lowerStream.endsWith(".mpd") -> androidx.media3.common.MimeTypes.APPLICATION_MPD
            else -> null
        }
        val sharedMimeType = when {
            archiveSelection != null -> null
            localTimeshiftUrl != null || source?.type == "hls" || item.versionLabel.equals("HLS", true) -> androidx.media3.common.MimeTypes.APPLICATION_M3U8
            source?.type == "dash" -> androidx.media3.common.MimeTypes.APPLICATION_MPD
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
            externalSubtitle?.let { (uri, mime) ->
                setSubtitleConfigurations(listOf(MediaItem.SubtitleConfiguration.Builder(uri).setMimeType(mime).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()))
            }
        }.build()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO).clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setPreferredAudioLanguages(*IptvPreferences.preferredAudioLanguages(context).toTypedArray())
            .setPreferredTextLanguages(*IptvPreferences.preferredTextLanguages(context).toTypedArray())
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        if (item.kind != "live" && archiveSelection == null) {
            val resumeAt = subtitleResumePosition ?: prefs.getLong("resume_${item.sourceId}_${item.id}", 0L)
            if (subtitleResumePosition != null || resumeAt > 15_000L) player.seekTo(resumeAt)
            subtitleResumePosition = null
        }
        player.setPlaybackSpeed(playbackSpeed)
        player.playWhenReady = playbackRequested && playerLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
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


    var remoteChannelDigits by remember { mutableStateOf("") }
    var remoteChannelNotice by remember { mutableStateOf("") }
    val latestNumberSelection = rememberUpdatedState<(String) -> Unit> { digits ->
        val index = (digits.toIntOrNull() ?: 0) - 1
        if (mediaMode == "live" || mediaMode == "radio") {
            val entry = shownChannels.getOrNull(index)
            if (entry != null) {
                selectChannel(index)
                remoteChannelNotice = "${index + 1}"
            } else remoteChannelNotice = "Kanal bulunamadı: $digits"
        }
    }
    LaunchedEffect(remoteChannelDigits, mediaMode) {
        if (remoteChannelDigits.isNotEmpty()) {
            val digits = remoteChannelDigits
            delay(900L)
            remoteChannelDigits = ""
            latestNumberSelection.value(digits)
        }
    }
    LaunchedEffect(remoteChannelNotice) {
        if (remoteChannelNotice.isNotEmpty()) {
            android.widget.Toast.makeText(context, remoteChannelNotice, android.widget.Toast.LENGTH_SHORT).show()
            delay(1800L)
            remoteChannelNotice = ""
        }
    }

    fun clearRemotePending() {
        remotePendingTaps.values.forEach { it.cancel() }
        remotePendingTaps.clear()
        remoteActiveKeys.clear()
        remoteHandledLong.clear()
    }

    fun changeRemoteProfile(profile: String) {
        if (profile == remoteProfile) return
        clearRemotePending()
        prefs.edit().putString("remote_profile_$remoteProfile", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
        remoteProfile = profile
        remoteKeyMappings = prefs.getString("remote_profile_$profile", "").orEmpty().split(";")
            .mapNotNull { part ->
                val pair = part.split(":", limit = 2)
                if (pair.size == 2) pair[1].toIntOrNull()?.let { pair[0] to it } else null
            }.toMap()
        prefs.edit().putString("remote_active_profile", profile)
            .putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
        keyCaptureAction = null
    }

    val remoteExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            remoteBackupStatus = runCatching {
                val json = org.json.JSONObject()
                json.put("version", 1)
                json.put("active", remoteProfile)
                json.put("longMs", remoteLongMs)
                json.put("doubleMs", remoteDoubleMs)
                val profiles = org.json.JSONObject()
                listOf("tv", "box", "universal", "gamepad").forEach { profile ->
                    profiles.put(profile, if (profile == remoteProfile) remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }
                        else prefs.getString("remote_profile_$profile", "").orEmpty())
                }
                json.put("profiles", profiles)
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
                    ?: error("Dosya açılamadı")
                "Kumanda profilleri dışa aktarıldı."
            }.getOrElse { "Dışa aktarma başarısız: ${it.message}" }
        }
    }
    val remoteImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            remoteBackupStatus = runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(4096)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(output.size() + count <= 65536) { "Dosya çok büyük" }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("Dosya açılamadı")
                val json = org.json.JSONObject(String(bytes, Charsets.UTF_8))
                require(json.getInt("version") == 1) { "Desteklenmeyen profil sürümü" }
                val names = listOf("tv", "box", "universal", "gamepad")
                val allowed = setOf("play_pause", "controls", "channel_prev", "channel_next", "volume_up", "volume_down", "tools", "library", "seek_back", "seek_forward", "mini_player", "last_channel", "epg", "search", "history", "back")
                val active = json.getString("active")
                require(active in names)
                val profiles = json.getJSONObject("profiles")
                val parsed = names.associateWith { profile ->
                    val used = mutableSetOf<Pair<String, Int>>()
                    val entries = profiles.getString(profile).split(";").filter { it.isNotBlank() }
                    val mapping = linkedMapOf<String, Int>()
                    entries.forEach { entry ->
                        val parts = entry.split(":", limit = 2)
                        require(parts.size == 2)
                        val key = parts[0]
                        val mode = key.substringBefore("/", "short")
                        require(mode in setOf("short", "long", "double") && key.substringAfter("/") in allowed)
                        val code = parts[1].toInt()
                        require(code in 1..android.view.KeyEvent.getMaxKeyCode())
                        require(used.add(mode to code) && key !in mapping)
                        mapping[key] = code
                    }
                    mapping.toMap()
                }
                val longMs = json.getInt("longMs").coerceIn(350, 1200)
                val doubleMs = json.getInt("doubleMs").coerceIn(200, 600)
                clearRemotePending()
                val editor = prefs.edit()
                parsed.forEach { (profile, mapping) -> editor.putString("remote_profile_$profile", mapping.entries.joinToString(";") { "${it.key}:${it.value}" }) }
                remoteProfile = active
                remoteKeyMappings = parsed.getValue(active)
                remoteLongMs = longMs
                remoteDoubleMs = doubleMs
                editor.putString("remote_active_profile", active)
                    .putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" })
                    .putInt("remote_long_ms", longMs).putInt("remote_double_ms", doubleMs).apply()
                keyCaptureAction = null
                "Kumanda profilleri geri yüklendi."
            }.getOrElse { "İçe aktarma başarısız: ${it.message ?: "Geçersiz profil"}" }
        }
    }

    LaunchedEffect(settingsDialog) {
        if (!settingsDialog) {
            remoteTestMode = false
            keyCaptureAction = null
        } else clearRemotePending()
    }

    fun bindRemoteKey(action: String, code: Int) {
        val mode = action.substringBefore("/", "short")
        remoteKeyMappings = remoteKeyMappings.filterNot { (key, value) ->
            value == code && key.substringBefore("/", "short") == mode
        } + (action to code)
        prefs.edit().putString("remote_key_mappings", remoteKeyMappings.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
        keyCaptureAction = null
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
                    seekBy(if (direction == FocusDirection.Left) -seekSeconds * 1000L else seekSeconds * 1000L)
                }
            }
        }
        return true
    }


    fun dispatchRemoteAction(action: String, steps: Int = 1): Boolean {
        if (playerControlsLocked && action !in setOf("lock_controls", "ok", "select", "a", "controls", "back", "b", "menu", "start", "home", "exit")) return true
        if (playerControlsLocked && !controlsVisible && action in setOf("ok", "select", "a", "controls", "back", "b")) { controlsVisible = true; return true }
        when (action) {
            "up" -> if (controlsVisible) movePlayerFocus(FocusDirection.Up) else stepChannel(-steps)
            "down" -> if (controlsVisible) movePlayerFocus(FocusDirection.Down) else stepChannel(steps)
            "left" -> if (controlsVisible) movePlayerFocus(FocusDirection.Left) else seekBy(-seekSeconds * 1000L)
            "right" -> if (controlsVisible) movePlayerFocus(FocusDirection.Right) else seekBy(seekSeconds * 1000L)
            "ok", "select", "a" -> {
                if (!controlsVisible) {
                    controlsVisible = true
                    browseChannelIndex = selectedChannelPosition
                } else if (!toolsDrawer && !libraryDialog) {
                    selectChannel(browseChannelIndex)
                    controlsVisible = false
                }
            }
            "controls" -> {
                controlsVisible = !controlsVisible
                if (controlsVisible) browseChannelIndex = selectedChannelPosition
            }
            "back", "b" -> handlePlayerBack()
            "menu", "start" -> { controlsVisible = true; quickMenuDialog = true }
            "tools" -> { controlsVisible = true; toolsDrawer = !toolsDrawer; libraryDialog = false }
            "library" -> { controlsVisible = true; libraryDialog = !libraryDialog; toolsDrawer = false }
            "last_channel" -> {
                val currentKey = currentChannel?.let { it.sourceId + "|" + it.id }
                val previous = recentEntryKeys.asSequence().filter { it != currentKey }
                    .mapNotNull { key -> allEntries.firstOrNull { it.sourceId + "|" + it.id == key && it.kind == currentChannel?.kind } }
                    .firstOrNull()
                if (previous != null) openEntry(previous)
            }
            "epg" -> if (mediaMode == "live") { controlsVisible = true; epgDialog = !epgDialog }
            "search" -> { controlsVisible = true; searchDialog = true }
            "history" -> { controlsVisible = true; historyDialog = true }
            "channel_prev" -> stepChannel(-steps)
            "channel_next" -> stepChannel(steps)
            "vol_up", "volume_up" -> adjustVolume(.05f)
            "vol_down", "volume_down" -> adjustVolume(-.05f)
            "seek_back" -> seekBy(-seekSeconds * 1000L)
            "seek_forward" -> seekBy(seekSeconds * 1000L)
            "play_pause", "media_toggle" -> togglePlayback()
            "mini_player" -> {
                if (android.os.Build.VERSION.SDK_INT >= 26 && context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                    controlsVisible = false
                    runCatching { (context as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
                        .onFailure { playbackError = "Mini oynatıcı bu cihazda desteklenmiyor." }
                }
            }
            "home" -> exitPlayerPlayback()
            "apps" -> { pauseActivePlayer(); onOpenApps?.invoke() ?: onBack() }
            "prev", "item_prev" -> stepChannel(-steps)
            "next", "item_next" -> stepChannel(steps)
            "media_play" -> playActivePlayer()
            "media_pause" -> pauseActivePlayer()
            "media_stop" -> { pauseActivePlayer(); if (youtubeVideoId == null) player.seekToDefaultPosition() else youtubePlayer?.seekTo(0f) }
            "media_rewind" -> seekBy(-30_000L)
            "media_fast_forward" -> seekBy(30_000L)
            "mute" -> toggleMute()
            "exit" -> exitPlayerPlayback()
            "info" -> { controlsVisible = true; infoDialog = true }
            "favorite_toggle" -> currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) }
            "stop" -> { pauseActivePlayer(); if (youtubeVideoId == null) player.seekToDefaultPosition() else youtubePlayer?.seekTo(0f) }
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
            "sources" -> { controlsVisible = true; sourceCenterError = ""; toolsDrawer = false; libraryDialog = false; sourceCenterVisible = true }
            "settings" -> settingsDialog = true
            "quick_settings" -> { controlsVisible = true; quickMenuDialog = true }
            else -> return false
        }
        return true
    }
    val latestRemoteAction = rememberUpdatedState<(String) -> Unit> { action -> dispatchRemoteAction(action) }
    val latestJoystickAction = rememberUpdatedState<(String) -> Boolean> { direction ->
        if (!remoteJoystickEnabled || settingsDialog || sourceCenterVisible || sourceListDialog || sourceDialog ||
            searchDialog || quickMenuDialog || pinDialog || pinSetupDialog || multiViewDialog || epgDialog) false
        else if (playerControlsLocked) true
        else {
            if (remoteAutoDetect) changeRemoteProfile("gamepad")
            if (controlsVisible) {
                val focusDirection = when (direction) {
                    "up" -> androidx.compose.ui.focus.FocusDirection.Up
                    "down" -> androidx.compose.ui.focus.FocusDirection.Down
                    "left" -> androidx.compose.ui.focus.FocusDirection.Left
                    else -> androidx.compose.ui.focus.FocusDirection.Right
                }
                playerFocusManager.moveFocus(focusDirection)
            } else dispatchRemoteAction(direction)
            true
        }
    }
    val joystickEnabledState = rememberUpdatedState(remoteJoystickEnabled)
    val joystickThresholdState = rememberUpdatedState(remoteJoystickThreshold)
    DisposableEffect(context) {
        val activity = context as? MainActivity
        var latched = false
        var lastDeviceId = -1
        val handler: (android.view.MotionEvent) -> Boolean = handler@{ event ->
            if (!joystickEnabledState.value) {
                latched = false
                return@handler false
            }
            if (lastDeviceId != event.deviceId) {
                lastDeviceId = event.deviceId
                latched = false
            }
            // Ignore HAT axes: many controllers already expose those as D-pad key events.
            val x = event.getAxisValue(android.view.MotionEvent.AXIS_X)
            val y = event.getAxisValue(android.view.MotionEvent.AXIS_Y)
            val magnitude = maxOf(kotlin.math.abs(x), kotlin.math.abs(y))
            val threshold = joystickThresholdState.value
            if (magnitude <= threshold * .55f) latched = false
            if (magnitude < threshold || latched) return@handler false
            latched = true
            val direction = if (kotlin.math.abs(x) >= kotlin.math.abs(y)) {
                if (x < 0f) "left" else "right"
            } else {
                if (y < 0f) "up" else "down"
            }
            latestJoystickAction.value(direction)
        }
        activity?.hayTvJoystickHandler = handler
        onDispose {
            if (activity != null && activity.hayTvJoystickHandler === handler) activity.hayTvJoystickHandler = null
        }
    }
    val latestPhoneCommand = rememberUpdatedState<(String) -> Unit> { action ->
        val modal = sourceCenterVisible || sourceListDialog || sourceDialog || searchDialog || settingsDialog || quickMenuDialog ||
            pinDialog || pinSetupDialog || multiViewDialog || fullGuideDialog || recordingsDialog || infoDialog || historyDialog || categoryDialog || backupDialog || captionDialog || playbackStatsDialog
        val keyCode = when (action) {
            "up" -> android.view.KeyEvent.KEYCODE_DPAD_UP
            "down" -> android.view.KeyEvent.KEYCODE_DPAD_DOWN
            "left" -> android.view.KeyEvent.KEYCODE_DPAD_LEFT
            "right" -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            "ok", "select", "a" -> android.view.KeyEvent.KEYCODE_DPAD_CENTER
            else -> null
        }
        val service = com.hayalos.launcher.service.HayalRemoteAccessibilityService.Companion
        when {
            action == "back" || action == "b" -> handlePlayerBack()
            action.startsWith("digit_") && !modal && !playerControlsLocked -> {
                remoteChannelDigits = (remoteChannelDigits + action.last()).takeLast(6)
                android.widget.Toast.makeText(context, "Kanal: $remoteChannelDigits", android.widget.Toast.LENGTH_SHORT).show()
            }
            keyCode != null && modal && service.connected -> context.sendBroadcast(android.content.Intent(service.ACTION_REMOTE_KEY).setPackage(context.packageName).putExtra(service.EXTRA_REMOTE_KEY, action))
            keyCode != null && modal -> android.widget.Toast.makeText(context, "Açık pencereyi uzaktan yönetmek için HayalOS erişilebilirlik hizmetini etkinleştir.", android.widget.Toast.LENGTH_SHORT).show()
            keyCode != null -> dispatchPhoneRemoteKey(context, keyCode)
            action == "x" || action == "y" -> dispatchPhoneRemoteKey(context, if (action == "x") android.view.KeyEvent.KEYCODE_BUTTON_X else android.view.KeyEvent.KEYCODE_BUTTON_Y)
            else -> { remoteNavigationPulse++; if (!dispatchRemoteAction(action)) android.widget.Toast.makeText(context, "Bu komut Player tarafından desteklenmiyor.", android.widget.Toast.LENGTH_SHORT).show() }
        }
    }
    LaunchedEffect(Unit) {
        HayTvPhoneRemote.playerCommands.collect { action -> latestPhoneCommand.value(action) }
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

    LaunchedEffect(Unit) {
        HayTvRemoteActionBus.actions.collect { action ->
            val mapped = when (action) { "media_next" -> "next"; "media_previous" -> "prev"; else -> action }
            latestRemoteAction.value(mapped)
            controlsVisible = true
        }
    }


    val latestRecoveryEnabled = rememberUpdatedState(autoRecover)
    fun recoverPlayback() {
        val itemKey = currentChannelIdForRetry.value ?: return
        if (!latestRecoveryEnabled.value || !latestPlaybackRequested.value || !playerLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        if (reconnectJob?.isActive == true) return
        if (reconnectAttempts >= 3) {
            if (latestAlternate.value()) return
            if (needsPortalResolution && !portalAutoRefreshed && archiveSelection == null && !localTimeshiftEnabled) {
                portalAutoRefreshed = true
                portalResolutionAttempt += 1
            } else playbackError = "Yayın kurtarılamadı. Kaynağı kontrol edin."
            return
        }
        reconnectAttempts += 1
        val attempt = reconnectAttempts
        val resumePosition = player.currentPosition.coerceAtLeast(0L)
        playbackError = "Yeniden bağlanılıyor ($attempt/3)…"
        reconnectJob = scope.launch {
            delay(attempt * 1500L)
            if (currentChannelIdForRetry.value == itemKey && latestPlaybackRequested.value && playerLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                if (player.isCurrentMediaItemLive) player.seekToDefaultPosition()
                else if (player.isCurrentMediaItemSeekable) player.seekTo(resumePosition)
                player.prepare()
                player.playWhenReady = true
            }
            reconnectJob = null
        }
    }
    LaunchedEffect(playbackStatsDialog, entryPlaybackKey) {
        if (!playbackStatsDialog) return@LaunchedEffect
        while (true) {
            val video = player.videoFormat
            val audio = player.audioFormat
            val counters = player.videoDecoderCounters
            counters?.ensureUpdated()
            playbackStats = buildString {
                append("Durum: ").append(when (player.playbackState) { Player.STATE_READY -> if (player.isPlaying) "Oynatılıyor" else "Hazır"; Player.STATE_BUFFERING -> "Tamponlanıyor"; Player.STATE_ENDED -> "Bitti"; else -> "Bekliyor" })
                append("\nGörüntü: ").append(video?.let { "${it.width} × ${it.height}" } ?: "—")
                append("\nVideo codec: ").append(video?.codecs ?: video?.sampleMimeType ?: "—")
                append("\nKare hızı: ").append(video?.frameRate?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.2f FPS", it) } ?: "—")
                append("\nVideo bitrate: ").append(video?.bitrate?.takeIf { it > 0 }?.let { "${it / 1000} kbps" } ?: "—")
                append("\nSes: ").append(audio?.codecs ?: audio?.sampleMimeType ?: "—")
                append(" / ").append(audio?.channelCount?.takeIf { it > 0 } ?: "—").append(" kanal")
                append("\nTampon: ").append(player.totalBufferedDuration.coerceAtLeast(0L) / 1000).append(" sn")
                append("\nAtlanan kare: ").append(counters?.droppedBufferCount ?: 0)
                append("\nCanlı yayın: ").append(if (player.isCurrentMediaItemLive) "Evet" else "Hayır")
                append("\nSarılabilir: ").append(if (player.isCurrentMediaItemSeekable) "Evet" else "Hayır")
                val offset = player.currentLiveOffset
                if (offset != C.TIME_UNSET) append("\nCanlı yayın gecikmesi: ").append(offset / 1000).append(" sn")
                if (playbackErrorCode.isNotBlank()) append("\nSon hata: ").append(playbackErrorCode)
            }
            delay(1000L)
        }
    }
    val latestRecovery = rememberUpdatedState<() -> Unit> { recoverPlayback() }
    val latestReadyItem = rememberUpdatedState(currentChannel)
    val latestRadioMode = rememberUpdatedState(mediaMode == "radio" || currentChannel?.let(::hayIsRadioEntry) == true)
    val latestReadyPlaybackAllowed = rememberUpdatedState(mayPlaySelectedEntry)
    LaunchedEffect(player, activePlaybackUrl) {
        var bufferingSince = 0L
        var readySince = 0L
        while (true) {
            delay(1000L)
            val now = android.os.SystemClock.elapsedRealtime()
            val active = playerLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && player.playWhenReady
            if (active && player.playbackState == Player.STATE_BUFFERING) {
                readySince = 0L
                if (bufferingSince == 0L) bufferingSince = now
                if (now - bufferingSince >= 25_000L) {
                    latestRecovery.value()
                    bufferingSince = now
                }
            } else {
                bufferingSince = 0L
                if (active && player.isPlaying) {
                    if (readySince == 0L) readySince = now
                    if (now - readySince >= 30_000L) reconnectAttempts = 0
                } else readySince = 0L
            }
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackErrorCode = error.errorCodeName
                playbackError = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Ağ bağlantısı kurulamadı. İnternet ve kaynağı kontrol edin."
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "Yayın sunucusu isteği reddetti veya yayın bulunamadı."
                    PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> "Cihaz bu yayının görüntü veya ses kodlamasını çözemedi."
                    else -> "Yayın oynatılamadı. Kaynak adresini kontrol edin."
                }
                if (!latestLocalTimeshiftFailure.value()) latestRecovery.value()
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
                    if (title.isNotBlank() && latestRadioMode.value) {
                        radioNowPlaying = title
                        break
                    }
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = ""
                }
                if (playbackState == Player.STATE_READY && player.playWhenReady && latestReadyPlaybackAllowed.value) {
                    latestReadyItem.value?.takeIf { it.kind != "series" && it.sourceId !in setOf("external-share", "haytv-recording") }?.let { item ->
                        val key = item.sourceId + "|" + item.id
                        prefs.edit().putString("last_successful_entry", key).apply()
                    }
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
            playbackRequested = false
            reconnectJob?.cancel(); reconnectJob = null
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
    LaunchedEffect(controlsVisible, browseFocusSignal, channelRailVertical, toolsDrawer, libraryDialog) {
        if (controlsVisible && !toolsDrawer && !libraryDialog && !sourceCenterVisible && !sourceListDialog && !sourceDialog && !searchDialog && !epgDialog && !settingsDialog && !categoryDialog && shownChannels.isNotEmpty()) {
            val railIndex = browseChannelIndex.coerceIn(0, shownChannels.lastIndex) + if (channelRailVertical) 1 else 0
            if (channelRailState.layoutInfo.visibleItemsInfo.none { it.index == railIndex }) {
                channelRailState.scrollToItem(railIndex)
            }
            kotlinx.coroutines.yield()
            runCatching { channelEntryFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(epgDialog) {
        if (epgDialog) { delay(100); runCatching { epgCloseFocusRequester.requestFocus() } }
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
        toolsDrawer, libraryDialog, sourceListDialog, sourceDialog, sourceCenterVisible, searchDialog,
        epgDialog, settingsDialog, quickMenuDialog, multiViewDialog, controlsVisible
    ) {
        val modalOpen = toolsDrawer || libraryDialog || sourceListDialog || sourceDialog || sourceCenterVisible ||
            searchDialog || epgDialog || settingsDialog || quickMenuDialog || multiViewDialog
        if (!modalOpen) {
            kotlinx.coroutines.yield()
            if (controlsVisible && shownChannels.isNotEmpty()) {
                runCatching { channelEntryFocusRequester.requestFocus() }
            } else if (controlsVisible) {
                runCatching { topSourceFocusRequester.requestFocus() }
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

    val latestTouchStep = rememberUpdatedState<(Int) -> Unit> { stepChannel(it) }
    val latestTouchSeek = rememberUpdatedState<(Long) -> Unit> { seekBy(it) }
    val latestTouchVolume = rememberUpdatedState<(Float) -> Unit> { adjustVolume(it) }
    val latestTouchDuration = rememberUpdatedState(duration)
    val latestSeekInterval = rememberUpdatedState(seekSeconds * 1000L)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black)
            .focusRequester(playerRootFocusRequester)
            .onPreviewKeyEvent { event ->
                val pressedKeyCode = event.nativeKeyEvent.keyCode
                // A press which opened controls belongs to playback until its matching release.
                // Holding OK must not immediately activate a newly focused control.
                if (event.type == KeyEventType.KeyUp && consumedPlaybackKeys.remove(pressedKeyCode)) return@onPreviewKeyEvent true
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount > 0 &&
                    pressedKeyCode in consumedPlaybackKeys && controlsVisible) return@onPreviewKeyEvent true
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) consumedPlaybackKeys.remove(pressedKeyCode)
                if (event.type == KeyEventType.KeyDown && controlsVisible) remoteNavigationPulse++
                if (event.type == KeyEventType.KeyUp && pressedKeyCode == capturedRemoteKeyCode) {
                    capturedRemoteKeyCode = -1; HayTvRemoteActionBus.capturingKey = false
                    return@onPreviewKeyEvent true
                }
                if (event.type == KeyEventType.KeyDown && pressedKeyCode == capturedRemoteKeyCode) return@onPreviewKeyEvent true
                if (remoteAutoDetect && !controlsVisible && event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) {
                    val source = event.nativeKeyEvent.source
                    val gamepadSource = android.view.InputDevice.SOURCE_GAMEPAD
                    if (source and gamepadSource == gamepadSource) changeRemoteProfile("gamepad")
                }
                val captureAction = keyCaptureAction
                if (captureAction != null && event.type == KeyEventType.KeyDown) {
                    val reservedCodes = setOf(android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT, android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_HOME, android.view.KeyEvent.KEYCODE_POWER, android.view.KeyEvent.KEYCODE_VOLUME_UP, android.view.KeyEvent.KEYCODE_VOLUME_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_MUTE, android.view.KeyEvent.KEYCODE_MENU, android.view.KeyEvent.KEYCODE_APP_SWITCH, android.view.KeyEvent.KEYCODE_TV_POWER, android.view.KeyEvent.KEYCODE_SLEEP)
                    if (pressedKeyCode <= 0 || pressedKeyCode in reservedCodes) { playbackError = "Sistem tuşları yeniden atanamaz."; return@onPreviewKeyEvent true }
                    capturedRemoteKeyCode = pressedKeyCode
                    bindRemoteKey(captureAction, pressedKeyCode)
                    return@onPreviewKeyEvent true
                }
                if (playerControlsLocked && pressedKeyCode != remoteKeyMappings["lock_controls"] && !controlsVisible) {
                    remotePendingTaps.values.forEach { it.cancel() }
                    remotePendingTaps.clear()
                    remoteActiveKeys.clear()
                    remoteHandledLong.clear()
                    if (event.type == KeyEventType.KeyDown && (event.key == Key.Back || event.key == Key.Escape || event.key == Key.Enter || event.key == Key.DirectionCenter || pressedKeyCode == android.view.KeyEvent.KEYCODE_MENU)) {
                        consumedPlaybackKeys.add(pressedKeyCode)
                        controlsVisible = true
                    }
                    return@onPreviewKeyEvent true
                }
                // Core TV navigation must work regardless of imported custom profiles.
                // When controls are open Compose owns D-pad and OK; do not intercept child clicks.
                if (pressedKeyCode in setOf(android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                    android.view.KeyEvent.KEYCODE_DPAD_CENTER, android.view.KeyEvent.KEYCODE_ENTER,
                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                    if (controlsVisible || sourceCenterVisible || epgDialog || toolsDrawer || libraryDialog) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyDown) {
                        consumedPlaybackKeys.add(pressedKeyCode)
                        val action = when (pressedKeyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_UP -> "up"
                            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> "down"
                            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> "left"
                            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
                            else -> "ok"
                        }
                        if (action != "ok" || event.nativeKeyEvent.repeatCount == 0) dispatchRemoteAction(action)
                    }
                    return@onPreviewKeyEvent true
                }
                val shortAction = remoteKeyMappings.entries.firstOrNull { it.value == pressedKeyCode && !it.key.contains("/") }?.key
                val longAction = remoteKeyMappings.entries.firstOrNull { it.value == pressedKeyCode && it.key.startsWith("long/") }?.key?.substringAfter("/")
                val doubleAction = remoteKeyMappings.entries.firstOrNull { it.value == pressedKeyCode && it.key.startsWith("double/") }?.key?.substringAfter("/")
                if (longAction != null || doubleAction != null) {
                    if (event.type == KeyEventType.KeyDown) {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            remoteActiveKeys.add(pressedKeyCode)
                            remoteHandledLong.remove(pressedKeyCode)
                        } else if (longAction != null && pressedKeyCode in remoteActiveKeys &&
                            event.nativeKeyEvent.eventTime - event.nativeKeyEvent.downTime >= remoteLongMs.toLong() &&
                            remoteHandledLong.add(pressedKeyCode)) {
                            remotePendingTaps.remove(pressedKeyCode)?.cancel()
                            dispatchRemoteAction(longAction)
                        }
                    } else if (event.type == KeyEventType.KeyUp && remoteActiveKeys.remove(pressedKeyCode)) {
                        if (!remoteHandledLong.remove(pressedKeyCode)) {
                            if (longAction != null && event.nativeKeyEvent.eventTime - event.nativeKeyEvent.downTime >= remoteLongMs.toLong()) {
                                remotePendingTaps.remove(pressedKeyCode)?.cancel()
                                dispatchRemoteAction(longAction)
                            } else if (doubleAction != null) {
                                val previousTap = remotePendingTaps.remove(pressedKeyCode)
                                if (previousTap != null) {
                                    previousTap.cancel()
                                    dispatchRemoteAction(doubleAction)
                                } else {
                                    remotePendingTaps[pressedKeyCode] = scope.launch {
                                        delay(remoteDoubleMs.toLong())
                                        remotePendingTaps.remove(pressedKeyCode)
                                        shortAction?.let { latestRemoteAction.value(it) }
                                    }
                                }
                            } else shortAction?.let { dispatchRemoteAction(it) }
                        }
                    }
                    return@onPreviewKeyEvent true
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (shortAction != null) {
                    if (event.nativeKeyEvent.repeatCount == 0) dispatchRemoteAction(shortAction)
                    return@onPreviewKeyEvent true
                }
                if (pressedKeyCode in remoteLongOnlyKeys && event.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent true
                val repeatStep = 1 + (event.nativeKeyEvent.repeatCount / 3).coerceIn(0, 6)
                if (!controlsVisible && (mediaMode == "live" || mediaMode == "radio") &&
                    pressedKeyCode in android.view.KeyEvent.KEYCODE_0..android.view.KeyEvent.KEYCODE_9) {
                    if (event.nativeKeyEvent.repeatCount == 0) {
                        remoteChannelDigits = (remoteChannelDigits + (pressedKeyCode - android.view.KeyEvent.KEYCODE_0)).takeLast(9)
                    }
                    return@onPreviewKeyEvent true
                }
                when (event.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_BUTTON_A,
                    android.view.KeyEvent.KEYCODE_BUTTON_B,
                    android.view.KeyEvent.KEYCODE_BUTTON_X,
                    android.view.KeyEvent.KEYCODE_BUTTON_Y,
                    android.view.KeyEvent.KEYCODE_BUTTON_L1,
                    android.view.KeyEvent.KEYCODE_BUTTON_R1,
                    android.view.KeyEvent.KEYCODE_BUTTON_START,
                    android.view.KeyEvent.KEYCODE_BUTTON_SELECT -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            dispatchRemoteAction(when (pressedKeyCode) {
                                android.view.KeyEvent.KEYCODE_BUTTON_A -> "ok"
                                android.view.KeyEvent.KEYCODE_BUTTON_B -> "back"
                                android.view.KeyEvent.KEYCODE_BUTTON_X -> "play_pause"
                                android.view.KeyEvent.KEYCODE_BUTTON_Y -> "epg"
                                android.view.KeyEvent.KEYCODE_BUTTON_L1 -> "channel_prev"
                                android.view.KeyEvent.KEYCODE_BUTTON_R1 -> "channel_next"
                                android.view.KeyEvent.KEYCODE_BUTTON_START -> "menu"
                                else -> "controls"
                            })
                        }
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_PROG_RED,
                    android.view.KeyEvent.KEYCODE_PROG_GREEN,
                    android.view.KeyEvent.KEYCODE_PROG_YELLOW,
                    android.view.KeyEvent.KEYCODE_PROG_BLUE,
                    android.view.KeyEvent.KEYCODE_LAST_CHANNEL,
                    android.view.KeyEvent.KEYCODE_GUIDE -> {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            dispatchRemoteAction(when (pressedKeyCode) {
                                android.view.KeyEvent.KEYCODE_PROG_RED, android.view.KeyEvent.KEYCODE_LAST_CHANNEL -> "last_channel"
                                android.view.KeyEvent.KEYCODE_PROG_GREEN, android.view.KeyEvent.KEYCODE_GUIDE -> "epg"
                                android.view.KeyEvent.KEYCODE_PROG_YELLOW -> "search"
                                else -> "history"
                            })
                        }
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_MENU -> {
                        controlsVisible = true
                        quickMenuDialog = true
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_INFO -> {
                        controlsVisible = true
                        toolsDrawer = !toolsDrawer
                        libraryDialog = false
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_CHANNEL_UP -> {
                        stepChannel(-repeatStep)
                        return@onPreviewKeyEvent true
                    }
                    android.view.KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        stepChannel(repeatStep)
                        return@onPreviewKeyEvent true
                    }
                }
                when (event.key) {
                    Key.DirectionLeft -> {
                        if (controlsVisible) false else dispatchRemoteAction("left", repeatStep)
                    }
                    Key.DirectionRight -> {
                        if (controlsVisible) false else dispatchRemoteAction("right", repeatStep)
                    }
                    Key.DirectionUp -> {
                        if (controlsVisible) false else dispatchRemoteAction("up", repeatStep)
                    }
                    Key.DirectionDown -> {
                        if (controlsVisible) false else dispatchRemoteAction("down", repeatStep)
                    }
                    Key.Enter, Key.DirectionCenter -> {
                        if (event.nativeKeyEvent.repeatCount > 0) true
                        else if (!controlsVisible) dispatchRemoteAction("ok") else false
                    }
                    Key.MediaNext -> { stepChannel(1); true }
                    Key.MediaPrevious -> { stepChannel(-1); true }
                    Key.MediaPlayPause -> { togglePlayback(); true }
                    Key.MediaPlay -> { playActivePlayer(); true }
                    Key.MediaPause -> { pauseActivePlayer(); true }
                    Key.MediaFastForward -> { if (mediaMode != "live" && mediaMode != "radio") seekBy(30_000L); true }
                    Key.MediaRewind -> { if (mediaMode != "live" && mediaMode != "radio") seekBy(-30_000L); true }
                    Key.Back, Key.Escape -> {
                        handlePlayerBack()
                        true
                    }
                    else -> false
                }
            }
            .focusable(enabled = !controlsVisible)
            .pointerInput(mediaMode, controlsVisible, playerControlsLocked) {
                // Menüler açıkken raf ve düğmeler kendi dokunma hareketlerini yönetir.
                if (playerControlsLocked || controlsVisible) return@pointerInput
                var dragX = 0f
                var dragY = 0f
                var dragStartX = 0f
                detectDragGestures(
                    onDragStart = { start ->
                        dragX = 0f
                        dragY = 0f
                        dragStartX = start.x
                    },
                    onDrag = { change, amount ->
                        dragX += amount.x
                        dragY += amount.y
                        change.consume()
                    },
                    onDragEnd = {
                        val threshold = 36.dp.toPx()
                        if (maxOf(kotlin.math.abs(dragX), kotlin.math.abs(dragY)) <= threshold) return@detectDragGestures
                        if (kotlin.math.abs(dragX) > kotlin.math.abs(dragY)) {
                            if (mediaMode == "live" || mediaMode == "radio") {
                                latestTouchStep.value(if (dragX > 0f) -1 else 1)
                            } else {
                                val ratio = (kotlin.math.abs(dragX) / size.width.coerceAtLeast(1)).coerceIn(.03f, .35f)
                                val videoDuration = latestTouchDuration.value
                                val jump = if (videoDuration > 0L) (videoDuration * ratio).toLong() else 10_000L
                                latestTouchSeek.value(if (dragX > 0f) jump else -jump)
                            }
                        } else {
                            val fraction = dragStartX / size.width.coerceAtLeast(1)
                            when {
                                fraction < .33f -> {
                                    (context as? Activity)?.window?.let { window ->
                                        val current = window.attributes.screenBrightness.takeIf { it >= 0f } ?: .5f
                                        val attributes = window.attributes
                                        attributes.screenBrightness = (current - dragY / size.height.coerceAtLeast(1) * .8f).coerceIn(.05f, 1f)
                                        window.attributes = attributes
                                    }
                                }
                                fraction > .67f -> latestTouchVolume.value(-dragY / size.height.coerceAtLeast(1) * 1.2f)
                                else -> latestTouchStep.value(if (dragY < 0f) 1 else -1)
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Move && event.changes.any {
                                it.type == androidx.compose.ui.input.pointer.PointerType.Mouse && !it.pressed
                            }) controlsVisible = true
                    }
                }
            }
            .pointerInput(playerControlsLocked) {
                detectTapGestures(
                    onTap = { if (playerControlsLocked) controlsVisible = true else controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (!playerControlsLocked) {
                            latestTouchSeek.value(if (offset.x < size.width / 2f) -latestSeekInterval.value else latestSeekInterval.value)
                            controlsVisible = true
                        }
                    },
                    onLongPress = { controlsVisible = true; if (!playerControlsLocked) quickMenuDialog = true }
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

        HayTvUiSection {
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
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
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
            modifier = Modifier.fillMaxSize().focusProperties { canFocus = false }.then(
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

        if (recordingActive) Text("● KAYIT", color = Color(0xFFFF7777), fontSize = 11.sp, modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 4.dp))
        if (controlsVisible && playbackError.isNotBlank() && !toolsDrawer && !libraryDialog && !sourceCenterVisible) {
            Text(playbackError, color = Color(0xFFFFB4A9), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(.72f)).padding(8.dp))
        }
        if (startupRemaining > 0 && controlsVisible) Text("Kaynaklar yükleniyor: $startupRemaining", color = HayTextMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = topBarHeight * 1.8f))
        if (controlsVisible && !epgDialog && !toolsDrawer && !libraryDialog && !sourceCenterVisible) {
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
            PlayerTopAction(Icons.Rounded.PlaylistAdd, "Kaynaklar", wide, Modifier.focusRequester(topSourceFocusRequester)) {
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
                    val nowProgram = currentProgram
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
            MediaModePill("TV", Icons.Rounded.LiveTv, modeCounts[0], mediaMode == "live",
                modeCounts[0] > 0, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("live") }
            MediaModePill("DİZİ", Icons.Rounded.Theaters,
                modeCounts[1], mediaMode == "series",
                modeCounts[1] > 0, wide, 0.65f, Modifier.weight(1f)) {
                if (selectedSeries != null) {
                    channels = allEntries.filter { it.kind == "series" }
                    selectedSeries = null
                    channelIndex = 0
                    category = "Tümü"
                    player.pause()
                } else setMediaMode("series")
            }
            MediaModePill("FİLM", Icons.Rounded.Movie, modeCounts[2], mediaMode == "movie",
                modeCounts[2] > 0, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("movie") }
            MediaModePill("RADYO", Icons.Rounded.Radio, modeCounts[3], mediaMode == "radio",
                sources.any { it.type == "radio-browser" } || modeCounts[3] > 0, wide, 0.65f, Modifier.weight(1f)) { setMediaMode("radio") }
            MediaModePill("FAVORİ TV", Icons.Rounded.Star,
                modeCounts[4],
                mediaMode == "live" && category == "Favori TV",
                modeCounts[4] > 0,
                wide, 0.65f, Modifier.weight(1f)) {
                setMediaMode("live")
                category = "Favori TV"
            }
            MediaModePill("FAVORİ RADYO", Icons.Rounded.Star,
                modeCounts[5],
                mediaMode == "radio" && category == "Favori Radyo",
                modeCounts[5] > 0,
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
                    val selected = category == item.filterKey
                    var categoryFocused by remember(item.filterKey) { mutableStateOf(false) }
                    Row(
                        Modifier.onFocusChanged { categoryFocused = it.isFocused }
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (categoryFocused) item.accent.copy(alpha = .55f) else if (selected) item.accent.copy(alpha = .28f) else Color.White.copy(.055f))
                            .border(if (categoryFocused) 2.dp else if (selected) 1.2.dp else .6.dp,
                                if (categoryFocused) Color.White else if (selected) item.accent else Color.White.copy(.14f), RoundedCornerShape(10.dp))
                            .clickable {
                                category = item.filterKey
                                browseChannelIndex = 0
                                browseFocusSignal += 1
                            }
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
                modifier = Modifier.align(Alignment.CenterEnd)
                    .padding(end = horizontal, top = if (compactLandscape) topBarHeight + 58.dp else screenHeight * 0.19f, bottom = bottomBarHeight + 8.dp)
                    .width(if (wide) 154.dp else 112.dp)
                    .heightIn(max = screenHeight * if (compactLandscape) 0.42f else 0.62f)
                    .focusRestorer().focusGroup()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD9090C14))
                    .border(1.dp, Color.White.copy(.16f), RoundedCornerShape(18.dp))
                    .padding(6.dp),
                state = channelRailState,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                item { IconButton(onClick = { stepChannel(-1) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "Önceki kanal", tint = Color.White)
                } }
                itemsIndexed(visibleChannels) { absoluteIndex, entry ->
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
                            .clickable { selectChannel(absoluteIndex) }.padding(horizontal = 5.dp),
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
                item { IconButton(onClick = { stepChannel(1) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Sonraki kanal", tint = Color.White)
                } }
            }
        } else {
            LazyRow(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(start = horizontal, end = horizontal, bottom = bottomBarHeight + 4.dp)
                    .height(channelStripHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xD90D1523), Color(0xC9080D16), Color(0xE6101724))))
                    .border(1.1.dp, Color.White.copy(.18f), RoundedCornerShape(18.dp))
                    .focusRestorer().focusGroup()
                      .padding(horizontal = 6.dp, vertical = 4.dp),
                state = channelRailState,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (wide) 5.dp else 3.dp)
            ) {
                itemsIndexed(visibleChannels) { absoluteIndex, entry ->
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
                            .clickable { selectChannel(absoluteIndex) }.padding(2.dp),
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
            PlayerTransportButton(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", wide, 40.dp, 30.dp, enabled = !playerControlsLocked) { togglePlayback() }
            if (mediaMode != "live" && mediaMode != "radio") {
                PlayerTransportButton(Icons.Rounded.SkipPrevious, "Önceki bölüm / içerik", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(-1) }
                PlayerTransportButton(Icons.Rounded.Replay10, "$seekSeconds saniye geri sar", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(-seekSeconds * 1000L) }
            }
            if (mediaMode == "live" || mediaMode == "radio") {
                PlayerTransportButton(Icons.Rounded.SkipPrevious, "Önceki kanal", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { stepChannel(-1) }
                PlayerTransportButton(Icons.Rounded.Replay10, "$seekSeconds saniye geri", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(-seekSeconds * 1000L) }
                PlayerTransportButton(Icons.Rounded.Forward10, "$seekSeconds saniye ileri", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(seekSeconds * 1000L) }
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
                    onSubtitles = { openTrackPicker(C.TRACK_TYPE_TEXT, "Altyazı") },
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
                PlayerTransportButton(Icons.Rounded.Forward10, "$seekSeconds saniye ileri sar", wide, 34.dp, 26.dp, enabled = !playerControlsLocked) { seekBy(seekSeconds * 1000L) }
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
                    onAspect = ::cycleAspectMode,
                    onSubtitles = { openTrackPicker(C.TRACK_TYPE_TEXT, "Altyazı") },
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
                    live = false
                )
            }
        }
        }


        }

        HayTvUiSection {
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
                                    val loaded = entries.map { it.copy(sourceId = item.id) }
                                    require(loaded.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                        "Bu kaynakta TV, film veya dizi içeriği bulunamadı."
                                    }
                                    allEntries = allEntries.filterNot { it.sourceId == item.id } + loaded
                                    activeSourceId = item.id
                                    val initialMode = when {
                                        loaded.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                                        loaded.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                                        loaded.any { it.kind == "movie" } -> "movie"
                                        else -> "series"
                                    }
                                    setMediaMode(initialMode, item.id)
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
                            sourcePortalProfile = HayTvPortalProfile(item.portalModel, item.portalSerial, item.portalDeviceId, item.portalTimeZone)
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
                onPortalTest = ::testPortal,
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
                            val loaded = entries.map { it.copy(sourceId = item.id) }
                            require(loaded.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                "Bu kaynakta TV, film veya dizi içeriği bulunamadı."
                            }
                            allEntries = allEntries.filterNot { it.sourceId == item.id } + loaded
                            activeSourceId = item.id
                            val initialMode = when {
                                loaded.any { it.kind == "live" && hayIsRadioEntry(it) } -> "radio"
                                loaded.any { it.kind == "live" } -> "live"
                                loaded.any { it.kind == "movie" } -> "movie"
                                else -> "series"
                            }
                            setMediaMode(initialMode, item.id)
                            sourceCenterVisible = false
                        }.onFailure { sourceCenterError = it.message ?: "Kaynak açılamadı." }
                        sourceCenterLoading = false
                    }
                },
                onEditSource = { item ->
                    editingSourceId = item.id
                    sourceName = item.name
                    sourceType = item.type
                            sourcePortalProfile = HayTvPortalProfile(item.portalModel, item.portalSerial, item.portalDeviceId, item.portalTimeZone)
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
        portalTestReport?.let { report ->
            AlertDialog(onDismissRequest = { portalTestReport = null }, title = { Text("Portal bağlantı teşhisi") }, text = { Text(report) }, confirmButton = { TextButton(onClick = { portalTestReport = null }) { Text("Kapat") } })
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
                        listOf("m3u" to "M3U", "xtream" to "Xtream", "url" to "Tekil URL", "hls" to "HLS", "dash" to "DASH", "rtsp" to "RTSP", "json" to "JSON", "txt" to "TXT", "archive" to "ZIP", "file" to "Dosya", "stremio" to "Stremio", "stalker" to "Stalker / MAC", "enigma2" to "Enigma2", "tvheadend" to "TVHeadend", "nexus" to "Nexus")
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
                            minLines = if (sourceType in setOf("json", "m3u", "txt")) 3 else 1,
                            maxLines = if (sourceType in setOf("json", "m3u", "txt")) 8 else 1,
                            singleLine = sourceType !in setOf("json", "m3u", "txt"),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedLabelColor = HayPurpleBright, unfocusedLabelColor = HayTextMuted, cursorColor = HayPurpleBright)
                        )
                    }
                    if (sourceType in setOf("xtream", "stalker", "enigma2", "tvheadend")) {
                        OutlinedTextField(value = sourceUsername, onValueChange = { sourceUsername = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text(if (sourceType == "stalker") "Yetkili MAC adresi" else "Kullanıcı adı") }, singleLine = true)
                        OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), label = { Text("Şifre") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                    }
                    if (sourceType == "stalker") {
                        HayTvPortalProfileFields(sourcePortalProfile, { sourcePortalProfile = it }, isTelevisionDevice, keyboardController)
                        TextButton(onClick = { testPortal(IptvSource(id = editingSourceId.ifBlank { "portal-test" }, name = sourceName, type = "stalker", address = sourceUrl.trim(), username = sourceUsername.trim(), epgUrl = epgAddress.trim(), portalModel = sourcePortalProfile.model, portalSerial = sourcePortalProfile.serial, portalDeviceId = sourcePortalProfile.deviceId, portalTimeZone = sourcePortalProfile.zone)) }, enabled = !loading && sourceUrl.isNotBlank() && sourceUsername.isNotBlank()) { Text("Portal bağlantısını test et") }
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
                        "rtsp" -> uri?.scheme.equals("rtsp", true) && !uri?.host.isNullOrBlank()
                        "m3u", "txt" -> address.startsWith("#EXTM3U", true) || address.startsWith("#EXTINF", true) || (sourceType == "txt" && address.contains('\n')) || !address.isBlank()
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
                                password = sourcePassword, epgUrl = epgAddress.trim(),
                                userAgent = sources.firstOrNull { it.id == editingSourceId }?.userAgent.orEmpty(),
                                referer = sources.firstOrNull { it.id == editingSourceId }?.referer.orEmpty(),
                                customHeaders = sources.firstOrNull { it.id == editingSourceId }?.customHeaders.orEmpty(),
                                timeoutSeconds = sources.firstOrNull { it.id == editingSourceId }?.timeoutSeconds ?: 20,
                                portalModel = sourcePortalProfile.model, portalSerial = sourcePortalProfile.serial,
                                portalDeviceId = sourcePortalProfile.deviceId, portalTimeZone = sourcePortalProfile.zone
                            )
                            runCatching {
                                require(source.type != "xtream" || (source.username.isNotBlank() && source.password.isNotBlank())) { "Xtream kullanıcı adı ve şifresi gerekli." }
                                val entries = loadHayTvEntries(context, source)
                                require(entries.any { it.kind in setOf("live", "movie", "series", "episode") }) {
                                    "Kaynakta TV, film veya dizi içeriği bulunamadı."
                                }
                                IptvHomeContentRepository.save(context, source, entries)
                                val saved = IptvVault.load(context).filterNot { it.id == source.id } + source
                                IptvVault.save(context, saved); sources = HAYALOS_BUILTIN_IPTV_SOURCES + saved; activeSourceId = source.id
                                editingSourceId = ""
                                allEntries = allEntries.filterNot { it.sourceId == source.id } +
                                    entries.map { it.copy(sourceId = source.id) }
                                val initialMode = when {
                                    entries.any { it.kind == "live" && !hayIsRadioEntry(it) } -> "live"
                                    entries.any { hayIsRadioEntry(it) } -> "radio"
                                    entries.any { it.kind == "movie" } -> "movie"
                                    else -> "series"
                                }
                                setMediaMode(initialMode, source.id)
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

        }

        HayTvUiSection {
        if (recordingsDialog) AlertDialog(onDismissRequest = { recordingsDialog = false }, title = { Text("Kayıtlarım") }, text = {
            LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (recordings.isEmpty()) item { Text("Henüz tamamlanmış kayıt yok.") }
                items(recordings, key = { it.id }) { record ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            val entry = IptvEntry(id = record.id, name = record.title, streamUrl = record.uri, group = "Kayıtlarım", kind = "movie", sourceId = "haytv-recording", versionLabel = "HLS")
                            allEntries = allEntries.filterNot { it.sourceId == "haytv-recording" && it.id == record.id } + entry
                            recordingsDialog = false; openEntry(entry)
                        }, modifier = Modifier.weight(1f)) { Text(record.title + " • " + (record.bytes / 1024 / 1024) + " MB") }
                        TextButton(onClick = { recordingDelete = record }, enabled = currentChannel?.id != record.id) { Text("Sil") }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { recordingsDialog = false }) { Text("Kapat") } })
        recordingDelete?.let { record -> AlertDialog(onDismissRequest = { recordingDelete = null }, title = { Text("Kayıt silinsin mi?") }, text = { Text(record.title) }, confirmButton = { TextButton(onClick = { recordingDelete = null; scope.launch { withContext(Dispatchers.IO) { HayTvRecordings.delete(context, record.id) }; allEntries = allEntries.filterNot { it.sourceId == "haytv-recording" && it.id == record.id }; recordingRevision += 1 } }) { Text("Sil") } }, dismissButton = { TextButton(onClick = { recordingDelete = null }) { Text("Vazgeç") } }) }
        if (fullGuideDialog) AlertDialog(
            onDismissRequest = { fullGuideDialog = false }, title = { Text("Tüm kanal programları") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { guideDayOffset = (guideDayOffset - 1).coerceAtLeast(-7) }) { Text("‹") }
                    Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(guideDayStart)), modifier = Modifier.weight(1f))
                    TextButton(onClick = { guideDayOffset = (guideDayOffset + 1).coerceAtMost(7) }) { Text("›") }
                }
                OutlinedTextField(value = fullGuideSearch, onValueChange = { fullGuideSearch = it }, label = { Text("Kanal / program ara") }, singleLine = true, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController))
                if (fullGuideEntries.isEmpty()) Text("Bu tarihte eşleşen program yok.")
                LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(fullGuideEntries) { (entry, schedule) ->
                        Column(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { fullGuideDialog = false; epgDialog = true; openEntry(entry) }) { Text(entry.name, fontWeight = FontWeight.Bold) }
                            schedule.forEach { program ->
                                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(program.startMillis)) + "  " + program.title, color = HayTextMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp, bottom = 3.dp))
                            }
                        }
                    }
                }
            } }, confirmButton = { TextButton(onClick = { fullGuideDialog = false }) { Text("Kapat") } }
        )
        if (playbackStatsDialog) AlertDialog(onDismissRequest = { playbackStatsDialog = false }, title = { Text("Yayın istatistikleri") }, text = { Text(playbackStats, modifier = Modifier.verticalScroll(rememberScrollState())) }, confirmButton = { TextButton(onClick = { playbackStatsDialog = false }) { Text("Kapat") } })
        if (categoryDialog) AlertDialog(
            onDismissRequest = { categoryDialog = false }, title = { Text("Kategoriler") },
            text = { LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(visibleCategoryItems) { item -> TextButton(onClick = { category = item.filterKey; categoryDialog = false; browseChannelIndex = 0; browseFocusSignal += 1 }, modifier = Modifier.fillMaxWidth()) { Text(item.title + " • " + item.count) } }
            } }, confirmButton = { TextButton(onClick = { categoryDialog = false }) { Text("Kapat") } }
        )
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
                        .fillMaxHeight()
                        .width(if (wide) playerMaxWidth * .40f else minOf(playerMaxWidth * .92f, 270.dp))
                        .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                        .background(Color(0xD9161722))
                        .border(1.dp, Color.White.copy(.20f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 17.dp, vertical = 15.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("YAYIN AKIŞI", color = Color.White, fontSize = if (wide) 15.sp else 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            Text(currentChannel?.name ?: "Kanal seçilmedi", color = HayPurpleBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        PlayerTopAction(Icons.Rounded.Close, "Kapat", wide, Modifier.focusRequester(epgCloseFocusRequester)) { epgDialog = false }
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
                        val progress = ((guideNow - currentProgram.startMillis).toDouble() / (currentProgram.endMillis - currentProgram.startMillis).coerceAtLeast(1L)).toFloat().coerceIn(0f, 1f)
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(3.dp), color = HayPurpleBright)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { guideDayOffset = (guideDayOffset - 1).coerceAtLeast(-7) }, enabled = guideDayOffset > -7) { Text("‹") }
                        Text(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(guideDayStart)), color = Color.White, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        TextButton(onClick = { guideDayOffset = (guideDayOffset + 1).coerceAtMost(7) }, enabled = guideDayOffset < 7) { Text("›") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { guideDayOffset = 0; guideSearch = "" }) { Text("Bugün") }
                        TextButton(onClick = { fullGuideDialog = true }) { Text("Tüm kanallar") }
                    }
                    OutlinedTextField(value = guideSearch, onValueChange = { guideSearch = it }, modifier = Modifier.fillMaxWidth().hideHayTvKeyboardOnFocus(isTelevisionDevice, keyboardController), singleLine = true, label = { Text("Program ara", fontSize = 10.sp) })
                    val upcomingPrograms = selectedDayPrograms
                    if (upcomingPrograms.isEmpty()) {
                        Text(if (epgLoading) "Program rehberi yükleniyor…" else epgError.ifBlank { "Bu kanal için EPG programı bulunamadı." }, color = HayTextMuted, fontSize = 11.sp)
                        if (!epgLoading) TextButton(onClick = { guideSource?.let { epgCache.remove(it) }; epgRefreshSignal += 1 }) { Text("EPG'yi yenile") }
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = .12f))
                                .focusGroup(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(upcomingPrograms) { program ->
                                val archiveUrl = currentChannel?.let { hayTvArchiveUrl(it, program, guideNow, guideSource) }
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
                                        .then(if (archiveUrl != null) Modifier.clickable { recordingActive = false; localTimeshiftEnabled = false; localTimeshiftUrl = null; archiveSelection = archiveUrl to program.title; epgDialog = false; controlsVisible = false } else Modifier.focusable())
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
                                        program.title + if (archiveUrl != null) " • Arşiv" else "",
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

        }

        HayTvUiSection {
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
                                    .then(if (title == "Kaynaklar ve ekle") Modifier.focusRequester(toolsFirstFocusRequester) else Modifier)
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
                        if (needsPortalResolution) {
                            ToolAction(Icons.Rounded.Refresh, "Portal yayınını yenile", "Yetkili sağlayıcıdan yeni yayın bağlantısı al") { portalAutoRefreshed = false; portalResolutionAttempt += 1 }
                        }
                        if ((canLocalTimeshift && entryPlaybackKey !in lockedChannelKeys) || recordingActive) {
                            ToolAction(Icons.Rounded.FiberManualRecord, if (recordingActive) "Kaydı durdur" else "Yayını kaydet", "İzinli şifresiz HLS • 2 saat / 2 GB") {
                                if (recordingActive) recordingActive = false else { localTimeshiftEnabled = false; localTimeshiftUrl = null; recordingActive = true }
                            }
                        }
                        ToolAction(Icons.Rounded.Folder, "Kayıtlarım", "Saklanan yayınlar") { recordingsDialog = true }
                        if ((canLocalTimeshift || localTimeshiftEnabled) && !recordingActive) {
                            ToolAction(Icons.Rounded.History, if (localTimeshiftEnabled) "Yerel Timeshift durdur" else "Yerel Timeshift başlat", if (localTimeshiftEnabled && localTimeshiftUrl == null) "Tampon hazırlanıyor" else "Şifresiz HLS • En fazla 10 dakika / 128 MB") {
                                if (localTimeshiftEnabled) { localTimeshiftUrl = null; localTimeshiftEnabled = false } else localTimeshiftEnabled = true
                            }
                        }
                        if (archiveSelection != null || player.isCurrentMediaItemLive && player.isCurrentMediaItemSeekable) {
                            ToolAction(Icons.Rounded.LiveTv, "Canlı yayına dön", "Arşivden veya canlı yayın tamponundan çık") {
                                if (archiveSelection != null) archiveSelection = null else player.seekToDefaultPosition()
                            }
                        }
                        if (archiveSelection == null && !localTimeshiftEnabled && alternateIndex + 1 < playbackUrls.size) {
                            ToolAction(Icons.Rounded.PlayArrow, "Alternatif yayın", "Sağlayıcının sunduğu diğer akış") { latestAlternate.value() }
                        }
                        ToolAction(Icons.Rounded.PlaylistAdd, "Kaynaklar ve ekle", "Kayıtlı kaynaklar, hazır kataloglar ve yeni bağlantı") { sourceCenterError = ""; sourceCenterVisible = true }
                        ToolAction(Icons.Rounded.Search, "Ara", "Kanal, film ve dizi") { searchDialog = true }
                        ToolAction(Icons.Rounded.Info, "Yayın istatistikleri", "Codec, çözünürlük, FPS, tampon ve hata kodu") { playbackStatsDialog = true }
                        if (currentChannel?.kind in setOf("movie", "episode")) {
                            ToolAction(Icons.Rounded.Subtitles, "Harici altyazı ekle", "SRT, ASS, SSA, VTT, TTML") { subtitlePickKey = entryPlaybackKey; externalSubtitlePicker.launch(arrayOf("*/*")) }
                            if (externalSubtitle != null) ToolAction(Icons.Rounded.Close, "Harici altyazıyı kaldır", "Mevcut konumu koru") { subtitleResumePosition = player.currentPosition.coerceAtLeast(0L); externalSubtitle = null }
                        }
                        ToolAction(Icons.Rounded.List, "Kategoriler", "Tüm kaynak kategorileri") { categoryDialog = true }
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
                        TextButton(onClick = { libraryDialog = false; recordingsDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Kayıtlarım", color = HayPurpleBright) }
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
                        val catalogItems = remember(allEntries) { allEntries.filter { it.kind == "movie" || it.kind == "series" }.distinctBy { it.sourceId + "|" + it.id } }
                        if (catalogItems.isEmpty()) Text("Katalog içeriği bulunamadı. Kaynak ekleyin veya seçin.", color = HayTextMuted, fontSize = 11.sp)
                        val catalogPageSize = 100
                        var catalogPage by remember(catalogItems.size) { mutableIntStateOf(0) }
                        val catalogPages = ((catalogItems.size.toLong() + catalogPageSize - 1) / catalogPageSize).toInt().coerceAtLeast(1)
                        val safePage = catalogPage.coerceIn(0, catalogPages - 1)
                        Text("${catalogItems.size} içerik • Sayfa ${safePage + 1}/$catalogPages", color = HayTextMuted, fontSize = 11.sp)
                        Row {
                            TextButton(onClick = { catalogPage = (safePage - 1).coerceAtLeast(0) }, enabled = safePage > 0) { Text("Önceki") }
                            TextButton(onClick = { catalogPage = (safePage + 1).coerceAtMost(catalogPages - 1) }, enabled = safePage < catalogPages - 1) { Text("Sonraki") }
                        }
                        catalogItems.subList(safePage * catalogPageSize, minOf(catalogItems.size, (safePage + 1) * catalogPageSize)).forEach { entry ->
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

        }

        HayTvUiSection {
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
                                if (choice.groupIndex == -2) {
                                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
                                } else if (choice.groupIndex < 0) {
                                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                                        .setTrackTypeDisabled(trackDialogType, false)
                                        .clearOverridesOfType(trackDialogType)
                                        .build()
                                } else {
                                    val group = player.currentTracks.groups.getOrNull(choice.groupIndex)
                                    if (group != null && group.type == trackDialogType && choice.trackIndex in 0 until group.length && group.isTrackSupported(choice.trackIndex)) {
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
                    Text("Türkçe konuşmayı cihaz mikrofonundan algılar. TV hoparlörünün sesi duyulabilir olmalı; bu özellik korumalı uygulama sesini doğrudan yakalamaz. Ses tanıma bileşeni isteğe bağlı kurulur. İlk kullanımda çevrimdışı Türkçe model ve seçilen çeviri modeli indirilir.", color = HayTextMuted, fontSize = 12.sp)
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
                        else if (!HayalComponents.isInstalled(context, HayalComponent.SPEECH)) {
                            captionStatus = "Ses tanıma bileşenini kurduktan sonra Başlat'a bas."
                            HayalComponents.openInstaller(context, HayalComponent.SPEECH)
                        } else if (captionPermissionGranted) captionEnabled = true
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
        if (remoteResetConfirm) AlertDialog(
            onDismissRequest = { remoteResetConfirm = false },
            title = { Text("Kumanda ayarları sıfırlansın mı?") },
            text = { Text("Dört profilin özel tuş atamaları ve kumanda süreleri varsayılana döner. Diğer oynatıcı ayarları korunur.") },
            confirmButton = { TextButton(onClick = {
                clearRemotePending()
                remoteKeyMappings = emptyMap()
                remoteProfile = "tv"
                remoteLongMs = 550
                remoteDoubleMs = 300
                remoteAutoDetect = false
                remoteJoystickEnabled = true
                remoteJoystickThreshold = .60f
                keyCaptureAction = null
                val editor = prefs.edit()
                listOf("tv", "box", "universal", "gamepad").forEach { editor.remove("remote_profile_$it") }
                editor.putString("remote_active_profile", "tv").remove("remote_key_mappings")
                    .putInt("remote_long_ms", 550).putInt("remote_double_ms", 300)
                    .putBoolean("remote_auto_detect", false)
                    .putBoolean("remote_joystick_enabled", true).putFloat("remote_joystick_threshold", .60f).apply()
                remoteResetConfirm = false
                remoteBackupStatus = "Kumanda ayarları sıfırlandı."
            }) { Text("Sıfırla") } },
            dismissButton = { TextButton(onClick = { remoteResetConfirm = false }) { Text("Vazgeç") } }
        )

        }

        HayTvUiSection {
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
                    if (remoteTestMode) {
                        val native = event.nativeKeyEvent
                        if (event.type == KeyEventType.KeyDown && (event.key == Key.Back || event.key == Key.Escape)) {
                            remoteTestMode = false
                        } else {
                            val name = android.view.KeyEvent.keyCodeToString(native.keyCode).removePrefix("KEYCODE_")
                            val elapsed = (native.eventTime - native.downTime).coerceAtLeast(0L)
                            remoteTestResult = "$name • Kod: ${native.keyCode} • ${if (event.type == KeyEventType.KeyUp) "Bırakıldı" else "Basıldı"} • ${elapsed} ms • Tekrar: ${native.repeatCount}"
                        }
                        true
                    } else if (event.type == KeyEventType.KeyDown && captureAction != null) {
                        bindRemoteKey(captureAction, event.nativeKeyEvent.keyCode)
                        true
                    } else false
                },
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("Görüntü modu: " + listOf("Sığdır", "Yakınlaştır", "Doldur")[aspect], color = Color.White)
                Text("Etkin kaynak: " + (sources.firstOrNull { it.id == activeSourceId }?.name ?: "Yok"), color = HayTextMuted)
                Text("Ses, altyazı ve görüntü seçenekleri sağ kontrol panelindedir.", color = HayTextMuted)
                Text("Akıllı yön tuşları", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                Text("Oynatmada ↑ / ↓ önceki veya sonraki içerik, ← / → desteklenen yayında 10 saniye sarma. OK menüyü açar. Menüde yön tuşları odaklar arasında gezinir. TV/Radyo modunda sayı tuşları liste sırasına göre kanal seçer. Kırmızı: son kanal, yeşil: EPG, sarı: arama, mavi: geçmiş.", color = HayTextMuted, fontSize = 11.sp)
                Text("Kontrolleri otomatik gizleme: " + if (controlsHideSeconds == 0) "Kapalı" else "$controlsHideSeconds sn", color = Color.White)
                Slider(value = controlsHideSeconds.toFloat(), onValueChange = { controlsHideSeconds = it.toInt(); prefs.edit().putInt("controls_hide_seconds", controlsHideSeconds).apply() }, valueRange = 0f..60f, steps = 59)
                Text("İleri / geri sarma: $seekSeconds saniye", color = Color.White)
                Slider(value = seekSeconds.toFloat(), onValueChange = { seekSeconds = it.toInt(); prefs.edit().putInt("seek_seconds", seekSeconds).apply() }, valueRange = 5f..60f, steps = 10)
                Text("Oynatma tamponu", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                listOf("fast" to "Hızlı", "balanced" to "Dengeli", "stable" to "Kararlı").forEach { (key, label) ->
                    TextButton(onClick = { bufferProfile = key; IptvPreferences.setBufferProfile(context, key) }) {
                        Text((if (bufferProfile == key) "✓ " else "") + label)
                    }
                }
                if (bufferProfile != initialBufferProfile) Text("Yeni tampon profili oynatıcı yeniden açıldığında uygulanır.", color = HayTextMuted, fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Otomatik yayın kurtarma", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = autoRecover, onCheckedChange = { autoRecover = it; IptvPreferences.setAutoReconnect(context, it) })
                }
                Text("Kumanda profili", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                listOf("tv" to "Android TV", "box" to "TV Box", "universal" to "Evrensel", "gamepad" to "Gamepad").forEach { (profile, label) ->
                    TextButton(onClick = { changeRemoteProfile(profile) }) {
                        Text((if (remoteProfile == profile) "✓ " else "") + label, color = if (remoteProfile == profile) HayPurpleBright else HayTextMuted)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Gamepad otomatik tanıma", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = remoteAutoDetect, onCheckedChange = {
                        remoteAutoDetect = it
                        prefs.edit().putBoolean("remote_auto_detect", it).apply()
                    })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Analog joystick", color = Color.White, modifier = Modifier.weight(1f))
                    Switch(checked = remoteJoystickEnabled, onCheckedChange = {
                        remoteJoystickEnabled = it
                        prefs.edit().putBoolean("remote_joystick_enabled", it).apply()
                    })
                }
                Text("Joystick eşiği: ${(remoteJoystickThreshold * 100).toInt()}%", color = Color.White)
                Slider(value = remoteJoystickThreshold, onValueChange = {
                    remoteJoystickThreshold = it
                    prefs.edit().putFloat("remote_joystick_threshold", it).apply()
                }, valueRange = 0.40f..0.85f, steps = 8)
                TextButton(onClick = { remoteExport.launch("HayTv-kumanda-profilleri.json") }) { Text("Profilleri dışa aktar") }
                TextButton(onClick = { remoteImport.launch(arrayOf("application/json", "text/plain")) }) { Text("Profilleri içe aktar") }
                TextButton(onClick = { remoteResetConfirm = true }) { Text("Kumanda ayarlarını sıfırla") }
                if (remoteBackupStatus.isNotBlank()) Text(remoteBackupStatus, color = HayTextMuted, fontSize = 11.sp)
                Text("Uzun basma: $remoteLongMs ms", color = Color.White)
                Slider(value = remoteLongMs.toFloat(), onValueChange = {
                    remoteLongMs = it.toInt()
                    prefs.edit().putInt("remote_long_ms", remoteLongMs).apply()
                }, valueRange = 350f..1200f, steps = 16)
                Text("Çift basma aralığı: $remoteDoubleMs ms", color = Color.White)
                Slider(value = remoteDoubleMs.toFloat(), onValueChange = {
                    remoteDoubleMs = it.toInt()
                    prefs.edit().putInt("remote_double_ms", remoteDoubleMs).apply()
                }, valueRange = 200f..600f, steps = 7)
                TextButton(onClick = {
                    keyCaptureAction = null
                    remoteTestResult = "Kumandada bir tuşa basın."
                    remoteTestMode = true
                }) { Text("Kumanda tuş testi") }
                if (remoteTestMode) {
                    Text("Test açık • Çıkmak için Geri tuşuna basın.", color = HayPurpleBright, fontSize = 11.sp)
                    Text(remoteTestResult, color = Color.White, fontSize = 12.sp)
                    TextButton(onClick = { remoteTestMode = false }) { Text("Testi kapat") }
                }
                Text("Kumanda eşlemesi", color = HayPurpleBright, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("short" to "Kısa", "long" to "Uzun", "double" to "Çift").forEach { (mode, label) ->
                        TextButton(onClick = { remotePressMode = mode; keyCaptureAction = null }) {
                            Text(label, color = if (remotePressMode == mode) HayPurpleBright else HayTextMuted)
                        }
                    }
                }
                Text("Uzun: $remoteLongMs ms • Çift: $remoteDoubleMs ms. Uzun/çift atanan tuşun kısa işlevini de ayrıca atayın.", color = HayTextMuted, fontSize = 11.sp)
                Text(
                    if (keyCaptureAction == null) "Bir işlev için 'Tuş ata' seçip kumandada kullanmak istediğin tuşa bas." else "Şimdi kumandada bir tuşa bas: " + when (keyCaptureAction?.substringAfter("/")) {
                        "play_pause" -> "Oynat / Duraklat"
                        "controls" -> "Kontrolleri göster / gizle"
                        "channel_prev" -> "Önceki kanal / içerik"
                        "channel_next" -> "Sonraki kanal / içerik"
                        "volume_up" -> "Sesi artır"
                        "volume_down" -> "Sesi azalt"
                        "tools" -> "Araçlar menüsü"
                        "library" -> "Kütüphanem"
                        "seek_back" -> "$seekSeconds saniye geri sar"
                        "seek_forward" -> "$seekSeconds saniye ileri sar"
                        "mini_player" -> "Mini oynatıcı"
                        "last_channel" -> "Son izlenen kanal"
                        "epg" -> "Program rehberi"
                        "search" -> "Ara"
                        "history" -> "İzleme geçmişi"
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
                    "seek_back" to "$seekSeconds saniye geri sar",
                    "seek_forward" to "$seekSeconds saniye ileri sar",
                    "mini_player" to "Mini oynatıcı",
                    "last_channel" to "Son izlenen kanal",
                    "epg" to "Program rehberi",
                    "search" to "Ara",
                    "history" to "İzleme geçmişi",
                    "back" to "Geri"
                ).forEach { (action, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        val mappingKey = if (remotePressMode == "short") action else "$remotePressMode/$action"
                        val assignedCode = remoteKeyMappings[mappingKey]
                        Text(
                            assignedCode?.let { android.view.KeyEvent.keyCodeToString(it).removePrefix("KEYCODE_") } ?: "Varsayılan",
                            color = HayTextMuted,
                            fontSize = 10.sp
                        )
                        TextButton(onClick = { keyCaptureAction = mappingKey; HayTvRemoteActionBus.capturingKey = true }) { Text("Tuş ata") }
                        if (assignedCode != null) {
                            TextButton(onClick = {
                                remoteKeyMappings = remoteKeyMappings - mappingKey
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

        }

        HayTvUiSection {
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
}

/** Separate composable bytecode boundaries keep the full player below JVM method-size limits. */
@Composable
private fun HayTvUiSection(content: @Composable () -> Unit) {
    content()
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
            .clickable(onClick = onClick).padding(horizontal = if (wide) 16.dp else 9.dp, vertical = if (wide) 10.dp else 7.dp),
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
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(if (wide) 22.dp else 16.dp)) }
}

@Composable
private fun PlayerTopAction(
    icon: ImageVector,
    label: String,
    wide: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.height(if (wide) 34.dp else 27.dp).onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) HayPurple.copy(alpha = .42f) else Color(0xB80D101A))
            .border(if (focused) 1.5.dp else .8.dp,
                if (focused) Color.White else HayPurpleBright.copy(alpha = .42f), shape)
            .clickable(onClick = onClick)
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
            .clickable(enabled = enabled, onClick = onClick),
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
            .clickable(enabled = enabled, onClick = onClick),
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
            .clickable(enabled = enabled, onClick = onClick)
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
            .clickable(enabled = enabled, onClick = onClick),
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