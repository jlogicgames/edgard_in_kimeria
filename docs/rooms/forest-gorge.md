# forest-gorge

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 6 of 19 (1264 px, 2 screens, x 0-1264) |
| Role | combination |
| Shape | rise, three steps up from the floor after the platform, so the room ends 48 px higher than it began |
| Purpose | Ride a running platform under a swinging thorn vine by walking back from the vine, climb the steps, and cross a pit by a rotten log when the bat under it is low. Three thorn roots stand before the platform, and the upper floor holds a low swarm and three roots in a row. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the vine swings through the platform's whole ride, so the hero boards at the near end, walks on the plank with the vine's swing and leaves at the far end; crumble-support + bat-enemy: the rotten log gives only a moment to leave, so the hero takes the log only when the bat under it is low; proximity-thorn + running-platform: the leap over the roots ends where the platform is boarded; mosquito-swarm + proximity-thorn: two leaps in a row, the landing of the first is the run-up of the second |
| Repeats | bat-enemy, proximity-thorn, mosquito-swarm, honey-fungus |
| Mastered route | 14.93 s from the entrance (`ForestGorgeTest.gorgeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.55 s from any of them, and 14.93 to 19.55 s with the longer-warnings assist, the waits included): the three roots, board the platform as it comes back, walk back from the vine, leave at the far end, three steps, the pit by the log when the bat is low, the low swarm, the last three roots |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 14 s into the route. A hero who rides the platform standing dies at every start (0 of 300) and one who leaves the log without a look at the bat dies from two starts in three (94 of 300 pass: a rhythm obstacle, as the bat of `forest-roots`) (`ForestGorgeTest.gorgeKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | proximity-thorn@140, running-platform@284, thorn-vine@368, crumble-support@796, bat-enemy@892, mosquito-swarm@984, proximity-thorn@1120 |
| Beat time | 14.93 (`ForestGorgeTest`) |
| Jumps | 9 (`ForestGorgeTest`) |
| Jump chain | 4 beside thorn-vine (`ForestGorgeTest`) |
| First meeting | none required: nothing is introduced; the platform, the vine, the rotten log, the bat and the thorn root were all met in `forest-1` to `forest-3` |
| Optional | the Bat ingredient (id 94) on the one-way shelf, x 736, reached from the floor by a rotten log and the shelf (`ForestGorgeTest.gorgeBatIsReachable`, from sixteen starts); not on the required route; what crumbles on the way stands again when the room is entered again |
| D26 | the exit is reachable: the platform and the vine repeat for ever and the platform comes back to the near bank, the steps are solid and the bat never stops; the Bat is a pickup, never required |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | One running platform with 96 px of travel, not two; the vine hangs at y 204 and its period is the platform's cycle, so a rider always meets it; **the magpie and its cone are cut** (its snag is 200 px tall and reaches the moon on every floor above 304); one rotten log with a vertical bat over a pit that straddles the far edge; three steps up make the room end 48 px higher; the Bat lies on a one-way shelf over the steps, reached by a rotten log (`ForestGorgeTest.gorgeBatIsReachable`, within 30 s from every start). |
| Landmark | the vine swinging over the platform, and the Bat on the high shelf over the steps |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the magpie is cut (a magpie's snag stands 200 px tall, so on the steps' floor its top lies at y 56 and reads against the moon at the screen's edge, which the contrast gate refuses at every x tried, and a magpie nearer the start would throw its cone on the moving plank); 1168 px instead of 1400; one running platform instead of two, 96 px of travel, and the vine hangs 204 px high over it as in `forest-swing` (the draft's vine at y 40 hung out of reach); the vine's period equals the platform's cycle (3.84 s) so that a hero who stands on the plank meets it at every start; one rotten log with a vertical bat over the pit instead of two logs (the draft's bat crossed the log's column, which the contrast gate refuses); three 16 px steps up (shape rise and the D271 jumps); the Bat lies on a one-way shelf over the steps, reached by a rotten log. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 240 (#1033). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) three roots (x 140, 156, 172), and on 96 px of new upper floor a low swarm (x 984) and two roots before the last one (x 1120, 1152): 1168 px became 1264 px. No second tree: a crown over the upper floor hangs before the moon. The room looks at a piece of the backdrop 56 px further left, so that the wind lights every view beside the new traps (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D228, D229, D271, D272, D301 |

- `Room` (id 9404), `RoomStart` (id 9405) (8, 256), `RoomExit` (id 9406) x 1232-1248, y 208-256.
- Floors: x 0-268 top y 304, the pit x 268-460, x 460-508 top y 304, the steps x 508-556 top y 288 and x 556-604 top y 272, x 604-780 top y 256, the pit x 780-900, x 900-1264 top y 256; the vine's rock x 340-420, y 0-192; walls (ids 9407, 9408).
- `Escalator` (id 9417) x 284, y 272, 64 px wide, `offPos` 3 (its left edge runs to x 380); `ThornVine` (id 9418) x 368, y 204, `amplitude` 50, `period` 3.84, `phase` 2.3, `tether` 12; `FallingPlatform` (id 9419) x 692, y 192, a log, and (id 9420) x 796, y 256, a log; `Bat` (id 9421) x 892, y 142 to 242; `ThornRoot` (id 9422) x 1136; the Bat ingredient (id 94) x 760, y 112 on the one-way shelf (id 9416) x 736-800, top y 128.
- A tree: the trunk (id 9423) x 240 under a mirrored fine round crown (id 9424) (#1033).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12627, 12628, 12629, 12631, 12632) x 140, 156, 172, 1120, 1152; `MosquitoSwarm` (id 12630) x 984, low, y 224, `offPos` 2.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12633 x 112, floor line y 304.
