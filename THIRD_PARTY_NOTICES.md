# Third-party notices

## Licence scope

The Apache License 2.0 in [`LICENSE`](LICENSE) covers this repository's source code and the author's own original works. Apache-2.0 has
no way to exclude a file, so the scope is stated here: **third-party material is not licensed by this repository.** It stays under its
creators' terms, listed below, and nothing in `LICENSE` grants a right to it.

No path is excluded at the moment. Two paths were once on the exclusion list because they were derived from third-party art whose
creators allow use in this game but do not allow redistributing the art itself, and both were redrawn from scratch:

- The forest boss (`art/objects/enemy/boss.grid`, `assets/images/enemy/Boss.png`) was redrawn in 2026-12
  ([#829](https://github.com/jlogicgames/edgard_in_kimeria/issues/829), D203) and is the author's own original work, so the pack it was
  first seeded from is no longer used and no longer credited.
- The forest's mid layer and floor decor (`art/parallax/forest/mid.grid`, `floor.grid`, their exports under `art/parallax/forest/out/` and
  `assets/images/parallax/forest-mid.png`, `forest-floor.png`) were derived from "Forest Tileset by Arcade Island" and were redrawn by hand
  with new silhouettes ([#830](https://github.com/jlogicgames/edgard_in_kimeria/issues/830)); see the Forest Tileset section below.

The list is the start of the licence audit of [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774), which also decides whether the creators are asked for permission, the art is
redrawn ([#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)) or the F-Droid anti-feature for non-free assets is accepted. Material under a free licence (Hero Knight 2, CC0; the
fonts, CC0 or OFL; pixelfx, MIT) is covered by its own licence, given below. The licence of the author's own art, music and sound is
decided in [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774). The menu music `assets/audio/main_menu.mp3` is the author's own, written for the earlier versions of the game (author, 2026-12-05); it is not third-party. Every asset group, with its source and what was done with it, is in [`docs/ASSET_INVENTORY.md`](docs/ASSET_INVENTORY.md). This scope note is the author's wording, not legal advice.

## Hero Knight 2 (CC0)

Edgard, the hero, is [Hero Knight 2 by LuizMelo](https://luizmelo.itch.io/hero-knight-2), recoloured to Edgard and completed with
the clips this game needs (D168, #706). The pack's sheets and its licence are kept unchanged in `art/hero/knight/source/`, and the
licence ships beside the game's sheets in `assets/images/hero/License.txt`. The pack is CC0; no credit is required, it is given here
because the hero is built on it. Its licence in full:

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
