package com.hayalos.launcher

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent as NativeKey
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.focusGroup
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.*
import java.io.File
import java.util.Locale

private class BookPaperSound {
    private var track:android.media.AudioTrack?=null
    fun play(){
        close()
        runCatching{
            val rate=22050;val count=rate*280/1000
            val random=kotlin.random.Random.Default
            var low=0f
            val pcm=ShortArray(count){i->
                val t=i.toFloat()/count
                val noise=random.nextFloat()*2f-1f
                low=.78f*low+.22f*noise
                val envelope=kotlin.math.sin((t*Math.PI).toFloat())*(.75f+.25f*kotlin.math.sin(t*41f))
                ((noise-low)*envelope*3800f).toInt().toShort()
            }
            val player=android.media.AudioTrack.Builder().setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(android.media.AudioFormat.Builder().setSampleRate(rate).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(pcm.size*2).setTransferMode(android.media.AudioTrack.MODE_STATIC).build()
            track=player;player.write(pcm,0,pcm.size);player.play()
        }.onFailure{close()}
    }
    fun close(){track?.let{runCatching{it.release()}};track=null}
}

@Composable private fun BookShelfHeader(title:String,count:Int){
    Row(Modifier.fillMaxWidth().padding(top=12.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically){
        Text(title,color=BookGold,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,fontSize=19.sp,modifier=Modifier.weight(1f))
        if(count>0)Text(count.toString()+" eser",color=BookMuted,fontSize=10.sp)
    }
}
@Composable private fun BookShelfRow(rowKey: String = "default", content:@Composable RowScope.()->Unit){
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(Brush.verticalGradient(listOf(Color(0xFF151111),Color(0xFF38271C),Color(0xFF1B120E))))){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberHayalScrollState("haybook_row_$rowKey")).focusGroup().padding(horizontal=12.dp,vertical=9.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.Bottom,content=content)
        Box(Modifier.fillMaxWidth().height(9.dp).background(Brush.verticalGradient(listOf(Color(0xFFC09058),Color(0xFF80512D),Color(0xFF2F1A10)))))
    }
}
@Composable private fun BookShelfTile(title:String,author:String,cover:Any?,label:String,wide:Boolean,selected:Boolean=false,contentId:String=title,onClick:()->Unit){
    FocusBox(Modifier.width(if(wide)125.dp else 105.dp).height(if(wide)200.dp else 179.dp),RoundedCornerShape(5.dp),selected=selected,bareSurface=true,focusKey="book",contentId=contentId,onClick=onClick){focused->
        Column(Modifier.fillMaxSize().border(if(focused)2.dp else 1.dp,if(focused)BookGold else Color(0xFF59402B),RoundedCornerShape(5.dp)).padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.weight(1f).fillMaxWidth()){
                BookCover(HayBookRecord("preview",title,author,"txt",""),Modifier.fillMaxSize())
                if(cover!=null)AsyncImage(cover,title,Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),contentScale=ContentScale.Fit)
            }
            Text(title,color=BookInk,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(label,color=BookGold,fontSize=9.sp,maxLines=1)
        }
    }
}

private fun bookAxisDirection(x:Float,y:Float):Int? {
    val ax=kotlin.math.abs(x);val ay=kotlin.math.abs(y)
    if(maxOf(ax,ay)<.55f)return null
    return if(ax>ay)if(x>0)NativeKey.KEYCODE_DPAD_RIGHT else NativeKey.KEYCODE_DPAD_LEFT
    else if(y>0)NativeKey.KEYCODE_DPAD_DOWN else NativeKey.KEYCODE_DPAD_UP
}

private data class BookNarration(val label:String,val rate:Float,val tone:Float,val sample:String)
private val bookNarrations=listOf(
    BookNarration("Doğal roman",1f,1f,"Sabah güneşi pencereden içeri süzüldü. Yeni bir gün başlıyordu."),
    BookNarration("Çocuk masalı",.88f,1.12f,"Bir varmış, bir yokmuş. Küçük tavşan ormanda yeni bir arkadaş arıyormuş!"),
    BookNarration("Uyku masalı",.74f,.92f,"Ay ışığı usulca parladı. Minik kuş gözlerini kapatıp tatlı bir uykuya daldı."),
    BookNarration("Macera",1.04f,1.04f,"Haydi, acele et! Gizli kapının ardında bizi ne bekliyor?"),
    BookNarration("Fantastik",.88f,.94f,"Sislerin arasından büyülü bir ışık yükseldi."),
    BookNarration("Romantik",.87f,1.02f,"Yıllar sonra karşılaştıklarında bir gülümseme her şeyi anlattı."),
    BookNarration("Gizem ve korku",.83f,.83f,"Koridorda bir ses duyuldu. Kimse orada olmamalıydı."),
    BookNarration("Tarih ve belgesel",.94f,.92f,"Bu dönemde şehirlerin gelişiminde ticaretin önemli bir rolü vardı."),
    BookNarration("Eğitim ve sınav",.86f,1f,"Soruyu dikkatle okuyalım. Her seçeneği ayrı ayrı değerlendirelim."),
    BookNarration("Şiir",.8f,1f,"Bir yaprak düşer sessizce, rüzgâr söyler eski bir şarkıyı."),
    BookNarration("Mizah",1.03f,1.1f,"Kedi aynadaki kendisini görünce şaşkınlıkla geri sıçradı!"),
    BookNarration("Özel ayarlar",1f,1f,"HayBook seslendirme denemesi.")
)
private fun automaticBookNarration(hint:String):Int {
    val h=hint.lowercase(Locale("tr","TR"))
    return when {
        listOf("uyku","ninni").any{it in h}->2
        listOf("çocuk","masal","okul öncesi").any{it in h}->1
        listOf("ehliyet","sınav","eğitim","ders","bilim").any{it in h}->8
        listOf("şiir","poetry").any{it in h}->9
        listOf("tarih","belgesel","biyografi").any{it in h}->7
        listOf("korku","gerilim","polisiye","gizem").any{it in h}->6
        listOf("romantik","aşk").any{it in h}->5
        listOf("fantastik","fantasy").any{it in h}->4
        listOf("macera","aksiyon").any{it in h}->3
        listOf("mizah","komedi").any{it in h}->10
        else->0
    }
}
private fun narrationSegmentEnd(text:String,start:Int,expressive:Boolean):Int {
    val limit=(start+minOf(2800,TextToSpeech.getMaxSpeechInputLength())).coerceAtMost(text.length)
    if(start>=limit)return limit
    if(expressive){
        val sentence=(start until limit).firstOrNull{i->text[i] in ".!?\n" && (i+1==text.length||text[i+1].isWhitespace())}
        if(sentence!=null)return sentence+1
    }
    if(limit==text.length)return limit
    val gap=text.lastIndexOf(' ',limit-1)
    return if(gap>start)gap+1 else limit
}

private val BookGold=Color(0xFFE9C17B)
private val BookInk=Color(0xFFF5E6D0)
private val BookMuted=Color(0xFFBDAA90)
private val BookShape=RoundedCornerShape(11.dp)
private val bookTabs=listOf("Kütüphanem","Okumaya Devam Et","Sesli Kitaplar","Keşfet","Favoriler","İndirilenler","Sınav Merkezi","Çocuk Kitaplığı","Kitap Mağazaları","Şiir ve Şairler","Yazar Stüdyosu","Dinî ve Antik Eserler")
private val bookIcons=listOf(Icons.Rounded.MenuBook,Icons.Rounded.PlayCircle,Icons.Rounded.Headphones,Icons.Rounded.Explore,Icons.Rounded.FavoriteBorder,Icons.Rounded.Download,Icons.Rounded.Quiz,Icons.Rounded.AutoStories,Icons.Rounded.Store,Icons.Rounded.EditNote,Icons.Rounded.Edit,Icons.Rounded.AccountBalance)

@Composable internal fun BookPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    val theme=LocalTheme.current
    Column(modifier.clip(BookShape).background(Brush.verticalGradient(listOf(lerp(Color(0xFF17191D),theme.panelFill,.55f),lerp(Color(0xFF0C1119),theme.panelFill,.35f)))).border(1.dp,homeFocus(theme).copy(alpha=.38f),BookShape).padding(7.dp),verticalArrangement=Arrangement.spacedBy(5.dp),content=content)
}
@Composable internal fun BookKey(label:String,icon:ImageVector,modifier:Modifier=Modifier,selected:Boolean=false,contentId:String=label.ifBlank{"book_action"},action:()->Unit){
    val theme=LocalTheme.current
    FocusBox(modifier.heightIn(min=32.dp),RoundedCornerShape(8.dp),bareSurface=true,showFocusBorder=false,focusKey="book_key",contentId=contentId,onClick=action){focused->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(hayalSurfaceBrush(theme,focused))
            .border(if(focused)2.dp else 1.dp,if(focused)homeFocus(theme) else if(selected)homeFocus(theme).copy(alpha=.6f) else hayalOutline(theme),RoundedCornerShape(8.dp)).padding(horizontal=6.dp,vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(5.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically){
            Icon(icon,null,tint=homeFocus(theme),modifier=Modifier.size(17.dp));if(label.isNotBlank())Text(label,color=homeInk(theme),fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}
@Composable internal fun BookCover(book:HayBookRecord,modifier:Modifier=Modifier){
    val palette=listOf(Color(0xFF5B3023),Color(0xFF183E57),Color(0xFF554027),Color(0xFF4D2835),Color(0xFF23473D))
    val tint=palette[Math.floorMod(book.title.hashCode(),palette.size)]
    Box(modifier.shadow(5.dp,RoundedCornerShape(4.dp)).clip(RoundedCornerShape(4.dp)).background(Brush.linearGradient(listOf(tint,Color(0xFF1B1715),tint))).border(1.dp,BookGold.copy(.55f),RoundedCornerShape(4.dp))){
        if(book.cover.isNotBlank())AsyncImage(File(book.cover),book.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else {
            Canvas(Modifier.fillMaxSize()){val x=size.width*.09f;drawLine(BookGold.copy(.6f),Offset(x,0f),Offset(x,size.height),2f);drawRect(BookGold.copy(.45f),Offset(x+3f,5f),Size((size.width-x-8f).coerceAtLeast(1f),(size.height-10f).coerceAtLeast(1f)),style=Stroke(1f));drawCircle(BookGold.copy(.13f),size.minDimension*.28f,Offset(size.width*.60f,size.height*.68f))}
            Column(Modifier.fillMaxSize().padding(start=10.dp,end=5.dp,top=9.dp,bottom=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceBetween){
                Text(book.title,color=Color(0xFFFFE8B9),fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,fontSize=13.sp,textAlign=TextAlign.Center,maxLines=5,overflow=TextOverflow.Ellipsis)
                Icon(Icons.Rounded.AutoStories,null,tint=BookGold.copy(.7f),modifier=Modifier.size(25.dp))
                Text(book.author.ifBlank{book.format.uppercase()},color=BookInk,fontSize=8.sp,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
    }
}
internal class BookSpeech(private val ctx:Context,enginePackage:String,private val event:(Int,Int,Boolean,String)->Unit){
    var ready by mutableStateOf(false);private set
    var status by mutableStateOf("Ses motoru hazırlanıyor");private set
    private val handler=android.os.Handler(android.os.Looper.getMainLooper())
    private var generation=0
    private var closed=false
    private var base=0
    private var engine:TextToSpeech?=null
    init{
        engine=TextToSpeech(ctx.applicationContext,{result->handler.post{
            if(!closed){ready=result==TextToSpeech.SUCCESS;status=if(ready)"Sesli okuma hazır" else "Android ses motoru kullanılamıyor"}
        }},enginePackage.ifBlank{null})
        engine?.setOnUtteranceProgressListener(object:UtteranceProgressListener(){
            override fun onStart(id:String?){}
            override fun onDone(id:String?){handler.post{if(!closed&&id==generation.toString()){HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_TTS);event(0,0,true,"")}}}
            override fun onError(id:String?){handler.post{if(!closed&&id==generation.toString()){HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_TTS);event(0,0,false,"Sesli okuma başarısız")}}}
            override fun onRangeStart(id:String?,start:Int,end:Int,frame:Int){handler.post{if(!closed&&id==generation.toString())event(base+start,base+end,false,"")}}
        })
    }
    fun speak(text:String,start:Int,speed:Float,language:String,voice:String,pitch:Float=1f,allowNetwork:Boolean=false,endExclusive:Int=text.length):Boolean{
        val t=engine?:return false
        if(!ready)return false
        val available=t.setLanguage(Locale.forLanguageTag(language))
        if(available==TextToSpeech.LANG_MISSING_DATA||available==TextToSpeech.LANG_NOT_SUPPORTED){status="Bu dil için Android ses verisi gerekli";return false}
        val candidates=t.voices.orEmpty().filter{it.locale.language==Locale.forLanguageTag(language).language&&(allowNetwork||!it.isNetworkConnectionRequired)&&"notInstalled" !in it.features.orEmpty()}
        val picked=candidates.firstOrNull{it.name==voice}?:candidates.maxWithOrNull(compareBy<android.speech.tts.Voice>{it.quality}.thenBy{if(it.isNetworkConnectionRequired)0 else 1})
        if(picked!=null)t.voice=picked
        if(!allowNetwork&&t.voice?.isNetworkConnectionRequired==true){status="Çevrimdışı ses bulunamadı; bir ses paketi yükle veya çevrimiçi seslere izin ver.";return false}
        t.setPitch(pitch.coerceIn(.65f,1.4f));t.setSpeechRate(speed);base=start.coerceIn(0,text.length);if(base==text.length)return false
        generation++
        val end=endExclusive.coerceIn(base,text.length)
        if(end<=base)return false
        HayalAudioFocusCoordinator.request(
            context = ctx,
            owner = HayalAudioFocusCoordinator.Owner.HAYBOOK_TTS,
            transient = false,
            onPause = { handler.post { stop() } }
        )
        val result=t.speak(text.substring(base,end),TextToSpeech.QUEUE_FLUSH,null,generation.toString())==TextToSpeech.SUCCESS
        if(!result){HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_TTS);status="Seslendirme başlatılamadı"}
        return result
    }
    fun voices(language:String,allowNetwork:Boolean):List<android.speech.tts.Voice> = engine?.voices.orEmpty().filter{it.locale.language==Locale.forLanguageTag(language).language&&(allowNetwork||!it.isNetworkConnectionRequired)&&"notInstalled" !in it.features.orEmpty()}.sortedWith(compareByDescending<android.speech.tts.Voice>{it.quality}.thenBy{it.name})
    fun engines():List<TextToSpeech.EngineInfo> = engine?.engines.orEmpty().sortedBy{it.label}
    fun stop(){generation++;HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_TTS);engine?.stop()}
    fun close(){closed=true;stop();engine?.shutdown();engine=null}
}
@Composable
internal fun HayBookPage(initialUri:String="",onBack:()->Unit){
    val ctx=LocalContext.current
    val cfg=androidx.compose.ui.platform.LocalConfiguration.current
    val landscape=cfg.screenWidthDp>=cfg.screenHeightDp
    val prefs=remember{ctx.getSharedPreferences("haybook_appearance",Context.MODE_PRIVATE)}
    val scope=rememberCoroutineScope()
    var books by remember{mutableStateOf<List<HayBookRecord>>(emptyList())}
    var chosen by rememberSaveable{mutableStateOf("")}
    var loaded by remember{mutableStateOf<HayBookContent?>(null)}
    var loadedId by remember{mutableStateOf("")}
    var error by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    var tab by rememberSaveable{mutableIntStateOf(0)}
    var examOpen by rememberSaveable{mutableStateOf(false)}
    var query by rememberSaveable{mutableStateOf("")}
    var ageFilter by rememberSaveable{mutableStateOf("Tümü")}
    var languageFilter by rememberSaveable{mutableStateOf("Tümü")}
    var genreFilter by rememberSaveable{mutableStateOf("Tümü")}
    var tagRefresh by remember{mutableIntStateOf(0)}
    var favorites by remember{mutableStateOf(HayBookLibrary.favorites(ctx))}
    var page by rememberSaveable{mutableIntStateOf(0)}
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var audioMs by rememberSaveable{mutableLongStateOf(0)}
    var audioSeek by remember{mutableLongStateOf(-1)}
    var audioToggle by remember{mutableIntStateOf(0)}
    var marks by remember{mutableStateOf<List<HayBookPosition>>(emptyList())}
    var notes by remember{mutableStateOf<List<HayBookNote>>(emptyList())}
    var dialog by rememberSaveable{mutableStateOf("")}
    var draft by rememberSaveable{mutableStateOf("")}
    var pageDraft by rememberSaveable{mutableStateOf("")}
    var doublePage by rememberSaveable{mutableStateOf(prefs.getBoolean("double",true))}
    var font by rememberSaveable{mutableIntStateOf(prefs.getInt("font",17).coerceIn(12,32))}
    var spacing by rememberSaveable{mutableIntStateOf(prefs.getInt("spacing",5).coerceIn(2,12))}
    var theme by rememberSaveable{mutableIntStateOf(prefs.getInt("theme",0).coerceIn(0,3))}
    var texture by rememberSaveable{mutableIntStateOf(prefs.getInt("texture",0).coerceIn(0,2))}
    var brightness by rememberSaveable{mutableFloatStateOf(prefs.getFloat("brightness",1f).coerceIn(.4f,1f))}
    var serif by rememberSaveable{mutableStateOf(prefs.getBoolean("serif",true))}
    var speed by rememberSaveable{mutableFloatStateOf(prefs.getFloat("speed",1f).coerceIn(.6f,1.8f))}
    var tracking by rememberSaveable{mutableStateOf(prefs.getBoolean("tracking",true))}
    var voice by rememberSaveable{mutableStateOf(prefs.getString("voice","").orEmpty())}
    var enginePackage by rememberSaveable{mutableStateOf(prefs.getString("engine","").orEmpty())}
    var pitch by rememberSaveable{mutableFloatStateOf(prefs.getFloat("pitch",1f).coerceIn(.65f,1.4f))}
    var allowNetwork by rememberSaveable{mutableStateOf(prefs.getBoolean("networkVoice",false))}
    var narrationMode by rememberSaveable{mutableIntStateOf(prefs.getInt("narrationMode",-1).coerceIn(-1,bookNarrations.lastIndex))}
    var expressive by rememberSaveable{mutableStateOf(prefs.getBoolean("expressive",true))}
    var speechChunkEnd by remember{mutableIntStateOf(0)}
    var previewing by remember{mutableStateOf(false)}
    var languageOverride by rememberSaveable{mutableStateOf("")}
    var speakPage by remember{mutableIntStateOf(0)}
    var speakEnd by remember{mutableIntStateOf(0)}
    var speaking by remember{mutableStateOf(false)}
    var autoRead by rememberSaveable{mutableStateOf(true)}
    var animate by rememberSaveable{mutableStateOf(true)}
    var showLibrary by rememberSaveable{mutableStateOf(true)}
    var drawerOpen by rememberSaveable{mutableStateOf(false)}
    var popularShelf by rememberSaveable{mutableStateOf(false)}
    val referenceAtlas=rememberShelfDecor()
    var pageSound by rememberSaveable{mutableStateOf(prefs.getBoolean("pageSound",true))}
    var catalog by remember{mutableStateOf<List<HayBookCatalog>>(emptyList())}
    var openedRevision by remember{mutableIntStateOf(0)}
    var importAddress by rememberSaveable{mutableStateOf("")}
    var translationSource by rememberSaveable(chosen){mutableStateOf("")}
    var translateFirst by rememberSaveable(chosen){mutableStateOf("1")}
    var translateLast by rememberSaveable(chosen){mutableStateOf("")}
    var operationLabel by remember{mutableStateOf("")}
    var operationProgress by remember{mutableFloatStateOf(-1f)}
    LaunchedEffect(Unit){catalog=withContext(Dispatchers.IO){runCatching{HayBookDiscovery.bundled(ctx)}.getOrDefault(emptyList())}}
    LaunchedEffect(pageSound){prefs.edit().putBoolean("pageSound",pageSound).apply()}
    var controls by rememberSaveable{mutableStateOf(true)}
    var textFocus by remember{mutableStateOf(false)}
    val flip=remember{Animatable(0f)}
    var turning by remember{mutableStateOf(false)}
    var speechEvent by remember{mutableStateOf<(Int,Int,Boolean,String)->Unit>({_,_,_,_->})}
    val speech=remember(enginePackage){BookSpeech(ctx,enginePackage){s,e,d,msg->speechEvent(s,e,d,msg)}}
    DisposableEffect(speech){onDispose{speech.close()}}
    val book=books.firstOrNull{it.id==chosen}
    val audio=book?.let{HayBookLibrary.isAudio(it)}==true
    val language=languageOverride.ifBlank{val tagged=book?.let{HayBookLibrary.tags(ctx,it.id).language};val known=mapOf("Türkçe" to "tr-TR","İngilizce" to "en-US","Arapça" to "ar","Almanca" to "de","Fransızca" to "fr","İspanyolca" to "es")[tagged];val origin=book?.origin.orEmpty();if(known!=null)known else if(origin.startsWith("Gutenberg")){val code=origin.substringAfter(" • ","en");if(code=="tr")"tr-TR" else if(code=="en")"en-US" else code}else "tr-TR"}
    val narrationTags=book?.let{remember(it.id,tagRefresh){HayBookLibrary.tags(ctx,it.id)}}
    val activeNarration=if(narrationMode<0)automaticBookNarration(listOf(book?.title.orEmpty(),book?.origin.orEmpty(),narrationTags?.genre.orEmpty(),narrationTags?.age.orEmpty()).joinToString(" ")) else narrationMode
    val narration=bookNarrations[activeNarration]
    val total=loaded?.count?:0
    val textPages=loaded?.pages.orEmpty()
    val first=remember{FocusRequester()}
    val menuToggle=remember{FocusRequester()}
    val referenceFirst=remember{FocusRequester()}
    val readerFocus=remember{FocusRequester()}
    val visibleLines=remember(chosen){mutableStateMapOf<Int,List<Int>>()}
    fun spreadStart(index:Int):Int=if(doublePage&&landscape)index.coerceAtLeast(0)/2*2 else index.coerceAtLeast(0)
    LaunchedEffect(controls,showLibrary,drawerOpen,examOpen,dialog,tab,book?.id){
        if(!examOpen&&dialog.isBlank()){
            textFocus=false
            withFrameNanos{}
            runCatching{if(showLibrary&&controls){if(drawerOpen)first.requestFocus() else if(tab==0&&query.isBlank()&&ageFilter=="Tümü"&&languageFilter=="Tümü"&&genreFilter=="Tümü"&&books.isNotEmpty()){runCatching{referenceFirst.requestFocus()}.onFailure{menuToggle.requestFocus()}} else menuToggle.requestFocus()} else readerFocus.requestFocus()}
        }
    }
    LaunchedEffect(doublePage,landscape){page=spreadStart(speakPage)}
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var foreground by remember{mutableStateOf(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))}
    DisposableEffect(lifecycle){val observer=androidx.lifecycle.LifecycleEventObserver{_,_->foreground=lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)};lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}}
    fun stopSpeech(){speech.stop();speaking=false;previewing=false}
    LaunchedEffect(foreground){if(!foreground)stopSpeech()}
    fun savePosition(){if(chosen.isNotBlank()&&loaded!=null&&loadedId==chosen)HayBookLibrary.savePosition(ctx,chosen,HayBookPosition(speakPage,offset,audioMs))}
    fun selectBook(id:String){savePosition();stopSpeech();if(chosen!=id){loaded=null;loadedId="";chosen=id};textFocus=false;drawerOpen=false;showLibrary=false;controls=false;HayBookLibrary.noteOpened(ctx,id);openedRevision++}
    fun importUri(uri:Uri){if(busy)return;busy=true;error="";scope.launch{try{val b=withContext(Dispatchers.IO){HayBookLibrary.importBook(ctx,uri)};books=HayBookLibrary.books(ctx);selectBook(b.id)}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Kitap açılamadı."}}finally{busy=false}}}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
        if(uris.isNotEmpty()&&!busy){
            busy=true;error="";scope.launch{
                var last:HayBookRecord?=null
                val errors=mutableListOf<String>()
                try{
                    uris.forEachIndexed{i,uri->
                        operationLabel="Kitap ekleniyor: "+(i+1)+"/"+uris.size
                        operationProgress=i.toFloat()/uris.size
                        try{last=withContext(Dispatchers.IO){HayBookLibrary.importBook(ctx,uri)}}catch(c:CancellationException){throw c}catch(e:Exception){errors.add(e.message.orEmpty())}
                    }
                    books=HayBookLibrary.books(ctx)
                    if(uris.size==1)last?.let{selectBook(it.id)}
                    if(errors.isNotEmpty())error=errors.size.toString()+" dosya eklenemedi: "+errors.first()
                }finally{busy=false;operationLabel="";operationProgress=-1f}
            }
        }
    }
    var transferId by rememberSaveable{mutableStateOf("")}
    val transferExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")){uri->if(uri!=null&&!busy){val record=books.firstOrNull{it.id==transferId};if(record!=null){busy=true;scope.launch{try{withContext(Dispatchers.IO){HayBookLibrary.exportTransfer(ctx,record,uri)};error="Aktarım dosyası kaydedildi. Telefona gönderip HayBook aktarımını aç."}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Aktarım kaydedilemedi."}}finally{busy=false}}}}}
    val transferImport=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null&&!busy){busy=true;scope.launch{try{val record=withContext(Dispatchers.IO){HayBookLibrary.importTransfer(ctx,uri)};books=HayBookLibrary.books(ctx);favorites=HayBookLibrary.favorites(ctx);selectBook(record.id);tab=0;error=""}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Aktarım okunamadı."}}finally{busy=false}}}}
    fun importFile(){picker.launch(arrayOf("*/*"))}
    fun importLink(){
        if(busy||importAddress.isBlank())return
        busy=true;error="";dialog="";operationLabel="Kitap dosyası indiriliyor…"
        scope.launch{
            try{val b=withContext(Dispatchers.IO){HayBookLibrary.importUrl(ctx,importAddress)};books=HayBookLibrary.books(ctx);selectBook(b.id);importAddress=""}
            catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Bağlantı indirilemedi."}}
            finally{busy=false;operationLabel="";operationProgress=-1f}
        }
    }
    fun extractReadableBook(){
        val original=book?:return
        if(busy)return
        stopSpeech();busy=true;dialog="";error="";operationLabel="Kitap metni çıkarılıyor…";operationProgress=0f
        scope.launch{
            try{
                val extracted=HayBookTextExtraction.createReadableCopy(ctx,original){done,count->
                    withContext(Dispatchers.Main){operationLabel="Sayfa metni çıkarılıyor: "+done+"/"+count;operationProgress=done.toFloat()/count.coerceAtLeast(1)}
                }
                books=HayBookLibrary.books(ctx);selectBook(extracted.id)
            }catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Metin çıkarılamadı."}}
            finally{busy=false;operationLabel="";operationProgress=-1f}
        }
    }
    fun downloadTurkishVoice(){
        if(busy)return
        stopSpeech();busy=true;error="";dialog="";operationLabel="Türkçe DFKI ses motoru indiriliyor…";operationProgress=-1f
        scope.launch{
            try{
                val apk=HayBookVoiceDownload.download(ctx){progress->withContext(Dispatchers.Main){operationProgress=if(progress<0)-1f else progress/100f;operationLabel="Türkçe ses paketi "+if(progress<0)"indiriliyor…" else "%"+progress}}
                HayBookVoiceDownload.install(ctx,apk)
                error="Android kurulumunu onayladıktan sonra Ses menüsünden yeni motoru seç."
            }catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Ses motoru kurulamadı."}}
            finally{busy=false;operationLabel="";operationProgress=-1f}
        }
    }
    fun prepareTranslationModels(all:Boolean){
        if(busy)return
        stopSpeech();busy=true;dialog="";operationLabel="Dil modelleri indiriliyor…";operationProgress=0f;error=""
        scope.launch{
            try{
                val codes=if(all)com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages() else listOf("en","ar","de","fr","es","ru","it","fa","az").filter{it in com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages()}
                val failures=HayBookTranslation.prepareLanguages(codes){done,count,code->withContext(Dispatchers.Main){operationLabel="Dil paketi: "+Locale.forLanguageTag(code).getDisplayLanguage(Locale("tr","TR"))+" • "+done+"/"+count;operationProgress=done.toFloat()/count.coerceAtLeast(1)}}
                error=if(failures.isEmpty())"Çeviri dil paketleri hazır." else "İndirilemeyen diller: "+failures.joinToString(", ")
            }catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}
            finally{busy=false;operationLabel="";operationProgress=-1f}
        }
    }
    fun translateBook(first:Int=0,last:Int=-1){
        val original=book?:return
        if(busy)return
        stopSpeech();busy=true;error="";dialog="";operationLabel="Türkçe dil modeli hazırlanıyor…";operationProgress=0f
        scope.launch{
            try{
                val translated=HayBookTranslation.translate(ctx,original,translationSource.ifBlank{language},first,last){done,count->
                    withContext(Dispatchers.Main){operationLabel=if(done==0)"Türkçe dil modeli hazırlanıyor…" else "Türkçeye çevriliyor: "+done+"/"+count;operationProgress=done.toFloat()/count}
                }
                books=HayBookLibrary.books(ctx);languageOverride="";selectBook(translated.id)
            }catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Çeviri tamamlanamadı."}}
            finally{busy=false;operationLabel="";operationProgress=-1f}
        }
    }
    fun downloadSacred(meal:Boolean){
        if(busy)return
        busy=true;error=""
        scope.launch{
            try{
                val b=withContext(Dispatchers.IO){if(meal)HayBookLibrary.downloadElmalili(ctx)else HayBookLibrary.downloadQuran(ctx)}
                books=HayBookLibrary.books(ctx);selectBook(b.id);tab=0
            }catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Eser indirilemedi."}}
            finally{busy=false}
        }
    }
    fun openTurkishVersion(){
        val original=book?:return
        if(busy)return
        if(original.origin.startsWith("Tanzil Quran Text")){downloadSacred(true);return}
        HayBookLibrary.turkishEdition(ctx,original)?.let{selectBook(it.id);dialog="";return}
        val edition=HayBookLibrary.turkishCatalogEdition(ctx,original,catalog)
        if(edition!=null){dialog="";busy=true;error="";operationLabel="Türkçe baskı indiriliyor…";scope.launch{
            try{val record=withContext(Dispatchers.IO){HayBookLibrary.download(ctx,edition)};books=HayBookLibrary.books(ctx);selectBook(record.id)}
            catch(c:CancellationException){throw c}catch(e:Exception){error="Türkçe baskı indirilemedi: "+e.message.orEmpty();dialog="Türkçeye çevir"}
            finally{busy=false;operationLabel=""}
        };return}
        translateFirst=(speakPage+1).coerceAtLeast(1).toString();translateLast="";dialog="Türkçeye çevir"
    }
    fun downloadTurkish(title:String){if(busy)return;busy=true;error="";scope.launch{try{val b=withContext(Dispatchers.IO){HayBookLibrary.downloadTurkishStory(ctx,title)};books=HayBookLibrary.books(ctx);selectBook(b.id);tab=0}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Eser indirilemedi."}}finally{busy=false}}}
    fun download(item:HayBookCatalog,open:Boolean=true){if(busy)return;busy=true;error="";operationLabel="Tam kitap indiriliyor: "+item.title;scope.launch{try{val b=withContext(Dispatchers.IO){HayBookLibrary.download(ctx,item)};books=HayBookLibrary.books(ctx);if(open){selectBook(b.id);tab=0}}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"İndirme başarısız."}}finally{busy=false;operationLabel="";operationProgress=-1f}}}
    LaunchedEffect(Unit){busy=true;operationLabel="Hazır tam kitaplar kütüphaneye kuruluyor…";try{withContext(Dispatchers.IO){HayBookLibrary.removeDemoBooks(ctx);HayBookLibrary.installBundled(ctx)};books=HayBookLibrary.books(ctx);if(chosen.isBlank()||books.none{it.id==chosen})chosen=HayBookLibrary.last(ctx).takeIf{id->books.any{it.id==id}}?:books.firstOrNull()?.id.orEmpty()}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}finally{busy=false;operationLabel=""}}
    LaunchedEffect(initialUri){if(initialUri.startsWith("content://"))importUri(Uri.parse(initialUri))}
    LaunchedEffect(chosen,book){loaded=null;loadedId="";stopSpeech();val b=book?:return@LaunchedEffect;val pos=HayBookLibrary.position(ctx,b.id);page=pos.page;speakPage=page;offset=pos.offset;audioMs=pos.audio;audioSeek=-1;marks=HayBookLibrary.marks(ctx,b.id);notes=HayBookLibrary.notes(ctx,b.id);try{loaded=withContext(Dispatchers.IO){HayBookLibrary.load(b)};speakPage=page.coerceIn(0,(loaded!!.count-1).coerceAtLeast(0));page=spreadStart(speakPage);offset=offset.coerceIn(0,loaded!!.pages.getOrNull(speakPage)?.length?:0);speakEnd=offset;loadedId=b.id}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Kitap okunamadı."}}}
    LaunchedEffect(chosen,page,offset,audioMs,speakPage,loaded){if(chosen.isNotBlank()&&loaded!=null)savePosition()}
    LaunchedEffect(font,spacing,theme,texture,brightness,serif,doublePage,speed,tracking){prefs.edit().putInt("font",font).putInt("spacing",spacing).putInt("theme",theme).putInt("texture",texture).putFloat("brightness",brightness).putBoolean("serif",serif).putBoolean("double",doublePage).putFloat("speed",speed).putBoolean("tracking",tracking).apply()}
    fun startSpeech(index:Int,start:Int){
        if(book?.origin?.startsWith("Tanzil Quran Text")==true)return
        val text=textPages.getOrNull(index)?:return
        speakPage=index;offset=start.coerceIn(0,text.length);speakEnd=offset
        speechChunkEnd=narrationSegmentEnd(text,offset,expressive)
        val part=text.substring(offset,speechChunkEnd).trimEnd()
        val lively=expressive&&part.endsWith("!")
        val question=expressive&&part.endsWith("?")
        val rate=(speed*narration.rate*(if(lively)1.05f else if(question).96f else 1f)).coerceIn(.6f,1.8f)
        val tone=(pitch*narration.tone*(if(lively)1.06f else if(question)1.03f else 1f)).coerceIn(.65f,1.4f)
        speaking=speech.speak(text,offset,rate,language,voice,tone,allowNetwork,speechChunkEnd)
        if(!speaking)error=speech.status
    }
    LaunchedEffect(narrationMode,expressive){prefs.edit().putInt("narrationMode",narrationMode).putBoolean("expressive",expressive).apply()}
    LaunchedEffect(enginePackage,voice,pitch,allowNetwork){prefs.edit().putString("engine",enginePackage).putString("voice",voice).putFloat("pitch",pitch).putBoolean("networkVoice",allowNetwork).apply()}
    SideEffect{speechEvent={s,e,done,msg->
        if(previewing){if(done||msg.isNotBlank()){previewing=false;if(msg.isNotBlank())error=msg}}else
        if(msg.isNotBlank()){error=msg;stopSpeech()}else if(done){if(speaking&&speechChunkEnd<(textPages.getOrNull(speakPage)?.length?:0)){val current=textPages[speakPage];var next=speechChunkEnd;while(next<current.length&&current[next].isWhitespace())next++;if(next<current.length)startSpeech(speakPage,next)else{offset=current.length;speaking=false;if(autoRead&&speakPage+1<textPages.size){val following=speakPage+1;page=spreadStart(following);startSpeech(following,0)}}}else if(speaking&&autoRead&&speakPage+1<textPages.size){val next=speakPage+1;page=spreadStart(next);startSpeech(next,0)}else{offset=textPages.getOrNull(speakPage)?.length?:0;speaking=false}}else{offset=s;speakEnd=e}
    }}
    fun jump(next:Int,nextOffset:Int=0){if(total<=0)return;stopSpeech();speakPage=next.coerceIn(0,total-1);page=spreadStart(speakPage);offset=nextOffset.coerceIn(0,textPages.getOrNull(speakPage)?.length?:0);speakEnd=(offset+1).coerceAtMost(textPages.getOrNull(speakPage)?.length?:0)}
    val paperAudio=remember{BookPaperSound()}
    DisposableEffect(paperAudio){onDispose{paperAudio.close()}}
    fun turn(delta:Int,spread:Boolean=doublePage&&landscape){
        if(turning||total==0||audio)return
        val target=(page+delta*(if(spread)2 else 1)).coerceAtLeast(0)
        if(target>=total||target==page)return
        turning=true
        if(pageSound)paperAudio.play()
        stopSpeech()
        scope.launch{try{if(animate)flip.animateTo(if(delta>0)-86f else 86f,tween(240));jump(target);if(animate){flip.snapTo(if(delta>0)88f else -88f);flip.animateTo(0f,tween(310))}}finally{turning=false;flip.snapTo(0f)}}
    }
    fun toggleRead(){if(book?.origin?.startsWith("Tanzil Quran Text")==true){error="Kur’an tilaveti için Dinî ve Antik Eserler içindeki gerçek okuyucu kaynağını kullan. Sistem TTS tilavet değildir.";return};if(audio){audioToggle=if(audioToggle<0)1 else audioToggle+1;return};if(speaking){stopSpeech();return};if(textPages.isEmpty()){error="Bu dosya görsel sayfalardan oluşuyor; metin seslendirme desteklenmiyor.";return};val current=textPages.getOrNull(speakPage)?:return;if(offset>=current.length&&speakPage<textPages.lastIndex){val next=speakPage+1;page=spreadStart(next);startSpeech(next,0)}else startSpeech(speakPage,if(offset>=current.length)0 else offset)}
    fun readingOffsets(index:Int):List<Int>{
        val text=textPages.getOrNull(index).orEmpty()
        if(text.isEmpty())return listOf(0)
        return visibleLines[index]?.filter{it in 0 until text.length}?.distinct()?.takeIf{it.isNotEmpty()}
            ?: (listOf(0)+Regex("[.!?\\n]+\\s*").findAll(text).map{it.range.last+1}.filter{it<text.length}.toList()).distinct()
    }
    fun moveReadingOffset(delta:Int){
        if(turning||total==0)return
        if(audio){audioSeek=(audioMs+delta*15000L).coerceAtLeast(0);return}
        if(textPages.isEmpty()){turn(delta);return}
        val resume=speaking
        val points=readingOffsets(speakPage)
        val line=points.indexOfLast{it<=offset}.coerceAtLeast(0)
        var targetPage=speakPage
        var targetOffset=points.getOrNull(line+delta)
        if(targetOffset==null){
            targetPage=speakPage+delta
            if(targetPage !in textPages.indices)return
            val next=readingOffsets(targetPage)
            targetOffset=if(delta>0)next.first() else next.last()
        }
        val nextOffset=targetOffset?:return
        jump(targetPage,nextOffset)
        val text=textPages.getOrNull(targetPage).orEmpty()
        speakEnd=readingOffsets(targetPage).firstOrNull{it>offset}?:text.length
        if(resume)startSpeech(targetPage,nextOffset)
    }
    val (bookVoice,toggleBookVoice)=rememberHayVoice(!examOpen&&dialog.isBlank(),speaking||previewing){alternatives->
        var handled=false
        for(heard in alternatives){
            when(normalizeHayVoice(heard)){
                "sonraki sayfa","ileri sayfa","sayfayi cevir","sonraki"->{turn(1);handled=true}
                "onceki sayfa","geri sayfa","onceki"->{turn(-1);handled=true}
                "asagi kaydir","sonraki satir"->{moveReadingOffset(1);handled=true}
                "yukari kaydir","onceki satir"->{moveReadingOffset(-1);handled=true}
                "okumaya basla","devam et","oku"->{if(!speaking)toggleRead();handled=true}
                "duraklat","dur","okumayi durdur"->{stopSpeech();handled=true}
                "kitapligi ac","kutuphaneyi ac"->{savePosition();stopSpeech();showLibrary=true;controls=true;handled=true}
                "okuma menusu","menuyu ac"->{controls=true;handled=true}
                "tam ekran"->{if(book!=null){controls=false;showLibrary=false};handled=true}
            }
            if(handled)break
        }
        handled
    }
    fun listenBook(){if(!bookVoice.enabled)stopSpeech();toggleBookVoice()}
    fun mark(){if(book==null)return;val pos=HayBookPosition(speakPage,offset,audioMs);marks=if(pos in marks)marks-pos else marks+pos;HayBookLibrary.marks(ctx,chosen,marks)}
    fun toggleFavorite(){if(book==null)return;favorites=if(chosen in favorites)favorites-chosen else favorites+chosen;HayBookLibrary.favorites(ctx,favorites)}
    fun back(){when{dialog.isNotBlank()->{if(previewing)stopSpeech();dialog="";textFocus=false};!controls->{controls=true};!showLibrary->{savePosition();stopSpeech();showLibrary=true;controls=true};drawerOpen->{drawerOpen=false};else->{savePosition();stopSpeech();onBack()}}}
    BackHandler{back()}
    DisposableEffect(ctx){var current:Context?=ctx;while(current!=null&&current !is MainActivity)current=(current as? ContextWrapper)?.baseContext;val owner=current as? MainActivity;var last=0L;val h:(MotionEvent)->Boolean={e->val code=bookAxisDirection(e.getAxisValue(MotionEvent.AXIS_X),e.getAxisValue(MotionEvent.AXIS_Y))?:bookAxisDirection(e.getAxisValue(MotionEvent.AXIS_HAT_X),e.getAxisValue(MotionEvent.AXIS_HAT_Y));if(code!=null&&android.os.SystemClock.uptimeMillis()-last>170){last=android.os.SystemClock.uptimeMillis();dispatchPhoneRemoteKey(ctx,code)};true};owner?.bookJoystickHandler=h;onDispose{if(owner!=null&&owner.bookJoystickHandler===h)owner.bookJoystickHandler=null}}
    if(examOpen){HayBookExamPage(onBack={examOpen=false},onPdf={source->if(!busy){busy=true;scope.launch{try{val record=withContext(Dispatchers.IO){HayBookLibrary.downloadDrivingPdf(ctx,source)};books=HayBookLibrary.books(ctx);examOpen=false;selectBook(record.id);tab=0}catch(c:CancellationException){throw c}catch(ex:Exception){error=ex.message.orEmpty().ifBlank{"Belge açılamadı."};examOpen=false}finally{busy=false}}}});return}
    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides if (showLibrary) "haybook_tab_$tab" else "haybook_reader") {
    BoxWithConstraints(Modifier.fillMaxSize().background(if(showLibrary)homeBackgroundBrush(LocalTheme.current) else Brush.radialGradient(listOf(Color(0xFF352416),Color(0xFF100D0C),Color(0xFF090B0D)))).onPreviewKeyEvent{e->
        val code=e.nativeKeyEvent.keyCode
        if((textFocus&&showLibrary&&controls)||dialog.isNotBlank())false else {
            val supported=(!showLibrary&&code in NativeKey.KEYCODE_F1..NativeKey.KEYCODE_F12) || code in setOf(NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START,NativeKey.KEYCODE_VOICE_ASSIST,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE,NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_BUTTON_Y,NativeKey.KEYCODE_BUTTON_B,NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_MEDIA_STOP,NativeKey.KEYCODE_MEDIA_REWIND,NativeKey.KEYCODE_MEDIA_FAST_FORWARD,NativeKey.KEYCODE_PAGE_UP,NativeKey.KEYCODE_PAGE_DOWN) || (!controls&&!showLibrary&&code in setOf(NativeKey.KEYCODE_DPAD_UP,NativeKey.KEYCODE_DPAD_DOWN,NativeKey.KEYCODE_DPAD_LEFT,NativeKey.KEYCODE_DPAD_RIGHT,NativeKey.KEYCODE_DPAD_CENTER,NativeKey.KEYCODE_ENTER,NativeKey.KEYCODE_NUMPAD_ENTER,NativeKey.KEYCODE_BUTTON_A))
            if(!supported)false else{
                val openMenu=!controls&&!showLibrary&&code in setOf(NativeKey.KEYCODE_DPAD_CENTER,NativeKey.KEYCODE_ENTER,NativeKey.KEYCODE_NUMPAD_ENTER,NativeKey.KEYCODE_BUTTON_A)
                val trackRepeat=!controls&&!showLibrary&&code in setOf(NativeKey.KEYCODE_DPAD_UP,NativeKey.KEYCODE_DPAD_DOWN)
                if(openMenu){if(e.type==KeyEventType.KeyUp&&!e.nativeKeyEvent.isCanceled)controls=true}
                else if(e.type==KeyEventType.KeyDown&&(e.nativeKeyEvent.repeatCount==0||trackRepeat))when(code){
                NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START->if(!showLibrary)controls=true else drawerOpen=!drawerOpen
                NativeKey.KEYCODE_F1->if(!speaking)toggleRead()
                NativeKey.KEYCODE_F2->stopSpeech()
                NativeKey.KEYCODE_F3->moveReadingOffset(-1)
                NativeKey.KEYCODE_F4->moveReadingOffset(1)
                NativeKey.KEYCODE_F10->turn(1)
                NativeKey.KEYCODE_F11->turn(-1)
                NativeKey.KEYCODE_F12->{savePosition();stopSpeech();showLibrary=true;controls=true}
                NativeKey.KEYCODE_VOICE_ASSIST->if(!showLibrary)listenBook()
                NativeKey.KEYCODE_BUTTON_B->back()
                NativeKey.KEYCODE_BUTTON_Y->{controls=!controls;showLibrary=false;textFocus=false}
                NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE->toggleRead()
                NativeKey.KEYCODE_MEDIA_STOP->if(audio){audioSeek=0;audioToggle= -1}else stopSpeech()
                NativeKey.KEYCODE_MEDIA_REWIND->if(audio)audioSeek=(audioMs-15000).coerceAtLeast(0)else moveReadingOffset(-1)
                NativeKey.KEYCODE_MEDIA_FAST_FORWARD->if(audio)audioSeek=audioMs+15000 else moveReadingOffset(1)
                NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_PAGE_UP,NativeKey.KEYCODE_DPAD_LEFT->turn(-1)
                NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_PAGE_DOWN,NativeKey.KEYCODE_DPAD_RIGHT->turn(1)
                NativeKey.KEYCODE_DPAD_UP->moveReadingOffset(-1)
                NativeKey.KEYCODE_DPAD_DOWN->moveReadingOffset(1)
                NativeKey.KEYCODE_DPAD_CENTER,NativeKey.KEYCODE_ENTER->controls=true
            };true}
        }
    }){
        val wide=maxWidth>=650.dp&&maxWidth>maxHeight
        val shelfViewport=(maxHeight-48.dp).coerceAtLeast(240.dp)
        val referenceHome=tab==0&&query.isBlank()&&ageFilter=="Tümü"&&languageFilter=="Tümü"&&genreFilter=="Tümü"
        val portrait=maxHeight>maxWidth
        val spread=doublePage&&!portrait
        val readerHeight=if(!controls)(maxHeight-54.dp).coerceAtLeast(180.dp) else (maxHeight*.64f).coerceAtLeast(180.dp)
        val menu:@Composable ()->Unit={
            BookPanel(Modifier.fillMaxWidth()){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    Image(androidx.compose.ui.res.painterResource(R.drawable.ic_haybook),null,Modifier.size(43.dp));Column{Text("HayBook",color=BookGold,fontFamily=FontFamily.Serif,fontSize=26.sp,fontWeight=FontWeight.Bold);Text("Dijital Kütüphane",color=BookMuted,fontSize=10.sp)}
                }
                HorizontalDivider(color=BookGold.copy(.30f))
                BookKey("Ana ekran",Icons.Rounded.Home,Modifier.fillMaxWidth().focusRequester(first)){savePosition();stopSpeech();onBack()}
                bookTabs.forEachIndexed{i,label->BookKey(label,bookIcons[i],Modifier.fillMaxWidth(),tab==i){drawerOpen=false;if(i==6){savePosition();stopSpeech();examOpen=true}else{tab=i;popularShelf=false;showLibrary=true}}}
                Spacer(Modifier.height(4.dp))
                book?.let{b->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){BookCover(b,Modifier.width(48.dp).height(68.dp));Column(Modifier.weight(1f)){Text("Kaldığın yerden devam et",color=BookGold,fontSize=11.sp);Text(b.title,color=BookInk,fontSize=11.sp,maxLines=2);Text(if(total>0)"%"+((page+1)*100/total)else "Sesli kitap",color=BookMuted,fontSize=10.sp)}}}
                BookKey("Kitap ekle",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth()){dialog="Kitap ekle"}
                BookKey("Kitap bilgileri / yaş / dil / tür",Icons.Rounded.Edit,Modifier.fillMaxWidth()){dialog="Kitap bilgileri"}
                BookKey("Telefonda devam et",Icons.Rounded.PhoneAndroid,Modifier.fillMaxWidth()){dialog="Cihazlar arası aktarım"}
                BookKey("Menüyü kapat",Icons.Rounded.Close,Modifier.fillMaxWidth()){drawerOpen=false}
            }
        }
        val shelf:@Composable ()->Unit={
            if(referenceHome){
                val tags=remember(books,tagRefresh){books.associate{it.id to HayBookLibrary.tags(ctx,it.id)}}
                val history=remember(books,openedRevision){books.filter{HayBookLibrary.openCount(ctx,it.id)>0||HayBookLibrary.position(ctx,it.id)!=HayBookPosition()}.sortedByDescending{HayBookLibrary.openedAt(ctx,it.id)}}
                val popular=remember(history,openedRevision){history.sortedByDescending{HayBookLibrary.openCount(ctx,it.id)}}
                val fav=books.filter{it.id in favorites}
                val recommended=catalog.filter{it.category=="Dünya klasikleri"||it.category=="Macera ve gezi"||it.category=="Polisiye ve gizem"}.distinctBy{it.title}.take(10)
                fun localTile(b:HayBookRecord,badge:String=""):ReferenceShelfBook{
                    val path:Any?=b.cover.takeIf{it.isNotBlank()&&File(it).exists()}?.let{File(it)}?:catalog.firstOrNull{HayBookLibrary.catalogOrigin(it)==b.origin}?.let{HayBookLibrary.coverUrl(it)}
                    val pg=HayBookLibrary.position(ctx,b.id).page+1
                    return ReferenceShelfBook(b.title,b.author,path,badge.ifBlank{if(b.id==chosen&&total>0)"%"+((page+1)*100/total).coerceIn(1,100) else "Sayfa "+pg},b.id==chosen){selectBook(b.id)}
                }
                fun onlineTile(b:HayBookCatalog):ReferenceShelfBook{
                    val found=HayBookLibrary.installed(ctx,b)
                    val cover=HayBookLibrary.coverUrl(b)
                    return if(found!=null)ReferenceShelfBook(found.title,found.author,found.cover.takeIf{it.isNotBlank()}?.let{File(it)}?:cover,"Oku",found.id==chosen){selectBook(found.id)}
                    else ReferenceShelfBook(b.title,b.author,cover,b.language.uppercase()+" • İNDİR"){download(b)}
                }
                val seed=(books.filter{tags[it.id]?.genre!="Çocuk ve masal"}.map{localTile(it,"Oku")}+recommended.map{onlineTile(it)}).distinctBy{it.title}
                fun fillRow(actual:List<ReferenceShelfBook>,count:Int,extra:List<ReferenceShelfBook>):List<ReferenceShelfBook> = (actual+extra.filter{candidate->actual.none{it.title==candidate.title}}).distinctBy{it.title}.take(count)
                val hero=fillRow(history.map{localTile(it)},3,seed)
                val popularBooks=fillRow(popular.map{localTile(it,"Oku")},7,seed)
                val favBooks=fillRow(fav.map{localTile(it,"Favori")},6,recommended.drop(3).map{onlineTile(it)}+seed)
                val children=fillRow(books.filter{tags[it.id]?.genre=="Çocuk ve masal"}.sortedBy{if(tags[it.id]?.language=="Türkçe")0 else 1}.map{localTile(it,(tags[it.id]?.language?:"")+" • Oku")},6,catalog.filter{it.category=="Çocuk ve masal"}.map{onlineTile(it)})
                val religious=(listOf(ReferenceShelfBook("Kur’an-ı Kerim","Arapça asıl",null,"İndir / oku"){downloadSacred(false)},ReferenceShelfBook("Elmalılı Türkçe meal","Elmalılı M. Hamdi Yazır",null,"İndir / oku"){downloadSacred(true)})+hayBookHeritageDownloads.map{onlineTile(it)}).take(6)
                val heroHeight=if(wide)(shelfViewport*.48f).coerceAtLeast(184.dp) else 200.dp
                val normalHeight=if(wide)(shelfViewport*.39f).coerceAtLeast(156.dp) else 184.dp
                Column(Modifier.fillMaxWidth().padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(if(wide)14.dp else 10.dp)){
                    ReferenceLibraryShelf("Okumaya Devam Et",Icons.Rounded.MenuBook,hero,0,heroHeight,wide,referenceAtlas,if(history.isEmpty())"Okumaya başlamak için öneriler" else if(history.size<3)"Diğer kitaplar: öneri" else "",firstFocus=referenceFirst){popularShelf=false;tab=1}
                    ReferenceLibraryShelf("En Çok Okunan",Icons.Rounded.BarChart,popularBooks,1,normalHeight,wide,referenceAtlas,if(popular.size<7)"Önerilen kitaplar da gösterilir" else ""){popularShelf=true;tab=1}
                    ReferenceLibraryShelf("Favori Kitaplar",Icons.Rounded.FavoriteBorder,favBooks,2,normalHeight,wide,referenceAtlas,if(fav.size<6)"Öneriler • favorilerin ayrı tutulur" else ""){popularShelf=false;tab=4}
                    ReferenceLibraryShelf("Çocuk ve Masal",Icons.Rounded.AutoStories,children,3,normalHeight,wide,referenceAtlas){tab=7}
                    ReferenceLibraryShelf("Dinî ve Tarihî Eserler",Icons.Rounded.AccountBalance,religious,4,normalHeight,wide,referenceAtlas){tab=11}
                    val turkish=listOf("Falaka","Diyet","Forsa","Yalnız Efe","And").map{title->ReferenceShelfBook(title,"Ömer Seyfettin",null,"Türkçe • İndir"){downloadTurkish(title)}}
                    ReferenceLibraryShelf("Türkçe Klasik Hikâyeler",Icons.Rounded.MenuBook,turkish,5,normalHeight,wide,referenceAtlas){genreFilter="Hikâye"}
                    catalog.groupBy{it.category}.filterKeys{it!="Çocuk ve masal"}.forEach{(genre,items)->
                        ReferenceLibraryShelf(genre,Icons.Rounded.MenuBook,items.distinctBy{it.title}.take(6).map{onlineTile(it)},5,normalHeight,wide,referenceAtlas){genreFilter=genre}
                    }
                    BookKey("İndirilen ve hazır kitaplar",Icons.Rounded.Download,Modifier.fillMaxWidth()){tab=5}
                    BookKey("Sınav ve eğitim",Icons.Rounded.Quiz,Modifier.fillMaxWidth()){examOpen=true}
                }
            }else BookPanel(Modifier.fillMaxWidth()){
                Row(verticalAlignment=Alignment.CenterVertically){Text(bookTabs[tab],color=BookInk,fontFamily=FontFamily.Serif,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text("("+books.size+" kitap)",color=BookMuted,fontSize=9.sp)}
                if(tab==3){HayBookCatalogShelf(wide,books,onDownload={download(it)},onInstall={download(it,false)})}
                else if(tab==7){HayBookChildren{story->if(!busy){busy=true;scope.launch{try{val b=withContext(Dispatchers.IO){HayBookLibrary.childBook(ctx,story)};books=HayBookLibrary.books(ctx);selectBook(b.id);tab=0}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}finally{busy=false}}}}}
                else if(tab==8){HayBookStores{importFile()}}
                else if(tab==9||tab==11){HayBookHeritage(tab==9,onDownload={download(it)},onQuran={if(!busy){busy=true;scope.launch{try{val record=withContext(Dispatchers.IO){HayBookLibrary.downloadQuran(ctx)};books=HayBookLibrary.books(ctx);selectBook(record.id);tab=0}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}finally{busy=false}}}},onMeal={if(!busy){busy=true;scope.launch{try{val record=withContext(Dispatchers.IO){HayBookLibrary.downloadElmalili(ctx)};books=HayBookLibrary.books(ctx);selectBook(record.id);tab=0}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}finally{busy=false}}}})}
                else if(tab==10){HayBookWriter(onRead={record->books=HayBookLibrary.books(ctx);selectBook(record.id);tab=0},onImport={importFile()})}
                else{
                    val tags=remember(books,tagRefresh){books.associate{it.id to HayBookLibrary.tags(ctx,it.id)}}
                    if(ageFilter!="Tümü"||languageFilter!="Tümü"||genreFilter!="Tümü")Text("Yaş: "+ageFilter+" • Dil: "+languageFilter+" • Tür: "+genreFilter,color=BookMuted,fontSize=11.sp)
                    val list=books.filter{b->val t=tags[b.id]?:HayBookTags();(ageFilter=="Tümü"||t.age==ageFilter)&&(languageFilter=="Tümü"||t.language==languageFilter)&&(genreFilter=="Tümü"||t.genre==genreFilter)&&(query.isBlank()||(b.title+" "+b.author).contains(query,true))&&when(tab){1->HayBookLibrary.openCount(ctx,b.id)>0||HayBookLibrary.position(ctx,b.id)!=HayBookPosition();2->HayBookLibrary.isAudio(b);4->b.id in favorites;5->true;else->true}}.sortedBy{if(tags[it.id]?.language=="Türkçe")0 else 1}
                    val columns=if(wide)6 else 3
                    val history=remember(list,openedRevision){list.filter{HayBookLibrary.openCount(ctx,it.id)>0||HayBookLibrary.position(ctx,it.id)!=HayBookPosition()}.sortedByDescending{HayBookLibrary.openedAt(ctx,it.id)}}
                    val popular=remember(history,openedRevision){history.sortedByDescending{HayBookLibrary.openCount(ctx,it.id)}}
                    val groups=if(tab==1&&popularShelf)linkedMapOf("En Çok Okunan" to popular) else if(tab==0)linkedMapOf("Okumaya devam et" to history,"En çok okudukların" to popular,"Favori kitaplar" to list.filter{it.id in favorites},"Çevrimdışı Türkçe masallar" to list.filter{it.origin.startsWith("HayBook özgün kısa masal")},"İndirilen ve hazır kitaplar" to list) else linkedMapOf(bookTabs[tab] to list)
                    groups.forEach{(genre,items)->
                        BookShelfHeader(genre,items.size)
                        if(items.isEmpty())Text(if(genre.contains("Favori"))"Beğendiğin kitapları favorilere ekle." else "Kitap okudukça bu raf dolacak.",color=BookMuted,fontSize=12.sp,modifier=Modifier.padding(8.dp))
                        else BookShelfRow("local_${tab}_$genre"){items.take(if(tab==0)18 else 120).forEach{b->
                            BookShelfTile(b.title,b.author,b.cover.takeIf{it.isNotBlank()}?.let{File(it)},"Oku",wide,chosen==b.id,contentId="local_${b.id}"){selectBook(b.id)}
                        }}
                    }
                    if(tab==0){
                        val turkish=listOf("Falaka","Diyet","Forsa","Yalnız Efe","And").filter{query.isBlank()||it.contains(query,true)||"Ömer Seyfettin".contains(query,true)}
                        if(languageFilter in listOf("Tümü","Türkçe")&&genreFilter in listOf("Tümü","Hikâye","Belirtilmemiş")&&ageFilter=="Tümü"&&turkish.isNotEmpty()){
                            BookShelfHeader("Türkçe klasik hikâyeler",turkish.size)
                            BookShelfRow("tr_classic"){turkish.forEach{title->BookShelfTile(title,"Ömer Seyfettin",null,"Türkçe • İndir / oku",wide,contentId="tr_classic_$title"){downloadTurkish(title)}}}
                        }
                        val langCodes=mapOf("Türkçe" to "tr","İngilizce" to "en","Arapça" to "ar","Almanca" to "de","Fransızca" to "fr","İspanyolca" to "es")
                        val ready=catalog.filter{(languageFilter=="Tümü"||it.language==langCodes[languageFilter])&&(genreFilter=="Tümü"||it.category==genreFilter)&&(query.isBlank()||(it.title+" "+it.author).contains(query,true))&&ageFilter=="Tümü"}
                        ready.groupBy{it.category}.forEach{(genre,items)->
                            BookShelfHeader(genre,items.size)
                            BookShelfRow("cat_$genre"){items.distinctBy{it.title.lowercase()}.take(if(genreFilter==genre)60 else 5).forEach{item->
                                BookShelfTile(item.title,item.author,HayBookLibrary.coverUrl(item),item.language.uppercase()+" • İndir / oku",wide,contentId="cat_${genre}_${item.title}_${item.language}"){download(item)}
                            };BookKey(if(genreFilter==genre)"Tüm raflar" else "Tümünü gör",Icons.Rounded.ArrowForward,Modifier.width(100.dp).height(54.dp)){genreFilter=if(genreFilter==genre)"Tümü" else genre}}
                        }
                        if(query.isBlank()&&ageFilter=="Tümü"&&genreFilter=="Tümü"&&languageFilter=="Tümü"){
                            BookShelfHeader("Dinî ve antik eserler",0)
                            BookShelfRow("sacred"){BookKey("Kur’an ve meal",Icons.Rounded.MenuBook,Modifier.width(145.dp).height(72.dp)){tab=11};BookKey("Dinler ve tarih",Icons.Rounded.AccountBalance,Modifier.width(145.dp).height(72.dp)){tab=11}}
                            BookShelfHeader("Sınav ve eğitim",0)
                            BookShelfRow("exams"){BookKey("Ehliyet sınavları",Icons.Rounded.Quiz,Modifier.width(145.dp).height(72.dp)){examOpen=true};BookKey("Soru bankası",Icons.Rounded.School,Modifier.width(145.dp).height(72.dp)){examOpen=true};BookKey("Çocuk kitaplığı",Icons.Rounded.AutoStories,Modifier.width(145.dp).height(72.dp)){tab=7}}
                        }
                    }
                }
            }
        }
        val reader:@Composable ()->Unit={
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)){
                if(book==null)BookPanel(Modifier.fillMaxWidth().height(readerHeight)){Text("Kütüphanen hazırlanıyor…",color=BookInk)}
                else if(audio&&loadedId!=book.id)BookPanel(Modifier.fillMaxWidth().height(readerHeight)){Text("Sesli kitap hazırlanıyor…",color=BookInk)}
                else if(audio){BookPanel(Modifier.fillMaxWidth().heightIn(min=readerHeight)){BookCover(book,Modifier.align(Alignment.CenterHorizontally).width(124.dp).height(180.dp));Text(book.title,color=BookGold,fontFamily=FontFamily.Serif,fontSize=22.sp);HayBookAudio(book,audioMs,foreground,audioToggle,audioSeek,onSeekHandled={audioSeek=-1}){if(chosen==book.id&&loadedId==book.id)audioMs=it}}}
                else{
                    Box(Modifier.fillMaxWidth().height(readerHeight).shadow(13.dp,RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF714420),Color(0xFF21110B),Color(0xFFB28248)))).border(2.dp,BookGold.copy(.8f),RoundedCornerShape(13.dp)).padding(5.dp)){
                        Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
                            PaperLeaf(book,loaded,page,font,spacing,theme,texture,brightness,serif,if(tracking&&speakPage==page)offset else -1,if(tracking&&speakPage==page)speakEnd else -1,marks.any{it.page==page},Modifier.weight(1f).fillMaxHeight().graphicsLayer{rotationY=if(!spread)flip.value else 0f;cameraDistance=18f*density},false,{lines->visibleLines[page]=lines}){o->stopSpeech();speakPage=page;offset=o;speakEnd=(o+1).coerceAtMost(textPages.getOrNull(page)?.length?:0)}
                            if(spread){PaperLeaf(book,loaded,page+1,font,spacing,theme,texture,brightness,serif,if(tracking&&speakPage==page+1)offset else -1,if(tracking&&speakPage==page+1)speakEnd else -1,marks.any{it.page==page+1},Modifier.weight(1f).fillMaxHeight().graphicsLayer{rotationY=flip.value;cameraDistance=20f*density;transformOrigin=TransformOrigin(0f,.5f)},true,{lines->visibleLines[page+1]=lines}){o->stopSpeech();speakPage=page+1;offset=o;speakEnd=(o+1).coerceAtMost(textPages.getOrNull(page+1)?.length?:0)}}
                        }
                        if(spread)Box(Modifier.align(Alignment.Center).fillMaxHeight().width(12.dp).background(Brush.horizontalGradient(listOf(Color.Transparent,Color.Black.copy(.32f),Color.Transparent))))
                        Canvas(Modifier.align(Alignment.TopCenter).width(18.dp).height(50.dp)){val path=Path().apply{moveTo(0f,0f);lineTo(size.width,0f);lineTo(size.width,size.height);lineTo(size.width/2,size.height*.82f);lineTo(0f,size.height);close()};drawPath(path,Brush.horizontalGradient(listOf(Color(0xFF7D1822),Color(0xFFC54A47),Color(0xFF6D1020))));drawLine(BookGold,Offset(2f,1f),Offset(2f,size.height*.84f),1f)}
                    }
                    if(controls){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){BookKey("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f).focusRequester(readerFocus)){turn(-1,spread)};BookKey("Sayfa "+(if(total>0)page+1 else 0)+" / "+total,Icons.Rounded.MenuBook,Modifier.weight(1f)){pageDraft=(page+1).toString();dialog="Sayfaya Git"};BookKey("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){turn(1,spread)}}
                        if(total>0)LinearProgressIndicator(progress={((page+1f)/total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(3.dp),color=BookGold,trackColor=Color(0xFF483C30))
                    }
                }
                if(controls){BookPanel(Modifier.fillMaxWidth()){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
                        BookKey(if(speaking)"Duraklat" else "Sesli Okuma",if(speaking)Icons.Rounded.Pause else Icons.Rounded.Headphones,Modifier.weight(1.5f).then(if(audio||book==null)Modifier.focusRequester(readerFocus)else Modifier),speaking){toggleRead()}
                        BookKey("Ses",Icons.Rounded.RecordVoiceOver,Modifier.weight(1f)){dialog="Ses"}
                        BookKey(if(bookVoice.enabled)"Mikrofonu kapat" else "Sesli komut",Icons.Rounded.Mic,Modifier.weight(1f)){listenBook()}
                        BookKey("%.1f".format(speed)+"×",Icons.Rounded.Speed,Modifier.weight(1f)){stopSpeech();speed=if(speed>=1.8f).6f else (speed+.2f).coerceAtMost(1.8f)}
                        BookKey("Satır takibi",Icons.Rounded.CenterFocusStrong,Modifier.weight(1.2f),tracking){tracking=!tracking}
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        BookKey("Aa −",Icons.Rounded.Remove,Modifier.weight(1f)){font=(font-1).coerceAtLeast(12)}
                        BookKey("Aa +",Icons.Rounded.Add,Modifier.weight(1f)){font=(font+1).coerceAtMost(32)}
                        BookKey("Tema",Icons.Rounded.Palette,Modifier.weight(1f)){theme=(theme+1)%4}
                        BookKey("Satır",Icons.Rounded.FormatLineSpacing,Modifier.weight(1f)){spacing=if(spacing>=12)2 else spacing+2}
                        BookKey(if(spread)"Çift" else "Tek",Icons.Rounded.MenuBook,Modifier.weight(1f)){doublePage=!doublePage}
                        BookKey("Ayar",Icons.Rounded.Settings,Modifier.weight(1f)){dialog="Ayarlar"}
                        if(!audio)BookKey(if(book?.origin?.startsWith("Tanzil Quran Text")==true)"Türkçe meal" else "Türkçesi / Çevir",Icons.Rounded.Translate,Modifier.weight(1.4f)){openTurkishVersion()}
                        if(book?.format in setOf("pdf","cbz"))BookKey("Metni çıkar",Icons.Rounded.TextFields,Modifier.weight(1.3f)){dialog="Metni çıkar"}
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                        BookKey("Yer İşaretleri ("+marks.size+")",Icons.Rounded.Bookmark,Modifier.weight(1.2f)){dialog="Yer İşaretleri"}
                        BookKey("İşaretle",Icons.Rounded.BookmarkAdd,Modifier.weight(1f)){mark()}
                        BookKey("Notlar ("+notes.size+")",Icons.Rounded.EditNote,Modifier.weight(1.1f)){dialog="Notlar"}
                        BookKey("Favori",Icons.Rounded.Favorite,Modifier.weight(.9f),chosen in favorites){toggleFavorite()}
                        BookKey("Tam ekran",Icons.Rounded.Fullscreen,Modifier.weight(1f)){controls=false;showLibrary=false}
                    }
                }}else BookKey("Okuma menüsü",Icons.Rounded.FullscreenExit,Modifier.fillMaxWidth().focusRequester(readerFocus)){controls=true}
            }
        }
        Column(Modifier.fillMaxSize().padding(if(showLibrary&&controls)0.dp else 6.dp),verticalArrangement=Arrangement.spacedBy(if(showLibrary&&controls)0.dp else 4.dp)){
            if(busy){if(operationProgress>=0f)LinearProgressIndicator(progress={operationProgress.coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=BookGold)else LinearProgressIndicator(Modifier.fillMaxWidth(),color=BookGold);if(operationLabel.isNotBlank())Text(operationLabel,color=BookGold,fontSize=11.sp)}
            if(error.isNotBlank())Text(error,color=Color(0xFFFFBBA5),fontSize=12.sp)
            if(showLibrary&&controls){
                Row(Modifier.fillMaxWidth().height(40.dp).background(hayalSurfaceBrush(LocalTheme.current)).padding(horizontal=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    BookKey("",if(drawerOpen)Icons.Rounded.Close else Icons.Rounded.Menu,Modifier.width(39.dp).focusRequester(menuToggle)){drawerOpen=!drawerOpen}
                    Icon(Icons.Rounded.MenuBook,null,tint=homeFocus(LocalTheme.current),modifier=Modifier.size(28.dp))
                    Text("HayBook",color=homeInk(LocalTheme.current),fontFamily=FontFamily.Serif,fontSize=if(wide)27.sp else 20.sp,fontWeight=FontWeight.Bold)
                    if(wide){Box(Modifier.width(1.dp).height(23.dp).background(BookGold.copy(.65f)));Text("Dijital Kütüphane",color=homeMuted(LocalTheme.current),fontFamily=FontFamily.Serif,fontSize=14.sp);Spacer(Modifier.width(14.dp))}
                    BookKey(if(query.isBlank())"Kitap veya yazar ara" else query,Icons.Rounded.Search,Modifier.weight(1f)){tab=0;drawerOpen=false;dialog="Kitap ara"}
                    BookKey(if(wide)"Filtrele" else "",Icons.Rounded.FilterList,Modifier.width(if(wide)106.dp else 38.dp)){tab=0;drawerOpen=false;dialog="Kitap filtreleri"}
                }
                Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    if(drawerOpen)Column(Modifier.width(if(wide)210.dp else 156.dp).fillMaxHeight().verticalScroll(rememberHayalScrollState("haybook_drawer"))){menu()}
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberHayalScrollState("haybook_shelf_$tab"))){shelf()}
                }
            }
            else{Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberHayalScrollState("haybook_reader_${book?.id ?: "none"}"))){if(controls)BookKey("Kütüphanem",Icons.Rounded.ArrowBack,Modifier.fillMaxWidth()){savePosition();stopSpeech();showLibrary=true};reader()}}
        }
        if(bookVoice.enabled)Column(Modifier.align(Alignment.TopEnd).width(145.dp).padding(5.dp),horizontalAlignment=Alignment.End){
            BookKey("Mikrofon açık",Icons.Rounded.Mic,Modifier.fillMaxWidth(),true){listenBook()}
            Text(bookVoice.status,color=Color(0xFFBDEDD7),fontSize=10.sp,maxLines=2,modifier=Modifier.background(Color(0xDD15252B)).padding(3.dp))
        }

    }
    if(dialog.isNotBlank()){
        HayalDialogFocusGuard("haybook_dialog_$dialog")
        AlertDialog(onDismissRequest={if(previewing)stopSpeech();dialog="";textFocus=false},containerColor=Color(0xFF24201B),title={Text(dialog,color=BookGold,fontWeight=FontWeight.Bold)},text={
        Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            when(dialog){
                "Cihazlar arası aktarım"->{Text("Kitabı, okuma konumunu, yer işaretlerini ve notlarını tek .haybook dosyasına kaydet. USB, yerel paylaşım veya kendi bulut depolamana aktar; telefondaki HayBook uygulamasında içe aktar. Otomatik senkronizasyon değildir.",color=BookInk,fontSize=13.sp);BookKey("Aktarım dosyasını kaydet",Icons.Rounded.Save,Modifier.fillMaxWidth()){if(book!=null&&!busy){stopSpeech();savePosition();transferId=book.id;dialog="";transferExport.launch("kitap-"+book.id.take(12)+".haybook")}};BookKey("HayBook aktarımını aç",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth()){dialog="";transferImport.launch(arrayOf("*/*"))};Text("Yalnızca kişisel kullanım ve aktarma hakkın olan kitapları taşı. Dosya notlarını da içerir.",color=BookMuted,fontSize=11.sp)}
                "Kitap ekle"->{Text("Birden fazla dosya seçebilir, doğrudan HTTPS kitap bağlantısı yapıştırabilir veya telefondan HayBook aktarımı açabilirsin.",color=BookInk,fontSize=12.sp);BookKey("Dosya / çoklu seçim",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth()){dialog="";importFile()};HayalGatedTextField(importAddress,{importAddress=it.take(2048)},label={Text("Doğrudan kitap dosyası HTTPS adresi")},modifier=Modifier.fillMaxWidth());BookKey("Bağlantıdan indir",Icons.Rounded.Download,Modifier.fillMaxWidth()){importLink()};BookKey("HayBook aktarımı aç",Icons.Rounded.PhoneAndroid,Modifier.fillMaxWidth()){dialog="";transferImport.launch(arrayOf("*/*"))}}
                "Metni çıkar"->{Text("PDF içindeki yazılar doğrudan çıkarılır; taranmış ve görsel sayfalarda Latin alfabesi OCR kullanılır. İşlem cihazda yapılır. Orijinal dosya korunur, okunamayan sayfalar işaretlenir. OCR her yazı dilini desteklemez ve hata yapabilir.",color=BookInk,fontSize=12.sp);BookKey("Okunabilir kitap oluştur",Icons.Rounded.TextFields,Modifier.fillMaxWidth()){extractReadableBook()}}
                "Türkçeye çevir"->{
                    Text("Hazır Türkçe baskı bulunamazsa seçtiğin sayfalar cihazda çevrilir. Orijinal dosya korunur. Taranmış PDF için önce Metni çıkar.",color=BookInk,fontSize=12.sp)
                    Text("Kaynak dil: "+Locale.forLanguageTag(translationSource.ifBlank{language}).getDisplayLanguage(Locale("tr","TR"))+" • "+textPages.size+" metin sayfası",color=BookGold,fontSize=12.sp)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        BookKey("Bu sayfa",Icons.Rounded.MenuBook,Modifier.weight(1f)){translateBook(speakPage,speakPage)}
                        BookKey("Sonraki 5 sayfa",Icons.Rounded.MenuBook,Modifier.weight(1f)){translateBook(speakPage,(speakPage+4).coerceAtMost((textPages.size-1).coerceAtLeast(0)))}
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        HayalGatedTextField(translateFirst,{translateFirst=it.filter(Char::isDigit).take(6)},label={Text("İlk sayfa")},modifier=Modifier.weight(1f),singleLine=true)
                        HayalGatedTextField(translateLast,{translateLast=it.filter(Char::isDigit).take(6)},label={Text("Son sayfa")},modifier=Modifier.weight(1f),singleLine=true)
                    }
                    BookKey("Sayfa aralığını Türkçeye çevir",Icons.Rounded.Translate,Modifier.fillMaxWidth()){
                        val first=translateFirst.toIntOrNull();val last=translateLast.toIntOrNull()
                        if(first==null||last==null||first<1||last<first||last>textPages.size)error="1 ile "+textPages.size+" arasında geçerli sayfa aralığı seç." else translateBook(first-1,last-1)
                    }
                    BookKey("Kitabın tamamını Türkçeye çevir",Icons.Rounded.Translate,Modifier.fillMaxWidth()){translateBook()}
                    BookKey("Kaynak dili seç",Icons.Rounded.Language,Modifier.fillMaxWidth()){dialog="Çeviri dili"}
                    BookKey("Dil paketleri",Icons.Rounded.Download,Modifier.fillMaxWidth()){dialog="Dil paketleri"}
                }
                "Dil paketleri"->{
                    Text("Çeviri paketleri yaklaşık 30 MB/dil. Wi-Fi üzerinden cihaz içine indirilir, siteye yönlendirme yapılmaz. Tüm diller 1 GB üzerinde yer kaplayabilir.",color=BookInk,fontSize=12.sp)
                    BookKey("Türkçe ve yaygın dilleri indir",Icons.Rounded.Download,Modifier.fillMaxWidth()){prepareTranslationModels(false)}
                    BookKey("Desteklenen tüm dilleri indir",Icons.Rounded.Download,Modifier.fillMaxWidth()){prepareTranslationModels(true)}
                }
                "Çeviri dili"->{com.google.mlkit.nl.translate.TranslateLanguage.getAllLanguages().filter{it!="tr"}.sortedBy{Locale.forLanguageTag(it).getDisplayLanguage(Locale("tr","TR"))}.forEach{code->BookKey(Locale.forLanguageTag(code).getDisplayLanguage(Locale("tr","TR")),Icons.Rounded.Language,Modifier.fillMaxWidth(),translationSource==code){translationSource=code;dialog="Türkçeye çevir"}}}
                "Kitap ara"->{HayalGatedTextField(query,{query=it.take(100)},singleLine=true,label={Text("Kitap veya yazar")},modifier=Modifier.fillMaxWidth());BookKey("Ara",Icons.Rounded.Search,Modifier.fillMaxWidth()){dialog=""};BookKey("Aramayı temizle",Icons.Rounded.Close,Modifier.fillMaxWidth()){query="";dialog=""}}
                "Kitap filtreleri"->{Text("Yaş grubu",color=BookGold);(listOf("Tümü")+hayBookAges).forEach{v->BookKey(v,Icons.Rounded.Person,Modifier.fillMaxWidth(),ageFilter==v){ageFilter=v}};Text("Dil",color=BookGold);(listOf("Tümü")+hayBookLanguages).forEach{v->BookKey(v,Icons.Rounded.Language,Modifier.fillMaxWidth(),languageFilter==v){languageFilter=v}};Text("Tür",color=BookGold);(listOf("Tümü")+hayBookGenres+catalog.map{it.category}+"Hikâye").distinct().forEach{v->BookKey(v,Icons.Rounded.MenuBook,Modifier.fillMaxWidth(),genreFilter==v){genreFilter=v}}}
                "Kitap bilgileri"->{if(book!=null){val t=remember(tagRefresh,book.id){HayBookLibrary.tags(ctx,book.id)};Text("Yaş grubu",color=BookGold);hayBookAges.forEach{v->BookKey(v,Icons.Rounded.Person,Modifier.fillMaxWidth(),t.age==v){HayBookLibrary.tags(ctx,book.id,t.copy(age=v));tagRefresh++}};Text("Dil",color=BookGold);hayBookLanguages.forEach{v->BookKey(v,Icons.Rounded.Language,Modifier.fillMaxWidth(),t.language==v){HayBookLibrary.tags(ctx,book.id,t.copy(language=v));tagRefresh++}};Text("Tür",color=BookGold);hayBookGenres.forEach{v->BookKey(v,Icons.Rounded.MenuBook,Modifier.fillMaxWidth(),t.genre==v){HayBookLibrary.tags(ctx,book.id,t.copy(genre=v));tagRefresh++}}}}
                "Sayfaya Git"->{Text("1 – "+total+" arası sayfa numarası",color=BookMuted);HayalGatedTextField(pageDraft,{pageDraft=it.filter(Char::isDigit).take(7)},singleLine=true,label={Text("Sayfa numarası")},modifier=Modifier.fillMaxWidth(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number));BookKey("Sayfayı aç",Icons.Rounded.ArrowForward,Modifier.fillMaxWidth()){val n=pageDraft.toIntOrNull();if(n!=null&&n in 1..total){jump(n-1);dialog=""}}}
                "Yer İşaretleri"->{if(marks.isEmpty())Text("Henüz işaret yok.",color=BookMuted);marks.forEach{m->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey(if(audio)(m.audio/1000).toString()+" sn" else "Sayfa "+(m.page+1)+" • "+m.offset,Icons.Rounded.Bookmark,Modifier.weight(1f)){if(audio)audioSeek=m.audio else jump(m.page,m.offset);dialog=""};BookKey("Sil",Icons.Rounded.Delete,Modifier.width(65.dp)){marks=marks-m;HayBookLibrary.marks(ctx,chosen,marks)}}};BookKey("Burayı işaretle",Icons.Rounded.BookmarkAdd,Modifier.fillMaxWidth()){mark()};Text("Okuma konumu • karakter "+offset,color=BookMuted,fontSize=11.sp);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Önceki cümle",Icons.Rounded.SkipPrevious,Modifier.weight(1f)){moveReadingOffset(-1)};BookKey("Sonraki cümle",Icons.Rounded.SkipNext,Modifier.weight(1f)){moveReadingOffset(1)}}}
                "Notlar"->{HayalGatedTextField(draft,{draft=it.take(2000)},modifier=Modifier.fillMaxWidth(),label={Text("Okuma notu")});BookKey("Notu kaydet",Icons.Rounded.Save,Modifier.fillMaxWidth()){if(draft.isNotBlank()&&book!=null){notes=notes+HayBookNote(speakPage,offset,draft.trim());HayBookLibrary.notes(ctx,chosen,notes);draft=""}};notes.forEach{n->Text("Sayfa "+(n.page+1)+" • "+n.text,color=BookInk,fontSize=12.sp);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Sayfaya git",Icons.Rounded.ArrowForward,Modifier.weight(1f)){jump(n.page,n.offset);dialog=""};BookKey("Sil",Icons.Rounded.Delete,Modifier.weight(1f)){notes=notes-n;HayBookLibrary.notes(ctx,chosen,notes)}}}}
                "Ses"->{
                    Text("HayBook • Ses Stüdyosu",color=BookGold,fontSize=17.sp,fontWeight=FontWeight.Bold)
                    Text(speech.status,color=BookMuted)
                    Text("Ses motoru",color=BookGold,fontSize=13.sp)
                    BookKey("Android varsayılan motor",Icons.Rounded.Settings,Modifier.fillMaxWidth(),enginePackage.isBlank()){stopSpeech();enginePackage="";voice=""}
                    speech.engines().forEach{v->BookKey(v.label,Icons.Rounded.RecordVoiceOver,Modifier.fillMaxWidth(),enginePackage==v.name){stopSpeech();enginePackage=v.name;voice=""}}
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Türkçe",Icons.Rounded.Language,Modifier.weight(1f),language=="tr-TR"){stopSpeech();languageOverride="tr-TR";voice=""};BookKey("İngilizce",Icons.Rounded.Language,Modifier.weight(1f),language=="en-US"){stopSpeech();languageOverride="en-US";voice=""}}
                    BookKey(if(allowNetwork)"Çevrimiçi seslere izin verildi" else "Yalnızca çevrimdışı sesler",Icons.Rounded.Public,Modifier.fillMaxWidth(),allowNetwork){stopSpeech();allowNetwork=!allowNetwork;voice=""}
                    if(allowNetwork)Text("Çevrimiçi ses seçildiğinde kitap metni ses sağlayıcısına gönderilebilir.",color=BookMuted,fontSize=11.sp)
                    BookKey("En kaliteli uygun sesi otomatik seç",Icons.Rounded.AutoAwesome,Modifier.fillMaxWidth(),voice.isBlank()){stopSpeech();voice=""}
                    speech.voices(language,allowNetwork).take(35).forEachIndexed{i,v->
                        val quality=when{v.quality>=400->"Çok yüksek";v.quality>=300->"Yüksek";else->"Standart"}
                        BookKey("Ses "+(i+1)+" • "+quality+" • "+(if(v.isNetworkConnectionRequired)"Çevrimiçi" else "Çevrimdışı")+"\n"+v.name,Icons.Rounded.RecordVoiceOver,Modifier.fillMaxWidth(),voice==v.name){stopSpeech();voice=v.name}
                    }
                    Text("Anlatım profili • "+narration.label,color=BookGold,fontSize=12.sp)
                    BookKey("Kitap türüne göre otomatik anlatım",Icons.Rounded.AutoAwesome,Modifier.fillMaxWidth(),narrationMode<0){stopSpeech();narrationMode=-1}
                    bookNarrations.forEachIndexed{i,n->BookKey(n.label,Icons.Rounded.RecordVoiceOver,Modifier.fillMaxWidth(),narrationMode==i){stopSpeech();narrationMode=i}}
                    BookKey("Cümleye göre hız ve ton",Icons.Rounded.Tune,Modifier.fillMaxWidth(),expressive){stopSpeech();expressive=!expressive}
                    Text("Anlatım profilleri ses motorunun hız ve tonunu ayarlar; ayrı bir çocuk sesi veya gerçek duygu modeli değildir.",color=BookMuted,fontSize=11.sp)
                    listOf(Triple("Doğal anlatım",1f,1f),Triple("Sakin anlatım",.86f,.9f),Triple("Canlı anlatım",1.08f,1.08f),Triple("Derin anlatım",.90f,.78f)).forEach{v->BookKey(v.first,Icons.Rounded.Tune,Modifier.fillMaxWidth(),speed==v.second&&pitch==v.third){stopSpeech();narrationMode=bookNarrations.lastIndex;speed=v.second;pitch=v.third}}
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Ton −",Icons.Rounded.Remove,Modifier.weight(1f)){stopSpeech();pitch=(pitch-.1f).coerceAtLeast(.65f)};BookKey("Ton +",Icons.Rounded.Add,Modifier.weight(1f)){stopSpeech();pitch=(pitch+.1f).coerceAtMost(1.4f)}}
                    Text("Ton: "+"%.2f".format(pitch)+" • Hız: "+"%.2f".format(speed),color=BookMuted,fontSize=11.sp)
                    BookKey(if(previewing)"Örnek sesi durdur" else "Örnek sesi dinle",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){if(previewing)stopSpeech()else{stopSpeech();previewing=true;val example=if(language.startsWith("en"))"Welcome to HayBook. Enjoy your reading journey." else narration.sample;if(!speech.speak(example,0,(speed*narration.rate).coerceIn(.6f,1.8f),language,voice,(pitch*narration.tone).coerceIn(.65f,1.4f),allowNetwork)){previewing=false;error=speech.status}}}
                    BookKey("Çeviri dil paketlerini indir",Icons.Rounded.Download,Modifier.fillMaxWidth()){dialog="Dil paketleri"}
                    BookKey("Cihaz ses verilerini yükle",Icons.Rounded.Download,Modifier.fillMaxWidth()){runCatching{ctx.startActivity(android.content.Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply{if(enginePackage.isNotBlank())setPackage(enginePackage)})}.onFailure{error="Bu ses motoru kurulum ekranı sunmuyor."}}
                    BookKey("Türkçe DFKI • indir ve kur",Icons.Rounded.Download,Modifier.fillMaxWidth()){downloadTurkishVoice()}
                    Text("Çevrimdışı Türkçe DFKI motoru resmî Sherpa paketinden doğrudan indirilir. Android kurulum onayı gerekir. Kurulum sonrasında Ses motoru listesinden seçilebilir.",color=BookMuted,fontSize=11.sp)
                    BookKey("Sistem ses ayarları",Icons.Rounded.Settings,Modifier.fillMaxWidth()){runCatching{ctx.startActivity(android.content.Intent("com.android.settings.TTS_SETTINGS"))}.onFailure{error="Bu cihazda ses ayarları ekranı bulunamadı."}}
                    BookKey(if(autoRead)"Sonraki sayfaya otomatik geç" else "Otomatik geçiş kapalı",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth(),autoRead){autoRead=!autoRead}
                }
                else->{Text("Kâğıt teması",color=BookGold);listOf("Eski kâğıt","Beyaz","Gece","Mavi gece").forEachIndexed{i,n->BookKey(n,Icons.Rounded.Palette,Modifier.fillMaxWidth(),theme==i){theme=i}};BookKey(if(serif)"Kitap yazı tipi" else "Modern yazı tipi",Icons.Rounded.TextFields,Modifier.fillMaxWidth()){serif=!serif};BookKey("Sayfa dokusu • "+(texture+1),Icons.Rounded.Layers,Modifier.fillMaxWidth()){texture=(texture+1)%3};BookKey("Parlaklık • "+(brightness*100).toInt()+"%",Icons.Rounded.Brightness6,Modifier.fillMaxWidth()){brightness=if(brightness<=.4f)1f else (brightness-.1f).coerceAtLeast(.4f)};BookKey(if(pageSound)"Sayfa çevirme sesi açık" else "Sayfa çevirme sesi kapalı",Icons.Rounded.VolumeUp,Modifier.fillMaxWidth(),pageSound){pageSound=!pageSound};BookKey(if(animate)"Yaprak animasyonu açık" else "Yaprak animasyonu kapalı",Icons.Rounded.AutoAwesome,Modifier.fillMaxWidth(),animate){animate=!animate};Text("Tam ekran: ↑ / ↓ satır takibi • ← / → sayfa değiştir • OK okuma menüsü • Geri menü/kütüphane",color=BookMuted,fontSize=11.sp);BookKey("Kumanda: L1/R1 veya sayfa tuşları",Icons.Rounded.SettingsRemote,Modifier.fillMaxWidth()){dialog=""}}
            }
        }
    },confirmButton={TextButton(onClick={if(previewing)stopSpeech();dialog="";textFocus=false}){Text("Kapat",color=BookGold)}})
    }
    }
}
@Composable private fun PaperLeaf(book:HayBookRecord,content:HayBookContent?,index:Int,font:Int,spacing:Int,theme:Int,texture:Int,brightness:Float,serif:Boolean,start:Int,end:Int,marked:Boolean,modifier:Modifier,right:Boolean,onLines:(List<Int>)->Unit,onMarkOffset:(Int)->Unit){
    val base=listOf(Color(0xFFF4E3C5),Color(0xFFFAF8F1),Color(0xFF282525),Color(0xFF172332))[theme]
    val shade=listOf(Color(0xFFD8BA88),Color(0xFFD9D3C8),Color(0xFF1B1919),Color(0xFF101923))[theme]
    val ink=if(theme<2)Color(0xFF332416)else Color(0xFFE9E1D3)
    val text=content?.pages?.getOrNull(index)
    var bitmap by remember(book.id,index){mutableStateOf<android.graphics.Bitmap?>(null)}
    var imageError by remember(book.id,index){mutableStateOf(false)}
    LaunchedEffect(book.id,index,content){if(content!=null&&text==null&&index in 0 until content.count){try{bitmap=withContext(Dispatchers.IO){HayBookLibrary.image(book,content,index)}}catch(c:CancellationException){throw c}catch(e:Exception){imageError=true}}}
    Box(modifier.clip(RoundedCornerShape(if(right)3.dp else 8.dp)).background(Brush.horizontalGradient(if(right)listOf(shade,base,base,shade.copy(.7f))else listOf(shade.copy(.7f),base,base,shade)))){
        Canvas(Modifier.fillMaxSize()){
            if(texture!=2){repeat(if(texture==0)160 else 300){i->val x=size.width*((i*.618034f)%1f);val y=size.height*((i*.414214f)%1f);drawCircle(shade.copy(.22f),if(i%5==0)1.5f else .6f,Offset(x,y))}}
            repeat(5){i->val x=if(right)size.width-i*1.5f else i*1.5f;drawLine(shade.copy(.7f),Offset(x,0f),Offset(x,size.height),.7f)}
            val fold=Path().apply{moveTo(size.width,size.height);lineTo(size.width-size.minDimension*.12f,size.height);quadraticBezierTo(size.width-4f,size.height-8f,size.width,size.height-size.minDimension*.12f);close()};if(right)drawPath(fold,Brush.linearGradient(listOf(shade,base,shade)))
        }
        Column(Modifier.fillMaxSize().padding(horizontal=12.dp,vertical=9.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            Text(book.title,color=ink.copy(.82f),fontFamily=FontFamily.Serif,fontSize=10.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth(),maxLines=1,overflow=TextOverflow.Ellipsis)
            HorizontalDivider(color=shade.copy(.8f))
            if(text!=null){
                val annotated=buildAnnotatedString{append(text);if(start>=0&&end>start&&start<text.length)addStyle(SpanStyle(background=Color(0xFFF2C65A),color=Color(0xFF2D200F)),start,end.coerceAtMost(text.length))}
                val scroll=key(book.id,index){rememberScrollState()}
                val markOffset by rememberUpdatedState(onMarkOffset)
                var layout by remember(book.id,index){mutableStateOf<TextLayoutResult?>(null)}
                LaunchedEffect(start,layout){if(start>=0&&text.isNotEmpty()){layout?.let{val y=it.getCursorRect(start.coerceIn(0,text.length)).top.toInt();if(y<scroll.value||y+it.getCursorRect(start.coerceIn(0,text.length)).height>scroll.value+scroll.viewportSize)scroll.scrollTo((y-scroll.viewportSize/3).coerceIn(0,scroll.maxValue))}}}
                Text(annotated,color=ink,style=TextStyle(textDirection=if(book.origin.startsWith("Tanzil Quran Text"))androidx.compose.ui.text.style.TextDirection.ContentOrRtl else androidx.compose.ui.text.style.TextDirection.Content),fontFamily=if(serif)FontFamily.Serif else FontFamily.SansSerif,fontSize=font.sp,lineHeight=(font+spacing).sp,modifier=Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).pointerInput(text){detectTapGestures{pos->layout?.let{markOffset(it.getOffsetForPosition(pos).coerceIn(0,text.length))}}},onTextLayout={layout=it;onLines((0 until it.lineCount).map{line->it.getLineStart(line)})})
            }else if(bitmap!=null)Image(bitmap!!.asImageBitmap(),"Kitap sayfası",Modifier.weight(1f).fillMaxWidth(),contentScale=ContentScale.Fit)
            else Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Text(if(imageError)"Sayfa açılamadı" else if(content!=null&&index>=content.count)"" else "Sayfa yükleniyor…",color=ink,fontSize=12.sp)}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(marked)"◆ İşaretli" else "",color=ink,fontSize=9.sp);Text(if(index<(content?.count?:0))(index+1).toString()else "",color=ink,fontSize=10.sp)}
        }
        if(brightness<1f)Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=(1f-brightness)*.55f)))
    }
}
@Composable private fun HayBookAudio(book:HayBookRecord,resume:Long,foreground:Boolean,toggle:Int,seek:Long,onSeekHandled:()->Unit,onPosition:(Long)->Unit){
    val ctx=LocalContext.current
    val player=remember(book.id){ExoPlayer.Builder(ctx).build().apply{setMediaItem(MediaItem.fromUri(Uri.fromFile(File(book.file))));prepare();seekTo(resume)}}
    var playing by remember{mutableStateOf(false)}
    var pos by remember{mutableLongStateOf(resume)}
    var duration by remember{mutableLongStateOf(0)}
    var lastToggle by remember{mutableIntStateOf(toggle)}
    val updatePosition by rememberUpdatedState(onPosition)
    var audioError by remember(book.id){mutableStateOf("")}
    DisposableEffect(player){
        val listener=object:androidx.media3.common.Player.Listener{
            override fun onPlayerError(error:androidx.media3.common.PlaybackException){audioError=error.errorCodeName;playing=false;HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_AUDIO)}
            override fun onPlaybackStateChanged(state:Int){if(state==androidx.media3.common.Player.STATE_ENDED){playing=false;HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_AUDIO)}}
        }
        player.addListener(listener)
        onDispose{
            HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_AUDIO)
            player.removeListener(listener)
            updatePosition(player.currentPosition.coerceAtLeast(0))
            player.release()
        }
    }
    LaunchedEffect(foreground,playing){
        if(foreground&&playing){
            HayalAudioFocusCoordinator.request(
                context=ctx,
                owner=HayalAudioFocusCoordinator.Owner.HAYBOOK_AUDIO,
                onPause={playing=false},
                onDuck={vol->player.volume=vol.coerceIn(0f,1f)}
            )
            player.playWhenReady=true
        }else{
            player.playWhenReady=false
            HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYBOOK_AUDIO)
        }
    }
    LaunchedEffect(toggle){if(toggle!=lastToggle){lastToggle=toggle;playing=if(toggle<0)false else !playing}}
    LaunchedEffect(seek){if(seek>=0){player.seekTo(if(duration>0)seek.coerceAtMost(duration)else seek);onSeekHandled()}}
    LaunchedEffect(player){while(true){pos=player.currentPosition.coerceAtLeast(0);duration=player.duration.coerceAtLeast(0);updatePosition(pos);delay(1000)}}
    Text((pos/1000).toString()+" / "+(duration/1000)+" sn",color=BookInk)
    if(audioError.isNotBlank()){Text("Sesli kitap oynatılamadı: "+audioError,color=BookMuted,fontSize=11.sp);BookKey("Tekrar dene",Icons.Rounded.Refresh,Modifier.fillMaxWidth()){audioError="";player.prepare();playing=true}}
    if(duration>0)LinearProgressIndicator(progress={(pos.toFloat()/duration).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=BookGold)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){BookKey("−15 sn",Icons.Rounded.SkipPrevious,Modifier.weight(1f)){player.seekTo((pos-15000).coerceAtLeast(0))};BookKey(if(playing)"Duraklat" else "Oynat",if(playing)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,Modifier.weight(1f)){playing=!playing};BookKey("+15 sn",Icons.Rounded.SkipNext,Modifier.weight(1f)){player.seekTo((pos+15000).coerceAtMost(duration.coerceAtLeast(pos)))}}
}
