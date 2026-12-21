package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class UpdateNoteGroup(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val lines: List<String>
)

private fun updateNoteGroups(body: String): List<UpdateNoteGroup> {
    val buckets = linkedMapOf(
        "Yenilikler" to mutableListOf<String>(),
        "Eklenenler" to mutableListOf<String>(),
        "Hata düzeltmeleri" to mutableListOf<String>(),
        "İyileştirmeler" to mutableListOf<String>()
    )
    var active = "Yenilikler"
    body.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
        val heading = line.trimStart('#', '-', '*', ' ').lowercase(Locale.ROOT)
        active = when {
            heading.contains("hata") || heading.contains("bug") || heading.contains("crash") -> "Hata düzeltmeleri"
            heading.contains("eklenen") || heading.contains("added") || heading.contains("yeni özellik") -> "Eklenenler"
            heading.contains("iyileştir") || heading.contains("performans") || heading.contains("improve") -> "İyileştirmeler"
            heading.contains("yenilik") || heading.contains("what's new") || heading.contains("değişiklik") -> "Yenilikler"
            else -> active
        }
        if (!line.startsWith("#") && !line.startsWith("**") &&
            !line.startsWith("Sürüm:", true) && !line.startsWith("Kaynak commit:", true) &&
            !line.startsWith("https://github.com/", true) && line !in setOf("---", "***", "___")) {
            val clean = line.removePrefix("- ").removePrefix("• ").trim()
            if (clean.isNotBlank() && clean !in buckets.getValue(active)) buckets.getValue(active).add(clean)
        }
    }
    val icons = mapOf(
        "Yenilikler" to Icons.Rounded.SystemUpdate,
        "Eklenenler" to Icons.Rounded.CheckCircle,
        "Hata düzeltmeleri" to Icons.Rounded.BugReport,
        "İyileştirmeler" to Icons.Rounded.Refresh
    )
    return buckets.mapNotNull { (title, lines) ->
        if (lines.isEmpty()) null else UpdateNoteGroup(title, icons.getValue(title), lines)
    }
}

private fun updateDateLabel(raw: String): String {
    if (raw.isBlank()) return "Tarih belirtilmemiş"
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(raw) ?: return@runCatching "Tarih belirtilmemiş"
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(date)
    }.getOrDefault("Tarih belirtilmemiş")
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val hues = LocalTheme.current.hues

    var refreshKey by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(true) }
    var check by remember { mutableStateOf<HayalUpdateCheck?>(null) }
    var lastCheck by remember { mutableLongStateOf(prefs.getLong("last_check_time", 0L)) }
    var installing by remember { mutableStateOf(false) }
    var installProgress by remember { mutableIntStateOf(0) }
    var installState by remember { mutableStateOf(prefs.getString("install_state", "").orEmpty()) }
    var installMessage by remember { mutableStateOf(prefs.getString("install_message", "").orEmpty()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var externalId by remember { mutableLongStateOf(prefs.getLong("external_apk_download_id", -1L)) }
    var externalProgress by remember { mutableIntStateOf(0) }
    var externalState by remember { mutableStateOf("none") }
    var externalMessage by remember { mutableStateOf("") }
    val transfer by HayalUpdaterEngine.transfer.collectAsState()
    var exportRelease by remember { mutableStateOf<HayalUpdateRelease?>(null) }
    fun exportApk(targetRelease: HayalUpdateRelease, uri: Uri?) {
        externalState = "downloading"
        externalProgress = 0
        externalMessage = "APK güvenli indirme motoruyla hazırlanıyor."
        scope.launch {
            try {
                val result = HayalUpdaterEngine.saveVerifiedApk(context, targetRelease, uri) { percent ->
                    scope.launch { externalProgress = percent }
                }
                externalState = "completed"
                externalMessage = result
                Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (error: Exception) {
                externalState = "failed"
                externalMessage = error.message ?: "APK kaydedilemedi."
                Toast.makeText(context, externalMessage, Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")) { uri ->
        val selected = exportRelease
        exportRelease = null
        if (uri != null && selected != null) exportApk(selected, uri)
    }
    var shareConsent by remember { mutableStateOf(HayalDiagnostics.shareConsent(context)) }
    var autoCheck by remember { mutableStateOf(prefs.getBoolean("auto_check", true)) }
    var startupCheck by remember { mutableStateOf(prefs.getBoolean("check_on_startup", true)) }
    var wifiOnly by remember { mutableStateOf(HayalUpdateManager.wifiOnly(context)) }
    var notifications by remember { mutableStateOf(HayalUpdateManager.notificationsEnabled(context)) }
    var contentChecking by remember { mutableStateOf(false) }
    var contentMessage by remember { mutableStateOf("İçerik katalogları henüz kontrol edilmedi.") }
    var contentLastCheck by remember { mutableLongStateOf(RemoteContentUpdates.lastCheck(context)) }

    LaunchedEffect(refreshKey) {
        checking = true
        check = withContext(Dispatchers.IO) { HayalUpdateManager.checkForUpdate(context, forceRefresh = refreshKey > 0) }
        lastCheck = prefs.getLong("last_check_time", System.currentTimeMillis())
        checking = false
    }

    LaunchedEffect(Unit) {
        while (true) {
            installState = prefs.getString("install_state", "").orEmpty()
            installMessage = prefs.getString("install_message", "").orEmpty()
            delay(650L)
        }
    }

    LaunchedEffect(externalId) {
        if (externalId > 0L) {
            while (true) {
                val status = withContext(Dispatchers.IO) { HayalUpdateManager.externalApkDownloadStatus(context) }
                if (status == null) {
                    externalState = "unknown"
                    externalMessage = "İndirme kaydı Android İndirme Yöneticisi'nde bulunamadı."
                    break
                }
                externalProgress = status.progress
                externalState = status.state
                externalMessage = status.message
                if (status.finished) break
                delay(700L)
            }
        }
    }

    // Never present an older/equal release as an incoming update or show its notes/actions.
    // The catalogue can legitimately lag behind a locally installed CI build.
    val release = check?.release?.takeIf {
        HayalUpdateManager.compareVersions(it.tag, BuildConfig.VERSION_NAME) > 0
    }
    val isNewer = release != null
    val currentVersion = BuildConfig.VERSION_NAME
    val debugChannel = BuildConfig.DEBUG || context.packageName.endsWith(".debug")
    val checkedText = if (lastCheck > 0L) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(lastCheck))
    } else "Henüz kontrol edilmedi"
    val pendingInstall = installState == "awaiting_confirmation"
    val pendingApkReady = prefs.getString("pending_apk_path", null)?.let { java.io.File(it).isFile } == true
    val updateActionLabel = when {
        installing -> "İndiriliyor"
        installState == "paused" -> "Devam et"
        installState == "permission_required" -> "İzin ver"
        pendingInstall -> "Kurulum ekranı"
        else -> "Güncelle"
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "update") {
    Column(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF07131D), Color(0xFF101D2A), Color(0xFF09131E))))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(39.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("GÜNCELLEME MERKEZİ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                Text("Sürüm • indirme • tanılama", color = Color(0xFF9FB0C1), fontSize = 9.sp)
            }
            FocusBox(Modifier.size(34.dp), CircleShape, focusKey = "update_refresh", contentId = "update_refresh", onClick = { if (!checking) refreshKey++ }) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Refresh, "Sürümleri kontrol et", tint = if (focused) Color.White else hues.a, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(5.dp))
            FocusBox(Modifier.size(34.dp), CircleShape, focusKey = "update_close", contentId = "update_close", onClick = onBack) { focused ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("×", color = if (focused) Color.White else Color(0xFFB8C6D5), fontSize = 24.sp)
                }
            }
        }

        UpdateGlassCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("YÜKLÜ SÜRÜM", color = Color(0xFF91A4B8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text(currentVersion, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (debugChannel) "Geliştirme kanalı" else "Dağıtım kanalı", color = Color(0xFF9DB0C4), fontSize = 9.sp)
                }
                Box(Modifier.width(1.dp).height(47.dp).background(Color.White.copy(alpha = .13f)))
                Column(Modifier.weight(1.35f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        when {
                            checking -> "KONTROL EDİLİYOR"
                            check?.failed == true -> "BAĞLANTI HATASI"
                            isNewer -> "YENİ SÜRÜM HAZIR"
                            else -> "SÜRÜM DURUMU"
                        },
                        color = if (check?.failed == true) Color(0xFFFF8D8D) else hues.a,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        when {
                            checking -> "Yayın bilgileri alınıyor…"
                            check?.failed == true -> "Kontrol başarısız"
                            isNewer -> release?.tag.orEmpty()
                            else -> "HayalOS güncel"
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Son kontrol: $checkedText", color = Color(0xFF91A4B8), fontSize = 8.sp)
                }
            }
            if (check?.failed == true) Text(check?.message.orEmpty(), color = Color(0xFFFFA0A0), fontSize = 9.sp)
        }

        UpdateGlassCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (isNewer) "YAYIN BİLGİSİ" else "SÜRÜM NOTU", color = hues.a, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    Text(release?.title ?: if (checking) "Sürüm bilgisi bekleniyor" else "Yeni yayın bulunamadı", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(release?.let { "${it.tag} • ${updateDateLabel(it.publishedAt)}" } ?: (check?.message ?: "Yayın kataloğu kontrol edilmedi."), color = Color(0xFF9FB0C1), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                CircularUpdateAction(
                    title = if (externalState == "completed") "İndirildi" else "APK indir",
                    subtitle = when (externalState) {
                        "downloading" -> "$externalProgress%"
                        "paused" -> "Durakladı"
                        "completed" -> "Hazır"
                        "failed" -> "Hata"
                        else -> "Dosya"
                    },
                    icon = Icons.Rounded.Download,
                    progress = if (externalState == "downloading") externalProgress else if (externalState == "completed") 100 else 0,
                    enabled = isNewer && !checking && !installing && externalState != "downloading",
                    size = 86.dp,
                    accent = hues.b
                ) {
                    if (release != null && isNewer && externalState != "downloading") {
                        if (android.os.Build.VERSION.SDK_INT >= 29) exportApk(release, null)
                        else {
                            exportRelease = release
                            runCatching { exportPicker.launch("HayalOS-${release.tag}.apk") }
                                .onFailure { exportRelease = null; Toast.makeText(context, "Bu cihazda dosya seçici açılamadı.", Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                CircularUpdateAction(
                    title = updateActionLabel,
                    subtitle = when {
                        installing -> "$installProgress%"
                        installState == "permission_required" -> "APK yükleme izni"
                        pendingInstall -> "Android kurulum"
                        installState == "paused" -> "Kaldığı yerden"
                        else -> "Kur ve aç"
                    },
                    icon = Icons.Rounded.SystemUpdate,
                    progress = when {
                        installing -> installProgress
                        pendingInstall -> 100
                        else -> 0
                    },
                    enabled = isNewer && !checking && !installing && externalState != "downloading",
                    size = 86.dp,
                    accent = hues.a
                ) {
                    if (release != null && isNewer && !installing) {
                        if (installState == "permission_required" && android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                            val permissionIntent = Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + context.packageName)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(permissionIntent) }
                                .onFailure { Toast.makeText(context, "APK yükleme izni ayarları açılamadı.", Toast.LENGTH_LONG).show() }
                        } else if (pendingInstall || (installState == "permission_required" && pendingApkReady)) {
                            val message = HayalUpdaterEngine.launchPendingInstall(context)
                            installMessage = message
                            installState = prefs.getString("install_state", "awaiting_confirmation").orEmpty()
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        } else {
                            installing = true
                            installProgress = 0
                            installState = "downloading"
                            installMessage = "Güncelleme hazırlanıyor…"
                            prefs.edit().putString("install_state", "downloading").putString("install_message", installMessage).apply()
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    HayalUpdateManager.downloadAndInstall(context, release) { value ->
                                        scope.launch { installProgress = value }
                                    }
                                }
                                installMessage = prefs.getString("install_message", result).orEmpty().ifBlank { result }
                                installState = prefs.getString("install_state", "failed").orEmpty()
                                installing = false
                                Toast.makeText(context, installMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
            if ((installing || externalState == "downloading") && transfer.tag == release?.tag && transfer.total > 0L) {
                val mib = 1024.0 * 1024.0
                val speed = transfer.bytesPerSecond
                val remaining = if (speed > 0 && transfer.bytes < transfer.total) ((transfer.total - transfer.bytes) / speed).toLong() else 0L
                val detail = if (transfer.phase == "İndiriliyor") {
                    String.format(Locale.US, "%.1f / %.1f MB • %.2f MB/s", transfer.bytes / mib, transfer.total / mib, speed / mib) +
                        if (remaining > 0) " • ~${remaining / 60} dk ${remaining % 60} sn" else ""
                } else transfer.phase
                Text(detail, color = hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            if (externalMessage.isNotBlank()) Text(externalMessage, color = Color(0xFF9FB0C1), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (installState in setOf("failed", "paused", "awaiting_confirmation", "confirmation_blocked", "completed") && installMessage.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (installState == "failed") Icons.Rounded.Warning else Icons.Rounded.CheckCircle, null,
                        tint = if (installState == "failed") Color(0xFFFF8D8D) else hues.a, modifier = Modifier.size(14.dp))
                    Text(installMessage, color = if (installState == "failed") Color(0xFFFFA0A0) else Color(0xFFB5C9D9), fontSize = 8.sp)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Yenilikler", "Geçmiş", "Raporlar", "Ayarlar").forEachIndexed { index, label ->
                FocusBox(
                    Modifier.weight(1f).height(34.dp),
                    RoundedCornerShape(10.dp),
                    selected = selectedTab == index,
                    focusKey = "update_tab_$index",
                    contentId = label,
                    focusIndex = index,
                    onClick = { selectedTab = index }
                ) { focused ->
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                            .background(if (selectedTab == index || focused) hues.a.copy(alpha = .18f) else Color.White.copy(alpha = .035f))
                            .border(1.dp, if (selectedTab == index || focused) hues.a.copy(alpha = .72f) else Color.White.copy(alpha = .08f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(when (index) {
                                0 -> Icons.Rounded.SystemUpdate
                                1 -> Icons.Rounded.History
                                2 -> Icons.Rounded.BugReport
                                else -> Icons.Rounded.Settings
                            }, null, tint = if (selectedTab == index || focused) Color.White else Color(0xFF93A8BB), modifier = Modifier.size(13.dp))
                            Text(label, color = if (selectedTab == index || focused) Color.White else Color(0xFFA7B7C7), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> UpdateNewsTab(release?.notes.orEmpty())
                1 -> UpdateHistoryTab(context, installState, installMessage, installProgress, externalProgress)
                2 -> UpdateReportsTab(context, prefs, shareConsent, { allowed ->
                    shareConsent = allowed
                    HayalDiagnostics.setShareConsent(context, allowed)
                }, installMessage)
                else -> UpdateSettingsTab(
                    context, autoCheck, { autoCheck = it; HayalUpdateManager.setAutomaticCheck(context, it) },
                    startupCheck, { startupCheck = it; HayalUpdateManager.setCheckOnStartup(context, it) },
                    wifiOnly, { wifiOnly = it; HayalUpdateManager.setWifiOnly(context, it) },
                    notifications, { notifications = it; HayalUpdateManager.setNotificationsEnabled(context, it) },
                    contentChecking, contentMessage, contentLastCheck
                ) {
                    if (!contentChecking) {
                        contentChecking = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { runCatching { RemoteContentUpdates.checkAndInstall(context) } }
                            contentMessage = result.fold({ it.message }, { "Katalog kontrolü başarısız: ${it.message ?: "bağlantı hatası"}" })
                            contentLastCheck = RemoteContentUpdates.lastCheck(context)
                            contentChecking = false
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun UpdateGlassCard(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val theme = LocalTheme.current
    val oceanTheme = theme.id == "ember"
    Column(
        modifier.clip(RoundedCornerShape(if (oceanTheme) 22.dp else 18.dp))
            .background(if (oceanTheme) Brush.linearGradient(listOf(theme.hues.a.copy(alpha = .18f), Color(0xE511293B), Color(0xE9081B2B), theme.hues.b.copy(alpha = .16f))) else Brush.linearGradient(listOf(Color(0xE51B2B3A), Color(0xE9101D2A), Color(0xE5182632))))
            .border(1.dp, Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = if (oceanTheme) .75f else .35f), theme.hues.b.copy(alpha = .48f), theme.hues.c.copy(alpha = .42f))), RoundedCornerShape(if (oceanTheme) 22.dp else 18.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) { content() }
}

@Composable
private fun CircularUpdateAction(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    progress: Int,
    enabled: Boolean,
    size: Dp,
    accent: Color,
    onClick: () -> Unit
) {
    val theme = LocalTheme.current
    val oceanTheme = theme.id == "ember"
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (oceanTheme) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Brush.radialGradient(listOf(theme.hues.a.copy(alpha = .22f), theme.hues.b.copy(alpha = .10f), Color.Transparent))))
        }
        CircularProgressIndicator(
            progress = { progress.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxSize(),
            color = if (oceanTheme) theme.hues.a else accent,
            trackColor = if (oceanTheme) theme.hues.b.copy(alpha = .24f) else accent.copy(alpha = .16f),
            strokeWidth = if (oceanTheme) 5.dp else 4.dp
        )
        FocusBox(Modifier.size(size - 13.dp), CircleShape, selected = enabled, enabled = enabled, focusKey = "update_circle", contentId = title, onClick = { if (enabled) onClick() }) { focused ->
            Column(
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(if (oceanTheme) Brush.linearGradient(listOf(theme.hues.a.copy(alpha = if (focused) .42f else .27f), Color(0xFF10283A), theme.hues.b.copy(alpha = .24f), theme.hues.c.copy(alpha = .13f))) else Brush.linearGradient(listOf(accent.copy(alpha = if (focused) .45f else .24f), Color(0xFF101B28), accent.copy(alpha = .12f))))
                    .border(1.dp, if (oceanTheme) Brush.horizontalGradient(listOf(theme.hues.a, theme.hues.b, theme.hues.c, theme.hues.a)) else Brush.horizontalGradient(listOf(accent.copy(alpha = if (focused) 1f else .55f), accent.copy(alpha = if (focused) 1f else .55f))), CircleShape)
                    .padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = if (focused) Color.White else accent, modifier = Modifier.size(20.dp))
                Text(title, color = if (enabled || focused) Color.White else Color(0xFF8696A6), fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = if (focused) Color.White else Color(0xFFA9B8C7), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun UpdateNewsTab(body: String) {
    val groups = remember(body) { updateNoteGroups(body) }
    UpdateGlassCard(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BU SÜRÜMDE NELER DEĞİŞTİ?", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("${groups.sumOf { it.lines.size }} açıklanmış değişiklik", color = Color(0xFF92A6B9), fontSize = 8.sp)
            }
            Icon(Icons.Rounded.SystemUpdate, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(20.dp))
        }
        if (groups.isEmpty()) {
            Text("Bu yayın için doğrulanmış sürüm notu bulunmuyor. Eksik bilgiyle özellik veya hata düzeltmesi uydurulmadı.", color = Color(0xFFB1C0CE), fontSize = 9.sp)
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberHayalScrollState("update_scroll_news")), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { group ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = .035f))
                            .border(1.dp, LocalTheme.current.hues.a.copy(alpha = .22f), RoundedCornerShape(12.dp))
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(group.icon, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(16.dp))
                            Text(group.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        group.lines.forEach { line ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("•", color = LocalTheme.current.hues.a, fontSize = 10.sp)
                                Text(line, color = Color(0xFFCDD8E2), fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateHistoryTab(context: Context, installState: String, installMessage: String, installProgress: Int, externalProgress: Int) {
    val history = remember(installState, installMessage, installProgress, externalProgress) {
        HayalUpdateManager.downloadHistory(context).take(12)
    }
    UpdateGlassCard(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("İNDİRME GEÇMİŞİ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                Text("Her indirme tek kayıt olarak güncellenir.", color = Color(0xFF92A6B9), fontSize = 8.sp)
            }
            Icon(Icons.Rounded.History, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(18.dp))
        }
        if (history.isEmpty()) {
            Text("Henüz güncelleme indirme işlemi yok.", color = Color(0xFFB1C0CE), fontSize = 9.sp)
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberHayalScrollState("update_scroll_history")), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                history.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { item ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                    .background(Color.White.copy(alpha = .035f))
                                    .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(11.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.tag, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(when (item.state) {
                                        "downloading" -> "${item.progress}%"
                                        "resuming" -> "Devam"
                                        "awaiting_confirmation" -> "Onay"
                                        "completed" -> "Kuruldu"
                                        "failed" -> "Hata"
                                        "paused" -> "Durdu"
                                        else -> item.state
                                    }, color = if (item.state == "failed") Color(0xFFFF8D8D) else LocalTheme.current.hues.a, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(item.message, color = Color(0xFFAFC0CF), fontSize = 7.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(SimpleDateFormat("dd.MM HH:mm", Locale("tr", "TR")).format(Date(item.updatedAt)), color = Color(0xFF8094A8), fontSize = 7.sp)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateReportsTab(
    context: Context,
    prefs: android.content.SharedPreferences,
    shareConsent: Boolean,
    onConsentChange: (Boolean) -> Unit,
    installMessage: String
) {
    val report = remember { HayalDiagnostics.crashReport(context) }
    val hasReport = remember { HayalDiagnostics.hasCrashReport(context) }
    val rawDetail = prefs.getString("install_status_detail", "").orEmpty()
    val code = installMessage.substringBefore(" •").takeIf { it.startsWith("UPD-") }.orEmpty()
    UpdateGlassCard(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .035f)).padding(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.BugReport, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(16.dp))
                    Text("UYGULAMA RAPORLARI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                Text(if (hasReport) "Cihazda çökme / ANR kaydı var." else "Henüz çökme raporu yok.", color = Color(0xFFB9C8D5), fontSize = 8.sp)
                Text("Rapor cihazda tutulur. Kendiliğinden gönderilmez.", color = Color(0xFF8297AA), fontSize = 7.sp)
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .035f)).padding(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Warning, null, tint = Color(0xFFFFA08E), modifier = Modifier.size(15.dp))
                    Text("GÜNCELLEME HATASI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                Text(if (code.isBlank()) "Kayıtlı kurulum hatası yok." else code, color = if (code.isBlank()) Color(0xFFB9C8D5) else Color(0xFFFFA08E), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                if (code.isNotBlank()) Text(HayalUpdateManager.errorExplanation(code), color = Color(0xFFB9C8D5), fontSize = 7.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                if (rawDetail.isNotBlank()) Text("Android: $rawDetail", color = Color(0xFF8297AA), fontSize = 7.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (hasReport) {
            Column(Modifier.weight(1f).verticalScroll(rememberHayalScrollState("update_scroll_reports")).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = .20f)).padding(8.dp)) {
                Text(report.take(5000), color = Color(0xFFB9C8D5), fontSize = 7.sp)
            }
        } else {
            Text("Uygulama çökmesi, ANR veya Android süreç sonlandırma kaydı oluştuğunda yerel rapor burada gösterilir.", color = Color(0xFF91A5B8), fontSize = 8.sp)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Rapor paylaşım izni", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(if (shareConsent) "Açık • yalnızca sen Paylaş dediğinde" else "Kapalı • cihazdan dışarı çıkmaz", color = Color(0xFF91A5B8), fontSize = 7.sp)
            }
            Switch(checked = shareConsent, onCheckedChange = onConsentChange)
            Spacer(Modifier.width(6.dp))
            FocusBox(Modifier.size(40.dp), CircleShape, focusKey = "update_share_report", contentId = "update_share_report", onClick = {
                runCatching {
                    require(shareConsent) { "Önce rapor paylaşım iznini aç." }
                    context.startActivity(HayalDiagnostics.createShareIntent(context))
                }.onFailure { Toast.makeText(context, it.message ?: "Rapor paylaşılamadı.", Toast.LENGTH_LONG).show() }
            }) { focused ->
                Icon(Icons.Rounded.Share, "Raporu paylaş", tint = if (focused) Color.White else LocalTheme.current.hues.a, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun UpdateSettingsTab(
    context: Context,
    autoCheck: Boolean,
    onAutoCheck: (Boolean) -> Unit,
    startupCheck: Boolean,
    onStartupCheck: (Boolean) -> Unit,
    wifiOnly: Boolean,
    onWifiOnly: (Boolean) -> Unit,
    notifications: Boolean,
    onNotifications: (Boolean) -> Unit,
    contentChecking: Boolean,
    contentMessage: String,
    contentLastCheck: Long,
    onContentCheck: () -> Unit
) {
    UpdateGlassCard(Modifier.fillMaxSize()) {
        Text("GÜNCELLEME TERCİHLERİ", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
        Column(Modifier.weight(1f).verticalScroll(rememberHayalScrollState("update_scroll_settings")), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            UpdateSettingRow("Otomatik sürüm kontrolü", "Zamanlanmış kontrol; ağ aç/kapa olayı tetiklemez.", autoCheck, onAutoCheck)
            UpdateSettingRow("Uygulama açılışında kontrol", "Launcher açıldığında bir defa kontrol et.", startupCheck, onStartupCheck)
            UpdateSettingRow("Yalnızca Wi-Fi", "Yalnızca otomatik sürüm kontrollerini sınırlar; elle başlatılan APK indirmesi bağlı Wi-Fi veya mobil ağda çalışır. Bağlantı kesilirse indirme otomatik sürer.", wifiOnly, onWifiOnly)
            UpdateSettingRow("Güncelleme bildirimleri", "Yeni sürüm ve indirme durumlarını bildir.", notifications, onNotifications)
            HorizontalDivider(color = Color.White.copy(alpha = .10f))
            Text("İÇERİK KATALOG GÜNCELLEMESİ", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Text(contentMessage, color = Color(0xFFB6C5D2), fontSize = 8.sp)
            if (contentLastCheck > 0L) Text("Son kontrol: ${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(contentLastCheck))}", color = Color(0xFF8297AA), fontSize = 7.sp)
            GlassButton(if (contentChecking) "Katalog kontrol ediliyor…" else "Katalogları kontrol et", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) { onContentCheck() }
        }
    }
}

@Composable
private fun UpdateSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Color(0xFF91A5B8), fontSize = 7.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
