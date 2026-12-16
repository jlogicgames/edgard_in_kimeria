# forest-verge

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 14 of 14 (928 px, 1.45 screens, x 0-928: at the map's end, last in the `Rooms` list, which sets the play order; its `Checkpoint` ends the level) |
| Role | challenge |
| Shape | bumps, the entrance mound steps down again in 16 px, six steps in the ground (D272) |
| Purpose | One place to wait for a lance root, under a stone that strikes ahead and at the end of a swarm's line: draw the stone first, hop the swarm, wait, cross. Then a mob and a second stone past the last pit. |
| Introduces | - |
| Develops | - |
| Combines | clocked-column + falling-stone: the only floor to wait for the root on is where the stone falls, and the swarm crawls along all the floor before it, so the hero draws the stone from outside the swarm's line, hops the swarm into the place the stone has left free, and crosses in the root's calm |
| Repeats | mosquito-swarm, yellowmob |
| Mastered route | 10.67 s from the entrance (10.57 s before the step down of D272; `Forest2NewRoomsTest.vergeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 14.25 s from any of them, and 11.50 to 15.08 s with the longer-warnings assist, the waits for the swarm and the root included): up the two steps of the entrance (16 px, then 32 px, #974), step into the stone's zone and back, hop the swarm, cross in the calm, jump the pit, cut the mob, draw the second stone from the lip, jump the last pit; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the second stone, about 8.8 s into the route; a hero who does not draw the first stone and runs on passes none of 300 starts, one who does not hop the swarm none, one with no look at the root 76, one who does not draw the second stone none (`Forest2NewRoomsTest.theVergeKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@172, falling-stone@276, clocked-column@296, yellowmob@600, falling-stone@786 |
| Beat time | 10.67 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside mosquito-swarm (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; all four are known |
| Optional | the decoy portal (`DecoyPortal`, x 832-864, y 192-240) on a new one-way ledge (x 816-880, top y 240) at the end of the room, after its last stone and before the Checkpoint (x 896), reached by one jump from the floor; it takes a hero to the side room `forest-verge-den` (a coin, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). The hero who comes back, by the cave's exit, by its return portal or by Continue, stands on the floor by the Checkpoint (`DecoyStart` (856, 256), his body x 873-887, 9 px from the portal above him on the left and 9 px from the Checkpoint) and the room is as it was. Until [#1010](https://github.com/jlogicgames/edgard_in_kimeria/issues/1010) the point was x 908, inside the right wall |
| D26 | the exit is reachable: both stones fall once and stay down, the swarm and the root repeat for ever, and no pit is wider than 64 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the two rocks with a stone under each, over the first wait and over the last pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: the lance root stands 20 px past the stone and not 62, so there is one place to wait and no safe floor between; its clock (2.8 s, a jet of 1.2 s) keeps step with the swarm's 5.6 s; the swarm crawls nearer the stone; the last floor is 240 px shorter. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). #974 (D271): two steps in the entrance stretch, before the swarm and the first stone, the hero's third and fourth required jumps (the pits give the first two), the last two in a row with the swarm (x 172, within 96 px of the second step) beside them; the room stays 928 px and nothing in the swarm's, the stone's or the root's ground moved. One tree (D162) and a snag: a crown in the middle of the room crosses the moon and fails the decor contrast. |
| Decisions | D72, D105, D151, D167, D229, D243 |

- `Room` (id 6468, `leaves` 10), `RoomStart` (id 6469) (8, 256); in `SpawnPoints` the level's end, a `Checkpoint` (id 6464) x 896-912, y 256-304.
- Floors x 0-352, 512-688 and 752-928 at y 304, the two entrance steps (x 64-96 up to y 288, 16 px, and x 96-128 up to y 272, 32 px, then x 128-144 down to y 288 again, D272) and the step x 416-512 at y 288; the pits x 352-416 and 688-752 (64 px); the stones' rocks (ids 6457, 6458) x 256-320 and 768-832, y 0-100.
- `MosquitoSwarm` (id 6459) x 172, y 286, `offPos` 4.375; `FallingStone` (`ahead`, id 6460) x 276, its zone x 156-292; `LanceRoot` (id 6461) x 296, `period` 2.8, `jet` 1.2; `YellowMob` (id 6462) x 600, `offPos` 1; `FallingStone` (`ahead`, id 6463) x 786, its zone x 666-802.
