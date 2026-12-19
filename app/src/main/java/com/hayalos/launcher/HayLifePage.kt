package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.focusGroup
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class LifeEntry(val key: String, val category: String, val icon: ImageVector, val description: String)

private val lifeEntries = listOf(
    LifeEntry("clock", "Günlük", Icons.Rounded.AccessTime, "Saat, tarih ve görünüm"),
    LifeEntry("weather", "Günlük", Icons.Rounded.WbSunny, "Anlık hava ve tahmin"),
    LifeEntry("calendar", "Günlük", Icons.Rounded.CalendarMonth, "Günler ve aylık takvim"),
    LifeEntry("world", "Günlük", Icons.Rounded.Public, "Farklı şehirlerde saat"),
    LifeEntry("analog", "Günlük", Icons.Rounded.WatchLater, "Analog saat görünümü"),
    LifeEntry("prayer", "Manevi", Icons.Rounded.NightsStay, "Vakitler ve ezan ayarları"),
    LifeEntry("quran", "Manevi", Icons.Rounded.MenuBook, "Kur’an-ı Kerim okuyucu"),
    LifeEntry("news", "Gündem", Icons.Rounded.Article, "Haberler ve RSS kaynakları"),
    LifeEntry("sports", "Gündem", Icons.Rounded.EmojiEvents, "Spor akışı ve sonuçlar"),
    LifeEntry("exchange", "Gündem", Icons.Rounded.ShowChart, "Döviz kurları"),
    LifeEntry("notes", "Araçlar", Icons.Rounded.EditNote, "Kişisel notlarını düzenle"),
    LifeEntry("timer", "Araçlar", Icons.Rounded.Timer, "Geri sayım ve sesli uyarı"),
    LifeEntry("system", "Araçlar", Icons.Rounded.Monitor, "Cihaz ve sistem bilgileri"),
    LifeEntry("quick", "Araçlar", Icons.Rounded.Tune, "Hızlı sistem erişimi")
)

@Composable
internal fun HayLifePage(ui: UiCtx, onBack: () -> Unit) {
    val theme = LocalTheme.current
    val ctx = LocalContext.current
    val compact = LocalConfiguration.current.screenWidthDp < 600
    val prefs = remember(ctx) { ctx.getSharedPreferences("hayalos_life_center", 0) }
    var pinned by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet()).orEmpty().toSet()) }
    var selected by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Tümü") }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var editKey by rememberSaveable { mutableStateOf("") }
    var restoreKey by rememberSaveable { mutableStateOf("") }
    val cardFocus = remember { FocusRequester() }
    val current = lifeEntries.firstOrNull { it.key == selected }
    fun togglePin(key: String) {
        pinned = if (key in pinned) pinned - key else pinned + key
        prefs.edit().putStringSet("favorites", pinned).apply()
    }
    fun closeDetail() {
        restoreKey = selected
        selected = ""
    }
    BackHandler(enabled = selected.isNotBlank() || searching) {
        if (selected.isNotBlank()) closeDetail() else { searching = false; query = "" }
    }
    val shown = lifeEntries.filter { entry ->
        (category == "Tümü" || category == entry.category || (category == "Favoriler" && entry.key in pinned)) &&
            (query.isBlank() || widgetTitle(entry.key).contains(query.trim(), true) || entry.description.contains(query.trim(), true))
    }.sortedByDescending { it.key in pinned }
    LaunchedEffect(selected, restoreKey, shown.map { it.key }) {
        if (selected.isBlank() && restoreKey.isNotBlank() && shown.any { it.key == restoreKey }) {
            kotlinx.coroutines.delay(120)
            runCatching { cardFocus.requestFocus() }
            restoreKey = ""
        }
    }
    Column(Modifier.fillMaxSize().then(if (theme.isArtReferenceTheme()) Modifier else Modifier.background(homeBackgroundBrush(theme)))
        .padding(if (compact) 8.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_haylife), "HayLife", tint = homeFocus(theme), modifier = Modifier.size(if (compact) 30.dp else 42.dp))
            Column(Modifier.weight(1f)) {
                Text(current?.let { widgetTitle(it.key) } ?: "HayLife", color = homeInk(theme), fontSize = if (compact) 19.sp else 25.sp, fontFamily = artTitleFont(theme), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(current?.description ?: "Yaşam merkezi • ${lifeEntries.size} bileşen", color = homeMuted(theme), fontSize = if (compact) 10.sp else 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (current == null) GlassButton("Ara", Icons.Rounded.Search) { searching = !searching; if (!searching) query = "" }
            GlassButton("Geri", Icons.Rounded.ArrowBack) { if (current != null) closeDetail() else onBack() }
        }
        if (current == null) {
            if (searching) {
                val (editing, gate) = rememberTvKeyboardGate()
                OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().then(gate), readOnly = !editing, singleLine = true, label = { Text("HayLife içinde ara") })
                TvTextEditActions(query, onValueChange = { query = it })
            }
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Tümü", "Favoriler", "Günlük", "Manevi", "Gündem", "Araçlar"), key = { it }) { label ->
                    GlassButton(label, if (label == "Favoriler") Icons.Rounded.Star else Icons.Rounded.Tune, selected = category == label) { category = label }
                }
            }
            if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(if (category == "Favoriler" && query.isBlank()) "Henüz favori yok. Bileşeni açıp yıldızı seç." else "Aramana uygun bileşen bulunamadı.", color = homeMuted(theme), fontSize = 14.sp)
                }
            } else LazyVerticalGrid(columns = GridCells.Adaptive(if (compact) 132.dp else 180.dp), modifier = Modifier.weight(1f).fillMaxWidth().focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.key }) { entry ->
                    val enabled = widgetEnabled(ui.cfg, entry.key)
                    val palette = homePalette(theme)
                    val accent = palette[lifeEntries.indexOf(entry) % palette.size]
                    val shape = RoundedCornerShape(if (theme.isParchmentTheme()) 8.dp else 12.dp)
                    FocusBox(Modifier.fillMaxWidth().height(if (compact) 100.dp else 112.dp).then(if (entry.key == restoreKey) Modifier.focusRequester(cardFocus) else Modifier), shape,
                        onClick = { selected = entry.key }, onLongClick = { selected = entry.key; editKey = entry.key }) { focused ->
                        Column(Modifier.fillMaxSize().background(hayalSurfaceBrush(theme, focused, accent = accent), shape)
                            .border(if (focused) 2.dp else 1.dp, hayalOutline(theme, focused), shape).artFrame(theme, focused).padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(entry.icon, null, tint = if (focused) homeFocus(theme) else accent, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.weight(1f))
                                if (entry.key in pinned) Icon(Icons.Rounded.Star, "Favori", tint = accent, modifier = Modifier.size(16.dp))
                            }
                            Text(widgetTitle(entry.key), color = homeInk(theme), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.description, color = homeMuted(theme), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (enabled) "Etkin" else "Kapalı • açmak için seç", color = if (enabled) accent else homeMuted(theme), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            val enabled = widgetEnabled(ui.cfg, current.key)
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { GlassButton(if (current.key in pinned) "Favoriden çıkar" else "Favoriye ekle", if (current.key in pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder) { togglePin(current.key) } }
                item { GlassButton("Görünüm", Icons.Rounded.Settings) { editKey = current.key } }
                item { GlassButton("Modüller", Icons.Rounded.Tune) { ui.go("modules") } }
                if (current.key == "quran" && enabled) item { GlassButton("Kur’an’ı aç", Icons.Rounded.MenuBook) { ui.go("quran") } }
                if (current.key == "prayer" && enabled) item { GlassButton("Namaz ayarları", Icons.Rounded.Settings) { ui.go("prayer_settings") } }
                if (current.key == "notes" && enabled) item { GlassButton("Notu düzenle", Icons.Rounded.EditNote) { ui.editNote() } }
                if (current.key == "quick" && enabled) item { GlassButton("Hızlı ayarlar", Icons.Rounded.Tune) { ui.quick() } }
            }
            if (enabled) {
                StudioWidget(current.key, ui, Modifier.weight(1f).fillMaxWidth(), fullDetail = true)
            } else {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(current.icon, null, tint = homeMuted(theme), modifier = Modifier.size(48.dp))
                    Text("Bu bileşen kapalı", color = homeInk(theme), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("İlgili modülün de etkin olması gerekir.", color = homeMuted(theme), fontSize = 12.sp)
                    GlassButton("Etkinleştir", Icons.Rounded.Settings) { ui.cfg.setWidgetEnabled(current.key, true) }
                    if (!widgetEnabled(ui.cfg, current.key)) GlassButton("Modül ayarları", Icons.Rounded.Tune) { ui.go("modules") }
                }
            }
        }
    }
    if (editKey.isNotBlank()) {
        WidgetEditDialog(editKey, ui, ctx, theme.id) { editKey = "" }
    }
}
