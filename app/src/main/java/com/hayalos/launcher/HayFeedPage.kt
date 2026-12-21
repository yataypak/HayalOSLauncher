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
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class HayFeedSource(val id: String, val name: String, val url: String, val kind: String, val enabled: Boolean = true, val appPackage: String = "", val provider: String = "", val feedOverride: String = "", val platform: String = "", val sourceType: String = "", val refreshMinutes: Int = -1, val notifyNew: Boolean = false, val mediaFilter: String = "Tümü")
private data class HayFeedEntry(val id: String, val source: String, val title: String, val link: String, val description: String, val image: String, val date: String, val time: Long, val notificationKey: String = "", val appPackage: String = "", val mediaUrl: String = "", val remoteId: String = "", val likes:Long = -1, val replies:Long = -1, val shares:Long = -1, val localArt:android.graphics.Bitmap? = null, val tvPublished:Boolean=false, val mediaSession:Boolean=false)
private data class HayFeedReply(val id:String,val author:String,val text:String,val date:String,val depth:Int=0,val likes:Long=-1)
private val feedKinds = listOf("Haberler", "Forumlar", "Videolar", "Sosyal", "Siteler")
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
    "Siteler","Haberler" -> Icons.Rounded.Article
    else -> Icons.Rounded.Public
}

private object HayFeedStore {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("hayfeed_v1", Context.MODE_PRIVATE)
    fun sources(ctx: Context): List<HayFeedSource> = runCatching {
        val a = JSONArray(prefs(ctx).getString("sources", "[]"))
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { j ->
            HayFeedSource(j.getString("id"), j.getString("name"), j.getString("url"), j.optString("kind", "Siteler"), j.optBoolean("enabled", true), j.optString("appPackage"), j.optString("provider"), j.optString("feedOverride"), j.optString("platform"), j.optString("sourceType"), j.optInt("refreshMinutes",-1), j.optBoolean("notifyNew",false), j.optString("mediaFilter","Tümü"))
        } }
    }.getOrDefault(emptyList())
    fun saveSources(ctx: Context, sources: List<HayFeedSource>) {
        val a = JSONArray()
        sources.forEach { a.put(JSONObject().put("id",it.id).put("name",it.name).put("url",it.url).put("kind",it.kind).put("enabled",it.enabled).put("appPackage",it.appPackage).put("provider",it.provider).put("feedOverride",it.feedOverride).put("platform",it.platform).put("sourceType",it.sourceType).put("refreshMinutes",it.refreshMinutes).put("notifyNew",it.notifyNew).put("mediaFilter",it.mediaFilter)) }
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
        require(u.protocol.lowercase() in setOf("https","http") && u.host.isNotBlank() && u.userInfo == null) { "Geçerli HTTP/HTTPS akış adresi girin." }
        return u
    }
    fun normalize(raw: String, platform: String = "Otomatik"): String {
        val v=HayFeedSocialAddress.resolve(raw,platform)
        require(v.isNotBlank()){"Kaynak adresini gir."}
        if(v.matches(Regex("UC[A-Za-z0-9_-]{22}"))) return "https://www.youtube.com/feeds/videos.xml?channel_id="+v
        val u=https(if(v.contains("://")) v else "https://"+v)
        if(u.host.lowercase() in setOf("youtube.com","www.youtube.com","m.youtube.com")) {
            val playlist=Uri.parse(u.toString()).getQueryParameter("list").orEmpty()
            if(u.path=="/playlist" && playlist.matches(Regex("[A-Za-z0-9_-]{10,150}")))return "https://www.youtube.com/feeds/videos.xml?playlist_id="+playlist
            val id=u.path.substringAfter("/channel/","").substringBefore('/')
            if(id.matches(Regex("UC[A-Za-z0-9_-]{22}"))) return "https://www.youtube.com/feeds/videos.xml?channel_id="+id
        }
        if(u.host.lowercase() in setOf("reddit.com","www.reddit.com","old.reddit.com") && u.path.matches(Regex("/(r|u|user)/[A-Za-z0-9_-]+/?"))) return "https://www.reddit.com"+u.path.trimEnd('/')+"/.rss"
        if(u.host.equals("t.me",true) && u.path.matches(Regex("/[A-Za-z0-9_]{5,32}/?"))) return "https://t.me/s/"+u.path.trim('/')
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
                    val next=https(URL(url,target).toString())
                    require(url.protocol!="https" || next.protocol=="https"){"Güvensiz yönlendirme."}
                    url=next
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
                            if(rel=="enclosure" && media.isBlank()) {
                                val href=parser.getAttributeValue(null,"href").orEmpty(); val type=parser.getAttributeValue(null,"type").orEmpty()
                                if(type.startsWith("video/") || type.startsWith("audio/") || type.contains("mpegurl",true) || HayFeedSocialAddress.isDirectMedia(href)) media=link(base,href)
                            }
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
                        val target=hayFeedContentAddress(base,address.ifBlank { guid.takeIf { it.startsWith("https://",true) || it.startsWith("http://",true) }.orEmpty() },guid)
                        if(media.isBlank() && HayFeedSocialAddress.isDirectMedia(target)) media=target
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
                .ifBlank { embed?.optJSONObject("external")?.optString("thumb").orEmpty() }.ifBlank { embed?.optString("thumbnail").orEmpty() }
            val video=embed?.optString("playlist").orEmpty().takeIf { it.startsWith("https://") }.orEmpty()
            HayFeedEntry(source.id+"|"+target,source.id,bodyText.lineSequence().firstOrNull().orEmpty().take(160).ifBlank { author.optString("handle") },target,bodyText,img.takeIf { it.startsWith("https://") }.orEmpty(),stamp,date(stamp),mediaUrl=video,remoteId=post.optString("uri"),likes=post.optLong("likeCount",-1),replies=post.optLong("replyCount",-1),shares=post.optLong("repostCount",-1))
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
        require(source.appPackage.isBlank() && source.provider!="mastodon_home")
        val normalized=normalize(source.url)
        val u=URL(normalized)
        if(source.feedOverride.isNotBlank()) {
            val response=download(normalize(source.feedOverride))
            return parse(source,response.first,response.second)
        }
        if(u.host.equals("bsky.app",true) && u.path.matches(Regex("/profile/[^/]+/?"))) return bluesky(source,u.path.removePrefix("/profile/").trimEnd('/'))
        if(hayFeedYoutubeId(normalized).isNotBlank() || HayFeedSocialAddress.isDirectMedia(normalized)) {
            val yt=hayFeedYoutubeId(normalized)
            return listOf(HayFeedEntry(source.id+"|"+normalized,source.id,source.name,normalized,"",if(yt.isNotBlank()) "https://i.ytimg.com/vi/"+yt+"/hqdefault.jpg" else "","",0L,mediaUrl=if(yt.isBlank())normalized else ""))
        }
        val restrictedSocial=HayFeedSocialAddress.restrictedHost(u.host)
        fun socialFallback():List<HayFeedEntry> {
            val server=context?.let{HayFeedStore.string(it,"facebook_bridge")}.orEmpty()
            val bridge=HayFeedSocialAddress.facebookBridgeUrl(normalized,server)
            if(bridge.isBlank())error(HayFeedSocialAddress.unavailable(u.host))
            return try { val response=download(bridge);parse(source,response.first,response.second) }
            catch(e:Exception){error("Facebook RSS-Bridge akışı alınamadı. Sunucuyu ve kaynak erişimini kontrol et.")}
        }
        if(source.kind=="Sosyal" && u.path.matches(Regex("/@[^/]+/?"))) {
            val rss=runCatching { download(normalized.trimEnd('/')+".rss") }.getOrNull()
            if(rss!=null) runCatching { parse(source,rss.first,rss.second) }.getOrNull()?.let { return it }
        }
        val (base,body)=try { download(normalized) } catch(e:Exception) {
            if(restrictedSocial) return socialFallback()
            throw e
        }
        val trimmed=body.trimStart().removePrefix("\uFEFF").trimStart()
        if(trimmed.startsWith("{") || trimmed.startsWith("<?xml",true) || trimmed.startsWith("<rss",true) || trimmed.startsWith("<feed",true) || trimmed.startsWith("<rdf:",true))return parse(source,base,body)
        val doc=org.jsoup.Jsoup.parse(body,base)
        if(u.host.lowercase() in setOf("youtube.com","www.youtube.com","m.youtube.com")){
            val id=doc.selectFirst("meta[itemprop=channelId]")?.attr("content").orEmpty().ifBlank{doc.selectFirst("link[rel=canonical]")?.attr("href").orEmpty().substringAfter("/channel/","").substringBefore('/')}.ifBlank{Regex("""["]channelId["]\s*:\s*["](UC[A-Za-z0-9_-]{22})["]""").find(body)?.groupValues?.getOrNull(1).orEmpty()}
            if(id.matches(Regex("UC[A-Za-z0-9_-]{22}"))){val feed=download("https://www.youtube.com/feeds/videos.xml?channel_id="+id);return parse(source,feed.first,feed.second)}
        }
        if(u.host.equals("t.me",true) && u.path.startsWith("/s/")){
            val posts=doc.select(".tgme_widget_message").takeLast(100).mapNotNull{row->
                val target=hayFeedContentAddress(base,row.selectFirst("a.tgme_widget_message_date")?.absUrl("href").orEmpty(),"")
                if(target.isBlank())return@mapNotNull null
                val text=row.selectFirst(".tgme_widget_message_text")?.text().orEmpty()
                val style=row.selectFirst(".tgme_widget_message_photo_wrap")?.attr("style").orEmpty()
                val raw=style.substringAfter("url(","").substringBefore(")").trim().trim('\'','"')
                val img=link(base,raw)
                val media=link(base,row.selectFirst("video[src],video source[src]")?.attr("src").orEmpty())
                val stamp=row.selectFirst("time[datetime]")?.attr("datetime").orEmpty()
                if(text.isBlank() && img.isBlank() && media.isBlank())return@mapNotNull null
                HayFeedEntry(source.id+"|"+target,source.id,text.take(150).ifBlank{"Kanal paylaşımı"},target,text.take(12000),img,stamp,date(stamp),mediaUrl=media)
            }.distinctBy{it.id}.sortedByDescending{it.time}
            if(posts.isNotEmpty())return posts
        }
        if(restrictedSocial && hayFeedAccountPath(Uri.parse(base))) return socialFallback()
        val discovered=doc.select("link[rel=alternate][href]").filter{e->e.attr("type").lowercase().let{it.contains("rss")||it.contains("atom")||it.contains("feed+json")}}.map{it.absUrl("href")}
        val root=URL(base)
        val candidates=discovered+when {
            restrictedSocial -> emptyList()
            source.kind=="Sosyal" -> listOf(base.substringBefore('?').trimEnd('/')+".rss",base.substringBefore('?').trimEnd('/')+"/feed/")
            source.kind=="Forumlar" -> listOf(base.substringBefore('?').trimEnd('/')+".rss",URL(root,"/latest.rss").toString(),URL(root,"/forums/-/index.rss").toString(),URL(root,"/index.php?forums/-/index.rss").toString())
            else -> listOf(base.substringBefore('?').trimEnd('/')+"/feed/",URL(root,"/rss.xml").toString(),URL(root,"/feed/").toString())
        }
        var empty=false
        for(candidate in candidates.filter{it.isNotBlank()}.distinct().take(7)){
            val response=runCatching{download(candidate)}.getOrNull() ?:continue
            val entries=runCatching{parse(source,response.first,response.second)}.getOrNull() ?:continue
            if(entries.isNotEmpty())return entries
            empty=true
        }
        if(restrictedSocial) {
            val posts=doc.select("article,[role=article]").take(120).mapNotNull { row ->
                val anchors=row.select("a[href]")
                val profilePath=Uri.parse(normalized).path.orEmpty().trimEnd('/')
                val authorConfirmed=anchors.any{a->val target=Uri.parse(a.absUrl("href"));HayFeedSocialAddress.platform(target.toString())==HayFeedSocialAddress.platform(normalized) && target.path.orEmpty().trimEnd('/').equals(profilePath,true)}
                val target=anchors.map{hayFeedContentAddress(base,it.absUrl("href"),"")}.firstOrNull{HayFeedSocialAddress.isPostFor(normalized,it,authorConfirmed)} ?: return@mapNotNull null
                val message=row.selectFirst("[data-ad-preview=message],.userContent,[data-testid=tweetText],p")?.text().orEmpty().ifBlank{row.text()}.trim()
                val image=row.selectFirst("img[data-src],img[src]")?.let{link(base,it.attr("data-src").ifBlank{it.attr("src")})}.orEmpty()
                val media=link(base,row.selectFirst("video[src],video source[src]")?.attr("src").orEmpty())
                if(message.isBlank() && media.isBlank() && image.isBlank())return@mapNotNull null
                val stamp=row.selectFirst("time[datetime]")?.attr("datetime").orEmpty()
                HayFeedEntry(source.id+"|"+target,source.id,message.take(160).ifBlank{source.name},target,message.take(12000),image,stamp,date(stamp),mediaUrl=media)
            }.distinctBy{it.id}
            if(posts.isNotEmpty())return posts
            // A directly supplied public post may expose Open Graph metadata without a profile feed.
            val directPost=HayFeedSocialAddress.isPostFor(normalized,normalized,true)
            if(directPost) {
                val title=doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                val description=doc.selectFirst("meta[property=og:description]")?.attr("content").orEmpty()
                val image=link(base,doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty())
                val video=link(base,doc.selectFirst("meta[property=og:video:secure_url],meta[property=og:video:url],meta[property=og:video]")?.attr("content").orEmpty()).takeIf{HayFeedSocialAddress.isDirectMedia(it)}.orEmpty()
                if(description.isNotBlank() && !hayFeedAccountPath(Uri.parse(base)))return listOf(HayFeedEntry(source.id+"|"+normalized,source.id,title.ifBlank{source.name},normalized,description,image,"",0L,mediaUrl=video))
            }
            if(empty && context?.let{HayFeedStore.string(it,"facebook_bridge")}.isNullOrBlank())return emptyList()
            return socialFallback()
        }
        val items=doc.select("article,.structItem--thread,.topic-list-item,.topicrow,.post-card,.entry-card,.news-card,.status").take(160).mapNotNull{row->
            val anchor=row.selectFirst(".structItem-title a[href],.topic-title a[href],a.title[href],h1 a[href],h2 a[href],h3 a[href],h4 a[href],a[rel=bookmark][href]") ?:return@mapNotNull null
            val target=hayFeedContentAddress(base,anchor.absUrl("href"),"")
            if(target.isBlank() || target==base || !runCatching{URL(target).host.equals(root.host,true)}.getOrDefault(false))return@mapNotNull null
            val title=anchor.text().trim();if(title.isBlank())return@mapNotNull null
            val desc=row.selectFirst(".entry-summary,.excerpt,.summary,.description,.post-excerpt,p")?.text().orEmpty()
            val img=row.selectFirst("img[data-src],img[src]")?.let{e->link(base,e.attr("data-src").ifBlank{e.attr("src")})}.orEmpty()
            val stamp=row.selectFirst("time[datetime]")?.attr("datetime").orEmpty()
            HayFeedEntry(source.id+"|"+target,source.id,title.take(240),target,desc.take(12000),img,stamp,date(stamp))
        }.distinctBy{it.id}.take(100)
        if(items.isNotEmpty() || empty)return items
        val article=doc.selectFirst("article .entry-content,article[itemprop=articleBody],article .message-body,.article-body,.entry-content")
        if(article!=null){
            val title=doc.selectFirst("h1")?.text().orEmpty().ifBlank{doc.title()}
            val bodyText=article.text()
            if(title.isNotBlank() && bodyText.isNotBlank() && !hayFeedAccountPath(Uri.parse(base))){
                val image=link(base,article.selectFirst("img[src]")?.attr("src").orEmpty())
                return listOf(HayFeedEntry(source.id+"|"+base,source.id,title.take(240),base,bodyText.take(12000),image,"",0L))
            }
        }
        error("Açık akış bulunamadı. RSS/Atom/JSON Feed adresini kontrol et.")
    }
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun HayFeedMedia(address: String,modifier: Modifier=Modifier) {
    val ctx=LocalContext.current
    val player=remember(address) { ExoPlayer.Builder(ctx).build().apply { setMediaItem(MediaItem.fromUri(address));prepare();playWhenReady=true } }
    var error by remember(address) { mutableStateOf("") }
    DisposableEffect(player) {
        val listener=object: androidx.media3.common.Player.Listener {
            override fun onPlayerError(e: androidx.media3.common.PlaybackException) { error="Medya oynatılamadı: "+e.errorCodeName+". Kaynak veya biçim desteklenmiyor." }
        }
        player.addListener(listener)
        HayalAudioFocusCoordinator.request(
            context = ctx,
            owner = HayalAudioFocusCoordinator.Owner.HAYFEED_MEDIA,
            onPause = { player.pause() },
            onDuck = { vol -> player.volume = vol.coerceIn(0f, 1f) }
        )
        onDispose {
            HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYFEED_MEDIA)
            player.removeListener(listener)
            player.release()
        }
    }
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player,lifecycle) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _, event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                player.pause()
                HayalAudioFocusCoordinator.release(HayalAudioFocusCoordinator.Owner.HAYFEED_MEDIA)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Box(modifier.background(androidx.compose.ui.graphics.Color.Black)) {
        AndroidView(modifier=Modifier.fillMaxSize(),factory={PlayerView(it).apply {
            this.player=player;useController=true;controllerAutoShow=true;controllerShowTimeoutMs=3500
            resizeMode=androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
            isFocusable=true;isFocusableInTouchMode=true
        }},onReset=null,onRelease={it.player=null},update={if(it.player!==player)it.player=player})
        if(error.isNotBlank()) Column(Modifier.align(Alignment.Center).background(androidx.compose.ui.graphics.Color.Black.copy(.85f)).padding(12.dp)) {
            Text(error,color=androidx.compose.ui.graphics.Color.White)
            GlassButton("Tekrar dene",Icons.Rounded.Refresh){error="";player.prepare();player.play()}
        }
    }
}

@Composable
private fun HayFeedYoutubePlayer(videoId:String,modifier:Modifier=Modifier,fullscreen:Boolean=false,onFullscreen:(Boolean)->Unit={}) {
    val ctx=LocalContext.current
    val fullCallback by rememberUpdatedState(onFullscreen)
    var web by remember(videoId){mutableStateOf<WebView?>(null)}
    var frame by remember(videoId){mutableStateOf<android.widget.FrameLayout?>(null)}
    var custom by remember(videoId){mutableStateOf<android.view.View?>(null)}
    var customCallback by remember(videoId){mutableStateOf<WebChromeClient.CustomViewCallback?>(null)}
    var error by remember(videoId){mutableStateOf("")}
    fun hideCustom(notify:Boolean=true){
        val view=custom; val cb=customCallback
        custom=null;customCallback=null
        if(view!=null)frame?.removeView(view)
        web?.visibility=android.view.View.VISIBLE
        cb?.onCustomViewHidden()
        if(notify)fullCallback(false)
    }
    BackHandler(enabled=custom!=null){hideCustom()}
    LaunchedEffect(fullscreen,custom){if(!fullscreen && custom!=null)hideCustom(false)}
    DisposableEffect(videoId){onDispose{hideCustom(false);web?.let{v->v.stopLoading();v.onPause();(v.parent as? android.view.ViewGroup)?.removeView(v);v.destroy()};web=null;frame=null}}
    val lifecycle=androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(videoId,lifecycle) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _,event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_STOP)web?.onPause()
            if(event==androidx.lifecycle.Lifecycle.Event.ON_START)web?.onResume()
        }
        lifecycle.addObserver(observer);onDispose{lifecycle.removeObserver(observer)}
    }
    Box(modifier.background(androidx.compose.ui.graphics.Color.Black)) {
        if(videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) AndroidView(modifier=Modifier.fillMaxSize(),factory={
            android.widget.FrameLayout(ctx).apply {
                frame=this;setBackgroundColor(android.graphics.Color.BLACK)
                val container=this
                val playerWeb=WebView(ctx).apply {
                    web=this;setBackgroundColor(android.graphics.Color.BLACK)
                    isFocusable=true;isFocusableInTouchMode=true
                    settings.javaScriptEnabled=true;settings.domStorageEnabled=true
                    settings.allowFileAccess=false;settings.allowContentAccess=false
                    settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.javaScriptCanOpenWindowsAutomatically=false;settings.setSupportMultipleWindows(false)
                    settings.mediaPlaybackRequiresUserGesture=true
                    android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
                    webChromeClient=object:WebChromeClient(){
                        override fun onPermissionRequest(request:android.webkit.PermissionRequest){request.deny()}
                        override fun onShowCustomView(view:android.view.View,callback:WebChromeClient.CustomViewCallback){
                            if(custom!=null){callback.onCustomViewHidden();return}
                            custom=view;customCallback=callback
                            web?.visibility=android.view.View.GONE
                            container.addView(view,android.widget.FrameLayout.LayoutParams(-1,-1))
                            view.requestFocus();fullCallback(true)
                        }
                        override fun onHideCustomView(){hideCustom()}
                    }
                    webViewClient=object:WebViewClient(){
                        override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                            if(!request.isForMainFrame)return request.url.scheme!="https"
                            return request.url.scheme!="https" || request.url.host!="www.youtube.com" || request.url.path!="/embed/"+videoId
                        }
                        override fun onReceivedError(view:WebView,request:WebResourceRequest,e:android.webkit.WebResourceError){if(request.isForMainFrame)error="YouTube oynatıcısı açılamadı."}
                        override fun onReceivedSslError(view:WebView,handler:android.webkit.SslErrorHandler,e:android.net.http.SslError){handler.cancel();error="Güvenli bağlantı kurulamadı."}
                    }
                }
                addView(playerWeb,android.widget.FrameLayout.LayoutParams(-1,-1))
                playerWeb.loadUrl("https://www.youtube.com/embed/"+videoId+"?autoplay=0&playsinline=1&fs=1",mapOf("Referer" to "https://"+ctx.packageName+"/"))
            }
        })
        if(error.isNotBlank())Column(Modifier.align(Alignment.Center).background(androidx.compose.ui.graphics.Color.Black.copy(.85f)).padding(12.dp)){
            Text(error,color=androidx.compose.ui.graphics.Color.White)
            GlassButton("Tekrar dene",Icons.Rounded.Refresh){error="";web?.reload()}
        }
    }
}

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
    HayalDialogFocusGuard("hayfeed_bridge_dialog")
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
            if(u.protocol !in setOf("https","http") || u.host.isBlank() || u.userInfo!=null || hayFeedAccountPath(uri) || u.path.endsWith(".rss",true) || u.path.endsWith(".xml",true)) "" else u.toString()
        }.getOrDefault("")
    }
    val a=valid(raw)
    val b=if(guid.startsWith("https://",true) || guid.startsWith("http://",true))valid(guid)else ""
    return if(a.isBlank() || (Uri.parse(a).path.orEmpty().trim('/').isBlank() && b.isNotBlank())) b else a
}
private data class HayFeedReaderMedia(val url:String,val type:String)
private data class HayFeedReaderPost(val author:String,val text:String,val media:List<HayFeedReaderMedia>)
private data class HayFeedReaderPage(val title:String,val posts:List<HayFeedReaderPost>,val next:String)
private object HayFeedArticleReader {
    private fun safe(base:String,value:String):String {
        if(value.isBlank())return ""
        return runCatching{val u=URL(URL(base),value.trim());if(u.protocol in setOf("https","http") && u.userInfo==null && u.host.isNotBlank())u.toString()else ""}.getOrDefault("")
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
    fun load(address:String):HayFeedReaderPage {
        require(!hayFeedAccountPath(Uri.parse(address))){"Bu adres bir hesap ekranı; içerik bağlantısı gerekli."}
        val (resolved,html)=HayFeedReader.download(address)
        require(sameHost(address,resolved) && !hayFeedAccountPath(Uri.parse(resolved))){"Kaynak giriş veya farklı siteye yönlendirdi."}
        val doc=org.jsoup.Jsoup.parse(html,resolved)
        val title=doc.selectFirst("h1.p-title-value,h1.entry-title,h1")?.text().orEmpty().ifBlank{doc.title()}
        val posts=mutableListOf<HayFeedReaderPost>()
        for(node in doc.select("article.message,article[data-post-id],.topic-post,.post").take(80)){
            val content=node.selectFirst(".message-body .bbWrapper,.message-content .bbWrapper,.message-body,.cooked,.postbody .content,.post-content") ?: continue
            val author=node.selectFirst(".message-name,.username,.names .username,.post-author,.author")?.text().orEmpty()
            val value=post(content,author,resolved)
            if(value.text.isNotBlank() || value.media.isNotEmpty())posts.add(value)
        }
        if(posts.isEmpty()){
            val content=doc.selectFirst(".message-body .bbWrapper,.topic-body .cooked,article .entry-content,article .post-content,.article-body,.entry-content,article[itemprop=articleBody],main article,article")
            if(content!=null){val value=post(content,"",resolved);if(value.text.isNotBlank() || value.media.isNotEmpty())posts.add(value)}
        }
        for(comment in doc.select(".comment-body,.comment-content,.wp-block-comment-content").take(80)) {
            val value=post(comment,comment.selectFirst(".comment-author,.fn")?.text().orEmpty(),resolved)
            if(value.text.isNotBlank() && posts.none{it.text==value.text})posts.add(value)
        }
        require(posts.isNotEmpty()){"Kaynak okunabilir açık içerik vermedi. Akış özeti gösteriliyor."}
        val nextRaw=doc.selectFirst("a[rel=next],link[rel=next],a.pageNav-jump--next")?.attr("href").orEmpty()
        val next=safe(resolved,nextRaw).takeIf{it.isNotBlank() && sameHost(resolved,it) && !hayFeedAccountPath(Uri.parse(it)) && it!=resolved}.orEmpty()
        return HayFeedReaderPage(title,posts,next)
    }
}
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


private fun publicSource(source:HayFeedSource)=source.appPackage.isBlank() && source.provider!="mastodon_home" && source.url.isNotBlank()

@Composable
internal fun HayFeedPage(ui:UiCtx,onBack:()->Unit){
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    val legacy=remember{HayFeedStore.sources(ctx).filterNot(::publicSource)}
    var sources by remember{mutableStateOf(HayFeedStore.sources(ctx).filter(::publicSource))}
    var cache by remember{mutableStateOf<Map<String,List<HayFeedEntry>>>(sources.associate{it.id to HayFeedStore.cached(ctx,it).filter{e->hayFeedContentAddress(it.url,e.link,"").isNotBlank()}})}
    var saved by remember{mutableStateOf(HayFeedStore.set(ctx,"saved"))}
    var read by remember{mutableStateOf(HayFeedStore.set(ctx,"read"))}
    var followed by remember{mutableStateOf(HayFeedStore.set(ctx,"followed"))}
    var interval by remember{mutableIntStateOf(HayFeedStore.number(ctx,"interval",15))}
    var density by remember{mutableIntStateOf(HayFeedStore.number(ctx,"density",3).coerceIn(2,6))}
    var mode by remember{mutableStateOf("Yeni")}
    var category by remember{mutableStateOf("Tümü")}
    var query by remember{mutableStateOf("")}
    var sourceFilter by remember{mutableStateOf("")}
    var search by remember{mutableStateOf(false)}
    var refresh by remember{mutableIntStateOf(0)}
    var loading by remember{mutableStateOf(false)}
    var states by remember{mutableStateOf<Map<String,String>>(emptyMap())}
    var edit by remember{mutableStateOf<HayFeedSource?>(null)}
    var removing by remember{mutableStateOf<HayFeedSource?>(null)}
    var detail by remember{mutableStateOf<HayFeedEntry?>(null)}
    var bridge by remember{mutableStateOf(false)}
    fun update(next:List<HayFeedSource>){sources=next;HayFeedStore.saveSources(ctx,next+legacy)}
    fun add(kind:String="Siteler"){edit=HayFeedSource(UUID.randomUUID().toString(),"","",kind)}
    fun save(entry:HayFeedEntry){saved=if(entry.id in saved)saved-entry.id else saved+entry.id;HayFeedStore.saveSet(ctx,"saved",saved)}
    fun follow(entry:HayFeedEntry){followed=if(entry.id in followed)followed-entry.id else followed+entry.id;HayFeedStore.saveSet(ctx,"followed",followed)}
    fun open(entry:HayFeedEntry){read=read+entry.id;HayFeedStore.saveSet(ctx,"read",read);detail=entry}
    fun navigate(label:String){mode=label;category="Tümü";sourceFilter="";query=""}
    LaunchedEffect(sources,interval,refresh){
        val attempted=mutableMapOf<String,Long>()
        if(sources.none{it.enabled}){loading=false;return@LaunchedEffect}
        do{
            loading=true
            try{
                coroutineScope{
                    val gate=kotlinx.coroutines.sync.Semaphore(3)
                    val now=System.currentTimeMillis()
                    sources.filter{source->val minutes=if(source.refreshMinutes<0)interval else source.refreshMinutes;source.enabled && (source.id !in attempted || (minutes>0 && now-(attempted[source.id]?:0L)>=minutes.coerceIn(5,120)*60000L))}.forEach{source->launch{
                        gate.acquire()
                        try{
                            attempted[source.id]=System.currentTimeMillis()
                            states=states+(source.id to "Yenileniyor…")
                            val items=withContext(Dispatchers.IO){HayFeedReader.load(source,ctx)}
                            val previous=cache[source.id].orEmpty()
                            val newItems=items.filter{item->previous.none{it.id==item.id}}.filter{hayFeedMediaMatches(source,it)}
                            if(source.notifyNew && previous.isNotEmpty() && newItems.isNotEmpty())hayFeedNotify(ctx,source,newItems.size)
                            val merged=(items+cache[source.id].orEmpty().filter{it.id in saved || it.id in followed}).distinctBy{it.id}.take(200)
                            cache=cache+(source.id to merged)
                            withContext(Dispatchers.IO){HayFeedStore.cache(ctx,source,merged)}
                            states=states+(source.id to "${items.size} içerik")
                        }catch(c:CancellationException){throw c}catch(e:Exception){states=states+(source.id to (e.message.orEmpty().ifBlank{"Kaynak alınamadı."}).take(160))}
                        finally{gate.release()}
                    }}
                }
            }finally{loading=false}
            if(sources.none{it.enabled && (if(it.refreshMinutes<0)interval else it.refreshMinutes)>0})break
            delay(30000L)
        }while(true)
    }
    val sourceMap=sources.associateBy{it.id}
    val all=sources.flatMap{source->cache[source.id].orEmpty().filter{source.enabled || (mode=="Kaydedilen" && it.id in saved)}}.distinctBy{it.id}.sortedByDescending{it.time}
    val visible=all.filter{entry->
        (sourceMap[entry.source]?.let{hayFeedMediaMatches(it,entry)}!=false || (mode=="Kaydedilen" && entry.id in saved)) &&
        (category=="Tümü" || sourceMap[entry.source]?.kind==category) &&
        (sourceFilter.isBlank() || sourceFilter==entry.source) &&
        (mode!="Kaydedilen" || entry.id in saved) && (mode!="Okunmamış" || entry.id !in read) &&
        (mode!="Takip Ettiklerim" || entry.id in followed) &&
        (query.isBlank() || (entry.title+" "+entry.description+" "+sourceMap[entry.source]?.name.orEmpty()).contains(query,true))
    }
    edit?.let { source ->
        HayFeedSmartSourceEditor(source,sources,interval,onClose={edit=null},onBridge={edit=null;bridge=true},onSave={next,preview->
            if(source.url!=next.url || source.feedOverride!=next.feedOverride){cache=cache-source.id;HayFeedStore.remove(ctx,source)}
            if(preview!=null){val merged=(preview+cache[source.id].orEmpty().filter{it.id in saved || it.id in followed}).distinctBy{it.id}.take(200);cache=cache+(source.id to merged);HayFeedStore.cache(ctx,next,merged)}
            update(sources.filterNot{it.id==source.id}+next);edit=null;navigate("Kaynaklarım")
        })
        return
    }
    detail?.let { entry ->
        HayFeedReadDetail(entry,sourceMap[entry.source]?.name.orEmpty(),entry.id in saved,entry.id in followed,{save(entry)},{follow(entry)},{detail=null})
        return
    }
    BackHandler{if(search){search=false;query=""}else if(mode!="Yeni" || category!="Tümü" || sourceFilter.isNotBlank())navigate("Yeni")else onBack()}
    androidx.compose.runtime.CompositionLocalProvider(LocalFocusSection provides "hayfeed_${mode}_$category") {
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackgroundBrush(theme))){
        val wide=maxWidth>=740.dp
        val compact=maxWidth<600.dp
        val panelHeight=(maxHeight-135.dp).coerceIn(210.dp,420.dp)
        Column(Modifier.fillMaxSize().padding(horizontal=8.dp,vertical=5.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
            HayFeedPanel(Modifier.fillMaxWidth()){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    HayFeedSmallAction("",Icons.Rounded.ArrowBack,onBack)
                    Column(Modifier.weight(1f)){
                        Text("HayFeed",color=homeInk(theme),fontSize=if(compact)17.sp else 22.sp,fontWeight=FontWeight.Black)
                        Text("${all.count{it.id !in read}} okunmamış • ${sources.count{it.enabled}} kaynak",color=homeMuted(theme),fontSize=10.sp,maxLines=1)
                    }
                    if(wide)HayFeedHeaderStatus(ui)
                    HayFeedSmallAction(if(compact)"" else "Ara",Icons.Rounded.Search){search=!search;if(!search)query=""}
                    HayFeedSmallAction(if(compact)"" else "Yenile",Icons.Rounded.Refresh){refresh++}
                    HayFeedSmallAction(if(compact)"" else "Kaynak ekle",Icons.Rounded.Add){add()}
                }
                val nav=listOf("Yeni" to Icons.Rounded.Home,"Okunmamış" to Icons.Rounded.MarkEmailUnread,"Takip Ettiklerim" to Icons.Rounded.Star,"Kaydedilen" to Icons.Rounded.Bookmark,"Kaynaklarım" to Icons.Rounded.List,"Ayarlar" to Icons.Rounded.Settings)
                LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    items(nav){(label,icon)->GlassButton(if(label=="Yeni")"Ana akış" else label,icon,selected=mode==label){navigate(label)}}
                }
            }
                if(search){
                    val (editing,gate)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(query,{query=it},readOnly=!editing,singleLine=true,modifier=Modifier.fillMaxWidth().then(gate),label={Text("İçerik veya kaynak ara")})
                    HayFeedTvTextActions(query,onValueChange={query=it})
                }
                if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
                when(mode){
                    "Kaynaklarım"->{
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            item{GlassButton("Akıllı kaynak ekle",Icons.Rounded.Add){add()}}
                            item{GlassButton("Hazır akış sistemleri",Icons.Rounded.RssFeed){bridge=true}}
                        }
                        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            if(sources.isEmpty())item{Text("Takip etmek istediğin haber, forum, video kanalı veya sosyal profil adresini ekle.",color=homeMuted(theme))}
                            items(sources,key={it.id}){source->
                                HayFeedPanel(Modifier.fillMaxWidth()){
                                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){HayFeedPlatformBadge(source.platform.ifBlank{HayFeedSocialAddress.platform(source.url)});Column(Modifier.weight(1f)){Text(source.name,color=homeInk(theme),fontWeight=FontWeight.Bold);Text(source.platform.ifBlank{source.kind}+" · "+source.sourceType.ifBlank{"Bağlantı"},color=homeMuted(theme),fontSize=11.sp)}}
                                    Text(source.kind+" • "+if(!source.enabled)"Duraklatıldı" else states[source.id].orEmpty().ifBlank{"Bekliyor"},color=homeMuted(theme),fontSize=11.sp)
                                    Text(source.url,color=homeMuted(theme),fontSize=10.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                                    if(source.feedOverride.isNotBlank())Text("Alternatif akış bağlı",color=homeFocus(theme),fontSize=10.sp)
                                    Text((if(source.refreshMinutes<0)"Genel yenileme" else if(source.refreshMinutes==0)"Elle yenile" else "${source.refreshMinutes} dk")+" • "+source.mediaFilter+(if(source.notifyNew)" • Bildirim açık" else ""),color=homeMuted(theme),fontSize=10.sp)
                                    LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                        item{GlassButton("İçerikleri",Icons.Rounded.Article){navigate("Yeni");sourceFilter=source.id}}
                                        item{GlassButton(if(source.enabled)"Durdur" else "Etkinleştir",Icons.Rounded.PlayArrow){update(sources.map{if(it.id==source.id)it.copy(enabled=!it.enabled)else it})}}
                                        item{GlassButton("Düzenle / akış bağla",Icons.Rounded.Edit){edit=source}}
                                        item{GlassButton("Yenile",Icons.Rounded.Refresh){refresh++}}
                                        item{GlassButton("Sil",Icons.Rounded.Delete){removing=source}}
                                    }
                                }
                            }
                        }
                    }
                    "Ayarlar"->LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        item{Text("Yenileme aralığı (HayFeed açıkken)",color=homeInk(theme))}
                        item{LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(listOf(0,5,15,30,60,120)){v->GlassButton(if(v==0)"Elle" else "$v dk",Icons.Rounded.Timer,selected=interval==v){interval=v;HayFeedStore.saveNumber(ctx,"interval",v)}}}}
                        item{Text("Panelde gösterilen içerik sayısı",color=homeInk(theme))}
                        item{LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(listOf(2,3,4,6)){v->GlassButton("$v",Icons.Rounded.Apps,selected=density==v){density=v;HayFeedStore.saveNumber(ctx,"density",v)}}}}
                        item{GlassButton("Tümünü okundu işaretle",Icons.Rounded.DoneAll){read=read+all.map{it.id};HayFeedStore.saveSet(ctx,"read",read)}}
                        item{
                            var server by remember{mutableStateOf(HayFeedStore.string(ctx,"facebook_bridge"))}
                            var serverError by remember{mutableStateOf("")}
                            HayFeedPanel(Modifier.fillMaxWidth()){
                                Text("Facebook • isteğe bağlı RSS-Bridge",color=homeInk(theme),fontWeight=FontWeight.Bold)
                                Text("Yalnızca güvendiğin, Facebook Bridge etkin HTTPS sunucusunu gir. Doğrudan açık profil okunamazsa profil adresi bu sunucuya gönderilir. Hesap veya çerez girilmez.",color=homeMuted(theme),fontSize=11.sp)
                                val (se,sg)=rememberHayFeedKeyboardGate()
                                OutlinedTextField(server,{server=it.take(2048)},readOnly=!se,modifier=Modifier.fillMaxWidth().then(sg),singleLine=true,label={Text("RSS-Bridge sunucusu (boş = kapalı)")})
                                HayFeedTvTextActions(server,onValueChange={server=it.take(2048)})
                                GlassButton("Kaydet ve yenile",Icons.Rounded.Refresh){runCatching{HayFeedSocialAddress.bridgeEndpoint(server)}.onSuccess{HayFeedStore.saveString(ctx,"facebook_bridge",it);server=it;serverError="Kaydedildi";refresh++}.onFailure{serverError=it.message.orEmpty()}}
                                if(serverError.isNotBlank())Text(serverError,color=homeMuted(theme),fontSize=11.sp)
                            }
                        }
                        item{Text("Yalnızca herkese açık içerikler okunur. Hesap, yorum gönderme, beğenme ve uygulama erişimi bu sürümde yoktur.",color=homeMuted(theme),fontSize=12.sp)}
                        if(legacy.isNotEmpty())item{Text("${legacy.size} eski hesap/uygulama kaynağı devre dışı; eski kayıtları korunuyor.",color=homeMuted(theme),fontSize=12.sp)}
                    }
                    else->{
                        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(listOf("Tümü")+feedKinds){kind->GlassButton(kind,feedIcon(kind),selected=category==kind){category=kind;sourceFilter=""}}}
                        if(sources.isNotEmpty())LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                            item{HayFeedSmallAction("Tüm kaynaklar",Icons.Rounded.List){sourceFilter=""}}
                            items(sources.filter{it.enabled},key={it.id}){source->GlassButton(source.name,feedIcon(source.kind),selected=sourceFilter==source.id){sourceFilter=source.id;category="Tümü"}}
                        }
                        val listState = rememberHayalLazyListState("hayfeed_list_${mode}_${category}_$sourceFilter")
                        LazyColumn(state = listState, modifier = Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                            if(mode=="Yeni" && category=="Tümü" && query.isBlank() && sourceFilter.isBlank()){
                                val kinds=listOf("Videolar","Sosyal","Forumlar","Haberler","Siteler")
                                items(kinds.chunked(if(wide)3 else 1)){group->
                                    Row(Modifier.fillMaxWidth().height(panelHeight),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                        group.forEach{kind->HayFeedReadPanel(kind,visible.filter{sourceMap[it.source]?.kind==kind},density,saved,{sourceMap[it.source]?.name.orEmpty()},{open(it)},{save(it)},{category=kind},{add(kind)},Modifier.weight(1f).fillMaxHeight())}
                                    }
                                }
                            }else{
                                if(visible.isEmpty())item{Text(if(loading)"İçerikler alınıyor…" else "Bu görünümde içerik yok.",color=homeMuted(theme))}
                                items(visible,key={it.id}){entry->HayFeedReadCard(entry,sourceMap[entry.source]?.name.orEmpty(),entry.id in saved,{open(entry)},{save(entry)})}
                            }
                        }
                    }
                }
        }
    }
    if(bridge)HayFeedBridgeDialog(onClose={bridge=false},onAdd={name,url,kind->
        if(sources.none{it.url==url})update(sources+HayFeedSource(UUID.randomUUID().toString(),name,url,kind))
        bridge=false;navigate("Kaynaklarım")
    })
    removing?.let{source->
        HayalDialogFocusGuard("hayfeed_remove_${source.id}")
        AlertDialog(onDismissRequest={removing=null},title={Text("Kaynağı kaldır?")},text={Text(source.name)},confirmButton={TextButton(onClick={update(sources.filterNot{it.id==source.id});cache=cache-source.id;HayFeedStore.remove(ctx,source);removing=null}){Text("Kaldır")}},dismissButton={TextButton(onClick={removing=null}){Text("Vazgeç")}})
    }
    }
}
private fun hayFeedMediaMatches(source:HayFeedSource,entry:HayFeedEntry):Boolean {
    val media=entry.mediaUrl.isNotBlank() || hayFeedYoutubeId(entry.link).isNotBlank() || HayFeedSocialAddress.isDirectMedia(entry.link)
    return when(source.mediaFilter) { "Medya" -> media; "Görseller" -> entry.image.isNotBlank(); "Metin" -> !media; else -> true }
}
private fun hayFeedNotify(ctx:Context,source:HayFeedSource,count:Int) {
    runCatching {
        val manager=ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if(!manager.areNotificationsEnabled())return
        if(android.os.Build.VERSION.SDK_INT>=33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return
        val channel="hayfeed_sources"
        manager.createNotificationChannel(android.app.NotificationChannel(channel,"HayFeed yeni içerikler",android.app.NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(source.id.hashCode(),android.app.Notification.Builder(ctx,channel).setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(source.name).setContentText("$count yeni HayFeed içeriği").setAutoCancel(true).build())
    }
}
private val FeedGold=androidx.compose.ui.graphics.Color(0xFFE7C58E)
@Composable
private fun HayFeedPlatformBadge(platform:String) {
    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(androidx.compose.ui.graphics.Color(HayFeedSourceCatalog.tone(platform)))
        .border(1.dp,androidx.compose.ui.graphics.Color.White.copy(.25f),RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
        Text(HayFeedSourceCatalog.glyph(platform),color=androidx.compose.ui.graphics.Color.White,fontSize=19.sp,fontWeight=FontWeight.Black)
    }
}
@Composable
private fun HayFeedSourceGlass(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xED25374B),androidx.compose.ui.graphics.Color(0xF5101C2B))))
        .border(1.dp,androidx.compose.ui.graphics.Color(0x8863788C),RoundedCornerShape(16.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable
private fun HayFeedSmartSourceEditor(source:HayFeedSource,existing:List<HayFeedSource>,globalInterval:Int,onClose:()->Unit,onBridge:()->Unit,onSave:(HayFeedSource,List<HayFeedEntry>?)->Unit) {
    val ctx=LocalContext.current
    val theme=LocalTheme.current
    var group by rememberSaveable(source.id){mutableStateOf(HayFeedSourceCatalog.groupFor(source.kind))}
    var platform by rememberSaveable(source.id){mutableStateOf(source.platform.ifBlank{HayFeedSocialAddress.platform(source.url).takeIf{it!="Otomatik"}?:HayFeedSourceCatalog.defaultPlatform(source.kind)})}
    var type by rememberSaveable(source.id){mutableStateOf(source.sourceType.ifBlank{if(source.url.isBlank())HayFeedSourceCatalog.types(platform).first() else "Bağlantı"})}
    var address by rememberSaveable(source.id){mutableStateOf(source.url)}
    var name by rememberSaveable(source.id){mutableStateOf(source.name)}
    var override by rememberSaveable(source.id){mutableStateOf(source.feedOverride)}
    var minutes by rememberSaveable(source.id){mutableIntStateOf(source.refreshMinutes)}
    var notify by rememberSaveable(source.id){mutableStateOf(source.notifyNew)}
    var enabled by rememberSaveable(source.id){mutableStateOf(source.enabled)}
    var filter by rememberSaveable(source.id){mutableStateOf(source.mediaFilter)}
    var advanced by rememberSaveable(source.id){mutableStateOf(source.feedOverride.isNotBlank())}
    var error by remember{mutableStateOf("")}
    var resolved by remember{mutableStateOf<HayFeedSource?>(null)}
    var preview by remember{mutableStateOf<List<HayFeedEntry>?>(null)}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    var probeJob by remember{mutableStateOf<Job?>(null)}
    fun invalidate(){probeJob?.cancel();busy=false;resolved=null;preview=null;error=""}
    fun candidate():HayFeedSource {
        val url=HayFeedReader.normalize(HayFeedSourceCatalog.resolve(address,platform,type))
        val alternative=override.trim().takeIf{it.isNotBlank()}?.let{HayFeedReader.normalize(it)}.orEmpty()
        require(existing.none{it.id!=source.id && it.url==url && it.feedOverride==alternative}){"Bu kaynak zaten ekli."}
        val label=name.trim().ifBlank{Uri.parse(url).lastPathSegment?.take(80)?.takeIf{it.isNotBlank()} ?: URL(url).host}
        return source.copy(name=label,url=url,kind=HayFeedSourceCatalog.kind(if(group=="Tümü")HayFeedSourceCatalog.groups.entries.firstOrNull{platform in it.value}?.key.orEmpty() else group,platform),enabled=enabled,feedOverride=alternative,platform=platform,sourceType=type,refreshMinutes=minutes,notifyNew=notify,mediaFilter=filter)
    }
    fun test(){
        invalidate()
        val next=runCatching{candidate()}.getOrElse{error=it.message.orEmpty();return}
        resolved=next;busy=true
        probeJob=scope.launch {
            try { preview=withContext(Dispatchers.IO){HayFeedReader.load(next,ctx)} }
            catch(c:CancellationException){throw c}
            catch(e:Exception){error=e.message.orEmpty().ifBlank{"Kaynak okunamadı."}}
            finally{busy=false}
        }
    }
    BackHandler{onClose()}
    BoxWithConstraints(Modifier.fillMaxSize().background(homeBackgroundBrush(theme))){
        val wide=maxWidth>=760.dp
        val groups=HayFeedSourceCatalog.groups.keys.toList()+"Tümü"
        val choices=if(group=="Tümü")HayFeedSourceCatalog.platforms else HayFeedSourceCatalog.groups[group].orEmpty().let{if(platform in it)it else (listOf(platform)+it).distinct()}
        val form:@Composable ()->Unit={
            HayFeedSourceGlass(Modifier.fillMaxWidth()){
                Text("01  •  PLATFORM SEÇ",color=FeedGold,fontSize=12.sp,fontWeight=FontWeight.Bold)
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(groups){v->GlassButton(v,Icons.Rounded.Public,selected=group==v){group=v;invalidate();if(v!="Tümü" && platform !in HayFeedSourceCatalog.groups[v].orEmpty()){platform=HayFeedSourceCatalog.groups.getValue(v).first();type=HayFeedSourceCatalog.types(platform).first()}}}}
                choices.chunked(if(wide)4 else 3).forEach{row->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        row.forEach{v->
                            val shape=RoundedCornerShape(10.dp)
                            FocusBox(Modifier.weight(1f).height(72.dp),shape,onClick={platform=v;type=HayFeedSourceCatalog.types(v).first();invalidate()}){focused->
                                Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(if(platform==v)0xFF57462F else 0xFF3B4D61),androidx.compose.ui.graphics.Color(0xFF101B29)))).border(if(focused)2.dp else 1.dp,if(focused)androidx.compose.ui.graphics.Color.White else if(platform==v)FeedGold else androidx.compose.ui.graphics.Color(0xFF53667C),shape).padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                                    HayFeedPlatformBadge(v);Text(v,color=if(platform==v)FeedGold else androidx.compose.ui.graphics.Color.White,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                }
                            }
                        }
                        repeat((if(wide)4 else 3)-row.size){Spacer(Modifier.weight(1f))}
                    }
                }
                Text("02  •  "+platform+" kaynağı",color=FeedGold,fontSize=13.sp,fontWeight=FontWeight.Bold)
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(HayFeedSourceCatalog.types(platform)){v->GlassButton(v,Icons.Rounded.Link,selected=type==v){type=v;invalidate()}}}
                val (ae,ag)=rememberHayFeedKeyboardGate()
                OutlinedTextField(address,{address=it.take(2048);invalidate()},readOnly=!ae,modifier=Modifier.fillMaxWidth().then(ag),singleLine=true,label={Text(type+" / adres")})
                HayFeedTvTextActions(address,onValueChange={address=it.take(2048);invalidate()})
                val (ne,ng)=rememberHayFeedKeyboardGate()
                OutlinedTextField(name,{name=it.take(80);invalidate()},readOnly=!ne,modifier=Modifier.fillMaxWidth().then(ng),singleLine=true,label={Text("Kaynak adı (isteğe bağlı)")})
                HayFeedTvTextActions(name,onValueChange={name=it.take(80);invalidate()})
                GlassButton(if(advanced)"Alternatif akışı gizle" else "Alternatif RSS / Atom / JSON akışı",Icons.Rounded.RssFeed){advanced=!advanced}
                if(advanced){
                    val (fe,fg)=rememberHayFeedKeyboardGate()
                    OutlinedTextField(override,{override=it.take(2048);invalidate()},readOnly=!fe,modifier=Modifier.fillMaxWidth().then(fg),singleLine=true,label={Text("İzinli alternatif akış adresi")})
                    HayFeedTvTextActions(override,onValueChange={override=it.take(2048);invalidate()})
                    GlassButton("Hazır akış sistemleri",Icons.Rounded.RssFeed,onClick=onBridge)
                }
                Text("Açık içerikler okunur. Giriş, özel hesap, beğenme ve yorum gönderme desteklenmez.",color=androidx.compose.ui.graphics.Color(0xFFA3B4C6),fontSize=11.sp)
                GlassButton(if(busy)"Çözümleme sürüyor…" else "Adresi çözümle ve içerik çek",Icons.Rounded.Search){if(!busy)test()}
            }
        }
        val result:@Composable ()->Unit={
            HayFeedSourceGlass(Modifier.fillMaxWidth()){
                Text("03  •  KAYNAK ÖNİZLEMESİ",color=FeedGold,fontSize=12.sp,fontWeight=FontWeight.Bold)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){HayFeedPlatformBadge(platform);Column(Modifier.weight(1f)){Text(name.ifBlank{platform},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold);Text(type,color=FeedGold,fontSize=11.sp)}}
                Text(resolved?.url?:"Henüz adres çözülmedi.",color=androidx.compose.ui.graphics.Color(0xFFC3D1DF),fontSize=11.sp)
                if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                if(error.isNotBlank())Text(error,color=androidx.compose.ui.graphics.Color(0xFFFFB7A8),fontSize=12.sp)
                preview?.let{rows->
                    Text("${rows.size} gerçek içerik • ${rows.count{resolved?.let{s->hayFeedMediaMatches(s,it)}==true}} filtreye uygun",color=FeedGold,fontSize=12.sp)
                    rows.take(5).forEach{entry->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){HayFeedCover(entry,Modifier.size(54.dp,42.dp));Text(entry.title,color=androidx.compose.ui.graphics.Color.White,fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))}}
                    if(rows.isEmpty())Text("Akış okundu ancak yeni içerik bulunamadı.",color=androidx.compose.ui.graphics.Color.White,fontSize=11.sp)
                }
                Text("04  •  KAYNAK AYARLARI",color=FeedGold,fontSize=12.sp,fontWeight=FontWeight.Bold)
                Text("Yenileme (HayFeed açıkken)",color=androidx.compose.ui.graphics.Color.White,fontSize=12.sp)
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(listOf(-1,0,5,15,30,60,120)){v->GlassButton(if(v==-1)"Genel ($globalInterval dk)" else if(v==0)"Elle" else "$v dk",Icons.Rounded.Timer,selected=minutes==v){minutes=v}}}
                Text("İçerik filtresi",color=androidx.compose.ui.graphics.Color.White,fontSize=12.sp)
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(listOf("Tümü","Medya","Görseller","Metin")){v->GlassButton(v,Icons.Rounded.FilterList,selected=filter==v){filter=v;resolved=resolved?.copy(mediaFilter=v)}}}
                GlassButton(if(notify)"Bildirimler açık" else "Bildirimler kapalı",Icons.Rounded.Notifications,selected=notify){notify=!notify}
                if(notify)Text("Yeni içerik bildirimleri için Android bildirim izni gerekir.",color=FeedGold,fontSize=11.sp)
                GlassButton(if(enabled)"Kaynak etkin" else "Kaynak duraklatıldı",Icons.Rounded.PlayArrow,selected=enabled){enabled=!enabled}
                GlassButton(if(source.url.isBlank())"Kaynağı takip et" else "Değişiklikleri kaydet",Icons.Rounded.Check,selected=true){
                    if(!busy)runCatching{candidate()}.onSuccess{next->onSave(next,preview?.takeIf{resolved?.url==next.url && resolved?.feedOverride==next.feedOverride})}.onFailure{error=it.message.orEmpty()}
                }
                Text("Bağlantının hazırlanması içerik erişimi garantisi değildir. Kaydedilen kaynaklar daha sonra yenilenebilir.",color=androidx.compose.ui.graphics.Color(0xFFA3B4C6),fontSize=11.sp)
            }
        }
        Column(Modifier.fillMaxSize().padding(if(wide)14.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                HayFeedSmallAction("",Icons.Rounded.ArrowBack,onClose)
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_haylife),null,Modifier.size(38.dp))
                Column(Modifier.weight(1f)){Text("HAYFEED  /  KAYNAK MERKEZİ",color=FeedGold,fontSize=11.sp,fontWeight=FontWeight.Bold);Text(if(source.url.isBlank())"Akıllı kaynak ekle" else "Kaynağı düzenle",color=homeInk(theme),fontSize=if(wide)23.sp else 18.sp,fontWeight=FontWeight.Black)}
                HayFeedSmallAction("Kapat",Icons.Rounded.Close,onClose)
            }
            if(wide)Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Column(Modifier.weight(1.5f).fillMaxHeight().verticalScroll(rememberScrollState())){form()}
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())){result()}
            }else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){form();result()}
        }
    }
}

@Composable
private fun HayFeedReadCard(entry:HayFeedEntry,source:String,saved:Boolean,onOpen:()->Unit,onSave:()->Unit){
    val theme=LocalTheme.current
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
        FocusBox(Modifier.weight(1f).heightIn(min=70.dp),RoundedCornerShape(8.dp),onClick=onOpen){
            Row(Modifier.fillMaxWidth().padding(6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                HayFeedCover(entry,Modifier.size(80.dp,58.dp))
                Column(Modifier.weight(1f)){
                    Text(entry.title,color=homeInk(theme),fontSize=13.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                    Text(source,color=homeMuted(theme),fontSize=10.sp,maxLines=1)
                    Text(entry.description,color=homeMuted(theme),fontSize=11.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    HayFeedMetrics(entry)
                }
            }
        }
        HayFeedSmallAction("",if(saved)Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,onSave)
    }
}
@Composable
private fun HayFeedReadPanel(kind:String,entries:List<HayFeedEntry>,density:Int,saved:Set<String>,nameOf:(HayFeedEntry)->String,onOpen:(HayFeedEntry)->Unit,onSave:(HayFeedEntry)->Unit,onAll:()->Unit,onAdd:()->Unit,modifier:Modifier){
    val theme=LocalTheme.current
    HayFeedPanel(modifier){
        HayFeedPanelHeader(if(kind=="Sosyal")"Sosyal Medya" else kind,feedIcon(kind),onAll)
        if(entries.isEmpty()){
            Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                Icon(feedIcon(kind),null,tint=homeFocus(theme),modifier=Modifier.size(32.dp))
                Text("Henüz içerik yok",color=homeMuted(theme),fontSize=12.sp)
                GlassButton("Kaynak ekle",Icons.Rounded.Add,onClick=onAdd)
            }
        }else{
            val first=entries.first()
            if((kind=="Videolar" || kind=="Sosyal") && entries.size>1){
                FocusBox(Modifier.fillMaxWidth().height(104.dp),RoundedCornerShape(8.dp),onClick={onOpen(first)}){HayFeedCover(first,Modifier.fillMaxSize())}
            }
            LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                items(entries.take(density),key={it.id}){entry->HayFeedReadCard(entry,nameOf(entry),entry.id in saved,{onOpen(entry)},{onSave(entry)})}
            }
        }
    }
}
@Composable
private fun HayFeedReadDetail(entry:HayFeedEntry,source:String,saved:Boolean,followed:Boolean,onSave:()->Unit,onFollow:()->Unit,onClose:()->Unit){
    val theme=LocalTheme.current
    val yt=hayFeedYoutubeId(entry.link).ifBlank{hayFeedYoutubeId(entry.mediaUrl)}
    val direct=entry.mediaUrl.ifBlank{entry.link.takeIf{HayFeedSocialAddress.isDirectMedia(it)}.orEmpty()}
    val hasMedia=yt.isNotBlank() || direct.isNotBlank()
    var tab by remember(entry.id){mutableStateOf(if(hasMedia)"Medya" else "İçerik")}
    var fullscreen by remember(entry.id){mutableStateOf(false)}
    var asset by remember(entry.id){mutableStateOf<HayFeedReaderMedia?>(null)}
    val readerState=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    BackHandler {
        if(fullscreen) fullscreen=false
        else if(asset!=null) asset=null
        else onClose()
    }
    Column(Modifier.fillMaxSize().background(if(fullscreen) androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Black,androidx.compose.ui.graphics.Color.Black)) else homeBackgroundBrush(theme))){
        if(!fullscreen) {
            HayFeedPanel(Modifier.fillMaxWidth().padding(5.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    HayFeedSmallAction("",Icons.Rounded.ArrowBack){if(asset!=null)asset=null else onClose()}
                    Column(Modifier.weight(1f)){Text(entry.title,color=homeInk(theme),fontSize=15.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(source,color=homeMuted(theme),fontSize=10.sp,maxLines=1)}
                    HayFeedSmallAction("",if(saved)Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,onSave)
                    HayFeedSmallAction("",if(followed)Icons.Rounded.Star else Icons.Rounded.StarBorder,onFollow)
                    if(tab=="Medya" || asset!=null) HayFeedSmallAction("Tam ekran",Icons.Rounded.Fullscreen){fullscreen=true}
                }
                if(asset==null)LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    item{GlassButton("İçerik",Icons.Rounded.Article,selected=tab=="İçerik"){tab="İçerik"}}
                    if(hasMedia)item{GlassButton("İzle / dinle",Icons.Rounded.PlayArrow,selected=tab=="Medya"){tab="Medya"}}
                    if(Uri.parse(entry.link).host=="bsky.app")item{GlassButton("Yorumlar",Icons.Rounded.Forum,selected=tab=="Yorumlar"){tab="Yorumlar"}}
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()){
            val selectedAsset=asset
            if(selectedAsset!=null) {
                when(selectedAsset.type){
                    "image"->AsyncImage(model=selectedAsset.url,contentDescription="İçerik görseli",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
                    "youtube"->HayFeedYoutubePlayer(hayFeedYoutubeId(selectedAsset.url),Modifier.fillMaxSize(),fullscreen=fullscreen,onFullscreen={fullscreen=it})
                    else->HayFeedMedia(selectedAsset.url,Modifier.fillMaxSize())
                }
            } else when(tab){
                "Medya"->if(yt.isNotBlank())HayFeedYoutubePlayer(yt,Modifier.fillMaxSize(),fullscreen=fullscreen,onFullscreen={fullscreen=it})else HayFeedMedia(direct,Modifier.fillMaxSize())
                "Yorumlar"->HayFeedPublicReplies(entry,Modifier.fillMaxSize().padding(6.dp))
                else->readerState.SaveableStateProvider(entry.id){HayFeedNativeReader(entry,Modifier.fillMaxSize().padding(horizontal=7.dp),onAsset={asset=it;fullscreen=true})}
            }
            if(fullscreen) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).background(androidx.compose.ui.graphics.Color.Black.copy(.65f),RoundedCornerShape(7.dp))){
                HayFeedSmallAction("Küçült",Icons.Rounded.FullscreenExit){fullscreen=false}
            }
        }
    }
}

@Composable
private fun HayFeedPublicReplies(entry:HayFeedEntry,modifier:Modifier){
    val theme=LocalTheme.current
    var rows by remember(entry.id){mutableStateOf(emptyList<HayFeedReply>())}
    var busy by remember(entry.id){mutableStateOf(true)}
    var error by remember(entry.id){mutableStateOf("")}
    LaunchedEffect(entry.id){try{rows=withContext(Dispatchers.IO){HayFeedReader.blueskyReplies(entry)}}catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty()}finally{busy=false}}
    LazyColumn(modifier,verticalArrangement=Arrangement.spacedBy(6.dp)){
        if(busy)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
        if(error.isNotBlank())item{Text(error,color=homeMuted(theme))}
        if(!busy && error.isBlank() && rows.isEmpty())item{Text("Açık yanıt bulunamadı.",color=homeMuted(theme))}
        items(rows,key={it.id}){row->HayFeedPanel(Modifier.fillMaxWidth().padding(start=(row.depth.coerceIn(0,3)*12).dp)){Text(row.author,color=homeFocus(theme));Text(row.text,color=homeInk(theme));if(row.likes>=0)Text("${row.likes} beğeni",color=homeMuted(theme),fontSize=11.sp)}}
    }
}
@Composable
private fun HayFeedNativeReader(entry:HayFeedEntry,modifier:Modifier,onAsset:(HayFeedReaderMedia)->Unit){
    val theme=LocalTheme.current
    var address by rememberSaveable(entry.id){mutableStateOf(entry.link)}
    var previous by rememberSaveable(entry.id){mutableStateOf(arrayListOf<String>())}
    var reload by remember(entry.id){mutableIntStateOf(0)}
    var page by remember(entry.id){mutableStateOf<HayFeedReaderPage?>(null)}
    var busy by remember(entry.id){mutableStateOf(true)}
    var error by remember(entry.id){mutableStateOf("")}
    LaunchedEffect(address,reload){
        busy=true;error="";page=null
        try{if(Uri.parse(address).host!="bsky.app" && hayFeedYoutubeId(address).isBlank())page=withContext(Dispatchers.IO){HayFeedArticleReader.load(address)}}
        catch(c:CancellationException){throw c}catch(e:Exception){error=e.message.orEmpty().ifBlank{"Tam içerik alınamadı."}}finally{busy=false}
    }
    Column(modifier,verticalArrangement=Arrangement.spacedBy(6.dp)){
        LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
            item{GlassButton("Yenile",Icons.Rounded.Refresh){reload++}}
            if(previous.isNotEmpty())item{GlassButton("Önceki sayfa",Icons.Rounded.ArrowBack){address=previous.last();previous=ArrayList(previous.dropLast(1))}}
            if(!page?.next.isNullOrBlank())item{GlassButton("Sonraki sayfa",Icons.Rounded.ArrowForward){val next=page?.next.orEmpty();if(next.isNotBlank() && next !in previous){previous=ArrayList(previous+address);address=next}}}
        }
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(error.isNotBlank())Text(error+" • Akış özeti gösteriliyor.",color=homeMuted(theme),fontSize=12.sp)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
            item{HayFeedMetrics(entry)}
            if(entry.image.isNotBlank())item{FocusBox(Modifier.fillMaxWidth().height(180.dp),RoundedCornerShape(9.dp),onClick={onAsset(HayFeedReaderMedia(entry.image,"image"))}){AsyncImage(model=entry.image,contentDescription="Görseli büyüt",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}}
            val posts=page?.posts.orEmpty()
            if(posts.isEmpty())item{Text(entry.description.ifBlank{"Kaynak içerik özeti sunmadı."},color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp)}
            else items(posts.size){index->
                val post=posts[index]
                HayFeedPanel(Modifier.fillMaxWidth()){
                    if(post.author.isNotBlank())Text(post.author,color=homeFocus(theme),fontWeight=FontWeight.Bold)
                    Text(post.text,color=homeInk(theme),fontSize=15.sp,lineHeight=22.sp)
                    post.media.forEach{media->
                        if(media.type=="image")FocusBox(Modifier.fillMaxWidth().height(180.dp),RoundedCornerShape(8.dp),onClick={onAsset(media)}){AsyncImage(model=media.url,contentDescription="Görseli büyüt",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}
                        else GlassButton("İzle / dinle",Icons.Rounded.PlayArrow,Modifier.fillMaxWidth()){onAsset(media)}
                    }
                }
            }
        }
    }
}
