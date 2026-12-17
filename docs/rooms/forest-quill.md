# forest-quill

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 6 of 16 (1072 px, 1.7 screens, x 0-1072: in the map's free stretch, listed after `forest-ridge` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | rise, a thorn root, then four steps of 48 px up to a deck 192 px over the floor (the first step 16 px wide, x 832-848, so that no stick stands on it, D177) |
| Jumps | 6 (`ForestQuillTest`) |
| Jump chain | 4 beside hedgehog (`ForestQuillTest`) |
| Purpose | A rolled hedgehog cannot be run through and the swarm over it cannot be jumped: wait and strike it soft; the second time a beetle stands before it, to be drawn from the bank first. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm hangs at the height of every jump over the spines, so neither over nor through is open and he waits; beetle + hedgehog: the place to wait for the hedgehog is the beetle's, which bursts on the one who stands, so it is drawn off the bank and left to burst before the wait |
| Mastered route | 13.32 s from the entrance (was 11.08 s before #975; slowest start 13.33 s (14.17 s with the longer-warnings assist)) (`ForestQuillTest.quillIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 13.32 to 13.33 s from them, and 14.15 to 14.17 s with the longer-warnings assist): wait short of the hedgehog until it unrolls, strike it, up on the bank, step off it so that the beetle commits, back up, then strike the second hedgehog as it unrolls |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is struck about 9 s into the route. A hero who jumps over the first dies at every start from all ten places tried (0 of 300), and over the second from nine of ten (6 of 300 from the tenth); one who jumps off the bank past the beetle dies at every start (`ForestQuillTest.theQuillKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | proximity-thorn@208, hedgehog@332, mosquito-swarm@342, beetle@652, hedgehog@732, mosquito-swarm@733 |
| Beat time | 13.32 (`ForestQuillTest`) |
| First meeting | none required: nothing is introduced; the hedgehog was met in `forest-burr` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle, the swarms hang above a hero on the floor, the beetle bursts once; nothing else closes the way |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the cloud of mosquitoes over the ball of spines |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the swarms fly lines of 20 px at y 222, not 120 px at y 236, so that no moment and no place lets a jump over; the second hedgehog stands 130 px from the bank (x 722), in the beetle's reach, and the room is 912 px instead of 1150, the cut being an empty walk. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 244); none from x 404 on, an accepted gap: every crown shape there stands before the moon at some camera. #975 (D271, D272): moved to x 22912 (1072 px wide, was 912); a thorn root early and four 48 px steps up to the deck, the second hedgehog and swarm beside them: 6 jumps, a chain of 4. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D151, D220, D221, D228, D241, D271, D272 |

- `Room` (id 7066), `RoomStart` (id 7067) (8, 256), `RoomExit` (id 7068) x 1024-1040, y 64-112, on the deck.
- Floors (ids 7056, 7058) x 0-448 and x 592-832, top y 304; the bank (id 7057) x 448-592, top y 272; the stair to the deck (ids 9259-9263) x 832-1072, tops y 256, 208, 160, 112 and 112; walls (ids 7054, 7055).
- `Hedgehog` (ids 7060, 7062) x 330 and x 722, standing; `MosquitoSwarm` (ids 7059, 7063) x 318 and x 710, top y 222, `offPos` 1.25; `Beetle` (id 7061) x 640, `offNeg` 1.5, `offPos` 3; `ThornRoot` (id 9264) x 200.
