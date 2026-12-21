package com.hayalos.launcher

import androidx.compose.ui.graphics.Color
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Gerçek ölçümler: süreç başlangıcından itibaren geçen süre. Sahte değer üretilmez (ölçülmediyse -1). */
object Perf {
    @Volatile var firstAppsMs: Long = -1L
    @Volatile var allAppsMs: Long = -1L
    @Volatile var homeMs: Long = -1L
    @Volatile var lastLoadMs: Long = -1L
    @Volatile var appCount: Int = 0

    /** Süreç başladığından beri geçen ms. */
    fun since(): Long = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()

    fun fmt(ms: Long): String = if (ms < 0) "ölçülmedi" else if (ms >= 1000) "%.1f sn".format(Locale.US, ms / 1000.0) else "$ms ms"
}

private fun mb(bytes: Long): String = "%d MB".format(Locale.US, bytes / 1048576)

private fun perfReport(ctx: Context, ui: UiCtx): String {
    val rt = Runtime.getRuntime()
    val s = ui.live.stats
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val sb = StringBuilder()
    sb.appendLine("HayalOS Performance raporu • " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
    sb.appendLine("Cihaz: " + deviceName() + " • Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")")
    sb.appendLine("Düşük RAM'li cihaz: " + (if (am.isLowRamDevice) "evet" else "hayır"))
    sb.appendLine("Sistem RAM: " + s.ramText + " (%" + s.ramPct + ")")
    val memoryInfo = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    sb.appendLine("Launcher heap: " + mb(rt.totalMemory() - rt.freeMemory()) + " / " + mb(rt.maxMemory()))
    sb.appendLine("Süreç belleği (PSS): " + android.os.Debug.getPss() / 1024 + " MB")
    sb.appendLine("Sistemde kullanılabilir RAM: " + mb(memoryInfo.availMem) + " • düşük bellek: " + memoryInfo.lowMemory)
    sb.appendLine("İlk uygulamalar görünene kadar: " + Perf.fmt(Perf.firstAppsMs))
    sb.appendLine("Tüm uygulamalar yüklenene kadar: " + Perf.fmt(Perf.allAppsMs) + " (" + Perf.appCount + " uygulama)")
    sb.appendLine("Ana ekran hazır: " + Perf.fmt(Perf.homeMs))
    sb.appendLine("Önbellekteki uygulama kartı: " + AppCache.size())
    sb.appendLine("Coil görsel önbellek: " + mb(HayalImageCache.memoryUsedBytes()) + " bellek / " + mb(HayalImageCache.diskUsedBytes(ctx)) + " disk (bütçe: " + HayalImageCache.currentBudget.coilDiskCacheMb + " MB)")
    sb.appendLine("Aktif arka plan görevleri: " + HayalBackgroundTasks.activeTasks().joinToString().ifBlank { "yok" })
    sb.appendLine("Güvenli mod: " + (if (HayalDiagnostics.isSafeModeActive(ctx)) "aktif" else "kapalı"))
    sb.appendLine("Profil: " + HayalImageCache.currentBudget.profile.label)
    return sb.toString()
}

@Composable
fun PerfLabPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val s = ui.live.stats
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val rt = Runtime.getRuntime()
    val am = remember { ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager }
    val heapUsed = rt.totalMemory() - rt.freeMemory()
    val heapPct = (heapUsed * 100 / rt.maxMemory().coerceAtLeast(1)).toInt()
    val memoryInfo = remember(tick) {
        ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    }
    val processPssMb = remember(tick) { android.os.Debug.getPss() / 1024 }
    val lite = c.lite.value
    val uptime = if (tick >= 0) Perf.since() else 0L

    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "perf") {
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberHayalScrollState("perf_scroll"))) {
        PageHeader("Performance Lab", "Gerçek ölçümler • süreç başlangıcından itibaren • sahte değer gösterilmez", onBack)
        Panel(Modifier.fillMaxWidth(), "Bellek") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                MiniRing(s.ramPct, "Sistem RAM", 72.dp)
                MiniRing(heapPct, "Launcher heap", 72.dp)
                Column {
                    Text("Sistem: " + s.ramText, color = Ink.muted, fontSize = 11.sp)
                    Text("Launcher heap: " + mb(heapUsed) + " / " + mb(rt.maxMemory()), color = Ink.muted, fontSize = 11.sp)
                    Text("Süreç belleği (PSS): " + processPssMb + " MB", color = Ink.muted, fontSize = 11.sp)
                    Text("Sistemde kullanılabilir: " + mb(memoryInfo.availMem) + (if (memoryInfo.lowMemory) " • düşük" else ""), color = if (memoryInfo.lowMemory) themeColor(Color(0xFFFF6577), LocalTheme.current) else Ink.muted, fontSize = 11.sp)
                    Text("Düşük RAM'li cihaz: " + (if (am.isLowRamDevice) "evet" else "hayır"), color = Ink.muted, fontSize = 11.sp)
                    Text("Önbellekte " + AppCache.size() + " uygulama kartı", color = Ink.muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Açılış süresi") {
            Text("İlk uygulamalar görünene kadar: " + Perf.fmt(Perf.firstAppsMs), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("Tüm uygulamalar yüklenene kadar: " + Perf.fmt(Perf.allAppsMs) + " • " + Perf.appCount + " uygulama", color = Ink.text, fontSize = 12.sp)
            Text("Ana ekran hazır: " + Perf.fmt(Perf.homeMs), color = Ink.text, fontSize = 12.sp)
            Text("Son yeniden yükleme: " + Perf.fmt(Perf.lastLoadMs) + " • süreç ömrü: " + Perf.fmt(uptime), color = Ink.muted, fontSize = 11.sp)
        }
        Spacer(Modifier.padding(4.dp))
        val perfMode = when {
            lite -> 0
            c.glass.intValue >= 2 && c.anim.value -> 2
            else -> 1
        }
        Panel(Modifier.fillMaxWidth(), "Profil: " + when (perfMode) { 0 -> "Hafif (Tasarruf)"; 2 -> "Yüksek kalite"; else -> "Dengeli" }) {
            Text(
                "Hafif mod düşük donanımlı Mi Box / Mi Stick için animasyon ve cam efektlerini kapatır; tema ve kullanıcı verileri korunur.",
                color = Ink.muted, fontSize = 11.sp
            )
            Spacer(Modifier.padding(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Hafif", Icons.Rounded.Tune, selected = perfMode == 0) {
                    c.perfSaver()
                    HayalImageCache.apply(ctx, PerfProfile.LIGHT, HayalDiagnostics.isSafeModeActive(ctx))
                }
                GlassButton("Dengeli", Icons.Rounded.Home, selected = perfMode == 1) {
                    c.perfNormal()
                    c.setInt("motionSpeed", c.motionSpeed, 1)
                    HayalImageCache.apply(ctx, PerfProfile.BALANCED, HayalDiagnostics.isSafeModeActive(ctx))
                }
                GlassButton("Yüksek kalite", Icons.Rounded.Tune, selected = perfMode == 2) {
                    c.setBool("lite", c.lite, false)
                    c.setBool("anim", c.anim, true)
                    c.setBool("boot", c.boot, true)
                    c.setInt("glass", c.glass, 2)
                    c.setInt("focusGrow", c.focusGrow, 2)
                    c.setInt("motionSpeed", c.motionSpeed, 2)
                    HayalImageCache.apply(ctx, PerfProfile.HIGH, HayalDiagnostics.isSafeModeActive(ctx))
                }
            }
            Text(
                "Aktif bütçe: Coil bellek %${(HayalImageCache.currentBudget.coilMemoryPercent * 100).toInt()} • Disk ${HayalImageCache.currentBudget.coilDiskCacheMb} MB • Animasyon ölçeği ${HayalImageCache.currentBudget.animationScale} • Yenileme ${HayalImageCache.currentBudget.contentRefreshIntervalMs / 3_600_000L} sa",
                color = Ink.muted, fontSize = 10.sp
            )
        }
        val netSnap = remember(tick / 5) { readNetworkSnapshot(ctx) }
        val audioSnap = remember(tick / 5) { readAudioCapabilities(ctx) }
        val displaySnap = remember(tick / 10) { readDisplayCapabilities(ctx) }
        val inputDevices = remember(tick / 10) { readConnectedInputDevices() }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Ağ ve bağlantı teşhisi") {
            Text("Bağlantı türü: ${netSnap.transportLabel} • İnternet: ${if (netSnap.hasInternet) "var" else "yok"}", color = Ink.text, fontSize = 11.sp)
            Text("Yerel IP: ${netSnap.localIpv4} • Ölçülü ağ: ${if (netSnap.isMetered) "evet" else "hayır"} • Bluetooth donanımı: ${if (netSnap.bluetoothSupported) "var" else "yok"}", color = Ink.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Ses ve görüntü uyumluluğu") {
            Text("Ekran: ${displaySnap.widthPx}×${displaySnap.heightPx} @ ${"%.1f".format(Locale.US, displaySnap.refreshRateHz)} Hz (${displaySnap.supportedModeCount} mod)", color = Ink.text, fontSize = 11.sp)
            Text("HDR desteği: ${displaySnap.hdrLabels.joinToString().ifBlank { "Cihaz tarafından bildirilmedi / desteklenmiyor" }}", color = Ink.muted, fontSize = 10.sp)
            Text("Ses çıkışı: ${audioSnap.outputLabels.joinToString()} • Seviye: %${audioSnap.volumePercent}${if (audioSnap.isMuted) " (sessiz)" else ""}", color = Ink.text, fontSize = 11.sp)
            Text("Surround formatları: ${audioSnap.surroundFormats.joinToString().ifBlank { "Bildirilmedi / yalnızca stereo" }}", color = Ink.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Bağlı giriş cihazları (${inputDevices.size})") {
            if (inputDevices.isEmpty()) {
                Text("Harici veya fiziksel giriş cihazı bildirilmedi.", color = Ink.muted, fontSize = 10.sp)
            } else {
                inputDevices.take(8).forEach { dev ->
                    Text("• ${dev.name} — ${dev.category}${if (dev.isExternal) " (Harici)" else ""}", color = Ink.muted, fontSize = 10.sp)
                }
            }
        }
        val integrations = remember(tick / 10) { readExternalIntegrations(ctx) }
        val scaleSpec = remember(displaySnap) {
            val fam = detectDeviceFamily(ctx)
            val isTv = ctx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK) ||
                fam.contains("TV", ignoreCase = true) || fam.contains("Mi Box", ignoreCase = true)
            DisplayScalePolicy.resolve(displaySnap.widthPx, displaySnap.heightPx, isTv)
        }
        val safeModeActive = remember(tick / 5) { HayalDiagnostics.isSafeModeActive(ctx) }
        val coilMemUsedMb = remember(tick / 2) { HayalImageCache.memoryUsedBytes() / 1_048_576L }
        val coilMemMaxMb = remember(tick / 2) { HayalImageCache.memoryMaxBytes() / 1_048_576L }
        val coilDiskUsedMb = remember(tick / 5) { HayalImageCache.diskUsedBytes(ctx) / 1_048_576L }
        val activeTasks = remember(tick / 2) { HayalBackgroundTasks.activeTasks() }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Görsel önbellek ve ekran ölçeklendirme") {
            Text("Coil bellek: $coilMemUsedMb MB / $coilMemMaxMb MB • Disk: $coilDiskUsedMb MB / ${HayalImageCache.currentBudget.coilDiskCacheMb} MB", color = Ink.text, fontSize = 11.sp)
            Text("Ekran sınıfı: ${scaleSpec.scaleClass.label} • Güvenli kenar: ${scaleSpec.safeHorizontalPaddingDp}×${scaleSpec.safeVerticalPaddingDp} dp • ABI: ${integrations.primaryAbi}", color = Ink.muted, fontSize = 10.sp)
            Text("Aktif arka plan görevleri: ${if (activeTasks.isEmpty()) "yok" else activeTasks.joinToString()}", color = Ink.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Dış entegrasyonlar ve bileşenler (gerçek durum)") {
            Text("Google Play Hizmetleri: ${if (integrations.playServicesInstalled) "kurulu" else "yok"} • Ses tanıma (Android): ${if (integrations.speechRecognitionAvailable) "var" else "yok"} • Vosk bileşeni: ${if (integrations.voskComponentInstalled) "kurulu" else "kurulu değil"}", color = Ink.text, fontSize = 10.sp)
            Text("Google Drive yedekleme (SAF/AES-GCM): ${if (integrations.driveBackupSafEnabled) "etkin" else "kapalı"} • Doğrudan Drive API v3 OAuth: ${if (integrations.driveDirectOAuthConfigured) "hazır" else "harici Google Cloud OAuth yapılandırması gerekli"}", color = Ink.muted, fontSize = 10.sp)
            Text("Google Cast SDK: ${if (integrations.castSdkBundled) "etkin" else "yerleşik değil (HayCast yerel/röle bağlantısı kullanılır)"}", color = Ink.muted, fontSize = 10.sp)
        }
        Spacer(Modifier.padding(4.dp))
        Panel(Modifier.fillMaxWidth(), "Odak hafızası ve güvenli başlangıç") {
            Text("Son odak: ${HayalFocusHub.lastFocusedLabel.value} • Güvenli başlangıç modu: ${if (safeModeActive) "AKTİF (çökme koruması)" else "normal"}", color = Ink.text, fontSize = 10.sp)
            val recentFocus = HayalFocusHub.recentTransitions().take(5).joinToString(" ← ")
            if (recentFocus.isNotBlank()) Text("Geçişler: $recentFocus", color = Ink.muted, fontSize = 9.sp)
            Spacer(Modifier.padding(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton(if (HayalFocusHub.debugOverlayEnabled.value) "Odak teşhisi: Açık" else "Odak teşhisi: Kapalı", Icons.Rounded.Tune, selected = HayalFocusHub.debugOverlayEnabled.value) {
                    HayalFocusHub.debugOverlayEnabled.value = !HayalFocusHub.debugOverlayEnabled.value
                }
                if (safeModeActive) {
                    GlassButton("Normal moda dön", Icons.Rounded.Home) {
                        HayalDiagnostics.exitSafeMode(ctx)
                        Toast.makeText(ctx, "Güvenli mod kapatıldı. Değişiklikler bir sonraki açılışta tam uygulanır.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        Spacer(Modifier.padding(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Önbelleği temizle ve yeniden yükle", Icons.Rounded.Delete) {
                HayalImageCache.clearAll(ctx)
                ui.reload(); System.gc()
                Toast.makeText(ctx, "Görsel ve uygulama önbelleği temizlendi", Toast.LENGTH_SHORT).show()
            }
            GlassButton("Raporu dosyaya yaz", Icons.Rounded.Edit) {
                val f = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "hayalos-perf-report.txt")
                val ok = try { f.writeText(redactSensitiveDiagnostics(perfReport(ctx, ui))); true } catch (_: Exception) { false }
                Toast.makeText(ctx, if (ok) "Rapor yazıldı: " + f.absolutePath else "Rapor yazılamadı", Toast.LENGTH_LONG).show()
            }
            GlassButton("Anonim rapor paylaş", Icons.Rounded.Tune) {
                runCatching {
                    HayalDiagnostics.setShareConsent(ctx, true)
                    ctx.startActivity(HayalDiagnostics.createShareIntent(ctx))
                }.onFailure {
                    Toast.makeText(ctx, "Paylaşım uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    }
}
