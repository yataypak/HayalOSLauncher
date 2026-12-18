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

## 11. HayCast — güvenli, genişletilebilir aktarım altyapısı

> **Player koruma kuralı:** Mevcut HayTv Player arayüzü, oynatma motoru, kanal/EPG davranışları, kumanda tuşları, liste/çekmece düzeni ve mevcut kaynak yönetimi bu çalışma sırasında değiştirilmez. HayCast ayrı modül/servis olarak geliştirilir. Player'a yalnızca tanımlı ve geriye uyumlu bir medya teslim arayüzü üzerinden bağlanır. Zorunlu entegrasyon değişikliği gerekiyorsa önce mevcut davranışın regresyon testi yazılır; değişiklik izole tutulur ve test edilmeden birleştirilmez.

### Mimari ve modülerlik
- [ ] HayCast alıcı, gönderici, eşleştirme, kaynak çözümleme, aktarım kuyruğu ve Player köprüsünü birbirinden ayrılmış modüller halinde düzenle.
- [ ] Player koduna doğrudan bağımlı olmayan bir HayCast çekirdeği kur; Player yalnızca doğrulanmış medya öğesi/URI teslim sözleşmesini tüketir.
- [ ] Medya aktarımı için tür, MIME, URI, başlık, süre, boyut, küçük resim, kaynak adı, erişim başlığı ve destek bilgilerini taşıyan tek bir medya tanımı kullan.
- [ ] Aktarım durumlarını (bekliyor, bağlandı, çözümleniyor, hazır, gönderiliyor, tamamlandı, iptal, hata) açık durum makinesiyle yönet.
- [ ] Gönderici/alıcı protokol sürümlemesi ve geriye uyumluluk ekle.
- [ ] Yerel ağ keşfi, QR ile eşleştirme ve manuel IP/bağlantı kodu yedeğini ayrı katmanlarda tasarla.
- [ ] Aynı ağ, farklı ağ, erişim noktası izolasyonu, VPN, IPv4/IPv6 ve bağlantı değişimi durumlarını ele al.
- [ ] WebSocket/HTTP aktarım kanallarında bağlantı kopması, yeniden bağlanma, zaman aşımı ve iptal desteği ekle.
- [ ] Büyük dosyalarda belleğe tüm dosyayı almadan parçalı/akış tabanlı aktarım kullan; aktarım ilerlemesini ve hızını göster.
- [ ] Arka plan/ekran kapanması, Android servis yaşam döngüsü, pil optimizasyonu ve uygulama kapanması durumlarını güvenli yönet.
- [ ] Birden fazla gönderici ve birden fazla alıcıyı; aynı anda birden çok medya öğesini sıraya alma/iptal etme davranışlarını test et.
- [ ] Dosya türü ve boyut sınırlarını, boş disk alanını, bozuk dosyayı ve yarım kalan aktarımı kontrol et.
- [ ] Android SAF/URI izinlerini koru; geçici URI izinlerini aktarım bitene kadar yaşat, kalıcı erişim mümkün değilse kopyalama/alternatif akış kullan.
- [ ] Alıcıda kaydetme konumu seçimi, çakışan dosya adları, devam ettirme ve aktarım geçmişi davranışlarını ekle.
- [ ] Telefon/tablet/PC web gönderici ekranını mobil ve masaüstünde kullanılabilir, erişilebilir ve Türkçe yap.
- [ ] QR kodunda hassas veri veya kalıcı parola taşıma; kısa ömürlü tek kullanımlık eşleştirme kodu ve cihaz onayı kullan.
- [ ] Eşleşen cihazı adlandırma, izin verilen cihazları listeleme, erişimi kaldırma ve tüm oturumları kapatma kontrolleri ekle.
- [ ] Yerel ağ dışından erişimi varsayılan kapalı tut; uzaktan erişim açılırsa açık onay, kimlik doğrulama ve şifreli taşıma zorunlu olsun.
- [ ] Gelen dosyalarda MIME/uzantı tutarlılığı, dosya adı temizliği, path traversal engeli ve boyut sınırı uygula.
- [ ] Web URL çözümlemede yalnızca herkese açık, kullanıcı tarafından gönderilen kaynakları işle; SSRF için localhost, özel IP aralıkları, link-local, metadata adresleri ve yönlendirme hedeflerini engelle.
- [ ] HTTP yönlendirme zincirini, DNS rebinding riskini, güvenli olmayan şemaları ve beklenmeyen içerik türlerini doğrula.
- [ ] Çerez, oturum, DRM anahtarı, erişim kontrolü veya ücretli erişim mekanizmalarını aşmaya çalışma; desteklenmeyen kaynakta anlaşılır hata göster.
- [ ] JavaScript çalıştıran tam tarayıcı gibi davranma; JS/blob/DRM/oturum gerektiren sayfalar için açık destek sınırı göster.
- [ ] HTML meta, OpenGraph, HTML5 video/source, JSON-LD ve açık medya bağlantısı çözümlemesini öncelik sırasıyla yap; sayfa URL'sini asla doğrudan medya gibi oynatma.
- [ ] HLS/DASH manifest ve segment URL'lerinde güvenli yönlendirme, göreli URL, MIME ve erişim başlığı yönetimini test et.
- [ ] Kaynak çözümleme ve ağ işlemlerini ana UI thread dışında çalıştır; iptal edilebilir istekler ve makul zaman aşımı kullan.
- [ ] Hata günlüklerinde URL sorgu parametreleri, erişim belirteçleri, çerezler ve kişisel verileri maskele.
- [ ] Güvenlik testleri: sahte QR, süresi geçmiş kod, yetkisiz gönderici, büyük dosya, bozuk MIME, kötü amaçlı dosya adı, özel IP URL'si, yönlendirme zinciri ve ağ kopması.
- [ ] HayCast için birim testleri, protokol/çözümleyici testleri ve telefon→TV uçtan uca testleri ekle.

### Player'a güvenli teslim
- [ ] HayCast, Player'ın mevcut ekranını veya gezinme yapısını değiştirmeden doğrulanmış medya öğesini teslim etsin.
- [ ] Mevcut Player oturumu/kanalı varsa HayCast aktarımı başlamadan kullanıcıya açık seçim sun; otomatik kanal değiştirme veya oynatmayı kesme yapma.
- [ ] Kullanıcı onayı olmadan mevcut oynatmayı durdurma, kaynak değiştirme, ses/parlaklık ayarını değiştirme veya Player'ı kapatma.
- [ ] Video/ses içeriğini Player'ın desteklediği medya teslim arayüzüne yönlendir; görselleri mevcut Player deneyimini bozmayan ayrı bir görüntüleme hedefiyle sun.
- [ ] Desteklenmeyen medya türünde Player'ı başlatma; HayCast merkezinde nedenini göster.
- [ ] Player'a entegrasyon için gereken her değişikliği ayrı commit ve ayrı testle yap; Player'ın mevcut TV/Film/Dizi/Radyo, EPG, PiP, kumanda, dokunmatik ve tam ekran senaryolarında regresyon testi geçmeden tamamlandı işaretleme.
- [ ] HayCast kapatıldığında Player'ın mevcut oynatma durumu, ses odağı ve yaşam döngüsü etkilenmesin.

## 12. Film, dizi ve kanal kartlarında video önizleme / fragman

### Film ve dizi kartları
- [ ] Film ve dizi kartlarında yalnızca poster değil, gerçek fragman/video önizlemesi de göster.
- [ ] Kart seçildiğinde/üzerinde odak beklediğinde kısa gecikmeyle sessiz önizleme başlat; odak başka karta geçince önceki önizlemeyi durdur.
- [ ] Kullanıcı ayarından otomatik önizlemeyi aç/kapat, başlama gecikmesini ve sessiz/sesli davranışını seçebilsin.
- [ ] TV kumandasında odakla önizleme; dokunmatik ekranda kart seçimiyle önizleme davranışını ayrı ayrı doğrula.
- [ ] Fragman kaynağı metadata sağlayıcısı veya açıkça tanımlı güvenilir medya kaynağından gelsin; sahte/uydurma fragman URL'si üretme.
- [ ] Fragman yoksa poster, hareketli görsel veya açıklama ile temiz geri dönüş göster; boş siyah video alanı bırakma.
- [ ] Fragman oynatımı ana film/dizi oynatımından ayrı önizleme oturumu kullansın; kullanıcı asıl içeriği başlatmadıkça tam Player oturumunu değiştirmesin.
- [ ] Önizleme sessiz başlasın; sesli oynatma yalnızca kullanıcı açıkça etkinleştirirse gerçekleşsin.
- [ ] Aynı anda yalnızca bir kart önizlemesi çalışsın; kart listesi kaydırıldığında eski decoder ve ağ isteği kapatılsın.
- [ ] Önizleme süre sınırı, önbellek, düşük bant genişliği, veri tasarrufu ve düşük donanım ayarlarını uygula.
- [ ] İçerik derecelendirmesi/yaş profili ve kullanıcı gizlilik ayarlarına uy.
- [ ] Fragman oynatılamazsa kart seçimini, liste kaydırmasını veya kumanda odağını kilitleme.

### Canlı TV kanal kartları
- [ ] Kanal kartlarında canlı yayın önizlemesi göster; yalnızca kanalın gerçekten erişilebilir akışını kullan.
- [ ] Kart odağına gelince ayarlanabilir kısa gecikmeyle küçük/sessiz canlı önizleme başlat.
- [ ] Kanal önizlemesi ana Player kanalını değiştirmesin ve mevcut oynatmayı kesmesin.
- [ ] Önizleme penceresinde kanal logosu, kanal adı ve yayın durumu göster.
- [ ] Kullanıcı kanalı seçtiğinde mevcut normal tam ekran kanal açma davranışı aynen korunsun.
- [ ] Aynı anda tek kanal önizlemesi çalışsın; odak değişince önceki akışı kapat ve kaynakları serbest bırak.
- [ ] Önizleme için ayrı düşük çözünürlük/bitrate seçeneği varsa kullan; yoksa ana akışın kaynaklarını tüketmeyecek kontrollü çözüm uygula.
- [ ] EPG'den mevcut program adı ve varsa program görselini önizleme kartında göster; EPG yoksa alanı boş/yanlış bilgiyle doldurma.
- [ ] Şifreli, erişilemeyen veya desteklenmeyen kanal akışında siyah ekran yerine durum mesajı göster.
- [ ] Kanal önizlemesinin TV kutularında CPU/GPU, bellek, decoder ve ağ tüketimini ölç; düşük donanımda otomatik kapat/azalt.
- [ ] Kanal önizlemesi için kullanıcı ayarı: açık/kapalı, gecikme, ses kapalı/açık (varsayılan kapalı), önizleme boyutu ve düşük veri modu.
- [ ] Kanal kartı önizleme testlerini yatay/dikey ekran, TV kumandası, dokunmatik, PiP ve mevcut EPG ile birlikte çalıştır.

### Önizleme kalite ve regresyon testleri
- [ ] Önizleme oynatıcısı ile ana Player'ın decoder, ses odağı, medya oturumu ve yaşam döngüsünü birbirinden ayır.
- [ ] Önizleme başlat/durdur, hızlı kart değiştirme, liste kaydırma, ekran uykuya geçme ve uygulama arka plana gitme testlerini yap.
- [ ] Ağ yavaş, bağlantı yok, akış 404, codec desteklenmiyor ve metadata eksik durumlarını test et.
- [ ] Önizleme kapalıyken gereksiz ağ isteği/decoder çalışmadığını doğrula.
- [ ] Önizleme başarısızlığının ana Player oynatımına veya HayCast aktarımına etkisi olmadığını doğrula.
- [ ] Film/dizi fragmanı ve kanal canlı önizlemesini farklı kaynaklarla gerçek Android TV cihazında test et.


## 13. QR ile telefon kontrol merkezi — dosyasız TV kumandası ve uzaktan yönetim

> **Amaç:** QR kod okutulduğunda telefonda HayalOS'un yerel kontrol sayfası açılır. Kullanıcı dosya göndermeden TV arayüzünü yönetir, içerik arar/seçer, Player'ı kontrol eder ve bağlantıyı güvenle kapatır. Bu kontrol merkezi HayTv Player'ın mevcut arayüzünü yeniden tasarlamaz; yalnızca izin verilen komutları mevcut uygulama katmanına iletir.

- [ ] QR kontrol merkezinde dosya yükleme/indirme alanı bulunmasın; telefonun ana işi TV arayüzü, içerik seçimi ve Player kontrolü olsun. Dosya aktarımı ayrı bir HayCast özelliği olarak kalır.
- [ ] Her QR oturumu yalnızca bir tarayıcı oturumuna bağlansın; TV onayı olmadan komut, ekran görüntüsü veya içerik listesi açılmasın.
- [ ] TV ekranı önizlemesinde dokunma koordinatlarını ekran çözünürlüğüne ölçekle; güvenli ekranları yakalamaya çalışma.
- [x] Telefonla metin girişi yalnızca TV'de odaklı ve düzenlenebilir bir metin alanı varken çalışsın; erişilebilirlik izni olmadan komut alıcısı çalışmaz.

### QR eşleştirme ve telefon web uygulaması
- [ ] TV'de HayCast ekranından “Telefonla Kontrol Et” seçeneği sun.
- [ ] TV, kısa ömürlü, tek kullanımlık ve tahmin edilemez eşleştirme kodu içeren QR üret.
- [ ] QR okutulunca Android/iPhone/tablet/PC tarayıcısında kurulum gerektirmeyen, mobil uyumlu HayalOS kontrol web sayfasını aç.
- [ ] Sayfa yalnızca aynı yerel ağdaki TV'ye bağlansın; bağlantı hedefini TV'nin ürettiği güvenli oturum bilgisi belirlesin.
- [ ] QR kodu parola, kalıcı token veya hassas kullanıcı verisi taşımasın; süre dolunca otomatik geçersiz olsun.
- [ ] TV ekranında bağlanan cihazın adı ve onay isteği göster; TV kullanıcısı izin vermeden komut kabul etme.
- [ ] Birden fazla telefon bağlanırsa her cihazı ayrı göster; birincil kumanda seçimi ve yetki iptali sun.
- [ ] Bağlantı koptuğunda otomatik yeniden bağlanma yalnızca geçerli oturumda olsun; süresi dolmuş token ile erişim verme.
- [ ] Kontrol sayfasında bağlantı durumu, TV adı, pil/bağlantı gibi telefondan güvenle alınabilen bilgiler ve “Bağlantıyı Kes” eylemi bulunsun.
- [ ] Sayfa TV bulunamazsa manuel IP/kod ile eşleştirme ve tekrar QR okutma seçeneği sunsun.
- [ ] Telefon ekranı kilitlendiğinde, tarayıcı arka plana geçtiğinde ve Wi-Fi değiştiğinde oturumun güvenli davranışını test et.

### Dosya göndermeden TV arayüzünü yönetme
- [ ] Telefonu tam dokunmatik kumanda olarak kullan: yön tuşları (yukarı/aşağı/sağ/sol), OK/Seç, Geri, Ana Sayfa ve Menü.
- [ ] Telefon kumandasında Son Uygulamalar ve Hızlı Ayarlar kısayollarını sun.
- [ ] Player sekmesinde EPG, PiP/çoklu ekran, kaynaklar, araçlar, kütüphane, arama ve Player ayarları kısayolları bulunsun.
- [ ] TV ekranı önizlemesinde tek dokunma ve kaydırma hareketlerini TV'ye aktar.
- [ ] Dokunmatik kaydırma alanını ekle; parmak hareketlerini TV D-pad hareketlerine kontrollü şekilde dönüştür.
- [x] TV ekran önizlemesinde 520 ms uzun basma, 320 ms çift dokunma algılama ve kaydırma ayrımı; uzun basma süresi Erişilebilirlik hareketine aktarılır.
- [x] Erişilebilirlik olaylarından TV'deki odaklı öğenin metin/açıklamasını telefondaki Player durumuna aktar; parola alanı metnini göstermeyip yalnızca 'Parola alanı' etiketi kullan.
- [ ] TV arayüzünde gezinme, menü açma-kapama, liste kaydırma, kategori değiştirme ve geri dönme işlemlerini yönet.
- [ ] Ana ekran, Tüm Uygulamalar, Ayarlar, HayCast, kaynak merkezi ve desteklenen diğer bölümler arasında geçiş komutları ekle.
- [ ] Uygulama başlatma, uygulamadan çıkma ve çalışan uygulamalar penceresi komutlarını mevcut launcher izinleriyle sınırla.
- [ ] Klavye girişini telefondan sağla: arama, URL, kaynak adı ve metin alanına yaz; TV'de sanal klavyeyi gereksiz yere açma.
- [ ] Ses aç/kıs, sessize al, parlaklık (cihaz izin veriyorsa), oynat/duraklat ve medya gezinme tuşlarını ayrı komutlar yap.
- [ ] Kumanda titreşimi/geri bildirim ayarı ekle; web tarayıcısının desteklemediği titreşimi zorunlu kılma.
- [ ] Telefon bağlantısı yokken fiziksel TV kumandasının tüm işlevleri aynen çalışmaya devam etsin.

### Telefonda TV arayüzünü görüntüleme ve durum senkronizasyonu
- [ ] TV ana ekranının ve desteklenen menülerin canlı durum/önizlemesini telefona aktar; bu, dosya aktarımından ayrı bir ekran kontrol akışı olsun.
- [ ] İlk sürümde düşük bant genişlikli ekran görüntüsü/yenileme tabanlı yöntem kullan; destekleniyorsa verimli ve güvenli akış yöntemine yükselt.
- [ ] Ekran görüntüsü aktarımında kare hızı, çözünürlük, kalite ve veri kullanımını ayarlanabilir yap.
- [ ] Telefon ekranında TV görüntüsüne dokununca dokunulan koordinatı TV arayüzüne eylem olarak gönder; koordinatları TV çözünürlüğüne doğru ölçekle.
- [x] Telefon kontrol sayfasında ekran önizlemesini duraklat/devam ettir; duraklatıldığında yeni ekran görüntüsü isteği gönderme.
- [ ] DRM korumalı/video güvenli pencereleri, sistem izin ekranlarını ve Android'in yakalamaya izin vermediği alanları atlatmaya çalışma; siyah/boş görüntü yerine açıklama göster.
- [x] Erişilebilirlik odağındaki parola alanını telefondaki odak bilgisinde 'Parola alanı' olarak göster; parola alanı odaktayken yeni ekran görüntüsü yakalamayı durdur.
- [ ] Görüntü aktarımı kapalıyken arka planda ekran görüntüsü alma veya gönderme yapma.
- [ ] Telefon ve TV arayüz durumlarını olay kimliği/sıra numarası ile senkronize et; eski olayların yeni seçimi ezmesini engelle.
- [ ] Gecikme, bağlantı kalitesi ve son senkronizasyon zamanını göster; komutların gönderildi/alındı/uygulandı durumunu ayırt et.

### HayTv Player'ı telefondan yönetme — mevcut Player korunacak
- [ ] Telefon ekranında Player'ın mevcut görünümünü bozmayacak ayrı bir “Şimdi Oynatılıyor” kontrol yüzeyi sun.
- [ ] Mevcut içeriğin adı, kanal/film/dizi adı, mevcut program/EPG ve oynatma durumunu yalnızca mevcut Player'ın sağladığı verilerden göster.
- [ ] Play/pause, ileri/geri sarma, önceki/sonraki, ses, sessiz, altyazı, ses izi, kalite ve hız komutlarını yalnızca Player destekliyorsa sun.
- [ ] TV/Film/Dizi/Radyo moduna göre geçerli komutları göster; geçersiz komutları gizle veya pasif yap.
- [ ] Kanal listesi, film/dizi listesi, favoriler ve EPG üzerinde telefondan gezinme ve öğe seçimi sun.
- [ ] Kullanıcı telefonda kanal/film/bölüm seçtiğinde TV'de oynatmayı başlatmadan önce gerekiyorsa onay iste; seçim ve oynat komutunu ayrı tut.
- [ ] Telefonda seçilen öğeyi TV'deki ana Player'a gönderirken mevcut içeriği kesme/değiştirme davranışını açıkça bildir ve onay al.
- [ ] Player kontrolü ile HayCast medya gönderimini birbirinden ayır; dosya/URL gönderme ekranı Player kumandasının yerine geçmesin.
- [ ] Player'ın fiziksel kumanda, dokunmatik, PiP, EPG, ses odağı, tam ekran ve yaşam döngüsü davranışını değiştirme.
- [ ] Telefon bağlantısı kesilince TV'deki oynatma ve fiziksel kumanda çalışmaya devam etsin.
- [ ] Komut tekrarları, gecikmeli yanıtlar ve hızlı art arda tuş basışlarında çift kanal atlama/çift oynatma oluşmasın.

### Telefonda içerik seçimi ve TV'ye gönderme
- [ ] Telefon kontrol sayfasında TV'de mevcut olan içerik kaynaklarını/kategorilerini listele; yalnızca TV'nin erişebildiği kaynakları göster.
- [ ] Kanal, film, dizi, bölüm, radyo ve favori listelerinde arama ve filtreleme sun.
- [ ] Kartlarda poster/logo, başlık, tür, süre ve mevcutsa EPG/özet bilgisini göster.
- [ ] Film/dizi için bölüm seçimi: sezon → bölüm → oynat; seçilen bölüm ve sezon TV'de doğrulansın.
- [ ] Kanal seçimi: kategori → kanal → canlı yayını aç; TV'deki ana Player'da oynatma başlamadan önce kullanıcı onayı al.
- [ ] TV'deki mevcut uygulama/kaynak açma davranışına uy; telefondan yeni veya desteklenmeyen bir uygulama uydurma.
- [ ] Telefon üzerinden URL yapıştırma ve medya çözümleme akışını dosyasız kontrol akışından ayrı bir sekmede sun.
- [ ] “TV'de Aç”, “Sıraya Ekle”, “Bilgi Göster” ve “Vazgeç” eylemlerini birbirinden ayır.
- [ ] TV'de seçilen içerik artık mevcut değilse veya erişilemiyorsa telefonda anlaşılır hata göster; başka içeriği otomatik başlatma.
- [ ] Kullanıcı onayı olmadan TV'de uygulama açma, kaynak değiştirme veya mevcut oynatmayı kesme.

### Güvenlik, yetkilendirme ve mahremiyet
- [ ] Kontrol API'sini yalnızca loopback/TV'nin yerel ağ arayüzünde dinlet; internete açık sunucu gibi yayınlama.
- [x] Origin/Host doğrulaması, CSRF koruması, kısa ömürlü oturum token'ı ve eşleştirme onayına bağlı komut yetkilendirmesi uygula.
- [x] POST isteklerinde Content-Length zorunluluğu ve 8 KB gövde sınırı uygula; uzunluğu belirtilmeyen/chunked istekleri gövde ayrıştırılmadan reddet.
- [ ] WebSocket mesajlarında boyut, tür, hız ve komut allowlist kontrolü yap; keyfi kod/komut çalıştırma olmasın.
- [x] Ekran görüntüsü, uygulama başlatma, Player kontrolü ve içerik değiştirme izinlerini ayrı yetki kapsamlarına ayır.
- [x] TV eşleştirme onayında altı ayrı izin seçeneği sun; temel kumanda dışındaki izinleri varsayılan kapalı tut.
- [x] API uç noktalarını izin kapsamlarıyla doğrula; ekran, içerik, Player durumu, medya aktarımı ve uygulama komutlarını ayrı koru.
- [x] Telefon web arayüzünde yalnızca TV tarafından verilen izinlerin sekme ve kontrollerini göster; izin yokken ilgili veri sorgularını çalıştırma.
- [x] Bağlantı sekmesinde TV tarafından verilmiş izinlerin açık özetini göster.
- [x] Medya aktarımı izni verildiğinde telefon kontrol merkezinde URL gönderme alanını aç; diğer durumlarda gizle.
- [x] Telefon URL gönderiminde telefon tarafında da onay iste; TV'ye ulaşan bağlantıyı Player'da açmadan önce TV'de ikinci bir onay göster.
- [x] QR oturumu kapatıldığında veya süresi dolduğunda verilen izinleri de sıfırla.
- [x] Kumanda eylemlerinin en az yetki kapsamına eşlenmesi ve bilinmeyen izin adlarının temizlenmesi için otomatik testler ekle; testlerin Actions sonucu ayrıca doğrulanacak.
- [ ] Her cihaz için oturum sonlandırma, izin geri alma ve tüm bağlantıları kapatma seçeneği sun.
- [ ] Eşleştirme denemelerini sınırla; kod tahmini, tekrar oynatma (replay), sahte Origin ve yetkisiz cihaz testleri yap.
- [x] URL aktarımı ve genel kumanda komutlarına ortak hız sınırı uygula; komut kuyruğu doluysa başarılı yanıt verme.
- [x] `/command` uç noktasının da ortak hız sınırını kullanmasını sağla; spam komutları kuyruğa ulaşmadan reddet.
- [x] `/command` isteğinde hız sınırını yalnızca bir kez uygula; aynı isteğin kendi kendini ikinci kez engellemesini önle.
- [x] QR oturumu kapatılırken önceki içerik kataloğu, ekran görüntüsü ve Player/odak durumunu temizle.
- [x] Kullanıcı bağlantıyı kestiğinde de oturum token'ı, tarayıcı eşleşmesi, içerik kataloğu, ekran görüntüsü, Player durumu ve odak bilgisini temizle.
- [ ] Kontrol geçmişinde hassas URL/token/parola saklama; günlüklerde sırları maskele.
- [ ] QR kodu TV'de yenilendiğinde eski kod ve oturumların geçersizleştiğini doğrula.
- [ ] Ekran paylaşımı her zaman TV'de görünür göstergeyle belli olsun ve TV'den tek tuşla kapatılabilsin.

### Kontrol merkezi arayüzü ve kullanılabilirlik
- [ ] Telefon ekranında alt gezinme: Kumanda, TV Ekranı, İçerik, Şimdi Oynatılıyor ve Bağlantı sekmeleri sun.
- [ ] Tek elle kullanım için büyük, aralıklı ve erişilebilir kumanda tuşları tasarla.
- [ ] Telefon dikey/yatay, tablet ve masaüstü web düzenlerini destekle.
- [ ] Koyu/açık görünüm ve HayalOS görsel kimliğini uygula; TV launcher temalarını değiştirme.
- [ ] Dokunma geri bildirimi, bağlantı yükleniyor, komut gönderildi, onay bekliyor ve hata durumlarını anlaşılır göster.
- [x] Telefon kumandası için isteğe bağlı titreşim geri bildirimi ekle; tarayıcı/cihaz desteklemiyorsa sessizce normal çalış.
- [x] Telefon tarayıcısı arka plana geçtiğinde ekran/içerik/Player durum sorgularını durdur; geri dönünce yalnızca açık sekmenin gerekli verisini yenile.
- [x] QR eşleştirme durum sorgularını da arka planda durdur; sayfa görünür olduğunda tek bir eşleştirme kontrolüyle devam et.
- [x] İçerik ve Player durum yenilemelerinde eşzamanlı istekleri engelle; eski isteklerin birikmesini önle.
- [x] Alt gezinme sekmelerine tab/tabpanel rolleri ve seçili durum ARIA bildirimi ekle.
- [x] Telefon kontrol merkezi sekmelerinde ok tuşları, Home/End ile klavye gezinmesi ve roving tabindex desteği ekle.
- [ ] Web sayfası bağlantı kesilince yeniden bağlanma ve QR ile tekrar eşleştirme yolunu açıkça göster.
- [ ] Erişilebilir etiketler, klavye ile web gezinme ve ekran okuyucu desteğini doğrula.

### Test ve kabul kriterleri
- [ ] Android telefon + Android TV, iPhone + Android TV, tablet + Android TV ve masaüstü tarayıcı + Android TV eşleştirme testleri yap.
- [ ] Aynı anda iki telefon bağlanması, birinin yetkisinin kaldırılması ve ana kumanda seçimi testlerini yap.
- [ ] Telefonla her D-pad tuşu, OK, Geri, Ana Sayfa, Menü, uzun basma ve metin girişi testlerini yap.
- [ ] Ekran önizlemesi açık/kapalı, düşük ağ, Wi-Fi değişimi, TV uyku/uyanma ve tarayıcı arka plan testlerini yap.
- [ ] Telefonla Player kontrolünde ana Player'ın kanalının, ses odağının ve oynatma durumunun izinsiz değişmediğini doğrula.
- [ ] Telefonda film/dizi/kanal/bölüm seçimi ve TV'de onaylı oynatma uçtan uca testlerini yap.
- [ ] Yetkisiz cihaz, süresi geçmiş QR, tekrar kullanılan kod, sahte Origin, komut spam ve ağ dışı erişim testlerini yap.
- [ ] Kontrol servisi kapandığında launcher ve HayTv Player normal çalışmaya devam etsin.
- [ ] Bu bölümdeki hiçbir özellik dosya gönderimini zorunlu kılmasın; dosya aktarımı ayrı ve isteğe bağlı özellik olarak kalsın.

## Son durum kaydı

| Alan | Kod durumu | Actions | Gerçek cihaz |
|---|---|---|---|
| Derleme/APK | 0b922f1 için Debug + imzalı Release başarılı; sonraki UI değişiklikleri derleme bekliyor | Son run bekliyor | Bekliyor |
| HayCast | Kısmi uygulama mevcut; güvenli aktarım altyapısı kontrol listesine eklendi | Bekliyor | Bekliyor |
| HayTv Player | Mevcut davranış korunacak; yalnızca izole teslim arayüzü | Bekliyor | Bekliyor |
| Blank Studio | Geliştirmeler mevcut | Bekliyor | Bekliyor |
| Tema/ana ekran | Geliştirmeler mevcut | Bekliyor | Bekliyor |
| Hızlı ayarlar | Kısmi uygulama mevcut | Bekliyor | Bekliyor |
| Tüm Uygulamalar/kumanda | İncelenecek | Bekliyor | Bekliyor |
| İzinler/ilk kurulum | İncelenecek | Bekliyor | Bekliyor |
| HayStore/Oyun pasif ekranları | Kod mevcut, doğrulanacak | Bekliyor | Bekliyor |


### HayCast dosya aktarımı — kod altyapısı (16.12.2026)

- [x] Uygulama özel önbelleğinde geçici `.part` dosyalarıyla parça parça aktarım deposu oluştur.
- [x] Varsayılan tek dosya sınırını 512 MB, parça sınırını 1 MB olarak uygula; aktarım konumu ve toplam boyutu her parçada doğrula.
- [x] Güvenli dosya adı temizliği, medya uzantısı/MIME kontrolü ve rastgele aktarım kimliği uygula.
- [x] Aktarım metadata bilgisini uygulama özel alanda saklayarak süreç yeniden başladığında kaldığı bayttan devam etmeyi destekle.
- [x] Tamamlanmayan dosyanın yayınlanan medya klasörüne taşınmasını engelle; iptal edilen aktarımın geçici dosyalarını temizle.
- [x] Tamamlanan dosyayı yalnızca uygulama özel `received` klasörüne atomik yeniden adlandırmayla taşı; dosyayı çalıştırma/kurma.
- [x] Devam, yanlış offset, eksik tamamlama, yol geçişi ve desteklenmeyen paket türü için enstrümantasyon testleri ekle.
- [ ] Bu depoyu QR web arayüzündeki yetkili dosya aktarım API'sine bağla; içerik uzunluğu, parça boyutu ve medya iznini her istekte sunucu tarafında doğrula.
- [ ] Telefon tarafında çoklu dosya kuyruğu, ilerleme, duraklat/devam, iptal ve hata/yeniden deneme kontrollerini ekle.
- [ ] TV tarafında gelen dosyaları listele, güvenli önizleme/silme ve kullanıcı onayıyla Player'a gönderme akışını bağla.
- [ ] Büyük dosya, kesilen Wi-Fi, uygulama yeniden başlatma, depolama dolması ve bozuk parça testlerini gerçek cihazlarda tamamla.

> Not: İlk yedi madde kod deposu ve test olarak eklendi; henüz HTTP aktarım uç noktasına veya telefon arayüzüne bağlanmadı. Bu nedenle uçtan uca dosya aktarımı tamamlandı sayılmaz.


### HayCast telefon → TV dosya aktarımı — entegrasyon (16.12.2026)

- [x] Telefon eşleştirmesinde verilen `media` iznini tüm dosya aktarım uç noktalarında sunucu tarafında zorunlu tut.
- [x] QR oturum token'ı, eşleştirilmiş tarayıcı oturumu, Host/Origin doğrulaması ve istek boyutu sınırını koru.
- [x] Telefon web arayüzüne çoklu dosya seçimi, sırayla aktarım kuyruğu, yüzde ilerleme, duraklatma, aynı dosyayı yeniden seçerek devam etme ve iptal kontrolü ekle.
- [x] Dosyaları 512 KB parçalar halinde Base64 JSON üzerinden gönder; tek istek gövdesini 800 KB ile sınırla.
- [x] Aynı anda en fazla 3 aktarım ve özel önbellekte toplam 1 GB depolama sınırı uygula.
- [x] Dosya başlatma, parça ekleme, tamamla, iptal ve aktarım durumu API uç noktalarını ekle.
- [x] Aynı ad ve boyuttaki yarım dosya yeniden seçildiğinde sunucudaki doğrulanmış offset'ten devam et.
- [x] Aktarılan dosyaları yalnızca uygulama özel önbelleğindeki `received` klasöründe tut; Player'ı otomatik başlatma veya mevcut oynatmayı değiştirme.
- [x] TV'de tamamlanan dosya adlarını ve boyutlarını telefon bağlantı panelinde listele.
- [x] Tamamlanan dosyaları HayTv Player'ın Kütüphanem çekmecesinde listele; yalnızca kullanıcı dosyayı seçince oynatmayı başlat.
- [x] Kütüphanede dosya türüne göre Tümü/Video/Ses/Görsel filtreleri ve dosya sayısını göster.
- [x] Uygulama özel depolama kullanımını 1 GB sınırına göre görsel çubukla göster.
- [x] Gelen görseller için Player içinde önizleme penceresi ekle; önizleme ana oynatmayı değiştirmesin.
- [x] Gelen dosyaları silmeden önce onay iste; silme işlemi için güvenli ad eşleştirmesi ve test ekle.
- [ ] İptal, Wi-Fi kesintisi, tarayıcı yenileme ve yeniden eşleştirme senaryolarını gerçek telefon/TV cihazlarında test et.
- [ ] Görsel önizleme, ses dosyası oynatma ve video oynatma davranışını farklı Android TV cihazlarında doğrula.
- [ ] Depolama doluluğu, çoklu büyük dosya ve uzun süreli aktarım yük testlerini tamamla.

 > Not: Telefon aktarım uç noktaları ve kuyruk eklendi. Duraklatma, mevcut parçanın bitmesini bekleyerek güvenli durma ve aynı dosya yeniden seçildiğinde sunucudaki doğrulanmış offset'ten devam etme kodu eklendi. Ağ hatasında sunucudaki yarım aktarım iptal edilmeden korunur; kullanıcı yeniden seçerek devam edebilir. Depolama rezervasyonu yeni aktarımda ve süreç yeniden başlatıldığında tekrar denetlenir. Metadata geri yüklemesinde henüz incelenmemiş yarım dosyaların kota hesabını bozması düzeltildi; yalnızca tamamlanan medya ve kabul edilmiş aktarım rezervasyonları sayılır. `3de418e` için bir Actions APK derlemesi başarılı oldu; yeni kota düzeltmesi ayrı commit'te ve yeniden derleme/test bekliyor. Gerçek cihaz testi olmadan uçtan uca aktarım tamamlandı sayılmaz.
