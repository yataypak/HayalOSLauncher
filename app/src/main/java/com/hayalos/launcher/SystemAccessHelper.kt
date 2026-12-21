package com.hayalos.launcher

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast

/**
 * Gerçek Android API sonuçlarını yansıtan izin durumu.
 * Kullanıcı izin vermeden asla GRANTED döndürülmez.
 */
enum class SystemAccessState(val label: String) {
    GRANTED("Verildi"),
    DENIED("Verilmedi"),
    UNSUPPORTED("Cihaz tarafından desteklenmiyor")
}

/**
 * Kumanda tek/çift/uzun basma süreleri için güvenli sınırlandırma yardımcı sınıfı.
 * Varsayılanlar mevcut HayalOS davranışını birebir korur.
 */
object RemoteTimingPolicy {
    const val DEFAULT_LONG_PRESS_MS = 550L
    const val DEFAULT_DOUBLE_PRESS_MS = 380L
    const val DEFAULT_MENU_DOUBLE_PRESS_MS = 650L
    const val DEFAULT_BACK_ESCAPE_MS = 1200L
    const val DEFAULT_REPEAT_MS = 180L

    val LONG_PRESS_OPTIONS = listOf(400L, 550L, 750L, 1000L, 1250L)
    val DOUBLE_PRESS_OPTIONS = listOf(280L, 380L, 500L, 650L, 800L)
    val MENU_DOUBLE_PRESS_OPTIONS = listOf(450L, 650L, 850L, 1050L)
    val BACK_ESCAPE_OPTIONS = listOf(800L, 1200L, 1800L, 2400L)
    val REPEAT_OPTIONS = listOf(100L, 140L, 180L, 250L, 350L)

    fun clampLongPress(value: Long): Long = value.coerceIn(350L, 1800L)
    fun clampDoublePress(value: Long): Long = value.coerceIn(200L, 900L)
    fun clampMenuDoublePress(value: Long): Long = value.coerceIn(300L, 1200L)
    fun clampBackEscape(value: Long): Long = value.coerceIn(600L, 3000L)
    fun clampRepeatMs(value: Long): Long = value.coerceIn(80L, 500L)

    fun nextOption(current: Long, options: List<Long>): Long {
        val idx = options.indexOfFirst { it == current }
        return if (idx < 0) options.first() else options[(idx + 1) % options.size]
    }
}

/** A press is identified by its actual Android DOWN timestamp, not a debounce interval. */
internal class PhysicalPressLedger {
    private val lastHandled = LinkedHashMap<Triple<Int, Int, Int>, Long>()
    fun wasHandled(device: Int, code: Int, scan: Int, downTime: Long): Boolean =
        lastHandled[Triple(device, code, scan)] == downTime
    fun remember(device: Int, code: Int, scan: Int, downTime: Long) {
        lastHandled[Triple(device, code, scan)] = downTime
        while (lastHandled.size > 64) lastHandled.remove(lastHandled.keys.first())
    }
    fun clear() = lastHandled.clear()
}

internal enum class LauncherMenuDestination { APPS, HOME, RECENT, RETURN }

/** MENU's second distinct press must use the user's configured window and same input source. */
internal fun launcherMenuDestination(page: String, now: Long, lastTapAt: Long, sameSource: Boolean, windowMs: Long, appSwitch: Boolean): LauncherMenuDestination = when {
    appSwitch -> LauncherMenuDestination.RECENT
    page == "apps" && sameSource && lastTapAt > 0L && now - lastTapAt in 0L..RemoteTimingPolicy.clampMenuDoublePress(windowMs) -> LauncherMenuDestination.RECENT
    page == "apps" -> LauncherMenuDestination.HOME
    page == "recent" -> LauncherMenuDestination.RETURN
    else -> LauncherMenuDestination.APPS
}

/**
 * Bildirim okundu/okunmadı ve uygulama bazlı sessize alma durumları için saf Kotlin yardımcısı.
 */
class NotificationStateStore(
    initialReadKeys: Set<String> = emptySet(),
    initialMutedPackages: Set<String> = emptySet()
) {
    private val readKeys = initialReadKeys.toMutableSet()
    private val mutedPackages = initialMutedPackages.toMutableSet()

    @Synchronized
    fun isRead(key: String): Boolean = key in readKeys

    @Synchronized
    fun markRead(key: String): Boolean = readKeys.add(key)

    @Synchronized
    fun markAllRead(keys: Collection<String>): Boolean = readKeys.addAll(keys)

    @Synchronized
    fun removeKey(key: String) {
        readKeys.remove(key)
    }

    @Synchronized
    fun clearReadKeys() {
        readKeys.clear()
    }

    @Synchronized
    fun prune(activeKeys: Set<String>) {
        readKeys.retainAll(activeKeys)
    }

    @Synchronized
    fun unreadCount(allKeys: Collection<String>): Int =
        allKeys.asSequence().distinct().count { it !in readKeys && it.isNotBlank() }

    @Synchronized
    fun isMuted(pkg: String): Boolean = pkg in mutedPackages

    @Synchronized
    fun toggleMute(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        return if (!mutedPackages.add(pkg)) {
            mutedPackages.remove(pkg)
            false
        } else true
    }

    @Synchronized
    fun readSnapshot(): Set<String> = readKeys.toSet()

    @Synchronized
    fun mutedSnapshot(): Set<String> = mutedPackages.toSet()
}

internal fun detectDeviceFamily(context: Context): String {
    val pm = context.packageManager
    val isFire = Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
        Build.BRAND.equals("Amazon", ignoreCase = true) ||
        Build.DEVICE.startsWith("aft", ignoreCase = true)
    val modelLower = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} ${Build.DEVICE}".lowercase()
    val isMiTv = modelLower.contains("mitv") || modelLower.contains("mibox") ||
        modelLower.contains("mdz-") || modelLower.contains("xiaomi") && (
        pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
        )
    val isTv = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
        pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
    return when {
        isFire -> "Fire TV"
        isMiTv -> "Xiaomi Mi Box / Mi Stick"
        isTv -> "Android TV / Google TV / TV Box"
        context.resources.configuration.smallestScreenWidthDp >= 600 -> "Tablet"
        else -> "Telefon"
    }
}

internal fun hasSystemFeatureSafe(context: Context, feature: String): Boolean =
    runCatching { context.packageManager.hasSystemFeature(feature) }.getOrDefault(false)

internal fun isNetworkConnected(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH))
}.getOrDefault(false)

internal fun isBluetoothSupported(context: Context): Boolean =
    hasSystemFeatureSafe(context, PackageManager.FEATURE_BLUETOOTH) ||
        hasSystemFeatureSafe(context, PackageManager.FEATURE_BLUETOOTH_LE)

internal fun isMicrophoneSupported(context: Context): Boolean =
    hasSystemFeatureSafe(context, PackageManager.FEATURE_MICROPHONE)

internal fun isCameraSupported(context: Context): Boolean =
    hasSystemFeatureSafe(context, PackageManager.FEATURE_CAMERA_ANY)

internal fun isLocationSupported(context: Context): Boolean =
    hasSystemFeatureSafe(context, PackageManager.FEATURE_LOCATION) ||
        hasSystemFeatureSafe(context, PackageManager.FEATURE_LOCATION_NETWORK) ||
        hasSystemFeatureSafe(context, PackageManager.FEATURE_LOCATION_GPS)

internal fun isPipSupported(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        hasSystemFeatureSafe(context, PackageManager.FEATURE_PICTURE_IN_PICTURE)

internal fun isUsageAccessGranted(context: Context): Boolean = runCatching {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, context.applicationInfo.uid, context.packageName)
    mode == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

internal fun isBatteryOptimizationExempt(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || runCatching {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
    }.getOrDefault(false)

internal fun isExactAlarmAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || runCatching {
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
            ?.canScheduleExactAlarms() == true
    }.getOrDefault(false)

internal fun isNotificationsAllowed(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.N || runCatching {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.areNotificationsEnabled() == true
    }.getOrDefault(false)

internal fun isDndPolicyGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || runCatching {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
            ?.isNotificationPolicyAccessGranted == true
    }.getOrDefault(false)

internal fun resolveHomeRoleState(roleAvailable: Boolean, roleHeld: Boolean, resolvedPackage: String?, ownPackage: String, hasHomeCandidates: Boolean): SystemAccessState = when {
    roleAvailable -> if (roleHeld) SystemAccessState.GRANTED else SystemAccessState.DENIED
    resolvedPackage == ownPackage -> SystemAccessState.GRANTED
    hasHomeCandidates || !resolvedPackage.isNullOrBlank() -> SystemAccessState.DENIED
    else -> SystemAccessState.UNSUPPORTED
}

internal fun readHomeRoleState(context: Context): SystemAccessState {
    val role = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) runCatching {
        val manager = context.getSystemService(RoleManager::class.java)
        if (manager?.isRoleAvailable(RoleManager.ROLE_HOME) == true) true to manager.isRoleHeld(RoleManager.ROLE_HOME)
        else false to false
    }.getOrDefault(false to false) else false to false
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = runCatching {
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    }.getOrNull()
    val candidates = runCatching { context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty() }.getOrDefault(false)
    return resolveHomeRoleState(role.first, role.second, resolved, context.packageName, candidates)
}

internal fun isHomeRoleAvailable(context: Context): Boolean =
    readHomeRoleState(context) != SystemAccessState.UNSUPPORTED

/** Media request includes Android 14 selected-photo permission, but full access does not require it. */
internal fun fullMediaPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.READ_MEDIA_AUDIO,
        android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO)
    else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)

internal fun safeStartIntentCandidates(context: Context, candidates: List<Intent>): Boolean {
    for (raw in candidates) {
        val intent = Intent(raw).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Android package visibility can hide resolvers even when startActivity is permitted.
        val started = runCatching {
            context.startActivity(intent)
            true
        }.getOrElse { error ->
            if (error is ActivityNotFoundException || error is SecurityException) false else false
        }
        if (started) return true
    }
    return false
}

/**
 * Mi Box, Mi Stick, Google TV, Fire TV ve telefonlarda "Bu işlemi gerçekleştirecek uygulama bulunamadı"
 * hatasını önlemek için alternatif sistem ekranlarını sırayla dener; hiçbiri açılmazsa Türkçe uyarı gösterir.
 */
internal fun openSystemSettingsSafe(
    context: Context,
    primaryAction: String,
    packageUri: Boolean = false,
    extraActions: List<String> = emptyList(),
    helpOnFailure: String = "Bu cihazda ilgili sistem ayar ekranı bulunamadı. Cihaz Ayarları menüsünden manuel olarak kontrol edin."
): Boolean {
    val pkgUri = Uri.parse("package:${context.packageName}")
    val candidates = mutableListOf<Intent>()
    if (packageUri) {
        candidates.add(Intent(primaryAction, pkgUri))
    }
    if (primaryAction == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
        candidates.add(Intent(primaryAction).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    candidates.add(Intent(primaryAction))
    extraActions.forEach { action ->
        if (packageUri) candidates.add(Intent(action, pkgUri))
        candidates.add(Intent(action))
    }
    candidates.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
    candidates.add(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS))
    candidates.add(Intent(Settings.ACTION_SETTINGS))

    val opened = safeStartIntentCandidates(context, candidates)
    if (!opened) {
        Toast.makeText(context, helpOnFailure, Toast.LENGTH_LONG).show()
    }
    return opened
}

internal fun statusLabelFor(state: SystemAccessState): String = state.label
