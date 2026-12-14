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


## Yeni tarama — TV uyumuna göre ayrılmış adaylar (15.12.2026)

| Proje | Oyunlar / özellikler | Lisans ve platform | TV değerlendirmesi | Karar |
|---|---|---|---|---|
| [Chogan](https://github.com/choganhq/chogan) | 50'ye yakın küçük oyun; tavla, satranç, dama, Ludo, Domino, Gin Rummy, Pasur, Hokm, Shelem, Mahjong Solitaire, bilardo ve daha fazlası. Birçok oyunda 2 oyuncu veya 3 seviyeli bot. | MIT; Android/Capacitor + HTML5/JS oyunları; çevrimdışı. | **Kısmi kumanda desteği kaynakta mevcut:** Ludo ve Hokm gibi bazı oyunlarda ok tuşları/Enter işleniyor; tavla ve satranç ekranları ise dokunma/pointer odaklı görünüyor. Bu nedenle tüm paket TV'ye hazır değil. Oyun motorları test dosyalarıyla ayrıştırılmış. Okey 101 listede yok. | **Çok oyunlu kaynak olarak yüksek öncelik.** Önce Ludo/Hokm/Dama/Domino ve testli oyun motorları; tavla/satranç için D-pad kontrol katmanı geliştirme. Tam uygulama veya bütün menü HayalOS'a kopyalanmayacak. MIT bildirimi ve fontların OFL lisansları korunacak. |
| [OkeyGo Suite](https://okeygosuite.com/) | Dört kişilik klasik Okey, native Android uygulaması, web istemcisi, Spring Boot oyun sunucusu, admin paneli ve hesap sistemi. | Ücretli kaynak paketi; MIT/GPL açık kaynak lisansı olarak sunulmuyor. Android API 26+, Kotlin/Compose. | Telefon/tablet yatay masa arayüzü ve dokunmatik taş sürükleme var; Android TV kumanda/D-pad desteği belgelenmiyor. TV uyarlaması gerekir. | **En gelişmiş hazır Okey platformu adayı; ancak satın alma/lisans izni olmadan koda dokunulmayacak.** Sunucu, hesap ve güvenlik mimarisi ayrıca denetlenmeli. |
| [MBrosik Rummikub](https://github.com/MBrosik/rummikub) | Dört oyunculu 108 taşlı Rummikub klonu; set/seri, joker, ilk açılış 30 puan, masa kombinasyonlarını yeniden düzenleme ve zaman limiti. | Depoda açık bir lisans doğrulanamadı. WebGL istemcisi + sunucu. | TV kumanda uyumu belirtilmiyor; sürükleme/taşıma etkileşimleri uzaktan kumandaya göre yeniden tasarlanmalı. Ayrıca klasik Rummikub kuralları Türk Okey 101 ile birebir aynı değil. | **Şimdilik entegre edilmez.** Lisans yazılı olarak netleşirse yalnızca kurallar/oyun akışı değerlendirilebilir. |
| [GitLab Rummikub](https://gitlab.utwente.nl/s3125866/rummikub) | Client/server, controller, model, view ve test modüllerine ayrılmış Rummikub projesi. | GitLab kaynak ağacı erişilebilir; lisans ve güncel derlenebilirlik doğrulanamadı. | TV için tasarlanmamış; Java masaüstü/web mimarisi gibi görünüyor. | **Araştırma adayı, entegrasyon için henüz uygun değil.** Lisans ve build doğrulanmadan kod alınmayacak. |
| [CodeBreak TV](https://github.com/tpakis/codebreak) | Mastermind tarzı renk kodu tahmin oyunu; ortak Kotlin Multiplatform oyun mantığı ve unit testler. | MIT; Android TV + D-pad/nümerik kumanda + tablet + masaüstü. | **Gerçek TV/D-pad hedefli.** Yine de yol haritasında animasyon, ses ve UI cilası eksik; yalnızca TV odak davranışı ve Compose yaklaşımı için iyi referans. | **TV etkileşim referansı.** Oyun olarak eklenmesi istenirse özgün tasarımla genişletilir. |
| [CozyGrams](https://github.com/bradflaugher/CozyGrams) | TV odaklı nonogram; iki ayrı kumandayla yerel ortak oyun, telefon/tablet dokunmatik modu. | Açık kaynak deposu; lisans dosyası ve sürüm durumu entegrasyon öncesi ayrıca doğrulanmalı. | **TV-first örnek.** D-pad basılı tutma, OK ile eylem döngüsü ve çoklu kumanda oyuncu imleçleri için yararlı. | Oyun kodu lisans doğrulanmadan alınmaz; kumanda UX'i referans alınabilir. |
| [GNU Backgammon Android / CBG Pro](https://github.com/clavierhaus/gnubg-android) | Tavla; gerçek GNUbg motoru, maç, güçlü AI, analiz, rollouts ve öğretmen modu. | GPL-3.0-or-later; NDK/JNI, Android minSdk 31. | Kaynak motor güçlü fakat uygulama Android 12+ ve yatay/dokunmatik tasarlanmış; TV kumandası belgelenmiyor. | **Motor portu adayı.** API 26 desteği için geriye uyumlu port gerekir; Android UI doğrudan alınmaz. |
| [MWM Chess](https://github.com/Matswm86/mwm-chess) | Satranç; saf Kotlin motor, 4 AI seviyesi, 3B taş animasyonları, aynı cihazda ve kodla çevrimiçi oyun. | GPL-3.0-or-later; minSdk 26; 3B modeller CC-BY-4.0, font OFL, SceneView/Filament Apache-2.0. | Android 8+ ve modern 3B; TV D-pad desteği ayrıca eklenmeli. | **Satranç için birinci motor/varlık adayı.** D-pad odak, büyük ekran tahta ve kumanda ile taş seçme/hamle onayı yeniden yapılır. |
| [Batak Android](https://github.com/ozanstn1-stack/batak-android) | Türkçe İhaleli Batak, dört oyuncu, eşsiz/eşli, üç AI seviyesi, animasyon ve ses. | Açık lisans dosyası bulunamadı. | minSdk 26, Compose; README portre tasarımını belirtiyor, TV kumanda desteği yok. | **Lisans netleşmeden alınmaz.** Yazarın açık lisans eklemesi veya yazılı izni gerekir. |

### Chogan içinden ilk değerlendirmeye alınacak oyunlar

1. **Tavla:** iki oyuncu ve bot zorlukları; mevcut tavla prototipinin gerçek kuralları ve bot kalitesiyle karşılaştırılacak.
2. **Satranç:** AI ve 600 bulmaca; MWM Chess ile motor/varlık karşılaştırması yapılacak, aynı kuralları iki kez entegre etmeyeceğiz.
3. **Dama:** birden fazla kural seti ve AI; Türk daması için kuralların uyumu ayrıca kontrol edilecek.
4. **Domino:** çift-altılı, All Fives ve bot; Türk domino varyantı seçeneği olarak değerlendirilecek.
5. **Gin Rummy:** set/seri ve AI; 101 Okey yerine geçmez, yalnızca kart oyunları koleksiyonuna ek adaydır.
6. **Ludo, Reversi, Mancala, Dokuz Taş, Mahjong Solitaire, Pasur, Hokm ve Shelem:** oyun mantıkları ayrı ayrı TV D-pad ve telefon kumandasıyla uyarlanabilir.

### Okey için net sonuç

Açık kaynaklarda bu taramada **lisansı açık, eksiksiz, güçlü botlu, Android TV D-pad desteği belgelenmiş bir Türk Okey/101 Okey uygulaması bulamadım**. En gelişmiş hazır paket OkeyGo Suite; ancak ücretli kaynak ve TV kumanda desteği doğrulanmış değil. Açık MIT Okey Game Engine ise tek başına tam oyun değil ve bazı doğrulama adımları eksik. Bu yüzden Okey için en güvenli yol, MIT motorun tamamlanmış parçalarını test etmek; eksikleri kendi kurallı motorumuzla tamamlamak veya OkeyGo için uygun kaynak lisansını edinmek. Rummikub klonlarını Türk 101 Okey diye sunmayacağız.

## Entegrasyon sırası

1. **Satranç:** MWM Chess'in saf Kotlin kuralları/AI katmanı ile 3B model, font, ses varlıklarını ayır; mevcut HayalOS oyun kabuğuna bağla; kumanda odaklarını ve 16:9 TV yerleşimini yeniden yaz.
2. **Okey:** MIT motorunun testlerini ve TODO doğrulamalarını tamamla veya doğrulanmış parçaları kendi testli motorumuzla birleştir. Oyun akışı, gösterge/okey, sahte okey, seri/grup, 7 çift, bitiş ve puanlamayı test et.
3. **Tavla:** GNUbg motorunu ayrı bir Android library/JNI modülüne port etme fizibilitesi; minSdk 26, NDK ABI, lisans ve APK boyutu doğrulaması.
4. **Ludo ve kart oyunları:** Kaynak lisansı net olan projeleri tek tek TV uyumlu Compose ekranlarına adapte et.
5. Her entegrasyondan sonra birim testleri, GitHub Actions derlemesi ve gerçek Android TV/kumanda testi yapılır.

## Mevcut entegrasyon durumu

Bu envanterdeki projelerin hiçbiri, yalnızca listede bulunduğu için HayalOS'a entegre edilmiş sayılmaz. Okey için HayalOS'ta ayrıca yazılmış erken aşama bir Compose masa prototipi vardır; bu belge hazırlanırken MIT Okey motoru ona bağlanmış değildir. Satranç ve Tavla kaynakları da henüz HayalOS'a kopyalanmamıştır.
