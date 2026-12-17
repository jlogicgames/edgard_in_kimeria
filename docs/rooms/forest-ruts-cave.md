# forest-ruts-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-ruts` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The spore run, a simple cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): four bats bobbing over the floor out of step and two puffballs between them; can you hold your hand? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bat-enemy, puffball |
| Mastered route | the escape, measured, not a time budget (D173): **65.8 to 68.2 % of 2000 imprecise tries get out** on each of four seeds (the aim is 65 %; the mean of the four seeds is 66.6 %, inside D277's band of 2 points, though the seed 31337 alone is 68.2 %; `ForestRutsCaveTest` runs 1000 on each seed and holds the mean within 3 points of the aim). A try that is hit ends there. The learned route is 12.8 s from the entrance (770 frames, four waits for a bat in them): to a bat's column and wait there until it has risen out of the way, run under it, jump the puffball's cloud at x 260 and again at 828 (a running jump from 28 px before the cloud clears it by half its apex, whatever the puffball's breath), and on to the exit. The imprecise hero is the dens' one: started up to 1 s late, and each of the 6 timed actions (four waits, two take-offs) moved by up to 12 frames (26 px). What costs the tries is the late wait under a bat (the bat is low again within about half a second of rising clear: its box top ranges from 244 to 249 down to 288, the head of a standing hero is at 276 and the bat's body (its box top plus 15) is clear of it above 261) and the late take-off at a puffball (a hop begun after the hero is over the cloud's edge, which breathes 0.9 s in 2.5 s). Nothing is "missed and played on" here: a hit ends the try |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the bats and the puffballs are rebuilt (a puffball restarts at its authored phase). A try is about 14 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 1056-1120 @240 is empty (it is a way over the last bat, and a place to stand, nothing more). In `forest-ruts` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges over the entrance (x 16-80 @152 and x 16-144 @80), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the four bats bobbing over the floor, the puffballs on it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [ruts cave](../references/soft-caves/built-ruts-cave.png) |
| Side of | forest-ruts |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. As drafted: a full-width floor, four vertical bats, two puffballs (period 2.5 s, cloud 0.9 s, the second a half period behind the first) and the empty ledge. The bats' ranges differ (box top 244 to 249, bottom 288) so that they are out of step and each rises 12 to 17 px above the clear line (261), the width of the windows that set the share. The portal stands on the upper of two stacked one-way ledges over the entrance of `forest-ruts` (x 16-80 @152 and x 16-144 @80, 72 px apart, clear of the room's wall; the bank is 72 px under the first), the way back on the upper one at x 80, out of every trunk's roll (`check_tiled_links.py`, `check_decoys`: a way back must stand 96 px clear of every lethal reach). Two hops up from the entrance bank take him in; no running jump from the bank and no jump from the floor does (`ForestRutsCaveTest`) |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| `Bat` (vertical) | x 180 y 248 (`offPos` 2.5), x 400 y 247 (2.5625), x 760 y 249 (2.4375), x 960 y 244 (2.75); `offNeg` 0 | out of step; box top at its highest 244 to 249, 288 at its lowest |
| `Puffball` | x 290 and x 860, floor, 16 x 16; `period` 2.5, `cloud` 0.9, `phase` 0 and 1.25 | the second is half a period behind the first |
| one-way ledge | x 1056-1120 @ 240 | empty |
| `DecoyPortal` (in `forest-ruts`) | x 16-48, y 32-80 | on the upper ledge; the ledges are `Platform`s at x 16 @152 (64 px) and x 16 @80 (128 px) |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |
