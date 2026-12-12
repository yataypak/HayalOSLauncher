package com.hayalos.launcher

/**
 * Kaynak merkezi için HayalOS içinde doğrudan çözümlenebilen kaynaklar.
 * Uygulama mağazası/depo bağlantıları burada tutulmaz: bu kartların tamamı
 * M3U, Xtream veya Stremio protokolüyle içerik yükler.
 */
internal data class LiveTvReadySource(
    val title: String,
    val description: String,
    val category: String,
    val protocol: String,
    val address: String,
    val sourceType: String = "m3u",
    val username: String = "",
    val password: String = ""
)

internal object LiveTvReadyCatalog {
    val items = listOf(
        LiveTvReadySource(
            "IPTV Nexus • Türkiye", "Türkiye kanalları • ülke listesi", "Canlı TV", "M3U",
            "https://dearbulut.github.io/iptv/playlists/country/tr.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Çalışan yayınlar", "Son sağlık kontrolünden geçen açık kanallar", "Canlı TV", "M3U",
            "https://dearbulut.github.io/iptv/playlists/online.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • En iyi yayınlar", "Kanal başına öncelikli çalışan yayın", "Canlı TV", "M3U",
            "https://dearbulut.github.io/iptv/playlists/best.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Tüm kanallar", "Dünya genelindeki açık kanal listesi", "Canlı TV", "M3U",
            "https://dearbulut.github.io/iptv/playlists/index.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Türkiye", "Türkiye kanalları • ülke listesi", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/countries/tr.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Dünya", "Dünya genelindeki açık yayınlar", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/index.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Spor", "Spor kategorisindeki açık TV kanalları", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/categories/sports.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Haber", "Haber kategorisindeki açık TV kanalları", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/categories/news.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Çocuk", "Çocuk ve animasyon yayınları", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/categories/kids.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Film kanalları", "Film yayınlayan açık TV kanalları", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/categories/movies.m3u"
        ),
        LiveTvReadySource(
            "IPTV-ORG • Dizi kanalları", "Dizi yayınlayan açık TV kanalları", "Canlı TV", "M3U",
            "https://iptv-org.github.io/iptv/categories/series.m3u"
        ),
        LiveTvReadySource(
            "Nexonic • Doğrulanmış kanallar", "Son 48 saatte kontrol edilmiş açık yayınlar", "Canlı TV", "M3U",
            "https://nexonic-technologies.github.io/nexonic-iptv/playlists/verified.m3u"
        ),
        LiveTvReadySource(
            "Legal Free IPTV • Canlı", "Yayıncıların ücretsiz ve kullanıma açık canlı yayınları", "Canlı TV", "M3U",
            "https://biskyt.github.io/legalFreeIPTVplaylist/live.m3u"
        ),
        LiveTvReadySource(
            "Legal Free IPTV • Film ve VOD", "Kamu malı veya açık lisanslı film yayınları", "Filmler", "M3U",
            "https://biskyt.github.io/legalFreeIPTVplaylist/movies.m3u"
        ),
        LiveTvReadySource(
            "Legal Free IPTV • Karma liste", "Canlı yayınlar ve açık lisanslı film kataloğu", "Tümü", "M3U",
            "https://biskyt.github.io/legalFreeIPTVplaylist/playlist.m3u"
        ),
        LiveTvReadySource(
            "PublicDomainM3U • Filmler", "Kamu malı ve yasal ücretsiz filmler", "Filmler", "M3U",
            "https://raw.githubusercontent.com/onlinem3u/publicdomainm3u/main/movies.m3u"
        ),
        LiveTvReadySource(
            "PublicDomainM3U • Diziler", "Kamu malı ve yasal ücretsiz TV içerikleri", "Diziler", "M3U",
            "https://raw.githubusercontent.com/onlinem3u/publicdomainm3u/main/series.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Filmler", "Kamu malı ve Creative Commons film kataloğu", "Filmler", "M3U",
            "https://dearbulut.github.io/iptv/playlists/vod/movies.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Diziler", "Açık lisanslı dizi ve bölüm listesi", "Diziler", "M3U",
            "https://dearbulut.github.io/iptv/playlists/vod/series.m3u"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Film ve dizi", "Ücretsiz VOD kataloğu • Xtream API", "Tümü", "Xtream",
            "https://iptv-nexus-xtream.bulutworks.workers.dev", "xtream", "country", "public"
        ),
        LiveTvReadySource(
            "IPTV Nexus • Stremio", "Canlı TV, film ve dizi kataloğu • Stremio manifest", "Tümü", "Stremio",
            "https://dearbulut.github.io/iptv/stremio/manifest.json", "stremio"
        )
    )
}
