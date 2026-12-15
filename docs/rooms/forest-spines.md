# forest-spines

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 14 of 18 (1066 px, 1.7 screens, x 0-1066) |
| Role | combination |
| Shape | tunnel, one ceiling 48 px over the floor (x 506-666) with a hedgehog under it, and a stretch of open floor under a swarm before it |
| Purpose | Strike a hedgehog soft where a swarm hangs over the hop that would clear it, hop a stump, strike the second hedgehog under a low ceiling, hop stump, pit and stump in a row, and strike the yellow mob that waits at the end. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm sweeps 64 px over the first hedgehog at a height a walker passes under and a jumper does not, so the hop that would clear the hedgehog meets the swarm and the hero waits for it to unroll; hedgehog + yellowmob: the hedgehog's wait is learned twice and the mob at the end is the one that is struck at once |
| Repeats | hedgehog, mosquito-swarm, yellowmob |
| Mastered route | 13.45 s from the entrance (`Forest4RoomsTest.spinesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 14.45 s from any of them, and 14.28 to 15.28 s with the longer-warnings assist, the waits for the hedgehogs included): a stump and a pit, the first hedgehog struck as it unrolls under the swarm, a stump, the second hedgehog struck in the tunnel, a stump, a pit and a stump, the yellow mob |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is met about 7 s in. A hero who walks on into the hedgehogs, one who hops the first hedgehog under the swarm and one who does not strike the mob die at every start (0 of 300 each, `Forest4RoomsTest.spinesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | mosquito-swarm@296, hedgehog@330, hedgehog@576, yellowmob@986 |
| Beat time | 13.45 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside yellowmob (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the hedgehog, the swarm and the mob were met in `forest-3` and earlier in `forest-4` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the hedgehogs unroll in their cycle and are struck soft, the swarm hangs above a walker's head, the pit is 48 px wide and the mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The snail and the magpie are cut** (a third wait did not fit; the snag reaches the moon); the two hedgehogs are not side by side: the first on open floor under a swarm that sweeps 64 px (a hop clears the hedgehog but meets the swarm), the second under a ceiling 160 px long; stumps and two pits for the jumps; the YellowMob stands at the end. |
| Landmark | the swarm over the first hedgehog and the low ceiling over the second |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1066 px instead of 1450 (the route is 13.5 to 15.3 s); the snail and its line are cut (a third wait did not fit, and the second hedgehog already stands in a tunnel); the magpie and its cone are cut (its snag is 200 px tall and reaches the moon on any floor above 304, as in `forest-gorge`); the two hedgehogs are no longer out of step side by side: the first stands under a swarm on open floor, the second in a tunnel; four stumps and two pits (x 170-218 and x 776-824) give the jumps of D271. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 130. |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 9571, `leaves` 10), `RoomStart` (id 9572) (8, 240), `RoomExit` (id 9573) x 1034-1050, y 256-304.
- Floors: x 0-170, x 218-776 and x 824-1066 top y 304, the pits between them; the stumps x 70-102, x 416-448, x 688-720 and x 878-910 top y 280; the ceiling x 506-666, y 176-256; walls (ids 9574, 9575).
- `Hedgehog` (ids 9584, 9586) x 330 and x 576; `MosquitoSwarm` (id 9585) x 296, y 226, horizontal, `offPos` 4; `YellowMob` (id 9587) x 986.
- A tree: the trunk (id 9588) x 130 under a broad crown (id 9589).
