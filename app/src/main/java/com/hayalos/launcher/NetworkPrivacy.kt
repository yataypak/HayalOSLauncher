package com.hayalos.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

private data class HayalDnsProfile(val name: String, val host: String, val detail: String)

private object HayalNetworkPrefs {
    private const val PREFS = "hayalos_network_privacy"
    private const val SELECTED_DNS = "dns_hostname"
    val defaults = listOf(
        HayalDnsProfile("Cloudflare", "one.one.one.one", "Hızlı ve gizlilik odaklı"),
        HayalDnsProfile("Google", "dns.google", "Genel amaçlı DNS-over-TLS"),
        HayalDnsProfile("Quad9", "dns.quad9.net", "Zararlı alan adlarına karşı filtreleme"),
        HayalDnsProfile("AdGuard", "dns.adguard-dns.com", "Reklam ve izleyici filtreleme")
    )
    fun selected(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(SELECTED_DNS, defaults.first().host) ?: defaults.first().host
    fun save(context: Context, host: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(SELECTED_DNS, host).apply()
    }
    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(SELECTED_DNS).remove("dns_provider").apply()
    }
}

private suspend fun loadHayalDnsProfiles(): List<HayalDnsProfile> = withContext(Dispatchers.IO) {
    val url = "https://raw.githubusercontent.com/yataypak/HayalOSLauncher/main/network-dns-providers.json"
    runCatching {
        val client = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
        val response = client.newCall(Request.Builder().url(url).build()).execute()
        response.use {
            if (!it.isSuccessful) error("HTTP ${it.code}")
            val array = JSONArray(it.body?.string().orEmpty())
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim()
                    val host = item.optString("hostname").trim()
                    val detail = item.optString("description").trim()
                    if (name.isNotBlank() && host.matches(Regex("[A-Za-z0-9.-]{1,253}"))) {
                        add(HayalDnsProfile(name, host, detail))
                    }
                }
            }.take(20).ifEmpty { HayalNetworkPrefs.defaults }
        }
    }.getOrElse { HayalNetworkPrefs.defaults }
}

private fun copyDnsHost(context: Context, host: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Özel DNS sunucu adı", host))
    Toast.makeText(context, "DNS adresi kopyalandı: $host", Toast.LENGTH_SHORT).show()
}

private fun openNetworkSettings(context: Context, action: String, fallback: String = Settings.ACTION_SETTINGS) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching { context.startActivity(Intent(fallback).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(context, "Bu cihazda ilgili Android ayarı açılamadı.", Toast.LENGTH_LONG).show() }
    }
}

@Composable
fun NetworkPrivacyPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var profiles by remember { mutableStateOf(HayalNetworkPrefs.defaults) }
    var selectedHost by remember { mutableStateOf(HayalNetworkPrefs.selected(context)) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        refreshing = true
        profiles = loadHayalDnsProfiles()
        refreshing = false
    }
    val theme = LocalTheme.current
    Column(
        Modifier.fillMaxSize()
            .background(themeColor(Color(0xFF0A1019), theme))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PageHeader("AĞ VE GİZLİLİK", "Ücretsiz DNS, HayalOS VPN ve Android ağ yönetimi", onBack)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Icon(Icons.Rounded.Dns, null, tint = theme.hues.a, modifier = Modifier.size(20.dp))
            Text("ÖZEL DNS", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(if (refreshing) "Güncelleniyor…" else "GitHub kataloğu", color = Ink.muted, fontSize = 9.sp)
            androidx.compose.material3.Icon(
                Icons.Rounded.Refresh, "DNS listesini yenile",
                tint = theme.hues.a,
                modifier = Modifier.size(20.dp).clickable { refreshKey = !refreshKey }
            )
        }
        Text("Bir sağlayıcı seç. DNS adı panoya kopyalanır; Android'in Özel DNS ekranında sağlayıcı ana makine adı olarak yapıştırıp kaydet.", color = Ink.muted, fontSize = 10.sp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            profiles.forEach { profile ->
                val active = selectedHost == profile.host
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (active) theme.hues.a.copy(alpha = .16f) else Color.White.copy(alpha = .045f), RoundedCornerShape(12.dp))
                        .border(1.dp, if (active) theme.hues.a.copy(alpha = .8f) else Color.White.copy(alpha = .09f), RoundedCornerShape(12.dp))
                        .clickable {
                            selectedHost = profile.host
                            HayalNetworkPrefs.save(context, profile.host)
                            copyDnsHost(context, profile.host)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(profile.name, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(profile.detail, color = Ink.muted, fontSize = 9.sp)
                        Text(profile.host, color = theme.hues.c, fontSize = 10.sp)
                    }
                    Text(if (active) "SEÇİLİ" else "SEÇ", color = if (active) theme.hues.a else Ink.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.Icon(Icons.Rounded.ContentCopy, "DNS adresini kopyala", tint = theme.hues.a, modifier = Modifier.size(17.dp))
                }
            }
        }
        Button(
            onClick = {
                val canWriteSecureSettings = Build.VERSION.SDK_INT >= 28 &&
                    context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED
                val applied = if (canWriteSecureSettings) runCatching {
                    Settings.Global.putString(context.contentResolver, "private_dns_mode", "hostname")
                    Settings.Global.putString(context.contentResolver, "private_dns_specifier", selectedHost)
                    true
                }.getOrDefault(false) else false
                if (applied) {
                    Toast.makeText(context, "Özel DNS etkinleştirildi: $selectedHost", Toast.LENGTH_LONG).show()
                } else {
                    copyDnsHost(context, selectedHost)
                    if (Build.VERSION.SDK_INT >= 28) openNetworkSettings(context, "android.settings.PRIVATE_DNS_SETTINGS", Settings.ACTION_WIFI_SETTINGS)
                    else openNetworkSettings(context, Settings.ACTION_WIFI_SETTINGS)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = theme.hues.a, contentColor = Color.White)
        ) {
            Text("DNS'İ ANDROID AYARLARINDA ETKİNLEŞTİR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = {
                HayalNetworkPrefs.reset(context)
                selectedHost = HayalNetworkPrefs.defaults.first().host
                val canWriteSecureSettings = Build.VERSION.SDK_INT >= 28 &&
                    context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == PackageManager.PERMISSION_GRANTED
                val resetSystemDns = canWriteSecureSettings && runCatching {
                    Settings.Global.putString(context.contentResolver, "private_dns_mode", "opportunistic")
                    Settings.Global.putString(context.contentResolver, "private_dns_specifier", "")
                    true
                }.getOrDefault(false)
                if (resetSystemDns) {
                    Toast.makeText(context, "Özel DNS otomatik moda döndürüldü.", Toast.LENGTH_LONG).show()
                } else {
                    val action = if (Build.VERSION.SDK_INT >= 28) "android.settings.PRIVATE_DNS_SETTINGS" else Settings.ACTION_WIRELESS_SETTINGS
                    Toast.makeText(context, "Android ayarlarında Özel DNS seçeneğini Otomatik yap.", Toast.LENGTH_LONG).show()
                    openNetworkSettings(context, action, Settings.ACTION_WIFI_SETTINGS)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = .08f), contentColor = Ink.text)
        ) {
            Text("DNS TERCİHİNİ SIFIRLA / OTOMATİK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Icon(Icons.Rounded.Security, null, tint = theme.hues.b, modifier = Modifier.size(20.dp))
            Text("VPN YÖNETİMİ", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text("HayalOS içindeki ücretsiz VPN Gate kataloğundan sunucu seçebilirsin. Sunucu kullanılabilirliği ve hızı değişebilir; hassas işlemler için güvenilir bir sağlayıcı tercih et.", color = Ink.muted, fontSize = 10.sp)
        Button(
            onClick = {
                runCatching { context.startActivity(Intent(context, HayalVpnActivity::class.java)) }
                    .onFailure { Toast.makeText(context, "HayalOS VPN ekranı açılamadı.", Toast.LENGTH_LONG).show() }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = theme.hues.a.copy(alpha = .9f), contentColor = Color.White)
        ) {
            androidx.compose.material3.Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("HAYALOS ÜCRETSİZ VPN KATALOĞU", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text("Android'in yerleşik VPN ekranını açar. VPN bağlantısı için bir VPN sağlayıcısının sunucusu veya kendi güvenilir yapılandırman gerekir; herkese açık GitHub profilleri güvenli VPN garantisi değildir.", color = Ink.muted, fontSize = 10.sp)
        Button(
            onClick = { openNetworkSettings(context, Settings.ACTION_VPN_SETTINGS) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = theme.hues.b.copy(alpha = .88f), contentColor = Color.White)
        ) {
            androidx.compose.material3.Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("VPN PROFİLLERİNİ YÖNET", fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text("Not: DNS profilleri ücretsiz DNS-over-TLS sağlayıcılarının adresleridir. WRITE_SECURE_SETTINGS izni daha önce ADB ile verilmişse HayalOS DNS'i doğrudan uygular; izin yoksa Android'in Özel DNS ekranını açar.", color = Ink.muted, fontSize = 9.sp)
    }
}
