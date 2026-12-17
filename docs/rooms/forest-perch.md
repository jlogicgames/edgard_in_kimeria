# forest-perch

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 3 of 16 (1216 px, 1.9 screens, x 0-1216) |
| Role | combination |
| Shape | climb, one-way platforms and falling supports up and over the thorn roots; the room is not a flat walk |
| Jumps | 7 (`ForestPerchTest`) |
| Jump chain | 3 beside proximity-thorn (`ForestPerchTest`) |
| Purpose | The cone asks for a stop where only a rotten log bears him: send the magpie to throw at the edge, then run over the log and jump the pit while it reloads; the same again, with a bat in the way of the jump. |
| Introduces | - |
| Develops | - |
| Combines | magpie + crumble-support: the cone asks him to stand, and where he would stand the last 32 px before the pit are a rotten log that does not bear him, so the cone has to be spent from the firm ground before it; magpie + bat-enemy: from the islet the same must be done in the reload and as the bat is up off the edge |
| Repeats | proximity-thorn |
| Mastered route | 12.15 s from the entrance (was 9.00 s before #975; slowest start 13.98 s (15.23 s with the longer-warnings assist)) (`ForestPerchTest.perchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 12.15 to 13.98 s from them, and 13.40 to 15.23 s with the longer-warnings assist, the wait for the bat included): to the edge, a step back as the bird aims, so that the cone falls behind him, over the log and a jump to the islet, the same there as the bat is high, jump the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the thorn root is about 7 s into the route. A hero who runs on without spending the cone dies at every start (0 of 300), so does one who stops for it on the log, one who does not spend it on the islet, and one who clears either pit at one jump with the cone not spent; one who does all that with no look at the bat passes 112 (`ForestPerchTest.thePerchKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | crumble-support@320, magpie@476, bat-enemy@536, crumble-support@560, proximity-thorn@792, proximity-thorn@928 |
| Beat time | 12.15 (`ForestPerchTest`) |
| First meeting | none required: nothing is introduced; the magpie was met in `forest-nest` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a log that fell stays fallen when the healer sends him back (secured), and each pit, 96 px and 80 px, is one full jump then (`ForestPerchTest.thePerchIsPassedWithItsLogsGone`); the bird throws at a moving hero only, the bat can be cut down |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the islet under the magpie's dead tree |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the pits are 96 px and 80 px, not 192, with one 32 px log at each near lip instead of two in the middle, because a log that fell stays fallen on a collection return and the way to the healer must not close (D26); the bat flies at the islet's far lip (x 528, y 240-288), not over the second pit. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Trees (D162) at x 148 and x 836, the bough's snag between them. #975 (D271, D272): moved to x 21632 (the map's free stretch, 1216 px wide, was 976) so that nothing right of it moves; a second thorn root at x 920 and three one-way platforms (x 1032 to 1128) end the room as a climb: 7 jumps, a chain of 3 beside the second root. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D220, D221, D228, D240, D271, D272 |

- `Room` (id 7033), `RoomStart` (id 7034) (8, 256), `RoomExit` (id 7035) x 1176-1192, y 64-112, on the upper shelf.
- Floors (ids 7020, 7021, 7022) x 0-304, x 400-544 and x 624-1200, top y 304; walls (ids 7018, 7019); the shelves (one-way platforms, ids 9255, 9256, 9257) x 1032-1096 top y 240, x 1080-1144 top y 176 and x 1128-1192 top y 112.
- `FallingPlatform` (`skin=log`, ids 7024, 7025) x 304 and x 544, top y 304; `Magpie` (id 7023) x 460, `trunk=right` on the snag (id 7028) x 508; `Bat` (id 7026) x 528, y 240-288; `ThornRoot` (ids 7027, 9258) x 784 and x 920.
