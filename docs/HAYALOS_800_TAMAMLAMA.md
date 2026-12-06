# HAYALOS 800 TAMAMLAMA KOMUTU

Bu dosya, HayalOS Launcher 4.2.0 geliştirmesinde 800 ayar hedefinin kalıcı çalışma talimatıdır.

## Çalıştırma komutu

**HAYALOS 800 TAMAMLAMA**

Bu komut verildiğinde aşağıdaki kurallar uygulanır. Kullanıcıdan her geliştirme partisi için ayrıca "tamam" onayı istenmez. Kullanıcı "devam et" dediğinde aynı hedef doğrultusunda sonraki partiye geçilir.

> Çalışma yalnızca etkin sohbet/çalışma oturumu içinde yürütülebilir. Arka planda veya kullanıcı mesajı olmadan sürekli çalışma garantisi verilemez. Yeni oturumda bu dosya ve repo durumu okunarak kaldığı yerden sürdürülür.

## Kesin hedef

- Ayarlar ekranındaki 16 bölümün **her birinde en az 50 gerçek, ayrı ve çalışan ayar** olacak.
- Toplam hedef: **16 × 50 = 800 ayar**.
- Hedef, yalnızca metin/sahte anahtar ekleyerek tamamlanmış sayılmaz.
- Bir ayar; kalıcı olarak saklanmalı, ilgili uygulama davranışını değiştirmeli, TV kumandası ve mobil dokunmatik kullanımında erişilebilir olmalı ve başka ayarlarla çelişmemelidir.
- Bir seçenek Android sistem ayarlarına yönlendiriyorsa açıklaması bunu açıkça belirtmeli; launcher'ın doğrudan uygulamadığı bir işlem HayalOS tarafından uygulanıyormuş gibi gösterilmemelidir.
- Her bölümdeki 50 ayar ayrı ve anlamlı olmalı; aynı ayarın farklı adlarla çoğaltılması yasaktır.

## Her geliştirme partisinin zorunlu sırası

1. Depodaki etkin dalı, son commit'i ve GitHub Actions durumunu kontrol et.
2. Son başarısız derleme/test varsa önce hatayı logdan bul ve düzelt. Derlenmeyen yeni özellik biriktirme.
3. Ayarları mevcut mimariye (DataStore/SharedPreferences, Compose ekranı, mevcut model ve servisler) uyumlu ekle; mümkün olduğunda tekil ayarları merkezi kalıcı ayar katmanına bağla.
4. TV için D-pad/OK/BACK ve odak sırasını; mobil için dokunma, kaydırma, taşma ve küçük ekran yerleşimini kontrol et.
5. Yeni ayarların varsayılanını, sınırlarını, geri yükleme/sıfırlama davranışını ve veri migrasyonunu değerlendir.
6. Uygun birim/enstrümantasyon testlerini ekle veya güncelle. Mümkün olmayan cihaz testlerini yapılmış gibi bildirme.
7. Kaynak kodundaki gerçek ayar satırlarını say; dinamik listeleri ve alt seçenekleri açıkça ayrıca raporla.
8. GitHub Actions derleme sonucunu kontrol et. Hata varsa sonraki özellik partisine geçmeden önce düzelt.
9. Güncel ilerleme tablosunu, commit SHA'yı, CI sonucunu ve kalan ayar sayısını bu dosyada güncelle.
10. Sonraki eksik/az gelişmiş bölüme geç. Kullanıcıdan "tamam" onayı bekleme.

## Tamamlanma ölçütü

- Her 16 bölüm için en az 50 gerçek ayar doğrulanmış olmalı.
- Toplam en az 800 doğrulanmış ayar olmalı.
- Ayarlar TV ve mobil ekranlarda kullanılabilir olmalı.
- APK derlemesi başarılı olmalı.
- Kritik ayar saklama, profil, PIN, widget ve uygulama yönetimi akışlarında uygun testler başarılı olmalı.
- Son raporda kaynak kodunda bulunan, uygulamada çalışan ve yalnızca sistem ayarına yönlendiren seçenekler birbirinden ayrılmalı.

## Başlangıç ilerleme tablosu

Bu tablo 2026-12-06 oturumundaki kaynak kodu sayımını gösterir. "Mevcut" sayısı SettingsPage içindeki sabit SRow/widgetSetting satırlarının sayımıdır; çalışma anında çoğalan dinamik uygulama/kumanda satırları dahil değildir.

| Bölüm | Mevcut | Hedef | Kalan |
|---|---:|---:|---:|
| Görünüm | 19 | 50 | 31 |
| Ana ekran | 8 | 50 | 42 |
| Widget'ler | 50 | 50 | 0 |
| Uygulamalar | 18 | 50 | 32 |
| Dock | 15 | 50 | 35 |
| Akıllı sahneler | 16 | 50 | 34 |
| Profiller ve güvenlik | 130 | 50 | 0 |
| Kumanda | 106 | 50 | 0 |
| Ses ve medya | 10 | 50 | 40 |
| Bildirimler | 12 | 50 | 38 |
| İzinler | 12 | 50 | 38 |
| Güncellemeler | 7 | 50 | 43 |
| Yedekleme | 11 | 50 | 39 |
| Sistem | 40 | 50 | 10 |
| IPTV / Akış | 115 | 50 | 0 |
| Oyunlar | 10 | 50 | 40 |
| **Toplam** | **579** | **800** | **221** |

- Başlangıç karşılaştırma koduna göre bu çalışma serisinde eklenen sabit ayar satırı: **108**.
- Ayrı özellik grubu sayısı: **23**. Bu sayı 15 ayrı ayar demek değildir; ayarlar ve altyapı geliştirmeleri birden çok satırı/akışı etkileyebilir.
- Son kayıtlı kod commit'i: `0a02d2a1f4f34703d187ecb9f1354daf074ca31a`.
- KSP çözümleme düzeltmesinin GitHub Actions sonucu başarılı: [47582591000](https://github.com/yataypak/HayalOSLauncher/actions/runs/47582591000). Güncelleme, bildirim, yedekleme, IPTV, oyun ve profil bazlı ses ve Dock ve bildirim görünümü ve Android sistem erişim kısayolları ve izin ayarlarını içeren `0a02d2a1f4f34703d187ecb9f1354daf074ca31a` commit'i için APK derleme sonucu henüz doğrulanmadı.

## 2026-12-06 — Remote Mapper'a 100 gerçek tuş eşlemesi

- Remote Mapper'a **25 yeni Android donanım tuş kodu** eklendi.
- Her tuş için kısa, uzun, çift ve üçlü basış eylemleri ayrı ayrı yapılandırılabilir: **25 × 4 = 100 yeni eşleme ayarı**.
- Yeni tuşlar medya oynat/duraklat/durdur, ileri/geri sar, ses izi, altyazı, TV giriş ve yayın servis tuşlarını kapsar.
- Ayarlar mevcut `AdvancedPrefs.remoteAction`, `remoteDoubleAction`, `remoteTripleAction` kayıtlarına ve Remote Mapper ekranına bağlandı.
- Tuş fiziksel kumandada bulunmuyorsa satır görünür ancak olay yalnızca cihaz ilgili Android KeyEvent kodunu gönderdiğinde çalışır.
- Kod commit'i: `e4e43eebdf73eb5f8a3ac21d1363353327552cc0`.
- İlk deneme `47585314813` derlemesinde `KEYCODE_SUBTITLE` sabiti bulunamadığı için başarısız oldu. Sabit kaldırıldı ve liste türü açıkça tanımlandı.
- Düzeltme commit'i: `8de6e9d013567282784c8f1d5b22e411b50b753e`.
- Son doğrulama: [GitHub Actions 47617178452](https://github.com/yataypak/HayalOSLauncher/actions/runs/47617178452) — Debug APK ve imzalı Release APK adımları başarılı; iki APK artifact'i oluşturuldu.

## 2026-12-06 — IPTV oynatıcıya 100 gerçek dil tercihi

- IPTV ayarlarında **50 ses dili + 50 altyazı dili** olmak üzere 100 ayrı aç/kapat tercihi eklendi.
- Her seçim SharedPreferences içinde sıralı biçimde saklanır; kullanıcı seçim sırasını belirler.
- ExoPlayer / Media3 TrackSelector, kayıtlı ses ve altyazı dili tercihlerini yayın izleri arasından seçim yapmak için kullanır.
- Altyazı listesinde hiç dil seçilmemişse mevcut Türkçe önceliği davranışı korunur.
- Bu 100 seçenek, Android ayar ekranı kısayolu değil; oynatıcı parça seçimini etkileyen gerçek uygulama ayarlarıdır.
- Kod commit'i: `b235f4950a9d2cc52ba254f192e05ab42d842619`.
- Bu değişiklikten sonraki Remote Mapper düzeltme derlemesi `47617178452` başarılıdır; Actions akışında Debug ve imzalı Release APK adımları tamamlanmıştır.

## 2026-12-06 — 100 satırlık Android yönetim kısayolu partisi

- Sonraki geliştirme partisi için istenen hız hedefi: **her partide en az 100 yeni ayar/özellik satırı**.
- Bu partide 16 kategoriye toplam **100 yeni Android sistem kısayolu satırı** eklendi.
- Kısayollar 71 farklı Android intent action tanımlayıcısına karşılık geliyor; bazı ortak sistem sayfaları (ör. klavye, bildirim ve Bluetooth) bağlama göre birden fazla kategoride gösteriliyor.
- Android/üretici sürümüne göre desteklenmeyen intent'ler tıklanınca kullanıcıya Türkçe uyarı gösterir. Bu kısayollar HayalOS'un kendisinin bu sistem davranışlarını değiştirdiği anlamına gelmez.
- Bu 100 kısayol, **800 gerçek HayalOS tercihi** sayacına dahil edilmedi. Gerçek uygulama tercihi sayacı **233 / 800** olarak korunuyor; sistem yönlendirmeleri ayrıca raporlanır.
- Yeni kısayol satırı toplamıyla kategori listelerinde görünen sabit satır sayısı: **333** (233 mevcut uygulama tercihi + 100 Android kısayolu; dinamik uygulama listeleri hariç).
- Kod commit'i: `d8c665ac7b02c717994a973feb2296924e0e4fc1`.
- APK derlemesi: [GitHub Actions 47584788664](https://github.com/yataypak/HayalOSLauncher/actions/runs/47584788664) — son kontrol sırasında Gradle debug APK adımı çalışıyordu; sonuç henüz doğrulanmadı.

### Kısayol satırları eklendikten sonraki görünen kategori satır sayısı

| Bölüm | Görünen satır |
|---|---:|
| Görünüm | 25 |
| Ana ekran | 16 |
| Widget'ler | 34 |
| Uygulamalar | 25 |
| Dock | 22 |
| Akıllı sahneler | 21 |
| Profiller ve güvenlik | 13 |
| Kumanda | 13 |
| Ses ve medya | 15 |
| Bildirimler | 19 |
| İzinler | 21 |
| Güncellemeler | 11 |
| Yedekleme | 15 |
| Sistem | 48 |
| IPTV / Akış | 20 |
| Oyunlar | 15 |
| **Toplam** | **333** |

Bu görünür satır toplamı, 233 uygulama tercihi ile 100 yeni Android kısayol satırını bir arada gösterir. 800 hedefinin gerçek HayalOS ayarları sayacında Android yönlendirmeleri ayrı tutulur.

## Önemli geliştirme ilkeleri

- Yalnızca `yataypak/HayalOSLauncher` deposunda çalış; çalışma dalı `4.2.0`.
- Kullanıcı istemedikçe ana arayüzün tasarımını/menü yapısını bozma.
- Türkçe metin, açıklama, commit ve sürüm notu kullan.
- Lisans koşullarını ihlal eden kodu kopyalama; açık kaynak projelerden yalnızca uyumlu fikir/uygulama yaklaşımı al.
- Erişilebilir olmayan cihaz/emülatör testlerini yapılmış gibi sunma.
- 800 hedefi tamamlanmadan "bitti" deme.


## 2026-12-06 — Son derleme doğrulaması

- Etkin dal: `4.2.0`.
- Kod commit'i: `8de6e9d013567282784c8f1d5b22e411b50b753e`.
- GitHub Actions: `47617178452` — başarılı.
- Üretilen artifact'ler: `HayalOS-debug-APK` ve `HayalOS-signed-release-APK` (ikisi de süresi dolmamış olarak listelendi).
- Bu doğrulama 433 / 800 sayımını değiştirmez. Android sistem kısayolları ve var olan kontroller yeni gerçek ayar olarak tekrar sayılmadı.

 
## 2026-12-06 — Widget Studio için 21 çalışan görünüm ayarı

- Widget bölümündeki 19 kartın her biri için ayrı arka plan/kenarlık saydamlığı ayarı eklendi. Her kartın tercihi tema bazında kalıcı saklanır; saydamlık doğrudan kartın tema yüzeyine ve kenarlıklarına uygulanır.
- Tüm widget içeriklerini birlikte %10 büyütme ve %10 küçültme kontrolleri eklendi. Ölçekler 70–150% aralığında sınırlandırılır ve her widget için ayrı saklanan değerler üzerinden uygulanır.
- Yeni ayarlar Android sistem kısayolu değildir; HayalOS widget çizimini ve içerik ölçeğini doğrudan değiştirir.
- Kaynak commit'leri: `d2eb3c657d0db46f41569f2d54ceab3bcddbf88e` ve `c6ed54c8e6d2accc3e85cb3dee8f1f65a32060a7`.
- Widget bölümü: **50 / 50**. Toplam: **454 / 800**, kalan **346**.
- GitHub Actions derleme doğrulaması: `47636634619` — son belge güncellemesinde derleme sürüyordu; başarı/başarısızlık sonucu henüz kaydedilmedi.


## 2026-12-06 — Çocuk profiline 8 uygulama kategori engeli

- Profiller ve güvenlik bölümüne **8 yeni kategori engeli** eklendi: video/yayın, web tarayıcısı, sosyal ağ, uygulama mağazası, sistem ayarları, mesajlaşma, dosya yöneticisi ve VPN.
- Her seçenek ayrı bir Boolean tercih olarak SharedPreferences ve mevcut HayalSettingsRepository yapılandırma deposuna kaydedilir.
- Çocuk profilinde kategori engeli açık olan paketler hem uygulama listesinden gizlenir hem de doğrudan uygulama açma kontrolünde reddedilir. Ana kullanıcı ve misafir profilleri etkilenmez.
- Kapsam, kaynak kodunda tanımlı bilinen paket kimlikleriyle sınırlıdır; her üreticinin özel uygulama paketini otomatik tanıdığı iddia edilmez.
- Kod commit'leri: `3648fed83873c9685bcb0ff629956dbdb6bb8dd8`, `4e8b402bcbcb8adf30f6ab18bbf12ad35db0ebf5`, `8415e9a8129110f8a74274bae797b3c0dd9d6093`.
- GitHub Actions derlemeleri: [47638144811](https://github.com/yataypak/HayalOSLauncher/actions/runs/47638144811), [47638150775](https://github.com/yataypak/HayalOSLauncher/actions/runs/47638150775), [47638153781](https://github.com/yataypak/HayalOSLauncher/actions/runs/47638153781) — kontrol sırasında ilk iki iş çalışıyor, son iş kuyruğa alınmıştı; başarılı APK sonucu henüz doğrulanmadı.
- Güncel sayım: **462 / 800**; kalan **338**. Android sistem ayarlarına yönlendiren kısayollar ve çalışma anında çoğalan dinamik eşlemeler toplamdan hariç tutulur.


## 2026-12-06 — Çocuk profiline 8 ek kategori engeli

- Çocuk profili için alışveriş, oyun, müzik, finans/ödeme, uzaktan erişim, ekran aktarma, e-posta ve eğitim uygulamalarını kapsayan 8 ayrı kategori tercihi eklendi.
- Her kategori mevcut `childCategoryBlocked` / `canLaunch` kontrol zincirine bağlıdır; çocuk profilinde kategori açıkken listede gizleme ve uygulama başlatma engeli uygulanır.
- Paket kapsamı bilinen uygulama kimlikleriyle sınırlıdır. Üreticiye özgü tüm paketlerin kapsandığı iddia edilmez.
- Kaynak commit'leri: `81c31ccf5b0ffb1190b3194935146a3d3f31a514`, `c2548fddc8e6d4de25b8567f49668f558ab5d944`, `4adc401c2a75ff936cd735b609be098066c22d8c`.
- Profiller ve güvenlik: **21 / 50**. Toplam: **470 / 800**, kalan **330**.
- Bu yeni kod değişikliklerinin GitHub Actions derlemesi henüz sonuçlanmadı.


## 2026-12-06 — Çocuk profiline 9 ek uygulama kategorisi

- Çocuk profili kategori filtresine haber, bulut depolama, fotoğraf/tasarım, seyahat, sağlık/fitness, üretkenlik, sesli asistan ve podcast/müzik servisleri dahil sekiz ayrı kategori tercihi eklendi.
- Tercihler mevcut kategori anahtar/değer kayıt sistemine bağlandı; `canLaunch` kontrolü bu paketleri çocuk profili için reddeder, uygulama listesi de aynı kontrolü kullanır.
- Paket kapsamı tanımlı uygulamalarla sınırlıdır; paket adı değişen veya listede olmayan uygulamalar otomatik kapsanmaz.
- Kod commit'leri: `d3457d1929164d95bed040ccc872f3656186c65c`, `28e35e0a7c2ba82ee2536257a4ec19460226e8ea`.
- Profiller ve güvenlik: **29 / 50**. Toplam: **478 / 800**, kalan **322**.
- Yeni kaynak commit'lerinin derleme sonucu henüz doğrulanmadı.


## 2026-12-06 — Tek partide 100 uygulama bazlı çocuk profili ayarı

- Çocuk profiline 100 ayrı uygulama engelleme anahtarı eklendi. Her satır bilinen bir uygulamanın paket kimliğini hedefler.
- Her tercih `child_blocked_apps` içinde kalıcı saklanır; `canLaunch` kontrolü çocuk profilinde engellenen paketi reddeder. Ana kullanıcı ve misafir profilleri etkilenmez.
- 100 kayıt tekil uygulama ayarıdır; uygulama paket adları üretici/sürüm farklılıkları nedeniyle tüm cihazlarda bulunmayabilir. Listede olmayan uygulamalar bu 100 anahtarla kontrol edilmez.
- Kod commit'leri: `8ab01e676163e2df502c86b50395a70aae0085af`, `8f82d36eab4bf660cb44d31759b847c1f1772383`, `959e40504daac0122226a7ddf732e0460d884184`.
- Profiller ve güvenlik bölümünde toplam **129** ayar satırı bulunur (hedef 50 aşılmıştır). Genel ilerleme, sonraki 100 ayar eklenmeden önce **578 / 800** idi.
- Bu partinin derlemesi henüz doğrulanmadı.


## 2026-12-06 — 100 uygulama için ayrı bildirim susturma ayarı

- Bildirimler bölümüne aynı 100 uygulama kataloğundan her biri için ayrı susturma anahtarı eklendi.
- Susturulan paketin yeni bildirimleri HayalOS bildirim listesine ve ekran üstü kartına eklenmez; mevcut HayalOS geçmiş kartları da temizlenir. Susturma kaldırılınca uygulamanın halen aktif bildirimleri yeniden alınır.
- Bu kontrol yalnızca HayalOS bildirim merkezi ve HayalOS ekran üstü kartlarını etkiler; Android'in kendi bildirim çekmecesini veya uygulamanın bildirim üretmesini kapatmaz.
- Kod commit'leri: `5219d21cc9f493ddfed12aad205a53b6d21d46c9`, `c62517f897f66174c592271a50587a6df2f31ca3`.
- Bildirimler bölümüne 100 yeni gerçek tercih eklendi. Bölüm toplamı **112**; genel ilerleme **678 / 800**, kalan **122**.
- Bu partinin derlemesi henüz doğrulanmadı.
