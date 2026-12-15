# forest-burr

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 4 of 17 (1064 px, 1.7 screens, x 0-1064) |
| Role | variation |
| Shape | tunnel, a stepped entrance and a low mouth: the hedgehog tunnel with a pit, a log, a step and a second pit in front of the hedgehog |
| Jumps | 5 (`Forest3NewRoomsTest`) |
| Jump chain | 4 beside hedgehog (`Forest3NewRoomsTest`) |
| Purpose | Meet the hedgehog from a step, then strike one at the mouth of a tunnel whose floor there fills with spores: wait outside until it is soft and the air clear; stop at the far mouth for a stone with another hedgehog past it. |
| Introduces | hedgehog |
| Develops | - |
| Combines | puffball + hedgehog: the only place the sword reaches the hedgehog in the tunnel is in the spores, so the wait for it to unroll is done short of them; falling-stone + hedgehog: the stone at the far mouth asks for a stop and the hedgehog past it, rolled up by then, closes the run under it and the place to strike |
| Repeats | yellowmob |
| Mastered route | 13.62 s from the entrance (was 12.30 s before #975; slowest start 18.08 s (19.90 s with the longer-warnings assist)) (`Forest3NewRoomsTest.burrIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.28 s from any of them, and 13.55 to 18.63 s with the longer-warnings assist, the waits for the hedgehog and the spores included): over the step, strike the first hedgehog soft, wait short of the puffball, strike the second as it unrolls with the spores gone, run the tunnel, stop short of the shards, jump the third, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the YellowMob is about 11 s into the route. A hero who runs on into the tunnel dies at every start (0 of 300), so does one who waits for the hedgehog in the spores, and one who does not stop at the far mouth, on foot or at a jump (`Forest3NewRoomsTest.theBurrKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | hedgehog@392, puffball@540, hedgehog@569, falling-stone@776, hedgehog@808, yellowmob@964 |
| Beat time | 13.62 (`Forest3NewRoomsTest`) |
| First meeting | hedgehog: beat 1, pocket at x 240, on the step (top y 272), out of its reach: it hears him, rolls up and unrolls below, and stays where it stands (`FirstMeetingPocketTest.forestBurrTheHedgehog`, raised pocket at y 272, acting `ROLLED`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle and can be struck or jumped, the spores clear for 0.9 s or more in every 2.5 s, the stone lands once and is spent |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the tunnel with the puffball at its mouth |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the tunnel's hedgehog stands at its near mouth beside the puffball (x 517 and 492), not in its middle, because there the spores could be waited out apart from it; a third hedgehog (x 756) stands past the stone, because a stone alone at the mouth asks for a stop and nothing contradicts it; the step is 32 px high, not 48, because no floor decor stays in its contrast tier on a floor at y 256. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 380); the right half takes none, an accepted gap: from x 404 on every crown shape stands before the moon at some camera or over the rock, which carries the stretch. #975 (D271, D272): 40 px wider (1024 to 1064): a pit (x 56 to 104), a log (x 128), the step now 40 px wide and a second pit (x 240 to 288) put four hops in a row beside the first hedgehog, then the log under the far mouth; no leg-hold (the first hedgehog keeps 96 px clear, D105). Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D113, D167, D220, D221, D228, D229, D241, D271, D272 |

- `Room` (id 7051, `leaves` 10), `RoomStart` (id 7052) (8, 256), `RoomExit` (id 7053) x 992-1008, y 256-304.
- Floors (ids 7038, 7040) x 0-160 and x 240-1024, top y 304; the step (id 7039) x 160-240, top y 272; the rock over the tunnel (id 7041) x 512-704, y 0-256, down from the room's top; the stone's rock (id 7042) x 704-768, y 0-100; walls (ids 7036, 7037).
- `Hedgehog` (id 7043) x 340, `offNeg` 1, `offPos` 1; `Puffball` (id 7044) x 492, `period` 2.5, `cloud` 0.8; `Hedgehog` (ids 7045, 7047) x 517 and x 756, standing; `FallingStone` (`ahead`, id 7046) x 728, its zone x 610-746; `YellowMob` (id 7048) x 900, `offNeg` 2, `offPos` 2.
