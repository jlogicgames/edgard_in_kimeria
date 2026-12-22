# forest-noose-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-noose` (1280 px, x 0-1280; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | A hell den between two: the wolf below or the drip above? Two arches of rotten logs over a floor the wolf patrols and over pits, a thorn root between them, a dripping stalactite over each arch whose drop lands where he will be; one coin on the second arch's middle log. |
| Introduces | dripstone |
| Develops | - |
| Combines | - |
| Repeats | wolf, crumble-support, proximity-thorn, hedgehog, falling-stone, bat-enemy, mosquito-swarm |
| Mastered route | the escape, measured, not a time budget (D173): 9.5, 9.3, 8.9 and 9.3 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337, mean 9.25 % since the stalactites replaced the magpies (D313; 7.525 % with the magpies) (aim 8 %, within D277's band; `Forest4NooseDenTest` runs 1000 on each seed). The learned route is about 12.0 s (718 frames) from the entrance, and it takes the coin. |
| First learning | not measured (#135) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths in a row a violet return portal opens at the left (`ReturnPortal`). |
| Optional | one coin on the middle log of the second arch (id 11023, x 1041-1057, y 184-200), on the route. |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the two arches of logs under a glowing drop |
| Look | a cave (D209): hanging rock typed in `tools/cave_rooms.py` (`forest-noose-den`, face and far pieces shifted from the thicket's so the walls differ). No mound stands over the two pits (D297). |
| Background | its own wall ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06), D312): indigo; root cords with nooses hang from the roof |
| Side of | forest-noose |
| Status | built 2026-12-13, measured with scripted heroes, not played by a person yet. Changes from the draft: logs 40 px higher (top 200-240, D167), five on the first arch at pitch 139 and three on the second at pitch 139-143 over a pit (the draft's pitch of 64 let a hero pass at 60 to 70 %; the hop window is about 160 minus the pitch); a pit before the first arch and one under the second; wolf at 346 with range 346-602 (the load check wants low >= 340); one thorn root at 808 (not three); dripping stalactites at x 420 and 944 under the ceiling, in place of the two magpies on stone shelves (D311, D313, 2026-12-22); the places were chosen by scripted search so that the learned way, with and without the longer warnings, gets out and the share stays in the aim; the hedgehog at 1200. **Filled 2026-12-18** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): the cave now holds 14 bats, 14 swarms and 5 falling stones, the flyers the author's numbers, the stones a count set by the orchestrating session for a cave that had none; the author accepted the stone count unplayed, 2026-12-18 ([#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)); 7 bats and 7 swarms threaten, 7 and 7 fly where he never is. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where any part of him can be: not from any floor, ledge or platform of the cave, running jumps off their ends included, nor thrown by one stomp on a threatening bat (`CaveFlyersTest`; a second stomp in the same flight is not followed). Every new threat and every new stone stands clear of the recorded runs that got out before (the learned way, imprecise tries of four seeds, with and without the longer warnings), so the pinned share stays; they cost the hero who leaves those ways. With the flyers the swarms hang in the floor's pits and under the logs, bats hang low beside the logs; no bat flies over a crumbling log, so a body never lands on one (`check_contrast.py`). With the longer warnings 29.9 % of the imprecise tries get out since D313 (27.7 % with the magpies; 28.3, 28.4, 30.0 and 27.6 before the filling, mean 28.6); without them 7.525 %, unchanged at that time (9.25 % since D313); the harmless flyers keep out of the bounce of a stomp on a threatening bat (D300). One planned bat over the first arch (x 252) took 3 points more of the tries than the aim allows and was moved. Not played by a person since. **Flyers placed again 2026-12-22** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), D300): one harmless flyer (id 12657) moved so that no part of the hero, thrown by a stomp on a threatening bat, can touch one (`CaveFlyersTest`); counts, which flyers threaten and the learned way did not change. **Update (2026-12-22):** the author wants no magpie in a cave; a dripping stalactite takes the magpies' place ([#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166), [D311](../DECISIONS.md), [PLAYTEST_10.md](../PLAYTEST_10.md) F4). Built 2026-12-22 (D313); not yet seen or heard in the running game ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)). |
| Decisions | D3, D26, D45, D100, D122, D167, D173, D205, D209, D261, D277, D297, D300, D311, D313 |

**Flyers and stones (D300)**

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `Bat`, threatening (7) | vertical: x 132, y 148 to 196; x 348, y 232 to 264; x 400, y 268 to 284; x 856, y 152 to 200; x 1208, y 228 to 252; x 1248, y 228 to 256; x 1248, y 188 to 212 | clear of every way that got out before; they take the hero who leaves those ways. |
| `Bat`, only in the air (7) | vertical: x 464, y 70 to 78; x 480, y 68 to 78; x 494, y 66 to 72; x 510, y 66 to 70; x 528, y 72 to 76; x 546, y 78 to 82; across: y 52, x 476 to 500 | never where he can be, from any floor, ledge or platform with any jump, or thrown by one stomp on a threatening bat |
| `MosquitoSwarm`, threatening (7) | vertical: x 362, y 244 to 264; x 366, y 190 to 214; x 382, y 222 to 254; x 488, y 270 to 286; x 496, y 232 to 272; x 640, y 236 to 284; x 816, y 268 to 284 | clear of every way that got out before; they take the hero who leaves those ways. the sword does not answer them (D151) |
| `MosquitoSwarm`, only in the air (7) | vertical: x 364, y 60 to 72; x 386, y 64 to 72; x 420, y 64 to 68; x 566, y 54 to 60; x 570, y 86 to 90; x 682, y 88 to 92; across: y 64, x 648 to 692 | never where he can be, from any floor, ledge or platform with any jump, or thrown by one stomp on a threatening bat |
| `FallingStone` (plain, 5) | x 458, 538, 612, 786, 1212, zone y 272-304 | zone 32 px wide around the column; no two lips touch, at most three in a row |
