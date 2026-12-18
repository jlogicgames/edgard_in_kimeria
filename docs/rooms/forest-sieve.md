# forest-sieve

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 10 of 14 (1312 px, 2 screens, x 0-1312) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | One jump with three answers: over a pit, past a vertical swarm in the air and short of a thorn root where a running jump lands; then root and beetle in one jump, a second pit and a last root. |
| Introduces | - |
| Develops | - |
| Combines | mosquito-swarm + proximity-thorn: the jump over the pit passes the swarm's column just past the lip, so it starts only while the swarm will be high, and it comes down in the root's zone, so a hero who runs on is on the root as it rises: go when the swarm says, stop where the root says, and the hop over the root must also clear the beetle waiting behind it |
| Repeats | beetle, proximity-thorn, mosquito-swarm |
| Mastered route | 10.45 s from the entrance (`ForestSieveTest.sieveIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 17.47 s from any of them, and 10.85 to 17.47 s with the longer-warnings assist, the waits for the swarms included; 13.12 and 13.52 s from the first frame): walk to the pit, take off a step early while the swarm will be high, land short of the three roots, let them rise, leap them and the beetle at once, jump the second pit and the three roots behind it in one leap, stand short of the low swarm and jump it as it comes, jump the false honey fungus; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the false honey fungus, 11.88 s into the route at once and 16.22 s at the latest start (`ForestSieveTest.aDeathAtTheNewDangersIsPinned`), at the low swarm 10.65 to 12.78 s, at the three roots behind the second pit 8.33 to 10.33 s; a hero who leaves any of these three answers out dies there at every start, with and without the longer-warnings assist, the swarm flying as shipped (0 of 300, `aDangerLeftOutIsNotWalkedThrough`); a hero who takes off with no look at the swarm passes 76 of 300 starts, one who runs on at the landing none (`ForestSieveTest.theSieveKillsAHeroWhoLeavesOutAnyAnswer`). The fungus kills after the 15 s at which D105 asks for a split only from a late start (11.88 s at once): the extra seconds are the waits for the two swarms, which a player who comes at once does not spend, and a room split off there would hold two beats, under the three of D105 |
| Beats | mosquito-swarm@316, proximity-thorn@384, beetle@428, proximity-thorn@672, mosquito-swarm@936, false-honey-fungus@1124 |
| Beat time | 10.45 (`ForestSieveTest`) |
| Jumps | 5 (`ForestSieveTest`) |
| Jump chain | 2 beside mosquito-swarm (`ForestSieveTest`) |
| First meeting | none required: nothing is introduced; the swarm, the root and the beetle are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the swarm leaves a way under it open at every phase (checked at load), the beetle is outrun or jumped, and no pit is wider than 48 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the cloud climbing and sinking over the landing |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the swarm climbs and sinks 12 px past the pit's lip (x 316, y 176 to 240) and not over the pit at x 280, because the load check wants a floor under a swarm's whole sweep: the jump over the pit still has to pass its column; the beetle (x 396 to 428) waits behind the root and is jumped with it, instead of stepped back from: touched or stomped it bursts. A hero who ran blind passed 2 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6163 to 6166). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): each root became three, 16 px apart, cleared in one leap (x 384 to 416 and 672 to 704; the old roots moved from x 368 to 416 and from 656 to 704 so that the groups end where the old roots did, with `zoneLeft` 80); the room grows 384 px before the exit, with a low swarm (it flies 22 px over the floor, 48 px to the right and back, so it cannot be gone under and is jumped as it comes, D303) at x 936 and a false honey fungus at x 1124 (`zoneLeft` 88). Ordered: roots at 384/400 and 672/688 of the old room, a low swarm and a false fungus on new stretches of 192 px each. The second tree (ids 6165, 6166, x 384) gave way to one at x 372 (crown-broad): the moon stands behind every crown further into the longer room at some camera and the room's `backdropx` moved from 10176 to 9408 to keep the wind glints of the last view (`WindRoomsTest`). Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D72, D100, D105, D151, D167, D303 |

- `Room` (id 6167), `RoomStart` (id 6168) (8, 208), `RoomExit` (id 6169) x 1280-1296, y 256-304.
- Walls (ids 6154, 6155) x 0-16 and x 1296-1312; floors (ids 6156 to 6158) x 0-256, x 304-544 and x 592-1312; the pits x 256-304 and x 544-592 (48 px). The start terrace (ids 8835 to 8837) is 48 px high at x 16-48 and steps down at x 48 (y 272, 64 px wide) and x 112 (y 288, 96 px wide) to the floor at x 208, 48 px short of the first pit under the swarm (the review of #974: it stood alone at x 16-112 before, D220).
- `MosquitoSwarm` (id 6159) x 316, y 192 in the map, `isVertical`, `offPos` 4 (y 176 to 240); `ThornRoot` (ids 9696, 9697, 6160) x 384, 400 and 416, `zone` 80; `Beetle` (id 6161) x 428, `offNeg` 2; `ThornRoot` (ids 9698, 9699, 6162) x 672, 688 and 704, `zoneLeft` 80, `zoneRight` 88; `MosquitoSwarm` (id 9694) x 936, top y 282, `offPos` 3 (low, #1105); `FalseHoneyFungus` (id 9695) x 1124, `zoneLeft` 88, `zoneRight` 64.
