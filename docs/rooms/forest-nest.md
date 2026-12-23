# forest-nest

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 1 of 16 (1152 px, 1.8 screens, x 0-1152): the first room of the level |
| Role | variation |
| Shape | bumps, two 48 px pits before the snail and, past it, a stair of treads of 16 px up to 48 px and down again |
| Jumps | 7 (`ForestNestTest`) |
| Jump chain | 3 beside magpie (`ForestNestTest`) |
| Purpose | Meet the magpie, which throws at where a running hero will be: stop for its cone at a pit, and stop for it again where a snail shoots along the floor. |
| Introduces | magpie |
| Develops | - |
| Combines | magpie + snail: the stop the cone asks for is on the line of the gob, and the gob hopped at a run carries him on into the cone, so he stands, and hops where he stands |
| Repeats | proximity-thorn, mosquito-swarm, honey-fungus |
| Mastered route | 15.52 s from the entrance (`ForestNestTest.nestIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; the slowest takes 16.98 s, and 18.02 to 19.48 s with the longer-warnings assist): go under the swarm as it rises, leap the first three roots, stop when the shadow shows short of the pit, jump the pit in the calm, stop for the next cone, leap the three roots, stop, jump the second pit, stop on the far side for the cone over the snail's line and hop the gob there, strike the snail, stop twice more for the cone on the way to the exit |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the cone of the second knot falls about 9 s into the route; a hero who does not stop for the first cone dies at every start (0 of 300), so does one who jumps the pit at a run from any of 12 places, one who hops the gob at a run and one who stops with no hop (`ForestNestTest.theNestKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@123, proximity-thorn@210, magpie@350, proximity-thorn@534, magpie@890, snail@896 |
| Beat time | 15.52 (`ForestNestTest`) |
| First meeting | magpie: beat 3, retry 3.75 s, pocket at x 64, the entrance before the swarm, beyond the 224 px it sees: it plays with its cone and does not notice him (`FirstMeetingPocketTest.forestNestTheMagpie`, acting `PLAY`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a magpie throws at a moving hero only, at most once in 2.4 s, and a cone is gone when it bursts; the pits are 48 px; the snail can be killed or passed in its reload |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the bird tossing its cone on the bough of a dead tree |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bird stands at x 332 and the second over the snail (x 872 and 884), where their cones fall on a runner; the room is 1040 px instead of 1200, the cut being an empty walk after the snail. A step 16 px high (the first tread of the stair, x 928) stops the snail's gob before the exit, which the load check asks for. The cone's shadow is the falling stone's dark one (the author, D245). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 164) and the two snags of the boughs; the right half takes no crown, an accepted gap: from x 470 on every crown shape stands before the moon at some camera or covers a bird. #975 (D271, D272): the room grows 112 px (1040 to 1152) and the single step after the snail became a stair, hopped tread by tread beside the magpie and the snail: 6 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D302): five more roots (three in one leap before the first pit, and the single root before the second pit became three) and one swarm that rises and sinks at the entrance; the room keeps its length. The swarm stands before the first roots, outside what the bird sees: between them and the pit it held the hero back by chance, and a hero who never looks at the cones then passed 26 of 300 starts. |
| Decisions | D72, D105, D167, D220, D221, D228, D240, D271, D272, D302 |

- `Room` (id 7015), `RoomStart` (id 7016) (8, 256), `RoomExit` (id 7017) x 1120-1136, y 256-304.
- Floors (ids 7002, 7003, 7004) x 0-352, x 400-640 and x 688-928, then (id 9253) x 1088-1152, top y 304; the stair (ids 9248-9252) x 928-1088, five treads of 32 px with top y 288, 272, 256, 272 and 288; walls (ids 7000, 9254).
- `Magpie` (ids 7007, 7009) x 332 and x 872, y 136 in the map (top y 120, the floor 160 px under its feet), `trunk=left` on the snags (ids 7011, 7012) x 300 and x 840; `ThornRoot` (ids 10437, 10438, 10439) x 186, 202 and 218, (ids 7008, 10440, 10441) x 510, 526 and 542; `MosquitoSwarm` (id 10442) x 112, its box between y 188 and y 282, up and down; `Snail` (id 7010) x 884.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 10443 x 752, floor line y 304.
