# HayalOS Launcher — Ana Yol Haritası

> Bu dosya projenin kalıcı ürün gereksinimleri ve görev havuzudur. Yeni sohbetlerde önce bu dosya, ardından `PROJECT_STATUS.md`, son olarak `main` dalının HEAD'i okunur.
> Hedef repo: `yataypak/HayalOSLauncher`
> Hedef dal: `main`
> Kapsam: HayalOS Launcher içindeki ana ekran, temalar, HayTv/IPTV, HayStore, Oyun Merkezi, ayarlar, güncelleme ve yayın altyapısı. Ayrı depo olan HayTube bu yol haritasına dahil değildir.

## Değişmez çalışma kuralları

1. Kullanıcı açıkça istemedikçe onaylanmış ana ekran düzeni ve tema kimliği korunur.
2. Eski veya vazgeçilmiş tasarımlar yeni görev gibi geri getirilmez.
3. Her özellik gerçek davranışla uygulanır; göstermelik ayar veya sahte içerik eklenmez.
4. Tamamlandı işareti için kod/inceleme kanıtı, başarılı ilgili derleme ve mümkünse cihaz testi ayrı ayrı kaydedilir.
5. Ana dal `main` korunur. Büyük/riski yüksek değişiklikler önce ayrı dalda yapılır; doğrulanmadan birleştirilmez.
6. Açık kaynak entegrasyonlarında lisans ve atıf şartları korunur. Lisanssız oyun ROM'ları projeye gömülmez.
7. TV kumandası/D-pad, gamepad, fare ve dokunmatik etkileşimleri tasarımın parçasıdır.
8. Her oturum sonunda `PROJECT_STATUS.md` güncellenir: tamamlanan iş, açık görev, commit SHA, Actions run, APK ve cihaz testi.
9. Build başarısı cihaz testi yerine geçmez. Başarısız/çalışmakta olan Actions sonucu başarılı diye raporlanmaz.

## Durum anahtarı

- [ ] Bekliyor
- [~] Üzerinde çalışılıyor
- [x] Kod/inceleme tamamlandı (derleme ve cihaz durumu ayrıca yazılmalı)
- [!] Hata/engel
- [>] Sonraki sırada

## 1. Ana ekran ve içerik deneyimi

- [ ] Ana ekranın onaylanmış TV odaklı düzenini koruyarak telefon/tablet/TV Box ekranlarına uyarlamak.
- [ ] Üst menüde saat; altında gün ve tarih göstermek.
- [ ] Üst menü ikonlarının çevresindeki gereksiz halka/daire arka planlarını kaldırmak.
- [ ] Arama alanını küçük `ARA` simgesine dönüştürmek.
- [ ] Namaz alanında namaz ve imsak bilgisi; daha küçük ezan kontrolü.
- [ ] Hava durumu verisinin yüklenmesini, yenilenmesini ve hata durumlarını düzeltmek.
- [ ] Döviz/finans alanında Bitcoin, Altın, Ethereum ve Borsa verilerini/ikonlarını göstermek.
- [ ] Rafları `Kanallar`, `Filmler`, `Diziler`, `Favori TV`, `Favori Radyo` olarak düzenlemek.
- [ ] TV, film ve dizi kaynaklarını birbirinden ayırmak; TV uygulamalarının film/dizi raflarını kirletmesini önlemek.
- [ ] Desteklenen uygulamalardan gerçek içerik almak; desteklenmeyen uygulama için içerik uydurmamak.
- [ ] 15 poster/banner içeriğini sırayla, yaklaşık 2–3 dakikada bir döndürmek.
- [ ] Poster/metadata eşleşmesi, önbellek, boş durum ve kaynak hatalarını denetlemek.
- [ ] Dock, kısayollar, kategori gezinmesi ve D-pad odak sırasını düzeltmek.
- [ ] Taşma, kırpılma, okunabilirlik ve yatay/dikey yerleşim testleri.

## 2. Tema ve görsel sistem

- [ ] İlk 5 özgün temayı korumak.
- [ ] Ana temada dock ikonlarının renk paletini kullanmak.
- [ ] Diğer temalarda belirlenen 10 dock rengini kart, çerçeve, poster, raf ve kategori yüzeylerinde tutarlı kullanmak.
- [ ] Cam Etiket temasını daha canlı/fantastik dock renkleriyle yenilemek.
- [ ] Hava, saat, namaz, döviz, Wi-Fi, ses, bildirim ve arama ikonlarında gereksiz halkaları kaldırmak.
- [ ] Kumanda odağını her temada belirgin ama göz yormayan şekilde göstermek.
- [ ] Tema değişimi ve kalıcı tema tercihini TV/telefon/tablette doğrulamak.

## 3. HayTv Player ve IPTV

- [ ] Tam ekran, TV-first oynatıcı deneyimini tamamlamak.
- [ ] TV, Film, Dizi ve Radyo modlarını aynı oynatıcı içinde doğru davranışla sunmak.
- [ ] TV modunda kanal, Film modunda içerik, Dizi modunda bölüm/sonraki bölüm davranışı.
- [ ] D-pad: OK ile kontrol/listeleri aç-kapat; yukarı/aşağı kanal veya liste gezinmesi; sol/sağ sarma/sekme davranışı.
- [ ] Dokunmatik: kanal kaydırma, çift dokunma ile geri/ileri sarma, sol bölgede parlaklık ve sağ bölgede ses kontrolü.
- [ ] Kontrollerin otomatik gizlenmesi ve oynatıcıdan çıkınca arka plan sesinin kesilmesi.
- [ ] Üst bilgi alanında kanal logosu ve mevcut/sonraki program; gereksiz orta ekran paneli olmaması.
- [ ] EPG panelini ekranın yaklaşık %40 genişliğinde, tam yükseklikte açmak.
- [ ] PiP ve EPG erişimini alt kontrol alanında düzenlemek.
- [ ] Alt kontrol satırını köşelere hizalamak; taşma ve çift butonları önlemek.
- [ ] TV/Film/Dizi/Radyo, Favori TV ve Favori Radyo kontrollerini küçük ve tutarlı sunmak.
- [ ] Araçlar/Kütüphane çekmecelerini ve odak durumlarını tamamlamak.
- [ ] Kaynak Merkezi'ni tam ekran, aramalı ve filtreli düzenlemek.
- [ ] M3U/M8U, Xtream, JSON, URL ve dosya kaynaklarını desteklemek.
- [ ] EPG indirme, eşleştirme, yenileme ve hata yönetimini güvenilir hale getirmek.
- [ ] Ses, altyazı, kalite, hız, sessiz, ileri/geri ve ses seviyesi kontrollerini gerçekten çalıştırmak.
- [ ] Arama alanlarının klavyeyi kendiliğinden açmasını önlemek.
- [ ] Yatay/dikey ekranlarda liste, kategori ve alt kontrollerin çakışmasını önlemek.
- [ ] IPTV için 100 gerçek ve işlevsel ayar hedefi; her ayarın davranışını ve kalıcı kaydını test etmek.

## 4. HayStore

- [ ] Eski mağaza görünümünü profesyonel tam ekran mağaza deneyimine dönüştürmek.
- [ ] Uygulama, oyun ve launcher kategorileri; arama, filtre, sıralama ve sayfalama.
- [ ] Detay ekranında ikon, poster, ekran görüntüsü, açıklama, geliştirici, sürüm, boyut ve uyumluluk.
- [ ] GitHub sürümlerinden güvenilir indirme bağlantıları ve sürüm seçimi.
- [ ] İndirme ilerlemesi, geçmişi, yeniden deneme ve hata yönetimi.
- [ ] Güncelleme bildirimleri ve güvenli kurulum akışı.
- [ ] Puan/yorum sistemi; yalnızca gerçekten mevcut ve doğrulanabilir verileri kullanmak.
- [ ] APK imza/SHA-256 doğrulaması ve hatalı imzada kurulumu engelleme.
- [ ] TV kumandası, gamepad ve dokunmatik erişilebilirliği.
- [ ] HayStore için 100 gerçek ve işlevsel ayar hedefi; ayarların kalıcı kaydını test etmek.

## 5. Oyun Merkezi

- [ ] Eski sorunlu Oyun Merkezi deneyimini tamamen yeni TV-first oyun kütüphanesiyle değiştirmek.
- [ ] Retro Oyun Arşivi'ni launcher içinde doğrudan oynatmak.
- [ ] Lisansı uygun hazır açık kaynak oyun projelerini incelemek ve kaynak koduyla entegre etmek.
- [ ] Görsel kalitesi yüksek oyunları önceliklendirmek.
- [ ] Her oyunda kumanda, gamepad, fare ve telefon kontrolünü sağlamak.
- [ ] Telefonla katılan oyuncular için ayrı kişisel kontrol/oyun görünümü.
- [ ] Okey'de 2/3/4 kişilik oturma ve yer seçimi; TV oyuncusu kendi ıstakasını görür, telefon oyuncusu karşısındaki oyuncu görünümünü alır.
- [ ] Okey, Pişti, Batak ve diğer oyunlarda kurallar, hamleler, sıra ve puanlamayı doğrulamak.
- [ ] 2048, XOX, Dört Sırada, Hafıza, Satranç, Dama ve Tavla oyunlarını tamamlamak.
- [ ] Retro oyunlarda kullanıcı ROM içe aktarma, çekirdek uyumluluğu, kayıt ve devam etme.
- [ ] Oyunlar için 50 gerçek ve işlevsel ayar hedefi; ayarların davranışını test etmek.
- [ ] Oyun kaynakları için lisans/atıf kayıtlarını tutmak; lisanssız ROM veya varlıkları gömmemek.

## 6. Ayarlar, izinler ve sistem

- [ ] Ayarları ana bölümler ve alt menüler halinde ikonlu/başlıklı gruplara ayırmak.
- [ ] Aynı ayarı birden fazla yerde göstermemek.
- [ ] Tüm ayarları tek tek denetlemek; göstermelik, çalışmayan veya kaydetmeyen ayarları düzeltmek.
- [ ] İlk açılış izin açıklamaları ve ayrı İzinler/Bildirimler bölümü.
- [ ] VPN/DNS bölümü ve gerçekten kullanılabilir ücretsiz seçenekler.
- [ ] Kullanılmayan eski IPTV ayarlarını kaldırıp kaynak yönetimini oynatıcıya taşımak.
- [ ] Kaldırılması kararlaştırılmış Su Asistanı ve Web Browser menülerini geri getirmemek.
- [ ] Sistem, uygulama ve sürüm bilgilerini doğru göstermek.

## 7. Güncelleme, indirme ve yayın

- [ ] Tek ve güvenilir güncelleme motoru.
- [ ] Doğru kanal/branch için en yeni sürümü bulmak; tek sayfa/100 kayıt sınırına takılmamak.
- [ ] Metadata, HTTPS, APK boyutu, SHA-256 ve imza doğrulaması.
- [ ] HTTP 404, eksik sürüm ve bir sürüm geriden görünme hatalarını çözmek.
- [ ] Android kurulum oturumu, FileProvider, base.apk ve `Session files in use` sorunlarını test etmek.
- [ ] Kalıcı release imzasını korumak; imza değişimiyle mevcut kurulumları bozmamak.
- [ ] Türkçe sürüm notları.
- [ ] Her sürümde APK ve ZIP çıktısı; APK ayrıca erişilebilir olmalı.
- [ ] Eski Actions/dal temizliğinde `main` ve gerekli yedekleri korumak.

## 8. Kalite, uyumluluk ve güvenlik

- [ ] Android 8+ uyumluluğu; Android 13 cihazda doğrulama.
- [ ] TV, TV Box, tablet ve telefon ekran/etkileşim testleri.
- [ ] Kumanda, D-pad, gamepad, fare ve dokunmatik regresyon testleri.
- [ ] Açılış/kapanış, ekran yönü, arka plan oynatma ve geri tuşu testleri.
- [ ] Çökme, ANR, bellek ve performans denetimleri.
- [ ] Ağ yok, API hatası, bozuk kaynak, eksik izin ve depolama dolu senaryoları.
- [ ] Her değişiklikte derleme ve uygun otomatik testler.
- [ ] Gerçek cihaz testi ile CI derleme sonucunu ayrı kaydetmek.
- [ ] Release APK imzası, sürüm numarası ve dosya bütünlüğünü doğrulamak.

## Öncelik sırası

1. Mevcut `main` durumunu ve son Actions sonucunu doğrula; eski proje takip dosyasını güncelle.
2. Ana ekran/tema regresyonlarını ve genel launcher gezinmesini tamamla.
3. HayTv Player ve IPTV işlevlerini/cihaz uyumunu tamamla.
4. HayStore indirme/kurulum ve güvenlik akışını tamamla.
5. Oyun Merkezi'ni entegre oyunlar ve çoklu kontrol ile tamamla.
6. Ayarların tamamını işlevsel olarak denetle.
7. Güncelleme/yayın altyapısı ve son cihaz testleri.

## Tamamlanma ölçütü

Bir görev ancak şu bilgilerle kapatılır:
- Yapılan değişiklik ve etkilenen dosyalar
- Commit SHA ve dal
- İlgili GitHub Actions run bağlantısı ve sonucu
- Üretilen APK/ZIP ve sürüm bilgisi (varsa)
- Gerçek cihaz testi: başarılı / başarısız / yapılmadı
- Kalan hata veya takip görevi

## Sohbetler arası devam

Yeni sohbet açıldığında kullanıcıdan gereksinimleri tekrar isteme. Önce:
1. Bu dosyayı oku.
2. `PROJECT_STATUS.md` dosyasını oku.
3. `main` dalının HEAD commit'ini ve en son Actions run'larını kontrol et.
4. Açık görevlerden öncelik sırasına göre ilk güvenli görevi seç.
5. Tamamlanan işi tekrarlamadan devam et.
