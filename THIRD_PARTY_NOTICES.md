# Third-party notices

## Licence scope

One licence covers everything this repository owns: the Apache License 2.0 in [`LICENSE`](LICENSE) covers the source code and all the author's own works (art, music, sound, text, maps, data files, shaders, tools and their output, documentation). Apache-2.0 has no way to exclude a file, so the scope is stated here: **third-party material is not licensed by this
repository.** It stays under its creators' terms, listed below, and nothing in `LICENSE` grants a right to it.

No path is excluded at the moment. Two paths were once on the exclusion list because they were derived from third-party art whose
creators allow use in this game but do not allow redistributing the art itself, and both were redrawn from scratch:

- The forest boss (`art/objects/enemy/boss.grid`, `assets/images/enemy/Boss.png`) was redrawn in 2026-12
  ([#829](https://github.com/jlogicgames/edgard_in_kimeria/issues/829), D203) and is the author's own original work, so the pack it was
  first seeded from is no longer used and no longer credited.
- The forest's mid layer and floor decor (`art/parallax/forest/mid.grid`, `floor.grid`, their exports under `art/parallax/forest/out/` and
  `assets/images/parallax/forest-mid.png`, `forest-floor.png`) were derived from "Forest Tileset by Arcade Island" and were redrawn by hand
  with new silhouettes ([#830](https://github.com/jlogicgames/edgard_in_kimeria/issues/830)); see the Forest Tileset section below.

The licence audit of [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774) was completed on 2026-12-06 with the author's statements. Material under a free licence (the
font, OFL; pixelfx, MIT; the libraries below) is covered by its own licence, given in this file. The hero is not in that list: it is a work derived from a CC0 pack and is the author's work under Apache-2.0 (see the Hero Knight 2 section). Every asset group, with its source and what was done with it, is in [`docs/ASSET_INVENTORY.md`](docs/ASSET_INVENTORY.md).

The author's own art, music and sound are under the same Apache License 2.0 as the code, not under a Creative Commons licence (author, 2026-12-06; [D207](docs/DECISIONS.md#d207-licence-of-the-authors-own-art-music-and-sound-apache-20-not-cc0-774-2026-12-06)): the sprites, tiles, parallax scenery, portraits, icons and the loading-screen arms, the sound effects and jingles, `assets/audio/intro.wav`, the menu music `assets/audio/main_menu.mp3` (written by the author) and the material that comes from the DOS game of 1994 (its characters and reference screenshots).

The 1994 credits ([`docs/ORIGINAL_DOS.md`](docs/ORIGINAL_DOS.md)) name three people (programmer, artist and music), and the copyright line reads "Company MOTO". The author spoke in person with each of the other two credited people, and each gave oral consent to the transfer of copyright and related rights (author, 2026-12-06): oral consent of each co-author, given to the author in person; there is no written document. Author's statement (2026-12-06): the company had no rights in the game, only the authors did; "Company MOTO" on the credits screen was a label for the authors. MOTO Ltd. existed in 1994; its director never claimed copyright or related rights in the game; the director is deceased, the company no longer exists and no heirs are known. With that consent, the rights in the DOS game's material are held by the author alone. Some images were made with an image generator (`assets/images/portraits/`, the coin, torch, stone and fireball); the inventory and D207 give the author's position on them. This scope note is the author's wording, not legal advice.

## Hero Knight 2 (CC0): the pack the hero is derived from

Edgard, the hero, is a work derived from [Hero Knight 2 by LuizMelo](https://luizmelo.itch.io/hero-knight-2), a pack released under CC0, recoloured to Edgard and completed with
the clips this game needs (D168, #706; `tools/hero_knight_recolour.py`, `tools/hero_knight_clips.py`). It was not redrawn from scratch. CC0 imposes no condition on using, changing or redistributing the pack (no credit and no copy of the licence are needed), so the derived hero, that is the recolour and the clips and frames the author made, is the author's work under the Apache License 2.0 like everything else this repository owns, and the pack's own pixels stay in the public domain. The pack's sheets and its licence file are kept unchanged in `art/hero/knight/source/`, and the licence file ships beside the game's sheets in `assets/images/hero/License.txt`; the pack and its author are named here as a courtesy, not an obligation. The licence file of the pack reads, in full:

```
This pack - Hero Knight 2 Asset Pack is Creative Commons Zero (CC-0).
Can be used in commercial and non-commercial projects.
```

## Liora Chip 10x12 (SIL Open Font License 1.1): the font of all text

All game text is set in [Liora Chip 10x12](https://fontpixel.com/en/fonts/liora-chip-10x12/) by Liora Chen
([LioraChen09/LioraChip10x12](https://github.com/LioraChen09/LioraChip10x12)), chosen by the author on 2026-12-04 to replace Quest Square and
Nano Plus ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771)). The release read is `LioraChip10x12_261101.ttf`, kept unmodified in
`assets/fonts/` with the licence text beside it (`assets/fonts/LioraChip10x12-OFL.md`); the game draws the bitmap files baked from it at 12 and 24 px,
`assets/fonts/generated/KimeriaChip-12` and `-24` (`./gradlew lwjgl3:bakeFonts`).

Copyright (c) 2026, Liora Chen (<https://github.com/LioraChen09>), with Reserved Font Name "Liora".
Copyright (c) 2026, The x8y12pxDenkiChip Project Authors (<https://github.com/hicchicc/x8y12pxDenkiChip>).
Licensed under the SIL Open Font License, Version 1.1 (<https://openfontlicense.org>). The OFL lets the font be embedded in an application and
bundled, forbids selling it by itself, and says a modified version, a format conversion included, must not use the Reserved Font Name: the baked
files are named KimeriaChip for that reason, and the licence text and the copyright lines ship with the font. The baker sets only the line height
(15 px at 12) and keeps every glyph as drawn.

The earlier fonts, [Quest Square](https://fontpixel.com/en/fonts/quest-square/) and [Nano Plus](https://fontpixel.com/en/fonts/nano-plus/) by
SpicyGame (CC0 1.0 Universal, read on 2026-12-04), are no longer in the build; their files were removed with the swap.

## Forest Tileset by Arcade Island (the author's own terms)

The forest's first mid-layer dead wood (D177) and floor mushrooms and sticks were adapted from
[Forest Tileset by Arcade Island](https://arcadeisland.itch.io/forest) (andres.notebook). The pack has no named licence; its page, read on 2026-12-01,
allows use in commercial projects and using and modifying the assets as the project needs, and does not allow reselling the assets
individually or redistributing them as one's own creation. The original files were never kept in this repository. On 2026-12-05 the
author chose to redraw instead of asking the creator (#830): every adapted piece (`floor.grid`'s mushrooms and sticks, the dead boughs,
twigs, stubs and the two fallen trunks of `mid.grid`) was drawn from scratch with new silhouettes, so nothing derived from the pack
remains in the repository. Credit is not required; the pack is named here with thanks for the first shapes.

## Metrovania Style 2D platformer barbarian character assets by MOMONGA (former source, redrawn)

The retired third-party `Tileset.png` (deleted with D112, #236) came from the "Update File.zip" of MOMONGA's
[Metrovania Style 2D platformer barbarian character assets](https://momongaa.itch.io/metrovania-style-2d-platform-game-asset)
(source given by the author, 2026-12-05; the archive itself has not been opened to confirm the tile pixels). What was taken from it:
the bare trees and a small grass tuft, copied pixel for pixel, recoloured, into `art/terrain/forest/terrain.grid` as the pieces
`prop-90` to `prop-137` (tile ids 90 to 137 of the terrain sheet), which the forest maps still place. They were redrawn by hand for
this game on 2026-12-05 ([#831](https://github.com/jlogicgames/edgard_in_kimeria/issues/831), part of
[#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)); `assets/images/Tileset/ForestTerrain.png` no longer carries
a pixel of the pack in those tiles. The pack's old `Items.png` and `Player.png` were also used: the hero sheet was retired in D79, the coin redrawn (#350), and the elixir icon (`assets/images/ui/boss/elixir.png`) was redrawn by hand in [#847](https://github.com/jlogicgames/edgard_in_kimeria/issues/847), so nothing of the pack's pixels remains in the shipped game ([docs/ASSET_INVENTORY.md](docs/ASSET_INVENTORY.md)). The notice stays because git history still holds the old sheets.

The pack's page, read on 2026-12-05, states two licences that disagree. Its metadata field says Creative Commons Zero v1.0. The
author's own text allows free and commercial use and modification, forbids reselling or redistributing the assets on their own and
forbids their use in AI creations; credit is not required. The stricter reading was followed: the pack's own files are not kept in
this repository, and the redraw removes the pack's pixels from the shipped game. Credit is not required; it is given here with
thanks.

## pixelfx (MIT) and Sprite Fusion (MIT)

The room-exit portal (`PortalFx`, #552), the room-change ripple (`RoomRippleFx`, #553) and the soft pickup and fairy lights (`SoftGlowFx`,
#544) take the behaviour of effects from [patch-gg/pixelfx](https://github.com/patch-gg/pixelfx) (`src/fx/arcane/portal.js`,
`src/fx/water/ripples.js`, and the light of `src/fx/arcane/arcane-orb.js` and `src/fx/holy/halo.js`). The code in this repository is written for this game on its own
particle system (`KimeriaParticleSystem`); no source of pixelfx is copied, and the numbers are this game's own. The effects are credited
here because they follow its designs. pixelfx's `NOTICE.md` adds that `arcane/portal` adapts the dithered light ramp and the streaked,
knotted disc texture of Sprite Fusion's open-source black hole
(<https://www.spritefusion.com/pixel-art-vfx/black-hole>), Copyright (c) 2026 Hugo Duprez, MIT License.

The licence of pixelfx, which covers Sprite Fusion's part, is kept here in full:

```
MIT License

Copyright (c) 2026 Patch
Copyright (c) 2026 Hugo Duprez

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
```

Add every later effect taken from pixelfx (#396) to the list at the top of this section.


## Runtime dependencies and tooling

Versions are read from the Gradle files (`gradle.properties`, `core/`, `lwjgl3/`, `web/` and `android/build.gradle.kts`); there is no version catalogue. None of these is copied
into the repository; they are fetched from Maven repositories at build time and keep their own licences.

Shipped in the game:

| Dependency | Version | Licence | Where |
|---|---|---|---|
| libGDX (`gdx`, the lwjgl3 and android backends, `gdx-platform` natives) | 1.14.2 | Apache-2.0 | every build |
| LWJGL 3 (`org.lwjgl:*`, transitive of the lwjgl3 backend; the build pins it to a newer release for macOS) | 3.4.3 | BSD-3-Clause | desktop |
| OpenAL Soft, loaded as `libopenal` from the `lwjgl-openal` natives jars (not from `gdx-platform`, whose natives hold only `libgdx*`) | as packaged by LWJGL 3.4.3 | LGPL-2.0-or-later, dynamically linked (a shared library the user can replace) | desktop only |
| JLayer (`com.badlogicgames.jlayer:jlayer`, libGDX's MP3 decoder for `main_menu.mp3`) | 1.0.1-gdx | LGPL-2.1, a separate jar | desktop only |
| gdx-controllers (`core`, `desktop`, `android`) | 2.2.4 | Apache-2.0 | desktop, Android (core also web) |
| Jamepad (`com.badlogicgames.jamepad:jamepad`, pulled by `gdx-controllers-desktop` 2.2.4; Java wrapper and SDL2 gamepad natives) | 2.26.5.0 | Apache-2.0 (the libGDX fork), zlib (the original by W. Hartman and the SDL2 natives) | desktop only |
| gdx-controllers-web (gdx-teavm) | 1.6.2 | Apache-2.0 | web |
| TeaVM and gdx-teavm (compiler and runtime embedded in the web build) | gdx-teavm 1.6.2 | Apache-2.0 | web |
| `androidx.core:core` | 1.17.0 | Apache-2.0 | Android |
| `com.android.tools:desugar_jdk_libs` (core library desugaring) | 2.1.5 | GPL-2.0 with the Classpath Exception | Android |

The LWJGL natives jars also carry GLFW (zlib) and stb (MIT or public domain). The LWJGL BSD-3-Clause notice is reproduced below.

```
Copyright (c) 2012-present Lightweight Java Game Library
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are
met:

- Redistributions of source code must retain the above copyright
  notice, this list of conditions and the following disclaimer.

- Redistributions in binary form must reproduce the above copyright
  notice, this list of conditions and the following disclaimer in the
  documentation and/or other materials provided with the distribution.

- Neither the name Lightweight Java Game Library nor the names of
  its contributors may be used to endorse or promote products derived
  from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
"AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
(INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
```

Build and test only, not shipped: the Android Gradle plugin (`com.android.application` 9.5.3, Apache-2.0); the `org.beryx.runtime` plugin (2.0.1, Apache-2.0), which builds the desktop
installers; the libGDX headless backend (`gdx-backend-headless` 1.14.2, Apache-2.0), used only by the tests (`core`) and the font baker (`lwjgl3`); `gdx-freetype`, `gdx-freetype-platform` and `gdx-tools` (1.14.2), the font baker of `./gradlew lwjgl3:bakeFonts`: `gdx-tools` is Apache-2.0, and FreeType inside the `gdx-freetype-platform` natives is FTL or GPLv2 (the user's choice), a development tool here whose code is not in the game (the baked bitmap fonts carry no FreeType code);
JUnit 5 (5.10.2) and its platform launcher (1.10.2), EPL-2.0, tests only (`core` and `web`); ASM (`asm-commons` and `asm-analysis` 9.9.1 with the `asm` and `asm-tree` they bring, BSD-3-Clause), tests only (`core`: `testsupport.BrowserFloats`; `web`: `asm` alone, in `WebWiringTest`); the web module's tests also run `backend-web` and TeaVM's `teavm-jso-apis`, listed above, on the JVM; the Gradle wrapper jar (Gradle 9.7.1, Apache-2.0).

## Vendored agent skills

`.agents/skills/libgdx-*` (six libGDX reference skills for coding agents) are copied from [kyu-n/gdx-claude-skills](https://github.com/kyu-n/gdx-claude-skills) (MIT, pinned commit
`0887af2`, adapted for this project). The licence is kept in [`.agents/skills/LICENSE-gdx-claude-skills`](.agents/skills/LICENSE-gdx-claude-skills) and the provenance in
[`.agents/skills/SOURCE.md`](.agents/skills/SOURCE.md). They are documentation for coding agents and are not part of the game build.

## Reference only (nothing copied)

Two art references were looked at for proportion and shape and nothing was traced or copied (D162, [docs/DECISIONS.md](docs/DECISIONS.md#d162-a-tree-with-a-big-crown-on-every-forest-screen-635-2026-11-28)): the tree study of Slynyrd's Pixelblog 15, and the side-view tree set of hernandack
(OpenGameArt). Nothing was traced or copied from either; they are named here with thanks.
