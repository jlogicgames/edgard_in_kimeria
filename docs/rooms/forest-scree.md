# forest-scree

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 4 of 14 (960 px, 1.5 screens, x 0-960: in the map's free stretch after `forest-hollow`, listed after `forest-fissure` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | pits |
| Purpose | Meet the stone that strikes ahead of a runner in a room of its own, stop short of its shards and let it fall, then stop again for a second one on the lip of a pit, run the two rotten logs over the pit without a stop, jump a thorn root and beat the yellow mob. |
| Introduces | - |
| Develops | falling-stone: the stone strikes ahead of a runner (D229), so the hero stops short of the shards and lets it land before he walks on, and the second one lands on the pit's lip, where the logs behind it must be run without a stop: stop, and then do not |
| Combines | - |
| Repeats | crumble-support, proximity-thorn, yellowmob |
| Mastered route | 9.47 s from the entrance (`Forest2NewRoomsTest.screeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 9.97 s from any of them, and 9.88 to 10.38 s with the longer-warnings assist): walk up to the first stone's shards, stand until it has landed, hop up the 16 px bump in front of the second one's shards and stand, run the two rotten logs, jump the thorn root, beat the yellow mob; far under the 20 s of D19. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the yellow mob, about 9 s into the route; a hero who runs on under either stone dies at every start (0 of 300 pass, `Forest2NewRoomsTest.screesStonesStrikeAheadOfARunner`); a log gives way 0.5 s after it is stepped on, so a hero who stops on it falls into the pit and the room starts again |
| Beats | falling-stone@288, falling-stone@424, crumble-support@504, proximity-thorn@760, yellowmob@872 |
| Beat time | 9.47 (`Forest2NewRoomsTest`) |
| Jumps | 5 (`Forest2NewRoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced here, the stone is a known element (`forest-0-stone`) and what it does ahead of a runner is its develop. The first stone (x 288) lies 280 px from the entrance and its shards are in view from it; the hero reaches its zone (x 172) after 116 px of walking, with nothing else lethal within 96 px of it |
| Optional | none; no coin and no page (the rooms of [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) hold none, the author, 2026-12-11) |
| D26 | the exit is reachable: the stones land on their columns and are spent, nothing in the room closes the way, and a hero who falls with a log or off the pit starts the room again (no pickup is lost) |
| Hints | none (forest-2 has none, D33) |
| Landmark | the two rotten logs over the dark pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: 9.5 s, not about 8 s; the stones hang from rock blocks of 100 and 120 px (`Collisions` ids 6105, 6106) instead of the room top (at y 100 and 120 the stone's outline clears the active tier's 0.28, at the room top it read 0.221 to 0.249 against the soil, `validateContrast`), with zones 132 and 124 px wide, 116 and 108 px ahead of the column so that an even run is hit at every start; the logs are 32 px wide, 48 to 56 px apart. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6113 to 6116) keep the crowns clear of the rocks and the moon. |
| Decisions | D72, D105, D167, D194, D229 |

- `Room` (id 6117, `leaves` 10), `RoomStart` (id 6118) (8, 256), `RoomExit` (id 6119) x 928-944, y 256-304.
- Walls (ids 6100, 6101) x 0-16 and x 944-960, y 0-304; floor (id 6102) x 0-400, the bump (id 6103) x 400-448 up to y 288, floor (id 6104) x 672-960; the pit x 448-672 is 224 px wide.
- `FallingStone` (id 6107) x 288, y 116 in the map (lip top y 100), `ahead`, zone x 172-304, y 128-304, under the rock block (`Collisions` id 6105, x 272-336, y 0-100); `FallingStone` (id 6108) x 424, y 136 in the map (lip top y 120), `ahead`, zone x 316-440, under the rock block (id 6106, x 400-464, y 0-120), landing on the bump (a 168 px drop); its shards end at the lip.
- `FallingPlatform` skin `log` (ids 6109, 6110) x 504 and x 584, y 304 in the map (top y 288), 32 px wide.
- `ThornRoot` (id 6111) x 760, y 296 in the map; `YellowMob` (id 6112) x 872, y 288 in the map, `offPos` 1.
