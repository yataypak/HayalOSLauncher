# HayalOS Launcher — Açık İşler ve Sohbet Devam Kaydı

## 21.12.2026 — Güncel doğrulanmış devam noktası
- Kaynak HEAD: `f4471549a15682a5bd7446776f632b82c03e1ab3`; [Actions #6781](https://github.com/yataypak/HayalOSLauncher/actions/runs/50693098962) başarılı (21.12.2026 02:24 TSİ). #6779 ve #6780 debug derlemesinde başarısız; #6777 iptal. Son kaynak düzeltmesi fragman genişliğini BoxWithConstraints kapsamında hesaplıyor.
- #6781 debug, imzalı release, isteğe bağlı bileşen ZIP artifact kayıtları mevcut ve süresi dolmamış. İmza, APK yapısı, kaynak regresyon kontrolleri ve HayCast aktarım bütünlüğü CI adımları başarılı. Debug APK yayın etiketi v4.4.0-debug.6781. ZIP içeriği bağımsız indirilip incelenmedi; fiziksel cihaz testi yapılmadı.
- Sıradaki görev: #6781 üzerinde TV/telefon radyo rafı, poster/fragman, izin ekranı, kumanda odağı ve zamanlı HLS kayıt regresyonu; ardından şifreli yedek/geri yükleme. Eski Oyun Merkezi #19 görevi roadmap kapsam dışı kararıyla çelişiyor; yeniden geliştirmeden önce kapsamı doğrula. PR #26 açık, birleştirilmedi.

## BÖLÜM 1/16: merkezi kumanda odağı, odak hafızası ve akıllı kaydırma — 20.12.2026
- `HayalCoreRuntime.kt`: `clampScrollAnchor`, `buildStableFocusKey`, `FocusRestoreResult`, `FocusRestoreFrame`, içerik kimliği ve indeks destekli `FocusMemoryStore.resolveRestoreKey`, gerçek LIFO `DialogFocusStack`, `WeakReference` + `maxEntries = 512` + `unregister` destekli `FocusRequesterRegistry`, `navEpoch` (kullanıcı yön tuşu koruması), `rememberHayalFocusRequester`, `Handler` tabanlı `HayalDialogFocusGuard` (dispose iptaline karşı güvenli) ve `rememberHayalLazyListState`/`rememberHayalLazyGridState`/`rememberHayalScrollState` eklendi/güçlendirildi.
- `Ui.kt`: `FocusBox` gerçek `FocusRequester` kayıt/temizliği, `contentId`, `visible` ve `enabled` desteğiyle güncellendi; `GlassButton` aynı isimli düğmelerde çakışmayı önleyen slot ekli (`btn_<slug>_<slot>`) kararlı anahtara geçirildi.
- Gerçek ekran ve dialog bağlantıları: `MainActivity.kt` (tek `anyModalOpen` kaldırıldı, `cast_confirmation_dialog` ve `safe_mode_dialog` `HayalDialogFocusGuard` ile sarıldı, HUD genişletildi), `TvHome.kt` (raf `posterRowState` -> `rememberHayalLazyListState`, `shelfSection` + `sourceId|id` `contentId`, ilk girişte kaydırmayı sıfırlamama), `HayTvPlayer.kt` (`channelRailState` -> `rememberHayalLazyListState`, `hayplayer_${mediaMode}` bölüm odak kaydı), `Widgets.kt` (`dock_row` `itemCount`, `AppTile` ve `ReferenceDockTile` `app.pkg` `contentId`), `Pages.kt` (`apps_grid_${tab}` `rememberHayalLazyGridState`, `AppSheet` & `RenameDialog` `HayalDialogFocusGuard`), `QuickSettings.kt`, `ThemeElementAppearance.kt`, `TopIconAppearance.kt`, `PrayerQuran.kt` (`quran_verses` `itemCount`) ve `HayBookPage.kt` (`BookShelfTile` `contentId`, `rememberHayalScrollState`, `AlertDialog` `HayalDialogFocusGuard`).
- Testler: `FocusEnginePhase6Test.kt` (saf JVM) ve `CentralFocusRestorationTest.kt` (Compose `androidTest`) eklendi.
- Bu bölümde Drive, Cast, bildirim, yedekleme ve diğer modüllere dokunulmamıştır.
- [ ] `CentralFocusRestorationTest` ve gerçek cihaz D-pad odak/scroll/dialog dönüş testleri emülatör/TV cihazında ve CI üzerinde çalıştırılacak (bu ortamda `adb`/emülatör yok).

## Beşinci aşama: tam ekran entegrasyonu ve kalan işlevlerin kapatılması — 20.12.2026
- `Ui.kt` (`FocusBox`, `GlassButton`), `TvHome.kt` (`HayalTopNavItem`, `HayalCenterShell`), `Widgets.kt` (`DockBar`), `MainActivity.kt` ve `Pages.kt` (`SettingsPage`): `LocalFocusSection` ve kararlı bileşik anahtar tabanlı odak hafızası bütün ortak `FocusBox` yüzeylerine bağlandı; `DockBar` ve `QuranPage` `rememberHayalLazyListState` (`ScrollAnchor`) kullanıyor; `MainActivity` modal açılış/kapanışında `pushDialog`/`popDialog` takip ediyor; `LocalDisplayScale` `HayalCenterShell` (yatay+dikey overscan) ve `SettingsPage` TV boşluklarına bağlandı.
- `HayalCoreRuntime.kt`: `DisplayScaleSpec` (`dialogMaxWidthDp`, `dockHeightDp`, `shelfHeaderSp`), `LocalFocusSection`, `rememberHayalLazyListState`/`rememberHayalLazyGridState`, `HayalAudioFocusCoordinator` yeni sahipleri (`MULTIVIEW`, `HAYBOOK_AUDIO`, `HAYFEED_MEDIA`, `QURAN_AUDIO`, `HAYCAST`), görev türüne göre bayat kilit süresi (`TaskKind`, aktif `RECORDING` görevleri 15 dk sonrası ASLA düşürülmez) + `cancel` geri çağrısı ve `CrashLoopPolicy` (`isRealCrashExitReason`, `canEnterSafeMode`) eklendi.
- Ses odağı: `HayFeedMedia` (`HayFeedPage.kt`), `HayBookAudio` (`HayBookPage.kt`), `QuranAudio` (`PrayerQuran.kt`) ve çoklu ekran odak kutucuğu (`HayTvPlayer.kt`) merkezi `HayalAudioFocusCoordinator` ile bağlandı.
- `HayalComponents.kt`: `isApiCompatible`, isteğe bağlı `verifySha256`, `TaskKind.DOWNLOAD` kilidi, `recordInstallHistory` ve `ComponentInstallActivity` `Bileşeni kaldır` düğmesi gerçek indirme/kurulum akışına bağlandı.
- `HayalDiagnostics.kt`: güvenli modun kendini döngüye almasını önleyen `canEnterSafeMode` ve `isRealCrashExitReason` sayımı eklendi.
- `HayalDriveClient.kt`, `Pages.kt`, `HayalCloudBackup.kt`, `HayalUpdateManager.kt`: Drive kota sorgusu (`readQuota`/`parseQuotaJson`), dürüst `Doğrudan Google Drive API v3` satırı (sahte giriş yok), `HayalCastProtocol.supportedMediaMimeTypes`, `TaskKind.BACKUP` ve `TaskKind.UPDATE` bağlandı.
- `Phase5IntegrationTest.kt` eklendi.
- [ ] Harici Google Cloud OAuth 2.0, Cast Receiver App ID ve canlı Cloudflare Wrangler dağıtımı depo sahibi tarafından tamamlanacak.
- [ ] Fiziksel TV/Box/Stick/Fire TV, telefon ve tablet cihazlarında tüm odak geçişleri, ses odağı, overscan, bileşen kaldırma/kurulum ve HTTPS HayCast PWA doğrulanacak.

## Dördüncü aşama: merkezi altyapıların sistem geneline uygulanması — 20.12.2026
- `HayalCoreRuntime.kt`: hızlı yön/ses/kanal/ileri-geri/rakam tuşlarının yanlışlıkla bastırılmasını önleyen `isDiscreteDeduplicatedAction` izin listesi, `FocusMemoryStore` kaydırma çapası (`ScrollAnchor`, `rememberScroll`/`restoreScroll`), `LocalDisplayScale`, `HayalPerformancePolicy.allowPreview`, `HayalBackgroundTasks` bayat kilit süresi (`15 dk`) / `cancel` ve geliştirici odak HUD telemetrisi (`previousFocusedLabel`, `lastDirectionKey`, `lastCommandSource`, `lastKeyCode`, `lastTransitionMs`, `blockedDuplicateCount`) eklendi.
- `MainActivity.kt` ve `TvHome.kt`: `LocalDisplayScale` ağaca sağlandı ve `HayalCenterShell` TV overscan güvenli yatay boşluğuna + `top_nav` odak hafızasına bağlandı; HayCast dedup yalnızca ayrık komutlara uygulandı; fiziksel DPAD tuşları HUD açıkken kaydedildi; güvenli mod dışında 30 sn çökmesiz çalışma sonrası `HayalDiagnostics.markCleanStart` çağrısı eklendi.
- `HayTvPlayer.kt` ve `HayBookPage.kt`: merkezi `HayalAudioFocusCoordinator` oynatıcı (`Owner.PLAYER`) ve HayBook TTS (`Owner.HAYBOOK_TTS`) içine bağlandı; `HayBookPage` aktif kitap odak hafızasına bağlandı.
- `SilentLiveCardPreview.kt`: canlı kart önizlemeleri `HayalPerformancePolicy.allowPreview` ile performans profili ve güvenli moda bağlandı.
- `HayalCloudBackup.kt` ve `HayalUpdateManager.kt`: `HayalBackgroundTasks` kilitleri (`cloud_backup`, `update_check`) eklendi.
- `HayalDriveClient.kt` (yeni): sahte oturum/sır olmadan sıfır-şişkinlik OkHttp tabanlı Google Drive API v3 `appDataFolder` REST istemcisi ve `HayalCastProtocol.readiness` durum kontrolü eklendi.
- `HayalComponents.kt`: `verifySha256`, `isApiCompatible`, kurulum geçmişi (`recordInstallHistory`/`installHistory`) ve `openUninstaller` yardımcıları eklendi.
- `HayalDiagnostics.kt` ve `SystemDiagnosticsHelper.kt`: `markCleanStart`, `isWidgetTempDisabled`, OAuth sırları ve özel kullanıcı dosya yolu maskeleme (`access_token`, `refresh_token`, `client_secret`, `/data/user/...`, `/storage/emulated/...`) eklendi.
- `Phase4IntegrationTest.kt` eklendi.
- [ ] Harici Google Cloud OAuth 2.0 istemci kimliği, Cast Receiver App ID ve canlı Cloudflare Wrangler PWA dağıtımı depo sahibi tarafından tamamlanacak.
- [ ] Fiziksel TV/Box/Stick/Fire TV ve telefon cihazlarında ses odağı geçişleri (Player/TTS/Ezan), HUD telemetrisi, overscan boşlukları, hızlı yön tuşları, önizleme kapatma ve güvenli mod kurtarma doğrulanacak.

## Üçüncü aşama: merkezi çekirdek, Coil önbellek, odak hafızası, güvenli mod ve ses odağı — 20.12.2026
- `HayalCoreRuntime.kt` eklendi: `PerfProfile`/`HayalPerformancePolicy`, dinamik `HayalImageCache` (Coil bellek % / disk MB sınırları `Hafif`/`Dengeli`/`Yüksek kalite` ve `isLowRamDevice`'a bağlı), `DisplayScalePolicy`, `FocusMemoryStore`/`HayalFocusHub`, `FocusKeyDeduplicator`, `HayalAudioFocusCoordinator` (API 26+ `AudioFocusRequest`), `HayalBackgroundTasks`, `CrashLoopPolicy` ve dürüst `readExternalIntegrations`.
- `HayalDiagnostics.kt`: 120 sn içinde 3+ çökmede kullanıcı verisi silmeden Güvenli Başlangıç Modu etkinleştirme/çıkma eklendi; anonim rapora Coil önbellek, aktif görev ve son odak geçiş özeti eklendi.
- `MainActivity.kt`: açılışta `HayalImageCache.apply`, moda bağlı `content_refresh` aralığı ve çift çalışma kilidi, `onTrimMemory` gerçek Coil/AppCache temizliği, `Menu` ve `HayCast` komut dedup'u, `nav` odak hafızası, Güvenli Başlangıç kurtarma penceresi ve geliştirici odak HUD katmanı bağlandı.
- `Perf.kt`: performans modu düğmeleri doğrudan `HayalImageCache.apply` çağıracak şekilde bağlandı; önbellek/ölçeklendirme, dış entegrasyonlar ve odak/güvenli mod panelleri eklendi.
- `Advanced.kt`: ölü `"widgets" -> go("widgets")` kumanda kısayolu gerçek `"studio"` rotasına düzeltildi.
- `PrayerQuran.kt`: `AdhanPlaybackService` merkezi `HayalAudioFocusCoordinator` ile bağlandı.
- `HayalComponents.kt`: isteğe bağlı imzalı bileşenlere `isAbiCompatible` ZipFile ABI denetimi eklendi.
- `CoreRuntimePoliciesTest.kt` ve `docs/MASTER_AUDIT_AND_CLOUD_SETUP.md` eklendi.
- [ ] Doğrudan Google Drive API v3 OAuth ve Google Cast SDK için harici Google Cloud / Cast Developer Console yapılandırması gerekiyor (detaylar `docs/MASTER_AUDIT_AND_CLOUD_SETUP.md` içinde).
- [ ] Gerçek TV/Box/Stick/Fire TV ve telefonda odak hafızası, ses odağı, `onTrimMemory`, güvenli mod, ABI bileşen yükleme ve canlı Cloudflare PWA dağıtımı doğrulanacak.

## İkinci aşama: kumanda profili, açık uygulamalar, kategorili izinler, teşhis ve HayCast PWA — 20.12.2026
- `SystemAccessHelper.kt` ve `SystemDiagnosticsHelper.kt` eklendi/genişletildi: tekrar hızı politikası (`DEFAULT_REPEAT_MS`, `REPEAT_OPTIONS`, `clampRepeatMs`), Türkçe kullanım süresi biçimlendirme, gizli bilgi maskeleme (`redactSensitiveDiagnostics`), `Gson` tabanlı doğrulanmış kumanda profil JSON kodlayıcısı (`RemoteProfileCodec`), korumalı sistem uygulaması kontrolü ve gerçek Android API tabanlı ağ/ses/ekran/giriş cihazı okumaları.
- `Advanced.kt`: İlk aşamada `remoteNames` filtresi dışında kaldığı için gizli kalan 4 zamanlama satırı düzeltildi; `Tuş tekrar hızı`, `Bağlı giriş cihazları`, `Tuş testi`, `Profili dışa aktar` ve `Profili içe aktar` eklendi.
- `Pages.kt`: `RecentAppsPage` üzerinde ön plan kullanım süresi, korumalı sistem uygulaması kilidi/rozeti, çoklu seçim modu ve `Bilgi` kısayolu eklendi; bildirim ayarları yönlendirmeleri `openSystemSettingsSafe` ile birleştirildi.
- `AccessMedia.kt`: İzinler ve Sistem Erişimleri merkezi 10 kategori filtresiyle (`Temel`, `Bildirim`, `Medya`, `Kumanda`, `Launcher`, `Arka Plan`, `HayCast`, `HayPlayer`, `HayBook`, `Güncelleme`) düzenlendi.
- `Perf.kt` ve `HayalDiagnostics.kt`: Performans laboratuvarına 3 mod (`Hafif`, `Dengeli`, `Yüksek kalite`), ağ/ses/ekran/giriş cihazı teşhis panelleri ve gizli bilgileri maskelenmiş anonim rapor paylaşımı eklendi.
- HayCast PWA (3 kopya senkron): kullanıcı onaylı pano yapıştırma (`PANO`), Screen Wake Lock (`Ekran açık kalsın`), token/PIN tutmayan RTT bağlantılı geçmiş (`pwaHistory`) ve manuel önbellek temizleme (`pwaClearCache`) eklendi.
- `SystemDiagnosticsAndCodecTest.kt` ile 2. aşama JVM birim testleri eklendi; mevcut ChatGPT modülleri (bulut yedekleme, 2 GB kayıt sınırı, parçalı güncelleme, HayBook sesi, TV/radyo ayrımı) korunmuştur.
- [ ] Gerçek TV/Box/Stick/Fire TV ve telefonda kumanda profili aktarımı, çoklu seçimle durdurma kısıtları, HDMI/HDR/Surround okumaları, pano/Wake Lock/HTTPS PWA ve bildirim kanalları test edilecek.

## Sistem, izin, kumanda, bildirim ve HayCast denetimi — 20.12.2026
- `app/build.gradle.kts` içinde yerel debug imzası düzeltildi: `hayalSigningReady` doğru olduğunda mevcut `release` imzası, yalnızca yerel ortamda eksikse `debugConfig` kullanılır.
- `SystemAccessHelper.kt` eklendi: gerçek API tabanlı izin durumu etiketleri (`Verildi`, `Verilmedi`, `Cihaz tarafından desteklenmiyor`), cihaz uyumlu sistem ayarı açma yedek zinciri (`openSystemSettingsSafe`), `RemoteTimingPolicy` ve `NotificationStateStore`.
- `AndroidManifest.xml` içindeki yinelenen `application/vnd.apple.mpegurl` intent-filter bloğu kaldırıldı.
- `AccessMedia.kt`, `HayalSetup.kt` ve `Pages.kt` ayar yönlendirmeleri `openSystemSettingsSafe` ile güçlendirildi; DND fallback çökme riski giderildi; kısıtlı ayar iletişim kutusu, bildirim izni başlatıcısı ve Fire TV/eski bildirim erişimi yedek intent'leri güvenli hale getirildi.
- `HayalNotificationListener.kt`, `NotificationUi.kt`, `MainActivity.kt`, `TvHome.kt` ve `Pages.kt` içinde okundu/okunmadı rozet sayısı, açılan bildirimi otomatik okundu işaretleme, `Tümünü okundu say`, uygulama filtresi ve uygulama bazlı sessize alma eklendi.
- `Advanced.kt`, `MainActivity.kt` ve `HayalRemoteAccessibilityService.kt` içinde uzun basma, çift basma, Menü çift basma ve Geri kurtarma süreleri ayarlanabilir hale getirildi (varsayılanlar korundu).
- `haycast-pwa/` ve `cloudflare/haycast-relay/src/index.ts` dosyaları `app/src/main/assets/haycast/` (v62) ile eşitlendi; `scripts/check_haycast_remote.py` güncellendi ve doğrulandı.
- [ ] Gerçek Android TV / Google TV / Mi Box / Mi Stick / Fire TV ve telefonda izin yönlendirmelerini, varsayılan launcher/açılış davranışını, kumanda tuş zamanlamalarını, Açık Uygulamalar ekranını, bildirim dinleyiciyi ve HTTPS HayCast PWA kurulumunu test et.
- [ ] GitHub Actions üzerinde kalıcı `release` imzalı APK ve `androidTest` koşularını doğrula (bu ortamda `adb`, emülatör ve GitHub uzak deposu yoktur; hiçbir değişiklik GitHub'a gönderilmedi).

## HayBook güncel devam noktası — 20.12.2026
- Tam ekran kitaplık, kapanır yan menü, üst arama ve filtre, okuma geçmişi, yatay kategori rafları ve kitap kapakları kodlandı. Beş özgün Türkçe kısa masal ilk açılışta çevrimdışı eklenir. Katalog rafları ilk beş farklı başlığı gösterir; katalog kayıtları indirme gerektirir.
- HayUniverse ekranları ve kalıntı birim testi kaldırıldı; önceki #6605 derlemesi eski HayUniverseMathTest.kt nedeniyle başarısızdı. Yeni derleme sonucu henüz doğrulanmadı.
- Dinî ve tarihî kitaplarda doğrulanmış Gutenberg kayıtları ve beş Türkçe klasik hikâye için uygulama içi indirme altyapısı eklendi. Tüm eserlerin telifsiz tam Türkçe baskısı henüz mevcut değil.
- Sayfa geçiş animasyonu ve kapatılabilir sentezlenmiş kâğıt sesi eklendi. Gerçek cihazda odak, kaydırma, indirme, animasyon ve ses testi bekliyor.
- [ ] Son kaynak commit c564d4c2d5fc758c30a67c52e0c6389a08bf0f23 için CI ve APK yayını doğrula; yeni derleme hatası varsa düzelt.
- [ ] Daha çok doğrulanmış Türkçe dinî, tarihî ve eğitim kitabı ile gerçek bağımsız çevrimdışı anlatıcı modellerini ekle. Favori ve okuma geçmişi rafları gerçek kullanım verisiyle dolmalı; sahte veri ekleme.



> **Yalnızca açık/eksik/iyileştirme bekleyen işler tutulur.** Tamamlanan işler bu dosyanın görev listesinden çıkarılır; yalnızca gerektiğinde kısa doğrulama geçmişinde tutulur.
> Ana açık işler listesi: [docs/ROADMAP_MASTER.md](docs/ROADMAP_MASTER.md)
> Repo: `yataypak/HayalOSLauncher` · Çalışma dalı: `main`

## Son teknik denetim

- İlk bölüm bölüm kod denetimi: [docs/TECHNICAL_AUDIT.md](docs/TECHNICAL_AUDIT.md)
- Denetim kapsamı: ana ekran, temalar, Oyun Merkezi, HayTv Player, HayStore, ayarlar, güncelleme/yayın, güvenlik ve test kapsamı.
- Denetimde bulunan açık uyumsuzluklar raporda kanıt ve test durumu ayrı tutularak kaydedildi.

## Yeni sohbet için talimat

Kullanıcı "HayalOS Launcher projesine kaldığımız yerden devam et" dediğinde:
1. Önce `docs/ROADMAP_MASTER.md` ve bu dosyayı oku.
2. GitHub'da güncel `main` HEAD'ini ve son Actions sonuçlarını kontrol et.
3. Açık listede zaten tamamlanmış bir işi tekrar yapma; gerçek duruma göre listeden çıkar.
4. Öncelik bölümündeki ilk açık ve güvenli işe geç.
5. Kullanıcıdan daha önce verdiği gereksinimleri yeniden isteme.
6. Her oturum sonunda bu dosyayı güncelle; tamamlanan işi açık listeden kaldır ve yeni sohbet için net devam noktası bırak.

## Güncel öncelik — HayBook ve HayCast (20.12.2026)

- Doğrulanmış derleme: #6597, [Actions](https://github.com/yataypak/HayalOSLauncher/actions/runs/50657164344), bağımsız kitaplık/okuyucu, sesli sınav ve HayCast PWA v62 kodu. Gerçek cihaz testi bekliyor.
- HayUniverse ekran yönlendirmesi, HayBook menü girişi, iki Kotlin modülü, ikon ve tespit edilen ülke verisi kaldırıldı. HayBook gamepad yönleri kendi işleyicisine taşındı. Depo ağacının tamamı taranamadığından başka kalıntılar için kontrol açık.
- HayBook tür bazlı otomatik anlatım, çocuk/uyku masalı dahil 12 profil ve cümleye göre hız/ton eklendi. Commit: 70b099370fa900dff582d887e9ebdc77d8dfeb4b. Derleme #6605: [Actions](https://github.com/yataypak/HayalOSLauncher/actions/runs/50658542070).
- [ ] Son APK derlemesini, imzalı yayını ve gerçek TV/telefon üzerinde kumanda, sesli sınav, çift sayfa takibi ve HTTPS PWA yüklemeyi doğrula.
- [ ] Gerçek bağımsız Türkçe çocuk/masal ses modellerini lisans, cihaz ABI ve RAM kullanımına göre incele; Android TTS motoru veya uygulamaya gömülü güvenli çevrimdışı sentezle bütünleştir. Mevcut profiller hız/ton ayarlarıdır, yeni ses modelleri değildir. Sherpa/Piper bağlantıları dış kurulum içindir.

## Şu anki devam noktası

**Öncelik 1 — Oyun Merkezi'nin gerçek oynanış ve kontrol uyumluluğu**

- [ ] Yeni Oyun Merkezi'ndeki her oyunun açılış, oynanış, geri dönüş ve durum kaydetme davranışını denetle.
- [ ] TV kumandası/D-pad, gamepad, fare ve telefon dokunmatiğiyle tüm oyunları kontrol edilebilir hale getir.
- [ ] Hazır, lisansı uygun Android/Android TV oyun projelerini kaynak kodlarıyla incele ve launcher içine doğrudan entegre edilebilecekleri seç.
- [ ] Telefonla katılım ve çok oyunculu oda/koltuk sistemi için teknik uygulamayı tamamla.

## Modül bazında açık durum

| Modül | Açık kalan işler |
|---|---|
| Oyun Merkezi | Oynanış/kontrol testleri, açık kaynak oyun entegrasyonu ve telefon bağlantısı |
| HayTv Player / IPTV | Gerçek kaynaklarla mod, kontrol, EPG, kaynak merkezi ve cihaz testleri |
| HayStore | Katalog/indirme/kurulum akışı, imza doğrulama ve cihaz testi |
| Ana ekran | Poster doğruluğu, desteklenen uygulama içerikleri, raf ayrımı, dock/odak ve cihaz regresyonu |
| Temalar | Kalan renk/odak tutarsızlıkları ve tema kalıcılığı |
| Ayarlar | Eksik veya çalışmayan kontrollerin denetimi ve düzeltilmesi |
| Güncelleme / yayın | En yeni sürüm keşfi, kurulum, imza ve APK/ZIP doğrulaması |
| Genel kalite | Android 8+, Android 13 cihaz, TV/Box/tablet/telefon, performans ve hata testleri |

Detaylı maddeler ve öncelik sırası `docs/ROADMAP_MASTER.md` dosyasındadır. Tamamlanan işler burada tekrar listelenmez.

## Son doğrulanmış uygulama durumu

- Oyun Merkezi'nin yeni TV-first kütüphane arayüzü commit edildi.
- Kaynak commit: `0aa44e960b3c49a440d8cde204cb726418d0a9ec`
- Build #3642: başarılı.
- Actions: https://github.com/yataypak/HayalOSLauncher/actions/runs/49495623412
- Üretilen artifact'ler:
  - `HayalOS-signed-release-APK-3642`
  - `HayalOS-debug-APK-3642`
- İmzalı Release artifact SHA-256: `0f010bacc7605c458883a674d645f2789b1842291c517311cfe09da7e0bc70b4`
- Gerçek cihazda kurulum ve görsel/oynanış testi: henüz yapılmadı.
- Sonraki kod değişikliğinden önce güncel `main` HEAD'i ve Actions durumu tekrar kontrol edilmelidir.

## GitHub merkezli geliştirme altyapısı

- Copilot talimatları: `.github/copilot-instructions.md`
- Standart görev şablonu: `.github/ISSUE_TEMPLATE/development-task.yml`
- PR kontrol listesi: `.github/pull_request_template.md`
- Issue şablonu yönlendirmesi: `.github/ISSUE_TEMPLATE/config.yml`
- Android CI artık `main` hedefli Pull Request açıldığında da derleme başlatır.
- PR derlemelerinde release imza anahtarını yapılandırma adımı devre dışıdır; PR koduna imza sırları verilmez.
- Kod yazan Copilot ajanı için depo talimatları hazırlandı. Ajanın gerçekten çalışması, GitHub hesabında Copilot Coding Agent erişiminin ve repo ayarlarında etkinleştirilmesinin ardından mümkün.
- PR'lar otomatik birleştirilmez; `main` dalı insan incelemesi ve onayıyla korunur.

## Güncelleme kuralları

- Tamamlanan maddeyi `docs/ROADMAP_MASTER.md` açık görev listesinden kaldır.
- Yeni bulunan gerçek eksikliği ilgili bölüme ekle.
- Tamamlanan işi açık görev olarak tutma.
- Her kapanış için commit SHA, Actions run, APK/ZIP ve cihaz testini ayrı kaydet.
- Build başarılı olsa bile cihaz testi yapılmadıysa açık cihaz doğrulamasını koru.

## HayTv — kullanıcı önceliği (18.12.2026)

Bu oturum kullanıcının açık talebiyle HayTv/Canlı TV'ye ayrıldı; diğer modüllerin görevleri korunuyor.

- Son doğrulanmış HayTv derlemesi: `4a07fb302a53377e82cef40c9fac436856d27d42`, Actions [50348004169](https://github.com/yataypak/HayalOSLauncher/actions/runs/50348004169), başarılı; cihaz testi yok.
- Main üzerinde aşamalı kaynak açılışı, son içerik önceliği, EPG indeksleme, kategori erişimi, sayaç optimizasyonu, duraklatmaya duyarlı kurtarma, ses odağı ve panel gizleme ayarı işlendi. Son kod commit'i `95f2107d6563583ceedf2a65c9fbe1a1ed547c41`; birleşik derleme ve cihaz doğrulaması açık.
- Büyük metadata katalog geçişi ayrı `haytv/catalog-index` dalında, taslak [PR #23](https://github.com/yataypak/HayalOSLauncher/pull/23). SQLite kaynak bazlı atomik güncelleme, toplam kayıt sayısı ve sayfalama, 100.001 kayıt Android testi eklendi; test henüz çalıştırılmadı. Oynatılabilir katalog ve parser hâlâ RAM tabanlı; metadata PR'ı tam Paging geçişi değildir.
- Sıradaki açık işler: önce yeni main derlemesinin hatalarını gider, PR derlemesi ve cihaz testi; sonra oynatılabilir katalog için şifreli veritabanı/Paging, kalıcı kimlik ve favori göçü, akış tabanlı JSON, hızlı arama, ithalat sayacı/iptal/geri alma. Ardından oynatma/odak regresyonları, EPG zaman çizelgesi ve kayıt, kaynak protokolleri, codec/ses/altyazı/istatistikler, film/dizi ve cihaz kapasitesine göre çoklu ekran. Yeni kontroller gerçek işlevlere bağlanmalı.
- Ana ekran, temalar ve mevcut HayTv görünümü değiştirilmemeli. Yeni geniş refaktörleri ayrı dalda test et; doğrulanmadan kapatılmış sayma.

## HayTv — son devam kaydı (18.12.2026)

- Son başarılı main build: [50358229256](https://github.com/yataypak/HayalOSLauncher/actions/runs/50358229256), commit `606494368bce8073919266b3e6e052dddbda9606`. EPG, altyazı, istatistikler derlendi; cihaz testi açık.
- SQLite PR #23 dalı main ile birleştirme çakışması giderildi: `948eb54b865b3e00b729cbb32ba5fa3d77de4383`. [APK derlemesi](https://github.com/yataypak/HayalOSLauncher/actions/runs/50360236126) ve [100.001 kayıt emülatör testi](https://github.com/yataypak/HayalOSLauncher/actions/runs/50360236292) devam ediyor. PR henüz birleştirilmedi; oynatılabilir katalog tam SQLite/Paging geçişi eksik.
- Main üzerinde uyumlu şifresiz MPEG-TS HLS için kalıcı ön plan kaydı, Kayıtlarım, oynatma/silme, depolama sınırı ve ebeveyn kilidi eklendi. Son kod commit'i `39c03ba3aaed45b30e40b3225d043e69800b6f40`; [50360648997](https://github.com/yataypak/HayalOSLauncher/actions/runs/50360648997) derleme bekliyor. Gerçek cihaz doğrulaması yok.
- Kalan: yeni derleme hatalarını düzelt, SQLite testlerini tamamla ve güncel main ile uyumlu halde birleştir; oynatılabilir katalog Paging, kalıcı kimlik/göç, akış JSON, kaynak bazlı arama; kayıt zamanlama/USB; kanal düzenleme ve profiller; ses/altyazı senkronizasyonu; ağ medya kaynakları; gelişmiş çoklu ekran, performans ve regresyon testleri. Mevcut görsel tasarımı koru.


## HayCast kurtarma

Doğru temel: `9ee8d127cdfab82848ac524809a8aa83d99382b4` (son başarılı doğru APK 6263). Eski main: `806a78af34ef225d746a6fe3fb7d3d7b8ea343d9`. Her iki dal yedeklendi. Yeni kurtarma dalında HayTv/Iptv/MainActivity/SourceCenter üç yönlü birleştirildi; HayCast, YouTube, tema ve telefon bağlantısı dosyaları doğru dal üzerinden korunuyor. SQLite metadata indeksi oyuncu ve seçili ana ekran kartlarının cast alanı dahil korunarak aktarıldı. Eski SQLite 100.001 kayıt emülatör testi başarılı (50360236292); birleşik sürüm henüz derleme ve cihaz doğrulaması bekliyor.

## İsteğe bağlı bileşenler — 18.12.2026
- Kullanıcı kararı: yerleşik VPN kaldırılır; HayCast, çeviri ve diğer hazır özellikler korunur.
- VPN hizmeti, katalog, kaynak alt modülü ve Gradle bağımlılığı kaldırıldı. DNS ekranı, yerel tercih kodu, uzaktan katalog ve ayarlar rotası da kaldırıldı. Harici VPN uygulamaları için çocuk profili engeli VPN motoru değildir ve korunur.
- Vosk/JNA ve LibretroDroid ayrı, aynı imzalı APK bileşenlerine taşındı. Kullanıcı ilk kullanımda indirme/Android kurulumunu onaylar; model ve konsol çekirdeği gerektiğinde indirilir.
- Bileşen ABI v1 için GitHub Release ayrı etiketi: hayalos-components-v1; ana güncelleme varlıkları değişmez.
- 6384 build (50381380826): Debug ve Release APK, ayrı bileşenler, ana APK'da kaldırılan motorların bulunmaması, hazır WebRTC/ML Kit ve imza doğrulaması başarılı. Release 130.45 MB, Debug 139.95 MB, ses APK 13.77 MB, oyun APK 2.96 MB. Bağımsız testte bileşen yükleme testleri geçti; iki eski widget/sahne testi başarısız kaldı.
- Yeni 10 adımlı animasyonlu kurulum ve ayrı tema galerisi işlendi; DNS ekranı/rotası/kataloğu ve eski SU dinleme kodu kaldırıldı. DNS kullanıcı tercih dosyası temizlenir, Android'in kendi Özel DNS ayarı değiştirilmez. WRITE_SECURE_SETTINGS ADB yönetiminde hâlâ kullanılmaktadır.
- [ ] DNS ve kurulum sonrası son APK derlemesi, gerçek cihazda ekran/odak, izin ve bileşen kurulum/iptal, eksik/yanlış imza, ARM32/ARM64 testleri; eski widget/sahne hatalarının çözümü. Yeni kod doğrulanmadan main'e alınmaz.

## Birleşik HayalOS ana görünümü — 19.12.2026
- Kullanıcı tarafından onaylanan tek Mosaic ana ekran düzeni: solda afiş, sağda 3×2 devam kartı, dikey raf başlıkları, bitişik renkli kategori şeritleri, yatay kesik köşeli Dock.
- Eski tema seçenekleri yerine RENKLİ/DARK, LIGHT, İSLAMİ, UZAY, MİSTİK, GÜNBATIMI, SAHİL, AŞK ve DOĞA; aynı canlı arayüz ve veriler, sadece renk/zemin değişir. Eski kimlikler kayıt uyumluluğu için içsel olarak korunur.
- Kod temelli dekoratif arka planlar; maketlerdeki film görselleri sabit kaynak olarak eklenmez.
- [ ] Derleme, gerçek cihaz ekran görüntüsü ve referansla görsel karşılaştırma, tüm bileşenlerin bağımsız yönetimi; mevcut ana işlevler ve kayıtlar korunur.

- Ortak ana ekran editörü eklendi: Dock kapalı olsa da erişilebilir; ana bölümler ve üst düğmeler görünür/gizli yapılabilir. Normal radyo ve ek widget rafları varsayılan kapalı. Favori raflarının görünüm kimlikleri ayrılıyor. Serbest taşıma/yeniden boyutlandırma ve tüm bireysel kart kontrolleri henüz tamamlanmadı.


## Ana dal birleştirme — 19.12.2026

- Onaylanan 6401 tasarım kaynağı: `472820bea1ed6fd96f3a43147ba2054382a5b2cd`.
- İmza ve indirme hızlandırma kaynağı: `9606c1bdb361d0d5d169a9af3e963d4e11a2ea72`.
- Yeni tema, DNS/VPN temizliği, isteğe bağlı bileşenler ve güncelleme güvenliği tek main ağacında birleştirildi. Yeni CI ve cihaz testi henüz doğrulanmadı.
- APK yayınları yalnızca main üzerinden yapılmalı. Eski dallardan APK yayınlanmamalı.


## 19.12.2026 — son kullanıcı denetimi ve düzeltmeleri
- Main kaynak geçmişi korunuyor; 6401 tasarımı ve güncelleme düzeltmelerinden geri dönüş yapılmadı.
- `249ff179`: ana ekran raf sıralaması ve tema şematik önizlemesi, Player çekmecesinde odak izolasyonu, eski 5.000 kayıtlı şifreli cache yolunun ortak parçalı depoya yönlendirilmesi.
- `59b1a286`: dosya olarak APK kaydetme ve Güncelle düğmelerinde ortak doğrulamalı hızlı indirme motoru, aktarılan bayt/hız/ETA.
- `cf379e6`: raf sıralaması ve 5.001 kayıt regresyon testleri, EPG kenara yaslanan tam yükseklik, hız ölçümü düzeltmesi.
- Kurulum rehberine kumanda/dokunmatik seçim alıştırması eklendi; yeni ana APK push derlemeleri main ile sınırlandı.
- Açık: önceki onaylı asıl görsel referanslarla piksel/görünüm doğrulaması, tam bağımsız öğe konumu/ölçek, gerçek Android TV kumanda/izin/kurulum testi, büyük oynatılabilir katalog için tam SQLite/Paging ve akış JSON; zamanlanmış kayıt/USB, gelişmiş kanal/profil, AV senkron, ağ medya sunucuları, HayCast cihaz testi ve eski dalların güvenli silinmesi. Bu işler tamamlanmış sayılmamalı.


## 19.12.2026 — genel denetim düzeltmeleri
- HayStore ve Oyun Merkezi rotaları ve erken dönüş engelleri kaldırıldı; mevcut modüller geri erişilebilir. HayStore gerçek APK imza doğrulaması apksig ile güçlendirildi.
- Dock yatay genişliği kullanılabilir alana göre, dikey genişliği ölçekle değişir; düzenleyici için alan ayrılır. Ana ekran ve üst menü tercih dosyaları görünüm yedeğine eklendi.
- Player PIN, bilgi, geçmiş, yedek ve altyazı pencereleri açıkken otomatik gizleme zamanlayıcısı durur. IPTV kaynak önbelleğinde 12 dosya sınırı yerine 30 günlük süre kullanılır.
- Kaynak kontrolü geçti; Android derleme, tam test ve cihaz doğrulaması açık. 141 maddelik planın kalanları kapatılmadı.

- HayCast Player girişinde tek komut yuvası yerine 16 öğelik sıralı kuyruk; oyun kontrolünde tek tüketici ve mevcut HayCast eşleştirmesini koruma. Kaynak regresyon kontrolleri Android CI başlangıcına eklendi. Android derlemesi ve cihaz doğrulaması açık.

- HayStore indirmelerinde kalıcı indirme kimliği/paket/sertifika kaydı, birden fazla indirme, yalnız mağaza indirmelerinin görünmesi, iptal/silme ve açık kullanıcı onayıyla IO üzerinde APK paket+imza doğrulaması eklendi. Derleme ve cihaz testi açık.


## Kullanıcı kararı — HayPlayer / HayLife / HayCast
- HayStore ve yerleşik Oyun Merkezi kapsamdan çıkarıldı; kaynak, rotalar, kurulum/rehber ve retro motor CI bağımlılıkları kaldırıldı. Kurulu üçüncü taraf uygulamalar/oyunlar, çocuk profili ve genel kumanda desteği korunur. Eski kullanıcı verileri silinmez.
- Dokuz tema aynı Mosaic düzenini korur. Üst menü HayPlayer, HayLife, HayCast; HayalOS vektör logo paletinden üç yeni hafif ikon. HayLife mevcut widget'ları yalnız seçili detayda oluşturur. HayCast Android belge/USB seçicisini ve mevcut HayPlayer'ı kullanır.
- APK derlemesi, yeni ekranların gerçek cihaz testi ve ikonların görsel doğrulaması açık. Önceki HayStore/Oyun Merkezi geliştirme işleri kullanıcı kararıyla iptal; kalan bağımsız görevler korunur.

- Eski mağaza/oyun açık görevleri yol haritasından çıkarıldı; ekran görüntüsü otomasyonu HayLife/HayPlayer/HayCast'e yönlendirildi. Üç yeni menü adının Hay öneki tema vurgusuyla, kalan kısmı ortak yazı stiliyle çizilir.

## Ortak profesyonel arayüz — 19.12.2026
- Başlangıç 6432 (başarılı). Dokuz temanın ortak yüzey, kenarlık, odak renkleri eklendi. Ana ekran mevcut yerleşim ve kişiselleştirmeyi korur; üst menü, raf ve kategori yüzeyleri sadeleştirildi. HayPlayer tek yatay kanal şeridi, bitişik medya/kategori şeritleri, mat video üstü kontroller; dikey şerit kodu kaldırıldı. Oynatma, kaynak, favoriler, EPG ve diğer işlem callback'leri korunur. HayLife, HayCast, Uygulamalar, Ayarlar, ilk kurulum ortak yüzey/arka plan stillerine geçirildi. Tam görsel eşleşme, cihaz odak/ölçek testleri ve derleme doğrulaması açık; kalan işlevler kapatılmadı.

- Afiş/Devam paneli oranı yaklaşık 49/51; kategori şeridi renkleri mat ve doygun; ana ekran, HayLife, HayCast, uygulamalar, ayarlar ve arama ortak navigasyon kullanır. HayPlayer tam ekran bağımsız kalır. Dar Player medya şeridi yatay kaydırılabilir. Üç marka ikonu tek renk düz vektör. Görsel ve cihaz doğrulaması açık.


## 19.12.2026 — Klasik Altın ve Suluboya (ilk uygulama)
- Dokuz mevcut tema korunarak iki sanat teması eklendi. Katalog, eski seçim göçü, ortak renk/yüzey/odak, kodla çizilen parşömen ve boya dekoru, temaya özel yatay ekran yan navigasyonu, afiş oranı/yazısı, raf başlıkları ve kategori kapsülleri güncellendi. Mevcut HayPlayer/HayLife/HayCast/uygulama/ayar rotaları korunur.
- Açık: referansların tam kompozisyonu, dekoratif gerçek doku ve tüm ekranların ayrı görsel düzenleri, tema galerisinin birebir önizlemesi, kullanıcı tercihleriyle regresyon, derleme ve cihaz karşılaştırması. İlk uygulama piksel eşleşmesi olarak kapatılmadı.


- 19.12.2026: 6436 Kotlin derleme hataları (Player RowScope ve ana ekran/kabuk parantezleri) 1c068b5 ile düzeltildi. İki sanat teması için köşe bezemesi, kâğıt tanesi ve boya lekeleri, kart odak çerçevesi, Dock biçimi, ortak panel ve başlıklar, Player video üstü okunaklı tema şeritleri geliştirildi. Mevcut 9 kimlik korunur. Tam piksel eşleşmesi, gerçek cihaz görüntüsü, tüm ekranların bağımsız tasarımı ve başarılı son APK hâlâ doğrulama gerektirir.


## 19.12.2026 — Onaylanan iki sanat referansının yerleşim ayrımı
- Başlangıç APK #6438 başarılı. Klasik Altın ve Suluboya için kanal rafına bitişik gerçek uygulama dock'u, tema bazlı uygulama biçimleri, büyük afiş metni/açıklama ve boya-varak katmanı, klasik yan menüde widget kısayolları, raf etiketleri ve kontrast geliştirildi. Mevcut kaynaklar ve rota davranışları korunur; ekran görüntüsü arka plan olarak kullanılmaz.
- Açık: referansların tam sanat dokuları ve bağımsız ekran kompozisyonları, cihaz karşılaştırması, son derleme. Bu çalışma tam birebir kabulü değildir.


## Bildirim, ayarlar ve HayCast PWA düzeltmeleri
- Bildirim köprüsünde sıralı olay geçmişi, tek heads-up mekanizması, izin/bağlantı durumu, yerel test ve yeniden bağlanma; önceki çift popup kaldırıldı. Android özel erişim onayı kullanıcıya aittir.
- Ayarlar satırları ve panelleri tema yüzeylerine bağlandı, bildirim merkezi ortak kabukta.
- PWA kurulum ve güncelleme bildirimi, tam ekran/standalone algısı, elle kontrol, güvenli bağlam, scope bazlı cache ve Worker statik dosyalarının senkronu düzeltildi. ZIP main'de elle tetiklemede de yayınlanabilir. Worker canlı dağıtımı, cihaz testi ve CI doğrulaması açık.


## Referanslardan gerçek sanat varlıkları ve ayrı ana ekran başlığı
- Kullanıcı tarafından yüklenen iki görselden ayrı kâğıt, bezeme, altın eğri, suluboya, köşe ve afiş sanat parçaları kesilerek atlas olarak eklendi. Bunlar statik ekran görüntüsü değil; gerçek widget, menü, afiş, kart, kaynak ve odak bileşenleri ayrı çizilir.
- Klasik Altın/Suluboya için ayrı üst başlık, arama, gezinti, gerçek raf bağlantıları, orana göre sol menü, raf ölçüleri, ikon yüzeyleri ve varsayılan raf sırası. Önceki dokuz tema korunur.
- Atlas düşük çözünürlüklü kaynak parçalarıdır; nihai tam çözünürlüklü sanat paketi, bütün ekranların tek tek özgün yerleşimi, başarılı derleme ve görsel cihaz karşılaştırması henüz açık. Piksel eşleşmesi doğrulanmadı.

- Orijinal referanslardan 12 navigasyon simgesi ayrı bitmap atlasına alındı. Altın menü ve widget paneli ayrıldı; Suluboya navigasyon film/dizi/kanal raflarına bağlandı. Ortak buton, panel, HayLife, HayCast ve Player kontrol yüzeyleri tema bazlı şekil ve çerçevelere bağlandı. HayStore örneği gerçek kurulu uygulama merkezine, Oyun gerçek oyun filtresine bağlı; kaldırılmış mağaza rotası geri getirilmedi. Cihazdaki nihai görsel benzerlik ve tam ekran kapsamı doğrulanmadı.


- Klasik Altın/Suluboya için ayrı üst durum yerleşimi, gerçek saat/tarih, özel çizilen hava ve cami simgeleri, namaz/imsak satırı, ezan kontrolü, profil çerçevesi, bildirim ve hızlı ayar erişimi; hava/namaz widget içeriğinde tema tipografisi ve okunabilir yüzeyler. Mevcut dokuz tema için eski yollar korunur. Görsel cihaz testi ve derleme açık; referansta bulunmayan namaz bileşenleri temanın görsel diliyle tasarlandı. Tam piksel eşleşmesi iddiası yok.


## 19.12.2026 — Signature ana tema yeniden tasarımı
- Başlangıç APK 6446 başarılı. Kullanıcı isteğiyle yalnız midnight ana tema kimliği korundu ve Signature olarak yeniden tasarlandı: grafit/gece mavisi, yumuşak renk paleti, ayrı yatay navigasyon ve durum alanı, büyük hero, yatay raf başlıkları, modern kategori kapsülleri, yeni kart ve dock yüzeyleri, sade odak ve ayar satırları. Mevcut kaynak, izleme, uzun basış ve modül callback'leri korunur. Diğer 10 tema korunması hedeflenir. CI ve TV/telefon görsel testi açık; ayrı HayPlayer/HayLife/HayCast ekranlarının tam Signature yeniden tasarımı henüz açık.


## 19.12.2026 — Kullanıcı kararı: tek onaylı mat lacivert arayüz
- Önceki tema kataloğu yerine tek midnight görünümü. Eski indeksler 0'a taşınır; kullanıcı kaynakları ve kayıtları silinmez. Marka yazısız tek yatay üst menü, hava/saat, iki sütunlu devam kartları, dikey raf başlıkları, her rafın kategori şeridi, eşit kenarlı dock, mat renkler ve ortak Material/panel/ayar yüzeyleri uygulandı. Önceki 6447 Kotlin import hatası giderildi. Eski tasarım kodları uyumluluk için şimdilik erişilemez olarak korunur. Yeni APK, gerçek ekran görüntüsü karşılaştırması ve tüm bağımsız alt ekranların tam görsel denetimi açık.

- Tek görünümde varsayılan 4 devam kartı, film/dizi/kanal öncelikli sıra, bütün dock genişliği ve Ayarlar erişimi; mevcut kullanıcı kart sayısı ve raf sırası ayarlanabilir. Uygulama merkezi, widget yüzeyleri, HayPlayer kontrolleri, HayLife simgeleri ve bildirim kartları mat palete bağlandı. Eski tema indeksleri için kaynak ve Android testleri güncellendi. Cihaz doğrulaması bekliyor.


## 19.12.2026 — Dock düzeltmesi
- Kullanıcı isteğiyle yatay dock içindeki Ayarlar düğmesi ve ayrılan alan kaldırıldı; tek tema yatay dock genişliği %100, uygulama kartları gerçek satır genişliğine göre dağıtılır, dar ekranda yatay kaydırma korunur. Tümü ve uzun basış düzenleme çalışmaya devam edecek şekilde kod korundu. Ayarlar erişimi saat/profil panelinde kalır. #6449 derleme hatası eksik Favorite importu; önceki c427908 commitinde giderilmişti. Yeni CI ve cihaz doğrulaması açık.


## 19.12.2026 — Signature tema ailesi
- #6451 başarılı: tam genişlik ve Ayarlar düğmesiz dock. Ana temaya 15 yeni görsel varyant eklendi: Doğa, Aşk, İslami, Uzay, Light, Teknoloji, Sanat, Hayvanlar, Tarih, Galatasaray, Fenerbahçe, Beşiktaş, Trabzonspor, Gün Batımı, Sahil. Ortak yerleşim, raf, dock ve widget düzeni; renk paletleri ve çizimli arka planlar tema bazlıdır. Takım görselleri resmi logo olmadan renklerle yorumlandı. Yeni seçimler kalıcıdır; eski indeksler ana temaya döner. Derleme ve cihaz karşılaştırması açık.


## 19.12.2026 — Onaylı tematik görseller
- #6452 başarılı. Ana palet korunur. Onaylanan konseptler ayrı tam ekran Canvas sahneleriyle yeniden yorumlandı; orman/şelale, gül, cami silueti, galaksi, açık dalgalar, devre, boya, safari, stadyum ve tarih haritası. Film afişleri ve kontroller canlıdır; maket ekran görüntüsü gömülmez. Light kategori kontrastı, tema yüzeyleri ve tam ekran sistem çubuğu/tuval davranışı güncellendi. Dört takım ile gün batımı/sahil varyantları korunur. Kaynak sahneleri maketlerin piksel kopyası değildir; yeni CI ve cihaz karşılaştırması açık.


## 19.12.2026 — Film/dizi ve izlemeye devam veri akışı
- #6453 başarılı. Ana ekran katalog yenilemesi kullanıcı kaynaklarının tamamını kapsar; Stremio ana ekran önizlemesi sınırlı ve kaynaklar birbirinden bağımsızdır. HayPlayer gerçek oynatma ve konum bilgisi ayrı metadata geçmişine bağlandı; eski film resume kayıtları katalogda bulunursa taşınır. Devam kartlarında rastgele uygulama/oyun/kanal önerileri yerine gerçek izleme ve Watch Next kayıtları; bölüm açılışı kayıtlı bölüm kimliğine yönlenir. Cinemeta yalnız kurulu Stremio ile gösterilir; üçüncü taraf uygulamaların erişim izinleri ve yayınladığı veri ile sınırlıdır. CI ve cihaz/gerçek kaynak doğrulaması açık.


## 19.12.2026 — Uygulama merkezi kategorileri ve klasör/grup yönetimi
- `eac73644`, `a70cbd09`, `4d6f6bd6`, `5d304863`: yetkili tam uygulama envanteri (gizli kategori), kategori içi arama, yatay kategori şeridi, ayrı açılabilir klasör/grup kartları, mevcut klasör/gruba doğrudan üyelik düzenleme ve çoklu uygulama atama, klasör adı/sekme düzeltmesi.
- Android bildirdiği uygulama kategorileri kullanılır; kategorisi bildirilmemiş uygulamalar Tümü altında kalır. Boş klasörler mevcut kayıt sistemiyle desteklenir; boş özel grupların ayrı kalıcı kaydı henüz eklenmedi.
- Açık: Actions derlemesi ve gerçek kumanda/dokunmatik cihaz testi, klasör/grup kayıt kalıcılığı, toplu seçim regresyonu. Film/dizi rafları, Devam Et, HayLife/HayCast/HayPlayer ve ayar işleri açık kalır.


## 19.12.2026 — HayLife yeniden düzenleme
- `e2696984`, `d61bcc47`, `ec97e011`, `ba35abf7`, `d2707925`, `8a937bd1`, `1c6be0e5`, `5b0ecba2`: mevcut 14 bileşen korunarak kategori, arama, kalıcı favoriler, bileşen görünüm ayarları ve tam ayrıntı ekranları eklendi. Kur’an, namaz ve modül ayarlarından geri dönüş düzeltilerek seçili HayLife ekranına dönülür. Zamanlayıcı sesli uyarısı çalışan launcher oturumu boyunca ekran bağımsızdır; özel süre ve uzun not görünümü eklendi. Dünya saati yerel takvim günlerini karşılaştırır; haber/spor yenilemeleri ayrıldı, hatada son veriler korunur. Ayrıntı akışında 8 kayıt sınırı kaldırıldı.
- Görünüm düzenleyicisi mevcut widget tercihleriyle ortaktır; ana ekran widget düzenine de etki edebilir. Zamanlayıcı işlemin sonlandırılmasına/cihaz yeniden başlatmasına karşı kalıcı alarm değildir. Kaynak veri erişimi, tüm modül ayarlarının işlevi, bağımsız HayLife widget tercihleri, Android derlemesi ve gerçek TV/telefon testi açık. `d2707925` Actions 50499433280 bekliyor olarak görüldü; son commit sonucu ayrıca doğrulanmalı.


## 19.12.2026 — Uygulamalar: kullanıcı düzeltmesi
- `6f10dfe9`, `2918bfd4`: ayrı klasör/grup kart ekranı ve tekrarlanan kategori seçici kaldırıldı; ana temanın arka planı korunarak mevcut uygulama kartları tek gridde gösteriliyor. Üstte yatay otomatik kategoriler ve kullanıcı grupları; seçili kategoriye göre filtre, kategori içi arama, grup oluşturma/düzenleme/silme, kaydetmeden uygulanmayan çoklu seçim. Mevcut klasör ve grup kayıtları korunur; yeni kişisel gruplar mevcut kalıcı klasör deposunu kullanır. Uygulama tek bir aynı tür gruba atanabilir, otomatik kategorisi değişmez.
- Android uygulama metadata kategorileri ile mevcut Kind sınıflandırması birlikte kullanılıyor. Kumandada kategori seçimi odağı zorla karta taşımıyor. Açık: son Actions ve gerçek cihaz testi, eski grup/klasör kayıtları ile kalıcılık regresyonu; önceki HayLife ve diğer modül açık işleri korunuyor.


## 19.12.2026 — Onaylı Uygulamalar ekranı
- Kullanıcı görsel referansı onayladı. `e3b7b287`, `1f8f4000`: ortak tema arka planı ve gerçek uygulama ikonları ile yatay kategori şeridi, geniş ekranda sol kısayollar, arama, isteğe bağlı grup/klasör önizleme rafı, yatay uygulama kartları, liste/ızgara ve kalıcı raf görünümü. Dar/kısa ekranda sol panel kaldırılır. Mevcut grup kayıtları, uygulama uzun basış işlemleri ve ikon ölçüsü ayarları korunur.
- Film/Dizi ve TV/Canlı sağlayıcı filtreleri bilinen paket/etiket eşleşmelerine dayanır; eksik tanımlanan uygulamalar Tümü/Video altında kalabilir. Görseldeki örnek uygulamalar, sahte güncelleme sayıları ve kaldırılmış mağaza geri eklenmedi. Gerçek cihaz ekran görüntüsü ve tasarım karşılaştırması, derleme, kategori doğruluğu, grup kalıcılığı ve kumanda/dokunmatik testleri açık. Önceki derleme 50500361778 beklemede görüldü.


## 19.12.2026 — Telefon ekranı taşması ve HayCast ortak PWA
- `b3a62853`, `9c5ec5e9`: ortak GlassButton içindeki fillMaxSize kaldırıldı; buton içerik yüksekliğiyle ölçülür, tema yüzeyi matchParentSize kullanır. Kullanıcının ekran görüntülerindeki 139 uygulamanın görünmemesi ve HayLife arama butonunun bütün ekranı kaplaması için ortak neden düzeltildi. Android ve TV/telefon görsel doğrulaması açık.
- `62135838`, `ab4291d6`, `f20e067b`, `f8ca2d03`: LAN eşleştirme çerezi gerçek değerle gönderilir, onay bekleyen telefon statik PWA kabuğunu açabilir (API izinleri korunur); LAN ve HTTPS adresleri ayrı ve canlı okunur. Onaylı LAN oturumu QR süresinden bağımsız, sunucu kapanana/iptale veya 24 saate kadar geçerli. Röle başlatma/kapatma/yeniden bağlanma tek denetleyicide; dar ekranda QR küçültüldü. Cihaz ve yarış durumu testleri açık.
- `22994a59`, `7d972c41`, `172f87b3`, `a97bca4c`, `590ba041`: APK, ZIP ve Worker statik PWA dosyaları aynı içerikte; v53 cache, durum isteği zaman aşımı ve çakışma koruması, uygulama listesi periyodik yenileme. Kaynak karşılaştırması dört dosyada eşit, 44 sabit komut sunucuda tanımlı, Player izinleri eşit. PWA Actions 50505544854 başarılı. Android Actions 50505623314 beklemede; canlı Cloudflare dağıtımı ve gerçek LAN/HTTPS eşleştirme, medya/ekran aktarımı doğrulaması açık.


## 19.12.2026 — Film ve dizi raflarının boş kalması
- `1fb1f38b`, `74158536`, `e23b846f`, `9c46f56e`, `ea4c2616`, `436c2fe1`: Cinemeta katalog kartlarının tek Stremio paketine bağlı filtresi kaldırıldı; kurulu sağlayıcıların gerçekten yayınladığı Android TV kartları ve kullanıcı kaynakları öncelikli, açık metadata önerileri tamamlayıcı. Stremio varsa içerik bağlantısı, yoksa yayın yeri arama bağlantısı kullanılır; öneri oynatılabilir yayın olarak etiketlenmez. Film/dizi katalogları ayrı paralel isteklerle yüklenir; kısmi yanıt diğer türün SQLite kayıtlarını silmez, başarısız/eksik önbellek iki dakika aralıkla yeniden denenir. Katalog manifestinde film/dizi top ve imdbRating kimlikleri doğrulandı; gerçek cihaz ağ erişimi ve APK testi açık. Netflix/Prime vb özel hesap kataloglarına erişim sağlanmış değildir; yalnızca Android TV'ye paylaştıkları içerik verileri okunur.


## 19.12.2026 — HayFeed: HayLife yerine kişisel akış merkezi
- `7577219c`, `5fc4feeb`, `1ba10f86`, `7ed0da0b`, `a7212843`, `22dba369`, `7a6aa871`, `f170c9f8`: HayLife sayfası HayFeed ile değiştirildi, eski navigasyon anahtarı korunarak tercih göçü gerektirmeden yeni ekran açılır. Ayarlar sol yan menüdedir; geniş ekran çift panel, dar ekran tek panel, video yatay görsel kartları. Forumlar, takip edilen konular, video, sosyal, siteler ve ilgi alanları ayrı bölümler. Kullanıcı kaynak ekler, düzenler, kapatır ve siler; HTTPS RSS/Atom ve standart HTML akış keşfi, YouTube UC kanal kimliği, kaynak başına hata durumu, önbellek, otomatik/elle yenileme, arama, okunmamış, kayıt/takip ve anahtar kelime filtresi. Kurulu uygulamalar yalnızca açık kullanıcı seçimi ve bildirim erişimiyle mevcut Android bildirimlerini sunar; bu içerikler HayFeed önbelleğinde tutulmaz. Eski ana ekran widget'ları kaldırılmadı; Altın tema hava/döviz tıklamaları kendi ayrıntı penceresini açar.
- Açık: gerçek RSS/Atom ağ ve Android cihaz testi, APK derlemesi, görsel referansın tam eşleşmesi, kaynak bazlı resmi hesap API entegrasyonları, forum konu yanıt sayaçları, arka plan bildirim/yenileme, yedek/geri yükle ve cihazlar arası eşitleme. HayFeed özel hesap veya uygulama içi kişisel akışları izinsiz çekmez; konu güncellemeleri kaynağın sunduğu verilerle sınırlı. Önceki HayCast ve medya rafı doğrulamaları açık kalır.


## 19.12.2026 — HayFeed açık kaynak ve hesap bağlantısı
- `27e01292`, `492dd7a5`, `5936ef9b`: RSS/Atom keşfine forum ve blog adayları, Mastodon profil RSS ve Bluesky resmi açık profil API okuma eklendi. Sol menü Hesaplar: Mastodon dinamik OAuth kayıt + PKCE ve sunucunun sunduğu manuel kod akışı; Android Keystore ile token şifreleme, kişisel ana akış, beğeni/beğeni kaldırma ve onaylı yanıt. Yanıt görünürlüğü doğrudan mesaj veya takipçilerle sınırlı; özel ana akış disk önbelleğine yazılmaz. Bağlantıyı kaldırma yerel tokenı siler; sunucuda yetki iptali kullanıcı tarafından yapılır. OAuth sunucu uyumluluğu, gerçek hesap işlemleri, Android derlemesi ve cihaz testi açık. YouTube/Bluesky hesap yazma yetkileri ve diğer sosyal platformların resmi uygulama kayıtları henüz yok; ücretli API zorunlu değil. Önceki HayFeed entegre kaynak görünümü korunur.


## 19.12.2026 — HayFeed birleşik platform merkezi
- `1beca908`, `d8ad14c1`, `685da8c7`: Telegram, WhatsApp, WhatsApp Business, Signal, Messenger, Discord, LINE, Viber için açık kullanıcı seçimine dayalı etkin Android mesaj bildirimleri; ayrı Mesajlar ekranı, varsayılan gizleme, mevcut bildirim eylemleriyle yanıt. Mesaj metni HayFeed önbelleğine yazılmaz; mevcut genel Android bildirim deposunun davranışı değişmedi. Mesaj ayrıntısı ve resmi web oturum pencerelerinde ekran yakalama engeli.
- Hesaplar/Kaynaklar üzerinden 13 platform profili: YouTube, Telegram, WhatsApp, Instagram, Facebook, X, TikTok, Reddit, Bluesky, Mastodon, Twitch, Vimeo, Dailymotion. Desteklenen yöntemler ayrı: açık akış, kurulu uygulama bildirimleri ve resmi site görünümü. Web görünümü hesap senkronizasyonu değildir; sağlayıcı izin verirse kullanıcı kendi oturumunu açar. Reddit topluluk RSS dönüştürme, resmi YouTube embed ve uygulama kimliği Referer başlığı. Mevcut Mastodon OAuth korunur.
- Açık: TDLib yerel bağımlılıkları ve Telegram uygulama kaydı, Google OAuth/YouTube Data API, Bluesky yazma OAuth, diğer platformların resmi izinleri, cihazlar arası mesaj eşitleme, gerçek hesap/oynatma/Android testleri. WhatsApp kişisel sohbet geçmişi için Cloud API uygun değildir. Yeni APK workflow: 50517638414; sonuç henüz doğrulanmadı.


## 19.12.2026 — HayFeed cihaz eşleştirme merkezi
- `07805f36`: Hesaplar > Cihaz eşleştirme: WhatsApp ve Telegram resmi web QR akışına kılavuzlu geçiş; HayCast genel kumanda eşleştirmesine ayrı bağlantı, özel mesajlara yeni aktarım API'si eklenmedi. YouTube Google TV OAuth device flow: gerçek sağlayıcı kodu, doğrulama URL/QR, zaman aşımı ve polling, salt okunur abonelik listesi ve seçili kanalları RSS kaynaklarına ekleme (en fazla 500 kanal). OAuth TV istemci kimliği/sırrı kullanıcı tarafından cihazda yapılandırılır, oturum bilgisi kalıcı saklanmaz. Google Cloud kaydı ve API etkinleştirmesi mevcut değilse yetkilendirme çalışmaz. Yorum/yazma scope eklenmedi. Telegram/WhatsApp WebView uyumluluğu, gerçek hesaplar ve son APK henüz doğrulanmadı. Telegram TDLib, Bluesky yazma OAuth ve diğer sağlayıcıların tam hesap API'leri açık kalır. Önceki içerik ayrıntısı APK workflow 50516090949 başarılı; yeni 50518147884 bekliyor.


## 19.12.2026 — HayFeed merkezi geliştirici yetkilendirmesi
- `08020ac1`: 50517638414 derlemesindeki önbellek Map türü/Pair önceliği Kotlin hatası giderildi. `f520a957`, `4da9bbeb`, `6f93ae13`, `c0a835a9`, `7fbb26f0`: ayrı Cloudflare HayFeed OAuth Worker kaynak kodu ve hız sınırı, cihaz kodu/abonelik aracısı. Kullanıcıya geliştirici istemci kimliği/sırrı sorulmaz; APK sadece HAYFEED_AUTH_URL Actions değişkeninden üretilen HTTPS adresi içerir. Worker sırları ve gerçek Google uygulama kaydı henüz yapılandırılmadı, canlı dağıtım yapılmadı. Salt okunur abonelik içe aktarma; token APK'ya verilmez. Yeni APK 50518730812 bekliyor. Türkçe geliştirici ve kullanıcı adımları docs/HAYFEED_API_KURULUM.md. TDLib, Bluesky OAuth, diğer sağlayıcıların tam hesap API'leri ve gerçek cihaz/hesap testi açık.


## 19.12.2026 — HayFeed API'siz bağlantı ve açık kaynak akış sistemleri
- `29719847`, `e3d10b91`, `72d8172f`: kullanıcıya ait isteğe bağlı YouTube OAuth, merkezi sunucu zorunluluğu kaldırıldı. `d4caa3f6`: API'siz web hesapları, resmi site/tarayıcı seçeneği ve kısayol yönetimi. Google girişleri gömülü WebView ile yapılmaz. `5a9dfb97`: RSSHub belgelenmiş rota + kullanıcı seçimi HTTPS sunucu, RSS-Bridge ve FreshRSS açık çıktı adresi, JSON Feed 1/1.1 ayrıştırma ve medya ekleri. Harici hizmetlerin kodu APK'ya gömülmedi, ortak sunucu/anahtar veya ücretli API gerekmiyor; üçüncü taraf sunucuların kullanılabilirliği ve veri izinleri kullanıcı seçimine bağlı. Eski 50518730812 APK workflow başarılı, yeni 50520238016 bekliyor; gerçek kaynak/cihaz testleri ve tam TDLib/OAuth yazma entegrasyonları açık.


## 19.12.2026 — Onaylanan HayFeed TV tasarımı
- `6a4fe8f0`, `bd875968`, `8e466c9f`: TV öncelikli tam ekran HayFeed. Geniş ekranlarda yan yana video, sosyal medya, forum ve haber/durum panelleri; seçili önizleme, etkileşim şeridi, forum kaynak seçimiyle konu oluşturma, platform kısayol rafı, takip/ilgi önerileri, gerçek saat ve mevcut hava durumu. Dar ekranda dikey paneller, temaya bağlı yüzey ve odak renkleri. Dosya HayFeedPage.kt olarak yeniden adlandırıldı; yeni hayfeed yönlendirmesi, eski haylife uyumluluk takma adı ve görünürlük tercihleri korunuyor. Mastodon/Bluesky sağlanan gerçek beğeni/yanıt/paylaşım sayaçları; bilinmeyen sayaçlar gizli. Yorum/tepki düğmeleri desteklenen yerel eylem veya kaynak etkileşim ekranını açar; bütün sosyal ağlarda yerel yazma API'si henüz yok. Önceki RSSHub/JSON Feed build 50520238016 başarılı. Yeni 50523207078 bekliyor; gerçek TV/telefon odak, görsel eşleşme, hesap/oynatma testleri açık. Canlı yayın istatistikleri kaynağa göre henüz yok; örnek tasarımdaki kurgusal sayılar kullanılmaz.


## 19.12.2026 — HayFeed derleme düzeltmesi ve yorum ekranı
- `d80c3d0e`: 50523207078 debug APK derlemesindeki BoxWithConstraints `maxHeight` implicit receiver Kotlin hatası giderildi; ölçü üst kapsamda yakalanır. `3e308eed`: Bluesky public getPostThread ve yetkili Mastodon status context üzerinden gerçek yorum/yanıt listesi (en fazla 100, disk önbelleği yok), Mastodon detayında ekran yakalama koruması; mevcut onaylı Mastodon yanıtı korunuyor. `812ba68e`: geri tuşu filtrelerden ana akışa döner, Keşfet boş ilgi listesinde içerikleri gösterir, gerçek etkileşim toplamıyla Popüler sıralaması, detay açılış durumu düzeltilir. Son APK 50524417904 bekliyor. Bluesky yazma, diğer sosyal ağların tam yerel API'leri, canlı yayın durumları ve gerçek TV/hesap testleri açık; önceki 50522915820 başarılı fakat son değişiklikleri içermiyor.


## 19.12.2026 — HayFeed yerel içerik okuyucusu
- `832498f3`, `0d0866a3`: Jsoup ile açık forum mesajları ve makaleler, yazar/metin/görsel, video/ses ve YouTube bağlantıları, sayfa geçişi ve RSS özeti. Akış URL'sinde giriş/hesap/dismiss-notice adresleri reddedilir; WebView notice yönlendirmesi engellenir. Tanınan oynatılabilir kartlar doğrudan HayFeed oynatıcısını açar. `dfeba2ca`: GitHub/GitLab araştırması docs/HAYFEED_ACIK_KAYNAK.md. Flare, Readability4J, TDLib, Matrix SDK, PeerTube ve diğerleri aday; üçüncü taraf kodları topluca gömülmedi. SineTech gerçek cihaz testi, son APK ve hesap gerektiren kaynakların yerel bağdaştırıcıları açık.


## 19.12.2026 — Yerel site istemcisi, yalnızca giriş için web
- `09431419`, `8ab54979`, `694814fd`: Kullanıcı açık onayıyla siteye ait WebView oturumunu aynı HTTPS origin içinde kullanma; oturum erişim onayı işlem belleğinde, çerez değerleri dışarı aktarılmaz. Native reader hesaplı okuma, XenForo hızlı yanıt ve WordPress kayıtlı kullanıcı yorum formları, XenForo kategori ve yeni konu formu, siteden sunulan tepki bağlantıları için açık onaylı POST. CSRF ve form izinleri korunur; CAPTCHA/ek zorunlu alanlar veya bilinmeyen şablonlar desteklenmez. Gönderim ve tepki sonucu kesin doğrulanmadığında başarı iddiası yok, otomatik tekrar yok. Yerel okuyucu etkileşim için otomatik WebView açmaz; yalnızca hesap girişine izin verir. Site oturumunu ayırmak sunucu çıkışı değildir. Gerçek SineTech oturumu, lokalize rota/form şablonları, özel medya, diğer site/sosyal ağ bağdaştırıcıları ve son APK testleri açık. Önceki yerel okuyucu build 50526099209 başarıyla tamamlandı.


## 19.12.2026 — HayFeed uygulama içe aktarma ve mobil klavye
- `3dea1515`: URL/RSS kaynak düzenleyicide Uygulama içe aktar ve Hazır akış seçenekleri; kurulu paket arama, mevcut kaynak yeniden etkinleştirme ve bilinen platform sınıflandırması. Seçili kaynaklar için bildirim metni/görseli, video kategorisinde etkin Android MediaSession ve yayımlanan TV Provider kartları. Etkin oturumda yalnızca sunulan oynat/duraklat/önceki/sonraki komutları. Medya görüntüsünün aktarımı veya özel hesap veritabanının okunması yapılmaz. Mesaj gizleme ve bildirim RemoteInput izinleri korunur. HayFeed metin alanlarında dokunmatik cihazlar için normal Compose IME, TV'de mevcut kumanda klavye kapısı; diğer Launcher ekranları değişmedi. APK 50529405535 bekliyor; telefon klavyesi ve gerçek içerik erişimi cihazda doğrulanmadı.


## 19.12.2026 — HayFeed salt okunur yeniden yapılandırma
- `92e19cd2`, `10f88c5c`, `2bc5b578`: kullanıcı kararıyla HayFeed sadece açık içerik takip/okuma merkezi. Kaynak ekleme HTTP/HTTPS, RSS/Atom/JSON Feed, açık HTML keşfi, YouTube kanal ID/handle çözümü, Reddit RSS, açık Bluesky profil/yanıt, Mastodon RSS, Telegram açık kanal web önizleme; RSSHub/RSS-Bridge/FreshRSS isteğe bağlı açık çıktı. TV yan yana paneller, mobil normal klavye, kaynak filtreleri, yerel kaydet/konu takip, yerel makale/forum yorum/görsel/ses/video görüntüleme. Hesap girişi, oturum, yazma, tepki gönderme, uygulama içe aktar ve bildirim erişimi HayFeed kodundan kaldırıldı; eski kaynak kayıtları saklanır ancak özel hesap ve uygulama kaynakları çalıştırılmaz. Açık olmayan/JS-only/DRM/engellenen kaynakların tamamı garanti edilmez; RSS özeti veya anlaşılır hata. Önceki APK 50529405535 başarılı; ilk yeniden yapılandırma eski kaynak guard'ı nedeniyle başarısız, guard güncellendi; son APK 50532809132 bekliyor. Gerçek cihaz ve kaynak testleri açık.


## 19.12.2026 — HayFeed derleme doğrulaması ve HayCast yeniden yapılandırma aşama 1
- HayFeed salt okunur son APK 50532809132 başarılı; gerçek cihaz/kapalı kaynak erişimi testleri açık. HayCast ön araştırma `98027ebd` sonrası transfer çekirdeği: `b1ffe300`, `2fc92939`, `471326bc`, `209f1ac4`, `a129b634`: LocalSend protokolünden bağımsız SHA-256 doğrulaması, yalnız özetle içerik kimliği eşleşmesi, oturuma bağlı açık resumeId, ad/MIME/boyut/özet doğrulaması, atomik metadata ve disk rezervasyonu. SHA-256 olmayan tarayıcılar ve 64 MiB üzeri dosyalar sadece boyut/konum kontrolü ve aynı etkin oturumda devam desteği; yeniden seçimde tahmine dayalı devam kaldırıldı. Eski yarım aktarımlar silinmedi. PWA APK/bağımsız/Worker kopyaları v54 eşit; Worker serileştirme hatası 50537043296, `842d499f` ile giderildi ve içeriğin birebir eşitliği kontrol edildi. `438523ab`, `5eda0ef2`, `3387e5a5`: beş JVM testi ve APK öncesi test adımı. Son derleme 50537208237 bekliyor; fiziksel cihaz, ağ ve röle dağıtımı doğrulanmadı. Bu LocalSend protokol uyumluluğu değildir; keşif, şifreli bağlantı, aktarım kapsamlarının ayrılması, ekran paylaşımı ve yeni arayüz sonraki aşamalar.


## HayCast aşama 2 — yerel keşif ve PIN
- `6c5c423e`, `2736cbea`, `7bb6f73d`, `8381882d`: Android NSD/DNS-SD `_haycast._tcp.` yerel cihaz duyurusu ve keşfi; sadece ad, port, protokol, sürüm. Keşif listesi PIN giriş sayfasını açar, sekiz haneli SecureRandom PIN, on dakika geçerlilik, sekiz yanlış denemeden sonra kilit; TV'nin mevcut ayrı eşleştirme onayı ve cihaz kapsamları korunur. Yerel sunucu açılışında Cloudflare rölesi otomatik başlamaz. QR ve manuel adres korunur. Yerel HTTP şifreli değildir; güvenilir LAN ile sınırlı kullanım uyarısı, TLS ve karşılıklı kimlik doğrulama sonraki aşamada. Cihaz taraması ekrandan çıkınca durur; duyuru bağlantı kapatılınca kaldırılır. KDE Connect ve LocalSend mimari referansı; protokol uyumluluğu iddia edilmez. Önceki 50537208237 run yeni commit nedeniyle iptal durumunda; son derleme ve beş JVM testi henüz doğrulanmadı. Fiziksel LAN/NSD, PIN, QR ve röle testleri açık.

## HayCast V8 Premium — 20.12.2026 denetimi

- Gruplandırılmış V8 kumanda, PWA ayarları, güncelleme merkezi ve yatay kontrolcü korundu.
- V58: Android TV Leanback uygulama açma, HayTv açıkken ana ekran ve ses yönlendirmesi, metin sınırı, altı sabit düzenlenebilir kısayol, klavye yerleşimi ve yerel oyun kumandası olayları iyileştirildi.
- Uygulama içi oyun profili yalnız HayalOS ön plandayken Android joystick/key olaylarını iletir; genel Android uygulamalarına sistem çapında sanal HID enjeksiyonu değildir. Dış uygulamalarda erişilebilirlik tabanlı gezinme kullanılabilir.
- Chromium etkileşim regresyonu sahte TV uç noktasıyla CI kapsamına eklendi. Gerçek Mi Box/Android TV/Fire TV ve yerel/HTTPS cihaz eşleştirmesi ayrı fiziksel doğrulama gerektirir.
- Açık: yeni APK'nın gerçek cihaz testi, Cloudflare canlı yayın doğrulaması ve üçüncü taraf oyunlarda Android'in izin verdiği kontrol yöntemlerinin cihaz bazında testi.

## HayPlayer — kumanda ve yinelenen kontrol denetimi (20.12.2026)
- EPG üstte tek giriş; araçlar menüsü ve hızlı menü birleştirildi. Kayıtlar / geçmiş kütüphanede, kalite alt çubukta; mevcut yedekleme, canlı altyazı ve HayCast izinleri araçlarda korunur.
- Alt çubuk tek yatay kaydırma alanı, odak konturları, kanal kartında tek odak dinleyicisi, diyaloglarda doğrudan HayPlayer pencere yönlendirmesi, gamepad A / OK davranışı ve odak geri dönüşü.
- Bilgi paneli ölçeği gerçek üst panele uygulanır, favori aşağı taşıma kayıt ayırıcı hatası düzeltildi. Tuş atamasında yön/OK/Geri ve sistem tuşları korunur.
- Android test kaynağı eklendi; gerçek TV/Box kumanda, ekran taşması, ayar kaydırıcıları ve yayın testleri açık; APK derlemesi ayrıca doğrulanmalıdır.

## HayPlayer Akıllı 3D — onaylı HTML tasarımı (20.12.2026)
- Sol üst yayın kartı, sağ üst Kaynak/EPG/tam ekran ve alt tek kontrol barı native Compose ile yeniden yapıldı; video yüzeyi ve oynatma motoru korundu.
- İçerik türü, kategori ve yatay liste aynı açılır alanda dönüşümlü görünür; ses barı −/+ ile bağlıdır. Araçlar Görüntü, Yayın, Kütüphane ve Sistem sekmelerine ayrıldı.
- Fiziksel Android TV/telefon görünüm karşılaştırması ve gerçek oynatma testi yapılmadan piksel eşitliği iddia edilmez.

## HayFeed — 20.12.2026 arayüz ve açık kaynak düzeltmeleri
- Tam ekran içerik okuyucu native sayfaya taşındı; medya büyütme, WebChromeClient video tam ekran görünümü, Media3 yaşam döngüsü ve hata/yeniden deneme yönetimi eklendi.
- Üstte tek kompakt başlık ve yatay gezinme; eski çift başlık ve yan menü kaldırıldı. Kaynak, filtre, ayarlar ve salt okunur içerikler korunur.
- Platform seçimiyle kullanıcı adı çözümleme, doğrudan video bağlantısı, Bluesky video ve Atom enclosure; kısıtlı sosyal profiller için açık HTML ve izinli alternatif RSS/Atom/JSON bağlantısı. Meta ve benzeri platformlarda profil akışı garantisi yoktur; özel oturum kullanılmaz.
- Fiziksel TV/telefon ve gerçek sağlayıcı erişim testi ayrıca gereklidir.

## HayalOS Premium kurulum ve marka sistemi
- Beş aşamalı native animasyonlu kurulum, cihaz sınıfına göre uyarlanan ekranlar, gerçek izin durumu, bildirim ve launcher yönlendirmeleri; eski tamamlanmış kurulumlar tekrar zorlanmaz.
- Altın H/O ortak vektör kimliği, Android uygulama ikonu, TV banner, bölüm işaretleri ve HayCast PWA ikonu. Üçüncü taraf markalar değiştirilmez.
- Fire OS launcher kısıtları ve fiziksel cihaz testleri ayrı doğrulama gerektirir. PWA canlı röle dağıtımı ayrı işlemdir.

## HayFeed Akıllı Kaynak Merkezi
- Onaylı lacivert/altın tasarımın native uyarlaması: platform kartları, türe göre adres çözümleme, gerçek içerik önizleme, kaynak ayarları, alternatif akış, kaynak başına yenileme/bildirim/filtre.
- Yenileme HayFeed açıkken çalışır; bildirimler izin varsa gönderilir. Erişime kapalı platformlarda veri garantisi yoktur. Fiziksel cihaz ve canlı sağlayıcı testleri açık.

## HayUniverse — HayFeed yerine yeni keşif merkezi
- HayWorld: şematik döndürülebilir küre, dokuz gerçek konum, çevrimdışı bilgi ve isteğe bağlı Wikimedia görsel arşivi.
- HayTime: tarih çizelgesi ve açıklamalar; HayVision: dört gerçek zamanlı çizilen atmosfer; HayFamily: yerel yarışma ve çizim; HayLab: Güneş sistemi ve 20 m serbest düşme simülasyonu.
- D-pad, OK, Geri, Menü, gamepad ve HayCast eski protokol kısayolu yeni merkeze bağlandı; eski HayFeed verileri ve kodu silinmedi. V60 PWA etiketi.
- Açık kalan: gerçek cihaz testi, daha ayrıntılı 3D coğrafya, canlı kameralar, 360° müzeler, sesli atmosfer, karaoke, çoklu cihaz yarışması, biyoloji ve mekanik modeller, Cloudflare canlı dağıtımı. İlk sürüm kaynak düzeyinde; bütün bu özellikler tamamlanmış değildir.

## HayUniverse — çevrimdışı etkileşim genişletmesi
- Sekiz atmosfer, cihazda üretilen isteğe bağlı PCM sesleri ve ses seviyesi; uygulama durduğunda ses/animasyon durur.
- Kürede enlem eğimi, çift eksenli sürükleme ve otomatik dönüş; favorilere doğrudan erişim. İki kişilik sıralı yerel yarışma. Sarkaç ve dört odacıklı öğretici kalp modeli.
- Fiziksel cihaz, ses çıkışı ve son APK doğrulaması açık. Canlı kamera, 360 müze, karaoke ve ayrı telefonlu yarışma henüz tamamlanmadı.

## HayUniverse — gerçek dünya medya dönüşümü
- HayWorld/HayTime/HayVision gerçek medya ekranına yönlenir. Natural Earth 1:110m ülke poligonları (177 özellik), NASA Blue Marble 2002 uydu mozaiğinden küre projeksiyonu, Wikimedia Commons lisanslı fotoğraf ve video, gerçek 360° panoramalar, NASA EPIC son yayımlanan çekimler.
- İBB, USGS, NPS, Jungfrau, Sunderland, Torbay, NASA resmî kamera rehberi; USGS iki doğrudan yenilenen kare; izinli HTTPS yayınları Media3 ile oynatılır. Sağlayıcı sayfası canlılık garantisi değildir; çekim/yayın türleri açıkça belirtilir.
- Kaynaklar: https://github.com/datasets/geo-countries (Natural Earth kamu malı); https://commons.wikimedia.org/wiki/File:Blue_Marble_2002.jpg (NASA); https://epic.gsfc.nasa.gov/about/api ; Commons imageinfo API. Görsel başına lisans ve üretici bilgisi.
- Canlı sağlayıcı yanıtı, fiziksel TV ve APK derlemesi ayrıca doğrulanmalı. Kamera sayfalarının gömülü oynatımı sağlayıcı kısıtlarına bağlıdır. HayLab eğitim simülasyonu olarak kalır.

- Derleme düzeltmesi: HayUniverse kamera WebView ayarında geçersiz MIXED_CONTENT_NEVER sabiti Android SDK'nın MIXED_CONTENT_NEVER_ALLOW sabitiyle değiştirildi; HTTPS güvenliği korunuyor. Önceki hata #50620665017.

## HayBook — onaylı gerçek kitaplık arayüzü
- HayFeed eski rota/menü yerinde HayBook; HayUniverse korunur ve HayBook menüsünden açılır. TV'de sol menü, ahşap raflar, çift yaprak ve alt kontrol paneli; mobilde ayrı kitaplık/okuma görünümü. PDF/CBZ görsel sayfa, EPUB/FB2/TXT metin, yerel sesli kitap, kamu malı Gutenberg İngilizce katalog. Özgün örnek Türkçe kitap; uydurma ticari kapak/içerik yok.
- Android TTS kelime aralığı takibi (motor destekliyorsa), otomatik devam, kayıtlı konum, işaret/not, yazı/tema/doku/ışık, yaprak geçişi. PDF/CBZ OCR ve CBR yok; gerçek cihaz ve görsel piksel eşitliği doğrulaması açık. HayCast PWA v61, canlı röle dağıtımı ayrı.

- HayBook iyileştirmesi: gerçek Gutenberg kapaklı keşfet rafı, doğrulanmış kitap kimlikleri, metne dokunarak konum seçimi ve kumanda ile cümle geçişi, TTS servis görünürlüğü, Android/HayCast belge seçicisinden kitap içe aktarma ve okuma konumu koruması.

- HayBook derleme düzeltmesi: TvHome.kt içindeki üç MenuBook kullanımına eksik Material Icons importu eklendi (CI #50640199851).

- HayBook devam: sayfa numarasıyla doğrudan geçiş, tam ekran kumanda odağı, bitmiş sayfadan sesli okumaya devam, sesli kitap ileri/geri/durdur ve hata mesajı, gerçek Gutenberg kapağını yerel saklama, sayfa kaydırma sıfırlaması. Yeni APK ve cihaz doğrulaması bekleniyor.

- HayBook kapsam genişletmesi: 852 gerçek katalog kaydı (10 otomatik kategori), Gutendex çevrimiçi dil/arama, 100 özgün ehliyet.digital MIT soru ve 240 HayBook işlem alıştırması; soru haritası, zamanlayıcı, sonuç, yanlışlar, JSON aktarımı, MEB/OGM resmî bağlantıları. Kitaplar seçilince indirilir; MEB telifli sorular kopyalanmadı. Çevrimiçi sağlayıcı/TV testleri açık.

- Ses Stüdyosu: gerçek kurulu Android TTS motorları, kaliteye göre ses seçimi, çevrimdışı varsayılan, açık izinli çevrimiçi ses, ton/hız profili, ön dinleme; Sherpa/Piper Fahrettin ve DFKI resmî motor sayfası. Model APK'ları ayrıca kullanıcı kurar; kelime takibi motor desteğine bağlıdır.
- Araştırılan GitLab altyapıları: Moodle aynası ve OPDS katalog projeleri; kodları taşınmadı. MEB deneme / OGM resmî kaynakları dış tarayıcıda, 100 özgün ehliyet ve 240 matematik sorusu yerel uygulamada çalışacak şekilde eklendi.

- Ehliyet kaynak merkezi: 04.08.2018–08.10.2016 arasındaki son 10 bulunan MEB yazılı sınav duyurusu, soru kitapçığı/cevap anahtarı PDF bağlantılarının resmî sayfadan alınması, 3 güncel resmî e-sınav örnek/anahtar bağlantısı, 12 ücretsiz eğitim/kılavuz/duyuru kaynağı (MEB, Sağlık Bakanlığı, KGM), kullanıcının seçtiği resmî PDF'yi HayBook'ta okuma; KGM doğrudan yayıncıda açılır. Son 10 yerel süreli ehliyet sonucu, 70 puan eşiği; gerçek kişisel sonuç için esinav.meb.gov.tr. 2026 MEB kılavuzuna göre gerçek güncel soru ve cevaplar yayımlanmaz. Resmî sayfalar ve cihaz oynatımı canlı doğrulanmadı.

- Türkçe öncelik: Gutendex TR varsayılan, 7 dil seçeneği; çocuk rafı 40 doğrulanmış Storybooks Canada Türkçe başlık, 5 CC-BY metin yerel okuyucu/TTS, diğerleri resmî resimli kaynak sayfası. Okuma seviyesi/önerilen yaş ayrımı, kitaplıkta düzenlenebilir yaş/dil/tür ve filtreler. Mağaza/yayıncı bağlantıları; DRM ve ödeme sağlayıcıda.

- Cihazlar arası HayBook aktarımı: Android SAF ile .haybook ZIP paketi (kitap, okuma/ses konumu, notlar, yer işaretleri, favori ve yaş/dil/tür). Kullanıcı kendi USB veya dosya paylaşım yöntemiyle telefona taşır, HayBook içe aktarır; otomatik eşitleme veya DRM çözme yok. Ehliyet karma sınavı 23 trafik/12 ilk yardım/9 araç/6 adap, 45 dk, cevap temizleme, boş/işaretli sayacı. Resmî sınav değil.

- HayBook edebiyat/dinî arşiv: 19 tematik eser/kaynak kartı, özgün dil ve Türkçe çeviri/meal kaynakları ayrı; Tanzil Uthmani 1.1 Arapça metni sabitlenmiş aynadan indirme, 6236 ayet kontrolü ve lisans; Diyanet meal/tefsir ve tilavet sağlayıcıda; şiir kataloğu, amatör yazar yerel taslak/kitap oluşturma/yeni sürüm, mevcut TTS ve aktarım; Antoloji ve Google yayıncı bağlantıları. Modern çeviriler ve resmî kaynaklar lisansına göre dış bağlantı; kamuya açık kullanıcı yayın sunucusu yok. APK ve cihaz testleri ayrıca.

- Elmalılı Türkçe meal: fawazahmed0 quran-api sabitlenmiş tur-elmalilihamdiya dijital baskı; 6236 benzersiz ayet ve ardışık sure/ayet kontrolü, kaynak ve baskı uyarısı. Arapça asıl ve meal ayrı kitap, ayetleri bölmeyen sayfalama, Arapça yönü, aktarımda kaynak korunur. Diyanet ve diğer mealler kaynakta açılır; metinlerin matbu karşılaştırması ve gerçek cihaz testi yapılmadı.


## 21.12.2026 — Kullanıcının gerçek TV fotoğrafları sonrası
- #6775 (be4ebaf) debug ve imzalı release APK başarıyla yayımlandı; fotoğraflar radyo rafının görünmemesi, eksik görseller, İngilizce tür etiketleri, kesilen fragman paneli ve erişilemeyen Android izin ekranlarını gösterdi.
- 858543c: radyo varsayılan görünürlüğü ve katalog yenileme, TV/radyo filtreleri, raf başlığı, kaydırma sınırı, poster kimliği/başlık eşleştirme, Türkçe detay, sezon/bölüm sayısı, fragman yerleşimi ve izin ekranı alternatifleri.
- 1552131: kullanıcı seçili SAF klasörüne AES-GCM/PBKDF2 ile şifreli günlük/haftalık yedek, WorkManager, geçmiş ve parolalı geri yükleme, işlem öncesi yerel güvenlik yedeği; bulut eşitlemesi belge sağlayıcısına bağlıdır. TMDB yetkili metadata ile film serisi ve kayıtlı film sayısı. Yeni derleme/gerçek cihaz doğrulaması açık.
- Radyo rafı boşken radyo moduna yönlendirme/onay, ilk dört rafın sıralaması ve düzenleyici uyumu eklendi. Kullanıcının özel raf görünüm ayarları korunur.
- Açık: son APK derlemesi, gerçek TV/telefon odak, poster/fragman ve izin testi; bulut sağlayıcısında yazma ve geri yükleme testi; yerli yayıncıların üçüncü taraf oynatma izinleriyle katalog; kalıcı arka plan kayıt zamanlayıcısı (mevcut 2 GB sınırı), bölüm bazlı güncelleme, HayBook katalog/ses ve HayCast fiziksel cihaz doğrulaması. Başarılı kod derlemesi gerçek cihaz testi değildir.

- Fragman paneli TV'de metnin yanında, oynatma ve tam ekran butonu altında; raf yazıları döndürülmüş gerçek ölçülerle ortalanıyor. 6779 cihaz doğrulaması açık.
- Arka plan kayıt planı WorkManager ile kalıcı; kullanıcı kayıt hakkı onayı, şifresiz HLS, kaynak/ebeveyn kilidi denetimi, 2 GB ve 2 saat sınırı, kayıt geçmişinde durum/iptal. Android zamanlama kesinliği ve fiziksel cihaz doğrulaması açık.


## 21.12.2026 — Gemini sistem entegrasyonu (ayrı dal)
- Gemini b2093ea kaynaklarından 40 birebir dosya ve dört üç yönlü birleştirme; ana dalın zamanlı kayıt, 2 GB/2 saat sınırı, raf başlığı, fragman paneli, CI ve imza yapılandırması korundu. AI Studio geçici yapıştırma dosyası ve Gradle wrapper aktarılmadı.
- Compose 1.7 odak isteği gerçek onFocusChanged olayıyla doğrulanır; requester kaydı yalnız doğru nesneyi kabul eder, görünmez/devre dışı FocusBox odak/OK alamaz. Liste/grid/scroll durumu bölüm bazında yeniden oluşturulur; boş listeler hafızayı silmez; kategoride zorunlu sıfırlama kaldırıldı. Dialog kapanışında yeni modal veya kullanıcı hareketi eski dönüşü iptal eder; medya detay ve fragman guard, kanal rail requester entegrasyonu eklendi.
- İki yeni JVM testi eklendi; CI ve cihaz sonucu henüz yok. Ekran dışı öğenin içerik kimliğiyle asenkron odağa geri getirilmesi, diğer ekranlardaki eksik odak bağlantıları, Google OAuth ve Cast açık.

## 21.12.2026 — Gemini 95c72f4 seçici entegrasyonu
- 6785 ve 6786 GitHub Debug/Release derlemeleri başarılı. Son odak düzenlemeleri ayrı entegrasyon dalında; ana dal bfd2283 yalnız durum belgesi güncellemesi içeriyor.
- Ana ekran, ayarlar, uygulamalar, bildirimler, medya detayları ve HayPlayer kontrollerinin uyumlu odak bağlantıları aktarıldı. Dialog sıra dışı kapanışında kök açan hedef saklanır. Üç yeni JVM senaryosu ve mevcut motorla uyarlanmış altı Compose UI senaryosu eklendi.
- İmza, Manifest izinleri, kayıt 2 GB/2 saat, çalışan fragman paneli ve ana dal korunur. Son değişikliklerde CI, tam JVM/Android test derlemesi ve fiziksel cihaz doğrulaması açık. Gemini'nin alternatif odak motoru birebir kopyalanmadı.

## 21.12.2026 — Sistem izinleri ve ana dal uyumu
- main bfd2283 durum kaydı birleştirildi. Önceki CI #6786 başarılı; d253b5d için yeni çalıştırma henüz oluşmamıştı.
- Kurulum, izin merkezi ve Ayarlar aynı HOME rolü denetimini kullanır. Fire OS yönlendirme ile varsayılan HOME ayrıldı. Ayar intentleri paket görünürlüğü nedeniyle gereksiz engellenmez; bildirim ayarına paket bilgisi önce verilir. Android 14 tam/kısmi medya erişimi ayrıldı; PiP desteği izin olarak gösterilmez. Cihaz doğrulaması açık.

## 21.12.2026 — Gemini ikinci paket, seçici aktarım
- #6787 Debug ve imzalı Release CI başarılı; PR #26 çakışmasız. Gemini c39c804 Debug imza düzeltmesi kendi deposunda #7 ile doğrulanıyor.
- IPTV kaynak dialogları, HayBook sınav sayfası, dizi detayları, widget/dock düzenlemeleri, kurulum odağı ve ortak düzenleyici kaydırma bağlantıları seçici aktarıldı. Android 13+ paket yayıncısı kaydı ve isteğe bağlı TV donanımı manifest ayarları eklendi.
- Kalıcı imza/Gradle, mevcut kitap başlangıç kataloğu, kaldırılan modüller ve ana tema değişmeden korundu. Son CI ve cihaz testi açık. Gemini'nin diğer dosyaları ayrıca incelenecek.
