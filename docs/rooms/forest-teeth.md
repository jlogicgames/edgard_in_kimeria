# forest-teeth

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 11 of 17 (1360 px, 2.1 screens, x 0-1360) |
| Role | challenge |
| Shape | pits, two pits and a row of stones in front of the exit |
| Jumps | 8 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside yellowmob (`Forest3NewRoomsTest`) |
| Purpose | Jaws on small islets, each with something over it: let them snap and cross them in the time they stay shut. The bat that sweeps the first islet is cut on landing; on the second the shut jaws are the only floor to stand on while the stone ahead falls. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + bat-enemy: the hero lands between a sweeping bat and open jaws, so he cuts the bat standing; leg-hold + falling-stone: he stops for the stone on the shut jaws, which open again after 2 s |
| Mastered route | 15.02 s from the entrance (was 12.32 s before #975; slowest start 18.30 s (19.63 s with the longer-warnings assist)) (`Forest3NewRoomsTest.teethIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 15.60 s from any of them, and 13.57 to 16.93 s with the longer-warnings assist): jump to the islet as the bat flies away, cut it, let the jaws snap and cross them, two pits, jump short of the second jaws, stand on them shut until the stone has landed, over the pit to a 64 px islet, over the last pit as the second bat is low, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last pit is about 10 s into the route. A hero who does not cut the first bat dies at every start (0 of 300), so does one who runs on into the first jaws, one who jumps onto the second open and one who does not stop on them for the stone; one with no look at the second bat passes 111 (`Forest3NewRoomsTest.theTeethKillAHeroWhoLeavesOutAnyAnswer`) |
| Beats | bat-enemy@264, leg-hold@304, leg-hold@612, falling-stone@716, bat-enemy@899, yellowmob@1016 |
| Beat time | 15.02 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: jaws open again after 2 s, the stone lands once and is spent, the bats can be cut or waited out, and every pit is 48 px |
| Hints | none (forest-3 has none, D33) |
| Landmark | the two pairs of jaws on their islets |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bat flies lower and nearer (x 264-304, y 268 to 284), so that a hero who lands must cut it; the floor with the second jaws is 176 px long and the rock of the stone hangs over its end (the stone at x 716), because a stone that strikes ahead needs its lip and 116 px of lead; the second bat flies up and down (x 899, y 196-256) at the far lip of the last pit, so that its body has floor to fall on. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 320 and 1048 #975 (D271, D272): moved to x 25408 (1360 px wide, was 1168): pits and three stones (x 1112 to 1360) before the exit, three hops in a row beside the mob: 8 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D128, D167, D220, D228, D229, D271, D272 |

- `Room` (id 7581, `leaves` 10), `RoomStart` (id 7582) (8, 256), `RoomExit` (id 7583) x 1136-1152, y 256-304.
- Floors (ids 7566 to 7571) x 0-208, x 256-384, x 432-528, x 576-752, x 800-864 and x 912-1168, top y 304; the stone's rock (id 7577) x 688-752, y 0-100; walls (ids 7572, 7573).
- `LegHold` (ids 7574, 7576) x 304 and x 612; `Bat` (id 7575) x 264, y 268, `offPos` 2.5; `FallingStone` (`ahead`, id 7578) x 716, its zone x 600-732; `Bat` (id 7579) x 899, y 196-256; `YellowMob` (id 7580) x 1016, `offNeg` 2, `offPos` 2.
