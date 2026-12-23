# forest-burr

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 4 of 16 (1064 px, 1.7 screens, x 0-1064) |
| Role | variation |
| Shape | tunnel, a stepped entrance and a low mouth: the hedgehog tunnel with a pit, a log, a step and a second pit in front of the hedgehog |
| Jumps | 5 (`ForestBurrTest`) |
| Jump chain | 4 beside hedgehog (`ForestBurrTest`) |
| Purpose | Meet the hedgehog from a step, then strike one at the mouth of a tunnel whose floor there fills with spores: wait outside until it is soft and the air clear; stop at the far mouth for a stone with another hedgehog past it. |
| Introduces | hedgehog |
| Develops | - |
| Combines | puffball + hedgehog: the only place the sword reaches the hedgehog in the tunnel is in the spores, so the wait for it to unroll is done short of them; falling-stone + hedgehog: the stone at the far mouth asks for a stop and the hedgehog past it, rolled up by then, closes the run under it and the place to strike |
| Repeats | yellowmob, honey-fungus |
| Mastered route | 13.45 s from the entrance (was 13.62 s before #1011, 12.30 s before #975; slowest start 18.62 s (19.90 s with the longer-warnings assist)) (`ForestBurrTest.burrIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 13.45 to 18.62 s from them, and 14.70 to 19.90 s with the longer-warnings assist, the waits for the hedgehog and the spores included): over the step, strike the first hedgehog soft, wait short of the puffball, strike the second as it unrolls with the spores gone, run the tunnel, stop short of the shards, jump the third, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the YellowMob is about 11 s into the route. A hero who runs on into the tunnel dies at every start (0 of 300), so does one who waits for the hedgehog in the spores, and one who does not stop at the far mouth, on foot or at a jump (`ForestBurrTest.theBurrKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | hedgehog@392, puffball@540, hedgehog@569, falling-stone@776, hedgehog@808, yellowmob@964 |
| Beat time | 13.45 (`ForestBurrTest`) |
| First meeting | hedgehog: beat 1, pocket at x 240, on the step (top y 272), out of its reach: it hears him, rolls up and unrolls below, and stays where it stands (`FirstMeetingPocketTest.forestBurrTheHedgehog`, raised pocket at y 272, acting `ROLLED`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle and can be struck or jumped, the spores clear for 0.9 s or more in every 2.5 s, the stone lands once and is spent |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the tunnel with the puffball at its mouth |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the tunnel's hedgehog stands at its near mouth beside the puffball (x 557 and 532), not in its middle, because there the spores could be waited out apart from it; a third hedgehog (x 756) stands past the stone, because a stone alone at the mouth asks for a stop and nothing contradicts it; the step is 32 px high, not 48, because no floor decor stays in its contrast tier on a floor at y 256. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 380); the right half takes none, an accepted gap: from x 404 on every crown shape stands before the moon at some camera or over the rock, which carries the stretch. #975 (D271, D272): 40 px wider (1024 to 1064): a pit (x 56 to 104), a log (x 128), the step now 40 px wide and a second pit (x 240 to 288) put four hops in a row beside the first hedgehog, then the log under the far mouth; no leg-hold (the first hedgehog keeps 96 px clear, D105). Measured with scripted heroes, 1200 start moments, not played by a person. [#1011](https://github.com/jlogicgames/edgard_in_kimeria/issues/1011) (2026-12-18): the first hedgehog walks 48 px (it had 16 px each way; the code was never at fault, the map gave it no stretch to walk, and the 160 px hearing, D221, keeps a hedgehog in its cycle once the hero is that near): `offNeg` 2, `offPos` 1; 2 and 2 took the slowest start with the assist to 20.35 s, over D19. The other two stand where they stand on purpose: the one at the mouth must stay where the spores cover every place the sword reaches it (0.5 and 0.75 let one wrong answer through and one start die in the spores, and took the slowest start over 20 s), and the one past the stone has 46 px between the stone's zone and the log. The author accepted this (2 and 1 for the first, the other two standing) on 2026-12-18. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): the room keeps its map. The three roots planned for it stand in `forest-quill` and the swarm in `forest-glade`: the first meeting with the hedgehog needs 96 px free of every other lethal object, the tunnel begins right behind it, and the room takes 19.90 s from its slowest start with the assist. |
| Decisions | D72, D105, D113, D167, D220, D221, D228, D229, D241, D271, D272, D302 |

- `Room` (id 7051), `RoomStart` (id 7052) (8, 256), `RoomExit` (id 7053) x 1032-1048, y 256-304.
- Floors (ids 7038, 9279, 7040) x 0-56, x 104-200 and x 288-1064, top y 304; the step (id 7039) x 200-240, top y 272; the log (id 9280) x 128-144 and the block (id 9281) x 832-848, top y 288; the rock over the tunnel (id 7041) x 552-744, y 0-256, down from the room's top; the stone's rock (id 7042) x 744-808, y 0-100; walls (ids 7036, 7037).
- `Hedgehog` (id 7043) x 380, `offNeg` 2, `offPos` 1; `Puffball` (id 7044) x 532, `period` 2.5, `cloud` 0.8; `Hedgehog` (ids 7045, 7047) x 557 and x 796, standing; `FallingStone` (`ahead`, id 7046) x 768, its zone x 650-786; `YellowMob` (id 7048) x 940, `offNeg` 2, `offPos` 2.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 10437 x 352, floor line y 304.
