package com.hayalos.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.content.pm.PackageManager
import android.widget.Toast
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun PhoneEditCenterPage(onBack: () -> Unit, onOpenMedia: (String) -> Unit = {}) {
    val context = LocalContext.current
    val theme = LocalTheme.current
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600
    val uiScope = rememberCoroutineScope()
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onOpenMedia(uri.toString())
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            if (mime.startsWith("video/") || mime.startsWith("audio/") || HayBookLibrary.isBookUri(context,uri)) onOpenMedia(uri.toString())
            else runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Dosyayı aç")) }
                .onFailure { Toast.makeText(context, "Bu dosya türünü açacak uygulama bulunamadı.", Toast.LENGTH_SHORT).show() }
        }
    }
    var connectionUrl by remember { mutableStateOf(HayTvPhoneRemote.currentConnectionUrl()) }
    var errorMessage by remember { mutableStateOf("") }
    var pairingPin by remember { mutableStateOf(HayTvPhoneRemote.currentPairingPin()) }
    val discoveredDevices by HayCastDiscovery.peers.collectAsState()
    val discoveryStatus by HayCastDiscovery.status.collectAsState()
    DisposableEffect(Unit) { onDispose { HayCastDiscovery.stopScan() } }
    var pendingPairings by remember { mutableStateOf<List<HayCastPairingRequest>>(emptyList()) }
    var pairedDevices by remember { mutableStateOf(HayTvPhoneRemote.pairedDevices()) }
    var editingDevice by remember { mutableStateOf<HayCastPairedDevice?>(null) }
    var relayUrl by remember { mutableStateOf(HayCastRelayClient.currentPairingUrl()) }
    var relayStatus by remember { mutableStateOf(HayCastRelayClient.status()) }
    var relayRunning by remember { mutableStateOf(HayCastRelayClient.isConnected()) }
    var allowLivePreview by remember { mutableStateOf(true) }
    var previewQuality by remember { mutableStateOf(62f) }
    var previewInterval by remember { mutableStateOf(2f) }
    var bleStatus by remember { mutableStateOf(HayCastBleBridge.status()) }
    var bleRunning by remember { mutableStateOf(HayCastBleBridge.isRunning()) }
    var microphoneEnabled by remember { mutableStateOf(false) }
    var systemAudioEnabled by remember { mutableStateOf(false) }
    var captureRunning by remember { mutableStateOf(HayCastCaptureService.isRecording(context)) }
    var captureStatus by remember { mutableStateOf(if (captureRunning) "Ekran kaydı sürüyor." else "Henüz kayıt başlatılmadı.") }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        microphoneEnabled = granted
        if (!granted) captureStatus = "Mikrofon izni verilmedi; sessiz ekran kaydı yine kullanılabilir."
    }
    val systemAudioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        systemAudioEnabled = granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        if (!granted) captureStatus = "Sistem sesi için ses yakalama izni verilmedi."
    }
    val projectionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            runCatching {
                HayCastCaptureService.start(context, result.resultCode, data, microphoneEnabled, systemAudioEnabled)
            }.onSuccess {
                captureRunning = true
                captureStatus = if (microphoneEnabled) "Ekran ve mikrofon kaydı başlatıldı." else "Ekran kaydı başlatıldı."
            }.onFailure {
                captureStatus = it.message ?: "Ekran kaydı başlatılamadı."
            }
        } else {
            captureStatus = "Ekran kaydı için sistem izni verilmedi."
        }
    }
    val blePermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            bleStatus = HayCastBleBridge.start(context)
            bleRunning = HayCastBleBridge.isRunning()
        } else {
            bleStatus = "BLE için Bluetooth yayın ve bağlantı izinleri verilmedi."
        }
    }
    val volumeFocus = remember { FocusRequester() }
    val qrBitmap = remember(connectionUrl) {
        if (connectionUrl.isBlank()) null else runCatching { HayTvPhoneRemote.qrCode(connectionUrl, 480) }.getOrNull()
    }
    val relayQrBitmap = remember(relayUrl) {
        if (relayUrl.isBlank()) null else runCatching { HayTvPhoneRemote.qrCode(relayUrl, 360) }.getOrNull()
    }

    LaunchedEffect(Unit) {
        launch {
            HayTvPhoneRemote.pairingRequests.collect { request ->
                pendingPairings = (pendingPairings + request).distinctBy { it.id }
            }
        }
        while (true) {
            pairedDevices = HayTvPhoneRemote.pairedDevices()
            val currentPending = HayTvPhoneRemote.pendingPairings()
            val currentPendingIds = currentPending.map { it.id }.toSet()
            pendingPairings = (pendingPairings.filter { it.id in currentPendingIds } + currentPending).distinctBy { it.id }
            relayRunning = HayCastRelayClient.isConnected()
            relayStatus = HayTvPhoneRemote.relayStatus()
            connectionUrl = HayTvPhoneRemote.currentConnectionUrl()
            pairingPin = HayTvPhoneRemote.currentPairingPin()
            relayUrl = HayCastRelayClient.currentPairingUrl()
            delay(1200)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "haycast") {
    Column(
        Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).verticalScroll(rememberHayalScrollState("haycast_scroll")).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("HayCast", "Kumanda, cihazlar, ekran paylaşımı ve dosyalar", onBack)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { mediaPicker.launch(arrayOf("video/*", "audio/*")) }, modifier = Modifier.weight(1f)) { Text("Video / müzik aç") }
            OutlinedButton(onClick = { documentPicker.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) { Text("Dosyalar / USB") }
        }
        Text("Yerel ve USB dosyalarını Android dosya seçicisinden aç. Video ve müzik HayPlayer ile oynatılır.", color = homeMuted(LocalTheme.current), fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Column(
                Modifier.weight(1f).background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("HAYCAST EŞLEŞTİRME", color = if (theme.isArtReferenceTheme()) homeInk(theme) else homeCardOutline(theme), fontSize = 11.sp, fontFamily = artTitleFont(theme), fontWeight = FontWeight.Bold)
                Text(
                    if (connectionUrl.isBlank()) "Bağlantı kapalı. QR kod oluşturmak için başlat." else "HayCast hazır. Telefon kamerasıyla QR kodu okut.",
                    color = homeInk(theme), fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Telefon ve TV aynı Wi-Fi veya yerel Ethernet ağına bağlı olmalı. VPN adresleri eşleştirme için kullanılmaz. QR ve PIN 10 dakika geçerlidir. İnternet rölesi isteğe bağlıdır.",
                    color = homeMuted(theme), fontSize = 12.sp
                )
                if (pairingPin.isNotBlank() && connectionUrl.isNotBlank()) {
                    Text("Eşleştirme PIN’i", color = homeMuted(theme), fontSize = 11.sp)
                    Text(pairingPin, color = homeInk(theme), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(connectionUrl.substringBefore("?").trimEnd('/') + "/pair", color = homeMuted(theme), fontSize = 11.sp)
                    Text("PIN ve QR 10 dakika geçerlidir. Yerel HTTP kumanda içindir; uygulama kurmak için aşağıdaki HTTPS PWA QR kodunu kullan.", color = homeMuted(theme), fontSize = 11.sp)
                }
                if (errorMessage.isNotBlank()) Text(errorMessage, color = Color(0xFFFF9B9B), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        errorMessage = ""
                        pendingPairings = emptyList()
                        runCatching {
                            HayTvPhoneRemote.stop()
                            HayCastRelayClient.stop()
                            relayUrl = ""
                            relayRunning = false
                            relayStatus = HayCastRelayClient.status()
                            HayTvPhoneRemote.configureTransferStore(context.cacheDir)
                            HayTvPhoneRemote.start(context).first
                        }.onSuccess {
                            connectionUrl = it
                        }.onFailure {
                            connectionUrl = ""
                            errorMessage = it.message ?: "HayCast bağlantısı başlatılamadı."
                        }
                    }) {
                        Text(if (connectionUrl.isBlank()) "HayCast'ı Başlat" else "QR Kodunu Yenile")
                    }
                    OutlinedButton(onClick = {
                        HayTvPhoneRemote.stop()
                        HayCastRelayClient.stop()
                        relayUrl = ""
                        relayRunning = false
                        relayStatus = HayCastRelayClient.status()
                        connectionUrl = ""
                        pendingPairings = emptyList()
                        errorMessage = ""
                    }, enabled = connectionUrl.isNotBlank()) {
                        Text("Bağlantıyı Kapat")
                    }
                }
            }
            Column(
                Modifier.size(if (compact) 116.dp else 220.dp).background(Color.White, RoundedCornerShape(18.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        qrBitmap.asImageBitmap(),
                        contentDescription = "HayCast güvenli telefon eşleştirme QR kodu",
                        modifier = Modifier.size(if (compact) 96.dp else 190.dp)
                    )
                } else {
                    Text("QR", color = Color(0xFF25334A), fontSize = if (compact) 25.sp else 42.sp, fontWeight = FontWeight.Black)
                    Text("HayCast başlatılınca burada görünür", color = Color(0xFF52627A), fontSize = 10.sp)
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("YEREL AĞ • CİHAZ KEŞFİ", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Aynı ağdaki HayCast cihazlarını ara. Bağlanmak için karşı cihazın PIN’i ve onayı gerekir.", color = homeMuted(theme), fontSize = 12.sp)
            Text(discoveryStatus, color = homeInk(theme), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { HayCastDiscovery.scan(context) }) { Text("Cihazları ara") }
                OutlinedButton(onClick = { HayCastDiscovery.stopScan() }) { Text("Aramayı durdur") }
            }
            discoveredDevices.forEach { peer ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(peer.name, color = homeInk(theme), fontWeight = FontWeight.SemiBold)
                        Text(peer.host + ":" + peer.port, color = homeMuted(theme), fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(peer.pairingUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { errorMessage = "Eşleştirme sayfasını açacak tarayıcı bulunamadı." }
                    }) { Text("PIN ile bağlan") }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("GÜVENLİ HTTPS • CLOUDFLARE İNTERNET RÖLESİ", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("TV ile telefon farklı Wi-Fi ağlarında veya mobil internetteyken de bağlantı kurabilmek için HTTPS rölesi. QR kodu 10 dakika geçerlidir; her telefon/tablet ayrı istek ve izinlerle eşleştirilir.", color = homeMuted(theme), fontSize = 11.sp, lineHeight = 17.sp)
            Text(relayStatus, color = if (relayRunning) Color(0xFF8FE0B0) else Color(0xFFD4DFEF), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    HayTvPhoneRemote.enableRelay(context)
                    relayStatus = "HTTPS rölesi başlatılıyor…"
                }, enabled = connectionUrl.isNotBlank() && !relayRunning) { Text("HTTPS / PWA Kurulum QR Oluştur") }
                OutlinedButton(onClick = {
                    HayTvPhoneRemote.disableRelay()
                    relayUrl = ""
                    relayRunning = false
                    relayStatus = HayCastRelayClient.status()
                }, enabled = connectionUrl.isNotBlank()) { Text("Röleyi Kapat") }
            }
            if (relayUrl.isNotBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (relayQrBitmap != null) Image(relayQrBitmap.asImageBitmap(), contentDescription = "HayCast HTTPS röle eşleştirme QR kodu", modifier = Modifier.size(150.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PWA KURULUM QR KODU • HTTPS", color = homeInk(theme), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(relayUrl, color = homeMuted(theme), fontSize = 9.sp, lineHeight = 12.sp)
                        OutlinedButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("HayCast HTTPS röle", relayUrl))
                            Toast.makeText(context, "HTTPS bağlantısı kopyalandı.", Toast.LENGTH_SHORT).show()
                        }) { Text("HTTPS adresini kopyala") }
                    }
                }
            }
            Text("Not: Dosyalar HTTPS üzerinden parça parça aktarılır. DRM koruması, Android izinleri ve desteklenmeyen Bluetooth donanımı aşılamaz; çok yavaş ağlarda uzun aktarımlar kesilebilir.", color = homeMuted(theme), fontSize = 10.sp, lineHeight = 15.sp)
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("BLUETOOTH • BLE CİHAZ KEŞFİ", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "Önce HTTPS rölesini başlat, sonra telefon TV'yi BLE üzerinden keşfedebilir. Bağlantı adresi ve eşleştirme kodu yalnızca Bluetooth üzerinden şifreli eşleştirilmiş telefona verilir. BLE kumanda izni vermez; web oturumu yine TV'de ayrıca onaylanır. TV donanımı BLE peripheral yayınını desteklemelidir.",
                color = homeMuted(theme), fontSize = 11.sp, lineHeight = 17.sp
            )
            Text(bleStatus, color = if (bleRunning) Color(0xFF8FE0B0) else Color(0xFFD4DFEF), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val needed = HayCastBleBridge.requiredRuntimePermissions()
                    if (needed.isEmpty() || HayCastBleBridge.hasPermissions(context)) {
                        bleStatus = HayCastBleBridge.start(context)
                        bleRunning = HayCastBleBridge.isRunning()
                    } else {
                        blePermissionLauncher.launch(needed)
                    }
                }) { Text(if (bleRunning) "BLE Durumunu Yenile" else "BLE Keşfini Başlat") }
                OutlinedButton(onClick = {
                    HayCastBleBridge.stop()
                    bleRunning = false
                    bleStatus = HayCastBleBridge.status()
                }, enabled = bleRunning) { Text("BLE'yi Kapat") }
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                Text("Bu Android sürümünde BLE izinleri sistem tarafından farklı yönetilir.", color = homeMuted(theme), fontSize = 10.sp)
            }
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text("GERÇEK EKRAN KAYDI • MEDIAPROJECTION", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "Bu özellik Android'in kendi ekran paylaşımı onay penceresini açar. Onay verildiğinde TV ekranı MP4 olarak kaydedilir. Güvenli/DRM pencereleri Android tarafından siyah gösterilebilir.",
                color = homeMuted(theme), fontSize = 11.sp, lineHeight = 17.sp
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Mikrofon sesini videoya ekle", color = homeInk(theme), fontSize = 13.sp)
                    Text("Açarsan Android ayrıca mikrofon izni ister.", color = homeMuted(theme), fontSize = 10.sp)
                }
                Switch(checked = microphoneEnabled, onCheckedChange = { enabled ->
                    if (!enabled) {
                        microphoneEnabled = false
                    } else if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        microphoneEnabled = true
                    } else {
                        microphonePermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Desteklenen uygulamaların sistem sesini yakala", color = homeInk(theme), fontSize = 13.sp)
                    Text("Android 10+; kaynak uygulama ses yakalamaya izin vermelidir. Ayrı WAV dosyası oluşturulur.", color = homeMuted(theme), fontSize = 10.sp)
                }
                Switch(
                    checked = systemAudioEnabled,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                    onCheckedChange = { enabled ->
                        if (!enabled) systemAudioEnabled = false
                        else if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            systemAudioEnabled = true
                        } else systemAudioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                )
            }
            Text(captureStatus, color = if (captureRunning) Color(0xFF8FE0B0) else Color(0xFFD4DFEF), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    projectionLauncher.launch(manager.createScreenCaptureIntent())
                }, enabled = !captureRunning) { Text("Ekran Kaydını Başlat") }
                OutlinedButton(onClick = {
                    HayCastCaptureService.stop(context)
                    captureRunning = false
                    captureStatus = "Ekran kaydı durduruldu. Son kayıt: " + HayCastCaptureService.lastRecording(context).substringAfterLast('/')
                }, enabled = captureRunning) { Text("Kaydı Durdur") }
            }
            Text("Video MP4, mikrofon sesi seçilirse videoya eklenir. Desteklenen uygulamaların sistem sesi ayrı WAV dosyasına kaydedilir; DRM, telefon görüşmeleri ve ses yakalamayı engelleyen uygulamalar kaydedilemez.", color = homeMuted(theme), fontSize = 10.sp, lineHeight = 15.sp)
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("HAYCAST GÖRÜNTÜ VE KUMANDA AYARLARI", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Canlı ekran önizlemesi", color = homeInk(theme), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Telefon panelinde TV ekranının otomatik yenilenmesini sağlar.", color = homeMuted(theme), fontSize = 11.sp)
                }
                Switch(checked = allowLivePreview, onCheckedChange = { allowLivePreview = it })
            }
            Text("Görüntü kalitesi: ${previewQuality.toInt()}%", color = homeInk(theme), fontSize = 12.sp)
            Slider(value = previewQuality, onValueChange = { previewQuality = it }, valueRange = 35f..85f, enabled = allowLivePreview)
            Text("Yenileme aralığı: ${previewInterval.toInt()} sn", color = homeInk(theme), fontSize = 12.sp)
            Slider(value = previewInterval, onValueChange = { previewInterval = it }, valueRange = 1f..8f, steps = 6, enabled = allowLivePreview)
            Text("DRM korumalı içerikler Android tarafından gizlenebilir.", color = homeMuted(theme), fontSize = 10.sp)
        }
        if (connectionUrl.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(connectionUrl, color = homeMuted(theme), fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("HayCast bağlantısı", connectionUrl))
                    Toast.makeText(context, "Güvenli HayCast bağlantısı kopyalandı.", Toast.LENGTH_SHORT).show()
                }) { Text("Adres + QR anahtarını kopyala") }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("BAĞLANTI İZİNLERİ", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "Telefon QR kodunu açtığında TV'de izin onayı görünür. Temel kumanda, ekran görüntüsü, uygulamalar, Player kontrolü, içerik seçimi ve medya aktarımını ayrı ayrı açabilirsin. İzin vermediğin özellikler telefonda kullanılamaz.",
                color = homeMuted(theme), fontSize = 12.sp, lineHeight = 19.sp
            )
            Text(
                "Güvenlik: Her QR yenilemede eski erişim anahtarı iptal edilir. Bağlantıyı kapatmak aktif oturumu ve erişim izinlerini sonlandırır. Blank Studio bağlantısı bu merkezden bağımsızdır.",
                color = homeMuted(theme), fontSize = 11.sp, lineHeight = 17.sp
            )
        }
        Column(
            Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).artFrame(theme).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("EŞLEŞTİRİLMİŞ CİHAZLAR", color = homeCardOutline(theme), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (pairedDevices.isEmpty()) {
                Text("Henüz izin verilmiş telefon veya tablet yok.", color = homeMuted(theme), fontSize = 12.sp)
            } else {
                pairedDevices.forEach { device ->
                    Row(
                        Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme), RoundedCornerShape(10.dp)).border(1.dp, hayalOutline(theme), RoundedCornerShape(10.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(device.deviceName + if (device.isRelay) " • HTTPS" else " • Yerel ağ", color = homeInk(theme), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("İzinler: " + device.scopes.sorted().joinToString(", "), color = homeMuted(theme), fontSize = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(onClick = { editingDevice = device }) { Text("İzinleri düzenle") }
                            TextButton(onClick = {
                                HayTvPhoneRemote.revokePairedDevice(device.id)
                                pairedDevices = HayTvPhoneRemote.pairedDevices()
                            }) { Text("İzni kaldır") }
                        }
                    }
                }
            }
            Text("Bir cihazın iznini kaldırmak yalnızca o cihazın bağlantısını kapatır; diğer eşleştirilmiş cihazlar çalışmaya devam eder.", color = homeMuted(theme), fontSize = 10.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.height(4.dp))
    }

    editingDevice?.let { device ->
        var allowRemote by remember(device.id) { mutableStateOf("remote" in device.scopes) }
        var allowScreen by remember(device.id) { mutableStateOf("screen" in device.scopes) }
        var allowApps by remember(device.id) { mutableStateOf("apps" in device.scopes) }
        var allowPlayer by remember(device.id) { mutableStateOf("player" in device.scopes) }
        var allowContent by remember(device.id) { mutableStateOf("content" in device.scopes) }
        var allowMedia by remember(device.id) { mutableStateOf("media" in device.scopes) }
        HayalDialogFocusGuard("haycast_edit_${device.id}")
        AlertDialog(
            onDismissRequest = { editingDevice = null },
            title = { Text("Cihaz izinlerini düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(device.deviceName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    listOf(
                        "remote" to ("Temel kumanda" to allowRemote),
                        "screen" to ("Ekran önizleme" to allowScreen),
                        "apps" to ("Uygulamalar" to allowApps),
                        "player" to ("Player kontrolü" to allowPlayer),
                        "content" to ("İçerik seçimi" to allowContent),
                        "media" to ("Dosya ve medya aktarımı" to allowMedia)
                    ).forEach { (scope, entry) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = entry.second,
                                onCheckedChange = { checked ->
                                    when (scope) {
                                        "remote" -> allowRemote = checked
                                        "screen" -> allowScreen = checked
                                        "apps" -> allowApps = checked
                                        "player" -> allowPlayer = checked
                                        "content" -> allowContent = checked
                                        "media" -> allowMedia = checked
                                    }
                                }
                            )
                            Text(entry.first, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val scopes = buildSet {
                        if (allowRemote) add("remote")
                        if (allowScreen) add("screen")
                        if (allowApps) add("apps")
                        if (allowPlayer) add("player")
                        if (allowContent) add("content")
                        if (allowMedia) add("media")
                    }
                    if (scopes.isEmpty()) {
                        Toast.makeText(context, "En az bir izin açık kalmalı. Cihazı tamamen kapatmak için iznini kaldır.", Toast.LENGTH_LONG).show()
                    } else {
                        uiScope.launch {
                            val updated = withContext(Dispatchers.IO) {
                                HayTvPhoneRemote.updatePairedDeviceScopes(device.id, scopes)
                            }
                            if (updated) {
                                pairedDevices = HayTvPhoneRemote.pairedDevices()
                                editingDevice = null
                                Toast.makeText(context, "Cihaz izinleri güncellendi.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Cihaz izinleri güncellenemedi. HTTPS bağlantısını kontrol et.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editingDevice = null }) { Text("Vazgeç") }
            }
        )
    }

    pendingPairings.firstOrNull()?.let { pairing ->
        val deviceName = pairing.deviceName
        var allowRemote by remember(pairing.id) { mutableStateOf(true) }
        var allowScreen by remember(pairing.id) { mutableStateOf(false) }
        var allowApps by remember(pairing.id) { mutableStateOf(false) }
        var allowPlayer by remember(pairing.id) { mutableStateOf(false) }
        var allowContent by remember(pairing.id) { mutableStateOf(false) }
        var allowMedia by remember(pairing.id) { mutableStateOf(false) }
        HayalDialogFocusGuard("haycast_pair_${pairing.id}")
        AlertDialog(
            onDismissRequest = {
                HayTvPhoneRemote.rejectPairing(pairing.id)
                pendingPairings = pendingPairings.filterNot { it.id == pairing.id }
            },
            title = { Text("HayCast cihaz bağlantı izinleri") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("$deviceName cihazı bağlanmak istiyor. Yalnızca gerekli izinleri aç.", fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowRemote, onCheckedChange = { allowRemote = it })
                        Text("Temel kumanda ve metin girişi", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowScreen, onCheckedChange = { allowScreen = it })
                        Text("TV ekran görüntüsünü paylaşma", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowApps, onCheckedChange = { allowApps = it })
                        Text("Uygulamalar ve son uygulamalar", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowPlayer, onCheckedChange = { allowPlayer = it })
                        Text("Player kontrolleri ve durum bilgisi", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowContent, onCheckedChange = { allowContent = it })
                        Text("TV içerik listesini görme ve seçme", fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = allowMedia, onCheckedChange = { allowMedia = it })
                        Text("Telefon bağlantısı ve dosya aktarımı", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val scopes = buildSet {
                        if (allowRemote) add("remote")
                        if (allowScreen) add("screen")
                        if (allowApps) add("apps")
                        if (allowPlayer) add("player")
                        if (allowContent) add("content")
                        if (allowMedia) add("media")
                    }
                    if (scopes.isEmpty()) {
                        HayTvPhoneRemote.rejectPairing(pairing.id)
                    } else {
                        HayTvPhoneRemote.approvePairing(pairing.id, scopes)
                    }
                    pendingPairings = pendingPairings.filterNot { it.id == pairing.id }
                }) { Text("Seçilen izinlerle bağlan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    HayTvPhoneRemote.rejectPairing(pairing.id)
                    pendingPairings = pendingPairings.filterNot { it.id == pairing.id }
                }) { Text("Reddet") }
            }
        )
    }
    }
}
