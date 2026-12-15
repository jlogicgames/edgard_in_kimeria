# forest-ditch

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 6 of 14 (880 px, 1.4 screens, x 0-880: in the map's free stretch, listed after `forest-roost` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | pits |
| Purpose | Stand still on a ledge before a leg-hold while the snail across the pit spits exactly there, hop the gob on the spot, cross the shut jaws and the wide pit behind them, and take the last pit while the bat flies high. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + snail: the jaws lie on the lip of an 80 px pit, so no jump clears both and they are waited out standing, and the snail on the far lip sees the hero as he lands and its gob comes as the jaws shut, so standing still kills him and jumping forward too soon drops him into the pit |
| Repeats | bat-enemy |
| Mastered route | 8.40 s from the entrance (`Forest2NewRoomsTest.ditchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 10.50 s from any of them, and 8.82 to 10.92 s with the longer-warnings assist, the wait for the bat included): jump the first pit, stand short of the jaws, hop the gob on the spot, walk over the shut jaws, jump the wide pit, kill the snail with the sword or a stomp, stand at the last pit until the bat is high and jump it; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the bat, about 7 s into the route; a hero who does not hop the gob dies at every start (0 of 300 pass), so does one who does not wait for the jaws or jumps them from within 48 px, and one who never looks at the bat passes 92 (`Forest2NewRoomsTest.theDitchKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | leg-hold@364, snail@484, bat-enemy@676 |
| Beat time | 8.40 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside snail (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the leg-hold (`forest-entry`), the snail and the bat are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the jaws stay shut for 2 s and are walked over, the snail and the bat never hold a place, the entrance is out of the snail's sight, and the widest pit is 80 px from a lip 16 px lower, jumped by a run of 108 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the jaws and the snail's line over a row of pits |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the leg-hold lies at x 364, on the lip, the pit behind it is 80 px and the snail's floor 16 px higher, so that the jaws cannot simply be jumped; the snail stands still at x 484, facing the hero; the bat flies at x 676 (y 152 to 216), 12 of its 16 px over the last pit and the rest over the lip, because a monster that dies over a pit leaves no body spot (`validateContrast`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6129 to 6132). |
| Decisions | D72, D105, D106, D128, D167 |

- `Room` (id 6133, `leaves` 10), `RoomStart` (id 6134) (8, 256), `RoomExit` (id 6135) x 848-864, y 256-304.
- Walls (ids 6120, 6121) x 0-16 and x 864-880; floors (ids 6122 to 6125) x 0-208, x 256-400, x 480-640 (top y 288) and x 688-880; the pits are x 208-256 and 640-688 (48 px) and x 400-480 (80 px).
- `LegHold` (id 6126) x 364, y 304 in the map; `Snail` (id 6127) x 484, y 288 in the map, standing (no range), its line from about x 258; `Bat` (id 6128) x 676, y 168 in the map, vertical, `offPos` 4 (y 152 to 216).
