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
import kotlinx.coroutines.delay

private fun findPlayerActivity(context: Context): Activity? {
    var current: Context? = context
    while (current != null) {
        if (current is Activity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playerLifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val accent = LocalTheme.current.hues.a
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
    val isRadioContent = isLiveContent && (entry.sourceId.equals("radio-browser", true) || entry.group.contains("radyo", true) || entry.group.contains("radio", true) || entry.id.startsWith("radio:", true))
    val channels = remember(entries, entry.kind, entry.seriesId, isRadioContent) {
        if (isLiveContent) {
            entries.filter { item ->
                item.kind == "live" && item.streamUrl.isNotBlank() &&
                    (if (isRadioContent) item.sourceId.equals("radio-browser", true) || item.group.contains("radyo", true) || item.group.contains("radio", true) || item.id.startsWith("radio:", true)
                    else !(item.sourceId.equals("radio-browser", true) || item.group.contains("radyo", true) || item.id.startsWith("radio:", true)))
            }
        } else {
            entries.filter { item ->
                (item.streamUrl.isNotBlank() || item.id.startsWith("stremio:")) &&
                    (item.kind == entry.kind ||
                        (entry.kind == "episode" && item.kind == "episode" && item.seriesId == entry.seriesId))
            }
        }
    }
    val channelIndex = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val isFavorite = IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
    val epgKey = entry.epgId.ifBlank { entry.name.trim() }
    val nowMillis = System.currentTimeMillis()
    val nowProgram = programs.firstOrNull {
        it.channelId.equals(epgKey, true) && nowMillis >= it.startMillis && nowMillis < it.endMillis
    }
    val nextProgram = programs.filter {
        it.channelId.equals(epgKey, true) && it.startMillis >= (nowProgram?.endMillis ?: nowMillis)
    }.minByOrNull { it.startMillis }

    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var channelPanelVisible by rememberSaveable { mutableStateOf(false) }
    var settingsPanelVisible by rememberSaveable { mutableStateOf(false) }
    var epgPanelVisible by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Tümü") }
    var muted by rememberSaveable { mutableStateOf(false) }
    var aspectMode by rememberSaveable { mutableIntStateOf(if (IptvPreferences.fillScreen(context)) 2 else 0) }
    var controlsTimeoutSeconds by rememberSaveable { mutableIntStateOf(IptvPreferences.controlsTimeoutSeconds(context)) }
    var autoReconnect by rememberSaveable { mutableStateOf(IptvPreferences.autoReconnect(context)) }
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
        listOf("Tümü", "Favoriler") + channels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
    }
    val filteredChannels = remember(channels, search, category, favorites) {
        channels.filter { channel ->
            (search.isBlank() || channel.name.contains(search, true) || channel.group.contains(search, true)) &&
                (category == "Tümü" ||
                    (category == "Favoriler" && IptvVault.isFavorite(favorites, channel.id, channel.sourceId)) ||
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

    LaunchedEffect(entry.streamUrl, entry.id, entry.sourceId, player) {
        playbackError = ""
        loading = true
        if (entry.streamUrl.isBlank()) {
            loading = false
            playbackError = "Bu içerik için oynatılabilir yayın adresi bulunamadı. Kaynağı yeniden yükleyin."
            return@LaunchedEffect
        }
        player.setMediaItem(MediaItem.fromUri(entry.streamUrl))
        player.prepare()
        player.playWhenReady = true
        controlsVisible = true
        activityToken++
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
            delay(1200L * reconnectAttempt.coerceAtLeast(1))
            playbackError = ""
            loading = true
            player.prepare()
            player.playWhenReady = true
        }
    }

    LaunchedEffect(controlsVisible, channelPanelVisible, settingsPanelVisible, epgPanelVisible, activityToken, playing, controlsTimeoutSeconds) {
        if (controlsVisible && !channelPanelVisible && !settingsPanelVisible && !epgPanelVisible && playing && controlsTimeoutSeconds > 0) {
            delay(controlsTimeoutSeconds * 1000L)
            controlsVisible = false
        }
    }
    LaunchedEffect(channelPanelVisible, settingsPanelVisible, controlsVisible) {
        delay(120)
        when {
            settingsPanelVisible -> runCatching { settingsFocus.requestFocus() }
            channelPanelVisible -> runCatching { channelSearchFocus.requestFocus() }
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
        if (isLiveContent || mediaDuration <= 0L) return
        player.seekTo((player.currentPosition + deltaMillis).coerceIn(0L, mediaDuration))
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
                        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible) {
                            openChannelPanel()
                            true
                        } else false
                    }
                    Key.DirectionRight -> {
                        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible) {
                            revealControls()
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
                .pointerInput(entry.id, channelIndex) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            totalDrag += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (totalDrag > 90f) changeChannel(-1)
                            else if (totalDrag < -90f) changeChannel(1)
                            else revealControls()
                        }
                    )
                }
                .clickable { revealControls() }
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
            programs = programs,
            epgKey = epgKey,
            sourceName = source?.name ?: "24 TV",
            nowProgram = nowProgram,
            nextProgram = nextProgram,
            isLiveContent = isLiveContent,
            isRadioContent = isRadioContent,
            isFavorite = isFavorite,
            playing = playing,
            currentPosition = currentPosition,
            mediaDuration = mediaDuration,
            accent = accent,
            onFavorite = { onFavorite(entry.id, entry.sourceId); revealControls() },
            onSelect = { onSelect(it); revealControls() },
            onMode = { mode ->
                val target = when (mode) {
                    "TV" -> entries.firstOrNull { it.kind == "live" && !it.group.contains("radyo", true) && !it.group.contains("radio", true) && !it.sourceId.equals("radio-browser", true) && it.streamUrl.isNotBlank() }
                    "RADYO" -> entries.firstOrNull { it.kind == "live" && (it.group.contains("radyo", true) || it.group.contains("radio", true) || it.sourceId.equals("radio-browser", true)) && it.streamUrl.isNotBlank() }
                    "FİLM" -> entries.firstOrNull { it.kind == "movie" && it.streamUrl.isNotBlank() }
                    else -> entries.firstOrNull { (it.kind == "episode" || it.kind == "series") && it.streamUrl.isNotBlank() }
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
            onMute = { muted = !muted; player.volume = if (muted) 0f else 1f; revealControls() },
            onVolume = { player.volume = it; revealControls() },
            onAudio = { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }; revealControls() },
            onSubtitle = { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).build().show() }; revealControls() },
            onQuality = { runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).build().show() }; revealControls() },
            onTools = { openSettingsPanel() },
            onLibrary = { openChannelPanel() },
            onInfo = { if (isLiveContent && !isRadioContent) openEpgPanel() else revealControls() },
            onPip = { enterPlayerPip() }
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
                        items(filteredChannels, key = { it.sourceId + "|" + it.id }) { channel ->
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
                        val channelKey = channel.epgId.ifBlank { channel.id }
                        val channelPrograms = programs.asSequence().filter { program ->
                            (program.sourceId.isBlank() || channel.sourceId.isBlank() || program.sourceId.equals(channel.sourceId, true)) &&
                                (program.channelId.equals(channelKey, true) || program.channelId.equals(channel.name.trim(), true))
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
            modifier = Modifier.align(Alignment.CenterEnd).padding(vertical = 18.dp, horizontal = 18.dp)
        ) {
            Column(
                Modifier.widthIn(min = 280.dp, max = 360.dp).fillMaxHeight(.92f)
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

        if (!controlsVisible && !channelPanelVisible && !settingsPanelVisible) {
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
    sourceName: String,
    nowProgram: IptvProgram?,
    nextProgram: IptvProgram?,
    isLiveContent: Boolean,
    isRadioContent: Boolean,
    isFavorite: Boolean,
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
    onPip: () -> Unit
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
        val scale = minOf(maxWidth / 1536.dp, maxHeight / 864.dp).coerceIn(.22f, 1f)
        fun d(value: Float) = (value * scale).dp
        fun sp(value: Float) = (value * scale).sp
        val schedule = remember(programs, epgKey, nowProgram) {
            (listOfNotNull(nowProgram) + programs.filter { it.channelId.equals(epgKey, true) && it.startMillis > (nowProgram?.startMillis ?: 0L) }
                .sortedBy { it.startMillis }).distinctBy { it.startMillis }.take(4)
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
                Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = d(34f), vertical = d(17f)).height(d(70f)),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.width(d(215f)), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF9B45FF), modifier = Modifier.size(d(52f)))
                        Spacer(Modifier.width(d(7f)))
                        Column {
                            Text("HAYALOS", color = Color.White, fontSize = sp(25f), fontWeight = FontWeight.Black)
                            Text("TV • FİLM • DİZİ", color = Color.White.copy(.82f), fontSize = sp(11f), letterSpacing = sp(1f))
                        }
                    }
                    Row(Modifier.weight(1f).height(d(68f)).clip(RoundedCornerShape(d(20f)))
                        .background(Color(0xB80B101B)).border(d(1f), Color.White.copy(.18f), RoundedCornerShape(d(20f)))
                        .padding(horizontal = d(12f), vertical = d(7f)), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(d(52f)).clip(CircleShape).border(d(3f), Color(0xFFFFB72B), CircleShape), contentAlignment = Alignment.Center) {
                            Text("24", color = Color(0xFFFFC247), fontSize = sp(21f), fontWeight = FontWeight.Black)
                        }
                        Spacer(Modifier.width(d(12f)))
                        Column(Modifier.width(d(118f))) {
                            Text(sourceName.take(14), color = Color.White, fontSize = sp(14f), fontWeight = FontWeight.Bold, maxLines = 1)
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
                        if (schedule.isEmpty()) {
                            Column(Modifier.weight(1f).padding(horizontal = d(10f)), verticalArrangement = Arrangement.Center) {
                                Text("ŞİMDİ", color = Color(0xFFB65CFF), fontSize = sp(10f), fontWeight = FontWeight.Bold)
                                Text(nowProgram?.title ?: "Yayın akışı bilgisi bekleniyor", color = Color.White, fontSize = sp(12f), maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.width(d(18f)))
                    Column(Modifier.width(d(245f)), horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d(8f))) {
                            Box(Modifier.size(d(10f)).clip(CircleShape).background(Color(0xFFFF4058)))
                            Text(if (isLiveContent) "CANLI" else "OYNATILIYOR", color = Color(0xFFFF6575), fontSize = sp(17f), fontWeight = FontWeight.Black)
                            Text(clockText, color = Color.White, fontSize = sp(30f), fontWeight = FontWeight.Bold)
                        }
                        Text("OYNATMA AKTİF", color = Color.White.copy(.72f), fontSize = sp(11f), letterSpacing = sp(1f))
                    }
                }

                // Referanstaki orta bilgi panosu
                Row(Modifier.align(Alignment.Center).offset(y = d(55f)).width(d(736f)).height(d(82f))
                    .clip(RoundedCornerShape(d(22f))).background(Color(0xD909111D))
                    .border(d(1f), Color.White.copy(.22f), RoundedCornerShape(d(22f)))
                    .padding(horizontal = d(18f), vertical = d(12f)), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tv, null, tint = Color.White, modifier = Modifier.size(d(27f)))
                    Spacer(Modifier.width(d(14f)))
                    Text(entry.group.ifBlank { sourceName }, color = Color.White, fontSize = sp(18f), fontWeight = FontWeight.Bold, maxLines = 1)
                    Box(Modifier.padding(horizontal = d(16f)).width(d(1f)).height(d(28f)).background(Color.White.copy(.38f)))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(5f))) {
                        Text(nowProgram?.title ?: entry.name, color = Color.White, fontSize = sp(17f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.fillMaxWidth().height(d(7f)).clip(CircleShape).background(Color.White.copy(.22f))) {
                            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(Color(0xFF9B45FF), Color(0xFF357FEA)))))
                        }
                    }
                    Spacer(Modifier.width(d(18f)))
                    Text(if (isLiveContent && nowProgram != null) "Kalan: " + remaining + " dk"
                        else if (mediaDuration > 0L) formatModernPlayerTime((mediaDuration - currentPosition).coerceAtLeast(0L)) + " kaldı" else "OYNATMA AKTİF",
                        color = Color.White, fontSize = sp(13f), maxLines = 1)
                }

                // Sağ kenardaki dikey Araçlar / Kütüphane
                Column(Modifier.align(Alignment.CenterEnd).padding(end = d(26f)).offset(y = d(6f)), verticalArrangement = Arrangement.spacedBy(d(3f))) {
                    listOf("ARAÇLAR" to Icons.Rounded.Tune, "KÜTÜPHANE" to Icons.Rounded.Folder).forEachIndexed { index, item ->
                        Column(Modifier.width(d(62f)).height(d(148f)).clip(RoundedCornerShape(d(16f)))
                            .background(Color(0xC90B111D)).border(d(1f), Color.White.copy(.20f), RoundedCornerShape(d(16f)))
                            .clickable { if (index == 0) onTools() else onLibrary() }.focusable()
                            .padding(vertical = d(13f)), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(d(13f))) {
                            Icon(item.second, null, tint = Color(0xFFB65CFF), modifier = Modifier.size(d(23f)))
                            Text(item.first, color = Color.White, fontSize = sp(11f), fontWeight = FontWeight.Bold,
                                modifier = Modifier.rotate(270f), maxLines = 1)
                        }
                    }
                }

                // Alt mod seçimi, kanal logoları ve tek parça kontrol paneli
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = d(16f), vertical = d(16f)),
                    verticalArrangement = Arrangement.spacedBy(d(8f))) {
                    Row(Modifier.align(Alignment.CenterHorizontally).width(d(792f)).height(d(49f))
                        .clip(RoundedCornerShape(d(24f))).background(Color(0xD90B111D))
                        .border(d(1f), Color.White.copy(.22f), RoundedCornerShape(d(24f))).padding(d(2f))) {
                        listOf("TV", "Dizi", "Film", "Radyo").forEach { mode ->
                            val selected = when (mode) {
                                "TV" -> isLiveContent && !isRadioContent
                                "Dizi" -> entry.kind == "episode" || entry.kind == "series"
                                "Film" -> entry.kind == "movie"
                                else -> isRadioContent
                            }
                            Row(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(d(20f)))
                                .background(if (selected) Brush.horizontalGradient(listOf(Color(0xFF11B7E8), Color(0xFF3476D8))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                .clickable { onMode(mode.uppercase(java.util.Locale("tr"))) }.focusable(),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                val icon = when (mode) { "TV" -> Icons.Rounded.LiveTv; "Dizi" -> Icons.Rounded.Movie; "Film" -> Icons.Rounded.LocalMovies; else -> Icons.Rounded.Radio }
                                Icon(icon, null, tint = Color.White, modifier = Modifier.size(d(22f)))
                                Spacer(Modifier.width(d(10f)))
                                Text(mode, color = Color.White, fontSize = sp(16f), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().height(d(110f)).clip(RoundedCornerShape(d(24f)))
                        .background(Color(0xB80B111D)).border(d(1f), Color.White.copy(.20f), RoundedCornerShape(d(24f)))
                        .padding(d(10f)).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(d(10f)), verticalAlignment = Alignment.CenterVertically) {
                        channels.take(18).forEach { channel ->
                            val selected = channel.id == entry.id && channel.sourceId == entry.sourceId
                            Column(Modifier.width(d(112f)).fillMaxHeight().clip(RoundedCornerShape(d(16f)))
                                .background(if (selected) Color(0xCC29204D) else Color(0xB8171D2B))
                                .border(if (selected) d(3f) else d(1f), if (selected) Color(0xFF438EFF) else Color.White.copy(.10f), RoundedCornerShape(d(16f)))
                                .clickable { onSelect(channel) }.focusable().padding(horizontal = d(7f), vertical = d(7f)),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                if (channel.logo.isNotBlank()) AsyncImage(channel.logo, channel.name, Modifier.size(d(48f)).padding(d(2f)))
                                else Icon(Icons.Rounded.LiveTv, null, tint = if (selected) Color(0xFF58B8FF) else Color.White, modifier = Modifier.size(d(43f)))
                                Spacer(Modifier.height(d(5f)))
                                Text(channel.name, color = Color.White, fontSize = sp(11f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().height(d(70f)).clip(RoundedCornerShape(d(22f)))
                        .background(Color(0xE6090D17)).border(d(1f), Color.White.copy(.20f), RoundedCornerShape(d(22f)))
                        .padding(horizontal = d(16f), vertical = d(7f)), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(d(7f))) {
                        ModernPlayerIconButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat", accent, d(38f), true, onTogglePlayback)
                        ModernPlayerIconButton(Icons.Rounded.SkipPrevious, "Önceki", accent, d(34f), onClick = onPrevious)
                        ModernPlayerIconButton(Icons.Rounded.Replay10, "10 saniye geri", accent, d(34f), onClick = onSeekBack)
                        ModernPlayerIconButton(Icons.Rounded.Forward10, "10 saniye ileri", accent, d(34f), onClick = onSeekForward)
                        ModernPlayerIconButton(Icons.Rounded.SkipNext, "Sonraki", accent, d(34f), onClick = onNext)
                        Box(Modifier.width(d(1f)).height(d(34f)).background(Color.White.copy(.20f)))
                        ModernPlayerIconButton(Icons.Rounded.VolumeUp, "Sessiz", accent, d(34f), onClick = onMute)
                        Column(Modifier.width(d(120f)), verticalArrangement = Arrangement.spacedBy(d(3f))) {
                            Text("SES", color = Color.White.copy(.65f), fontSize = sp(8f), fontWeight = FontWeight.Bold)
                            Box(Modifier.fillMaxWidth().height(d(6f)).clip(CircleShape).background(Color.White.copy(.22f))
                                .pointerInput(volume) { detectTapGestures { point -> volume = (point.x / size.width).coerceIn(0f, 1f); onVolume(volume) } }) {
                                Box(Modifier.fillMaxWidth(volume).fillMaxHeight().background(Color(0xFF9B45FF), CircleShape))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        ModernPlayerIconButton(Icons.Rounded.AspectRatio, "Görüntü oranı", accent, d(34f), onClick = onAspect)
                        ModernPlayerIconButton(if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favori", accent, d(34f), isFavorite, onFavorite)
                        ModernPlayerIconButton(Icons.Rounded.Subtitles, "Altyazı", accent, d(34f), onClick = onSubtitle)
                        ModernPlayerIconButton(Icons.Rounded.AudioFile, "Ses dili", accent, d(34f), onClick = onAudio)
                        ModernPlayerIconButton(Icons.Rounded.Speed, "Hız", accent, d(34f), onClick = onTools)
                        ModernPlayerIconButton(Icons.Rounded.HighQuality, "Kalite", accent, d(34f), onClick = onQuality)
                        ModernPlayerIconButton(Icons.Rounded.Build, "Araçlar", accent, d(34f), onClick = onTools)
                        ModernPlayerIconButton(Icons.Rounded.Info, "Bilgi", accent, d(34f), onClick = onInfo)
                        ModernPlayerIconButton(Icons.Rounded.List, "Kanal listesi", accent, d(34f), onClick = onLibrary)
                        ModernPlayerIconButton(Icons.Rounded.Tv, "Mini oynatıcı", accent, d(34f), onClick = onPip)
                        ModernPlayerIconButton(Icons.Rounded.Settings, "Ayarlar", accent, d(34f), onClick = onTools)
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
    onClick: () -> Unit
) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .32f))
        .background(if (emphasized) accent.copy(.24f) else Color.White.copy(.045f))
        .border(1.dp, if (emphasized) accent.copy(.75f) else Color.White.copy(.10f), RoundedCornerShape(size * .32f))
        .clickable(onClick = onClick).focusable(), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(size * .52f))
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