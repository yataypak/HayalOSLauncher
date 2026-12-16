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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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

private val RemoteBody = Color(0xFF17191D)
private val RemoteKey = Color(0xFF292D33)
private val RemoteText = Color(0xFFE8EBF0)
private val RemoteMuted = Color(0xFF9BA4B1)

@Composable
fun RemoteControlVisual(
    profile: String,
    configuredKeys: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit
) {
    val configured = configuredKeys.map { it.first }.toSet()
    val pulse by rememberInfiniteTransition(label = "remotePulse").animateFloat(
        initialValue = 0.97f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(800), repeatMode = RepeatMode.Reverse),
        label = "remotePulseScale"
    )

    @Composable
    fun button(
        label: String,
        code: Int,
        modifier: Modifier = Modifier,
        shape: RoundedCornerShape = RoundedCornerShape(50),
        accent: Color = RemoteKey,
        height: androidx.compose.ui.unit.Dp = 32.dp
    ) {
        val systemHandled = isRemoteKeySystemHandled(code)
        val mapped = !systemHandled && code in configured
        if (systemHandled) {
            Box(
                modifier.height(height).clip(shape)
                    .background(themeColor(Color(0xFF20242A), LocalTheme.current))
                    .border(1.dp, themeColor(Color(0xFF414750), LocalTheme.current), shape)
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(label, color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("SİSTEM", color = themeColor(Color(0xFF8A929D), LocalTheme.current), fontSize = 6.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            FocusBox(
                modifier.height(height),
                shape,
                selected = mapped,
                onClick = { onSelect(code) }
            ) { focused ->
                Box(
                    Modifier.fillMaxWidth().clip(shape).background(
                        if (focused || mapped) themeColor(Color(0xFF087F78), LocalTheme.current) else themeColor(accent, LocalTheme.current)
                    ).padding(horizontal = 5.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (focused || mapped) Color.White else themeColor(RemoteText, LocalTheme.current),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    @Composable
    fun dpad() {
        Column(
            Modifier.width(142.dp).clip(CircleShape)
                .background(themeColor(Color(0xFF30343A), LocalTheme.current))
                .border(2.dp, themeColor(Color(0xFF555B64), LocalTheme.current), CircleShape)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("▲", color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("◀", color = themeColor(RemoteMuted, LocalTheme.current), modifier = Modifier.weight(1f), fontSize = 13.sp)
                Box(Modifier.weight(1.2f).graphicsLayer { scaleX = pulse; scaleY = pulse }) {
                    button("OK", KeyEvent.KEYCODE_DPAD_CENTER, Modifier.fillMaxWidth(),
                        RoundedCornerShape(50), themeColor(Color(0xFF444B55), LocalTheme.current), 37.dp)
                }
                Text("▶", color = themeColor(RemoteMuted, LocalTheme.current), modifier = Modifier.weight(1f), fontSize = 13.sp)
            }
            Text("▼", color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }

    val title = when (profile) {
        "mibox" -> "XIAOMI • MI BOX S (1. NESİL)"
        "fire_tv" -> "AMAZON • ALEXA VOICE REMOTE"
        "samsung" -> "SAMSUNG • SMART REMOTE"
        "lg" -> "LG • MAGIC REMOTE"
        "hiremco" -> "HIREMCO • TV KUMANDASI"
        "arcelik" -> "ARÇELİK / BEKO • TV KUMANDASI"
        else -> "ANDROID TV • GOOGLE TV"
    }

    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 218.dp)
                .clip(RoundedCornerShape(38.dp))
                .background(themeColor(RemoteBody, LocalTheme.current))
                .border(1.dp, themeColor(Color(0xFF555B64), LocalTheme.current), RoundedCornerShape(38.dp))
                .padding(horizontal = 17.dp, vertical = 17.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("HAYALOS • TUŞ EŞLEŞTİRME", color = themeColor(Color(0xFF75DED2), LocalTheme.current), fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)

            when (profile) {
                "mibox" -> {
                    // Xiaomi Mi Box S (1st generation) / Mi TV Stick physical layout:
                    // Power, Assistant, circular D-pad, Back / Apps / Home,
                    // Netflix / Live TV, then the vertical volume rocker.
                    button("⏻", KeyEvent.KEYCODE_POWER, Modifier.width(42.dp), CircleShape.let { RoundedCornerShape(50) }, themeColor(Color(0xFF393E45), LocalTheme.current), 31.dp)
                    button("🎙 GOOGLE ASSISTANT", KeyEvent.KEYCODE_ASSIST, Modifier.width(126.dp), RoundedCornerShape(50), themeColor(Color(0xFF30343A), LocalTheme.current), 31.dp)
                    Spacer(Modifier.height(1.dp))
                    dpad()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        button("↶ BACK", KeyEvent.KEYCODE_BACK, Modifier.weight(1f))
                        button("APPS", KeyEvent.KEYCODE_GUIDE, Modifier.weight(1f))
                        button("⌂ HOME", KeyEvent.KEYCODE_HOME, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        button("NETFLIX", KeyEvent.KEYCODE_F2, Modifier.weight(1f), RoundedCornerShape(7.dp), themeColor(Color(0xFF8B2027), LocalTheme.current), 35.dp)
                        button("LIVE", KeyEvent.KEYCODE_TV, Modifier.weight(1f), RoundedCornerShape(7.dp), themeColor(Color(0xFF30343A), LocalTheme.current), 35.dp)
                    }
                    Column(
                        Modifier.width(54.dp).clip(RoundedCornerShape(22.dp))
                            .background(themeColor(Color(0xFF343941), LocalTheme.current)).padding(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        button("+", KeyEvent.KEYCODE_VOLUME_UP, Modifier.fillMaxWidth(), RoundedCornerShape(50), themeColor(Color(0xFF454B54), LocalTheme.current), 25.dp)
                        Box(Modifier.width(22.dp).height(1.dp).background(themeColor(Color(0xFF68717D), LocalTheme.current)))
                        button("−", KeyEvent.KEYCODE_VOLUME_DOWN, Modifier.fillMaxWidth(), RoundedCornerShape(50), themeColor(Color(0xFF454B54), LocalTheme.current), 25.dp)
                    }
                    Text("mi", color = themeColor(Color(0xFFE87536), LocalTheme.current), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Mi Box S (1. nesil) gerçek tuş sıralaması", color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 8.sp)
                }
                "fire_tv" -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        button("⏻", KeyEvent.KEYCODE_POWER, Modifier.width(43.dp), RoundedCornerShape(50))
                        button("MIC", KeyEvent.KEYCODE_F1, Modifier.width(43.dp), RoundedCornerShape(50), themeColor(Color(0xFF1764A5), LocalTheme.current))
                    }
                    dpad()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        button("BACK", KeyEvent.KEYCODE_BACK, Modifier.weight(1f))
                        button("HOME", KeyEvent.KEYCODE_HOME, Modifier.weight(1f))
                        button("MENU", KeyEvent.KEYCODE_MENU, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        button("⏪", KeyEvent.KEYCODE_MEDIA_REWIND, Modifier.weight(1f))
                        button("▶Ⅱ", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, Modifier.weight(1f))
                        button("⏩", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        button("VOL +/−", KeyEvent.KEYCODE_VOLUME_UP, Modifier.weight(1f))
                        button("MUTE", KeyEvent.KEYCODE_VOLUME_MUTE, Modifier.weight(1f))
                        button("GUIDE", KeyEvent.KEYCODE_GUIDE, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        button("NETFLIX / LIVE", KeyEvent.KEYCODE_F2, Modifier.weight(1f), RoundedCornerShape(7.dp), themeColor(Color(0xFF30343A), LocalTheme.current), 37.dp)
                        button("PRIME / YOUTUBE", KeyEvent.KEYCODE_F3, Modifier.weight(1f), RoundedCornerShape(7.dp), themeColor(Color(0xFF30343A), LocalTheme.current), 37.dp)
                    }
                    Text("Alexa Voice Remote tipi tuş dizilimi", color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 8.sp)
                }
                else -> {
                    // Compact smart-TV remote silhouette; buttons remain individually mappable.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        button("⏻", KeyEvent.KEYCODE_POWER, Modifier.width(42.dp))
                        button("INPUT", KeyEvent.KEYCODE_TV, Modifier.width(58.dp))
                    }
                    dpad()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        button("BACK", KeyEvent.KEYCODE_BACK, Modifier.weight(1f))
                        button("HOME", KeyEvent.KEYCODE_HOME, Modifier.weight(1f))
                        button("MENU", KeyEvent.KEYCODE_MENU, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        button("RED", KeyEvent.KEYCODE_PROG_RED, Modifier.weight(1f), RoundedCornerShape(50), themeColor(Color(0xFF9A2828), LocalTheme.current))
                        button("GREEN", KeyEvent.KEYCODE_PROG_GREEN, Modifier.weight(1f), RoundedCornerShape(50), themeColor(Color(0xFF267443), LocalTheme.current))
                        button("YELLOW", KeyEvent.KEYCODE_PROG_YELLOW, Modifier.weight(1f), RoundedCornerShape(50), themeColor(Color(0xFF9A7A22), LocalTheme.current))
                        button("BLUE", KeyEvent.KEYCODE_PROG_BLUE, Modifier.weight(1f), RoundedCornerShape(50), themeColor(Color(0xFF245D9A), LocalTheme.current))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        button("VOL −", KeyEvent.KEYCODE_VOLUME_DOWN, Modifier.weight(1f))
                        button("VOL +", KeyEvent.KEYCODE_VOLUME_UP, Modifier.weight(1f))
                        button("CH −", KeyEvent.KEYCODE_CHANNEL_DOWN, Modifier.weight(1f))
                        button("CH +", KeyEvent.KEYCODE_CHANNEL_UP, Modifier.weight(1f))
                    }
                    Text("Seçilen cihaz profiline ait tuşları eşleştir", color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 8.sp)
                }
            }

            Text(
                "Bir tuşa odaklanıp OK'a bas. Eşleştirme kısa / uzun / çift basma seçenekleriyle yapılır.",
                color = themeColor(RemoteMuted, LocalTheme.current), fontSize = 8.sp, lineHeight = 11.sp
            )
            Text(
                "D-pad yönleri gezinme içindir; yanlışlıkla komut atanmaması için kilitlidir.",
                color = themeColor(Color(0xFF75DED2), LocalTheme.current), fontSize = 8.sp, lineHeight = 11.sp
            )
        }
    }
}
