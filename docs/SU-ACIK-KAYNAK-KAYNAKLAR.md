# SU açık kaynak bileşenleri

## Jarvis Android Assistant — mimari esin kaynağı

- Kaynak: https://github.com/judejulius/jarvis
- Lisans: MIT
- Kullanım: SU için model sağlayıcısından bağımsız araç çağrısı yaklaşımı, hızlı yerel komut ile yapay zekâ görevlerini ayırma ve konuşma asistanı akışı referans alındı.
- Not: Jarvis'in ekran kontrolü, telefon erişilebilirlik servisi ve kullanıcı arayüzü HayalOS'a kopyalanmadı. SU, HayalOS'un mevcut uygulama listesi, IPTV kataloğu ve TV gezinme altyapısını kullanır.

## Vosk Android

- Kaynak: https://github.com/alphacep/vosk-api
- Android kitaplığı: `com.alphacephei:vosk-android:0.3.47`
- Lisans: Apache License 2.0
- Kullanım: Türkçe konuşma tanıma motoru.

## Türkçe Vosk küçük model

- Kaynak: https://alphacephei.com/vosk/models
- Model: `vosk-model-small-tr-0.3`
- Lisans: Apache License 2.0
- İndirme: SU ilk sesli kullanımında isteğe bağlı olarak cihazın uygulama alanına indirilir; APK içine gömülmez.

## Ollama

- Kaynak: https://github.com/ollama/ollama
- Lisans: MIT
- Kullanım: SU, ev/yerel ağdaki Ollama sunucusunun yerel `/api/chat` arayüzüne bağlanır. Modeli çalıştıran Ollama kullanıcının kendi bilgisayarında veya NAS cihazında bulunur; ücretli bulut API anahtarı kullanılmaz.
