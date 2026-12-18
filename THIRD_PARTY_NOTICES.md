# Third-party notices

## GPL-3.0 provider integration

HayalOS is distributed under the GNU General Public License v3. The Live TV JavaScript provider
runtime is adapted from NuvioTV (NuvioMedia contributors):
https://github.com/NuvioMedia/NuvioTV

The CloudStream compatibility integration uses the published CloudStream plugin API:
https://github.com/recloudstream/cloudstream

Adapted components and the combined HayalOS work are distributed under GPL-3.0. See [LICENSE](LICENSE).
Third-party providers are downloaded only after the user selects a repository; provider code is not
bundled into the HayalOS APK. Each provider remains the responsibility of its authors.

## QuickJS-KT

HayalOS uses QuickJS-KT Android to execute Nuvio-style JavaScript providers:
https://github.com/dokar3/quickjs-kt
The upstream library is separately licensed; retain its license notice with its distribution.

## TV Launcher theme model

HayalOS adapts the eight-background theme model and remote-first TV presentation patterns from
[OddOmens/TVLauncher](https://github.com/OddOmens/TVLauncher), which is licensed under the MIT License.
The HayalOS implementation is adapted for its existing Jetpack Compose architecture and does not
copy the upstream launcher application wholesale.

Copyright (c) 2026 TV Launcher contributors

MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## YouTube embedded player

HayalOS uses [android-youtube-player](https://github.com/PierfrancescoSoffritti/android-youtube-player)
(core 13.1.0), an MIT-licensed wrapper around YouTube's IFrame Player API.
Copyright (c) 2025 Pierfrancesco Soffritti.

MIT License: https://github.com/PierfrancescoSoffritti/android-youtube-player/blob/dev/LICENSE


## In-app retro emulation

HayalOS integrates [LibretroDroid](https://github.com/Swordfish90/LibretroDroid) 0.14.0, licensed under GPL-3.0. The optional game component is a separately signed APK; the launcher downloads Libretro core binaries only when users select games, from the official [Libretro buildbot](https://buildbot.libretro.com/nightly/android/latest/). The downloaded core projects have their own licenses and copyright notices; consult each upstream core repository before redistributing modified binaries or source. The supported core families are FCEUmm, Snes9x, Gambatte, mGBA, Genesis Plus GX, Stella, PCSX-ReARMed, Mupen64Plus-Next, PPSSPP, DeSmuME and FinalBurn Neo.

HayalOS does not include commercial ROMs or proprietary BIOS/firmware files. Users import their own legally obtained game files. LibretroDroid and each core retain their respective license obligations; the corresponding source code and license texts must be made available with distributed builds.


## Ready retro homebrew ROM catalog

The optional ready-to-import catalog downloads these freely distributable homebrew titles only after the user selects them:

- Sega Mega Drive titles (Tank Battle, Battle 4Tris, Pong, Snake Arena, Space Shooter, Breakout): https://github.com/monteslu/retro-homebrew-games — upstream project states MIT licensing and free distribution; release assets are from tag `build-26`.
- @rkanoid Modern (GBA): https://github.com/benoror/gbadev — modern recompile distributed under the repository's MIT license. Copyright (c) 2001-2026 Ben Orozco. The upstream MIT license and copyright notice are retained by attribution to the source repository.

No commercial game ROMs or proprietary BIOS files are bundled.

## Optional speech engine

The separate, user-installed speech component uses Apache-2.0 Vosk Android and its official Turkish model: https://github.com/alphacep/vosk-api and https://alphacephei.com/vosk/models. It also uses JNA under its upstream license: https://github.com/java-native-access/jna. These engines are no longer bundled in the base launcher APK.
