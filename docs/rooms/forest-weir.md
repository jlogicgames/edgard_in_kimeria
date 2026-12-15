# forest-weir

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 8 of 14 (880 px, 1.4 screens, x 0-880: in the map's free stretch, listed after `forest-hollow` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | ledges |
| Purpose | Stop for a stone that strikes ahead exactly where a low swarm crawls along the floor, so that the one who stands is stung and the one who hops on is struck; then beat a RedMob. |
| Introduces | - |
| Develops | - |
| Combines | mosquito-swarm + falling-stone: the whole ground on which the stone must be waited for is the swarm's line, which ends at the shards. The swarm asks for a hop forward, which lands under the stone, and the stone asks for a stop, which the swarm crawls on to. He waits out of its reach by the step, hops it as it turns back, and lets go of the jump short of the shards |
| Repeats | redmob |
| Mastered route | 8.40 s from the entrance (`Forest2NewRoomsTest.weirIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 11.43 s from any of them, and 8.82 to 11.85 s with the longer-warnings assist, the wait for the swarm included): over the 32 px step, stand by it until the swarm will be at its near end, hop it short of the shards, stand until the stone has landed, over the 16 px bump, jump on to the first of the two steps (16 px high and 112 px wide), where the RedMob walks, beat it there and climb the second (32 px, #974) to the exit; 8.33 s before the steps; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the RedMob, about 8 s into the route; a hero who hops the swarm and does not stop dies at every start (0 of 300 pass), so does one who waits for the stone on foot without a hop, and one who lands short of the shards with no look at the swarm passes 48 (`Forest2NewRoomsTest.theWeirKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@332, falling-stone@368, redmob@752 |
| Beat time | 8.40 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside redmob (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the swarm (`forest-hollow`) and the stone are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the swarm leaves a way over it open at every phase (checked at load), the floor from the step to x 268 and the step itself are out of its reach, the stone lands on its column and is spent, nothing else closes the way |
| Hints | none (forest-2 has none, D33) |
| Landmark | the low cloud on the floor under the hanging rock |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the stone (room x 368) stands just past the end of the swarm's line (x 268-332, its box to 354), not over it, because the load check forbids a stone's column in the swarm's sweep: the hero's stop before the shards (body x 344-358) is still in the swarm's reach; the step is at x 96-192, the room 880 px instead of 1040 (the cut 160 px were an empty walk); the rock is 130 px (id 6143), a 174 px drop. With the assist the stone lands later and a runner is past it (as the dens' leading stones, [TRAPS.md](../TRAPS.md)), while a hero who stops stands longer in the swarm's way. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One tree (D162, ids 6147 and 6148, x 240); the right half has none, an accepted gap: at every trunk position from x 496 on, every crown shape, mirrored or not, stands before the moon at some camera and breaks the decor tier's 0.2, or reaches into the wall. The stone's rock and the foreground pieces (D153) carry the stretch. |
| Decisions | D72, D105, D151, D167, D194, D229 |

- `Room` (id 6151, `leaves` 10), `RoomStart` (id 6152) (8, 256), `RoomExit` (id 6153) x 848-864, y 256-304.
- #974 (D271): after the RedMob two steps stand against each other at the end of the room: x 704-816 up to y 288 (16 px, 112 px wide, more than a running jump carries from its foot, so no jump from the floor reaches the second) and x 816-864 up to y 272 (32 px), and the exit (id 6153, now a thin box x 848-864, y 264-272) lies on the second: the hero's third and fourth required jumps, the last two in a row (the second take-off at the first landing). Since the review of #974 the RedMob walks on the first step (x 752-800, patrol x 736-816), so the chain is made beside a living RedMob, not beside one beaten on the floor before it. The room's width stays 880 px, and nothing stands in the swarm's or the stone's ground.
- Walls (ids 6136, 6137) x 0-16 and x 864-880; floors (ids 6138, 6140, 6142) x 0-96, x 192-480 and x 560-880; the step (id 6139) x 96-192 up to y 272 and the bump (id 6141) x 480-560 up to y 288.
- `MosquitoSwarm` (id 6145) x 332, y 302 in the map (top y 286), `offNeg` 4: it flies x 268-332; `FallingStone` (id 6144) x 368, y 146 in the map (lip top y 130), `ahead`, zone x 264-384, y 128-304, under the rock (id 6143) x 352-416; `RedMob` (id 6146) x 752, y 272 in the map (on the first step), `offNeg` 1, `offPos` 1.
