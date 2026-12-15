# forest-sieve

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 10 of 14 (928 px, 1.45 screens, x 0-928: in the map's free stretch, listed after `forest-canopy` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | One jump with three answers: over a pit, past a vertical swarm in the air and short of a thorn root where a running jump lands; then root and beetle in one jump, a second pit and a last root. |
| Introduces | - |
| Develops | - |
| Combines | mosquito-swarm + proximity-thorn: the jump over the pit passes the swarm's column just past the lip, so it starts only while the swarm will be high, and it comes down in the root's zone, so a hero who runs on is on the root as it rises: go when the swarm says, stop where the root says, and the hop over the root must also clear the beetle waiting behind it |
| Repeats | beetle |
| Mastered route | 7.33 s from the entrance (`Forest2NewRoomsTest.sieveIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 12.02 s from any of them, and 7.73 to 12.42 s with the longer-warnings assist, the wait for the swarm included): walk to the pit, take off a step early while the swarm will be high, land short of the root, let it rise, jump it and the beetle at once, jump the second pit and the last root; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the last root, about 5.5 s into the route; a hero who takes off with no look at the swarm passes 76 of 300 starts, one who runs on at the landing none (`Forest2NewRoomsTest.theSieveKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@316, proximity-thorn@368, beetle@428, proximity-thorn@656 |
| Beat time | 7.33 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside mosquito-swarm (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the swarm, the root and the beetle are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the swarm leaves a way under it open at every phase (checked at load), the beetle is outrun or jumped, and no pit is wider than 48 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the cloud climbing and sinking over the landing |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the swarm climbs and sinks 12 px past the pit's lip (x 316, y 176 to 240) and not over the pit at x 280, because the load check wants a floor under a swarm's whole sweep: the jump over the pit still has to pass its column; the beetle (x 396 to 428) waits behind the root and is jumped with it, instead of stepped back from: touched or stomped it bursts. A hero who ran blind passed 2 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6163 to 6166). |
| Decisions | D72, D100, D105, D151, D167 |

- `Room` (id 6167, `leaves` 10), `RoomStart` (id 6168) (8, 256), `RoomExit` (id 6169) x 896-912, y 256-304.
- Walls (ids 6154, 6155) x 0-16 and x 912-928; floors (ids 6156 to 6158) x 0-256, x 304-544 and x 592-928; the pits x 256-304 and x 544-592 (48 px). The start terrace (ids 8835 to 8837) is 48 px high at x 16-48 and steps down at x 48 (y 272, 64 px wide) and x 112 (y 288, 96 px wide) to the floor at x 208, 48 px short of the first pit under the swarm (the review of #974: it stood alone at x 16-112 before, D220).
- `MosquitoSwarm` (id 6159) x 316, y 192 in the map, `isVertical`, `offPos` 4 (y 176 to 240); `ThornRoot` (id 6160) x 368, `zone` 64; `Beetle` (id 6161) x 428, `offNeg` 2; `ThornRoot` (id 6162) x 656, `zoneLeft` 64, `zoneRight` 88.
