@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.hayalos.launcher

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Rational
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun findPlayerActivity(context: Context): Activity? {
    var current: Context? = context
    while (current != null) {
        if (current is Activity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

private fun modernIsRadioEntry(item: IptvEntry): Boolean =
    item.sourceId.equals("radio-browser", true) || item.group.contains("radyo", true) ||
        item.group.contains("radio", true) || item.id.startsWith("radio:", true)

private fun modernNormalizeEpgName(value: String): String =
    java.text.Normalizer.normalize(value.lowercase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\b(hd|sd|uhd|4k|tv)\\b"), "")
        .filter { it.isLetterOrDigit() }

private fun formatModernPlayerTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000L
    return "%02d:%02d".format(seconds / 60L, seconds % 60L)
}

@Composable
internal fun LiveTvCinemaPlayerModern(
    entry: IptvEntry,
    entries: List<IptvEntry>,
    source: IptvSource?,
    favorites: Set<String>,
    programs: List<IptvProgram>,
    onFavorite: (String, String) -> Unit,
    onSelect: (IptvEntry) -> Unit,
    onBack: () -> Unit,
    onRefreshSource: () -> Unit,
    sourceNames: Map<String, String> = emptyMap()
) {
    val context = LocalContext.current
    val playerLifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val accent = LocalTheme.current.hues.a
    val refreshSource by rememberUpdatedState(onRefreshSource)
    val preferredAudioLanguages = IptvPreferences.preferredAudioLanguages(context)
    val preferredTextLanguages = IptvPreferences.preferredTextLanguages(context)
    val trackSelector = remember(context, preferredAudioLanguages, preferredTextLanguages) {
        DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters()
                .setPreferredAudioLanguages(*preferredAudioLanguages.toTypedArray())
                .setPreferredTextLanguages(*preferredTextLanguages.toTypedArray())
                .build())
        }
    }
    val headers = remember(source) {
        buildMap {
            source?.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
            source?.customHeaders?.lineSequence()?.forEach { line ->
                val pair = line.split(":", limit = 2)
                if (pair.size == 2 && pair[0].isNotBlank()) put(pair[0].trim(), pair[1].trim())
            }
        }
    }
    val httpFactory = remember(source?.userAgent, source?.timeoutSeconds, headers) {
        DefaultHttpDataSource.Factory()
            .setUserAgent(source?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS/4.4 AndroidTV")
            .setConnectTimeoutMs((source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setReadTimeoutMs((source?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setDefaultRequestProperties(headers)
    }
    var bufferProfile by rememberSaveable { mutableStateOf(IptvPreferences.bufferProfile(context)) }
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
    val player = remember(context, source?.id, source?.userAgent, source?.referer, headers, bufferProfile, trackSelector) {
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory)))
            .build()
    }
    DisposableEffect(playerLifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Arka plana alınan canlı yayın veya film ses üretmeye devam etmesin.
                runCatching { player.playWhenReady = false; player.pause() }
            }
        }
        playerLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            playerLifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems() }
        }
    }

    val isLiveContent = entry.kind == "live"
    val isRadioContent = isLiveContent && modernIsRadioEntry(entry)
    var favoriteMode by rememberSaveable { mutableStateOf("") }
    var hideAdult by rememberSaveable { mutableStateOf(IptvPreferences.hideAdult(context)) }
    var sortAz by rememberSaveable { mutableStateOf(IptvPreferences.sortAz(context)) }
    val channels = remember(entries, entry.kind, entry.seriesId, isRadioContent, favoriteMode, favorites, hideAdult, sortAz) {
        val selectedChannels = when (favoriteMode) {
            "tv" -> entries.filter { item ->
                item.kind == "live" && !modernIsRadioEntry(item) &&
                    (item.streamUrl.isNotBlank() || item.sourceCommand.isNotBlank() || item.id.startsWith("stalker:", true)) &&
                    IptvVault.isFavorite(favorites, item.id, item.sourceId)
            }
            "radio" -> entries.filter { item ->
                item.kind == "live" && modernIsRadioEntry(item) &&
                    (item.streamUrl.isNotBlank() || item.sourceCommand.isNotBlank()) &&
                    IptvVault.isFavorite(favorites, item.id, item.sourceId)
            }
            else -> if (isLiveContent) {
                entries.filter { item ->
                    item.kind == "live" && (item.streamUrl.isNotBlank() || item.sourceCommand.isNotBlank() || item.id.startsWith("stalker:", true)) &&
                        (if (isRadioContent) modernIsRadioEntry(item) else !modernIsRadioEntry(item))
                }
            } else {
                entries.filter { item ->
                    (item.streamUrl.isNotBlank() || item.sourceCommand.isNotBlank() || item.id.startsWith("stremio:") || item.id.startsWith("stalker-vod:") || item.id.startsWith("stalker-series:") || item.id.startsWith("stalker-episode:")) &&
                        (if (entry.kind == "episode") {
                            item.kind == "episode" && item.seriesId == entry.seriesId &&
                                item.sourceId == entry.sourceId
                        } else item.kind == entry.kind)
                }
            }
        }
        val safeChannels = if (hideAdult) selectedChannels.filterNot { item ->
            Regex("(?i)(\\bxxx\\b|\\badult\\b|18\\+|porn|porno|erotik|\\bsex\\b)")
                .containsMatchIn(item.name + " " + item.group)
        } else selectedChannels
        if (sortAz) safeChannels.sortedBy { it.name.lowercase() } else safeChannels
    }
    val channelIndex = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val isFavorite = IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
    val epgKeys = remember(entry.id, entry.epgId, entry.name) {
        listOf(entry.epgId, entry.id, entry.name).filter { it.isNotBlank() }.toSet()
    }
    val normalizedEpgKeys = remember(epgKeys) { epgKeys.map(::modernNormalizeEpgName).filter { it.isNotBlank() }.toSet() }
    val epgKey = entry.epgId.ifBlank { entry.id }
    var epgClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(entry.id, entry.sourceId, isLiveContent) {
        while (isLiveContent) {
            epgClockMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val nowMillis = epgClockMillis
    val matchingPrograms = remember(programs, entry.sourceId, epgKeys, normalizedEpgKeys) {
        programs.filter { program ->
            program.sourceId.equals(entry.sourceId, true) &&
                (program.channelId.trim() in epgKeys ||
                    modernNormalizeEpgName(program.channelId) in normalizedEpgKeys)
        }.sortedBy { it.startMillis }
    }
    val nowProgram = matchingPrograms.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
    val nextProgram = matchingPrograms.firstOrNull { it.startMillis >= (nowProgram?.endMillis ?: nowMillis) }

    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var controlsLocked by rememberSaveable { mutableStateOf(false) }
    var multiViewVisible by rememberSaveable { mutableStateOf(false) }
    var resumeAfterMultiView by remember { mutableStateOf(false) }
    var channelPanelVisible by rememberSaveable { mutableStateOf(false) }
    var settingsPanelVisible by rememberSaveable { mutableStateOf(false) }
    var epgPanelVisible by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Tümü") }
    var muted by rememberSaveable { mutableStateOf(false) }
    var lastAudibleVolume by rememberSaveable { mutableFloatStateOf(1f) }
    var aspectMode by rememberSaveable { mutableIntStateOf(if (IptvPreferences.fillScreen(context)) 2 else 0) }
    var controlsTimeoutSeconds by rememberSaveable { mutableIntStateOf(IptvPreferences.controlsTimeoutSeconds(context)) }
    var autoReconnect by rememberSaveable { mutableStateOf(IptvPreferences.autoReconnect(context)) }
    var autoPlay by rememberSaveable { mutableStateOf(IptvPreferences.autoPlay(context)) }
    var autoNext by rememberSaveable { mutableStateOf(IptvPreferences.autoNext(context)) }
    var showZapInfo by rememberSaveable { mutableStateOf(IptvPreferences.zapInfo(context)) }
    var refreshMinutes by rememberSaveable { mutableIntStateOf(IptvPreferences.refreshMinutes(context)) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(1f) }
    var currentPosition by remember(entry.id) { mutableLongStateOf(0L) }
    var mediaDuration by remember(entry.id) { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf("") }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    var reconnectToken by remember { mutableIntStateOf(0) }
    var activityToken by remember { mutableIntStateOf(0) }
    val firstChannelFocus = remember { FocusRequester() }
    val channelSearchFocus = remember { FocusRequester() }
    val firstControlFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val rootFocus = remember { FocusRequester() }

    val categories = remember(channels) {
        listOf("Tümü", "Favori TV", "Favori Radyo") + channels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
    }
    val filteredChannels = remember(channels, search, category, favorites) {
        channels.filter { channel ->
            val favorite = IptvVault.isFavorite(favorites, channel.id, channel.sourceId)
            val radio = modernIsRadioEntry(channel)
            (search.isBlank() || channel.name.contains(search, true) || channel.group.contains(search, true)) &&
                (category == "Tümü" ||
                    (category == "Favori TV" && favorite && !radio) ||
                    (category == "Favori Radyo" && favorite && radio) ||
                    channel.group.ifBlank { "Diğer" } == category)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (isPlaying) {
                    reconnectAttempt = 0
                    playbackError = ""
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                loading = playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_IDLE
                if (playbackState == Player.STATE_ENDED && !isLiveContent && autoNext) {
                    channels.getOrNull(channelIndex + 1)?.let(onSelect)
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                loading = false
                if (autoReconnect && reconnectAttempt < 3) {
                    reconnectAttempt += 1
                    playbackError = "Bağlantı koptu. Yeniden bağlanılıyor ($reconnectAttempt/3)…"
                    reconnectToken += 1
                } else {
                    playbackError = "Yayın açılamadı. Kaynağı veya internet bağlantısını kontrol edip yeniden deneyin."
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(entry.streamUrl, entry.id, entry.sourceId, player, autoPlay, source) {
        playbackError = ""
        loading = true
        reconnectAttempt = 0
        if (entry.streamUrl.isBlank()) {
            loading = false
            playbackError = "Bu içerik için oynatılabilir yayın adresi bulunamadı. Kaynağı yeniden yükleyin."
            return@LaunchedEffect
        }
        try {
            val path = runCatching { android.net.Uri.parse(entry.streamUrl).path.orEmpty() }.getOrDefault("")
            val extension = path.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT)
            val explicitMime = when (extension) {
                "m3u8" -> androidx.media3.common.MimeTypes.APPLICATION_M3U8
                "mpd" -> androidx.media3.common.MimeTypes.APPLICATION_MPD
                else -> null
            }
            val detectedMime = explicitMime ?: if (extension.isBlank()) {
                withContext(Dispatchers.IO) { detectIptvStreamMimeType(entry.streamUrl, source) }
            } else null
            val mediaItem = MediaItem.Builder().setUri(entry.streamUrl)
                .apply { detectedMime?.let { setMimeType(it) } }
                .build()
            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = autoPlay
            controlsVisible = true
            activityToken++
        } catch (error: Exception) {
            loading = false
            playbackError = error.message ?: "Yayın adresi çözümlenemedi."
        }
    }
    LaunchedEffect(player, entry.id) {
        while (true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)
            mediaDuration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            delay(500L)
        }
    }
    LaunchedEffect(reconnectToken) {
        if (reconnectToken > 0) {
            delay(1500L * reconnectAttempt.coerceAtLeast(1))
            playbackError = ""
            loading = true
            runCatching {
                player.seekToDefaultPosition()
                player.prepare()
                player.playWhenReady = true
            }.onFailure {
                loading = false
                playbackError = it.message ?: "Yayın yeniden başlatılamadı."
            }
        }
    }
    LaunchedEffect(refreshMinutes, entry.sourceId, isLiveContent) {
        if (isLiveContent && refreshMinutes > 0) {
            while (true) {
                delay(refreshMinutes.coerceIn(1, 120) * 60_000L)
                refreshSource()
            }
        }
    }

    LaunchedEffect(controlsVisible, controlsLocked, channelPanelVisible, settingsPanelVisible, epgPanelVisible, multiViewVisible, activityToken, playing, controlsTimeoutSeconds) {
        if (controlsVisible && !controlsLocked && !channelPanelVisible && !settingsPanelVisible && !epgPanelVisible && !multiViewVisible && playing && controlsTimeoutSeconds > 0) {
            delay(controlsTimeoutSeconds * 1000L)
            controlsVisible = false
        }
    }
    LaunchedEffect(channelPanelVisible, settingsPanelVisible, controlsVisible) {
        delay(120)
        when {
            settingsPanelVisible -> runCatching { settingsFocus.requestFocus() }
            channelPanelVisible -> runCatching { firstChannelFocus.requestFocus() }
            controlsVisible -> runCatching { firstControlFocus.requestFocus() }
            else -> runCatching { rootFocus.requestFocus() }
        }
    }

    fun revealControls() {
        controlsVisible = true
        settingsPanelVisible = false
        activityToken++
    }
    fun openChannelPanel() {
        settingsPanelVisible = false
        channelPanelVisible = true
        controlsVisible = true
        activityToken++
    }
    fun openSettingsPanel() {
        channelPanelVisible = false
        epgPanelVisible = false
        settingsPanelVisible = true
        controlsVisible = true
        activityToken++
    }
    fun openEpgPanel() {
        if (!isLiveContent) return
        channelPanelVisible = false
        settingsPanelVisible = false
        epgPanelVisible = true
        controlsVisible = true
        activityToken++
    }
    fun enterPlayerPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val activity = findPlayerActivity(context)
            runCatching {
                activity?.enterPictureInPictureMode(
                    PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
                )
            }
        }
    }
    fun changeChannel(step: Int) {
        if (channels.isEmpty()) return
        val start = channelIndex.takeIf { it >= 0 } ?: if (step >= 0) -1 else 0
        val target = ((start + step) % channels.size + channels.size) % channels.size
        channels.getOrNull(target)?.let(onSelect)
        revealControls()
    }
    fun seekBy(deltaMillis: Long) {
        if (mediaDuration <= 0L || (isLiveContent && !player.isCurrentMediaItemSeekable)) return
        val target = if (isLiveContent) (player.currentPosition + deltaMillis).coerceAtLeast(0L)
            else (player.currentPosition + deltaMillis).coerceIn(0L, mediaDuration)
        player.seekTo(target)
        revealControls()
    }
    fun retryPlayback() {
        playbackError = ""
        loading = true
        player.seekToDefaultPosition()
        player.prepare()
        player.playWhenReady = true
        revealControls()
    }
    fun exitPlayerPlayback() {
        runCatching { player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems() }
        onBack()
    }

    BackHandler {
        when {
            settingsPanelVisible -> settingsPanelVisible = false
            multiViewVisible -> {
                multiViewVisible = false
                if (resumeAfterMultiView) player.play()
                resumeAfterMultiView = false
            }
            epgPanelVisible -> epgPanelVisible = false
            channelPanelVisible -> channelPanelVisible = false
            controlsVisible -> controlsVisible = false
            else -> {
                // Canlı TV bölümünden çıkış kesin durdurma yapar; yalnızca pause yeterli değil.
                exitPlayerPlayback()
            }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .onPreviewKeyEvent { event ->
                if (controlsLocked) {
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter, Key.Menu -> { controlsLocked = false; true }
                        else -> false
                    }.let { handled -> if (handled) return@onPreviewKeyEvent true else if (event.key != Key.Back) return@onPreviewKeyEvent true }
                }
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // Reset the inactivity timer during D-pad navigation so the controls
                // never disappear while the user is moving toward audio/subtitle/quality actions.
                if (controlsVisible && !channelPanelVisible && !settingsPanelVisible) {
                    when (event.key) {
                        Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
                        Key.DirectionCenter, Key.Enter -> activityToken++
                        else -> Unit
                    }
                }
                when (event.key) {
                    Key.ChannelUp -> { if (isLiveContent) changeChannel(1) else seekBy(30_000L); true }
                    Key.ChannelDown -> { if (isLiveContent) changeChannel(-1) else seekBy(-30_000L); true }
                    // Let the visible TV menu consume D-pad navigation.
                    Key.DirectionUp -> {
                        if (settingsPanelVisible || channelPanelVisible || controlsVisible) false
                        else { if (isLiveContent) changeChannel(1) else revealControls(); true }
                    }
                    Key.DirectionDown -> {
                        if (settingsPanelVisible || channelPanelVisible || controlsVisible) false
                        else { if (isLiveContent) changeChannel(-1) else revealControls(); true }
                    }
                    Key.Menu, Key.Info -> {
                        if (settingsPanelVisible) settingsPanelVisible = false
                        else if (channelPanelVisible) channelPanelVisible = false
                        else openChannelPanel()
                        true
                    }
                    Key.DirectionLeft -> {
                        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible && !epgPanelVisible) {
                            if (isLiveContent) openChannelPanel() else seekBy(-10_000L)
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible && !epgPanelVisible) {
                            if (isLiveContent) openChannelPanel() else seekBy(10_000L)
                            true
                        } else false
                    }
                    // OK/Enter on a focused button must reach that button.
                    Key.DirectionCenter, Key.Enter -> {
                        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible) {
                            revealControls()
                            true
                        } else false
                    }
                    Key.MediaPlayPause -> {
                        if (playing) player.pause() else player.play()
                        revealControls()
                        true
                    }
                    Key.MediaPlay -> { player.play(); revealControls(); true }
                    Key.MediaPause, Key.MediaStop -> { player.pause(); revealControls(); true }
                    Key.MediaFastForward -> { seekBy(30_000L); true }
                    Key.MediaRewind -> { seekBy(-30_000L); true }
                    Key.MediaNext -> { changeChannel(1); true }
                    Key.MediaPrevious -> { changeChannel(-1); true }
                    else -> false
                }
            }
            .focusable()
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    setKeepContentOnPlayerReset(true)
                    resizeMode = when (aspectMode) {
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    setPlayer(player)
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.setPlayer(player)
                view.resizeMode = when (aspectMode) {
                    1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
                .pointerInput(entry.id, controlsLocked) {
                    detectTapGestures(
                        onLongPress = { if (!controlsLocked) openSettingsPanel() },
                        onDoubleTap = { point -> if (!controlsLocked) {
                            if (point.x < size.width / 2f) seekBy(-10_000L) else seekBy(10_000L)
                            revealControls()
                        } }
                    )
                }
                .pointerInput(entry.id, controlsLocked) {
                    var dragDistance = 0f
                    var dragSide = 0f
                    var volumeDragAccumulator = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            if (controlsLocked) { change.consume(); return@detectVerticalDragGestures }
                            if (dragDistance == 0f) dragSide = change.position.x
                            dragDistance += dragAmount
                            if (dragSide < size.width * .5f) {
                                findPlayerActivity(context)?.let { activity ->
                                    val attributes = activity.window.attributes
                                    val current = attributes.screenBrightness.takeIf { it >= 0f } ?: .5f
                                    attributes.screenBrightness = (current - dragAmount / size.height.coerceAtLeast(1)).coerceIn(.05f, 1f)
                                    activity.window.attributes = attributes
                                }
                            } else {
                                val maximum = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                volumeDragAccumulator += dragAmount
                                val pixelsPerStep = (size.height.toFloat() / maximum).coerceAtLeast(1f)
                                val steps = (volumeDragAccumulator / pixelsPerStep).toInt()
                                if (steps != 0) {
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (current - steps).coerceIn(0, maximum), 0)
                                    volumeDragAccumulator -= steps * pixelsPerStep
                                }
                            }
                            change.consume()
                        },
                        onDragEnd = { dragDistance = 0f; volumeDragAccumulator = 0f }
                    )
                }
                .pointerInput(entry.id, channelIndex, controlsLocked) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            if (controlsLocked) { change.consume(); return@detectHorizontalDragGestures }
                            totalDrag += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (controlsLocked) return@detectHorizontalDragGestures
                            if (kotlin.math.abs(totalDrag) > 90f) {
                                if (isLiveContent) changeChannel(if (totalDrag > 0f) -1 else 1)
                                else {
                                    val fraction = (kotlin.math.abs(totalDrag) / size.width.coerceAtLeast(1)).coerceIn(.03f, .35f)
                                    val jump = (mediaDuration * fraction).toLong().coerceAtLeast(10_000L)
                                    seekBy(if (totalDrag > 0f) -jump else jump)
                                }
                            } else revealControls()
                        }
                    )
                }
                .clickable(enabled = !controlsLocked) { revealControls() }
        )

        if (loading && playbackError.isBlank()) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(12.dp))
                Text("Yayın hazırlanıyor", color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
            }
        }
        if (playbackError.isNotBlank()) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.SignalWifiOff, null, tint = Color(0xFFFF8B8B), modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(10.dp))
                Text("Yayın açılamadı", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(playbackError, color = Color.White.copy(alpha = .65f), fontSize = 11.sp, maxLines = 2)
                Spacer(Modifier.height(12.dp))
                ModernPlayerAction("YENİDEN DENE", Icons.Rounded.Refresh, accent, onClick = {
                    retryPlayback()
                })
            }
        }

        HayalOSReferencePlayerChrome(
            visible = controlsVisible && !channelPanelVisible,
            entry = entry,
            channels = channels,
            programs = matchingPrograms,
            epgKey = epgKey,
            nowProgram = nowProgram,
            nextProgram = nextProgram,
            isLiveContent = isLiveContent,
            isRadioContent = isRadioContent,
            showZapInfo = showZapInfo,
            isFavorite = isFavorite,
            favoriteMode = favoriteMode,
            playing = playing,
            currentPosition = currentPosition,
            mediaDuration = mediaDuration,
            accent = accent,
            onFavorite = { onFavorite(entry.id, entry.sourceId); revealControls() },
            onSelect = { onSelect(it); revealControls() },
            onMode = { mode ->
                favoriteMode = when (mode) {
                    "FAVORİ TV" -> "tv"
                    "FAVORİ RADYO" -> "radio"
                    else -> ""
                }
                val target = when (mode) {
                    "TV" -> entries.firstOrNull { it.kind == "live" && !modernIsRadioEntry(it) && (it.streamUrl.isNotBlank() || it.sourceCommand.isNotBlank() || it.id.startsWith("stalker:", true)) }
                    "RADYO" -> entries.firstOrNull { it.kind == "live" && modernIsRadioEntry(it) && (it.streamUrl.isNotBlank() || it.sourceCommand.isNotBlank()) }
                    "FAVORİ TV" -> entries.firstOrNull { it.kind == "live" && !modernIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) }
                    "FAVORİ RADYO" -> entries.firstOrNull { it.kind == "live" && modernIsRadioEntry(it) && IptvVault.isFavorite(favorites, it.id, it.sourceId) }
                    "FİLM" -> entries.firstOrNull { it.kind == "movie" }
                    else -> entries.firstOrNull { it.kind == "episode" } ?: entries.firstOrNull { it.kind == "series" }
                }
                if (target != null) onSelect(target) else openChannelPanel()
                revealControls()
            },
            onTogglePlayback = { if (playing) player.pause() else player.play(); revealControls() },
            onPrevious = { changeChannel(-1) },
            onNext = { changeChannel(1) },
            onSeekBack = { seekBy(-10_000L) },
            onSeekForward = { seekBy(10_000L) },
            onAspect = { aspectMode = (aspectMode + 1) % 3; IptvPreferences.setFillScreen(context, aspectMode == 2); revealControls() },
            onMute = {
                if (muted) {
                    muted = false
                    player.volume = lastAudibleVolume.coerceIn(0.05f, 1f)
                } else {
                    lastAudibleVolume = player.volume.coerceIn(0.05f, 1f)
                    muted = true
                    player.volume = 0f
                }
                revealControls()
            },
            onVolume = {
                lastAudibleVolume = it.coerceIn(0f, 1f)
                muted = lastAudibleVolume <= 0f
                player.volume = lastAudibleVolume
                revealControls()
            },
            onAudio = { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }; revealControls() },
            onSubtitle = { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).build().show() }; revealControls() },
            onQuality = { runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).build().show() }; revealControls() },
            onTools = { openSettingsPanel() },
            onLibrary = { openChannelPanel() },
            onInfo = { if (isLiveContent && !isRadioContent) openEpgPanel() else revealControls() },
            onPip = { enterPlayerPip() },
            controlsLocked = controlsLocked,
            onToggleLock = {
                controlsLocked = !controlsLocked
                if (!controlsLocked) activityToken++
                else { channelPanelVisible = false; settingsPanelVisible = false; epgPanelVisible = false; multiViewVisible = false }
            },
            onMultiView = {
                resumeAfterMultiView = playing
                player.pause()
                multiViewVisible = true
            }
        )

        AnimatedVisibility(
            visible = channelPanelVisible,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .32f))) {
                Column(
                    Modifier.fillMaxHeight().widthIn(max = 390.dp).fillMaxWidth(.88f)
                        .background(Color(0xF20B1422))
                        .border(1.dp, Color.White.copy(alpha = .12f))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (isLiveContent) "KANAL REHBERİ" else if (entry.kind == "episode") "BÖLÜM LİSTESİ" else "FİLM LİSTESİ", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                            Text("${filteredChannels.size} ${if (isLiveContent) "kanal" else "içerik"} • ${channels.size} toplam", color = Color.White.copy(alpha = .55f), fontSize = 10.sp)
                        }
                        ModernPlayerAction("KAPAT", Icons.Rounded.Close, accent) { channelPanelVisible = false; revealControls() }
                    }
                    Spacer(Modifier.height(14.dp))
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions.Default.copy(showKeyboardOnFocus = false),
                        modifier = Modifier.focusRequester(channelSearchFocus).focusable(),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                        decorationBox = { inner ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .08f)).padding(horizontal = 13.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = .55f), modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(9.dp))
                                Box(Modifier.weight(1f)) {
                                    if (search.isBlank()) Text("Kanal ara…", color = Color.White.copy(alpha = .4f), fontSize = 12.sp)
                                    inner()
                                }
                            }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.focusRestorer().focusGroup().fillMaxWidth().height(40.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        categories.forEach { item ->
                            val selected = item == category
                            var focused by remember(item) { mutableStateOf(false) }
                            Box(Modifier.clip(RoundedCornerShape(30.dp))
                                .background(if (selected) accent.copy(alpha = .24f) else if (focused) accent.copy(alpha = .14f) else Color.White.copy(alpha = .06f))
                                .border(if (focused) 2.dp else 1.dp, if (focused || selected) accent.copy(alpha = .9f) else Color.Transparent, RoundedCornerShape(30.dp))
                                .onFocusChanged { focused = it.isFocused }
                                .clickable { category = item }
                                .focusable()
                                .padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(item, color = if (selected || focused) Color.White else Color.White.copy(alpha = .65f), fontSize = 9.sp, fontWeight = if (focused || selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(Modifier.fillMaxWidth().weight(1f).focusRestorer(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (filteredChannels.isEmpty()) {
                            item(key = "empty-channel-filter") {
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        if (favoriteMode == "radio" || isRadioContent) Icons.Rounded.Radio else Icons.Rounded.FavoriteBorder,
                                        contentDescription = null,
                                        tint = accent.copy(alpha = .85f),
                                        modifier = Modifier.size(25.dp)
                                    )
                                    Text(
                                        when (favoriteMode) {
                                            "tv" -> "Favori TV listen boş"
                                            "radio" -> "Favori Radyo listen boş"
                                            else -> if (search.isNotBlank()) "Eşleşen kanal bulunamadı" else "Bu kategoride kanal yok"
                                        },
                                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        when (favoriteMode) {
                                            "tv", "radio" -> "Kanalları favorilere eklediğinde burada görünecek."
                                            else -> "Arama veya kategori filtresini değiştir."
                                        },
                                        color = Color.White.copy(alpha = .58f), fontSize = 8.sp
                                    )
                                }
                            }
                        } else items(filteredChannels, key = { it.sourceId + "|" + it.id }) { channel ->
                            val selected = channel.id == entry.id && channel.sourceId == entry.sourceId
                            val first = channel == filteredChannels.firstOrNull()
                            Row(
                                Modifier.then(if (first) Modifier.focusRequester(firstChannelFocus) else Modifier)
                                    .fillMaxWidth().height(66.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent.copy(alpha = .2f) else Color.White.copy(alpha = .045f))
                                    .border(if (selected) 1.5.dp else 1.dp, if (selected) accent.copy(alpha = .8f) else Color.White.copy(alpha = .06f), RoundedCornerShape(12.dp))
                                    .onFocusChanged { if (it.isFocused) { controlsVisible = true; activityToken++ } }
                                    .clickable {
                                        onSelect(channel)
                                        channelPanelVisible = false
                                        controlsVisible = true
                                        activityToken++
                                    }
                                    .focusable()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .07f)), contentAlignment = Alignment.Center) {
                                    if (channel.logo.isNotBlank()) AsyncImage(channel.logo, channel.name, Modifier.fillMaxSize().padding(4.dp))
                                    else Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(channel.name, color = Color.White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(channel.group.ifBlank { "Diğer" }, color = Color.White.copy(alpha = .5f), fontSize = 9.sp, maxLines = 1)
                                }
                                if (IptvVault.isFavorite(favorites, channel.id, channel.sourceId))
                                    Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFFFD36F), modifier = Modifier.size(14.dp))
                                if (selected) Icon(Icons.Rounded.Equalizer, null, tint = accent, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f).clickable { channelPanelVisible = false })
            }
        }

        AnimatedVisibility(
            visible = epgPanelVisible && isLiveContent && !isRadioContent,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
        ) {
            BoxWithConstraints(Modifier.fillMaxHeight().fillMaxWidth()) {
            Column(
                Modifier.align(Alignment.CenterEnd).width(maxWidth * .40f).fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .background(Color(0xF20B1422))
                    .border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YAYIN AKIŞI • EPG", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Text(entry.name, color = accent, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ModernPlayerAction("KAPAT", Icons.Rounded.Close, accent) { epgPanelVisible = false; revealControls() }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.weight(1f).focusRestorer().focusGroup(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(channels.filter { it.kind == "live" }.take(100), key = { "epg-${it.sourceId}-${it.id}" }) { channel ->
                        // Aynı EPG kanal kimliği farklı kaynaklarda tekrar edebilir.
                        // Önce kaynak kimliğini, ardından EPG kimliği/kanal adını eşleştir.
                        val channelKeys = listOf(channel.epgId, channel.id, channel.name).filter { it.isNotBlank() }.toSet()
                        val normalizedChannelKeys = channelKeys.map(::modernNormalizeEpgName).filter { it.isNotBlank() }.toSet()
                        val channelPrograms = programs.asSequence().filter { program ->
                            program.sourceId.equals(channel.sourceId, true) &&
                                (program.channelId.trim() in channelKeys ||
                                    modernNormalizeEpgName(program.channelId) in normalizedChannelKeys)
                        }.sortedBy { it.startMillis }.toList()
                        val channelNow = channelPrograms.firstOrNull { nowMillis >= it.startMillis && nowMillis < it.endMillis }
                        val channelNext = channelPrograms.firstOrNull { it.startMillis >= (channelNow?.endMillis ?: nowMillis) }
                        val upcomingPrograms = channelPrograms.filter { it.startMillis >= (channelNow?.endMillis ?: nowMillis) }.take(3)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(if (channel.id == entry.id && channel.sourceId == entry.sourceId) accent.copy(alpha = .18f) else Color.White.copy(alpha = .055f))
                                .border(1.dp, if (channel.id == entry.id && channel.sourceId == entry.sourceId) accent.copy(alpha = .55f) else Color.White.copy(alpha = .08f), RoundedCornerShape(11.dp))
                                .clickable { epgPanelVisible = false; onSelect(channel) }
                                .padding(10.dp)
                        ) {
                            Text(channel.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("ŞİMDİ  •  ${channelNow?.title ?: "Program bilgisi bulunamadı"}", color = accent, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("SONRA  •  ${channelNext?.let { java.text.SimpleDateFormat("HH:mm", java.util.Locale("tr")).format(java.util.Date(it.startMillis)) + "  " + it.title } ?: "Program bilgisi yok"}",
                                color = Color.White.copy(alpha = .72f), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (upcomingPrograms.isNotEmpty()) {
                                Spacer(Modifier.height(3.dp))
                                upcomingPrograms.forEach { scheduled ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(java.text.SimpleDateFormat("HH:mm", java.util.Locale("tr")).format(java.util.Date(scheduled.startMillis)),
                                            color = accent.copy(alpha = .9f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(7.dp))
                                        Text(scheduled.title, color = Color.White.copy(alpha = .62f), fontSize = 7.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (channelNow != null && channelNow.endMillis > channelNow.startMillis) {
                                val progress = ((nowMillis - channelNow.startMillis).toFloat() / (channelNow.endMillis - channelNow.startMillis).toFloat()).coerceIn(0f, 1f)
                                Box(Modifier.fillMaxWidth().padding(top = 5.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .15f))) {
                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        AnimatedVisibility(
            visible = settingsPanelVisible,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxSize().padding(if (isLiveContent) 10.dp else 16.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(.96f).widthIn(max = 620.dp).fillMaxHeight(.96f)
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xF20B1422))
                    .border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(18.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("GELİŞMİŞ OYNATICI AYARLARI", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        Text("Görüntü, bağlantı ve kumanda", color = Color.White.copy(alpha = .55f), fontSize = 9.sp)
                    }
                    ModernPlayerAction("KAPAT", Icons.Rounded.Close, accent) {
                        settingsPanelVisible = false
                        revealControls()
                    }
                }
                Text("TAMPON / BAĞLANTI", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                Text("Yükleme profili", color = Color.White.copy(alpha = .76f), fontSize = 9.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ModernPlayerAction("HIZLI", Icons.Rounded.Bolt, accent, Modifier.weight(1f).focusRequester(settingsFocus),
                        emphasized = bufferProfile == "fast") {
                        bufferProfile = "fast"
                        IptvPreferences.setBufferProfile(context, bufferProfile)
                        settingsPanelVisible = false
                        revealControls()
                    }
                    ModernPlayerAction("DENGELİ", Icons.Rounded.Tune, accent, Modifier.weight(1f),
                        emphasized = bufferProfile == "balanced") {
                        bufferProfile = "balanced"
                        IptvPreferences.setBufferProfile(context, bufferProfile)
                        settingsPanelVisible = false
                        revealControls()
                    }
                    ModernPlayerAction("KARARLI", Icons.Rounded.Shield, accent, Modifier.weight(1f),
                        emphasized = bufferProfile == "stable") {
                        bufferProfile = "stable"
                        IptvPreferences.setBufferProfile(context, bufferProfile)
                        settingsPanelVisible = false
                        revealControls()
                    }
                }
                ModernPlayerAction(
                    if (autoReconnect) "OTOMATİK YENİDEN BAĞLAN: AÇIK" else "OTOMATİK YENİDEN BAĞLAN: KAPALI",
                    Icons.Rounded.Refresh, accent, Modifier.fillMaxWidth(), emphasized = autoReconnect
                ) {
                    autoReconnect = !autoReconnect
                    IptvPreferences.setAutoReconnect(context, autoReconnect)
                }
                Text("KONTROL PANELİ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                Text("Kumanda kullanılmadığında panelin gizlenme süresi", color = Color.White.copy(alpha = .76f), fontSize = 9.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(0, 4, 6, 10, 15).forEach { seconds ->
                        val label = if (seconds == 0) "KAPALI" else seconds.toString() + " sn"
                        ModernPlayerAction(label, Icons.Rounded.Timer, accent, Modifier.weight(1f),
                            emphasized = controlsTimeoutSeconds == seconds) {
                            controlsTimeoutSeconds = seconds
                            IptvPreferences.setControlsTimeoutSeconds(context, seconds)
                            activityToken++
                        }
                    }
                }
                Text("KANAL / İÇERİK DAVRANIŞI", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                ModernPlayerAction(if (autoPlay) "OTOMATİK OYNATMA: AÇIK" else "OTOMATİK OYNATMA: KAPALI",
                    Icons.Rounded.PlayArrow, accent, Modifier.fillMaxWidth(), emphasized = autoPlay) {
                    autoPlay = !autoPlay
                    IptvPreferences.setAutoPlay(context, autoPlay)
                }
                ModernPlayerAction(if (autoNext) "SONRAKİ İÇERİĞE GEÇ: AÇIK" else "SONRAKİ İÇERİĞE GEÇ: KAPALI",
                    Icons.Rounded.SkipNext, accent, Modifier.fillMaxWidth(), emphasized = autoNext) {
                    autoNext = !autoNext
                    IptvPreferences.setAutoNext(context, autoNext)
                }
                ModernPlayerAction(if (showZapInfo) "KANAL GEÇİŞ BİLGİSİ: AÇIK" else "KANAL GEÇİŞ BİLGİSİ: KAPALI",
                    Icons.Rounded.Info, accent, Modifier.fillMaxWidth(), emphasized = showZapInfo) {
                    showZapInfo = !showZapInfo
                    IptvPreferences.setZapInfo(context, showZapInfo)
                }
                ModernPlayerAction(if (hideAdult) "YETİŞKİN İÇERİĞİ GİZLE: AÇIK" else "YETİŞKİN İÇERİĞİ GİZLE: KAPALI",
                    Icons.Rounded.VisibilityOff, accent, Modifier.fillMaxWidth(), emphasized = hideAdult) {
                    hideAdult = !hideAdult
                    IptvPreferences.setHideAdult(context, hideAdult)
                }
                ModernPlayerAction(if (sortAz) "KANALLARI A-Z SIRALA" else "KAYNAK SIRASINI KORU",
                    Icons.Rounded.SortByAlpha, accent, Modifier.fillMaxWidth(), emphasized = sortAz) {
                    sortAz = !sortAz
                    IptvPreferences.setSortAz(context, sortAz)
                }
                Text("OTOMATİK KAYNAK YENİLEME", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(0, 15, 30, 60, 120).forEach { minutes ->
                        ModernPlayerAction(if (minutes == 0) "KAPALI" else "$minutes dk",
                            Icons.Rounded.Refresh, accent, emphasized = refreshMinutes == minutes) {
                            refreshMinutes = minutes
                            IptvPreferences.setRefreshMinutes(context, minutes)
                        }
                    }
                }
                ModernPlayerAction("KAYNAĞI ŞİMDİ YENİLE", Icons.Rounded.Sync, accent, Modifier.fillMaxWidth()) {
                    refreshSource()
                }
                Text("GÖRÜNTÜ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("SIĞDIR" to 0, "YAKINLAŞTIR" to 1, "TAM EKRAN" to 2).forEach { (label, mode) ->
                        ModernPlayerAction(label, Icons.Rounded.AspectRatio, accent, Modifier.weight(1f),
                            emphasized = aspectMode == mode) {
                            aspectMode = mode
                            IptvPreferences.setFillScreen(context, mode == 2)
                        }
                    }
                }
                if (!isLiveContent) {
                    Text("OYNATMA HIZI", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                            val label = speed.toString() + "×"
                            ModernPlayerAction(label, Icons.Rounded.Speed, accent, Modifier.weight(1f),
                                emphasized = playbackSpeed == speed) {
                                playbackSpeed = speed
                                player.setPlaybackSpeed(speed)
                            }
                        }
                    }
                }
                Text("SES / ALTYAZI", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                ModernPlayerAction("SES DİLİ SEÇ", Icons.Rounded.AudioFile, accent, Modifier.fillMaxWidth()) {
                    runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }
                }
                ModernPlayerAction("ALTYAZI DİLİ SEÇ", Icons.Rounded.Subtitles, accent, Modifier.fillMaxWidth()) {
                    runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
                }
                ModernPlayerAction("YAYINI YENİDEN BAŞLAT", Icons.Rounded.Refresh, accent, Modifier.fillMaxWidth()) {
                    retryPlayback()
                    settingsPanelVisible = false
                }
                Text(
                    "Not: Tampon profili değişikliği oynatıcıyı yeniden oluşturarak uygulanır.",
                    color = Color.White.copy(alpha = .48f), fontSize = 8.sp, lineHeight = 12.sp
                )
            }
        }

        if (multiViewVisible) {
            HayTvMultiViewDialog(
                entries = entries,
                favoriteEntries = entries.filter { IptvVault.isFavorite(favorites, it.id, it.sourceId) },
                initialEntry = entry,
                sourceNames = sourceNames,
                onClose = {
                    multiViewVisible = false
                    if (resumeAfterMultiView) player.play()
                    resumeAfterMultiView = false
                }
            )
        }

        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible && !multiViewVisible) {
            Box(Modifier.align(Alignment.TopEnd).padding(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = .25f))
                .clickable { revealControls() }.padding(10.dp)) {
                Icon(Icons.Rounded.TouchApp, null, tint = Color.White.copy(alpha = .65f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HayalOSReferencePlayerChrome(
    visible: Boolean,
    entry: IptvEntry,
    channels: List<IptvEntry>,
    programs: List<IptvProgram>,
    epgKey: String,
    nowProgram: IptvProgram?,
    nextProgram: IptvProgram?,
    isLiveContent: Boolean,
    isRadioContent: Boolean,
    showZapInfo: Boolean,
    isFavorite: Boolean,
    favoriteMode: String,
    playing: Boolean,
    currentPosition: Long,
    mediaDuration: Long,
    accent: Color,
    onFavorite: () -> Unit,
    onSelect: (IptvEntry) -> Unit,
    onMode: (String) -> Unit,
    onTogglePlayback: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onAspect: () -> Unit,
    onMute: () -> Unit,
    onVolume: (Float) -> Unit,
    onAudio: () -> Unit,
    onSubtitle: () -> Unit,
    onQuality: () -> Unit,
    onTools: () -> Unit,
    onLibrary: () -> Unit,
    onInfo: () -> Unit,
    onPip: () -> Unit,
    controlsLocked: Boolean,
    onToggleLock: () -> Unit,
    onMultiView: () -> Unit
) {
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var volume by rememberSaveable { mutableFloatStateOf(.70f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            clock = System.currentTimeMillis()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val scale = minOf(maxWidth / 1536.dp, maxHeight / 864.dp).coerceIn(.22f, 1f)
        fun d(value: Float) = (value * scale).dp
        fun sp(value: Float) = (value * scale).coerceAtLeast(9f).sp
        val schedule = remember(programs, epgKey, entry.sourceId, nowProgram, showZapInfo, isLiveContent) {
            if (isLiveContent && !showZapInfo) emptyList()
            else (listOfNotNull(nowProgram) + programs.filter {
                it.startMillis > (nowProgram?.startMillis ?: 0L)
            }.sortedBy { it.startMillis }).distinctBy { it.startMillis }.take(4)
        }
        val clockText = java.text.SimpleDateFormat("HH:mm", java.util.Locale("tr")).format(java.util.Date(clock))
        val progress = if (isLiveContent && nowProgram != null && nowProgram.endMillis > nowProgram.startMillis)
            ((clock - nowProgram.startMillis).toFloat() / (nowProgram.endMillis - nowProgram.startMillis).toFloat()).coerceIn(0f, 1f)
        else if (mediaDuration > 0L) (currentPosition.toFloat() / mediaDuration.toFloat()).coerceIn(0f, 1f) else .48f
        val remaining = if (isLiveContent && nowProgram != null) ((nowProgram.endMillis - clock).coerceAtLeast(0L) / 60000L) else 0L

        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(d(155f)).align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .86f), Color.Transparent))))
                Box(Modifier.fillMaxWidth().height(d(250f)).align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .94f)))))

                // Üst marka, EPG ve canlı saat
                Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = d(34f), vertical = d(17f)).height(d(70f).coerceAtLeast(44.dp)),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.width(d(215f).coerceAtLeast(78.dp)), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF9B45FF), modifier = Modifier.size(d(52f).coerceAtLeast(28.dp)))
                        Spacer(Modifier.width(d(7f)))
                        Column {
                            Text("HAYALOS", color = Color.White, fontSize = sp(25f), fontWeight = FontWeight.Black)
                            Text("TV • FİLM • DİZİ", color = Color.White.copy(.82f), fontSize = sp(11f), letterSpacing = sp(1f))
                        }
                    }
                    Row(Modifier.weight(1f).height(d(68f).coerceAtLeast(42.dp)).clip(RoundedCornerShape(d(20f)))
                        .background(Color(0xB80B101B)).border(d(1f), Color.White.copy(.18f), RoundedCornerShape(d(20f)))
                        .padding(horizontal = d(12f), vertical = d(7f)), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(d(52f).coerceAtLeast(28.dp)).clip(RoundedCornerShape(d(10f)))
                            .background(Color.White.copy(.08f)).border(d(1f), Color(0xFFFFB72B), RoundedCornerShape(d(10f))),
                            contentAlignment = Alignment.Center) {
                            if (entry.logo.isNotBlank()) AsyncImage(entry.logo, entry.name,
                                Modifier.fillMaxSize().padding(d(4f)))
                            else Icon(Icons.Rounded.LiveTv, null, tint = Color(0xFFFFC247), modifier = Modifier.size(d(27f)))
                        }
                        Spacer(Modifier.width(d(12f)))
                        Column(Modifier.width(d(118f).coerceAtLeast(54.dp))) {
                            Text(entry.name.take(18), color = Color.White, fontSize = sp(14f), fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("YAYIN AKIŞI", color = Color.White.copy(.66f), fontSize = sp(9f))
                        }
                        schedule.forEachIndexed { index, program ->
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                if (index > 0) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(d(1f)).background(Color.White.copy(.16f)))
                                Column(Modifier.fillMaxSize().padding(horizontal = d(10f), vertical = d(4f)), verticalArrangement = Arrangement.Center) {
                                    Text(if (index == 0) "ŞİMDİ" else java.text.SimpleDateFormat("HH:mm", java.util.Locale("tr")).format(java.util.Date(program.startMillis)),
                                        color = if (index == 0) Color(0xFFB65CFF) else Color.White.copy(.72f), fontSize = sp(10f), fontWeight = FontWeight.Bold)
                                    Text(program.title, color = Color.White, fontSize = sp(13f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (index == 0) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(d(4f)).background(Color(0xFF397FD9)))
                            }
                        }
                        if (schedule.isEmpty() && (!isLiveContent || showZapInfo)) {
                            Column(Modifier.weight(1f).padding(horizontal = d(10f)), verticalArrangement = Arrangement.Center) {
                                Text("ŞİMDİ", color = Color(0xFFB65CFF), fontSize = sp(10f), fontWeight = FontWeight.Bold)
                                Text(nowProgram?.title ?: "Yayın akışı bilgisi bekleniyor", color = Color.White, fontSize = sp(12f), maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.width(d(18f).coerceAtLeast(4.dp)))
                    Column(Modifier.width(d(245f).coerceAtLeast(82.dp)), horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                            Box(Modifier.size(d(10f)).clip(CircleShape).background(Color(0xFFFF4058)))
                            Text(if (isLiveContent) "CANLI" else "OYNATILIYOR", color = Color(0xFFFF6575), fontSize = sp(17f), fontWeight = FontWeight.Black)
                            Text(clockText, color = Color.White, fontSize = sp(30f), fontWeight = FontWeight.Bold)
                        }
                        Text("OYNATMA AKTİF", color = Color.White.copy(.72f), fontSize = sp(11f), letterSpacing = sp(1f))
                    }
                }

                // Alt mod seçimi, kanal logoları ve tek parça kontrol paneli
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = d(16f), vertical = d(16f)),
                    verticalArrangement = Arrangement.spacedBy(d(8f))) {
                    Row(Modifier.align(Alignment.CenterHorizontally).widthIn(max = availableWidth - d(24f)).fillMaxWidth(.78f).height(d(49f).coerceAtLeast(38.dp))
                        .horizontalScroll(rememberScrollState()).clip(RoundedCornerShape(d(24f))).background(Color(0xD90B111D))
                        .border(d(1f), Color.White.copy(.22f), RoundedCornerShape(d(24f))).padding(d(2f))) {
                        listOf("TV", "Dizi", "Film", "Radyo", "Favori TV", "Favori Radyo").forEach { mode ->
                            val selected = when (mode) {
                                "TV" -> isLiveContent && !isRadioContent
                                "Dizi" -> entry.kind == "episode" || entry.kind == "series"
                                "Film" -> entry.kind == "movie"
                                "Radyo" -> isRadioContent
                                "Favori TV" -> favoriteMode == "tv"
                                else -> favoriteMode == "radio"
                            }
                            Row(Modifier.width(d(160f).coerceAtLeast(100.dp)).fillMaxHeight().clip(RoundedCornerShape(d(20f)))
                                .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF11B7E8), Color(0xFF3476D8))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                .clickable(enabled = !controlsLocked) { onMode(mode.uppercase(java.util.Locale("tr"))) }.focusable(enabled = !controlsLocked),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                val icon = when (mode) {
                                    "TV" -> Icons.Rounded.LiveTv
                                    "Dizi" -> Icons.Rounded.Movie
                                    "Film" -> Icons.Rounded.LocalMovies
                                    "Radyo" -> Icons.Rounded.Radio
                                    else -> Icons.Rounded.Favorite
                                }
                                Icon(icon, null, tint = Color.White, modifier = Modifier.size(d(22f).coerceAtLeast(18.dp)))
                                Spacer(Modifier.width(d(10f).coerceAtLeast(4.dp)))
                                Text(mode, color = Color.White, fontSize = sp(16f), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().height(d(78f).coerceAtLeast(70.dp)).clip(RoundedCornerShape(d(24f)))
                        .background(Color(0xB80B111D)).border(d(1f), Color.White.copy(.20f), RoundedCornerShape(d(24f)))
                        .padding(d(10f)).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(d(10f)), verticalAlignment = Alignment.CenterVertically) {
                        channels.take(18).forEach { channel ->
                            val selected = channel.id == entry.id && channel.sourceId == entry.sourceId
                            Column(Modifier.width(d(90f).coerceAtLeast(72.dp)).fillMaxHeight().clip(RoundedCornerShape(d(16f)))
                                .background(if (selected) Color(0xCC29204D) else Color(0xB8171D2B))
                                .border(if (selected) d(3f) else d(1f), if (selected) Color(0xFF438EFF) else Color.White.copy(.10f), RoundedCornerShape(d(16f)))
                                .clickable(enabled = !controlsLocked) { onSelect(channel) }.focusable(enabled = !controlsLocked).padding(horizontal = d(7f), vertical = d(7f)),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                if (channel.logo.isNotBlank()) AsyncImage(channel.logo, channel.name, Modifier.size(d(36f).coerceAtLeast(28.dp)).padding(d(2f)))
                                else Icon(Icons.Rounded.LiveTv, null, tint = if (selected) Color(0xFF58B8FF) else Color.White, modifier = Modifier.size(d(32f).coerceAtLeast(24.dp)))
                                Spacer(Modifier.height(d(3f)))
                                Text(channel.name, color = Color.White, fontSize = sp(11f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().height(d(70f).coerceAtLeast(58.dp)).clip(RoundedCornerShape(d(22f)))
                        .background(Color(0xE6090D17)).border(d(1f), Color.White.copy(.20f), RoundedCornerShape(d(22f)))
                        .padding(horizontal = d(16f), vertical = d(7f)).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(7f))) {
                        ModernPlayerIconButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", accent, d(38f), true, onTogglePlayback, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.SkipPrevious, "Önceki", accent, d(34f), onClick = onPrevious, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Replay10, "10 saniye geri", accent, d(34f), onClick = onSeekBack, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Forward10, "10 saniye ileri", accent, d(34f), onClick = onSeekForward, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.SkipNext, "Sonraki", accent, d(34f), onClick = onNext, enabled = !controlsLocked)
                        Box(Modifier.width(d(1f)).height(d(34f)).background(Color.White.copy(.20f)))
                        ModernPlayerIconButton(Icons.Rounded.VolumeUp, "Sessiz", accent, d(34f), onClick = onMute, enabled = !controlsLocked)
                        Column(Modifier.width(d(120f)), verticalArrangement = Arrangement.spacedBy(d(3f))) {
                            Text("SES", color = Color.White.copy(.65f), fontSize = sp(8f), fontWeight = FontWeight.Bold)
                            Box(Modifier.fillMaxWidth().height(d(6f)).clip(CircleShape).background(Color.White.copy(.22f))
                                .pointerInput(volume, controlsLocked) { detectTapGestures { point -> if (!controlsLocked) { volume = (point.x / size.width).coerceIn(0f, 1f); onVolume(volume) } } }
                                .pointerInput(volume, controlsLocked) {
                                    detectDragGestures { change, _ ->
                                        if (!controlsLocked) {
                                            volume = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            onVolume(volume)
                                        }
                                        change.consume()
                                    }
                                }) {
                                Box(Modifier.fillMaxWidth(volume).fillMaxHeight().background(Color(0xFF9B45FF), CircleShape))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        ModernPlayerIconButton(Icons.Rounded.AspectRatio, "Görüntü oranı", accent, d(34f), onClick = onAspect, enabled = !controlsLocked)
                        ModernPlayerIconButton(if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favori", accent, d(34f), isFavorite, onFavorite, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Subtitles, "Altyazı", accent, d(34f), onClick = onSubtitle, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.AudioFile, "Ses dili", accent, d(34f), onClick = onAudio, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Speed, "Hız", accent, d(34f), onClick = onTools, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.HighQuality, "Kalite", accent, d(34f), onClick = onQuality, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Info, "EPG", accent, d(34f), onClick = onInfo, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.List, "Kütüphane", accent, d(34f), onClick = onLibrary, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.Tv, "Mini oynatıcı", accent, d(34f), onClick = onPip, enabled = !controlsLocked)
                        ModernPlayerIconButton(Icons.Rounded.GridView, "Çoklu ekran", accent, d(34f), onClick = onMultiView, enabled = !controlsLocked)
                        ModernPlayerIconButton(if (controlsLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, "Kontrol kilidi", accent, d(34f), controlsLocked, onToggleLock)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernPlayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    accent: Color,
    size: androidx.compose.ui.unit.Dp,
    emphasized: Boolean = false,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val actualSize = size.coerceAtLeast(28.dp)
    Box(Modifier.size(actualSize).clip(RoundedCornerShape(actualSize * .32f))
        .background(if (emphasized) accent.copy(.24f) else Color.White.copy(.045f))
        .border(1.dp, if (emphasized) accent.copy(.75f) else Color.White.copy(.10f), RoundedCornerShape(actualSize * .32f))
        .clickable(enabled = enabled, onClick = onClick).focusable(enabled = enabled), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(actualSize * .52f))
    }
}

@Composable
private fun ModernPlayerAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    verticalLabel: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val surface = modifier.clip(RoundedCornerShape(10.dp))
        .background(when { focused -> accent.copy(alpha = .28f); emphasized -> accent.copy(alpha = .2f); else -> Color.White.copy(alpha = .085f) })
        .border(if (focused) 2.dp else 1.dp, if (focused) accent else Color.White.copy(alpha = .12f), RoundedCornerShape(10.dp))
        .onFocusChanged { focused = it.isFocused }
        .clickable(onClick = onClick)
        .focusable()
        .padding(horizontal = if (verticalLabel) 3.dp else 10.dp, vertical = if (verticalLabel) 4.dp else 9.dp)
    if (verticalLabel) {
        Column(surface, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = if (focused || emphasized) accent else Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        Row(surface, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = if (focused || emphasized) accent else Color.White, modifier = Modifier.size(17.dp))
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}