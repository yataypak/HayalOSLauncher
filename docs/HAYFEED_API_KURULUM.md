# HayFeed — Kullanıcıya ait isteğe bağlı API bağlantıları

## Yeni karar

HayFeed merkezi API sunucusu, ortak geliştirici anahtarı veya HayalOS sahibinin Cloudflare/Google Cloud hesabına bağlı değildir. Kullanıcı açık RSS/Atom, resmi site ve izinli Android bildirimleriyle API kaydı olmadan başlayabilir. Gelişmiş hesap bağlantısı isteyen kullanıcı, desteklenen sağlayıcıda kendi uygulama kaydını ve kotasını kullanır. Bu tercih platform koşullarını veya uygulama geliştiricisinin genel hukuki yükümlülüklerini ortadan kaldırmaz.

## YouTube (kullanıcıya ait uygulama kaydı)

1. Telefon veya bilgisayarda https://console.cloud.google.com/ adresini aç.
2. Kendi Google Cloud projenizi oluşturun; YouTube Data API v3 hizmetini etkinleştirin.
3. Google Auth Platform'da Branding, Audience, Data Access bölümlerini ayarlayın. Test kullanıcısı olarak kendi Google hesabınızı ekleyin.
4. Clients > Create client > TVs and Limited Input devices türünde OAuth istemcisi oluşturun.
5. HayFeed > Hesaplar > Cihaz eşleştirme > YouTube ekranında kendi Client ID ve Client Secret değerlerinizi girin. Google hesap parolanızı burada girmeyin.
6. Resmi cihaz kodu al; telefonda Google'ın gösterdiği doğrulama adresinde kodu gir ve abonelik okuma iznini onayla.
7. İstediğin abonelikleri seç, RSS kaynaklarına ekle.

OAuth istemci sırrı ve erişim tokenı oturum belleğinde kalır; HayFeed bunları dosyaya, GitHub'a veya merkezi sunucuya göndermez. İstekler doğrudan Google'a gider. İçe aktarılan seçili RSS kaynakları kalıcıdır. Şimdilik en fazla 500 abonelik alınır; yorum ve beğeni için yazma yetkisi yoktur. Yeniden aktarım için yeniden yetkilendirme gerekir. Yetkiyi Google hesabındaki üçüncü taraf bağlantıları bölümünden kaldırabilirsin.

Resmi doküman: https://developers.google.com/identity/protocols/oauth2/limited-input-device

## Diğer platformlar

- Forumlar/siteler: RSS/Atom veya resmi kaynak ekranı; API anahtarı gerekmez.
- WhatsApp ve Telegram: resmi web bağlı cihaz QR (uyumlu cihazlarda) veya kurulu Android uygulamasının izinli bildirimleri. Tam Telegram TDLib henüz yok; Telegram'ın kendi uygulama kimliği ve API koşulları ayrıca geçerlidir.
- Mastodon: kullanıcı kendi sunucusunu seçer; dinamik OAuth uygulama kaydı kodlandı. Token Android Keystore ile şifreli saklanır. Gerçek sunucu testi gerekir.
- Bluesky: açık profil okuma. Hesap yazma OAuth entegrasyonu henüz yok.
- Instagram, Facebook, X, TikTok: mevcut resmi web ve bildirim bağlantıları; yerel hesap API'leri henüz yok. Kullanıcıya ait kayıt olsa bile sağlayıcı izinleri ve incelemesi gerekebilir; desteklenmeyen kişisel akışlar veya sohbetler vaat edilmez.

Önceki cloudflare/hayfeed-auth örnek kodu arşiv niteliğinde depoda kalır, APK veya CI tarafından kullanılmaz; dağıtılması gerekmez. HAYFEED_AUTH_URL değişkeni artık kullanılmıyor. Gerçek OAuth, cihaz eşleştirme ve APK testleri tamamlanmadan çalışır olarak işaretlenmez.
