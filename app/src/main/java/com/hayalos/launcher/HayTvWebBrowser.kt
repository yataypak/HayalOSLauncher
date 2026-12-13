package com.hayalos.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

private class HayTvWebBridge(private val onMediaFound: (String) -> Unit) {
    @JavascriptInterface
    fun onMediaFound(url: String) {
        if (url.length !in 1..8192) return
        val parsed = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return
        val scheme = parsed.scheme?.lowercase()
        if (scheme == "https" || scheme == "http") onMediaFound.invoke(url)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun HayTvWebBrowserPage(onBack: () -> Unit, onOpenInPlayer: (String) -> Unit) {
    val context = LocalContext.current
    var address by remember { mutableStateOf("https://www.google.com") }
    var currentUrl by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("HayTv Web") }
    var detectedMedia by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var quickMenu by remember { mutableStateOf(false) }
    var videoControlMode by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val bg = Color(0xFF080A12)
    val panel = Color(0xE8171A27)
    val accent = Color(0xFF9A67F5)

    // SPA sitelerinde video öğesi sayfa yüklendikten sonra eklenebilir.
    LaunchedEffect(webView, detectedMedia) {
        val activeView = webView ?: return@LaunchedEffect
        while (detectedMedia.isBlank()) {
            activeView.evaluateJavascript(
                "(function(){var vs=Array.from(document.querySelectorAll('video'));var v=vs.find(function(x){return !!(x.currentSrc||x.src);});if(v&&window.HayTvBridge){window.HayTvBridge.onMediaFound(v.currentSrc||v.src);}})();",
                null
            )
            delay(2000)
        }
    }

    DisposableEffect(webView) {
        val viewToDispose = webView
        onDispose {
            viewToDispose?.apply {
                stopLoading()
                loadUrl("about:blank")
                removeJavascriptInterface("HayTvBridge")
                webChromeClient = null
                webViewClient = WebViewClient()
                destroy()
            }
            if (webView === viewToDispose) webView = null
        }
    }

    fun normalizeUrl(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return "https://www.google.com"
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return trimmed
        if (!trimmed.contains(" ") && trimmed.contains(".")) return "https://$trimmed"
        return "https://www.google.com/search?q=" + android.net.Uri.encode(trimmed)
    }

    BackHandler(enabled = true) {
        when {
            quickMenu -> quickMenu = false
            webView?.canGoBack() == true -> webView?.goBack()
            else -> onBack()
        }
    }

    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(bg).onPreviewKeyEvent { event ->
            val native = event.nativeKeyEvent
            if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.DirectionCenter) && native.repeatCount >= 1) {
                quickMenu = true
                true
            } else if (videoControlMode && event.type == KeyEventType.KeyDown) {
                when (event.key) {
                    Key.DirectionLeft -> { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.currentTime=Math.max(0,v.currentTime-10);})();", null); true }
                    Key.DirectionRight -> { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.currentTime=Math.min(v.duration||1e12,v.currentTime+10);})();", null); true }
                    Key.DirectionUp -> { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.volume=Math.min(1,v.volume+.1);})();", null); true }
                    Key.DirectionDown -> { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.volume=Math.max(0,v.volume-.1);})();", null); true }
                    Key.Enter, Key.DirectionCenter -> { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){if(v.paused)v.play();else v.pause();}})();", null); true }
                    else -> false
                }
            } else false
        }) {
            Row(
                Modifier.fillMaxWidth().background(panel).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { if (webView?.canGoBack() == true) webView?.goBack() else onBack() }) {
                    Icon(Icons.Rounded.ArrowBack, "Geri", tint = Color.White)
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    label = { Text("Adres veya ara", color = Color.LightGray) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = {
                        val target = normalizeUrl(address)
                        address = target
                        webView?.loadUrl(target)
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(.22f),
                        cursorColor = Color.White
                    )
                )
                IconButton(onClick = {
                    val target = normalizeUrl(address)
                    address = target
                    webView?.loadUrl(target)
                }) { Icon(Icons.Rounded.ArrowForward, "Git", tint = Color.White) }
                IconButton(onClick = { quickMenu = true }) { Icon(Icons.Rounded.MoreVert, "Hızlı menü", tint = Color.White) }
            }
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF121522)).padding(horizontal = 16.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(13.dp), color = accent, strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Language, null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(7.dp))
                Text(pageTitle, color = Color.White, fontSize = 11.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Text(currentUrl, color = Color(0xFF9EA4B8), fontSize = 9.sp, maxLines = 1)
            }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth().focusable(),
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        settings.loadsImagesAutomatically = true
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        isFocusable = true
                        isFocusableInTouchMode = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                pageTitle = title?.take(100).orEmpty().ifBlank { "HayTv Web" }
                            }
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loading = newProgress < 100
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            override fun onPageFinished(view: WebView?, url: String?) {
                                currentUrl = url.orEmpty()
                                if (address != currentUrl) address = currentUrl
                                view?.evaluateJavascript(
                                    "(function(){var v=document.querySelector('video');if(v){var s=v.currentSrc||v.src;if(s&&window.HayTvBridge)window.HayTvBridge.onMediaFound(s);}})();",
                                    null
                                )
                            }
                        }
                        addJavascriptInterface(HayTvWebBridge { found -> detectedMedia = found }, "HayTvBridge")
                        loadUrl("https://www.google.com")
                        webView = this
                    }
                },
                update = { webView = it }
            )
            if (detectedMedia.isNotBlank()) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF171B29)).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.VideoLibrary, null, tint = Color(0xFF8BE0B1))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sayfada video akışı algılandı", color = Color.White, fontSize = 12.sp)
                        Text(detectedMedia, color = Color(0xFFADB4C8), fontSize = 9.sp, maxLines = 1)
                    }
                    TextButton(onClick = {
                        val stream = detectedMedia
                        detectedMedia = ""
                        onOpenInPlayer(stream)
                    }) { Text("Player'da oynat", color = Color(0xFFB99BFF)) }
                    IconButton(onClick = { detectedMedia = "" }) {
                        Icon(Icons.Rounded.Close, "Kapat", tint = Color.LightGray)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().background(panel).padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (videoControlMode) "Video modu: OK oynat/duraklat • Sağ/sol 10 sn • Yukarı/aşağı ses" else "Kumanda: OK seç • Geri önceki sayfa • Uzun OK hızlı menü", color = Color(0xFFB8BDCE), fontSize = 10.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { videoControlMode = !videoControlMode }) { Text(if (videoControlMode) "Video modu açık" else "Video modu", color = Color.White) }
                TextButton(onClick = { webView?.reload() }) { Text("Yenile", color = Color.White) }
                TextButton(onClick = { webView?.loadUrl("https://www.google.com"); address = "https://www.google.com" }) { Text("Ana sayfa", color = Color.White) }
            }
        }
        if (quickMenu) {
            AlertDialog(
                onDismissRequest = { quickMenu = false },
                containerColor = Color(0xFF171522),
                title = { Text("HayTv Web • Hızlı Menü", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TextButton(onClick = { videoControlMode = !videoControlMode; quickMenu = false }) { Text(if (videoControlMode) "Video kumanda modunu kapat" else "Video kumanda modunu aç") }
                        TextButton(onClick = { webView?.reload(); quickMenu = false }) { Text("Sayfayı yenile") }
                        TextButton(onClick = { webView?.goBack(); quickMenu = false }) { Text("Önceki sayfa") }
                        TextButton(onClick = { webView?.goForward(); quickMenu = false }) { Text("Sonraki sayfa") }
                        TextButton(onClick = { webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){v.controls=true;v.requestFullscreen&&v.requestFullscreen();}})();", null); quickMenu = false }) { Text("Sayfa videosunu tam ekran yap") }
                        TextButton(onClick = {
                            webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){var s=v.currentSrc||v.src;if(s&&window.HayTvBridge)window.HayTvBridge.onMediaFound(s);}})();", null)
                            quickMenu = false
                        }) { Text("Açık video akışını algıla") }
                    }
                },
                confirmButton = { TextButton(onClick = { quickMenu = false }) { Text("Kapat") } }
            )
        }
    }
}
