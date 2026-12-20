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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONArray

internal data class ChildStory(val id:String,val title:String,val level:Int,val category:String,val age:String,val url:String,val author:String,val text:String)
internal val hayBookAges=listOf("Belirtilmemiş","0–3","4–6","7–9","10–12","13–17","18+")
internal val hayBookLanguages=listOf("Belirtilmemiş","Türkçe","İngilizce","Arapça","Almanca","Fransızca","İspanyolca","Diğer")
internal val hayBookGenres=listOf("Belirtilmemiş","Masal","Hikâye","Eğitici","Roman","Şiir","Tarih","Bilim","Din","Çizgi roman","Ders ve sınav","Sesli kitap","Diğer")
internal data class HayBookTags(val age:String="Belirtilmemiş",val language:String="Belirtilmemiş",val genre:String="Belirtilmemiş")
internal fun storyCatalog(ctx:Context):List<ChildStory>{
    val a=JSONArray(ctx.assets.open("haybook/turkish_children.json").bufferedReader().use{it.readText()})
    return (0 until a.length()).map{val j=a.getJSONObject(it);ChildStory(j.getString("id"),j.getString("title"),j.getInt("level"),j.getString("category"),j.getString("age"),j.getString("url"),j.optString("author"),j.optString("text"))}
}
private fun openBookSource(ctx:Context,url:String,onError:()->Unit){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}.onFailure{onError()}}
@Composable internal fun HayBookChildren(onRead:(ChildStory)->Unit){
    val ctx=LocalContext.current;var rows by remember{mutableStateOf<List<ChildStory>>(emptyList())};var age by rememberSaveable{mutableStateOf("Tümü")};var genre by rememberSaveable{mutableStateOf("Tümü")};var status by remember{mutableStateOf("")}
    LaunchedEffect(Unit){try{rows=withContext(Dispatchers.IO){storyCatalog(ctx)}}catch(c:CancellationException){throw c}catch(e:Exception){status="Çocuk kitaplığı okunamadı."}}
    Text("Türkçe çocuk kitaplığı • "+rows.size+" resimli hikâye kaynağı",color=Color(0xFFE9C17B),fontSize=15.sp)
    Text("Yaş aralıkları okuma seviyesine göre HayBook önerisidir; içerik uygunluğu garantisi değildir. Ebeveynler önceden inceleyebilir.",color=Color(0xFFBDAA90),fontSize=11.sp)
    (listOf("Tümü")+hayBookAges.drop(1).dropLast(1)).chunked(2).forEach{r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){r.forEach{v->BookKey(v,Icons.Rounded.Person,Modifier.weight(1f),age==v){age=v}}}}
    listOf("Tümü","Masal","Hikâye","Eğitici").chunked(2).forEach{r->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){r.forEach{v->BookKey(v,Icons.Rounded.MenuBook,Modifier.weight(1f),genre==v){genre=v}}}}
    val filtered=rows.filter{(age=="Tümü"||it.age==age)&&(genre=="Tümü"||it.category==genre)}
    Text(filtered.size.toString()+" içerik • Türkçe",color=Color(0xFFBDAA90),fontSize=11.sp)
    filtered.forEach{v->BookPanel(Modifier.fillMaxWidth()){
        Text(v.title,color=Color(0xFFF5E6D0),fontSize=14.sp);Text(v.age+" yaş önerisi • Seviye "+v.level+" • "+v.category,color=Color(0xFFBDAA90),fontSize=11.sp)
        if(v.text.isNotBlank())BookKey("HayBook'ta oku / dinle",Icons.Rounded.MenuBook,Modifier.fillMaxWidth()){onRead(v)}
        BookKey("Resimli kitap ve varsa ses • kaynak",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){openBookSource(ctx,v.url){status="Kaynak açılamadı."}}
    }}
    BookKey("TRT Çocuk Kitaplık • ücretsiz",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){openBookSource(ctx,"https://sso.trt.com.tr/trt-cocuk-kitaplik-uygulamasi"){status="Kaynak açılamadı."}}
    BookKey("Global Storybooks • Türkçe kitaplar",Icons.Rounded.Public,Modifier.fillMaxWidth()){openBookSource(ctx,"https://www.storybookscanada.ca/stories/tr/"){status="Kaynak açılamadı."}}
    if(status.isNotBlank())Text(status,color=Color(0xFFE9C17B))
}
@Composable internal fun HayBookStores(onImport:()->Unit){
    val ctx=LocalContext.current;var error by remember{mutableStateOf("")}
    Text("Ücretsiz, ödünç ve ücretli kitap kaynakları",color=Color(0xFFE9C17B),fontSize=16.sp)
    val sources=listOf(
        Triple("Kültür ve Turizm Bakanlığı • e-Kitap","Ücretsiz / ödünç","https://kygm.ktb.gov.tr/TR-1025/e-kitap.html"),
        Triple("Vikikaynak • Türkçe klasikler","Açık metinler","https://tr.wikisource.org/"),
        Triple("Özgür Yayınları","Açık erişim akademik kitaplar","https://www.ozguryayinlari.com/site/tr/open-access"),
        Triple("Google Play Kitaplar","Ücretli ve ücretsiz e-kitap","https://play.google.com/store/books"),
        Triple("Kobo Türkiye","E-kitap ve sesli kitap","https://www.kobo.com/tr/tr"),
        Triple("Kitapyurdu E-Kitap","Abonelik / yayıncı uygulaması","https://www.kitapyurdu.com/e-kitap"),
        Triple("Google Play Kitaplar İş Ortağı","Kendi kitabını yayımlama","https://play.google.com/books/publish/"))
    sources.forEach{(title,desc,url)->BookPanel(Modifier.fillMaxWidth()){Text(title,color=Color(0xFFF5E6D0),fontSize=14.sp);Text(desc,color=Color(0xFFBDAA90),fontSize=11.sp);BookKey("Yayıncı / mağaza",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){openBookSource(ctx,url){error="Mağaza açılamadı."}}}}
    BookKey("Kendi / satın aldığım DRM'siz kitabı ekle",Icons.Rounded.FolderOpen,Modifier.fillMaxWidth(),action=onImport)
    Text("Ödeme, abonelik ve DRM korumalı okuma sağlayıcının kendi sisteminde yapılır. HayBook ödeme almaz veya korumayı kaldırmaz. İzinli EPUB/PDF ve diğer desteklenen dosyaları içe aktarabilirsin.",color=Color(0xFFBDAA90),fontSize=11.sp)
    if(error.isNotBlank())Text(error,color=Color(0xFFE9C17B))
}
