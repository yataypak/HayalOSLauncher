# HayalOS Master Mimari Denetimi ve Harici Yapılandırma Rehberi

Bu belge, `HayalOSLauncher` (paket: `com.hayalos.launcher`, sürüm: `4.4.0`, API 26+) üzerinde yapılan **3., 4. ve 5. aşama merkezi mimari** iyileştirmelerinin gerçek durumunu ve bu ortamda harici yapılandırma gerektiren entegrasyonları dürüstçe özetler.

## 1. Öncelikli 20 madde durum tablosu

| # | Alan | Durum | Yapılan / Not |
|---|---|---|---|
| 1 | Merkezi kumanda odak motoru | Kodlandı + Ortak bileşenlere bağlandı | `FocusBox`, `GlassButton`, `HayalTopNavItem`, `HayalCenterShell`, `MainActivity` modal `pushDialog`/`popDialog`, kararlı `LocalFocusSection` + geliştirici HUD |
| 2 | Bütün ekranlarda odak hafızası | Kodlandı + Genişletildi | `FocusBox` üzerinden tüm ortak yüzeyler `HayalFocusHub` kaydı üretiyor; tüm alt rafların geri dönüş odak testleri cihazda doğrulanacak |
| 3 | Akıllı yatay/dikey kaydırma | Kodlandı + Kısmen bağlı | `rememberHayalLazyListState` / `rememberHayalLazyGridState` eklendi; `DockBar` ve `QuranPage` bağlı; kalan `LazyRow`/`LazyColumn` listelerinde cihaz doğrulaması açık |
| 4 | Merkezi ekran gezinme sistemi | Derleme doğrulandı | `BackHandler` öncelik zinciri ve `Advanced.kt` içindeki `"widgets" -> "studio"` ölü rota hatası düzeltildi |
| 5 | Geri, Menü ve Home çakışmaları | Kodlandı + Birim testi doğrulandı | `isDiscreteDeduplicatedAction` izin listesi ile hızlı yön/ses/kanal/ileri-geri/rakam tuşları engellenmez; ayrık komutlar dedup edilir |
| 6 | Gelişmiş Button Mapper ve profiller | Derleme + Birim testi doğrulandı | 4 gizli zamanlama satırı düzeltildi, tekrar hızı, giriş cihazları, JSON içe/dışa aktarım ve eylem denetimi tamamlandı |
| 7 | TV'de kayıtlı Google hesabı | Harici yapılandırma gerekiyor | Depoda OAuth istemci kimliği ve `play-services-auth` yok; sahte giriş eklenmedi; Ayarlar sekme 13'te dürüst durum gösterilir |
| 8 | Doğrudan Google Drive yedekleme | REST + kota hazır / Harici OAuth gerekli | `HayalDriveClient.kt` (liste/yükle/indir/sil/`readQuota`); mevcut AES-GCM/PBKDF2 + SAF (`HayalCloudBackup.kt`) korundu |
| 9 | Merkezi ekran ölçeklendirme | Kodlandı + Kısmen bağlı | `DisplayScaleSpec` (`dialogMaxWidthDp`, `dockHeightDp`, `shelfHeaderSp`) eklendi; `HayalCenterShell` (yatay+dikey) ve `SettingsPage` bağlı |
| 10 | Merkezi animasyon performans yönetimi | Kodlandı + Derleme doğrulandı | `HayalPerformancePolicy` + `allowPreview` ile `ThemeBackground`, `bootAnimation`, `animationScale` ve `SilentLiveCardPreview` profil/güvenli moda bağlı |
| 11 | Merkezi RAM, CPU ve GPU optimizasyonu | Kodlandı + Derleme doğrulandı | `onTrimMemory` (UI_HIDDEN / RUNNING_MODERATE / RUNNING_CRITICAL) gerçek `HayalImageCache.clearMemory()` + `AppCache.clear()` bağlı |
| 12 | Merkezi medya ve ses yönetimi | Kodlandı + Tüm ana kaynaklara bağlı | `HayalAudioFocusCoordinator` artık `AdhanPlaybackService`, `HayTvPlayerPage`, `MULTIVIEW`, `BookSpeech`, `HayBookAudio`, `HayFeedMedia` ve `QuranAudio` içinde aktif |
| 13 | Merkezi görsel önbellek | Kodlandı + Derleme doğrulandı | `HayalImageCache` (Coil bellek % ve disk MB sınırları performans moduna ve `isLowRamDevice`'a göre canlı güncellenir) |
| 14 | Güvenli başlangıç ve kurtarma modu | Kodlandı + Birim testi doğrulandı | `CrashLoopPolicy.isRealCrashExitReason` + `canEnterSafeMode` (güvenli mod kendi döngüsünü açmaz), `isWidgetTempDisabled`, 30 sn temiz açılış sıfırlaması |
| 15 | Google Cast ve Chromecast | Hazırlık katmanı / Harici yapılandırma gerekli | `HayalCastProtocol.readiness` + `supportedMediaMimeTypes`; resmi Cast SDK / Receiver App ID yok; HayCast yerel/röle bağlantısı korunuyor |
| 16 | Türkçe sesli komut sistemi | Kısmen doğrulandı | Android `SpeechRecognizer` ve isteğe bağlı Vosk `:speechcomponent` gerçek durumu `readExternalIntegrations` ile gösterilir |
| 17 | HayCast PWA işlev ve komut denetimi | Doğrulandı (statik + JS) | 62/62 statik `data-action` komutu Kotlin işleyicilerine eşleşiyor; 3 kopya eşit; pano, Wake Lock, RTT geçmişi, `haycast-shell:` kapsamlı önbellek temizleme |
| 18 | Merkezi arka plan görev yönetimi | Kodlandı + Birim testi doğrulandı | `TaskKind` (`REFRESH`, `BACKUP`, `UPDATE`, `DOWNLOAD`, `RECORDING`, `CLEANUP`) ile aktif `RECORDING` görevleri bayat kilitten korunur; `cancel` geri çağrısı bağlı |
| 19 | Bölüm bazlı güncelleme altyapısı | Kodlandı + Akışa bağlandı | `HayalComponents.download` ve `ComponentInstallActivity` içine `isApiCompatible`, isteğe bağlı `verifySha256`, `TaskKind.DOWNLOAD`, kurulum geçmişi ve kaldırma düğmesi bağlandı |
| 20 | Güvenlik ve işlevsellik denetimi | Kısmen doğrulandı | `redactSensitiveDiagnostics` OAuth sırlarını ve `/data/user/`, `/storage/emulated/` yollarını maskeler; ABI/imza/SHA-256 doğrulaması eklendi; canlı ağ sızma testi yapılamadı |

## 2. Doğrudan Google Drive API v3 için gereken Google Cloud ayarları

Bu depoda Google Cloud OAuth istemcisi tanımlı değildir; istemci sırları APK içine **kesinlikle gömülmemelidir**. Doğrudan Drive API v3 entegrasyonu açılmak istendiğinde:

1. Google Cloud Console üzerinde bir proje oluşturun ve **Google Drive API** servisini etkinleştirin.
2. OAuth onay ekranında yalnızca gerekli en dar kapsamları tanımlayın:
   - Gizli uygulama yedekleri için: `https://www.googleapis.com/auth/drive.appdata`
   - İsteğe bağlı kullanıcı görünür yedek dosyaları için: `https://www.googleapis.com/auth/drive.file`
   - Gmail, Kişiler veya tam Drive erişimi **istenmemelidir**.
3. Android OAuth 2.0 istemci kimliği oluşturun:
   - Paket adı: `com.hayalos.launcher`
   - Debug derlemeleri için: `com.hayalos.launcher.debug`
   - İmza parmak izi: Kalıcı release keystore **SHA-1** ve **SHA-256** özetlerini ekleyin.
4. OAuth istemci kimliğini güvenli derleme yapılandırması (GitHub Actions secret / AI Studio Secrets) üzerinden verin; Android uygulamasında `CredentialManager` veya `AuthorizationClient` akışını ekleyin.
5. Google hesabı veya Drive uygulaması bulunmayan TV cihazlarında mevcut **SAF + AES-GCM/PBKDF2 (`HayalCloudBackup.kt`)** yedeklemesi çalışmaya devam etmelidir.

## 3. Google Cast / Chromecast için gerekenler

- Resmi `play-services-cast-framework` bağımlılığı ve Cast Developer Console üzerinden alınmış geçerli **Receiver Application ID** gereklidir.
- Receiver ID yapılandırılana kadar HayalOS sahte Chromecast keşfi göstermez; mevcut **HayCast yerel/röle bağlantısı** kullanılır.

## 4. Cloudflare HayCast Relay dağıtımı

- `cloudflare/haycast-relay/src/index.ts` yerel dosyası `haycast-pwa/` ve `app/src/main/assets/haycast/` ile birebir eşittir.
- **Bu ortamdan Cloudflare'a canlı dağıtım yapılmamıştır.** Canlı HTTPS PWA kurulumu için depo sahibinin Wrangler ile dağıtım yapması gerekir.

## 5. Fiziksel cihaz uyumluluk test matrisi (çalıştırılmadı)

Bu ortamda `adb`, emülatör ve fiziksel cihaz yoktur. Yayın öncesi doğrulanacak hedefler:

- Xiaomi Mi Box (Android TV, düşük RAM)
- Xiaomi Mi Stick (Android TV, düşük RAM / ARM32)
- Google TV cihazı
- Amazon Fire TV Stick (Fire OS)
- Xiaomi 22101316I (Android 13 telefon)
- Android tablet (yatay/dikey ölçeklendirme)

Her cihazda kontrol edilecekler: varsayılan launcher, izin yönlendirmeleri, kumanda odak hafızası ve tuş tekrar hızı, `RecentAppsPage` korumalı uygulama davranışı, HDMI/HDR/Surround okumaları, ezan/oynatıcı ses odağı geçişi, güvenli başlangıç kurtarma penceresi, HTTPS HayCast PWA kurulumu/pano/Wake Lock ve kalıcı release imzalı güncelleme.
