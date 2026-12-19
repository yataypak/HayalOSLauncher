package com.hayalos.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TvThemeGlow(val x: Float, val y: Float, val radius: Float, val color: Color)
data class TvThemeBackground(val id: String, val base: Color, val glows: List<TvThemeGlow>)

val TvThemeBackgrounds = listOf(
    TvThemeBackground("midnight", Color(0xFF091522), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF172B3C)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF10202E)))),
    TvThemeBackground("aurora", Color(0xFFEEF4FA), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFFC8D7E8)), TvThemeGlow(.88f, .82f, .52f, Color(0xFFDCE7F3)))),
    TvThemeBackground("ember", Color(0xFF087C91), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF07576C)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF0B536A)))),
    TvThemeBackground("mosaic-ruby", Color(0xFF120D24), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF28143E)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF251B3B)))),
    TvThemeBackground("mosaic-violet", Color(0xFF06241F), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF073F33)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF0C392F)))),
    TvThemeBackground("horizon", Color(0xFF260B19), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF59172D)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF47182D)))),
    TvThemeBackground("atlas", Color(0xFF102617), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF203A1D)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF263F24)))),
    TvThemeBackground("sunset", Color(0xFF281321), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF5B2338)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF502A36)))),
    TvThemeBackground("gold-parchment", Color(0xFFEBCFA1), listOf(TvThemeGlow(.18f,.18f,.62f,Color(0xFFF8EDD4)),TvThemeGlow(.88f,.82f,.52f,Color(0xFFCAA66A)))),
    TvThemeBackground("watercolor", Color(0xFFF2EDE6), listOf(TvThemeGlow(.85f,.12f,.55f,Color(0xFF7DA9BA)),TvThemeGlow(.08f,.88f,.38f,Color(0xFFE1C5A4)))),
    TvThemeBackground("orbit", Color(0xFF080C28), listOf(TvThemeGlow(.18f, .18f, .62f, Color(0xFF17265C)), TvThemeGlow(.88f, .82f, .52f, Color(0xFF141E43)))),
)
internal fun AppTheme.isArtReferenceTheme() = id == "gold-parchment" || id == "watercolor"
internal fun AppTheme.isSignatureTheme() = id == "midnight" || id in SignatureSkins
internal fun AppTheme.isParchmentTheme() = id == "gold-parchment"
internal fun artTitleFont(theme: AppTheme): androidx.compose.ui.text.font.FontFamily =
    if (theme.isArtReferenceTheme()) androidx.compose.ui.text.font.FontFamily.Serif else androidx.compose.ui.text.font.FontFamily.Default

fun tvThemeBackground(id: String): TvThemeBackground = SignatureSkins[id]?.let { TvThemeBackground(id,it.base,emptyList()) } ?: TvThemeBackgrounds.firstOrNull { it.id == id } ?: TvThemeBackgrounds.first()

private val unifiedPalettes = mapOf(
    "midnight" to listOf(Color(0xFF547A8C), Color(0xFF3D6194), Color(0xFF367E92), Color(0xFF397D67), Color(0xFF867744), Color(0xFF925E57), Color(0xFF8C507A), Color(0xFF60558D), Color(0xFF39788F), Color(0xFF427D7E)),
    "aurora" to listOf(Color(0xFF913BB9), Color(0xFF3D80D8), Color(0xFF008B9E), Color(0xFF158450), Color(0xFFC29024), Color(0xFFC76026), Color(0xFFC83152), Color(0xFFA04499), Color(0xFF557BA7), Color(0xFF4C9191)),
    "ember" to listOf(Color(0xFFD65A89), Color(0xFF167FBB), Color(0xFF009DA6), Color(0xFF178D77), Color(0xFFC39A43), Color(0xFFDE8550), Color(0xFFDA5470), Color(0xFFB35E9B), Color(0xFF2784A4), Color(0xFF397F83)),
    "mosaic-ruby" to listOf(Color(0xFFA62FAE), Color(0xFF3157BA), Color(0xFF008D99), Color(0xFF267D58), Color(0xFFB18A29), Color(0xFFBF6330), Color(0xFFC0355F), Color(0xFF8B40AE), Color(0xFF5059A2), Color(0xFF3A9393)),
    "mosaic-violet" to listOf(Color(0xFF886099), Color(0xFF276B9A), Color(0xFF147C76), Color(0xFF317F45), Color(0xFFB58A35), Color(0xFFA85A35), Color(0xFF9A3642), Color(0xFF8B476F), Color(0xFF3B6B83), Color(0xFF477B63)),
    "horizon" to listOf(Color(0xFFB63165), Color(0xFF8A315B), Color(0xFFB1436F), Color(0xFF9D3F53), Color(0xFFC46C61), Color(0xFFC64D62), Color(0xFFBC244D), Color(0xFFA72E6D), Color(0xFF9D4B65), Color(0xFFA25A6C)),
    "atlas" to listOf(Color(0xFF80529A), Color(0xFF326C9D), Color(0xFF227F86), Color(0xFF538A30), Color(0xFFB18D33), Color(0xFFB76E30), Color(0xFFA9474B), Color(0xFF86516E), Color(0xFF4A776A), Color(0xFF72833A)),
    "sunset" to listOf(Color(0xFFAF347E), Color(0xFF713C9C), Color(0xFF287F9D), Color(0xFF3E894F), Color(0xFFDB981D), Color(0xFFE36826), Color(0xFFD83E55), Color(0xFFB43A85), Color(0xFFA85E65), Color(0xFFB98443)),
    "gold-parchment" to listOf(0xFF986024,0xFFB88A48,0xFFAB7938,0xFFCEAD73,0xFF805226,0xFFD8BA83,0xFFB69A67,0xFF906334,0xFFC19D5A,0xFF6D452A).map { Color(it) },
    "watercolor" to listOf(0xFF164C75,0xFF214767,0xFF3E8896,0xFF87B6BB,0xFFC99B58,0xFFBD795B,0xFF375D70,0xFFB5A49B,0xFF29677C,0xFFDEC5A4).map { Color(it) },
    "orbit" to listOf(Color(0xFFA12DE0), Color(0xFF215BDC), Color(0xFF009BBC), Color(0xFF0C9D67), Color(0xFFD6A125), Color(0xFFDF672D), Color(0xFFDD2E64), Color(0xFFC53CCB), Color(0xFF435EE5), Color(0xFF249CB2)),
)
fun homePalette(theme: AppTheme): List<Color> = SignatureSkins[theme.id]?.palette ?: unifiedPalettes[theme.id] ?: unifiedPalettes.getValue("midnight")
fun homeDockPalette(theme: AppTheme): List<Color> = when (theme.id) {
    "mosaic-violet" -> listOf(0xFF16735F, 0xFF1D5745, 0xFF35765A, 0xFF1D6251, 0xFF8F7838, 0xFF28796E, 0xFF38634F, 0xFF637B65).map { Color(it) }
    "atlas" -> listOf(0xFF926342, 0xFF677A40, 0xFF345B3C, 0xFF637E3B, 0xFF9B783C, 0xFF366C58, 0xFF526348, 0xFF777B63).map { Color(it) }
    "horizon" -> listOf(0xFFB93761, 0xFFA52042, 0xFFAB4A61, 0xFF7F3455, 0xFFC37A62, 0xFF9A4D63, 0xFF683044, 0xFF7C6669).map { Color(it) }
    else -> listOf(6, 7, 1, 0, 4, 2, 8, 9, 3, 5).map { homePalette(theme)[it] }.let { it.take(7) + Color(0xFF697687) }
}
fun homeInk(theme: AppTheme): Color = when (theme.id) { "gold-parchment" -> Color(0xFF55351F); "watercolor" -> Color(0xFF10243A); else -> if (theme.light) Color(0xFF172338) else Color(0xFFF2F6FF) }
fun homeMuted(theme: AppTheme): Color = when (theme.id) { "gold-parchment" -> Color(0xFF785C3A); "watercolor" -> Color(0xFF52616B); else -> if (theme.light) Color(0xFF42566D) else Color(0xFFB9C9DD) }
fun homeFocus(theme: AppTheme): Color = if (theme.isArtReferenceTheme()) theme.hues.a else if (theme.id == "midnight") Color(0xFF9ED5E2) else if (theme.id in SignatureSkins) theme.hues.a else if (theme.light) Color(0xFF3768A4) else homeCardOutline(theme)
fun homeCardOutline(theme: AppTheme): Color = if (theme.id in SignatureSkins) theme.border1 else when (theme.id) {
    "gold-parchment" -> Color(0xFFB88A48)
    "watercolor" -> Color(0xFF547C90)
    "midnight" -> Color(0xFF718A9D)
    "aurora" -> Color(0xFFB5C5D9)
    "mosaic-violet" -> Color(0xFFD5AC59)
    "mosaic-ruby" -> Color(0xFFB985EC)
    "horizon" -> Color(0xFFDB5771)
    "atlas" -> Color(0xFF8BAA56)
    "sunset" -> Color(0xFFF29660)
    "ember" -> Color(0xFF63DDDB)
    "orbit" -> Color(0xFF6589F2)
    else -> theme.hues.a
}
fun homePanel(theme: AppTheme): Color = theme.panelFill
fun homeBackgroundBrush(theme: AppTheme): Brush = Brush.verticalGradient(SignatureSkins[theme.id]?.let { listOf(androidx.compose.ui.graphics.lerp(it.base,theme.panelFill,.55f),it.base,androidx.compose.ui.graphics.lerp(it.base,theme.hues.a,.07f)) } ?: when (theme.id) {
    "gold-parchment" -> listOf(Color(0xFFF8EDD4), Color(0xFFEBCFA1), Color(0xFFF5E5C7))
    "watercolor" -> listOf(Color(0xFFFAF7F1), Color(0xFFF2EDE6), Color(0xFFFAF7F1))
    "midnight" -> listOf(Color(0xFF142334), Color(0xFF0B1725), Color(0xFF091522))
    "aurora" -> listOf(Color(0xFFF8FBFF), Color(0xFFE4ECF6), Color(0xFFEDF4FB))
    "mosaic-violet" -> listOf(Color(0xFF052D26), Color(0xFF021B17), Color(0xFF062B23))
    "orbit" -> listOf(Color(0xFF090D31), Color(0xFF11173E), Color(0xFF05091F))
    "mosaic-ruby" -> listOf(Color(0xFF2B1547), Color(0xFF120B22), Color(0xFF21132F))
    "sunset" -> listOf(Color(0xFF643142), Color(0xFF9B473A), Color(0xFF2D1726))
    "ember" -> listOf(Color(0xFF15B5CE), Color(0xFF087C91), Color(0xFFD6B784))
    "horizon" -> listOf(Color(0xFF501222), Color(0xFF250913), Color(0xFF490E1C))
    "atlas" -> listOf(Color(0xFF243B1B), Color(0xFF0C2115), Color(0xFF17291A))
    else -> listOf(tvThemeBackground(theme.id).base, theme.panelFill)
})

/** Paint decoration over real interactive surfaces; no input handlers. */
internal fun Modifier.artFrame(theme: AppTheme, active: Boolean = false): Modifier {
    if (!theme.isArtReferenceTheme()) return this
    return drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w < 12f || h < 12f) return@drawWithContent
        val inset = 1.6.dp.toPx()
        if (theme.isParchmentTheme()) {
            val edge = Color(0xFFB58B47)
            val radius = minOf(h*.20f, 9.dp.toPx())
            drawRoundRect(edge.copy(alpha=if(active) .95f else .65f), topLeft=Offset(inset,inset), size=Size((w-2*inset).coerceAtLeast(0f),(h-2*inset).coerceAtLeast(0f)), cornerRadius=CornerRadius(radius), style=Stroke(if(active) 1.8.dp.toPx() else .65.dp.toPx()))
            if (h > 35.dp.toPx() && w > 55.dp.toPx()) {
                val n = minOf(h,w)*.23f
                for (sx in listOf(1f,-1f)) for (sy in listOf(1f,-1f)) {
                    val x = if(sx>0) inset*2 else w-inset*2
                    val y = if(sy>0) inset*2 else h-inset*2
                    val ornament=Path().apply {
                        moveTo(x+sx*n,y); cubicTo(x+sx*n*.55f,y+sy*n*.05f,x+sx*n*.08f,y+sy*n*.25f,x+sx*n*.23f,y+sy*n*.50f)
                        cubicTo(x+sx*n*.43f,y+sy*n*.77f,x+sx*n*.70f,y+sy*n*.28f,x+sx*n*.34f,y+sy*n*.28f)
                        moveTo(x,y+sy*n); quadraticTo(x+sx*n*.07f,y+sy*n*.45f,x+sx*n*.23f,y+sy*n*.50f)
                    }
                    drawPath(ornament,edge.copy(alpha=if(active) .94f else .68f),style=Stroke(.8.dp.toPx()))
                }
            }
        } else if (active) {
            for (i in 0..2) {
                val d = inset + i*.7.dp.toPx()
                drawRoundRect(listOf(Color(0xFFC99B58),Color(0xFF3E8896),Color(0xFF164C75))[i].copy(alpha=.68f-i*.16f),topLeft=Offset(d,d),size=Size((w-2*d).coerceAtLeast(0f),(h-2*d).coerceAtLeast(0f)),cornerRadius=CornerRadius(minOf(h,w)*.10f),style=Stroke((1.4f-i*.3f).dp.toPx()))
            }
        }
    }
}
@Composable
internal fun ArtHeroVeil(theme: AppTheme, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        if (theme.isParchmentTheme()) {
            val path = Path().apply { moveTo(w*.04f,h*.02f); cubicTo(w*.43f,h*.01f,w*.39f,h*.96f,w*.61f,h*.96f); lineTo(w*.99f,h*.96f) }
            drawPath(path, Color(0xFFB58B47).copy(alpha=.64f), style=Stroke(1.4.dp.toPx()))
            drawPath(path, Color(0xFFF7DEAC).copy(alpha=.37f), style=Stroke(4.dp.toPx()))
        } else {
            val paints=listOf(Color(0xFF164C75),Color(0xFF3E8896),Color(0xFFC99B58),Color(0xFFBD795B))
            for(i in 0..17) {
                val x=w*(.57f+(i%6)*.075f); val y=h*(.08f+(i%5)*.21f)
                val r=h*(.07f+(i%4)*.045f)
                val c=paints[i%paints.size]
                val center=Offset(x,y)
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha=.18f),Color.Transparent),center,r),r,center)
            }
        }
    }
}
private val artGrain = Random(1741).let { r -> List(1650) { Triple(r.nextFloat(),r.nextFloat(),r.nextFloat()) } }
private val themeStars = Random(271).let { random -> List(120) { Triple(random.nextFloat(), random.nextFloat(), random.nextFloat()) } }

/** Lightweight painted backdrop, not a baked screenshot: content and all controls remain live. */
@Composable
fun UnifiedHomeBackdrop(theme: AppTheme, modifier: Modifier = Modifier) {
    if (theme.isArtReferenceTheme()) { ReferenceArtBackdrop(theme, modifier); return }
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tint = theme.hues.a
        drawRect(homeBackgroundBrush(theme))
        when (theme.id) {
            "skin-nature","skin-sea","skin-sunset" -> {
                if(theme.id=="skin-sunset") drawCircle(theme.hues.c.copy(alpha=.14f),h*.20f,Offset(w*.80f,h*.23f))
                repeat(6) { i ->
                    val wave=Path().apply { moveTo(0f,h*(.48f+i*.075f)); cubicTo(w*.24f,h*(.19f+i*.09f),w*.66f,h*(.89f+i*.02f),w,h*(.30f+i*.09f)); lineTo(w,h); lineTo(0f,h); close() }
                    drawPath(wave,homePalette(theme)[i].copy(alpha=.075f))
                }
                if(theme.id=="skin-nature") repeat(12) { i ->
                    val x=w*(.76f+(i%4)*.07f); val y=h*(.03f+i*.08f)
                    val leaf=Path().apply { moveTo(x,y); cubicTo(x-w*.10f,y-h*.07f,x-w*.13f,y+h*.04f,x-w*.09f,y+h*.06f); cubicTo(x-w*.02f,y+h*.07f,x,y+h*.03f,x,y); close() }
                    drawPath(leaf,theme.hues.a.copy(alpha=.09f))
                }
            }
            "skin-love" -> repeat(7) { i ->
                val x=w*(.08f+(i%3)*.42f); val y=h*(.12f+i*.135f); val r=h*(.05f+(i%3)*.025f)
                val heart=Path().apply { moveTo(x,y+r*.9f); cubicTo(x-r*2,y-r*.6f,x-r*.7f,y-r*1.5f,x,y-r*.45f); cubicTo(x+r*.7f,y-r*1.5f,x+r*2,y-r*.6f,x,y+r*.9f); close() }
                drawPath(heart,theme.hues.a.copy(alpha=.08f)); drawPath(heart,theme.hues.c.copy(alpha=.09f),style=Stroke(1f))
            }
            "skin-islamic" -> {
                val step=(h*.17f).coerceAtLeast(24f)
                repeat((w/step).toInt()+1) { ix -> repeat((h/step).toInt()+1) { iy ->
                    val star=Path().apply { repeat(16) { n ->
                        val a=n*kotlin.math.PI/8; val r=step*(if(n%2==0) .47f else .24f)
                        val x=ix*step+kotlin.math.cos(a).toFloat()*r; val y=iy*step+kotlin.math.sin(a).toFloat()*r
                        if(n==0) moveTo(x,y) else lineTo(x,y)
                    }; close() }
                    drawPath(star,theme.hues.c.copy(alpha=.12f),style=Stroke(1f))
                } }
            }
            "skin-space" -> {
                themeStars.forEach { (x,y,r) -> drawCircle(theme.hues.a.copy(alpha=.12f+r*.30f),.4f+r*1.5f,Offset(x*w,y*h)) }
                val planet=Offset(w*.80f,h*.28f)
                drawCircle(Brush.radialGradient(listOf(theme.hues.a.copy(alpha=.20f),Color.Transparent),planet,h*.42f),h*.42f,planet)
                drawCircle(theme.hues.a.copy(alpha=.12f),h*.18f,planet,style=Stroke(1.4f))
                repeat(3) { i -> drawOval(theme.hues.c.copy(alpha=.12f),Offset(planet.x-h*(.26f+i*.045f),planet.y-h*(.07f+i*.025f)),Size(h*(.52f+i*.09f),h*(.14f+i*.05f)),style=Stroke(1f)) }
            }
            "skin-light" -> repeat(4) { i -> drawCircle(theme.hues.a.copy(alpha=.04f),h*(.35f+i*.13f),Offset(w*.91f,h*.12f),style=Stroke(2f)) }
            "skin-tech" -> repeat(18) { i ->
                val y=h*(i+1)/19f; val x=w*(.12f+(i%5)*.17f); val end=Offset(x+h*.09f,y-h*.07f)
                val line=Path().apply { moveTo(0f,y); lineTo(x,y); lineTo(end.x,end.y); lineTo(w,end.y) }
                drawPath(line,theme.hues.a.copy(alpha=.075f),style=Stroke(1f)); drawCircle(theme.hues.c.copy(alpha=.17f),2.5f,end)
            }
            "skin-art" -> repeat(18) { i ->
                val c=Offset(w*((i*37%97)/97f),h*((i*23%91)/91f)); val r=h*(.11f+i%4*.04f)
                drawCircle(Brush.radialGradient(listOf(homePalette(theme)[i%10].copy(alpha=.21f),Color.Transparent),c,r),r,c)
            }
            "skin-animals" -> repeat(14) { i ->
                val c=Offset(w*((i*37%97)/97f),h*((i*23%91)/91f)); val r=h*.025f
                drawOval(theme.hues.a.copy(alpha=.09f),Offset(c.x-r,c.y),Size(r*2,r*1.5f))
                repeat(4) { j -> drawCircle(theme.hues.c.copy(alpha=.10f),r*.34f,Offset(c.x+(j-1.5f)*r*.62f,c.y-r*(if(j==1||j==2) .75f else .30f))) }
            }
            "skin-history" -> {
                artGrain.forEach { (x,y,r) -> drawCircle(theme.hues.c.copy(alpha=.025f+r*.035f),.4f+r,Offset(w*x,h*y)) }
                repeat(6) { i ->
                    val x=w*(.08f+i*.17f)
                    val arch=Path().apply { moveTo(x-w*.06f,h); lineTo(x-w*.06f,h*.37f); cubicTo(x-w*.06f,h*.12f,x+w*.06f,h*.12f,x+w*.06f,h*.37f); lineTo(x+w*.06f,h) }
                    drawPath(arch,theme.hues.c.copy(alpha=.085f),style=Stroke(h*.006f))
                }
            }
            "skin-gs","skin-fb","skin-bjk","skin-ts" -> {
                repeat(8) { i ->
                    val x=w*(i-2)*.20f
                    val stripe=Path().apply { moveTo(x,0f); lineTo(x+w*.11f,0f); lineTo(x+w*.47f,h); lineTo(x+w*.36f,h); close() }
                    drawPath(stripe,(if(i%2==0) theme.hues.a else theme.hues.c).copy(alpha=.075f))
                }
                drawCircle(theme.hues.a.copy(alpha=.12f),h*.26f,Offset(w*.5f,h*.5f),style=Stroke(1.5f))
            }
            "gold-parchment" -> {
                // Sabit, düşük maliyetli kağıt tanecikleri ve zarif varak kıvrımları.
                artGrain.forEach { (x,y,r) -> drawCircle(if(r>.55f) Color(0xFF996D3C).copy(alpha=.025f+r*.055f) else Color.White.copy(alpha=.10f), .4f+r*1.8f, Offset(x*w,y*h)) }
                repeat(12) { i ->
                    val center=Offset(w*((i*37%97)/97f),h*((i*23%91)/91f))
                    val radius=h*(.11f+(i%4)*.065f)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFAC7D44).copy(alpha=.13f),Color.Transparent),center,radius),radius,center)
                }
                repeat(4) { i ->
                    val inset = i * h*.009f
                    val p = Path().apply {
                        moveTo(w*.015f+inset,h*.29f)
                        cubicTo(w*.20f,h*.05f+inset,w*.31f,h*.19f,w*.39f,h*.33f)
                        cubicTo(w*.48f,h*.49f,w*.77f,h*.42f,w*.99f-inset,h*.30f)
                    }
                    drawPath(p, Color(0xFFB88A48).copy(alpha=.24f-i*.04f), style=Stroke((h*.0025f).coerceAtLeast(1f)))
                }
                for (x in listOf(.02f,.98f)) for (y in listOf(.03f,.97f)) {
                    val center=Offset(w*x,h*y)
                    repeat(3) { i -> drawCircle(Color(0xFF986024).copy(alpha=.24f),h*(.018f+i*.009f),center,style=Stroke(1f)) }
                }
            }
            "watercolor" -> {
                artGrain.forEach { (x,y,r) -> if(x>.62f && y<.40f || x<.13f && y>.72f) drawCircle(Color(0xFF3E8896).copy(alpha=.04f+r*.12f),.35f+r*2.2f,Offset(x*w,y*h)) }
                // Çok katmanlı şeffaf boya yıkamaları; film görseli ayrı ve canlı kalır.
                val paints = listOf(Color(0xFF164C75),Color(0xFF3E8896),Color(0xFFC99B58),Color(0xFFBD795B))
                repeat(30) { i ->
                    val x = w*(.58f+(i%9)*.055f)
                    val y = h*(.03f+(i%7)*.045f)
                    val radius = h*(.075f+(i%4)*.032f)
                    val c=paints[i%paints.size]
                    val center=Offset(x,y)
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha=.20f),c.copy(alpha=.07f),Color.Transparent),center,radius),radius,center)
                }
                themeStars.forEach { (x,y,r) ->
                    if (x>.66f && y<.40f || x<.12f && y>.75f)
                        drawCircle(paints[(r*3).toInt()].copy(alpha=.18f+r*.14f),.7f+r*3f,Offset(x*w,y*h))
                }
                repeat(7) { i ->
                    val p=Path().apply {
                        moveTo(w*.51f,h*.32f+i*h*.005f)
                        cubicTo(w*.67f,h*.02f,w*.82f,h*.02f+i*h*.006f,w*.99f,h*.18f)
                    }
                    drawPath(p, paints[i%paints.size].copy(alpha=.10f),style=Stroke(h*(.006f+i*.001f)))
                }
            }
            "midnight" -> {
                drawRect(Brush.radialGradient(listOf(Color(0xFF314A60).copy(alpha=.31f),Color.Transparent),Offset(w*.78f,h*.06f),w*.60f))
                drawRect(Brush.radialGradient(listOf(Color(0xFF52456C).copy(alpha=.17f),Color.Transparent),Offset(w*.04f,h*.68f),w*.46f))
            }
            "aurora" -> {
                val edge = homeCardOutline(theme)
                drawRect(Brush.radialGradient(listOf(edge.copy(alpha = if (theme.light) .09f else .18f), Color.Transparent), Offset(w*.55f,h*.12f), w*.62f))
                if (!theme.light) {
                    drawLine(edge.copy(alpha = .30f), Offset(0f,h*.09f), Offset(w,h*.09f), strokeWidth = h*.002f)
                    drawLine(edge.copy(alpha = .20f), Offset(0f,h*.91f), Offset(w,h*.91f), strokeWidth = h*.002f)
                }
            }
            "orbit", "mosaic-ruby" -> {
                themeStars.forEach { (x, y, r) -> drawCircle(theme.hues.c.copy(alpha = .20f + r * .36f), (.5f + r * 1.6f), Offset(x*w, y*h)) }
                drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = .23f), Color.Transparent), Offset(w*.89f,h*.18f), w*.24f), w*.24f, Offset(w*.89f,h*.18f))
                val center = Offset(w*.92f,h*.08f)
                drawCircle(theme.hues.b.copy(alpha = .70f), w*.07f, center)
                drawCircle(tint.copy(alpha = .60f), w*.071f, center, style = Stroke(1.5f))
                if (theme.id == "mosaic-ruby") {
                    drawCircle(tint.copy(alpha=.24f), h*.11f, Offset(w*.07f,h*.90f), style=Stroke(2f))
                    drawCircle(tint.copy(alpha=.18f), h*.08f, Offset(w*.07f,h*.90f), style=Stroke(1f))
                }
            }
            "mosaic-violet" -> {
                val step = (h/9f).coerceAtLeast(20f)
                for (x in 0..(w/step).toInt()) for (y in 0..(h/step).toInt()) {
                    val center = Offset(x*step,y*step)
                    val p = Path()
                    repeat(8) { i ->
                        val angle = i*PI/4
                        val radius = step * if(i%2==0) .47f else .25f
                        val px = center.x + cos(angle).toFloat()*radius
                        val py = center.y + sin(angle).toFloat()*radius
                        if(i==0) p.moveTo(px,py) else p.lineTo(px,py)
                    }
                    p.close()
                    drawPath(p, tint.copy(alpha=.13f), style=Stroke(1f))
                }
            }
            "sunset", "ember", "atlas" -> {
                val sun = Offset(w*.86f, h*.18f)
                drawCircle(Brush.radialGradient(listOf(theme.hues.c.copy(alpha=.45f),Color.Transparent),sun,h*.35f),h*.35f,sun)
                if (theme.id == "sunset") drawCircle(theme.hues.c.copy(alpha=.72f),h*.045f,sun)
                repeat(4) { layer ->
                    val wave = Path().apply {
                        moveTo(0f,h)
                        lineTo(0f,h*(.62f+layer*.10f))
                        for(i in 0..32) {
                            val x=i*w/32
                            val y=h*(.62f+layer*.10f)+sin(i*.32f+layer*1.8f)*h*.035f
                            lineTo(x,y)
                        }
                        lineTo(w,h); close()
                    }
                    drawPath(wave, if(layer%2==0) theme.hues.b.copy(alpha=.25f+layer*.10f) else tint.copy(alpha=.09f+layer*.035f))
                }
                if (theme.id == "atlas") repeat(16) { i ->
                    val x = w*(i%8)/7
                    val y = if(i<8) 0f else h*.94f
                    drawOval(theme.hues.a.copy(alpha=.18f),Offset(x-w*.02f,y),Size(w*.055f,h*.075f))
                }
            }
            "horizon" -> {
                repeat(5) { i ->
                    val x=w*(.12f+i*.19f)
                    val y=h*(if(i%2==0) .10f else .90f)
                    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha=.22f), Color.Transparent), Offset(x,y),h*.22f),h*.22f,Offset(x,y))
                }
                for (i in 0..6) {
                    val x = w * (.04f + i * .15f)
                    val y = h * (if (i % 2 == 0) .04f else .94f)
                    val r = h * .023f
                    val heart = Path().apply {
                        moveTo(x, y + r)
                        cubicTo(x - r*2, y - r*.4f, x-r, y-r*1.5f, x, y-r*.4f)
                        cubicTo(x+r, y-r*1.5f, x+r*2, y-r*.4f, x, y+r)
                        close()
                    }
                    drawPath(heart, tint.copy(alpha=.25f))
                }
            }
        }
    }
}


internal class UnifiedHomeSections(private val context: android.content.Context, themeId: String) {
    private val themeId = signatureLayoutId(themeId)
    private val prefs = context.getSharedPreferences("hayalos_unified_home", 0)
    fun visible(key: String): Boolean {
        revision.intValue
        return prefs.getBoolean("$themeId.$key", if (themeId == "gold-parchment" && key == "widgets") true else key !in setOf("radio", "widgets"))
    }
    fun set(key: String, visible: Boolean) {
        prefs.edit().putBoolean("$themeId.$key", visible).apply()
        revision.intValue++
    }
    /** Size is stored independently of visibility, and never overwrites artwork or colors. */
    fun sizePercent(key: String): Int {
        revision.intValue
        if (key !in sizeKeys) return 100
        return prefs.getInt("$themeId.size.$key", 100).coerceIn(80, 120)
    }
    fun resize(key: String, delta: Int) {
        if (key !in sizeKeys) return
        val next = (sizePercent(key) + delta.coerceIn(-40, 40)).coerceIn(80, 120)
        if (next == sizePercent(key)) return
        prefs.edit().putInt("$themeId.size.$key", next).apply()
        revision.intValue++
    }
    fun sizeScale(key: String): Float = sizePercent(key) / 100f
    fun shelfOrder(): List<String> {
        revision.intValue
        val saved = prefs.getString("$themeId.shelfOrder", null).orEmpty().split(",")
        val defaults = if (themeId in setOf("midnight", "gold-parchment", "watercolor")) listOf("movies", "series", "channels", "favorite_tv", "favorite_radio", "radio", "widgets") else shelfKeys
        return (saved.filter { it in shelfKeys } + defaults).distinct()
    }
    fun moveShelf(key: String, delta: Int) {
        val order = shelfOrder().toMutableList()
        val from = order.indexOf(key)
        if (from < 0) return
        val to = (from + delta).coerceIn(0, order.lastIndex)
        if (from == to) return
        order.add(to, order.removeAt(from))
        prefs.edit().putString("$themeId.shelfOrder", order.joinToString(",")).apply()
        revision.intValue++
    }
    fun reset() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("$themeId.") }.forEach { editor.remove(it) }
        editor.apply()
        revision.intValue++
    }
    companion object {
        private val revision = androidx.compose.runtime.mutableIntStateOf(0)
        val shelfKeys = listOf("favorite_tv", "favorite_radio", "movies", "series", "channels", "radio", "widgets")
        val sizeKeys = setOf("top", "poster", "continue", "dock", "favorite_tv", "favorite_radio", "movies", "series", "channels", "radio")
    }
}

/** Shared flat visual language. Video overlays stay dark for legibility even in LIGHT. */
internal fun hayalSurface(theme: AppTheme, video: Boolean = false): Color =
    if (video && theme.isParchmentTheme()) Color(0xF03C291C) else if (video && theme.id == "watercolor") Color(0xF0102D45) else if (video && theme.light) Color(0xF01C3047) else if (video) androidx.compose.ui.graphics.lerp(Color(0xFF071321), theme.panelFill, .52f).copy(alpha = .94f) else homePanel(theme)

internal fun hayalSurfaceBrush(theme: AppTheme, selected: Boolean = false, video: Boolean = false, accent: Color = homeCardOutline(theme)): Brush {
    val base = hayalSurface(theme, video)
    if (theme.isSignatureTheme()) return Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(base,accent,if(selected) .20f else .06f),base))
    if (theme.isArtReferenceTheme()) {
        if (video) return Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(base, theme.hues.a, if (selected) .44f else .23f), base))
        return if (theme.isParchmentTheme()) Brush.verticalGradient(listOf(Color(0xFFFFF1D4), if (selected) Color(0xFFD9AD61) else Color(0xFFF1D9A7), Color(0xFFF8E9CC)))
        else Brush.verticalGradient(listOf(if (selected) Color(0xFFDCE9EB) else Color(0xFFFAF7F1), Color(0xFFF2EDE6)))
    }
    return Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(base, accent, if (selected) .34f else .12f), base))
}

internal fun hayalOutline(theme: AppTheme, active: Boolean = false): Color =
    if(theme.isSignatureTheme()) (if(active) homeFocus(theme) else if(theme.id == "midnight") Color(0xFF8798AB) else theme.border1).copy(alpha=if(active) .92f else .24f) else homeCardOutline(theme).copy(alpha = if (active) .95f else .45f)

/** Saturated but matte connected ribbon; distinct from neutral panels. */
internal fun hayalRibbonBrush(theme: AppTheme, accent: Color, active: Boolean, video: Boolean = false): Brush {
    val base = hayalSurface(theme, video = true)
    if (theme.isSignatureTheme()) { val ribbonBase = if(theme.id == "midnight") Color(0xFF182B3B) else if(theme.light || video) Color(0xFF1D3248) else theme.panelFill; return Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.lerp(ribbonBase,accent,if(active) .76f else .50f),androidx.compose.ui.graphics.lerp(ribbonBase,accent,if(active) .64f else .43f))) }
    if (theme.isArtReferenceTheme()) return hayalSurfaceBrush(theme, selected = active, video = video)
    return Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(base, accent, if (active) .86f else .69f), androidx.compose.ui.graphics.lerp(base, accent, if (active) .68f else .47f)))
}

@Composable
internal fun ArtMaterialScope(theme: AppTheme, video: Boolean, content: @Composable () -> Unit) {
    if (theme.isSignatureTheme()) {
        val scheme = if (theme.light && !video) androidx.compose.material3.lightColorScheme(primary=homeFocus(theme),onPrimary=Color.White,secondary=theme.hues.c,onSecondary=Color.White,background=tvThemeBackground(theme.id).base,onBackground=homeInk(theme),surface=homePanel(theme),onSurface=homeInk(theme),surfaceVariant=tvThemeBackground(theme.id).base,onSurfaceVariant=homeMuted(theme),outline=homeCardOutline(theme),outlineVariant=theme.border2)
        else androidx.compose.material3.darkColorScheme(primary=if(theme.light) Color(0xFFB8DCF5) else homeFocus(theme),onPrimary=Color(0xFF102332),secondary=theme.hues.c,onSecondary=Color(0xFF192331),background=if(video) Color.Black else tvThemeBackground(theme.id).base,onBackground=if(video) Color.White else homeInk(theme),surface=hayalSurface(theme,video),onSurface=if(video) Color.White else homeInk(theme),surfaceVariant=hayalSurface(theme,video),onSurfaceVariant=if(video) Color(0xFFD0DCE7) else homeMuted(theme),outline=homeCardOutline(theme),outlineVariant=theme.border2)
        androidx.compose.material3.MaterialTheme(colorScheme=scheme,content=content)
        return
    }
    if (!theme.isArtReferenceTheme()) { content(); return }
    val scheme = if (video) androidx.compose.material3.darkColorScheme(
        primary = if (theme.isParchmentTheme()) Color(0xFFEBC88B) else Color(0xFFBDDDE8),
        onPrimary = if (theme.isParchmentTheme()) Color(0xFF3C291C) else Color(0xFF102D45),
        secondary = theme.hues.a, background = Color.Black, onBackground = Color.White,
        surface = hayalSurface(theme, video = true), onSurface = Color.White,
        surfaceVariant = hayalSurface(theme, video = true), onSurfaceVariant = Color(0xFFE1E7E9),
        outline = homeCardOutline(theme)
    ) else androidx.compose.material3.lightColorScheme(
        primary = homeFocus(theme), onPrimary = Color.White,
        secondary = theme.hues.c, onSecondary = Color.White,
        primaryContainer = theme.hues.b, onPrimaryContainer = homeInk(theme),
        secondaryContainer = homePanel(theme), onSecondaryContainer = homeInk(theme),
        background = tvThemeBackground(theme.id).base, onBackground = homeInk(theme),
        surface = homePanel(theme), onSurface = homeInk(theme),
        surfaceVariant = theme.hues.b, onSurfaceVariant = homeMuted(theme),
        outline = homeCardOutline(theme), outlineVariant = homeCardOutline(theme).copy(alpha=.45f)
    )
    val original = androidx.compose.material3.MaterialTheme.typography
    val font = artTitleFont(theme)
    androidx.compose.material3.MaterialTheme(colorScheme = scheme, typography = original.copy(
        headlineLarge = original.headlineLarge.copy(fontFamily = font),
        headlineMedium = original.headlineMedium.copy(fontFamily = font),
        headlineSmall = original.headlineSmall.copy(fontFamily = font),
        titleLarge = original.titleLarge.copy(fontFamily = font),
        titleMedium = original.titleMedium.copy(fontFamily = font)
    ), content = content)
}
