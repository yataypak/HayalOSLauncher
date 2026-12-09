@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.hayalos.launcher

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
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
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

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

    val channels = remember(entries) { entries.filter { it.kind == "live" && it.streamUrl.isNotBlank() } }
    val favorite = IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
    val now = System.currentTimeMillis()
    val epgKey = entry.epgId.ifBlank { entry.name }
    val currentProgram = programs.firstOrNull { it.channelId.equals(epgKey, true) && now >= it.startMillis && now < it.endMillis }
    val nextProgram = programs.filter { it.channelId.equals(epgKey, true) && it.startMillis >= (currentProgram?.endMillis ?: now) }.minByOrNull { it.startMillis }

    DisposableEffect(player, secondPlayer) {
        val l1 = object : Player.Listener { override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying } }
        val l2 = object : Player.Listener { override fun onIsPlayingChanged(isPlaying: Boolean) { secondPlaying = isPlaying } }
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
    BackHandler {
        when {
            mini -> mini = false
            choosingSecond -> choosingSecond = false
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
        if (choosingSecond) { secondEntry = item; split = true; choosingSecond = false; activePane = 1 }
        else onSelect(item)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(bg)) {
        val wide = maxWidth >= 880.dp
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
        } else if (wide) {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.width(238.dp).fillMaxHeight().clip(RoundedCornerShape(15.dp)).background(surface)
                    .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(15.dp)).padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("KANALLAR", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Text(if (choosingSecond) "İkinci ekrana yayın seç" else "${channels.size} yayın", color = mutedText, fontSize = 9.sp)
                        }
                        PlayerIconButton(Icons.Rounded.ArrowBack, "GERİ") { onBack() }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(channels, key = { it.sourceId + "|" + it.id }) { item ->
                            val selected = if (choosingSecond) secondEntry?.id == item.id && secondEntry?.sourceId == item.sourceId
                                else entry.id == item.id && entry.sourceId == item.sourceId
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                .background(if (selected) accent.copy(alpha = .20f) else Color.White.copy(alpha = .035f))
                                .border(if (selected) 1.dp else .5.dp, if (selected) accent else Color.White.copy(alpha = .07f), RoundedCornerShape(9.dp))
                                .clickable { chooseChannel(item) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                                    if (item.logo.isNotBlank()) coil.compose.AsyncImage(item.logo, item.name, Modifier.fillMaxSize().padding(3.dp))
                                    else Icon(Icons.Rounded.LiveTv, null, tint = accent, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = Color.White, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.group.ifBlank { item.sourceId }, color = mutedText, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (selected) Icon(Icons.Rounded.Equalizer, null, tint = accent, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(surface).padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (entry.kind == "live") "CANLI YAYIN" else "ŞİMDİ OYNATILIYOR", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                            Text(entry.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(currentProgram?.title ?: entry.group.ifBlank { primarySource?.name ?: "HayalOS Player" }, color = mutedText, fontSize = 9.sp, maxLines = 1)
                        }
                        PlayerIconButton(if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "FAVORİ") { onFavorite(entry.id, entry.sourceId) }
                        PlayerIconButton(Icons.Rounded.PictureInPictureAlt, "KÜÇÜLT") { mini = true }
                        PlayerIconButton(Icons.Rounded.Close, "ÇIK") { onBack() }
                    }
                    Row(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.Black)
                        .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(13.dp))) {
                        Box(Modifier.weight(if (split) 1f else 2f).fillMaxHeight().background(Color.Black)
                            .border(if (activePane == 0) 2.dp else 0.dp, if (activePane == 0) accent else Color.Transparent, RoundedCornerShape(9.dp))
                            .clickable { activePane = 0 }) {
                            AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                                useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                                resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                                setPlayer(player); keepScreenOn = true
                            } }, update = { it.setPlayer(player); it.resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT } }, modifier = Modifier.fillMaxSize())
                            Text("EKRAN 1 • ${entry.name}", Modifier.align(Alignment.TopStart).padding(7.dp).clip(RoundedCornerShape(5.dp))
                                .background(Color.Black.copy(alpha = .7f)).padding(5.dp), color = Color.White, fontSize = 8.sp, maxLines = 1)
                        }
                        if (split) {
                            secondEntry?.let { selectedSecond ->
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color.Black)
                                    .border(if (activePane == 1) 2.dp else 0.dp, if (activePane == 1) accent else Color.Transparent, RoundedCornerShape(9.dp))
                                    .clickable { activePane = 1 }) {
                                    AndroidView(factory = { ctx -> PlayerView(ctx).apply {
                                        useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING); setPlayer(secondPlayer); keepScreenOn = true
                                    } }, update = { it.setPlayer(secondPlayer) }, modifier = Modifier.fillMaxSize())
                                    Text("EKRAN 2 • ${selectedSecond.name}", Modifier.align(Alignment.TopStart).padding(7.dp).clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black.copy(alpha = .7f)).padding(5.dp), color = Color.White, fontSize = 8.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(surface).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlayerAction(if (activePlayer().isPlaying) "DURDUR" else "DEVAM ET", if (activePlayer().isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent) { togglePlay() }
                        PlayerAction("ÖNCEKİ", Icons.Rounded.SkipPrevious, accent) {
                            val i = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }; channels.getOrNull(i - 1)?.let(onSelect)
                        }
                        PlayerAction("SONRAKİ", Icons.Rounded.SkipNext, accent) {
                            val i = channels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }; channels.getOrNull(i + 1)?.let(onSelect)
                        }
                        PlayerAction(if (if (activePane == 1 && split) secondMuted else muted) "SESİ AÇ" else "SESSİZ", Icons.Rounded.VolumeUp, accent) { toggleMute() }
                        PlayerAction("SES −", Icons.Rounded.VolumeDown, accent) { changeVolume(false) }
                        PlayerAction("SES +", Icons.Rounded.VolumeUp, accent) { changeVolume(true) }
                        Spacer(Modifier.weight(1f))
                        Text(if (activePlayer().isPlaying) "YAYIN AKTİF" else "DURAKLATILDI", color = if (activePlayer().isPlaying) accent else mutedText, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(currentProgram?.title ?: "Şu an: EPG bilgisi yok", color = Color.White, fontSize = 9.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(nextProgram?.let { "Sonraki: ${it.title}" } ?: "Sonraki program bilgisi yok", color = mutedText, fontSize = 9.sp,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Column(Modifier.width(218.dp).fillMaxHeight().clip(RoundedCornerShape(15.dp)).background(surface)
                    .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(15.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("PLAYER AYARLARI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Text("Yayın ve ses kontrolleri", color = mutedText, fontSize = 9.sp)
                    PlayerAction("SES DİLİ", Icons.Rounded.Headphones, accent) { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", activePlayer(), C.TRACK_TYPE_AUDIO).build().show() } }
                    PlayerAction("ALTYAZI", Icons.Rounded.Subtitles, accent) { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", activePlayer(), C.TRACK_TYPE_TEXT).build().show() } }
                    PlayerAction("GÖRÜNTÜ KALİTESİ", Icons.Rounded.HighQuality, accent) { runCatching { TrackSelectionDialogBuilder(context, "Görüntü kalitesi", activePlayer(), C.TRACK_TYPE_VIDEO).build().show() } }
                    PlayerAction("GÖRÜNTÜ ORANI", Icons.Rounded.AspectRatio, accent) { aspect = (aspect + 1) % 3 }
                    PlayerAction(if (if (activePane == 1 && split) secondMuted else muted) "SESİ AÇ" else "SESSİZ", Icons.Rounded.VolumeOff, accent) { toggleMute() }
                    Spacer(Modifier.height(2.dp))
                    Text("ÇOKLU EKRAN", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    if (!split) {
                        PlayerAction(if (choosingSecond) "İPTAL ET" else "İKİNCİ EKRANI AÇ", Icons.Rounded.AddToQueue, accent) { choosingSecond = !choosingSecond }
                        Text(if (choosingSecond) "Soldaki listeden ikinci yayını seç." else "İki farklı yayını aynı anda oynat.", color = mutedText, fontSize = 8.sp)
                    } else {
                        Text(secondEntry?.name ?: "İkinci yayın", color = Color.White, fontSize = 9.sp, maxLines = 1)
                        PlayerAction("2. EKRANI DEĞİŞTİR", Icons.Rounded.SwapHoriz, accent) { choosingSecond = true }
                        PlayerAction(if (activePane == 0) "2. EKRAN SESİNİ SEÇ" else "1. EKRAN SESİNİ SEÇ", Icons.Rounded.VolumeUp, accent) { activePane = if (activePane == 0) 1 else 0 }
                        PlayerAction("İKİNCİ EKRANI KAPAT", Icons.Rounded.Close, accent) { split = false; secondEntry = null; secondPlayer.pause(); activePane = 0 }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("KAYNAK", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    Text(primarySource?.name ?: "Varsayılan kaynak", color = Color.White, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("Ses çıkışı: ekran ${activePane + 1}", color = mutedText, fontSize = 8.sp)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(surface).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(currentProgram?.title ?: "Canlı yayın", color = mutedText, fontSize = 9.sp, maxLines = 1)
                    }
                    PlayerIconButton(Icons.Rounded.PictureInPictureAlt, "KÜÇÜLT") { mini = true }
                    PlayerIconButton(Icons.Rounded.Close, "KAPAT") { onBack() }
                }
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(11.dp)).background(Color.Black)) {
                    if (split && secondEntry != null) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxHeight().border(if (activePane == 0) 2.dp else 0.dp, if (activePane == 0) accent else Color.Transparent)
                                .clickable { activePane = 0 }) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { useController = false; setPlayer(player); keepScreenOn = true } },
                                    update = { it.setPlayer(player) }, modifier = Modifier.fillMaxSize())
                            }
                            Box(Modifier.weight(1f).fillMaxHeight().border(if (activePane == 1) 2.dp else 0.dp, if (activePane == 1) accent else Color.Transparent)
                                .clickable { activePane = 1 }) {
                                AndroidView(factory = { ctx -> PlayerView(ctx).apply { useController = false; setPlayer(secondPlayer); keepScreenOn = true } },
                                    update = { it.setPlayer(secondPlayer) }, modifier = Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        AndroidView(factory = { ctx -> PlayerView(ctx).apply { useController = false; setPlayer(player); keepScreenOn = true } },
                            update = { it.setPlayer(player) }, modifier = Modifier.fillMaxSize())
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlayerAction(if (playing) "DURDUR" else "DEVAM ET", if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent) { togglePlay() }
                    PlayerAction("SES −", Icons.Rounded.VolumeDown, accent) { changeVolume(false) }
                    PlayerAction(if (muted) "SESİ AÇ" else "SESSİZ", Icons.Rounded.VolumeOff, accent) { toggleMute() }
                    PlayerAction("SES +", Icons.Rounded.VolumeUp, accent) { changeVolume(true) }
                    PlayerAction(if (choosingSecond) "İPTAL" else "İKİNCİ EKRAN", Icons.Rounded.ViewQuilt, accent) { choosingSecond = !choosingSecond }
                    PlayerAction("KÜÇÜLT", Icons.Rounded.PictureInPictureAlt, accent) { mini = true }
                }
                LazyColumn(Modifier.heightIn(max = 150.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        Text(if (choosingSecond) "İKİNCİ EKRAN İÇİN YAYIN SEÇ" else "KANAL LİSTESİ", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    items(channels, key = { it.sourceId + "|" + it.id }) { item ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(surface).clickable { chooseChannel(item) }.padding(8.dp)) {
                            Text(item.name, color = Color.White, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.clip(RoundedCornerShape(8.dp)).background(if (focused) LocalTheme.current.hues.a.copy(alpha = .20f) else Color.White.copy(alpha = .06f))
        .border(1.dp, if (focused) LocalTheme.current.hues.a else Color.White.copy(alpha = .10f), RoundedCornerShape(8.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).focusable().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(17.dp))
        Text(label, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PlayerAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.clip(RoundedCornerShape(9.dp)).background(if (focused) accent.copy(alpha = .20f) else Color.White.copy(alpha = .055f))
        .border(if (focused) 1.5.dp else .7.dp, if (focused) accent else Color.White.copy(alpha = .08f), RoundedCornerShape(9.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).focusable()
        .padding(horizontal = 9.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, null, tint = if (focused) accent else Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniPlayerButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.clip(RoundedCornerShape(6.dp)).background(if (focused) LocalTheme.current.hues.a.copy(alpha = .24f) else Color.White.copy(alpha = .10f))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).focusable().padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
        Text(label, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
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
