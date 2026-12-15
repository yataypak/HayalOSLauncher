package com.hayalos.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HayalComingSoonPage(isGames: Boolean, onBack: () -> Unit) {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val tv = screenWidth >= 760
    val light = LocalTheme.current.light
    val accent = if (isGames) Color(0xFF7884A4) else Color(0xFF64899A)
    val transition = rememberInfiniteTransition(label = "coming-soon-float")
    val bob by transition.animateFloat(-7f, 7f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse), label = "coming-soon-bob")
    val pulse by transition.animateFloat(.97f, 1.03f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse), label = "coming-soon-pulse")
    val cards = if (isGames) listOf(
        Triple("🏎️", "YARIŞ", Color(0xFF526F91)), Triple("⚔️", "MACERA", Color(0xFF75678E)),
        Triple("⚽", "SPOR", Color(0xFF648779)), Triple("🧩", "BULMACA", Color(0xFF9A805F))
    ) else listOf(
        Triple("▶", "VİDEO", Color(0xFF587A9A)), Triple("♫", "MÜZİK", Color(0xFF6C8C83)),
        Triple("▣", "ARAÇLAR", Color(0xFF8B7B9C)), Triple("✦", "KEŞFET", Color(0xFF9A8466))
    )
    val background = if (light) Color(0xFFF3F5F7) else Color(0xFF080F1B)
    val surface = if (light) Color(0xFFE7EBF0) else Color(0xFF142236)
    val mainText = if (light) Color(0xFF263545) else Color(0xFFF2F5FA)
    val mutedText = if (light) Color(0xFF6E7B89) else Color(0xFF9EADC0)
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(background, if (light) Color(0xFFE9EDF2) else Color(0xFF101C2C), background)))) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(accent.copy(alpha = .09f), size.minDimension * .34f, androidx.compose.ui.geometry.Offset(size.width * .76f, size.height * .45f))
            drawCircle(accent.copy(alpha = .06f), size.minDimension * .22f, androidx.compose.ui.geometry.Offset(size.width * .18f, size.height * .76f))
        }
        Column(Modifier.fillMaxSize().padding(horizontal = if (tv) 34.dp else 16.dp, vertical = if (tv) 22.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HLogo(if (tv) 38.dp else 30.dp)
                Column(Modifier.padding(start = 10.dp).weight(1f)) {
                    Text(if (isGames) "HAYALOS  /  PLAY" else "HAYALOS  /  STORE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text(if (isGames) "Oyun dünyası hazırlanıyor" else "Uygulama dünyası hazırlanıyor", color = mainText, fontSize = if (tv) 15.sp else 12.sp, fontWeight = FontWeight.SemiBold)
                }
                FocusBox(Modifier.width(if (tv) 104.dp else 76.dp).height(38.dp), RoundedCornerShape(12.dp), onClick = onBack) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(if (focused) accent.copy(alpha = .22f) else surface).border(1.dp, accent.copy(alpha = if (focused) .8f else .25f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Text("←  GERİ", color = mainText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(if (isGames) "OYUNLAR" else "HAYSTORE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
            Text("ÇOK YAKINDA", color = mainText, fontSize = if (tv) 34.sp else 26.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp, modifier = Modifier.padding(top = 7.dp))
            Text(if (isGames) "Yeni oyunlar, özel koleksiyonlar ve TV için tasarlanmış eğlence tek yerde buluşacak." else "Uygulamalar, oyunlar ve özel HayalOS içerikleri tek bir mağazada buluşacak.", color = mutedText, fontSize = if (tv) 12.sp else 10.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp).fillMaxWidth(.86f))
            Row(Modifier.fillMaxWidth().padding(top = if (tv) 30.dp else 22.dp), horizontalArrangement = Arrangement.spacedBy(if (tv) 14.dp else 7.dp), verticalAlignment = Alignment.CenterVertically) {
                cards.forEachIndexed { index, item ->
                    Column(Modifier.weight(1f).offset(y = (if (index % 2 == 0) bob else -bob).dp).height(if (tv) 154.dp else 112.dp).clip(RoundedCornerShape(if (tv) 20.dp else 15.dp)).background(Brush.verticalGradient(listOf(item.third.copy(alpha = if (light) .18f else .34f), surface))).border(1.dp, item.third.copy(alpha = .42f), RoundedCornerShape(if (tv) 20.dp else 15.dp)).padding(if (tv) 12.dp else 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Box(Modifier.fillMaxWidth().weight(1f).graphicsLayer { scaleX = pulse; scaleY = pulse }, contentAlignment = Alignment.Center) {
                            Text(item.first, fontSize = if (tv) 43.sp else 31.sp)
                        }
                        Text(item.second, color = if (light) Color(0xFF3B4A5B) else Color(0xFFE0E7F0), fontSize = if (tv) 9.sp else 7.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp, maxLines = 1)
                    }
                }
            }
            Text(if (isGames) "Koleksiyonlar ve oyun kapakları çok yakında burada." else "Uygulama kartları ve mağaza görselleri çok yakında burada.", color = mutedText, fontSize = 9.sp, modifier = Modifier.padding(top = 16.dp))
            Spacer(Modifier.weight(1f))
            Text("HAYALOS  •  BEYOND THE SCREEN", color = mutedText.copy(alpha = .72f), fontSize = 8.sp, letterSpacing = 1.4.sp)
        }
    }
}