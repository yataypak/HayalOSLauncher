package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HayLifePage(ui: UiCtx, onBack: () -> Unit) {
    val theme = LocalTheme.current
    val entries = listOf("clock", "weather", "prayer", "quran", "calendar", "world", "exchange", "news", "sports", "notes", "timer", "analog", "system", "quick")
    val glyphs = listOf(Icons.Rounded.AccessTime, Icons.Rounded.WbSunny, Icons.Rounded.NightsStay, Icons.Rounded.MenuBook, Icons.Rounded.CalendarMonth, Icons.Rounded.Public, Icons.Rounded.ShowChart, Icons.Rounded.Article, Icons.Rounded.EmojiEvents, Icons.Rounded.EditNote, Icons.Rounded.Timer, Icons.Rounded.WatchLater, Icons.Rounded.Monitor, Icons.Rounded.Tune)
    var selected by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = selected.isNotBlank()) { selected = "" }
    Column(Modifier.fillMaxSize().then(if(theme.isArtReferenceTheme()) Modifier else Modifier.background(homeBackgroundBrush(theme))).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_haylife), "HayLife", tint = Color.Unspecified, modifier = Modifier.size(42.dp))
            Column(Modifier.weight(1f)) {
                Text("HayLife", color = homeInk(theme), fontSize = 24.sp, fontFamily = artTitleFont(theme), fontWeight = if (theme.isArtReferenceTheme()) FontWeight.Normal else FontWeight.Black)
                Text("Yaşam merkezi", color = homeMuted(theme), fontSize = 12.sp)
            }
            GlassButton("Geri", Icons.Rounded.ArrowBack) { if (selected.isNotBlank()) selected = "" else onBack() }
        }
        if (selected.isBlank()) {
            LazyVerticalGrid(columns = GridCells.Adaptive(if(theme.isParchmentTheme()) 128.dp else if(theme.isArtReferenceTheme()) 170.dp else 145.dp), modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(entries, key = { it }) { key ->
                    val index = entries.indexOf(key)
                    val enabled = widgetEnabled(ui.cfg, key)
                    val accent = homePalette(theme)[index % homePalette(theme).size]
                    val shape = RoundedCornerShape(if(theme.isParchmentTheme()) 8.dp else if(theme.isArtReferenceTheme()) 14.dp else 10.dp)
                    FocusBox(Modifier.fillMaxWidth().height(90.dp), shape, onClick = { selected = key }) { focused ->
                        Column(Modifier.fillMaxSize().background(hayalSurfaceBrush(theme, focused, accent = accent), shape)
                            .border(if (focused) 2.dp else 1.dp, hayalOutline(theme, focused), shape).artFrame(theme,focused).padding(10.dp),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(glyphs[index], contentDescription = null, tint = if (focused) homeFocus(theme) else homeInk(theme), modifier = Modifier.size(28.dp))
                            Text(widgetTitle(key), color = homeInk(theme), fontSize = 12.sp, fontFamily = artTitleFont(theme), fontWeight = FontWeight.Bold)
                            if (!enabled) Text("Kapalı", color = homeMuted(theme), fontSize = 10.sp)
                        }
                    }
                }
            }
        } else {
            Text(widgetTitle(selected), color = homeInk(theme), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (widgetEnabled(ui.cfg, selected)) {
                StudioWidget(selected, ui, Modifier.weight(1f).fillMaxWidth())
                if (selected == "quran") GlassButton("Kur'an'ı aç", Icons.Rounded.Settings) { ui.go("quran") }
                if (selected == "prayer") GlassButton("Namaz ayarları", Icons.Rounded.Settings) { ui.go("prayer_settings") }
            } else {
                Text("Bu özellik ayarlarda kapalı.", color = homeMuted(theme), fontSize = 12.sp)
                GlassButton("Etkinleştir", Icons.Rounded.Settings) { ui.cfg.setWidgetEnabled(selected, true) }
                GlassButton("Modül ayarları", Icons.Rounded.Settings) { ui.go("modules") }
            }
        }
    }
}
