# Baseline of the one-map-per-room split (#977, D286)

Taken at `origin/main` bcd6a6e9 (2026-12-15), before any Forest map was split. Every later step of #977 is compared with these files.

| File | What it holds | Checked by |
|---|---|---|
| `levels.digest` | per level: sha256 of the full canonical text, of each object group, of each tile layer (play grid and scenery layers: size, offset, parallax, and each cell as the picture its gid resolves to), of each foreground group; per room (and `(outside)`, the stretches in no room) the sha256 of its objects and of its tile columns, plus a short sha256 per layer | `LevelBaselineTest.everyLevelMatchesTheBaselineDigest` |
| `room-saves.txt` | one `RoomSave` (D226) per main-route room of every level (the room's name; the coins and killed monsters of the rooms before it), the sha256 of the state its room opens with, and that state | `LevelBaselineTest.everyRoomSaveOpensItsRoomAsItWas` |
| `blind-runner.txt` | a copy of `core/build/reports/blind-runner.txt` (`BlindRunnerTest`, D228) | **by hand, not by any test: each later step must run `BlindRunnerTest` and diff `core/build/reports/blind-runner.txt` against this copy** |
| `pinned-cards.txt` | the pinned numbers the cards state per room (`Shape`, `Beats`, `Beat time`, `Jumps`, `Jump chain`), copied from `docs/ROOM_CARDS.md`; `RouteJumps` results are asserted by each room's route test against the card's `Jumps` and `Jump chain`, so these are their record | **by hand, not by any test: each later step must diff it against `docs/ROOM_CARDS.md`**: `Beat time`, `Jumps` and `Jump chain` must stay as they are; `Beats` x values move to room-local x in step 3 |

The full text (MBs) is not committed. Regenerate it, and rewrite the digest and the fixtures on purpose only, with:

    ./gradlew :core:levelBaseline -Pbaseline.update

The full text of each level goes to `core/build/reports/baseline/<level>.txt`. Without `-Pbaseline.update` the same task only checks. `:core:test` runs the check too.
The dump is in level coordinates through `TiledMapData.load`, so a stitched level (step B) must give the same digest.

## Tiles are written as pictures, not gid numbers

A gid is a number the tilesets of one map give out; a room map of the split may number its tilesets differently and still draw the same
picture. So the text never holds a gid. Every non-empty tile cell is the first 12 hex digits of the sha256 of the picture the game draws
there (`image@x,y`), with the flip bits appended (`/f8`, ...) on the play grid, or `none` when no picture is drawn; `0` is empty. The picture is
read where the game reads it: the play grid through `TiledMapData.tile(gid)` (the first tileset only, as `Level.renderBackground` draws it), a
scenery layer through its `SceneryLayer.cells[i]` (as `ParallaxRenderer` draws it). The dump also fails, naming layer and cell, when a scenery
cell's region differs from `TiledMapData.tileSource(gids[i])` (which `WindSpots` reads), or when one is present and the other is not. Each layer
lists a sorted legend (`source <token> <image>@<x>,<y>`) before its rows. Each foreground piece carries
its region as the stub `Assets` was asked for it (`region=<image>@x,y,w,h`), not the gid. A wrong `firstgid`, a swapped or missing tileset, a loader that
fills `cells` one column off, or a play-grid tileset that is no longer first changes the digest or fails the dump; an equal picture under another gid
number does not.
