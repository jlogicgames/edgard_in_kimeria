# forest-1-hive-cave

| Field | Value |
| --- | --- |
| Level | forest-1, side room of `forest-1-hive` (640 px, one screen, x 0-640; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The swarm's lane, a hard cave with one coin ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): a floor run between swarms, bats and a thorn tuft where the question is where to stand and when to go, a swarm under a stair of two ledges whose top holds the coin, a beetle and two bats before the exit. The second cave of the game, harder than the guard cave and after it (the author, 2026-12-18: the first cave stays the simple one). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | mosquito-swarm, bat-enemy, falling-stone, proximity-thorn, beetle, snail, coin |
| Mastered route | the escape, measured, not a time budget (D173): **53.8 to 57.7 % of 1000 imprecise tries get out** on each of four seeds, mean 55.6 % (the aim for this cave is about 55 %, a working setting: the author accepted the cave without playing it; `Forest1HiveCaveTest` holds the mean within 3 points of it, D277). The learned route is 7.62 s from the entrance (the same from all 60 start frames of the first second and with the longer warnings): run up to the first lane (x 106) and wait until the swarm over it (x 130) and the bat behind it (x 168) are high, run on and jump the thorn tuft (take-off x 204, the tuft at x 232) while the stone behind it (x 280) falls behind him, stand at x 370 until the swarm under the ledges (x 420) is high and run under it, stand at x 468 until both bats near the exit (x 540, 588) are low, and hop the beetle (x 500) from its left edge with the key held: the hop clears its blast and the bats. The imprecise hero is the dens' one: started up to 1 s late, and each of the six timed actions (the waits at the first lane, the swarm and the bats, the tuft's take-off and the beetle's) moved by up to 12 frames (26 px). What costs the tries is the first stretch, the two lanes and the tuft (31 % of all tries), then the hop over the beetle between the bats (13 %). A hero who only walks forward is caught at the first lane |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the swarms, the bats, the snail, the beetle and the stones are rebuilt. A try is at most about 8 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | one coin ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008); a `Collectable`, room x 424, map y 160, top y 160, 16 x 16) on the upper ledge (x 416-480 @176) over the swarm's lane: the errand climbs the lower ledge (x 320-384 @240) from the floor at x 296, hops from its right end to the upper ledge, takes the coin at once, walks off its left edge to the floor and goes on by the learned way: 10.27 s from the entrance, from all start offsets of the first second, and a death after it keeps the coin (`Forest1HiveCaveTest`). The snail on the upper ledge (x 456, facing left) sees the hero only after he has stepped up to its ledge, and the errand is off the ledge before its wind-up ends; it is never on the learned route. The cave's `Collectable` is kept once he is out, like the dens' coins |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the stair of two ledges over the swarm's lane, the coin on its top |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own |
| Background | its own wall ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06), D312): amber-brown; honeycomb clusters in three sizes on the wall |
| Side of | forest-1-hive |
| Status | built 2026-12-18 ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft the author approved that day ([FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md)); measured with scripted heroes, not played by a person; the author accepted the cave as built without playing it (2026-12-18, [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008)). Where the build departs from the draft: one thorn tuft, not several (the first lane and the tuft share the first 200 px); the swarm over the coin ledge's lane is the third on the way (x 420), and the learned route never meets the snail. A swarm's lane may not cross a ledge (the map gate), so the swarm hangs beside the lower ledge and under the upper one. 5 bats, 5 swarms and 2 stones, the author's numbers for a filled cave (D300): 3 bats and 3 swarms threaten, the rest fly out of his reach; one of the threatening swarms (x 134, y 194) flies at head height over the first lane and is met only by a jump, the others on the floor. Which flyers threaten is measured on the learned way and on the coin errand and pinned by object id; the rest never come where any part of him can be: not from any floor, ledge or platform of the cave, running jumps off their ends included, nor thrown by one stomp on a threatening bat (`CaveFlyersTest`; a second stomp in the same flight is not followed). In `forest-1-hive` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16-80 @232, x 16-112 @160 and x 16-144 @88, 72 px apart), nothing is on them; three hops up from the start floor take him in, no running jump from it does (`Forest1HiveCaveTest`). Not played by a person. **Flyers placed again 2026-12-22** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), D300): the harmless flyers (ids 7014 and 7015) moved so that no part of the hero, thrown by a stomp on a threatening bat, can touch one (`CaveFlyersTest`); counts, which flyers threaten and the learned way did not change. |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D230, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-640, top y 304 | no gaps |
| one-way ledge (lower) | x 320-384 @240 | the first rise of the coin errand |
| one-way ledge (upper) | x 416-480 @176 | the second rise; the coin lies on it |
| `Collectable` (coin) | x 424, y 160 | on the upper ledge |
| `Snail` | x 456, y 160, faces left | on the upper ledge; sees a hero who steps up to it |
| `MosquitoSwarm`, threatening | vertical: x 130, y 238 to 286; x 420, y 244 to 286 (under the upper ledge); horizontal: x 134 to 166, y 194 (head height, over the first lane) | |
| `Bat`, threatening | vertical: x 168, y 224 to 288; x 540 and x 588, y 220 to 274 | |
| `MosquitoSwarm`, only in the air | y 98, x 124 to 172; y 70, x 170 to 202 | |
| `Bat`, only in the air | y 100, x 40 to 104; y 104, x 210 to 258 | |
| `ThornTuft` | x 232, floor | |
| `FallingStone` | x 280, lip y 48, zone x 264-312 | falls behind a hero who stops |
| `Beetle` | x 500, floor | |
| `FallingStone` | x 566, lip y 48, zone x 550-598 | |
| `RoomExit` (portal) | x 608-624, y 256-304 | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
