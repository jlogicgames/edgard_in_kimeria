---
name: kimeria-parallax
description: Adds, changes or reviews an Edgard in Kimeria parallax layer or foreground piece - the scenery tile layers behind the play layer, the per-room foreground groups, the giant leaves, their depth colours, the installer tools/parallax_game.py and the gate tools/parallax_mock.py --check --game. Use for any change to forest scenery behind or in front of the play, to a room's foreground, or when a new object in a room ends up under a foreground piece.
---

# Kimeria parallax

Project-owned, a thin order of work. The rules and every measured number live in
[ART_DIRECTION.md](../../../docs/ART_DIRECTION.md), "Forest look and parallax layers" (the card),
[DECISIONS.md](../../../docs/DECISIONS.md) (D108, D111 to D114, D120, D143, D153, D345) and
[DEVELOPMENT.md](../../../docs/DEVELOPMENT.md#scenery-layers-and-the-foreground-parallax-236) (the parser and the renderer).
Draw art with [kimeria-art-direction](../kimeria-art-direction/SKILL.md); move gameplay objects with
[kimeria-level-authoring](../kimeria-level-authoring/SKILL.md). Work from the repository root.

## The layers

| Draw order | Layer | Factor | In the map |
| --- | --- | --- | --- |
| 1 | sky, stars, moon, clouds (clouds also drift; in the Swamp they lie behind the moon, D354) | 0 | scenery tile layers of `<world>/backdrop.tmx` |
| 2 | far, grove, mid | 0.15, 0.25, 0.4 | scenery tile layers of `<world>/backdrop.tmx` |
| 2 | the Swamp's fog, a shader (D353) | its layer's | the `fog*` properties of `haze`, `far` and `mid` in `swamp/backdrop.tmx`, drawn straight over that layer |
| 3 | `floor-decor` (still mushrooms and sticks, D177), `play-above`, `play-below` | 1 | scenery tile layers of the room's map, no collision |
| 4 | play layer, objects, hero | 1 | the one tile layer that is not scenery, and the object groups |
| 5 | `foreground-<room>`: sharp pieces | 1.6 | object group per room |
| 6 | `foreground-near-<room>`: giant leaves, sharp | 2.2 | object group per room, after 5 |
| 7 | HUD | screen space | not in the map |

A tile layer is scenery when it has `parallaxx` or `parallaxy` or the property `scenery=true`. Each layer's vertical factor
equals its horizontal one. World Y grows downward.

## Foreground rules

- **Rule B:** a foreground piece never covers a trap or its at-rest cue, an enemy with its patrol, leap or silk range, a
  pickup, a D7 warning or the used part of a mechanism, at any camera x of the room, with 16 px around each. It may cover the
  walk edge and the hero elsewhere; at RoomStart and RoomExit the hero stays visible above the waist. A wolf den's `DenPit` (the pit with 16 px lips down to the room's edge) and `DenReturn` (a 48 px box) are protected too (D306).
- **Cover time:** the hero is never (near) fully hidden where he stands, nor for more than 0.5 s of walking, on the floor or at
  a jump's apex. Both groups count together.
- **Colours (D120):** the foreground and the decor tier take a neutral dark palette with real hues (leaf green, bark brown,
  moss), never black or grey ghosts; mid, grove and far turn bluer, lighter and greyer with depth; the sky, the moon and the
  gameplay objects keep theirs.
- **Giant leaves (D143):** `edge-giant-*` are sharp like every other piece (the blur was dropped on the author's choice, #970; nothing is
  blurred). They lie only in `foreground-near-<room>`, every forest room but a cave side room (D209: rock layers from
  `tools/cave_rooms.py`, no foreground) has at least one, they stay clear of open pits,
  and they hide at most 35 % of a sharp piece over the room's cameras (50 % at the first or last camera).
- **The middle of a long room (D153):** a room 736 px wide or wider has no stretch of foreground over 320 px without a hanging
  piece, nor over 480 px without a tall rising one, and every view keeps 96 px of open sky between hanging pieces: occasional
  pieces, never a band. A longer stretch passes only where the gate finds no piece that fits it, a stem partly out of view at a
  room end included (0.3 of its width in view); there is no list of excused rooms. Place these pieces in the room's group
  `foreground-<room>`, each at a top y the gate's message offers; prefer light ones and leave room for the trunks and crowns (#635).
- **Tall pieces in the Swamp (D345):** in a room on the Swamp's sheet a `rise-*` piece stands in a corner at a room's end, at most
  160 px of it in view at any camera (`CORNER`), or over a quiet run: wherever more of it shows, no trap, monster, water, mire,
  hummock, mechanism, pickup or pit lies behind it or in the middle half of the view (about 720 px of run for `rise-fern`). The
  gate (`check_middle`) allows a quiet run and does not ask for a piece there. Low clumps (`clump-fern`, `clump-grass`,
  `clump-leaves`, `clump-mixed`, top y 304) hold the 480 px of D153. The Forest's rooms keep D153 as it is.
- **The Swamp's moon (D354):** at a room's first camera at least 0.45 of its disc is open and clearly lighter than the sky (`check_moon`). If a new room fails, take another
  `backdropx` or move the foreground piece that covers it.
- **Stones (D113):** a room with a falling or thrown stone takes no `near-canopy`; by swaying `HangingVine` objects take a fern,
  not a vine curtain.
- **HUD:** drawn after the world, over every layer. A piece under it is fine; move nothing for it.
- **Bleed:** no cut layer edge at any camera top 0 to 8 (D111): keep each piece's `-top` or `-foot` partner with it.

## Order of work

1. **Art:** edit the grid (`art/parallax/{forest,shared,swamp}/*.grid`), then export:
   `python3 tools/parallax_sprites.py`. The near and giant pieces (D113, D143) are typed in `art/parallax/forest/near/`: its
   copy-only `stamp.py SPEC` prints grid text, which replaces that piece at the end of `art/parallax/forest/fg.grid` before the
   export. A new or resized sheet updates its entry in `tools/sprite_layouts.py` (`PARALLAX_LAYER_SHEETS`,
   `PARALLAX_SOFT_SHEETS`). A script under `art/` is held to `validateSpriteArt` (it copies, never paints) and
   `validateNamedParameters` (no unnamed geometry). After a change to `mid.grid` or `grove.grid` (pixels or their
   `leaves` boxes, the wind's glints, D163) run `python3 tools/wind_spots.py` (`validateWindSpots`).
2. **Placement:** a room's map (`assets/tiles/<world>/<room>.tmx`, D286) holds its foreground groups, edited in Tiled.
   A new, widened or re-trapped room: place its groups, run the check and take the pieces it names for the
   middle (D153), spread evenly and varied from its neighbours; look at them, since the gate judges cover and spacing, not
   whether a piece reads well. A new hanging or rising variant joins `HANGING` or `RISING` in `parallax_mock.py` and needs the
   author's approval (kimeria-art-direction); draw one only when the existing pieces read as a repeat.
3. **Install:** `python3 tools/parallax_game.py`. It lays the play layers again and, for the rooms named with `--floor <room>`, the floor decor (D177) by the rule in `tools/floor_decor.py`:
   pieces in `art/parallax/forest/floor.grid`, the pattern and the distances in the module; `validateContrast` holds every placed
   piece to the decor tier and `tools/test_floor_decor.py` the distances. Run it with `--floor` after any change to a room's objects or floors.
4. **Check:** `python3 tools/parallax_mock.py --check --game` (`validateParallax`: rule B, cover time, the giant-leaf rules,
   the middle of long rooms, bleed, in every room with a foreground). A failing room is fixed by moving the piece or the object, never by widening a limit.
5. **Colours changed:** `python3 tools/check_contrast.py` (`validateContrast`). It composites the scenery and play layers
   behind placed sprites, not the foreground; its coverage is listed in the card, section 4.
6. **Tests:** `./gradlew :core:check validateSpriteArt`, `python3 -m unittest discover -s tools -p 'test_*.py'`; draw code stays
   allocation free (`AllocationBudgetTest.forest1ParallaxLayersAndForeground`). A change to the loader or
   `world.ParallaxRenderer` also needs `ParallaxRendererTest`, `TiledMapParallaxTest` and `./gradlew buildWeb`.
7. **Record:** measured values on the card; look at the room in the running game before calling it done.
