package com.hayalos.launcher

import android.view.KeyEvent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

@Composable
fun RemoteControlVisual(
    profile: String,
    configuredKeys: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit
) {
    val brand = when (profile) {
        "mibox" -> "XIAOMI • MI REMOTE"
        "fire_tv" -> "AMAZON • FIRE TV"
        "hiremco" -> "HIREMCO TV"
        "samsung" -> "SAMSUNG SMART"
        "lg" -> "LG MAGIC REMOTE"
        "arcelik" -> "ARÇELİK / BEKO"
        else -> "ANDROID TV • GOOGLE TV"
    }
    val configured = configuredKeys.map { it.first }.toSet()
    val topButtons = when (profile) {
        "mibox" -> listOf("GOOGLE" to KeyEvent.KEYCODE_F1, "LIVE" to KeyEvent.KEYCODE_GUIDE, "INFO" to KeyEvent.KEYCODE_INFO)
        "fire_tv" -> listOf("VOICE" to KeyEvent.KEYCODE_F1, "TV" to KeyEvent.KEYCODE_TV, "INFO" to KeyEvent.KEYCODE_INFO)
        "samsung" -> listOf("GUIDE" to KeyEvent.KEYCODE_GUIDE, "INFO" to KeyEvent.KEYCODE_INFO, "TV" to KeyEvent.KEYCODE_TV)
        "hiremco", "lg", "arcelik" -> listOf("SOURCE" to KeyEvent.KEYCODE_F2, "GUIDE" to KeyEvent.KEYCODE_GUIDE, "INFO" to KeyEvent.KEYCODE_INFO)
        else -> listOf("INFO" to KeyEvent.KEYCODE_INFO, "GUIDE" to KeyEvent.KEYCODE_GUIDE, "TV" to KeyEvent.KEYCODE_TV)
    }
    val pulse by rememberInfiniteTransition(label = "remotePulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(850), repeatMode = RepeatMode.Reverse),
        label = "remotePulseScale"
    )

    @Composable
    fun key(label: String, code: Int, modifier: Modifier = Modifier, accent: Boolean = false) {
        val mapped = code in configured
        FocusBox(
            modifier.height(34.dp),
            RoundedCornerShape(11.dp),
            selected = mapped || accent,
            onClick = { onSelect(code) }
        ) { focused ->
            Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(
                    label,
                    color = if (focused || mapped || accent) Color.White else Color(0xFFB8C3D4),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }

    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 245.dp)
                .clip(RoundedCornerShape(34.dp))
                .background(Color(0xFF171E2B))
                .border(1.dp, Color(0xFF53647D), RoundedCornerShape(34.dp))
                .padding(horizontal = 13.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("HAYALOS • REMOTE MAPPER", color = Color(0xFF7FE5D7), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(brand, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                topButtons.forEach { (label, code) -> key(label, code, Modifier.weight(1f)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                key("PREV", KeyEvent.KEYCODE_MEDIA_PREVIOUS, Modifier.weight(1f))
                key("PLAY / PAUSE", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, Modifier.weight(1.6f), true)
                key("NEXT", KeyEvent.KEYCODE_MEDIA_NEXT, Modifier.weight(1f))
            }
            Column(
                Modifier.widthIn(max = 164.dp)
                    .clip(RoundedCornerShape(54.dp))
                    .background(Color(0xFF222D3E))
                    .padding(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("▲", color = Color(0xFF9AAAC0), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("◀", color = Color(0xFF9AAAC0), modifier = Modifier.weight(1f), fontSize = 14.sp)
                    Box(Modifier.weight(1.5f).graphicsLayer { scaleX = pulse; scaleY = pulse }) {
                        key("OK", KeyEvent.KEYCODE_DPAD_CENTER, Modifier.fillMaxWidth(), true)
                    }
                    Text("▶", color = Color(0xFF9AAAC0), modifier = Modifier.weight(1f), fontSize = 14.sp)
                }
                Text("▼", color = Color(0xFF9AAAC0), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                key("KIRMIZI", KeyEvent.KEYCODE_PROG_RED, Modifier.weight(1f))
                key("YEŞİL", KeyEvent.KEYCODE_PROG_GREEN, Modifier.weight(1f))
                key("SARI", KeyEvent.KEYCODE_PROG_YELLOW, Modifier.weight(1f))
                key("MAVİ", KeyEvent.KEYCODE_PROG_BLUE, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                key("CH −", KeyEvent.KEYCODE_CHANNEL_DOWN, Modifier.weight(1f))
                key("CH +", KeyEvent.KEYCODE_CHANNEL_UP, Modifier.weight(1f))
                key("ENTER", KeyEvent.KEYCODE_ENTER, Modifier.weight(1f))
            }
            Text(
                "Bir tuşa odaklanıp OK'a bas: kısa basma eşlemesi açılır. Diğer basma türlerini aşağıdaki listeden seçebilirsin.",
                color = Color(0xFF9AAAC0),
                fontSize = 8.sp,
                lineHeight = 11.sp
            )
            Text(
                "Yön okları Android TV gezinmesine ayrılmıştır; takılmaması için özel komut yakalamaz.",
                color = Color(0xFF7FE5D7),
                fontSize = 8.sp
            )
        }
    }
}
