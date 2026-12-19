package com.hayalos.launcher

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hayalos.launcher.service.HayalRemoteAccessibilityService
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

// Bump only when the first-run flow changes materially. Existing launcher data stays intact.
internal const val HAYAL_SETUP_VERSION = 3
internal fun isHayalSetupComplete(prefs: android.content.SharedPreferences): Boolean =
    prefs.getBoolean("permission_setup_completed", false) &&
        prefs.getInt("setup_completed_version", 0) >= HAYAL_SETUP_VERSION

private data class SetupChapter(val label: String, val title: String, val description: String, val icon: ImageVector, val color: Color)
private val setupChapters = listOf(
    SetupChapter("HOŞ GELDİN", "Ev eğlencenin yeni dünyası", "HayalOS; TV, film, dizi, radyo, kişiselleştirme ve telefon bağlantısını tek bir ana ekranda buluşturur.", Icons.Rounded.Home, Color(0xFFFFCD78)),
    SetupChapter("CİHAZ VE KONTROL", "Sana uygun deneyim", "HayalOS ekran boyutuna kendisi uyum sağlar. Kumanda ile yön tuşlarını ve OK'yi, telefonda dokunmayı kullan. Geri tuşu açık paneli kapatır.", Icons.Rounded.Tv, Color(0xFF77C8FF)),
    SetupChapter("GÖRÜNÜM", "Kendi dünyanı renklendir", "Hazır temalardan birini seç. Görünüm hemen uygulanır ve kaydedilir; diğer tüm tasarımlara sonradan Ayarlar'dan ulaşabilirsin.", Icons.Rounded.Palette, Color(0xFFB79BFF)),
    SetupChapter("ANA EKRAN", "HayalOS ile başla", "HayalOS'u varsayılan ana ekran olarak seçersen cihazın Home tuşu desteklenen cihazlarda HayalOS'a döner. Android seçimini sen onaylarsın.", Icons.Rounded.Dashboard, Color(0xFF7CDDD0)),
    SetupChapter("BİLDİRİMLER", "Gelişmelerden haberdar ol", "Güncellemeler, vakitler ve durum bildirimleri için uygulama bildirimlerini açabilirsin. Başka uygulamaların bildirimlerine erişim ayrı, isteğe bağlı bir izindir.", Icons.Rounded.Notifications, Color(0xFFF5AE6C)),
    SetupChapter("KONUM VE MEDYA", "Yerel bilgilerin ve dosyaların", "Şehir seçimi, hava durumu ve vakitler için konum; kişisel video, ses ve görseller için medya erişimi kullanılır. İzinler olmadan da HayalOS açılır.", Icons.Rounded.FolderOpen, Color(0xFF80BFFF)),
    SetupChapter("BAĞLANTI VE ERİŞİM", "Kontrol sende", "HayCast telefon bağlantısı QR eşleştirmesi ve açık onayla çalışır. Kumanda köprüsü, özel erişimler ve alarm izinlerini yalnızca ihtiyaç duyduğunda aç.", Icons.Rounded.Security, Color(0xFF72DDA3)),
    SetupChapter("BİLEŞENLER", "Yalnızca istediğini kur", "HayCast, çeviri motoru ve Player hazırdır. Ses tanıma ayrı imzalı bir pakettir; iznin olmadan indirilmez.", Icons.Rounded.Extension, Color(0xFFC3A5FF)),
    SetupChapter("KEŞFET", "Bir tuşla eğlenceye geç", "Üst menüden bilgilerine, raflardan içeriklerine, Dock'tan uygulamalarına ulaş. HayTv canlı TV, film, dizi ve radyo oynatır; HayCast ile telefonundan bağlan.", Icons.Rounded.PlayCircleOutline, Color(0xFF88C8FF)),
    SetupChapter("TAMAMLANDI", "HayalOS seninle hazır", "Ayarlar kaydedildi. İzinleri ve bileşenleri sonradan değiştirebilir, kurulum rehberini yeniden açabilirsin. İyi seyirler!", Icons.Rounded.CheckCircle, Color(0xFF8BE6AF))
)

private fun setupSystem(ctx: Context, action: String, packageUri: Boolean = false) {
    runCatching {
        ctx.startActivity(Intent(action).apply {
            if (packageUri) data = Uri.parse("package:" + ctx.packageName)
        })
    }.onFailure { Toast.makeText(ctx, "Bu cihazda ilgili sistem ekranı açılamadı. Android ayarlarından yönetebilirsin.", Toast.LENGTH_LONG).show() }
}

/** Layout and palette preview; no media requests or permission side effects. */
@Composable
private fun SetupHomePreview(theme: AppTheme, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(9.dp))) {
        UnifiedHomeBackdrop(theme)
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p = homePalette(theme)
            fun tile(x: Float, y: Float, width: Float, height: Float, color: Color) {
                drawRoundRect(color, Offset(x*w,y*h), androidx.compose.ui.geometry.Size(width*w,height*h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h*.018f))
            }
            if (theme.isArtReferenceTheme()) {
                val gold = theme.isParchmentTheme()
                val side = if (gold) .12f else .045f
                val left = side + .025f
                if (gold) tile(.015f,.035f,side,.925f,homePanel(theme))
                repeat(7) { i -> tile(.023f,.12f+i*.10f,side-.017f,.055f,if (i==0) theme.hues.a.copy(alpha=.6f) else theme.panelFill) }
                tile(left,.035f,.96f-left,.09f,homePanel(theme))
                tile(left,.15f,.71f-left,.29f,theme.hues.b)
                tile(.73f,.15f,.23f,.29f,homePanel(theme))
                repeat(3) { i -> tile(.75f,.165f+i*.09f,.19f,.07f,p[i].copy(alpha=.65f)) }
                repeat(3) { row ->
                    val y=.48f+row*.14f
                    val contentLeft=if(gold) left else left+.09f
                    tile(left,y,if(gold) .12f else .075f,.025f,theme.hues.a.copy(alpha=.65f))
                    repeat(6) { i -> tile(contentLeft+i*(.96f-contentLeft)/6f,y+.045f,(.96f-contentLeft)/6f-.008f,.082f,p[(i+row)%p.size].copy(alpha=.72f)) }
                }
                repeat(8) { i -> tile(left+i*(.96f-left)/8f,.91f,(.96f-left)/8f-.008f,.06f,p[i].copy(alpha=.75f)) }
                return@Canvas
            }
            tile(.025f,.035f,.95f,.12f,homePanel(theme))
            repeat(10) { i -> tile(.04f+i*.092f,.07f,.064f,.048f,p[i].copy(alpha=.85f)) }
            tile(.025f,.18f,.31f,.28f,theme.hues.b)
            repeat(6) { i -> tile(.35f+(i%3)*.21f,.18f+(i/3)*.145f,.198f,.13f,homePanel(theme)) }
            repeat(3) { row ->
                val y = .49f+row*.13f
                tile(.025f,y,.045f,.115f,p[row])
                repeat(10) { i -> tile(.08f+i*.089f,y,.083f,.028f,p[i]) }
                repeat(6) { i -> tile(.08f+i*.148f,y+.037f,.137f,.078f,homePanel(theme)) }
            }
            repeat(10) { i -> tile(.025f+i*.095f,.90f,.089f,.075f,p[i]) }
        }
    }
}

@Composable
private fun SetupThemePicker(ui: UiCtx) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(3.dp)) {
        itemsIndexed(Themes) { index, theme ->
            val selected = ui.cfg.theme.intValue == index
            FocusBox(Modifier.width(222.dp).height(164.dp), RoundedCornerShape(16.dp), selected = selected,
                onClick = { ui.cfg.setInt("theme", ui.cfg.theme, index) }) { focused ->
                Column(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(theme.panelFill, theme.hues.a.copy(alpha = .5f), theme.hues.b.copy(alpha = .6f))))
                        .border(if (selected || focused) 2.dp else 1.dp, if (selected || focused) theme.hues.c else Color.White.copy(alpha = .18f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    SetupHomePreview(theme, Modifier.fillMaxWidth().height(96.dp))
                    Column {
                        Text(theme.title, color = homeInk(theme), fontSize = 13.sp, fontFamily = artTitleFont(theme), fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(if (selected) "SEÇİLİ" else theme.tagline, color = homeMuted(theme), fontSize = 10.sp, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeInstallPage(ui: UiCtx, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(homeBackgroundBrush(LocalTheme.current)).padding(18.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PageHeader("Tema galerisi", "Yalnızca görünümü değiştirir; mevcut izinler ve kurulum sıfırlanmaz.", onBack)
        SetupThemePicker(ui)
        GlassButton("Tamam", Icons.Rounded.CheckCircle, onClick = onBack)
    }
}

@Composable
private fun SetupHero(chapter: SetupChapter, step: Int, modifier: Modifier = Modifier, compact: Boolean = false) {
    val transition = rememberInfiniteTransition(label = "setup-orbit")
    val orbit by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(15000), RepeatMode.Restart), label = "orbit")
    val pulse by transition.animateFloat(.96f, 1.04f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "pulse")
    val tone = chapter.color
    Box(modifier.clip(RoundedCornerShape(25.dp)).background(Brush.radialGradient(listOf(tone.copy(alpha = .16f), Color(0xFF101C31), Color(0xFF09111F)))),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * .31f
            drawCircle(tone.copy(alpha = .18f), radius * 1.25f, style = Stroke(width = 1.5.dp.toPx()))
            drawCircle(tone.copy(alpha = .26f), radius, style = Stroke(width = 1.dp.toPx()))
            repeat(3) { i ->
                val angle = (orbit + i * 120f) * Math.PI / 180
                val point = center + Offset((cos(angle) * radius * 1.25).toFloat(), (sin(angle) * radius * 1.25).toFloat())
                drawCircle(tone.copy(alpha = .14f), 9.dp.toPx(), point)
                drawCircle(tone.copy(alpha = .9f), 3.dp.toPx(), point)
            }
        }
        Box(Modifier.size(if (compact) 72.dp else 120.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
            .clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(tone.copy(alpha = .22f), tone.copy(alpha = .04f))))
            .border(1.dp, tone.copy(alpha = .62f), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
            if (step == 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("H", color = tone, fontSize = if (compact) 36.sp else 56.sp, fontWeight = FontWeight.Black)
                    Box(Modifier.size(if (compact) 24.dp else 38.dp).border(3.dp, tone, CircleShape))
                }
            } else Icon(chapter.icon, contentDescription = null, tint = tone, modifier = Modifier.size(if (compact) 39.dp else 66.dp))
        }
    }
}

@Composable
private fun SetupStatus(title: String, description: String, status: String, icon: ImageVector, tone: Color, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .055f))
        .border(1.dp, Color.White.copy(alpha = .10f), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(tone.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tone, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 14.sp, fontFamily = artTitleFont(LocalTheme.current), fontWeight = FontWeight.Bold)
                Text(status, color = tone, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(description, color = homeMuted(LocalTheme.current), fontSize = 12.sp, lineHeight = 17.sp)
        GlassButton(action, icon, onClick = onClick)
    }
}

@Composable
fun HayalSetupPage(ui: UiCtx, onFinish: () -> Unit, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember(ctx) { ctx.getSharedPreferences("hayalos_permission_onboarding", Context.MODE_PRIVATE) }
    val completedInitially = remember { isHayalSetupComplete(prefs) }
    var step by rememberSaveable { mutableIntStateOf(if (completedInitially) 0 else prefs.getInt("setup_step_v3", 0).coerceIn(0, setupChapters.lastIndex)) }
    var skipDialog by rememberSaveable { mutableStateOf(false) }
    var practiceSelection by rememberSaveable { mutableIntStateOf(-1) }
    var refresh by remember { mutableIntStateOf(0) }
    val detectedDevice = remember(ctx) {
        when {
            ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) -> "Android TV / TV Box"
            ctx.resources.configuration.smallestScreenWidthDp >= 600 -> "Tablet"
            else -> "Telefon"
        }
    }
    var deviceChoice by rememberSaveable { mutableStateOf(prefs.getString("setup_device", detectedDevice) ?: detectedDevice) }
    var controlChoice by rememberSaveable { mutableStateOf(prefs.getString("setup_control", if (detectedDevice == "Android TV / TV Box") "Kumanda" else "Dokunmatik") ?: "Dokunmatik") }
    LaunchedEffect(deviceChoice, controlChoice) {
        prefs.edit().putString("setup_device", deviceChoice).putString("setup_control", controlChoice).apply()
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(step) { if (!completedInitially) prefs.edit().putInt("setup_step_v3", step).apply() }
    fun finishSetup() {
        prefs.edit().putBoolean("permission_setup_completed", true).putBoolean("permission_center_seen", true)
            .putInt("setup_completed_version", HAYAL_SETUP_VERSION)
            .putString("setup_device", deviceChoice).putString("setup_control", controlChoice)
            .remove("setup_step_v2").remove("setup_step_v3").apply()
        onFinish()
    }
    val notice = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { values ->
        refresh++
        if (values.values.any { it }) nearestCityFromLastLocation(ctx)?.let { ui.cfg.setInt("city", ui.cfg.city, it) }
    }
    val media = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh++ }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val nextFocus = remember { FocusRequester() }
    LaunchedEffect(step) { delay(330); runCatching { nextFocus.requestFocus() } }
    BackHandler { if (step > 0) step-- else if (completedInitially) onExit() else skipDialog = true }
    val current = setupChapters[step]
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackgroundBrush(LocalTheme.current))) {
        val wide = maxWidth >= 720.dp && maxHeight >= 350.dp
        val small = maxHeight < 400.dp
        Column(Modifier.fillMaxSize().padding(horizontal = if (wide) 26.dp else 14.dp, vertical = if (small) 7.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (small) 5.dp else 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("HAYALOS  /  İLK BAŞLANGIÇ", color = Color(0xFFFFCD78), fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("${step + 1} / ${setupChapters.size}  •  ${current.label}", color = homeMuted(LocalTheme.current), fontSize = 10.sp)
                }
                GlassButton("Daha sonra", Icons.Rounded.Close) { if (completedInitially) onExit() else skipDialog = true }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                setupChapters.indices.forEach { i ->
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= step) current.color else Color.White.copy(alpha = .12f)))
                }
            }
            AnimatedContent(targetState = step, modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { if (forward) it / 12 else -it / 12 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { if (forward) -it / 14 else it / 14 })
                }, label = "setup-chapter") { active ->
                val chapter = setupChapters[active]
                val content: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(chapter.label, color = chapter.color, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                        Text(chapter.title, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontFamily = artTitleFont(LocalTheme.current), fontSize = if (wide) 30.sp else 25.sp, fontWeight = if (LocalTheme.current.isArtReferenceTheme()) FontWeight.Normal else FontWeight.Black, lineHeight = if (wide) 34.sp else 30.sp)
                        Text(chapter.description, color = homeMuted(LocalTheme.current), fontSize = 13.sp, lineHeight = 20.sp)
                        when (active) {
                            0 -> {
                                Text("KİŞİSEL • GÜVENLİ • ESNEK", color = chapter.color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Kurulum adımlarını atlayabilirsin. Hiçbir özel izin otomatik olarak açılmaz.", color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
                            }
                            1 -> {
                                Text("Cihaz tipi • otomatik algılanan: $detectedDevice", color = chapter.color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                listOf("Android TV / TV Box", "Telefon", "Tablet").forEach { type ->
                                    FocusBox(Modifier.fillMaxWidth().height(40.dp), RoundedCornerShape(12.dp), selected = deviceChoice == type, onClick = {
                                        deviceChoice = type
                                        controlChoice = if (type == "Android TV / TV Box") "Kumanda" else "Dokunmatik"
                                    }) { focused ->
                                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(if (focused || deviceChoice == type) chapter.color.copy(alpha = .20f) else Color.White.copy(alpha = .05f)).padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text(type, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                            if (deviceChoice == type) Icon(Icons.Rounded.CheckCircle, "Seçili", tint = chapter.color, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                                Text("Bu seçim rehber önerilerini belirler; ekran yerleşimi gerçek ekran boyutuna uyum sağlamaya devam eder.", color = homeMuted(LocalTheme.current), fontSize = 11.sp)
                                Text("Kullanacağın kontrolü keşfet", color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                listOf("Kumanda" to Icons.Rounded.SettingsRemote, "Dokunmatik" to Icons.Rounded.TouchApp, "Gamepad" to Icons.Rounded.SportsEsports, "Fare" to Icons.Rounded.Mouse).forEach { (label, icon) ->
                                    FocusBox(Modifier.fillMaxWidth().height(43.dp), RoundedCornerShape(13.dp), selected = controlChoice == label, onClick = { controlChoice = label }) { focused ->
                                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp)).background(if (focused || controlChoice == label) chapter.color.copy(alpha = .18f) else Color.White.copy(alpha = .05f)).padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                            Icon(icon, null, tint = chapter.color, modifier = Modifier.size(23.dp))
                                            Text(label, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                            if (controlChoice == label) Icon(Icons.Rounded.CheckCircle, "Seçili", tint = chapter.color, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                                Text(when (controlChoice) {
                                    "Kumanda" -> "Yön tuşları: gezin • OK: seç • Geri: kapat • Uzun bas: düzenleme"
                                    "Gamepad" -> "Yön tuşlarıyla gezin, desteklenen oyunlarda kontrolcü kullan."
                                    "Fare" -> "İşaretçiyle seç, desteklenen listelerde kaydır."
                                    else -> "Kartlara dokun, listeleri kaydır, düzenlemek için uzun bas."
                                }, color = chapter.color, fontSize = 12.sp)
                            }
                            2 -> SetupThemePicker(ui)
                            3 -> {
                                val home = remember(refresh) { runCatching { ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == ctx.packageName }.getOrDefault(false) }
                                SetupStatus("Varsayılan ana ekran", "Cihazının desteklediği Android ana ekran seçicisini aç.", if (home) "HayalOS seçili" else "İsteğe bağlı", Icons.Rounded.Home, chapter.color, if (home) "Ana ekran ayarları" else "HayalOS'u seç") { requestHayalOsHomeRole(ctx) }
                            }
                            4 -> {
                                val enabled = remember(refresh) { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled() }
                                SetupStatus("Uygulama bildirimleri", "Güncelleme ve durum bildirimleri.", if (enabled) "Açık" else "Kapalı", Icons.Rounded.Notifications, chapter.color, "Bildirimleri yönet") {
                                    if (Build.VERSION.SDK_INT >= 33 && !granted(ctx, Manifest.permission.POST_NOTIFICATIONS)) notice.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    else runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                                        .onFailure { setupSystem(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true) }
                                }
                                val listener = remember(refresh) { notificationListenerGranted(ctx) }
                                SetupStatus("Bildirim erişimi", "Diğer uygulamaların bildirimlerini HayalOS'ta gösterir. Bu özel erişim uygulama bildirim izninden ayrıdır. Android 13+ cihazlarda kısıtlı ayar uyarısı çıkabilir; yalnızca HayalOS'a güveniyorsan sistem ayarlarından onayla.", if (listener) "Açık" else "İsteğe bağlı", Icons.Rounded.Security, chapter.color, "Bildirim erişimini yönet") { setupSystem(ctx, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
                                GlassButton("İzin ayrıntıları ve kısıtlı ayarlar", Icons.Rounded.Settings) { ui.go("permissions") }
                            }
                            5 -> {
                                val loc = remember(refresh) { granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION) }
                                val filePermissions = mediaPermissions()
                                val files = remember(refresh) { filePermissions.count { granted(ctx, it) } }
                                SetupStatus("Konum", "Otomatik şehir seçimi. Arka plan konumu istenmez.", if (loc) "Verildi" else "İsteğe bağlı", Icons.Rounded.LocationOn, chapter.color, "Konum izni") { location.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }
                                SetupStatus("Fotoğraf, video ve ses", "Kendi medya dosyalarını seçebilmek için.", if (files == filePermissions.size) "Verildi" else if (files > 0) "Kısmi erişim" else "İsteğe bağlı", Icons.Rounded.FolderOpen, chapter.color, "Medya izni") { media.launch(mediaPermissions()) }
                            }
                            6 -> {
                                val remote = remember(refresh) { accessibilityServiceEnabled(ctx, HayalRemoteAccessibilityService::class.java) }
                                SetupStatus("Kumanda köprüsü", "Yalnızca gelişmiş kumanda işlevleri için erişilebilirlik ayarını kullan.", if (remote) "Açık" else "İsteğe bağlı", Icons.Rounded.SettingsRemote, chapter.color, "Erişimi yönet") { setupSystem(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                                val alarm = remember(refresh) { Build.VERSION.SDK_INT < 31 || runCatching {
                                    (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms()
                                }.getOrDefault(false) }
                                if (Build.VERSION.SDK_INT >= 31) SetupStatus("Kesin alarm", "Namaz vakti ve zamanlanmış hatırlatmaların zamanında çalışabilmesi için. İsteğe bağlıdır.", if (alarm) "Açık" else "Kapalı", Icons.Rounded.Notifications, chapter.color, "Alarm erişimini yönet") { setupSystem(ctx, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, true) }
                                val installAllowed = remember(refresh) { ctx.packageManager.canRequestPackageInstalls() }
                                SetupStatus("APK yükleme", "HayalOS güncellemeleri ve isteğe bağlı bileşenler için. Android her kurulumu ayrıca onaylatır.", if (installAllowed) "Açık" else "İsteğe bağlı", Icons.Rounded.Extension, chapter.color, "Yükleme iznini yönet") { setupSystem(ctx, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, true) }
                                val microphone = remember(refresh) { granted(ctx, Manifest.permission.RECORD_AUDIO) }
                                SetupStatus("Mikrofon", "Yalnızca mikrofon kullanan sesli işlevler için. Ses tanıma bileşeni ayrıca isteğe bağlıdır.", if (microphone) "Verildi" else "İsteğe bağlı", Icons.Rounded.Mic, chapter.color, "Mikrofon izni") { mic.launch(Manifest.permission.RECORD_AUDIO) }
                                val battery = remember(refresh) { runCatching { (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isIgnoringBatteryOptimizations(ctx.packageName) }.getOrDefault(false) }
                                SetupStatus("Pil ve arka plan", "Android'in arka plan kısıtlamaları bildirimleri ve bağlantıları geciktirebilir. Pil istisnası zorunlu değildir.", if (battery) "İstisna etkin" else "Standart pil yönetimi", Icons.Rounded.Settings, chapter.color, "Pil ayarlarını yönet") { setupSystem(ctx, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
                                val overlay = remember(refresh) { runCatching { Settings.canDrawOverlays(ctx) }.getOrDefault(false) }
                                SetupStatus("Ekran üstünde gösterme", "Desteklenen yüzen kontroller için özel erişim. Normal ana ekran ve Player kullanımı için zorunlu değildir.", if (overlay) "Açık" else "Kapalı", Icons.Rounded.Settings, chapter.color, "Ekran üstü iznini yönet") { setupSystem(ctx, Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true) }
                                val writeSystem = remember(refresh) { runCatching { Settings.System.canWrite(ctx) }.getOrDefault(false) }
                                SetupStatus("Sistem ayarlarını değiştirme", "Android'in izin verdiği cihaz ayarlarını değiştiren işlevler için. Sistem güvenlik sınırları korunur.", if (writeSystem) "Açık" else "Kapalı", Icons.Rounded.Settings, chapter.color, "Sistem ayarları izni") { setupSystem(ctx, Settings.ACTION_MANAGE_WRITE_SETTINGS, true) }
                                val usage = remember(refresh) { runCatching {
                                    val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
                                    appOps.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, ctx.applicationInfo.uid, ctx.packageName) == android.app.AppOpsManager.MODE_ALLOWED
                                }.getOrDefault(false) }
                                SetupStatus("Uygulama kullanım erişimi", "Son kullanılan uygulamalar ve kullanım bilgisi gerektiren özellikler için. İsteğe bağlıdır.", if (usage) "Açık" else "Kapalı", Icons.Rounded.Security, chapter.color, "Kullanım erişimini yönet") { setupSystem(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS) }
                                GlassButton("Diğer özel erişimler ve yardım", Icons.Rounded.Security) { ui.go("permissions") }
                            }
                            7 -> {
                                listOf(HayalComponent.SPEECH to Icons.Rounded.Mic).forEach { (component, icon) ->
                                    val installed = remember(refresh, component) { HayalComponents.isInstalled(ctx, component) }
                                    SetupStatus(component.title, "HayPlayer'da mikrofondan canlı Türkçe altyazı. Dil modeli ilk kullanımda indirilir.",
                                        if (installed) "Kurulu ve imzası doğrulandı" else "İsteğe bağlı • ayrı indirme", icon, chapter.color, if (installed) "Bileşen bilgisi" else "İndir ve kur") { HayalComponents.openInstaller(ctx, component) }
                                }
                            }
                            8 -> {
                                Text("Kumanda / dokunmatik alıştırması", color = chapter.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Yön tuşlarıyla aşağıdaki kartları seç ve OK ile çalıştır; dokunmatik ekranda karta dokun.", color = homeMuted(LocalTheme.current), fontSize = 11.sp)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("TV", "Film", "Dizi").forEachIndexed { index, label ->
                                        FocusBox(Modifier.weight(1f).height(40.dp), RoundedCornerShape(10.dp), selected = practiceSelection == index, onClick = { practiceSelection = index }) { focused ->
                                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(chapter.color.copy(alpha = if (focused || practiceSelection == index) .26f else .07f)).border(if (focused) 2.dp else 1.dp, if (focused) Color.White else chapter.color.copy(alpha = .22f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                                Text(label, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                if (practiceSelection >= 0) Text("Seçim başarılı: " + listOf("TV", "Film", "Dizi")[practiceSelection.coerceIn(0, 2)], color = chapter.color, fontSize = 12.sp)
                                listOf("HAYPLAYER" to "TV, film, dizi ve radyo: OK ile kontrolleri aç; Geri ile paneli kapat. Kaynak merkezinden kendi listenizi ekleyin.", "HAYCAST" to "Telefon bağlantısı: QR kodunu okut ve bağlantıyı açıkça onayla.", "HAYLIFE" to "Hava durumu, namaz, takvim, haberler ve günlük yaşam araçları.", "DOCK" to "Uygulamalarına hızlı erişim; uzun basarak düzenleme seçeneklerini aç.", "ANA EKRAN" to "Bileşenleri, rafları ve üst menü öğelerini görünürlük ve düzenleme ayarlarıyla kişiselleştir.", "TEMALAR" to "On bir tema; dokuz Mosaic görünümü ve iki özel sanat tasarımı. Ayarlardan değiştirebilirsin.", "GÜNCELLEME" to "Güncelleme Merkezi sürümü denetler, APK bütünlüğünü ve imzasını doğrular.", "İZİNLER" to "İzin merkezinden verdiğin izinleri ve ayrı bileşenleri her zaman yönetebilirsin.").forEach { (name, desc) ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .06f)).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(name, color = chapter.color, fontSize = 11.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(80.dp))
                                        Text(desc, color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            else -> {
                                Text("Kurulum özeti", color = chapter.color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                val summary = listOf(
                                    "Cihaz" to deviceChoice,
                                    "Kontrol" to controlChoice,
                                    "Tema" to Themes.getOrNull(ui.cfg.theme.intValue)?.title.orEmpty(),
                                    "Bildirimler" to if ((ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()) "Açık" else "Kapalı",
                                    "Konum" to if (granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)) "Verildi" else "Verilmedi",
                                    "Mikrofon" to if (granted(ctx, Manifest.permission.RECORD_AUDIO)) "Verildi" else "Verilmedi",
                                    "APK yükleme" to if (ctx.packageManager.canRequestPackageInstalls()) "Açık" else "Kapalı",
                                    "Ses tanıma" to if (HayalComponents.isInstalled(ctx, HayalComponent.SPEECH)) "Kurulu" else "Kurulmadı"
                                )
                                summary.forEach { (name, value) ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .06f)).padding(9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(name, color = homeMuted(LocalTheme.current), fontSize = 12.sp, modifier = Modifier.weight(1f))
                                        Text(value, color = chapter.color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text("Kurulum tamamlandığında mevcut favoriler, kaynaklar ve kişisel ayarlar silinmez. Kapalı izinler zorla etkinleştirilmez.", color = if (LocalTheme.current.isArtReferenceTheme()) homeInk(LocalTheme.current) else Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
                if (wide) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    SetupHero(chapter, active, Modifier.weight(.8f).fillMaxHeight())
                    Box(Modifier.weight(1.2f).fillMaxHeight()) { content() }
                } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SetupHero(chapter, active, Modifier.fillMaxWidth().height(if (small) 68.dp else 130.dp), compact = true)
                    Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassButton("Geri", Icons.Rounded.ArrowBack) { if (step > 0) step-- else if (completedInitially) onExit() else skipDialog = true }
                // FocusBox preserves TV D-pad focus; footer always stays visible above scrolling content.
                FocusBox(Modifier.width(if (wide) 205.dp else 166.dp).height(if (small) 38.dp else 48.dp).focusRequester(nextFocus),
                    RoundedCornerShape(14.dp), onClick = { if (step < setupChapters.lastIndex) step++ else finishSetup() }) { focused ->
                    Row(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(if (focused) current.color else current.color.copy(alpha = .82f)).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Text(if (step == setupChapters.lastIndex) "HayalOS'u aç" else if (step == 0) "Başla" else "Devam et", color = Color(0xFF09111F), fontSize = 14.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(6.dp))
                        Icon(if (step == setupChapters.lastIndex) Icons.Rounded.CheckCircle else Icons.Rounded.ArrowForward, null, tint = Color(0xFF09111F), modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
    if (skipDialog) AlertDialog(
        onDismissRequest = { skipDialog = false },
        title = { Text("Kurulumu daha sonra tamamla") },
        text = { Text("HayalOS'u şimdi açabilirsin. Kurulum rehberi Ayarlar'da kalır; hiçbir izin veya bileşen zorla etkinleştirilmez.") },
        confirmButton = { TextButton(onClick = { skipDialog = false; finishSetup() }) { Text("HayalOS'u aç") } },
        dismissButton = { TextButton(onClick = { skipDialog = false }) { Text("Kuruluma dön") } }
    )
}
