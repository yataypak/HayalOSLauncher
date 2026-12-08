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
    sb.appendLine("Profil: " + (if (ui.cfg.lite.value) "Performans tasarrufu" else "Normal"))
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

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState())) {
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
        Panel(Modifier.fillMaxWidth(), "Profil: " + (if (lite) "Performans tasarrufu" else "Normal")) {
            Text(
                "Tasarruf profili animasyonu, açılış animasyonunu ve cam efektini kapatır; sistem durumu ve medya sorgularını daha seyrek yapar.",
                color = Ink.muted, fontSize = 11.sp
            )
            Spacer(Modifier.padding(3.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Normal profil", Icons.Rounded.Home, selected = !lite) { c.perfNormal() }
                GlassButton("Performans tasarrufu", Icons.Rounded.Tune, selected = lite) { c.perfSaver() }
            }
        }
        Spacer(Modifier.padding(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Önbelleği temizle ve yeniden yükle", Icons.Rounded.Delete) {
                ui.reload(); System.gc()
                Toast.makeText(ctx, "Önbellek temizlendi, uygulamalar yeniden yükleniyor", Toast.LENGTH_SHORT).show()
            }
            GlassButton("Raporu dosyaya yaz", Icons.Rounded.Edit) {
                val f = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "hayalos-perf-report.txt")
                val ok = try { f.writeText(perfReport(ctx, ui)); true } catch (_: Exception) { false }
                Toast.makeText(ctx, if (ok) "Rapor yazıldı: " + f.absolutePath else "Rapor yazılamadı", Toast.LENGTH_LONG).show()
            }
        }
    }
}
