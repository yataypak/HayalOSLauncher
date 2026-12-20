package com.hayalos.launcher
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.*

@Composable internal fun HayBookCatalogShelf(wide:Boolean,books:List<HayBookRecord>,onDownload:(HayBookCatalog)->Unit){
    val ctx=LocalContext.current;val gold=Color(0xFFE9C17B);val ink=Color(0xFFF5E6D0);val muted=Color(0xFFBDAA90)
    var local by remember{mutableStateOf<List<HayBookCatalog>>(emptyList())}
    var online by remember{mutableStateOf<List<HayBookCatalog>>(emptyList())}
    var remote by rememberSaveable{mutableStateOf(true)}
    var query by rememberSaveable{mutableStateOf("")}
    var submitted by rememberSaveable{mutableStateOf("")}
    var category by rememberSaveable{mutableStateOf("Tümü")}
    var lang by rememberSaveable{mutableStateOf("Türkçe")}
    var page by rememberSaveable{mutableIntStateOf(1)}
    var count by remember{mutableIntStateOf(0)}
    var refresh by remember{mutableIntStateOf(0)}
    var status by remember{mutableStateOf("")}
    LaunchedEffect(Unit){try{local=withContext(Dispatchers.IO){(hayBookCatalog+HayBookDiscovery.bundled(ctx)).distinctBy{it.id}}}catch(c:CancellationException){throw c}catch(e:Exception){local=hayBookCatalog;status=e.message.orEmpty()}}
    LaunchedEffect(remote,submitted,lang,page,refresh){if(remote){status="Katalog okunuyor…";online=emptyList();try{val result=withContext(Dispatchers.IO){HayBookDiscovery.online(submitted,lang,page)};online=result.first;count=result.second;status=if(online.isEmpty())"Bu sayfada indirilebilir metin bulunamadı." else ""}catch(c:CancellationException){throw c}catch(e:Exception){status="Çevrimiçi katalog açılamadı. "+e.message.orEmpty().take(100)}}}
    Text("Ücretsiz kitap keşfi • "+local.size+" yerel katalog kaydı",color=gold,fontSize=13.sp)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Hazır katalog",Icons.Rounded.LibraryBooks,Modifier.weight(1f),!remote){remote=false;page=1};BookKey("Çevrimiçi",Icons.Rounded.Public,Modifier.weight(1f),remote){remote=true;page=1}}
    OutlinedTextField(query,{query=it.take(120);if(!remote)page=1},singleLine=true,modifier=Modifier.fillMaxWidth(),label={Text("Kitap / yazar ara",fontSize=10.sp)},textStyle=TextStyle(color=ink,fontSize=12.sp))
    if(remote){listOf("Türkçe","Tümü","İngilizce","Arapça","Almanca","Fransızca","İspanyolca").forEach{v->BookKey(v,Icons.Rounded.Language,Modifier.fillMaxWidth(),v==lang){lang=v;page=1}};BookKey("Ara",Icons.Rounded.Search,Modifier.fillMaxWidth()){submitted=query.trim();page=1;refresh++};Text("Gutendex • sonuç: "+count,color=muted,fontSize=11.sp)}
    else {val categories=listOf("Tümü")+local.map{it.category}.distinct().sorted();categories.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){row.forEach{v->BookKey(v,Icons.Rounded.MenuBook,Modifier.weight(1f),category==v){category=v;page=1}}}}}
    val filtered=local.filter{(category=="Tümü"||it.category==category)&&(query.isBlank()||(it.title+" "+it.author).contains(query,true))}
    val pageSize=if(wide)12 else 16;val maxPages=if(remote)((count+31)/32).coerceAtLeast(1) else ((filtered.size+pageSize-1)/pageSize).coerceAtLeast(1)
    val shown=if(remote)online else filtered.drop((page-1)*pageSize).take(pageSize)
    Text((if(remote)"Çevrimiçi sonuçlar" else filtered.size.toString()+" kayıt")+" • Sayfa "+page+" / "+maxPages,color=muted,fontSize=11.sp)
    if(status.isNotBlank())Text(status,color=muted,fontSize=11.sp)
    shown.chunked(if(wide)3 else 4).forEach{row->Column(Modifier.fillMaxWidth().background(Color(0xFF3B2517),RoundedCornerShape(5.dp))){
        Row(Modifier.fillMaxWidth().padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){row.forEach{item->
            val installed=books.any{it.origin.substringBefore(" • ")=="Gutenberg #"+item.id}
            FocusBox(Modifier.weight(1f).height(if(wide)136.dp else 150.dp),RoundedCornerShape(4.dp),bareSurface=true,onClick={onDownload(item)}){focused->
                Column(Modifier.fillMaxSize().border(if(focused)2.dp else 1.dp,gold,RoundedCornerShape(4.dp)).padding(3.dp)){
                    AsyncImage(model="https://www.gutenberg.org/cache/epub/"+item.id+"/pg"+item.id+".cover.medium.jpg",contentDescription=item.title,modifier=Modifier.weight(1f).fillMaxWidth(),contentScale=ContentScale.Fit)
                    Text(item.title,color=ink,fontSize=10.sp,maxLines=2);Text(item.author,color=muted,fontSize=9.sp,maxLines=1)
                    Text((if(item.language=="tr")"TR" else item.language.uppercase())+" • "+if(installed)"Aç" else "İndir",color=gold,fontSize=9.sp)
                }
            }
        };repeat((if(wide)3 else 4)-row.size){Spacer(Modifier.weight(1f))}}
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.verticalGradient(listOf(Color(0xFFC1884B),Color(0xFF704420),Color(0xFF2D160C)))))
    }}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){BookKey("Önceki",Icons.Rounded.SkipPrevious,Modifier.weight(1f)){page=(page-1).coerceAtLeast(1)};BookKey("Sonraki",Icons.Rounded.SkipNext,Modifier.weight(1f)){page=(page+1).coerceAtMost(maxPages)}}
    Text("Kitaplar seçildiğinde indirilir. Gutenberg kamu malı durumu ABD'ye göredir; yerel telif koşullarını kontrol edin. Hazır katalog kategorileri başlık ve yazara göre eşleştirilmiştir.",color=muted,fontSize=10.sp)
    BookKey("Türkçe Vikikaynak arşivi",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){runCatching{ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://tr.wikisource.org/")))}}
}
