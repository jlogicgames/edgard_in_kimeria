# Asset inventory and provenance

The inventory asked for by [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189) ("Replace third-party artwork with original
assets"). It lists every kind of asset in the repository, where it is used, who made it, the evidence, and what is done with it. The
licences and credits of material that stays are in [`THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md); this file is the map. It is written
from the repository and from the author's statements of 2026-12-05 and 2026-12-06, not from a legal review, and it is not legal advice.

How to read it: **Shipped** means the file is in the game build (desktop, web or Android), **Source only** means it lives under `art/`,
`docs/` or `tools/` and is not packaged. "Author" is the project's author; "(author)" after a source means the author said so in chat on
the date given. A row is **open** when its source or its rights are not settled; there are none now (see "Open rows"). "Own, Apache-2.0" marks everything the author made (or the DOS-era co-authors did, see the portraits row): art, music, sound, text, maps, data files, shaders, tool output, previews and review screenshots. One licence covers it and the code (author, 2026-12-06, D207).

## Third-party material that stays

| Asset | Where used | Source and terms | Evidence | Disposition |
|---|---|---|---|---|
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

All of these are hand-authored by the author (the hero row is derived from a CC0 pack), as text grids (`.grid`) exported exactly by a script, as pixel masters, or as synthesized
sound. The grid is the source; the PNG is its export.

| Group | Files | Source and evidence | Status |
|---|---|---|---|
| The hero (derived from a CC0 pack): `assets/images/hero/hero-left.png`, `hero-right.png`, `hero-ladder.png`, every frame | Shipped, the hero everywhere | Hero Knight 2 by LuizMelo, CC0, recoloured to Edgard and completed with clips this game drew (D168, #706); not redrawn from scratch. CC0 imposes no condition, so the derived hero is the author's work under Apache-2.0 and the pack's own pixels stay in the public domain (author, 2026-12-06). Evidence: the pack's sheets and licence are kept in `art/hero/knight/source/`, the licence ships in `assets/images/hero/License.txt` (a courtesy credit, not an obligation); `tools/hero_knight_recolour.py`, `tools/hero_knight_clips.py`. The author confirmed on 2026-12-05 that the pack stays (then recorded as the one allowed third-party visual) | Own (derived), Apache-2.0 |
| Swamp ground, foreground and floor decor | `art/terrain/swamp/terrain.grid` to `assets/images/Tileset/SwampTerrain.png`; `art/parallax/swamp/{fg,floor}.grid` to `assets/images/parallax/swamp-*.png` | Hand-authored grids; the ground is drawn anew, the foreground, the floor decor, the bush (`art/objects/decor/swamp-bush.grid`), the back rocks and three deep-soil and rock-fill tiles are the Forest's in the Swamp's palette ([#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781), on no map yet) | Own, Apache-2.0 |
| Forest terrain tiles | `art/terrain/forest/terrain.grid` to `assets/images/Tileset/ForestTerrain.png` | Hand-authored grid; props redrawn #831 | Own, Apache-2.0 |
| Parallax scenery | `art/parallax/{forest,shared}/*.grid` and `art/parallax/swamp/plants.grid` to `assets/images/parallax/` | Hand-authored grids (mid and floor redrawn #830; Swamp water plants typed in `swamp/plants/`, #781, on no map yet) | Own, Apache-2.0 |
| Swamp trees and mossy boughs | `art/parallax/swamp/trees/masters/*.png` to `art/parallax/swamp/{haze,far,mid,boughs}.grid` (`trees/trees.spec`, `trees/import_trees.py`), their sheets in `art/parallax/swamp/out/` and the `swamp-*.tsx` beside the grids | Source only: not installed in `assets/`, in no map ([#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)). Painted with an image generator (`trees/generation-prompts.md`); the import script draws nothing: it keys, crops, scales and quantizes (D21). The author's position on generated images is in the generated-sprites row below | Own, Apache-2.0 |
| Decor | `art/objects/decor/*.grid` to `assets/images/objects/decor-*.png` | Hand-authored grids | Own, Apache-2.0 |
| Forest traps, monsters, fairy, lever, gate, lift | `art/objects/forest-traps/`, `monster/`, `fairy/`, `lever.grid`, `wall-gate.grid`, `wall-gate-light.grid`, `escalator.grid`, `escalator-wide.grid` and the `-pixel.png` masters under `art/objects/` | Hand-authored grids and masters (`art/objects/generation-prompts.md` says per sprite when no generator was used) | Own, Apache-2.0 (source: author, 2026-12-05; Apache-2.0: author, 2026-12-06) |
| Forest boss | `art/objects/enemy/boss.grid` to `Boss.png` | Redrawn from scratch (#829, D203) | Own, Apache-2.0 |
| Red mob, yellow mob, bat | `art/objects/enemy/red-mob.grid`, `yellow-mob.grid`, `bat.grid` to `Mobs.png`, `yellow_mob.png`, `Bat.png` | Hand-drawn grids of 2026-11-21 that replaced the earlier sheets | Own, Apache-2.0 (source: author, 2026-12-05; Apache-2.0: author, 2026-12-06) |
| Touch buttons, boss bar, dialogue window, thread and glint, intro book, HUD Bat wing jar and Mushroom | `art/hud/touch/`, `art/ui/`, `art/hud/{bat,mushroom}-master.grid` | Hand-drawn grids exported by `tools/*_sprites.py` | Own, Apache-2.0 (the boss elixir redrawn by hand, #847) |
| The closed book's cover (web loading and start screens; the closed book after the ending, every build) | the intro book's leather, `art/ui/book/cover-frame.grid` and the arms of `art/ui/loading/loading-shield.grid` (58x92, at 2x) to `assets/images/ui/book-cover.png` (`tools/book_cover.py`) | Hand-typed grids placed and resized by a script that draws nothing (D21, D212, D217) | Own, Apache-2.0 |
| The child's red-pencil drawings and the book's endpaper with its library card | `art/ui/book/child/*.grid` to `assets/images/ui/child-*.png`; `art/ui/book/card.grid`, `card-rule.grid`, `pocket.grid`, `pocket-mouth.grid` and the binding's `art/ui/intro-book/board.grid` and `grain.grid` to `book-endpaper.png` (`tools/child_drawings.py`) | Hand-typed grids, copied and tiled as typed (D21, D217) | Own, Apache-2.0 |
| The map of Kimeria: `map-spread.png`, `map-marks.png`, `map-edgard.png`, `map-imp-tree.png` (and the table `map-road.txt`) | `art/ui/map/` (`map-master.png`, `marks-master.png`, `edgard-figure-master.png`, `imp-tree-figure-master.png`, `ribbon-master.png`, `route.txt`) to `assets/images/ui/map/` (`tools/world_map.py`) | Painted with an image generator from the team's layout guide, portraits, arms and the boss's game sprites (`art/ui/map/generation-prompts.md`); the export paints nothing (D21, D318). The author's position on generated images is in the generated-sprites row below | Own, Apache-2.0 |
| The book's paper cut-outs: `items.png` (bat wing jar, mushroom, coin, elixir) and `fairy.png` | `art/ui/book-cutouts/` (the five masters and their `generation-prompts.md`) to `assets/images/ui/cutouts/` (`tools/book_cutouts.py`) | Painted with an image generator, only trimmed, resized and placed by the tool (D318) | Own, Apache-2.0 |
| The book's ink: the underline of the chosen row and the frame of the active hand | `art/ui/book/ink-line.grid`, `art/ui/book/ink-frame.grid` to `assets/images/ui/book-ink-line.png`, `book-ink-frame.png` (`tools/book_cover.py`) | Hand-typed grids, copied as typed (D21, D217) | Own, Apache-2.0 |
| Sound effects, `exit_fanfare.wav` | `assets/audio/` (130 files) | Synthesized by `tools/audio/generate_sounds.py` and `generate_music.py`; no samples (D-sound rules, `SOUND_DIRECTION.md`). Checked 2026-12-28: both scripts regenerate all 130 files byte for byte | Own, Apache-2.0 |
| Story music `intro.wav` | `assets/audio/intro.wav` | Made by the author by hand (author, 2026-12-06); not produced by any script in `tools/audio/`. 22.05 kHz mono, 16 s, added on 2026-10-15 in commit `3f273de0` with no generator | Own, Apache-2.0 |
| Portraits `edgard.png`, `healer.png`; reference screenshots `docs/references/original-dos/` | `assets/images/portraits/`, `art/portraits/`, `docs/references/` | The characters and screenshots come from the DOS game of 1994 by the author and two co-credited people (credits in [ORIGINAL_DOS.md](ORIGINAL_DOS.md)), whose rights in their works were transferred by oral consent given to the author in person, no written document (D207): oral consent of each co-author, given to the author in person, to the transfer of copyright and related rights. Author's statement (2026-12-06): the company had no rights in the game, only the authors did; "Company MOTO" on the credits screen was a label for the authors. MOTO Ltd. existed in 1994; its director never claimed copyright or related rights in the game; the director is deceased, the company no longer exists and no heirs are known. The rights in the DOS game's material are held by the author alone. The portraits are remasters of them made with the built-in image generator (`art/portraits/generation-prompts.md`; the author's position on generated images is in the generated-sprites row below); the screenshots are source only | Own, Apache-2.0 |
| Menu music | `assets/audio/main_menu.mp3` | Written by the author (author, 2026-12-06). Its ID3 title tag reads "Sad music - 09_09_2026, 12.39", the file carries iTunes-style comment tags and the encoder tag "Music 1.6.5.10" (an export from a music app), and there is no artist tag | Own, Apache-2.0 |
| Generated sprites: HUD `coin.png`, `fireball.png`; world torch, stone, fireball (`art/hud/`, `art/objects/generation-prompts.md`) | `assets/images/HUD/`, `assets/images/objects/` | Made with the built-in image generator, with the old `Items.png` (MOMONGA's pack) as a style or identity reference; the coin keeps the old four-colour palette (#350). The author's statement (2026-12-05): drawn by the team, the old sheet was only inspiration, not a source. Position of the author (2026-12-06): the author is the author of all the graphics he created from his own graphics and his own detailed descriptions, whichever tool made the pixels (an image generator, a procedural script, or a freelancer who assigned the rights); the tool does not change who holds the rights. It applies to the portraits above as well | Own, Apache-2.0 |
| Lift sheets `objects/GreyOn.png`, `GreyOff.png`, `GreyOnWide.png`, `GreyOffWide.png` | Shipped, read by `Escalator` | Hand-typed grids `art/objects/escalator.grid` and `escalator-wide.grid`, exported by `tools/export_object_sprites.py`; redrawn 2026-12-28 ([D325](DECISIONS.md#d325-the-lift-and-the-wall-are-warm-wood-and-rope-1221-2026-12-28)) | Own, Apache-2.0 |
| Kimeria arms (the shield) `art/heraldry/kimeria-arms.png` | Source only; the shipped arms are `assets/images/ui/kimeria-arms.png` and the shield on the book's cover | Drawn by the team (author, 2026-12-05) | Own, Apache-2.0 |
| Tiled maps, level lists and tilesets | `assets/tiles/<world>/*.tmx` (one map per room and cave, and the world's `backdrop.tmx`), `assets/tiles/*.level`, `assets/tiles/*.tsx`, `assets/tiles/parallax/*.tsx`, `assets/tiles/Edgard-In-Kimeria.tiled-project` | Authored by the author in Tiled; the tilesets point at the own sheets above | Own, Apache-2.0 |
| Wind glint patches | `assets/wind/forest-spots.txt` | Written by `tools/wind_spots.py` from the own crown, mid and grove grids (the script reads art and paints nothing; `validateWindSpots` fails a stale file) | Own, Apache-2.0 |
| App icons | `lwjgl3/packaging/kimeria.{icns,ico,png}`, `lwjgl3/src/main/resources/icons/icon-*.png`, `web/src/main/webapp/{favicon.ico,apple-touch-icon.png,icon-512.png}` | Exported by `tools/icon_sprites.py` from the hand-drawn `art/icon/icon.grid` and the arms of Kimeria (`art/heraldry/kimeria-arms.png`); `validateIcons` checks them (D187) | Own, Apache-2.0 |
| Link-preview image | `web/src/main/webapp/og-image.png` | A 1200x630 capture of the running game (the main menu, 2026-12-09) for the Open Graph and Twitter card tags of the web page (`web/build.gradle.kts`, `verifyWebReleaseArtifact`); no tool paints it | Own, Apache-2.0 |
| Review screenshots | `docs/references/` (outside `original-dos/`, which is above) | Source only; captures and strips of the game's own frames, effect states and sprites | Own, Apache-2.0 |
| Text, localization, shaders | `assets/localization/`, `assets/shaders/` | The author's own text and code, ported from the earlier versions | Own, Apache-2.0 (the text and the shader code) |

## Open rows

None. The licence audit of [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774) was completed on 2026-12-06 with the author's statements recorded above (D207). The
rest of the F-Droid work is tracked in #774.

The last row of the earlier audit, the boss elixir icon, was a pixel copy of the green potion cell of the old `Items.png` (MOMONGA's pack). It was redrawn by
hand (the author's decision of 2026-12-05) in [#847](https://github.com/jlogicgames/edgard_in_kimeria/issues/847) as `art/ui/boss/elixir.grid` (16 x 16, 12 colours, binary alpha) and
exported to `assets/images/ui/boss/elixir.png`; nothing of the pack's pixels remains in the shipped game. The new look is drawn, not yet accepted by
the author; it is judged in the running game under #847. Seen in play on 2026-12-28; no review of the art was given.

Every other row was settled by the author's statements of 2026-12-05 and 2026-12-06, recorded above. [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)
stays open for the review of the running game and the author's decision on its schematic-blocks box.
