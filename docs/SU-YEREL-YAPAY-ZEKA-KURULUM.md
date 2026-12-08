# SU — ücretsiz yerel yapay zekâ kurulumu

SU, ücretli API anahtarı kullanmadan Ollama üzerinden yerel bir dil modeline bağlanabilir. Model, evdeki bilgisayar/NAS üzerinde çalışır; HayalOS TV yalnızca aynı yerel ağ üzerinden istek gönderir.

## 1. Bilgisayara Ollama kur

Ollama'yı resmi sitesinden kur: https://ollama.com/

PowerShell'i açıp şu komutu çalıştır:

```powershell
ollama pull qwen3:4b
```

Bu model ilk kez indirilir. İndirme boyutu model sürümüne göre değişir. Bilgisayarın belleği yetersizse daha küçük bir Qwen3 modeli seçip SU ayarındaki model adını aynı şekilde değiştir.

## 2. Yerel ağ erişimini aç

Ollama'nın yalnızca bilgisayarın kendi içine dinlemesi yerine ev ağından erişilebilmesi gerekir. PowerShell'de Ollama'nın çalışan örneğini kapatıp şu şekilde başlat:

```powershell
$env:OLLAMA_HOST="0.0.0.0:11434"
ollama serve
```

Windows Güvenlik Duvarı sorarsa yalnızca **özel ağlarda** erişime izin ver. Modem/yönlendiricide 11434 portunu internete açma; port yönlendirme yapma.

Bilgisayarın yerel IPv4 adresini bulmak için:

```powershell
ipconfig
```

Örneğin IPv4 adresi `192.168.1.20` ise SU ekranındaki adres:

```
http://192.168.1.20:11434
```

## 3. HayalOS'ta bağlan

1. TV ve bilgisayarın aynı Wi-Fi/Ethernet ağına bağlı olduğundan emin ol.
2. HayalOS üst menüsünden **SU** bölümünü aç.
3. Sunucu adresine bilgisayarın yerel IP adresini yaz.
4. Model adına `qwen3:4b` yaz.
5. **Ollama bağlantısını test et** düğmesine bas.
6. Başarılı bağlantıdan sonra SU'ya yazılı veya sesli komut ver.

## Gizlilik ve ücret

- Ollama modeli kendi bilgisayarında çalışır; OpenAI/Gemini aboneliği veya API anahtarı gerekmez.
- SU istemcisi yalnızca özel ağ IP adreslerini ve localhost'u kabul eder.
- Ses tanıma, cihazın Android konuşma tanıma hizmetini kullanır; bu hizmetin çevrimdışı çalışması cihazdaki dil paketlerine bağlıdır.
- Bilgisayar kapalıysa veya Ollama çalışmıyorsa yerel yapay zekâ yanıt veremez. Temel uygulama/katalog eşleştirme komutları cihaz üzerinde çalışmaya devam eder.
- Yerel modelin yanıt kalitesi ve hızı bilgisayarın RAM/işlemci/GPU gücüne ve seçilen model boyutuna bağlıdır.
