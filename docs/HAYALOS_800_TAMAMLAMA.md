# HayalOS ayar düzeni ve kalite denetimi

## Temel ilke

HayalOS için bir ayar adedi hedefi yoktur. Ayarlar sayıyı doldurmak için çoğaltılmaz. Her seçenek açık bir ihtiyaca karşılık gelmeli, gerçekten çalışmalı ve doğru kategoride bulunmalıdır.

## Korunan ayar alanları

- Görünüm, tema ve arayüz ölçeklendirme
- Ana ekran düzeni, uygulama sıralaması ve favoriler
- Widget görünürlüğü, boyutu ve yerleşimi
- Uygulama yönetimi ve dock
- Çocuk/misafir profili, izin listesi ve ebeveyn PIN'i
- Kumanda tuş eşleme ve desteklenen kumanda profilleri
- Ses profilleri ve medya davranışları
- Bildirim merkezi ve bildirim kartı görünümü
- İzinler, güncellemeler, yedekleme ve sistem kısayolları
- IPTV oynatma, ses/altyazı tercihleri ve oyun ayarları

## 2026-12-06 — Gereksiz seçeneklerin kaldırılması

- Çocuk profili içindeki 100 tekil uygulama engelleme satırı ve buna ait katalog/kod kaldırıldı.
- Çocuk profili kategori seçenekleri 24'ten 12 temel kategoriye indirildi. Kullanılmayan 12 kategori de koddan temizlendi.
- 100 uygulama bazlı bildirim susturma satırı ve buna ait servis kodu kaldırıldı.
- Bildirim merkezi, kart süresi, simge, metin önizlemesi, konum, saydamlık ve Android bildirim izinleri korundu.
- İzinler bölümünde zaten bulunan uygulama kullanım erişimi ve ekran üstü gösterim kısayollarının sistem bölümündeki tekrarları kaldırıldı.
- Oyun bölümünde aynı Android Bluetooth ekranını açan mükerrer oyun kolu satırı kaldırıldı; genel Bluetooth klavye/kumanda seçeneği korundu.
- Son denetimde Pages.kt içindeki sabit başlıklı ayar satırı sayısı 217'den 214'e düştü. Bu sayı kalite ölçütü değildir; dinamik satırlar dahil toplam ayar sayısı olarak kullanılmamalıdır.

## Kaynak değişiklikleri

- 9e9c54d — Tekil çocuk uygulama ve bildirim satırlarını kaldır
- d27d26b — Tekil uygulama engel kataloğunu kaldır
- 97e2a50 — Uygulama bazlı bildirim susturma kodunu kaldır
- b47b653 — Tekrarlanan sistem ve Bluetooth kısayollarını kaldır
- 3cf0d35 — Kullanılmayan çocuk profil kategorilerini temizle

## Ayar kabul kontrol listesi

Bir ayar tutulmadan önce:

1. Kullanıcının gerçek bir ihtiyacını karşılamalı.
2. Etkileşim, ayarın anlattığı sonucu gerçekten üretmeli.
3. Tercih kalıcı saklanmalı ve uygulama yeniden açıldığında doğru yüklenmeli.
4. TV kumandasıyla odaklanıp seçilebilmeli; mobilde taşma oluşturmamalı.
5. Aynı işlemi yapan başka bir ayar varsa birleştirilmeli.
6. Cihazın desteklemediği işlev, çalışıyormuş gibi sunulmamalı.
7. Derleme ve mümkün olan davranış testleri geçmeden tamamlandı olarak raporlanmamalı.

**Öncelik:** Daha az ama doğru çalışan ayar; çok sayıda tekrarlı veya etkisiz ayardan iyidir.
