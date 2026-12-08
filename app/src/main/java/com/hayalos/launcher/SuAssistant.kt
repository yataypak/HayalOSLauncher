package com.hayalos.launcher

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private fun suNormalize(value: String): String = value.lowercase(Locale("tr", "TR"))
    .replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u')
    .replace('ş', 's').replace('ö', 'o').replace('ç', 'c')
    .replace(Regex("[^a-z0-9 ]"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

private fun suTarget(value: String): String {
    val ignored = setOf(
        "su", "asistan", "bana", "lutfen", "bir", "bu", "su", "sunu", "sunu", "o",
        "kanal", "kanali", "kanalini", "film", "filmi", "filmini", "dizi", "diziyi",
        "dizisinin", "bolum", "bolumu", "bolumunu", "uygulama", "uygulamayi",
        "uygulamasini", "icerik", "icerigi", "ac", "ac", "baslat", "oynat", "izle",
        "getir", "goster", "bul", "ara", "arama", "gec", "git", "cal", "seyret",
        "acarmisin", "acabilir", "misin", "mi", "mu", "i", "u", "de", "da"
    )
    return suNormalize(value).split(' ').filter { it.isNotBlank() && it !in ignored }.joinToString(" ")
}

private fun suMatchScore(target: String, title: String): Int {
    val candidate = suNormalize(title)
    if (candidate.isBlank() || target.isBlank()) return 0
    if (candidate == target) return 1000
    if (candidate.contains(target)) return 800 + target.length
    if (target.contains(candidate) && candidate.length >= 3) return 650 + candidate.length
    val targetWords = target.split(' ').filter { it.length > 1 }.toSet()
    val candidateWords = candidate.split(' ').filter { it.length > 1 }.toSet()
    val common = targetWords.intersect(candidateWords).size
    if (common == 0) return 0
    return (common * 100 / maxOf(1, candidateWords.size + targetWords.size - common))
}

@Composable
fun SuAssistantPage(
    apps: List<TvApp>,
    onOpenApp: (TvApp) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("hayalos_su_assistant", Context.MODE_PRIVATE) }
    var voiceAllowed by remember { mutableStateOf(prefs.getBoolean("voice_allowed", false)) }
    var command by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Merhaba, ben SU. Ne açmamı istersin?") }
    var listening by remember { mutableStateOf(false) }

    fun runCommand(raw: String) {
        val normalized = suNormalize(raw)
        val target = suTarget(raw).ifBlank { normalized }
        if (target.isBlank()) {
            answer = "Ne açmamı istediğini söyle veya yaz."
            return
        }

        val asksForContent = listOf("kanal", "film", "dizi", "bolum", "episode", "movie", "series")
            .any { normalized.contains(it) }
        val cachedContent = runCatching { IptvHomeContentRepository.read(context) }.getOrDefault(emptyList())
        val contentMatch = cachedContent
            .map { it to suMatchScore(target, it.title) }
            .filter { it.second >= 45 }
            .maxByOrNull { it.second }
            ?.first

        if (asksForContent && contentMatch != null) {
            IptvHomeContentRepository.requestOpen(context, contentMatch.sourceId, contentMatch.id)
            answer = "${contentMatch.title} açılıyor."
            onNavigate("iptv")
            return
        }

        val publishedTvMatch = if (asksForContent) {
            runCatching { TvContentRepository.readPublishedPrograms(context) }
                .getOrDefault(emptyList())
                .map { it to suMatchScore(target, it.title) }
                .filter { it.second >= 45 }
                .maxByOrNull { it.second }
                ?.first
        } else null

        if (publishedTvMatch != null) {
            val deepLink = runCatching {
                publishedTvMatch.intentUri.takeIf { it.isNotBlank() }?.let {
                    Intent.parseUri(it, Intent.URI_INTENT_SCHEME)
                }
            }.getOrNull()
            val opened = deepLink?.let {
                runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
            } == true
            if (opened) {
                answer = "${publishedTvMatch.title} açılıyor."
                return
            }
            val providerApp = apps.firstOrNull { it.pkg == publishedTvMatch.packageName }
            if (providerApp != null) {
                answer = "${publishedTvMatch.title} için ${providerApp.label} açılıyor."
                onOpenApp(providerApp)
                return
            }
        }

        val appMatch = apps
            .map { it to suMatchScore(target, it.label) }
            .filter { it.second >= 45 }
            .maxByOrNull { it.second }
            ?.first
        if (appMatch != null) {
            answer = "${appMatch.label} açılıyor."
            onOpenApp(appMatch)
            return
        }

        if (contentMatch != null) {
            IptvHomeContentRepository.requestOpen(context, contentMatch.sourceId, contentMatch.id)
            answer = "${contentMatch.title} açılıyor."
            onNavigate("iptv")
            return
        }

        when {
            normalized.contains("canli tv") || normalized.contains("iptv") -> {
                answer = "Canlı TV açılıyor."
                onNavigate("iptv")
            }
            normalized.contains("ayar") -> {
                answer = "Ayarlar açılıyor."
                onNavigate("settings")
            }
            normalized.contains("uygulama") -> {
                answer = "Uygulama merkezi açılıyor."
                onNavigate("apps")
            }
            else -> answer = "“${raw.trim()}” için eşleşen bir uygulama veya kayıtlı IPTV içeriği bulamadım. İçerik kaynağını yenileyebilir ya da adını daha açık söyleyebilirsin."
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        listening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                command = spoken
                runCommand(spoken)
            } else answer = "Sesini anlayamadım. Bir kez daha deneyebilirsin."
        } else {
            answer = "Sesli komut tamamlanmadı."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            listening = true
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "SU'ya ne açmasını istediğini söyle")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            runCatching { speechLauncher.launch(intent) }.onFailure {
                listening = false
                answer = "Bu cihazda kullanılabilir bir ses tanıma hizmeti bulunamadı."
            }
        } else {
            listening = false
            answer = "Sesli komut için mikrofon izni gerekli. İzni Android ayarlarından açabilirsin."
        }
    }

    fun startVoiceCommand() {
        if (!voiceAllowed) {
            answer = "Önce SU ayarlarından sesli komut iznini etkinleştir."
            return
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "SU'ya ne açmasını istediğini söyle")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            listening = true
            runCatching { speechLauncher.launch(intent) }.onFailure {
                listening = false
                answer = "Bu cihazda kullanılabilir bir ses tanıma hizmeti bulunamadı."
            }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF080B12)).padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Geri", Icons.Rounded.ArrowBack, onClick = onBack)
            Spacer(Modifier.width(14.dp))
            Text("SU • AKILLI ASİSTAN", color = Color(0xFFFFD46B), fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF172A3C), Color(0xFF10151F), Color(0xFF251B30))))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(62.dp).clip(RoundedCornerShape(19.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF4D9DAD), Color(0xFF6756A5)))),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(Icons.Rounded.SmartToy, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Merhaba, ben SU.", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Uygulamalarını ve kayıtlı TV içeriklerini sesinle veya yazarak açabilirim.", color = Color(0xFFB9C6D7), fontSize = 12.sp)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF111925)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sesli komutlara izin ver", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Mikrofon yalnızca Sesli Komut düğmesine bastığında kullanılır.", color = Color(0xFF9DADBF), fontSize = 10.sp)
                }
                Switch(checked = voiceAllowed, onCheckedChange = {
                    voiceAllowed = it
                    prefs.edit().putBoolean("voice_allowed", it).apply()
                    if (!it) {
                        listening = false
                        answer = "Sesli komut izni kapatıldı. Yazılı komutlar çalışmaya devam eder."
                    } else answer = "Sesli komut izni etkin. İlk kullanımda Android mikrofon iznini de onaylaman gerekir."
                })
            }
        }
        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("SU'ya ne açmasını istediğini yaz") },
            placeholder = { Text("Örn. TRT 1 kanalını aç") },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Komutu gönder", Icons.Rounded.Send, onClick = { runCommand(command) })
            GlassButton(if (listening) "Dinleniyor…" else "Sesli komut", Icons.Rounded.Mic, onClick = { startVoiceCommand() })
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF101722)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("SU'NUN YANITI", color = Color(0xFFFFD46B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(answer, color = Color.White, fontSize = 13.sp)
        }
        Text("Örnekler: “YouTube’u aç” • “TRT 1 kanalını aç” • “Şu filmi oynat” • “Canlı TV’ye git”",
            color = Color(0xFF9DADBF), fontSize = 10.sp)
        Text("Not: Bu sürümde komutlar cihazda ve kayıtlı IPTV kataloğunda eşleştirilir. Serbest sohbet ve genel bilgi için ayrıca güvenli bir yapay zekâ servis bağlantısı gerekir.",
            color = Color(0xFF7F8DA0), fontSize = 9.sp)
    }
}
