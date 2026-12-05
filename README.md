<div align="center">

# HAYALOS
### Android TV · Google TV · Android TV Box için kişiselleştirilebilir ana ekran

**Uygulamalarını, medya kaynaklarını, günlük araçlarını ve TV ayarlarını tek bir kumanda odaklı arayüzde topla.**

[**Tam Kullanım Rehberi**](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md) ·
[**Sürümler ve APK**](https://github.com/yataypak/HayalOSLauncher/releases) ·
[**Derleme ve testler**](https://github.com/yataypak/HayalOSLauncher/actions)

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin)
![Compose](https://img.shields.io/badge/Arayüz-Jetpack%20Compose-4285F4)
![Kaynak dalı](https://img.shields.io/badge/kaynak%20dalı-4.2.0-1F6FEB)
![Uygulama sürümü](https://img.shields.io/badge/uygulama%20sürümü-4.4.0-8A63D2)

</div>

---

## HayalOS nedir?

HayalOS, Android TV, Google TV ve uyumlu TV Box cihazlarında varsayılan ana ekranın yerine kullanılabilen bir launcher'dır. Ana ekranı, uygulama listesini, favorileri, IPTV/akış kaynaklarını, widget alanlarını ve cihaz araçlarını tek arayüzde birleştirir. Tasarım büyük ekran, yatay kullanım ve uzaktan kumanda odağıyla hazırlanmıştır.

> **Görseller hakkında:** Aşağıdaki ekran görüntüleri, HayalOS'un gerçek debug APK'sının Android TV profilli 1080p emülatörde çalıştırılmasıyla alınmıştır. Başka launcher'lardan alınmış örnek veya tasarım maketi değildir. Temiz test cihazında bazı listeler boş ya da az içerikli görünebilir.

## Gerçek uygulama ekranları

### Ana ekran

<img src="docs/screenshots/tv-emulator/05-ana-ekran.webp" alt="HayalOS gerçek ana ekran görünümü" width="100%">

Ana ekran; sol gezinme alanı, üst durum ve kısayol bölümü, seçili içerik alanı ve uygulama raflarıyla TV ekranına göre düzenlenir. Görsel, temiz test ortamındaki gerçek uygulama görünümüdür; içerik sağlayıcısı veya kullanıcı uygulamaları eklenmediği için örnek içerik sınırlıdır.

### Kontrol Merkezi

<img src="docs/screenshots/tv-emulator/02-kontrol-merkezi.webp" alt="HayalOS gerçek Kontrol Merkezi" width="100%">

Kontrol Merkezi, ana ekrandan hızlı ayarlara ve uygulama ayarlarına geçiş için kullanılır. Panelde görünen seçenekler cihazın Android sürümüne ve desteklediği sistem özelliklerine göre değişebilir.

### Ayarlar ve görünüm

<img src="docs/screenshots/tv-emulator/03-ayarlar-genel.webp" alt="HayalOS Ayarlar ekranı" width="100%">

<img src="docs/screenshots/tv-emulator/04-gorunum.webp" alt="HayalOS Görünüm ayarları" width="100%">

Ayarlar ekranı kategori gezinmesini ve ilgili seçenekleri bir arada sunar. Görünüm bölümünde tema ve arayüz tercihleri yönetilir.

### Ana ekran tercihleri

<img src="docs/screenshots/tv-emulator/05-ana-ekran.webp" alt="HayalOS ana ekran ayarları" width="100%">

Ana ekran kategorisindeki seçenekler; saat, tarih ve ana ekran davranışları gibi tercihler içindir. Bu ekran görüntüsü, gerçek ayarlar arayüzünden alınmıştır.

### Uygulama Merkezi ve favoriler

<img src="docs/screenshots/tv-emulator/35-uygulama-merkezi.webp" alt="HayalOS gerçek Uygulama Merkezi" width="100%">

Uygulama Merkezi, cihazda Android tarafından listelenebilir durumdaki uygulamaları gösterir. Temiz emülatörde az sayıda uygulama bulunması nedeniyle ekrandaki liste sınırlıdır.

<img src="docs/screenshots/tv-emulator/36-favoriler.webp" alt="HayalOS Favoriler ekranı" width="100%">

Favoriler alanı, sık kullanılan uygulamalara hızlı erişim içindir. Henüz favori eklenmemiş temiz kurulumda boş görünmesi normaldir.

## Öne çıkan özellikler

### 1. TV ana ekranı ve temalar

- TV ekranına uygun yatay yerleşim ve kumandayla odaklanma.
- Üç ana tema: **CINEMA**, **AURORA** ve **MOSAIC**.
- Temalara göre farklı renk vurguları, kart köşeleri ve Dock karakteri.
- Ana ekran kartlarında desteklenen görünüm ve yerleşim tercihleri.
- Animasyon ve odak davranışları için görünüm seçenekleri.

**Tema sayısı notu:** Kaynak kodundaki güncel ana tema kataloğu üç temadan oluşur. Eski README metinlerinde geçen 24 tema listesi güncel kaynak koduyla uyuşmadığı için kaldırılmıştır.

### 2. Uygulama Merkezi, favoriler ve Dock

- Kurulu uygulamaları tek ekranda görüntüleme.
- Uygulama kategorileri ve desteklenen filtreler.
- Favori uygulamalara hızlı erişim.
- Uygulama kartı menüsü ve Android uygulama bilgisi/kaldırma akışına geçiş.
- Dock görünümü ve ana ekran kısayolları.

Uygulama listesi Android'in paket görünürlüğü ve cihazda kurulu uygulamalarla sınırlıdır.

### 3. Widget ve bilgi kartları

- Saat ve tarih gösterimi.
- Hava durumu ve desteklenen çevrim içi bilgi kartları.
- Namaz vakitleri ve Kur'an modülleri.
- Haber, spor, döviz ve diğer bilgi modülleri için desteklenen kart alanları.
- Desteklenen kartlarda görünüm ve yerleşim düzenleme.

Çevrim içi kartların içeriği internet bağlantısına, seçilen kaynağa ve ilgili modülün etkin olmasına bağlıdır. Her kart her cihazda varsayılan olarak etkin olmayabilir.

### 4. IPTV / Akış Merkezi

- Kullanıcının sağladığı M3U/M3U8 listeleri.
- Xtream Codes bağlantı bilgileri.
- Yerel dosyadan veya URL üzerinden kaynak ekleme seçenekleri.
- Desteklenen kaynaklarda canlı yayın, film ve dizi grupları.
- EPG/XMLTV verisi ve oynatıcı iz/kalite seçenekleri.
- Media3 tabanlı oynatma altyapısı.

**Önemli:** HayalOS kanal, film, dizi, abonelik veya yayın bağlantısı sağlamaz. Yalnızca erişim hakkına sahip olduğun kaynakları ekle. Yayının oynatılabilirliği kaynak biçimine, codec'e, DRM'e ve ağ koşullarına bağlıdır.

### 5. Oyun Merkezi

HayalOS içinde dört yerel oyun bulunur:

| Oyun | Oyuncu | Kısa açıklama |
|---|---:|---|
| 2048 | 1 | Sayıları birleştirerek hedefe ulaş |
| XOX Arena | 2 | Aynı cihazda sırayla X-O oyna |
| Dört Sırada | 2 | Dört taşı yatay, dikey veya çapraz sırala |
| Hafıza Kartları | 1 | Eşleşen kart çiftlerini bul |

Oyunlar kumanda veya dokunmatik ekranla oynanabilir. İki oyunculu oyunlar aynı cihazda sırayla oynanır; çevrim içi çok oyunculu servis değildir.

### 6. Kumanda ve gezinme

| Tuş | Genel davranış |
|---|---|
| Yön tuşları | Odak ve menüler arasında gezinme |
| OK / Enter | Seçme ve onaylama |
| OK / Enter uzun basma | Desteklenen kart/uygulama seçenekleri |
| MENU | Desteklenen ekranda Kontrol Merkezi |
| BACK | Önceki ekrana veya menüye dönme |
| HOME | Android'de varsayılan HOME uygulaması HayalOS ise ana ekrana dönme |

Üretici kumandaları bazı tuşları sistem düzeyinde ayırabilir. Tuş eşleme ve erişilebilirlik özellikleri cihazın Android sürümü ve izinlerine bağlıdır.

### 7. Performans ve sistem araçları

- Performans bilgilerini gösteren Performance Lab alanı.
- RAM ve uygulama süreci ölçümleri.
- Başlangıç ve uygulama yükleme sürelerini izlemeye yönelik ölçümler.
- Normal ve performans tasarrufu tercihleri.
- Güncelleme ve yedekleme araçları.

Ölçümler cihaz donanımı, Android sürümü ve arka plan yüküne göre değişir. Android'in sistem düzeyinde koruduğu ayarlar launcher tarafından izinsiz değiştirilemez.

## Kurulum

1. [Releases](https://github.com/yataypak/HayalOSLauncher/releases) sayfasından uygun APK'yı indir. Test derlemeleri için [GitHub Actions](https://github.com/yataypak/HayalOSLauncher/actions) artefaktları da kullanılabilir.
2. APK'yı TV cihazına aktar ve Android paket yükleyicisiyle kur.
3. Ayarlar → Varsayılan uygulamalar / Ana ekran bölümünden HayalOS'u varsayılan HOME uygulaması olarak seç.
4. Görünüm, uygulamalar, favoriler ve desteklenen widget seçeneklerini düzenle.
5. IPTV kullanacaksan yalnızca kendi yasal yayın kaynağını ekle.

## Cihaz ve sürüm bilgileri

| Alan | Güncel kaynak yapılandırması |
|---|---|
| Platform | Android TV, Google TV ve uyumlu Android TV Box |
| Minimum Android | Android 8.0 (API 26) |
| Target SDK | API 34 |
| Compile SDK | 35 |
| Uygulama paket adı | `com.hayalos.launcher` |
| Kaynak dalı | `4.2.0` |
| Kaynakta tanımlı versionName | `4.4.0` |
| UI | Kotlin + Jetpack Compose |
| Yerel veri | Room ve Preferences DataStore; bazı eski modül ayarları ayrı saklama alanı kullanabilir |
| Medya | AndroidX Media3 |

Kaynak dalı adı ile uygulamanın `versionName` değeri farklı kavramlardır. APK'nın gerçek sürümünü cihazdaki Uygulama Bilgisi ekranından veya APK meta verisinden kontrol et.

## Belgeler

- [Tam Uygulama Rehberi](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md) — kurulum, ekranlar, özellikler ve kullanım.
- [Kısa Kullanım Kılavuzu](docs/KULLANIM-KILAVUZU.md) — hızlı başvuru.
- [Özellikler ve Modüller](docs/OZELLIKLER-VE-MODULLER.md) — modül kapsamı ve teknik notlar.
- [Ekran görüntüsü galerisi](docs/screenshots/) — uygulamadan alınan gerçek ekran dosyaları.
- [Üçüncü taraf bildirimleri](THIRD_PARTY_NOTICES.md) — kullanılan bileşenlerin bildirimleri.
- [Derleme ve test kayıtları](https://github.com/yataypak/HayalOSLauncher/actions).

## Gizlilik ve izinler

HayalOS'un bazı işlevleri bildirim, konum, medya, kesin alarm veya erişilebilirlik izinlerine ihtiyaç duyabilir. Bu izinler Android sistem ekranlarında kullanıcı tarafından verilir. İzin istemek, iznin otomatik verildiği anlamına gelmez. IPTV hesap bilgileri ve özel kaynak URL'leri herkese açık hata kayıtlarında paylaşılmamalıdır.

## Derleme

Kaynak kodunu klonladıktan sonra JDK 17 ve Android SDK ile debug APK üretilebilir:

```bash
git clone https://github.com/yataypak/HayalOSLauncher.git
cd HayalOSLauncher
./gradlew assembleDebug
```

---

<div align="center">

**HAYALOS · TV deneyimini kendi düzenine göre şekillendir.**

[Kaynak kodu](https://github.com/yataypak/HayalOSLauncher/tree/4.2.0) ·
[APK sürümleri](https://github.com/yataypak/HayalOSLauncher/releases) ·
[Tam rehber](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md)

</div>
