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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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

        AnimatedVisibility(
            visible = controlsVisible && !channelPanelVisible,
            enter = fadeIn(), exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(190.dp).align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .88f), Color.Transparent))))
                Box(Modifier.fillMaxWidth().height(210.dp).align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .92f)))))

                Row(
                    Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 34.dp, vertical = 28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .12f)),
                        contentAlignment = Alignment.Center) {
                        if (entry.logo.isNotBlank()) AsyncImage(entry.logo, entry.name, Modifier.fillMaxSize().padding(5.dp))
                        else Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF525D)))
                            Text(if (isLiveContent) "CANLI" else if (entry.kind == "episode") "DİZİ BÖLÜMÜ" else "FİLM", color = if (isLiveContent) Color(0xFFFF737B) else accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                            Text("•  ${entry.group.ifBlank { source?.name ?: "TV" }}", color = Color.White.copy(alpha = .65f), fontSize = 10.sp, maxLines = 1)
                        }
                        Text(entry.name, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(nowProgram?.title ?: "Şu anda yayın bilgisi yok", color = Color.White.copy(alpha = .72f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (nextProgram != null) Text("Sıradaki: ${nextProgram.title}", color = Color.White.copy(alpha = .48f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ModernPlayerAction(if (isFavorite) "FAVORİDE" else "FAVORİ", if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, accent) {
                        onFavorite(entry.id, entry.sourceId)
                        revealControls()
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isLiveContent && !isRadioContent) ModernPlayerAction("EPG", Icons.Rounded.Tv, accent) { openEpgPanel() }
                    ModernPlayerAction("PiP", Icons.Rounded.PictureInPicture, accent) { enterPlayerPip() }
                    ModernPlayerAction("ÇIKIŞ", Icons.Rounded.Close, accent) { exitPlayerPlayback() }
                }

                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 18.dp)) {
                    Text(if (isLiveContent) "KANAL KONTROLLERİ" else "OYNATMA KONTROLLERİ",
                        color = Color.White.copy(alpha = .58f), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Row(Modifier.focusGroup().fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ModernPlayerAction(if (isLiveContent) "KANAL LİSTESİ" else "İÇERİK LİSTESİ", Icons.Rounded.List, accent,
                            Modifier.weight(1f).height(48.dp).focusRequester(firstControlFocus), verticalLabel = true) { openChannelPanel() }
                        if (!isLiveContent) ModernPlayerAction("10 SN GERİ", Icons.Rounded.Replay10, accent,
                            Modifier.weight(1f).height(48.dp), verticalLabel = true) {
                            player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)); revealControls()
                        }
                        ModernPlayerAction("ÖNCEKİ", Icons.Rounded.SkipPrevious, accent,
                            Modifier.weight(1f).height(48.dp), verticalLabel = true) { changeChannel(-1) }
                        ModernPlayerAction(if (playing) "DURAKLAT" else "OYNAT",
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent,
                            Modifier.weight(1f).height(48.dp), emphasized = true, verticalLabel = true) {
                            if (playing) player.pause() else player.play(); revealControls()
                        }
                        ModernPlayerAction("SONRAKİ", Icons.Rounded.SkipNext, accent,
                            Modifier.weight(1f).height(48.dp), verticalLabel = true) { changeChannel(1) }
                        if (!isLiveContent) ModernPlayerAction("10 SN İLERİ", Icons.Rounded.Forward10, accent,
                            Modifier.weight(1f).height(48.dp), verticalLabel = true) {
                            val end = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                            player.seekTo((player.currentPosition + 10_000L).coerceAtMost(end)); revealControls()
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text("SES VE GÖRÜNTÜ", color = Color.White.copy(alpha = .58f),
                        fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.focusGroup().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ModernPlayerAction(if (muted) "SESSİZ" else "SES",
                                if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                muted = !muted; player.volume = if (muted) 0f else 1f; revealControls()
                            }
                            ModernPlayerAction("SES DİLİ", Icons.Rounded.AudioFile, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }; revealControls()
                            }
                            ModernPlayerAction("ALTYAZI", Icons.Rounded.Subtitles, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).build().show() }; revealControls()
                            }
                            ModernPlayerAction("KALİTE", Icons.Rounded.HighQuality, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).build().show() }; revealControls()
                            }
                        }
                        Row(Modifier.focusGroup().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ModernPlayerAction("GÖRÜNTÜ", Icons.Rounded.AspectRatio, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                aspectMode = (aspectMode + 1) % 3; IptvPreferences.setFillScreen(context, aspectMode == 2); revealControls()
                            }
                            ModernPlayerAction("ARAÇLAR", Icons.Rounded.Build, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) { openSettingsPanel() }
                            ModernPlayerAction("KÜTÜPHANE", Icons.Rounded.VideoLibrary, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) { openChannelPanel() }
                            ModernPlayerAction("SES −", Icons.Rounded.VolumeDown, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0); revealControls()
                            }
                            ModernPlayerAction("SES +", Icons.Rounded.VolumeUp, accent,
                                Modifier.weight(1f).height(44.dp), verticalLabel = true) {
                                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0); revealControls()
                            }
                        }
                    }
                    if (!isLiveContent && mediaDuration > 0L) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(formatModernPlayerTime(currentPosition), color = Color.White.copy(alpha = .8f), fontSize = 9.sp)
                            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = .18f))
                                .pointerInput(mediaDuration) {
                                    detectTapGestures { point ->
                                        val fraction = (point.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        player.seekTo((mediaDuration * fraction).toLong())
                                        revealControls()
                                    }
                                }, contentAlignment = Alignment.CenterStart) {
                                Box(Modifier.fillMaxWidth((currentPosition.toFloat() / mediaDuration.toFloat()).coerceIn(0f, 1f))
                                    .height(3.dp).background(accent, CircleShape))
                            }
                            Text(formatModernPlayerTime(mediaDuration), color = Color.White.copy(alpha = .58f), fontSize = 9.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (isLiveContent) "CH" else if (entry.kind == "episode") "BÖLÜM" else "İÇERİK"} ${(channelIndex + 1).coerceAtLeast(1)}", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f))) {
                            Box(Modifier.fillMaxWidth(((channelIndex + 1).toFloat() / channels.size.coerceAtLeast(1)).coerceIn(0f, 1f))
                                .fillMaxHeight().background(accent))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("${channelIndex + 1} / ${channels.size}", color = Color.White.copy(alpha = .58f), fontSize = 9.sp)
                    }
                }
            }
        }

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
                    Row(Modifier.focusGroup().fillMaxWidth().height(40.dp).horizontalScroll(rememberScrollState()),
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
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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