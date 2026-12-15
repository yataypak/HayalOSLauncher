# HayalOS Launcher — Kapsam ve Tamamlama Kontrol Listesi

> Bu belge 16.12.2026 çalışma kapsamını kaydeder. Her madde kod, Actions ve cihaz doğrulaması ayrı ayrı kanıtlanmadan tamamlandı sayılmaz.
> Repo: yataypak/HayalOSLauncher · çalışma dalı: feat/blank-studio-template-library · PR: #22 · hedef: main
> **Kural:** main dalına doğrudan yazma veya kullanıcı onayı olmadan PR birleştirme.

## Kapsam dışı / sabit kararlar

- [x] Güncelleme Merkezi ve güncelleme işlevleri için yeni görev ekleme veya geliştirme yapma.
- [x] Namaz, ezan, namaz widget'ı ve namaz ayarları için yeni görev ekleme veya geliştirme yapma.
- [x] HayStore ve Oyun menü girişleri görünür kalır; mağaza/indirme/oyun işlevleri kapalıdır.
- [ ] HayStore girişinde animasyonlu, görsel ağırlıklı “Çok Yakında” ekranı açıldığını doğrula.
- [ ] Oyun girişinde animasyonlu, görsel ağırlıklı “Çok Yakında” ekranı açıldığını doğrula.
- [ ] Bu iki ekrandan Geri/Back ile ana ekrana dönüşü ve TV kumandası odağını doğrula.
- [x] HayCast kapsam içindedir; medya aktarımı ve Player bağlantısı tamamlanmadan proje bitmiş sayılmaz.

## 1. Dal, derleme ve APK teslimi

- [ ] PR #22'in head dalının bu çalışma dalı olduğunu ve base dalının main kaldığını doğrula.
- [ ] En güncel commit için Actions Debug derlemesini başarıyla bitir.
- [ ] Kotlin/Gradle hata raporlarını incele; her gerçek derleme hatasını düzelt.
- [ ] Debug APK'nın üretildiğini, doğru adla paketlendiğini ve artifact olarak yüklendiğini doğrula.
- [ ] Kalıcı imza yapılandırması mevcutsa imzalı Release APK üret.
- [ ] Release APK imza sertifikasını mevcut kurulumun sertifikasıyla karşılaştır.
- [ ] APK paket kimliği, versionCode/versionName, minSdk ve hedef SDK'yı kontrol et.
- [ ] APK yapısını ve imza bütünlüğünü doğrula.
- [ ] APK ve ZIP'in aynı commit/kaynak sürümünden üretildiğini doğrula.
- [ ] Android 8+ kurulum/çalışma uyumluluğunu kontrol et.
- [ ] Android 13 / Xiaomi 22101316I ve Mi Box üzerinde temiz kurulum ve mevcut sürüm üstüne kurulum testi yap.
- [ ] Test kanıtlarını commit SHA, Actions run, artifact ve cihaz sonucu ile kaydet.

## 2. HayCast ve medya aktarımı

- [ ] HayCast yönetim merkezinin menüden açıldığını ve geri dönüşünün çalıştığını doğrula.
- [ ] QR eşleştirme akışını baştan sona tamamla: TV'de QR üret, telefonla okut, web sayfasını aç.
- [ ] Telefon, tablet ve PC tarayıcısından dosya/medya aktarımını doğrula.
- [ ] Kullanıcının web sitesi veya uygulama URL'si yapıştırabilmesini sağla.
- [ ] URL çözümleyiciyi yalnızca herkese açık ve doğrudan erişilebilir medya kaynaklarıyla sınırla.
- [ ] HTML5 video/source, OpenGraph video ve desteklenen JSON medya alanlarını çöz.
- [ ] HLS (.m3u8), DASH (.mpd), MP4, WebM, MKV, MOV ve desteklenen ses akışlarını denetle.
- [ ] Görsel URL'lerini ve dosyalarını tanı; Player'da görsel gösterimini doğrula.
- [ ] Video/ses/görsel çoklu seçim ve aktarım davranışını tamamla.
- [ ] “Player'a Yansıt / Player'a Gönder” eylemini HayTv Player'a bağla.
- [ ] Kaynak URL'sini değil gerçek medya URL'sini oynat; reklam, menü ve web sayfasını oynatma.
- [ ] Aktarım bağlantı anahtarı, oturum, yerel ağ ve bağlantı kesilmesi senaryolarını test et.
- [ ] Boyut sınırları, dosya türü doğrulaması ve dosya adı güvenliğini test et.
- [ ] DRM, blob, JS ile oluşturulan, oturum/çerez isteyen veya erişilemeyen kaynaklarda açık Türkçe desteklenmiyor mesajı göster.
- [ ] Çözümleyici ağ işlemlerinin ana UI thread dışında çalıştığını doğrula.
- [ ] Uçtan uca akışı telefon/tablet/PC → HayCast → HayTv Player olarak doğrula.

## 3. HayTv Player

- [ ] HayCast'tan gelen video/ses/görsel içeriklerinin doğru moda yönlendirildiğini doğrula.
- [ ] TV, Film, Dizi ve Radyo modlarının ayrı gezinme davranışlarını doğrula.
- [ ] TV modunda yukarı/aşağı ile kanal, Film modunda öğe/seek, Dizi modunda bölüm geçişini test et.
- [ ] OK ile kontrol/listelerin açılması ve tekrar OK ile kapanmasını doğrula.
- [ ] Kontrollerin otomatik gizlenmesini ve kapalıyken D-pad kanal değiştirmesini test et.
- [ ] Dokunmatik yatay/dikey kaydırma, çift dokunma ve ses/parlaklık hareketlerini doğrula.
- [ ] EPG yükleme, kanal eşleştirme, mevcut/sonraki program ve EPG çekmecesini test et.
- [ ] PiP, kaynak merkezi, favoriler, araçlar ve kütüphane çekmecelerinin odağını doğrula.
- [ ] Ses seviyesi, sessiz, ses izi, altyazı, kalite, hız, ileri/geri ve play/pause kontrollerini gerçek kaynakta test et.
- [ ] M3U/M3U8, Xtream, JSON, URL ve yerel dosya kaynaklarını ekleme/düzenleme/silme/yenileme akışını doğrula.
- [ ] Yatay/dikey telefon, tablet, TV ve küçük ekranlarda çakışma/taşma sorunlarını düzelt.
- [ ] Player kapanınca arka plan sesinin ve oynatmanın durduğunu doğrula.
- [ ] Ağ kesilmesi, bozuk liste, boş EPG ve oynatılamayan medya hata durumlarını test et.

## 4. Blank Studio / Tema Stüdyosu

- [ ] PR'daki hazır şablon/kategori sayısını gerçek kaynak kodundan doğrula; açıklamadaki sayılarla eşleştir.
- [ ] Şablonları hem Şablon & Yerleşim hem Bileşenler/Ekle alanından seçmeyi doğrula.
- [ ] Kategori filtresi, arama, görsel önizleme ve seçili tasarımı uygulama işlemini test et.
- [ ] Çoklu seçim, grup taşıma ve hizalama/dağıtma işlemlerini doğrula.
- [ ] Izgarayı aç/kapat ve ızgaraya yakalama davranışını test et.
- [ ] Kenar, yatay/dikey merkez ve diğer bileşenlere göre hizalama kılavuzlarını doğrula.
- [ ] Kılavuz çizgilerinin sürükleme bitince temizlendiğini doğrula.
- [ ] Telefon düzenleyicisi ve TV kumandası kullanımını ayrı ayrı test et.
- [ ] Tema, bileşen ve yerleşim değişikliklerinin kaydedilip yeniden açılışta korunduğunu doğrula.
- [ ] Canlı önizlemenin gerçek ayar değerleriyle güncellendiğini doğrula.

## 5. Tema ve görünüm özelleştirmeleri

- [ ] Daha önce onaylanan temaları ve ilk beş özgün temayı koru.
- [ ] Beyaz Minimal temasını açık gri, kırık beyaz ve duman grisi çizgisinde tut.
- [ ] Her temada ikon, buton, kart, raf, menü, dock, widget ve arka plan ayarlarını denetle.
- [ ] Uzun basma ile doğru öğenin ayar penceresinin açıldığını doğrula.
- [ ] Hazır renkler, paletler, fontlar, ikon paketleri, arka planlar ve çerçevelerin boş/etiketsiz kutu olmadığını doğrula.
- [ ] Boyut, köşe yarıçapı, kenarlık, gölge/derinlik, animasyon ve yazı ayarlarının gerçek etkisini doğrula.
- [ ] Her ayar penceresinde çalışan canlı önizleme sun.
- [ ] Üst menü genel çerçevesi/boş alanı ve üst ikonlar için ayrı düzenleme seçeneklerini doğrula.
- [ ] Raf başlığına uzun basınca raf düzenleme penceresini aç.
- [ ] Raf boyutu, kart boyutu, kategori adı/ikonu/rengi/arka planı ve görsel ayarlarını doğrula.
- [ ] Dock öğelerinde sıralama, boyut, renk, arka plan ve odak ayarlarını doğrula.
- [ ] Kumanda odak çerçevesini görünür fakat ince ve abartısız tut.
- [ ] Tema değişiminde ayarların ve görünümün bozulmadığını test et.

## 6. Ana ekran ve medya rafları

- [ ] Üst menü saat/tarih ve ikon düzenini onaylı tasarıma göre doğrula.
- [ ] 15 banner/poster öğesinin sıralı ve 2–3 dakikalık geçişle döndüğünü doğrula.
- [ ] Poster başlığı ile görselin gerçek içerikle eşleşmesini kontrol et.
- [ ] Netflix, Prime Video, YouTube, Disney+, Exxen, Stremio, Nuvio, TVMate ve desteklenen diğer uygulamalardan yalnızca gerçekten alınabilen içerikleri göster.
- [ ] Desteklenmeyen uygulamalar için sahte içerik üretme/gösterme.
- [ ] Kanallar, Filmler ve Diziler raflarının veri kaynaklarının karışmadığını doğrula.
- [ ] Favori TV ve Favori Radyo ayrımını koru.
- [ ] TV/Film/Dizi/Radyo tür etiketlerinin doğru Türkçe içerik türünü gösterdiğini doğrula.
- [ ] Ana ekranı telefon, tablet, yatay TV ve farklı çözünürlüklerde test et.

## 7. Bağlantı Merkezi ve Hızlı Ayarlar

- [ ] Wi-Fi kartının Android sürümüne uygun sistem paneli/ayarını açtığını doğrula.
- [ ] Bluetooth kartının doğru sistem ayarını açtığını doğrula.
- [ ] Modern Android sürümlerinde üçüncü taraf uygulama kısıtlarını aşmaya çalışma; doğrudan aç/kapat yapılamıyorsa sistem paneliyle açıkça belirt.
- [ ] Ses seviyesi ve sessize alma kontrollerini fiziksel kumanda tuşlarıyla birlikte test et.
- [ ] Bildirim, uygulama, ağ ve cihaz ayar kısayollarını doğrula.
- [ ] Panelin telefon/TV boyutlarında taşmadığını ve D-pad odağının kaybolmadığını test et.

## 8. Tüm Uygulamalar ve uygulama yönetimi

- [ ] Tüm Uygulamalar ekranının kategori, arama ve sıralamasını doğrula.
- [ ] Uygulama uzun basma menüsünde favori, dock, klasör, grup, kategori, gizle/göster ve kaldır eylemlerini tamamla.
- [ ] Klasör oluşturma, yeniden adlandırma ve klasörden çıkarma davranışını doğrula.
- [ ] Kumanda tek basışının Tüm Uygulamalar ekranını açtığını doğrula.
- [ ] Kumanda çift basışının çalışan uygulamalar penceresini açtığını doğrula.
- [ ] Çalışan uygulamaları tek tek ve topluca kapatma akışını test et.
- [ ] Netflix tuşunda Netflix yoksa Canlı TV yedeğini doğrula.
- [ ] Prime Video tuşunda Prime yoksa YouTube yedeğini doğrula.
- [ ] Tuş yedek davranışlarını ayarlardan değiştirilebilir yap ve test et.

## 9. İzinler ve ilk kurulum

- [ ] İlk açılış izin açıklamalarını ve istek zamanlamasını doğrula.
- [ ] Bildirim ve gerekli medya/ağ izinlerinin reddedilmesi durumunu test et.
- [ ] Özellik izinlerini gerektiği anda iste; gereksiz izin isteme.
- [ ] Varsayılan launcher seçimini Android'in desteklediği sistem ekranıyla tamamla.
- [ ] HOME tuşu, cihaz yeniden başlatma ve launcher seçimi kalıcılığını test et.

## 10. Genel kalite ve teslim doğrulaması

- [ ] Kotlin/Gradle derlemesini her anlamlı değişiklikten sonra doğrula.
- [ ] İlgili otomatik testleri ekle/çalıştır; yalnızca derleme başarısını özellik testi sayma.
- [ ] Android 8+, Android 13, Android TV/Google TV/TV Box, tablet ve telefon regresyonlarını yap.
- [ ] Açılış, bellek, ANR, ağ yok, depolama dolu ve izin reddi senaryolarını test et.
- [ ] Her tamamlanan madde için commit SHA, Actions run ve test kanıtını kaydet.
- [ ] Gerçek cihaz testi gerektiren maddeleri cihazda denenene kadar açık bırak.
- [ ] PR #22 değişikliklerini son kez gözden geçir; main'e birleştirme yapma.

## Son durum kaydı

| Alan | Kod durumu | Actions | Gerçek cihaz |
|---|---|---|---|
| Derleme/APK | İncelemede | Bekliyor | Bekliyor |
| HayCast | Kısmi uygulama mevcut | Bekliyor | Bekliyor |
| HayTv Player | Kısmi uygulama mevcut | Bekliyor | Bekliyor |
| Blank Studio | Geliştirmeler mevcut | Bekliyor | Bekliyor |
| Tema/ana ekran | Geliştirmeler mevcut | Bekliyor | Bekliyor |
| Hızlı ayarlar | Kısmi uygulama mevcut | Bekliyor | Bekliyor |
| Tüm Uygulamalar/kumanda | İncelenecek | Bekliyor | Bekliyor |
| İzinler/ilk kurulum | İncelenecek | Bekliyor | Bekliyor |
| HayStore/Oyun pasif ekranları | Kod mevcut, doğrulanacak | Bekliyor | Bekliyor |
