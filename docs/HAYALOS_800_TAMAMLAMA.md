# HayalOS ayar kalitesi ve sadeleştirme

## Yeni ilke

HayalOS ayarlarında artık sayısal bir ayar hedefi yoktur. Sırf ayar sayısını artırmak için uygulama listelerini tek tek satırlara bölmek, aynı davranışı farklı adlarla çoğaltmak veya cihazda karşılığı olmayan seçenekler göstermek yasaktır.

Bir ayar yalnızca şu koşulları karşılıyorsa tutulur:

- Kullanıcı açısından açık ve gerçek bir ihtiyacı çözer.
- HayalOS içinde gerçekten uygulanır veya Android'in ilgili sistem ekranına doğru biçimde yönlendirir.
- Açıklaması yaptığı işlemi doğru anlatır.
- TV kumandası ve mobil kullanımda erişilebilir.
- Başka bir ayarla gereksiz biçimde aynı işi yapmaz.

## 2026-12-06 — Gereksiz ayarların kaldırılması

- Çocuk profili bölümünden 100 uygulamayı tek tek engelleyen gereksiz liste kaldırıldı. Bunun yerine temel kullanım senaryolarını kapsayan 12 kategori engeli bırakıldı.
- Bildirimler bölümünden 100 uygulamaya ayrı ayrı HayalOS bildirimi susturma satırı kaldırıldı. Bildirim merkezi, ekran üstü kartı, süre, simge, önizleme, konum, saydamlık ve Android bildirim izinleri gibi genel ve anlamlı kontroller korundu.
- Uygulama bazlı çocuk engelleme kataloğu ve uygulama bazlı bildirim susturma kodu kaldırıldı; kullanılmayan yardımcı metotlar temizlendi.
- Eski kullanıcı verileri ve diğer profil/izin tercihleri korunur. Kaldırılan özelliklere ait eski kayıtlar artık okunmaz; yeni sürümde arayüzde seçenek olarak sunulmaz.
- Bu temizlikle 200 tekrarlı uygulama satırı kaldırıldı; çocuk profili kategori seçenekleri 24'ten 12'ye indirildi.
- Kaynak commit'leri:
  - `9e9c54d04001bfcfa4c199b11b64a3350930da2a`
  - `d27d26b3ab659d29ab626479ff37f13d4bc43f83`
  - `97e2a505c9e92c71506ad02d75071a706eb94243`
- GitHub Actions derlemesi son kontrol sırasında çalışıyordu; başarılı APK sonucu henüz doğrulanmadı.

## Korunacak temel ayar alanları

- Görünüm ve tema
- Ana ekran düzeni ve uygulama sıralaması
- Widget görünürlüğü, boyutu ve yerleşimi
- Uygulama gizleme, favoriler ve dock yönetimi
- Çocuk/misafir profili, PIN ve güvenlik
- Kumanda eşleme ve desteklenen tuş profilleri
- Ses profilleri ve medya kontrolleri
- Bildirim merkezi ve bildirim kartı görünümü
- Gerekli izinler, güncelleme, yedekleme ve sistem bağlantıları
- IPTV oynatma, ses/altyazı tercihleri ve oyun ayarları

## Bundan sonraki denetim

1. Önce son GitHub Actions derlemesini doğrula; hata varsa yeni özellik eklemeden düzelt.
2. Her ayarın gerçek kod yolunu, kalıcı kayıt davranışını ve varsayılanını kontrol et.
3. Aynı işi yapan veya cihazda uygulanmayan ayarı kaldır ya da doğru sistem ekranına yönlendirdiğini açıkça belirt.
4. Kaldırılan seçeneklerin başka ekranlarda veya kodda kullanılmayan referanslarını temizle.
5. TV odak sırası, mobil taşma ve erişilebilirlik davranışını kontrol et.
6. Özellikleri sayıyla değil, işlev ve test sonucu ile raporla.

**Önemli:** 800 ayar hedefi iptal edilmiştir. Gereksiz ayar eklemek yerine az sayıda, anlaşılır, çalışan ve güvenilir ayar tercih edilir.


## 2026-12-06 — İkinci tekrar denetimi

- İzinler bölümünde zaten bulunan "Uygulama kullanım erişimi" ve "Diğer uygulamaların üzerinde gösterme" seçeneklerinin sistem bölümündeki tekrarları kaldırıldı.
- Oyun bölümündeki aynı Android Bluetooth ekranını açan ikinci oyun kolu kısayolu kaldırıldı; genel Bluetooth klavye/kumanda bağlantı seçeneği korundu.
- Kaynak commit: `b47b653a68752276291566554cd69fc0eda9df78`.
