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

## Traces of blind runs (`traces.txt`)

`traces.txt` holds 100 seeded blind runs (the hero holds right and jumps at random, as `BlindRunnerTest` does) in each of the 81 Forest rooms, caves included. A cave is entered as the game enters it: the hero stands in the decoy portal of its long room, `beginLeaving`, `enterNextRoom`. Seeds are keyed by room name, so they do not follow a room to another map. One line per run:

    <end> <frame> <x bits> <y bits> <hash>      e.g.  D 523 43a1b000 41f00000 9f3c1d2e5a7b8c90

- `end` is `P` (reached the exit or the level's `Checkpoint`), `D` (died) or `S` (still running after 25 s); `frame` is the frame it ended on;
- `x bits`, `y bits` are the hero's last position from the room's left and top edge, as float bits;
- `hash` covers every frame of the run: the hero's position and the sum of every live object's kind and position, all from the room's edge. It notices a difference in the middle of a run that ends alike. The sum does not depend on the order of the object list.

Rooms are written as `# <room name>` followed by their 100 runs (run number = line number in the block, from 0).

| Mode | Command | What it does |
|---|---|---|
| exact | `./gradlew :core:roomTraces` | every run must equal the record in end, frame, position bits and hash. For steps that must not change play (`Level` and monster refactors). Part of `:core:test` too, about 6 s. A failure names the room, the run, its seed and the first field that differs. |
| report | `./gradlew :core:roomTraces -Ptraces.report` | never fails on a difference; writes `core/build/reports/room-traces.txt`: per room the runs that differ in end, frame, position and hash. For steps that move rooms to x 0, where about 1.4 % of the runs differ by rounding. |
| update | `./gradlew :core:roomTraces -Ptraces.update` | rewrites the record, on purpose only. |

`RoomTracesTest` also checks, on a sample of rooms in `:core:test`, that the record is the same twice in a row and in reverse order, and that a level built for a run gives the run of a reused one. `everyRunOnAFreshLevelEqualsTheRecord` (`@Sweep`, about 2 min, nightly and `:core:check`) does it for all 8,100 runs.

The harness shares one `ArtifactInventory` between the levels it builds, and a pickup a run leaves pending there is missing from the next level built for the same map: `RoomTraces.open` clears it, so a record does not depend on which room ran before.

The record was taken on an Apple Silicon Mac (arm64, macOS) and the exact check passes unchanged in CI on `ubuntu-latest` (Linux x86_64, PR #1043), so CI checks the exact mode too: nothing here depends on the processor.
