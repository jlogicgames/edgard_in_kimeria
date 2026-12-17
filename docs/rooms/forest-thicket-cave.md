# forest-thicket-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-thicket` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The briar run, a hard cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two pairs of brambles face each other across a stretch of floor with a swarm bobbing over it, and a stone that falls ahead of him after each pair; over or under? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bramble, mosquito-swarm, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): **39.45 to 41.45 % of 2000 imprecise tries get out** on each of four seeds, mean 40.3 % (the aim is 40 %, met within D277's band of 2 points; `ForestThicketCaveTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that is hit ends there. The learned route is about 21 s from the entrance (about 1250 frames, with its waits; a cave may run over 20 s, the author, 2026-12-11, D230): to the first root, wait there until the first arm has just withdrawn, hop its pillar and arm in one jump (take-off at body-centre x 140), stand in the gap (x 269) until the swarm is near its top and go under it, wait at the second arm (x 337) until it has withdrawn and hop its arm and root (337), stand still while the stone that its far side wakes falls, and the same again: the third arm (take-off 714), the gap (845), the second swarm, the fourth arm (913), the second stone, and out. Every place where he waits stands at least 16 px clear of an arm's tip and of a swarm's column on both sides, so that a hero who stops a few pixels off is still safe. The imprecise hero is the dens' one: started up to 1 s late, and each of the 12 timed actions (four waits for an arm, four take-offs, two waits for a swarm, two for a stone) moved by up to 12 frames (26 px). What costs the tries is the late go under a swarm: it bobs between y 251 and 284 (box top), is clear of his head only above 258, so it is high enough for about half a second of each bob, and the walk under its 22 px column takes 0.3 s |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the arms, the swarms and the stones are rebuilt (an arm restarts at its authored phase). A try is up to about 23 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 608-704 @240 is empty, clear of every swarm and stone (the draft's x 840-920 lay under the second swarm, which does not fly through a ledge: the map gate forbids it). In `forest-thicket` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16-80 @232, x 16-112 @160 and x 16-144 @88), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the four pillars with a bramble at the foot of each, a swarm in each gap |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [thicket cave](../references/soft-caves/built-thicket-cave.png) |
| Side of | forest-thicket |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: a bramble must be rooted in a solid face over its band (`Bramble.placementProblem`), so each stands against a 16 x 32 px pillar the hero hops, and the roots moved to tile columns (x 192, 368, 768 and 944, arms of 48 px, the shortest the bramble allows, not 200, 400, 780 and 980 of 64 px: the pairs are spread so that every waiting place is 16 px clear of each arm and swarm); the swarms hang at x 292 and 868 and bob between y 251 and 284 (the draft's y 200-290 reached the floor, which the map gate forbids); the pairs' phases are 0 and 1.6 s, 0.8 and 2.4 s, so no two arms are out together. The portal stands on the top of three stacked one-way ledges over the entrance of `forest-thicket` (x 16-80 @232, x 16-112 @160 and x 16-144 @88, 72 px apart, clear of the room's wall), the way back on the top one at x 88 (`check_decoys`: 96 px clear of every lethal reach). Three hops up from the start floor take him in; no running jump from it does (`ForestThicketCaveTest`) |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D230, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| pillars (solid, 16 x 32) | x 176, 416, 752 and 992, top y 272 | the roots' faces |
| `Bramble` | x 192 (root left), x 368 (root right), x 768 (root left), x 944 (root right); reach 48, `period` 3.25, `hold` 0.9, `phase` 0, 1.6, 0.8 and 2.4 | each rooted at a pillar's face |
| `MosquitoSwarm` (vertical) | x 292 and x 868, box top 251 to 284 | between the arms of a pair |
| `FallingStone` (ahead) | x 500 (zone x 388-524) and x 1100 (zone x 988-1124), lip y 48 | wakes when he comes within its zone |
| one-way ledge | x 608-704 @ 240 | empty |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
