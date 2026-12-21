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
internal const val HAYAL_SETUP_VERSION = 4
internal fun isHayalSetupComplete(prefs: android.content.SharedPreferences): Boolean =
    prefs.getBoolean("permission_setup_completed", false) &&
        prefs.getInt("setup_completed_version", 0) >= 3

private val SetupGold = Color(0xFFE7C58E)
private data class SetupChapter(val label: String, val title: String, val description: String, val icon: ImageVector)
private val setupChapters = listOf(
    SetupChapter("Hoş geldiniz", "HayalOS'a hoş geldiniz", "Birkaç adımda cihazınızı hazırlayın. Tema, kumanda ve kişiselleştirme seçenekleri sizin kontrolünüzde.", Icons.Rounded.Home),
    SetupChapter("Gerekli izinler", "Özelliklerinizi hazırlayın", "Her kartta iznin amacı, mevcut durumu ve Android'de nasıl açılacağı açıklanır. Yalnızca kullanacağınız işlevler için izin verin.", Icons.Rounded.Security),
    SetupChapter("Bildirim izni", "Gelişmelerden haberdar olun", "HayalOS bildirimleri ve diğer uygulamaların bildirim erişimi birbirinden ayrı izinlerdir.", Icons.Rounded.Notifications),
    SetupChapter("Launcher ayarı", "HayalOS ile başlayın", "Desteklenen cihazlarda Home tuşu HayalOS'u açar. Android'in varsayılan ana ekran seçimini kendiniz onaylayın.", Icons.Rounded.Home),
    SetupChapter("Tamamlandı", "HayalOS hazır", "Kurulum tercihlerinizi gözden geçirin. Kapalı izinler zorla etkinleştirilmez; daha sonra Ayarlar bölümünden değiştirilebilir.", Icons.Rounded.CheckCircle)
)

private fun setupSystem(ctx: Context, action: String, packageUri: Boolean = false) {
    openSystemSettingsSafe(
        context = ctx,
        primaryAction = action,
        packageUri = packageUri,
        helpOnFailure = "Bu cihazda ilgili sistem ekranı bulunamadı. Cihaz ayarlarından manuel kontrol edin."
    )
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
            tile(.025f,.18f,.465f,.28f,theme.hues.b)
            repeat(4) { i -> tile(.505f+(i%2)*.235f,.18f+(i/2)*.145f,.225f,.13f,homePanel(theme)) }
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
    CompositionLocalProvider(LocalFocusSection provides "theme_gallery") {
    Column(Modifier.fillMaxSize().background(homeBackgroundBrush(LocalTheme.current)).padding(18.dp).verticalScroll(rememberHayalScrollState("theme_gallery_scroll")),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PageHeader("Tema galerisi", "Aynı düzen, farklı renk ve arka planlar. İzinler ve kurulum korunur.", onBack)
        SetupThemePicker(ui)
        GlassButton("Tamam", Icons.Rounded.CheckCircle, onClick = onBack)
    }
    }
}

@Composable
internal fun HayalBrandMark(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_hayalos), "HayalOS", modifier)
}

@Composable
private fun SetupHero(chapter: SetupChapter, step: Int, modifier: Modifier, compact: Boolean) {
    val motion = rememberInfiniteTransition(label = "brand-orbit")
    val angle by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(18000), RepeatMode.Restart), label = "angle")
    val pulse by motion.animateFloat(.97f, 1.03f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "pulse")
    val shape = RoundedCornerShape(22.dp)
    Box(modifier.clip(shape).background(Brush.radialGradient(listOf(Color(0xFF31465C), Color(0xFF152538), Color(0xFF0C1521))))
        .border(1.dp, Brush.linearGradient(listOf(Color(0xFFB4C4D5), SetupGold, Color(0xFF52647A))), shape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension * .34f
            drawCircle(SetupGold.copy(.13f), radius * 1.21f, style = Stroke(1.dp.toPx()))
            drawCircle(SetupGold.copy(.35f), radius, style = Stroke(2.dp.toPx()))
            repeat(4) { i ->
                val a = (angle + i * 90f) * Math.PI / 180
                val point = center + Offset((cos(a) * radius * 1.21).toFloat(), (sin(a) * radius * 1.21).toFloat())
                drawCircle(SetupGold.copy(.16f), 8.dp.toPx(), point)
                drawCircle(SetupGold, 2.dp.toPx(), point)
            }
            drawOval(SetupGold.copy(.12f), topLeft = Offset(size.width*.22f, size.height*.76f), size = androidx.compose.ui.geometry.Size(size.width*.56f, size.height*.10f))
        }
        Box(Modifier.size(if (compact) 68.dp else 126.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }, contentAlignment = Alignment.Center) {
            if (step == 0) HayalBrandMark(Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF52647A), Color(0xFF152334))))
                .border(1.dp, SetupGold, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                Icon(chapter.icon, null, tint = SetupGold, modifier = Modifier.size(if (compact) 39.dp else 74.dp))
            }
        }
    }
}

@Composable
private fun SetupAction(text: String, icon: ImageVector, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    FocusBox(modifier.heightIn(min = 38.dp), shape, onClick = onClick) { focused ->
        Row(Modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(
            if (primary) listOf(Color(0xFFFFE5AC), SetupGold, Color(0xFFB78642))
            else listOf(Color(0xFF35475A), Color(0xFF14202D))))
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else SetupGold.copy(.55f), shape).padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
            val ink = if (primary) Color(0xFF18150F) else Color.White
            Icon(icon, null, tint = if (primary) ink else SetupGold, modifier = Modifier.size(19.dp))
            Text(text, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SetupStatus(title: String, description: String, status: String, directions: String, icon: ImageVector, action: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.verticalGradient(listOf(Color(0xDB263749), Color(0xC914202D))))
        .border(1.dp, Color(0xFF46596E), shape).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = SetupGold, modifier = Modifier.size(25.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(status, color = if (status in listOf("Açık","Verildi","Etkin","HayalOS seçili")) Color(0xFF9FD9AC) else SetupGold, fontSize = 11.sp)
            }
        }
        Text(description, color = Color(0xFFDAE3ED), fontSize = 12.sp, lineHeight = 17.sp)
        Text("Nasıl açılır? " + directions, color = SetupGold, fontSize = 11.sp, lineHeight = 16.sp)
        SetupAction(action, icon, Modifier.fillMaxWidth(), onClick = onClick)
    }
}

@Composable
fun HayalSetupPage(ui: UiCtx, onFinish: () -> Unit, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember(ctx) { ctx.getSharedPreferences("hayalos_permission_onboarding", Context.MODE_PRIVATE) }
    val completedInitially = remember { isHayalSetupComplete(prefs) }
    var step by rememberSaveable { mutableIntStateOf(if (completedInitially) 0 else prefs.getInt("setup_step_v4", 0).coerceIn(0,4)) }
    var skipDialog by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var practice by rememberSaveable { mutableIntStateOf(-1) }
    val tv = ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) || ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
    val fire = Build.MANUFACTURER.equals("Amazon",true) || Build.BRAND.equals("Amazon",true) || Build.DEVICE.startsWith("aft",true)
    val device = when { fire -> "Fire TV"; tv -> "Android TV / Google TV / TV Box"; ctx.resources.configuration.smallestScreenWidthDp >= 600 -> "Tablet"; else -> "Telefon" }
    var control by rememberSaveable { mutableStateOf(if (tv || fire) "Kumanda" else "Dokunmatik") }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(observer); onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(step) { if (!completedInitially) prefs.edit().putInt("setup_step_v4",step).apply() }
    fun finishSetup() {
        prefs.edit().putBoolean("permission_setup_completed",true).putBoolean("permission_center_seen",true)
            .putInt("setup_completed_version",HAYAL_SETUP_VERSION).putString("setup_device",device).putString("setup_control",control)
            .remove("setup_step_v2").remove("setup_step_v3").remove("setup_step_v4").apply()
        onFinish()
    }
    val single = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val multiple = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        refresh++
        if (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true || grants[Manifest.permission.ACCESS_FINE_LOCATION] == true)
            nearestCityFromLastLocation(ctx)?.let { ui.cfg.setInt("city",ui.cfg.city,it) }
    }
    fun ask(permission: String) { runCatching { single.launch(permission) }.onFailure { setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) } }
    fun askMany(permissions: Array<String>) { runCatching { multiple.launch(permissions) }.onFailure { setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) } }
    fun status(value: Boolean) = if(value) "Açık" else "Kapalı · isteğe bağlı"
    val nextFocus = remember { FocusRequester() }
    LaunchedEffect(step) {
        val epoch = HayalFocusHub.userNavigationEpoch()
        delay(120)
        if (!skipDialog && HayalFocusHub.dialogStack.depth() == 0 && HayalFocusHub.userNavigationEpoch() == epoch) {
            nextFocus.safeRequest()
        }
    }
    BackHandler { if(step>0) step-- else if(completedInitially) onExit() else skipDialog=true }
    val checks = remember(refresh) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val pm = ctx.packageManager
        val files = fullMediaPermissions()
        val loc = granted(ctx,Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx,Manifest.permission.ACCESS_FINE_LOCATION)
        val media = files.count { granted(ctx,it) }
        val battery = runCatching { (ctx.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isIgnoringBatteryOptimizations(ctx.packageName) }.getOrDefault(false)
        val home = readHomeRoleState(ctx) == SystemAccessState.GRANTED
        val alarm = Build.VERSION.SDK_INT < 31 || runCatching { (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms() }.getOrDefault(false)
        val nearby = Build.VERSION.SDK_INT < 31 || (granted(ctx,Manifest.permission.BLUETOOTH_CONNECT) && granted(ctx,Manifest.permission.BLUETOOTH_ADVERTISE))
        val requested = runCatching { pm.getPackageInfo(ctx.packageName,PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toSet() }.getOrDefault(emptySet())
        SetupChecks(loc,media,files.size,nm.areNotificationsEnabled(),notificationListenerGranted(ctx),accessibilityServiceEnabled(ctx,HayalRemoteAccessibilityService::class.java),
            accessibilityServiceEnabled(ctx,com.hayalos.launcher.service.FireTvHomeRedirectService::class.java),home,alarm,nearby,battery,pm.canRequestPackageInstalls(),granted(ctx,Manifest.permission.RECORD_AUDIO),requested)
    }
    val theme = LocalTheme.current
    CompositionLocalProvider(LocalFocusSection provides "hayal_setup_step_$step") {
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackgroundBrush(theme))) {
        val wide = maxWidth >= 680.dp
        val short = maxHeight < 400.dp
        Column(Modifier.fillMaxSize().padding(horizontal = if(wide) 18.dp else 10.dp, vertical = if(short) 6.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                HayalBrandMark(Modifier.size(34.dp))
                Column(Modifier.weight(1f)) {
                    Text("HAYALOS  /  KURULUM",color=SetupGold,fontSize=12.sp,fontWeight=FontWeight.Black,letterSpacing=1.4.sp)
                    Text(device+" • Android "+Build.VERSION.RELEASE,color=homeMuted(theme),fontSize=10.sp,maxLines=1)
                }
                SetupAction("Daha sonra",Icons.Rounded.Close,Modifier.width(112.dp)){if(completedInitially)onExit() else skipDialog=true}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                setupChapters.forEachIndexed { index, item ->
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(if(short) 23.dp else 29.dp).clip(CircleShape).background(if(index<=step) SetupGold else Color(0xFF243548))
                            .border(1.dp,SetupGold.copy(.75f),CircleShape),contentAlignment=Alignment.Center) {
                            Text(if(index<step) "✓" else (index+1).toString(),color=if(index<=step) Color(0xFF17130C) else SetupGold,fontSize=12.sp,fontWeight=FontWeight.Bold)
                        }
                        Box(Modifier.fillMaxWidth().height(2.dp).background(if(index<=step)SetupGold else Color(0xFF405065)))
                        if(wide || index==step) Text(item.label,color=if(index==step)SetupGold else homeMuted(theme),fontSize=if(wide)10.sp else 9.sp,maxLines=1,textAlign=TextAlign.Center)
                    }
                }
            }
            AnimatedContent(targetState=step,modifier=Modifier.weight(1f).fillMaxWidth(),transitionSpec={
                val forward=targetState>initialState
                (fadeIn(tween(220))+slideInHorizontally(tween(260)){if(forward)it/10 else -it/10}) togetherWith
                    (fadeOut(tween(160))+slideOutHorizontally(tween(200)){if(forward)-it/12 else it/12})
            },label="premium-setup"){ active ->
                val chapter=setupChapters[active]
                val content: @Composable ()->Unit = {
                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(Color(0xE6263646),Color(0xE60D1722))))
                        .border(1.dp,Color(0xFF64788D),RoundedCornerShape(16.dp)).verticalScroll(rememberHayalScrollState("hayal_setup_step_$active")).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                        Text(chapter.title,color=Color.White,fontSize=if(wide)25.sp else 21.sp,fontWeight=FontWeight.Bold)
                        Text(chapter.description,color=Color(0xFFD2DEEA),fontSize=12.sp,lineHeight=18.sp)
                        when(active){
                            0 -> {
                                Text("Tema seçimi",color=SetupGold,fontWeight=FontWeight.Bold);SetupThemePicker(ui)
                                Text("Kontrol yöntemi",color=SetupGold,fontWeight=FontWeight.Bold)
                                listOf("Kumanda","Dokunmatik","Gamepad","Fare").forEach { label ->
                                    SetupAction((if(control==label)"✓ " else "")+label,Icons.Rounded.SettingsRemote,Modifier.fillMaxWidth()){control=label}
                                }
                                Text("Yön tuşları ile gezin, OK ile seç, Geri ile dön. Dokunmatik ve fare desteği korunur.",color=Color.White,fontSize=12.sp)
                            }
                            1 -> {
                                SetupStatus("Fotoğraf, video ve ses","Kendi dosyalarını açmak için. Android 14+ seçili görsellerle sınırlı erişime izin verebilir.",if(checks.media==checks.mediaTotal)"Verildi" else if(checks.media>0)"Kısmi erişim" else "İsteğe bağlı","İzin ver veya yalnızca istediğiniz dosyaları seçin. Reddedildiyse uygulama ayarlarından değiştirin.",Icons.Rounded.FolderOpen,"Medya iznini yönet"){if(checks.media>0)setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) else askMany(mediaPermissions())}
                                SetupStatus("Konum","Hava durumu ve namaz vakitleri için şehir seçimi. Arka plan konumu istenmez.",status(checks.location),"Uygulamayı kullanırken izin ver veya şehri manuel seç.",Icons.Rounded.LocationOn,"Konum izni"){if(checks.location)setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) else askMany(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION))}
                                SetupStatus("Mikrofon","HayPlayer canlı altyazı ve sesli özellikler. İzin verilmesi tek başına kayıt başlatmaz.",status(checks.mic),"Android izin ekranında onayla; istediğin zaman kapat.",Icons.Rounded.Mic,"Mikrofon izni"){if(checks.mic)setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) else ask(Manifest.permission.RECORD_AUDIO)}
                                if(Build.VERSION.SDK_INT>=31)SetupStatus("Yakındaki cihazlar / Bluetooth","HayCast Bluetooth bağlantısı için.",status(checks.nearby),"Yakındaki cihazlar iznini onayla.",Icons.Rounded.Bluetooth,"Bluetooth izni"){if(checks.nearby)setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true) else askMany(arrayOf(Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE))}
                                SetupStatus("Kumanda köprüsü / erişilebilirlik","Gelişmiş kumanda ve uygulama değiştirme için özel erişim; normal launcher için zorunlu değil.",status(checks.remote),"Erişilebilirlik > HayalOS Sistem Uygulama Değiştirici > etkinleştir. Android kısıtlarsa uygulama bilgisi ekranındaki izin açıklamasını incele.",Icons.Rounded.SettingsRemote,"Erişilebilirlik ayarları"){setupSystem(ctx,Settings.ACTION_ACCESSIBILITY_SETTINGS)}
                                if(Build.VERSION.SDK_INT>=31)SetupStatus("Kesin alarm","Namaz vakitleri ve zamanlı hatırlatmalar için.",status(checks.alarm),"Özel uygulama erişimi > Alarmlar ve hatırlatıcılar > HayalOS.",Icons.Rounded.Notifications,"Alarm erişimi"){setupSystem(ctx,Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,true)}
                                SetupStatus("APK yükleme","Güncellemeler ve imzalı bileşenler. Her APK ayrı kullanıcı onayı ister.",status(checks.install),"Bilinmeyen uygulamaları yükle > HayalOS > bu kaynaktan izin ver.",Icons.Rounded.Extension,"Yükleme izni"){setupSystem(ctx,Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,true)}
                                SetupStatus("Pil ve arka plan","Bağlantı ve bildirim gecikmelerini azaltabilir. Zorunlu değil.",if(checks.battery)"Etkin" else "Standart pil yönetimi","Pil optimizasyonu > HayalOS. Üreticiye göre menü değişebilir.",Icons.Rounded.Settings,"Pil ayarları"){setupSystem(ctx,Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)}
                                if("android.permission.SYSTEM_ALERT_WINDOW" in checks.requested)SetupStatus("Ekran üstünde gösterme","Desteklenen yüzen kontroller için.",status(Settings.canDrawOverlays(ctx)),"Özel erişim > Diğer uygulamaların üzerinde göster.",Icons.Rounded.Settings,"Ekran üstü izni"){setupSystem(ctx,Settings.ACTION_MANAGE_OVERLAY_PERMISSION,true)}
                                if("android.permission.WRITE_SETTINGS" in checks.requested)SetupStatus("Sistem ayarları","Desteklenen cihaz ayarları için.",status(Settings.System.canWrite(ctx)),"Özel erişim > Sistem ayarlarını değiştirme.",Icons.Rounded.Settings,"Sistem ayarları izni"){setupSystem(ctx,Settings.ACTION_MANAGE_WRITE_SETTINGS,true)}
                                Text("Ekran paylaşımı her oturumda Android'in ekran yakalama onayını ister. İnternet ve ağ erişimi normal izinlerdir; ayrı onay ekranı yoktur.",color=Color(0xFFD2DEEA),fontSize=11.sp)
                                SetupAction("Diğer özel erişimler ve dosya seçimi",Icons.Rounded.Security,Modifier.fillMaxWidth()){ui.go("permissions")}
                                SetupAction("Ses tanıma bileşeni (isteğe bağlı)",Icons.Rounded.Mic,Modifier.fillMaxWidth()){HayalComponents.openInstaller(ctx,HayalComponent.SPEECH)}
                            }
                            2 -> {
                                SetupStatus("HayalOS bildirimleri","Güncelleme, indirme, vakit ve bağlantı uyarıları.",status(checks.notifications),"Android 13+ izin penceresini onayla; eski sürümlerde uygulama bildirim ayarını aç.",Icons.Rounded.Notifications,"Bildirimleri yönet"){
                                    if(Build.VERSION.SDK_INT>=33 && !granted(ctx,Manifest.permission.POST_NOTIFICATIONS))ask(Manifest.permission.POST_NOTIFICATIONS)
                                    else if(runCatching {ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,ctx.packageName))}.isFailure)setupSystem(ctx,Settings.ACTION_APPLICATION_DETAILS_SETTINGS,true)
                                }
                                SetupStatus("Diğer uygulamaların bildirimleri","HayalOS bildirim merkezi için ayrı, hassas erişim; bildirim içeriklerini okuyabilir.",status(checks.listener),"Ayarlar > Bildirim erişimi > HayalOS. Dışarıdan yüklenen APK'da kısıtlı ayar uyarısı varsa Android'in uygulama bilgisi ve güvenlik açıklamasını inceleyin.",Icons.Rounded.Security,"Bildirim erişimini yönet"){setupSystem(ctx,Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)}
                                SetupAction("Kısıtlı ayar yardımı ve bildirim kategorileri",Icons.Rounded.Settings,Modifier.fillMaxWidth()){ui.go("permissions")}
                                Text("Örnek bildirimler",color=SetupGold,fontWeight=FontWeight.Bold)
                                Text("↻ Güncelleme hazır — yeni sürüm indirilebilir.\n✓ İndirme tamamlandı — dosya hazır.",color=Color.White,fontSize=12.sp,lineHeight=20.sp)
                            }
                            3 -> {
                                SetupStatus("Varsayılan ana ekran","Home tuşunun HayalOS'u açması için Android ana ekran rolünü seç.",if(checks.home)"HayalOS seçili" else "Henüz seçilmedi","1. Ana ekran ayarını aç. 2. HayalOS'u seç. 3. Varsa her zaman kullan seçeneğini onayla.",Icons.Rounded.Home,"Launcher olarak ayarla"){requestHayalOsHomeRole(ctx)}
                                if(fire)SetupStatus("Fire TV Home yönlendirmesi","Fire OS bazı sürümlerde varsayılan launcher değişimine izin vermez. Desteklenen cihazlarda isteğe bağlı erişilebilirlik hizmeti kullanılabilir.",status(checks.fire),"Erişilebilirlik > HayalOS Fire TV Ana Ekran Yönlendirme. Cihaz desteklemiyorsa HayalOS'u uygulamalar listesinden aç.",Icons.Rounded.SettingsRemote,"Fire TV erişimini yönet"){setupSystem(ctx,Settings.ACTION_ACCESSIBILITY_SETTINGS)}
                                Text("Kumanda testi",color=SetupGold,fontWeight=FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                    listOf("TV","Film","Dizi").forEachIndexed { i,label ->
                                        SetupAction((if(practice==i)"✓ " else "")+label,Icons.Rounded.PlayArrow,Modifier.weight(1f)){practice=i}
                                    }
                                }
                                if(practice>=0)Text("Seçim başarılı.",color=SetupGold,fontSize=12.sp)
                            }
                            else -> {
                                listOf("Cihaz" to device,"Kontrol" to control,"Tema" to Themes.getOrNull(ui.cfg.theme.intValue)?.title.orEmpty(),"Bildirimler" to status(checks.notifications),"Bildirim erişimi" to status(checks.listener),"Ana ekran" to if(checks.home)"HayalOS seçili" else "Seçilmedi","Medya" to if(checks.media>0)"Erişim var" else "Verilmedi","Konum" to status(checks.location),"Kumanda köprüsü" to status(checks.remote)).forEach { (name,value) ->
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White.copy(.06f)).padding(8.dp)){
                                        Text(name,color=Color.White,fontSize=12.sp,modifier=Modifier.weight(1f));Text(value,color=SetupGold,fontSize=11.sp)
                                    }
                                }
                                SetupAction("İzinleri gözden geçir",Icons.Rounded.Security,Modifier.fillMaxWidth()){step=1}
                                Text("HayPlayer, HayBook, HayCast, uygulamalar ve oyunlar ana ekrandan açılır. Mevcut verileriniz korunur.",color=Color(0xFFD2DEEA),fontSize=12.sp)
                            }
                        }
                    }
                }
                if(wide)Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    SetupHero(chapter,active,Modifier.weight(.8f).fillMaxHeight(),false)
                    Box(Modifier.weight(1.4f).fillMaxHeight()){content()}
                }else Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    if(!short)SetupHero(chapter,active,Modifier.fillMaxWidth().height(100.dp),true)
                    Box(Modifier.weight(1f).fillMaxWidth()){content()}
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                SetupAction("Geri",Icons.Rounded.ArrowBack,Modifier.weight(1f)){if(step>0)step-- else if(completedInitially)onExit() else skipDialog=true}
                SetupAction(if(step==4)"HayalOS'u aç" else if(step==0)"Başla" else "Devam et",if(step==4)Icons.Rounded.CheckCircle else Icons.Rounded.ArrowForward,Modifier.weight(1.5f).focusRequester(nextFocus),primary=true){if(step<4)step++ else finishSetup()}
            }
        }
    }
    }
    if(skipDialog)AlertDialog(
        onDismissRequest={skipDialog=false},
        title={
            HayalDialogFocusGuard("hayal_setup_skip_dialog")
            Text("Kurulumu daha sonra tamamla")
        },
        text={
            CompositionLocalProvider(LocalFocusSection provides "hayal_setup_skip_dialog"){
                Text("HayalOS şimdi açılır. İzinleri ve kurulum rehberini Ayarlar'dan yeniden açabilirsiniz.")
            }
        },
        confirmButton={TextButton(onClick={skipDialog=false;finishSetup()}){Text("HayalOS'u aç")}},
        dismissButton={TextButton(onClick={skipDialog=false}){Text("Kuruluma dön")}}
    )
}
private data class SetupChecks(val location:Boolean,val media:Int,val mediaTotal:Int,val notifications:Boolean,val listener:Boolean,val remote:Boolean,val fire:Boolean,val home:Boolean,val alarm:Boolean,val nearby:Boolean,val battery:Boolean,val install:Boolean,val mic:Boolean,val requested:Set<String>)
