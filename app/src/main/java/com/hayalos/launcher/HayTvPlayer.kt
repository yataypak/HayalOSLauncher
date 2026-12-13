@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.hayalos.launcher

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.TrackSelectionDialogBuilder

private val TvPurple = Color(0xFF9B45FF)
private val TvGlass = Color(0xC9161B2A)

@Composable
fun HayTvPlayerPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var channels by remember { mutableStateOf<List<IptvEntry>>(emptyList()) }
    val categories = remember(channels) { listOf("Tümü") + channels.map { it.group.ifBlank { "Diğer" } }.distinct().sorted() + listOf("Favoriler") }
    var channel by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("Tümü") }
    var favorites by remember { mutableStateOf(IptvVault.favorites(context)) }
    var loading by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf("") }
    var playbackError by remember { mutableStateOf("") }
    var sourceType by remember { mutableStateOf("m3u") }
    var sourceUsername by remember { mutableStateOf("") }
    var sourcePassword by remember { mutableStateOf("") }
    var epgAddress by remember { mutableStateOf("") }
    var programs by remember { mutableStateOf<List<IptvProgram>>(emptyList()) }
    var controls by remember { mutableStateOf(true) }
    var aspect by remember { mutableIntStateOf(0) }
    var playerVolume by remember { mutableFloatStateOf(1f) }
    var showChannelInfo by remember { mutableStateOf(false) }
    var sourceDialog by remember { mutableStateOf(false) }
    var sourceListDialog by remember { mutableStateOf(false) }
    var sources by remember { mutableStateOf(IptvVault.load(context)) }
    var activeSourceId by remember { mutableStateOf("") }
    val player = remember { ExoPlayer.Builder(context).build() }
    val prefs = remember { context.getSharedPreferences("haytv_player", android.content.Context.MODE_PRIVATE) }
    var sourceUrl by remember { mutableStateOf(prefs.getString("source_url", "") ?: "") }
    val scope = rememberCoroutineScope()
    val currentChannel = channels.getOrNull(channel)
    val currentProgram = programs.firstOrNull { it.channelId == currentChannel?.epgId && it.startMillis <= System.currentTimeMillis() && it.endMillis > System.currentTimeMillis() }
    val visibleChannels = remember(channels, category, favorites) {
        when (category) {
            "Tümü" -> channels
            "Favoriler" -> channels.filter { IptvVault.isFavorite(favorites, it.id, it.sourceId) }
            else -> channels.filter { (it.group.ifBlank { "Diğer" }) == category }
        }
    }
    fun stepChannel(delta: Int) {
        if (visibleChannels.isEmpty()) return
        val position = visibleChannels.indexOf(currentChannel).coerceAtLeast(0)
        val next = visibleChannels[(position + delta).coerceIn(0, visibleChannels.lastIndex)]
        channel = channels.indexOf(next).coerceAtLeast(0)
    }
    LaunchedEffect(category, visibleChannels) {
        if (visibleChannels.isNotEmpty() && currentChannel !in visibleChannels) {
            channel = channels.indexOf(visibleChannels.first()).coerceAtLeast(0)
        }
    }
    LaunchedEffect(Unit) {
        sources = IptvVault.load(context)
        val saved = sources.firstOrNull()
        if (saved != null) {
            activeSourceId = saved.id
            loading = true
            runCatching {
                val allEntries = loadHayTvEntries(context, saved)
                IptvHomeContentRepository.save(context, saved, allEntries)
                programs = runCatching { loadHayTvEpg(saved) }.getOrDefault(emptyList())
                allEntries.filter { it.kind == "live" }.map { it.copy(sourceId = saved.id) }
            }.onSuccess { entries -> channels = entries; channel = 0 }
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
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.message ?: "Yayın oynatılamadı. Kaynak adresini kontrol edin."
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    androidx.activity.compose.BackHandler(onBack = onBack)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF080B14)).focusable().onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || controls) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionUp, Key.DirectionLeft -> { stepChannel(-1); true }
                Key.DirectionDown, Key.DirectionRight -> { stepChannel(1); true }
                Key.Enter, Key.DirectionCenter -> { controls = true; true }
                else -> false
            }
        }.pointerInput(channel, visibleChannels) { detectHorizontalDragGestures { _, amount -> if (amount > 35f) stepChannel(-1) else if (amount < -35f) stepChannel(1) } }) {
        val compact = maxHeight < 650.dp
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17243B), Color(0xFF090D19), Color(0xFF291833))))) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x667E43C6), Color.Transparent), radius = 1000f)))
            AndroidView(
                factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = false; setShutterBackgroundColor(android.graphics.Color.TRANSPARENT); resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT } },
                update = { view -> view.player = player; view.resizeMode = when (aspect) { 1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; 2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT } },
                modifier = Modifier.fillMaxWidth().fillMaxHeight(.58f).align(Alignment.TopCenter)
            )
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(TvPurple), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                        Spacer(Modifier.width(10.dp))
                        Column { Text("HayTv Player", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("CANLI YAYIN", color = Color(0xFFC6A6F0), fontSize = 10.sp, letterSpacing = 2.sp) }
                    }
                    Spacer(Modifier.weight(1f))
                    GlassPill { Row(verticalAlignment = Alignment.CenterVertically) { Text(currentChannel?.name ?: "Kaynak ekleyin", color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.width(10.dp)); Box(Modifier.size(7.dp).clip(CircleShape).background(Color.Red)); Text(" CANLI", color = Color.White, fontSize = 12.sp) } }
                    Spacer(Modifier.width(10.dp))
                    GlassButton(Icons.Rounded.Wifi, "Bağlantı") {}
                    GlassButton(Icons.Rounded.Settings, "Ayarlar") { controls = !controls }
                }
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    if (controls) {
                        Column(Modifier.width(66.dp).clip(RoundedCornerShape(22.dp)).background(TvGlass).border(1.dp, Color.White.copy(.14f), RoundedCornerShape(22.dp)).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            SideAction(Icons.Rounded.VolumeUp, "Ses +") { playerVolume = (playerVolume + .1f).coerceAtMost(1f); player.volume = playerVolume }
                            Text("${(playerVolume * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                            SideAction(Icons.Rounded.VolumeDown, "Ses −") { playerVolume = (playerVolume - .1f).coerceAtLeast(0f); player.volume = playerVolume }
                            Divider(color = Color.White.copy(.18f), modifier = Modifier.width(36.dp))
                            SideAction(Icons.Rounded.Star, "Favori", currentChannel?.let { IptvVault.isFavorite(favorites, it.id, it.sourceId) } == true) { currentChannel?.let { favorites = IptvVault.toggleFavorite(context, it.id, it.sourceId) } }
                            SideAction(Icons.Rounded.AspectRatio, "Görüntü") { aspect = (aspect + 1) % 3 }
                            SideAction(Icons.Rounded.ClosedCaption, "Altyazı") { runCatching { TrackSelectionDialogBuilder(context, "Altyazı", player, C.TRACK_TYPE_TEXT).setShowDisableOption(true).build().show() } }
                            SideAction(Icons.Rounded.Audiotrack, "Ses dili") { runCatching { TrackSelectionDialogBuilder(context, "Ses dili", player, C.TRACK_TYPE_AUDIO).build().show() } }
                            SideAction(Icons.Rounded.Info, "Bilgi") { showChannelInfo = true }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.weight(4f).padding(start = 14.dp)) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(TvGlass).border(1.dp, Color.White.copy(.15f), RoundedCornerShape(19.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(72.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF252B3B)), contentAlignment = Alignment.Center) { if (!currentChannel?.logo.isNullOrBlank()) AsyncImage(model = currentChannel?.logo, contentDescription = currentChannel?.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp)) else Text(currentChannel?.name ?: "HayTv", color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, fontSize = 15.sp) }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) { Text("ŞİMDİ", color = Color(0xFFC7A8EF), fontSize = 10.sp, letterSpacing = 1.5.sp); Text(currentChannel?.name ?: "Henüz kanal yok", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold); Text(playbackError.ifBlank { currentProgram?.title ?: currentChannel?.group?.ifBlank { "Canlı kanal" } ?: "M3U veya yayın adresi ekleyin" }, color = if (playbackError.isBlank()) Color(0xFFCBD0DA) else Color(0xFFFF9A9A), fontSize = 13.sp) }
                            Column(Modifier.width(190.dp)) { Text("YAYIN DURUMU", color = Color(0xFFC7A8EF), fontSize = 10.sp); Text(if (currentChannel == null) "Kaynak bekleniyor" else "Kanal seçildi", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(.18f))) { Box(Modifier.fillMaxWidth(.48f).fillMaxHeight().background(TvPurple)) } }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            categories.forEach { item -> val selected = category == item; Box(Modifier.clip(CircleShape).background(if (selected) Brush.horizontalGradient(listOf(TvPurple, Color(0xFF6735C8))) else Brush.horizontalGradient(listOf(TvGlass, TvGlass))).border(1.dp, if (selected) Color(0xFFC99AFF) else Color.White.copy(.13f), CircleShape).clickable { category = item }.padding(horizontal = 18.dp, vertical = 10.dp)) { Text(item, color = Color.White, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) } }
                        }
                        Spacer(Modifier.height(9.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            visibleChannels.take(8).forEach { entry -> val index = channels.indexOf(entry); val selected = index == channel; Column(Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Color(0xFF291642) else TvGlass).border(if (selected) 2.dp else 1.dp, if (selected) TvPurple else Color.White.copy(.12f), RoundedCornerShape(14.dp)).clickable { channel = index }.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(entry.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1); Text(if (selected) "SEÇİLİ" else entry.group.ifBlank { "CANLI" }, color = Color(0xFFB9BFCB), fontSize = 8.sp, maxLines = 1) } }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xE6090D17)).border(1.dp, Color.White.copy(.15f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton(if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat") { if (player.isPlaying) player.pause() else player.play() }
                    GlassButton(Icons.Rounded.SkipPrevious, "Önceki kanal") { stepChannel(-1) }
                    GlassButton(Icons.Rounded.SkipNext, "Sonraki kanal") { stepChannel(1) }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(.18f))) { Box(Modifier.fillMaxWidth(.48f).fillMaxHeight().background(TvPurple)) }
                    Spacer(Modifier.width(16.dp))
                    Text(if (currentChannel == null) "KAYNAK YOK" else "CANLI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(18.dp))
                    GlassPill { Row(Modifier.clickable { sourceListDialog = true }, verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Layers, null, tint = Color.White); Spacer(Modifier.width(7.dp)); Text("Kaynaklar", color = Color.White, fontSize = 13.sp) } }
                    Spacer(Modifier.width(10.dp))
                    GlassButton(Icons.Rounded.Fullscreen, "Tam ekran") { controls = !controls }
                }
            }
        }
        if (sourceListDialog) AlertDialog(onDismissRequest = { sourceListDialog = false }, containerColor = Color(0xFF171522), title = { Text("Kayıtlı kaynaklar", color = Color.White) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { if (sources.isEmpty()) Text("Henüz kayıtlı kaynak yok.", color = Color(0xFFB9B1C8)); if (loading) CircularProgressIndicator(color = TvPurple); if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A), fontSize = 12.sp); sources.forEach { item -> TextButton(onClick = { scope.launch { loading = true; sourceError = ""; runCatching { val allEntries = loadHayTvEntries(context, item); IptvHomeContentRepository.save(context, item, allEntries); programs = runCatching { loadHayTvEpg(item) }.getOrDefault(emptyList()); val liveEntries = allEntries.filter { it.kind == "live" }; require(liveEntries.isNotEmpty()) { "Bu kaynakta canlı kanal bulunamadı." }; channels = liveEntries.map { it.copy(sourceId = item.id) }; channel = 0; category = "Tümü"; activeSourceId = item.id }.onFailure { sourceError = it.message ?: "Kaynak açılamadı." }; loading = false; if (sourceError.isBlank()) sourceListDialog = false } }, modifier = Modifier.fillMaxWidth(), enabled = !loading) { Column(Modifier.fillMaxWidth()) { Text(item.name + if (item.id == activeSourceId) " • ETKİN" else "", color = Color.White); Text(if (item.type == "xtream") "Xtream" else item.type.uppercase(), color = Color(0xFFB9B1C8), fontSize = 11.sp) } } } } }, confirmButton = { TextButton(onClick = { sourceListDialog = false; sourceDialog = true }) { Text("Kaynak ekle") } }, dismissButton = { TextButton(onClick = { sourceListDialog = false }) { Text("Kapat") } })
        if (showChannelInfo) AlertDialog(onDismissRequest = { showChannelInfo = false }, containerColor = Color(0xFF171522), title = { Text("Kanal bilgisi", color = Color.White) }, text = { Column { Text(currentChannel?.name ?: "Kanal seçilmedi", color = Color.White); Text(currentChannel?.group ?: "Kategori bilgisi yok", color = Color(0xFFB9B1C8)); Text(currentChannel?.epgId?.takeIf { it.isNotBlank() } ?: "EPG kimliği yok", color = Color(0xFFB9B1C8)); Text(currentProgram?.title ?: "Şu anki program bilgisi yok", color = Color.White) } }, confirmButton = { TextButton(onClick = { showChannelInfo = false }) { Text("Kapat") } })
        if (sourceDialog) AlertDialog(onDismissRequest = { sourceDialog = false }, containerColor = Color(0xFF171522), title = { Text("Kaynak ekle", color = Color.White) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Yalnızca yayınını kullanma izniniz bulunan kaynakları ekleyin.", color = Color(0xFFD8D1E4))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("m3u" to "M3U", "xtream" to "Xtream", "url" to "Tekil URL").forEach { (value, label) ->
                        FilterChip(selected = sourceType == value, onClick = { sourceType = value; sourceError = "" }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it; sourceError = "" }, label = { Text(if (sourceType == "xtream") "Xtream sunucu adresi" else if (sourceType == "url") "Doğrudan yayın adresi" else "M3U liste adresi") }, singleLine = true)
                if (sourceType == "xtream") {
                    OutlinedTextField(value = sourceUsername, onValueChange = { sourceUsername = it }, label = { Text("Kullanıcı adı") }, singleLine = true)
                    OutlinedTextField(value = sourcePassword, onValueChange = { sourcePassword = it }, label = { Text("Şifre") }, singleLine = true)
                }
                OutlinedTextField(value = epgAddress, onValueChange = { epgAddress = it }, label = { Text("EPG / XMLTV adresi (isteğe bağlı)") }, singleLine = true)
                if (loading) CircularProgressIndicator(color = TvPurple)
                if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF9A9A), fontSize = 12.sp)
                Text("M3U, Xtream ve XMLTV kaynakları güvenli biçimde kaydedilir; kanal verileri ve program rehberi kaynaktan alınır.", color = Color(0xFFB9B1C8), fontSize = 12.sp)
            }
        }, confirmButton = { TextButton(onClick = {
            val parsed = runCatching { android.net.Uri.parse(sourceUrl.trim()) }.getOrNull()
            if (parsed != null && parsed.scheme in listOf("http", "https") && !parsed.host.isNullOrBlank() && !loading) {
                scope.launch {
                    loading = true
                    sourceError = ""
                    val address = parsed.toString()
                    val type = sourceType
                    val source = IptvSource(
                        id = "haytv-" + (address + sourceUsername).hashCode(), name = "HayTv Kaynağı",
                        type = type, address = address, username = sourceUsername.trim(),
                        password = sourcePassword, epgUrl = epgAddress.trim()
                    )
                    runCatching {
                        require(type != "xtream" || (source.username.isNotBlank() && source.password.isNotBlank())) { "Xtream kullanıcı adı ve şifresi gerekli." }
                        val allEntries = loadHayTvEntries(context, source)
                        val loaded = allEntries.filter { it.kind == "live" }
                        require(loaded.isNotEmpty()) { "Kaynakta canlı kanal bulunamadı." }
                        IptvHomeContentRepository.save(context, source, allEntries)
                        programs = runCatching { loadHayTvEpg(source) }.getOrDefault(emptyList())
                        val saved = (IptvVault.load(context).filterNot { it.id == source.id } + source)
                        IptvVault.save(context, saved)
                        sources = saved
                        activeSourceId = source.id
                        prefs.edit().putString("source_url", address).apply()
                        channels = loaded.map { it.copy(sourceId = source.id) }
                        channel = 0
                        category = "Tümü"
                        sourceDialog = false
                    }.onFailure { sourceError = it.message ?: "Kaynak içe aktarılamadı." }
                    loading = false
                }
            } else if (!loading) sourceError = "Geçerli bir http:// veya https:// adresi girin."
        }) { Text(if (loading) "Yükleniyor…" else "Kaydet ve içe aktar") } }, dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Kapat") } })
    }
}

@Composable
private fun SideAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null, tint = if (selected) TvPurple else Color.White, modifier = Modifier.size(19.dp)); Text(label, color = Color.White, fontSize = 9.sp) }
}

@Composable
private fun GlassButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) { Icon(icon, label, tint = Color.White) }
}

@Composable
private fun GlassPill(content: @Composable () -> Unit) {
    Box(Modifier.clip(CircleShape).background(TvGlass).border(1.dp, Color.White.copy(.15f), CircleShape).padding(horizontal = 13.dp, vertical = 9.dp)) { content() }
}
