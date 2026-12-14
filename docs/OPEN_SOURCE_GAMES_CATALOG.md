# HayalOS Oyun Merkezi — Açık Kaynak Proje Envanteri

Bu belge, HayalOS Oyunlar bölümüne entegre edilmesi değerlendirilen hazır açık kaynak oyunları ve motorlarını kaydeder. Amaç, ayrı APK açmak değil; uygun oyun mantığını, varlıkları ve sesleri HayalOS içindeki TV/kumanda/dokunmatik uyumlu ekranlara taşımaktır.

## Entegrasyon ilkeleri

- Öncelik Android 8.0+ (API 26), Android TV/box, telefon ve tablet uyumudur.
- Oyunlar HayalOS içinde açılır; harici uygulamaya yönlendirme hedef değildir.
- Lisans, telif sahibi, 3B model, font, ses ve diğer varlık lisansları ayrı ayrı korunur.
- Kaynak proje tam uygulamaysa yalnızca uyarlanabilir oyun motoru/kuralları/varlıkları alınır; ekranı olduğu gibi kopyalanmaz.
- Lisans belirsizse kod veya varlık kopyalanmaz.
- Bir projenin README'sinde yazan özellikler, HayalOS'a entegre edilmiş özellik sayılmaz. Entegrasyon ve CI doğrulaması ayrıca yapılır.

## Öncelikli adaylar

| Oyun | Kaynak proje | Lisans | İnceleme sonucu | HayalOS entegrasyon kararı |
|---|---|---|---|---|
| Okey | https://github.com/enderdincer/okey-game-engine | MIT — Copyright (c) 2023 Ender Dincer | Kotlin kural/eldeki taş değerlendirme motoru; Maven 1.4 paketi var. Ancak upstream doğrulayıcıda çekme/atma/oyun başlatma kontrolleri TODO olarak bırakılmış ve bot/arayüz sağlamıyor. | **Doğrudan tam motor olarak kullanma.** Önce eksik doğrulamalar kapatılmalı; MIT bildirimi korunarak yalnızca doğrulanmış evaluator parçaları değerlendirilebilir. |
| Satranç | https://github.com/Matswm86/mwm-chess | GPL-3.0-or-later; 3B modeller CC-BY-4.0; Cinzel font OFL-1.1; SceneView/Filament Apache-2.0 | Kotlin/Compose, saf Kotlin hamle motoru, dört seviye AI, 3B tahta/taş animasyonu, ses ve aynı cihazda iki oyuncu. minSdk 26. | **Yüksek öncelik.** Kural motoru ve 3B varlıklar ayrı ayrı incelenerek HayalOS arayüzüne uyarlanacak. NOTICE ve kaynak/lisans bilgileri korunacak. Online oda sunucusu ayrı güvenlik ve bakım incelemesi olmadan alınmayacak. |
| Tavla | https://github.com/clavierhaus/gnubg-android | GPL-3.0-or-later (GNU Backgammon motoru) | Gerçek GNU Backgammon motoru; çevrimdışı maç, güçlü AI, analiz ve eğitim özellikleri. Uygulamanın tamamı Android 12+ / minSdk 31; C/NDK ve GLib derlemesi var. | **Yüksek öncelik, motor portu.** Tam uygulama veya APK kopyalanmayacak. NDK motorunun API 26 ile derlenebilirliği ve boyutu doğrulanmadan HayalOS'a eklenmeyecek. |
| Ludo | https://github.com/SecUSo/privacy-friendly-ludo | GPL-3.0; bazı gezinme ikonları CC-BY-2.5; Material ikonları Apache-2.0 | Java Android oyunu, 1–6 oyuncu, minSdk 21. | **Orta öncelik.** Oyun kuralları/oyuncu akışı TV odak ve kumanda desteğiyle HayalOS Compose ekranına taşınabilir. SECUSO logo ve uygulama görselleri ayrıca izin/lisans kontrolü olmadan kullanılmayacak. |
| Satranç bulmacaları | https://github.com/cocodedk/chess-puzzles | Apache-2.0; Lichess puzzle verisi CC0-1.0; chesslib Apache-2.0 | Kotlin/Compose, çevrimdışı taktik bulmacalar, ipucu ve kayıtlı ilerleme. | **Orta öncelik.** Bulmaca modu ve açık veri kaynağı için uygun; ana satranç oyununun yerine geçmez. |
| Batak | https://github.com/ozanstn1-stack/batak-android | GitHub deposunda lisans dosyası görünmüyor | Türkçe İhaleli Batak; Kotlin/Compose, 4 oyuncu, 3 bot, eşsiz/eşli mod, ses/animasyon ve testler iddia ediliyor; minSdk 26. | **Şimdilik kopyalanmayacak.** Açık ve geçerli lisans eklenmeden kod/varlık entegre edilmez. Yazardan lisans açıklaması alınmalı. |

## Ek oyun kaynakları / takip listesi

- Android açık kaynak oyun kataloğu: https://github.com/quantavil/awesome-android-games — keşif kaynağıdır; listedeki her oyunun TV uyumu ve lisansı ayrı doğrulanır.
- Simon Tatham's Puzzles: https://github.com/chrisboyle/sgtpuzzles — MIT; çok sayıda tek oyunculu mantık oyunu için olası kaynak.
- 2048 Open Fun Game: https://github.com/2048-game/2048 — Apache-2.0 lisansı ve Android/TV uyumu ayrıca doğrulanmadan entegre edilmeyecek.
- GNU Backgammon upstream: https://www.gnu.org/software/gnubg/ — Tavla motorunun asıl proje ve lisans kaynağı.

## Entegrasyon sırası

1. **Satranç:** MWM Chess'in saf Kotlin kuralları/AI katmanı ile 3B model, font, ses varlıklarını ayır; mevcut HayalOS oyun kabuğuna bağla; kumanda odaklarını ve 16:9 TV yerleşimini yeniden yaz.
2. **Okey:** MIT motorunun testlerini ve TODO doğrulamalarını tamamla veya doğrulanmış parçaları kendi testli motorumuzla birleştir. Oyun akışı, gösterge/okey, sahte okey, seri/grup, 7 çift, bitiş ve puanlamayı test et.
3. **Tavla:** GNUbg motorunu ayrı bir Android library/JNI modülüne port etme fizibilitesi; minSdk 26, NDK ABI, lisans ve APK boyutu doğrulaması.
4. **Ludo ve kart oyunları:** Kaynak lisansı net olan projeleri tek tek TV uyumlu Compose ekranlarına adapte et.
5. Her entegrasyondan sonra birim testleri, GitHub Actions derlemesi ve gerçek Android TV/kumanda testi yapılır.

## Mevcut entegrasyon durumu

Bu envanterdeki projelerin hiçbiri, yalnızca listede bulunduğu için HayalOS'a entegre edilmiş sayılmaz. Okey için HayalOS'ta ayrıca yazılmış erken aşama bir Compose masa prototipi vardır; bu belge hazırlanırken MIT Okey motoru ona bağlanmış değildir. Satranç ve Tavla kaynakları da henüz HayalOS'a kopyalanmamıştır.
