# HayCast — yeniden yapılandırma ön araştırması
19.12.2026

## Ön koşul
Önce HayFeed salt okunur içerik merkezi tamamlanır. 50532676877 başarılı, 50532809132 son kaynak değişiklikleri için kontrol edilecek. HayCast çalışan kaynakları bu hazırlık aşamasında değiştirilmez. Gerçek cihaz doğrulaması ayrı gereklidir.

## Mevcut durum
PhoneEditCenter.kt: QR ile yerel bağlantı, isteğe bağlı HTTPS röle, BLE köprüsü, eşleştirme onayı ve cihaz başına kapsamlar, MediaProjection tabanlı kayıt, Android belge seçici ve HayPlayer aktarımı. Bunların ekranda bulunması gerçek ağ/cihaz uyumluluğunun kanıtı değildir. HayTvPhoneRemote, HayCastRelayClient, HayCastBleBridge, HayCastCaptureService ve telefon PWA/Worker sözleşmesi sonraki aşamada tek tek denetlenecek. ROADMAP_MASTER.md fiziksel cihaz, dosya, ekran paylaşımı, kumanda doğrulaması açık.

## Kaynak karşılaştırması (ön araştırma, entegrasyon yapılmadı)
| Proje | Kaynak | Karar |
|---|---|---|
| KDE Connect Android | https://invent.kde.org/network/kdeconnect-android/ ; https://github.com/KDE/kdeconnect-android | Cihaz keşfi, güvenli eşleştirme, kapsamlı uzaktan kumanda mimarisi. Protokol ve lisans incelenecek; GitLab doğrudan açılmadı, resmi GitHub aynası doğrulandı. |
| LocalSend | https://github.com/localsend/localsend ; https://github.com/localsend/protocol | Yerel dosya/metin aktarımı, HTTPS, keşif. Protokol dokümanına göre bağımsız Kotlin adaptörü aday. Multicast duyurusu güvenilir kimlik sayılmaz; karşılıklı kimlik doğrulaması şart. Güvenlik duyurusu: https://github.com/localsend/localsend/security/advisories/GHSA-424h-5f6m-x63f |
| PairDrop | https://github.com/schlagmichdoch/PairDrop | PWA dosya paylaşımı ve WebRTC mimarisi. GPL-3.0; uzak bağlantıda sinyalleşme/TURN gereksinimi ve lisans değerlendirilecek. |
| ScreenStream | https://github.com/dkrivoruchko/ScreenStream | Kullanıcı onaylı MediaProjection, WebRTC/MJPEG/RTSP. Düşük kaynak tüketimi ve lisans incelemesi; ekran paylaşımı kendi ayrı modülünde. |
| GStreamer | https://gitlab.freedesktop.org/gstreamer/gstreamer ; https://gstreamer.freedesktop.org/ | LGPL çekirdek ve Android SDK; gelişmiş akış için aday. APK boyutu, ABI, eklenti lisansları ve bakım maliyeti nedeniyle varsayılan değil. |
| LeanCast | https://github.com/addozhang/leancast | Android TV DLNA alıcı ve Media3 mimarisi. Lisans ve Android 8 uyumluluğu ayrıca incelenecek. |
| AndroidX Media3 | https://github.com/androidx/media ; https://developer.android.com/media/media3/cast | Mevcut HayPlayer ile medya oynatma. Cast gönderici ile alıcı ayrı rollerdir; Google Cast uyumluluğu cihaz/SDK gerektirir. |
| scrcpy | https://github.com/Genymobile/scrcpy | Performans referansı; ADB gerektirir. Normal HayCast için ADB veya root zorunlu olmayacak. |

## Önerilen modüler düzen
1. Cihazlar: yerel ağ keşfi, QR/PIN doğrulaması, güvenilir cihazlar, yetki bazlı erişim, bağlantı kesme ve iptal.
2. Kumanda: D-pad, OK, geri, Home, ses, metin girişi, HayPlayer kontrolleri. HayalOS dışındaki komutlar yalnızca sistemin izin verdiği yöntemlerle ve açık kullanıcı izniyle.
3. Dosyalar: SAF/USB seçimi, dosya listesi, çift yönlü aktarım, açık kabul, ilerleme, iptal, boyut sınırı ve bütünlük doğrulaması. Dosya yolları ve MIME türü denetimi.
4. Medya: desteklenen ağ adresi ve dosya aktarımı, HayPlayer, DLNA alıcı/gönderici ayrımı, desteklenen cihazlarda resmi Cast.
5. Ekran: ayrı ekran paylaşım/izleme/kayıt oturumları, görünür sistem bildirimi, her oturumda açık izin, kapatma düğmesi. Android 14+ MediaProjection kuralları: https://developer.android.com/media/grow/media-projection
6. Telefon/PWA: telefon klavyesi, dokunmatik kumanda, tarayıcı eşleştirmesi, bağlantı durumu ve yeniden bağlanma. Yerel kullanım için dış sunucu zorunlu olmayacak. İnternet üzerinden bağlantı ayrı ve isteğe bağlı; güvenilir kimlik doğrulaması ve şifreli taşıma gerekir.
7. Arayüz: TV öncelikli tam ekran, aktif HayalOS temasına uyum, Android telefon/tablet ve kumanda erişimi. Mevcut davranışların korunması, ölçülebilir testler.

## Kabul testleri
Android 8+, Xiaomi telefon Android 13, Android TV/Google TV, Mi Box/Mi Stick, Fire TV Stick ve uygun PWA tarayıcıları. Farklı ağ, çevrimdışı LAN, eşleştirme reddi, yetki kaldırma, bağlantı kopması, aktarım iptali, bozuk dosya, uzun dosya adı, yetersiz alan, ekran paylaşımı izin reddi, ekran dönüşü, arka plan/durdurma, uyku sonrası yeniden bağlanma, yetkisiz cihaz ve yeniden oynatma saldırılarına karşı test. APK boyutu ve ARM ABI, gecikme, CPU/RAM, derleme ve imza doğrulaması. Hiçbir aday bağımlılık lisans, güvenlik ve cihaz testi olmadan eklenmez. Tüm cihazlarda kusursuz çalışma önceden garanti edilmez.
