package com.hayalos.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Hues(val name: String, val a: Color, val b: Color, val c: Color)

val Palettes = listOf(
    Hues("Aurora", Color(0xFF38E8D0), Color(0xFF7C5CFF), Color(0xFF1B6BFF)),
    Hues("Nebula", Color(0xFFFF5FD2), Color(0xFF7A5CFF), Color(0xFF3BC9FF)),
    Hues("Kehribar", Color(0xFFFFB347), Color(0xFFFF5A5F), Color(0xFF9B2CFF)),
    Hues("Nane", Color(0xFF7CF29A), Color(0xFF2CC7B8), Color(0xFF3B82F6)),
    Hues("Gül", Color(0xFFFF8FB1), Color(0xFFC77DFF), Color(0xFFFFC2A1)),
    Hues("Mono", Color(0xFFE8ECF4), Color(0xFF8FA0B8), Color(0xFF5B6B84))
)

enum class Scene(val title: String, val icon: ImageVector, val hues: Hues?) {
    ALL("Tümü", Icons.Rounded.Apps, null),
    FAV("Favoriler", Icons.Rounded.Star, Hues("Altın", Color(0xFFFFD166), Color(0xFFFF9F43), Color(0xFFEF476F))),
    VIDEO("Sinema", Icons.Rounded.Movie, Hues("Sinema", Color(0xFFFF6B6B), Color(0xFFFFA94D), Color(0xFF9B2CFF))),
    GAME("Oyun", Icons.Rounded.SportsEsports, Hues("Oyun", Color(0xFFB36BFF), Color(0xFF3BC9FF), Color(0xFFFF4FD8))),
    MUSIC("Müzik", Icons.Rounded.MusicNote, Hues("Müzik", Color(0xFF5BF29A), Color(0xFF2CC7B8), Color(0xFF3B82F6))),
    TOOLS("Araçlar", Icons.Rounded.Build, Hues("Araç", Color(0xFF8FB4FF), Color(0xFF6C7BFF), Color(0xFF38E8D0)))
}

object Ink {
    val bg = Color(0xFF060911)
    val text = Color(0xFFF2F6FF)
    val muted = Color(0xFF93A1B8)
    val glass = Color(0x14FFFFFF)
    val glassHi = Color(0x26FFFFFF)
    val line = Color(0x24FFFFFF)
}

val LocalHues = compositionLocalOf { Palettes[0] }
val LocalHideDock = compositionLocalOf { false }

/** D-pad odağı olan, tıklanabilir cam yüzey. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    var longFired by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val h = LocalHues.current
    val grow = LocalFocusGrow.current
    val scale by animateFloatAsState(if (focused) grow else 1f, tween(120), label = "focusScale")
    val fill = when {
        focused -> Ink.glassHi
        selected -> h.a.copy(alpha = 0.16f)
        else -> Ink.glass
    }
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .border(if (focused) 2.dp else 1.dp, if (focused) h.a else if (selected) h.a.copy(alpha = 0.5f) else Ink.line, shape)
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val code = n.keyCode
                val isOk = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER ||
                    code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER || code == AndroidKeyEvent.KEYCODE_BUTTON_A
                val isMenu = code == AndroidKeyEvent.KEYCODE_MENU || code == AndroidKeyEvent.KEYCODE_INFO
                if (isMenu && onLongClick != null) {
                    if (e.type == KeyEventType.KeyDown && n.repeatCount == 0) onLongClick()
                    true
                } else if (isOk) {
                    if (e.type == KeyEventType.KeyDown) {
                        if (n.repeatCount == 0) { pressed = true; longFired = false }
                        else if (pressed && !longFired && onLongClick != null) { longFired = true; onLongClick() }
                    } else if (e.type == KeyEventType.KeyUp) {
                        // Uzun basmayla açılan menüde tuş bırakılınca ilk düğme yanlışlıkla çalışmasın: yalnızca bu düğmede başlayan basış sayılır.
                        if (pressed) { pressed = false; if (!longFired) onClick(); longFired = false }
                    }
                    true
                } else false
            }
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) { content(focused) }
}

@Composable
fun GlassButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val h = LocalHues.current
    FocusBox(modifier, RoundedCornerShape(14.dp), selected, onClick = onClick) { f ->
        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (f || selected) h.a else Ink.muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, color = if (f || selected) Ink.text else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun IconBtn(icon: ImageVector, onClick: () -> Unit) {
    val h = LocalHues.current
    FocusBox(Modifier.size(40.dp), CircleShape, onClick = onClick) { f ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun Gauge(pct: Int, title: String, sub: String, modifier: Modifier = Modifier) {
    val h = LocalHues.current
    val v by animateFloatAsState(pct.coerceIn(0, 100) / 100f, tween(900), label = "gauge")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 11.dp.toPx()
                val tl = Offset(sw / 2, sw / 2)
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(color = Ink.line, startAngle = 135f, sweepAngle = 270f, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
                drawArc(brush = Brush.linearGradient(listOf(h.a, h.b)), startAngle = 135f, sweepAngle = 270f * v, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text("$pct%", color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(sub, color = Ink.muted, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
fun AuroraBackground(h: Hues, style: Int, animate: Boolean) {
    val inf = rememberInfiniteTransition(label = "bg")
    val tAnim = inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "t")
    val stars = remember {
        val r = kotlin.random.Random(7)
        List(110) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.8f, r.nextFloat() * 6f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = if (animate) tAnim.value else 0.6f
        drawRect(Ink.bg)
        if (style == 2) {
            drawRect(Color.Black)
        } else {
            val w = size.width; val hh = size.height
            fun blob(c: Color, cx: Float, cy: Float, r: Float, a: Float) {
                drawCircle(brush = Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), center = Offset(cx, cy), radius = r), radius = r, center = Offset(cx, cy))
            }
            val a = if (style == 0) 0.34f else 0.16f
            blob(h.a, w * (0.25f + 0.18f * cos(t)), hh * (0.30f + 0.18f * sin(t)), w * 0.55f, a)
            blob(h.b, w * (0.78f + 0.12f * sin(t)), hh * (0.35f + 0.22f * cos(t)), w * 0.50f, a)
            blob(h.c, w * (0.50f + 0.20f * cos(t + 2f)), hh * (0.95f + 0.08f * sin(t + 1f)), w * 0.60f, a * 0.8f)
            if (style == 1) {
                stars.forEach { s ->
                    val tw = 0.5f + 0.5f * sin(t * 3f + s[3])
                    drawCircle(Color.White.copy(alpha = 0.18f + 0.6f * tw), radius = s[2].dp.toPx() * 0.7f, center = Offset(s[0] * w, s[1] * hh))
                }
            }
        }
    }
}
