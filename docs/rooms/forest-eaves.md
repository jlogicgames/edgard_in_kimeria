# forest-eaves

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 2 of 19 (1376 px, 2.1 screens, x 0-1376) |
| Role | combination |
| Shape | pits, two pits crossed by a rotten log each, with an islet between |
| Purpose | Cross two pits on rotten logs in the owl's dark, freeze on an islet under a swarm that rises and falls, jump a low bat and wait for a leading stone. The entrance now holds two tufts and three roots, each group one leap inside the owl's dark, and a low swarm is leapt between the logs and the bat. |
| Introduces | - |
| Develops | owl: the sight is crossed by hops from log to islet and from islet to log, two in a spell of dark, never a wait on a log |
| Combines | owl + crumble-support: a log gives way under a hero who stands on it, so the hops run in one spell of dark and every stop is on the ground or the islet; mosquito-swarm + owl: the swarm rises over the islet, so the hero stands on its left half and crosses while it is high; bat-enemy + falling-stone: the low bat is jumped, and a leading stone lands beyond it; owl + proximity-thorn: both groups stand in the owl's sight, so each leap is begun only when the dark outlasts it; mosquito-swarm + bat-enemy: the low swarm is leapt and the low bat is jumped right after it |
| Repeats | mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 13.78 s from the entrance (`ForestEavesTest.eavesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.48 s from any of them, and 14.18 to 18.98 s with the longer-warnings assist, the waits included): the tufts and the roots, one leap each in the owl's dark, log and islet in one spell of dark, a wait for the swarm, islet and log and ground, the first block, the low swarm leapt, the low bat jumped, the second block, the leading stone |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 16 s into the route. A hero who does not look at the owl dies at every start (0 of 300) and one who walks into the low bat dies at every start (0 of 300) (`ForestEavesTest.eavesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | proximity-thorn@104, owl@330, crumble-support@408, mosquito-swarm@580, crumble-support@672, mosquito-swarm@904, bat-enemy@1056, falling-stone@1296 |
| Beat time | 13.78 (`ForestEavesTest`) |
| Jumps | 7 (`ForestEavesTest`) |
| Jump chain | 3 beside mosquito-swarm (`ForestEavesTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the logs in `forest-2`, the swarm in `forest-hollow` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the swarm rises and falls without end, the logs stand again when the room is entered again, and the stone falls once and is spent |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | Two rotten logs, not four (one dark spell holds two jumps), the islet 528-648; the owl at x 330 so the second chain is out of its sight; the swarm over the islet's right half; the vertical bat became a low horizontal bat at y 272 that is jumped (the vertical one never killed a walker); two blocks 32x32 for the jumps; the RedMob is cut. |
| Landmark | the owl over two rotten logs and a swarm over the islet |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1200 px instead of 1250; two rotten logs instead of four (a dark spell holds two jumps at most and a jump takes 0.9 s); the islet is 120 px wide; the owl stands at x 330 (the draft's x 640) so that the second chain is out of its sight and the entrance holds a pocket; the swarm hangs over the islet's right half; the vertical bat became a low horizontal one that is jumped (the vertical bat kept the owl's phase and never killed a walker); two blocks 32x32 were added for the jumps of D271; the RedMob at the end is cut (time). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 256 (#1033). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) two thorn tufts (x 104, 136), three thorn roots (x 208, 234, 260) and a low swarm (x 904) on a new stretch of 176 px before the bat: 1200 px became 1376 px. The stretch stands after the first block, not before it as first drawn, because there it parted the chain of jumps beside the logs. No second tree: from x 375 on every crown hangs before the moon at some camera and is over the decor limit. The room looks at a piece of the backdrop 240 px further left, so that the wind lights every view beside the new traps (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9322), `RoomStart` (id 9323) (8, 256), `RoomExit` (id 9324) x 1344-1360, y 256-304.
- Floors: x 0-340 and x 528-648 (the islet) and x 748-1376 top y 304, the pits between; blocks 32x32 at x 784 and x 1148 (top y 272); walls (ids 9325, 9326).
- `FallingPlatform` (ids 9332, 9333) x 408 and x 672, y 320, logs; `Owl` (id 9334) x 330, y 104, on the snag (id 9335) x 298; `MosquitoSwarm` (id 9336) x 580, `isVertical`, `offPos` 5.25; `Bat` (id 9337) x 1056, y 288, horizontal, `offPos` 3; `FallingStone` (id 9338) x 1296, `ahead`.
- A tree: the trunk (id 9339) x 256 under a mirrored round crown (id 9340) (#1033).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12629, 12630, 12631) x 208, 234, 260; `ThornTuft` (ids 12627, 12628) x 104, 136; `MosquitoSwarm` (id 12632) x 904, low, y 272, `offPos` 3.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12635 x 180, floor line y 304.
