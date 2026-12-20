# HayFeed açık kaynak altyapı araştırması — 19.12.2026

Hedef: tek yerel TV/telefon arayüzü, içerik türüne göre ayrı bağdaştırıcı; ortak API hesabı ve zorunlu sunucu yok.

| Alan | Proje | Kullanım / sınır |
|---|---|---|
| Haber, blog, makale | https://github.com/spacecowboy/Feeder ve https://gitlab.com/spacecowboy/Feeder | Okuyucu yaklaşımı; GitHub ana referans, GitLab eski depo olabilir. |
| Genel HTML | https://github.com/jhy/jsoup ve https://github.com/dankito/Readability4J | Jsoup mevcut bağımlılık; Readability4J aday, henüz eklenmedi. |
| RSS üretimi | https://github.com/DIYgod/RSSHub ve https://github.com/RSS-Bridge/rss-bridge | Mevcut isteğe bağlı sunucu bağlantıları; özel oturum aktarılmaz. |
| Akış sunucusu | https://github.com/FreshRSS/FreshRSS ve https://github.com/miniflux/v2 | Kullanıcı tarafından seçilen sunucular; FreshRSS açık çıktı mevcut, Miniflux hesap API'si aday. |
| Birleşik sosyal | https://github.com/flaresocialapp/Flare ve https://github.com/andstatus/andstatus | Mimari referans; Flare AGPL-3.0, kodu kopyalamadan lisans değerlendirmesi. |
| Mastodon | https://github.com/tuskyapp/Tusky | Resmi API örneği; HayFeed mevcut OAuth ve yanıt okuyucu. |
| Bluesky | https://github.com/bluesky-social/atproto | Açık profil ve konu okuma mevcut; resmi OAuth yazma entegrasyonu aday. |
| Forum | https://github.com/discourse/discourse ve https://docs.discourse.org/ | Açık konu JSON API'si aday; XenForo/Discourse/phpBB HTML okuyucu kodlandı. |
| Video | https://github.com/androidx/media ve https://github.com/TeamNewPipe/NewPipe | Mevcut Media3 ve resmi YouTube embed; NewPipe sadece aday/inceleme, GPL ve platform koşulları incelenmeli. |
| Video federasyonu | https://github.com/Chocobozzz/PeerTube | Açık REST API aday; sunucu seçimi gerekir. |
| Podcast | https://github.com/AntennaPod/AntennaPod | RSS enclosure ve mevcut Media3 yaklaşımı; AntennaPod GPL kodu eklenmedi. |
| Telegram | https://github.com/tdlib/td | Resmi TDLib; kullanıcı uygulama kaydı, ABI ve şifreli oturum entegrasyonu gerekiyor. |
| Matrix sohbet | https://github.com/matrix-org/matrix-rust-sdk ve https://github.com/element-hq/element-x-android | Resmi protokol istemcisi; E2EE/cihaz doğrulaması ve SDK entegrasyonu aday. |
| WhatsApp | https://faq.whatsapp.com/378279804439436/ | Resmi bağlı cihaz ve izinli Android bildirimleri; gayriresmi oturum istemcisi eklenmez. |
| Görsel | https://github.com/coil-kt/coil | Mevcut Coil ile yerel görsel gösterimi. |

Yeni yerel okuyucu: açık HTML içeriğini Jsoup ile ayıklar, forum postları ve yazarları, makaleler, görseller, açık video/ses ve YouTube bağlantıları, ileri/geri sayfa; açılmayan içerikte RSS özeti. Giriş ve dismiss-notice adreslerini akış bağlantısı olarak reddeder. Web etkileşimi ayrı ve isteğe bağlı. Kullanıcı hesabı gerektiren içeriğe yetkisiz erişim yapılmaz. HTML şablonları, JS ile oluşturulan içerikler, DRM ve özel oturumlar tüm sitelerde aynı şekilde çalışmaz. Üçüncü taraf projelerin kaynak kodları topluca APK'ya kopyalanmadı. Gerçek SineTech ve diğer kaynakların cihaz testi, son derleme ve lisans/izin değerlendirmesi açık.
