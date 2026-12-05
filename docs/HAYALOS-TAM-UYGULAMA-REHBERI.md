# HAYALOS — Tam Uygulama, Kurulum ve Kullanım El Kitabı

> **Bu belge uygulamayı ilk kez açan kullanıcı içindir.** Kurulum, ilk açılış, ana ekran, her menü, her ayar kategorisi, kumanda kullanımı, modüller, IPTV ve sorun giderme adım adım anlatılır.
>
> Platform: Android TV · Google TV · TV Box · uyumlu Android telefon/tablet  
> GitHub deposu: yataypak/HayalOSLauncher · kaynak dalı: 4.2.0  
> Uygulama paket adı: com.hayalos.launcher · kaynak yapılandırmasındaki uygulama sürümü: 4.4.0

## Bu el kitabını nasıl kullanmalısın?

Bu sayfadaki bölüm adlarını soldaki İçindekiler listesinden seçebilirsin. Bir özelliği kurmak için ilgili bölümdeki adımları sırayla uygula. Menü adları uygulamanın Türkçe arayüzündeki adlarıyla yazılmıştır.

**Görsel doğruluğu:** “Kullanıcının gerçek cihazından alınan ekran” ibaresi, kullanıcının paylaştığı fiziksel cihaz ekranını belirtir. “Android TV emülatör ekranı” ibaresi ise HayalOS APK'sının Android TV emülatöründe gerçekten çalıştırılmasıyla alınan görüntüdür. Taslak veya çizim ekranları gerçek uygulama görüntüsü olarak sunulmaz.

## İçindekiler

1. HayalOS nedir?
2. Cihaz uyumluluğu ve sürüm bilgisi
3. APK'yı indirme ve yükleme
4. İlk açılışta neler olur?
5. HayalOS'u varsayılan ana ekran yapma
6. Ana ekranı tanıma
7. TV kumandasıyla temel kullanım
8. Kontrol Merkezi ve Hızlı Ayarlar
9. Uygulama Merkezi
10. Uygulama menüsü: favori, dock, gizle, ad değiştir, kaldır
11. Son ve açık uygulamalar
12. Tema ve görünüm ayarları
13. Ana ekran, saat ve tarih
14. Widget Studio ve widget düzenleme
15. Dock ayarları
16. Akıllı sahneler
17. Modüler özellik yönetimi
18. Hava durumu, haber, spor ve finans akışları
19. Namaz vakitleri ve ezan
20. Kur'an okuyucu ve Kur'an widget'ı
21. Medya Merkezi ve Devam Et
22. IPTV / Akış Merkezi
23. IPTV kaynak ekleme adımları
24. IPTV oynatıcı kullanımı
25. Kumanda profilleri ve tuş eşleme
26. Profiller, ebeveyn PIN'i ve gizlilik
27. Bildirimler ve izinler
28. Wallpaper Center
29. Icon Studio
30. Performance Lab
31. TV / HDMI ve Secure ADB
32. Yedekleme ve geri yükleme
33. Güncelleme Merkezi
34. Veriler nerede saklanır?
35. Sorun giderme
36. Ekran galerisi ve görüntü açıklamaları
37. Gizlilik, güvenlik ve kullanım sınırları

---

## 1. HayalOS nedir?

HayalOS, Android TV ve Google TV cihazlarında Android'in ana ekranı olarak kullanılabilen bir launcher uygulamasıdır. Kurulu uygulamalara, kişiselleştirilebilir ana ekran bileşenlerine, TV kumandası kontrollerine, medya bilgilerine, kullanıcı tarafından eklenen IPTV listelerine ve cihaz araçlarına tek bir arayüzden ulaşmayı amaçlar.

HayalOS bir Android işletim sistemi, kanal sağlayıcısı veya abonelik hizmeti değildir. Cihazdaki Android sürümü ve üreticinin izin verdiği sistem API'leri sınırları içinde çalışan bir uygulamadır.

### Temel modüller

- Ana ekran ve farklı tema düzenleri
- Uygulama Merkezi, Favoriler ve Dock
- Widget Studio ve ana ekran kartları
- Hava durumu, haber, spor ve döviz akışları
- Namaz vakitleri, ezan hatırlatması ve Kur'an okuyucu
- Android MediaSession tabanlı Medya Merkezi
- M3U/M3U8, Xtream, JSON ve TXT destekli IPTV / Akış Merkezi
- Kumanda profilleri, tuş eşleme ve tuş testi
- Ana kullanıcı, Çocuk ve Misafir profilleri
- Bildirim Merkezi ve İzin/Erişim Merkezi
- Wallpaper Center ve Icon Studio
- Performance Lab
- TV/HDMI giriş bilgileri, Secure ADB durum kontrolleri
- JSON yedekleme ve Güncelleme Merkezi

## 2. Cihaz uyumluluğu ve sürüm bilgisi

### Desteklenen cihaz sınıfı

HayalOS, Android TV, Google TV ve Android TV Box gibi Android tabanlı televizyon cihazları için tasarlanmıştır. Arayüzün dar ekranlarda yeniden akışa uyum sağlayan davranışları da bulunur; ancak her TV üreticisi ve her Android telefon aynı uzaktan kumanda/sistem özelliklerini sağlamaz.

- Minimum Android sürümü: API 26 / Android 8.0
- Uygulama kimliği: com.hayalos.launcher
- Kaynak dalı: 4.2.0
- Kaynak yapılandırmasındaki uygulama sürümü: 4.4.0

**Dal adı ve uygulama sürümü aynı şey değildir.** GitHub'da 4.2.0 dalını görmen, kurulu APK'nın sürüm numarasının da 4.2.0 olacağı anlamına gelmez. Güncelleme Merkezi ekrandaki kurulu sürümü gösterir.

### Üretici farklılıkları

Bildirim erişimi, HOME uygulaması seçimi, erişilebilirlik, HDMI kaynakları, Secure ADB ve pil optimizasyonu menülerinin yeri Android sürümüne ve üretici arayüzüne göre değişebilir.

## 3. APK'yı GitHub'dan indirme ve yükleme

HayalOS deposunda APK almak için iki ayrı yol bulunur. Hangisini kullandığını bilmek, imza ve güncelleme hatalarını önler.

### A. Günlük kullanım için yayınlanmış Release APK

1. [HayalOS Releases sayfasını](https://github.com/yataypak/HayalOSLauncher/releases) aç.
2. En yeni uygun sürümü seç. Önizleme/test etiketi taşıyan sürümlerin kararlı yayın olmadığını unutma.
3. Assets bölümündeki APK dosyasını indir. Kaynak kod ZIP dosyasını APK sanma.
4. İndirme tamamlandığında dosya yöneticisinden APK'ya dokun.
5. Android “Bu kaynaktan yüklemeye izin ver” uyarısı çıkarırsa, yalnızca APK'yı açtığın dosya yöneticisi veya tarayıcı için izin ver.
6. Android paket yükleyicisinin uygulama adı ve sürüm bilgilerini kontrol et.
7. **Yükle** düğmesine bas; Android güvenlik onayını tamamla.
8. Kurulum bittikten sonra **Aç** düğmesine bas.

### B. GitHub Actions derleme çıktısı (test / geliştirici paketi)

1. [HayalOS Android APK iş akışını](https://github.com/yataypak/HayalOSLauncher/actions/workflows/android.yml) aç.
2. Dal filtresinin `4.2.0` olduğuna bak.
3. En yeni **başarılı** “HayalOS Android APK” çalıştırmasını seç. Kırmızı başarısız veya sarı devam eden çalıştırmanın paketini son sürüm gibi kullanma.
4. Çalıştırma özetindeki **Artifacts** alanından `HayalOS-debug-APK` paketini indir. Kalıcı Release imza anahtarı yapılandırılmışsa `HayalOS-signed-release-APK` paketi de bulunur.
5. ZIP artefaktını aç; içindeki APK dosyasını Android cihaza aktar.
6. APK'yı dosya yöneticisinden aç ve Android paket yükleyicisiyle kur.

**Artefakt saklama süreleri:** Debug APK Actions artefaktı 7 gün, imzalı Release APK artefaktı 30 gün saklanır. Süresi dolan artefakt yerine Releases bölümündeki uygun yayın dosyasını kullan.

### Debug ve Release farkı

- Debug APK, test ve hata ayıklama içindir; günlük kullanım için yayınlanmış Release APK tercih edilir.
- İmzalı Release APK, aynı kalıcı imza anahtarıyla üretilmişse uygulamanın üzerine güncellenebilir.
- Debug ve Release imzaları farklıysa Android mevcut kurulumun üzerine yüklemeyi reddedebilir.
- İş akışında kalıcı Release imza yapılandırması yoksa yalnızca Debug APK üretilir; bu durumda imzalı Release artefaktının görünmemesi normaldir.

### Güncelleme yaparken

Mevcut uygulamanın üzerine kurulum için APK imzasının önceki kurulumla uyumlu olması gerekir. “Uygulama yüklenmedi” hatasında önce mevcut sürümün debug mı Release mi olduğunu, APK imzasını, Android sürümünü ve depolama alanını kontrol et. Uygulamayı kaldırmak yerel uygulama verilerini silebilir; yedek almadan kaldırma.

### Kurulumdan sonra ilk çalıştırma

1. Uygulama listesinden **HayalOS** uygulamasını aç.
2. İlk açılışta bildirim izni sorulursa, bildirimleri kullanacaksan izin ver.
3. Uygulama ana ekranı açıldıktan sonra Ayarlar → Sistem → Varsayılan ana ekran uygulaması yoluyla HOME seçimini tamamla.
4. Kumandadaki HOME tuşuna basarak HayalOS'un açıldığını doğrula.

<figure>
  <img src="screenshots/iptv-canli-tv.webp" alt="Kullanıcının gerçek HayalOS IPTV ve Canlı TV ekran görüntüsü">
</figure>

*Gerçek cihaz ekranı — kullanıcının paylaştığı HayalOS IPTV / Canlı TV arayüzü.*

## 4. İlk açılışta neler olur?

HayalOS açıldığında tüm uygulama simgelerinin ve ağ widget'larının yüklenmesini bekleyip sonra ana ekranı göstermek yerine, ana ekran kabuğunu erken gösterir. Uygulama listesi, cihaz durumu ve çevrimiçi kartlar daha sonra tamamlanır.

### İlk açılış akışı

1. Android, HayalOS ana etkinliğini başlatır.
2. Android 13 ve üzeri sürümlerde bildirim izni verilmemişse uygulama bildirim iznini ister.
3. Namaz vakti hatırlatmaları ve güncelleme kontrolü için zamanlama görevleri kurulur.
4. Uygulama listesi arka planda yüklenmeye başlar.
5. Açılış animasyonu açıksa logo/ışık/parçacık animasyonu ve isteğe bağlı açılış sesi çalışır.
6. Ana ekran kısa süre içinde kullanılabilir hale gelir; uygulama simgeleri ve canlı veriler yüklenmeyi sürdürür.
7. Haber, spor ve finans akışları modül açık olduğunda ağdan yenilenir.
8. Hava durumu yalnızca ilgili modül ve widget açık olduğunda veri ister.
9. Sistem RAM, depolama, pil, Bluetooth ve ses bilgileri ilk ekran çizildikten sonra güncellenir.

### İlk açılışta boş görünen alanlar

- Uygulama simgeleri birkaç saniye içinde tamamlanabilir.
- Hava durumu internet bağlantısı ve seçili şehir gerektirir.
- Medya bilgisi için kaynak uygulamanın MediaSession paylaşması gerekir.
- Haber/spor/döviz modülleri kapalıysa ağ isteği yapılmaz.
- IPTV ekranı kullanıcı playlist veya Xtream kaynağı eklemeden kanal listesi göstermez.

### İlk kullanım için önerilen sıra

1. HayalOS'u aç.
2. HOME uygulaması olarak seç.
3. Ayarlar içinden tema ve yazı boyutunu belirle.
4. Uygulama Merkezi'nden favorilerini düzenle.
5. Dock satırı ve simge boyutunu ayarla.
6. Kullanacağın widget ve modülleri aç.
7. Namaz, bildirim veya medya özelliklerini kullanacaksan ilgili izinleri denetle.
8. IPTV kullanacaksan yalnızca erişim hakkın olan kaynağı ekle.
9. Güncelleme Merkezi'nden kurulu sürüm ve yayın kanalını kontrol et.

## 5. HayalOS'u varsayılan ana ekran yapma

Bu adım tamamlanmadan kumandadaki HOME tuşu veya cihazın ana ekran davranışı HayalOS'u açmayabilir.

1. HayalOS içinde Ayarlar'ı aç.
2. Sistem kategorisine gir.
3. Varsayılan ana ekran uygulaması satırını bul.
4. Seç düğmesine bas.
5. Android'in açtığı HOME/ana ekran uygulaması listesinden HayalOS'u seç.
6. Android onay ekranı gösterirse seçimi onayla.
7. Kumandadaki HOME tuşuna basıp davranışı dene.

Android 10 ve üzerindeki bazı cihazlar HOME rolü onay penceresi gösterir. Eski Android sürümleri doğrudan Ana ekran uygulamaları ayarını açabilir. Üretici bu seçeneği kaldırdıysa Ayarlar → Uygulamalar → Varsayılan uygulamalar → Ana ekran yolu kullanılabilir.

### Cihaz açıldığında HayalOS'un gelmesi

Cihazın açılışında hangi ana ekranın açılacağını Android/Google TV sistemi belirler. HayalOS varsayılan HOME uygulaması olarak seçiliyse ana ekran tuşu HayalOS'a yönelir. Fire TV tarafındaki Home yönlendirme yardımcısı isteğe bağlıdır ve Fire OS 7/8 cihazlarında erişilebilirlik izni gerektirebilir; her Fire OS sürümünde garanti edilmez.

## 6. Ana ekranı tanıma

TV ana ekranında solda birincil gezinme menüsü, ortada geniş ana içerik/spotlight alanı, çevresinde uygulama ve medya rafları, üstte durum ve tema bilgileri bulunur. Görünen kartların sayısı seçili tema, cihaz ekran boyutu, yüklü uygulamalar ve etkin modüllere göre değişir.

### Sol ana gezinme

- **Ana Ekran:** Ana görünüm ve uygulama/medya raflarına döner.
- **Canlı TV:** IPTV / Akış ekranını açar.
- **Oyunlar:** Oyun Merkezi'ne gider.
- **Uygulamalar:** Uygulama Merkezi'ni açar.
- **Kütüphane:** Medya Merkezi / şimdi oynatılıyor ve devam bilgilerine gider.
- **Favoriler:** Favori uygulama görünümünü açar.
- **Ayarlar:** Ayar kategorilerine geçer.
- **Menüyü kapat:** Dar ekranda sol gezinme alanını saklayabilir.

### Üst durum alanı

Üst bölümde HayalOS markası, saat/tarih, karşılama metni, cihaz durum simgeleri ve tema göstergesi bulunabilir. Modüller veya kartlar kapalıysa ilgili bilgi satırı görünmeyebilir.

### Ana afiş / spotlight

Medya oturumu açıksa desteklenen başlık ve kapak görseli ana afiş alanında gösterilir. Medya oturumu yoksa öne çıkan veya sık kullanılan uygulama sunulur. Afişe OK/Enter ile basıldığında ilgili medya uygulaması veya uygulama listesi açılır.

### Ana ekranda kart bulunmaması

Bir kartın görünmemesi, uygulamanın bozuk olduğu anlamına gelmeyebilir. İlgili modülün kapalı, widget'ın devre dışı veya o an veri kaynağının boş olması ihtimallerini kontrol et.

**Gerçek Android TV ekranı**

![HayalOS ana ekranı — Android TV emülatöründe çalışan gerçek uygulama](screenshots/tv-emulator/05-ana-ekran.webp)

Bu görüntü gerçek HayalOS APK'sından alınmıştır. Test emülatöründe sınırlı sayıda uygulama kurulu olduğundan uygulama rafı seyrektir.

## 7. TV kumandasıyla temel kullanım

| Fiziksel tuş | Kullanım |
|---|---|
| Yukarı / Aşağı / Sol / Sağ | Odaklı kart veya menüler arasında gezinme |
| OK / Enter / D-Pad Center | Seçili öğeyi açma veya etkinleştirme |
| BACK | Açık paneli kapatma veya önceki ekrana dönme |
| HOME | Android'de varsayılan launcher HayalOS ise ana ekrana dönme |
| MENU | Ana ekrandayken Kontrol Merkezi'ni açma; desteklenen kartlarda ek seçenekleri gösterme |
| INFO | Desteklenen cihaz/ekranlarda uygulama veya içerik menüsü |
| Ses + / Ses − | Cihazın sistem sesini veya desteklenen oynatıcı sesini ayarlama |

### TV'de uzun basma

Uygulama kartının üzerinde OK/Enter tuşunu basılı tutmak veya cihazın MENU tuşunu kullanmak, desteklenen kartlarda uygulama seçeneklerini açar. Tuşun uzun basma davranışı kumanda sürücüsüne ve Android üreticisine bağlıdır. Tek tıklamada yanlışlıkla menü açılıyorsa kumanda ayarlarından basış türlerini test et.

### Odak göstergesi

Kumanda ile seçili karta geldiğinde kartın büyümesi, kenarlık veya renk vurgusu odak durumunu gösterir. Ayarlar → Görünüm üzerinden desteklenen odak büyümesini değiştirebilirsin.

## 8. Kontrol Merkezi ve Hızlı Ayarlar

### Kontrol Merkezi'ni açma

Ana ekrandayken kumandadaki MENU tuşuna bas. Menü tuşu ana ekrandan Kontrol Merkezi'ni açar; Kontrol Merkezi açıkken aynı tuş ana ekrana döndürür.

### Kontrol Merkezi araçları

- Wi‑Fi: Android Wi‑Fi ayarlarını açar.
- Bluetooth: Android Bluetooth ayarlarına yönlendirir.
- Ses + / Ses −: Medya ses düzeyini değiştirir.
- Ekran: Android ekran/görüntü ayarlarına gider.
- Uygulama yönetimi: Android yüklü uygulamalar ayarını açar.
- Depolama: Android depolama ekranını açar.
- Ekran koruyucu: Android ekran koruyucu ayarlarına gider.
- Tema değiştir: Kullanılabilir temalar arasında geçiş yapar.
- Bildirimler: HayalOS Bildirim Merkezi'ne gider.
- Açık uygulamalar: HayalOS son kullanılan uygulama listesine gider.
- Rahatsız Etmeyin: Android bildirim sessizliği/erişim ayarını açar.
- RAM ve performans: Performance Lab ekranını açar.
- TV girişleri: Android TV ayarlarına yönlendirir.
- Kumanda eşleme: Kumanda ayar ekranını açar.
- Cihaz güvenliği: PIN ve Secure ADB bölümüne gider.
- Android ayarları: Tam sistem ayarlarını açar.

**Önemli:** Wi‑Fi, Bluetooth, ekran, depolama ve Rahatsız Etmeyin kutuları bazı cihazlarda donanım anahtarını doğrudan değiştirmez; ilgili Android sistem ayarlarına yönlendirir.

### Hızlı Ayarlar

Hızlı Ayarlar, desteklenen ekranlarda ses, kişisel not ve ilgili hızlı kontrolleri bir panelde toplar. Kişisel not bu cihazda saklanır ve ana ekran not widget'ında görünebilir. Panelde BACK veya tekrar MENU kullanarak geri dön.

**Gerçek Kontrol Merkezi ekranı**

![HayalOS Kontrol Merkezi — gerçek Android TV ekranı](screenshots/tv-emulator/02-kontrol-merkezi.webp)

## 9. Uygulama Merkezi

Ana gezinmeden Uygulamalar'a gir veya Ayarlar → Uygulamalar → Uygulama merkezi satırını seç.

### Sekmeler

- Tümü: Cihazın başlatılabilir tüm uygulamaları.
- Kullanıcı: Sistem dışı/yüklenmiş kullanıcı uygulamaları.
- Sistem: Android/üretici sistem uygulamaları.
- Oyun: Oyun olarak sınıflandırılan uygulamalar.
- Medya: Video ve müzik uygulamaları.
- Favoriler: Yıldızla işaretlenen uygulamalar.
- Son kullanılan: HayalOS üzerinden daha önce açılmış uygulamalar.
- Son yüklenen: Kurulum zamanı daha yeni olan uygulamalar.
- Gizli: Kullanıcı tarafından gizlenen uygulamalar.

### Sıralama

Üstteki sıralama düğmesiyle alfabetik, en çok kullanılan veya son kullanılan sıralamasını seç. Favorileri öne al seçeneği açıksa favori uygulamalar uygun listelerde daha önce gösterilir.

### Arama

Uygulama Merkezi başlığındaki Ara düğmesiyle isim üzerinden uygulama arayabilirsin. Sonuç seçildiğinde uygulama açılır. Uygulama başlatılamazsa Android'in uygulama durumu veya üretici kısıtlamasını kontrol et.

**Gerçek Uygulama Merkezi ekranı**

![HayalOS Uygulama Merkezi — gerçek Android TV ekranı](screenshots/tv-emulator/07-uygulamalar.webp)

Temiz test emülatöründe az sayıda uygulama bulunduğu için örnek listede az kart görünür.


### Oyun Merkezi

Ana gezinme menüsündeki **Oyunlar** öğesini veya Ayarlar → Oyunlar → Oyun Merkezi → Başlat yolunu kullan. Oyun listesinde dört yerleşik oyun bulunur:

- **2048 (1 oyuncu):** Dört yön tuşuyla taşları kaydırıp aynı sayıları birleştir. Dokunmatik kullanımda oyun alanının altındaki yön düğmelerini kullanabilirsin. Puan, hamleyle oluşan sayı artışına göre güncellenir; Sıfırla yeni oyun başlatır.
- **XOX Arena (2 oyuncu):** Aynı ekranda X ve O sırayla boş kareleri seçer. Üç sembolü yatay, dikey veya çapraz dizen oyuncu kazanır. Yeniden başlat ile tahtayı temizle.
- **Dört Sırada (2 oyuncu):** Sırayla sütun seçerek taş bırak. Yatay, dikey veya çapraz dört taşı birleştiren oyuncu kazanır. Yeniden başlat yeni tur açar.
- **Hafıza Kartları (1 oyuncu):** Kartları açıp sekiz sembol çiftini eşleştir. Bulunan çift sayısı üst bölümde gösterilir; Yeni oyun kartları yeniden karıştırır.

Oyunlar internet bağlantısı gerektirmez. İki oyunculu oyunlar aynı TV/ekran üzerinde sırayla oynanır; çevrim içi eşleştirme veya ağ üzerinden çok oyunculu oturum sunulmaz. Oyun listesinden **OK/Enter** ile oyunu aç; oyun ekranındaki **Oyun seç** düğmesi oyun listesine döndürür. **BACK** tuşu da açık oyundan listeye dönmek için kullanılabilir.

## 10. Uygulama menüsü: favori, dock, gizle, ad değiştir, kaldır

1. Uygulama kartını odakla.
2. OK/Enter tuşunu basılı tut veya desteklenen cihazda MENU tuşuna bas.
3. Açılan uygulama menüsünde yapmak istediğin işlemi seç.

### Menü seçenekleri

- **Aç:** Uygulamayı başlatır.
- **Favorilere ekle / Favorilerden çıkar:** Favori listesini değiştirir.
- **Dock'a ekle / Dock'tan çıkar:** Ana ekrandaki Dock listesini günceller.
- **Uygulama kartı oluştur / Uygulama kartını kaldır:** Desteklenen uygulama kartı alanına ekleme/çıkarma yapar.
- **Sola taşı / Sağa taşı:** Uygulama Dock'taysa sırasını değiştirir.
- **Yeniden adlandır:** HayalOS içinde görünen özel adı değiştirir; Android paket adını değiştirmez.
- **Gizle / Göster:** Uygulamayı normal uygulama listelerinden saklar veya geri getirir.
- **Uygulama bilgisi:** Android uygulama bilgi ekranını açar.
- **Kaldır (sistem ekranı):** Android paket yükleyicisinin kaldırma/onay ekranını açar.

Android sistem uygulamaları, yönetilen cihaz uygulamaları veya üretici uygulamaları kaldırılamayabilir. HayalOS Android'in güvenlik onayını atlamaz.

**Gerçek Favoriler ekranı**

![HayalOS Favoriler ekranı — boş ilk kullanım durumu](screenshots/tv-emulator/36-favoriler.webp)

Henüz favori eklenmemiş test kurulumunda listenin boş olması beklenen durumdur.

## 11. Son ve açık uygulamalar

Ayarlar → Uygulamalar → Açık / son uygulamaları yönet veya Kontrol Merkezi → Açık uygulamalar yolunu kullan.

Bu sayfa HayalOS üzerinden açtığın son uygulamaları, açılma zamanı ve kullanım sayacıyla listeler.

### Uygulamayı yeniden açma
Listede uygulamayı seç veya OK/Enter'a bas. HayalOS uygulamayı yeniden başlatır ve ana kullanım profili için geçmiş sayacını günceller.

### Durdur seçeneği
Durdur düğmesi Android'in uygulama bilgi ekranını açar. Burada Android izin verirse Zorla durdur seçeneğini kullanabilirsin. HayalOS üçüncü taraf uygulamaları arka planda keyfi biçimde öldürmez.

### Gerçek sistem uygulama değiştiricisi
Gerçek Android TV açık pencere değiştiricisini atanan kumanda tuşuyla açabilmek için İzin ve Erişim Merkezi'nden HayalOS Sistem Uygulama Değiştirici erişilebilirlik hizmetini etkinleştirmen gerekir. İzin yoksa HayalOS kendi son kullanım listesini açar; bu iki ekran aynı şey değildir.

Misafir profilinde kişisel uygulama geçmişi gösterilmez. Geçmişi temizle seçeneği HayalOS kullanım sayaçlarını sıfırlar; Android sisteminin tüm uygulama verilerini silmez.

## 12. Tema ve görünüm ayarları

Ayarlar → Görünüm kategorisi.

### Tema
Tema satırında OK/Enter ile kullanılabilir temalar arasında geçiş yap. Güncel ana tema kataloğunda CINEMA (derin gece ve mavi vurgu), AURORA (zümrüt/soğuk renkler ve yumuşak kartlar) ve MOSAIC (sıcak kor tonları ve geometrik kartlar) bulunur. Tema değişiminden sonra ana ekrana dönüp yerleşimi ve okunabilirliği kontrol et.

### Panel şeffaflığı
Düşük, Orta ve Yüksek cam yüzey yoğunlukları arasında geçiş yapar. Daha düşük değer bazı kartlardaki cam efektini azaltır.

### Kumanda odak büyümesi
Küçük, Orta ve Büyük seçenekleri odaklanan kartın büyüme oranını değiştirir.

### Yazı boyutu
Standart veya Büyük arayüz yazı ölçeğini seçer. Büyük metin, küçük TV ekranlarında görünürlüğü artırabilir; bazı ekranlarda daha az içeriğin aynı anda görünmesine neden olabilir.

### Animasyonlar
Arka plan ve sayfa geçiş animasyonlarını açıp kapatır.

### Açılış animasyonu
HayalOS logosu ve açılış efektinin gösterimini kontrol eder. Bu ayar Android'in cihaz üreticisi açılış animasyonunu değiştirmez; HayalOS uygulaması açılırken görünen animasyonu etkiler.

### Duvar kâğıdı
Wallpaper Center'a yönlendirir.

**Gerçek Ayarlar ekranları**

![HayalOS Ayarlar kategorileri — gerçek Android TV ekranı](screenshots/tv-emulator/03-ayarlar-genel.webp)

![HayalOS Görünüm ayarları — gerçek Android TV ekranı](screenshots/tv-emulator/04-gorunum.webp)

## 13. Ana ekran, saat ve tarih

Ayarlar → Ana ekran kategorisi.

- Saat biçimi: 12 saat veya 24 saat.
- Tarih gösterimi: Saat alanının altında tarihi göster/gizle.
- Ana ekran önizlemesi: Seçili tema, widget düzeni ve dock görünümünü ana ekranda kontrol et.

Saatin görsel stili, rengi, boyutu ve konumu bazı widget düzenleme ekranlarında sunulabilir. Yalnızca ekranda gerçekten bulunan seçeneği kullan; her tema tüm saat stillerini sunmayabilir.

## 14. Widget Studio ve widget düzenleme

Ayarlar → Widget'ler kategorisinde Widget Studio, Namaz widget'ı, Kur'an widget'ı ve Namaz/Ezan ayarlarına ulaşılır.

### Widget Studio'yu açma

1. Ayarlar'ı aç.
2. Widget'ler kategorisine gir.
3. Widget Studio satırını seç.
4. Görünen Namaz ve Kur'an kartlarını etkinleştir veya kaldır.
5. Değişiklikten sonra ana ekrana dön.

### Ana ekranda widget düzenleme

Desteklenen widget kartının üzerinde OK/Enter tuşunu basılı tut. Dokunmatik ekranda kartı basılı tut. Açılan düzenleme penceresi widget türüne göre şu kontrolleri sunabilir:

- Widget başlığı
- Genişlik ve yükseklik
- İçerik ölçeği
- Renk vurgusu
- Kart şekli
- Kart arka planını aç/kapat
- Arka plan saydamlığı
- Sol, sağ, yukarı ve aşağı taşıma kontrolleri
- Desteklenen kartlarda sürükleyerek konumlandırma

Boyut aralıkları widget kodunda tanımlanır; her kart aynı aralıkta değiştirilemeyebilir. Bazı tema kompozisyonları diğer temaların ortak widget alanlarını kullanmaz.

### Kartı taşımak
1. Düzenleme penceresindeki yön düğmelerini kullan veya dokunmatik cihazda kartı uzun basılı tutup sürükle.
2. TV'de OK uzun bas davranışını kullan.
3. Yeni yerleşimi ana ekranda kontrol et.

### Widget listesinin değişmemesi
Widget'ler kategorisi şu an doğrudan Namaz ve Kur'an kartı yönetimi sunar. Haber, spor, döviz, hava, medya gibi diğer kartlar kendi modülleri ve seçili tema düzeni üzerinden görünür; bunların tamamı Widget Studio listesine eklenecek bağımsız Android widget'ları değildir.

## 15. Dock ayarları

Ayarlar → Dock.

### Dock görünüm stili
Tema varsayılanı, Cam, Neon, Minimal veya macOS Dock görünümünü seç.

### Dock yönü
- Yatay: Ekranın alt bölümündeki dock.
- Dikey: Ekranın sol/yan bölümündeki dikey raf.

### Dock satır sayısı
Seçili tema için 1, 2 veya 3 satır. Daha fazla satır daha çok uygulama sığdırır; kullanılabilir ana ekran alanını azaltabilir.

### Simge boyutu ve aralık
Dock simgelerini büyüt/küçült ve simgeler arası boşluğu ayarla.

### Uygulama adları
Simge altında uygulama etiketlerini göster veya gizle.

### Arka plan saydamlığı
Dock zeminini daha opak veya saydam hale getir. Sıfır değerinde arka plan kaldırılır.

### Dock sırasını değiştirme
Ana ekranda Dock'a eklenmiş uygulamayı uzun basılı tutarak veya uygulama menüsünden sola/sağa taşıyarak sırala. Dock'u varsayılana döndür seçeneği özel sırayı temizler.

## 16. Akıllı sahneler

Ayarlar → Akıllı sahneler.

- **Sinema:** Kızıl vurgu ve sade widget düzeni.
- **Oyun:** Cyber tema ve belirgin odak.
- **Gece:** Obsidian tema ve azaltılmış animasyon.
- **Minimal:** Daha sade ana ekran.
- **Tasarruf:** Animasyon/efekt yükünü azaltmaya odaklı tercih.
- **Varsayılan:** Standart düzene dönüş.

Bir sahne tema ve bazı tercihleri birlikte uygular. Sahne değiştirdikten sonra tema, dock ve widget görünümünü yeniden kontrol et. Sahne uygulaması her kullanıcı düzeninin her ayrıntısını aynı biçimde korumayabilir.

## 17. Modüler özellik yönetimi

Ayarlar → Sistem → Modüler özellik yönetimi.

Bu sayfada ihtiyacın olmayan veri modüllerini kapatabilirsin.

| Modül | Ne sağlar? | Kapalı olduğunda |
|---|---|---|
| Yaşam ve günlük araçlar | Saat, hava durumu, takvim, dünya saati, notlar, zamanlayıcı kartları | Hava durumu gibi ilgili veri sorguları durur |
| Namaz ve Kur'an | Namaz vakitleri ve Kur'an widget grubu | İlgili kart grubu ana ekrandan kaldırılır |
| Haber akışı | Haber RSS verileri ve kartı | Haber yenilemesi durur |
| Spor akışı | Spor haberleri/skor akışı ve kartı | Spor yenilemesi durur |
| Finans ve döviz | Döviz kuru kartı/verisi | Kur yenilemesi durur |
| Medya merkezi | Şu an çalıyor ve Devam Et kartları | MediaSession sorgusu durur |

Modül kapatıldığında widget yerleşimi ve tercihleri silinmez; tekrar açtığında desteklenen yerleşim geri gelir. HayalOS Core çalışmaya devam eder.

## 18. Hava durumu, haber, spor ve finans akışları

### Hava durumu
1. Yaşam modülünü açık tut.
2. Hava durumu widget'ını etkinleştir.
3. İlgili şehir seçimini yap.
4. İnternet erişimini kontrol et.
5. Genişletilmiş kartta beş günlük tahmini ve günlük en yüksek/en düşük sıcaklıkları incele.

Hava durumu ağı ilk açılışta bekletilerek çağrılır. Veri alınamazsa bağlantıyı kontrol et; uygulama sürekli ağ sorgusu yapmasın diye yeniden deneme aralığı kullanır.

### Haber ve spor
Haber ve spor modülleri varsayılan RSS/Atom kaynaklarını kullanır. Kart düzenleme alanı destekliyorsa kendi RSS/Atom adreslerini satır başına bir URL şeklinde ekleyebilirsin. Kaydettiğin kaynaklar uygun yenileme aralığında uygulanır. Çok sayıda veya erişilemeyen adres yenilemeyi yavaşlatabilir; en fazla 10 farklı kaynak kaydı kabul edilir.

### Döviz ve piyasa bilgileri
Finans modülü kur akışlarını getirir. Bazı sürümlerde piyasa radarı altın, kripto ve Borsa İstanbul özetlerini de gösterebilir. Veri kaynağına erişim kesilirse değerler yenilenmeyebilir. Bu alanlar bilgilendirme amaçlıdır, yatırım tavsiyesi değildir.

### Güncelleme aralığı
Widget ayarlarında yenileme aralığı sunuluyorsa 5–60 dakika aralığında seç. Modülü kullanmıyorsan modül yönetiminden kapat.

## 19. Namaz vakitleri ve ezan

### Şehir seçimi
1. Ayarlar → Widget'ler → Namaz ve ezan ayarları ekranını aç.
2. Şehir seçimini yap.
3. Namaz panelinde bugünün vakitlerini ve sonraki vakti kontrol et.
4. Desteklenen görünümde günlük, haftalık veya aylık listeyi seç.

Konum izni verilirse uygulama uygun olduğunda konumdan en yakın şehir seçimini yapabilir. İzin vermek istemiyorsan şehri elle seç.

### Ezan sesi
1. Ezan ayarlarında sunulan müezzin seslerinden birini seç.
2. Test/önizleme seçeneği varsa sesi dene.
3. Bildirim ve kesin alarm izinlerini kontrol et.
4. Cihazın pil tasarrufu ayarının HayalOS arka plan çalışmasını engellemediğini doğrula.

### Alarmın gelmemesi
- Şehir seçimi doğru mu?
- Android bildirim izni açık mı?
- Kesin alarm izni açık mı?
- Cihazın saat/saat dilimi doğru mu?
- Üretici pil tasarrufu HayalOS'u askıya alıyor mu?

Namaz zamanları internetten Diyanet takvim verisiyle alınmaya çalışılır; veri erişilemezse uygulamada yerel hesaplama yedeği bulunur. Hesaplanan vakit ile resmi takvim verisi farklı olabilir. Kesin alarm ve üretici arka plan politikaları sebebiyle her cihazda saniyesi saniyesine bildirim garantisi verilemez.

## 20. Kur'an okuyucu ve Kur'an widget'ı

### Kur'an widget'ı
Widget'ler kategorisinde Kur'an widget'ını etkinleştir. Ana ekranda kart görünüyorsa kartı seçerek ilgili Kur'an sayfasına veya ayet görünümüne git.

### Kur'an okuyucu
1. Ana ekrandaki Kur'an erişimini veya ilgili widget düğmesini aç.
2. Sûre listesinden istediğin sûreyi seç.
3. Arapça ayeti ve desteklenen Türkçe Diyanet mealini oku.
4. Sesli kıraat düğmesini kullan.
5. Önceki/Sonraki ayet kontrolleriyle ilerle.
6. Ses başlamazsa internet bağlantısını kontrol edip yeniden dene.

Sesli kıraat için ağ ve ses kaynağı erişimi gerekir. Kur'an metni/meal yüklenirken bağlantı sorunu oluşursa ekranda hata/yeniden deneme durumu gösterilebilir.

## 21. Medya Merkezi ve Devam Et

Medya Merkezi, Android'in bildirdiği etkin MediaSession oturumlarından veri alır.

Gösterilebilen bilgiler:
- Oynatılan başlık
- Sanatçı veya uygulama adı
- Albüm/kapak görseli
- Oynat/duraklat
- Önceki/sonraki

### Medya bilgisi görünmüyorsa
1. Bir müzik/video uygulamasında içerik oynat.
2. Android bildirim erişimi iznini kontrol et.
3. Kaynak uygulamanın MediaSession paylaşabildiğinden emin ol.
4. HayalOS'a dönüp medya kartını yeniden kontrol et.

Her video uygulaması başlık, kapak veya oynatma kontrolü paylaşmaz. Kaynak MediaSession vermiyorsa HayalOS içeriği tahmin ederek oluşturmaz.

Misafir profilinde kişisel medya geçmişi ve Devam Et verisi gösterilmez; misafir kullanımının kişisel geçmişe kaydedilmesi engellenir.

## 22. IPTV / Akış Merkezi

HayalOS'un IPTV bölümü kullanıcı tarafından eklenen akış kaynaklarını okur. HayalOS'un kendi yayın kanalı, film aboneliği, M3U listesi, Xtream üyeliği veya şifre hizmeti yoktur.

### Ana kategoriler
Kaynakta bulunan içerik türüne göre Canlı TV, Filmler, Diziler, Bölümler ve Favoriler görünümleri sunulabilir. Kategori ve ülke filtreleri ile arama, kaynak listesinden gelen veriye göre çalışır.

### Kaynak türleri
- M3U / M3U8 URL
- Android dosya seçiciden M3U/M3U8 yerel dosyası
- ZIP içinde desteklenen ilk M3U/M3U8/JSON/TXT listesi
- Xtream Codes sunucusu
- JSON URL veya yapıştırılan JSON metni
- TXT satır listesi

### Kaynak ekleme ekranına ulaşma
1. Ana ekrandaki Canlı TV düğmesine gir veya Ayarlar → IPTV / Akış → IPTV / Akış Merkezi satırını aç.
2. Kaynak yönetimi sekmesine gir.
3. Kaynak ekle düğmesine bas.
4. Kaynak türünü seç.
5. Kaynak bilgilerini doldur.
6. Kaydet.
7. Kaynak satırındaki Test et düğmesini kullan.
8. Test başarılıysa kaynağı seç/etkinleştir ve içerik listesini yenile.

## 23. IPTV kaynak ekleme adımları

### A. M3U / M3U8 URL

1. Kaynak türü olarak M3U seç.
2. Kaynak adı alanına ayırt edici bir ad yaz.
3. M3U URL alanına tam HTTP/HTTPS adresini yapıştır.
4. Sağlayıcı XMLTV/EPG adresi veriyorsa EPG alanına yaz.
5. Sağlayıcı özel HTTP başlığı bekliyorsa User-Agent, Referer ve özel başlıkları doldur.
6. Zaman aşımını 5–60 saniye içinde seç; varsayılan değer genellikle 20 saniyedir.
7. Kaydet ve Test et.
8. Kaynağı etkinleştir.

### B. Yerel M3U / M3U8 / TXT / ZIP dosyası

1. Kaynak ekle ekranını aç.
2. Dosya seç düğmesine bas.
3. Android dosya seçicisinden dosyanı seç.
4. Uygulama dosyaya kalıcı okuma izni almaya çalışır.
5. Kaynak kaydedildiğinde listeyi yükle.

ZIP arşivindeki desteklenen ilk M3U, M3U8, JSON veya TXT dosyası okunur. Bozuk şifreli arşiv veya tanınmayan dosya bulunursa içe aktarma başarısız olur.

### C. Xtream Codes

1. Kaynak türünü Xtream olarak seç.
2. Kaynak adı gir.
3. Sunucu adresini yaz.
4. Kullanıcı adını ve parolayı gir.
5. Gerekirse EPG ve özel HTTP başlıklarını ayarla.
6. Kaydet ve bağlantıyı test et.
7. Sunucu destekliyorsa canlı yayın, VOD, dizi ve bölüm listeleri yüklenir.

Xtream kullanıcı adı/parolası Android Keystore kullanılarak şifrelenmiş şekilde saklanır. Bu bilgiler herkese açık GitHub sorunlarına, ekran görüntülerine veya destek mesajlarına yazılmamalıdır.

### D. JSON URL veya JSON metni

JSON URL alanına HTTP/HTTPS adresi yazabilir veya JSON içeriğini yapıştırabilirsin. Yaygın olarak tanınan alanlar:

- İsim: name veya title
- Yayın adresi: url, stream_url veya link
- Görsel: logo, icon veya thumbnail
- Grup: group veya category
- Tür: type veya kind

JSON yapısı bu alanlardan tamamen farklıysa otomatik eşleştirme çalışmayabilir. Özel sağlayıcı API'sini tanınan JSON yapısına dönüştürmek veya M3U olarak dışa aktarmak gerekebilir.

### E. TXT satır listesi

Her satıra bir yayın URL'si yaz. İstersen şu biçimi kullan: Kanal adı|https://yayın-adresi. Boş satırlar ve yorumlar atlanır. Geçerli HTTP/HTTPS adresi yoksa kayıt eklenmez.

### F. XMLTV / EPG

1. Kaynak düzenleme ekranını aç.
2. XMLTV / EPG URL alanına sağlayıcının rehber adresini gir.
3. Kaydet.
4. Kanal listesini yeniden yükle.

EPG eşleştirmesi önce M3U içindeki tvg-id ile XMLTV kanal kimliğini eşleştirir; bulunamazsa kanal adıyla eşleştirme yedeği dener. Sağlayıcının kimlikleri uyuşmuyorsa program saati görünmeyebilir.

### G. Özel HTTP başlıkları

Yalnızca sağlayıcı istiyorsa doldur:
- User-Agent: Kaynağın beklediği uygulama/tarayıcı bilgisi.
- Referer: Sağlayıcının istediği yönlendiren adres.
- Özel başlıklar: Her satırda Başlık-Adı: Değer.
- Zaman aşımı: Bağlantı yanıtı için bekleme süresi.

Şifre veya oturum anahtarı gibi gizli verileri herkese açık URL'ye eklemekten kaçın.

## 24. IPTV oynatıcı kullanımı

### TV kumandası
- OK/Enter veya yön tuşu oynatıcı bilgi/panel katmanını açıp kapatır.
- Panel açıkken Canlı TV, Filmler, Diziler ve Bölümler gibi mevcut içerik türleri arasında geçiş yapılabilir.
- Kanal şeridinde başka bir kanala gidip OK/Enter ile seç.
- BACK önce görünür paneli kapatır; tekrar BACK oynatıcıdan çıkar.

### Mobil dokunma
- Video alanına dokunarak kontrol panelini göster/gizle.
- Video alanında sola/sağa kaydırarak listede başka kanal/içerik seç.
- Paneldeki yatay kanal listesi üzerinden de doğrudan seçim yap.

### Oynatıcı araçları
Kaynağın sunduğu akış türüne göre:
- Ses seviyesi ve sessize alma
- Ses dili/iz seçimi
- Altyazı izi seçimi
- Görüntü kalitesi/çözünürlük seçimi
- Uyku zamanlayıcısı
- Favoriye ekleme
- Kanal ve içerik listesi

Görüntü kalitesi seçeneği her yayında bulunmaz. Yayın tek bir görüntü izi sağlıyorsa kalite seçenekleri sınırlı olur.

### Akış türleri
M3U8 uzantılı yayınlar HLS, MPD uzantılı yayınlar DASH olarak ele alınır. Uzantısız URL'lerde uygulama MIME başlığı/manifest yanıtı üzerinden türü algılamaya çalışır. URL bir HTML hata sayfası döndürüyorsa oynatıcı yayın başlatamaz.

### YouTube adresleri
YouTube watch, youtu.be, live, shorts ve embed adresleri desteklenen durumda YouTube IFrame oynatıcıya yönlendirilir. Bu oynatma YouTube IFrame API, internet erişimi, bölge/yaş kısıtları ve videonun kullanılabilirliğine bağlıdır. DRM, ücretli erişim veya bölge kısıtlamaları aşılmaz.

### IPTV sorunlarını ayırma
- Kaynak yüklenmiyorsa URL, HTTP yanıtı, yönlendirme, User-Agent ve Referer gereksinimini kontrol et.
- Kaynak açıldı ama içerik yoksa liste formatında kanal/başlık ve geçerli yayın URL'si bulunmalı.
- Kanal listede ama video başlamıyorsa liste adresi ile gerçek medya akış adresini ayır.
- Sadece siyah ekran varsa URL'nin HLS/DASH/MP4 gibi oynatılabilir veri döndürdüğünü ve sağlayıcının erişime izin verdiğini doğrula.
- EPG boşsa XMLTV adresini ve kanal kimliği eşleşmesini kontrol et.

**Bu sürümün sınırı:** IPTV oynatıcı canlı yayın ve VOD/bölüm izlemeye odaklıdır. Bu el kitabı DVR kayıt motoru, zaman kaydırmalı TV kaydı veya yayın sağlayıcılığı vaat etmez.

## 25. Kumanda profilleri ve tuş eşleme

Ayarlar → Kumanda.

### Kumanda profili
Cihaz modeline uygun profili seç. Kaynakta Android TV/Google TV, Xiaomi Mi Box S, Amazon Fire TV, Samsung, LG, Hiremco ve Arçelik/Beko gibi profiller tanımlıdır. Fiziksel tuş düzeni model ve nesle göre değişebilir; profil görseli tuş yerleşimini anlamaya yardımcı olur.

### Yeni tuş tanı
1. Yeni tuş tanı satırını seç.
2. Kumandadaki tanınmasını istediğin fiziksel tuşa bas.
3. HayalOS'un yakaladığı keycode'u kontrol et.
4. Tuşu kaydet.
5. Aynı tuş için istediğin eylemi belirle.

### Basış türleri
Desteklenen tuşlarda:
- Kısa basma
- Uzun basma
- Çift basma
- Üç kez basma

eylemleri ayrı ayrı atanabilir.

### İki tuş kombinasyonu
İki fiziksel tuşa aynı anda basıldığında çalışacak ayrı bir komut tanımlanabilir. Tuşlardan biri sistem tarafından tüketiliyorsa kombinasyon yakalanamayabilir.

### Tuş testi
Tuş test ekranını aç. Fiziksel tuşa basınca gösterilen keycode/scancode bilgisini kontrol et. Kumanda çalışmıyorsa önce test ekranında Android'in tuşu HayalOS'a iletip iletmediğini doğrula.

## 26. Profiller, ebeveyn PIN'i ve gizlilik

Ayarlar → Profiller ve güvenlik → Profiller ve ebeveyn PIN'i.

### Ana kullanıcı
Tüm uygulamalara erişim sağlar.

### Çocuk profili
1. Ebeveyn PIN'i oluştur.
2. Çocuk profilini seç.
3. İzin verilecek uygulamaları belirle.
4. İzin listesinde olmayan uygulamaların çocuk görünümünde gösterilmediğini kontrol et.
5. İzin listesini değiştirmek için ebeveyn PIN doğrulamasını tamamla.

### Misafir profili
Misafir profili kişisel medya ve son uygulama geçmişini gizler; misafir oturumunda kullanılan uygulamalar kişisel geçmişe kalıcı olarak yazılmaz.

### PIN güvenliği
Ebeveyn PIN'i 4–8 haneli olarak belirlenir. PIN düz metin biçiminde saklanmaz; PBKDF2 tabanlı özet ve salt kullanılır. PIN özeti ve tuzu JSON yedeğine eklenmez.

PIN unutulursa uygulama içindeki korumalı değişiklikler engellenebilir. Yedek dosyasının PIN'i geri getireceği varsayılmamalıdır.

## 27. Bildirimler ve izinler

Ayarlar → İzinler → İzin ve erişim merkezi.

### Bildirim izni
Android 13 ve üzeri cihazlarda HayalOS bildirim gösterebilmek için istenir. İlk uygulama açılışında istenebilir.

### Bildirim erişimi
Başka uygulamaların bildirimlerini HayalOS içinde okuyabilmek için Android'in özel Bildirim Erişimi ayarından ayrıca açılır. Bu izin, HayalOS'un kendi bildirim gönderme izniyle aynı değildir.

### Erişilebilirlik hizmetleri
Sistem uygulama değiştirici veya Fire TV Home yönlendirme gibi özel davranışlar için ayrı erişilebilirlik hizmeti gerekir. Kullanmadığın erişilebilirlik hizmetini etkinleştirme.

### Konum
Hava durumu veya en yakın şehir seçimi için gerektiğinde istenir. Konum izni vermeden şehir elle seçilebilir.

### Medya/dosya
Android dosya seçici üzerinden playlist, yedek ve duvar kâğıdı seçimi yapılır. Android 13+ medya izinleri cihaz sürümüne göre ayrı sunulabilir.

### TV içerik listesi izni
Android TV uygulamalarının yayınladığı program/öneri kartlarını okuyabilmek için READ_TV_LISTINGS izni istenebilir. İzin verilmezse ana ekranda TV uygulamalarından gelen içerik rafı boş kalabilir.

### Android 13+ “Kısıtlı ayar” uyarısı
Bazı dışarıdan yüklenen APK'larda Android özel erişim ekranını kısıtlayabilir. HayalOS İzin ve Erişim Merkezi, kullanıcı ayar ekranına döndüğünde izin durumunu yeniden kontrol eder ve gerekiyorsa kısıtlı ayar adımlarını gösterir. Android güvenlik engelini otomatik atlamaz; sistem ekranında kullanıcı onayı gerekir.

## 28. Wallpaper Center

Ayarlar → Görünüm → Duvar kâğıdı.

1. Wallpaper Center ekranını aç.
2. Kategori şeridinden bir kategori seç.
3. Wikimedia Commons görsellerinin yüklenmesini bekle.
4. Görsel kartına basarak seç.
5. Seçili arka plan önizlemesini kontrol et.
6. Kendi fotoğrafını kullanmak için cihaz galerisi/dosya seçiciyi aç.
7. Ana ekrana dönüp duvar kâğıdını kontrol et.

Görseller internetten yüklenir. Ağ yoksa tekrar dene. Wikimedia Commons öğelerinde lisans/kaynak atfı görsel kaydına bağlı olabilir; telif/lisans koşulları orijinal dosya sayfasından kontrol edilmelidir.

## 29. Icon Studio

Ayarlar → Uygulamalar → Icon Studio.

1. Icon Studio'yu aç.
2. Uygulama arama alanına uygulama adını yaz.
3. İlgili uygulamayı seç.
4. Özel görsel seçimini yap.
5. Simge eşleştirmesini kaydet.
6. Ana ekrandaki ve uygulama listesindeki simge görünümünü kontrol et.

Android içerik URI izinleri nedeniyle özel simge görseli başka cihaza taşındığında yeniden seçilmek zorunda kalabilir.

## 30. Performance Lab

Ayarlar → Sistem → Performance Lab veya Kontrol Merkezi → RAM ve performans.

### Bellek göstergeleri
- Sistem RAM yüzdesi ve kullanılabilir bellek
- Launcher heap kullanılan/en yüksek bellek
- Süreç belleği PSS
- Düşük RAM cihazı durumu
- Önbellekteki uygulama kartı sayısı

### Açılış ölçümleri
- İlk uygulamalar görünene kadar geçen süre
- Tüm uygulamalar yüklenene kadar geçen süre
- Ana ekran hazır olma süresi
- Son uygulama listesi yeniden yükleme süresi

Bu değerler gerçek çalışma zamanı ölçümleridir; cihaz, Android sürümü, soğuk/sıcak başlangıç ve arka plan yüküne göre değişir.

### Performans profili
- Normal profil: daha sık sistem/medya yenilemesi ve standart animasyon/efekt deneyimi.
- Performans Tasarrufu: animasyon, açılış animasyonu ve cam efektini azaltır; sistem durumu ve medya sorgularını daha seyrek yapar.

### Önbelleği temizleme
Önbelleği temizle ve yeniden yükle düğmesi uygulama kartı önbelleğini temizler ve uygulama listesini yeniden okur. Bu işlem yüklü Android uygulamalarını kaldırmaz.

### Rapor alma
Raporu dosyaya yaz düğmesi hayalos-perf-report.txt adlı tanılama raporu oluşturur. Destek isterken raporu paylaşmadan önce kişisel cihaz bilgilerini kontrol et.

## 31. TV / HDMI ve Secure ADB

Ayarlar → Profiller ve güvenlik → Cihaz güvenliği.

### TV / HDMI girişleri
Android TV Input Manager tarafından cihaza bildirilen HDMI girişleri listelenir. Bir girişi açmak cihazın TV giriş etkinliğini/kurulum ekranını başlatabilir. Android'in genel uygulamalara sunduğu API ve üretici ayrıcalıkları tüm TV'lerde aynı değildir; tüm cihazlarda sistem çapında kaynak değiştirme garantisi yoktur.

### Secure ADB
Secure ADB satırı mevcut ADB durumunu gösterir. Uygulamadan doğrudan aç/kapat işlemi için WRITE_SECURE_SETTINGS gibi sistem düzeyi yetki gerekebilir. Bu izin standart uygulama izni değildir; yetki yoksa HayalOS Android geliştirici seçeneklerine yönlendirir. Üretici politikası değişikliğe izin vermeyebilir.

## 32. Yedekleme ve geri yükleme

Ayarlar → Yedekleme.

### Yedek oluşturma
1. Ayarları dışa aktar düğmesini seç.
2. JSON dosyası için Android'in dosya oluşturma ekranında konum ve dosya adı belirle.
3. Kaydet.
4. Dosyanın oluştuğunu kontrol et.

### Yedeği geri yükleme
1. Yedekten geri yükle düğmesini seç.
2. Daha önce oluşturulmuş HayalOS JSON yedeğini seç.
3. Dosyanın okunmasını ve doğrulanmasını bekle.
4. Geri yükleme tamamlandığında uygulama ayarları yenilenebilir veya uygulamayı yeniden açman istenebilir.
5. Ana ekran, tema, dock, widget ve kaynak tercihlerini kontrol et.

### Güvenlik ve taşınabilirlik
Ebeveyn PIN özeti/tuzu yedeklenmez. Duvar kâğıdı ve özel ikon URI izinleri başka cihaza taşınmayabilir. Bazı katalog verileri hedef cihazda yeniden indirilir. Yedek, tüm yayın içeriklerini veya abonelik haklarını sağlamaz.

## 33. Güncelleme Merkezi

Ayarlar → Güncellemeler → Update Center.

### Güncelleme kontrolü
1. Update Center'ı aç.
2. Yüklü sürüm bilgisini kontrol et.
3. Güncellemeleri kontrol et düğmesine bas.
4. GitHub Release kontrolünün tamamlanmasını bekle.
5. Sürüm etiketi, yayın tarihi ve değişiklik notlarını incele.

### APK indirme ve yükleme
Yeni sürüm bulunursa APK'yı indir veya İndir ve güncelle düğmesini kullan. APK Android uygulama yükleyicisine aktarılır. Android güvenlik onayı ve gerekiyorsa bilinmeyen kaynak izni gerekir.

### Otomatik kontrol
Otomatik kontrol açıkken uygulama çevrimiçi olduğunda güncelleme denetimi planlanır. Android WorkManager zamanlamayı güç, ağ ve pil koşullarına göre düzenlediğinden bildirim tam dakikasında gelmeyebilir.

### Uzaktan içerik güncellemesi
Desteklenen içerik katalogları JSON manifest üzerinden kontrol edilir. İndirilen içerik dosyaları boyut, izinli kaynak ve SHA-256 özeti ile doğrulanır. Bu içerik mekanizması şu an Wallpaper Center kategori kataloğu için kullanılır. Çalıştırılabilir uygulama kodu APK güncellemesiyle değişir.

### Güncelleme kurulmazsa
- Debug APK'yı Release üzerine veya tersini kurmaya çalışmadığından emin ol.
- Önceki uygulama imzasıyla yeni APK imzası aynı mı kontrol et.
- Android sürümü ve cihaz depolama alanını kontrol et.
- Android paket yükleyicisinin hata metnini not et.

<figure>
  <img src="screenshots/guncelleme-merkezi.webp" alt="Kullanıcının gerçek HayalOS Güncelleme Merkezi ekranı">
</figure>

*Gerçek cihaz ekranı — kullanıcının paylaştığı HayalOS Güncelleme Merkezi.*

## 34. Veriler nerede saklanır?

HayalOS ayar ve kullanıcı verileri birden fazla Android saklama altyapısı kullanır:

- Preferences DataStore: genel ayarlar, tema bazlı tercihlerin bir kısmı ve eski ayar depolarından migration.
- Room: uygulama kullanım kayıtları ve akış önbelleği.
- SharedPreferences: bazı eski/özel modül tercihleri ve devam eden geriye dönük uyumluluk alanları.
- Android Keystore: Xtream kaynak kimlik bilgilerinin şifreleme anahtarı yönetimi.
- Android Document Provider: kullanıcının seçtiği playlist, JSON yedek ve görsel dosyaları için içerik URI erişimi.

**Tüm ayarlar tek depoya taşınmış değildir.** Bazı eski modüllerde SharedPreferences erişimi sürer; migration/geriye dönük uyumluluk devam etmektedir.

## 35. Sorun giderme

| Sorun | Yapılacak kontrol |
|---|---|
| HOME tuşu HayalOS'u açmıyor | Ayarlar → Sistem → Varsayılan ana ekran uygulaması seçimini tamamla |
| Ana ekran ilk açılışta boş görünüyor | Uygulama listesi yüklenmesini bekle; Performance Lab ölçümlerini kontrol et |
| Uygulama ikonları eksik | Android uygulama listesini yeniden yükle; uygulamanın başlatılabilir bir etkinliği var mı kontrol et |
| Kumanda tuşu çalışmıyor | Tuş test ekranında keycode görünüyor mu kontrol et |
| Uzun basma menüsü açılmıyor | Kumanda profilini, basış atamasını ve cihazın key repeat davranışını kontrol et |
| Uygulama kaldırılamıyor | Android sistem/üretici uygulamalar için kaldırmayı engelleyebilir |
| Widget boş | Modül açık mı, kart görünür mü, veri kaynağı ve izinler uygun mu kontrol et |
| Hava durumu yok | Yaşam modülü, hava widget'ı, şehir, internet erişimi |
| Haber/spor akışı yok | Modül etkin mi, RSS URL erişilebilir mi, yenileme aralığı mı bekleniyor |
| Ezan bildirimi yok | Şehir, bildirim izni, kesin alarm izni, pil kısıtlaması ve saat |
| Medya bilgisi yok | Bildirim erişimi ve kaynak MediaSession paylaşımı |
| Bildirim Merkezi boş | Bildirim erişimi özel izni açık mı kontrol et |
| IPTV kaynağı yüklenmiyor | URL, HTTP/HTTPS, yanıt türü, User-Agent/Referer, erişim hakkı |
| IPTV listesi var ama yayın başlamıyor | Kanal adresi gerçek medya akışı mı, sağlayıcı erişimi açık mı |
| EPG görünmüyor | XMLTV URL'si, tvg-id / kanal kimliği eşleşmesi |
| YouTube video açılmıyor | IFrame API erişimi, internet, bölge/yaş ve YouTube içerik koşulları |
| Wallpaper görselleri gelmiyor | İnternet bağlantısını kontrol et, tekrar dene |
| Güncelleme yüklenmiyor | APK imzası/kanalı, bilinmeyen kaynak izni, Android yükleyici mesajı |
| Secure ADB değişmiyor | WRITE_SECURE_SETTINGS ve üretici sistem politikası |
| HDMI girişi değişmiyor | Android TV Input Manager/üretici API desteği |

### Destek için ne göndermeli?

- Cihaz marka ve model
- Android/Google TV sürümü
- HayalOS uygulama sürümü
- Sorunun yaşandığı menünün adı
- Sorunu oluşturan tuşlar veya dokunma adımları
- Ekran görüntüsü ve varsa Performance Lab raporu

Parola, Xtream kullanıcı adı, abonelik bilgisi, özel playlist URL'si veya kişisel bildirim içeriği gibi gizli verileri herkese açık GitHub issue'larına ekleme.

## 36. Ekran galerisi ve görüntü açıklamaları

Bu bölümde yalnızca HayalOS uygulamasının gerçek ekran görüntüleri bulunur. Emülatör görüntüleri fiziksel televizyon fotoğrafı değildir; gerçek APK'nın Android TV profilli emülatörde çalışırken alınmış ekranlarıdır.

### Kullanıcının gerçek cihazından paylaşılan ekranlar

**IPTV / Canlı TV**

![HayalOS IPTV / Canlı TV gerçek ekranı](screenshots/iptv-canli-tv.webp)

Bu görüntü kullanıcı tarafından paylaşılan HayalOS Canlı TV/akış arayüzüdür.

**Güncelleme Merkezi**

![HayalOS Güncelleme Merkezi gerçek ekranı](screenshots/guncelleme-merkezi.webp)

Bu görüntü kullanıcı tarafından paylaşılan HayalOS Güncelleme Merkezi arayüzüdür.

### Android TV emülatöründe çekilen gerçek ekranlar

| Ekran | Dosya |
|---|---|
| Ana ekran | [05-ana-ekran.webp](screenshots/tv-emulator/05-ana-ekran.webp) |
| Kontrol Merkezi | [02-kontrol-merkezi.webp](screenshots/tv-emulator/02-kontrol-merkezi.webp) |
| Ayarlar kategorileri | [03-ayarlar-genel.webp](screenshots/tv-emulator/03-ayarlar-genel.webp) |
| Görünüm ayarları | [04-gorunum.webp](screenshots/tv-emulator/04-gorunum.webp) |
| Uygulama listesi | [07-uygulamalar.webp](screenshots/tv-emulator/07-uygulamalar.webp) |
| Favoriler | [36-favoriler.webp](screenshots/tv-emulator/36-favoriler.webp) |

[**Tüm otomatik çekim dosyalarını aç**](screenshots/tv-emulator/) · [Çekim envanteri](screenshots/tv-emulator/screenshots.json)

**Test ortamı notu:** Emülatörde kullanıcıya ait IPTV aboneliği, M3U listesi veya kişisel uygulama kataloğu bulunmaz. Favoriler ilk kurulumda boş olabilir. Bu nedenle ekranlar özelliklerin boş/temiz kurulum durumunu da gösterir; test için özel hesap veya kişisel kaynak eklenmemiştir.

---

## 37. Gizlilik, güvenlik ve kullanım sınırları

- IPTV abonelikleri, M3U URL'leri ve Xtream hesapları kullanıcı tarafından sağlanır.
- Erişim hakkın olmayan yayınları kullanma.
- Xtream kullanıcı adı/parolası ekran görüntüsü veya açık GitHub issue'sunda paylaşılmamalıdır.
- Bildirim erişimi ve erişilebilirlik hizmetleri güçlü izinlerdir; yalnızca kullandığın özelliğe ver.
- PIN özeti yedeğe eklenmez.
- HDMI değiştirme ve Secure ADB, üretici/system privilege kısıtlamalarına tabidir.
- YouTube gömülü oynatma YouTube politikalarına tabidir.
- Ağdan alınan hava, haber, spor, kur ve katalog verileri kaynak erişilebilirliğine bağlıdır.
- Android, üretici güncellemesi veya pil yönetimi uygulamanın çalışma koşullarını değiştirebilir.

---

## İlgili GitHub belgeleri

- [Özellikler ve Modüller Rehberi](OZELLIKLER-VE-MODULLER.md)
- [Kısa Kullanım Kılavuzu](KULLANIM-KILAVUZU.md)
- [Proje ana sayfası](../README.md)
- [Üçüncü taraf lisans ve bildirimleri](../THIRD_PARTY_NOTICES.md)
