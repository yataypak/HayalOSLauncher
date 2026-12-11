# HayalOS Launcher — Proje Takip Dosyası

> Bu dosya, sohbetler arasında çalışmanın devam etmesi için ana proje kaydıdır.
> Hedef dal: `4.2.0`
> Kural: Kullanıcı açıkça istemedikçe mevcut tema, ana sayfa düzeni ve onaylanmış görsel tasarım değiştirilmez.
> Her görev kod, derleme ve mümkün olduğunda gerçek cihaz testiyle doğrulanmadan "Tamamlandı" sayılmaz.

## Çalışma protokolü

1. Yeni bir oturumda önce bu dosyayı ve hedef dalın son commit'ini oku.
2. İlk olarak `Şu anki sıra` bölümündeki görevden devam et.
3. Bir görevi bitirince durumunu ve commit/build bilgisini bu dosyada güncelle.
4. Birden fazla işi aynı anda başlatıp derlemeleri gereksiz yere çakıştırma.
5. Derleme başarılı olsa bile gerçek TV/telefon testi yapılmadıysa bunu ayrıca belirt.
6. Kullanıcı "Devam et" dediğinde sıradaki açık göreve geç; tamamlanan işleri yeniden yapma.

## Durum anahtarı

- [ ] Bekliyor
- [x] Kod değişikliği yapıldı (derleme/test doğrulaması ayrıca belirtilir)
- [!] Hata veya engel var
- [~] Üzerinde çalışılıyor

## Şu anki sıra

**Aşama 1 — Ana sayfa ve genel arayüz denetimi**

- [x] Ana sayfa üst menüsündeki birleşik "Ara / SU" kısayolunu ayır: Ara arama ekranına, ayrı SU simgesi asistan ekranına gitsin.
  - Dosya: `app/src/main/java/com/hayalos/launcher/TvHome.kt`
  - Commit: `c786d2ce5457cf389a08f90bf4d91d823e3d441d`
  - Derleme: #2358, son kontrol anında devam ediyordu.
- [ ] #2358 derlemesini kontrol et; başarısızsa hatayı düzelt.
- [ ] Üst menüdeki her düğmenin doğru ekrana/işleve gittiğini kod üzerinden denetle.
- [ ] Saat, hava durumu, döviz, namaz ve diğer araçların veri kaynağını ve gerçek davranışını denetle.
- [ ] Bildirim ve hızlı ayarlar panellerini denetle.
- [ ] Afiş, film, dizi, kanal ve devam et kartlarının gerçek içeriklerle dolduğunu doğrula.
- [ ] Dock, uygulama kısayolları ve odak sırasını denetle.
- [ ] TV kumandası (D-pad/OK/Geri) ve dokunmatik etkileşimleri denetle.
- [ ] Taşma, kırpılma, yanlış hizalama, okunabilirlik ve ekran boyutu sorunlarını düzelt.
- [ ] Ana sayfa denetimi tamamlanınca Ayarlar aşamasına geç.

## Aşamalar ve görev havuzu

### 1. Ana sayfa ve genel arayüz
Durum: Üzerinde çalışılıyor.

- [ ] Üst menü ve tüm kısayollar
- [ ] Arama ve SU asistanı
- [ ] Saat, hava durumu, döviz, namaz ve bilgi araçları
- [ ] Bildirimler ve hızlı ayarlar
- [ ] Afişler ve içerik kartları
- [ ] Film / Dizi / Kanal / Devam Et alanları
- [ ] Uygulama kısayolları ve dock
- [ ] Tema bütünlüğü, boşluklar, hizalama ve tipografi
- [ ] Kumanda odak sırası ve dokunmatik hareketler
- [ ] TV, telefon, tablet ve TV Box ekran uyumu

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

### 3. HayTV / IPTV
Durum: Kod değişiklikleri yapıldı; kapsamlı test bekliyor.

- [ ] Ana panel, Kanallar, Filmler, Diziler, Favoriler, IPTV ayarları
- [ ] M3U, URL, Xtream, JSON, dosya ve hazır kaynak ekleme
- [ ] Kaynak düzenleme, silme ve yenileme
- [ ] Arama, kategori, ülke ve filtreler
- [ ] Oynatıcı: ses, altyazı, kalite, dil ve favori
- [ ] Kumanda ile bütün oynatıcı kontrollerine erişim
- [ ] Kanal değiştirme, EPG ve zap bilgisi
- [ ] Tampon profilleri, otomatik yeniden bağlanma ve sonraki kanal
- [ ] Mini oynatıcı ve çoklu/bölünmüş ekran
- [ ] Tercih edilen ses/altyazı dili ve kontrollerin otomatik gizlenmesi
- [ ] Gerçek IPTV listeleriyle TV cihazı testi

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

- #2355 — IPTV dil tercihi / track selector: başarılı.
- #2356 — HayStore APK imza doğrulaması: başarılı.
- #2357 — HayStore imza düzeltmesi tetikleyici derlemesi: başarılı.
- #2358 — Ana sayfa Ara ve SU kısayollarını ayırma: son kayıt anında devam ediyordu.
- Son UI commit: `c786d2ce5457cf389a08f90bf4d91d823e3d441d`

## Son oturum notu

İlk olarak #2358 derleme sonucunu kontrol et. Sonra Ana sayfanın üst menüsünü ve araçlarını tek tek denetle. Kullanıcı mevcut temanın korunmasını istiyor; onay almadan tema veya sayfa düzenini yeniden tasarlama.
