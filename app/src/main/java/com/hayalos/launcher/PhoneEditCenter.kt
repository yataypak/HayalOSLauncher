package com.hayalos.launcher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun PhoneEditCenterPage(onBack: () -> Unit) {
    val context = LocalContext.current
    var connectionUrl by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable { mutableStateOf("") }
    val qrBitmap = remember(connectionUrl) {
        if (connectionUrl.isBlank()) null else runCatching {
            HayTvPhoneRemote.qrCode(connectionUrl, 480)
        }.getOrNull()
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("TELEFONDAN DÜZENLE", "Telefon veya tablet ile HayalOS'u uzaktan düzenle ve yönet", onBack)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                Modifier.weight(1f).background(Color(0xFF121D30), RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("CİHAZ EŞLEŞTİRME", color = Color(0xFF8CCBFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (connectionUrl.isBlank()) "TV bağlantısı henüz başlatılmadı." else "Bağlantı hazır. Telefonun kamerasıyla QR kodu okut.",
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Telefon ve TV aynı yerel Wi-Fi ağına bağlı olmalı. İnternet erişimi gerekmez; yerel ağ bağlantısı gerekir.",
                    color = Color(0xFFB5C3D8), fontSize = 12.sp
                )
                if (errorMessage.isNotBlank()) Text(errorMessage, color = Color(0xFFFF9B9B), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val address = runCatching { BlankCanvasRemoteServer.start(context) }.getOrDefault("")
                        if (address.startsWith("http://")) {
                            connectionUrl = address
                            errorMessage = ""
                        } else {
                            errorMessage = "TV'nin yerel ağ adresi bulunamadı. Wi-Fi veya Ethernet bağlantısını kontrol et."
                        }
                    }) {
                        Text(if (connectionUrl.isBlank()) "Bağlantıyı Başlat" else "QR Kodunu Yenile")
                    }
                    OutlinedButton(onClick = {
                        BlankCanvasRemoteServer.stop()
                        connectionUrl = ""
                        errorMessage = ""
                    }, enabled = connectionUrl.isNotBlank()) {
                        Text("Bağlantıyı Kapat")
                    }
                }
            }
            Column(
                Modifier.size(220.dp).background(Color.White, RoundedCornerShape(18.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        qrBitmap.asImageBitmap(),
                        contentDescription = "HayalOS telefon eşleştirme QR kodu",
                        modifier = Modifier.size(190.dp)
                    )
                } else {
                    Text("QR", color = Color(0xFF25334A), fontSize = 42.sp, fontWeight = FontWeight.Black)
                    Text("Bağlantıyı başlatınca burada görünür", color = Color(0xFF52627A), fontSize = 10.sp)
                }
            }
        }
        if (connectionUrl.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF17243A), RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(connectionUrl, color = Color(0xFFDDEAFF), fontSize = 11.sp, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("HayalOS bağlantısı", connectionUrl))
                    Toast.makeText(context, "Bağlantı adresi kopyalandı.", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Kopyala")
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(Color(0xFF101A2A), RoundedCornerShape(16.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("BU AŞAMADA", color = Color(0xFF8CCBFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "• QR kodu tarayınca Blank Studio uzaktan düzenleme sayfası açılır.\n• Üstteki Kumanda Tuşları düğmesinden Netflix, Prime Video, YouTube, Canlı TV ve diğer işlemler için kısa/uzun/çift basış eşlemesi yapabilirsin.\n• Tema taslağı, bileşenler ve arka plan üzerinde de çalışılabilir.\n• Bağlantıyı kapatınca telefon erişimi kesilir.",
                color = Color(0xFFD4DFEF), fontSize = 12.sp, lineHeight = 19.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Boş Stüdyo üzerinden görsel/video aktarımı ve 50 MB'a kadar belge, arşiv, ses ve medya dosyası gönderme/alma kullanılabilir. Tüm launcher temalarının uzaktan senkronizasyonu ve ekran yansıtma sıradaki geliştirme aşamalarıdır. Ekran yansıtma için Android MediaProjection izni ve karşı cihaz desteği gerekir.",
                color = Color(0xFF9EACC1), fontSize = 11.sp, lineHeight = 17.sp
            )
        }
    }
}
