# HayCast Kumanda — Seçilen Özellikler ve Uygulama Planı

Bu belge HayCast'in telefon/tablet PWA kumandası ve Android içindeki aynı kumanda varlığı için ürün kararlarını kaydeder. Hedef; Android TV, Google TV ve uyumlu TV Box cihazlarında güvenli, hızlı, erişilebilir ve ağ koşullarına dayanıklı bir kumanda deneyimidir.

## Tasarım ilkeleri

- TV kumandası kadar kolay; gelişmiş özellikler gerektiğinde açılan panellerde.
- Önce mevcut Android/HayCast komut ve izin sözleşmeleri; desteklenmeyen API/komut uydurulmaz.
- Telefon portre, telefon yatay, tablet ve masaüstü ekranlarında duyarlı düzen.
- TV'de kullanıcı onayı ve kapsam bazlı izinler; eşleştirme kodu/token yalnızca HTTPS veya güvenilir yerel ağda.
- Çevrimdışı görünüm korunur; TV'ye giden komutlarda bağlantı yoksa başarı gösterilmez.
- PWA ve Android asset kopyası her değişiklikte aynı içerikte tutulur.

## Ürün kararları — dahil edilecek en iyi özellikler

### 1. Temel kumanda
- Büyük, TV'den okunaklı D-pad ve belirgin OK.
- Ayrı ses ve kanal rocker'ları; kısa basma ve basılı tutma tekrarı.
- Geri, ana sayfa, menü, son uygulamalar, güç menüsü ve sayfa ileri/geri.
- Medya kontrolleri: oynat/duraklat, durdur, önceki/sonraki, ±10 saniye, altyazı, ses izi, oran, hız ve uyku zamanlayıcısı.
- Sayısal tuş takımı ve renkli yayın tuşları.
- Ekran boyutuna göre taşmayan, erişilebilir odak çerçeveleri.

### 2. Dokunmatik kontrol
- Touchpad: dokunma, çift dokunma, uzun basma, kaydırma ve çoklu dokunma bağlam hareketi.
- Yön/rocker tuşlarında basılı tutma tekrarı; bırakıldığında tekrarın kesin durması.
- İsteğe bağlı titreşim geri bildirimi; tarayıcı desteklemiyorsa sessizce devre dışı.
- Ekran kilidi ve yanlışlıkla dokunmayı önleyen güvenli kontrol durumu.

### 3. Fiziksel klavye ve gamepad
- Harici klavyede ok tuşları, Enter, Escape/Backspace, Home, Menu, PageUp/PageDown ve medya/ses tuşları.
- Yazı alanındayken klavye kısayollarını engelleme; metin girişini bozmama.
- Gamepad D-pad, ana düğmeler ve analog çubuklar; deadzone ve kontrollü basılı tutma tekrarı.
- Gamepad bağlantı durumu ve düğme bırakma algısı.

### 4. Cihaz ve bağlantı
- QR/PIN ile eşleştirme, kullanıcı onayı ve ayrı izin kapsamları.
- Wi-Fi yerel bağlantı ve HTTPS röle; BLE keşfi yalnızca desteklenen cihaz/tarayıcıda.
- Bağlantı durumu, izin durumu, hata nedeni ve yeniden bağlanma.
- Birden fazla TV için adlandırılmış cihaz profilleri ve favori cihaz seçimi (TV tarafında çoklu oturum/cihaz API'si doğrulandıktan sonra).
- Oturumları TV tarafında iptal etme ve unutulan cihazları kaldırma (backend endpoint'i doğrulandıktan sonra).

### 5. Uygulamalar ve içerik
- TV'de gerçekten kurulu uygulamaları listeleme, arama ve başlatma.
- Favori uygulama kısayolları; bulunmayan uygulama için boş/yanıltıcı kart gösterilmez.
- Kanal, radyo, film, dizi ve bölüm içerik kataloğu; arama ve tür filtresi.
- İçerik gönderiminde gerçek HTTP yanıtını kontrol etme ve TV'nin yanıtını kullanıcıya gösterme.
- Uygulama yöneticisinde yüklü uygulamaları açma ve Android'in Son Uygulamalar ekranına geçme; üçüncü taraf uygulamaları zorla durdurma Android tarafından normal uygulamalara kapalıdır, kapatma işlemi TV'nin kendi görev kartından kullanıcı tarafından yapılır.
- Paylaşılabilir medya URL'sini HayTv Player'a gönderme; DRM veya özel uygulama içi akışların çözüleceği iddia edilmez.

### 6. Ekran, dosya ve medya araçları
- WebRTC canlı ekran aktarımı, otomatik kalite ve ölçülebilir bağlantı istatistikleri.
- Tek kare ekran görüntüsü, TV tarafında izinli ekran kaydı ve dosya indirme.
- Telefon-TV çift yönlü dosya aktarımı, ilerleme, iptal, devam ettirme, tamamlanan dosyaları indirme ve TV aktarım deposundan güvenli kimlikle silme.
- TV'ye medya URL'si gönderme; telefon ekranını yansıtma ile medya cast'i birbirinden açıkça ayırma.

### 7. Tanılama ve kişiselleştirme
- Bağlantı gecikmesi, çözünürlük/FPS/bitrate/paket kaybı gibi yalnızca ölçülebilen değerler.
- Koyu/altın temalar, kontrastlı odak görünümü ve dokunma hedefi boyutu.
- PWA güncelleme bildirimi; kullanıcı onayıyla yeni service worker'ı etkinleştirme.
- Hata mesajları ve izin eksikleri için yönlendirici açıklamalar.

## Bu turda uygulananlar

- Harici klavye için yön, OK, geri, ana sayfa, menü, sayfa ve medya/ses kısayolları.
- Metin alanı, seçim kutusu ve düzenlenebilir alanlarda TV kısayollarını devre dışı bırakma.
- Gamepad D-pad düğmeleri yanında analog çubuk desteği, deadzone ve basılı tutma tekrarını denetleme.
- Gamepad'de tanınmayan düğmelerin boş komut göndermesini engelleme.
- İçerik oynatma API yanıtını JSON olarak okuma ve başarısız HTTP durumlarını doğru hata olarak gösterme.
- Player kapatıldığında son içerik kataloğunu silmeme; URL/kimlik bilgisi içermeyen katalog özetini özel uygulama depolamasında saklayıp yeniden başlatmada geri yükleme.
- Telefon Player kapalıyken içerik gönderirse TV tarafında bekleyen içerik isteğini saklama, HayTv Player'ı açma ve katalog yüklenince doğru öğeyi seçme.
- `mute` komutunu Player izin kapsamına alma; yalnızca Player izni verilmiş eşleşmiş cihazların da sessiz komutunu kullanabilmesi.
- Cloudflare röle arayüzü ve service worker'ını PWA ana kaynağıyla aynı sürüme getirme; klavye, gamepad analog ve basılı tutma davranışlarını bağlantı türleri arasında eşitleme.
- PWA ve Android asset HTML dosyalarını eşzamanlı güncelleme.

- Telefon tarafındaki ekran videosu artık tek bir sabit görüntüyü tekrar etmez: HTTPS/WebRTC varsa canlı video karesini, yerel ağda ise `/screen` üzerinden yaklaşık 1,6 saniyede yenilenen gerçek TV karelerini kaydeder. Kayıt WebM olarak telefona indirilir; TV tarafındaki MediaProjection MP4 kaydı ayrı kalır.

## Lisans ve üçüncü taraf kod politikası

Önceki araştırmada referans alınan projeler:
- Webmote — MIT: https://github.com/maxhayim/webmote
- TVWebRemote — MIT: https://github.com/mrdvbbr/TVWebRemote
- Legvan TV Remote — MIT: https://github.com/Legvan/tv-remote
- DroidTV Remote — MIT: https://github.com/vm75/droidtv-remote
- 6can Television Controller — MIT: https://github.com/6can/television-controller
- Souravkl11 Android TV Remote — Apache-2.0: https://github.com/souravkl11/android-tv-remote
- BT Remote — GPL-3.0-or-later: https://gitlab.com/atharok/bt-remote
- MikaTech Android TV Remote — AGPL-3.0: https://github.com/MikaTech-dev/android-tv-remote

MIT/Apache-2.0 projelerinden kod alınması halinde ilgili telif ve lisans metinleri, NOTICE koşulları ve bağımlılık lisansları korunmalıdır. GPL/AGPL kodu, HayCast'in dağıtım/lisans modeline etkisi değerlendirilmeden birleştirilmemelidir. Lisansı bulunmayan veya belirsiz depolardan kod alınmamalıdır. Bu turdaki uygulamalar üçüncü taraf kaynak kodu kopyalanarak yapılmadı; HayCast'in mevcut API'sine göre bağımsız uygulandı.

## Mevcut cihaz yönetimi

- Android TV tarafındaki `PhoneEditCenterPage`, bekleyen eşleştirme isteklerini onaylama/reddetme, eşleştirilmiş telefon/tabletleri listeleme, cihaz başına izin kapsamlarını değiştirme ve tek cihazın erişimini iptal etme akışlarını zaten içerir. Bu nedenle cihaz yönetimi arayüzü eksik değildir; sonraki doğrulama adımı bu akışın yerel ağ ve HTTPS rölesinde gerçek cihazlarla sınanmasıdır.

## Henüz doğrulanması gerekenler

- TV tarafında her komutun Android sürümü/üreticiye göre gerçek cihaz davranışı.
- Çoklu TV oturumları, oturum iptali ve cihaz adlandırma için backend desteği.
- BLE taraması ve eşleştirme için cihaz/tarayıcı uyumluluğu.
- Yerel ağda ekran görüntüsü yenileme aralığı ve HTTPS rölesinde WebRTC canlı aktarım performansı gerçek cihazlarda ölçülmelidir.
- Ekran kaydı, ses yakalama, DRM pencereleri ve WebRTC'nin gerçek cihaz performansı.
- TV ve telefon üzerinde fiziksel test; GitHub Actions derlemesi cihaz testi yerine geçmez.
