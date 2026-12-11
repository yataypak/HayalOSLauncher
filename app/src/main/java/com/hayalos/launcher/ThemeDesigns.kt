package com.hayalos.launcher

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Each new theme owns a motif family. Shape names are semantic; no modulo-based
 * fallback can accidentally assign a heart, leaf or teddy to an unrelated theme.
 */
data class ThemeDesignSpec(
    val id: String,
    val motif: String,
    val card: String,
    val icon: String,
    val button: String,
    val dock: String,
    val railTitle: String,
    val accentMark: String
) {
    val classicFamily: Boolean get() = id in classicFamilyIds
}

private val classicFamilyIds = setOf(
    "world-cosmos", "world-wild-nature", "world-living", "world-nexus-tech", "world-ancient-world",
    "world-movie-studio", "world-anime-world", "world-gameverse", "world-art-gallery", "world-love-story",
    "world-emotions", "world-ocean-deep", "world-landscape", "world-four-seasons", "world-dreamscape"
)

private val specs = listOf(
    ThemeDesignSpec("world-cosmos","gezegen-yörünge","orbit","planet","orbit","orbit","GALAKTİK KEŞİF","✦"),
    ThemeDesignSpec("world-wild-nature","yaprak-damarı","leaf","leaf","leaf","leaf","DOĞANIN İÇİNDEN","❧"),
    ThemeDesignSpec("world-living","ev-sıcaklığı","home","home","arch","home","YAŞAM ALANI","⌂"),
    ThemeDesignSpec("world-nexus-tech","devre-izleri","circuit","circuit","circuit","circuit","TEKNOLOJİ MERKEZİ","⌘"),
    ThemeDesignSpec("world-ancient-world","antik-taş","arch","column","arch","arch","TARİHİN İZİNDE","✥"),
    ThemeDesignSpec("world-movie-studio","film-şeridi","film","film","film","film","SİNEMA SAHNESİ","▣"),
    ThemeDesignSpec("world-anime-world","manga-paneli","manga","manga","manga","manga","ANİME EVRENİ","✧"),
    ThemeDesignSpec("world-gameverse","oyun-kristali","crystal","crystal","crystal","crystal","OYUN DÜNYASI","◆"),
    ThemeDesignSpec("world-art-gallery","galeri-paspartu","canvas","palette","canvas","canvas","SANAT GALERİSİ","◈"),
    ThemeDesignSpec("world-love-story","kalp-ve-ayıcık","heart","teddy","heart","heart","AŞK VE SEVGİ","♥"),
    ThemeDesignSpec("world-emotions","duygu-dalgası","cloud","cloud","wave","cloud","DUYGU RENKLERİ","♡"),
    ThemeDesignSpec("world-ocean-deep","dalga-ve-mercan","wave","coral","wave","wave","OKYANUSUN DERİNLİĞİ","≋"),
    ThemeDesignSpec("world-landscape","panoramik-ufuk","horizon","mountain","horizon","horizon","MANZARA ROTASI","⌁"),
    ThemeDesignSpec("world-four-seasons","mevsim-yaprakları","petal","petal","petal","petal","DÖRT MEVSİM","❋"),
    ThemeDesignSpec("world-dreamscape","bulut-rüyası","dream-cloud","moon","dream-cloud","dream-cloud","DÜŞLERİN ÖTESİ","☾"),
    ThemeDesignSpec("world-cosmic-cinema","yıldızlı-perde","star","star","star","star","KOZMİK SİNEMA","✦"),
    ThemeDesignSpec("world-forest-retreat","orman-halkası","forest","forest","forest","forest","ORMAN SIĞINAĞI","♧"),
    ThemeDesignSpec("world-future-city","şehir-ışık-ızgarası","skyline","tower","skyline","skyline","GELECEK ŞEHRİ","⌗"),
    ThemeDesignSpec("world-imperial-history","mühür-ve-sütun","crest","crest","crest","crest","İMPARATORLUKLAR","⚜"),
    ThemeDesignSpec("world-anime-neon","neon-manga","neon-panel","neon-panel","neon-panel","neon-panel","NEON ANİME","✧"),
    ThemeDesignSpec("world-game-arena","arena-kalkanı","shield","shield","shield","shield","OYUN ARENASI","⬟"),
    ThemeDesignSpec("world-cinema-noir","noir-kare","noir","noir","noir","noir","NOIR SEÇKİSİ","◼"),
    ThemeDesignSpec("world-modern-art","geometrik-kolaj","collage","collage","collage","collage","MODERN SANAT","◩"),
    ThemeDesignSpec("world-romance","çiçek-kalp","flower-heart","flower","flower-heart","flower-heart","ROMANTİK DÜNYA","❀"),
    ThemeDesignSpec("world-blue-planet","yerküre-yörüngesi","globe","globe","globe","globe","MAVİ GEZEGEN","◎"),
    ThemeDesignSpec("world-mountain-peak","dağ-sırtı","peak","peak","peak","peak","ZİRVE YOLCULUĞU","△"),
    ThemeDesignSpec("world-autumn-mood","sonbahar-yaprağı","autumn-leaf","autumn-leaf","autumn-leaf","autumn-leaf","SONBAHAR TONLARI","❧"),
    ThemeDesignSpec("world-winter-aurora","kutup-ışığı","snowflake","snowflake","snowflake","snowflake","KIŞ VE AURORA","❄"),
    ThemeDesignSpec("world-spring-bloom","çiçek-petali","bloom","bloom","bloom","bloom","İLKBAHAR ÇİÇEKLERİ","✿"),
    ThemeDesignSpec("world-summer-escape","güneş-ve-sahil","sun","sun","sun","sun","YAZ KAÇAMAĞI","☼")
)
val ThemeDesigns: Map<String, ThemeDesignSpec> = specs.associateBy { it.id }

private fun polygon(points: List<Pair<Float, Float>>): Shape = GenericShape { size: Size, _ ->
    val path = Path()
    points.forEachIndexed { index, point ->
        val x = size.width * point.first
        val y = size.height * point.second
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

private fun heartShape(): Shape = GenericShape { s, _ ->
    moveTo(s.width*.5f,s.height*.94f)
    cubicTo(s.width*.39f,s.height*.82f,s.width*.04f,s.height*.58f,s.width*.06f,s.height*.30f)
    cubicTo(s.width*.08f,s.height*.04f,s.width*.39f,s.height*.02f,s.width*.5f,s.height*.25f)
    cubicTo(s.width*.61f,s.height*.02f,s.width*.92f,s.height*.04f,s.width*.94f,s.height*.30f)
    cubicTo(s.width*.96f,s.height*.58f,s.width*.61f,s.height*.82f,s.width*.5f,s.height*.94f)
    close()
}

private fun teddyShape(): Shape = GenericShape { s, _ ->
    val w=s.width; val h=s.height
    moveTo(w*.18f,h*.34f)
    cubicTo(w*.06f,h*.28f,w*.08f,h*.08f,w*.24f,h*.08f)
    cubicTo(w*.34f,h*.08f,w*.37f,h*.16f,w*.39f,h*.20f)
    cubicTo(w*.46f,h*.17f,w*.54f,h*.17f,w*.61f,h*.20f)
    cubicTo(w*.63f,h*.16f,w*.66f,h*.08f,w*.76f,h*.08f)
    cubicTo(w*.92f,h*.08f,w*.94f,h*.28f,w*.82f,h*.34f)
    cubicTo(w*.91f,h*.45f,w*.93f,h*.63f,w*.86f,h*.78f)
    cubicTo(w*.78f,h*.96f,w*.22f,h*.96f,w*.14f,h*.78f)
    cubicTo(w*.07f,h*.63f,w*.09f,h*.45f,w*.18f,h*.34f)
    close()
}

private fun leafShape(): Shape = GenericShape { s, _ ->
    moveTo(s.width*.08f,s.height*.82f)
    cubicTo(s.width*.10f,s.height*.18f,s.width*.76f,s.height*.02f,s.width*.94f,s.height*.08f)
    cubicTo(s.width*.88f,s.height*.78f,s.width*.34f,s.height*.98f,s.width*.08f,s.height*.82f)
    close()
}

private fun cloudShape(): Shape = GenericShape { s, _ ->
    moveTo(s.width*.12f,s.height*.78f)
    cubicTo(s.width*.00f,s.height*.62f,s.width*.08f,s.height*.40f,s.width*.28f,s.height*.40f)
    cubicTo(s.width*.30f,s.height*.12f,s.width*.65f,s.height*.08f,s.width*.72f,s.height*.38f)
    cubicTo(s.width*.98f,s.height*.32f,s.width*1.02f,s.height*.70f,s.width*.82f,s.height*.80f)
    close()
}

private fun waveShape(): Shape = GenericShape { s, _ ->
    moveTo(0f,s.height*.22f)
    cubicTo(s.width*.22f,s.height*.02f,s.width*.30f,s.height*.44f,s.width*.52f,s.height*.24f)
    cubicTo(s.width*.74f,s.height*.04f,s.width*.82f,s.height*.44f,s.width,s.height*.22f)
    lineTo(s.width,s.height*.82f)
    cubicTo(s.width*.76f,s.height*.98f,s.width*.68f,s.height*.60f,s.width*.48f,s.height*.80f)
    cubicTo(s.width*.28f,s.height,s.width*.18f,s.height*.60f,0f,s.height*.82f)
    close()
}

private fun flowerShape(): Shape = GenericShape { s, _ ->
    val cx=s.width/2f; val cy=s.height/2f
    for (i in 0 until 8) {
        val a=i*Math.PI/4.0
        val x=cx+(kotlin.math.cos(a)*s.width*.22).toFloat()
        val y=cy+(kotlin.math.sin(a)*s.height*.22).toFloat()
        addOval(Rect(x-s.width*.15f,y-s.height*.15f,x+s.width*.15f,y+s.height*.15f))
    }
    addOval(Rect(cx-s.width*.13f,cy-s.height*.13f,cx+s.width*.13f,cy+s.height*.13f))
}

private fun teddyOrFlower(shape: String): Shape = when(shape) {
    "teddy" -> teddyShape()
    "flower", "bloom" -> flowerShape()
    else -> RoundedCornerShape(18.dp)
}

private fun themeShape(name: String, radius: Dp): Shape = when(name) {
    "rounded" -> RoundedCornerShape(radius)
    "orbit", "globe" -> GenericShape { s, _ ->
        val inset=s.width*.08f
        addOval(Rect(inset,s.height*.12f,s.width-inset,s.height*.88f))
    }
    "planet" -> CircleShape
    "leaf", "forest", "autumn-leaf" -> leafShape()
    "home" -> polygon(listOf(.08f to .42f,.50f to .04f,.92f to .42f,.86f to .42f,.86f to .96f,.56f to .96f,.56f to .64f,.38f to .64f,.38f to .96f,.14f to .96f,.14f to .42f))
    "circuit" -> polygon(listOf(.16f to 0f,.84f to 0f,1f to .16f,1f to .84f,.84f to 1f,.16f to 1f,0f to .84f,0f to .16f))
    "column", "arch", "canvas", "noir" -> RoundedCornerShape(topStart=radius*1.8f,topEnd=radius*1.8f,bottomStart=radius/3,bottomEnd=radius/3)
    "film" -> polygon(listOf(.12f to 0f,.88f to 0f,.88f to .12f,1f to .12f,1f to .88f,.88f to .88f,.88f to 1f,.12f to 1f,.12f to .88f,0f to .88f,0f to .12f,.12f to .12f))
    "manga", "neon-panel" -> polygon(listOf(.16f to 0f,1f to 0f,.84f to 1f,0f to 1f))
    "crystal", "shield", "crest" -> polygon(listOf(.5f to 0f,.92f to .18f,1f to .58f,.5f to 1f,0f to .58f,.08f to .18f))
    "palette" -> GenericShape { s, _ ->
        moveTo(s.width*.18f,s.height*.76f)
        cubicTo(s.width*.02f,s.height*.58f,s.width*.12f,s.height*.18f,s.width*.48f,s.height*.08f)
        cubicTo(s.width*.88f,s.height*.00f,s.width*.98f,s.height*.34f,s.width*.80f,s.height*.52f)
        cubicTo(s.width*.68f,s.height*.64f,s.width*.78f,s.height*.76f,s.width*.68f,s.height*.88f)
        cubicTo(s.width*.52f,s.height*1.02f,s.width*.30f,s.height*.90f,s.width*.18f,s.height*.76f)
        close()
    }
    "heart", "flower-heart" -> heartShape()
    "teddy" -> teddyShape()
    "cloud", "dream-cloud" -> cloudShape()
    "wave" -> waveShape()
    "horizon", "mountain", "peak" -> polygon(listOf(0f to .86f,.22f to .44f,.36f to .62f,.62f to .18f,1f to .86f))
    "petal", "bloom", "flower" -> flowerShape()
    "moon" -> GenericShape { s, _ ->
        moveTo(s.width*.76f,s.height*.08f)
        cubicTo(s.width*.30f,s.height*.06f,s.width*.12f,s.height*.80f,s.width*.68f,s.height*.94f)
        cubicTo(s.width*.16f,s.height*.72f,s.width*.30f,s.height*.20f,s.width*.76f,s.height*.08f)
        close()
    }
    "star" -> polygon((0 until 10).map { i ->
        val a=-Math.PI/2.0+i*Math.PI/5.0
        val r=if(i%2==0) .48 else .22
        (.5+(kotlin.math.cos(a)*r)).toFloat() to (.5+(kotlin.math.sin(a)*r)).toFloat()
    })
    "skyline", "tower" -> polygon(listOf(0f to 1f,0f to .52f,.18f to .52f,.18f to .30f,.36f to .30f,.36f to .62f,.54f to .62f,.54f to .08f,.78f to .08f,.78f to .42f,1f to .42f,1f to 1f))
    "collage" -> polygon(listOf(0f to .10f,.72f to 0f,1f to .30f,.88f to .90f,.24f to 1f))
    "sun" -> polygon((0 until 24).map { i ->
        val a=-Math.PI/2.0+i*Math.PI/12.0
        val r=if(i%2==0) .49 else .39
        (.5+(kotlin.math.cos(a)*r)).toFloat() to (.5+(kotlin.math.sin(a)*r)).toFloat()
    })
    "snowflake" -> polygon(listOf(.5f to 0f,.62f to .34f,1f to .5f,.62f to .66f,.5f to 1f,.38f to .66f,0f to .5f,.38f to .34f))
    else -> RoundedCornerShape(radius)
}

fun themeDesignShape(id: String, kind: String, radius: Dp): Shape {
    val spec = ThemeDesigns[id] ?: return RoundedCornerShape(radius)
    val name = when(kind) {
        "card" -> spec.card
        "icon" -> spec.icon
        "button" -> spec.button
        "dock" -> spec.dock
        else -> spec.card
    }
    return themeShape(name, radius)
}

fun themeDockShape(id: String, radius: Dp): Shape = themeDesignShape(id, "dock", radius)
fun themeIconShape(id: String, radius: Dp): Shape = themeDesignShape(id, "icon", radius)
fun themeButtonShape(id: String, radius: Dp): Shape = themeDesignShape(id, "button", radius)
