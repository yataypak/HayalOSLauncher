package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*

private val archiveGold=Color(0xFFE9C17B)
private val archiveInk=Color(0xFFF5E6D0)
private val archiveMuted=Color(0xFFBDAA90)
internal data class HeritageEdition(val label:String,val url:String)
internal data class HeritageWork(val title:String,val author:String,val language:String,val category:String,val editions:List<HeritageEdition>,val nativeId:Int=0,val nativeLang:String="en")
private fun ed(label:String,url:String)=HeritageEdition(label,url)
private val heritage=listOf(
    HeritageWork("Kur’an-ı Kerim","Tanzil • Diyanet","Arapça","İslam",listOf(ed("Arapça asıl • Diyanet","https://kuran.diyanet.gov.tr/"),ed("Türkçe meal ve tefsir • Diyanet","https://kuran.diyanet.gov.tr/tefsir"),ed("Elmalılı ve diğer meal seçenekleri • Tanzil","https://tanzil.net/trans/"),ed("Elmalılı özgün meal • Vikikaynak","https://tr.wikisource.org/wiki/Kur%27an"),ed("Kur’an okuma ve tilavet","https://tanzil.net/"))),
    HeritageWork("Hadis ve siyer","Diyanet Dijital","Arapça / Türkçe","İslam",listOf(ed("Hadis kitapları ve siyer • yayıncı arşivi","https://dijital.diyanet.gov.tr/"),ed("İlahi Hadisler • Hasan Hüsnü Erdem","https://dijital.diyanet.gov.tr/Kitaplik/hadis-ve-siyer/ilahi-hadisler?id=380"),ed("Hadislerle Adım Adım Hacca","https://dijital.diyanet.gov.tr/Kitaplik/ilmihal-fikih/hadislerle-adim-adim-hacca?id=6554"))),
    HeritageWork("Mesnevî-i Ma'nevî","Mevlânâ Celâleddîn-i Rûmî","Farsça","Tasavvuf",listOf(ed("Türkçe çeviri • Derya Örs, Hicabi Kırlangıç (YEK)","https://ekitap.yek.gov.tr/Uploads/ProductsFiles/_55.%20Mesnevi%20%C5%9Eerif.pdf"),ed("Farsça yazma nüsha ve çeviri • kütüphane kaydı","https://kutuphane.ttk.gov.tr/details?detailType=modal&id=585646&materialType=KT&query=Dil."))),
    HeritageWork("Tevrat / Tanah","İbrani kutsal metinleri","İbranice / Aramice","Yahudilik",listOf(ed("İbranice özgün metin • Sefaria","https://www.sefaria.org/Genesis"),ed("Türkçe Eski Ahit çevirileri • Kutsal Kitap","https://www.bible.com/tr/languages/tur"))),
    HeritageWork("Zebur / Mezmurlar","Mezmurlar kitabı","İbranice","Yahudilik",listOf(ed("İbranice metin • Sefaria","https://www.sefaria.org/Psalms"),ed("Türkçe Mezmurlar • Kutsal Kitap çevirileri","https://www.bible.com/tr/languages/tur"))),
    HeritageWork("İncil / Yeni Ahit","Yeni Ahit kitapları","Koine Yunancası","Hristiyanlık",listOf(ed("Yunanca nüshalar ve dil seçenekleri","https://www.bible.com/tr/versions"),ed("Türkçe Kutsal Kitap • Yeni Çeviri 2001/2008","https://www.bible.com/tr/versions/170"),ed("Türkçe eski ve yeni çeviriler","https://www.bible.com/tr/languages/tur"))),
    HeritageWork("Budist erken metinleri","SuttaCentral","Pali / Sanskritçe / Çince","Budizm",listOf(ed("Özgün metinler ve mevcut çeviriler","https://suttacentral.net/"),ed("Yayımlanmış çeviri baskıları","https://suttacentral.net/edition/"))),
    HeritageWork("Dao De Jing","Laozi","Klasik Çince","Doğu düşüncesi",listOf(ed("Çince özgün metin ve çeviri • Chinese Text Project","https://ctext.org/dao-de-jing"))),
    HeritageWork("Vedalar, Upanişadlar ve Bhagavad Gita","Hint kutsal metinleri","Sanskritçe","Hinduizm",listOf(ed("Gutenberg arşivinde özgün/çeviri baskıları ara","https://www.gutenberg.org/ebooks/search/?query=Veda+Upanishad+Bhagavad+Gita"))),
    HeritageWork("Avesta","Zerdüştî kutsal metinleri","Avestaca","Zerdüştlük",listOf(ed("Gutenberg arşivinde Avesta baskıları","https://www.gutenberg.org/ebooks/search/?query=Avesta"))),
    HeritageWork("Gılgamış ve Sümer edebiyatı","Mezopotamya tabletleri","Sümerce / Akadca","Antik Mezopotamya",listOf(ed("Sümerce metinler ve bilimsel çeviriler • Oxford ETCSL","https://etcsl.orinst.ox.ac.uk/"),ed("Türkçe Gılgamış • Sait Maden çevirisi (ücretli baskı)","https://www.iskultur.com.tr/gilgamis-destani.aspx"),ed("Türkçe Gılgamış Hikâyeleri • Adalı / Görgü (ücretli baskı)","https://www.iskultur.com.tr/gilgamis-hikayeleri.aspx"))),
    HeritageWork("İlyada","Homeros","Eski Yunanca","Antik Yunan",listOf(ed("Yunanca özgün metin • Perseus","https://www.perseus.tufts.edu/hopper/"),ed("Türkçe çeviri • İş Kültür (ücretli baskı)","https://www.iskultur.com.tr/ilyada.aspx"),ed("İngilizce çeviri • Gutenberg","https://www.gutenberg.org/ebooks/2199")),2199),
    HeritageWork("Odysseia","Homeros","Eski Yunanca","Antik Yunan",listOf(ed("Yunanca metinler • Perseus","https://www.perseus.tufts.edu/hopper/"),ed("Gutenberg Homeros baskıları","https://www.gutenberg.org/ebooks/author/705"))),
    HeritageWork("Devlet","Platon","Eski Yunanca","Antik Yunan",listOf(ed("Yunanca metin • Perseus","https://www.perseus.tufts.edu/hopper/"),ed("İngilizce çeviri • Benjamin Jowett","https://www.gutenberg.org/ebooks/150"),ed("Türkçe baskı ara • İş Kültür","https://www.iskultur.com.tr/")),150),
    HeritageWork("Kendime Düşünceler","Marcus Aurelius","Eski Yunanca","Antik Roma",listOf(ed("Özgün metinler • Perseus","https://www.perseus.tufts.edu/hopper/"),ed("İngilizce çeviri • Gutenberg","https://www.gutenberg.org/ebooks/2680"),ed("Türkçe baskı ara • İş Kültür","https://www.iskultur.com.tr/")),2680),
    HeritageWork("Herodotos, Aristoteles, Seneca, Cicero ve klasikler","Perseus Digital Library","Yunanca / Latince","Antik dünya",listOf(ed("Özgün Yunan ve Latin metinleri","https://www.perseus.tufts.edu/hopper/"))),
    HeritageWork("Dîvân-ı Yunus Emre","Yunus Emre","Eski Anadolu Türkçesi","Şiir ve tasavvuf",listOf(ed("Şiir arşivi • Vikikaynak","https://tr.wikisource.org/wiki/Kategori:Yunus_Emre"),ed("Eski harfli Türkçe nüsha • TBMM","https://acikerisim.tbmm.gov.tr/items/87b00923-20d0-4030-93b9-a2d8e43c3a8d"),ed("Dîvân yazma nüshası • YEK","https://portal.yek.gov.tr/works/detail/730555"),ed("Yunus Emre hakkında sesli kitap • Diyanet","https://dijital.diyanet.gov.tr/Dinle/sesli-kitaplar/yunus-emre-sesli-kitap?id=6071"))),
    HeritageWork("Safahat","Mehmed Âkif Ersoy","Türkçe","Şiir ve tasavvuf",listOf(ed("Tarihî baskı • TTK katalog kaydı","https://kutuphane.ttk.gov.tr/details?id=627738&materialType=KT&query=Ersoy%2C+Mehmet+Akif"),ed("Eser ve bibliyografya • TDV","https://islamansiklopedisi.org.tr/safahat"))),
    HeritageWork("İlahi Komedya • Cehennem","Dante Alighieri","İtalyanca","Şiir ve destan",listOf(ed("İtalyanca özgün metin • Gutenberg","https://www.gutenberg.org/ebooks/997"),ed("İngilizce çeviri • Gutenberg","https://www.gutenberg.org/ebooks/1008")),997,"it")
)
internal val hayBookHeritageDownloads=listOf(
    HayBookCatalog(10,"Kutsal Kitap • King James (Eski ve Yeni Ahit)","King James çevirisi","Din ve düşünce","en",1611),
    HayBookCatalog(2017,"Dhammapada","F. Max Müller çevirisi","Din ve düşünce","en",1881),
    HayBookCatalog(2388,"Bhagavad Gita • The Song Celestial","Edwin Arnold çevirisi","Din ve düşünce","en",1885),
    HayBookCatalog(216,"Dao De Jing","Laozi • James Legge çevirisi","Din ve düşünce","en",1891),
    HayBookCatalog(12894,"Doğunun Kutsal Kitapları • Seçmeler","Epiphanius Wilson ve diğerleri","Din ve düşünce","en"),
    HayBookCatalog(3330,"Konfüçyüs’ün Konuşmaları","Konfüçyüs • İngilizce çeviri","Felsefe","en"),
    HayBookCatalog(2707,"Herodotos Tarihi • Cilt 1","Herodotos • İngilizce çeviri","Tarih ve biyografi","en"),
    HayBookCatalog(2199,"İlyada","Homeros • İngilizce çeviri","Tarih ve biyografi","en"),
    HayBookCatalog(150,"Devlet","Platon • İngilizce çeviri","Felsefe","en"),
    HayBookCatalog(2680,"Kendime Düşünceler","Marcus Aurelius • İngilizce çeviri","Felsefe","en")
)
private fun archiveOpen(ctx:Context,url:String,failed:()->Unit){runCatching{require(Uri.parse(url).scheme=="https");ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{failed()}}
@Composable internal fun HayBookHeritage(poetry:Boolean,onDownload:(HayBookCatalog)->Unit,onQuran:()->Unit,onMeal:()->Unit){
    val ctx=LocalContext.current
    var query by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableStateOf("Tümü")}
    var message by remember{mutableStateOf("")}
    var poems by remember{mutableStateOf<List<HayBookCatalog>>(emptyList())}
    var page by rememberSaveable{mutableIntStateOf(0)}
    LaunchedEffect(poetry){if(poetry){try{poems=withContext(Dispatchers.IO){HayBookDiscovery.bundled(ctx).filter{it.category=="Şiir ve tiyatro"}}}catch(c:CancellationException){throw c}catch(e:Exception){message="Şiir kataloğu okunamadı."}}}
    Text(if(poetry)"Şiir ve Edebiyat Arşivi" else "Dinî ve Antik Eserler",color=archiveGold,fontSize=18.sp,fontWeight=FontWeight.Bold)
    Text("Özgün dil, çeviri/meal, çevirmen ve kaynak ayrı belirtilir. Ücretli baskılar yayıncıda açılır; her eser için ücretsiz Türkçe çeviri mevcut değildir.",color=archiveMuted,fontSize=11.sp)
    OutlinedTextField(query,{query=it.take(100);page=0},singleLine=true,modifier=Modifier.fillMaxWidth(),label={Text("Eser veya yazar ara")},textStyle=TextStyle(color=archiveInk,fontSize=12.sp))
    if(!poetry){
        Text("HayBook içinde indirilebilir tam eserler ve seçmeler",color=archiveGold,fontSize=16.sp,fontWeight=FontWeight.Bold)
        BookKey("Kur’an-ı Kerim • Arapça asıl",Icons.Rounded.Download,Modifier.fillMaxWidth(),action=onQuran)
        BookKey("Elmalılı • Türkçe meal",Icons.Rounded.Download,Modifier.fillMaxWidth(),action=onMeal)
        hayBookHeritageDownloads.filter{query.isBlank()||(it.title+" "+it.author).contains(query,true)}.forEach{v->
            BookKey(v.title+" • İngilizce • İndir / oku",Icons.Rounded.Download,Modifier.fillMaxWidth()){onDownload(v)}
        }
    }
    val list=heritage.filter{!poetry||it.category.startsWith("Şiir")||it.category=="Tasavvuf"}
    (listOf("Tümü")+list.map{it.category}.distinct()).chunked(2).forEach{r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){r.forEach{v->BookKey(v,Icons.Rounded.MenuBook,Modifier.weight(1f),category==v){category=v;page=0}}}}
    list.filter{(category=="Tümü"||it.category==category)&&(query.isBlank()||(it.title+" "+it.author).contains(query,true))}.forEach{work->
        BookPanel(Modifier.fillMaxWidth()){
            Text(work.title,color=archiveGold,fontSize=15.sp,fontWeight=FontWeight.Bold)
            Text(work.author+" • Özgün dil: "+work.language,color=archiveMuted,fontSize=11.sp)
            if(work.title=="Kur’an-ı Kerim"){BookKey("Arapça aslı indir ve oku • Tanzil",Icons.Rounded.Download,Modifier.fillMaxWidth(),action=onQuran);BookKey("Elmalılı Türkçe meali indir ve oku",Icons.Rounded.Download,Modifier.fillMaxWidth(),action=onMeal)}
            if(work.nativeId>0)BookKey("HayBook'ta indir • "+if(work.nativeLang=="it")"İtalyanca asıl" else "İngilizce çeviri",Icons.Rounded.Download,Modifier.fillMaxWidth()){onDownload(HayBookCatalog(work.nativeId,work.title,work.author,work.category,work.nativeLang))}
            if(work.nativeId==0&&work.title!="Kur’an-ı Kerim")Text("Bu kayıt için tüm baskıların indirilebilir lisanslı metni henüz doğrulanmadı.",color=archiveMuted,fontSize=11.sp)
        }
    }
    if(poetry){
        Text("Şiir ve tiyatro • ücretsiz dünya klasikleri",color=archiveGold,fontSize=15.sp)
        val filtered=poems.filter{query.isBlank()||(it.title+" "+it.author).contains(query,true)}
        val maxPage=((filtered.size-1)/10).coerceAtLeast(0)
        filtered.drop(page*10).take(10).forEach{v->BookKey(v.title+" • "+v.author+" • "+v.language.uppercase(),Icons.Rounded.Download,Modifier.fillMaxWidth()){onDownload(v)}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f)){page=(page-1).coerceAtLeast(0)};BookKey("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){page=(page+1).coerceAtMost(maxPage)}}
        BookKey("Amatör ve klasik şairler • Antoloji.com",Icons.Rounded.Public,Modifier.fillMaxWidth()){archiveOpen(ctx,"https://www.antoloji.com/"){message="Kaynak açılamadı."}}
    }
    if(message.isNotBlank())Text(message,color=archiveMuted,fontSize=12.sp)
}

@Composable internal fun HayBookWriter(onRead:(HayBookRecord)->Unit,onImport:()->Unit){
    val ctx=LocalContext.current;val scope=rememberCoroutineScope()
    val prefs=remember{ctx.getSharedPreferences("haybook_writer",Context.MODE_PRIVATE)}
    var title by rememberSaveable{mutableStateOf(prefs.getString("title","").orEmpty())}
    var author by rememberSaveable{mutableStateOf(prefs.getString("author","").orEmpty())}
    var kind by rememberSaveable{mutableStateOf(prefs.getString("kind","Şiir").orEmpty())}
    var body by remember{mutableStateOf(prefs.getString("body","").orEmpty())}
    var rights by rememberSaveable{mutableStateOf(false)}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    var works by remember{mutableStateOf<List<HayBookRecord>>(emptyList())}
    LaunchedEffect(Unit){works=withContext(Dispatchers.IO){HayBookLibrary.books(ctx).filter{it.origin.startsWith("HayBook Yazar")}}}
    LaunchedEffect(title,author,kind,body){delay(450);prefs.edit().putString("title",title).putString("author",author).putString("kind",kind).putString("body",body).apply()}
    Text("HayBook • Yazar ve Şair Stüdyosu",color=archiveGold,fontSize=18.sp,fontWeight=FontWeight.Bold)
    Text("Kendi şiirini, hikâyeni veya kitabını oluştur. Taslaklar cihazda kalır; herkese açık yayın veya ödeme sistemi değildir.",color=archiveMuted,fontSize=11.sp)
    listOf("Şiir","Hikâye","Roman","Eğitici","Diğer").chunked(2).forEach{r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){r.forEach{v->BookKey(v,Icons.Rounded.Edit,Modifier.weight(1f),kind==v){kind=v}}}}
    OutlinedTextField(title,{title=it.take(160)},singleLine=true,modifier=Modifier.fillMaxWidth(),label={Text("Eser adı")})
    OutlinedTextField(author,{author=it.take(100)},singleLine=true,modifier=Modifier.fillMaxWidth(),label={Text("Yazar / mahlas")})
    OutlinedTextField(body,{body=it.take(100000)},modifier=Modifier.fillMaxWidth().heightIn(min=150.dp,max=320.dp),label={Text("Eser metni • dizeleri ve paragrafları korur")})
    Text(body.length.toString()+" karakter • Yerel taslak",color=archiveMuted,fontSize=11.sp)
    BookKey("Taslağı kaydet",Icons.Rounded.Save,Modifier.fillMaxWidth()){prefs.edit().putString("title",title).putString("author",author).putString("kind",kind).putString("body",body).apply();message="Taslak kaydedildi."}
    BookKey(if(rights)"Eser benim / iznim var ✓" else "Eser benim / yayınlama iznim var",Icons.Rounded.CheckCircle,Modifier.fillMaxWidth(),rights){rights=!rights}
    BookKey("Kitap olarak oluştur ve oku",Icons.Rounded.MenuBook,Modifier.fillMaxWidth()){if(!busy){if(!rights||title.isBlank()||body.isBlank()){message="Eser adı, metin ve kullanım hakkı onayı gerekli."}else{busy=true;scope.launch{try{val record=withContext(Dispatchers.IO){HayBookLibrary.createAuthored(ctx,title,author,kind,body)};works=HayBookLibrary.books(ctx).filter{it.origin.startsWith("HayBook Yazar")};message="Kütüphaneye kaydedildi.";onRead(record)}catch(c:CancellationException){throw c}catch(e:Exception){message=e.message.orEmpty().ifBlank{"Eser kaydedilemedi."}}finally{busy=false}}}}}
    BookKey("Hazır kitabımı / şiir dosyamı ekle",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth(),action=onImport)
    Text("Eserlerim",color=archiveGold,fontSize=14.sp)
    works.forEach{v->BookPanel(Modifier.fillMaxWidth()){Text(v.title+" • "+v.author,color=archiveInk);BookKey("Oku / dinle",Icons.Rounded.MenuBook,Modifier.fillMaxWidth()){onRead(v)};BookKey("Yeni taslak olarak düzenle",Icons.Rounded.Edit,Modifier.fillMaxWidth()){scope.launch{try{val text=withContext(Dispatchers.IO){java.io.File(v.file).readText().take(100000)};title=v.title;author=v.author;kind=HayBookLibrary.tags(ctx,v.id).genre;body=text;rights=false;message="Düzenlenen eser yeni sürüm olarak kaydedilir."}catch(c:CancellationException){throw c}catch(e:Exception){message="Eser okunamadı."}}}}}
    BookKey("Şiir yayımla • Antoloji.com",Icons.Rounded.Public,Modifier.fillMaxWidth()){archiveOpen(ctx,"https://www.antoloji.com/"){message="Yayıncı açılamadı."}}
    BookKey("Kitap yayımla • Google Play Kitaplar",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){archiveOpen(ctx,"https://play.google.com/books/publish/"){message="Yayıncı açılamadı."}}
    Text("Kendi eserini telefona veya başka okuyucuya taşımak için mevcut HayBook aktarımını kullan. Dış yayıncıda hesap ve yayın koşulları ayrıca geçerlidir.",color=archiveMuted,fontSize=11.sp)
    if(message.isNotBlank())Text(message,color=archiveGold,fontSize=12.sp)
}
