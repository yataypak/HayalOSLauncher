<div align="center">

# HAYALOS
### Android TV · Google TV · TV Box için kişiselleştirilebilir akıllı ana ekran

**Televizyonunu yalnızca uygulama açan bir ekrandan, kendi kullanımına göre düzenlediğin bir kontrol merkezine dönüştür.**

[**Tam Uygulama Rehberi**](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md) ·
[**APK ve Test Sürümleri**](https://github.com/yataypak/HayalOSLauncher/releases) ·
[**GitHub Actions**](https://github.com/yataypak/HayalOSLauncher/actions)

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![Branch](https://img.shields.io/badge/source-4.2.0-1F6FEB)

</div>

---

## HayalOS'u keşfet

HayalOS; Android TV, Google TV ve uyumlu Android TV Box cihazlarında ana ekranı, uygulamalarını, medya kontrollerini, günlük bilgi kartlarını ve cihaz araçlarını tek bir kumanda odaklı arayüzde bir araya getirir.

Arayüz; farklı tema düzenleri, favori uygulama rafları, yatay/dikey Dock, düzenlenebilir kartlar ve TV kumandasıyla kullanılabilen menüler etrafında şekillenir. Telefon ve tablet ekranlarında da dokunmatik kullanıma uyum sağlayan yerleşimler bulunur.

### Gerçek uygulama ekranları

Aşağıdaki görseller HayalOS'un kullanıcı tarafından paylaşılan gerçek uygulama ekranlarından alınmıştır. Tasarım taslağı veya başka bir launcher'a ait örnek değildir.

### 01 · IPTV ve Canlı TV

<img src="docs/screenshots/iptv-canli-tv.webp" alt="HayalOS uygulamasının gerçek IPTV ve Canlı TV ekranı" width="100%">

**Kendi yayın kaynaklarını tek yerde yönet.**

M3U/M3U8, Xtream, JSON ve desteklenen yerel liste dosyalarını ekle. Kaynakta bulunan canlı kanal, film, dizi ve bölüm kayıtlarını ara; kategorilere ayır ve favorilerine ekle. Oynatma, eklediğin kaynağın ve yayın sağlayıcısının erişilebilirliğine bağlıdır.

### 02 · Güncelleme Merkezi

<div align="center">
  <img src="docs/screenshots/guncelleme-merkezi.webp" alt="HayalOS uygulamasının gerçek Güncelleme Merkezi ekranı" width="300">
</div>

**Yeni sürümleri uygulama içinden takip et.**

Kurulu sürümü, yayın bilgisini ve mevcut değişiklik notlarını görüntüle. Yeni APK bulunduğunda indirme ve Android'in paket yükleyicisiyle kurulum akışını başlat.

> **Ekran görüntüsü notu:** Görseller, kullanıcı tarafından paylaşılan gerçek HayalOS ekranlarıdır. Farklı uygulama sürümlerinde metinler ve yerleşimler değişebilir. Diğer ekranlar gerçek APK üzerinden yakalandıkça bu bölümde ilgili özellik başlıklarının altına eklenecektir.

---

## Uygulama özellikleri

### 01 · Ana ekran ve tema deneyimi

HayalOS ana ekranı, televizyon mesafesinden rahat okunacak şekilde büyük içerik alanları ve kumandayla izlenebilen odak durumları etrafında tasarlanır.

- 24 tema seçeneği; sinematik, OLED, neon, cam, minimalist, yaşam paneli ve yayın merkezi yaklaşımları.
- Her temada farklı ana ekran yerleşimleri, kart görünümleri, saat sunumları ve Dock düzenleri.
- Cosmic Infinity, Obsidian Luxury, Cyber Dimension, Quantum Glass, Nebula, Aurora, Sunset Drift, Midnight Ocean, Crimson Forge, Sakura, Horizon One, Atlas Living, Zen Sanctuary, Cinema Immersion, Vatan & Miras, Apple TV Experience, webOS Cinema, Google TV Style, Fire TV Style, Samsung Tizen Style, Nova Prime, Aether Glass ve Noir Luxe gibi tema tasarımları.
- Odaklanan kart için büyüme ve vurgu seçenekleri.
- Arayüz yazı ölçeği, cam/panel yoğunluğu ve animasyon tercihleri.
- Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan akıllı sahneleri.

**Kullanım yolu:** Ayarlar → Görünüm veya Ayarlar → Akıllı sahneler.

### 02 · Uygulama Merkezi ve kişisel Dock

Kurulu uygulamalarını tek tek bulmak yerine kategorilere ayır, sık kullandıklarını öne çıkar ve ana ekranda kendi sıralamanı oluştur.

- Uygulama arama ve kategori filtreleri.
- Tümü, Kullanıcı, Sistem, Oyun, Medya, Favoriler, Son kullanılanlar ve Son yüklenenler görünümleri.
- Favoriye ekleme, gizleme, özel ad verme ve Dock'a ekleme.
- Uygulama menüsünden Android uygulama bilgisine ve kaldırma ekranına geçiş.
- Yatay veya dikey Dock.
- Tek, çift veya üç satırlı Dock seçenekleri.
- Simge boyutu, aralık, etiket görünürlüğü ve arka plan saydamlığı.

**Kumanda ipucu:** Uygulama kartını seç; desteklenen kumandalarda OK/Enter tuşunu basılı tutarak veya MENU tuşuyla kart seçeneklerini aç.


### Oyun Merkezi

HayalOS'un yerleşik Oyun Merkezi, ek uygulama kurmadan kumandayla veya dokunmatik ekranla oynanabilen dört küçük oyunu bir araya getirir.

- **2048:** Tek oyunculu sayı birleştirme bulmacası. Yön tuşlarıyla veya ekrandaki oklarla hamle yap; puan ve oyun alanı ekranda gösterilir.
- **XOX Arena:** Aynı ekranda sırayla oynanan iki kişilik X-O oyunu.
- **Dört Sırada:** İki oyuncunun taşlarını yatay, dikey veya çapraz dört sıra yapmaya çalıştığı strateji oyunu.
- **Hafıza Kartları:** Tek oyunculu eşleşen sembol çiftlerini bulma oyunu.

**Kullanım yolu:** Ana gezinme → Oyunlar veya Ayarlar → Oyunlar → Oyun Merkezi → Başlat. Oyunu seçmek için OK/Enter'a bas; oyun içindeki **Oyun seç** veya **Ana ekrana dön** düğmesiyle listeye/ana ekrana dön. Oyun Merkezi çevrim içi çok oyunculu servis değildir; iki kişilik oyunlar aynı cihazda sırayla oynanır.

### 03 · Widget Studio ve ana ekran kartları

Ana ekrandaki desteklenen kartları ekranına ve kullanımına göre düzenle.

- Widget başlığını özelleştirme.
- Kart genişliği, yüksekliği ve içerik ölçeğini ayarlama.
- Kart rengi, şekli, yüzey ve saydamlık seçenekleri.
- Desteklenen kartları taşıma ve yerleşim sırasını düzenleme.
- Saat görünümü, rengi, boyutu ve konumunu kişiselleştirme.
- Tema bazlı widget yerleşimlerini koruma.

**Kullanım yolu:** Ayarlar → Widget'ler → Widget Studio. Ana ekranda desteklenen kartı OK/Enter ile basılı tutarak veya dokunmatik ekranda uzun dokunarak düzenleme penceresini aç.

> Widget Studio'da listelenen kartlar ile modül tarafından ana ekrana yerleştirilen canlı bilgi kartları aynı türde değildir. Kart seçenekleri seçili tema ve ilgili modül desteğine göre değişebilir.

### 04 · Saat, hava durumu ve günlük bilgi kartları

Ana ekranda ihtiyacın olan bilgileri, gereksiz ekran geçişleri yapmadan takip et.

- 12/24 saat biçimi ve tarih görünürlüğü.
- Seçilen şehir için Open-Meteo hava durumu verisi.
- Dikey genişletilmiş hava durumu kartında beş günlük tahmin ve günlük en yüksek/en düşük sıcaklıklar.
- Haber RSS akışı ve kaynak adresi özelleştirme.
- Spor haberleri ve maç sonuçları akışı.
- Döviz bilgi kartı.
- Takvim, dünya saati, kişisel not ve zamanlayıcı gibi günlük araç modülleri.

Ağ kullanan kartlar internet bağlantısına ve ilgili modülün açık olmasına bağlıdır. Modül kapalıyken desteklenen arka plan sorguları durur.

### 05 · Namaz vakitleri, ezan ve Kur'an

Günlük ibadet bilgilerini ana ekranda takip etmek için ayrılmış kartlar ve okuyucu ekranları.

- Şehir seçimi ve namaz vakitleri.
- Günlük, haftalık ve aylık vakit görünümleri.
- Sonraki namaz ve ezana kalan süre.
- Ezan hatırlatması ve farklı müezzin sesleri.
- İnternet verisine erişilemediğinde yerel vakit hesaplama yedeği.
- Kur'an sûre listesi ve ayet okuyucu.
- Arapça ayetler, Türkçe Diyanet meali ve Mishary Alafasy kıraati.

**Kullanım yolu:** Ayarlar → Widget'ler içinden Namaz/Kur'an kartlarını ve ilgili ayarları aç. Bildirim ve alarm davranışı Android izinleri ile üretici pil yönetimine bağlıdır.

### 06 · IPTV / Akış Merkezi

<details>
  <summary><strong>Desteklenen kaynak ve liste biçimlerini gör</strong></summary>

  - M3U / M3U8 URL
  - Android dosya seçiciden yerel playlist
  - Desteklenen ZIP içindeki M3U, JSON veya TXT listesi
  - Xtream Codes sunucusu ve kullanıcı bilgileri
  - JSON URL veya yapıştırılan JSON metni
  - TXT satır listesi
  - XMLTV / EPG rehberi
  - User-Agent, Referer, özel HTTP başlıkları ve bağlantı zaman aşımı

</details>

Akış kaynağında bulunan içerikler Canlı TV, Filmler, Diziler ve Bölümler gibi görünümlerde listelenebilir. Arama, kategori/ülke filtreleri ve favorilerle içeriklerini yönetebilirsin.

**Oynatıcı özellikleri**
- Media3 tabanlı akış oynatma ve HLS/DASH algılama.
- Kanal veya içerik listesine dönme ve başka yayına geçme.
- Ses seviyesi, sessize alma, ses dili ve altyazı izi seçenekleri.
- Kaynağın sağladığı izlere bağlı görüntü kalitesi seçenekleri.
- Uyku zamanlayıcısı ve favori kontrolü.
- YouTube sayfa bağlantıları için desteklenen durumda YouTube IFrame oynatma.

**Güvenli kullanım:** HayalOS yayın, kanal listesi veya abonelik sağlamaz. Yalnızca kullanma hakkına sahip olduğun kaynakları ekle. Xtream kullanıcı bilgileri Android Keystore ile şifrelenerek saklanır. YouTube oynatma, YouTube API/politikaları ve videonun erişilebilirliğiyle sınırlıdır.

**Kullanım yolu:** Ana ekran → Canlı TV veya Ayarlar → IPTV / Akış.

### 07 · Medya Merkezi ve bildirimler

Destekleyen Android uygulamalarından gelen MediaSession bilgilerini ana ekranda göster.

- Şu an oynatılan içerik başlığı ve sanatçı/uygulama bilgisi.
- Desteklenen oturumlarda albüm veya kapak görseli.
- Oynat/duraklat, önceki ve sonraki medya kontrolleri.
- HayalOS Bildirim Merkezi üzerinden erişilebilir bildirim listesi.
- Devam et kartları ve medya modülü.

Medya bilgisi, kaynak uygulamanın Android MediaSession paylaşmasına ve gerekli bildirim erişiminin açılmasına bağlıdır. Her video uygulaması bu bilgileri sağlamaz.

### 08 · Kumanda profilleri ve tuş eşleme

Kumanda kullanımını cihazına göre özelleştir.

- Android TV / Google TV ve desteklenen üretici kumanda profilleri.
- Xiaomi Mi Box, Fire TV, Samsung, LG ve diğer desteklenen tuş düzenleri.
- Kumandadan özel tuş yakalama.
- Kısa, uzun, çift ve üç kez basma eylemleri.
- İki tuş kombinasyonu eşleştirmeleri.
- Tuş testi ve keycode kontrolü.
- Desteklenen cihazlarda açık/son uygulama ekranı kısayolu.

Eşleştirmeler HayalOS öndeyken uygulanır. Bazı üretici kumandaları belirli tuşları işletim sistemine ayırabilir.

### 09 · Profiller, PIN ve aile kullanımı

- Ana kullanıcı profili.
- Çocuk profili ve izin verilen uygulama listesi.
- Misafir profili ve kişisel geçmişi sınırlı kullanım.
- 4–8 haneli ebeveyn PIN'i.
- PIN'in PBKDF2 tabanlı özet ve salt ile saklanması.

Çocuk profilinde uygulama izinlerini değiştirmek için ebeveyn doğrulaması gerekir. Android'in kendi ebeveyn denetimi veya uygulama içi satın alma güvenlik sistemlerinin yerine geçmez.

### 10 · Wallpaper Center ve Icon Studio

**Wallpaper Center**
- Yerel cihaz görselini arka plan olarak seçme.
- Wikimedia Commons görsel kataloğunu kategorilere göre inceleme.
- Seçilen arka planı önizleme ve uygulama.

**Icon Studio**
- Uygulama listesinde arama.
- Uygulamaya özel simge görseli seçme.
- Özel simge eşleştirmelerini cihazda saklama.

Görsel katalogları internet erişimine bağlıdır. Yerel dosya URI izinleri başka cihaza taşınırken yeniden istenebilir.

### 11 · Performance Lab

Cihaz ve launcher performansını gerçek çalışma zamanı ölçümleriyle izle.

- Sistem RAM kullanımı ve kullanılabilir bellek.
- Launcher heap kullanımı.
- Süreç PSS belleği.
- Düşük RAM cihazı bilgisi.
- İlk uygulamalar görünene kadar geçen süre.
- Tüm uygulamaların yüklenme süresi.
- Ana ekranın hazır olma süresi.
- Normal ve Performans Tasarrufu profilleri.
- Uygulama kartı önbelleğini temizleme ve performans raporu oluşturma.

Ölçümler cihaz modeline, Android sürümüne ve çalışma koşullarına göre değişir; tüm TV'lerde aynı sonuç beklenmemelidir.

### 12 · Güncelleme Merkezi ve yedekleme

**Güncelleme Merkezi**
- GitHub Releases üzerinden sürüm kontrolü.
- Kurulu sürüm, yayın tarihi ve değişiklik notları.
- APK indirme ve Android paket yükleyicisine aktarma.
- Desteklenen içerik katalogları için imza/özet doğrulamalı JSON manifest güncellemesi.

APK kurulumu her zaman Android'in kullanıcı onayına tabidir. Debug ve Release APK imzaları farklıysa mevcut kurulumun üzerine yüklenemeyebilir.

**JSON yedekleme**
- Desteklenen ayar, Dock ve widget yerleşimlerini dışa aktarma.
- Yedek dosyasını seçerek ayarları geri yükleme.
- Bazı medya, katalog ve görsel kaynaklarının hedef cihazda yeniden yüklenmesi.
- Ebeveyn PIN özeti ve tuzunun yedeğe eklenmemesi.

---

## İlk kurulum

1. [GitHub Releases](https://github.com/yataypak/HayalOSLauncher/releases) sayfasından uygun APK'yı indir veya [Actions](https://github.com/yataypak/HayalOSLauncher/actions/workflows/android.yml) bölümündeki başarılı derlemenin artefaktını kullan.
2. APK'yı Android TV/Google TV cihazına aktar ve Android paket yükleyicisinden kur.
3. İlk açılışta istenen bildirim iznini değerlendir.
4. Ayarlar → Sistem → Varsayılan ana ekran üzerinden HayalOS'u HOME uygulaması olarak seç.
5. Ayarlar → Görünüm bölümünden tema ve görünümünü belirle.
6. Ayarlar → Uygulamalar ve Ayarlar → Dock üzerinden favorilerini düzenle.
7. Kullanacağın widget ve modülleri etkinleştir.
8. Bildirim, konum, medya veya erişilebilirlik gibi izinleri yalnızca ilgili özelliği kullanacaksan ver.

[**Adım adım kurulum ve kullanım için tam el kitabını aç →**](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md)

## Kumanda ile gezinme

| Kumanda tuşu | İşlev |
|---|---|
| Yön tuşları | Menü ve kartlar arasında gezinme |
| OK / Enter | Seçili öğeyi açma veya onaylama |
| OK / Enter uzun basma | Desteklenen uygulama/kart seçenekleri |
| MENU | Ana ekranda Kontrol Merkezi'ni açma |
| BACK | Açık menüyü kapatma veya önceki ekrana dönme |
| HOME | Android'de varsayılan HOME uygulaması HayalOS ise ana ekrana dönme |

Tuşların üreticiye göre değişebileceğini unutma. Ayrıntılar için [Kumanda ve Tuş Eşleme](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md#25-kumanda-profilleri-ve-tuş-eşleme) bölümüne bak.


## Ayarlar menüsü: kategori kategori kullanım

Ayarlar ekranında sol kategori listesinden (dar ekranda yatay kategori şeridinden) ilgili başlığı seç. TV'de yön tuşlarıyla kategoriye, ardından sağdaki ayara ilerle; OK/Enter seçer, BACK önceki ekrana döner. Desteklenen tercihler otomatik kaydedilir.

| Ayarlar kategorisi | Burada neler yönetilir? |
|---|---|
| Görünüm | Tema, panel/cam yoğunluğu, odak büyümesi, yazı ölçeği, animasyon ve görünüm ayrıntıları |
| Ana ekran | Ana ekran yerleşimi, saat/tarih ve görünürlük tercihleri |
| Widget'ler | Widget Studio, Namaz ve Kur'an kartları ile ilgili ayarlar |
| Uygulamalar | Uygulama Merkezi, kategori görünümü ve uygulama yönetimi |
| Dock | Yatay/dikey Dock, 1–3 satır, simge boyutu, etiket ve arka plan |
| Akıllı sahneler | Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan görünümler |
| Profiller ve güvenlik | Ana kullanıcı, Çocuk/Misafir profilleri, ebeveyn PIN'i ve cihaz güvenliği |
| Kumanda | Kumanda profili, özel tuş eşleme ve tuş test ekranı |
| Ses ve medya | Ses profilleri, açılış sesi ve medya kontrolleri |
| Bildirimler | HayalOS bildirim görünümü ve bildirim tercihleri |
| İzinler | Bildirim, medya, konum, kesin alarm ve erişim izinleri için yönlendirmeler |
| Güncellemeler | Update Center ve sürüm kontrolü |
| Yedekleme | Desteklenen tercihleri JSON olarak dışa aktarma ve geri yükleme |
| Sistem | Varsayılan HOME, modüller, Performance Lab, kullanım kılavuzu ve sistem bilgisi |
| IPTV / Akış | M3U/Xtream/JSON kaynak yönetimi ve Canlı TV'ye geçiş |
| Oyunlar | Oyun Merkezi ve uyumlu Bluetooth/USB oyun kumandası bilgisi |

**İzin notu:** Bazı satırlar Android'in kendi sistem ayarlarına yönlendirir. Bildirim, erişilebilirlik, kesin alarm, varsayılan HOME ve üreticiye özel TV/HDMI özellikleri Android sürümüne ve cihaz yazılımına bağlıdır; HayalOS bu izinleri kullanıcı onayı olmadan veremez.

## Uyumlu cihazlar ve platform sınırları

| Alan | Bilgi |
|---|---|
| Platform | Android TV, Google TV ve uyumlu Android TV Box |
| Minimum Android | Android 8.0 / API 26 |
| Target SDK | API 34 |
| Uygulama paketi | <code>com.hayalos.launcher</code> |
| Kaynak dalı | <code>4.2.0</code> |
| Kaynak yapılandırmasındaki sürüm | <code>4.4.0</code> |
| Teknoloji | Kotlin, Jetpack Compose, Room, Preferences DataStore, Media3 |

Android bildirim erişimi, kesin alarm, erişilebilirlik, TV Input Manager/HDMI, varsayılan HOME ve Secure ADB davranışları Android sürümüne ve üretici yazılımına bağlıdır. Secure ADB için gereken sistem izni standart uygulama izni değildir; üretici güvenlik ilkeleri doğrudan değişikliği engelleyebilir.

## Belgeler ve destek

| Belge | İçerik |
|---|---|
| [Tam Uygulama Rehberi](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md) | İlk açılıştan her menüye, IPTV kurulumundan sorun gidermeye adım adım açıklamalar |
| [Kısa Kullanım Kılavuzu](docs/KULLANIM-KILAVUZU.md) | Hızlı başvuru |
| [Özellikler ve Modüller](docs/OZELLIKLER-VE-MODULLER.md) | Modüller, teknik kapsam ve izin sınırları |
| [Gerçek ekran görüntüleri](docs/screenshots/) | Kullanıcının paylaştığı uygulama ekranları ve otomatik çekim galerisi |
| [Üçüncü taraf bildirimleri](THIRD_PARTY_NOTICES.md) | Kullanılan veya uyarlanan üçüncü taraf bileşenlerin bildirimleri |
| [GitHub Actions](https://github.com/yataypak/HayalOSLauncher/actions) | Derleme ve test kayıtları |

Bir sorun bildirirken cihaz modeli, Android sürümü, HayalOS sürümü, hangi ekranda olduğunu ve ekrandaki hata mesajını paylaş. PIN, parola, Xtream bilgisi, özel playlist URL'si veya kişisel bildirim içeriğini herkese açık issue'lara ekleme.

## Veri saklama ve gizlilik

- Room; uygulama kullanım kayıtları ve akış önbelleği için kullanılır.
- Preferences DataStore; genel ayarlar ve desteklenen tema/yerleşim tercihleri için kullanılır.
- Bazı eski veya özel modül tercihleri için SharedPreferences erişimi sürmektedir; tüm ayarlar tek depoya taşınmış değildir.
- Xtream kullanıcı bilgileri Android Keystore ile şifrelenerek saklanır.
- Bildirim erişimi, erişilebilirlik ve bilinmeyen kaynaktan APK yükleme gibi özel izinler Android tarafından kullanıcı onayıyla yönetilir.
- IPTV akışları ve medya listeleri kullanıcı tarafından eklenir; HayalOS yayın sağlayıcısı değildir.

## Derleme

Yerel derleme için JDK 17, Android SDK 35 ve Gradle 8.9 gerekir.

    gradle assembleDebug

GitHub Actions, <code>4.2.0</code> dalındaki güncellemelerde debug APK derlemesini çalıştırır. Kalıcı Release imzası için depo sırlarının yapılandırılmış olması gerekir. Başarılı derlemelerde ilgili APK'lar Actions artefaktı olarak saklanır.

**Not:** Kaynak dalının adı <code>4.2.0</code>, uygulama içindeki <code>versionName</code> değerinin de <code>4.2.0</code> olduğu anlamına gelmez. Yukarıdaki sürüm alanları birbirinden ayrı tutulmuştur.

---

<div align="center">

**HAYALOS · Televizyonunda kendi düzenin.**

[Kaynak kodu](https://github.com/yataypak/HayalOSLauncher/tree/4.2.0) ·
[APK sürümleri](https://github.com/yataypak/HayalOSLauncher/releases) ·
[Tam kullanım rehberi](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md)

</div>
