# forest-thicket

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 15 of 16 (1104 px, 1.7 screens, x 0-1104) |
| Role | combination |
| Shape | climb, a cliff top with a pit in it, a hanging rock that stops the leap from it, a leg-hold and a pit before the exit |
| Jumps | 6 (`ForestThicketTest`) |
| Jump chain | 3 beside leg-hold (`ForestThicketTest`) |
| Purpose | A hedgehog stands just past the reach of a thorn arm, in a trench 48 px high: wake it from outside, enter while the arm rests, strike it soft. A lift rises under a second arm, and is left while that arm rests. Then the leap from the cliff ends against a hanging rock: deal with the RedMob that guards the passage under it, jump the leg-hold and the last pit. |
| Introduces | - |
| Develops | - |
| Combines | bramble + hedgehog: the hero has to find the moment when the arm lies at rest and the hedgehog is soft, so he wakes it at the right point of the arm's clock; bramble + running-platform: the lift's top lies in the second arm's lane, so he boards it for the arm's rest |
| Repeats | redmob |
| Mastered route | 12.77 s from the entrance (`ForestThicketTest.thicketIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.40 s from any of them, and 13.18 to 19.80 s with the longer-warnings assist): wait for the arm's clock, wake the hedgehog, go in and strike it soft, jump out, jump to the lift, leave it in the second arm's rest, jump the pit in the cliff, run off the cliff's end against the hanging rock, strike or stomp the RedMob, go under the rock, jump the leg-hold, jump the last pit; 0.2 s under the cap of D19 with the assist |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second arm is about 8 s into the route and the end is past it. A hero who runs on into the trench dies at every start (0 of 300), so does one who waits for the arm alone and not for the hedgehog; one who waits for the hedgehog alone meets the arm at rest at 84 of 300, and one who rides the lift with no look at the second arm lives at 48 of 300: both are clocks, and some moments are lucky (`ForestThicketTest.theThicketKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | bramble@188, hedgehog@268, running-platform@598, bramble@638, redmob@912, leg-hold@952 |
| Beat time | 12.77 (`ForestThicketTest`) |
| First meeting | none required: nothing is introduced |
| Optional | the decoy portal of `forest-thicket-cave` over three ledges by the entrance ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); no coin and no page on the route |
| D26 | the exit is reachable: the arms and the lift run on their clocks for good, a dead hedgehog or RedMob stays dead, the trench is left by a jump, and the rock leaves a passage 48 px high |
| Hints | none (forest-3 has none, D33) |
| Landmark | the lift that rises into the thorns |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 992 px instead of 1250, the cut being empty walks; the tunnel is a trench (floor y 336 under a rock), because the arm roots in a face at the floor; the lift rises 52 px to a cliff (top y 160) instead of 120 px, and is boarded from a one-way ledge, with a pit under it #975 (D271, D272): in place: a pit in the cliff top (x 752 to 800 area), a leg-hold at x 816 and a pit before the exit: 6 jumps then, a chain of 3 beside the leg-hold; +1.1 s only, the room sits near the 20 s cap. Measured with scripted heroes, 1200 start moments, not played by a person. The RedMob of that rework stood over the last pit and fell out of the room before anyone saw it; it stands 32 px to the left since #977, on the floor before that pit, and the route is measured with it: 5 jumps. The end was rebuilt with the hanging rock on 2026-12-17, on the author's choice: the leap from the cliff skipped the leg-hold, the mob and the last pit at every phase (720 of 720 at each take-off); with the rock a hero who holds right and only jumps from the cliff dies at every phase (120 of 120 at each of 18 take-offs, both assist settings). Scripted, not played. |
| Decisions | D72, D89, D105, D167, D220, D221, D228, D271, D272 |

- `Room` (id 7944), `RoomStart` (id 7945) (8, 256), `RoomExit` (id 7946) x 1072-1088, y 256-304.
- Floors (ids 7928 to 7932): x 0-160 and x 416-560, top y 304; the trench x 160-416, floor y 336, under the rock x 208-384, y 208-288 (id 7935), hung from the room's top by a stem x 224-352 (id 8615); a pit x 560-656; the cliff x 656-704, top y 160 (id 7931), a gap, and its end (id 9276) x 752-800, top y 160; the floor x 752-1008 (id 7932), top y 304; a rock hung from the room's top, x 880-912, down to y 256 (id 10437), with a passage 48 px high under it; a pit x 1008-1056; x 1056-1104 (id 9277), top y 304; walls (ids 7933, 7934).
- `Bramble` (id 7936) x 160-256, `root=left`, `period` 3.25, `hold` 0.9; `Hedgehog` (id 7937) x 262, stands still; the ledge (id 7939), a one-way platform x 528-592, top y 192; `Escalator` (id 7938) x 592-656, top y 192 to 244; `Bramble` (id 7940) x 576-656, floor line y 192, `root=right`, `period` 3.25, `hold` 0.9, `phase` 2.5; `RedMob` (id 7941) x 872, `offNeg` 1, `offPos` 1, walks from its body's x 862 to 914, under the rock and out of both its mouths; `LegHold` (id 9278) x 944-976.
- The decoy portal of `forest-thicket-cave` (id 9772) x 16-48, y 40-88, over three one-way ledges (ids 9774-9776) with tops y 232, 160 and 88.
- A tree: the trunk (id 7942) x 472 under a broad fine crown (id 7943).
