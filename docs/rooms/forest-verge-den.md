# forest-verge-den

| Field | Value |
| --- | --- |
| Level | forest-2, side room of `forest-verge` (960 px, x 0-960; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The jaws, a hell den with a coin ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): five rows of leg-holds the hero must jump, between swarms, bats and two roots he must wait out, and stones he must draw or outrun ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103)). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | leg-hold, bat-enemy, mosquito-swarm, clocked-column, falling-stone, coin |
| Mastered route | the escape, measured, not a time budget (D173): **12.6 to 15.4 % of 2000 imprecise tries get out** on each of four seeds (the aim for this den is about 15 %, the same as before it was filled, when 12.2 to 13.8 % did; `ForestVergeDenTest` runs 1000 on each seed and holds 11 to 17 %). The learned route, 21.38 s from the entrance (1283 frames), the same from every start in the first second: stand at 72 until the bat over the first hold will be high, jump the hold from room x 92, wait for the first swarm to rise and the second bat to be high and jump the second from 241 onto the near ledge, wait for the second swarm, step into the first stone's zone and back and wait until it has fallen (D194), wait for the root to be calm and jump the third pair from 444, wait for the third swarm and the third bat and jump the fourth from 623, draw the second stone, wait for the last swarm, the last bat and the second root, and jump the last pair from 845. Bats and swarms share one round of 346 frames, so one look settles both. The imprecise hero is the dens' one: started up to 1 s late, and every timed action (five take-offs and eight waits that end on something he sees) moved by up to 12 frames (26 px). The take-off windows are 36, 36, 60, 54 and 27 px (the holds come in pairs 20 px apart, the last 12); a hero who jumps every hold on the run is caught. **The route is over D105's 20 s and the author allows it (2026-12-11): "a cave is allowed over 20 s"** ([DECISIONS.md](../DECISIONS.md#d230-three-forest-coins-in-four-lie-in-the-hell-dens-2026-12-11-amends-d219)); its time is waiting: the swarms' rise (25 px/s over 72 px) and the roots' calm (1.6 s of 2.8 s) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and everything is rebuilt. A try is up to 21.4 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | one coin ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), the eighth of the Forest, [D230](../DECISIONS.md#d230-three-forest-coins-in-four-lie-in-the-hell-dens-2026-12-11-amends-d219); a `Collectable`, room x 760, map y 240, top y 224, 16 x 16; the SpawnPoints layer is drawn 16 px up) on the far ledge (x 736-800 @240): the learned route hops up onto it from the floor at room x 740 while the second stone is being drawn, takes the coin and steps down. A death gives a coin back, carried out it counts (`ForestVergeDenTest`) |
| D26 | nothing one-shot closes the way out: the swarms and roots repeat for ever, both stones fall once and stay down, and the portal back is on the floor against the right wall |
| Hints | none |
| Landmark | the jaws, pair after pair of open leg-holds |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [verge den](../references/soft-caves/built-verge-den.png) |
| Side of | forest-verge |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Where the build departs from the draft: the first build had one hold at 150, 290, 500, 690 and 850 and let 54 % of imprecise tries out, so the holds come in pairs (centres 290, 500 and 690, 20 px apart; 885, 12 apart; the first, at 172, 12 apart too); the swarms are at 225, 425 and 840 (drafted 225, 425, 768: a swarm over the far ledge touches it), the roots at 455 and 800 (period 2.8 s, jet 1.2 s), the stones at 555 and 872 (drafted 555, 890; both "ahead", zones x 435-571 and 752-888), the ledges are 64 px wide, the near one at x 320-384 @240 is empty. The portal stands at the end of `forest-verge` (the author, 2026-12-11), after its last beat and before the exit (`RoomExit` 6464, x 1280): a new one-way ledge x 1200-1264 @240 (64 x 16) with the portal at x 1216-1248, y 192-240; the hero's way back stands at x 856 on the floor by the exit (x 908, inside the right wall, until [#1010](https://github.com/jlogicgames/edgard_in_kimeria/issues/1010)). No running jump from the room's start, or right from the way-back spot, reaches it (`ForestVergeTest`). Filled 2026-12-17 ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): 8 bats, 8 swarms and 6 stones, the author's numbers; 4 bats and 4 swarms threaten, the rest fly near the ceiling. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where his head can be, from any floor, ledge or platform of the cave, running jumps off their ends included (`CaveFlyersTest`). Not played by a person since |
| Decisions | D3, D26, D45, D71, D167, D173, D194, D205, D209, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-960, top y 304 | |
| ledges (`Platform`, 64 px) | x 320-384 @240 (empty), 736-800 @240 (the coin) | one-way |
| `LegHold` | x 172 and pairs at 290, 500, 690 (20 apart) and 885 (12 apart) | 32 x 16 objects, their open jaws 24 x 6 |
| `MosquitoSwarm`, threatening | vertical, y 200 to 272: x 214 (starts low), 414 (starts high), 585 (starts low), 829 (starts low) | |
| `Bat`, threatening | vertical, y 92 to 236: x 160 (starts at y 136), 290 (180), 680 (125), 888 (180), each over a jump | |
| `MosquitoSwarm`, only in the air | y 70, x 51 to 93; x 250, vertical, y 62 to 116; y 84, x 432 to 514; y 113, x 654 to 712 | |
| `Bat`, only in the air | y 120, x 148 to 262; y 104, x 404 to 536; x 800, vertical, y 60 to 118; y 66, x 566 to 742 | |
| `LanceRoot` | x 455 and x 800, `period` 2.8, `jet` 1.2 | |
| `FallingStone` | x 555 and x 872, `ahead`, map y 64 (the lip's top y 48), zones x 435-571 and x 752-888 | he draws them |
| `FallingStone` | x 128, zone x 112-160, and x 620, zone x 604-652, y 272-304; on the ledges x 360, zone x 344-392, and x 752, zone x 736-800, y 208-240 | each falls behind a hero who goes on |
| `Collectable` (coin) | x 760, map y 240 | the far ledge |
| `RoomExit` (portal) | x 928-944, y 256-304 | |
