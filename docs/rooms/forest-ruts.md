# forest-ruts

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 9 of 16 (960 px, 1.5 screens, x 0-960) |
| Role | combination |
| Shape | descent, the entrance bank 80 px above the floor, the ground ends 80 px lower than it starts (map-checked: at least 48); a stair of four 32 px treads up the first trunk's hill |
| Jumps | 6 (`ForestRutsTest`) |
| Jump chain | 4 beside rolling-trunk (`ForestRutsTest`) |
| Purpose | Choose the hollow: the near one is full of spores, so run on past it to the clean one; then the only hollow has a lance of root in it, so send the trunk as the root sinks. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + puffball: the hollow a runner reaches first is the puffball's and kills who hides there, so he jumps over it to the farther one; rolling-trunk + clocked-column: the hollow the trunk misses has a clock of its own, so the moment he crosses the line is set by the root |
| Mastered route | 14.33 s from the entrance (`ForestRutsTest.rutsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.60 s from any of them, and 15.17 to 18.43 s with the longer-warnings assist, the waits for the root included): jump both hollows, cross the line, back over the near hollow into the far one, out when the trunk has passed, over the spore hollow onto the second tread of the stair and up onto the hill and off the cliff; jump the root's hollow while it is calm, cross the second line as the root sinks, back into the hollow, out before it rises, over the second bump; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides in the near hollow dies at every start (0 of 300), so does one who does not hide from the second trunk and one who sends it as the root rises; one who does not look at the root passes 68 of 300, when its clock happens to suit him (`ForestRutsTest.theRutsKillAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`ForestRutsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | puffball@256, rolling-trunk@448, clocked-column@608, rolling-trunk@848 |
| Beat time | 14.33 (`ForestRutsTest`) |
| First meeting | none required: nothing is introduced; the trunk was met in `forest-tumble` |
| Optional | the decoy portal of `forest-ruts-cave` (id 9747) x 16-48, y 32-80, on the one-way ledges over the entrance ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); no coin and no page on the route |
| D26 | the exit is reachable: each trunk rolls once and is gone, the spores and the root follow their clocks, and every hollow can be jumped out of |
| Hints | none (forest-3 has none, D33) |
| Landmark | the puff of spores in the near rut |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 960 px instead of 1250, the cut being empty walks, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees at x 224 and 736. The entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244) |
| Decisions | D26, D71, D72, D105, D219, D221, D228 |

- `Room` (id 7296), `RoomStart` (id 7297) (8, 176), `RoomExit` (id 7298) x 928-944, y 256-304.
- Floors (ids 7275-7289): the bank x 0-64 top y 224, then top y 304 to x 960 but for the hollows x 144-176, x 240-272 and x 592-624 (floor y 352), the first trunk's hill x 312-504 (steps, ids 9286-9289, x 312-440, top y 288 to 240, then its top y 224 x 440-504 and a cliff) and the second bump x 800-880 (tops y 288 and 272); walls (ids 7290, 7291).
- `Puffball` (id 7292) x 248, `period` 2.5, `cloud` 0.9; `RollingTrunk` (id 7293) x 440, line x 288; `LanceRoot` (id 7294) x 600, `period` 3.5; `RollingTrunk` (id 7295) x 824, line x 688.
