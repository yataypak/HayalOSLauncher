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

## Kontroller

- Android TV kumandası: yön tuşları ve OK
- Gamepad: D-pad, analog ve standart oyun tuşları
- Telefon/tablet: dokunmatik oyun kontrolü için sonraki geliştirme aşaması
- Oyuncu sayısı ve performans, seçilen çekirdeğe ve cihaza bağlıdır.

Her cihaz her sistemi tam hızda çalıştıramayabilir. Özellikle PSP ve Nintendo DS gibi sistemlerde donanım performansı önemlidir.
