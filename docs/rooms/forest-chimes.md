# forest-chimes

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 13 of 16 (1056 px, 1.65 screens, x 0-1056) |
| Role | combination |
| Shape | ledges, a stair of three risers of 16 px a hop apart after the second hollow lifts the ground to a ledge at y 256, 32 px under the entrance bank, so the ground ends within 48 px of where it began and has no pit |
| Jumps | 6 (`ForestChimesTest`) |
| Jump chain | 3 beside mosquito-swarm (`ForestChimesTest`) |
| Purpose | Two hollows to hide in from a trunk, each with its own clock: the first lies under a hive, the second under a swarm that sinks to its mouth. The trunk is sent at the moment that leaves the hollow safe. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + hanging-hive: the hero waits out the trunk in the hollow the stingers rain on, so it is sent just after a rain; rolling-trunk + mosquito-swarm: the way out of the second hollow is shut while the swarm hangs at its mouth, so the trunk is sent as the swarm rises or the climb out waits for it |
| Repeats | bat-enemy, proximity-thorn |
| Mastered route | 14.62 s from the entrance (`ForestChimesTest.chimesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.27 s from any of them, and 15.45 to 19.82 s with the longer-warnings assist): just after the rain over the hollow to the line, back under the trunk, up its hill and off the cliff, over the second hollow with an eye on the swarm, to the second line, back into the hollow, out of it, two hops up the stair to the ledge, cut the bat, leap the three roots on the ledge; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk is hidden from about 10 s into the route. A hero who sends the first trunk just before the rain dies at every start (0 of 300), so does one who does not hide from it, one who sends the second as the swarm sinks and climbs out with no look, and one who does not hide from the second (`ForestChimesTest.theChimesKillAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`ForestChimesTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | hanging-hive@116, rolling-trunk@344, mosquito-swarm@453, rolling-trunk@696, bat-enemy@796, proximity-thorn@944 |
| Beat time | 14.62 (`ForestChimesTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a trunk rolls once and is gone, and the hollow and its bank are left by a jump; the hive rains for 0.5 s of every 4.2 s; the swarm rises again and never closes the mouth for good |
| Hints | none (forest-3 has none, D33) |
| Landmark | the hive hanging over the first hollow |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 864 px instead of 1300, the cut being empty walks; the swarm sinks to the mouth of the second hollow (its lowest bottom edge is y 286), not into it, because a swarm is kept above the floor line at load; the bat flies low (y 268), where a runner meets it. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). The entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244). One crowned tree (D162, x 240); the right half takes none, an accepted gap: from x 408 on every crown shape fails the decor contrast limit #975: the second half after the hollow is a stair of 16 px risers a hop apart (x 480 to 750) and the room ends on a ledge at y 256 (it ended on the floor, y 304); the second trunk (id 7608) moved from x 680 to 696, its line from x 544 to 560, the exit (id 7612) from y 256 to y 208 and the bat (id 7609) to x 796, y 232 on the ledge. Baseline was 4 jumps, chain 1, 13.45 s (18.43, 19.35 with the assist); now 5, chain 3, 13.40 s (18.52, 18.52): the hops replace walking. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): three roots in one leap on the ledge behind the bat, for which the room grows 192 px (864 to 1056). The rest planned here stands elsewhere, because the slowest start takes 19.82 s with the assist: one tuft in `forest-perch`, one in `forest-quill`, and the swarm in `forest-perch` (this room has one already). The crowned tree moved from x 240 to 406 (a round mirrored crown), where every camera of the longer room sees it (`WindRoomsTest`). Measured with scripted heroes, not played by a person. |
| Decisions | D72, D90, D105, D151, D220, D221, D228, D271, D272, D302 |

- `Room` (id 7610), `RoomStart` (id 7611) (8, 176), `RoomExit` (id 7612) x 1024-1040, y 208-256, on the ledge.
- Floors (ids 7588 to 7596, 8296, 8297, 9290 to 9293): the entrance bank x 0-48, top y 224; the floor, top y 304, with the first trunk's hill, 16 px steps from x 272 to its top y 224 at x 336-400 and a cliff; after the second hollow the stair (ids 9290-9293) x 480-1056, tops y 304, 288, 272 and 256; the hollows (ids 7590, 7596) x 112-144 and x 448-480, floor y 352; walls (ids 7602, 7603).
- `HangingHive` (id 7605) x 116, y 160, `period` 4.2, `curtain` 0.5, its bough on the snag (id 7604) x 100; `RollingTrunk` (id 7606) x 344, `trigger` 208; `MosquitoSwarm` (id 7607) x 453, y 236-268; `RollingTrunk` (id 7608) x 696, `trigger` 560; `Bat` (id 7609) x 796, y 232, `offPos` 2.75; `ThornRoot` (ids 10437 to 10439) x 920, 936 and 952 on the ledge, `zone` 64.
