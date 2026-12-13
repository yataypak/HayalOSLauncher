package com.hayalos.launcher

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.blinkt.openvpn.core.ConnectionStatus
import de.blinkt.openvpn.core.VpnStatus
import de.blinkt.openvpn.data.vpn.VpnManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private data class HayalVpnServer(
    val name: String,
    val ip: String,
    val country: String,
    val countryCode: String,
    val pingMs: Int,
    val speedBps: Long,
    val sessions: Long,
    val configBase64: String
)

class HayalVpnActivity : ComponentActivity() {
    private val vpnManager by lazy { VpnManager(this) }
    private var pendingConfig: String? = null
    private var vpnStatus by mutableStateOf("Bağlantı yok")
    private var vpnError by mutableStateOf<String?>(null)

    private val stateListener = object : VpnStatus.StateListener {
        override fun updateState(
            state: String?,
            logmessage: String?,
            localizedResId: Int,
            level: ConnectionStatus?,
            intent: Intent?
        ) {
            runOnUiThread {
                vpnStatus = state?.takeIf { it.isNotBlank() } ?: logmessage?.takeIf { it.isNotBlank() } ?: "Bağlantı durumu güncelleniyor"
            }
        }
        override fun setConnectedVPN(uuid: String?) {}
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val config = pendingConfig
        pendingConfig = null
        if (result.resultCode == RESULT_OK && config != null) {
            vpnError = null
            if (!vpnManager.startVpn(config)) vpnError = "VPN başlatılamadı. Sunucuyu yenileyip tekrar dene."
        } else {
            vpnError = "VPN bağlantı izni verilmedi."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VpnStatus.addStateListener(stateListener)
        setContent {
            MaterialTheme {
                HayalVpnScreen(
                    status = vpnStatus,
                    error = vpnError,
                    onConnect = ::connectToServer,
                    onDisconnect = {
                        vpnManager.stopVpn()
                        vpnStatus = "Bağlantı kesiliyor"
                    },
                    onClose = { finish() }
                )
            }
        }
    }

    private fun connectToServer(server: HayalVpnServer) {
        pendingConfig = server.configBase64
        vpnError = null
        val permissionIntent = VpnService.prepare(this)
        if (permissionIntent != null) {
            permissionLauncher.launch(permissionIntent)
        } else if (!vpnManager.startVpn(server.configBase64)) {
            vpnError = "VPN bağlantısı başlatılamadı. Başka bir sunucu seç."
        }
    }

    override fun onDestroy() {
        VpnStatus.removeStateListener(stateListener)
        super.onDestroy()
    }
}

@Composable
private fun HayalVpnScreen(
    status: String,
    error: String?,
    onConnect: (HayalVpnServer) -> Unit,
    onDisconnect: () -> Unit,
    onClose: () -> Unit
) {
    var servers by androidx.compose.runtime.remember { mutableStateOf<List<HayalVpnServer>>(emptyList()) }
    var loading by androidx.compose.runtime.remember { mutableStateOf(false) }
    var message by androidx.compose.runtime.remember { mutableStateOf("VPN Gate ücretsiz sunucu listesi henüz yüklenmedi.") }
    val scope = rememberCoroutineScope()

    suspend fun refreshServers() {
        loading = true
        message = "Ücretsiz sunucular alınıyor…"
        try {
            val result = withContext(Dispatchers.IO) {
                val client = OkHttpClient.Builder()
                    .connectTimeout(12, TimeUnit.SECONDS)
                    .readTimeout(18, TimeUnit.SECONDS)
                    .build()
                val request = Request.Builder()
                    .url("https://www.vpngate.net/api/iphone/")
                    .header("User-Agent", "HayalOS/4.4 VPN directory")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("VPN Gate HTTP ${response.code}")
                    parseHayalVpnCsv(response.body?.string().orEmpty())
                }
            }
            servers = result.sortedWith(compareBy<HayalVpnServer> { it.pingMs }.thenByDescending { it.speedBps })
            message = if (servers.isEmpty()) "Şu anda kullanılabilir ücretsiz sunucu bulunamadı." else "${servers.size} ücretsiz sunucu bulundu • Liste VPN Gate'den canlı alındı."
        } catch (e: Exception) {
            message = "Sunucu listesi alınamadı: ${e.message ?: "Ağ hatası"}"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { refreshServers() }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF090D15)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp).focusGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("HAYALOS VPN", color = Color.White, fontSize = 22.sp)
                    Text("VPN Gate • Ücretsiz gönüllü sunucular", color = Color(0xFF9BA9BD), fontSize = 11.sp)
                }
                Button(onClick = onClose) { Text("Kapat") }
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF182232))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Bağlantı: $status", color = Color(0xFFB9D7FF), fontSize = 13.sp)
                    Text(
                        "Uyarı: Sunucular gönüllüler tarafından işletilir. Operatörler trafiği görebilir veya kaydedebilir. Bankacılık, parola ve hassas hesap işlemlerinde kullanma.",
                        color = Color(0xFFFFD18A), fontSize = 10.sp
                    )
                    if (!error.isNullOrBlank()) Text(error, color = Color(0xFFFF8B8B), fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { refreshServers() } }, enabled = !loading) {
                    Text(if (loading) "Yükleniyor…" else "Sunucuları yenile")
                }
                Button(onClick = onDisconnect) { Text("Bağlantıyı kes") }
                Button(
                    onClick = { servers.minByOrNull { it.pingMs }?.let(onConnect) },
                    enabled = servers.isNotEmpty() && !loading
                ) { Text("En hızlıya bağlan") }
            }
            Text(message, color = Color(0xFFB9C5D6), fontSize = 11.sp)
            LazyColumn(
                Modifier.fillMaxSize().focusGroup(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(servers, key = { it.ip }) { server ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF151F2D)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${server.country} (${server.countryCode})", color = Color.White, fontSize = 13.sp)
                                Text("${server.name} • ${server.ip}", color = Color(0xFF9BA9BD), fontSize = 10.sp)
                                Text("Ping ${server.pingMs} ms • ${server.speedBps / 1_000_000} Mbps • ${server.sessions} oturum", color = Color(0xFFB9D7FF), fontSize = 10.sp)
                            }
                            Button(onClick = { onConnect(server) }) { Text("Bağlan") }
                        }
                    }
                }
            }
        }
    }
}

private fun parseHayalVpnCsv(raw: String): List<HayalVpnServer> {
    val rows = mutableListOf<HayalVpnServer>()
    raw.lineSequence().forEach { line ->
        val row = line.trim()
        if (row.isBlank() || row.startsWith("*") || row.startsWith("#")) return@forEach
        val fields = row.split(",")
        if (fields.size < 15) return@forEach
        val config = fields.last().trim().trim('"')
        val ip = fields.getOrNull(1)?.trim()?.trim('"').orEmpty()
        val ping = fields.getOrNull(3)?.trim()?.toIntOrNull() ?: return@forEach
        val speed = fields.getOrNull(4)?.trim()?.toLongOrNull() ?: 0L
        if (ip.isBlank() || config.length < 150 || ping !in 1..600 || speed <= 0L) return@forEach
        rows += HayalVpnServer(
            name = fields[0].trim().trim('"'),
            ip = ip,
            country = fields.getOrNull(5)?.trim()?.trim('"').orEmpty(),
            countryCode = fields.getOrNull(6)?.trim()?.trim('"').orEmpty(),
            pingMs = ping,
            speedBps = speed,
            sessions = fields.getOrNull(7)?.trim()?.toLongOrNull() ?: 0L,
            configBase64 = config
        )
    }
    return rows.distinctBy { it.ip }
}
