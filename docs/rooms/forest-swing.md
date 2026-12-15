# forest-swing

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 13 of 14 (832 px, 1.3 screens, x 0-832: in the map's free stretch after `forest-fissure`, listed after `forest-gate` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | A platform that carries the hero into trouble: under the vine as it swings low, then to an islet as the hive rains. Walk against it, pass behind the vine, land on the islet's edge. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the platform's 7.68 s ride and the vine's 3.85 s swing keep step, so a hero carried along standing is always under the vine as it passes its low point and has to walk against the platform until it has swung away, and the hive over the islet keeps the same step, so a jump straight on comes down in the rain |
| Repeats | hanging-hive, proximity-thorn |
| Mastered route | 8.00 s from the entrance (8.35 s before #974, which took the leap off the islet at once) (`Forest2NewRoomsTest.swingIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 15.70 s from any of them, the wait for the platform included, the same with the longer-warnings assist): jump on the platform's near end as it sets off, walk against it, run through as the vine swings away, jump to the islet's edge, wait there for the calm and leap on at once, held to the far floor (the take-off stands within 32 px of the landing, so the two jumps are one chain beside the hive, D271), jump the last root; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the last root, about 7.5 s into the route; a hero who rides the platform standing passes none of 300 starts, one who jumps on through the rain none (`Forest2NewRoomsTest.theSwingKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | running-platform@240, thorn-vine@394, hanging-hive@544, proximity-thorn@712 |
| Beat time | 8.00 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside hanging-hive (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; all four are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the platform, the vine and the hive repeat for ever, and the platform comes back to the near bank |
| Hints | none (forest-2 has none, D33) |
| Landmark | the vine under its rock over the wide pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: the hive hangs from a snag, because a whole trunk there crosses the moon and fails the decor contrast; the floor after the islet is 128 px shorter, for a short finish. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162). |
| Decisions | D72, D90, D105, D167 |

- `Room` (id 6448, `leaves` 10), `RoomStart` (id 6449) (8, 256), `RoomExit` (id 6450) x 800-816, y 256-304.
- Floors x 0-224, 512-576 (the islet) and 624-832, all at y 304, with the start terrace stepping down 48 px in three 16 px steps (D272; `RoomStart` y 208): x 16-48 at y 256, x 48-112 at y 272 and x 112-176 at y 288, so the last step comes down 48 px short of where the running platform is boarded over the pit (the review of #974: it stood alone at x 16-112 before, D220); the vine's rock (id 6438) x 368-432, y 0-192.
- `Escalator` (id 6439) x 240, y 272, 64 px wide, `offPos` 6 (its left edge runs to x 432); `ThornVine` (id 6440) x 394, y 204, `amplitude` 50, `period` 3.85, `phase` 3.44, `tether` 12; `HangingHive` (id 6441) x 544, y 150, `period` 3.85, `phase` 3.68, `curtain` 1.6; `ThornRoot` (id 6442) x 712, `zone` 88.
