# HayalOS — Özellikler ve Modül Rehberi

> Android TV · Google TV · TV Box · Android telefon ve tablet  
> Depo: `yataypak/HayalOSLauncher` · Geliştirme dalı: `4.2.0`  
> Paket: `com.hayalos.launcher`

Bu belge HayalOS'un ürün kapsamını, modüllerini, ayarlarını, kullanım senaryolarını ve Android/üretici kaynaklı sınırlarını tek yerde açıklar. Yalnızca bu depodaki uygulama davranışları ve belgelenmiş entegrasyonlar anlatılır. Bir özellik cihaz izni, üretici API'si veya harici veri sağlayıcısı gerektiriyorsa bu durum ayrıca belirtilir.

## Gerçek uygulama görüntüleri

Aşağıdaki ekran görüntüleri uygulamanın gerçek kullanımından alınmıştır; tasarım maketi değildir.

### IPTV / Canlı TV
![HayalOS IPTV ve Canlı TV](screenshots/iptv-canli-tv.webp)

Kaynak listeleri, kanal/kategori görünümü ve canlı yayın arayüzü.

### Güncelleme Merkezi
![HayalOS Güncelleme Merkezi](screenshots/guncelleme-merkezi.webp)

Sürüm kontrolü, yayın notları ve güncelleme alanı.

> Görsel galerisi mevcut gerçek ekran görüntüleriyle sınırlıdır. Belgede ekran görüntüsü bulunmayan modüller için sahte arayüz görseli kullanılmamıştır.

### Android TV ana ekranı

![HayalOS gerçek Android TV ana ekranı](screenshots/tv-emulator/05-ana-ekran.webp)

### Kontrol Merkezi ve ayarlar

![HayalOS Kontrol Merkezi](screenshots/tv-emulator/02-kontrol-merkezi.webp)

![HayalOS Ayarlar kategorileri](screenshots/tv-emulator/03-ayarlar-genel.webp)

![HayalOS Görünüm ayarları](screenshots/tv-emulator/04-gorunum.webp)

### Uygulama Merkezi ve favoriler

![HayalOS Uygulama Merkezi](screenshots/tv-emulator/35-uygulama-merkezi.webp)

![HayalOS Favoriler](screenshots/tv-emulator/36-favoriler.webp)

*Görseller gerçek APK'dan alınmıştır. Emülatörde kurulu uygulama ve favori sayısı sınırlı olduğu için bazı listeler boş/seyrek görünür.*

## 1. Ürün özeti

HayalOS, Android cihazın varsayılan ana ekranı olarak çalışabilen, televizyon kumandası ve büyük ekran kullanımına odaklı bir launcher'dır. Uygulama merkezi, kişiselleştirilebilir ana ekran, widget sistemi, medya/akış alanları, profil ve kumanda araçları tek arayüzde birleştirilir.

- Teknoloji: Kotlin ve Jetpack Compose
- Minimum Android: API 26
- Paket kimliği: `com.hayalos.launcher`
- Hedef kullanım: Android TV, Google TV, TV Box; uyumlu Android telefon/tablet ekranları

## 2. Ana ekran ve tema motoru

Tema sistemi yalnızca renk paleti değiştirmez. Tema seçimine göre ana ekranın kartları, uygulama kutucukları, saat alanı, odak vurgusu ve dock yerleşimi farklılaşabilir.

### Tema kataloğu

Güncel kaynak kodunda üç ana tema tanımlıdır:

- **CINEMA:** Derin gece tonları, mavi vurgu, geniş ve yumuşak kart yüzeyleri.
- **AURORA:** Zümrüt/soğuk renk vurguları, yumuşak köşeler ve dengeli cam yüzeyler.
- **MOSAIC:** Sıcak kor tonları, keskin geometrik kartlar ve belirgin odak alanları.

Önceki dokümanlarda yer alan 20'den fazla tema adı güncel `Themes.kt` kataloğunda bulunmadığı için kaldırılmıştır.

### Görünüm ayarları

- Tema ve vurgu görünümü
- Yazı boyutu ve okunabilirlik
- Cam/yüzey yoğunluğu
- Odak büyümesi ve seçili kart vurgusu
- Animasyon yoğunluğu
- Akıllı sahneler: Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan
- Wallpaper Center üzerinden duvar kâğıdı seçimi


## 3. Uygulama merkezi

Uygulama merkezi Android'in başlatılabilir uygulamalarını listeler. Kullanılabilir sekmeler:

- Tümü
- Kullanıcı uygulamaları
- Sistem uygulamaları
- Oyunlar
- Medya
- Favoriler
- Son kullanılanlar
- Son yüklenenler
- Gizlenenler

Uygulama kartının menüsü/sürümün desteklediği eylemler:
- Favoriye ekleme ve favoriden çıkarma
- Dock'a ekleme/çıkarma
- Gizleme ve yeniden gösterme
- Uygulama adını kişiselleştirme
- Android uygulama bilgilerini açma
- Android'in kendi kaldırma/onay ekranına geçiş

Sistem uygulamalarının kaldırılması Android veya cihaz üreticisi tarafından engellenebilir. HayalOS sistem güvenlik onaylarını atlamaz.

## 4. Dock ve ana ekran yerleşimi

Dock, favori uygulamalara hızlı erişim sağlar.

- Yatay veya dikey yön
- Desteklenen yatay düzenlerde 1–3 satır
- Simge boyutu ve aralık
- Etiket görünürlüğü
- Arka plan ve saydamlık
- Tema bazlı dock yönü ve yerleşim tercihleri

Dock seçenekleri seçili temaya göre farklı davranabilir. Liquid Glass gibi özel kompozisyon kullanan temalarda ortak dock ayarlarının tamamı geçerli olmayabilir.

## 5. Widget Studio

Widget Studio, ana ekranda gösterilecek kartları ve desteklenen kartların görünümünü yönetir.

### Kart/modül aileleri

- Saat ve tarih
- Hava durumu
- Namaz vakitleri ve Kur'an
- Medya oturumu ve Devam et
- Haber akışı
- Spor akışı
- Döviz/bilgi akışı

### Kişiselleştirme

Desteklenen kartlarda etkinleştirme, kaldırma, sıralama, genişlik/yükseklik, boyut, renk, şekil ve yüzey ayarları bulunabilir. Kartın etkileşimi ve mevcut boyut seçenekleri kart türüne ve seçili temaya bağlıdır. Her kart bağımsız bir uygulama gibi açılmaz; bazı kartlar yalnızca bilgi gösterir veya kendi ilgili ekranına yönlendirir.

## 6. Canlı bilgi modülleri

### Hava durumu
Seçilen şehir için Open-Meteo verileri kullanılır. Genişletilmiş hava durumu kartında beş günlük tahmin ve günlük en yüksek/en düşük sıcaklıklar gösterilebilir. Veri erişimi internet bağlantısına bağlıdır.

### Haber ve spor
Haber ve spor kayıtları çevrimiçi akıştan alınır. Kaynak küçük resim sağlıyorsa görsel gösterilir; aksi durumda metin/yer tutucu görünümü kullanılabilir. Kompakt kartta kayan akış, dikey genişletilmiş kartta liste sunumu bulunabilir.

### Döviz
Döviz kartı çevrimiçi bilgi akışıdır. Değerler bilgilendirme amaçlıdır; finansal işlem veya yatırım tavsiyesi değildir. Yenileme aralığı ağ ve veri kaynağı koşullarından etkilenir.

## 7. Namaz vakitleri, ezan ve Kur'an

### Namaz
- Şehir seçimi
- Günlük, haftalık ve aylık görünüm
- Ezan/hatırlatma tercihleri
- Farklı müezzin sesleri
- İnternet verisi alınamadığında yerel hesaplama yedeği
- Yeniden başlatma, saat/saat dilimi değişimi ve uygulama güncellemesi sonrasında alarm planlama

Zamanında bildirim için Android bildirim ve kesin alarm izinleri gerekebilir. Üretici pil tasarrufu/arka plan kısıtlamaları alarmı geciktirebilir.

### Kur'an
- Sûre seçimi
- Arapça ayet metni
- Türkçe Diyanet meali
- Mishary Alafasy kıraati
- Desteklenen kart boyutlarında kaydırılabilir/okunabilir ayet görünümü

Sesli kıraat ağ ve ses kaynağı erişimine bağlıdır.

## 8. Medya merkezi

Android MediaSession oturumlarını kullanan medya alanı:
- Oynat/duraklat
- Önceki/sonraki
- Başlık ve sanatçı bilgisi
- Albüm/kapak görseli
- Son medya / Devam et bilgisi

Kaynak uygulamanın Android MediaSession paylaşması gerekir. Her video veya yayın uygulaması bu bilgileri sağlamaz; bu durumda medya kartı boş kalabilir.

## 9. IPTV / Akış Merkezi

HayalOS yayın aboneliği, kanal listesi, film kataloğu veya sağlayıcı hesabı sunmaz. Kullanıcı yalnızca erişim hakkına sahip olduğu kaynakları eklemelidir.

### Desteklenen kaynak türleri

| Kaynak | Açıklama |
|---|---|
| M3U / M3U8 URL | HTTP/HTTPS playlist adresi |
| Yerel dosya | Dosya seçiciyle M3U, M3U8, TXT veya ZIP |
| Xtream Codes | Sunucu, kullanıcı adı ve parola ile API erişimi |
| JSON URL | JSON playlist/API yanıtı |
| JSON metni | JSON içeriğini yapıştırarak içe aktarma |
| TXT | Her satırda URL veya `Kanal adı|https://...` biçimi |

ZIP arşivinde desteklenen ilk M3U, M3U8, JSON veya TXT listesi kullanılır.

### Playlist ve program rehberi
- M3U kanal adı, logo, grup ve yayın adresi alanlarını okuma
- Kategori/grup filtreleme
- Favori kanallar
- Arama
- XMLTV/EPG adresi
- `tvg-id` ile XMLTV kanal kimliği eşleştirmesi; gerekirse kanal adıyla eşleştirme yedeği
- Sağlayıcı gerektiriyorsa User-Agent, Referer ve özel HTTP başlıkları

### Xtream Codes
Sunucu adresi, kullanıcı adı ve parola ile API'den canlı yayın, VOD film, dizi ve bölüm bilgileri alınmaya çalışılır. Kimlik bilgileri Android Keystore tabanlı şifreli saklama kullanır. Sunucu API'si veya erişim politikası uyumlu değilse kaynak yüklenmeyebilir.

### Oynatıcı
- Media3 tabanlı video oynatma
- HLS/DASH akış türü algılama; uzantısız URL'lerde MIME/manifest kontrolü
- Desteklenen yayınlarda kalite, ses izi ve altyazı seçimi
- TV kumandası ile panel/kanal listesi kontrolü
- Mobilde dokunma ile kontrol paneli ve yatay kaydırma ile içerik değiştirme
- YouTube watch, youtu.be, live, shorts ve embed bağlantıları için YouTube IFrame tabanlı gömülü oynatma

YouTube oynatımı YouTube'un kendi IFrame API'sine, ağ erişimine, bölge/yaş ve içerik politikalarına bağlıdır. YouTube sayfa adresi doğrudan HLS akış adresi değildir. DRM veya sağlayıcı erişim kısıtlamaları aşılmaz.

### IPTV'nin kapsam dışı özellikleri
Bu sürüm kendi DVR kayıt motorunu, zaman kaydırmalı yayın kaydını, abonelik/ödeme sistemini veya yayın sağlayıcısını içermez. Kalite seçimi yalnızca kaynak birden fazla görüntü izi sunuyorsa kullanılabilir.

## 10. Kumanda ve kısayollar

- Cihaz/kumanda profili seçimi
- Fiziksel tuş yakalama
- Kısa ve uzun basma
- Desteklenen tuşlarda çift ve üç kez basma
- İki tuş kombinasyonları
- Uygulama açma, sayfa/merkez açma ve desteklenen medya/ses eylemleri
- Tuş testi

Üretici kısayolları, HDMI-CEC ve Android sistem tuşları uygulamaya ulaşmayabilir. Bu nedenle tüm kumanda tuşları her cihazda yeniden eşlenebilir değildir.

## 11. Profiller, PIN ve gizlilik

- Ana kullanıcı profili
- Çocuk profili ve izin verilen uygulama listesi
- Misafir profili
- Ebeveyn PIN koruması
- Misafir oturumunda kişisel medya/son kullanım geçmişini göstermeme ve misafir geçmişini kalıcı kaydetmeme

PIN özeti ve salt güvenlik nedeniyle yedek dosyasına eklenmez. Profil özellikleri Android'in uygulama görünürlüğü ve cihaz politikalarıyla birlikte çalışır.

## 12. Bildirim ve izin merkezi

İlgili modüle göre aşağıdaki Android izinleri/özel erişimleri gerekebilir:

| İzin/erişim | Kullanım amacı |
|---|---|
| Bildirim izni | Android 13+ cihazlarda HayalOS bildirimleri |
| Bildirim erişimi | Bildirimleri okuyup launcher içindeki bildirim merkezinde göstermek |
| Kesin alarm | Namaz/hatırlatma zamanlaması |
| Konum | Konum tabanlı hava durumu veya ilgili içerik |
| Dosya/medya seçimi | Yerel playlist, duvar kâğıdı ve yedek seçimi |
| Erişilebilirlik | Yalnızca desteklenen sistem uygulama değiştirici/kısayol işlevleri |

Bildirim gönderme izni ve bildirimleri okuma erişimi birbirinden farklı Android ayarlarıdır. Erişilebilirlik izni yalnızca ilgili özelliğe ihtiyaç duyulduğunda etkinleştirilmelidir.

## 13. Wallpaper Center ve Icon Studio

- Cihazdan duvar kâğıdı seçme
- Desteklenen Wikimedia Commons görsel kataloğu
- Uygulama bazında özel simge görseli eşleştirme

Android'in içerik URI izinleri nedeniyle başka cihaza geçerken özel görsellerin yeniden seçilmesi gerekebilir.

## 14. Performance Lab ve cihaz araçları

### Performance Lab
- Sistem RAM bilgisi
- Launcher heap bilgisi
- Ölçülebilen açılış/uygulama yükleme süreleri
- Normal ve Performans Tasarrufu profilleri
- Tanılama/rapor alanı

Ölçümler cihaz donanımı, Android sürümü, soğuk/sıcak başlangıç ve arka plan yüküne göre değişir.

### TV girişleri ve ADB
Android TV Input Manager tarafından sağlanan HDMI/TV girişleri listelenebilir. Uygulama içinden giriş değiştirme veya önizleme üretici API'si ve sistem ayrıcalıklarına bağlıdır. Secure ADB işlemleri standart üçüncü taraf uygulama izniyle her cihazda gerçekleştirilemez; gerekli sistem erişimi yoksa yalnızca durum veya sistem ayarına yönlendirme sağlanabilir.

## 15. Yedekleme ve geri yükleme

JSON yedekleme desteklenen tema, dock, widget, uygulama, namaz/ezan, özel akış ve kişiselleştirme tercihlerini taşır. Geri yükleme kapsamı uygulama sürümüne göre değişebilir.

- Ebeveyn PIN özeti ve tuzu dışarıda bırakılır.
- Bazı özel simge/duvar kâğıdı URI izinleri başka cihazda yeniden istenebilir.
- Uzaktan içerik katalogları gerekirse yeniden indirilir.
- Geri yükleme sonrasında ana ekran ve ilgili ayarlar kontrol edilmelidir.

## 16. Güncelleme Merkezi

- GitHub Releases üzerinden uygun sürüm ve APK varlıklarını kontrol etme
- Türkçe sürüm notları
- Otomatik/periyodik güncelleme kontrolü
- APK indirme ve Android paket yükleyicisine aktarma
- SHA-256 doğrulamalı uzaktan içerik manifesti
- Wallpaper Center katalog içeriğinin APK dışı güncellenmesi

APK kurulumu Android güvenli paket yükleyicisinde kullanıcı onayı gerektirir. Debug ve Release imzaları farklıysa mevcut uygulamanın üzerine doğrudan kurulum mümkün olmayabilir. Uzaktan içerik güncellemesi çalıştırılabilir kodu değiştirmez; uygulama kodu APK ile güncellenir.

## 17. Ayarlar haritası

Ayarlar ekranındaki ana kategoriler:

1. Görünüm
2. Ana ekran
3. Widget'ler
4. Uygulamalar
5. Dock
6. Akıllı sahneler
7. Profiller ve güvenlik
8. Kumanda
9. Ses ve medya
10. Bildirimler
11. İzinler
12. Güncellemeler
13. Marka kimliği
14. Yedekleme
15. Sistem
16. IPTV / Akış

Bazı alt seçenekler yalnızca ilgili modül etkinleştirildiğinde görünür.

## 18. Veri saklama ve teknik yapı

- Kotlin + Jetpack Compose arayüzü
- Preferences DataStore ayar ve tema bazlı düzen saklama/migration
- Room uygulama kullanım kayıtları ve akış önbelleği için
- Eski SharedPreferences verileri için geriye dönük uyumluluk/migration
- Xtream kimlik bilgileri için Android Keystore tabanlı koruma
- Güncelleme içeriğinde SHA-256 bütünlük doğrulaması

Bazı modüllerde eski SharedPreferences erişimi ve migration uyumluluğu sürmektedir; bu nedenle tüm verilerin tek depoya taşındığı varsayılmamalıdır.

## 19. Sık sorulan sorular

**HayalOS kendi kanal veya film listesini veriyor mu?**  
Hayır. Kullanıcı kendi erişim hakkına sahip M3U, Xtream, JSON veya yerel playlist kaynağını ekler.

**Her Android TV kumandası destekleniyor mu?**  
Temel yön/OK/BACK davranışları yaygındır. Üreticiye özel tuşlar ve sistem tarafından tüketilen tuşlar değişebilir.

**HDMI girişini her TV'de uygulama içinden değiştirebilir miyim?**  
Hayır. Android TV Input Manager ve üretici izinleri belirleyicidir.

**Tüm widget'lar her temada aynı mı görünür?**  
Hayır. Tema kompozisyonu ve kart türü yerleşimi etkiler.

**Güncelleme neden kurulmayabilir?**  
İmza uyuşmazlığı, Android sürümü, depolama alanı, bilinmeyen kaynak yükleme izni veya üretici paket yükleyici kısıtlaması kontrol edilmelidir.

**Bir özellik neden veri göstermiyor?**  
İlgili modülün etkin, internetin erişilebilir, gerekli iznin verilmiş ve veri sağlayıcısının yanıt veriyor olması gerekir.

## 20. Destek ve hata bildirimi

Hata bildirirken şu bilgileri ekle:
- TV/telefon marka ve model
- Android/Google TV sürümü
- HayalOS uygulama sürümü ve kurulum kanalı
- Sorunun görüldüğü ekran ve izlenen adımlar
- Varsa hata mesajı ve gerçek ekran görüntüsü

Kullanıcı adı, parola, Xtream bilgisi veya özel playlist URL'si gibi gizli erişim bilgilerini herkese açık GitHub sorunlarına ekleme.

---

## İlgili belgeler

- [Ayrıntılı Kullanım Kılavuzu](KULLANIM-KILAVUZU.md)
- [Proje ana sayfası](../README.md)
