# forest-spines

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 14 of 19 (1386 px, 2.2 screens, x 0-1386) |
| Role | combination |
| Shape | tunnel, one ceiling 48 px over the floor (x 826-986) with a hedgehog under it, and a stretch of open floor under a swarm before it |
| Purpose | Strike a hedgehog soft where a swarm hangs over the hop that would clear it, hop a stump, strike the second hedgehog under a low ceiling, hop stump, pit and stump in a row, and strike the yellow mob that waits at the end. Behind the first pit a swarm rises and falls, three thorn roots and a false honey fungus are leapt, and only then come the hedgehogs. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm sweeps 64 px over the first hedgehog at a height a walker passes under and a jumper does not, so the hop that would clear the hedgehog meets the swarm and the hero waits for it to unroll; hedgehog + yellowmob: the hedgehog's wait is learned twice and the mob at the end is the one that is struck at once; mosquito-swarm + proximity-thorn: he hops the pit, stands before the swarm until it is high and then leaps the roots; proximity-thorn + false-honey-fungus + hedgehog: the second leap lands short of the hedgehog, which hears him |
| Repeats | hedgehog, mosquito-swarm, yellowmob, false-honey-fungus, proximity-thorn, honey-fungus |
| Mastered route | 16.22 s from the entrance (`ForestSpinesTest.spinesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.87 s from any of them, and 17.05 to 18.20 s with the longer-warnings assist, the waits included): a stump and a pit, the way under the risen swarm, the three roots, the fungus, the first hedgehog struck as it unrolls under the swarm, a stump, the second hedgehog struck in the tunnel, a stump, a pit and a stump, the yellow mob |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is met about 10 s in. A hero who walks on into the hedgehogs, one who hops the first hedgehog under the swarm and one who does not strike the mob die at every start (0 of 300 each, `ForestSpinesTest.spinesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | mosquito-swarm@290, proximity-thorn@380, false-honey-fungus@520, mosquito-swarm@616, hedgehog@650, hedgehog@896, yellowmob@1306 |
| Beat time | 16.22 (`ForestSpinesTest`) |
| Jumps | 7 (`ForestSpinesTest`) |
| Jump chain | 3 beside yellowmob (`ForestSpinesTest`) |
| First meeting | none required: nothing is introduced; the hedgehog, the swarm and the mob were met in `forest-3` and earlier in `forest-4` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the hedgehogs unroll in their cycle and are struck soft, the swarm hangs above a walker's head, the pit is 48 px wide and the mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The snail and the magpie are cut** (a third wait did not fit; the snag reaches the moon); the two hedgehogs are not side by side: the first on open floor under a swarm that sweeps 64 px (a hop clears the hedgehog but meets the swarm), the second under a ceiling 160 px long; stumps and two pits for the jumps; the YellowMob stands at the end. |
| Landmark | the swarm over the first hedgehog and the low ceiling over the second |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1066 px instead of 1450 (the route is 13.5 to 15.3 s); the snail and its line are cut (a third wait did not fit, and the second hedgehog already stands in a tunnel); the magpie and its cone are cut (its snag is 200 px tall and reaches the moon on any floor above 304, as in `forest-gorge`); the two hedgehogs are no longer out of step side by side: the first stands under a swarm on open floor, the second in a tunnel; four stumps and two pits (x 170-218 and x 776-824) give the jumps of D271. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 136. Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) on 320 px of new floor behind the first pit a rising swarm (x 290), three roots (x 380, 396, 412) and a false honey fungus (x 520): 1066 px became 1386 px. A second tree, the trunk x 486 under a fine broad crown, stands on the new stretch (D162). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D271, D272, D301 |

- `Room` (id 9571), `RoomStart` (id 9572) (8, 240), `RoomExit` (id 9573) x 1354-1370, y 256-304.
- Floors: x 0-170, x 218-1096 and x 1144-1386 top y 304, the pits between them; the stumps x 70-102, x 736-768, x 1008-1040 and x 1198-1230 top y 272; the ceiling x 826-986, y 176-256; walls (ids 9574, 9575).
- `Hedgehog` (ids 9584, 9586) x 650 and x 896; `MosquitoSwarm` (id 9585) x 616, y 226, horizontal, `offPos` 4; `YellowMob` (id 9587) x 1306.
- A tree: the trunk (id 9588) x 136 under a broad crown (id 9589).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12628, 12629, 12630) x 380, 396, 412; `FalseHoneyFungus` (id 12631) x 520; `MosquitoSwarm` (id 12627) x 290, rising, y 188 to 268.
- A tree (D301): the trunk (id 12632) x 486 under a broad fine crown (id 12633).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12636 x 316, floor line y 304.
