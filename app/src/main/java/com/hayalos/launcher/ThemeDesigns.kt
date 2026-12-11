package com.hayalos.launcher

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp

/**
 * 30 yeni temanın ayrı görsel kimlik kataloğu.
 * Her kimlik; kart, ikon çerçevesi, buton ve dock biçimini ayrı ayrı tanımlar.
 * Telifli karakter/afiş yerine tema motifleri kullanılır.
 */
data class ThemeDesignSpec(
    val id: String,
    val motif: String,
    val card: Int,
    val icon: Int,
    val button: Int,
    val dock: Int,
    val railTitle: String,
    val accentMark: String
)

private val specs = listOf(
 ThemeDesignSpec("world-cosmos","gezegen-yörünge",0,1,2,0,"GALAKTİK KEŞİF","✦"),
 ThemeDesignSpec("world-wild-nature","yaprak-damarı",1,2,3,1,"DOĞANIN İÇİNDEN","❧"),
 ThemeDesignSpec("world-living","ev-sıcaklığı",2,3,0,2,"YAŞAM ALANI","⌂"),
 ThemeDesignSpec("world-nexus-tech","devre-izleri",3,4,4,3,"TEKNOLOJİ MERKEZİ","⌘"),
 ThemeDesignSpec("world-ancient-world","antik-taş",4,5,5,4,"TARİHİN İZİNDE","✥"),
 ThemeDesignSpec("world-movie-studio","film-şeridi",5,6,6,5,"SİNEMA SAHNESİ","▣"),
 ThemeDesignSpec("world-anime-world","manga-paneli",6,7,7,6,"ANİME EVRENİ","✧"),
 ThemeDesignSpec("world-gameverse","oyun-kristali",7,8,8,7,"OYUN DÜNYASI","◆"),
 ThemeDesignSpec("world-art-gallery","galeri-paspartu",8,9,9,8,"SANAT GALERİSİ","◈"),
 ThemeDesignSpec("world-love-story","kalp-ve-ayıcık",9,10,10,9,"AŞK VE SEVGİ","♥"),
 ThemeDesignSpec("world-emotions","duygu-dalgası",10,11,11,10,"DUYGU RENKLERİ","♡"),
 ThemeDesignSpec("world-ocean-deep","dalga-ve-mercan",11,12,12,11,"OKYANUSUN DERİNLİĞİ","≋"),
 ThemeDesignSpec("world-landscape","panoramik-ufuk",12,13,13,12,"MANZARA ROTASI","⌁"),
 ThemeDesignSpec("world-four-seasons","mevsim-yaprakları",13,14,14,13,"DÖRT MEVSİM","❋"),
 ThemeDesignSpec("world-dreamscape","bulut-rüyası",14,15,15,14,"DÜŞLERİN ÖTESİ","☾"),
 ThemeDesignSpec("world-cosmic-cinema","yıldızlı-perde",15,16,16,15,"KOZMİK SİNEMA","✦"),
 ThemeDesignSpec("world-forest-retreat","orman-halkası",16,17,17,16,"ORMAN SIĞINAĞI","♧"),
 ThemeDesignSpec("world-future-city","şehir-ışık-ızgarası",17,18,18,17,"GELECEK ŞEHRİ","⌗"),
 ThemeDesignSpec("world-imperial-history","mühür-ve-sütun",18,19,19,18,"İMPARATORLUKLAR","⚜"),
 ThemeDesignSpec("world-anime-neon","neon-manga",19,20,20,19,"NEON ANİME","✧"),
 ThemeDesignSpec("world-game-arena","arena-kalkanı",20,21,21,20,"OYUN ARENASI","⬟"),
 ThemeDesignSpec("world-cinema-noir","noir-kare",21,22,22,21,"NOIR SEÇKİSİ","◼"),
 ThemeDesignSpec("world-modern-art","geometrik-kolaj",22,23,23,22,"MODERN SANAT","◩"),
 ThemeDesignSpec("world-romance","çiçek-kalp",23,24,24,23,"ROMANTİK DÜNYA","❀"),
 ThemeDesignSpec("world-blue-planet","yerküre-yörüngesi",24,25,25,24,"MAVİ GEZEGEN","◎"),
 ThemeDesignSpec("world-mountain-peak","dağ-sırtı",25,26,26,25,"ZİRVE YOLCULUĞU","△"),
 ThemeDesignSpec("world-autumn-mood","sonbahar-yaprağı",26,27,27,26,"SONBAHAR TONLARI","❧"),
 ThemeDesignSpec("world-winter-aurora","kutup-ışığı",27,28,28,27,"KIŞ VE AURORA","❄"),
 ThemeDesignSpec("world-spring-bloom","çiçek-petali",28,29,29,28,"İLKBAHAR ÇİÇEKLERİ","✿"),
 ThemeDesignSpec("world-summer-escape","güneş-ve-sahil",29,0,1,29,"YAZ KAÇAMAĞI","☼")
)
val ThemeDesigns: Map<String, ThemeDesignSpec> = specs.associateBy { it.id }

private fun polygonShape(points: List<Pair<Float,Float>>): Shape = GenericShape { size: Size, _ ->
    val path = Path()
    points.forEachIndexed { index, point ->
        val x = size.width * point.first
        val y = size.height * point.second
        if (index == 0) path.moveTo(x,y) else path.lineTo(x,y)
    }
    path.close()
}

private fun heartShape(): Shape = GenericShape { size: Size, _ ->
    val w=size.width; val h=size.height
    moveTo(w*.5f,h*.92f)
    cubicTo(w*.40f,h*.82f,w*.02f,h*.55f,w*.08f,h*.27f)
    cubicTo(w*.12f,h*.02f,w*.40f,h*.02f,w*.5f,h*.24f)
    cubicTo(w*.60f,h*.02f,w*.88f,h*.02f,w*.92f,h*.27f)
    cubicTo(w*.98f,h*.55f,w*.60f,h*.82f,w*.5f,h*.92f)
    close()
}

private fun leafShape(): Shape = GenericShape { size: Size, _ ->
    moveTo(size.width*.08f,size.height*.82f)
    cubicTo(size.width*.12f,size.height*.12f,size.width*.82f,size.height*.02f,size.width*.92f,size.height*.10f)
    cubicTo(size.width*.86f,size.height*.80f,size.width*.34f,size.height*.98f,size.width*.08f,size.height*.82f)
    close()
}

fun themeDesignShape(id: String, kind: String, radius: Dp): Shape {
    val spec = ThemeDesigns[id] ?: return RoundedCornerShape(radius)
    val index = when(kind) { "card" -> spec.card; "icon" -> spec.icon; "button" -> spec.button; else -> spec.dock }
    return when(index % 12) {
        0 -> RoundedCornerShape(radius)
        1 -> CutCornerShape(radius)
        2 -> CircleShape
        3 -> RoundedCornerShape(topStart=radius, topEnd=radius/3, bottomEnd=radius, bottomStart=radius/3)
        4 -> polygonShape(listOf(.18f to 0f,.82f to 0f,1f to .5f,.82f to 1f,.18f to 1f,0f to .5f))
        5 -> polygonShape(listOf(.12f to 0f,.88f to 0f,1f to .18f,1f to .82f,.88f to 1f,.12f to 1f,0f to .82f,0f to .18f))
        6 -> polygonShape(listOf(0f to 0f,.82f to 0f,1f to .18f,1f to 1f,0f to 1f))
        7 -> heartShape()
        8 -> leafShape()
        9 -> polygonShape(listOf(.5f to 0f,1f to .5f,.5f to 1f,0f to .5f))
        10 -> polygonShape(listOf(.5f to 0f,1f to .22f,.86f to .82f,.5f to 1f,.14f to .82f,0f to .22f))
        else -> RoundedCornerShape(topStart=radius*1.4f, topEnd=radius/2, bottomEnd=radius*1.4f, bottomStart=radius/2)
    }
}

fun themeDockShape(id: String, radius: Dp): Shape = themeDesignShape(id, "dock", radius)
fun themeIconShape(id: String, radius: Dp): Shape = themeDesignShape(id, "icon", radius)
fun themeButtonShape(id: String, radius: Dp): Shape = themeDesignShape(id, "button", radius)
