# forest-scree

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 4 of 14 (1056 px, 1.65 screens, x 0-1056) |
| Role | variation |
| Shape | pits |
| Purpose | Meet the stone that strikes ahead of a runner in a room of its own, stop short of its shards and let it fall, then stop again for a second one on the lip of a pit, run the two rotten logs over the pit without a stop, jump a thorn root and beat the yellow mob. |
| Introduces | - |
| Develops | falling-stone: the stone strikes ahead of a runner (D229), so the hero stops short of the shards and lets it land before he walks on, and the second one lands on the pit's lip, where the logs behind it must be run without a stop: stop, and then do not |
| Combines | - |
| Repeats | crumble-support, proximity-thorn, yellowmob, honey-fungus |
| Mastered route | 10.25 s from the entrance (`ForestScreeTest.screeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 10.75 s from any of them, and 10.67 to 11.17 s with the longer-warnings assist): leap the three thorn roots by the entrance, walk up to the first stone's shards, stand until it has landed, hop up the 16 px bump in front of the second one's shards and stand, run the two rotten logs, leap the three thorn roots before the mob, beat the yellow mob; far under the 20 s of D19. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the yellow mob, about 10 s into the route; a hero who walks on at either group of thorn roots dies there at every start, with and without the longer-warnings assist (0 of 300 pass, `ForestScreeTest.aDangerLeftOutIsNotWalkedThrough`), 0.75 s in at the first and 8.43 s in at the second (`aDeathAtTheNewDangersIsPinned`); a hero who runs on under either stone dies at every start (0 of 300 pass, `ForestScreeTest.screesStonesStrikeAheadOfARunner`); a log gives way 0.5 s after it is stepped on, so a hero who stops on it falls into the pit and the room starts again |
| Beats | proximity-thorn@128, falling-stone@384, falling-stone@520, crumble-support@600, proximity-thorn@856, yellowmob@968 |
| Beat time | 10.25 (`ForestScreeTest`) |
| Jumps | 6 (`ForestScreeTest`) |
| Jump chain | 3 beside falling-stone (`ForestScreeTest`) |
| First meeting | none required: nothing is introduced here, the stone is a known element (`forest-0-stone`) and what it does ahead of a runner is its develop. The first stone (x 384) lies 376 px from the entrance and its shards are in view from it; the hero reaches its zone (x 268) 92 px after the thorn roots at the entrance (x 128-176), which he has leapt, with nothing else lethal within 96 px of it |
| Optional | none; no coin and no page (the rooms of [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) hold none, the author, 2026-12-11) |
| D26 | the exit is reachable: the stones land on their columns and are spent, nothing in the room closes the way, and a hero who falls with a log or off the pit starts the room again (no pickup is lost) |
| Hints | none (forest-2 has none, D33) |
| Landmark | the two rotten logs over the dark pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: 9.5 s, not about 8 s; the stones hang from rock blocks of 100 and 120 px (`Collisions` ids 6105, 6106) instead of the room top (at y 100 and 120 the stone's outline clears the active tier's 0.28, at the room top it read 0.221 to 0.249 against the soil, `validateContrast`), with zones 132 and 124 px wide, 116 and 108 px ahead of the column so that an even run is hit at every start; the logs are 32 px wide, 48 to 56 px apart. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6113 to 6116) keep the crowns clear of the rocks and the moon. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): the room grows 96 px at its entrance, where three thorn roots stand 16 px apart and are cleared in one leap: two were ordered for this room (x 190 and 206 in the old room), the third is the root ordered for `forest-roost`, which has no place for it (its beetle's first meeting needs 96 px free of other lethal objects, and a root further left lets its zone reach the entrance). Two roots stand beside the old one before the yellow mob, three in one leap. Every zone reaches 80 px or more to the left, so a hero who walks on is hit with the longer-warnings assist too. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D72, D105, D167, D194, D229, D303 |

- `Room` (id 6117), `RoomStart` (id 6118) (8, 256), `RoomExit` (id 6119) x 1024-1040, y 256-304.
- Walls (ids 6100, 6101) x 0-16 and x 1040-1056, y 0-304; floor (id 6102) x 0-496, the bump (id 6103) x 496-544 up to y 288, floor (id 6104) x 768-1056; the pit x 544-768 is 224 px wide.
- `ThornRoot` (ids 9694 to 9696) x 128, 144 and 160, `zoneLeft` 80, `zoneRight` 64 (#1105).
- `FallingStone` (id 6107) x 384, y 116 in the map (lip top y 100), `ahead`, zone x 268-400, y 128-304, under the rock block (`Collisions` id 6105, x 368-432, y 0-100); `FallingStone` (id 6108) x 520, y 136 in the map (lip top y 120), `ahead`, zone x 412-536, under the rock block (id 6106, x 496-560, y 0-120), landing on the bump (a 168 px drop); its shards end at the lip.
- `FallingPlatform` skin `log` (ids 6109, 6110) x 600 and x 680, y 304 in the map (top y 288), 32 px wide.
- `ThornRoot` (id 6111) x 856, y 296 in the map, `zone` 88, and (ids 9697, 9698) x 872 and 888, `zoneLeft` 88, `zoneRight` 64 (#1105); `YellowMob` (id 6112) x 968, y 288 in the map, `offPos` 1.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 9701 x 384, floor line y 304.
