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
- [ ] 15 yeni Signature varyantını ana tema ile TV/telefon ekran görüntüsü ve kontrast açısından karşılaştır; Light ve dört takım rengini ayrıca doğrula.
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

## 4. HayLife — yaşam merkezi

- [ ] 14 mevcut bileşenin TV/telefon erişimini, modül ayarlarını, odak, veri yükleme ve geri dönüşü doğrula.
- [ ] Tek onaylı mat lacivert görünüm ile renk ve kontrast uyumluluğunu doğrula; mevcut ana ekran düzeni ve kullanıcı tercihleri korunur.

## 5. HayCast — bağlantı ve dosya merkezi

- [ ] Android dosya seçicisi ve desteklenen USB sağlayıcıları; video/sesin HayPlayer'a aktarımı, belge açma, izin reddi ve dosya kaldırılması senaryoları.
- [ ] Kumanda, bağlantı, ekran paylaşımı ve aktarımın fiziksel cihaz testleri; onaylı İmparator tasarımının uygulanması.
- [ ] v62 HayCast PWA kurulum istemi ve çevrimdışı önbellek davranışının gerçek HTTPS telefon/tarayıcı üzerinde doğrulanması.
- [ ] HayStore ve yerleşik Oyun Merkezi artık kapsam dışı; yeni geliştirme yapılmaz.

## 6. Ayarlar — eksik/çalışmayan kontroller

- [ ] Ayar ekranlarını bölüm bölüm denetle; aynı ayarın birden fazla yerde görünmesini önle.
- [ ] Her ayarın gerçekten ilgili davranışı değiştirdiğini ve uygulama yeniden açıldığında korunduğunu test et.
- [ ] İlk açılış izinleri ve bildirim izinlerinin açıklama/izin akışını doğrula.
- [ ] Mi Box, Mi Stick, Google TV, Fire TV ve telefonda İzinler ve Sistem Erişimleri merkezi alternatif ayar yönlendirmelerini, 10 kategori filtresini, varsayılan launcher davranışını ve ayarlanabilir kumanda basış/tekrar süreleri ile profil JSON içe/dışa aktarımını gerçek cihazlarda doğrula.
- [ ] Açık Uygulamalar ekranında kullanım süresi, korumalı sistem uygulaması uyarısı, çoklu seçim ve Performans Laboratuvarı (`Hafif`/`Dengeli`/`Yüksek kalite`) ile Coil önbellek/ses/HDR/ağ/odak/güvenli mod/anonim rapor panellerini gerçek cihazda doğrula.
- [ ] Doğrudan Google Drive API v3 yedekleme (`drive.appdata`/`drive.file`) ve Google Cast SDK/Receiver için harici konsol yapılandırmalarını tamamla (`docs/MASTER_AUDIT_AND_CLOUD_SETUP.md`).
- [ ] `AdhanPlaybackService` + HayPlayer + HayBook TTS arasında `HayalAudioFocusCoordinator` geçişlerini, önizleme profil kapatmasını (`SilentLiveCardPreview`), `LocalDisplayScale` TV overscan boşluklarını ve çökme sonrası Güvenli Başlangıç kurtarma / 30 sn temiz açılış sıfırlamasını gerçek cihazda test et.
- [ ] Geliştirici odak HUD katmanında fiziksel ve HayCast yön/ses/kanal tuşlarının düşürülmeden çalıştığını, ayrık komut dedup sayacını, `HayalComponents` SHA-256/API/kurulum geçmişi ve `HayalBackgroundTasks` bayat kilit kurtarmasını cihaz üzerinde doğrula.
- [ ] Bildirim merkezinde okundu/okunmadı rozeti, uygulama filtresi ve uygulama bazlı sessize alma davranışını gerçek bildirim dinleyici bağlantısıyla test et.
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
- [ ] Android 13 / Xiaomi 22101316I üzerinde açılış, gezinme, HayPlayer, HayLife ve HayCast testlerini yap.
- [ ] Android TV/Google TV/TV Box, tablet ve telefon için regresyon testleri uygula.
- [ ] Çökme, ANR, bellek tüketimi, ilk açılış ve içerik yükleme performansını ölç; sorunları düzelt.
- [ ] Ağ yok, API hatası, bozuk liste, izin reddi ve depolama dolu senaryolarını test et.
- [ ] Erişilebilir odak, metin boyutu, kontrast ve uzaktan kullanım sorunlarını gider.

## Öncelik

1. HayLife ve HayCast: yeni merkezlerin cihaz ve kumanda doğrulaması.
2. HayTv Player: oynatma, EPG, kumanda/dokunmatik ve gerçek kaynak testleri.
3. HayCast: yerel medya ve dosya erişimi.
4. Ana ekran: poster ve uygulama kataloglarının doğruluğu, dock/odak regresyonu.
5. Ayarlar: eksik ve çalışmayan kontroller.
6. Güncelleme ve yayın: gerçek cihazda son kurulum doğrulaması.
7. Genel kalite: Android sürümleri ve farklı ekranlarda regresyon.

## Görev kapatma kaydı

Her kapatılan iş için `PROJECT_STATUS.md` içine yalnızca kısa kanıt kaydı ekle: değişiklik, commit SHA, Actions run sonucu, APK/ZIP ve gerçek cihaz testi. Tamamlanan madde bu açık işler listesinden kaldırılır.

- [ ] İsteğe bağlı imzalı ses tanıma paketinin gerçek cihazda kurulum, iptal, kaldırma, yeniden kurulum ve ana APK güncellemesiyle uyumluluğunu doğrula; temel APK'da Vosk/Libretro/OpenVPN yerel kütüphanelerinin kalmadığını ölç.
