# HAYALOS — Android TV / Google TV Launcher

HayalOS, Android TV, Google TV ve TV Box cihazları için kumanda odaklı bir ana ekran uygulamasıdır.

- Kotlin + Jetpack Compose
- Minimum Android sürümü: API 26
- Paket: `com.hayalos.launcher`
- Geliştirme dalı: `4.2.0`


## Uygulama rehberi ve ekran galerisi

**[HAYALOS TAM UYGULAMA REHBERİ](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md)** — APK indirme/yükleme, ilk açılış, HOME varsayılanı, ana ekranın bölümleri, 16 ayar kategorisi, uygulama yönetimi, widget, dock, kumanda, profil, izinler, IPTV kaynak kurulumu ve oynatıcı kullanımı dahil 37 bölümlük adım adım el kitabı.

**Diğer belgeler:**
- [Özellikler ve Modüller Rehberi](docs/OZELLIKLER-VE-MODULLER.md) — teknik kapsam, modül listesi ve uyumluluk sınırları.
- [Kısa Kullanım Kılavuzu](docs/KULLANIM-KILAVUZU.md) — hızlı başvuru.
- [Gerçek uygulama ekranları](docs/screenshots/) — kullanıcı cihazından gönderilmiş ekranlar ve Android TV emülatöründen otomatik yakalanan gerçek uygulama ekranları.

## Kullanım kılavuzu ve gerçek uygulama ekranları

**[HayalOS Tam Uygulama Rehberi](docs/HAYALOS-TAM-UYGULAMA-REHBERI.md)** — uygulamayı ilk açan kullanıcı için adım adım kullanım ve gerçek ekran açıklamaları.

Aşağıdaki görseller HayalOS uygulamasının gerçek kullanım ekranlarından alınmıştır.

| IPTV / Canlı TV | Güncelleme Merkezi |
|---|---|
| ![HayalOS IPTV / Canlı TV](docs/screenshots/iptv-canli-tv.webp) | ![HayalOS Güncelleme Merkezi](docs/screenshots/guncelleme-merkezi.webp) |

Uygulama içi yol: **Ayarlar → Sistem → HayalOS kullanım kılavuzu**.

## Tema sistemi

HayalOS; kozmik, OLED, neon, cam, sinematik, minimalist, yayın merkezi ve yaşam paneli yaklaşımlarını içeren 24 tema seçeneği (Studio dahil) sunar. Temalar yalnızca renk değiştirmez; kendi ana ekran yerleşimlerini, kart biçimlerini, saat sunumlarını ve dock düzenlerini kullanır.

Öne çıkan temalar: Cosmic Infinity, Obsidian Luxury, Cyber Dimension, Quantum Glass, Nebula, Aurora, Sunset Drift, Midnight Ocean, Crimson Forge, Sakura, Horizon One, Atlas Living, Zen Sanctuary, Cinema Immersion, Vatan & Miras, Apple TV Experience, webOS Cinema, Google TV Style, Fire TV Style, Samsung Tizen Style, Nova Prime, Aether Glass ve Noir Luxe.

**Orbit/dairesel gezinme özelliği kaldırılmıştır.** Menü, ayarlar, kayıtlı tercihler ve uygulama kaynak kodundaki Orbit bileşenleri temizlenmiştir.

## Ana özellikler

- Uygulama merkezi: arama, kategoriler, favoriler, son kullanılanlar, gizleme, özel adlandırma ve uygulama menüsü.
- Dock: yatay/dikey yön, tek/çift satır, simge ölçeği, aralık, etiket ve arka plan saydamlığı.
- Widget Studio: widget ekleme/kaldırma, sıralama, genişlik/yükseklik, kart biçimi, renk ve yüzey ayarları.
- Saat ve tarih: 12/24 saat biçimi ve tarih görünürlüğü.
- Hava durumu: seçilen şehir için Open-Meteo verileri; widget dikey büyütüldüğünde beş günlük tahmin ve günlük en yüksek/en düşük sıcaklıklar.
- Namaz vakitleri: şehir seçimi, günlük/haftalık/aylık görünüm, ezan hatırlatması ve farklı müezzin sesleri. İnternet verisi alınamazsa yerel hesaplama yedeği kullanılır; alarmlar yeniden başlatma, saat dilimi/saat değişikliği ve uygulama güncellemesi sonrasında yeniden kurulur.
- Kur'an widget'ı ve okuyucu: Arapça ayetler, Türkçe Diyanet meali, sûre seçimi ve Mishary Alafasy kıraati.
- Namaz ve Kur'an widget'ları dikey olarak büyütüldüğünde okunabilir liste görünümüne geçer; kompakt boyutta normal kart görünümünü korur.
- Haber, spor ve döviz widget'ları kompakt görünümde kayan akış, dikey genişletilmiş görünümde içerik listesi sunar.
- Medya merkezi: MediaSession üzerinden oynat/duraklat, önceki/sonraki ve albüm görseli.
- IPTV / Akış Merkezi: M3U/M3U8 adresi, cihazdan yerel playlist dosyası veya Xtream Codes API bilgileri; Canlı TV, film, dizi ve bölüm listeleri; arama, kategori filtreleri, favoriler ve Media3/HLS oynatıcı. Xtream kimlik bilgileri Android Keystore ile şifrelenir. HayalOS kanal/abonelik sunmaz; yalnızca kullanıcının eklediği yetkili kaynakları oynatır.
- Bildirim merkezi: Android Notification Listener erişimiyle bildirimleri görüntüleme.
- Akıllı sahneler: Sinema, Oyun, Gece, Minimal, Tasarruf ve Varsayılan.
- Icon Studio: uygulama başına özel simge görseli.
- Wallpaper Center: cihazdan görsel seçme veya Wikimedia Commons görsellerini kullanma.
- Profiller: ana kullanıcı, çocuk ve misafir; ebeveyn PIN'i PBKDF2-HMAC-SHA256 ve salt ile saklanır.
- Kumanda eşleme: cihaz profilleri, özel tuş yakalama, kısa/uzun/çift basma ve iki tuş kombinasyonları.
- TV/HDMI: Android TV Input Manager tarafından sağlanan girişleri listeleme; cihaz üreticisi izin verirse uygulama içi önizleme.
- Secure ADB: durum görüntüleme ve yalnızca gerekli sistem izni verilmiş cihazlarda açma/kapatma.
- Performance Lab: RAM, launcher heap ve ölçülebilen açılış süreleri; tasarruf profili ve rapor.
- JSON yedekleme/geri yükleme: SharedPreferences ve Preferences DataStore ayarları, tema başına dock yönü ve widget yerleşimleri, namaz/ezan tercihleri, özel akış kaynakları, güncelleme bildirim tercihleri ve dock görünüm ayarları (stil, simge boyutu/aralığı, etiketler, arka plan saydamlığı) Icon Studio eşleştirmeleri, son medya/devam bilgisi ve uzaktan içerik paketlerinin manifest sürümü taşınır; geri yüklemede yerel katalog dosyaları cihazda yeniden indirilir; ebeveyn PIN özeti ve tuzu yedeğe dahil edilmez. Özel simgelerin kaynak görsel URI izinleri farklı cihazlarda yeniden istenebilir.

## Ayarlar kategorileri

Ayarlar menüsü şu bölümlere ayrılmıştır:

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

Saat/tarih, sistem istatistikleri ve akış yenileme gibi kontroller ilgili ana kategoriye taşınmıştır. Yinelenen kontroller Widget Studio'dan kaldırılmıştır.

## Güncelleme sistemi

- Update Center, GitHub Releases üzerinden uygulamanın sürümünü ve APK varlıklarını kontrol eder.
- WorkManager çevrimiçi olduğunda başlangıç kontrolü ve en az 15 dakikalık periyodik kontrol planlar. Android zamanlama koşulları nedeniyle bildirim tam saniyesinde garanti edilmez.
- Yeni sürüm bildirimi için Android bildirim izni gerekir.
- APK kurulumu Android paket yükleyicisinin kullanıcı onayıyla yapılır.
- İmzalı APK güncellemelerine ek olarak sürümlü JSON içerik manifesti desteklenir. İçerik dosyaları boyut, izinli GitHub adresi ve SHA-256 ile doğrulanır; dosyalar geçici alana indirilip atomik olarak etkinleştirilir. Şu anda Wallpaper Center kategori kataloğu bu sistemden güncellenir; çalıştırılabilir kod yine APK güncellemesiyle gelir.

## Veri ve güvenlik

- Room; uygulama kullanım verileri ve akış önbelleği için kullanılır.
- Preferences DataStore; ayarlar, tema başına düzen ve eski SharedPreferences verilerinin geçişi için kullanılır. Favoriler, gizli uygulamalar, özel uygulama adları, dock sırası ve kullanım sayaçları bu geçişten korunur; eski sürümde taşınmış kayıtlar SharedPreferences/Room'a geri alınır. Ebeveyn PIN hash/salt ve Wallpaper Center URI anahtarları DataStore geçişinden hariç tutulur; önceki sürümlerde taşınmış olabilecek değerler güvenli biçimde eski depolarına geri alınır.
- Widget Studio'nun tüm özel görünüm anahtarları DataStore'a taşınana kadar eski widget tercih deposu korunur; önceki sürümde DataStore'a taşınmış boyut, görünürlük, renk, şekil ve yüzey değerleri de geri okunur.
- Bazı modüllerde SharedPreferences erişimi halen bulunduğundan tam geçiş ve migration testleri devam etmektedir.
- Bildirim dinleme, bildirim gönderme, tam zamanlı alarm, bilinmeyen kaynaklardan APK yükleme ve Secure ADB gibi özellikler Android sürümüne ve kullanıcı/üretici izinlerine bağlıdır.
- HDMI kaynağını sistem genelinde değiştirmek tüm cihazlarda açık Android API'siyle garanti edilmez; desteklenmeyen cihazlarda üretici TV ayarlarına yönlendirilir.

## Son güncellemeler

- Orbit özelliği ve artık kullanılmayan ayar/model kayıtları kaldırıldı.
- Saat biçimi ve tarih gösterimi Ana ekran kategorisine taşındı.
- Sistem istatistikleri ve haber/spor/döviz yenileme aralığı Widget'ler kategorisine taşındı; Widget Studio'daki yinelenen kontroller kaldırıldı.
- Dikey büyütülen haber, spor ve döviz kartlarına liste görünümü eklendi.
- Genişletilmiş günlük namaz görünümünde vakitler dikey liste halinde gösterilir.
- Kur'an okuyucusunda ses akışı hataları yakalanır; oynatma durumu sıfırlanır ve yeniden deneme için hata bilgisi gösterilir.
- Namaz alarmları uygulama güncellemesinden sonra da otomatik yeniden planlanır.
- Dikey büyütülen hava durumu widget'ına beş günlük tahmin ve en yüksek/en düşük sıcaklıklar eklendi.
- Haber, spor ve döviz akışlarında yenileme boş sonuç döndürürse son geçerli önbellek korunur; kompakt kartta önbellek durumu belirtilir.
- JSON yedekleme/geri yükleme DataStore (tamsayı, uzun sayı ve ondalık değerler dahil), namaz/ezan, özel akış kaynakları, güncelleme bildirim tercihleri, dock görünüm ayarları, Icon Studio eşleştirmeleri ve uzaktan içerik manifest sürümünü kapsar; geri yükleme sonrası katalog kontrolü yeniden başlatılır; favoriler, gizli uygulamalar, özel adlar, dock sırası ve kullanım geçmişi Room'a da geri yazılır.
- Ebeveyn PIN hash/salt verileri DataStore migration kapsamı dışında bırakıldı; daha önce taşınmış PIN kayıtları için geri kazanım eklendi ve tüm yedekleme yollarında PIN alanları filtrelendi.
- Widget Studio tercihlerinin eksik migration nedeniyle kaybolmaması için widget düzen deposunun temizlenmesi ertelendi; daha önce taşınan tüm görünüm anahtarları için geriye dönük okuma ve sıfırlamada eski anahtarları temizleme eklendi.
- Favori, gizli uygulama, özel ad, dock ve kullanım geçmişi verileri DataStore migration kapsamından çıkarıldı; önceki sürümlerde taşınmış verileri SharedPreferences ve Room'a geri alma eklendi.
- Remote Content Updates: uygulama açılışında 6 saatte bir kontrol, Update Center'da elle kontrol ve SHA-256 doğrulamalı JSON katalog indirme.

## Derleme

GitHub Actions, `4.2.0` dalındaki güncellemelerde Android APK derlemesini çalıştırır. Başarılı çalışmalarda debug ve yapılandırılmışsa imzalı release APK artefaktları üretilir.

Yerel derleme için JDK 17, Android SDK 35 ve Gradle 8.9 kullanılır:

```bash
gradle assembleDebug
```
