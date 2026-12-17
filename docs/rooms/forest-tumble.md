# forest-tumble

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 7 of 16 (1024 px, 1.6 screens, x 0-1024: at the map's end, listed after `forest-quill` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | bumps, the entrance bank, the first trunk's hill reached by a stair of four treads (the third one 16 px wide, so that no stick stands on it, D177), the second trunk's bump (15 steps in the ground, map-checked: at least 6) |
| Jumps | 7 (`ForestTumbleTest`) |
| Jump chain | 3 beside rolling-trunk (`ForestTumbleTest`) |
| Purpose | Meet the rolling trunk: cross its line, go back and let it roll over the hollow you stand in; the second time a bat owns the way into the hollow and out of it. |
| Introduces | rolling-trunk |
| Develops | - |
| Combines | rolling-trunk + bat-enemy: the second hollow is the only place the trunk misses, and the bat flies down to its lip, so the trunk may be sent only when the bat will be high as he drops in |
| Repeats | proximity-thorn |
| Mastered route | 15.82 s from the entrance (`ForestTumbleTest.tumbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.60 s from any of them, and 16.23 to 19.02 s with the longer-warnings assist, the waits for the bat included): jump the first hollow, cross the line, go back and stand in it, out when the trunk has passed and on up the stair in two hops (out of the hollow, onto the second tread, onto the hill), off the cliff and over the thorn root below it; into the second hollow and out of it under the high bat, cross the second line when the bat will be high, back into the hollow, out, over the second bump; under the 20 s of D19. The 7 jumps counted include one repeat of a climb the route makes twice (the same hollow is left twice); 6 are distinct places, still over the level's 5 (review of PR 996, #975). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides from neither the first trunk nor the second dies at every start (0 of 300), and so does one who does not look at the bat (`ForestTumbleTest.theTumbleKillsAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`ForestTumbleTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | rolling-trunk@432, proximity-thorn@560, bat-enemy@672, rolling-trunk@902 |
| Beat time | 15.82 (`ForestTumbleTest`) |
| First meeting | rolling-trunk: beat 1, pocket at x 176, the hollow itself (floor y 352): he sets the trunk off at its line, and it rolls over him and breaks (`FirstMeetingPocketTest.forestTumbleTheTrunk`) |
| Optional | the tumble cave's decoy portal on the ledges over the entrance (#960); no coin and no page on the route |
| D26 | the exit is reachable: each trunk rolls once and is gone, a hollow can be jumped out of, and the bat never stops |
| Hints | none (forest-3 has none, D33) |
| Landmark | the trunk rolling over the hero's head |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1024 px instead of 1350 and the bat flies 70 px (y 220 to 290), not 120, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 1 of 100 tries (`BlindRunnerTest`). One crowned tree, x 504 (a drooping crown, mirrored: more leaf boxes than the broad one it replaced, for the wind floors, #975). The thorn root stands behind the first hill, not on it: a tree may stand only on the floor (`DecorTest`), and the wide top the thorn root needs left no place for one. The entrance bank and the first trunk's bump are 80 px high with a sheer right side, a bank and a hill (D244): a hero cannot get back onto them |
| Decisions | D26, D71, D72, D105, D219, D221, D228 |

- `Room` (id 7272), `RoomStart` (id 7273) (8, 176), `RoomExit` (id 7274) x 992-1008, y 256-304; the cave's `DecoyPortal` (id 9728) x 40-72, y 32-80, on the one-way ledges over the entrance (ids 9730, 9731).
- Floors (ids 7254-7265): the bank x 0-80 top y 224, x 80-160 and x 192-272 top y 304, the first hollow x 160-192 (floor y 352), the hill's steps (ids 9282-9285) x 272-400 top y 288 to 240, its top x 400-464 y 224, x 464-656 top y 304, the second hollow x 656-688, x 688-864 top y 304, the second bump x 864-960 top y 288 and 272, x 960-1024 top y 304; walls (ids 7266, 7267).
- `RollingTrunk` (id 7268) x 408, line x 256; `ThornRoot` (id 7269) x 552, top y 280; `Bat` (id 7270) x 664, top y 220, `offPos` 4.375, vertical; `RollingTrunk` (id 7271) x 888, line x 752.
