package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hayalos.launcher.service.HayalNotificationListener

/**
 * One consistent 16:9 TV home, replacing the old collection of phone-like theme layouts.
 * Navigation, spotlight, app rails, widgets and dock follow the remote-first TV Launcher pattern.
 */
@Composable
fun ReferenceTvHome(ui: UiCtx, theme: AppTheme) {
    HayalTvHome(ui, theme)
}


@Composable
private fun ActiveMediaRail(ui: UiCtx, mediaItems: List<MobileMediaContent>, compact: Boolean) {
    val context = LocalContext.current
    // Farklı medya uygulamaları aynı içerik kimliğini kullanabilir.
    // Kart kimliğini paket + içerik kimliğiyle oluştur ve listeyi tekilleştir.
    val uniqueMediaItems = mediaItems.distinctBy { it.packageName + "|" + it.id }
    if (uniqueMediaItems.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("ŞU AN İZLENENLER VE SON OYNATILANLAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            items(uniqueMediaItems, key = { "active-${it.packageName}-${it.id}" }) { item ->
                val app = ui.apps.firstOrNull { it.pkg == item.packageName }
                FocusBox(
                    Modifier.width(if (compact) 104.dp else 124.dp).height(if (compact) 132.dp else 150.dp),
                    RoundedCornerShape(12.dp),
                    onClick = {
                        if (app != null) ui.open(app) else runCatching {
                            context.packageManager.getLaunchIntentForPackage(item.packageName)?.let { context.startActivity(it) }
                        }
                    }
                ) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                        .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                        if (app != null) Image(app.icon, app.label, Modifier.align(Alignment.Center).size(38.dp))
                        val artwork: Any? = item.artBitmap ?: item.artUri.takeIf { it.isNotBlank() }
                        if (artwork != null) AsyncImage(model = artwork, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (item.playing) Text("ŞİMDİ OYNATIYOR", color = Color(0xFFFFD36F), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                            Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(item.appName, color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * HayalOS TV — tek, kumanda odaklı ana ekran mimarisi.
 * Eski tema ekranlarından bağımsız yeni yerleşim: geniş spotlight,
 * sağ hızlı erişim paneli ve altta uygulama rafı.
 */
@Composable
private fun IptvCatalogRail(
    ui: UiCtx,
    catalog: List<IptvHomeItem>,
    kind: String,
    heading: String,
    compact: Boolean
) {
    // Bazı IPTV listeleri aynı kanal/film kimliğini birden fazla kez yayınlayabilir.
    // LazyRow anahtarları benzersiz olmalı; aksi halde Compose çalışma anında çöker.
    val entries = catalog.asSequence()
        .filter { it.kind == kind }
        .distinctBy { it.sourceId + "|" + it.id }
        .take(40)
        .toList()
    if (entries.isEmpty()) return
    val poster = kind == "movie" || kind == "series"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(heading, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            items(entries, key = { "iptv-${it.sourceId}-${it.id}" }) { entry ->
                FocusBox(
                    Modifier.width(if (poster) if (compact) 88.dp else 104.dp else if (compact) 118.dp else 138.dp)
                        .height(if (poster) if (compact) 122.dp else 142.dp else if (compact) 82.dp else 94.dp),
                    RoundedCornerShape(11.dp),
                    onClick = { ui.go("iptv") }
                ) { focused ->
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                        .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(11.dp))) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(if (kind == "live") "CANLI TV" else "HAYALOS", color = Color(0xFF9EACC0), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        if (entry.logo.isNotBlank()) {
                            AsyncImage(
                                model = entry.logo,
                                contentDescription = entry.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = if (poster) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit
                            )
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(entry.group.ifBlank { entry.sourceName }, color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublishedContentRail(ui: UiCtx, compact: Boolean) {
    val context = LocalContext.current
    val mobile = !context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    var programs by remember { mutableStateOf(emptyList<TvContentItem>()) }
    var mobileItems by remember { mutableStateOf(emptyList<MobileMediaContent>()) }
    var iptvCatalog by remember { mutableStateOf(emptyList<IptvHomeItem>()) }
    var permissionGranted by remember { mutableStateOf(false) }
    var mobileMediaAccess by remember { mutableStateOf(false) }
    LaunchedEffect(context, mobile, ui.apps) {
        while (true) {
            if (mobile) {
                runCatching {
                    withContext(Dispatchers.IO) { MobileMediaContentRepository.refresh(context) }
                }.getOrNull()?.let { snapshot ->
                    mobileMediaAccess = snapshot.listenerAccess
                    // Medya uygulaması launcher kataloğunda görünmese bile Android'in yayınladığı oturumu göster.
                    mobileItems = snapshot.items
                }
                programs = emptyList()
                permissionGranted = false
            } else {
                // TV Provider erişimi çoğu üretici cihazında sistem-imzalı izin gerektirir.
                // Bu nedenle aktif medya oturumlarını da oku.
                permissionGranted = runCatching {
                    context.checkSelfPermission("android.permission.READ_TV_LISTINGS") == PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false)
                runCatching {
                    withContext(Dispatchers.IO) { MobileMediaContentRepository.refresh(context) }
                }.getOrNull()?.let { snapshot ->
                    mobileMediaAccess = snapshot.listenerAccess
                    mobileItems = snapshot.items
                }
                programs = if (permissionGranted) runCatching {
                    withContext(Dispatchers.IO) { TvContentRepository.readPublishedPrograms(context) }
                }.getOrDefault(emptyList()) else emptyList()
            }
            iptvCatalog = withContext(Dispatchers.IO) { IptvHomeContentRepository.read(context) }
            delay(if (mobile) 6_000L else 20_000L)
        }
    }

    // Bazı TV Provider uygulamaları farklı satırlara aynı içerik kimliğini verebilir.
    // LazyRow için kimlikleri tekilleştir; yinelenen anahtar Compose çökmesine yol açabilir.
    val ranked = programs.distinctBy { it.id }.sortedWith(
        compareByDescending<TvContentItem> { ui.store.counts[it.packageName] ?: 0 }
            .thenByDescending { it.lastEngagement }
    ).take(36)
    // Medya sağlayıcıları aynı kimliği birden fazla kez döndürebilir.
    // LazyRow anahtar çakışmasını önlemek için sıralamadan önce tekilleştir.
    val recentMobile = mobileItems.distinctBy { it.id }.sortedWith(
        compareByDescending<MobileMediaContent> { it.playing }
            .thenByDescending { it.lastPlayedAt }
    ).take(24)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (mobile) "UYGULAMALARINDAN SON İÇERİKLER" else "UYGULAMALARINDAN İÇERİKLER",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    mobile && recentMobile.isNotEmpty() -> "${recentMobile.size} kayıt"
                    mobile && mobileMediaAccess -> "Oynatma bekleniyor"
                    mobile -> "Medya erişimi gerekli"
                    permissionGranted -> "${ranked.size} içerik"
                    recentMobile.isNotEmpty() -> "${recentMobile.size} oynatma"
                    mobileMediaAccess -> "Oynatma bekleniyor"
                    else -> "Medya erişimi gerekli"
                },
                color = Color(0xFF9EACC0),
                fontSize = 8.sp
            )
        }

        if (mobile || (ranked.isEmpty() && recentMobile.isNotEmpty())) {
            if (recentMobile.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (mobileMediaAccess) {
                            if (mobile) "Bir video veya müzik uygulamasında içerik oynat. Uygulama Android medya oturumu ya da medya bildirimi yayınladığında son içerik burada görünür."
                            else "Bir TV uygulamasında video oynat. Uygulama Android medya oturumu veya medya bildirimi yayınladığında içerik burada görünür."
                        } else {
                            "İzlenen içerikleri ve uygulamaların paylaştığı kapakları göstermek için HayalOS Bildirim Köprüsü erişimini aç."
                        },
                        color = Color(0xFF9EACC0),
                        fontSize = 9.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!mobileMediaAccess) {
                        GlassButton("Medya erişimini aç", Icons.Rounded.Notifications) {
                            ui.go("notif")
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(recentMobile, key = { it.id }) { item ->
                        val app = ui.apps.firstOrNull { it.pkg == item.packageName }
                        FocusBox(
                            Modifier.width(if (compact) 104.dp else 124.dp)
                                .height(if (compact) 132.dp else 150.dp),
                            RoundedCornerShape(12.dp),
                            onClick = {
                                if (app != null) ui.open(app) else {
                                    runCatching {
                                        context.packageManager.getLaunchIntentForPackage(item.packageName)
                                            ?.let { context.startActivity(it) }
                                    }
                                }
                            }
                        ) { focused ->
                            Box(
                                Modifier.fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                                    .border(
                                        if (focused) 2.dp else 1.dp,
                                        if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4),
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                val artwork: Any? = item.artBitmap
                                    ?: item.artUri.takeIf { it.isNotBlank() }
                                // Uzak kapak adresi açılamazsa uygulama simgesi altta kalır.
                                if (app != null) {
                                    Image(
                                        app.icon,
                                        app.label,
                                        Modifier.align(Alignment.Center).size(38.dp)
                                    )
                                }
                                if (artwork != null) {
                                    AsyncImage(
                                        model = artwork,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                }
                                Box(
                                    Modifier.fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000))))
                                )
                                Column(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (item.playing) {
                                        Text("ŞİMDİ OYNATIYOR", color = Color(0xFFFFD36F), fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        item.title,
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        item.appName,
                                        color = Color(0xFFCAD6E8),
                                        fontSize = 7.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.durationMs > 0L) {
                                        val progress = (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                                        Box(
                                            Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp))
                                                .background(Color(0x668B9AAF))
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth(progress).height(3.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFFFD36F))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    "Gösterilenler uygulamaların Android'e verdiği oynatma bilgisidir; tam film/dizi kataloğu değildir.",
                    color = Color(0xFF788BA5),
                    fontSize = 8.sp,
                    maxLines = 2
                )
            }
        } else if (ranked.isEmpty()) {
            Text(
                if (mobileMediaAccess) "Henüz içerik oynatılmadı. Bir TV uygulamasında video başlat; desteklenen medya oturumları burada görünecek."
                else "TV uygulamalarının tüm katalogları Android tarafından üçüncü taraf başlatıcılara açılmaz. Oynatma bilgileri için Bildirim Köprüsü erişimini etkinleştir.",
                color = Color(0xFF9EACC0),
                fontSize = 9.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                items(ranked, key = { it.id }) { program ->
                    val app = ui.apps.firstOrNull { it.pkg == program.packageName }
                    FocusBox(
                        Modifier.width(if (compact) 92.dp else 112.dp).height(if (compact) 116.dp else 142.dp),
                        RoundedCornerShape(12.dp),
                        onClick = {
                            val launched = runCatching {
                                if (program.intentUri.isBlank()) error("Bu içerik için doğrudan açma bağlantısı yok.")
                                val intent = Intent.parseUri(program.intentUri, Intent.URI_INTENT_SCHEME)
                                context.startActivity(intent)
                            }.isSuccess
                            if (!launched) {
                                if (app != null) ui.open(app)
                                else runCatching {
                                    context.packageManager.getLaunchIntentForPackage(program.packageName)
                                        ?.let { context.startActivity(it) }
                                }
                            }
                        }
                    ) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                            .background(if (focused) Color(0xFF24364F) else Color(0xFF111D2E))
                            .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                            // Poster yüklenemezse boş kart yerine uygulama simgesi görünür.
                            if (app != null) {
                                Image(app.icon, app.label, Modifier.align(Alignment.Center).size(34.dp))
                            }
                            if (program.posterUri.isNotBlank()) {
                                AsyncImage(
                                    model = program.posterUri,
                                    contentDescription = program.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            }
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0000000)))))
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(program.title, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(app?.label ?: program.packageName.substringAfterLast('.'), color = Color(0xFFCAD6E8), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        // TV Provider rafından bağımsız olarak gerçek medya oturumlarını da göster.
        if (!mobile && recentMobile.isNotEmpty()) {
            ActiveMediaRail(ui, recentMobile, compact)
        }
        IptvCatalogRail(ui, iptvCatalog, "movie", "FİLM KÜTÜPHANESİ", compact)
        IptvCatalogRail(ui, iptvCatalog, "series", "DİZİ KÜTÜPHANESİ", compact)
        IptvCatalogRail(ui, iptvCatalog, "live", "CANLI TV KANALLARI", compact)
    }
}

@Composable
private fun HayalTvHome(ui: UiCtx, theme: AppTheme) {
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(12)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    val media = ui.live.media
    val videoApps = ui.apps.filter { it.kind == Kind.VIDEO }
        .sortedWith(compareByDescending<TvApp> { ui.store.counts[it.pkg] ?: 0 }.thenByDescending { ui.store.last[it.pkg] ?: 0L })
    val musicApps = ui.apps.filter { it.kind == Kind.MUSIC }
        .sortedWith(compareByDescending<TvApp> { ui.store.counts[it.pkg] ?: 0 }.thenByDescending { ui.store.last[it.pkg] ?: 0L })
    var noticeTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { noticeTick++; delay(2500L) } }
    val providerNotices = remember(noticeTick) { HayalNotificationListener.items.toList() }
    

    var mobileNavVisible by rememberSaveable { mutableStateOf(true) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        val mobile = maxWidth < 600.dp
        val headerHeight = if (compact) 48.dp else 62.dp
        val navWidth = if (mobile) 116.dp else if (compact) 132.dp else 166.dp
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0B1528), Color(0xFF070D19), Color(0xFF030711))))
                .padding(horizontal = if (compact) 12.dp else 20.dp, vertical = if (compact) 6.dp else 10.dp)
        ) {
            // Üst durum çubuğu: logo, saat/tarih, namaz ve Kur'an kısayolu.
            Row(
                Modifier.fillMaxWidth().height(headerHeight).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mobile && !mobileNavVisible) {
                    GlassButton("Menü", Icons.Rounded.Menu, Modifier.height(32.dp)) { mobileNavVisible = true }
                    Spacer(Modifier.width(6.dp))
                }
                HLogo(if (compact) 34.dp else 42.dp)
                Spacer(Modifier.width(9.dp))
                Text("HayalOS", color = Color.White, fontSize = if (compact) 19.sp else 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(if (compact) 18.dp else 28.dp))
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, if (compact) 25.sp else 32.sp, dateSize = if (compact) 8.sp else 10.sp)
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(greeting(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text("HayalOS TV deneyimine hoş geldin", color = Color(0xFF9AAAC0), fontSize = 8.sp)
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                StatusIcons(ui)
                Spacer(Modifier.width(7.dp))
                ThemeChip(ui)
            }

            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)) {
                // Solda sabit TV gezinme menüsü.
                if (!mobile || mobileNavVisible) Column(
                    Modifier.width(navWidth).fillMaxHeight()
                        .clip(RoundedCornerShape(19.dp))
                        .background(Color(0x99101B2D))
                        .padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 12.dp)
                        .focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
                ) {
                    GlassButton("Ana Ekran", Icons.Rounded.Home, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp), selected = true) { ui.go("home") }
                    GlassButton("Canlı TV", Icons.Rounded.LiveTv, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("iptv") }
                    GlassButton("Oyunlar", Icons.Rounded.SportsEsports, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("games") }
                    GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.goApps("Tümü") }
                    GlassButton("Kütüphane", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("nowplaying") }
                    GlassButton("Favoriler", Icons.Rounded.Star, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.goApps("Favoriler") }
                    Spacer(Modifier.weight(1f))
                    GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth().height(if (compact) 38.dp else 46.dp)) { ui.go("settings") }
                    if (mobile) {
                        GlassButton("Menüyü kapat", Icons.Rounded.Close, Modifier.fillMaxWidth().height(34.dp)) { mobileNavVisible = false }
                    }
                }

                Column(
                    Modifier.weight(1f).fillMaxHeight().focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp)
                ) {
                    // Sinematik ana afiş: medya oturumu varsa gerçek albüm/film görseli kullanılır.
                    FocusBox(
                        Modifier.fillMaxWidth().weight(1.55f),
                        RoundedCornerShape(22.dp),
                        onClick = {
                            val playingApp = media?.let { m -> ui.apps.firstOrNull { it.pkg == m.packageName } }
                            if (playingApp != null) ui.open(playingApp)
                            else if (featured != null) ui.open(featured)
                            else ui.goApps("Tümü")
                        }
                    ) { focused ->
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Color(0xFF17263B))) {
                            if (media?.art != null) {
                                Image(media.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                            } else {
                                if (featured != null) {
                                    Box(Modifier.align(Alignment.TopEnd).padding(16.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xAA101827)).padding(8.dp)) {
                                        Text(featured.label, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEE070B13), Color(0xB8070B13), Color(0x11070B13)))))
                            Column(
                                Modifier.align(Alignment.CenterStart).fillMaxWidth(if (compact) .70f else .62f)
                                    .padding(if (compact) 16.dp else 26.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
                            ) {
                                Text(if (media != null) "ŞİMDİ OYNATILIYOR" else "YÜKLÜ MEDYA UYGULAMALARI", color = Color(0xFFFFD36F), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                Text(
                                    media?.title ?: featured?.label ?: "Medya uygulamalarını keşfet",
                                    color = Color.White, fontSize = if (compact) 24.sp else 36.sp,
                                    fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    media?.artist?.takeIf { it.isNotBlank() } ?: if (media != null) media.app else "Cihazındaki video platformları ve gerçek medya akışı.",
                                    color = Color(0xFFE0E6F0), fontSize = if (compact) 9.sp else 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassButton(if (media?.playing == true) "Devam Et" else "Şimdi Aç", Icons.Rounded.PlayArrow, Modifier.height(if (compact) 32.dp else 38.dp)) {
                                        val playingApp = media?.let { m -> ui.apps.firstOrNull { it.pkg == m.packageName } }
                                        if (playingApp != null) ui.open(playingApp) else if (featured != null) ui.open(featured) else ui.goApps("Tümü")
                                    }
                                    GlassButton("Detaylar", Icons.Rounded.Apps, Modifier.height(if (compact) 32.dp else 38.dp)) { ui.go("nowplaying") }
                                }
                            }
                        }
                    }

                    // Netflix/YouTube/Prime gibi uygulamaların Android TV'ye yayınladığı gerçek poster akışı.
                    PublishedContentRail(ui, compact)

                    // Uygulama kartları: geniş, yatay ve kumanda odağı belirgin.
                    Column(Modifier.fillMaxWidth().height(if (compact) 82.dp else 104.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("★  ÖNE ÇIKAN UYGULAMALAR", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("Tümünü Gör  →", color = Color(0xFF9EACC0), fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)) {
                            items(apps.take(8), key = { it.pkg }) { app ->
                                FocusBox(
                                    Modifier.width(if (compact) 88.dp else 112.dp).height(if (compact) 62.dp else 82.dp),
                                    RoundedCornerShape(14.dp),
                                    onLongClick = { ui.sheet(app) },
                                    onClick = { ui.open(app) }
                                ) { isFocused ->
                                    Box(
                                        Modifier.fillMaxSize()
                                            .background(if (isFocused) Color(0xFFF4F6FC) else Color(0xD916263C), RoundedCornerShape(14.dp))
                                            .border(if (isFocused) 2.dp else 1.dp, if (isFocused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(app.icon, app.label, Modifier.size(if (compact) 34.dp else 46.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Cihazdaki gerçek video uygulamaları: kullanım sıklığı ui.top sıralamasından gelir.
                    Column(Modifier.fillMaxWidth().weight(if (compact) .52f else .62f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("▣  CİHAZINDAKİ FİLM & TV UYGULAMALARI", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${videoApps.size} uygulama", color = Color(0xFF9EACC0), fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (videoApps.isEmpty()) item {
                                Text("Netflix, Prime Video, YouTube, Disney+, Exxen, Hulu, Stremio, TiviMate ve diğer yüklü video uygulamaları burada görünür.", color = Color(0xFF9EACC0), fontSize = 10.sp, modifier = Modifier.width(300.dp).padding(10.dp))
                            }
                            items(videoApps, key = { it.pkg }) { app ->
                                val latest = providerNotices.firstOrNull { it.packageName == app.pkg && (it.title.isNotBlank() || it.body.isNotBlank()) }
                                val currentMedia = media?.takeIf { it.packageName == app.pkg }
                                FocusBox(Modifier.width(if (compact) 124.dp else 160.dp).fillMaxHeight(), RoundedCornerShape(12.dp),
                                    onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { focused ->
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                        .background(if (focused) Color(0xFFF4F6FC) else Color(0xD916263C))
                                        .border(if (focused) 2.dp else 1.dp, if (focused) Color(0xFFB7C8FF) else Color(0x557B9CC4), RoundedCornerShape(12.dp))) {
                                        when {
                                            currentMedia?.art != null -> Image(currentMedia.art, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            latest?.image != null -> Image(latest.image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                            else -> Image(app.icon, app.label, Modifier.align(Alignment.Center).size(if (compact) 38.dp else 48.dp))
                                        }
                                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE9000000)))))
                                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(8.dp)) {
                                            Text(app.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val info = currentMedia?.title?.takeIf { it.isNotBlank() } ?: latest?.title?.takeIf { it.isNotBlank() }
                                            if (info != null) Text(info, color = Color(0xFFE1E8F5), fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            else Text("Uygulamayı aç", color = Color(0xFFB8C8FF), fontSize = 7.sp)
                                        }
                                    }
                                }
                            }
                        }
                        if (musicApps.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("♫  MÜZİK UYGULAMALARI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Text("Spotify • YouTube Music ve diğerleri", color = Color(0xFF9EACC0), fontSize = 8.sp)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(musicApps, key = { it.pkg }) { app ->
                                    FocusBox(Modifier.width(92.dp).height(54.dp), RoundedCornerShape(10.dp),
                                        onClick = { ui.open(app) }) { focused ->
                                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                            .background(if (focused) Color(0xFFF4F6FC) else Color(0xD916263C))
                                            .padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Image(app.icon, app.label, Modifier.size(28.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(app.label, color = if (focused) Color(0xFF101827) else Color.White, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                }
            }

            ThemeExtraWidgets(ui, theme, compact)

            if (ui.cfg.wDock.value && !LocalHideDock.current) {
                Box(Modifier.fillMaxWidth().height(if (compact) 42.dp else 50.dp), contentAlignment = Alignment.Center) {
                    DockBar(ui, Modifier.fillMaxWidth(.52f).height(if (compact) 40.dp else 48.dp), if (compact) 28.dp else 34.dp)
                }
            }
        }
    }
}

@Composable
private fun CinemaTvHome(ui: UiCtx, theme: AppTheme) {
    val c = ui.cfg
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)

    // 720p TV panellerinde alt dock ve widget satırı kesilmesin; yüksek çözünürlükte
    // mevcut ferah yerleşim korunsun.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (compact) 22.dp else 30.dp, vertical = if (compact) 8.dp else 16.dp).focusGroup(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
        Row(
            Modifier.fillMaxWidth().height(if (compact) 36.dp else 42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HLogo(34.dp)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("HAYALOS TV", color = theme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(greeting() + " • Akıllı TV ana ekranı", color = Ink.muted, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            if (widgetEnabled(c, "clock")) ClockBlock(ui, 25.sp, dateSize = 8.sp)
            Spacer(Modifier.width(14.dp))
            StatusIcons(ui)
            Spacer(Modifier.width(8.dp))
            ThemeChip(ui)
        }

        Row(
            Modifier.fillMaxWidth().height(if (compact) 30.dp else 34.dp).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassButton("Keşfet", Icons.Rounded.Home, Modifier.height(32.dp), selected = true) { ui.goApps("Tümü") }
            GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.height(32.dp)) { ui.goApps("Tümü") }
            GlassButton("Favoriler", Icons.Rounded.Star, Modifier.height(32.dp)) { ui.goApps("Favoriler") }
            GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.height(32.dp)) { ui.go("nowplaying") }
            GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.height(32.dp)) { ui.go("settings") }
        }

        FocusBox(
            Modifier.fillMaxWidth().height(if (compact) 132.dp else 166.dp),
            RoundedCornerShape(24.dp),
            onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }
        ) { focused ->
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            theme.hues.a.copy(alpha = if (focused) 0.34f else 0.22f),
                            theme.hues.b.copy(alpha = 0.18f),
                            Color(0xFF101722)
                        )
                    )
                )
            ) {
                Column(
                    Modifier.align(Alignment.CenterStart).fillMaxWidth(0.72f).padding(start = 22.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("ÖNE ÇIKAN UYGULAMA", color = theme.hues.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(
                        featured?.label ?: "Uygulamalarını keşfet",
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (featured != null) "Kaldığın yerden devam et • hızlı erişim" else "Yüklü uygulamalarını tek ekranda yönet",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        maxLines = 2
                    )
                    Text("OK  •  Aç", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (featured != null) {
                    Image(
                        featured.icon,
                        contentDescription = featured.label,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 34.dp).size(104.dp)
                    )
                }
            }
        }

        PublishedContentRail(ui, compact)

        AppRowPanel(
            ui,
            "Uygulamalar",
            apps,
            "Yüklü uygulama bulunamadı.",
            Modifier.fillMaxWidth().height(if (compact) 100.dp else 126.dp),
            size = 58.dp,
            action = "Tümünü gör",
            onAction = { ui.goApps("Tümü") }
        )

        ThemeExtraWidgets(ui, theme, compact)

        if (c.wDock.value && !LocalHideDock.current) {
            DockBar(ui, Modifier.fillMaxWidth().height(if (compact) 48.dp else 56.dp), if (compact) 34.dp else 40.dp)
        }
        }
    }
}

@Composable
private fun AuroraTvHome(ui: UiCtx, theme: AppTheme) {
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(24)
    val featured = ui.top.firstOrNull() ?: ui.favorites.firstOrNull() ?: ui.apps.firstOrNull()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(132.dp).fillMaxHeight().background(Color(0xAA0B1D1B), RoundedCornerShape(22.dp)).padding(10.dp).focusGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HLogo(40.dp, Modifier.align(Alignment.CenterHorizontally))
                Text("AURORA", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                GlassButton("Ana sayfa", Icons.Rounded.Home, Modifier.fillMaxWidth()) { ui.go("home") }
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { ui.goApps("Tümü") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.fillMaxWidth()) { ui.goApps("Favoriler") }
                GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth()) { ui.go("nowplaying") }
                Spacer(Modifier.weight(1f))
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.fillMaxWidth()) { ui.go("settings") }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("KEŞFET", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(greeting(), color = Ink.muted, fontSize = 9.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 22.sp, dateSize = 8.sp)
                    StatusIcons(ui)
                    ThemeChip(ui)
                }
                FocusBox(Modifier.fillMaxWidth().height(if (compact) 132.dp else 174.dp), RoundedCornerShape(26.dp), onClick = { if (featured != null) ui.open(featured) else ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(theme.hues.a.copy(alpha = if (focused) .34f else .2f), Color(0xFF102622), Color(0xFF0A1418))))) {
                        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.72f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SANA ÖZEL", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(featured?.label ?: "Uygulamalarını keşfet", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Favorilerin ve son kullandıkların tek yerde", color = Color(0xFFCBD5D1), fontSize = 11.sp)
                            Text("OK  •  Başlat", color = theme.hues.a, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (featured != null) Image(featured.icon, featured.label, Modifier.align(Alignment.CenterEnd).padding(end = 24.dp).size(96.dp))
                    }
                }
                PublishedContentRail(ui, compact)
                AppRowPanel(ui, "Hızlı erişim", apps, "Yüklü uygulama bulunamadı.", Modifier.fillMaxWidth().height(if (compact) 90.dp else 116.dp), size = 54.dp, action = "Tümü", onAction = { ui.goApps("Tümü") })
                ThemeExtraWidgets(ui, theme, compact)
                if (ui.cfg.wDock.value && ui.live.dockOrientation != DockOrientation.VERTICAL) DockBar(ui, Modifier.fillMaxWidth().height(48.dp), 34.dp)
            }
        }
    }
}

@Composable
private fun MosaicTvHome(ui: UiCtx, theme: AppTheme) {
    val apps = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(8)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 760.dp
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 10.dp).focusGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                HLogo(34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("MOSAIC", color = theme.hues.a, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("Uygulama panon", color = Ink.muted, fontSize = 9.sp)
                }
                Spacer(Modifier.weight(1f))
                if (widgetEnabled(ui.cfg, "clock")) ClockBlock(ui, 22.sp, dateSize = 8.sp)
                StatusIcons(ui)
                ThemeChip(ui)
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FocusBox(Modifier.weight(1.1f).fillMaxHeight(), RoundedCornerShape(8.dp), onClick = { ui.goApps("Tümü") }) { focused ->
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(theme.hues.a.copy(alpha = if (focused) .36f else .22f), Color(0xFF251914), Color(0xFF100E0D))))) {
                        Column(Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("KÜTÜPHANE", color = theme.hues.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Tüm uygulamalar", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                            Text("${ui.apps.size} uygulama • OK ile göz at", color = Color(0xFFE5D5CA), fontSize = 10.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    apps.take(4).chunked(2).forEach { pair ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { app ->
                                FocusBox(Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(8.dp), onClick = { ui.open(app) }) { focused ->
                                    Box(Modifier.fillMaxSize().background(if (focused) theme.hues.a.copy(alpha = .25f) else Color(0xAA211A16)).padding(10.dp)) {
                                        Image(app.icon, app.label, Modifier.align(Alignment.Center).size(if (compact) 36.dp else 48.dp))
                                        Text(app.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Uygulamalar", Icons.Rounded.Apps, Modifier.weight(1f)) { ui.goApps("Tümü") }
                GlassButton("Favoriler", Icons.Rounded.Star, Modifier.weight(1f)) { ui.goApps("Favoriler") }
                GlassButton("Medya", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { ui.go("nowplaying") }
                GlassButton("Ayarlar", Icons.Rounded.Settings, Modifier.weight(1f)) { ui.go("settings") }
            }
            ThemeExtraWidgets(ui, theme, compact)
            if (ui.cfg.wDock.value && !LocalHideDock.current) DockBar(ui, Modifier.fillMaxWidth().height(46.dp), 32.dp)
        }
    }
}
