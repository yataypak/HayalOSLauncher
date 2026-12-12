# HayalOS Launcher — Proje Takip Dosyası

> Bu dosya, sohbetler arasında çalışmanın devam etmesi için ana proje kaydıdır.
> Hedef dal: `4.2.0`
> Kural: Kullanıcı açıkça istemedikçe mevcut tema, ana sayfa düzeni ve onaylanmış görsel tasarım değiştirilmez.
> Her görev kod, derleme ve mümkün olduğunda gerçek cihaz testiyle doğrulanmadan "Tamamlandı" sayılmaz.

## Çalışma protokolü
1. Yeni oturumda önce bu dosyayı ve hedef dalın son commit'ini oku.
2. "Şu anki sıra" bölümündeki ilk açık görevden devam et.
3. Her görev sonunda durum, commit ve build bilgisini güncelle.
4. Gereksiz yere eşzamanlı Actions derlemeleri başlatma.
5. Derleme başarısı ile gerçek cihaz testini ayrı kaydet.
6. Kullanıcı "Devam et" dediğinde sıradaki açık göreve geç; tamamlanan işi tekrarlama.

## Durum anahtarı
- [ ] Bekliyor
- [x] Kod denetimi/değişikliği tamamlandı (cihaz testi ayrıca belirtilir)
- [!] Hata veya engel
- [~] Üzerinde çalışılıyor

## Son kullanıcı isteği — Canlı TV / IPTV sisteminin kaldırılması

- [x] Ana gezinme ve ekran yönlendirmelerinden Canlı TV/IPTV bağlantılarını kaldır.
- [x] IPTV sayfası, oynatıcılar, kaynak katalogları, EPG ve IPTV'ye özel Kotlin dosyalarını sil.
- [x] Ayarlar içindeki IPTV kategorisini ve IPTV tercih kontrollerini kaldır.
- [x] Ana ekrandaki IPTV kanal kataloğu/kanal rafı bağlantısını kaldır.
- [x] IPTV'ye ait Media3 oynatıcı bağımlılıklarını kaldır; diğer medya oturumu özelliklerini koru.
- [x] Güncelleme sonrası ilk açılışta eski M3U/Xtream kaynak kayıtlarını, şifreli kimlik bilgilerini, IPTV tercihlerini, favorileri, eklenti depo kayıtlarını ve eski Android Keystore anahtarını temizle.
- [x] Kullanım rehberleri, README ve uygulama yardımındaki IPTV yönergelerini temizle.
- [x] Android TV Provider medya kartları, HayApps, HayGame, HayStore, tema, logo ve güncelleme altyapısını koru.
- [x] Debug ve imzalı Release APK derlemeleri başarılı; kalıcı imza sertifikası, paket adı, SDK metaverisi ve APK hizalama kontrolleri doğrulandı.
  - Actions Run: https://github.com/yataypak/HayalOSLauncher/actions/runs/49037004356
  - Release: https://github.com/yataypak/HayalOSLauncher/releases/tag/v4.4.0-ci.2574
  - PR #14 birleştirildi: https://github.com/yataypak/HayalOSLauncher/pull/14
  - Birleştirme commit'i: `b2aff47460fcdd7612a9d66368580d83c519f4d0`
  - Gerçek cihazda son kullanıcı kurulumu henüz yapılmadı.

## Şu anki sıra

**Aşama 1 — Ana sayfa ve genel arayüz denetimi**

- [x] Ana sayfa üst menüsündeki "Ara / SU" kısayollarını ayır.
  - Dosya: `app/src/main/java/com/hayalos/launcher/TvHome.kt`
  - Commit: `c786d2ce5457cf389a08f90bf4d91d823e3d441d`
  - Ara -> `search`, SU -> `su`.
- [x] Build #2358 doğrulandı: Debug ve imzalı Release APK adımları başarılı; release sertifika doğrulaması ve APK yayınlama adımları başarılı.
  - Run ID: `48864849299`
  - https://github.com/yataypak/HayalOSLauncher/actions/runs/48864849299
  - Gerçek cihaz kurulum testi henüz yapılmadı.
- [x] Üst durum araçlarını kod üzerinden denetle:
  - Hava durumu: Open-Meteo canlı API, şehir ayarına bağlı.
  - Döviz: Frankfurter ana kaynak; ER-API yedek kaynak.
  - Altın ve Bitcoin: gold-api üzerinden; Market Merkezi sekmelerinde gösteriliyor.
  - Namaz: PrayerPrefs şehir tercihi ve Prayer hesaplaması.
  - Saat: yerel cihaz saati.
  - Wi-Fi/Bluetooth: durum göstergeleri ve Android sistem ayarlarına yönlendirme.
  - Ses: hızlı ayarlarda AudioManager ile ses seviyesi/sessize alma.
  - Bildirim: HayalNotificationListener ve bildirim ekranı.
  - Not: Market Merkezi açıldığında ayrıca anlık piyasa verisi alıyor; üst çubuk döviz akışı periyodik feed kullanıyor.
- [x] Hızlı ayarlar ve bildirim ekranının hedeflerini kod üzerinden denetle. Wi-Fi/Bluetooth yönetimi sistem ayarlarına gider; ses seviyesi uygulama içinden ayarlanır.
- [ ] TV/telefon üzerinde üst menü, durum araçları, hızlı ayarlar ve bildirim paneli için gerçek cihaz testi.
  - Commit: `58acf0b51bf32111ec7263a32b8589f59f93fb25`
  - Build #2360: Run ID `48874884412`, Debug + imzalı Release + imza sertifikası doğrulama + APK yayınlama başarılı.
- [~] Afiş, film, dizi ve Devam Et kartlarının kaynak ve gerçek veri davranışını denetle.
  - GitHub örnek incelemesi: Lite Home Launcher, TMDB + Stremio Cinemeta metadata ve ayrı görsel önbelleği kullanıyor: https://github.com/madeinusmate/android-tv-lite-launcher
  - Stremio katalog modeli: içerik başlığı/türü/poster URL'si metadata kaydından geliyor: https://github.com/Stremio/stremio-addon-guide/blob/master/docs/step3.md
  - HayalOS poster çözümü güncellendi: önce Cinemeta'da film/dizi türüne göre arama, sonra iTunes yedeği; daha sıkı başlık eşleşmesi; olumlu afiş 30 gün, başarısız arama 6 saat önbellekleniyor.
  - Poster aramaları aynı anda yürütülüyor; mevcut tema ve kart yerleşimi değiştirilmedi.
  - Kod commitleri: 515e9d232c54127cd7aec38bb56d90eb9b422956, 9e47226ae7184be9ee1b1e7f8db91596da342263, 57997ebc9c6e269de6426890430ba5db7e9fb516, 44d08824ceee5331ebc07111a81f44e9b2e0a526.
  - Build #2363: Run ID 48875360961, önceki poster kodu için derleme devam ediyor.
  - Build #2364: Run ID 48875398156, eşzamanlı poster yükleme güncellemesini içeren ara commit için derleme devam ediyor.
  - Build #2365: Run ID 48875529832, poster kodu derlemesi devam ediyor.
- [x] Devam Et TV Provider kartları için doğrudan içerik bağlantısı düzeltildi: varsa `intentUri` açılıyor, açılamazsa uygulama paketi yedeği kullanılıyor.
  - Dosya: `app/src/main/java/com/hayalos/launcher/TvHome.kt`
  - Commit: `c5231ff11e60912f44f8547955de1dce611444ac`
  - Build #2359: Run ID `48874026539`, son kontrol `in_progress`.
  - Gerçek cihaz testi bekliyor.
- [~] Uygulama içi Güncelle butonunun indirme/kurulum akışını düzelt.
  - Kök neden 1: İmzalı Release güncellemeleri ayrı `ci` kanalında ve GitHub Releases API'nin ilk 100 kaydı yalnızca daha yeni `debug` yayınlarından oluşabiliyor. Tek sayfa sorgusu, 4.4.0-ci.1839 gibi Release kurulumlarının daha yeni imzalı sürümü bulmasını engelliyordu.
  - Düzeltme: `HayalUpdateManager.requestCatalog` artık kurulu paketin kanalını belirliyor ve o kanala ait en yeni yayın sayfasını bulana kadar sayfalı Releases API sorgusu yapıyor. Mevcut imza/SHA-256 doğrulaması korunuyor.
  - Kök neden 2: Güncelleme APK'sı `cacheDir/hayalos-updates/` içine indiriliyor; FileProvider yalnızca `cacheDir/updater/` yolunu açıyordu. Bu nedenle Android kurulum ekranına APK URI'si verilirken dosya sağlayıcı erişim hatası oluşabiliyordu.
  - Düzeltme: `updater_file_paths.xml` içine `hayalos-updates/` cache yolu eklendi.
  - Gerçek GitHub doğrulaması: `v4.4.0-ci.2359` imzalı Release yayını sayfa 2'de bulundu; APK varlığı `HayalOS-4.4.0-ci.2359.apk`, SHA-256 mevcut.
  - Commitler: `0c4ce508d4693d2c7fb4f2aa5ed3d5fa8bbf6671`, `31b0ee1cc22482d3069471eafc1d2e3327191ab5`, `2209f0f5ec5ee0823b82c020b9430544bb5aec11`, `ab89e16ef6513ccca781f9091766218d5628a539`.
  - Build #2368: Run ID `48876165869`, son FileProvider düzeltmesiyle derleme devam ediyor; TV cihazında uygulama içi kurulum testi bekliyor.

- [ ] Dock, uygulama kısayolları ve D-pad odak sırasını denetle.
- [ ] Taşma, kırpılma, yanlış hizalama, okunabilirlik ve ekran boyutu sorunlarını düzelt.
- [ ] Ana sayfa denetimi tamamlanınca Ayarlar aşamasına geç.

## Aşamalar ve görev havuzu

### 1. Ana sayfa ve genel arayüz
Durum: Kod denetimi sürüyor; cihaz testi bekliyor.
- [x] Üst menü hedefleri ve Ara/SU ayrımı
- [x] Saat, hava durumu, döviz, altın/Bitcoin, namaz, hızlı ayarlar ve bildirim akışlarının kod denetimi
- [ ] Ara ekranının arama kapsamını değerlendir (şu an kurulu uygulamaları arıyor)
- [~] Afişler ve medya içerik kartları — Cinemeta + iTunes tür bazlı afiş eşleştirmesi eklendi; Build #2363 bekliyor.
- [~] Film / Dizi / Kanal / Devam Et alanları
- [ ] Uygulama kısayolları ve dock
- [ ] Tema bütünlüğü, boşluklar, hizalama ve tipografi
- [ ] Kumanda odak sırası ve dokunmatik hareketler
- [ ] TV, telefon, tablet ve TV Box ekran uyumu
- [ ] Gerçek cihaz doğrulaması

**Medya kaynağı denetim notu:** Ana sayfa gerçek Android TV Provider kayıtlarını (READ_TV_LISTINGS izni varsa), aktif medya oturumlarını/bildirimlerini  kullanıyor. Desteklemeyen uygulamaların özel katalogları kendiliğinden okunamaz; boş veriler uydurulmamalı. Eksik posterler için Cinemeta tür bazlı metadata araması, iTunes yedeği ve yerel önbellek kullanılıyor. Bu sınırları ve gerçek kart davranışını doğrula.

### 2. Ayarlar bölümü
Durum: Bekliyor.
- [ ] Genel ayarlar ve gezinme
- [ ] Tema, arka plan ve görünüm
- [ ] Simge boyutu ve yerleşim
- [ ] Animasyon ve geçiş ayarları
- [ ] Performans, RAM ve önbellek
- [ ] Uygulama yönetimi ve izinler
- [ ] Bildirim, ses ve görüntü ayarları
- [ ] Yedekleme / geri yükleme
- [ ] Güncelleme ve sürüm bilgisi
- [ ] Her kontrolün gerçekten ayarı değiştirdiğini doğrula

### 4. HayStore
Durum: Güvenlik ve katalog kodu güncellendi; gerçek API/cihaz testi bekliyor.
- [ ] Ana mağaza, kategoriler, kartlar ve detay ekranı
- [ ] Arama, sıralama, filtre ve sayfalama
- [ ] Katalog otomatik yükleme ve görünüm tercihleri
- [ ] İndirme, geçmiş ve hata durumları
- [ ] API'nin APK sertifika SHA-256 alanını gönderdiğini doğrula
- [ ] İmza yoksa/yanlışsa kurulumun engellendiğini test et
- [ ] Doğru imzalı APK ile kurulum testi
- [ ] TV kumandası ve dokunmatik testi

### 5. HayGame
Durum: Ayar ve sıralama kodu güncellendi; gerçek kullanım testi bekliyor.
- [ ] Oyun ana ekranı ve kategoriler
- [ ] Arama, favoriler ve son oynananlar
- [ ] Kurulu oyunları gösterme ve sıralama
- [ ] Hero banner ve görünüm tercihleri
- [ ] Oyun başlatma, geri dönüş ve kumanda gezinmesi
- [ ] Ayarların kalıcı kaydedildiğini doğrula

### 6. Marka, logo, ikon ve açılış
Durum: Görsel doğrulama bekliyor.
- [ ] HAYALOS LAUNCHER logosu
- [ ] H harfi içindeki Play işareti
- [ ] Uygulama ikonunun logo ile aynı tasarımda olması
- [ ] Açılış animasyonunun doğru logo/görselleri kullanması
- [ ] Eski veya yanlış marka varlıklarının kaldırılması

### 7. Sistem, performans ve uyumluluk
Durum: Bekliyor.
- [ ] Hızlı ilk açılış ve gecikmeli içerik yükleme
- [ ] RAM/CPU ve önbellek davranışı
- [ ] Çökme, donma ve ANR kontrolleri
- [ ] İzinler ve varsayılan Launcher davranışı
- [ ] Android TV / Google TV / Fire TV / Mi Box uyumu
- [ ] Mi Box MDZ-22-AB üzerinde kumanda ve açılış testi
- [ ] Telefon ve tablet uyumu

### 8. Yayın ve son doğrulama
Durum: Bekliyor.
- [ ] Debug ve Release derlemeleri başarılı
- [ ] APK imzası beklenen sertifikayla eşleşiyor
- [ ] Mevcut kurulum üzerine güncelleme testi
- [ ] Temiz kurulum testi
- [ ] Uygulama içi güncelleme ve indirme bağlantısı
- [ ] Sürüm notları Türkçe
- [ ] Son APK ve workflow bağlantıları bu dosyaya kaydedildi

## Son bilinen derleme kayıtları
- #2356 — HayStore APK imza doğrulaması: başarılı.
- #2357 — HayStore imza düzeltmesi tetikleyici derlemesi: başarılı.
- #2358 — Ana sayfa Ara/SU ayrımı: Debug + imzalı Release başarılı; gerçek cihaz testi bekliyor.
- #2359 — Devam Et TV içerik bağlantısı: Debug + imzalı Release başarılı; cihaz testi bekliyor.
- #2363 — Cinemeta/iTunes afiş eşleştirme güncellemesi: Run ID `48875360961`, derleme devam ediyor.
- #2364 — Eşzamanlı poster çözümleme güncellemesi: Run ID `48875398156`, derleme devam ediyor.
- #2365 — Yayınlanan TV/MediaSession içerikleri için eşzamanlı poster çözümleme: Run ID `48875529832`, önceki derleme çalışması.
- #2366 — Kanal bazlı Release sayfalama düzeltmesi: Run ID `48876121053`, derleme devam ediyor.
- #2367 — Kanal etiket regex düzeltmesi: Run ID `48876161099`, derleme devam ediyor.
- #2368 — FileProvider güncelleme APK yolu düzeltmesi: Run ID `48876165869`, derleme devam ediyor.
- Son UI commit: `c786d2ce5457cf389a08f90bf4d91d823e3d441d`
- Takip dosyası güncellemesi, uygulama kaynaklarını değiştirmez ve APK derlemesi tetiklemez.

## Son oturum notu
Build #2358 tamamlandı. Üst menü ve araçlar kod üzerinden kontrol edildi. Medya kartı denetiminde TV Provider kartlarının intent_uri bağlantısını kullanmama sorunu bulundu ve düzeltildi (c5231ff); Build #2359 başarılı. Kanallar rafının yalnızca favorileri gösterdiği ve favori yoksa boş kaldığı bulundu; kullanılabilir tüm kanallara geri dönüş eklendi (58acf0b). Build #2360 başarılı. Güncelleme butonu denetiminde iki sorun bulundu: Releases API'nin ilk 100 kaydı debug yayınlarıyla dolduğu için imzalı ci kanalını bulamaması ve indirilen APK'nın FileProvider tarafından izin verilen cache dizininin dışında kalması. Kanal sayfalaması ve FileProvider yolu düzeltildi; Build #2368 devam ediyor. Poster araştırmasında açık kaynak Lite Home Launcher'ın TMDB/Cinemeta yaklaşımı incelendi; HayalOS'ta tür bazlı Cinemeta araması, iTunes yedeği, başlık doğrulaması ve eşzamanlı poster çözümlemesi eklendi. Build #2363, #2364 ve #2365 devam ediyor; #2365 son poster kodunu içeriyor. Sıradaki görev: son commitin derlemesini doğrulamak, poster eşleşme/boş durumlarını denetlemek ve uygulama bazlı katalog erişimi sınırlarını sürdürmek. Tema ve onaylı tasarım korunacak.


## Son hizalama düzeltmesi — 12.12.2026
- [x] Güncelleme Merkezi üst çubuğundaki dairesel yenile ve kapat ikonları tam merkezlenecek şekilde düzeltildi.
- [x] Launcher genelindeki piyasa penceresi ve hava durumu penceresi kapatma ikonları aynı merkezleme kuralına alındı.
- Kök neden: FocusBox içindeki doğrudan Icon/Text çocukları varsayılan Box hizalaması nedeniyle sol-üstte kalıyordu. Çember boyutları ve tema görünümü korunarak içerikler tam merkez hizalaması içine alındı.
- Değişen dosyalar: UpdateCenter.kt, Pages.kt, TvHome.kt.
- Kod commit edildiğinde derleme tetiklenecek; TV/telefon cihazında optik hizalama testi ayrıca bekliyor.


## Güncelleme keşif düzeltmesi — 12.12.2026
- GitHub Releases API sayfa 1'de yalnızca debug yayınları, sayfa 2'de imzalı ci yayınları bulunduğu gerçek API yanıtlarıyla doğrulandı.
- Güncel imzalı yayın: v4.4.0-ci.2368; beklenen APK adı HayalOS-4.4.0-ci.2368.apk; SHA-256 bilgisi mevcut.
- Güncelleme kataloğu taraması artık yalnızca doğru kanala ait etiket gördüğünde durmuyor; beklenen APK adı, uploaded durumu, dosya boyutu, SHA-256 ve güvenilir GitHub bağlantısı da doğrulanınca duruyor.
- GitHub API erişim hatasında, aynı kurulum kanalına ait 7 gün içindeki son doğrulanmış katalog kullanılacak.
- Build #2369 hizalama düzeltmesi için hâlâ devam ediyordu; bu yeni güncelleme keşif değişikliği ayrı derleme gerektirir. Cihaz doğrulaması henüz yapılmadı.
