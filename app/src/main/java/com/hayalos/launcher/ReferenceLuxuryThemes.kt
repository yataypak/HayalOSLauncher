package com.hayalos.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

@Composable
private fun ReferenceLuxuryBackdrop(noir: Boolean, overrideBrush: Brush? = null) {
    Canvas(Modifier.fillMaxSize()) {
        if (overrideBrush != null) {
            drawRect(overrideBrush)
        } else if (!noir) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF010817), Color(0xFF062B59), Color(0xFF020A18))))
            val earthCenter = Offset(size.width * .78f, size.height * 1.12f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF8CE5FF), Color(0xFF176CB2), Color(0xFF06152E)), center = earthCenter, radius = size.height * .72f), size.height * .72f, earthCenter)
            drawCircle(Brush.radialGradient(listOf(Color(0x6637C9FF), Color.Transparent), center = Offset(size.width * .55f, size.height * .88f), radius = size.height * .82f), size.height * .82f, Offset(size.width * .55f, size.height * .88f))
            // Atmosferik mavi aurora ve ufuk par yumuşak ışık katmanları.
            drawCircle(Brush.radialGradient(listOf(Color(0x443DBEFF), Color(0x223A8DFF), Color.Transparent), center = Offset(size.width * .18f, size.height * .28f), radius = size.width * .52f), size.width * .52f, Offset(size.width * .18f, size.height * .28f))
            drawCircle(Brush.radialGradient(listOf(Color(0x5545D9FF), Color.Transparent), center = Offset(size.width * .78f, size.height * .72f), radius = size.width * .38f), size.width * .38f, Offset(size.width * .78f, size.height * .72f))
            for (i in 0..42) {
                val x = size.width * ((i * 37 % 101) / 101f)
                val y = size.height * ((i * 19 % 83) / 100f)
                drawCircle(Color.White.copy(alpha = if (i % 4 == 0) .75f else .35f), if (i % 5 == 0) 2.1f else 1.1f, Offset(x, y))
            }
            val horizon = Path().apply { moveTo(0f, size.height * .78f); quadraticTo(size.width * .54f, size.height * .54f, size.width, size.height * .72f) }
            drawPath(horizon, Color(0xFF8FEAFF).copy(alpha = .7f), style = Stroke(width = 2.2f))
            drawPath(horizon, Color(0x5537C9FF), style = Stroke(width = 9f))
            drawLine(Color(0x44B8F2FF), Offset(size.width * .08f, size.height * .76f), Offset(size.width * .91f, size.height * .69f), strokeWidth = 1.1f)
        } else {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF050505), Color(0xFF211608), Color(0xFF070605))))
            val glow = Offset(size.width * .73f, size.height * .46f)
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFD477), Color(0x1AFFB52E), Color.Transparent), center = glow, radius = size.width * .55f), size.width * .55f, glow)
            drawCircle(Color(0xFFFFE5A8).copy(alpha = .78f), size.height * .075f, Offset(size.width * .82f, size.height * .20f))
            drawCircle(Color(0xFF211608), size.height * .071f, Offset(size.width * .845f, size.height * .18f))
            // Ay çevresinden şehre yayılan ince altın ışık huzmeleri.
            val beamOrigin = Offset(size.width * .82f, size.height * .20f)
            listOf(.18f, .34f, .52f, .69f, .86f).forEachIndexed { i, endX ->
                drawLine(Color(0x18FFD477), beamOrigin, Offset(size.width * endX, size.height * (.72f + (i % 2) * .08f)), strokeWidth = if (i % 2 == 0) 2.2f else 1.2f)
            }
            val cityBase = size.height * .86f
            val widths = listOf(.035f,.045f,.028f,.06f,.04f,.032f,.055f,.03f,.05f,.04f,.03f,.06f,.035f)
            var x = 0f
            widths.forEachIndexed { i, w ->
                val h = size.height * (.12f + ((i * 17) % 19) / 100f)
                drawRect(Color(0xFF090806), Offset(x, cityBase-h), androidx.compose.ui.geometry.Size(size.width*w, h))
                for (row in 0..3) for (col in 0..1) {
                    drawRect(Color(0xFFFFD477).copy(alpha=.55f), Offset(x+size.width*w*(.2f+col*.42f), cityBase-h+8f+row*9f), androidx.compose.ui.geometry.Size(2.5f,3.5f))
                }
                x += size.width*w
            }
            val mosque = Path().apply { moveTo(size.width*.30f, cityBase); lineTo(size.width*.30f, cityBase-size.height*.10f); quadraticTo(size.width*.39f, cityBase-size.height*.22f, size.width*.48f, cityBase-size.height*.10f); lineTo(size.width*.48f, cityBase); close() }
            drawPath(mosque, Color(0xFF080706))
            drawOval(Color(0xFF080706), topLeft = Offset(size.width*.34f, cityBase-size.height*.22f), size = androidx.compose.ui.geometry.Size(size.width*.10f, size.height*.08f))
            drawOval(Color(0xFF080706), topLeft = Offset(size.width*.39f, cityBase-size.height*.26f), size = androidx.compose.ui.geometry.Size(size.width*.08f, size.height*.09f))
            for (mx in listOf(.285f,.495f,.365f,.455f)) { val top = if (mx == .365f || mx == .455f) cityBase-size.height*.34f else cityBase-size.height*.27f; drawLine(Color(0xFF090806), Offset(size.width*mx, cityBase), Offset(size.width*mx, top), strokeWidth = size.width*.004f); drawLine(Color(0xFFFFD477).copy(alpha=.55f), Offset(size.width*mx, top), Offset(size.width*mx, top-size.height*.035f), strokeWidth = size.width*.0018f) }
            val arc = Path().apply { moveTo(size.width*.08f,size.height*.94f); cubicTo(size.width*.3f,size.height*.38f,size.width*.72f,size.height*.34f,size.width*.98f,size.height*.84f) }
            drawPath(arc, Color(0xFFFFD477).copy(alpha=.4f), style=Stroke(width=2.4f))
            val arc2 = Path().apply { moveTo(size.width*.2f,size.height); cubicTo(size.width*.4f,size.height*.58f,size.width*.8f,size.height*.5f,size.width,size.height*.91f) }
            drawPath(arc2, Color(0xFFFFE7A3).copy(alpha=.2f), style=Stroke(width=1.4f))
            // Boğaz köprüsü ve su üzerindeki altın yansımalar.
            val bridgeY = size.height * .73f
            drawLine(Color(0x99FFD477), Offset(size.width * .06f, bridgeY), Offset(size.width * .94f, bridgeY), strokeWidth = 1.8f)
            drawLine(Color(0x66FFD477), Offset(size.width * .28f, bridgeY), Offset(size.width * .28f, bridgeY - size.height * .18f), strokeWidth = 1.5f)
            drawLine(Color(0x66FFD477), Offset(size.width * .72f, bridgeY), Offset(size.width * .72f, bridgeY - size.height * .18f), strokeWidth = 1.5f)
            for (i in 0..10) {
                val t = i / 10f
                val leftX = size.width * (.28f + t * .044f)
                val rightX = size.width * (.72f - t * .044f)
                drawLine(Color(0x44FFD477), Offset(leftX, bridgeY - size.height * .18f * (1f - t)), Offset(leftX, bridgeY), strokeWidth = 1f)
                drawLine(Color(0x44FFD477), Offset(rightX, bridgeY - size.height * .18f * t), Offset(rightX, bridgeY), strokeWidth = 1f)
            }
            for (i in 0..16) {
                val rx = size.width * ((i * 23 % 97) / 100f)
                val rw = size.width * (.012f + (i % 3) * .008f)
                val ry = size.height * (.89f + (i % 3) * .018f)
                drawLine(Color(0x55FFD477), Offset(rx, ry), Offset(rx + rw, ry), strokeWidth = 1.2f)
            }
        }
    }
}

@Composable
private fun ReferenceLuxuryHome(ui: UiCtx, noir: Boolean) {
    val c = ui.cfg
    val accent = if (noir) Color(0xFFFFD477) else Color(0xFF43C9FF)
    val accentSoft = if (noir) Color(0xFFFFE8B0) else Color(0xFFBCEEFF)
    val base = if (noir) Color(0xFF090806) else Color(0xFF04152C)
    val panel = if (noir) Color(0xD916120B) else Color(0xB8072446)
    val border = accent.copy(alpha = if (noir) .74f else .72f)
    val glassBrush = Brush.verticalGradient(
        if (noir) listOf(Color(0xE61D170E), Color(0xC6100D08), Color(0xE6090806))
        else listOf(Color(0xD91A527A), Color(0xB8092C50), Color(0xE604172D))
    )
    val glassEdgeBrush = Brush.linearGradient(
        if (noir) listOf(Color(0xFFFFE6A3), Color(0x66C28B36), Color(0xFFFFD477))
        else listOf(Color(0xFFBCEEFF), Color(0x5537A9E6), Color(0xFF43C9FF))
    )
    var showQuickSettings by remember { mutableStateOf(false) }
    var appearanceTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val themeId = if (noir) "noir-luxe" else "aether-glass"
    val appearanceContext = LocalContext.current
    val searchElementAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "top.search", defaultRadius = 3)
    val quickElementAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "top.quick-settings")
    val searchShape = RoundedCornerShape((searchElementAppearance.radius.coerceIn(0, 5) * 4).dp)
    val quickShape = RoundedCornerShape((quickElementAppearance.radius.coerceIn(0, 5) * 4).dp)
    val backgroundAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "background.main")
    val backgroundOverride = when {
        backgroundAppearance.backgroundPack > 0 -> themeElementBackgroundBrush(backgroundAppearance, Color(backgroundAppearance.background), accent)
        backgroundAppearance.background != 0x332A3548 -> Brush.linearGradient(listOf(Color(backgroundAppearance.background), Color(backgroundAppearance.background)))
        else -> null
    }
    var selectedNav by remember { mutableStateOf(0) }
    var selectedCategory by remember { mutableStateOf(0) }
    val apps = remember(ui.favorites, ui.top, ui.recents, ui.apps) {
        (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(12)
    }
    val heroAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "hero.banner", defaultRadius = 4)
    val heroShape = if (heroAppearance.radius != 4) RoundedCornerShape((heroAppearance.radius.coerceIn(0, 5) * 4).dp) else RoundedCornerShape(16.dp)
    val nav = listOf(
        Triple("⌂", "Ana Ekran", "home"),
        Triple("▦", "Uygulamalar", "apps"),
        Triple("🎮", "Oyunlar", "games"),
        Triple("▣", "Filmler & Diziler", "iptv"),
        Triple("▻", "TV Canlı Yayın", "haytv"),
        Triple("⚙", "Ayarlar", "settings"),
        Triple("◈", "Profil", "settings")
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(base)) {
        ReferenceLuxuryBackdrop(noir, backgroundOverride)
        Box(Modifier.fillMaxSize().pointerInput(themeId) {
            detectTapGestures(onLongPress = { appearanceTarget = "background.main" to "Ana sayfa arka planı" })
        })
        val portrait = maxHeight > maxWidth * 1.08f
        val narrowLandscape = !portrait && maxWidth < 850.dp
        val compact = maxWidth < 850.dp || maxHeight < 520.dp
        val sideWidth = when { portrait -> 42.dp; narrowLandscape -> 88.dp; compact -> 116.dp; else -> 166.dp }
        val rightWidth = when { portrait -> 132.dp; narrowLandscape -> 126.dp; compact -> 148.dp; else -> 218.dp }
        Row(Modifier.fillMaxSize().padding(if (compact) 6.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
            Column(Modifier.width(sideWidth).fillMaxHeight().focusGroup().clip(RoundedCornerShape(18.dp))
                .background(glassBrush).border(1.dp, glassEdgeBrush, RoundedCornerShape(18.dp)).padding(if (compact) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!portrait) HLogo(if (compact) 26.dp else 38.dp)
                    if (!portrait) Column {
                        Text("HAYALOS", color = Color.White, fontSize = if (compact) 8.sp else 11.sp, fontWeight = FontWeight.Black)
                        Text("LAUNCHER", color = accentSoft, fontSize = 7.sp, letterSpacing = 1.2.sp)
                    } else Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { HLogo(25.dp) }
                }
                Spacer(Modifier.height(4.dp))
                nav.forEachIndexed { index, item ->
                    val elementId = "nav.${item.third}"
                    val navAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, elementId)
                    val navShape = RoundedCornerShape((navAppearance.radius.coerceIn(0, 5) * 4).dp)
                    FocusBox(
                        Modifier.fillMaxWidth().weight(1f, fill = false).then(themeElementMotion(navAppearance)).then(themeElementSizeScale(navAppearance)),
                        navShape,
                        selected = index == selectedNav,
                        showFocusBorder = false,
                        onLongClick = { appearanceTarget = elementId to item.second },
                        onClick = { selectedNav = index; ui.go(item.third) }
                    ) { focused ->
                        val baseBrush = if (navAppearance.background != 0x332A3548) {
                            themeElementBackgroundBrush(navAppearance, Color(navAppearance.background), accent)
                        } else Brush.horizontalGradient(
                            if (focused) listOf(accent.copy(alpha = .38f), accent.copy(alpha = .14f), Color.Transparent)
                            else if (index == selectedNav) listOf(accent.copy(alpha = .25f), accent.copy(alpha = .09f), Color.Transparent)
                            else listOf(Color.White.copy(alpha = .035f), Color.Transparent)
                        )
                        Row(Modifier.fillMaxSize().clip(navShape)
                            .background(baseBrush)
                            .border(
                                if (focused) 1.5.dp else if (index == selectedNav) 1.dp else .3.dp,
                                if (navAppearance.border != 0x667E9AB8) Color(navAppearance.border)
                                else if (focused) accentSoft else if (index == selectedNav) accent.copy(alpha = .9f) else Color.White.copy(alpha = .10f),
                                navShape
                            )
                            .padding(horizontal = if (portrait) 2.dp else 7.dp, vertical = if (compact) 6.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (portrait) 0.dp else 7.dp)) {
                            Box(
                                Modifier.size(if (portrait) 20.dp else if (compact) 25.dp else 30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accent.copy(alpha = if (focused) .24f else if (index == selectedNav) .16f else .035f))
                                    .border(.6.dp, accent.copy(alpha = if (focused) .72f else if (index == selectedNav) .42f else .08f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(item.first,
                                    color = themeElementIconTint(navAppearance, if (focused) Color.White else accentSoft, accent),
                                    fontSize = if (compact) 12.sp else 17.sp)
                            }
                            if (!portrait) Text(item.second,
                                color = if (navAppearance.foreground != 0xFFFFFFFF.toInt()) Color(navAppearance.foreground) else if (focused) Color.White else Color.White.copy(alpha = if (index == selectedNav) 1f else .78f),
                                fontSize = if (compact) 8.sp else 10.sp,
                                fontFamily = themeElementFontFamily(navAppearance),
                                fontWeight = if (focused || index == selectedNav) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (!portrait) Row(Modifier.fillMaxWidth()
                    .pointerInput(themeId) { detectTapGestures(onLongPress = { appearanceTarget = "profile.card" to "Profil kartı" }) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = .20f), Color.White.copy(alpha = .045f))))
                    .border(.7.dp, accent.copy(alpha = .38f), RoundedCornerShape(20.dp))
                    .padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(27.dp).clip(RoundedCornerShape(50)).background(Brush.linearGradient(listOf(accent, accent.copy(alpha = .35f)))), contentAlignment = Alignment.Center) {
                        Text("M", color = base, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("Ana Kullanıcı", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                        Text("Profil", color = accentSoft, fontSize = 7.sp)
                    }
                } else Box(Modifier.fillMaxWidth().padding(top = 4.dp)
                    .pointerInput(themeId) { detectTapGestures(onLongPress = { appearanceTarget = "profile.card" to "Profil kartı" }) },
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(25.dp).clip(RoundedCornerShape(50)).background(Brush.linearGradient(listOf(accent, accent.copy(alpha = .35f)))).border(1.dp, accentSoft.copy(alpha = .8f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                        Text("M", color = base, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().focusGroup(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)) {
                Row(Modifier.fillMaxWidth().height(if (portrait) 32.dp else if (compact) 38.dp else 48.dp).focusGroup(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (portrait) 4.dp else 10.dp)) {
                    FocusBox(Modifier.weight(1f).fillMaxHeight().then(themeElementMotion(searchElementAppearance)).then(themeElementSizeScale(searchElementAppearance)), searchShape,
                        onLongClick = { appearanceTarget = "top.search" to "Arama" },
                        onClick = { ui.go("search") }) { focused ->
                        val searchBase = if (searchElementAppearance.background != 0x332A3548) Color(searchElementAppearance.background) else panel
                        val searchBrush = if (searchElementAppearance.backgroundPack > 0) themeElementBackgroundBrush(searchElementAppearance, searchBase, accent)
                            else Brush.horizontalGradient(if (focused) listOf(accent.copy(alpha = .28f), accent.copy(alpha = .12f), searchBase)
                                else listOf(searchBase.copy(alpha = .72f), searchBase.copy(alpha = .42f)))
                        Row(
                            Modifier.fillMaxSize().clip(searchShape)
                                .background(searchBrush, searchShape)
                                .border(if (focused) 1.5.dp else .8.dp,
                                    if (searchElementAppearance.border != 0x667E9AB8) Color(searchElementAppearance.border) else if (focused) accentSoft else border.copy(alpha = .68f), searchShape)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⌕", color = themeElementIconTint(searchElementAppearance, if (focused) Color.White else accent, accent), fontSize = if (portrait) 17.sp else 22.sp)
                            if (!portrait) {
                                Spacer(Modifier.width(7.dp))
                                Text("Uygulama, film veya içerik ara...", color = if (searchElementAppearance.foreground != 0xFFFFFFFF.toInt()) Color(searchElementAppearance.foreground) else Color.White.copy(alpha = if (focused) 1f else .82f),
                                    fontSize = 11.sp, fontFamily = themeElementFontFamily(searchElementAppearance), maxLines = 1)
                                Spacer(Modifier.weight(1f))
                                Text("🎙", color = if (focused) Color.White else accentSoft, fontSize = 13.sp)
                            }
                        }
                    }
                    if (c.wClock.value) {
                        val clockAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "top.clock")
                        val clockShape = RoundedCornerShape((clockAppearance.radius.coerceIn(0, 5) * 4).dp)
                        FocusBox(
                            Modifier.fillMaxHeight().then(themeElementMotion(clockAppearance)).then(themeElementSizeScale(clockAppearance)),
                            clockShape,
                            showFocusBorder = false,
                            onLongClick = { appearanceTarget = "top.clock" to "Saat ve tarih" },
                            onClick = {}
                        ) { focused ->
                            val clockBase = if (clockAppearance.background != 0x332A3548) Color(clockAppearance.background) else panel
                            Box(
                                Modifier.fillMaxSize().clip(clockShape)
                                    .background(if (clockAppearance.backgroundPack > 0) themeElementBackgroundBrush(clockAppearance, clockBase, accent) else glassBrush, clockShape)
                                    .border(if (clockAppearance.border != 0x667E9AB8) 1.dp else .8.dp,
                                        if (clockAppearance.border != 0x667E9AB8) Color(clockAppearance.border) else if (focused) accentSoft else glassEdgeBrush, clockShape)
                                    .padding(horizontal = if (compact) 8.dp else 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ClockBlock(ui, if (compact) 15.sp else 21.sp, dateSize = 8.sp)
                            }
                        }
                    }
                    FocusBox(Modifier.size(if (portrait) 28.dp else if (compact) 32.dp else 40.dp).then(themeElementMotion(quickElementAppearance)).then(themeElementSizeScale(quickElementAppearance)), quickShape,
                        onLongClick = { appearanceTarget = "top.quick-settings" to "Hızlı ayarlar" },
                        onClick = { showQuickSettings = true }) { focused ->
                        val quickBase = if (quickElementAppearance.background != 0x332A3548) Color(quickElementAppearance.background) else panel
                        Box(
                            Modifier.fillMaxSize().clip(quickShape)
                                .background(if (quickElementAppearance.backgroundPack > 0) themeElementBackgroundBrush(quickElementAppearance, quickBase, accent) else Brush.linearGradient(listOf(if (focused) accent.copy(alpha = .28f) else quickBase, quickBase)), quickShape)
                                .border(if (focused) 1.6.dp else 1.dp, if (quickElementAppearance.border != 0x667E9AB8) Color(quickElementAppearance.border) else if (focused) accentSoft else border.copy(alpha = .65f), quickShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⚙", color = themeElementIconTint(quickElementAppearance, if (focused) Color.White else accentSoft, accent), fontSize = if (compact) 14.sp else 17.sp)
                        }
                    }
                    Box(
                        Modifier.fillMaxHeight().clip(RoundedCornerShape(14.dp))
                            .background(glassBrush)
                            .border(.8.dp, glassEdgeBrush, RoundedCornerShape(14.dp))
                            .padding(horizontal = if (compact) 7.dp else 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        StatusIcons(ui, accent, compact = portrait || narrowLandscape, onLongClick = { key ->
                            appearanceTarget = "top.$key" to when (key) {
                                "wifi" -> "Wi-Fi"
                                "bluetooth" -> "Bluetooth"
                                "sound" -> "Ses"
                                "notifications" -> "Bildirimler"
                                else -> key
                            }
                        })
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        val heroBase = if (heroAppearance.background != 0x332A3548) Color(heroAppearance.background) else panel
                        val heroBrush = when {
                            heroAppearance.backgroundPack > 0 -> themeElementBackgroundBrush(heroAppearance, heroBase, accent)
                            heroAppearance.background != 0x332A3548 -> Brush.linearGradient(listOf(heroBase, heroBase.copy(alpha = .86f)))
                            else -> Brush.linearGradient(if (noir) listOf(Color(0xEE38260F), Color(0xBB1A1209), Color(0xEE080706))
                                else listOf(Color(0xCC17649A), Color(0x8836A5E8), Color(0xEE03142D)))
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().then(themeElementMotion(heroAppearance)).then(themeElementSizeScale(heroAppearance))
                            .clip(heroShape)
                            .pointerInput(themeId) { detectTapGestures(onLongPress = { appearanceTarget = "hero.banner" to "Karşılama bannerı" }) }
                            .background(heroBrush, heroShape)
                            .border(1.2.dp, if (heroAppearance.border != 0x667E9AB8) Color(heroAppearance.border) else glassEdgeBrush, heroShape)
                            .padding(if (compact) 12.dp else 22.dp)) {
                            // Banner yüzeyinde temaya özel ışık katmanları; içerik ve tıklama alanları korunur.
                            Box(
                                Modifier.align(Alignment.TopStart).fillMaxWidth(.72f).fillMaxHeight()
                                    .background(Brush.radialGradient(
                                        listOf(accent.copy(alpha = if (noir) .22f else .25f), accent.copy(alpha = .07f), Color.Transparent),
                                        center = Offset.Zero, radius = 520f
                                    ))
                            )
                            Box(
                                Modifier.align(Alignment.BottomEnd).fillMaxWidth(.58f).fillMaxHeight(.62f)
                                    .background(Brush.radialGradient(
                                        listOf(accent.copy(alpha = .16f), Color.Transparent),
                                        center = Offset(300f, 300f), radius = 420f
                                    ))
                            )
                            Box(
                                Modifier.align(Alignment.CenterStart).padding(vertical = 14.dp).width(2.dp).fillMaxHeight(.62f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, accentSoft.copy(alpha = .9f), accent.copy(alpha = .2f), Color.Transparent)))
                            )
                            // Temaya özel banner imzası: fotoğraf kullanmadan referanstaki ışıklı çerçeve hissini güçlendirir.
                            Box(
                                Modifier.align(Alignment.TopEnd)
                                    .padding(if (compact) 8.dp else 16.dp)
                                    .size(if (portrait) 38.dp else if (compact) 62.dp else 104.dp)
                                    .border(1.dp, accent.copy(alpha = .42f), RoundedCornerShape(50))
                                    .padding(if (portrait) 5.dp else 9.dp)
                                    .border(.7.dp, accentSoft.copy(alpha = .25f), RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (noir) "N° 01" else "A • 01", color = accentSoft.copy(alpha = .72f),
                                    fontSize = if (portrait) 6.sp else if (compact) 8.sp else 11.sp,
                                    fontWeight = FontWeight.Light, letterSpacing = 1.2.sp)
                            }
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                                Text(if (noir) "" else "♛", color = accent, fontSize = if (portrait) 5.sp else 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                Spacer(Modifier.height(if (portrait) 3.dp else if (compact) 6.dp else 10.dp))
                                Text(
                                    "Hoş Geldiniz",
                                    color = accentSoft,
                                    fontSize = if (portrait) 13.sp else if (compact) 23.sp else 36.sp,
                                    fontWeight = FontWeight.Light,
                                    lineHeight = if (portrait) 15.sp else if (compact) 27.sp else 41.sp,
                                    letterSpacing = if (noir) .15.sp else .35.sp
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    if (noir) "Daha fazlasını keşfedin,\nHayalOS dünyasında kaybolun..." else "HayalOS ile eğlencenin\nve keşfin yeni dünyasına adım atın...",
                                    color = Color.White.copy(alpha = .9f),
                                    fontSize = if (portrait) 6.sp else if (compact) 9.sp else 12.sp,
                                    lineHeight = if (portrait) 8.sp else if (compact) 12.sp else 16.sp,
                                    maxLines = 2
                                )
                                Spacer(Modifier.height(if (portrait) 5.dp else 12.dp))
                                FocusBox(Modifier.width(if (portrait) 88.dp else if (compact) 104.dp else 142.dp).height(if (portrait) 26.dp else if (compact) 30.dp else 38.dp), RoundedCornerShape(20.dp), onClick = { ui.goApps("Tümü") }) { focused ->
                                    Box(
                                        Modifier.fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    if (focused) listOf(accent.copy(alpha = .62f), accent.copy(alpha = .28f))
                                                    else listOf(accent.copy(alpha = .28f), accent.copy(alpha = .10f))
                                                ), RoundedCornerShape(20.dp)
                                            )
                                            .border(if (focused) 1.5.dp else .8.dp, accent.copy(alpha = if (focused) 1f else .72f), RoundedCornerShape(20.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (focused) "✦  KEŞFET" else "▶  KEŞFET", color = Color.White,
                                            fontSize = if (portrait) 8.sp else 10.sp, fontWeight = FontWeight.Bold, letterSpacing = if (focused) 1.sp else .4.sp)
                                    }
                                }
                                Spacer(Modifier.height(if (portrait) 4.dp else if (compact) 7.dp else 11.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    repeat(5) { dot ->
                                        Box(Modifier.width(if (dot == 0) 18.dp else 5.dp).height(5.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (dot == 0) accent else Color.White.copy(alpha = .48f)))
                                    }
                                }
                            }
                        }
                        Column(Modifier.fillMaxWidth().height(if (portrait) 94.dp else if (compact) 104.dp else 132.dp).clip(RoundedCornerShape(14.dp))
                            .background(glassBrush).border(1.dp, glassEdgeBrush, RoundedCornerShape(14.dp)).padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (portrait) "▦  APPLER" else "▦  UYGULAMALAR", color = accent, fontSize = if (portrait) 7.sp else 9.sp, fontWeight = FontWeight.Bold, letterSpacing = if (portrait) .4.sp else 1.sp, maxLines = 1)
                                Spacer(Modifier.weight(1f))
                                FocusBox(
                                    Modifier.width(if (compact) 62.dp else 78.dp).height(if (compact) 22.dp else 26.dp),
                                    RoundedCornerShape(10.dp),
                                    onClick = { ui.goApps("Tümü") }
                                ) { focused ->
                                    Box(
                                        Modifier.fillMaxSize()
                                            .background(accent.copy(alpha = if (focused) .24f else .08f), RoundedCornerShape(10.dp))
                                            .border(if (focused) 1.dp else .5.dp, accent.copy(alpha = if (focused) .95f else .42f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (portrait) "Tümü ›" else "Tümünü gör  ›", color = if (focused) Color.White else accentSoft,
                                            fontSize = if (portrait) 6.sp else if (compact) 6.sp else 8.sp, fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                    }
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(if (portrait) 5.dp else if (compact) 6.dp else 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                FocusBox(Modifier.width(if (portrait) 48.dp else if (compact) 70.dp else 94.dp).fillMaxHeight(), RoundedCornerShape(10.dp), onClick = { ui.goApps("Tümü") }) {
                                    Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(accent.copy(alpha = .28f), accent.copy(alpha = .08f))))
                                        .border(1.dp, accent.copy(alpha = .65f), RoundedCornerShape(10.dp)).padding(5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text("▦", color = accentSoft, fontSize = if (portrait) 20.sp else if (compact) 22.sp else 28.sp, fontWeight = FontWeight.Bold)
                                        Text("TÜM UYGULAMALAR", color = Color.White, fontSize = if (portrait) 6.sp else if (compact) 6.sp else 8.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                                        Text(if (portrait) "${apps.size}" else "${apps.size} uygulama  ›", color = accentSoft, fontSize = if (portrait) 6.sp else 6.sp, maxLines = 1)
                                    }
                                }
                                if (apps.isEmpty()) {
                                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                        Text("Yüklü uygulamalar burada görünecek.", color = Color.White.copy(alpha = .65f), fontSize = 9.sp)
                                    }
                                } else LazyRow(Modifier.weight(1f).focusGroup(), horizontalArrangement = Arrangement.spacedBy(if (portrait) 5.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, contentPadding = PaddingValues(horizontal = 3.dp)) {
                                    items(apps, key = { it.pkg }) { app ->
                                        AppTile(
                                            app, ui,
                                            if (portrait) 34.dp else if (compact) 42.dp else 54.dp,
                                            focusScaleFactor = 1.07f,
                                            shapeKind = 2,
                                            labelSize = if (portrait) 6.sp else if (compact) 7.sp else 9.sp,
                                            labelColorOverride = Color.White,
                                            tileAccentOverride = accent,
                                            onLongClick = { appearanceTarget = "app.${app.pkg}" to app.label }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Column(Modifier.width(rightWidth).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 9.dp)) {
                        if (c.wWeather.value) {
                            val weatherAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "panel.weather")
                            val weatherShape = RoundedCornerShape((weatherAppearance.radius.coerceIn(0, 5) * 4).dp)
                            FocusBox(Modifier.weight(if (portrait) 0.82f else 0.92f).fillMaxWidth().then(themeElementMotion(weatherAppearance)).then(themeElementSizeScale(weatherAppearance)),
                                weatherShape, showFocusBorder = false,
                                onLongClick = { appearanceTarget = "panel.weather" to "Hava durumu paneli" }, onClick = {}) { focused ->
                                val weatherBase = if (weatherAppearance.background != 0x332A3548) Color(weatherAppearance.background) else panel
                                Box(Modifier.fillMaxSize().clip(weatherShape)
                                    .background(if (weatherAppearance.backgroundPack > 0) themeElementBackgroundBrush(weatherAppearance, weatherBase, accent) else glassBrush, weatherShape)
                                    .border(if (weatherAppearance.border != 0x667E9AB8) 1.dp else if (focused) 1.4.dp else 1.dp,
                                        if (weatherAppearance.border != 0x667E9AB8) Color(weatherAppearance.border) else if (focused) accentSoft else glassEdgeBrush, weatherShape).padding(3.dp)) {
                                    WeatherPanel(ui, Modifier.fillMaxSize(), forecast = true, accentOverride = accent)
                                    Box(Modifier.align(Alignment.CenterStart).padding(vertical = 9.dp).width(2.dp).fillMaxHeight(.72f)
                                        .clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(accentSoft.copy(alpha = .9f), accent.copy(alpha = .22f)))))
                                }
                            }
                        }
                        if (c.wPrayer.value) {
                            val prayerAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "panel.prayer")
                            val prayerShape = RoundedCornerShape((prayerAppearance.radius.coerceIn(0, 5) * 4).dp)
                            FocusBox(Modifier.weight(if (portrait) 1.08f else 1.08f).fillMaxWidth().then(themeElementMotion(prayerAppearance)).then(themeElementSizeScale(prayerAppearance)),
                                prayerShape, showFocusBorder = false,
                                onLongClick = { appearanceTarget = "panel.prayer" to "Namaz vakitleri paneli" }, onClick = {}) { focused ->
                                val prayerBase = if (prayerAppearance.background != 0x332A3548) Color(prayerAppearance.background) else panel
                                Box(Modifier.fillMaxSize().clip(prayerShape)
                                    .background(if (prayerAppearance.backgroundPack > 0) themeElementBackgroundBrush(prayerAppearance, prayerBase, accent) else glassBrush, prayerShape)
                                    .border(if (prayerAppearance.border != 0x667E9AB8) 1.dp else if (focused) 1.4.dp else 1.dp,
                                        if (prayerAppearance.border != 0x667E9AB8) Color(prayerAppearance.border) else if (focused) accentSoft else glassEdgeBrush, prayerShape).padding(3.dp)) {
                                    PrayerPanel(ui, Modifier.fillMaxSize(), accentOverride = accent)
                                    Box(Modifier.align(Alignment.CenterStart).padding(vertical = 9.dp).width(2.dp).fillMaxHeight(.72f)
                                        .clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(accentSoft.copy(alpha = .9f), accent.copy(alpha = .22f)))))
                                }
                            }
                        }
                        if (c.wMedia.value) {
                            val mediaAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, "panel.media")
                            val mediaShape = RoundedCornerShape((mediaAppearance.radius.coerceIn(0, 5) * 4).dp)
                            FocusBox(Modifier.weight(if (portrait) 0.72f else if (compact) 0.78f else 0.82f).fillMaxWidth().then(themeElementMotion(mediaAppearance)).then(themeElementSizeScale(mediaAppearance)),
                                mediaShape, showFocusBorder = false,
                                onLongClick = { appearanceTarget = "panel.media" to "Medya paneli" }, onClick = {}) { focused ->
                                val mediaBase = if (mediaAppearance.background != 0x332A3548) Color(mediaAppearance.background) else panel
                                Box(Modifier.fillMaxSize().clip(mediaShape)
                                    .background(if (mediaAppearance.backgroundPack > 0) themeElementBackgroundBrush(mediaAppearance, mediaBase, accent) else glassBrush, mediaShape)
                                    .border(if (mediaAppearance.border != 0x667E9AB8) 1.dp else if (focused) 1.4.dp else 1.dp,
                                        if (mediaAppearance.border != 0x667E9AB8) Color(mediaAppearance.border) else if (focused) accentSoft else glassEdgeBrush, mediaShape).padding(3.dp)) {
                                    MediaPanel(ui, Modifier.fillMaxSize(), accentOverride = accent)
                                    Box(Modifier.align(Alignment.CenterStart).padding(vertical = 7.dp).width(2.dp).fillMaxHeight(.72f)
                                        .clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(accentSoft.copy(alpha = .9f), accent.copy(alpha = .22f)))))
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(if (portrait) 36.dp else if (compact) 34.dp else 42.dp).focusGroup().clip(RoundedCornerShape(22.dp))
                    .background(glassBrush).border(1.dp, glassEdgeBrush, RoundedCornerShape(22.dp)).padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("✦  Tüm Uygulamalar", "◉  Son Kullanılan", "✧  Son Yüklenen", "🎮  Oyunlar", "▦  Kategoriler").forEachIndexed { index, label ->
                        val elementId = "bottom.category.$index"
                        val categoryAppearance = ThemeElementAppearancePrefs.get(appearanceContext, themeId, elementId)
                        val categoryShape = RoundedCornerShape((categoryAppearance.radius.coerceIn(0, 5) * 4).dp)
                        FocusBox(
                            Modifier.weight(1f).fillMaxHeight().padding(horizontal = 1.dp).then(themeElementMotion(categoryAppearance)).then(themeElementSizeScale(categoryAppearance)),
                            categoryShape,
                            selected = index == selectedCategory,
                            showFocusBorder = false,
                            onLongClick = { appearanceTarget = elementId to label },
                            onClick = { selectedCategory = index; when (index) { 0 -> ui.goApps("Tümü"); 1 -> ui.goApps("Son kullanılan"); 2 -> ui.goApps("Son yüklenen"); 3 -> ui.goApps("Oyun"); else -> ui.goApps("Tümü") } }
                        ) { focused ->
                            val categoryBase = if (categoryAppearance.background != 0x332A3548) Color(categoryAppearance.background) else accent
                            val categoryBrush = if (categoryAppearance.backgroundPack > 0) themeElementBackgroundBrush(categoryAppearance, categoryBase, accent)
                                else if (categoryAppearance.background != 0x332A3548) Brush.verticalGradient(listOf(categoryBase, categoryBase.copy(alpha = .82f)))
                                else Brush.verticalGradient(
                                    if (focused) listOf(accent.copy(alpha = .42f), accent.copy(alpha = .16f))
                                    else if (index == selectedCategory) listOf(accent.copy(alpha = .25f), accent.copy(alpha = .10f))
                                    else listOf(Color.White.copy(alpha = .045f), Color.Transparent)
                                )
                            Box(Modifier.fillMaxSize().clip(categoryShape).background(categoryBrush, categoryShape)
                                .border(
                                    if (focused) 1.4.dp else if (index == selectedCategory) 1.dp else .35.dp,
                                    if (categoryAppearance.border != 0x667E9AB8) Color(categoryAppearance.border)
                                    else if (focused) accent else if (index == selectedCategory) accent.copy(alpha = .82f) else Color.White.copy(alpha = .12f),
                                    categoryShape
                                ).padding(horizontal = 3.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(label,
                                        color = if (categoryAppearance.foreground != 0xFFFFFFFF.toInt()) Color(categoryAppearance.foreground) else if (index == selectedCategory || focused) accentSoft else Color.White.copy(alpha = .82f),
                                        fontSize = if (portrait) 7.sp else if (compact) 6.sp else 8.sp,
                                        fontFamily = themeElementFontFamily(categoryAppearance),
                                        fontWeight = if (index == selectedCategory || focused) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 2, lineHeight = if (compact) 7.sp else 9.sp)
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.width(if (focused) 22.dp else if (index == selectedCategory) 14.dp else 4.dp)
                                        .height(if (focused || index == selectedCategory) 2.dp else 1.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (focused || index == selectedCategory) accentSoft else Color.White.copy(alpha = .22f)))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showQuickSettings) QuickSettingsDialog(ui) { showQuickSettings = false }
        appearanceTarget?.let { (elementId, title) ->
            ThemeElementAppearanceDialog(
                themeId = themeId,
                elementId = elementId,
                title = title,
                onDismiss = { appearanceTarget = null }
            )
        }
    }
}

@Composable
fun AetherGlassReferenceHome(ui: UiCtx) = ReferenceLuxuryHome(ui, noir = false)

@Composable
fun NoirLuxeReferenceHome(ui: UiCtx) = ReferenceLuxuryHome(ui, noir = true)
