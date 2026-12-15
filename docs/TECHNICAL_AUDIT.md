# HayalOS Launcher — Teknik Denetim Raporu

**Denetim tarihi:** 15.12.2026  
**Dal:** `main`  
**Denetim türü:** İlk statik kod ve yapılandırma incelemesi  
**Kapsam:** 132 izlenen dosyanın ağaç envanteri; ana Kotlin modülleri, AndroidManifest, Gradle yapılandırması, Actions iş akışı ve mevcut Android testleri.

> Bu rapor cihazda çalıştırma testi değildir. Kodda doğrudan görülen uyumsuzluklar ile cihazda doğrulanması gereken şüpheler ayrı tutulur. Bir madde, ilgili derleme ve cihaz testi yapılmadan kapatılmaz.

## Genel durum

- Ana modüller mevcut: ana ekran, temalar, oyun merkezi, HayTv Player, HayStore, güncelleme, ayarlar, DNS/VPN, retro oyun arşivi.
- Mevcut otomatik Android test kapsamı çok dar: yalnızca bir enstrümantasyon test dosyası bulundu; testler ayar kalıcılığı, widget düzeni, uygulama sıralaması ve arayüz yoğunluğu üzerine.
- HayTv Player, ana ekran ve HayStore büyük tekil Kotlin dosyalarında yoğunlaşmış. Bu yapı bakım ve regresyon riskini artırıyor.
- TV/Box, telefon ve tablet üzerinde gerçek kullanım testi bu denetimde yapılmadı.

## Bölüm bölüm bulgular

### 1. Ana ekran

**Kodda doğrulanan uyumsuzluk**
- Öne çıkan film/dizi afişinin otomatik değişim süresi 6 saniye. İstenen 2–3 dakikalık banner geçişiyle uyuşmuyor. Ayrı poster rafının otomatik kaydırma gecikmesi 150 saniye; iki farklı otomatik geçiş davranışı var.
- Öne çıkan öğe sayısı 15 ile sınırlandırılmış; ancak 15 öğenin doğru içerik/poster eşleşmesi ve sıralı döngüsü cihazda doğrulanmadı.

**Açık testler**
- Film, dizi ve canlı kanal veri kümelerinin gerçek kaynaklarda birbirine karışmadığı.
- TV uygulamalarından alınan medya oturumu/öneri verisinin her uygulamada doğru okunması.
- D-pad odak sırası, poster yüklenemediğinde görünüm ve farklı ekran oranları.

### 2. Temalar

**Kodda doğrulanan uyumsuzluk**
- `glass-label` (Cam Etiket) teması, ana `midnight` temasıyla aynı ana vurgu renklerini kullanıyor. Kod ayrıca bu iki temayı aynı temel görsel tema olarak ele alıyor. Cam Etiket için istenen daha canlı/fantastik dock renkleri henüz uygulanmış görünmüyor.

**Açık testler**
- Tema seçiminin yeniden başlatma sonrası korunması.
- Her temada dock, poster, kategori şeridi, kart ve odak kontrastının TV/telefon ekranlarında kontrolü.
- Tema kimliği/sırası değişikliklerinin eski kullanıcı tercihlerine etkisi.

### 3. Oyun Merkezi

**Kodda doğrulanan eksikler**
- Telefon kumandası komutlarını dinleyen oyun ekranı sayısı üç: 2048, Pong ve Snake. Satranç, Dama, Tavla, XOX, Dört Sırada ve Hafıza ekranlarında aynı telefon komut akışına abone olan kod bulunmadı. Bu nedenle tüm oyunlar için telefon kumandası desteği tamamlanmış değil.
- Oyun kataloğunda şu an 10 kart var; yeni oyun türleri ve gerçek oynanış kapsamı mevcut kartlardan ibaret.
- Dama ekranında bağlı olmayan bir FocusRequester açılışta odak istemek için kullanılıyordu. Bu çağrı kaldırıldı; ilgili değişiklik commit edildi. Gerçek cihaz testi hâlâ gerekli.

**Açık testler**
- Her oyunda açılış, hamle, oyun bitişi, yeniden başlatma ve geri dönüş.
- D-pad yön geçişleri ve focus kaybı; gamepad, fare ve dokunmatik.
- Telefonun her oyunda gerçekten oyun kumandası olarak çalışması.
- Retro çekirdek indirme, ROM içe aktarma, kayıt dosyaları ve kaldığı yerden devam.
- Retro katalogdaki dosya uzantılarının doğru çekirdeğe eşlenmesi; `.bin` gibi birden fazla sistemde kullanılan uzantılar özel dikkat gerektiriyor.

### 4. HayTv Player / IPTV

**Açık doğrulama alanları**
- Oynatıcı kodu büyük ve çok kapsamlı; kaynak/EPG yükleme, TV/Film/Dizi/Radyo, PiP, alt kontroller ve çekmeceler mevcut.
- Kod incelemesi tek başına gerçek yayın kaynaklarında EPG eşleşmesi, kanal geçişi, ses/altyazı/kalite, arka plan oynatma durdurma veya ağ kopması davranışını kanıtlamıyor.
- D-pad ve dokunmatik hareketlerin çakışmaması; yatay/dikey ekranlarda alt kontrol satırı ve çekmecelerin taşmaması cihazda test edilmeli.

### 5. HayStore

**Kodda doğrulanan eksik**
- Uygulama yorum/puan verisi `SharedPreferences` içinde yerel saklanıyor. Bu yapı farklı kullanıcılar/cihazlar arasında ortak GitHub veya sunucu yorumları sağlamıyor; yorumlar şu an yerel değerlendirme niteliğinde.

**Açık testler**
- Katalog kaynağı, sayfalama, arama, ayrıntı ve ekran görüntülerinin gerçek verilerle doğrulanması.
- İndirme iptali/yeniden deneme, bozuk APK, yanlış sertifika ve SHA-256 senaryoları.
- Android 13 kurulum oturumu ve mevcut uygulamanın güncellenmesi.
- Mağaza sunucusu olmadan uygulamanın hangi katalogları gösterebildiği ve hata mesajlarının açıklığı.

### 6. Ayarlar, DNS ve VPN

**Kodda doğrulanan tutarsızlıklar**
- DNS seçimi iki farklı tercih anahtarıyla tutuluyor: Ayarlar ekranı `dns_provider/dns_hostname`, Ağ ve Gizlilik ekranı `selected_dns` kullanıyor. İki ekranın seçili sağlayıcı durumu birbirinden kopabilir.
- DNS sağlayıcı kataloğu `main` yerine `fix/haytv-duplicate-controls` dalındaki sabit bir GitHub URL'sinden yükleniyor. Bu dal/JSON erişilemezse uygulama sessizce varsayılan dört sağlayıcıya düşüyor.
- DNS uygulama düğmesi çoğu normal kurulumda sistem ayarlarına yönlendiriyor; uygulama içinden sessizce DNS değiştirmiyor. Bunun nedeni `WRITE_SECURE_SETTINGS` izninin normal uygulama izni olmaması. Ekrandaki açıklama bunu belirtiyor, ancak kullanıcı akışı ve durum göstergesi iyileştirilmeli.
- VPN Gate ile çalışan ayrı `HayalVpnActivity` kodu ve manifest kaydı var; mevcut ana sayfa yönlendirmesinde bu etkinliğe giden bir rota görünmüyor. Ağ ve Gizlilik sayfası Android'in VPN ayarlarını açıyor. İç VPN ekranının erişilebilirliği ayrıca doğrulanmalı.

**Açık testler**
- Her ayarın gerçek davranışı değiştirmesi ve yeniden açılışta korunması.
- İzin reddi, özel DNS ekranı bulunmayan üretici arayüzleri, VPN onayı/iptali ve bağlantı kopması.
- Ücretsiz VPN sunucularının güvenilirlik/mahremiyet uyarılarının kullanıcıya açık sunulması.

### 7. Güncelleme ve yayın

**Kod/iş akışı riskleri**
- Android iş akışı tüm dallardaki push'larda çalışıyor ve tek global concurrency grubu kullanıyor. Bir dalın derlemesi başka dalın derlemesini iptal edebilir; ayrıca her dalın yayın/son APK alias'larını etkileme davranışı dikkatle denetlenmeli.
- Güncelleme yöneticisinde GitHub 404 ve değişmez sürüm etiketi için korumalar mevcut; bunların gerçek release ve Android kurulum senaryolarında tekrar test edilmesi gerekiyor.

**Açık testler**
- En yeni sürümün doğru kanaldan seçilmesi, HTTP 404, eksik artifact, indirme devam ettirme, imza eşleşmesi ve APK kurulum.
- Her yayın için imzalı APK ve ZIP artifact'lerinin gerçekten oluşması.

### 8. Güvenlik ve uyumluluk

- Manifest'te `usesCleartextTraffic=true` tüm uygulama için açık. HTTP IPTV kaynakları için gerekebilir; mümkünse güvenli ağ yapılandırmasıyla yalnızca gerekli kaynaklarla sınırlandırılmalı.
- Uygulama `minSdk 26` ile Android 8+ hedefliyor; `targetSdk 34`. Android 13 izinleri ve Android 8–14 uyumluluğu cihaz matrisiyle test edilmeli.
- Manifest'te hassas izinler bulunuyor; her iznin gerçekten kullanılan işlevle ilişkisi ve kullanıcıya açıklaması gözden geçirilmeli.

## Öncelikli düzeltme sırası

1. Dama açılış çökmesi düzeltmesinin Actions ve gerçek cihazda doğrulanması.
2. Oyun Merkezi telefon kumandası kapsamı ve her oyunun D-pad/gamepad testleri.
3. Cam Etiket tema renklerinin tasarım hedefine getirilmesi.
4. Ana ekran banner geçiş süresinin 2–3 dakikaya uyarlanması.
5. DNS tercih anahtarlarının tekleştirilmesi ve sağlayıcı kataloğunun güvenilir kaynağa alınması.
6. HayStore yorumlarının yerel mi ortak mı olacağının netleştirilip gerçek veri akışının tamamlanması.
7. HayTv Player gerçek kaynak/EPG ve cihaz regresyonu.
8. Güncelleme, imza, VPN ve güvenlik testleri.

## Dama düzeltme kanıtı

- Commit: `7d45699636979745988fa3de2a7e82ecb9b46fc0`
- Değişiklik: Dama açılışında bağlı olmayan FocusRequester üzerinden yapılan odak isteği kaldırıldı.
- Actions run #3643: [49499405170](https://github.com/yataypak/HayalOSLauncher/actions/runs/49499405170)
- İlk debug APK artifact'i üretildi. Tam iş akışı/release sonucu ve gerçek cihaz testi henüz kesinleşmedi.
