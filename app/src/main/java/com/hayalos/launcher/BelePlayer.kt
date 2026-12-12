@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.MimeTypes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun BelePlayerScreen(
    entry: IptvEntry,
    entries: List<IptvEntry>,
    source: IptvSource?,
    programs: List<IptvProgram>,
    favorites: Set<String>,
    onFavorite: (String, String) -> Unit,
    onSelect: (IptvEntry) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val playerScope = rememberCoroutineScope()
    val accent = LocalTheme.current.hues.a
    var controls by remember { mutableStateOf(true) }
    val playerFocusRequester = remember { FocusRequester() }
    val controlsFocusRequester = remember { FocusRequester() }
    val drawerFocusRequester = remember { FocusRequester() }
    var channelDrawer by remember { mutableStateOf(false) }
    var drawerSearch by remember { mutableStateOf("") }
    var drawerFavoritesOnly by remember { mutableStateOf(false) }
    var drawerGroup by remember { mutableStateOf("Tümü") }
    var multiMode by remember { mutableStateOf(false) }
    val secondaryEntries = remember { mutableStateListOf<IptvEntry>() }
    val secondaryPlayers = remember { mutableStateMapOf<String, ExoPlayer>() }
    val secondaryMuted = remember { mutableStateMapOf<String, Boolean>() }
    val radioChannel = remember(entry) { (entry.name + " " + entry.group).contains(Regex("(?i)radio|radyo|fm|am")) }
    var radioBlackout by remember { mutableStateOf(context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE).getBoolean("radio_blackout", true)) }
    var info by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE).getInt("sleep_timer", 0)) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var aspect by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var errorText by remember { mutableStateOf("") }
    var backupDialog by remember { mutableStateOf(false) }
    var backupText by remember(entry.sourceId, entry.id) {
        mutableStateOf(context.getSharedPreferences("hayalos_iptv_alternates", android.content.Context.MODE_PRIVATE)
            .getString(entry.sourceId + "|" + entry.id, "").orEmpty())
    }
    val alternatePrefs = remember(context) { context.getSharedPreferences("hayalos_iptv_alternates", android.content.Context.MODE_PRIVATE) }
    val lastWorkingKey = remember(entry.sourceId, entry.id) { "last_working|" + entry.sourceId + "|" + entry.id }
    var lastWorkingUrl by remember(entry.sourceId, entry.id) { mutableStateOf(alternatePrefs.getString(lastWorkingKey, "").orEmpty()) }
    val backupUrls = remember(entry.sourceId, entry.id, entry.streamUrl, backupText, lastWorkingUrl) {
        val configured = listOf(entry.streamUrl) + backupText.lineSequence().map { it.trim() }
            .filter { it.startsWith("https://", true) || it.startsWith("http://", true) }
            .filter { it != entry.streamUrl }.distinct().take(5)
        if (lastWorkingUrl in configured) listOf(lastWorkingUrl) + configured.filterNot { it == lastWorkingUrl } else configured
    }
    var fallbackIndex by remember(entry.sourceId, entry.id) { mutableIntStateOf(0) }
    var reconnectAttempts by remember(entry.sourceId, entry.id) { mutableIntStateOf(0) }
    var playbackSpeed by remember(entry.sourceId, entry.id) { mutableFloatStateOf(1f) }
    val youtubeVideoId = remember(entry.streamUrl) { extractYouTubeVideoId(entry.streamUrl) }
    var youtubePlayer by remember(entry.id) { mutableStateOf<YouTubePlayer?>(null) }
    var youtubeSecond by remember(entry.id) { mutableFloatStateOf(0f) }
    var youtubePlaying by remember(entry.id) { mutableStateOf(false) }
    val liveChannels = remember(entries, entry.sourceId) { entries.filter { it.kind == "live" && it.streamUrl.isNotBlank() && it.sourceId == entry.sourceId } }
    val index = liveChannels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val currentProgram = remember(entry, programs, clock) {
        programs.firstOrNull { p ->
            epgMatchesChannel(entry, p) && clock >= p.startMillis && clock < p.endMillis
        }
    }
    val nextProgram = remember(entry, programs, currentProgram, clock) {
        programs.filter { p ->
            epgMatchesChannel(entry, p) && p.startMillis >= (currentProgram?.endMillis ?: clock)
        }.minByOrNull { it.startMillis }
    }
    val selector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguages(*IptvPreferences.preferredAudioLanguages(context).toTypedArray())
                    .setPreferredTextLanguages(*IptvPreferences.preferredTextLanguages(context).toTypedArray())
                    .build()
            )
        }
    }
    val bufferProfile = remember(context) { IptvPreferences.bufferProfile(context) }
    val player = remember(context, source?.id, source?.userAgent, source?.referer, bufferProfile) {
        val headers = source?.let { IptvRepository.requestHeaders(it) }.orEmpty()
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(source?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS IPTV/1.0")
            .setConnectTimeoutMs(((source?.timeoutSeconds ?: 20).coerceIn(5, 60)) * 1000)
            .setReadTimeoutMs(((source?.timeoutSeconds ?: 20).coerceIn(5, 60)) * 1000)
            .setDefaultRequestProperties(headers)
        val buffer = when (bufferProfile) {
            "fast" -> intArrayOf(3000, 15000, 500, 1200)
            "stable" -> intArrayOf(15000, 90000, 2500, 5000)
            else -> intArrayOf(8000, 45000, 1000, 2500)
        }
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(buffer[0], buffer[1], buffer[2], buffer[3]).build()
        ExoPlayer.Builder(context).setTrackSelector(selector).setLoadControl(load)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .build()
    }
    DisposableEffect(player, entry.sourceId, entry.id, backupUrls) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_READY) {
                    reconnectAttempts = 0
                    val activeUrl = player.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
                    if (activeUrl.isNotBlank() && activeUrl != lastWorkingUrl) {
                        lastWorkingUrl = activeUrl
                        alternatePrefs.edit().putString(lastWorkingKey, activeUrl).apply()
                    }
                    errorText = ""
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                if (IptvPreferences.autoReconnect(context) && reconnectAttempts < 2) {
                    reconnectAttempts += 1
                    errorText = "Yayın kesildi. Yeniden bağlanılıyor… (${reconnectAttempts}/2)"
                    val retryNumber = reconnectAttempts
                    playerScope.launch {
                        delay(if (retryNumber == 1) 900L else 1800L)
                        player.prepare()
                        player.playWhenReady = true
                    }
                } else if (fallbackIndex < backupUrls.lastIndex) {
                    reconnectAttempts = 0
                    fallbackIndex += 1
                    errorText = "Yayın bağlantısı başarısız. Yedek ${fallbackIndex}/${backupUrls.lastIndex} deneniyor…"
                    player.setMediaItem(MediaItem.fromUri(backupUrls[fallbackIndex]))
                    player.prepare()
                    player.playWhenReady = true
                } else {
                    errorText = "Yayın açılamadı. ${error.errorCodeName}"
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(entry.streamUrl, youtubeVideoId) {
        fallbackIndex = 0
        reconnectAttempts = 0
        errorText = ""
        if (youtubeVideoId != null) { player.stop(); player.clearMediaItems(); return@LaunchedEffect }
        val path = runCatching { android.net.Uri.parse(entry.streamUrl).path.orEmpty() }.getOrDefault("")
        val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = when (ext) {
            "m3u8" -> MimeTypes.APPLICATION_M3U8
            "mpd" -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        player.setMediaItem(MediaItem.Builder().setUri(backupUrls.first()).apply { if (mime != null) setMimeType(mime) }.build())
        player.prepare()
        player.playWhenReady = IptvPreferences.autoPlay(context)
    }
    LaunchedEffect(Unit) {
        while (true) { clock = System.currentTimeMillis(); delay(30000) }
    }
    LaunchedEffect(controls, entry.id, channelDrawer, info, sleepDialog) {
        if (!controls && !channelDrawer && !info && !sleepDialog) {
            runCatching { playerFocusRequester.requestFocus() }
        }
        if (channelDrawer) {
            delay(80)
            runCatching { drawerFocusRequester.requestFocus() }
        }
        if (controls && !channelDrawer && !info && !sleepDialog) {
            delay(80)
            runCatching { controlsFocusRequester.requestFocus() }
            val timeoutSeconds = IptvPreferences.controlsTimeoutSeconds(context)
            if (timeoutSeconds > 0) {
                delay(timeoutSeconds * 1000L)
                controls = false
            }
        }
    }
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60000L)
            if (youtubeVideoId != null) youtubePlayer?.pause() else player.pause()
            sleepMinutes = 0
            context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE).edit().putInt("sleep_timer", 0).apply()
            controls = true
        }
    }
    fun addSecondary(item: IptvEntry) {
        if (item.id == entry.id && item.sourceId == entry.sourceId) return
        if (secondaryPlayers.containsKey(item.sourceId + "|" + item.id)) return
        if (secondaryPlayers.size >= 3) return
        val headers = source?.let { IptvRepository.requestHeaders(it) }.orEmpty()
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(source?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS IPTV/1.0")
            .setDefaultRequestProperties(headers)
        val extra = ExoPlayer.Builder(context)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .build()
        extra.setMediaItem(MediaItem.fromUri(item.streamUrl))
        extra.prepare()
        extra.playWhenReady = true
        val key = item.sourceId + "|" + item.id
        secondaryPlayers[key] = extra
        secondaryMuted[key] = false
        secondaryEntries.add(item)
    }
    fun removeSecondary(item: IptvEntry) {
        val key = item.sourceId + "|" + item.id
        secondaryPlayers.remove(key)?.release()
        secondaryMuted.remove(key)
        secondaryEntries.removeAll { it.sourceId == item.sourceId && it.id == item.id }
    }
    DisposableEffect(youtubePlayer) {
        val active = youtubePlayer
        val listener = object : AbstractYouTubePlayerListener() {
            override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) { youtubeSecond = second }
            override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                youtubePlaying = state == PlayerConstants.PlayerState.PLAYING
            }
        }
        active?.addListener(listener)
        onDispose { active?.removeListener(listener) }
    }
    DisposableEffect(player) { onDispose {
        player.release()
        secondaryPlayers.values.forEach { it.release() }
        secondaryPlayers.clear()
        secondaryMuted.clear()
    } }
    BackHandler { if (channelDrawer || info || sleepDialog) { channelDrawer = false; info = false; sleepDialog = false } else onBack() }

    val keyModifier = Modifier.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        if (controls) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionUp -> { if (liveChannels.isNotEmpty() && index > 0) onSelect(liveChannels[index - 1]); controls = true; true }
            Key.DirectionDown -> { if (liveChannels.isNotEmpty() && index >= 0 && index < liveChannels.lastIndex) onSelect(liveChannels[index + 1]); controls = true; true }
            Key.DirectionLeft -> { if (youtubeVideoId != null) youtubePlayer?.seekTo((youtubeSecond - 10f).coerceAtLeast(0f)) else player.seekTo((player.currentPosition - 10000).coerceAtLeast(0)); controls = true; true }
            Key.DirectionRight -> { if (youtubeVideoId != null) youtubePlayer?.seekTo(youtubeSecond + 10f) else player.seekTo(if (player.duration > 0) (player.currentPosition + 10000).coerceAtMost(player.duration) else player.currentPosition + 10000); controls = true; true }
            Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> { controls = !controls; true }
            Key.Back -> { onBack(); true }
            else -> false
        }
    }

    val activePlayer = player
    Box(Modifier.fillMaxSize().background(Color.Black).then(keyModifier).focusRequester(playerFocusRequester).focusable()) {
        if (youtubeVideoId != null) {
            YouTubeStreamSurface(
                videoId = youtubeVideoId,
                autoPlay = IptvPreferences.autoPlay(context),
                onPlayerReady = { youtubePlayer = it },
                onPlayerError = { errorText = it },
                onTap = { controls = !controls }
            )
        } else AndroidView(factory = { viewContext ->
            PlayerView(viewContext).apply {
                useController = false
                resizeMode = aspect
                this.player = activePlayer
            }
        }, update = { view ->
            view.player = activePlayer
            view.resizeMode = aspect
        }, modifier = Modifier.fillMaxSize().pointerInput(player, radioChannel) {
            if (!radioChannel) detectTapGestures(
                onLongPress = {
                    playbackSpeed = 2f
                    player.setPlaybackParameters(PlaybackParameters(2f))
                    controls = true
                },
                onPress = {
                    tryAwaitRelease()
                    if (playbackSpeed == 2f) {
                        playbackSpeed = 1f
                        player.setPlaybackParameters(PlaybackParameters(1f))
                    }
                }
            )
        })
        if (radioChannel && radioBlackout) {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(48.dp))
                    Text(entry.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Text("RADYO YAYINI", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (multiMode && secondaryEntries.isNotEmpty()) {
            Column(Modifier.align(Alignment.TopEnd).padding(top = 112.dp, end = 18.dp).width(224.dp)
                .background(Color(0xD9101824), RoundedCornerShape(10.dp)).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                secondaryEntries.toList().forEach { item ->
                    val extra = secondaryPlayers[item.sourceId + "|" + item.id]
                    if (extra != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        AndroidView(factory = { viewContext -> PlayerView(viewContext).apply {
                            useController = false
                            this.player = extra
                        } }, update = { it.player = extra }, modifier = Modifier.width(148.dp).height(84.dp))
                        Column(Modifier.weight(1f).padding(start = 5.dp)) {
                            Text(item.name, color = Color.White, fontSize = 8.sp, maxLines = 2)
                            TextButton(onClick = {
                                val key = item.sourceId + "|" + item.id
                                val muted = secondaryMuted[key] == true
                                secondaryMuted[key] = !muted
                                extra.volume = if (muted) 1f else 0f
                            }) { Text(if (secondaryMuted[item.sourceId + "|" + item.id] == true) "SES AÇ" else "SESSİZ", color = accent, fontSize = 8.sp) }
                            TextButton(onClick = { onSelect(item); removeSecondary(item) }) {
                                Text("ANA EKRAN", color = Color.White, fontSize = 8.sp)
                            }
                            TextButton(onClick = { removeSecondary(item) }) { Text("KALDIR", color = Color(0xFFFF8A80), fontSize = 8.sp) }
                        }
                    }
                }
                Text("Eşzamanlı yayın: " + (secondaryEntries.size + 1), color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (controls) {
            Column(Modifier.align(Alignment.TopStart).fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xD9000000), Color.Transparent)))
                .padding(horizontal = 24.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("HAYALOS TV", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Spacer(Modifier.weight(1f))
                    Text("CANLI", color = Color(0xFFFF655E), fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                Text(entry.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Şimdi: " + (currentProgram?.title ?: "Program bilgisi bulunmuyor"), color = Color.White, fontSize = 10.sp, maxLines = 1)
                Text("Sonra: " + (nextProgram?.title ?: "—"), color = Color.White.copy(.75f), fontSize = 9.sp, maxLines = 1)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(horizontal = 20.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerButton("ÖNCEKİ", focusRequester = controlsFocusRequester) { if (index > 0) onSelect(liveChannels[index - 1]) }
                    PlayerButton("KANALLAR") { drawerSearch = ""; multiMode = false; channelDrawer = true }
                    PlayerButton("ÇOKLU EKRAN") { drawerSearch = ""; multiMode = true; channelDrawer = true }
                    PlayerButton("SONRAKİ") { if (index >= 0 && index < liveChannels.lastIndex) onSelect(liveChannels[index + 1]) }
                    PlayerButton(if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) "★ FAVORİ" else "☆ FAVORİ") { onFavorite(entry.id, entry.sourceId) }
                    PlayerButton("BİLGİ") { info = true }
                    PlayerButton("YEDEK LİNK") { backupDialog = true }
                    if (radioChannel) PlayerButton(if (radioBlackout) "EKRANI AÇ" else "KARART") { radioBlackout = !radioBlackout; context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE).edit().putBoolean("radio_blackout", radioBlackout).apply() }
                    PlayerButton("GÖRÜNTÜ") {
                        aspect = when (aspect) {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }
                    PlayerButton("UYKU") { sleepDialog = true }
                    PlayerButton("KAPAT") { onBack() }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).focusGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayerButton(if (youtubeVideoId != null) { if (youtubePlaying) "Ⅱ DURAKLAT" else "▶ OYNAT" } else { if (player.isPlaying) "Ⅱ DURAKLAT" else "▶ OYNAT" }) { if (youtubeVideoId != null) { if (youtubePlaying) youtubePlayer?.pause() else youtubePlayer?.play() } else { if (player.isPlaying) player.pause() else player.play() } }
                    PlayerButton("−10 SN") { if (youtubeVideoId != null) youtubePlayer?.seekTo((youtubeSecond - 10f).coerceAtLeast(0f)) else player.seekTo((player.currentPosition - 10000).coerceAtLeast(0)) }
                    PlayerButton("+10 SN") { if (youtubeVideoId != null) youtubePlayer?.seekTo(youtubeSecond + 10f) else player.seekTo(player.currentPosition + 10000) }
                    if (youtubeVideoId == null) {
                        PlayerButton("HIZ ×${playbackSpeed}") {
                            val speeds = listOf(1f, 1.25f, 1.5f, 2f)
                            playbackSpeed = speeds[(speeds.indexOf(playbackSpeed).coerceAtLeast(0) + 1) % speeds.size]
                            player.setPlaybackParameters(PlaybackParameters(playbackSpeed))
                        }
                        PlayerButton("ALTYAZI") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
                        PlayerButton("SES DİLİ") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).setShowDisableOption(false).build().show() }
                        PlayerButton("KALİTE") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).setShowDisableOption(false).build().show() }
                    }
                }
            }
        }
        if (channelDrawer) {
            Row(Modifier.fillMaxSize().background(Color(0x99000000))) {
                Column(Modifier.fillMaxHeight().width(340.dp).background(Color(0xF20D1723)).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (multiMode) "ÇOKLU EKRANA KANAL EKLE" else "KANALLAR", color = Color.White, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        IconButton(onClick = { channelDrawer = false }) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                    }
                    OutlinedTextField(
                        value = drawerSearch,
                        onValueChange = { drawerSearch = it },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        singleLine = true,
                        label = { Text("Kanal ara") }
                    )
                    TextButton(onClick = { drawerFavoritesOnly = !drawerFavoritesOnly }) {
                        Text(if (drawerFavoritesOnly) "★ Yalnız favoriler gösteriliyor" else "☆ Yalnız favorileri göster",
                            color = if (drawerFavoritesOnly) accent else Color.White, fontSize = 10.sp)
                    }
                    val drawerGroups = listOf("Tümü") + liveChannels.map { normalizeIptvCategory(it.group) }
                        .filter { it.isNotBlank() }.distinct().sorted()
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        drawerGroups.forEach { group ->
                            PlayerButton(if (drawerGroup == group) "✓ $group" else group) { drawerGroup = group }
                        }
                    }
                    val visibleChannels = liveChannels.filter {
                        (drawerGroup == "Tümü" || normalizeIptvCategory(it.group).equals(drawerGroup, true)) &&
                            (!drawerFavoritesOnly || IptvVault.isFavorite(favorites, it.id, it.sourceId)) &&
                            (drawerSearch.isBlank() || it.name.contains(drawerSearch, true) || it.group.contains(drawerSearch, true))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(visibleChannels, key = { it.sourceId + "|" + it.id }) { channel ->
                            var rowFocused by remember(channel.sourceId, channel.id) { mutableStateOf(false) }
                            val currentChannel = channel.id == entry.id && channel.sourceId == entry.sourceId
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(if (rowFocused || currentChannel) accent.copy(.24f) else Color(0xFF192637))
                                .border(1.dp, if (rowFocused) accent else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (multiMode) addSecondary(channel)
                                    else { channelDrawer = false; onSelect(channel) }
                                }.onFocusChanged { rowFocused = it.isFocused }
                                .then(if (channel == visibleChannels.firstOrNull()) Modifier.focusRequester(drawerFocusRequester) else Modifier)
                                .focusable().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(channel.name, color = Color.White, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                if (channel.id == entry.id && channel.sourceId == entry.sourceId) Text("ŞİMDİ", color = accent, fontSize = 8.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f).fillMaxHeight().clickable { channelDrawer = false; multiMode = false; secondaryPlayers.values.forEach { it.release() }; secondaryPlayers.clear(); secondaryMuted.clear(); secondaryEntries.clear() })
            }
        }
        if (backupDialog) AlertDialog(
            onDismissRequest = { backupDialog = false },
            title = { Text("Yedek yayın bağlantıları") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Her satıra bir alternatif yayın adresi gir. En fazla 5 yedek bağlantı saklanır; hata olduğunda sırayla denenir.", fontSize = 11.sp)
                    androidx.compose.material3.OutlinedTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        placeholder = { Text("https://yedek-yayin-1/...\nhttps://yedek-yayin-2/...") },
                        minLines = 4,
                        maxLines = 6
                    )
                    Text("Kayıtlı bağlantı sayısı: ${backupUrls.size - 1}/5", fontSize = 9.sp, color = Color.Gray)
                    if (lastWorkingUrl.isNotBlank()) Text("Son çalışan bağlantı otomatik öncelikli denenir.", fontSize = 9.sp, color = Color(0xFF65D6A2))
                    backupUrls.forEachIndexed { idx, url ->
                        if (idx > 0) TextButton(onClick = {
                            fallbackIndex = idx
                            player.setMediaItem(MediaItem.fromUri(url))
                            player.prepare()
                            player.playWhenReady = true
                            backupDialog = false
                        }) { Text("Yedek ${idx}: Şimdi dene") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleaned = backupText.lineSequence().map { it.trim() }
                        .filter { it.startsWith("https://", true) || it.startsWith("http://", true) }
                        .filter { it != entry.streamUrl }.distinct().take(5).joinToString("\n")
                    backupText = cleaned
                    alternatePrefs.edit().putString(entry.sourceId + "|" + entry.id, cleaned).apply()
                    if (lastWorkingUrl.isNotBlank() && lastWorkingUrl != entry.streamUrl && lastWorkingUrl !in cleaned.lineSequence()) {
                        lastWorkingUrl = ""
                        alternatePrefs.edit().remove(lastWorkingKey).apply()
                    }
                    backupDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { backupDialog = false }) { Text("Vazgeç") } }
        )
        if (info) AlertDialog(onDismissRequest = { info = false }, title = { Text(entry.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Şimdi: " + (currentProgram?.title ?: "Bilgi yok"), color = Color.White, fontWeight = FontWeight.Bold)
                    if (!currentProgram?.description.isNullOrBlank()) Text(currentProgram?.description.orEmpty(), color = Color.White.copy(.75f), fontSize = 11.sp)
                    Text("Sonra: " + (nextProgram?.title ?: "Bilgi yok"), color = Color.White, fontWeight = FontWeight.Bold)
                    if (!nextProgram?.description.isNullOrBlank()) Text(nextProgram?.description.orEmpty(), color = Color.White.copy(.65f), fontSize = 10.sp)
                }
            },
            confirmButton = { TextButton(onClick = { info = false }) { Text("KAPAT") } })
        if (sleepDialog) AlertDialog(onDismissRequest = { sleepDialog = false }, title = { Text("Uyku zamanlayıcısı") },
            text = { Column { listOf(0, 15, 30, 45, 60, 90).forEach { n ->
                TextButton(onClick = { sleepMinutes = n; context.getSharedPreferences("hayalos_beletv", android.content.Context.MODE_PRIVATE).edit().putInt("sleep_timer", n).apply(); sleepDialog = false }) { Text(if (n == 0) "Kapalı" else n.toString() + " dakika") }
            } } }, confirmButton = { TextButton(onClick = { sleepDialog = false }) { Text("TAMAM") } })
        if (errorText.isNotBlank()) Text(errorText, Modifier.align(Alignment.Center), color = Color.White)
    }
}

@Composable
private fun PlayerButton(label: String, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    val accent = LocalTheme.current.hues.a
    var focused by remember { mutableStateOf(false) }
    val focusModifier = focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier
    Box(Modifier.then(focusModifier).clip(RoundedCornerShape(8.dp))
        .background(if (focused) accent else Color(0xB51B2938))
        .border(1.dp, if (focused) accent else Color.White.copy(.12f), RoundedCornerShape(8.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).focusable()
        .padding(horizontal = 11.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (focused) Color.Black else Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
