# HayCast Açık Kaynak Entegrasyon ve Tamamlama Planı

Bu belge, HayCast'in Launcher ile tek sistem olarak tamamlanması için incelenen açık kaynak altyapıları, lisans kararlarını, Android izin sınırlarını ve entegrasyon sırasını kaydeder. Bu çalışma PR #22'nin feature dalındadır; `main` dalına uygulanmaz ve Cloudflare Worker dağıtımı yapmaz.

## Tasarım ilkeleri

- Mevcut HayalOS / HayCast görünümü korunur; yeni yetenekler mevcut panellerin içine eklenir.
- Her özellik gerçek bir Android/Worker işlemiyle desteklenir. Arayüzde çalışmayan sahte kontroller bırakılmaz.
- Kullanıcı onayı gereken Android izinleri açıkça istenir; izin atlatma, gizli ekran yakalama veya DRM korumasını aşma yapılmaz.
- Telefon ve TV kimliği, eşleştirme, izin kapsamı, iptal ve aktarım oturumları birbirinden ayrılır.
- Her entegrasyonun lisansı, sürüm gereksinimi, bakım durumu, ABI ve boyut etkisi kaydedilir.
- Özellikler birer birer eklenir; her adım Android derlemesi, JVM/Worker testleri ve mümkün olduğunda gerçek cihaz testiyle doğrulanır.

## Açık kaynak incelemesi

### 1. ScreenStream Capture Engine

- Kaynak: https://github.com/dkrivoruchko/ScreenStream
- Lisans: MIT (telif ve lisans bildirimi korunarak kullanılabilir).
- Modül: `screen-capture-engine`; Android API 24+.
- Yetenek: MediaProjection girdisinden JPEG kare üretimi; GPU tabanlı kırpma/döndürme/ölçekleme; FPS sınırlama; durum, istatistik ve hata raporlama.
- Sınır: Ses yakalama, video kodlama ve ağ taşıması SDK'nın kapsamı dışında. MediaProjection iznini ve foreground service yaşam döngüsünü ana uygulama yönetir. FLAG_SECURE içerik Android tarafından gizlenebilir.
- HayCast kararı: Mevcut tek-kare yakalama ve önizleme hattını iyileştirmek için güçlü aday. Native C++/CMake/NDK ve ABI maliyeti nedeniyle doğrudan eklenmeyecek; önce proje minSdk 26, NDK/AGP ve mevcut capture servisinin uyumluluğu CI'da doğrulanacak.

### 2. WebRTC P2P Live Android

- Kaynak: https://github.com/iharee/webrtc-p2p-live-android
- Lisans: MIT.
- Yetenek: MediaProjection + ScreenCapturerAndroid, WebRTC video/ses track'leri, SDP/ICE sinyalleşmesi, dinamik STUN/TURN, bitrate kalite ayarı, istatistik ve foreground service.
- Gereksinim/sınır: Örnek Android API 26+ ister ve ayrı bir Node.js/WebSocket sinyalleşme sunucusuyla birlikte çalışır. README JDK 21 ile derlemeyi tarif eder; mevcut HayalOS uygulaması JDK 17 hedefliyor. Örneğin kendi sunucusu doğrudan Cloudflare Worker protokolüyle uyumlu değildir.
- HayCast kararı: Kod kopyalanmayacak; servis yaşam döngüsü, WebRTC track/quality/stats modeli ve izin akışı referans alınacak. Önce Cloudflare Durable Object'e kimlik doğrulamalı, izin kapsamlı SDP/ICE relay eklenecek; ardından Android tarafında WebRTC bağımlılığı ve TV alıcı/telefon görüntüleyici uçları ayrı test edilecek. TURN kimlik bilgileri kısa ömürlü olmalı; SDP/ICE mesajları eşleştirilmiş oturum dışına taşmamalı.

### 3. Android TV Remote protocol v2 örneği

- Örnek: https://github.com/theharisshah/androidremote
- Yetenek: mDNS keşfi, altı haneli kodla TLS eşleştirme, protobuf/varint çerçeveleme, D-pad, medya, ses, touchpad, klavye ve yeniden bağlanma.
- Lisans kararı: İncelenen depoda açık bir LICENSE dosyası bulunamadı. Bu nedenle kaynak kodu HayCast'e kopyalanmayacak. Protokol davranışı ve Android TV Remote Service uyumluluğu teknik referans olarak kalacak; yeniden kullanım için ayrıca lisans teyidi gerekir.
- HayCast kararı: HayCast'in mevcut eşleştirme/relay kimlik sisteminin alternatifi olarak zorunlu tutulmayacak. Android TV Remote Service bulunan cihazlarda isteğe bağlı yerel kumanda adaptörü olarak değerlendirilecek. Üretici ve Android sürümü desteği cihaz üzerinde doğrulanmalı.

### 4. Android TV Remote v2 Python istemci referansı

- Kaynak: https://github.com/tronikos/androidtvremote2
- HayCast kararı: Protokol davranışı ve test vektörleri için incelenebilir. Kotlin uygulamasına kod taşınmadan önce lisans ve bağımlılıkların ayrı denetimi gerekir.

## HayCast entegrasyon kapsamı ve kabul ölçütleri

| Alan | Yapılacak çalışma | Kabul ölçütü |
|---|---|---|
| Güvenli eşleştirme | QR/PIN, cihaz adı, token, kapsam ve iptal | Onaysız cihaz hiçbir komut/medya verisi alamaz |
| Yerel keşif | mDNS/NSD ve manuel IP; BLE yalnızca keşif/kurulum kolaylığı | Ağ değişiminde cihaz yeniden bulunabilir |
| Bağlantı | Yerel TLS/relay, heartbeat, timeout, backoff, yeniden bağlanma | Kısa kesintide oturum kontrollü toparlanır |
| Tam kumanda | D-pad, geri/ana ekran, ses, medya, touchpad, klavye | Yetki kapsamına göre gerçek TV yanıtı |
| Uygulama kontrolü | Yüklü uygulama, ön plan bilgisi, kısayol ve izinli sistem ekranları | Android'in vermediği force-stop yetkisi vaat edilmez |
| Canlı ekran | MediaProjection → WebRTC; uyarlanabilir çözünürlük/FPS/bitrate | Telefon ekranında düşük gecikmeli canlı görüntü; bağlantı ve kalite ölçümleri |
| Çift yönlü ses | İzinli mikrofon ve uygun playback capture | Kaynak uygulama/Android kısıtları açıkça raporlanır |
| Dosya aktarımı | İki yönlü aktarım, devam ettirme, iptal, checksum, kota | Kesinti sonrası doğrulanmış byte offset'ten devam |
| Ekran kaydı | Mevcut MP4 kayıt, isteğe bağlı ses, kayıt durumu | Kayıt dosyası oynatılabilir; ses ayrıysa açıkça belirtilir |
| Player köprüsü | HayTv Player komutları ve izinli URL handoff | Desteklenen kaynak TV'de doğru moda açılır |
| Ayarlar | İzinler, bağlantı, kalite, ses, depolama, günlükler | Her ayarın etkisi ve durumu ekranda görünür |
| Güvenlik | Token hash, scope kontrolü, kısa ömürlü ICE, veri sınırları | Yetkisiz istek 401/403; hassas bilgi loglanmaz |

## Android izin ve platform sınırları

- **MediaProjection:** Her kayıt/canlı yayın oturumu için Android'in sistem onayı gerekir. Android 14+ üzerinde her oturumda yeni kullanıcı onayı ve doğru foreground service tipi gerekir.
- **Mikrofon:** RECORD_AUDIO çalışma zamanı izni gerekir. Mikrofon erişimi kullanıcı tarafından kapatılabilir.
- **Sistem sesi:** Android Audio Playback Capture yalnızca uygun Android sürümlerinde, kullanıcı onayı ve kaynak uygulamanın capture policy izniyle çalışır. DRM/secure içerik sessiz veya siyah olabilir.
- **Bildirim:** Android 13+ bildirim izni ve foreground service bildirimi doğru yönetilmelidir.
- **Bluetooth:** Android 12+ BLUETOOTH_SCAN/CONNECT/ADVERTISE izinleri ve sürüme göre yakındaki cihaz izinleri gerekir. BLE tek başına uzaktan ağ taşıması değildir.
- **Yerel ağ:** Android'in hedef API ve sürümüne göre yerel ağ izinleri/konum gereksinimleri değişebilir; yalnızca gereken izin istenir.
- **Uygulama yönetimi:** Normal uygulama başka uygulamaları keyfi biçimde sonlandıramaz. KILL_BACKGROUND_PROCESSES yalnızca sınırlı etkiye sahiptir; gerçek force-stop sistem/ADB/root ayrıcalığı gerektirebilir.
- **Erişilebilirlik:** Kullanıcı tarafından Ayarlar'dan açıkça etkinleştirilir; yalnızca görünür kullanıcı etkileşimlerini desteklemek için kullanılır, gizli kontrol veya izin atlatma için değil.
- **Dosyalar:** SAF/MediaStore ve uygulama kapsamlı depolama tercih edilir; tüm cihaz dosyalarına sınırsız erişim varsayılmaz.
- **DRM/FLAG_SECURE:** Korunan video karelerini yakalama, çözme veya korumayı atlatma hedeflenmez.

## Uygulama sırası

1. Mevcut HayCast API, Android servisleri, izinler ve testler için regresyon envanteri.
2. Worker tarafında canlı yayın için ayrı ve yetki kapsamlı WebSocket sinyalleşme kanalı; SDP/ICE mesaj doğrulama, oda/rol eşleştirme, boyut ve hız sınırları, bağlantı temizliği.
3. Android TV tarafında MediaProjection oturumunun tek sahipli yaşam döngüsü; WebRTC video track, bitrate kontrolü ve hata/istatistik akışı.
4. Telefon PWA tarafında WebRTC görüntü alıcısı; signaling token, ICE/TURN ve yeniden bağlanma.
5. Yerel ağ keşfi ve Android TV Remote v2 uyumlu opsiyonel adaptör; lisans teyidi olmayan kod kullanılmaz.
6. Dosya aktarımının checksum, iki yönlü transfer ve cihaz depolama hedefleriyle tamamlanması.
7. Uygulama kontrolü, bildirim, touchpad/klavye ve Player köprüsünün cihaz yeteneklerine göre genişletilmesi.
8. Merkezi HayCast izin/ayar/diagnostic paneli ve otomatik testler.
9. Android TV, telefon ve farklı Android sürümlerinde gerçek cihaz doğrulaması.

## Şu anki doğrulanmış durum

- Mevcut HayCast relay yalnızca TV rolündeki WebSocket bağlantısını kabul ediyor; telefon komutları HTTP üzerinden TV'ye RPC olarak aktarılıyor. WebRTC SDP/ICE telefon-TV sinyalleşme kanalı henüz mevcut değil.
- Mevcut ekran önizlemesi `/screen` endpoint'inden periyodik görüntü alıyor; gerçek zamanlı WebRTC ekran yansıtma değildir.
- Mevcut Android capture servisi MediaProjection tabanlı kayıt yapıyor; playback audio ayrı WAV dosyası olarak üretilebiliyor, MP4 içine mux edilmiş değil.
- Mevcut dosya aktarımı uygulama kapsamlı depolama kullanıyor; tüm cihaz dosya sistemine erişim sağlamıyor.
- Mevcut uygulama listesi gerçek Android süreç yöneticisi değildir; Android platform sınırları korunur.

Bu plan, özelliklerin tamamlandığını iddia etmez. Her satır ancak kod, test ve cihaz doğrulaması tamamlandığında tamamlandı olarak işaretlenir.
