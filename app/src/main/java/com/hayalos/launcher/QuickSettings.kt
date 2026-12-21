@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.hayalos.launcher

import com.hayalos.launcher.service.HayalNotificationListener

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

@Composable
private fun QTile(title: String, sub: String, icon: ImageVector, active: Boolean, modifier: Modifier, fr: FocusRequester? = null, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    val shape = RoundedCornerShape(24.dp)
    run {
        FocusBox(modifier.let { if (fr != null) it.focusRequester(fr) else it }, shape, selected = active, onClick = onClick) { f ->
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(if (active) h.a else themeColor(Color(0x33FFFFFF), LocalTheme.current)),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, null, tint = if (active) themeColor(Color(0xFF050609), LocalTheme.current) else Ink.text, modifier = Modifier.size(19.dp)) }
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(sub, color = if (f) h.a else Ink.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Telefondaki gibi hızlı ayarlar paneli: Wi‑Fi, Bluetooth, ses kaydırıcısı ve kısayollar. */
@Composable
fun QuickSettingsDialog(ui: UiCtx, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var muted by remember { mutableStateOf(try { audio.isStreamMute(AudioManager.STREAM_MUSIC) } catch (_: Exception) { false }) }
    var expandedQuickTile by remember { mutableStateOf<String?>(null) }
    val fr = remember { FocusRequester() }
    HayalDialogFocusGuard("quick_settings_dialog", firstFocusRequester = fr)
    val s = ui.live.stats
    val btOn = ui.live.bluetooth
    fun sync() {
        vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        muted = try { audio.isStreamMute(AudioManager.STREAM_MUSIC) } catch (_: Exception) { false }
        ui.live.volumePct = vol * 100 / max; ui.live.muted = muted
    }
    fun step(d: Int) {
        try { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (vol + d).coerceIn(0, max), 0) } catch (_: Exception) {}
        sync()
    }
    fun go(a: () -> Unit) { onDismiss(); a() }

    // Sistem ses tuşları veya fiziksel kumanda panel dışından sesi değiştirdiğinde de gösterge güncel kalsın.
    LaunchedEffect(Unit) {
        while (true) {
            sync()
            delay(500)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(themeColor(Color(0x99000000), LocalTheme.current)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }) {
            val phoneLayout = maxWidth < 600.dp
            val panelMaxHeight = (maxHeight - 24.dp).coerceAtLeast(240.dp)
            Column(
                Modifier.align(if (phoneLayout) Alignment.Center else Alignment.TopEnd)
                    .padding(if (phoneLayout) 8.dp else 12.dp)
                    .fillMaxWidth(if (phoneLayout) 0.94f else 0.48f)
                    .widthIn(max = if (phoneLayout) 520.dp else 430.dp)
                    .heightIn(max = panelMaxHeight).verticalScroll(rememberScrollState()).focusRestorer().focusGroup()
                    .clip(RoundedCornerShape(24.dp)).background(themeColor(Color(0xF0121A2E), LocalTheme.current))
                    .border(1.dp, Brush.linearGradient(listOf(h.a.copy(alpha = 0.7f), h.b.copy(alpha = 0.4f))), RoundedCornerShape(24.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HLogo(28.dp); Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Hızlı ayarlar", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(deviceName(), color = Ink.muted, fontSize = 9.sp)
                    }
                    IconBtn(Icons.Rounded.Close) { onDismiss() }
                }
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QTile("Wi‑Fi", if (s.netOn) s.net else "Çevrimdışı", if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, s.netOn, Modifier.weight(1f).fillMaxSize(), fr) { expandedQuickTile = if (expandedQuickTile == "wifi") null else "wifi" }
                    QTile("Bluetooth", when (btOn) { true -> "Açık"; false -> "Kapalı"; null -> "Yok" }, if (btOn == false) Icons.Rounded.BluetoothDisabled else Icons.Rounded.Bluetooth, btOn == true, Modifier.weight(1f).fillMaxSize()) { expandedQuickTile = if (expandedQuickTile == "bluetooth") null else "bluetooth" }
                }
                if (expandedQuickTile != null) {
                    val wifi = expandedQuickTile == "wifi"
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(themeColor(Color(0xFF1A263B), LocalTheme.current)).border(1.dp, h.a.copy(alpha = 0.35f), RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (wifi) "Wi-Fi bağlantısı" else "Bluetooth bağlantısı", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(if (wifi) { if (s.netOn) "Bağlı ağ: " + s.net else "Etkin Wi-Fi bağlantısı görünmüyor." } else { when (btOn) { true -> "Bluetooth açık."; false -> "Bluetooth kapalı."; null -> "Bluetooth durumu alınamıyor." } }, color = Ink.muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconBtn(Icons.Rounded.Close) { expandedQuickTile = null }
                        }
                        GlassButton(if (wifi) "Wi-Fi ağ panelini aç" else "Bluetooth cihazlarını yönet", Icons.Rounded.Settings, Modifier.fillMaxWidth()) {
                            go {
                                val action = if (wifi && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Settings.Panel.ACTION_WIFI
                                } else if (wifi) {
                                    Settings.ACTION_WIFI_SETTINGS
                                } else {
                                    Settings.ACTION_BLUETOOTH_SETTINGS
                                }
                                ui.system(action)
                            }
                        }
                    }
                }
                if (ui.cfg.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth().height(62.dp), forecast = true, editable = false)
                // Ses kaydırıcısı: Sol/Sağ ile ayarlanır, OK ile sessize alır
                Box(Modifier.onKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown) when (e.key) {
                        Key.DirectionLeft -> { step(-1); true }
                        Key.DirectionRight -> { step(1); true }
                        else -> false
                    } else false
                }) {
                    FocusBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(18.dp), onClick = {
                        try { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0) } catch (_: Exception) {}
                        sync()
                    }) { f ->
                        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (muted || vol == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Ses  %" + (if (muted) 0 else vol * 100 / max), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                                    val hh = 8.dp.toPx(); val y = (size.height - hh) / 2f
                                    drawRoundRect(h.a.copy(alpha = .20f), Offset(0f, y), Size(size.width, hh), androidx.compose.ui.geometry.CornerRadius(hh / 2))
                                    val w = size.width * (if (muted) 0f else vol.toFloat() / max)
                                    drawRoundRect(Brush.horizontalGradient(listOf(h.a, h.b)), Offset(0f, y), Size(w.coerceAtLeast(hh), hh), androidx.compose.ui.geometry.CornerRadius(hh / 2))
                                    drawCircle(Color.White, 6.dp.toPx(), Offset(w.coerceAtLeast(hh) - hh / 2, size.height / 2f))
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (f) "◀ ▶" else "", color = h.a, fontSize = 11.sp)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QTile("Ekran", "Görüntü ayarları", Icons.Rounded.Tune, false, Modifier.weight(1f).fillMaxSize()) { go { ui.system(Settings.ACTION_DISPLAY_SETTINGS) } }
                    QTile("Bildirimler", HayalNotificationListener.items.size.toString() + " bildirim", Icons.Rounded.Notifications, ui.live.notifCount > 0, Modifier.weight(1f).fillMaxSize()) { go { ui.go("notif") } }
                }
                Row(Modifier.fillMaxWidth().height(48.dp)) {
                    QTile("Ayarlar", "Tüm HayalOS ayarları", Icons.Rounded.Settings, false, Modifier.fillMaxSize()) { go { ui.go("settings") } }
                }
                GlassButton("Açık / son uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { go { ui.go("recent") } }
                GlassButton("Tüm kontrol merkezi", Icons.Rounded.Dashboard, Modifier.fillMaxWidth()) { go { ui.go("control") } }
            }
        }
    }
}

@Composable
fun NoteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val h = LocalTheme.current.hues
    var text by remember { mutableStateOf(initial) }
    val (noteEditing, noteKeyboardGate) = rememberTvKeyboardGate()
    HayalDialogFocusGuard("note_dialog")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth(0.92f).widthIn(max = 420.dp).clip(RoundedCornerShape(24.dp)).background(themeColor(Color(0xF2101828), LocalTheme.current)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Kişisel not", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Ana ekran widget'ında görünür. Yalnızca bu cihazda saklanır.", color = Ink.muted, fontSize = 10.sp)
            OutlinedTextField(
                value = text, onValueChange = { text = it }, readOnly = !noteEditing, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth().then(noteKeyboardGate),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Kaydet", Icons.Rounded.Edit) { onSave(text); onDismiss() }
                GlassButton("Temizle", Icons.Rounded.Close) { onSave(""); onDismiss() }
            }
        }
    }
}
