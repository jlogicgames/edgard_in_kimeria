# forest-tumble

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 7 of 16 (1056 px, 1.65 screens, x 0-1056) |
| Role | variation |
| Shape | bumps, the entrance bank, the first trunk's hill reached by a stair of four treads (the third one 16 px wide, so that no stick stands on it, D177), the second trunk's bump (15 steps in the ground, map-checked: at least 6) |
| Jumps | 7 (`ForestTumbleTest`) |
| Jump chain | 3 beside rolling-trunk (`ForestTumbleTest`) |
| Purpose | Meet the rolling trunk: cross its line, go back and let it roll over the hollow you stand in; the second time a bat owns the way into the hollow and out of it. |
| Introduces | rolling-trunk |
| Develops | - |
| Combines | rolling-trunk + bat-enemy: the second hollow is the only place the trunk misses, and the bat flies down to its lip, so the trunk may be sent only when the bat will be high as he drops in |
| Repeats | proximity-thorn, mosquito-swarm |
| Mastered route | 16.77 s from the entrance (`ForestTumbleTest.tumbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.55 s from any of them, and 17.18 to 19.97 s with the longer-warnings assist, the waits for the bat and the swarm included): jump the first hollow, cross the line, go back and stand in it, out when the trunk has passed and on up the stair in two hops (out of the hollow, onto the second tread, onto the hill), off the cliff and over the three thorn roots below it in one leap; into the second hollow and out of it under the high bat, cross the second line when the bat will be high, back into the hollow, out, wait for the swarm to rise, under it and over the second bump; under the 20 s of D19. The 7 jumps counted include one repeat of a climb the route makes twice (the same hollow is left twice); 6 are distinct places, still over the level's 5 (review of PR 996, #975). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides from neither the first trunk nor the second dies at every start (0 of 300), and so does one who does not look at the bat (`ForestTumbleTest.theTumbleKillsAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`ForestTumbleTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | rolling-trunk@432, proximity-thorn@596, bat-enemy@704, mosquito-swarm@835, rolling-trunk@944 |
| Beat time | 16.77 (`ForestTumbleTest`) |
| First meeting | rolling-trunk: beat 1, pocket at x 176, the hollow itself (floor y 352): he sets the trunk off at its line, and it rolls over him and breaks (`FirstMeetingPocketTest.forestTumbleTheTrunk`) |
| Optional | the tumble cave's decoy portal on the ledges over the entrance (#960); no coin and no page on the route |
| D26 | the exit is reachable: each trunk rolls once and is gone, a hollow can be jumped out of, and the bat never stops |
| Hints | none (forest-3 has none, D33) |
| Landmark | the trunk rolling over the hero's head |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1024 px instead of 1350 and the bat flies 70 px (y 220 to 290), not 120, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 1 of 100 tries (`BlindRunnerTest`). One crowned tree, x 504 (a drooping crown, mirrored: more leaf boxes than the broad one it replaced, for the wind floors, #975). The thorn root stands behind the first hill, not on it: a tree may stand only on the floor (`DecorTest`), and the wide top the thorn root needs left no place for one. The entrance bank and the first trunk's bump are 80 px high with a sheer right side, a bank and a hill (D244): a hero cannot get back onto them. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): two roots beside the one behind the hill, so that the three are one leap, for which the room grows 32 px (1024 to 1056) and everything after moves along; they stand 20 px apart, which leaves a take-off window of about 38 px (18 frames). And a swarm that rises and sinks before the second bump, one swing of it for one of the bat: the trunk is sent by the bat, so he always meets the swarm low as he comes out, and one who does not wait for it is hit at every start (0 of 300, `ForestTumbleTest.aDangerLeftOutIsNotWalkedThrough`). Measured with scripted heroes, not played by a person. |
| Decisions | D26, D71, D72, D105, D219, D221, D228, D302 |

- `Room` (id 7272), `RoomStart` (id 7273) (8, 176), `RoomExit` (id 7274) x 1024-1040, y 256-304; the cave's `DecoyPortal` (id 9728) x 40-72, y 32-80, on the one-way ledges over the entrance (ids 9730, 9731).
- Floors (ids 7254-7265): the bank x 0-80 top y 224, x 80-160 and x 192-272 top y 304, the first hollow x 160-192 (floor y 352), the hill's steps (ids 9282-9285) x 272-400 top y 288 to 240, its top x 400-464 y 224, x 464-688 top y 304, the second hollow x 688-720, x 720-896 top y 304, the second bump x 896-992 top y 288 and 272, x 992-1056 top y 304; walls (ids 7266, 7267).
- `RollingTrunk` (id 7268) x 408, line x 256; `MosquitoSwarm` (id 10439) x 824, its box between y 233 and y 286, up and down; `ThornRoot` (ids 10437, 7269, 10438) x 568, 588 and 608, top y 280; `Bat` (id 7270) x 696, top y 220, `offPos` 4.375, vertical; `RollingTrunk` (id 7271) x 920, line x 784.
