@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun LiveGuideTimeline(
    entries: List<IptvEntry>,
    programs: List<IptvProgram>,
    nowMillis: Long,
    accent: Color,
    onPlay: (IptvEntry) -> Unit
) {
    val hourWidth = 190.dp
    val windowHours = 4
    val totalWidth = hourWidth * windowHours
    var timelineStart by rememberSaveable { mutableLongStateOf((nowMillis / 3_600_000L) * 3_600_000L) }
    var selected by remember { mutableStateOf<Pair<IptvEntry, IptvProgram>?>(null) }
    val scroll = rememberScrollState()
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, d MMM", Locale("tr", "TR")) }
    val end = timelineStart + windowHours * 3_600_000L
    val visibleChannels = remember(entries) { entries.filter { it.kind == "live" } }
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF101A28)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ELEKTRONİK YAYIN REHBERİ", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                Text(dateFormat.format(Date(timelineStart)) + "  •  4 saatlik yayın akışı", color = Color(0xFF91A2B8), fontSize = 9.sp)
            }
            GuideAction("Önceki", Icons.Rounded.ChevronLeft, accent) { timelineStart -= windowHours * 3_600_000L }
            GuideAction("Şimdi", Icons.Rounded.MyLocation, accent) { timelineStart = (nowMillis / 3_600_000L) * 3_600_000L }
            GuideAction("Sonraki", Icons.Rounded.ChevronRight, accent) { timelineStart += windowHours * 3_600_000L }
        }
        if(visibleChannels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Gösterilecek kanal bulunamadı.", color = Color(0xFF91A2B8), fontSize = 12.sp)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().height(35.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("KANAL", Modifier.width(170.dp).padding(start = 8.dp), color = Color(0xFF91A2B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                        Row(Modifier.width(totalWidth)) {
                            repeat(windowHours) { hour ->
                                Box(Modifier.width(hourWidth).fillMaxHeight().border(.5.dp, Color.White.copy(alpha=.08f)).padding(start=8.dp),
                                    contentAlignment = Alignment.CenterStart) {
                                    Text(timeFormat.format(Date(timelineStart + hour * 3_600_000L)), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                LazyColumn(Modifier.fillMaxSize().focusRestorer(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(visibleChannels, key = { it.sourceId + "|" + it.id }) { channel ->
                        val channelPrograms = programs.filter { p ->
                            (if(channel.epgId.isNotBlank()) p.channelId.equals(channel.epgId, true) else p.channelId.equals(channel.name.trim(), true)) &&
                                p.endMillis > timelineStart && p.startMillis < end
                        }.sortedBy { it.startMillis }
                        var channelFocused by remember(channel.id, channel.sourceId) { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(10.dp))
                            .background(if(channelFocused) accent.copy(alpha=.14f) else Color(0xFF172536))
                            .border(if(channelFocused) 2.dp else 0.dp, if(channelFocused) accent else Color.Transparent, RoundedCornerShape(10.dp)),
                            verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.width(170.dp).fillMaxHeight().onFocusChanged { channelFocused = it.isFocused }
                                .clickable { onPlay(channel) }.padding(horizontal=10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1420)), contentAlignment = Alignment.Center) {
                                    if(channel.logo.isNotBlank()) coil.compose.AsyncImage(channel.logo, channel.name, Modifier.fillMaxSize().padding(4.dp))
                                    else Icon(Icons.Rounded.LiveTv, null, tint=accent, modifier=Modifier.size(17.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(channel.name, color=Color.White, fontSize=10.sp, fontWeight=FontWeight.Bold, maxLines=1, overflow=TextOverflow.Ellipsis)
                                    Text("CANLI", color=accent, fontSize=8.sp, fontWeight=FontWeight.Black)
                                }
                            }
                            Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(scroll)) {
                                Box(Modifier.width(totalWidth).fillMaxHeight()) {
                                    Row(Modifier.fillMaxSize()) {
                                        repeat(windowHours) {
                                            Box(Modifier.width(hourWidth).fillMaxHeight().border(.5.dp, Color.White.copy(alpha=.07f)))
                                        }
                                    }
                                    channelPrograms.forEach { program ->
                                        var programFocused by remember(channel.id, program.startMillis) { mutableStateOf(false) }
                                        val start = maxOf(program.startMillis, timelineStart)
                                        val finish = minOf(program.endMillis, end)
                                        val x = ((start - timelineStart).toFloat() / 3_600_000f * 190f).coerceAtLeast(0f)
                                        val width = (((finish - start).toFloat() / 3_600_000f) * 190f).coerceAtLeast(55f)
                                        val current = nowMillis in program.startMillis until program.endMillis
                                        Row(Modifier.offset(x=x.dp, y=5.dp).width(width.dp).height(58.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if(current) accent.copy(alpha=.25f) else Color(0xFF203247))
                                            .border(if(current || programFocused) 1.5.dp else .5.dp,
                                                if(programFocused) Color.White else if(current) accent else Color.White.copy(alpha=.09f), RoundedCornerShape(8.dp))
                                            .onFocusChanged { programFocused = it.isFocused }
                                            .clickable { selected = channel to program }.padding(horizontal=7.dp, vertical=5.dp),
                                            verticalAlignment=Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(program.title, color=Color.White, fontSize=9.sp, fontWeight=FontWeight.Bold,
                                                    maxLines=2, overflow=TextOverflow.Ellipsis)
                                                Text(timeFormat.format(Date(program.startMillis)) + " – " + timeFormat.format(Date(program.endMillis)),
                                                    color=Color(0xFF9FB0C3), fontSize=7.sp)
                                                if(current) Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha=.15f))) {
                                                    val progress=((nowMillis-program.startMillis).toFloat()/(program.endMillis-program.startMillis).coerceAtLeast(1L)).coerceIn(0f,1f)
                                                    Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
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
    }
    selected?.let { (channel, program) ->
        AlertDialog(
            onDismissRequest = { selected = null },
            containerColor = Color(0xFF111C2A),
            title = { Text(program.title, color=Color.White, fontWeight=FontWeight.Bold) },
            text = {
                Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Text(channel.name, color=accent, fontSize=11.sp, fontWeight=FontWeight.Bold)
                    Text(dateFormat.format(Date(program.startMillis)) + "  •  " +
                        timeFormat.format(Date(program.startMillis)) + " – " + timeFormat.format(Date(program.endMillis)),
                        color=Color(0xFFB5C2D1), fontSize=10.sp)
                    val durationMinutes = ((program.endMillis - program.startMillis) / 60_000L).coerceAtLeast(0L)
                    val remainingMinutes = ((program.endMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
                    Text(if(nowMillis in program.startMillis until program.endMillis) "Şu anda yayında"
                        else if(program.startMillis > nowMillis) "Yakında başlayacak"
                        else "Program sona erdi", color=Color(0xFF91A2B8), fontSize=10.sp)
                    Text("Süre: $durationMinutes dakika" +
                        if(nowMillis in program.startMillis until program.endMillis) "  •  Bitişe $remainingMinutes dakika" else "",
                        color=Color(0xFFB5C2D1), fontSize=9.sp)
                    if(nowMillis in program.startMillis until program.endMillis) {
                        val progress = ((nowMillis-program.startMillis).toFloat() /
                            (program.endMillis-program.startMillis).coerceAtLeast(1L)).coerceIn(0f,1f)
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = Color.White.copy(alpha=.12f)
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick={ selected=null; onPlay(channel) }) { Text("Kanalı izle", color=accent) } },
            dismissButton = { TextButton(onClick={ selected=null }) { Text("Kapat", color=Color.White) } }
        )
    }
}

@Composable
private fun GuideAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(Modifier.height(40.dp).clip(RoundedCornerShape(9.dp))
        .background(if(focused) accent.copy(alpha=.18f) else Color.White.copy(alpha=.06f))
        .border(if(focused) 1.5.dp else 1.dp, if(focused) accent else Color.Transparent, RoundedCornerShape(9.dp))
        .onFocusChanged { focused = it.isFocused }
        .clickable(onClick=onClick).padding(horizontal=10.dp), verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint=accent, modifier=Modifier.size(14.dp))
        Text(label, color=Color.White, fontSize=9.sp, fontWeight=FontWeight.Bold)
    }
}
