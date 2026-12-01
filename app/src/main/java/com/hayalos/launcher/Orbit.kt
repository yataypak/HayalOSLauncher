package com.hayalos.launcher

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Orbit: uygulamaların sonsuz bir yörüngede döndüğü merkez arayüz.
 * Sol/Sağ yörüngeyi döndürür, OK uygulamayı açar.
 */
@Composable
fun OrbitCarousel(
    apps: List<TvApp>,
    turn: Int,
    onTurn: (Int) -> Unit,
    onLaunch: (TvApp) -> Unit,
    visible: Int,
    curveDp: Int,
    iconDp: Int,
    animate: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val n = apps.size
    val h = LocalHues.current
    val density = LocalDensity.current
    val spec: AnimationSpec<Float> = if (animate) spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow) else snap()
    val pos by animateFloatAsState(turn.toFloat(), spec, label = "orbitPos")
    var focused by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "orbitRing")
    val ang = inf.animateFloat(0f, 360f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "ringAngle")

    Box(
        modifier
            .onKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && n > 0) {
                    when (e.key) {
                        Key.DirectionLeft -> { onTurn(turn - 1); true }
                        Key.DirectionRight -> { onTurn(turn + 1); true }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (e.nativeKeyEvent.repeatCount == 0) onLaunch(apps[Math.floorMod(turn, n)])
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
    ) {
        // Yörünge halkaları ve uydu noktası
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.325f
            val rx = size.width * 0.47f
            val ry = size.height * 0.30f
            val a = if (focused) 0.30f else 0.16f
            drawOval(h.a.copy(alpha = a), Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), style = Stroke(1.2.dp.toPx()))
            drawOval(h.b.copy(alpha = a * 0.6f), Offset(cx - rx * 0.78f, cy - ry * 0.78f), Size(rx * 1.56f, ry * 1.56f), style = Stroke(1.dp.toPx()))
            val ra = Math.toRadians((if (animate) ang.value else 40f).toDouble())
            val sx = cx + rx * cos(ra).toFloat()
            val sy = cy + ry * sin(ra).toFloat()
            drawCircle(Brush.radialGradient(listOf(h.a.copy(alpha = 0.9f), Color.Transparent), Offset(sx, sy), 16.dp.toPx()), 16.dp.toPx(), Offset(sx, sy))
            drawCircle(Color.White, 2.5.dp.toPx(), Offset(sx, sy))
            val rb = Math.toRadians(((if (animate) ang.value else 40f) * -1.6f + 120f).toDouble())
            val bx = cx + rx * 0.78f * cos(rb).toFloat()
            val by = cy + ry * 0.78f * sin(rb).toFloat()
            drawCircle(h.b.copy(alpha = 0.9f), 3.dp.toPx(), Offset(bx, by))
        }

        if (n == 0) {
            Text(
                "Bu sahnede uygulama yok", color = Ink.muted, fontSize = 14.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val spacingPx = with(density) { (maxWidth / (visible + 0.5f)).toPx() }
                val curvePx = with(density) { curveDp.dp.toPx() }
                val centerIdx = pos.roundToInt()
                val half = visible / 2
                val range = if (n <= visible) (-(n / 2))..((n - 1) / 2) else (-half)..half
                for (off in range) {
                    val idx = centerIdx + off
                    val app = apps[Math.floorMod(idx, n)]
                    key(app.pkg) {
                        val d = idx - pos
                        val ad = abs(d)
                        val isCenter = off == 0
                        Box(
                            Modifier
                                .align(BiasAlignment(0f, -0.35f))
                                .zIndex(10f - ad)
                                .graphicsLayer {
                                    val c = min(ad, 3f)
                                    translationX = d * spacingPx
                                    translationY = c * c * curvePx
                                    val s = (1.26f - 0.2f * ad).coerceAtLeast(0.5f)
                                    scaleX = s; scaleY = s
                                    alpha = (1f - 0.22f * ad).coerceIn(0f, 1f)
                                    rotationY = (-d * 13f).coerceIn(-48f, 48f)
                                    cameraDistance = 14f * density.density
                                }
                                .size(iconDp.dp)
                                .drawBehind {
                                    if (ad < 1f) {
                                        val r = size.maxDimension * 0.95f
                                        drawCircle(Brush.radialGradient(listOf(h.a.copy(alpha = 0.50f * (1f - ad)), Color.Transparent), center, r), r, center)
                                    }
                                }
                                .background(
                                    Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x0FFFFFFF))),
                                    RoundedCornerShape(26.dp)
                                )
                                .border(
                                    if (ad < 0.5f && focused) 2.5.dp else 1.dp,
                                    if (ad < 0.5f) (if (focused) h.a else Color(0x66FFFFFF)) else Ink.line,
                                    RoundedCornerShape(26.dp)
                                )
                                .pointerInput(app.pkg, isCenter, idx) {
                                    detectTapGestures(onTap = { if (isCenter) onLaunch(app) else onTurn(idx) })
                                }
                        ) {
                            Image(app.icon, app.label, Modifier.fillMaxSize().padding((iconDp * 0.16f).dp))
                        }
                    }
                }
            }
        }
    }
}
