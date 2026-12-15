# HayalOS Launcher — Açık Eksikler ve İyileştirme Listesi

> Bu belge yalnızca henüz tamamlanmamış, cihazda doğrulanmamış veya daha iyi hale getirilmesi gereken işleri içerir. Tamamlanmış işler görev listesine eklenmez.
> Repo: `yataypak/HayalOSLauncher` · Çalışma dalı: `main`
> Sohbetler arası devam kaydı: [PROJECT_STATUS.md](../PROJECT_STATUS.md)

## Çalışma kuralları

- Önce mevcut kodu ve en son commit'i incele; zaten çalışan özelliği yeniden yapma.
- Kullanıcının onayladığı ana ekran ve tema görünümünü koru.
- Her maddeyi ancak kod, başarılı ilgili Actions derlemesi ve mümkünse gerçek cihaz testiyle doğrulandıktan sonra kapat.
- Derleme ve gerçek cihaz testini ayrı kaydet.
- TV kumandası/D-pad, gamepad, fare ve dokunmatik desteğini ilgili tüm ekranlarda denetle.
- Açık kaynak entegrasyonlarında lisans ve atıf şartlarına uy; lisanssız ROM/oyun varlıklarını gömme.
- Büyük değişiklikleri önce ayrı dalda dene; doğrulamadan `main` dalına alma.

## 1. Ana ekran — kalan denetim ve iyileştirmeler

- [ ] Poster/afiş eşleştirmelerinin gerçek içerikle doğruluğunu kontrol et; yanlış başlık/poster eşleşmelerini ve boş görselleri azalt.
- [ ] 15 poster/banner rotasyonunun sıralı çalışmasını ve 2–3 dakikalık geçiş davranışını doğrula.
- [ ] Netflix, Prime Video, YouTube, Disney+, Exxen, Stremio, Nuvio, TVMate ve diğer desteklenen uygulamalardan alınan içeriklerin gerçek kaynak/erişim durumunu denetle; desteklenmeyen uygulama için sahte içerik gösterme.
- [ ] Film, dizi ve kanal raflarının veri kaynaklarının birbirine karışmadığını doğrula.
- [ ] Dock ve kısayollarda TV kumandası odak sırası, odak kaybı ve yatay/dikey ekran taşmalarını düzelt.
- [ ] Ana ekranı TV, TV Box, tablet ve telefon boyutlarında görsel olarak test et; yalnızca gerçek sorunları düzelt.

## 2. Tema ve görsel tutarlılık — yalnızca kalan farklar

- [ ] Ana tema ve diğer temalarda dock renk paletinin kart, çerçeve, poster, raf ve kategori yüzeyleriyle tutarlılığını kontrol et; uyumsuz kalan alanları düzelt.
- [ ] Cam Etiket temasının renk canlılığını ve okunabilirliğini son tasarım hedefiyle karşılaştır.
- [ ] Tüm temalarda kumanda odak görünürlüğü, kontrast ve erişilebilirliği denetle.
- [ ] Tema değişiminde renklerin/tercihlerin kaydedilmesini ve yeniden açılışta korunmasını test et.

## 3. HayTv Player / IPTV — kalan işlev ve cihaz testleri

- [ ] TV, Film, Dizi ve Radyo modlarında kanal/içerik/bölüm geçiş davranışlarını gerçek kaynaklarla doğrula.
- [ ] D-pad, OK, geri tuşu ve dokunmatik hareketlerinin çakışmadan çalışmasını tamamla.
- [ ] Kontrollerin otomatik gizlenmesi, oynatıcıdan çıkış ve arka plan sesinin durması sorunlarını doğrula.
- [ ] EPG'nin kaynaklardan düzenli alınmasını, kanal eşleştirmesini ve mevcut/sonraki program bilgisini doğrula.
- [ ] EPG çekmecesi, PiP, alt kontrol satırı, araçlar ve kütüphane çekmecelerinin odak/yerleşim sorunlarını gider.
- [ ] M3U/M8U, Xtream, JSON, URL ve dosya kaynaklarını ekleme, düzenleme, yenileme ve silme akışlarını test et.
- [ ] Ses, altyazı, kalite, hız, sessiz, ileri/geri ve ses seviyesi kontrollerinin gerçek oynatma sırasında çalıştığını doğrula.
- [ ] Yatay/dikey ekranda kanal listesi, kategori ve kontrollerin çakışmasını gider.
- [ ] IPTV ayarlarını tek tek denetle; yalnızca eksik veya çalışmayan ayarları ekle/düzelt. Hedeflenen 100 ayar sayısını göstermelik kontrollerle doldurma.
- [ ] Farklı IPTV kaynakları ve ağ koşullarında TV/Box/telefon testi yap.

## 4. HayStore — kalan doğrulama ve deneyim

- [ ] Gerçek katalog verisi, arama, kategori, filtre ve sayfalama davranışını doğrula.
- [ ] Uygulama detaylarında sürüm, boyut, geliştirici, uyumluluk ve ekran görüntüsü verilerinin doğru kaynaktan geldiğini denetle.
- [ ] İndirme ilerlemesi, iptal, yeniden deneme, geçmiş ve başarısız indirme durumlarını test et.
- [ ] APK imzası ve SHA-256 doğrulamasını doğru/yanlış imzalı örneklerle test et.
- [ ] Doğru imzalı APK'nın Android TV/Box ve telefonda kurulmasını doğrula.
- [ ] Güncelleme bildirimi ve mevcut sürüm üzerine kurulum akışını test et.
- [ ] Kumanda odağı ve dokunmatik kullanımda kalan mağaza sorunlarını düzelt.
- [ ] Mağaza ayarlarını denetle; eksik/çalışmayan ayarları gerçek işlevleriyle tamamla.

## 5. Oyun Merkezi — yeni ekran sonrası kalan geliştirme

- [ ] Yeni oyun kütüphanesindeki her oyunun gerçekten açıldığını, oynanabildiğini ve geri dönüşün doğru çalıştığını doğrula.
- [ ] Her oyunu TV kumandası/D-pad, gamepad, fare ve telefon dokunmatiğiyle kontrol edilebilir hale getir; yalnızca kartta görünmesi yeterli değil.
- [ ] Telefonla katılan oyuncuların kendi kontrol ve oyun görünümünü sağlayan bağlantı/oda sistemini tamamla.
- [ ] Okey'i 2/3/4 kişilik oturma düzeniyle uygula: TV oyuncusu kendi ıstakasını görmeli, telefonla bağlanan oyuncu kendi bakışını görmeli; oyuncular yer seçebilmeli.
- [ ] Okey, Pişti ve Batak için kurallar, sıra, hamle geçerliliği ve puanlamayı doğrula.
- [ ] Hazır açık kaynak Android/Android TV oyun projelerini araştır; lisansı uygun ve görsel kalitesi yüksek olanları kaynak koduyla launcher içine doğrudan entegre et.
- [ ] Retro Oyun Arşivi'nde kullanıcı ROM içe aktarma, desteklenen çekirdekler, kayıt ve kaldığı yerden devam etmeyi doğrula.
- [ ] Oyunların çözünürlük, en-boy oranı, ses, performans ve TV ekranına uyumunu test et.
- [ ] Oyun ayarlarını denetle; eksik olanları gerçek işlevle tamamla, yapay biçimde sayı hedefi doldurma.

## 6. Ayarlar — eksik/çalışmayan kontroller

- [ ] Ayar ekranlarını bölüm bölüm denetle; aynı ayarın birden fazla yerde görünmesini önle.
- [ ] Her ayarın gerçekten ilgili davranışı değiştirdiğini ve uygulama yeniden açıldığında korunduğunu test et.
- [ ] İlk açılış izinleri ve bildirim izinlerinin açıklama/izin akışını doğrula.
- [ ] VPN/DNS seçeneklerini yalnızca güvenilir, ücretsiz ve gerçekten kullanılabilir sağlayıcılarla sun; bağlantı ve geri alma davranışını test et.
- [ ] Kullanılmayan veya artık başka bölüme taşınmış eski ayar kalıntılarını temizle.
- [ ] Kaldırılması kararlaştırılmış Su Asistanı ve Web Browser menülerini geri ekleme.

## 7. Güncelleme ve yayın — kalan doğrulamalar

- [ ] Güncelleme kataloğunun doğru kanal için en yeni sürümü bulduğunu canlı GitHub Releases verisiyle doğrula.
- [ ] HTTP 404, eksik artifact ve bir sürüm geriden görünme senaryolarını tekrar test et.
- [ ] İndirilen APK'nın FileProvider/kurulum oturumuna doğru aktarıldığını Android 13 cihazda doğrula.
- [ ] Kalıcı release imzasıyla mevcut kurulum üzerine güncelleme ve temiz kurulum testi yap.
- [ ] Her yayın için APK ve ZIP artifact'lerinin gerçekten üretildiğini ve erişilebilir olduğunu doğrula.
- [ ] Türkçe sürüm notlarının doğru sürümle eşleştiğini kontrol et.

## 8. Genel kalite ve uyumluluk

- [ ] Android 8+ sürümlerinde derleme/çalışma uyumluluğunu doğrula.
- [ ] Android 13 / Xiaomi 22101316I üzerinde açılış, gezinme, oynatıcı, mağaza ve oyun testlerini yap.
- [ ] Android TV/Google TV/TV Box, tablet ve telefon için regresyon testleri uygula.
- [ ] Çökme, ANR, bellek tüketimi, ilk açılış ve içerik yükleme performansını ölç; sorunları düzelt.
- [ ] Ağ yok, API hatası, bozuk liste, izin reddi ve depolama dolu senaryolarını test et.
- [ ] Erişilebilir odak, metin boyutu, kontrast ve uzaktan kullanım sorunlarını gider.

## Öncelik

1. Oyun Merkezi: mevcut yeni ekranın gerçek oyun/kontrol testleri ve hazır oyun entegrasyonu.
2. HayTv Player: oynatma, EPG, kumanda/dokunmatik ve gerçek kaynak testleri.
3. HayStore: indirme/kurulum/imza doğrulaması.
4. Ana ekran: poster ve uygulama kataloglarının doğruluğu, dock/odak regresyonu.
5. Ayarlar: eksik ve çalışmayan kontroller.
6. Güncelleme ve yayın: gerçek cihazda son kurulum doğrulaması.
7. Genel kalite: Android sürümleri ve farklı ekranlarda regresyon.

## Görev kapatma kaydı

Her kapatılan iş için `PROJECT_STATUS.md` içine yalnızca kısa kanıt kaydı ekle: değişiklik, commit SHA, Actions run sonucu, APK/ZIP ve gerçek cihaz testi. Tamamlanan madde bu açık işler listesinden kaldırılır.
