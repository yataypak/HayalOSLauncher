package com.hayalos.launcher

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class PrayerDay(val day: Calendar, val times: List<PrayerTime>)

private val prayerMonthCache = ConcurrentHashMap<String, List<PrayerDay>>()

fun fetchDiyanetPrayerMonth(city: City, month: Int, year: Int): List<PrayerDay> {
    val cacheKey = "${city.lat},${city.lon}:$year-$month"
    prayerMonthCache[cacheKey]?.let { return it }
    val url = "https://api.aladhan.com/v1/calendar/$year/$month?latitude=${city.lat}&longitude=${city.lon}&method=13&school=1"
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 12000; connection.readTimeout = 16000
    return try {
        val status = connection.responseCode
        if (status !in 200..299) throw java.io.IOException("Namaz vakitleri sunucusu HTTP $status")
        val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        if (root.optString("code") != "200") throw java.io.IOException(root.optString("status", "Namaz vakitleri alınamadı"))
        val data = root.getJSONArray("data")
        val dateParser = java.text.SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }
        val result = (0 until data.length()).mapNotNull { i ->
            val item = data.getJSONObject(i)
            val dateText = item.getJSONObject("date").getJSONObject("gregorian").getString("date")
            val date = dateParser.parse(dateText) ?: return@mapNotNull null
            val day = Calendar.getInstance().apply { time = date; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
            val timings = item.getJSONObject("timings")
            val names = listOf("Fajr" to "İmsak", "Sunrise" to "Güneş", "Dhuhr" to "Öğle", "Asr" to "İkindi", "Maghrib" to "Akşam", "Isha" to "Yatsı")
            val values = names.mapNotNull { (apiName, localName) ->
                val clock = timings.optString(apiName).substringBefore(" ").trim()
                val parts = clock.split(":")
                if (parts.size < 2) null else {
                    val hour = parts[0].toIntOrNull() ?: return@mapNotNull null
                    val minute = parts[1].toIntOrNull() ?: return@mapNotNull null
                    if (hour !in 0..23 || minute !in 0..59) return@mapNotNull null
                    val time = (day.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute) }
                    PrayerTime(localName, time.timeInMillis)
                }
            }
            if (values.size == 6) PrayerDay(day, values) else null
        }
        if (result.isNotEmpty()) prayerMonthCache[cacheKey] = result
        result
    } finally { connection.disconnect() }
}

object PrayerPrefs {
    private var observedCity by mutableIntStateOf(-1)
    private const val PREFS = "hayalos_prayer"
    private const val CITY = "city"
    private const val MODE = "mode"
    private const val ENABLED = "adhan_enabled"
    private const val AUDIO = "adhan_audio"
    val adhanOptions = listOf(
        "Türkiye • Geleneksel ezan" to "Adhan_Turkey_1_(أذان_تركيا).mp3",
        "Mişari Raşid el-Afasi • Kuveyt" to "Mishary_Rashid_Alafasy_1_-_Kuwait_(مشاري_راشد_العفاسي_-_الكويت).mp3",
        "Mescid-i Aksa • Kudüs" to "Adhan_Al_Aqsa_-_Jerusalem_(أذان_المسجد_الأقصى_-_القدس).mp3",
        "Mescid-i Nebevî • Medine" to "Adhan_Al_Haram_Al_Madani_-_Al_Madinah_1_(أذان_الحرم_المدني_-_المدينة_المنورة).mp3"
    )
    fun city(context: Context): Int { if (observedCity < 0) observedCity = context.getSharedPreferences(PREFS, 0).getInt(CITY, 0).coerceIn(0, Cities.lastIndex); return observedCity }
    fun setCity(context: Context, index: Int) { observedCity = index.coerceIn(0, Cities.lastIndex); context.getSharedPreferences(PREFS, 0).edit().putInt(CITY, observedCity).apply(); PrayerReminderScheduler.scheduleNext(context) }
    fun mode(context: Context): Int = context.getSharedPreferences(PREFS, 0).getInt(MODE, 0).coerceIn(0, 2)
    fun setMode(context: Context, mode: Int) { context.getSharedPreferences(PREFS, 0).edit().putInt(MODE, mode.coerceIn(0, 2)).apply() }
    fun enabled(context: Context): Boolean = context.getSharedPreferences(PREFS, 0).getBoolean(ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) { context.getSharedPreferences(PREFS, 0).edit().putBoolean(ENABLED, enabled).apply(); if (enabled) PrayerReminderScheduler.scheduleNext(context) else PrayerReminderScheduler.cancel(context) }
    fun testPlaying(context: Context): Boolean = context.getSharedPreferences(PREFS, 0).getBoolean("adhan_test_playing", false)
    fun setTestPlaying(context: Context, playing: Boolean) { context.getSharedPreferences(PREFS, 0).edit().putBoolean("adhan_test_playing", playing).apply() }
    fun adhanPlaying(context: Context): Boolean = context.getSharedPreferences(PREFS, 0).getBoolean("adhan_playing", false)
    fun setAdhanPlaying(context: Context, playing: Boolean) {
        context.getSharedPreferences(PREFS, 0).edit().putBoolean("adhan_playing", playing).apply()
    }
    fun audio(context: Context): String = context.getSharedPreferences(PREFS, 0).getString(AUDIO, adhanOptions.first().second) ?: adhanOptions.first().second
    fun setAudio(context: Context, file: String) { context.getSharedPreferences(PREFS, 0).edit().putString(AUDIO, file).apply() }
    fun audioUrl(context: Context): String = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/" + Uri.encode(audio(context), "-_.!~'()*")
}

object PrayerReminderScheduler {
    private const val REQUEST = 74321
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun setAlarm(context: Context, atMillis: Long) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context, REQUEST, Intent(context, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= 23) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            else alarm.setExact(AlarmManager.RTC_WAKEUP, atMillis, pending)
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }

    fun scheduleNext(context: Context) {
        if (!PrayerPrefs.enabled(context)) return
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val city = Cities[PrayerPrefs.city(app)]
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val localFallback = Prayer.times(city, today).firstOrNull { it.name != "Güneş" && it.millis > now + 1000L }
            ?: run {
                val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                Prayer.times(city, tomorrow).firstOrNull { it.name == "İmsak" }
            }
        // Set a local fallback immediately so boot receivers can finish safely even if the network is unavailable.
        localFallback?.let { setAlarm(app, it.millis) }

        scope.launch {
            val month = today.get(Calendar.MONTH) + 1
            val year = today.get(Calendar.YEAR)
            val remote = runCatching { fetchDiyanetPrayerMonth(city, month, year) }.getOrDefault(emptyList())
            val accurateNext = remote.flatMap { it.times }
                .filter { it.name != "Güneş" && it.millis > System.currentTimeMillis() + 1000L }
                .minByOrNull { it.millis }
            if (accurateNext != null && PrayerPrefs.enabled(app)) setAlarm(app, accurateNext.millis)
        }
    }

    fun cancel(context: Context) {
        val intent = PendingIntent.getBroadcast(context, REQUEST, Intent(context, PrayerAlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(intent)
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == Intent.ACTION_TIME_CHANGED || intent?.action == Intent.ACTION_TIMEZONE_CHANGED || intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) { PrayerReminderScheduler.scheduleNext(context); return }
        if (!PrayerPrefs.enabled(context)) return
        val play = Intent(context, AdhanPlaybackService::class.java)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(play) else context.startService(play)
        PrayerReminderScheduler.scheduleNext(context)
    }
}

class AdhanPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY_TEST = "com.hayalos.launcher.action.PLAY_ADHAN_TEST"
        const val ACTION_STOP = "com.hayalos.launcher.action.STOP_ADHAN"
    }
    private var player: MediaPlayer? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel("hayalos_adhan", "Ezan bildirimi", NotificationManager.IMPORTANCE_LOW))
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            PrayerPrefs.setTestPlaying(this, false)
            PrayerPrefs.setAdhanPlaying(this, false)
            HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.ADHAN)
            player?.let { runCatching { if (it.isPlaying) it.stop() }; runCatching { it.release() } }
            player = null
            stopForeground(true)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_PLAY_TEST) PrayerPrefs.setTestPlaying(this, true)
        PrayerPrefs.setAdhanPlaying(this, true)
        val notification: Notification = NotificationCompat.Builder(this, "hayalos_adhan")
            .setSmallIcon(R.drawable.ic_hayalos).setContentTitle("HayalOS • Ezan vakti")
            .setContentText("Namaz vakti geldi").setOngoing(true).setPriority(NotificationCompat.PRIORITY_LOW).build()
        startForeground(74322, notification)
        HayalAudioFocusCoordinator.request(
            context = this,
            owner = HayalAudioFocusCoordinator.Owner.ADHAN,
            transient = true,
            onPause = {
                PrayerPrefs.setTestPlaying(this, false)
                PrayerPrefs.setAdhanPlaying(this, false)
                player?.let { runCatching { if (it.isPlaying) it.pause() } }
            },
            onDuck = { gain -> player?.let { runCatching { it.setVolume(gain, gain) } } }
        )
        runCatching {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(PrayerPrefs.audioUrl(this@AdhanPlaybackService))
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    PrayerPrefs.setTestPlaying(this@AdhanPlaybackService, false)
                    PrayerPrefs.setAdhanPlaying(this@AdhanPlaybackService, false)
                    HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.ADHAN)
                    stopSelf()
                }
                setOnErrorListener { _, _, _ ->
                    PrayerPrefs.setTestPlaying(this@AdhanPlaybackService, false)
                    PrayerPrefs.setAdhanPlaying(this@AdhanPlaybackService, false)
                    HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.ADHAN)
                    stopSelf(); true
                }
                prepareAsync()
            }
        }.onFailure {
            PrayerPrefs.setTestPlaying(this, false)
            PrayerPrefs.setAdhanPlaying(this, false)
            HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.ADHAN)
            stopSelf()
        }
        return START_NOT_STICKY
    }
    override fun onDestroy() {
        PrayerPrefs.setTestPlaying(this, false)
        PrayerPrefs.setAdhanPlaying(this, false)
        HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.ADHAN)
        player?.release(); player = null; super.onDestroy()
    }
}

data class QuranSurah(val number: Int, val name: String, val english: String, val ayahCount: Int)
data class QuranVerse(val globalNumber: Int, val numberInSurah: Int, val arabic: String, val translation: String)

object QuranRepository {
    @Volatile private var surahCache: List<QuranSurah>? = null
    private val verseCache = ConcurrentHashMap<Int, List<QuranVerse>>()

    fun surahs(): List<QuranSurah> {
        surahCache?.let { return it }
        val connection = URL("https://api.alquran.cloud/v1/surah").openConnection() as HttpURLConnection
        connection.connectTimeout = 12000; connection.readTimeout = 12000
        return try {
            val status = connection.responseCode
            if (status !in 200..299) throw java.io.IOException("Kur'an sunucusu HTTP $status")
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            if (root.optString("code") != "200") throw java.io.IOException("Sûre listesi alınamadı")
            val data = root.getJSONArray("data")
            val result = (0 until data.length()).map { i ->
                val item = data.getJSONObject(i)
                QuranSurah(item.getInt("number"), item.getString("name"), item.optString("englishNameTranslation"), item.getInt("numberOfAyahs"))
            }
            if (result.size == 114) surahCache = result
            result
        } finally { connection.disconnect() }
    }
    fun verses(surah: Int): List<QuranVerse> {
        require(surah in 1..114) { "Sûre numarası 1-114 arasında olmalı" }
        verseCache[surah]?.let { return it }
        fun request(edition: String): JSONObject {
            val url = "https://api.alquran.cloud/v1/surah/$surah/editions/quran-uthmani,$edition"
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15000; connection.readTimeout = 20000
            return try {
                val status = connection.responseCode
                if (status !in 200..299) throw java.io.IOException("Kur'an içeriği HTTP $status")
                JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).also {
                    if (it.optString("code") != "200") throw java.io.IOException("Kur'an içeriği alınamadı")
                }
            } finally { connection.disconnect() }
        }
        val root = runCatching { request("tr.diyanet") }.getOrElse { request("tr.ates") }
        val editions = root.getJSONArray("data")
        val arabic = editions.getJSONObject(0).getJSONArray("ayahs")
        val turkish = editions.getJSONObject(1).getJSONArray("ayahs")
        val result = (0 until minOf(arabic.length(), turkish.length())).map { i ->
            val a = arabic.getJSONObject(i); val t = turkish.getJSONObject(i)
            QuranVerse(a.getInt("number"), a.getInt("numberInSurah"), a.getString("text"), t.getString("text"))
        }
        if (result.isNotEmpty()) verseCache[surah] = result
        return result
    }
}

object QuranAudio {
    private var player: MediaPlayer? = null
    fun stop() {
        runCatching { player?.stop() }
        player?.release()
        player = null
        HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.QURAN_AUDIO)
    }
    fun play(globalAyah: Int, context: Context? = null, completed: () -> Unit = {}, failed: () -> Unit = {}) {
        stop()
        if (context != null) {
            HayalAudioFocusCoordinator.request(
                context = context,
                owner = HayalAudioFocusCoordinator.Owner.QURAN_AUDIO,
                onPause = { stop(); failed() },
                onDuck = { vol -> runCatching { player?.setVolume(vol.coerceIn(0f, 1f), vol.coerceIn(0f, 1f)) } }
            )
        }
        runCatching {
            player = MediaPlayer().apply {
                setDataSource("https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3")
                setOnPreparedListener { media -> runCatching { media.start() }.onFailure { stop(); failed() } }
                setOnCompletionListener {
                    HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.QURAN_AUDIO)
                    completed()
                }
                setOnErrorListener { _, _, _ -> stop(); failed(); true }
                prepareAsync()
            }
        }.onFailure {
            stop()
            failed()
        }
    }
}

@Composable
fun PrayerMiniPanel(ui: UiCtx, modifier: Modifier = Modifier, accentOverride: Color? = null) {
    val context = LocalContext.current
    val city = Cities[PrayerPrefs.city(context)]
    val prayerAccent = accentOverride ?: LocalTheme.current.hues.a
    val now = rememberNow(1000L)
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val next = Prayer.times(city, today).firstOrNull { it.name != "Güneş" && it.millis > now } ?: run {
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        Prayer.times(city, tomorrow).firstOrNull { it.name == "İmsak" }
    }
    val adhanEnabled = PrayerPrefs.enabled(context)
    val millisLeft = (next?.millis ?: now) - now
    val warningMinute = if (adhanEnabled && millisLeft in 1..300_000L) ((millisLeft + 59_999L) / 60_000L).toInt().coerceIn(1, 5) else 0
    val warningColor = when (warningMinute) {
        5 -> themeColor(Color(0xFF62C9E8), LocalTheme.current); 4 -> themeColor(Color(0xFF7ED6B0), LocalTheme.current); 3 -> themeColor(Color(0xFFFFD166), LocalTheme.current)
        2 -> themeColor(Color(0xFFFFA45B), LocalTheme.current); 1 -> themeColor(Color(0xFFFF6B7A), LocalTheme.current); else -> themeColor(Color(0xFF77D9A8), LocalTheme.current)
    }
    val pulse = rememberInfiniteTransition(label = "adhan-warning-pulse").animateFloat(
        initialValue = 0.42f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), repeatMode = RepeatMode.Reverse),
        label = "adhan-warning-alpha"
    ).value
    val todayLabel = java.text.SimpleDateFormat("d MMMM", Locale("tr")).format(today.time)
    val remainingToday = Prayer.times(city, today).count { it.name != "Güneş" && it.millis > now }
    Panel(modifier, "NAMAZ • ${city.name}", titleAction = { PrayerAdhanToggle(context) }, pad = 7.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if(LocalTheme.current.isArtReferenceTheme()) { ArtPrayerGlyph(LocalTheme.current,Modifier.size(26.dp)); Spacer(Modifier.width(5.dp)) }
            Text(todayLabel, color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 8.sp)
            Spacer(Modifier.weight(1f))
            Text("${remainingToday} vakit kaldı", color = prayerAccent.copy(alpha = .92f), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
        }
        if (next != null) {
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(next.name, color = prayerAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(3.dp))
                Text(Prayer.fmt(next.millis), color = if(LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Ink.text, fontSize = 15.sp, fontFamily = artTitleFont(LocalTheme.current), fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.width(3.dp))
                Text(Prayer.remaining(next.millis, now), color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else Text("Bugünün vakitleri tamamlandı", color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 8.sp)
        if (warningMinute > 0) {
            Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(7.dp))
                .background(warningColor.copy(alpha = 0.13f + pulse * 0.09f))
                .border(1.dp, warningColor.copy(alpha = pulse * 0.75f), RoundedCornerShape(7.dp))
                .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.VolumeUp, null, tint = warningColor.copy(alpha = pulse), modifier = Modifier.size(12.dp))
                Text("EZANA ${warningMinute} DK", color = warningColor.copy(alpha = pulse), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        AdhanStopButton(context)
    }
}

@Composable
private fun PrayerAdhanToggle(context: Context) {
    var enabled by remember(context) { mutableStateOf(PrayerPrefs.enabled(context)) }
    LaunchedEffect(context) {
        while (true) {
            val latest = PrayerPrefs.enabled(context)
            if (enabled != latest) enabled = latest
            delay(500L)
        }
    }
    val tone = if (enabled) themeColor(Color(0xFF35C982), LocalTheme.current) else themeColor(Color(0xFFFF5968), LocalTheme.current)
    Row(
        Modifier.padding(start = 6.dp).clip(RoundedCornerShape(9.dp))
            .background(if(LocalTheme.current.isArtReferenceTheme()) homePanel(LocalTheme.current) else tone.copy(alpha = 0.12f))
            .border(1.dp, tone.copy(alpha = 0.38f), RoundedCornerShape(9.dp))
            .clickable {
                val next = !PrayerPrefs.enabled(context)
                PrayerPrefs.setEnabled(context, next)
                enabled = next
            }
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(if (enabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
            contentDescription = if (enabled) "Ezan açık" else "Ezan kapalı",
            tint = tone, modifier = Modifier.size(16.dp))
        Text(if (enabled) "EZAN AÇIK" else "EZAN KAPALI",
            color = tone, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun AdhanStopButton(context: Context) {
    var playing by remember(context) { mutableStateOf(PrayerPrefs.adhanPlaying(context)) }
    LaunchedEffect(context) {
        while (true) {
            playing = PrayerPrefs.adhanPlaying(context)
            delay(400L)
        }
    }
    if (playing) {
        GlassButton("Ezanı sustur", Icons.Rounded.VolumeOff, Modifier.fillMaxWidth()) {
            // The service is already running in the foreground; send its stop action directly.
            runCatching {
                context.startService(Intent(context, AdhanPlaybackService::class.java).apply {
                    action = AdhanPlaybackService.ACTION_STOP
                })
            }
            playing = false
        }
    }
}

@Composable
private fun PrayerAdhanControls(context: Context, next: PrayerTime?, now: Long) {
    val enabled = PrayerPrefs.enabled(context)
    val remaining = (next?.millis ?: now) - now
    val minute = if (enabled && remaining in 1..300_000L) ((remaining + 59_999L) / 60_000L).toInt().coerceIn(1, 5) else 0
    val tone = when (minute) {
        5 -> themeColor(Color(0xFF62C9E8), LocalTheme.current); 4 -> themeColor(Color(0xFF7ED6B0), LocalTheme.current); 3 -> themeColor(Color(0xFFFFD166), LocalTheme.current)
        2 -> themeColor(Color(0xFFFFA45B), LocalTheme.current); 1 -> themeColor(Color(0xFFFF6B7A), LocalTheme.current); else -> themeColor(Color(0xFF35C982), LocalTheme.current)
    }
    val pulse = rememberInfiniteTransition(label = "dashboard-adhan-pulse").animateFloat(
        initialValue = 0.42f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), repeatMode = RepeatMode.Reverse),
        label = "dashboard-adhan-alpha"
    ).value
    if (minute > 0) {
        Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(7.dp))
            .background(tone.copy(alpha = 0.13f + pulse * 0.09f))
            .border(1.dp, tone.copy(alpha = pulse * 0.75f), RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.VolumeUp, null, tint = tone.copy(alpha = pulse), modifier = Modifier.size(12.dp))
            Text("EZANA ${minute} DK", color = tone.copy(alpha = pulse), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
    AdhanStopButton(context)
}

@Composable
fun PrayerDashboard(ui: UiCtx, modifier: Modifier = Modifier, expanded: Boolean = false) {
    val context = LocalContext.current
    val cityIndex = PrayerPrefs.city(context)
    val city = Cities[cityIndex]
    var mode by remember { mutableIntStateOf(PrayerPrefs.mode(context)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var calendarLoadFailed by remember { mutableStateOf(false) }
    val now = rememberNow(1000L)
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val month = cal.get(Calendar.MONTH) + 1
    val year = cal.get(Calendar.YEAR)
    val remoteMonth by produceState<List<PrayerDay>>(emptyList(), cityIndex, month, year, mode, refreshKey) {
        val result = withContext(Dispatchers.IO) {
            val current = runCatching { fetchDiyanetPrayerMonth(city, month, year) }.getOrDefault(emptyList())
            if (mode == 1) {
                val nextMonth = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1); set(Calendar.DAY_OF_MONTH, 1) }
                val next = runCatching {
                    fetchDiyanetPrayerMonth(city, nextMonth.get(Calendar.MONTH) + 1, nextMonth.get(Calendar.YEAR))
                }.getOrDefault(emptyList())
                current + next
            } else current
        }
        calendarLoadFailed = result.isEmpty()
        value = result
    }
    val remoteToday = remoteMonth.firstOrNull {
        it.day.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
            it.day.get(Calendar.MONTH) == cal.get(Calendar.MONTH) &&
            it.day.get(Calendar.DAY_OF_MONTH) == cal.get(Calendar.DAY_OF_MONTH)
    }
    val next = remoteToday?.times?.firstOrNull { it.name != "Güneş" && it.millis > now } ?: Prayer.times(city, cal).firstOrNull { it.name != "Güneş" && it.millis > now } ?: run { val tomorrow = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }; Prayer.times(city, tomorrow).firstOrNull { it.name == "İmsak" } }
    val dates = when (mode) {
        1 -> (0..6).map { offset -> (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) } }
        2 -> (1..cal.getActualMaximum(Calendar.DAY_OF_MONTH)).map { day -> (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) } }
        else -> listOf(cal)
    }
    Panel(modifier, "NAMAZ VAKİTLERİ • ${city.name}", titleAction = { PrayerAdhanToggle(context) }) {
        if(LocalTheme.current.isArtReferenceTheme()) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) { ArtPrayerGlyph(LocalTheme.current,Modifier.size(32.dp)); Text(next?.let{it.name+" • "+Prayer.fmt(it.millis)} ?: "Namaz vakitleri",color=homeInk(LocalTheme.current),fontFamily=artTitleFont(LocalTheme.current),fontSize=18.sp) }
        PrayerAdhanControls(context, next, now)
        if (calendarLoadFailed) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Diyanet takvimi alınamadı; hesaplanan vakitler gösteriliyor.", color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 8.sp, modifier = Modifier.weight(1f), maxLines = 2)
                FocusBox(Modifier.height(24.dp).width(76.dp), RoundedCornerShape(7.dp), onClick = { refreshKey++ }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) LocalTheme.current.hues.a.copy(alpha = .2f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("Yenile", color = LocalTheme.current.hues.a, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Günlük", "Haftalık", "Aylık").forEachIndexed { index, label ->
                FocusBox(Modifier.weight(1f).height(23.dp), RoundedCornerShape(8.dp), onClick = { mode = index; PrayerPrefs.setMode(context, index) }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (mode == index || focused) LocalTheme.current.hues.a.copy(alpha = .2f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text(label, color = if (mode == index || focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 7.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (mode == 0) {
            Spacer(Modifier.height(4.dp))
            next?.let { Text("Sıradaki: ${it.name} • ${Prayer.fmt(it.millis)}  |  ${Prayer.remaining(it.millis, now)}", color = LocalTheme.current.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).heightIn(min = if (expanded) 100.dp else 48.dp)) {
            itemsIndexed(dates) { _, date ->
                val times = remoteMonth.firstOrNull {
                    it.day.get(Calendar.YEAR) == date.get(Calendar.YEAR) &&
                        it.day.get(Calendar.MONTH) == date.get(Calendar.MONTH) &&
                        it.day.get(Calendar.DAY_OF_MONTH) == date.get(Calendar.DAY_OF_MONTH)
                }?.times ?: Prayer.times(city, date)
                if (mode != 0) Text(java.text.SimpleDateFormat("EEE • d MMM", Locale("tr")).format(date.time), color = LocalTheme.current.hues.b, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                val visibleTimes = times.filter { it.name != "Güneş" }
                if (mode == 0 && expanded) {
                    visibleTimes.forEach { prayer ->
                        val isNext = next?.name == prayer.name
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isNext) LocalTheme.current.hues.a.copy(alpha = .12f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(prayer.name, color = if (isNext) LocalTheme.current.hues.a else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isNext) Text("SIRADAKİ", color = LocalTheme.current.hues.a, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                Text(Prayer.fmt(prayer.millis), color = if(LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        visibleTimes.forEach { prayer ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(prayer.name.take(2), color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 7.sp)
                                Text(Prayer.fmt(prayer.millis), color = if (mode == 0 && next?.name == prayer.name) LocalTheme.current.hues.a else Ink.text, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        Text(if (PrayerPrefs.enabled(context)) "Ezan hatırlatması açık • ${PrayerPrefs.adhanOptions.firstOrNull { it.second == PrayerPrefs.audio(context) }?.first ?: "Özel ezan"}" else "Şehri ve ezan sesini widget ayarlarından seç", color = if(LocalTheme.current.isArtReferenceTheme()) homeMuted(LocalTheme.current) else Ink.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun PrayerSettingsContent(onClose: () -> Unit = {}) {
    val context = LocalContext.current
    var city by remember { mutableIntStateOf(PrayerPrefs.city(context)) }
    var cityMenu by remember { mutableStateOf(false) }
    var audio by remember { mutableIntStateOf(PrayerPrefs.adhanOptions.indexOfFirst { it.second == PrayerPrefs.audio(context) }.coerceAtLeast(0)) }
    var enabled by remember { mutableStateOf(PrayerPrefs.enabled(context)) }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box {
            GlassButton("Namaz şehri: ${Cities[city].name}  ▾", Icons.Rounded.MenuBook, Modifier.fillMaxWidth()) { cityMenu = true }
            DropdownMenu(expanded = cityMenu, onDismissRequest = { cityMenu = false }) {
                Cities.forEachIndexed { index, item ->
                    DropdownMenuItem(text = { Text(item.name) }, onClick = {
                        city = index; PrayerPrefs.setCity(context, city); cityMenu = false
                    })
                }
            }
        }
        Text("Ezan sesi: ${PrayerPrefs.adhanOptions[audio].first}", color = Ink.text, fontSize = 10.sp)
        GlassButton("Müezzin sesini değiştir", Icons.Rounded.VolumeUp, Modifier.fillMaxWidth()) {
            audio = (audio + 1) % PrayerPrefs.adhanOptions.size
            PrayerPrefs.setAudio(context, PrayerPrefs.adhanOptions[audio].second)
        }
        GlassButton(if (enabled) "Ezan bildirimi: Açık" else "Ezan bildirimi: Kapalı", Icons.Rounded.VolumeUp, Modifier.fillMaxWidth()) {
            enabled = !enabled; PrayerPrefs.setEnabled(context, enabled)
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= 31 && !alarmManager.canScheduleExactAlarms()) GlassButton("Tam zamanlı alarm iznini ver", Icons.Rounded.VolumeUp, Modifier.fillMaxWidth()) {
            runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        var testingAdhan by remember { mutableStateOf(PrayerPrefs.testPlaying(context)) }
        LaunchedEffect(Unit) {
            while (true) {
                testingAdhan = PrayerPrefs.testPlaying(context)
                delay(500L)
            }
        }
        GlassButton(if (testingAdhan) "Ezan denemesini sustur" else "Ezan sesini dene", if (testingAdhan) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Modifier.fillMaxWidth()) {
            val i = Intent(context, AdhanPlaybackService::class.java).apply {
                action = if (testingAdhan) AdhanPlaybackService.ACTION_STOP else AdhanPlaybackService.ACTION_PLAY_TEST
            }
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            testingAdhan = !testingAdhan
            PrayerPrefs.setTestPlaying(context, testingAdhan)
        }
        Text("Ezan sesi internetten akıtılır. Cihazın tam alarm izni kapalıysa Android daha esnek zamanlama kullanabilir.", color = Ink.muted, fontSize = 8.sp)
    }
}

@Composable
fun QuranWidgetPanel(ui: UiCtx, modifier: Modifier = Modifier, expanded: Boolean = false) {
    var surah by remember { mutableIntStateOf(1) }
    var verseIndex by remember { mutableIntStateOf(0) }
    var verses by remember { mutableStateOf<List<QuranVerse>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var autoAdvance by remember { mutableStateOf(true) }
    LaunchedEffect(surah) {
        loading = true
        verses = withContext(Dispatchers.IO) { runCatching { QuranRepository.verses(surah) }.getOrDefault(emptyList()) }
        verseIndex = 0
        loading = false
    }
    LaunchedEffect(surah, verses.size, verseIndex, autoAdvance) {
        if (autoAdvance && verses.isNotEmpty()) {
            delay(30000L)
            if (verseIndex + 1 < verses.size) verseIndex++
            else { surah = if (surah >= 114) 1 else surah + 1; verseIndex = 0 }
        }
    }
    val verse = verses.getOrNull(verseIndex)
    Panel(modifier, "KUR'AN-I KERİM • SÛRE ${surah}/114") {
        if (loading) Text("Ayetler yükleniyor…", color = Ink.muted, fontSize = 9.sp)
        else if (verse == null) Text("Kur'an içeriği için internet bağlantısı gerekli.", color = Ink.muted, fontSize = 9.sp)
        else if (expanded) {
            val visibleVerses = verses.drop(verseIndex).take(8)
            LazyColumn(Modifier.fillMaxWidth().weight(1f).heightIn(min = if (expanded) 90.dp else 60.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(visibleVerses) { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.arabic, color = LocalTheme.current.hues.a, fontSize = 17.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                        Text(item.translation, color = Ink.text, fontSize = 9.sp)
                        Text("Ayet ${item.numberInSurah}", color = Ink.muted, fontSize = 8.sp)
                    }
                }
            }
        } else {
            Crossfade(targetState = verse.globalNumber, label = "quranAyahFade") { number ->
                val current = verses.firstOrNull { it.globalNumber == number }
                if (current != null) Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(current.arabic, color = LocalTheme.current.hues.a, fontSize = 18.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(current.translation, color = Ink.text, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("Ayet ${current.numberInSurah} / ${verses.size} • ${if (autoAdvance) "30 sn otomatik" else "manuel"}", color = Ink.muted, fontSize = 8.sp)
                }
            }
        }
        if (!loading && verses.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                FocusBox(Modifier.weight(1f).height(25.dp), RoundedCornerShape(8.dp), onClick = { verseIndex = (verseIndex - 1).coerceAtLeast(0) }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) LocalTheme.current.hues.a.copy(alpha = .18f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("ÖNCEKİ", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                FocusBox(Modifier.weight(1.2f).height(25.dp), RoundedCornerShape(8.dp), onClick = { autoAdvance = !autoAdvance }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) LocalTheme.current.hues.a.copy(alpha = .18f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text(if (autoAdvance) "OTOMATİK AÇIK" else "OTOMATİK KAPALI", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }
                FocusBox(Modifier.weight(1f).height(25.dp), RoundedCornerShape(8.dp), onClick = {
                    if (verseIndex + 1 < verses.size) verseIndex++ else { surah = if (surah >= 114) 1 else surah + 1; verseIndex = 0 }
                }) { focused ->
                    Box(Modifier.fillMaxSize().background(if (focused) LocalTheme.current.hues.a.copy(alpha = .18f) else Color.Transparent), contentAlignment = Alignment.Center) {
                        Text("SONRAKİ", color = if (focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        GlassButton("Kur'an'ı aç • 114 sûre / 6236 ayet", Icons.Rounded.MenuBook, Modifier.fillMaxWidth()) { ui.go("quran") }
    }
}

@Composable
fun QuranPage(ui: UiCtx, onBack: () -> Unit) {
    val context = LocalContext.current
    var surahs by remember { mutableStateOf<List<QuranSurah>>(emptyList()) }
    var selected by remember { mutableIntStateOf(1) }
    var verses by remember { mutableStateOf<List<QuranVerse>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(false) }
    var audioError by remember { mutableStateOf(false) }
    var autoNext by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(0) }
    var showTranslation by remember { mutableStateOf(true) }
    val listState = rememberHayalLazyListState("quran_verses", itemCount = verses.size)
    val quranCtx = LocalContext.current
    LaunchedEffect(Unit) { surahs = withContext(Dispatchers.IO) { runCatching { QuranRepository.surahs() }.getOrDefault(emptyList()) } }
    LaunchedEffect(playing, index, selected, verses.size, autoNext, loading) {
        if (playing && !loading) {
            val current = verses.getOrNull(index)
            if (current != null) {
                QuranAudio.play(
                    globalAyah = current.globalNumber,
                    context = quranCtx,
                    completed = {
                        if (autoNext && index + 1 < verses.size) index++
                        else if (autoNext && selected < 114) { loading = true; selected++ }
                        else playing = false
                    },
                    failed = { audioError = true; playing = false }
                )
            } else if (!loading) playing = false
        } else if (!playing) QuranAudio.stop()
    }
    LaunchedEffect(index, playing, loading) { if (playing && !loading && verses.isNotEmpty()) listState.animateScrollToItem(index.coerceIn(0, verses.lastIndex)) }
    LaunchedEffect(selected) {
        loading = true; index = 0; QuranAudio.stop()
        if (!autoNext) playing = false
        verses = withContext(Dispatchers.IO) { runCatching { QuranRepository.verses(selected) }.getOrDefault(emptyList()) }
        loading = false
    }
    DisposableEffect(Unit) { onDispose { QuranAudio.stop() } }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Geri", Icons.Rounded.ArrowBack, onClick = onBack)
            Spacer(Modifier.weight(1f))
            Text("KUR'AN-I KERİM", color = LocalTheme.current.hues.a, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            GlassButton(if (showTranslation) "Meal açık" else "Meal kapalı", Icons.Rounded.MenuBook) { showTranslation = !showTranslation }
        }
        if (surahs.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(surahs) { item ->
                    FocusBox(Modifier.height(30.dp), RoundedCornerShape(8.dp), onClick = { selected = item.number }) { focused ->
                        Box(Modifier.fillMaxSize().background(if (selected == item.number || focused) LocalTheme.current.hues.a.copy(alpha = .18f) else Color.Transparent).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                            Text(item.number.toString() + " • " + item.english, color = if (selected == item.number || focused) LocalTheme.current.hues.a else Ink.muted, fontSize = 8.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton("◀ Sûre", Icons.Rounded.SkipPrevious) { selected = (selected - 1).coerceAtLeast(1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(surahs.firstOrNull { it.number == selected }?.name ?: "Sûre $selected", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(surahs.firstOrNull { it.number == selected }?.english ?: "Yükleniyor", color = Ink.muted, fontSize = 9.sp)
            }
            GlassButton("Sûre ▶", Icons.Rounded.SkipNext) { selected = (selected + 1).coerceAtMost(114) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton(if (playing) "Durdur" else "Ayet seslendir", if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Modifier.weight(1f)) {
                if (playing) { QuranAudio.stop(); playing = false; autoNext = false }
                else verses.getOrNull(index)?.let {
                    audioError = false
                    playing = true
                }
            }
            GlassButton(if (autoNext) "Sırayla oku: Açık" else "Sırayla oku: Kapalı", Icons.Rounded.ArrowForward, Modifier.weight(1f)) { autoNext = !autoNext }
        }
        if (audioError) Text("Ayet sesi açılamadı. İnternet bağlantını kontrol edip yeniden deneyebilirsin.", color = androidx.compose.material3.MaterialTheme.colorScheme.error, fontSize = 9.sp)
        if (loading) Text("Sûre ve meal yükleniyor…", color = Ink.muted, fontSize = 11.sp)
        else LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            itemsIndexed(verses) { i, v ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (i == index) LocalTheme.current.hues.a.copy(alpha = .12f) else themeColor(Color(0x221D2A3A), LocalTheme.current)).clickable {
                    index = i
                    playing = true
                }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("${selected}:${v.numberInSurah}", color = LocalTheme.current.hues.b, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(v.arabic, color = Ink.text, fontSize = 20.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                    if (showTranslation) Text(v.translation, color = Ink.muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun PrayerSettingsPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Geri", Icons.Rounded.ArrowBack, onClick = onBack)
            Spacer(Modifier.weight(1f))
            Text("NAMAZ & EZAN", color = LocalTheme.current.hues.a, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
        }
        Panel(Modifier.fillMaxWidth(), "Şehir ve ezan") { PrayerSettingsContent() }
    }
}
