# forest-ruts

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 9 of 16 (1008 px, 1.6 screens, x 0-1008) |
| Role | combination |
| Shape | descent, the entrance bank 80 px above the floor, the ground ends 80 px lower than it starts (map-checked: at least 48); a stair of four 32 px treads up the first trunk's hill |
| Jumps | 7 (`ForestRutsTest`) |
| Jump chain | 4 beside rolling-trunk (`ForestRutsTest`) |
| Purpose | Choose the hollow: the near one is full of spores, so run on past it to the clean one; then the only hollow has a lance of root in it, so send the trunk as the root sinks. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + puffball: the hollow a runner reaches first is the puffball's and kills who hides there, so he jumps over it to the farther one; rolling-trunk + clocked-column: the hollow the trunk misses has a clock of its own, so the moment he crosses the line is set by the root |
| Mastered route | 15.33 s from the entrance (`ForestRutsTest.rutsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.83 s from any of them, and 16.18 to 19.67 s with the longer-warnings assist, the waits for the root and the swarm included): jump both hollows, cross the line, back over the near hollow into the far one, out when the trunk has passed, over the spore hollow onto the second tread of the stair and up onto the hill, under the swarm as it is high and off the cliff; jump the root's hollow while it is calm, cross the second line as the root sinks, back into the hollow, out before it rises, over the three thorn roots in one leap and over the second bump; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides in the near hollow dies at every start (0 of 300), so does one who does not hide from the second trunk and one who sends it as the root rises; one who does not look at the root passes 68 of 300, when its clock happens to suit him (`ForestRutsTest.theRutsKillAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`ForestRutsTest.theTrunksLeaveNoPlaceBehindTheirHollows`). The three roots before the last bump kill at 13.65 s on a run begun at once and at 16.93 s at the latest (`ForestRutsTest.theLateDeathsComeAtTheCardsTimes`): the latest is over the 15 s at which D105 asks for a split, argued as for `forest-ridge`: the fastest start takes 15.33 s to the exit, the rest is waiting for the swarm and the root, and the exit is under the 20 s limit |
| Beats | puffball@256, rolling-trunk@464, mosquito-swarm@487, clocked-column@608, proximity-thorn@760, rolling-trunk@896 |
| Beat time | 15.33 (`ForestRutsTest`) |
| First meeting | none required: nothing is introduced; the trunk was met in `forest-tumble` |
| Optional | the decoy portal of `forest-ruts-cave` (id 9747) x 16-48, y 32-80, on the one-way ledges over the entrance ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); no coin and no page on the route |
| D26 | the exit is reachable: each trunk rolls once and is gone, the spores and the root follow their clocks, and every hollow can be jumped out of |
| Hints | none (forest-3 has none, D33) |
| Landmark | the puff of spores in the near rut |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 960 px instead of 1250, the cut being empty walks, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees at x 224 and 680. The entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): three roots in one leap between the last hollow and the second bump, for which the room grows 48 px (960 to 1008) and the bump moves along (its tree went from x 736 to 680), and a swarm that rises and sinks over the top of the first hill. The two tufts planned here stand in `forest-brow` and in `forest-ridge`: with them the slowest start took 20.95 s. Measured with scripted heroes, not played by a person. |
| Decisions | D26, D71, D72, D105, D219, D221, D228, D302 |

- `Room` (id 7296), `RoomStart` (id 7297) (8, 176), `RoomExit` (id 7298) x 976-992, y 256-304.
- Floors (ids 7275-7289): the bank x 0-64 top y 224, then top y 304 to x 1008 but for the hollows x 144-176, x 240-272 and x 592-624 (floor y 352), the first trunk's hill x 312-504 (steps, ids 9286-9289, x 312-440, top y 288 to 240, then its top y 224 x 440-504 and a cliff) and the second bump x 848-928 (tops y 288 and 272); walls (ids 7290, 7291).
- `Puffball` (id 7292) x 248, `period` 2.5, `cloud` 0.9; `RollingTrunk` (id 7293) x 440, line x 288; `MosquitoSwarm` (id 10442) x 476, over the hill, its box between y 140 and y 202, up and down; `LanceRoot` (id 7294) x 600, `period` 3.5; `ThornRoot` (ids 10437 to 10439) x 736, 752 and 768; `RollingTrunk` (id 7295) x 872, line x 688.
