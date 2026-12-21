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
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import android.content.Context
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
/** Ana tema dışındaki arayüz renklerini seçili temanın tek renk ailesine dönüştürür. */
fun themeColor(source: Color, theme: AppTheme): Color {
    if (theme.isBaseVisualTheme() || source.alpha <= 0.001f) return source
    if (theme.light && theme.isSignatureTheme()) { val lum = .2126f*source.red + .7152f*source.green + .0722f*source.blue; return (if(lum > .62f) homeInk(theme) else androidx.compose.ui.graphics.lerp(theme.panelFill,theme.hues.a,.10f+lum*.25f)).copy(alpha=source.alpha) }
    val luminance = (0.2126f * source.red + 0.7152f * source.green + 0.0722f * source.blue).coerceIn(0f, 1f)
    val saturation = maxOf(source.red, source.green, source.blue) - minOf(source.red, source.green, source.blue)
    if (luminance > 0.90f && saturation < 0.12f && source.alpha > 0.80f) return source
    val base = if (luminance < 0.24f) theme.hues.b else theme.hues.a
    val baseLum = (0.2126f * base.red + 0.7152f * base.green + 0.0722f * base.blue).coerceAtLeast(0.08f)
    val targetLum = luminance.coerceIn(0.055f, 0.92f)
    val scale = targetLum / baseLum
    val mapped = if (scale <= 1f) {
        Color((base.red * scale).coerceIn(0f, 1f), (base.green * scale).coerceIn(0f, 1f), (base.blue * scale).coerceIn(0f, 1f), source.alpha)
    } else {
        val mix = ((scale - 1f) / (1.65f - 1f)).coerceIn(0f, 0.88f)
        Color(
            base.red + (1f - base.red) * mix,
            base.green + (1f - base.green) * mix,
            base.blue + (1f - base.blue) * mix,
            source.alpha
        )
    }
    return mapped
}


val Palettes = listOf(
    Hues("Aurora", Color(0xFF38E8D0), Color(0xFF7C5CFF), Color(0xFF1B6BFF)),
    Hues("Nebula", Color(0xFFFF5FD2), Color(0xFF7A5CFF), Color(0xFF3BC9FF)),
    Hues("Kehribar", Color(0xFFFFB347), Color(0xFFFF5A5F), Color(0xFF9B2CFF)),
    Hues("Nane", Color(0xFF7CF29A), Color(0xFF2CC7B8), Color(0xFF3B82F6)),
    Hues("Gül", Color(0xFFFF8FB1), Color(0xFFC77DFF), Color(0xFFFFC2A1)),
    Hues("Mono", Color(0xFFE8ECF4), Color(0xFF8FA0B8), Color(0xFF5B6B84))
)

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
val LocalRemoteLongPressKeys = compositionLocalOf { emptySet<Int>() }

/**
 * Ortak kumanda odağı görünümü. Ayar değiştiğinde Compose snapshot state'i,
 * ekrandaki tüm FocusBox bileşenlerini anında yeniden çizdirir.
 */
object FocusAppearanceState {
    var style by mutableStateOf(0)
        private set
    var intensity by mutableStateOf(1)
        private set
    var scale by mutableStateOf(1)
        private set
    var speed by mutableStateOf(1)
        private set
    var surface by mutableStateOf(0)
        private set
    var color by mutableStateOf(0)
        private set
    var borderThickness by mutableStateOf(1)
        private set
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        val prefs = context.getSharedPreferences("hayalos_remote_focus", Context.MODE_PRIVATE)
        style = prefs.getInt("style", 0).coerceIn(0, 2)
        intensity = prefs.getInt("intensity", 1).coerceIn(0, 2)
        scale = prefs.getInt("scale", 1).coerceIn(0, 2)
        speed = prefs.getInt("speed", 1).coerceIn(0, 2)
        surface = prefs.getInt("surface", 0).coerceIn(0, 2)
        color = prefs.getInt("color", 0).coerceIn(0, 5)
        borderThickness = prefs.getInt("borderThickness", 1).coerceIn(0, 2)
        initialized = true
    }

    fun set(context: Context, key: String, value: Int) {
        initialize(context)
        val safeValue = value.coerceIn(0, if (key == "color") 5 else 2)
        context.getSharedPreferences("hayalos_remote_focus", Context.MODE_PRIVATE)
            .edit().putInt(key, safeValue).apply()
        when (key) {
            "style" -> style = safeValue
            "intensity" -> intensity = safeValue
            "scale" -> scale = safeValue
            "speed" -> speed = safeValue
            "surface" -> surface = safeValue
            "color" -> color = safeValue
            "borderThickness" -> borderThickness = safeValue
        }
        initialized = true
    }

    fun reload(context: Context) {
        initialized = false
        initialize(context)
    }

    fun reset(context: Context) {
        val prefs = context.getSharedPreferences("hayalos_remote_focus", Context.MODE_PRIVATE)
        prefs.edit().putInt("style", 0).putInt("intensity", 1).putInt("scale", 1).putInt("speed", 1)
            .putInt("surface", 0).putInt("color", 0).putInt("borderThickness", 1).apply()
        style = 0
        intensity = 1
        scale = 1
        speed = 1
        surface = 0
        color = 0
        borderThickness = 1
        initialized = true
    }

    fun tint(accent: Color, baseTheme: Boolean): Color = when (color) {
        1 -> Color.White
        2 -> Color(0xFF59D8FF)
        3 -> Color(0xFFFFC45E)
        4 -> Color(0xFFB69CFF)
        5 -> Color(0xFF65D99A)
        else -> if (baseTheme) Color.White else accent
    }
}

/** D-pad odağı olan, tıklanabilir cam yüzey. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    selected: Boolean = false,
    showFocusBorder: Boolean = true,
    bareSurface: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    focusSection: String = "",
    focusKey: String = "",
    contentId: String = "",
    focusIndex: Int = -1,
    focusRequester: FocusRequester? = null,
    visible: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
    scaleOnFocus: Boolean = true,
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    val activeSection = focusSection.ifBlank { LocalFocusSection.current }
    val compositeHash = androidx.compose.runtime.currentCompositeKeyHash
    val stableFocusKey = remember(focusKey, contentId, compositeHash) {
        when {
            focusKey.isNotBlank() && contentId.isNotBlank() && focusKey != contentId -> "$focusKey:$contentId"
            focusKey.isNotBlank() -> focusKey
            contentId.isNotBlank() -> "item:$contentId"
            else -> "fb_${Integer.toHexString(compositeHash)}"
        }
    }
    val registeredRequester = rememberHayalFocusRequester(
        section = activeSection,
        key = stableFocusKey,
        contentId = contentId,
        index = focusIndex,
        visible = visible,
        enabled = enabled,
        existingRequester = focusRequester
    )
    val effectiveRequester = registeredRequester
    var actualFocus by remember { mutableStateOf(false) }
    val focused = actualFocus && visible && enabled && androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    val television = LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION || LocalContext.current.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
    // Compose's focus target already scrolls its ancestors into view. A second animated request races D-pad navigation.
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressedByPointer by interactionSource.collectIsPressedAsState()
    val remoteLongPressKeys = LocalRemoteLongPressKeys.current
    var longFired by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    var lastRemoteClickAt by remember { mutableStateOf(0L) }
    val h = LocalHues.current
    val focusTheme = LocalTheme.current
    val isTvOs = focusTheme.id == "tvos26"
    val surfaceShape = shape
    val context = LocalContext.current
    remember(context) { FocusAppearanceState.initialize(context) }
    val focusStyle = FocusAppearanceState.style
    val focusIntensity = FocusAppearanceState.intensity
    val grow = listOf(1.00f, 1.015f, 1.03f)[FocusAppearanceState.scale]
    val focusMotionDuration = if (isTvOs) listOf(110, 160, 220)[FocusAppearanceState.speed]
        else listOf(75, 115, 175)[FocusAppearanceState.speed]
    val scale by animateFloatAsState(if (focused && scaleOnFocus) grow else 1f, tween(if(television) 0 else focusMotionDuration), label = "focusScale")
    val focusAlpha = listOf(0.08f, 0.15f, 0.22f)[focusIntensity]
    val focusTint = FocusAppearanceState.tint(h.a, LocalTheme.current.isBaseVisualTheme())
    val focusBorderWidth = if (television) listOf(1.5f, 2f, 3f)[FocusAppearanceState.borderThickness] else listOf(0.8f, 0.95f, 1.5f)[FocusAppearanceState.borderThickness]
    val fillBrush = when {
        bareSurface -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        focused && focusStyle != 0 && (LocalTheme.current.isArtReferenceTheme() || LocalTheme.current.isSignatureTheme()) -> hayalSurfaceBrush(LocalTheme.current, selected = true)
        focused && focusStyle == 0 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        focused && focusStyle == 1 -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(focusTint.copy(alpha = .24f + focusAlpha), Color(0xAA385C82).copy(alpha = .48f + focusAlpha), Color(0xCC34465F).copy(alpha = .54f + focusAlpha))
        )
        focused -> androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(focusTint.copy(alpha = .10f + focusAlpha * .65f), Color(0x66385C82), Color(0x8834465F))
        )
        selected -> hayalSurfaceBrush(LocalTheme.current, selected = true)
        else -> when (FocusAppearanceState.surface) {
            1 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
            2 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(
                themeColor(Color(0xEE26364B), LocalTheme.current),
                themeColor(Color(0xEE182638), LocalTheme.current)
            ))
            else -> hayalSurfaceBrush(LocalTheme.current)
        }
    }
    Box(
        modifier
            .focusRequester(effectiveRequester)
            .focusProperties { canFocus = enabled && visible }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (focused && focusStyle == 2) {
                    drawRoundRect(
                        color = focusTint.copy(alpha = 0.45f + focusIntensity * 0.16f),
                        topLeft = Offset(0f, size.height - 2.dp.toPx()),
                        size = Size(size.width, 2.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
            .clip(surfaceShape)
            .background(fillBrush)
            .border(
                if (showFocusBorder && !bareSurface) { if (focused) focusBorderWidth.dp else 0.65.dp } else 0.dp,
                if (focused) {
                    val focusBorderAlpha = if (television) 0.80f + focusIntensity * 0.07f else 0.36f + focusIntensity * 0.06f
                    focusTint.copy(alpha = focusBorderAlpha)
                } else if (selected) h.a.copy(alpha = 0.58f) else if (isTvOs) themeColor(Color(0x55FFFFFF), LocalTheme.current) else hayalOutline(LocalTheme.current),
                surfaceShape
            )
            .drawWithContent {
                drawContent()
                // Özel arka plan/çerçeve kullanan butonların iç çizimi genel odak
                // halkasını kapatmasın; renk ve kalınlık ayarları burada da geçerli.
                if (focused && showFocusBorder && bareSurface) {
                    when (focusStyle) {
                        1 -> drawRoundRect(
                            color = focusTint.copy(alpha = 0.10f + focusAlpha * 0.65f),
                            cornerRadius = CornerRadius(16.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Fill
                        )
                        2 -> drawLine(
                            focusTint.copy(alpha = 0.45f + focusIntensity * 0.12f),
                            start = Offset(0f, size.height - 2.dp.toPx()),
                            end = Offset(size.width, size.height - 2.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawRoundRect(
                        color = focusTint.copy(alpha = if (television) 0.80f + focusIntensity * 0.07f else 0.36f + focusIntensity * 0.06f),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(width = focusBorderWidth.dp.toPx())
                    )
                }
            }
            .then(if (showFocusBorder && !bareSurface) Modifier.artFrame(focusTheme, focused || selected) else Modifier)
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val code = n.keyCode
                val isOk = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER ||
                    code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER || code == AndroidKeyEvent.KEYCODE_BUTTON_A
                val isMenu = code == AndroidKeyEvent.KEYCODE_MENU || code == AndroidKeyEvent.KEYCODE_INFO
                // Parent FocusBox'lar çocuklarının OK tuşunu önceden yakalamamalı.
                // Namaz kartının içindeki Ezan anahtarı TV kumandasında aksi halde
                // ebeveyn kartın tıklamasına düşüyordu.
                if (!actualFocus || !enabled || !visible) false
                else if (isMenu && onLongClick != null) {
                    if (e.type == KeyEventType.KeyDown && n.repeatCount == 0) onLongClick()
                    true
                } else if (isOk) {
                    if (e.type == KeyEventType.KeyDown) {
                        if (n.repeatCount == 0) { pressed = true; longFired = false }
                        else if (pressed && !longFired && onLongClick != null && code !in remoteLongPressKeys) { longFired = true; onLongClick() }
                    } else if (e.type == KeyEventType.KeyUp) {
                        // Uzun basmayla açılan menüde tuş bırakılınca ilk düğme yanlışlıkla çalışmasın: yalnızca bu düğmede başlayan basış sayılır.
                        if (pressed) {
                            pressed = false
                            if (!longFired && !n.isCanceled && onLongClick!=null && code !in remoteLongPressKeys && n.eventTime-n.downTime>=550L) {
                                longFired=true
                                onLongClick()
                            }
                            if (!longFired && !n.isCanceled) {
                                val clickAt = android.os.SystemClock.uptimeMillis()
                                if (onDoubleClick != null && lastRemoteClickAt > 0L && clickAt - lastRemoteClickAt in 1L..360L) {
                                    lastRemoteClickAt = 0L
                                    onDoubleClick()
                                } else {
                                    onClick()
                                    lastRemoteClickAt = clickAt
                                }
                            }
                            longFired = false
                        }
                    }
                    true
                } else false
            }
            .onFocusChanged {
                actualFocus = it.isFocused && visible && enabled
                HayalFocusHub.requesters.setFocused(activeSection, stableFocusKey, effectiveRequester, it.isFocused)
                if (actualFocus) {
                    HayalFocusHub.rememberItem(activeSection, stableFocusKey, focusIndex, contentId, visible)
                } else {
                    // Odak, tuş bırakılmadan başka öğeye geçerse eski basış durumu
                    // taşınmasın; yeniden odaklanınca sahte OK/uzun basma oluşmasın.
                    pressed = false
                    lastRemoteClickAt = 0L
                    longFired = false
                }
            }
            .hoverable(interactionSource)
            .combinedClickable(enabled = enabled && visible, interactionSource = interactionSource, indication = null, onClick = onClick, onLongClick = onLongClick, onDoubleClick = onDoubleClick)
    ) { content(focused) }
}

@Composable
fun GlassButton(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    focusKey: String = "",
    focusSection: String = "",
    contentId: String = "",
    focusIndex: Int = -1,
    visible: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val h = LocalHues.current
    val theme = LocalTheme.current
    val context = LocalContext.current
    val mobile = LocalConfiguration.current.screenWidthDp < 600
    val btnSlot = Integer.toHexString(androidx.compose.runtime.currentCompositeKeyHash)
    val elementId = "button.${text.hashCode()}"
    val appearance = ThemeElementAppearancePrefs.get(context, theme.id, elementId, defaultRadius = 3)
    val shape = if (appearance.radius != 3) RoundedCornerShape((appearance.radius.coerceIn(0, 5) * 4).dp) else if (theme.isArtReferenceTheme()) RoundedCornerShape(50) else RoundedCornerShape(if (theme.isSignatureTheme()) 8.dp else if (mobile) 11.dp else 14.dp)
    var showAppearance by remember(theme.id, elementId) { mutableStateOf(false) }
    val customSurface = theme.isSignatureTheme() || theme.isArtReferenceTheme() || appearance.background != 0x332A3548 || appearance.border != 0x667E9AB8 || appearance.backgroundPack > 0
    val widthScale = 0.85f + appearance.width * 0.075f
    val heightScale = 0.85f + appearance.height * 0.075f
    val resolvedFocusKey = remember(focusKey, text, btnSlot, contentId) {
        if (focusKey.isNotBlank()) focusKey
        else if (contentId.isNotBlank()) "btn_$btnSlot"
        else {
            val slug = text.trim().lowercase(java.util.Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").take(20).ifBlank { "btn" }
            "btn_${slug}_$btnSlot"
        }
    }
    FocusBox(
        modifier.heightIn(min = if (mobile) 32.dp else 38.dp).then(themeElementMotion(appearance)).graphicsLayer { scaleX = widthScale; scaleY = heightScale },
        shape,
        selected,
        showFocusBorder = true,
        bareSurface = customSurface,
        onLongClick = { showAppearance = true },
        focusSection = focusSection,
        focusKey = resolvedFocusKey,
        contentId = contentId,
        focusIndex = focusIndex,
        visible = visible,
        enabled = enabled,
        onClick = onClick
    ) { focused ->
        val base = if (appearance.background != 0x332A3548) Color(appearance.background) else Color(0xAA34465F)
        val fill = when {
            appearance.backgroundPack > 0 -> themeElementBackgroundBrush(appearance, base, h.a)
            appearance.background != 0x332A3548 -> Brush.linearGradient(listOf(base, base.copy(alpha = .82f)))
            theme.isSignatureTheme() || theme.isArtReferenceTheme() -> hayalSurfaceBrush(theme, focused || selected)
            focused || selected -> Brush.linearGradient(listOf(h.a.copy(alpha = .34f), Color(0xAA34465F), Color(0x66202B3D)))
            else -> Brush.linearGradient(listOf(themeColor(Color(0xAA34465F), theme), themeColor(Color(0x66202B3D), theme), themeColor(Color(0x553D5270), theme)))
        }
        val border = if (appearance.border != 0x667E9AB8) Color(appearance.border) else if (focused || selected) h.a.copy(alpha = .72f) else Ink.line
        // Surface follows the measured button; it must not impose the parent's maximum height.
        if (customSurface) Box(Modifier.matchParentSize().clip(shape).background(fill, shape)
            .border(1.dp, if ((theme.isArtReferenceTheme() || theme.isSignatureTheme()) && appearance.border == 0x667E9AB8) hayalOutline(theme, focused || selected) else border, shape)
            .artFrame(theme, focused || selected))
        Row(
            Modifier.align(Alignment.Center)
                .padding(horizontal = if (mobile) 9.dp else 14.dp, vertical = if (mobile) 6.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = themeElementIconTint(appearance, if (focused || selected) h.a else if(theme.isArtReferenceTheme()) homeInk(theme) else Ink.muted, h.a),
                modifier = Modifier.size(if (mobile) 15.dp else 18.dp))
            Spacer(Modifier.width(if (mobile) 5.dp else 8.dp))
            Text(text,
                color = if (appearance.foreground != 0xFFFFFFFF.toInt()) Color(appearance.foreground) else if (focused || selected) homeInk(theme) else homeMuted(theme),
                fontSize = if (mobile) 10.sp else 12.sp,
                fontFamily = themeElementFontFamily(appearance),
                fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
    if (showAppearance) ThemeElementAppearanceDialog(
        themeId = theme.id,
        elementId = elementId,
        title = text,
        onDismiss = { showAppearance = false },
        defaultRadius = 3
    )
}

@Composable
fun IconBtn(icon: ImageVector, onClick: () -> Unit) {
    val h = LocalHues.current
    val theme = LocalTheme.current
    val context = LocalContext.current
    val mobile = LocalConfiguration.current.screenWidthDp < 600
    val title = icon.name.ifBlank { "İkon düğmesi" }
    val elementId = "icon-button.${title.hashCode()}"
    val appearance = ThemeElementAppearancePrefs.get(context, theme.id, elementId, defaultRadius = 5)
    val shape = if (appearance.radius != 5) RoundedCornerShape((appearance.radius.coerceIn(0, 5) * 4).dp) else CircleShape
    var showAppearance by remember(theme.id, elementId) { mutableStateOf(false) }
    val customSurface = appearance.background != 0x332A3548 || appearance.border != 0x667E9AB8 || appearance.backgroundPack > 0
    val widthScale = 0.85f + appearance.width * 0.075f
    val heightScale = 0.85f + appearance.height * 0.075f
    FocusBox(Modifier.size((if (mobile) 34.dp else 40.dp) * widthScale, (if (mobile) 34.dp else 40.dp) * heightScale).then(themeElementMotion(appearance)), shape,
        showFocusBorder = true, bareSurface = customSurface,
        onLongClick = { showAppearance = true }, onClick = onClick) { focused ->
        val base = if (appearance.background != 0x332A3548) Color(appearance.background) else Color.Transparent
        Box(Modifier.fillMaxSize().then(if (customSurface) Modifier.clip(shape)
            .then(if (appearance.backgroundPack > 0) Modifier.background(themeElementBackgroundBrush(appearance, base, h.a), shape)
                else if (appearance.background != 0x332A3548) Modifier.background(base, shape) else Modifier)
            .then(if (appearance.border != 0x667E9AB8) Modifier.border(1.dp, Color(appearance.border), shape) else Modifier) else Modifier),
            contentAlignment = Alignment.Center) {
            Icon(icon, null,
                tint = themeElementIconTint(appearance, if (focused) h.a else Ink.text, h.a),
                modifier = Modifier.size(if (mobile) 17.dp else 20.dp))
        }
    }
    if (showAppearance) ThemeElementAppearanceDialog(
        themeId = theme.id, elementId = elementId, title = title,
        onDismiss = { showAppearance = false }, defaultRadius = 5
    )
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
