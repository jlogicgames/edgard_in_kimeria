# forest-hush

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 1 of 19 (1200 px, 1.9 screens, x 0-1200) |
| Role | combination |
| Shape | ledges, a ledge 32 px high in the owl's sight and a stair of three 16 px steps beside the snail |
| Purpose | Meet the owl: cross its sight in two hops made while its eyes are shut, freeze when the lids stir, then climb a stair of three steps under the snail's line and wait out a leading stone. A second thorn root makes the hop in the owl's sight a longer one. |
| Introduces | owl |
| Develops | - |
| Combines | owl + proximity-thorn: the ledge and the thorn root both stand in the owl's sight, so every move is made in a spell of dark and the root's trigger is taken in one of them; snail + falling-stone: the stair stands in the snail's line, so it is climbed in the reload, and the leading stone's shards lie beyond the stair; proximity-thorn + owl: the two roots stand side by side, so the hop over them starts late and lands late, both in the dark |
| Repeats | yellowmob, proximity-thorn, honey-fungus |
| Mastered route | 14.95 s from the entrance (`ForestHushTest.hushIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.20 s from any of them, and 15.37 to 19.02 s with the longer-warnings assist, the waits included): a stop short of the owl's sight, two hops in its dark spells, the stair in the snail's reload, the wait for the leading stone, the yellow mob struck down |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who does not look at the owl dies at every start (0 of 300) and one who walks on under the leading stone dies at every start (0 of 300) (`ForestHushTest.hushKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | owl@374, proximity-thorn@502, snail@700, falling-stone@970, yellowmob@1130 |
| Beat time | 14.95 (`ForestHushTest`) |
| Jumps | 6 (`ForestHushTest`) |
| Jump chain | 3 beside snail (`ForestHushTest`) |
| First meeting | owl: beat 1, pocket at x 64, on the entrance floor, 346 px from the bird, out of its 256 px of sight: it stands on its bough with its eyes shut and open in turn and never dives (`FirstMeetingPocketTest.forest4HushTheOwl`, acting `OPEN`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the stone falls once and is spent, the snail reloads, and the yellow mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The pit in the owl's sight is a ledge 32 px high; a stair of three 16 px steps stands beside the snail and a stump 32x32 before the last stone (the jumps of D271); the slab is 68 px wide, 64 px clear of the thorn root; the owl stands at x 390 and the thorn root at x 518 (the first-meeting pocket, D105). Dropped for time: 150 px. |
| Landmark | the owl on its bough over the first ledge |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1200 px instead of 1350 (the draft measured over 20 s with the jumps D271 asks for); the pit in the owl's sight is a ledge 32 px high and the slab over the snail's line is 68 px wide, 64 px clear of the thorn root; a stair of three 16 px steps stands beside the snail, and a stump block 32x32 before the last stone, for the jumps and the shape; the owl stands at x 390 (the draft's x 560) so that the entrance is out of its sight, and the thorn root at x 518 (the draft's 640 less the shift) lies 96 px from the owl's body for the pocket of the first meeting (D105). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two crowned trees (D162, #1033), x 256 and x 1072. Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) one thorn root more, x 502, beside the one at x 518: one hop clears both. The owl and its snag moved 16 px left, to x 374 and x 342, so that the first meeting keeps its 96 px from the nearest root (D105), the snag hangs 32 px higher, for it stands on the step now, and the first tree moved 8 px left (x 248) to keep the crown 12 px from the bird. Measured once more; the room keeps its width. The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9300), `RoomStart` (id 9301) (8, 256), `RoomExit` (id 9302) x 1168-1184, y 256-304.
- Floors: x 0-270 top y 304, the ledge x 270-366 top y 272, x 366-730 top y 304, the stair x 730-778 top y 288, x 778-826 top y 272 and x 826-874 top y 256, x 874-1200 top y 304; the slab x 598-666, y 240-256; the stump x 1040-1072 top y 272; walls (ids 9303, 9304).
- `Owl` (id 9314) x 374, y 112, on the snag (id 9315) x 342; `ThornRoot` (id 9316) x 518; `Snail` (id 9317) x 700; `FallingStone` (id 9318) x 970, `ahead`; `YellowMob` (id 9319) x 1130, `offNeg` 2, `offPos` 2.
- Trees (#1033): the trunk (id 9320) x 248 under a mirrored fine broad crown (id 9321), and the trunk (id 12325) x 1072 under a fine round crown (id 12326).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (id 12627) x 502.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12628 x 432, floor line y 304; id 12629 x 144, floor line y 304.
