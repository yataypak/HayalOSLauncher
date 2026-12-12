package com.hayalos.launcher

import android.content.Context
import android.net.Uri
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout

private val TvPurple = Color(0xFF9B45FF)
private val TvGlass = Color(0xC9161B2A)

@Composable
fun HayTvPlayerPage(onBack: () -> Unit) {
    val channels = listOf("TRT 1", "TRT HABER", "a tv", "NOW", "SHOW", "STAR", "KANAL D", "TV8")
    val categories = listOf("Tümü", "Ulusal", "Haber", "Spor", "Belgesel", "Çocuk", "Müzik", "Yerel", "Favoriler")
    var channel by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("Tümü") }
    var favorite by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var controls by remember { mutableStateOf(true) }
    var sourceDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val sourcePrefs = remember { context.getSharedPreferences("haytv_player", Context.MODE_PRIVATE) }
    var sourceUrl by remember { mutableStateOf(sourcePrefs.getString("source_url", "") ?: "") }
    var sourceError by remember { mutableStateOf("") }
    val player = remember(context) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player) { onDispose { player.release() } }
    androidx.activity.compose.BackHandler(onBack = onBack)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF080B14)).focusable().onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionUp -> { channel = (channel - 1).coerceAtLeast(0); true }
                Key.DirectionDown -> { channel = (channel + 1).coerceAtMost(channels.lastIndex); true }
                Key.DirectionLeft -> { channel = (channel - 1).coerceAtLeast(0); true }
                Key.DirectionRight -> { channel = (channel + 1).coerceAtMost(channels.lastIndex); true }
                Key.Enter, Key.DirectionCenter -> { controls = !controls; true }
                else -> false
            }
        }.pointerInput(channel) { detectHorizontalDragGestures { change, amount -> if (amount > 35f) channel = (channel - 1).coerceAtLeast(0) else if (amount < -35f) channel = (channel + 1).coerceAtMost(channels.lastIndex) } }) {
        val compact = maxHeight < 650.dp
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF17243B), Color(0xFF090D19), Color(0xFF291833))))) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x667E43C6), Color.Transparent), radius = 1000f)))
            AndroidView(
                factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; setShutterBackgroundColor(android.graphics.Color.BLACK) } },
                update = { it.player = player },
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 420.dp).align(Alignment.Center).padding(horizontal = 34.dp, vertical = 70.dp)
            )
            Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(TvPurple), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                        Spacer(Modifier.width(10.dp))
                        Column { Text("HayTv Player", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("CANLI YAYIN", color = Color(0xFFC6A6F0), fontSize = 10.sp, letterSpacing = 2.sp) }
                    }
                    Spacer(Modifier.weight(1f))
                    GlassPill { Row(verticalAlignment = Alignment.CenterVertically) { Text(channels[channel], color = Color.White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.width(10.dp)); Box(Modifier.size(7.dp).clip(CircleShape).background(Color.Red)); Text(" CANLI", color = Color.White, fontSize = 12.sp) } }
                    Spacer(Modifier.width(10.dp))
                    GlassButton(Icons.Rounded.Wifi, "Bağlantı") {}
                    GlassButton(Icons.Rounded.Settings, "Ayarlar") { controls = !controls }
                }
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    if (controls) {
                        Column(Modifier.width(66.dp).clip(RoundedCornerShape(22.dp)).background(TvGlass).border(1.dp, Color.White.copy(.14f), RoundedCornerShape(22.dp)).padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(13.dp)) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = Color.White)
                            Text("%70", color = Color.White, fontSize = 11.sp)
                            Box(Modifier.width(5.dp).height(70.dp).clip(CircleShape).background(TvPurple))
                            Divider(color = Color.White.copy(.18f), modifier = Modifier.width(36.dp))
                            SideAction(Icons.Rounded.Star, "Favori", favorite) { favorite = !favorite }
                            SideAction(Icons.Rounded.AspectRatio, "Görüntü") {}
                            SideAction(Icons.Rounded.ClosedCaption, "Altyazı") {}
                            SideAction(Icons.Rounded.Audiotrack, "Ses dili") {}
                            SideAction(Icons.Rounded.Info, "Bilgi") {}
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.weight(4f).padding(start = 14.dp)) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(TvGlass).border(1.dp, Color.White.copy(.15f), RoundedCornerShape(19.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(72.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF252B3B)), contentAlignment = Alignment.Center) { Text(channels[channel], color = Color.White, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, fontSize = 15.sp) }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) { Text("ŞİMDİ", color = Color(0xFFC7A8EF), fontSize = 10.sp, letterSpacing = 1.5.sp); Text(if (channel == 0) "Canlı yayın" else channels[channel], color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold); Text("Yayın bilgisi ve program açıklaması", color = Color(0xFFCBD0DA), fontSize = 13.sp) }
                            Column(Modifier.width(190.dp)) { Text("YAYIN DURUMU", color = Color(0xFFC7A8EF), fontSize = 10.sp); Text("Canlı yayın", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp)); Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(.18f))) { Box(Modifier.fillMaxWidth(.48f).fillMaxHeight().background(TvPurple)) } }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            categories.forEach { item -> val selected = category == item; Box(Modifier.clip(CircleShape).background(if (selected) Brush.horizontalGradient(listOf(TvPurple, Color(0xFF6735C8))) else Brush.horizontalGradient(listOf(TvGlass, TvGlass))).border(1.dp, if (selected) Color(0xFFC99AFF) else Color.White.copy(.13f), CircleShape).clickable { category = item }.padding(horizontal = 18.dp, vertical = 10.dp)) { Text(item, color = Color.White, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) } }
                        }
                        Spacer(Modifier.height(9.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            channels.forEachIndexed { index, name -> val selected = index == channel; Column(Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Color(0xFF291642) else TvGlass).border(if (selected) 2.dp else 1.dp, if (selected) TvPurple else Color.White.copy(.12f), RoundedCornerShape(14.dp)).clickable { channel = index }.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 1); Text(if (selected) "SEÇİLİ" else "CANLI", color = Color(0xFFB9BFCB), fontSize = 8.sp) } }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xE6090D17)).border(1.dp, Color.White.copy(.15f), RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Oynat / duraklat") { if (player.isPlaying) { player.pause(); playing = false } else if (player.mediaItemCount > 0) { player.play(); playing = true } }
                    GlassButton(Icons.Rounded.Replay10, "Geri sar") {}
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(.18f))) { Box(Modifier.fillMaxWidth(.48f).fillMaxHeight().background(TvPurple)) }
                    Spacer(Modifier.width(16.dp))
                    Text("CANLI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(18.dp))
                    GlassPill { Row(Modifier.clickable { sourceDialog = true }, verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Layers, null, tint = Color.White); Spacer(Modifier.width(7.dp)); Text("Kaynaklar", color = Color.White, fontSize = 13.sp) } }
                    Spacer(Modifier.width(10.dp))
                    GlassButton(Icons.Rounded.Fullscreen, "Tam ekran") { controls = !controls }
                }
            }
        }
        if (sourceDialog) AlertDialog(onDismissRequest = { sourceDialog = false }, containerColor = Color(0xFF171522), title = { Text("Kaynak ekle", color = Color.White) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Yalnızca yayınını kullanma izniniz bulunan doğrudan yayın bağlantılarını ekleyin.", color = Color(0xFFD8D1E4))
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it; sourceError = "" }, label = { Text("HLS / M3U8 / MP4 yayın URL\u0027si") }, singleLine = true)
                if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFFF8A8A), fontSize = 12.sp)
                Text("M3U kanal listesi, Xtream hesabı ve EPG içe aktarma henüz bağlı değil.", color = Color(0xFFB9B1C8), fontSize = 12.sp)
            }
        }, confirmButton = { TextButton(onClick = {
            val uri = runCatching { Uri.parse(sourceUrl.trim()) }.getOrNull()
            if (uri != null && (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) {
                sourcePrefs.edit().putString("source_url", uri.toString()).apply()
                player.setMediaItem(MediaItem.fromUri(uri))
                player.prepare()
                player.play()
                playing = true
                sourceError = ""
                sourceDialog = false
            } else sourceError = "Geçerli bir http:// veya https:// yayın adresi girin."
        }) { Text("Kaydet ve oynat") } }, dismissButton = { TextButton(onClick = { sourceDialog = false }) { Text("Kapat") } })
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
