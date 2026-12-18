# forest-teeth

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 11 of 16 (1360 px, 2.1 screens, x 0-1360) |
| Role | challenge |
| Shape | pits, two pits and a row of stones in front of the exit |
| Jumps | 9 (`ForestTeethTest`) |
| Jump chain | 3 beside yellowmob (`ForestTeethTest`) |
| Purpose | Jaws on small islets, each with something over it: let them snap and cross them in the time they stay shut. The bat that sweeps the first islet is cut on landing; on the second the shut jaws are the only floor to stand on while the stone ahead falls. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + bat-enemy: the hero lands between a sweeping bat and open jaws, so he cuts the bat standing; leg-hold + falling-stone: he stops for the stone on the shut jaws, which open again after 2 s |
| Mastered route | 15.25 s from the entrance (slowest start 18.53 s, 19.87 s with the longer-warnings assist) (`ForestTeethTest.teethIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 15.25 to 18.53 s from them, and 16.50 to 19.87 s with the longer-warnings assist, the waits for the bats included): leap the two roots, jump to the islet as the bat flies away, cut it, let the jaws snap and cross them, over the pit and the next one, jump short of the second jaws, stand on them shut until the stone has landed, over the pit to a 64 px islet, over the last pit as the second bat is low, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last pit is about 10 s into the route. A hero who does not cut the first bat dies at every start (0 of 300), so does one who runs on into the first jaws, one who jumps onto the second open and one who does not stop on them for the stone; one with no look at the second bat passes 149 (`ForestTeethTest.theTeethKillAHeroWhoLeavesOutAnyAnswer`) |
| Beats | proximity-thorn@126, bat-enemy@264, leg-hold@304, leg-hold@612, falling-stone@716, bat-enemy@899, yellowmob@1016 |
| Beat time | 15.25 (`ForestTeethTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: jaws open again after 2 s, the stone lands once and is spent, the bats can be cut or waited out, and every pit is 48 px |
| Hints | none (forest-3 has none, D33) |
| Landmark | the two pairs of jaws on their islets |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bat flies lower and nearer (x 264-304, y 268 to 284), so that a hero who lands must cut it; the floor with the second jaws is 176 px long and the rock of the stone hangs over its end (the stone at x 716), because a stone that strikes ahead needs its lip and 116 px of lead; the second bat flies up and down (x 899, y 196-256) at the far lip of the last pit, so that its body has floor to fall on. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 320 and 1048 #975 (D271, D272): moved to x 25408 (1360 px wide, was 1168): pits and three stones (x 1112 to 1360) before the exit, three hops in a row beside the mob: 8 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): two roots before the first pit. The rest planned here stands elsewhere: two of the three roots in `forest-perch`, one in `forest-ridge`, and the swarm in `forest-perch`: no floor behind the first pit is long enough for a group of roots, and with the swarm over the islet between the second and the third pit the slowest start took 20.13 s with the assist. Measured with scripted heroes, not played by a person. |
| Decisions | D72, D105, D128, D167, D220, D228, D229, D271, D272, D302 |

- `Room` (id 7581), `RoomStart` (id 7582) (8, 256), `RoomExit` (id 7583) x 1320-1336, y 256-304.
- Floors (ids 7566 to 7571, 9269 to 9271) x 0-208, x 256-384, x 432-528, x 576-752, x 800-864, x 912-1072, x 1112-1144, x 1184-1216 and x 1256-1360, top y 304; the stone's rock (id 7577) x 688-752, y 0-100; walls (ids 7572, 7573).
- `LegHold` (ids 7574, 7576) x 304 and x 612; `Bat` (id 7575) x 264, y 268, `offPos` 2.5; `FallingStone` (`ahead`, id 7578) x 716, its zone x 600-732; `Bat` (id 7579) x 899, y 196-256; `YellowMob` (id 7580) x 1016, `offNeg` 2, `offPos` 2; `ThornRoot` (ids 10437, 10438) x 110 and 126.
