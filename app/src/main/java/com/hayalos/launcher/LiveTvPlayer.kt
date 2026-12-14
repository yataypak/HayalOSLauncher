@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hayalos.launcher

import android.content.Context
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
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

@Composable
internal fun LiveTvCinemaPlayer(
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
    val accent = LocalTheme.current.hues.a
    val audio = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val trackSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters()
                .setPreferredAudioLanguages(*IptvPreferences.preferredAudioLanguages(context).toTypedArray())
                .setPreferredTextLanguages(*IptvPreferences.preferredTextLanguages(context).toTypedArray())
                .build())
        }
    }
    val headers = remember(source) {
        buildMap {
            source?.referer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
            source?.customHeaders?.lineSequence()?.forEach { line ->
                val p = line.split(":", limit = 2)
                if(p.size == 2 && p[0].isNotBlank()) put(p[0].trim(), p[1].trim())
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
    val loadControl = remember(IptvPreferences.bufferProfile(context)) {
        val values = when(IptvPreferences.bufferProfile(context)) {
            "fast" -> intArrayOf(2000, 12000, 500, 1000)
            "stable" -> intArrayOf(30000, 90000, 2500, 5000)
            else -> intArrayOf(15000, 50000, 1500, 3000)
        }
        DefaultLoadControl.Builder().setBufferDurationsMs(values[0], values[1], values[2], values[3]).build()
    }
    val player = remember(context, source?.id, source?.userAgent, source?.referer, source?.timeoutSeconds, headers) {
        ExoPlayer.Builder(context).setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory)))
            .build()
    }
    val secondaryPlayer = remember(context, source?.id, source?.userAgent, source?.referer, source?.timeoutSeconds, headers) {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory)))
            .setLoadControl(loadControl)
            .build()
    }
    DisposableEffect(playerLifecycleOwner, player, secondaryPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                // Ana ve çoklu ekranın ikinci yayını birlikte susturulur.
                runCatching { player.playWhenReady = false; player.pause() }
                runCatching { secondaryPlayer.playWhenReady = false; secondaryPlayer.pause() }
            }
        }
        playerLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            playerLifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { player.playWhenReady = false; player.pause() }
            runCatching { secondaryPlayer.playWhenReady = false; secondaryPlayer.pause() }
        }
    }
    var overlay by rememberSaveable { mutableStateOf(true) }
    var drawer by rememberSaveable { mutableStateOf(true) }
    var drawerSearch by rememberSaveable { mutableStateOf("") }
    var drawerFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var drawerGroup by rememberSaveable { mutableStateOf("Tümü") }
    var seekFeedback by remember { mutableStateOf("") }
    var miniMode by rememberSaveable { mutableStateOf(false) }
    var splitMode by rememberSaveable { mutableStateOf(false) }
    var activePane by rememberSaveable { mutableIntStateOf(0) }
    var miniOffsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var miniOffsetY by rememberSaveable { mutableFloatStateOf(0f) }
    var secondaryEntry by rememberSaveable { mutableStateOf<IptvEntry?>(null) }
    val playerRootFocusRequester = remember { FocusRequester() }
    val drawerFirstFocusRequester = remember { FocusRequester() }
    val controlsFirstFocusRequester = remember { FocusRequester() }
    var playing by remember { mutableStateOf(false) }
    var aspect by rememberSaveable { mutableIntStateOf(if(IptvPreferences.fillScreen(context)) 2 else 0) }
    var muted by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var mediaDuration by remember { mutableLongStateOf(0L) }
    var activity by remember { mutableIntStateOf(0) }
    val channels = remember(entries) { entries.filter { it.kind == "live" } }
    val playableEntries = remember(entries) { entries.filter { it.streamUrl.isNotBlank() && it.kind != "series" } }
    val playbackIndex = playableEntries.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val channelIndex = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val secondaryCandidates = remember(channels, entry.id, entry.sourceId) { channels.filterNot { it.id == entry.id && it.sourceId == entry.sourceId } }
    val drawerGroups = remember(channels) { listOf("Tümü", "Favoriler") + channels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted() }
    val drawerChannels = remember(channels, drawerSearch, drawerFavoritesOnly, drawerGroup, favorites) {
        channels.filter { channel ->
            (drawerSearch.isBlank() || channel.name.contains(drawerSearch, true) || channel.group.contains(drawerSearch, true)) &&
                (drawerGroup == "Tümü" || drawerGroup == "Favoriler" && IptvVault.isFavorite(favorites, channel.id, channel.sourceId) || channel.group.ifBlank { "Diğer" } == drawerGroup) &&
                (!drawerFavoritesOnly || IptvVault.isFavorite(favorites, channel.id, channel.sourceId))
        }
    }
    fun seekBy(delta: Long) {
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + delta).coerceIn(0L, duration))
        seekFeedback = if(delta < 0) "−" + kotlin.math.abs(delta) / 1000 + " SANİYE" else "+" + delta / 1000 + " SANİYE"
        overlay = true
        activity++
    }
    val favorite = IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
    fun exitPlayerPlayback() {
        runCatching { player.playWhenReady = false; player.pause(); player.stop(); player.clearMediaItems() }
        runCatching { secondaryPlayer.playWhenReady = false; secondaryPlayer.pause(); secondaryPlayer.stop(); secondaryPlayer.clearMediaItems() }
        onBack()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release(); secondaryPlayer.release() }
    }
    LaunchedEffect(splitMode, secondaryEntry?.streamUrl) {
        val item = secondaryEntry
        if (splitMode && item != null && item.streamUrl.isNotBlank()) {
            secondaryPlayer.setMediaItem(MediaItem.fromUri(item.streamUrl))
            secondaryPlayer.prepare()
            secondaryPlayer.playWhenReady = true
            secondaryPlayer.volume = if(activePane == 1) 1f else 0f
        } else {
            secondaryPlayer.pause()
        }
    }
    LaunchedEffect(activePane, splitMode, muted) {
        if(splitMode) {
            player.volume = if(activePane == 0 && !muted) 1f else 0f
            secondaryPlayer.volume = if(activePane == 1) 1f else 0f
        } else {
            player.volume = if(muted) 0f else 1f
            secondaryPlayer.volume = 0f
        }
    }
    LaunchedEffect(entry.streamUrl, entry.id) {
        player.setMediaItem(MediaItem.fromUri(entry.streamUrl))
        player.prepare()
        player.playWhenReady = true
        overlay = true
        activity++
    }
    LaunchedEffect(player, entry.streamUrl) {
        while(true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)
            mediaDuration = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
            delay(500)
        }
    }
    LaunchedEffect(overlay, activity, playing, drawer) {
        if(overlay && playing && !drawer) {
            delay(6500)
            overlay = false
        }
    }
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { playerRootFocusRequester.requestFocus() }
    }
    LaunchedEffect(overlay, drawer, miniMode) {
        delay(120)
        when {
            drawer -> runCatching { drawerFirstFocusRequester.requestFocus() }
                .onFailure { runCatching { playerRootFocusRequester.requestFocus() } }
            overlay && !miniMode -> runCatching { controlsFirstFocusRequester.requestFocus() }
                .onFailure { runCatching { playerRootFocusRequester.requestFocus() } }
            else -> runCatching { playerRootFocusRequester.requestFocus() }
        }
    }
    BackHandler {
        when {
            drawer -> drawer = false
            overlay -> overlay = false
            miniMode -> { miniMode = false; overlay = true }
            splitMode -> { splitMode = false; secondaryPlayer.pause(); overlay = true }
            else -> {
                // Bölüm kapatıldığında her iki ses akışı da durdurulur ve kaynak bırakılır.
                exitPlayerPlayback()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(themeColor(Color(0xFF07111C), LocalTheme.current))
        .focusRequester(playerRootFocusRequester)
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

            // Kanal ve medya tuşları, menü açıkken de çalışır.
            when (event.key) {
                Key.ChannelUp -> {
                    if (entry.kind != "live") return@onPreviewKeyEvent false
                    channels.getOrNull(channelIndex + 1)?.let(onSelect)
                    overlay = true
                    activity++
                    return@onPreviewKeyEvent true
                }
                Key.ChannelDown -> {
                    if (entry.kind != "live") return@onPreviewKeyEvent false
                    channels.getOrNull(channelIndex - 1)?.let(onSelect)
                    overlay = true
                    activity++
                    return@onPreviewKeyEvent true
                }
                Key.MediaNext -> {
                    if (entry.kind == "live") channels.getOrNull(channelIndex + 1)?.let(onSelect)
                    else playableEntries.getOrNull(playbackIndex + 1)?.let(onSelect)
                    overlay = true
                    activity++
                    return@onPreviewKeyEvent true
                }
                Key.MediaPrevious -> {
                    if (entry.kind == "live") channels.getOrNull(channelIndex - 1)?.let(onSelect)
                    else playableEntries.getOrNull(playbackIndex - 1)?.let(onSelect)
                    overlay = true
                    activity++
                    return@onPreviewKeyEvent true
                }
                Key.MediaPlayPause -> {
                    if (playing) player.pause() else player.play()
                    overlay = true
                    activity++
                    return@onPreviewKeyEvent true
                }
                Key.MediaPlay -> { player.play(); overlay = true; activity++; return@onPreviewKeyEvent true }
                Key.MediaPause, Key.MediaStop -> { player.pause(); overlay = true; activity++; return@onPreviewKeyEvent true }
                Key.MediaFastForward -> { if (entry.kind != "live") seekBy(30_000L); return@onPreviewKeyEvent true }
                Key.MediaRewind -> { if (entry.kind != "live") seekBy(-30_000L); return@onPreviewKeyEvent true }
                else -> Unit
            }

            if (drawer || overlay) {
                if (event.key == Key.Menu || event.key == Key.Info) {
                    drawer = !drawer
                    overlay = true
                    activity++
                    true
                } else false
            } else when(event.key) {
                Key.DirectionUp, Key.DirectionDown -> {
                    if (entry.kind == "live") {
                        val step = if (event.key == Key.DirectionDown) 1 else -1
                        channels.getOrNull(channelIndex + step)?.let(onSelect)
                        overlay = true
                        activity++
                    } else {
                        overlay = true
                        activity++
                    }
                    true
                }
                Key.DirectionLeft -> {
                    if(splitMode) { activePane = 0; activity++ }
                    else if(entry.kind != "live" || player.isCurrentMediaItemSeekable) seekBy(-10_000L)
                    else { drawer = true; overlay = true; drawerGroup = "Tümü"; activity++ }
                    true
                }
                Key.DirectionRight -> {
                    if(splitMode) { activePane = 1; activity++ }
                    else if(entry.kind != "live" || player.isCurrentMediaItemSeekable) seekBy(10_000L)
                    else { overlay = true; activity++ }
                    true
                }
                Key.DirectionCenter, Key.Enter -> {
                    if(miniMode) miniMode = false
                    overlay = true
                    activity++
                    true
                }
                Key.Menu, Key.Info -> { overlay = true; drawer = true; drawerGroup = "Tümü"; activity++; true }
                else -> false
            }
        }
        .focusable()) {
        val exoPlayer = player
        if(miniMode) {
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                    Text("KÜÇÜK OYNATICI", color=Color.White, fontSize=15.sp, fontWeight=FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    CinemaAction("TAM EKRAN", Icons.Rounded.Fullscreen, accent) { miniMode=false; overlay=true; activity++ }
                    CinemaAction("KAPAT", Icons.Rounded.Close, accent) { miniMode=false; exitPlayerPlayback() }
                }
                Spacer(Modifier.height(12.dp))
                Text("Oynatma devam ederken içeriklere göz at", color=Color(0xFF9DAFC1), fontSize=11.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.focusRestorer(), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    items(entries.filter { it.streamUrl.isNotBlank() && it.id != entry.id }, key={it.sourceId+"|"+it.id}) { item ->
                        Row(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha=.06f)).clickable { onSelect(item); miniMode=false; overlay=true }
                            .padding(horizontal=12.dp), verticalAlignment=Alignment.CenterVertically) {
                            Icon(if(item.kind=="live") Icons.Rounded.LiveTv else Icons.Rounded.Movie, null, tint=accent)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, color=Color.White, fontSize=12.sp, maxLines=1, overflow=TextOverflow.Ellipsis)
                                Text(item.group.ifBlank { item.kind.uppercase() }, color=Color(0xFF91A2B8), fontSize=9.sp)
                            }
                            Text("AÇ", color=accent, fontSize=10.sp, fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    resizeMode = when(aspect) {
                        1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    setPlayer(exoPlayer)
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.setPlayer(exoPlayer)
                view.resizeMode = when(aspect) {
                    1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = (when {
                miniMode -> Modifier.align(Alignment.TopEnd).padding(16.dp).offset(miniOffsetX.dp, miniOffsetY.dp)
                    .fillMaxWidth(.42f).aspectRatio(16f/9f).clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha=.55f), RoundedCornerShape(14.dp))
                    .pointerInput(Unit) { detectDragGestures { change, drag -> change.consume(); miniOffsetX += drag.x / density; miniOffsetY += drag.y / density } }
                splitMode -> Modifier.align(Alignment.CenterStart).fillMaxWidth(.5f).fillMaxHeight()
                else -> Modifier.fillMaxSize()
            }).pointerInput(entry.kind, channelIndex) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            totalDrag += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (kotlin.math.abs(totalDrag) > 80f) {
                                if (entry.kind == "live") {
                                    val target = if (totalDrag < 0f) channelIndex + 1 else channelIndex - 1
                                    channels.getOrNull(target)?.let(onSelect)
                                } else {
                                    val offset = if (totalDrag < 0f) 30_000L else -30_000L
                                    val target = (player.currentPosition + offset).coerceAtLeast(0L)
                                    player.seekTo(if (player.duration > 0L) target.coerceAtMost(player.duration) else target)
                                }
                                overlay = true
                                activity++
                            }
                            totalDrag = 0f
                        },
                        onDragCancel = { totalDrag = 0f }
                    )
                }
                .pointerInput(entry.kind) {
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            totalDrag += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (kotlin.math.abs(totalDrag) > 70f) {
                                drawer = true
                                overlay = true
                                drawerGroup = "Tümü"
                                activity++
                            }
                            totalDrag = 0f
                        },
                        onDragCancel = { totalDrag = 0f }
                    )
                }
                .pointerInput(entry.kind, mediaDuration) {
                    detectTapGestures(
                        onTap = {
                            if(miniMode) miniMode = false
                            overlay = true
                            activity++
                        },
                        onLongPress = {
                            drawer = true
                            overlay = true
                            drawerGroup = "Tümü"
                            activity++
                        },
                        onDoubleTap = { point ->
                            if (entry.kind != "live") {
                                val forward = point.x >= size.width / 2f
                                val offset = if (forward) 10_000L else -10_000L
                                seekBy(offset)
                            }
                        }
                    )
                }
        )
        if(splitMode && secondaryEntry != null) {
            AndroidView(factory = { ctx -> PlayerView(ctx).apply { useController=false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING); setPlayer(secondaryPlayer); keepScreenOn=true } },
                update = { it.setPlayer(secondaryPlayer) },
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(.5f).fillMaxHeight()
                    .border(if(activePane==1) 3.dp else 1.dp, if(activePane==1) accent else Color.White.copy(alpha=.3f))
                    .clickable { activePane=1 })
        }
        if(splitMode) {
            Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(.5f).fillMaxHeight()
                .border(if(activePane==0) 3.dp else 1.dp, if(activePane==0) accent else Color.White.copy(alpha=.3f))
                .clickable { activePane=0 })
        }
        AnimatedVisibility(visible = overlay && !miniMode, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(130.dp).align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.88f), Color.Transparent))))
                Box(Modifier.fillMaxWidth().height(180.dp).align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha=.94f)))))
                Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Color(0xFFFF535D)))
                                Text(if(entry.kind == "live") "CANLI YAYIN" else "ŞİMDİ OYNATILIYOR", color = Color(0xFFFF727B), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                            }
                            Text(entry.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.group.ifBlank { source?.name ?: "HayalOS Player" }, color = Color(0xFFB5C2D1), fontSize = 11.sp)
                        }
                        CinemaAction("KANAL LİSTESİ", Icons.Rounded.ViewList, accent,
                            modifier = Modifier.focusRequester(controlsFirstFocusRequester)) { drawer = !drawer; activity++ }
                        CinemaAction(if(miniMode) "TAM EKRAN" else "KÜÇÜLT", if(miniMode) Icons.Rounded.Fullscreen else Icons.Rounded.PictureInPictureAlt, accent) { miniMode = !miniMode; drawer=false; overlay=!miniMode; activity++ }
                        CinemaAction(if(splitMode) "TEK EKRAN" else "ÇİFT EKRAN", Icons.Rounded.ViewQuilt, accent) {
                            if(!splitMode) {
                                secondaryEntry = secondaryCandidates.firstOrNull()
                                splitMode = secondaryCandidates.isNotEmpty()
                                activePane = 0
                            } else { splitMode=false; secondaryPlayer.pause() }
                            activity++
                        }
                        CinemaAction(if(favorite) "FAVORİDE" else "FAVORİ", if(favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, accent) {
                            onFavorite(entry.id, entry.sourceId); activity++
                        }
                        CinemaAction("GERİ", Icons.Rounded.ArrowBack, accent) { exitPlayerPlayback() }
                    }
                    Spacer(Modifier.weight(1f))
                    if(entry.kind != "live" && mediaDuration > 0L) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(themeColor(Color(0xB9101926), LocalTheme.current)).padding(horizontal=14.dp, vertical=8.dp),
                            verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text(formatPlayerTime(currentPosition), color=Color.White, fontSize=9.sp, fontWeight=FontWeight.Bold)
                            Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha=.14f))
                                .pointerInput(mediaDuration) {
                                    detectTapGestures { point ->
                                        if(mediaDuration > 0L) {
                                            val ratio = (point.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            player.seekTo((mediaDuration * ratio).toLong())
                                            seekFeedback = formatPlayerTime((mediaDuration * ratio).toLong())
                                            activity++
                                        }
                                    }
                                }, contentAlignment=Alignment.CenterStart) {
                                Box(Modifier.fillMaxWidth((currentPosition.toFloat()/mediaDuration.toFloat()).coerceIn(0f,1f))
                                    .height(4.dp).clip(RoundedCornerShape(4.dp)).background(accent))
                            }
                            Text(formatPlayerTime(mediaDuration), color=Color(0xFFB5C2D1), fontSize=9.sp)
                        }
                    }
                    if(splitMode && secondaryEntry != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            CinemaAction("SOL SES", Icons.Rounded.VolumeUp, accent) { activePane=0; activity++ }
                            CinemaAction("SAĞ SES", Icons.Rounded.VolumeUp, accent) { activePane=1; activity++ }
                            CinemaAction("DİĞER YAYIN", Icons.Rounded.SwapHoriz, accent) {
                                secondaryEntry = secondaryCandidates.firstOrNull { it.id != secondaryEntry?.id }
                                activity++
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).clip(RoundedCornerShape(20.dp))
                        .background(themeColor(Color(0xD9101926), LocalTheme.current)).border(1.dp, Color.White.copy(alpha=.12f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CinemaAction("ÖNCEKİ", Icons.Rounded.SkipPrevious, accent) {
                            if (entry.kind == "live") {
                                if(channelIndex > 0) onSelect(channels[channelIndex - 1])
                            } else playableEntries.getOrNull(playbackIndex - 1)?.let(onSelect)
                            activity++
                        }
                        CinemaAction(if(playing) "DURAKLAT" else "OYNAT", if(playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent) {
                            if(playing) player.pause() else player.play(); activity++
                        }
                        CinemaAction("SONRAKİ", Icons.Rounded.SkipNext, accent) {
                            if (entry.kind == "live") {
                                if(channelIndex >= 0 && channelIndex < channels.lastIndex) onSelect(channels[channelIndex + 1])
                            } else playableEntries.getOrNull(playbackIndex + 1)?.let(onSelect)
                            activity++
                        }
                        if(entry.kind != "live") {
                            CinemaAction("10 SN GERİ", Icons.Rounded.Replay10, accent) {
                                player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)); activity++
                            }
                            CinemaAction("10 SN İLERİ", Icons.Rounded.Forward10, accent) {
                                player.seekTo((player.currentPosition + 10_000L).coerceAtMost(player.duration.coerceAtLeast(0L))); activity++
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        CinemaAction("SES", Icons.Rounded.AudioFile, accent) {
                            runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }; activity++
                        }
                        CinemaAction("ALTYAZI", Icons.Rounded.Subtitles, accent) {
                            runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).build().show() }; activity++
                        }
                        CinemaAction("KALİTE", Icons.Rounded.HighQuality, accent) {
                            runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).build().show() }; activity++
                        }
                        CinemaAction("GÖRÜNTÜ", Icons.Rounded.AspectRatio, accent) {
                            aspect = (aspect + 1) % 3; activity++
                        }
                        CinemaAction(if(muted) "SESSİZ" else "SESSİZLEŞTİR", if(muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, accent) {
                            muted = !muted; player.volume = if(muted) 0f else 1f; activity++
                        }
                        CinemaAction("SES −", Icons.Rounded.VolumeDown, accent) {
                            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0); activity++
                        }
                        CinemaAction("SES +", Icons.Rounded.VolumeUp, accent) {
                            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0); activity++
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if(seekFeedback.isNotBlank()) seekFeedback else if(player.isLoading) "Yayın yükleniyor…" else if(playing) "Oynatılıyor" else "Duraklatıldı",
                            color = if(seekFeedback.isNotBlank()) accent else Color.White.copy(alpha=.7f), fontSize = 10.sp)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (entry.kind == "live") "Kumanda: OK kontrol • ↑/↓ kanal menüsü • ←/→ destekleniyorsa sar | Dokunmatik: yukarı/aşağı kaydır menü, yatay kaydır kanal"
                            else "Kumanda: OK kontrol • ←/→ 10 sn sar | Dokunmatik: çift dokun ±10 sn, yatay kaydır ±30 sn, dikey kaydır kanal menüsü",
                            color = Color.White.copy(alpha=.55f), fontSize = 9.sp
                        )
                    }
                }

                if(entry.kind == "live") {
                    Column(Modifier.align(Alignment.CenterEnd).padding(end=18.dp, top=104.dp, bottom=130.dp)
                        .width(154.dp).clip(RoundedCornerShape(18.dp))
                        .background(themeColor(Color(0xD90B1422), LocalTheme.current))
                        .border(1.dp,Color.White.copy(alpha=.14f),RoundedCornerShape(18.dp))
                        .padding(9.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        Text("OYNATICI KONTROLLER",color=Color(0xFF9FB0C4),fontSize=8.sp,fontWeight=FontWeight.Black)
                        CinemaAction("SES DİLİ",Icons.Rounded.AudioFile,accent,Modifier.fillMaxWidth()) {
                            runCatching { TrackSelectionDialogBuilder(context,"Ses dili",player,C.TRACK_TYPE_AUDIO).build().show() }; activity++
                        }
                        CinemaAction("ALTYAZI",Icons.Rounded.Subtitles,accent,Modifier.fillMaxWidth()) {
                            runCatching { TrackSelectionDialogBuilder(context,"Altyazı",player,C.TRACK_TYPE_TEXT).build().show() }; activity++
                        }
                        CinemaAction("KALİTE",Icons.Rounded.HighQuality,accent,Modifier.fillMaxWidth()) {
                            runCatching { TrackSelectionDialogBuilder(context,"Görüntü kalitesi",player,C.TRACK_TYPE_VIDEO).build().show() }; activity++
                        }
                        CinemaAction("GÖRÜNTÜ ORANI",Icons.Rounded.AspectRatio,accent,Modifier.fillMaxWidth()) { aspect=(aspect+1)%3; activity++ }
                        CinemaAction(if(muted) "SESİ AÇ" else "SESSİZ",if(muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,accent,Modifier.fillMaxWidth()) {
                            muted=!muted; player.volume=if(muted) 0f else 1f; activity++
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            CinemaAction("SES −",Icons.Rounded.VolumeDown,accent,Modifier.weight(1f)) { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_LOWER,0); activity++ }
                            CinemaAction("SES +",Icons.Rounded.VolumeUp,accent,Modifier.weight(1f)) { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,AudioManager.ADJUST_RAISE,0); activity++ }
                        }
                        Text("YAYIN KAYNAĞI",color=Color(0xFF9FB0C4),fontSize=8.sp,fontWeight=FontWeight.Black)
                        Text(source?.name ?: entry.sourceId.ifBlank { "Varsayılan kaynak" },color=Color.White,fontSize=9.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        entries.filter { it.kind=="live" && it.streamUrl.isNotBlank() }.distinctBy { it.sourceId }
                            .filter { it.sourceId.isNotBlank() }.forEach { sourceEntry ->
                                LiveSourcePill(sourceEntry.sourceId,sourceEntry.sourceId==entry.sourceId,accent) {
                                    channels.firstOrNull { it.sourceId==sourceEntry.sourceId }?.let(onSelect)
                                    drawer=true; overlay=true; activity++
                                }
                            }
                    }
                }
                AnimatedVisibility(drawer, enter = fadeIn(), exit = fadeOut()) {
                    Row(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.10f)), horizontalArrangement = Arrangement.Start) {
                        BoxWithConstraints(Modifier.fillMaxHeight()) {
                        Column(Modifier.width(if (maxWidth < 500.dp) maxWidth * .84f else 340.dp).fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                            .background(themeColor(Color(0xD90C1522), LocalTheme.current))
                            .border(1.dp, Color.White.copy(alpha=.16f), RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                            .padding(15.dp)) {
                            Text("KANAL GEZGİNİ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("${drawerChannels.size} / ${channels.size} kanal", color = Color(0xFF91A2B8), fontSize = 10.sp)
                            Spacer(Modifier.height(9.dp))
                            BasicTextField(
                                value = drawerSearch,
                                onValueChange = { drawerSearch = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp),
                                decorationBox = { inner ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha=.07f)).padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Search, null, tint=Color(0xFF91A2B8), modifier=Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Box(Modifier.weight(1f)) {
                                            if(drawerSearch.isBlank()) Text("Kanal veya kategori ara", color=Color(0xFF718399), fontSize=11.sp)
                                            inner()
                                        }
                                    }
                                }
                            )
                            Spacer(Modifier.height(9.dp))
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                drawerGroups.forEach { category ->
                                    val activeCategory = drawerGroup == category
                                    Box(Modifier.clip(RoundedCornerShape(50))
                                        .background(if(activeCategory) accent.copy(alpha=.24f) else Color.White.copy(alpha=.055f))
                                        .border(if(activeCategory) 1.dp else .6.dp,
                                            if(activeCategory) accent.copy(alpha=.85f) else Color.White.copy(alpha=.16f), RoundedCornerShape(50))
                                        .clickable {
                                            drawerGroup = category
                                            drawerFavoritesOnly = category == "Favoriler"
                                        }
                                        .padding(horizontal=12.dp, vertical=8.dp)) {
                                        Text(category.uppercase(), color=if(activeCategory) Color.White else Color(0xFFB8C5D3),
                                            fontSize=9.sp, fontWeight=FontWeight.Bold, maxLines=1)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(Modifier.focusRestorer(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                items(drawerChannels, key = { it.sourceId + "|" + it.id }) { channel ->
                                    val selected = channel.id == entry.id && channel.sourceId == entry.sourceId
                                    val epgKey = channel.epgId.ifBlank { channel.name.trim() }
                                    val now = System.currentTimeMillis()
                                    val current = programs.firstOrNull { it.channelId.equals(epgKey, true) && now >= it.startMillis && now < it.endMillis }
                                    val upcoming = programs.filter { it.channelId.equals(epgKey, true) && it.startMillis >= (current?.endMillis ?: now) }
                                        .minByOrNull { it.startMillis }
                                    Row(Modifier.then(if (channel == drawerChannels.firstOrNull()) Modifier.focusRequester(drawerFirstFocusRequester) else Modifier)
                                        .fillMaxWidth().height(62.dp).clip(RoundedCornerShape(9.dp))
                                        .background(if(selected) accent.copy(alpha=.22f) else Color.White.copy(alpha=.045f))
                                        .border(if(selected) 1.5.dp else 0.dp, if(selected) accent else Color.Transparent, RoundedCornerShape(9.dp))
                                        .onFocusChanged { if(it.isFocused) { overlay = true; activity++ } }
                                        .clickable { onSelect(channel); drawer = true; overlay = true; activity++ }
                                        .padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(7.dp)).background(themeColor(Color(0xFF08121D), LocalTheme.current)),
                                            contentAlignment = Alignment.Center) {
                                            if(channel.logo.isNotBlank()) coil.compose.AsyncImage(channel.logo, channel.name, Modifier.fillMaxSize().padding(3.dp))
                                            else Icon(Icons.Rounded.LiveTv, null, tint=accent, modifier=Modifier.size(18.dp))
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(channel.name, color = Color.White, fontSize = 11.sp,
                                                fontWeight = if(selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow=TextOverflow.Ellipsis)
                                            Text(current?.title ?: channel.group.ifBlank { "Program bilgisi yok" },
                                                color = if(current != null) accent else Color(0xFF91A2B8), fontSize = 8.sp,
                                                maxLines = 1, overflow=TextOverflow.Ellipsis)
                                            if(upcoming != null) Text("Sonraki: ${upcoming.title}", color=Color(0xFF8195AA),
                                                fontSize=7.sp, maxLines=1, overflow=TextOverflow.Ellipsis)
                                        }
                                        if(IptvVault.isFavorite(favorites, channel.id, channel.sourceId))
                                            Icon(Icons.Rounded.Favorite, null, tint=Color(0xFFFFD36F), modifier=Modifier.size(13.dp))
                                        if(selected) Icon(Icons.Rounded.Equalizer, null, tint=accent, modifier=Modifier.size(15.dp))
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
private fun CinemaAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(if(focused) accent.copy(alpha=.22f) else Color.White.copy(alpha=.07f))
        .border(if(focused) 2.dp else 1.dp, if(focused) accent else Color.White.copy(alpha=.1f), RoundedCornerShape(12.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick)
        .heightIn(min = 48.dp).padding(horizontal = 11.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = if(focused) accent else Color.White, modifier = Modifier.size(19.dp))
        Text(label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000L
    return "%02d:%02d".format(seconds / 60L, seconds % 60L)
}
@Composable
private fun LiveSourcePill(label:String,selected:Boolean,accent:Color,onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
        .background(if(selected) accent.copy(alpha=.2f) else Color.White.copy(alpha=.045f))
        .border(1.dp,if(selected) accent else Color.White.copy(alpha=.08f),RoundedCornerShape(8.dp))
        .clickable(onClick=onClick).padding(horizontal=8.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Icon(Icons.Rounded.Storage,null,tint=if(selected) accent else Color(0xFF9FB0C4),modifier=Modifier.size(12.dp))
        Spacer(Modifier.width(6.dp))
        Text(label.take(18),color=Color.White,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

