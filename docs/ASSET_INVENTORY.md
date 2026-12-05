# Asset inventory and provenance

The inventory asked for by [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189) ("Replace third-party artwork with original
assets"). It lists every kind of asset in the repository, where it is used, who made it, the evidence, and what is done with it. The
licences and credits of material that stays are in [`THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md); this file is the map. It is written
from the repository and from the author's statements of 2026-12-05, not from a legal review, and it is not legal advice.

How to read it: **Shipped** means the file is in the game build (desktop, web or Android), **Source only** means it lives under `art/`,
`docs/` or `tools/` and is not packaged. "Author" is the project's author; "(author)" after a source means the author said so in chat on
the date given. A row is **open** when its source or its rights are not settled; there are none now (see "Open rows").

## Third-party material that stays

| Asset | Where used | Source and terms | Evidence | Disposition |
|---|---|---|---|---|
| The hero: `assets/images/hero/hero-left.png`, `hero-right.png`, `hero-ladder.png`, every frame | Shipped, the hero everywhere | Hero Knight 2 by LuizMelo, CC0, recoloured to Edgard and completed with clips this game drew (D168, #706) | The pack's sheets and licence are kept in `art/hero/knight/source/`, the licence ships in `assets/images/hero/License.txt`; `tools/hero_knight_recolour.py`, `tools/hero_knight_clips.py` | Kept on purpose (CC0); the author confirmed on 2026-12-05 that it stays as the one allowed third-party visual. |
| Text face `KimeriaChip` (`assets/fonts/generated/`) | Shipped, all text | Liora Chip 10x12 by Liora Chen, SIL OFL 1.1 | Licence text beside the TTF in `assets/fonts/`; `THIRD_PARTY_NOTICES.md` | Kept. |
| Portal, ripple and soft-glow effect designs (`PortalFx`, `RoomRippleFx`, `SoftGlowFx`) | Shipped, code only | Follow the designs of pixelfx and Sprite Fusion, MIT | No source copied (`THIRD_PARTY_NOTICES.md`) | Kept, credited. |

## Third-party material that is gone from the build

| Asset | Source (author, 2026-12-05 unless noted) | Retired by | Left in the build |
|---|---|---|---|
| `Tileset.png` and `Forest.tsx` (terrain, bare trees, grass tuft) | "Update File.zip" of MOMONGA's Metrovania pack | D112 (2026-11-20); the props `prop-90` to `prop-137` redrawn by hand in #831 | Nothing. The old sheet is in git history. |
| `hero/Player.png`, `hero/Look.png` | MOMONGA's pack (`Player_1.png`) | D79 (2026-11-16), a hand-drawn grid, drawn independently without tracing (author); then D168 | Nothing. |
| `Items.png` (coin, potions, bomb flasks) | MOMONGA's pack | The coin was redrawn as a hand-drawn grid (#350), the bomb replaced (D51, #233) | Nothing. The elixir cell was the last survivor; it was redrawn by hand in [#847](https://github.com/jlogicgames/edgard_in_kimeria/issues/847) (`art/ui/boss/elixir.grid`). |
| Earlier enemy sheets (the red mob, yellow mob and bat sheets that `Mobs.png`, `yellow_mob.png` and `Bat.png` replaced) | MOMONGA's pack, whose enemies were used before (author) | The hand-drawn grids of 2026-11-21 | Nothing: only the team's own enemies are in the build (author). |
| `Village_tileset.png` | Not recorded | Not in the build any more | Nothing, source never recorded. |
| `enemy/Boss.png`, `art/objects/enemy/boss.grid` | Seeded from colingx's Root Imp | Redrawn from scratch in #829 (D203) | Nothing. |
| `parallax/forest-mid.png`, `forest-floor.png` and their grids | Adapted from Forest Tileset by Arcade Island | Redrawn by hand in #830 | Nothing. |

## Original work, by group

All of these are hand-authored by the author, as text grids (`.grid`) exported exactly by a script, as pixel masters, or as synthesized
sound. The grid is the source; the PNG is its export.

| Group | Files | Source and evidence | Status |
|---|---|---|---|
| Forest terrain tiles | `art/terrain/forest/terrain.grid` to `assets/images/Tileset/ForestTerrain.png` | Hand-authored grid; props redrawn #831 | Own |
| Parallax scenery | `art/parallax/forest/*.grid` to `assets/images/parallax/` | Hand-authored grids (mid and floor redrawn #830) | Own |
| Decor | `art/objects/decor/*.grid` to `assets/images/objects/decor-*.png` | Hand-authored grids | Own |
| Forest traps, monsters, fairy, lever, gate, escalator top | `art/objects/forest-traps/`, `monster/`, `fairy/`, `lever.grid`, `wall-gate.grid`, `escalator.grid` and the `-pixel.png` masters under `art/objects/` | Hand-authored grids and masters (`art/objects/generation-prompts.md` says per sprite when no generator was used) | Own (author, 2026-12-05) |
| Forest boss | `art/objects/enemy/boss.grid` to `Boss.png` | Redrawn from scratch (#829, D203) | Own |
| Red mob, yellow mob, bat | `art/objects/enemy/red-mob.grid`, `yellow-mob.grid`, `bat.grid` to `Mobs.png`, `yellow_mob.png`, `Bat.png` | Hand-drawn grids of 2026-11-21 that replaced the earlier sheets | Own (author, 2026-12-05) |
| Touch buttons, boss bar, dialogue frame, intro book, app icon | `art/hud/touch/`, `art/ui/`, `art/icon/` | Hand-drawn grids exported by `tools/*_sprites.py` | Own (the boss elixir redrawn by hand, #847) |
| Loading-screen arms | `art/loading/loading-arms-master.png`, `tools/loading_arms.py` | The one procedural art script (D201) | Own |
| Sound effects, `intro.wav`, `exit_fanfare.wav` | `assets/audio/` | Synthesized by `tools/audio/generate_sounds.py` and `generate_music.py`; no samples (D-sound rules, `SOUND_DIRECTION.md`) | Own |
| Portraits `edgard.png`, `healer.png`; reference screenshots `docs/references/original-dos/` | `assets/images/portraits/`, `art/portraits/`, `docs/references/` | The characters and screenshots come from the DOS game of 1994, which is the author's own game (author, 2026-12-05; its title screen reads "Company MOTO", see [ORIGINAL_DOS.md](ORIGINAL_DOS.md)). The portraits are remasters of them made with the built-in image generator (`art/portraits/generation-prompts.md`); the screenshots are source only | Own |
| Menu music | `assets/audio/main_menu.mp3` | Written by the author for the earlier versions of the game (author, 2026-12-05) | Own; the licence of the author's own music is decided in [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774) |
| Generated sprites: HUD `coin.png`, `fireball.png`; world torch, stone, fireball (`art/hud/`, `art/objects/generation-prompts.md`) | `assets/images/HUD/`, `assets/images/objects/` | Made with the built-in image generator, with the old `Items.png` (MOMONGA's pack) as a style or identity reference; the coin keeps the old four-colour palette (#350). The author's statement (2026-12-05): drawn by the team, the old sheet was only inspiration, not a source | Own |
| Lift sheets `objects/GreyOn.png`, `GreyOff.png` | Shipped, read by `Escalator` | Drawn by the team (author, 2026-12-05), as are the platforms and the escalators | Own |
| Kimeria arms (the shield) `art/heraldry/kimeria-arms.png` | Source only; the shipped arms are `assets/images/ui/kimeria-arms.png` and the loading-screen arms | Drawn by the team (author, 2026-12-05) | Own |
| Text, localization, shaders | `assets/localization/`, `assets/shaders/` | The author's own text and code, ported from the earlier versions | Own |

## Open rows

None. The last one, the boss elixir icon, was a pixel copy of the green potion cell of the old `Items.png` (MOMONGA's pack). It was redrawn by
hand (the author's decision of 2026-12-05) in [#847](https://github.com/jlogicgames/edgard_in_kimeria/issues/847) as `art/ui/boss/elixir.grid` (16 x 16, 12 colours, binary alpha) and
exported to `assets/images/ui/boss/elixir.png`; nothing of the pack's pixels remains in the shipped game. The new look is drawn, not yet accepted by
the author; it is judged in the running game under #847.

Every other row was settled by the author's statements of 2026-12-05, recorded above. [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)
stays open for the review of the running game and the author's decision on its schematic-blocks box.
