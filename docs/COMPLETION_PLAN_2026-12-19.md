# HayalOS — tamamlama ve doğrulama planı

Başlangıç: 19.12.2026, main `145c9d61d0c2e50637e4fe05f8f296954dfdd0b4`. Son konuşmadaki 141 maddelik ayrıştırılmış istek listesi kapsamdır; alt görevler ayrı kullanıcı mesajı sayısı değildir. Açık olan hiçbir madde sadece commit veya başarılı derleme nedeniyle bitmiş sayılmaz.

| Aşama | Kapsam | Kapanış koşulu |
|---|---|---|
| 1 | Ana ekran ve dokuz tema (1–33) | Onaylı referanslarla 9 temanın gerçek ekran görüntüsü karşılaştırması; görünürlük, sıralama, ölçü, konum, uzun basma, renk, kart ve dock kontrolleri |
| 2 | Kurulum (34–45) | Yeni/eski kullanıcı, TV/telefon/tablet, tema önizlemesi, izin kabul/red/iptal, isteğe bağlı paket, kaldığı adım ve kumanda alıştırması |
| 3 | Sistem temizliği (46–56) | Kaynak, manifest, bağımlılık ve APK içeriğinde VPN/DNS/SU kalıntı denetimi; kullanılan HayCast/çeviri/diğer işlevler ve kayıtlar korunur |
| 4 | Kaynaklar ve büyük katalog (57–85) | M3U/M3U8, Xtream, JSON, dosya, Stalker/MAC; 100.001+ kayıtlı gerçek oynatılabilir katalog, kaynak bazlı güvenli atomik güncelleme, tam Paging/arama ve düşük RAM testi |
| 5 | Player (86–118) | EPG, timeshift/catch-up, kayıt ve zamanlama/USB, kanal/profil, ses/altyazı, istatistik, çoklu ekran, ağ kaynakları; desteklenmeyen akışlar için açık hata, mevcut tasarım korunur |
| 6 | Kumanda (119–124) | Fiziksel Mi Box/TV'de D-pad ve CH+/CH−, OK, Geri, kaynak merkezi, EPG, kategori ve tüm odaklar; basılı tuş ve uzun listeler |
| 7 | Güncelleme (125–131) | Her iki APK indirme yolu, kesintiden devam, hız/ETA, dosya ve sertifika doğrulaması, aynı imzayla üzerine kurulum, Android 8+ |
| 8 | GitHub/yayın (132–141) | Yalnız main yayınları, eski dalların eşsiz değişiklik denetimi ve güvenli silme, debug/release APK ve ZIP, birim/emülatör testleri, gerçek cihaz testleri |

## Bu oturumda kaydedilen değişiklikler
- 10 ana ekran bölümünde tema bazlı boyut ayarı (%80–120), gerçek yerleşime bağlıdır; varsayılan %100 korunur. Serbest konumlandırma ve her bireysel kartın bağımsız konumu henüz eksiktir.
- Player OK basışının menü açıldıktan sonraki tekrar/bırakma olaylarının yeni düğmeye geçmesi önlenir. Kanal adımlama tam katalog indeksi üzerinden yapılır; hızlı tuş girişinde güncel kanal indeksini kullanır. Birim test eklenir.
- Derleme ve cihaz testi henüz bu yeni değişiklikler için tamamlanmadı.

## Uygulama kuralları
- Her değişiklik güncel main SHA üzerinden, force push olmadan yapılır. Kaynak veya kullanıcı kaydı silinmez.
- Her aşamada kaynak kod, birim test, derleme, imza ve uygun cihaz doğrulaması ayrı kaydedilir.
- Eksik işlevler için göstermelik düğme eklenmez. Desteklenmeyen kayıt/codec/protokoller açıkça belirtilir.
- Önceki onaylı tasarım referansının aslı yoksa piksel eşleşmesi iddia edilmez.
- Eski dal silme yalnızca eşsiz değişiklikleri birleştirip silme erişimini doğruladıktan sonra yapılır.
- Durum dosyası ve ROADMAP_MASTER güncel kalır; iş bitmeden açık maddeler kapatılmaz.

## Ek düzeltme
- 6417 derleme hatası: TvHome içindeki Compose DSL kapsamı nedeniyle maxWidth okunamıyordu; dış kapsamda yerel canvasWidth olarak alındı.
- Kurulumun özel erişimler adımına ekran üstünde gösterme, sistem ayarlarını değiştirme ve uygulama kullanım erişimi durumları ve ayrı Android ayar bağlantıları eklendi. İzinler otomatik verilmez.
- Yeni kaynak için derleme ve cihaz testi açık.

## HayCast kumanda düzeltmeleri (19.12.2026)
- Telefon komutları ana uygulama üzerinden tek hedefe yönlendirilir; Player aynı akışı ikinci kez dinlemez. D-pad ve OK normal Player odak yolunu kullanır; açık Android diyalogları için erişilebilirlik hizmeti gerekir.
- Sayısal tuşlar metin göndermek yerine Player kanal numarası / yerel tuş olarak işlenir. Kaynak merkezi doğrudan açılır, modal geri kapatma genişletilir.
- PWA ve APK içindeki kumanda eşit tutuldu: seri, sınırlı komut kuyruğu, hata ve kabul durumu, okunabilir tuşlar ve görünür odak. PWA önbellek sürümü yükseltildi.
- Fiziksel cihaz, izin, tüm komutların gerçek icrası ve PWA dağıtımı henüz doğrulanmadı. Kalan 141 maddelik plan açık.

## HayCast sözdizimi engeli
- PWA 36 derlemesinde tüm JavaScript'in yüklenmesini engelleyen dosya indirme URL'sindeki hatalı düzenli ifade düzeltildi. APK ve PWA kopyaları eşit. Tam betik sözdizimi kontrolü geçti; gerçek cihaz doğrulaması açık.

## IPTV JSON iyileştirmesi
- Düz JSON listeleri JsonReader ile tek öğe düzeyinde ayrıştırılır; iç içe katalog ve mevcut alan çözümleme davranışı korunur. Eksik JSON reddedilir. Dizi ebeveyni ile tek bölüm çift kaydı giderilir.
- 100.001 sentetik yayın, kesik JSON ve numarasız dizi bölümü testleri eklendi. Tam ağ akışı ve SQLite/Paging geçişi değildir; sonuç listesi halen RAM kullanır, nesne köklü JSON bütün ağaç olarak okunur. Test koşusu bekleniyor.

## Doğrulama ve Android kanal numarası düzeltmesi
- HayCast PWA 37: 44 sabit komut sözleşmesi, sayı tuşları, izin eşleşmesi, iki dağıtım kopyası, JavaScript sözdizimi ve ZIP yayınlama kontrolleri başarılı (50409308604).
- APK 6421 başarısız: Player kanal numarası durumunun iki kez tanımlanması. Yeni telefon tuşları mevcut fiziksel kumanda kanal numarası mekanizmasını kullanır; ikinci durum ve zamanlayıcı kaldırıldı. Yeni APK derlemesi ve cihaz testi açık.
