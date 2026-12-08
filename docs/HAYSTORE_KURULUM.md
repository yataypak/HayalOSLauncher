# HayStore sunucu kurulumu

HayStore Android TV istemcisi, açık kaynak **Dim145/fdroid-store** API'siyle çalışır. Bu sunucu; kullanıcı hesabı, uygulama kataloğu, APK yükleme, uygulama sahibi/yönetici yetkileri, yayın onayı, F-Droid depo indeksi ve isteğe bağlı ClamAV taraması sağlar.

## 1. Sunucuyu kur

Sunucu/VPS/NAS üzerinde Docker ve Docker Compose kurulu olmalıdır:

```bash
git clone https://github.com/Dim145/fdroid-store.git
cd fdroid-store
cp .env.example .env
```

`.env` dosyasında en az şu değerleri değiştir:

- `SECRET_KEY`: uzun ve rastgele gizli anahtar
- `INITIAL_ADMIN_EMAIL`: mağaza yöneticisi e-postası
- `INITIAL_ADMIN_PASSWORD`: güçlü yönetici parolası
- `PUBLIC_APP_URL`: HTTPS mağaza adresi
- `PUBLIC_API_URL`: HTTPS API adresi
- `PUBLIC_REPO_URL`: HTTPS F-Droid depo adresi

Üretimde HTTPS ters vekil (ör. Caddy, Traefik veya nginx) kullan. Varsayılan parolaları ve örnek gizli anahtarları kesinlikle bırakma.

```bash
docker compose up -d
```

İlk kurulumdan sonra mağaza web adresindeki `/admin/setup` ekranından depo imzalama anahtarını oluştur; ardından `/admin/apps` ve `/admin/repo` bölümlerini yapılandır.

## 2. HayalOS'a bağla

HayalOS'ta **HAYSTORE → Sunucu adresi** alanına mağazanın HTTPS kök adresini gir:

```
https://uygulamalar.ornek.com
```

API yolu istemci tarafından otomatik olarak `/api/v1` eklenerek çağrılır. Örneğin katalog isteği `/api/v1/apps` adresine gider.

## 3. Kullanıcıların uygulama paylaşması

1. HayStore içinden **Hesabım → Kayıt** bölümünden kullanıcı hesabı oluştur.
2. **Paylaş** sekmesinden uygulama adını ve kısa açıklamasını gir.
3. APK dosyasını seçip mağazaya gönder.
4. Sunucu APK manifestini okur, dosyayı doğrular ve yüklemeyi mağaza incelemesine alır.
5. Yönetici onayından sonra uygulama herkese açık katalogda görünür.

Kullanıcılar **Keşfet** bölümünden yayınlanmış uygulamaları arar, ayrıntılarını görür ve APK indirebilir. Android kurulum onayı cihazın kendi kurulum ekranında verilir.

## Kaynak proje ve API

- Sunucu: https://github.com/Dim145/fdroid-store
- API belgeleri (geliştirme ortamında): `/api/docs`
- Uygulama listeleme: `GET /api/v1/apps`
- Hesap açma/giriş: `POST /api/v1/auth/signup`, `POST /api/v1/auth/login`
- APK ile yeni uygulama gönderme: `POST /api/v1/apps/with-apk`

HayStore istemcisi sunucu adresi boşken mağaza verisi uydurmaz. Topluluk kataloğu, hesaplar ve APK paylaşımı için bu sunucunun internete açık ve HTTPS ile erişilebilir olması gerekir.
