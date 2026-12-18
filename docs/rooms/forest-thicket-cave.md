# forest-thicket-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-thicket` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The briar run, a hard cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two pairs of brambles face each other across a stretch of floor with a swarm bobbing over it, a bat over each arm, a stone that falls ahead of him after each pair, and more bats and swarms between the pairs and beyond them ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103)); over or under? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bramble, mosquito-swarm, bat-enemy, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): **39.4 to 41.9 % of 1000 imprecise tries get out** on each of four seeds, mean 41.0 % (the aim is 40 %, unchanged; `ForestThicketCaveTest` holds the mean within 3 points of it). A try that is hit ends there. The learned route is 24.75 s from the entrance (1485 frames, with its waits; 1236 before [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103); a cave may run over 20 s, the author, 2026-12-11, D230), the same from all 60 start frames of the first second and with the longer warnings: wait for the swarm before the first root (x 108), wait at the root (x 150) until the arm has just withdrawn and the bat over it is high, hop its pillar and arm in one jump (take-off 152), stand in the gap (x 269) until the swarm is near its top and go under it, the same at the second arm (x 337), stand still while the stone that its far side wakes falls and the swarm behind it rises, pass the bat and the swarm before the ledge (x 543), then the third arm (714), the gap (845), the fourth arm (913), the second stone and swarm, and one by one the bat, the swarm and the bat before the portal (x 1138, 1176, 1214). The imprecise hero is the dens' one: started up to 1 s late, and each timed action moved by up to 12 frames (26 px): 17 timed actions, thirteen waits and four take-offs; with 21 frames 28.0 % get out. What costs the tries is what cost them before, the late go under one of the two old swarms (x 292, 35 %, and x 868, 24 % of all tries): each bobs between y 251 and 284 (box top), is clear of his head only above 258, and the go may be only 3 frames late. No new wait is narrower than 24 frames |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the arms, the bats, the swarms and the stones are rebuilt (an arm restarts at its authored phase). A try is up to about 26 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 608-704 @240 is empty, clear of every swarm and stone (the draft's x 840-920 lay under the second swarm, which does not fly through a ledge: the map gate forbids it). In `forest-thicket` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16-80 @232, x 16-112 @160 and x 16-144 @88), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the four pillars with a bramble at the foot of each, a bat over each arm, a swarm in each gap |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [thicket cave](../references/soft-caves/built-thicket-cave.png) |
| Side of | forest-thicket |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: a bramble must be rooted in a solid face over its band (`Bramble.placementProblem`), so each stands against a 16 x 32 px pillar the hero hops, and the roots moved to tile columns (x 192, 368, 768 and 944, arms of 48 px, the shortest the bramble allows, not 200, 400, 780 and 980 of 64 px: the pairs are spread so that every waiting place is 16 px clear of each arm and swarm); the swarms hang at x 292 and 868 and bob between y 251 and 284 (the draft's y 200-290 reached the floor, which the map gate forbids); the pairs' phases are 0 and 1.6 s, 0.8 and 2.4 s, so no two arms are out together. The portal stands on the top of three stacked one-way ledges over the entrance of `forest-thicket` (x 16-80 @232, x 16-112 @160 and x 16-144 @88, 72 px apart, clear of the room's wall), the way back on the top one at x 88 (`check_decoys`: 96 px clear of every lethal reach). Three hops up from the start floor take him in; no running jump from it does (`ForestThicketCaveTest`). **Filled 2026-12-17** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): 13 bats, 13 swarms and 8 stones, the author's numbers; 7 bats and 7 swarms threaten (the two old swarms among them, unmoved), 6 and 6 fly near the ceiling. The first leading stone moved from x 500 to 520. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where his head can be, from any floor, ledge or platform of the cave, running jumps off their ends included (`CaveFlyersTest`). Not played by a person since |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D230, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| pillars (solid, 16 x 32) | x 176, 416, 752 and 992, top y 272 | the roots' faces |
| `Bramble` | x 192 (root left), x 368 (root right), x 768 (root left), x 944 (root right); reach 48, `period` 3.25, `hold` 0.9, `phase` 0, 1.6, 0.8 and 2.4 | each rooted at a pillar's face |
| `MosquitoSwarm`, threatening | vertical: x 292 and 868, y 251 to 284 (between the arms of a pair); x 120, 484, 574, 1060 and 1184, y 245 to 285.6 | |
| `Bat`, threatening | vertical: x 196, 384, 776 and 960, y 120 to 201 (over the arms); x 548, 1150 and 1226, y 190 to 271 | |
| `Bat`, only in the air | y 74, x 50 to 114 and x 990 to 1102; y 72, x 218 to 302; y 76, x 482 to 534; y 66, x 810 to 878; vertical at x 1244, y 90 to 106 | |
| `MosquitoSwarm`, only in the air | y 54, x 142 to 182; y 60, x 344 to 388 and x 414 to 454; y 88, x 362 to 434; y 62, x 898 to 950; vertical at x 1172, y 68 to 96 | |
| `FallingStone` (ahead) | x 520 (zone x 408-544) and x 1100 (zone x 988-1124), y 128-304, lip y 48 | wakes when he comes within its zone |
| `FallingStone` | x 84, 246, 716, 818, 1032 and 1120, lip y 48; zone from 16 px before the column to 16 px past it, y 272-304 | each catches one who stops under it |
| one-way ledge | x 608-704 @ 240 | empty |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
