# forest-scar-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-scar` (1280 px, x 0-1280; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | The hell den: in the dark, can you stand still where nothing lets you? Two owls (they dive at a hero who moves while their eyes are open), puffballs, brambles and lance roots, all on a 4.0 s clock. He moves only while an owl's eyes are shut and stands still in pockets between the hazards. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | owl, puffball, bramble, clocked-column, falling-stone, bat-enemy, mosquito-swarm |
| Mastered route | the escape, measured (D173): about 5 % of imprecise tries get out; 4.1 to 6.1 % on four seeds of 1000, mean 5.4 % (aim 5 %, D277 band). The learned route is about 17.3 s (1036 frames). Stand at 150, 330, 490, 548, 685, 868, 1074, 1128, hops at 210, 396, 756, 972. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths a violet return portal opens at the left |
| Optional | one coin on the one-way ledge x 868-932 @240 under the second owl (coin at x 892 in map, 900 centre). Taken in the second dark window, then off the ledge's right end to the take-off at 972. Lost on a death (D26) |
| D26 | the way out needs no ammunition |
| Side of | forest-scar |
| Status | built 2026-12-13 from the draft; measured with scripted heroes, not played yet. Changes from the draft: ledge 224 -> 240 (a jump apex is 77 px); first-screen ledge dropped; owl A 320 -> 344 (must not see the portal within 288 px); puffballs 168/506/700/1090, brambles 240 (w72)/408 (w56, right)/790 (w64)/980 (w64, right), lances 570/1146, owl B 900 phase 2.0, all periods 4.0 and phases tuned for the share; no tree grows in a cave (D162, D209), so each owl stands on a one-way ledge of rock 64 x 16 (x 328-392 and 884-948, top on its feet line, world y 96; no bough drawn): the owl's `perch` property `rock`, allowed only in a cave (`Owl.problem`, `OwlTest`; `check_tiled_links.py` mirrors it). The ledges are one-way, so they hide nothing from the owl's sight and the share is unchanged. The two blocks with a bramble on their inner side (x 774 and 1044) are drawn by the layers `play-aside-6` and `play-aside-4`, off the tile columns, so the brambles grow from the side that is drawn (D299). **Filled 2026-12-18** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): the cave now holds 18 bats, 18 swarms and 5 falling stones, the author's numbers; 9 bats and 9 swarms threaten, 9 and 9 fly where his head never is. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where his head can be, from any floor, ledge or platform of the cave, running jumps off their ends included (`CaveFlyersTest`). Every new threat and every new stone stands clear of the recorded runs that got out before (the learned way, imprecise tries of four seeds, with and without the longer warnings), so the pinned share stays; they cost the hero who leaves those ways. The flyers keep off the coin's way as well. With the longer warnings no imprecise try gets out, before the filling and after. Before the filling the learned way was caught there by the second owl (x 726); now the new threatening swarm at x 678 (object 12636) catches it first, in frame 728, at room x 678.7. No way out with them is known ([#1108](https://github.com/jlogicgames/edgard_in_kimeria/issues/1108)), so `CaveFlyersTest` does not play it there. Not played by a person since. |
| Decisions | D3, D26, D167, D173, D205, D209, D261, D277, D300 |

**Flyers and stones (D300)**

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `Bat`, threatening (9) | vertical: x 136, y 212 to 260; x 244, 612, y 240 to 288; x 376, y 196 to 228; x 652, y 244 to 276; x 716, y 232 to 280; x 788, y 232 to 256; x 948, y 188 to 236; x 1136, y 236 to 284 | clear of every way that got out before; they take the hero who leaves those ways. |
| `Bat`, only in the air (9) | vertical: x 140, y 122 to 142; x 170, y 114 to 142; x 650, y 140 to 176; x 1048, y 122 to 146; x 1176, y 152 to 168; across: y 140, x 186 to 226; y 126, x 686 to 726; y 146, x 722 to 746; y 134, x 1096 to 1172 | never where his head can be, from any floor, ledge or platform, with any jump |
| `MosquitoSwarm`, threatening (9) | vertical: x 154, 554, 1134, y 210 to 258; x 186, 362, 946, y 190 to 238; x 258, y 262 to 286; x 678, y 234 to 282; x 790, y 206 to 254 | clear of every way that got out before; they take the hero who leaves those ways. the sword does not answer them (D151) |
| `MosquitoSwarm`, only in the air (9) | vertical: x 334, y 132 to 156; x 476, y 114 to 134; x 604, y 148 to 164; x 1026, y 112 to 124; across: y 122, x 196 to 304; y 116, x 356 to 380; y 142, x 356 to 400; y 128, x 428 to 452; y 128, x 582 to 606 | never where his head can be, from any floor, ledge or platform, with any jump |
| `FallingStone` (plain, 5) | x 126, 524, 650, 1104, 1176, zone y 272-304 | zone 32 px wide around the column; no two lips touch, at most three in a row |
