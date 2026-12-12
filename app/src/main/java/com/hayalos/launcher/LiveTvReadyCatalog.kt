package com.hayalos.launcher

/** Canlı TV kaynak merkezindeki doğrulanmış açık listeler ve uygulama depo bağlantıları. */
internal data class LiveTvReadySource(
    val title: String,
    val description: String,
    val category: String,
    val protocol: String,
    val address: String = "",
    val externalUrl: String = "",
    val sourceType: String = "m3u"
) {
    val canImport: Boolean get() = address.isNotBlank()
}

internal object LiveTvReadyCatalog {
    val items = listOf(
        LiveTvReadySource("IPTV-ORG • Türkiye", "Türkiye kanalları • ülke listesi", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/countries/tr.m3u"),
        LiveTvReadySource("IPTV-ORG • Dünya", "Dünya genelindeki açık yayınlar", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/index.m3u"),
        LiveTvReadySource("IPTV-ORG • Ülkeler", "Ülkelere göre ayrılmış yayınlar", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/index.country.m3u"),
        LiveTvReadySource("IPTV-ORG • Diller", "Yayın diline göre listeler", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/index.language.m3u"),
        LiveTvReadySource("IPTV-ORG • Kategoriler", "Spor, haber, belgesel ve diğer türler", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/index.category.m3u"),
        LiveTvReadySource("IPTV-ORG • Spor", "Açık spor kanalları", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/categories/sports.m3u"),
        LiveTvReadySource("IPTV-ORG • Haber", "Açık haber kanalları", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/categories/news.m3u"),
        LiveTvReadySource("IPTV-ORG • Çocuk", "Açık çocuk kanalları", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/categories/kids.m3u"),
        LiveTvReadySource("IPTV-ORG • Film kanalları", "Film yayınlayan açık TV kanalları; VOD kataloğu değildir", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/categories/movies.m3u"),
        LiveTvReadySource("IPTV-ORG • Dizi kanalları", "Dizi yayınlayan açık TV kanalları; VOD kataloğu değildir", "Canlı TV", "M3U", "https://iptv-org.github.io/iptv/categories/series.m3u"),
        LiveTvReadySource("IPTV Nexus • Türkiye", "Türkiye için açık yayın listesi", "Canlı TV", "M3U", "https://dearbulut.github.io/iptv/playlists/country/tr.m3u"),
        LiveTvReadySource("IPTV Nexus • Çalışanlar", "Sağlık kontrolünden geçen açık yayınlar", "Canlı TV", "M3U", "https://dearbulut.github.io/iptv/playlists/online.m3u"),
        LiveTvReadySource("Legal Free IPTV", "Açık lisanslı canlı yayın ve VOD listesi", "Film / Dizi", "M3U", "https://biskyt.github.io/legalFreeIPTVplaylist/playlist.m3u"),
        LiveTvReadySource("Legal Free IPTV • Filmler", "Açık lisanslı ve kamu malı filmler", "Film / Dizi", "M3U", "https://biskyt.github.io/legalFreeIPTVplaylist/movies.m3u"),
        LiveTvReadySource("Legal Free IPTV • VOD", "Açık lisanslı film ve dizi listesi", "Film / Dizi", "M3U", "https://biskyt.github.io/legalFreeIPTVplaylist/vod.m3u"),
        LiveTvReadySource("PublicDomainM3U • Filmler", "Kamu malı ve yasal ücretsiz filmler", "Film / Dizi", "M3U", "https://raw.githubusercontent.com/OnlineM3U/publicdomainm3u/main/movies.m3u"),
        LiveTvReadySource("PublicDomainM3U • Diziler", "Kamu malı ve yasal ücretsiz TV dizileri", "Film / Dizi", "M3U", "https://raw.githubusercontent.com/OnlineM3U/publicdomainm3u/main/series.m3u"),
        LiveTvReadySource("IPTV Nexus • Filmler", "Kamu malı ve Creative Commons filmler", "Film / Dizi", "M3U", "https://dearbulut.github.io/iptv/playlists/vod/movies.m3u"),
        LiveTvReadySource("IPTV Nexus • Diziler", "Kamu malı ve Creative Commons diziler", "Film / Dizi", "M3U", "https://dearbulut.github.io/iptv/playlists/vod/series.m3u"),
        LiveTvReadySource("IPTV Nexus • Stremio", "Canlı TV, film ve dizi kataloğu; doğrudan HTTP yayınları", "Film / Dizi", "Stremio", address = "https://dearbulut.github.io/iptv/stremio/manifest.json", sourceType = "stremio"),
        LiveTvReadySource("Nexonic • Filmler", "Kamu malı ve açık lisanslı VOD filmleri", "Film / Dizi", "M3U", "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/movies.m3u"),
        LiveTvReadySource("Nexonic • Diziler", "Kamu malı ve açık lisanslı VOD dizileri", "Film / Dizi", "M3U", "https://nexonic-technologies.github.io/nexonic-iptv/playlists/vod/series.m3u"),
        LiveTvReadySource("Archive Watch • Kütüphane", "Internet Archive üzerindeki kamu malı filmler ve kanallar", "Film / Dizi", "M3U", "https://archivewatch.org/feeds/archivewatch.m3u"),
        LiveTvReadySource("CloudStream • Resmî depo", "CloudStream eklenti deposu • kendi uygulama protokolü", "Uygulama depoları", "Repo", externalUrl = "cloudstreamrepo://raw.githubusercontent.com/recloudstream/extensions/master/repo.json"),
        LiveTvReadySource("Stremio • Resmî eklenti dizini", "Resmî eklenti listesi • manifest uyumlu eklentiler", "Uygulama depoları", "Web", externalUrl = "https://github.com/Stremio/stremio-official-addons"),
        LiveTvReadySource("Nuvio TV • Resmî depo", "Nuvio Android TV kaynak kodu ve kendi kaynak sistemi", "Uygulama depoları", "GitHub", externalUrl = "https://github.com/NuvioMedia/NuvioTV"),
        LiveTvReadySource("TiviMate • Kaynak uyumluluğu", "M3U / M3U8 ve Xtream bağlantıları kullanır; bu listeleri yukarıdan ekleyebilirsin", "Uygulama depoları", "M3U / Xtream", externalUrl = "https://tivimate.com/"),
        LiveTvReadySource("Kodi • IPTV uyumluluğu", "PVR IPTV Simple Client ile M3U ve XMLTV listeleri", "Uygulama depoları", "M3U / XMLTV", externalUrl = "https://kodi.tv/"),
        LiveTvReadySource("OTT Navigator • Kaynak uyumluluğu", "M3U ve Xtream bağlantıları", "Uygulama depoları", "M3U / Xtream", externalUrl = "https://ottnavigator.com/"),
        LiveTvReadySource("Televizo • Kaynak uyumluluğu", "M3U ve Xtream bağlantıları", "Uygulama depoları", "M3U / Xtream", externalUrl = "https://televizo.net/"),
        LiveTvReadySource("Netflix", "Abonelik servisi • M3U veya herkese açık kaynak deposu sunmaz", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.netflix.com/"),
        LiveTvReadySource("Prime Video", "Abonelik servisi • kendi uygulaması ve hesabı üzerinden çalışır", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.primevideo.com/"),
        LiveTvReadySource("Disney+", "Abonelik servisi • kendi uygulaması ve hesabı üzerinden çalışır", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.disneyplus.com/"),
        LiveTvReadySource("Hulu", "Abonelik servisi • bölge ve hesap erişimine bağlıdır", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.hulu.com/"),
        LiveTvReadySource("Exxen", "Abonelik servisi • kendi uygulaması ve hesabı üzerinden çalışır", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.exxen.com/"),
        LiveTvReadySource("YouTube", "Video ve kanal uygulaması • resmî hizmet sayfası", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.youtube.com/"),
        LiveTvReadySource("Max", "Abonelik servisi • kendi uygulaması ve hesabı üzerinden çalışır", "Uygulama depoları", "Resmî servis", externalUrl = "https://www.max.com/"),
        LiveTvReadySource("Apple TV+", "Abonelik servisi • kendi uygulaması ve hesabı üzerinden çalışır", "Uygulama depoları", "Resmî servis", externalUrl = "https://tv.apple.com/")
    )
}
