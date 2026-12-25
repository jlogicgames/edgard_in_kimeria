# forest-wolfrun

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 14 of 16 (1200 px, 1.9 screens, x 0-1200) |
| Role | combination |
| Shape | rise, four steps of 16 px up to the exit, 64 px over the floor (the third tread 16 px wide, the hero hops from the second onto the fourth) |
| Jumps | 7 (`ForestWolfrunTest`) |
| Jump chain | 4 beside falling-stone (`ForestWolfrunTest`) |
| Purpose | The wolf makes him run and the magpie punishes the run: fight the wolf standing. Then a stone that strikes ahead on the near lip of a pit: stop for it. |
| Introduces | - |
| Develops | - |
| Combines | wolf + magpie: a hero who runs from the wolf runs into the cone, one who stands to fight gives the bird nothing to throw at |
| Repeats | crumble-support, proximity-thorn, mosquito-swarm, false-honey-fungus, honey-fungus |
| Mastered route | 13.78 s from the entrance (slowest start 16.15 s, 18.93 s with the longer-warnings assist) (`ForestWolfrunTest.wolfrunIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 13.78 to 16.15 s from them, and 14.37 to 18.93 s with the longer-warnings assist, the wait for the swarm included): go under the swarm as it rises, leap the three roots when no shadow lies behind them, stand for the wolf, jump its lunge and strike it in its recovery, stop short of the stone, jump the pit, the next three roots and the false fungus, standing wherever a shadow lies ahead; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the thorn root is about 10 s into the route. A hero who runs on past the wolf dies at every start (0 of 300), so does one who does not stop for the stone (`ForestWolfrunTest.theWolfrunKillsAHeroWhoLeavesOutAnyAnswer`). The roots behind the pit kill at 10.07 s on a run begun at once and at 11.60 s at the latest, the false fungus at 11.27 s and 12.80 s (`ForestWolfrunTest.theLateDeathsComeAtTheCardsTimes`), under the 15 s at which D105 asks for a split |
| Beats | mosquito-swarm@103, proximity-thorn@192, magpie@312, wolf@400, falling-stone@664, proximity-thorn@840, false-honey-fungus@976 |
| Beat time | 13.78 (`ForestWolfrunTest`) |
| First meeting | none required: nothing is introduced |
| Optional | the two rotten logs and the perch behind them; no coin and no page |
| D26 | the exit is reachable: the floor runs under the logs and the perch to the pit, so nothing is lost with the logs, which stay fallen on the healer's return; the perch can be jumped onto from the floor; the pit is 64 px; the stone lands once; a magpie throws at a moving hero only |
| Hints | none (forest-3 has none, D33) |
| Landmark | two dead trees, the magpie on the first |
| Status | **The book's chapter opens here** (owls' spread, [D318](../DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)): on entering the room (`tale=chapter` on its `Room` object) once per New Game; it changes no `Role`, `Beats` or time. new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1040 px instead of 1200 and its objects lie up to 148 px further left, the cut being empty walks; the rotten support is two logs of 32 px, the one size the game has. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 176 and 924; between them the birds, the logs and the rock leave no place #975 (D271, D272): in place: four 16 px steps replace the flat stretch before the exit, the thorn root moved from x 850 to 816 and the second magpie went (it stood in 7 of 16 rooms, #975): 5 jumps, a chain of 5 beside the stone; the added stretch is +1.85 s only, the room sits at the 20 s cap. Measured with scripted heroes, 1200 start moments, not played by a person. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): a swarm that rises and sinks at the entrance, three roots before the first magpie, two more beside the one behind the pit (three in one leap), and a false honey fungus before the stairs; the room grows 160 px (1040 to 1200), and the first crowned tree moved from x 176 to 252, where the middle camera sees it as well (`WindRoomsTest`). Magpie, wolf, logs and stone stand where they stood. The first roots stood at x 184 to 216 at first: a hero who leaped them while the wolf had just begun or was about to stop baying was bitten where he landed, and nothing told him (793 of 1200 starts passed without that knowledge). 16 px further from the wolf every start passes with no eye on the bay, in both settings of the assist. The second crowned tree stands at x 1096, where the last cameras of the longer room see it clear of the moon (D76). Measured with scripted heroes, not played by a person. |
| Decisions | D26, D72, D105, D158, D167, D220, D228, D229, D240, D271, D272, D302 |

- `Room` (id 7630), `RoomStart` (id 7631) (8, 256), `RoomExit` (id 7632) x 1168-1184, y 192-240, over the stair.
- Floors (ids 7615, 7616) x 0-688 and x 752-1104, top y 304; the stair (ids 9272-9275) x 1056-1184, tops y 288, 272, 256 and 240; the perch (id 7624), a one-way platform x 496-592, top y 240; the stone's rock (id 7625) x 640-704, y 0-100; walls (ids 7617, 7618).
- `Magpie` (id 7619) x 312, `trunk=left` on the snag (id 7620) x 280; `Wolf` (id 7621) x 400, `offNeg` 5, `offPos` 5; `FallingPlatform` (`skin=log`, ids 7622, 7623) x 416 and x 448, top y 240; `FallingStone` (`ahead`, id 7626) x 664, its zone x 548-680; the snag (id 7628) x 824, without a magpie since #975; `ThornRoot` (ids 10437 to 10439) x 168, 184 and 200, (ids 7629, 10440, 10441) x 816, 832 and 848, `zoneLeft` 80, `zoneRight` 64 (id 7629: `zone` 64); `MosquitoSwarm` (id 10443) x 92, its box between y 188 and y 282, up and down; `FalseHoneyFungus` (id 10442) x 964, `zoneLeft` 88, `zoneRight` 64.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 10450 x 264, floor line y 304.
