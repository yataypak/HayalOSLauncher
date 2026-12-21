package com.hayalos.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun UnifiedHomeEditor(ui: UiCtx, theme: AppTheme, sections: UnifiedHomeSections, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HayalDialogFocusGuard("unified_home_editor")
        CompositionLocalProvider(LocalFocusSection provides "unified_home_editor") {
        Column(Modifier.fillMaxWidth(.90f).widthIn(max = 680.dp).heightIn(max = 520.dp)
            .background(homePanel(theme), RoundedCornerShape(18.dp))
            .border(1.dp, theme.border1, RoundedCornerShape(18.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ANA EKRANI DÜZENLE", color = homeInk(theme), fontSize = 19.sp, fontWeight = FontWeight.Black)
            Text("Seçili görünüm: ${theme.title} • Değişiklikler anında kaydedilir.", color = homeMuted(theme), fontSize = 12.sp)
            val context = androidx.compose.ui.platform.LocalContext.current
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberHayalScrollState("unified_home_editor_scroll")), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("top" to "Üst menü", "poster" to "Büyük poster", "continue" to "İzlemeye devam et", "movies" to "Film İzle",
                    "series" to "Dizi İzle", "channels" to "TV İzle", "favorite_tv" to "Favori TV", "favorite_radio" to "Favori Radyo",
                    "radio" to "Radyo Dinle", "widgets" to "Ek widget rafı", "catalog_permission" to "İçerik erişimi hatırlatması", "dock" to "Dock").forEach { (key, label) ->
                    val visible = sections.visible(key) && when(key) { "continue" -> ui.cfg.wContinue.value; "dock" -> ui.cfg.wDock.value; else -> true }
                    FocusBox(Modifier.fillMaxWidth().height(35.dp), RoundedCornerShape(9.dp), onClick = {
                        sections.set(key, !visible)
                        if (key == "continue") ui.cfg.setBool("wContinue", ui.cfg.wContinue, !visible)
                        if (key == "dock") ui.cfg.setBool("wDock", ui.cfg.wDock, !visible)
                    }) { focused ->
                        Row(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if(focused) .20f else .07f), RoundedCornerShape(9.dp)).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = homeInk(theme), fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text(if (visible) "GÖRÜNÜR" else "EKLE", color = if(visible) theme.hues.c else homeMuted(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text("BÖLÜM BOYUTLARI", color = homeInk(theme), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Her görünüm kendi boyut ayarını saklar. Varsayılan %100; %80–120 arası düzenlenebilir.", color = homeMuted(theme), fontSize = 11.sp)
                listOf("top" to "Üst menü yüksekliği", "poster" to "Büyük afiş boyutu",
                    "continue" to "İzlemeye devam et boyutu", "movies" to "Film rafı yüksekliği",
                    "series" to "Dizi rafı yüksekliği", "channels" to "Kanal rafı yüksekliği",
                    "favorite_tv" to "Favori TV rafı", "favorite_radio" to "Favori radyo rafı",
                    "radio" to "Radyo rafı", "dock" to "Dock boyutu").forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(label, color = homeInk(theme), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        FocusBox(Modifier.width(40.dp).height(32.dp), RoundedCornerShape(8.dp), onClick = { sections.resize(key, -10) }) { focused ->
                            Box(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if (focused) .30f else .08f)), contentAlignment = Alignment.Center) { Text("−", color = homeInk(theme), fontSize = 18.sp) }
                        }
                        Text("%" + sections.sizePercent(key), color = homeInk(theme), fontSize = 12.sp, modifier = Modifier.width(46.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        FocusBox(Modifier.width(40.dp).height(32.dp), RoundedCornerShape(8.dp), onClick = { sections.resize(key, 10) }) { focused ->
                            Box(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if (focused) .30f else .08f)), contentAlignment = Alignment.Center) { Text("+", color = homeInk(theme), fontSize = 18.sp) }
                        }
                    }
                }
                Text("RAF SIRALAMASI", color = homeInk(theme), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                val labels = mapOf("favorite_tv" to "Favori TV", "favorite_radio" to "Favori Radyo", "movies" to "Film İzle",
                    "series" to "Dizi İzle", "channels" to "TV İzle", "radio" to "Radyo Dinle", "widgets" to "Widget rafı")
                sections.shelfOrder().forEachIndexed { index, key ->
                    androidx.compose.runtime.key(key) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("${index + 1}. ${labels[key] ?: key}", color = homeInk(theme), fontSize = 12.sp, modifier = Modifier.weight(1f))
                            if(index<4) Text("Sabit sıra", color=homeMuted(theme),fontSize=10.sp)
                            else {
                            FocusBox(Modifier.width(44.dp).height(32.dp), RoundedCornerShape(8.dp), onClick = { sections.moveShelf(key, -1) }) { focused ->
                                Box(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if (focused) .30f else .08f)), contentAlignment = Alignment.Center) { Text("↑", color = homeInk(theme), fontSize = 18.sp) }
                            }
                            FocusBox(Modifier.width(44.dp).height(32.dp), RoundedCornerShape(8.dp), onClick = { sections.moveShelf(key, 1) }) { focused ->
                                Box(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if (focused) .30f else .08f)), contentAlignment = Alignment.Center) { Text("↓", color = homeInk(theme), fontSize = 18.sp) }
                            }
                            }
                        }
                    }
                }
                Text("ÜST MENÜ ÖĞELERİ", color = homeInk(theme), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                listOf("home" to "Ana", "tv" to "HayPlayer", "haylife" to "HayLife", "haycast" to "HayCast", "search" to "Arama",
                    "weather" to "Hava durumu", "prayer" to "Namaz", "adhan" to "Ezan", "clock" to "Saat ve tarih", "qr" to "HayCast").forEach { (key, label) ->
                    val isNav = key in TopNavButtonPrefs.keys
                    val visible = if (isNav) TopNavButtonPrefs.visible(context, key) else TopMenuButtonPrefs.visible(context, key) &&
                        (key !in setOf("weather", "prayer", "clock") || widgetEnabled(ui.cfg, key))
                    FocusBox(Modifier.fillMaxWidth().height(35.dp), RoundedCornerShape(9.dp), onClick = {
                        if (isNav) TopNavButtonPrefs.setVisible(context, key, !visible)
                        else {
                            TopMenuButtonPrefs.setVisible(context, key, !visible)
                            if (key in setOf("weather", "prayer", "clock")) ui.cfg.setWidgetEnabled(key, !visible)
                        }
                    }) { focused ->
                        Row(Modifier.fillMaxSize().background(theme.hues.a.copy(alpha = if(focused) .20f else .07f), RoundedCornerShape(9.dp)).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = homeInk(theme), fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text(if (visible) "GÖRÜNÜR" else "EKLE", color = homeInk(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("Varsayılan", Icons.Rounded.Refresh, Modifier.weight(1f)) {
                    sections.reset()
                    ui.cfg.setBool("wContinue", ui.cfg.wContinue, true)
                    ui.cfg.setBool("wDock", ui.cfg.wDock, true)
                    TopNavButtonPrefs.keys.forEach { TopNavButtonPrefs.setVisible(context, it, true) }
                    TopMenuButtonPrefs.keys.forEach { TopMenuButtonPrefs.setVisible(context, it, true) }
                    listOf("weather", "prayer", "clock").forEach { ui.cfg.setWidgetEnabled(it, true) }
                }
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.weight(1f)) { onDismiss(); ui.go("settings") }
                GlassButton("Tamam", Icons.Rounded.CheckCircle, Modifier.weight(1f), onClick = onDismiss)
            }
        }
        }
    }
}
