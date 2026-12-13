@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.hayalos.launcher

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.BackHandler
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HayPurple = Color(0xFF8B35F5)
private val HayPurpleBright = Color(0xFFA64BFF)
private val HayPanel = Color(0xD9090B12)
private val HayLine = Color.White.copy(alpha = .16f)
private val HayTextMuted = Color(0xFFD0D1DA)

private data class HayCategory(val title: String, val icon: String)

@Composable
fun HayTvPlayerPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("haytv_player", android.content.Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val player = remember { ExoPlayer.Builder(context).build() }

    var channels by remember { mutableStateOf<List<IptvEntry>>(emptyList()) }
    var channelIndex by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("Tümü") }
    var favorites by remember { mutableStateOf(IptvVault.favorites(context)) }
    var sources by remember { mutableStateOf(IptvVault.load(context)) }
    var activeSourceId by remember { mutableStateOf("") }
    var programs by remember { mutableStateOf<List<IptvProgram>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf("") }
    var playbackError by remember { mutableStateOf("") }
    var sourceDialog by remember { mutableStateOf(false) }
    var sourceListDialog by remember { mutableStateOf(false) }
    var searchDialog by remember { mutableStateOf(false) }
    var epgDialog by remember { mutableStateOf(false) }
    var settingsDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf(false) }
    var sourceType by remember { mutableStateOf("m3u") }
    var sourceUrl by remember { mutableStateOf(prefs.getString("source_url", "") ?: "") }
    var sourceUsername by remember { mutableStateOf("") }
    var sourcePassword by remember { mutableStateOf("") }
    var epgAddress by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var volume by remember { mutableFloatStateOf(1f) }
    var aspect by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var clock by remember { mutableStateOf("--:--") }
    var isPlaying by remember { mutableStateOf(false) }

    val categoryItems = remember {
        listOf(
            HayCategory("Tümü", "★"), HayCategory("Favoriler", "♡"),
            HayCategory("Ulusal", "⚑"), HayCategory("Spor", "♜"),
            HayCategory("Film", "▣"), HayCategory("Dizi", "▣"),
            HayCategory("Belgesel", "◎"), HayCategory("Çocuk", "☺"),
            HayCategory("Müzik", "♫"), HayCategory("Yerel", "⌖")
        )
    }
    val currentChannel = channels.getOrNull(channelIndex)
    val currentProgram = programs.firstOrNull {
        it.channelId == currentChannel?.epgId &&
            it.startMillis <= System.currentTimeMillis() && it.endMillis > System.currentTimeMillis()
    }
    val nextProgram = programs
        .filter { it.channelId == currentChannel?.epgId && it.startMillis > System.currentTimeMillis() }
        .minByOrNull { it.startMillis }
    fun belongsToCategory(entry: IptvEntry, selected: String): Boolean {
        if (selected == "Tümü") return true
        if (selected == "Favoriler") return IptvVault.isFavorite(favorites, entry.id, entry.sourceId)
        val group = entry.group.lowercase(Locale("tr", "TR"))
        return when (selected) {
            "Ulusal" -> listOf("ulusal", "national", "genel", "ulke").any { group.contains(it) }
            "Spor" -> listOf("spor", "sport", "beinsport", "tivibu sport").any { group.contains(it) }
            "Film" -> listOf("film", "movie", "cinema").any { group.contains(it) }
            "Dizi" -> listOf("dizi", "series", "tv show").any { group.contains(it) }
            "Belgesel" -> listOf("belgesel", "documentary").any { group.contains(it) }
            "Çocuk" -> listOf("çocuk", "cocuk", "kids", "children").any { group.contains(it) }
            "Müzik" -> listOf("müzik", "muzik", "music").any { group.contains(it) }
            "Yerel" -> listOf("yerel", "local", "regional").any { group.contains(it) }
            else -> false
        }
    }
    val filteredChannels = remember(channels, category, favorites) {
        channels.filter { belongsToCategory(it, category) }
    }
    val shownChannels = remember(filteredChannels, searchText) {
        if (searchText.isBlank()) filteredChannels else filteredChannels.filter { it.name.contains(searchText, true) || it.group.contains(searchText, true) }
    }
    val selectedChannelPosition = shownChannels.indexOf(currentChannel).coerceAtLeast(0)
    val firstVisibleChannel = (selectedChannelPosition - 3).coerceIn(0, (shownChannels.size - 8).coerceAtLeast(0))
    val visibleChannels = shownChannels.drop(firstVisibleChannel).take(8)
    fun selectChannel(index: Int) {
        if (shownChannels.isEmpty()) return
        val next = index.coerceIn(0, shownChannels.lastIndex)
        channelIndex = channels.indexOf(shownChannels[next]).coerceAtLeast(0)
        controlsVisible = true
    }
    fun stepChannel(delta: Int) {
        if (shownChannels.isEmpty()) return
        val local = shownChannels.indexOf(currentChannel).let { if (it < 0) 0 else it }
        selectChannel((local + delta).coerceIn(0, shownChannels.lastIndex))
    }
    fun seekBy(delta: Long) {
        if (duration > 0L) player.seekTo((player.currentPosition + delta).coerceIn(0L, duration))
    }

    LaunchedEffect(Unit) {
        clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        while (true) {
            clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.takeIf { it > 0L } ?: 0L
            isPlaying = player.isPlaying
            delay(500L)
        }
    }
    LaunchedEffect(Unit) {
        sources = IptvVault.load(context)
        val saved = sources.firstOrNull()
        if (saved != null) {
            activeSourceId = saved.id
            loading = true
            runCatching {
                val entries = loadHayTvEntries(context, saved)
                IptvHomeContentRepository.save(context, saved, entries)
                programs = runCatching { loadHayTvEpg(saved) }.getOrDefault(emptyList())
                entries.filter { it.kind == "live" }.map { it.copy(sourceId = saved.id) }
            }.onSuccess { channels = it; channelIndex = 0 }
                .onFailure { sourceError = it.message ?: "Kaynak yüklenemedi." }
            loading = false
        }
    }
    LaunchedEffect(currentChannel?.streamUrl) {
        val stream = currentChannel?.streamUrl ?: return@LaunchedEffect
        playbackError = ""
        player.setMediaItem(MediaItem.fromUri(stream))
        player.prepare()
        player.playWhenReady = true
    }

    // Oynatma sürerken arayüz kendiliğinden gizlenir; kullanıcı etkileşimi tekrar gösterir.
    LaunchedEffect(controlsVisible, isPlaying, loading, sourceDialog, sourceListDialog, searchDialog, epgDialog, settingsDialog, infoDialog) {
        if (controlsVisible && isPlaying && !loading &&
            !sourceDialog && !sourceListDialog && !searchDialog && !epgDialog && !settingsDialog && !infoDialog
        ) {
            delay(5_000L)
            controlsVisible = false
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.message ?: "Yayın oynatılamadı. Kaynak adresini kontrol edin."
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { if (!controlsVisible) stepChannel(-1) else stepChannel(-1); true }
                    Key.DirectionRight -> { if (!controlsVisible) stepChannel(1) else stepChannel(1); true }
                    Key.DirectionUp -> { controlsVisible = true; true }
                    Key.DirectionDown -> { controlsVisible = !controlsVisible; true }
                    Key.Enter, Key.DirectionCenter -> { controlsVisible = !controlsVisible; true }
                    Key.MediaPlayPause -> { if (player.isPlaying) player.pause() else player.play(); true }
                    Key.MediaPlay -> { player.play(); true }
                    Key.MediaPause -> { player.pause(); true }
                    Key.Back, Key.Escape -> { onBack(); true }
                    else -> false
                }
            }
            .pointerInput(channelIndex, shownChannels) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f; controlsVisible = true },
                    onHorizontalDrag = { _, amount -> totalDrag += amount },
                    onDragEnd = {
                        if (totalDrag > 55f) stepChannel(-1)
                        else if (totalDrag < -55f) stepChannel(1)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.pressed }) controlsVisible = true
                    }
                }
            }
    ) {
        val wide = maxWidth >= 900.dp
        // Reference proportions are derived from the screen so 16:9 TVs keep the same layout.
        val screenHeight = maxHeight
        val horizontal = maxWidth * 0.015f
        val sideRailWidth = maxWidth * 0.060f
        val topBarHeight = maxHeight * 0.075f
        val infoPanelWidth = maxWidth * 0.225f
        val infoPanelHeight = maxHeight * 0.29f
        val cardHeight = screenHeight * 0.14f
        val categoryHeight = maxHeight * 0.068f
        val bottomBarHeight = maxHeight * 0.08f

        // Live video is always the full-screen background, never a small embedded window.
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
            },
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x99060910), .20f to Color.Transparent,
            .58f to Color.Transparent, .76f to Color(0x55060910), 1f to Color(0xE6090B10)
        )))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0x30000000), .35f to Color.Transparent, .85f to Color.Transparent, 1f to Color(0x44000000)
        )))

        if (controlsVisible) {
        // Top navigation row — anchored exactly to the reference image.
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = horizontal, vertical = 4.dp).height(topBarHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 9.dp else 5.dp)
        ) {
            Row(Modifier.weight(1f).clickable { controlsVisible = true }, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(if (wide) 48.dp else 34.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = HayPurpleBright, modifier = Modifier.size(if (wide) 48.dp else 34.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Text("HAYALOS", color = Color.White, fontSize = if (wide) 20.sp else 14.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Text("IPTV PLAYER", color = Color.White.copy(.82f), fontSize = if (wide) 10.sp else 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
            }
            TopPill(Icons.Rounded.Layers, "Kaynak Seç", wide) { sourceListDialog = true }
            TopPill(Icons.Rounded.Add, "Kaynak Ekle", wide) { sourceDialog = true }
            TopCircle(Icons.Rounded.Search, "Ara", wide) { searchDialog = true }
            TopPill(null, "EPG", wide) { epgDialog = true }
            TopCircle(Icons.Rounded.Settings, "Ayarlar", wide) { settingsDialog = true }
            TopCircle(Icons.Rounded.Tv, "Ekran", wide) { aspect = (aspect + 1) % 3 }
            TopCircle(Icons.Rounded.Layers, "Çoklu ekran", wide) { settingsDialog = true }
            Text(clock, color = Color.White, fontSize = if (wide) 18.sp else 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 8.dp))
            Icon(Icons.Rounded.Wifi, null, tint = Color(0xFF18D98B), modifier = Modifier.size(if (wide) 25.dp else 18.dp))
        }

        // Channel/program information card on the left.
        Column(
            Modifier.align(Alignment.TopStart).padding(start = horizontal, top = maxHeight * 0.18f)
                .width(infoPanelWidth).height(infoPanelHeight)
                .clip(RoundedCornerShape(if (wide) 24.dp else 16.dp))
                .background(HayPanel).border(1.dp, HayLine, RoundedCornerShape(if (wide) 24.dp else 16.dp))
                .padding(if (wide) 18.dp else 10.dp),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!currentChannel?.logo.isNullOrBlank()) {
                    AsyncImage(model = currentChannel?.logo, contentDescription = currentChannel?.name, contentScale = ContentScale.Fit, modifier = Modifier.size(if (wide) 48.dp else 32.dp))
                } else {
                    Box(Modifier.size(if (wide) 48.dp else 32.dp).clip(CircleShape).background(Color.White.copy(.10f)), contentAlignment = Alignment.Center) {
                        Text(currentChannel?.name?.take(2)?.uppercase() ?: "TV", color = Color.White, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(currentChannel?.name ?: "Kaynak seçilmedi", color = Color.White, fontSize = if (wide) 18.sp else 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Box(Modifier.clip(CircleShape).background(Color(0xFFE51D36)).padding(horizontal = 9.dp, vertical = 4.dp)) {
                    Text("CANLI", color = Color.White, fontSize = if (wide) 10.sp else 8.sp, fontWeight = FontWeight.Black)
                }
            }
            Text(currentChannel?.group?.ifBlank { "Canlı yayın" } ?: "Canlı yayın", color = Color.White, fontSize = if (wide) 15.sp else 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(currentProgram?.title ?: playbackError.ifBlank { currentChannel?.name ?: "M3U veya Xtream kaynağı ekleyin" }, color = Color.White, fontSize = if (wide) 15.sp else 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Divider(color = Color.White.copy(.17f))
            Text(
                currentProgram?.let { "Şu Anki Yayın • " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it.startMillis)) }
                    ?: if (loading) "Kanallar yükleniyor…" else if (sourceError.isNotBlank()) sourceError else "Yayın programı bekleniyor",
                color = HayTextMuted, fontSize = if (wide) 12.sp else 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (currentProgram != null) {
                val progress = ((System.currentTimeMillis() - currentProgram.startMillis).toFloat() /
                    (currentProgram.endMillis - currentProgram.startMillis).coerceAtLeast(1L)).coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(.22f))) {
                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(HayPurpleBright))
                }
            }
            Text(
                nextProgram?.let { "Sonraki: ${it.title}" } ?: "Sonraki program bilgisi yok",
                color = HayTextMuted, fontSize = if (wide) 12.sp else 8.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }

        // Channel logo and live badge at the upper-right, matching the reference screen.
        if (currentChannel != null) {
            Row(
                Modifier.align(Alignment.TopEnd)
                    .padding(end = horizontal, top = screenHeight * 0.105f)
                    .width(sideRailWidth * 1.75f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (!currentChannel.logo.isNullOrBlank()) {
                    AsyncImage(
                        model = currentChannel.logo,
                        contentDescription = currentChannel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.weight(1f).height(screenHeight * 0.035f)
                    )
                } else {
                    Text(
                        currentChannel.name,
                        color = Color.White,
                        fontSize = if (wide) 10.sp else 7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text("CANLI", color = Color.White, fontSize = if (wide) 11.sp else 8.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Slim right-side glass control rail.
        Column(
            Modifier.align(Alignment.TopEnd).padding(end = horizontal, top = screenHeight * 0.14f)
                .width(sideRailWidth).height(maxHeight * 0.54f)
                .clip(RoundedCornerShape(28.dp)).background(Color(0xE6090A10))
                .border(1.dp, Color.White.copy(.14f), RoundedCornerShape(28.dp))
                .padding(vertical = if (wide) 12.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Icon(Icons.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(if (wide) 24.dp else 18.dp))
            Slider(
                value = volume,
                onValueChange = { volume = it; player.volume = it },
                modifier = Modifier.width(screenHeight * 0.125f).height(if (wide) 34.dp else 28.dp)
                    .graphicsLayer(rotationZ = -90f),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = HayPurple,
                    inactiveTrackColor = Color.White.copy(.22f)
                )
            )
            Text("${(volume * 100).toInt()}%", color = Color.White, fontSize = if (wide) 11.sp else 8.sp)
            RailAction(Icons.Rounded.Star, "Favori", wide) {
                currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) }
            }
            RailAction(Icons.Rounded.Tv, "Görüntü", wide) { aspect = (aspect + 1) % 3 }
            RailAction(Icons.Rounded.ClosedCaption, "Altyazı", wide) {
                runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() }
            }
            RailAction(Icons.Rounded.Audiotrack, "Ses dili", wide) {
                runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() }
            }
            RailAction(Icons.Rounded.Info, "Bilgi", wide) { infoDialog = true }
            RailAction(Icons.Rounded.ArrowBack, "Geri", wide, onBack)
        }

        // Category ribbon.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(start = horizontal, end = horizontal, bottom = screenHeight * 0.24f)
                .height(categoryHeight).clip(RoundedCornerShape(30.dp))
                .background(Color(0xD9090C12)).border(1.dp, Color.White.copy(.16f), RoundedCornerShape(30.dp))
                .horizontalScroll(rememberScrollState()).padding(horizontal = if (wide) 12.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 7.dp else 3.dp)
        ) {
            categoryItems.forEach { item ->
                val selected = category == item.title
                Row(
                    Modifier.clip(CircleShape)
                        .background(if (selected) Brush.horizontalGradient(listOf(HayPurple, Color(0xFF6428C8))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                        .clickable { category = item.title; channelIndex = channels.indexOfFirst { belongsToCategory(it, item.title) }.coerceAtLeast(0) }
                        .padding(horizontal = if (wide) 14.dp else 8.dp, vertical = if (wide) 9.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.icon, color = Color.White, fontSize = if (wide) 17.sp else 12.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(item.title, color = Color.White, fontSize = if (wide) 14.sp else 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }

        // Eight channel cards, with neon outline for the selected stream.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(start = horizontal, end = horizontal, bottom = screenHeight * 0.09f)
                .height(cardHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 9.dp else 4.dp)
        ) {
            IconButton(onClick = { stepChannel(-1) }, modifier = Modifier.size(if (wide) 36.dp else 24.dp)) {
                Icon(Icons.Rounded.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(if (wide) 30.dp else 20.dp))
            }
            visibleChannels.forEach { entry ->
                val selected = entry.id == currentChannel?.id && entry.sourceId == currentChannel?.sourceId
                Column(
                    Modifier.weight(1f).fillMaxHeight().shadow(if (selected) 14.dp else 0.dp, RoundedCornerShape(15.dp))
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (selected) Color(0xD9231239) else Color(0xC90A0C12))
                        .border(if (selected) 2.dp else 1.dp, if (selected) HayPurpleBright else Color.White.copy(.15f), RoundedCornerShape(15.dp))
                        .clickable { selectChannel(shownChannels.indexOf(entry)) }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!entry.logo.isNullOrBlank()) {
                        AsyncImage(model = entry.logo, contentDescription = entry.name, contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 3.dp, vertical = 2.dp))
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(entry.name.take(16), color = Color.White, fontSize = if (wide) 17.sp else 10.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Box(Modifier.size(if (wide) 8.dp else 5.dp).clip(CircleShape).background(Color.Red))
                        Spacer(Modifier.width(5.dp))
                        Text("CANLI", color = Color.White, fontSize = if (wide) 10.sp else 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            IconButton(onClick = { stepChannel(1) }, modifier = Modifier.size(if (wide) 36.dp else 24.dp)) {
                Icon(Icons.Rounded.ChevronRight, null, tint = Color.White, modifier = Modifier.size(if (wide) 30.dp else 20.dp))
            }
        }

        // Playback strip fixed to the bottom edge.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomBarHeight)
                .background(Brush.verticalGradient(listOf(Color(0xAA07080C), Color(0xF507080C))))
                .padding(horizontal = horizontal, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 12.dp else 5.dp)
        ) {
            IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }, modifier = Modifier.size(if (wide) 46.dp else 34.dp)) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(if (wide) 34.dp else 24.dp))
            }
            IconButton(onClick = { seekBy(-10_000L) }, modifier = Modifier.size(if (wide) 38.dp else 28.dp)) {
                Icon(Icons.Rounded.Replay10, null, tint = Color.White, modifier = Modifier.size(if (wide) 27.dp else 20.dp))
            }
            Slider(
                value = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                onValueChange = { if (duration > 0L) player.seekTo((duration * it).toLong()) },
                modifier = Modifier.weight(1f).height(30.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = HayPurpleBright, inactiveTrackColor = Color.White.copy(.28f))
            )
            Text(
                if (duration > 0L) "${timeLabel(position)} / ${timeLabel(duration)}" else "CANLI",
                color = Color.White, fontSize = if (wide) 13.sp else 9.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.widthIn(min = if (wide) 95.dp else 48.dp), maxLines = 1
            )
            IconButton(onClick = { seekBy(10_000L) }, modifier = Modifier.size(if (wide) 38.dp else 28.dp)) {
                Icon(Icons.Rounded.Forward10, null, tint = Color.White, modifier = Modifier.size(if (wide) 27.dp else 20.dp))
            }
            IconButton(onClick = { volume = (volume - .1f).coerceAtLeast(0f); player.volume = volume }, modifier = Modifier.size(if (wide) 36.dp else 28.dp)) {
                Icon(Icons.Rounded.VolumeUp, null, tint = Color.White)
            }
            IconButton(onClick = { aspect = (aspect + 1) % 3 }, modifier = Modifier.size(if (wide) 36.dp else 28.dp)) {
                Icon(Icons.Rounded.Fullscreen, null, tint = Color.White)
            }
            IconButton(onClick = { settingsDialog = true }, modifier = Modifier.size(if (wide) 36.dp else 28.dp)) {
                Icon(Icons.Rounded.Layers, null, tint = Color.White)
            }
        }

        }

        if (sourceListDialog) AlertDialog(
            onDismissRequest = { sourceListDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Kaynak seç", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sources.isEmpty()) Text("Henüz kayıtlı kaynak yok.", color = HayTextMuted)
                    if (loading) CircularProgressIndicator(color = HayPurple)
                    if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A))
                    sources.forEach { item ->
                        TextButton(onClick = {
                            scope.launch {
                                loading = true; sourceError = ""
                                runCatching {
                                    val entries = loadHayTvEntries(context, item)
                                    IptvHomeContentRepository.save(context, item, entries)
                                    programs = runCatching { loadHayTvEpg(item) }.getOrDefault(emptyList())
                                    val live = entries.filter { it.kind == "live" }
                                    require(live.isNotEmpty()) { "Bu kaynakta canlı kanal bulunamadı." }
                                    channels = live.map { it.copy(sourceId = item.id) }
                                    channelIndex = 0; category = "Tümü"; activeSourceId = item.id
                                }.onFailure { sourceError = it.message ?: "Kaynak açılamadı." }
                                loading = false
                                if (sourceError.isBlank()) sourceListDialog = false
                            }
                        }, modifier = Modifier.fillMaxWidth(), enabled = !loading) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(item.name + if (item.id == activeSourceId) " • ETKİN" else "", color = Color.White)
                                Text(if (item.type == "xtream") "Xtream" else item.type.uppercase(), color = HayTextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { sourceListDialog = false; sourceDialog = true }) { Text("Kaynak ekle") } },
            dismissButton = { TextButton(onClick = { sourceListDialog = false }) { Text("Kapat") } }
        )
        if (sourceDialog) AlertDialog(
            onDismissRequest = { sourceDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Kaynak ekle", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Yalnızca yayınını kullanma izniniz bulunan kaynakları ekleyin.", color = HayTextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("m3u" to "M3U", "xtream" to "Xtream", "url" to "Tekil URL").forEach { (value, label) ->
                            FilterChip(selected = sourceType == value, onClick = { sourceType = value }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it; sourceError = "" }, label = { Text(if (sourceType == "xtream") "Xtream sunucu adresi" else if (sourceType == "url") "Yayın adresi" else "M3U liste adresi") }, singleLine = true)
                    if (sourceType == "xtream") {
                        OutlinedTextField(value = sourceUsername, onValueChange = { sourceUsername = it }, label = { Text("Kullanıcı adı") }, singleLine = true)
                        OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, label = { Text("Şifre") }, singleLine = true)
                    }
                    OutlinedTextField(value = epgAddress, onValueChange = { epgAddress = it }, label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true)
                    if (loading) CircularProgressIndicator(color = HayPurple)
                    if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = runCatching { android.net.Uri.parse(sourceUrl.trim()) }.getOrNull()
                    if (uri != null && uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank() && !loading) {
                        scope.launch {
                            loading = true; sourceError = ""
                            val address = uri.toString()
                            val source = IptvSource(
                                id = "haytv-" + (address + sourceUsername).hashCode(), name = "HayTv Kaynağı",
                                type = sourceType, address = address, username = sourceUsername.trim(),
                                password = sourcePassword, epgUrl = epgAddress.trim()
                            )
                            runCatching {
                                require(source.type != "xtream" || (source.username.isNotBlank() && source.password.isNotBlank())) { "Xtream kullanıcı adı ve şifresi gerekli." }
                                val entries = loadHayTvEntries(context, source)
                                val live = entries.filter { it.kind == "live" }
                                require(live.isNotEmpty()) { "Kaynakta canlı kanal bulunamadı." }
                                IptvHomeContentRepository.save(context, source, entries)
                                programs = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                                val saved = IptvVault.load(context).filterNot { it.id == source.id } + source
                                IptvVault.save(context, saved); sources = saved; activeSourceId = source.id
                                prefs.edit().putString("source_url", address).apply()
                                channels = live.map { it.copy(sourceId = source.id) }; channelIndex = 0; category = "Tümü"
                                sourceDialog = false
                            }.onFailure { sourceError = it.message ?: "Kaynak içe aktarılamadı." }
                            loading = false
                        }
                    } else if (!loading) sourceError = "Geçerli bir http:// veya https:// adresi girin."
                }) { Text(if (loading) "Yükleniyor…" else "Kaydet ve içe aktar") }
            },
            dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Kapat") } }
        )
        if (searchDialog) AlertDialog(
            onDismissRequest = { searchDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Kanal ara", color = Color.White) },
            text = { OutlinedTextField(value = searchText, onValueChange = { searchText = it }, label = { Text("Kanal adı veya kategori") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { searchDialog = false }) { Text("Tamam") } }
        )
        if (epgDialog) AlertDialog(
            onDismissRequest = { epgDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Elektronik Program Rehberi", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (programs.isEmpty()) Text("Bu kaynakta görüntülenebilir EPG programı bulunamadı.", color = HayTextMuted)
                programs.take(30).forEach { program -> Text("${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(program.startMillis))}  ${program.title}", color = Color.White, fontSize = 12.sp) }
            } },
            confirmButton = { TextButton(onClick = { epgDialog = false }) { Text("Kapat") } }
        )
        if (settingsDialog) AlertDialog(
            onDismissRequest = { settingsDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Player ayarları", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Görüntü modu: " + listOf("Sığdır", "Yakınlaştır", "Doldur")[aspect], color = Color.White)
                Text("Etkin kaynak: " + (sources.firstOrNull { it.id == activeSourceId }?.name ?: "Yok"), color = HayTextMuted)
                Text("Ses, altyazı ve görüntü seçenekleri sağ kontrol panelindedir.", color = HayTextMuted)
            } },
            confirmButton = { TextButton(onClick = { settingsDialog = false }) { Text("Kapat") } }
        )
        if (infoDialog) AlertDialog(
            onDismissRequest = { infoDialog = false }, containerColor = Color(0xFF171522),
            title = { Text("Kanal bilgisi", color = Color.White) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(currentChannel?.name ?: "Kanal seçilmedi", color = Color.White)
                Text(currentChannel?.group ?: "Kategori bilgisi yok", color = HayTextMuted)
                Text(currentProgram?.title ?: "Şu anki program bilgisi yok", color = HayTextMuted)
                if (playbackError.isNotBlank()) Text(playbackError, color = Color(0xFFFF9A9A))
            } },
            confirmButton = { TextButton(onClick = { infoDialog = false }) { Text("Kapat") } }
        )
    }
}

@Composable
private fun TopPill(icon: androidx.compose.ui.graphics.vector.ImageVector?, label: String, wide: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(Color(0xD9101118)).border(1.dp, Color.White.copy(.13f), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = if (wide) 16.dp else 9.dp, vertical = if (wide) 10.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(if (wide) 19.dp else 14.dp))
        Text(label, color = Color.White, fontSize = if (wide) 14.sp else 9.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun TopCircle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, wide: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(if (wide) 48.dp else 34.dp).clip(CircleShape).background(Color(0xD9101118))
            .border(1.dp, Color.White.copy(.13f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(if (wide) 22.dp else 16.dp)) }
}

@Composable
private fun RailAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, wide: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).focusable(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(if (wide) 23.dp else 17.dp))
        if (!wide) Text(label, color = Color.White, fontSize = 6.sp, maxLines = 1)
    }
}

private fun timeLabel(milliseconds: Long): String {
    val total = (milliseconds / 1000L).coerceAtLeast(0L)
    return String.format(Locale.getDefault(), "%02d:%02d", total / 60L, total % 60L)
}
