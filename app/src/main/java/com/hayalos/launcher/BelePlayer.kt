@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.media3.common.MimeTypes
import androidx.media3.common.C
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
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
    val accent = LocalTheme.current.hues.a
    var controls by remember { mutableStateOf(true) }
    var channelDrawer by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var aspect by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var errorText by remember { mutableStateOf("") }
    val liveChannels = remember(entries) { entries.filter { it.kind == "live" && it.streamUrl.isNotBlank() } }
    val index = liveChannels.indexOfFirst { it.id == entry.id && it.sourceId == entry.sourceId }
    val currentProgram = remember(entry, programs, clock) {
        programs.firstOrNull { p ->
            (if (entry.epgId.isNotBlank()) p.channelId.equals(entry.epgId, true) else p.channelId.equals(entry.name, true)) &&
            clock >= p.startMillis && clock < p.endMillis
        }
    }
    val nextProgram = remember(entry, programs, currentProgram, clock) {
        programs.filter { p ->
            (if (entry.epgId.isNotBlank()) p.channelId.equals(entry.epgId, true) else p.channelId.equals(entry.name, true)) &&
            p.startMillis >= (currentProgram?.endMillis ?: clock)
        }.minByOrNull { it.startMillis }
    }
    val selector = remember(context) { DefaultTrackSelector(context) }
    val player = remember(context, source?.id, source?.userAgent, source?.referer) {
        val headers = source?.let { IptvRepository.requestHeaders(it) }.orEmpty()
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(source?.userAgent?.takeIf { it.isNotBlank() } ?: "HayalOS IPTV/1.0")
            .setConnectTimeoutMs(((source?.timeoutSeconds ?: 20).coerceIn(5, 60)) * 1000)
            .setReadTimeoutMs(((source?.timeoutSeconds ?: 20).coerceIn(5, 60)) * 1000)
            .setDefaultRequestProperties(headers)
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(8000, 45000, 1000, 2500).build()
        ExoPlayer.Builder(context).setTrackSelector(selector).setLoadControl(load)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .build()
    }
    LaunchedEffect(entry.streamUrl) {
        errorText = ""
        val path = runCatching { android.net.Uri.parse(entry.streamUrl).path.orEmpty() }.getOrDefault("")
        val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = when (ext) {
            "m3u8" -> MimeTypes.APPLICATION_M3U8
            "mpd" -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        player.setMediaItem(MediaItem.Builder().setUri(entry.streamUrl).apply { if (mime != null) setMimeType(mime) }.build())
        player.prepare()
        player.playWhenReady = IptvPreferences.autoPlay(context)
    }
    LaunchedEffect(Unit) {
        while (true) { clock = System.currentTimeMillis(); delay(30000) }
    }
    LaunchedEffect(controls, entry.id) {
        if (controls && !channelDrawer && !info && !sleepDialog) {
            delay(6500)
            controls = false
        }
    }
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60000L)
            player.pause()
            sleepMinutes = 0
            controls = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    BackHandler { if (channelDrawer || info || sleepDialog) { channelDrawer = false; info = false; sleepDialog = false } else onBack() }

    val keyModifier = Modifier.onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionUp -> { if (liveChannels.isNotEmpty() && index > 0) onSelect(liveChannels[index - 1]); controls = true; true }
            Key.DirectionDown -> { if (liveChannels.isNotEmpty() && index >= 0 && index < liveChannels.lastIndex) onSelect(liveChannels[index + 1]); controls = true; true }
            Key.DirectionLeft -> { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0)); controls = true; true }
            Key.DirectionRight -> { player.seekTo(if (player.duration > 0) (player.currentPosition + 10000).coerceAtMost(player.duration) else player.currentPosition + 10000); controls = true; true }
            Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> { controls = !controls; true }
            Key.Back -> { onBack(); true }
            else -> false
        }
    }

    val activePlayer = player
    Box(Modifier.fillMaxSize().background(Color.Black).then(keyModifier).focusable()) {
        AndroidView(factory = { viewContext ->
            PlayerView(viewContext).apply {
                useController = false
                resizeMode = aspect
                this.player = activePlayer
            }
        }, update = { view ->
            view.player = activePlayer
            view.resizeMode = aspect
        }, modifier = Modifier.fillMaxSize())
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerButton("ÖNCEKİ") { if (index > 0) onSelect(liveChannels[index - 1]) }
                    PlayerButton("KANALLAR") { channelDrawer = true }
                    PlayerButton("SONRAKİ") { if (index >= 0 && index < liveChannels.lastIndex) onSelect(liveChannels[index + 1]) }
                    PlayerButton(if (IptvVault.isFavorite(favorites, entry.id, entry.sourceId)) "★ FAVORİ" else "☆ FAVORİ") { onFavorite(entry.id, entry.sourceId) }
                    PlayerButton("BİLGİ") { info = true }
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayerButton(if (player.isPlaying) "Ⅱ DURAKLAT" else "▶ OYNAT") { if (player.isPlaying) player.pause() else player.play() }
                    PlayerButton("−10 SN") { player.seekTo((player.currentPosition - 10000).coerceAtLeast(0)) }
                    PlayerButton("+10 SN") { player.seekTo(player.currentPosition + 10000) }
                    PlayerButton("ALTYAZI") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
                    PlayerButton("SES DİLİ") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).setShowDisableOption(false).build().show() }
                    PlayerButton("KALİTE") { androidx.media3.ui.TrackSelectionDialogBuilder(context, "Görüntü kalitesi", player, C.TRACK_TYPE_VIDEO).setShowDisableOption(false).build().show() }
                }
            }
        }
        if (channelDrawer) {
            Row(Modifier.fillMaxSize().background(Color(0x99000000))) {
                Column(Modifier.fillMaxHeight().width(340.dp).background(Color(0xF20D1723)).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("KANALLAR", color = Color.White, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        IconButton(onClick = { channelDrawer = false }) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(liveChannels, key = { it.sourceId + "|" + it.id }) { channel ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(if (channel.id == entry.id && channel.sourceId == entry.sourceId) accent.copy(.2f) else Color(0xFF192637))
                                .clickable { channelDrawer = false; onSelect(channel) }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(channel.name, color = Color.White, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                if (channel.id == entry.id && channel.sourceId == entry.sourceId) Text("ŞİMDİ", color = accent, fontSize = 8.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f).fillMaxHeight().clickable { channelDrawer = false })
            }
        }
        if (info) AlertDialog(onDismissRequest = { info = false }, title = { Text(entry.name) },
            text = { Text("Şimdi: " + (currentProgram?.title ?: "Bilgi yok") + "\nSonra: " + (nextProgram?.title ?: "Bilgi yok")) },
            confirmButton = { TextButton(onClick = { info = false }) { Text("KAPAT") } })
        if (sleepDialog) AlertDialog(onDismissRequest = { sleepDialog = false }, title = { Text("Uyku zamanlayıcısı") },
            text = { Column { listOf(0, 15, 30, 45, 60, 90).forEach { n ->
                TextButton(onClick = { sleepMinutes = n; sleepDialog = false }) { Text(if (n == 0) "Kapalı" else n.toString() + " dakika") }
            } } }, confirmButton = { TextButton(onClick = { sleepDialog = false }) { Text("TAMAM") } })
        if (errorText.isNotBlank()) Text(errorText, Modifier.align(Alignment.Center), color = Color.White)
    }
}

@Composable
private fun PlayerButton(label: String, onClick: () -> Unit) {
    val accent = LocalTheme.current.hues.a
    var focused by remember { mutableStateOf(false) }
    Box(Modifier.clip(RoundedCornerShape(8.dp))
        .background(if (focused) accent else Color(0xB51B2938))
        .border(1.dp, if (focused) accent else Color.White.copy(.12f), RoundedCornerShape(8.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).focusable()
        .padding(horizontal = 11.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (focused) Color.Black else Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
