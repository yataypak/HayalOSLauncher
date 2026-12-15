# HayalOS Launcher — Açık İşler ve Sohbet Devam Kaydı

> **Yalnızca açık/eksik/iyileştirme bekleyen işler tutulur.** Tamamlanan işler bu dosyanın görev listesinden çıkarılır; yalnızca gerektiğinde kısa doğrulama geçmişinde tutulur.
> Ana açık işler listesi: [docs/ROADMAP_MASTER.md](docs/ROADMAP_MASTER.md)
> Repo: `yataypak/HayalOSLauncher` · Çalışma dalı: `main`

## Son teknik denetim

- İlk bölüm bölüm kod denetimi: [docs/TECHNICAL_AUDIT.md](docs/TECHNICAL_AUDIT.md)
- Denetim kapsamı: ana ekran, temalar, Oyun Merkezi, HayTv Player, HayStore, ayarlar/DNS/VPN, güncelleme/yayın, güvenlik ve test kapsamı.
- Denetimde bulunan açık uyumsuzluklar raporda kanıt ve test durumu ayrı tutularak kaydedildi.

## Yeni sohbet için talimat

Kullanıcı "HayalOS Launcher projesine kaldığımız yerden devam et" dediğinde:
1. Önce `docs/ROADMAP_MASTER.md` ve bu dosyayı oku.
2. GitHub'da güncel `main` HEAD'ini ve son Actions sonuçlarını kontrol et.
3. Açık listede zaten tamamlanmış bir işi tekrar yapma; gerçek duruma göre listeden çıkar.
4. Öncelik bölümündeki ilk açık ve güvenli işe geç.
5. Kullanıcıdan daha önce verdiği gereksinimleri yeniden isteme.
6. Her oturum sonunda bu dosyayı güncelle; tamamlanan işi açık listeden kaldır ve yeni sohbet için net devam noktası bırak.

## Şu anki devam noktası

**Öncelik 1 — Oyun Merkezi'nin gerçek oynanış ve kontrol uyumluluğu**

- [ ] Yeni Oyun Merkezi'ndeki her oyunun açılış, oynanış, geri dönüş ve durum kaydetme davranışını denetle.
- [ ] TV kumandası/D-pad, gamepad, fare ve telefon dokunmatiğiyle tüm oyunları kontrol edilebilir hale getir.
- [ ] Hazır, lisansı uygun Android/Android TV oyun projelerini kaynak kodlarıyla incele ve launcher içine doğrudan entegre edilebilecekleri seç.
- [ ] Telefonla katılım ve çok oyunculu oda/koltuk sistemi için teknik uygulamayı tamamla.

## Modül bazında açık durum

| Modül | Açık kalan işler |
|---|---|
| Oyun Merkezi | Oynanış/kontrol testleri, açık kaynak oyun entegrasyonu, telefon bağlantısı ve Okey çok oyunculu |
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
