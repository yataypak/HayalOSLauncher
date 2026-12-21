@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.runtime.LaunchedEffect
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
    companion object {
        @Volatile private var sharedInstance: AdvancedPrefs? = null

        fun get(context: Context): AdvancedPrefs = sharedInstance ?: synchronized(this) {
            sharedInstance ?: AdvancedPrefs(context.applicationContext).also { sharedInstance = it }
        }
    }

    private val appContext = context.applicationContext
    private val p = context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE)
    private val repository = HayalSettingsRepository(context)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dataStoreValues by mutableStateOf<Map<String, Any>>(emptyMap())
    private val themeDockRows = mutableStateMapOf<String, Int>()

    init {
        // Eski sürümlerde F2 widget'a, F3 ise boş komuta atanıyordu.
        // Bir defalık geçişle gerçek Netflix ve Prime/YouTube varsayılanlarını kur.
        if (!p.getBoolean("remote_media_keys_migrated_v2", false)) {
            val f2 = p.getString("remote_${KeyEvent.KEYCODE_F2}_short", null)
            val f3 = p.getString("remote_${KeyEvent.KEYCODE_F3}_short", null)
            if (f2 == null || f2 == "none" || f2 == "widgets") {
                setRemoteAction(KeyEvent.KEYCODE_F2, defaultMediaKeyAction(KeyEvent.KEYCODE_F2))
            }
            if (f3 == null || f3 == "none") {
                setRemoteAction(KeyEvent.KEYCODE_F3, defaultMediaKeyAction(KeyEvent.KEYCODE_F3))
            }
            p.edit().putBoolean("remote_media_keys_migrated_v2", true).apply()
        }
    }

    private fun saveValue(key: String, value: Any) {
        when (value) {
            is String -> p.edit().putString(key, value).apply()
            is Boolean -> p.edit().putBoolean(key, value).apply()
            is Int -> p.edit().putInt(key, value).apply()
            is Set<*> -> p.edit().putStringSet(key, value.filterIsInstance<String>().toSet()).apply()
        }
        io.launch {
            try {
                repository.setConfigValue(key, value)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // DataStore yazma hatası yerel tercihin ve uygulamanın çalışmasını etkilemesin.
            }
        }
    }

    private val supportedSoundProfiles = setOf("standard", "cinema", "night", "dialogue", "music")

    var profile by mutableStateOf(
        runCatching { HayalProfile.valueOf(p.getString("profile", "MAIN") ?: "MAIN") }.getOrDefault(HayalProfile.MAIN)
    )
        private set
    var bootSound by mutableStateOf(p.getBoolean("boot_sound", false))
        private set
    var bootAnimation by mutableStateOf(p.getBoolean("boot_animation", false))
        private set
    var soundProfile by mutableStateOf(safeSoundProfile(p.getString("sound_profile", "standard") ?: "standard"))
        private set
    var dockRows by mutableStateOf(p.getInt("dock_rows", 1).coerceIn(1, 3))
        private set
    private var pinPolicyRevision by mutableStateOf(0)

    fun pinMaxAttempts(): Int {
        pinPolicyRevision
        return (dataStoreValues["pin_max_attempts"] as? Int ?: p.getInt("pin_max_attempts", 5)).coerceIn(3, 10)
    }
    fun pinLockSeconds(): Int {
        pinPolicyRevision
        return (dataStoreValues["pin_lock_seconds"] as? Int ?: p.getInt("pin_lock_seconds", 30)).coerceIn(15, 120)
    }
    fun changePinPolicy(maxAttempts: Int = pinMaxAttempts(), lockSeconds: Int = pinLockSeconds()) {
        val attempts = maxAttempts.coerceIn(3, 10)
        val seconds = lockSeconds.coerceIn(15, 120)
        dataStoreValues = dataStoreValues + mapOf("pin_max_attempts" to attempts, "pin_lock_seconds" to seconds)
        saveValue("pin_max_attempts", attempts)
        saveValue("pin_lock_seconds", seconds)
        pinPolicyRevision++
    }

    init {
        io.launch {
            try {
            val initialValues = repository.configValues().first()
            withContext(Dispatchers.Main.immediate) { dataStoreValues = initialValues }
            val migratedHash = initialValues["pin_hash"] as? String
            val migratedSalt = initialValues["pin_salt"] as? String
            val migratedWallpaper = initialValues["wallpaper_uri"] as? String
            val securityEditor = p.edit()
            var hasRecovery = false
            if ((!p.getString("pin_hash", null).isNullOrBlank() || !migratedHash.isNullOrBlank()) &&
                (!p.getString("pin_salt", null).isNullOrBlank() || !migratedSalt.isNullOrBlank())
            ) {
                if (p.getString("pin_hash", null).isNullOrBlank()) securityEditor.putString("pin_hash", migratedHash)
                if (p.getString("pin_salt", null).isNullOrBlank()) securityEditor.putString("pin_salt", migratedSalt)
                hasRecovery = true
            }
            if (p.getString("wallpaper_uri", null).isNullOrBlank() && !migratedWallpaper.isNullOrBlank()) {
                securityEditor.putString("wallpaper_uri", migratedWallpaper)
                hasRecovery = true
            }
            if (hasRecovery && securityEditor.commit()) {
                repository.removeConfigValues(setOf("pin_hash", "pin_salt", "wallpaper_uri"))
            }
            val restoredValues = repository.configValues().first()
            withContext(Dispatchers.Main.immediate) {
                dataStoreValues = restoredValues
                pinPolicyRevision++
                restoredValues["profile"]?.let { raw -> profile = runCatching { HayalProfile.valueOf(raw as String) }.getOrDefault(HayalProfile.MAIN) }
                (restoredValues["boot_sound"] as? Boolean)?.let { bootSound = it }
                (restoredValues["boot_animation"] as? Boolean)?.let { bootAnimation = it }
                (restoredValues["sound_profile"] as? String)?.let { raw ->
                    soundProfile = safeSoundProfile(raw)
                    if (raw != soundProfile) saveValue("sound_profile", soundProfile)
                }
                (restoredValues["dock_rows"] as? Int)?.let { dockRows = it.coerceIn(1, 3) }
                Themes.forEach { theme ->
                    (restoredValues["dock_rows.${theme.id}"] as? Int)?.let { themeDockRows[theme.id] = it.coerceIn(1, 3) }
                }
            }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Yerel SharedPreferences değerleriyle açılışa devam et; bozuk DataStore uygulamayı kapatmamalı.
            }
        }
    }

    val hasPin: Boolean get() = !p.getString("pin_hash", null).isNullOrBlank() || !((dataStoreValues["pin_hash"] as? String).isNullOrBlank())

    fun changeProfile(value: HayalProfile) {
        profile = value
        saveValue("profile", value.name)
    }

    fun changeBootSound(value: Boolean) {
        bootSound = value
        saveValue("boot_sound", value)
    }

    fun changeBootAnimation(value: Boolean) {
        bootAnimation = value
        saveValue("boot_animation", value)
    }

    fun changeDockRows(value: Int) {
        dockRows = value.coerceIn(1, 3)
        saveValue("dock_rows", dockRows)
    }

    fun dockRowsFor(themeId: String): Int = signatureLayoutId(themeId).let { id -> themeDockRows.getOrPut(id) { (dataStoreValues["dock_rows." + id] as? Int ?: p.getInt("dock_rows." + id, dockRows )).coerceIn(1, 3) } }
    fun changeDockRows(themeId: String, value: Int) { val next = value.coerceIn(1, 3); val id = signatureLayoutId(themeId); themeDockRows[id] = next; saveValue("dock_rows." + id, next) }

    private fun safeSoundProfile(profile: String): String =
        profile.takeIf { it in supportedSoundProfiles } ?: "standard"

    private fun defaultSoundLevel(profile: String): Int = when (safeSoundProfile(profile)) {
        "cinema" -> 85
        "night" -> 30
        "dialogue" -> 60
        "music" -> 78
        else -> 70
    }

    fun soundLevel(profile: String): Int {
        val safeProfile = safeSoundProfile(profile)
        return p.getInt("sound_level_$safeProfile", defaultSoundLevel(safeProfile)).coerceIn(0, 100)
    }

    fun setSoundLevel(context: Context, profile: String, percent: Int) {
        val safeProfile = safeSoundProfile(profile)
        val safePercent = percent.coerceIn(0, 100)
        saveValue("sound_level_$safeProfile", safePercent)
        if (soundProfile == safeProfile) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (max * safePercent / 100).coerceIn(0, max), 0) }
        }
    }

    fun setSoundProfile(context: Context, value: String) {
        val safeProfile = safeSoundProfile(value)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val pct = soundLevel(safeProfile)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (max * pct / 100).coerceIn(0, max), 0) }
        soundProfile = safeProfile
        saveValue("sound_profile", safeProfile)
    }

    fun setPin(pin: String): Boolean {
        if (pin.length !in 4..8 || pin.any { !it.isDigit() }) return false
        return try {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = hashPin(pin, salt)
            p.edit().putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
                .remove("pin_failed_attempts").remove("pin_lock_until").apply()
            true
        } catch (_: Exception) { false }
    }

    /** PIN denemelerini cihazda kalıcı olarak sınırlar; uygulama yeniden açılsa da bekleme sürer. */
    fun pinFailureMessage(): String {
        val remaining = ((p.getLong("pin_lock_until", 0L) - System.currentTimeMillis()).coerceAtLeast(0L) + 999L) / 1000L
        return if (remaining > 0L) "Çok fazla hatalı deneme. $remaining saniye sonra tekrar deneyin." else "PIN yanlış."
    }

    fun verifyPin(pin: String): Boolean {
        val now = System.currentTimeMillis()
        val lockedUntil = p.getLong("pin_lock_until", 0L)
        if (lockedUntil > now) return false
        return try {
            val saltText = p.getString("pin_salt", null) ?: (dataStoreValues["pin_salt"] as? String).orEmpty()
            val hashText = p.getString("pin_hash", null) ?: (dataStoreValues["pin_hash"] as? String).orEmpty()
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            val actual = hashPin(pin, salt)
            val valid = MessageDigest.isEqual(expected, actual)
            if (valid) {
                p.edit().remove("pin_failed_attempts").remove("pin_lock_until").apply()
            } else {
                val attempts = p.getInt("pin_failed_attempts", 0) + 1
                if (attempts >= pinMaxAttempts()) {
                    p.edit().putInt("pin_failed_attempts", 0)
                        .putLong("pin_lock_until", now + pinLockSeconds() * 1_000L).apply()
                } else p.edit().putInt("pin_failed_attempts", attempts).apply()
            }
            valid
        } catch (_: Exception) { false }
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    fun allowedPackages(): Set<String> = (dataStoreValues["child_allowed"] as? Set<*>)?.filterIsInstance<String>()?.toSet() ?: p.getStringSet("child_allowed", emptySet())?.toSet() ?: emptySet()

    fun toggleAllowed(pkg: String) {
        if (!Regex("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+").matches(pkg)) return
        val set = allowedPackages().toMutableSet()
        if (!set.add(pkg)) set.remove(pkg)
        dataStoreValues = dataStoreValues + ("child_allowed" to set.toSet())
        saveValue("child_allowed", set)
    }

    private val childBlockedPackageGroups = mapOf(
        "video" to setOf("com.google.android.youtube", "com.google.android.youtube.tv", "com.netflix.mediaclient", "com.amazon.amazonvideo.livingroom", "com.disney.disneyplus", "org.videolan.vlc", "com.google.android.videos"),
        "browser" to setOf("com.android.chrome", "org.mozilla.firefox", "com.brave.browser", "com.opera.browser", "com.microsoft.emmx", "com.duckduckgo.mobile.android"),
        "social" to setOf("com.facebook.katana", "com.instagram.android", "com.zhiliaoapp.musically", "com.snapchat.android", "com.twitter.android", "com.reddit.frontpage", "com.pinterest"),
        "stores" to setOf("com.android.vending", "com.amazon.venezia", "com.sec.android.app.samsungapps", "com.huawei.appmarket"),
        "settings" to setOf("com.android.settings", "com.google.android.tv.settings", "com.android.tv.settings"),
        "messaging" to setOf("com.whatsapp", "org.telegram.messenger", "com.facebook.orca", "com.discord", "com.google.android.apps.messaging"),
        "files" to setOf("com.google.android.documentsui", "com.google.android.apps.nbu.files", "com.sec.android.app.myfiles", "com.lonelycatgames.Xplore", "com.mixplorer"),
        "vpn" to setOf("com.nordvpn.android", "com.expressvpn.vpn", "com.privateinternetaccess.android", "com.protonvpn.android"),
        "shopping" to setOf("com.amazon.mShop.android.shopping", "com.ebay.mobile", "com.alibaba.aliexpresshd", "trendyol.com", "com.dolap.android"),
        "games" to setOf("com.roblox.client", "com.mojang.minecraftpe", "com.supercell.clashofclans", "com.king.candycrushsaga", "com.tencent.ig"),
        "music" to setOf("com.spotify.music", "com.google.android.music", "com.apple.android.music", "com.amazon.mp3"),
        "finance" to setOf("com.paypal.android.p2pmobile", "com.binance.dev", "com.coinbase.android", "com.tradingview.tradingviewapp"),
    )

    fun childCategoryBlocked(category: String): Boolean {
        if (category !in childBlockedPackageGroups) return false
        return dataStoreValues["child_block_$category"] as? Boolean
            ?: p.getBoolean("child_block_$category", false)
    }

    fun toggleChildCategory(category: String) {
        if (category !in childBlockedPackageGroups) return
        val next = !childCategoryBlocked(category)
        dataStoreValues = dataStoreValues + ("child_block_$category" to next)
        saveValue("child_block_$category", next)
    }

    fun canLaunch(pkg: String): Boolean {
        if (profile != HayalProfile.CHILD) return true
        if (pkg !in allowedPackages()) return false
        return childBlockedPackageGroups.none { (category, packages) ->
            childCategoryBlocked(category) && pkg in packages
        }
    }

    private fun installedRemotePackage(candidates: List<String>): String? =
        candidates.firstOrNull { pkg -> runCatching { appContext.packageManager.getApplicationInfo(pkg, 0) }.isSuccess }

    private fun defaultMediaKeyAction(keyCode: Int): String = when (keyCode) {
        KeyEvent.KEYCODE_F2 -> installedRemotePackage(listOf("com.netflix.ninja", "com.netflix.mediaclient"))
            ?.let { "app:$it" } ?: "haytv"
        KeyEvent.KEYCODE_F3 -> installedRemotePackage(listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"))
            ?.let { "app:$it" }
            ?: installedRemotePackage(listOf("com.google.android.youtube.tv", "com.google.android.youtube"))
                ?.let { "app:$it" } ?: "none"
        else -> "none"
    }

    fun remoteAction(keyCode: Int, longPress: Boolean = false): String {
        val key = "remote_${keyCode}_${if (longPress) "long" else "short"}"
        val defaultAction = if (longPress) "none" else defaultMediaKeyAction(keyCode)
        val fallback = if (longPress) "none" else p.getString("remote_$keyCode", defaultAction) ?: defaultAction
        return dataStoreValues[key] as? String ?: p.getString(key, fallback) ?: fallback
    }

    fun setRemoteAction(keyCode: Int, action: String, longPress: Boolean = false) {
        if (isRemoteConfirmKey(keyCode) && !longPress && action != "none") return
        val key = "remote_${keyCode}_${if (longPress) "long" else "short"}"
        dataStoreValues = dataStoreValues + (key to action)
        saveValue(key, action)
    }

    fun remoteDoubleAction(keyCode: Int): String {
        val key = "remote_${keyCode}_double"
        return dataStoreValues[key] as? String ?: p.getString(key, "none") ?: "none"
    }

    fun setRemoteDoubleAction(keyCode: Int, action: String) {
        if (isRemoteConfirmKey(keyCode) && action != "none") return
        val key = "remote_${keyCode}_double"
        dataStoreValues = dataStoreValues + (key to action)
        saveValue(key, action)
    }

    fun remoteTripleAction(keyCode: Int): String {
        val key = "remote_${keyCode}_triple"
        return dataStoreValues[key] as? String ?: p.getString(key, "none") ?: "none"
    }

    fun setRemoteTripleAction(keyCode: Int, action: String) {
        if (isRemoteConfirmKey(keyCode) && action != "none") return
        val key = "remote_${keyCode}_triple"
        dataStoreValues = dataStoreValues + (key to action)
        saveValue(key, action)
    }

    private var remoteTimingRevision by mutableStateOf(0)

    fun remoteLongPressMs(): Long {
        remoteTimingRevision
        return RemoteTimingPolicy.clampLongPress(p.getLong("remote_long_press_ms", RemoteTimingPolicy.DEFAULT_LONG_PRESS_MS))
    }

    fun setRemoteLongPressMs(ms: Long) {
        p.edit().putLong("remote_long_press_ms", RemoteTimingPolicy.clampLongPress(ms)).apply()
        remoteTimingRevision++
    }

    fun remoteDoublePressMs(): Long {
        remoteTimingRevision
        return RemoteTimingPolicy.clampDoublePress(p.getLong("remote_double_press_ms", RemoteTimingPolicy.DEFAULT_DOUBLE_PRESS_MS))
    }

    fun setRemoteDoublePressMs(ms: Long) {
        p.edit().putLong("remote_double_press_ms", RemoteTimingPolicy.clampDoublePress(ms)).apply()
        remoteTimingRevision++
    }

    fun remoteMenuDoublePressMs(): Long {
        remoteTimingRevision
        return RemoteTimingPolicy.clampMenuDoublePress(p.getLong("remote_menu_double_press_ms", RemoteTimingPolicy.DEFAULT_MENU_DOUBLE_PRESS_MS))
    }

    fun setRemoteMenuDoublePressMs(ms: Long) {
        p.edit().putLong("remote_menu_double_press_ms", RemoteTimingPolicy.clampMenuDoublePress(ms)).apply()
        remoteTimingRevision++
    }

    fun remoteBackEscapeMs(): Long {
        remoteTimingRevision
        val escapePrefs = appContext.getSharedPreferences("hayalos_remote_escape", Context.MODE_PRIVATE)
        return RemoteTimingPolicy.clampBackEscape(escapePrefs.getLong("longBackHomeMs", RemoteTimingPolicy.DEFAULT_BACK_ESCAPE_MS))
    }

    fun setRemoteBackEscapeMs(ms: Long) {
        val clamped = RemoteTimingPolicy.clampBackEscape(ms)
        appContext.getSharedPreferences("hayalos_remote_escape", Context.MODE_PRIVATE)
            .edit().putLong("longBackHomeMs", clamped).apply()
        p.edit().putLong("remote_back_escape_ms", clamped).apply()
        remoteTimingRevision++
    }

    fun remoteRepeatMs(): Long {
        remoteTimingRevision
        return RemoteTimingPolicy.clampRepeatMs(p.getLong("remote_repeat_ms", RemoteTimingPolicy.DEFAULT_REPEAT_MS))
    }

    fun setRemoteRepeatMs(ms: Long) {
        p.edit().putLong("remote_repeat_ms", RemoteTimingPolicy.clampRepeatMs(ms)).apply()
        remoteTimingRevision++
    }

    fun exportRemoteProfileJson(): String {
        val labels = customRemoteKeys().associate { (k, v) -> k.toString() to v }
        val mappings = (p.all + dataStoreValues).mapNotNull { (k, v) ->
            if (Regex("^remote_\\d+_(short|long|double|triple)$").matches(k) && v is String && v != "none") k to v else null
        }.toMap()
        val combos = remoteCombos().associate { (a, b, action) -> remoteComboKey(a, b) to action }
        return RemoteProfileCodec.encode(
            RemoteProfileSnapshot(
                version = 1,
                profile = remoteProfile(),
                longPressMs = remoteLongPressMs(),
                doublePressMs = remoteDoublePressMs(),
                menuDoublePressMs = remoteMenuDoublePressMs(),
                backEscapeMs = remoteBackEscapeMs(),
                repeatMs = remoteRepeatMs(),
                customLabels = labels,
                mappings = mappings,
                combos = combos
            )
        )
    }

    fun importRemoteProfileJson(raw: String): Result<Int> = RemoteProfileCodec.decode(raw).map { snap ->
        setRemoteProfile(snap.profile)
        setRemoteLongPressMs(snap.longPressMs)
        setRemoteDoublePressMs(snap.doublePressMs)
        setRemoteMenuDoublePressMs(snap.menuDoublePressMs)
        setRemoteBackEscapeMs(snap.backEscapeMs)
        setRemoteRepeatMs(snap.repeatMs)
        var count = 0
        snap.customLabels.forEach { (codeStr, label) ->
            val code = codeStr.toIntOrNull() ?: return@forEach
            if (code !in remoteKeyCodes && code !in reservedRemoteNavigationKeys) {
                addCustomRemoteKey(code, label)
                count++
            }
        }
        snap.mappings.forEach { (key, action) ->
            val parts = key.removePrefix("remote_").split("_")
            if (parts.size != 2) return@forEach
            val code = parts[0].toIntOrNull() ?: return@forEach
            if (code in reservedRemoteNavigationKeys) return@forEach
            when (parts[1]) {
                "short" -> if (!isRemoteConfirmKey(code)) { setRemoteAction(code, action, false); count++ }
                "long" -> { setRemoteAction(code, action, true); count++ }
                "double" -> if (!isRemoteConfirmKey(code)) { setRemoteDoubleAction(code, action); count++ }
                "triple" -> if (!isRemoteConfirmKey(code)) { setRemoteTripleAction(code, action); count++ }
            }
        }
        snap.combos.forEach { (key, action) ->
            val parts = key.removePrefix("remote_combo_").split("_")
            if (parts.size != 2) return@forEach
            val a = parts[0].toIntOrNull() ?: return@forEach
            val b = parts[1].toIntOrNull() ?: return@forEach
            if (a != b && a !in reservedRemoteNavigationKeys && b !in reservedRemoteNavigationKeys && !isRemoteConfirmKey(a) && !isRemoteConfirmKey(b)) {
                setRemoteComboAction(a, b, action)
                count++
            }
        }
        count
    }

    private fun remoteComboKey(first: Int, second: Int): String {
        val low = minOf(first, second)
        val high = maxOf(first, second)
        return "remote_combo_${low}_${high}"
    }

    fun remoteComboAction(first: Int, second: Int): String {
        val key = remoteComboKey(first, second)
        return dataStoreValues[key] as? String ?: p.getString(key, "none") ?: "none"
    }

    fun setRemoteComboAction(first: Int, second: Int, action: String) {
        if (first == second || first in reservedRemoteNavigationKeys || second in reservedRemoteNavigationKeys || isRemoteConfirmKey(first) || isRemoteConfirmKey(second)) return
        val key = remoteComboKey(first, second)
        dataStoreValues = dataStoreValues + (key to action)
        saveValue(key, action)
    }

    fun remoteCombos(): List<Triple<Int, Int, String>> = (p.all + dataStoreValues).mapNotNull { (key, value) ->
        if (!key.startsWith("remote_combo_") || value !is String) null
        else key.removePrefix("remote_combo_").split("_").takeIf { it.size == 2 }?.let { parts ->
            val first = parts[0].toIntOrNull()
            val second = parts[1].toIntOrNull()
            if (first != null && second != null) Triple(first, second, value) else null
        }
    }.filter { it.third != "none" && it.first != it.second &&
        it.first !in reservedRemoteNavigationKeys && it.second !in reservedRemoteNavigationKeys && !isRemoteConfirmKey(it.first) && !isRemoteConfirmKey(it.second) }

    private var customRemoteKeyRevision by mutableStateOf(0)

    fun customRemoteKeys(): List<Pair<Int, String>> {
        customRemoteKeyRevision // Compose'u yeni yakalanan tuşta yeniden çiz.
        return (p.all + dataStoreValues).mapNotNull { (key, value) ->
        if (!key.startsWith("remote_label_") || value !is String) null
        else key.removePrefix("remote_label_").toIntOrNull()?.let { it to value }
        }.sortedBy { it.second }
    }

    fun mappedRemoteKeyCodes(): Set<Int> = (remoteKeyCodes + customRemoteKeys().map { it.first } +
        remoteCombos().flatMap { listOf(it.first, it.second) })
        .filterNot { it in reservedRemoteNavigationKeys }.toSet()

    fun addCustomRemoteKey(keyCode: Int, label: String) {
        if (keyCode !in remoteKeyCodes && keyCode !in reservedRemoteNavigationKeys && keyCode > 0) {
            saveValue("remote_label_$keyCode", label)
            customRemoteKeyRevision++
        }
    }

    fun removeCustomRemoteKey(keyCode: Int) {
        if (keyCode in remoteKeyCodes) return
        val hasCustomLabel = (dataStoreValues["remote_label_$keyCode"] as? String)
            ?: p.getString("remote_label_$keyCode", null)
        if (hasCustomLabel.isNullOrBlank()) return
        val comboKeys = p.all.keys.filter { key ->
            key.startsWith("remote_combo_") &&
                key.removePrefix("remote_combo_").split("_").any { it.toIntOrNull() == keyCode }
        } + dataStoreValues.keys.filter { key ->
            key.startsWith("remote_combo_") &&
                key.removePrefix("remote_combo_").split("_").any { it.toIntOrNull() == keyCode }
        }
        val actionKeys = listOf("short", "long", "double", "triple").map { "remote_${keyCode}_${it}" } +
            listOf("remote_$keyCode") + comboKeys
        val editor = p.edit().remove("remote_label_$keyCode")
        actionKeys.forEach { key ->
            editor.putString(key, "none")
            dataStoreValues = dataStoreValues + (key to "none")
        }
        editor.apply()
        io.launch {
            runCatching {
                repository.removeConfigValues(setOf("remote_label_$keyCode") + actionKeys)
            }
        }
        customRemoteKeyRevision++
    }

    fun remoteProfile(): String = (dataStoreValues["remote_profile"] as? String)
        ?: p.getString("remote_profile", "android_tv") ?: "android_tv"

    fun setRemoteProfile(profile: String) {
        val safeProfile = remoteProfiles.firstOrNull { it.first == profile }?.first ?: "android_tv"
        // Getter önce DataStore snapshot'ını okuduğundan profil değişiminde
        // bellekteki değeri de hemen güncelle; aksi halde ekranda eski profil kalır.
        dataStoreValues = dataStoreValues + ("remote_profile" to safeProfile)
        saveValue("remote_profile", safeProfile)
        val profileDefaults = when (safeProfile) {
            "mibox" -> mapOf(KeyEvent.KEYCODE_GUIDE to "apps", KeyEvent.KEYCODE_INFO to "notif", KeyEvent.KEYCODE_ASSIST to "search", KeyEvent.KEYCODE_TV to "haytv")
            "hiremco" -> mapOf(KeyEvent.KEYCODE_PROG_RED to "nowplaying", KeyEvent.KEYCODE_PROG_GREEN to "apps", KeyEvent.KEYCODE_PROG_YELLOW to "search", KeyEvent.KEYCODE_PROG_BLUE to "settings", KeyEvent.KEYCODE_INFO to "notif", KeyEvent.KEYCODE_GUIDE to "control")
            "samsung" -> mapOf(KeyEvent.KEYCODE_PROG_RED to "nowplaying", KeyEvent.KEYCODE_PROG_GREEN to "apps", KeyEvent.KEYCODE_PROG_YELLOW to "search", KeyEvent.KEYCODE_PROG_BLUE to "settings", KeyEvent.KEYCODE_INFO to "notif")
            "fire_tv" -> mapOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "media_toggle", KeyEvent.KEYCODE_MEDIA_NEXT to "media_next", KeyEvent.KEYCODE_MEDIA_PREVIOUS to "media_previous", KeyEvent.KEYCODE_MEDIA_REWIND to "media_rewind", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD to "media_fast_forward", KeyEvent.KEYCODE_INFO to "notif", KeyEvent.KEYCODE_F1 to "search")
            "lg" -> mapOf(KeyEvent.KEYCODE_PROG_RED to "nowplaying", KeyEvent.KEYCODE_PROG_GREEN to "apps", KeyEvent.KEYCODE_PROG_YELLOW to "search", KeyEvent.KEYCODE_PROG_BLUE to "settings", KeyEvent.KEYCODE_GUIDE to "control", KeyEvent.KEYCODE_INFO to "notif")
            "arcelik" -> mapOf(KeyEvent.KEYCODE_PROG_RED to "nowplaying", KeyEvent.KEYCODE_PROG_GREEN to "apps", KeyEvent.KEYCODE_PROG_YELLOW to "search", KeyEvent.KEYCODE_PROG_BLUE to "settings", KeyEvent.KEYCODE_GUIDE to "control", KeyEvent.KEYCODE_INFO to "notif")
            else -> mapOf(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "media_toggle", KeyEvent.KEYCODE_MEDIA_PLAY to "media_play", KeyEvent.KEYCODE_MEDIA_PAUSE to "media_pause", KeyEvent.KEYCODE_MEDIA_STOP to "media_stop", KeyEvent.KEYCODE_MEDIA_REWIND to "media_rewind", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD to "media_fast_forward", KeyEvent.KEYCODE_GUIDE to "apps", KeyEvent.KEYCODE_INFO to "notif", KeyEvent.KEYCODE_F1 to "search")
        }
        // F2/F3 üretici kumandalarında sık kullanılan Netflix ve Prime/YouTube
        // kısayollarıdır. Profil sıfırlaması bunları "none" ile ezmemeli.
        val defaults = profileDefaults + mapOf(
            KeyEvent.KEYCODE_F2 to defaultMediaKeyAction(KeyEvent.KEYCODE_F2),
            KeyEvent.KEYCODE_F3 to defaultMediaKeyAction(KeyEvent.KEYCODE_F3)
        )
        remoteKeys.forEach { (key, _) ->
            setRemoteAction(key, "none")
            setRemoteAction(key, "none", true)
            setRemoteDoubleAction(key, "none")
            setRemoteTripleAction(key, "none")
        }
        defaults.forEach { (key, action) -> setRemoteAction(key, action) }
    }

    /** Tüm özel tuş ve kombinasyon komutlarını temizler; seçili cihaz profilinin varsayılanlarını geri yükler. */
    fun resetRemoteMappings() {
        val keyCodes = (remoteKeyCodes + customRemoteKeys().map { it.first }).filterNot { it in reservedRemoteNavigationKeys }.toSet()
        val comboKeys = (p.all.keys + dataStoreValues.keys).filter { it.startsWith("remote_combo_") }.distinct()
        val actionKeys = keyCodes.flatMap { code ->
            listOf("remote_$code", "remote_${code}_short", "remote_${code}_long", "remote_${code}_double", "remote_${code}_triple")
        } + comboKeys
        actionKeys.distinct().forEach { key ->
            dataStoreValues = dataStoreValues + (key to "none")
            saveValue(key, "none")
        }
        setRemoteProfile(remoteProfile())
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

private val remoteKeys: List<Pair<Int, String>> = listOf(
    KeyEvent.KEYCODE_DPAD_CENTER to "OK / D-Pad Center",
    KeyEvent.KEYCODE_ENTER to "Enter", KeyEvent.KEYCODE_BUTTON_A to "A",
    KeyEvent.KEYCODE_ASSIST to "Google Asistan",
    KeyEvent.KEYCODE_F1 to "F1", KeyEvent.KEYCODE_F2 to "Netflix / Canlı TV",
    KeyEvent.KEYCODE_F3 to "Prime Video / YouTube", KeyEvent.KEYCODE_F4 to "F4",
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "Oynat / Duraklat",
    KeyEvent.KEYCODE_MEDIA_NEXT to "Sonraki", KeyEvent.KEYCODE_MEDIA_PREVIOUS to "Önceki",
    KeyEvent.KEYCODE_GUIDE to "Guide", KeyEvent.KEYCODE_INFO to "Info",
    KeyEvent.KEYCODE_PROG_RED to "Kırmızı", KeyEvent.KEYCODE_PROG_GREEN to "Yeşil",
    KeyEvent.KEYCODE_PROG_YELLOW to "Sarı", KeyEvent.KEYCODE_PROG_BLUE to "Mavi",
    KeyEvent.KEYCODE_TV to "TV", KeyEvent.KEYCODE_CHANNEL_UP to "Kanal +",
    KeyEvent.KEYCODE_CHANNEL_DOWN to "Kanal −",
    KeyEvent.KEYCODE_MEDIA_PLAY to "Medya oynat",
    KeyEvent.KEYCODE_MEDIA_PAUSE to "Medya duraklat",
    KeyEvent.KEYCODE_MEDIA_STOP to "Medya durdur",
    KeyEvent.KEYCODE_MEDIA_REWIND to "Geri sar",
    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD to "İleri sar",
    KeyEvent.KEYCODE_MEDIA_RECORD to "Kayıt",
    KeyEvent.KEYCODE_MEDIA_EJECT to "Çıkar",
    KeyEvent.KEYCODE_MEDIA_AUDIO_TRACK to "Ses izi",
    KeyEvent.KEYCODE_MEDIA_CLOSE to "Medya kapat",
    KeyEvent.KEYCODE_MEDIA_TOP_MENU to "Medya ana menüsü",
    KeyEvent.KEYCODE_MEDIA_SKIP_FORWARD to "İleri atla",
    KeyEvent.KEYCODE_MEDIA_SKIP_BACKWARD to "Geri atla",
    KeyEvent.KEYCODE_MEDIA_STEP_FORWARD to "İleri adım",
    KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD to "Geri adım",
    KeyEvent.KEYCODE_CAPTIONS to "Altyazı",
    KeyEvent.KEYCODE_TV_INPUT to "TV giriş seç",
    KeyEvent.KEYCODE_TV_POWER to "TV güç",
    KeyEvent.KEYCODE_TV_RADIO_SERVICE to "Radyo servisi",
    KeyEvent.KEYCODE_TV_TELETEXT to "Teletekst",
    KeyEvent.KEYCODE_TV_NUMBER_ENTRY to "Kanal numarası",
    KeyEvent.KEYCODE_TV_DATA_SERVICE to "TV veri servisi",
    KeyEvent.KEYCODE_TV_SATELLITE to "Uydu TV",
    KeyEvent.KEYCODE_TV_TERRESTRIAL_ANALOG to "Analog yayın",
    KeyEvent.KEYCODE_TV_TERRESTRIAL_DIGITAL to "Dijital yayın"
)
val remoteKeyCodes: Set<Int> = remoteKeys.map { it.first }.toSet()
/** OK her zaman odaklı öğeyi açar. Yalnız uzun basış ayrı bir kısayol olabilir. */
internal fun isRemoteConfirmKey(code: Int): Boolean = code in setOf(
    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A
)
private val reservedRemoteNavigationKeys = setOf(
    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER,
    KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE,
    KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_APP_SWITCH, KeyEvent.KEYCODE_TV_POWER, KeyEvent.KEYCODE_SLEEP
)

/** Android/TV işletim sisteminin kendisinin yönettiği, launcher içinde eşlenemeyen tuşlar. */
fun isRemoteKeySystemHandled(keyCode: Int): Boolean = keyCode in reservedRemoteNavigationKeys
private val remoteProfiles = listOf(
    "android_tv" to "Android TV / Google TV",
    "mibox" to "Xiaomi Mi Box / Mi TV Stick",
    "hiremco" to "Hiremco",
    "samsung" to "Samsung Smart TV",
    "fire_tv" to "Amazon Fire TV / Stick",
    "lg" to "LG webOS",
    "arcelik" to "Arçelik / Beko"
)
private val remoteActions = listOf(
    "none" to "Atanmadı", "home" to "Ana ekran", "apps" to "Uygulamalar",
    "settings" to "Ayarlar", "search" to "Ara", "control" to "Kontrol merkezi",
    "widgets" to "Widget Studio", "favorites" to "Favoriler", "recent" to "Son uygulamalar",
    "nowplaying" to "Medya oynatıcı", "notif" to "Bildirim merkezi",
    "haytv" to "Canlı TV (HayTv)",
    "open_apps" to "Sistem açık uygulamalar",
    "volume_up" to "Ses artır", "volume_down" to "Ses azalt", "mute" to "Sessize al",
    "media_toggle" to "Oynat / Duraklat", "media_play" to "Oynat", "media_pause" to "Duraklat", "media_stop" to "Durdur", "media_rewind" to "Geri sar", "media_fast_forward" to "İleri sar", "media_next" to "Sonraki içerik", "media_previous" to "Önceki içerik"
)


fun performRemoteAction(
    action: String,
    go: (String) -> Unit,
    goApps: (String) -> Unit,
    openPackage: ((String) -> Unit)? = null,
    systemAction: ((String) -> Unit)? = null
) {
    when {
        action.startsWith("app:") -> openPackage?.invoke(action.removePrefix("app:"))
        action == "home" -> go("home")
        action == "apps" -> goApps("Tümü")
        action == "settings" -> go("settings")
        action == "search" -> go("search")
        action == "control" -> go("control")
        action == "widgets" -> go("studio")
        action == "favorites" -> goApps("Favoriler")
        action == "recent" -> go("recent")
        action == "open_apps" -> if (systemAction != null) systemAction.invoke("open_apps") else go("recent")
        action == "nowplaying" -> go("nowplaying")
        action == "notif" -> go("notif")
        action == "haytv" -> go("haytv")
        action in setOf("volume_up", "volume_down", "mute", "media_toggle", "media_play", "media_pause", "media_stop", "media_rewind", "media_fast_forward", "media_next", "media_previous") -> systemAction?.invoke(action)
    }
}

@Composable
fun AdvancedCenterPage(ui: UiCtx, all: List<TvApp>, onBack: () -> Unit, initialSection: Int = 0) {
    val ctx = LocalContext.current
    val advanced = remember { AdvancedPrefs.get(ctx) }
    val settingsRepository = remember { HayalSettingsRepository(ctx) }
    val previewPrefs = remember { CardPreviewPrefs(ctx) }
    var previewPrefsRevision by remember { mutableStateOf(0) }
    val previewPrefsRevisionSnapshot = previewPrefsRevision
    val scope = rememberCoroutineScope()
    var pinDialog by remember { mutableStateOf(false) }
    var captureRemoteKey by remember { mutableStateOf(false) }
    var removeRemoteKeyTarget by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var remoteActionTarget by remember { mutableStateOf<Pair<Int, String>?>(null)}
    var remoteComboDialog by remember { mutableStateOf(false) }
    var remoteComboActionTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var remoteProfileDialog by remember { mutableStateOf(false) }
    var resetRemoteMappingsDialog by remember { mutableStateOf(false) }
    var showInputDevicesDialog by remember { mutableStateOf(false) }
    var showImportProfileDialog by remember { mutableStateOf(false) }
    var importProfileDraft by remember { mutableStateOf("") }
    var importProfileError by remember { mutableStateOf("") }
    var profileDialog by remember { mutableStateOf<HayalProfile?>(null) }
    var pendingProfile by remember { mutableStateOf<HayalProfile?>(null) }
    var pendingAllowedPackage by remember { mutableStateOf<String?>(null) }
    var allowedPinDialog by remember { mutableStateOf(false) }
    var allowedPin by remember { mutableStateOf("") }
    var allowedPinError by remember { mutableStateOf("") }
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
    val availableRemoteActions = remoteActions + all.map { ("app:" + it.pkg) to ("Uygulama: " + it.label) }
    val configuredRemoteKeys = (remoteKeys + advanced.customRemoteKeys()).distinctBy { it.first }
    val activeRemoteKeys = configuredRemoteKeys.filter { (key, _) ->
        advanced.remoteAction(key, false) != "none" ||
            advanced.remoteAction(key, true) != "none" ||
            advanced.remoteDoubleAction(key) != "none" ||
            advanced.remoteTripleAction(key) != "none" ||
            advanced.remoteCombos().any { it.first == key || it.second == key }
    }
    val editableRemoteKeys = configuredRemoteKeys.filterNot { isRemoteKeySystemHandled(it.first) }
    val rows = buildList {
        previewPrefsRevisionSnapshot.hashCode()
        HayalProfile.values().forEach { mode ->
            add(SRow(mode.title, when (mode) {
                HayalProfile.MAIN -> "Tüm uygulamalara erişim"
                HayalProfile.CHILD -> "Yalnızca izin verilen uygulamalar"
                HayalProfile.GUEST -> "Misafir profili; kullanım geçmişi kaydedilmez"
            }, if (advanced.profile == mode) "Aktif" else "Geç") {
                when {
                    mode == advanced.profile -> Unit
                    !advanced.hasPin && mode != HayalProfile.MAIN -> { pendingProfile = mode; pinDialog = true }
                    advanced.hasPin -> profileDialog = mode
                    else -> {
                        advanced.changeProfile(mode)
                        ui.store.updateGuestMode(mode == HayalProfile.GUEST)
                    }
                }
            })
        }
        add(SRow("Ebeveyn PIN'i", "4–8 haneli PIN; PBKDF2 ile özetlenerek saklanır", if (advanced.hasPin) "Değiştir" else "Oluştur") { pinDialog = true })
        add(SRow("PIN hatalı deneme sınırı", "Kilitlenmeden önce izin verilen hatalı PIN sayısı", "${advanced.pinMaxAttempts()} deneme") {
            val options = listOf(3, 5, 7, 10)
            val current = advanced.pinMaxAttempts()
            advanced.changePinPolicy(maxAttempts = options[(options.indexOf(current).coerceAtLeast(0) + 1) % options.size])
        })
        add(SRow("PIN bekleme süresi", "Hatalı deneme sınırı aşılınca tekrar denemeden önce beklenecek süre", "${advanced.pinLockSeconds()} saniye") {
            val options = listOf(15, 30, 60, 120)
            val current = advanced.pinLockSeconds()
            advanced.changePinPolicy(lockSeconds = options[(options.indexOf(current).coerceAtLeast(0) + 1) % options.size])
        })
        all.forEach { app ->
            val allowed = app.pkg in advanced.allowedPackages()
            add(SRow(app.label, app.pkg, if (allowed) "İzinli" else "Engelli") {
                if (advanced.profile == HayalProfile.CHILD && advanced.hasPin) {
                    pendingAllowedPackage = app.pkg
                    allowedPin = ""
                    allowedPinError = ""
                    allowedPinDialog = true
                } else advanced.toggleAllowed(app.pkg)
            })
        }
        val currentProfile = advanced.remoteProfile()
        add(SRow("Kumanda profili", "Cihazının kumanda modelini seç", remoteProfiles.firstOrNull { it.first == currentProfile }?.second ?: "Android TV") {
            remoteProfileDialog = true
        })
        add(SRow("Yeni tuş tanı", "Kumandadaki özel tuşa bas; tuş kodunu otomatik kaydet", "Tuşu yakala") { captureRemoteKey = true })
        add(SRow("İki tuş kombinasyonu", "İki tuşa aynı anda basıldığında çalışacak komutu seç", "${advanced.remoteCombos().size} eşleştirme") { remoteComboDialog = true })
        add(SRow("Uzun basma süresi", "Kumanda tuşlarında uzun basma algılama eşiği", "${advanced.remoteLongPressMs()} ms") {
            advanced.setRemoteLongPressMs(RemoteTimingPolicy.nextOption(advanced.remoteLongPressMs(), RemoteTimingPolicy.LONG_PRESS_OPTIONS))
        })
        add(SRow("Çift basma süresi", "Özel tuşlarda çift basma algılama aralığı", "${advanced.remoteDoublePressMs()} ms") {
            advanced.setRemoteDoublePressMs(RemoteTimingPolicy.nextOption(advanced.remoteDoublePressMs(), RemoteTimingPolicy.DOUBLE_PRESS_OPTIONS))
        })
        add(SRow("Menü çift basma süresi", "Menü tuşu ile Açık Uygulamalar'a geçiş aralığı", "${advanced.remoteMenuDoublePressMs()} ms") {
            advanced.setRemoteMenuDoublePressMs(RemoteTimingPolicy.nextOption(advanced.remoteMenuDoublePressMs(), RemoteTimingPolicy.MENU_DOUBLE_PRESS_OPTIONS))
        })
        add(SRow("Geri ile kurtarma süresi", "Takılan uygulamalardan çıkmak için Geri tuşuna basılı tutma süresi", "${advanced.remoteBackEscapeMs()} ms") {
            advanced.setRemoteBackEscapeMs(RemoteTimingPolicy.nextOption(advanced.remoteBackEscapeMs(), RemoteTimingPolicy.BACK_ESCAPE_OPTIONS))
        })
        add(SRow("Tuş tekrar hızı", "Oyun ve desteklenen kumanda kontrolleri için tekrar aralığı", "${advanced.remoteRepeatMs()} ms") {
            advanced.setRemoteRepeatMs(RemoteTimingPolicy.nextOption(advanced.remoteRepeatMs(), RemoteTimingPolicy.REPEAT_OPTIONS))
        })
        add(SRow("Bağlı giriş cihazları", "Bluetooth, USB, gamepad, klavye ve fare cihazlarını algıla", "${readConnectedInputDevices().size} cihaz") {
            showInputDevicesDialog = true
        })
        add(SRow("Tuş testi", "Algılanan tuş kodlarını ve tepkimeyi canlı test et", "Aç") {
            ui.go("keytest")
        })
        add(SRow("Profili dışa aktar", "Kumanda ayarlarını, zamanlamaları ve eşlemeleri JSON olarak paylaş", "Dışa aktar") {
            val json = advanced.exportRemoteProfileJson()
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            runCatching { clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("HayalOS Kumanda Profili", json)) }
            val sent = runCatching {
                ctx.startActivity(
                    android.content.Intent.createChooser(
                        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, "HayalOS Kumanda Profili")
                            putExtra(android.content.Intent.EXTRA_TEXT, json)
                        },
                        "Kumanda profilini paylaş"
                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
            Toast.makeText(
                ctx,
                if (sent) "Profil panoya kopyalandı ve paylaşım ekranı açıldı." else "Profil JSON olarak panoya kopyalandı.",
                Toast.LENGTH_LONG
            ).show()
        })
        add(SRow("Profili içe aktar", "Önceden dışa aktarılan JSON kumanda profilini geri yükle", "İçe aktar") {
            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            importProfileDraft = runCatching { clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty() }.getOrDefault("")
            importProfileError = ""
            showImportProfileDialog = true
        })
        add(SRow("Eşlemeleri varsayılana döndür", "Özel komutları ve kombinasyonları temizler; seçili kumandanın varsayılanlarını yükler", "Sıfırla") { resetRemoteMappingsDialog = true })
        add(SRow("Film / dizi fragman önizlemesi", "Kart üzerinde odak beklediğinde sessiz fragmanı aç", if (previewPrefs.trailersEnabled()) "Açık" else "Kapalı") {
            previewPrefs.setTrailersEnabled(!previewPrefs.trailersEnabled())
            previewPrefsRevision++
        })
        add(SRow("Canlı kanal kartı önizlemesi", "Odaklanan kanal kartında sessiz canlı yayın göster", if (previewPrefs.liveEnabled()) "Açık" else "Kapalı") {
            previewPrefs.setLiveEnabled(!previewPrefs.liveEnabled())
            previewPrefsRevision++
        })
        add(SRow("Kart önizleme gecikmesi", "Önizleme başlamadan önce odakta beklenecek süre", "${previewPrefs.delayMs()} ms") {
            previewPrefs.cycleDelay()
            previewPrefsRevision++
        })
        add(SRow("Düşük veri modu", "Açıkken kartlardaki video önizlemelerini kapatır", if (previewPrefs.lowDataMode()) "Açık" else "Kapalı") {
            previewPrefs.setLowDataMode(!previewPrefs.lowDataMode())
            previewPrefsRevision++
        })
        editableRemoteKeys.forEach { (key, label) ->
            (if (isRemoteConfirmKey(key)) listOf("long") else listOf("short", "long", "double", "triple")).forEach { pressType ->
                val action = when (pressType) {
                    "long" -> advanced.remoteAction(key, true)
                    "double" -> advanced.remoteDoubleAction(key)
                    "triple" -> advanced.remoteTripleAction(key)
                    else -> advanced.remoteAction(key, false)
                }
                val pressLabel = when (pressType) {
                    "long" -> "Uzun basma"
                    "double" -> "Çift basma"
                    "triple" -> "Üç kez basma"
                    else -> "Kısa basma"
                }
                val actionLabel = availableRemoteActions.firstOrNull { it.first == action }?.second ?: "Atanmadı"
                add(SRow("$label • $pressLabel", "Tuş kodu: $key", actionLabel) {
                    remoteActionTarget = key to pressType
                })
            }
        }
        advanced.customRemoteKeys().forEach { (key, label) ->
            add(SRow("Özel tuşu kaldır • $label", "Tuş kodu: $key • Eşlemeleri de temizlenir", "Kaldır") {
                removeRemoteKeyTarget = key to label
            })
        }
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
    }

    var section by remember { mutableStateOf(initialSection.coerceIn(0, 2)) }
    var remoteSearchQuery by remember { mutableStateOf("") }
    val sectionNames = listOf("Profiller", "Kumanda", "Cihaz güvenliği")
    val profileNames = HayalProfile.values().map { it.title }.toSet()
    val remoteNames = editableRemoteKeys.flatMap { (code, label) -> if(isRemoteConfirmKey(code)) listOf("$label • Uzun basma") else listOf("$label • Kısa basma", "$label • Uzun basma", "$label • Çift basma", "$label • Üç kez basma") }.toSet() +
        advanced.customRemoteKeys().map { (_, label) -> "Özel tuşu kaldır • $label" }.toSet() +
        setOf(
            "Kumanda profili",
            "Yeni tuş tanı",
            "İki tuş kombinasyonu",
            "Uzun basma süresi",
            "Çift basma süresi",
            "Menü çift basma süresi",
            "Geri ile kurtarma süresi",
            "Tuş tekrar hızı",
            "Bağlı giriş cihazları",
            "Tuş testi",
            "Profili dışa aktar",
            "Profili içe aktar",
            "Eşlemeleri varsayılana döndür"
        )
    val securityNames = setOf("Secure ADB", "TV / HDMI girişleri")
    val visibleRows = rows.filter { row ->
        val inSection = when (section) {
            0 -> row.title in profileNames || row.title in setOf("Ebeveyn PIN'i", "PIN hatalı deneme sınırı", "PIN bekleme süresi") || all.any { it.label == row.title }
            1 -> row.title in remoteNames
            else -> row.title in securityNames || row.title.contains("HDMI")
        }
        val query = remoteSearchQuery.trim()
        inSection && (section != 1 || query.isBlank() ||
            row.title.contains(query, ignoreCase = true) ||
            row.desc.contains(query, ignoreCase = true) ||
            row.value.contains(query, ignoreCase = true))
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "advanced_$section") {
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Gelişmiş özellikler", "Profiller • kumanda • cihaz güvenliği", onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            sectionNames.forEachIndexed { index, name ->
                GlassButton(name, Icons.Rounded.Tune, Modifier.weight(1f), selected = section == index, focusKey = "adv_sec_$index", contentId = name, focusIndex = index) { section = index }
            }
        }
        if (section == 1) {
            RemoteControlVisual(advanced.remoteProfile(), activeRemoteKeys) { code ->
                remoteActionTarget = code to "short"
            }
            val (remoteSearchEditing, remoteSearchGate) = rememberTvKeyboardGate()
            OutlinedTextField(
                value = remoteSearchQuery,
                onValueChange = { remoteSearchQuery = it },
                readOnly = !remoteSearchEditing,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).then(remoteSearchGate),
                label = { Text("Kumanda tuşu veya işlem ara") },
                singleLine = true
            )
            TvTextEditActions(remoteSearchQuery, onValueChange = { remoteSearchQuery = it })
        }
        SettingsList(visibleRows, Modifier.weight(1f))
    }

    if (captureRemoteKey) RemoteKeyCaptureDialog(advanced) { captureRemoteKey = false }
    removeRemoteKeyTarget?.let { target ->
        HayalDialogFocusGuard("adv_remove_key_${target.first}")
        AlertDialog(
            onDismissRequest = { removeRemoteKeyTarget = null },
            title = { Text("Özel kumanda tuşunu kaldır") },
            text = { Text("${target.second} (kod: ${target.first}) ve bu tuşa bağlı kısa, uzun, çift, üçlü ve kombinasyon eşlemeleri kaldırılacak.") },
            confirmButton = {
                TextButton(onClick = {
                    advanced.removeCustomRemoteKey(target.first)
                    removeRemoteKeyTarget = null
                }) { Text("Kaldır") }
            },
            dismissButton = { TextButton(onClick = { removeRemoteKeyTarget = null }) { Text("Vazgeç") } }
        )
    }
    if (resetRemoteMappingsDialog) {
        HayalDialogFocusGuard("adv_reset_remote_mappings")
        AlertDialog(
            onDismissRequest = { resetRemoteMappingsDialog = false },
            title = { Text("Kumanda eşlemelerini sıfırla") },
            text = { Text("Özel tuşlara ve iki tuş kombinasyonlarına atanmış komutlar temizlenecek. Seçili kumanda modelinin varsayılan eşlemeleri yeniden yüklenecek. Özel tuş adları korunacak.") },
            confirmButton = {
                TextButton(onClick = {
                    advanced.resetRemoteMappings()
                    resetRemoteMappingsDialog = false
                    Toast.makeText(ctx, "Kumanda eşlemeleri varsayılana döndürüldü.", Toast.LENGTH_LONG).show()
                }) { Text("Sıfırla") }
            },
            dismissButton = { TextButton(onClick = { resetRemoteMappingsDialog = false }) { Text("Vazgeç") } }
        )
    }
    if (showInputDevicesDialog) {
        val devices = remember { readConnectedInputDevices() }
        HayalDialogFocusGuard("adv_input_devices")
        AlertDialog(
            onDismissRequest = { showInputDevicesDialog = false },
            title = { Text("Bağlı giriş cihazları (${devices.size})") },
            text = {
                if (devices.isEmpty()) {
                    Text("Fiziksel veya harici kumanda / klavye / gamepad algılanmadı.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(devices, key = { it.id }) { dev ->
                            Text("• ${dev.name}\n  Tür: ${dev.category}${if (dev.isExternal) " • Harici (BT/USB)" else ""}", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showInputDevicesDialog = false }) { Text("Kapat") } }
        )
    }
    if (showImportProfileDialog) {
        val (draftEditing, draftGate) = rememberTvKeyboardGate()
        HayalDialogFocusGuard("adv_import_profile")
        AlertDialog(
            onDismissRequest = { showImportProfileDialog = false },
            title = { Text("Kumanda profili içe aktar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dışa aktarılan JSON profil metnini yapıştırın. PIN ve gizli bilgiler içermez.", fontSize = 11.sp)
                    OutlinedTextField(
                        value = importProfileDraft,
                        onValueChange = { importProfileDraft = it; importProfileError = "" },
                        readOnly = !draftEditing,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 180.dp).then(draftGate),
                        label = { Text("Profil JSON") }
                    )
                    if (importProfileError.isNotBlank()) {
                        Text(importProfileError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = advanced.importRemoteProfileJson(importProfileDraft)
                    res.onSuccess { count ->
                        showImportProfileDialog = false
                        Toast.makeText(ctx, "Kumanda profili yüklendi ($count ayar uygulandı).", Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        importProfileError = err.message ?: "Profil JSON geçersiz."
                    }
                }) { Text("Geri yükle") }
            },
            dismissButton = { TextButton(onClick = { showImportProfileDialog = false }) { Text("İptal") } }
        )
    }
    if (remoteComboDialog) {
        val comboKeys = editableRemoteKeys.filterNot { isRemoteConfirmKey(it.first) }
        val comboPairs = comboKeys.flatMapIndexed { index, first ->
            comboKeys.drop(index + 1).map { second -> Triple(first.first, second.first, "${first.second} + ${second.second}") }
        }
        HayalDialogFocusGuard("adv_remote_combo")
        AlertDialog(
            onDismissRequest = { remoteComboDialog = false },
            title = { Text("İki tuş kombinasyonu") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp).focusRestorer(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(comboPairs) { combo ->
                        val action = advanced.remoteComboAction(combo.first, combo.second)
                        val actionLabel = availableRemoteActions.firstOrNull { it.first == action }?.second ?: "Komut seç"
                        GlassButton("${combo.third} • $actionLabel", Icons.Rounded.Tune, Modifier.fillMaxWidth()) {
                            remoteComboActionTarget = combo.first to combo.second
                            remoteComboDialog = false
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { remoteComboDialog = false }) { Text("Kapat") } }
        )
    }
    remoteComboActionTarget?.let { pair ->
        HayalDialogFocusGuard("adv_combo_action_${pair.first}_${pair.second}")
        AlertDialog(
            onDismissRequest = { remoteComboActionTarget = null },
            title = { Text("Kombinasyon komutu seç") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp).focusRestorer(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(availableRemoteActions) { item ->
                        GlassButton(item.second, Icons.Rounded.Tune, Modifier.fillMaxWidth(),
                            selected = advanced.remoteComboAction(pair.first, pair.second) == item.first) {
                            advanced.setRemoteComboAction(pair.first, pair.second, item.first)
                            remoteComboActionTarget = null
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { remoteComboActionTarget = null }) { Text("Kapat") } }
        )
    }
    if (remoteProfileDialog) {
        HayalDialogFocusGuard("adv_remote_profile")
        AlertDialog(
        onDismissRequest = { remoteProfileDialog = false },
        title = { Text("Kumanda modelini seç") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp).focusRestorer(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(remoteProfiles) { profile ->
                    GlassButton(profile.second, Icons.Rounded.Tune, Modifier.fillMaxWidth(), selected = advanced.remoteProfile() == profile.first) {
                        advanced.setRemoteProfile(profile.first)
                        remoteProfileDialog = false
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { remoteProfileDialog = false }) { Text("Kapat") } }
    )
    }
    remoteActionTarget?.let { target ->
        HayalDialogFocusGuard("adv_remote_action_${target.first}_${target.second}")
        AlertDialog(
            onDismissRequest = { remoteActionTarget = null },
            title = { Text("Tuş komutu seç") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp).focusRestorer(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(availableRemoteActions) { item ->
                        GlassButton(item.second, Icons.Rounded.Tune, Modifier.fillMaxWidth(),
                            selected = when (target.second) {
                                "long" -> advanced.remoteAction(target.first, true)
                                "double" -> advanced.remoteDoubleAction(target.first)
                                "triple" -> advanced.remoteTripleAction(target.first)
                                else -> advanced.remoteAction(target.first, false)
                            } == item.first) {
                            when (target.second) {
                                "long" -> advanced.setRemoteAction(target.first, item.first, true)
                                "double" -> advanced.setRemoteDoubleAction(target.first, item.first)
                                "triple" -> advanced.setRemoteTripleAction(target.first, item.first)
                                else -> advanced.setRemoteAction(target.first, item.first, false)
                            }
                            remoteActionTarget = null
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { remoteActionTarget = null }) { Text("Kapat") } }
        )
    }

    if (pinDialog) {
        val (pinEditing, pinKeyboardGate) = rememberTvKeyboardGate()
        HayalDialogFocusGuard("adv_pin_dialog")
        AlertDialog(
            onDismissRequest = { pinDialog = false; currentPin = ""; newPin = ""; pinError = "" },
            title = { Text("Ebeveyn PIN'i") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (advanced.hasPin) OutlinedTextField(currentPin, { currentPin = it.filter(Char::isDigit).take(8) }, readOnly = !pinEditing, modifier = Modifier.fillMaxWidth().then(pinKeyboardGate), label = { Text("Mevcut PIN") }, singleLine = true)
                    OutlinedTextField(newPin, { newPin = it.filter(Char::isDigit).take(8) }, readOnly = !pinEditing, modifier = Modifier.fillMaxWidth().then(pinKeyboardGate), label = { Text("Yeni PIN (4–8 hane)") }, singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (advanced.hasPin && !advanced.verifyPin(currentPin)) pinError = "Mevcut PIN yanlış."
                else if (!advanced.setPin(newPin)) pinError = "PIN 4–8 rakam olmalıdır."
                else {
                    pendingProfile?.let {
                        advanced.changeProfile(it)
                        ui.store.updateGuestMode(it == HayalProfile.GUEST)
                    }
                    pendingProfile = null
                    pinDialog = false; currentPin = ""; newPin = ""; pinError = ""
                }
            }) { Text("Kaydet") } },
            dismissButton = { TextButton(onClick = { pinDialog = false }) { Text("İptal") } }
        )
    }

    profileDialog?.let { target ->
        val (profilePinEditing, profilePinGate) = rememberTvKeyboardGate()
        HayalDialogFocusGuard("adv_profile_switch_${target.name}")
        AlertDialog(
            onDismissRequest = { profileDialog = null; currentPin = ""; pinError = "" },
            title = { Text("Profil geçişi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ebeveyn PIN'ini girin.")
                    OutlinedTextField(currentPin, { currentPin = it.filter(Char::isDigit).take(8) }, readOnly = !profilePinEditing, modifier = Modifier.fillMaxWidth().then(profilePinGate), label = { Text("PIN") }, singleLine = true)
                    if (pinError.isNotBlank()) Text(pinError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (advanced.verifyPin(currentPin)) {
                    advanced.changeProfile(target)
                    ui.store.updateGuestMode(target == HayalProfile.GUEST)
                    profileDialog = null; currentPin = ""; pinError = ""
                }
                else pinError = advanced.pinFailureMessage()
            }) { Text("Onayla") } },
            dismissButton = { TextButton(onClick = { profileDialog = null; currentPin = ""; pinError = "" }) { Text("İptal") } }
        )
    }

    if (allowedPinDialog) {
        val (allowedPinEditing, allowedPinGate) = rememberTvKeyboardGate()
        HayalDialogFocusGuard("adv_allowed_pin")
        AlertDialog(
            onDismissRequest = {
                allowedPinDialog = false
                pendingAllowedPackage = null
                allowedPin = ""
                allowedPinError = ""
            },
            title = { Text("Ebeveyn doğrulaması") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Çocuk profilinin uygulama izinlerini değiştirmek için ebeveyn PIN'ini girin.")
                    OutlinedTextField(allowedPin, { allowedPin = it.filter(Char::isDigit).take(8) }, readOnly = !allowedPinEditing, modifier = Modifier.fillMaxWidth().then(allowedPinGate), label = { Text("Ebeveyn PIN'i") }, singleLine = true)
                    if (allowedPinError.isNotBlank()) Text(allowedPinError, color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                if (advanced.verifyPin(allowedPin)) {
                    pendingAllowedPackage?.let { advanced.toggleAllowed(it) }
                    allowedPinDialog = false
                    pendingAllowedPackage = null
                    allowedPin = ""
                    allowedPinError = ""
                } else allowedPinError = advanced.pinFailureMessage()
            }) { Text("Onayla") } },
            dismissButton = { TextButton(onClick = {
                allowedPinDialog = false
                pendingAllowedPackage = null
                allowedPin = ""
                allowedPinError = ""
            }) { Text("İptal") } }
        )
    }
    }
}


@Composable
private fun RemoteControlPreview(profile: String) {
    val brand = when (profile) {
        "mibox" -> "Xiaomi Mi Remote"
        "hiremco" -> "Hiremco Kumanda"
        "samsung" -> "Samsung Smart Remote"
        "fire_tv" -> "Amazon Fire TV Remote"
        "lg" -> "LG Magic Remote"
        "arcelik" -> "Arçelik / Beko Kumanda"
        else -> "Android TV / Google TV Kumandası"
    }
    val keys = when (profile) {
        "hiremco", "samsung", "lg", "arcelik" -> listOf("POWER", "SOURCE", "GUIDE", "INFO", "RED", "GREEN", "YELLOW", "BLUE", "CH+", "CH−", "VOL+", "VOL−")
        "fire_tv" -> listOf("POWER", "HOME", "BACK", "MENU", "VOICE", "PLAY/PAUSE", "PREV", "NEXT")
        "mibox" -> listOf("POWER", "GOOGLE", "HOME", "BACK", "MENU", "LIVE", "PLAY/PAUSE")
        else -> listOf("POWER", "INPUT", "HOME", "BACK", "MENU", "GUIDE", "INFO", "PLAY/PAUSE", "VOL+", "VOL−", "CH+", "CH−")
    }
    Panel(Modifier.fillMaxWidth(), "Seçili kumanda • $brand") {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                keys.take(3).forEach { key -> GlassButton(key, Icons.Rounded.Tune, Modifier.weight(1f)) {} }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                GlassButton("▲", Icons.Rounded.Tune, Modifier.weight(1f)) {}
                GlassButton("◀", Icons.Rounded.Tune, Modifier.weight(1f)) {}
                GlassButton("OK", Icons.Rounded.Tune, Modifier.weight(1f)) {}
                GlassButton("▶", Icons.Rounded.Tune, Modifier.weight(1f)) {}
                GlassButton("▼", Icons.Rounded.Tune, Modifier.weight(1f)) {}
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                keys.drop(3).take(5).forEach { key -> GlassButton(key, Icons.Rounded.Tune, Modifier.weight(1f)) {} }
            }
            Text("Tuş etiketleri seçilen kumanda profiline göre gösterilir. Üreticiye göre fiziksel tuş dizilimi değişebilir.", color = Ink.muted, fontSize = 9.sp)
        }
    }
}

@Composable
fun RemoteKeyCaptureDialog(advanced: AdvancedPrefs, onDismiss: () -> Unit) {
    val requester = remember { FocusRequester() }
    var captured by remember { mutableStateOf("") }
    HayalDialogFocusGuard("adv_capture_remote_key", firstFocusRequester = requester)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kumanda tuşunu tanı") },
        text = {
            Box(
                Modifier.fillMaxWidth().height(110.dp)
                    .focusRequester(requester).focusable()
                    .onPreviewKeyEvent { event ->
                        val code = event.nativeKeyEvent.keyCode
                        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 && code > 0 &&
                            code !in reservedRemoteNavigationKeys && code != KeyEvent.KEYCODE_DPAD_CENTER &&
                            code != KeyEvent.KEYCODE_ENTER
                        ) {
                            val label = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_").replace('_', ' ')
                            advanced.addCustomRemoteKey(code, label)
                            captured = "$label • $code"
                            true
                        } else false
                    },
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text(if (captured.isBlank()) "Eşleştirmek istediğin özel kumanda tuşuna bas." else "Tanınan tuş: $captured", color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tamam") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}
