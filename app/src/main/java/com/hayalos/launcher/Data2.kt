package com.hayalos.launcher

import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.hayalos.launcher.service.HayalNotificationListener
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** Uzak servis yanıtlarını bellek tüketimini sınırlayarak oku. */
private fun readBoundedResponse(connection: HttpURLConnection, maxBytes: Int): String {
    val declared = connection.contentLengthLong
    require(declared < 0L || declared <= maxBytes.toLong()) { "Yanıt boyutu sınırı aşıldı" }
    val output = java.io.ByteArrayOutputStream()
    connection.inputStream.use { input ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Yanıt boyutu sınırı aşıldı" }
            output.write(buffer, 0, count)
        }
    }
    return output.toString(Charsets.UTF_8.name())
}
// ───────────────────────── Şehirler ─────────────────────────
data class City(val name: String, val lat: Double, val lon: Double)

val Cities = listOf(
City("İstanbul", 41.01, 28.98), City("Ankara", 39.93, 32.86), City("İzmir", 38.42, 27.14),
    City("Bursa", 40.19, 29.06), City("Antalya", 36.90, 30.69), City("Adana", 37.00, 35.32),
    City("Konya", 37.87, 32.48), City("Gaziantep", 37.07, 37.38), City("Şanlıurfa", 37.16, 38.79),
    City("Kayseri", 38.72, 35.49), City("Trabzon", 41.00, 39.72), City("Samsun", 41.29, 36.33),
    City("Diyarbakır", 37.91, 40.24), City("Eskişehir", 39.78, 30.52), City("Erzurum", 39.90, 41.27),
    City("Mersin", 36.81, 34.64), City("Van", 38.49, 43.38), City("Malatya", 38.35, 38.31),
    City("Denizli", 37.78, 29.09), City("Kocaeli", 40.77, 29.92), City("Muğla", 37.22, 28.36),
    City("Sakarya", 40.76, 30.40), City("Hatay", 36.40, 36.35), City("Edirne", 41.68, 26.56),
    City("Adıyaman", 37.76441, 38.27629),
    City("Afyonkarahisar", 38.75778, 30.53861),
    City("Ağrı", 39.71861, 43.05083),
    City("Amasya", 40.6524, 35.8288),
    City("Artvin", 41.18333, 41.81806),
    City("Aydın", 37.8481, 27.8453),
    City("Balıkesir", 39.6472, 27.8881),
    City("Bilecik", 40.14306, 29.97917),
    City("Bingöl", 38.88611, 40.50167),
    City("Bitlis", 38.4, 42.10833),
    City("Bolu", 40.67917, 31.55833),
    City("Burdur", 37.7203, 30.2908),
    City("Çanakkale", 40.1555, 26.4127),
    City("Çankırı", 40.5986, 33.6192),
    City("Çorum", 40.5522, 34.9539),
    City("Elazığ", 38.675, 39.222),
    City("Erzincan", 39.747, 39.491),
    City("Giresun", 40.917, 38.3874),
    City("Gümüşhane", 40.45972, 39.47778),
    City("Hakkari", 37.57444, 43.74083),
    City("Isparta", 37.76472, 30.55667),
    City("Kars", 40.6078, 43.0958),
    City("Kastamonu", 41.3887, 33.7827),
    City("Kırklareli", 41.7333, 27.2167),
    City("Kırşehir", 39.1425, 34.1709),
    City("Kütahya", 39.4242, 29.9833),
    City("Manisa", 38.6144, 27.4292),
    City("Kahramanmaraş", 37.5753, 36.9228),
    City("Mardin", 37.31306, 40.735),
    City("Muş", 38.7333, 41.4911),
    City("Nevşehir", 38.625, 34.7122),
    City("Niğde", 37.91583, 34.69361),
    City("Ordu", 40.983, 37.883),
    City("Rize", 41.02472, 40.52222),
    City("Siirt", 37.925, 41.9458),
    City("Sinop", 42.02667, 35.15111),
    City("Sivas", 39.75056, 37.015),
    City("Tekirdağ", 40.9778, 27.5183),
    City("Tokat", 40.3223, 36.5582),
    City("Tunceli", 39.1064, 39.5472),
    City("Uşak", 38.67778, 29.40417),
    City("Yozgat", 39.82083, 34.80833),
    City("Zonguldak", 41.45639, 31.79861),
    City("Aksaray", 38.37417, 34.02889),
    City("Bayburt", 40.2597, 40.2278),
    City("Karaman", 37.1819, 33.2181),
    City("Kırıkkale", 39.84, 33.50528),
    City("Batman", 37.887, 41.132),
    City("Şırnak", 37.52, 42.459),
    City("Bartın", 41.63444, 32.3375),
    City("Ardahan", 41.11111, 42.70222),
    City("Iğdır", 39.92083, 44.04444),
    City("Yalova", 40.65502, 29.27693),
    City("Karabük", 41.20488, 32.62768),
    City("Kilis", 36.717, 37.117),
    City("Osmaniye", 37.075, 36.25),
    City("Düzce", 40.8417, 31.1583)
)

// ───────────────────────── Namaz vakitleri (çevrimdışı hesap) ─────────────────────────
data class PrayerTime(val name: String, val millis: Long)

object Prayer {
    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun fix(a: Double, b: Double): Double = a - b * floor(a / b)

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    /** (eğim derece, zaman denklemi saat) */
    private fun sun(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15.0
        val eq = q / 15.0 - fix(ra, 24.0)
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))
        return decl to eq
    }

    /** Verilen gün için 6 vakit (İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı). */
    fun times(city: City, day: Calendar): List<PrayerTime> {
        val tz = TimeZone.getDefault()
        val cal = day.clone() as Calendar
        cal.set(Calendar.HOUR_OF_DAY, 12); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val tzHours = tz.getOffset(cal.timeInMillis) / 3600000.0
        val lat = city.lat; val lng = city.lon
        val jd = julian(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)) - lng / (15.0 * 24.0)

        fun midDay(t: Double) = fix(12.0 - sun(jd + t).second, 24.0)
        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double? {
            val decl = sun(jd + t).first
            val x = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) / (cos(rad(decl)) * cos(rad(lat)))
            if (x < -1.0 || x > 1.0) return null
            val v = acos(x) / 15.0 * (180.0 / Math.PI)
            return midDay(t) + if (ccw) -v else v
        }
        fun asr(t: Double): Double? {
            val decl = sun(jd + t).first
            val ang = -deg(atan(1.0 / (1.0 + tan(rad(abs(lat - decl))))))
            return angleTime(ang, t, false)
        }

        val adj = tzHours - lng / 15.0
        val raw = listOf(
            "İmsak" to angleTime(18.0, 5.0 / 24, true)?.minus(10.0 / 60),
            "Güneş" to angleTime(0.833, 6.0 / 24, true),
            "Öğle" to midDay(12.0 / 24),
            "İkindi" to asr(13.0 / 24),
            "Akşam" to angleTime(0.833, 18.0 / 24, false),
            "Yatsı" to angleTime(17.0, 18.0 / 24, false)
        )
        val midnight = cal.clone() as Calendar
        midnight.set(Calendar.HOUR_OF_DAY, 0)
        val base = midnight.timeInMillis
        return raw.mapNotNull { (n, h) -> if (h == null) null else PrayerTime(n, base + ((h + adj) * 3600000.0).toLong()) }
    }

    /** Sıradaki vakit ve ondan önceki vakit listesi (gün sonu geçilmişse yarının İmsak'ı). */
    fun next(city: City, now: Long): PrayerTime? {
        val today = Calendar.getInstance()
        today.timeInMillis = now
        val list = times(city, today)
        list.firstOrNull { it.millis > now }?.let { return it }
        val tomorrow = today.clone() as Calendar
        tomorrow.add(Calendar.DAY_OF_YEAR, 1)
        return times(city, tomorrow).firstOrNull()
    }

    fun fmt(millis: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

    fun remaining(millis: Long, now: Long): String {
        val s = ((millis - now) / 1000).coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }
}

// ───────────────────────── Hava durumu (Open-Meteo) ─────────────────────────
data class WxDay(val label: String, val max: Int, val min: Int, val code: Int)
data class Weather(val temp: Int, val code: Int, val humidity: Int, val wind: Int, val days: List<WxDay>, val fetchedAt: Long)

fun wxText(code: Int): String = when (code) {
    0 -> "Açık"
    1, 2 -> "Parçalı bulutlu"
    3 -> "Bulutlu"
    45, 48 -> "Sisli"
    in 51..57 -> "Çisenti"
    in 61..67 -> "Yağmurlu"
    in 71..77 -> "Karlı"
    in 80..82 -> "Sağanak"
    85, 86 -> "Kar sağanağı"
    in 95..99 -> "Fırtına"
    else -> "—"
}

fun wxIcon(code: Int): ImageVector = when (code) {
    0 -> Icons.Rounded.WbSunny
    1, 2 -> Icons.Rounded.WbCloudy
    3, 45, 48 -> Icons.Rounded.Cloud
    in 51..67, in 80..82 -> Icons.Rounded.Grain
    in 71..77, 85, 86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

/** Ağ gerektirir; hata durumunda null döner (sahte veri üretilmez). */
fun fetchWeather(city: City): Weather? {
    var conn: HttpURLConnection? = null
    return try {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7&temperature_unit=celsius&wind_speed_unit=kmh"
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HayalOS-Launcher/4.4")
        }
        val status = conn.responseCode
        if (status != HttpURLConnection.HTTP_OK) {
            Log.w("HayalOS-Weather", "Open-Meteo HTTP $status for ${city.name}")
            return null
        }
        val j = JSONObject(readBoundedResponse(conn, 1024 * 1024))
        val cur = j.getJSONObject("current")
        val d = j.getJSONObject("daily")
        val dates = d.getJSONArray("time")
        val mx = d.getJSONArray("temperature_2m_max")
        val mn = d.getJSONArray("temperature_2m_min")
        val cd = d.getJSONArray("weather_code")
        require(dates.length() > 0 && mx.length() == dates.length() &&
            mn.length() == dates.length() && cd.length() == dates.length()) {
            "Open-Meteo daily arrays are inconsistent"
        }
        val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val out = SimpleDateFormat("EEE", Locale("tr"))
        val days = (0 until dates.length()).map { i ->
            WxDay(
                parse.apply { isLenient = false; timeZone = TimeZone.getTimeZone("UTC") }
                    .parse(dates.getString(i))?.let { out.format(it) } ?: "",
                Math.round(mx.getDouble(i)).toInt(),
                Math.round(mn.getDouble(i)).toInt(),
                cd.getInt(i)
            )
        }
        Weather(
            Math.round(cur.getDouble("temperature_2m")).toInt(),
            cur.getInt("weather_code"),
            cur.getInt("relative_humidity_2m"),
            Math.round(cur.getDouble("wind_speed_10m")).toInt(),
            days,
            System.currentTimeMillis()
        )
    } catch (e: Exception) {
        Log.w("HayalOS-Weather", "Open-Meteo fetch failed for ${city.name}: ${e.javaClass.simpleName}: ${e.message}")
        null
    } finally {
        conn?.disconnect()
    }
}

// ───────────────────────── Medya oturumu ─────────────────────────
class MediaInfo(val title: String, val artist: String, val app: String, val art: ImageBitmap?, val playing: Boolean, val packageName: String, val controller: MediaController)

/** (izin var mı, aktif medya) */
fun readMedia(ctx: Context): Pair<Boolean, MediaInfo?> {
    return try {
        val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val list = msm.getActiveSessions(ComponentName(ctx, HayalNotificationListener::class.java))
        val c = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        if (c == null) true to null else {
            val md = c.metadata
            val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
            val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
            val art = (
                md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            )?.asImageBitmap()
            val app = try { ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(c.packageName, 0)).toString() } catch (_: Exception) { c.packageName }
            true to MediaInfo(title.ifBlank { app }, artist, app, art, c.playbackState?.state == PlaybackState.STATE_PLAYING, c.packageName, c)
        }
    } catch (_: SecurityException) { false to null } catch (_: Exception) { true to null }
}

// ───────────────────────── Aygıt durumu ─────────────────────────
data class LastMediaInfo(val title: String, val artist: String, val app: String, val packageName: String)

class Live {
    var lastMedia by mutableStateOf<LastMediaInfo?>(null)
    var weather by mutableStateOf<Weather?>(null)
    var weatherFailed by mutableStateOf(false)
    var newsFeed by mutableStateOf(FeedSnapshot())
    var sportsFeed by mutableStateOf(FeedSnapshot())
    var exchangeFeed by mutableStateOf(FeedSnapshot())
    var dockOrientation by mutableStateOf(DockOrientation.HORIZONTAL)
    var media by mutableStateOf<MediaInfo?>(null)
    var mediaPermission by mutableStateOf(true)
    var battery by mutableStateOf<Int?>(null)
    var charging by mutableStateOf(false)
    var usb by mutableIntStateOf(0)
    var bluetooth by mutableStateOf<Boolean?>(null)
    var notifCount by mutableIntStateOf(0)
    var stats by mutableStateOf(Stats())
    var timerEnd by mutableLongStateOf(0L)
    var volumePct by mutableIntStateOf(0)
    var muted by mutableStateOf(false)
}

fun readBattery(ctx: Context): Pair<Int?, Boolean> {
    return try {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (i == null || !i.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false)) null to false else {
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            (if (level >= 0 && scale > 0) level * 100 / scale else null) to (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL)
        }
    } catch (_: Exception) { null to false }
}

fun readUsb(ctx: Context): Int = try { (ctx.getSystemService(Context.USB_SERVICE) as UsbManager).deviceList.size } catch (_: Exception) { 0 }

fun readBluetooth(ctx: Context): Boolean? = try {
    (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter?.isEnabled
} catch (_: Exception) { null }

fun readVolume(ctx: Context): Pair<Int, Boolean> = try {
    val a = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    val max = a.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    (a.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) * 100 / max) to (a.isStreamMute(android.media.AudioManager.STREAM_MUSIC))
} catch (_: Exception) { 0 to false }


// ───────────────────────── Canlı piyasa verileri ─────────────────────────
data class MarketQuote(
    val name: String,
    val symbol: String,
    val price: Double,
    val changePct: Double?,
    val icon: String
)
data class MarketSnapshot(
    val gold: List<MarketQuote>,
    val forex: List<MarketQuote>,
    val crypto: List<MarketQuote>,
    val stocks: List<MarketQuote>,
    val fetchedAt: Long
)

private fun marketJson(url: String): JSONObject? {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 8000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Accept", "application/json")
        }
        if (conn.responseCode !in 200..299) return null
        JSONObject(readBoundedResponse(conn, 2 * 1024 * 1024))
    } catch (_: Exception) { null } finally { conn?.disconnect() }
}

private fun marketArray(url: String): JSONArray? {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 9000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HayalOS-Launcher/4.4 Android TV")
            setRequestProperty("Accept", "application/json")
        }
        if (conn.responseCode !in 200..299) return null
        JSONArray(readBoundedResponse(conn, 2 * 1024 * 1024))
    } catch (_: Exception) { null } finally { conn?.disconnect() }
}

private fun marketPrice(j: JSONObject?): Double? {
    if (j == null) return null
    val keys = listOf("price", "regularMarketPrice", "last", "value")
    for (key in keys) {
        val value = j.optDouble(key, Double.NaN)
        if (value.isFinite() && value > 0.0) return value
    }
    return null
}

private fun marketChange(j: JSONObject?): Double? {
    if (j == null) return null
    val keys = listOf("chp", "changePercent", "changePercentage", "regularMarketChangePercent", "change_percent")
    for (key in keys) {
        val value = j.optDouble(key, Double.NaN)
        if (value.isFinite()) return value
    }
    return null
}

/** Veriler halka açık servislerden alınır; erişilemeyen semboller sahte fiyatla doldurulmaz. */
fun fetchMarketSnapshot(): MarketSnapshot? {
    // TRY bazlı tüm desteklenen fiat para birimleri; kur listesi API'den dinamik gelir.
    val fx = marketJson("https://api.frankfurter.dev/v1/latest?base=TRY")
        ?: marketJson("https://open.er-api.com/v6/latest/TRY")
    val rates = fx?.optJSONObject("rates")
    val currencyNames = mapOf(
        "USD" to "ABD Doları", "EUR" to "Euro", "GBP" to "İngiliz Sterlini", "CHF" to "İsviçre Frangı",
        "JPY" to "Japon Yeni", "CNY" to "Çin Yuanı", "CAD" to "Kanada Doları", "AUD" to "Avustralya Doları",
        "SAR" to "Suudi Riyali", "AED" to "BAE Dirhemi", "RUB" to "Rus Rublesi", "INR" to "Hindistan Rupisi",
        "SEK" to "İsveç Kronu", "NOK" to "Norveç Kronu", "DKK" to "Danimarka Kronu", "PLN" to "Polonya Zlotisi",
        "KWD" to "Kuveyt Dinarı", "QAR" to "Katar Riyali", "KRW" to "Güney Kore Wonu", "SGD" to "Singapur Doları",
        "HKD" to "Hong Kong Doları", "NZD" to "Yeni Zelanda Doları", "ZAR" to "Güney Afrika Randı",
        "BRL" to "Brezilya Reali", "MXN" to "Meksika Pesosu", "THB" to "Tayland Bahtı", "HUF" to "Macar Forinti",
        "CZK" to "Çek Korunası", "ILS" to "İsrail Şekeli", "TRY" to "Türk Lirası"
    )
    val forex = buildList {
        currencyNames.forEach { (code, name) ->
            val rate = if (code == "TRY") 1.0 else rates?.optDouble(code, Double.NaN) ?: Double.NaN
            if (rate.isFinite() && rate > 0.0) add(MarketQuote(name, "$code/TRY", 1.0 / rate, null,
                when (code) { "USD" -> "$"; "EUR" -> "€"; "GBP" -> "£"; "JPY" -> "¥"; else -> code.take(2) }))
        }
    }

    // Ons fiyatından gram, ayar ve yaygın ziynet altınları spot karşılığıyla hesaplanır.
    val goldRaw = marketJson("https://api.gold-api.com/price/XAU")
    val silverRaw = marketJson("https://api.gold-api.com/price/XAG")
    val usdTry = forex.firstOrNull { it.symbol == "USD/TRY" }?.price
    val goldUsdOz = marketPrice(goldRaw)
    val silverUsdOz = marketPrice(silverRaw)
    val goldGram24 = if (goldUsdOz != null && usdTry != null) goldUsdOz * usdTry / 31.1034768 else null
    val gold = buildList {
        if (goldGram24 != null) {
            add(MarketQuote("Gram Altın 24 Ayar", "24 AYAR", goldGram24, marketChange(goldRaw), "Au"))
            add(MarketQuote("Gram Altın 22 Ayar", "22 AYAR", goldGram24 * 22.0 / 24.0, marketChange(goldRaw), "Au"))
            add(MarketQuote("Gram Altın 18 Ayar", "18 AYAR", goldGram24 * 18.0 / 24.0, marketChange(goldRaw), "Au"))
            add(MarketQuote("Gram Altın 14 Ayar", "14 AYAR", goldGram24 * 14.0 / 24.0, marketChange(goldRaw), "Au"))
            add(MarketQuote("Çeyrek Altın", "1.754 g • 22 ayar", goldGram24 * 1.754 * 22.0 / 24.0, marketChange(goldRaw), "Ç"))
            add(MarketQuote("Yarım Altın", "3.508 g • 22 ayar", goldGram24 * 3.508 * 22.0 / 24.0, marketChange(goldRaw), "Y"))
            add(MarketQuote("Tam Altın", "7.016 g • 22 ayar", goldGram24 * 7.016 * 22.0 / 24.0, marketChange(goldRaw), "T"))
            add(MarketQuote("Cumhuriyet Altını", "7.216 g • 22 ayar", goldGram24 * 7.216 * 22.0 / 24.0, marketChange(goldRaw), "C"))
            if (goldUsdOz != null && usdTry != null) {
                add(MarketQuote("Ons Altın", "XAU/USD", goldUsdOz * usdTry, marketChange(goldRaw), "✦"))
            }
        }
        if (silverRaw != null && silverUsdOz != null && usdTry != null) {
            add(MarketQuote("Gram Gümüş", "XAG", silverUsdOz * usdTry / 31.1034768, marketChange(silverRaw), "Ag"))
            add(MarketQuote("Ons Gümüş", "XAG/USD", silverUsdOz * usdTry, marketChange(silverRaw), "Ag"))
        }
    }

    // CoinGecko'nun TRY bazlı piyasa sıralaması: Bitcoin ve geniş altcoin listesi.
    val coinArray = marketArray("https://api.coingecko.com/api/v3/coins/markets?vs_currency=try&order=market_cap_desc&per_page=250&page=1&sparkline=false&price_change_percentage=24h")
    val crypto = buildList {
        if (coinArray != null) for (i in 0 until coinArray.length()) {
            val coin = coinArray.optJSONObject(i) ?: continue
            val price = coin.optDouble("current_price", Double.NaN)
            if (!price.isFinite() || price <= 0.0) continue
            val symbol = coin.optString("symbol").uppercase(Locale.ROOT)
            val name = coin.optString("name").ifBlank { symbol }
            val change = coin.optDouble("price_change_percentage_24h", Double.NaN).takeIf { it.isFinite() }
            add(MarketQuote(name, symbol, price, change, if (symbol == "BTC") "₿" else if (symbol == "ETH") "Ξ" else "◆"))
        }
    }

    // Yahoo Finance Türkiye aktif hisseler taraması; mevcut fiyatı olan tüm dönen BIST şirketleri.
    val stockRoot = marketJson("https://query1.finance.yahoo.com/v1/finance/screener/predefined/saved?formatted=false&lang=tr-TR&region=TR&scrIds=most_actives&count=250")
    val stockQuotes = stockRoot?.optJSONObject("finance")?.optJSONArray("result")?.optJSONObject(0)?.optJSONArray("quotes")
    val stocks = buildList {
        if (stockQuotes != null) for (i in 0 until stockQuotes.length()) {
            val q = stockQuotes.optJSONObject(i) ?: continue
            val ticker = q.optString("symbol")
            if (!ticker.endsWith(".IS")) continue
            val price = q.optDouble("regularMarketPrice", Double.NaN)
            if (!price.isFinite() || price <= 0.0) continue
            val change = q.optDouble("regularMarketChangePercent", Double.NaN).takeIf { it.isFinite() }
            add(MarketQuote(q.optString("shortName").ifBlank { ticker.removeSuffix(".IS") },
                ticker.removeSuffix(".IS"), price, change, "BIST"))
        }
    }

    val snapshot = MarketSnapshot(gold, forex, crypto, stocks, System.currentTimeMillis())
    return if (gold.isNotEmpty() || forex.isNotEmpty() || crypto.isNotEmpty() || stocks.isNotEmpty()) snapshot else null
}
