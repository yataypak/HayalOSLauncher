package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*
import org.jsoup.Jsoup
import java.net.URL

internal data class DrivingSource(val title:String,val url:String,val category:String)
internal val hayDrivingArchive=listOf(
    DrivingSource("04.08.2018 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/04-agustos-2018-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavi-soru-ve-cevap-anahtarlari/icerik/336","Geçmiş sınav"),
    DrivingSource("21.04.2018 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/21-nisan-2018-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavi-soru-ve-cevap-anahtarlari/icerik/309","Geçmiş sınav"),
    DrivingSource("10.02.2018 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/10-subat-2018-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavi-soru-ve-cevap-anahtarlari/icerik/303","Geçmiş sınav"),
    DrivingSource("23.12.2017 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/23-aralik-2017-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtari/icerik/294","Geçmiş sınav"),
    DrivingSource("07.10.2017 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/genel-mudurlugumuzce-07102017-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtarlari/icerik/279","Geçmiş sınav"),
    DrivingSource("29.07.2017 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/genel-mudurlugumuzce-29-temmuz-2017-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtarlari/icerik/272","Geçmiş sınav"),
    DrivingSource("20.05.2017 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/genel-mudurlugumuzce-20-mayis-2017-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtarlari/icerik/247","Geçmiş sınav"),
    DrivingSource("11.02.2017 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/genel-mudurlugumuzce-11-subat-2017-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtarlari/icerik/218","Geçmiş sınav"),
    DrivingSource("17.12.2016 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/17-aralik-2016-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapcigi-ve-cevap-anahtarlari/icerik/211","Geçmiş sınav"),
    DrivingSource("08.10.2016 • MEB yazılı sınavı","https://odsgm.meb.gov.tr/www/genel-mudurlugumuzce-08102016-tarihinde-yapilan-motorlu-tasit-surucu-kursiyerleri-sinavinin-soru-kitapciklari-ve-cevap-anahtarlari/icerik/179","Geçmiş sınav")
)
internal val hayDrivingBooks=listOf(
    DrivingSource("MEB • 2026 güncel başvuru ve uygulama kılavuzu","https://www.meb.gov.tr/meb_iys_dosyalar/2026_07/6a6b50c06daf3993652350_MTSK_e-Sinav_Kilavuzu_2026.pdf","Kılavuz"),
    DrivingSource("MEB • Trafik ve çevre, trafik adabı, ilk yardım ve direksiyon programları","https://ookgm.meb.gov.tr/www/motorlu-tasit-suruculeri-kursu-programlari/icerik/314","Ders programları"),
    DrivingSource("MEB • Araç tekniği dersi programı","https://ookgm.meb.gov.tr/meb_iys_dosyalar/2020_01/27160347_2020_1_Motorlu_TaYYt_Suruculeri_Kursu_Arac_TekniYi_Dersi_ProgramY.pdf","Ders programları"),
    DrivingSource("MEB • Trafik Adabı","https://ookgm.meb.gov.tr/meb_iys_dosyalar/2018_10/22101005_trafikte_adap_kapak_ve_iy_ekli.pdf","Trafik adabı"),
    DrivingSource("Sağlık Bakanlığı • İlk Yardım Eğitim Kitabı","https://acilafet.saglik.gov.tr/TR-106276/ilk-yardim-egitim-kitabi.html","İlk yardım"),
    DrivingSource("Sağlık Bakanlığı • İlk Yardım Cep Kitabı (03.12.2026)","https://acilafet.saglik.gov.tr/TR-128774/ilk-yardim-cep-kitabi.html","İlk yardım"),
    DrivingSource("Sağlık Bakanlığı • İlk Yardım Beceri Rehberi (02.12.2026)","https://acilafet.saglik.gov.tr/TR-127109/ilk--yardim-uygulamalari-ogrenim-ve-beceri-rehberi.html","İlk yardım"),
    DrivingSource("Sağlık Bakanlığı • 2024 eğitim kitabı ve beceri rehberi","https://tunceliism.saglik.gov.tr/TR-330333/ilkyardim-egitim-kitabi-ve-rehberi.html","İlk yardım"),
    DrivingSource("KGM • Trafik işaretleri el kitabı","https://kgm.gov.tr/SiteCollectionDocuments/KGMdocuments/Trafik/IsaretlerElKitabi/TrafikIsaretleriElKitabi2015.pdf","Trafik işaretleri"),
    DrivingSource("KGM • Düşey işaret levhaları","https://www.kgm.gov.tr/SiteCollectionDocuments/KGMdocuments/Trafik/IsaretlerElKitabi/duseyisaretleme.pdf","Trafik işaretleri"),
    DrivingSource("KGM • Yayınlar ve güncel standartlar","https://www.kgm.gov.tr/Sayfalar/KGM/SiteTr/Yayinlar/Yayinlar.aspx","Trafik işaretleri"),
    DrivingSource("MEB • Mart 2026 e-sınav örnekleri duyurusu","https://tuzla.meb.gov.tr/www/motorlu-tasit-surucu-kursiyerlerine-yonelik-hazirlanan-e-sinav-ornek-sorulari-ve-deneme-uygulamasi/icerik/3004/","Güncel duyurular")
)
private val liveTests=listOf(
    DrivingSource("MEB 1. e-Sınav örnekleri","https://esinavdeneme.meb.gov.tr/test1.aspx","Resmî örnek"),
    DrivingSource("MEB 2. e-Sınav örnekleri","https://esinavdeneme.meb.gov.tr/test2.aspx","Resmî örnek"),
    DrivingSource("MEB 3. deneme • işitme engelliler","https://esinavdeneme.meb.gov.tr/","Resmî örnek")
)
private val officialKeys=listOf(
    DrivingSource("MEB 1. deneme • cevap anahtarı","https://odsgm.meb.gov.tr/meb_iys_dosyalar/2023_01/30140047_e_sinav_ca.pdf","Cevap anahtarı"),
    DrivingSource("MEB 2. deneme • cevap anahtarı","https://cdn.eba.gov.tr/yardimcikaynaklar/2026/01/mtskdeneme/mtskdeneme2_2.pdf","Cevap anahtarı"),
    DrivingSource("MEB 3. deneme • cevap anahtarı","https://odsgm.meb.gov.tr/meb_iys_dosyalar/2026_10/6ad09d1649c72574846131_MTSK_%C4%B0%C5%9E%C4%B0TME_ENGELL%C4%B0_DENEME3_CEVAP_ANAHTARI.pdf","Cevap anahtarı")
)
internal fun drivingOfficialUrl(address:String):Boolean=runCatching{
    val u=java.net.URI(address);val host=u.host.orEmpty().lowercase(java.util.Locale.ROOT)
    u.scheme=="https"&&u.userInfo==null&&(u.port==-1||u.port==443)&&listOf("meb.gov.tr","eba.gov.tr","saglik.gov.tr","kgm.gov.tr").any{host==it||host.endsWith("."+it)}
}.getOrDefault(false)
private fun openDriving(ctx:Context,url:String):Boolean=drivingOfficialUrl(url)&&runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)));true}.getOrDefault(false)
internal fun drivingDocuments(source:DrivingSource):List<DrivingSource>{
    require(drivingOfficialUrl(source.url))
    val response=Jsoup.connect(source.url).timeout(12000).maxBodySize(2_000_000).followRedirects(false).userAgent("HayalOS HayBook/1.0").execute()
    val page=response.parse()
    return page.select("a[href]").mapNotNull{a->
        val url=a.absUrl("href");val label=a.text().trim()
        if(drivingOfficialUrl(url)&&runCatching{URL(url).path.endsWith(".pdf",true)}.getOrDefault(false)&&label.isNotBlank())
            DrivingSource(source.title+" • "+label.take(120),url,source.category)
        else null
    }.distinctBy{it.url}.take(24)
}
@Composable internal fun HayDrivingResources(onPdf:(DrivingSource)->Unit){
    val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    val gold=Color(0xFFE9C17B);val muted=Color(0xFFBDAA90)
    var tab by remember{mutableIntStateOf(0)}
    var lessonVideo by remember{mutableStateOf<DrivingSource?>(null)}
    var selected by remember{mutableStateOf<DrivingSource?>(null)}
    var docs by remember{mutableStateOf<List<DrivingSource>>(emptyList())}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    fun open(url:String){if(!openDriving(ctx,url))message="Bu cihazda bağlantı açılamadı."}
    fun expand(source:DrivingSource){
        selected=source;docs=emptyList();message="";busy=true
        scope.launch{try{docs=withContext(Dispatchers.IO){drivingDocuments(source)};if(docs.isEmpty())message="Doğrudan PDF bulunamadı. Resmî sayfayı aç."}catch(c:CancellationException){throw c}catch(e:Exception){message="Belgeler alınamadı. Resmî sayfayı aç."}finally{busy=false}}
    }
    BookPanel(Modifier.fillMaxWidth()){
        Text("Ehliyet • Resmî kaynak kütüphanesi",color=gold,fontSize=19.sp,fontWeight=FontWeight.Bold)
        Text("MEB 2026 kılavuzuna göre güncel gerçek e-sınav soru ve cevapları yayımlanmaz. Aşağıdaki 10 tarih, yayımlanmış eski yazılı sınav arşividir.",color=muted,fontSize=12.sp)
        listOf("Son 10 yayımlanmış sınav","Güncel e-sınav ve cevaplar","Ücretsiz ders kaynakları","Resmî sonuç sorgulama","Eğitim videoları").forEachIndexed{i,title->
            BookKey(title,Icons.Rounded.MenuBook,Modifier.fillMaxWidth(),tab==i){if(!busy){tab=i;selected=null;docs=emptyList();message=""}}
        }
        when(tab){
            0,2->{
                if(tab==0)Text("Tarih sırası • soru kitapçığı ve cevap anahtarı",color=gold,fontSize=13.sp)
                val rows=if(tab==0)hayDrivingArchive else hayDrivingBooks
                rows.forEach{source->
                    Text(source.category+" • "+source.title,color=gold,fontSize=12.sp)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        BookKey("Resmî kaynak",Icons.Rounded.OpenInNew,Modifier.weight(1f)){open(source.url)}
                        if(drivingOfficialUrl(source.url)){
                            if(source.url.endsWith(".pdf",true))BookKey("HayBook'ta oku",Icons.Rounded.MenuBook,Modifier.weight(1f)){onPdf(source)}
                            else BookKey("PDF'leri göster",Icons.Rounded.FolderOpen,Modifier.weight(1f)){if(!busy)expand(source)}
                        }
                    }
                }
                selected?.let{s->
                    Text(s.title,color=gold,fontWeight=FontWeight.Bold)
                    if(busy)Text("Resmî bağlantılar okunuyor…",color=muted)
                    docs.forEach{doc->BookKey(doc.title,Icons.Rounded.PictureAsPdf,Modifier.fillMaxWidth()){onPdf(doc)}}
                }
                Text("Eski sınavlarda mevzuat ve uygulamalar değişmiş olabilir. Güncel kılavuzu esas alın. KGM PDF kitapları da HayBook okuyucusunda açılabilir.",color=muted,fontSize=11.sp)
            }
            1->{
                Text("Resmî deneme ekranları ve ayrı cevap anahtarları",color=gold,fontSize=13.sp)
                liveTests.forEachIndexed{i,test->
                    BookKey(test.title,Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){open(test.url)}
                    BookKey(officialKeys[i].title,Icons.Rounded.PictureAsPdf,Modifier.fillMaxWidth()){onPdf(officialKeys[i])}
                }
                BookKey("MEB güncel deneme duyurusu",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){open("https://odsgm.meb.gov.tr/www/motorlu-tasit-surucu-kursiyerleri-icin-e-sinav-denemesi-yayimlandi/icerik/760")}
            }
            4->{
                val videos=listOf(DrivingSource("MEB • B sınıfı direksiyon uygulaması","https://ookgm.meb.gov.tr/video/k_B_sinifi_yeni.mp4","Eğitim videosu"),DrivingSource("MEB • Motosiklet uygulaması","https://ookgm.meb.gov.tr/video/motor_b.mp4","Eğitim videosu"),DrivingSource("MEB • Römorklu araç uygulaması","https://ookgm.meb.gov.tr/video/R%C3%B6morklu_Araclar_Sinav_Yapimi_rev2_b.mp4","Eğitim videosu"))
                videos.forEach{v->BookKey(v.title,Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){lessonVideo=v}}
                lessonVideo?.let{v->Text(v.title,color=gold,fontSize=14.sp);key(v.url){HayExamMedia(HayExamQuestion(v.url,"Ehliyet","Eğitim","Direksiyon",v.title,listOf(""),0,"","MEB",videoUrl=v.url),true,{})};BookKey("Videoyu kapat",Icons.Rounded.Close,Modifier.fillMaxWidth()){lessonVideo=null}}
                Text("MEB tarafından yayımlanan eğitim bağlantılarıdır. Video bağlantısı veya cihaz oynatıcısı çalışmazsa kaynak sayfası kullanılabilir.",color=muted,fontSize=11.sp)
                BookKey("MEB eğitim video kaynakları",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){open("https://cankaya.meb.gov.tr/www/mtsk-ve-src-sinavlari-uygulma-videolari/icerik/1601")}
            }
            3->{
                BookKey("MEB • Kendi e-sınav sonucunu sorgula",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){open("https://esinav.meb.gov.tr/")}
                Text("Kişisel gerçek sınav sonuçları yalnızca yetkili MEB ekranında sorgulanır. HayBook kimlik bilgisi toplamaz. Yerel deneme sonuçları aşağıdaki geçmişte saklanır.",color=muted,fontSize=12.sp)
            }
        }
        if(message.isNotBlank())Text(message,color=muted,fontSize=12.sp)
    }
}
