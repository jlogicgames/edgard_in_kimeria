# forest-wolfrun

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 14 of 17 (1040 px, 1.6 screens, x 0-1040) |
| Role | combination |
| Shape | rise, four steps of 16 px up to the exit, 64 px over the floor (the third tread 16 px wide, the hero hops from the second onto the fourth) |
| Jumps | 5 (`Forest3NewRoomsTest`) |
| Jump chain | 5 beside falling-stone (`Forest3NewRoomsTest`) |
| Purpose | The wolf makes him run and the magpie punishes the run: fight the wolf standing. Then a pit with a stone on the near lip and a cone on the far one: two stops. |
| Introduces | - |
| Develops | - |
| Combines | wolf + magpie: a hero who runs from the wolf runs into the cone, one who stands to fight gives the bird nothing to throw at; falling-stone + magpie: the stop for the stone is at the lip, and the cone asks for another one there |
| Repeats | crumble-support, proximity-thorn |
| Mastered route | 13.22 s from the entrance (was 11.62 s before #975; slowest start 16.17 s (19.70 s with the longer-warnings assist)) (`Forest3NewRoomsTest.wolfrunIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.58 s from any of them, and 13.45 to 19.10 s with the longer-warnings assist): stand for the wolf, jump its lunge and strike it in its recovery, stop short of the stone, stop for the cone, jump the pit, stop again, jump the thorn root; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the thorn root is about 10 s into the route. A hero who runs on past the wolf dies at every start (0 of 300), so does one who does not stop for the stone and one who does not stop for the cone at the pit (`Forest3NewRoomsTest.theWolfrunKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | magpie@312, wolf@400, falling-stone@664, proximity-thorn@816 |
| Beat time | 13.22 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | the two rotten logs and the perch behind them; no coin and no page |
| D26 | the exit is reachable: the floor runs under the logs and the perch to the pit, so nothing is lost with the logs, which stay fallen on the healer's return; the perch can be jumped onto from the floor; the pit is 64 px; the stone lands once; a magpie throws at a moving hero only |
| Hints | none (forest-3 has none, D33) |
| Landmark | two dead trees, a magpie on each |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1040 px instead of 1200 and its objects lie up to 148 px further left, the cut being empty walks; the rotten support is two logs of 32 px, the one size the game has. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 176 and 924; between them the birds, the logs and the rock leave no place #975 (D271, D272): in place: four 16 px steps replace the flat stretch before the exit, the thorn root moved from x 850 to 816 and the second magpie went (it stood in 7 of 16 rooms, #975): 5 jumps, a chain of 5 beside the stone; the added stretch is +1.85 s only, the room sits at the 20 s cap. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D26, D72, D105, D158, D167, D220, D228, D229, D240, D271, D272 |

- `Room` (id 7630, `leaves` 10), `RoomStart` (id 7631) (8, 256), `RoomExit` (id 7632) x 1008-1024, y 256-304.
- Floors (ids 7615, 7616) x 0-688 and x 752-1040, top y 304; the perch (id 7624), a one-way platform x 496-592, top y 240; the stone's rock (id 7625) x 640-704, y 0-100; walls (ids 7617, 7618).
- `Magpie` (id 7619) x 312, `trunk=left` on the snag (id 7620) x 280; `Wolf` (id 7621) x 400, `offNeg` 5, `offPos` 5; `FallingPlatform` (`skin=log`, ids 7622, 7623) x 416 and x 448, top y 240; `FallingStone` (`ahead`, id 7626) x 664, its zone x 548-680; `Magpie` (id 7627) x 776, `trunk=right` on the snag (id 7628) x 824; `ThornRoot` (id 7629) x 850, `zone` 64.
