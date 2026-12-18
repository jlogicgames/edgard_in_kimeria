# forest-noose-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-noose` (1280 px, x 0-1280; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | A hell den between two: the wolf below or the magpie above? Two arches of rotten logs over a floor the wolf patrols and over pits, a thorn root between them, a magpie over each arch whose stone lands where he will be; one coin on the second arch's middle log. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | wolf, magpie, crumble-support, proximity-thorn, hedgehog, falling-stone, bat-enemy, mosquito-swarm |
| Mastered route | the escape, measured, not a time budget (D173): 6.6, 7.5, 8.1 and 7.8 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337, mean 7.5 % (7.9 on seed 31337 and 7.525 % before D300's flyers) (8.3 % before #977 PR 7d: the script was timed again, see D286) (aim 8 %, within D277's band; `Forest4NooseDenTest` runs 1000 on each seed). The learned route is about 11.9 s (713 frames) from the entrance, and it takes the coin. |
| First learning | not measured (#135) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths in a row a violet return portal opens at the left (`ReturnPortal`). |
| Optional | one coin on the middle log of the second arch (id 11023, x 1041-1057, y 184-200), on the route. |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the two arches of logs under a bird on a stone shelf |
| Look | a cave (D209): hanging rock typed in `tools/cave_rooms.py` (`forest-noose-den`, face and far pieces shifted from the thicket's so the walls differ). No mound stands over the two pits (D297). |
| Side of | forest-noose |
| Status | built 2026-12-13, measured with scripted heroes, not played by a person yet. Changes from the draft: logs 40 px higher (top 200-240, D167), five on the first arch at pitch 139 and three on the second at pitch 139-143 over a pit (the draft's pitch of 64 let a hero pass at 60 to 70 %; the hop window is about 160 minus the pitch); a pit before the first arch and one under the second; wolf at 346 with range 346-602 (the load check wants low >= 340); one thorn root at 808 (not three); magpies at 512 and 1220 on stone shelves, `perch=rock` (2026-12-13, the author: no tree grows in a cave, D162, D209, so no snag or trunk stands here and D122 asks for none): each shelf is a `MagpieBough` drawn from `trap-magpie-rock.png`, its root over a far column of the cave's rock (`far` columns at tile 30 and 74 in `tools/cave_rooms.py`), pinned by `Forest4NooseDenTest.theDenHoldsNoTreeAndItsMagpiesSitOnRockShelvesRootedInFarColumns`; the hedgehog at 1200. **Filled 2026-12-18** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): the cave now holds 14 bats, 14 swarms and 5 falling stones, the author's numbers; 7 bats and 7 swarms threaten, 7 and 7 fly where his head never is. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where his head can be, from any floor, ledge or platform of the cave, running jumps off their ends included (`CaveFlyersTest`). Every new threat and every new stone stands clear of the recorded runs that got out before (the learned way, imprecise tries of four seeds, with and without the longer warnings), so the pinned share stays; they cost the hero who leaves those ways. With the flyers the swarms hang in the floor's pits and under the logs, bats hang low beside the logs; no bat flies over a crumbling log, so a body never lands on one (`check_contrast.py`). With the longer warnings 27.2 % of the imprecise tries get out (28.3, 28.4, 30.0 and 27.6 before the filling, mean 28.6); without them 7.5 % (7.525 before the harmless flyers were placed again to keep the rock: one try of 4000 less, the cause not traced). One planned bat over the first arch (x 252) took 3 points more of the tries than the aim allows and was moved. Not played by a person since. |
| Decisions | D3, D26, D45, D100, D122, D167, D173, D205, D209, D261, D277, D297, D300 |

**Flyers and stones (D300)**

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `Bat`, threatening (7) | vertical: x 132, y 148 to 196; x 348, y 232 to 264; x 400, y 268 to 284; x 856, y 152 to 200; x 1208, y 228 to 252; x 1248, y 228 to 256; x 1248, y 188 to 212 | clear of every way that got out before; they take the hero who leaves those ways. |
| `Bat`, only in the air (7) | vertical: x 124, y 104 to 114; x 748, y 104 to 108; x 764, 866, y 104 to 110; x 788, y 108 to 114; x 810, y 106 to 110; across: y 108, x 836 to 852 | never where his head can be, from any floor, ledge or platform, with any jump |
| `MosquitoSwarm`, threatening (7) | vertical: x 362, y 244 to 264; x 366, y 190 to 214; x 382, y 222 to 254; x 488, y 270 to 286; x 496, y 232 to 272; x 640, y 236 to 284; x 816, y 268 to 284 | clear of every way that got out before; they take the hero who leaves those ways. the sword does not answer them (D151) |
| `MosquitoSwarm`, only in the air (7) | vertical: x 676, y 66 to 72; x 698, y 104 to 114; x 702, y 78 to 84; x 702, y 56 to 60; x 720, y 108 to 114; x 730, y 58 to 82; across: y 90, x 660 to 676 | never where his head can be, from any floor, ledge or platform, with any jump |
| `FallingStone` (plain, 5) | x 458, 538, 612, 786, 1212, zone y 272-304 | zone 32 px wide around the column; no two lips touch, at most three in a row |
