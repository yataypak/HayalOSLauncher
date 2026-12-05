# HayalOS — Kullanım Kılavuzu

> **Android TV · Google TV · TV Box**
> **Bu belge hızlı başvuru içindir.** İlk kurulum, Android HOME seçimi, uygulamanın açılışı, ana ekranın tüm alanları, ayarlar, kumanda, widget, IPTV ve özelliklerin ekran ekran anlatıldığı kapsamlı el kitabı için **[HayalOS Tam Uygulama Rehberi](HAYALOS-TAM-UYGULAMA-REHBERI.md)** sayfasını aç. Bu rehber, uygulamanın gerçek ekran görüntülerini ve Android TV emülatöründen alınan ekran galerisini içerir.

> Geliştirme dalı: `4.2.0` · Uygulama sürümü: `4.4.0` · Paket: `com.hayalos.launcher`

HayalOS, Android TV ve Google TV cihazlarında ana ekranı, uygulamaları, widget'ları, medya kontrollerini ve sistem kısayollarını tek bir kumanda odaklı arayüzde bir araya getirir. Bu kılavuz, bu depodaki mevcut özellikleri ve cihaz/izin gerektiren sınırları açıklar.

## Gerçek uygulama ekranları

Aşağıdaki görseller HayalOS uygulamasından alınmış gerçek ekran görüntüleridir; tasarım taslağı veya temsili mockup değildir.

![HayalOS IPTV / Canlı TV ekranı](screenshots/iptv-canli-tv.webp)

*Canlı TV, kaynak yönetimi, kategori ve kanal listesi.*

![HayalOS Güncelleme Merkezi ekranı](screenshots/guncelleme-merkezi.webp)

*Güncelleme Merkezi, APK aktarımı, sürüm notları ve içerik güncelleme alanı.*

### Android TV emülatöründe alınan gerçek ekranlar

**Ana ekran**

![HayalOS ana ekranı](screenshots/tv-emulator/05-ana-ekran.webp)

**Kontrol Merkezi**

![HayalOS Kontrol Merkezi](screenshots/tv-emulator/02-kontrol-merkezi.webp)

**Ayarlar ve görünüm**

![HayalOS Ayarlar](screenshots/tv-emulator/03-ayarlar-genel.webp)

![HayalOS Görünüm ayarları](screenshots/tv-emulator/04-gorunum.webp)

**Uygulama Merkezi ve Favoriler**

![HayalOS Uygulama Merkezi](screenshots/tv-emulator/35-uygulama-merkezi.webp)

![HayalOS Favoriler](screenshots/tv-emulator/36-favoriler.webp)

*Bunlar fiziksel TV fotoğrafı değil, gerçek HayalOS APK'sının Android TV emülatöründe çalışırken alınan görüntüleridir. Temiz test cihazında uygulama/favori listeleri seyrek olabilir.*

## İçindekiler

1. [İlk kurulum](#1-ilk-kurulum)
2. [Kumanda ile gezinme](#2-kumanda-ile-gezinme)
3. [Ana ekran, temalar ve görünüm](#3-ana-ekran-temalar-ve-görünüm)
4. [Uygulamalar ve dock](#4-uygulamalar-ve-dock)
5. [Widget Studio ve widget'lar](#5-widget-studio-ve-widgetlar)
6. [Canlı bilgi kartları](#6-canlı-bilgi-kartları)
7. [Namaz vakitleri, ezan ve Kur'an](#7-namaz-vakitleri-ezan-ve-kuran)
8. [Medya merkezi ve ses](#8-medya-merkezi-ve-ses)
9. [IPTV / Akış Merkezi](#9-iptv--akış-merkezi)
10. [Kumanda eşleme ve sistem kısayolları](#10-kumanda-eşleme-ve-sistem-kısayolları)
11. [Profiller, PIN ve gizlilik](#11-profiller-pin-ve-gizlilik)
12. [Bildirimler ve izinler](#12-bildirimler-ve-izinler)
13. [Wallpaper Center ve Icon Studio](#13-wallpaper-center-ve-icon-studio)
14. [Performance Lab ve cihaz araçları](#14-performance-lab-ve-cihaz-araçları)
15. [Yedekleme ve geri yükleme](#15-yedekleme-ve-geri-yükleme)
16. [Güncelleme Merkezi](#16-güncelleme-merkezi)
17. [Sorun giderme](#17-sorun-giderme)
18. [Uyumluluk ve bilinçli sınırlar](#18-uyumluluk-ve-bilinçli-sınırlar)

---

## 1. İlk kurulum

1. HayalOS'u Android TV / Google TV cihazına yükle ve aç.
2. Ana ekran tuşunun HayalOS'u açmasını istiyorsan **Ayarlar → Sistem → Varsayılan ana ekran uygulaması** bölümüne gir ve Android'in HOME uygulaması seçimini tamamla.
3. İlk kullanımda cihazın sunduğu izin ekranlarını incele. Konum, bildirim, kesin alarm, medya erişimi ve erişilebilirlik izinleri farklı amaçlara hizmet eder; yalnızca kullanacağın özellik için gerekli olanı aç.
4. **Ayarlar → Görünüm** bölümünden bir tema seç. **Widget'ler** ve **Dock** bölümlerinde ana ekran yerleşimini düzenle.
5. Telefon/tablet ve TV aynı uygulama yapısını kullanır; dar ekranlarda menüler yatay kaydırma ile sunulur.

### İlk açılışta önerilen sıra

- Bir tema seç ve ana ekran görünümünü kontrol et.
- Uygulama listesinden sık kullandıklarını favoriye veya dock'a ekle.
- Widget Studio'da ihtiyacın olan kartları etkinleştir.
- Namaz vakitleri kullanacaksan şehrini ve bildirim izinlerini ayarla.
- IPTV kullanacaksan yalnızca kendi erişim hakkına sahip olduğun playlist veya sağlayıcı hesabını ekle.
- Güncelleme Merkezi'nden kurulu sürümü ve güncelleme kanalını kontrol et.

## 2. Kumanda ile gezinme

| Kumanda tuşu | Genel davranış |
|---|---|
| Yön tuşları | Odaklı kartlar, menüler ve listeler arasında gezinme |
| OK / Enter / D-Pad Center | Seç, aç veya odaklı kontrolü etkinleştir |
| BACK | Bir önceki ekrana dön; açık paneli/katmanı kapat |
| HOME | Android'in varsayılan HOME davranışı HayalOS'a atanmışsa ana ekrana dön |
| MENU / INFO | Desteklenen cihazlarda hızlı menü veya uygulama menüsünü aç |
| Ses + / Ses − | Desteklenen oynatıcı ve sistem katmanında ses düzeyini değiştir |

Kumandanın renkli tuşları, MENU/INFO tuşları ve uzun basma davranışı üreticiye göre farklılık gösterebilir. Çalışmayan tuşları **Ayarlar → Kumanda** bölümündeki tuş testinde kontrol et.

## 3. Ana ekran, temalar ve görünüm

HayalOS'ta tema yalnızca arka plan rengini değiştirmez; desteklenen temalarda kartların, uygulama kutucuklarının, saat alanının, dock'un ve ana ekran düzeninin görünümü de değişebilir.

- **Görünüm:** Tema, renk/vurgu, yazı boyutu, köşe biçimi, yüzey ve odak görünümü gibi desteklenen tercihleri düzenler.
- **Akıllı sahneler:** Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan gibi hazır tercih gruplarını uygular. Sahne uygulandığında mevcut kişisel düzenin her öğesi aynı biçimde korunmayabilir; değişiklik sonrası ana ekranı kontrol et.
- **Wallpaper Center:** Cihazdan bir resim seçebilir veya desteklenen çevrim içi görsel kataloğunu kullanabilirsin.
- **TV temaları:** Kaynak kodundaki üç ana tema CINEMA, AURORA ve MOSAIC'tir. Renk, kart köşesi, yüzey ve Dock karakterleri birbirinden farklıdır.

Bir tema değiştirdikten sonra Ayarlar'a dönüp dock ve Widget Studio seçeneklerini tekrar gözden geçir.

## 4. Uygulamalar ve dock

### Uygulama merkezi

Uygulamalar ekranında cihazın Android tarafından başlatılabilir olarak sunduğu uygulamalar listelenir. Arama ve kategori filtrelerini kullanarak uygulamaya ulaşabilirsin.

Uygulama kartının menüsünden, sürüm ve uygulamanın desteklediği işlemlere göre:
- Favorilere ekleme veya favorilerden çıkarma,
- Dock'a ekleme veya dock'tan çıkarma,
- Gizleme ve yeniden adlandırma,
- Android uygulama bilgilerine gitme,
- Android'in sunduğu kaldırma/onay ekranını açma

işlemlerini kullanabilirsin. Uygulama kaldırma işlemi Android tarafından onaylanır; sistem veya üretici uygulamaları kaldırılamayabilir.

### Dock

Dock ayarları desteklenen yerleşimlerde yön, satır sayısı, simge boyutu, aralık, etiket ve arka plan görünümünü yönetir. Dikey dock veya çok satırlı dock kullanıldığında ana ekranda kalan alan değişebilir. TV ekranında okunabilirliği korumak için simgeleri aşırı büyütmemeni öneririz.

## 5. Widget Studio ve widget'lar

**Ayarlar → Widget'ler → Widget Studio** alanından kullanılabilir widget'ları yönet.

- Kartı etkinleştir veya kaldır.
- Desteklenen kartlarda boyut, genişlik/yükseklik, kart yüzeyi, şekil, renk ve görünüm tercihlerini düzenle.
- Ana ekrandaki kart sıralamasını sunulan düzenleme kontrolleriyle değiştir.
- Bazı widget'lar yalnızca ilgili modül açıkken veya veri kaynağı erişilebilirken içerik gösterir.

### Kart türleri

- Saat ve tarih
- Hava durumu
- Namaz vakitleri ve Kur'an
- Android MediaSession üzerinden medya bilgisi/kontrolleri
- Devam / son kullanılan medya bilgisi (kaynak uygulamanın desteklediği ölçüde)
- Haber, spor ve döviz akışları

Widget'ların boyut seçenekleri ve görüntülediği alan, kart türüne ve seçili temaya göre değişebilir. Her widget aynı seviyede etkileşimli değildir; bir karta dokunulduğunda ayrı bir düzenleyici açılmıyorsa kartın ayarlarını Widget Studio'dan kontrol et.

## 6. Canlı bilgi kartları

Haber, spor ve döviz kartları internet üzerinden veri alır. Kompakt görünümde kısa/kayan içerik, genişletilmiş görünümde daha fazla satır gösterilebilir.

- Veri kaynağı yeni kayıt sunmazsa son geçerli önbellek kullanılabilir.
- Görsel küçük resim yalnızca kaynak tarafından sağlanıyorsa görüntülenir.
- Döviz değerleri bilgi amaçlıdır; işlem, alım/satım veya yatırım tavsiyesi değildir.
- Yenileme sıklığı ve çevrim içi veri erişimi ağ koşullarına bağlıdır.

## 7. Namaz vakitleri, ezan ve Kur'an

1. Namaz ayarlarından şehir/konum seçimini yap.
2. Widget üzerinde günlük, haftalık veya aylık görünüm sunuluyorsa ilgili görünümü kullan.
3. Ezan/hatırlatma ayarlarından ses seç ve mümkünse test et.
4. Android'in bildirim ve kesin alarm izinlerini kontrol et.
5. Cihazın pil optimizasyonu veya üretici arka plan yönetimi uygulamayı kısıtlıyorsa HayalOS'u bu kısıtlamalardan muaf tutmayı değerlendir.

Kur'an alanında sûre seçebilir, Arapça metin ve desteklenen Türkçe meal görünümünü kullanabilirsin. Sesli kıraat için internet ve ses kaynağı erişimi gerekir. İçerik sağlayıcısı veya ağ erişimi sorun yaşarsa metin görünümü çalışırken ses akışı başlamayabilir.

Namaz alarmı yeniden başlatma, sistem saati/saat dilimi değişimi ve uygulama güncellemesi sonrasında yeniden planlanır; Android'in alarm ve pil yönetimi nedeniyle bildirim tam saniyesinde garanti edilemez.

## 8. Medya merkezi ve ses

Medya merkezi, Android tarafından bildirilen etkin MediaSession oturumlarından oynatma durumu, başlık, albüm görseli ve desteklenen önceki/sonraki/oynat-duraklat kontrollerini gösterir.

- Kaynak uygulamanın MediaSession paylaşması gerekir.
- Kaynak uygulama oturumu kapatırsa HayalOS'ta medya kartı boşalabilir.
- Ses profilleri ve açılış sesi seçenekleri cihazın ses altyapısına bağlıdır.
- Sistem sesi ile uygulama içindeki IPTV oynatıcı ses kontrolleri her cihazda aynı tepkiyi vermeyebilir.

## 9. IPTV / Akış Merkezi

HayalOS kendi kanal veya film kataloğunu, kullanıcı hesabını ya da abonelik hizmetini sağlamaz. Kullanıcının eklediği ve erişim hakkına sahip olduğu kaynakları yönetir.

### Kaynak türleri

| Kaynak | Kullanım |
|---|---|
| M3U / M3U8 URL | HTTP/HTTPS playlist adresi |
| Yerel dosya | Android dosya seçiciden M3U, M3U8, TXT veya ZIP içe aktarma |
| Xtream Codes | Sunucu adresi, kullanıcı adı ve parola |
| JSON URL | HTTP/HTTPS üzerinden JSON playlist/API yanıtı |
| JSON metni | Kaynak ekleme ekranına JSON nesnesi/dizisi yapıştırma |

ZIP içinde desteklenen ilk M3U, M3U8, JSON veya TXT dosyası kullanılır. TXT listesinde her satır bir URL olabilir; kanal adıyla birlikte `Kanal adı|https://...` biçimi de kullanılabilir.

### M3U kaynağı ekleme

1. IPTV / Akış Merkezi'ni aç.
2. **Kaynak ekle** seç.
3. Kaynak türü olarak M3U URL'yi seç.
4. Kaynağa bir ad ver ve tam HTTP/HTTPS adresini gir.
5. Gerekiyorsa XMLTV/EPG adresini ekle.
6. Sağlayıcı özel başlık bekliyorsa User-Agent, Referer veya Özel HTTP başlıkları alanlarını doldur.
7. **Kaydet** ve kaynak satırındaki **Test et** düğmesiyle yanıtı kontrol et.
8. Kaynağı etkinleştir; Canlı TV, Filmler, Diziler ve Favoriler sekmelerinden içerik seç.

### Xtream Codes

Sunucu adresi, kullanıcı adı ve parola girilir. HayalOS API üzerinden canlı yayınları, VOD filmlerini, dizileri ve bölüm listelerini almaya çalışır. Kullanıcı adı/parola uygulama tarafında Android Keystore kullanılarak şifreli saklanır. Sunucunun API biçimi veya erişim politikası farklıysa içe aktarma başarısız olabilir.

### JSON ve TXT

JSON içeriği veya URL'si desteklenen alan adlarına sahip olmalıdır. Yaygın alanlar `name/title`, `url/stream_url/link`, `logo/icon/thumbnail`, `group/category` ve `type/kind` alanlarıdır. Özel bir API şeması bu alanları farklı adlandırıyorsa önce M3U ya da tanınan JSON biçimine dönüştür.

TXT dosyasında boş satırlar ve yorum satırları atlanır. Geçerli HTTP/HTTPS bağlantısı bulunamazsa listeye kayıt eklenmez.

### EPG / XMLTV

Kaynağa XMLTV adresini ekle. Program bilgileri mümkünse M3U kaydındaki `tvg-id` ile XMLTV kanal kimliği eşleştirilerek gösterilir; kimlik bulunmuyorsa kanal adıyla eşleştirme denenir.

### Oynatıcı kontrolleri

- TV: OK/Enter veya yön tuşları bilgi ve kanal panelini açar; BACK paneli kapatır veya oynatıcıdan çıkar.
- Mobil: video alanına dokunmak oynatıcı panelini açar/kapatır.
- Mobilde video üzerinde sola/sağa kaydırma kanal/içerik değiştirir.
- Panelde kanal/film/dizi/bölüm listesi, favori, ses, sessize alma, altyazı, ses dili, görüntü kalitesi ve uyku zamanlayıcısı gibi desteklenen kontroller bulunur.
- Görüntü kalitesi seçenekleri yayın kaynağı ayrı video izleri sunuyorsa çalışır; her akışta manuel kalite seçimi bulunmaz.
- YouTube video sayfaları YouTube'un kendi gömülü oynatıcısıyla açılır. Bu davranış IFrame API, Google/YouTube erişimi, bölge, yaş ve içerik politikalarına bağlıdır.
- Uzantısız Worker URL'lerinde HLS/DASH türü yanıt başlığından ve manifest içeriğinden algılanabilir. URL'nin `.m3u8` ile bitmesi zorunlu değildir; ancak sunucunun gerçekten oynatılabilir manifest döndürmesi gerekir.

### IPTV sorunlarını ayırma

- **Kaynak yüklenmiyor:** HTTP yanıt kodunu, adresi, yönlendirmeyi, User-Agent/Referer gereksinimini ve HTML hata sayfası dönüp dönmediğini kontrol et.
- **Kaynak açıldı ama kanal yok:** M3U içinde `#EXTINF` satırları ve ardından HTTP/HTTPS URL satırları olmalı. TXT/JSON biçimi tanınan URL alanları içermeli.
- **Kanal listede ama video başlamıyor:** Liste adresi ile yayın adresi aynı şey değildir. Gerçek HLS/DASH/MP4 akışı, geçerli erişim izni ve gerekiyorsa doğru HTTP başlıkları gerekir.
- **YouTube video sayfası oynatılmıyor:** YouTube sayfa URL'si doğrudan Media3 akış URL'si değildir. HayalOS, normal YouTube bağlantılarını gömülü YouTube oynatıcısına yönlendirir; DRM veya erişim kısıtlamasını aşmaya çalışmaz.

> **Mevcut sınır:** Bu IPTV ekranı canlı yayın/VOD oynatmaya yöneliktir. Kendi DVR kayıt motoru, zaman kaydırmalı yayın kaydı, kanal aboneliği veya sağlayıcı hesabı sunmaz.

## 10. Kumanda eşleme ve sistem kısayolları

**Ayarlar → Kumanda** bölümünde cihaz profili veya özel tuş eşlemesi oluştur.

1. Tuş yakalama alanını seç.
2. Eşleyeceğin fiziksel tuşa bas.
3. Desteklenen eylemi belirle.
4. Kısa, uzun, çift basma veya desteklenen birleşik tuş davranışını kaydet.
5. Tuş testiyle gerçek kumandada dene.

Tüm tuş kodları tüm kumandalarda sunulmaz. HDMI-CEC, üretici kısayolları ve Android TV sürümü bazı tuşları sistem tarafından tüketebilir.

## 11. Profiller, PIN ve gizlilik

Ana kullanıcı, Çocuk ve Misafir profilleri desteklenir.

- Çocuk profilinde izin verilen uygulamaları belirle.
- Misafir oturumunda kişisel medya ve son kullanılan uygulama geçmişi gizlenir; misafir kullanımı kişisel geçmişe eklenmez.
- Ebeveyn PIN'i özet ve salt kullanılarak saklanır.
- PIN'i veya güvenlik bilgilerini yedek dosyasına ekleme; HayalOS bunu güvenlik için dışarıda bırakır.

Profil ve uygulama izinleri, cihazdaki Android uygulama görünürlüğü/erişim politikasıyla birlikte çalışır.

## 12. Bildirimler ve izinler

Android izinleri birbirinden ayrıdır:
- **Bildirim izni:** Android 13 ve üzeri sürümlerde uygulama bildirimi göstermek için.
- **Bildirim erişimi:** Bildirimleri okuyup HayalOS bildirim merkezine taşıyabilmek için özel erişim.
- **Kesin alarm:** Namaz vakti gibi belirli zamanlı hatırlatmaların zamanlanması için.
- **Konum:** Kullanıcının seçtiği konuma göre hava/namaz verileri için, ilgili özellik kullandığında.
- **Medya/dosya erişimi:** Yerel resim, playlist veya yedek dosyası seçimi için.
- **Erişilebilirlik:** Yalnızca özel sistem kısayolu/Fire TV yönlendirme yardımcısı gibi ilgili özellik açıldığında.

Bildirim erişimi ile bildirim gönderme izni aynı şey değildir. Bir izin ekranı açılsa bile Android ayarlarında ayrıca etkinleştirme gerekebilir.

## 13. Wallpaper Center ve Icon Studio

Wallpaper Center üzerinden cihazdaki görsellerden bir duvar kâğıdı seçebilir veya desteklenen Wikimedia Commons kataloğunu kullanabilirsin. Icon Studio, uygulama başına desteklenen özel simge görsellerini tanımlar. Bazı URI izinleri Android tarafından cihaz/uygulama kurulumu ile sınırlandırılır; başka cihaza taşırken görseli yeniden seçmek gerekebilir.

## 14. Performance Lab ve cihaz araçları

Performance Lab cihazın sunduğu bellek, launcher heap ve ölçülebilen açılış süresi bilgilerini gösterir. Normal ve Performans Tasarrufu profilleri animasyon/efekt yükünü azaltmak veya normal görsel deneyimi korumak için kullanılabilir. Ölçümler donanım, Android sürümü, soğuk/sıcak başlangıç ve arka plan yükünden etkilenir.

TV/HDMI girişleri Android TV Input Manager'ın sunduğu girişleri listeler. Girişi uygulama içinde önizleme veya sistem genelinde değiştirme yeteneği üreticiye göre kısıtlanabilir. Secure ADB kontrolleri standart uygulama izniyle her cihazda açılıp kapatılamaz; gerekli sistem ayrıcalığı/üretici desteği yoksa bilgilendirme veya sistem ayarlarına yönlendirme gösterilir.

## 15. Yedekleme ve geri yükleme

1. **Ayarlar → Yedekleme** bölümüne gir.
2. Yedek oluştur ile JSON dosyasını kaydet.
3. Başka cihaza geçerken JSON yedeğini geri yükle.
4. Geri yükleme tamamlanınca tema, dock, widget ve uygulama tercihlerini kontrol et.

Yedek; desteklenen kullanıcı ayarlarını, tema başına dock/widget düzenlerini, özel uygulama simgelerini/medya tercihlerini ve bazı kaynak ayarlarını taşır. Ebeveyn PIN özeti ve tuzu yedeğe eklenmez. Android'in dosya URI izinleri, duvar kâğıdı ve özel simgeler farklı cihazda yeniden seçilmeyi gerektirebilir. Bazı eski ayar depolarında migration devam ettiği için geri yükleme sonrası uygulamayı yeniden açıp ilgili ekranları kontrol et.

## 16. Güncelleme Merkezi

- **Ayarlar → Güncellemeler** bölümünden uygun GitHub Release kanalını kontrol et.
- Yeni sürüm notları yeni özellikler, düzeltmeler, performans ve tasarım başlıklarında listelenebilir.
- Otomatik kontrol açıksa cihaz çevrimiçi olduğunda periyodik kontrol planlanır; Android WorkManager zamanlaması kesin dakika garantisi vermez.
- APK kurulumunda Android'in güvenli paket yükleyicisi açılır ve kullanıcı onayı gerekir.
- Wallpaper Center gibi desteklenen içerik paketleri uygulamanın tamamını güncellemeden SHA-256 doğrulamalı manifest üzerinden yenilenebilir. Çalıştırılabilir kod yine APK güncellemesi ile gelir.
- Debug ve normal Release kanalları aynı imza/kurulum kanalı olmayabilir. Güncelleme reddedilirse mevcut uygulamanın hangi kanaldan kurulduğunu kontrol et.

## 17. Sorun giderme

| Belirti | Kontrol |
|---|---|
| Ana ekran açılmıyor | HayalOS HOME uygulaması olarak seçilmiş mi; cihazı yeniden başlatıp tekrar dene |
| Widget boş | Widget etkin mi; internet/konum/ilgili izin açık mı; veri kaynağı yanıt veriyor mu |
| Ezan bildirimi yok | Şehir, bildirim, kesin alarm ve pil kısıtlamalarını kontrol et |
| IPTV kaynağı yüklenmiyor | URL/HTTP yanıtı, M3U/JSON/TXT biçimi, User-Agent/Referer ve sağlayıcı erişimini kontrol et |
| IPTV kanal açılıyor ama video başlamıyor | Yayın URL'si gerçek akış mı; gerekli başlıklar ve yayın izni var mı |
| YouTube sayfası açılmıyor | IFrame API erişimi, ağ filtresi, bölge/yaş ve YouTube içerik koşullarını kontrol et |
| Kumanda tuşu çalışmıyor | Tuş testini kullan; üretici/CEC tuşu Android tarafından yakalanıyor olabilir |
| Güncelleme yüklenmiyor | Bildirim/kurulum izni, imza uyumu, depolama ve Android yükleyici ekranını kontrol et |

Hata bildirirken cihaz markası/modelini, Android sürümünü, seçili temayı, ekran adını, hatayı tekrar ettiren adımları ve varsa hata ekranı görüntüsünü ekle.

## 18. Uyumluluk ve bilinçli sınırlar

- Minimum Android sürümü API 26'dır; bazı sistem araçları daha yeni Android sürümlerine bağlıdır.
- Bildirim, kesin alarm, konum, depolama, erişilebilirlik ve APK yükleme izinleri Android sürümüne ve üretici arayüzüne göre farklılık gösterir.
- TV/HDMI kaynağını tüm üreticilerde uygulama içinden değiştirmek mümkün değildir.
- Secure ADB ve sistem genelindeki uygulama değiştirici gibi işlevler üretici/özel sistem izinleri gerektirebilir.
- IPTV kaynaklarının erişilebilirliği, yayın lisansı, coğrafi kısıt, şifreleme/DRM ve sağlayıcı API'sine bağlıdır. HayalOS DRM veya erişim kontrollerini atlatmaz.
- Haber, hava, spor, döviz ve duvar kâğıdı gibi çevrim içi alanlar internet ve üçüncü taraf veri servislerinin erişilebilirliğine bağlıdır.
- Room ve Preferences DataStore kullanılmaktadır; bazı eski modüllerde SharedPreferences erişimi halen bulunduğundan veri deposu geçişi sürmektedir.

## Proje ve destek

- Kaynak kodu: https://github.com/yataypak/HayalOSLauncher
- Hata/öneri: https://github.com/yataypak/HayalOSLauncher/issues/new
- Uygulama içi yol: **Ayarlar → Sistem → HayalOS kullanım kılavuzu**

Bu belge `yataypak/HayalOSLauncher` deposunun `4.2.0` geliştirme dalı için hazırlanmıştır. Ayrı bir GitHub hesabında bulunan aynı adlı farklı depo bu kılavuzun hedefi değildir.
