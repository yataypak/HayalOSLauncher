package com.hayalos.launcher

import java.net.URI
import java.net.URLEncoder

/** Source types describe accepted inputs, not guaranteed provider access. */
internal object HayFeedSourceCatalog {
    val groups = linkedMapOf(
        "Sosyal medya" to listOf("Facebook","Instagram","X","TikTok","Threads","Bluesky","Mastodon","LinkedIn","Telegram","Reddit"),
        "Haber" to listOf("Haber sitesi","RSS / Atom","Google Haberler"),
        "Forum" to listOf("Forum sitesi","Discourse","XenForo","Reddit"),
        "Video" to listOf("YouTube","Vimeo","PeerTube","Dailymotion","TikTok"),
        "İçerik" to listOf("Web sitesi","Blog","Podcast","JSON Feed","RSS / Atom","GitHub / GitLab")
    )
    val platforms = groups.values.flatten().distinct()
    fun types(platform:String):List<String> = when(platform) {
        "Facebook" -> listOf("Kullanıcı","Sayfa","Grup","Gönderi / video","Bağlantı")
        "Instagram" -> listOf("Kullanıcı","Gönderi / Reels","Bağlantı")
        "X" -> listOf("Kullanıcı","Liste","Gönderi","Bağlantı")
        "TikTok","Threads" -> listOf("Kullanıcı","Gönderi / video","Bağlantı")
        "Bluesky" -> listOf("Kullanıcı","Liste / akış","Gönderi","Bağlantı")
        "Mastodon" -> listOf("Kullanıcı","Etiket","Gönderi","Bağlantı")
        "LinkedIn" -> listOf("Kullanıcı","Sayfa / şirket","Grup","Gönderi","Bağlantı")
        "Telegram" -> listOf("Kanal","Grup","Gönderi","Bağlantı")
        "Reddit" -> listOf("Topluluk","Kullanıcı","Konu","Bağlantı")
        "YouTube" -> listOf("Kanal","Kullanıcı adı","Oynatma listesi","Video","Bağlantı")
        "Vimeo","PeerTube","Dailymotion" -> listOf("Kanal","Kullanıcı","Video","Bağlantı")
        "Forum sitesi","Discourse","XenForo" -> listOf("Forum","Kategori","Konu","RSS","Bağlantı")
        "Haber sitesi" -> listOf("Site","Kategori","Yazar","RSS","Bağlantı")
        "Google Haberler" -> listOf("Arama konusu","Bağlantı")
        "Podcast" -> listOf("Kanal","Bölüm","RSS","Bağlantı")
        "RSS / Atom","JSON Feed" -> listOf("Akış adresi")
        "GitHub / GitLab" -> listOf("Depo","Sürüm akışı","Bağlantı")
        else -> listOf("Site","Kategori","Bağlantı")
    }
    fun kind(group:String,platform:String):String = when {
        group=="Haber" -> "Haberler"
        group=="Forum" -> "Forumlar"
        group=="Video" || platform=="YouTube" -> "Videolar"
        group=="Sosyal medya" -> "Sosyal"
        else -> "Siteler"
    }
    fun groupFor(kind:String):String = when(kind) {
        "Sosyal" -> "Sosyal medya"; "Haberler" -> "Haber"; "Forumlar" -> "Forum"; "Videolar" -> "Video"; else -> "İçerik"
    }
    fun defaultPlatform(kind:String):String = when(kind) {
        "Sosyal" -> "Facebook"; "Haberler" -> "Haber sitesi"; "Forumlar" -> "Forum sitesi"; "Videolar" -> "YouTube"; else -> "Web sitesi"
    }
    fun resolve(raw:String,platform:String,type:String):String {
        val v=raw.trim()
        require(v.isNotBlank()){"Kaynak adresini gir."}
        if(v.contains("://")) {
            val u=URI(v)
            require(u.scheme in setOf("http","https") && !u.host.isNullOrBlank() && u.userInfo==null){"Geçerli HTTP/HTTPS adresi gir."}
            return v
        }
        if(platform=="Google Haberler" && type=="Arama konusu") return "https://news.google.com/rss/search?q="+URLEncoder.encode(v,"UTF-8")+"&hl=tr&gl=TR&ceid=TR:tr"
        if(platform=="GitHub / GitLab" && v.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))) return "https://github.com/"+v+if(type=="Sürüm akışı")"/releases.atom" else "/commits.atom"
        if(platform=="YouTube" && type=="Oynatma listesi" && v.matches(Regex("[A-Za-z0-9_-]{10,150}")))return "https://www.youtube.com/feeds/videos.xml?playlist_id="+v
        if(platform=="YouTube" && type=="Video" && v.matches(Regex("[A-Za-z0-9_-]{11}")))return "https://www.youtube.com/watch?v="+v
        val id=v.trimStart('@')
        if(id.matches(Regex("[A-Za-z0-9._-]{1,100}"))) {
            if(platform=="Facebook" && type=="Grup")return "https://www.facebook.com/groups/"+id
            if(platform=="LinkedIn" && type=="Sayfa / şirket")return "https://www.linkedin.com/company/"+id
            if(platform=="LinkedIn" && type=="Grup")return "https://www.linkedin.com/groups/"+id
            if(platform=="Reddit" && type=="Topluluk")return "https://www.reddit.com/r/"+id
            if(platform=="Vimeo" && type=="Video" && id.all(Char::isDigit))return "https://vimeo.com/"+id
            if(platform=="Vimeo" && type in listOf("Kanal","Kullanıcı"))return "https://vimeo.com/"+(if(type=="Kanal")"channels/" else "")+id
            if(platform=="Dailymotion" && type=="Video")return "https://www.dailymotion.com/video/"+id
            if(platform=="Dailymotion" && type=="Kanal")return "https://www.dailymotion.com/"+id
        }
        if(platform in HayFeedSocialAddress.platforms && platform!="Otomatik" && type in listOf("Kullanıcı","Sayfa","Kanal","Kullanıcı adı","Grup"))return HayFeedSocialAddress.resolve(v,platform)
        if(platform=="Reddit" && v.startsWith("r/"))return HayFeedSocialAddress.resolve(v,platform)
        if(v.substringBefore('/').contains('.') && !v.startsWith('@'))return "https://"+v
        error("Bu kaynak türü için tam bağlantı gerekli.")
    }
    fun glyph(platform:String):String = when(platform) {
        "Facebook" -> "f"; "Instagram" -> "◎"; "X" -> "𝕏"; "TikTok" -> "♪"; "Threads" -> "@"; "Bluesky" -> "B"; "Mastodon" -> "m"; "LinkedIn" -> "in"; "Telegram" -> "➤"; "Reddit" -> "r"; "YouTube" -> "▶"; "Vimeo" -> "v"; "PeerTube" -> "▷"; "Dailymotion" -> "d"; "RSS / Atom" -> "◔"; "JSON Feed" -> "{}"; "Google Haberler" -> "G"; "GitHub / GitLab" -> "⌘"; "XenForo" -> "Xf"; else -> "▤"
    }
    fun tone(platform:String):Long = when(platform) {
        "Facebook","Bluesky" -> 0xFF1877D2; "Instagram" -> 0xFFB43870; "X","Threads","TikTok" -> 0xFF11151C; "YouTube" -> 0xFFC82832; "Telegram","Vimeo" -> 0xFF278EBC; "Reddit","RSS / Atom","PeerTube" -> 0xFFD36A32; "Mastodon","Podcast" -> 0xFF6955AF; "LinkedIn" -> 0xFF14669C; else -> 0xFF3A6877
    }
}
