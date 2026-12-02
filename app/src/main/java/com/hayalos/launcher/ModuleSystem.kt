package com.hayalos.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Optional feature groups for the single-install HayalOS app.
 * The core launcher is intentionally not represented here: it is always available.
 */
@Composable
fun ModuleManagerPage(ui: UiCtx, onBack: () -> Unit) {
    val cfg = ui.cfg
    val rows = listOf(
        SRow(
            "Yaşam ve günlük araçlar",
            "Saat, hava durumu, takvim, dünya saati, notlar ve zamanlayıcı widget'ları. Kapalıyken hava durumu ağı sorgulanmaz.",
            if (cfg.moduleLifestyle.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("lifestyle", cfg.moduleLifestyle, !cfg.moduleLifestyle.value) },
        SRow(
            "Namaz ve Kur'an",
            "Namaz vakitleri ve Kur'an widget grubu.",
            if (cfg.modulePrayer.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("prayer", cfg.modulePrayer, !cfg.modulePrayer.value) },
        SRow(
            "Haber akışı",
            "Haber RSS verileri ve haber widget'ı. Kapalıyken haber yenilemesi durur.",
            if (cfg.moduleNews.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("news", cfg.moduleNews, !cfg.moduleNews.value) },
        SRow(
            "Spor akışı",
            "Spor haberleri ve skor akışı. Kapalıyken spor yenilemesi durur.",
            if (cfg.moduleSports.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("sports", cfg.moduleSports, !cfg.moduleSports.value) },
        SRow(
            "Finans ve döviz",
            "Döviz kuru widget'ı ve kur verileri. Kapalıyken kur yenilemesi durur.",
            if (cfg.moduleFinance.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("finance", cfg.moduleFinance, !cfg.moduleFinance.value) },
        SRow(
            "Medya merkezi",
            "Şu an çalıyor ve kaldığın yerden devam et widget'ları. Kapalıyken MediaSession sorgusu durur.",
            if (cfg.moduleMedia.value) "Açık" else "Kapalı"
        ) { cfg.setModuleEnabled("media", cfg.moduleMedia, !cfg.moduleMedia.value) }
    )

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PageHeader("Modüler özellikler", "İhtiyacın olmayan özellikleri kapat", onBack)
        Text(
            "HayalOS Core her zaman açık kalır. Modülü kapatmak, ona ait widget'ları ana ekrandan kaldırır ve desteklenen arka plan veri sorgularını durdurur. Widget yerleşimleri ve tercihleri silinmez; modülü yeniden açtığında geri gelir.",
            color = Ink.muted,
            fontSize = 11.sp
        )
        SettingsList(rows, Modifier.fillMaxSize().weight(1f))
    }
}
