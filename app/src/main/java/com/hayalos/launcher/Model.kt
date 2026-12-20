package com.hayalos.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.widget.Toast
import android.text.format.Formatter
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class Kind(val label: String) { VIDEO("Sinema"), GAME("Oyun"), MUSIC("Müzik"), TOOLS("Araç") }

data class TvApp(val label: String, val pkg: String, val icon: ImageBitmap, val kind: Kind, val system: Boolean = false, val installed: Long = 0L)

data class Stats(
    val ramPct: Int = 0, val ramText: String = "…",
    val storagePct: Int = 0, val storageText: String = "…",
    val net: String = "…", val netOn: Boolean = false
)

/** Kalıcı kullanıcı ayarları. Her ayar gerçekten arayüzü etkiler. */
class Cfg(private val p: SharedPreferences, private val settings: HayalSettingsRepository? = null) {
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var persistedValues: Map<String, Any> = emptyMap()
    init { p.edit().remove("orbitCount").remove("curve").remove("iconSize").remove("sceneColors").remove("scene").apply() }
    private fun persist(key: String, value: Any, scopedKey: String? = null) {
        if (key == "theme" && value is Int) p.edit().putBoolean("signatureSkinCatalogV1", true).apply()
        when (value) {
            is Int -> p.edit().putInt(key, value).apply()
            is Boolean -> p.edit().putBoolean(key, value).apply()
            is String -> p.edit().putString(key, value).apply()
        }
        settings?.let { repository ->
            io.launch {
                try {
                    repository.setConfigValue(key, value, scopedKey)
                } catch (cancel: kotlinx.coroutines.CancellationException) {
                    throw cancel
                } catch (_: Exception) {
                    // SharedPreferences yerel kopyası kullanılmaya devam eder.
                }
            }
        }
    }

    fun restoreFromDataStore(values: Map<String, Any>) {
        persistedValues = values
        fun int(key: String, state: MutableIntState) { (values[key] as? Int)?.let { state.intValue = it } }
        fun bool(key: String, state: MutableState<Boolean>) { (values[key] as? Boolean)?.let { state.value = it } }
        int("palette", palette); int("bg", bg); int("sort", sort); (values["theme"] as? Int)?.let { theme.intValue = unifiedThemeIndex(it, p.getBoolean("signatureSkinCatalogV1", false)) }; int("city", city)
        int("glass", glass); int("focusGrow", focusGrow); int("interfaceScale", interfaceScale); int("motionSpeed", motionSpeed); int("feedRefreshMinutes", feedRefreshMinutes)
        int("appIconSize", appIconSize); int("appGridSize", appGridSize)
        bool("anim", anim); bool("boot", boot); bool("clock24", clock24)
        bool("showDate", showDate); bool("showStats", showStats); bool("favFirst", favFirst); bool("bigText", bigText)
        bool("appShowLabels", appShowLabels); bool("appShowFavoriteMarks", appShowFavoriteMarks)
        bool("appHideSystemApps", appHideSystemApps); bool("appShowNewBadge", appShowNewBadge)
        bool("appShowUsageCount", appShowUsageCount)
        bool("wClock", wClock); bool("wWeather", wWeather); bool("wPrayer", wPrayer); bool("wSystem", wSystem)
        bool("wMedia", wMedia); bool("wRecent", wRecent); bool("wFav", wFav); bool("wQuick", wQuick)
        bool("wDock", wDock); bool("wAnalog", wAnalog); bool("wCalendar", wCalendar); bool("wWorld", wWorld)
        bool("wNote", wNote); bool("wTimer", wTimer); bool("wNews", wNews); bool("wSports", wSports)
        bool("wExchange", wExchange); bool("wQuran", wQuran); bool("wContinue", wContinue); bool("wAppCards", wAppCards); bool("lite", lite)
        bool("module.lifestyle", moduleLifestyle); bool("module.prayer", modulePrayer)
        bool("module.news", moduleNews); bool("module.sports", moduleSports)
        bool("module.finance", moduleFinance); bool("module.media", moduleMedia)
        (values["note"] as? String)?.let { note.value = it }
        (values["brand_name"] as? String)?.let { brandName.value = it }
        (values["brand_mark"] as? String)?.let { brandMark.value = it }
        (values["brand_tagline"] as? String)?.let { brandTagline.value = it }
        
    }
    val palette = mutableIntStateOf(p.getInt("palette", 0))
    val bg = mutableIntStateOf(p.getInt("bg", 0))
    val sort = mutableIntStateOf(p.getInt("sort", 0))
    val anim = mutableStateOf(p.getBoolean("anim", true))
    val boot = mutableStateOf(p.getBoolean("boot", true))
    val clock24 = mutableStateOf(p.getBoolean("clock24", true))
    val showDate = mutableStateOf(p.getBoolean("showDate", true))
    val showStats = mutableStateOf(p.getBoolean("showStats", true))
    val favFirst = mutableStateOf(p.getBoolean("favFirst", true))
    val theme = mutableIntStateOf(unifiedThemeIndex(p.getInt("theme", 0), p.getBoolean("signatureSkinCatalogV1", false)))
    val city = mutableIntStateOf(p.getInt("city", 0))
    val glass = mutableIntStateOf(p.getInt("glass", 1))
    val focusGrow = mutableIntStateOf(p.getInt("focusGrow", 1))
    /** Tüm arayüzün DP ölçeği: kompakt, dengeli veya geniş. */
    val interfaceScale = mutableIntStateOf(p.getInt("interfaceScale", 1).coerceIn(0, 2))
    /** Canlı arka plan hareket hızı: yavaş, dengeli veya canlı. */
    val motionSpeed = mutableIntStateOf(p.getInt("motionSpeed", 1).coerceIn(0, 2))
    val feedRefreshMinutes = mutableIntStateOf(p.getInt("feedRefreshMinutes", 5).coerceIn(5, 60))
    val bigText = mutableStateOf(p.getBoolean("bigText", false))
    val appIconSize = mutableIntStateOf(p.getInt("appIconSize", 1).coerceIn(0, 3))
    val appGridSize = mutableIntStateOf(p.getInt("appGridSize", 1).coerceIn(0, 3))
    val appShowLabels = mutableStateOf(p.getBoolean("appShowLabels", true))
    val appShowFavoriteMarks = mutableStateOf(p.getBoolean("appShowFavoriteMarks", true))
    val appHideSystemApps = mutableStateOf(p.getBoolean("appHideSystemApps", false))
    val appShowNewBadge = mutableStateOf(p.getBoolean("appShowNewBadge", true))
    val appShowUsageCount = mutableStateOf(p.getBoolean("appShowUsageCount", false))
    val wClock = mutableStateOf(p.getBoolean("wClock", true))
    val wWeather = mutableStateOf(p.getBoolean("wWeather", true))
    val wPrayer = mutableStateOf(p.getBoolean("wPrayer", true))
    val wSystem = mutableStateOf(p.getBoolean("wSystem", true))
    val wMedia = mutableStateOf(p.getBoolean("wMedia", true))
    val wRecent = mutableStateOf(p.getBoolean("wRecent", true))
    val wFav = mutableStateOf(p.getBoolean("wFav", true))
    val wQuick = mutableStateOf(p.getBoolean("wQuick", true))
    val wDock = mutableStateOf(p.getBoolean("wDock", true))
    val wAnalog = mutableStateOf(p.getBoolean("wAnalog", true))
    val wCalendar = mutableStateOf(p.getBoolean("wCalendar", true))
    val wWorld = mutableStateOf(p.getBoolean("wWorld", true))
    val wNote = mutableStateOf(p.getBoolean("wNote", true))
    val wTimer = mutableStateOf(p.getBoolean("wTimer", true))
    val wNews = mutableStateOf(p.getBoolean("wNews", true))
    val wSports = mutableStateOf(p.getBoolean("wSports", true))
    val wExchange = mutableStateOf(p.getBoolean("wExchange", true))
    val wQuran = mutableStateOf(p.getBoolean("wQuran", true))
    val wContinue = mutableStateOf(p.getBoolean("wContinue", true))
    val wAppCards = mutableStateOf(p.getBoolean("wAppCards", true))
    val note = mutableStateOf(p.getString("note", "") ?: "")
    val brandName = mutableStateOf(p.getString("brand_name", "HAYALOS") ?: "HAYALOS")
    val brandMark = mutableStateOf(p.getString("brand_mark", "H") ?: "H")
    val brandTagline = mutableStateOf(p.getString("brand_tagline", "BEYOND THE SCREEN") ?: "BEYOND THE SCREEN")
    /** İsteğe bağlı özellik grupları. Varsayılanlar mevcut kullanıcı deneyimini korur. */
    val moduleLifestyle = mutableStateOf(p.getBoolean("module.lifestyle", true))
    val modulePrayer = mutableStateOf(p.getBoolean("module.prayer", true))
    val moduleNews = mutableStateOf(p.getBoolean("module.news", true))
    val moduleSports = mutableStateOf(p.getBoolean("module.sports", true))
    val moduleFinance = mutableStateOf(p.getBoolean("module.finance", true))
    val moduleMedia = mutableStateOf(p.getBoolean("module.media", true))
    /** Performans tasarrufu: arka plan sorgularını seyreltir. */
    val lite = mutableStateOf(p.getBoolean("lite", false))

    fun saveNote(t: String) { note.value = t; persist("note", t) }
    fun saveBrandName(value: String) { val v = value.take(24); brandName.value = v; persist("brand_name", v) }
    fun saveBrandMark(value: String) { val v = value.take(3); brandMark.value = v; persist("brand_mark", v) }
    fun saveBrandTagline(value: String) { val v = value.take(40); brandTagline.value = v; persist("brand_tagline", v) }
    private fun widgetStates() = listOf(
        "wClock" to wClock, "wWeather" to wWeather, "wPrayer" to wPrayer, "wSystem" to wSystem,
        "wMedia" to wMedia, "wRecent" to wRecent, "wFav" to wFav, "wQuick" to wQuick,
        "wDock" to wDock, "wAnalog" to wAnalog, "wCalendar" to wCalendar, "wWorld" to wWorld,
        "wNote" to wNote, "wTimer" to wTimer, "wNews" to wNews, "wSports" to wSports, "wExchange" to wExchange, "wQuran" to wQuran, "wContinue" to wContinue, "wAppCards" to wAppCards
    )

    fun setInt(key: String, s: MutableIntState, v: Int) {
        val safeValue = if (key == "theme") v.coerceIn(0, Themes.lastIndex) else v
        s.intValue = safeValue
        persist(key, safeValue)
    }
    fun setBool(key: String, s: MutableState<Boolean>, v: Boolean) {
        s.value = v
        persist(key, v)
    }

    /** Tema bağımsız uygulama merkezi tercihleri. */
    fun setGlobalBool(key: String, s: MutableState<Boolean>, value: Boolean) {
        s.value = value
        persist(key, value)
    }

    /** Modül anahtarları tema düzeninden bağımsız, tek bir global tercihtir. */
    fun setModuleEnabled(key: String, s: MutableState<Boolean>, enabled: Boolean) {
        s.value = enabled
        persist("module.$key", enabled)
    }

    fun setWidgetEnabled(key: String, enabled: Boolean) {
        if (enabled) {
            when (key) {
                "clock", "weather", "calendar", "world", "notes", "timer", "analog" ->
                    if (!moduleLifestyle.value) setModuleEnabled("lifestyle", moduleLifestyle, true)
                "prayer", "quran" ->
                    if (!modulePrayer.value) setModuleEnabled("prayer", modulePrayer, true)
                "news" -> if (!moduleNews.value) setModuleEnabled("news", moduleNews, true)
                "sports" -> if (!moduleSports.value) setModuleEnabled("sports", moduleSports, true)
                "exchange" -> if (!moduleFinance.value) setModuleEnabled("finance", moduleFinance, true)
                "media", "continue" ->
                    if (!moduleMedia.value) setModuleEnabled("media", moduleMedia, true)
            }
        }
        when (key) {
            "clock" -> setBool("wClock", wClock, enabled)
            "weather" -> setBool("wWeather", wWeather, enabled)
            "prayer" -> setBool("wPrayer", wPrayer, enabled)
            "quran" -> setBool("wQuran", wQuran, enabled)
            "system" -> setBool("wSystem", wSystem, enabled)
            "media" -> setBool("wMedia", wMedia, enabled)
            "continue" -> setBool("wContinue", wContinue, enabled)
            "recent" -> setBool("wRecent", wRecent, enabled)
            "favorites" -> setBool("wFav", wFav, enabled)
            "quick" -> setBool("wQuick", wQuick, enabled)
            "analog" -> setBool("wAnalog", wAnalog, enabled)
            "calendar" -> setBool("wCalendar", wCalendar, enabled)
            "world" -> setBool("wWorld", wWorld, enabled)
            "notes" -> setBool("wNote", wNote, enabled)
            "timer" -> setBool("wTimer", wTimer, enabled)
            "news" -> setBool("wNews", wNews, enabled)
            "sports" -> setBool("wSports", wSports, enabled)
            "exchange" -> setBool("wExchange", wExchange, enabled)
            "appcards" -> setBool("wAppCards", wAppCards, enabled)
        }
    }

    private fun themeIdx(id: String) = Themes.indexOfFirst { it.id == id }.coerceAtLeast(0)

    /** Akıllı sahne: tema, animasyon ve widget görünürlüğünü birlikte ayarlar. */
    fun applyPreset(id: String) {
        val all = listOf("wClock" to wClock, "wWeather" to wWeather, "wPrayer" to wPrayer, "wSystem" to wSystem, "wMedia" to wMedia,
            "wRecent" to wRecent, "wFav" to wFav, "wQuick" to wQuick, "wDock" to wDock, "wAnalog" to wAnalog,
            "wCalendar" to wCalendar, "wWorld" to wWorld, "wNote" to wNote, "wTimer" to wTimer, "wQuran" to wQuran,
            "wContinue" to wContinue, "wNews" to wNews, "wSports" to wSports, "wExchange" to wExchange)
        all.forEach { (k, s) -> setBool(k, s, true) }
        fun hide(vararg keys: String) { all.filter { it.first in keys }.forEach { (k, s) -> setBool(k, s, false) } }
        when (id) {
            "cinema" -> { setInt("theme", theme, themeIdx("midnight")); setInt("glass", glass, 0); setBool("anim", anim, true); hide("wSystem", "wQuick", "wPrayer", "wNote", "wTimer", "wWorld") }
            "game" -> { setInt("theme", theme, themeIdx("horizon")); setInt("focusGrow", focusGrow, 2); setBool("anim", anim, true); hide("wPrayer", "wNote", "wCalendar", "wWorld") }
            "night" -> { setInt("theme", theme, themeIdx("midnight")); setBool("anim", anim, false); setInt("glass", glass, 1) }
            "minimal" -> { setInt("theme", theme, themeIdx("aurora")); hide("wSystem", "wQuick", "wMedia", "wRecent", "wNote", "wTimer", "wCalendar", "wWorld", "wAnalog") }
            "saver" -> { setBool("anim", anim, false); setBool("boot", boot, false); setInt("glass", glass, 0); setInt("focusGrow", focusGrow, 0) }
            "work" -> {
                setInt("theme", theme, themeIdx("aurora"))
                setBool("wClock", wClock, true)
                setBool("wCalendar", wCalendar, true)
                setBool("wFav", wFav, true)
                setBool("wQuick", wQuick, true)
                setBool("wNote", wNote, true)
                setBool("wTimer", wTimer, true)
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, false)
                hide("wPrayer", "wQuran", "wNews", "wSports", "wExchange", "wMedia", "wContinue", "wWorld")
                setBool("anim", anim, true)
                setInt("focusGrow", focusGrow, 1)
            }
            "family" -> {
                setInt("theme", theme, themeIdx("aurora"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, true)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, true)
                hide("wNews", "wSports", "wExchange", "wSystem", "wQuick", "wNote", "wTimer", "wWorld")
                setBool("wPrayer", wPrayer, true)
                setBool("wQuran", wQuran, true)
                setBool("wCalendar", wCalendar, true)
                setBool("wWeather", wWeather, true)
            }
            "news" -> {
                setInt("theme", theme, themeIdx("horizon"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, true)
                setModuleEnabled("sports", moduleSports, true)
                setModuleEnabled("finance", moduleFinance, true)
                setModuleEnabled("media", moduleMedia, false)
                hide("wPrayer", "wQuran", "wMedia", "wContinue", "wNote", "wTimer", "wWorld", "wRecent")
                setBool("wNews", wNews, true)
                setBool("wSports", wSports, true)
                setBool("wExchange", wExchange, true)
            }
            "sports" -> {
                setInt("theme", theme, themeIdx("horizon"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, true)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, true)
                hide("wPrayer", "wQuran", "wNews", "wExchange", "wNote", "wTimer", "wWorld")
                setBool("wSports", wSports, true)
                setBool("wMedia", wMedia, true)
                setBool("wContinue", wContinue, true)
            }
            "music" -> {
                setInt("theme", theme, themeIdx("midnight"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, true)
                hide("wPrayer", "wQuran", "wNews", "wSports", "wExchange", "wSystem", "wNote", "wTimer", "wWorld")
                setBool("wMedia", wMedia, true)
                setBool("wContinue", wContinue, true)
                setBool("wFav", wFav, true)
            }
            "travel" -> {
                setInt("theme", theme, themeIdx("aurora"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, false)
                hide("wPrayer", "wQuran", "wNews", "wSports", "wExchange", "wSystem", "wMedia", "wContinue", "wNote", "wTimer")
                setBool("wWeather", wWeather, true)
                setBool("wWorld", wWorld, true)
                setBool("wCalendar", wCalendar, true)
            }
            "focus" -> {
                setInt("theme", theme, themeIdx("midnight"))
                setBool("anim", anim, false)
                setBool("boot", boot, false)
                setInt("glass", glass, 0)
                setInt("focusGrow", focusGrow, 0)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, false)
                hide("wWeather", "wPrayer", "wQuran", "wSystem", "wQuick", "wMedia", "wContinue", "wNews", "wSports", "wExchange", "wRecent", "wNote", "wTimer", "wWorld", "wAnalog")
            }
            "reading" -> {
                setInt("theme", theme, themeIdx("midnight"))
                setModuleEnabled("lifestyle", moduleLifestyle, true)
                setModuleEnabled("prayer", modulePrayer, true)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, false)
                hide("wNews", "wSports", "wExchange", "wSystem", "wQuick", "wMedia", "wContinue", "wRecent", "wTimer", "wWorld")
                setBool("wPrayer", wPrayer, true)
                setBool("wQuran", wQuran, true)
                setBool("wNote", wNote, true)
                setBool("wCalendar", wCalendar, true)
            }
            "presentation" -> {
                setInt("theme", theme, themeIdx("midnight"))
                setBool("bigText", bigText, true)
                setBool("anim", anim, true)
                setInt("glass", glass, 2)
                setModuleEnabled("prayer", modulePrayer, false)
                setModuleEnabled("news", moduleNews, false)
                setModuleEnabled("sports", moduleSports, false)
                setModuleEnabled("finance", moduleFinance, false)
                setModuleEnabled("media", moduleMedia, false)
                hide("wPrayer", "wQuran", "wSystem", "wMedia", "wContinue", "wNews", "wSports", "wExchange", "wRecent", "wNote", "wTimer", "wWorld")
                setBool("wClock", wClock, true)
                setBool("wWeather", wWeather, true)
                setBool("wFav", wFav, true)
            }
            else -> { setInt("theme", theme, 0); setBool("anim", anim, true); setBool("boot", boot, true); setInt("glass", glass, 1); setInt("focusGrow", focusGrow, 1) }
        }
    }

    /** Performance Lab: yalnızca performansla ilgili ayarlar değişir; tema ve widget'lar korunur. */
    fun perfSaver() {
        setBool("anim", anim, false); setBool("boot", boot, false); setBool("lite", lite, true)
        setInt("glass", glass, 0); setInt("focusGrow", focusGrow, 0)
    }

    fun perfNormal() {
        setBool("anim", anim, true); setBool("boot", boot, true); setBool("lite", lite, false)
        setInt("glass", glass, 1); setInt("focusGrow", focusGrow, 1)
    }

    fun cycle(key: String, s: MutableIntState, n: Int) {
        s.intValue = (s.intValue + 1) % n
        persist(key, s.intValue)
    }

    fun flip(key: String, s: MutableState<Boolean>) {
        setBool(key, s, !s.value)
    }

    fun reset() {
        p.edit().clear().apply()
        settings?.let { repository -> io.launch { repository.resetConfig() } }
        persistedValues = emptyMap()
        palette.intValue = 0; bg.intValue = 0; sort.intValue = 0
        anim.value = true; boot.value = true; clock24.value = true
        showDate.value = true; showStats.value = true; favFirst.value = true
        theme.intValue = 0; city.intValue = 0; glass.intValue = 1; focusGrow.intValue = 1; interfaceScale.intValue = 1; motionSpeed.intValue = 1; feedRefreshMinutes.intValue = 5; bigText.value = false
        appIconSize.intValue = 1; appGridSize.intValue = 1; appShowLabels.value = true; appShowFavoriteMarks.value = true
        appHideSystemApps.value = false; appShowNewBadge.value = true; appShowUsageCount.value = false
        wClock.value = true; wWeather.value = true; wPrayer.value = true; wSystem.value = true
        wMedia.value = true; wRecent.value = true; wFav.value = true; wQuick.value = true; wDock.value = true
        wAnalog.value = true; wCalendar.value = true; wWorld.value = true; wNote.value = true; wTimer.value = true; wNews.value = true; wSports.value = true; wExchange.value = true; wQuran.value = true; wContinue.value = true; wAppCards.value = true
        moduleLifestyle.value = true; modulePrayer.value = true; moduleNews.value = true
        moduleSports.value = true; moduleFinance.value = true; moduleMedia.value = true
        note.value = ""; brandName.value = "HAYALOS"; brandMark.value = "H"; brandTagline.value = "BEYOND THE SCREEN"; lite.value = false
    }
}

/** Favoriler, gizli uygulamalar ve kullanım sayaçları. */
class Store(private val p: SharedPreferences, context: Context) {
    private val db = HayalDatabase.get(context).appUsage()
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    var guestMode by mutableStateOf(
        context.getSharedPreferences("hayalos_advanced", Context.MODE_PRIVATE)
            .getString("profile", "MAIN") == "GUEST"
    )
        private set
    fun updateGuestMode(enabled: Boolean) { guestMode = enabled }

    var favorites by mutableStateOf(p.getStringSet("fav", emptySet())?.toSet() ?: emptySet())
        private set
    var hidden by mutableStateOf(p.getStringSet("hidden", emptySet())?.toSet() ?: emptySet())
        private set
    val appGroups = mutableStateMapOf<String, String>().apply {
        p.all.forEach { (key, value) -> if (key.startsWith("app_group.") && value is String && value.isNotBlank()) put(key.removePrefix("app_group."), value) }
    }
    val appFolders = mutableStateMapOf<String, String>().apply {
        p.all.forEach { (key, value) -> if (key.startsWith("app_folder.") && value is String && value.isNotBlank()) put(key.removePrefix("app_folder."), value) }
    }
    var appFolderNames by mutableStateOf(p.getStringSet("app_folder_names", emptySet())?.toSet() ?: emptySet())
    val counts = mutableStateMapOf<String, Int>()
    val last = mutableStateMapOf<String, Long>()
    val names = mutableStateMapOf<String, String>()
    var dock by mutableStateOf(p.getString("dock", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        private set
    var appWidgets by mutableStateOf(p.getStringSet("app_widgets", emptySet())?.toSet() ?: emptySet())
        private set

    private fun snapshotRows(): List<AppUsageEntity> {
        val packages = (counts.keys + last.keys + names.keys + favorites + hidden + dock).toSet()
        return packages.map { pkg ->
            AppUsageEntity(pkg, counts[pkg] ?: 0, last[pkg] ?: 0L, names[pkg] ?: "",
                pkg in favorites, pkg in hidden, dock.indexOf(pkg))
        }
    }

    private fun persistRoom() {
        val rows = snapshotRows()
        io.launch {
            try {
                if (rows.isEmpty()) db.clear() else db.upsertAll(rows)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Yerel tercih dosyası ana kaynak olarak kalır; Room yazma hatası süreci düşürmez.
            }
        }
    }

    private fun restoreLegacyPreferences(values: Map<String, Any>): Boolean {
        val editor = p.edit()
        values.forEach { (key, value) ->
            if (!p.contains(key)) when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        if (!editor.commit()) return false
        favorites = p.getStringSet("fav", emptySet())?.toSet() ?: emptySet()
        hidden = p.getStringSet("hidden", emptySet())?.toSet() ?: emptySet()
        dock = p.getString("dock", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        appWidgets = p.getStringSet("app_widgets", emptySet())?.toSet() ?: emptySet()
        appFolders.clear()
        p.all.forEach { (key, value) ->
            if (key.startsWith("app_folder.") && value is String && value.isNotBlank()) appFolders[key.removePrefix("app_folder.")] = value
        }
        counts.clear(); last.clear(); names.clear()
        p.all.forEach { (key, value) ->
            if (key.startsWith("cnt.") && value is Int) counts[key.removePrefix("cnt.")] = value
            if (key.startsWith("last.") && value is Long) last[key.removePrefix("last.")] = value
            if (key.startsWith("name.") && value is String) names[key.removePrefix("name.")] = value
        }
        return true
    }

    init {
        p.all.forEach { (k, v) ->
            if (k.startsWith("cnt.") && v is Int) counts[k.removePrefix("cnt.")] = v
            if (k.startsWith("last.") && v is Long) last[k.removePrefix("last.")] = v
            if (k.startsWith("name.") && v is String) names[k.removePrefix("name.")] = v
        }
        io.launch {
            try {
            val repository = HayalSettingsRepository(context)
            val legacyKeys = repository.configValues().first().filterKeys { key ->
                key in setOf("fav", "hidden", "dock", "app_widgets") ||
                    key.startsWith("cnt.") || key.startsWith("last.") || key.startsWith("name.") ||
                    key.startsWith("app_folder.")
            }
            if (legacyKeys.isNotEmpty() && withContext(Dispatchers.Main.immediate) { restoreLegacyPreferences(legacyKeys) }) {
                repository.removeConfigValues(legacyKeys.keys)
            }
            val rows = db.all()
            if (rows.isEmpty()) {
                val legacy = withContext(Dispatchers.Main.immediate) { snapshotRows() }
                if (legacy.isNotEmpty()) db.upsertAll(legacy)
            } else {
                withContext(Dispatchers.Main.immediate) {
                    favorites = rows.filter { it.favorite }.map { it.packageName }.toSet()
                    hidden = rows.filter { it.hidden }.map { it.packageName }.toSet()
                    counts.clear(); rows.filter { it.launchCount > 0 }.forEach { counts[it.packageName] = it.launchCount }
                    last.clear(); rows.filter { it.lastLaunched > 0 }.forEach { last[it.packageName] = it.lastLaunched }
                    names.clear(); rows.filter { it.customName.isNotBlank() }.forEach { names[it.packageName] = it.customName }
                    dock = rows.filter { it.dockPosition >= 0 }.sortedBy { it.dockPosition }.map { it.packageName }
                }
            }
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                // Room veya DataStore açılamazsa SharedPreferences'tan okunan yerel veriler korunur.
            }
        }
    }

    fun toggleAppWidget(pkg: String) {
        appWidgets = if (pkg in appWidgets) appWidgets - pkg else appWidgets + pkg
        p.edit().putStringSet("app_widgets", appWidgets.toSet()).apply()
    }

    fun toggleDock(pkg: String) {
        dock = if (pkg in dock) dock - pkg else dock + pkg
        p.edit().putString("dock", dock.joinToString(",")).apply()
        persistRoom()
    }

    fun moveDock(pkg: String, delta: Int) {
        val i = dock.indexOf(pkg); val j = i + delta
        if (i < 0 || j < 0 || j >= dock.size) return
        val m = dock.toMutableList(); m[i] = m[j].also { m[j] = m[i] }
        dock = m
        p.edit().putString("dock", dock.joinToString(",")).apply()
        persistRoom()
    }

    fun clearDock() { dock = emptyList(); p.edit().putString("dock", "").apply(); persistRoom() }

    fun rename(pkg: String, name: String) {
        if (name.isBlank()) { names.remove(pkg); p.edit().remove("name.$pkg").apply() }
        else { names[pkg] = name.trim(); p.edit().putString("name.$pkg", name.trim()).apply() }
        persistRoom()
    }

    fun assignAppGroup(pkg: String, group: String) {
        val normalized = group.trim().take(28)
        if (normalized.isBlank()) { appGroups.remove(pkg); p.edit().remove("app_group.$pkg").apply() }
        else { appGroups[pkg] = normalized; p.edit().putString("app_group.$pkg", normalized).apply() }
    }

    fun renameAppGroup(oldName: String, newName: String) {
        val old = oldName.trim()
        val normalized = newName.trim().take(28)
        if (old.isBlank() || normalized.isBlank()) return
        appGroups.filterValues { it == old }.keys.toList().forEach { pkg ->
            appGroups[pkg] = normalized
            p.edit().putString("app_group.$pkg", normalized).apply()
        }
    }

    fun createAppFolder(name: String): Boolean {
        val normalized = name.trim().take(32)
        if (normalized.isBlank() || appFolderNames.any { it.equals(normalized, true) }) return false
        appFolderNames = appFolderNames + normalized
        p.edit().putStringSet("app_folder_names", appFolderNames).apply()
        return true
    }

    fun assignAppFolder(pkg: String, folder: String) {
        val normalized = folder.trim().take(32)
        if (normalized.isBlank()) {
            appFolders.remove(pkg)
            p.edit().remove("app_folder.$pkg").apply()
        } else {
            appFolders[pkg] = normalized
            appFolderNames = appFolderNames + normalized
            p.edit().putString("app_folder.$pkg", normalized).putStringSet("app_folder_names", appFolderNames).apply()
        }
    }

    fun renameAppFolder(oldName: String, newName: String) {
        val old = oldName.trim()
        val normalized = newName.trim().take(32)
        if (old.isBlank() || normalized.isBlank()) return
        appFolders.filterValues { it == old }.keys.toList().forEach { pkg ->
            appFolders[pkg] = normalized
            p.edit().putString("app_folder.$pkg", normalized).apply()
        }
        appFolderNames = (appFolderNames - old) + normalized
        p.edit().putStringSet("app_folder_names", appFolderNames).apply()
    }

    fun removeAppFolder(folderName: String) {
        val folder = folderName.trim()
        if (folder.isBlank()) return
        appFolders.filterValues { it == folder }.keys.toList().forEach { pkg ->
            appFolders.remove(pkg)
            p.edit().remove("app_folder.$pkg").apply()
        }
        appFolderNames = appFolderNames - folder
        p.edit().putStringSet("app_folder_names", appFolderNames).apply()
    }

    fun toggleFav(pkg: String) {
        favorites = if (pkg in favorites) favorites - pkg else favorites + pkg
        p.edit().putStringSet("fav", favorites.toSet()).apply()
        persistRoom()
    }

    fun toggleHidden(pkg: String) {
        hidden = if (pkg in hidden) hidden - pkg else hidden + pkg
        p.edit().putStringSet("hidden", hidden.toSet()).apply()
        persistRoom()
    }

    fun recordLaunch(pkg: String) {
        // Misafir profilinde uygulama kullanım geçmişi hiçbir depoya yazılmaz.
        if (guestMode) return
        val count = (counts[pkg] ?: 0) + 1
        val now = System.currentTimeMillis()
        counts[pkg] = count; last[pkg] = now
        p.edit().putInt("cnt.$pkg", count).putLong("last.$pkg", now).apply()
        persistRoom()
    }

    fun clearAppUsage(pkg: String) {
        counts.remove(pkg)
        last.remove(pkg)
        p.edit().remove("cnt.$pkg").remove("last.$pkg").apply()
        persistRoom()
    }

    fun clearUsage() {
        val e = p.edit()
        counts.keys.forEach { e.remove("cnt.$it") }
        last.keys.forEach { e.remove("last.$it") }
        e.apply()
        counts.clear(); last.clear()
        persistRoom()
    }

    fun resetAll() {
        favorites = emptySet(); hidden = emptySet(); dock = emptyList(); appWidgets = emptySet()
        counts.clear(); last.clear(); names.clear()
        appGroups.clear(); appFolders.clear(); appFolderNames = emptySet()
        p.edit().clear().apply()
        persistRoom()
    }

    fun clearFavorites() {
        favorites = emptySet()
        p.edit().putStringSet("fav", emptySet()).apply()
        persistRoom()
    }
}

private val videoKeys = listOf("netflix", "youtube", "disney", "primevideo", "amazonvideo", "avod", "hbo", "max", "twitch", "plex", "kodi", "exxen", "blutv", "gain", "tabii", "puhu", "tod", "mubi", "mxtech", "vlc", "video", "iptv", "hulu", "atve", "paramount", "crunchyroll", "trt", "player", "cast", "stremio", "streamio", "nuvio", "tivimate", "tv mate", "inat", "cloudstream", "cloud stream", "claudstream", "smarttube", "ottplayer", "ssiptv", "smartiptv", "iboplayer")
private val musicKeys = listOf("spotify", "music", "deezer", "tidal", "soundcloud", "radio", "podcast", "audio", "fizy", "karaoke")
private val gameKeys = listOf("game", "steam", "nvidia", "stadia", "xbox", "playstation", "roblox", "supercell", "minecraft", "emulator", "retro")

fun kindOf(ai: ApplicationInfo, appLabel: String = ""): Kind {
    when (ai.category) {
        ApplicationInfo.CATEGORY_GAME -> return Kind.GAME
        ApplicationInfo.CATEGORY_AUDIO -> return Kind.MUSIC
        ApplicationInfo.CATEGORY_VIDEO -> return Kind.VIDEO
    }
    val identity = (ai.packageName + " " + appLabel).lowercase(Locale.ROOT)
    val compactIdentity = identity.filter { it.isLetterOrDigit() }
    fun matches(keys: List<String>): Boolean = keys.any { key ->
        identity.contains(key) || compactIdentity.contains(key.filter { it.isLetterOrDigit() })
    }
    return when {
        matches(gameKeys) -> Kind.GAME
        // YouTube Music must remain MUSIC instead of matching the YouTube video keyword.
        matches(musicKeys) -> Kind.MUSIC
        matches(videoKeys) -> Kind.VIDEO
        else -> Kind.TOOLS
    }
}

private val knownMediaPackageNames = listOf(
    "com.netflix.ninja",
    "com.netflix.mediaclient",
    "com.google.android.youtube.tv",
    "com.google.android.youtube",
    "com.google.android.apps.youtube.music",
    "com.amazon.amazonvideo.livingroom",
    "com.amazon.avod.thirdpartyclient",
    "com.disney.disneyplus",
    "com.hulu.livingroomplus",
    "com.hulu.plus",
    "com.exxen.android",
    "com.stremio.one",
    "com.nuvio.tv",
    "com.nuvio.app",
    "com.lagradost.cloudstream3",
    "ar.tvplayer.tv",
    "com.bp.box",
    "com.wbd.stream",
    "com.cbs.ott",
    "com.peacocktv.peacockandroid",
    "com.apple.atve.androidtv.appletv",
    "com.crunchyroll.crunchyroid",
    "com.plexapp.android",
    "com.spotify.tv.android",
    "tv.twitch.android.app",
    "com.tubitv",
    "tv.pluto.android"
)

/** Apps with known package IDs are checked explicitly because Android 11+ filters package queries. */
@Suppress("DEPRECATION")
private fun discoverKnownMediaApps(ctx: Context, alreadyLoaded: Set<String>): List<TvApp> {
    val pm = ctx.packageManager
    return knownMediaPackageNames.mapNotNull { pkg ->
        if (pkg in alreadyLoaded) return@mapNotNull null
        try {
            val ai = pm.getApplicationInfo(pkg, 0)
            val launchIntent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
            if (launchIntent == null) return@mapNotNull null
            val label = pm.getApplicationLabel(ai).toString()
            TvApp(
                label,
                pkg,
                pm.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap(),
                kindOf(ai, label),
                (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                try { pm.getPackageInfo(pkg, 0).firstInstallTime } catch (_: Exception) { 0L }
            ).also { AppCache.put(it) }
        } catch (_: Exception) {
            null
        }
    }
}

/** Uygulama kartı önbelleği: paket olayında tüm ikonlar yeniden çözülmez. */
object AppCache {
    private val map = ConcurrentHashMap<String, TvApp>()
    fun get(pkg: String): TvApp? = map[pkg]
    fun put(a: TvApp) { map[a.pkg] = a }
    fun remove(pkg: String) { map.remove(pkg) }
    fun clear() = map.clear()
    fun size(): Int = map.size
}

/**
 * Uygulamaları arka planda yükler. progressive=true iken her 24 uygulamada bir kısmi liste yayar,
 * böylece ana ekran tüm ikonlar çözülmeden görünür.
 */
@Suppress("DEPRECATION")
fun loadAppsFlow(ctx: Context, progressive: Boolean): Flow<List<TvApp>> = flow {
    // Önce boş kabuk yayınlanır; launcher ilk kareyi paket/ikon taramasını beklemeden çizer.
    if (progressive) emit(emptyList())
    val pm = ctx.packageManager
    val resolved = try {
        val tv = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)
        val main = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        (tv + main).filter { it.activityInfo.packageName != ctx.packageName }.distinctBy { it.activityInfo.packageName }
    } catch (_: Exception) { emptyList() }
    val out = ArrayList<TvApp>(resolved.size)
    // Load explicitly-known TV/video providers first so their row is visible immediately.
    out.addAll(discoverKnownMediaApps(ctx, emptySet()))
    if (progressive && out.isNotEmpty()) emit(out.toList())
    val priorityPackages = out.mapTo(HashSet()) { it.pkg }
    for ((i, ri) in resolved.withIndex()) {
        val pkg = ri.activityInfo.packageName
        if (pkg in priorityPackages) continue
        val app = AppCache.get(pkg) ?: try {
            val label = ri.loadLabel(pm).toString()
            TvApp(
                label, pkg,
                ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap(),
                kindOf(ri.activityInfo.applicationInfo, label),
                (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                try { pm.getPackageInfo(pkg, 0).firstInstallTime } catch (_: Exception) { 0L }
            ).also { AppCache.put(it) }
        } catch (_: Exception) { null }
        if (app != null) out.add(app)
        // İlk görünen uygulamaları erken gönder; kalan ikonları daha küçük
        // gruplar halinde arka planda tamamla.
        val loaded = i + 1
        if (progressive && (loaded == 8 || (loaded > 8 && loaded % 16 == 0)) && loaded < resolved.size) {
            emit(out.toList())
        }
    }
    val loadedPackages = out.mapTo(HashSet()) { it.pkg }
    out.addAll(discoverKnownMediaApps(ctx, loadedPackages))
    emit(out.toList())
}.flowOn(Dispatchers.IO)

@Suppress("DEPRECATION")
fun loadApps(ctx: Context): List<TvApp> {
    return try {
        val pm = ctx.packageManager
        val tv = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)
        val main = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        (tv + main)
            .filter { it.activityInfo.packageName != ctx.packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { ri ->
                try {
                    val label = ri.loadLabel(pm).toString()
                    TvApp(
                        label,
                        ri.activityInfo.packageName,
                        ri.loadIcon(pm).toBitmap(128, 128).asImageBitmap(),
                        kindOf(ri.activityInfo.applicationInfo, label),
                        (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        try { pm.getPackageInfo(ri.activityInfo.packageName, 0).firstInstallTime } catch (_: Exception) { 0L }
                    )
                } catch (_: Exception) { null }
            }.let { loaded ->
                loaded + discoverKnownMediaApps(ctx, loaded.mapTo(HashSet()) { it.pkg })
            }
    } catch (_: Exception) { emptyList() }
}

fun readStats(ctx: Context): Stats {
    return try {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val ramUsed = mi.totalMem - mi.availMem
        val ramPct = if (mi.totalMem > 0) (ramUsed * 100 / mi.totalMem).toInt() else 0
        val sf = StatFs(Environment.getDataDirectory().path)
        val total = sf.totalBytes; val free = sf.availableBytes
        val stPct = if (total > 0) ((total - free) * 100 / total).toInt() else 0
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val net = when {
            caps == null -> "Çevrimdışı"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi‑Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil"
            else -> "Bağlı"
        }
        Stats(
            ramPct, Formatter.formatFileSize(ctx, ramUsed) + " / " + Formatter.formatFileSize(ctx, mi.totalMem),
            stPct, Formatter.formatFileSize(ctx, free) + " boş",
            net, caps != null
        )
    } catch (_: Exception) { Stats() }
}

fun launchPkg(ctx: Context, pkg: String): Boolean {
    return try {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        if (i != null) { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } else false
    } catch (_: Exception) { false }
}

fun openSys(ctx: Context, action: String) {
    try { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) {
        try { ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }
}

fun appInfo(ctx: Context, pkg: String) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

fun uninstall(ctx: Context, pkg: String) {
    try {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(ctx, "Uygulama kaldırma ekranı açılamadı. Uygulama bilgileri açılıyor.", Toast.LENGTH_LONG).show()
        appInfo(ctx, pkg)
    }
}

fun deviceName(): String = (Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL).trim()
