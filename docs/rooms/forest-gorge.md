# forest-gorge

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 6 of 18 (1168 px, 1.8 screens, x 0-1168) |
| Role | combination |
| Shape | rise, three steps up from the floor after the platform, so the room ends 48 px higher than it began |
| Purpose | Ride a running platform under a swinging thorn vine by walking back from the vine, climb the steps, and cross a pit by a rotten log when the bat under it is low. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the vine swings through the platform's whole ride, so the hero boards at the near end, walks on the plank with the vine's swing and leaves at the far end; crumble-support + bat-enemy: the rotten log gives only a moment to leave, so the hero takes the log only when the bat under it is low |
| Repeats | bat-enemy, proximity-thorn |
| Mastered route | 14.40 s from the entrance (`Forest4RoomsTest.gorgeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.05 s from any of them, the same with the longer-warnings assist, the waits for the platform and the bat included): board the platform as it comes back, walk back from the vine, leave at the far end, three steps, the pit by the log when the bat is low, the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who rides the platform standing dies at every start (0 of 300) and one who leaves the log without a look at the bat dies from two starts in three (94 of 300 pass: a rhythm obstacle, as the bat of `forest-roots`) (`Forest4RoomsTest.gorgeKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | running-platform@284, thorn-vine@368, crumble-support@796, bat-enemy@892, proximity-thorn@1040 |
| Beat time | 14.40 (`Forest4RoomsTest`) |
| Jumps | 8 (`Forest4RoomsTest`) |
| Jump chain | 4 beside thorn-vine (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the platform, the vine, the rotten log, the bat and the thorn root were all met in `forest-1` to `forest-3` |
| Optional | the Bat ingredient (id 94) on the one-way shelf, x 736, reached from the floor by a rotten log and the shelf (`Forest4RoomsTest.gorgeBatIsReachable`, from sixteen starts); not on the required route; what crumbles on the way stands again when the room is entered again |
| D26 | the exit is reachable: the platform and the vine repeat for ever and the platform comes back to the near bank, the steps are solid and the bat never stops; the Bat is a pickup, never required |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | One running platform with 96 px of travel, not two; the vine hangs at y 204 and its period is the platform's cycle, so a rider always meets it; **the magpie and its cone are cut** (its snag is 200 px tall and reaches the moon on every floor above 304); one rotten log with a vertical bat over a pit that straddles the far edge; three steps up make the room end 48 px higher; the Bat lies on a one-way shelf over the steps, reached by a rotten log (`Forest4RoomsTest.gorgeBatIsReachable`, within 30 s from every start). |
| Landmark | the vine swinging over the platform, and the Bat on the high shelf over the steps |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the magpie is cut (a magpie's snag stands 200 px tall, so on the steps' floor its top lies at y 56 and reads against the moon at the screen's edge, which the contrast gate refuses at every x tried, and a magpie nearer the start would throw its cone on the moving plank); 1168 px instead of 1400; one running platform instead of two, 96 px of travel, and the vine hangs 204 px high over it as in `forest-swing` (the draft's vine at y 40 hung out of reach); the vine's period equals the platform's cycle (3.84 s) so that a hero who stands on the plank meets it at every start; one rotten log with a vertical bat over the pit instead of two logs (the draft's bat crossed the log's column, which the contrast gate refuses); three 16 px steps up (shape rise and the D271 jumps); the Bat lies on a one-way shelf over the steps, reached by a rotten log. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 240 (#1033). |
| Decisions | D72, D105, D220, D228, D229, D271, D272 |

- `Room` (id 9404, `leaves` 10), `RoomStart` (id 9405) (8, 256), `RoomExit` (id 9406) x 1136-1152, y 208-256.
- Floors: x 0-268 top y 304, the pit x 268-460, x 460-508 top y 304, the steps x 508-556 top y 288 and x 556-604 top y 272, x 604-780 top y 256, the pit x 780-900, x 900-1168 top y 256; the vine's rock x 340-420, y 0-192; walls (ids 9407, 9408).
- `Escalator` (id 9417) x 284, y 272, 64 px wide, `offPos` 3 (its left edge runs to x 380); `ThornVine` (id 9418) x 368, y 204, `amplitude` 50, `period` 3.84, `phase` 2.3, `tether` 12; `FallingPlatform` (id 9419) x 692, y 192, a log, and (id 9420) x 796, y 256, a log; `Bat` (id 9421) x 892, y 142 to 242; `ThornRoot` (id 9422) x 1040; the Bat ingredient (id 94) x 760, y 112 on the one-way shelf (id 9416) x 736-800, top y 128.
- A tree: the trunk (id 9423) x 240 under a mirrored fine round crown (id 9424) (#1033).
