package com.hayalos.launcher

import android.content.Context
import android.app.Activity
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.widget.Toast
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.Settings
import android.util.Base64
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class HayalProfile(val title: String) { MAIN("Ana kullanıcı"), CHILD("Çocuk"), GUEST("Misafir") }

/** HayalOS gelişmiş özellikleri. PIN hiçbir zaman açık metin olarak saklanmaz. */
class AdvancedPrefs(context: Context) {
    private val p = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE)
    private val repository = HayalSettingsRepository(context)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dataStoreValues: Map<String, Any> = emptyMap()
    private val themeDockRows = mutableStateMapOf<String, Int>()

    private fun saveValue(key: String, value: Any) {
        when (value) {
            is String -> p.edit().putString(key, value).apply()
            is Boolean -> p.edit().putBoolean(key, value).apply()
            is Int -> p.edit().putInt(key, value).apply()
            is Set<*> -> p.edit().putStringSet(key, value.filterIsInstance<String>().toSet()).apply()
        }
        io.launch { repository.setConfigValue(key, value) }
    }

    var profile by mutableStateOf(
        runCatching { HayalProfile.valueOf(p.getString("profile", "MAIN") ?: "MAIN") }.getOrDefault(HayalProfile.MAIN)
    )
        private set
    var bootSound by mutableStateOf(p.getBoolean("boot_sound", false))
        private set
    var soundProfile by mutableStateOf(p.getString("sound_profile", "standard") ?: "standard")
        private set
    var dockRows by mutableStateOf(p.getInt("dock_rows", 1).coerceIn(1, 2))
        private set

    init {
        io.launch {
            dataStoreValues = repository.configValues().first()
            dataStoreValues["profile"]?.let { raw -> profile = runCatching { HayalProfile.valueOf(raw as String) }.getOrDefault(HayalProfile.MAIN) }
            (dataStoreValues["boot_sound"] as? Boolean)?.let { bootSound = it }
            (dataStoreValues["sound_profile"] as? String)?.let { soundProfile = it }
            (dataStoreValues["dock_rows"] as? Int)?.let { dockRows = it.coerceIn(1, 2) }
            Themes.forEach { theme ->
                (dataStoreValues["dock_rows.${theme.id}"] as? Int)?.let { themeDockRows[theme.id] = it.coerceIn(1, 2) }
            }
        }
    }

    val hasPin: Boolean get() = !p.getString("pin_hash", null).isNullOrBlank()

    fun changeProfile(value: HayalProfile) {
        profile = value
        saveValue("profile", value.name)
    }

    fun changeBootSound(value: Boolean) {
        bootSound = value
        saveValue("boot_sound", value)
    }

    fun changeDockRows(value: Int) {
        dockRows = value.coerceIn(1, 2)
        saveValue("dock_rows", dockRows)
    }

    fun dockRowsFor(themeId: String): Int = themeDockRows.getOrPut(themeId) { (dataStoreValues["dock_rows." + themeId] as? Int ?: p.getInt("dock_rows." + themeId, dockRows)).coerceIn(1, 2) }
    fun changeDockRows(themeId: String, value: Int) { val next = value.coerceIn(1, 2); themeDockRows[themeId] = next; saveValue("dock_rows." + themeId, next) }

    fun setSoundProfile(context: Context, value: String) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val pct = when (value) {
            "cinema" -> 85
            "night" -> 30
            "dialogue" -> 60
            "music" -> 78
            else -> 70
        }
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (max * pct / 100).coerceIn(0, max), 0) }
        soundProfile = value
        saveValue("sound_profile", value)
    }

    fun setPin(pin: String): Boolean {
        if (pin.length !in 4..8 || pin.any { !it.isDigit() }) return false
        return try {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = hashPin(pin, salt)
            p.edit().putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP)).apply()
            true
        } catch (_: Exception) { false }
    }

    fun verifyPin(pin: String): Boolean {
        return try {
            val salt = Base64.decode(p.getString("pin_salt", "") ?: "", Base64.NO_WRAP)
            val expected = Base64.decode(p.getString("pin_hash", "") ?: "", Base64.NO_WRAP)
            val actual = hashPin(pin, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) { false }
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    fun allowedPackages(): Set<String> = (dataStoreValues["child_allowed"] as? Set<*>)?.filterIsInstance<String>()?.toSet() ?: p.getStringSet("child_allowed", emptySet())?.toSet() ?: emptySet()

    fun toggleAllowed(pkg: String) {
        val set = allowedPackages().toMutableSet()
        if (!set.add(pkg)) set.remove(pkg)
        dataStoreValues = dataStoreValues + ("child_allowed" to set.toSet())
        saveValue("child_allowed", set)
    }

    fun canLaunch(pkg: String): Boolean = profile != HayalProfile.CHILD || pkg in allowedPackages()

    fun remoteAction(keyCode: Int): String = dataStoreValues["remote_$keyCode"] as? String ?: p.getString("remote_$keyCode", "none") ?: "none"

    fun setRemoteAction(keyCode: Int, action: String) {
        dataStoreValues = dataStoreValues + ("remote_$keyCode" to action)
        saveValue("remote_$keyCode", action)
    }

    fun adbEnabled(context: Context): Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
    }.getOrDefault(false)

    fun canManageAdb(context: Context): Boolean =
        context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun setAdbEnabled(context: Context, enabled: Boolean): Boolean = runCatching {
        if (!canManageAdb(context)) return false
        Settings.Global.putInt(context.contentResolver, Settings.Global.ADB_ENABLED, if (enabled) 1 else 0)
    }.getOrDefault(false)
}

fun playHayalBootSound() {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 45)
        tone.startTone(ToneGenerator.TONE_PROP_ACK, 180)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 350)
    }
}

private val remoteKeys = listOf(
    KeyEvent.KEYCODE_F1 to "F1", KeyEvent.KEYCODE_F2 to "F2",
    KeyEvent.KEYCODE_F3 to "F3", KeyEvent.KEYCODE_F4 to "F4",
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "Play/Pause",
    KeyEvent.KEYCODE_GUIDE to "Guide", KeyEvent.KEYCODE_INFO to "Info"
)
private val remoteActions = listOf(
    "none" to "Kapalı", "home" to "Ana ekran", "apps" to "Uygulamalar",
    "settings" to "Ayarlar", "search" to "Ara", "control" to "Kontrol merkezi",
    "widgets" to "Widget Studio", "favorites" to "Favoriler"
)

fun performRemoteAction(action: String, go: (String) -> Unit, goApps: (String) -> Unit) {
    when (action) {
        "home" -> go("home")
        "apps" -> goApps("Tümü")
        "settings" -> go("settings")
        "search" -> go("search")
        "control" -> go("control")
        "widgets" -> go("widgets")
        "favorites" -> goApps("Favoriler")
    }
}

@Composable
fun AdvancedCenterPage(ui: UiCtx, all: List<TvApp>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val advanced = remember { AdvancedPrefs(ctx) }
    val settingsRepository = remember { HayalSettingsRepository(ctx) }
    val scope = rememberCoroutineScope()
    var pinDialog by remember { mutableStateOf(false) }
    var profileDialog by remember { mutableStateOf<HayalProfile?>(null) }
    var pendingProfile by remember { mutableStateOf<HayalProfile?>(null) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val saved = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(HayalBackup.create(ctx)) } ?: error("Dosya açılamadı")
                true
            }.getOrDefault(false)
            Toast.makeText(ctx, if (saved) "HayalOS yedeği kaydedildi." else "Yedek kaydedilemedi.", Toast.LENGTH_LONG).show()
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val restored = runCatching {
                val json = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: error("Dosya okunamadı")
                HayalBackup.restore(ctx, json)
            }.getOrDefault(false)
            Toast.makeText(ctx, if (restored) "Ayarlar geri yüklendi. Değişikliklerin tamamı için uygulamayı yeniden açın." else "Yedek geçersiz veya okunamadı.", Toast.LENGTH_LONG).show()
            if (restored) (ctx as? Activity)?.recreate()
        }
    }

    val soundNames = mapOf("standard" to "Standart", "cinema" to "Sinema", "night" to "Gece", "dialogue" to "Diyalog", "music" to "Müzik")
    val rows = buildList {
        add(SRow("Aktif profil", "Ana kullanıcı / çocuk / misafir", advanced.profile.title) {})
        HayalProfile.values().forEach { mode ->
            add(SRow(mode.title, when (mode) {
                HayalProfile.MAIN -> "Tüm uygulamalara erişim"
                HayalProfile.CHILD -> "Yalnızca izin verilen uygulamalar"
                HayalProfile.GUEST -> "Misafir profili; kullanım geçmişi kaydedilmez"
            }, if (advanced.profile == mode) "Aktif" else "Geç") {
                when {
                    mode == advanced.profile -> Unit
                    mode == HayalProfile.CHILD && !advanced.hasPin -> { pendingProfile = mode; pinDialog = true }
                    advanced.profile != HayalProfile.MAIN && mode != HayalProfile.CHILD -> profileDialog = mode
                    else -> advanced.changeProfile(mode)
                }
            })
        }
        add(SRow("Ebeveyn PIN'i", "4–8 haneli PIN; PBKDF2 ile özetlenerek saklanır", if (advanced.hasPin) "Değiştir" else "Oluştur") { pinDialog = true })
        add(SRow("Çocuk profili izin listesi", "İzin verilen uygulamalar: ${advanced.allowedPackages().size}", "Aşağıda") {})
        all.forEach { app ->
            val allowed = app.pkg in advanced.allowedPackages()
            add(SRow(app.label, app.pkg, if (allowed) "İzinli" else "Engelli") { advanced.toggleAllowed(app.pkg) })
        }
        add(SRow("Kumanda tuş eşleme", "F1, F2, F3, F4, Play/Pause, Guide ve Info", "Aşağıda") {})
        remoteKeys.forEach { (key, label) ->
            val action = advanced.remoteAction(key)
            val next = remoteActions[(remoteActions.indexOfFirst { it.first == action } + 1).mod(remoteActions.size)]
            add(SRow(label, "Tuş kodu: $key", remoteActions.firstOrNull { it.first == action }?.second ?: "Kapalı") {
                advanced.setRemoteAction(key, next.first)
            })
        }
        add(SRow("Ses profili", "Cihazın medya ses seviyesini profil için ayarlar", soundNames[advanced.soundProfile] ?: "Standart") {
            val order = soundNames.keys.toList()
            val next = order[(order.indexOf(advanced.soundProfile) + 1).mod(order.size)]
            advanced.setSoundProfile(ctx, next)
        })
        add(SRow("Açılış sesi", "Kısa sistem tonu; uygulama açılışında çalar", if (advanced.bootSound) "Açık" else "Kapalı") {
            advanced.changeBootSound(!advanced.bootSound)
        })
        val activeThemeId = Themes[ui.cfg.theme.intValue.coerceIn(0, Themes.size - 1)].id
        add(SRow("Dock satır sayısı • bu tema", "Tek sıra veya iki sıra", if (advanced.dockRowsFor(activeThemeId) == 1) "Tek sıra" else "İki sıra") {
            advanced.changeDockRows(activeThemeId, if (advanced.dockRowsFor(activeThemeId) == 1) 2 else 1)
        })
        add(SRow("Dock yönü • bu tema", "Yatay dock veya sol tarafta dikey dock", if (ui.live.dockOrientation == DockOrientation.VERTICAL) "Dikey" else "Yatay") {
            scope.launch {
                val next = if (ui.live.dockOrientation == DockOrientation.VERTICAL) DockOrientation.HORIZONTAL else DockOrientation.VERTICAL
                settingsRepository.setDockOrientation(Themes[ui.cfg.theme.intValue.coerceIn(0, Themes.size - 1)].id, next)
                ui.live.dockOrientation = next
            }
        })
        add(SRow("Secure ADB", if (advanced.adbEnabled(ctx)) "ADB açık" else "ADB kapalı", if (advanced.canManageAdb(ctx)) "Aç / Kapat" else "Yetki gerekli") {
            if (advanced.canManageAdb(ctx)) {
                val ok = advanced.setAdbEnabled(ctx, !advanced.adbEnabled(ctx))
                Toast.makeText(ctx, if (ok) "ADB durumu güncellendi." else "Üretici güvenlik ilkesi değişikliği engelledi.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(ctx, "Doğrudan yönetim için WRITE_SECURE_SETTINGS izni gerekir.", Toast.LENGTH_LONG).show()
                ui.system("android.settings.APPLICATION_DEVELOPMENT_SETTINGS")
            }
        })
        val tvManager = ctx.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
        val hdmiInputs = runCatching { tvManager?.tvInputList.orEmpty().filter { it.type == TvInputInfo.TYPE_HDMI } }.getOrDefault(emptyList())
        add(SRow("TV / HDMI girişleri", hdmiInputs.size.toString() + " HDMI girişi bulundu", "TV ayarları") { ui.system("android.settings.TV_SETTINGS") })
        hdmiInputs.forEach { input ->
            add(SRow(input.loadLabel(ctx).toString(), "TV Input: " + input.id, "Aç") {
                runCatching { ctx.startActivity(android.content.Intent(ctx, TvInputActivity::class.java).putExtra("input_id", input.id).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { runCatching { input.createSetupIntent()?.let { setup -> ctx.startActivity(setup.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
            })
        }
        add(SRow("Ayarları yedekle", "Tema, widget, dock, favori ve uygulama tercihlerini JSON olarak dışa aktarır. PIN bilgisi dahil edilmez.", "Yedekle") {
            exportBackup.launch("HayalOS-ayar-yedegi.json")
        })
        add(SRow("Yedekten geri yükle", "HayalOS JSON yedeğini doğrulayarak ayarları geri yükler.", "Dosya seç") {
            importBackup.launch(arrayOf("application/json", "text/*"))
        })
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Gelişmiş özellikler", "Profiller • kumanda • ses • dock • cihaz güvenliği", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }

    if (pinDialog) {
        AlertDialog(
            onDismissRequest = { pinDialog = false; currentPin = ""; newPin = ""; pinError = "" },
            title = { Text("Ebeveyn PIN'i") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (advanced.hasPin) OutlinedTextField(currentPin, { currentPin = it.filter(Char::isDigit).take(8) }, label = { Text("Mevcut PIN") }, singleLine = true)
                    OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(8) }, label = { Text("Yeni PIN (4–8 hane)") }, singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (advanced.hasPin && !advanced.verifyPin(currentPin)) pinError = "Mevcut PIN yanlış."
                else if (!advanced.setPin(newPin)) pinError = "PIN 4–8 rakam olmalıdır."
                else {
                    pendingProfile?.let { advanced.changeProfile(it) }
                    pendingProfile = null
                    pinDialog = false; currentPin = ""; newPin = ""; pinError = ""
                }
            }) { Text("Kaydet") } },
            dismissButton = { TextButton(onClick = { pinDialog = false }) { Text("İptal") } }
        )
    }

    profileDialog?.let { target ->
        AlertDialog(
            onDismissRequest = { profileDialog = null; currentPin = ""; pinError = "" },
            title = { Text("Profil geçişi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ebeveyn PIN'ini girin.")
                    OutlinedTextField(currentPin, { currentPin = it.filter(Char::isDigit).take(8) }, label = { Text("PIN") }, singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (advanced.verifyPin(currentPin)) { advanced.changeProfile(target); profileDialog = null; currentPin = ""; pinError = "" }
                else pinError = "PIN yanlış."
            }) { Text("Onayla") } },
            dismissButton = { TextButton(onClick = { profileDialog = null; currentPin = ""; pinError = "" }) { Text("İptal") } }
        )
    }
}
