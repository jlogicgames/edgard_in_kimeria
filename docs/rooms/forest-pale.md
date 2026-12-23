# forest-pale

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 16 of 19 (1256 px, 2 screens, x 0-1256) |
| Role | combination |
| Shape | shelves, two one-way stones flush with the floor over the last pit (the room also has two pits and a 32 px and a 48 px step up) |
| Purpose | Cross a bramble's lane to a 32 px ledge in its rest, hop a rotten log over a pit to land beside a second arm and cross that in its rest to the next ledge, pass a lance root in its calm, and hop the last pit over its stones as the bat rises and falls. Two thorn roots with a tuft behind them and a low swarm are leapt before the first arm, and two more roots with a tuft before the lance root. |
| Introduces | - |
| Develops | - |
| Combines | bramble + crumble-support: the log holds only moments, so the hero cannot wait on it and lands beside the second arm, whose clock he has read from the first ledge; clocked-column + bat-enemy: a lance root at the last pit's lip and a bat over its stones, both read before the hop; proximity-thorn + mosquito-swarm + bramble: two leaps in a row end at the edge of the arm's lane; proximity-thorn + clocked-column: the second leap lands between the last tuft and the lance root, where he waits for its calm |
| Repeats | bramble, crumble-support, clocked-column, bat-enemy, mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 12.23 s from the entrance (`ForestPaleTest.paleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.63 s from any of them, and 12.23 to 18.63 s with the longer-warnings assist, the waits included): the roots, the tuft and the leap over the low swarm (it leaves 14 px under it, too little to pass beneath), the first arm's rest and the 32 px step, the log and the pit as the second arm rests, its lane and the hop up the ledge, the drop to the floor, the leap over roots and tuft, the lance root in its calm, the stone and the pit as the bat is low |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second arm is met about 5 s in. A hero who does not wait for the lance root dies at every start (0 of 300), one who crosses the arms without looking passes 81 of 300 and one who does not look at the bat 125 of 300 (rhythm obstacles, asserted under a third and under a half, `ForestPaleTest.paleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | proximity-thorn@110, mosquito-swarm@236, bramble@332, crumble-support@540, bramble@644, proximity-thorn@935, clocked-column@1044, bat-enemy@1160 |
| Beat time | 12.23 (`ForestPaleTest`) |
| Jumps | 8 (`ForestPaleTest`) |
| Jump chain | 3 beside bramble (`ForestPaleTest`) |
| First meeting | none required: nothing is introduced; the bramble was met in `forest-3`, the lance root, the rotten log and the bat earlier in `forest-4` |
| Optional | none in the room; no coin and no page. The soft cave `forest-pale-cave` (page 6, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) is entered by a decoy portal on two stacked one-way ledges over the 224 px block (x 716-844 @152 and @80); off the route |
| D26 | the exit is reachable: both arms have a rest in every cycle, the log holds long enough for the hop onto the ledge, the lance root has a calm and the bat is low for the hop |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The ground rises 32 px and then 48 px at the arms' faces and drops 80 px; the second arm is 92 px long and lies over the landing beside the log; the lance root's jet lasts 1.5 s; the last pit holds two one-way stones flush with the floor; the drawing's log 556-604 is a log at x 444 over a 110 px pit. |
| Landmark | the second arm over the landing beyond the log and the stones over the last pit |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1080 px instead of 1300; the ground steps up 32 px and 48 px (the arms stand at the faces) and drops 80 px after the second ledge; the lance root's jet lasts 1.5 s of a 3.2 s cycle; two one-way stones lie over the last pit. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave portal stands on two stacked ledges over the high block (x 664 @152 and x 620 @80), not over the entrance (the entrance tree's crown is there); the foreground `near-fern` at x 727 was removed so that none sweeps over the upper ledge (rule B). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) two roots and a tuft (x 110, 126, 142) and a low swarm (x 236) on 96 px of new floor before the first arm, and two roots and a tuft (x 935, 951, 967) on 80 px before the lance root, three thorns in a leap at most: 1080 px became 1256 px. The second arm's phase is 2.0 s (was 1.2), so that the route stays under 20 s and an answer left out is still punished. The measured hero takes shorter safe windows than before: he crosses the second arm when it rests for 0.8 s more (was 1.0) and passes the lance root when it is calm for 0.5 s more (was 0.7); the arm and the root keep their own rest and calm. The tree moved from x 408 to x 452, the middle of the first step, and the room looks at a piece of the backdrop 672 px further left, where the tree and the high shelf keep their contrast limits and the wind lights the middle view (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D271, D272, D301 |

- `Room` (id 9609), `RoomStart` (id 9610) (8, 256), `RoomExit` (id 9611) x 1224-1240, y 256-304.
- Floors: x 0-396 top y 304 (id 9614), x 396-506 and x 616-736 top y 272 (ids 9615, 9616, the pit between them x 506-616 with the log), x 736-836 top y 224 (id 9617, the ledge), x 836-1096 top y 304 (id 9618) and x 1192-1256 top y 304 (id 9619); one-way stones (ids 9620, 9621) x 1104-1136 and x 1152-1184, top y 304; walls (ids 9612, 9613).
- `Bramble` (ids 9622, 9624) x 332 (floor 304, root right at the ledge face x 396, 64 px) and x 644 (floor 272, root right at x 736, 92 px); `FallingPlatform` log (id 9623) x 540; `LanceRoot` (id 9625) x 1044; `Bat` (id 9626) x 1160, vertical, 100 px.
- A tree (#1033): the trunk (id 9627) x 452 under a fine broad crown (id 9628), on the first step (D301).
- The left edge of the first step (x 396) is drawn by the layer `play-aside-12`, 12 px off the tile columns, so the first bramble grows from the side that is drawn (D299).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12631, 12632, 12627, 12628) x 110, 126, 935, 951; `ThornTuft` (ids 12629, 12630) x 142, 967; `MosquitoSwarm` (id 12633) x 236, low, y 272, `offPos` 1.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12638 x 304, floor line y 304; id 12639 x 904, floor line y 304.
