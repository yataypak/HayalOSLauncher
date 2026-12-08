package com.hayalos.launcher

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SuSearchHit(val title: String, val subtitle: String, val open: () -> Unit)

@Composable
private fun suFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color(0xFF172333),
    unfocusedContainerColor = Color(0xFF172333),
    cursorColor = Color(0xFF73E3D0),
    focusedBorderColor = Color(0xFF73E3D0),
    unfocusedBorderColor = Color(0xFF40536A),
    focusedLabelColor = Color(0xFF73E3D0),
    unfocusedLabelColor = Color(0xFF9DADBF),
    focusedPlaceholderColor = Color(0xFF8295AB),
    unfocusedPlaceholderColor = Color(0xFF8295AB)
)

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
        "acarmisin", "acabilir", "misin", "mi", "mu", "i", "u", "de", "da", "hey"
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
    var voiceReplies by remember { mutableStateOf(prefs.getBoolean("voice_replies", true)) }
    var hasUserCommand by remember { mutableStateOf(false) }
    var command by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("Merhaba, ben SU. Ne açmamı istersin?") }
    var listening by remember { mutableStateOf(false) }
    var wakeListening by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var searchHits by remember { mutableStateOf<List<SuSearchHit>>(emptyList()) }
    var aiStatus by remember { mutableStateOf("Yerel yapay zekâ henüz bağlanmadı.") }
    var ollamaUrl by remember { mutableStateOf(prefs.getString("ollama_url", "").orEmpty()) }
    var ollamaModel by remember { mutableStateOf(prefs.getString("ollama_model", "qwen3:4b").orEmpty()) }
    val scope = rememberCoroutineScope()
    val textToSpeech = remember(context) { TextToSpeech(context, null) }
    DisposableEffect(textToSpeech) { onDispose { runCatching { textToSpeech.stop(); textToSpeech.shutdown() } } }
    LaunchedEffect(textToSpeech, answer, aiBusy, hasUserCommand, voiceReplies) {
        if (hasUserCommand && voiceReplies && !aiBusy && answer.isNotBlank()) {
            runCatching {
                textToSpeech.language = Locale("tr", "TR")
                textToSpeech.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "su-response")
            }
        }
    }

    fun runAiCommand(raw: String) {
        if (aiBusy) return
        aiBusy = true
        answer = "SU yerel yapay zekâ ile isteğini değerlendiriyor…"
        scope.launch {
            try {
                val decision = withContext(Dispatchers.IO) {
                    SuLocalAi.decide(
                        baseUrl = ollamaUrl,
                        model = ollamaModel,
                        prompt = raw,
                        appNames = apps.map { "${it.label} (paket: ${it.pkg})" },
                        contentNames = IptvHomeContentRepository.read(context).map { it.title } +
                            runCatching { TvContentRepository.readPublishedPrograms(context).map { it.title } }.getOrDefault(emptyList())
                    )
                }
                answer = decision.reply
                when (decision.action) {
                    "open_app" -> {
                        val app = apps.maxByOrNull { suMatchScore(suNormalize(decision.target), it.label) }
                        if (app != null && suMatchScore(suNormalize(decision.target), app.label) >= 45) {
                            answer = "${app.label} açılıyor."
                            onOpenApp(app)
                        } else answer = "${decision.target} adlı yüklü bir uygulama bulamadım."
                    }
                    "open_tv_content" -> {
                        val catalog = IptvHomeContentRepository.read(context)
                        val item = catalog.maxByOrNull { suMatchScore(suNormalize(decision.target), it.title) }
                        if (item != null && suMatchScore(suNormalize(decision.target), item.title) >= 40) {
                            IptvHomeContentRepository.requestOpen(context, item.sourceId, item.id)
                            answer = "${item.title} açılıyor."
                            onNavigate("iptv")
                        } else {
                            val tvItem = runCatching { TvContentRepository.readPublishedPrograms(context) }
                                .getOrDefault(emptyList())
                                .maxByOrNull { suMatchScore(suNormalize(decision.target), it.title) }
                            if (tvItem != null && suMatchScore(suNormalize(decision.target), tvItem.title) >= 40) {
                                val intent = runCatching { Intent.parseUri(tvItem.intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull()
                                val opened = intent?.let { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess } == true
                                if (opened) answer = "${tvItem.title} açılıyor."
                                else {
                                    val provider = apps.firstOrNull { it.pkg == tvItem.packageName }
                                    if (provider != null) { answer = "${tvItem.title} için ${provider.label} açılıyor."; onOpenApp(provider) }
                                    else answer = "${tvItem.title} bulundu ancak uygulama açılamadı."
                                }
                            } else answer = "Bu adla eşleşen kayıtlı bir IPTV veya TV içeriği bulamadım."
                        }
                    }
                    "open_page" -> when (decision.target) {
                        "home" -> onNavigate("home")
                        "iptv" -> onNavigate("iptv")
                        "apps" -> onNavigate("apps")
                        "settings" -> onNavigate("settings")
                        "games" -> onNavigate("games")
                        "store" -> onNavigate("store")
                        else -> answer = "Bu sayfaya geçiş desteklenmiyor."
                    }
                    "open_app_settings" -> {
                        val app = apps.firstOrNull { it.pkg == decision.target }
                        if (app == null) {
                            answer = "Bu uygulama cihazda yüklü değil veya paket bilgisi bulunamadı."
                        } else {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${app.pkg}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            val opened = runCatching {
                                if (intent.resolveActivity(context.packageManager) == null) false
                                else { context.startActivity(intent); true }
                            }.getOrDefault(false)
                            answer = if (opened) "${app.label} uygulama bilgileri açılıyor." else "Uygulama bilgileri açılamadı."
                        }
                    }
                    "open_system_settings" -> {
                        val action = when (decision.target) {
                            "wifi" -> Settings.ACTION_WIFI_SETTINGS
                            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
                            "sound" -> Settings.ACTION_SOUND_SETTINGS
                            "display" -> Settings.ACTION_DISPLAY_SETTINGS
                            "apps" -> Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
                            "notifications" -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
                            "do_not_disturb" -> "android.settings.ZEN_MODE_SETTINGS"
                            else -> Settings.ACTION_SETTINGS
                        }
                        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (decision.target == "notifications") intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        val opened = runCatching {
                            if (intent.resolveActivity(context.packageManager) == null) false
                            else { context.startActivity(intent); true }
                        }.getOrDefault(false)
                        answer = if (opened) "Android ayarları açılıyor." else "Bu cihaz ilgili Android ayar ekranını sunmuyor."
                    }
                    "set_volume" -> {
                        val percent = decision.target.toIntOrNull()
                        if (percent == null || percent !in 0..100) {
                            answer = "Ses düzeyi 0 ile 100 arasında olmalı."
                        } else {
                            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            val targetVolume = (maxVolume * percent / 100f).toInt().coerceIn(0, maxVolume)
                            audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
                            answer = "Medya ses düzeyi yüzde $percent olarak ayarlandı."
                        }
                    }
                }
            } catch (e: Exception) {
                answer = "Yerel yapay zekâ hatası: ${e.message ?: "Bağlantı kurulamadı."}"
                aiStatus = "Bağlantı kurulamadı. Sunucu adresini ve Ollama durumunu kontrol et."
            } finally {
                aiBusy = false
            }
        }
    }

    fun searchEverything(raw: String) {
        val query = suTarget(raw).ifBlank { suNormalize(raw) }
        if (query.isBlank()) {
            searchHits = emptyList()
            answer = "Aramak istediğin uygulama, kanal, film veya dizinin adını yaz."
            return
        }
        val hits = mutableListOf<SuSearchHit>()
        fun matches(candidate: String): Boolean {
            val normalized = suNormalize(candidate)
            if (normalized.contains(query)) return true
            val words = query.split(' ').filter { it.length >= 2 }
            return words.isNotEmpty() && words.all { word -> normalized.split(' ').any { it.startsWith(word) || word.startsWith(it) && it.length >= 3 } }
        }
        apps.filter { matches(it.label) || matches(it.pkg) }
            .take(8).forEach { app ->
                hits += SuSearchHit(app.label, "Yüklü uygulama", {
                    answer = "${app.label} açılıyor."
                    onOpenApp(app)
                })
            }
        runCatching { IptvHomeContentRepository.read(context) }.getOrDefault(emptyList())
            .filter { matches(it.title) }
            .take(8).forEach { item ->
                hits += SuSearchHit(item.title, "IPTV • ${item.sourceName}", {
                    IptvHomeContentRepository.requestOpen(context, item.sourceId, item.id)
                    answer = "${item.title} açılıyor."
                    onNavigate("iptv")
                })
            }
        runCatching { TvContentRepository.readPublishedPrograms(context) }.getOrDefault(emptyList())
            .filter { suNormalize(it.title).contains(query) }
            .take(8).forEach { item ->
                hits += SuSearchHit(item.title, "TV içeriği • ${item.packageName.substringAfterLast('.')}", {
                    val intent = runCatching { Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull()
                    val opened = intent?.let { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess } == true
                    if (opened) answer = "${item.title} açılıyor."
                    else {
                        val provider = apps.firstOrNull { it.pkg == item.packageName }
                        if (provider != null) { answer = "${item.title} için ${provider.label} açılıyor."; onOpenApp(provider) }
                        else answer = "${item.title} bulundu ancak açılamadı."
                    }
                })
            }
        searchHits = hits.distinctBy { it.title + it.subtitle }
        answer = if (searchHits.isEmpty()) {
            "“$raw” için yüklü uygulamalarda veya kayıtlı TV kataloğunda sonuç bulamadım. Daha kısa bir ad deneyebilirsin."
        } else {
            "${searchHits.size} eşleşme bulundu. Açmak için sonuçlardan birini seç."
        }
    }

    fun runCommand(raw: String) {
        hasUserCommand = true
        val normalized = suNormalize(raw)
        val target = suTarget(raw).ifBlank { normalized }
        if (target.isBlank()) {
            answer = "Ne açmamı istediğini söyle veya yaz."
            return
        }

        val volumePercent = Regex("(?:ses|volume).*?(\\d{1,3})").find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (volumePercent != null && (normalized.contains("ses") || normalized.contains("volume"))) {
            val percent = volumePercent.coerceIn(0, 100)
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVolume * percent / 100f).toInt().coerceIn(0, maxVolume), 0)
            answer = "Medya ses düzeyi yüzde $percent olarak ayarlandı."
            return
        }

        val systemAction = when {
            normalized.contains("wifi") || normalized.contains("wi fi") -> Settings.ACTION_WIFI_SETTINGS
            normalized.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            normalized.contains("ekran ayar") || normalized.contains("goruntu ayar") -> Settings.ACTION_DISPLAY_SETTINGS
            normalized.contains("ses ayar") || normalized.contains("ses cikis") -> Settings.ACTION_SOUND_SETTINGS
            normalized.contains("bildirim ayar") -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
            normalized.contains("rahatsiz etme") -> "android.settings.ZEN_MODE_SETTINGS"
            else -> null
        }
        if (systemAction != null) {
            val intent = Intent(systemAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (systemAction == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            val opened = runCatching {
                if (intent.resolveActivity(context.packageManager) == null) false
                else { context.startActivity(intent); true }
            }.getOrDefault(false)
            answer = if (opened) "İlgili Android ayar ekranı açılıyor." else "Bu cihaz ilgili ayar ekranını sunmuyor."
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
            else -> searchEverything(raw)
        }
    }

    var voiceModelStatus by remember { mutableStateOf("Türkçe çevrimdışı ses modeli ilk kullanımda indirilir.") }
    val offlineSpeech = remember(context) { SuVoskSpeech() }
    DisposableEffect(offlineSpeech) { onDispose { offlineSpeech.stop() } }

    fun startOfflineListening() {
        if (listening) return
        wakeListening = false
        listening = true
        hasUserCommand = false
        answer = "Türkçe çevrimdışı ses modeli hazırlanıyor…"
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    offlineSpeech.prepare(context) { percent ->
                        voiceModelStatus = if (percent in 1..99) "Türkçe ses modeli indiriliyor: %$percent" else "Türkçe ses modeli hazırlanıyor…"
                    }
                }
                voiceModelStatus = "Türkçe çevrimdışı ses tanıma hazır."
                offlineSpeech.start(
                    onPartialText = { partial -> answer = "Dinliyorum: $partial" },
                    onRecognized = { spoken ->
                        listening = false
                        command = spoken
                        hasUserCommand = true
                        runCommand(spoken)
                    },
                    onFailure = { message ->
                        listening = false
                        hasUserCommand = true
                        answer = message
                    }
                )
                answer = "Dinliyorum. Komutunu söyle…"
            } catch (e: Exception) {
                listening = false
                hasUserCommand = true
                answer = "Çevrimdışı Türkçe ses tanıma başlatılamadı: ${e.message ?: "Model indirilemedi."}"
            }
        }
    }

    fun startWakeWordListening() {
        if (wakeListening || listening) return
        wakeListening = true
        listening = true
        hasUserCommand = false
        answer = "SU çağrı sözcüğünü bekliyor…"
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    offlineSpeech.prepare(context) { percent ->
                        voiceModelStatus = if (percent in 1..99) "Türkçe ses modeli indiriliyor: %$percent" else "Türkçe ses modeli hazırlanıyor…"
                    }
                }
                if (!voiceAllowed) {
                    offlineSpeech.stopListeningOnly()
                    wakeListening = false
                    listening = false
                    return@launch
                }
                voiceModelStatus = "Türkçe çevrimdışı ses tanıma hazır."
                offlineSpeech.startWakeWord(
                    onStatus = { message -> hasUserCommand = false; answer = message },
                    onCommand = { spoken -> command = spoken; hasUserCommand = true; runCommand(spoken) },
                    onFailure = { message ->
                        wakeListening = false
                        listening = false
                        hasUserCommand = true
                        answer = message
                    }
                )
                answer = "SU dinlemede. “Hey SU” diye seslenebilirsin."
            } catch (e: Exception) {
                wakeListening = false
                listening = false
                hasUserCommand = true
                answer = "SU dinleme başlatılamadı: ${e.message ?: "Türkçe model yüklenemedi."}"
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceAllowed) startWakeWordListening() else startOfflineListening()
        } else {
            listening = false
            wakeListening = false
            voiceAllowed = false
            prefs.edit().putBoolean("voice_allowed", false).apply()
            answer = "SU'yu dinlemeye almak için mikrofon izni gerekli."
        }
    }

    fun enableWakeWordListening() {
        if (!voiceAllowed || wakeListening || listening) return
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startWakeWordListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(voiceAllowed) {
        if (voiceAllowed) enableWakeWordListening()
        else {
            offlineSpeech.stopListeningOnly()
            wakeListening = false
            listening = false
        }
    }

    fun startVoiceCommand() {
        if (!voiceAllowed) {
            answer = "Önce SU ayarlarından sesli komut iznini etkinleştir."
            return
        }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startOfflineListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(Color(0xFF080B12)).padding(horizontal = 24.dp, vertical = 18.dp),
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
                Text("Sorularını yanıtlayabilir; uygulamaları, TV içeriklerini ve desteklenen sistem ayarlarını sesinle veya yazarak yönetebilirim.", color = Color(0xFFB9C6D7), fontSize = 12.sp)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF111925)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("“Hey SU” seslenmesini dinlesin", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Açıkken bu sayfada “Hey SU” veya “SU” seslenmesini bekler; sayfadan çıkınca mikrofon kapanır. İlk kullanımda yaklaşık 37 MB Türkçe model indirilir.", color = Color(0xFF9DADBF), fontSize = 10.sp)
                }
                Switch(checked = voiceAllowed, onCheckedChange = {
                    voiceAllowed = it
                    prefs.edit().putBoolean("voice_allowed", it).apply()
                    if (!it) {
                        offlineSpeech.stopListeningOnly()
                        listening = false
                        wakeListening = false
                        answer = "SU dinlemesi kapatıldı. Yazılı komutlar çalışmaya devam eder."
                    } else answer = "“Hey SU” seslenmesini dinlemeye hazırlanıyor. İlk kullanımda Android mikrofon iznini onayla."
                })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SU yanıtlarını sesli okusun", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Cihazda yüklü Türkçe konuşma sesini kullanır.", color = Color(0xFF9DADBF), fontSize = 10.sp)
                }
                Switch(checked = voiceReplies, onCheckedChange = {
                    voiceReplies = it
                    prefs.edit().putBoolean("voice_replies", it).apply()
                    if (!it) runCatching { textToSpeech.stop() }
                })
            }
        }
        OutlinedTextField(
            value = command,
            onValueChange = { command = it; searchHits = emptyList() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("SU'da ara veya aç") },
            placeholder = { Text("Örn. YouTube, TRT 1, film adı…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runCommand(command) }),
            colors = suFieldColors()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Ara / Aç", Icons.Rounded.Search, onClick = { runCommand(command) })
            GlassButton("SU'ya sor", Icons.Rounded.SmartToy, onClick = {
                if (command.isNotBlank()) runAiCommand(command)
                else answer = "SU'ya sormak istediğin şeyi yaz."
            })
            GlassButton(if (wakeListening) "SU dinliyor" else if (listening) "Dinleniyor…" else "Sesli komut", Icons.Rounded.Mic, onClick = {
                if (wakeListening) {
                    offlineSpeech.stopListeningOnly()
                    wakeListening = false
                    listening = false
                    answer = "SU çağrı sözcüğü dinlemesi durduruldu."
                } else startVoiceCommand()
            })
        }
        if (searchHits.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFF111B28)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("ARAMA SONUÇLARI", color = Color(0xFF73E3D0), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                searchHits.forEach { hit ->
                    FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(10.dp), onClick = {
                        searchHits = emptyList()
                        hit.open()
                    }) { focused ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (focused) Color(0xFF24465A) else Color(0xFF192636))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(hit.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(hit.subtitle, color = Color(0xFF9DADBF), fontSize = 8.sp)
                            }
                            Text("AÇ ›", color = Color(0xFFFFD46B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Text(voiceModelStatus, color = Color(0xFF9DADBF), fontSize = 10.sp)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF101722)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("SU'NUN YANITI", color = Color(0xFFFFD46B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(answer, color = Color.White, fontSize = 13.sp)
        }
        OutlinedTextField(
            value = ollamaUrl,
            onValueChange = { ollamaUrl = it; prefs.edit().putString("ollama_url", it).apply() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ücretsiz yerel Ollama sunucu adresi") },
            placeholder = { Text("http://192.168.1.20:11434") },
            singleLine = true,
            colors = suFieldColors()
        )
        OutlinedTextField(
            value = ollamaModel,
            onValueChange = { ollamaModel = it; prefs.edit().putString("ollama_model", it).apply() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Model adı") },
            placeholder = { Text("qwen3:4b") },
            singleLine = true,
            colors = suFieldColors()
        )
        GlassButton(if (aiBusy) "Bağlanıyor…" else "Ollama bağlantısını test et", Icons.Rounded.SmartToy, onClick = {
            if (!aiBusy) {
                aiBusy = true
                aiStatus = "Ollama sunucusu kontrol ediliyor…"
                scope.launch {
                    val result = withContext(Dispatchers.IO) { runCatching { SuLocalAi.testConnection(ollamaUrl, ollamaModel) } }
                    aiStatus = result.getOrElse { it.message ?: "Bağlantı başarısız." }
                    answer = aiStatus
                    aiBusy = false
                }
            }
        })
        Text(aiStatus, color = Color(0xFF9DADBF), fontSize = 10.sp)
        Text("Örnekler: “YouTube’u aç” • “Wi-Fi ayarlarını aç” • “Bluetooth ayarlarını aç” • “Medya sesini yüzde 35 yap” • “TRT 1 kanalını aç”",
            color = Color(0xFF9DADBF), fontSize = 10.sp)
        Text("Ücretsiz AI, ev ağındaki Ollama sunucusunda çalışır. Sunucu için bilgisayar/NAS gerekir; ücretli API anahtarı kullanılmaz. Ses tanıma Android cihazın konuşma hizmetini kullanır.",
            color = Color(0xFF7F8DA0), fontSize = 9.sp)
    }
}
