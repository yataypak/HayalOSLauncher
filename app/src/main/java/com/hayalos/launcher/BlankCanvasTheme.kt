package com.hayalos.launcher

import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import android.webkit.WebView
import android.webkit.WebSettings
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import org.json.JSONArray
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject
import java.util.UUID

internal data class BlankCanvasItem(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val title: String,
    val action: String = "",
    val mediaUri: String = "",
    val x: Float = .40f,
    val y: Float = .38f,
    val w: Float = .22f,
    val h: Float = .15f,
    val color: Long = 0xFF17243A,
    val textColor: Long = 0xFFFFFFFF,
    val fontSize: Float = 15f,
    val opacity: Float = .88f,
    val corner: Float = 14f,
    val frameColor: Long = 0x558CB9E8,
    val frameWidth: Float = 1f,
    val shadow: Float = 0f,
    val htmlCode: String = "",
    val cssCode: String = "",
    val jsCode: String = "",
    val cardTitles: List<String> = listOf("Öne çıkan", "Yeni içerik", "Favoriler", "Keşfet")
)

internal object BlankCanvasStore {
    private const val PREFS = "hayalos_blank_canvas_v1"
    private const val ITEMS = "items"
    private const val BG = "background"
    private const val BG_URI = "background_uri"
    fun load(context: android.content.Context): List<BlankCanvasItem> = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, 0).getString(ITEMS, "[]"))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            BlankCanvasItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                type = o.optString("type", "text"), title = o.optString("title", "Öğe"),
                action = o.optString("action", ""), mediaUri = o.optString("mediaUri", ""),
                x = o.optDouble("x", .4).toFloat().coerceIn(0f, .94f),
                y = o.optDouble("y", .38).toFloat().coerceIn(0f, .90f),
                w = o.optDouble("w", .22).toFloat().coerceIn(.08f, .8f),
                h = o.optDouble("h", .15).toFloat().coerceIn(.06f, .6f),
                color = o.optLong("color", 0xFF17243A),
                textColor = o.optLong("textColor", 0xFFFFFFFF),
                fontSize = o.optDouble("fontSize", 15.0).toFloat().coerceIn(8f, 48f),
                opacity = o.optDouble("opacity", .88).toFloat().coerceIn(.15f, 1f),
                corner = o.optDouble("corner", 14.0).toFloat().coerceIn(0f, 36f),
                frameColor = o.optLong("frameColor", 0x558CB9E8),
                frameWidth = o.optDouble("frameWidth", 1.0).toFloat().coerceIn(0f, 6f),
                shadow = o.optDouble("shadow", 0.0).toFloat().coerceIn(0f, 24f),
                htmlCode = o.optString("htmlCode", "").take(24000),
                cssCode = o.optString("cssCode", "").take(24000),
                jsCode = o.optString("jsCode", "").take(24000),
                cardTitles = o.optJSONArray("cardTitles")?.let { cards -> (0 until cards.length()).map { cards.optString(it) }.filter { it.isNotBlank() }.take(8) }
                    ?.takeIf { it.isNotEmpty() } ?: listOf("Öne çıkan", "Yeni içerik", "Favoriler", "Keşfet")
            )
        }
    }.getOrDefault(emptyList())
    fun save(context: android.content.Context, items: List<BlankCanvasItem>) {
        val a = JSONArray()
        items.forEach { item ->
            val cardTitles = JSONArray().apply { item.cardTitles.forEach { put(it) } }
            a.put(JSONObject().put("id", item.id).put("type", item.type).put("title", item.title)
                .put("action", item.action).put("mediaUri", item.mediaUri)
                .put("x", item.x).put("y", item.y).put("w", item.w).put("h", item.h).put("color", item.color)
                .put("textColor", item.textColor).put("fontSize", item.fontSize).put("opacity", item.opacity).put("corner", item.corner)
                .put("frameColor", item.frameColor).put("frameWidth", item.frameWidth).put("shadow", item.shadow)
                .put("htmlCode", item.htmlCode).put("cssCode", item.cssCode).put("jsCode", item.jsCode).put("cardTitles", cardTitles))
        }
        val p = context.getSharedPreferences(PREFS, 0)
        p.edit().putString(ITEMS, a.toString()).putLong("remote_revision", p.getLong("remote_revision", 0L) + 1L).apply()
    }
    fun background(context: android.content.Context) = context.getSharedPreferences(PREFS, 0).getInt(BG, 0xFF080D17.toInt())
    fun setBackground(context: android.content.Context, color: Int) { val p = context.getSharedPreferences(PREFS, 0); p.edit().putInt(BG, color).putLong("remote_revision", p.getLong("remote_revision", 0L) + 1L).apply() }
    fun backgroundUri(context: android.content.Context) = context.getSharedPreferences(PREFS, 0).getString(BG_URI, "") ?: ""
    fun setBackgroundUri(context: android.content.Context, uri: String) { val p = context.getSharedPreferences(PREFS, 0); p.edit().putString(BG_URI, uri).putLong("remote_revision", p.getLong("remote_revision", 0L) + 1L).apply() }
    fun backgroundRect(context: android.content.Context) = context.getSharedPreferences(PREFS, 0).let {
        floatArrayOf(it.getFloat("bg_x", 0f), it.getFloat("bg_y", 0f), it.getFloat("bg_w", 1f), it.getFloat("bg_h", 1f))
    }
    fun setBackgroundRect(context: android.content.Context, x: Float, y: Float, w: Float, h: Float) {
        val p = context.getSharedPreferences(PREFS, 0); p.edit().putFloat("bg_x", x).putFloat("bg_y", y)
            .putFloat("bg_w", w).putFloat("bg_h", h).putLong("remote_revision", p.getLong("remote_revision", 0L) + 1L).apply()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlankCanvasThemeHome(ui: UiCtx) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val items = remember { mutableStateListOf<BlankCanvasItem>().apply { addAll(BlankCanvasStore.load(context)) } }
    val undoStack = remember { mutableStateListOf<List<BlankCanvasItem>>() }
    val redoStack = remember { mutableStateListOf<List<BlankCanvasItem>>() }
    val recordUndo = {
        undoStack.add(items.toList())
        if (undoStack.size > 25) undoStack.removeAt(0)
        redoStack.clear()
    }
    val undo = {
        if (undoStack.isNotEmpty()) {
            redoStack.add(items.toList())
            val previous = undoStack.removeAt(undoStack.lastIndex)
            items.clear()
            items.addAll(previous)
            BlankCanvasStore.save(context, items)
        }
    }
    val redo = {
        if (redoStack.isNotEmpty()) {
            undoStack.add(items.toList())
            val next = redoStack.removeAt(redoStack.lastIndex)
            items.clear()
            items.addAll(next)
            BlankCanvasStore.save(context, items)
        }
    }
    var background by remember { mutableStateOf(BlankCanvasStore.background(context)) }
    var backgroundUri by remember { mutableStateOf(BlankCanvasStore.backgroundUri(context)) }
    val savedBgRect = remember { BlankCanvasStore.backgroundRect(context) }
    var bgX by remember { mutableStateOf(savedBgRect[0]) }
    var bgY by remember { mutableStateOf(savedBgRect[1]) }
    var bgW by remember { mutableStateOf(savedBgRect[2]) }
    var bgH by remember { mutableStateOf(savedBgRect[3]) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var remoteEditMode by remember { mutableStateOf("off") }
    var phonePairUrl by remember { mutableStateOf("") }
    var phonePairError by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showBackground by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showTargetPicker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var draftTitle by remember { mutableStateOf("") }
    var draftAction by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf("text") }
    var draftHtml by remember { mutableStateOf("<div class=\"widget\">Merhaba HayalOS!</div>") }
    var draftCss by remember { mutableStateOf("body{margin:0;background:transparent;color:white;font-family:sans-serif}.widget{padding:12px;border-radius:12px;background:#17243a;text-align:center}") }
    var draftJs by remember { mutableStateOf("") }
    var draftCardTitles by remember { mutableStateOf("Öne çıkan\nYeni içerik\nFavoriler\nKeşfet") }
    val addFocus = remember { FocusRequester() }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            backgroundUri = uri.toString(); BlankCanvasStore.setBackgroundUri(context, backgroundUri)
        }
    }
    val itemPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val existingIndex = items.indexOfFirst { it.id == editing }
            if (existingIndex >= 0) {
                items[existingIndex] = items[existingIndex].copy(
                    type = draftType,
                    title = draftTitle.ifBlank { if (draftType == "video") "Video" else "Görsel" },
                    mediaUri = uri.toString()
                )
                selectedItemId = items[existingIndex].id
            } else {
                val item = BlankCanvasItem(type = draftType, title = draftTitle.ifBlank { if (draftType == "video") "Video" else "Görsel" }, mediaUri = uri.toString())
                items.add(item)
                editing = item.id
                selectedItemId = item.id
            }
            BlankCanvasStore.save(context, items)
        }
    }
    LaunchedEffect(Unit) { runCatching { addFocus.requestFocus() } }
    LaunchedEffect(Unit) {
        var lastRevision = BlankCanvasRemoteServer.revision(context)
        while (true) {
            kotlinx.coroutines.delay(650)
            val revision = BlankCanvasRemoteServer.revision(context)
            if (revision != lastRevision) {
                lastRevision = revision
                val latest = BlankCanvasStore.load(context)
                if (latest != items.toList()) { items.clear(); items.addAll(latest) }
                background = BlankCanvasStore.background(context)
                backgroundUri = BlankCanvasStore.backgroundUri(context)
                val rect = BlankCanvasStore.backgroundRect(context)
                bgX = rect[0]; bgY = rect[1]; bgW = rect[2]; bgH = rect[3]
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(background)).pointerInput(Unit) { detectTapGestures(onLongPress = { showAdd = true }) }
                .onPreviewKeyEvent { event ->
            val selectedId = selectedItemId
            if (selectedId == null || remoteEditMode == "off" || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val step = .01f
            val index = items.indexOfFirst { it.id == selectedId }
            if (index < 0) return@onPreviewKeyEvent false
            val current = items[index]
            val changed = when (event.key) {
                Key.DirectionLeft -> if (remoteEditMode == "move") current.copy(x = (current.x-step).coerceAtLeast(0f)) else current.copy(w = (current.w-step).coerceAtLeast(.08f))
                Key.DirectionRight -> if (remoteEditMode == "move") current.copy(x = (current.x+step).coerceAtMost(1f-current.w)) else current.copy(w = (current.w+step).coerceAtMost(.8f))
                Key.DirectionUp -> if (remoteEditMode == "move") current.copy(y = (current.y-step).coerceAtLeast(0f)) else current.copy(h = (current.h-step).coerceAtLeast(.06f))
                Key.DirectionDown -> if (remoteEditMode == "move") current.copy(y = (current.y+step).coerceAtMost(1f-current.h)) else current.copy(h = (current.h+step).coerceAtMost(.6f))
                Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> { BlankCanvasStore.save(context, items); remoteEditMode = "off"; return@onPreviewKeyEvent true }
                else -> return@onPreviewKeyEvent false
            }
            recordUndo()
            items[index] = changed
            BlankCanvasStore.save(context, items)
            true
        }) {
        Row(Modifier.align(Alignment.TopEnd).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { remoteEditMode = when (remoteEditMode) { "off" -> "move"; "move" -> "resize"; else -> "off" } },
                colors = ButtonDefaults.buttonColors(containerColor = if (remoteEditMode == "off") Color(0xCC17243A) else Color(0xFF245B78))) {
                Text(when (remoteEditMode) { "move" -> "KUMANDA: TAŞI"; "resize" -> "KUMANDA: BOYUT"; else -> "KUMANDA DÜZENLE" }, fontSize = 11.sp)
            }
            Button(onClick = {
                phonePairError = ""
                phonePairUrl = BlankCanvasRemoteServer.start(context)
                if (phonePairUrl.isBlank()) phonePairError = "Telefon ve TV aynı Wi‑Fi ağına bağlı olmalı. Ağ bağlantısını kontrol et."
            }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC17243A))) {
                Text("TELEFONLA DÜZENLE", fontSize = 11.sp)
            }
        }
        val canvasWidth = maxWidth
        val canvasHeight = maxHeight
        if (backgroundUri.isNotBlank()) {
            val bgWidth = (canvasWidth * bgW).coerceIn(24.dp, canvasWidth)
            val bgHeight = (canvasHeight * bgH).coerceIn(24.dp, canvasHeight)
            val bgLeft = (canvasWidth * bgX).coerceIn(0.dp, (canvasWidth - bgWidth).coerceAtLeast(0.dp))
            val bgTop = (canvasHeight * bgY).coerceIn(0.dp, (canvasHeight - bgHeight).coerceAtLeast(0.dp))
            val isVideo = runCatching { context.contentResolver.getType(Uri.parse(backgroundUri))?.startsWith("video/") == true }.getOrDefault(false)
            if (isVideo) {
                AndroidView(factory = { ctx -> VideoView(ctx).apply {
                    setVideoURI(Uri.parse(backgroundUri))
                    setOnPreparedListener { player -> player.isLooping = true; player.setVolume(0f, 0f); start() }
                } }, modifier = Modifier.offset(bgLeft, bgTop).width(bgWidth).height(bgHeight))
            } else AsyncImage(model = Uri.parse(backgroundUri), contentDescription = "Tema arka planı",
                modifier = Modifier.offset(bgLeft, bgTop).width(bgWidth).height(bgHeight))
        }
        items.forEach { item ->
            val selected = selectedItemId == item.id
            val w = (canvasWidth * item.w).coerceIn(48.dp, canvasWidth)
            val h = (canvasHeight * item.h).coerceIn(40.dp, canvasHeight)
            val x = (canvasWidth * item.x).coerceIn(0.dp, (canvasWidth - w).coerceAtLeast(0.dp))
            val y = (canvasHeight * item.y).coerceIn(0.dp, (canvasHeight - h).coerceAtLeast(0.dp))
            Box(Modifier.offset(x, y).width(w).height(h)
                .pointerInput(item.id, canvasWidth, canvasHeight) {
                    detectDragGestures(onDragStart = { recordUndo() }, onDrag = { change, drag ->
                        change.consume()
                        val dx = with(density) { drag.x.toDp() } / canvasWidth
                        val dy = with(density) { drag.y.toDp() } / canvasHeight
                        val index = items.indexOfFirst { it.id == item.id }
                        if (index >= 0) { val current = items[index]; items[index] = current.copy(x = (current.x + dx).coerceIn(0f, (1f - current.w).coerceAtLeast(0f)), y = (current.y + dy).coerceIn(0f, (1f - current.h).coerceAtLeast(0f))) }
                    }, onDragEnd = { BlankCanvasStore.save(context, items) })
                }
                .shadow(item.shadow.dp, RoundedCornerShape(item.corner.dp))
                .clip(RoundedCornerShape(item.corner.dp))
                .background(Color(item.color).copy(alpha = item.opacity))
                .border(if (selected) 2.dp else item.frameWidth.dp, if (selected) Color(0xFF70D8FF) else Color(item.frameColor), RoundedCornerShape(item.corner.dp))
                .onFocusChanged { if (it.isFocused) selectedItemId = item.id }

                .combinedClickable(onClick = { selectedItemId = item.id; runBlankAction(context, ui, item) }, onLongClick = {
                    selectedItemId = item.id
                    editing = item.id; draftTitle = item.title; draftAction = item.action; draftType = item.type
                    draftHtml = item.htmlCode; draftCss = item.cssCode; draftJs = item.jsCode
                    draftCardTitles = item.cardTitles.joinToString("\n")
                }).focusable(), contentAlignment = Alignment.Center) {
                when (item.type) {
                    "image" -> if (item.mediaUri.isNotBlank()) AsyncImage(model = Uri.parse(item.mediaUri), contentDescription = item.title, modifier = Modifier.fillMaxSize()) else Text("＋ Görsel ekle", color = Color(item.textColor), fontSize = item.fontSize.sp)
                    "video" -> if (item.mediaUri.isNotBlank()) AndroidView(factory = { ctx -> VideoView(ctx).apply { setVideoURI(Uri.parse(item.mediaUri)); setOnPreparedListener { it.isLooping = true; start() } } }, modifier = Modifier.fillMaxSize()) else Text("＋ Video ekle", color = Color(item.textColor), fontSize = item.fontSize.sp)
                    "custom" -> {
                        val document = remember(item.htmlCode, item.cssCode, item.jsCode) {
                            "<!doctype html><html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><style>${item.cssCode}</style></head><body>${item.htmlCode}<script>${item.jsCode.replace("</script", "<\\/script", ignoreCase = true)}</script></body></html>"
                        }
                        AndroidView(factory = { ctx -> WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.blockNetworkLoads = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean = true
                            }
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            tag = ""
                        } }, update = { view ->
                            val version = document.hashCode().toString()
                            if (view.tag != version) { view.tag = version; view.loadDataWithBaseURL(null, document, "text/html", "UTF-8", null) }
                        }, modifier = Modifier.fillMaxSize())
                    }
                    "text" -> Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center) {
                        Text(item.title, color = Color(item.textColor), fontSize = item.fontSize.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 5,
                            textAlign = TextAlign.Center)
                        if (item.action.isNotBlank()) Text(item.action, color = Color(item.textColor).copy(alpha = .72f),
                            fontSize = (item.fontSize * .72f).sp, maxLines = 6, textAlign = TextAlign.Center)
                    }
                    "clock" -> Text(java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date()), color = Color(item.textColor), fontSize = item.fontSize.sp)
                    "weather" -> WeatherPanel(ui, Modifier.fillMaxSize(), editable = false)
                    "prayer" -> PrayerPanel(ui, Modifier.fillMaxSize(), editable = false)
                    "calendar" -> CalendarPanel(Modifier.fillMaxSize())
                    "menu" -> Text("☷  ${item.title}", color = Color(item.textColor), fontSize = item.fontSize.sp)
                    "widget" -> Text("▣  ${item.title}", color = Color.White, fontSize = 14.sp)
                    "app" -> {
                        val linkedApp = ui.apps.firstOrNull { it.pkg == item.action }
                        if (linkedApp != null) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center) {
                                AndroidView(
                                    factory = { ctx -> android.widget.ImageView(ctx).apply {
                                        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                                        setImageDrawable(runCatching { ctx.packageManager.getApplicationIcon(linkedApp.pkg) }.getOrNull())
                                    } },
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text(linkedApp.label, color = Color(item.textColor), fontSize = item.fontSize.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1,
                                    textAlign = TextAlign.Center)
                            }
                        } else Text("＋ Uygulama seç", color = Color(item.textColor), fontSize = item.fontSize.sp,
                            textAlign = TextAlign.Center)
                    }
                    "button", "link" -> Text("●  ${item.title}", color = Color.White, fontSize = 14.sp)
                    "shelf" -> Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = Color(item.textColor), fontSize = item.fontSize.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("TÜMÜ  ›", color = Color(0xFF8FCBFF), fontSize = 9.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("TV", "Film", "Dizi", "Uygulamalar").forEachIndexed { index, category ->
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(5.dp)).background(if (index == 0) Color(0xFF285C88) else Color(0xFF26364B)).padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                    Text(category, color = Color.White, fontSize = 8.sp, maxLines = 1)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (ui.apps.take(4).ifEmpty { listOf(null, null, null, null) }).forEachIndexed { index, app ->
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF26364B)).combinedClickable(
                                    onClick = { selectedItemId = item.id; editing = item.id; draftTitle = item.title; draftAction = item.action; draftType = item.type; draftHtml = item.htmlCode; draftCss = item.cssCode; draftJs = item.jsCode; draftCardTitles = item.cardTitles.joinToString("\n") },
                                    onLongClick = { selectedItemId = item.id; editing = item.id; draftTitle = item.title; draftAction = item.action; draftType = item.type; draftHtml = item.htmlCode; draftCss = item.cssCode; draftJs = item.jsCode; draftCardTitles = item.cardTitles.joinToString("\n") }
                                ).padding(5.dp), verticalArrangement = Arrangement.Center) {
                                    Text(if (app != null) "▣" else "▶", color = Color(0xFF8FCBFF), fontSize = 14.sp)
                                    Text(item.cardTitles.getOrElse(index) { "Kart ${index + 1}" }, color = Color.White, fontSize = 8.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    else -> Text(item.title, color = Color.White, fontSize = 15.sp)
                }
                if (selected) {
                    Text("⋮", color = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
                    listOf(Alignment.TopStart to "nw", Alignment.TopEnd to "ne", Alignment.BottomStart to "sw", Alignment.BottomEnd to "se").forEach { (handleAlignment, corner) ->
                        Box(
                            Modifier.align(handleAlignment).size(22.dp)
                                .background(Color(0xFF70D8FF), RoundedCornerShape(50))
                                .border(2.dp, Color.White, RoundedCornerShape(50))
                                .pointerInput(item.id, corner, canvasWidth, canvasHeight) {
                                    detectDragGestures(onDragStart = { recordUndo() }, onDrag = { change, drag ->
                                        change.consume()
                                        val dx = with(density) { drag.x.toDp() } / canvasWidth
                                        val dy = with(density) { drag.y.toDp() } / canvasHeight
                                        val index = items.indexOfFirst { it.id == item.id }
                                        if (index >= 0) {
                                            val current = items[index]
                                            val left = current.x; val top = current.y
                                            val right = current.x + current.w; val bottom = current.y + current.h
                                            val updated = when (corner) {
                                                "nw" -> {
                                                    val nx = (left + dx).coerceIn(0f, right - .08f)
                                                    val ny = (top + dy).coerceIn(0f, bottom - .06f)
                                                    current.copy(x = nx, y = ny, w = right - nx, h = bottom - ny)
                                                }
                                                "ne" -> {
                                                    val nr = (right + dx).coerceIn(left + .08f, 1f)
                                                    val ny = (top + dy).coerceIn(0f, bottom - .06f)
                                                    current.copy(y = ny, w = nr - left, h = bottom - ny)
                                                }
                                                "sw" -> {
                                                    val nx = (left + dx).coerceIn(0f, right - .08f)
                                                    val nb = (bottom + dy).coerceIn(top + .06f, 1f)
                                                    current.copy(x = nx, w = right - nx, h = nb - top)
                                                }
                                                else -> {
                                                    val nr = (right + dx).coerceIn(left + .08f, 1f)
                                                    val nb = (bottom + dy).coerceIn(top + .06f, 1f)
                                                    current.copy(w = nr - left, h = nb - top)
                                                }
                                            }
                                            items[index] = updated
                                        }
                                    }, onDragEnd = { BlankCanvasStore.save(context, items) })
                                }.focusable(),
                            contentAlignment = Alignment.Center
                        ) { Text("•", color = Color.White, fontSize = 12.sp) }
                    }
                }
            }
        }
        if (items.isEmpty()) {
            Column(Modifier.align(Alignment.Center).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("KENDİ ANA EKRANINI OLUŞTUR", color = Color.White, fontSize = 18.sp)
                Text("Henüz bileşen eklenmedi. Başlamak için aşağıdaki düğmeyi kullan.", color = Color(0xFFB8C7D9), fontSize = 11.sp)
                Button(onClick = { showAdd = true }, modifier = Modifier.focusRequester(addFocus),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B4EFF))) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("+ EKLE")
                }
            }
        } else {
            Button(onClick = { showAdd = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).focusRequester(addFocus),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6B4EFF))) {
                Icon(Icons.Rounded.Add, null); Text(" EKLE")
            }
            Button(onClick = { showBackground = true }, modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC17243A))) { Icon(Icons.Rounded.Tune, null); Text(" ARKA PLAN") }
        }
        if (phonePairUrl.isNotBlank() || phonePairError.isNotBlank()) {
            AlertDialog(onDismissRequest = { phonePairUrl = ""; phonePairError = "" },
                title = { Text("Telefon ile canlı düzenleme") },
                text = {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (phonePairError.isNotBlank()) Text(phonePairError, color = Color(0xFFFFB4AB))
                        if (phonePairUrl.isNotBlank()) {
                            val qr = remember(phonePairUrl) { runCatching { QRCodeWriter().encode(phonePairUrl, BarcodeFormat.QR_CODE, 240, 240) }.getOrNull() }
                            if (qr != null) Canvas(Modifier.size(220.dp)) {
                                drawRect(Color.White)
                                val cw = size.width / qr.width
                                val ch = size.height / qr.height
                                for (yy in 0 until qr.height) for (xx in 0 until qr.width) {
                                    if (qr.get(xx, yy)) drawRect(Color(0xFF080D17),
                                        topLeft = Offset(xx * cw, yy * ch), size = Size(cw, ch))
                                }
                            }
                            Text("Telefon kamerasıyla QR kodu okut. İki cihaz aynı Wi‑Fi ağına bağlı olmalı.",
                                color = Color(0xFFB8C7D9), fontSize = 12.sp)
                            Text(phonePairUrl, color = Color.White, fontSize = 10.sp)
                            TextButton(onClick = { BlankCanvasRemoteServer.stop(); phonePairUrl = "" }) { Text("Eşleştirmeyi durdur") }
                        }
                    }
                }, confirmButton = { TextButton(onClick = { phonePairUrl = ""; phonePairError = "" }) { Text("Kapat") } })
        }
        if (showAdd) {
            AlertDialog(onDismissRequest = { showAdd = false }, title = { Text("Bileşen ekle") },
                text = { Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Button(onClick = { showAdd = false; showTemplatePicker = true }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF355A80), contentColor = Color.White)) { Text("✦  Hazır şablon seç") }
                    val addOptions = listOf("text" to "Metin", "button" to "Buton", "link" to "Bağlantı", "clock" to "Saat", "weather" to "Hava durumu", "prayer" to "Namaz vakitleri", "calendar" to "Takvim", "app" to "Uygulama", "shortcut" to "Kısayol", "icon" to "İkon", "menu" to "Menü", "shelf" to "Raf / kartlar", "widget" to "Widget", "image" to "Görsel", "video" to "Video", "custom" to "Kod bileşeni")
                    addOptions.chunked(2).forEach { optionRow ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            optionRow.forEach { (type, label) ->
                                Button(onClick = {
                                    draftType = type
                                    draftTitle = when(type) { "clock" -> "Saat"; "app", "shortcut" -> ui.apps.firstOrNull()?.label ?: "Uygulama"; "shelf" -> "Yeni Raf"; "icon" -> "İkon"; "image" -> "Görsel"; "video" -> "Video"; "weather" -> "Hava Durumu"; "prayer" -> "Namaz Vakitleri"; "calendar" -> "Takvim"; "menu" -> "Menü"; "custom" -> "Özel Bileşen"; else -> label }
                                    draftAction = when(type) { "app", "shortcut" -> ui.apps.firstOrNull()?.pkg.orEmpty(); "link" -> "https://"; else -> "" }
                                    draftCardTitles = "Öne çıkan\nYeni içerik\nFavoriler\nKeşfet"
                                    showAdd = false
                                    if (type == "app" || type == "shortcut") showAppPicker = true
                                    else if (type == "image" || type == "video") itemPicker.launch(arrayOf(if(type=="image") "image/*" else "video/*"))
                                    else {
                                        val newItem = BlankCanvasItem(type = type, title = draftTitle, action = draftAction, w = if (type == "shelf") .72f else .22f, h = if (type == "shelf") .34f else .15f, htmlCode = draftHtml, cssCode = draftCss, jsCode = draftJs)
                                        items.add(newItem); BlankCanvasStore.save(context, items); editing = newItem.id
                                    }
                                }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20334B), contentColor = Color.White)) { Text(label, maxLines = 2) }
                            }
                            if (optionRow.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } }, confirmButton = { TextButton(onClick = { showAdd = false }) { Text("Kapat") } })
        }
        if (showTemplatePicker) {
            val readyTemplates = listOf(
                "shelf" to "Sinema vitrin rafı", "shelf" to "Dizi bölüm rafı", "shelf" to "Canlı TV kanal rafı", "shelf" to "Favori uygulamalar", "shelf" to "İzlemeye devam",
                "shelf" to "Yatay poster şeridi", "shelf" to "Dikey içerik listesi", "shelf" to "Türlere göre raf", "shelf" to "Yeni eklenenler rafı", "shelf" to "En çok izlenenler rafı",
                "app" to "Uygulama • Büyük ikon", "app" to "Uygulama • Kompakt", "app" to "Uygulama • Etiketli", "app" to "Uygulama • Cam kart", "app" to "Uygulama • Neon kart",
                "app" to "Uygulama • Yuvarlak ikon", "app" to "Uygulama • Geniş kutu", "app" to "Uygulama • Minimal satır", "app" to "Uygulama • Renk bloğu", "app" to "Uygulama • Favori rozeti",
                "button" to "Kart • Altın çerçeve", "button" to "Kart • Cam yüzey", "button" to "Kart • Renkli", "button" to "Kart • Minimal", "button" to "Kart • Geniş eylem",
                "button" to "Kart • Neon kenar", "button" to "Kart • Yumuşak gölge", "button" to "Kart • Çift satır", "button" to "Kart • Simge alanı", "button" to "Kart • Şeffaf yüzey",
                "menu" to "Üst gezinme menüsü", "menu" to "Yatay kategori menüsü", "menu" to "Dikey yan menü", "menu" to "Cam sekme menüsü", "menu" to "Kompakt menü şeridi",
                "menu" to "Alt gezinme menüsü", "menu" to "İkonlu sekmeler", "menu" to "Renkli kategori şeridi", "menu" to "Minimal metin menüsü", "menu" to "Bölümlü menü paneli",
                "clock" to "Dijital saat", "weather" to "Hava durumu paneli", "prayer" to "Namaz vakitleri", "calendar" to "Takvim ve ajanda", "widget" to "Genel bilgi widget'ı",
                "clock" to "Analog saat", "weather" to "Hava tahmin kartı", "prayer" to "Ezan ve imsak paneli", "calendar" to "Aylık takvim", "widget" to "Sistem bilgi paneli",
                "image" to "Film afişi vitrini", "image" to "Geniş tanıtım bannerı", "image" to "Poster duvarı", "image" to "Tek görsel kartı", "image" to "Kapak + açıklama",
                "image" to "Tam ekran kapak", "image" to "Yatay galeri", "image" to "Dikey poster", "image" to "Kolaj görsel alanı", "image" to "Logo ve arka plan",
                "video" to "Video • Geniş oynatıcı", "video" to "Video • Mini pencere", "video" to "Video • Tanıtım kartı", "video" to "Video • Döngü", "video" to "Video • Sinema paneli",
                "video" to "Video • Fragman kutusu", "video" to "Video • Tam ekran", "video" to "Video • Yatay önizleme", "video" to "Video • Dikey önizleme", "video" to "Video • Sessiz vitrin",
                "text" to "Metin • Başlık", "text" to "Metin • Açıklama", "text" to "Metin • Bilgi etiketi", "text" to "Metin • Alıntı kartı", "text" to "Metin • Duyuru",
                "text" to "Metin • Büyük tipografi", "text" to "Metin • İki satır", "text" to "Metin • Rozet", "text" to "Metin • Haber başlığı", "text" to "Metin • Bilgi paneli",
                "custom" to "Kod • HTML bileşeni", "custom" to "Kod • CSS tasarım", "custom" to "Kod • JavaScript widget", "custom" to "Kod • Medya paneli", "custom" to "Kod • Gelişmiş bileşen",
                "custom" to "Kod • Kart şablonu", "custom" to "Kod • Animasyon alanı", "custom" to "Kod • Veri görünümü", "custom" to "Kod • Etkileşimli panel", "custom" to "Kod • Özel düzen",
                "link" to "Kısayol • Web bağlantısı", "link" to "Kısayol • Bölüm aç", "link" to "Kısayol • Harici içerik", "link" to "Kısayol • Hızlı işlem", "link" to "Kısayol • Özel hedef",
                "link" to "Kısayol • Uygulama aç", "link" to "Kısayol • Ayar sayfası", "link" to "Kısayol • Medya kaynağı", "link" to "Kısayol • Favori hedef", "link" to "Kısayol • Çoklu işlem"
            )
            val templatePalettes = listOf(
                0xFF142C49L to 0xFF69CFFF, 0xFF172B3DL to 0xFF8BE8FF, 0xFF27203FL to 0xFFB8A1FF,
                0xFF302315L to 0xFFFFD477, 0xFF102F2BL to 0xFF80E0C0, 0xFF321D2BL to 0xFFFF91B5,
                0xFF202A3BL to 0xFFA6BFFF, 0xFF28313BL to 0xFFE4EAF2, 0xFF3A2020L to 0xFFFFA078,
                0xFF152F3AL to 0xFF73E6E0
            )
            val templateSections = listOf(
                "RAF VE MEDYA" to readyTemplates.filter { it.first == "shelf" },
                "UYGULAMA" to readyTemplates.filter { it.first == "app" },
                "KART" to readyTemplates.filter { it.first == "button" },
                "MENÜ" to readyTemplates.filter { it.first == "menu" },
                "WIDGET" to readyTemplates.filter { it.first in setOf("clock", "weather", "prayer", "calendar", "widget") },
                "GÖRSEL" to readyTemplates.filter { it.first == "image" },
                "VİDEO" to readyTemplates.filter { it.first == "video" },
                "METİN" to readyTemplates.filter { it.first == "text" },
                "KOD" to readyTemplates.filter { it.first == "custom" },
                "KISAYOL" to readyTemplates.filter { it.first == "link" }
            )
            AlertDialog(onDismissRequest = { showTemplatePicker = false }, title = { Text("100 hazır tasarım • 10 kategori") },
                text = { Column(Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Her kategoride 10 farklı başlangıç tasarımı var. Ekledikten sonra konum, boyut, renk, çerçeve ve içerik ayarlarını değiştirebilirsin.", color = Color(0xFFB8C7D9), fontSize = 11.sp)
                    templateSections.forEachIndexed { sectionIndex, section ->
                        Text(section.first, color = Color(0xFF70D8FF), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        section.second.chunked(2).forEachIndexed { rowIndex, templateRow ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            templateRow.forEachIndexed { columnIndex, (type, label) ->
                                val templateIndex = sectionIndex * 10 + rowIndex * 2 + columnIndex
                                val palette = templatePalettes[templateIndex % templatePalettes.size]
                                Button(onClick = {
                                    val (w, h) = when (type) {
                                        "shelf" -> (.70f + (templateIndex % 3) * .06f) to (.28f + (templateIndex % 2) * .05f)
                                        "clock" -> (.22f + (templateIndex % 3) * .04f) to (.16f + (templateIndex % 2) * .04f)
                                        "weather", "prayer", "calendar", "widget" -> (.28f + (templateIndex % 3) * .04f) to (.20f + (templateIndex % 2) * .04f)
                                        "menu" -> (.72f + (templateIndex % 3) * .05f) to (.10f + (templateIndex % 2) * .025f)
                                        "button", "link", "text", "app" -> (.24f + (templateIndex % 3) * .06f) to (.12f + (templateIndex % 2) * .03f)
                                        "image", "video" -> (.58f + (templateIndex % 3) * .08f) to (.32f + (templateIndex % 2) * .06f)
                                        else -> (.36f + (templateIndex % 3) * .05f) to (.20f + (templateIndex % 2) * .04f)
                                    }
                                    val firstApp = ui.apps.firstOrNull()
                                    val item = BlankCanvasItem(
                                        type = type, title = if (type == "app" && firstApp != null) firstApp.label else label,
                                        action = when (type) { "app" -> firstApp?.pkg.orEmpty(); "link" -> "https://"; else -> "" },
                                        x = .05f + (templateIndex % 3) * .025f, y = .10f + (templateIndex % 4) * .025f,
                                        w = w, h = h, color = palette.first, frameColor = palette.second,
                                        textColor = 0xFFFFFFFF, fontSize = if (type == "clock") 22f + (templateIndex % 3) * 2f else 13f,
                                        opacity = .82f + (templateIndex % 3) * .06f,
                                        corner = 10f + (templateIndex % 5) * 5f,
                                        frameWidth = 1f + (templateIndex % 3) * .5f,
                                        shadow = (templateIndex % 4) * 3f,
                                        cardTitles = listOf("Öne çıkan", "Yeni içerik", "Favoriler", "Keşfet"),
                                        htmlCode = if (type == "custom") draftHtml else "",
                                        cssCode = if (type == "custom") draftCss else "",
                                        jsCode = if (type == "custom") draftJs else ""
                                    )
                                    recordUndo(); items.add(item); BlankCanvasStore.save(context, items)
                                    selectedItemId = item.id; editing = item.id; draftTitle = item.title; draftAction = item.action; draftType = item.type
                                    draftHtml = item.htmlCode; draftCss = item.cssCode; draftJs = item.jsCode; draftCardTitles = item.cardTitles.joinToString("\n")
                                    showTemplatePicker = false
                                    if (type == "app") showAppPicker = true
                                    else if (type == "image" || type == "video") itemPicker.launch(arrayOf(if (type == "image") "image/*" else "video/*"))
                                }, modifier = Modifier.weight(1f).height(62.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(palette.first), contentColor = Color.White)) {
                                    Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Box(Modifier.fillMaxWidth(if (type == "shelf" || type == "menu" || type == "image") .82f else .58f)
                                            .height(if (type == "clock") 15.dp else 10.dp)
                                            .clip(RoundedCornerShape((6 + templateIndex % 5 * 2).dp))
                                            .background(Brush.horizontalGradient(listOf(Color(palette.second), Color(palette.first))))
                                            .border(1.dp, Color.White.copy(alpha = .55f), RoundedCornerShape((6 + templateIndex % 5 * 2).dp)))
                                        Spacer(Modifier.height(3.dp))
                                        Text(label, maxLines = 2, fontSize = 9.sp, lineHeight = 10.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                            if (templateRow.size == 1) Spacer(Modifier.weight(1f))
                        }
                        }
                    }
                    }
                }, confirmButton = { TextButton(onClick = { showTemplatePicker = false }) { Text("Kapat") } })
        }
        if (showTargetPicker) {
            val targets = listOf(
                "home" to "Ana sayfa", "haytv" to "HayTv Player", "iptv" to "Canlı TV / IPTV",
                "haylife" to "HayLife", "haycast" to "HayCast", "search" to "Arama",
                "notif" to "Bildirimler", "settings" to "Ayarlar", "prayer_settings" to "Namaz ayarları",
                "nowplaying" to "Şimdi oynatılıyor"
            )
            AlertDialog(onDismissRequest = { showTargetPicker = false }, title = { Text("Açılacak bölümü seç") },
                text = { Column(Modifier.fillMaxWidth().height(360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    targets.forEach { (route, label) ->
                        TextButton(onClick = {
                            draftAction = "page:$route"
                            val index = items.indexOfFirst { it.id == editing }
                            if (index >= 0) { recordUndo(); items[index] = items[index].copy(action = draftAction); BlankCanvasStore.save(context, items) }
                            showTargetPicker = false
                        }, modifier = Modifier.fillMaxWidth()) { Text(label, color = Color.White) }
                    }
                } }, confirmButton = { TextButton(onClick = { showTargetPicker = false }) { Text("Kapat") } })
        }
        if (showAppPicker) {
            AlertDialog(
                onDismissRequest = { showAppPicker = false },
                title = { Text("Uygulama seç") },
                text = {
                    Column(
                        Modifier.fillMaxWidth().height(360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (ui.apps.isEmpty()) {
                            Text("Yüklü uygulama bulunamadı.", color = Color.White)
                        } else {
                            ui.apps.sortedBy { it.label.lowercase(java.util.Locale.getDefault()) }.forEach { app ->
                                TextButton(onClick = {
                                    val existingIndex = items.indexOfFirst { it.id == editing }
                                    if (existingIndex >= 0) {
                                        val targetType = if (draftType == "custom") "custom" else "app"
                                        items[existingIndex] = items[existingIndex].copy(
                                            type = targetType,
                                            title = if (targetType == "app") app.label else items[existingIndex].title,
                                            action = app.pkg
                                        )
                                        selectedItemId = items[existingIndex].id
                                        draftTitle = if (targetType == "app") app.label else draftTitle
                                        draftAction = app.pkg
                                        draftType = targetType
                                    } else {
                                        val newItem = BlankCanvasItem(type = "app", title = app.label, action = app.pkg)
                                        items.add(newItem)
                                        editing = newItem.id
                                        selectedItemId = newItem.id
                                        draftTitle = newItem.title
                                        draftAction = newItem.action
                                        draftType = newItem.type
                                    }
                                    BlankCanvasStore.save(context, items)
                                    showAppPicker = false
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(app.label, color = Color.White, maxLines = 1)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showAppPicker = false }) { Text("Kapat") } }
            )
        }
        if (showBackground) {
            AlertDialog(onDismissRequest = { showBackground = false }, title = { Text("Arka plan stüdyosu") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Renk", color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(0xFF080D17, 0xFF101827, 0xFF1B1030, 0xFF082B32, 0xFF31131C, 0xFFF1F3F6).forEach { c ->
                            Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(c)).border(1.dp, Color.White, RoundedCornerShape(8.dp))
                                .combinedClickable(onClick = { background = c.toInt(); BlankCanvasStore.setBackground(context, c.toInt()); backgroundUri = ""; BlankCanvasStore.setBackgroundUri(context, "") }, onLongClick = { }))
                        }
                    }
                    TextButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) { Text("Arka plan görseli seç") }
                    TextButton(onClick = { imagePicker.launch(arrayOf("video/*")) }) { Text("Arka plan videosu seç") }
                    Text("Arka plan ölçüsü", color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { bgX = 0f; bgY = 0f; bgW = 1f; bgH = 1f; BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Tam ekran") }
                        TextButton(onClick = { bgX = .08f; bgY = .12f; bgW = .84f; bgH = .76f; BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Dar alan") }
                        TextButton(onClick = { bgX = .25f; bgY = .25f; bgW = .5f; bgH = .5f; BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Yarım") }
                    }
                    Text("Genişlik / yükseklik", color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { bgW = (bgW - .05f).coerceAtLeast(.12f); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Genişlik −") }
                        TextButton(onClick = { bgW = (bgW + .05f).coerceAtMost(1f - bgX); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Genişlik +") }
                        TextButton(onClick = { bgH = (bgH - .05f).coerceAtLeast(.12f); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Yükseklik −") }
                        TextButton(onClick = { bgH = (bgH + .05f).coerceAtMost(1f - bgY); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("Yükseklik +") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { bgX = (bgX - .03f).coerceAtLeast(0f); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("←") }
                        TextButton(onClick = { bgY = (bgY - .03f).coerceAtLeast(0f); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("↑") }
                        TextButton(onClick = { bgY = (bgY + .03f).coerceAtMost(1f - bgH); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("↓") }
                        TextButton(onClick = { bgX = (bgX + .03f).coerceAtMost(1f - bgW); BlankCanvasStore.setBackgroundRect(context, bgX, bgY, bgW, bgH) }) { Text("→") }
                    }
                    TextButton(onClick = { backgroundUri = ""; BlankCanvasStore.setBackgroundUri(context, "") }) { Text("Arka plan medyasını kaldır") }
                } }, confirmButton = { TextButton(onClick = { showBackground = false }) { Text("Tamam") } })
        }
        editing?.let { id ->
            val item = items.firstOrNull { it.id == id }
            if (item != null) AlertDialog(onDismissRequest = { editing = null }, title = { Text("Bileşeni düzenle") },
                text = { Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { undo() }, enabled = undoStack.isNotEmpty()) { Text("Geri al") }
                        TextButton(onClick = { redo() }, enabled = redoStack.isNotEmpty()) { Text("Yinele") }
                    }
                    Text("İÇERİK", color = Color(0xFF8FCBFF), fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    OutlinedTextField(draftTitle, { draftTitle = it }, label = { Text("Başlık / görünen yazı") }, singleLine = true)
                    OutlinedTextField(draftAction, { draftAction = it }, label = { Text("Görev / bağlantı / paket adı") }, singleLine = true)
                    if (draftType == "shelf") {
                        OutlinedTextField(draftCardTitles, { draftCardTitles = it }, label = { Text("Raf kart başlıkları") }, minLines = 3, maxLines = 8)
                        Text("Her satır bir karttır. En fazla 8 kart başlığı yazabilirsin; kart adları raf önizlemesinde ayrı ayrı görünür.", fontSize = 10.sp)
                    }
                    if (draftType == "custom") {
                        OutlinedTextField(draftHtml, { draftHtml = it }, label = { Text("HTML") }, minLines = 3, maxLines = 6)
                        OutlinedTextField(draftCss, { draftCss = it }, label = { Text("CSS") }, minLines = 3, maxLines = 6)
                        OutlinedTextField(draftJs, { draftJs = it }, label = { Text("JavaScript") }, minLines = 3, maxLines = 6)
                        Text("Kod, dosya ve dış ağ erişimi kapalı izole alanda çalışır.", fontSize = 10.sp)
                    }
                    if (draftType == "image" || draftType == "video") {
                        TextButton(onClick = { itemPicker.launch(arrayOf(if (draftType == "image") "image/*" else "video/*")) }) {
                            Text(if (draftType == "image") "Görsel dosyası seç" else "Video dosyası seç")
                        }
                    }
                    Text("Görev örnekleri: web adresi, uygulama veya launcher bölümü", fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TextButton(onClick = { showAppPicker = true }) { Text("Uygulama seç") }
                        TextButton(onClick = { showTargetPicker = true }) { Text("Bölüm seç") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if(i>=0) items[i] = items[i].copy(w=(items[i].w-.03f).coerceAtLeast(.08f), h=(items[i].h-.02f).coerceAtLeast(.06f)); BlankCanvasStore.save(context, items) }) { Text("− Boyut") }
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if(i>=0) items[i] = items[i].copy(w=(items[i].w+.03f).coerceAtMost(.8f), h=(items[i].h+.02f).coerceAtMost(.6f)); BlankCanvasStore.save(context, items) }) { Text("+ Boyut") }
                    }
                    Text("YERLEŞİM VE BOYUT", color = Color(0xFF8FCBFF), fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Kumandayla konumlandır", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("←" to (-.02f to 0f), "↑" to (0f to -.02f), "↓" to (0f to .02f), "→" to (.02f to 0f)).forEach { (label, delta) ->
                            TextButton(onClick = {
                                recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                                if (i >= 0) items[i] = items[i].copy(x = (items[i].x + delta.first).coerceIn(0f, .94f), y = (items[i].y + delta.second).coerceIn(0f, .90f))
                                BlankCanvasStore.save(context, items)
                            }) { Text(label) }
                        }
                    }
                    Text("GÖRÜNÜM", color = Color(0xFF8FCBFF), fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Yazı boyutu: ${item.fontSize.toInt()} sp", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(fontSize = (items[i].fontSize - 2f).coerceAtLeast(8f)); BlankCanvasStore.save(context, items) }) { Text("A−") }
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(fontSize = (items[i].fontSize + 2f).coerceAtMost(48f)); BlankCanvasStore.save(context, items) }) { Text("A+") }
                    }
                    Text("Saydamlık: ${(item.opacity * 100).toInt()}%", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(.35f, .55f, .75f, .88f, 1f).forEach { value ->
                            TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(opacity = value); BlankCanvasStore.save(context, items) }) { Text("${(value * 100).toInt()}") }
                        }
                    }
                    Text("Köşe yuvarlaklığı: ${item.corner.toInt()} dp", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(corner = (items[i].corner - 4f).coerceAtLeast(0f)); BlankCanvasStore.save(context, items) }) { Text("−") }
                        TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(corner = (items[i].corner + 4f).coerceAtMost(36f)); BlankCanvasStore.save(context, items) }) { Text("+") }
                    }
                    Text("Yazı rengi", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(0xFFFFFFFF, 0xFFFFD166, 0xFF70D8FF, 0xFFFF8A80, 0xFFB9F6CA, 0xFF20242A).forEach { c ->
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Color(c)).border(1.dp, Color.Gray, RoundedCornerShape(7.dp))
                                .combinedClickable(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(textColor = c); BlankCanvasStore.save(context, items) }, onLongClick = { }))
                        }
                    }
                    Text("Kart rengi", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(0xFF17243A, 0xFF49327D, 0xFF075E68, 0xFF813D4C, 0xFF7A5A20, 0xFF303943).forEach { c ->
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Color(c)).border(1.dp, Color.White, RoundedCornerShape(7.dp))
                                .combinedClickable(onClick = {
                                    recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                                    if (i >= 0) items[i] = items[i].copy(color = c)
                                    BlankCanvasStore.save(context, items)
                                }, onLongClick = { }))
                        }
                    }
                    Text("Çerçeve kalınlığı: ${item.frameWidth.toInt()} dp", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0f, 1f, 2f, 3f, 5f).forEach { value ->
                            TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(frameWidth = value); BlankCanvasStore.save(context, items) }) { Text(value.toInt().toString()) }
                        }
                    }
                    Text("Çerçeve rengi", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(0x558CB9E8, 0xFF70D8FF, 0xFFFFD166, 0xFFFF8A80, 0xFFB9F6CA, 0xFFFFFFFF).forEach { c ->
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Color(c)).border(1.dp, Color.Gray, RoundedCornerShape(7.dp))
                                .combinedClickable(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(frameColor = c); BlankCanvasStore.save(context, items) }, onLongClick = { }))
                        }
                    }
                    Text("Gölge: ${item.shadow.toInt()} dp", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0f, 4f, 8f, 12f, 18f, 24f).forEach { value ->
                            TextButton(onClick = { recordUndo()
                                val i = items.indexOfFirst { it.id == id }; if (i >= 0) items[i] = items[i].copy(shadow = value); BlankCanvasStore.save(context, items) }) { Text(value.toInt().toString()) }
                        }
                    }
                    Text("KATMAN VE İŞLEMLER", color = Color(0xFF8FCBFF), fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Katman sırası", fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                            if (i > 0) {
                                val value = items.removeAt(i)
                                items.add(i - 1, value)
                                BlankCanvasStore.save(context, items)
                            }
                        }) { Text("Bir katman arkaya") }
                        TextButton(onClick = {
                            recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                            if (i >= 0 && i < items.lastIndex) {
                                val value = items.removeAt(i)
                                items.add(i + 1, value)
                                BlankCanvasStore.save(context, items)
                            }
                        }) { Text("Bir katman öne") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                            if (i > 0) {
                                val value = items.removeAt(i)
                                items.add(0, value)
                                BlankCanvasStore.save(context, items)
                            }
                        }) { Text("En arkaya") }
                        TextButton(onClick = {
                            recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                            if (i >= 0 && i < items.lastIndex) {
                                val value = items.removeAt(i)
                                items.add(value)
                                BlankCanvasStore.save(context, items)
                            }
                        }) { Text("En öne") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val source = items.firstOrNull { it.id == id }
                            if (source != null) {
                                recordUndo()
                                val duplicate = source.copy(id = UUID.randomUUID().toString(),
                                    x = (source.x + .035f).coerceAtMost((1f - source.w).coerceAtLeast(0f)),
                                    y = (source.y + .035f).coerceAtMost((1f - source.h).coerceAtLeast(0f)))
                                items.add(duplicate)
                                BlankCanvasStore.save(context, items)
                                editing = duplicate.id
                            }
                        }) { Text("Çoğalt") }
                        TextButton(onClick = { recordUndo(); items.removeAll { it.id == id }; BlankCanvasStore.save(context, items); editing = null }) { Text("Bileşeni sil") }
                    }
                } }, confirmButton = { TextButton(onClick = {
                    recordUndo()
                                val i = items.indexOfFirst { it.id == id }
                    if (i >= 0) items[i] = items[i].copy(title = draftTitle, action = draftAction, htmlCode = draftHtml, cssCode = draftCss, jsCode = draftJs,
                        cardTitles = draftCardTitles.lines().map { it.trim() }.filter { it.isNotBlank() }.take(8).ifEmpty { listOf("Öne çıkan", "Yeni içerik", "Favoriler", "Keşfet") })
                    BlankCanvasStore.save(context, items); editing = null
                }) { Text("Kaydet") } }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Vazgeç") } })
        }
    }
}

private fun runBlankAction(context: android.content.Context, ui: UiCtx, item: BlankCanvasItem) {
    val action = item.action.trim()
    when {
        action.startsWith("url:", true) -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(action.substringAfter(":")))) }
        action.startsWith("page:", true) -> ui.go(action.substringAfter(":"))
        action.startsWith("app:", true) -> ui.apps.firstOrNull { it.pkg == action.substringAfter(":") }?.let { ui.open(it) }
        item.type == "app" || item.type == "shortcut" -> ui.apps.firstOrNull { it.pkg == action || it.label.equals(item.title, true) }?.let { ui.open(it) }
        item.type == "link" && action.startsWith("http", true) -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(action))) }
    }
}
