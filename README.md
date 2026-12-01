# HAYALOS — COSMIC INFINITY (v4.0.0)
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

## Henüz yapılmayanlar (sonraki sürümler)
Profiller (çocuk/misafir/PIN), Remote Mapper (tuş eşleme), TV Input Manager (HDMI), Icon Studio, duvar kâğıdı seçici, Secure ADB, Update Center, açılış sesi, çok satırlı/dikey dock modları, sürükle-bırak widget düzeni, haber ve spor widget'ları, Room/DataStore mimarisi (şu an SharedPreferences).

## Derleme
GitHub Actions her `main` push'unda debug APK üretir: Actions → HayalOS Android APK → Artifacts.
Yerelde: JDK 17, Android SDK 35, Gradle 8.9 → `gradle assembleDebug`.
