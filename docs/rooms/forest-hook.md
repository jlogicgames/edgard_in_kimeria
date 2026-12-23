# forest-hook

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 11 of 19 (1286 px, 2 screens, x 0-1286) |
| Role | combination |
| Shape | ledges, a ledge 32 px high in the owl's sight, a stump after the leading stone and a stair of three 16 px rises (its two lower steps 32 px wide) to the yellow mob and a last drop of 16 px |
| Purpose | Hop a snare and a puffball in one spell of the owl's dark, climb the ledge in the next, wait for the leading stone, hop the stump, climb the stair and strike the yellow mob. A swarm that rises and falls and two thorn roots guard the way to the owl, and behind the ledge a low swarm and a false honey fungus are leapt. |
| Introduces | - |
| Develops | owl: the first thing in its sight is a floor trap to hop, so the hop must be made in one dark spell with a take-off and a landing clear of both traps |
| Combines | owl + snare + puffball: the snare and the puffball stand 40 px apart in the owl's sight, one hop in the dark clears both and a hero who stands on either is seen; yellowmob + falling-stone: the stump and the stair lie in the stone's shards and the mob waits on top; mosquito-swarm + owl: he passes under the first swarm only when it is high and the dark outlasts the way; owl + proximity-thorn: the two roots are leapt in the dark; mosquito-swarm + false-honey-fungus: the second leap starts where the first one lands |
| Repeats | owl, snare, puffball, falling-stone, yellowmob, false-honey-fungus, mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 14.47 s from the entrance (`ForestHookTest.hookIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.75 s from any of them, and 14.87 to 19.97 s with the longer-warnings assist, the waits included): the way under the risen swarm, the two roots, the snare and the puffball and the ledge, each in the dark, the low swarm, the fungus, the wait for the leading stone, the stump, the stair and the yellow mob struck down; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last step is made about 14 s into the route. A hero who does not look at the owl and one who walks on under the leading stone die at every start (0 of 300 each, `ForestHookTest.hookKillsAHeroWhoLeavesOutAnAnswer`); one who walks into the snare and the puffball passes 176 of 300, a rhythm obstacle (asserted under three quarters of the sample) |
| Beats | mosquito-swarm@110, proximity-thorn@202, snare@300, puffball@340, owl@380, mosquito-swarm@680, false-honey-fungus@784, falling-stone@936, yellowmob@1166 |
| Beat time | 14.47 (`ForestHookTest`) |
| Jumps | 7 (`ForestHookTest`) |
| Jump chain | 4 beside yellowmob (`ForestHookTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the snare in `forest-noose`, the puffball in `forest-1`, the stone and the mob earlier |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the snare and the puffball can be hopped, the stone falls once and is spent, the steps are 16 px and the yellow mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The bank that hid the hero from the owl, the second snare, the answer "hang still and cut in the dark" and the low swarm are cut; the bank is a 32 px ledge in the owl's sight; snare and puffball are 40 px apart so that one hop in a dark spell clears both; a stump and a stair of three rises lead to the YellowMob. |
| Landmark | the owl over the snare and the puffball |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1110 px instead of 1300 (an owl's waits made the draft's route run past 20 s with the jumps D271 asks for); the bank that hides the hero from the owl and the second snare behind it are cut, and so are the low swarm and the cut of the snare in the dark (a hung hero who waits for the dark is a second answer the script does not measure); the bank became a ledge 32 px high in the owl's sight, and a stump and a stair of 16 px steps came instead of the swarm so that the room asks for 6 jumps and a chain of 4, and the last floor drops 16 px so that the ground ends within 48 px of where it began (the shape `ledges`, D272). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 304 (#1033). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) a rising swarm (x 110), two roots (x 202, 230), and on 176 px of new floor behind the ledge a low swarm (x 680) and a false honey fungus (x 784): 1110 px became 1286 px. A second tree, the trunk x 748 under a broad crown, stands on the new floor (D162), and the room looks at a piece of the backdrop 160 px further right, where it keeps the decor limit. The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D115, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9504), `RoomStart` (id 9505) (8, 256), `RoomExit` (id 9506) x 1254-1270, y 224-272.
- Floors: x 0-520 top y 304, the ledge x 520-600 top y 272, x 600-1056 top y 304, the stair x 1056-1088 top y 288, x 1088-1120 top y 272 and x 1120-1246 top y 256 and the last drop x 1246-1286 top y 272; the stump x 976-1008 top y 272; walls (ids 9507, 9508).
- `Snare` (id 9519) x 300; `Puffball` (id 9520) x 340; `Owl` (id 9517) x 380, y 104, on the snag (id 9518) x 348; `FallingStone` (id 9521) x 936, `ahead`; `YellowMob` (id 9522) x 1166, `offNeg` 2, `offPos` 2.
- A tree: the trunk (id 9523) x 304 under a fine round crown (id 9524) (#1033).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12628, 12629) x 202, 230; `FalseHoneyFungus` (id 12631) x 784; `MosquitoSwarm` (id 12627) x 110, rising, y 188 to 268; `MosquitoSwarm` (id 12630) x 680, low, y 272, `offPos` 2.
- A tree (D301): the trunk (id 12632) x 748 under a broad crown (id 12633).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12634 x 396, floor line y 304; id 12635 x 136, floor line y 304.
