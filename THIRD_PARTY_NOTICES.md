# Third-party notices

## Licence scope

The Apache License 2.0 in [`LICENSE`](LICENSE) covers this repository's source code and the author's own original works. Apache-2.0 has
no way to exclude a file, so the scope is stated here: **third-party material is not licensed by this repository.** It stays under its
creators' terms, listed below, and nothing in `LICENSE` grants a right to it.

Excluded because they are derived from third-party art whose creators allow use in this game but do not allow redistributing the
art itself ("Root Imp" and "Forest Tileset by Arcade Island", sections below). They may be used as part of this game and may not be
extracted, redistributed or sold on their own:

- `art/objects/enemy/boss.grid`, `assets/images/enemy/Boss.png` (from Root Imp)
- `art/parallax/forest/mid.grid`, `art/parallax/forest/floor.grid`, their exports under `art/parallax/forest/out/` and
  `assets/images/parallax/forest-mid.png`, `assets/images/parallax/forest-floor.png` (from Forest Tileset)

The list is the start of the licence audit of [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774), which also decides whether the creators are asked for permission, the art is
redrawn ([#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)) or the F-Droid anti-feature for non-free assets is accepted. Material under a free licence (Hero Knight 2, CC0; the
fonts, CC0 or OFL; pixelfx, MIT) is covered by its own licence, given below. The licence of the author's own art, music and sound is
decided in [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774). This scope note is the author's wording, not legal advice.

## Hero Knight 2 (CC0)

Edgard, the hero, is [Hero Knight 2 by LuizMelo](https://luizmelo.itch.io/hero-knight-2), recoloured to Edgard and completed with
the clips this game needs (D168, #706). The pack's sheets and its licence are kept unchanged in `art/hero/knight/source/`, and the
licence ships beside the game's sheets in `assets/images/hero/License.txt`. The pack is CC0; no credit is required, it is given here
because the hero is built on it. Its licence in full:

```
This pack - Hero Knight 2 Asset Pack is Creative Commons Zero (CC-0).
Can be used in commercial and non-commercial projects.
```

## Fonts: Quest Square and Nano Plus (CC0)

All game text is set in [Quest Square](https://fontpixel.com/en/fonts/quest-square/) by SpicyGame (`assets/fonts/QuestSquare.ttf`, baked
to `assets/fonts/generated/`); [Nano Plus](https://fontpixel.com/en/fonts/nano-plus/), by the same author, is kept in
`assets/fonts/NanoPlus.ttf` and is not used for text. The licence field of both pages, read on 2026-12-04, is CC0 1.0 Universal
(public domain dedication, commercial use allowed); credit is not required and is given here with thanks. These notes were added
by the playtest 3 triage ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771), which also replaces the font); a
replacement face gets its own entry.

## Liora Chip 10x12 (SIL Open Font License 1.1), chosen for all text

The author chose [Liora Chip 10x12](https://fontpixel.com/en/fonts/liora-chip-10x12/) by Liora Chen
([LioraChen09/LioraChip10x12](https://github.com/LioraChen09/LioraChip10x12)) as the one font of the whole game, 2026-12-04; the swap
from Quest Square is [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771) and the font is not in the build yet. Copyright (c) 2026, Liora Chen, with Reserved Font Name "Liora";
Copyright (c) 2026, The x8y12pxDenkiChip Project Authors (<https://github.com/hicchicc/x8y12pxDenkiChip>). Licensed under the SIL Open
Font License, Version 1.1 (<https://openfontlicense.org>). The OFL lets the font be embedded in an application and bundled, forbids selling
it by itself, and says a modified version, a format conversion included, must not use the Reserved Font Name: the baked game font files
get another name, and the licence text and these copyright lines ship with the font ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771)).

## Root Imp (colingx's own terms)

The forest boss's treant look takes [Root Imp - Animated 2D Enemy Asset by colingx](https://colingx.itch.io/root-imp-animated-enemy)
as its base (#699). The pack has no named licence; the "LICENSE" section of its page, read on 2026-11-30, allows use in personal and
commercial games and editing the artwork to fit the project. It does not allow reselling, redistributing or sharing the source
assets, or using them to train generative AI, so the original files are not kept in this repository. Credit is not required; it is
given here with thanks.

## Forest Tileset by Arcade Island (the author's own terms)

The dead branches and fallen trunks of the forest's mid layer and the mushrooms and sticks on its floors (D177) are adapted from
[Forest Tileset by Arcade Island](https://arcadeisland.itch.io/forest) (andres.notebook): shapes cut from the pack, recoloured to
this game's night palettes and relit. The pack has no named licence; its page, read on 2026-12-01, allows use in commercial
projects and using and modifying the assets as the project needs, and does not allow reselling the assets individually or
redistributing them as one's own creation. The original files are not kept in this repository. Credit is not required; it is
given here with thanks.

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
