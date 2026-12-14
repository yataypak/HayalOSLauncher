@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hayalos.launcher

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.KeyEvent as AndroidKeyEvent
import android.webkit.CookieManager
import android.webkit.SafeBrowsingResponse
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

private val BrowserPanel = Color(0xF0141925)
private val BrowserAccent = Color(0xFF69D8C0)

/**
 * TV kumandası ve dokunmatik için WebView tarayıcısı.
 * Yalnızca kullanıcı "Oynatıcıda aç" düğmesine bastığında sayfada görünür
 * video öğesinin doğrudan HTTP(S) kaynağını HayTv Player'a aktarır.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun HayTvBrowserPage(
    onBack: () -> Unit,
    onPlayStream: (String) -> Unit
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var address by remember { mutableStateOf("https://www.google.com") }
    var currentUrl by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("WEB GEZGİNİ") }
    var progress by remember { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf("") }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pendingVideoUrl by remember { mutableStateOf("") }
    var showVideoDialog by remember { mutableStateOf(false) }
    val addressFocus = remember { FocusRequester() }

    fun navigate(raw: String) {
        val value = raw.trim()
        if (value.isBlank()) return
        val target = if (value.contains("://")) value else if (value.contains('.') && !value.contains(' ')) "https://$value" else "https://www.google.com/search?q=" + Uri.encode(value)
        val parsed = runCatching { Uri.parse(target) }.getOrNull()
        if (parsed?.scheme !in setOf("http", "https") || parsed.host.isNullOrBlank()) {
            errorText = "Yalnızca geçerli HTTP veya HTTPS adresleri açılabilir."
            return
        }
        errorText = ""
        address = target
        keyboard?.hide()
        focusManager.clearFocus()
        webView?.loadUrl(target)
    }

    BackHandler(enabled = true) {
        if (webView?.canGoBack() == true) webView?.goBack() else onBack()
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090D15)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(BrowserPanel)
                .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(15.dp))
                .padding(7.dp).focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrowserToolButton("Geri", Icons.Rounded.ArrowBack, enabled = canGoBack) { webView?.goBack() }
            BrowserToolButton("İleri", Icons.Rounded.ArrowForward, enabled = canGoForward) { webView?.goForward() }
            BrowserToolButton("Yenile", Icons.Rounded.Refresh) { webView?.reload() }
            BrowserToolButton("Ana sayfa", Icons.Rounded.Home) { navigate("https://www.google.com") }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).focusRequester(addressFocus),
                singleLine = true,
                label = { Text("Adres veya arama") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, keyboardType = KeyboardType.Uri),
                keyboardActions = KeyboardActions(onGo = { navigate(address) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = BrowserAccent, unfocusedBorderColor = Color.White.copy(alpha = .22f),
                    focusedLabelColor = BrowserAccent, unfocusedLabelColor = Color(0xFF9AA7B9),
                    cursorColor = BrowserAccent
                )
            )
            BrowserToolButton("Git", Icons.Rounded.Search) { navigate(address) }
            BrowserToolButton("Oynatıcıda aç", Icons.Rounded.PlayArrow) {
                val script = """
                    (function(){
                      const candidates=[...document.querySelectorAll('video')].map(v=>{
                        const r=v.getBoundingClientRect(),s=getComputedStyle(v);
                        const visible=r.width>80&&r.height>45&&s.display!=='none'&&s.visibility!=='hidden'&&Number(s.opacity||1)>.05;
                        const src=v.currentSrc||v.src||[...v.querySelectorAll('source')].map(x=>x.src).find(Boolean)||'';
                        return {src:src,visible:visible,area:r.width*r.height,ready:v.readyState};
                      }).filter(x=>x.visible&&x.src&&/^https?:\/\//i.test(x.src)).sort((a,b)=>b.area-a.area);
                      return JSON.stringify(candidates[0]||null);
                    })();
                """.trimIndent()
                webView?.evaluateJavascript(script) { raw ->
                    val decoded = runCatching {
                        val jsonText = org.json.JSONTokener(raw).nextValue() as? String
                        val obj = jsonText?.let(::org.json.JSONObject)
                        obj?.optString("src").orEmpty()
                    }.getOrDefault("")
                    if (decoded.startsWith("https://") || decoded.startsWith("http://")) {
                        pendingVideoUrl = decoded
                        showVideoDialog = true
                    } else errorText = "Sayfada doğrudan aktarılabilir, görünür bir video bulunamadı. DRM, blob ve korumalı akışlar desteklenmez."
                }
            }
        }
        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp), color = BrowserAccent, trackColor = Color.Transparent)
        } else Spacer(Modifier.height(2.dp))
        if (errorText.isNotBlank()) {
            Text(errorText, color = Color(0xFFFFB1A8), fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(pageTitle, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(currentUrl, color = Color(0xFF9AA7B9), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AndroidView(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(12.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    if (Build.VERSION.SDK_INT >= 26) settings.safeBrowsingEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                        override fun onReceivedTitle(view: WebView?, title: String?) { pageTitle = title?.takeIf { it.isNotBlank() } ?: "WEB GEZGİNİ" }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url ?: return true
                            return uri.scheme !in setOf("http", "https")
                        }
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (!url.isNullOrBlank()) { currentUrl = url; address = url }
                            errorText = ""
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) { currentUrl = url; address = url }
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
                            if (request?.isForMainFrame == true) errorText = "Sayfa açılamadı: ${error?.description ?: "ağ hatası"}"
                        }
                    }
                    setDownloadListener { url, _, _, _, _ ->
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            address = url
                            errorText = "İndirme bağlantısı algılandı. Dosya indirme bu tarayıcı sürümünde kapalı."
                        }
                    }
                    loadUrl("https://www.google.com")
                    webView = this
                }
            },
            update = { view -> if (webView !== view) webView = view }
        )
    }

    if (showVideoDialog) AlertDialog(
        onDismissRequest = { showVideoDialog = false },
        containerColor = BrowserPanel,
        title = { Text("HayTv Player'da aç", color = Color.White) },
        text = { Text("Sayfada görünür bir video kaynağı bulundu. Bu adresi HayTv Player'a göndermek istiyor musun?\n\n${pendingVideoUrl.take(180)}", color = Color(0xFFD3D9E4), fontSize = 12.sp) },
        confirmButton = {
            TextButton(onClick = { showVideoDialog = false; onPlayStream(pendingVideoUrl) }) { Text("Oynatıcıda aç", color = BrowserAccent) }
        },
        dismissButton = { TextButton(onClick = { showVideoDialog = false }) { Text("Vazgeç") } }
    )
}

@Composable
private fun BrowserToolButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(width = 42.dp, height = 42.dp).onFocusChanged { focused = it.isFocused },
        shape = RoundedCornerShape(10.dp),
        color = if (focused) BrowserAccent.copy(alpha = .22f) else Color.White.copy(alpha = .055f),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (focused) BrowserAccent else Color.White.copy(alpha = .10f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (focused) Color.White else Color(0xFFB8C5D6), modifier = Modifier.size(19.dp))
        }
    }
}
