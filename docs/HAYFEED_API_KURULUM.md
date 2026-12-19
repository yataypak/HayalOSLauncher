# HayFeed — geliştirici API kurulumu ve kullanıcı hesap bağlantısı

## Görev ayrımı
Geliştirici her platform için gerekiyorsa bir kez uygulama kaydı yapar. Kullanıcı kendi hesabını resmi yetkilendirme ekranında bağlar; API anahtarı veya geliştirici sırrı girmez. Ücretsiz RSS/Atom, açık Bluesky profilleri, Mastodon profil RSS, Android bildirimleri ve resmi kaynak görünümleri ayrı çalışır. Tam kişisel hesap desteği hiçbir sağlayıcı için otomatik varsayılmaz.

## 1. YouTube — mevcut kodun etkinleştirilmesi
1. https://console.cloud.google.com/ adresinde HayalOS projesini oluştur/seç.
2. APIs & Services > Library > YouTube Data API v3 > Enable.
3. Google Auth Platform > Branding, Audience ve Data Access. Uygulama adı, destek e-postası, gerçek gizlilik politikası, gerektiğinde ana sayfa ve alan adı doğrulamasını tamamla. Test aşamasında kendi Google hesabını test kullanıcısı ekle.
4. Clients > Create client > TVs and Limited Input devices. İstemci kimliği ve istemci sırrını güvenli bir yerde tut. Yetki kapsamı: https://www.googleapis.com/auth/youtube.readonly. Üretim için gerekli Google doğrulama/yayın adımlarını tamamla.
5. Depoyu kendi bilgisayarında veya GitHub Codespaces terminalinde aç. Ayrı Worker dizinine geç:
   `cd cloudflare/hayfeed-auth`
6. Cloudflare hesabınla `npx wrangler login`, sonra `npx wrangler deploy`. Çıktıdaki gerçek HTTPS Worker adresini not et. İlk dağıtımda sırlar eksikse endpoint kapalıdır.
7. Sırları terminalin güvenli istemine gir (değerleri komut satırında, GitHub'a veya sohbete yazma):
   - `npx wrangler secret put GOOGLE_TV_CLIENT_ID`
   - `npx wrangler secret put GOOGLE_TV_CLIENT_SECRET`
   - `npx wrangler secret put HAYFEED_TICKET_SECRET` — parola yöneticisiyle en az 32 karakter rastgele bir değer üret.
8. Worker adresine /health ekle. {"configured":true} yalnızca yapılandırma kontrolüdür; gerçek OAuth testi yerine geçmez.
9. https://github.com/yataypak/HayalOSLauncher/settings/variables/actions > New repository variable. Ad: HAYFEED_AUTH_URL; değer: Worker HTTPS kök adresi (sonunda /health yok). Bu URL gizli değildir. API sırları GitHub değişkenlerine veya APK'ya konulmaz.
10. GitHub Actions > HayalOS > Run workflow > main. Derleme ve imzalı APK yayınını kontrol et.
11. TV'de HayFeed > Hesaplar > Cihaz eşleştirme > YouTube > Resmi cihaz kodu al. Telefonla resmi Google adresine git, kodu gir, hesabını seç ve izin ver. Abonelik listesinde istediğin kanalları seçip ekle. Hesaplar arasında kişisel veriler paylaşılmaz.
12. Kullanıcı erişim iznini https://myaccount.google.com/connections üzerinden kaldırabilir. İçe aktarılmış RSS kaynaklarını HayFeed Kaynaklarım'dan ayrıca siler.

Worker sadece cihaz kodu üretir ve onaylanan hesabın abonelik listesini döndürür (en fazla 500 kanal). Tokenlar Worker'da kalıcı tutulmaz, APK'ya gönderilmez. İstemci sırrı sunucuda kalır. Rate-limit bağları yaklaşık koruma sağlar; yayın öncesi kota, maliyet, WAF/abuse kontrolü ve Google API politikaları incelenmelidir. Kod henüz canlıya dağıtılmadı ve gerçek hesapla doğrulanmadı. YouTube yazma/yorum/beğeni kapsamı bu sürümde yoktur.

Resmi belgeler: https://developers.google.com/identity/protocols/oauth2/limited-input-device ve https://developers.google.com/youtube/data/guides/authentication

## 2. Telegram
Mevcut seçenek: Telegram kuruluysa bildirim izni, veya resmi web QR (WebView desteklenirse). Tam istemci için https://my.telegram.org > API development tools > uygulama oluştur; api_id ve api_hash al. Bunları açık depoya yazma. TDLib Android yerel kütüphaneleri, ABI paketleme, oturum veritabanı şifreleme, Telegram yetkilendirme durumları ve gerçek cihaz testleri henüz tamamlanmadı. Kayıt tek başına bunları etkinleştirmez.
https://core.telegram.org/api/obtaining_api_id/ — https://core.telegram.org/tdlib/getting-started

## 3. WhatsApp
Kişisel hesap için geliştirici Cloud API kaydı gerekmez. Kullanıcı resmi WhatsApp Web/bağlı cihaz QR ekranında kendi telefonuyla yetki verir; cihaz/WebView desteklemiyorsa resmi istemci ve bildirim bağlantısı kullanılır. WhatsApp Business Cloud API kişisel sohbet arşivi için kullanılmaz.

## 4. Mastodon ve Bluesky
Mastodon dinamik uygulama kaydı ve OAuth kod akışı mevcut; sunucu uyumluluğu testi gerekir. Kullanıcı sunucusunu ve kodu girer, geliştiricinin merkezi API anahtarı gerekmez.
Bluesky açık profiller mevcut. Tam hesap için https://atproto.com/guides/sdk-auth ve https://bsky.network/docs/oauth-client/ üzerinden HTTPS OAuth client metadata, callback, PKCE/DPoP ve uygun SDK gerekir. Uygulama parolası istemek yerine OAuth kullan. Yazma entegrasyonu henüz yok.

## 5. Meta, TikTok ve X
- Meta: https://developers.facebook.com/ > My Apps > Create App > uygun ürün/izinler; gerçek gizlilik politikası ve App Review. Instagram yönetim API'leri profesyonel hesaplara yönelik; genel kişisel ana akışın tamamını vermez. Facebook sayfa/mesaj kapsamları da sınırlıdır.
- TikTok: https://developers.tiktok.com/ > Manage apps > kayıt > Login Kit + Display API ve ilgili kapsamlar > inceleme. Display API genel For You akışını veya her videoya yorum yazma yetkisini vermez.
- X: https://developer.x.com/ > geliştirici proje/uygulama > uygun API erişimi, OAuth 2.0 izinleri ve callback. Ücret/kota koşullarını önce kontrol et. 
Bu sağlayıcılarda yerel hesap API kodu henüz tamamlanmadı; resmi web veya izinli Android bildirimleri mevcut. Sırları backend'de tut, her hesabın yetkisini ayrı al. Platformların sunmadığı erişimleri vaat etme.

## Yayın kontrolü
- [ ] Regresyon, Kotlin, imzalı APK derleme ve kurulum
- [ ] Worker canlı dağıtım, gerçek Google OAuth ve abonelik testi
- [ ] QR girişleri gerçek TV/Mi Box/telefon testleri
- [ ] İzin iptali, bağlantı kaldırma, hata/kota durumları
- [ ] Telegram TDLib, Bluesky OAuth, Meta/TikTok/X ayrı geliştirme ve inceleme
