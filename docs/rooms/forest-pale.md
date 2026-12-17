# forest-pale

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 16 of 19 (1080 px, 1.7 screens, x 0-1080) |
| Role | combination |
| Shape | shelves, two one-way stones flush with the floor over the last pit (the room also has two pits and a 32 px and a 48 px step up) |
| Purpose | Cross a bramble's lane to a 32 px ledge in its rest, hop a rotten log over a pit to land beside a second arm and cross that in its rest to the next ledge, pass a lance root in its calm, and hop the last pit over its stones as the bat rises and falls. |
| Introduces | - |
| Develops | - |
| Combines | bramble + crumble-support: the log holds only moments, so the hero cannot wait on it and lands beside the second arm, whose clock he has read from the first ledge; clocked-column + bat-enemy: a lance root at the last pit's lip and a bat over its stones, both read before the hop |
| Repeats | bramble, crumble-support, clocked-column, bat-enemy |
| Mastered route | 11.47 s from the entrance (`ForestPaleTest.paleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.87 s from any of them, and the same with the longer-warnings assist, the waits included): wait for the first arm's rest and hop the 32 px step, hop the log and the pit as the second arm rests, cross its lane and hop up the ledge, drop to the floor, pass the lance root in its calm, hop the stone and the pit as the bat is low |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second arm is met about 4 s in. A hero who does not wait for the lance root dies at every start (0 of 300), one who crosses the arms without looking passes 73 of 300 and one who does not look at the bat 136 of 300 (rhythm obstacles, asserted under a third and under a half, `ForestPaleTest.paleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | bramble@236, crumble-support@444, bramble@548, clocked-column@868, bat-enemy@984 |
| Beat time | 11.47 (`ForestPaleTest`) |
| Jumps | 6 (`ForestPaleTest`) |
| Jump chain | 3 beside bramble (`ForestPaleTest`) |
| First meeting | none required: nothing is introduced; the bramble was met in `forest-3`, the lance root, the rotten log and the bat earlier in `forest-4` |
| Optional | none in the room; no coin and no page. The soft cave `forest-pale-cave` (page 6, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) is entered by a decoy portal on two stacked one-way ledges over the 224 px block (x 620-748 @152 and @80); the room's route is unchanged (11.47 s) |
| D26 | the exit is reachable: both arms have a rest in every cycle, the log holds long enough for the hop onto the ledge, the lance root has a calm and the bat is low for the hop |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The ground rises 32 px and then 48 px at the arms' faces and drops 80 px; the second arm is 92 px long and lies over the landing beside the log; the lance root's jet lasts 1.5 s; the last pit holds two one-way stones flush with the floor; the drawing's log 556-604 is a log at x 444 over a 110 px pit. |
| Landmark | the second arm over the landing beyond the log and the stones over the last pit |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1080 px instead of 1300; the ground steps up 32 px and 48 px (the arms stand at the faces) and drops 80 px after the second ledge; the lance root's jet lasts 1.5 s of a 3.2 s cycle; two one-way stones lie over the last pit. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave portal stands on two stacked ledges over the high block (x 664 @152 and x 620 @80), not over the entrance (the entrance tree's crown is there); the foreground `near-fern` at x 727 was removed so that none sweeps over the upper ledge (rule B). |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 9609), `RoomStart` (id 9610) (8, 256), `RoomExit` (id 9611) x 1048-1064, y 256-304.
- Floors: x 0-300 top y 304 (id 9614), x 300-410 and x 520-640 top y 272 (ids 9615, 9616, the pit between them x 410-520 with the log), x 640-740 top y 224 (id 9617, the ledge), x 740-920 top y 304 (id 9618) and x 1016-1080 top y 304 (id 9619); one-way stones (ids 9620, 9621) x 928-960 and x 976-1008, top y 304; walls (ids 9612, 9613).
- `Bramble` (ids 9622, 9624) x 236 (floor 304, root right at the ledge face x 300, 64 px) and x 548 (floor 272, root right at x 640, 92 px); `FallingPlatform` log (id 9623) x 444; `LanceRoot` (id 9625) x 868; `Bat` (id 9626) x 984, vertical, 100 px.
- A tree (#1033): the trunk (id 9627) x 312 under a fine broad crown (id 9628). It stood at x 296 with its foot behind the first step; since [#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100) it stands on the step.
- The left edge of the first step (x 300) is drawn by the layer `play-aside-12`, 12 px off the tile columns, so the first bramble grows from the side that is drawn (D299).
