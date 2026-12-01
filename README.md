# HAYALOS — COSMIC INFINITY (v4.4.0)
**BEYOND THE SCREEN** · Android TV / Google TV / TV Box ana ekran (HOME) uygulaması

Kotlin + Jetpack Compose · minSdk 26 · paket: `com.hayalos.launcher`

## 10 tema (her biri kendi renk, yerleşim, kart, dock ve arka planıyla)
COSMIC INFINITY · OBSIDIAN LUXURY · CYBER DIMENSION · QUANTUM GLASS · NEBULA · AURORA · SUNSET DRIFT · MIDNIGHT OCEAN (dikey dock) · CRIMSON FORGE (üst dock, konsol) · SAKURA (yuvarlak kartlar)
Yan menü yoktur; tüm gezinme Ayarlar → Menü bölümündedir.
Tema: Ayarlar → Genel, kontrol merkezi veya üst çubuktaki tema düğmesi.

## Gerçek çalışan özellikler
- Ana ekran widget'ları: saat/tarih, **hava durumu** (Open-Meteo, internet gerekir), **namaz vakitleri** (çevrimdışı astronomik hesap, 24 şehir), sistem durumu (RAM/depolama/pil/ağ), **şu an çalan medya** (MediaSession + oynat/duraklat/önceki/sonraki), son uygulamalar, favoriler, hızlı erişim, durum simgeleri (Wi‑Fi, Bluetooth, USB, pil, bildirim sayacı)
- Wi‑Fi / Bluetooth / ses simgelerine basınca telefon tarzı Hızlı Ayarlar paneli açılır (ses kaydırıcısı ve sessize alma gerçek çalışır)
- Yeni widget'lar: analog saat, takvim, dünya saati, kişisel not, zamanlayıcı
- Akıllı sahneler: Sinema, Oyun, Gece, Minimal, Tasarruf, Varsayılan
- Widget Studio: her widget'ı aç/kapat
- Uygulama merkezi: Tümü, Kullanıcı, Sistem, Oyun, Medya, Favoriler, Son kullanılan, Son yüklenen, Gizli · arama · sıralama
- Uygulama menüsü (uzun bas / Menü tuşu): favori, dock'a ekle/çıkar/taşı, yeniden adlandır, gizle, uygulama bilgisi, kaldır
- Dock, Orbit (dairesel gezinme), kontrol merkezi (Menü tuşu), bildirim merkezi, açılış animasyonu
- Ayarlar kalıcıdır; JSON yedekleme/geri yükleme (bozuk yedek kontrolü), tuş test ekranı
- Veri bulunamazsa sahte bilgi gösterilmez. Veriler cihazda kalır.

## 4.1.0 değişiklikleri
- Kumanda: OK / Enter / D-Pad Center / A tuşunda gerçek uzun basma (tuş tekrarı ile) → uygulama menüsü; Menü ve Info tuşları da menüyü açar. Menü açılırken tuş bırakılınca yanlışlıkla uygulama başlamaz.
- Açılış: uygulamalar arka planda 24'lük gruplar halinde yüklenir, ana ekran tüm ikonlar çözülmeden açılır; uygulama kartları önbelleğe alınır (paket olaylarında yalnızca değişen uygulama yeniden okunur). Açılış animasyonu 1,8 sn.
- Performance Lab: sistem RAM, launcher heap, ölçülen açılış süreleri, Normal / Performans tasarrufu profili, önbellek temizleme, rapor dosyası.
- Ayarları sıfırlama artık favori, gizli, dock, özel ad ve sayaçları da bellekte sıfırlar.
- Sürüm metni BuildConfig'den okunur.

## 4.2.1 değişiklikleri
- Profiller: ana kullanıcı, çocuk ve misafir profili; ebeveyn PIN'i PBKDF2 + salt ile saklanır. Çocuk profili izin listesi dışındaki uygulamaları açamaz; misafir profili launcher kullanım geçmişini kaydetmez.
- Remote Mapper: F1–F4, Play/Pause, Guide ve Info tuşları için eylem eşleme.
- Ses ve dock: Standart/Sinema/Gece/Diyalog/Müzik ses profilleri, açılış tonu ve tek/çift satırlı dock seçimi.
- Bildirim merkezi: Android Notification Listener özel erişimiyle aktif bildirimler, yerel önbellek ve ilgili uygulamayı açma kısayolu.
- Medya merkezi: “Şu An Ne Çalıyor?” tam ekranı, albüm görseli ve MediaSession oynat/duraklat/önceki/sonraki kontrolleri.
- İzin ve erişim merkezi: Android 13+ bildirim izni, bildirim dinleme özel erişimi, ön plan konumu, Android sürümüne uygun medya izinleri ve SAF dosya/klasör seçimi.
- Konumdan şehir seçimi: izin verildiğinde cihazın son bilinen konumuna en yakın desteklenen şehir seçilir; arka plan konumu istenmez.
- Wallpaper Center: Android güvenli görsel seçicisiyle seçilen duvar kâğıdı ana ekran arka planında kullanılır.
- HayalOS Studio: ayrı ana ekran teması; widget kartlarını uzun basıp sürükleyerek sırala ve kartları büyüt/küçült.
- Icon Studio: her uygulamaya ayrı özel simge görseli atanabilir; seçilen URI cihazda saklanır.
- Update Center: GitHub Releases kontrolü, APK indirme ve Android paket yükleyicisine kullanıcı onayıyla geçiş.
- Mevcut Android APK workflow'u korunur; 4.2.0 geliştirme dalında da çalışır.

## 4.4.0 geliştirme aşaması
- Room veritabanı: uygulama kullanım sayaçları, son açılma, özel adlar, favoriler, gizli uygulamalar ve dock sırası; haber/spor/döviz akışları için 15 dakikalık çevrimdışı önbellek.
- Preferences DataStore: tema başına dock yönü ve eski ayar dosyalarından geçiş köprüsü.
- Haber widget'ı: BBC Türkçe RSS; spor widget'ı: ESPN futbol skor/fikstür; döviz widget'ı: Frankfurter EUR→TRY/USD/GBP.
- Dikey dock ana ekran yerleşiminden ortak bileşen olarak tüm temalara uygulanır; tema başına yön seçimi vardır.
- Widget görünürlüğü tema başına ayrı saklanır; Studio kart sırası ve boyutları tema kimliğine göre kaydedilir.
- HDMI girişleri TV Input Manager ile listelenir; TV sağlayıcısı/kanal erişimi destekliyorsa uygulama içinde önizlenir.
- Secure ADB durumu okunur; doğrudan aç/kapat yalnızca üretici veya ADB tarafından WRITE_SECURE_SETTINGS izni verilmiş cihazlarda denenir.

## Ayarlar, marka kimliği ve otomatik güncelleme (4.4.0)
- Ayarlar ana menüsü; ana ekran/görünüm, uygulama yönetimi, sistem/güvenlik ve yardımcı araçlar olarak gruplandırıldı. Ayrıntılı seçenekler kendi mevcut alt bölümlerinde kalır.
- Ayarlar ekranı sol kategori menüsünde Genel, Görünüm, Ana ekran, Widget'ler, Uygulamalar, Dock, Orbit, Akıllı sahneler, Profiller/Güvenlik, Kumanda, Ses/Medya, Bildirimler, İzinler, Güncellemeler, Marka Kimliği, Yedekleme ve Sistem bölümlerine ayrılmıştır. Aynı ayar yalnızca ait olduğu ana kategoride sunulur; gelişmiş ekran da profiller, kumanda ve cihaz güvenliği alt bölümlerine ayrılmıştır.\n- Widget Studio, aktif temaya özel widget kataloğu sunar: widget ekleme/kaldırma, sıralama, boyutlandırma ve varsayılan düzene dönme. Ek widget şeridi tüm yerleşik temalarda çalışır; her tema kendi sırasını ve boyutlarını saklar.\n- Kullanıcı marka kimliği: tema başlıkları ve açılış ekranında görünen marka adı, 1–3 karakterli logo işareti ve slogan değiştirilebilir. Bu değerler kalıcı olarak saklanır ve ayar sıfırlamasına dahildir.
- Varsayılan ana ekran seçeneği Android 10+ HOME rolü isteğini açar; daha eski sürümlerde Android ana ekran ayarlarına gider.
- Android 13+ bildirim erişimi “Kısıtlanmış ayar” uyarısı verirse İzin ve Erişim Merkezi, uygulama bilgileri ekranına ve üç nokta menüsündeki “Kısıtlanmış ayarlara izin ver” adımına rehberlik eder. Android güvenlik kısıtlaması uygulama tarafından atlatılmaz.
- GitHub Actions başarılı APK derlemelerini isteğe bağlı prerelease olarak yayımlar. HayalOS WorkManager ile 6 saatte bir yeni sürüm kontrolü yapar; Android bildirim izni açıksa yeni sürümü bildirir. Bildirime dokununca Update Center açılır. APK kurulumu kullanıcı onayıyla yapılır.

## Platform kısıtları ve kalan işler
- Bildirim dinleme erişimi ve bilinmeyen kaynaklardan APK yükleme, kullanıcı tarafından Android sistem ekranında ayrıca onaylanır.
- HDMI kaynağını sistem genelinde değiştirmek herkese açık Android API'siyle garanti edilmez; HayalOS desteklenen TV Input sağlayıcılarında uygulama içi önizleme sunar, aksi halde üretici kurulum ekranına yönlendirir. ADB kontrolü WRITE_SECURE_SETTINGS iznine bağlıdır.
- Room artık uygulama kullanımı ve akış önbelleği için kullanılır; DataStore dock yönü ve eski ayar geçişi için devrededir. Cfg/Store dışındaki kalan eski SharedPreferences erişimlerinin tamamen kaldırılması için ek refaktör ve migration testleri gereklidir.
- Update Center yalnızca GitHub Releases içinde yayımlanmış APK varlıklarını indirebilir; henüz release yayımlanmadıysa sürüm bulunamadığını gösterir.

## Derleme
GitHub Actions her `main` push'unda debug APK üretir: Actions → HayalOS Android APK → Artifacts.
Yerelde: JDK 17, Android SDK 35, Gradle 8.9 → `gradle assembleDebug`.
