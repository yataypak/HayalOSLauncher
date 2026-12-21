package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.InputDevice
import android.view.WindowManager
import com.google.gson.Gson
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Saf Kotlin: kullanım süresini Türkçe kısa biçime çevirir.
 */
fun formatUsageDurationTurkish(ms: Long): String {
    if (ms <= 0L) return "kayıt yok"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours sa $minutes dk"
        hours > 0L -> "$hours sa"
        minutes > 0L -> "$minutes dk"
        else -> "< 1 dk"
    }
}

/**
 * Teşhis ve çökme raporlarından parola, token, API anahtarı ve IPTV kimlik bilgilerini temizler.
 */
fun redactSensitiveDiagnostics(raw: String): String {
    var text = raw
    // Bearer / Authorization başlıkları
    text = text.replace(Regex("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+"), "$1[GİZLENDİ]")
    // URL içindeki kullanıcı:parola@
    text = text.replace(Regex("(https?://)[^/@\\s:]+:[^/@\\s]+@"), "$1[GİZLENDİ]@")
    // Sorgu veya anahtar=değer biçimindeki gizli parametreler
    text = text.replace(
        Regex("(?i)((?:password|passwd|pass|pwd|token|access_?token|refresh_?token|client_?secret|oauth|pairCode|pair_code|api_?key|secret|auth|username|user)=)([^&\\s,;\"']+)"),
        "$1[GİZLENDİ]"
    )
    // JSON string alanları: "password":"...", "token":"..."
    text = text.replace(
        Regex("(?i)(\"(?:password|passwd|pwd|token|accessToken|access_token|refreshToken|refresh_token|clientSecret|client_secret|pairCode|apiKey|api_key|secret|authorization|username)\"\\s*:\\s*\")([^\"]+)(\")"),
        "$1[GİZLENDİ]$3"
    )
    // Özel kullanıcı dosya yollarını anonimleştir
    text = text.replace(Regex("/data/user/\\d+/[^\\s\"']+"), "/data/user/[GİZLENDİ]")
    text = text.replace(Regex("/storage/emulated/\\d+/[^\\s\"']+"), "/storage/[GİZLENDİ]")
    return text
}

/**
 * Dışa/içe aktarılabilir kumanda profil anlık görüntüsü (PIN veya gizli bilgi içermez).
 */
data class RemoteProfileSnapshot(
    val version: Int = 1,
    val profile: String = "android_tv",
    val longPressMs: Long = RemoteTimingPolicy.DEFAULT_LONG_PRESS_MS,
    val doublePressMs: Long = RemoteTimingPolicy.DEFAULT_DOUBLE_PRESS_MS,
    val menuDoublePressMs: Long = RemoteTimingPolicy.DEFAULT_MENU_DOUBLE_PRESS_MS,
    val backEscapeMs: Long = RemoteTimingPolicy.DEFAULT_BACK_ESCAPE_MS,
    val repeatMs: Long = RemoteTimingPolicy.DEFAULT_REPEAT_MS,
    val customLabels: Map<String, String> = emptyMap(),
    val mappings: Map<String, String> = emptyMap(),
    val combos: Map<String, String> = emptyMap()
)

object RemoteProfileCodec {
    private val gson = Gson()
    private const val MAX_CUSTOM_KEYS = 80
    private const val MAX_MAPPINGS = 400
    private const val MAX_COMBOS = 100

    fun encode(snapshot: RemoteProfileSnapshot): String = gson.toJson(snapshot)

    fun decode(raw: String): Result<RemoteProfileSnapshot> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("{") && trimmed.length <= 64_000) { "Geçersiz profil biçimi." }
        val parsed = gson.fromJson(trimmed, RemoteProfileSnapshot::class.java)
            ?: error("Profil JSON verisi okunamadı.")
        val safeLabels = parsed.customLabels.orEmpty()
            .filter { (k, v) -> k.toIntOrNull()?.let { it > 0 } == true && v.isNotBlank() }
            .entries.take(MAX_CUSTOM_KEYS)
            .associate { it.key to it.value.trim().take(48) }
        val safeMappings = parsed.mappings.orEmpty()
            .filter { (k, v) -> Regex("^remote_\\d+_(short|long|double|triple)$").matches(k) && v.isNotBlank() }
            .entries.take(MAX_MAPPINGS)
            .associate { it.key to it.value.trim().take(128) }
        val safeCombos = parsed.combos.orEmpty()
            .filter { (k, v) -> Regex("^remote_combo_\\d+_\\d+$").matches(k) && v.isNotBlank() }
            .entries.take(MAX_COMBOS)
            .associate { it.key to it.value.trim().take(128) }
        RemoteProfileSnapshot(
            version = parsed.version.coerceIn(1, 2),
            profile = parsed.profile.ifBlank { "android_tv" }.take(32),
            longPressMs = RemoteTimingPolicy.clampLongPress(parsed.longPressMs),
            doublePressMs = RemoteTimingPolicy.clampDoublePress(parsed.doublePressMs),
            menuDoublePressMs = RemoteTimingPolicy.clampMenuDoublePress(parsed.menuDoublePressMs),
            backEscapeMs = RemoteTimingPolicy.clampBackEscape(parsed.backEscapeMs),
            repeatMs = RemoteTimingPolicy.clampRepeatMs(parsed.repeatMs),
            customLabels = safeLabels,
            mappings = safeMappings,
            combos = safeCombos
        )
    }
}

/**
 * Bağlı fiziksel/harici giriş cihazı özeti.
 */
data class InputDeviceSummary(
    val id: Int,
    val name: String,
    val category: String,
    val isExternal: Boolean
)

/**
 * Ağ ve yerel bağlantı anlık görüntüsü (gerçek Android API sonuçları).
 */
data class NetworkSnapshot(
    val connected: Boolean,
    val hasInternet: Boolean,
    val transportLabel: String,
    val isMetered: Boolean,
    val localIpv4: String,
    val bluetoothSupported: Boolean
)

/**
 * Ses çıkışı ve desteklenen surround formatları (yalnızca Android'in bildirdiği değerler).
 */
data class AudioCapabilitiesSnapshot(
    val outputLabels: List<String>,
    val surroundFormats: List<String>,
    val volumePercent: Int,
    val isMuted: Boolean
)

/**
 * Ekran çözünürlüğü, yenileme hızı ve HDR desteği (gerçek Display API sonuçları).
 */
data class DisplayCapabilitiesSnapshot(
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float,
    val hdrLabels: List<String>,
    val supportedModeCount: Int
)

internal fun isProtectedSystemApp(context: Context, pkg: String): Boolean {
    if (pkg.isBlank() || pkg == context.packageName || pkg == "android" || pkg == "com.android.systemui") return true
    val home = runCatching {
        context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName
    }.getOrNull()
    if (pkg == home) return true
    val ime = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            .orEmpty().substringBefore('/')
    }.getOrDefault("")
    if (pkg == ime) return true
    val enabledA11y = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            .orEmpty().split(':').map { it.substringBefore('/') }
    }.getOrDefault(emptyList())
    return pkg in enabledA11y
}

internal fun readConnectedInputDevices(): List<InputDeviceSummary> = runCatching {
    InputDevice.getDeviceIds().toList().mapNotNull { id ->
        val dev = InputDevice.getDevice(id) ?: return@mapNotNull null
        if (dev.isVirtual) return@mapNotNull null
        val sources = dev.sources
        val category = when {
            sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
                sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK -> "Gamepad / Oyun kolu"
            sources and InputDevice.SOURCE_DPAD == InputDevice.SOURCE_DPAD -> "TV Kumandası / D-Pad"
            sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE -> "Fare / İşaretçi"
            sources and InputDevice.SOURCE_KEYBOARD == InputDevice.SOURCE_KEYBOARD &&
                dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC -> "Klavye"
            sources and InputDevice.SOURCE_TOUCHSCREEN == InputDevice.SOURCE_TOUCHSCREEN -> "Dokunmatik ekran"
            else -> "Giriş cihazı"
        }
        val external = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) dev.isExternal else false
        InputDeviceSummary(
            id = id,
            name = dev.name.orEmpty().ifBlank { "Cihaz #$id" },
            category = category,
            isExternal = external
        )
    }.sortedWith(compareByDescending<InputDeviceSummary> { it.isExternal }.thenBy { it.category }.thenBy { it.name })
}.getOrDefault(emptyList())

internal fun readLocalIpv4Address(): String = runCatching {
    val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
    interfaces
        .asSequence()
        .filter { !it.isLoopback && it.isUp }
        .flatMap { it.inetAddresses.toList().asSequence() }
        .filterIsInstance<Inet4Address>()
        .map { it.hostAddress.orEmpty() }
        .firstOrNull { it.isNotBlank() && !it.startsWith("127.") }
        .orEmpty()
        .ifBlank { "Yok" }
}.getOrDefault("Yok")

internal fun readNetworkSnapshot(context: Context): NetworkSnapshot = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val network = cm?.activeNetwork
    val caps = network?.let { cm.getNetworkCapabilities(it) }
    val transport = when {
        caps == null -> "Bağlı değil"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil veri"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth ağı"
        else -> "Diğer ağ"
    }
    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val metered = cm?.isActiveNetworkMetered == true
    NetworkSnapshot(
        connected = caps != null,
        hasInternet = hasInternet,
        transportLabel = transport,
        isMetered = metered,
        localIpv4 = readLocalIpv4Address(),
        bluetoothSupported = isBluetoothSupported(context)
    )
}.getOrDefault(
    NetworkSnapshot(
        connected = false,
        hasInternet = false,
        transportLabel = "Okunamadı",
        isMetered = false,
        localIpv4 = "Yok",
        bluetoothSupported = isBluetoothSupported(context)
    )
)

internal fun readAudioCapabilities(context: Context): AudioCapabilitiesSnapshot = runCatching {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
    val cur = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
    val muted = audio?.isStreamMute(AudioManager.STREAM_MUSIC) == true || cur == 0
    val outputs = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
    val outputLabels = outputs.map { dev ->
        when (dev.type) {
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI ses"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth ses"
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB ses"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Kablolu kulaklık"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Dahili hoparlör"
            AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Dijital / Optik"
            else -> "Ses çıkışı (${dev.type})"
        }
    }.distinct()
    val surround = mutableSetOf<String>()
    outputs.forEach { dev ->
        runCatching {
            dev.encodings.forEach { enc ->
                when (enc) {
                    AudioFormat.ENCODING_AC3 -> surround.add("Dolby Digital (AC3)")
                    AudioFormat.ENCODING_E_AC3 -> surround.add("Dolby Digital Plus (E-AC3)")
                    AudioFormat.ENCODING_DTS -> surround.add("DTS")
                    AudioFormat.ENCODING_DTS_HD -> surround.add("DTS-HD")
                    AudioFormat.ENCODING_DOLBY_TRUEHD -> surround.add("Dolby TrueHD")
                    AudioFormat.ENCODING_E_AC3_JOC -> surround.add("Dolby Atmos (E-AC3 JOC)")
                }
            }
        }
    }
    AudioCapabilitiesSnapshot(
        outputLabels = if (outputLabels.isEmpty()) listOf("Varsayılan çıkış") else outputLabels,
        surroundFormats = surround.toList().sorted(),
        volumePercent = (cur * 100 / max).coerceIn(0, 100),
        isMuted = muted
    )
}.getOrDefault(AudioCapabilitiesSnapshot(listOf("Okunamadı"), emptyList(), 0, false))

@Suppress("DEPRECATION")
internal fun readDisplayCapabilities(context: Context): DisplayCapabilitiesSnapshot = runCatching {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display }.getOrNull() ?: wm?.defaultDisplay
    } else {
        wm?.defaultDisplay
    }
    val mode = display?.mode
    val hdrLabels: List<String> = runCatching {
        display?.hdrCapabilities?.supportedHdrTypes?.toList().orEmpty().mapNotNull { type ->
            when (type) {
                Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                else -> null
            }
        }.distinct()
    }.getOrDefault(emptyList())
    DisplayCapabilitiesSnapshot(
        widthPx = mode?.physicalWidth ?: context.resources.displayMetrics.widthPixels,
        heightPx = mode?.physicalHeight ?: context.resources.displayMetrics.heightPixels,
        refreshRateHz = mode?.refreshRate ?: display?.refreshRate ?: 0f,
        hdrLabels = hdrLabels,
        supportedModeCount = display?.supportedModes?.size ?: 1
    )
}.getOrDefault(
    DisplayCapabilitiesSnapshot(
        widthPx = context.resources.displayMetrics.widthPixels,
        heightPx = context.resources.displayMetrics.heightPixels,
        refreshRateHz = 0f,
        hdrLabels = emptyList(),
        supportedModeCount = 1
    )
)
