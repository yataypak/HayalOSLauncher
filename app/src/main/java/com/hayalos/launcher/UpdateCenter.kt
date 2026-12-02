package com.hayalos.launcher

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HayalRelease(
    val tag: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    val apkUrl: String?,
    val publishedAt: String
)

private fun compareVersionLabels(a: String, b: String): Int {
    val left = Regex("[0-9]+").findAll(a).mapNotNull { it.value.toIntOrNull() }.toList()
    val right = Regex("[0-9]+").findAll(b).mapNotNull { it.value.toIntOrNull() }.toList()
    for (i in 0 until maxOf(left.size, right.size)) {
        val x = left.getOrElse(i) { 0 }
        val y = right.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

private fun fetchLatestHayalRelease(debugBuild: Boolean): HayalRelease? {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL("https://api.github.com/repos/yataypak/HayalOSLauncher/releases?per_page=100").openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "HayalOS-UpdateCenter/4")
            setRequestProperty("Cache-Control", "no-cache")
        }
        if (connection.responseCode != 200) return null
        val releases = JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
        val current = BuildConfig.VERSION_NAME
        for (releaseIndex in 0 until releases.length()) {
            val candidate = releases.optJSONObject(releaseIndex) ?: continue
            if (candidate.optBoolean("draft", false)) continue
            val assets = candidate.optJSONArray("assets") ?: continue
            var apk: String? = null
            for (assetIndex in 0 until assets.length()) {
                val asset = assets.optJSONObject(assetIndex) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                // Debug and production installations use separate package channels.
                if (name.endsWith(".apk", true) && name.contains("debug", true) == debugBuild && url.startsWith("https://")) {
                    apk = url
                    break
                }
            }
            if (apk == null) continue
            val tag = candidate.optString("tag_name")
            if (tag.isBlank()) continue
            // Never offer an older build or a release from another app channel.
            // The previous implementation accepted any APK with a matching filename;
            // that could select a stale 4.3 production/debug asset for a 4.4 debug install.
            val baseVersion = BuildConfig.VERSION_NAME.substringBefore("-")
            val expectedPrefix = "v$baseVersion-" + if (debugBuild) "debug." else "ci."
            if (!tag.startsWith(expectedPrefix, ignoreCase = true)) continue
            val title = candidate.optString("name").ifBlank { tag }
            return HayalRelease(
                tag,
                title,
                candidate.optString("body"),
                candidate.optString("html_url"),
                apk,
                candidate.optString("published_at")
            )
        }
        null
    } catch (_: Exception) { null } finally { connection?.disconnect() }
}

private fun formatReleaseDate(raw: String): String {
    if (raw.isBlank()) return "Yayın tarihi belirtilmemiş"
    return runCatching {
        val source = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        source.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val date = source.parse(raw) ?: return@runCatching "Yayın tarihi belirtilmemiş"
        SimpleDateFormat("dd MMMM yyyy • HH:mm", Locale("tr", "TR")).format(date)
    }.getOrDefault("Yayın tarihi belirtilmemiş")
}

private fun releaseNoteLines(body: String): List<String> = body
    .lineSequence()
    .map { it.trim().replace(Regex("^[-*•]+\\s*"), "").replace(Regex("^\\d+[.)]\\s*"), "") }
    .map { it.replace(Regex("^#{1,6}\\s*"), "").replace("**", "").replace("`", "").trim() }
    .filter { line ->
        line.isNotBlank() &&
            line !in setOf("---", "___", "***") &&
            !line.equals("Bu sürümde neler değişti?", ignoreCase = true) &&
            !line.startsWith("Full Changelog", ignoreCase = true) &&
            !line.startsWith("Sürüm:", ignoreCase = true) &&
            !line.startsWith("Kaynak commit:", ignoreCase = true) &&
            !line.startsWith("https://github.com/", ignoreCase = true)
    }
    .distinct()
    .take(30)
    .toList()

private fun enqueueHayalApk(context: Context, release: HayalRelease): Long? {
    val url = release.apkUrl ?: return null
    return runCatching {
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("HayalOS ${release.tag}")
            .setDescription("HayalOS güncellemesi indiriliyor")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "HayalOS-${release.tag}.apk")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
    }.getOrNull()
}

private fun downloadStatus(context: Context, id: Long): Int? = runCatching {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) else null
    }
}.getOrNull()

private fun installHayalApk(context: Context, id: Long): String {
    if (id <= 0L) return "Önce güncelleme APK'sını indir."
    if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "APK yükleme iznini Android ayarlarından aç, ardından tekrar Kur'a bas."
    }
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val uri = manager.getUriForDownloadedFile(id) ?: return "İndirilen APK henüz hazır değil."
    return try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
        "Android paket yükleyicisi açıldı."
    } catch (_: Exception) { "APK yükleyicisi açılamadı." }
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE) }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var release by remember { mutableStateOf<HayalRelease?>(null) }
    var message by remember { mutableStateOf("Sürüm bilgisi kontrol ediliyor…") }
    var downloadId by remember { mutableLongStateOf(prefs.getLong("download_id", 0L)) }
    var downloadState by remember { mutableStateOf("") }
    var installWhenReady by remember { mutableStateOf(false) }
    var autoCheck by remember { mutableStateOf(prefs.getBoolean("auto_check", true)) }
    var lastCheck by remember { mutableLongStateOf(maxOf(prefs.getLong("last_check_time", 0L), prefs.getLong("last_auto_check", 0L))) }
    var contentChecking by remember { mutableStateOf(false) }
    var contentMessage by remember { mutableStateOf("Uzak içerik paketleri henüz kontrol edilmedi.") }
    var contentLastCheck by remember { mutableLongStateOf(RemoteContentUpdates.lastCheck(ctx)) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        loading = true
        release = withContext(Dispatchers.IO) { fetchLatestHayalRelease(BuildConfig.DEBUG || ctx.packageName.endsWith(".debug")) }
        message = if (release == null) {
            if (BuildConfig.DEBUG || ctx.packageName.endsWith(".debug")) "Yeni imzalı debug derlemesi bulunamadı. Debug güncellemeleri aynı kalıcı imza anahtarını gerektirir."
            else "Uyumlu imzalı üretim APK'sı içeren yayın bulunamadı."
        } else "GitHub sürümü başarıyla alındı."
        val checkedAt = System.currentTimeMillis()
        prefs.edit().putLong("last_check_time", checkedAt).apply()
        lastCheck = maxOf(checkedAt, prefs.getLong("last_auto_check", 0L))
        release?.let { prefs.edit().putString("last_checked_tag", it.tag).apply() }
        loading = false
    }

    LaunchedEffect(downloadId) {
        if (downloadId > 0L) {
            while (true) {
                val status = downloadStatus(ctx, downloadId)
                if (status == null) { downloadState = "İndirme kaydı bulunamadı"; break }
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        downloadState = "İndirme tamamlandı"
                        if (installWhenReady) {
                            installWhenReady = false
                            message = installHayalApk(ctx, downloadId)
                            Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
                        }
                        break
                    }
                    DownloadManager.STATUS_FAILED -> { downloadState = "İndirme başarısız"; break }
                    DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING, DownloadManager.STATUS_PAUSED -> downloadState = "İndiriliyor…"
                    else -> downloadState = "İndirme bekleniyor…"
                }
                delay(1000)
            }
        }
    }

    val current = BuildConfig.VERSION_NAME
    val isNewer = release?.tag?.let { compareVersionLabels(it, current) > 0 } == true

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 30.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("Update Center", "Sürüm kontrolü • güvenli APK indirme • güncelleme geçmişi", onBack)
        Panel(Modifier.fillMaxWidth(), "Yüklü sürüm") {
            Text("HayalOS $current", color = LocalTheme.current.hues.a, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Cihazdaki sürüm", color = Ink.muted, fontSize = 10.sp)
        }
        Panel(Modifier.fillMaxWidth(), "Otomatik güncelleme kontrolü") {
            Text(if (autoCheck) "Açık • İnternet bağlantısı varken en az 15 dakikalık aralıklarla kontrol edilir; Android zamanlamayı geciktirebilir." else "Kapalı • Otomatik sürüm kontrolü yapılmaz.", color = Ink.text, fontSize = 11.sp)
            Text(if (lastCheck > 0L) "Son kontrol: " + SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(lastCheck)) else "Henüz kontrol zamanı kaydedilmedi.", color = Ink.muted, fontSize = 9.sp)
            GlassButton(if (autoCheck) "Otomatik kontrolü kapat" else "Otomatik kontrolü aç", Icons.Rounded.Refresh) {
                autoCheck = !autoCheck
                HayalUpdateNotifier.setAutomaticCheck(ctx, autoCheck)
                Toast.makeText(ctx, if (autoCheck) "Otomatik kontrol açıldı" else "Otomatik kontrol kapatıldı", Toast.LENGTH_SHORT).show()
            }
            androidx.compose.material3.HorizontalDivider(color = Ink.muted.copy(alpha = 0.22f))
            Text("Uzaktan içerik paketleri: tema dışı JSON katalogları ve görsel listeleri APK güncellemesinden bağımsız yenilenebilir.", color = Ink.muted, fontSize = 9.sp)
            Text(contentMessage, color = LocalTheme.current.hues.a, fontSize = 10.sp)
            if (contentLastCheck > 0L) Text("İçerik son kontrol: " + SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(contentLastCheck)), color = Ink.muted, fontSize = 9.sp)
            GlassButton(if (contentChecking) "İçerikler kontrol ediliyor…" else "İçerik paketlerini kontrol et", Icons.Rounded.Refresh) {
                if (!contentChecking) {
                    contentChecking = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { runCatching { RemoteContentUpdates.checkAndInstall(ctx) } }
                        contentMessage = result.fold({ it.message }, { "İçerik güncellemesi başarısız: ${it.message ?: "bağlantı hatası"}" })
                        contentLastCheck = RemoteContentUpdates.lastCheck(ctx)
                        contentChecking = false
                    }
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Güncelleme özeti") {
            if (loading) {
                Text("GitHub'daki son sürüm ve değişiklik notları kontrol ediliyor…", color = Ink.muted, fontSize = 11.sp)
            } else if (release == null) {
                Text(message, color = Ink.muted, fontSize = 11.sp)
                GlassButton("Yeniden kontrol et", Icons.Rounded.Refresh) { refresh++ }
            } else {
                val r = release!!
                val notes = releaseNoteLines(r.notes)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (isNewer) "YENİ SÜRÜM HAZIR" else "SON YAYINLANAN SÜRÜM", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(r.title, color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(r.tag, color = Ink.muted, fontSize = 11.sp)
                    }
                    Text(if (isNewer) "●" else "✓", color = LocalTheme.current.hues.a, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Text("Yayın tarihi: ${formatReleaseDate(r.publishedAt)}", color = Ink.muted, fontSize = 10.sp)
                Text(if (isNewer) "Bu sürüm cihazındaki sürümden daha yeni. İndirmeden önce aşağıdaki yenilikleri inceleyebilirsin." else "Cihazındaki sürüm: $current. Bu kanaldaki son yayın aşağıda listeleniyor.", color = Ink.text, fontSize = 11.sp)
                androidx.compose.material3.HorizontalDivider(color = Ink.muted.copy(alpha = 0.22f))
                Text("BU GÜNCELLEMEDE NELER VAR?", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (notes.isEmpty()) {
                    Text("Bu sürüm için henüz ayrıntılı değişiklik notu eklenmemiş. Yayın sayfasından açıklamayı kontrol edebilirsin.", color = Ink.muted, fontSize = 10.sp)
                } else {
                    notes.forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("•", color = LocalTheme.current.hues.a, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(line, modifier = Modifier.weight(1f), color = Ink.text, fontSize = 11.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton("Yenile", Icons.Rounded.Refresh) { refresh++ }
                    GlassButton(if (isNewer) "Güncellemeyi indir" else "APK'yı tekrar indir", Icons.Rounded.Download) {
                        val id = enqueueHayalApk(ctx, r)
                        if (id != null) {
                            downloadId = id
                            installWhenReady = true
                            prefs.edit().putLong("download_id", id).putString("tag", r.tag).apply()
                            downloadState = "İndirme başlatıldı"
                        } else Toast.makeText(ctx, "İndirme başlatılamadı", Toast.LENGTH_LONG).show()
                    }
                    GlassButton("Detaylar", Icons.Rounded.SystemUpdate) {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(r.pageUrl))) }
                    }
                }
            }
        }
        if (downloadId > 0L) Panel(Modifier.fillMaxWidth(), "İndirme ve kurulum") {
            Text(downloadState.ifBlank { "İndirme durumu kontrol ediliyor…" }, color = LocalTheme.current.hues.a, fontSize = 12.sp)
            Text("İndirilen sürüm: " + (prefs.getString("tag", "—") ?: "—"), color = Ink.muted, fontSize = 10.sp)
            GlassButton("İndirilen APK'yı kur", Icons.Rounded.SystemUpdate) {
                message = installHayalApk(ctx, downloadId)
                Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
            }
            Text("Kurulum Android paket yükleyicisi üzerinden yapılır. HayalOS kendiliğinden sessiz kurulum yapmaz.", color = Ink.muted, fontSize = 10.sp)
        }
        Panel(Modifier.fillMaxWidth(), "Güvenlik") {
            Text("Güncellemeler yalnızca projenin GitHub Releases alanından alınır. APK kurulumu için Android'in bilinmeyen uygulama yükleme izni kullanıcı tarafından ayrıca onaylanır.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}
