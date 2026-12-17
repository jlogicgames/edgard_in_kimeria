# forest-cones

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 10 of 16 (1392 px, 2.2 screens, x 0-1392) |
| Role | combination |
| Shape | shelves, a trench under a rock ledge and, before the exit, two one-way platforms at x 1048 and 1112 over a gap in the floor |
| Jumps | 7 (`ForestConesTest`) |
| Jump chain | 4 beside proximity-thorn (`ForestConesTest`) |
| Purpose | A cone asks for a stop where a trip vine or a spider's thread punishes it: make the magpie throw at once, then do the other thing in its reload. |
| Introduces | - |
| Develops | - |
| Combines | magpie + deadfall: the stop for the cone falls on the vine, where the log swings, so the cone is spent before it and the vine tripped in the reload; magpie + spider: the cone's shadow stops a runner right under the spider's thread, so the second cone is spent under the rock, and the spider is met on its thread with the sword or run past while the bird reloads |
| Mastered route | 15.08 s from the entrance (slowest start 16.55 s, 19.03 s with the longer-warnings assist) (`ForestConesTest.conesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, 15.08 to 16.55 s from them, and 17.57 to 19.03 s with the longer-warnings assist, the wait for the swarm included; with the spider cut down on its thread 15.98 to 17.45 s and 18.47 to 19.93 s, `theConesSpiderIsMetWithTheSwordFromEveryStart`): go under the swarm as it rises, wait for the magpie to take aim, turn back, run on and trip the vine, stop for the log, leap the three roots, down into the trench and under the rock, turn back as the second bird aims, pass the thread or strike the spider on it, up and out, over the two roots, the platforms and the false fungus; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the spider drops about 7 s into the route. A hero who does not spend the first cone dies at every start (0 of 300), so does one who runs on past the vine, one who stops for every shadow, with or without a jump over the vine, one who does the first knot right and only then stops for every shadow (the second bird's stops him under the thread, at x 693, and the spider drops on him), and one who does not spend the second cone (`ForestConesTest.theConesKillAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@119, magpie@308, deadfall@388, proximity-thorn@460, spider@608, magpie@808, proximity-thorn@900, false-honey-fungus@1268 |
| Beat time | 15.08 (`ForestConesTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a magpie throws at a moving hero only, at most once in 2.4 s, the log swings once, the spider drops only on a hero in its column, and the trench is left by one jump |
| Hints | none (forest-3 has none, D33) |
| Landmark | the spider on its thread under the lip of the rock |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1088 px instead of 1200, the cut being the empty walk at its end; the spider's lip is a silk drop (D103), and since a thread is at most 112 px the rock is a ledge with its top at y 240, hung from a stem of rock that comes down from the room's top on its near side and keeps the hero off it; the deadfall stands 14 px nearer (x 376), so that its log covers the spot where the cone stops him; the second magpie stands at x 796 instead of 880, and 28 px lower, and the ledge is 16 px thick, so that a runner sees it 45 px sooner and its shadow stops him under the thread. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees at x 176 and 984; between them none passes the decor contrast limit or leaves the birds and the spider clear, so it is an accepted gap of D162 #975 (D271, D272): moved to x 24064 (1296 px wide, was 1088); two one-way platforms and a thorn root before the second magpie: 5 jumps, a chain of 3 beside the root. Measured with scripted heroes, 1200 start moments, not played by a person. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302, 2026-12-17): a swarm that rises and sinks before the first magpie, three roots 24 px apart in one leap between the log and the trench, a second root beside the one before the platforms, and a false honey fungus on 96 px of new floor before the exit (1296 to 1392). The roots stand 24 px apart and not 16, so that the hero who waits for the log has the room to stand and to take off. Measured with scripted heroes, not played by a person. |
| Decisions | D72, D103, D105, D219, D221, D228, D240, D271, D272, D302 |

- `Room` (id 7313), `RoomStart` (id 7314) (8, 256), `RoomExit` (id 7315) x 1344-1360, y 256-304.
- Floors (ids 7299, 7301, 9267) x 0-560, x 800-1000 and x 1184-1376, top y 304; the one-way platforms (ids 9265, 9266) x 1048 top y 256 and x 1112 top y 224; the trench (id 7300) x 560-800, top y 336; the rock: a stem (id 7302) x 560-592, y 0-272, and a ledge (id 7303) x 592-672, y 240-256; walls (ids 7304, 7305).
- `Magpie` (id 7306) x 300, `trunk=left` on the snag (id 7307); `Deadfall` (id 7308) x 376, its bough on the snag (id 7309); `Spider` (id 7310), its route the ledge's top from x 592 to the lip at x 672 and the thread down to y 336; `Magpie` (id 7311) x 796, `trunk=right` on the snag (id 7312); `ThornRoot` (ids 10437 to 10439) x 428, 452 and 476, (ids 10440, 9268) x 884 and 900, `zone` 64; `MosquitoSwarm` (id 10442) x 108, its box between y 188 and y 282, up and down; `FalseHoneyFungus` (id 10441) x 1256, `zone` 64.
