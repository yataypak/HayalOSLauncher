# HayCast PWA (ilk istemci katmanı)

Bu klasör, HayCast için telefon/tablet/masaüstü uyumlu web istemcisinin başlangıç uygulamasıdır.

## Şu an çalışan istemci akışları

- Mevcut HayTvPhoneRemote HTTP API'sine kumanda komutları: `/command`
- Dokunma ve kaydırma: `/tap`, `/swipe`
- TV metin alanına metin gönderme: `/text`
- Ekran görüntüsü isteme: `/screen`
- Oynatıcı durumu: `/status`
- Yetki/eşleştirme durumunu okuma: `/pairing-status`
- İstemci önizlemesinden düşük kare hızlı WebM kaydı (gerçek TV kaydı değildir).

## Önemli entegrasyon sınırları

Bu statik istemci tek başına yeni bir bağlantı protokolü oluşturmaz. Mevcut TV sunucusunun aynı origin'i üzerinden sunulması ve ilk tarayıcı oturumunun TV'nin eşleştirme akışından kurulması gerekir. Başka bir alan adından doğrudan LAN HTTP API çağrısı CORS, karma içerik ve oturum-cookie sınırlarına takılabilir.

PWA service worker ve kurulum deneyimi güvenli bağlam (HTTPS veya localhost) gerektirir. TV'nin mevcut HTTP sunucusu bu koşulu sağlamaz. Üretim dağıtımında TLS sonlandıran güvenli bir sunucu/ters proxy veya kimliği doğrulanmış relay gerekir. Yerel TV portunu internete doğrudan açmayın.

## Henüz Android/TV tarafında eklenmesi gerekenler

- Bluetooth LE GATT sunucusu ve Bluetooth Classic HID/komut köprüsü; web arayüzündeki bağlantı kartı bunları varmış gibi göstermez.
- İnternet relay: cihaz kaydı, kısa ömürlü oturum, uçtan uca kimlik doğrulama, erişim iptali, rate limit ve TLS.
- Gerçek ekran kaydı için Android MediaProjection izin akışı, foreground service, görünür kayıt bildirimi ve kayıt dosyası yönetimi.
- Mikrofon ve Android 10+ desteklenen dahili ses yakalama izinleri; DRM/secure window kısıtlarına uyum.
- Uygulama başlatma/kapatma ve uygulama kataloğu için TV tarafı izinli API'ler.
- PWA'nın Android TV sunucusuna aynı-origin güvenli şekilde paketlenmesi ve cihazlarda test edilmesi.

## Yerel geliştirme

Bu klasörü HTTPS statik barındırmada yayınlayabilirsiniz. Ancak mevcut TV HTTP API'siyle tam eşleştirme için istemcinin TV sunucusundan aynı origin'de sunulması gerekir. Sadece statik dosyaları farklı bir HTTPS alan adına koymak tek başına bağlantıyı tamamlamaz.


## GitHub üzerinden ayrı PWA indirme

[**HayCast PWA ZIP dosyasını indir**](https://github.com/yataypak/HayalOSLauncher/releases/download/latest-pwa/HayCast-PWA-latest.zip)

ZIP paketi PWA'nın HTML, manifest, service worker, simge ve kurulum notlarını içerir. Bu paket Android APK değildir. PWA olarak kurulabilmesi için HTTPS üzerinden yayınlanması gerekir; ayrıca TV API'siyle eşleştirme için HayCast'in güvenli aynı-origin/relay yapılandırması gerekir. Kaynak kodunu doğrudan GitHub'dan incelemek için [haycast-pwa klasörünü aç](https://github.com/yataypak/HayalOSLauncher/tree/main/haycast-pwa).
