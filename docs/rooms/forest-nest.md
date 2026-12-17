# forest-nest

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 1 of 16 (1152 px, 1.8 screens, x 0-1152): the first room of the level |
| Role | variation |
| Shape | bumps, two 48 px pits before the snail and, past it, a stair of treads of 16 px up to 48 px and down again |
| Jumps | 6 (`ForestNestTest`) |
| Jump chain | 3 beside magpie (`ForestNestTest`) |
| Purpose | Meet the magpie, which throws at where a running hero will be: stop for its cone at a pit, and stop for it again where a snail shoots along the floor. |
| Introduces | magpie |
| Develops | - |
| Combines | magpie + snail: the stop the cone asks for is on the line of the gob, and the gob hopped at a run carries him on into the cone, so he stands, and hops where he stands |
| Repeats | proximity-thorn |
| Mastered route | 15.62 s from the entrance (was 12.63 s before #975; slowest start 15.62 s (18.12 s with the longer-warnings assist)) (`ForestNestTest.nestIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, and 18.12 s with the longer-warnings assist): run, stop when the shadow shows short of the pit, jump the pit in the calm, stop for the next cone, jump the thorn root, stop, jump the second pit, stop on the far side for the cone over the snail's line and hop the gob there, strike the snail, stop twice more for the cone on the way to the exit |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the cone of the second knot falls about 9 s into the route; a hero who does not stop for the first cone dies at every start (0 of 300), so does one who jumps the pit at a run from any of 12 places, one who hops the gob at a run and one who stops with no hop (`ForestNestTest.theNestKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | magpie@350, proximity-thorn@518, magpie@890, snail@896 |
| Beat time | 15.62 (`ForestNestTest`) |
| First meeting | magpie: beat 1, pocket at x 64, the entrance, beyond the 224 px it sees: it plays with its cone and does not notice him (`FirstMeetingPocketTest.forestNestTheMagpie`, acting `PLAY`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a magpie throws at a moving hero only, at most once in 2.4 s, and a cone is gone when it bursts; the pits are 48 px; the snail can be killed or passed in its reload |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the bird tossing its cone on the bough of a dead tree |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bird stands at x 332 and the second over the snail (x 872 and 884), where their cones fall on a runner; the room is 1040 px instead of 1200, the cut being an empty walk after the snail. A step 16 px high (the first tread of the stair, x 928) stops the snail's gob before the exit, which the load check asks for. The cone's shadow is the falling stone's dark one (the author, D245). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 164) and the two snags of the boughs; the right half takes no crown, an accepted gap: from x 470 on every crown shape stands before the moon at some camera or covers a bird. #975 (D271, D272): the room grows 112 px (1040 to 1152) and the single step after the snail became a stair, hopped tread by tread beside the magpie and the snail: 6 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D167, D220, D221, D228, D240, D271, D272 |

- `Room` (id 7015), `RoomStart` (id 7016) (8, 256), `RoomExit` (id 7017) x 1120-1136, y 256-304.
- Floors (ids 7002, 7003, 7004) x 0-352, x 400-640 and x 688-928, then (id 9253) x 1088-1152, top y 304; the stair (ids 9248-9252) x 928-1088, five treads of 32 px with top y 288, 272, 256, 272 and 288; walls (ids 7000, 9254).
- `Magpie` (ids 7007, 7009) x 332 and x 872, y 136 in the map (top y 120, the floor 160 px under its feet), `trunk=left` on the snags (ids 7011, 7012) x 300 and x 840; `ThornRoot` (id 7008) x 510; `Snail` (id 7010) x 884.
