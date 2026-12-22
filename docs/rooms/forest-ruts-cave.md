# forest-ruts-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-ruts` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The spore run, a simple cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103)): bats and mosquito swarms bobbing over the floor out of step and two puffballs between them; can you hold your hand? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bat-enemy, mosquito-swarm, falling-stone, puffball |
| Mastered route | the escape, measured, not a time budget (D173): **44.5 to 46.0 % of 1000 imprecise tries get out** on each of four seeds, mean 45.05 % (the aim is 45 %, a working setting that the author accepted with the result, 2026-12-18; 65 % before [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103); `ForestRutsCaveTest` holds the mean within 3 points of the aim). A try that is hit ends there. The learned route is 13.7 s from the entrance (820 frames; 770 before), the same from all 60 start frames of the first second and with the longer warnings: walk to a step short of each bat and each swarm that comes down to his head, wait there until it has risen and will stay up, run under it (ten waits, two of them for a bat and a swarm at once, at x 157 and 737), and jump the two puffballs (take-offs 260 and 828, whatever their breath). He never stops under a lip, so all four stones fall behind him. The imprecise hero is the dens' one: started up to 1 s late, and each timed action moved by up to 12 frames (26 px); with 21 frames 19.6 % get out. Every wait may be at least 15 frames late and any amount early; the two take-offs may be 6 and 3 frames early and over 30 late. What costs the tries is the early take-off: he then jumps into the swarm he has just passed under (x 223, 48 %, and x 798, 51 % of the deaths) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the bats, the swarms, the stones and the puffballs are rebuilt (a puffball restarts at its authored phase). A try is about 14 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 1056-1120 @240 is empty (it is a way over the last bat, and a place to stand, nothing more). In `forest-ruts` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges over the entrance (x 16-80 @152 and x 16-144 @80), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the row of bats and swarms bobbing over the floor, the puffballs on it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [ruts cave](../references/soft-caves/built-ruts-cave.png) |
| Background | its own wall ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06), D312): grey-green; big toadstools standing on the floor, spores over them |
| Side of | forest-ruts |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. As drafted: a full-width floor, four vertical bats, two puffballs (period 2.5 s, cloud 0.9 s, the second a half period behind the first) and the empty ledge. The bats' ranges differ (box top 244 to 249, bottom 288) so that they are out of step and each rises 12 to 17 px above the clear line (261), the width of the windows that set the share. The portal stands on the upper of two stacked one-way ledges over the entrance of `forest-ruts` (x 16-80 @152 and x 16-144 @80, 72 px apart, clear of the room's wall; the bank is 72 px under the first), the way back on the upper one at x 80, out of every trunk's roll (`check_tiled_links.py`, `check_decoys`: a way back must stand 96 px clear of every lethal reach). Two hops up from the entrance bank take him in; no running jump from the bank and no jump from the floor does (`ForestRutsCaveTest`). **Filled 2026-12-17** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): 11 bats and 11 swarms, the author's numbers, and 4 stones, a count set by the orchestrating session for a cave that had none; the author accepted the stone count unplayed, 2026-12-18 ([#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)); 6 bats and 6 swarms threaten, 5 and 5 fly out of his reach. The four old bats keep their columns and go down to y 288 as before. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where any part of him can be: not from any floor, ledge or platform of the cave, running jumps off their ends included, nor thrown by one stomp on a threatening bat (`CaveFlyersTest`; a second stomp in the same flight is not followed). Not played by a person since the fill: the author will not play this cave and accepted it as it is, 2026-12-18, in his words that the result is fine ([#1102](https://github.com/jlogicgames/edgard_in_kimeria/issues/1102)) |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| `Bat`, threatening | vertical: x 180, 400, 760 and 960, y 248 to 288; x 520 and 1140, y 208 to 288 | out of step |
| `MosquitoSwarm`, threatening | vertical, y 246 to 286: x 128, 223, 470, 620, 798 and 1010 | |
| `Bat`, only in the air | y 62, x 466 to 574 and x 858 to 942; y 94, x 22 to 62; y 106, x 632 to 764; vertical at x 902, y 82 to 102 | |
| `MosquitoSwarm`, only in the air | y 102, x 794 to 862; y 80, x 624 to 716; y 104, x 94 to 186; y 78, x 372 to 452; vertical at x 290, y 70 to 90 | |
| `FallingStone` | x 330, 560, 900 and 1176, lip y 48; zone from 16 px before the column to 16 px past it, y 272-304 | each catches one who stops under it |
| `Puffball` | x 290 and x 860, floor, 16 x 16; `period` 2.5, `cloud` 0.9, `phase` 0 and 1.25 | the second is half a period behind the first |
| one-way ledge | x 1056-1120 @ 240 | empty |
| `DecoyPortal` (in `forest-ruts`) | x 16-48, y 32-80 | on the upper ledge; the ledges are `Platform`s at x 16 @152 (64 px) and x 16 @80 (128 px) |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
