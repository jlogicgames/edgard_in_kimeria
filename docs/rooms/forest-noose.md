# forest-noose

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 3 of 19 (1282 px, 2 screens, x 0-1282) |
| Role | combination |
| Shape | bumps, two stumps and a step 16 px up over the floor |
| Purpose | Meet the snare: jump the loop, jump the loop under the hive's curtain in its calm, and hold for the jaws; the last snare lies behind a low bat that is jumped. Two thorn roots before the pit ask for one leap more. |
| Introduces | snare |
| Develops | - |
| Combines | snare + hanging-hive: a hero hung in the loop under the hive is stung, so the loop is jumped in the hive's calm and never walked into; snare + leg-hold: the loop lies a stride from the jaws, so the landing waits for the jaws to shut; bat-enemy + snare: the low bat flies over the loop's approach and is jumped; proximity-thorn + snare: the hop over the loop is followed by the leap over the roots, and that one ends short of the pit |
| Repeats | proximity-thorn, honey-fungus |
| Mastered route | 13.62 s from the entrance (`ForestNooseTest.nooseIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.22 s from any of them, and 14.45 to 19.60 s with the longer-warnings assist, the waits included): the first loop jumped, the two roots and the pit, the hive's calm and the second loop, a stump and a step up, the jaws, the bat and the last loop |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who walks into the loop under the hive dies at every start (0 of 300), one who does not wait for the jaws dies at every start (0 of 300) and one who walks into the bat dies at every start (0 of 300) (`ForestNooseTest.nooseKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | snare@172, proximity-thorn@292, hanging-hive@482, snare@482, leg-hold@680, snare@752, leg-hold@830, bat-enemy@1032, snare@1112 |
| Beat time | 13.62 (`ForestNooseTest`) |
| Jumps | 8 (`ForestNooseTest`) |
| Jump chain | 5 beside snare (`ForestNooseTest`) |
| First meeting | snare: beat 1, pocket at x 184, standing in the first loop on safe floor, nothing lethal within 96 px (the nearest lethal thing is the thorn root at x 292, 108 px away, and the pit at x 400 is 216 px away): the tree whips up and holds him, harmless, and lets him down at 3 s (`FirstMeetingPocketTest.forest4NooseTheSnare`, acting `HELD`) |
| Optional | none; no coin and no page. The decoy portal of `forest-noose-den` ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16 @232, @160 and @88, the portal on the top one), off the mastered route |
| D26 | the exit is reachable: the snare never kills by itself and a hung hero is let down at 3 s (D251), the hive and the jaws run on their clocks, and the bat never stops |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | Two stumps 32x32 (x 540 and 1130) and the hive at y 104 with a curtain of 0.9 s in a period of 3.6 s; the bat is low and horizontal, jumped before the last snare (it hung at the hanging height in the drawing and left no way to dodge it in a jump). Jumps 8, chain 5. |
| Landmark | the hive over the bent tree |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1250 px instead of 1300; two stump blocks 32x32, one after the loop under the hive (the chain pit, loop, stump, step) and one that the last loop is jumped onto (x 1130); the hive's period is 3.6 s and its curtain 0.9 s and it hangs at y 104 (higher, it read against the cloud at the contrast gate); the bat is low and horizontal at x 1000-1064 and is jumped before the last snare (the draft's bat at hanging height could not be dodged by a jump). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Three trees since #1033 (D162): the crownless trunk x 474 and two crowned, x 376 and x 888. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the portal of `forest-noose-den` stands on three stacked one-way ledges at room x 16; the foreground `near-fern` and `rise-reeds` moved 112 px left so that none covers a ledge (rule B). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) two thorn roots (x 292, 308) between the first loop and the pit, and 32 px more floor before the bat: 1250 px became 1282 px. The first loop moved 28 px left, to x 172, for the 96 px of its first meeting (D105). Its fungus and its rising swarm stand in `forest-pebble`: with them the route ran over 20 s at 1.5 s a beat. The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D251, D271, D272, D301 |

- `Room` (id 9341), `RoomStart` (id 9342) (8, 256), `RoomExit` (id 9343) x 1250-1266, y 256-304.
- Floors: x 0-400 top y 304, the pit x 400-448, x 448-620 top y 304, x 620-900 top y 288, x 900-1282 top y 304; the stump x 540-572 and x 1162-1194 top y 272; walls (ids 9344, 9345).
- `Snare` (ids 9352, 9353, 9357, 9359) x 172, 482, 752 and 1112, bend left; `HangingHive` (id 9354) x 482, y 104, `period` 3.6, `curtain` 0.9; `LegHold` (ids 9356, 9358) x 680 and x 830; `Bat` (id 9360) x 1032, y 288, horizontal, `offPos` 4.
- Trees: the trunk (id 9355) x 474, crownless; since #1033 the trunk (id 12327) x 376 under a round crown (id 12328) and the trunk (id 12329) x 888 under a fine droop crown (id 12330).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12627, 12628) x 292, 308.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12629 x 964, floor line y 304.
