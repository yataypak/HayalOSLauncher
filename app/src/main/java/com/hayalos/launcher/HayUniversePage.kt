package com.hayalos.launcher

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent as NativeKey
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
import java.net.URLEncoder
import kotlin.math.*

private val UniverseGold=Color(0xFFE7C58E)
private val UniverseInk=Color(0xFFE7EEF7)
private val UniverseMuted=Color(0xFFB4C4D6)
private val universeShape=RoundedCornerShape(15.dp)
private data class UniverseModule(val name:String,val subtitle:String,val icon:ImageVector,val tint:Color)
private val universeScenes=listOf("Şömine","Akvaryum","Yağmur","Uzay","Kar","Gün batımı","Kuzey ışıkları","Okyanus")
private val universeModules=listOf(
    UniverseModule("HayWorld","Dünya • kültür • doğa",Icons.Rounded.Public,Color(0xFF2C8B9D)),
    UniverseModule("HayTime","Tarih • uygarlık • keşifler",Icons.Rounded.History,Color(0xFF9D724A)),
    UniverseModule("HayVision","Atmosfer • hareketli sahneler",Icons.Rounded.AutoAwesome,Color(0xFF7165A5)),
    UniverseModule("HayFamily","Bilgi yarışması • çizim",Icons.Rounded.People,Color(0xFFAA6378)),
    UniverseModule("HayLab","Uzay • fizik • deneyler",Icons.Rounded.Science,Color(0xFF4475B2))
)
private data class UniversePlace(val name:String,val region:String,val lat:Double,val lon:Double,val text:String,val query:String)
private val universePlaces=listOf(
    UniversePlace("Göbeklitepe","Türkiye",37.223,38.922,"Şanlıurfa yakınındaki Neolitik anıt alanı, yaklaşık 12 bin yıllık insanlık tarihine ışık tutar.","Göbekli Tepe"),
    UniversePlace("İstanbul","Türkiye",41.01,28.97,"Asya ve Avrupa arasında yer alan İstanbul, Roma, Bizans ve Osmanlı tarihinin önemli merkezidir.","Istanbul Bosphorus"),
    UniversePlace("Gize","Mısır",29.98,31.13,"Gize piramitleri Eski Mısır'ın mühendislik ve mimari mirasıdır.","Giza pyramids"),
    UniversePlace("Roma","İtalya",41.90,12.49,"Antik Roma'dan Rönesans'a uzanan tarihî katmanlar barındırır.","Colosseum Rome"),
    UniversePlace("Machu Picchu","Peru",-13.16,-72.55,"And Dağları'ndaki İnka yerleşimi, taş mimarisi ve dağ manzaralarıyla tanınır.","Machu Picchu"),
    UniversePlace("Kyoto","Japonya",35.01,135.77,"Tarihî tapınakları, bahçeleri ve geleneksel mimarisiyle tanınır.","Kyoto temple"),
    UniversePlace("Büyük Set Resifi","Avustralya",-18.3,147.7,"Dünyanın en büyük mercan resifi sistemi, çok sayıda deniz canlısını barındırır.","Great Barrier Reef"),
    UniversePlace("Kapadokya","Türkiye",38.64,34.83,"Volkanik tüfün aşınmasıyla oluşmuş peri bacaları ve kaya yerleşimleriyle bilinir.","Cappadocia fairy chimneys"),
    UniversePlace("Serengeti","Tanzanya",-2.33,34.83,"Savan ekosistemi ve büyük göçlerle bilinen doğal yaşam alanıdır.","Serengeti wildlife")
)
private data class UniverseEra(val date:String,val name:String,val text:String,val query:String)
private val universeEras=listOf(
    UniverseEra("MÖ 9600 dolayları","Göbeklitepe","Erken Neolitik topluluklar büyük taş anıtlar inşa etti.","Göbekli Tepe"),
    UniverseEra("MÖ 2600 dolayları","Mısır piramitleri","Eski Krallık döneminde büyük piramitler inşa edildi.","Pyramids of Giza"),
    UniverseEra("622","Hicret","Hz. Muhammed'in Mekke'den Medine'ye hicreti İslam tarihinde bir dönüm noktasıdır.","Medina historic"),
    UniverseEra("1071","Malazgirt","Selçuklular ile Bizans arasındaki savaş Anadolu tarihini etkiledi.","Battle of Manzikert"),
    UniverseEra("1453","İstanbul'un fethi","Osmanlı döneminde İstanbul başkent oldu.","Constantinople 1453"),
    UniverseEra("1450'ler","Matbaa","Avrupa'da hareketli metal harfli baskı yaygınlaşmaya başladı.","Gutenberg printing press"),
    UniverseEra("1923","Türkiye Cumhuriyeti","29 Ekim'de Cumhuriyet ilan edildi.","Republic of Turkey 1923"),
    UniverseEra("1969","Ay'a ilk insanlı iniş","Apollo 11 görevi insanları Ay yüzeyine ulaştırdı.","Apollo 11 moon"),
    UniverseEra("1991","World Wide Web","Web kamuya açılmaya başladı.","World Wide Web history")
).let{it.sortedBy{era->when(era.name){"Matbaa"->1450;"İstanbul'un fethi"->1453;else->era.date.substringBefore(' ').toIntOrNull()?:when(era.name){"Göbeklitepe"->-9600;"Mısır piramitleri"->-2600;else->0}}}}
private data class UniversePlanet(val name:String,val radius:Float,val period:Double,val tint:Color,val info:String,val gravity:Double)
private val universePlanets=listOf(
    UniversePlanet("Merkür",.12f,88.0,Color(0xFFB2A59A),"Güneş'e en yakın gezegen.",3.7),
    UniversePlanet("Venüs",.21f,225.0,Color(0xFFD5AE73),"Yoğun karbondioksit atmosferi vardır.",8.87),
    UniversePlanet("Dünya",.30f,365.25,Color(0xFF479BC8),"Sıvı su ve bilinen yaşam barındırır.",9.81),
    UniversePlanet("Mars",.39f,687.0,Color(0xFFD46B50),"Demir oksit nedeniyle kızıl görünür.",3.71),
    UniversePlanet("Jüpiter",.53f,4333.0,Color(0xFFD5B39C),"Güneş sisteminin en büyük gezegeni.",24.79),
    UniversePlanet("Satürn",.66f,10759.0,Color(0xFFD8C38E),"Belirgin halka sistemiyle tanınır.",10.44),
    UniversePlanet("Uranüs",.79f,30689.0,Color(0xFF80D6D4),"Dönme ekseni çok eğiktir.",8.69),
    UniversePlanet("Neptün",.92f,60190.0,Color(0xFF536CCA),"Güneş'ten en uzaktaki gezegendir.",11.15)
)
private data class UniverseQuestion(val q:String,val options:List<String>,val answer:Int,val explain:String)
private val universeQuiz=listOf(
    UniverseQuestion("Dünya'nın doğal uydusu hangisidir?",listOf("Mars","Ay","Venüs","Güneş"),1,"Ay, Dünya'nın doğal uydusudur."),
    UniverseQuestion("Göbeklitepe hangi ilimizdedir?",listOf("Gaziantep","Şanlıurfa","Mardin","Konya"),1,"Göbeklitepe Şanlıurfa yakınındadır."),
    UniverseQuestion("Güneş sisteminin en büyük gezegeni?",listOf("Dünya","Satürn","Jüpiter","Mars"),2,"Jüpiter en büyük gezegendir."),
    UniverseQuestion("Türkiye Cumhuriyeti hangi yıl ilan edildi?",listOf("1920","1922","1923","1938"),2,"29 Ekim 1923."),
    UniverseQuestion("İnsanlar ilk kez hangi yıl Ay'a indi?",listOf("1957","1961","1969","1975"),2,"Apollo 11, 1969."),
    UniverseQuestion("Bitkiler fotosentezde hangi gazı kullanır?",listOf("Helyum","Karbondioksit","Azot","Neon"),1,"Karbondioksit ve su, ışık enerjisiyle organik maddelere dönüştürülür."),
    UniverseQuestion("Machu Picchu hangi ülkededir?",listOf("Peru","Mısır","İtalya","Japonya"),0,"İnka yerleşimi Peru'dadır."),
    UniverseQuestion("En uzak gezegen hangisidir?",listOf("Merkür","Mars","Neptün","Venüs"),2,"Neptün, Güneş'ten en uzak gezegendir.")
)
internal object HayUniverseMath {
    fun fallDistance(seconds:Double,gravity:Double,height:Double)= (gravity*seconds.coerceAtLeast(0.0).pow(2)/2).coerceIn(0.0,height)
    fun next(index:Int,size:Int,delta:Int)=if(size<=0)0 else Math.floorMod(index+delta,size)
    fun axisDirection(x:Float,y:Float,deadZone:Float=.55f):Int? {
        if(max(abs(x),abs(y))<deadZone)return null
        return if(abs(x)>abs(y))if(x>0)NativeKey.KEYCODE_DPAD_RIGHT else NativeKey.KEYCODE_DPAD_LEFT
        else if(y>0)NativeKey.KEYCODE_DPAD_DOWN else NativeKey.KEYCODE_DPAD_UP
    }
}
@Composable
private fun UniversePanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.clip(universeShape).background(Brush.verticalGradient(listOf(Color(0xEB273B50),Color(0xF20E1A29))))
        .border(1.dp,Color(0x99748DA5),universeShape).padding(12.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
}
@Composable
private fun UniverseButton(label:String,icon:ImageVector,modifier:Modifier=Modifier,selected:Boolean=false,action:()->Unit) {
    FocusBox(modifier.heightIn(min=38.dp),RoundedCornerShape(9.dp),selected=selected,bareSurface=true,onClick=action){focused->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(if(selected||focused)listOf(Color(0xFF6F583B),Color(0xFF30271D))else listOf(Color(0xFF435870),Color(0xFF182838))))
            .border(if(focused)2.dp else 1.dp,if(focused)Color.White else if(selected)UniverseGold else Color(0xFF60758B),RoundedCornerShape(9.dp)).padding(8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)){
            Icon(icon,null,tint=UniverseGold,modifier=Modifier.size(18.dp))
            Text(label,color=UniverseInk,fontSize=12.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}
private fun universeActivity(context:Context):MainActivity? {
    var c:Context?=context
    while(c!=null){if(c is MainActivity)return c;val next=(c as? ContextWrapper)?.baseContext;if(next===c)return null;c=next}
    return null
}
@Composable
internal fun HayUniversePage(ui:UiCtx,onBack:()->Unit) {
    val ctx=LocalContext.current
    val prefs=remember(ctx){ctx.getSharedPreferences("hayalos_universe",Context.MODE_PRIVATE)}
    var module by rememberSaveable{mutableIntStateOf(-1)}
    var help by rememberSaveable{mutableStateOf(false)}
    var motion by rememberSaveable{mutableStateOf(prefs.getBoolean("motion",true))}
    var playing by rememberSaveable{mutableStateOf(true)}
    var sound by rememberSaveable{mutableStateOf(prefs.getBoolean("sound",false))}
    var volume by rememberSaveable{mutableFloatStateOf(prefs.getFloat("volume",.35f).coerceIn(0f,1f))}
    var autoRotate by rememberSaveable{mutableStateOf(false)}
    var twoPlayers by rememberSaveable{mutableStateOf(false)}
    var scoreTwo by rememberSaveable{mutableIntStateOf(0)}
    var favoriteView by rememberSaveable{mutableStateOf(false)}
    var place by rememberSaveable{mutableIntStateOf(0)}
    var era by rememberSaveable{mutableIntStateOf(0)}
    var planet by rememberSaveable{mutableIntStateOf(2)}
    var scene by rememberSaveable{mutableIntStateOf(0)}
    var lab by rememberSaveable{mutableIntStateOf(0)}
    var family by rememberSaveable{mutableIntStateOf(0)}
    var quiz by rememberSaveable{mutableIntStateOf(0)}
    var score by rememberSaveable{mutableIntStateOf(0)}
    var answer by rememberSaveable{mutableIntStateOf(-1)}
    var finished by rememberSaveable{mutableStateOf(false)}
    var rotation by rememberSaveable{mutableFloatStateOf(-universePlaces[0].lon.toFloat())}
    var latitude by rememberSaveable{mutableFloatStateOf(universePlaces[0].lat.toFloat())}
    var zoom by rememberSaveable{mutableFloatStateOf(1f)}
    var full by rememberSaveable{mutableStateOf(false)}
    var bookmarks by remember{mutableStateOf(prefs.getStringSet("bookmarks",emptySet()).orEmpty().toSet())}
    val first=remember{FocusRequester()}
    fun back(){when{help->help=false;full->full=false;favoriteView->favoriteView=false;module>=0->module=-1;else->onBack()}}
    fun step(delta:Int){when(module){0->{place=HayUniverseMath.next(place,universePlaces.size,delta);rotation=-universePlaces[place].lon.toFloat();latitude=universePlaces[place].lat.toFloat()};1->era=HayUniverseMath.next(era,universeEras.size,delta);2->scene=HayUniverseMath.next(scene,universeScenes.size,delta);3->family=HayUniverseMath.next(family,2,delta);4->planet=HayUniverseMath.next(planet,universePlanets.size,delta);else->module=if(delta>0)0 else 4}}
    fun mark(id:String){bookmarks=if(id in bookmarks)bookmarks-id else bookmarks+id;prefs.edit().putStringSet("bookmarks",bookmarks).apply()}
    BackHandler{back()}
    LaunchedEffect(module,help,full,favoriteView){withFrameNanos{};runCatching{first.requestFocus()}}
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var foreground by remember{mutableStateOf(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))}
    DisposableEffect(lifecycle){val observer=androidx.lifecycle.LifecycleEventObserver{_,_->foreground=lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)};lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}}
    val running=motion&&playing&&!help&&foreground
    UniverseSoundEffect(scene, module==2 && sound && playing && !help && foreground,volume)
    var time by remember{mutableFloatStateOf(0f)}
    LaunchedEffect(running,module){
        if(running && (module in listOf(2,4) || module==0&&autoRotate)) {
            var previous=0L
            while(true){withFrameNanos{now->if(previous!=0L)time=(time+((now-previous)/1e9).toFloat().coerceAtMost(.1f))%100000f;previous=now};delay(24)}
        }
    }
    LaunchedEffect(running,autoRotate,module){if(running&&autoRotate&&module==0){while(true){delay(50);rotation=(rotation+.45f)%360f}}}
    // Physical and HayCast analog controllers use the same focus-navigation path.
    DisposableEffect(ctx){
        val owner=universeActivity(ctx)
        var last=0L;var lastDirection:Int?=null
        val handler:(MotionEvent)->Boolean={event->
            val x=event.getAxisValue(MotionEvent.AXIS_X);val y=event.getAxisValue(MotionEvent.AXIS_Y)
            val code=HayUniverseMath.axisDirection(x,y)?:HayUniverseMath.axisDirection(event.getAxisValue(MotionEvent.AXIS_HAT_X),event.getAxisValue(MotionEvent.AXIS_HAT_Y))?:HayUniverseMath.axisDirection(event.getAxisValue(MotionEvent.AXIS_Z),event.getAxisValue(MotionEvent.AXIS_RZ))
            val now=android.os.SystemClock.uptimeMillis()
            if(code==null)lastDirection=null
            else if(code!=lastDirection || now-last>=180){last=now;lastDirection=code;dispatchPhoneRemoteKey(ctx,code)}
            true
        }
        owner?.universeJoystickHandler=handler
        onDispose{if(owner != null && owner.universeJoystickHandler===handler)owner.universeJoystickHandler=null}
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF263D55),Color(0xFF101D2E),Color(0xFF090F19))))
        .onPreviewKeyEvent{event->
            val key=event.nativeKeyEvent.keyCode
            val supported=key in setOf(NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START,NativeKey.KEYCODE_BUTTON_A,NativeKey.KEYCODE_BUTTON_B,NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_BUTTON_Y,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_MEDIA_STOP,NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_BUTTON_L2,NativeKey.KEYCODE_BUTTON_R2,NativeKey.KEYCODE_BUTTON_THUMBL,NativeKey.KEYCODE_BUTTON_THUMBR,NativeKey.KEYCODE_MEDIA_REWIND,NativeKey.KEYCODE_MEDIA_FAST_FORWARD) || key in NativeKey.KEYCODE_0..NativeKey.KEYCODE_5
            if(!supported)false else{
                if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0)when(key){
                    NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START->help=!help
                    NativeKey.KEYCODE_BUTTON_A->dispatchPhoneRemoteKey(ctx,NativeKey.KEYCODE_DPAD_CENTER)
                    NativeKey.KEYCODE_BUTTON_B->back()
                    NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE->playing=!playing
                    NativeKey.KEYCODE_BUTTON_Y->if(module>=0)full=!full
                    NativeKey.KEYCODE_MEDIA_STOP->playing=false
                    NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_BUTTON_R1->step(1)
                    NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_MEDIA_REWIND->step(-1)
                    NativeKey.KEYCODE_MEDIA_FAST_FORWARD->step(1)
                    NativeKey.KEYCODE_BUTTON_L2->if(module==0)zoom=(zoom-.1f).coerceAtLeast(.7f)else step(-1)
                    NativeKey.KEYCODE_BUTTON_R2->if(module==0)zoom=(zoom+.1f).coerceAtMost(1.35f)else step(1)
                    NativeKey.KEYCODE_BUTTON_THUMBL->if(module==0){rotation=-universePlaces[place].lon.toFloat();latitude=universePlaces[place].lat.toFloat()}else{playing=!playing}
                    NativeKey.KEYCODE_BUTTON_THUMBR->if(module>=0)full=!full
                    NativeKey.KEYCODE_0->{module=-1;full=false;help=false;favoriteView=false}
                    in NativeKey.KEYCODE_1..NativeKey.KEYCODE_5->{module=key-NativeKey.KEYCODE_1;full=false;help=false;favoriteView=false;playing=true}
                }
                true
            }
        }){
        val wide=maxWidth>=700.dp
        val sceneHeight=if(full) (maxHeight-76.dp).coerceAtLeast(120.dp) else if(wide)(maxHeight*.59f).coerceIn(150.dp,430.dp) else 230.dp
        Column(Modifier.fillMaxSize().padding(if(wide)12.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(!full)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                UniverseButton("Geri",Icons.Rounded.ArrowBack,Modifier.widthIn(max=100.dp)){back()}
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_hayuniverse),null,Modifier.size(42.dp))
                Column(Modifier.weight(1f)){Text(if(module<0)"HayUniverse" else universeModules[module].name,color=UniverseGold,fontSize=if(wide)25.sp else 19.sp,fontWeight=FontWeight.Black);Text(if(module<0)"Dünyayı, zamanı ve evreni keşfet" else universeModules[module].subtitle,color=UniverseMuted,fontSize=10.sp,maxLines=1)}
                UniverseButton(if(wide)"Kumanda" else "?",Icons.Rounded.SettingsRemote,Modifier.widthIn(max=110.dp)){help=!help}
            }
            if(help){
                UniversePanel(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){
                    Text("Kumanda ve erişim",color=UniverseGold,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text("Yön tuşları: odak • OK / A: seç • Geri / B: önceki ekran\nMenü / Start: bu yardım • X / Oynat: animasyonu durdur veya başlat\nY / Tam ekran: sahneyi büyüt • L1/R1 veya Önceki/Sonraki: içeriği değiştir\n0: merkez • 1–5: modül kısayolları • L2/R2: küre yakınlaştırma veya içerik geçişi.\nHayCast eşleşmiş telefon kumandası aynı Android tuşlarını kullanır. Dokunmatik ve fareyle kartlar seçilebilir.",color=UniverseInk,lineHeight=21.sp,fontSize=13.sp)
                    UniverseButton(if(motion)"Animasyonlar açık" else "Animasyonlar kapalı",Icons.Rounded.AutoAwesome,Modifier.fillMaxWidth(),motion){motion=!motion;prefs.edit().putBoolean("motion",motion).apply()}
                    Text("Favoriler: "+bookmarks.size+" • Çevrimdışı içerikler için bağlantı gerekmez. Çevrimiçi görsel arşivler isteğe bağlıdır.",color=UniverseMuted,fontSize=12.sp)
                    UniverseButton("Kapat",Icons.Rounded.Close,Modifier.fillMaxWidth().focusRequester(first)){help=false}
                }
            }else if(module<0){
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    UniversePanel(Modifier.fillMaxWidth()){
                        Text("KEŞİF MERKEZİ  /  BEŞ DÜNYA",color=UniverseGold,fontSize=11.sp,letterSpacing=2.sp)
                        Text("Her ekran yeni bir keşif.",color=UniverseInk,fontSize=if(wide)27.sp else 22.sp,fontWeight=FontWeight.Bold)
                        Text("İnteraktif dünya küresi, tarih, atmosfer, aile etkinlikleri ve bilim simülasyonları.",color=UniverseMuted,fontSize=13.sp)
                    }
                    universeModules.indices.chunked(if(wide)3 else 2).forEach{row->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            row.forEach{i->val item=universeModules[i]
                                FocusBox(Modifier.weight(1f).height(if(wide)132.dp else 116.dp).then(if(i==0)Modifier.focusRequester(first)else Modifier),universeShape,bareSurface=true,onClick={module=i;playing=true}){focused->
                                    Column(Modifier.fillMaxSize().clip(universeShape).background(Brush.radialGradient(listOf(item.tint.copy(.72f),Color(0xFF1A2C40),Color(0xFF111C2B))))
                                        .border(if(focused)2.dp else 1.dp,if(focused)Color.White else UniverseGold.copy(.55f),universeShape).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                        Icon(item.icon,null,tint=UniverseGold,modifier=Modifier.size(36.dp))
                                        Text(item.name,color=UniverseInk,fontSize=18.sp,fontWeight=FontWeight.Bold)
                                        Text(item.subtitle,color=UniverseMuted,fontSize=11.sp,maxLines=2)
                                    }
                                }
                            }
                            repeat((if(wide)3 else 2)-row.size){Spacer(Modifier.weight(1f))}
                        }
                    }
                    UniverseButton("Favorilerim • "+bookmarks.size,Icons.Rounded.Star,Modifier.fillMaxWidth(),favoriteView){favoriteView=!favoriteView}
                    if(favoriteView){UniversePanel(Modifier.fillMaxWidth()){
                        if(bookmarks.isEmpty())Text("Henüz favori yok.",color=UniverseMuted)
                        universePlaces.forEachIndexed{i,v->if(v.name in bookmarks)UniverseButton(v.name+" • Dünya",Icons.Rounded.Place,Modifier.fillMaxWidth()){place=i;rotation=-v.lon.toFloat();latitude=v.lat.toFloat();favoriteView=false;module=0}}
                        universeEras.forEachIndexed{i,v->if(v.name in bookmarks)UniverseButton(v.name+" • Tarih",Icons.Rounded.History,Modifier.fillMaxWidth()){era=i;favoriteView=false;module=1}}
                    }}
                    Text("Çevrimdışı temel içerikler  •  Açık arşivler  •  TV / telefon / tablet",color=UniverseMuted,fontSize=11.sp)
                }
            }else{
                val panel:@Composable ()->Unit={
                    when(module){
                        0->{val p=universePlaces[place]
                            Text(p.name,color=UniverseGold,fontSize=22.sp,fontWeight=FontWeight.Bold);Text(p.region+" • "+p.lat+"°, "+p.lon+"°",color=UniverseMuted,fontSize=12.sp);Text(p.text,color=UniverseInk,fontSize=14.sp)
                            UniverseButton(if(p.name in bookmarks)"Favoriden çıkar" else "Favoriye ekle",Icons.Rounded.Star,Modifier.fillMaxWidth(),p.name in bookmarks){mark(p.name)}
                            universePlaces.forEachIndexed{i,v->UniverseButton(v.name+" • "+v.region,Icons.Rounded.Place,Modifier.fillMaxWidth(),place==i){place=i;rotation=-v.lon.toFloat();latitude=v.lat.toFloat()}}
                            UniverseGallery(p.query)
                        }
                        1->{val e=universeEras[era];Text(e.date,color=UniverseGold,fontSize=16.sp);Text(e.name,color=UniverseInk,fontSize=23.sp,fontWeight=FontWeight.Bold);Text(e.text,color=UniverseInk,fontSize=14.sp);UniverseButton(if(e.name in bookmarks)"Favoriden çıkar" else "Favoriye ekle",Icons.Rounded.Star,Modifier.fillMaxWidth(),e.name in bookmarks){mark(e.name)}
                            universeEras.forEachIndexed{i,v->UniverseButton(v.date+" • "+v.name,Icons.Rounded.History,Modifier.fillMaxWidth(),era==i){era=i}};UniverseGallery(e.query)}
                        2->{Text(universeScenes[scene],color=UniverseGold,fontSize=23.sp,fontWeight=FontWeight.Bold);Text("Canlı çizilen atmosfer • video akışına ihtiyaç duymaz.",color=UniverseMuted,fontSize=12.sp)
                            universeScenes.forEachIndexed{i,v->UniverseButton(v,Icons.Rounded.AutoAwesome,Modifier.fillMaxWidth(),scene==i){scene=i}}
                            UniverseButton(if(playing)"Duraklat" else "Başlat",if(playing)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){playing=!playing}
                            UniverseButton(if(sound)"Ortam sesi açık" else "Ortam sesi kapalı",Icons.Rounded.VolumeUp,Modifier.fillMaxWidth(),sound){sound=!sound;prefs.edit().putBoolean("sound",sound).apply()}
                            Text("Ses seviyesi: "+(volume*100).toInt()+"%",color=UniverseMuted,fontSize=12.sp)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("−",Icons.Rounded.Remove,Modifier.weight(1f)){volume=(volume-.1f).coerceAtLeast(0f);prefs.edit().putFloat("volume",volume).apply()};UniverseButton("+",Icons.Rounded.Add,Modifier.weight(1f)){volume=(volume+.1f).coerceAtMost(1f);prefs.edit().putFloat("volume",volume).apply()}}
                            Text("Sesler cihazda üretilen ortam sesleridir; internet gerekmez.",color=UniverseMuted,fontSize=11.sp)
                        }
                        3->{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("Yarışma",Icons.Rounded.Quiz,Modifier.weight(1f),family==0){family=0};UniverseButton("Çizim",Icons.Rounded.Edit,Modifier.weight(1f),family==1){family=1}}
                            if(family==0){val q=universeQuiz[quiz]
                                UniverseButton(if(twoPlayers)"İki oyuncu" else "Tek oyuncu",Icons.Rounded.People,Modifier.fillMaxWidth(),twoPlayers){twoPlayers=!twoPlayers;quiz=0;score=0;scoreTwo=0;answer=-1;finished=false}
                                Text(if(finished)if(twoPlayers)"Sonuç: Oyuncu 1: $score • Oyuncu 2: $scoreTwo" else "Sonuç: $score / "+universeQuiz.size else "Soru ${quiz+1} / ${universeQuiz.size}"+if(twoPlayers)" • Oyuncu ${quiz%2+1}" else "",color=UniverseGold,fontSize=16.sp)
                                if(!finished){Text(q.q,color=UniverseInk,fontSize=19.sp,fontWeight=FontWeight.Bold);q.options.forEachIndexed{i,v->UniverseButton(v,Icons.Rounded.CheckCircle,Modifier.fillMaxWidth(),answer==i){if(answer<0){answer=i;if(i==q.answer){if(twoPlayers&&quiz%2==1)scoreTwo++ else score++}}}};if(answer>=0){Text((if(answer==q.answer)"Doğru! " else "Yanlış. ")+q.explain,color=UniverseGold,fontSize=13.sp);UniverseButton("Sonraki",Icons.Rounded.ArrowForward,Modifier.fillMaxWidth()){if(quiz==universeQuiz.lastIndex)finished=true else{quiz++;answer=-1}}}}
                                UniverseButton("Yeniden başla",Icons.Rounded.Refresh,Modifier.fillMaxWidth()){quiz=0;score=0;scoreTwo=0;answer=-1;finished=false}
                            }else Text("Çizim alanında fare veya dokunmatik kullanabilir, kumanda yön düğmeleriyle imleci hareket ettirebilirsin.",color=UniverseInk,fontSize=13.sp)
                        }
                        else->{listOf("Güneş sistemi","Yerçekimi","Sarkaç","Kalp modeli").forEachIndexed{i,v->UniverseButton(v,Icons.Rounded.Science,Modifier.fillMaxWidth(),lab==i){lab=i}}
                            if(lab==2)Text("Sarkaç: uzunluk ve yerçekimi periyodu değiştirir. Küçük açı yaklaşımı kullanılır.",color=UniverseInk,fontSize=13.sp)
                            if(lab==3)Text("Kalp modeli: dört odacık ve kan dolaşımı. Şematik eğitim animasyonu; tıbbi ölçüm değildir.",color=UniverseInk,fontSize=13.sp)
                            val p=universePlanets[planet];Text(p.name,color=UniverseGold,fontSize=22.sp,fontWeight=FontWeight.Bold);Text(p.info,color=UniverseInk,fontSize=13.sp);Text("Yörünge süresi: ${p.period} Dünya günü • Yerçekimi: ${p.gravity} m/s²",color=UniverseMuted,fontSize=12.sp)
                            universePlanets.forEachIndexed{i,v->UniverseButton(v.name,Icons.Rounded.Public,Modifier.fillMaxWidth(),planet==i){planet=i}}
                            if(lab==0)UniverseGallery(p.name.let{listOf("Mercury planet","Venus planet","Earth planet","Mars planet","Jupiter planet","Saturn planet","Uranus planet","Neptune planet")[planet]})
                        }
                    }
                }
                val visual:@Composable ()->Unit={
                    UniversePanel(Modifier.fillMaxWidth()){
                        val h=sceneHeight
                        when(module){
                            0->UniverseGlobe(Modifier.fillMaxWidth().height(h),rotation,latitude,zoom,place){x,y->autoRotate=false;rotation=(rotation+x)%360f;latitude=(latitude+y).coerceIn(-80f,80f)}
                            1->UniverseTimeline(Modifier.fillMaxWidth().height(h),era)
                            2->UniverseAtmosphere(Modifier.fillMaxWidth().height(h),scene,time)
                            3->if(family==1)UniverseDrawing(Modifier.fillMaxWidth().height(h))else UniverseQuizVisual(Modifier.fillMaxWidth().height(h),score+scoreTwo,quiz,finished)
                            4->when(lab){0->UniverseSolar(Modifier.fillMaxWidth().height(h),time,planet);1->UniverseGravity(Modifier.fillMaxWidth(),h,universePlanets[planet].gravity);2->UniversePendulum(h,time,universePlanets[planet].gravity);else->UniverseHeart(h,time)}
                        }
                        if(module==0){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            UniverseButton("↶",Icons.Rounded.ArrowBack,Modifier.weight(1f)){rotation-=15f};UniverseButton("↷",Icons.Rounded.ArrowForward,Modifier.weight(1f)){rotation+=15f};UniverseButton("−",Icons.Rounded.Remove,Modifier.weight(1f)){zoom=(zoom-.1f).coerceAtLeast(.7f)};UniverseButton("+",Icons.Rounded.Add,Modifier.weight(1f)){zoom=(zoom+.1f).coerceAtMost(1.35f)}
                        };Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("↑",Icons.Rounded.KeyboardArrowUp,Modifier.weight(1f)){latitude=(latitude+15f).coerceAtMost(80f)};UniverseButton("↓",Icons.Rounded.KeyboardArrowDown,Modifier.weight(1f)){latitude=(latitude-15f).coerceAtLeast(-80f)};UniverseButton("Otomatik",Icons.Rounded.Refresh,Modifier.weight(2f),autoRotate){autoRotate=!autoRotate}};Text("Şematik küre • yer işaretleri gerçek koordinatlardadır.",color=UniverseMuted,fontSize=10.sp)}
                        if(module==4&&lab==0)Text("Öğretici model: gezegen boyutları, mesafeler ve zaman ölçeği görsel olarak sıkıştırılmıştır.",color=UniverseMuted,fontSize=10.sp)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            UniverseButton("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f).focusRequester(first)){step(-1)}
                            UniverseButton(if(full)"Küçült" else "Tam ekran",if(full)Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,Modifier.weight(1f)){full=!full}
                            UniverseButton("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){step(1)}
                        }
                    }
                }
                if(full){Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){visual();if(module==3&&family==0)UniversePanel(Modifier.fillMaxWidth()){panel()}}}
                else if(wide)Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Column(Modifier.weight(1.7f).fillMaxHeight().verticalScroll(rememberScrollState())){visual()}
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())){UniversePanel(Modifier.fillMaxWidth()){panel()}}
                }else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){visual();UniversePanel(Modifier.fillMaxWidth()){panel()}}
            }
        }
    }
}
private val worldShapes=listOf(
    listOf(72.0 to -168.0,62.0 to -140.0,50.0 to -126.0,30.0 to -117.0,18.0 to -100.0,9.0 to -80.0,25.0 to -80.0,45.0 to -61.0,62.0 to -64.0,72.0 to -95.0),
    listOf(12.0 to -80.0,-5.0 to -82.0,-20.0 to -70.0,-55.0 to -68.0,-40.0 to -58.0,-12.0 to -36.0,2.0 to -50.0),
    listOf(72.0 to -10.0,72.0 to 55.0,68.0 to 120.0,62.0 to 170.0,42.0 to 140.0,15.0 to 110.0,3.0 to 100.0,23.0 to 78.0,30.0 to 45.0,35.0 to 28.0,43.0 to 0.0,57.0 to -9.0),
    listOf(35.0 to -12.0,34.0 to 30.0,12.0 to 50.0,-35.0 to 20.0,-22.0 to 12.0,5.0 to -8.0,16.0 to -18.0),
    listOf(-12.0 to 114.0,-12.0 to 143.0,-29.0 to 153.0,-39.0 to 145.0,-33.0 to 116.0)
)
@Composable
private fun UniverseGlobe(modifier:Modifier,rotation:Float,latitude:Float,zoom:Float,selected:Int,onDrag:(Float,Float)->Unit){
    val latest by rememberUpdatedState(onDrag)
    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF081525)).pointerInput(Unit){detectDragGestures{change,drag->change.consume();latest(drag.x*.45f,drag.y*.35f)}}){
        val r=size.minDimension*.40f*zoom;val c=center
        fun project(lat:Double,lon:Double):Pair<Offset,Boolean>{val a=lat*PI/180;val b=(lon+rotation)*PI/180;val tilt=latitude*PI/180;val x=cos(a)*sin(b);val y=cos(tilt)*sin(a)-sin(tilt)*cos(a)*cos(b);val z=sin(tilt)*sin(a)+cos(tilt)*cos(a)*cos(b);return Offset(c.x+(r*x).toFloat(),c.y-(r*y).toFloat()) to (z>=0)}
        drawCircle(Brush.radialGradient(listOf(Color(0xFF4FA9D3),Color(0xFF174C81),Color(0xFF092640)),c,r),r,c)
        val clip=Path().apply{addOval(androidx.compose.ui.geometry.Rect(c.x-r,c.y-r,c.x+r,c.y+r))}
        clipPath(clip){
            for(lat in -60..60 step 30){val pts=(-180..180 step 4).map{project(lat.toDouble(),it.toDouble())};pts.zipWithNext().forEach{(a,b)->if(a.second&&b.second)drawLine(Color.White.copy(.17f),a.first,b.first,1f)}}
            for(lon in -180..180 step 30){val pts=(-90..90 step 3).map{project(it.toDouble(),lon.toDouble())};pts.zipWithNext().forEach{(a,b)->if(a.second&&b.second)drawLine(Color.White.copy(.17f),a.first,b.first,1f)}}
            worldShapes.forEach{shape->val points=shape.map{project(it.first,it.second)};if(points.all{it.second}){val p=Path().apply{moveTo(points[0].first.x,points[0].first.y);points.drop(1).forEach{lineTo(it.first.x,it.first.y)};close()};drawPath(p,Color(0xFF65A483));drawPath(p,Color(0xFF97C6A5),style=Stroke(1.3f))}else points.zipWithNext().forEach{(a,b)->if(a.second&&b.second)drawLine(Color(0xFF85C59D),a.first,b.first,3f)}}
            universePlaces.forEachIndexed{i,p->val (point,visible)=project(p.lat,p.lon);if(visible){drawCircle(UniverseGold.copy(.26f),if(i==selected)12f else 7f,point);drawCircle(if(i==selected)Color.White else UniverseGold,if(i==selected)5f else 3f,point)}}
        }
        drawCircle(Color(0xFF8BD8F0).copy(.45f),r,c,style=Stroke(2f))
    }
}
@Composable
private fun UniverseTimeline(modifier:Modifier,era:Int){
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Brush.radialGradient(listOf(Color(0xFF634F3A),Color(0xFF172536),Color(0xFF0C1420))))){
        Canvas(Modifier.fillMaxSize()){val y=size.height*.64f;drawLine(UniverseGold.copy(.6f),Offset(size.width*.07f,y),Offset(size.width*.93f,y),2f);universeEras.indices.forEach{i->val x=size.width*(.08f+.84f*i/(universeEras.size-1));drawCircle(UniverseGold.copy(.22f),if(i==era)18f else 9f,Offset(x,y));drawCircle(if(i==era)Color.White else UniverseGold,if(i==era)7f else 4f,Offset(x,y))}}
        Column(Modifier.align(Alignment.TopCenter).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(universeEras[era].date,color=UniverseGold,fontSize=25.sp,fontWeight=FontWeight.Black);Text(universeEras[era].name,color=UniverseInk,fontSize=24.sp,fontWeight=FontWeight.Bold)}
        Text("Zaman çizelgesi • aralıklar şematiktir",color=UniverseMuted,fontSize=11.sp,modifier=Modifier.align(Alignment.BottomCenter).padding(10.dp))
    }
}
@Composable
private fun UniverseAtmosphere(modifier:Modifier,scene:Int,time:Float){
    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF07121D))){
        val w=size.width;val h=size.height
        when(scene){
            0->{drawRect(Brush.verticalGradient(listOf(Color(0xFF1D1720),Color(0xFF090B11))))
                repeat(8){i->val x=w*(.18f+i*.088f);drawRoundRect(Color(0xFF513A2A),Offset(x,h*.79f),Size(w*.16f,h*.10f),androidx.compose.ui.geometry.CornerRadius(12f))}
                repeat(17){i->val x=w*(.21f+(i%9)*.07f);val phase=time*2.5f+i*.8f;val flame=h*(.2f+.21f*(.5f+.5f*sin(phase)));val y=h*.80f;val p=Path().apply{moveTo(x-w*.055f,y);quadraticBezierTo(x-w*.09f,y-flame*.55f,x+sin(phase)*w*.025f,y-flame);quadraticBezierTo(x+w*.10f,y-flame*.5f,x+w*.045f,y);close()};drawPath(p,Brush.verticalGradient(listOf(Color(0x00FFB334),Color(0xFFEA6528),Color(0xFFF9D56F)),y-flame,y))}
                repeat(25){i->val f=((time*.19f+i*.133f)%1f);drawCircle(Color(0xFFFFC16B).copy(1f-f),2f,Offset(w*(.3f+.4f*((i*.618f)%1f))+sin(f*6+i)*12,h*(.76f-f*.67f)))}}
            1->{drawRect(Brush.verticalGradient(listOf(Color(0xFF104B66),Color(0xFF071E32))))
                repeat(12){i->val x=w*((time*(.018f+(i%3)*.004f)+i*.143f)%1f);val y=h*(.15f+(i%5)*.15f)+sin(time+i)*8;val color=listOf(Color(0xFFE7A54F),Color(0xFF73C6C4),Color(0xFFB785B6))[i%3];drawOval(color,Offset(x,y),Size(w*.065f,h*.045f));val tail=Path().apply{moveTo(x,y+h*.022f);lineTo(x-w*.028f,y-h*.005f);lineTo(x-w*.028f,y+h*.05f);close()};drawPath(tail,color);drawCircle(Color(0xFF142539),2.5f,Offset(x+w*.054f,y+h*.018f))}
                repeat(28){i->val y=h*(1f-((time*.09f+i*.16f)%1f));drawCircle(Color(0xFFA6E8EE).copy(.28f),3f+(i%4),Offset(w*((i*.618f)%1f),y),style=Stroke(1f))}}
            2->{drawRect(Brush.verticalGradient(listOf(Color(0xFF30485B),Color(0xFF0D1725))));repeat(100){i->val x=w*((i*.618f+time*.025f)%1f);val y=h*((i*.347f+time*.55f)%1f);drawLine(Color(0xFFBBD6EC).copy(.25f+(i%3)*.12f),Offset(x,y),Offset(x-9,y+24),1.3f)};drawRect(Color(0xFF101F2E),Offset(0f,h*.88f),Size(w,h*.12f))}
            3->{drawRect(Brush.radialGradient(listOf(Color(0xFF342B58),Color(0xFF0A1326),Color(0xFF050914))));repeat(125){i->val x=w*((i*.618034f)%1f);val y=h*((i*.414214f)%1f);drawCircle(Color.White.copy(.3f+.55f*(.5f+.5f*sin(time+i))),1f+(i%3)*.55f,Offset(x,y))};val c=Offset(w*.68f,h*.48f);drawCircle(Brush.radialGradient(listOf(Color(0xFFB1D7F5),Color(0xFF42659A),Color(0xFF192C50)),c,h*.18f),h*.18f,c)}
            4->{drawRect(Brush.verticalGradient(listOf(Color(0xFF233F5B),Color(0xFF708C9D))));drawRect(Color(0xFFDBE6EB),Offset(0f,h*.86f),Size(w,h*.14f));repeat(120){i->val x=w*((i*.618f+sin(time*.3f+i)*.02f+1f)%1f);val y=h*((i*.371f+time*(.04f+(i%4)*.013f))%1f);drawCircle(Color.White.copy(.45f+(i%3)*.2f),1.5f+(i%4),Offset(x,y))}}
            5->{drawRect(Brush.verticalGradient(listOf(Color(0xFF24385C),Color(0xFFB66C68),Color(0xFFFFC484),Color(0xFF183A4D))));drawCircle(Color(0xFFFFD28A),h*.12f,Offset(w*.52f,h*.55f+sin(time*.03f)*h*.04f));repeat(20){i->val y=h*(.70f+i*.015f);drawLine(Color(0xFFF3C391).copy(.25f),Offset(w*.26f+sin(time+i)*18f,y),Offset(w*.76f+cos(time+i)*18f,y),2f)}}
            6->{drawRect(Color(0xFF080F24));repeat(90){i->drawCircle(Color.White.copy(.4f),1f,Offset(w*((i*.618f)%1f),h*((i*.414f)%1f)))};repeat(7){i->val path=Path();for(j in 0..60){val x=w*j/60;val y=h*(.22f+i*.038f)+sin(j*.18f+time*.4f+i*.25f)*h*.10f;if(j==0)path.moveTo(x,y)else path.lineTo(x,y)};drawPath(path,Color(0xFF65EBC1).copy(.12f+i*.04f),style=Stroke(8f+i*2f))}}
            else->{drawRect(Brush.verticalGradient(listOf(Color(0xFF627D9A),Color(0xFFB1CFD5),Color(0xFF16627C),Color(0xFF0A344D))));repeat(13){i->val path=Path();for(j in 0..80){val x=w*j/80;val y=h*(.48f+i*.04f)+sin(j*.19f+time*.8f+i*.4f)*h*.012f;if(j==0)path.moveTo(x,y)else path.lineTo(x,y)};drawPath(path,Color(0xFFC5F0EF).copy(.18f),style=Stroke(2f))}}

        }
    }
}
@Composable
private fun UniverseSolar(modifier:Modifier,time:Float,selected:Int){
    Canvas(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF080D19))){
        val c=center;val r=size.minDimension*.45f;repeat(70){i->drawCircle(Color.White.copy(.38f),1.2f,Offset(size.width*((i*.618f)%1f),size.height*((i*.414f)%1f)))}
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0AC),Color(0xFFFFA63C),Color(0x33F98125)),c,r*.13f),r*.13f,c)
        universePlanets.forEachIndexed{i,p->val orbit=r*p.radius;drawCircle(Color(0xFF60748B).copy(.42f),orbit,c,style=Stroke(1f));val a=time*(365.25/p.period).toFloat()*.42f+i*.8f;val pos=c+Offset(cos(a)*orbit,sin(a)*orbit);val pr=r*(if(i==4||i==5).045f else .025f);if(i==selected)drawCircle(UniverseGold,pr+5f,pos,style=Stroke(2f));drawCircle(p.tint,pr,pos);if(i==5)drawOval(UniverseGold.copy(.7f),Offset(pos.x-pr*1.6f,pos.y-pr*.4f),Size(pr*3.2f,pr*.8f),style=Stroke(1.5f))}
    }
}
@Composable
private fun UniverseGravity(modifier:Modifier,height:androidx.compose.ui.unit.Dp,gravity:Double){
    var seconds by remember(gravity){mutableDoubleStateOf(0.0)}
    var run by remember(gravity){mutableStateOf(false)}
    val dropHeight=20.0
    LaunchedEffect(run,gravity){if(run){while(HayUniverseMath.fallDistance(seconds,gravity,dropHeight)<dropHeight){delay(33);seconds+=.033};run=false}}
    Column(modifier,verticalArrangement=Arrangement.spacedBy(5.dp)){
        Canvas(Modifier.fillMaxWidth().height((height-42.dp).coerceAtLeast(90.dp)).clip(RoundedCornerShape(12.dp)).background(Color(0xFF101F30))){
            val ground=size.height*.88f;val top=size.height*.13f;drawLine(UniverseGold,Offset(size.width*.12f,ground),Offset(size.width*.88f,ground),2f);repeat(5){i->val y=top+(ground-top)*i/4;drawLine(Color.White.copy(.14f),Offset(size.width*.12f,y),Offset(size.width*.88f,y),1f)}
            drawCircle(UniverseGold,12f,Offset(size.width*.5f,top+(ground-top)*(HayUniverseMath.fallDistance(seconds,gravity,dropHeight)/dropHeight).toFloat()))
        }
        Text("20 m • ${"%.2f".format(seconds)} sn • g = $gravity m/s²",color=UniverseInk,fontSize=11.sp)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton(if(run)"Durdur" else "Bırak",Icons.Rounded.PlayArrow,Modifier.weight(1f)){if(run)run=false else{seconds=0.0;run=true}};UniverseButton("Sıfırla",Icons.Rounded.Refresh,Modifier.weight(1f)){run=false;seconds=0.0}}
    }
}

@Composable
private fun UniversePendulum(height:androidx.compose.ui.unit.Dp,time:Float,gravity:Double){
    var length by rememberSaveable{mutableFloatStateOf(1f)}
    val period=2*PI*sqrt(length.toDouble()/gravity)
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
        Canvas(Modifier.fillMaxWidth().height((height-76.dp).coerceAtLeast(90.dp)).clip(RoundedCornerShape(12.dp)).background(Color(0xFF101F30))){
            val pivot=Offset(size.width*.5f,size.height*.15f);val arm=size.height*.60f*(.55f+.15f*length);val angle=(.32*sin(time*2*PI/period)).toFloat()
            val bob=pivot+Offset(sin(angle)*arm,cos(angle)*arm);drawLine(UniverseMuted,pivot,Offset(pivot.x,pivot.y+arm),1f);drawLine(UniverseGold,pivot,bob,3f);drawCircle(UniverseGold,5f,pivot);drawCircle(Brush.radialGradient(listOf(Color.White,UniverseGold,Color(0xFF80552F)),bob,16f),16f,bob)
        }
        Text("Uzunluk: ${"%.1f".format(length)} m • Periyot: ${"%.2f".format(period)} sn",color=UniverseInk,fontSize=12.sp)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("Kısalt",Icons.Rounded.Remove,Modifier.weight(1f)){length=(length-.25f).coerceAtLeast(.5f)};UniverseButton("Uzat",Icons.Rounded.Add,Modifier.weight(1f)){length=(length+.25f).coerceAtMost(2f)}}
    }
}
@Composable
private fun UniverseHeart(height:androidx.compose.ui.unit.Dp,time:Float){
    var bpm by rememberSaveable{mutableIntStateOf(72)}
    val phase=(time*bpm/60f)%1f
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
        Canvas(Modifier.fillMaxWidth().height((height-76.dp).coerceAtLeast(90.dp)).clip(RoundedCornerShape(12.dp)).background(Color(0xFF131C2A))){
            val c=center;val r=size.minDimension*.21f*(1f+.075f*sin(phase*2f*PI.toFloat()));val blue=Color(0xFF539DDE);val red=Color(0xFFDA6573)
            val rightTop=c+Offset(-r*.65f,-r*.55f);val leftTop=c+Offset(r*.65f,-r*.55f);val rightBottom=c+Offset(-r*.55f,r*.55f);val leftBottom=c+Offset(r*.55f,r*.55f)
            listOf(rightTop to blue,rightBottom to blue,leftTop to red,leftBottom to red).forEach{(point,color)->drawCircle(Brush.radialGradient(listOf(color,Color(0xFF253248)),point,r*.62f),r*.62f,point);drawCircle(color,r*.62f,point,style=Stroke(2f))}
            drawLine(blue,rightTop,rightBottom,4f);drawLine(red,leftTop,leftBottom,4f);val x=size.width*.12f;val y=size.height*.15f;val xx=size.width*.88f
            drawLine(blue,rightBottom,Offset(x,y),4f);drawLine(red,Offset(xx,y),leftTop,4f);drawLine(red,leftBottom,Offset(xx,size.height*.88f),4f);drawLine(blue,Offset(x,size.height*.88f),rightTop,4f)
            drawCircle(Color.White,5f,rightTop+(rightBottom-rightTop)*phase);drawCircle(Color.White,5f,leftTop+(leftBottom-leftTop)*phase)
        }
        Text("Mavi: oksijeni az kan • Kırmızı: oksijence zengin kan • $bpm atım/dk (model)",color=UniverseInk,fontSize=11.sp)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("Yavaşlat",Icons.Rounded.Remove,Modifier.weight(1f)){bpm=(bpm-6).coerceAtLeast(42)};UniverseButton("Hızlandır",Icons.Rounded.Add,Modifier.weight(1f)){bpm=(bpm+6).coerceAtMost(150)}}
    }
}

@Composable
private fun UniverseQuizVisual(modifier:Modifier,score:Int,quiz:Int,finished:Boolean){
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Brush.radialGradient(listOf(Color(0xFF66513D),Color(0xFF192B40),Color(0xFF0C1726)))),contentAlignment=Alignment.Center){
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){Icon(Icons.Rounded.EmojiEvents,null,tint=UniverseGold,modifier=Modifier.size(70.dp));Text(if(finished)"Yarışma tamamlandı" else "Aile bilgi yarışması",color=UniverseInk,fontSize=21.sp,fontWeight=FontWeight.Bold);Text("$score puan • ${quiz+1}/${universeQuiz.size}",color=UniverseGold,fontSize=16.sp)}
    }
}
@Composable
private fun UniverseDrawing(modifier:Modifier){
    val points=remember{mutableStateListOf<Pair<Offset,Color>>()}
    var cursor by remember{mutableStateOf(Offset(.5f,.5f))}
    var colorIndex by remember{mutableIntStateOf(0)}
    val palette=listOf(UniverseGold,Color.White,Color(0xFF66BDA8),Color(0xFFE17F95),Color(0xFF72A8E3))
    fun move(x:Float,y:Float){cursor=Offset((cursor.x+x).coerceIn(0f,1f),(cursor.y+y).coerceIn(0f,1f));if(points.size<6000)points.add(cursor to palette[colorIndex])}
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
        Canvas(modifier.pointerInput(Unit){detectDragGestures{change,_->change.consume();cursor=Offset((change.position.x/size.width).coerceIn(0f,1f),(change.position.y/size.height).coerceIn(0f,1f));if(points.size<6000)points.add(cursor to palette[colorIndex])}}.clip(RoundedCornerShape(10.dp)).background(Color(0xFF0B1725))){
            points.forEach{(p,c)->drawCircle(c,3.6f,Offset(p.x*size.width,p.y*size.height))};drawCircle(UniverseGold,8f,Offset(cursor.x*size.width,cursor.y*size.height),style=Stroke(1.5f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){UniverseButton("←",Icons.Rounded.ArrowBack,Modifier.weight(1f)){move(-.025f,0f)};UniverseButton("↑",Icons.Rounded.KeyboardArrowUp,Modifier.weight(1f)){move(0f,-.025f)};UniverseButton("↓",Icons.Rounded.KeyboardArrowDown,Modifier.weight(1f)){move(0f,.025f)};UniverseButton("→",Icons.Rounded.ArrowForward,Modifier.weight(1f)){move(.025f,0f)}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){UniverseButton("Renk",Icons.Rounded.Palette,Modifier.weight(1f)){colorIndex=(colorIndex+1)%palette.size};UniverseButton("Temizle",Icons.Rounded.Delete,Modifier.weight(1f)){points.clear()}}
    }
}
private data class UniverseImage(val title:String,val thumb:String,val page:String,val artist:String,val license:String)
private fun universePlain(raw:String)=org.jsoup.Jsoup.parse(raw).text().take(300)
private fun universeImages(query:String):List<UniverseImage>{
    val url=URL("https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=12&gsrsearch="+URLEncoder.encode(query+" filetype:bitmap","UTF-8")+"&prop=imageinfo&iiprop=url%7Cextmetadata&iiurlwidth=640&format=json&formatversion=2")
    val conn=url.openConnection() as HttpURLConnection
    conn.connectTimeout=9000;conn.readTimeout=12000;conn.instanceFollowRedirects=false;conn.setRequestProperty("User-Agent","HayalOS-HayUniverse/1.0 (https://github.com/yataypak/HayalOSLauncher)")
    try{
        require(conn.responseCode==200){"Arşiv yanıt vermedi."}
        val bytes=conn.inputStream.use{input->val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192);while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=2_000_000){"Arşiv yanıtı çok büyük."};out.write(buf,0,n)};out.toString("UTF-8")}
        val rows=JSONObject(bytes).optJSONObject("query")?.optJSONArray("pages")?:return emptyList()
        return (0 until rows.length()).mapNotNull{i->val row=rows.optJSONObject(i)?:return@mapNotNull null;val info=row.optJSONArray("imageinfo")?.optJSONObject(0)?:return@mapNotNull null;val image=info.optString("thumburl");val page=info.optString("descriptionurl");val md=info.optJSONObject("extmetadata");val artist=universePlain(md?.optJSONObject("Artist")?.optString("value").orEmpty());val license=universePlain(md?.optJSONObject("LicenseShortName")?.optString("value").orEmpty());if(Uri.parse(image).host!="upload.wikimedia.org"||!image.startsWith("https://")||Uri.parse(page).host!="commons.wikimedia.org"||!page.startsWith("https://")||license.isBlank())null else UniverseImage(row.optString("title").removePrefix("File:"),image,page,artist,license)}
    }finally{conn.disconnect()}
}
@Composable
private fun UniverseGallery(query:String){
    val ctx=LocalContext.current
    var requested by remember(query){mutableStateOf(false)}
    var retry by remember(query){mutableIntStateOf(0)}
    var images by remember(query){mutableStateOf<List<UniverseImage>>(emptyList())}
    var status by remember(query){mutableStateOf("")}
    LaunchedEffect(query,requested,retry){if(requested){status="Arşiv okunuyor…";try{images=withContext(Dispatchers.IO){universeImages(query)};status=if(images.isEmpty())"Görsel bulunamadı." else "${images.size} görsel • Wikimedia Commons"}catch(c:CancellationException){throw c}catch(e:Exception){status="Arşiv açılamadı. İnternet bağlantısını kontrol et."}}}
    UniverseButton(if(requested)"Arşivi yenile" else "Açık görsel arşivini getir",Icons.Rounded.Image,Modifier.fillMaxWidth()){requested=true;retry++}
    if(status.isNotBlank())Text(status,color=UniverseMuted,fontSize=11.sp)
    images.forEach{image->
        AsyncImage(model=image.thumb,contentDescription=image.title,modifier=Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(8.dp)),contentScale=ContentScale.Fit)
        Text(image.title,color=UniverseInk,fontSize=12.sp,maxLines=2);Text(image.artist+" • "+image.license,color=UniverseMuted,fontSize=10.sp,maxLines=3)
        UniverseButton("Kaynak ve lisans",Icons.Rounded.Info,Modifier.fillMaxWidth()){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(image.page)))}}
    }
}
