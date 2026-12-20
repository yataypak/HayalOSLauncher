package com.hayalos.launcher

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

internal fun hayExamMediaUrl(raw:String):String{
    if(raw.isBlank())return ""
    val uri=java.net.URI(raw)
    require(uri.scheme=="https"&&uri.host!=null&&uri.userInfo==null&&raw.length<=2048){"Soru medyası için güvenli HTTPS adresi gerekli."}
    return raw
}
internal fun hayExamVisualQuestions():List<HayExamQuestion>{
    fun q(id:String,stem:String,options:List<String>,answer:Int,note:String,scene:String)=HayExamQuestion("visual-"+id,"Ehliyet","Görsel ve animasyonlu alıştırmalar","Trafik ve Çevre",stem,options,answer,note,"HayBook • özgün eğitim çizimi / canlandırma",scene=scene)
    return listOf(
        q("stop","Görseldeki kırmızı sekizgen levha neyi bildirir?",listOf("Dur","Park et","Hızlan","Yol ver"),0,"DUR levhasında tam duruş yapılır.","stop"),
        q("entry","Görseldeki kırmızı daire içinde yatay beyaz şerit neyi bildirir?",listOf("Tek yönlü yol","Taşıt giremez","Park yeri","Yaya geçidi"),1,"Bu yönden araç girişi yasaktır.","entry"),
        q("speed","Görseldeki 50 yazılı kırmızı çember neyi belirtir?",listOf("En az 50 km/s","50 metre mesafe","Azami 50 km/s","Yol numarası"),2,"Gösterilen değer azami hız sınırıdır.","speed"),
        q("red","Animasyonda ışık kırmızıya döndüğünde yaklaşan sürücü ne yapmalıdır?",listOf("Hızlanmalı","Dur çizgisinden önce güvenli durmalı","Korna çalmalı","Karşı şeride geçmeli"),1,"Kırmızı ışık durmayı gerektirir.","red"),
        q("pedestrian","Animasyonda yaya geçidine giren yayayı gören sürücü nasıl davranmalıdır?",listOf("Geçişi engellemeli","Korna ile uyarmalı","Yavaşlayıp geçiş hakkı vermeli","Hızlanmalı"),2,"Yaya geçidinde yayaya geçiş hakkı verilir.","pedestrian"),
        q("distance","Animasyonda öndeki araç yavaşlarken takip eden sürücü ne yapmalıdır?",listOf("Güvenli mesafeyi koruyup yavaşlamalı","Tamponuna yaklaşmalı","Sürekli selektör yapmalı","Emniyet şeridine çıkmalı"),0,"Takip mesafesi güvenli durmaya olanak tanımalıdır.","distance")
    )
}
@Composable internal fun HayExamMedia(q:HayExamQuestion,wide:Boolean,onPlaying:(Boolean)->Unit){
    val callback by rememberUpdatedState(onPlaying)
    var expanded by remember(q.id){mutableStateOf(false)}
    var playing by remember(q.id){mutableStateOf(false)}
    var frame by remember(q.id){mutableFloatStateOf(0f)}
    var videoError by remember(q.id){mutableStateOf("")}
    var video by remember(q.id){mutableStateOf<VideoView?>(null)}
    val animated=q.scene in setOf("red","pedestrian","distance")
    val videoAvailable=q.videoUrl.isNotBlank()
    val ctx=LocalContext.current
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(q.id,lifecycle){
        val observer=androidx.lifecycle.LifecycleEventObserver{_,event->if(event==androidx.lifecycle.Lifecycle.Event.ON_PAUSE){video?.pause();playing=false;callback(false)}}
        lifecycle.addObserver(observer)
        onDispose{lifecycle.removeObserver(observer);video?.stopPlayback();callback(false)}
    }
    LaunchedEffect(playing,animated){
        if(playing&&animated){frame=0f;while(frame<1f){delay(40);frame=(frame+.01f).coerceAtMost(1f)};playing=false}
    }
    LaunchedEffect(playing){callback(playing)}
    if(q.scene.isBlank()&&q.imageUrl.isBlank()&&!videoAvailable)return
    @Composable fun visual(modifier:Modifier){
        if(q.imageUrl.isNotBlank())AsyncImage(q.imageUrl,"Soru görseli",modifier,contentScale=ContentScale.Fit)
        else Canvas(modifier.background(Color(0xFFDDE8EE))){
            val w=size.width;val h=size.height;val r=h*.32f;val center=Offset(w/2,h/2)
            when(q.scene){
                "stop"->{val shape=Path();repeat(8){i->val angle=(i*45+22.5)*Math.PI/180;val x=center.x+r*kotlin.math.cos(angle).toFloat();val y=center.y+r*kotlin.math.sin(angle).toFloat();if(i==0)shape.moveTo(x,y)else shape.lineTo(x,y)};shape.close();drawPath(shape,Color(0xFFB71925));drawPath(shape,Color.White,style=androidx.compose.ui.graphics.drawscope.Stroke(4f))}
                "entry","speed"->{drawCircle(Color(0xFFB71925),r,center);if(q.scene=="entry")drawRect(Color.White,Offset(center.x-r*.75f,center.y-r*.13f),Size(r*1.5f,r*.26f))else drawCircle(Color.White,r*.75f,center)}
                else->{
                    drawRect(Color(0xFF6C7880),Offset(0f,h*.2f),Size(w,h*.6f))
                    repeat(10){i->drawRect(Color.White,Offset(w*i/10f,h*.49f),Size(w*.045f,3f))}
                    fun car(x:Float,y:Float,c:Color){drawRoundRect(c,Offset(x,y),Size(w*.12f,h*.16f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(8f));drawRect(Color(0xFFCBDCEB),Offset(x+w*.035f,y+h*.02f),Size(w*.05f,h*.12f))}
                    val move=frame
                    when(q.scene){
                        "red"->{drawRect(Color.White,Offset(w*.65f,h*.2f),Size(5f,h*.6f));drawRoundRect(Color(0xFF20252A),Offset(w*.68f,5f),Size(h*.18f,h*.38f),cornerRadius=androidx.compose.ui.geometry.CornerRadius(6f));drawCircle(if(move<.35f)Color(0xFF654040)else Color.Red,h*.047f,Offset(w*.68f+h*.09f,h*.08f));drawCircle(if(move<.35f)Color.Green else Color(0xFF34513C),h*.047f,Offset(w*.68f+h*.09f,h*.29f));car(w*(.12f+.38f*move),h*.56f,Color(0xFF2365B1))}
                        "pedestrian"->{repeat(6){i->drawRect(Color.White,Offset(w*.57f,h*(.22f+i*.095f)),Size(w*.12f,h*.045f))};car(w*(.06f+.31f*move),h*.56f,Color(0xFF2365B1));val p=Offset(w*.63f,h*(.18f+.6f*move));drawCircle(Color(0xFF29323B),h*.035f,p);drawLine(Color(0xFF29323B),p.copy(y=p.y+h*.035f),p.copy(y=p.y+h*.13f),5f)}
                        "distance"->{car(w*(.54f+.09f*move),h*.56f,Color(0xFFB23B39));car(w*(.10f+.13f*move),h*.56f,Color(0xFF2365B1))}
                    }
                }
            }
        }
        if(q.scene=="stop"||q.scene=="speed")Box(modifier,contentAlignment=Alignment.Center){Text(if(q.scene=="stop")"DUR" else "50",fontSize=if(expanded)42.sp else 27.sp,color=if(q.scene=="stop")Color.White else Color.Black,fontWeight=androidx.compose.ui.text.font.FontWeight.Black)}
    }
    if(videoAvailable){
        AndroidView(factory={context->VideoView(context).apply{
            isFocusable=false;video=this
            setOnPreparedListener{mp->mp.isLooping=false;videoError=""}
            setOnCompletionListener{playing=false}
            setOnErrorListener{_,_,_->videoError="Video açılamadı; bağlantıyı kontrol et.";playing=false;true}
            setVideoURI(Uri.parse(q.videoUrl))
        }},modifier=Modifier.fillMaxWidth().height(if(wide)180.dp else 150.dp).clip(RoundedCornerShape(8.dp)))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            BookKey(if(playing)"Videoyu duraklat" else "Videoyu oynat",if(playing)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,Modifier.weight(1f)){if(playing)video?.pause()else video?.start();playing=!playing}
            BookKey("Baştan izle",Icons.Rounded.Replay,Modifier.weight(1f)){video?.seekTo(0);video?.start();playing=true}
        }
        if(videoError.isNotBlank())Text(videoError,color=Color(0xFFFFA99A),fontSize=11.sp)
    }else {
        Box(Modifier.fillMaxWidth().height(if(wide)150.dp else 130.dp).clip(RoundedCornerShape(8.dp))){visual(Modifier.fillMaxSize())}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            if(animated)BookKey(if(playing)"Canlandırmayı durdur" else "Canlandırmayı izle",if(playing)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,Modifier.weight(1f)){playing=!playing}
            else BookKey("Görseli büyüt",Icons.Rounded.ZoomIn,Modifier.weight(1f)){expanded=true}
        }
    }
    if(expanded)AlertDialog(onDismissRequest={expanded=false},title={Text("Soru görseli")},text={Box(Modifier.fillMaxWidth().height(250.dp)){visual(Modifier.fillMaxSize())}},confirmButton={TextButton(onClick={expanded=false}){Text("Kapat")}})
}
