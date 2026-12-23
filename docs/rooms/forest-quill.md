# forest-quill

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 6 of 16 (1520 px, 2.4 screens, x 0-1520) |
| Role | combination |
| Shape | rise, three roots, three more, then two steps of 48 px up to a deck 96 px over the floor (the first step 16 px wide, x 1280-1296, so that no stick stands on it, D177) |
| Jumps | 7 (`ForestQuillTest`) |
| Jump chain | 3 beside mosquito-swarm (`ForestQuillTest`) |
| Purpose | A rolled hedgehog cannot be run through and the swarm over it cannot be jumped: wait and strike it soft; the second time a beetle stands before it, to be drawn from the bank first. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm hangs at the height of every jump over the spines, so neither over nor through is open and he waits; beetle + hedgehog: the place to wait for the hedgehog is the beetle's, which bursts on the one who stands, so it is drawn off the bank and left to burst before the wait |
| Repeats | honey-fungus |
| Mastered route | 16.32 s from the entrance (slowest start 17.78 s, 18.62 s with the longer-warnings assist) (`ForestQuillTest.quillIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 16.32 to 17.78 s from them, and 17.15 to 18.62 s with the longer-warnings assist, the wait for the third swarm included): leap the first three roots and the next three, wait short of the hedgehog until it unrolls, strike it, up on the bank, step off it so that the beetle commits, back up, then strike the second hedgehog as it unrolls, leap the three tufts, go under the swarm as it rises, leap the last three roots and climb to the deck |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is struck about 9 s into the route. A hero who jumps over the first dies at every start from all ten places tried (0 of 300), and over the second from nine of ten (6 of 300 from the tenth); one who jumps off the bank past the beetle dies at every start (`ForestQuillTest.theQuillKillsAHeroWhoLeavesOutAnyAnswer`). The tufts kill at 11.82 s, the last three roots at 13.43 s on a run begun at once and at 14.87 s at the latest (`ForestQuillTest.theLateDeathsComeAtTheCardsTimes`), under the 15 s at which D105 asks for a split |
| Beats | proximity-thorn@208, hedgehog@460, mosquito-swarm@470, beetle@780, hedgehog@860, mosquito-swarm@861, proximity-thorn@978, mosquito-swarm@1083, proximity-thorn@1172 |
| Beat time | 16.32 (`ForestQuillTest`) |
| First meeting | none required: nothing is introduced; the hedgehog was met in `forest-burr` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle, the swarms hang above a hero on the floor, the beetle bursts once; nothing else closes the way |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the cloud of mosquitoes over the ball of spines |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the swarms fly lines of 20 px at y 222, not 120 px at y 236, so that no moment and no place lets a jump over; the second hedgehog stands 130 px from the bank (x 722), in the beetle's reach, and the room is 912 px instead of 1150, the cut being an empty walk. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 244); none further right, an accepted gap: every crown shape there stood before the moon at some camera. #975 (D271, D272): moved to x 22912 (1072 px wide, was 912); a thorn root early and four 48 px steps up to the deck, the second hedgehog and swarm beside them: 6 jumps, a chain of 4. Measured with scripted heroes, 1200 start moments, not played by a person. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): the thorn root at the entrance became three in one leap, three more stand behind them (planned for `forest-burr`, which has no time for them; the room grows 128 px there and everything after moves along), and behind the second hedgehog 320 px of new floor carry three tufts (two planned, one from `forest-chimes`), a swarm that rises and sinks, and three roots before the stairs. The four steps up to the deck (tops y 256, 208, 160 and 112) became two (256 and 208), with the exit on the lower deck: in the longer room the last view lies where the moon stands behind every crown, and the one place left for a tree, 104 px before the end, was taken by the high deck (`WindRoomsTest`, D76, D162); the room has 7 jumps with a chain of 3 (6 and 4 before). The crowned trees stand at x 408 and, on the deck, at x 1416. Measured with scripted heroes, not played by a person. |
| Decisions | D72, D105, D151, D220, D221, D228, D241, D271, D272, D302 |

- `Room` (id 7066), `RoomStart` (id 7067) (8, 256), `RoomExit` (id 7068) x 1472-1488, y 160-208, on the deck.
- Floors (ids 7056, 7058) x 0-576 and x 720-1280, top y 304; the bank (id 7057) x 576-720, top y 272; the stair to the deck (ids 9259, 9260) x 1280-1520, tops y 256 and 208; walls (ids 7054, 7055).
- `ThornRoot` (ids 10437, 9264, 10438) x 184, 200 and 216, (ids 10439 to 10441) x 312, 328 and 344, (ids 10446 to 10448) x 1148, 1164 and 1180; `ThornTuft` (ids 10442 to 10444) x 954, 970 and 986.
- `Hedgehog` (ids 7060, 7062) x 458 and x 850, standing; `MosquitoSwarm` (ids 7059, 7063) x 446 and x 838, top y 222, `offPos` 1.25, and (id 10445) x 1072, its box between y 188 and y 282, up and down; `Beetle` (id 7061) x 768, `offNeg` 1.5, `offPos` 3.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 10457 x 1044, floor line y 304.
