# Rooms in Tiled

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

The teaching-layout revision `9d5e630` changes the current Forest placement after
the earlier test-version acceptance. Its automated route checks pass, but the new
spacing still needs the targeted human readability check recorded below. Earlier
author acceptance must not be read as evidence for a later map layout.

Trap and monster warnings were halved on 2026-11-30 and the author accepted the answers that changed with them
([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)). Current room figures are on the cards in [docs/rooms/](rooms/) (format and index: [ROOM_CARDS.md](ROOM_CARDS.md)); a measurement in a dated section
below belongs to its date. `forest-entry`'s entrance moved on the same day to keep D105's density (see "forest-entry entrance
moved for density (#617, D172)" below).

The Forest levels are the tutorial `forest-0`, then `forest-1`, `forest-2`, `forest-3` and the boss level `forest-4`
([D32](DECISIONS.md#d32-forest-level-order-and-identity), [D243](DECISIONS.md#d243-forest-3-opens-with-the-wolf-rooms-953-2026-12-11-details-d219-amends-d206)).

**Where a room is ([D286](DECISIONS.md), [#977](https://github.com/jlogicgames/edgard_in_kimeria/issues/977)).** A level is a list, `assets/tiles/<level>.level`: the healer's properties (`property <name> <value>`) and the
rooms in play order (`room <name>`). Each room and each side cave is its own map, `assets/tiles/<world>/<room>.tmx`, with its own coordinates from 0; the world is the
level's name without its number (`forest`). The list does not name a cave: the `DecoyPortal` of its room does. To move a room, move its line. The distant layers (sky to `mid`) and the
colour and wind of the world are in `<world>/backdrop.tmx`, and a room's map property `backdropx` says which part of them it looks at (0 without it). **Every later world is authored the same way from the start**
("Recipe: start a new world" below); a level without a list does not load.
**Object ids** are unique inside one map only: a save, the pickups taken and the killed monsters name an object by its room and its id. Two rooms may use the same id;
a map that uses one twice does not load. Tiled counts them per map, so nothing has to be reserved.

`forest-2` has fourteen rooms, in play order `forest-entry` (736 px), `forest-walls` (560 px), `forest-fissure` (832 px),
`forest-scree` (1056 px), `forest-roost` (928 px since #1004, D310), `forest-ditch` (912 px), `forest-hollow` (1312 px), `forest-weir` (1264 px), `forest-canopy` (1568 px, with an
optional climb to one coin), `forest-sieve` (1312 px), `forest-burrow` (1360 px), `forest-gate` (1536 px, with the lever-gated portal), `forest-swing` (1024 px) and
`forest-verge` (1312 px), whose `RoomExit` ends the level (the loader puts the level's `Checkpoint` on it, D286). Its caves, kept out of the list, are `forest-weir-den`, `forest-burrow-cave` and `forest-verge-den` (960 px each). `forest-3` has sixteen: `forest-nest` (1152 px), `forest-glade` (1424 px), `forest-perch` (1488 px), `forest-burr` (1064 px), `forest-ridge` (1592 px), `forest-quill` (1520 px), `forest-tumble` (1056 px), `forest-copse` (1920 px), `forest-ruts` (1008 px), `forest-cones` (1376 px), `forest-teeth` (1360 px), `forest-fork` (1792 px), `forest-chimes` (1056 px), `forest-wolfrun` (1200 px), `forest-thicket` (1104 px), `forest-brow` (1088 px), whose `RoomExit` ends the level. Its caves, which the `DecoyPortal` of a room names and the list does not (D205), are `forest-tumble-cave`, `forest-ruts-cave`, `forest-thicket-cave` and `forest-copse-den` (1280 px each) and `forest-fork-den` (1280 px), and the wolf den `forest-teeth-den` (1280 px, D306, entered from the last pit of `forest-teeth`). The four wolf rooms (glade, ridge, copse, fork), the chamber and the two dens stood in
`forest-2` until D243 (with the x of that level's map); the dated sections below that name them were written then.  `forest-4` has eighteen rooms and then `forest-boss`, the 448 px boss chamber, in play order `forest-hush`, `forest-eaves`, `forest-noose`, `forest-pebble`, `forest-roots`, `forest-gorge`, `forest-midges`, `forest-warren`,
`forest-pack`, `forest-logs`, `forest-hook`, `forest-combs`, `forest-scar`, `forest-spines`, `forest-wake`, `forest-pale`, `forest-watch` and `forest-flight` (widths and times on the [cards](ROOM_CARDS.md)). Its caves are `forest-roots-cave`, `forest-combs-cave`, `forest-noose-den`, `forest-pale-cave`, `forest-scar-den` and `forest-logs-den` (1280 px each) and the wolf den `forest-midges-den` (1280 px, D306, entered from the pit of `forest-midges`). The boss and the healer moved there with [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) (D262); the `forest-flight` RoomExit
leads into forest-boss, and the healer stands at that exit. Boss death and the automatic victory scene (the guardian falls, a piece of the healer's tablet appears and the hero takes it, then the walk to the portal, [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)) lead to the post-boss healer dialogue (#86);
its final advance completes the level; as the last level it opens the ending scroll and then the menu, with the save cleared.
`forest-1` has twelve rooms, in play order `forest-1-mob` (1216 px, [D85](DECISIONS.md#d85-forest-1-opens-with-the-first-redmob-alone-in-a-room-of-its-own-375-2026-11-17): the first RedMob alone, then a refill), `forest-1-deadfall` (1104 px, [D88](DECISIONS.md#d88-the-trip-line-deadfall-a-touch-trap-whose-trigger-is-drawn-on-the-floor-363-2026-11-17)), `forest-1-escalators` (1072 px) and `forest-1-traps` (1120 px; the trap course of [D58](DECISIONS.md#d58-forest-1-traps-and-a-second-redmob-three-traps-and-one-enemy-in-the-open-stretch) was split in two by #500, [D110](DECISIONS.md#d110-forest-1s-trap-course-is-split-in-two-the-escalators-and-the-puffball-each-get-a-room-and-the-course-loses-a-tuft-and-a-lever-pair-500-499); see "Reworked under D105, batch 3" below), `forest-1-lever` (640 px, [D86](DECISIONS.md#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17), see "forest-1 lever room" below), `forest-1-spider` (1504 px), `forest-1-bramble` (640 px, [D89](DECISIONS.md#d89-the-creeping-bramble-a-clocked-thorn-arm-across-a-lane-taught-at-a-ladder-exit-364-2026-11-17), see "forest-1 bramble room" below), `forest-1-climb` (1184 px; the spider and the snail met one at a time, then the spider climbing to a hero waiting for a lift, #484, see "forest-1 spider rooms" below), `forest-1-route` (1184 px, [D67](DECISIONS.md#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15), see "forest-1 route room" below), `forest-1-guard` (1248 px, [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15), see "forest-1 guard room" below), `forest-1-hive` (1280 px, [D90](DECISIONS.md#d90-the-hanging-hive-a-rhythm-trap-whose-stingers-fall-as-a-band-365-2026-11-17), see "forest-1 hive room" below) and `forest-1-tree` (640 px, [D80](DECISIONS.md#d80-tree-branches-one-way-perches-and-rotten-branches-349-playtest-f13-2026-11-16), see "forest-1 tree room" below), whose `RoomExit` on the crown leads to `forest-2`. It also has three caves, kept out of the play order (D205): `forest-1-guard-cave` (640 px, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), see "forest-1 guard cave" below), `forest-1-hive-cave` (the hive room's) and `forest-1-tree-cave` (the tree room's), the two hard caves with one coin each ([D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278), [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008); cards in `docs/rooms/`). The level grew room by room, each a new map and a new line of the list; the dated sections below tell each step with the widths and the x of its day. See [MVP.md](MVP.md). Replay budgets and measured
routes for #70 are recorded below.

For the future stage → levels → rooms hierarchy, see the
[full campaign design](GAME_DESIGN.md#campaign-structure). This document describes
current map authoring and retry behavior.

**Floor line (D144, [#648](https://github.com/jlogicgames/edgard_in_kimeria/issues/648), 2026-11-26).** The floor line of every forest room is now
**y 304**, over 64 px of soil. The dated placement plans, tables and measurements below were written for a floor at y 320: read a
floor-measured y in them as 16 px higher (`y - 16`). What hangs from the ceiling kept its y, with the hand-reviewed exceptions in
[D144](DECISIONS.md#d144-the-forest-floor-is-one-tile-higher-64-px-of-soil-under-it-648-2026-11-26). The current coordinates are on the cards in
[docs/rooms/](rooms/) (room x, from the room's left edge) and in the maps.

**x in the dated sections ([D286](DECISIONS.md#d286-one-tiled-map-per-room-977-2026-12-15-amends-the-d-numbers-that-cite-level-x)).** Until [#977](https://github.com/jlogicgames/edgard_in_kimeria/issues/977) each level was one long map. A dated section below (from "Audit of the Forest (#351)" on) gives the x of that map, unless it says room x: a room "at x 3520-4320", "appended" or "authored after the end of the map", "listed in `Rooms`", the SHA-256 of `forest-1.tmx`, `forest-2.tmx` or `forest-3.tmx`, the `Deadline` and the `Checkpoint` of a map. Those maps are gone: every room is its own map from x 0, its place in play is its line in the level's list, and its x are on its card in [docs/rooms/](rooms/). An old x less the `backdropx` of the room's map is its x on that map (for a room moved after the section was written, less its x of that time); a cave's map has no `backdropx`, its x are on its card. A width or a time in a dated section is the one of its day.

## Recipe: change one room

The room is `assets/tiles/<world>/<room>.tmx`; two people can work on two rooms at once.

1. The card first: `docs/rooms/<room>.md` (D72), x from the room's left edge.
2. In Tiled, edit `Collisions`, `SpawnPoints`, `Rooms` and `Hints`. An object that stays keeps its id: saves and the recorded runs name it.
   In the rooms of `forest-2` to `forest-4` the `SpawnPoints` layer is drawn 16 px up: a y in it is 16 px more than on the card.
   When a block is added, moved or removed, paint its cells in `Background` too: tile 43 in all of them, nothing where there is air now.
   The next step gives them their faces and every open top its grass (D295), in a cave its lip of stone (D296); it never fills or empties a cell. `CollisionVisibilityTest` fails a block without tiles, and ground drawn where no block carries the hero (D297), bare earth beside a block too: empty the cells of every pit, and of every hollow down to its floor. Leave the other tile layers alone. If the width changes, change it on the map and every layer, and the `Room` rectangle with it, and keep `backdropx`.
   A room narrower than the view (640 px) keeps the columns the camera shows beside it, so its `Room` rectangle starts at an x over 0.
3. `python3 tools/parallax_game.py --floor <room>` lays the play layers and the still mushrooms and sticks again. Without `--floor` the floor decor stays as it
   is: use that when the floor and what stands on it did not change. No other map may change (`git status`).
4. The foreground is edited in Tiled, in the groups `foreground-<room>` and `foreground-near-<room>`. A piece that has partners in `art/parallax/forest/fg.grid` moves with
   them, or a cut edge shows: `<piece>-foot` has its top at the piece's bottom edge, `<piece>-top` has its bottom edge 8 px under the piece's top, and both start 32 px left of the piece.
   In Tiled the y of a piece is its bottom edge; the y that `parallax_mock.py` proposes is its top, so add its height.
5. `python3 tools/check_tiled_links.py`, `python3 tools/parallax_mock.py --check --game`, `python3 tools/check_contrast.py`, `python3 -m unittest discover -s tools -p 'test_*.py'`, then
   `./gradlew :core:test --tests '*RoomCardsTest' --tests '*RoomRulesTest' --tests '*BlindRunnerTest' --tests '*CollisionVisibilityTest' --tests '*<the room's own test>'`, and the room in the running game.
6. Record the new play on purpose: `./gradlew :core:levelBaseline -Pbaseline.update`, `./gradlew :core:roomTraces -Ptraces.update`, and for a level with a cave
   `KIMERIA_BODIES_UPDATE=1 ./gradlew :core:test --tests '*MonsterBodyScenesTest'`. Only files of this level may change. Write in `core/src/test/resources/baseline/<level>/README.md` what moved and why, and correct
   the room's block in `blind-runner.txt` and `pinned-cards.txt`, one folder up in `baseline/`, by hand. Then the whole `./gradlew :core:test`.

## Recipe: start a new room

1. The card and its approval (D72, D105, D271, D272), then copy a map of the same kind (a room, a cave) in the same world to `<room>.tmx`. The name is used once in the whole game.
2. Rename in the copy: the `Room` rectangle and its `RoomStart` and `RoomExit` (a cave: `SideRoom`, `RoomStart`, `RoomExit`, `ReturnPortal`) and the two foreground groups.
   Remove the objects of the old room, its coin and its page too (a page lies in one place in the game); add no `Deadline` and no `Checkpoint`.
3. Set `backdropx`, where the room looks into the world's distant layers. A shipped room holds the x it stood at on the old level map; a new room carries the distant forest on with the `backdropx` of the room before it in the list, plus the `x` and the `width` of that room's `Room` rectangle, less the `x` of its own (after `forest-walls`: 688 + 48 + 560 - 0 = 1296).
   A crown is measured against that part of the forest: when `check_contrast.py` refuses it, move it, take another shape or change `backdropx`, then run `WindRoomsTest`. A cave has no `backdropx`.
4. Add the line `room <room>` to `assets/tiles/<level>.level` where it is played. A cave gets no line: the `DecoyPortal` of its room names it, and a wolf den the `DenPit` of its room ("A wolf den" below).
   Put that `DecoyPortal` and a `DecoyStart`, both named as the cave, into the room's `Rooms` layer: the portal off the route, the start 24 px clear of it and 96 px of anything lethal
   ("Authoring" below). The cave has a card of its own with `Side of`.
   A new cave needs its rock typed first, under its name in `ROOMS` of `tools/cave_rooms.py` (roof with one number per 16 px column, horns, mounds, sides, face, far; the face and the far pieces are its own, not a copy of another cave's): without it the next step stops.
   It also needs a back wall of its own (D312): `cave-<id>.grid` in `art/parallax/forest/` and its entry in `WALLS`; `tools/test_cave_rooms.py` fails a cave without one.
   And an idea of its own (D352): no side room of any world, a cave, a den, a lodge, a bubble or what a later world has, repeats another in its look or its task; the card says how it differs.
   A beaver's lodge, the Swamp's ordinary side room (D355), is such a cave with `lodge` on its `SideRoom` too: its rock and its own motif are typed on the lodge look (`art/parallax/swamp/lodge.grid`), its lip is clay, and in `swamp-1` it is 960 px wide.
   Its black water comes up by one `RisingWater` ([TRAPS.md](TRAPS.md#rising-water-of-a-beavers-lodge-risingwater) has its load checks).
5. Go on with step 2 of "change one room", with `--floor <room>`: it lays the grass on every open top (D295), in a cave the lip of stone (D296). The gates want a foreground (no cave has one), a tree or an accepted gap, and a row in the index of `ROOM_CARDS.md`, in play order, the caves after the last room of the level.
   `RoomAloneTest` loads and plays every room with no other room on the disk, so a room that needs another one fails there.
   Write the room's own test class, named after it (`ForestHushTest` for `forest-hush`), on its level's route hero (`forest-1` has none: its classes drive their own): the route from every start, the wrong answers, the jumps; the card's `Beat time`, `Jumps` and
   `Jump chain` name it (`DEVELOPMENT.md`, "One test class per room").
6. Some tests hold how many rooms, caves, crowns, stones, finds or pages there are, or ask for a room by its place in the list (`RoomCardsTest`, `RoomTest`, `RoomReplayTest`, `DecorTest`, `CaveSideRoomTest`,
   `StandingPlacesTest`, `LevelFindsTest`, `FallingTrapsTest`, `HoneyFungusTest`, `RoomCeilingTest`, `ForestFirefliesTest`, `PortalPerExitTest`; of the tool tests `tools/test_cave_rooms.py`). After the first whole `:core:test` correct those numbers, each only when the change is the one you made. The list of rooms at the top of this document and
   the "room N of M" on the cards of the level follow.

## Recipe: start a new world

1. `assets/tiles/<world>/backdrop.tmx`: the distant layers (`parallaxx`, `parallaxy`, `wrapx`), and the map properties `background` and `wind`. Nothing else is read from it.
2. Its art. The tools lay the Forest's sheets by name (`forest-floor`, `forest-cave`, `forest-fg` in `tools/parallax_game.py`, `cave_rooms.py`, `parallax_mock.py`, `check_contrast.py`; the leaves in
   `tools/wind_spots.py` and `WindSpots`). A world with the Forest's tilesets needs nothing; a world with sheets of its own gets their names into these places first.
3. The rooms beside it, as in "start a new room", and one list per level, `assets/tiles/<world>-<number>.level`: the number is cut off to find the folder, so `<world>` may hold hyphens itself.
4. The level's place in the campaign is `KimeriaGame.LEVEL_NAMES`. The last one there opens the ending. When the order of levels changes, raise `Settings.LEVEL_ORDER`: a save of another order is no save. A level added at the end moves no other, so old saves stay good.
5. Give each level its numbers: `BlindRunnerTest.LIMITS`, `RoomRulesTest.JUMP_MINIMUM`, and `SIDE_ROOM_WIDTHS` in `tools/check_tiled_links.py` when its caves are wider than 640 px. `CampaignFlowTest` and
   `KimeriaGameRoomSaveTest` hold the order of the levels. Record the level as in step 6 of "change one room".

## Authoring

Add an object layer named `Rooms`. Coordinates are Tiled's top-left, Y-down
coordinates, including any layer offset. In that layer:

- `Room`: a rectangle with a unique, nonempty name. A map holds
  one, named as its file, and the list gives the order.
- `RoomStart`: a point with the same name as its `Room`. Its position is the
  player's top-left spawn position. Each room has exactly one entrance. Leave a
  safe 48-by-48 area for the hero and ground under its feet.
- `RoomExit`: a rectangle with the same name as its `Room`. Every room
  has exactly one, a side cave too (its portal back, beside its `ReturnPortal`). Overlapping it with the player's hitbox starts a forward
  transition to the next room, and in the last room of the list it ends the level (after a boss: the place where the dead boss's portal opens).
  A boss level
  completes only after its victory scene (the piece, then the walk); contact with the exit and F5 are blocked throughout it.
  A `RoomExit` with the bool property `dormant` = true is a **gated exit** ([D206](DECISIONS.md#d206-a-rooms-exit-can-be-shut-until-a-lever-opens-it-852-2026-12-06-amends-d123-d72-d105)): its portal is not drawn and the exit does nothing until the room's one `Trigger` whose `target` is the exit's object id is pulled; when the lever's light arrives ([D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)) the portal grows over 1 s, and the exit goes live when it has grown. It is shut again on every entry of the room (a death, a restart, a collection return). Only a linear room may have one: a side room's dormant exit fails the load, and so does the last room's (it ends the level) and a dormant exit with no or with two lever `Trigger`s. `check_tiled_links.py` mirrors both checks (`check_gated_exits`).

The game draws a portal on both kinds of way out; the map authors none ([D123](DECISIONS.md#d123-a-portal-marks-every-room-exit-and-a-ripple-marks-the-room-change-552-553-2026-11-22)).
A violet one stands on every `RoomExit`. An amber one marks the level end ([#605](https://github.com/jlogicgames/edgard_in_kimeria/issues/605)): in a level without
a boss it stands on the last room's `RoomExit`, so moving that object moves the portal. The oval is 40 to 56 px tall, centred on the rectangle; in one lower than itself it stands on the
bottom edge and reaches over the top ([#1244](https://github.com/jlogicgames/edgard_in_kimeria/issues/1244)), so **a `RoomExit` ends on the floor or ledge under it** and is at most 56 px high: `PortalPerExitTest` fails a portal that is sunk or hangs, side rooms and decoys included. In a boss level the amber
portal opens after the kill at the right end of the boss room, on the floor: its map's `RoomExit` stands there.

A decoy portal and its side room ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), card in [TRAPS.md](TRAPS.md#decoy-portal-decoyportal))
are six more `Rooms`-layer markers, all named after the side room: `SideRoom` (a rectangle: the side room, at most 640 px wide in `forest-1`, 960 px in `forest-2` and 1280 px after it (D261), and at most 368 px high in `forest-1`, 544 px in `forest-2` and 736 px after it ([D309](DECISIONS.md#d309-tall-caves-a-caves-height-goes-by-its-level-entered-at-the-top-981-2026-12-18-amends-d154-d209-d261-details-d205)), kept out of the linear order), its own
`RoomStart` and `RoomExit`, `ReturnPortal` (a rectangle in the side room, see below), `DecoyPortal` (a rectangle in a long room, 32×48 like a `RoomExit`: the game draws a red portal with a red halo on it, the room exits' portal in red) and `DecoyStart` (a point in the same
long room, clear of the decoy by 24 px and of every lethal object by 96 px, standing as a `RoomStart` must (below, "Where the hero stands"): where the hero stands on return and when a Continue opens the level beside the decoy). A long room holds at most one
decoy. A death after such a Continue respawns at the long room's `RoomStart`, never at `DecoyStart`. The decoy and its start lie in the long room's map, the other four in the cave's. Place the decoy off the required route
(on a ledge above it, or beside it) so that walking the route never overlaps it: the decoy is a choice. `tools/check_tiled_links.py` and the level's load (`RoomLayout`) fail a broken set of markers.

**A tall cave ([D309](DECISIONS.md#d309-tall-caves-a-caves-height-goes-by-its-level-entered-at-the-top-981-2026-12-18-amends-d154-d209-d261-details-d205), [#981](https://github.com/jlogicgames/edgard_in_kimeria/issues/981)).** A cave taller than its screen is entered at its top: `RoomStart` on a one-way ledge under the ceiling, never in the air over a pit, and the way out may lie far below it (the first, `forest-burrow-cave`, is 544 px high). Its ceiling may step down in a second solid block, the stones hang from it (D194). The camera follows him up and down as in every room (D154), clamped to the room. The load rule: a stone's lip lies within 8 px of the camera's top for a hero standing on the floor of its zone, the follow's rise slack included (`FallingTrapLayout.lipInView`, mirrored in `check_tiled_links.py`), so a stone is seen at rest before it warns: lower the rock it hangs from when the lip lies higher. `check_tiled_links.py` (`SIDE_ROOM_HEIGHTS`) fails a side room taller than its level's limit; the limit is an upper limit, and each tall cave is a card of its own with its own measured aim.

A side room can be hard to leave, so it has a way back for a stuck player ([#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872),
[D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123) update, [D208](DECISIONS.md#d208-fifth-external-playtest-findings-and-direction-868-to-874-2026-12-06)).
After **15 deaths in a row** in one stay (10 in a wolf den, the `returnAfterDeaths` property of its `SideRoom`, read by `SideRoomReturn.limit()`, D306) a return portal grows at the left of the room (`ReturnPortal`) and leads where the room's own `RoomExit` leads, with the
same return rules. The count (`SideRoomReturn`) belongs to one stay and is run state only, never saved: it starts at 0 on entering, a death adds 1, and leaving by any
portal, Restart Level (a new `Level`) and a new visit clear it. Once open the portal stays open until the hero leaves. Every side room carries exactly one
`ReturnPortal` (a load error otherwise), a rectangle inside the room, flush with the left wall, like a `RoomExit` (the oval stands on its bottom edge). Place it at least 24 px
from the start body, so a respawn never sends the hero back at once, and at least 96 px from every lethal object (the start's rule). `RoomChecks` and `tools/check_tiled_links.py`
(`check_decoys`) check the 24 px and the room; the script also checks the 96 px. It is a standing place like the entrance and the exit: no trap's or monster's load check lets a danger area cover it. The card says where it stands (room x 16-24 in `forest-copse-den` and `forest-1-guard-cave`, 16-32 in `forest-fork-den`).

**Where the hero stands ([D290](DECISIONS.md#d290-the-hero-stands-where-the-game-puts-him-1010-2026-12-16-details-d205-d209)).** `RoomStart` and `DecoyStart` are the top-left corner of his 48 px box; his body is 14 x 28 px inside it, from x + 17
and y + 20. The body lies inside the room, in no solid, no raised wall and no door, and its feet (y + 48) are on the top of a block or a one-way platform; a lift or a falling platform is no such floor, for on a return the room stands as he left it, the lift moved or the platform gone. A point near a wall on its right needs 31 px, not 48 and not 0:
the way back from `forest-verge-den` was set 4 px from the wall, so the wall pushed the hero out over the view ([#1010](https://github.com/jlogicgames/edgard_in_kimeria/issues/1010)). In every `RoomExit` and
`ReturnPortal` he can stand on some floor. `tools/check_tiled_links.py` (`check_standing_places`) and `StandingPlacesTest` check every shipped map.

Bounds must be positive and inside the map. Entrances and
exit rectangles must fit inside their room. Duplicate, missing, orphaned, and
unknown room markers fail loading with a diagnostic instead of changing gameplay
silently, and so does an object of a type the game does not know (`RoomChecks`), on the web too.

A room has **no `Deadline` and no `Checkpoint`** (the load and `check_tiled_links.py` fail one): the game kills in a strip 16 px
under the room's bottom edge, as wide as the room, so every pit is closed, and the last room's `RoomExit` ends the level. Contact with the strip causes the
same immediate room retry as any fall, without death slow motion.

Everything in a map belongs to its room. Keep
collision shapes, patrol routes, and interactive objects within the room's
bounds. A trigger's target is an object of the same map. Atmosphere (fireflies; the Swamp's fog, D353)
is decorative and continues across retries. The falling leaves are the exception: the `Room` marker's int property `leaves` (default 0,
[#473](https://github.com/jlogicgames/edgard_in_kimeria/issues/473)) sets how many leaves drift down that room; they start fresh with the room, are cleared on
every room change, death and retry, and never start over a trap object's columns (ART_DIRECTION.md, "Falling leaves"). Put it only on a room with trees
or branches, and check the room's trap warnings with the leaves falling. Rooms may span several screens.

### A moving platform's way stays out of the solids (D331)

The whole way of an `Escalator`, from its `offNeg` end to its `offPos` end, overlaps no solid block: parked in the earth it is drawn over the ground and
the block carries the hero. It may touch one: flush with a lip, or resting on a floor. A one-way platform and quicksand are no solids here. The load refuses a map
that breaks this (`RoomChecks.escalator`), and `tools/check_tiled_links.py` (`check_platform_travel`) names the platform and the block
([#1236](https://github.com/jlogicgames/edgard_in_kimeria/issues/1236), [D331](DECISIONS.md#d331-the-platform-of-the-stone-room-hangs-over-the-pit-and-no-platform-runs-into-a-solid-1236-2026-12-28-amends-d39-d48-d166)).

<a id="walkable-passages-d167"></a>

### Walkable passages are at least 48 px (D167)

Every passage is at least **48 px** high ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704),
[D167](DECISIONS.md#d167-every-walkable-passage-is-at-least-48-px-704-2026-11-29-amends-d68-d80-d103-d106-d115-d145-d165-d166)): room for the
40 px figure of [#702](https://github.com/jlogicgames/edgard_in_kimeria/issues/702) over the 28 px body.

- **What is judged:** wherever two of these overlap in x, one above the other: solid blocks, one-way platforms, moving
  platforms, falling platforms and branches, lever walls, ladder tops, and the room's top edge, inside one room (the game
  loads a room's own objects only). A mechanism is judged at its start and the ends of its travel (a belt over its whole
  span), a lever wall lowered and raised, a ladder raised and dropped. The places in between are not judged.
  Quicksand and traps are not solid.
- **A lift the player stops mid-travel does not count as a passage** (the author's exception, 2026-11-29): its lever stops it
  anywhere, so the lifts of `forest-0-platform` (57) and `forest-1-lever` (106) can be left 2 to 46 px over a floor. The
  lift of `forest-1-route` (50) was one of them until 2026-12-26; it now runs over a pit.
- **A box that rests on the surface under it** (a step on the floor, a lift at its lowest stop) leaves nothing to walk
  under and is allowed. A moving platform's lower stop either rests on the surface or leaves 48 px.
- **A one-way platform over the floor** therefore stands with its top at least **64 px** above it (floor y 304: platform y 240
  or higher on screen). The 77 px jump reaches it; the branch load check allows a support 64 px higher
  (`FallingPlatform.BRANCH_JUMP_RISE`). A one-way platform also catches feet within its 16 px at the apex, so its reach from
  below is about 93 px: check that no jump skips a step.
- **Stacked supports** in one column are at least 64 px apart (48 px of air and the 16 px support).
- **Monsters see the perch:** the wolf's and the snail's sight bands are 80 px high, 16 px over a 64 px perch.
- **Gate:** `tools/check_tiled_links.py` (`check_passages`) fails a map with a lower passage and names the two objects;
  `test_check_tiled_links.PassageHeightTest` pins the rule and the shipped maps in CI, and the style hook runs it on every map
  edit.
- **A pit kills (#975, PR 996 review):** `check_tiled_links.py` (`check_pits`) fails a room in which a pit, a column with no solid block 8 px under the
  floor line (y 312, a one-way `Platform` is no floor), has a floor under the room's bottom edge: a hero who lands on it stands out of the picture above the
  kill strip and never dies. A floor on the bottom edge (a trunk's hollow) is in sight and allowed. `test_check_tiled_links.PitLinksTest` pins the check.

### A solid top lies where its earth is drawn (D294)

Put a block on the 16 px grid and draw its tiles from the same row: the hero stands on the solid, the player sees the tiles.
`CollisionVisibilityTest` checks every solid top of every level (a miss under 16 px wide passes), `HeroStandsOnTheGroundTest` the real landing
([D294](DECISIONS.md#d294-a-solid-top-lies-where-its-earth-is-drawn-1012-2026-12-17)).
Every open top but a cave's wears the grass: `python3 tools/parallax_game.py` lays it, the same test checks it
([D295](DECISIONS.md#d295-grass-on-every-open-top-of-the-forest-1092-2026-12-17)); a cave's wears the lip of bare stone, by the same tool and test
([D296](DECISIONS.md#d296-one-bare-stone-in-every-cave-of-the-forest-2026-12-17)).

### What is fixed to a side grows from the drawn side (D299)

A block off the 16 px columns is drawn up to 15 px wider than it is. That is no harm until something hangs on its true side: a bramble, a branch, a
bough, a hive, a ladder, a spider's wall or thread then stands inside the picture of the block. Put such a block on the columns, or type its edge tiles in a
layer `play-aside-N` (`scenery` true, `offsetx` N, right under `Background`; in the open air with an empty first row) and empty their cells in `Background`:
the installer reads the layer, counts it as ground for the tiles beside it and does not change it. No tree may stand behind it, because decor is drawn over the layer.
`CollisionVisibilityTest.nothingFixedToASideStandsInTheDrawnGround` checks every room
([D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17)).

### Hint zones (#195, D33)

An optional object layer `Hints` holds `Hint` rectangles (each inside one room). Properties:
`message` (a `Msg` key such as `HINT_TUTORIAL_WALK`, shown at the zone's horizontal centre, 45% down it, after a short 0.35 s dwell; it then lingers 2.5 s after the hero leaves, see D33) and/or
`controls` (bool, enables the pickup/lever/ladder instructions of D24), and two optional touch properties (D139, [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496)): `touchMessage` (a `Msg` name that replaces `message` while the touch tutorial guides the player, see `TouchControls.touchGuided()`; only with a `message`) and `coach` (`stick-drag`, `stick-up` or `ranged`: arms a step of the touch tutorial `ui.TouchCoach` while the hero is in the zone; a `Hint` may carry only a `coach`). Neither is a new object type or an element of the room cards. The message text follows the plain voice and the
limits of [TEXT_STYLE.md](TEXT_STYLE.md) (D74); a hint is never a trap's at-rest cue (D71). The hero's body centre
inside the zone shows the hint; the `message` and the live `controls` label are separate channels drawn together, neither hiding the other (D33, #211); nothing is stored, so it repeats on every retry and return. No
layer means no hints. `forest-0` (`assets/tiles/forest-0.level`) has six rooms (lever room 656 px; the ladder room 1024 px, wall room 944 px, platform room 960 px and stone room 848 px, each with one trap since #235/D48; traps room 800 px; lengths since D166, #705) named
`forest-0-lever`, `-ladder`, `-wall`, `-platform`, `-stone`, `-traps` (room property `lesson`);
each starts as a floor strip and two side walls (all six rooms now have their lessons, see the recipe below). Lessons add their objects, collisions and zones.

<a id="tutorial-lesson-room-recipe-186"></a>

### Tutorial lesson room recipe (#186)

The lever room is the sample. Later lessons (#196–#200; all five are built) copy it:

1. **Room.** Fill the existing `forest-0-<lesson>` room (the lever room is 656 px, the ladder room 1024 px, the wall room 944 px, the platform room 960 px, the stone room 848 px and the traps room 800 px; about 650–800 px suits one object, a trap and its hint leads add 190–270 px (D48, D166); every extra empty stretch is walking time with nothing to learn; floor strip y=304 (D144), side walls, RoomStart,
   RoomExit; no enemies, and hazards only in the traps lesson (D40); the last room has a RoomExit like the others, which ends the level). Add only that lesson's objects/collisions. One new element per room, except the four middle rooms of `forest-0`, which also hold one forest trap each after the lever (author decision D42, [D48](DECISIONS.md#d48-traps-in-the-tutorial-rooms-one-new-trap-per-lesson-room)): put the trap first (entrance, trap, lever, object): its hint covers the whole crossing, the next text starts beyond the trap's column, each text has at least about 216 px from its zone start to what it warns about (~1 s of full text at 129 px/s, `HintLeadTest`), and the lesson's object stays within 316 px of the lever's reach (the lesson tests assert one screen), which only the trap-first order allows.
   **Ceiling:** do not author one. `RoomGround` closes every room from above with an invisible 64 px slab whose underside is the
   room's top edge (y=0), which was first made so the side walls could not be wall-jumped over the top ([D38](DECISIONS.md#d38-every-room-has-an-invisible-ceiling), #215); walls cannot be grabbed since [D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21), and the slab stays as a guard (it still closes the room from above).
   Keep the side walls and any ledge walls inside the room (`RoomCeilingTest` checks every room of forest-0 to forest-3).
   The one exception is a cave side room ([D209](DECISIONS.md#d209-every-side-room-is-a-cave-873-2026-12-07-amends-d108-d153-d162-d163-d177-d205)), which authors a solid `cave-ceiling` block (48 px, full width) with the walls butting into it from y 48.
2. **Object + link.** Put the mechanism in `SpawnPoints` as type `Actionable` with property `type` = `Torch` or
   `Wall` (`check_tiled_links.py` rejects anything else; a moving platform is instead a SpawnPoints `Escalator` with `isVertical`, `offNeg`/`offPos` in 32 px units and `running`=false, linked the same way (the optional bool `startNeg` = true makes it first move toward its `offNeg` end, left or up, instead of toward `offPos`, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); a Torch starts dark with `Intensity` = 0, lit with a
   positive value; a Trigger that a *thrown* carryable should operate, not the hero's Up, gets the bool property `throwActivated` = true, see [D39](DECISIONS.md#d39-the-tutorial-thrown-stone-lesson-rule), and must stand where the hero cannot overlap it; in the Swamp a `Trigger` with `skin=flower` is a fern flower, which answers the hero's hand only and wakes a `Wall` or a sunken log, an `Escalator` with `skin=sunken` (64×16, `running` = false, horizontal, its foot on the surface of one `BlackWater` all its way, woken by a flower; [SWAMP_1.md](SWAMP_1.md), "Fern flower card"); its optional float `throwReach` (px, D166) lets a thrown carryable hit it that far past either side, while the hero's hand still needs the zone itself; a Stone with the bool `respawn` = true returns to where it was authored when it falls out of the room or hits such a lever). Add a `Trigger` with property `target` (type *object*) = the mechanism's id. Names are written by
   the Tiled extension `tools/tiled-extensions/link-names.js` as `Torch [40] ← 41` (own id, then the id of each
   trigger pointing at it) and `Lever [41 → 40]` (own id, then its target); do not hand-craft other formats. Both
   objects stay in the room, the effect is visible within one screen of the trigger, and `nextobjectid` is
   advanced. Stand mechanisms on the floor like the lever (torch y = 288 for a 16 px object over the y=304 floor)
   unless the lesson needs height. Run `python3 tools/check_tiled_links.py`.
3. **Hint zones** (layer `Hints`, full room height 0–368, inside the room). Horizontally, a room's usable range is
   between its side walls (x 16–640 for the 656 px lever room; every x is room x, from 0).
   One `controls` zone over that whole range gives the live "W: Turn on - Lever" label (D126) near the lever; and
   `message` zones tile the range so every standing position belongs to a hint zone (the text appears after the 0.35 s dwell, not instantly; the first message of a room needs the dwell plus a 0.45 s fade-in, so about 0.8 s). **Place each lesson zone so a continuous walk gives its message about 1 s fully visible before the object is in reach** (`HintLeadTest`; at 129 px/s (D166) that is about 216 px between the zone start and the object's reach, or about 225 px from the hero's start to the first thing the room's first message warns about, so lengthen the approach rather than the rest of the room), because the text needs the dwell and fade-in to be readable, and the HUD keeps it up for 2.5 s after the hero leaves and at least 0.7 s before another message replaces it (D33); a zone that starts at the object is read only after the hero has passed it. **Message zones are position-only:
   they know nothing about object state or whether the player already acted, so every lesson text must be true in every
   state** (lever off, on, never touched). Do not write "the torch is dark" or "works both ways" on a position-only
   zone; say what the object does ("Use the lever to light the torch or put it out") and where the exit is, in the one formula of
   D97 (TEXT_STYLE §1.1). Messages are
   Msg keys named `HINT_<LESSON>_*`, in all five catalogs, without key names (devices differ), at most two lines at
   200 px. The HUD draws a message hint about 45% down the zone (20 px font, 400 px wide, D50) and shows it after a 0.35 s dwell with a fade-in and
   overshoot slide (D33), so keep zones wide enough (about 200 px or more) for the dwell to matter; add them to the layout assertion in `LocalizationLayoutTest`.
4. **Rule.** Decide and document, as D34 does: toggle or one-shot, what a retry restores, and why the exit is
   reachable in every state (D26). Prefer reversible, route-independent first lessons.
5. **Tests** (copy `LeverLessonTest`): headless `Level("forest-0")` driven by keyboard input — walk to the object,
   operate it, assert the linked effect; assert the exit (`level.atRoomExit()`) is reached from every state
   (off, on, after `resetCurrentRoom`, new `Level` for Restart Level); assert the exact zone message (`zoneHint()`) at every standing x with the object in each state and after
   retry, and that the live label (`contextHint()`) shows beside it, never instead of it (#211); update `TutorialLevelTest` if new object types appear; measure the mastered route.
6. **Record.** Mastered time (typically 5 to 10 s a room, D218; since D166 lever room about 3.9 s, ladder room about 8.4 s, wall room about 6.3 s, platform room about 11.9 s, stone room 7.58 s since [D331](DECISIONS.md#d331-the-platform-of-the-stone-room-hangs-over-the-pit-and-no-platform-runs-into-a-solid-1236-2026-12-28-amends-d39-d48-d166) and the lever's light of D332 (8.78 s setting the stump off from afar), traps room about 5.4 s) labelled an
   *author check, not a novice playtest* (external playtests: [PLAYTEST_1.md](PLAYTEST_1.md), later rounds #135, #140), plus findings and what was not verified.
7. **Checklist:** `./gradlew :core:test --rerun-tasks`, `./gradlew :core:sweepTest --tests '*<RoomClass>'` (the room's every-start and wrong-answer sweeps run nightly, not in `:core:test`, D285), `validateLocalization`, `validateNamedParameters`,
   `validateSpriteArt`, `python3 tools/test_*.py`, `check_tiled_links.py`, then look at the room in the game
   (`runDev`), and update ROADMAP, GAME_DESIGN (Forest status), DECISIONS and this section.

## Falling traps (#232, D45)

Authoring recipe for `FallingBranch` and `FallingStone` (rule: [D45](DECISIONS.md#d45-falling-traps-the-position-triggered-branch-and-stone)); placed in `forest-0` by #235 (D48): one branch in the wall room, one stone in the platform room.

- **Objects (SpawnPoints):** the object rectangle is the hanging position and the lethal footprint (branch 32x16, stone 16x16). Properties `zoneX`, `zoneY`, `zoneWidth`, `zoneHeight` (absolute world px, inside the same room), stone only `skin` (default `forest`). **A stone's y is the top of its 24×8 loose-overhang lip** (#360, the stone's at-rest cue), because a trap acts from where it is drawn (D194, #792): the stone appears at the lip's top edge and falls from there, so put the object where the lip should hang: under a block over the stone (`forest-0-platform` y 112, `forest-roost` y 92 in the world and 108 in the file). A stone that starts in the off-screen top band (rooms are 8 px taller than the view) draws its lip at the camera's top edge, y 8. The stone must hang from something (D45, widened by D194): the room top, directly under a solid block, or directly under a drawn background tile row over its column (with open air in the row below), and its lip must end above the landing floor. The old property `lipTop` is gone: a map that carries it fails the load. A falling trap reads no other property: a misspelled key (`liptop`) fails the load. In every map of `forest-2` to `forest-4`, caves included, the `SpawnPoints` layer is drawn 16 px up (`offsety` -16), so the file's y is 16 more than the world's (`forest-0` and `forest-1` have no offset). `tools/check_tiled_links.py` checks them.
- **Trigger zone vs lethal column:** the lethal column is the object's x-range from the object down to the floor. **Load checks (Java and `check_tiled_links.py`):** the zone must overlap the column's x-range and the 28 px above the floor (the hero's body, D166), must not arm the trap at the room entrance while the hero stands in the column, and a stone must start at the room top, under a solid block or under a drawn tile row (D194); no lever-raised `Wall`, `Escalator` or `FallingPlatform` may stand in the fall. Start the zone **up to 16 px before the column** and let it cover the first part of it ("under the foliage"): a hero who keeps walking is clear of the column about 0.3 s before the branch starts to fall (the tested fixture: zone x 144-192, column x 160-192, the 14 px body at 129 px/s, D166; with the assist 0.7 s; 0.2 and 0.6 s with the 11 px body at 100 px/s before D166). A zone that starts further before the column makes the pass tighter (at 32 px the margin is about 0.2 s; it was 0.05 s before D166) because the hero has farther to run after the trigger. The zone's top may start at the object's height and must reach the floor, because the hero's body box (28 px tall on the floor, D166) has to overlap it.
- **Minimum margin:** a walker must not be hit at the branch: he clears the column after the branch starts to fall (0.08 s after, at the default 0.4 s warning) and is saved by the flight time, at least 0.3 s (the loader refuses a drop under about 41 px); pinned by `FallingTrapsTest.aNaturalWalkIsNeverHitAndClearsTheColumnJustAsTheBranchFallsByDefault`. The former rule, clear of the column 0.15 s before the fall, no longer holds (D172). Do not place a trap where the only way out of the column is blocked (a wall, a pit) within 0.4 s.
- **Branch placement:** hang the bottom of the branch at least 24 px above the floor, but for readability 48 px or more (a standing hero's body is 28 px tall, D166); there must be a tree it grows from so the branch reads as part of it: a `Decor:trunk` behind the branch's root, topped by a `Decor:crown` hung from the room top (forest-0-wall, #421). A resting branch does not block or hurt.
- **Stone placement:** the stone starts **inside** the room, at its top edge or lower (the D38 slab above the room is solid and a stone there would not load: "outside rooms"), where its lip is drawn (D194). Show a hollow, ledge or foliage in the tiles above its column so the fall has a source; a start below the room top needs that drawn row or a solid block right over the stone. The shadow appears on the first solid below the stone's x-range, so keep that floor flat under the whole column. A drop from the room top of about 300 px takes about 0.8 s; shorter drops are harsher, so lengthen the zone lead rather than the warning.
- **Required routes (D26):** a route may pass a falling trap by walking on or by a running jump at any point of the zone; do not make a required passage that needs standing in the column. At the branch a jump in place also works if it is timed so the hero is airborne above the landed branch at impact (Jump pressed 3 to 48 frames, 0.05-0.8 s, before the impact); never rely on that window for a required route, only on walking on. The trap is single-shot: retry, Restart Level and room re-entry re-arm it.
- **Hint zone advice (used by #235; about 216 px at the 129 px/s of D166):** a message zone that starts at least 216-230 px before the trap's own zone (so about 1 s of the text is visible before the trigger, see `HintLeadTest`) and says what to do, not where: for the branch "the branch falls soon after you walk under it - run on", for the stone "the cracked stone above will fall, step out of its shadow" (D323). No hint text is added by #232.
- **Pause and retry:** timers tick only in `Level.update`; death rebuilds the room, so the trap is armed again with the hero at the entrance.
- **`FallingPlatform` over a floor (#355, [D69](DECISIONS.md#d69-a-collapsing-fallingplatform-never-carries-a-body-into-the-floor-under-it-355-2026-11-16)):** a collapsing platform keeps falling as scenery, but it never carries a body into a solid block beneath it: the hero is released onto the floor line (feet at the floor top) when the platform sinks below it, with no sideways shove whichever direction is held. Over a pit he is carried down with it as before. Authoring a platform over a floor is therefore safe: nothing to configure or validate.

## Explosive traps (#233, D47)

Authoring recipe for `ExplosiveStump` (16x16) and `ExplosiveRoot` (16x24), which replace the glass-bottle bomb (rule: [D47](DECISIONS.md#d47-explosive-traps-replace-the-bomb-exploding-stump-and-exploding-root)). Shipped placements: the stump in `forest-0-traps` and one stump in `forest-0-stone` (D48).

- **Object (SpawnPoints):** no properties. The rectangle is the sprite footprint; the trigger box is the bomb's inner box (10x13 in a 16x16 frame, 3 px in per side and 2 px down, scaled with the object); stand it on the floor (stump `y = floor - 16`, root `y = floor - 24`). **Touch** (the hero's body overlapping it) or a **hit from afar** (a fireball or a thrown stone) starts the wind-up; it lasts the shared warning, 0.4 s (0.8 s with the assist); then one 64x64 blast centred on the object, checked once; the remains stay as harmless, non-solid scenery. A retry on the first visit or Restart Level makes it whole again; leaving the room alive and returning keeps a spent trap spent (room-state retention).
- **The bypass rule (every explosive, checked at load by Java and by `check_tiled_links.py`):** keep the **jump envelope clear**: floor under the trap and 64 px either side, 96 px of free height over all of that (no roof, ledge, wall, ladder, escalator or falling platform in it, counting their travel), nothing solid in the trap's own column, all of it inside the room. That lets a hero with **no ammunition** jump over it, so it is never a one-tile corridor or the only way. The load also fails when the 64x64 blast square leaves the room or covers the room entrance, exit or a checkpoint (a hit from afar can light it while the hero waits there): keep the entrance, exit and checkpoint **at least one blast radius (32 px) plus the hero's body clear of the centre**, and for a checkpoint ideally the 64 px that `forest-0-traps` leaves.
- **Choice rule (author, D42/D47):** on a required path an explosive offers *pay with ammunition from a distance (fireball, or a thrown stone for free)* or *the riskier bypass (jump over it)*; the required route never needs ammunition (D26). The validator guarantees the bypass; the author guarantees the player can see both answers. If you also want a higher ledge route, add it as an extra: the validator does not trace routes, so it never replaces the floor bypass.
- **Fairness numbers to keep:** the blast square reaches 32 px either side of the centre, so a hero 33 px or more from the centre (body edge) is safe; since D172 a hero who walks on through a lit stump is caught (he is clear only with the assist), and turning back works only within 0.05 s of the touch; a jump passes. A hit from afar gives the full warning, so a hero standing within 32 px of the centre must still step away.
- **Hint advice for #235:** a position-only zone that starts at least 216 px before the trap and says the rule of the trap (not its state), e.g. "A touched stump smokes, then explodes. Jump it or run clear" (`HINT_TRAP_STUMP`, D97 formula). Where the lesson teaches the choice (the stone room in the tutorial plan), add a second sentence that a thrown stone or a fireball sets it off from afar, in all five languages, at most two lines at 200 px. Do not say "the stump is dark/lit"; zones know nothing about the trap's state.
- **Tests to copy:** `ExplosiveTrapsTest` (headless, fixtures `explosive-test.tmx`, `explosive-shield.tmx` and the `explosive-bad-*` maps: `corridor`, `pit`, `pillar`, `entrance`) and `TrapsLessonTest` for a real room. The `Bomb` type is separate (D51), has its own sprite (`trap-bomb`, D60) and shader blast, and still loads (`Spawner.TYPES`; no shipped map has one since D128, the tests use `bomb-test.tmx`) but is not used for new rooms.

## Transition and retry

Room exits are forward only. Before the boss, the healer can teleport the hero back to
the first entrance for another forward collection pass (#84). Seal physical boundaries with terrain so the
player reaches the exit trigger rather than walking into an inactive room.
The camera stays inside the current room; if the room is smaller than the
viewport, it is centred on that axis.

Entering RoomExit freezes the world, hero animation, and movement input. The change then runs
in four steps ([D123](DECISIONS.md#d123-a-portal-marks-every-room-exit-and-a-ripple-marks-the-room-change-552-553-2026-11-22)):

1. A **0.20 s** pause on a clear screen: the leaving ripple plays, and halfway through it the hero is gone into the portal.
2. The entire scene fades to black over **0.25 seconds**, then the next room and a fresh idle hero are
   placed at its entrance and the camera relocates while the screen is fully black. A fully black frame is
   always rendered, even after a long frame.
3. The scene fades in over **0.25 seconds** without the hero.
4. A **0.35 s** pause on the clear screen: the entering ripple starts as the fade ends and the hero appears
   **0.15 s** into it. Then play resumes, 1.05 s after the exit was reached, while the rest of the ripple plays out.

Entering the boss room after the healer's Fight choice has no leaving pause; steps 2 to 4 are the same.
There is no inter-room camera pan or loading screen; the room entered is saved under the black ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)). Timing uses real time,
independent of death slow motion. Pause freezes the change; Resume continues it. Restart Level and
leaving gameplay cancel it.

Death keeps its slow motion; after a death with a visible cause (not in the Swamp's black water, D359) the silver thread pulls
Edgard back under a death fade and the camera snaps at black, after a pit the fast eased
camera return stays ([D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)). It rebuilds the current room graph, restores that room's latest secured
snapshots for mutable room owners, and discards the attempt's queued effects. On a
first visit the authored map is the baseline. Falling platforms retain their secured
position, phase, timers and removed state, including after death; warning lights are
reconstructed without their old particles. A spent one-shot support may close an optional
pickup route until Restart Level, while every mandatory exit and boss route remains
passable. Other mutable objects, such as portable tools, switched torches, walls and
moving platforms, roll back to the latest secured state. Passed rooms freeze and keep
their secured progression without updating. Future rooms start their first attempt only
when entered. A healer collection return secures the current room and applies the same
owner policy while retaining secured pickups, enemies and traps; see [HEALER.md](HEALER.md)
for the full state table.

Before a room is secured, a held carryable is released onto clear, stable static collision
support within one hero-width of that room's authored entrance, where the player can reach
it on return. The tool remains owned by that room; it is not transported in the fresh
hero's hands.

<a id="puzzle-platformer-authoring-contract-d26"></a>

## Puzzle-platformer authoring contract (D26)

Design from [D26](DECISIONS.md#d26-observe-plan-before-committing) and the
[campaign intent](GAME_DESIGN.md#observe-plan-and-commit-d26): let players study a room,
form a plan, then commit to a jump or interaction. A one-shot support, switched mechanism
or moved tool may remain changed after a secured forward exit or healer return, so later
searches for secrets can differ from the first pass.

From every reachable secured state produced by supported player actions, keep every
mandatory room exit, boss and required tablet fragment reachable without a forced Restart
Level. Optional secrets and ingredients may be missed until Restart Level.
Before an irreversible action, show the player enough about the one-shot behavior and its
consequence to make the risk understandable. A reset button does not excuse a hidden trap.
Do not reset or rearm an object merely to make a gate pass. Test the route after securing
spent supports and saved mechanism/tool state, verify the required objective still works,
and verify that Restart Level restores the authored opportunity. Do not weaken the existing
mastered-route (D218) or 60-second first-learning targets to disguise an inaccessible
mandatory route; those budgets remain separate from this contract.

The canopy's coin ascent is optional: a spent platform (115, 5493 or 5494) may close its route until Restart Level,
but the canopy exit remains reachable without it (Mushroom 95 moved to the side room `forest-fork-den` under [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856)). Runtime retention is tracked in #158;
acceptance for each campaign map is verified separately. The authoring rule applies to
future rooms and all required tablet fragments.

Collected object IDs remain provisional until leaving the room, reaching
level completion or entering/returning from the healer; death before then restores those objects. The current coin
counter likewise rolls back to its room-entry value, preserving previous rooms'
coins. Artifact sprites and rollback use this same bookkeeping; the optional healer bargain
consumes the forest recipe once (#84), keeping collection identities separate from inventory.
Restart Level resets all rooms and the level-entry coin count.
Entering a room saves it: Continue opens it as a death in it would ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)). A dev-mode reload (an edited `.tmx`, `.tsx` or `.level`) keeps the player
in the room of that name at the same position; if the room or the position is gone,
the level opens at its first entrance.

<a id="every-room-gives-something-new-d72"></a>

## Every room gives something new (D72)

Rule: [D72](DECISIONS.md#d72-every-room-gives-the-player-something-new), from playtest remark F20
([PLAYTEST_1.md](PLAYTEST_1.md)). Each room introduces, develops or combines at least one element the player has not
met **in that form**, counted in play order (`KimeriaGame.LEVEL_NAMES`, then each level's list):

- **Introduce:** the first sighting of a mechanic, enemy, trap, pickup, interaction or view.
- **Develop:** a known element under a condition that **changes the answer** (a crumbling support now over a lethal
  pit; a choice from afar that now costs ammunition). A known element on a new surface or in a new setting counts when
  it changes what the player does (Primal Planet study, #352, in GAME_DESIGN.md "Reference research").
- **Combine:** known elements whose solution needs both at once.

A new look with the same trigger and answer (a **reskin**: the thorn tuft after the root, the exploding root or the
Bomb after the stump, the rotten log after the falling platform) is not novelty, and neither is more of the same
geometry. Repeating known elements for mastery is welcome, as long as the room has something else too. Outside the
tutorial a room **introduces at most two elements**, and each is first met where it is the only unknown thing on
screen before it is combined (the "teach alone, then combine" rule of the teaching walkthrough below, applied in play
order). "Only unknown" never meant "only object": since [D105](DECISIONS.md#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) a first meeting sits among known beats in a safe
pocket, and the room itself is dense (below). Lesson rooms keep their own stricter form (one lesson element, plus at most one trap: D33-D40, D48).
A calm, wordless beat after a dangerous one (#352) is a good role for a room, but it needs its own novelty, such as a
new view or reward.

**Workflow.** Write the room's card, the file `docs/rooms/<room>.md` (format and registry in [ROOM_CARDS.md](ROOM_CARDS.md); every x on it is room x), **before** building the map: role, purpose,
what it introduces, develops or combines (element ids from the card file's registry), the mastered-route and
first-learning targets of D19, the retry cost and the D26 notes. Then build the map with the recipes in this
document, measure, and fill the measured times in. A forest room also gets its foreground
([kimeria-parallax](../.agents/skills/kimeria-parallax/SKILL.md), placed in Tiled in the room's own groups) and passes
`validateParallax`: from 736 px wide it is not left empty in the middle
([D153](DECISIONS.md#d153-the-middle-of-a-long-forest-room-is-not-left-empty-spread-hanging-pieces-and-rising-stems-664-2026-11-27-amends-d113)). The skill `kimeria-room-design` (`.agents/skills/`) is the
checklist. A new Tiled object type gets a registry row in the same change.

**Gate.** `RoomCardsTest` (`:core:test`; the Gradle test task declares the registry file and the folder of cards as inputs, so a card edit
alone reruns it) fails when a shipped room has no card or a card names no room, a card stands in two places or outside `docs/rooms/`, the index of rooms leaves a card out, a required field is empty, an element
id or a Tiled key is not in the registry, the room where an element is first met does not introduce it, a card
introduces something already met or develops or combines something not met yet, or a non-lesson room introduces more
than two elements without an `Overload reason` citing an issue. It cannot judge whether a develop changes the answer
or whether a new element is met alone: review that against the card. Since D105 it also checks the density and the
first meetings (see "Density and first meetings (D105)" below and [ROOM_CARDS.md](ROOM_CARDS.md)).

**Audit of the Forest (#351, 2026-11-16).** Verdicts are on the cards. Ten rooms keep (the tutorial's
`forest-0-wall` is watched: its wall repeats the ladder room's "press, the way opens"; `forest-1-route` and
`forest-1-guard`, added by #187/D67 and #104/D68, pass with a bat introduction and two combinations); two change,
both for overload and misplaced repeats rather than for too little novelty. `forest-1-traps`, the unchanged #260
course, introduces four elements and meets its first enemy in the same stretch (x 256-450) as two other first sightings,
the running escalators and the fireball refill, not on the falling platforms: measured, the RedMob wakes only once the
hero is back on the floor past them and then holds body x 352-372, 128 px beyond the last platform; its
lever-and-torch pair repeats `forest-0-lever` with no role: split the room itself so the RedMob is met alone first, handle that pair (ids 12/13) and revisit D58, [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375). `forest-entry` introduced six elements and held the D24/#95
practice objects that `forest-0` now teaches; [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376) removed them and split the room (see "forest-entry split (#376)" below).
`forest-entry` introduced four elements; [#417](https://github.com/jlogicgames/edgard_in_kimeria/issues/417) ([D96](DECISIONS.md#d96-the-first-coin-is-met-in-the-tree-room-and-the-bat-ingredient-in-the-wall-room-417-2026-11-17)) took the Bat ingredient to `forest-walls` and put the level's first coin in `forest-1-tree`, so it introduces two.

**Done for forest-1 (#375, D85, 2026-11-17).** The first RedMob (id 11) and the refill (id 25) moved out of
`forest-1-traps` into a new first room, `forest-1-mob` (x 3520-4320, after the tree room on the map, first in the
`Rooms` list), where the mob is met alone and the refill comes into view only after it (`Forest1MobTest`). The
lever-and-torch pair (ids 12, 13) was removed. `forest-1-traps` now introduces two elements, the running escalators and
the puffball, met one screen apart, and its `Overload reason` is gone; the trap course x 616-1280 is unchanged.

### Density and first meetings (D105)

Rule: [D105](DECISIONS.md#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) (#499). Every room keeps the player busy: about **one beat every 3 s** of the mastered route.

- **A beat** is one placed instance of a registry element the **required route** makes the player read and answer. The
  registry's **Beat kind** says what counts: a `hazard` and a `monster` once per instance; a `mechanism` once per lever the
  route pulls or hits, with everything it drives; a `platform` once per running platform the route boards or must pass
  while it moves; a `skill` once per obstacle, posed by map geometry (an object with `skin=branch` for a branch climb; the wall
  jump is gone, [D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)). A `pickup`, a `harmless` element and plain
  geometry never count. Two instances of one element whose spans (box, polyline, horizontal patrol) lie within 96 px of
  each other are one beat. Beats are listed in route order, read as rising map x.
- **The band.** With the zero-charge mastered time `T` and `N` beats: at least **3 beats** of at least **2 distinct
  elements**, at most **4.0 s per beat**, aim about **3 s**; under **1.5 s per beat** the card needs an `Overload reason`
  that cites an issue. The lower limit is the Forest's: a room of the Swamp may be denser ([D347](DECISIONS.md#d347-difficulty-rises-and-falls-back-after-a-peak-781-2026-12-31-amends-d105)). A 9 to 12 s room holds 3 or 4 beats; a room at the 20 s ceiling (D218) up to six or seven.
- **A first meeting gets a pocket, not a room of its own:** a safe spot in view of the new element, outside every danger
  zone; no other lethal danger zone within 96 px of it along the route and nothing else lethal active in view from the
  pocket (known levers, lifts and ladders may share the stretch); among the room's first two beats, or a death at it
  replays at most 6 s; not combined on first sight. For a monster (met in play, D100) the danger zone is its whole reach,
  hearing included. `FirstMeetingPocketTest` pins the pocket: the hero stands at its x in the real camera view, is never
  hit, and sees the element act.
- **A skill's pocket ([D109](DECISIONS.md#d109-a-skills-first-meeting-has-a-pocket-in-view-and-calm-and-the-false-honey-fungus-has-a-trip-and-stand-pocket-500-499)).** A skill (a branch climb is the shipped one) never acts, so "seen acting" does not apply to a skill: its pocket is a
  spot where the **whole first obstacle is in the camera view** and **no enemy of the room stirs** during the wait
  (`FirstMeetingPocketTest.skillPocket(map, room, element, pocketX, geometryX)`: the hero stands 12 s, is never hit, the
  collision block (a wall or a one-way branch) at `geometryX` lies inside the view every frame, and no enemy, hazard or trap of the room stirs: enemies, lethal hazards, deadfalls, fungus, falling, exploding and thorn traps and puffballs keep their position, state and
  phase). The view check is trivial in a room narrower than the view; `aSkillPocketTooFarFromTheWallFails` shows it and the stirring check can fail.
- **Clearance counts what can kill ([D107](DECISIONS.md#d107-the-first-meeting-clearance-counts-what-can-kill-a-crumble-support-over-a-floor-is-not-a-lethal-neighbour-500-499)).**
  A crumble support (`FallingPlatform`, any skin) is a lethal neighbour only when what lies under it is lethal (no solid
  collision beneath its span: a pit; the rotten log over the pit in `forest-1-traps` still counts); over a floor it drops
  the hero alive onto it (D69). An object that is part of the first-met skill's own geometry (the rotten branches are
  `skin=branch` objects like the climb's sound ones) is not its own neighbour. The same relief decides whether a `rest` or
  `reward` room "holds nothing lethal".
- **A touch trap whose trigger lies outside its lethal band** (the deadfall: its trip vine is 54 px short of the swing
  band, D88; and the false honey fungus: its trigger zone reaches 64 px beyond its 24 px cloud, D63, [D109](DECISIONS.md#d109-a-skills-first-meeting-has-a-pocket-in-view-and-calm-and-the-false-honey-fungus-has-a-trip-and-stand-pocket-500-499)) has a
  **trip-and-stand pocket on the trigger**, a measured condition (`FirstMeetingPocketTest.tripAndStand`, asserted from the map by the deadfall and fungus pocket tests; `anExplodingStumpOrRootFailsTheTripAndStandCondition` shows the stump and root fail it): the trigger reaches at least a
  hero's body width (16 px) past the lethal band and the pocket stands at least that clear of the band. The deadfall, the false honey fungus and the thorn root and tuft (their zone reaches 64 px past the kill band; `aThornRootOrTuftMeetsTheTripAndStandCondition`) meet it; the exploding stump and root and the Bomb, whose trigger lies inside their blast, do not and are met among known beats as before. Decided by the author 2026-11-20: the measured rule decides, no trap is excluded by name. The deadfall's pocket: the hero stands on the vine, trips it, is never hit and sees the log swing past
  (`FirstMeetingPocketTest` signal `DeadfallTrap.phase()`, acting `SWING`); or stands in the fungus's zone short of its cloud and
  sees it swell and burst (signal `FungusTrap.state()`, acting `BURST`).
- **Times and retry.** D19 and D218 stand. Density fills a room, it does not lengthen it; a room whose retry passes about 15 s
  because of density is split, each half passing the band. A short room is merged or given more route, never padded.
- **Exempt, each earned:** `lesson` in `forest-0` and in the test's fixed list of lessons elsewhere (only `forest-1-lever`,
  D86), holding nothing lethal outside the tutorial; `boss` only in a room with the boss; `rest` and `reward` skip the
  minimum only in a room with nothing lethal, at most one per level.

**Workflow under D105.** On the card, before the map: list the beats in route order as `id@x`, divide the planned
mastered time by their number, and place each new element's first instance in its pocket. After building, write the
measured zero-charge time first in `Mastered route`, pin it in the route test within 0.1 s, write `Beat time` as
`seconds (TestClass)` naming that test, and for each first meeting add a method to `FirstMeetingPocketTest` that stands
the hero at the card's `pocket at x N` and names the room and the element.

**Audit (2026-11-19, verified against each room's route test).** Of the fourteen rooms the band applies to, seven passed
(`forest-1-traps` at 1.53 s per beat, `forest-1-route`, `forest-1-guard`, `forest-entry`, `forest-walls`, `forest-fissure`,
`forest-canopy`) and seven were too empty (`forest-1-mob`, `forest-1-deadfall`, `forest-1-spider`, `forest-1-bramble`,
`forest-1-climb`, `forest-1-hive`, `forest-1-tree`). The numbers are on the cards and in D105. The too-empty rooms were on the
gate's shrink-only list with `Below density`, and the forest-1 rework was tracked by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500); the spider rooms were reworked with the
snail (#329, [#504](https://github.com/jlogicgames/edgard_in_kimeria/pull/504)) first, and the other five by batch 2 below ([#507](https://github.com/jlogicgames/edgard_in_kimeria/pull/507)), so **the list was empty** and the test deleted it (no shipped room is exempt). `forest-1-traps` passed by 0.03 s
(1.534 s per beat); batch 3 split it (below, 2.00 s per beat). Five rooms met a new element late, crowded or with no safe spot that shows it
acting (`forest-1-traps` for the puffball, `forest-1-guard`, `forest-entry`, `forest-walls`, `forest-canopy`), on a second
shrink-only list under the same issue; batch 3 (below, D110) took `forest-1-traps` and `forest-1-guard` off it and batch 4 (below, D109) cleared `forest-entry`, `forest-walls` and `forest-canopy` (once its thorn vine was retimed), so the second list is empty too: **#500 is done** (batches [#504](https://github.com/jlogicgames/edgard_in_kimeria/pull/504), [#507](https://github.com/jlogicgames/edgard_in_kimeria/pull/507), [#509](https://github.com/jlogicgames/edgard_in_kimeria/pull/509) and the forest-2 batch 4), and `RoomCardsTest` no longer carries either list.

### Reworked under D105, batch 2 (#500, D107, cards approved by the author 2026-11-19)

Five rooms of forest-1, no room widened, no new element, monster or trap type, no hint text; every added beat is an element met
earlier in the level. Times are the zero-charge mastered routes of the room tests, pinned within 0.1 s.

| Room | Beats (id@x) | Time | s/beat | What was added |
| --- | --- | ---: | ---: | --- |
| `forest-1-mob` | redmob@3776, falling-branch@3984, touch-explosive@4112 | 6.75 s | 2.25 | a 32 px log (id 176, x 3728-3760) holds the RedMob, `offNeg` 3 to 4; a `FallingBranch` (id 177); an `ExplosiveStump` (id 178) |
| `forest-1-deadfall` | deadfall@5184, falling-stone@5392, redmob@5472 | 5.85 s | 1.95 | the deadfall and its trunk 64 px left; a `FallingStone` (id 179); a RedMob (id 180, `offNeg` 3) before the exit |
| `forest-1-bramble` | proximity-thorn@5872, falling-branch@6000, bramble@6160 | 9.47 s | 3.16 | `RoomStart` 5632 to 5760, `Bramble` `phase` 1.28; a `ThornRoot` (id 181, `zone` 64); a `FallingBranch` (id 182) under the shelf |
| `forest-1-hive` | hanging-hive@6440, hanging-hive@6604, spider@6752 | 8.85 s | 2.95 | a ledge `Spider` (id 183, x 6736, y 192, `offNeg` 0, `offPos` 1); its reach x 6697-6823 stays 9 px short of the exit, the strip x 6624-6697 is the bait place |
| `forest-1-tree` | none: a `reward` room | 4.95 s (fast line) | - | the beetle (id 147) left; nothing lethal; the level still ends on the crown (D80) |

- Since D173 (2026-11-30) the mobs walk their ground and notice the hero before they run. The RedMob of `forest-1-mob` has the
  property `rhythm` 9, which keeps the room's 5.23 s route (the table above keeps the times of #500;
  current ones: [rooms/forest-1-mob.md](rooms/forest-1-mob.md)).
- Since [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (2026-12-11) four of `forest-1`'s rooms stop a hero who runs blind (`BlindRunnerTest`, at most 20 of 100 tries): a pit
  in `forest-1-mob` (x 4032-4080, its stump now at x 4144), in `forest-1-deadfall` (x 5328-5376) and, until [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), in `forest-1-escalators` (x 352-416; D271's `ledges` shape has no pit, so a RedMob at the face of ledge 2 and the ledges stop the blind runner there now: 2 of 100 pass, `BlindRunnerTest`),
  and a rock behind the loose stone of `forest-1-spider` (x 7760-7792). Their routes from every start: `Forest1MobTest`, `Forest1DeadfallTest`, `Forest1EscalatorsTest` and `Forest1SpiderTest`.
- Since [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (2026-12-11) seven of `forest-2`'s rooms hold one knot each, a spot where the floor and the air are both dangerous and a
  short window lets the hero through: a second leg-hold on the far lip of `forest-entry`'s last pit (x 624), a bat between the walls of
  `forest-walls` (x 932), a pit behind `forest-fissure`'s first root (x 3264-3328) and a stone that strikes ahead in `forest-roost`
  (x 5096), a second root before `forest-hollow`'s rising swarm (x 5836), and a stone that strikes ahead in `forest-canopy` (x 2304, after
  the exploding root) and in `forest-gate` (x 10004, after the leg-hold). A blind run passes at most 5 of 100 tries in each; the way through from every start: the class of each room (`ForestEntryTest` to `ForestGateTest`).
- First meetings pinned in `FirstMeetingPocketTest`: `forest1MobTheRedMob` (room x 160, short of its range, acting `WALK`; behind the log until D336),
  `forest1DeadfallTheDeadfall` (x 5120 on the vine, acting `SWING`), `forest1TrapsTheEscalator` (x 240; renamed `forest1EscalatorsTheEscalator` by batch 3; the falling platforms
  beside it no longer count, D107), `forest1BrambleTheBramble` (x 6170, now beat 3 with a 5.42 s retry) and
  `forest1HiveTheFloorHive` (x 6420, unchanged). `forest-1-tree` needs none: a `reward` room is calm.
- Deviations from the design proposal, found in the build: the thorn root's `zone` is 64 (the load check wants at least 64 px a
  side, not 32); the hive spider sits at x 6736 with range 6736-6784 (a spider at x 6752 with `offPos` 2 would reach the
  exit, x 6832, and the load check refuses it); the measured times differ from the estimates (mob 6.75 s against about 8.1,
  deadfall 5.85 against 6.2, hive 8.85 against 9.6, bramble 9.47 against 9.5) because the walk is faster than estimated.
- Deaths (retry cost): mob 6.17 s at the stump (2.5 s on the log); deadfall 5.18 s under the stone, 4.4 s past the mob, 2.00 s in
  the swing; bramble 5.42 s blind climb; hive 3.1 to 7.5 s the hives, 6.25 s the spider.

### Reworked under D105, batch 3 (#500, D110, cards approved by the author 2026-11-20)

Two rooms of forest-1 take the last forest-1 rooms off the first-meeting list (`FIRST_MEETING_GRANDFATHERED` 5 to 3: only
`forest-entry`, `forest-walls` and `forest-canopy` remain). Known elements only, no new monster or trap type, no hint text.
Coordinates are the map's (Y grows downward, floor top y 320); times are the zero-charge mastered routes of the room tests,
pinned within 0.1 s.

| Room | Beats (id@x) | Time | s/beat | What changed |
| --- | --- | ---: | ---: | --- |
| `forest-1-escalators` (new, x 0-640) | crumble-support@160, running-platform@304, lever-wall@480 | 5.48 s | 1.83 | the first half of the old trap course; lever 33 and its overhead escalator 34 removed (a repeat with no role) |
| `forest-1-traps` (x 640-1280) | puffball@768, redmob@928, crumble-support@1088 | 6.00 s | 2.00 | the second half: the puffball moved 944 to 768 (`phase` 0 to 3.4), the RedMob 864 to 928, thorn tuft 35 removed |
| `forest-1-guard` | puffball@2375, redmob@2394, beetle@2632 | 6.50 s | 2.17 | `RoomStart` 61 x 2176 to 2208, lever 63 x 2224 to 2256, puffball 77 `phase` 2.2 to 2.52: every route 0.32 s shorter, the beetle's retry 6.08 to 5.82 s |

- Split (map): `Room` 220 `forest-1-escalators` (0, 0, 640, 368) with `RoomStart` 221 (32, 272) and `RoomExit` 222 (608, 272, 16 x
  48), inserted in the `Rooms` layer before `Room` 43 (the layer order is the play order); `Room` 43 `forest-1-traps` is
  (640, 0, 640, 368) with `RoomStart` 44 (656, 272); walls 223 (x 624) and 224 (x 640), floor 3 cut to x 0-640 and a new
  floor 225 at x 640-1024; the seam tiles (columns 39 and 40 of the `Background` layer) copy columns 219 and 220, another forest-1 seam, so
  both solid walls are drawn; the foreground group of the old room was split into `foreground-forest-1-escalators` and `foreground-forest-1-traps` (D110); the bushes 41 and 42 moved to x 560 and 832. No other room moved; ids 33, 34, 35 are gone.
- Puffball first sight (D84): the clock starts at the room's entry at `phase` 3.4, so the cloud is out at the entry, sinks at
  0.6 s, the straight walker is in its column at 0.8 to 1.13 s in the calm (no wait) and the swell comes at 2.8 s, the next
  cloud at 3.6 s. The guard room's puffball is the opposite on purpose: its first death is deterministic (D68).
- First meetings pinned in `FirstMeetingPocketTest`: `forest1EscalatorsTheEscalator` (x 240; was `forest1TrapsTheEscalator`),
  `forest1TrapsThePuffball` (x 744, acting `CLOUD`: the puffball does not move or act, so `signals()` reports its phase) and
  `forest1GuardTheBeetle` (x 2550, the tunnel's mouth, acting `NOTICE`).
- Deaths (retry cost): the trap course 6.58 s at the log (12.73 s before the split); the guard room 1.37 s in the cloud on the
  first walk-in and 5.82 s in the beetle's burst after the mastered melee.
- Changed assertion: the guard room's entrance-to-cloud clearance, 140 to 117 px (D68, Update; the rule it stands for holds).

### Reworked under D105, batch 4 (#500, D109, cards approved by the author 2026-11-20)

The three forest-2 rooms on the first-meeting list. No room added, widened or moved; no new element, monster or trap type; no hint
text. Times are the zero-charge mastered routes of the room tests, pinned within 0.1 s. Map ids are in the room maps of `forest-2` (`assets/tiles/forest/<room>.tmx`, listed in `forest-2.level`; before #977 in `forest-2.tmx`).

| Room | Beats (id@x) | Time | s/beat | What changed |
| --- | --- | ---: | ---: | --- |
| `forest-entry` | yellowmob@192, bat-enemy@352, leg-hold@496, bat-enemy@672 | 8.37 s (6.83 s with the Bomb, before D128) | 2.09 | the step (Collisions id 6) became a 32 px cover at x 112-144, drawn with the step's end caps (tiles 26, 28, row 19, cols 7-8); the YellowMob (id 50) stands on the floor (Tiled y 304), `offNeg` 6, `offPos` 0 (it wakes for a hero centre in x 96-192, stops against the cover); Bat 41 moved from x 272 to x 352; the twig moved from the old step to col 14, on the floor at pit 1's lip |
| `forest-walls` | branch-climb@880, yellowmob@1040, redmob@1136 (until #545: wall-jump@912 in the first place, 7.45 s, 2.48 s per beat) | 5.55 s | 1.85 | YellowMob 16 moved from x 832 to x 1040 (`offNeg` 0, `offPos` 1); RedMob 60 `offNeg` 5 to 2 (wakes from x 1104); bush 132 moved from x 1040 to x 944 |
| `forest-canopy` | redmob@1472, false-honey-fungus@1672, thorn-vine@1896, touch-explosive@2064, falling-stone@2224 | 9.48 s | 1.90 | Bat 65 (x 1760) removed; the vine's `phase` 0 to 2.77 s |

- First meetings pinned in `FirstMeetingPocketTest`: `forestEntryTheYellowMob` (x 72, short of its range, acting `WALK`; behind the cover until D336; Bats 41 and 43 are
  known and in view, neither reaches it), `forestCanopyTheFalseFungus` (x 1640 in its
  trigger zone, acting `BURST`, D109) and `forestCanopyTheThornVine` (x 1848, acting `SWING_LEFT`).
- `forest-entry`'s mastered route jumps the cover and stomps the YellowMob, which stands about 40 px short of the cover when the hero is
  airborne (it stops chasing a hero who is not at its height); since D336 the cover holds it no more: a chase hops over it.
  History: until [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) moved its coins to `forest-copse-den`, the all-coins route (12.02 s since D128; 12.05 s before it, 10.40 s before that) waits on the ground while Bat 41 is within 40 px (a `RoomReplayTest` helper, `batClose`, since removed): the coins at
  x 336 (floor) and x 368 (platform 3) lie under and beside the Bat's column: a hero who wants them waits under the Bat, a risk-and-reward choice.
- `forest-walls`' route swords the YellowMob rather than stomping it from wall 45 (7.45 s against the estimate of about 8.8 s). Since #545 (D116) the wall jump is gone: the route climbs a tree, leaps on to the second wall and stomps both mobs (5.55 s, `ForestWallsRoute`; `ForestWallsTest` asserts that both die to the stomp and bounce, never the sword), and the room has no first-meeting pocket.
- **The thorn vine's retry (phase retimed).** The vine is now beat 3, so D105 asks a retry of at most 6 s. With `phase` 0 the cheapest death
  was **6.45 s** (the Phase 1 estimate of about 5 s was the mastered hero's arrival, not a death), so the vine's `phase` (id 127) went from 0 to
  **2.77 s**. Scanned over 0 to 4.4 s in 0.1 s steps (0.01 s steps from 2.65 to 2.85) with a walker held 0 to 269 frames at the entrance: slack and retry
  trade one frame for one frame. At 2.77 s the mastered pace still passes with no wait (a walker held 0 to 35 frames, 0.6 s, passes; was 0.85 s at
  phase 0) and the cheapest death is **5.93 s** (held 36 frames; phase 2.9 would give 0.45 s and 5.80 s, phase 2.7 0.65 s and 6.00 s, no margin), hero
  hit (`ForestCanopyTest.theCheapestDeathAtTheVineOnTheMasteredPaceIsPinned`, asserted at most 6 s). The vine swings all the time and is in view (any part of its sweep) for
  **4.90 s** before the mastered hero's body reaches its swept area, more than its 4.5 s period, swinging both ways to its full amplitude
  (`ForestCanopyTest.theVineIsSeenSwingingForAFullPeriodBeforeTheMasteredHeroCanReachIt`); its whole sweep is in view for 2.27 s of that. The mastered route stays 9.48 s (1.90 s per beat); the
  fungus pocket and every other pin are unchanged. `forest-canopy` left `FIRST_MEETING_GRANDFATHERED`, which was then empty (ceiling 0, with batch 3) and has since been deleted.

## forest-entry entrance moved for density (#617, D172)

The halved warnings shortened `forest-entry`'s mastered route from 6.38 to 5.97 s: 1.49 s for each of its four beats, under
D105's 1.5 s. On 2026-11-30 the author chose to fix the room and keep the rule. In `forest-2.tmx` the `RoomStart` (id 89) and
the `Player` spawn (id 3) moved from x 40 to **x 34**. The foreground reed stem at the room's left edge (`rise-reeds`, id 1539,
and its foot 1540) moved 1 px left, from x -40 to x -41, because it came within rule B's
margin of the hero at the new start (`validateParallax`). No beat, hazard, solid, exit or pocket moved. Real input, hazards on,
three identical attempts each (`RoomReplayTest`):

| Route | Entrance x 40 | Entrance x 34 |
| --- | ---: | ---: |
| required (beat time) | 5.97 s | 6.02 s (1.505 s per beat) |
| all coins | 9.92 s | 9.90 s |
| collection return | 5.40 s | 5.45 s |

The leg-hold is first reached at 3.30 s. Moving only the exit's left side (x 704 to 712) did not lengthen the required route:
the mastered hero reaches the exit from above, against the wall, so its fall into the exit sets the time. Not yet played in
the running game since the move ([#617](https://github.com/jlogicgames/edgard_in_kimeria/issues/617)). **Update (2026-12-28):** the author has played `main` at 04b1b3e6
and seen it all; device and rooms not named.

## forest-entry second Bat removed (#716, D180)

On 2026-12-01 the author chose to remove Bat 43 (id 43, x 672) from `forest-2.tmx`, so that no jump over pit 2 can meet a
monster ([D180](DECISIONS.md#d180-forest-entry-loses-its-second-bat-no-jump-over-pit-2-can-meet-a-monster-716-2026-12-01-amends-d105-d128-d166)).
Nothing else in the map changed. Real input, hazards on, three identical attempts each (`RoomReplayTest`):

| Route | With Bat 43 | Without it |
| --- | ---: | ---: |
| required (beat time) | 6.02 s, 4 beats (1.505 s per beat) | 5.45 s, 3 beats (1.82 s per beat) |
| all coins | 12.97 s | 12.40 s |
| collection return | 5.45 s | 5.45 s |

Evidence limit: scripted routes only.

## Leg-hold and lance root: the two replacements (#561, #562, D128, D129)

`forest-entry`: the Bomb (id 54) became a `LegHold` (same id 54) on the floor at x 496-528, where the stair's jump lands (the ledge x 416-480
is not on the required route, which walks the floor under it). Bat 43 moved from x 512 to x 672 (`offNeg` 1, `offPos` 0: patrol x 656-688)
so that the leg-hold's first meeting has 96 px of clearance. The mastered route stands at x 478 (hero centre, 16 px short of the teeth)
until the jaws snap empty, then walks over them shut: **8.37 s** required (6.83 s before, `RoomReplayTest`, three identical attempts), 4 beats
at 2.09 s per beat, 12.02 s all coins. The leg-hold is beat 3, reached at about 4.6 s (pinned in the route test of `RoomReplayTest` as the card's retry) (the retry of a death at its teeth); its pocket is pinned by
`FirstMeetingPocketTest.forestEntryTheLegHold`. The `Bomb` is gone from the map; its two gameplay tests run on `bomb-test.tmx`.
`forest-fissure`: both `EmberFissure` objects (ids 151, 152) became `LanceRoot` with the same properties, so every number of the room is unchanged
(`ForestFissureTest`, `RoomReplayTest` 9.30 s at the time; #705 re-measured it). Cards: [ROOM_CARDS.md](ROOM_CARDS.md), [TRAPS.md](TRAPS.md).

## forest-entry split (#376, D72)

Objects 116-119 (practice stone, carryable torch, practice lever and its torch) and 123/124 (ladder and its lever) are
removed from `forest-2`, and `forest-entry` is split at **x 736**: `forest-entry` x 0-736 (exit x 704-720, wall x
720-736, its D24 `controls` hint zone, Hint 126, removed) and the new `forest-walls` x 736-1280 (wall x 736-752, entrance x
752, 272). The 56 px of floor between the Bomb's blast (x 632-696) and the second YellowMob's patrol could not hold an
exit, two walls and a safe entrance, so that YellowMob's left patrol is shortened (`offNeg` 5 to 1, left end x 816).
The floor block x 608-1280 is cut at x 736; trunk tiles mark the new seam as at the other room seams; bush 131 moves
from x 700 to x 768 (it sank into the new wall). The Bat ledge (x 416-480) is still reached from the platform stair (it no longer holds the Bat since #417);
the collection-return replay collects the Bat in `forest-walls`. Cards: [ROOM_CARDS.md](ROOM_CARDS.md).

Measured (`RoomReplayTest`, real input, hazards on, three identical attempts): `forest-entry` **6.80 s** required,
**10.40 s** all coins; `forest-walls` **8.80 s**; `forest-canopy` unchanged 9.48 s; collection returns entry 6.12 /
6.12 / 6.12 s (it was 6.72 / 6.12 / 6.12 s while the Bat stood on the entry ledge; the Bat left in #417), walls 7.32 s on every trip (the Bat is now taken there, on the way), canopy 9.62 / 9.48 / 9.48 s. The worst retry in the Forest drops from about 16 s to
about 9 s. `forest-2.tmx` SHA-256 after #417 (Bat moved, nothing else): `52391071515f322a082b41a9cc72610736d28e0407a790b4b0136f06047c59ea`. The carry, lever and
ladder hint tests that used the removed objects run on `core/src/test/resources/tiles/practice-test.level`,
a small fixture with the removed practice objects (116-119), the ladder (123/124) and a `controls` zone in its first room. Checked in the running game (camera at the seam, tile look) by playtest 2 and the author, 2026-11-24: [#428](https://github.com/jlogicgames/edgard_in_kimeria/issues/428).

## A room stops a blind runner (D228)

A hero who holds right, jumps at random and pulls every lever must rarely reach a room's exit: out of 100 seeded runs at most
20 in `forest-1`, 5 in `forest-2`, 1 in `forest-3` and 0 in `forest-4` (limits of [D219](DECISIONS.md#d219-the-forest-is-five-levels-that-grow-longer-and-harder-2026-12-11-amends-d3-d6-d8-d105-d199-d205-d218), checked by [D228](DECISIONS.md#d228-a-room-must-stop-a-blind-runner-2026-12-11-details-d105)).
`BlindRunnerTest` runs every main-route room but the tutorial's and the boss's; the rooms over their limit today stand in its `RATCHET`,
whose numbers may only go down. After building or changing a room, run `./gradlew :core:test --tests '*BlindRunnerTest'` and read
`core/build/reports/blind-runner.txt`: it says where the runs die. A room most runs leave alive needs a threat where they get through,
and one that kills them all at its first object leaves the rest of it unmeasured.

How hard a room is for an imprecise hero (the share of tries that get through) and how long the author's run of the Forest takes are measured by `RoomDifficultyTest`,
a measure and no gate ([#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013); how to run it and what its numbers are: [DEVELOPMENT.md](DEVELOPMENT.md#how-hard-a-room-is-and-how-long-the-author-takes)).

## Difficulty rises, and falls back after a peak (D347)

The author's first rule of difficulty ([D347](DECISIONS.md#d347-difficulty-rises-and-falls-back-after-a-peak-781-2026-12-31-amends-d105)), as in the 1994 original: it rises from room to room and level to level up to the peak at a world's end. After that tension comes a fall:
the next world begins lower than the peak and climbs past it (`swamp-1` is about `forest-3`, `swamp-2` is harder than `forest-4`). A number measured for one world is no ceiling for the next:
when a new room breaks a limit because it asks more, ask whether the limit belongs to an earlier world before taking a threat out. What stays in every world is that a
trap is seen before it fires (D71), a way through exists from every start, and a room keeps to its 20 s (D218).

## A blind run fails: opposites, striking ahead, the knot (D220)

The author's tools for a room that holding right cannot pass ([D220](DECISIONS.md#d220-a-blind-run-fails-colliding-opposites-striking-ahead-and-the-knot-2026-12-11-details-d219)); the gate is the blind runner above (D228).

- **Collide opposites.** Right after a trap that punishes stopping (a falling stone) stands one that punishes running (a swarm);
  a pit, a stake and a swarm are taken in one jump.
- **Strike ahead.** A trap aims where a steadily running hero will be, and stopping saves him. It is seen before it fires (D71),
  and a stone that strikes ahead looks different from one that does not ([TRAPS.md](TRAPS.md#the-stone-that-strikes-ahead)).
  With the longer-warnings assist the strike lands behind a runner; blind runs are measured without it.
- **Uneven ground** (bumps, ledges, pits) grows smoothly through the Forest and always comes with a trap, never alone.
- **The knot** is a spot where floor and air are both dangerous and only a short window lets the hero through. The plan asks for
  one in each room of `forest-2`, two in `forest-3` and three in `forest-4` ([FOREST_PLAN.md](FOREST_PLAN.md)). Write them on the
  room's card. A knot uses only threats the player has met, so it never stands in a first meeting's pocket (D105). No gate counts
  knots: the author decided on 2026-12-22 that the blind runner is the gate, so a card's knots are checked by review.
- The falling branch is the exception to striking ahead: in `forest-0` and `forest-1` it keeps falling behind a walker.

## A room asks for jumps (D271)

Every ordinary room makes the player jump on its mastered route: at least 3 required jumps in `forest-1`, 4 in `forest-2`, 5 in `forest-3` and 6 in
`forest-4`. From `forest-2` on, one **chain** too: required jumps in a row with a threat beside them, 2 in `forest-2` and 3 in `forest-3` and
`forest-4`. The tutorial, a `lesson`, the boss's room, a `rest` or `reward` room and the caves are outside it (what the exemption carries: a lesson and a
calm room put nothing at stake; a cave is a side trip under D205 and asks for no jumps, decided by the author on 2026-12-22, [#1090](https://github.com/jlogicgames/edgard_in_kimeria/issues/1090)).

- **A jump is required** when without it the hero cannot be where he lands: he lands at least 12 px higher (a ledge or step; there is no step-up), a
  block on the floor under the arc rises at least 12 px (a log), a column under the arc has no floor (a pit), or a floor trap stands under the arc. A hop on flat floor is not counted.
- **A chain** is required jumps in a row, each take-off within 32 px of the last landing (no flat floor to stand on between them), with a lethal object
  other than the thing jumped (a swarm, a thorn, a stone, a monster) within 96 px of the whole chain. The card names it (`Jump chain: N beside <id>`).
  In `forest-2` a jumped thorn root counts as a threat of its own chain (D310, #1004; `JumpRules.FOREST_2`): a proximity thorn must be jumped and strikes a hero who is near it,
  and no other floor trap changes. `forest-roost`'s chain of 3 (log, log, thorn root) needs it: without it the same route measures a chain of 1 (the two log jumps end about 58 px from the root,
  which is not a threat then, and the beetle and the stone stand more than 96 px from them).
- **Measured, not guessed.** The room's own class, which the card names, runs the route and asserts the counts: in a class on `testsupport.RouteHero` `jumpsAndChain(room, hero)` or the last two
  arguments of `everyStart` and `startZero` give them, counted by `JumpRules` with `RouteJumps`;
  `JumpRules` has no rules for `forest-1`, whose classes call `RouteJumps.observe(player)` once per frame and assert `required` and `longestChain`. `RoomRulesTest` reads the card and that source.
  The route is the scripted mastered one that pins `Beat time`; a jump the script makes that nothing needs is not counted.
- **Beside D105, D167 and D220.** Plain geometry still is not a beat (D105): a pit or a ledge gives a required jump, not a beat, so a room keeps its three
  beats of two elements besides. A floor trap on the route is both: a beat and, when it must be jumped, a required jump. Passages stay at least 48 px (D167)
  and uneven ground still comes with a trap (D220). A jumping stretch carries threats and is no padding (D218); the room stays under 20 s at its slowest start.
- **The ratchet.** `RoomRulesTest.JUMP_RATCHET` lists the ordinary rooms that were below the rule when it landed; it may only shrink as
  [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974) and
  [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975) rework `forest-1`, `forest-2` and `forest-3`, and a room that passes must leave it (the rooms of `forest-1` have left it, #973, and those of `forest-3`, #975; so have those of `forest-2`, #974 and #1004; the ratchet is empty).
  `forest-4` is built to the rule from its first room ([#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)).

## A tread under floor decor is one column wide when a stick on it would read too dark (D177, #975)

The floor decor installer (`tools/floor_decor.py`) lays mushrooms and sticks on the floors by a typed pattern, the floors of the rows y 240 and y 256 first. A two-high stick
on a tread at one of those heights can measure a body under the decor floor of 0.08 against the far scenery (`check_contrast.py`, `validateContrast`: 0.070 to 0.077 for
a curled and a forked twig in `forest-tumble`, `forest-wolfrun` and `forest-quill`). Where a stair of the rework would carry one, that tread is **one column wide (16 px)**:
the 14 px hero still stands on it and the installer lays nothing there. No gate is relaxed and no piece is exempted. Built this way: the third tread of the stairs of
`forest-tumble` (room x 272) and `forest-wolfrun` (room x 1120), and the first step of `forest-quill` (x 1280 to 1296 of the room); a hero may also hop over such a tread, as the scripted
route of `forest-wolfrun` does. The installer's turn counter moves every later stick when one is placed or lost, so after any change of a floor run `python3 tools/floor_decor.py`
and `validateContrast` again and read the floor pieces by name, not only the room that changed.

## A room's shape (D272)

Each card names the room's **shape** from one fixed list. In a level, no two rooms in a row have the same shape and no shape is used more than twice
(the boss's room and the caves are left out of the sequence; the tutorial is not judged). The list, each with what in the map makes a room that shape:

| Shape | The test | Checked against the map |
| --- | --- | --- |
| `flat` | the ground has no pit and no step over 16 px | yes |
| `ledges` | no pit, at least one step over 16 px, and the ground ends within 48 px of where it began | yes |
| `rise` | the ground ends at least 48 px higher than it began | yes |
| `descent` | the ground ends at least 48 px lower than it began | yes |
| `pits` | at least one pit (a run of columns with no floor) | yes |
| `bumps` | six or more steps in the ground: a rolling floor | yes |
| `shelves` | two or more one-way platforms to stand on over a drop or a fall | yes (two platforms) |
| `climb` | the route gains height by ladders, branches or a lift, not by the ground | card |
| `shaft` | a tall, narrow room whose route is mostly vertical | card |
| `tunnel` | a low ceiling over the route | card |
| `arena` | the boss's room only | role |
| `cave` | a side room only (D209) | role |

A card writes the shape first, then a few words (`| Shape | pits, two gaps and a ledge |`); `RoomRulesTest` reads the first word. The ground is
the top of the solid stack joined to the map's bottom per 16 px column, one-way platforms and walls left out (the same measure as `docs/PLAYTEST_7.md`). `RoomRulesTest.SHAPE_RATCHET` lists the levels whose rooms await the rework (none: `forest-1` left it with #973, `forest-2` with #974 and `forest-3` with #975); it may only shrink, and a
level that passes must leave it. The shape comes with the card, before the map (`kimeria-room-design`).

## Replay budget (#70)

An ordinary room takes **5 to 10 seconds of mastered traversal between recovery
points**, a large combination up to about 17, and **20 seconds is the ceiling**
(2026-12-10, [D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19)), plus a separate **about 60 seconds of first-time
learning until the first successful exit** (2026-10-20, D19). The latter includes
observation, planning, failed attempts and the successful traversal; do not add
the traversal on top. Measure required
and all-pickup routes separately. Do not pad a shorter room.
These are level-authoring targets, not player deadlines: exploring,
learning, and taking longer never cause
a failure or penalty. A room may span several screens. Split or rework an overly
long replay; do not exempt a long segment by calling it optional.

The measurements below retain their original 20/30-second criteria as historical
evidence. `RoomReplayTest` still uses those original limits on the existing maps;
this documentation update does not claim that the test constants or maps changed.
Synchronize the measurement checks when implementing new campaign rooms.

This mastered-route budget is different from first-time learning with observation
and failed attempts. The future campaign's levels a stage
([D219](DECISIONS.md#d219-the-forest-is-five-levels-that-grow-longer-and-harder-2026-12-11-amends-d3-d6-d8-d105-d199-d205-d218),
[D338](DECISIONS.md#d338-the-swamp-and-its-first-level-what-is-chosen-2026-12-31-details-d104-d129-d151-d332)), its rooms a level and these
times are planning assumptions, not verified reference-game averages. The
former 3–5-minute first-learning hypothesis is superseded. See
[pacing and measurement](GAME_DESIGN.md#pacing-and-duration). Record both metrics
separately before changing a room boundary or the replay target.

For first learning, observe a player unfamiliar with the room and record active
time from usable entrance input to the first successful exit, including retries.
Record deaths, required/optional routes and presentation downtime separately.
Sixty seconds is a hypothesis for an ordinary room, not a time limit or a required
result for every player, boss or optional challenge.

Measure from the first frame in which the player can act at the entrance to
first overlap with RoomExit or the final Checkpoint. Include deliberate waiting,
combat, interaction and backtracking in **real elapsed play time**. The historical
2026-10-14 results below included bat-induced slow motion; the current gameplay
does not. Exclude loading, pauses, the death/respawn presentation before input
returns, room fades, and the final Checkpoint's disappearance delay. Do not
include failed attempts or initial discovery in a mastered-route measurement.
Record collection detours separately instead of adding them to the required route.

### Reference measurements — 2026-10-14

The shipped maps at revision `f174d8d` (PR #76) were exercised with the production
`Level.update` and `Player.update` logic by `RoomReplayTest`. The driver sends
ordinary A/D/J/K keyboard input at 60 frames per real second. Enemies, lethal
contact, bombs, quicksand, moving/falling platforms, triggers, and 0.5-speed bat
proximity remain enabled. Invulnerability and trap assist are off. Each route
succeeds on a fresh attempt and repeats twice after `resetCurrentRoom`, with the
same elapsed time and no deaths. Both collection routes collect all three room
coins. The `forest-1` trap course has no collectables, so it needs no separate detour (the route room's refill detour is measured in its own section).

| Level / room | Width | Required route | All room coins | Result |
| --- | ---: | ---: | ---: | --- |
| `forest-1` / `forest-1-mob` (room 1 since #375, D85, 2026-11-17) | 1216 px since #1105 (D303: two thorn roots), 1184 px since #973 (800 px before) | 8.20 s since #973 (D271: a second pit, a ledge, the stump and the refill 320 px farther), 5.23 s since D166, log jumped onto the mob, pit ([#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946), 2026-12-11) and stump jumped (6.75 s before D166) | None (one fireball refill) | Within 20 s |
| `forest-1` / unmarked room (the old 1280 px trap course, 12.27 s since the D58 traps, split by #500, D110) | 1280 px | 11.58 s (historical) | None | Within 20 s |
| `forest-1` / `forest-1-escalators` (room 3 since #500, D110) | 1072 px since #973 (640 px before) | 8.67 s since #973 (D271: three 32 px ledges, the RedMob and the stump, +3.74 s), 4.93 s with the pit ([#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946), 2026-12-11), 4.68 s before (5.48 s before D166) | None | Within 20 s |
| `forest-1` / `forest-1-traps` (room 4 since #500, D110) | 1120 px since #973 (640 px before) | 8.58 s since #973 (D271: three bumps and a second puffball, +3.73 s), 4.85 s before, 5.03 s (6.00 s before D166) | None | Within 20 s |
| `forest-1` / `forest-1-lever` (room 3 since #418, D86, 2026-11-17) | 640 px | 7.48 s since D166 (8.43 s before; ride, pull, drop, climb) | None | Within 20 s |
| `forest-1` / `forest-1-route` (room 4 since #418; #187, D67, 2026-11-15) | 832 px | 10.72 s since D166, bat by sword (16.90 s with the refill detour) | None (one fireball refill) | Within 20 s |
| `forest-1` / `forest-1-guard` (room 5 since #418; #104, D68, 2026-11-15) | 1248 px since #973 (768 px before) | 8.77 s timed melee (the floor) since #973 (D271: a 48 px pit and two shelves over a 256 px pit after the beetle, +3.74 s); fireball 8.27 s; roof 9.87 s (9.77 s before [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330); 5.03, 4.53 and 6.05 s before #973; 5.22 s since D166) | None (the roof's refill moved into its cave, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | Within 20 s |
| `forest-3` (now `forest-2`) / `forest-entry` | 1280 px | 17.60 s | 20.27 s | Within 20 / 30 s |
| `forest-3` (now `forest-2`) / `forest-canopy` | 672 px | 5.17 s | 5.47 s | Within 20 / 30 s |

The revised canopy is 608 px shorter than its previous 1280 px layout (47.5%).
Its required route has no bomb or quicksand; the ascending platforms and their
optional pickups remain. The first two rooms already meet the budgets and need
no additional split for replay cost. The author reviewed the earlier test version
in play (2026-10-20, #73/#75). The later teaching-layout spacing has a separate
uncompleted human check; see
[Teaching order and walkthrough (#73/#75)](#teaching-order-and-walkthrough-7375).

The required routes run forward, jumping obstacles and hazards, using normal
sword attacks near grounded enemies and wall jumps at tall walls (the wall jump was removed later, [D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)). In `forest-1`,
K activates the wall trigger before reaching the level exit. The forest-entry
collection route waits 40 frames (0.67 s, included in its time), takes the coin
behind the entrance, follows the raised route to the upper coin, then returns
from about x=400 to x=330 for the ground coin before continuing to RoomExit.
The canopy collection route follows the ascending platforms before dropping
back to the ground coin and Checkpoint. The exact press thresholds and route
control are executable in `RoomReplayTest`; they are a reference successful
route, not a claim that beginners will finish at these speeds. The fresh collection
measurements assert coins, not a complete Bat/Mushroom collection route. Artifact
return checks below are separate and start from secured, seeded state.

Reproduce all five measurements with:

```sh
./gradlew :core:test --tests '*RoomReplayTest'
```

These are **headless gameplay measurements**, not a recorded human playtest.
Texture/font rendering and camera drawing are omitted; the shipped level
was loaded as is (then `forest-1.tmx`; until #430 an alias skipped its decorative sky and rain).
Map contents and all gameplay objects are retained.
This measures the replay cost at 60 fps. The author has since played the rooms by hand and
accepted visual readability and input comfort for the test version (2026-10-20, #75);
behaviour at other frame rates is deferred to [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md).
When map geometry or gameplay timing changes, rerun the affected automated routes
and record new timings as part of that change.

Measured map SHA-256 values:

- `forest-3.tmx` (now `forest-2.tmx`): `bf227d733af41d97f575b1d16bcebb6cf408590b26f19510942ffc19f2b88f96`
- `forest-1.tmx`: `1ae0a0ce7b92582010462d55b7688385974e831ae34de904a5f542249a02206e`

## Completed test-version review and historical evidence

### Artifact checks (#72)

The author accepted the existing Bat and Mushroom positions as final for the MVP on
2026-10-19: Bat is object 94 at (448, 240), Mushroom is object 95 at (1728, 208) in
`forest-3.tmx` (now `forest-2.tmx`); the author moved the Mushroom into `forest-fork-den` on 2026-12-05 ([#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856)). Keep these placements; no relocation or additional artifact challenge
paths are planned for this MVP. Collection remains optional for completion.

The pre-release artifact checklist is maintained in [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#rooms-pickups-and-traps).

Verification on 2026-10-15: automated tests cover gameplay contact, duplicate pickup,
two-frame animation cadence, no/partial/full collection, room rollback, securing items
at both room and level exits, cross-level identity/retention, and level restart. The full
secured forest set gives no automatic combat bonus. The optional consumed elixir
instead multiplies weapon damage by 10 (#82/#83/#84). A hidden desktop GL render check confirmed upright sprites, both animation frames,
and the single HUD row after a six-digit coin count. This is an isolated rendering check;
full traversal/readability was accepted in the author's human playthrough (2026-10-20).
Current boss validation is recorded in [BOSS.md](BOSS.md).

### Bomb warning checks (#71)

The pre-release bomb checklist is maintained in [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#rooms-pickups-and-traps).

Verification on 2026-10-14: automated tests cover standard/assisted timing,
settings changes during warning, repeated contact, square corners/edges, tint
alternation and batch color restoration, damage at detonation, and active/queued
effect cleanup on retry. Headless tests alone do not establish in-game warning
readability; the author's playthrough of the rooms (2026-10-20) accepted it for the
test version.

Explosion shader follow-up on 2026-10-14: retain the original upward fire/smoke
shapes and palette. Place the origin at 85% of the 64x64 quad's height, aligned
with the art-sized hitbox's bottom in world space, excluding the sprite frame's
transparent bottom row. Fade just above that baseline, with no visible pixels
below it. This leaves room above for rising smoke. Use soft border transparency and a fade to zero before
removal. The cosmetic quad is shifted upward; the centered lethal square remains
64x64. A WebGL render check with the actual `quad.vert` and `bomb_explosion.frag`
sampled 61 lifetime positions: compilation/linking succeeded, no GL errors,
transparent outer edges throughout, and a fully transparent final frame.
An early/middle/late visual comparison confirmed the original plume rising from
the lower part of the quad. The noise loops and draw size are unchanged. This is
an isolated shader check, not a full gameplay playtest.

Actual desktop capture follow-up on 2026-10-14: running `forest-3` (now `forest-2`) at a 0.001 s
world step reproduced the below-ground explosion at approximately 0.05 s into
the effect. The shader-only check missed libGDX's `TextureRegion` adjustment of
a 1x1 texture to UV 0.25..0.75. That moved the 0.85 ground origin outside the
quad. `Shaders.whiteQuad` now explicitly restores full 0..1 coordinates, keeping
the Y-down flip. A second desktop capture at the same effect time shows fire
above the ground at the original bomb location. Actual GL texture coordinates
were checked at runtime; `ShadersTest` also guards against the 1x1 inset.

### Room transition checks

The pre-release transition checklist is maintained in [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#rooms-pickups-and-traps).

## Rhythmic traps (#234, D46)

Objects go in the `SpawnPoints` layer of the room that owns them, like every trap. The tests
use the maps of `core/src/test/resources/tiles/rhythm-test/` as the worked example.

| Type | Size | Properties (default) | Notes |
| --- | --- | --- | --- |
| `Puffball` | 16×16, base on the floor | `period` 4.0 s, `phase` 0 s, `cloud` 1.0 s | cap swells 0.4 s (0.8 s with the assist), then a 1.0 s lethal cloud, then calm |
| `ThornVine` | 24×40, top edge is the anchor | `period` 4.5 s (min 3.5), `phase` 0 s, `amplitude` 50° (35-60) | lethal lower half only; the stem is harmless |
| `FallingPlatform` | 32×16 | `skin=log` | the rotten log; behaviour unchanged |
| `HangingHive` | 24×32, top edge is the bough | `period` 4.0 s, `phase` 0 s, `curtain` 1.0 s | shakes 0.4 s (0.8 s assisted), then stingers fall from the mouth (top + 26) at 240 px/s for `curtain` s to the first solid under it; an 8 px band (D90) |
| `EmberFissure` | 16×12, top edge 4 px above the floor line | `period` 3.5 s, `phase` 0 s, `jet` 1.0 s (0.6-1.5), `height` 96 px (48-128, multiple of 16) | glows 0.4 s (0.8 s assisted), then an 8 px fire column rises from the floor line in 0.1 s, holds, sinks in 0.2 s; through one-way platforms, cut by a solid block (D91) |

**Period and phase.** Time starts at the room's entrance and again on every retry, so the
authored `phase` is also what the hero meets on every attempt: the first cloud or swing a
newcomer reaches is always the same one. Use `phase` to keep neighbouring traps out of step,
never to hide a trap behind a rhythm that is only passable by luck.

**Safe-window minimum.** `Puffball`: `period >= cloud + 0.8 + 0.8` (the longest assisted swell
plus 0.8 s of calm); the load fails otherwise. The hero crosses the 38 px column in about 0.38 s.
Never put two puffballs closer than a crossing apart on one line unless their phases leave a
common safe window; test any chain with the walker harness in `RhythmTrapsTest`. `ThornVine`:
floor 68 px below the object's top edge (64 px for the 22 px body, D166); the vine must hang clear of the room's walls and
ceiling (swept area is `length + 4` px each way from the anchor, the load fails if it leaves the room).
With that recipe a blind walk's safe window is 1.35 s of each 4.5 s in the fixture (`RhythmTrapsTest`, at least 1.0 s), so a
careful hero waits at the edge, watches the swing lift the tip, and runs under.

`HangingHive`: `period >= curtain + depth / 240 + 1.2 + 0.8`, where depth is the band from the mouth to the solid (at least 32 px); the load fails otherwise. Over open floor the pass takes about 0.2 s; over a ladder the climb must fit between the last stinger leaving the foot and the next head reaching the top (2.94 s for a 112 px ladder, a 182 px band and a 4.5 s period, as in `forest-1-hive`; measure any new layout with the climber in `HangingHiveTest`). From the floor a stone reaches the body only by a jump-throw; a fireball only from a standing place level with it.

`EmberFissure`: `period >= jet + 1.2 + 0.8`; the load fails otherwise, and also without a solid floor (not a one-way platform) under all 16 px at the floor line, or when a solid block above cuts the column below 32 px. Over open floor the pass takes about 0.2 s and the way is open for `period - jet` (2.5 s at the defaults). A one-way branch over the fissure is pierced by the jet: a hero who waits beside the 8 px column and crosses right after a jet climbs over it with time to spare (`EmberFissureTest`, the branch step: 3.75 to 6.73 s after any start delay); measure any new layout with that climber.

**Never over a place the hero must stand.** The load (and `check_tiled_links.py`) rejects a trap whose danger area, over its whole rhythm, touches the room entrance body, the room exit or a checkpoint of the room.

**Retry and fairness (D26).** A death resets the room, including the rhythm. Both traps can be
passed with ordinary controls, no ammunition and no precise jump; neither needs a bypass. The
swell and the swing are the warning (D7); the assist lengthens the swell only, never the swing.
Keep a rhythmic trap within one screen of its approach so the hero can watch it before committing.

**Hint zone advice for #235.** Put a `Hint` zone before the trap (a full crossing length back)
whose text names the tell, not the answer: the cap swells before it bursts, wait for the cloud
to clear; the vine is only dangerous low, pass while it is swung to the side. Add no text before
the hero can see the trap move. The puffball and the vine have no hint text of their own; the tutorial's trap hints are `HINT_TRAP_PLATFORM` and `HINT_TRAP_STUMP` (#235, D48).

## Teaching order and walkthrough (#73/#75)

**Historical order (D72 audit, 2026-11-16).** This walkthrough was written when `forest-2` was played before
`forest-1`. Since #193/D32 the play order is `forest-0` → `forest-1` → `forest-2`, so `forest-1-traps` now meets the falling
platforms, then the RedMob beside the first running escalators and fireball refill. The rule "teach
alone, then combine" stands (it is part of D72); the `forest-1` layout below is corrected by [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375).
The `forest-entry` tables below describe the map after [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376) (2026-11-17): the practice objects are gone and
the room is split at x 736 into `forest-entry` and `forest-walls`.

Rule for the two levels: teach each of stomp, sword, falling platforms and bombs where
it is the only new thing on screen, on forgiving ground and without a required timing
test, then combine. `forest-3` (now `forest-2`) (level one) teaches; `forest-1` (level two, the finale)
combines. Optional routes stay separate from required progression; nothing here is
tuned around coins, and no coin or artifact was added, moved or removed.

Current teaching-layout identity (`9d5e630`): `git hash-object` of `forest-3.tmx` (now `forest-2.tmx`) is `619bf64b559a`, of `forest-1.tmx`
`44fbc6aa95c3`. Positions are map pixels (16 px per tile; SpawnPoints carry a -16 px
layer offset that this text already includes in the visible position).

### `forest-3` (now `forest-2`) / `forest-entry` (required route, left to right)

| x | What appears | Role |
| ---: | --- | --- |
| 64 | Start. The first mob's zone begins 4 tiles ahead. | Safe entrance |
| 112–144 | A 32 px earth cover (Collisions id 6, since #500, D105) | The mob hops over it in a chase (D336) |
| 192 | YellowMob (id 50) on the floor, wakes for a hero centre in x 96–192 | **Stomp**. Jump on it from the cover or over it, or K. |
| 240–320 | A plain pit (80 px; the quicksand pool became a pit, #486), vertical Bat enemy (352 since #500); one-way steps over it | Pit + Bat enemy |
| 416–480 | One-way ledge (id 122), reached from the stair; empty since #417 moved the Bat ingredient to `forest-walls` (the ladder, id 123/124, is removed by #376) | Scenery |
| 512–608 | Horizontal Bat (patrol ends at about 608); a second plain pit at x 560-608 (48 px) | Same, repeated |
| 656 | **Bomb** (id 54) | **Bomb**: flat ground 48 px past the second pit, 0.4 s warning (0.8 s with Assist), 64 px blast (x 632-696) |
| 624–656 | **Leg-hold** (id 4881, #947) on the pit's far lip | A short jump lands in its teeth |
| 704–736 | RoomExit (x 704-720), room wall (x 720-736) | End of the room |

### `forest-2` / `forest-walls` (x 736-1296, since #376; 16 px longer since #794, D193)

| x | What appears | Role |
| ---: | --- | --- |
| 752 | Start, beside the room wall (x 736-752) | Safe entrance |
| 800-880 | Tree A (trunk x 832; branches A1 x 848-880 y 240, A2 x 800-832 y 208, A3 x 848-880 y 144; A1 and A3 grow from the trunk's edge, D122) | Branch climb, a develop: the top branch is the take-off for the leap (#545, D116) |
| 880, 976 | Two tall walls (the first 80 px over A2, out of its 77 px jump, #705) | Plain geometry; the leap from A3 crosses the first and lands on the second (take-off x 842-867), the Bat on its top |
| 932 | Bat enemy (id 4882, #947), flies y 48-144 | The leap waits on the top branch until it sinks |
| 920-968 | Tree B in the gap (trunk x 952, branch B1 x 920-952 y 240) | The way out of the gap, and a second way to the second wall's top |
| 1032 | YellowMob (id 16), range x 1032-1048 | Stomp repeated, at the foot of the second wall, read from above |
| 1152 | RedMob (id 60), range 1120-1232 | Sword or stomp (the mastered route swords it since #947); first met in `forest-1` |
| 1248-1280 | RoomExit | |

Foreground (#545): the room's `roots-curtain` moved from x 20 to x 290 in `tools/foreground_forest_2.py` (the installer is `tools/parallax_game.py` today). At x 20 it hung over branches A1 and A2 (room x 96-176) and `parallax_mock.py --check --game` failed rule B ("covers Platform"); at x 290 it covers nothing. The installer also renumbers every foreground object id after the map's highest object id (198-229 became 236-267): its output must equal the map byte for byte (`test_parallax_game`), and no test or doc names those ids.

(Historical, #73.) The bomb used to sit 4 tiles from the start inside the first YellowMob's patrol, so stomp
and bomb were the first two things met and overlapped. The bomb is now about 470 px
beyond the first mob and the bat patrol and the second mob's zone were pulled back so that
the blast square (about 624–688) and a running escape of about 64 px overlap neither.

### `forest-3` (now `forest-2`) / `forest-canopy`

| x | What appears | Role |
| ---: | --- | --- |
| 1296 | Start (1344 before #705) | Safe entrance |
| 1440–1488 | One-tile step; RedMob (id 68), zone 1408–1488 | Sword again, now beside terrain |
| 1488 | Optional one-way platform | Start of the optional climb |
| 1568 | **FallingPlatform** (id 115, was a fixed platform; it held coin 87 until [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) | **Falling platform, alone**: 1 s warning (1.5 s with Assist). Ground is 80 px below; isolated from bombs and nearby walking enemies at spawn; a bad landing can spend the optional ascent |
| 1648–1728 | One-way platform (the Mushroom lay here until [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856)) | Optional reward |
| 1752, 1840 | Two rotten logs (ids 5493, 5494, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) | Optional climb over the vine |
| 1866 | Thorn vine (1896 before #705, 1946 before #717, 1850 before #794) | Rhythm |
| 1936–1968 | One-way perch (id 5496, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) with the room's one coin (id 64), a Bat (id 5495) under its far side | Optional reward |
| 2144 | Exploding root | Touch |
| 2304 | Falling stone, strikes ahead of a runner ([#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) | Stop |
| 2400 | RoomExit (the room ends at x 2480) | |

The collapse is one-way and remains secured after room exit or healer return. A player
who lets it fall before reaching the upper route may lose the optional coin ascent (and, until [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856), the Mushroom)
until Restart Level. The required route never needs the platform. This map fact makes
the one-shot cue and optional-route consequence an explicit manual fairness check under
D26; older teaching-layout route results below do not establish that acceptance.

### `forest-1` (level two; traps added by #260/D58, see "forest-1 trap placement plan")

Since #375 the first RedMob is met alone in `forest-1-mob`, the level's first room ([D85](DECISIONS.md#d85-forest-1-opens-with-the-first-redmob-alone-in-a-room-of-its-own-375-2026-11-17)); the
paragraph below describes the trap course before that change, when RedMob id 11 stood among its escalators.
Falling platforms (x 96–224, y 272), the RedMob patrol (192–512) that covers them, the
escalators and the trigger-opened wall at 480–528 are the first time those pieces
are combined. The falling platforms are now a second sighting rather than the first.
(Measured 2026-11-16 for D72: the patrol numbers are the range in which the hero's centre wakes the mob, not where it
walks. The mob reacts only once the hero is back on the floor past the platforms, then stays at body x 352-372, right
of the 16 px block at x 304-352, 128 px from the last platform; the platforms and the mob are met one after the other.)
By the map geometry there are 32 px between the ground and the platforms and the hero's
hitbox is 22 px, so the course can probably also be walked underneath. This is read from
the map, not exercised in play; the author did walk over the platforms without trouble.

### Evidence and limits

The teaching-layout implementation recorded 131 passing core tests under its then-current
reset policy; these are historical results, not D26 policy validation. `RoomReplayTest`
re-measured every route on this layout
with real input and hazards on, three identical attempts each: `forest-entry` 16.27 s
required / 20.00 s all coins, `forest-canopy` 5.00 s / 5.00 s, `forest-1` 11.58 s, and the
collection returns 14.78 / 14.25 s, unchanged from the table above. The new test
`forestIntroducesStompTheLegHoldAndFallingPlatformOneAtATime` fails on the previous layout and
guards the order (a YellowMob before the bomb), the 150 px gap between the bomb and any
walking enemy, no falling platform in the entry room, and a lone falling platform
without a bomb or walking enemy nearby in the canopy.

Not established: that the new spacing feels readable. The targeted human checks
for the bomb runway, shortened bat patrol, canopy collapse and understandable
failure are tracked in the active
[pre-release room checklist](PRE_RELEASE_TODO.md#rooms-pickups-and-traps), with
Assist off and on (#75). Scripted input is not that evidence.

## Forest boss validation (#73/#75/#83)

The historical measurements above describe the two traversal rooms before the boss room
was authored. Their replay routes still end at their actual RoomExit; they do not measure
the boss fight. The former canopy Checkpoint is replaced by RoomExit in the current map.
For boss-specific rule teaching, escape, retry and victory checks, use [BOSS.md](BOSS.md).
Scripted movement and automated collision assertions alone are insufficient evidence for
discoverability and fairness; the author's human playtest (2026-10-20) accepted both for
the test version.


## Current replay measurements after removing bat slow motion

These 2026-10-20 timings predate #158's secured falling-platform retention. They remain
movement/replay references, not evidence that the canopy's optional ascent (then holding Mushroom 95) remains reachable after platform 115
has been secured collapsed. Final-policy route evidence is in [HEALER.md](HEALER.md#room-state-retention-validation-2026-10-24-158).

The historical 2026-10-14 table above includes the superseded proximity slow motion.
Gameplay now runs at normal speed around bats; death still owns its separate slow-motion
presentation. Fog is in the menu backdrop and, since D353, low in the Swamp; no Forest room has it. Enemy AI/contact, bombs, quicksand,
platforms and triggers remain enabled in the real-input replays below, with invulnerability
and assist off. Each route succeeded on three consecutive identical attempts under the
then-current 20 s required-route / 30 s collection-route limits. Those results are
unchanged; the current authoring target is 5 to 10 s mastered, 20 s at most (D218) / 60 s first
learning as specified above. The recorded runs do not measure first learning.

These timings were rechecked on the teaching layout during the merge review on
2026-10-20. Current map SHA-256 identities (distinct from the historical values above):

- `forest-3.tmx` (now `forest-2.tmx`): `83adfbbf997718092e33c8b4ac952483f4edad244d1864f26afb4f735de4436d`
- `forest-1.tmx`: `1ae0a0ce7b92582010462d55b7688385974e831ae34de904a5f542249a02206e`

| Level / room | Required route | All room coins |
| --- | ---: | ---: |
| `forest-1` / unmarked (the old trap course; 12.27 s since D58, split by #500, D110) | 11.58 s (historical) | No coins |
| `forest-1` / `forest-1-escalators`, `forest-1-traps` (#500, D110) | 8.67 s and 8.58 s since #973 (4.93 s and 5.03 s before), 4.93 s ([#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946), 2026-12-11), 5.03 s (D166) | No coins |
| `forest-1` / `forest-1-lever` (room 3, #418) | 7.48 s (D166) | No coins |
| `forest-1` / `forest-1-route` (room 4 since #418, #187) | 10.72 s (D166) | No coins (refill detour: whole room 16.90 s) |
| `forest-1` / `forest-1-guard` (room 5 since #418, #104) | 5.22 s (timed melee; roof 6.05 s; D166) | No coins |
| `forest-3` (now `forest-2`) / `forest-entry` | 16.27 s | 20.00 s |
| `forest-3` (now `forest-2`) / `forest-canopy` | 5.00 s | 5.00 s |

At normal speed, the entry required route uses a fresh jump before the second wall. The
coin route pauses beside the upper coin for a ground jump into it from below the one-way
platform, after securing the ground coin. These actions and their elapsed time are included
in `RoomReplayTest`; no hazards or pickups are excluded. Collection returns for missed
Bat/Mushroom still pass through both rooms three times without farming (14.78/5.13 s on the
first return, 14.25/5.00 s later). Earlier author acceptance does not establish
readability of the changed teaching layout; its targeted check remains deferred.

## Proximity traps (#231)

Authoring recipe for the thorn root and the thorn tuft ([D44](DECISIONS.md#d44-proximity-traps-thorn-root-and-bristling-thorn-tuft)). Shipped once, in `forest-0-ladder` (D48); `core/src/test/resources/tiles/thorn-test.tmx` is the worked example.

- **Objects:** type `ThornRoot` (footprint 16×24) or `ThornTuft` (16×16) in `SpawnPoints`. `x`/`y`/size is the footprint; **y + height is the floor**. Optional float properties: `zone` (px each side, default 80), `zoneLeft`, `zoneRight` (override a side; 0 = one-sided). There is no warning-time property: the warning is always the shared D7 value (0.8 s / 1.2 s assist).
- **Placement:** the jump envelope (footprint plus `max(zone, 64)` px each side, 96 px up) lies inside the room, has floor under all of it, and is free of every solid thing (blocks, one-way platforms, falling platforms, walls, ladders and escalators with their travel); zone not over the room entrance; each used zone side at least 64 px; zone values plain non-negative decimals. A map that breaks these does not load (error names the object) and `python3 tools/check_tiled_links.py` flags the same except the entrance.
- **Open floor only:** never in a one-tile corridor, under an overhang or in front of a wall the hero must jump: the hero has to be able to jump over an armed trap. Leave landing floor behind it: a jump over an armed root takes off up to 85 px before it (D166; 63 px before) and lands well past it.
- **Zone sizes:** 88 px brings a walker (129 px/s, D166) over a root's 6 px lethal column from about 0.72 to 0.88 s after he enters the zone, around the former 0.8 s rise, so walking straight in was hit with about 0.08 s to spare on each side. Since D172 (accepted 2026-11-30) that holds only with the assist: with the 0.4 s rise the thorns are up about 0.3 s before the walker reaches them (`LadderLessonTest.aStraightWalkerIsHitAtEveryFrameRateOnRaisedThornsByDefaultAndByTheRiseWithTheAssist`); the shipped roots use 88 (the author's decision of 2026-11-29). The code's default stays 80 px, which leaves a walker only about 0.01 s: give a root met at a walk 88 px (`forest-ridge` moved its entrance 7 px left for that, [#719](https://github.com/jlogicgames/edgard_in_kimeria/issues/719)). A hero who comes down from a jump inside the zone can be past before it rises: where that must not happen, lengthen the zone back over the take-off (`forest-ridge`, 144 px). A shorter zone (say 32) lets a quick walker run through before it rises; use it deliberately. Do not place two traps whose zones overlap if the second should be a surprise: the first one's rise is the lesson.
- **Jump window:** body right edge 7 to 85 px before the root, 3 to 83 before the tuft (`ProximityTrapsTest`, the 14 px body at 129 px/s, D166; 7 to 63 and 2 to 61 before); the mastered jump-over took off about 30 px before (measured before D166).
- **Hint zones (for #235):** start the message zone at the trap's zone edge or earlier (about 208 px before the trap gave the 100 px/s walker ~1 s of reading before D166; at 129 px/s see the hint zone advice of the falling traps, about 216 px), say what the trap does ("it rises when you come close; jump over it"), keep it true in every state (dormant, warning, up), no key names, at most two lines. Hint text is not added by #231.
- **Reset:** Retry, Restart Level and re-entering the room all rebuild it hidden/calm. A trap that is up stays up for the rest of the attempt.

## Merge review — 2026-10-20

The room markers, teaching-layout object IDs/positions and current map hashes were
checked against the TMX files. No conflict markers remain. The focused
`RoomTest`, `RoomReplayTest` and `ArtifactInventoryTest` run passed **34 tests**:
19 room lifecycle, 10 replay/teaching and 5 inventory tests, with no failures or errors.
Required/coin-route and collection-return timings above were reproduced.

The existing wall-clamber/jump in `Player` and fresh wall-jump presses in the replay
driver confirmed, at that review, that the wall-jump references in the route descriptions were current
behavior. The wall jump was removed afterwards ([D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)).
This review changed documentation only. It did not rerun the full core suite or
perform a new visual/human playtest; it does not close the deferred release checks.

## Directional-controls practice revision (#95)

**Removed from the shipped map (2026-11-17, [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376)).** Objects 116-119 described below are no longer in
`forest-2`: `forest-0` now teaches pickup, throw and the lever, so they were repeats (D72). The behaviour this section
documents is unchanged and is still tested, on `core/src/test/resources/tiles/practice-test.level`,
a small fixture with the removed practice objects (116-119), the ladder (123/124) and a `controls` zone in its first room. Its `controls` zone (Hint 126) is removed too, so `forest-2` has no hint zone. The text below is the historical record.

Current teaching scope (2026-10-23, [D24](DECISIONS.md#d24-the-whole-first-room-teaches-including-mechanisms-while-carrying)):
the entire `forest-entry` room teaches contextual item/mechanism actions. There is
no 320×144 subregion or fixed travel-distance limit. New practice
objects anywhere in this room receive the same teaching; other rooms/levels do not.
Holding a stone or torch near a usable lever shows its activation instruction
together with any active placement/throwing reminder, anchored at the lever.
Each pickup re-arms the carrying reminder; scrolling the camera (either way) after exiting its
dead zone consumes that reminder until a new pickup. It must fade out rather than
stick to the viewport edge. Mechanism lessons remain repeatable after it expires.
Retry/collection return
keeps this rule; no persistent lesson-completion flags are introduced.

2026-10-22, `forest-3.tmx` (now `forest-2.tmx`) SHA-256 `9d74c49bf53afefbaa6c86d020dffc0d4288a37386f911dbfb7e0261decd5b06`:
added optional entrance objects 116 (stone), 117 (portable torch), 118 (trigger)
and 119 (linked light). Collision geometry, enemies and collection identities are
unchanged. See [the control contract and dependencies](DIRECTIONAL_CONTROLS.md).
`Stone` and `CarryableTorch` are supported SpawnPoints types; give each an ID unique
in its room and a 12 × 12 rectangle inside it. Decorative `Torch` remains
stationary; portable torches use the explicit new type. Their secured position and state
resume on collection return and roll back to the latest secured snapshot on death; they do
not enter persistent inventory. This replaces the earlier reconstruction rule from D23.

[D23](DECISIONS.md#d23-one-visible-carried-object-with-no-separate-pocket), accepted
2026-10-23, fixes one shared carryable slot and visible front-hand presentation.
Author puzzles around choosing, placing and retrieving one object; do not assume
a pocket stone can accompany a hand torch. Secured tool state resumes on collection
return and rolls back on death; a held tool is released onto safe support before forward
room exit. The decision adds no cross-room transport,
extra inventory snapshot or persistent save field. Both stone and torch now render
in the animated front hand; the stone's old hidden treatment was never a second slot.

The production-input replay now chooses a fresh Up for mechanisms (D126; an Up + Action chord before) and plain
Action for sword combat. With live hazards and no fireball spending, three identical
attempts each remain: entry 16.27 s required / 20.00 s all coins; canopy 5.00 s /
5.00 s; forest-1 5.32 s required. Collection returns: entry 14.78 / 14.25 / 14.25 s,
canopy 5.13 / 5.00 / 5.00 s. These still check the 20/30-second gates. This does
not establish all-artifact coverage, new human readability or physical-device
acceptance. The optional practice objects are not required route steps.

### Close interaction revision (2026-10-22)

Current `forest-3.tmx` (now `forest-2.tmx`) SHA-256:
`d883340f605dc849290d33395841a9de26f19070b9064d99eb9296d2dd405742`.
Objects 116/117 retain their IDs and positions. Trigger 118 is local to the practice
light (x=108, width=16); light 119 is at hand height (authored y=306, before -16 layer
offset). The prior elevated light/large trigger were not needed. Collision geometry,
collection identities and required route remain unchanged. Live-hazard replay gates
still pass with no fireballs: entry 16.27 s required / 20.00 s all coins; canopy
5.00 s / 5.00 s; forest-1 5.32 s, each three identical attempts. Collection-return
measurements remain 14.78 / 14.25 / 14.25 s for entry and 5.13 / 5.00 / 5.00 s for canopy.
This is automated route evidence, not author/novice teaching acceptance.


### Practice lever display

Forest trigger 118 (`practice-light`) retains its authored 16×16 interaction zone
at (128,320), before SpawnPoints' -16 Y offset. Its `appearance=Lever` property
requests a visible 16×16 floor lever at the zone's bottom centre and must link
exactly one `Actionable` Torch by name. Selection highlights this lever, while the
linked Torch (119) remains at its independently authored wall position. The state
comes from the torch: handle right/on, handle left/off. No new object IDs or collision geometry are
introduced. A first visit or fresh Level uses authored state; a room retry or collection
return restores the secured torch state, from which the lever is rebuilt.

Standing inspection (D25) was removed (D111): the camera is the ordinary room-clamped one, eased up and down ([D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)).


### Fireball refill revision (#98, 2026-10-25)

Local map identities (pending commit/review):

- `forest-3.tmx` (now `forest-2.tmx`) SHA-256: `3809d6b20bbb0672a8ca332ef036ac74b0a510790afad7968adb1ebdbe23f912`.
- `forest-1.tmx` SHA-256: `0f937265c9dda74b5027b6016e85ec8fa622a5b8a9d1b5fae667bb59e6814e3f`.

Only one optional `FireballRefill` object is added per map; collision geometry,
existing IDs and routes are unchanged. Forest refill 121 belongs to `forest-canopy`,
authored x=1824/y=320, effective y=304 after the SpawnPoints -16 layer offset,
before RoomExit 113 into the healer/boss flow. Level-two refill 25 is at x=312/y=176,
above horizontal Escalator 17 (authored x=304/y=240). It uses the existing native
16×16 fireball sprite, separate from the detailed HUD art. TMX ID counters advance.

`RoomReplayTest` uses production input/physics, normal assist-off live hazards and
zero room-entry charges for required routes: first room 16.27 s; canopy 5.00 s;
second level 5.32 s, each a fresh attempt and two identical room retries. No Ranged
input is used. Coin routes remain 20.00 / 5.00 s. Existing secured-platform and
collection-return route checks also pass. “All collections” in older output means
all coins; it does not claim every artifact/refill.

The optional level-two refill exercise starts with two charges, follows normal
movement and jumps onto/above the moving platform, stops horizontally beneath the
pickup and makes a fresh jump. Contact grants the third charge at 3.67 s on all
three attempts, with hazards active. This exercise ends at pickup, before the
checkpoint secures it, then retries the room to prove the opportunity/stock rollback.
The independent required-route measurement still reaches the actual checkpoint.
No teleport, invulnerability or disabled hazards are used in these scripted routes.

`RoomTest` also verifies provisional pickup/stock rollback, secured ID 121 absence
through three healer returns, boss-entry ammunition rollback and authored reset on
Restart Level. `DirectionalActionsTest` verifies full-stock local feedback outside
the tutorial, retention at capacity and automatic +1 collection when space opens.
All 219 core tests, desktop and TeaVM release builds, localization, sprite-art and
named-parameter checks pass. Snyk reports only the two existing LOW findings in
unchanged `tools/PortraitExport.java`; no new security findings.

A browser development smoke visually checks three fixed HUD slots, darkened spent
charges, no ammunition number and FPS spacing, and sees the world pickup before
the boss-room exit. This is not a human readability/balance playtest, an unassisted
complete run, or a desktop-renderer check. Manual pickup-hint/second-level readability
acceptance remains in [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md).

<a id="ladder-practice-revision-99"></a>

## Ladder practice revision (#99, historical)

**Removed from the shipped map (2026-11-17, [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376)).** Ladder 123 and its lever 124 are gone from
`forest-2` (`forest-0-ladder` teaches the ladder). Ledge 122 stays and is reached from the platform stair, so the Bat
ingredient is still collected (`RoomReplayTest`, collection return). Ladder hint tests run on `practice-test.level`.

`forest-3.tmx` (now `forest-2.tmx`) SHA-256 `bdd719de7af0ccc56302322777072f48e3316cd3ccffc1aaa621876d61cc32c3`. Added to `forest-entry`:
one-way ledge collision 122 (416, 240, 64×16) with matching Background tiles, and `Ladder`
object 123 (`first-ladder`, SpawnPoints x 416, y 256 before the -16 layer offset, so the
climbable span is world y 240–320, five 16 px frames). The Bat (id 94) already hovers at
the ledge's surface, so the ladder is an alternative to the stair-and-jump route, not a new
requirement. No enemy, coin or artifact was added, moved or removed; the required route and
the existing replay gates are untouched (all three replay routes still pass).

At this revision `Ladder` was a SpawnPoints type: width exactly one frame (16), height a whole
number of frames, top edge on the surface the hero should step onto, bottom edge on the floor.
The room owning its centre owns it, like every other object. It carried no state at that time.
Put support at both ends: the hero ignores terrain while attached and steps off wherever the ends are.

Safe test route: from the entrance walk to x≈424, hold Up to the ledge (about 1.2 s), step
to the Bat, then come back with Down from the ledge's left end or by jumping off. The
nearest threat is the horizontal Bat (id 43), whose patrol begins about 64 px right of the
ladder foot; it is not a taught mechanic here. This is a scripted check, not a human playtest.

## Toggle ladder update (2026-10-26)

Current `forest-3.tmx` (now `forest-2.tmx`) SHA-256: `df609760fe2f15f8d34995117c579c99ab19052fee0819b4295a1b3af6827a2a`.
Map update (#194, 2026-11-04): the file was `forest.tmx` before this rename. Map-level properties
`fireflies`, `healerBeforeBoss`, `ingredients` and `tutorialRoom` now configure the level
([D32](DECISIONS.md#d32-forest-level-order-and-identity); since D286 `healerBeforeBoss`, `ingredients`, `coinPrice` and (D304) `fireballPrice` are `property` lines of the level's `.level` list and `fireflies` stays a property of each room's map); no geometry changed. Current SHA-256:
`c973dfe7890fde3dad0afb063b729c59aadf03b12577fc01f9507a813cf5b01d` (earlier hashes in this file name the old `forest.tmx`).
Hint update (#195, 2026-11-04): `tutorialRoom` was replaced by a `Hints` layer with one `controls` zone over room 0
([D33](DECISIONS.md#d33-the-forest-0-tutorial-level-and-map-authored-hints)); geometry unchanged. Current SHA-256: `1beda5c49f3f27d973a6ff918e50d886f36b840f59890dd25e05f10d4550f4fe`.
`forest-0.tmx` update (#206, 2026-11-05; superseded SHA below): the lever room shrank from 1280 to 768 px (tile layer 480 to 448 columns; lever x=344,
torch x=424, exit x=704, walk/torch/exit zones 16–272/272–528/528–752, controls zone 16–752); the five later rooms and the
`Checkpoint` moved 512 px left, geometry otherwise unchanged. `forest-0.tmx` SHA-256 before #196 (superseded): `ded8651e937d049144bbea34393ef3c4032a3a9a88512aa0c78c12e7196c3262`.
`forest-0.tmx` update (#196, 2026-11-05): the ladder room is built and shortened to 768 px (x 768–1536; tile layer 448 to 416 columns). Lever (id 46)
at x=920 on the floor; retracted `Ladder` (id 45, `dropDistance` 112, 16×112) at x=1120, hanging y 96–208 and lowering to y 208–320; a solid
ledge (collision id 47, x 1136–1520, top y=208, tiled with the ground-edge tiles) with the exit at x=1440, y=160 on top. Zones: lever 784–1040,
ladder 1040–1200, exit 1200–1520, controls 784–1520. The four later rooms and the `Checkpoint` moved another 512 px left (Checkpoint x=6592).
`forest-0.tmx` update (#209, 2026-11-05): both lesson rooms resized. Lever room 768 → 576 px, ladder room 768 → 704 px (tile layer 416 to 400 columns). Lever room: lever x=376, torch x=456, exit x=512, zones walk 16–160, lever/torch 160–440 (starts 216 px before the lever), exit 440–560, controls 16–560. Ladder room (x 576–1280): RoomStart x=624, lever x=824, ladder x=1024, ledge collision id 47 x 1040–1264 (shrank from 384 to 224 px; exit x=1184), zones lever 592–896, climb 896–1040 (starts 128 px before the ladder), exit 1040–1264, controls 592–1264. The room was lengthened by 96 px before the lever so a continuous walk from RoomStart gives the lever message about 1 s fully visible before the lever is in reach (`HintLeadTest`). The four later rooms and the `Checkpoint` moved 256 px left (Checkpoint x=6336, `Deadline` shortened to match); ids and links unchanged.
`forest-0.tmx` SHA-256 before #197 (superseded): `eddb6531cd16290f6fd08c3ec9a08a4791bd3e4fb04d494c5b9915b4cc65aeae`. Mastered routes (headless author checks, `LeverLessonTest`/`LadderLessonTest`, not novice playtests): lever room about 4.3 s, ladder room about 6.9 s; this superseded revision itself was a headless check only (the author's play-through of 2026-11-05 is of the final map, below).
`forest-0.tmx` update (#197, 2026-11-05): the wall room is built and shortened from 1280 to 640 px (x 1280–1920; tile layer 400 to 360 columns). RoomStart x=1328, lever (id 53) x=1528 on the floor, vertical `Wall` Actionable (id 52, 48×96, `time` 1.5 s, same as forest-1) at x=1760, y=224 (lowered: y 224–320, standing on the floor; raised: y 128–224, a 96 px gap), exit x=1856. Zones: lever message (`HINT_WALL_LEVER`) 1296–1584 (starts 232 px before the lever), pass message (`HINT_WALL_PASS`) 1584–1904 (starts 176 px before the wall), controls 1296–1904. The three later rooms and the `Checkpoint` moved 640 px left (Checkpoint x=5696, `Deadline` shortened to match); ids and links unchanged, new ids 52–56.
`forest-0.tmx` SHA-256 before #198 (superseded): `7ac1e29aafbf1740c973e782ab4f3af823914182ba8d2c7215bf6af2faf4233a`. Mastered route (headless author check, `WallLessonTest`, not a novice playtest): wall room about 5.1 s; this superseded revision itself was a headless check only (the author's play-through of 2026-11-05 is of the final map, below).
`forest-0.tmx` update (#198, 2026-11-05): the platform room is built and shortened from 1280 to 640 px (x 1920–2560; tile layer 360 to 320 columns). RoomStart x=1968, lever (id 58) x=2168 on the floor, vertical `Escalator` (id 57, 32×16, `isVertical`, `offNeg` 4, `offPos` 0, `running` false) at x=2384, y=304 (bottom; the top end is y=176), ledge collision (id 62) x=2416–2544, top y=208, tiled with the ground-edge tiles, exit x=2496, y=160 on the ledge. Zones: lever message (`HINT_PLATFORM_LEVER`) 1936–2200 (starts 232 px before the lever), ride message (`HINT_PLATFORM_RIDE`) 2200–2544 (starts 184 px before the platform), controls 1936–2544. The three later rooms and the `Checkpoint` moved 640 px left (Checkpoint x=5056, `Deadline` shortened to match); ids and links unchanged, new ids 57–62.
`forest-0.tmx` SHA-256 before #199 (superseded): `313d8df1bae13e7498ab84fced2e687181ab432288b6207b50275b3a0abeb611`. Mastered route (headless author check, `PlatformLessonTest`, not a novice playtest): platform room about 9.6 s; this superseded revision itself was a headless check only (the author's play-through of 2026-11-05 is of the final map, below).
`forest-0.tmx` update (#199, 2026-11-05): the stone room is built and shortened from 1280 to 528 px (x 2560–3088; tile layer 320 to 273 columns). RoomStart x=2624; `Stone` (id 63, 12×12, bool `respawn`) at x=2848, y=308; near floor x 2560–2912 (collision id 28), a 96 px **chasm** x 2912–3008 with no floor (the level-wide `Deadline` below), far floor x 3008–3088 (id 69). Horizontal `Escalator` (id 64, 32×16, `isVertical` false, `offNeg` 0, `offPos` 2, `running` false) parked at x=2912, y=320, flush with both lips, ending at the far lip when it runs; lever `Trigger` (id 65, 16×48 at x=3008, y=272, `target` 64, bool `throwActivated`) at the far lip; an **overhang** (plain collision id 70, x 2864–3024, y 0–272, tiled with the ground-fill tile) that caps jumps to about 26 px of rise over the chasm and the 48 px before it, so no jump crosses the 64 px left beside the parked platform; exit x=3032. Zones: throw message (`HINT_STONE_THROW`) 2576–2872 (starts 272 px before the stone), platform message (`HINT_STONE_EXIT`) 2872–3008 (near edge to the far lip), far-side message (`HINT_STONE_ACROSS`) 3008–3072, controls 2576–3072. The last room and the `Checkpoint` moved 752 px left (Checkpoint x=4304, `Deadline` shortened to match); ids and links unchanged, new ids 63–71.
`forest-0.tmx` SHA-256 before #200 (superseded): `51c0ef939136dbb7d79a96ad9409fc0cbe44ee7d1bffbdcd81a36f802fdadd70`. Mastered route (headless author check, `StoneLessonTest`, not a novice playtest): stone room about 4.8 s; this superseded revision itself was a headless check only (the author's play-through of 2026-11-05 is of the final map, below).
`forest-0.tmx` update (#200, 2026-11-05): the traps room is built and shortened from 1280 to 720 px (x 3088–3808; tile layer 273 to 238 columns). RoomStart x=3120; floor x 3088–3328 (id 34), a 144 px **pit** x 3328–3472 with no floor (the level-wide `Deadline` below), far floor x 3472–3808 (id 74); `FallingPlatform` (id 72, 32×16) at x=3392, y=320 flush with the floor; `Bomb` (id 73, 16×16) at x=3648, y=304; `Checkpoint` (id 3, the level end) moved to x=3760, right wall (id 36) x=3792. Zones: platform message (`HINT_TRAP_PLATFORM`, id 75) 3104–3440, bomb message (`HINT_TRAP_BOMB`, id 76) 3440–3792; no controls zone. `nextobjectid` 77; no later room, so nothing else moved. Rule: [D40](DECISIONS.md#d40-the-tutorial-traps-lesson-rule).
`forest-0.tmx` SHA-256 before #233 (superseded): `0faee8732d8695c557fab6f1f846b4619cd7366d75ca35f2233de79ccc7037af`. Mastered route (headless author check, `TrapsLessonTest`, not a novice playtest): traps room about 6.1 s. This is the revision the author played through on 2026-11-05 (acceptance note below).
`forest-0.tmx` update (#233, 2026-11-05): the `Bomb` (id 73, x=3648, y=304) became an `ExplosiveStump` (id 73, same rectangle and place, name "Exploding Stump"); the hint zone id 76 was renamed `forest-0-traps-stump` and shows `HINT_TRAP_STUMP` (was `HINT_TRAP_BOMB`). Nothing else moved (blast square x 3624-3688, `Checkpoint` x=3760). Rule: [D47](DECISIONS.md#d47-explosive-traps-replace-the-bomb-exploding-stump-and-exploding-root).
`forest-0.tmx` SHA-256 before #235 (superseded): `5e9eca8c5d97148efa55877187053ca7bc7f9e339bdebb2d7be8c977fd007475`. Mastered route (headless author check, `TrapsLessonTest`, not a novice playtest): traps room about 6.1 s (re-measured 6.12 s walking through the lit stump and 6.12 s jumping over it). Not yet played through by the author after #233 (the acceptance note below is for the previous revision).

`forest-0.tmx` update (#235, 2026-11-06, revised after review, [D48](DECISIONS.md#d48-traps-in-the-tutorial-rooms-one-new-trap-per-lesson-room)): one trap in each of four rooms, the trap first in the three rooms with a lever; 238 -> 282 tile columns. Ladder room 704 -> 896 px: `ThornRoot` (id 77) x=896, y=296 (`zone` 64), lever x 1080 (was 824), ladder x 1216 (was 1024), ledge collision id 47 x 1232, exit x 1376; zones root `HINT_LADDER_ROOT` (id 81) 592-912, lever 912-1072, climb 1072-1232, exit 1232-1456, controls 592-1456. Wall room (x 1472) 640 -> 784 px: `FallingBranch` (id 78) x=1744, y=240, zone x 1728 y 240 48x80; lever x 1944, wall x 2096, exit x 2192; zones branch `HINT_WALL_BRANCH` (id 82) 1488-1776, lever 1776-1934, pass 1934-2240, controls 1488-2240. Platform room (x 2256) 640 -> 800 px: `FallingStone` (id 79) x=2544, y=0, zone x 2512 y 16 48x304 (skin default `forest`); lever x 2728, platform x 2880; zones stone `HINT_PLATFORM_STONE` (id 83) 2272-2560, lever 2560-2718, ride 2718-3040, controls 2272-3040. Stone room (x 3056) 528 -> 736 px: `ExplosiveStump` (id 80, "Stone Room Stump") x=3488, y=304; stone (id 63) x=3328; chasm, platform, lever, exit and overhang (collision id 70, x 3568) 208 px right of before (lip 3616, far lip 3712); zones throw 3072-3322, stump `HINT_STONE_STUMP` (id 84) 3322-3576, platform 3576-3712, far side 3712-3776, controls 3072-3776. Traps room now x 3792-4512, `Checkpoint` x=4464; `nextobjectid` 85. Measured mastered routes (headless author checks, not novice playtests): ladder 8.82 s, wall 6.48 s, platform 11.85 s, stone 6.88 s (8.47 s when the stump is set off from afar), traps 6.1 s.
`forest-0.tmx` SHA-256 before #705 (superseded): `e25f4e98f947dba000c7ff485364e23ddc1521824351e85522c3da18f092fe57`.

`forest-0.tmx` update (#705, [D166](DECISIONS.md#d166-the-heros-body-is-1428-and-he-runs-and-jumps-in-proportion-705-2026-11-28-amends-d79-d98-d151-d154), the 14x28 hero): 282 -> 327 tile columns; room x and widths: lever 0 (576 -> 656), ladder 656 (896 -> 1024), wall 1680 (784 -> 944), platform 2624 (800 -> 960), stone 3584 (736 -> 848), traps 4432 (720 -> 800). Lever room: lever x 456 (was 376), lift x 512, step x 480, ledge x 552-616, exit x 592; torch zone 160-520. Ladder room: thorn root x 1040 with `zone` 80 (was 64: a walker at 129 px/s passed a 64 px zone unhurt; 88 after review, 2026-11-29), lever x 1280, ladder x 1424 hanging at y 16 with `dropDistance` 176 (foot 176 px over the floor, was 96; the 77 px jump reached it, and at y 64 its outline against the moon fell to 0.14), ledge x 1440-1664, exit x 1584. After review the ledge rose 16 px (top y 176, was 192) so that the floor jump stays more than 40 px under it (`LadderLessonTest`, the apex feet at y 227): the ladder is y 0-128 (16 x 128, still `dropDistance` 176, its foot still 176 px over the floor) and the exit y 128. Wall room: branch x 2000 (zone x 1984), fungus x 2060, lever x 2256, wall x 2464, exit x 2560. Platform room: stone x 2960 (zone x 2928), overhang blocks x 2864 and 3008 with the vines at x 2866, 3012 and 3050, lever x 3200, lift x 3408, ledge x 3440-3568, exit x 3520, and two new trees (trunks x 2760 and 3480). Stone room: stone x 3904, stump x 4112, near lip x 4240, a 112 px chasm (was 96) to x 4352, platform `offPos` 2.5, lever x 4352 with `throwReach` 8, overhang x 4192-4368, exit x 4376. Traps room: pit x 4720-4896 (176 px, was 144), log x 4808, stump x 5072, `Checkpoint` x 5184. Every trap and lever hint zone ends 8 px past its trap column. Measured mastered routes (headless author checks, not novice playtests): lever 3.92 s, ladder 8.20 s, wall 6.27 s, platform 11.60 s, stone 6.73 s (8.35 s with the stump set off from afar), traps 5.35 s. Not played through by the author.

`forest-0.tmx` update ([#714](https://github.com/jlogicgames/edgard_in_kimeria/issues/714), SHA-256 `2ea07533321604bd1edc8ebe3e2d91625161a93f8ed33743f3c6135471bf6ad0`): the stone-room chasm is x 4224–4336 (112 px); the lever is at x 4336 with `throwReach` 8. The stone uses the standard throw so a floor-edge throw visibly reaches the lever. The 64 px platform starts at x 4160 entirely over the near floor and travels to x 4272. Its two 32 px art frames are tiled without stretching. The stump moves to x 4107; the overhang spans x 4192–4352 and the stump and exit hints meet at x 4184. The near floor, far floor, tiles and foreground match the new geometry. `StoneLessonTest` sweeps running and coyote jumps at four frame steps, checks the floor-edge throw and the nearer-lip escape from stopped platforms; `HintLeadTest` measures both messages. At 60 fps the scripted route takes 7.27 s when jumping the stump, 8.47 s when setting it off from afar; the retry after the stump takes 7.28 s. These are automated measurements, not a player playtest. The stone room's geometry, floor-edge throw and times here are superseded by D331 (next entry).

`forest-0-stone.tmx` update ([#1236](https://github.com/jlogicgames/edgard_in_kimeria/issues/1236), D331, 2026-12-28, room x): the near floor ends at x 576 (was 640), the pit is 176 px to x 752, and the platform (x 576, `offPos` 3.5, unchanged) waits hanging over it. The overhang spans x 688 to 768 (was 608), the stump stands at x 496 (was 523), the stone at x 296 (was 320), `RoomStart` at x 48 (was 64), the bush at x 336; the hint zones meet at x 290 and x 536. The throw is made from the platform. The current numbers are on the [room card](rooms/forest-0-stone.md).

`forest-0.tmx` SHA-256 of the first #705 re-tune (superseded): `131a821bb20d5a9504754cee68725354d59d38ac513dc054857050dc9008c309`. `forest-0.tmx` SHA-256 after #705 (superseded by #714): `fb4e60204b5ccd6d1fdd1dee019d9ae541adc1eb8f60cde05d440967af9ccf28`. Not played through by the author yet (the acceptance note below is for the revision before #233 and #235).

#### Author acceptance of forest-0 (2026-11-05)

Adam Konter (project author) played the whole forest-0 tutorial on desktop (keyboard only) and also checked the web build, against `forest-0.tmx` SHA-256 `0faee8732d8695c557fab6f1f846b4619cd7366d75ca35f2233de79ccc7037af` (the revision before #233 replaced the bomb with an exploding stump). All six rooms (lever, ladder, wall, platform, stone, traps), both healer dialogues (start tale and farewell) and the transition into forest-1 were checked, with no remarks (OK). **Not checked in that session:** gamepad, touch controls, native-speaker quality of the de/pl/uk/be translations (for the 2026-11-06 desktop report see below). No novice playtest (#129–#131) has been done. Mastered route times above stay headless author checks.

**Mobile browser (same day, same author):** the web build was also played on an iPhone in the browser, and all the tutorial screens were completed with the on-screen touch controls, so touch controls are now partly checked on one device (one phone, one browser). Gameplay worked; four presentation problems are filed as [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226) (portrait control placement, no fullscreen, landscape shows only half the game, screen auto-lock). #226 is closed (2026-11-07): the author confirmed the fixes on a real iPhone in Safari (portrait and landscape layout, sharpness, light touch controls, screen stays on, pause button); fullscreen was dropped as not needed. Android and tablets remain in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).

**Desktop keyboard and gamepad, both layouts (2026-11-06, same author):** Adam Konter reported that he checked the desktop version with keyboard and with a gamepad, in both the right-handed and the left-handed layout. He did not say which build, which rooms or whether `forest-0.tmx` was the current revision, so this is not recorded as an acceptance of any specific revision. **Still not checked:** touch (beyond the partial iPhone check above), native-speaker quality of the de/pl/uk/be translations, novice playtests (#129–#131).
The first-room ladder starts 32 px (two 16 px tiles) above its former position. Trigger 124,
named `first-ladder`, places a lever beside it on the floor. Each interaction animates the
ladder between the raised y=208–288 span and its former lowered y=240–320 span at 160 px/s;
the climbable bounds track the sprite throughout. The lowered position reaches the floor and
aligns its top with ledge 122. The ladder position and switch state are included in room
snapshots, so death rolls back to the latest secured state and Restart Level restores the raised
position.

The replay measurements above and `RoomReplayTest` results refer to earlier map hashes and do
not measure this lever route. A fresh required-route and retry measurement for this map revision
is pending; the build environment could not start Gradle (wrapper cache access was denied, and
the installed Gradle could not load its macOS native library). No scripted or human route result
is claimed for this update.

### Ladder support and midpoint entry (2026-10-26)

The map hash is unchanged. The ladder's top now has a one-way support that follows its
animated position, so climbing to the top leaves the hero standing instead of dropping to the
next platform. From a grounded intermediate platform at least one third down the ladder, Up
and Down both grab the rungs and the first-room hint shows separate lines for both directions.
The upper span and bottom accept
Up; the top surface accepts Down. This behavior change has not been included in route timing or
automated/physical play checks yet. See [D28](DECISIONS.md#d28-vertical-ladders).

### Re-timed under D169: the 0.5 s swing that hurts from 0.2 s (#729)

The blade is out 0.2 s after the press and the swing takes 0.5 s
([D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)).
**Where a section or table below gives an older time for a route that uses the sword, this table and the room cards
([ROOM_CARDS.md](ROOM_CARDS.md)) are current.** Two map changes: `forest-1-climb`'s lift and `forest-1-deadfall`'s exit. Scripted-hero measurements, not
playtests.

| Room | What changed | Beat time (before) | Other measured times (before) |
| --- | --- | --- | --- |
| `forest-1-deadfall` | `RoomExit` 122 x 5536 to 5544: the shorter swing left 4.48 s, 1.49 s per beat (D105 asks 1.5) | 4.55 s (4.67) | trip and stop 5.85 s, 6.27 with the assist (5.97, 6.38) |
| `forest-1-traps` | nothing | 4.85 s (5.03) | death at the log 5.62 s (5.80) |
| `forest-1-spider` | nothing | 9.38 s (9.57) | rush 8.48 s with a 0.43 s stand before the snail (8.52); deaths: stone 9.25, tuft 8.95, gob 6.42 s (9.43, 9.13, 6.58) |
| `forest-1-climb` | lift 167: starts at y 88, runs y 63 to 128 (68, 68 to 128) | 10.07 s (9.87) | fireball and lift-only 7.47 s (same); worst retry 7.98 s (7.97) |
| `forest-1-guard` | nothing | 5.03 s (5.22) | beetle-burst death 4.70 s (4.92); impatient melee 33 of 60 start phases, 4.10 s on average, patient 5.10 s (31, 4.28, 5.29) |
| `forest-1-hive` | nothing | 8.13 s (8.32) | start offsets 7.22 to 13.20 s (7.40 to 13.38) |
| `forest-entry` (forest-2) | nothing | 6.38 s, the card's required route (same) | all coins 10.33 s (10.52) |
| `forest-glade` | nothing | 8.47 s (8.65) | assist 8.23 s (8.42); second-root death 8.03 s (8.22); slowest start 13.55 s |
| `forest-ridge` | nothing | 8.52 s (8.70) | assist 8.28 s (8.47); deaths: tuft 7.35, second root 8.07 s (7.47, 8.18); slowest start 12.57 s (12.76) |
| `forest-boss` | nothing | 29.20 s on the sword (27.12) | elixir 8.83 s (6.77 before D317's x3; 3.65 before #874's x5; 3.37); six fireballs 10.90 s (same) |

## forest-1 re-tuned for the 14x28 hero (#705, D166, 2026-11-28)

The hero's body is 14x28, he runs 129 px/s and his jump rises 77 px (D166). The forest-1 rooms were re-tuned to keep each
room's design; **where a room section below, or an older table, gives another coordinate or time, this section and the room
cards ([ROOM_CARDS.md](ROOM_CARDS.md)) are current.** Coordinates are the shipped map's (Y grows downward, floor top y 304).
Times are scripted-hero measurements, not playtests.

| Room | What changed on the map | Why | Beat time (before) |
| --- | --- | --- | --- |
| `forest-1-mob` | nothing (the script takes the log from 20 px earlier and comes down on the mob) | - | 5.23 s (6.75) |
| `forest-1-deadfall` | bough 115 y 227 to 221; in `DeadfallTrap` the knots 74 px over the floor (68), the vine 124-140 px from them (104-120), headroom 112 (96) | a stop after the trip was safe only 0.50 s (0.65 asked), the caught log was too low over the head | 4.67 s (5.85); stop safe 0.68 s |
| `forest-1-escalators` | `RoomStart` 221 x 32 to 0; `RoomExit` 222 x 608, 16 wide, to x 614, 10 wide | 1.42 s per beat (D105 asks 1.5) | 4.68 s (5.48) |
| `forest-1-traps` | pit 144 to 176 px (x 1024-1200); log 37 x 1088 to 1104; `RoomExit` 45 to x 1248, 16 wide; puffball 36 x 768 to 784 | the pit was jumped without the log; the walker met the cloud as it sank | 5.03 s (6.00) |
| `forest-1-lever` | one new solid, collision 12: a hanging post x 4688-4704, y 0-256 (from the ceiling, rows 0-15 of the play tiles), between the lever slab and the ladder; the room's tree and crown (ids 888, 889) 56 px left, clear of it; slab, lever, ladder and exit ledge unchanged | a coyote leap off the slab came 16 px from the raised ladder; it now stays 55 px short (48 asked). The post leaves 48 px of floor walk under it, reaches the ceiling so that it does not read as floating (seen in the web build), and no crown pixel lies on it; the ladder stays 192 px from the lever | 7.45 s (7.48; the room test measures it, 8.43 when built) |
| `forest-1-spider` | snail 168 `offPos` 1 to 0; `RoomExit` 162 x 7920 to 7952 | a walker met the snail facing away; the stone landed after the exit | 9.57 s (11.53) |
| `forest-1-bramble` | nothing | - | 9.02 s (9.47) |
| `forest-1-climb` | lift 167 `offNeg` 0 to 0.25 (top y 72); after review the steps: one-way step 158 x 8176 y 256 (32 wide) to x 8208-8272 y 272 (64 wide, its right half under the second step), and step 159, a one-way platform x 8240 y 224, is now a solid block of the same size and place (tiles 26 and 28) | a hero waiting under the lift escaped at four pauses; a jump from the first step landed on the block (64 px up, the jump 77) and one from the floor caught the one-way second step (a one-way platform also catches feet that come within its 16 px at the apex, so its reach is 93 px), so either step could be skipped. Now the block is 80 px over the first step and the solid second step 80 px over the floor (`Forest1ClimbTest`, then `noJumpSkipsAStep`, since #973 `noJumpFromTheFloorReachesTheBlock`; four frame rates) | 11.78 s (13.33); retry cost 7.05 s (6.65 before D166, 9.03 with the first re-tune), accepted by the author 2026-11-29; a post hangs from the ceiling at x 8160-8176 down to y 192 (collision 1184, tiles 29 and 63), where the snail's 227 px gob splats instead of falling on the entrance |
| `forest-1-route` | shelf spider 150 slab leg 80 to 56 px; after review `RoomStart` 47 x 1344 to 1288 | the walker passed the drop column before the spider was back at the lip; the snail's 227 px line crossed the entrance body | 10.72 s (11.02) |
| `forest-1-guard` | puffball 77 `phase` 2.52 to 2.82 | the faster walk meets the cloud at the same cycle point as before (D68) | 5.22 s (6.50) |
| `forest-1-hive` | ledge spider 183 x 6736 `offPos` 1 to x 6752 `offNeg` 0.5 | a hero walking on was no longer bitten | 8.32 s (8.85) |
| `forest-1-tree` | nothing | each 48 px hop hangs longer | 5.68 s (4.95) |

- Foreground (`tools/parallax_game.py`): the escalators' left giant leaf x -128 to -160, the traps' low fern y 296 to 304, the
  spider room's rising fern x 1272 to 1304 and right giant leaf x 1568 to 1600, the climb's low fern x 80 to 40; after review, for the snail's
  227 px gob and the moved route entrance: the climb's rising reeds and vine curtain removed, the spider room's low fern x 1162 to
  1195, the route room's rising reeds x -9 to -57 and left giant leaf x -112 to -170 (each covered a moved object or a gob's path).
- With the first re-tune the gob of a snail left at a walker's mouth (its 176 px sight was 1.3 s of his walk), so the scripted hero jumped it as the
  snail reared. Since the author's decision of 2026-11-29 the snail sees and spits 227 px, the gob leaves about 59 px in front of a
  walker and is jumped in flight again (the rearing answer is gone from the scripts); `forest-1-route`'s entrance moved from x 1344
  to 1288 and `forest-1-climb` got a hanging post (x 8160-8176, y 0-192) so that the longer gob never reaches an entrance.
- Known, unchanged from before D166: a stomp on the route room's hanging spider bounces the hero onto the ladder slab without
  the lever.
- Closed ([#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715), 2026-12-01): the escalators room's lever wall
  could be passed over its running lift (1,429 of 8,640 sampled lift jumps with the 11x22 body, 1,679 with the 14x28 one). A
  hanging root (collision id 1474, x 480-496, y 0-224, laid by the installer,
  [#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727)) now stands on the wall's near edge from the ceiling into
  its top; the raised wall slides up in front of it, and the root's foot below the wall leaves an 80 px passage (96 before).

## Passages raised to 48 px (#704, D167, 2026-11-29)

Every walkable passage is at least 48 px ([the rule](#walkable-passages-d167)). **Where a room section below, or an older
table, gives another coordinate or time of these rooms, this section and the room cards ([ROOM_CARDS.md](ROOM_CARDS.md)) are
current.** Coordinates are map pixels, Y grows downward, floor top y 304; times are scripted-hero measurements, not playtests.

Every low spot on the maps of D166, measured over every layer (solid blocks, one-way platforms, lifts, falling platforms,
branches, lever walls, ladder tops and the room's top edge, each where it rests); `forest-0` had none. All six 16 px places
were walked under: a scripted hero walked each of them along the floor without leaving it.

| Room | x | Height | Under | Fix |
| --- | --- | ---: | --- | --- |
| `forest-1-escalators` | 96-160 | 32 | falling logs 21, 22 | y 256 to 240, x 96 and 128 to 80 and 112 |
| `forest-1-escalators` | 160-192 | 16 (walked under) | falling log 23 over step block 4 | y 256 to 224, x 160 to 144 |
| `forest-1-escalators` | 192-208 | 32 | falling log 24 over step block 4 | y 240 to 224, x 192 to 176 |
| `forest-1-escalators` | 432-464 | 16 (walked under) | lift 19 at its lowest stop | `offPos` 1 to 1.5: it rests on the floor |
| `forest-1-spider` | 7440-7472 | 16 (walked under) | step platform 169 | y 272 to 240 |
| `forest-1-climb` | 8208-8272 | 16 (walked under) | step platform 158 | y 272 to 240 |
| `forest-1-climb` | 8240-8272 | 32 | solid step 159 over step 158 | step 159 removed |
| `forest-1-climb` | 8384-8416 | 32 | lift 167 at its lowest stop, over the block | lowest stop y 144 to 128; `y` 80 to 68, `offNeg` 0.25 to 0, `offPos` 2 to 1.875 |
| `forest-1-guard` | 2304-2560 | 32 | roof block 78 | height 64 to 48 |
| `forest-1-tree` | 3184-3216 | 32 | rotten branches 85-89 over the floor and each other | 85, 86, 87 at y 240, 176, 112; 88 and 89 removed |
| `forest-1-tree` | 3280-3312 | 32 | branch 90 | y 256 to 240; 91 to y 176, 92 to y 112; 93 and 94 removed |
| `forest-1-tree` | 3232-3264 | 32 | the room's top edge over crown 97 | crown 97 y 32 to 64, checkpoint 7 y 0 to 32 |
| `forest-walls` | 832-864, 904-936 | 32 | branches 232, 235 | the climb, walls 44 and 45 and the Bat 16 px higher |
| `forest-fissure` | 3312-3376 | 32 | branches 155, 156 | y 256 to 240; ledge 157, wall 158, beetle 159 and exit 150 16 px higher; root 152 `height` 112 |
| `forest-glade` | 3952-4016 | 16 (walked under) | branch 189 | y 272 to 240; trunk 188 64 px high (32) and at x 3856 (3920); branch x 3888-4016; root 192 x 3776 (3808), `zoneRight` 64; entrance x 3648 (3680) |
| `forest-roost` | 4800-4864 | 32 | ledge 423 | y 256 to 240; beetle 419 16 px higher |
| `forest-ridge` | 6176-6240 | 16 (walked under) | ledge 1038 | y 272 to 240 |
| `forest-canopy` | 1488-1520 | 32 | platform 76 | y 256 to 240; platform 78 y 192 to 176 (see below) |

- **Skips, measured with scripted jumps, old map against new:**
  - `forest-canopy`: with platform 76 raised, a jump from it landed on platform 78 past the falling platform in 79 of 1,584
    tries (none before); 78 rose 16 px: none.
  - `forest-1-escalators`, past the lever wall without the lever: from the logs 7 to 0 of 1,584; from the lift 2,804 to 2,506
    of 9,000; from the escalator 1,247 to 1,204 of 9,000. The lift and escalator skips were older; the hanging root of
    [#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715) closed them.
  - Asserted by their room tests: `forest-1-climb` (no jump from the floor reaches the block), `forest-1-guard` (no jump passes
    or stomps the guard or clears the cloud), `forest-walls` (no jump from the second branch skips the top one) and
    `forest-canopy` (the falling platform), each at four frame rates; `forest-fissure` (no jump from the branch clears the
    second column) at 60 Hz.
- **`forest-glade`'s trunk and longer branch** (the author's decision of 2026-11-29): with the branch only raised, the wolf no
  longer leapt at a hero climbing back on to it (none of the 462 floor scripts of `WolfFloorTest`'s sweep; 24 with the trunk
  and branch as above). The root and the entrance moved left because the root's load check needs its zones clear of solids
  and of the entrance.
- **Monster senses and the bay bite** changed with the perches (D167): wolf and snail sight 80 px, flying beetle hearing
  112 px, the bayed wolf leaps once the hero's feet are within 30 px of its floor.
- Foreground: `tools/parallax_game.py` rewrote the maps; no list changed and `validateParallax` passes.

## forest-1 trap placement plan (#260, D58)

Approved by the author on 2026-11-09 and implemented ([D58](DECISIONS.md#d58-forest-1-traps-and-a-second-redmob-three-traps-and-one-enemy-in-the-open-stretch)). Issue:
[#260](https://github.com/jlogicgames/edgard_in_kimeria/issues/260) (stays open for the author's check in the running game; its checklist updates this section). Coordinates are
the map's: **world Y grows downward**, the floor top is y = 320, `y` of an object is its top edge
(`y = 320 - height` for a trap standing on the floor), a larger y is lower on screen.
Map hashes: before the change `forest-1.tmx` SHA-256 `4363b8d4cb3e80ef6990338aa8de03ab5166422e8b890463ef37ec88be5fe400`
(`git hash-object` `fb591412b9de`); after `e4503a4c845355ddadc5d74b9d9b8b9176d1f611e5c502b632f3648bec035013`
(`0b199000a3fe`) before the final PR; the file `forest-1.tmx` is gone (D286), so these hashes cannot be recomputed.
Preview with the placed objects and zones: [forest-1-trap-placement.png](references/forest-1-trap-placement.png) (a schematic drawn from the map and tileset, not a game screenshot).

### What the level is

**Update (#500 batch 3, D110, 2026-11-20):** the course was split at x 640 into `forest-1-escalators` (x 0-640) and `forest-1-traps` (x 640-1280); the thorn tuft 35 and lever 33 with escalator 34 were removed and the puffball (x 768) and RedMob (x 928) moved; the coordinates in this plan are historical (see "Reworked under D105, batch 3").

Room 2 of 5 since #375 (D85; room 1 of 2 since #187, D67): `forest-1-traps`, x 0-1280, which lost its first RedMob, its refill and its lever-and-torch pair to the new first room `forest-1-mob` in #375 (the coordinates below are otherwise current), whose `RoomStart` is the old `Player` spawn x 32 (so every retry restarts there, as when the level was one unmarked room) and whose `RoomExit` (1216, 272, 32 x 48) stands where the `Checkpoint` was; the checkpoint moved to the route room appended after it. Before #187 this was the whole level, 80 x 23 tiles (1280 x 368 px). No hints (`TutorialLevelTest`). The first part is unchanged apart from what #375 moved or removed: four `FallingPlatform`
(x 96-224), escalators, lever 272 and the `Wall` at x 480-528, lever 544. The stretch **x 580-1200 was empty floor**
and now holds, one thing at a time:

```
x/16   0         1         2         3         4         5         6         7
       01234567890123456789012345678901234567890123456789012345678901234567890123456789
y224   #..............t..............WWW..............................................#
y240   #..................EE.RRR.....WWW..............................................#
y272   #.....pppppp..................WWW.EE........................................C..#
y304   #.@.....l.BBB....l.BBB........WWW.l........^..........M....*...............BB..#
y320   ================================================================    LL   =======
x px   0   160   320   480   640   800   960  1120      (1 char = 16 px)
```

`@` spawn, `l` lever, `W` wall, `p` falling platforms, `E` escalators, `R` the first RedMob, `C` checkpoint,
**`^` thorn tuft (col 43), `M` new RedMob (col 54), `*` puffball (col 59), `LL` rotten log in the pit (cols 68-69, pit cols 64-72)**. (Positions in the table are authoritative; the strip is approximate; `C` is the room exit since #187.)

| Section | What | Object | x (px) | y (px) | Size | Properties | Reach (the area it owns) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Bristling thorn tuft (proximity, D44) | `ThornTuft` (id 35) | 696 | 304 | 16 x 16 | `zone` 80 | trigger and jump envelope x 616-792 |
| E | Second RedMob (walking enemy) | `RedMob` (id 38) | 864 | 288 | 48 x 32 | `offNeg` 2, `offPos` 2 | hero centre x 832-896 wakes it; body and whip never outside x 816-912 |
| T2 | Spore puffball (rhythm, D46) | `Puffball` (id 36) | 944 | 304 | 16 x 16 | `period` 4, `cloud` 1, `phase` 0 | cloud column about x 940-964, swell 0.4 s (0.8 s assisted) |
| T3 | Rotten-log bridge (crumble, D46) | `FallingPlatform` `skin=log` (id 37) | 1088 | 320 | 32 x 16 | `skin` log | pit x 1024-1168 (144 px, no floor, the level `Deadline` below), log flush with the floor, 64 px past the lip and 48 px before the far floor |

Floor: the `Collisions` rectangle id 3 is x 0-1024, the new id 39 is x 1168-1280, the floor tile rows (y 320-368) have no tiles in columns 64-72 and edge tiles in columns 63 and 73. `nextobjectid` is 40. Nothing is added to `Hints`.

### The enemy (author change to the plan)

The author asked for an enemy in the trap stretch instead of keeping the RedMob alone. Only the **RedMob** is both implemented and already met in forest-1 (the first RedMob at x 192-512), so the new one is a second **RedMob** (YellowMob and Bat are not in forest-0 or forest-1). Telegraph (D7): the raised arm of the whip, 0.4 s of wind-up before a 0.2 s strike; 0.6 s of wind-up with the longer-warnings assist ([D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)). Beaten by a sword hit or a stomp; **no ammunition** (D26); the route is blocked by it at floor level, so it is faced, not bypassed. It wakes only when the hero's centre is in its small range (x 832-896), so a hero waiting for the puffball is never chased. It sits **between** the tuft zone (ends x 792, 24 px clear of the mob's worst reach at x 816) and the puffball cloud (starts x 940, 28 px clear of reach at x 912), so the player faces one thing at a time; `Forest1TrapsTest` asserts those clearances and that the mob stays inside its reach. Expected cost: about 1 s (a sword hit or a stomp on the walk); a death at it replays about 8 s.

### Per trap

**T1, thorn tuft at x 696.** First open floor after the wall and lever puzzle, 88 px past the last escalator's travel (x 608). Teaches the learned root's rule (thorns come up when you are close, jump) with a new silhouette. Telegraph: the tuft is a clearly different colour from bushes; entering its zone makes it bristle for 0.4 s (0.8 s assisted), then it is lethal until the retry. The default 80 px zone means a walker who keeps going is hit; a jump (body edge 2-61 px before the tuft) clears it. Cost about 0 s. D26: a jump, no ammunition; the loader requires the jump envelope.

**T2, puffball at x 944.** A trap that does not react to the hero: watch the cap, cross in the calm (cycle: calm 2.6 s, swell 0.4 s, cloud 1.0 s; crossing needs about 0.4 s). `phase` 0: the clock starts at the entrance and on every retry, so every attempt meets the same pattern; a mastered walker arrives in the calm (no wait, measured), a hero 2-3 s late meets the swell. Cost 0-2.2 s of waiting. No bypass rule (not explosive).

**T3, rotten log over a pit at x 1088.** Last because a fall is the most expensive death. Teaches what the player saw at x 96-224 in this level (the platform lights, then falls) in the forest skin: cross, do not stand. The pit (144 px) is wider than any jump (a full jump flies about 88 px), so the log is the only way; a dawdle of up to about 1.45 s after landing still crosses. A hero who steps back during the warning finds the log gone: the pit is the `Deadline`, so that is a retry (D40, D26), never a soft-lock, and nothing is re-armed. The room exit (x 1216, the old `Checkpoint` spot) is 48 px past the pit and clear of every hazard.

### Required route and measured times

After the unchanged lever-272 wall: jump the tuft, sword or stomp the mob, cross the cloud in the calm, jump to the log, jump to the far floor, step to the room exit (the checkpoint before #187). **No ammunition** (the refill at x 312 is not on it). Measured with a scripted hero, real keyboard input, zero ammunition (`Forest1TrapsTest`, `RoomReplayTest`; an author check, not a novice playtest): **12.27 s** (11.58 s before), 0.00 s waiting for the puffball, **14.98 s with the longer-warnings assist**; the budget is 20 s. A death at the log replays about 12.7 s (the whole trap course is one room; the author accepted this and the course is not split. #187 appended a second room after it, which changes nothing here: a retry in the course restarts at x 32).

### Tests

New `Forest1TrapsTest` (headless, the shipped map): census and positions, the clearances between every trap and the mob's reach, the 48 px rule for the room exit (the checkpoint before #187), the zero-ammunition mastered route under 20 s with a sword kill, three identical attempts after retries, a death at the log and its retry, a walker killed by the tuft and a jumper not, the tuft's 0.8 s / 1.2 s warning, the swell before the cloud and the cloud killing a hero timed into it, the mob beaten by sword and by stomp (swept takeoffs), the mob staying inside its reach, the log's fall and the pit as a retry (also with the assist), and the whole route with the assist. Changed existing tests (stated in D58): `RoomReplayTest` takeoff list for forest-1, `RhythmTrapsTest` allowance for forest-1. Left out on purpose and recorded in D58: exploding root, swinging vine, falling branch and stone, stump and root (no room or art support).

### Author's answers recorded

Three traps, not four; retry cost accepted, no split; the thorn tuft first; the log last; no exploding root and no fireball choice; an enemy in the stretch (second RedMob). Open for the running game (tracked by #260): the new sprites and pit edge tiles on this map, and how the 12-13 s retry loop feels.

## forest-1 deadfall room (#363, D88)

`forest-1-deadfall`, x 4960-5600 (640 px, one camera view), floor top y 320, walls at x 4960-4976 and 5584-5600. It is
appended after the lever room on the map (forest-1 grew from 310 to 350 tiles) and listed second in `Rooms`, so it is
played right after `forest-1-mob` and before the trap course. Room card: [rooms/forest-1-deadfall.md](rooms/forest-1-deadfall.md);
trap card: [TRAPS.md](TRAPS.md#trip-line-deadfall-deadfall).

- RoomStart (4992, 272); RoomExit (5536, 272, 32 x 48).
- `Deadfall` (the bough, 112 x 24) at (5184, 243) (5248 until #500 moved it 64 px left), `swing` left: rope knot P (5232, 252), the
  log tied on the right and swinging left at a hero coming from the entrance; the trip vine at x 5112-5128; the swing band
  x 5182-5282. A `Decor:trunk` at x 5292 holds the bough's thick end.
- Since #500 (D105) the room also holds a `FallingStone` (id 179, x 5392) and a `RedMob` (id 180, x 5472, `offNeg` 3); the tied
  log, the vine and the exit are all on screen from the entrance (D84).
- Since D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705), the 14x28 hero at 129 px/s), in the shipped
  map's coordinates (floor top y 304): the bough is 6 px higher (y 227 to 221, knots P (5232, 230), 74 px over the floor, so the
  log passes at the new head height as it did at the old one) and the trip vine 20 px farther from the knots (x 5092-5108).
- Measured (`Forest1DeadfallTest`): jumping the vine from 2 to 60 px before it fires nothing and reaches the exit in 4.67 s (the stone
  walked under, the mob swung at); tripping it and stopping within 0.68 s is safe with either warning (5.97 s to the exit, 6.38 s
  with the assist); a hero who walks straight in is hit 1.62 s after the entrance (1.92 s with the assist), 0.25 s (0.17 s) into
  the swing. (5.85, 7.15, 7.57, 2.00 and 2.32 s before D166.)
- D26: no support and no one-shot state the route needs; the spent log hangs above head height and the cut vine is
  scenery, so the exit stays reachable from every state.

## forest-1 bramble room (#364, D89)

`forest-1-bramble`, x 5600-6240 (640 px, one camera view), floor top y 320, walls at x 5600-5616 and 6224-6240. It is
appended at the map's end (forest-1 grew from 350 to 390 tiles) and listed after `forest-1-lever` in `Rooms`, so it is
played between the lever lesson and the route room. Room card: [rooms/forest-1-bramble.md](rooms/forest-1-bramble.md); trap
card: [TRAPS.md](TRAPS.md#creeping-bramble-bramble).

- RoomStart (5760, 272; 5632 until #500 moved it 128 px right); RoomExit (5920, 176, 32 x 32) on the shelf's left end.
- A solid shelf x 5904-6192, top y 208 (16 px thick, tiles row 13), with the floor running under it.
- #973 (D271, 2026-12-12): the shelf runs on to the left as a one-way deck (`Platform`) x 5616-5904 at the same height, over the pit and the two thorn roots; a `ThornTuft` x 6032 on the shelf and two `Rock`s x 5840 and x 5728 on the deck; `RoomExit` x 5632. The room's added 2.2 s lie after the arm, so the blind climb's retry (5.40 s) stays under D105's 6 s for the bramble as beat 5.
- A static `Ladder` x 6192-6208, y 208-320 (no lever, no `dropDistance`), one tile off the right wall; the 16 px between
  it and the wall are open down to the floor.
- `Bramble` x 6160, y 184, 64 x 24, `root=right`: rooted in the right wall's face, the band y 190-206 (Y down: 18 to 2 px
  above the shelf line), the grown arm over the ladder top and the shelf's last 48 px; the clump's always-lethal 12 px
  (x 6212-6224) are clear of the ladder. **Recipe:** a ladder whose top a bramble guards stands at least one tile off the
  root face, or its top is inside the clump and there is no way out (D89).
- Nothing else: the bramble is in view, cycling, from the entrance, and the floor walk to the ladder is out of its reach.
- Measured (`Forest1BrambleTest`): mastered route 10.73 s from a fresh start (the same with the longer-warnings assist),
  9.42 to 12.80 s over every start offset for a hero who goes when the lane is open or waits on the ladder; a blind climb
  from a fresh start is caught 6.70 s after the entrance. On the fixture `bramble-test.level` (same recipe) a blind climb-out
  after a fixed wait survives 37 of 80 offsets, the longest safe run 1.85 s (`BrambleTest`).
- D26: no lever, support or one-shot state; the arm comes back every 4 s, so waiting on the ladder always gives another
  window.

## forest-1 spider rooms (#484, D102, D103)

**Historical:** the coordinates, times and test notes in the list below are those of the #484 placement and are kept as its
record. Since #500 `forest-1-spider` is 1120 px (x 6880-8000) and `forest-1-climb` lies at x 8000-8640, 480 px right of the
x given here; the rooms as they are now, and their measured times, are under "Reworked under D105 with the snail" at the end
of this section and on the room cards.

The forest spider is placed on room cards in the order floor, wall, thread, each the only new reading on its screen (D72).
No shipped room could show it alone, so forest-1 grew from 430 to 510 tiles with two one-screen rooms at the map's end,
listed in `Rooms` so that the order is lever, **spider**, bramble, **climb**, route. Room cards:
[rooms/forest-1-spider.md](rooms/forest-1-spider.md), [rooms/forest-1-climb.md](rooms/forest-1-climb.md) and
[rooms/forest-1-route.md](rooms/forest-1-route.md).

- **`forest-1-spider`**, x 6880-7520, floor top y 320, walls x 6880-6896 and 7504-7520 (tiles copied from
  `forest-1-deadfall`). RoomStart (6912, 272); RoomExit (7456, 272, 32 x 48). `Spider` x 7184, y 304, `offNeg`/`offPos`
  3 (a D102 box): `position.x` 7136-7232, pounce reach x 7090-7302 at most. Measured (`Forest1SpiderTest`): 6.90 s baiting
  the pounce and striking in the recovery (the same on a retry), 5.85 s rushing with the sword, 5.17 s with a fireball;
  a hero who stops in its reach is bitten 2.32 s in (3.58 s before #497, when the leap could not leave the range). **Finding:** walking straight on is no answer here, unlike the
  beetle: the locked bite lands where he walks.
- **`forest-1-climb`**, x 7520-8160, floor top y 320, walls x 7520-7536 and 8144-8160 (the author's Option A after review).
  Two one-way `Platform` steps (x 7696 y 272, x 7760 y 240) lead onto a block (x 7808-7952, top y 208); the RoomExit (7824, 64,
  32 x 32) is on a shelf above it (x 7808-7904, top y 96), reached only by a running vertical `Escalator` (x 7904-7936, its top
  between y 96 and 160). RoomStart (7552, 272). `Spider` polyline from (8032, 320): `0,0 -80,0 -80,-112 -160,-112` (the floor
  right of the block, its right face x 7952, its top x 7872-7952; its reach on the top ends at x 7824). Measured
  (`Forest1ClimbTest`, every pause of 0 to 2 s on the second step, sampled every 4 frames): the lift ride alone 10.77 s; one fireball as it tops the
  block's far edge 10.77 s; baiting and striking it on the block top 13.33 s; even a shot during its leap wins (D102's tie rule);
  waiting under the lift is bitten 5.33 to 6.38 s in, walking to the lift once it holds the block top 5.57 to 6.92 s in (the
  retry cost), each pinned at every pause. **Finding (re-review):** with the lift's lowest stop at y 176 its underside touched
  the spider's frame, and twice in 31 pauses it cut the spider's leap short (the lift counts as a solid, `RoomGround.blocksObject`),
  so a hero waiting under it lived; the lift and the shelf moved up 16 px, and a full-cycle test keeps a spider under the lift. **Finding (review):** the first layout, a ledge climbed beside its face, let the jump onto the ledge stomp it as
  it came over the lip in 1,700 of 1,736 runs, so the room taught nothing; here the hero must wait for the lift, and the climb
  is what brings the spider to him. Contrast on the block's right face: wall frames 0.296 to 0.376.
- **`forest-1-route`** (below) gained `Spider` (id 150), a polyline from (1632, 320): `0,0 0,-112 -80,-112`, a 112 px
  thread from the ladder slab's right lip (hanging at x 1638) and the slab. A walker on the mandatory floor sets off the
  drop and is past the column when it falls, at every skitter phase with and without the assist, so the required 11.02 s
  and the 18.32 s with the refill are unchanged; a hero who stops under the lip is bitten 3.43 s in
  (`Forest1RouteTest`). The optional ladder detour meets it: it hears the hero at the ladder's foot and holds at the
  slab's left end while he climbs; its leap never leaves the slab's floor, so the ladder's top is out of its bite and (#497) it does
  not wind up there, and a hero who walks on along the slab is past when it lands, at every skitter phase with and without the
  assist (the drop off the pad's left end then stomps it, with or without the assist). A hero who stops mid-slab is bitten 5.55 s in
  (`Forest1RouteTest`; 5.22 s before #497).
- Tests changed by the two new rooms, and why: every forest-1 test that reaches a room by its index or by counting room
  changes now counts the two rooms (`RoomTest`, `RoomCeilingTest`, `AllocationBudgetTest`,
  `Forest1GuardTest`, `Forest1LeverTest`, `Forest1RouteTest`, `Forest1TreeTest`, `Forest1HiveTest`,
  `Forest1BrambleTest`, `FairyOffscreenTest`); `RoomCardsTest` counts 22 rooms. `Forest1RouteTest` counts two monsters and
  takes the spider out of the one test that checks the slab's geometry alone; its ladder climb now asserts the hero is never
  bitten. The new tests and the hive and bramble tests find their room by name (`HeadlessLevelHarness.room`), so a later
  insertion does not move them. No threshold or tolerance changed.

**Reworked under D105 with the snail (#500, D106, cards approved by the author 2026-11-19).** The numbers above are the #484
placement (historical); the rooms now are:

- **`forest-1-spider`**, x 6880-8000 (1120 px; the floor block, id 151, widened, the right wall, id 153, at x 7984, the tile layer
  given 30 columns of plain floor at x 7504), so `forest-1-climb` and everything in it moved 480 px right. Beats: the spider
  (unchanged), the `Snail` (id 168) x 7600, `offNeg`/`offPos` 1, a one-way `Platform` step (id 169) x 7440-7472 at y 288 (its
  pocket: in its sight, above its line), a `FallingStone` (id 170) x 7744 (zone x 7728-7776), a `ThornTuft` (id 171) x 7872;
  the exit at x 7920. 11.53 s, 2.88 s per beat; retry 11.23 s (`Forest1SpiderTest`). The snail is out of view while the spider is met.
- **`forest-1-climb`** (since the D166 review a root (a plain post until [#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727)) also hangs at x 8160-8176 down to y 192 (from a soil overhang, x 8144-8192, y 0-32, since [#1009](https://github.com/jlogicgames/edgard_in_kimeria/issues/1009); from the ceiling before), where the snail's 227 px gob splats; see the room card), x 8000-8640: a `FallingStone` (id 172) x 8112 (zone x 8096-8144) over the approach and a `Snail` (id 173)
  on the block top x 8336, `offNeg` 0, `offPos` 1. 13.33 s, 3.33 s per beat; retry 6.65 s (`Forest1ClimbTest`). Since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) the room lies at x 6240-7120 (880 px; every x above is 1760 px less) with an exit deck of two rocks and a tuft after the lift: 12.52 s, 2.5 s per beat, dearest retry 10.87 s (the deck's tuft); see the card.
- **`forest-1-route`**: a `Snail` (id 174) x 1576, y 304, with no patrol, under the slab, and a solid 16 x 16 stump (id 175, one
  tile) at x 1600-1616 that ends its line and sight to the right. 11.02 s, 2.76 s per beat; the bat, now beat 3, kills 5.43 s in
  (`Forest1RouteTest`). Load checks hold (`Snail.problem`: every line ends on floor or the stump, clear of the entrance and the exit).

## forest-1 hive room (#365, D90)

`forest-1-hive`, x 6240-6880 (640 px, one camera view), floor top y 320, walls at x 6240-6256 and 6864-6880. It is
appended at the map's end (forest-1 grew from 390 to 430 tiles) and listed after `forest-1-guard` in `Rooms`, so it is
played between the guard room and the tree room. Since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271) it is 1088 px wide and stands at x 14000-15088, at the end of the map, with two pits, an exploding stump and two rocks before the ladder; the coordinates below are those of the first build, the card has the current ones. Room card: [rooms/forest-1-hive.md](rooms/forest-1-hive.md); trap card:
[TRAPS.md](TRAPS.md#hanging-hive-hanginghive).

- RoomStart (6272, 272); RoomExit (6832, 160, 32 x 48) on the ledge. A solid ledge x 6624-6864, top y 208 (tiles rows
  13-19), against the right wall.
- `HangingHive` x 6440, y 232 over open floor (band x 6448-6456, y 258-320), a `Decor:trunk` at x 6424 for its bough; a
  `Stone` at x 6336, y 308 by the entrance.
- A static `Ladder` x 6608-6624, y 208-320 against the ledge; `HangingHive` x 6604, y 96 over it (band x 6612-6620, y 122-320,
  down the whole ladder), period 4.5 s, phase 2, a `Decor:trunk` at x 6588. **Recipe:** a hive over a ladder needs a period
  that leaves the climb room: here the window from the last stinger leaving the foot to the next head reaching the ledge is
  2.94 s for a climb of about 1.6 s (`HangingHiveTest`); measure any other ladder with the climber there.
- Measured (`Forest1HiveTest`): mastered route 7.12 s from a fresh start, 6.85 to 12.22 s over start offsets of 0 to 9 s with
  and without the assist; a hero who never waits dies in all 45 tested offsets, 3.1 to 7.5 s after the entrance (12 at the
  floor hive, 33 at the ladder). The stone knocks the floor hive down by a jump-throw (28 of 28 throw points), a fireball by a
  jump-fire (10 of 13 timings).
- D26: no lever, support or one-shot state; both hives come back every period, so waiting outside a band always gives
  another window.

## forest-2 re-tuned for the 14x28 hero (#705, D166)

The room cards hold the current positions and times; the room sections below keep their original measurements as history where
they differ. Scripted heroes, no playtest.

| Room | Change | Why | Required route |
| --- | --- | --- | --- |
| `forest-entry` | one-way ledge 122 removed; entrance x 64 to 40 | the new jump flew from the ledge over the leg-hold and pit 2; length | 8.37 to 6.38 s (1.60 s per beat) |
| `forest-walls` | climb moved left, first wall x 912 y 192 to x 864 y 176, second x 992 to 960, YellowMob 1040 to 1016, exit 1216 to 1232; after review the first wall's top y 176 to 144 and branch A2 y 208 to 224 | branch A1 reached the first wall; then a jump from A2 reached it and skipped the top branch (151 of 3,036 take-offs; `ForestWallsTest.noJumpFromTheSecondBranchSkipsTheTopBranch`) | 5.55 to 5.72 s, then 5.52 s |
| `forest-fissure` | branch and root B 16 px left, root A 8 px left | a branch jump cleared the second column | 9.30 to 8.97 s |
| `forest-glade` | both thorn roots zone 64 to 80 (88 after review); the second root x 4360 to 4376 (`zoneRight` 64); the wolf's lunge 160 to 182 px and bay step 120 to 155 px/s (`Wolf`) | a walker passed a root; a runner was no longer bitten without the assist; the longer lunge reached the second root's old place (x 4373) | 9.33 to 7.60 s (2.53 s per beat) |
| `forest-roost` | thorn root x 4608 to 4612, zone 64 to 80, entrance 4512 to 4500; after review zone 88 and entrance 4488 | a walker passed the root; the 80 px zone left 0.01 s | 6.43 to 5.07 s, then 5.17 s |
| `forest-hollow` | thorn zone 64 to 80 (88 after review), rising swarm 6 px higher | a walker passed the root; 30 px swarm clearance | 10.08 to 9.08 s |
| `forest-ridge` | ledge x 6144 to 6176; lower floor leg x 6288-6384 to 6304-6400; first mound x 6384-6448 to 6400-6448; first root x 6064 to 6080 (`zoneLeft` 80, `zoneRight` 64); tuft x 6600 to 6608 (zone 80); second root `zoneLeft` 144, `zoneRight` 64; the wolf's lunge and bay step as above | walkers passed the thorns, also after the tuft jump; most walk-forward runs must be bitten without the assist (D165); walking on from the ledge's back end must still escape the leap, clear of the first root | 10.68 to 8.63 s (2.88 s per beat: the tuft and the second root, 96 px apart, are one beat) |
| `forest-canopy` | 64 px longer; vine, root, stone and exit moved right, entrance 1344 to 1296, vine 4 px higher, `phase` 2.77 to 0.6 | density, the vine in view for a period, its safe window | 9.48 to 8.20 s (1.64 s per beat) |

Later change ([#717](https://github.com/jlogicgames/edgard_in_kimeria/issues/717), 2026-12-01,
[D166](DECISIONS.md#d166-the-heros-body-is-1428-and-he-runs-and-jumps-in-proportion-705-2026-11-28-amends-d79-d98-d151-d154)):
the `forest-canopy` vine, its dirt block and snag moved 96 px left (vine x 1850), `period` 3.7 s, `phase` 0.2, so that the
whole sweep is in view from the entrance. Required route unchanged at 8.20 s.

## forest-2 fissure room (#366, D91)

`forest-fissure`, x 3008-3648 (640 px, one camera view), floor top y 320, walls at x 3008-3024 and 3632-3648 (the right
one above the ledge only). It is appended at the map's end (forest-2 grew from 188 to 228 tiles; the `Deadline` already
reached x 3712) and listed after `forest-walls` in `Rooms`, so it is played between the wall room and the canopy.
Room card: [rooms/forest-fissure.md](rooms/forest-fissure.md); trap card: [TRAPS.md](TRAPS.md#ember-fissure-emberfissure).

- RoomStart (3040, 272); RoomExit (3600, 176, 32 x 48) on the ledge, against the right wall (x 3584 until #327 moved it
  16 px right, clear of the beetle's blast). A solid ledge x 3424-3648, top y 224 (tiles rows
  14-19, the ground-edge tiles), against the right wall.
- `EmberFissure` A x 3232 (map y 332: the SpawnPoints layer is drawn 16 px up, so its top is y 316 and its floor line 320)
  on open floor, defaults (period 3.5 s, jet 1.0 s, height 96, phase 0).
- One-way `Collisions:Platform` 32 x 16 at x 3328 and 3360, y 272 (the branch); `EmberFissure` B x 3360, phase 1.75, under
  it: its column x 3364-3372 rises from 320 to the ledge top 224, through the branch.
- **Recipe:** the step is the fixture's (`fissure-test/step.tmx`): wait on the floor short of the branch (body front
  x 3300) until a jet ends, jump on to the branch, through the column, and on to the ledge; the climb takes 3.75 to 6.73 s in
  the fixture. B is half a period out of step with A, so a hero who crosses A right after its jet meets B mid-calm.
- **Beetle on the ledge (#327, D100):** `Beetle` (id 159) map x 3508, map y 224 (floor line 224), `offNeg` 0, `offPos` 2:
  centre x 3520-3552, blast at most x 3480-3592, y 192-224, 8 px short of the exit; the lip x 3424-3480 is outside every
  blast and its trigger. It hears the hero only on the ledge (its 48 px band is y 176-224), waits at its range end facing a
  hero on the lip, and is answered there: a fireball from the lip (one charge; the room has no stone), the lure (step in
  until it commits, step back on to the lip), or walking straight on past it with the assist (80 px in its 0.8 s wind-up);
  at the default 0.4 s that walk dies at 24 of 28 crawl phases (D172, accepted 2026-11-30). Its blast never reaches the branch or the floor below.
- Since #947 a pit (x 3264-3328) follows A and B's phase is 0.6 s; current times: the room card. Measured before it (`ForestFissureTest`, `RoomReplayTest`, 2026-11-18, with the beetle): the mastered route by the lure 9.30 s from
  the entrance (three identical attempts), 8.60 s with a fireball from the lip, 8.25 s on every collection return (the
  beetle stays gone; the 0.17 s over the old 8.08 s is the exit's 16 px; both pinned in `RoomReplayTest`), 6.40 to 10.27 s
  over start offsets of 0 to 3.5 s with and without the assist (pinned in `ForestFissureTest`); a death in the beetle's burst
  after the mastered climb (a stop beside it when it commits) 8.35 s from the entrance at offset 0, 8.75 s at worst over the
  offsets after the wait (11.70 s from entering); a careless walker dies at A at 23 of 71 offsets, at most 3.5 s after entering. Before the
  beetle (#366): 8.08 s, 5.18 to 8.63 s over offsets. Contrast at the placed fissures over `2c3f66`: fissure 0.377, jet tile
  0.349, tip 0.398; the beetle on the ledge outline 0.334 to 0.519, body at most 0.591 (as at its forest-1 spawns).
- D26: no lever, support or one-shot state on the route; the clock restarts with the room; the beetle needs no charge and
  a retry rebuilds it at its spawn.

## forest-2 glade room (#331, D115)

As built; since D167 the trunk, branch, first root and entrance stand elsewhere ([the table](#passages-raised-to-48-px-704-d167-2026-11-29), the room card).

`forest-glade`, 1424 px since #1105 (1056 px since #975, was 832 px at x 3648; 1.7 camera views). The x below are of the room as #975 left it in the old shared map, x 3424-4480: floor top y 320, a left wall at x 3424-3440 and a right wall at x 4464-4480
(down to the floor). It is appended at the map's end (forest-2 grew from 228 to 280 tiles) and listed after
`forest-fissure` in `Rooms`, so it is played between the fissure room and the canopy. The `Deadline` is unchanged: the room has no
pit. Room card: [rooms/forest-glade.md](rooms/forest-glade.md); monster card: [GAME_DESIGN.md](GAME_DESIGN.md#wolf-card-built-d115-331).

- RoomStart (3680, 272); RoomExit (4448, 272, 16 x 48) on the floor against the right wall (16 px wide: a 32 px exit at x 4432 would lie inside the wolf's sense box, x 3727-4447, and fail its load check).
- `ThornRoot` x 3808, `zone` 64 (map y 312: the SpawnPoints layer is drawn 16 px up), the only other beat before the wolf, and a second `ThornRoot` x 4360, `zone` 64, past the wolf's reach (x 4351 at most), as the third beat. D116 removed the wall jump, so the room's first design (a 96 px wall-jump block before the exit) was replaced by it.
- A 32 x 32 solid trunk x 3920-3952, y 288-320 (ground tiles, `tools/parallax_game.py` gives it its faces), and a 64 x 16 one-way
  `Collisions:Platform` branch x 3952-4016, y 288, flush with the trunk top.
- `Wolf` x 4144 (map y 312), `offNeg` 10, `offPos` 0: it trots x 3984-4144, the 160 px minimum. Its load checks pass with the
  entrance's body 18 px outside its sense box (x 3727-4447) and the exit on the floor 1 px right of it (x 4448). Moving the wolf right or widening its range puts the exit inside its sense box and fails `Wolf.problem` at load.
- **The pocket:** the one-way branch. A solid block's face cuts the wolf's sight at eye height, a platform does not, so the
  hero on the branch is seen from its floor, 32 px up, out of its 24 px lunge box. The trunk hides a hero on its top and on the
  floor before it (`ForestGladeTest.theTrunkHidesAHeroOnItsTopAndOnTheFloorBeforeItFromTheWolfForAWholePatrol`).
- **Recipe (the mastered route, D165):** jump the thorn root, jump on to the trunk, walk out on the branch and wait until the wolf
  bays, standing back past the branch's end; step off the end, stop in the air as it leaps, strike it with the sword while it
  recovers (with the longer-warnings assist it does not leap: swing as its lunge comes), then run to the second thorn root
  (x 4360), jump it, and walk to the exit (`ForestGladeRoute`).
- Answers on its floor (`ForestGladeTest`): a jump a quarter second after the commit clears the lunge from every commit gap of 1 to 72 px
  with and without the assist; a hero who stays put is bitten; a runner is bitten without the assist and missed with it, and then
  climbs the trunk, a refuge; a swing at its wind-up makes it hop back, and the next one kills it as it recovers; the branch, the
  trunk top and the floor from x 4264 on are never committed to.
- Measured (`RoomReplayTest`, `ForestGladeTest`, 2026-11-28, scripted hero): the mastered route 9.33 s (three identical attempts;
  3.11 s per beat), 9.03 s with the assist, safe from every start moment over 12 s, 7.42 s on a collection return with the wolf gone;
  the most expensive death on that pace is the second thorn root, 8.63 s from the entrance (D105's 6 s limit is for a first meeting
  that is not among the first two beats, which the wolf, beat 2, is not, and 8.63 s is under D105's 15 s split rule); a hop down in
  front of the wolf is bitten at 4.62 s; the first thorn root kills a hero who walks straight on at 1.17 s. A walk forward without
  the dodge: [D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28).
  Contrast of the placed wolf over its range (`check_contrast.py`, measured 2026-11-21): live frames, outline 0.411 to 0.542
  (floor 0.28), body (decor) 0.152 to 0.197 (ceiling 0.20). The numbers are a scripted hero's. The room was
  played by the author 2026-11-28 in the web build: much better, fair and audible, kept as it is ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)); the bare soil under its exit found in that play (x 4400-4464) is fixed. The wolf's rule of never resting off its floor came
  after that build and was not played; desktop was checked only by the agent's scripted harness. No novice playtest
  ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- D26: no lever, support or one-shot state on the route; the wolf gives up after 1.5 s of bay and cannot hold a place; a retry rebuilds
  it calm at its spawn.

## forest-2 roost room (#330, D145, D146, #1004, D310)

`forest-roost`, its own map `assets/tiles/forest/forest-roost.tmx`, x 0-928 (928 px, 1.45 screens; it was 736 px, 1.15 screens, until #1004 added 192 px of start floor), floor top y 304, side walls at
x 0-16 and x 912-928 (down to the floor). The `Deadline` is unchanged: the room has no pit. Room card:
[rooms/forest-roost.md](rooms/forest-roost.md); monster card: [GAME_DESIGN.md](GAME_DESIGN.md#flying-beetle-card-built-d145-330).
Object positions are on the room card; every x below is room x. Before #1004 each of the objects stood 192 px to the left of where it does now.

- **The pocket:** on the floor under the one-way ledge (x 512-576, top y 240). The beetle's line crosses the ledge: it flies
  over it, 48 px above its top, and a one-way platform cuts the line of its dive. A hero's centre at x 511 to 558 is never
  committed to; beside the ledge on either side, and on it, he is dived at and can leave the blast's reach (`ForestRoostTest`).
- **Recipe (the mastered route, four required jumps):** jump the first log (x 64-96) from the start floor, jump the second (x 192-224) as you land, jump the thorn
  root (take-off at frame x 266) and walk right: the beetle commits behind him; since #947 the stone strikes ahead, so he stops short of it
  (its zone is x 692-824), lets it fall, walks on and jumps the third log (x 848-880) before the exit.
  The three logs are 32 x 16 px blocks on the floor (16 px, so the shape stays `flat`, D272); the first two have 96 px between them (a 128 px pitch), which one jump (114 px) does not cross.
- The stone hangs under a drawn soil overhang (x 784-848, y 0-96, solid to y 92 since #947) and starts at its lip, world y 92 (96 until #947; y 108 in the
  map, whose `SpawnPoints` layer is drawn 16 px up; D194, #792): on the default line the lip showed only half at the top edge beside
  the HUD's fireball icons, and at y 48 the drifting cloud lay behind its cue once the camera scrolled (D146). The drop is 196 px,
  a flight of about 0.65 s (it was 288 px, 0.80 s from the room top, before D194).
- Foreground: `tools/parallax_game.py` (`forest-roost` entries); the pieces of the usual set that would cover the beetle or the ledge (rule B) are left out
  and the root curtain stands left of the entrance. A `near-fern` hangs at x 528 and a `near-sprig` at x 776 and one at x 260, a `rise-reeds` stands at x 235, and a
  `rise-fern` stands partly out of view at each end (x -244 and 1056, D153, #664); the right one stands at x 1056, not 1004, so that no leaf of it hides the hero at the top of his
  jump over the third log (a playtest of 2026-12-22 found 53 % of his figure covered there).
- Widening (D146, then #1004): D146 copied 6 tile columns of plain floor left of the old x 4688 and moved every object right of it 96 px; #1004 copied 12 more columns left of the first
  old column and moved every object 192 px right.
- Measured before #947 (current times: the room card; `RoomReplayTest`, `ForestRoostTest`, `FirstMeetingPocketTest`, 2026-11-27, scripted hero, forest-2.tmx SHA-256
  `9b7e0d72f1594f2be8674716820664ffbf555dae81061b22c58b161f54d87191`): the mastered route 6.43 s (three identical attempts, with and
  without the assist, 2.14 s per beat, the same on a collection return); every start delayed 5 frames at a time through 12 s
  reaches the exit with the beetle committing on the way; stopping under the beetle dies at 4.42 s, under the stone at 7.0 s from
  the entrance. Evidence limit: a scripted hero, no novice playtest
  ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- D26: no lever or support in the room; the stone is the one one-shot object and blocks nothing; a retry rebuilds the beetle calm on
  its route.

## forest-2 hollow room (#645, D151)

`forest-hollow`, x 16960-17888 (928 px), floor top y 304, side walls at x 16960-16976 and x 17872-17888 (down to the floor). It is
stored at the map's end and listed after `forest-roost` in `Rooms`, so it is played between the roost and the canopy. It was first
appended at x 5216-5952 (736 px); for the jump rule (D271, [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974)) it
moved behind `forest-burrow` and gained 192 px before its exit, with two steps (16 px and 112 px wide, then 32 px against the wall, the exit on it) in that stretch. The `Deadline` is unchanged: the room has no pit. Room card:
[rooms/forest-hollow.md](rooms/forest-hollow.md); monster card: [GAME_DESIGN.md](GAME_DESIGN.md#mosquito-swarm-card-built-d151-645).
Object positions are on the room card.

- **The pocket:** on open floor at x 17094, 40 px short of the low swarm's sweep (its line with the 12 px of scatter), the stone at
  his side. The second swarm stands far enough right that the camera does not show it from there.
- **Recipe (the mastered route):** wait with the body's right edge near x 17130, jump when the swarm comes (its left edge between
  x 17194 and 17164), walk on, jump the thorn root (take-off at frame x 17318), wait short of the second root (x 17580) and jump it and the
  second swarm in one leap while the swarm hangs low, land on the first of the two steps (x 17664, 176 px wide, wider than a running jump carries from its foot), jump the
  thorn tuft on it (x 17728) and then the second step (x 17840), so each jump lands on its own step (`ForestHollowRoute`; [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), before it he walked under the swarm while it was high).
  The room asks for 4 required jumps and a chain of 2 beside the second swarm (D271, `RoomReplayTest.forestHollowRequiredRouteFitsTwentySecondsAndAsksForItsJumps`).
- Foreground: `tools/parallax_game.py` (`forest-hollow` entries): fewer low pieces than the other rooms, and no clump or fern over
  either swarm's line, because they would cover it (rule B); the second clump stands at room offset 443 and the right fern at 884. The start corner takes a `near-fern` instead of the
  canopy (a thrown stone, D113), the middle a sprig at x 464 with a `rise-fern` at x 1001 (the reeds at x 853 covered the tuft),
  and a `rise-reeds` stands partly out of view at the start (x -42, D153; the planks of that corner left no room for it until D299).
- Measured (`RoomReplayTest`, `ForestHollowTest`, `FirstMeetingPocketTest`, 2026-11-27, scripted hero, forest-2.tmx SHA-256
  `6c3ec8568e4b45046f134e128b27ce8d4d78555fd8132e04c0e61f87515fbe74`): the mastered route 10.08 s (three identical attempts, 3.36 s per beat), 6.43 to 13.35 s over start delays of 5 frames
  at a time through 12 s, with and without the assist, 6.43 s on a collection return. Evidence limit: a scripted hero, no novice
  playtest ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- Measured after the steps (2026-12-12, same tests): the mastered route 13.52 s, 7.12 to 13.53 s over the start delays (14.10 s while the first step was 48 px wide and bare). The room is
  longer by design (D271); the route stays under the 20 s of D19.
- D26: no lever, support or one-shot object on the route; both swarms are passed by timing; the stone and charges are optional;
  a retry rebuilds both swarms at their spawns.

## forest-2 ridge room (#525, D158, D165)

`forest-ridge`, 1592 px since #1105 (1224 px since #975, was 864 px at x 5952). The x below are of the room as #975 left it in the old shared map, x 5592-6816: floor top y 304, side walls at x 5592-5608 and x 6800-6816 (down to the floor). It is
appended at the map's end (forest-2 grew from 372 to 426 tiles) and listed after `forest-hollow` in `Rooms`, so it is played
between the hollow and the canopy. The `Deadline` is unchanged: the room has no pit. Since [#719](https://github.com/jlogicgames/edgard_in_kimeria/issues/719) the entrance is at x 5961 (5968) and the first root's left zone 88 px (80); the current figures are on the room card, the ones below are of their date. Room card:
[rooms/forest-ridge.md](rooms/forest-ridge.md); monster card: [GAME_DESIGN.md](GAME_DESIGN.md#wolf-develop-card-built-d158-525).
Object positions are on the room card.

- **The route:** the wolf is a polyline over three floor legs, the floor and two mounds 16 px high (64 px and 48 px wide) with a
  32 px trench between them (a gap leap and a step leap). It starts on the right mound facing the hero and comes down toward him.
  The trench is shallow, so a hero in it is safe from a bite and climbs out.
- **The pocket:** a one-way ledge at x 6144-6208, y 272, 32 px above the floor leg. The wolf sees a hero on it (a platform does not
  cut its sight), cannot reach him there, and bays 40 px back.
- **Why a walk forward meets it (D165):** the wolf starts on the right mound and patrols toward the entrance, and the 176 px of
  floor from the ledge to the first mound is flat, with no jump of the room on it, so its lunge and its leap off the perch have
  room there; the two mounds, the tuft and the second root lie beyond.
- **Recipe (the mastered route, D165):** jump the thorn root (take-off at frame x 54 from the room's left), jump on to the ledge
  (x 135), wait until the wolf bays, step off its far end, stop in the air as it leaps, strike it with the sword while it recovers
  (with the longer-warnings assist, as its lunge comes), jump up the first mound and out of the trench, jump the tuft (x 590) and
  the second root (x 708) (`ForestRidgeRoute`).
- Foreground: `tools/parallax_game.py` (`forest-ridge` entries): few low pieces and no stem between the mounds and the exit,
  because they would cover the wolf's route or a thorn (rule B). The left edge leaf and fern moved 16 px left with the entrance.
- Measured (`RoomReplayTest`, `ForestRidgeTest`, `FirstMeetingPocketTest`, 2026-11-28, scripted hero, forest-2.tmx SHA-256
  `805a6d48b7aa5f57a7015763cfbe1ba8e3e4420aedeb32ce8361824d5c65414c`): the mastered route 10.68 s (2.67 s per beat), 10.12 s with the assist, safe from every start moment over 12 s with and
  without it (8.88 to 14.65 s), 7.95 s on a collection return. A walk forward without the dodge: the numbers on the room card.
  The numbers are a scripted hero's. The room was played by the author 2026-11-28 in the web build: much better, fair and audible, kept as it is ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)); long waits are accepted, and that beating the wolf with a jump is still
  not hard is noted with no change asked. The wolf's rule of never resting off its floor came after that build and was not played;
  desktop was checked only by the agent's scripted harness. No novice playtest
  ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- D26: no lever, support or one-shot object on the route; a retry rebuilds the wolf calm at its start.


<a id="forest-2-copse-rooms-855-d205"></a>

## forest-3 copse rooms (#855, D205)

`forest-copse`, x 6816-8736 (1920 px, three screens), floor top y 304, side walls at x 6816-6832 and x 8720-8736; appended at the map's end after `forest-ridge`
and listed after it in `Rooms`, the eighth room of `forest-3`. Its side room `forest-copse-den`, x 8736-9376 (640 px, one screen), is a `SideRoom`
marker and stays out of the play order (D205). Object positions, the sketch and the measurements are on the cards ([rooms/forest-copse.md](rooms/forest-copse.md),
[rooms/forest-copse-den.md](rooms/forest-copse-den.md)); the scripted routes are `ForestCopseRoute` (the long room, with and without the nook), `ForestCopseDenRoute` (the escape) and the
tests `ForestCopseTest` and `ForestCopseDenTest`.

- **Why the room is long and has no checkpoint:** the author's order (#853, 2026-12-05 and 2026-12-06); D105's 15 s retry limit is argued on the card.
- **Reworked (#954, 2026-12-11):** the plain stone left, and a pit, a step under the decoy's ledge (now y 208) and a stone that strikes ahead at the second burl joined the room; the card has the figures, which replace the older ones below.
- **Denser (the author, 2026-12-07):** a falling stone at x 7376, a snail at x 7500, a wolf on x 7600-7776, a spider on x 8000-8064 and a leg-hold at x 8576 joined the room. The required route (`ForestCopseRoute`) takes **17.25 s** for eleven beats (17.23 s for six before); the 145 start moments take 15.42 to 19.42 s (19.25 s at most with the longer-warnings assist).
- **The nook:** a one-way platform at x 7200-7264, y 240, over the first burl's foot. The flying beetle patrols just short of it (x 7152-7168) and its dive cannot reach a hero under it; a hero waiting for the burl's calm under it is safe, one waiting in the open short of it is dived on in some start moments.
- **The decoy:** a `DecoyPortal` at x 8392-8424 on a one-way ledge (x 8312-8440, y 208), `DecoyStart` on the same ledge at x 8328. The route never leaves the floor. The foreground keeps clear of both portals.
- **Foreground and decor:** the installer `tools/parallax_game.py` makes both rooms' layers, and the long room's foreground groups; the long room holds two crowned trees (x 6940 and 8630) and one crownless snag (x 7760) (D162; no crown passes the decor contrast limit in the long room's middle, so a snag stands there, D205). Since the denser room (#890) the middle also has **no tall rising stem**: the longest stretch without one is 2542 px of foreground-layer x (1270 px before), because the old spots of the reeds collide with the new objects and no piece fits (`validateParallax` passes and says so, the D153 exception).
- **The den is a cave** ([D209](DECISIONS.md#d209-every-side-room-is-a-cave-873-2026-12-07-amends-d108-d153-d162-d163-d177-d205)): a solid ceiling 48 px thick, a floor of bare stone, thirty falling stones over its two screens (D300); no tree, foreground or wind.
- **The den:** a gauntlet with a prize, measured by the escape rate of a hero who replays one learned escape from 121 start moments (12 escape, about 1 in 10, D205). It is not a time-budget room (D173); the sweep and its band are in `ForestCopseDenTest`.

## forest-2 gate room (#852, D206)

`forest-gate`, 1536 px since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (800 px before). The x below are of the room as it stood in the old shared map, x 9376-10176: floor top y 304, side walls at x 9376-9392 and x 10160-10176 (down to the floor). It is listed after `forest-burrow` in `Rooms` (room 12 of 14). The room has no pit. Card and object positions: [rooms/forest-gate.md](rooms/forest-gate.md).

- **The way out is not there.** The `RoomExit` (x 10144, y 256, 16x48, against the right wall) carries `dormant` = true, so the room starts with a bare wall. The `Trigger` "Portal lever" (x 10048, 96 px before the exit; x 10016 before [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) has `target` = the exit's object id. Pulling it plays `portal_open` and grows the portal from a point at the centre of its oval over 1 s; the exit is live only when it has grown.
- **The route:** beat the RedMob (x 9712), stand short of the leg-hold (x 9872) until it snaps and walk over it, stop short of the shards of the stone that strikes ahead (x 10004, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)) until it has landed, pull the lever, walk to the portal. The 96 px between the lever and the exit are empty: nothing lethal comes after the pull.
- **The hint:** one zone message over the right 256 px (`Hints` layer, `HINT_PORTAL_LEVER`).
- Foreground: `tools/parallax_game.py` (`forest-gate` entries): a low reed piece rises clear of the leg-hold (rule B) and a fern fills the middle stretch (D153).
- Measured (`RoomReplayTest`, `ForestGateTest`, 2026-12-06, scripted hero): the mastered route 6.48 s over four beats, 7.03 s with the growth waited out, 5.98 s on a collection return (6.95 and 6.45 s since [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), 2026-12-11); the leg-hold retry is 3.77 s in.
- D26: the lever is one way and cannot be spoiled; a retry shuts the portal and the lever stands unpulled again.


## forest-1 lever room (#418, D86)

Built by [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418) after the D84 playtest of 2026-11-17: the author pulled the `Route` lever of the route room, saw only the ladder react, did not notice the lift stop and thought the room impassable. By the author's decision of the same day, a short teaching room stands between `forest-1-traps` (room 2 since #375) and `forest-1-route`: one lever, two mechanisms next to it, both in view at the moment of the pull, and a mistake that costs nothing. The card is written first ([rooms/forest-1-lever.md](rooms/forest-1-lever.md)); the rule and the split between the author's decisions and the agent's are in [D86](DECISIONS.md#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17). **Author check, not a novice playtest:** the numbers below are from a scripted hero with real keyboard input; the author played the room on desktop on 2026-11-17 and confirmed that everything is clearly visible (see D86).

Coordinates are the map's: **world Y grows downward** (floor top y = 320, `y` is an object's top edge, a smaller y is higher on screen). **Placement:** the room is authored after the end of the map, at x 4320-4960 (the map grew from 270 to 310 tiles, `nextobjectid` 115, the level `Deadline` from 6176 to 6816 px), and is listed in the `Rooms` list between `forest-1-traps` and `forest-1-route`, which sets the play order (mob, traps, lever, route, guard, tree), exactly as #375 did for `forest-1-mob`: no existing object, collision or tile moved. SHA-256 before `c5acdc5a30bac873735246ccda12cdd5edbcf5ea1dc96a238d9cd0f7058ec9b8` (origin/main after #429), after `4b9ced293cad0e9c61bd770bbf4edddbce94ac166f57d23bff3f4ff42d9a3f64` (of the old `forest-1.tmx`, gone since D286). Checked by script: every object and tile column of the old map is unchanged (the first 270 columns are identical, every old object is identical except the `Deadline`'s width) and only the 11 new objects (ids 104-114), the 40 appended columns and the three `Rooms` entries are new.

```
local x/16  0123456789012345678901234567890123456789   (room 3 only; x = 4320 + 16 * column)
y96-208     ..........................L.............   the raised ladder hangs here (x 4736): its foot is level with the ledges' tops
y192        .............v..........................   the lever v on the slab (x 4528)
y208        ........sssssss............EEEEEEEEEEEE.   slab s (x 4448-4560); exit ledge E (x 4752-4944); the lowered ladder's top is level with E
y176-208    ..................................ccc...   the room exit c on E (x 4864-4912)
y240-304    ......ll................................   the lift l runs here (x 4416-4448, y 240-304)
y304        ..@.....................................   entrance 4352
y320        ========================================   floor under the whole room; end walls at x 4320 and 4944
```

*History: the table, the sketch and the measurements of this section are the #418 build (2026-11-17), for the 11x22 hero at 100 px/s whose hop rose about 58 px. Since D166 the jump rises 77 px, a hanging post (x 4688-4704) stops the leap from the slab, and the required route is 7.48 s: see "forest-1 re-tuned for the 14x28 hero" above and the room card.*

| What | Object | x (px) | y (px) | Size | Properties | Role |
| --- | --- | ---: | ---: | --- | --- | --- |
| Trap course exit | `RoomExit` (id 45), room `forest-1-traps` | 1216 | 272 | 32 x 48 | none | unchanged: it now leads into this room |
| Room 3, `forest-1-lever` | `Room` (id 112), `RoomStart` (id 113) | 4320 | 0 | 640 x 368; start 4352, 272 | none | one screen wide (the camera shows 640 x 360), so the whole room is in view wherever the hero stands; safe entrance, floor under it, nothing in reach |
| Lift | `Escalator` `Lesson` (id 106) | 4416 | 240 | 32 x 16 | `isVertical`, `offNeg` 0, `offPos` 2 | starts running at its top (y 240), descending, 50 px/s between y 240 and y 304 (2.56 s a cycle); the only way up to the slab; boardable from the floor while it is at y 248.2 or lower |
| Slab | collision (id 110) | 4448 | 208 | 112 x 16 | plain collision, floating | the lever's ledge, 112 px above the floor (a hop is about 58 px, a boarding reach 71.8 px): out of reach from the floor; 32 px above the lift's top (a hop); the floor passes under it |
| Lever | `Trigger` `Lesson` (id 104) | 4528 | 192 | 16 x 16 | none (legacy name link) | on the slab; pulled with Up, only standing on the slab (swept); 80 px from the lift, 192 px from the ladder (nearest edges) |
| Ladder | `Ladder` `Lesson` (id 105) | 4736 | 96 | 16 x 112 | `dropDistance` 112 | starts raised, foot 112 px above the floor and 176 px from the slab's end; lowered y 208-320, its top rung level with the exit ledge; the only way on |
| Exit ledge | collision (id 111) | 4752 | 208 | 192 x 112 | plain collision, not a `Wall` | 112 px high, against the ladder's right side and the right wall: reachable only by the ladder |
| Room exit | `RoomExit` (id 114), room `forest-1-lever` | 4864 | 176 | 48 x 32 | none | on the ledge top, 112 px from the ladder, 32 px before the right wall; leads to the route room |
| Floor, walls | collisions 107, 108, 109 | 4320 | 320 | 640 x 48; walls 16 x 320 at x 4320 and 4944 | | closed room; the invisible ceiling (D38) is added by the loader |

The lever, ladder and lift share the name `Lesson` (the legacy name link of `RoomChecks.trigger` and `tools/check_tiled_links.py`, as the route room's `Route`): the ladder is the lever's face. The authored state is the route room's: ladder raised, lift running. No code was needed. Tiles: the floor, the two end columns and the exit ledge copy the route room's art (ids 22-24, 42-44, 62-64, wall columns), the slab uses the platform block ids 26-28 that the other forest-1 slabs use. No new art, no hint, no monster, no hazard, no pickup, no one-shot object.

### How it plays

The whole room is on screen from the entrance: a lift moving beside a ledge with a lever on it, a ladder hanging in mid-air to the right over a ledge that carries the exit, nothing else. **Route:** walk to the lift, hop on when it comes down within reach, ride it up and hop onto the slab, walk to the lever, pull it: the ladder comes down at once on the right (about 0.7 s) and the lift beside the hero stops. Walk off the slab, walk under it to the ladder, climb, walk to the exit. **Why it teaches the link:** the way on needs both mechanisms in turn, and one lever changes both: the lift is the only way to the lever, the ladder is the only way to the exit. The pull happens with the lift 80 px away (it just carried the hero there and now stops) and the ladder 192 px away (it comes down), both inside the same view. **A wrong pull:** pulling again raises the ladder and restarts the lift; nothing is lost and there is nothing to be hurt by.

### Recovery and D26 (swept by `Forest1LeverTest`)

- The lever is a reversible toggle, in reach only standing on the slab; never from the floor, the lift, the ladder or the exit ledge (swept over every x and four heights in both lever states), so no support is taken from under the hero.
- The slab is floating, so the floor runs from the entrance to the exit ledge's face. From the floor the hero is never shut in: with the ladder raised the lift is running and is boarded from any floor x (the lift stays within the boarding reach, so no stopped state exists with the ladder raised), with the ladder lowered the ladder reaches the floor. The first version had a slab solid down to the floor: the sweep found a hero who dropped left of it after a pull, with the lift stopped out of reach and the lever on the slab, with no way back (a soft-lock). The floating slab removes it.
- Every state reached by supported actions (the hero waits 0 to 2.5 s on the slab in 26 steps so that the pull stops the lift at different heights, then pulls 1 to 4 times, then stays, drops to the right or drops to the left): 312 runs, and every floor position in both lever states, reach the exit with ordinary keys and no Restart Level.
- The raised ladder and the exit ledge are out of reach from the slab, with every kind of key spam (a leaping hero gets at best 55 px short of the ladder: since D166 a hanging root, x 4688-4704, stops the leap) and from the floor.
- State boundary: death and room retry restore the authored state (ladder raised, lift running from its top, lever down, hero at x 4352, the room's RoomStart). The room is secured when the hero leaves it, like the others.

### Measured (scripted hero, real input; author check, not a novice playtest)

| Route | Result | Budget |
| --- | ---: | --- |
| Required (walk, ride, hop, pull, drop, walk, climb, walk), three identical attempts after retries | **8.43 s** (before D166; 7.48 s since) | about 20 s (D19) |

**Agent check in the running web build (Chrome, 2026-11-17):** the room renders as one view; the hero rode the lift up, hopped onto the slab, pulled the lever (Up + Action), dropped, climbed the lowered ladder and walked to the exit, and the route room loaded (observed on the first version of the branch, which inserted the room at x 1280 instead of appending it; the room's layout and mechanics are identical); no console errors. **Chrome check of the appended version (2026-11-17, orchestrator):** the room chain `forest-1-mob` to `forest-1-traps` to `forest-1-lever` to `forest-1-route` ran in the web build; each transition put the hero at the next room's RoomStart with the camera inside the room; no console errors. The full lever-room route (lift, slab, pull, ladder, exit) was played on the first version only; on the appended version the lift boarding was not repeated (tool latency). While the hero holds Up at the lever the fairy glows the lever, the ladder and the lift; at the pull the glow disappears at once, the ladder visibly drops and the lift just stops with no cue, so its change is shown only by its stopping ([#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419), checklist item "Keep a cue on in-view linked mechanisms briefly after the pull"). **Not verified, tracked by [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418):** the author's play-through must answer whether the player noticed that the lift stopped; if not, the stopped lift needs a use that does not create a timing puzzle (open for the author).

First-learning time (the 60 s hypothesis) was not measured: that needs a person who has not seen the room (#135). Allocation (`AllocationBudgetTest.forest1LeverRoom`, `...RidingTheLift`, `...PullingTheLever`): 513.8 to 564.5 B/frame in 10 isolated runs (an earlier run of the rest scene measured 345.8; JIT state), ceiling 620 (highest measured 564.5 + about 10 %, D85's rule); the route room's riding scene measures the same here.

### Tests

`Forest1LeverTest` (headless, real shipped map): the census and the authored state, the opposite-states link (five pulls) and the lever's picture, the camera view (the lever, the whole lift range and the whole ladder range inside one view; the camera's horizontal target never moves), the lever's reach, no hop or jump from the floor or from the slab reaching the ladder or the exit ledge, the required route and its time, three identical attempts, the pull-twice recovery, the D26 sweeps, a wrong pull costing nothing, retry, the room chain, the transitions (traps to lever, lever to route: start, room and camera), the entrance and the exit rectangle. Changed existing tests (stated in D86): `Forest1RouteTest`, `Forest1GuardTest` and `Forest1TreeTest` enter one more room and name it in their room-chain assertions (no coordinate changed), `RoomTest`, `RoomCeilingTest`, `RoomCardsTest` and `AllocationBudgetTest` count and index the new room. No threshold or tolerance was relaxed.

## forest-1 route room (#187, D67)

Built by [#187](https://github.com/jlogicgames/edgard_in_kimeria/issues/187) (part of [#103](https://github.com/jlogicgames/edgard_in_kimeria/issues/103)) from the author's placement decision of 2026-11-15: the room is **appended** to `forest-1`, after the trap course, and the level `Checkpoint` moved to its end; the combination room ([#104](https://github.com/jlogicgames/edgard_in_kimeria/issues/104), "forest-1 guard room" below) was then appended after it: this room's checkpoint became a `RoomExit` (2048, 112, 48 x 32, the same x, so its times did not move). The author then decided that a **one-shot element** is needed, after which the reward is lost until Restart Level (2026-11-15); the room was revised in a second commit of the same PR. Rule and rationale: [D67](DECISIONS.md#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15). **Author check, not a novice playtest:** the numbers below are from a scripted hero with real keyboard input; the author played the room on desktop on 2026-11-17 and confirmed that everything is clearly visible (see D67).

Coordinates are the map's: **world Y grows downward** (floor top y = 320, `y` is an object's top edge, a smaller y is higher on screen, `y = 320 - height` for something standing on the floor). `forest-1.tmx` is now 132 x 23 tiles (2112 x 368 px), a `Rooms` layer was added, `nextobjectid` is 60. SHA-256 before `e5160f69b69e254e71497609835a8047a993732be202f836f3b6c626e22642c3`, after `4070e78bd247525efa8e6c6f68cbded20a71d3e024539ca24a59427f54607519` (of the old `forest-1.tmx`, gone since D286).

```
local x/16  0123456789012345678901234567890123456789012345678901   (room 2 only; x = 1280 + 16 * column)
y112        #..........................R....................C..#
y128        #.........................ppp..............EEEEEEEE#
y168        #......................FF..................EEEEEEEE#
y208        #...............Asssss.....................EEEEEEEE#
y296        #...................................BBBB...EEEEEEEE#
y304        #...@.....l..............................L.EEEEEEEE#
y320        ====================================================
```

`@` start, `l` lever, `A` the raised ladder (it hangs y 96-208), `s` the slab, `F` the one-shot step (a falling platform, y 168), `p` the refill pad (top y 128), `R` the refill, `B` the bat's beat, `L` the lift (bottom shown; it runs y 176-304), `E` the exit ledge (top y 160, solid below), `C` the room exit on it, `#` the end walls (the strip is approximate and shows only the rows where something sits; the table is authoritative).

*History: the table, the sketch and the measurements of this section are the build of #187 and #418 for the 11x22 hero at 100 px/s. Since D166 the route is 10.72 s and the entrance is at x 1288 (1344 before the review of 2026-11-29: the snail's 227 px line crossed it): see "forest-1 re-tuned for the 14x28 hero" above and the room card.*

| What | Object | x (px) | y (px) | Size | Properties | Role |
| --- | --- | ---: | ---: | --- | --- | --- |
| Room 2 (room 1 before #375), `forest-1-traps` | `Room`, `RoomStart` (32, 272), `RoomExit` | 0 | 0 | 1280 x 368; exit 1216, 272, 32 x 48 | none | the trap course; the exit replaces its checkpoint. Since #500 batch 3 (D110) it is x 640-1280 (start 656) and the escalators are `forest-1-escalators`, x 0-640; since #973 it is x 640-1760 (1120 px, exit x 1728) |
| Room 3 (room 2 before #375), `forest-1-route` | `Room` (id 46), `RoomStart` (id 47) | 1280 | 0 | 832 x 368; start 1344, 272 | none | third room since #375; safe entrance, floor under it, nothing in reach; ends at the `RoomExit` below |
| Lever | `Trigger` `Route` (id 48) | 1440 | 304 | 16 x 16 | none (legacy name link) | pulled with Up, only on the floor |
| Ladder | `Ladder` `Route` (id 49) | 1536 | 96 | 16 x 112 | `dropDistance` 112 | starts raised, foot 112 px above the floor; lowered y 208-320; optional route |
| Slab | collision (id 53) | 1552 | 208 | 80 x 16 | plain collision, floating | landing and waiting place; the floor passes under it, so the lever stays in walking reach |
| One-shot step | `FallingPlatform` (id 58) | 1648 | 168 | 32 x 16 | none (default look) | 40 px above the slab, 40 px below the pad; falls once, 1 s after it is stood on (1.5 s assisted) |
| Refill pad | collision (id 57) | 1696 | 128 | 48 x 16 | plain collision, floating | 80 px above the slab: out of reach without the step |
| Refill | `FireballRefill` (id 51) | 1712 | 112 | 16 x 16 | none | one charge (D27), on the pad |
| Lift | `Escalator` `Route` (id 50) | 1936 | 176 | 32 x 16 | `isVertical`, `offNeg` 0, `offPos` 4 | starts running at its top (y 176), descending, 50 px/s between y 176 and y 304; mandatory route |
| Bat | `Bat` (id 59) | 1856 | 296 | 16 x 16 | `isVertical` false, `offNeg` 0, `offPos` 3 | patrols x 1856-1904 at the hero's height; sword, stomp, hop or fireball; never chases |
| Exit ledge | collision (id 54) | 1968 | 144 | 128 x 176 | plain collision, not a `Wall` | not jumpable or climbable from the floor; 32 px above the lift's top |
| Room exit | `RoomExit` (id 75) | 2048 | 112 | 48 x 32 | none | on the ledge top, 80 px from its edge; leads to room 3. The level `Checkpoint` stood here until #104 (same x: same times) |
| Floor, walls | collisions 52, 55, 56 | 1280 | 320 | 832 x 48; walls 16 x 320 at x 1280 and 2096 | | closed room; the invisible ceiling (D38) is added by the loader |

Tiles: the floor, the two end columns and the exit ledge copy the forest-0 ledge art (ids 22-24, 42-44, 62-64, wall columns 79/99/139); the slab and the pad use the platform block ids 26-28 that forest-1 already uses at x 160 and 304; the step is the existing falling platform. No new art, no hints, one monster (the bat), no hazard.

### How it plays

The whole room is readable from the entrance side: the lever, the raised ladder, the slab with the step and, above it, the pad with the refill, the lift in motion and the exit ledge. **Required route (no lever, zero charges):** walk right, beat the bat with the sword (or hop over it, or shoot it from afar if you have a charge), climb the three steps of [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), jump from the third (top y 208) over the pit onto the lift (never from the floor, which ends before it), ride up, hop onto the exit ledge (16 px higher than the lift's top), walk to the room exit. **Optional route:** pull the lever (the ladder comes down in about 0.7 s and the lift stops where it is), climb to the slab, hop onto the step (it lights up and will fall), hop on to the pad, take the refill, drop to the floor, walk back to the lever, pull it again (ladder up, lift running), then ride. **The one-shot:** the step falls about 1 s after it is stood on and never returns. A hero who steps on it and back, or who hesitates, has spent it and cannot reach the pad any more: the refill is lost until Restart Level (before the room is secured, until a death retry). The lift route is unaffected. **The bat:** it patrols the floor stretch before the lift (x 1856-1904) and never chases; its beat is clear of the lever, the ladder, the step and the landing of a drop off the pad (swept over 54 bat phases; the first beat, from x 1760, caught a hero who held Right off the pad), so the one-shot decision is never made under attack. A fireball from afar kills it; the refill then returns the charge, which is why the refill matters here even at a full stock (spend one on the bat first; since [D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27) a hero on his first way through holds two at most).

### Recovery and D26 (swept by `Forest1RouteTest`)

- The lever is a reversible toggle; the step is the one one-shot in the room, and nothing mandatory depends on it.
- The lever is in reach only on the floor, 96 px from the ladder foot and about 430 px from the lift; never from the slab, the step, the pad, the ladder, the lift or the exit ledge (swept over every x and three heights in both ladder states). So no support is taken from under the hero.
- The floor ends before the lift in a pit (room x 960-1040, since 2026-12-26): with the lift stopped, nothing leads back up to the lever from below the third step. From the floor and the slab every state the player can produce (any number of lever pulls at any rhythm; the step intact or spent; the refill taken or lost) still reaches the checkpoint by flipping the lever back if the lift is stopped. A hero who walks off the third step with the lift stopped high misses it, and one who lands on it stopped low and steps back off falls too: both are a death and a room replay (`aHeroWhoStepsOffWithTheLiftStoppedDiesInThePit`). No state needs Restart Level to go on.
- With the step spent, nothing reaches the pad: every takeoff from the slab (every 4 px, standing and jumping) falls short, and the floor is 192 px below it.
- From the floor a stopped lift never opens the exit ledge without the lever (`withTheLiftStoppedAtAnyHeightTheFloorDoesNotLeadToTheExitLedgeWithoutTheLever`). From the third step it can: a lift stopped with its top at y 201 or higher on screen (in the room's present map; its travel is y 160-288, the exit ledge's top y 128) can be boarded from the step and leads to the exit. That has been so since the steps of #973.
- The pad is 128 px from the lift and from the exit ledge, so neither reaches it.
- State boundary: death and room retry before securing restore the authored state (step intact, ladder raised, lift running from its top, lever down, refill back, the unsecured charge rolled back, hero at x 1344). If the room is secured (its forward exit into the guard room, #104, or a healer return) the snapshot keeps the step spent and the ladder as left, the refill stays out of reach and the exit works (`aSecuredSpentStepStaysSpentOnARevisitAndTheExitStillWorks`). Restart Level rebuilds the level from the map: the step is intact and the refill is back (`theRefillLostStateStillReachesTheCheckpointAndRestartLevelBringsTheRefillBack`). Room 1 is secured when the hero leaves it, so a death in room 2 does not replay the trap course.

### The refill, the bat and a full stock

When a run started with three charges and room 1 needed none, the refill alone would have been wasted. Since [D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27) a new game starts with one, and the refill always has a free place on the way forward: the hero holds at most two here, the new game's and that of `forest-1-mob`. The bat (author's request, 2026-11-15) gives the room its own use for a charge: shoot the bat, then the refill returns it. The fireball buys safety, not time. The #104 room that follows (a RedMob, [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15)) offers a fireball as another optional choice: built, a held charge shoots the guard from afar, and that room has a refill of its own, in its cave since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), that returns the charge.

### Measured (scripted hero, real input, zero charges; author check, not a novice playtest)

| Route | Result | Budget |
| --- | ---: | --- |
| Required (walk, bat by sword, ride, hop, walk), three identical attempts after retries | **11.02 s** | about 20 s (D19) |
| One fireball on the bat instead of the sword | 11.02 s (the lift's schedule decides both) | optional |
| Optional detour (lever, ladder, step, pad, refill, drop, back, lever) | 8.03 s | separate measurement |
| Whole room with the refill | **18.32 s** (asserted against the same 20 s) | about 20 s |

First-learning time (the 60 s hypothesis) was not measured: that needs a person who has not seen the room (#129-#131). Allocation: about 1,026 B/frame in the route room (bat alive; ceiling 1,130, `AllocationBudgetTest.forest1RouteRoom`; the riding scene measured 930 B here and 993.8 for the reviewer: whole-scene JIT-dependent numbers); the rider path is guarded separately by `ridingARunningEscalatorCostsNoMoreThanStandingStill` (riding minus standing 0.0 B/frame, ceiling 8; 24.0 with the old code); the trap course is unchanged. The riding path used to allocate a `Vector2` per frame (`Escalator.currentMoveDirection()`); `Escalator.riderVelocityX()` replaced that use in `Player`.

### Tests

`Forest1RouteTest` (headless, real shipped map, 34 tests): census and positions, the one-lever opposite-states link and the lever's picture, lever reach, the pad closed without the lever (floor sweep, lift sweep), no stopped lift opening the exit ledge from the floor, the death in the pit with the lift stopped, the required route with zero charges and its time, three identical attempts, the optional detour with the step and its charge, the bat (patrol, clearances to the lever and the one-shot decision, sword, hop and fireball answers, the refill's worth at stock 2 and 3, retry and secured kill), the one-shot step (falls once, stays gone, pad closed), the refill-lost state reaching the exit, Restart Level, retry, a secured revisit, the lever sweeps and the step-state sweep, ledge drops, entrance. Changed existing tests (stated in D67): `Forest1TrapsTest` ends at the room exit, `RoomTest` (the unmarked-map test became an in-memory strip plus a two-room check), `RoomCeilingTest` (both rooms and a 160 px ledge head start), `AllocationBudgetTest` (new ceiling and a riding scene). No threshold was relaxed.


## forest-1 guard room (#104, D68)

As built; since D167 the roof block is 48 px thick (64 as built) and the tunnel 48 px high ([the table](#passages-raised-to-48-px-704-d167-2026-11-29)).
Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-11) no refill lies on the slab: the game's first decoy portal stands on a ledge over it, and the refill is in its cave
("forest-1 guard cave" below; [rooms/forest-1-guard.md](rooms/forest-1-guard.md)).

Built by [#104](https://github.com/jlogicgames/edgard_in_kimeria/issues/104) (part of [#103](https://github.com/jlogicgames/edgard_in_kimeria/issues/103)) on top of the route room (#187, PR #334): the third room of `forest-1`, appended after `forest-1-route` by the author's decision of 2026-11-15; the level `Checkpoint` moved to its end, and since #349 (D80) it stands on the tree room's crown and this room ends at a `RoomExit` at the same x (the times below are unchanged). Rule, finding and rationale: [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15). **Author check, not a novice playtest:** the numbers below are from a scripted hero with real keyboard input; the author played the room on desktop on 2026-11-17 and accepted it as it is (see D68). The room was revised twice after review (see "Finding"); the final layout follows the author's request to add a second threat next to the RedMob.

Coordinates are the map's: **world Y grows downward** (floor top y = 320, `y` is an object's top edge, a smaller y is higher on screen). `forest-1.tmx` is now 180 x 23 tiles (2880 x 368 px), `nextobjectid` 79. SHA-256 before (PR #334) `4070e78bd247525efa8e6c6f68cbded20a71d3e024539ca24a59427f54607519`, after `cefc011bd9448e234dbcb6db40151016d3d3aff03bdde435255859f728ee6c46` (of the old `forest-1.tmx`, gone since D286).

```
local x/16  012345678901234567890123456789012345678901234567   (room 3 only; x = 2112 + 16 * column)
y96-208     ...........A....................................   the raised ladder hangs y 96-208
y192        .................................R..............   the refill on the slab (x 2640)
y208        ............sssssssssssssssssssssssss...........   the slab, x 2304-2704; above the tunnel it is the roof
y224-288    ............################....................   the roof block, x 2304-2560
y288-320    ................P.G.............................   the tunnel (32 px high as built, 48 since D167): puffball P (x 2375), guard G (body 2400-2420)
y272-320    ...........................................X....   the room exit on the floor (x 2800; the checkpoint until #349)
y304        ....@..l........................................   entrance 2208, lever 2256
y320        ================================================   floor; end walls at x 2112 and 2864
```

| What | Object | x (px) | y (px) | Size | Properties | Role |
| --- | --- | ---: | ---: | --- | --- | --- |
| Room 2 exit | `RoomExit` (id 75), room `forest-1-route` | 2048 | 112 | 48 x 32 | none | the route room's checkpoint became this exit (D67 times unchanged) |
| Room 3, `forest-1-guard` | `Room` (id 60), `RoomStart` (id 61) | 2112 | 0 | 1248 x 368 since #973 (768 before); start 2208, 272 (2176 before #500, D110) | none | third room; safe entrance, floor under it, nothing in reach; the start point is the top-left of the hero's 48 x 48 square |
| Lever | `Trigger` `Bridge` (id 63) | 2240 | 304 | 16 x 16 | none (legacy name link) | pulled with Up, only on the floor; reach x 2230.5-2265.5 (x 2256 before D126, which keeps the hand-operated lever 32 px from the ladder at x 2288; x 2224 before #500, D110) |
| Ladder | `Ladder` `Bridge` (id 64) | 2288 | 96 | 16 x 112 | `dropDistance` 112 | starts raised, foot 112 px above the floor; lowered y 208-320; leads to the roof |
| Slab (roof) | collision (id 73) | 2304 | 208 | 400 x 16 | plain collision, one piece | the roof route: up from the ladder, 112 px above the floor, over the tunnel, ends at x 2704 |
| Roof block | collision (id 78) | 2304 | 224 | 256 x 64 (256 x 48 since D167) | plain collision | closes the tunnel from above: as built the ceiling is y 288 and the opening 32 px high, since D167 the opening is 48 px (x 2304-2560): no hop over the guard, no stomp |
| Puffball | `Puffball` (id 77) | 2375 | 304 | 16 x 16 | `period` 4, `cloud` 1, `phase` 2.52 (2.2 before #500, D110) | the second threat: swell 0.4 s then a 1 s cloud every 4 s (calm 2.6 s); cloud x 2373-2393, y 298-318, over every place from which the sword reaches the guard |
| Guard | `RedMob` (id 69) | 2394 | 288 | 48 x 32 | `offNeg` 0, `offPos` 0 | in the tunnel on the floor; never moves; faces left; strikes only within 6 px of its body (x 2400-2420); the sword reaches it from a gap of up to 22 px (D166; 17 before) |
| Refill | `FireballRefill` (id 76) | 2640 | 192 | 16 x 16 | none | one charge (D27) on the roof's far part; not a coin |
| Beetle | `Beetle` (id 146, #327) | 2632 | 304 | 24 x 16 | `offNeg` 2, `offPos` 2 | the beetle's first room (D100): its centre crawls x 2612-2676 on the floor past the tunnel, in view from the entrance; its blast covers x 2572-2716 at most, so it never reaches the tunnel (a shelter), the roof's drop (its trigger ends at x 2696) or the exit |
| Pit bat | `Bat` (id 5611, #973) | 3232 | 222 | 16 x 16 | `isVertical` true, `offNeg` 5.125, `offPos` 3 | over the landing of the leap from the second shelf, above the far floor (a body needs a floor under the route; the moon at screen x 468 to 484, y 97 forbids x 3112 and 3200 and every y under it, D76): bobs between y 140 and 270 (one trip every 5.2 s) in the column x 3235-3245; the hero comes down through it 1.2 s after leaving the shelf, so he leaves while the bat will be above his body then (it rises, or sinks while still high: a 3.0 s window) or is hit or lands on it; known (D173: its constant bobbing is its warning), the room's fourth beat; `Forest1GuardTest` |
| Room 3 exit | `RoomExit` (id 82), room `forest-1-guard` | 3280 | 272 | 16 x 48 | none | on the floor, 80 px past the second pit (since #973 it stands 480 px right of the x 2800 where the level `Checkpoint` (id 7) stood until #349 moved it to the tree room) |
| Floor, walls | collisions 72, 70, 71 | 2112 | 320 | 768 x 48; walls 16 x 320 at x 2112 and 2864 | | closed room; the invisible ceiling (D38) is added by the loader (`RoomCeilingTest` covers this room) |

Tiles: the floor and the two end columns copy room 2's (ids 22-24, 42-44, 62-64, wall columns 79/99/105/119/139); the slab uses the platform block ids 26-28 that `forest-1` already uses (25 tiles, columns 144-168); the roof block uses the ledge ids 42/43/44 of room 2's exit ledge (rows 14-17, columns 144-159). No new art, no hint, one monster, one trap, no falling platform. Rooms 1 and 2 are unchanged except for the route room's exit.

**Beetle (#327, 2026-11-18).** The beetle (id 146, row above) was added past the tunnel by the author's approval of its card
([rooms/forest-1-guard.md](rooms/forest-1-guard.md)); the guard, the puffball and the roof are unchanged. Measured in
`Forest1GuardTest`: the three pinned routes keep their times (melee 6.83 s, shot 6.15 s, roof 7.67 s before #500 batch 3, which moved the start, the lever and the puffball's clock together and shortened them to 6.50, 5.82 and 7.40 s), because a hero
running on triggers it and is clear of the blast when it bursts behind him; a hero in the tunnel's mouth is heard (its
notice beat) but never reached; from the mouth to the exit, a fireball kill takes 3.65 s and a lure (step out until it
commits, step back into the tunnel, let it burst) 4.53 s; the roof run drops past it without triggering it (7.40 s); a death
in its burst after the mastered melee comes 5.82 s after the entrance (6.08 s before #500 batch 3). All four are pinned to 0.1 s. The author played the
room on 2026-11-18 and approved the beetle's look and sounds.

### How it plays

The floor route (the support-free route: no lever, ladder or other support) runs through a low tunnel; the roof route is the second way through, and both reach the checkpoint with zero charges. In it a spore puffball and, right after it, a RedMob that never moves. The cap swells for 0.4 s before each 1 s cloud (since D172 the floor routes jump the beetle past the tunnel); the cloud covers the whole width from which the sword reaches the guard (7-17 px from it, the whip reaches 6 px), so the swing must start in the calm and be finished before the cloud arrives (the hero is frozen while it plays). **Timed melee:** arrive in the calm, step in, swing once, walk on: 6.83 s once the cycle is known (6.50 s since #500 batch 3; 6.83 s before; it restarts at the same phase after every retry). **Fireball:** shoot from outside (the guard never moves and the cloud does not stop a fireball), then cross the cloud's width in the calm: 5.82 s, one charge (6.15 s before #500 batch 3). **Roof:** pull the lever (the ladder comes down in about 0.7 s), climb, walk the roof (nothing threatens it), take the refill, drop off the end: 7.40 s, +1 charge (7.67 s before #500 batch 3). The roof route needs the lever and never touches the tunnel. At a **full stock** (three) the refill pays nothing (D27).

### Finding and revisions (answers #104's "does the combination add a new decision?", and the author's request)

1. **First layout (guard on the floor under the slab, hole in the slab):** no new decision. One swing at any gap of 0-64 px killed the guard (33 of 33); a hop passed it from 22 of 42 takeoff gaps (stomp 17, whipped 3).
2. **Second layout (guard on the slab at the ladder's top, refill beyond):** a 0.1 s reflex (a swing within 5 frames of stepping off kills, 6 of 15 delays; a shot 4 of 15, or from feet y 216-208) and a refill that paid nothing at a full stock.
3. **Third layout (this one; the author's request to add a second threat beside the RedMob):** the cloud makes melee a timed risk with a telegraph. Measured over the 60 start phases (4 frames apart) of a hero 30 px before the cloud:

| Choice | Succeeds | Time from the entrance | Charges |
| --- | ---: | ---: | --- |
| Melee, impatient, at artificial start phases (hero teleported 30 px before the cloud) | 30 of 60 (50 %); the cloud kills the rest | 5.33 s when it works (`Forest1GuardTest`, measured from the teleport, 30 px before the cloud) | 0 |
| **Straight run from the room's entry (a player's first walk-in)** | **dies, every time, at frame 82**; works only after a pause of 9 frames (0.15 s) or more | 6.8 s once it works | 0 |
| Melee, patient (waits for 1.0 s of calm) | 60 of 60 | 6.36 s on average (`Forest1GuardTest`, measured from the same teleport; includes the wait) | 0 |
| Melee, mastered (knows the phase) | always | **6.50 s** | 0 |
| Fireball, then a patient crossing | 30 of 30 phases | **5.82 s** | -1 |
| Roof (lever, ladder, roof, refill) | 10 of 10 phases | **7.40 s** | **+1** |

**A real player does not arrive at an arbitrary phase.** The 50 % comes from a sweep with the hero teleported to 30 px before the cloud at 60 artificial start phases; a player enters at the room's start, where the cloud is always at the same point of its cycle (2.52 s into its cycle since #500, D110: the clock starts 0.32 s further on and the walk is 0.32 s shorter, so the hero meets it at the same point), and the retry replays the identical phase. Measured with the hero holding Right from the entry and swinging from 16 px (no teleport): **a straight run with no pause dies, every time, at frame 82 (1.37 s; frame 101 before #500 batch 3)** (the hero reaches the cloud's edge as the swell ends); a pause before setting off of 0, 3 or 6 frames (up to 0.1 s) dies the same way, and **a pause of 9 frames (0.15 s) or more succeeds** (sweep of 0-90 frames in steps of 3: 3 deaths, then 28 successes). So the first walk-in is a deterministic first death and the retry teaches the stop-and-wait; whether the swell and the cloud read as that cue is the author's play-through to judge.

**Does the sword still dominate?** Not as an instant answer. For an unaware hero the roof (7.40 s, safe, +1 charge) costs 1.04 s more than the patient melee from the same 30 px point (7.40 s against 6.36 s; the sweeps start at a teleport, the roof from the entrance, so the old "roof is faster than a patient melee" comparison is dropped), and the shot buys 0.68 s over the mastered melee for one charge. For a hero who knows the cycle and is at a **full stock** the mastered melee is still the best (0.90 s faster than the roof, free), so the decision there is only 0.90 s of insurance. The risk is a learning risk, not an execution risk. Whether that is a meaningful decision is the author's play-through to judge.

### Recovery and D26 (swept by `Forest1GuardTest`)

- The floor route needs no support, no lever and no charge; the lever is a reversible toggle and is in reach only on the floor (swept over every x and two heights in both ladder states), so the ladder is never taken from under a hero.
- **216 runs, 0 failures, no Restart Level:** lever pulled 0, 1 or 2 times, guard alive or dead, refill taken or not, the cloud at four points of its cycle (0, 1.2, 2.3, 3.5 s), hero at the entrance, the ladder's foot, the tunnel's mouth, the ladder's top, the roof, by the refill, or (guard dead) beyond the guard; zero charges.
- Clearances (asserted, measured over a standing, a jumping and a climbing hero): the lever's reach (x 2246.5-2281.5, y 282.5-320 since #500; 2214.5-2249.5 before) is **91.5 px** from the danger (guard, whip and cloud, x 2373-2420, y 292-320); a climber (x 2290.5-2303.7) is **69.3 px** away (71.5 px before #500); the cloud lies wholly under the roof; a hero 40 px short of the guard stands for 10 s untouched.
- State boundary: death (the cloud) and room retry on a first visit restore the authored room (guard alive in its place, the puffball's cycle back at its authored phase 2.52 s, ladder raised, lever down, refill back, the unsecured charge rolled back, hero at x 2208; the same route takes the same time twice). A secured room (a forward exit, a healer return; `keepPickups()` and `RoomMemory.secure` in the test) keeps a dead guard dead, a taken refill gone and the ladder as left, and the floor still finishes. Restart Level rebuilds the room from the map.

### Measured (scripted hero, real input; author check, not a novice playtest)

Mastered melee 6.50 s, fireball 5.82 s, roof 7.40 s (since #500 batch 3; 6.83, 6.15 and 7.67 s before): all well inside the 20 s budget (D19), each pinned by the tests within 0.1 s. First-learning time (the 60 s hypothesis) was not measured: that needs a person who has not seen the room (#129-#131). Allocation: 1,162.1 to 1,162.2 B/frame with the guard asleep, 849.7 to 1,017.8 with its attack running (ceiling 1,280, `AllocationBudgetTest.forest1GuardRoom`).

### Tests

`Forest1GuardTest` (headless, real shipped map): census and coordinates, the entrance, the post, the tunnel (no hop, no stomp), the cloud over the sword's places and its phase lengths, the start-phase sweeps of melee and shot, the straight run from the entry, the roof unreachable without the lever, the mastered melee, the mistimed melee and retry, the roof route at ten phases, a full stock, the outcome table, the clearances, the empty-stock routes, the D26 sweep, the secured and death states, Restart Level, the room chain, the lever's reach. Changed existing tests (stated in [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15)): `RoomTest` (three rooms, the route room's exit, the checkpoint in room 3), `RoomCeilingTest` (three forest-1 rooms), `Forest1RouteTest` (ends at the room exit; the checkpoint-x and ledge assertions became an exit-rectangle test and one threshold was reworded, with the reasons in D68), `AllocationBudgetTest` (two new scenes). No threshold was relaxed.

### Agent check in the running web build (Chrome, 2026-11-15)

This was a Claude agent's check, not the author's play-through and not a novice playtest (#129-#131). It used the release web build (`buildWeb`, served locally) of this branch in desktop Chrome, with ordinary keyboard input (A/D, J jump, K sword, L fireball) and no invulnerability. To skip the room-1 trap course, the *served copy* of `forest-1.tmx` had room 1's `RoomStart` moved next to its exit. The shipped map was not changed.

**Seen and working:**
- Rooms 2 and 3 render with their existing tiles: the raised ladder, the slab, the striped one-shot step, the refill pad, the lift, the exit ledge, the tunnel block, the roof and its refill.
- In room 2, the sword swings and a fireball shoots the bat down (stock 3 to 2). The lift carries the hero.
- In room 3, a fireball from the entrance kills the guard. The hero crosses the puffball after its cloud and walks through the tunnel to the checkpoint, and the game then loads `forest-2` (the build of that check; since #349 this point is the room exit to the tree room).
- The console showed no new errors.

**Not done in that check:**
- the jump from the lift onto the exit ledge (the agent's input latency, about 0.5-1 s, could not hit the top of the lift, so it entered room 3 another way);
- the lever, ladder, one-shot step and room-2 refill;
- timed melee under the cloud;
- the roof route.

The macOS desktop build was built and launched, but not played: screen-control access to it was declined. The author played both rooms on desktop on 2026-11-17 (see D67 and D68).

## forest-1 guard cave (#960, D260)

The side room of `forest-1-guard`, the first cave of the game: card, figures and object places in
[rooms/forest-1-guard-cave.md](rooms/forest-1-guard-cave.md). Authored at the map's end (x 8640-9280; the old `forest-1.tmx` was 580 tiles wide), 640 px (D261).
In the guard room, a one-way `Platform` ledge x 2596-2660 at y 128 (64 px over the roof, top y 192; `StaticPlatform` draws it)
carries the `DecoyPortal`, x 2612-2644, y 80-128: the roof stays free to walk both ways and a jump up on to the ledge goes in.
`DecoyStart` x 2671, y 144, is on the roof past the ledge, so that a hero who comes back or continues walks on to the exit.
The ledge changed the guard room's foreground (`tools/parallax_game.py`): a `near-sprig` hangs where the vine curtain did, and no tall
rising stem fits in its middle any more, which D153 allows.

It is the first cave with a pit and a running platform. The platform starts 64 px from the near edge moving to it (`startNeg`), and the
three bats and three swarms on his way fly a round of half the platform's, so every ride is alike. It holds five bats, five swarms and two falling stones (D300). `tools/cave_rooms.py` reads the platform's travel for the hanging rock.
A falling stone cannot hang over the pit or over the platform's travel (D45).

## forest-1 tree room (#349, D80)

Built by [#349](https://github.com/jlogicgames/edgard_in_kimeria/issues/349) (playtest F13): the fourth and last room of `forest-1`, appended after `forest-1-guard` by the author's decision of 2026-11-16, with the level `Checkpoint` moved to the sound tree's crown. Rule and numbers: [D80](DECISIONS.md#d80-tree-branches-one-way-perches-and-rotten-branches-349-playtest-f13-2026-11-16); card: [rooms/forest-1-tree.md](rooms/forest-1-tree.md); the rotten branch's trap card: [TRAPS.md](TRAPS.md#falling-platform-rotten-log-and-rotten-branch-fallingplatform). **Author check, not a novice playtest:** the numbers are from a scripted hero with real keyboard input; the room has not been seen in the running game ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

Coordinates are the map's: **world Y grows downward** (floor top y = 320, `y` is an object's top edge, a smaller y is higher on screen). `forest-1.tmx` is now 220 x 23 tiles (3520 x 368 px), `nextobjectid` 98. SHA-256 before `cefc011bd9448e234dbcb6db40151016d3d3aff03bdde435255859f728ee6c46`, after `e4b4196d28eb1444345702d744ea24243404e4c08773bc6e1ff281395c64ee4e`.

```
local x/16  0123456789012345678901234567890123456789   (room 4 only; x = 2880 + 16 * column)
y0-32       ...........................C............   the checkpoint on the crown (x 3240)
y32         ..................|.......<s|...........   crown: sound branch, left of trunk T2 (x 3232)
y80         ..................|r........|s..........   rotten (x 3184) | sound right (x 3280)
y128        ..................|r......<s|...........   rotten          | sound left (x 3232)
y176        ..................|r........|s..........
y224        ..................|r......<s|...........
y272        ..@...............|r........|s..........   entrance 2912; trunk T1 x 3168, trunk T2 x 3264
y320        ========================================   floor; end walls at x 2880 and 3504
```

| What | Object | x (px) | y (px) | Size | Properties | Role |
| --- | --- | ---: | ---: | --- | --- | --- |
| Room 4, `forest-1-tree` | `Room` (id 83), `RoomStart` (id 84) | 3360 (2880 before #973) | 0 | 640 x 368; start 3392, 272 | none | last room; safe entrance on the floor, both trees in view from it |
| Rotten branches | `FallingPlatform` (ids 85-89) | 3184 | 272, 224, 176, 128, 80 | 32 x 16 each | `skin` branch | the fast line, right of trunk T1; each gives way 1.0 s after it is landed on and falls 200 px |
| Sound branches | `Platform` collisions (ids 90-94) | 3280 / 3232 | 272, 224, 176, 128, 80 | 32 x 16 each | `skin` branch; `mirror` on the left ones (x 3232) | the sure line: right of trunk T2 first (the far side), then left, in turn |
| Crown | `Platform` collision (id 97) | 3232 | 32 | 32 x 16 | `skin` branch, `mirror` | where both lines meet: 48 px above the rotten column's top (16 px to its right) and the zig-zag's top (16 px to its left) |
| Checkpoint | `Checkpoint` (id 7, moved) | 3240 | 0 | 16 x 32 | none | on the crown; ends the level |
| Trunks | `Decor` (ids 95, 96) | 3168, 3264 | 32 | 16 x 288 | `kind` trunk | scenery behind the branches (decor tier, no collision) |
| Floor, walls | collisions 79, 80, 81 | 2880 | 320 | 640 x 48; walls 16 x 320 at x 2880 and 3504 | | closed room; the invisible ceiling is added by the loader (`RoomCeilingTest`) |
| Coin | `Collectable` Coin (id 145) | 3040 | 304 | 16 x 16 | none | the first coin on the level's main way, a sighting only: forest-1 has no healer (a player who enters the hive room's cave meets that cave's coin first, D305) |
| Beetle (removed) | `Beetle` (id 147, #327) | 3264 | 304 | 24 x 16 | `offNeg` 0, `offPos` 6 | left the room under #500 (D105): the room is forest-1's one `reward` room |
| Deadline | `Deadline` (id 26) | -1728 | 384 | 5376 x 16 | | widened to cover the new room |

Tiles: the floor copies room 3's (ids 23/43/63) and the two end columns are the wall columns (79/99/139 with the floor's edge tiles). No hint and nothing lethal: the beetle added by #327 left under #500, which made the room forest-1's one `reward` room (D105, D107). One coin (id 145, x 3040, y 304) on the floor, 128 px from the entrance and off the climb: the first coin on the level's main way ([D96](DECISIONS.md#d96-the-first-coin-is-met-in-the-tree-room-and-the-bat-ingredient-in-the-wall-room-417-2026-11-17), #417).

### How it plays

From the entrance both trees are in view. The near tree's branches are grey and cracked; the far tree's are brown and leafy. **Fast line:** walk to the near tree, jump up through its lowest branch and keep jumping straight up; each branch splits as it is landed on and drops away a second later, behind the climber; from the top, one more jump up and right lands on the crown: 4.95 s. **Sure line:** walk on to the far tree, climb its zig-zag (the first branch is on the far side), then the crown: 6.23 s. **A stop on a rotten branch** rides the hero down with it to the floor, alive (D69 stands him on the floor line); he then takes the sure line: 7.72 s (lowest branch) to 11.05 s (top branch) in total. The lowest rotten branch is the first one met, alone, and its fall is 48 px.

### Recovery and D26 (swept by `Forest1TreeTest`)

A fallen branch stays fallen until death or a healer revisit; the branches never kill, so within a visit it stays fallen (the beetle of #327 that could kill a hero beside the sound tree left the room under #500; nothing in it kills). The sure line uses no rotten branch and reaches the crown with any of the 32 subsets of the column gone. Walking off a sinking rotten branch to either side, at seven moments of its warning and fall, always ends alive on the floor or a sound branch, never inside a solid. The load refuses a rotten branch that is the only way up or that hangs above a one-way platform (`FallingPlatform.branchProblem`, `tools/check_tiled_links.py`).

### Tests

`Forest1TreeTest` (headless, real shipped map): census and coordinates, the room chain and retry, the placement under D69, the fast and sure lines and their order, the five stop-and-ride routes, the D26 sweep, the sideways exits, the telegraph and the one-way trigger, the load checks, and that the room holds no monster and nothing lethal (#500). Allocation: two scenes in `AllocationBudgetTest` (D80). Changed existing tests are listed in D80.

## forest-2 trap placement plan (#261, D59)

**Status: approved by the author and implemented** ([D59](DECISIONS.md#d59-forest-2-traps-in-the-approach-to-the-boss-a-thorn-vine-an-exploding-root-and-a-falling-stone)). The issue [#261](https://github.com/jlogicgames/edgard_in_kimeria/issues/261) stays open for the author's check in the running game. Issue:
[#261](https://github.com/jlogicgames/edgard_in_kimeria/issues/261) (its checklist carries "update this section"). Coordinates are the map's:
**world Y grows downward**, the floor top is y = 320, an object's `y` is its top edge (a trap standing on the floor has `y = 320 - height`), a larger y is lower on screen. `SpawnPoints` carries a -16 px layer offset: the values below are visible positions, so the Tiled `y` of a `SpawnPoints` object is the value here **plus 16** (the Bomb is Tiled y 320, visible y 304, footprint 304-320).
Map hash: before the change `forest-2.tmx` SHA-256 `85fa8a48b89767c1b42f34b9f001304359794444460944269b636189785da915`; after `cead205d17bc511d5622e69ca34477c8f657cf6240fb20685041cf5a560acb92` (`git hash-object` `f6c44a6f58cd`); the file is gone (D286), so these hashes cannot be recomputed.
Preview (schematic drawn from the map, not a game screenshot): [forest-2-trap-placement.png](references/forest-2-trap-placement.png).

### What the level offered before the change

Three rooms, left to right: `forest-entry` (x 0-1280), `forest-canopy` (x 1280-1952), `forest-boss` (x 2112-2560, entrance 2192,304; the 160 px between canopy and boss is void, the healer scene runs there). Mastered required routes: entry **16.27 s**, canopy **5.00 s** (budget about 20 s, D3).

**`forest-entry` has no free floor.** Between the hazards that already stand there, the only gaps are 64 px (x 688-752, between the Bomb's blast and the YellowMob's reach), 16 px (896-912) and 48 px (1008-1056). A thorn tuft or explosive needs a 128-176 px jump envelope; a falling trap or vine needs a clear column; a puffball needs a crossing. The room already teaches stomp, ladder and lever, quicksand (removed from the Forest by #486), the Bomb, wall jump and sword, and its route is 16.27 s, so a death late in it replays 16 s. **Plan: the entry room is not touched.**

**Later (#376, 2026-11-17):** the 64 px gap at x 688-752 is now the seam between `forest-entry` (x 0-736) and `forest-walls` (x 736-1280); the second YellowMob's left patrol end moved from x 752 to x 816. Neither room has gained free floor for a trap.

**Later (D63, #295 phase 2): the 128 px canopy slot below holds the `FalseHoneyFungus` at x 1672** (cloud x 1672-1696, zone x 1608-1760), and the harmless `HoneyFungus` stands in `forest-0-lever` (x 150) and `forest-0-wall` (x 1804); see D63 "As built". Since [#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182) harmless ones also stand in most open forest rooms ([TRAPS.md](TRAPS.md#honey-fungus-and-false-honey-fungus-honeyfungus-falsehoneyfungus), "Placed"). The mastered floor routes through the canopy take off at hero x 1600 to clear the cloud.

**`forest-canopy` has one slot of about 128 px** (x 1616-1744, under the optional ledge at 1648) between the RedMob (reach 1392-1536), the optional falling platform (column 1568-1600), the vertical Bat (x 1752-1784) and the 48 px exit clearance (from 1824). That fits one puffball and nothing else (a tuft needs 176 px). It is the fallback (option A below).

### As built (option B): the canopy is 448 px longer, three traps in the new stretch

Insert **448 px (28 tiles)** of floor at the cut x = 1808 (64 px after the Bat's reach, 64 px before today's exit). Everything at x >= 1808 moves right by 448 (the old exit 1872 becomes 2320, the end wall 1936 becomes 2384, the whole boss room 2112-2560 becomes 2560-3008, the `Deadline` grows by 448, the map becomes 188 tiles wide). `forest-canopy` becomes x 1280-2400 (1120 px). The boss room is **only translated**: no geometry, object, tile or rule in it changes. Precedent: D48 lengthened forest-0 rooms the same way.

```
x      1760  1808                1908        2072        2232       2320
        Bat    |<---- new 448 px ---->|          |           |          |
floor  =========================================================================
                 T1 vine (1908)      T2 root (2064)   T3 stone (2224)   Exit
```

| # | Trap | Object, position (visible px) | Size | Properties | What it owns | Why there, what it tests |
| --- | --- | --- | --- | --- | --- | --- |
| T1 | Swinging thorn vine (rhythm, D46, first placement in any level) | `ThornVine` x **1896** (anchor at the centre, x 1908), y 256 (top edge = anchor; floor 64 below) | 24 x 40 | `period` 4.5, `amplitude` 50, `phase` 0 (2.77 since #500, history below) | swept area x 1864-1952, danger only while within about 32 deg of vertical | Timing by watching, not reaction; (history, as planned: first thing after the Bat, 124 px from the Bat's reach; Bat 65 left the room under #500 and the vine is met among known beats) |
| T2 | Exploding root (touch, D47, first placement) | `ExplosiveRoot` x 2064, y 296 | 16 x 24 | none | jump envelope x 2000-2144 (floor, 96 px clear above), blast square x 2040-2104 | The choice trap: jump over it (no ammunition), walk through the lit root (with the assist only since D172: fatal with the default 0.4 s fuse, about 52 px of walking), or pay a fireball / thrown stone from afar |
| T3 | Falling stone (position, D45) | `FallingStone` x 2224, world y 48 (its lip's top under the dirt block, #360; D194, #792: it started at the room top before; now a 240 px drop onto the 304 px floor of D144, 0.73 s flight), `skin` forest | 16 x 16 | `zoneX` 2208, `zoneY` 288, `zoneWidth` 32, `zoneHeight` 32 | lethal column x 2224-2240, shadow on the floor | Last: a trap that watches where you stand; the shadow is the telegraph; the answer is to keep walking |

Gaps (px; history, Bat 65 left the room under #500): Bat reach end 1784 -> vine swept 1864: **80**; vine swept end 1952 -> root envelope 2000: **48**; root envelope end 2144 -> stone zone 2208: **64**; stone zone end 2240 -> `RoomExit` 2320: **80** (rule: 48 px from entrance, exit, checkpoint; there is no checkpoint in this room). No trap shares an envelope or a telegraph with an enemy or the Bomb: the Bomb is in another room, 1100+ px back. The three traps use three different telegraph kinds (motion, smoke, ground shadow) one after another.

### How each telegraph reads without a hint (D7)

forest-2 has no hint zones besides the full-room controls zone, and the plan adds none (the traps were taught in forest-0/1). **T1:** the vine moves; its rhythm is the warning, the player watches two swings and goes when it is lifted to the side. **T2:** the root is lit only by touch or a hit from afar; its wind-up (cracks, smoke, glow, 0.4 s, 0.8 s with the assist) leaves time to walk on only with the assist; by default walking on is a death and stepping away works only within 0.05 s (D172); a jump passes (D47). **T3:** the shadow grows for 0.4 s (0.8 s assisted) before the 0.73 s fall; a walker is out of the column long before.

### Measured costs (scripted hero, real keyboard input, zero ammunition; an author check, not a novice playtest)

| Room | Mastered route | Retry cost | Notes |
| --- | --- | --- | --- |
| `forest-entry` | 16.27 s, unchanged (all coins 20.00 s) | 16 s, unchanged | |
| `forest-canopy` | **9.48 s** (was 5.00 s), identical jumping the root or walking through it, identical with the longer-warnings assist; collection route 9.48 s (was 5.00 s) | a death at the stone replays about 9 s | under the 20 s budget; 0 s waiting at the vine with `phase` 0 |
| collection returns through the canopy | 9.62 s first return, 9.48 s later returns (was 5.13 / 5.00 s) | | still inside the 30 s collection limit |
| `forest-boss` | unchanged (only moved +448 px) | unchanged | a death in the boss fight resets the boss room only, so the new traps are never replayed in the fight |

**History (as built by #261, vine `phase` 0):** the mastered route reaches the vine at 4.87 s after room entry and passes it; a hero held at the entrance first still passed when 0 to 0.8 s later, a blind walker 0.9 to 1.3 s later was killed (0.1 s steps). **Since #500 (D105, D109): `phase` 2.77 s**: held 0 to 35 frames (0.6 s) passes, 36 frames and more is killed, the cheapest death 5.93 s. With a blind walker (no jump, no wait) started at every 0.1 s offset, 30 of 45 pass and 15 are killed, so a safe window exists in every period and a careful hero waits at the edge and watches the swing.

### Required route and D26

Walk the canopy as before; pass the vine in a lifted-vine window; **jump the root** (walking through it works only with the assist since D172); walk on under the stone's shadow; exit. **No ammunition** on the required route. The explosive bypass is the floor jump the loader validates (open floor 64 px each side, 96 px clear, blast inside the room and 80 px clear of the exit). Measured for the root (every pixel, with and without the assist): a running jump whose takeoff has the body's right edge **5 to 57 px before the root** leaves it unlit; an earlier takeoff lands on it and a later one touches it, and neither kills a hero who keeps moving; walking through the lit root is survived (the blast goes off behind the hero) with and without the assist. The fireball refill (id 121, x 1696 on the optional climb) comes before the stretch, so a hero who took the optional climb may pay a fireball for the root; the required route depends on none. The root stays spent if the hero leaves alive and returns (room-state retention); the vine and the stone rebuild on every entry and retry. Nothing can soft-lock: the root is non-solid scenery once spent, the stone is harmless once landed, the vine never blocks (`ForestCanopyTest` also walks through a spent root).

### Collection returns, boss route and post-boss validation

The healer's collection returns re-enter the canopy and pass the new stretch (times above); since #856 they also pass `forest-fork` (then the room before the boss) and its side room `forest-fork-den`, where the Mushroom lay until D262 moved it to `forest-roots` (`RoomReplayTest`, [rooms/forest-fork-den.md](rooms/forest-fork-den.md)). The boss rules and `POST_BOSS_VALIDATION.md` are unaffected: the boss room is translated by +448 and nothing inside it changes; the victory walk and the guide scene run in the boss room; the F4/F6 debug paths and the "no checkpoint or F5 on a boss map" rule are independent of x. `BOSS.md` carried the moved coordinates then (entrance 2640,304; Boss object 2912,304, in the long map's x).

### Deviations from the plan as approved

1. The vine's object is at **x 1896** (its anchor, the centre, is at 1908): the plan's swept-area numbers (x 1864-1952, 80 px after the Bat's reach, 48 px before the root's envelope) assume the anchor at 1908; the object x 1908 would have put the swept area at 1876-1964 and the gap to the root at 36 px.
2. `tools/check_tiled_links.py` ignored an object group's `offsetx` / `offsety`, which the game's loader applies (forest-2's `SpawnPoints` has `offsety` -16), so it judged the root and the stone 16 px too low. The tool now folds the offset into the objects (`apply_layer_offsets`, tested in `tools/test_check_tiled_links.py`); no other map has a group offset, so no other result changes.
3. The preview picture is a schematic of the pre-change map plus the planned objects, not a game screenshot; the table above is authoritative.

### Tests and records changed

`ForestCanopyTest` (headless, the shipped map; the boss room's place is `ForestBossTest`'s since #977): census and positions, every gap to enemies, exit and entrance at least 48 px and none shared, the boss room translated by exactly 448, the zero-ammunition route (jumping and walking through the root, three identical attempts after retries, under 20 s, with the assist), the vine kills a standing hero and a blind walker at the wrong time and the mastered route has slack, the root's jump window, walk-through and hit from afar with the full 0.8 s warning, the stone's warning (49 / 73 updates) and its column. Changed existing tests, coordinates and counts only, no tolerance relaxed: `BossCombatTest` (2112 -> 2560, 2192,304 -> 2640,304), `RhythmTrapsTest` (allowance: `ThornVine` in forest-2), `ExplosiveTrapsTest` (census: one root in forest-2), `FallingTrapsTest` (forest-2 has one stone, no branch). `RoomReplayTest` needed no change (its canopy takeoff list works unchanged; times above).

### Option not taken

Option A (no geometry change, one puffball in the 128 px slot at x 1616-1744) was rejected: it adds almost nothing to the hardest level.

### Author's answers recorded

Lengthen the canopy by 448 px; three traps; both new families (vine and root); no enemy on the new stretch; no Bomb companion; no hints; no extra stone pickup. Open for the running game (tracked by #261): the look of the vine, root and stone in this map, the earth blocks that hold the vine and the stone, and how the 9.5 s retry loop feels.

### The lever lesson drives a lift (D127, #549, 2026-11-22)

`forest-0-lever` no longer lights a torch: the lever (id 41, x 376) starts and stops a lift (`Escalator` id 40, x 432, y 256, 32 x 16, vertical, `offNeg` 3, at rest until pulled), a one-way step (id 142, x 400, y 304) and a two-piece ledge (ids 143, 144, x 472-536, y 160) let the curious ride it. The lift's deck bottom is y 272 at rest, so no lift state touches the floor route: the exit stays ungated (D26, D34 amended). The recipe above still holds with `Escalator` as the mechanism: a platform lever is a plain `Trigger` with `target`; the tutorial recipe's "`Actionable` `Torch` or `Wall`" is the list of `Actionable` types only. Hints: `HINT_LEVER_TORCH` ("Use the lever to start the lift or stop it") and `HINT_LEVER_EXIT` keep their key names. Hand-operated objects stay 32 px from ladder zones in every room (D126, `check_ladder_clearance`); `forest-1-guard`'s lever moved from x 2256 to x 2240 for it.

<a id="lore-pages-d194"></a>

## Lore pages (D199)

A lore page ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777)) is an optional pickup. The reward is seen from the floor and only the cost is hidden (D71).

Two pages lie on the way (page 1 in `forest-1-deadfall`, page 2 in `forest-fissure`) and are placed by the rule below. The other six lie in side rooms ([D283](DECISIONS.md#d283-forest-4-gets-six-caves-and-each-page-lies-in-one-place-960-2026-12-13-details-d205-d209-d261-d277-d278-amends-d230-and-d243), [D306](DECISIONS.md#d306-the-wolf-dens-a-pit-you-fall-into-a-burrow-of-hell-two-new-pages-995-2026-12-18-amends-d205-d209-d296-d199-d200-d215-d188-d261)), among the room's threats: the rule's lines on the route and on nothing lethal near do not hold for all of them. A cave's page lies where that cave's approved draft put it or where the build moved it, as its card records ([FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md)). A den's page follows the approved plan ([WOLF_DENS.md](WOLF_DENS.md), "Where the pages lie"): on a ledge the escape passes, in view from the portal's side, never one a hero must stop under a stone to take, not on the landing ledge. Either is kept when carried out through the portal (D205).

- **Seen or found.** The page may be in view from the floor (a reward seen, only the cost hidden, D71) or out of view and found by looking: the author's choice of 2026-12-04 is that seeing it from below is not required. Either way the chain to it is fair, and when the page is out of view the first step of the chain is still plainly visible.
- **A short chain of known moves.** One to three jumps or one tree climb, using only what the forest has already taught (jump, ladder, one-way branch, branch climb); no new skill and no jump that only a mastered hero makes. Every passage of the chain is 48 px or more (D167).
- **Never required and never in the way.** The page is off the required route, over no pit the route needs, and under no moving or falling object. It is not a beat (D105: a pickup never counts), so `Beats`, `Beat time` and the replay times of the room do not change.
- **Nothing lethal near it.** No lethal object (a hazard, a monster's reach, its projectile) within 96 px of the pickup box, and the chain's own jumps meet none; a fall from the chain or the ledge lands on the safe floor, never in a pit (a miss costs seconds, never a death).
- **One per room, at most.** About one page per room that has the room for it; a room with no fair ledge gets none and is never reworked for a page.
- **Rollback.** D26 holds: a page picked up before a checkpoint or a level change is lost with the room if the hero dies, and a retry puts it back where it was.
- **Card and registry.** A room with a page names it in the card's `Optional` row (the page's x and y, the chain, and "lore page n of 8"); the Tiled type `Collectable` named `Page` gets one registry row (element `lore-page`, Beat kind `pickup`) in the same change that places the first one. A change to a room that gets a page runs `check_tiled_links.py`, `validateParallax` (the page lies clear of foreground pieces, rule B) and `RoomCardsTest`.

## A wolf den (D306, #995)

A den is a side room entered by a fall, not a portal ([WOLF_DENS.md](WOLF_DENS.md) is the plan, [TRAPS.md](TRAPS.md#wolf-den-pit-denpit) the pit). Recipe, from `forest-teeth-den` and `forest-midges-den`:

1. The card of the den (`Side of` the host room) and of the host room (`Introduces den-pit`, or `Repeats` it), before any map.
2. In the host room: a pit exactly 48 px wide on the required floor route that runs down to the room's lower edge, a `DenPit` rectangle over it and a `DenReturn` point on the floor behind it, both named for the den, with no lethal object within 96 px of that spot; no `DecoyPortal`. Both are `Rooms`-layer markers read by `RoomLayout`, not `Spawner.TYPES` entries.
3. The den's map is a cave (D209) whose `SideRoom` carries `burrow=true` (the look of "Den burrows" in `ART_DIRECTION.md`) and `returnAfterDeaths=10`: its `RoomStart` stands on a solid ledge at least 64 px wide with a 48 px open shaft straight up to the room's top edge, 96 px or more deep; it has a `ReturnPortal`, an exit portal, the page and no coin. A den gets no line in a level list.
4. The rock is typed in `ROOMS` of `tools/cave_rooms.py` and takes the `BURROW` look, with a wall of its own in `DEN_WALLS` (`den-<id>.grid`, D312); `tools/floor_decor.py` lays the bones on its lowest floor, never on the landing ledge.
5. No landing is a pocket: from every stretch under or beside the shaft a chain of jumps reaches the exit's stretch, and the ledge reaches the left wall with the return portal on it (a playtest, 2026-12-18, found a pocket in `forest-teeth-den`); `den_landing_problems` in `tools/check_tiled_links.py` and `DenLandingReachTest` check it.
6. The hell: the crowd is measured as `ForestTeethDenCrowdTest` and `ForestMidgesDenCrowdTest` measure theirs (an aim of about 12 % for the learned escape, D277's band of 9 to 15 %); `DenDropTest` holds the fall.

## forest-fork and forest-fork-den (#856, D205)

The second decoy room (author's slot, 2026-12-05): `forest-fork` (x 10176-11968 of the old level map, 1792 px, about three screens; the last ordinary room of the Forest until [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) put four rooms after it; the exit of `forest-brow` is now the healer's door) and the side room
`forest-fork-den` (x 11968-12608 of the old map, one screen; two screens, 1280 px, since D305) reached through its decoy portal. Cards: [ROOM_CARDS.md](ROOM_CARDS.md). The numbers of this section are those of the one-screen den (640 px) before [D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278); for the grown den (the second screen, the one coin 95 at x 1048, the escape share of 10.27 to 10.98 % and its times) read [rooms/forest-fork-den.md](rooms/forest-fork-den.md) and D305. From here they are room x.

- **Long room.** Floor top y 304; `RoomStart` (8, 256); a low bat on x 180-220 (horizontal, y 272), two thorn roots at x 288 and 576, a leg-hold at 430, the snail at 716, a pit at 800-848, a lance root at 928 (phase 2.6 s) under a magpie at 980, the spider at 1080, a pit at 1136-1184, the falling stone at 1216 (a seven-tile dirt block, the lip at y 112), a RedMob at 1312 (x 1280-1344), the flying beetle at 1430 (patrol 1382-1430), the decoy on a one-way ledge
  at x 1600-1664 (top y 240) with `DecoyStart` (1576, 256), the real exit at x 1760-1776. The required route (`ForestForkRoute`, `ForkRoomTest`: ordinary controls, no ammunition, never the decoy) takes **16.53 s** (15.28 s before the pits and the magpie of [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954)); it survives every entrance delay from 0 to 420 frames; the worst retry, a death at the
  flying beetle, costs 14.22 s. `RoomReplayTest.forestForkRequiredRouteFitsTwentySeconds` pins it with the ripple pauses inside the 20 s budget (D19).
- **Side room (the one-screen den before D305; the current figures are on the card and in D305: the coin is id 95 over the second screen's second platform, the escape 10.27 to 10.98 % and 10.50 s).** Floor top y 304 and five one-way platforms: P0 x 144-208 (top y 240, the 64 px step off the floor), three 112 px over the floor, one per spider, U1 x 240-336, U2 x 384-480, U3 x 528-592 (top y 192), and the Mushroom's ledge P4 x 432-496 (top y 128) over U2;
  the Mushroom (map object 95, moved from the canopy with its id) hovers over P4. The crowd is the author's: 3 beetles, 3 flying beetles at the lowest allowed height, 3 spiders, 2 bats, 3 thorn roots, 2 stones to throw (placements on the card). The den is a cave ([D209](DECISIONS.md#d209-every-side-room-is-a-cave-873-2026-12-07-amends-d108-d153-d162-d163-d177-d205)): a solid ceiling 48 px thick (80 px of air over P4) and, since D300, ten falling stones, 12 bats and 12 mosquito swarms; no tree, foreground or wind. The escape is the floor, one learned route of 4.58 s
  (`ForkDenRoute.ESCAPE`); the trip that takes the Mushroom and leaves is 4.83 s (`ForkDenRoute.DETOUR`). The sweep of an imprecise hero (start 0 to 59 frames late, every action start shifted by up to 12 frames, 6,000 runs, seed 77; `ForkDenEscapeTest`) escapes **9.75 %** of the runs with the learned route
  (about 1 in 10 since the den's solid ceiling, #873; 6.75 % before it), takes the Mushroom and leaves in 24.43 % with the detour route, and a route searched against the sweep itself escapes 99.93 % (50.88 % with the Mushroom; both measured with a fault of the test route's shifts that was repaired on 2026-12-18, [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103): 95.0 and 47.7 % on the one screen, 77.15 and 55.62 % on the grown den, whose card has its figures): the share belongs to the first, fastest route, and the den is beaten reliably by a hero who has learned its timing. Shifts of 3 and 6 frames leave
  the learned route 29.55 % and 13.52 %. A death in the den rolls the Mushroom back and replays the room; the portal back secures it (`ForkDenEscapeTest`, `RoomTest`). Allocation: the crowd's own cost is 1.6 to 4.5 B/frame (5 isolated runs, the den with its whole crowd minus the same den without it, the hero never hit, `AllocationBudgetTest.forestForkDenWithItsWholeCrowdAlive`, ceiling 8).
- **Why the contrast gate shapes the layout.** The moon is fixed on the screen (factor 0), so a falling stone whose lip hangs at the height of the moon (y 48 to 96) is seen against it at some camera and fails the active-object outline limit (D76); the lip hangs at y 112. The flying beetle passes the same limit only over x 1376-1480 and from x 1640 on, so it patrols 1382-1430 and the decoy stands to its right.
  The long room's foreground, trees and decor follow [ART_DIRECTION.md](ART_DIRECTION.md) ("Trees and crowns"; the den's are on "Cave side rooms"): the middle of the room carries no crown (an accepted gap, `validateContrast`), and the foreground pieces were placed by `tools/parallax_game.py`. Since the denser room (#890) the longest stretch without a tall rising stem grew from 2137 to 2394 px of foreground-layer x: the old spot of the reeds collides with the new objects and no piece fits (`validateParallax` passes and says so, the D153 exception).
