# forest-noose

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 3 of 18 (1250 px, 2 screens, x 0-1250) |
| Role | combination |
| Shape | bumps, two stumps and a step 16 px up over the floor |
| Purpose | Meet the snare: jump the loop, jump the loop under the hive's curtain in its calm, and hold for the jaws; the last snare lies behind a low bat that is jumped. |
| Introduces | snare |
| Develops | - |
| Combines | snare + hanging-hive: a hero hung in the loop under the hive is stung, so the loop is jumped in the hive's calm and never walked into; snare + leg-hold: the loop lies a stride from the jaws, so the landing waits for the jaws to shut; bat-enemy + snare: the low bat flies over the loop's approach and is jumped |
| Mastered route | 13.35 s from the entrance (`Forest4RoomsTest.nooseIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.98 s from any of them (18.20 before #977 PR 7d), and 14.18 to 19.40 (19.10) s with the longer-warnings assist, the waits for the hive, the jaws and the bat included): the first loop jumped, the hive's calm and the second loop, a stump and a step up, the jaws, the bat and the last loop |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who walks into the loop under the hive dies at every start (0 of 300), one who does not wait for the jaws dies at every start (0 of 300) and one who walks into the bat dies at every start (0 of 300) (`Forest4RoomsTest.nooseKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | snare@200, snare@482, hanging-hive@482, leg-hold@680, snare@752, leg-hold@830, bat-enemy@1000, snare@1080 |
| Beat time | 13.35 (`Forest4RoomsTest`) |
| Jumps | 7 (`Forest4RoomsTest`) |
| Jump chain | 4 beside snare (`Forest4RoomsTest`) |
| First meeting | snare: beat 1, pocket at x 212, standing in the first loop on safe floor, nothing lethal within 96 px (the pit is 188 px away): the tree whips up and holds him, harmless, and lets him down at 3 s (`FirstMeetingPocketTest.forest4NooseTheSnare`, acting `HELD`) |
| Optional | none; no coin and no page. The decoy portal of `forest-noose-den` ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16 @232, @160 and @88, the portal on the top one), off the mastered route |
| D26 | the exit is reachable: the snare never kills by itself and a hung hero is let down at 3 s (D251), the hive and the jaws run on their clocks, and the bat never stops |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | Two stumps 32x24 (x 540 and 1130) and the hive at y 104 with a curtain of 0.9 s in a period of 3.6 s; the bat is low and horizontal, jumped before the last snare (it hung at the hanging height in the drawing and left no way to dodge it in a jump). Jumps 7, chain 4. |
| Landmark | the hive over the bent tree |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1250 px instead of 1300; two stump blocks 32x24, one after the loop under the hive (the chain pit, loop, stump, step) and one that the last loop is jumped onto (x 1130); the hive's period is 3.6 s and its curtain 0.9 s and it hangs at y 104 (higher, it read against the cloud at the contrast gate); the bat is low and horizontal at x 1000-1064 and is jumped before the last snare (the draft's bat at hanging height could not be dodged by a jump). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Three trees since #1033 (D162): the crownless trunk x 474 and two crowned, x 376 and x 888. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the portal of `forest-noose-den` stands on three stacked one-way ledges at room x 16; the foreground `near-fern` and `rise-reeds` moved 112 px left so that none covers a ledge (rule B). |
| Decisions | D72, D105, D220, D221, D228, D251, D271, D272 |

- `Room` (id 9341, `leaves` 10), `RoomStart` (id 9342) (8, 256), `RoomExit` (id 9343) x 1218-1234, y 256-304.
- Floors: x 0-400 top y 304, the pit x 400-448, x 448-620 top y 304, x 620-900 top y 288, x 900-1250 top y 304; the stump x 540-572 and x 1130-1162 top y 280; walls (ids 9344, 9345).
- `Snare` (ids 9352, 9353, 9357, 9359) x 200, 482, 752 and 1080, bend left; `HangingHive` (id 9354) x 482, y 104, `period` 3.6, `curtain` 0.9; `LegHold` (ids 9356, 9358) x 680 and x 830; `Bat` (id 9360) x 1000, y 288, horizontal, `offPos` 4.
- Trees: the trunk (id 9355) x 474, crownless; since #1033 the trunk (id 12327) x 376 under a round crown (id 12328) and the trunk (id 12329) x 888 under a fine droop crown (id 12330).
