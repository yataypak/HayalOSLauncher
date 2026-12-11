package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun updateReleaseNoteLines(body: String): List<String> = body
    .lineSequence()
    .map { it.trim() }
    .filter { line ->
        line.isNotBlank() &&
            line !in setOf("---", "___", "***") &&
            !line.startsWith("Sürüm:", true) &&
            !line.startsWith("Kaynak commit:", true) &&
            !line.startsWith("Full Changelog", true) &&
            !line.startsWith("https://github.com/", true)
    }
    .take(40)
    .toList()

private data class UpdateNoteGroup(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val lines: List<String>)

private fun updateNoteGroups(body: String): List<UpdateNoteGroup> {
    val buckets = linkedMapOf("Yenilikler" to mutableListOf<String>(), "Eklenenler" to mutableListOf<String>(), "Hata düzeltmeleri" to mutableListOf<String>(), "İyileştirmeler" to mutableListOf<String>())
    var active = "Yenilikler"
    updateReleaseNoteLines(body).forEach { line ->
        val heading = line.trim().trimStart('#', '-', '*', ' ').lowercase(Locale.ROOT)
        active = when {
            heading.contains("hata") || heading.contains("bug") || heading.contains("crash") -> "Hata düzeltmeleri"
            heading.contains("eklenen") || heading.contains("added") || heading.contains("yeni özellik") -> "Eklenenler"
            heading.contains("iyileştir") || heading.contains("performans") || heading.contains("improve") -> "İyileştirmeler"
            heading.contains("yenilik") || heading.contains("what's new") || heading.contains("değişiklik") -> "Yenilikler"
            else -> active
        }
        if (!line.startsWith("#") && !line.startsWith("**")) buckets.getValue(active).add(line.removePrefix("- ").removePrefix("• "))
    }
    val icons = mapOf("Yenilikler" to Icons.Rounded.SystemUpdate, "Eklenenler" to Icons.Rounded.Refresh, "Hata düzeltmeleri" to Icons.Rounded.Refresh, "İyileştirmeler" to Icons.Rounded.SystemUpdate)
    return buckets.mapNotNull { (title, items) -> if (items.isEmpty()) null else UpdateNoteGroup(title, icons.getValue(title), items) }
}

private fun updateDateLabel(raw: String): String {
    if (raw.isBlank()) return "Yayın tarihi belirtilmemiş"
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(raw) ?: return@runCatching "Yayın tarihi belirtilmemiş"
        SimpleDateFormat("dd MMMM yyyy • HH:mm", Locale("tr", "TR")).format(date)
    }.getOrDefault("Yayın tarihi belirtilmemiş")
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_update", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(true) }
    var check by remember { mutableStateOf<HayalUpdateCheck?>(null) }
    var lastCheck by remember { mutableLongStateOf(prefs.getLong("last_check_time", 0L)) }
    var installing by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var installState by remember { mutableStateOf(prefs.getString("install_state", "").orEmpty()) }
    var installMessage by remember { mutableStateOf(prefs.getString("install_message", "").orEmpty()) }
    var contentChecking by remember { mutableStateOf(false) }
    var contentMessage by remember { mutableStateOf("İçerik katalogları kontrol edilmeyi bekliyor.") }
    var contentLastCheck by remember { mutableLongStateOf(RemoteContentUpdates.lastCheck(context)) }
    var shareDiagnostics by remember { mutableStateOf(HayalDiagnostics.shareConsent(context)) }

    DisposableEffect(context) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { refreshKey++ }
        }
        runCatching { connectivity?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { connectivity?.unregisterNetworkCallback(callback) } }
    }

    LaunchedEffect(refreshKey) {
        checking = true
        check = withContext(Dispatchers.IO) { HayalUpdateManager.checkForUpdate(context) }
        lastCheck = prefs.getLong("last_check_time", System.currentTimeMillis())
        checking = false
    }

    LaunchedEffect(Unit) {
        while (true) {
            val latestState = prefs.getString("install_state", "").orEmpty()
            val latestMessage = prefs.getString("install_message", "").orEmpty()
            if (latestState != installState) installState = latestState
            if (latestMessage != installMessage) installMessage = latestMessage
            delay(900)
        }
    }

    val release = check?.release
    val isNewer = release?.let { HayalUpdateManager.compareVersions(it.tag, BuildConfig.VERSION_NAME) > 0 } == true
    val debugChannel = BuildConfig.DEBUG || context.packageName.endsWith(".debug")
    val currentVersion = BuildConfig.VERSION_NAME
    val checkedText = if (lastCheck > 0L) {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("tr", "TR")).format(Date(lastCheck))
    } else "Henüz kontrol edilmedi"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 30.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("Güncelleme Merkezi", "Sürüm kontrolü • güvenli indirme • Android kurulum onayı", onBack)

        Panel(Modifier.fillMaxWidth(), "HayalOS sürüm durumu") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("YÜKLÜ SÜRÜM", color = Ink.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(currentVersion, color = Ink.text, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (debugChannel) "Geliştirme kanalı" else "Dağıtım kanalı", color = Ink.muted, fontSize = 11.sp)
                }
                androidx.compose.foundation.layout.Box(
                    Modifier.size(54.dp).clip(CircleShape).background(LocalTheme.current.hues.a.copy(alpha = .13f)),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = LocalTheme.current.hues.a,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(7.dp).clip(CircleShape).background(
                        when {
                            checking -> Color(0xFFFFC857)
                            check?.failed == true -> Color(0xFFFF8A80)
                            isNewer -> Color(0xFF69D99A)
                            else -> Color(0xFF69D99A)
                        }
                    )
                )
                Text(
                    when {
                        checking -> "GitHub yayınları kontrol ediliyor"
                        check?.failed == true -> "Sürüm kontrolünde bağlantı hatası"
                        isNewer -> "Yeni sürüm bulundu"
                        release != null -> "HayalOS güncel"
                        else -> check?.message ?: "Yayın bilgisi bekleniyor"
                    },
                    color = Ink.text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )
                Text("Son kontrol: $checkedText", color = Ink.muted, fontSize = 9.sp)
            }
            if (check?.message?.isNotBlank() == true) {
                Text(check!!.message, color = Ink.muted, fontSize = 10.sp)
            }
            GlassButton(
                if (checking) "Sürümler kontrol ediliyor…" else "Güncellemeleri kontrol et",
                Icons.Rounded.Refresh,
                Modifier.fillMaxWidth()
            ) {
                if (!checking && !installing) refreshKey++
            }
        }

        Panel(Modifier.fillMaxWidth(), "Yayın bilgisi") {
            if (checking) {
                Text("Sürüm bilgileri güvenli bağlantı üzerinden alınıyor…", color = Ink.muted, fontSize = 11.sp)
            } else if (release == null) {
                Text(check?.message ?: "Bu kanal için uygun yayın bulunamadı.", color = Ink.muted, fontSize = 11.sp)
            } else {
                Text(if (isNewer) "YENİ SÜRÜM" else "SON YAYIN", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(release.title, color = Ink.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(release.tag, color = Ink.muted, fontSize = 11.sp)
                Text("Yayın tarihi: ${updateDateLabel(release.publishedAt)}", color = Ink.muted, fontSize = 10.sp)
                Text(
                    if (isNewer) "Bu sürüm cihazındaki sürümden daha yeni." else "Cihazındaki sürüm bu yayından daha yeni veya aynı.",
                    color = Ink.text,
                    fontSize = 11.sp
                )
                if (isNewer) {
                    GlassButton(
                        "APK'yı doğrudan İndirilenler'e indir",
                        Icons.Rounded.SystemUpdate,
                        Modifier.fillMaxWidth()
                    ) {
                        runCatching {
                            HayalUpdateManager.downloadApkToDownloads(context, release)
                        }.onSuccess {
                            Toast.makeText(context, "HayalOS APK indiriliyor. Tamamlandığında İndirilenler klasöründe olacak.", Toast.LENGTH_LONG).show()
                        }.onFailure {
                            Toast.makeText(context, "APK indirme başlatılamadı: ${it.message ?: "bilinmeyen hata"}", Toast.LENGTH_LONG).show()
                        }
                    }
                    GlassButton(
                        when {
                            installing -> "Güncelleme hazırlanıyor…"
                            installState == "paused" -> "İndirmeye Devam Et"
                            else -> "İndir ve Güncelle"
                        },
                        Icons.Rounded.SystemUpdate,
                        Modifier.fillMaxWidth()
                    ) {
                        if (!installing) {
                            installing = true
                            progress = 0
                            installMessage = "Güncelleme indiriliyor ve doğrulanıyor…"
                            installState = "downloading"
                            prefs.edit().putString("install_state", installState).putString("install_message", installMessage).apply()
                            scope.launch {
                                val result = HayalUpdateManager.downloadAndInstall(context, release) { value ->
                                    scope.launch { progress = value }
                                }
                                installMessage = prefs.getString("install_message", result).orEmpty().ifBlank { result }
                                installState = prefs.getString("install_state", "failed").orEmpty()
                                installing = false
                                Toast.makeText(context, installMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    if (installing) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = LocalTheme.current.hues.a
                        )
                        Text("%$progress • İndirme ve güvenlik doğrulaması", color = Ink.muted, fontSize = 10.sp)
                    }
                }
            }
        }

        if (installState.isNotBlank() && installState !in setOf("idle", "none")) {
            Panel(Modifier.fillMaxWidth(), "Kurulum durumu") {
                val label = when (installState) {
                    "downloading", "resuming" -> "Güncelleme indiriliyor ve hazırlanıyor."
                    "paused" -> "İndirme duraklatıldı. İndirilen bölüm korundu; devam ettirebilirsin."
                    "submitted" -> "APK doğrulandı ve Android kurulum sistemine gönderildi."
                    "awaiting_confirmation" -> "Android kurulum onayı bekleniyor."
                    "confirmation_blocked" -> "Android kurulum ekranı otomatik açılamadı."
                    "confirmation_missing" -> "Android kurulum onayı alınamadı."
                    "permission_required" -> "HayalOS için APK yükleme izni gerekli."
                    "completed" -> "Güncelleme başarıyla tamamlandı."
                    "failed" -> "Güncelleme kurulamadı."
                    else -> installMessage.ifBlank { "Kurulum durumu: $installState" }
                }
                Text(label, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                if (installMessage.isNotBlank()) Text(installMessage, color = Ink.muted, fontSize = 11.sp)
                if (installState == "permission_required") {
                    GlassButton("APK yükleme iznini aç", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) {
                        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                            .onFailure { Toast.makeText(context, "Android APK yükleme ayarları açılamadı.", Toast.LENGTH_LONG).show() }
                    }
                }
                if (installState == "awaiting_confirmation" || installState == "confirmation_blocked") {
                    GlassButton("Android kurulum onayını aç", Icons.Rounded.SystemUpdate, Modifier.fillMaxWidth()) {
                        val saved = prefs.getString("install_confirmation_intent", null)
                        val result = runCatching {
                            require(!saved.isNullOrBlank()) { "Bekleyen kurulum onayı bulunamadı. Güncellemeyi yeniden indir." }
                            val confirmation = Intent.parseUri(saved, Intent.URI_INTENT_SCHEME)
                            confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            context.startActivity(confirmation)
                        }
                        if (result.isFailure) {
                            installMessage = "Kurulum ekranı açılamadı: ${result.exceptionOrNull()?.message ?: "bilinmeyen hata"}"
                            prefs.edit().putString("install_message", installMessage).apply()
                            Toast.makeText(context, installMessage, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }

        val noteGroups = remember(release?.notes) { release?.notes?.let(::updateNoteGroups).orEmpty() }
        if (noteGroups.isNotEmpty()) {
            Panel(Modifier.fillMaxWidth(), "Sürüm notları • ${noteGroups.sumOf { it.lines.size }} madde") {
                noteGroups.forEach { group ->
                    Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(group.icon, contentDescription = null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(18.dp))
                        Text(group.title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                    }
                    group.lines.forEach { line ->
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.Top) {
                            Text("•", color = LocalTheme.current.hues.a, fontSize = 12.sp)
                            Text(line, color = Ink.text, fontSize = 11.sp, modifier = Modifier.padding(start = 7.dp))
                        }
                    }
                }
            }
        }

        Panel(Modifier.fillMaxWidth(), "İndirme geçmişi") {
            val history = remember(installState, installMessage, progress) { HayalUpdateManager.downloadHistory(context).take(8) }
            if (history.isEmpty()) {
                Text("Henüz bir HayalOS APK indirme işlemi kaydedilmedi.", color = Ink.muted, fontSize = 10.sp)
            } else {
                history.forEach { item ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(item.tag, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                when (item.state) {
                                    "downloading" -> "İndiriliyor %${item.progress}"
                                    "resuming" -> "Devam ediyor"
                                    "awaiting_confirmation" -> "Onay bekliyor"
                                    "completed" -> "Tamamlandı"
                                    "failed" -> "Başarısız"
                                    "paused" -> "Duraklatıldı"
                                    else -> item.state
                                },
                                color = if (item.state == "failed") Color(0xFFFF8A80) else LocalTheme.current.hues.a,
                                fontSize = 9.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Text(item.message, color = Ink.muted, fontSize = 9.sp)
                        Text(SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(item.updatedAt)), color = Ink.muted, fontSize = 8.sp)
                    }
                    androidx.compose.material3.HorizontalDivider()
                }
            }
        }

        Panel(Modifier.fillMaxWidth(), "Çökme raporları ve izinli paylaşım") {
            Text(if (HayalDiagnostics.hasCrashReport(context)) "Son uygulama çökmesi için yerel tanılama raporu hazır." else "Henüz kaydedilmiş bir uygulama çökme raporu yok.", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text("Rapor cihazda saklanır; HayalOS bunu kendiliğinden internete göndermez. Paylaşım izni açılırsa rapor Android paylaşım penceresinde gösterilir ve hedefi sen seçersin.", color = Ink.muted, fontSize = 10.sp)
            GlassButton(if (shareDiagnostics) "Rapor paylaşım izni: Açık" else "Rapor paylaşım izni ver", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) {
                shareDiagnostics = !shareDiagnostics
                HayalDiagnostics.setShareConsent(context, shareDiagnostics)
            }
            GlassButton("Tanılama raporunu paylaş", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) {
                val result = runCatching {
                    require(shareDiagnostics) { "Önce rapor paylaşım iznini açmalısın." }
                    context.startActivity(HayalDiagnostics.createShareIntent(context))
                }
                result.onFailure { Toast.makeText(context, it.message ?: "Rapor paylaşımı açılamadı.", Toast.LENGTH_LONG).show() }
            }
            Text("Paylaşım başlamadan önce Android hedef uygulamayı seçmeni ister. İzin dilediğin zaman kapatılabilir.", color = Ink.muted, fontSize = 9.sp)
        }
        Panel(Modifier.fillMaxWidth(), "Tanılama ve hata geçmişi") {
            val latestError = when { installState in setOf("failed", "paused") -> installMessage; check?.failed == true -> check?.message.orEmpty(); else -> "" }
            val latestCode = latestError.substringBefore(" •").takeIf { it.startsWith("UPD-") }.orEmpty()
            if (latestError.isBlank()) {
                Text("Güncelleme sisteminde kayıtlı bir hata yok. Uygulama çökme raporları kişisel veri içermeden ve kullanıcı izniyle ayrı bir tanılama kaydına alınmalıdır.", color = Ink.muted, fontSize = 10.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFFFF8A80), modifier = Modifier.size(18.dp))
                    Text("Son güncelleme hatası", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
                if (latestCode.isNotBlank()) {
                    Text("Hata kodu: $latestCode", color = Color(0xFFFF8A80), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(HayalUpdateManager.errorExplanation(latestCode), color = Ink.muted, fontSize = 10.sp)
                }
                Text(latestError, color = Ink.muted, fontSize = 10.sp)
            }
        }

        Panel(Modifier.fillMaxWidth(), "İçerik katalogları") {
            Text(
                "Duvar kâğıdı kategorileri gibi uygulama kodu içermeyen kataloglar ayrı ve doğrulanmış veri akışıyla güncellenir.",
                color = Ink.muted,
                fontSize = 11.sp
            )
            Text(contentMessage, color = LocalTheme.current.hues.a, fontSize = 10.sp)
            if (contentLastCheck > 0L) {
                Text(
                    "Son kontrol: " + SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(contentLastCheck)),
                    color = Ink.muted,
                    fontSize = 9.sp
                )
            }
            GlassButton(if (contentChecking) "Kataloglar kontrol ediliyor…" else "Katalogları şimdi kontrol et", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) {
                if (!contentChecking) {
                    contentChecking = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { runCatching { RemoteContentUpdates.checkAndInstall(context) } }
                        contentMessage = result.fold({ it.message }, { "Katalog güncellemesi başarısız: ${it.message ?: "bağlantı hatası"}" })
                        contentLastCheck = RemoteContentUpdates.lastCheck(context)
                        contentChecking = false
                    }
                }
            }
        }

        Panel(Modifier.fillMaxWidth(), "Güvenli kurulum") {
            Text(
                "İndirilen dosyanın boyutu ve SHA-256 özeti kontrol edilir. Ardından paket adı, sürüm numarası ve kurulu HayalOS imzası doğrulanır. Son kurulum onayını Android verir.",
                color = Ink.muted,
                fontSize = 10.sp
            )
        }
    }
}
