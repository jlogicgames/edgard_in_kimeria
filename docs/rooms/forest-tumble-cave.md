# forest-tumble-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-tumble` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The gap, a simple cave with a page ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two gaps in the floor crossed on rotten logs that give way, an islet in each where the hero stops while a stone falls, and a bat over the logs. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | crumble-support, falling-stone, bat-enemy, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **68.35 to 69.4 % of 2000 imprecise tries get out** on each of four seeds (the aim is 70 %, met within D277's band of 2 points; `Forest3CavesTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that falls or is hit ends there; no hop is "missed and played on" here, a hop either lands on a log or the hero falls. The learned route is 19.1 s from the entrance (1148 frames, three waits for a bat in them): to the floor's end and wait for the first bat to be low (it is crossed 64 frames after the take-off), run the logs (take-offs at body-centre x 112, 190 and 256 for the first, second and the islet; steer to the near half of each log), stop on the islet's near end (x 298) while its stone falls (the stone is drawn first, the hero waits for it to be spent), then the three hops of the second half of the gap (340, 404 and 468), a walk over the floor, the second gap in the same way (692, 770 and 846), a stop on its islet while the second stone falls and the last bat is low, and three hops over its logs to the floor (950 or 956, 1012, 1084). The imprecise hero is the dens' one: started up to 1 s late, and each of the 17 timed actions (twelve take-offs, five waits) moved by up to 12 frames (26 px). A log is 32 px wide and gives way 0.5 s after it is landed on, so a late take-off walks him off its end: what costs the tries is the late hop, and the bat that is low there |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the logs, the bats and the stones are rebuilt. A try is up to about 21 s (a start up to 1 s late and the waits; a cave may run over 20 s, the author, 2026-12-11, D230). After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | lore page 4 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) on the high log of the second gap (a `Collectable`, `page` 4, room x 1024, map y 192, top y 176; the SpawnPoints layer is drawn 16 px up): from the islet's near end the hero hops up onto the log (take-off 950, landing 1026, 64 px up), takes the page and drops over the last log to the floor; 19.8 s (1190 frames). The first gap's high log (x 408) is empty. A death in the cave loses the page, carried out it is the hero's (D26, D199; `Forest3CavesTest`). **Open: two caves hold page 4** (`forest-2`'s page 4, id 1767, stays until the pages move; [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) tracks it) |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall, a fallen log never carries him, and no answer needs ammunition. A hero who falls dies in the kill strip under the room and begins again at the entrance |
| Hints | none |
| Landmark | the gap with the logs hanging over it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. A rotten log moves nothing the roof rule reads: the rule takes its resting top as the surface (`PlatformReachTest.test_a_rotten_log_binds_the_rock_at_its_resting_top`). Built frame: [tumble cave](../references/soft-caves/built-tumble-cave.png) |
| Side of | forest-tumble |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. As drafted: the floor, two islets, ten logs, three bats, two "ahead" stones, the page. The portal does not stand where `forest-tumble` has room for it on the ground: every stretch of its floor lies within 96 px of a rolling trunk's whole roll, a thorn root or the bat, and the way back must stand clear of them (`check_tiled_links.py`, `check_decoys`). It stands on the upper of two stacked one-way ledges over the entrance (x 16-80 @152 and x 32-160 @80, 72 px apart), the way back on the upper one at x 122: a hero who comes back stands above the entrance, out of every trunk's roll. No running jump from the entrance ledge and no jump over the first hollow enters it (`Forest3CavesTest`) |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-128, 512-704 and 1136-1280, top y 304 | between them two gaps with the kill strip under them |
| islets | x 288-352 and x 880-960, top y 272 | solid |
| rotten logs (`FallingPlatform`, `skin` log, 32 x 16) | x 168 @288, 232 @280, 392 @288, 456 @288 and 408 @208; 736 @288, 808 @280, 992 @288, 1064 @288 and 1016 @208 | the high ones (@208) are the optional stops |
| `Bat` (vertical) | x 216, 440 and 1048, map y 240, `offNeg` 2, `offPos` 2 | the three are in step; the third hangs 8 px right of the draft, clear of the high log (`tools/check_contrast.py` cannot vouch for a bat over a rotten log). **No slack:** its 16 px column (x 1048-1064) touches the high log (1016-1048) and the low log (1064-1096) exactly at their edges, and the gap between those logs is as wide as the bat; the gate passes only because its bounds are strict. Move the bat or either log by 1 px and `validateContrast` fails on the `FallingPlatform`: re-measure then |
| `FallingStone` ("ahead") | x 312 and x 912, lip top y 48, zones x 200-336 and 800-936, y 128-304 | the stone lands on the islet's far half; the near end is safe |
| `Collectable` (page 4) | x 1024, map y 192 | on the high log of the second gap |
| `RoomExit` (portal) | x 1248-1264, y 256-304 | |
| `DecoyPortal` (in `forest-tumble`) | x 40-72, y 32-80 | on the upper ledge; the ledges are `Platform`s at x 16 @152 (64 px) and x 32 @80 (128 px) |
