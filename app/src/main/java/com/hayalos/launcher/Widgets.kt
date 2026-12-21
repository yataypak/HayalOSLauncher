package com.hayalos.launcher

// Build verification: keep widget source aligned with the current Compose imports.

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Palette
import com.hayalos.launcher.service.HayalNotificationListener

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.graphics.BitmapFactory
import android.webkit.WebView
import android.webkit.WebViewClient
import android.provider.Settings
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import java.net.URL
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val trLocale = Locale("tr")

/** Ekranların ortak durumu ve eylemleri. */
class UiCtx(
    val cfg: Cfg, val store: Store, val live: Live,
    val apps: List<TvApp>,
    val open: (TvApp) -> Unit, val sheet: (TvApp) -> Unit,
    val go: (String) -> Unit, val goApps: (String) -> Unit,
    val system: (String) -> Unit,
    val quick: () -> Unit,
    val editNote: () -> Unit,
    val reload: () -> Unit = {}
) {
    val city: City get() = Cities[cfg.city.intValue.coerceIn(0, Cities.size - 1)]
    val favorites = apps.filter { it.pkg in store.favorites }
    // Misafir oturumu, önceki kullanıcının kullanım geçmişini ve sıralamasını göstermez.
    val recents = if (store.guestMode) emptyList() else apps.filter { (store.last[it.pkg] ?: 0L) > 0L }.sortedByDescending { store.last[it.pkg] ?: 0L }.take(10)
    val top = if (store.guestMode) emptyList() else apps.filter { (store.counts[it.pkg] ?: 0) > 0 }.sortedByDescending { store.counts[it.pkg] ?: 0 }.take(10)
    val dock: List<TvApp> = if (store.dock.isNotEmpty()) store.dock.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
    else (favorites + top + apps).distinctBy { it.pkg }.take(9)
}

val LocalUiCtx = compositionLocalOf<UiCtx?> { null }
val LocalWidgetEditorHost = compositionLocalOf<String?> { null }

/**
 * TV metin alanı: odak almak klavyeyi açmaz. Yalnızca dokunma veya kumanda OK/Enter
 * ile açıkça düzenleme başlatılır. Alan odağını kaybedince IME kapatılır.
 */
@Composable
fun rememberTvKeyboardGate(): Pair<Boolean, Modifier> {
    var editing by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(editing) {
        if (editing) { delay(100L); keyboard?.show() }
    }
    val gate = Modifier
        .onPreviewKeyEvent { event ->
            val confirm = event.key == androidx.compose.ui.input.key.Key.DirectionCenter ||
                event.key == androidx.compose.ui.input.key.Key.Enter ||
                event.key == androidx.compose.ui.input.key.Key.NumPadEnter
            if (!editing && confirm) {
                if (event.type == androidx.compose.ui.input.key.KeyEventType.KeyUp) editing = true
                true
            } else false
        }
        .onFocusChanged { if (!it.hasFocus && editing) { editing = false; keyboard?.hide() } }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    if (event.changes.any { it.pressed && !it.previousPressed }) editing = true
                }
            }
        }
    return editing to gate
}

/** A single focus target; entering a field by D-pad never activates the IME. */
@Composable
internal fun HayalGatedTextField(
    value:String,onValueChange:(String)->Unit,modifier:Modifier=Modifier,
    enabled:Boolean=true,readOnly:Boolean=false,
    textStyle:androidx.compose.ui.text.TextStyle=androidx.compose.material3.LocalTextStyle.current,
    label:(@Composable ()->Unit)?=null,placeholder:(@Composable ()->Unit)?=null,
    leadingIcon:(@Composable ()->Unit)?=null,trailingIcon:(@Composable ()->Unit)?=null,
    singleLine:Boolean=false,minLines:Int=1,maxLines:Int=if(singleLine)1 else Int.MAX_VALUE,
    visualTransformation:androidx.compose.ui.text.input.VisualTransformation=androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions:androidx.compose.foundation.text.KeyboardOptions=androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions:androidx.compose.foundation.text.KeyboardActions=androidx.compose.foundation.text.KeyboardActions.Default,
    colors:androidx.compose.material3.TextFieldColors=androidx.compose.material3.OutlinedTextFieldDefaults.colors(),
    isError:Boolean=false
){
    val (editing,gate)=rememberTvKeyboardGate()
    androidx.compose.material3.OutlinedTextField(value,onValueChange,modifier.then(gate),enabled=enabled,readOnly=readOnly||!editing,
        textStyle=textStyle,label=label,placeholder=placeholder,leadingIcon=leadingIcon,trailingIcon=trailingIcon,
        singleLine=singleLine,minLines=minLines,maxLines=maxLines,visualTransformation=visualTransformation,keyboardOptions=keyboardOptions,keyboardActions=keyboardActions,colors=colors,isError=isError)
}

/** Kumandayla erişilebilir temel metin panosu işlemleri. */
@Composable
fun TvTextEditActions(value: String, onValueChange: (String) -> Unit) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { if (value.isNotEmpty()) clipboard.setPrimaryClip(ClipData.newPlainText("HayalOS", value)) }, enabled = value.isNotEmpty()) { Text("Kopyala", fontSize = 10.sp) }
        TextButton(onClick = { if (value.isNotEmpty()) { clipboard.setPrimaryClip(ClipData.newPlainText("HayalOS", value)); onValueChange("") } }, enabled = value.isNotEmpty()) { Text("Kes", fontSize = 10.sp) }
        TextButton(onClick = {
            val clip = clipboard.primaryClip
            if (clip != null && clip.itemCount > 0) onValueChange(clip.getItemAt(0).coerceToText(context).toString())
        }) { Text("Yapıştır", fontSize = 10.sp) }
        TextButton(onClick = { onValueChange("") }, enabled = value.isNotEmpty()) { Text("Temizle", fontSize = 10.sp) }
    }
}

@Composable
fun rememberNow(periodMs: Long): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMs) { while (true) { now = System.currentTimeMillis(); delay(periodMs) } }
    return now
}

// ───────────────────────── Uygulama simgeleri ─────────────────────────
fun tileShape(kind: Int, r: Dp): androidx.compose.ui.graphics.Shape = when (kind) {
    1 -> RoundedCornerShape(50)
    2 -> androidx.compose.foundation.shape.CutCornerShape(r * 0.6f)
    3 -> RoundedCornerShape(4.dp)
    else -> RoundedCornerShape(r)
}

/** HayalOS ortak bölüm başlığı: kesik kenar, tema rengi ve kumanda uyumlu geri kontrolü. */
@Composable
fun HayalSectionHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val theme = LocalTheme.current
    val shape = androidx.compose.foundation.shape.CutCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        FocusBox(Modifier.size(width = 42.dp, height = 38.dp), shape, onClick = onBack) { focused ->
            Box(
                Modifier.fillMaxSize().clip(shape)
                    .background(if (focused) theme.hues.a.copy(alpha = .30f) else theme.panelFill)
                    .border(if (focused) 2.dp else 1.dp, if (focused) theme.hues.a else theme.border1.copy(alpha = .72f), shape),
                contentAlignment = Alignment.Center
            ) { Text("‹", color = if (focused) Color.White else theme.hues.a, fontSize = 28.sp, fontWeight = FontWeight.Light) }
        }
        Column(
            Modifier.weight(1f).clip(shape)
                .background(Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = .18f), theme.panelFill, theme.hues.b.copy(alpha = .12f))))
                .border(1.dp, theme.hues.a.copy(alpha = .42f), shape)
                .padding(horizontal = 13.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(title.uppercase(Locale("tr")), color = theme.hues.a, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp, maxLines = 1)
            Text(subtitle, color = if (theme.light) Color(0xFF526174) else Color(0xFF9EACC0), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** Kesik kenarlı, tema paletine bağlı kategori/sekme düğmesi. */
@Composable
fun HayalCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalTheme.current
    val shape = androidx.compose.foundation.shape.CutCornerShape(7.dp)
    FocusBox(modifier.height(34.dp).widthIn(min = 54.dp), shape, selected = selected, onClick = onClick) { focused ->
        Box(
            Modifier.fillMaxSize().clip(shape)
                .background(
                    if (selected || focused) Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = .92f), theme.hues.b.copy(alpha = .78f)))
                    else Brush.horizontalGradient(listOf(theme.panelFill.copy(alpha = .96f), theme.hues.b.copy(alpha = .13f)))
                )
                .border(if (focused) 2.dp else 1.dp, if (selected || focused) theme.hues.a else theme.border1.copy(alpha = .58f), shape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = if (selected || focused) Color.White else if (theme.light) Color(0xFF344255) else Color(0xFFD5DFEC),
                fontSize = 9.sp, fontWeight = if (selected || focused) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Consistent TV app tile: wide focus surface, predictable D-pad scaling and readable label. */
@Composable
fun AppTile(app: TvApp, ui: UiCtx, size: Dp = 48.dp, label: Boolean = true, focusScaleFactor: Float = 1.10f, shapeKind: Int = 0, showIconRing: Boolean = true, labelSize: TextUnit = 11.sp, labelColorOverride: Color? = null, tileAccentOverride: Color? = null, dockTileWidth: Dp? = null, onLongClick: (() -> Unit)? = null) {
    val activeTheme = LocalTheme.current
    val context = LocalContext.current
    val appearance = ThemeElementAppearancePrefs.get(context, activeTheme.id, "app.${app.pkg}", defaultRadius = 4)
    val defaultTileShape = if (activeTheme.isParchmentTheme()) RoundedCornerShape(50) else if (activeTheme.id == "watercolor" || activeTheme.isSignatureTheme()) RoundedCornerShape(12.dp) else tileShape(shapeKind, 20.dp)
    val appShape = if (appearance.radius != 4) RoundedCornerShape((appearance.radius.coerceIn(0, 5) * 4).dp) else defaultTileShape
    val widthScale = 0.85f + appearance.width * 0.075f
    val heightScale = 0.85f + appearance.height * 0.075f
    FocusBox(Modifier.then(themeElementMotion(appearance)), appShape, scaleOnFocus = dockTileWidth == null,
        focusKey = "app", contentId = app.pkg,
        onLongClick = { onLongClick?.invoke() ?: ui.sheet(app) }, onClick = { ui.open(app) }) { focused ->
        val focusScale by animateFloatAsState(
            targetValue = if (focused && dockTileWidth == null) focusScaleFactor.coerceIn(1f, if(activeTheme.isSignatureTheme()) 1.06f else 1.3f) else 1f,
            animationSpec = tween(durationMillis = 190),
            label = "tv-app-focus"
        )
        val focusLift by animateFloatAsState(
            targetValue = if (focused && !activeTheme.isSignatureTheme()) -7f else 0f,
            animationSpec = tween(durationMillis = 190),
            label = "tv-app-lift"
        )
        val angledDockTile = shapeKind == 2
        // Ana Mosaic görünümü korunur; tema ve kullanıcı seçimi yalnızca bu uygulama kartına uygulanır.
        val tileFill = if(activeTheme.isSignatureTheme()) hayalSurfaceBrush(activeTheme,focused,accent=tileAccentOverride ?: homeCardOutline(activeTheme)) else if (tileAccentOverride != null) Brush.linearGradient(listOf(tileAccentOverride.copy(alpha = if (focused) .98f else .48f), tileAccentOverride.copy(alpha = if (focused) .84f else .26f), Color.White.copy(alpha = if (focused) .12f else .035f))) else if (activeTheme.id == "midnight") {
            if (focused) Brush.linearGradient(
                if (angledDockTile) listOf(Color(0xFFFFD978), Color(0xFF8E6414))
                else listOf(Color(0xDD3B526D), Color(0xCC202D40), Color(0xAA172232))
            ) else Brush.linearGradient(
                if (angledDockTile) listOf(Color(0xEE211B10), Color(0xEE090909))
                else listOf(Color(0x66405269), Color(0x44303D52), Color(0x33202B3B))
            )
        } else {
            val primary = activeTheme.hues.a
            val secondary = activeTheme.hues.b
            if (focused) Brush.linearGradient(listOf(primary.copy(alpha = .98f), secondary.copy(alpha = .92f), primary.copy(alpha = .88f)))
            else Brush.linearGradient(listOf(primary.copy(alpha = if (angledDockTile) .94f else .74f), secondary.copy(alpha = if (angledDockTile) .88f else .62f), primary.copy(alpha = if (angledDockTile) .90f else .68f)))
        }
        val tileBorder = if (focused) activeTheme.hues.a.copy(alpha = 1f)
            else if (tileAccentOverride != null) tileAccentOverride.copy(alpha = .78f)
            else activeTheme.hues.a.copy(alpha = if (activeTheme.id == "midnight") .18f else if (angledDockTile) .92f else .72f)
        val customBase = if (appearance.background != 0x332A3548) Color(appearance.background) else Color.Transparent
        val effectiveFill = when {
            appearance.backgroundPack > 0 -> themeElementBackgroundBrush(appearance, customBase, activeTheme.hues.a)
            appearance.background != 0x332A3548 -> Brush.linearGradient(listOf(customBase, customBase.copy(alpha = .82f)))
            else -> if (activeTheme.isParchmentTheme()) Brush.radialGradient(listOf(Color(0xFF66421E), Color(0xFF38200C), Color(0xFFC59A52))) else if (activeTheme.id == "watercolor") Brush.verticalGradient(listOf(Color(0xFFFFFDF8), Color(0xFFF3EEE5))) else tileFill
        }
        val effectiveBorder = if (appearance.border != 0x667E9AB8) Color(appearance.border) else tileBorder
        Column(
            Modifier.width(dockTileWidth ?: ((if (activeTheme.isSignatureTheme()) size + 19.dp else if (activeTheme.isArtReferenceTheme()) size + 10.dp else if (angledDockTile) size + 14.dp else size + 26.dp) * widthScale))
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    translationY = focusLift * density
                }
                .then(if (appearance.shadow > 1 || appearance.glow > 0) Modifier.shadow((appearance.shadow * 2 + appearance.glow * 3).dp, appShape) else Modifier)
                .then(themeElementMotion(appearance))
                .then(
                    if (activeTheme.isSignatureTheme() || activeTheme.isArtReferenceTheme() || showIconRing || appearance.backgroundPack > 0 || appearance.background != 0x332A3548) {
                        Modifier.clip(appShape).background(effectiveFill, appShape)
                            .border(if (appearance.border != 0x667E9AB8) 1.dp else if (angledDockTile) 1.2.dp else 1.dp, effectiveBorder, appShape)
                            .artFrame(activeTheme, focused).padding(horizontal = if (activeTheme.isArtReferenceTheme() || angledDockTile) 4.dp else 7.dp, vertical = if (dockTileWidth != null) 2.dp else if (activeTheme.isSignatureTheme() || activeTheme.isArtReferenceTheme() || angledDockTile) 4.dp else 10.dp)
                    } else {
                        Modifier.padding(horizontal = if (angledDockTile) 4.dp else 7.dp, vertical = if (angledDockTile) 4.dp else 10.dp)
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                rememberAppIcon(app),
                app.label,
                Modifier.size(if (dockTileWidth != null) (size * heightScale).coerceAtMost((dockTileWidth - 14.dp).coerceAtLeast(1.dp)) else size * heightScale)
                    .clip(if (activeTheme.isParchmentTheme()) RoundedCornerShape(50) else if (activeTheme.id == "watercolor" || activeTheme.isSignatureTheme()) RoundedCornerShape(10.dp) else if (appearance.radius != 4) appShape else tileShape(shapeKind, 14.dp))
                    .border(
                        if (appearance.border != 0x667E9AB8 || tileAccentOverride != null) 1.dp else 0.dp,
                        if (appearance.border != 0x667E9AB8) Color(appearance.border) else tileAccentOverride?.copy(alpha = if (focused) 1f else .78f) ?: Color.Transparent,
                        if (appearance.radius != 4) appShape else tileShape(shapeKind, 14.dp)
                    )
            )
            if (label) Text(
                app.label,
                color = if (appearance.foreground != 0xFFFFFFFF.toInt()) Color(appearance.foreground) else if (activeTheme.isArtReferenceTheme()) (labelColorOverride ?: homeInk(activeTheme)) else if (activeTheme.light) homeInk(activeTheme) else if (focused) Color.White else (labelColorOverride ?: Ink.muted),
                fontSize = if (angledDockTile) 7.sp else if(dockTileWidth != null) labelSize.value.coerceIn(8f,11f).sp else labelSize,
                fontFamily = themeElementFontFamily(appearance),
                modifier=Modifier.fillMaxWidth().padding(top=2.dp),
                maxLines = if(dockTileWidth != null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AppRowPanel(ui: UiCtx, title: String, list: List<TvApp>, empty: String, modifier: Modifier = Modifier, size: Dp = 40.dp, action: String? = null, onAction: (() -> Unit)? = null) {
    val theme = LocalTheme.current
    var appearanceTarget by remember(title, theme.id) { mutableStateOf<TvApp?>(null) }
    Panel(modifier, title, action, onAction) {
        if (list.isEmpty()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(empty, color = Ink.muted, fontSize = 10.sp)
                GlassButton("Uygulamalara göz at", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { ui.goApps("Tümü") }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.focusGroup(),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(list.distinctBy { it.pkg }, key = { it.pkg }) { app ->
                    AppTile(app, ui, size, onLongClick = { appearanceTarget = app })
                }
            }
        }
    }
    appearanceTarget?.let { app ->
        ThemeElementAppearanceDialog(themeId = theme.id, elementId = "app.${app.pkg}",
            title = app.label, onDismiss = { appearanceTarget = null }, defaultRadius = 4)
    }
}

// ───────────────────────── Saat ─────────────────────────
@Composable
fun ClockBlock(ui: UiCtx, size: TextUnit, modifier: Modifier = Modifier, dateSize: TextUnit = 12.sp, shadow: Boolean = false, editable: Boolean = true, forceDate: Boolean = false, compactDate: Boolean = false) {
    val context = LocalContext.current
    ClockAppearancePrefs.load(context)
    val scale = ClockAppearancePrefs.sizeScale()
    val oceanTheme = LocalTheme.current.id == "ember"
    val clockColor = if (ClockAppearancePrefs.color.intValue == -1) LocalTheme.current.hues.a else when (ClockAppearancePrefs.color.intValue) {
        0 -> Color.White
        1 -> themeColor(Color(0xFFFFD479), LocalTheme.current)
        2 -> themeColor(Color(0xFF72D8FF), LocalTheme.current)
        3 -> themeColor(Color(0xFF79E0B0), LocalTheme.current)
        4 -> themeColor(Color(0xFFC8A6FF), LocalTheme.current)
        5 -> themeColor(Color(0xFFFF8D83), LocalTheme.current)
        6 -> themeColor(Color(0xFF55D6C2), LocalTheme.current)
        7 -> themeColor(Color(0xFF5D8DFF), LocalTheme.current)
        8 -> themeColor(Color(0xFFB7A0FF), LocalTheme.current)
        9 -> themeColor(Color(0xFFFFA45B), LocalTheme.current)
        10 -> themeColor(Color(0xFFFF78B7), LocalTheme.current)
        11 -> themeColor(Color(0xFFFF5252), LocalTheme.current)
        12 -> themeColor(Color(0xFFB9C2CF), LocalTheme.current)
        else -> themeColor(Color(0xFFE4E85B), LocalTheme.current)
    }
    val clockStyle = ClockAppearancePrefs.style.intValue.coerceIn(0, 49)
    val artTheme = LocalTheme.current
    val now = rememberNow(if (clockStyle in 10..39 || clockStyle == 40) 1_000L else 10_000L)
    val d = Date(now)
    val rawTime = SimpleDateFormat(if (ui.cfg.clock24.value) "HH:mm" else "h:mm", trLocale).format(d)
    val rawTimeSeconds = SimpleDateFormat(if (ui.cfg.clock24.value) "HH:mm:ss" else "h:mm:ss", trLocale).format(d)
    val rawTime12 = SimpleDateFormat("h:mm a", trLocale).format(d).uppercase(trLocale)
    val time = when (clockStyle) {
        1 -> rawTime.replace(":", "  :  ")
        2 -> rawTime.replace(":", " · ")
        3 -> rawTime.replace(":", "  ✦  ")
        4 -> "[ $rawTime ]"
        5 -> rawTime.replace(":", "  |  ")
        6 -> rawTime.replace(":", "  •  ")
        7 -> rawTime.replace(":", "  /  ")
        8 -> rawTime.replace(":", "  —  ")
        9 -> rawTime.replace(":", "     ")
        40 -> rawTimeSeconds
        41 -> rawTime12
        42 -> rawTime.replace(":", " • ")
        43 -> rawTime.replace(":", " ／ ")
        44 -> rawTime.replace(":", " — ")
        45 -> rawTime.replace(":", "  :  ")
        46 -> rawTime.replace(":", " ")
        47 -> "[ $rawTime ]"
        48 -> "▌ $rawTime ▐"
        49 -> "⌁ $rawTime ⌁"
        else -> rawTime
    }
    val date = if (compactDate) SimpleDateFormat("EEEE", trLocale).format(d).replaceFirstChar { it.uppercase(trLocale) } + " • " + SimpleDateFormat("d MMMM", trLocale).format(d) else SimpleDateFormat("d MMMM yyyy", trLocale).format(d) + "  " + SimpleDateFormat("EEEE", trLocale).format(d)
    if(artTheme.isArtReferenceTheme() && clockStyle == 0) {
        WidgetLongPressHost("clock",ui,modifier,editable) { ArtClockFace(artTheme,rawTime,if(ui.cfg.showDate.value||forceDate) date else null,size.value>=20f,Modifier.wrapContentWidth()) }
        return
    }
    val st = if (shadow) TextStyle(shadow = Shadow(themeColor(Color(0x99000000), LocalTheme.current), Offset(0f, 2f), 8f)) else TextStyle.Default
    val offsetX = if (compactDate) 0.dp else when (ClockAppearancePrefs.position.intValue) { 0 -> (-28).dp; 2 -> 28.dp; else -> 0.dp }
    WidgetLongPressHost("clock", ui, modifier.offset(x = offsetX).wrapContentWidth(), editable) {
        Column(Modifier.wrapContentWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (clockStyle in 10..39) {
                val analogColor = when (clockStyle) {
                    11, 15, 20, 30 -> themeColor(Color(0xFFFFD479), LocalTheme.current)
                    13, 19, 21, 31 -> themeColor(Color(0xFF62D9FF), LocalTheme.current)
                    16, 22, 32 -> themeColor(Color(0xFF79E0B0), LocalTheme.current)
                    18, 23, 33 -> Color.White
                    24, 34 -> themeColor(Color(0xFFC8A6FF), LocalTheme.current)
                    25, 35 -> themeColor(Color(0xFFFF8D83), LocalTheme.current)
                    else -> clockColor
                }
                val oceanHues = LocalTheme.current.hues
                Canvas(Modifier.size((size.value * 1.55f).coerceIn(if (compactDate) 28f else 54f, if (compactDate) 56f else 112f).dp)) {
                    val radius = this.size.minDimension * 0.46f
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val sw = (this.size.minDimension * if (clockStyle == 17) 0.035f else 0.022f).coerceAtLeast(1f)
                    drawCircle(analogColor.copy(alpha = 0.16f), radius, center)
                    if (oceanTheme) drawCircle(brush = Brush.sweepGradient(listOf(oceanHues.a, oceanHues.b, oceanHues.c, oceanHues.a)), radius = radius, center = center, style = Stroke(sw * 1.55f))
                    drawCircle(analogColor, radius, center, style = Stroke(sw))
                    if (clockStyle == 17 || clockStyle in 20..39 && clockStyle % 4 == 0) drawCircle(analogColor.copy(alpha = 0.55f), radius * 0.82f, center, style = Stroke(sw * 0.65f))
                    if (clockStyle in 20..39 && clockStyle % 3 == 0) drawCircle(analogColor.copy(alpha = 0.16f), radius * 0.70f, center, style = Stroke(sw * 0.55f))
                    for (i in 0 until 60) {
                        val angle = Math.toRadians(i * 6.0 - 90.0)
                        val major = i % 5 == 0
                        val cardinal = i % 15 == 0
                        val inner = radius * when {
                            clockStyle in 20..39 && clockStyle % 5 == 0 && cardinal -> 0.68f
                            major -> 0.78f
                            clockStyle in 20..39 && clockStyle % 5 == 1 -> 0.91f
                            else -> 0.88f
                        }
                        val outer = radius * 0.94f
                        val p1 = Offset(center.x + inner * kotlin.math.cos(angle).toFloat(), center.y + inner * kotlin.math.sin(angle).toFloat())
                        val p2 = Offset(center.x + outer * kotlin.math.cos(angle).toFloat(), center.y + outer * kotlin.math.sin(angle).toFloat())
                        if ((clockStyle == 11 || clockStyle in 20..39 && clockStyle % 5 == 2) && major) drawCircle(analogColor, sw * 1.15f, p2)
                        else if (clockStyle in 20..39 && clockStyle % 5 == 3 && major) drawCircle(analogColor, sw * 1.45f, p2)
                        else drawLine(if (major || cardinal) analogColor else analogColor.copy(alpha = 0.48f), p1, p2, if (major || cardinal) sw * 1.6f else sw * 0.65f, cap = StrokeCap.Round)
                    }
                    val cal = Calendar.getInstance().apply { timeInMillis = now }
                    fun hand(degrees: Float, length: Float, width: Float, color: Color) {
                        val angle = Math.toRadians(degrees.toDouble() - 90.0)
                        drawLine(color, center, Offset(center.x + radius * length * kotlin.math.cos(angle).toFloat(), center.y + radius * length * kotlin.math.sin(angle).toFloat()), width, cap = StrokeCap.Round)
                    }
                    hand((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30f, 0.48f, sw * 2.8f, clockColor)
                    hand(cal.get(Calendar.MINUTE) * 6f, 0.72f, sw * 1.7f, clockColor)
                    if (clockStyle != 12 && clockStyle != 18 && clockStyle % 3 != 0) hand(cal.get(Calendar.SECOND) * 6f, 0.82f, sw * 0.7f, analogColor)
                    drawCircle(analogColor, sw * 2.2f, center)
                }
            } else {
                Text(time, color = clockColor, fontSize = size * scale,
                    fontWeight = if (clockStyle == 9) FontWeight.Light else if (clockStyle == 8) FontWeight.ExtraBold else LocalTheme.current.clockWeight,
                    style = st, lineHeight = size * scale, maxLines = 1, softWrap = false)
            }
            if (ui.cfg.showDate.value || forceDate) Text(date, color = clockColor.copy(alpha = 0.78f), fontSize = dateSize * scale, style = st, maxLines = 1, softWrap = false)
        }
    }
}

// ───────────────────────── Hava durumu ─────────────────────────
@Composable
fun AnimatedWeatherGlyph(code: Int, tint: Color, modifier: Modifier = Modifier, windy: Boolean = false) {
    val artTheme=LocalTheme.current
    if(artTheme.isArtReferenceTheme()) { ArtWeatherGlyph(artTheme,code,modifier.size(46.dp),windy); return }
    val transition = rememberInfiniteTransition(label = "weather-motion")
    val phase by transition.animateFloat(0f, 1f, animationSpec = infiniteRepeatable(tween(1400), repeatMode = RepeatMode.Restart), label = "weather-phase")
    val isSnow = code in setOf(71, 73, 75, 77, 85, 86)
    val isRain = code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
    val isWind = windy || code in setOf(45, 48)
    val isSunny = code == 0 || code == 1
    val activeTheme = LocalTheme.current
    val sunTint = themeColor(Color(0xFFFFC857), activeTheme)
    val rainTint = themeColor(Color(0xFF65BFFF), activeTheme)
    Canvas(modifier.size(46.dp)) {
        val w = size.width
        val h = size.height
        val cloud = if (isSunny) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.88f)
        if (isSunny) {
            val sun = Offset(w * 0.50f, h * 0.40f)
            drawCircle(sunTint, w * 0.19f, sun)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                drawLine(sunTint, Offset(sun.x + kotlin.math.cos(a).toFloat() * w * 0.25f, sun.y + kotlin.math.sin(a).toFloat() * h * 0.25f), Offset(sun.x + kotlin.math.cos(a).toFloat() * w * 0.34f, sun.y + kotlin.math.sin(a).toFloat() * h * 0.34f), w * 0.035f, cap = StrokeCap.Round)
            }
        } else {
            drawCircle(cloud, w * 0.19f, Offset(w * 0.38f, h * 0.45f))
            drawCircle(cloud, w * 0.23f, Offset(w * 0.57f, h * 0.39f))
            drawCircle(cloud, w * 0.17f, Offset(w * 0.72f, h * 0.49f))
            drawRoundRect(cloud, Offset(w * 0.22f, h * 0.44f), Size(w * 0.58f, h * 0.25f), androidx.compose.ui.geometry.CornerRadius(w * 0.12f))
        }
        if (isRain) repeat(5) { i ->
            val x = w * (0.28f + i * 0.11f)
            val y = h * (0.75f + ((phase + i * 0.19f) % 1f) * 0.16f)
            drawLine(rainTint, Offset(x, y), Offset(x - w * 0.045f, y + h * 0.12f), w * 0.045f, cap = StrokeCap.Round)
        }
        if (isSnow) repeat(6) { i ->
            val x = w * (0.22f + i * 0.11f)
            val y = h * (0.72f + ((phase + i * 0.13f) % 1f) * 0.19f)
            drawCircle(Color.White, w * 0.035f, Offset(x, y))
        }
        if (isWind) repeat(3) { i ->
            val y = h * (0.70f + i * 0.10f)
            val start = w * (0.12f + ((phase + i * 0.2f) % 1f) * 0.08f)
            drawLine(tint, Offset(start, y), Offset(start + w * 0.70f, y), w * 0.035f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun WeatherPanel(ui: UiCtx, modifier: Modifier = Modifier, forecast: Boolean = false, forecastDays: Int = 5, editable: Boolean = true, title: String? = null, accentOverride: Color? = null) {
    val theme = LocalTheme.current
    val art = theme.isArtReferenceTheme()
    WidgetLongPressHost("weather", ui, modifier, editable) {
        val weatherAccent = accentOverride ?: LocalTheme.current.hues.a
        val w = ui.live.weather
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val narrow = maxWidth < 180.dp
            Panel(Modifier.fillMaxSize(), title?.takeIf { it.isNotBlank() }) {
            if (w == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Public, null, tint = if(art) homeMuted(theme) else Ink.muted, modifier = Modifier.size(if (narrow) 20.dp else 28.dp))
                    Spacer(Modifier.width(if (narrow) 4.dp else 8.dp))
                    Column {
                        Text(if (ui.live.weatherFailed) "Hava verisi alınamadı" else "Hava yükleniyor…", color = if(art) homeInk(theme) else Ink.text, fontSize = if (narrow) 9.sp else 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(ui.city.name + " • internet gerekir", color = if(art) homeMuted(theme) else Ink.muted, fontSize = if (narrow) 7.sp else 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedWeatherGlyph(w.code, weatherAccent, Modifier.size(if (narrow) 25.dp else 38.dp), windy = w.wind >= 25)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(w.temp.toString() + "°C", color = if(art) homeInk(theme) else Ink.text, fontSize = if (narrow) 17.sp else if(art) 32.sp else 24.sp, fontFamily = artTitleFont(theme), fontWeight = if(art) FontWeight.Normal else FontWeight.Bold)
                        Text(wxText(w.code), color = if(art) homeInk(theme) else Ink.text, fontSize = if (narrow) 8.sp else 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ui.city.name + " • nem %" + w.humidity + " • " + w.wind.toString() + " km/sa", color = if(art) homeMuted(theme) else Ink.muted, fontSize = if (narrow) 6.sp else 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val updatedMinutes = ((System.currentTimeMillis() - w.fetchedAt).coerceAtLeast(0L) / 60_000L).toInt()
                Text(
                    when {
                        updatedMinutes < 1 -> "Şimdi güncellendi"
                        updatedMinutes == 1 -> "1 dakika önce güncellendi"
                        else -> updatedMinutes.toString() + " dakika önce güncellendi"
                    },
                    color = if(art) homeMuted(theme) else Ink.muted, fontSize = 7.sp, maxLines = 1
                )
                if (forecast && w.days.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(Modifier.fillMaxWidth().focusGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(w.days.take(forecastDays.coerceIn(1, 15))) { d ->
                            Column(
                                Modifier.width(if (forecastDays <= 5) 62.dp else 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .then(if(art) Modifier.artUtilitySurface(theme) else Modifier.background(Color.White.copy(alpha = .045f)))
                                    .padding(vertical = 7.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(d.label.replaceFirstChar { it.uppercase(Locale("tr")) }, color = if(art) homeMuted(theme) else Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                                AnimatedWeatherGlyph(d.code, weatherAccent, Modifier.size(if (forecastDays <= 5) 25.dp else 20.dp), windy = w.wind >= 25)
                                Text(d.max.toString() + "°", color = if(art) homeInk(theme) else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(d.min.toString() + "°", color = if(art) homeMuted(theme) else Ink.muted, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

// ───────────────────────── Namaz vakitleri ─────────────────────────
@Composable
fun PrayerPanel(ui: UiCtx, modifier: Modifier = Modifier, list: Boolean = false, editable: Boolean = true, fullDashboard: Boolean = false, expanded: Boolean = false, accentOverride: Color? = null) {
    WidgetLongPressHost("prayer", ui, modifier, editable) { if (fullDashboard) PrayerDashboard(ui, Modifier.fillMaxSize(), expanded) else PrayerMiniPanel(ui, Modifier.fillMaxSize(), accentOverride) }
}

// ───────────────────────── Sistem durumu ─────────────────────────
@Composable
fun MiniRing(pct: Int, label: String, size: Dp = 52.dp) {
    val h = LocalTheme.current.hues
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 5.dp.toPx()
                val tl = Offset(sw / 2, sw / 2); val sz = Size(this.size.width - sw, this.size.height - sw)
                drawArc(color = Ink.line, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw))
                drawArc(brush = Brush.linearGradient(listOf(h.a, h.b)), startAngle = -90f, sweepAngle = 360f * pct.coerceIn(0, 100) / 100f, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text("%$pct", color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = Ink.muted, fontSize = 8.sp)
    }
}

@Composable
fun SystemPanel(ui: UiCtx, modifier: Modifier = Modifier, editable: Boolean = true) {
    WidgetLongPressHost("system", ui, modifier, editable) {
    val s = ui.live.stats
    val b = ui.live.battery
    val h = LocalTheme.current.hues
    Panel(Modifier.fillMaxSize(), "Sistem durumu") {
        if (ui.cfg.showStats.value) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    MiniRing(s.ramPct, "RAM", 46.dp)
                    Text(s.ramText, color = Ink.muted, fontSize = 7.sp, maxLines = 1, softWrap = false)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    MiniRing(s.storagePct, "Depolama", 46.dp)
                    Text(s.storageText, color = Ink.muted, fontSize = 7.sp, maxLines = 1, softWrap = false)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    if (b != null) {
                        MiniRing(b, "Pil", 46.dp)
                        Text(if (ui.live.charging) "Şarj oluyor" else "Pil seviyesi", color = Ink.muted, fontSize = 7.sp, maxLines = 1)
                    } else {
                        Icon(if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, tint = h.a, modifier = Modifier.size(24.dp))
                        Text(s.net, color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(if (ui.live.bluetooth == true) "Bluetooth açık" else "Ağ durumu", color = Ink.muted, fontSize = 7.sp, maxLines = 1)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, tint = h.a, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (s.netOn) "Bağlantı etkin" else "Ağ bağlantısı kapalı", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(s.net, color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                    Text("Ayrıntılı RAM, depolama ve pil göstergeleri gizli", color = Ink.muted, fontSize = 7.sp, maxLines = 2)
                }
                if (b != null) Text("$b%", color = h.a, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    }
}

// ───────────────────────── Medya ─────────────────────────
@Composable
fun MediaPanel(ui: UiCtx, modifier: Modifier = Modifier, editable: Boolean = true, accentOverride: Color? = null) {
    WidgetLongPressHost("media", ui, modifier, editable) {
    val mediaAccent = accentOverride ?: LocalTheme.current.hues.a
    val m = ui.live.media
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val narrow = maxWidth < 180.dp
    Panel(Modifier.fillMaxSize(), "Şu an çalıyor") {
        when {
            !ui.live.mediaPermission -> {
                Text("Medya bilgisi için bildirim erişimi gerekir.", color = Ink.muted, fontSize = 9.sp)
                Spacer(Modifier.height(4.dp))
                GlassButton("İzin ver", Icons.Rounded.Notifications) { ui.go("permissions") }
            }
            m == null -> Text("Çalan medya yok.", color = Ink.muted, fontSize = if (narrow) 8.sp else 10.sp, maxLines = 1)
            else -> Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(if (narrow) 30.dp else 46.dp).clip(RoundedCornerShape(10.dp)).background(Ink.glass)) {
                        if (m.art != null) Image(m.art, null, Modifier.fillMaxSize())
                        else Icon(Icons.Rounded.ViewInAr, null, tint = mediaAccent, modifier = Modifier.align(Alignment.Center).size(22.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.title, color = Ink.text, fontSize = if (narrow) 8.sp else 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (m.artist.isBlank()) m.app else m.artist + " • " + m.app, color = Ink.muted, fontSize = if (narrow) 6.sp else 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            MiniIcon(Icons.Rounded.SkipPrevious, size = if (narrow) 20.dp else 26.dp, tintOverride = mediaAccent) { try { m.controller.transportControls.skipToPrevious() } catch (_: Exception) {} }
                            MiniIcon(if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, size = if (narrow) 20.dp else 26.dp, tintOverride = mediaAccent) {
                                try { if (m.playing) m.controller.transportControls.pause() else m.controller.transportControls.play() } catch (_: Exception) {}
                            }
                            MiniIcon(Icons.Rounded.SkipNext, size = if (narrow) 20.dp else 26.dp, tintOverride = mediaAccent) { try { m.controller.transportControls.skipToNext() } catch (_: Exception) {} }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ui.apps.firstOrNull { it.pkg == m.packageName }?.let { app ->
                        GlassButton("Uygulamayı aç", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { ui.open(app) }
                    }
                    GlassButton("Medya merkezi", Icons.Rounded.Dashboard, Modifier.weight(1f)) { ui.go("nowplaying") }
                }
            }
        }
    }
    }
    }
}

@Composable
fun MiniIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, size: Dp = 26.dp, tintOverride: Color? = null, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(Modifier.size(size), CircleShape, onClick = onClick) { f ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (f) Color.White else (tintOverride ?: h.a), modifier = Modifier.size(15.dp))
        }
    }
}

// ───────────────────────── Hızlı erişim ─────────────────────────
@Composable
fun QuickPanel(ui: UiCtx, modifier: Modifier = Modifier, editable: Boolean = true) {
    WidgetLongPressHost("quick", ui, modifier, editable) {
    val s = ui.live.stats
    val bt = ui.live.bluetooth
    val muted = ui.live.muted || ui.live.volumePct == 0
    Panel(Modifier.fillMaxSize(), "Hızlı erişim") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton(if (s.netOn) s.net else "Wi‑Fi kapalı", if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, Modifier.weight(1f), selected = s.netOn) { ui.system(Settings.ACTION_WIFI_SETTINGS) }
            GlassButton(when (bt) { true -> "Bluetooth açık"; false -> "Bluetooth kapalı"; null -> "Bluetooth" }, if (bt == false) Icons.Rounded.BluetoothDisabled else Icons.Rounded.Bluetooth, Modifier.weight(1f), selected = bt == true) { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) }
        }
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton("Ekran", Icons.Rounded.Tune, Modifier.weight(1f)) { ui.system(Settings.ACTION_DISPLAY_SETTINGS) }
            GlassButton("Ses %${if (muted) 0 else ui.live.volumePct}", if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, Modifier.weight(1f), selected = !muted) { ui.quick() }
        }
    }
    }
}

// ───────────────────────── Durum simgeleri ─────────────────────────
@Composable
private fun StatusBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    compact: Boolean = false,
    appearanceKey: String? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val theme = LocalTheme.current
    val context = LocalContext.current
    val appearance = if (appearanceKey != null) ThemeElementAppearancePrefs.get(context, theme.id, "top.$appearanceKey") else ThemeElementAppearance()
    val shape = RoundedCornerShape((appearance.radius.coerceIn(0, 5) * 4).dp)
    val baseSize = if (compact) 19.dp else 24.dp
    val width = baseSize * (0.85f + appearance.width * 0.075f)
    val height = baseSize * (0.85f + appearance.height * 0.075f)
    val customSurface = appearance.background != 0x332A3548 || appearance.border != 0x667E9AB8 || appearance.backgroundPack > 0
    var showAppearance by remember(theme.id, appearanceKey) { mutableStateOf(false) }
    FocusBox(
        Modifier.size(width, height).then(if (appearanceKey != null) themeElementMotion(appearance) else Modifier),
        shape,
        showFocusBorder = !customSurface,
        bareSurface = customSurface,
        onLongClick = { if (onLongClick != null) onLongClick() else showAppearance = true },
        onClick = onClick
    ) { focused ->
        val base = if (appearance.background != 0x332A3548) Color(appearance.background) else Color.Transparent
        Box(
            Modifier.fillMaxSize().clip(shape)
                .then(if (appearance.backgroundPack > 0) Modifier.background(themeElementBackgroundBrush(appearance, base, tint), shape)
                    else if (appearance.background != 0x332A3548) Modifier.background(base, shape) else Modifier)
                .then(if (appearance.border != 0x667E9AB8) Modifier.border(1.dp, Color(appearance.border), shape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null,
                tint = if (focused) Color.White else themeElementIconTint(appearance, if (appearance.foreground != 0xFFFFFFFF.toInt()) Color(appearance.foreground) else tint, tint),
                modifier = Modifier.size(if (compact) minOf(width, height) * .68f else minOf(width, height) * .70f))
            if (focused) Box(Modifier.align(Alignment.BottomCenter).width(if (compact) 10.dp else 12.dp).height(2.dp)
                .clip(RoundedCornerShape(2.dp)).background(tint))
        }
    }
    if (showAppearance && appearanceKey != null) ThemeElementAppearanceDialog(
        themeId = theme.id,
        elementId = "top.$appearanceKey",
        title = when (appearanceKey) {
            "wifi" -> "Wi-Fi"
            "bluetooth" -> "Bluetooth"
            "sound" -> "Ses"
            "notifications" -> "Bildirimler"
            else -> appearanceKey
        },
        onDismiss = { showAppearance = false }
    )
}

@Composable
fun StatusIcons(
    ui: UiCtx,
    accentOverride: Color? = null,
    compact: Boolean = false,
    onLongClick: ((String) -> Unit)? = null
) {
    val h = LocalTheme.current.hues
    val statusAccent = accentOverride ?: h.a
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 7.dp)) {
        StatusBtn(Icons.Rounded.Wifi, statusAccent, compact, "wifi", { onLongClick?.invoke("wifi") }) { ui.quick() }
        StatusBtn(Icons.Rounded.Bluetooth, statusAccent, compact, "bluetooth", { onLongClick?.invoke("bluetooth") }) { ui.quick() }
        StatusBtn(if (ui.live.muted || ui.live.volumePct == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            statusAccent, compact, "sound", { onLongClick?.invoke("sound") }) { ui.quick() }
        StatusBtn(Icons.Rounded.Notifications, statusAccent, compact, "notifications",
            { onLongClick?.invoke("notifications") }) { ui.go("notif") }
    }
}

@Composable
fun ThemeChip(ui: UiCtx) {
    val t = LocalTheme.current
    GlassButton("Temalar", Icons.Rounded.Palette) { ui.go("theme_install") }
}

@Composable
fun TopInfoBar(ui: UiCtx, modifier: Modifier = Modifier, showTheme: Boolean = true) {
    val h = LocalTheme.current.hues
    val w = ui.live.weather
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (ui.cfg.wClock.value) ClockBlock(ui, 26.sp, dateSize = 9.sp)
        if (ui.cfg.wClock.value && ui.cfg.wWeather.value) Spacer(Modifier.width(14.dp))
        if (ui.cfg.wWeather.value) {
            if (w != null) {
                Icon(wxIcon(w.code), null, tint = h.a, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(5.dp))
                Column {
                    Text(w.temp.toString() + "°C", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(ui.city.name, color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                }
            } else {
                Column {
                    Text("Hava durumu", color = Ink.muted, fontSize = 9.sp)
                    Text(ui.city.name, color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        StatusIcons(ui)
        if (showTheme) { Spacer(Modifier.width(10.dp)); ThemeChip(ui) }
    }
}


@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun rememberFeedThumbnail(url: String, articleUrl: String = ""): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, url, articleUrl) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                fun imageFrom(target: String): ImageBitmap? {
                    if (!target.startsWith("https://") && !target.startsWith("http://")) return null
                    val c = (URL(target).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4500; readTimeout = 5500; instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                    }
                    return try {
                        if (c.responseCode !in 200..299 || c.contentLengthLong > 4L * 1024L * 1024L) null
                        else c.inputStream.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap() }
                    } finally { c.disconnect() }
                }
                imageFrom(url) ?: run {
                    if (articleUrl.isBlank()) null else {
                        val c = (URL(articleUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 4500; readTimeout = 5500; instanceFollowRedirects = true
                            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                        }
                        val html = try { if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText().take(700_000) } else "" } finally { c.disconnect() }
                        val image = Regex("""<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.getOrNull(1)
                            ?: Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image|twitter:image)["']""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.getOrNull(1)
                        imageFrom(image.orEmpty())
                    }
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/** TV haber kanallarındaki gibi görselli ve hızlı akan son dakika bandı. */
@Composable
fun BreakingNewsTicker(ui: UiCtx, modifier: Modifier = Modifier) {
    val snapshot = ui.live.newsFeed
    val context = LocalContext.current
    val sizePrefs = remember { context.getSharedPreferences("hayalos_news_ticker", Context.MODE_PRIVATE) }
    var sizeScale by remember { mutableStateOf(sizePrefs.getFloat("size_scale", 0.8f).coerceIn(0.6f, 1.2f)) }
    var showSizeSettings by remember { mutableStateOf(false) }
    val uniqueItems = remember(snapshot.items) {
        snapshot.items.distinctBy { item ->
            item.link.trim().ifBlank { item.title.trim().lowercase(Locale("tr")) }
        }
    }
    var currentIndex by remember(uniqueItems) { mutableStateOf(0) }
    var opened by remember { mutableStateOf<FeedItem?>(null) }
    LaunchedEffect(uniqueItems) {
        currentIndex = 0
        while (uniqueItems.isNotEmpty()) {
            currentIndex = (currentIndex + 1) % uniqueItems.size
            delay(5_000L)
        }
    }
    val item = uniqueItems.getOrNull(currentIndex)
    val scaledHeight = 48.dp * sizeScale
    Row(
        modifier.fillMaxWidth().height(scaledHeight).clip(RoundedCornerShape(9.dp))
            .background(Brush.horizontalGradient(listOf(themeColor(Color(0xF51A202B), LocalTheme.current), themeColor(Color(0xF5121A27), LocalTheme.current), themeColor(Color(0xF51A202B), LocalTheme.current))))
            .border(1.dp, themeColor(Color(0xAAE44756), LocalTheme.current), RoundedCornerShape(9.dp))
            .clickable(enabled = item?.link?.isNotBlank() == true) { if (item != null) opened = item }
            .padding(horizontal = 6.dp * sizeScale, vertical = 3.dp * sizeScale),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp * sizeScale)
    ) {
        Box(Modifier.width(70.dp * sizeScale).fillMaxHeight().clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(themeColor(Color(0xFFE94757), LocalTheme.current), themeColor(Color(0xFFB91F35), LocalTheme.current)))), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("● CANLI", color = Color.White.copy(alpha = 0.9f), fontSize = 6.sp * sizeScale, fontWeight = FontWeight.Bold)
                Text("SON DAKİKA", color = Color.White, fontSize = 8.sp * sizeScale, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
            }
        }
        val thumbnail = rememberFeedThumbnail(item?.imageUrl.orEmpty(), item?.link.orEmpty())
        Box(Modifier.size(width = 61.dp * sizeScale, height = 35.dp * sizeScale).clip(RoundedCornerShape(5.dp)).background(themeColor(Color(0xFF293648), LocalTheme.current)), contentAlignment = Alignment.Center) {
            if (thumbnail != null) Image(thumbnail, "Haber fotoğrafı", Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else Icon(Icons.Rounded.Public, null, tint = themeColor(Color(0xFF8FA6C2), LocalTheme.current), modifier = Modifier.size(18.dp * sizeScale))
        }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(3.dp)), verticalArrangement = Arrangement.Center) {
            val headline = item?.title ?: (snapshot.error ?: "Son dakika haberleri yükleniyor…")
            Text(headline, color = Color.White, fontSize = 9.sp * sizeScale,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE, velocity = 43.dp * sizeScale, initialDelayMillis = 0))
            Text(item?.detail?.takeIf { it.isNotBlank() } ?: "Türkiye • Güncel haber akışı", color = themeColor(Color(0xFFFFA6AE), LocalTheme.current), fontSize = 6.sp * sizeScale, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(5.dp * sizeScale).clip(CircleShape).background(themeColor(Color(0xFFFF475B), LocalTheme.current)))
            Text("CANLI", color = themeColor(Color(0xFFFF9AA5), LocalTheme.current), fontSize = 6.sp * sizeScale, fontWeight = FontWeight.ExtraBold)
        }
        Icon(Icons.Rounded.Tune, "Haber bandı boyut ayarı", tint = themeColor(Color(0xFF9EB6C8), LocalTheme.current),
            modifier = Modifier.size(16.dp * sizeScale).clickable { showSizeSettings = true })
    }
    if (showSizeSettings) {
        Dialog(onDismissRequest = { showSizeSettings = false }) {
            HayalDialogFocusGuard("ticker_size_settings")
            CompositionLocalProvider(LocalFocusSection provides "ticker_size_settings") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(themeColor(Color(0xFF142131), LocalTheme.current)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Haber bandı boyutu", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Genişlik ve yükseklik ölçeği: %${(sizeScale * 100).toInt()}", color = themeColor(Color(0xFFB9C5D4), LocalTheme.current), fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton("−", Icons.Rounded.Tune, Modifier.weight(1f)) {
                        sizeScale = (sizeScale - 0.1f).coerceAtLeast(0.6f)
                        sizePrefs.edit().putFloat("size_scale", sizeScale).apply()
                    }
                    GlassButton("+", Icons.Rounded.Tune, Modifier.weight(1f)) {
                        sizeScale = (sizeScale + 0.1f).coerceAtMost(1.2f)
                        sizePrefs.edit().putFloat("size_scale", sizeScale).apply()
                    }
                }
                GlassButton("Tamam", Icons.Rounded.Stop, Modifier.fillMaxWidth()) { showSizeSettings = false }
            }
            }
        }
    }
    opened?.let { selected ->
        Dialog(onDismissRequest = { opened = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            HayalDialogFocusGuard("ticker_web_dialog")
            CompositionLocalProvider(LocalFocusSection provides "ticker_web_dialog") {
            Column(Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.88f).clip(RoundedCornerShape(18.dp)).background(themeColor(Color(0xFF101827), LocalTheme.current))) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(selected.title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
                    GlassButton("Kapat", Icons.Rounded.Stop) { opened = null }
                }
                AndroidView(factory = { context -> WebView(context).apply {
                    settings.javaScriptEnabled = false; settings.domStorageEnabled = false; webViewClient = WebViewClient(); loadUrl(selected.link)
                } }, modifier = Modifier.fillMaxSize())
            }
            }
        }
    }
}

@Composable
fun FeedPanel(title: String, snapshot: FeedSnapshot, modifier: Modifier = Modifier, expanded: Boolean = false, fullDetail: Boolean = false) {
    val feedItems = remember(snapshot.items) {
        snapshot.items.distinctBy { item ->
            item.title.trim().lowercase(trLocale).replace(Regex("[^\\p{L}\\p{N}]"), "")
                .ifBlank { item.link.substringBefore("?").trimEnd('/').lowercase(trLocale) }
        }
    }
    var opened by remember { mutableStateOf<FeedItem?>(null) }
    val pulse = rememberInfiniteTransition(label = "feed-live").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), repeatMode = RepeatMode.Reverse),
        label = "feed-pulse"
    ).value
    val tickerLabel = when {
        title.contains("haber", true) -> "SON DAKİKA"
        title.contains("spor", true) -> "CANLI SKOR"
        title.contains("döviz", true) || title.contains("kur", true) -> "PİYASA"
        else -> "CANLI AKIŞ"
    }
    val tickerText = remember(snapshot.items) {
        feedItems.joinToString("     •     ") { item ->
            buildString {
                append(item.title)
                if (item.detail.isNotBlank()) append("  ").append(item.detail)
            }
        }
    }
    Panel(modifier, title = title, pad = 7.dp) {
        if (expanded) {
            if (fullDetail && snapshot.error != null && feedItems.isNotEmpty()) Text(snapshot.error.orEmpty(), color = homeMuted(LocalTheme.current), fontSize = 12.sp)

            if (feedItems.isEmpty()) {
                Text(snapshot.error ?: "Akış yükleniyor…", color = homeMuted(LocalTheme.current), fontSize = 9.sp)
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f).focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(if (fullDetail) feedItems else feedItems.take(8)) { item ->
                        FocusBox(
                            Modifier.fillMaxWidth(),
                            RoundedCornerShape(8.dp),
                            onClick = { if (item.link.isNotBlank()) opened = item }
                        ) { focused ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (focused) LocalTheme.current.panelFill.copy(alpha = 0.98f) else themeColor(Color(0x221D2A3A), LocalTheme.current))
                                    .border(1.dp, if (focused) LocalTheme.current.hues.a else Color.Transparent, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val marketMark = when (item.title.trim().lowercase(trLocale)) {
                                    "bitcoin" -> "₿"
                                    "ethereum" -> "Ξ"
                                    "altın" -> "Au"
                                    "borsa istanbul 100" -> "BIST"
                                    "dolar" -> "$"
                                    "euro" -> "€"
                                    "sterlin" -> "£"
                                    else -> "i"
                                }
                                val thumbnail = rememberFeedThumbnail(item.imageUrl, item.link)
                                if (thumbnail != null) {
                                    Image(thumbnail, contentDescription = null, modifier = Modifier.size(width = 54.dp, height = 42.dp).clip(RoundedCornerShape(6.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                } else {
                                    Box(Modifier.size(width = 54.dp, height = 42.dp).clip(RoundedCornerShape(6.dp)).background(themeColor(Color(0x332D3B50), LocalTheme.current)), contentAlignment = Alignment.Center) {
                                        Text(marketMark, color = if (marketMark == "i") Ink.muted else LocalTheme.current.hues.a, fontSize = if (marketMark == "BIST") 9.sp else 16.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.title, color = homeInk(LocalTheme.current), fontSize = if (fullDetail) 14.sp else 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (item.detail.isNotBlank()) Text(item.detail, color = LocalTheme.current.hues.a, fontSize = if (fullDetail) 11.sp else 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("●", color = themeColor(Color(0xFFFF465B), LocalTheme.current).copy(alpha = pulse), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    tickerLabel,
                    color = if (tickerLabel == "SON DAKİKA") themeColor(Color(0xFFFF6677), LocalTheme.current) else LocalTheme.current.hues.a,
                    fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
                )
                Box(Modifier.width(1.dp).height(15.dp).background(Ink.line))
                if (tickerText.isBlank()) {
                    Text(snapshot.error ?: "Akış yükleniyor…", color = homeMuted(LocalTheme.current), fontSize = 9.sp, maxLines = 1)
                } else {
                    Text(
                        tickerText,
                        color = homeInk(LocalTheme.current),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f).basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 18.dp,
                            initialDelayMillis = 900
                        ).clickable(enabled = feedItems.firstOrNull()?.link?.isNotBlank() == true) {
                            opened = feedItems.firstOrNull()
                        }
                    )
                }
                Text(if (snapshot.error != null) "ÖNB." else "CANLI", color = homeMuted(LocalTheme.current), fontSize = 7.sp, maxLines = 1)
            }
        }
    }
    opened?.let { item ->
        Dialog(onDismissRequest = { opened = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            HayalDialogFocusGuard("feed_web_dialog")
            CompositionLocalProvider(LocalFocusSection provides "feed_web_dialog") {
            Column(Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.88f).clip(RoundedCornerShape(18.dp)).background(themeColor(Color(0xFF101827), LocalTheme.current))) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.title, color = homeInk(LocalTheme.current), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
                    GlassButton("Kapat", Icons.Rounded.Stop) { opened = null }
                }
                AndroidView(factory = { context -> WebView(context).apply {
                    settings.javaScriptEnabled = false
                    settings.domStorageEnabled = false
                    webViewClient = WebViewClient()
                    loadUrl(item.link)
                } }, modifier = Modifier.fillMaxSize())
            }
            }
        }
    }
}

@Composable
fun AppWidgetsPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val selected = ui.apps.filter { it.pkg in ui.store.appWidgets || it.kind == Kind.VIDEO }
        .distinctBy { it.pkg }.take(10)
    val refreshTick = rememberNow(4000)
    val notices = remember(refreshTick) { HayalNotificationListener.items.toList() }
    Panel(modifier, "İnteraktif uygulama akışı", pad = 10.dp) {
        if (selected.isEmpty()) {
            Text("Film ve dizi kartları için Uygulamalar bölümünden video uygulamalarını seç.", color = Ink.muted, fontSize = 9.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.focusGroup()) {
                items(selected, key = { it.pkg }) { app ->
                    val nowPlaying = ui.live.media?.takeIf { it.packageName == app.pkg }
                    val latest = notices.filter { it.packageName == app.pkg }
                        .distinctBy { it.title.trim().lowercase(trLocale) }.take(if (nowPlaying != null) 1 else 2)
                    FocusBox(
                        Modifier.width(194.dp).height(132.dp),
                        onLongClick = { ui.sheet(app) },
                        onClick = { ui.open(app) }
                    ) { focused ->
                        Column(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                                .background(if (focused) LocalTheme.current.panelFill.copy(alpha = 0.98f) else themeColor(Color(0x44131D30), LocalTheme.current))
                                .border(1.dp, if (focused) LocalTheme.current.hues.a else Ink.line, RoundedCornerShape(13.dp))
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Image(app.icon, app.label, Modifier.size(30.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(app.label, color = if (focused) LocalTheme.current.hues.a else Ink.text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("İÇERİK KARTI", color = Ink.muted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(18.dp))
                            }
                            if (nowPlaying != null) {
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(LocalTheme.current.hues.a.copy(alpha = 0.13f)).padding(horizontal = 6.dp, vertical = 5.dp)) {
                                    Text(if (nowPlaying.playing) "ŞİMDİ OYNATILIYOR" else "SON MEDYA", color = LocalTheme.current.hues.a, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(nowPlaying.title, color = Ink.text, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (nowPlaying.artist.isNotBlank()) Text(nowPlaying.artist, color = Ink.muted, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (latest.isNotEmpty()) {
                                latest.forEach { notice ->
                                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(themeColor(Color(0x221A2638), LocalTheme.current)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                                        Text(notice.title.ifBlank { "Yeni içerik" }, color = Ink.text, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (notice.body.isNotBlank()) Text(notice.body, color = Ink.muted, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            } else {
                                Text("Uygulamada devam eden veya yeni içerik varsa burada gösterilir.", color = Ink.muted, fontSize = 8.sp, maxLines = 2)
                                Text(if (ui.live.mediaPermission) "Son içerik bildirimi bekleniyor" else "İçerik akışı için bildirim erişimi gerekli", color = LocalTheme.current.hues.a, fontSize = 7.sp, maxLines = 1)
                            }
                            Spacer(Modifier.weight(1f))
                            Text("Açmak için OK • Düzenlemek için uzun bas", color = Ink.muted, fontSize = 7.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun selectDockApps(ui: UiCtx, source: String, limit: Int): List<TvApp> {
    val selected = when (source) {
        "favorites" -> ui.favorites
        "recent" -> ui.recents
        "popular" -> ui.top
        "all" -> ui.apps
        else -> ui.dock
    }
    return selected.distinctBy { it.pkg }.take(limit.coerceIn(1, 32))
}

/** Dock içerik kaynağı ve sınırı hem yatay hem dikey dock'ta aynı şekilde uygulanır. */
// ───────────────────────── Dock ─────────────────────────
private class ReferenceDockTileShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val slant = size.width * .18f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(slant, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width - slant, size.height)
            lineTo(0f, size.height)
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private fun dockAppAccent(bitmap: ImageBitmap): Color {
    return runCatching {
        val pixels = bitmap.toPixelMap()
        val step = maxOf(1, minOf(pixels.width, pixels.height) / 36)
        val buckets = HashMap<Int, Int>()
        for (y in 0 until pixels.height step step) {
            for (x in 0 until pixels.width step step) {
                val color = pixels[x, y]
                val r = (color.red * 255f).toInt().coerceIn(0, 255)
                val g = (color.green * 255f).toInt().coerceIn(0, 255)
                val b = (color.blue * 255f).toInt().coerceIn(0, 255)
                val hi = maxOf(r, g, b)
                val lo = minOf(r, g, b)
                if (color.alpha < .45f || hi < 55 || hi - lo < 32) continue
                val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
                buckets[key] = (buckets[key] ?: 0) + 1
            }
        }
        val key = buckets.maxByOrNull { it.value }?.key ?: return@runCatching Color(0xFF416A83)
        Color(
            red = (((key shr 10) and 31) * 255 / 31) / 255f,
            green = (((key shr 5) and 31) * 255 / 31) / 255f,
            blue = ((key and 31) * 255 / 31) / 255f,
            alpha = 1f
        )
    }.getOrDefault(Color(0xFF416A83))
}

@Composable
private fun ReferenceDockTile(
    app: TvApp,
    ui: UiCtx,
    tileWidth: Dp,
    iconSize: Dp,
    label: Boolean,
    focusScaleFactor: Float,
    tileIndex: Int,
    onLongClick: (() -> Unit)? = null
) {
    val shape = remember { ReferenceDockTileShape() }
    val activeTheme = LocalTheme.current
    val context = LocalContext.current
    val appearance = ThemeElementAppearancePrefs.get(context, activeTheme.id, "app.${app.pkg}", defaultRadius = 4)
    val itemShape = if (appearance.radius != 4) RoundedCornerShape((appearance.radius.coerceIn(0, 5) * 4).dp) else shape
    val widthScale = 0.85f + appearance.width * 0.075f
    val heightScale = 0.85f + appearance.height * 0.075f
    val customBackground = appearance.background != 0x332A3548 || appearance.backgroundPack > 0
    val customBorder = appearance.border != 0x667E9AB8
    // Referans renkleri yalnızca özgün Mosaic temasında kullanılır.
    // Diğer temalarda bütün dock kutuları seçili temanın ana/ikincil renklerinden üretilir.
    val palette = homeDockPalette(activeTheme)
    val accent = palette[tileIndex.mod(palette.size)]
    val secondary = Color(
        red = (accent.red * .72f).coerceIn(0f, 1f),
        green = (accent.green * .72f).coerceIn(0f, 1f),
        blue = (accent.blue * .72f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val deepAccent = Color(
        red = (accent.red * .38f).coerceIn(0f, 1f),
        green = (accent.green * .38f).coerceIn(0f, 1f),
        blue = (accent.blue * .38f).coerceIn(0f, 1f),
        alpha = 1f
    )
    FocusBox(
        Modifier.width(tileWidth * widthScale).height(48.dp * heightScale).then(themeElementMotion(appearance)),
        itemShape, bareSurface = true, showFocusBorder = false,
        focusKey = "dock_ref", contentId = app.pkg, focusIndex = tileIndex,
        onLongClick = { onLongClick?.invoke() ?: ui.sheet(app) },
        onClick = { ui.open(app) }
    ) { focused ->
        val scale by animateFloatAsState(
            targetValue = if (focused) focusScaleFactor.coerceIn(1f, 1.25f) else 1f,
            animationSpec = tween(180),
            label = "reference-dock-focus"
        )
        Column(
            Modifier.fillMaxSize()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .then(if (appearance.shadow > 1 || appearance.glow > 0) Modifier.shadow((appearance.shadow * 2 + appearance.glow * 3).dp, itemShape) else Modifier)
                .clip(itemShape)
                .background(
                    if (customBackground) {
                        val base = Color(appearance.background)
                        if (appearance.backgroundPack > 0) themeElementBackgroundBrush(appearance, base, accent)
                        else Brush.verticalGradient(listOf(base, base.copy(alpha = .82f)))
                    } else Brush.verticalGradient(
                        if (focused) listOf(accent.copy(red = (accent.red * 1.12f).coerceAtMost(1f),
                            green = (accent.green * 1.12f).coerceAtMost(1f),
                            blue = (accent.blue * 1.12f).coerceAtMost(1f)), secondary)
                        else if (activeTheme.light) listOf(androidx.compose.ui.graphics.lerp(accent, Color.White, .68f), androidx.compose.ui.graphics.lerp(accent, Color.White, .88f))
                        else listOf(accent.copy(alpha = .92f), deepAccent.copy(alpha = .96f))
                    ),
                    itemShape
                )
                .border(
                    if (focused) 2.dp else 1.2.dp,
                    if (customBorder) Brush.horizontalGradient(listOf(Color(appearance.border), Color(appearance.border)))
                    else Brush.horizontalGradient(
                        if (focused) listOf(Color.White.copy(alpha = .95f), accent, Color.White.copy(alpha = .95f))
                        else listOf(accent, secondary.copy(alpha = .92f), accent)
                    ),
                    itemShape
                )
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(rememberAppIcon(app), app.label, Modifier.size(iconSize.coerceIn(22.dp, 29.dp)).clip(RoundedCornerShape(8.dp)))
            if (label) {
                Text(
                    app.label,
                    color = if (activeTheme.light && !focused) homeInk(activeTheme) else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = themeElementFontFamily(appearance),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ReferenceDockAllTile(ui: UiCtx, tileWidth: Dp, iconSize: Dp, onLongClick: () -> Unit = {}) {
    val shape = remember { ReferenceDockTileShape() }
    val theme = LocalTheme.current
    val accent = if (theme.light) Color(0xFFB8C6D6) else homeDockPalette(theme).last()
    val deep = if (theme.light) Color(0xFFE8EDF4) else androidx.compose.ui.graphics.lerp(accent, Color.Black, .64f)
    FocusBox(
        Modifier.width(tileWidth).height(48.dp),
        shape, bareSurface = true, showFocusBorder = false,
        onLongClick = onLongClick,
        onClick = { ui.goApps("Tümü") }
    ) { focused ->
        Column(
            Modifier.fillMaxSize().clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (focused) listOf(accent.copy(alpha = 1f), theme.hues.c)
                        else listOf(accent.copy(alpha = .94f), deep.copy(alpha = .96f))
                    )
                )
                .border(
                    if (focused) 2.dp else 1.2.dp,
                    if (focused) Color.White else accent.copy(alpha = .9f),
                    shape
                )
                .padding(vertical = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Rounded.Apps,
                contentDescription = "Tüm uygulamalar",
                tint = if (theme.light && !focused) homeInk(theme) else Color.White,
                modifier = Modifier.size(iconSize.coerceIn(18.dp, 22.dp))
            )
            Text(
                "TÜMÜ",
                color = if (theme.light && !focused) homeInk(theme) else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DockAllAppsButton(onLongClick: () -> Unit, onClick: () -> Unit) {
    val theme = LocalTheme.current
    FocusBox(Modifier.width(58.dp).height(36.dp), RoundedCornerShape(11.dp),
        onLongClick = onLongClick, onClick = onClick) { focused ->
        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
            .background(hayalSurfaceBrush(theme,focused))
            .border(if (focused) 1.5.dp else 1.dp, if (focused) Color.White else theme.hues.a.copy(alpha = .55f), RoundedCornerShape(11.dp))
            .padding(horizontal = 5.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Apps, null, tint = homeInk(theme), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text("Tümü", color = homeInk(theme), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DockBar(ui: UiCtx, modifier: Modifier = Modifier, size: Dp = 38.dp, angledTiles: Boolean = false) {
    if (LocalHideDock.current) return
    val t = LocalTheme.current
    val glassTheme = t.id == "glass-label"
    val oceanTheme = false
    val themedGlass = glassTheme || oceanTheme
    val g = LocalGlass.current
    val context = LocalContext.current
    val advanced = remember(context) { AdvancedPrefs.get(context) }
    val dockPrefs = remember(context) { context.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE) }
    val dockPalette = listOf(Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF), Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4), Color(0xFFFFB86B), Color(0xFFE6EDF7))
    var showDockAppearance by remember { mutableStateOf(false) }
    var dockAppearanceRevision by remember { mutableIntStateOf(0) }
    val appearanceRevision = dockAppearanceRevision
    val iconShapeKind = if (angledTiles) 2 else dockPrefs.getInt("iconShape", if (t.isParchmentTheme()) 1 else 0).coerceIn(0, 4)
    val showIconRing = if (themedGlass) false else dockPrefs.getBoolean("showIconRing", true)
    val dockItems = selectDockApps(ui, dockPrefs.getString("source", "smart") ?: "smart", dockPrefs.getInt("maxItems", if (angledTiles) 7 else 9))
    val iconScale = dockPrefs.getFloat("iconScale", 1f).coerceIn(.65f, 2f)
    val dockWidthScale = if (t.isSignatureTheme()) 1f else dockPrefs.getFloat("dockWidthScale", 1f).coerceIn(.7f, 1.3f)
    val dockHeightScale = dockPrefs.getFloat("dockHeightScale", 1f).coerceIn(.7f, 1.3f)
    val customLabelColorIndex = dockPrefs.getInt("customLabelColor", -1)
    val customTileColorIndex = dockPrefs.getInt("customTileColor", -1)
    val dockLabelSize = (7 + dockPrefs.getInt("labelSize", 4).coerceIn(0, 6)).sp
    val dockLabelColor = if (customLabelColorIndex in dockPalette.indices) dockPalette[customLabelColorIndex] else if (t.isArtReferenceTheme() || t.isSignatureTheme()) homeInk(t) else null
    val dockTileColor = if (customTileColorIndex in dockPalette.indices) dockPalette[customTileColorIndex] else null
    val itemGap = if (angledTiles) 0.dp else dockPrefs.getInt("itemGap", 4).coerceIn(0, 16).dp
    val showLabels = dockPrefs.getBoolean("showLabels", true)
    val backgroundAlpha = dockPrefs.getFloat("backgroundAlpha", .72f).coerceIn(0f, 1f)
    val visualStyle = dockPrefs.getInt("visualStyle", 0).coerceIn(0, 10)
    val macStyle = visualStyle == 4 || visualStyle == 5
    val showAllButton = dockPrefs.getBoolean("showAllButton", true)
    val showBorder = dockPrefs.getBoolean("showBorder", true)
    val focusScaleFactor = dockPrefs.getFloat("focusScale", 1.10f).coerceIn(1f, 1.3f)
    val roundness = dockPrefs.getInt("roundness", -1).coerceIn(-1, 44)
    val dockPadding = dockPrefs.getInt("dockPadding", -1).coerceIn(-1, 32)
    val dockRows = advanced.dockRowsFor(t.id)
    val shape = if (angledTiles && themedGlass) RoundedCornerShape(22.dp) else if (oceanTheme) RoundedCornerShape(26.dp) else if (angledTiles) androidx.compose.foundation.shape.CutCornerShape(12.dp) else if (roundness >= 0) RoundedCornerShape(roundness.dp) else when (visualStyle) {
        1 -> RoundedCornerShape(28.dp)
        2 -> RoundedCornerShape(18.dp)
        3 -> RoundedCornerShape(8.dp)
        4, 5 -> RoundedCornerShape(30.dp)
        6 -> RoundedCornerShape(8.dp)
        7 -> RoundedCornerShape(22.dp)
        8 -> RoundedCornerShape(26.dp)
        9 -> RoundedCornerShape(12.dp)
        10 -> RoundedCornerShape(6.dp)
        else -> when (t.dockStyle) {
            0, 2 -> RoundedCornerShape(40.dp)
            3 -> androidx.compose.foundation.shape.CutCornerShape(16.dp)
            else -> RoundedCornerShape(14.dp)
        }
    }
    val fill = t.panelFill.copy(alpha = (t.panelFill.alpha * g * backgroundAlpha).coerceIn(0f, 0.97f))
    val customBorderIndex = dockPrefs.getInt("customBorderColor", -1)
    val borderBrush = if (customBorderIndex in dockPalette.indices) Brush.horizontalGradient(listOf(dockPalette[customBorderIndex], dockPalette[customBorderIndex].copy(alpha = .55f))) else if (themedGlass) Brush.horizontalGradient(listOf(t.hues.a, t.hues.b, t.hues.c, t.hues.a)) else if (angledTiles) Brush.horizontalGradient(listOf(themeColor(Color(0xFFFFD45A), LocalTheme.current), themeColor(Color(0xFF8D681A), LocalTheme.current), themeColor(Color(0xFFFFD45A), LocalTheme.current))) else when (visualStyle) {
        1 -> Brush.verticalGradient(listOf(Color.White.copy(alpha = .55f), t.border1.copy(alpha = .35f)))
        2 -> Brush.horizontalGradient(listOf(t.hues.a, t.hues.b, t.hues.c))
        4 -> Brush.verticalGradient(listOf(themeColor(Color(0xDDF7FAFF), LocalTheme.current), themeColor(Color(0x88AAB8CC), LocalTheme.current)))
        5 -> Brush.horizontalGradient(listOf(themeColor(Color(0xFF66E6C2), LocalTheme.current), themeColor(Color(0xFF6B8DFF), LocalTheme.current), themeColor(Color(0xFFB67BFF), LocalTheme.current)))
        6 -> Brush.horizontalGradient(listOf(themeColor(Color(0xAA0A101A), LocalTheme.current), themeColor(Color(0xDD26364D), LocalTheme.current)))
        7 -> Brush.horizontalGradient(listOf(t.hues.a.copy(alpha = .8f), t.hues.b.copy(alpha = .65f)))
        8 -> Brush.horizontalGradient(listOf(themeColor(Color(0xFF00D1FF), LocalTheme.current), themeColor(Color(0xFF7B61FF), LocalTheme.current), themeColor(Color(0xFFFF4D9D), LocalTheme.current)))
        9 -> Brush.verticalGradient(listOf(themeColor(Color(0xFF18243B), LocalTheme.current), themeColor(Color(0xFF080D18), LocalTheme.current)))
        10 -> Brush.horizontalGradient(listOf(themeColor(Color(0xFFB7C6D8), LocalTheme.current), themeColor(Color(0xFF64748B), LocalTheme.current)))
        else -> Brush.horizontalGradient(listOf(t.border1, t.border2))
    }
    val customBackgroundIndex = dockPrefs.getInt("customBackgroundColor", -1)
    val dockBackground = if (customBackgroundIndex in dockPalette.indices) Brush.verticalGradient(listOf(dockPalette[customBackgroundIndex].copy(alpha = backgroundAlpha), dockPalette[customBackgroundIndex].copy(alpha = backgroundAlpha * .72f))) else if (t.isArtReferenceTheme() || t.isSignatureTheme()) hayalSurfaceBrush(t) else if (themedGlass) Brush.linearGradient(listOf(t.hues.a.copy(alpha = .22f), Color(0xF51B2939), t.hues.b.copy(alpha = .19f), Color(0xF50A1422), t.hues.c.copy(alpha = .13f))) else if (angledTiles) Brush.verticalGradient(listOf(themeColor(Color(0xEE15110A), LocalTheme.current), themeColor(Color(0xF5070708), LocalTheme.current))) else when (visualStyle) {
        2 -> Brush.horizontalGradient(listOf(t.hues.a.copy(alpha = backgroundAlpha * .28f), t.hues.b.copy(alpha = backgroundAlpha * .38f), t.hues.c.copy(alpha = backgroundAlpha * .28f)))
        4 -> Brush.verticalGradient(listOf(themeColor(Color(0xDDE9EDF5), LocalTheme.current).copy(alpha = backgroundAlpha), themeColor(Color(0xB8AAB6C9), LocalTheme.current).copy(alpha = backgroundAlpha)))
        5 -> Brush.linearGradient(listOf(themeColor(Color(0xDD173B38), LocalTheme.current).copy(alpha = backgroundAlpha), themeColor(Color(0xDD1B2C59), LocalTheme.current).copy(alpha = backgroundAlpha), themeColor(Color(0xDD40265C), LocalTheme.current).copy(alpha = backgroundAlpha)))
        6 -> Brush.verticalGradient(listOf(themeColor(Color(0xEE0A101A), LocalTheme.current).copy(alpha = backgroundAlpha), themeColor(Color(0xEE26364D), LocalTheme.current).copy(alpha = backgroundAlpha)))
        7 -> Brush.horizontalGradient(listOf(t.hues.a.copy(alpha = backgroundAlpha * .24f), t.hues.b.copy(alpha = backgroundAlpha * .28f)))
        3 -> Brush.verticalGradient(listOf(fill.copy(alpha = fill.alpha * .35f), fill.copy(alpha = fill.alpha * .35f)))
        8 -> Brush.linearGradient(listOf(themeColor(Color(0x3323CFFF), LocalTheme.current), themeColor(Color(0x443D2BFF), LocalTheme.current), themeColor(Color(0x33FF4D9D), LocalTheme.current)))
        9 -> Brush.verticalGradient(listOf(themeColor(Color(0xEE101827), LocalTheme.current), themeColor(Color(0xEE050914), LocalTheme.current)))
        10 -> Brush.verticalGradient(listOf(themeColor(Color(0xDDE6EDF5), LocalTheme.current), themeColor(Color(0xAAC5D0DF), LocalTheme.current)))
        else -> Brush.verticalGradient(listOf(fill, fill))
    }
    BoxWithConstraints(
        modifier = (if (angledTiles && !themedGlass && customBackgroundIndex !in dockPalette.indices) modifier else modifier.clip(shape).background(dockBackground)
            .then(if (showBorder && backgroundAlpha > 0f && visualStyle != 3 && (themedGlass || !angledTiles || customBorderIndex in dockPalette.indices) && dockPrefs.getInt("borderWidth", 2) > 0) Modifier.border((dockPrefs.getInt("borderWidth", 2).coerceIn(0, 4) * .5f).dp, if (customBorderIndex in dockPalette.indices) borderBrush else if (themedGlass) Brush.horizontalGradient(listOf(t.hues.a, t.hues.b, t.hues.c, t.hues.a)) else borderBrush, shape) else Modifier))
            .padding(
                horizontal = if (angledTiles) 2.dp else if (dockPadding >= 0) dockPadding.dp else if (macStyle) 14.dp else 10.dp,
                vertical = if (angledTiles) 1.dp else if (dockPadding >= 0) (dockPadding / 2).dp else if (macStyle) 7.dp else 4.dp
            ).graphicsLayer { scaleX = dockWidthScale; scaleY = dockHeightScale }
    ) {
        val uniqueDockItems = dockItems.distinctBy { it.pkg }
        val iconBudget = ((maxHeight - (dockRows-1).coerceAtLeast(0).dp) / dockRows.coerceAtLeast(1) - if(showLabels) 30.dp else 8.dp).coerceAtLeast(18.dp)
        val dockIconSize=(size*iconScale).coerceIn(20.dp,52.dp).coerceAtMost(iconBudget)
        val tilesPerRow = if (dockRows == 1) uniqueDockItems.size else
            (uniqueDockItems.size + dockRows.coerceIn(2, 3) - 1) / dockRows.coerceIn(2, 3)
        val overlapRatio = .18f
        val availableTileWidth = maxWidth - (if (showAllButton) 62.dp else 0.dp) - 2.dp
        val referenceTileWidth = if (tilesPerRow <= 0) 72.dp else
            (availableTileWidth / (tilesPerRow - overlapRatio * (tilesPerRow - 1).coerceAtLeast(0))).coerceIn(48.dp, 140.dp)
        val angledItemGap = if (angledTiles) -(referenceTileWidth * overlapRatio) else itemGap
        // Fit every visible app across the actual row; overflow remains horizontally scrollable.
        fun fullDockTileWidth(count: Int, hasAll: Boolean): Dp? {
            if (!t.isSignatureTheme() || angledTiles || count <= 0) return null
            val rowWidth = maxWidth - (if (hasAll) 60.dp else 0.dp)
            return ((rowWidth - itemGap * (count - 1)) / count).coerceAtLeast(82.dp)
        }
        if (dockRows == 1) {
            val dockListState = rememberHayalLazyListState("dock_row", itemCount = uniqueDockItems.size)
            androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "dock") {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (dockItems.isEmpty()) {
                        DockAllAppsButton(onLongClick = { showDockAppearance = true }) { ui.goApps("Tümü") }
                    } else {
                        LazyRow(state = dockListState, modifier = Modifier.weight(1f).focusGroup(), horizontalArrangement = Arrangement.spacedBy(angledItemGap), verticalAlignment = Alignment.CenterVertically) {
                            itemsIndexed(uniqueDockItems, key = { _, app -> app.pkg }) { index, app -> if (angledTiles) ReferenceDockTile(app, ui, referenceTileWidth, (size * iconScale).coerceIn(26.dp, 38.dp), showLabels, focusScaleFactor, index, onLongClick = { ui.sheet(app) }) else AppTile(app, ui, dockIconSize, label = showLabels, focusScaleFactor = focusScaleFactor, shapeKind = iconShapeKind, showIconRing = showIconRing, labelSize = dockLabelSize, labelColorOverride = dockLabelColor, tileAccentOverride = dockTileColor, dockTileWidth = fullDockTileWidth(uniqueDockItems.size, showAllButton), onLongClick = { ui.sheet(app) }) }
                        }
                        if (showAllButton) {
                            if (angledTiles) ReferenceDockAllTile(ui, referenceTileWidth, size, onLongClick = { showDockAppearance = true })
                            else DockAllAppsButton(onLongClick = { showDockAppearance = true }) { ui.goApps("Tümü") }
                        }
                    }
                }
            }
        } else {
            val rows = dockRows.coerceIn(2, 3)
            val perRow = (uniqueDockItems.size + rows - 1) / rows
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(rows) { rowIndex ->
                    val rowItems = uniqueDockItems.drop(rowIndex * perRow).take(perRow)
                    Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        LazyRow(
                            Modifier.weight(1f).fillMaxWidth().focusGroup(),
                            horizontalArrangement = Arrangement.spacedBy(angledItemGap),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(rowItems, key = { _, app -> app.pkg }) { index, app ->
                                if (angledTiles) ReferenceDockTile(app, ui, referenceTileWidth, (size * iconScale).coerceIn(24.dp, 34.dp), showLabels, focusScaleFactor, rowIndex * perRow + index, onLongClick = { ui.sheet(app) }) else AppTile(app, ui, dockIconSize, label = showLabels, focusScaleFactor = focusScaleFactor, shapeKind = iconShapeKind, showIconRing = showIconRing, labelSize = dockLabelSize, labelColorOverride = dockLabelColor, tileAccentOverride = dockTileColor, dockTileWidth = fullDockTileWidth(rowItems.size, rowIndex == rows - 1 && showAllButton), onLongClick = { ui.sheet(app) })
                            }
                        }
                        if (rowIndex == rows - 1 && showAllButton) {
                            if (angledTiles) ReferenceDockAllTile(ui, referenceTileWidth, size, onLongClick = { showDockAppearance = true })
                            else DockAllAppsButton(onLongClick = { showDockAppearance = true }) { ui.goApps("Tümü") }
                        }
                    }
                }
            }
        }
    }
    if (showDockAppearance) DockAppearanceDialog(onDismiss = { showDockAppearance = false }, onChanged = { dockAppearanceRevision++ })
}

/** Dikey dock (Midnight Ocean). */
@Composable
fun DockRail(ui: UiCtx, modifier: Modifier = Modifier, size: Dp = 38.dp) {
    if (LocalHideDock.current) return
    val t = LocalTheme.current
    val g = LocalGlass.current
    val context = LocalContext.current
    val dockPrefs = remember(context) { context.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE) }
    var showDockAppearance by remember { mutableStateOf(false) }
    var dockAppearanceRevision by remember { mutableIntStateOf(0) }
    val appearanceRevision = dockAppearanceRevision
    val dockPalette = listOf(Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF), Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4), Color(0xFFFFB86B), Color(0xFFE6EDF7))
    val iconShapeKind = dockPrefs.getInt("iconShape", 0).coerceIn(0, 4)
    val showIconRing = dockPrefs.getBoolean("showIconRing", true)
    val dockItems = selectDockApps(ui, dockPrefs.getString("source", "smart") ?: "smart", dockPrefs.getInt("maxItems", 9))
    val iconScale = dockPrefs.getFloat("iconScale", 1f).coerceIn(.65f, 1.5f)
    val customLabelColorIndex = dockPrefs.getInt("customLabelColor", -1)
    val customTileColorIndex = dockPrefs.getInt("customTileColor", -1)
    val dockLabelSize = (7 + dockPrefs.getInt("labelSize", 4).coerceIn(0, 6)).sp
    val dockLabelColor = if (customLabelColorIndex in dockPalette.indices) dockPalette[customLabelColorIndex] else null
    val dockTileColor = if (customTileColorIndex in dockPalette.indices) dockPalette[customTileColorIndex] else null
    val itemGap = dockPrefs.getInt("itemGap", 4).coerceIn(0, 16).dp
    val showLabels = dockPrefs.getBoolean("showLabels", false)
    val backgroundAlpha = dockPrefs.getFloat("backgroundAlpha", .72f).coerceIn(0f, 1f)
    val visualStyle = dockPrefs.getInt("visualStyle", 0).coerceIn(0, 10)
    val customBorderIndex = dockPrefs.getInt("customBorderColor", -1)
    val showAllButton = dockPrefs.getBoolean("showAllButton", true)
    val showBrandMark = dockPrefs.getBoolean("showBrandMark", true)
    val showBorder = dockPrefs.getBoolean("showBorder", true)
    val focusScaleFactor = dockPrefs.getFloat("focusScale", 1.10f).coerceIn(1f, 1.3f)
    val roundness = dockPrefs.getInt("roundness", -1).coerceIn(-1, 44)
    val railPadding = dockPrefs.getInt("railPadding", 6).coerceIn(0, 20)
    val shape = if (roundness >= 0) RoundedCornerShape(roundness.dp) else when (visualStyle) {
        1 -> RoundedCornerShape(28.dp)
        2 -> RoundedCornerShape(18.dp)
        3 -> RoundedCornerShape(8.dp)
        4, 8 -> RoundedCornerShape(30.dp)
        9 -> RoundedCornerShape(12.dp)
        10 -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(30.dp)
    }
    val railBackground = if (dockPrefs.getInt("customBackgroundColor", -1) in dockPalette.indices) Brush.verticalGradient(listOf(dockPalette[dockPrefs.getInt("customBackgroundColor", -1)].copy(alpha = backgroundAlpha), dockPalette[dockPrefs.getInt("customBackgroundColor", -1)].copy(alpha = backgroundAlpha * .72f))) else when (visualStyle) {
        2 -> Brush.verticalGradient(listOf(t.hues.a.copy(alpha = backgroundAlpha * .3f), t.hues.b.copy(alpha = backgroundAlpha * .4f), t.hues.c.copy(alpha = backgroundAlpha * .3f)))
        4 -> Brush.verticalGradient(listOf(themeColor(Color(0xDDE9EDF5), LocalTheme.current).copy(alpha = backgroundAlpha), themeColor(Color(0xB8AAB6C9), LocalTheme.current).copy(alpha = backgroundAlpha)))
        8 -> Brush.verticalGradient(listOf(themeColor(Color(0x3323CFFF), LocalTheme.current), themeColor(Color(0x443D2BFF), LocalTheme.current), themeColor(Color(0x33FF4D9D), LocalTheme.current)))
        9 -> Brush.verticalGradient(listOf(themeColor(Color(0xEE101827), LocalTheme.current), themeColor(Color(0xEE050914), LocalTheme.current)))
        10 -> Brush.verticalGradient(listOf(themeColor(Color(0xDDE6EDF5), LocalTheme.current), themeColor(Color(0xAAC5D0DF), LocalTheme.current)))
        3 -> Brush.verticalGradient(listOf(t.panelFill.copy(alpha = backgroundAlpha * .25f), t.panelFill.copy(alpha = backgroundAlpha * .25f)))
        else -> Brush.verticalGradient(listOf(t.panelFill.copy(alpha = (t.panelFill.alpha * g * backgroundAlpha).coerceIn(0f, 0.97f)), t.panelFill.copy(alpha = (t.panelFill.alpha * g * backgroundAlpha).coerceIn(0f, 0.97f))))
    }
    Column(
        modifier.clip(shape).background(railBackground)
            .then(if (showBorder && backgroundAlpha > 0f && visualStyle != 3 && dockPrefs.getInt("borderWidth", 2) > 0) Modifier.border((dockPrefs.getInt("borderWidth", 2).coerceIn(0, 4) * .5f).dp, if (customBorderIndex in dockPalette.indices) Brush.verticalGradient(listOf(dockPalette[customBorderIndex], dockPalette[customBorderIndex].copy(alpha = .55f))) else Brush.verticalGradient(listOf(t.border1, t.border2)), shape) else Modifier)
            .padding(vertical = railPadding.dp, horizontal = (railPadding / 2).dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showBrandMark) HLogo(34.dp)
        if (dockItems.isEmpty()) {
            FocusBox(Modifier.size(42.dp), CircleShape, onLongClick = { showDockAppearance = true }, onClick = { ui.goApps("Tümü") }) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, null, tint = if (focused) t.hues.a else Ink.text, modifier = Modifier.size(21.dp))
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f).focusGroup(), verticalArrangement = Arrangement.spacedBy(itemGap), horizontalAlignment = Alignment.CenterHorizontally) {
                items(dockItems.distinctBy { it.pkg }, key = { it.pkg }) { app -> AppTile(app, ui, (size * iconScale).coerceIn(30.dp, 92.dp), label = showLabels, focusScaleFactor = focusScaleFactor, shapeKind = iconShapeKind, showIconRing = showIconRing, labelSize = dockLabelSize, labelColorOverride = dockLabelColor, tileAccentOverride = dockTileColor, onLongClick = { ui.sheet(app) }) }
            }
        }
        if (showAllButton) FocusBox(Modifier.size(40.dp), CircleShape,
            onLongClick = { showDockAppearance = true }, onClick = { ui.goApps("Tümü") }) { f ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Apps, null, tint = if (f) t.hues.a else Ink.text, modifier = Modifier.size(20.dp)) }
        }
    }
    if (showDockAppearance) DockAppearanceDialog(onDismiss = { showDockAppearance = false }, onChanged = { dockAppearanceRevision++ })
}

@Composable
fun BrandMark(logo: Dp = 34.dp) {
    val t = LocalTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        HLogo(logo)
        Spacer(Modifier.width(6.dp))
        Column {
            Text("HAYALOS", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text(t.title, color = t.hues.a, fontSize = 6.sp, letterSpacing = 1.5.sp)
        }
    }
}

// ───────────────────────── Ekstra widget'lar ─────────────────────────
@Composable
fun AnalogClockPanel(modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    val style = ClockAppearancePrefs.style.intValue.coerceIn(0, 49)
    val now = rememberNow(1000)
    val accent = when (style) {
        11, 15 -> themeColor(Color(0xFFFFD479), LocalTheme.current)
        13, 19 -> themeColor(Color(0xFF62D9FF), LocalTheme.current)
        16 -> themeColor(Color(0xFF79E0B0), LocalTheme.current)
        18 -> Color.White
        else -> h.a
    }
    Panel(modifier, "Analog saat") {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) {
                val r = size.minDimension * 0.46f
                val c = Offset(size.width / 2f, size.height / 2f)
                val stroke = (size.minDimension * if (style == 17) 0.035f else 0.018f).coerceAtLeast(1.dp.toPx())
                drawCircle(accent.copy(alpha = 0.12f), r, c)
                drawCircle(accent, r, c, style = Stroke(stroke))
                if (style == 14 || style == 17) drawCircle(accent.copy(alpha = 0.45f), r * 0.84f, c, style = Stroke(stroke * 0.65f))
                for (i in 0 until 60) {
                    val a = Math.toRadians(i * 6.0 - 90.0)
                    val major = i % 5 == 0
                    val inner = r * if (major) 0.78f else 0.89f
                    val outer = r * 0.94f
                    val p1 = Offset(c.x + inner * Math.cos(a).toFloat(), c.y + inner * Math.sin(a).toFloat())
                    val p2 = Offset(c.x + outer * Math.cos(a).toFloat(), c.y + outer * Math.sin(a).toFloat())
                    if (style == 11 && major) drawCircle(accent, stroke * 1.25f, p2)
                    else drawLine(if (major) accent else accent.copy(alpha = 0.45f), p1, p2, if (major) stroke * 1.5f else stroke * 0.65f, StrokeCap.Round)
                }
                val cal = Calendar.getInstance().apply { timeInMillis = now }
                fun hand(degrees: Float, length: Float, width: Float, color: Color) {
                    val a = Math.toRadians(degrees.toDouble() - 90.0)
                    drawLine(color, c, Offset(c.x + r * length * Math.cos(a).toFloat(), c.y + r * length * Math.sin(a).toFloat()), width, StrokeCap.Round)
                }
                hand((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30f, 0.48f, stroke * 2.7f, Ink.text)
                hand(cal.get(Calendar.MINUTE) * 6f, 0.72f, stroke * 1.65f, Ink.text)
                if (style != 12 && style != 18) hand(cal.get(Calendar.SECOND) * 6f, 0.82f, stroke * 0.7f, accent)
                drawCircle(accent, stroke * 2.1f, c)
            }
        }
    }
}

@Composable
fun CalendarPanel(modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    var monthOffset by remember { mutableStateOf(0) }
    val today = Calendar.getInstance()
    val month = (today.clone() as Calendar).apply {
        add(Calendar.MONTH, monthOffset)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstWeekday = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val monthDays = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val title = SimpleDateFormat("MMMM yyyy", trLocale).format(month.time)
        .replaceFirstChar { it.uppercase(trLocale) }
    Panel(modifier, "Takvim", pad = 8.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FocusBox(Modifier.size(width = 34.dp, height = 30.dp), CircleShape, onClick = { monthOffset-- }) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("‹", color = if (focused) h.a else Ink.text, fontSize = 22.sp)
                }
            }
            Text(title, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            FocusBox(Modifier.size(width = 34.dp, height = 30.dp), CircleShape, onClick = { monthOffset++ }) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("›", color = if (focused) h.a else Ink.text, fontSize = 22.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pa").forEach {
                Text(it, color = Ink.muted, fontSize = 7.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (day in 0 until 7) {
                    val cell = week * 7 + day
                    val number = cell - firstWeekday + 1
                    val inMonth = number in 1..monthDays
                    val isToday = monthOffset == 0 && inMonth && number == today.get(Calendar.DAY_OF_MONTH)
                    val shownNumber = when {
                        number < 1 -> {
                            val previous = (month.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                            previous.getActualMaximum(Calendar.DAY_OF_MONTH) + number
                        }
                        number > monthDays -> number - monthDays
                        else -> number
                    }
                    Box(
                        Modifier.weight(1f).padding(1.dp).height(19.dp).clip(CircleShape)
                            .background(if (isToday) h.a else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(shownNumber.toString(),
                            color = if (isToday) themeColor(Color(0xFF050609), LocalTheme.current) else if (inMonth) Ink.text else Ink.muted.copy(alpha = 0.42f),
                            fontSize = 8.sp, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        Text("Bugün: " + SimpleDateFormat("d MMMM", trLocale).format(today.time), color = Ink.muted, fontSize = 8.sp)
    }
}
@Composable
fun WorldClockPanel(modifier: Modifier = Modifier, fullDetail: Boolean = false) {
    val h = LocalTheme.current.hues
    val now = rememberNow(1_000)
    val zones = listOf(
        "İstanbul" to "Europe/Istanbul",
        "Londra" to "Europe/London",
        "New York" to "America/New_York",
        "Tokyo" to "Asia/Tokyo",
        "Dubai" to "Asia/Dubai"
    )
    val instant = java.time.Instant.ofEpochMilli(now)
    val localDay = instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    Panel(modifier, "Dünya saati", pad = 9.dp) {
        zones.forEach { (city, zoneId) ->
            val zone = java.util.TimeZone.getTimeZone(zoneId)
            val cityCalendar = Calendar.getInstance(zone).apply { timeInMillis = now }
            val clock = SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = zone }
            val date = SimpleDateFormat("EEE, d MMM", trLocale).apply { timeZone = zone }
            val cityDay = instant.atZone(java.time.ZoneId.of(zoneId)).toLocalDate()
            val dayDelta = java.time.temporal.ChronoUnit.DAYS.between(localDay, cityDay).toInt()
            val dayLabel = when (dayDelta) {
                -1 -> "Dün"
                0 -> "Bugün"
                1 -> "Yarın"
                else -> if (dayDelta < 0) "${-dayDelta} gün önce" else "${dayDelta} gün sonra"
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(city, color = Ink.text, fontSize = if (fullDetail) 16.sp else 9.sp, fontWeight = FontWeight.SemiBold)
                    Text("${date.format(cityCalendar.time)} · $dayLabel", color = Ink.muted, fontSize = if (fullDetail) 12.sp else 7.sp)
                }
                Text(clock.format(Date(now)), color = if (zoneId == "Europe/Istanbul") h.a else Ink.text, fontSize = if (fullDetail) 21.sp else 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
@Composable
fun NotesPanel(ui: UiCtx, modifier: Modifier = Modifier, fullDetail: Boolean = false) {
    Panel(modifier, "Kişisel not", "Düzenle", { ui.editNote() }) {
        val note = ui.cfg.note.value.trim()
        if (note.isBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Henüz not eklenmedi", color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("Kısa notlarını ve hatırlatmalarını burada sakla.", color = Ink.muted, fontSize = 9.sp)
                GlassButton("Not yaz", Icons.Rounded.Edit, Modifier.fillMaxWidth()) { ui.editNote() }
            }
        } else {
            if (fullDetail) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberHayalScrollState("widget_notes_detail"))) {
                    Text(note, color = homeInk(LocalTheme.current), fontSize = 16.sp, lineHeight = 23.sp)
                }
            } else Text(note, color = Ink.text, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${note.length} karakter", color = Ink.muted, fontSize = 7.sp, modifier = Modifier.weight(1f))
                GlassButton("Düzenle", Icons.Rounded.Edit) { ui.editNote() }
            }
        }
    }
}
@Composable
fun TimerPanel(ui: UiCtx, modifier: Modifier = Modifier, fullDetail: Boolean = false) {
    val h = LocalTheme.current.hues
    val now = rememberNow(1_000L)
    val end = ui.live.timerEnd
    Panel(modifier, "Zamanlayıcı") {
        if (end > 0L) {
            val seconds = ((end - now + 999L) / 1_000L).coerceAtLeast(0L)
            val display = if (seconds >= 3_600L) {
                "%02d:%02d:%02d".format(seconds / 3_600L, (seconds % 3_600L) / 60L, seconds % 60L)
            } else "%02d:%02d".format(seconds / 60L, seconds % 60L)
            Text(display, color = h.a, fontSize = if (fullDetail) 48.sp else 25.sp, fontWeight = FontWeight.Bold)
            Text("Kalan süre", color = Ink.muted, fontSize = 8.sp)
            GlassButton("Zamanlayıcıyı durdur", Icons.Rounded.Stop) { ui.live.timerEnd = 0L }
        } else {
            Text("Hızlı zamanlayıcı başlat", color = Ink.muted, fontSize = if (fullDetail) 14.sp else 8.sp)
            if (fullDetail) {
                var customMinutes by remember { mutableIntStateOf(10) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassButton("−", Icons.Rounded.Timer) { customMinutes = (customMinutes - 1).coerceAtLeast(1) }
                    Text("$customMinutes dk", color = homeInk(LocalTheme.current), fontSize = 18.sp)
                    GlassButton("+", Icons.Rounded.Timer) { customMinutes = (customMinutes + 1).coerceAtMost(720) }
                    GlassButton("Başlat", Icons.Rounded.Timer) { ui.live.timerEnd = System.currentTimeMillis() + customMinutes * 60_000L }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(listOf(1, 3, 5, 10), listOf(15, 30, 45, 60)).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { minutes ->
                            GlassButton(if (minutes == 60) "1 saat" else minutes.toString() + " dk", Icons.Rounded.Timer, Modifier.weight(1f)) {
                                ui.live.timerEnd = System.currentTimeMillis() + minutes * 60_000L
                            }
                        }
                    }
                }
            }
        }
    }
}



@Composable
private fun DockAppearanceDialog(onDismiss: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_dock_appearance", Context.MODE_PRIVATE) }
    var revision by remember { mutableIntStateOf(0) }
    var dockGroup by remember{mutableIntStateOf(0)}
    val colors = listOf(Color(0xFFFFD36F), Color(0xFF75D8FF), Color(0xFFC5A2FF), Color(0xFF72DDAA), Color(0xFFFF9288), Color(0xFFFF6EAA), Color(0xFF8FA8FF), Color(0xFF65D6C4), Color(0xFFFFB86B), Color(0xFFE6EDF7))
    fun setInt(key: String, value: Int) { prefs.edit().putInt(key, value).apply(); revision++; onChanged() }
    fun setFloat(key: String, value: Float) { prefs.edit().putFloat(key, value).apply(); revision++; onChanged() }
    fun setBool(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply(); revision++; onChanged() }
    val colorNames = listOf("Altın", "Buz mavisi", "Lavanta", "Zümrüt", "Mercan", "Pembe", "Mavi", "Turkuaz", "Turuncu", "Gümüş")
    @Composable fun palettePicker(title: String, key: String) {
        val selected = prefs.getInt(key, -1)
        Text("$title • Seçili: ${if (selected < 0) "Tema rengi" else colorNames[selected.coerceIn(0, colors.lastIndex)]}", color = Color(0xFFB8C7D9), fontSize = 10.sp)
        colors.chunked(5).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEachIndexed { columnIndex, color ->
                    val index = rowIndex * 5 + columnIndex
                    FocusBox(Modifier.weight(1f).height(34.dp), RoundedCornerShape(8.dp), selected = selected == index, onClick = { setInt(key, index) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(Modifier.size(13.dp).clip(CircleShape).background(color))
                            Text(colorNames[index], color = Color.White, fontSize = 10.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
        FocusBox(Modifier.fillMaxWidth().height(28.dp), RoundedCornerShape(7.dp), selected = selected < 0, onClick = { setInt(key, -1) }) {
            Text("Tema rengini kullan", color = Color.White, fontSize = 9.sp)
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HayalDialogFocusGuard("dock_appearance_dialog")
        CompositionLocalProvider(LocalFocusSection provides "dock_appearance_dialog") {
        Column(Modifier.fillMaxWidth(.94f).widthIn(max = 650.dp).heightIn(max = 660.dp).verticalScroll(rememberHayalScrollState("dock_appearance_group_$dockGroup")).clip(RoundedCornerShape(18.dp)).background(Color(0xF0141D2C)).border(1.dp, Color(0x6675CFFF), RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dock görünüm ayarları",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
            listOf("Hazır tasarım","Boyut / köşeler","Renkler","İkon / yazı","İçerik").withIndex().toList().chunked(3).forEach{row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    row.forEach{(i,name)->FocusBox(Modifier.weight(1f).height(36.dp),RoundedCornerShape(7.dp),selected=dockGroup==i,onClick={dockGroup=i}){Text(name,color=Color.White,fontSize=11.sp)}}
                    repeat(3-row.size){Spacer(Modifier.weight(1f))}
                }
            }
            if(dockGroup==0){
            Text("HAZIR DOCK TASARIMLARI", color = Color(0xFF75D8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            listOf(
                "Aurora cam" to mapOf("visualStyle" to 5, "iconScale" to 1.15f, "itemGap" to 6, "roundness" to 26, "dockWidthScale" to 1f, "dockHeightScale" to 1.08f, "backgroundAlpha" to .72f, "labelSize" to 4),
                "Neon çerçeve" to mapOf("visualStyle" to 2, "iconScale" to 1.2f, "itemGap" to 4, "roundness" to 14, "dockWidthScale" to 1f, "dockHeightScale" to 1f, "backgroundAlpha" to .86f, "labelSize" to 4),
                "Minimal" to mapOf("visualStyle" to 3, "iconScale" to .9f, "itemGap" to 2, "roundness" to 8, "dockWidthScale" to .92f, "dockHeightScale" to .9f, "backgroundAlpha" to .3f, "labelSize" to 3),
                "Klasik tema" to mapOf("visualStyle" to 0, "iconScale" to 1f, "itemGap" to 4, "roundness" to 22, "dockWidthScale" to 1f, "dockHeightScale" to 1f, "backgroundAlpha" to .72f, "labelSize" to 4)
            ).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (name, values) ->
                        FocusBox(Modifier.weight(1f).height(48.dp), RoundedCornerShape(9.dp), onClick = {
                            values.forEach { (key, value) ->
                                when (value) {
                                    is Int -> setInt(key, value)
                                    is Float -> setFloat(key, value)
                                }
                            }
                        }) {
                            Column(Modifier.fillMaxWidth().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.fillMaxWidth(.75f).height(13.dp).clip(RoundedCornerShape(7.dp))
                                    .background(Brush.horizontalGradient(listOf(colors[(name.length + 1) % colors.size], colors[(name.length + 5) % colors.size]))))
                                Text(name, color = Color.White, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
            Text("Görünüm stili", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Tema", "Cam", "Neon", "Minimal", "macOS", "Aurora").forEachIndexed { i, label ->
                    FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp), selected = prefs.getInt("visualStyle", 0) == i, onClick = { setInt("visualStyle", i) }) { Text(label, color = Color.White, fontSize = 8.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Gece", "Kontur", "Prizma", "Gece Camı", "Titanyum").forEachIndexed { i, label ->
                    val value = i + 6
                    FocusBox(Modifier.weight(1f).height(32.dp), RoundedCornerShape(7.dp), selected = prefs.getInt("visualStyle", 0) == value, onClick = { setInt("visualStyle", value) }) { Text(label, color = Color.White, fontSize = 8.sp) }
                }
            }
            }
            if(dockGroup==1){
            Text("Simge boyutu: " + (prefs.getFloat("iconScale", 1f) * 100).toInt() + "%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setFloat("iconScale", (prefs.getFloat("iconScale", 1f) - .1f).coerceAtLeast(.65f)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setFloat("iconScale", (prefs.getFloat("iconScale", 1f) + .1f).coerceAtMost(2f)) }) { Text("+", color = Color.White) }
            }
            Text("Simge aralığı: " + prefs.getInt("itemGap", 4) + " dp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("itemGap", (prefs.getInt("itemGap", 4) - 2).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("itemGap", (prefs.getInt("itemGap", 4) + 2).coerceAtMost(16)) }) { Text("+", color = Color.White) }
            }
            Text("Köşe yuvarlaklığı: " + prefs.getInt("roundness", 22) + " dp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("roundness", (prefs.getInt("roundness", 22) - 4).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("roundness", (prefs.getInt("roundness", 22) + 4).coerceAtMost(44)) }) { Text("+", color = Color.White) }
            }

            Text("Dock genişliği: %100 (ekranla hizalı)", color = Color(0xFFB8C7D9))
            Text("Dock yüksekliği: " + (prefs.getFloat("dockHeightScale", 1f) * 100).toInt() + "%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setFloat("dockHeightScale", (prefs.getFloat("dockHeightScale", 1f) - .05f).coerceAtLeast(.7f)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setFloat("dockHeightScale", (prefs.getFloat("dockHeightScale", 1f) + .05f).coerceAtMost(1.3f)) }) { Text("+", color = Color.White) }
            }
            }
            if(dockGroup==3){
            Text("Uygulama adı yazı boyutu: " + (7 + prefs.getInt("labelSize", 4).coerceIn(0, 6)) + " sp", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("labelSize", (prefs.getInt("labelSize", 4) - 1).coerceAtLeast(0)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("labelSize", (prefs.getInt("labelSize", 4) + 1).coerceAtMost(6)) }) { Text("+", color = Color.White) }
            }
            }
            if(dockGroup==2){
            palettePicker("Dock arka plan rengi", "customBackgroundColor")
            palettePicker("Uygulama kartı vurgu rengi", "customTileColor")
            palettePicker("Uygulama adı yazı rengi", "customLabelColor")
            palettePicker("Dock çerçeve rengi", "customBorderColor")
            }
            if(dockGroup==3){
            Text("Simge biçimi",color=Color.White,fontSize=12.sp)
            listOf("Yuvarlak","Kare","Kesik köşe","Oval","Yumuşak kare").withIndex().toList().chunked(3).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){row.forEach{(i,label)->FocusBox(Modifier.weight(1f).height(35.dp),RoundedCornerShape(7.dp),selected=prefs.getInt("iconShape",0)==i,onClick={setInt("iconShape",i)}){Text(label,color=Color.White,fontSize=10.sp)}};repeat(3-row.size){Spacer(Modifier.weight(1f))}}}
            }
            if(dockGroup==4){
            listOf(Triple("Uygulama adları", "showLabels", true), Triple("Simge halkası", "showIconRing", true), Triple("Dock çerçevesi", "showBorder", true), Triple("Tümü düğmesi", "showAllButton", true), Triple("Dikey dock logosu", "showBrandMark", true)).forEach { item ->
                val enabled = prefs.getBoolean(item.second, item.third)
                FocusBox(Modifier.fillMaxWidth().height(34.dp), RoundedCornerShape(8.dp), selected = enabled, onClick = { setBool(item.second, !enabled) }) { Text(item.first + ": " + if (enabled) "AÇIK" else "KAPALI", color = Color.White, fontSize = 11.sp) }
            }
            }
            if(dockGroup==2){
            Text("Arka plan yoğunluğu: " + (prefs.getFloat("backgroundAlpha", .72f) * 100).toInt() + "%", color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0f, .2f, .4f, .6f, .8f, 1f).forEach { v -> FocusBox(Modifier.weight(1f).height(28.dp), RoundedCornerShape(7.dp), selected = kotlin.math.abs(prefs.getFloat("backgroundAlpha", .72f) - v) < .03f, onClick = { setFloat("backgroundAlpha", v) }) { Text((v * 100).toInt().toString(), color = Color.White, fontSize = 8.sp) } }
            }
            }
            if(dockGroup==4){
            Text("Uygulama sayısı: " + prefs.getInt("maxItems", 9), color = Color(0xFFB8C7D9))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("maxItems", (prefs.getInt("maxItems", 9) - 1).coerceAtLeast(4)) }) { Text("−", color = Color.White) }
                FocusBox(Modifier.weight(1f).height(30.dp), RoundedCornerShape(7.dp), onClick = { setInt("maxItems", (prefs.getInt("maxItems", 9) + 1).coerceAtMost(16)) }) { Text("+", color = Color.White) }
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FocusBox(Modifier.weight(1f).height(36.dp), RoundedCornerShape(8.dp), onClick = {
                    prefs.edit().clear().apply()
                    revision++
                    onChanged()
                }) { Text("VARSAYILANA DÖN", color = Color(0xFFB8C7D9), fontSize = 9.sp) }
                FocusBox(Modifier.weight(1f).height(36.dp), RoundedCornerShape(8.dp), onClick = onDismiss) {
                    Text("TAMAM", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Text(revision.toString(), color = Color.Transparent, fontSize = 1.sp)
        }
        }
    }
}
