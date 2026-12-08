# HayalOS — Referans Ana Ekran Tasarım Şartnamesi

**Durum:** Taslak / uygulama öncesi onay ve teknik kontrol  
**Referans:** Kullanıcının sağladığı 1536 × 864 px ekran görüntüsü  
**Temel sürüm:** Başarılı 1619 derlemesi — `abad9910506d0d203f7460dfd188f76e8022066a`  
**Çalışma dalı:** `work/1619-isteklerin-aktarimi`

> Bu belge, referans görselin ana ekran için bağlayıcı görsel hedefini tarif eder. Hedef yalnızca renk benzerliği değildir: menü ikonları, afişler, kartlar, widget'lar, raflar, kategori şeritleri, bölüm etiketleri, dock, uygulama ikonları, boşluklar ve odak durumları birlikte ele alınacaktır. Mevcut çalışan işlevler korunur; görsel hedefe ulaşmak için çalışan akışlar sebepsiz yere kaldırılmaz.

## 1. Tasarımın değişmez ilkeleri

1. Ana ekran tek sayfada ve tek bakışta bütün ana rafları gösterecek. Kullanıcı film/dizi/kanal raflarını görmek için ayrı sayfaya geçmek veya uzun dikey kaydırma yapmak zorunda kalmayacak.
2. Üst navigasyon yataydır. Ana sayfada sol taraftan açılan kalıcı bir yan menü kullanılmayacak.
3. Referanstaki koyu, sıcak siyah/füme zemin; yarı saydam füme üst kapsül; ince kenarlıklar; kontrollü altın vurgular ve renkli eğimli kategori etiketleri korunacak.
4. Film/dizi raf kartları dikey poster değil, geniş yatay sinematik görsel kartlardır (yaklaşık 1.9:1); hero afişi bundan da geniş ayrı bir banner'dır (yaklaşık 2.86:1). Kanal kutuları logo odaklıdır. Aynı görseli farklı içeriklere tekrar tekrar atamak kabul edilmeyecek.
5. Ekrandaki her etkileşim TV kumandasıyla erişilebilir olacak. Odak, seçili kategori ve basılı/aktif durumları görsel olarak ayırt edilecek.
6. Tasarım TV çözünürlüğüne göre ölçeklenecek; 1536 × 864 referans oranı temel alınacak. Daha küçük ekranlarda elemanlar orantılı sıkıştırılacak, bölümler kaybolmayacak.
7. Tema değiştirme, kaynak yönetimi, widget ayarları ve uygulama yönetimi gibi mevcut işlevler korunacak. Görsel referans, ana ekran yerleşiminin hedefidir; diğer ekranların temasını değiştirmek için gerekçe değildir.

## 2. Referans ekranın genel geometrisi

1536 × 864 referans görselinde yaklaşık yerleşim:

| Alan | Referanstaki yaklaşık konum / ölçü | Tasarım kuralı |
|---|---|---|
| Üst menü kapsülü | x≈50, y≈32, w≈1435, h≈70 | Ekran genişliğinin neredeyse tamamı; tek yatay sıra |
| Öne çıkan + devam et alanı | x≈63, y≈136, h≈153 | Sol afiş yaklaşık %31; sağ devam et yaklaşık %66 |
| Film rafı | y≈322–463 | Dikey bölüm etiketi + kategori şeridi + poster sırası |
| Dizi rafı | y≈486–627 | Film rafıyla aynı iskelet; kategori ve içerikler farklı |
| Kanal rafı | y≈650–790 | Dikey bölüm etiketi + kanal kategorileri + kanal kutuları |
| Alt dock | y≈808–850 | Ekranın alt ortasında, eğimli renkli uygulama kutuları |

Ölçüler ekran görüntüsünden yaklaşık okunmuştur; kodda dp değerlerine dönüştürülürken gerçek TV ekran yoğunluğu, güvenli alan ve kullanılabilir yükseklik ölçülmelidir. Sabit piksel değerleri doğrudan Android dp değeri gibi kullanılmayacaktır.

## 3. Üst navigasyon ve durum/widget şeridi

### 3.1 Dış kapsül
- Tek parça, uzun, yatay, kapsül biçimli ve yarı saydam koyu füme arka plan.
- İnce açık füme kenarlık; hafif gölge/ışık ayrımı.
- İç elemanlar aynı dikey merkez çizgisine oturur.
- Dış boşluklar ve öğeler arası aralıklar dengeli; öğeler sıkışıp üst üste binmez.

### 3.2 Sol marka ve ana navigasyon
Soldan sağa sıra:
1. HayalOS uygulama/marka simgesi ve küçük kapatma/geri benzeri dairesel kontrol (mevcut davranışı ayrıca doğrulanacak).
2. ANA — ev ikonu, aktif durumda altın ikon/yazı ve alt çizgi/ışık vurgusu.
3. CANLI TV — televizyon ikonu.
4. UYGULAMALAR — dört kare/uygulama ızgarası ikonu.
5. HayStore — mağaza çantası ikonu; turkuaz vurgulu.
6. OYUN — gamepad ikonu.
7. AYARLAR — dişli ikonu.
8. Arama kutusu — büyüteç + kısa “Arama…” metni.
9. Su Asistanı — ayrı, mavi/turkuaz parıltılı kapsül.

Navigasyon simgeleri aynı görsel ailede, tutarlı çizgi kalınlığı ve optik boyutta olmalı. Metinler küçük büyük harf, tek satır, ikonun altında hizalı. Aktif sayfa görseli belirgin olmalı; yalnızca renk değişimiyle sınırlı kalmamalı.

### 3.3 Sağ durum ve widget grubu
Su Asistanı sonrasında aynı üst şerit içinde:
- 5 günlük mini hava durumu: gün kısaltması, hava ikonu ve sıcaklık.
- Altın/döviz bilgi kutusu: sembol/ad ve değer; referansta “Altın” ve örnek fiyat görünür.
- Namaz vakti kutusu: hilal ikonu, sıradaki vakit ve saat.
- Dijital saat kutusu.
- Wi-Fi, Bluetooth, ses ve bildirim ikonları.

Bu küçük kutular bağımsız widget gibi çalışmalı; yalnızca resim/dekor olmamalı. Tıklanınca ilgili bilgi/panel açılmalı. Wi-Fi/Bluetooth/ses/bildirim kontrolleri için mevcut Android izinleri ve cihaz API kısıtları incelenerek doğru sistem paneli veya uygulama içi hızlı ayarlar açılmalı; desteklenmeyen cihaz kontrolü varmış gibi gösterilmemeli.

## 4. Öne çıkan afiş ve “İzlemeye Devam Et” alanı

Bu alanın görsel hiyerarşisi çok belirgindir: solda tek büyük, sinematik yatay hero afiş; sağında ise daha dar yükseklikte değil, aynı genel yüksekliği paylaşan 3 sütun × 2 satır devam kartları bulunur. Hero afiş ile devam kartları aynı kart şablonu değildir.

### 4.1 Sol büyük hero afiş — ayrı tasarım
- Görselde yaklaşık x=64–502, y=136–289 aralığında; yaklaşık 438 × 153 px. En-boy oranı yaklaşık 2.86:1. Bu, klasik dikey film posteri değildir; geniş yatay sinematik vitrin/banner afişidir.
- Kartın tamamı tek bir geniş görsel kompozisyonudur. Görsel sağ tarafa doğru karakterleri/ana sahneyi taşır; sol tarafta koyu, metin okunabilirliği sağlayan bir alan/karartma bulunur. Sol metin alanı ayrı bir kutu gibi sertçe ayrılmaz; arka plan görseline yumuşak gradyanla karışır.
- Büyük beyaz içerik başlığı sol üst-orta bölgede yer alır (örnekte “Inside Out 2”).
- Başlığın altında daha küçük ve düşük kontrastlı tür/kaynak satırı bulunur (örnekte “Tüm filmler • Ağ”).
- Sol alt tarafta küçük, yuvarlatılmış koyu “İzle” düğmesi ve oynat üçgeni vardır.
- Alt orta bölümde sayfalama noktaları bulunur; seçili sayfa kısa, beyaz, yatay kapsül; diğer sayfalar küçük gri dairelerdir.
- Sağ alt bölümde sol/sağ okları ve “1 / 15” sayacı bulunur. Sayfalama kontrolleri afişin içine gömülüdür; dışarıda ayrı navigasyon şeridi değildir.
- Kartın köşeleri yaklaşık 14–16 px hissinde yuvarlatılmıştır; ince mavi/füme kontur ve hafif dış parıltı vardır.
- Hero görseli kendi oranını koruyarak crop/fill edilir; başlık, düğme ve sayfalama görselin üst katmanlarıdır. Afiş metinleri görselin içine yakılmış tek bir bitmap olmak zorunda değildir; uygulama katmanları olarak erişilebilir olmalıdır.
- Afiş değişimi otomatik olabilir; kumanda odağı afişteyken veya kullanıcı etkileşimdeyken otomatik geçiş durmalıdır. Sol/sağ tuşları sayfayı değiştirir; OK/İzle içeriği açar.

### 4.2 Sağ “İzlemeye Devam Et” — altı yatay mini kart
- Başlık, devam alanının sol üstünde; hero afişin sağında yer alır.
- Altında tam 3 sütun × 2 satır olmak üzere 6 yatay kart bulunur.
- Her kart yaklaşık 300 × 57 px hissindedir; hero afişten daha ince ve yataydır.
- Kartın solunda yaklaşık 80 × 42 px boyutunda küçük yatay bölüm/film karesi bulunur. Bu küçük görsel kartın yaklaşık dörtte birini kaplar.
- Sağında bölüm/sezon kodu ve içerik adı üst satırda; “Devam et” veya bölüm bilgisi gibi daha küçük yardımcı metin alt satırda yer alır.
- Kartın alt kısmında ince, yatay izleme ilerleme çizgisi vardır; dolu kısım izleme oranını gösterir.
- Koyu füme yüzey, ince açık füme kontur ve yaklaşık 10 px yuvarlatılmış köşeler kullanılır.
- Altı kartın aralıkları eşit; 3 sütun aynı genişlikte, iki satır aynı yüksekliktedir.
- Veri yoksa aynı geometriyi koruyan boş durum görünür; alanın yüksekliği çökmez.
- Kumanda odağı kartlar arasında soldan sağa, satır satır ilerler; OK kaldığı yerden oynatır.

### 4.3 Hero ile devam kartlarının ilişkisi
- Hero solda yaklaşık alanın üçte birini, devam bölümü sağda yaklaşık üçte ikisini kullanır.
- İki alanın üst ve alt sınırları aynı hizaya yakın olmalıdır; devam kartlarının iki satırı hero afişin yüksekliğini dengeler.
- Hero afişi film rafındaki küçük yatay kartlarla aynı boyutta veya aynı şablonda yapılmayacaktır. Hero ayrı bir vitrin bileşenidir.

## 5. Film, dizi ve kanal rafları

Üç raf aynı temel şablonu kullanır; içerik, kategori listesi ve kart tipi farklıdır. Her raf kendi yatay içerik listesine sahip olur. Bir rafın kaydırılması diğer rafların konumunu değiştirmez.

### 5.1 Sol dikey bölüm etiketi
- Her rafın en solunda dar, uzun, koyu füme dikey kapsül.
- İçinde bölüm adı 90 derece döndürülmüş dikey metin: FİLMLER, DİZİLER, KANALLAR.
- Bölüm adına göre vurgu rengi: filmde sıcak altın/sarı, dizide turkuaz, kanalda sıcak turuncu.
- İnce çerçeve, hafif iç çizgi/ışık; köşeler hafif yuvarlatılmış.
- Etiketin genişliği tüm raflarda aynı; metin kesilmez.

### 5.2 Kategori şeridi
- Dikey bölüm etiketinin sağında, posterlerin hemen üstünde tek yatay sıra.
- Etiketler görseldeki gibi sağa yatık/eğimli uçlu paralelkenar formunda; aralarında çok az boşluk.
- Her kategori ayrı canlı renkte; metin beyaz, kalın ve ortalı.
- “Tümü” seçeneği altın/sarı ve seçili durumuyla kolay anlaşılır.
- Kategori listesi tek satırda yatay kaydırılır; satır yüksekliği sabit kalır.
- Film örnekleri: Tümü, Aksiyon, Macera, Komedi, Dram, Romantik, Gerilim, Korku, Bilim Kurgu, Fantastik, Polisiye, Suç, Savaş.
- Dizi örnekleri: Tümü, Aksiyon, Dram, Komedi, Romantik, Suç, Polisiye, Gerilim, Korku, Bilim Kurgu, Fantastik.
- Kanal örnekleri: Tümü, Ulusal, Haber, Spor, Belgesel, Sinema, Dizi, Çocuk, Müzik, Eğlence, Yaşam.
- Kategori metadatası bulunmayan içerik yanlış kategoriye tahminle yerleştirilmemeli; Tümü altında gösterilmeli.

### 5.3 Film ve dizi poster kartları
- Referansta tek sıra yatay poster/kapak kartları; kartların yatay genişliği ve yüksekliği sabit.
- Kart yaklaşık 204 × 105 px oranında geniş yatay görseldir (yaklaşık 1.94:1); dikey poster değildir. Görsel tüm kartı kaplar; alt kısımda yumuşak siyah gradyan üzerinde başlık ve kısa durum (“Devam et” vb.) görünür.
- Film ve dizi kartlarında geniş yatay görsel oranı ve yazı yerleşimi tutarlı; içerik görseli dikey poster biçiminde zorlanmaz.
- Köşeler yaklaşık 8–10 px hissinde yuvarlatılmış; ince koyu kenar ve seçiliyken açık/altın odak çizgisi.
- Afişler birbirinden farklı ve doğru içeriğe ait olmalı. Poster URL’si yoksa yanlış poster göstermemeli; nötr placeholder kullanmalı.
- Kart OK ile ilgili film/dizi/uygulama oynatıcısını açmalı. Uzun basma mevcut uygulama menüsü davranışıyla çakışmamalı.

### 5.4 Kanal kartları
- Film/dizi kartlarıyla aynı raf yüksekliği ve hizalama mantığı.
- Kartlarda kanal logosu büyük ve merkezde; koyu veya logoya uygun zemin; alt kısımda kanal adı.
- Referanstaki örnek gibi beyaz/renkli logo alanları, TRT 1, ATV, Show TV, Kanal D, Star TV, TV8 benzeri kanal marka görselleri.
- Logo en-boy oranı bozulmadan sığdırılır; film posteri gibi zorla kırpılmaz.
- Sol tarafta “DÜZENLE” kutusu bulunur; kumandayla açılıp kanal seçimi, sıralama ve görünürlük düzenlenebilir.
- Kanal kartı OK ile doğru canlı TV kanalını açar.

## 6. Alt uygulama dock'u

- Alt orta bölgede yatay, ortalanmış tek sıra.
- Her uygulama ikonu ayrı eğimli/paralelkenar taban üzerinde; referanstaki gibi kırmızı, bordo, mavi, turkuaz, lacivert, mor ve altın tonları.
- İkon/logolar ortalanmış, okunaklı ve orijinal oranında.
- Sıra kullanıcının seçtiği/sabitlenmiş uygulamalardan oluşur; referans örneğinde YouTube, Netflix, Prime Video, Play Store, IPTV, internet/tarayıcı, medya/oynatıcı ve TÜMÜ.
- “TÜMÜ” ayrı son kutu; uygulama çekmecesini açar.
- Dock alt kenara yakın, ana rafın kanal kartlarını örtmeyecek yükseklikte ve içerikten ayrılmış.
- Odaklanan kutu büyüme/ışık/çerçeve ile görünür; yatay D-pad gezinmesi çalışır.
- Kullanıcı ayarlarında dock sırası/uygulamaları değiştirilebilir; varsayılan görsel sıra referans düzenini takip eder.

## 7. Renk, yüzey, tipografi ve görsel kalite

- Genel zemin: siyaha yakın koyu füme; hafif sıcak kahverengi/amber atmosferik ışık olabilir ancak içerik okunurluğunu azaltamaz.
- Üst kapsül ve kart yüzeyleri: yarı saydam koyu füme; ince açık gri/füme kenar.
- Altın vurgu: aktif Ana, seçili Tümü, odak çizgisi ve küçük ayırıcılar.
- Kategori şeritleri: yüksek doygunluklu fakat yazı kontrastını koruyan farklı renkler.
- Başlıklar: kompakt, kalın, açık gri/beyaz; yardımcı metinler daha küçük ve daha düşük kontrastlı ama okunabilir.
- Görsel üzerine yazı geldiğinde alt gradyan zorunlu; metin görselin karmaşık kısmında kaybolmamalı.
- Gölge, blur ve parlama ölçülü kullanılmalı; düşük güçlü TV cihazlarında gereksiz ağır blur/animasyon yapılmamalı.

## 8. TV kumandası, odak ve etkileşim şartları

- Üst menü, widget kutuları, afiş, devam kartları, kategori şeritleri, posterler, kanal düzenleme ve dock tek tek odaklanabilir olmalı.
- D-pad yönleri mantıklı bir odak sırası izlemeli; görünür olmayan bir elemana odak kaçmamalı.
- Raflar yatay kaydırılmalı; kategori şeritlerinde sağ/sol kategori değiştirir.
- Ana sayfada yukarı/aşağı hareket bölümler arasında geçiş yapar; raf içinde yatay hareket kartları dolaşır.
- OK açar/seçer; Back açık paneli kapatır veya önceki ekrana döner.
- Odaklı kartın sınırı/arka planı net biçimde değişir; odak yalnızca çok hafif renk farkına bırakılmaz.
- Otomatik poster kaydırma, kullanıcı kumandayla etkileşirken durur ve odak başka yere taşınmaz.
- Dokunmatik kullanım varsa aynı hedefler dokunma ile de çalışır; TV kumandası öncelikli tasarım davranışı korunur.

## 9. Ölçekleme, performans ve veri kuralları

- 16:9 TV ekranlarında referans yerleşimi temel alınır. Ekran yüksekliği/eni değiştiğinde üst kapsül, hero, üç raf ve dock tek ekran kompozisyonunu koruyacak şekilde yeniden ölçeklenir.
- Çok dar ekranlarda önce metin ve aralıklar kontrollü küçültülür; dikey menü veya farklı ana ekran tasarımıyla değiştirilmez.
- Posterler ve kanal logoları görünür alana geldikçe yüklenir; ana ekran açılışında bütün görsellerin decode edilmesi beklenmez.
- Görsel önbelleği, içerik kimliğiyle eşleştirilir; yanlış içerik görseli eşleştirilmez.
- Veri gelmediğinde raf iskeleti korunur, anlaşılır boş durum gösterilir; uygulama çökmez.
- Hava durumu/altın/namaz gibi widget'lar hata durumunda ana ekranı kilitlemez.
- Animasyonlar kısa ve hafif; başlangıçta tüm animasyonların bitmesi beklenmeden ekran kullanılabilir olmalı.

## 10. Mevcut kodla eşleştirme ve uygulanacak alanlar

1619 tabanından oluşturulan çalışma dalında ana ekranın ilgili parçaları zaten mevcuttur. Bu nedenle sıfırdan ikinci bir ana ekran yazmak yerine mevcut bileşenler referansa göre iyileştirilecektir.

| Tasarım parçası | Mevcut kod alanı | Uygulama yönü |
|---|---|---|
| Ana ekran kabuğu ve yatay üst menü | `TvHome.kt` → `MosaicTvHome` | Referans ölçüleri, sıralama, ikon/metin hizası ve durum widget'ları |
| Hero + devam et + rafları birleştiren içerik | `TvHome.kt` → `MosaicMediaPanels` | Hero oranı, başlık/oklar/noktalar, 3×2 devam kartları ve tek ekran yüksekliği |
| Dikey raf başlıkları, kategori şeritleri ve posterler | `TvHome.kt` → `MosaicContentShelf`, `HayalCategoryRibbonShape` | Dikey etiket oranı, kategori yüksekliği, poster oranı, metin ve aralık |
| Raf ayırıcı | `TvHome.kt` → `MosaicShelfDivider` | İnce, sade ve raf başlığıyla uyumlu ayırıcı |
| Üst hava durumu/saat/sistem widget'ları | `TvHome.kt` → `CompactStatusStrip`; `Widgets.kt` → `TopInfoBar`, `StatusIcons` | Referanstaki kompakt kapsüller ve doğru tıklama davranışları |
| Alt yatay dock | `Widgets.kt` → `DockBar`, `ReferenceDockTile` | Eğimli renkli ikon kutuları, doğru uygulama ikonları ve tek sıra |
| Dikey dock alternatifi | `Widgets.kt` → `DockRail` | Referans ana ekranında varsayılan olarak kullanılmayacak; kullanıcı tercihi varsa ayrı seçenek olarak korunacak |
| Widget ekleme/düzenleme | `StudioHome.kt` → `WidgetEditDialog`, `WidgetAddDialog`, `StudioWidget` | Ana ekran üst widget'larıyla veri/ayar bağlantısı ve kumanda erişimi |
| Canlı kanal kaynağı ve oynatıcı | `Iptv.kt` | Ana sayfadaki kanal kartı doğru kaynak/kanal kimliğini açmalı; mevcut kaynak/oynatıcı ekranının tasarımı izinsiz değiştirilmemeli |

### 10.1 İlk kod incelemesinde görülen mevcut durum
- `MosaicTvHome` zaten yatay üst menü, içerik alanı ve alt yatay dock için ana kabuk görevi görüyor.
- `MosaicMediaPanels` içinde sol öne çıkan kart ve sağda 3 × 2 devam et alanı bulunuyor.
- Film, dizi ve kanal rafları `MosaicContentShelf` üzerinden üretiliyor; kategori şeritleri ve dikey bölüm başlıkları mevcut.
- `DockBar` ve `ReferenceDockTile` uygulama dock'u için mevcut.
- Widget düzenleme bileşenleri `StudioHome.kt` içinde; üst durum bileşenleri `TvHome.kt` ve `Widgets.kt` içinde.
- Mevcut yapı referansın iskeletine yakın; asıl iş, ölçü/boşluk/ikon/poster/kanal logosu/odak davranışlarını görsele göre tutarlı hâle getirmek ve tüm bileşenleri aynı ekrana sığdırmaktır.

## 11. Uygulama sırası ve kontrol kapıları

1. **Ölçü ve yerleşim:** 1536 × 864 referansında üst menü, hero, raflar ve dock aynı ekranda görünür.
2. **Üst menü ve widget'lar:** ikonlar, metinler, hava durumu, finans, namaz, saat ve sistem kısayolları doğru hizalanır ve çalışır.
3. **Hero ve devam et:** gerçek afiş, sayfalama, 3 × 2 kart, bölüm bilgisi ve ilerleme görünümü tamamlanır.
4. **Film/dizi rafları:** kategori şeritleri, dikey başlıklar, doğru posterler, başlık gradyanı ve odak tamamlanır.
5. **Kanal rafı:** logo kartları, düzenle kutusu, kategori filtresi ve doğru kanala geçiş tamamlanır.
6. **Dock ve uygulama ikonları:** eğimli kutular, doğru logolar, sıralama ve odak tamamlanır.
7. **Widget editörü ve kişiselleştirme:** ekle/düzenle/taşı/boyutlandır/kaydet davranışları TV kumandasıyla test edilir.
8. **Performans ve uyumluluk:** ilk açılış, düşük donanım, farklı 16:9 çözünürlükler ve uzun süreli kullanım kontrol edilir.

Her aşamada ayrı derleme ve kontrol yapılır. Bir aşama derlenmeden sonraki aşamanın büyük değişiklikleri eklenmez. Hata varsa önce son sağlam adım korunur ve yalnızca hatalı değişiklik düzeltilir.

## 12. Tamamlanma kabul kriterleri

- [ ] Ana ekranda kalıcı sol yan menü yok; üst yatay menü referansla aynı sırada.
- [ ] Üst kapsülde bütün ikonlar, arama, Su Asistanı ve durum widget'ları tek satırda.
- [ ] Hero afişi solda; devam et 3 sütun × 2 satır sağda.
- [ ] Film, dizi ve kanal rafları aynı anda tek ekranda.
- [ ] Her rafın solunda dikey başlık ve üstünde eğimli renkli kategori şeridi.
- [ ] Film/dizi kartları doğru içeriklere ait yatay kapak/sahne görselleriyle; kanal kartları doğru logolarla.
- [ ] Alt dock tek sıra, yatay, eğimli ve renkli uygulama ikonlarıyla.
- [ ] Bütün görünür öğeler TV kumandasıyla odaklanabilir ve kullanılabilir.
- [ ] Odak/aktif/boş/yükleniyor durumları tutarlı.
- [ ] 1536 × 864 referans oranında ana raflar için dikey kaydırma gerekmiyor.
- [ ] Mevcut tema seçimi, widget ayarları, canlı TV kaynakları ve uygulama açma akışları bozulmuyor.
- [ ] Debug APK derlemesi başarılı; cihazda açılış ve kumanda testi tamamlanmış.

## 13. Referans dışına çıkılmayacak noktalar

- Ana sayfayı sol menülü düzene çevirmek.
- Film/dizi/kanal raflarını ayrı sekmelere taşımak.
- Kategori şeritlerini standart dikdörtgen butonlara çevirmek.
- Dikey bölüm etiketlerini kaldırmak.
- Alt dock'u dikey kenar çubuğuna dönüştürmek.
- Referanstaki poster/kanal ayrımını tek tip karta çevirmek.
- Üst widget'ları ana menüden koparıp ayrı satıra taşımak.
- Tasarımın yerine başka bir tema veya genel Android TV şablonu koymak.

---
**Not:** Bu belge, kullanıcının yüklediği ekran görüntüsünden çıkarılan görsel hedef ve 1619 tabanındaki mevcut bileşenlerin kod incelemesine dayalı uygulama planıdır. Görseldeki örnek film/kanal isimleri ve fiyat/saat değerleri yerleşim örneğidir; uygulamada kullanıcının gerçek kaynakları ve cihaz verileri gösterilir.
