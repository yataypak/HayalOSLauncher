# HayalOS Retro Oyun Merkezi

Retro oyunlar artık RedoX, Lemuroid veya PicoPlay gibi ayrı uygulamaları açmak yerine HayalOS içindeki Retro Oyun Kütüphanesi ve Libretro oynatıcısına yönlendirilir.

## Emülatör altyapısı

- LibretroDroid 0.14.0: GPL-3.0, https://github.com/Swordfish90/LibretroDroid
- FCEUmm: NES
- Snes9x: Super Nintendo
- Gambatte: Game Boy / Game Boy Color
- mGBA: Game Boy Advance
- Genesis Plus GX: Sega sistemleri
- Stella: Atari 2600
- PCSX-ReARMed: PlayStation
- Mupen64Plus-Next: Nintendo 64
- PPSSPP: PlayStation Portable
- DeSmuME: Nintendo DS
- FinalBurn Neo: Arcade

Android CI, Libretro'nun resmi Android buildbot dağıtımından ARM64 ve ARMv7 çekirdeklerini indirip APK içine yerleştirir. Her çekirdeğin kendi kaynak kodu ve lisansı geçerlidir; dağıtımda ilgili lisans metinleri ve kaynaklara erişim korunmalıdır.

## Oyun dosyaları ve hazır katalog

HayalOS ticari oyun ROM'ları veya özel BIOS dosyaları içermez. Hazır katalogda yalnızca dağıtım izni/lisansı doğrulanmış homebrew oyunlar bulunur:

- **Tank Battle, Battle 4Tris, Pong, Snake Arena, Space Shooter, Breakout** — monteslu/retro-homebrew-games, Sega Mega Drive ROM'ları; proje README'sinde MIT lisansı ve serbest dağıtım belirtilmiştir. İndirmeler `build-26` sürümünün yayın varlıklarından yapılır: https://github.com/monteslu/retro-homebrew-games/releases/tag/build-26
- **@rkanoid Modern** — Ben Orozco, Game Boy Advance; modern yeniden derleme ROM'u ve proje MIT lisansı: https://github.com/benoror/gbadev (ROM: `public/roms/@rkanoid MODERN - RECOMPILED.gba`). MIT lisans metni ve telif bildirimi kaynak depoda bulunur.

Katalogdaki oyunlar tek tek veya topluca indirilebilir; sistemine uygun Libretro çekirdeğiyle doğrudan açılır. Yeni oyunlar ancak ROM dosyası, doğrudan indirme adresi, sistem uyumluluğu ve dağıtım koşulları doğrulandıktan sonra eklenir. Herhangi bir ticari ROM'un "abandonware" olması tek başına dağıtım izni sayılmaz.

Kullanıcı ayrıca kendi yasal oyun dosyalarını dosya seçici ile kütüphaneye aktarabilir. PlayStation gibi bazı sistemlerde gerekli BIOS/firmware dosyaları kullanıcı tarafından sağlanmalıdır.

## Ücretsiz homebrew mağazası

Retro kütüphanesine Retrobrews'in sistem bazlı `gamelist.xml` kataloglarını okuyan çevrimiçi mağaza eklendi. Katalog oyun adı, geliştirici, yıl, oyuncu sayısı, açıklama ve ROM yolunu kaynaktan alır; ROM dosyasını seçilen sistemin Libretro çekirdeğiyle indirip doğrudan açar.

Desteklenen mağaza katalogları:
- Nintendo NES — `retrobrews/nes-games`
- Super Nintendo — `retrobrews/snes-games`
- Game Boy / Game Boy Color — `retrobrews/gbc-games`
- Game Boy Advance — `retrobrews/gba-games`
- Sega Mega Drive — `retrobrews/md-games`
- Sega Master System — `retrobrews/sms-games`
- Atari 2600 — `retrobrews/atari2600-games`

Kaynak: https://retrobrews.github.io/ ve https://github.com/retrobrews
Retrobrews, kataloğunda listelenen homebrew oyunların sahiplerinden paylaşım onayı alındığını belirtir. HayalOS yalnızca bu katalogda listelenen desteklenen dosya türlerini sunar; ticari oyunlar ve BIOS dosyaları eklenmez. Oyun başına geliştirici/yıl/oyuncu bilgisi mevcut olduğunda detay ekranında gösterilir.

ROM indirmeleri geçici `.part` dosyasına yapılır, boyut alt sınırı kontrol edilir ve yalnızca indirme tamamlandıktan sonra kütüphaneye taşınır. Katalogdaki her oyun için dosya biçimi ve sistem eşleştirmesi kullanılır; sistemler arası belirsiz uzantılar otomatik seçilmez.

## Kontroller

- Android TV kumandası: yön tuşları ve OK
- Gamepad: D-pad, analog ve standart oyun tuşları
- Telefon/tablet: dokunmatik oyun kontrolü için sonraki geliştirme aşaması
- Oyuncu sayısı ve performans, seçilen çekirdeğe ve cihaza bağlıdır.

Her cihaz her sistemi tam hızda çalıştıramayabilir. Özellikle PSP ve Nintendo DS gibi sistemlerde donanım performansı önemlidir.
