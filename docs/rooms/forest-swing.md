# forest-swing

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 13 of 14 (1024 px, 1.6 screens, x 0-1024) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | A platform that carries the hero into trouble: under the vine as it swings low, then to an islet as the hive rains. Walk against it, pass behind the vine, land on the islet's edge. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the platform's 7.68 s ride and the vine's 3.85 s swing keep step, so a hero carried along standing is always under the vine as it passes its low point and has to walk against the platform until it has swung away, and the hive over the islet keeps the same step, so a jump straight on comes down in the rain |
| Repeats | hanging-hive, proximity-thorn, mosquito-swarm, honey-fungus |
| Mastered route | 9.63 s from the entrance (8.00 s before [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105), 8.35 s before #974, which took the leap off the islet at once) (`ForestSwingTest.swingIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 19.82 s from any of them, the waits for the platform and the swarm included, the same with the longer-warnings assist; 18.70 s from the first frame): jump on the platform's near end as it sets off, walk against it, run through as the vine swings away, jump to the islet's edge, wait there for the calm and leap on at once, held to the far floor (the take-off stands within 32 px of the landing, so the two jumps are one chain beside the hive, D271), leap the two thorn roots, stand short of the low swarm and jump it as it comes; under the 20 s of D19, by 0.18 s |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the low swarm, 15.27 s into the route at once and 16.30 s at the latest start, at the two roots 13.87 and 14.90 s (`ForestSwingTest.aDeathAtTheNewDangersIsPinned`); a hero who leaves either answer out dies there at every start, with and without the longer-warnings assist, the swarm flying as shipped (0 of 300, `aDangerLeftOutIsNotWalkedThrough`); a hero who rides the platform standing passes none of 300 starts, one who jumps on through the rain none (`ForestSwingTest.theSwingKillsAHeroWhoLeavesOutAnyAnswer`). The two late deaths come after the 15 s at which D105 asks for a split: the room cannot be split (the hive's calm and the platform are one pass), and the wait for the platform, up to 10 s of it, comes before the roots |
| Beats | running-platform@240, thorn-vine@394, hanging-hive@544, proximity-thorn@712, mosquito-swarm@872 |
| Beat time | 9.63 (`ForestSwingTest`) |
| Jumps | 4 (`ForestSwingTest`) |
| Jump chain | 2 beside hanging-hive (`ForestSwingTest`) |
| First meeting | none required: nothing is introduced; all four are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the platform, the vine and the hive repeat for ever, and the platform comes back to the near bank |
| Hints | none (forest-2 has none, D33) |
| Landmark | the vine under its rock over the wide pit |
| Status | **The book's chapter opens here** (wolves' spread, [D318](../DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)): on entering the room (`tale=chapter` on its `Room` object) once per New Game; it changes no `Role`, `Beats` or time. new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: the hive hangs from a snag, because a whole trunk there crosses the moon and fails the decor contrast; the floor after the islet is 128 px shorter, for a short finish. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): a second thorn root beside the old one (x 728, `zoneLeft` 88; ordered at 696, where its zone would reach over the pit before it), and the room grows 192 px before the exit, with a low swarm (it flies 22 px over the floor, 48 px to the right and back, so it cannot be gone under and is jumped as it comes, D303) at x 872. The swarm that rises and sinks, also ordered here, stands in `forest-hollow` as a low swarm after its knot: here the slowest start took 21.27 s with it, and neither neighbour has the time (`forest-gate` 17.10 s, `forest-verge` 18.37 s, both with the assist). The trees (ids 6444 to 6447) were replaced by two that keep clear of the moon in the longer room: crown-broad at x 208 and crown-round, mirrored, at x 896. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D72, D90, D105, D167, D303 |

- `Room` (id 6448), `RoomStart` (id 6449) (8, 208), `RoomExit` (id 6450) x 992-1008, y 256-304.
- Floors x 0-224, 512-576 (the islet) and 624-1024, all at y 304, with the start terrace stepping down 48 px in three 16 px steps (D272; `RoomStart` y 208): x 16-48 at y 256, x 48-112 at y 272 and x 112-176 at y 288, so the last step comes down 48 px short of where the running platform is boarded over the pit (the review of #974: it stood alone at x 16-112 before, D220); the vine's rock (id 6438) x 368-432, y 0-192.
- `Escalator` (id 6439) x 240, y 272, 64 px wide, `offPos` 6 (its left edge runs to x 432); `ThornVine` (id 6440) x 394, y 204, `amplitude` 50, `period` 3.85, `phase` 3.44, `tether` 12; `HangingHive` (id 6441) x 544, y 150, `period` 3.85, `phase` 3.68, `curtain` 1.6; `ThornRoot` (id 6442) x 712, `zone` 88, and (id 9694) x 728, `zoneLeft` 88, `zoneRight` 64; `MosquitoSwarm` (id 9695) x 872, top y 282, `offPos` 3 (low; #1105).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 9702 x 784, floor line y 304.
