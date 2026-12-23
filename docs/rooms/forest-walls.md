# forest-walls

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 2 of 14 (x 0-560, 560 px, 0.875 screen; was 544 px, #794) |
| Role | variation |
| Shape | climb |
| Purpose | The two tall walls cannot be climbed: climb the tree in front of them and wait on its top branch for the bat that flies up and down between the walls, then leap across the first wall on to the second while the bat sinks; drop from it on to the YellowMob, then the RedMob guards the exit. |
| Introduces | - |
| Develops | branch-climb: the climb is no longer the goal (the crown of `forest-1-tree`) but the run-up for a leap: from the top branch a run jump crosses the first wall and lands on the second wall's 16 px top |
| Combines | - |
| Repeats | bat-enemy, yellowmob, redmob, honey-fungus |
| Mastered route | 6.90 s required (1.13 s of it waiting for the bat on the top branch; 8.70 s from the slowest start, `ForestWallsTest`; 5.77 s before #947, 5.65 s before D193, 5.28 s before D182, 5.52 s before D167; climb the three branches, leap on to the second wall, walk off on to the YellowMob, a stomp, and sword the RedMob) (`RoomReplayTest`, three identical attempts; `ForestWallsTest` asserts the route) |
| First learning | not measured (#135) |
| Retry cost | the whole room, at most 6.90 s (the required route; the RedMob is reached about 5.70 s in, `ForestWallsTest`; 4.83 s before #947); the cheapest death is the latest leap (x 137, at wall 1's face) that overshoots the second wall on to the floor beside the YellowMob, for a hero who does not swing: 4.83 s from the entrance (`ForestWallsTest.aLateLeapOvershootsTheSecondWallAndIsBittenByTheYellowMobUnlessHeSwings`; 4.00 s before #947, 3.83 s before D193, 3.47 s before D182, 3.73 s before D167); a swing there kills it |
| Beats | branch-climb@112, bat-enemy@196, yellowmob@296, redmob@416 |
| Beat time | 6.90 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 4 beside bat-enemy (`RoomReplayTest`) |
| First meeting | none: `branch-climb` was introduced in `forest-1-tree`, the yellowmob in `forest-entry` and the redmob in `forest-1`. The wall-jump pocket (`FirstMeetingPocketTest.forestWallsTheWallJump`) is removed, not replaced, and the wall jump itself is gone (D121) |
| Optional | none: the Bat ingredient (id 94) that lay on the second wall left this room with D243 and lies in `forest-gorge` |
| D26 | no one-shot object: the branches are sound one-way platforms and never break; the floor is gapless (no pit). Every fall lands on the floor or a branch: a hero who drops left of the first wall climbs tree A again, one who walks right on the top branch stops at wall 1's face (its top is 16 px higher since the D166 review), one who walks off wall 1's top lands on the gap's floor (x 233, 217 before D193, `ForestWallsTest`), one who drops into the gap climbs out by B1 to the second wall's top in 1.48 s (`ForestWallsTest.aHeroWhoDropsIntoTheGapClimbsOutByTheSecondTreeToTheTopOfTheSecondWall`); a hero who overshoots the second wall lands among the mobs and is retried or beats them. The bat that flies between the walls reaches neither the top branch, nor the gap's floor, nor wall 1's top, so the hero may wait at any of them for as long as he likes: every cycle has a long safe moment to leap from the branch (`ForestWallsTest`) and to walk off wall 1 (2.3 s; at the other moments the bat kills him, or he lands on it and bounces on, `ForestWallsTest`), and the climb out of the gap never meets it (`ForestWallsTest`). The RedMob's range (x 400-512) does not meet the YellowMob's (x 312-328) |
| Hints | none (forest-2 has none, D33) |
| Landmark | the tree in front of the two walls, and the leap from its top on to the second wall |
| Status | redesigned, [#545](https://github.com/jlogicgames/edgard_in_kimeria/issues/545) (card approved by the author 2026-11-21: branches, a second tree with one branch in the gap, the stomp as the mastered answer, role `variation`, no crowns, the shipped branch and trunk sprites), after D116 removed the wall jump ([#546](https://github.com/jlogicgames/edgard_in_kimeria/issues/546)). Earlier: new room from the D72 split of `forest-entry`, [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376); took the Bat from `forest-entry`, [#417](https://github.com/jlogicgames/edgard_in_kimeria/issues/417); the YellowMob moved to the second wall's foot under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (batch 4). D84 check: the whole room is in view from the entrance; the tree and its branches are the only thing to try in front of the wall; every mistake is a slower way, never a death except the overshoot into the YellowMob. Built and tested with a scripted hero (`ForestWallsTest`: the route, the leap strip, the walker, the late leap, the gap). Re-tuned for the 14x28 hero (#705, D166): the 77 px jump reached the first wall from branch A1, so the wall rose to 80 px over A1 (top y 176) and the whole climb moved left. A steered jump from A2 can still reach the first wall and skip the top branch, as it could before. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the climb, both walls and the Bat rose 16 px (A1 and B1 from y 256 to 240), the crowns unchanged. Card approved by the author 2026-11-29, after the build. Layout change, [#794](https://github.com/jlogicgames/edgard_in_kimeria/issues/794) (card drafted 2026-12-04 for the author's approval; the author chose to lengthen the room, 2026-12-04): the top branches A1 and A3 (ids 232, 234) laid their roots in the trunk's middle (x 96 on a trunk at x 88-104, bark x 85-107) because wall 1 stood 40 px from the trunk, so they came out of the bark instead of its edge. They now start at the trunk's x + 16 (D122: 3 px of root over the bark) and end flush at wall 1. Trunk 230 and its crown (id 1281) move 8 px right (x 96), branch 233 with it (x 64); wall 1 (id 44, tile column 54 to 55), the second tree, wall 2, the Bat, both mobs, the exit, the room's end wall and the Rooms object move 16 px right (branches 232 and 234 to x 112, 235 to x 184). The room is 560 px wide (x 0-560) and `forest-canopy` (x 1280-2464) moves 16 px right into the 96 px gap before `forest-boss` (x 2560), which shrinks to 80 px; nothing else moves. The beats keep their order and kinds; built and measured (`RoomReplayTest`, `ForestWallsTest`, [D193](../DECISIONS.md#d193-forest-walls-is-16-px-longer-so-the-top-branches-grow-from-the-trunks-edge-794-2026-12-04-amends-d122-d167)): the mastered route 5.65 to 5.77 s, the RedMob reached at 4.83 s (4.72), the cheapest death 3.83 to 4.00 s, the collection return 5.40 to 5.53 s, the climb out of the gap unchanged at 1.48 s; `forest-canopy` is unchanged at 8.20 s. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a vertical `Bat` enemy (id 4882, x 196, map y 112, world y 96, `offNeg` 3, `offPos` 3: it flies y 48-144 and back in 3.84 s) between the walls, across the leap. The hero waits on the top branch, out of its reach, and leaps while it sinks between y 75 and 135 (1.2 s of every cycle); a leap under it as it rises dies, and one that meets it near its top or bottom stomps it and bounces on. The approved card gave y 144, `offNeg` 3, `offPos` 2; that flight stays under the mastered leap and never met it, so it flies higher. Tree B's crown (id 1282) hung in that flight (D162: 12 px clear of what moves), so it is gone and its trunk is a snag. |
| Decisions | D243 (the Bat ingredient left the room; it lies in `forest-gorge`), D72, D80, D96, D105, D116, D166, D167 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 0, positions rounded to a column; `T` trunks,
`=` branches, `W` the two walls, `v` the bat's flight, `Y` YellowMob, `R` RedMob, `E` the exit, `@` the entrance):

```
       00000000001111111111222222222233333
       01234567890123456789012345678901234
y  48  |    T      vT                    |    the bat flies x 196, y 48-144
y 128  |    T  W   vT                    |    wall 1 top y 128
y 144  |    T==W   vT                    |    A3 x 112-144
y 160  |    T  W    T                    |
y 176  |    T  W    T                    |
y 192  |    T  W    T W                  |    wall 2 top y 192
y 208  |  ==T  W    T W                  |    A2 x 64-96 (mirror), y 208
y 224  |    T  W    T W                  |
y 240  |    T==W  ==T W                  |    A1 x 112-144; B1 x 184-216 (mirror)
y 256  |    T  W    T W                EE|
y 272  |@   T  W    T W  YY      RR    EE|
y 288  |@   T  W    T W  YY      RR    EE|
y 304  ==================================
```

- Walls (ids 44, 45) x 144-160 y 128-304 and x 240-256 y 192-304, drawn in the Background tiles; the YellowMob (id 16) x 296, `offPos` 1; the RedMob (id 60) x 416, the entrance (16) and the exit (id 147, x 512-544, against the right wall x 544-560: a stomp bounce off the RedMob carries the hero past x 496).
- Tree A: `Decor` trunk (id 230) x 96 and `Collisions:Platform` branches `skin=branch` A1 (id 232) x 112-144 y 240, A2 (id 233, `mirror`) x 64-96 y 208, A3 (id 234) x 112-144 y 144 (each of A1 and A3 starts at the trunk's x + 16, D122, and ends flush at wall 1): steps of 64 px from the floor, then 32 and 64 px. The whole climb, both walls and the Bat stand 16 px higher since D167 (a passage of 48 px under A1 and B1), so every jump inside it keeps its size; wall 1's top is 80 px over A2, out of the 77 px jump (`ForestWallsTest.noJumpFromTheSecondBranchSkipsTheTopBranch`), and a jump from the floor no longer reaches A2 (96 px). Tree B: a snag (id 231) x 216 and B1 (id 235, `mirror`) x 184-216 y 240, 64 px above the gap's floor and 48 px below the second wall's top. Trunk 230 is map y 32 (the SpawnPoints layer is drawn 16 px up), 288 tall, as in `forest-1-tree`; the snag 231 is map y 120, 200 tall.
- The leap, measured by the body's centre x at the take-off from A3 (`ForestWallsTest.theLeapFromTheTopBranchLandsOnTheSecondWallFromA26PxStripOfTheBranch`): 106 (the branch's left end) to 131 lands on the second wall's top (centre x 237-262); from further right it overshoots the wall among the mobs. The mastered take-off is x 120.
- A walker on A3 stops at wall 1's face; a hero on wall 1's top who walks off it lands on the gap's floor (centre x 233) and climbs out by B1.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 9694 x 396, floor line y 304.
