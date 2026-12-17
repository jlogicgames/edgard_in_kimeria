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
| Repeats | owl, puffball, bramble, clocked-column |
| Mastered route | the escape, measured (D173): about 5 % of imprecise tries get out; 4.1 to 6.1 % on four seeds of 1000, mean 5.4 % (aim 5 %, D277 band). The learned route is about 17.3 s (1036 frames). Stand at 150, 330, 490, 548, 685, 868, 1074, 1128, hops at 210, 396, 756, 972. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths a violet return portal opens at the left |
| Optional | one coin on the one-way ledge x 868-932 @240 under the second owl (coin at x 892 in map, 900 centre). Taken in the second dark window, then off the ledge's right end to the take-off at 972. Lost on a death (D26) |
| D26 | the way out needs no ammunition |
| Side of | forest-scar |
| Status | built 2026-12-13 from the draft; measured with scripted heroes, not played yet. Changes from the draft: ledge 224 -> 240 (a jump apex is 77 px); first-screen ledge dropped; owl A 320 -> 344 (must not see the portal within 288 px); puffballs 168/506/700/1090, brambles 240 (w72)/408 (w56, right)/790 (w64)/980 (w64, right), lances 570/1146, owl B 900 phase 2.0, all periods 4.0 and phases tuned for the share; no tree grows in a cave (D162, D209), so each owl stands on a one-way ledge of rock 64 x 16 (x 328-392 and 884-948, top on its feet line, world y 96; no bough drawn): the owl's `perch` property `rock`, allowed only in a cave (`Owl.problem`, `OwlTest`; `check_tiled_links.py` mirrors it). The ledges are one-way, so they hide nothing from the owl's sight and the share is unchanged. The two blocks with a bramble on their inner side (x 774 and 1044) are drawn by the layers `play-aside-6` and `play-aside-4`, off the tile columns, so the brambles grow from the side that is drawn (D299) |
| Decisions | D3, D26, D167, D173, D205, D209, D261, D277 |
