package com.hayalos.launcher

import java.net.URI
import java.util.Locale

/** Public profile normalization only; no login, cookies or private feed extraction. */
internal object HayFeedSocialAddress {
    val platforms = listOf("Otomatik","Facebook","Instagram","X","TikTok","Threads","YouTube","Telegram","Reddit","Bluesky","Mastodon","LinkedIn")
    private fun host(url:String)=runCatching{URI(url).host.orEmpty().lowercase(Locale.ROOT)}.getOrDefault("")
    fun platform(url:String):String {
        val h=host(if(url.contains("://"))url else "https://"+url)
        return when {
            h=="facebook.com" || h.endsWith(".facebook.com") || h=="fb.watch" -> "Facebook"
            h=="instagram.com" || h.endsWith(".instagram.com") -> "Instagram"
            h in setOf("x.com","www.x.com","twitter.com","www.twitter.com","mobile.twitter.com") -> "X"
            h=="tiktok.com" || h.endsWith(".tiktok.com") -> "TikTok"
            h in setOf("threads.net","www.threads.net","threads.com","www.threads.com") -> "Threads"
            h in setOf("youtube.com","www.youtube.com","m.youtube.com","youtu.be") -> "YouTube"
            h=="t.me" -> "Telegram"
            h=="reddit.com" || h.endsWith(".reddit.com") -> "Reddit"
            h=="bsky.app" -> "Bluesky"
            h=="linkedin.com" || h.endsWith(".linkedin.com") -> "LinkedIn"
            else -> "Otomatik"
        }
    }
    fun resolve(raw:String,platform:String="Otomatik"):String {
        val value=raw.trim()
        require(value.isNotBlank()){"Kaynak adresini gir."}
        if(value.matches(Regex("UC[A-Za-z0-9_-]{22}")))return value
        if(value.contains("://"))return value
        val looksLikeAddress=value.substringBefore('/').contains('.') && !value.startsWith('@')
        if(looksLikeAddress && (platform=="Otomatik" || value.contains('/') || this.platform(value)!="Otomatik"))return value
        if(platform=="Otomatik" && value.startsWith('@') && value.count{it=='@'}==2)return resolve(value,"Mastodon")
        if(platform=="Bluesky"){
            if(value.startsWith("bsky.app/"))return "https://"+value
            val actor=value.trimStart('@')
            require(actor.matches(Regex("[A-Za-z0-9.:%_-]{3,250}"))){"Bluesky kullanıcı adı geçersiz."}
            return "https://bsky.app/profile/"+actor
        }
        if(platform=="Mastodon"){
            val pair=value.trimStart('@').split('@')
            require(pair.size==2 && pair[0].matches(Regex("[A-Za-z0-9_]+")) && pair[1].matches(Regex("[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"))){"Mastodon için @kullanıcı@sunucu adresini gir."}
            return "https://"+pair[1]+"/@"+pair[0]
        }
        if(platform=="Reddit" && value.matches(Regex("(r|u|user)/[A-Za-z0-9_-]+")))return "https://www.reddit.com/"+value
        val id=value.trimStart('@')
        require(id.matches(Regex("[A-Za-z0-9._-]{1,100}"))){"Profil bağlantısını veya geçerli kullanıcı adını gir."}
        return when(platform){
            "Facebook"->"https://www.facebook.com/"+id
            "Instagram"->"https://www.instagram.com/"+id+"/"
            "X"->"https://x.com/"+id
            "TikTok"->"https://www.tiktok.com/@"+id
            "Threads"->"https://www.threads.net/@"+id
            "YouTube"->"https://www.youtube.com/@"+id
            "Telegram"->"https://t.me/"+id
            "Reddit"->"https://www.reddit.com/user/"+id
            "LinkedIn"->"https://www.linkedin.com/in/"+id
            else->error("Yalnız kullanıcı adı girildi. Önce platform seç veya tam adres gir.")
        }
    }
    fun bridgeEndpoint(raw:String):String {
        val value=raw.trim()
        if(value.isBlank())return ""
        val u=URI(value)
        require(u.scheme=="https" && !u.host.isNullOrBlank() && u.userInfo==null && u.query==null && u.fragment==null){"RSS-Bridge için sorgu veya parola içermeyen HTTPS sunucu adresi gir."}
        return value
    }
    fun facebookBridgeUrl(profile:String,server:String):String {
        if(server.isBlank() || platform(profile)!="Facebook")return ""
        val u=URI(profile)
        val parts=u.path.orEmpty().trim('/').split('/')
        val name=parts.firstOrNull().orEmpty()
        val id=if(name=="profile.php")u.query.orEmpty().split('&').firstOrNull{it.startsWith("id=")}?.substringAfter('=') .orEmpty() else name
        if(!id.matches(Regex("[A-Za-z0-9._-]{1,100}")) || name in setOf("groups","login","watch","share","reel","story.php","posts"))return ""
        val root=bridgeEndpoint(server)
        return root+"?action=display&bridge=FacebookBridge&context=User&u="+java.net.URLEncoder.encode(id,"UTF-8")+"&media_type=all&format=Atom"
    }
    fun restrictedHost(h:String)=platform("https://"+h) in setOf("Facebook","Instagram","X","TikTok","Threads","LinkedIn")
    fun unavailable(h:String)=platform("https://"+h)+" açık profil akışı vermedi. Kaynağı düzenleyip izinli alternatif RSS/Atom/JSON akışı bağla."
    fun isDirectMedia(url:String)=runCatching{
        val u=URI(url);u.scheme in setOf("https","http") && u.host!=null && u.userInfo==null && u.path.orEmpty().substringAfterLast('.').lowercase(Locale.ROOT) in setOf("mp4","webm","m3u8","mpd","mp3","m4a","ogg","wav","aac","flac")
    }.getOrDefault(false)
    fun isPostFor(profile:String,post:String,authorConfirmed:Boolean=false):Boolean=runCatching{
        val a=URI(profile);val b=URI(post)
        if(b.scheme!="https" || b.userInfo!=null || platform(profile)!=platform(post))return@runCatching false
        val p=a.path.orEmpty().trim('/').split('/');val q=b.path.orEmpty().trim('/').split('/')
        val name=p.firstOrNull().orEmpty()
        if(name.isBlank())return@runCatching false
        when(platform(profile)){
            "Facebook"-> (name=="groups" && p.size>=2 && q.size>=4 && q[0]=="groups" && q[1].equals(p[1],true) && q[2] in setOf("posts","permalink")) || q.size>=3 && q[0].equals(name,true) && q[1] in setOf("posts","videos","reel") || (name=="profile.php" && b.path=="/story.php" && a.query.orEmpty().substringAfter("id=").substringBefore('&').takeIf{it.isNotBlank()}?.let{b.query.orEmpty().split('&').contains("id="+it)}==true)
            "X"-> q.size>=3 && q[0].equals(name,true) && q[1]=="status"
            "TikTok"-> q.size>=3 && q[0].equals(name,true) && q[1]=="video"
            "Threads"-> q.size>=3 && q[0].equals(name,true) && q[1]=="post"
            "Instagram"-> authorConfirmed && q.size>=2 && q[0] in setOf("p","reel","tv")
            "LinkedIn"-> authorConfirmed && b.path.orEmpty().startsWith("/posts/")
            else->false // Unattributable global post links are not treated as a profile feed.
        }
    }.getOrDefault(false)
}
