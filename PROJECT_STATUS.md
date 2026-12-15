# HayalOS Launcher — Kalıcı Proje Durumu

> Ana gereksinimler ve tüm modüllerin görev havuzu: [docs/ROADMAP_MASTER.md](docs/ROADMAP_MASTER.md)
> Bu dosya sohbetler arasında devam noktasıdır. Yeni oturumda önce ana yol haritasını, sonra bu dosyayı, ardından GitHub'daki güncel `main` HEAD ve Actions sonuçlarını oku.
>
> **Hedef repo:** `yataypak/HayalOSLauncher`  
> **Çalışma dalı:** `main` (GitHub deposunun varsayılan dalı `4.2.0`; bu projede kullanıcı tercihiyle `main` kullanılır.)  
> **Kapsam:** Launcher, ana ekran/temalar, HayTv/IPTV, HayStore, Oyun Merkezi, ayarlar, güncelleme ve yayın. Ayrı repo olan HayTube kapsam dışıdır.

## Çalışma protokolü

1. Yeni sohbette `docs/ROADMAP_MASTER.md` ve bu dosyayı oku; kullanıcıdan aynı gereksinimleri tekrar isteme.
2. `main` dalının HEAD commit'ini, son commit mesajını ve en son GitHub Actions çalışmasını kontrol et.
3. "Şu anki sıra" bölümündeki ilk açık ve güvenli görevden devam et.
4. Bir işi tamamlandı saymadan önce değişikliği, commit'i ve ilgili Actions sonucunu doğrula.
5. Derleme başarısı ile gerçek cihaz testini ayrı kaydet.
6. Her çalışma sonunda bu dosyayı güncelle: durum, commit SHA, Actions run, APK/ZIP ve cihaz testi.
7. Büyük/riski yüksek değişiklikleri önce ayrı dalda yap; doğrulamadan main'e alma.
8. Ana ekran/tema gibi onaylı tasarımı kullanıcı istemeden değiştirme.
9. Açık kaynak lisanslarına uy; lisanssız oyun ROM'u/varlığı ekleme.
10. Kullanıcı "Devam et" dediğinde tamamlanmış işi tekrarlama; sıradaki açık işe geç.

## Durum anahtarı

- [ ] Bekliyor
- [~] Üzerinde çalışılıyor
- [x] Kod/inceleme tamamlandı (CI ve cihaz durumu ayrıca belirtilir)
- [!] Hata/engel
- [>] Sıradaki görev

## Şu anki sıra

**Aşama 1 — Oyun Merkezi'nin yeni tasarımını doğrulama ve entegrasyon planı**

- [x] Oyun Merkezi ana ekranı TV-first kütüphane düzeniyle yeniden oluşturuldu.
  - Commit: `0aa44e960b3c49a440d8cde204cb726418d0a9ec`
  - Dosya: `app/src/main/java/com/hayalos/launcher/Games.kt`
  - İçerik: Retro Oyun Arşivi, Pong, Snake, 2048, XOX, Dört Sırada, Hafıza, Satranç, Dama ve Tavla kartları; TV/telefon uyumlu kategori düzeni.
- [x] Build #3642 başarılı: Debug ve imzalı Release APK artifact'leri üretildi.
  - Run: https://github.com/yataypak/HayalOSLauncher/actions/runs/49495623412
  - Run ID: `49495623412`
  - Release artifact: `HayalOS-signed-release-APK-3642`
  - Debug artifact: `HayalOS-debug-APK-3642`
  - Release SHA-256: `0f010bacc7605c458883a674d645f2789b1842291c517311cfe09da7e0bc70b4`
  - Gerçek TV/telefon cihaz testi: yapılmadı.
- [>] Oyun Merkezi'ndeki her oyunu TV kumandası, gamepad, fare ve telefon kontrolü açısından denetle.
- [ ] Hazır açık kaynak Android TV oyun projelerini lisans ve kaynak kodu açısından incele; uygun olanları launcher içine doğrudan entegre et.
- [ ] Okey ve çok oyunculu telefon bağlantısı tasarımını yeniden uygulama planına dahil et.
- [ ] Oyun Merkezi testlerinden sonra HayTv Player, HayStore, ana ekran, ayarlar ve güncelleme bölümlerine sırayla geç.

## Modül bazında takip

Detaylı ve değişmez gereksinimler `docs/ROADMAP_MASTER.md` içindedir. Burada yalnızca ilerleme özeti tutulur.

| Modül | Durum | Sonraki kontrol |
|---|---|---|
| Ana ekran / raflar | Açık | İçerik kaynakları, poster eşleşmeleri, dock, D-pad ve gerçek cihaz testi |
| Tema sistemi | Korunacak ve denetlenecek | İlk 5 tema ve dock paleti; tasarım regresyonu |
| HayTv Player / IPTV | Açık | Tam ekran oynatıcı, kumanda/dokunmatik, EPG, kaynak merkezi ve gerçek IPTV testi |
| HayStore | Açık | Katalog, indirme, imza doğrulama, kurulum ve TV gezinmesi |
| Oyun Merkezi | Yeni tasarım commit edildi; cihaz testi bekliyor | Kontrol şemaları, açık kaynak oyun entegrasyonu, çok oyunculu Okey |
| Ayarlar | Açık | Tüm ayarların gerçek işlevi ve kalıcı kaydı |
| Güncelleme / yayın | Açık | Kanal keşfi, 404/geriden gelme, imza, kurulum ve APK/ZIP |
| Kalite / uyumluluk | Sürekli | Android 8+, Android 13, TV/box/tablet/telefon testleri |

## Son doğrulanmış kaynak ve derleme

- Son uygulama kaynak commit'i: `0aa44e960b3c49a440d8cde204cb726418d0a9ec`
- Son doğrulanmış uygulama derlemesi: Build #3642, başarılı.
- Actions: https://github.com/yataypak/HayalOSLauncher/actions/runs/49495623412
- İmzalı Release APK artifact'i mevcut; artifact bağlantısı Actions sayfasında, son kullanma tarihi 14.01.2027.
- Debug APK artifact'i mevcut; son kullanma tarihi 22.12.2026.
- Cihaz kurulum/görsel test: henüz yapılmadı.
- Bu takip belgeleri commit'i uygulama kaynak kodunu değiştirmez; APK derlemesi uygulama kodu değişiklikleriyle ayrıca doğrulanır.

## Sohbetler arası devam kuralı

Yeni sohbet açıldığında kullanıcı yalnızca "HayalOS Launcher projesine kaldığımız yerden devam et" dediğinde:
1. Bu dosyayı ve `docs/ROADMAP_MASTER.md` dosyasını oku.
2. `main` HEAD'ini ve son Actions run'ını canlı olarak kontrol et.
3. Buradaki "Şu anki sıra" maddesini güncel durumla karşılaştır.
4. Bitmiş işleri tekrar yapma; sıradaki açık işi başlat.
5. Her anlamlı değişiklikten sonra bu dosyayı ve ana yol haritasındaki görev durumlarını güncelle.
