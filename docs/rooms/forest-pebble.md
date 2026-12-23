# forest-pebble

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 4 of 19 (1356 px, 2.1 screens, x 0-1356) |
| Role | combination |
| Shape | pits, two steps and a gap before a ledge |
| Purpose | Cross the owl's sight in two spells of dark with a plain stone in the way of every stop, then stop short of a leading stone's shards, outside the column of the plain stone that stands over the place one would stand. A swarm that rises and falls guards the steps, two tufts and three roots are leapt among the stones, and a new stretch holds a low swarm, a false honey fungus and the last root. |
| Introduces | - |
| Develops | - |
| Combines | owl + falling-stone: the owl forbids movement while its eyes are open and the plain stone forbids standing in its column, so the hero stands only on the safe floor between the columns; falling-stone + falling-stone: the leading stone's shards lie beside a plain stone's column, so the place to wait for it is short of that column; mosquito-swarm + owl: the steps are climbed only while the swarm is high; owl + proximity-thorn: the tufts and the roots are leapt in the dark; mosquito-swarm + false-honey-fungus + proximity-thorn: three leaps in a row, each landing is the next one's run-up |
| Repeats | false-honey-fungus, mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 13.60 s from the entrance (`ForestPebbleTest.pebbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.48 s from any of them, and 14.00 to 18.88 s with the longer-warnings assist, the waits included): a stand before the first swarm until it is high, two hops up the steps outside the owl's sight, the gap and the tufts in the first spell of dark, the roots and the step in the second, a stop short of the plain stone while the leading one lands, the low swarm, the fungus and the last two roots |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second spell of dark ends about 9 s into the route. A hero who does not look at the owl dies at every start (0 of 300), one who runs on into the leading stone dies at every start (0 of 300) and one who stands under the plain stone beside its shards dies at every start (0 of 300) (`ForestPebbleTest.pebbleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | mosquito-swarm@110, falling-stone@350, proximity-thorn@440, owl@516, proximity-thorn@634, falling-stone@850, mosquito-swarm@960, false-honey-fungus@1112, proximity-thorn@1232 |
| Beat time | 13.60 (`ForestPebbleTest`) |
| Jumps | 6 (`ForestPebbleTest`) |
| Jump chain | 3 beside falling-stone (`ForestPebbleTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the stones in `forest-0-stone` and `forest-gate` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a stone falls once and is spent, the owl shuts its eyes every 4 s, and every stop the route needs lies between the columns |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The beetle is cut (a runner always escapes it); the entrance is two 16 px stairs and a gap, out of the owl's sight (owl x 510, y 136); two thorn roots (x 650, 992) give the jumps; the leading stone's zone starts 136 px ahead of it; a ledge 760-900 @ 288. |
| Landmark | the owl over a floor of stone columns |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1100 px instead of 1300 and the beetle at its end is cut (a beetle that bursts after a runner has gone by is no obstacle, and the room had no time for it); the pit at the entrance is three steps and a gap (the chain of three jumps D271 asks for stands outside the owl's sight, so it costs no spell of dark); the owl stands at x 510 so that its sight (x 270 to 782) is crossed in two spells; two thorn roots instead of the stone at the pit, to give the jumps; the leading stone's zone starts 136 px before its column (a drop of 288 px, `docs/TRAPS.md`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two crowned trees (D162, #1033), x 184 and x 984. Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) a rising swarm (x 110), two tufts (x 440, 456), two roots beside the old one (x 634, 666), and on 256 px of new floor behind the ledge a low swarm (x 960) and a false honey fungus (x 1112), and one root beside the last one (x 1232): 1100 px became 1356 px. The rising swarm and the fungus were meant for `forest-noose`. A third tree, the trunk x 712 under a round crown, stands in the middle (D162). The room looks at a piece of the backdrop 912 px further left, where that tree keeps the decor limit and the wind lights every view (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D228, D229, D250, D271, D272, D301 |

- `Room` (id 9361), `RoomStart` (id 9362) (8, 256), `RoomExit` (id 9363) x 1324-1340, y 256-304.
- Floors: x 0-190 top y 304, the steps x 190-222 top y 288 and x 222-254 top y 272, the gap x 254-302, the floor x 302-760 top y 304, the ledge x 760-900 top y 288, x 900-1356 top y 304; walls (ids 9364, 9365).
- `Owl` (id 9372) x 510, y 136, on the snag (id 9373) x 478; `FallingStone` (ids 9374, 9375) x 350 and x 450, plain; `ThornRoot` (id 9376) x 650; `FallingStone` (id 9377) x 850, plain, and (id 9378) x 880, `ahead`; `ThornRoot` (id 9379) x 1248.
- Trees (#1033): the trunk (id 9380) x 184 under a mirrored broad crown (id 9381), and the trunk (id 12331) x 1240 under a mirrored fine round crown (id 12332).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12630, 12631, 12634) x 634, 666, 1232; `ThornTuft` (ids 12628, 12629) x 440, 456; `FalseHoneyFungus` (id 12633) x 1112; `MosquitoSwarm` (id 12627) x 110, rising, y 188 to 268; `MosquitoSwarm` (id 12632) x 960, low, y 272, `offPos` 3.
- A tree (D301): the trunk (id 12635) x 712 under a round crown (id 12636).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12639 x 512, floor line y 304.
