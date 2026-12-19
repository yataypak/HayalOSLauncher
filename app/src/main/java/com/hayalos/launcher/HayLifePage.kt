package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebChromeClient
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.hayalos.launcher.service.HayalNotificationListener
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class HayFeedSource(val id: String, val name: String, val url: String, val kind: String, val enabled: Boolean = true, val appPackage: String = "")
private data class HayFeedEntry(val id: String, val source: String, val title: String, val link: String, val description: String, val image: String, val date: String, val time: Long, val notificationKey: String = "", val appPackage: String = "", val mediaUrl: String = "")
private val feedKinds = listOf("Forumlar", "Videolar", "Sosyal", "Siteler")
private fun feedIcon(kind: String): ImageVector = when(kind) {
    "Forumlar" -> Icons.Rounded.Forum
    "Videolar" -> Icons.Rounded.PlayArrow
    "Sosyal" -> Icons.Rounded.People
    "Siteler" -> Icons.Rounded.Article
    else -> Icons.Rounded.Public
}

private object HayFeedStore {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("hayfeed_v1", Context.MODE_PRIVATE)
    fun sources(ctx: Context): List<HayFeedSource> = runCatching {
        val a = JSONArray(prefs(ctx).getString("sources", "[]"))
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { j ->
            HayFeedSource(j.getString("id"), j.getString("name"), j.getString("url"), j.optString("kind", "Siteler"), j.optBoolean("enabled", true), j.optString("appPackage"))
        } }
    }.getOrDefault(emptyList())
    fun saveSources(ctx: Context, sources: List<HayFeedSource>) {
        val a = JSONArray()
        sources.forEach { a.put(JSONObject().put("id",it.id).put("name",it.name).put("url",it.url).put("kind",it.kind).put("enabled",it.enabled).put("appPackage",it.appPackage)) }
        prefs(ctx).edit().putString("sources",a.toString()).apply()
    }
    fun set(ctx: Context,key: String) = prefs(ctx).getStringSet(key,emptySet()).orEmpty().toSet()
    fun saveSet(ctx: Context,key: String,value: Set<String>) { prefs(ctx).edit().putStringSet(key,value.toSet()).apply() }
    fun number(ctx: Context,key: String,default: Int) = prefs(ctx).getInt(key,default)
    fun saveNumber(ctx: Context,key: String,value: Int) { prefs(ctx).edit().putInt(key,value).apply() }
    fun string(ctx: Context,key: String) = prefs(ctx).getString(key,"").orEmpty()
    fun saveString(ctx: Context,key: String,value: String) { prefs(ctx).edit().putString(key,value).apply() }
    fun cached(ctx: Context,source: HayFeedSource): List<HayFeedEntry> = runCatching {
        val a = JSONArray(prefs(ctx).getString("cache_"+source.id,"[]"))
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { j ->
            HayFeedEntry(j.getString("id"),source.id,j.getString("title"),j.getString("link"),j.optString("description"),j.optString("image"),j.optString("date"),j.optLong("time"),mediaUrl=j.optString("mediaUrl"))
        } }
    }.getOrDefault(emptyList())
    fun cache(ctx: Context,source: HayFeedSource,items: List<HayFeedEntry>) {
        val a = JSONArray()
        items.take(200).forEach { a.put(JSONObject().put("id",it.id).put("title",it.title).put("link",it.link).put("description",it.description).put("image",it.image).put("date",it.date).put("time",it.time).put("mediaUrl",it.mediaUrl)) }
        prefs(ctx).edit().putString("cache_"+source.id,a.toString()).apply()
    }
    fun remove(ctx: Context,source: HayFeedSource) { prefs(ctx).edit().remove("cache_"+source.id).apply() }
}

private object HayFeedReader {
    private fun https(raw: String): URL {
        val u = URL(raw.trim())
        require(u.protocol.equals("https",true) && u.host.isNotBlank() && u.userInfo == null) { "Geçerli HTTPS akış adresi girin." }
        return u
    }
    fun normalize(raw: String): String {
        val v=raw.trim()
        if(v.matches(Regex("UC[A-Za-z0-9_-]{22}"))) return "https://www.youtube.com/feeds/videos.xml?channel_id="+v
        val u=https(v)
        if(u.host.lowercase() in setOf("youtube.com","www.youtube.com","m.youtube.com")) {
            val id=u.path.substringAfter("/channel/","").substringBefore('/')
            if(id.matches(Regex("UC[A-Za-z0-9_-]{22}"))) return "https://www.youtube.com/feeds/videos.xml?channel_id="+id
        }
        return u.toString()
    }
    private fun download(address: String): Pair<String,String> {
        var url=https(address)
        repeat(5) {
            val c=url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects=false
            c.connectTimeout=8000; c.readTimeout=10000
            c.setRequestProperty("User-Agent","HayalOS-HayFeed/1.0")
            c.setRequestProperty("Accept","application/rss+xml, application/atom+xml, application/xml, text/xml, text/html;q=0.8")
            try {
                val code=c.responseCode
                if(code in 300..399) {
                    val target=c.getHeaderField("Location") ?: error("Geçersiz yönlendirme")
                    url=https(URL(url,target).toString())
                } else {
                    require(code in 200..299) { "Kaynak HTTP "+code+" yanıtı verdi." }
                    val out=ByteArrayOutputStream()
                    c.inputStream.use { input ->
                        val buffer=ByteArray(8192)
                        while(true) {
                            val n=input.read(buffer); if(n<0) break
                            require(out.size()+n<=2*1024*1024) { "Akış boyutu sınırı aşıldı." }
                            out.write(buffer,0,n)
                        }
                    }
                    return url.toString() to out.toString("UTF-8")
                }
            } finally { c.disconnect() }
        }
        error("Çok fazla yönlendirme.")
    }
    private fun clean(value: String): String = android.text.Html.fromHtml(value.take(16000),android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
    private fun date(value: String): Long {
        return runCatching { java.time.Instant.parse(value).toEpochMilli() }.getOrElse {
            runCatching { java.time.ZonedDateTime.parse(value,java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrDefault(0L)
        }
    }
    private fun link(base: String,raw: String): String = runCatching { https(URL(URL(base),raw.trim()).toString()).toString() }.getOrDefault("")
    private fun parse(source: HayFeedSource,base: String,body: String): List<HayFeedEntry> {
        require(!body.contains("<!DOCTYPE",true) && !body.contains("<!ENTITY",true)) { "Güvensiz XML akışı." }
        val parser=Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true)
        parser.setInput(body.reader())
        val result=mutableListOf<HayFeedEntry>()
        var depth=-1; var title=""; var address=""; var desc=""; var image=""; var stamp=""; var guid=""; var media=""
        var field=""; var fieldDepth=-1; val value=StringBuilder(); var feed=false
        while(parser.eventType!=XmlPullParser.END_DOCUMENT && result.size<150) {
            when(parser.eventType) {
                XmlPullParser.START_TAG -> {
                    val tag=parser.name.lowercase()
                    if(parser.depth==1 && tag in setOf("rss","feed","rdf")) feed=true
                    if(depth<0 && tag in setOf("item","entry")) {
                        depth=parser.depth; title=""; address=""; desc=""; image=""; stamp=""; guid=""; media=""; field=""; fieldDepth=-1
                    } else if(depth>0) {
                        if(tag=="link" && parser.depth==depth+1) {
                            val rel=parser.getAttributeValue(null,"rel").orEmpty()
                            if(rel.isBlank() || rel=="alternate") parser.getAttributeValue(null,"href")?.let { address=it }
                        }
                        if(tag=="thumbnail" || tag=="enclosure" || (tag=="content" && parser.prefix=="media")) {
                            val type=parser.getAttributeValue(null,"type").orEmpty()
                            val medium=parser.getAttributeValue(null,"medium").orEmpty()
                            val mediaCandidate=parser.getAttributeValue(null,"url").orEmpty()
                            if((type.startsWith("video/") || type.startsWith("audio/") || type.contains("mpegurl",true) || medium=="video" || medium=="audio") && media.isBlank()) media=link(base,mediaCandidate).takeIf { mediaCandidate.isNotBlank() }.orEmpty()
                            if(tag=="thumbnail" || type.startsWith("image/") || parser.getAttributeValue(null,"medium")=="image")
                                parser.getAttributeValue(null,"url")?.let { if(image.isBlank()) image=it }
                        }
                        if(parser.depth==depth+1 && tag in setOf("title","link","description","summary","content","encoded","pubdate","published","updated","date","guid","id")) {
                            field=tag; fieldDepth=parser.depth; value.setLength(0)
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> if(fieldDepth>0 && value.length<16000) value.append(parser.text.take(16000-value.length))
                XmlPullParser.END_TAG -> {
                    if(parser.depth==fieldDepth) {
                        val v=value.toString().trim()
                        when(field) {
                            "title" -> title=clean(v)
                            "link" -> if(address.isBlank()) address=v
                            "description","summary","content","encoded" -> if(desc.isBlank()) desc=clean(v)
                            "pubdate","published","updated","date" -> if(stamp.isBlank() || field=="updated") stamp=v
                            "guid","id" -> guid=v
                        }
                        fieldDepth=-1; field=""
                    }
                    if(parser.depth==depth) {
                        val target=link(base,address.ifBlank { guid.takeIf { it.startsWith("https://",true) }.orEmpty() }).takeIf { address.isNotBlank() || guid.startsWith("https://",true) }.orEmpty()
                        if(title.isNotBlank() && target.isNotBlank()) result.add(HayFeedEntry(source.id+"|"+target,source.id,title.take(240),target,desc.take(12000),link(base,image).takeIf { image.isNotBlank() }.orEmpty(),stamp.take(100),date(stamp),mediaUrl=media))
                        depth=-1
                    }
                }
            }
            parser.next()
        }
        require(feed) { "RSS veya Atom akışı bulunamadı." }
        return result.distinctBy { it.id }
    }
    fun load(source: HayFeedSource): List<HayFeedEntry> {
        val (base,body)=download(normalize(source.url))
        if(!body.contains("<html",true) && !body.contains("<!doctype html",true)) return parse(source,base,body)
        // Standard RSS/Atom autodiscovery; no private page scraping or login bypass.
        val tags=Regex("<link\\b[^>]{1,2500}>",RegexOption.IGNORE_CASE).findAll(body)
        fun attr(tag: String,name: String): String = Regex("\\b"+name+"\\s*=\\s*[\"']([^\"']+)[\"']",RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1).orEmpty()
        val found=tags.map { it.value }.firstOrNull { attr(it,"rel").contains("alternate",true) && (attr(it,"type").contains("rss",true) || attr(it,"type").contains("atom",true)) }
            ?: error("Site RSS/Atom adresi yayınlamıyor. Doğrudan akış bağlantısı ekleyin.")
        val feed=link(base,attr(found,"href").replace("&amp;","&"))
        require(feed.isNotBlank()) { "Geçersiz akış bağlantısı." }
        val (resolved,xml)=download(feed)
        return parse(source,resolved,xml)
    }
}

@Composable
internal fun HayFeedPage(ui: UiCtx,onBack: () -> Unit) {
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var sources by remember { mutableStateOf(HayFeedStore.sources(ctx)) }
    var cached by remember { mutableStateOf(sources.associate { it.id to HayFeedStore.cached(ctx,it) }) }
    var saved by remember { mutableStateOf(HayFeedStore.set(ctx,"saved")) }
    var followed by remember { mutableStateOf(HayFeedStore.set(ctx,"followed")) }
    var read by remember { mutableStateOf(HayFeedStore.set(ctx,"read")) }
    var interval by remember { mutableIntStateOf(HayFeedStore.number(ctx,"interval",15)) }
    var density by remember { mutableIntStateOf(HayFeedStore.number(ctx,"density",3).coerceIn(2,6)) }
    var blocked by remember { mutableStateOf(HayFeedStore.string(ctx,"blocked")) }
    var interests by remember { mutableStateOf(HayFeedStore.string(ctx,"interests")) }
    var category by rememberSaveable { mutableStateOf("Tümü") }
    var mode by rememberSaveable { mutableStateOf("Yeni") }
    var query by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<Map<String,String>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<HayFeedSource?>(null) }
    var itemDialog by remember { mutableStateOf<HayFeedEntry?>(null) }
    var deleteSource by remember { mutableStateOf<HayFeedSource?>(null) }
    var appPicker by remember { mutableStateOf(false) }
    var appKind by remember { mutableStateOf("Sosyal") }
    var appQuery by remember { mutableStateOf("") }
    var appEntries by remember { mutableStateOf<Map<String,List<HayFeedEntry>>>(emptyMap()) }
    var appAccess by remember { mutableStateOf(false) }
    val installedApps=remember(appPicker) { if(appPicker) MediaCardFeedPreferences.installedApps(ctx) else emptyList() }
    fun toggle(key: String,id: String) {
        when(key) {
            "saved" -> { saved=if(id in saved) saved-id else saved+id; HayFeedStore.saveSet(ctx,key,saved) }
            "followed" -> { followed=if(id in followed) followed-id else followed+id; HayFeedStore.saveSet(ctx,key,followed) }
        }
    }
    fun openExternal(item: HayFeedEntry) {
        read=read+item.id; HayFeedStore.saveSet(ctx,"read",read)
        if(item.appPackage.isNotBlank()) {
            if(!HayalNotificationListener.openNotification(item.notificationKey)) launchPkg(ctx,item.appPackage)
            return
        }
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(item.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { android.widget.Toast.makeText(ctx,"Bağlantıyı açabilecek uygulama bulunamadı.",android.widget.Toast.LENGTH_SHORT).show() }
    }
    fun open(item: HayFeedEntry) {
        read=read+item.id; HayFeedStore.saveSet(ctx,"read",read)
        itemDialog=item
    }
    fun updateSources(next: List<HayFeedSource>) { sources=next; HayFeedStore.saveSources(ctx,next) }
    fun addSource(kind: String="Siteler") { editor=HayFeedSource(UUID.randomUUID().toString(),"","",kind) }
    LaunchedEffect(sources,interval,refresh) {
        if(sources.none { it.enabled && it.appPackage.isBlank() }) { loading=false; return@LaunchedEffect }
        do {
            loading=true
            try {
                // Each source has its own failure state; publish results as they arrive.
                coroutineScope {
                    val gate=kotlinx.coroutines.sync.Semaphore(3)
                    sources.filter { it.enabled && it.appPackage.isBlank() }.forEach { source ->
                        launch {
                            gate.acquire()
                            try {
                                status=status+(source.id to "Yenileniyor…")
                                val items=withContext(Dispatchers.IO) { HayFeedReader.load(source) }
                                val merged=(items+cached[source.id].orEmpty().filter { it.id in saved || it.id in followed }).distinctBy { it.id }.take(200)
                                cached=cached+(source.id to merged)
                                withContext(Dispatchers.IO) { HayFeedStore.cache(ctx,source,merged) }
                                status=status+(source.id to "${items.size} içerik • güncel")
                            } catch(cancel: CancellationException) { throw cancel }
                            catch(e: Exception) { status=status+(source.id to (e.message ?: "Kaynak alınamadı").take(160)) }
                            finally { gate.release() }
                        }
                    }
                }
            } finally { loading=false }
            if(interval==0) break
            delay(interval.coerceIn(5,120)*60_000L)
        } while(true)
    }
    LaunchedEffect(sources) {
        while(true) {
            appAccess=HayalNotificationListener.accessAllowed(ctx)
            val selected=sources.filter { it.enabled && it.appPackage.isNotBlank() }
            val notices=if(appAccess && selected.isNotEmpty()) HayalNotificationListener.items.toList() else emptyList()
            appEntries=selected.associate { source -> source.id to notices.filter { it.packageName==source.appPackage && !it.isMediaPlayback }.map { n ->
                HayFeedEntry(source.id+"|"+n.key+"|"+n.time,source.id,n.title,"",n.body,"","",n.time,n.key,n.packageName)
            } }
            delay(5000L)
        }
    }
    val sourceMap=sources.associateBy { it.id }
    val all=sources.filter { it.enabled }.flatMap { if(it.appPackage.isNotBlank()) appEntries[it.id].orEmpty() else cached[it.id].orEmpty() }.distinctBy { it.id }.sortedByDescending { it.time }
    val blockedWords=blocked.split(',').map { it.trim() }.filter { it.isNotBlank() }
    val interestWords=interests.split(',').map { it.trim() }.filter { it.isNotBlank() }
    val visible=all.filter { item ->
        val text=item.title+" "+item.description
        (category=="Tümü" || category=="Takip Ettiklerim" || sourceMap[item.source]?.kind==category) &&
        (category!="Takip Ettiklerim" || item.id in followed) &&
        (mode!="Kaydedilen" || item.id in saved) && (mode!="Okunmamış" || item.id !in read) &&
        (mode!="İlgi alanlarım" || interestWords.any { text.contains(it,true) }) &&
        (query.isBlank() || text.contains(query.trim(),true)) && blockedWords.none { text.contains(it,true) }
    }
    BackHandler { if(search) { search=false; query="" } else if(mode=="Ayarlar" || mode=="Kaynaklarım") mode="Yeni" else onBack() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact=maxWidth<720.dp
        val sideWidth=if(compact) 46.dp else 142.dp
        Row(Modifier.fillMaxSize().padding(5.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Column(Modifier.width(sideWidth).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).border(1.dp,hayalOutline(theme),RoundedCornerShape(12.dp)).padding(4.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                val nav=listOf("Yeni" to Icons.Rounded.AutoAwesome,"Okunmamış" to Icons.Rounded.MarkEmailUnread,"Kaydedilen" to Icons.Rounded.Bookmark,"İlgi alanlarım" to Icons.Rounded.Star,"Kaynaklarım" to Icons.Rounded.List,"Ayarlar" to Icons.Rounded.Settings)
                nav.forEach { (label,icon) ->
                    FocusBox(Modifier.fillMaxWidth().height(if(compact) 42.dp else 38.dp),RoundedCornerShape(8.dp),selected=mode==label,onClick={mode=label;category="Tümü";query=""}) { focused ->
                        Row(Modifier.fillMaxSize().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(compact) Arrangement.Center else Arrangement.Start) {
                            Icon(icon,label,tint=if(focused || mode==label) homeFocus(theme) else homeInk(theme),modifier=Modifier.size(19.dp))
                            if(!compact) { Spacer(Modifier.width(6.dp)); Text(label,color=homeInk(theme),fontSize=11.sp,maxLines=1) }
                        }
                    }
                }
                GlassButton(if(compact) "+" else "Kaynak ekle",Icons.Rounded.Add,Modifier.fillMaxWidth()) { mode="Kaynaklarım" }
                GlassButton(if(compact) "" else "Yenile",Icons.Rounded.Refresh,Modifier.fillMaxWidth()) { refresh++ }
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("HayFeed",color=homeInk(theme),fontSize=if(compact) 21.sp else 27.sp,fontWeight=FontWeight.Black)
                        Text("Kişisel akış merkezi • ${all.count { it.id !in read }} okunmamış",color=homeMuted(theme),fontSize=11.sp,maxLines=1)
                    }
                    GlassButton("Ara",Icons.Rounded.Search) { search=!search; if(!search) query="" }
                    GlassButton("Geri",Icons.Rounded.ArrowBack,onClick=onBack)
                }
                if(search) {
                    val (editing,gate)=rememberTvKeyboardGate()
                    OutlinedTextField(query,{query=it},readOnly=!editing,singleLine=true,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Akışlarda ara")})
                    TvTextEditActions(query,onValueChange={query=it})
                }
                if(mode=="Ayarlar") {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        item { Text("HayFeed ayarları",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold) }
                        item { Text("Otomatik yenileme",color=homeInk(theme)); LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf(0,5,15,30,60,120)) { v -> GlassButton(if(v==0) "Elle" else "$v dk",Icons.Rounded.Timer,selected=interval==v) { interval=v;HayFeedStore.saveNumber(ctx,"interval",v) } } } }
                        item { Text("Panel başına kart sayısı",color=homeInk(theme)); Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) { listOf(2,3,4,6).forEach { v -> GlassButton(v.toString(),Icons.Rounded.Apps,selected=density==v) { density=v;HayFeedStore.saveNumber(ctx,"density",v) } } } }
                        item { val (editing,gate)=rememberTvKeyboardGate(); OutlinedTextField(interests,{interests=it;HayFeedStore.saveString(ctx,"interests",it)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("İlgi alanları (virgülle)")}); TvTextEditActions(interests,onValueChange={interests=it;HayFeedStore.saveString(ctx,"interests",it)}) }
                        item { val (editing,gate)=rememberTvKeyboardGate(); OutlinedTextField(blocked,{blocked=it;HayFeedStore.saveString(ctx,"blocked",it)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Gizlenecek kelimeler (virgülle)")}); TvTextEditActions(blocked,onValueChange={blocked=it;HayFeedStore.saveString(ctx,"blocked",it)}) }
                        item { GlassButton("Tümünü okundu işaretle",Icons.Rounded.DoneAll,Modifier.fillMaxWidth()) { read=read+all.map { it.id };HayFeedStore.saveSet(ctx,"read",read) } }
                        item { GlassButton("Kaynakları yönet",Icons.Rounded.List,Modifier.fillMaxWidth()) { mode="Kaynaklarım" } }
                        item { GlassButton("Uygulama bildirim izni",Icons.Rounded.Notifications,Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
                        item { Text("Akışlar açık RSS/Atom kaynaklarından alınır. Özel hesaplar ve giriş gerektiren konular için resmi bağlantı gerekir. Otomatik yenileme HayFeed açıkken çalışır.",color=homeMuted(theme),fontSize=12.sp) }
                    }
                } else if(mode=="Kaynaklarım") {
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        item { GlassButton("Site / RSS ekle",Icons.Rounded.Add) { addSource() } }
                        item { GlassButton("Uygulama ekle",Icons.Rounded.Apps) { appQuery="";appPicker=true } }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        items(sources,key={it.id}) { source ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(hayalSurfaceBrush(theme)).padding(9.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text(source.name,color=homeInk(theme),fontWeight=FontWeight.Bold)
                                Text(source.kind+" • "+(if(!source.enabled) "Kapalı" else if(source.appPackage.isNotBlank()) { if(appAccess) "${appEntries[source.id].orEmpty().size} bildirim" else "Bildirim izni gerekli" } else status[source.id] ?: "Hazır"),color=homeMuted(theme),fontSize=11.sp)
                                Text(source.appPackage.ifBlank { source.url },color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                    item { GlassButton(if(source.enabled) "Durdur" else "Etkinleştir",Icons.Rounded.PlayArrow) { updateSources(sources.map { if(it.id==source.id) it.copy(enabled=!it.enabled) else it }) } }
                                    if(source.appPackage.isBlank()) item { GlassButton("Düzenle",Icons.Rounded.Edit) { editor=source } }
                                    item { GlassButton("Sil",Icons.Rounded.Delete) { deleteSource=source } }
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        items(listOf("Tümü")+feedKinds+listOf("Takip Ettiklerim","Kaynaklarım")) { label ->
                            GlassButton(label,feedIcon(label),selected=category==label) { if(label=="Kaynaklarım") mode=label else category=label }
                        }
                    }
                    if(loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if(sources.isEmpty()) {
                        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(hayalSurfaceBrush(theme)).padding(16.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.RssFeed,null,tint=homeFocus(theme),modifier=Modifier.size(48.dp))
                            Text("Kendi akışını oluştur",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)
                            Text("Forum, video kanalı, sosyal akış veya site ekle. Yalnızca gerçek kaynaklar gösterilir.",color=homeMuted(theme),fontSize=12.sp)
                            GlassButton("İlk kaynağı ekle",Icons.Rounded.Add) { mode="Kaynaklarım" }
                        }
                    } else if(visible.isEmpty() && !(category=="Tümü" && mode=="Yeni" && query.isBlank())) {
                        Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(if(loading) "Akışlar alınıyor…" else "Bu filtrede içerik yok",color=homeInk(theme),fontSize=17.sp)
                            Text("Kaynaklarım bölümünden erişim durumunu kontrol et.",color=homeMuted(theme),fontSize=12.sp)
                            GlassButton("Kaynaklarım",Icons.Rounded.List) { mode="Kaynaklarım" }
                        }
                    } else {
                        val dashboard=category=="Tümü" && mode=="Yeni" && query.isBlank()
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            if(dashboard) {
                                val panels=listOf(
                                    Triple("Forumlar",visible.filter { sourceMap[it.source]?.kind=="Forumlar" },"Forumlar"),
                                    Triple("Takip ettiğin konular",visible.filter { it.id in followed },"Takip Ettiklerim"),
                                    Triple("Videolar",visible.filter { sourceMap[it.source]?.kind=="Videolar" },"Videolar"),
                                    Triple("Sosyal akış",visible.filter { sourceMap[it.source]?.kind=="Sosyal" },"Sosyal"),
                                    Triple("Siteler / Haberler",visible.filter { sourceMap[it.source]?.kind=="Siteler" },"Siteler"),
                                    Triple("Senin için",visible.filter { item -> interestWords.any { (item.title+" "+item.description).contains(it,true) } },"İlgi alanlarım")
                                )
                                item {
                                    LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                        item { GlassButton("${all.count { it.id !in read }} okunmamış",Icons.Rounded.Notifications) { mode="Okunmamış" } }
                                        item { GlassButton("${sources.count { it.enabled }} kaynak",Icons.Rounded.List) { mode="Kaynaklarım" } }
                                        item { GlassButton("${all.count { it.id in saved }} kayıt",Icons.Rounded.Bookmark) { mode="Kaydedilen" } }
                                    }
                                }
                                items(panels.chunked(if(compact) 1 else 2)) { pair ->
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                        pair.forEach { (title,entries,target) ->
                                            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).border(1.dp,hayalOutline(theme),RoundedCornerShape(12.dp)).padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                                Row(verticalAlignment=Alignment.CenterVertically) {
                                                    Icon(feedIcon(target),null,tint=homeFocus(theme),modifier=Modifier.size(21.dp))
                                                    Text(title,color=homeInk(theme),fontWeight=FontWeight.Bold,fontSize=if(compact) 14.sp else 16.sp,modifier=Modifier.weight(1f).padding(start=6.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
                                                    GlassButton("Tümü",Icons.Rounded.ArrowForward) { if(target=="İlgi alanlarım") mode=target else category=target }
                                                }
                                                if(entries.isEmpty()) {
                                                    Text(when(target) { "Takip Ettiklerim" -> "Bir konunun seçeneklerinden takip et."; "İlgi alanlarım" -> "Ayarlar menüsünden ilgi alanı ekle."; else -> "Bu türde henüz içerik yok." },color=homeMuted(theme),fontSize=11.sp)
                                                    if(target in feedKinds) GlassButton("Kaynak ekle",Icons.Rounded.Add) { addSource(target) }
                                                } else if(target=="Videolar") {
                                                    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                                        items(entries.take(density),key={it.id}) { item ->
                                                            FocusBox(Modifier.width(if(compact) 150.dp else 174.dp).height(132.dp),RoundedCornerShape(8.dp),onClick={open(item)},onLongClick={itemDialog=item}) {
                                                                Column(Modifier.fillMaxSize().padding(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                                                    Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(6.dp)).background(homeFocus(theme).copy(alpha=.14f)),contentAlignment=Alignment.Center) {
                                                                        if(item.image.isNotBlank()) AsyncImage(model=item.image,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                                                        Icon(Icons.Rounded.PlayCircle,null,tint=homeInk(theme),modifier=Modifier.size(25.dp))
                                                                    }
                                                                    Text(item.title,color=homeInk(theme),fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                                                                    Text(sourceMap[item.source]?.name.orEmpty(),color=homeMuted(theme),fontSize=9.sp,maxLines=1)
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else entries.take(density).forEach { item -> HayFeedCard(item,sourceMap[item.source]?.name.orEmpty(),item.id in saved,item.id in read,{open(item)},{itemDialog=item}) }
                                            }
                                        }
                                    }
                                }
                                item { Text("Bugün • ${visible.count { it.time>System.currentTimeMillis()-86_400_000L }} son 24 saat içeriği • ${sources.count { it.enabled }} etkin kaynak",color=homeMuted(theme),fontSize=11.sp) }
                            } else items(visible,key={it.id}) { item -> HayFeedCard(item,sourceMap[item.source]?.name.orEmpty(),item.id in saved,item.id in read,{open(item)},{itemDialog=item}) }
                        }
                    }
                }
            }
        }
    }
    if(appPicker) {
        AlertDialog(onDismissRequest={appPicker=false},title={Text("Uygulama akışı ekle")},text={
            Column(Modifier.heightIn(max=360.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("Yalnızca seçtiğin uygulamanın Android bildirimleri okunur; özel hesabın veya uygulama içi akışın taranmaz. Bildirimler HayFeed önbelleğine yazılmaz.",fontSize=11.sp)
                if(!appAccess) GlassButton("Bildirim erişimini aç",Icons.Rounded.Notifications,Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                val (editing,gate)=rememberTvKeyboardGate()
                OutlinedTextField(appQuery,{appQuery=it},readOnly=!editing,singleLine=true,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Uygulama ara")})
                TvTextEditActions(appQuery,onValueChange={appQuery=it})
                LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) { items(feedKinds) { k -> GlassButton(k,feedIcon(k),selected=appKind==k) { appKind=k } } }
                LazyColumn(Modifier.weight(1f,fill=false),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    items(installedApps.filter { it.label.contains(appQuery,true) && sources.none { source -> source.appPackage==it.packageName } },key={it.packageName}) { app ->
                        GlassButton(app.label,Icons.Rounded.Apps,Modifier.fillMaxWidth()) { updateSources(sources+HayFeedSource(UUID.randomUUID().toString(),app.label,"",appKind,appPackage=app.packageName)); appPicker=false; mode="Kaynaklarım" }
                    }
                }
            }
        },confirmButton={TextButton(onClick={appPicker=false}){Text("Kapat")}})
    }
    editor?.let { original ->
        var name by remember(original.id) { mutableStateOf(original.name) }
        var address by remember(original.id) { mutableStateOf(original.url) }
        var kind by remember(original.id) { mutableStateOf(original.kind) }
        var error by remember(original.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest={editor=null},title={Text("Akış kaynağı")},text={
            Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                val (ne,ng)=rememberTvKeyboardGate(); val (ae,ag)=rememberTvKeyboardGate()
                OutlinedTextField(name,{name=it.take(80)},readOnly=!ne,singleLine=true,modifier=Modifier.fillMaxWidth().then(ng),label={Text("Kaynak adı")})
                TvTextEditActions(name,onValueChange={name=it.take(80)})
                OutlinedTextField(address,{address=it.take(2048)},readOnly=!ae,singleLine=true,modifier=Modifier.fillMaxWidth().then(ag),label={Text("HTTPS site / RSS / YouTube kanal ID")})
                TvTextEditActions(address,onValueChange={address=it.take(2048)})
                LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) { items(feedKinds) { k -> GlassButton(k,feedIcon(k),selected=kind==k) { kind=k } } }
                Text("Forum için RSS veya konu akışı; YouTube için kanal bağlantısı/UC kimliği; sosyal için açık Atom/RSS. Kaydedince kaynak doğrulanır.",fontSize=11.sp)
                if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(onClick={
            runCatching { require(name.isNotBlank()) { "Kaynak adı girin." }; HayFeedReader.normalize(address) }.onSuccess { url ->
                val next=original.copy(name=name.trim(),url=url,kind=kind)
                if(sources.any { it.id!=next.id && it.url==url }) { error="Bu kaynak zaten ekli."; return@onSuccess }
                if(original.url!=url) { cached=cached-original.id; HayFeedStore.remove(ctx,original) }
                updateSources(sources.filterNot { it.id==next.id }+next); editor=null; mode="Kaynaklarım"
            }.onFailure { error=it.message.orEmpty() }
        }) { Text("Kaydet") }},dismissButton={TextButton(onClick={editor=null}){Text("Vazgeç")}})
    }
    itemDialog?.let { item ->
        HayFeedDetail(item,sourceMap[item.source]?.name.orEmpty(),item.id in saved,item.id in followed,
            onSave={toggle("saved",item.id)},onFollow={toggle("followed",item.id)},onExternal={openExternal(item)},onClose={itemDialog=null})
    }
    deleteSource?.let { source ->
        AlertDialog(onDismissRequest={deleteSource=null},title={Text("Kaynağı kaldır?")},text={Text(source.name)},confirmButton={TextButton(onClick={updateSources(sources.filterNot { it.id==source.id });cached=cached-source.id;HayFeedStore.remove(ctx,source);deleteSource=null}){Text("Kaldır")}},dismissButton={TextButton(onClick={deleteSource=null}){Text("Vazgeç")}})
    }
}

@Composable
private fun HayFeedCard(item: HayFeedEntry,source: String,saved: Boolean,read: Boolean,onOpen: ()->Unit,onEdit: ()->Unit) {
    val theme=LocalTheme.current
    FocusBox(Modifier.fillMaxWidth().heightIn(min=68.dp),RoundedCornerShape(8.dp),onClick=onOpen,onLongClick=onEdit) { focused ->
        Row(Modifier.fillMaxWidth().padding(7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            if(item.image.isNotBlank()) AsyncImage(model=item.image,contentDescription=null,modifier=Modifier.size(76.dp,52.dp).clip(RoundedCornerShape(6.dp)),contentScale=ContentScale.Crop)
            else Icon(Icons.Rounded.Article,null,tint=homeFocus(theme),modifier=Modifier.size(24.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(item.title,color=homeInk(theme),fontWeight=if(read) FontWeight.Normal else FontWeight.Bold,fontSize=13.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(source+if(item.time>0) " • "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(item.time)) else "",color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(item.description.isNotBlank()) Text(item.description,color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            if(saved) Icon(Icons.Rounded.Bookmark,"Kaydedildi",tint=homeFocus(theme),modifier=Modifier.size(16.dp))
            FocusBox(Modifier.size(30.dp),RoundedCornerShape(7.dp),onClick=onEdit) { Icon(Icons.Rounded.MoreVert,"İçerik seçenekleri",tint=homeInk(theme),modifier=Modifier.align(Alignment.Center).size(18.dp)) }
        }
    }
}

/** The feed reader is the default; the user explicitly opens the original site's interactive view. */
@Composable
private fun HayFeedDetail(item: HayFeedEntry, source: String, saved: Boolean, followed: Boolean, onSave: ()->Unit, onFollow: ()->Unit, onExternal: ()->Unit, onClose: ()->Unit) {
    val theme=LocalTheme.current
    val ctx=LocalContext.current
    val trustedHost=remember(item.link) { runCatching { URL(item.link).takeIf { it.protocol=="https" && it.userInfo==null }?.host?.lowercase() }.getOrNull().orEmpty() }
    var tab by rememberSaveable(item.id) { mutableStateOf("İçerik") }
    var reply by rememberSaveable(item.id) { mutableStateOf("") }
    var chosen by remember(item.id) { mutableStateOf<HayalNotificationListener.Companion.FeedAction?>(null) }
    var message by remember(item.id) { mutableStateOf("") }
    var actions by remember(item.id) { mutableStateOf(emptyList<HayalNotificationListener.Companion.FeedAction>()) }
    LaunchedEffect(item.id) {
        if(item.appPackage.isNotBlank()) {
            while(true) {
                actions=HayalNotificationListener.feedActions(ctx,item.notificationKey,item.appPackage,item.time)
                delay(3000)
            }
        }
    }
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                GlassButton("Geri",Icons.Rounded.ArrowBack) { if(tab!="İçerik") tab="İçerik" else onClose() }
                Column(Modifier.weight(1f)) {
                    Text(item.title,color=homeInk(theme),fontWeight=FontWeight.Bold,fontSize=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    Text(source+if(trustedHost.isNotBlank()) " • "+trustedHost else "",color=homeMuted(theme),fontSize=11.sp,maxLines=1)
                }
            }
            LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                item { GlassButton("İçerik",Icons.Rounded.Article,selected=tab=="İçerik") { tab="İçerik" } }
                if(item.mediaUrl.startsWith("https://")) item { GlassButton("İzle / Dinle",Icons.Rounded.PlayArrow,selected=tab=="Medya") { tab="Medya" } }
                if(trustedHost.isNotBlank()) item { GlassButton("Konu / Yorum / Tepki",Icons.Rounded.Forum,selected=tab=="Kaynak") { tab="Kaynak" } }
                item { GlassButton(if(saved) "Kaydedildi" else "Kaydet",Icons.Rounded.Bookmark,selected=saved,onClick=onSave) }
                item { GlassButton(if(followed) "Takip ediliyor" else "Takip et",Icons.Rounded.Star,selected=followed,onClick=onFollow) }
                item { GlassButton("Harici aç",Icons.Rounded.OpenInNew,onClick=onExternal) }
            }
            when(tab) {
                "Medya" -> HayFeedMedia(item.mediaUrl,Modifier.weight(1f).fillMaxWidth())
                "Kaynak" -> HayFeedWebContent(item.link,trustedHost,Modifier.weight(1f).fillMaxWidth())
                else -> LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(item.image.isNotBlank()) item {
                        AsyncImage(model=item.image,contentDescription=item.title,modifier=Modifier.fillMaxWidth().heightIn(max=210.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Fit)
                    }
                    item { Text(item.description.ifBlank { "Kaynak bu içerik için ayrıntı paylaşmamış." },color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp) }
                    if(item.appPackage.isBlank() && trustedHost.isNotBlank()) item {
                        Text("Akışın sunduğu metin burada gösterilir. Konunun tamamı, yorumlar, yanıtlar ve tepkiler için kaynak görünümünü kullan; site oturumu ve izinleri geçerlidir.",color=homeMuted(theme),fontSize=12.sp)
                        GlassButton("HayFeed içinde konuyu aç",Icons.Rounded.Forum,Modifier.fillMaxWidth()) { tab="Kaynak" }
                    }
                    if(item.appPackage.isNotBlank()) {
                        items(actions,key={it.index}) { action ->
                            GlassButton(action.title,if(action.reply) Icons.Rounded.Forum else Icons.Rounded.Favorite,Modifier.fillMaxWidth()) { reply="";chosen=action }
                        }
                        if(actions.isEmpty()) item { Text("Bu bildirim doğrudan yanıt veya tepki eylemi sunmuyor ya da artık etkin değil.",color=homeMuted(theme),fontSize=12.sp) }
                        if(message.isNotBlank()) item { Text(message,color=homeInk(theme),fontSize=13.sp) }
                    }
                }
            }
        }
        chosen?.let { action ->
            AlertDialog(onDismissRequest={chosen=null},title={Text(action.title+" • "+source)},text={
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(item.title,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(action.reply) {
                        val (editing,gate)=rememberTvKeyboardGate()
                        OutlinedTextField(reply,{reply=it.take(4000)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Yanıtın")})
                        TvTextEditActions(reply,onValueChange={reply=it.take(4000)})
                    }
                    Text("İşlem seçili uygulamanın kendi bildirim eylemine iletilecek.",fontSize=12.sp)
                }
            },confirmButton={TextButton(enabled=!action.reply || reply.isNotBlank(),onClick={
                val ok=HayalNotificationListener.sendFeedAction(ctx,item.notificationKey,item.appPackage,item.time,action,reply)
                message=if(ok) "İşlem uygulamaya iletildi; teslim durumunu kaynak belirler." else "İşlem iletilemedi. Bildirim değişmiş veya erişim kaldırılmış olabilir."
                chosen=null;reply=""
            }) { Text(if(action.reply) "Gönder" else "Onayla") }},dismissButton={TextButton(onClick={chosen=null}){Text("Vazgeç")}})
        }
    }
}

/** Scope interactive browsing to the chosen content host; no native bridges or permission grants. */
@Composable
private fun HayFeedWebContent(address: String, host: String, modifier: Modifier=Modifier) {
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var notice by remember(address) { mutableStateOf("") }
    var currentUrl by remember(address) { mutableStateOf(address) }
    var web by remember(address) { mutableStateOf<WebView?>(null) }
    fun allowed(uri: Uri): Boolean = uri.scheme=="https" && uri.host?.lowercase()==host && uri.userInfo==null && (uri.port == -1 || uri.port == 443)
    DisposableEffect(address) {
        onDispose { web?.let { view -> view.stopLoading(); view.onPause(); (view.parent as? android.view.ViewGroup)?.removeView(view); view.destroy() }; web=null }
    }
    Column(modifier,verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text("Kaynak: "+host+" • Siteye ait etkileşimli görünüm",color=homeInk(theme),fontSize=12.sp)
        Text(currentUrl,color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            item { GlassButton("Önceki",Icons.Rounded.ArrowBack) { web?.let { if(it.canGoBack()) it.goBack() } } }
            item { GlassButton("Yenile",Icons.Rounded.Refresh) { web?.reload() } }
        }
        if(notice.isNotBlank()) Text(notice,color=homeMuted(theme),fontSize=12.sp)
        if(allowed(Uri.parse(address))) AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={
            WebView(ctx).apply {
                web=this
                settings.javaScriptEnabled=true
                settings.domStorageEnabled=true
                settings.allowFileAccess=false
                settings.allowContentAccess=false
                settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.javaScriptCanOpenWindowsAutomatically=false
                settings.setSupportMultipleWindows(false)
                settings.mediaPlaybackRequiresUserGesture=true
                if(android.os.Build.VERSION.SDK_INT>=26) settings.safeBrowsingEnabled=true
                android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
                webChromeClient=object: WebChromeClient() {
                    override fun onPermissionRequest(request: android.webkit.PermissionRequest) { request.deny() }
                }
                webViewClient=object: WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView,request: WebResourceRequest): Boolean {
                        if(!request.isForMainFrame) return request.url.scheme!="https"
                        val block=!allowed(request.url)
                        if(block) notice="Başka adres engellendi. Gerekirse Harici aç ile resmi uygulamayı kullan."
                        return block
                    }
                    override fun onPageStarted(view: WebView,url: String?,favicon: android.graphics.Bitmap?) {
                        if(url!=null && !allowed(Uri.parse(url))) { view.stopLoading(); notice="Güvenli olmayan yönlendirme engellendi.";return }
                        currentUrl=url.orEmpty()
                    }
                    override fun onReceivedError(view: WebView,request: WebResourceRequest,error: android.webkit.WebResourceError) {
                        if(request.isForMainFrame) notice="Kaynak açılamadı: "+error.description
                    }
                    override fun onReceivedSslError(view: WebView,handler: android.webkit.SslErrorHandler,error: android.net.http.SslError) {
                        handler.cancel(); notice="Sertifika hatası nedeniyle bağlantı durduruldu."
                    }
                }
                loadUrl(address)
            }
        })
        else Text("Bu adres güvenli kaynak görünümü için uygun değil.",color=homeInk(theme))
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun HayFeedMedia(address: String,modifier: Modifier=Modifier) {
    val ctx=LocalContext.current
    val player=remember(address) { ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(address));prepare();playWhenReady=false } }
    var error by remember(address) { mutableStateOf("") }
    DisposableEffect(player) {
        val listener=object: androidx.media3.common.Player.Listener {
            override fun onPlayerError(e: androidx.media3.common.PlaybackException) { error="Medya oynatılamadı. Kaynak erişimi veya biçimi desteklenmiyor." }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener);player.release() }
    }
    Column(modifier) {
        if(error.isNotBlank()) Text(error,color=homeInk(LocalTheme.current))
        AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={PlayerView(it).apply { this.player=player;useController=true }})
    }
}
