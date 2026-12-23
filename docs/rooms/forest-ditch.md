# forest-ditch

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 6 of 14 (912 px, 1.4 screens, x 0-912) |
| Role | combination |
| Shape | pits |
| Purpose | Stand still on a ledge before a leg-hold while the snail across the pit spits exactly there, hop the gob on the spot, cross the shut jaws and the wide pit behind them, and take the last pit while the bat flies high. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + snail: the jaws lie on the lip of an 80 px pit, so no jump clears both and they are waited out standing, and the snail on the far lip sees the hero as he lands and its gob comes as the jaws shut, so standing still kills him and jumping forward too soon drops him into the pit |
| Repeats | bat-enemy, proximity-thorn, honey-fungus |
| Mastered route | 9.47 s from the entrance (`ForestDitchTest.ditchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 11.57 s from any of them, and 9.88 to 11.98 s with the longer-warnings assist, the wait for the bat included): leap the two thorn roots, jump the first pit, stand short of the jaws, hop the gob on the spot, walk over the shut jaws, jump the wide pit, kill the snail with the sword or a stomp, stand at the last pit until the bat is high and jump it, leap the two tufts before the exit; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the two tufts before the exit, 8.67 s into the route at once and 10.75 s at the latest start (`ForestDitchTest.aDeathAtTheNewDangersIsPinned`); the roots at the entrance cost 0.68 s; a hero who walks on at either group dies there at every start, with and without the longer-warnings assist (0 of 300, `aDangerLeftOutIsNotWalkedThrough`); a hero who does not hop the gob dies at every start (0 of 300 pass), so does one who does not wait for the jaws or jumps them from within 48 px, and one who never looks at the bat passes 92 (`ForestDitchTest.theDitchKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | proximity-thorn@120, leg-hold@396, snail@516, bat-enemy@708, proximity-thorn@800 |
| Beat time | 9.47 (`ForestDitchTest`) |
| Jumps | 6 (`ForestDitchTest`) |
| Jump chain | 2 beside snail (`ForestDitchTest`) |
| First meeting | none required: nothing is introduced; the leg-hold (`forest-entry`), the snail and the bat are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the jaws stay shut for 2 s and are walked over, the snail and the bat never hold a place, the entrance is out of the snail's sight, and the widest pit is 80 px from a lip 16 px lower, jumped by a run of 108 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the jaws and the snail's line over a row of pits |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the leg-hold lies at x 364, on the lip, the pit behind it is 80 px and the snail's floor 16 px higher, so that the jaws cannot simply be jumped; the snail stands still at x 484, facing the hero; the bat flies at x 676 (y 152 to 216), 12 of its 16 px over the last pit and the rest over the lip, because a monster that dies over a pit leaves no body spot (`validateContrast`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6129 to 6132). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): the room grows 32 px at its entrance, where two thorn roots stand (x 120 and 136, ordered at 110 and 126 in the old room), and two thorn tufts stand on the last floor (x 800 and 816; ordered at 756 and 772 in the old room, but there their zone reached over the bat's pit and a hero who comes down from the jump over it could not answer them). Every zone reaches 80 px to the left, so a hero who walks on is hit with the longer-warnings assist too. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D72, D105, D106, D128, D167, D303 |

- `Room` (id 6133), `RoomStart` (id 6134) (8, 256), `RoomExit` (id 6135) x 880-896, y 256-304.
- Walls (ids 6120, 6121) x 0-16 and x 896-912; floors (ids 6122 to 6125) x 0-240, x 288-432, x 512-672 (top y 288) and x 720-912; the pits are x 240-288 and 672-720 (48 px) and x 432-512 (80 px).
- `ThornRoot` (ids 9694, 9695) x 120 and 136, `zoneLeft` 80, `zoneRight` 64; `ThornTuft` (ids 9696, 9697) x 800 and 816, `zoneLeft` 80, `zoneRight` 64 (#1105).
- `LegHold` (id 6126) x 396, y 304 in the map; `Snail` (id 6127) x 516, y 288 in the map, standing (no range), its line from about x 290; `Bat` (id 6128) x 708, y 168 in the map, vertical, `offPos` 4 (y 152 to 216).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 9702 x 580, floor line y 288.
