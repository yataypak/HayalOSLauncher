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
import androidx.compose.ui.graphics.asImageBitmap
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

private data class HayFeedSource(val id: String, val name: String, val url: String, val kind: String, val enabled: Boolean = true, val appPackage: String = "", val provider: String = "")
private data class HayFeedEntry(val id: String, val source: String, val title: String, val link: String, val description: String, val image: String, val date: String, val time: Long, val notificationKey: String = "", val appPackage: String = "", val mediaUrl: String = "", val remoteId: String = "", val likes:Long = -1, val replies:Long = -1, val shares:Long = -1, val localArt:android.graphics.Bitmap? = null, val tvPublished:Boolean=false, val mediaSession:Boolean=false)
private data class HayFeedReply(val id:String,val author:String,val text:String,val date:String,val depth:Int=0,val likes:Long=-1)
private val feedKinds = listOf("Forumlar", "Videolar", "Sosyal", "Siteler")
private val messengerPackages = setOf("org.telegram.messenger","org.telegram.messenger.web","org.thunderdog.challegram","com.whatsapp","com.whatsapp.w4b","org.thoughtcrime.securesms","com.facebook.orca","jp.naver.line.android","com.viber.voip","com.discord")
private fun isMessenger(pkg:String) = pkg in messengerPackages
private data class HayFeedService(val name:String,val kind:String,val website:String,val packages:Set<String>,val help:String)
private val hayFeedServices=listOf(
    HayFeedService("YouTube","Videolar","https://www.youtube.com/",setOf("com.google.android.youtube","com.google.android.youtube.tv"),"Kanal adresi veya UC kimliği; resmi gömülü oynatıcı."),
    HayFeedService("Telegram","Mesajlar","https://web.telegram.org/",setOf("org.telegram.messenger","org.telegram.messenger.web","org.thunderdog.challegram"),"Kurulu uygulama bildirimleri veya resmi web istemcisi; tam TDLib bağlantısı henüz yok."),
    HayFeedService("WhatsApp","Mesajlar","https://web.whatsapp.com/",setOf("com.whatsapp","com.whatsapp.w4b"),"Kurulu uygulama bildirimleri veya desteklenirse resmi bağlı cihaz web oturumu."),
    HayFeedService("Instagram","Sosyal","https://www.instagram.com/",setOf("com.instagram.android","com.instagram.lite"),"Bildirim bağlantısı veya resmi site; kişisel akış API izni yok."),
    HayFeedService("Facebook","Sosyal","https://www.facebook.com/",setOf("com.facebook.katana","com.facebook.lite"),"Bildirim bağlantısı veya resmi site; hesap API kaydı gerekli."),
    HayFeedService("X","Sosyal","https://x.com/",setOf("com.twitter.android"),"Bildirim bağlantısı veya resmi site; API hesabı gerekebilir."),
    HayFeedService("TikTok","Videolar","https://www.tiktok.com/",setOf("com.zhiliaoapp.musically","com.ss.android.ugc.trill"),"Bildirim bağlantısı veya resmi site; kişisel akış sınırlı."),
    HayFeedService("Reddit","Forumlar","https://www.reddit.com/",setOf("com.reddit.frontpage"),"Açık topluluk RSS adresi veya resmi site."),
    HayFeedService("Bluesky","Sosyal","https://bsky.app/",setOf("xyz.blueskyweb.app"),"Açık profil akışı; yerel yazma API yetkisi henüz yok."),
    HayFeedService("Mastodon","Sosyal","https://mastodon.social/",setOf("org.joinmastodon.android"),"Profil RSS veya resmi OAuth bağlantısı."),
    HayFeedService("Twitch","Videolar","https://www.twitch.tv/",setOf("tv.twitch.android.app"),"Bildirim bağlantısı veya resmi site."),
    HayFeedService("Vimeo","Videolar","https://vimeo.com/",setOf("com.vimeo.android.videoapp"),"Açık akış veya resmi site."),
    HayFeedService("Dailymotion","Videolar","https://www.dailymotion.com/",setOf("com.dailymotion.dailymotion"),"Açık akış veya resmi site.")
)
private fun hayFeedYoutubeId(raw:String):String {
    val u=runCatching{Uri.parse(raw)}.getOrNull() ?: return ""
    if(u.scheme!="https" || u.userInfo!=null) return ""
    val id=when(u.host?.lowercase()) {
        "youtu.be" -> u.pathSegments.firstOrNull().orEmpty()
        "youtube.com","www.youtube.com","m.youtube.com" -> if(u.path=="/watch") u.getQueryParameter("v").orEmpty() else if(u.pathSegments.firstOrNull() in setOf("shorts","live","embed")) u.pathSegments.getOrNull(1).orEmpty() else ""
        else -> ""
    }
    return id.takeIf{it.matches(Regex("[A-Za-z0-9_-]{11}"))}.orEmpty()
}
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
            HayFeedSource(j.getString("id"), j.getString("name"), j.getString("url"), j.optString("kind", "Siteler"), j.optBoolean("enabled", true), j.optString("appPackage"), j.optString("provider"))
        } }
    }.getOrDefault(emptyList())
    fun saveSources(ctx: Context, sources: List<HayFeedSource>) {
        val a = JSONArray()
        sources.forEach { a.put(JSONObject().put("id",it.id).put("name",it.name).put("url",it.url).put("kind",it.kind).put("enabled",it.enabled).put("appPackage",it.appPackage).put("provider",it.provider)) }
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
            HayFeedEntry(j.getString("id"),source.id,j.getString("title"),j.getString("link"),j.optString("description"),j.optString("image"),j.optString("date"),j.optLong("time"),mediaUrl=j.optString("mediaUrl"),remoteId=j.optString("remoteId"),likes=j.optLong("likes",-1),replies=j.optLong("replies",-1),shares=j.optLong("shares",-1))
        } }
    }.getOrDefault(emptyList())
    fun cache(ctx: Context,source: HayFeedSource,items: List<HayFeedEntry>) {
        val a = JSONArray()
        items.take(200).forEach { a.put(JSONObject().put("id",it.id).put("title",it.title).put("link",it.link).put("description",it.description).put("image",it.image).put("date",it.date).put("time",it.time).put("mediaUrl",it.mediaUrl).put("remoteId",it.remoteId).put("likes",it.likes).put("replies",it.replies).put("shares",it.shares)) }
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
        val u=https(if(v.contains("://")) v else "https://"+v)
        if(u.host.lowercase() in setOf("youtube.com","www.youtube.com","m.youtube.com")) {
            val id=u.path.substringAfter("/channel/","").substringBefore('/')
            if(id.matches(Regex("UC[A-Za-z0-9_-]{22}"))) return "https://www.youtube.com/feeds/videos.xml?channel_id="+id
        }
        if(u.host.lowercase() in setOf("reddit.com","www.reddit.com","old.reddit.com") && u.path.matches(Regex("/r/[A-Za-z0-9_]+/?"))) return "https://www.reddit.com"+u.path.trimEnd('/')+"/.rss"
        if(u.host.equals("bsky.app",true) && u.path.matches(Regex("/profile/[^/]+/?"))) return u.toString().trimEnd('/')
        return u.toString()
    }
    fun download(address: String): Pair<String,String> {
        var url=https(address)
        repeat(5) {
            val c=url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects=false
            c.connectTimeout=8000; c.readTimeout=10000
            c.setRequestProperty("User-Agent","HayalOS-HayFeed/1.0")
            c.setRequestProperty("Accept","application/rss+xml, application/atom+xml, application/xml, text/xml, application/feed+json, application/json, text/html;q=0.8")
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
    private fun link(base: String,raw: String): String = if(raw.isBlank()) "" else runCatching { https(URL(URL(base),raw.trim()).toString()).toString() }.getOrDefault("")
    private fun parse(source: HayFeedSource,base: String,body: String): List<HayFeedEntry> {
        if(body.trimStart().startsWith("{")) {
            val feed=JSONObject(body)
            require(feed.optString("version") in setOf("https://jsonfeed.org/version/1","https://jsonfeed.org/version/1.1")) {"Geçersiz JSON Feed biçimi."}
            val rows=feed.optJSONArray("items") ?: return emptyList()
            return (0 until minOf(rows.length(),150)).mapNotNull { i ->
                val item=rows.optJSONObject(i) ?: return@mapNotNull null
                val raw=item.optString("url").ifBlank{item.optString("external_url")}
                if(raw.isBlank()) return@mapNotNull null
                val target=hayFeedContentAddress(base,raw,"")
                if(target.isBlank())return@mapNotNull null
                val bodyText=item.optString("content_text").ifBlank{org.jsoup.Jsoup.parse(item.optString("content_html")).text()}.ifBlank{item.optString("summary")}
                val title=item.optString("title").ifBlank{bodyText.take(160)}.ifBlank{feed.optString("title").ifBlank{target}}
                val stamp=item.optString("date_published").ifBlank{item.optString("date_modified")}
                val attachments=item.optJSONArray("attachments")
                var media=""
                if(attachments!=null)for(j in 0 until minOf(attachments.length(),30)){
                    val a=attachments.optJSONObject(j) ?: continue
                    val type=a.optString("mime_type")
                    val url=a.optString("url")
                    if((type.startsWith("audio/") || type.startsWith("video/") || type.contains("mpegurl",true)) && url.isNotBlank()){media=link(base,url);if(media.isNotBlank())break}
                }
                val image=item.optString("image").ifBlank{item.optString("banner_image")}
                HayFeedEntry(source.id+"|"+target,source.id,title.take(240),target,bodyText.take(12000),if(image.isBlank())"" else link(base,image),stamp,date(stamp),mediaUrl=media)
            }.distinctBy{it.id}
        }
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
                            if((rel.isBlank() || rel=="alternate") && address.isBlank()) parser.getAttributeValue(null,"href")?.takeIf{it.isNotBlank()}?.let { address=it }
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
                            "description","summary","content","encoded" -> {
                                if(v.isNotBlank() && (desc.isBlank() || field=="encoded" || field=="content")) desc=clean(v)
                                if(image.isBlank() && v.contains("<img",true)) image=org.jsoup.Jsoup.parseBodyFragment(v,base).selectFirst("img[src]")?.absUrl("src").orEmpty()
                            }
                            "pubdate","published","updated","date" -> if(stamp.isBlank() || field=="updated") stamp=v
                            "guid","id" -> guid=v
                        }
                        fieldDepth=-1; field=""
                    }
                    if(parser.depth==depth) {
                        val target=hayFeedContentAddress(base,address.ifBlank { guid.takeIf { it.startsWith("https://",true) }.orEmpty() },guid)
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
    private fun bluesky(source: HayFeedSource,actor: String): List<HayFeedEntry> {
        require(actor.matches(Regex("[A-Za-z0-9.:%_-]{3,250}")) && !actor.contains('/')) { "Bluesky profil adresi geçersiz." }
        val (_,body)=download("https://public.api.bsky.app/xrpc/app.bsky.feed.getAuthorFeed?actor="+Uri.encode(actor)+"&limit=50")
        val feed=JSONObject(body).optJSONArray("feed") ?: error("Bluesky akışı alınamadı.")
        return (0 until feed.length()).mapNotNull { i ->
            val post=feed.optJSONObject(i)?.optJSONObject("post") ?: return@mapNotNull null
            val author=post.optJSONObject("author") ?: return@mapNotNull null
            val record=post.optJSONObject("record") ?: return@mapNotNull null
            val did=author.optString("did")
            val key=post.optString("uri").substringAfterLast('/')
            if(did.isBlank() || key.isBlank()) return@mapNotNull null
            val target="https://bsky.app/profile/"+Uri.encode(did)+"/post/"+Uri.encode(key)
            val bodyText=record.optString("text")
            val stamp=record.optString("createdAt")
            val embed=post.optJSONObject("embed")
            val img=embed?.optJSONArray("images")?.optJSONObject(0)?.optString("thumb").orEmpty()
                .ifBlank { embed?.optJSONObject("external")?.optString("thumb").orEmpty() }
            HayFeedEntry(source.id+"|"+target,source.id,bodyText.lineSequence().firstOrNull().orEmpty().take(160).ifBlank { author.optString("handle") },target,bodyText,img.takeIf { it.startsWith("https://") }.orEmpty(),stamp,date(stamp),remoteId=post.optString("uri"),likes=post.optLong("likeCount",-1),replies=post.optLong("replyCount",-1),shares=post.optLong("repostCount",-1))
        }.distinctBy { it.id }
    }
    fun blueskyReplies(item:HayFeedEntry):List<HayFeedReply> {
        val uri=Uri.parse(item.link)
        require(uri.scheme=="https" && uri.host=="bsky.app" && uri.pathSegments.size==4 && uri.pathSegments[0]=="profile" && uri.pathSegments[2]=="post"){"Bluesky gönderi adresi geçersiz."}
        val actor=uri.pathSegments[1]
        val key=uri.pathSegments[3]
        require(actor.matches(Regex("[A-Za-z0-9.:%_-]{3,250}")) && key.matches(Regex("[A-Za-z0-9._~:-]{1,100}")))
        val atUri="at://"+actor+"/app.bsky.feed.post/"+key
        val (_,body)=download("https://public.api.bsky.app/xrpc/app.bsky.feed.getPostThread?uri="+Uri.encode(atUri)+"&depth=4&parentHeight=0")
        val thread=JSONObject(body).optJSONObject("thread") ?: error("Yanıt akışı alınamadı.")
        require(thread.optJSONObject("post")!=null){"Gönderi bulunamadı veya erişime kapalı."}
        val result=mutableListOf<HayFeedReply>()
        fun visit(node:JSONObject,depth:Int) {
            if(depth>4 || result.size>=100)return
            val children=node.optJSONArray("replies") ?: return
            for(i in 0 until children.length()) {
                if(result.size>=100)break
                val child=children.optJSONObject(i) ?: continue
                val post=child.optJSONObject("post") ?: continue
                val record=post.optJSONObject("record") ?: continue
                val id=post.optString("uri")
                if(id.isBlank())continue
                val author=post.optJSONObject("author")?.optString("handle").orEmpty()
                val labels=post.optJSONArray("labels")
                val restricted=labels!=null && (0 until labels.length()).any{index->labels.optJSONObject(index)?.optString("val") in setOf("porn","sexual","nudity","graphic-media","!hide","!warn","!no-unauthenticated")}
                result.add(HayFeedReply(id,author,if(restricted)"İçerik uyarısı • resmi kaynakta aç." else record.optString("text").take(4000),record.optString("createdAt"),depth,post.optLong("likeCount",-1)))
                visit(child,depth+1)
            }
        }
        visit(thread,0)
        return result.distinctBy{it.id}
    }
    fun load(source: HayFeedSource, context: Context? = null): List<HayFeedEntry> {
        if(source.provider=="mastodon_home") return HayFeedMastodon.timeline(requireNotNull(context),source)
        val normalized=normalize(source.url)
        val u=URL(normalized)
        if(u.host.equals("bsky.app",true) && u.path.startsWith("/profile/")) return bluesky(source,u.path.removePrefix("/profile/").trimEnd('/'))
        if(source.kind=="Sosyal" && u.path.matches(Regex("/@[^/]+/?"))) {
            val rss=runCatching { download(normalized.trimEnd('/')+".rss") }.getOrNull()
            if(rss!=null) runCatching { parse(source,rss.first,rss.second) }.getOrNull()?.let { return it }
        }
        val (base,body)=download(normalized)
        if(!body.contains("<html",true) && !body.contains("<!doctype html",true)) return parse(source,base,body)
        // Standard RSS/Atom autodiscovery; no private page scraping or login bypass.
        val tags=Regex("<link\\b[^>]{1,2500}>",RegexOption.IGNORE_CASE).findAll(body)
        fun attr(tag: String,name: String): String = Regex("\\b"+name+"\\s*=\\s*[\"']([^\"']+)[\"']",RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(1).orEmpty()
        val found=tags.map { it.value }.firstOrNull { attr(it,"rel").contains("alternate",true) && (attr(it,"type").contains("rss",true) || attr(it,"type").contains("atom",true) || attr(it,"type").contains("feed+json",true)) }
        if(found==null) {
            val root=URL(base)
            val candidates=if(source.kind=="Forumlar") listOf(base.trimEnd('/')+".rss",URL(root,"/latest.rss").toString(),URL(root,"/forums/-/index.rss").toString(),URL(root,"/index.php?forums/-/index.rss").toString()) else listOf(URL(root,"/feed/").toString(),URL(root,"/rss.xml").toString())
            for(candidate in candidates.distinct()) {
                val response=runCatching { download(candidate) }.getOrNull() ?: continue
                val entries=runCatching { parse(source,response.first,response.second) }.getOrNull()
                if(entries!=null) return entries
            }
            error("Açık RSS/Atom akışı bulunamadı. Doğrudan akış bağlantısı ekleyin.")
        }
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
    var cached by remember { mutableStateOf<Map<String,List<HayFeedEntry>>>(sources.associate { it.id to (if(it.provider=="mastodon_home") emptyList<HayFeedEntry>() else HayFeedStore.cached(ctx,it)) }) }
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
    var detailStart by remember { mutableStateOf("İçerik") }
    var forumPicker by remember { mutableStateOf(false) }
    var showActivity by remember { mutableStateOf(HayFeedStore.number(ctx,"dashboard_activity",1)==1) }
    var forumWeb by remember { mutableStateOf<HayFeedSource?>(null) }
    var deleteSource by remember { mutableStateOf<HayFeedSource?>(null) }
    var appPicker by remember { mutableStateOf(false) }
    var appKind by remember { mutableStateOf("Sosyal") }
    var appQuery by remember { mutableStateOf("") }
    var appEntries by remember { mutableStateOf<Map<String,List<HayFeedEntry>>>(emptyMap()) }
    var appAccess by remember { mutableStateOf(false) }
    var messageReveal by remember { mutableStateOf(false) }
    var messageConnect by remember { mutableStateOf<MediaFeedApp?>(null) }
    var serviceWeb by remember { mutableStateOf<HayFeedService?>(null) }
    var serviceConfirm by remember { mutableStateOf<HayFeedService?>(null) }
    var servicesOpen by remember { mutableStateOf(false) }
    var webSitesOpen by remember { mutableStateOf(false) }
    var bridgeOpen by remember { mutableStateOf(false) }
    var webFavorites by remember { mutableStateOf(HayFeedStore.set(ctx,"web_shortcuts")) }
    var pairingOpen by remember { mutableStateOf(false) }
    var youtubeConnect by remember { mutableStateOf(false) }
    var serviceApp by remember { mutableStateOf<Pair<HayFeedService,MediaFeedApp>?>(null) }
    val serviceApps=remember(appAccess,mode,appPicker,servicesOpen) { MediaCardFeedPreferences.installedApps(ctx) }
    val messengerApps=serviceApps.filter { isMessenger(it.packageName) }
    val installedApps=remember(appPicker) { if(appPicker) MediaCardFeedPreferences.installedApps(ctx) else emptyList() }
    fun toggle(key: String,id: String) {
        if(sources.any { isMessenger(it.appPackage) && id.startsWith(it.id+"|") }) return
        when(key) {
            "saved" -> { saved=if(id in saved) saved-id else saved+id; HayFeedStore.saveSet(ctx,key,saved) }
            "followed" -> { followed=if(id in followed) followed-id else followed+id; HayFeedStore.saveSet(ctx,key,followed) }
        }
    }
    fun openExternal(item: HayFeedEntry) {
        if(!isMessenger(item.appPackage)) { read=read+item.id; HayFeedStore.saveSet(ctx,"read",read) }
        if(item.appPackage.isNotBlank()) {
            if(!HayalNotificationListener.openNotification(item.notificationKey)) launchPkg(ctx,item.appPackage)
            return
        }
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(item.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { android.widget.Toast.makeText(ctx,"Bağlantıyı açabilecek uygulama bulunamadı.",android.widget.Toast.LENGTH_SHORT).show() }
    }
    fun open(item: HayFeedEntry, start:String="İçerik") {
        if(!isMessenger(item.appPackage)) { read=read+item.id; HayFeedStore.saveSet(ctx,"read",read) }
        detailStart=if(start=="İçerik" && (hayFeedYoutubeId(item.link).isNotBlank() || item.mediaUrl.startsWith("https://"))) "İzle" else start;itemDialog=item
    }
    fun updateSources(next: List<HayFeedSource>) { sources=next; HayFeedStore.saveSources(ctx,next) }
    fun disconnectMessenger(pkg:String) {
        val ids=sources.filter { it.appPackage==pkg }.map { it.id }
        saved=saved.filterNot { id -> ids.any { id.startsWith(it+"|") } }.toSet()
        followed=followed.filterNot { id -> ids.any { id.startsWith(it+"|") } }.toSet()
        read=read.filterNot { id -> ids.any { id.startsWith(it+"|") } }.toSet()
        HayFeedStore.saveSet(ctx,"saved",saved);HayFeedStore.saveSet(ctx,"followed",followed);HayFeedStore.saveSet(ctx,"read",read)
        appEntries=appEntries.filterKeys { it !in ids }; messageReveal=false
        updateSources(sources.filterNot { it.appPackage==pkg })
    }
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
                                val items=withContext(Dispatchers.IO) { HayFeedReader.load(source,ctx) }
                                val merged=if(source.provider=="mastodon_home") items else (items+cached[source.id].orEmpty().filter { it.id in saved || it.id in followed }).distinctBy { it.id }.take(200)
                                cached=cached+(source.id to merged)
                                if(source.provider!="mastodon_home") withContext(Dispatchers.IO) { HayFeedStore.cache(ctx,source,merged) }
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
    LaunchedEffect(mode) { if(mode!="Mesajlar") messageReveal=false }
    LaunchedEffect(sources,mode,messageReveal) {
        while(true) {
            appAccess=HayalNotificationListener.accessAllowed(ctx)
            val selected=sources.filter { it.enabled && it.appPackage.isNotBlank() }
            val ordinary=selected.filterNot { isMessenger(it.appPackage) }
            val notices=if(appAccess && ordinary.isNotEmpty()) HayalNotificationListener.items.toList().filterNot { isMessenger(it.packageName) } else emptyList()
            val messages=if(appAccess && mode=="Mesajlar" && messageReveal) HayalNotificationListener.activeFeedMessages(ctx,selected.filter { isMessenger(it.appPackage) }.map { it.appPackage }.toSet()) else emptyList()
            val videoPackages=ordinary.filter{it.kind=="Videolar"}.map{it.appPackage}.toSet()
            val published=if(videoPackages.isNotEmpty())withContext(Dispatchers.IO){TvContentRepository.readPublishedPrograms(ctx).filter{it.packageName in videoPackages}}else emptyList()
            val media=if(appAccess && videoPackages.isNotEmpty())withContext(Dispatchers.IO){HayFeedAppMedia.read(ctx,videoPackages)}else emptyList()
            appEntries=selected.associate { source ->
                val notificationCards=(notices+messages).filter { it.packageName==source.appPackage && !it.isMediaPlayback }.map { n ->
                    HayFeedEntry(source.id+"|"+n.key+"|"+n.time,source.id,n.title,"",n.body,"","",n.time,n.key,n.packageName,localArt=n.image)
                }
                val activeCards=media.filter{it.pkg==source.appPackage}.map{m->
                    HayFeedEntry(source.id+"|session|"+m.id,source.id,m.title,"",m.subtitle,m.image,"",m.time,appPackage=m.pkg,remoteId=m.id,localArt=m.bitmap,mediaSession=true)
                }
                val tvCards=published.filter{it.packageName==source.appPackage && it.title.isNotBlank() && activeCards.none{m->m.title.equals(it.title,true)}}.map{m->
                    HayFeedEntry(source.id+"|tv|"+m.id,source.id,m.title,"",m.description,m.posterUri.takeIf{it.startsWith("https://")}.orEmpty(),"",m.lastEngagement,appPackage=m.packageName,tvPublished=true)
                }
                source.id to (activeCards+notificationCards+tvCards).distinctBy{it.id}
            }
            delay(5000L)
        }
    }
    val sourceMap=sources.associateBy { it.id }
    val all=sources.filter { it.enabled && !isMessenger(it.appPackage) }.flatMap { if(it.appPackage.isNotBlank()) appEntries[it.id].orEmpty() else cached[it.id].orEmpty() }.distinctBy { it.id }.sortedByDescending { it.time }
    val blockedWords=blocked.split(',').map { it.trim() }.filter { it.isNotBlank() }
    val interestWords=interests.split(',').map { it.trim() }.filter { it.isNotBlank() }
    val visible=all.filter { item ->
        val text=item.title+" "+item.description
        (category=="Tümü" || category=="Takip Ettiklerim" || sourceMap[item.source]?.kind==category) &&
        (category!="Takip Ettiklerim" || item.id in followed) &&
        (mode!="Kaydedilen" || item.id in saved) && (mode!="Okunmamış" || item.id !in read) &&
        (mode!="İlgi alanlarım" || interestWords.isEmpty() || interestWords.any { text.contains(it,true) }) &&
        (mode!="Popüler" || item.likes>=0 || item.replies>=0 || item.shares>=0) &&
        (query.isBlank() || text.contains(query.trim(),true)) && blockedWords.none { text.contains(it,true) }
    }.let { entries -> if(mode=="Popüler") entries.sortedByDescending { maxOf(0L,it.likes)+maxOf(0L,it.replies)+maxOf(0L,it.shares) } else entries }
    BackHandler { if(search) { search=false; query="" } else if(mode!="Yeni" || category!="Tümü") { mode="Yeni";category="Tümü";query="" } else onBack() }
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackgroundBrush(theme))) {
        val compact=maxWidth<720.dp
        val sideWidth=if(compact) 46.dp else 132.dp
        val dashboardHeight=maxHeight
        val threePanels=maxWidth>=740.dp
        val fourPanels=maxWidth>=1000.dp
        Row(Modifier.fillMaxSize().padding(5.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Column(Modifier.width(sideWidth).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).border(1.dp,hayalOutline(theme),RoundedCornerShape(12.dp)).padding(4.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                if(!compact) Text("HAYFEED",color=homeFocus(theme),fontSize=17.sp,fontWeight=FontWeight.Black,modifier=Modifier.padding(5.dp))
                val nav=listOf("Yeni" to Icons.Rounded.Home,"İlgi alanlarım" to Icons.Rounded.Star,"Popüler" to Icons.Rounded.TrendingUp,"Okunmamış" to Icons.Rounded.MarkEmailUnread,"Kaynaklarım" to Icons.Rounded.List,"Kaydedilen" to Icons.Rounded.Bookmark,"Mesajlar" to Icons.Rounded.Forum,"Hesaplar" to Icons.Rounded.Person,"Bağlantılar" to Icons.Rounded.Link,"Cihaz Eşleştirme" to Icons.Rounded.QrCode,"Ayarlar" to Icons.Rounded.Settings)
                nav.forEach { (label,icon) ->
                    FocusBox(Modifier.fillMaxWidth().height(if(compact) 42.dp else 38.dp),RoundedCornerShape(8.dp),selected=mode==label,onClick={when(label){"Bağlantılar"->servicesOpen=true;"Cihaz Eşleştirme"->pairingOpen=true;else->{mode=label;category="Tümü";query=""}}}) { focused ->
                        Row(Modifier.fillMaxSize().padding(horizontal=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(compact) Arrangement.Center else Arrangement.Start) {
                            Icon(icon,label,tint=if(focused || mode==label) homeFocus(theme) else homeInk(theme),modifier=Modifier.size(19.dp))
                            if(!compact) { Spacer(Modifier.width(6.dp)); Text(when(label){"Yeni"->"Ana Akış";"İlgi alanlarım"->"Keşfet";else->label},color=homeInk(theme),fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis) }
                        }
                    }
                }
                GlassButton(if(compact) "+" else "Kaynak ekle",Icons.Rounded.Add,Modifier.fillMaxWidth()) { mode="Kaynaklarım" }
                GlassButton(if(compact) "" else "Yenile",Icons.Rounded.Refresh,Modifier.fillMaxWidth()) { refresh++ }
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("HAYFEED",color=homeInk(theme),fontSize=if(compact) 21.sp else 27.sp,fontWeight=FontWeight.Black)
                        Text("Birleşik içerik ve sosyal medya • ${all.count { it.id !in read }} okunmamış",color=homeMuted(theme),fontSize=11.sp,maxLines=1)
                    }
                    if(!compact) HayFeedHeaderStatus(ui)
                    if(!compact) HayFeedSmallAction("Bildirimler",Icons.Rounded.Notifications){mode="Okunmamış";category="Tümü"}
                    GlassButton("Ara",Icons.Rounded.Search) { search=!search; if(!search) query="" }
                    GlassButton("Geri",Icons.Rounded.ArrowBack,onClick=onBack)
                }
                if(search) {
                    val (editing,gate)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(query,{query=it},readOnly=!editing,singleLine=true,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Akışlarda ara")})
                    HayFeedTvTextActions(query,onValueChange={query=it})
                }
                if(mode=="Mesajlar") {
                    val connected=sources.filter { it.enabled && isMessenger(it.appPackage) }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        item { Text("Mesajlar",color=homeInk(theme),fontSize=22.sp,fontWeight=FontWeight.Bold);Text("Sadece bu cihazdaki seçili uygulamaların etkin mesaj bildirimleri.",color=homeMuted(theme),fontSize=12.sp) }
                        item { GlassButton("Mesajlaşma uygulamalarını yönet",Icons.Rounded.Person,Modifier.fillMaxWidth()) { mode="Hesaplar" } }
                        if(!appAccess) item { GlassButton("Android bildirim izni",Icons.Rounded.Notifications) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
                        if(connected.isEmpty()) item { Text("Önce Hesaplar bölümünden Telegram, WhatsApp veya başka bir uygulama seç.",color=homeMuted(theme)) }
                        else if(!messageReveal) item { Text("Özel mesajlar bu ekranda varsayılan olarak gizlidir. Ekranı gören herkes mesajları okuyabilir.",color=homeMuted(theme));GlassButton("Mesajları bu oturumda göster",Icons.Rounded.LockOpen,Modifier.fillMaxWidth()) { messageReveal=true } }
                        else {
                            item { GlassButton("Mesajları gizle",Icons.Rounded.Lock,Modifier.fillMaxWidth()) { messageReveal=false;appEntries=appEntries.filterKeys { id -> connected.none { it.id==id } } } }
                            val messages=connected.flatMap { appEntries[it.id].orEmpty() }.filter { query.isBlank() || (it.title+" "+it.description).contains(query,true) }.sortedByDescending { it.time }
                            if(messages.isEmpty()) item { Text("Etkin mesaj bildirimi yok. Eski sohbet geçmişi okunmaz.",color=homeMuted(theme)) }
                            items(messages,key={it.id}) { msg -> HayFeedCard(msg,sourceMap[msg.source]?.name.orEmpty(),false,false,{open(msg)},{open(msg)}) }
                        }
                    }
                } else if(mode=="Hesaplar") {
                    HayFeedAccounts(ctx,Modifier.weight(1f).fillMaxWidth(),messengerApps,sources,appAccess,onServices={servicesOpen=true},onWeb={webSitesOpen=true},onPairing={pairingOpen=true},onYoutube={youtubeConnect=true},onMessengerConnect={ messageConnect=it },onMessengerDisconnect={ disconnectMessenger(it) },onConnected={ host ->
                        val accountSource=HayFeedSource("mastodon-home","Mastodon • ana akış",host,"Sosyal",provider="mastodon_home")
                        cached=cached-accountSource.id; HayFeedStore.remove(ctx,accountSource)
                        updateSources(sources.filterNot { it.provider=="mastodon_home" }+accountSource); refresh++
                    },onDisconnected={
                        sources.filter { it.provider=="mastodon_home" }.forEach { HayFeedStore.remove(ctx,it);cached=cached-it.id }
                        saved=saved.filterNot { it.startsWith("mastodon-home|") }.toSet();followed=followed.filterNot { it.startsWith("mastodon-home|") }.toSet();read=read.filterNot { it.startsWith("mastodon-home|") }.toSet()
                        HayFeedStore.saveSet(ctx,"saved",saved);HayFeedStore.saveSet(ctx,"followed",followed);HayFeedStore.saveSet(ctx,"read",read)
                        updateSources(sources.filterNot { it.provider=="mastodon_home" })
                    })
                } else if(mode=="Ayarlar") {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        item { Text("HayFeed ayarları",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold) }
                        item { GlassButton(if(showActivity)"Haber ve durum paneli açık" else "Haber ve durum paneli kapalı",Icons.Rounded.Article,selected=showActivity){showActivity=!showActivity;HayFeedStore.saveNumber(ctx,"dashboard_activity",if(showActivity)1 else 0)} }
                        item { Text("Otomatik yenileme",color=homeInk(theme)); LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf(0,5,15,30,60,120)) { v -> GlassButton(if(v==0) "Elle" else "$v dk",Icons.Rounded.Timer,selected=interval==v) { interval=v;HayFeedStore.saveNumber(ctx,"interval",v) } } } }
                        item { Text("Panel başına kart sayısı",color=homeInk(theme)); Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) { listOf(2,3,4,6).forEach { v -> GlassButton(v.toString(),Icons.Rounded.Apps,selected=density==v) { density=v;HayFeedStore.saveNumber(ctx,"density",v) } } } }
                        item { val (editing,gate)=rememberHayFeedKeyboardGate(); OutlinedTextField(interests,{interests=it;HayFeedStore.saveString(ctx,"interests",it)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("İlgi alanları (virgülle)")}); HayFeedTvTextActions(interests,onValueChange={interests=it;HayFeedStore.saveString(ctx,"interests",it)}) }
                        item { val (editing,gate)=rememberHayFeedKeyboardGate(); OutlinedTextField(blocked,{blocked=it;HayFeedStore.saveString(ctx,"blocked",it)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Gizlenecek kelimeler (virgülle)")}); HayFeedTvTextActions(blocked,onValueChange={blocked=it;HayFeedStore.saveString(ctx,"blocked",it)}) }
                        item { GlassButton("Tümünü okundu işaretle",Icons.Rounded.DoneAll,Modifier.fillMaxWidth()) { read=read+all.map { it.id };HayFeedStore.saveSet(ctx,"read",read) } }
                        item { GlassButton("Kaynakları yönet",Icons.Rounded.List,Modifier.fillMaxWidth()) { mode="Kaynaklarım" } }
                        item { GlassButton("Bağlı hesaplar",Icons.Rounded.Person,Modifier.fillMaxWidth()) { mode="Hesaplar" } }
                        item { GlassButton("Uygulama bildirim izni",Icons.Rounded.Notifications,Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } }
                        item { Text("Akışlar açık RSS/Atom kaynaklarından alınır. Özel hesaplar ve giriş gerektiren konular için resmi bağlantı gerekir. Otomatik yenileme HayFeed açıkken çalışır.",color=homeMuted(theme),fontSize=12.sp) }
                    }
                } else if(mode=="Kaynaklarım") {
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        item { GlassButton("Platform seç",Icons.Rounded.Public) { servicesOpen=true } }
                        item { GlassButton("Hazır akış sistemleri",Icons.Rounded.Public) { bridgeOpen=true } }
                        item { GlassButton("Site / RSS ekle",Icons.Rounded.Add) { addSource() } }
                        item { GlassButton("Uygulama içe aktar",Icons.Rounded.Apps) { appQuery="";appPicker=true } }
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        items(sources,key={it.id}) { source ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(hayalSurfaceBrush(theme)).padding(9.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text(source.name,color=homeInk(theme),fontWeight=FontWeight.Bold)
                                Text(source.kind+" • "+(if(!source.enabled) "Kapalı" else if(source.appPackage.isNotBlank()) { if(appAccess || source.kind=="Videolar") (if(isMessenger(source.appPackage)) "Mesaj bağlantısı etkin" else "${appEntries[source.id].orEmpty().size} Android içeriği") else "Bildirim izni gerekli" } else status[source.id] ?: "Hazır"),color=homeMuted(theme),fontSize=11.sp)
                                Text(source.appPackage.ifBlank { source.url },color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                    item { GlassButton(if(source.enabled) "Durdur" else "Etkinleştir",Icons.Rounded.PlayArrow) { updateSources(sources.map { if(it.id==source.id) it.copy(enabled=!it.enabled) else it }) } }
                                    if(source.appPackage.isBlank() && source.provider.isBlank()) item { GlassButton("Düzenle",Icons.Rounded.Edit) { editor=source } }
                                    item { GlassButton("Sil",Icons.Rounded.Delete) { deleteSource=source } }
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        items(listOf("Tümü")+feedKinds+listOf("Takip Ettiklerim","Popüler","Kaynaklarım")) { label ->
                            GlassButton(label,feedIcon(label),selected=if(label=="Popüler")mode=="Popüler" else category==label && mode!="Popüler") { if(label=="Kaynaklarım") mode=label else if(label=="Popüler"){mode="Popüler";category="Tümü"} else {category=label;if(mode=="Popüler")mode="Yeni"} }
                        }
                    }
                    if(loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if(sources.isEmpty() && !(category=="Tümü" && mode=="Yeni" && query.isBlank())) {
                        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(hayalSurfaceBrush(theme)).padding(16.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.RssFeed,null,tint=homeFocus(theme),modifier=Modifier.size(48.dp))
                            Text("Kendi akışını oluştur",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)
                            Text("Forum, video kanalı, sosyal akış veya site ekle. Yalnızca gerçek kaynaklar gösterilir.",color=homeMuted(theme),fontSize=12.sp)
                            GlassButton("İlk kaynağı ekle",Icons.Rounded.Add) { mode="Kaynaklarım" }
                        }
                    } else if(visible.isEmpty() && !(category=="Tümü" && mode=="Yeni" && query.isBlank())) {
                        Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(if(loading) "Akışlar alınıyor…" else if(mode=="Popüler") "Kaynaklar henüz etkileşim sayısı paylaşmadı" else "Bu filtrede içerik yok",color=homeInk(theme),fontSize=17.sp)
                            Text("Kaynaklarım bölümünden erişim durumunu kontrol et.",color=homeMuted(theme),fontSize=12.sp)
                            GlassButton("Kaynaklarım",Icons.Rounded.List) { mode="Kaynaklarım" }
                        }
                    } else {
                        val dashboard=category=="Tümü" && mode=="Yeni" && query.isBlank()
                        LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            if(dashboard) {
                                val videos=visible.filter { sourceMap[it.source]?.kind=="Videolar" }
                                val social=visible.filter { sourceMap[it.source]?.kind=="Sosyal" }
                                val forums=visible.filter { sourceMap[it.source]?.kind=="Forumlar" }
                                val sites=visible.filter { sourceMap[it.source]?.kind=="Siteler" }
                                val nameOf:(HayFeedEntry)->String={sourceMap[it.source]?.name.orEmpty()}
                                val detail:(HayFeedEntry,String)->Unit={item,tab->open(item,tab)}
                                val saveItem:(HayFeedEntry)->Unit={toggle("saved",it.id)}
                                item {
                                    val panelHeight=if(threePanels) (dashboardHeight-165.dp).coerceIn(300.dp,440.dp) else 300.dp
                                    if(threePanels) {
                                        Row(Modifier.fillMaxWidth().height(panelHeight),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                            HayFeedFeaturePanel("Videolar","Videolar",videos,density,saved,nameOf,detail,saveItem,{category="Videolar"},{addSource("Videolar")},Modifier.weight(1.15f).fillMaxHeight())
                                            HayFeedFeaturePanel("Sosyal Medya","Sosyal",social,density,saved,nameOf,detail,saveItem,{category="Sosyal"},{addSource("Sosyal")},Modifier.weight(1.08f).fillMaxHeight())
                                            HayFeedForumPanel(forums,density,saved,nameOf,detail,saveItem,{category="Forumlar"},{forumPicker=true},Modifier.weight(1f).fillMaxHeight())
                                            if(fourPanels && showActivity) HayFeedActivityPanel(sites,all.count{it.id !in read},sources.count{it.enabled},all.count{it.id in saved},nameOf,detail,{category="Siteler"},{mode="Okunmamış"},Modifier.weight(.91f).fillMaxHeight())
                                        }
                                    } else {
                                        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                            HayFeedFeaturePanel("Videolar","Videolar",videos,density,saved,nameOf,detail,saveItem,{category="Videolar"},{addSource("Videolar")},Modifier.fillMaxWidth().height(panelHeight))
                                            HayFeedFeaturePanel("Sosyal Medya","Sosyal",social,density,saved,nameOf,detail,saveItem,{category="Sosyal"},{addSource("Sosyal")},Modifier.fillMaxWidth().height(panelHeight))
                                            HayFeedForumPanel(forums,density,saved,nameOf,detail,saveItem,{category="Forumlar"},{forumPicker=true},Modifier.fillMaxWidth().height(panelHeight))
                                        }
                                    }
                                }
                                item {
                                    HayFeedPanel(Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Link,null,tint=homeFocus(theme),modifier=Modifier.size(18.dp))
                                            Text("Hızlı Erişim • Platformlarım",color=homeInk(theme),fontWeight=FontWeight.Bold,fontSize=15.sp,modifier=Modifier.weight(1f).padding(start=6.dp))
                                            HayFeedSmallAction("Tümü",Icons.Rounded.ArrowForward){servicesOpen=true}
                                        }
                                        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                            items(hayFeedServices.sortedByDescending{it.name in webFavorites},key={it.name}){service->
                                                val linked=sources.any{it.enabled && it.appPackage in service.packages}
                                                FocusBox(Modifier.width(82.dp).height(56.dp),RoundedCornerShape(9.dp),selected=linked,onClick={serviceConfirm=service}) {
                                                    Column(Modifier.fillMaxSize().padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                                        Icon(if(service.kind=="Mesajlar") Icons.Rounded.Forum else feedIcon(service.kind),service.name,tint=homeFocus(theme),modifier=Modifier.size(20.dp))
                                                        Text(service.name,color=homeInk(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                            item{HayFeedSmallAction("Akış ekle",Icons.Rounded.RssFeed){bridgeOpen=true}}
                                            item{HayFeedSmallAction("Ekle",Icons.Rounded.Add){mode="Kaynaklarım"}}
                                        }
                                    }
                                }
                                if(!fourPanels && showActivity) item {
                                    HayFeedActivityPanel(sites,all.count{it.id !in read},sources.count{it.enabled},all.count{it.id in saved},nameOf,detail,{category="Siteler"},{mode="Okunmamış"},Modifier.fillMaxWidth().height(224.dp))
                                }
                                item {
                                    HayFeedPanel(Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment=Alignment.CenterVertically){
                                            Text("Takip Ettiklerim • Senin İçin",color=homeInk(theme),fontSize=15.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                                            HayFeedSmallAction("Keşfet",Icons.Rounded.Star){mode="İlgi alanlarım"}
                                        }
                                        val recommendations=visible.filter { it.id in followed || interestWords.any{word->(it.title+" "+it.description).contains(word,true)} }.ifEmpty{visible.take(12)}
                                        if(recommendations.isEmpty())Text("Kaynak eklediğinde gerçek içerikler burada görünür.",color=homeMuted(theme),fontSize=12.sp)
                                        else LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                            items(recommendations.take(12),key={it.id}){entry->
                                                FocusBox(Modifier.width(160.dp).height(110.dp),RoundedCornerShape(8.dp),onClick={open(entry)}) {
                                                    Column(Modifier.fillMaxSize().padding(5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                                                        HayFeedCover(entry,Modifier.fillMaxWidth().weight(1f))
                                                        Text(entry.title,color=homeInk(theme),fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                if(mode=="Popüler") item { Text("Popüler • kaynakların bildirdiği beğeni, yanıt ve paylaşım toplamına göre",color=homeMuted(theme),fontSize=12.sp) }
                                items(visible,key={it.id}) { item -> HayFeedCard(item,sourceMap[item.source]?.name.orEmpty(),item.id in saved,item.id in read,{open(item)},{open(item)}) }
                            }
                        }
                    }
                }
            }
        }
    }
    if(forumPicker) {
        AlertDialog(onDismissRequest={forumPicker=false},title={Text("Yeni konu • forum seç")},text={
            Column(Modifier.heightIn(max=340.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)){
                Text("Forum seç, HayFeed içinde bölüm ve konu oluşturma formunu aç. Site hesabı ve yazma izni gerekir.",fontSize=12.sp)
                sources.filter{it.enabled && it.kind=="Forumlar" && it.appPackage.isBlank()}.forEach{source->
                    GlassButton(source.name,Icons.Rounded.Forum,Modifier.fillMaxWidth()){forumPicker=false;forumWeb=source}
                }
                GlassButton("Forum kaynağı ekle",Icons.Rounded.Add,Modifier.fillMaxWidth()){forumPicker=false;addSource("Forumlar")}
            }
        },confirmButton={TextButton(onClick={forumPicker=false}){Text("Kapat")}})
    }
    forumWeb?.let { source ->
        val root=runCatching{URL(source.url).let{"https://"+it.host}}.getOrNull().orEmpty()
        Dialog(onDismissRequest={forumWeb=null},properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)){
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(10.dp)){
                GlassButton("Geri",Icons.Rounded.ArrowBack){forumWeb=null}
                if(root.isNotBlank())HayFeedNativeTopic(root,Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
    if(bridgeOpen) {
        HayFeedBridgeDialog(onClose={bridgeOpen=false},onAdd={label,url,kind ->
            bridgeOpen=false
            if(sources.none{it.url==url})updateSources(sources+HayFeedSource(UUID.randomUUID().toString(),label,url,kind))
            mode="Kaynaklarım";refresh++
        })
    }
    if(webSitesOpen) {
        Dialog(onDismissRequest={webSitesOpen=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                GlassButton("Geri",Icons.Rounded.ArrowBack){webSitesOpen=false}
                Text("API'siz web hesapları",color=homeInk(theme),fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text("Resmi sitelerde kendi hesabınla giriş yap. Sabitlenen bağlantı yalnızca kısayoldur; hesap oturumu doğrulandı anlamına gelmez.",color=homeMuted(theme),fontSize=12.sp)
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    items(hayFeedServices.sortedByDescending{it.name in webFavorites},key={it.name}){service->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Text(service.name,color=homeInk(theme),fontWeight=FontWeight.Bold)
                            Text(service.website,color=homeMuted(theme),fontSize=11.sp)
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                item{GlassButton("Resmi web girişi",Icons.Rounded.Public){webSitesOpen=false;serviceConfirm=service}}
                                item{GlassButton(if(service.name in webFavorites)"Kısayolu kaldır" else "Kısayolu kaydet",Icons.Rounded.Bookmark,selected=service.name in webFavorites){
                                    webFavorites=if(service.name in webFavorites)webFavorites-service.name else webFavorites+service.name
                                    HayFeedStore.saveSet(ctx,"web_shortcuts",webFavorites)
                                }}
                            }
                        }
                    }
                }
            }
        }
    }
    if(pairingOpen) {
        Dialog(onDismissRequest={pairingOpen=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                GlassButton("Geri",Icons.Rounded.ArrowBack){pairingOpen=false}
                Text("Cihaz eşleştirme merkezi",color=homeInk(theme),fontSize=22.sp,fontWeight=FontWeight.Bold)
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    items(hayFeedServices.filter{it.name in setOf("WhatsApp","Telegram","YouTube")},key={it.name}){service ->
                        Column(Modifier.fillMaxWidth().background(hayalSurfaceBrush(theme),RoundedCornerShape(12.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(service.name,color=homeInk(theme),fontWeight=FontWeight.Bold)
                            Text(when(service.name){"WhatsApp"->"Telefonda WhatsApp > Bağlı cihazlar > Cihaz bağla. Resmi web ekranında çıkan QR kodu okut.";"Telegram"->"Telefonda Telegram > Ayarlar > Cihazlar > Masaüstü cihazı bağla. Resmi web ekranındaki QR kodu okut.";else->"Kendi OAuth istemcinle Google TV kodu al; telefonda resmi adresi aç ve kodu gir."},color=homeMuted(theme),fontSize=12.sp)
                            GlassButton("Eşleştirmeyi aç",Icons.Rounded.PhoneAndroid,Modifier.fillMaxWidth()){pairingOpen=false;if(service.name=="YouTube")youtubeConnect=true else serviceConfirm=service}
                        }
                    }
                    item { Text("HayCast • telefon kumandası",color=homeInk(theme),fontWeight=FontWeight.Bold);Text("Genel kumanda bağlantısı ayrı tutulur; sosyal hesap oturumları veya özel mesajlar HayCast üzerinden aktarılmaz.",color=homeMuted(theme),fontSize=12.sp);GlassButton("HayCast eşleştirme",Icons.Rounded.QrCode){pairingOpen=false;ui.go("haycast")} }
                    item { Text("Diğer platformlar kendi resmi giriş veya OAuth yöntemini kullanır. Desteklenmeyen cihaz kodu oluşturulmaz.",color=homeMuted(theme),fontSize=12.sp) }
                }
            }
        }
    }
    if(youtubeConnect) HayFeedYoutubeConnect(onClose={youtubeConnect=false},onAdd={id,title->
        val url="https://www.youtube.com/feeds/videos.xml?channel_id="+id
        if(sources.none{it.url==url}) updateSources(sources+HayFeedSource(UUID.randomUUID().toString(),title,url,"Videolar"))
    })
    if(servicesOpen) {
        Dialog(onDismissRequest={servicesOpen=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) { GlassButton("Geri",Icons.Rounded.ArrowBack) {servicesOpen=false};Text("Platform bağlantıları",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(start=10.dp)) }
                Text("Her platformda gerçekten desteklenen bağlantıyı seç. Web oturumu, bildirim bağlantısı ve API akışı farklıdır.",color=homeMuted(theme),fontSize=12.sp)
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    items(hayFeedServices,key={it.name}) { service ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(service.name,color=homeInk(theme),fontWeight=FontWeight.Bold)
                            Text(service.help,color=homeMuted(theme),fontSize=11.sp)
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                if(service.kind!="Mesajlar") item { GlassButton("Akış ekle",Icons.Rounded.RssFeed) {
                                    val sample=when(service.name) {"Reddit"->"https://www.reddit.com/r/";"Bluesky"->"https://bsky.app/profile/";"YouTube"->"";else->service.website}
                                    editor=HayFeedSource(UUID.randomUUID().toString(),service.name,sample,service.kind);servicesOpen=false
                                } }
                                items(serviceApps.filter{it.packageName in service.packages},key={it.packageName}) { app ->
                                    val linked=sources.any{it.appPackage==app.packageName && it.enabled}
                                    GlassButton(if(linked) app.label+" • bağlı" else app.label+" • bildirim",Icons.Rounded.Notifications,selected=linked) {
                                        if(!linked) {servicesOpen=false;if(isMessenger(app.packageName))messageConnect=app else serviceApp=service to app}
                                        else {servicesOpen=false;mode=if(isMessenger(app.packageName))"Mesajlar" else "Kaynaklarım"}
                                    }
                                }
                                item { GlassButton("API\u0027siz web girişi",Icons.Rounded.Public) { servicesOpen=false;serviceConfirm=service } }
                                if(service.name=="YouTube") item { GlassButton("TV koduyla bağla",Icons.Rounded.QrCode){servicesOpen=false;youtubeConnect=true} }
                                if(service.name=="Mastodon") item { GlassButton("OAuth hesabı",Icons.Rounded.Person) {servicesOpen=false;mode="Hesaplar"} }
                            }
                        }
                    }
                }
            }
        }
    }
    serviceApp?.let { (service,app) ->
        AlertDialog(onDismissRequest={serviceApp=null},title={Text(app.label+" bildirim bağlantısı")},text={Text("Yalnızca bu cihazdaki uygulama bildirimleri HayFeed'e aktarılır. Bu işlem tam hesap erişimi sağlamaz.")},confirmButton={TextButton(onClick={
            val existing=sources.firstOrNull{it.appPackage==app.packageName}
            updateSources(if(existing==null)sources+HayFeedSource(UUID.randomUUID().toString(),app.label,"",service.kind,appPackage=app.packageName) else sources.map{if(it.id==existing.id)it.copy(enabled=true)else it})
            serviceApp=null;mode="Kaynaklarım"
            if(!appAccess)runCatching{ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
        }){Text("Bağla")}},dismissButton={TextButton(onClick={serviceApp=null}){Text("Vazgeç")}})
    }
    serviceConfirm?.let { service ->
        AlertDialog(onDismissRequest={serviceConfirm=null},title={Text(service.name+" • resmi web girişi")},text={
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(service.website,color=homeInk(theme),fontSize=12.sp)
                Text("API anahtarı gerekmez. Giriş, yorum, mesaj ve diğer işlemler sitenin kendi izinleriyle yapılır. HayFeed web oturumunu API akışına dönüştürmez.")
                if(service.name=="YouTube") Text("Google hesabı girişi resmi tarayıcıda veya YouTube uygulamasında yapılır. Tarayıcı oturumu HayFeed'e kopyalanmaz.",fontSize=12.sp)
                else Text("Site WebView girişini desteklemezse resmi tarayıcıyı kullan. Ortak TV'de işin bitince sitenin kendi Çıkış yap / Bağlı cihazı kaldır seçeneğini kullan.",fontSize=12.sp)
                GlassButton("Resmi tarayıcı / uygulama",Icons.Rounded.OpenInNew,Modifier.fillMaxWidth()){
                    runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(service.website)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
                        .onFailure{android.widget.Toast.makeText(ctx,"Bu adresi açacak tarayıcı bulunamadı.",android.widget.Toast.LENGTH_SHORT).show()}
                    serviceConfirm=null
                }
            }
        },confirmButton={if(service.name!="YouTube")TextButton(onClick={serviceConfirm=null;serviceWeb=service}){Text("HayFeed içinde aç")}},dismissButton={TextButton(onClick={serviceConfirm=null}){Text("Vazgeç")}})
    }
    serviceWeb?.let { service ->
        Dialog(onDismissRequest={serviceWeb=null},properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)) {
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    GlassButton("Kapat",Icons.Rounded.Close) {serviceWeb=null}
                    GlassButton("Resmi tarayıcı",Icons.Rounded.OpenInNew) {runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(service.website)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}}
                }
                HayFeedWebContent(service.website,Uri.parse(service.website).host.orEmpty(),Modifier.weight(1f).fillMaxWidth(),desktop=service.kind=="Mesajlar")
            }
        }
    }
    if(appPicker) {
        AlertDialog(onDismissRequest={appPicker=false},title={Text("Uygulama içe aktar")},text={
            Column(Modifier.heightIn(max=360.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("Cihazda kurulu uygulamayı seç. İzinli paylaşım ve yorum bildirimleri, görseller, video kategorisinde etkin medya oturumları ve Android TV kartları otomatik aktarılır. Uygulamanın özel hesabı taranmaz; içerikler HayFeed disk önbelleğine yazılmaz.",fontSize=11.sp)
                if(!appAccess) GlassButton("Bildirim erişimini aç",Icons.Rounded.Notifications,Modifier.fillMaxWidth()) { runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                val (editing,gate)=rememberHayFeedKeyboardGate()
                OutlinedTextField(appQuery,{appQuery=it},readOnly=!editing,singleLine=true,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Uygulama ara")})
                HayFeedTvTextActions(appQuery,onValueChange={appQuery=it})
                LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) { items(feedKinds) { k -> GlassButton(k,feedIcon(k),selected=appKind==k) { appKind=k } } }
                LazyColumn(Modifier.weight(1f,fill=false),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    items(installedApps.filter { (it.label.contains(appQuery,true) || it.packageName.contains(appQuery,true)) && sources.none { source -> source.appPackage==it.packageName && source.enabled } },key={it.packageName}) { app ->
                        GlassButton(app.label,Icons.Rounded.Apps,Modifier.fillMaxWidth()) { if(isMessenger(app.packageName)) { appPicker=false;messageConnect=app } else { val existing=sources.firstOrNull{it.appPackage==app.packageName};val kind=hayFeedServices.firstOrNull{app.packageName in it.packages}?.kind?.takeIf{it in feedKinds} ?: appKind;updateSources(if(existing==null)sources+HayFeedSource(UUID.randomUUID().toString(),app.label,"",kind,appPackage=app.packageName)else sources.map{if(it.id==existing.id)it.copy(enabled=true,kind=kind)else it}); appPicker=false; mode="Kaynaklarım";if(!appAccess)runCatching{ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))} } }
                    }
                }
            }
        },confirmButton={TextButton(onClick={appPicker=false}){Text("Kapat")}})
    }
    messageConnect?.let { app ->
        AlertDialog(onDismissRequest={messageConnect=null},title={Text(app.label+" bağlantısı")},text={Text("HayFeed bu cihazdaki etkin mesaj bildirimlerini yalnızca Mesajlar ekranında, sen göster dediğinde okuyacak. Desteklenen bildirimlere yanıt gönderebilirsin. Sohbet geçmişi veya diğer cihazların mesajları eşitlenmez; mesaj metni HayFeed önbelleğine kaydedilmez.")},confirmButton={TextButton(onClick={
            val existing=sources.firstOrNull{it.appPackage==app.packageName}
            updateSources(if(existing==null)sources+HayFeedSource(UUID.randomUUID().toString(),app.label,"","Mesajlar",appPackage=app.packageName,provider="messenger_notifications") else sources.map{if(it.id==existing.id)it.copy(enabled=true,kind="Mesajlar",provider="messenger_notifications")else it})
            messageConnect=null;mode="Mesajlar";messageReveal=false
            if(!appAccess) runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }){Text("Bağla")}},dismissButton={TextButton(onClick={messageConnect=null}){Text("Vazgeç")}})
    }
    editor?.let { original ->
        var name by remember(original.id) { mutableStateOf(original.name) }
        var address by remember(original.id) { mutableStateOf(original.url) }
        var kind by remember(original.id) { mutableStateOf(original.kind) }
        var error by remember(original.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest={editor=null},title={Text("Kaynak ekle / düzenle")},text={
            Column(Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                if(sources.none{it.id==original.id}){
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        item{GlassButton("URL / RSS",Icons.Rounded.Link,selected=true){}}
                        item{GlassButton("Uygulama içe aktar",Icons.Rounded.Apps){appKind=kind;appQuery="";editor=null;appPicker=true}}
                        item{GlassButton("Hazır akış",Icons.Rounded.RssFeed){editor=null;bridgeOpen=true}}
                    }
                }
                val (ne,ng)=rememberHayFeedKeyboardGate(); val (ae,ag)=rememberHayFeedKeyboardGate()
                OutlinedTextField(name,{name=it.take(80)},readOnly=!ne,singleLine=true,modifier=Modifier.fillMaxWidth().then(ng),label={Text("Kaynak adı")})
                HayFeedTvTextActions(name,onValueChange={name=it.take(80)})
                OutlinedTextField(address,{address=it.take(2048)},readOnly=!ae,singleLine=true,modifier=Modifier.fillMaxWidth().then(ag),label={Text("HTTPS site / RSS / YouTube kanal ID")})
                HayFeedTvTextActions(address,onValueChange={address=it.take(2048)})
                LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) { items(feedKinds) { k -> GlassButton(k,feedIcon(k),selected=kind==k) { kind=k } } }
                Text("Forum/site adresi, RSS/Atom, YouTube kanal bağlantısı veya UC kimliği, Bluesky profil bağlantısı ya da Mastodon profil adresi ekle. Anahtar gerekmez.",fontSize=11.sp)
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
        HayFeedDetail(item,sourceMap[item.source]?.name.orEmpty(),item.id in saved,item.id in followed,sourceMap[item.source]?.takeIf { it.provider=="mastodon_home" }?.url.orEmpty(),
            initialTab=detailStart,onSave={toggle("saved",item.id)},onFollow={toggle("followed",item.id)},onExternal={openExternal(item)},onClose={itemDialog=null;detailStart="İçerik"})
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
            if(item.localArt!=null) androidx.compose.foundation.Image(item.localArt.asImageBitmap(),contentDescription=null,modifier=Modifier.size(76.dp,52.dp).clip(RoundedCornerShape(6.dp)),contentScale=ContentScale.Crop)
            else if(item.image.isNotBlank()) AsyncImage(model=item.image,contentDescription=null,modifier=Modifier.size(76.dp,52.dp).clip(RoundedCornerShape(6.dp)),contentScale=ContentScale.Crop)
            else Icon(Icons.Rounded.Article,null,tint=homeFocus(theme),modifier=Modifier.size(24.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text(item.title,color=homeInk(theme),fontWeight=if(read) FontWeight.Normal else FontWeight.Bold,fontSize=13.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(source+if(item.time>0) " • "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(java.util.Date(item.time)) else "",color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(item.description.isNotBlank()) Text(item.description,color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                HayFeedMetrics(item)
            }
            if(saved) Icon(Icons.Rounded.Bookmark,"Kaydedildi",tint=homeFocus(theme),modifier=Modifier.size(16.dp))
            FocusBox(Modifier.size(30.dp),RoundedCornerShape(7.dp),onClick=onEdit) { Icon(Icons.Rounded.MoreVert,"İçerik seçenekleri",tint=homeInk(theme),modifier=Modifier.align(Alignment.Center).size(18.dp)) }
        }
    }
}

/** The feed reader is the default; the user explicitly opens the original site's interactive view. */
@Composable
private fun HayFeedDetail(item: HayFeedEntry, source: String, saved: Boolean, followed: Boolean, mastodonHost: String, initialTab:String, onSave: ()->Unit, onFollow: ()->Unit, onExternal: ()->Unit, onClose: ()->Unit) {
    val theme=LocalTheme.current
    val ctx=LocalContext.current
    val trustedHost=remember(item.link) { runCatching { URL(item.link).takeIf { it.protocol=="https" && it.userInfo==null }?.host?.lowercase() }.getOrNull().orEmpty() }
    val youtubeId=remember(item.link){hayFeedYoutubeId(item.link)}
    val publicReader=item.appPackage.isBlank() && trustedHost.isNotBlank() && youtubeId.isBlank() && mastodonHost.isBlank() && trustedHost!="bsky.app" && !hayFeedAccountPath(Uri.parse(item.link))
    val nativeReplies=(mastodonHost.isNotBlank() && item.remoteId.isNotBlank()) || (trustedHost=="bsky.app" && Uri.parse(item.link).pathSegments.size==4)
    val scope=rememberCoroutineScope()
    var mastodonAction by remember(item.id) { mutableStateOf(if(mastodonHost.isNotBlank() && item.remoteId.isNotBlank() && initialTab in setOf("favourite","reply")) initialTab else "") }
    var mastodonText by remember(item.id) { mutableStateOf("") }
    var mastodonBusy by remember(item.id) { mutableStateOf(false) }
    var mastodonStatus by remember(item.id) { mutableStateOf("") }
    var tab by rememberSaveable(item.id) { mutableStateOf(when(initialTab){"İzle"->if(youtubeId.isNotBlank())"YouTube" else if(item.mediaUrl.startsWith("https://"))"Medya" else if(trustedHost.isNotBlank())"Kaynak" else "İçerik";"Yorumlar"->if(nativeReplies)"Yorumlar" else "İçerik";"Kaynak"->if(!publicReader && trustedHost.isNotBlank())"Kaynak" else "İçerik";"favourite","reply"->if(publicReader || mastodonHost.isNotBlank())"İçerik" else if(trustedHost.isNotBlank())"Kaynak" else "İçerik";else->"İçerik"}) }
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
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=if(isMessenger(item.appPackage) || mastodonHost.isNotBlank() || publicReader) androidx.compose.ui.window.SecureFlagPolicy.SecureOn else androidx.compose.ui.window.SecureFlagPolicy.Inherit)) {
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
                if(youtubeId.isNotBlank()) item { GlassButton("YouTube izle",Icons.Rounded.PlayArrow,selected=tab=="YouTube") {tab="YouTube"} }
                if(item.mediaUrl.startsWith("https://") && youtubeId.isBlank()) item { GlassButton("İzle / Dinle",Icons.Rounded.PlayArrow,selected=tab=="Medya") { tab="Medya" } }
                if(nativeReplies) item { GlassButton("Yorumlar",Icons.Rounded.Forum,selected=tab=="Yorumlar"){tab="Yorumlar"} }
                if(trustedHost.isNotBlank() && !publicReader) item { GlassButton("Kaynakta etkileşim",Icons.Rounded.Forum,selected=tab=="Kaynak") { tab="Kaynak" } }
                if(!isMessenger(item.appPackage)) item { GlassButton(if(saved) "Kaydedildi" else "Kaydet",Icons.Rounded.Bookmark,selected=saved,onClick=onSave) }
                if(!isMessenger(item.appPackage)) item { GlassButton(if(followed) "Takip ediliyor" else "Takip et",Icons.Rounded.Star,selected=followed,onClick=onFollow) }
                if(trustedHost.isNotBlank()) item { GlassButton("Paylaş",Icons.Rounded.Share){hayFeedShare(ctx,item)} }
                item { GlassButton("Harici aç",Icons.Rounded.OpenInNew,onClick=onExternal) }
            }
            when(tab) {
                "YouTube" -> HayFeedYoutubePlayer(youtubeId,Modifier.weight(1f).fillMaxWidth())
                "Medya" -> HayFeedMedia(item.mediaUrl,Modifier.weight(1f).fillMaxWidth())
                "Yorumlar" -> HayFeedRepliesPanel(item,mastodonHost,Modifier.weight(1f).fillMaxWidth(),onWeb={tab="Kaynak"},onReply={mastodonText="";mastodonAction="reply"})
                "Kaynak" -> HayFeedWebContent(item.link,trustedHost,Modifier.weight(1f).fillMaxWidth())
                else -> if(publicReader) HayFeedNativeReader(item,Modifier.weight(1f).fillMaxWidth(),initialAction=initialTab) else LazyColumn(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(item.localArt!=null) item {
                        androidx.compose.foundation.Image(item.localArt.asImageBitmap(),contentDescription=item.title,modifier=Modifier.fillMaxWidth().heightIn(max=240.dp),contentScale=ContentScale.Fit)
                    } else if(item.image.isNotBlank()) item {
                        AsyncImage(model=item.image,contentDescription=item.title,modifier=Modifier.fillMaxWidth().heightIn(max=210.dp).clip(RoundedCornerShape(12.dp)),contentScale=ContentScale.Fit)
                    }
                    item { HayFeedMetrics(item) }
                    item { Text(item.description.ifBlank { "Kaynak bu içerik için ayrıntı paylaşmamış." },color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp) }
                    if(item.appPackage.isBlank() && trustedHost.isNotBlank()) item {
                        Text("Akışın sunduğu metin burada gösterilir. Konunun tamamı, yorumlar, yanıtlar ve tepkiler için kaynak görünümünü kullan; site oturumu ve izinleri geçerlidir.",color=homeMuted(theme),fontSize=12.sp)
                        GlassButton("HayFeed içinde konuyu aç",Icons.Rounded.Forum,Modifier.fillMaxWidth()) { tab="Kaynak" }
                    }
                    if(mastodonHost.isNotBlank() && item.remoteId.isNotBlank()) item {
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            item { GlassButton("Beğen",Icons.Rounded.Favorite) { mastodonAction="favourite" } }
                            item { GlassButton("Beğeniyi kaldır",Icons.Rounded.FavoriteBorder) { mastodonAction="unfavourite" } }
                            item { GlassButton("Yanıtla",Icons.Rounded.Forum) { mastodonText=""; mastodonAction="reply" } }
                        }
                        if(mastodonStatus.isNotBlank()) Text(mastodonStatus,color=homeInk(theme),fontSize=12.sp)
                    }
                    if(item.mediaSession) item { HayFeedAppMediaControls(item) }
                    if(item.tvPublished) item { Text("Android TV içerik kartı • Kaynak doğrudan video adresi sunmuyor.",color=homeMuted(theme),fontSize=12.sp) }
                    if(item.appPackage.isNotBlank() && !item.mediaSession && !item.tvPublished) {
                        items(actions,key={it.index}) { action ->
                            GlassButton(action.title,if(action.reply) Icons.Rounded.Forum else Icons.Rounded.Favorite,Modifier.fillMaxWidth()) { reply="";chosen=action }
                        }
                        if(actions.isEmpty()) item { Text("Bu bildirim doğrudan yanıt veya tepki eylemi sunmuyor ya da artık etkin değil.",color=homeMuted(theme),fontSize=12.sp) }
                        if(message.isNotBlank()) item { Text(message,color=homeInk(theme),fontSize=13.sp) }
                    }
                }
            }
        }
        if(mastodonAction.isNotBlank()) AlertDialog(onDismissRequest={if(!mastodonBusy) mastodonAction=""},title={Text("Mastodon • "+when(mastodonAction){"reply"->"Yanıtla";"favourite"->"Beğen";else->"Beğeniyi kaldır"})},text={
            Column { Text(item.title,maxLines=2); if(mastodonAction=="reply") { val (editing,gate)=rememberHayFeedKeyboardGate(); OutlinedTextField(mastodonText,{mastodonText=it.take(500)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Yanıt")});HayFeedTvTextActions(mastodonText,onValueChange={mastodonText=it.take(500)}) } }
        },confirmButton={TextButton(enabled=!mastodonBusy && (mastodonAction!="reply" || mastodonText.isNotBlank()),onClick={ val action=mastodonAction; val body=mastodonText; mastodonBusy=true; scope.launch { try { withContext(Dispatchers.IO) { HayFeedMastodon.action(ctx,mastodonHost,item.remoteId,action,body) };mastodonStatus="İşlem sunucu tarafından onaylandı.";mastodonAction="" } catch(c: CancellationException){throw c} catch(e: Exception){mastodonStatus=e.message.orEmpty();mastodonAction=""} finally{mastodonBusy=false} } }){Text(if(mastodonBusy) "Gönderiliyor…" else "Onayla")}},dismissButton={TextButton(enabled=!mastodonBusy,onClick={mastodonAction=""}){Text("Vazgeç")}})
        chosen?.let { action ->
            AlertDialog(onDismissRequest={chosen=null},title={Text(action.title+" • "+source)},text={
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(item.title,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(action.reply) {
                        val (editing,gate)=rememberHayFeedKeyboardGate()
                        OutlinedTextField(reply,{reply=it.take(4000)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Yanıtın")})
                        HayFeedTvTextActions(reply,onValueChange={reply=it.take(4000)})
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
private fun HayFeedWebContent(address: String, host: String, modifier: Modifier=Modifier, desktop:Boolean=false) {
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
        Text(runCatching{Uri.parse(currentUrl).buildUpon().clearQuery().fragment(null).build().toString()}.getOrDefault(host),color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            item { GlassButton("Önceki",Icons.Rounded.ArrowBack) { web?.let { if(it.canGoBack()) it.goBack() } } }
            item { GlassButton("Yenile",Icons.Rounded.Refresh) { web?.reload() } }
            item { GlassButton("Başlangıç",Icons.Rounded.Home) { web?.loadUrl(address) } }
            item { GlassButton("Resmi tarayıcı",Icons.Rounded.OpenInNew) { runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}.onFailure{notice="Tarayıcı bulunamadı."} } }
        }
        if(notice.isNotBlank()) Text(notice,color=homeMuted(theme),fontSize=12.sp)
        if(allowed(Uri.parse(address))) AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={
            WebView(ctx).apply {
                web=this
                settings.javaScriptEnabled=true
                settings.domStorageEnabled=true
                if(desktop) { settings.useWideViewPort=true;settings.loadWithOverviewMode=true }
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
                        val targetHost=request.url.host?.lowercase().orEmpty()
                        val googleLogin=targetHost=="accounts.google.com" || targetHost=="oauth2.googleapis.com"
                        val block=googleLogin || !allowed(request.url) || hayFeedNoticeAction(request.url)
                        if(block) notice=if(hayFeedNoticeAction(request.url)) "Bildirim kapatma bağlantısı engellendi; konu adresinde kalındı." else if(googleLogin) "Google hesabı için resmi tarayıcıyı kullan. Oturumlar ayrı tutulur." else "Başka adres engellendi. Resmi tarayıcıda devam edebilirsin."
                        return block
                    }
                    override fun onPageStarted(view: WebView,url: String?,favicon: android.graphics.Bitmap?) {
                        if(url!=null && (!allowed(Uri.parse(url)) || hayFeedNoticeAction(Uri.parse(url)))) { view.stopLoading(); notice="Güvenli olmayan yönlendirme engellendi.";return }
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

/** Mastodon native account connection: dynamic registration, OAuth authorization code + PKCE.
 * No shared application secret, no token in source settings/cache, no cross-origin redirects. */
private object HayFeedMastodon {
    private const val REDIRECT="urn:ietf:wg:oauth:2.0:oob"
    private const val SCOPES="read:accounts read:statuses write:statuses write:favourites"
    private const val ALIAS="hayfeed_mastodon_token_v1"
    data class Pending(val host:String,val client:String,val secret:String,val verifier:String,val state:String,val url:String)
    data class Account(val host:String,val token:String,val label:String)
    private fun origin(raw:String):String {
        val u=URL(if(raw.trim().contains("://")) raw.trim() else "https://"+raw.trim())
        require(u.protocol=="https" && u.userInfo==null && u.host.isNotBlank() && (u.port==-1 || u.port==443) && (u.path.isBlank() || u.path=="/") && u.query==null && u.ref==null) {"Yalnızca HTTPS sunucu adı girin."}
        return "https://"+u.host.lowercase()
    }
    private fun encode(values:Map<String,String>)=values.entries.joinToString("&"){Uri.encode(it.key)+"="+Uri.encode(it.value)}
    private fun request(host:String,path:String,token:String="",form:Map<String,String>?=null):String {
        val base=origin(host)
        require(path.startsWith("/") && !path.startsWith("//"))
        val c=URL(base+path).openConnection() as HttpURLConnection
        c.instanceFollowRedirects=false;c.connectTimeout=10000;c.readTimeout=12000
        c.setRequestProperty("Accept","application/json")
        if(token.isNotBlank()) c.setRequestProperty("Authorization","Bearer "+token)
        try {
            if(form!=null){c.requestMethod="POST";c.doOutput=true;c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.outputStream.use{it.write(encode(form).toByteArray(Charsets.UTF_8))}}
            require(c.responseCode in 200..299) {"Mastodon işlemi başarısız (HTTP "+c.responseCode+")."}
            val out=ByteArrayOutputStream()
            c.inputStream.use { input -> val buf=ByteArray(8192);while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=2*1024*1024){"Yanıt çok büyük."};out.write(buf,0,n)} }
            return out.toString("UTF-8")
        } finally { c.disconnect() }
    }
    private fun random():String = android.util.Base64.encodeToString(ByteArray(32).also { java.security.SecureRandom().nextBytes(it) },android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)
    fun begin(raw:String):Pending {
        val host=origin(raw)
        val app=JSONObject(request(host,"/api/v1/apps",form=mapOf("client_name" to "HayalOS HayFeed","redirect_uris" to REDIRECT,"scopes" to SCOPES)))
        val client=app.getString("client_id");val secret=app.optString("client_secret")
        val verifier=random();val state=random()
        val challenge=android.util.Base64.encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)
        val url=host+"/oauth/authorize?"+encode(mapOf("client_id" to client,"redirect_uri" to REDIRECT,"response_type" to "code","scope" to SCOPES,"state" to state,"code_challenge" to challenge,"code_challenge_method" to "S256"))
        return Pending(host,client,secret,verifier,state,url)
    }
    fun finish(ctx:Context,p:Pending,code:String):Account {
        val result=JSONObject(request(p.host,"/oauth/token",form=mapOf("grant_type" to "authorization_code","client_id" to p.client,"client_secret" to p.secret,"redirect_uri" to REDIRECT,"code" to code.trim(),"code_verifier" to p.verifier)))
        val token=result.getString("access_token")
        val profile=JSONObject(request(p.host,"/api/v1/accounts/verify_credentials",token))
        val account=Account(p.host,token,profile.optString("acct"))
        save(ctx,account)
        return account
    }
    private fun key():javax.crypto.SecretKey {
        val ks=java.security.KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(ALIAS,null) as? javax.crypto.SecretKey)?.let{return it}
        val gen=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore")
        gen.init(android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).build())
        return gen.generateKey()
    }
    private fun save(ctx:Context,a:Account) {
        val cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,key())
        val data=JSONObject().put("host",a.host).put("token",a.token).put("label",a.label).toString().toByteArray(Charsets.UTF_8)
        val encoded=android.util.Base64.encodeToString(cipher.iv+cipher.doFinal(data),android.util.Base64.NO_WRAP)
        check(ctx.getSharedPreferences("hayfeed_auth",0).edit().putString("mastodon",encoded).commit()) {"Hesap güvenli biçimde kaydedilemedi."}
    }
    fun account(ctx:Context):Account? = runCatching {
        val raw=ctx.getSharedPreferences("hayfeed_auth",0).getString("mastodon",null) ?: return null
        val bytes=android.util.Base64.decode(raw,android.util.Base64.NO_WRAP)
        val cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE,key(),javax.crypto.spec.GCMParameterSpec(128,bytes.copyOfRange(0,12)))
        val j=JSONObject(String(cipher.doFinal(bytes.copyOfRange(12,bytes.size)),Charsets.UTF_8))
        Account(j.getString("host"),j.getString("token"),j.getString("label"))
    }.getOrNull()
    fun disconnect(ctx:Context) { ctx.getSharedPreferences("hayfeed_auth",0).edit().remove("mastodon").commit() }
    fun timeline(ctx:Context,source:HayFeedSource):List<HayFeedEntry> {
        val a=account(ctx)?.takeIf{it.host==source.url} ?: error("Mastodon hesabını yeniden bağla.")
        val rows=JSONArray(request(a.host,"/api/v1/timelines/home?limit=40",a.token))
        return (0 until rows.length()).mapNotNull { i ->
            val outer=rows.optJSONObject(i) ?: return@mapNotNull null
            val post=outer.optJSONObject("reblog") ?: outer
            val id=post.optString("id")
            val url=post.optString("url").ifBlank { post.optString("uri") }
            if(id.isBlank() || !url.startsWith("https://"))return@mapNotNull null
            val body=android.text.Html.fromHtml(post.optString("content"),android.text.Html.FROM_HTML_MODE_LEGACY).toString()
            val warning=post.optString("spoiler_text")
            val sensitive=post.optBoolean("sensitive") || warning.isNotBlank()
            val attachment=post.optJSONArray("media_attachments")?.optJSONObject(0)
            val image=if(sensitive) "" else attachment?.optString("preview_url").orEmpty()
            val media=if(!sensitive && attachment?.optString("type") in setOf("video","audio","gifv")) attachment?.optString("url").orEmpty() else ""
            val date=post.optString("created_at")
            HayFeedEntry(source.id+"|"+id,source.id,if(sensitive) warning.ifBlank{"Hassas içerik"} else body.lineSequence().firstOrNull().orEmpty().take(160).ifBlank{"Mastodon paylaşımı"},url,if(sensitive) "İçerik uyarısı: "+warning+" • Kaynak görünümünde aç." else body,image.takeIf{it.startsWith("https://")}.orEmpty(),date,runCatching{java.time.Instant.parse(date).toEpochMilli()}.getOrDefault(0),mediaUrl=media.takeIf{it.startsWith("https://")}.orEmpty(),remoteId=id,likes=post.optLong("favourites_count",-1),replies=post.optLong("replies_count",-1),shares=post.optLong("reblogs_count",-1))
        }.distinctBy{it.id}
    }
    fun replies(ctx:Context,host:String,id:String):List<HayFeedReply> {
        val a=account(ctx)?.takeIf{it.host==host} ?: error("Hesap bağlı değil.")
        require(id.matches(Regex("[0-9]{1,40}")))
        val rows=JSONObject(request(a.host,"/api/v1/statuses/"+id+"/context",a.token)).optJSONArray("descendants") ?: error("Yanıt akışı alınamadı.")
        return (0 until minOf(rows.length(),100)).mapNotNull { i ->
            val row=rows.optJSONObject(i) ?: return@mapNotNull null
            val key=row.optString("id")
            if(key.isBlank())return@mapNotNull null
            val author=row.optJSONObject("account")?.optString("acct").orEmpty()
            val warning=row.optString("spoiler_text")
            val body=if(warning.isNotBlank() || row.optBoolean("sensitive"))"İçerik uyarısı: "+warning else org.jsoup.Jsoup.parse(row.optString("content")).text().take(4000)
            HayFeedReply(key,author,body,row.optString("created_at"),if(row.optString("in_reply_to_id")==id)0 else 1,row.optLong("favourites_count",-1))
        }.distinctBy{it.id}
    }
    fun action(ctx:Context,host:String,id:String,action:String,body:String) {
        val a=account(ctx)?.takeIf{it.host==host} ?: error("Hesap bağlı değil.")
        require(id.matches(Regex("[0-9]{1,40}")))
        if(action=="reply") {
            require(body.isNotBlank())
            // Preserve the original audience (never broaden private/unlisted visibility).
            val parent=JSONObject(request(a.host,"/api/v1/statuses/"+id,a.token))
            val originalVisibility=parent.optString("visibility")
            require(originalVisibility in setOf("public","unlisted","private","direct")) {"Gönderi görünürlüğü doğrulanamadı."}
            val visibility=if(originalVisibility=="direct") "direct" else "private"
            val author=parent.optJSONObject("account")?.optString("acct").orEmpty()
            val text=if(author.isNotBlank() && !body.contains("@"+author)) "@"+author+" "+body else body
            val posted=JSONObject(request(a.host,"/api/v1/statuses",a.token,mapOf("status" to text,"in_reply_to_id" to id,"visibility" to visibility)))
            require(posted.optString("id").isNotBlank()){"Yanıt doğrulanamadı."}
        } else {
            require(action in setOf("favourite","unfavourite"))
            val result=JSONObject(request(a.host,"/api/v1/statuses/"+id+"/"+action,a.token,emptyMap()))
            require(result.optBoolean("favourited")==(action=="favourite")){"Tepki doğrulanamadı."}
        }
    }
}

@Composable
private fun HayFeedAccounts(ctx:Context,modifier:Modifier,messengers:List<MediaFeedApp>,sources:List<HayFeedSource>,appAccess:Boolean,onServices:()->Unit,onWeb:()->Unit,onPairing:()->Unit,onYoutube:()->Unit,onMessengerConnect:(MediaFeedApp)->Unit,onMessengerDisconnect:(String)->Unit,onConnected:(String)->Unit,onDisconnected:()->Unit) {
    val theme=LocalTheme.current
    val scope=rememberCoroutineScope()
    var account by remember { mutableStateOf(HayFeedMastodon.account(ctx)) }
    var host by rememberSaveable { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<HayFeedMastodon.Pending?>(null) }
    var busy by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("") }
    LazyColumn(modifier,verticalArrangement=Arrangement.spacedBy(8.dp)) {
        item { Text("Bağlı hesaplar",color=homeInk(theme),fontSize=22.sp,fontWeight=FontWeight.Bold);GlassButton("API\u0027siz web hesapları",Icons.Rounded.Public,Modifier.fillMaxWidth(),onClick=onWeb);GlassButton("Tüm platformlar",Icons.Rounded.Public,Modifier.fillMaxWidth(),onClick=onServices);GlassButton("Cihaz eşleştirme",Icons.Rounded.QrCode,Modifier.fillMaxWidth(),onClick=onPairing) }
        item { Text("Mesajlaşma uygulamaları",color=homeInk(theme),fontWeight=FontWeight.Bold);Text("Telegram, WhatsApp, Signal ve diğer desteklenen kurulu uygulamalar. Android bildirim bağlantısı; hesap geçmişi senkronizasyonu değildir.",color=homeMuted(theme),fontSize=12.sp) }
        if(messengers.isEmpty()) item { Text("Bu cihazda desteklenen mesajlaşma uygulaması bulunamadı.",color=homeMuted(theme)) }
        items(messengers,key={it.packageName}) { app ->
            val connected=sources.any { it.appPackage==app.packageName && it.enabled }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(hayalSurfaceBrush(theme)).padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(app.label,color=homeInk(theme),fontWeight=FontWeight.Bold)
                Text(if(!connected) "Bağlı değil" else if(appAccess) "Bildirim bağlantısı etkin" else "Bildirim izni gerekli",color=homeMuted(theme),fontSize=12.sp)
                GlassButton(if(connected) "Bağlantıyı kaldır" else "Bağla",if(connected) Icons.Rounded.Close else Icons.Rounded.Add) { if(connected) onMessengerDisconnect(app.packageName) else onMessengerConnect(app) }
            }
        }
        item { Text("Mastodon • resmi OAuth",color=homeInk(theme),fontWeight=FontWeight.Bold) }
        if(account!=null) item {
            Text(account?.label.orEmpty()+" • "+account?.host.orEmpty(),color=homeInk(theme))
            GlassButton("Bağlantıyı kaldır",Icons.Rounded.Close) { HayFeedMastodon.disconnect(ctx);account=null;pending=null;onDisconnected() }
            Text("Hesap erişimini sunucunun yetkili uygulamalar sayfasından da iptal edebilirsin.",color=homeMuted(theme),fontSize=11.sp)
        } else item {
            val (editing,gate)=rememberHayFeedKeyboardGate()
            OutlinedTextField(host,{host=it},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Mastodon sunucusu (örn. mastodon.social)")},singleLine=true)
            HayFeedTvTextActions(host,onValueChange={host=it})
            Button(enabled=!busy && host.isNotBlank(),onClick={busy=true;scope.launch {try { val p=withContext(Dispatchers.IO){HayFeedMastodon.begin(host)};pending=p;ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(p.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));info="Tarayıcıda yetki verip gösterilen kodu gir." }catch(c:CancellationException){throw c}catch(e:Exception){info=e.message.orEmpty()}finally{busy=false}}}){Text("Hesabı bağla")}
            if(pending!=null) {
                val (ce,cg)=rememberHayFeedKeyboardGate()
                OutlinedTextField(code,{code=it.take(512)},readOnly=!ce,modifier=Modifier.fillMaxWidth().then(cg),label={Text("Yetkilendirme kodu")},singleLine=true)
                HayFeedTvTextActions(code,onValueChange={code=it.take(512)})
                Button(enabled=!busy && code.isNotBlank(),onClick={val p=pending?:return@Button;busy=true;scope.launch{try{val a=withContext(Dispatchers.IO){HayFeedMastodon.finish(ctx,p,code)};account=a;pending=null;code="";onConnected(a.host);info="Hesap bağlandı."}catch(c:CancellationException){throw c}catch(e:Exception){info=e.message.orEmpty()}finally{busy=false}}}){Text("Bağlantıyı tamamla")}
            }
        }
        if(info.isNotBlank()) item { Text(info,color=homeInk(theme),fontSize=12.sp) }
        item { Text("Bluesky",color=homeInk(theme),fontWeight=FontWeight.Bold);Text("Açık profiller anahtarsız okunur. Hesap yazma yetkisi henüz bağlanmadı.",color=homeMuted(theme)) }
        item { Text("YouTube",color=homeInk(theme),fontWeight=FontWeight.Bold);Text("Kanal RSS akışı anahtarsız. İsteyen kullanıcı kendi Google Cloud OAuth istemcisiyle aboneliklerini içe aktarabilir.",color=homeMuted(theme));GlassButton("TV koduyla bağla",Icons.Rounded.QrCode,Modifier.fillMaxWidth(),onClick=onYoutube) }
        item { Text("Instagram / Facebook / X / TikTok",color=homeInk(theme),fontWeight=FontWeight.Bold);Text("Resmi uygulama kaydı ve platform izinleri gerektirir. Açık kaynaklar veya entegre kaynak görünümü kullanılabilir.",color=homeMuted(theme)) }
    }
}

/** Official YouTube embed, not a stream extractor. Keep player branding and controls intact. */
@Composable
private fun HayFeedYoutubePlayer(videoId:String,modifier:Modifier=Modifier) {
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var web by remember(videoId){mutableStateOf<WebView?>(null)}
    var error by remember(videoId){mutableStateOf("")}
    DisposableEffect(videoId){onDispose{web?.let{v->v.stopLoading();v.onPause();(v.parent as? android.view.ViewGroup)?.removeView(v);v.destroy()};web=null}}
    Column(modifier,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("YouTube • resmi oynatıcı",color=homeInk(theme),fontSize=12.sp)
        if(error.isNotBlank())Text(error,color=homeMuted(theme),fontSize=12.sp)
        if(videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={
            WebView(ctx).apply {
                web=this
                settings.javaScriptEnabled=true;settings.domStorageEnabled=true
                settings.allowFileAccess=false;settings.allowContentAccess=false
                settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.javaScriptCanOpenWindowsAutomatically=false;settings.setSupportMultipleWindows(false)
                settings.mediaPlaybackRequiresUserGesture=true
                android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
                webChromeClient=object:WebChromeClient(){override fun onPermissionRequest(request:android.webkit.PermissionRequest){request.deny()}}
                webViewClient=object:WebViewClient(){
                    override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                        if(!request.isForMainFrame)return request.url.scheme!="https"
                        return request.url.scheme!="https" || request.url.host!="www.youtube.com" || request.url.path!="/embed/"+videoId
                    }
                    override fun onReceivedError(view:WebView,request:WebResourceRequest,e:android.webkit.WebResourceError){if(request.isForMainFrame)error="YouTube oynatıcısı açılamadı."}
                    override fun onReceivedSslError(view:WebView,handler:android.webkit.SslErrorHandler,e:android.net.http.SslError){handler.cancel();error="Güvenli bağlantı kurulamadı."}
                }
                loadUrl("https://www.youtube.com/embed/"+videoId+"?autoplay=0&playsinline=1",mapOf("Referer" to "https://"+ctx.packageName))
            }
        })
    }
}

/** User-owned Google TV OAuth application; credentials and tokens are session-only.
 * Requests go directly to Google's official endpoints. No HayFeed backend required. */
private object HayFeedYoutubeDevice {
    data class Grant(val device:String,val code:String,val verification:String,val expiresAt:Long,val interval:Int)
    data class Channel(val id:String,val title:String)
    private fun request(url:String,form:Map<String,String>?=null,token:String=""):JSONObject {
        val c=URL(url).openConnection() as HttpURLConnection
        c.instanceFollowRedirects=false;c.connectTimeout=10000;c.readTimeout=20000
        c.setRequestProperty("Accept","application/json")
        if(token.isNotBlank())c.setRequestProperty("Authorization","Bearer "+token)
        try {
            if(form!=null){
                c.requestMethod="POST";c.doOutput=true;c.setRequestProperty("Content-Type","application/x-www-form-urlencoded")
                c.outputStream.use{it.write(form.entries.joinToString("&"){e->Uri.encode(e.key)+"="+Uri.encode(e.value)}.toByteArray(Charsets.UTF_8))}
            }
            val status=c.responseCode
            val out=ByteArrayOutputStream()
            (if(status in 200..299)c.inputStream else c.errorStream)?.use{stream->val buf=ByteArray(8192);while(true){val n=stream.read(buf);if(n<0)break;require(out.size()+n<=2*1024*1024){"Yanıt çok büyük."};out.write(buf,0,n)}}
            val j=runCatching{JSONObject(out.toString("UTF-8"))}.getOrElse{error("Google bağlantısı başarısız (HTTP "+status+").")}
            if(status !in 200..299 && !j.has("error"))error("Google bağlantısı başarısız (HTTP "+status+").")
            return j
        } finally {c.disconnect()}
    }
    fun start(client:String):Grant {
        require(client.matches(Regex("[A-Za-z0-9._-]+[.]apps[.]googleusercontent[.]com"))){"Geçerli TV OAuth istemci kimliği girin."}
        val j=request("https://oauth2.googleapis.com/device/code",mapOf("client_id" to client,"scope" to "https://www.googleapis.com/auth/youtube.readonly"))
        require(!j.has("error")){"Google cihaz kodu vermedi: "+j.optString("error")}
        val url=j.optString("verification_url").ifBlank{j.optString("verification_uri")}
        val u=URL(url)
        require(u.protocol=="https" && u.userInfo==null && u.host in setOf("www.google.com","google.com","accounts.google.com","g.co") && (u.port==-1 || u.port==443)){"Yetkilendirme adresi doğrulanamadı."}
        return Grant(j.getString("device_code"),j.getString("user_code"),url,android.os.SystemClock.elapsedRealtime()+j.getLong("expires_in").coerceIn(1,1800)*1000,j.optInt("interval",5).coerceIn(5,120))
    }
    suspend fun poll(client:String,secret:String,g:Grant):String {
        var interval=g.interval
        while(android.os.SystemClock.elapsedRealtime()<g.expiresAt){
            delay(interval*1000L)
            if(android.os.SystemClock.elapsedRealtime()>=g.expiresAt)break
            val j=withContext(Dispatchers.IO){request("https://oauth2.googleapis.com/token",mapOf("client_id" to client,"client_secret" to secret,"device_code" to g.device,"grant_type" to "urn:ietf:params:oauth:grant-type:device_code"))}
            val token=j.optString("access_token")
            if(token.isNotBlank())return token
            when(val failure=j.optString("error")){"authorization_pending"->Unit;"slow_down"->interval=(interval+5).coerceAtMost(120);"access_denied"->error("Yetki reddedildi.");"expired_token"->error("Cihaz kodunun süresi doldu.");else->error("Google yetkilendirmesi başarısız: "+failure)}
        }
        error("Cihaz kodunun süresi doldu.")
    }
    fun subscriptions(token:String):List<Channel> {
        val channels=mutableListOf<Channel>()
        var page=""
        repeat(10){
            val j=request("https://www.googleapis.com/youtube/v3/subscriptions?part=snippet&mine=true&maxResults=50"+if(page.isBlank())"" else "&pageToken="+Uri.encode(page),token=token)
            require(!j.has("error")){"YouTube abonelik erişimi başarısız. API etkinliğini ve izinleri kontrol et."}
            val a=j.optJSONArray("items") ?: return channels
            for(i in 0 until a.length()){
                val snippet=a.optJSONObject(i)?.optJSONObject("snippet") ?: continue
                val id=snippet.optJSONObject("resourceId")?.optString("channelId").orEmpty()
                if(id.matches(Regex("UC[A-Za-z0-9_-]{22}")))channels.add(Channel(id,snippet.optString("title").ifBlank{id}))
            }
            page=j.optString("nextPageToken");if(page.isBlank())return channels.distinctBy{it.id}
        }
        return channels.distinctBy{it.id}
    }
}
@Composable
private fun HayFeedYoutubeConnect(onClose:()->Unit,onAdd:(String,String)->Unit) {
    val theme=LocalTheme.current
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var client by remember{mutableStateOf("")}
    var secret by remember{mutableStateOf("")}
    var grant by remember{mutableStateOf<HayFeedYoutubeDevice.Grant?>(null)}
    var busy by remember{mutableStateOf(false)}
    var info by remember{mutableStateOf("")}
    var channels by remember{mutableStateOf(emptyList<HayFeedYoutubeDevice.Channel>())}
    var selected by remember{mutableStateOf(emptySet<String>())}
    val qr=remember(grant?.verification){grant?.verification?.let{runCatching{HayTvPhoneRemote.qrCode(it,360)}.getOrNull()}}
    val setupQr=remember{runCatching{HayTvPhoneRemote.qrCode("https://console.cloud.google.com/",300)}.getOrNull()}
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)){
        Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            GlassButton("Geri / iptal",Icons.Rounded.ArrowBack,onClick=onClose)
            Text("YouTube • kendi API bağlantın",color=homeInk(theme),fontSize=22.sp,fontWeight=FontWeight.Bold)
            if(info.isNotBlank())Text(info,color=homeMuted(theme),fontSize=12.sp)
            if(grant!=null){
                Text(grant!!.code,color=homeInk(theme),fontSize=32.sp,fontWeight=FontWeight.Bold)
                Text(grant!!.verification,color=homeInk(theme),fontSize=13.sp)
                if(qr!=null) androidx.compose.foundation.Image(qr.asImageBitmap(),contentDescription="Google resmi yetkilendirme adresi QR",modifier=Modifier.size(150.dp))
                Text("Telefonunda Google adresini aç, TV kodunu gir ve abonelik okuma iznini onayla.",color=homeMuted(theme))
            } else if(channels.isEmpty()){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text("Bu özellik isteğe bağlıdır. Kendi Google Cloud projen ve kotan kullanılır. HayalOS geliştiricisinin API anahtarı veya sunucusu gerekmez.",color=homeMuted(theme),fontSize=12.sp)
                    Text("1. Google Cloud Console'da proje oluştur. 2. YouTube Data API v3'ü etkinleştir. 3. Google Auth Platform'da test hesabını ekle. 4. TVs and Limited Input devices türünde OAuth istemcisi oluştur. 5. Aşağıdaki alanları doldur.",color=homeInk(theme),fontSize=12.sp)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        if(setupQr!=null) androidx.compose.foundation.Image(setupQr.asImageBitmap(),contentDescription="Google Cloud kurulum QR",modifier=Modifier.size(100.dp))
                        GlassButton("Google Cloud Console",Icons.Rounded.OpenInNew){runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://console.cloud.google.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}}
                    }
                    val (edit1,gate1)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(client,{client=it.take(512)},readOnly=!edit1,modifier=Modifier.fillMaxWidth().then(gate1),singleLine=true,label={Text("Kendi OAuth Client ID")})
                    HayFeedTvTextActions(client,onValueChange={client=it.take(512)})
                    // Secret uses the system keyboard only; no custom text-edit/copy actions.
                    OutlinedTextField(secret,{secret=it.take(512)},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Kendi OAuth Client Secret")},visualTransformation=androidx.compose.ui.text.input.PasswordVisualTransformation(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Password))
                    Text("Google hesabının parolasını girme. İstemci bilgileri ve erişim tokenı diske kaydedilmez; yalnızca seçtiğin kanal RSS kaynakları saklanır.",color=homeMuted(theme),fontSize=11.sp)
                    Button(enabled=!busy && client.isNotBlank() && secret.isNotBlank(),onClick={
                        busy=true;info="";val id=client.trim();val credential=secret.trim()
                        scope.launch {try{
                            val g=withContext(Dispatchers.IO){HayFeedYoutubeDevice.start(id)};grant=g
                            val token=HayFeedYoutubeDevice.poll(id,credential,g)
                            channels=withContext(Dispatchers.IO){HayFeedYoutubeDevice.subscriptions(token)}
                            info=if(channels.isEmpty())"Yetki alındı, ancak abonelik bulunamadı." else "Aboneliklerden HayFeed'e eklemek istediklerini seç."
                        }catch(c:CancellationException){throw c}catch(e:Exception){info=e.message.orEmpty()}finally{busy=false;grant=null;secret=""}}
                    }){Text(if(busy)"Bağlanıyor…" else "Resmi cihaz kodu al")}
                }
            } else {
                GlassButton("Seçilenleri akışa ekle",Icons.Rounded.Add,Modifier.fillMaxWidth()){channels.filter{it.id in selected}.forEach{onAdd(it.id,it.title)};onClose()}
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    items(channels,key={it.id}){channel->GlassButton(channel.title,Icons.Rounded.PlayArrow,Modifier.fillMaxWidth(),selected=channel.id in selected){selected=if(channel.id in selected)selected-channel.id else selected+channel.id}}
                }
            }
        }
    }
}

/** Remote open-source feed generators are optional user-selected services, never a shared HayalOS API. */
@Composable
private fun HayFeedBridgeDialog(onClose:()->Unit,onAdd:(String,String,String)->Unit){
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var choice by remember{mutableStateOf("RSSHub")}
    var instance by remember{mutableStateOf("")}
    var route by remember{mutableStateOf("")}
    var label by remember{mutableStateOf("")}
    var kind by remember{mutableStateOf("Sosyal")}
    var error by remember{mutableStateOf("")}
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            GlassButton("Geri",Icons.Rounded.ArrowBack,onClick=onClose)
            Text("Hazır açık kaynak akış sistemleri",color=homeInk(theme),fontSize=21.sp,fontWeight=FontWeight.Bold)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                listOf("RSSHub","RSS-Bridge","FreshRSS").forEach{v->GlassButton(v,Icons.Rounded.Public,selected=choice==v){choice=v;instance="";route="";error=""}}
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text(when(choice){
                    "RSSHub"->"Kullanmak istediğin HTTPS RSSHub sunucusu ve resmi rota. Örnek: /telegram/channel/kanaladi (yalnızca açık kanallar)."
                    "RSS-Bridge"->"Kendi seçtiğin RSS-Bridge arayüzünde akış üret, çıkan tam RSS/Atom/JSON Feed adresini aşağıya yapıştır."
                    else->"FreshRSS'teki erişime açık RSS çıktısının tam HTTPS adresini ekle. Özel hesap senkronizasyonu değildir."
                },color=homeMuted(theme),fontSize=12.sp)
                GlassButton("GitHub projesi",Icons.Rounded.OpenInNew){
                    val url=when(choice){"RSSHub"->"https://github.com/DIYgod/RSSHub";"RSS-Bridge"->"https://github.com/RSS-Bridge/rss-bridge";else->"https://github.com/FreshRSS/FreshRSS"}
                    runCatching{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
                }
                Text("Bu hizmetler ayrı sunucularda çalışır. HayalOS hiçbir örneği zorunlu tutmaz. Yalnızca güvendiğin sunucuyu seç; parola, özel oturum çerezi veya kişisel mesaj adresi girme. Hizmetin kullanılabilirliği ve izinleri kendi sağlayıcısına bağlıdır.",color=homeMuted(theme),fontSize=12.sp)
                val (ed1,g1)=rememberHayFeedKeyboardGate()
                OutlinedTextField(instance,{instance=it.take(2048)},readOnly=!ed1,modifier=Modifier.fillMaxWidth().then(g1),singleLine=true,label={Text(if(choice=="RSSHub")"RSSHub HTTPS sunucu adresi" else "Tam açık akış adresi")})
                HayFeedTvTextActions(instance,onValueChange={instance=it.take(2048)})
                if(choice=="RSSHub"){
                    val (ed2,g2)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(route,{route=it.take(1024)},readOnly=!ed2,modifier=Modifier.fillMaxWidth().then(g2),singleLine=true,label={Text("Belgelenmiş RSSHub rotası")})
                    HayFeedTvTextActions(route,onValueChange={route=it.take(1024)})
                }
                val (ed3,g3)=rememberHayFeedKeyboardGate()
                OutlinedTextField(label,{label=it.take(80)},readOnly=!ed3,modifier=Modifier.fillMaxWidth().then(g3),singleLine=true,label={Text("Kaynak adı")})
                HayFeedTvTextActions(label,onValueChange={label=it.take(80)})
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(feedKinds){k->GlassButton(k,Icons.Rounded.Public,selected=kind==k){kind=k}}}
                if(error.isNotBlank())Text(error,color=homeInk(theme))
                GlassButton("Akışı ekle",Icons.Rounded.Add,Modifier.fillMaxWidth()){
                    runCatching{
                        val root=URL(instance.trim())
                        require(root.protocol=="https" && root.host.isNotBlank() && root.userInfo==null && root.ref==null){"Geçerli HTTPS adresi gir."}
                        val url=if(choice=="RSSHub"){
                            val path=route.trim().removePrefix("rsshub://").trimStart('/')
                            require(root.query==null && path.isNotBlank() && !path.contains("://") && !path.contains("..") && !path.contains('#')){"Geçerli RSSHub rotası gir."}
                            instance.trim().trimEnd('/')+"/"+path
                        }else instance.trim()
                        onAdd(label.trim().ifBlank{choice},url,kind)
                    }.onFailure{error=it.message.orEmpty()}
                }
            }
        }
    }
}

private fun hayFeedShare(ctx:Context,item:HayFeedEntry){
    if(!item.link.startsWith("https://"))return
    runCatching{ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,item.title+"\n"+item.link),"İçeriği paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
}
@Composable
private fun HayFeedSmallAction(label:String,icon:ImageVector,onClick:()->Unit){
    val theme=LocalTheme.current
    FocusBox(Modifier.height(30.dp),RoundedCornerShape(7.dp),onClick=onClick){focused->
        Row(Modifier.padding(horizontal=6.dp,vertical=4.dp).align(Alignment.Center),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
            Icon(icon,label,tint=if(focused)homeFocus(theme)else homeInk(theme),modifier=Modifier.size(15.dp))
            if(label.isNotBlank())Text(label,color=homeInk(theme),fontSize=10.sp,maxLines=1)
        }
    }
}
@Composable
private fun HayFeedPanel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    val theme=LocalTheme.current
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(hayalSurfaceBrush(theme)).border(1.dp,hayalOutline(theme),RoundedCornerShape(12.dp)).padding(7.dp),verticalArrangement=Arrangement.spacedBy(5.dp),content=content)
}
@Composable
private fun HayFeedPanelHeader(title:String,icon:ImageVector,onAll:()->Unit){
    val theme=LocalTheme.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Icon(icon,null,tint=homeFocus(theme),modifier=Modifier.size(19.dp))
        Text(title,color=homeInk(theme),fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).padding(start=5.dp))
        HayFeedSmallAction("Tümü",Icons.Rounded.ArrowForward,onAll)
    }
}
@Composable
private fun HayFeedCover(entry:HayFeedEntry,modifier:Modifier){
    val theme=LocalTheme.current
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(homeFocus(theme).copy(alpha=.12f)),contentAlignment=Alignment.Center){
        if(entry.localArt!=null) androidx.compose.foundation.Image(entry.localArt.asImageBitmap(),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        else if(entry.image.isNotBlank())AsyncImage(model=entry.image,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        if(hayFeedYoutubeId(entry.link).isNotBlank() || entry.mediaUrl.isNotBlank())Icon(Icons.Rounded.PlayCircle,"Oynat",tint=androidx.compose.ui.graphics.Color.White,modifier=Modifier.size(34.dp))
        else if(entry.image.isBlank() && entry.localArt==null)Icon(Icons.Rounded.Article,null,tint=homeFocus(theme),modifier=Modifier.size(30.dp))
    }
}
@Composable
private fun HayFeedFeaturePanel(title:String,kind:String,entries:List<HayFeedEntry>,density:Int,saved:Set<String>,nameOf:(HayFeedEntry)->String,onDetail:(HayFeedEntry,String)->Unit,onSave:(HayFeedEntry)->Unit,onAll:()->Unit,onAdd:()->Unit,modifier:Modifier){
    val theme=LocalTheme.current
    val ctx=LocalContext.current
    var selectedId by remember(kind){mutableStateOf("")}
    val selected=entries.firstOrNull{it.id==selectedId}?:entries.firstOrNull()
    HayFeedPanel(modifier){
        HayFeedPanelHeader(title,feedIcon(kind),onAll)
        if(selected==null){
            Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                Icon(feedIcon(kind),null,tint=homeFocus(theme),modifier=Modifier.size(34.dp))
                Text("Henüz içerik yok",color=homeInk(theme),fontSize=13.sp)
                Text("Gerçek bir kaynak ekle.",color=homeMuted(theme),fontSize=11.sp)
                GlassButton("Kaynak ekle",Icons.Rounded.Add,onClick=onAdd)
            }
        }else{
            FocusBox(Modifier.fillMaxWidth().weight(1f),RoundedCornerShape(9.dp),onClick={onDetail(selected,if(kind=="Videolar")"İzle" else "İçerik")}){
                HayFeedCover(selected,Modifier.fillMaxSize().padding(3.dp))
            }
            Text(selected.title,color=homeInk(theme),fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(nameOf(selected),color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            HayFeedMetrics(selected)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(2.dp)){
                if(kind=="Videolar")item{HayFeedSmallAction(if(selected.mediaSession)"Medya kontrolü" else if(selected.tvPublished)"Ayrıntılar" else "İzle",Icons.Rounded.PlayArrow){onDetail(selected,"İzle")}}
                if(selected.link.startsWith("https://")){
                    item{HayFeedSmallAction("Yorum",Icons.Rounded.Forum){onDetail(selected,"Yorumlar")}}
                    item{HayFeedSmallAction("Yanıt",Icons.Rounded.Reply){onDetail(selected,"reply")}}
                    item{HayFeedSmallAction("Beğen",Icons.Rounded.FavoriteBorder){onDetail(selected,"favourite")}}
                    item{HayFeedSmallAction("Tepki",Icons.Rounded.EmojiEmotions){onDetail(selected,"Kaynak")}}
                    item{HayFeedSmallAction("Paylaş",Icons.Rounded.Share){hayFeedShare(ctx,selected)}}
                }
                item{HayFeedSmallAction(if(selected.id in saved)"Kayıtlı" else "Kaydet",Icons.Rounded.Bookmark){onSave(selected)}}
            }
            Text(if(selected.description.isBlank())"İçeriği açarak ayrıntıları görüntüle." else selected.description,color=homeMuted(theme),fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                items(entries.take(density),key={it.id}){entry->
                    FocusBox(Modifier.width(68.dp).height(42.dp),RoundedCornerShape(6.dp),selected=entry.id==selected.id,onClick={selectedId=entry.id},onLongClick={onDetail(entry,"İçerik")}){
                        HayFeedCover(entry,Modifier.fillMaxSize().padding(2.dp))
                    }
                }
            }
        }
    }
}
@Composable
private fun HayFeedForumPanel(entries:List<HayFeedEntry>,density:Int,saved:Set<String>,nameOf:(HayFeedEntry)->String,onDetail:(HayFeedEntry,String)->Unit,onSave:(HayFeedEntry)->Unit,onAll:()->Unit,onNew:()->Unit,modifier:Modifier){
    val theme=LocalTheme.current
    HayFeedPanel(modifier){
        HayFeedPanelHeader("Forumlar",Icons.Rounded.Forum,onAll)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
            if(entries.isEmpty())item{Text("Takip ettiğin forumların gerçek konuları burada görünür.",color=homeMuted(theme),fontSize=12.sp)}
            items(entries.take(density.coerceAtLeast(3)),key={it.id}){entry->
                HayFeedCard(entry,nameOf(entry),entry.id in saved,false,{onDetail(entry,"İçerik")},{onDetail(entry,"Yorumlar")})
                Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
                    HayFeedSmallAction("Yanıt",Icons.Rounded.Reply){onDetail(entry,"reply")}
                    HayFeedSmallAction("Tepki",Icons.Rounded.EmojiEmotions){onDetail(entry,"Kaynak")}
                    HayFeedSmallAction("",Icons.Rounded.Bookmark){onSave(entry)}
                }
            }
        }
        GlassButton("Yeni Konu Oluştur",Icons.Rounded.Add,Modifier.fillMaxWidth(),onClick=onNew)
    }
}
@Composable
private fun HayFeedActivityPanel(entries:List<HayFeedEntry>,unread:Int,sourceCount:Int,savedCount:Int,nameOf:(HayFeedEntry)->String,onDetail:(HayFeedEntry,String)->Unit,onAll:()->Unit,onUnread:()->Unit,modifier:Modifier){
    val theme=LocalTheme.current
    HayFeedPanel(modifier){
        HayFeedPanelHeader("Haberler • Siteler",Icons.Rounded.Article,onAll)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
            if(entries.isEmpty())item{Text("Haber ve site akışı ekle.",color=homeMuted(theme),fontSize=11.sp)}
            items(entries.take(4),key={it.id}){entry->HayFeedCard(entry,nameOf(entry),false,false,{onDetail(entry,"İçerik")},{onDetail(entry,"Kaynak")})}
        }
        HayFeedSmallAction("$unread okunmamış",Icons.Rounded.Notifications,onUnread)
        Text("$sourceCount etkin kaynak • $savedCount kayıt",color=homeMuted(theme),fontSize=11.sp)
    }
}

@Composable
private fun HayFeedHeaderStatus(ui:UiCtx){
    val theme=LocalTheme.current
    var now by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){while(true){delay(15000L);now=System.currentTimeMillis()}}
    val time=remember(now){java.text.SimpleDateFormat("HH:mm",java.util.Locale("tr","TR")).format(java.util.Date(now))}
    val date=remember(now){java.text.SimpleDateFormat("d MMM EEE",java.util.Locale("tr","TR")).format(java.util.Date(now))}
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        ui.live.weather?.let{weather->
            Column(horizontalAlignment=Alignment.End){
                Text("${weather.temp}°C",color=homeInk(theme),fontSize=14.sp,fontWeight=FontWeight.Bold)
                Text(ui.city.name,color=homeMuted(theme),fontSize=9.sp,maxLines=1)
            }
        }
        Column(horizontalAlignment=Alignment.End){
            Text(time,color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)
            Text(date,color=homeMuted(theme),fontSize=9.sp)
        }
    }
}

@Composable
private fun HayFeedMetrics(entry:HayFeedEntry){
    val theme=LocalTheme.current
    val values=listOf(entry.likes to "beğeni",entry.replies to "yanıt",entry.shares to "paylaşım").filter{it.first>=0}
    if(values.isNotEmpty())Text(values.joinToString(" • "){(count,label)->java.text.NumberFormat.getIntegerInstance(java.util.Locale("tr","TR")).format(count)+" "+label},color=homeMuted(theme),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable
private fun HayFeedRepliesPanel(entry:HayFeedEntry,mastodonHost:String,modifier:Modifier,onWeb:()->Unit,onReply:()->Unit){
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var refresh by remember(entry.id){mutableIntStateOf(0)}
    var replies by remember(entry.id){mutableStateOf(emptyList<HayFeedReply>())}
    var busy by remember(entry.id){mutableStateOf(true)}
    var failure by remember(entry.id){mutableStateOf("")}
    LaunchedEffect(entry.id,mastodonHost,refresh){
        busy=true;failure="";replies=emptyList()
        try{
            replies=withContext(Dispatchers.IO){if(mastodonHost.isNotBlank())HayFeedMastodon.replies(ctx,mastodonHost,entry.remoteId)else HayFeedReader.blueskyReplies(entry)}
        }catch(c:CancellationException){throw c}catch(e:Exception){failure=e.message.orEmpty().ifBlank{"Yanıtlar alınamadı."}}finally{busy=false}
    }
    Column(modifier,verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text("Yorumlar ve yanıtlar",color=homeInk(theme),fontWeight=FontWeight.Bold,fontSize=19.sp)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
            item{GlassButton("Yenile",Icons.Rounded.Refresh){refresh++}}
            if(mastodonHost.isNotBlank())item{GlassButton("Yanıt yaz",Icons.Rounded.Reply,onClick=onReply)}
            item{GlassButton("Resmi kaynak",Icons.Rounded.OpenInNew,onClick=onWeb)}
        }
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(failure.isNotBlank())Text(failure,color=homeMuted(theme),fontSize=13.sp)
        if(!busy && failure.isBlank() && replies.isEmpty())Text("Kaynak erişilebilir yanıt döndürmedi.",color=homeMuted(theme),fontSize=13.sp)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
            items(replies,key={it.id}){reply->
                HayFeedPanel(Modifier.fillMaxWidth().padding(start=(reply.depth.coerceIn(0,3)*12).dp)){
                    Text(reply.author.ifBlank{"Kaynak kullanıcısı"},color=homeFocus(theme),fontSize=13.sp,fontWeight=FontWeight.Bold)
                    Text(reply.text,color=homeInk(theme),fontSize=14.sp)
                    if(reply.date.isNotBlank())Text(reply.date.take(19).replace('T',' '),color=homeMuted(theme),fontSize=10.sp)
                    if(reply.likes>=0)Text(reply.likes.toString()+" beğeni",color=homeMuted(theme),fontSize=11.sp)
                }
            }
        }
        Text("Kaynağın sunduğu erişilebilir yanıtlar (en fazla 100). Bu liste diske kaydedilmez.",color=homeMuted(theme),fontSize=11.sp)
    }
}

private fun hayFeedNoticeAction(uri:Uri):Boolean {
    val path=(uri.path.orEmpty()+"/"+uri.query.orEmpty().substringBefore('&')).lowercase()
    return listOf("dismiss-notice","dismiss_notice","dismissnotice").any{path.contains(it)}
}
private fun hayFeedAccountPath(uri:Uri):Boolean {
    val path=uri.path.orEmpty().lowercase().trim('/')
    return hayFeedNoticeAction(uri) || path.substringBefore('/') in setOf("hesap","account","login","giris","giris-yap","register","kayit","logout","cikis")
}
private fun hayFeedContentAddress(base:String,raw:String,guid:String):String {
    fun valid(value:String):String {
        if(value.isBlank())return ""
        return runCatching {
            val u=URL(URL(base),value.trim())
            val uri=Uri.parse(u.toString())
            if(u.protocol!="https" || u.host.isBlank() || u.userInfo!=null || hayFeedAccountPath(uri) || u.path.endsWith(".rss",true) || u.path.endsWith(".xml",true)) "" else u.toString()
        }.getOrDefault("")
    }
    val a=valid(raw)
    val b=if(guid.startsWith("https://",true))valid(guid)else ""
    return if(a.isBlank() || (Uri.parse(a).path.orEmpty().trim('/').isBlank() && b.isNotBlank())) b else a
}
private data class HayFeedReaderMedia(val url:String,val type:String)
private data class HayFeedReaderPost(val author:String,val text:String,val media:List<HayFeedReaderMedia>,val reactions:List<HayFeedSiteReaction> = emptyList())
private data class HayFeedSiteReaction(val label:String,val address:String,val id:String)
private data class HayFeedReaderPage(val title:String,val posts:List<HayFeedReaderPost>,val next:String,val replyAvailable:Boolean=false)
private object HayFeedArticleReader {
    private fun safe(base:String,value:String):String {
        if(value.isBlank())return ""
        return runCatching{val u=URL(URL(base),value.trim());if(u.protocol=="https" && u.userInfo==null && u.host.isNotBlank())u.toString()else ""}.getOrDefault("")
    }
    private fun sameHost(a:String,b:String)=runCatching{URL(a).host.equals(URL(b).host,true)}.getOrDefault(false)
    private fun media(root:org.jsoup.nodes.Element,base:String):List<HayFeedReaderMedia>{
        val result=mutableListOf<HayFeedReaderMedia>()
        fun add(raw:String,type:String){
            val url=safe(base,raw);if(url.isNotBlank() && result.none{it.url==url} && result.size<30)result.add(HayFeedReaderMedia(url,type))
        }
        root.select("img").forEach{el->
            if(!el.hasClass("smilie") && !el.hasClass("avatar") && !el.hasClass("emoji")){
                val raw=listOf("data-src","data-url","data-lazy-src","src").map{el.attr(it)}.firstOrNull{it.isNotBlank() && !it.startsWith("data:")}.orEmpty()
                add(raw,"image")
            }
        }
        root.select("video[src],video source[src],audio[src],audio source[src]").forEach{el->add(el.attr("src"),"video")}
        root.select("iframe[src],a[href]").forEach{el->
            val url=safe(base,el.attr(if(el.tagName()=="iframe")"src" else "href"))
            if(hayFeedYoutubeId(url).isNotBlank())add(url,"youtube")
            else if(url.isNotBlank() && Uri.parse(url).path.orEmpty().lowercase().substringAfterLast('.') in setOf("mp4","webm","m3u8","mp3","m4a","ogg"))add(url,"video")
        }
        return result
    }
    private fun post(root:org.jsoup.nodes.Element,author:String,base:String):HayFeedReaderPost {
        val copy=root.clone()
        copy.select("script,style,form,nav,button,.message-signature,.message-footer,.advertisement,.bbCodeBlock--unfurl").remove()
        val assets=media(copy,base)
        val text=android.text.Html.fromHtml(org.jsoup.Jsoup.clean(copy.html(),org.jsoup.safety.Safelist.basic()),android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim().take(24000)
        return HayFeedReaderPost(author.take(120),text,assets)
    }
    fun load(address:String,authenticated:Boolean=false):HayFeedReaderPage {
        require(!hayFeedAccountPath(Uri.parse(address))){"Bu adres bir hesap ekranı; içerik bağlantısı gerekli."}
        val (resolved,html)=if(authenticated) HayFeedSiteSession.read(address) else HayFeedReader.download(address)
        require(sameHost(address,resolved) && !hayFeedAccountPath(Uri.parse(resolved))){"Kaynak giriş veya farklı siteye yönlendirdi."}
        val doc=org.jsoup.Jsoup.parse(html,resolved)
        val title=doc.selectFirst("h1.p-title-value,h1.entry-title,h1")?.text().orEmpty().ifBlank{doc.title()}
        val posts=mutableListOf<HayFeedReaderPost>()
        for(node in doc.select("article.message,article[data-post-id],.topic-post,.post").take(80)){
            val content=node.selectFirst(".message-body .bbWrapper,.message-content .bbWrapper,.message-body,.cooked,.postbody .content,.post-content") ?: continue
            val author=node.selectFirst(".message-name,.username,.names .username,.post-author,.author")?.text().orEmpty()
            val value=post(content,author,resolved).copy(reactions=if(authenticated)HayFeedSiteSession.reactions(node,resolved) else emptyList())
            if(value.text.isNotBlank() || value.media.isNotEmpty())posts.add(value)
        }
        if(posts.isEmpty()){
            val content=doc.selectFirst(".message-body .bbWrapper,.topic-body .cooked,article .entry-content,article .post-content,.article-body,.entry-content,article[itemprop=articleBody],main article,article")
            if(content!=null){val value=post(content,"",resolved);if(value.text.isNotBlank() || value.media.isNotEmpty())posts.add(value)}
        }
        require(posts.isNotEmpty()){"Kaynak okunabilir açık içerik vermedi. Akış özeti gösteriliyor."}
        val nextRaw=doc.selectFirst("a[rel=next],link[rel=next],a.pageNav-jump--next")?.attr("href").orEmpty()
        val next=safe(resolved,nextRaw).takeIf{it.isNotBlank() && sameHost(resolved,it) && !hayFeedAccountPath(Uri.parse(it)) && it!=resolved}.orEmpty()
        return HayFeedReaderPage(title,posts,next,authenticated && HayFeedSiteSession.replyForm(doc,resolved)!=null)
    }
}
@Composable
private fun HayFeedNativeReader(entry:HayFeedEntry,modifier:Modifier,initialAction:String){
    val theme=LocalTheme.current
    var address by remember(entry.id){mutableStateOf(entry.link)}
    var previous by remember(entry.id){mutableStateOf(emptyList<String>())}
    var reload by remember(entry.id){mutableIntStateOf(0)}
    var page by remember(entry.id){mutableStateOf<HayFeedReaderPage?>(null)}
    var loading by remember(entry.id){mutableStateOf(true)}
    var error by remember(entry.id){mutableStateOf("")}
    var viewing by remember(entry.id){mutableStateOf<HayFeedReaderMedia?>(null)}
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    val origin=remember(entry.link){HayFeedSiteSession.origin(entry.link)}
    var session by remember(origin){mutableStateOf(origin.isNotBlank() && origin in HayFeedSiteSession.enabled)}
    var login by remember(entry.id){mutableStateOf(false)}
    var composeReply by remember(entry.id){mutableStateOf(false)}
    var pendingReply by remember(entry.id){mutableStateOf(initialAction=="reply")}
    var reaction by remember(entry.id){mutableStateOf<HayFeedSiteReaction?>(null)}
    var draft by remember(entry.id){mutableStateOf("")}
    var sending by remember(entry.id){mutableStateOf(false)}
    var result by remember(entry.id){mutableStateOf("")}
    LaunchedEffect(address,reload,session){
        loading=true;error="";page=null
        try{page=withContext(Dispatchers.IO){HayFeedArticleReader.load(address,session)}}
        catch(c:CancellationException){throw c}
        catch(e:Exception){error=e.message.orEmpty().ifBlank{"İçerik alınamadı."}}
        finally{loading=false}
    }
    LaunchedEffect(page?.replyAvailable,loading,pendingReply){if(pendingReply && !loading){pendingReply=false;if(page?.replyAvailable==true)composeReply=true else result="Yanıt formu erişilebilir değil. Önce site hesabını bağla veya izinleri kontrol et."}}
    val asset=viewing
    if(asset!=null){
        Column(modifier,verticalArrangement=Arrangement.spacedBy(6.dp)){
            GlassButton("İçeriğe dön",Icons.Rounded.ArrowBack){viewing=null}
            when(asset.type){
                "image"->AsyncImage(model=asset.url,contentDescription="İçerik görseli",modifier=Modifier.weight(1f).fillMaxWidth(),contentScale=ContentScale.Fit)
                "youtube"->HayFeedYoutubePlayer(hayFeedYoutubeId(asset.url),Modifier.weight(1f).fillMaxWidth())
                else->HayFeedMedia(asset.url,Modifier.weight(1f).fillMaxWidth())
            }
        }
    }else Column(modifier,verticalArrangement=Arrangement.spacedBy(7.dp)){
        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
            item{GlassButton("Yenile",Icons.Rounded.Refresh){reload++}}
            if(previous.isNotEmpty())item{GlassButton("Önceki sayfa",Icons.Rounded.ArrowBack){address=previous.last();previous=previous.dropLast(1)}}
            if(!page?.next.isNullOrBlank())item{GlassButton("Sonraki sayfa",Icons.Rounded.ArrowForward){val next=page?.next.orEmpty();if(next.isNotBlank()){previous=previous+address;address=next}}}
            item{GlassButton(if(session)"Oturum yönetimi" else "Site hesabını bağla",Icons.Rounded.Person){login=true}}
            if(page?.replyAvailable==true)item{GlassButton("Yanıt / yorum yaz",Icons.Rounded.Reply){draft="";composeReply=true}}
            if(session)item{GlassButton("Oturumu ayır",Icons.Rounded.Close){HayFeedSiteSession.enabled.remove(origin);session=false;page=null;viewing=null;result="HayFeed oturum erişimi kapatıldı."}}
            if(!session || page?.replyAvailable!=true)item{GlassButton("Yazma desteği",Icons.Rounded.Info){result="Bu kaynakta yerel yazma formu bulunmadı. Hesabını bağla; site izin vermiyorsa işlem yapılamaz."}}
        }
        if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(result.isNotBlank())Text(result,color=homeInk(theme),fontSize=12.sp)
        if(error.isNotBlank())Text(error,color=homeMuted(theme),fontSize=12.sp)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
            val posts=page?.posts.orEmpty()
            if(posts.isEmpty()){
                if(entry.image.isNotBlank())item{FocusBox(Modifier.fillMaxWidth().height(180.dp),RoundedCornerShape(9.dp),onClick={viewing=HayFeedReaderMedia(entry.image,"image")}){AsyncImage(model=entry.image,contentDescription="Akış görseli",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}}
                item{Text(entry.description.ifBlank{"Akışta içerik özeti yok."},color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp)}
            }else{
                item{Text(page?.title.orEmpty().ifBlank{entry.title},color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)}
                items(posts.size){index->
                    val post=posts[index]
                    HayFeedPanel(Modifier.fillMaxWidth()){
                        if(post.author.isNotBlank())Text(post.author,color=homeFocus(theme),fontSize=14.sp,fontWeight=FontWeight.Bold)
                        if(post.text.isNotBlank())Text(post.text,color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp)
                        if(post.reactions.isNotEmpty())LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                            items(post.reactions,key={it.address}){option->HayFeedSmallAction(option.label,Icons.Rounded.EmojiEmotions){reaction=option}}
                        }
                        post.media.forEach{media->
                            if(media.type=="image")FocusBox(Modifier.fillMaxWidth().height(180.dp),RoundedCornerShape(8.dp),onClick={viewing=media}){
                                AsyncImage(model=media.url,contentDescription="Görseli büyüt",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
                            }else GlassButton("İzle / dinle",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){viewing=media}
                        }
                    }
                }
            }
        }
    }
    if(login && origin.isNotBlank()) {
        Dialog(onDismissRequest={login=false},properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)){
            Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text("Site hesabını bağla • "+origin,color=homeInk(theme),fontWeight=FontWeight.Bold)
                Text("Sadece giriş için resmi sayfa. HayFeed şifreni istemez. Giriş yaptıktan sonra oturum kullanımını onayla.",color=homeMuted(theme),fontSize=12.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    GlassButton("İptal",Icons.Rounded.Close){login=false}
                    GlassButton("Oturumu HayFeed'de kullan",Icons.Rounded.Check){
                        android.webkit.CookieManager.getInstance().flush()
                        HayFeedSiteSession.enabled.add(origin);session=true;login=false;reload++
                    }
                }
                HayFeedWebContent(address,Uri.parse(origin).host.orEmpty(),Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
    reaction?.let{option->AlertDialog(onDismissRequest={if(!sending)reaction=null},title={Text("Tepkiyi onayla")},text={Text("Seçili mesaja "+option.label+" tepkisini kendi hesabınla uygula. Mevcut tepki değişebilir veya kaldırılabilir.")},confirmButton={TextButton(enabled=!sending && session,onClick={val target=address;sending=true;scope.launch{try{result=withContext(Dispatchers.IO){HayFeedSiteSession.react(target,option)};reaction=null;reload++}catch(c:CancellationException){throw c}catch(e:Exception){result=e.message.orEmpty();reaction=null;reload++}finally{sending=false}}}){Text("Onayla")}},dismissButton={TextButton(enabled=!sending,onClick={reaction=null}){Text("Vazgeç")}})}
    if(composeReply)AlertDialog(onDismissRequest={if(!sending)composeReply=false},title={Text("HayFeed • yanıt yaz")},text={
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(entry.title,maxLines=2,overflow=TextOverflow.Ellipsis)
            val (editing,gate)=rememberHayFeedKeyboardGate()
            OutlinedTextField(draft,{draft=it.take(10000)},readOnly=!editing,modifier=Modifier.fillMaxWidth().then(gate),label={Text("Yanıtın")},minLines=3)
            HayFeedTvTextActions(draft,onValueChange={draft=it.take(10000)})
            Text("Mesaj seçili siteye kendi hesabınla gönderilir. Gönderim belirsiz kalırsa tekrar göndermeden önce konuyu yenile.",fontSize=11.sp)
        }
    },confirmButton={TextButton(enabled=!sending && draft.isNotBlank() && session,onClick={
        val body=draft;val target=address;sending=true
        scope.launch{
            try{result=withContext(Dispatchers.IO){HayFeedSiteSession.reply(target,body)};composeReply=false;draft="";reload++}
            catch(c:CancellationException){throw c}catch(e:Exception){result=e.message.orEmpty().ifBlank{"Gönderim doğrulanamadı."};composeReply=false;reload++}
            finally{sending=false}
        }
    }){Text(if(sending)"Gönderiliyor…" else "Gönder")}},dismissButton={TextButton(enabled=!sending,onClick={composeReply=false}){Text("Vazgeç")}})

}

/** User-approved, origin-bound website session. Never logs, exports or persists cookie strings.
 * Read and write only supported native forms; no CAPTCHA/permission bypass, no arbitrary form automation. */
private object HayFeedSiteSession {
    val enabled=java.util.Collections.synchronizedSet(mutableSetOf<String>())
    data class Form(val action:String,val fields:Map<String,String>,val messageField:String,val titleField:String="")
    fun origin(raw:String):String = runCatching {
        val u=URL(raw)
        if(u.protocol=="https" && u.userInfo==null && u.host.isNotBlank() && (u.port==-1 || u.port==443)) "https://"+u.host.lowercase() else ""
    }.getOrDefault("")
    private fun resolve(base:String,raw:String):String = runCatching {
        if(raw.isBlank())return ""
        val u=URL(URL(base),raw).toString()
        u.takeIf{origin(it).isNotBlank() && origin(it)==origin(base)}.orEmpty()
    }.getOrDefault("")
    private data class Response(val address:String,val code:Int,val body:String,val redirect:String)
    private fun request(address:String,fields:Map<String,String>?=null,referer:String=address):Response {
        val site=origin(address)
        require(site.isNotBlank() && site in enabled && origin(referer)==site){"Önce site oturumunu HayFeed'e bağla."}
        val cm=android.webkit.CookieManager.getInstance()
        val cookie=cm.getCookie(address).orEmpty()
        require(cookie.isNotBlank()){"Site oturumu bulunamadı. Önce giriş yap."}
        val c=URL(address).openConnection() as HttpURLConnection
        c.instanceFollowRedirects=false;c.connectTimeout=8000;c.readTimeout=12000
        c.setRequestProperty("Cookie",cookie)
        c.setRequestProperty("Accept","text/html, application/xhtml+xml, application/json")
        c.setRequestProperty("User-Agent","HayalOS-HayFeed/1.0")
        c.setRequestProperty("Referer",referer)
        try {
            if(fields!=null){
                c.requestMethod="POST";c.doOutput=true
                c.setRequestProperty("Origin",site)
                c.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8")
                c.outputStream.use{it.write(fields.entries.joinToString("&"){(k,v)->Uri.encode(k)+"="+Uri.encode(v)}.toByteArray(Charsets.UTF_8))}
            }
            val code=c.responseCode
            // Cookies are applied only to the original origin by Android's cookie manager.
            c.headerFields.entries.filter{it.key?.equals("Set-Cookie",true)==true}.flatMap{it.value.orEmpty()}.forEach{cm.setCookie(address,it)}
            val redirect=resolve(address,c.getHeaderField("Location").orEmpty())
            val out=ByteArrayOutputStream()
            (if(code in 200..299)c.inputStream else c.errorStream)?.use{input->
                val buf=ByteArray(8192)
                while(true){val n=input.read(buf);if(n<0)break;require(out.size()+n<=2*1024*1024){"Kaynak yanıtı çok büyük."};out.write(buf,0,n)}
            }
            return Response(address,code,out.toString("UTF-8"),redirect)
        }finally{c.disconnect()}
    }
    fun read(address:String):Pair<String,String> {
        var next=address
        repeat(4){
            require(!hayFeedAccountPath(Uri.parse(next))){"Site giriş gerektiriyor. Hesabını bağla."}
            val res=request(next)
            if(res.code in 300..399){
                require(res.redirect.isNotBlank() && !hayFeedAccountPath(Uri.parse(res.redirect))){"Site giriş veya farklı adres istedi."}
                next=res.redirect
            }else{
                require(res.code in 200..299){"Site erişim izni vermedi (HTTP "+res.code+")."}
                return res.address to res.body
            }
        }
        error("Site çok fazla yönlendirme yaptı.")
    }
    fun replyForm(doc:org.jsoup.nodes.Document,base:String):Form? {
        for(form in doc.select("form[method=post]")){
            val action=resolve(base,form.attr("action"))
            if(action.isBlank() || hayFeedAccountPath(Uri.parse(action)))continue
            if(form.select("[name*=captcha],iframe[src*=captcha],.h-captcha,.g-recaptcha,.cf-turnstile").isNotEmpty())continue
            val path=Uri.parse(action).path.orEmpty().lowercase()
            val xf=form.selectFirst("input[name=_xfToken]")?.attr("value").orEmpty()
            val wp=path.endsWith("/wp-comments-post.php")
            val quick=form.hasClass("js-quickReply") || form.attr("data-xf-init").split(' ').contains("quick-reply")
            val message=if(wp) "comment" else "message"
            if(form.selectFirst("textarea[name="+message+"]")==null)continue
            val fields=linkedMapOf<String,String>()
            if(quick && xf.isNotBlank() && !wp){fields["_xfToken"]=xf}
            else if(wp){
                val id=form.selectFirst("input[name=comment_post_ID]")?.attr("value").orEmpty()
                if(!id.matches(Regex("[0-9]{1,20}")))continue
                fields["comment_post_ID"]=id
                fields["comment_parent"]="0"
                form.selectFirst("input[name=_wp_unfiltered_html_comment]")?.attr("value")?.takeIf{it.isNotBlank()}?.let{fields["_wp_unfiltered_html_comment"]=it}
                // Guest forms that require author/email are not supported.
                if(form.selectFirst("input[name=author],input[name=email]")!=null)continue
            }else continue
            return Form(action,fields,message)
        }
        return null
    }
    fun reactions(node:org.jsoup.nodes.Element,base:String):List<HayFeedSiteReaction>{
        return node.select("a[data-reaction-id][href]").mapNotNull{a->
            val url=resolve(base,a.attr("href"));val id=a.attr("data-reaction-id");val u=Uri.parse(url)
            if(url.isBlank() || !u.path.orEmpty().endsWith("/react") || !id.matches(Regex("[0-9]{1,6}")) || u.getQueryParameter("reaction_id")!=id)return@mapNotNull null
            val label=a.selectFirst(".reaction-text")?.text().orEmpty().ifBlank{a.selectFirst("img")?.attr("alt").orEmpty()}.ifBlank{a.attr("title")}
            if(label.isBlank())null else HayFeedSiteReaction(label.take(60),url,id)
        }.distinctBy{it.address}.take(8)
    }
    fun react(address:String,option:HayFeedSiteReaction):String{
        val (base,html)=read(address)
        val doc=org.jsoup.Jsoup.parse(html,base)
        require(reactions(doc,base).any{it.address==option.address && it.id==option.id}){"Site artık bu tepkiyi sunmuyor."}
        val token=doc.selectFirst("input[name=_xfToken]")?.attr("value").orEmpty()
        require(token.isNotBlank()){"Site tepki yetkisi doğrulanamadı."}
        val res=request(option.address,mapOf("_xfToken" to token,"reaction_id" to option.id),base)
        require(res.code in 200..399){"Site tepki isteğini reddetti (HTTP "+res.code+")."}
        return "Tepki isteği iletildi. Son durumu yenilenen mesajdan kontrol et; otomatik tekrar gönderilmez."
    }
    fun categories(address:String):List<Pair<String,String>>{
        val (resolved,html)=read(address)
        val doc=org.jsoup.Jsoup.parse(html,resolved)
        return doc.select(".node-title a[href],a.node-title[href],a.forumtitle[href]").mapNotNull{a->
            val url=resolve(resolved,a.attr("href"));val name=a.text().trim()
            if(url.isBlank() || name.isBlank() || hayFeedAccountPath(Uri.parse(url)))null else name to url
        }.distinctBy{it.second}.take(100)
    }
    fun topicForm(address:String):Pair<String,Form>{
        val (base,html)=read(address)
        val doc=org.jsoup.Jsoup.parse(html,base)
        val link=doc.select("a[href]").firstOrNull{a-> val path=Uri.parse(resolve(base,a.attr("href"))).path.orEmpty().lowercase();path.endsWith("/post-thread") || path.endsWith("/konu-olustur") || path.endsWith("/konu-ac") }
            ?: error("Forum yeni konu bağlantısı vermedi.")
        val target=resolve(base,link.attr("href"));require(target.isNotBlank())
        val (resolved,body)=read(target)
        val page=org.jsoup.Jsoup.parse(body,resolved)
        for(form in page.select("form[method=post]")){
            val action=resolve(resolved,form.attr("action"));if(action.isBlank() || hayFeedAccountPath(Uri.parse(action)))continue
            if(form.select("[name*=captcha],iframe[src*=captcha],.h-captcha,.g-recaptcha,.cf-turnstile").isNotEmpty())continue
            val token=form.selectFirst("input[name=_xfToken]")?.attr("value").orEmpty()
            if(token.isBlank() || form.selectFirst("input[name=title]")==null || form.selectFirst("textarea[name=message]")==null)continue
            val fields=linkedMapOf("_xfToken" to token)
            val prefix=form.selectFirst("select[name=prefix_id]")
            if(prefix!=null){if(prefix.hasAttr("required"))continue;fields["prefix_id"]="0"}
            return resolved to Form(action,fields,"message","title")
        }
        error("Bu bölüm desteklenen konu formunu vermedi; ek zorunlu alan veya doğrulama gerekebilir.")
    }
    fun createTopic(address:String,title:String,body:String):String{
        require(title.isNotBlank() && title.length<=150 && body.isNotBlank() && body.length<=10000)
        val (base,form)=topicForm(address)
        val response=request(form.action,form.fields+mapOf(form.titleField to title,form.messageField to body),base)
        require(response.code in 200..399){"Site işlemi kabul etmedi (HTTP "+response.code+")."}
        return "Konu isteği gönderildi. Yayınlandığını forum akışında doğrula; otomatik tekrar gönderilmez."
    }
    fun reply(address:String,body:String):String{
        require(body.isNotBlank() && body.length<=10000)
        val (resolved,html)=read(address)
        val form=replyForm(org.jsoup.Jsoup.parse(html,resolved),resolved) ?: error("Site yerel yanıt formu vermedi. Giriş, izin veya doğrulama gerekebilir.")
        val response=request(form.action,form.fields+(form.messageField to body),resolved)
        require(response.code in 200..399){"Site işlemi kabul etmedi (HTTP "+response.code+")."}
        // Never silently retry or claim publication from a generic 200/redirect.
        if(response.redirect.isNotBlank() && !hayFeedAccountPath(Uri.parse(response.redirect))){
            return "Site yönlendirme döndürdü. Gönderinin yayınlandığını yenilenen konu listesinde kontrol et."
        }
        val j=runCatching{JSONObject(response.body)}.getOrNull()
        if(j?.optString("status")=="ok")return "Site isteği onayladı. Yayın durumunu yenilenen listede kontrol et."
        return "İstek siteye iletildi; yayın sonucu doğrulanamadı. Tekrar göndermeden önce kontrol et."
    }
}

@Composable
private fun HayFeedNativeTopic(root:String,modifier:Modifier){
    val theme=LocalTheme.current
    val scope=rememberCoroutineScope()
    val origin=remember(root){HayFeedSiteSession.origin(root)}
    var session by remember(root){mutableStateOf(origin in HayFeedSiteSession.enabled)}
    var login by remember(root){mutableStateOf(false)}
    var categories by remember(root){mutableStateOf(emptyList<Pair<String,String>>())}
    var selected by remember(root){mutableStateOf<Pair<String,String>?>(null)}
    var title by remember(root){mutableStateOf("")}
    var message by remember(root){mutableStateOf("")}
    var status by remember(root){mutableStateOf("")}
    var busy by remember(root){mutableStateOf(false)}
    var reload by remember(root){mutableIntStateOf(0)}
    LaunchedEffect(session,reload){
        if(session){busy=true;status="";try{categories=withContext(Dispatchers.IO){HayFeedSiteSession.categories(root)}}catch(c:CancellationException){throw c}catch(e:Exception){status=e.message.orEmpty()}finally{busy=false}}
    }
    Column(modifier,verticalArrangement=Arrangement.spacedBy(7.dp)){
        Text("Yeni konu oluştur",color=homeInk(theme),fontSize=20.sp,fontWeight=FontWeight.Bold)
        if(!session)GlassButton("Site hesabını bağla",Icons.Rounded.Person){login=true}
        else {
            GlassButton("Bölümleri yenile",Icons.Rounded.Refresh){reload++}
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(selected==null){
                if(!busy && categories.isEmpty())Text("Site desteklenen forum bölümlerini vermedi.",color=homeMuted(theme))
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    items(categories,key={it.second}){category->GlassButton(category.first,Icons.Rounded.Forum,Modifier.fillMaxWidth()){selected=category;status=""}}
                }
            }else{
                GlassButton(selected?.first.orEmpty(),Icons.Rounded.ArrowBack){selected=null}
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    val (edit1,g1)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(title,{title=it.take(150)},readOnly=!edit1,modifier=Modifier.fillMaxWidth().then(g1),label={Text("Konu başlığı")})
                    HayFeedTvTextActions(title,onValueChange={title=it.take(150)})
                    val (edit2,g2)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(message,{message=it.take(10000)},readOnly=!edit2,modifier=Modifier.fillMaxWidth().then(g2),label={Text("Konu içeriği")},minLines=4)
                    HayFeedTvTextActions(message,onValueChange={message=it.take(10000)})
                    Button(enabled=!busy && title.isNotBlank() && message.isNotBlank(),onClick={
                        val category=selected?.second.orEmpty();val subject=title;val body=message
                        busy=true;scope.launch{
                            try{status=withContext(Dispatchers.IO){HayFeedSiteSession.createTopic(category,subject,body)};selected=null;title="";message=""}
                            catch(c:CancellationException){throw c}catch(e:Exception){status=e.message.orEmpty().ifBlank{"İşlem doğrulanamadı."}}
                            finally{busy=false}
                        }
                    }){Text("Konuyu gönder")}
                }
            }
        }
        if(status.isNotBlank())Text(status,color=homeInk(theme),fontSize=12.sp)
    }
    if(login)Dialog(onDismissRequest={login=false},properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn)){
        Column(Modifier.fillMaxSize().background(homeBackgroundBrush(theme)).padding(10.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                GlassButton("İptal",Icons.Rounded.Close){login=false}
                GlassButton("Oturumu HayFeed'de kullan",Icons.Rounded.Check){android.webkit.CookieManager.getInstance().flush();HayFeedSiteSession.enabled.add(origin);session=true;login=false;reload++}
            }
            HayFeedWebContent(root,Uri.parse(origin).host.orEmpty(),Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** Touch devices use normal Compose IME; preserve deliberate D-pad text editing on televisions. */
@Composable
private fun hayFeedIsTv():Boolean {
    val config=androidx.compose.ui.platform.LocalConfiguration.current
    val ctx=LocalContext.current
    return (config.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK)==android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
        (ctx.packageManager.hasSystemFeature("android.software.leanback") && !ctx.packageManager.hasSystemFeature("android.hardware.touchscreen"))
}
@Composable
private fun rememberHayFeedKeyboardGate():Pair<Boolean,Modifier> {
    return if(hayFeedIsTv())rememberTvKeyboardGate() else true to Modifier
}
@Composable
private fun HayFeedTvTextActions(value:String,onValueChange:(String)->Unit){
    if(hayFeedIsTv())TvTextEditActions(value,onValueChange=onValueChange)
}

/** Only Android-published active session metadata and supported transport controls. */
private object HayFeedAppMedia {
    data class Snapshot(val pkg:String,val id:String,val title:String,val subtitle:String,val image:String,val bitmap:android.graphics.Bitmap?,val time:Long)
    private fun controllers(ctx:Context):List<android.media.session.MediaController>{
        if(!HayalNotificationListener.accessAllowed(ctx))return emptyList()
        return runCatching{
            val manager=ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as android.media.session.MediaSessionManager
            manager.getActiveSessions(android.content.ComponentName(ctx,HayalNotificationListener::class.java))
        }.getOrDefault(emptyList())
    }
    private fun identity(c:android.media.session.MediaController):Pair<String,String>? {
        val m=c.metadata ?: return null
        val title=m.getString(android.media.MediaMetadata.METADATA_KEY_TITLE).orEmpty().ifBlank{m.description?.title?.toString().orEmpty()}
        if(title.isBlank())return null
        val id=c.sessionToken.hashCode().toString()+"|"+m.getString(android.media.MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty()+"|"+title
        return id to title
    }
    fun read(ctx:Context,packages:Set<String>):List<Snapshot> = controllers(ctx).filter{it.packageName in packages}.mapNotNull{c->
        runCatching{
            val (id,title)=identity(c) ?:return@mapNotNull null
            val m=c.metadata ?:return@mapNotNull null
            val image=m.description?.iconUri?.toString().orEmpty().takeIf{it.startsWith("https://")}.orEmpty()
            val bitmap=m.description?.iconBitmap?.let{b->val scale=minOf(1f,480f/maxOf(b.width,b.height));if(scale<1f)android.graphics.Bitmap.createScaledBitmap(b,(b.width*scale).toInt().coerceAtLeast(1),(b.height*scale).toInt().coerceAtLeast(1),true)else b}
            Snapshot(c.packageName,id,title,m.description?.subtitle?.toString().orEmpty(),image,bitmap,System.currentTimeMillis())
        }.getOrNull()
    }.take(24)
    private fun find(ctx:Context,item:HayFeedEntry)=controllers(ctx).firstOrNull{it.packageName==item.appPackage && runCatching{identity(it)?.first==item.remoteId}.getOrDefault(false)}
    data class State(val actions:Long,val playing:Boolean)
    fun state(ctx:Context,item:HayFeedEntry):State?{
        val p=find(ctx,item)?.playbackState ?:return null
        return State(p.actions,p.state==android.media.session.PlaybackState.STATE_PLAYING)
    }
    fun control(ctx:Context,item:HayFeedEntry,action:Long):Boolean=runCatching{
        val c=find(ctx,item) ?:return false
        val p=c.playbackState ?:return false
        if((p.actions and action)==0L)return false
        when(action){
            android.media.session.PlaybackState.ACTION_PLAY->c.transportControls.play()
            android.media.session.PlaybackState.ACTION_PAUSE->c.transportControls.pause()
            android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT->c.transportControls.skipToNext()
            android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS->c.transportControls.skipToPrevious()
            else->return false
        }
        true
    }.getOrDefault(false)
}
@Composable
private fun HayFeedAppMediaControls(entry:HayFeedEntry){
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    val scope=rememberCoroutineScope()
    var state by remember(entry.id){mutableStateOf<HayFeedAppMedia.State?>(null)}
    var info by remember(entry.id){mutableStateOf("")}
    LaunchedEffect(entry.id){while(true){state=withContext(Dispatchers.IO){HayFeedAppMedia.state(ctx,entry)};delay(1500L)}}
    HayFeedPanel(Modifier.fillMaxWidth()){
        Text("Etkin medya oturumu",color=homeInk(theme),fontWeight=FontWeight.Bold)
        Text("Kaynak uygulamanın oynatıcısı kontrol edilir. Video görüntüsü HayFeed'e aktarılmaz.",color=homeMuted(theme),fontSize=12.sp)
        val current=state
        if(current==null)Text("Oturum sona erdi veya içerik değişti.",color=homeMuted(theme))
        else{
            Text(if(current.playing)"Oynatılıyor" else "Oynatılmıyor",color=homeInk(theme))
            val options=listOf("Oynat" to android.media.session.PlaybackState.ACTION_PLAY,"Duraklat" to android.media.session.PlaybackState.ACTION_PAUSE,"Önceki" to android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS,"Sonraki" to android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT)
            LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                items(options.filter{(current.actions and it.second)!=0L}){(label,action)->
                    GlassButton(label,Icons.Rounded.PlayArrow){scope.launch{val ok=withContext(Dispatchers.IO){HayFeedAppMedia.control(ctx,entry,action)};info=if(ok)"Komut iletildi." else "Oturum komutu desteklemiyor."}}
                }
            }
        }
        if(info.isNotBlank())Text(info,color=homeMuted(theme),fontSize=12.sp)
    }
}
