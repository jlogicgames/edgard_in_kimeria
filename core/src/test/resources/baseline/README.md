# Baseline of the one-map-per-room split (#977, D286)

Taken at `origin/main` bcd6a6e9 (2026-12-15), before any Forest map was split. Every later step of #977 is compared with these files.

| File | What it holds | Checked by |
|---|---|---|
| `levels.digest` | per level: sha256 of the full canonical text, of each object group, of each tile layer (play grid and scenery layers: size, offset, parallax, gids), of each foreground group; per room (and `(outside)`, the stretches in no room) the sha256 of its objects and of its tile columns, plus a short sha256 per layer | `LevelBaselineTest.everyLevelMatchesTheBaselineDigest` |
| `room-saves.txt` | one `RoomSave` (D226) per main-route room of every level (the room's name; the coins and killed monsters of the rooms before it), the sha256 of the state its room opens with, and that state | `LevelBaselineTest.everyRoomSaveOpensItsRoomAsItWas` |
| `blind-runner.txt` | a copy of `core/build/reports/blind-runner.txt` (`BlindRunnerTest`, D228) | by hand, after a step: run `BlindRunnerTest` and diff |
| `pinned-cards.txt` | the pinned numbers the cards state per room (`Shape`, `Beats`, `Beat time`, `Jumps`, `Jump chain`), copied from `docs/ROOM_CARDS.md`; `RouteJumps` results are asserted by each room's route test against the card's `Jumps` and `Jump chain`, so these are their record | by hand: `Beat time`, `Jumps` and `Jump chain` must stay as they are; `Beats` x values move to room-local x in step 3 |

The full text (MBs) is not committed. Regenerate it, and rewrite the digest and the fixtures on purpose only, with:

    ./gradlew :core:levelBaseline -Pbaseline.update

The full text of each level goes to `core/build/reports/baseline/<level>.txt`. Without `-Pbaseline.update` the same task only checks. `:core:test` runs the check too.
The dump is in level coordinates through `TiledMapData.load`, so a stitched level (step B) must give the same digest.
