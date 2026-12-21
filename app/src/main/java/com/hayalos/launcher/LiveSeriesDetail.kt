@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
internal fun LiveSeriesDetail(
    series: IptvEntry,
    episodes: List<IptvEntry>,
    loading: Boolean,
    accent: Color,
    onBack: () -> Unit,
    onPlay: (IptvEntry) -> Unit
) {
    val sectionId = "livetv_series_${series.id}"
    val episodeIds = remember(episodes) { episodes.map { it.sourceId + "|" + it.id } }
    val episodeListState = rememberHayalLazyListState(sectionId, episodes.size)
    CompositionLocalProvider(LocalFocusSection provides sectionId) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color(0xFF101A28)).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VideoLibrary, null, tint=accent, modifier=Modifier.size(20.dp))
                Column {
                    Text("DİZİ DETAYI", color=accent, fontSize=9.sp, fontWeight=FontWeight.Black, letterSpacing=1.sp)
                    Text(series.name, color=Color.White, fontSize=19.sp, fontWeight=FontWeight.Black, maxLines=1, overflow=TextOverflow.Ellipsis)
                }
            }
            FocusBox(Modifier, RoundedCornerShape(9.dp), focusKey="series_back_${series.id}", contentId="series_back", onClick=onBack) { focused ->
                Row(Modifier.clip(RoundedCornerShape(9.dp))
                    .background(if(focused) accent.copy(alpha=.18f) else Color.White.copy(alpha=.07f))
                    .padding(horizontal=12.dp, vertical=9.dp), verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ArrowBack, null, tint=Color.White, modifier=Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Dizilere dön", color=Color.White, fontSize=9.sp, fontWeight=FontWeight.Bold)
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF17283A)).padding(13.dp), horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Box(Modifier.width(110.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0A1420)), contentAlignment=Alignment.Center) {
                if(series.logo.isNotBlank()) AsyncImage(series.logo, series.name, Modifier.fillMaxSize())
                else Icon(Icons.Rounded.VideoLibrary, null, tint=accent, modifier=Modifier.size(38.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(series.name, color=Color.White, fontSize=17.sp, fontWeight=FontWeight.Bold, maxLines=2, overflow=TextOverflow.Ellipsis)
                Text(listOf(series.releaseYear, series.genre, series.imdbRating.takeIf { it.isNotBlank() }?.let { "IMDb $it" })
                    .filterNotNull().filter { it.isNotBlank() }.joinToString("  •  ").ifBlank { series.group },
                    color=accent, fontSize=9.sp, fontWeight=FontWeight.Bold)
                Text(series.description.ifBlank { "Sezonları ve bölümleri aşağıdan seçerek izlemeye başlayabilirsin." },
                    color=Color(0xFFB4C0CE), fontSize=10.sp, maxLines=3, overflow=TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
            Text("SEZONLAR VE BÖLÜMLER", color=Color.White, fontSize=11.sp, fontWeight=FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text(if(loading) "Bölümler yükleniyor…" else episodes.size.toString()+" bölüm", color=Color(0xFF91A2B8), fontSize=9.sp)
        }
        if(episodes.isEmpty() && !loading) {
            Box(Modifier.fillMaxSize(), contentAlignment=Alignment.Center) {
                Text("Bu dizi için bölüm bulunamadı. Kaynağı yenileyip tekrar deneyebilirsin.", color=Color(0xFF91A2B8), fontSize=11.sp)
            }
        } else {
            LazyColumn(state=episodeListState, modifier=Modifier.fillMaxSize().focusRestorer(), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                var flatIndex = 0
                episodes.groupBy { it.group.ifBlank { "Bölümler" } }.toSortedMap(compareBy { it.removePrefix("Sezon ").toIntOrNull() ?: Int.MAX_VALUE })
                    .forEach { (season, itemsInSeason) ->
                        item(key="season-$season") {
                            Text(season.uppercase(), Modifier.fillMaxWidth().padding(top=5.dp, bottom=2.dp),
                                color=accent, fontSize=10.sp, fontWeight=FontWeight.Black)
                        }
                        val baseIdx = flatIndex
                        flatIndex += itemsInSeason.size
                        itemsIndexed(itemsInSeason, key={ _, it -> it.sourceId+"|"+it.id }) { idx, episode ->
                            val epContentId = episode.sourceId + "|" + episode.id
                            FocusBox(
                                Modifier.fillMaxWidth().height(58.dp),
                                RoundedCornerShape(11.dp),
                                focusKey=buildStableFocusKey("episode", epContentId, epContentId),
                                contentId=epContentId,
                                focusIndex=baseIdx + idx,
                                onClick={ onPlay(episode) }
                            ) { focused ->
                                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                                    .background(if(focused) accent.copy(alpha=.16f) else Color(0xFF19283A))
                                    .border(if(focused) 1.5.dp else 1.dp, if(focused) accent else Color.White.copy(alpha=.06f), RoundedCornerShape(11.dp))
                                    .padding(horizontal=12.dp),
                                    verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF0A1420)), contentAlignment=Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint=accent, modifier=Modifier.size(20.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(episode.name, color=Color.White, fontSize=10.sp, fontWeight=FontWeight.Bold, maxLines=1, overflow=TextOverflow.Ellipsis)
                                        Text(episode.description.ifBlank { episode.versionLabel.ifBlank { "Bölümü oynat" } },
                                            color=Color(0xFF91A2B8), fontSize=8.sp, maxLines=1, overflow=TextOverflow.Ellipsis)
                                    }
                                    Text("OYNAT", color=accent, fontSize=8.sp, fontWeight=FontWeight.Black)
                                }
                            }
                        }
                    }
            }
        }
    }
    }
}
