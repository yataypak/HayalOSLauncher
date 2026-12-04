package com.hayalos.launcher

import android.app.PendingIntent
import android.app.DownloadManager
import android.content.pm.PackageInstaller
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

private fun fetchLatestHayalRelease(debugBuild: Boolean, context: Context): HayalRelease? {
    val channel = if (debugBuild) "debug" else "ci"
    val tagPattern = Regex("^v(\\d+(?:\\.\\d+){1,3})-$channel\\.(\\d+)$", RegexOption.IGNORE_CASE)
    val prefs = context.getSharedPreferences("hayalos_update_feed", Context.MODE_PRIVATE)
    val cachedXml = prefs.getString("feed_xml", null)
    val etag = prefs.getString("feed_etag", null)
    var feedXml: String? = null
    var connection: HttpURLConnection? = null
    try {
        connection = (URL("https://github.com/yataypak/HayalOSLauncher/releases.atom").openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 20000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/atom+xml, application/xml, text/xml")
            setRequestProperty("User-Agent", "HayalOS-UpdateCenter/11")
            if (!etag.isNullOrBlank()) setRequestProperty("If-None-Match", etag)
        }
        when (connection.responseCode) {
            HttpURLConnection.HTTP_OK -> {
                val declaredLength = connection.contentLengthLong
                require(declaredLength <= 2L * 1024L * 1024L) { "GitHub yayın akışı 2 MB sınırını aşıyor." }
                val output = java.io.ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 2 * 1024 * 1024) { "GitHub yayın akışı 2 MB sınırını aşıyor." }
                        output.write(buffer, 0, count)
                    }
                }
                feedXml = output.toString(Charsets.UTF_8.name())
                prefs.edit().putString("feed_xml", feedXml)
                    .putString("feed_etag", connection.getHeaderField("ETag"))
                    .putLong("feed_saved_at", System.currentTimeMillis()).apply()
            }
            HttpURLConnection.HTTP_NOT_MODIFIED -> feedXml = cachedXml
            else -> {
                val status = connection.responseCode
                if (!cachedXml.isNullOrBlank()) feedXml = cachedXml
                else throw IllegalStateException("GitHub yayın akışı alınamadı (HTTP $status).")
            }
        }
    } catch (e: Exception) {
        if (!cachedXml.isNullOrBlank()) feedXml = cachedXml
        else throw IllegalStateException("Güncelleme sunucusuna ulaşılamadı: " + (e.message ?: "bağlantı hatası"), e)
    } finally {
        connection?.disconnect()
    }
    val xml = feedXml ?: throw IllegalStateException("Yayın akışı boş döndü.")
    val parser = android.util.Xml.newPullParser()
    parser.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    parser.setInput(xml.reader())
    var best: HayalRelease? = null
    var event = parser.eventType
    while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
        if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "entry") {
            var title = ""
            var link = ""
            var updated = ""
            var notes = ""
            while (true) {
                event = parser.next()
                if (event == org.xmlpull.v1.XmlPullParser.END_TAG && parser.name == "entry") break
                if (event != org.xmlpull.v1.XmlPullParser.START_TAG) continue
                when (parser.name) {
                    "title" -> title = parser.nextText().trim()
                    "updated" -> updated = parser.nextText().trim()
                    "content", "summary" -> notes = parser.nextText()
                    "link" -> {
                        val href = parser.getAttributeValue(null, "href").orEmpty()
                        val rel = parser.getAttributeValue(null, "rel")
                        if (link.isBlank() || rel == "alternate") link = href
                    }
                }
            }
            val releaseUri = runCatching { Uri.parse(link) }.getOrNull()
            val trustedReleaseLink = releaseUri?.scheme == "https" &&
                releaseUri.host.equals("github.com", ignoreCase = true) &&
                releaseUri.path.orEmpty().startsWith("/yataypak/HayalOSLauncher/releases/tag/")
            val tag = if (trustedReleaseLink) Regex("/releases/tag/([^/?#]+)").find(link)?.groupValues?.getOrNull(1).orEmpty() else ""
            if (tagPattern.matches(tag)) {
                val assetName = if (debugBuild) "app-debug.apk" else "app-release.apk"
                val plainNotes = notes.replace(Regex("(?i)<br\\s*/?>"), "\n")
                    .replace(Regex("(?i)</p>"), "\n").replace(Regex("<[^>]+>"), " ")
                    .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "”")
                    .replace("&#39;", "'").replace("&amp;", "&").trim()
                val found = HayalRelease(tag, title.ifBlank { tag }, plainNotes, link,
                    "https://github.com/yataypak/HayalOSLauncher/releases/download/$tag/$assetName", updated)
                if (best == null || compareVersionLabels(found.tag, best!!.tag) > 0) best = found
            }
        }
        event = parser.next()
    }
    return best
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

private fun downloadHayalApk(context: Context, url: String, version: String): String {
    return runCatching {
        require(url.startsWith("https://")) { "Güvenli APK indirme bağlantısı bulunamadı." }
        val fileVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("HayalOS $version")
            .setDescription("HayalOS APK dosyası indiriliyor")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "HayalOS-$fileVersion.apk")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        "HayalOS APK indiriliyor. İndirme tamamlandığında Bildirimler veya İndirilenler klasöründen açabilirsin."
    }.getOrElse { "APK indirme başlatılamadı: ${it.message ?: "bilinmeyen hata"}" }
}

private suspend fun downloadAndInstallHayalApk(context: Context, url: String, onProgress: (Int) -> Unit): String = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
        runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        return@withContext "APK yükleme iznini açıp Güncelleme Merkezi'ne dönerek tekrar dene."
    }
    var connection: HttpURLConnection? = null
    var sessionId = -1
    return@withContext try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HayalOS-UpdateCenter/5")
            setRequestProperty("Accept", "application/vnd.android.package-archive")
            setRequestProperty("Cache-Control", "no-cache")
        }
        require(connection.responseCode == HttpURLConnection.HTTP_OK) { "APK sunucusuna ulaşılamadı (${connection.responseCode})." }
        val length = connection.contentLengthLong
        require(length in 1..(300L * 1024L * 1024L)) { "APK dosya boyutu geçersiz." }
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName); setSize(length)
        }
        sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("hayalos-update.apk", 0, length).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024); var total = 0L
                    while (true) {
                        val count = input.read(buffer); if (count < 0) break
                        total += count; require(total <= length) { "APK boyutu beklenenden büyük." }
                        output.write(buffer, 0, count); onProgress(((total * 100L) / length).toInt().coerceIn(0, 99))
                    }
                    require(total == length) { "APK indirmesi tamamlanamadı." }
                }
                session.fsync(output)
            }
            val callback = Intent(context, HayalInstallStatusReceiver::class.java).setAction(HayalInstallStatusReceiver.ACTION_INSTALL_STATUS)
            val pending = PendingIntent.getBroadcast(context, sessionId, callback, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(pending.intentSender)
        }
        onProgress(100)
        "Güncelleme Android'in güvenli kurulum onayına gönderildi. Açılan ekranda onay vererek tamamla."
    } catch (e: Exception) {
        if (sessionId >= 0) runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
        "Güncelleme başlatılamadı: ${e.message ?: "bilinmeyen hata"}"
    } finally { connection?.disconnect() }
}


private fun translateReleaseTerms(value: String): String {
    val translations = listOf(
        "swipe" to "kaydırma", "channel" to "kanal", "channels" to "kanallar",
        "quality" to "kalite", "video" to "video", "player" to "oynatıcı",
        "playback" to "oynatım", "overlay" to "ekran üstü panel", "remote" to "kumanda",
        "mobile" to "mobil", "sidebar" to "yan menü", "menu" to "menü",
        "category" to "kategori", "categories" to "kategoriler", "filter" to "filtre",
        "horizontal" to "yatay", "scroll" to "kaydırma", "release notes" to "sürüm notları",
        "changelog" to "değişiklik listesi", "update" to "güncelleme",
        "startup" to "başlangıç", "performance" to "performans", "bug" to "hata",
        "crash" to "çökme", "error" to "hata", "fix" to "düzeltme",
        "feature" to "özellik", "settings" to "ayarlar", "favorites" to "favoriler",
        "movie" to "film", "movies" to "filmler", "series" to "diziler",
        "episode" to "bölüm", "game" to "oyun", "games" to "oyunlar",
        "theme" to "tema", "design" to "tasarım", "layout" to "yerleşim",
        "icon" to "simge", "icons" to "simgeler", "build" to "derleme",
        "compile" to "derleme", "navigation" to "gezinme", "gesture" to "hareket",
        "gestures" to "hareketler", "support" to "desteği", "improved" to "iyileştirildi"
    )
    var result = value
    translations.sortedByDescending { it.first.length }.forEach { (english, turkish) ->
        result = result.replace(english, turkish, ignoreCase = true)
    }
    return result.trim().replaceFirstChar { it.uppercase(Locale("tr", "TR")) }
}

private fun localizeReleaseLine(raw: String): Pair<String, String> {
    val line = raw.trim().removePrefix("-").removePrefix("*").trim()
    val lower = line.lowercase(Locale.ROOT)
    val group = when {
        listOf("fix", "bug", "crash", "error", "hata", "düzelt").any { lower.contains(it) } -> "DÜZELTMELER"
        listOf("add", "feature", "implement", "introduc", "new ", "ekle", "özellik").any { lower.contains(it) } -> "YENİ ÖZELLİKLER"
        listOf("performance", "optim", "speed", "startup", "cache", "performans", "hız").any { lower.contains(it) } -> "PERFORMANS"
        listOf("theme", "design", "ui", "layout", "visual", "arayüz", "tema", "tasarım").any { lower.contains(it) } -> "TASARIM"
        else -> "DİĞER GELİŞTİRMELER"
    }
    val description = when {
        lower.contains("games") || lower.contains("game center") || lower.contains("xox") || lower.contains("connect four") ->
            "Oyunlar merkezi: 2048, XOX, Dört Sırada ve Hafıza Kartları oyunları eklendi; oyunlar dokunmatik ve TV kumandasıyla oynanabilir."
        lower.contains("iptv") && (lower.contains("genre") || lower.contains("country") || lower.contains("channel")) ->
            "IPTV: Canlı TV kanalları tür ve ülke gruplarına ayrıldı; ülke filtrelerinde bayraklar, tür filtrelerinde ikonlar kullanılıyor."
        lower.contains("iptv") && (lower.contains("toolbar") || lower.contains("tab") || lower.contains("category")) ->
            "IPTV: Canlı TV, Filmler, Diziler ve Favoriler sekmelerinin araç çubuğu düzeni iyileştirildi."
        lower.contains("sidebar") || lower.contains("side menu") || lower.contains("navigation menu") ->
            "Ana ekran: Mobil yan menünün açma/kapatma kontrolü düzenlendi; kapalı menüyü yeniden açmak için üstte Menü düğmesi gösterilir."
        lower.contains("horizontal") && (lower.contains("category") || lower.contains("filter") || lower.contains("scroll")) ->
            "Mobil arayüz: Kategori filtreleri tek satırda sağa-sola kaydırılabilir hale getirildi."
        lower.contains("release note") || lower.contains("changelog") ->
            "Güncelleme Merkezi: Sürüm notları yapılan değişikliklerin gerçek başlıklarını ve içeriklerini gösterir."
        lower.contains("focusgroup") || lower.contains("focus group") || lower.contains("focus navigation") ->
            "TV kumandası: Odak grupları ve yön tuşlarıyla gezinme davranışı düzenlendi."
        lower.contains("guest") || lower.contains("child profile") || lower.contains("parental") ->
            "Profiller: Misafir ve çocuk profillerinin erişim ve gizlilik kontrolleri güncellendi."
        lower.contains("media history") || lower.contains("recent") || lower.contains("most used") ->
            "Ana ekran: Son kullanılan uygulamalar ve medya geçmişi alanı güncellendi."
        lower.contains("thumbnail") || lower.contains("image") || lower.contains("rss") || lower.contains("espn") ->
            "Haber ve spor: Akış kartlarının görsel ve küçük resim desteği güncellendi."
        lower.contains("prayer") || lower.contains("quran") || lower.contains("adhan") ->
            "Namaz ve Kur’an: İlgili widget ve bildirim özellikleri güncellendi."
        lower.contains("widget") -> "Widget değişikliği: " + line
        lower.contains("theme") || lower.contains("design") || lower.contains("interface") || lower.contains("ui ") -> "Görünüm değişikliği: " + line
        lower.contains("pin") || lower.contains("security") || lower.contains("secure") -> "Güvenlik değişikliği: " + line
        lower.contains("update") || lower.contains("release") || lower.contains("download") || lower.contains("install") -> "Güncelleme işlemi: " + line
        lower.contains("cache") || lower.contains("startup") || lower.contains("performance") || lower.contains("optim") -> "Performans değişikliği: " + line
        lower.startsWith("fix ") || lower.startsWith("bug ") || lower.startsWith("resolve ") -> "Düzeltildi: " + translateReleaseTerms(line.substringAfter(' '))
        lower.startsWith("add ") || lower.startsWith("implement ") || lower.startsWith("introduce ") -> "Eklendi: " + translateReleaseTerms(line.substringAfter(' '))
        lower.startsWith("remove ") || lower.startsWith("delete ") -> "Kaldırıldı: " + translateReleaseTerms(line.substringAfter(' '))
        lower.startsWith("improve ") || lower.startsWith("update ") || lower.startsWith("refactor ") -> "İyileştirildi: " + translateReleaseTerms(line.substringAfter(' '))
        else -> "Güncelleme ayrıntısı: " + translateReleaseTerms(line)
    }
    return group to description
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE) }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var release by remember { mutableStateOf<HayalRelease?>(null) }
    var message by remember { mutableStateOf("GitHub yayınları kontrol ediliyor…") }
    var autoCheck by remember { mutableStateOf(prefs.getBoolean("auto_check", true)) }
    var lastCheck by remember { mutableLongStateOf(maxOf(prefs.getLong("last_check_time", 0L), prefs.getLong("last_auto_check", 0L))) }
    var contentChecking by remember { mutableStateOf(false) }
    var contentMessage by remember { mutableStateOf("İçerik katalogları kontrol edilmeyi bekliyor.") }
    var contentLastCheck by remember { mutableLongStateOf(RemoteContentUpdates.lastCheck(ctx)) }
    var installing by remember { mutableStateOf(false) }
    var installProgress by remember { mutableIntStateOf(0) }
    var installMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(refresh) {
        loading = true
        val check = runCatching { withContext(Dispatchers.IO) { fetchLatestHayalRelease(BuildConfig.DEBUG || ctx.packageName.endsWith(".debug"), ctx) } }
        release = check.getOrNull()
        message = when {
            check.isFailure -> "Güncelleme kontrolü başarısız: ${check.exceptionOrNull()?.message ?: "bağlantı hatası"}"
            release == null -> "Bu kanal için APK içeren uygun GitHub yayını bulunamadı."
            else -> "GitHub sürümü başarıyla alındı."
        }
        val now = System.currentTimeMillis()
        prefs.edit().putLong("last_check_time", now).apply()
        lastCheck = now; loading = false
    }
    val current = BuildConfig.VERSION_NAME
    val isNewer = release?.tag?.let { compareVersionLabels(it, current) > 0 } == true
    val notes = remember(release?.notes) { release?.notes?.let(::releaseNoteLines).orEmpty().map(::localizeReleaseLine).groupBy({ it.first }, { it.second }) }
    val checkedText = if (lastCheck > 0L) SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("tr", "TR")).format(Date(lastCheck)) else "Henüz kontrol edilmedi"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 30.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageHeader("Güncelleme Merkezi", "Yeni sürümler • yenilikler • güvenli kurulum", onBack)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF132A46), Color(0xFF171A32), Color(0xFF102D35))))
            .padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("HAYALOS UPDATE", color = Color(0xFF8BDFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Her zaman güncel.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Yüklü sürüm  $current", color = Color(0xFFCBD7E8), fontSize = 12.sp)
                }
                androidx.compose.material3.Icon(Icons.Rounded.SystemUpdate, null, tint = Color(0xFF8BDFFF), modifier = Modifier.size(36.dp))
            }
            Text(if (loading) "Sürüm aranıyor…" else if (isNewer) "● Yeni güncelleme hazır" else if (release != null) "✓ En güncel sürümdesin" else "○ Sürüm bulunamadı",
                color = if (isNewer) Color(0xFF8FF0B5) else Color(0xFFD7E3F3), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            GlassButton(if (loading) "Kontrol ediliyor…" else "Güncellemeleri kontrol et", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) { if (!loading && !installing) refresh++ }
        }

        Panel(Modifier.fillMaxWidth(), "Sürüm bilgisi") {
            if (loading) Text("Uyumlu sürüm ve değişiklik notları getiriliyor…", color = Ink.muted, fontSize = 11.sp)
            else if (release == null) {
                Text(message, color = Ink.muted, fontSize = 12.sp)
                Text("Son kontrol: $checkedText", color = Ink.muted, fontSize = 10.sp)
            } else {
                val r = release!!
                Text(if (isNewer) "YENİ SÜRÜM" else "SON YAYIN", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("HayalOS güncellemesi", color = Ink.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(r.tag, color = Ink.muted, fontSize = 11.sp)
                Text("Yayın tarihi: ${formatReleaseDate(r.publishedAt)}", color = Ink.muted, fontSize = 10.sp)
                Text(if (isNewer) "Bu sürüm cihazındaki sürümden daha yeni." else "Cihazındaki sürüm bu yayınla aynı veya daha yeni.", color = Ink.text, fontSize = 11.sp)
                if (isNewer) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassButton("APK'yı indir", Icons.Rounded.Download, Modifier.weight(1f)) {
                            val result = downloadHayalApk(ctx, r.apkUrl ?: "", r.tag)
                            Toast.makeText(ctx, result, Toast.LENGTH_LONG).show()
                            installMessage = result
                        }
                        GlassButton(if (installing) "Hazırlanıyor…" else "İndir ve güncelle", Icons.Rounded.SystemUpdate, Modifier.weight(1f)) {
                            if (!installing) {
                                installing = true; installProgress = 0; installMessage = "Güncelleme güvenli biçimde indiriliyor…"
                                scope.launch {
                                    val result = downloadAndInstallHayalApk(ctx, r.apkUrl ?: "", { installProgress = it })
                                    installMessage = result; installing = false
                                    Toast.makeText(ctx, result, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                    if (installing) {
                        androidx.compose.material3.LinearProgressIndicator(progress = { installProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = LocalTheme.current.hues.a)
                        Text("%$installProgress • Uygulamanın özel alanına aktarılıyor", color = Ink.muted, fontSize = 10.sp)
                    }
                    if (installMessage.isNotBlank()) Text(installMessage, color = LocalTheme.current.hues.a, fontSize = 11.sp)
                }
            }
        }

        if (notes.isNotEmpty()) Panel(Modifier.fillMaxWidth(), "Bu güncellemede neler değişti?") {
            listOf("YENİ ÖZELLİKLER", "DÜZELTMELER", "PERFORMANS", "TASARIM", "DİĞER GELİŞTİRMELER").filter { notes[it]?.isNotEmpty() == true }.forEach { heading ->
                Text(heading, color = LocalTheme.current.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                notes[heading].orEmpty().forEach { line ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("✦", color = LocalTheme.current.hues.a, fontSize = 13.sp)
                        Text(line, color = Ink.text, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Panel(Modifier.fillMaxWidth(), "Otomatik güncelleme") {
            Text(if (autoCheck) "Açık • İnternet varken arka planda düzenli kontrol yapılır." else "Kapalı • Güncellemeleri elle kontrol edebilirsin.", color = Ink.text, fontSize = 11.sp)
            Text("Son kontrol: $checkedText", color = Ink.muted, fontSize = 10.sp)
            GlassButton(if (autoCheck) "Otomatik kontrolü kapat" else "Otomatik kontrolü aç", Icons.Rounded.Refresh) {
                autoCheck = !autoCheck; HayalUpdateNotifier.setAutomaticCheck(ctx, autoCheck)
                Toast.makeText(ctx, if (autoCheck) "Otomatik kontrol açıldı" else "Otomatik kontrol kapatıldı", Toast.LENGTH_SHORT).show()
            }
        }

        Panel(Modifier.fillMaxWidth(), "İçerik güncellemeleri") {
            Text("Duvar kâğıdı kategorileri ve çevrim içi kataloglar, uygulamanın tamamını güncellemeden yenilenebilir.", color = Ink.muted, fontSize = 11.sp)
            Text(contentMessage, color = LocalTheme.current.hues.a, fontSize = 10.sp)
            if (contentLastCheck > 0L) Text("Son kontrol: " + SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(contentLastCheck)), color = Ink.muted, fontSize = 9.sp)
            GlassButton(if (contentChecking) "Kataloglar kontrol ediliyor…" else "İçerikleri şimdi kontrol et", Icons.Rounded.Refresh) {
                if (!contentChecking) {
                    contentChecking = true;
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { runCatching { RemoteContentUpdates.checkAndInstall(ctx) } }
                        contentMessage = result.fold({ it.message }, { "İçerik güncellemesi başarısız: ${it.message ?: "bağlantı hatası"}" })
                        contentLastCheck = RemoteContentUpdates.lastCheck(ctx); contentChecking = false
                    }
                }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Güvenli kurulum") {
            Text("APK, ortak İndirilenler klasörüne kaydedilmez; HayalOS'un özel kurulum oturumuna aktarılır. Son onayı Android'in güvenli paket yükleyicisi verir.", color = Ink.muted, fontSize = 10.sp)
        }
    }
}
