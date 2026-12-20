package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.KeyEvent as NativeKey
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.*

private val RG=Color(0xFFE7C58E)
private val RI=Color(0xFFE7EEF7)
private val RM=Color(0xFFACBFD2)
private val RS=RoundedCornerShape(13.dp)
private val realTabs=listOf("Dünya","Ülkeler","Fotoğraflar","Videolar","Canlı kameralar","Uydu","360° geziler")
private val historyTopics=listOf("Göbeklitepe" to "Göbekli Tepe","Mısır" to "Ancient Egypt pyramids","Roma" to "Ancient Rome ruins","Selçuklu" to "Seljuk architecture","Osmanlı" to "Ottoman architecture Istanbul","Cumhuriyet" to "Turkey Republic historical photographs","Uzay tarihi" to "Apollo 11")
private val natureTopics=listOf("Dağlar" to "mountain landscape","Deniz" to "ocean waves coast","Orman" to "forest nature","Şelale" to "waterfall","Kuzey ışıkları" to "aurora borealis","Kar" to "snow mountain landscape","Gün batımı" to "sunset landscape","Hayvanlar" to "wildlife animals","Şehirler" to "city skyline","Şömine" to "fireplace fire","Akvaryum" to "aquarium fish")
private val panoramas=listOf("İtalya • Müze" to "File:Cmglee Wikimania2016 Esino Lario museum interior photosphere.jpg","Almanya • Katedral" to "File:Rheingauer Dom, Geisenheim, 360 Panorama (Equirectangular projection).jpg","Şili • ALMA" to "File:ALMA 360 degree panorama (pano360-alma).jpg","ABD • Sahil" to "File:San Diego Panorama DSC 2002-DSC 2007.jpg","Hindistan • Bilim müzesi" to "File:Exhibition Light Matters - Reception Area - 360x180 Degree Equirectangular View - BITM - Kolkata 2016-01-02 8729-8739 Compress.JPG")
private data class Country(val name:String,val english:String,val iso:String,val rings:List<List<Pair<Float,Float>>>)
private data class Asset(val title:String,val image:String,val url:String,val page:String,val artist:String,val license:String,val date:String,val video:Boolean=false)
private data class CameraSource(val title:String,val region:String,val source:String,val page:String,val image:String="")
private val cameras=listOf(
    CameraSource("İstanbul turistik kameraları","Türkiye","İBB","https://istanbuluseyret.ibb.istanbul/en/touristic-cameras"),
    CameraSource("Kīlauea • batı krateri","Hawaii, ABD","USGS","https://www.usgs.gov/media/webcams/v1cam-kilauea-volcano-hawaii-west-halemaumau-crater","https://volcanoes.usgs.gov/observatories/hvo/cams/V1cam/images/M.jpg"),
    CameraSource("Kīlauea • doğu krateri","Hawaii, ABD","USGS","https://www.usgs.gov/media/webcams/v2cam-kilauea-volcano-hawaii-east-halemaumau-crater","https://volcanoes.usgs.gov/cams/V2cam/images/M.jpg"),
    CameraSource("Old Faithful gayzeri","Yellowstone, ABD","NPS","https://www.nps.gov/media/webcam/view.htm?id=AF555E5C-BE40-FE91-52E98E0EDD833B68"),
    CameraSource("Büyük Kanyon","Arizona, ABD","NPS","https://www.nps.gov/grca/learn/photosmultimedia/webcams.htm"),
    CameraSource("Jungfrau ve Alpler","İsviçre","Jungfrau","https://www.jungfrau.ch/en-gb/live/webcams/"),
    CameraSource("Sunderland sahili","Birleşik Krallık","Sunderland Belediyesi","https://www.sunderland.gov.uk/article/15639/Seafront-webcam?ccp=true"),
    CameraSource("Torquay Limanı","Birleşik Krallık","Torbay Belediyesi","https://www.torbay.gov.uk/webcam/"),
    CameraSource("Uzay istasyonu yayınları","Dünya yörüngesi","NASA","https://www.nasa.gov/live/?channel=iss")
)
private const val BLUE_MARBLE="https://thumb.wikimedia.org/wikipedia/commons/thumb/5/51/Blue_Marble_2002.jpg/1280px-Blue_Marble_2002.jpg"
private const val BLUE_MARBLE_SOURCE="https://commons.wikimedia.org/wiki/File:Blue_Marble_2002.jpg"
private fun enc(s:String)=URLEncoder.encode(s,"UTF-8")
private fun https(s:String):Boolean=runCatching{val u=java.net.URI(s);u.scheme=="https" && !u.host.isNullOrBlank() && u.userInfo==null}.getOrDefault(false)
private fun wikiImage(s:String)=https(s)&&Uri.parse(s).host in listOf("upload.wikimedia.org","thumb.wikimedia.org")
private fun plain(s:String)=org.jsoup.Jsoup.parse(s).text().take(300)
private fun readReal(address:String,max:Int=4_000_000):Pair<ByteArray,Long>{
    require(https(address))
    var target=URL(address)
    repeat(5){
        val c=target.openConnection() as HttpURLConnection
        c.connectTimeout=10000;c.readTimeout=15000;c.instanceFollowRedirects=false;c.useCaches=false
        c.setRequestProperty("User-Agent","HayalOS-HayUniverse/2.0 (https://github.com/yataypak/HayalOSLauncher)")
        c.setRequestProperty("Cache-Control","no-cache")
        try{
            val code=c.responseCode
            if(code in 300..399){
                val next=URL(target,c.getHeaderField("Location")?:error("Yönlendirme adresi yok."))
                require(https(next.toString())&&(next.host==target.host || (wikiImage(target.toString())&&wikiImage(next.toString())))){"Güvensiz yönlendirme."}
                target=next
            }else{
                require(code==200){"Sunucu HTTP $code döndürdü."}
                val bytes=c.inputStream.use{input->val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;require(output.size()+n<=max){"İçerik sınırı aşıldı."};output.write(buffer,0,n)};output.toByteArray()}
                return bytes to c.lastModified
            }
        }finally{c.disconnect()}
    }
    error("Çok fazla yönlendirme.")
}
private fun bitmapReal(url:String):Bitmap {
    val bytes=readReal(url,12_000_000).first
    val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
    require(bounds.outWidth>0 && bounds.outHeight>0)
    var sample=1
    while(bounds.outWidth/sample>2048 || bounds.outHeight/sample>2048)sample*=2
    return BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888})?:error("Görsel okunamadı")
}
private fun realCountries(ctx:Context):List<Country>{
    val a=JSONArray(ctx.assets.open("hayuniverse/countries.json").bufferedReader().use{it.readText()})
    val tr=Locale("tr","TR")
    val geometry=(0 until a.length()).map{i->
        val item=a.getJSONObject(i);val iso=item.optString("c");val english=item.optString("n");val r=item.getJSONArray("p")
        val rings=(0 until r.length()).map{j->val points=r.getJSONArray(j);(0 until points.length()).map{k->val point=points.getJSONArray(k);point.getDouble(0).toFloat() to point.getDouble(1).toFloat()}}
        val localized=if(iso.length==2 && iso!="-1")Locale("",iso).getDisplayCountry(tr) else english
        Country(localized,english,if(iso.length!=2 || iso=="-1")english else iso,rings)
    }
    val extra=Locale.getISOCountries().filter{code->geometry.none{it.iso==code}}.map{code->Country(Locale("",code).getDisplayCountry(tr),Locale("",code).getDisplayCountry(Locale.ENGLISH),code,emptyList())}
    return (geometry+extra).sortedBy{it.name.lowercase(tr)}
}
private fun realCommons(query:String,video:Boolean=false,exact:Boolean=false):List<Asset>{
    val selection=if(exact)"titles="+enc(query) else "generator=search&gsrnamespace=6&gsrlimit=15&gsrsearch="+enc(query+if(video)" filetype:video" else " filetype:bitmap")
    val url="https://commons.wikimedia.org/w/api.php?action=query&"+selection+"&prop=imageinfo&iiprop=url%7Cmime%7Csize%7Cextmetadata&iiurlwidth="+(if(exact)2048 else 960)+"&format=json&formatversion=2"
    val rows=JSONObject(String(readReal(url).first,Charsets.UTF_8)).optJSONObject("query")?.optJSONArray("pages")?:return emptyList()
    return (0 until rows.length()).mapNotNull{i->
        val row=rows.optJSONObject(i)?:return@mapNotNull null;val info=row.optJSONArray("imageinfo")?.optJSONObject(0)?:return@mapNotNull null
        val mime=info.optString("mime");val isVideo=mime.startsWith("video/");val source=info.optString("url");val thumb=info.optString("thumburl").ifBlank{if(!isVideo)source else ""}
        val page=info.optString("descriptionurl");val md=info.optJSONObject("extmetadata")
        fun meta(key:String)=plain(md?.optJSONObject(key)?.optString("value").orEmpty())
        val license=meta("LicenseShortName");val width=info.optInt("width");val height=info.optInt("height")
        if(license.isBlank() || !wikiImage(source) || !https(page) || Uri.parse(page).host!="commons.wikimedia.org" || isVideo!=video || (!video&&!mime.startsWith("image/")) || (!video&&!wikiImage(thumb)) || (exact&&(height<=0 || abs(width.toDouble()/height-2.0)>.12)))null
        else Asset(row.optString("title").removePrefix("File:"),thumb,source,page,meta("Artist"),license,meta("DateTimeOriginal").ifBlank{meta("DateTime")},isVideo)
    }
}
private fun realEpic():List<Asset>{
    val rows=JSONArray(String(readReal("https://epic.gsfc.nasa.gov/api/natural").first,Charsets.UTF_8))
    return (0 until rows.length()).mapNotNull{i->val row=rows.optJSONObject(i)?:return@mapNotNull null;val stamp=row.optString("date");val id=row.optString("image")
        if(!stamp.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2} [0-9]{2}:[0-9]{2}:[0-9]{2}")) || !id.matches(Regex("epic_[A-Za-z0-9_]+")))null else {
            val url="https://epic.gsfc.nasa.gov/archive/natural/"+stamp.take(10).replace('-','/')+"/jpg/"+id+".jpg"
            Asset("Dünya • EPIC",url,url,"https://epic.gsfc.nasa.gov/","NASA / DSCOVR","NASA görüntüsü",stamp+" UTC")
        }
    }.sortedByDescending{it.date}
}
@Composable
private fun RButton(label:String,icon:ImageVector,modifier:Modifier=Modifier,selected:Boolean=false,action:()->Unit){
    FocusBox(modifier.heightIn(min=39.dp),RoundedCornerShape(9.dp),selected=selected,bareSurface=true,onClick=action){focused->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(if(selected||focused)listOf(Color(0xFF735D3F),Color(0xFF2F281D))else listOf(Color(0xFF344B63),Color(0xFF152537))))
            .border(if(focused)2.dp else 1.dp,if(focused)Color.White else if(selected)RG else Color(0xFF526A82),RoundedCornerShape(9.dp)).padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)){
            Icon(icon,null,tint=RG,modifier=Modifier.size(17.dp));Text(label,color=RI,fontSize=12.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
    }
}
@Composable
private fun RPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.clip(RS).background(Color(0xD9192C40)).border(1.dp,Color(0x9969829B),RS).padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
private fun openReal(ctx:Context,url:String){if(https(url))runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}}
@Composable
internal fun HayUniverseRealMediaPage(module:Int,onBack:()->Unit,onModule:(Int)->Unit){
    val ctx=LocalContext.current
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var foreground by remember{mutableStateOf(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))}
    DisposableEffect(lifecycle){val observer=androidx.lifecycle.LifecycleEventObserver{_,_->foreground=lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)};lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}}
    var tab by rememberSaveable(module){mutableIntStateOf(if(module==0)0 else if(module==1)2 else 3)}
    var topic by rememberSaveable(module){mutableStateOf(if(module==1)historyTopics.first().second else if(module==2)natureTopics.first().second else "Turkey landscape")}
    var search by rememberSaveable(module){mutableStateOf("")}
    var countrySearch by rememberSaveable{mutableStateOf("")}
    var country by rememberSaveable{mutableStateOf("TR")}
    var selected by rememberSaveable{mutableIntStateOf(0)}
    var camera by rememberSaveable{mutableIntStateOf(0)}
    var panorama by rememberSaveable{mutableIntStateOf(0)}
    var refresh by remember{mutableIntStateOf(0)}
    var full by rememberSaveable{mutableStateOf(false)}
    var help by rememberSaveable{mutableStateOf(false)}
    var play by rememberSaveable{mutableStateOf(true)}
    var slideshow by rememberSaveable{mutableStateOf(false)}
    var webOpen by rememberSaveable{mutableStateOf(false)}
    var customStream by rememberSaveable{mutableStateOf("")}
    var openedStream by rememberSaveable{mutableStateOf("")}
    var customError by remember{mutableStateOf("")}
    var textFocused by remember{mutableStateOf(false)}
    var rows by remember{mutableStateOf<List<Asset>>(emptyList())}
    var status by remember{mutableStateOf("")}
    var countries by remember{mutableStateOf<List<Country>>(emptyList())}
    var mapError by remember{mutableStateOf("")}
    val first=remember{FocusRequester()}
    fun changeTab(next:Int){tab=next;selected=0;webOpen=false;full=false;openedStream="";play=true}
    fun back(){when{help->help=false;full->full=false;webOpen->webOpen=false;openedStream.isNotBlank()->openedStream="";else->onBack()}}
    fun step(delta:Int){when(tab){4->{camera=HayUniverseMath.next(camera,cameras.size,delta);webOpen=false;openedStream=""};6->{panorama=HayUniverseMath.next(panorama,panoramas.size,delta)};2,3,5->selected=HayUniverseMath.next(selected,rows.size,delta);else->changeTab(HayUniverseMath.next(tab,realTabs.size,delta))}}
    BackHandler{back()}
    LaunchedEffect(Unit){try{countries=withContext(Dispatchers.IO){realCountries(ctx)}}catch(c:CancellationException){throw c}catch(e:Exception){mapError="Ülke arşivi okunamadı."}}
    LaunchedEffect(tab,topic,panorama,refresh,foreground){
        if(!foreground || tab !in listOf(2,3,5,6))return@LaunchedEffect
        rows=emptyList();selected=0;status="Gerçek kaynak okunuyor…"
        try{rows=withContext(Dispatchers.IO){when(tab){5->realEpic();6->realCommons(panoramas[panorama].second,exact=true);else->realCommons(topic,tab==3)}};status=if(rows.isEmpty())"Uygun medya bulunamadı. Başka bir konu seç veya yenile." else if(tab==5)"NASA'nın en son yayımladığı fotoğraflar • canlı video değildir" else "${rows.size} arşiv kaydı • canlı yayın değildir"}
        catch(c:CancellationException){throw c}catch(e:Exception){status="Kaynak okunamadı: "+e.message.orEmpty().take(100)}
    }
    LaunchedEffect(slideshow,tab,rows,foreground,play){if(slideshow&&tab==2&&foreground&&play&&rows.size>1){while(true){delay(10000);selected=HayUniverseMath.next(selected,rows.size,1)}}}
    LaunchedEffect(tab,full,help){withFrameNanos{};runCatching{first.requestFocus()}}
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF233B53),Color(0xFF0C1623),Color(0xFF070E18)))).onPreviewKeyEvent{e->
        val code=e.nativeKeyEvent.keyCode
        if(code !in setOf(NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START,NativeKey.KEYCODE_BUTTON_A,NativeKey.KEYCODE_BUTTON_B,NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_BUTTON_Y,NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_MEDIA_STOP,NativeKey.KEYCODE_MEDIA_REWIND,NativeKey.KEYCODE_MEDIA_FAST_FORWARD,NativeKey.KEYCODE_BUTTON_L2,NativeKey.KEYCODE_BUTTON_R2) && (textFocused || code !in NativeKey.KEYCODE_0..NativeKey.KEYCODE_5))false
        else{if(e.type==KeyEventType.KeyDown&&e.nativeKeyEvent.repeatCount==0)when(code){
            NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START->help=!help
            NativeKey.KEYCODE_BUTTON_A->dispatchPhoneRemoteKey(ctx,NativeKey.KEYCODE_DPAD_CENTER)
            NativeKey.KEYCODE_BUTTON_B->back()
            NativeKey.KEYCODE_BUTTON_X,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE->play=!play
            NativeKey.KEYCODE_MEDIA_STOP->play=false
            NativeKey.KEYCODE_BUTTON_Y->full=!full
            NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_MEDIA_FAST_FORWARD->step(1)
            NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_MEDIA_REWIND,NativeKey.KEYCODE_BUTTON_L2->step(-1)
            NativeKey.KEYCODE_BUTTON_R2->step(1)
            NativeKey.KEYCODE_0->onBack()
            in NativeKey.KEYCODE_1..NativeKey.KEYCODE_5->onModule(code-NativeKey.KEYCODE_1)
        };true}
    }){
        val wide=maxWidth>=700.dp
        val height=if(full)(maxHeight-85.dp).coerceAtLeast(160.dp)else if(wide)(maxHeight*.57f).coerceIn(160.dp,520.dp)else 240.dp
        val asset=rows.getOrNull(selected)
        val countryItem=countries.firstOrNull{it.iso==country}
        Column(Modifier.fillMaxSize().padding(if(wide)12.dp else 7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            if(!full){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    RButton("Geri",Icons.Rounded.ArrowBack,Modifier.width(80.dp)){back()}
                    Column(Modifier.weight(1f)){Text(listOf("HayWorld","HayTime","HayVision")[module],color=RG,fontSize=23.sp,fontWeight=FontWeight.Black);Text("GERÇEK DÜNYA • AÇIK MEDYA • RESMÎ KAYNAKLAR",color=RM,fontSize=10.sp,maxLines=1)}
                    RButton("Kumanda",Icons.Rounded.SettingsRemote,Modifier.width(105.dp)){help=!help}
                }
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(realTabs.indices.toList()){i->RButton(realTabs[i],Icons.Rounded.Public,Modifier.widthIn(min=104.dp),tab==i){changeTab(i)}}}
            }
            if(help){RPanel(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){
                Text("Kumanda ve yayın türleri",color=RG,fontSize=19.sp,fontWeight=FontWeight.Bold)
                Text("Yön / OK: gezin ve seç • Geri: çık • Menü / Start: yardım • X / Oynat: video veya slayt • Y: tam ekran • L1 / R1: önceki / sonraki • 0: merkez • 1–5: modül kısayolları. Kamera sayfaları kendi oynatıcılarını kullanır.",color=RI,fontSize=13.sp)
                Text("Canlı kamera: sağlayıcının yayın sayfası; yenilenen görüntü: son alınan kare; uydu: çekim zamanı bulunan arşiv fotoğrafı; video: kaydedilmiş gerçek içerik.",color=RM,fontSize=12.sp)
                listOf("HayWorld","HayTime","HayVision","HayFamily","HayLab").forEachIndexed{i,n->RButton(n,Icons.Rounded.Public,Modifier.fillMaxWidth()){onModule(i)}}
                RButton("Kapat",Icons.Rounded.Close,Modifier.fillMaxWidth().focusRequester(first)){help=false}
            }}else{
                val visual:@Composable ()->Unit={
                    RPanel(Modifier.fillMaxWidth()){
                        when(tab){
                            0,1->{RealGlobe(height,countries,country);Text("NASA Blue Marble • 2002 uydu mozaiği, anlık değildir. Sınırlar: Natural Earth 1:110m.",color=RM,fontSize=10.sp)}
                            4->{val c=cameras[camera];Text(c.title,color=RG,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(c.region+" • "+c.source,color=RM,fontSize=12.sp)
                                when{openedStream.isNotBlank()->RealVideo(openedStream,height,play&&foreground)
                                    webOpen->RealProviderWeb(c.page,height,foreground)
                                    c.image.isNotBlank()->RealSnapshot(c.image,height,foreground,refresh)
                                    else->Box(Modifier.fillMaxWidth().height(height).background(Color(0xFF0A1522)),contentAlignment=Alignment.Center){Text("Resmî yayın sayfasını aç",color=RM)}
                                }
                                if(openedStream.isBlank()){RButton(if(webOpen)"Kamera sayfasını kapat" else "Resmî kamerayı içeride aç",Icons.Rounded.Videocam,Modifier.fillMaxWidth()){webOpen=!webOpen};RButton("Kaynağı aç",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){openReal(ctx,c.page)}}
                                Text(if(openedStream.isNotBlank())"Doğrudan bağlantı • yayın türü sağlayıcıya bağlı" else if(c.image.isNotBlank()&&!webOpen)"Yenilenen gerçek kamera karesi • canlı video değil" else "Resmî sağlayıcı sayfası • erişim ve canlılık sağlayıcıya bağlı",color=RM,fontSize=11.sp)
                            }
                            else->{if(asset==null){Box(Modifier.fillMaxWidth().height(height),contentAlignment=Alignment.Center){Text(status.ifBlank{"Kaynak bekleniyor"},color=RM)}}else{
                                when{tab==3->RealVideo(asset.url,height,play&&foreground)
                                    tab==6->RealProjectedPhoto(asset.image,height,false)
                                    else->AsyncImage(model=asset.image,contentDescription=asset.title,modifier=Modifier.fillMaxWidth().height(height).clip(RS),contentScale=ContentScale.Fit)
                                }
                                Text(asset.title,color=RI,fontWeight=FontWeight.Bold,fontSize=15.sp,maxLines=2)
                                Text(listOf(asset.artist,asset.license,asset.date).filter{it.isNotBlank()}.joinToString(" • "),color=RM,fontSize=11.sp,maxLines=4)
                                RButton("Kaynak / lisans",Icons.Rounded.Info,Modifier.fillMaxWidth()){openReal(ctx,asset.page)}
                            }}
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            RButton("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f).focusRequester(first)){step(-1)}
                            RButton(if(full)"Küçült" else "Tam ekran",Icons.Rounded.Fullscreen,Modifier.weight(1f)){full=!full}
                            RButton("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){step(1)}
                        }
                        if(tab in listOf(2,3,4,5,6))RButton("Yenile",Icons.Rounded.Refresh,Modifier.fillMaxWidth()){refresh++}
                        if(tab==3||openedStream.isNotBlank())RButton(if(play)"Duraklat" else "Oynat",if(play)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){play=!play}
                        if(tab==2)RButton(if(slideshow)"Slayt gösterisi açık" else "Slayt gösterisi",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth(),slideshow){slideshow=!slideshow;play=true}
                    }
                }
                val side:@Composable ()->Unit={
                    RPanel(Modifier.fillMaxWidth()){
                        when(tab){
                            0,1->{Text("${countries.size} ülke ve bölge • çevrimdışı dizin",color=RG,fontWeight=FontWeight.Bold);if(mapError.isNotBlank())Text(mapError,color=RM)
                                Text(countryItem?.name.orEmpty(),color=RI,fontSize=20.sp,fontWeight=FontWeight.Bold)
                                RButton("Ülkenin fotoğrafları",Icons.Rounded.Image,Modifier.fillMaxWidth()){topic=(countryItem?.english?:"Turkey")+" landscape";changeTab(2)}
                                RButton("Ülkenin videoları",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){topic=(countryItem?.english?:"Turkey")+" landscape";changeTab(3)}
                                OutlinedTextField(countrySearch,{countrySearch=it.take(80)},singleLine=true,modifier=Modifier.fillMaxWidth().onFocusChanged{textFocused=it.hasFocus},label={Text("Ülke ara")})
                                val filtered=countries.filter{it.name.contains(countrySearch,true)||it.english.contains(countrySearch,true)}
                                androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(300.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){items(filtered){c->RButton(c.name,Icons.Rounded.Place,Modifier.fillMaxWidth(),c.iso==country){country=c.iso}}}
                            }
                            4->{Text("KAMERA REHBERİ",color=RG,fontWeight=FontWeight.Bold)
                                cameras.forEachIndexed{i,c->RButton(c.region+" • "+c.title,Icons.Rounded.Videocam,Modifier.fillMaxWidth(),camera==i){camera=i;webOpen=false;openedStream=""}}
                                Text("Kendi izinli HTTPS yayınını ekle (HLS / MP4 / DASH)",color=RM,fontSize=12.sp)
                                OutlinedTextField(customStream,{customStream=it.take(2048);customError=""},singleLine=true,modifier=Modifier.fillMaxWidth().onFocusChanged{textFocused=it.hasFocus},label={Text("Yayın adresi")})
                                RButton("Bağlantıyı oynat",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){if(https(customStream.trim())){openedStream=customStream.trim();webOpen=false;play=true}else customError="Geçerli HTTPS bağlantısı gerekli."}
                                if(customError.isNotBlank())Text(customError,color=RM)
                                if(openedStream.isNotBlank())RButton("Kamera rehberine dön",Icons.Rounded.Close,Modifier.fillMaxWidth()){openedStream=""}
                            }
                            6->{Text("GERÇEK 360° FOTOĞRAFLAR",color=RG,fontWeight=FontWeight.Bold)
                                panoramas.forEachIndexed{i,p->RButton(p.first,Icons.Rounded.Public,Modifier.fillMaxWidth(),panorama==i){panorama=i}}
                                Text("Sürükle veya düğmelerle gerçek panoramaya bak. Bunlar arşiv fotoğraflarıdır.",color=RM,fontSize=12.sp)
                            }
                            5->{Text("NASA EPIC • son yayımlanan çekimler",color=RG,fontWeight=FontWeight.Bold);Text(status,color=RM,fontSize=12.sp);rows.forEachIndexed{i,a->RButton(a.date,Icons.Rounded.Public,Modifier.fillMaxWidth(),i==selected){selected=i}}}
                            else->{Text(if(module==1)"TARİH ARŞİVİ" else "GERÇEK MANZARALAR",color=RG,fontWeight=FontWeight.Bold)
                                val topics=if(module==1)historyTopics else natureTopics
                                topics.forEach{(label,value)->RButton(label,Icons.Rounded.Image,Modifier.fillMaxWidth(),topic==value){topic=value}}
                                OutlinedTextField(search,{search=it.take(100)},singleLine=true,modifier=Modifier.fillMaxWidth().onFocusChanged{textFocused=it.hasFocus},label={Text("Konu / şehir / manzara ara")})
                                RButton("Arşivde ara",Icons.Rounded.Search,Modifier.fillMaxWidth()){if(search.isNotBlank())topic=search.trim()}
                                Text(status,color=RM,fontSize=11.sp)
                                rows.forEachIndexed{i,a->RButton(a.title,if(a.video)Icons.Rounded.PlayArrow else Icons.Rounded.Image,Modifier.fillMaxWidth(),i==selected){selected=i;play=true}}
                            }
                        }
                    }
                }
                if(full)Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())){visual()}
                else if(wide)Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Column(Modifier.weight(1.75f).fillMaxHeight().verticalScroll(rememberScrollState())){visual()}
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())){side()}
                }else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){visual();side()}
            }
        }
    }
}
@Composable
private fun RealVideo(url:String,height:androidx.compose.ui.unit.Dp,play:Boolean){
    val ctx=LocalContext.current
    var failure by remember(url){mutableStateOf("")}
    var attempt by remember(url){mutableIntStateOf(0)}
    val player=remember(url,attempt){ExoPlayer.Builder(ctx).build().apply{setMediaItem(MediaItem.fromUri(url));prepare()}}
    DisposableEffect(player){val listener=object:Player.Listener{override fun onPlayerError(error:androidx.media3.common.PlaybackException){failure=error.errorCodeName}};player.addListener(listener);onDispose{player.removeListener(listener);player.release()}}
    LaunchedEffect(player,play){player.playWhenReady=play}
    AndroidView(factory={PlayerView(it).apply{useController=true;keepScreenOn=true;this.player=player}},modifier=Modifier.fillMaxWidth().height(height).clip(RS),update={it.player=player},onReset=null,onRelease={it.player=null})
    if(failure.isNotBlank()){Text("Video oynatılamadı • "+failure,color=RM,fontSize=11.sp);RButton("Tekrar dene",Icons.Rounded.Refresh,Modifier.fillMaxWidth()){failure="";attempt++}}
}
@Composable
private fun RealSnapshot(url:String,height:androidx.compose.ui.unit.Dp,foreground:Boolean,refresh:Int){
    var bitmap by remember(url){mutableStateOf<Bitmap?>(null)}
    var status by remember(url){mutableStateOf("Kamera karesi bekleniyor…")}
    LaunchedEffect(url,foreground,refresh){if(foreground)while(true){
        try{val pair=withContext(Dispatchers.IO){readReal(url,8_000_000)};val next=withContext(Dispatchers.Default){BitmapFactory.decodeByteArray(pair.first,0,pair.first.size)}?:error("Kare okunamadı")
            bitmap=next;val fmt=java.text.SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale("tr"));status="Alınma: "+fmt.format(java.util.Date())+(if(pair.second>0)" • Sunucu dosya zamanı: "+fmt.format(java.util.Date(pair.second)) else "")+" • Çekim zamanı sağlayıcıya bağlı"
        }catch(c:CancellationException){throw c}catch(e:Exception){status="Kamera yenilenemedi. "+if(bitmap!=null)"Son alınmış kare gösteriliyor." else "Görüntü yok."}
        delay(30000)
    }}
    Box(Modifier.fillMaxWidth().height(height).background(Color(0xFF081421)),contentAlignment=Alignment.Center){bitmap?.let{Image(it.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}?:Text(status,color=RM)}
    Text(status,color=RM,fontSize=10.sp)
}
@Composable
private fun RealProviderWeb(url:String,height:androidx.compose.ui.unit.Dp,foreground:Boolean){
    var web by remember(url){mutableStateOf<WebView?>(null)}
    var error by remember(url){mutableStateOf("")}
    key(url){AndroidView(factory={ctx->WebView(ctx).apply{
        web=this;settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.allowFileAccess=false;settings.allowContentAccess=false;settings.mixedContentMode=android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW;settings.mediaPlaybackRequiresUserGesture=true
        webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean{val u=request.url;return u.scheme!="https" || (request.isForMainFrame&&u.host!=Uri.parse(url).host)}
            override fun onReceivedError(view:WebView,request:WebResourceRequest,errorValue:WebResourceError){if(request.isForMainFrame)error="Sağlayıcı sayfası açılamadı; kaynak bağlantısını deneyin."}
        }
        loadUrl(url)
    }},modifier=Modifier.fillMaxWidth().height(height),onReset=null,onRelease={it.stopLoading();it.destroy();web=null})}
    LaunchedEffect(foreground,web){if(foreground)web?.onResume()else web?.onPause()}
    if(error.isNotBlank())Text(error,color=RM,fontSize=11.sp)
}
private fun projectPhoto(bitmap:Bitmap,pixels:IntArray,yaw:Float,pitch:Float,sphere:Boolean):Bitmap{
    val w=if(sphere)440 else 600;val h=if(sphere)440 else 338;val out=IntArray(w*h);val lon0=yaw*PI/180;val lat0=pitch*PI/180;val c=cos(lat0);val s=sin(lat0)
    for(y in 0 until h)for(x in 0 until w){
        val nx=(x-(w-1)*.5)/((w-1)*.5);val ny=((h-1)*.5-y)/((h-1)*.5)
        val vx:Double;val vy:Double;val vz:Double
        if(sphere){val rr=nx*nx+ny*ny;if(rr>1)continue;vx=nx;vy=ny;vz=sqrt(1-rr)}
        else{val xx=nx*1.05;val yy=ny*.59;val norm=sqrt(xx*xx+yy*yy+1);vx=xx/norm;vy=yy/norm;vz=1/norm}
        val ay=(c*vy+s*vz).coerceIn(-1.0,1.0);val az=c*vz-s*vy;val lon=atan2(vx,az)+lon0;val lat=asin(ay)
        val u=(((lon/(2*PI)+.5)%1+1)%1*bitmap.width).toInt().coerceIn(0,bitmap.width-1);val v=((.5-lat/PI)*bitmap.height).toInt().coerceIn(0,bitmap.height-1)
        out[y*w+x]=pixels[v*bitmap.width+u]
    }
    return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888)
}
@Composable
private fun RealProjectedPhoto(url:String,height:androidx.compose.ui.unit.Dp,sphere:Boolean,initialYaw:Float=0f,initialPitch:Float=0f){
    var source by remember(url){mutableStateOf<Bitmap?>(null)}
    var projected by remember(url){mutableStateOf<Bitmap?>(null)}
    var error by remember(url){mutableStateOf("")}
    var retry by remember{mutableIntStateOf(0)}
    var yaw by rememberSaveable(url,initialYaw){mutableFloatStateOf(initialYaw)}
    var pitch by rememberSaveable(url,initialPitch){mutableFloatStateOf(initialPitch.coerceIn(-80f,80f))}
    LaunchedEffect(url,retry){try{source=withContext(Dispatchers.IO){bitmapReal(url)};error=""}catch(c:CancellationException){throw c}catch(e:Exception){error="Gerçek görüntü alınamadı."}}
    val pixels=remember(source){source?.let{b->IntArray(b.width*b.height).also{b.getPixels(it,0,b.width,0,0,b.width,b.height)}}}
    LaunchedEffect(source,yaw,pitch){val src=source;val px=pixels;if(src!=null&&px!=null){delay(50);projected=withContext(Dispatchers.Default){projectPhoto(src,px,yaw,pitch,sphere)}}}
    Box(Modifier.fillMaxWidth().height(height).background(Color(0xFF071421)).pointerInput(url){detectDragGestures{change,drag->change.consume();yaw=(yaw-drag.x*.3f)%360f;pitch=(pitch+drag.y*.3f).coerceIn(-80f,80f)}},contentAlignment=Alignment.Center){
        projected?.let{Image(it.asImageBitmap(),if(sphere)"NASA uydu dokulu dünya" else "Gerçek 360 derece fotoğraf",Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}?:Text(error.ifBlank{"Gerçek görüntü yükleniyor…"},color=RM)
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        RButton("Sol",Icons.Rounded.ArrowBack,Modifier.weight(1f)){yaw-=20f};RButton("Yukarı",Icons.Rounded.KeyboardArrowUp,Modifier.weight(1f)){pitch=(pitch+15f).coerceAtMost(80f)};RButton("Aşağı",Icons.Rounded.KeyboardArrowDown,Modifier.weight(1f)){pitch=(pitch-15f).coerceAtLeast(-80f)};RButton("Sağ",Icons.Rounded.ArrowForward,Modifier.weight(1f)){yaw+=20f}
    }
    if(error.isNotBlank())RButton("Tekrar yükle",Icons.Rounded.Refresh,Modifier.fillMaxWidth()){retry++}
}
@Composable
private fun RealGlobe(height:androidx.compose.ui.unit.Dp,countries:List<Country>,country:String){
    var texture by rememberSaveable{mutableStateOf(true)}
    val selected=countries.firstOrNull{it.iso==country}
    val ctx=LocalContext.current
    val ring=selected?.rings?.maxByOrNull{it.size}.orEmpty()
    val yaw=if(ring.isEmpty())0f else (atan2(ring.sumOf{sin(it.first*PI/180)},ring.sumOf{cos(it.first*PI/180)})*180/PI).toFloat()
    val pitch=if(ring.isEmpty())0f else ring.map{it.second}.average().toFloat()
    if(texture){RealProjectedPhoto(BLUE_MARBLE,height,true,yaw,pitch);RButton("NASA kaynak bilgisi",Icons.Rounded.Info,Modifier.fillMaxWidth()){openReal(ctx,BLUE_MARBLE_SOURCE)}}
    else Canvas(Modifier.fillMaxWidth().height(height).clip(RS).background(Color(0xFF12293F))){
        fun xy(p:Pair<Float,Float>)=Offset((p.first+180f)/360f*size.width,(90f-p.second)/180f*size.height)
        countries.forEach{c->c.rings.forEach{r->if(r.size>2){val path=Path();val a=xy(r.first());path.moveTo(a.x,a.y);r.drop(1).forEach{val pt=xy(it);path.lineTo(pt.x,pt.y)};path.close();drawPath(path,if(c.iso==country)RG else Color(0xFF568D87));drawPath(path,Color(0xFF244854),style=androidx.compose.ui.graphics.drawscope.Stroke(.7f))}}}
    }
    RButton(if(texture)"Ülke sınır haritası" else "Gerçek uydu dokulu küre",Icons.Rounded.Public,Modifier.fillMaxWidth()){texture=!texture}
}
