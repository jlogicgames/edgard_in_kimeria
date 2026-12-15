# forest-burrow-cave

| Field | Value |
| --- | --- |
| Level | forest-2, side room of `forest-burrow` (960 px, x 0-960; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The snails' stair, a hard cave with a page ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): a stair of three ledges to climb by hops, a floor snail under it, one to meet on the way down and a page at the top of a second stair. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | snail, falling-stone, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **48.4 to 50.6 % of 2000 imprecise tries get out** on each of four seeds (the aim for this cave is about 50 %; `Forest2CavesTest` runs 1000 on each seed and holds 45 to 55 %). A try that lands a hop off its ledge is played on, as a player would be, and counted only if it gets out. The learned route, 9.57 s from the entrance (574 frames): hop to the first ledge (take-off at room x 70), to the second (181) and to the third (337), walk off the third ledge's end (x 472) and land on the floor behind the first snail (x 520, it faces left), hop over the second floor snail's gob (take-off at 596, on to the floor at 690, on the snail: a stomp), and clear the one-high rock step (x 784-816) from 774 on to the exit. The imprecise hero is the dens' one: started up to 1 s late, and each of the five take-offs moved by up to 12 frames (26 px). The windows are 93 px (the first hop), 57 and 54 px (the second and third, 92 px gaps) and over 90 px for the floor hops: a hero who lands a hop short falls to the floor in front of the first snail, and one who only walks on is shot by it. [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): the third snail was moved from the page ledge to the floor (x 690), so that the escape is decided beyond the first screen again |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the monsters and stones are rebuilt. A try is 8 s to 10 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | lore page 3 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) on the sixth ledge (a `Collectable`, `page` 3, room x 864, map y 176, top y 160, 16 x 16; the SpawnPoints layer is drawn 16 px up): the learned route goes on from the third ledge over the fourth (a sword blow for its snail), the fifth and the sixth, takes the page, and drops off the sixth ledge to the exit; 8.33 s (500 frames). A death in the cave loses the page, carried out it is the hero's (D26, D199; `Forest2CavesTest`). **Open: two caves hold page 3.** `forest-1-hive` (id 1772) still holds page 3 until the pages move; the hive's is removed then ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), to be ticked when the renumbering lands) |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall, and no answer needs ammunition |
| Hints | none |
| Landmark | the stair of ledges climbing to the third, the snail under it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own, not the guard cave's. Built frame: [burrow cave](../references/soft-caves/built-burrow-cave.png) |
| Side of | forest-burrow |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Where the build departs from the draft: the ledges are 64 px wide (a static platform is whole 32 px segments), the gaps 92 px on the stair (the first build's 100 px let 60 % out once misses were played on), the far ledges at x 544-608 @176, 704-768 @240 and 832-896 @176; the second snail stands at 578 on the fourth ledge, the third on the floor at 690 (drafted 880: a gob that crosses the exit is refused at load, so a rock step of one tile, 32 x 16 at x 784, ends its line); two stones remain, over the first hop (x 168) and over the fifth ledge (x 720): the stone drafted over the fourth ledge struck the hero on his landing. The portal stands at x 1000 on the existing one-way ledge (id 6421), which grew from 64 to 96 px (x 944-1040), so that no jump over the pit reaches it (`Forest2CavesTest`); the hero's way back stands at x 1070 |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-960, top y 304 | |
| ledges (`Platform`, 64 px) | x 112-176 @240, 260-324 @176, 408-472 @112, 544-608 @176, 704-768 @240, 832-896 @176 | one-way; 64 px apart in height |
| rock step | x 784-816, top y 288 | one tile high |
| `Snail` 1, 2, 3 | x 520 (floor), x 578 (fourth ledge), x 690 (floor) | |
| `FallingStone` | x 168 and x 720, map y 64 (the lip's top y 48), zones x 144-192 and x 704-752, y 208-240 | |
| `Collectable` (page 3) | x 864, map y 176 | the sixth ledge |
| `RoomExit` (portal) | x 928-944, y 256-304 | |
