package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent as NativeKey
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

internal data class HayExamQuestion(val id:String,val group:String,val exam:String,val section:String,val stem:String,val options:List<String>,val correct:Int,val note:String,val source:String,val imageUrl:String="",val videoUrl:String="",val scene:String="")
internal object HayExamBank {
    fun parse(raw:String):List<HayExamQuestion>{
        val a=JSONArray(raw);require(a.length() in 1..5000){"1–5000 soru gerekli."}
        return (0 until a.length()).map{i->val j=a.getJSONObject(i);val opts=j.getJSONArray("options");val list=(0 until opts.length()).map{opts.getString(it).take(1500)};val answer=j.getInt("correct");val stem=j.getString("stem").take(4000);require(list.size in 2..6&&answer in list.indices&&stem.isNotBlank()&&list.all{it.isNotBlank()}&&list.distinct().size==list.size){"Geçersiz soru: "+(i+1)}
            HayExamQuestion(j.optString("id","q-"+i),j.optString("group","İçe aktarılan"),j.optString("exam","Özel test"),j.optString("section","Genel"),stem,list,answer,j.optString("note").take(3000),j.optString("source","Kullanıcının dosyası"),hayExamMediaUrl(j.optString("imageUrl")),hayExamMediaUrl(j.optString("videoUrl")),j.optString("scene").take(40))
        }.distinctBy{it.id}
    }
    fun math():List<HayExamQuestion> = (1..240).map{i->
        val a=i%29+3;val b=i%17+2;val c=i%9+2
        val type=(i-1)%6
        val (question,answer,explanation)=when(type){
            0->Triple("$a + $b × $c işleminin sonucu kaçtır?",a+b*c,"Önce çarpma: "+b+" × "+c+" = "+(b*c)+", sonra "+a+" eklenir.")
            1->Triple("$c × x + $b = "+(c*a+b)+" denkleminde x kaçtır?",a,"Her iki taraftan "+b+" çıkar ve "+c+" ile böl.")
            2->Triple("Kenarları $a cm ve $b cm olan dikdörtgenin alanı kaç cm²?",a*b,"Alan = kısa kenar × uzun kenar.")
            3->Triple((a*10).toString()+" sayısının %"+(c*10)+" kadarı kaçtır?",a*c,"Sayıyı yüzde oranıyla çarp: "+(a*10)+" × "+(c*10)+" / 100.")
            4->Triple("$a, "+(a+b)+", "+(a+2*b)+", ? örüntüsünün sonraki terimi nedir?",a+3*b,"Her terime "+b+" ekleniyor.")
            else->Triple("$c adet eşit pakette toplam "+(a*c)+" kalem vardır. Bir pakette kaç kalem vardır?",a,"Toplamı paket sayısına böl.")
        }
        val opts=listOf(answer,answer+c,answer+b+c,answer+b+c+a).shuffled(kotlin.random.Random(i*37))
        HayExamQuestion("math-"+i,"Matematik","Matematik Deneme "+((i-1)/20+1),listOf("İşlem önceliği","Denklemler","Geometri","Yüzdeler","Örüntüler","Problemler")[type],question,opts.map{it.toString()},opts.indexOf(answer),explanation,"HayBook • özgün işlem alıştırması")
    }
    fun load(c:Context):List<HayExamQuestion>{
        val native=parse(c.assets.open("haybook/ehliyet.json").bufferedReader().use{it.readText()})
        val imported=runCatching{parse(java.io.File(c.filesDir,"haybook_exam_import.json").readText()).map{it.copy(id="user-"+it.id,group="İçe aktarılan",source="Kullanıcı dosyası")}}.getOrDefault(emptyList())
        return native+hayExamVisualQuestions()+math()+imported
    }
    fun importQuestions(c:Context,u:Uri){
        val raw=c.contentResolver.openInputStream(u)?.use{input->val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192);while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=5_000_000){"Dosya çok büyük."};out.write(buf,0,n)};out.toString("UTF-8")}?:error("Dosya açılamadı.")
        parse(raw)
        java.io.File(c.filesDir,"haybook_exam_import.json").writeText(raw)
    }
}
private fun examOpen(ctx:Context,url:String){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}}
@Composable internal fun HayBookExamPage(onBack:()->Unit,onPdf:(DrivingSource)->Unit){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    val prefs=remember{ctx.getSharedPreferences("haybook_exams",Context.MODE_PRIVATE)}
    var bank by remember{mutableStateOf<List<HayExamQuestion>>(emptyList())}
    var error by remember{mutableStateOf("")}
    var group by rememberSaveable{mutableStateOf("Ehliyet")}
    var section by rememberSaveable{mutableStateOf("Tümü")}
    var practice by rememberSaveable{mutableStateOf(true)}
    var active by rememberSaveable{mutableStateOf(false)}
    var result by rememberSaveable{mutableStateOf(false)}
    var sessionIds by rememberSaveable{mutableStateOf(arrayListOf<String>())}
    var answerList by rememberSaveable{mutableStateOf(arrayListOf<Int>())}
    var flags by rememberSaveable{mutableStateOf(arrayListOf<Int>())}
    var index by rememberSaveable{mutableIntStateOf(0)}
    var deadline by rememberSaveable{mutableLongStateOf(0)}
    var now by remember{mutableLongStateOf(android.os.SystemClock.elapsedRealtime())}
    var confirm by rememberSaveable{mutableStateOf(false)}
    var history by remember{mutableStateOf(prefs.getString("history","").orEmpty())}
    var drivingResults by remember{mutableStateOf(prefs.getString("driving_last10","").orEmpty())}
    var wrong by remember{mutableStateOf(prefs.getStringSet("wrong",emptySet()).orEmpty().toSet())}
    val first=remember{FocusRequester()}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{try{bank=withContext(Dispatchers.IO){HayExamBank.importQuestions(ctx,uri);HayExamBank.load(ctx)};error=""}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}}}
    LaunchedEffect(Unit){try{bank=withContext(Dispatchers.IO){HayExamBank.load(ctx)}}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}}
    val byId=remember(bank){bank.associateBy{it.id}}
    val questions=remember(bank,sessionIds){sessionIds.mapNotNull{byId[it]}}
    val q=questions.getOrNull(index)
    val left=((deadline-now).coerceAtLeast(0)+999)/1000
    fun finish(){if(result||!active||questions.isEmpty())return
        val correct=questions.indices.count{answerList.getOrNull(it)==questions[it].correct}
        val wrongCount=questions.indices.count{(answerList.getOrNull(it)?:-1)>=0&&answerList[it]!=questions[it].correct}
        val missed=questions.indices.filter{answerList.getOrNull(it)!=questions[it].correct}.map{questions[it].id}.toSet()
        wrong=(wrong-questions.map{it.id}.toSet())+missed
        history=(java.text.DateFormat.getDateTimeInstance().format(java.util.Date())+" • "+group+" • "+correct+"/"+questions.size+" doğru, "+wrongCount+" yanlış\n"+history).take(6000)
        if(group=="Ehliyet"&&!practice){val score=correct*100/questions.size;val line=java.text.DateFormat.getDateTimeInstance().format(java.util.Date())+" • "+(if(questions.map{it.exam}.distinct().size>1)"Karma ehliyet denemesi" else questions.first().exam)+" • "+score+"/100 • "+correct+" doğru, "+wrongCount+" yanlış, "+(questions.size-correct-wrongCount)+" boş • "+(if(score>=70)"Başarılı" else "Tekrar çalış");drivingResults=(listOf(line)+drivingResults.lines().filter{it.isNotBlank()}).take(10).joinToString("\n")}
        prefs.edit().putString("history",history).putString("driving_last10",drivingResults).putStringSet("wrong",wrong).apply();result=true;confirm=false
    }
    fun start(list:List<HayExamQuestion>,minutes:Int,learn:Boolean){if(list.isEmpty())return;sessionIds=ArrayList(list.map{it.id});answerList=ArrayList(List(list.size){-1});flags=arrayListOf();index=0;practice=learn;now=android.os.SystemClock.elapsedRealtime();deadline=if(learn)0 else now+minutes*60000L;active=true;result=false}
    fun startDriving(){val quotas=linkedMapOf("İlk Yardım" to 12,"Trafik ve Çevre" to 23,"Araç Tekniği" to 9,"Trafik Adabı" to 6);val selected=quotas.flatMap{(section,count)->bank.filter{it.group=="Ehliyet"&&it.section==section}.shuffled().take(count)};if(selected.size!=50){error="50 soruluk sınav için soru bankası eksik.";return};group="Ehliyet";start(selected.shuffled(),45,false)}
    fun back(){when{confirm->confirm=false;active&&!result->confirm=true;active->{active=false;result=false};else->onBack()}}
    fun choose(i:Int){if(result||q==null||i !in q.options.indices||index !in answerList.indices||(practice&&answerList[index]>=0))return;answerList=ArrayList(answerList).also{it[index]=i}}
    fun step(n:Int){if(questions.isNotEmpty())index=(index+n).coerceIn(0,questions.lastIndex)}
    var readingQuestion by remember{mutableStateOf(false)}
    val speech=remember{BookSpeech(ctx,""){_,_,done,msg->if(done||msg.isNotBlank()){readingQuestion=false;if(msg.isNotBlank())error=msg}}}
    DisposableEffect(speech){onDispose{speech.close()}}
    var autoSpeak by rememberSaveable{mutableStateOf(false)}
    fun readQuestion(){
        val question=q?:return
        val body="Soru "+(index+1)+". "+question.stem+". "+question.options.mapIndexed{i,opt->" "+('A'+i)+" şıkkı. "+opt}.joinToString(". ")
        readingQuestion=speech.speak(body,0,.92f,"tr-TR","",1f,false)
        if(!readingQuestion)error=speech.status
    }
    var mediaPlaying by remember(q?.id){mutableStateOf(false)}
    val (voice,toggleVoice)=rememberHayVoice(active&&!result&&!confirm,readingQuestion||mediaPlaying){ alternatives ->
        var handled=false
        for(heard in alternatives){
            val normalized=normalizeHayVoice(heard)
            val choice=hayExamChoice(heard,q?.options.orEmpty())
            if(choice!=null&&!result&&!confirm){choose(choice);handled=true}
            else when(normalized){
                "sonraki soru","sonraki","devam et","ileri","ileri git"->{step(1);handled=true}
                "onceki soru","onceki","geri","geri git"->{step(-1);handled=true}
                "soruyu oku","soruyu tekrar oku","tekrar oku","oku"->{readQuestion();handled=true}
                "dur","duraklat","okumayi durdur"->{speech.stop();readingQuestion=false;handled=true}
                "sinavi bitir","sinavi sonlandir"->{confirm=true;handled=true}
                "cevabi temizle","cevabi sil"->{if(!practice&&!result&&index in answerList.indices)answerList=ArrayList(answerList).also{it[index]=-1};handled=true}
                "isaretle","soruyu isaretle"->{flags=ArrayList(if(index in flags)flags-index else flags+index);handled=true}
            }
            if(handled)break
        }
        handled
    }
    fun listenExam(){if(!voice.enabled){speech.stop();readingQuestion=false};toggleVoice()}
    LaunchedEffect(active,index,result,confirm,autoSpeak,speech.ready){
        speech.stop();readingQuestion=false
        if(active&&!result&&!confirm&&autoSpeak&&speech.ready)readQuestion()
        if(!active||result){voice.enabled=false;voice.status="Mikrofon kapalı"}
    }
    BackHandler{back()}
    LaunchedEffect(active,result,practice,deadline,bank){if(active&&!result&&!practice&&bank.isNotEmpty())while(true){now=android.os.SystemClock.elapsedRealtime();if(now>=deadline){finish();break};delay(250)}}
    LaunchedEffect(active,result,index){withFrameNanos{};runCatching{first.requestFocus()}}
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF39271C),Color(0xFF171413),Color(0xFF0A0D10)))).onPreviewKeyEvent{e->
        val k=e.nativeKeyEvent.keyCode
        val handles=active&&(k in NativeKey.KEYCODE_F1..NativeKey.KEYCODE_F12 || k in setOf(NativeKey.KEYCODE_VOICE_ASSIST,NativeKey.KEYCODE_MEDIA_PLAY_PAUSE,NativeKey.KEYCODE_BUTTON_B,NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_PAGE_UP,NativeKey.KEYCODE_PAGE_DOWN,NativeKey.KEYCODE_MEDIA_PREVIOUS,NativeKey.KEYCODE_MEDIA_NEXT,NativeKey.KEYCODE_MENU,NativeKey.KEYCODE_BUTTON_START))
        if(handles&&e.type==KeyEventType.KeyDown&&e.nativeKeyEvent.repeatCount==0)when(k){NativeKey.KEYCODE_F1->readQuestion();NativeKey.KEYCODE_F2->{speech.stop();readingQuestion=false};NativeKey.KEYCODE_F3,NativeKey.KEYCODE_F11->step(-1);NativeKey.KEYCODE_F4,NativeKey.KEYCODE_F10->step(1);in NativeKey.KEYCODE_F5..NativeKey.KEYCODE_F9->if(!confirm)choose(k-NativeKey.KEYCODE_F5);NativeKey.KEYCODE_F12->back();NativeKey.KEYCODE_VOICE_ASSIST->listenExam();NativeKey.KEYCODE_MEDIA_PLAY_PAUSE->readQuestion();NativeKey.KEYCODE_BUTTON_B->back();NativeKey.KEYCODE_BUTTON_L1,NativeKey.KEYCODE_PAGE_UP,NativeKey.KEYCODE_MEDIA_PREVIOUS->step(-1);NativeKey.KEYCODE_BUTTON_R1,NativeKey.KEYCODE_PAGE_DOWN,NativeKey.KEYCODE_MEDIA_NEXT->step(1);else->if(!result)confirm=true}
        handles
    }){
        val wide=maxWidth>=650.dp&&maxWidth>maxHeight
        val gold=Color(0xFFE9C17B);val ink=Color(0xFFF5E6D0);val muted=Color(0xFFBDAA90)
        Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                BookKey("Geri",Icons.Rounded.ArrowBack,Modifier.width(95.dp)){back()}
                Column(Modifier.weight(1f)){Text("HayBook • Sınav Merkezi",color=gold,fontSize=23.sp,fontWeight=FontWeight.Bold);Text(if(active)if(practice)"Konu çalışması" else "Süreli deneme" else "Soru bankası • denemeler • eğitim",color=muted,fontSize=11.sp)}
                if(active&&!practice&&!result)Text("%02d:%02d".format(left/60,left%60),color=gold,fontSize=22.sp,fontWeight=FontWeight.Bold)
                if(active&&!result){Column(Modifier.width(if(wide)148.dp else 105.dp),horizontalAlignment=Alignment.End){BookKey(if(voice.enabled) "Mikrofon açık" else "Mikrofon",if(voice.enabled)Icons.Rounded.Mic else Icons.Rounded.MicOff,Modifier.fillMaxWidth(),voice.enabled){listenExam()};Text(voice.status,color=if(voice.listening)Color(0xFF70E0AF)else muted,fontSize=10.sp,maxLines=2);if(voice.heard.isNotBlank())Text(voice.heard,color=muted,fontSize=9.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)}}
            }
            if(error.isNotBlank())Text(error,color=Color(0xFFFFAA99),fontSize=12.sp)
            if(!active){
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    BookPanel(Modifier.fillMaxWidth()){
                        Text("Soru bankası • "+bank.size+" soru",color=gold,fontSize=18.sp,fontWeight=FontWeight.Bold)
                        val groups=bank.map{it.group}.distinct()
                        groups.chunked(if(wide)4 else 2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){row.forEach{v->BookKey(v+" ("+bank.count{it.group==v}+")",Icons.Rounded.MenuBook,Modifier.weight(1f),group==v){group=v;section="Tümü"}}}}
                        val selected=bank.filter{it.group==group}
                        (listOf("Tümü")+selected.map{it.section}.distinct()).chunked(if(wide)4 else 2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){row.forEach{v->BookKey(v,Icons.Rounded.FilterList,Modifier.weight(1f),section==v){section=v}}}}
                        val filtered=selected.filter{section=="Tümü"||it.section==section}
                        BookKey("Konu çalış • "+filtered.size+" soru",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth().focusRequester(first)){start(filtered,0,true)}
                        if(group=="Ehliyet"){val visual=selected.filter{it.scene.isNotBlank()||it.imageUrl.isNotBlank()||it.videoUrl.isNotBlank()};BookKey("Resimli ve animasyonlu sorular • "+visual.size,Icons.Rounded.OndemandVideo,Modifier.fillMaxWidth()){start(visual,0,true)}}
                        BookKey("Yanlışlarım • "+selected.count{it.id in wrong},Icons.Rounded.Refresh,Modifier.fillMaxWidth()){start(selected.filter{it.id in wrong},0,true)}
                        if(group=="Ehliyet"){BookPanel(Modifier.fillMaxWidth()){Text("GERÇEK SINAV DÜZENİNDE DENEME",color=gold,fontSize=18.sp,fontWeight=FontWeight.Bold);Text("50 soru • 45 dakika • 70 puan başarı sınırı",color=ink,fontSize=14.sp);Text("23 Trafik ve çevre · 12 İlk yardım · 9 Araç tekniği · 6 Trafik adabı",color=muted,fontSize=12.sp);Text("Sınav sırasında cevap açıklaması gösterilmez. Süre dolunca değerlendirilir. Alıştırma sorularıyla simülasyondur, resmî sınav değildir.",color=muted,fontSize=11.sp);BookKey("Sınavı başlat",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){startDriving()}}}
                        Text("Deneme kitapları",color=gold,fontSize=15.sp,fontWeight=FontWeight.Bold)
                        selected.groupBy{it.exam}.entries.toList().chunked(if(wide)3 else 2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){row.forEach{(name,qs)->BookKey(name+" • "+qs.size,Icons.Rounded.Timer,Modifier.weight(1f)){start(qs,if(group=="Ehliyet")45 else 25,false)}}}}
                        Text("Ehliyet: ehliyet.digital özgün çalışma soruları (MIT), MEB'in resmî sınavı değildir. Matematik: temel işlem alıştırmaları, YKS/LGS kapsamının tamamı değildir.",color=muted,fontSize=11.sp)
                    }
                    BookPanel(Modifier.fillMaxWidth()){
                        Text("Resmî ve ücretsiz eğitim kaynakları",color=gold,fontSize=17.sp,fontWeight=FontWeight.Bold)
                        BookKey("MEB • Ehliyet e-Sınav denemeleri",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){examOpen(ctx,"https://esinavdeneme.meb.gov.tr/")}
                        BookKey("MEB • OGM soru bankası / YKS",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){examOpen(ctx,"https://ogmmateryal.eba.gov.tr/soru-bankasi")}
                        BookKey("MEB • Ders kitapları ve denemeler",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){examOpen(ctx,"https://ogmmateryal.eba.gov.tr/")}
                        BookKey("MEB • LGS ve yardımcı kaynaklar",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){examOpen(ctx,"https://yardimcikaynaklar.meb.gov.tr/")}
                        BookKey("Özel soru bankası ekle (JSON)",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth()){picker.launch(arrayOf("application/json","text/plain","application/octet-stream"))}
                        Text("JSON dizi biçimi: stem (soru), options (seçenek dizisi), correct (0 tabanlı doğru sıra), note (açıklama), imageUrl / videoUrl (HTTPS medya). Yeni dosya önceki özel bankanın yerine geçer. Resmî kaynaklar tarayıcıda açılır.",color=muted,fontSize=11.sp)
                    }
                    HayDrivingResources(onPdf)
                    BookPanel(Modifier.fillMaxWidth()){Text("Son 10 ehliyet deneme sonucum",color=gold,fontSize=17.sp,fontWeight=FontWeight.Bold);Text(drivingResults.ifBlank{"Henüz süreli ehliyet denemesi tamamlanmadı."},color=ink,fontSize=12.sp)}
                    if(history.isNotBlank())BookPanel(Modifier.fillMaxWidth()){Text("Sonuç geçmişi",color=gold,fontSize=16.sp);Text(history,color=ink,fontSize=12.sp)}
                }
            }else if(q==null){Text("Soru bankası hazırlanıyor…",color=ink)}
            else{
                val questionPanel:@Composable ()->Unit={
                    BookPanel(Modifier.fillMaxWidth()){
                        if(result){val correct=questions.indices.count{answerList.getOrNull(it)==questions[it].correct};val blank=answerList.count{it<0};Text("Sonuç • "+(correct*100/questions.size)+" / 100",color=gold,fontSize=25.sp,fontWeight=FontWeight.Bold);Text("$correct doğru • "+(questions.size-correct-blank)+" yanlış • $blank boş",color=ink,fontSize=14.sp)}
                        Text("Soru "+(index+1)+" / "+questions.size+" • "+q.section,color=gold,fontSize=13.sp,fontWeight=FontWeight.Bold)
                        LinearProgressIndicator(progress={(answerList.count{it>=0}.toFloat()/questions.size).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=gold)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){BookKey("Soruyu ve şıkları oku",Icons.Rounded.VolumeUp,Modifier.weight(1f)){readQuestion()};BookKey("Otomatik oku",Icons.Rounded.Headphones,Modifier.weight(1f),autoSpeak){autoSpeak=!autoSpeak}}
                        key(q.id){HayExamMedia(q,wide,onPlaying={mediaPlaying=it})}
                        Text(q.stem,color=ink,fontSize=if(wide)21.sp else 18.sp,fontWeight=FontWeight.Medium)
                        val selected=answerList.getOrNull(index)?:-1
                        if(!result&&!practice)Text("Cevaplanan: "+answerList.count{it>=0}+" • Boş: "+answerList.count{it<0}+" • İşaretli: "+flags.size,color=muted,fontSize=12.sp)
                        q.options.forEachIndexed{i,opt->
                            val reveal=result||(practice&&selected>=0)
                            val prefix=if(reveal&&i==q.correct)"✓ " else if(reveal&&i==selected&&i!=q.correct)"✗ " else ""
                            BookKey(prefix+('A'+i)+") "+opt,Icons.Rounded.CheckCircle,Modifier.fillMaxWidth().then(if(i==0)Modifier.focusRequester(first)else Modifier),i==selected||(reveal&&i==q.correct)){choose(i)}
                        }
                        if(!result&&!practice&&selected>=0)BookKey("Cevabı temizle",Icons.Rounded.Close,Modifier.fillMaxWidth()){answerList=ArrayList(answerList).also{it[index]=-1}}
                        if(result||(practice&&selected>=0)){Text(if(selected==q.correct)"Doğru cevap!" else "Doğru seçenek: "+('A'+q.correct),color=gold,fontSize=14.sp);Text(q.note.ifBlank{"Kaynak açıklama vermiyor."},color=ink,fontSize=13.sp)}
                        Text(q.source,color=muted,fontSize=10.sp)
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){BookKey("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f)){step(-1)};BookKey(if(index in flags)"İşaretli" else "İşaretle",Icons.Rounded.Bookmark,Modifier.weight(1f),index in flags){flags=ArrayList(if(index in flags)flags-index else flags+index)};BookKey("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){step(1)}}
                        if(result)BookKey("Sınav merkezine dön",Icons.Rounded.Home,Modifier.fillMaxWidth()){active=false;result=false}
                        else BookKey("Sınavı bitir",Icons.Rounded.Check,Modifier.fillMaxWidth()){confirm=true}
                    }
                }
                val navigator:@Composable ()->Unit={BookPanel(Modifier.fillMaxWidth()){Text("Soru haritası",color=gold,fontSize=16.sp,fontWeight=FontWeight.Bold);questions.indices.chunked(5).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){row.forEach{i->BookKey((i+1).toString()+if(i in flags)"*" else "",if((answerList.getOrNull(i)?:-1)>=0)Icons.Rounded.Check else Icons.Rounded.Circle,Modifier.weight(1f),i==index){index=i}}}};Text("✓ cevaplandı • * işaretli",color=muted,fontSize=10.sp)}}
                if(wide)Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Column(Modifier.weight(2f).fillMaxHeight().verticalScroll(rememberScrollState())){questionPanel()};Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())){navigator()}}
                else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){questionPanel();navigator()}
            }
        }
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Sınavı bitir")},text={Text("Cevapların değerlendirilecek ve sonuç kaydedilecek.")},confirmButton={TextButton(onClick={finish()}){Text("Bitir")}},dismissButton={TextButton(onClick={confirm=false}){Text("Devam et")}})
}
