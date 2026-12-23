# forest-warren

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 8 of 19 (1466 px, 2.3 screens, x 0-1466) |
| Role | combination |
| Shape | tunnel, two ceilings 48 px over the floor (x 360-520 and x 820-980) with a hedgehog under each |
| Purpose | Cross shut jaws, strike a hedgehog soft under a low ceiling, hop stump and pit under the flying beetle's line, strike the second hedgehog, wait for the leading stone, and jump the last pit. Two thorn roots are leapt behind the second hedgehog, in the leading stone's zone, and a low swarm waits behind the last pit. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + hedgehog: the jaws lie at the first tunnel's mouth, so the hero crosses them shut and then strikes the hedgehog as it unrolls, where the ceiling leaves no room to jump; flying-beetle + hedgehog: the beetle's line lies between the two tunnels, over a stump and a pit, so the hero hops them in its sight and never stands still under it; proximity-thorn + falling-stone: the leap over the roots lands in front of the stone that is about to fall, so he stops there; falling-stone + mosquito-swarm: behind the stone the hop over the last pit and the leap over the swarm follow each other |
| Repeats | leg-hold, hedgehog, flying-beetle, falling-stone, mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 17.83 s from the entrance (`ForestWarrenTest.warrenIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.52 s from any of them, and 19.50 to 19.52 s with the longer-warnings assist, the waits included): a stump and a pit, the jaws, the first hedgehog, a stump, a pit and a stump, the second hedgehog, the two roots, the leading stone, the last pit and the low swarm |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 17 s into the route. A hero who does not wait for the jaws, one who walks on into the hedgehogs, one who does not wait for the leading stone and one who stands in the flying beetle's line all die at every start (0 of 300 each, `ForestWarrenTest.warrenKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | leg-hold@290, hedgehog@450, flying-beetle@700, hedgehog@900, proximity-thorn@1068, falling-stone@1158, mosquito-swarm@1332 |
| Beat time | 17.83 (`ForestWarrenTest`) |
| Jumps | 7 (`ForestWarrenTest`) |
| Jump chain | 3 beside flying-beetle (`ForestWarrenTest`) |
| First meeting | none required: nothing is introduced; the leg-hold, the hedgehog, the flying beetle and the stone were met in `forest-1` to `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the jaws shut, the hedgehogs unroll in their cycle, the beetle is a dive that a hero who keeps moving leaves behind, the stone falls once, and the pits are 48 px wide |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The ground is no longer flat: three pits and three stumps (D271); the first ceiling is 160 px, not 200; the flying beetle hangs 64 px over the floor on a 48 px line between the tunnels; the YellowMob is cut; the leading stone's zone is 152 px. |
| Landmark | the low ceilings with a hedgehog under each |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1290 px instead of 1300; the ground is no longer flat: three pits (x 170-218, x 640-688 and x 1150-1198) and three stump blocks 32x32 give the jumps of D271, both tunnels are 160 px long (the draft's first was 200); the flying beetle's line is 48 px (shorter lines read against the stump or the crown at the contrast gate), over the stretch between the tunnels (not at a tunnel's mouth, where its frame would cross the ceiling), and it hangs 64 px over the floor, lower than the draft's y 228; the YellowMob is cut for time; the leading stone's zone is 152 px (a shorter one let a hero walk on at every start). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 300. Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) two roots (x 1068, 1108) on 48 px of new floor behind the second tunnel, and a low swarm (x 1332) behind the last pit on 128 px more: 1290 px became 1466 px. The stone's zone moved along and is 152 px wide as before. The room looks at a piece of the backdrop 160 px further left, so that the wind lights every view beside the new traps (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D228, D271, D272, D301 |

- `Room` (id 9444), `RoomStart` (id 9445) (8, 256), `RoomExit` (id 9446) x 1434-1450, y 256-304.
- Floors: x 0-170, x 218-640, x 688-1198 and x 1246-1466 top y 304, the pits between them; the stumps x 70-102, x 550-582 and x 742-774 top y 272; the ceilings x 360-520 and x 820-980, y 176-256; walls (ids 9447, 9448).
- `LegHold` (id 9458) x 290; `Hedgehog` (ids 9459, 9461) x 450 and x 900; `FlyingBeetle` (id 9460) x 700, y 208, `offNeg` 3; `FallingStone` (id 9462) x 1158, striking ahead.
- A tree: the trunk (id 9463) x 300 under a broad crown (id 9464).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12628, 12629) x 1068, 1108; `MosquitoSwarm` (id 12627) x 1332, low, y 272, `offPos` 2.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12630 x 1360, floor line y 304.
