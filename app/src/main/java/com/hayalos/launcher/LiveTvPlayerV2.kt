@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.hayalos.launcher

import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.Slider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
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
import kotlinx.coroutines.delay

internal const val ACTION_REMOTE_PLAYER_COMMAND = "com.hayalos.launcher.action.REMOTE_PLAYER_COMMAND"

@Composable
internal fun LiveTvCinemaPlayerV2(
    entry: IptvEntry,
    entries: List<IptvEntry>,
    sources: List<IptvSource>,
    source: IptvSource?,
    favorites: Set<String>,
    programs: List<IptvProgram>,
    onFavorite: (String, String) -> Unit,
    onSelect: (IptvEntry) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val accent = LocalTheme.current.hues.a
    val bg = themeColor(Color(0xFF07111C), LocalTheme.current)
    val surface = themeColor(Color(0xFF101D2B), LocalTheme.current)
    val mutedText = Color(0xFF9EADC0)
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val primarySource = sources.firstOrNull { it.id == entry.sourceId } ?: source
    val primaryHeaders = remember(primarySource) { playerSourceHeaders(primarySource) }
    val primaryHttp = remember(primarySource?.id, primarySource?.userAgent, primarySource?.timeoutSeconds, primaryHeaders) {
        DefaultHttpDataSource.Factory()
            .setUserAgent(primarySource?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS/4.4 AndroidTV")
            .setConnectTimeoutMs((primarySource?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setReadTimeoutMs((primarySource?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setDefaultRequestProperties(primaryHeaders)
    }
    val selector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters()
                .setPreferredAudioLanguages(*IptvPreferences.preferredAudioLanguages(context).toTypedArray())
                .setPreferredTextLanguages(*IptvPreferences.preferredTextLanguages(context).toTypedArray()).build())
        }
    }
    val buffer = remember { IptvPreferences.bufferProfile(context) }
    val loadControl = remember(buffer) {
        val v = when (buffer) {
            "fast" -> intArrayOf(2000, 12000, 500, 1000)
            "stable" -> intArrayOf(30000, 90000, 2500, 5000)
            else -> intArrayOf(15000, 50000, 1500, 3000)
        }
        DefaultLoadControl.Builder().setBufferDurationsMs(v[0], v[1], v[2], v[3]).build()
    }
    val player = remember(context, primarySource?.id, primarySource?.userAgent, primarySource?.timeoutSeconds, primaryHeaders) {
        ExoPlayer.Builder(context).setTrackSelector(selector).setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, primaryHttp))).build()
    }

    var secondEntry by remember { mutableStateOf<IptvEntry?>(null) }
    var split by rememberSaveable { mutableStateOf(false) }
    var choosingSecond by rememberSaveable { mutableStateOf(false) }
    var activePane by rememberSaveable { mutableIntStateOf(0) }
    var mini by rememberSaveable { mutableStateOf(false) }
    var muted by rememberSaveable { mutableStateOf(false) }
    var secondMuted by rememberSaveable { mutableStateOf(false) }
    var aspect by rememberSaveable { mutableIntStateOf(if (IptvPreferences.fillScreen(context)) 2 else 0) }
    var playing by remember { mutableStateOf(false) }
    var secondPlaying by remember { mutableStateOf(false) }
    var trackRevision by remember { mutableIntStateOf(0) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    val channels = remember(entries) { entries.filter { it.kind == "live" && it.streamUrl.isNotBlank() } }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var channelListVisible by rememberSaveable { mutableStateOf(false) }
    var sourceInfoVisible by rememberSaveable { mutableStateOf(false) }
    var selectedChannelCategory by rememberSaveable { mutableStateOf("Tümü") }
    var interactionTick by remember { mutableIntStateOf(0) }
    val playerFocusRequester = remember { FocusRequester() }
    var playerRootFocused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { playerFocusRequester.requestFocus() } }
    val isLive = entry.kind == "live"
    val episodes = remember(entries, entry.seriesId) {
        entries.filter { it.kind == "episode" && (entry.seriesId.isBlank() || it.seriesId == entry.seriesId) }
    }
    val channelCategories = remember(channels) {
        listOf("Tümü") + channels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted()
    }
    val visibleChannels = remember(channels, selectedChannelCategory) {
        if (selectedChannelCategory == "Tümü") channels
        else channels.filter { (it.group.ifBlank { "Diğer" }) == selectedChannelCategory }
    }

    val secondSource = secondEntry?.let { item -> sources.firstOrNull { it.id == item.sourceId } }
    val secondHeaders = remember(secondSource) { playerSourceHeaders(secondSource) }
    val secondHttp = remember(secondSource?.id, secondSource?.userAgent, secondSource?.timeoutSeconds, secondHeaders) {
        DefaultHttpDataSource.Factory()
            .setUserAgent(secondSource?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS/4.4 AndroidTV")
            .setConnectTimeoutMs((secondSource?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setReadTimeoutMs((secondSource?.timeoutSeconds ?: 20).coerceIn(5, 60) * 1000)
            .setDefaultRequestProperties(secondHeaders)
    }
    val secondSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters()
                .setPreferredAudioLanguages(*IptvPreferences.preferredAudioLanguages(context).toTypedArray())
                .setPreferredTextLanguages(*IptvPreferences.preferredTextLanguages(context).toTypedArray()).build())
        }
    }
    val secondPlayer = remember(context, secondSource?.id, secondSource?.userAgent, secondSource?.timeoutSeconds, secondHeaders) {
        ExoPlayer.Builder(context).setTrackSelector(secondSelector).setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, secondHttp))).build()
    }

    val activeTracks = if (split && activePane == 1) secondPlayer.currentTracks else player.currentTracks
    val supportedTrackTypes = remember(trackRevision, split, activePane) {
        activeTracks.groups.filter { it.isSupported }.map { it.type }.toSet()
    }
    val hasAudioTrack = C.TRACK_TYPE_AUDIO in supportedTrackTypes
    val hasSubtitleTrack = C.TRACK_TYPE_TEXT in supportedTrackTypes
    val hasVideoTrack = C.TRACK_TYPE_VIDEO in supportedTrackTypes
    val favorite = IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
    val now = System.currentTimeMillis()
    val epgKey = entry.epgId.ifBlank { entry.name }
    val currentProgram = programs.firstOrNull { it.channelId.equals(epgKey, true) && now >= it.startMillis && now < it.endMillis }
    val nextProgram = programs.filter { it.channelId.equals(epgKey, true) && it.startMillis >= (currentProgram?.endMillis ?: now) }.minByOrNull { it.startMillis }

    DisposableEffect(player, secondPlayer) {
        val l1 = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { trackRevision++ }
        }
        val l2 = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { secondPlaying = isPlaying }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { trackRevision++ }
        }
        player.addListener(l1); secondPlayer.addListener(l2)
        onDispose { player.removeListener(l1); secondPlayer.removeListener(l2); player.release(); secondPlayer.release() }
    }
    LaunchedEffect(entry.streamUrl, player) {
        if (entry.streamUrl.isNotBlank()) {
            player.setMediaItem(MediaItem.fromUri(entry.streamUrl)); player.prepare(); player.playWhenReady = true
        }
    }
    LaunchedEffect(secondEntry?.streamUrl, secondPlayer, split) {
        val item = secondEntry
        if (split && item != null && item.streamUrl.isNotBlank()) {
            secondPlayer.setMediaItem(MediaItem.fromUri(item.streamUrl)); secondPlayer.prepare(); secondPlayer.playWhenReady = true
        } else { secondPlayer.pause(); secondPlayer.clearMediaItems() }
    }
    LaunchedEffect(activePane, muted, secondMuted, split) {
        player.volume = if (activePane == 0 && !muted) 1f else 0f
        secondPlayer.volume = if (split && activePane == 1 && !secondMuted) 1f else 0f
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            delay(500)
        }
    }
    fun revealControls() {
        controlsVisible = true
        interactionTick++
    }
    LaunchedEffect(interactionTick, controlsVisible, channelListVisible) {
        if (controlsVisible && !channelListVisible) {
            delay(4000)
            controlsVisible = false
            sourceInfoVisible = false
            runCatching { playerFocusRequester.requestFocus() }
        }
    }
    BackHandler {
        when {
            channelListVisible -> { channelListVisible = false; revealControls() }
            sourceInfoVisible -> { sourceInfoVisible = false; revealControls() }
            mini -> mini = false
            choosingSecond -> { choosingSecond = false; channelListVisible = false }
            split -> { split = false; secondEntry = null; secondPlayer.pause(); activePane = 0 }
            else -> onBack()
        }
    }
    fun activePlayer() = if (split && activePane == 1) secondPlayer else player
    fun togglePlay() { if (activePlayer().isPlaying) activePlayer().pause() else activePlayer().play() }
    fun toggleMute() { if (split && activePane == 1) secondMuted = !secondMuted else muted = !muted }
    fun changeVolume(up: Boolean) {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, 0)
    }
    fun chooseChannel(item: IptvEntry) {
        if (choosingSecond) {
            secondEntry = item; split = true; choosingSecond = false; activePane = 1
        } else {
            onSelect(item)
        }
        channelListVisible = false
        revealControls()
    }
    fun selectAdjacentChannel(step: Int) {
        val index = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
        channels.getOrNull(index + step)?.let { onSelect(it); revealControls() }
    }
    fun seekBy(deltaMs: Long) {
        if (!isLive) {
            val p = activePlayer()
            val max = p.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: Long.MAX_VALUE
            p.seekTo((p.currentPosition + deltaMs).coerceIn(0L, max))
            revealControls()
        } else {
            // Linear live streams are not seekable unless the source explicitly provides catch-up support.
            revealControls()
        }
    }

    DisposableEffect(context, entry.id, entry.sourceId) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.getStringExtra("command")) {
                    "player_play_pause" -> { togglePlay(); revealControls() }
                    "player_volume_up" -> { changeVolume(true); revealControls() }
                    "player_volume_down" -> { changeVolume(false); revealControls() }
                    "player_mute" -> { toggleMute(); revealControls() }
                    "player_quality" -> if (hasVideoTrack) runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", activePlayer(), C.TRACK_TYPE_VIDEO).build().show() }
                    "player_audio" -> if (hasAudioTrack) runCatching { TrackSelectionDialogBuilder(context, "Ses dili", activePlayer(), C.TRACK_TYPE_AUDIO).build().show() }
                    "player_subtitles" -> if (hasSubtitleTrack) runCatching { TrackSelectionDialogBuilder(context, "Altyazı", activePlayer(), C.TRACK_TYPE_TEXT).build().show() }
                    "player_aspect" -> { aspect = (aspect + 1) % 3; revealControls() }
                    "player_favorite" -> { onFavorite(entry.id, entry.sourceId); revealControls() }
                    "player_mini" -> { mini = true; controlsVisible = false }
                    "player_fullscreen" -> { mini = false; revealControls() }
                    "player_split" -> {
                        if (split) { split = false; secondEntry = null; secondPlayer.pause(); activePane = 0; choosingSecond = false }
                        else { choosingSecond = true; channelListVisible = true }
                        revealControls()
                    }
                    "player_switch_pane" -> if (split) { activePane = if (activePane == 0) 1 else 0; revealControls() }
                    "player_channels" -> { channelListVisible = true; revealControls() }
                    "player_next_channel" -> selectAdjacentChannel(1)
                    "player_prev_channel" -> selectAdjacentChannel(-1)
                    "player_seek_back" -> seekBy(-10_000L)
                    "player_seek_forward" -> seekBy(10_000L)
                }
            }
        }
        val filter = IntentFilter(ACTION_REMOTE_PLAYER_COMMAND)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(bg)
            // Kumanda sol/sağ tuşları, odak alt kontrol çubuğundaki bir düğmedeyken
            // bile kanal değiştirmeye devam eder. Çift ekranda ise önce aktif panel seçilir.
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || channelListVisible || mini) {
                    return@onPreviewKeyEvent false
                }
                when (event.key) {
                    Key.DirectionUp -> {
                        if (controlsVisible) focusManager.moveFocus(FocusDirection.Up)
                        else if (isLive) selectAdjacentChannel(-1)
                        else revealControls()
                        true
                    }
                    Key.DirectionDown -> {
                        if (controlsVisible) focusManager.moveFocus(FocusDirection.Down)
                        else if (isLive) selectAdjacentChannel(1)
                        else revealControls()
                        true
                    }
                    Key.DirectionLeft -> {
                        if (split) activePane = 0
                        else if (isLive) selectAdjacentChannel(-1)
                        else seekBy(-10_000L)
                        true
                    }
                    Key.DirectionRight -> {
                        if (split) activePane = 1
                        else if (isLive) selectAdjacentChannel(1)
                        else seekBy(10_000L)
                        true
                    }
                    else -> false
                }
            }
    ) {
        val compactPlayer = maxWidth < 600.dp
        if (mini) {
            Box(Modifier.fillMaxSize().background(bg)) {
                LazyColumn(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    item {
                        Text("YAYINLAR", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text("Küçük oynatıcı açık • yayın devam ediyor", color = mutedText, fontSize = 10.sp)
                    }
                    items(channels, key = { it.sourceId + "|" + it.id }) { item ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(surface)
                            .clickable { onSelect(item); mini = false }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(item.name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                            Text("İZLE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(Modifier.align(Alignment.TopEnd).padding(14.dp).widthIn(min = 240.dp, max = 360.dp)
                    .fillMaxWidth(.40f).aspectRatio(16f / 9f).clip(RoundedCornerShape(13.dp))
                    .border(1.dp, accent, RoundedCornerShape(13.dp)).background(Color.Black)) {
                    AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                        useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING); setPlayer(player); keepScreenOn = true
                    } }, update = { it.setPlayer(player) }, modifier = Modifier.fillMaxSize())
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .86f)).padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.name, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                MiniPlayerButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "DURDUR" else "DEVAM") { togglePlay() }
                                MiniPlayerButton(Icons.Rounded.VolumeDown, "SES −") { changeVolume(false) }
                                MiniPlayerButton(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "SESSİZ") { toggleMute() }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                MiniPlayerButton(Icons.Rounded.VolumeUp, "SES +") { changeVolume(true) }
                                MiniPlayerButton(Icons.Rounded.Fullscreen, "BÜYÜT") { mini = false }
                                MiniPlayerButton(Icons.Rounded.Close, "KAPAT") { mini = false; onBack() }
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                Modifier.fillMaxSize()
                    .focusRequester(playerFocusRequester)
                    .onFocusChanged { playerRootFocused = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || !playerRootFocused) return@onPreviewKeyEvent false
                        if (channelListVisible) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionUp -> {
                                if (controlsVisible) {
                                    // Kumanda odağı açıkken Compose odağı kalite/ses/ekran
                                    // kontrolleri arasında yukarı-aşağı taşısın.
                                    false
                                } else if (isLive) {
                                    selectAdjacentChannel(-1); true
                                } else {
                                    revealControls(); false
                                }
                            }
                            Key.DirectionDown -> {
                                if (controlsVisible) {
                                    false
                                } else if (isLive) {
                                    selectAdjacentChannel(1); true
                                } else {
                                    revealControls(); false
                                }
                            }
                            Key.DirectionLeft -> {
                                if (controlsVisible) {
                                    false
                                } else if (isLive) {
                                    selectAdjacentChannel(-1); true
                                } else {
                                    seekBy(-10_000L); true
                                }
                            }
                            Key.DirectionRight -> {
                                if (controlsVisible) {
                                    false
                                } else if (isLive) {
                                    selectAdjacentChannel(1); true
                                } else {
                                    seekBy(10_000L); true
                                }
                            }
                            Key.Enter, Key.DirectionCenter, Key.NumPadEnter -> {
                                revealControls()
                                if (isLive) channelListVisible = true else togglePlay()
                                true
                            }
                            else -> false
                        }
                    }
                    .focusable()
                    .clickable { revealControls() }
                    .background(Color.Black)
            ) {
                if (split && secondEntry != null) {
                    Row(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxHeight()
                            .border(if (activePane == 0) 2.dp else 0.dp, if (activePane == 0) accent else Color.Transparent)
                            .clickable { activePane = 0; revealControls() }) {
                            AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                                useController = false
                                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                                resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                                setPlayer(player); keepScreenOn = true
                            } }, update = { it.setPlayer(player); it.resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT } }, modifier = Modifier.fillMaxSize())
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()
                            .border(if (activePane == 1) 2.dp else 0.dp, if (activePane == 1) accent else Color.Transparent)
                            .clickable { activePane = 1; revealControls() }) {
                            AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                                useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING); setPlayer(secondPlayer); keepScreenOn = true
                            } }, update = { it.setPlayer(secondPlayer) }, modifier = Modifier.fillMaxSize())
                        }
                    }
                } else {
                    AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                        useController = false
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                        setPlayer(player); keepScreenOn = true
                    } }, update = { it.setPlayer(player); it.resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT } }, modifier = Modifier.fillMaxSize())
                }

                if (!split) {
                    Box(Modifier.fillMaxSize().clickable { revealControls() })
                }

                if (controlsVisible) {
                    Column(
                        Modifier.align(Alignment.TopStart).fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = .78f), Color.Transparent)))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isLive) "CANLI YAYIN" else if (entry.kind == "episode") "DİZİ BÖLÜMÜ" else "ŞİMDİ OYNATILIYOR",
                                    color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                                Text(entry.name, color = Color.White, fontSize = if (compactPlayer) 13.sp else 17.sp,
                                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(currentProgram?.title ?: entry.group.ifBlank { primarySource?.name ?: "HayalOS Player" },
                                    color = mutedText, fontSize = 9.sp, maxLines = 1)
                            }
                            PlayerIconButton(Icons.Rounded.Close, "ÇIK") { onBack() }
                        }
                    }
                }

                if (isLive && controlsVisible && currentProgram != null) {
                    Column(Modifier.align(Alignment.TopEnd).padding(top = 82.dp, end = 14.dp)
                        .widthIn(max = 260.dp).clip(RoundedCornerShape(9.dp))
                        .background(Color.Black.copy(alpha = .58f)).padding(9.dp)) {
                        Text("ŞİMDİ", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
                        Text(currentProgram.title, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(nextProgram?.let { "SONRA: ${it.title}" } ?: "Sonraki program bilgisi yok",
                            color = mutedText, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (controlsVisible) {
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .88f))))
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!isLive && duration > 0L) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(playerClock(position), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { player.seekTo((duration * it).toLong()) },
                                    modifier = Modifier.weight(1f).height(24.dp)
                                )
                                Text(playerClock(duration), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAction(if (activePlayer().isPlaying) "DURDUR" else "OYNAT", if (activePlayer().isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent) { togglePlay(); revealControls() }
                            if (!isLive) {
                                PlayerAction("−10 SN", Icons.Rounded.Replay10, accent) { seekBy(-10_000L) }
                                PlayerAction("+10 SN", Icons.Rounded.Forward10, accent) { seekBy(10_000L) }
                                if (episodes.isNotEmpty()) {
                                    PlayerAction("ÖNCEKİ BÖLÜM", Icons.Rounded.SkipPrevious, accent) {
                                        val i = episodes.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
                                        episodes.getOrNull(i - 1)?.let(onSelect)
                                    }
                                    PlayerAction("SONRAKİ BÖLÜM", Icons.Rounded.SkipNext, accent) {
                                        val i = episodes.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
                                        episodes.getOrNull(i + 1)?.let(onSelect)
                                    }
                                    PlayerAction("BÖLÜMLER", Icons.Rounded.VideoLibrary, accent) { channelListVisible = true; revealControls() }
                                }
                            } else {
                                PlayerAction("KANALLAR", Icons.Rounded.LiveTv, accent) { channelListVisible = true; revealControls() }
                            }
                            PlayerAction(if (if (activePane == 1 && split) secondMuted else muted) "SESİ AÇ" else "SESSİZ", Icons.Rounded.VolumeOff, accent) { toggleMute(); revealControls() }
                            PlayerAction("SES −", Icons.Rounded.VolumeDown, accent) { changeVolume(false); revealControls() }
                            PlayerAction("SES +", Icons.Rounded.VolumeUp, accent) { changeVolume(true); revealControls() }
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasAudioTrack) PlayerAction("SES DİLİ", Icons.Rounded.Headphones, accent) { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", activePlayer(), C.TRACK_TYPE_AUDIO).build().show() }; revealControls() }
                            if (hasSubtitleTrack) PlayerAction("ALTYAZI", Icons.Rounded.Subtitles, accent) { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", activePlayer(), C.TRACK_TYPE_TEXT).build().show() }; revealControls() }
                            if (hasVideoTrack) PlayerAction("KALİTE", Icons.Rounded.HighQuality, accent) { runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", activePlayer(), C.TRACK_TYPE_VIDEO).build().show() }; revealControls() }
                            PlayerAction("EKRAN ORANI", Icons.Rounded.AspectRatio, accent) { aspect = (aspect + 1) % 3; revealControls() }
                            PlayerAction(if (choosingSecond) "İKİNCİ YAYINI İPTAL" else if (split) "ÇOKLU EKRAN AÇIK" else "İKİNCİ YAYIN", Icons.Rounded.ViewQuilt, accent) {
                                when {
                                    choosingSecond -> { choosingSecond = false; channelListVisible = false }
                                    split -> { split = false; secondEntry = null; secondPlayer.pause(); activePane = 0 }
                                    else -> { choosingSecond = true; channelListVisible = true }
                                }
                                revealControls()
                            }
                            if (split) {
                                PlayerAction("EKRAN DEĞİŞTİR", Icons.Rounded.SwapHoriz, accent) { activePane = if (activePane == 0) 1 else 0; revealControls() }
                                PlayerAction("2. EKRANI KAPAT", Icons.Rounded.Close, accent) { split = false; secondEntry = null; secondPlayer.pause(); activePane = 0; revealControls() }
                            }
                            PlayerAction("KAYNAK", Icons.Rounded.Storage, accent) { sourceInfoVisible = !sourceInfoVisible; revealControls() }
                            PlayerAction("YENİDEN BAĞLAN", Icons.Rounded.Refresh, accent) {
                                val p = activePlayer()
                                p.prepare()
                                p.playWhenReady = true
                                revealControls()
                            }
                            PlayerAction(if (favorite) "FAVORİDEN ÇIKAR" else "FAVORİYE EKLE",
                                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, accent) {
                                onFavorite(entry.id, entry.sourceId); revealControls()
                            }
                            PlayerAction("KÜÇÜLT", Icons.Rounded.PictureInPictureAlt, accent) { mini = true }
                        }
                        if (sourceInfoVisible) {
                            Text("Kaynak: ${primarySource?.name ?: "Varsayılan kaynak"}  •  Ses çıkışı: ekran ${activePane + 1}",
                                color = Color.White, fontSize = 8.sp, modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = .62f)).padding(8.dp))
                        }
                        if (isLive && nextProgram != null) {
                            Text("SONRAKİ: ${nextProgram.title}", color = mutedText, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (channelListVisible) {
                    Row(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(.82f)
                        .background(Color.Black.copy(alpha = .86f)).padding(10.dp)) {
                        Column(Modifier.fillMaxSize().weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (choosingSecond) "İKİNCİ YAYINI SEÇ" else if (isLive) "KANALLAR" else "BÖLÜMLER",
                                        color = accent, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                    Text(if (isLive) "${channels.size} yayın • ${primarySource?.name ?: "Tüm kaynaklar"}" else "${episodes.size} bölüm",
                                        color = mutedText, fontSize = 8.sp)
                                }
                                PlayerIconButton(Icons.Rounded.Close, "KAPAT") { channelListVisible = false; choosingSecond = false; revealControls() }
                            }
                            if (isLive && !choosingSecond) {
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    channelCategories.forEach { category ->
                                        PlayerAction(category.uppercase(), Icons.Rounded.FilterList, accent) {
                                            selectedChannelCategory = category
                                            revealControls()
                                        }
                                    }
                                }
                            }
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                val listItems = if (isLive || choosingSecond) visibleChannels else episodes
                                items(listItems, key = { it.sourceId + "|" + it.id }) { item ->
                                    val selected = item.id == entry.id && item.sourceId == entry.sourceId
                                    FocusBox(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(9.dp),
                                        selected = selected,
                                        onClick = { chooseChannel(item) }
                                    ) { focused ->
                                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(35.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                                                if (item.logo.isNotBlank()) coil.compose.AsyncImage(item.logo, item.name, Modifier.fillMaxSize().padding(3.dp))
                                                else Icon(if (isLive) Icons.Rounded.LiveTv else Icons.Rounded.Movie, null, tint = accent, modifier = Modifier.size(17.dp))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(item.name, color = Color.White, fontSize = 10.sp, fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(item.group.ifBlank { item.versionLabel }, color = mutedText, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (selected) Icon(Icons.Rounded.Equalizer, null, tint = accent, modifier = Modifier.size(14.dp))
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

@Composable
private fun PlayerIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val accent = LocalTheme.current.hues.a
    FocusBox(
        modifier = Modifier,
        shape = RoundedCornerShape(9.dp),
        onClick = onClick
    ) { focused ->
        Column(
            Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, null, tint = if (focused) accent else Color.White, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private val mutedPlayerLabel = Color(0xFFCED8E4)

@Composable
private fun PlayerAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, onClick: () -> Unit) {
    FocusBox(
        modifier = Modifier.height(46.dp),
        shape = RoundedCornerShape(9.dp),
        onClick = onClick
    ) { focused ->
        Column(
            Modifier.widthIn(min = 58.dp).padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, null, tint = if (focused) accent else Color.White, modifier = Modifier.size(17.dp))
            Text(label, color = if (focused) Color.White else mutedPlayerLabel, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniPlayerButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val accent = LocalTheme.current.hues.a
    FocusBox(
        modifier = Modifier,
        shape = RoundedCornerShape(7.dp),
        onClick = onClick
    ) { focused ->
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, null, tint = if (focused) accent else Color.White, modifier = Modifier.size(15.dp))
            Text(label, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

private fun playerClock(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}

private fun playerSourceHeaders(source: IptvSource?): Map<String, String> = buildMap {
    source?.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
    source?.customHeaders?.lineSequence()?.forEach { line ->
        val separator = line.indexOf(':')
        if (separator > 0) {
            val name = line.substring(0, separator).trim()
            val value = line.substring(separator + 1).trim()
            if (name.matches(Regex("[A-Za-z0-9-]{1,64}")) && value.length <= 4096 &&
                !value.contains('\r') && !value.contains('\n')) put(name, value)
        }
    }
}
