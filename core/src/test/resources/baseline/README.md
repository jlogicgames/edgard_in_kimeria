# Baseline of the one-map-per-room split (#977, D286)

Taken at `origin/main` bcd6a6e9 (2026-12-15), before any Forest map was split. Every later step of #977 is compared with these files.

**One folder per level.** What a conversion to room maps or a changed room moves lies in `<level>/`, so two levels can be worked on at once: `map.digest`, `room-saves.txt`, `traces.txt`
and, for a level with a cave, `side-trips.txt`. What was recorded anew on purpose, and why, stands in `<level>/README.md`, never here. The files beside this one do not follow a
level: `monster-bodies.txt` and `monster-pins.txt` are staged on test maps, and a conversion leaves `blind-runner.txt` and `pinned-cards.txt` as they are (a changed room edits its own block).

| File | What it holds | Checked by |
|---|---|---|
| `<level>/map.digest` | sha256 of the full canonical text, of each object group, of each tile layer (play grid and scenery layers: size, offset, parallax, and each cell as the picture its gid resolves to), of each foreground group; per room (and `(outside)`, the stretches in no room) the sha256 of its objects and of its tile columns, plus a short sha256 per layer | `LevelBaselineTest.everyLevelMatchesTheBaselineDigest` |
| `<level>/room-saves.txt` | one `RoomSave` (D226) per main-route room of the level (the room's name; the coins and killed monsters of the rooms before it), the sha256 of the state its room opens with, and that state | `LevelBaselineTest.everyRoomSaveOpensItsRoomAsItWas` |
| `blind-runner.txt` | a copy of `core/build/reports/blind-runner.txt` (`BlindRunnerTest`, D228) | **by hand, not by any test: each later step must run `BlindRunnerTest` and diff `core/build/reports/blind-runner.txt` against this copy** |
| `pinned-cards.txt` | the pinned numbers the cards state per room (`Shape`, `Beats`, `Beat time`, `Jumps`, `Jump chain`), copied from the card files `docs/rooms/<room>.md`; `RouteJumps` results are asserted by each room's route test against the card's `Jumps` and `Jump chain`, so these are their record | **by hand, not by any test: each later step must diff it against `docs/rooms/`**: `Beat time`, `Jumps` and `Jump chain` must stay as they are (the test class in parentheses is the one of the record and is not compared: a renamed or split class needs no edit here); the `Beats` x values (and the x values in a `Shape`) are room x since the cards moved to their own files (step 4) |

The full text (MBs) is not committed. Regenerate it, and rewrite the digest and the fixtures on purpose only, with:

    ./gradlew :core:levelBaseline -Pbaseline.update

The full text of each level goes to `core/build/reports/baseline/<level>.txt`. Without `-Pbaseline.update` the same task only checks. `:core:test` runs the check too.
The dump reads each map of a level through `LevelPlan`, in that map's own coordinates.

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

## Traces of blind and armed runs (`<level>/traces.txt`)

The `traces.txt` of the levels hold 120 seeded runs in each of the 84 Forest rooms, caves included. A cave is entered as the game enters it: the hero stands in the decoy portal of its long room, `beginLeaving`, `enterNextRoom`. Seeds are keyed by room name, so they do not follow a room to another map.

- Runs 0 to 99 are **blind**: the hero holds right and jumps at random, as `BlindRunnerTest` does, and dies as the game has it. Their meaning is the one the record had from the start.
- Runs 100 to 119 are **armed**: the hero cannot be hurt, turns back now and then, swings the sword (K) and shoots (L), his fire refilled every 5 s. A blind hero never attacks, so no monster dies and no body crumbles or burns in a blind run; in the armed ones monsters are killed by the blade, by fire and by a stomp, their bodies are crumbled, burnt and passed, and the hero meets what he cannot outrun.

The record is made on one level per room that is reset between runs, **the armed runs first**: a cave opens its way back, a portal at the left, after 15 deaths in a row in the stay (#872), and only an armed hero who turns back can reach it, so a level that had already seen 15 blind deaths would give another armed run than a fresh one (a leak found by `aFreshLevelGivesTheRunsOfAReusedOne`). The lines stay in run order, blind first.

One line per run:

    <end> <frame> <x bits> <y bits> <hash>      e.g.  D 523 43a1b000 41f00000 9f3c1d2e5a7b8c90

- `end` is `P` (reached the exit or the level's `Checkpoint`), `D` (died) or `S` (still running after 25 s); `frame` is the frame it ended on;
- `x bits`, `y bits` are the hero's last position from the room's left and top edge, as float bits;
- `hash` covers every frame of the run: the hero's position, and the sum over every live object of its kind, position, facing and, for an actor, its state, and for a monster whether it is defeated and its velocity. The escalators and the falling platforms, which are lists of their own, are in it too. It notices a difference in the middle of a run that ends alike. The sum does not depend on the order of the object list.

Rooms are written as `# <room name>` followed by their 120 runs (run number = line number in the block, from 0).

| Mode | Command | What it does |
|---|---|---|
| exact | `./gradlew :core:roomTraces` | every run must equal the record in end, frame, position bits and hash. For steps that must not change play (`Level` and monster refactors). Part of `:core:test` too. A failure names the room, the run, its seed and the first field that differs. |
| report | `./gradlew :core:roomTraces -Ptraces.report` | never fails on a difference; writes `core/build/reports/room-traces.txt`: per room the runs that differ in end, frame, position and hash. For steps that move rooms to x 0. |
| update | `./gradlew :core:roomTraces -Ptraces.update` | rewrites the record, on purpose only. |

`RoomTracesTest` also checks, on a sample of rooms in `:core:test`, that the record is the same twice in a row and in reverse order, and that a level built for a run gives the run of a reused one (blind and armed runs). `everyRunOnAFreshLevelEqualsTheRecord` (`@Sweep`, nightly and `:core:check`) does it for all 10,080 runs, one class per level (`Forest0FreshTracesTest` and on; about 2.5 min together).

The harness shares one `ArtifactInventory` between the levels it builds. `HeadlessLevelHarness.room` and `roomOf` call `artifacts.beginLevel()` before a level is built, as `KimeriaGame.loadLevel` does, so a pickup a run leaves pending is not carried into the next level built for the same map and a record does not depend on which room ran before.

The record was taken on an Apple Silicon Mac (arm64, macOS) and the exact check passes unchanged in CI on `ubuntu-latest` (Linux x86_64), so CI checks the exact mode too: nothing here depends on the processor.

### After rooms move to x 0

Once a room lies at x 0, only the **end** and the **frame** of a run can be compared. About 1.6 % of the frames differ by rounding (positions are floats at another offset), so the last position and the hash prove nothing then: `-Ptraces.report` counts them, and the reviewer measured 7,600 of 7,900 hashes different after the move with end and frame equal. A step that moves rooms is judged on end and frame in report mode, not on position bits or the hash.

Four rooms end at a `Checkpoint`, not at an exit: `forest-0-traps`, `forest-1-tree`, `forest-verge` and `forest-brow`, the last room of `forest-0` to `forest-3`. When every room gets an ordinary exit, the end and frame of their runs change **on purpose**: update the record in that change (`-Ptraces.update`) and say so in its description.

## Monster bodies and revisits (`monster-bodies.txt`)

The runs reach a stomp on a falling body, a body passed by another monster, a wolf killed in its lunge or a monster put back after the hero left only by chance. `MonsterBodyScenesTest` stages each through the real `Level` for the eight monsters that move onto one base class (Beetle, Hedgehog, Snail, Owl, Magpie, FlyingBeetle, Spider, Wolf), and `monster-bodies.txt` keeps one line per scene: the frame the monster was removed on (or `never`), its last state and place, the largest rock in degrees (always 0 for a soft body: the wolf, the owl and the magpie, D291), the hero's slowest vertical speed (a bounce is negative) and a hash of every frame. The differences between the monsters are the point: a soft body (wolf, owl, magpie) never rocks; the hard ones (beetle, hedgehog, snail, flying beetle, spider) rock, and every body crumbles and burns, in the air too (D291; until then the Owl and the Magpie ignored everything until they had landed). A change that must not alter play leaves the file as it is. To rewrite it on purpose: `KIMERIA_BODIES_UPDATE=1 ./gradlew :core:test --tests '*MonsterBodyScenesTest'`.

Each line ends in what the effects drew, none of it moved by the clock-seeded random streams of the effects (a count and a coarse place, never a raw position): `chips <colours> at <n>@<dx>,<dy>` (the crumble's chips: the hash of their colours, then their number and the mean's place against the body, in whole 24 px across and 16 px up from the body's middle and floor line, or `-`), `flames <n>@<dx>,<dy> glow <n>@<dx>,<dy>` (the first flame and the glow of a burning body, any of the eight), `wisp <n>@<dx>,<dy>` (the smoke at the end of a burn) and `poof <hash>` (the colours and number of the death's puff in every monster's effects class at the frame it first shows, so a puff that is lost, or drawn by another monster's effects, changes it). `Spider off its thread, ...` are two scenes of a spider killed high on its thread: the hero steps under the falling body, and the sword on it in the air. The 14 lines `<room> after its cave: ...`, each in its level's `<level>/side-trips.txt`, hold the room's name and a hash of the monsters' places in **level** x, so they change on purpose when rooms move to x 0 (step 6 and later): update them in that change and say so.

One scene (`wolf-edge`, a floor that ends) lengthens the lunge line by reflection to stand for a support that has crumbled since the commit; without it the order of the slide and the fall cannot be told apart on a floor the load checks accept.

## What the effect classes spawn (`effect-spawns.txt`)

`EffectSpawnRecordingTest` (#977, copied-code package 1) calls every public spawning method of these 18 effect classes (`BeetleFx`, `BossFx`, `HedgehogFx`, `MagpieFx`, `OwlFx`, `SnailFx`, `SpiderFx`, `WolfFx`, `RemainsFx`, `FireballFx`, `EnvironmentFx`, `PuffballFx`, `PickupSparksFx`, `SporeCloud`, `SoftGlowFx`, `LeafFx`, `DripFx`, `MeltFx`) on a fresh object with seed 7264, and writes one line per live particle: kind, start, end, current place, life, size, colour, arc and sway, then the state of the seeded random streams (which pins the number and the order of draws), per pool. A call that rolls its colour or kind is run 40 times; each class also runs all its calls in a row on one object; some scenes run frames to catch what `update` spawns. `FlightFx`, `PortalFx`, `RoomRippleFx`, `CrownGlintFx`, `render` and `clear` are not in it; `TwoPoolFxDrawTest` covers drawing and `clear`. Every scene builds its own objects, so the text does not depend on the order (a second test shuffles it). Numbers are rounded to 4 decimals. The classes play no sound: a hazard's sound is `Level`'s call. A change that must not alter what the player sees or hears leaves the file as it is. To rewrite it on purpose: `KIMERIA_EFFECTS_UPDATE=1 ./gradlew :core:test --tests '*EffectSpawnRecordingTest'`.

## What the monsters draw and when they notice the hero (`monster-pins.txt`)

Package 4 of #977 moves the drawing and the notice ladder of the eight monsters into shared code. `MonsterPinsTest` pins both first. A **draw** line is a live monster (the hero walking up to it and across, from the left or the right) or a body (killed facing either way, left lying or burnt early or late, the hero walking past) drawn every frame on a `DrawLog`: the states it was seen in and a hash of every draw (the picture's sheet and cell, place, size, origin, scale, rotation and colour), so the frame, its place, its mirroring and its colour per state cannot move unseen. A **notice** line is a sweep of fresh rooms: the hero put at an offset (by `dx` on the floor line, 56 px above it and 56 px below it, and by `dy` at two columns), the monster at home or at either end of its range, or behind the wall of `hedgehog-wall`, `snail-wall` and `wolf-wall`; it lists run by run the frame the monster left its calm state on and the state it was in. `BodyFadeTest` writes the numbers of the fade and the char of a body (D101, D117) with the literals, not the constants: a lying body never darkens, the fade starts .3 s after the kill (for the Owl and the Magpie after the landing) and takes .6 s, goes on through a burn, and the char runs over the burn's .3 s. To rewrite the record on purpose: `KIMERIA_PINS_UPDATE=1 ./gradlew :core:test --tests '*MonsterPinsTest.theMonstersDrawAndNoticeAsTheyDid'`.

**The dripping stalactites of the noose den ([#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166), D313, 2026-12-22):** the two magpies of `forest-noose-den` (objects 11025, 11028) became `DripStalactite` at x 420 and 944. Recorded anew on purpose: in the digest of `forest-4` only that map; in the traces the 120 runs of `forest-noose-den`. In `trap-pins.txt` the two lines of the magpie's rock shelf are gone with the shelf. No other room changed. `effect-spawns.txt` gained the lines of `DripFx` only.

**The mobs that hop over a block ([#1253](https://github.com/jlogicgames/edgard_in_kimeria/issues/1253), D336, 2026-12-30):** a chasing RedMob or YellowMob hops over a solid 16 px high. Recorded anew on purpose: in the traces 43 of the 120 runs of `forest-1-mob` and 36 of the 120 of `forest-entry`, and the blocks of these two rooms in `blind-runner.txt`. No other room changed.
