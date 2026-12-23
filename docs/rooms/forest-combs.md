# forest-combs

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 12 of 19 (1062 px, 1.7 screens, x 0-1062) |
| Role | combination |
| Shape | shaft, two lifts take the hero 64 and 48 px up by a route that is mostly vertical, and a drop of 112 px brings him back to the floor |
| Purpose | Board a lift, leave it at the top only while the hive over the landing is clear, take a second lift higher, drop to the floor, strike the spider as it recovers, wait for the jaws, wait for the leading stone and strike the red mob. A low swarm is leapt before the first lift, and three thorn roots stand between the drop and the jaws. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + hanging-hive: the first lift tops out where the hive's band falls, so the hop off it is made only in the hive's calm, and the hop onto the second lift follows within a step; leg-hold + spider: the jaws stand inside the spider's range, so a hero who waits for them without striking it is bitten; mosquito-swarm + running-platform: he leaps the swarm and lands at the lip, where the lift must be waited for; proximity-thorn + leg-hold: the leap over the roots ends short of the jaws |
| Repeats | running-platform, hanging-hive, spider, leg-hold, falling-stone, redmob, mosquito-swarm, proximity-thorn, honey-fungus |
| Mastered route | 14.52 s from the entrance (`ForestCombsTest.combsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.38 s from any of them, and 15.18 to 19.97 s with the longer-warnings assist, the waits included): a stump, the low swarm, the hop onto the first lift, the hop off it in the hive's calm, a stump, the second lift, the drop, the three roots, the spider baited and struck in its recovery, the jaws shut, the leading stone and the red mob struck down; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 14 s into the route. A hero who walks into the spider, one who does not strike the red mob and one who walks on under the leading stone die at every start (0 of 300 each, `ForestCombsTest.combsKillsAHeroWhoLeavesOutAnAnswer`); one who hops off the first lift with no look at the hive and one who crosses the jaws without waiting pass part of the starts, rhythm obstacles (asserted under three quarters of the sample) |
| Beats | mosquito-swarm@136, running-platform@216, hanging-hive@300, running-platform@408, proximity-thorn@648, leg-hold@796, spider@836, falling-stone@934, redmob@992 |
| Beat time | 14.52 (`ForestCombsTest`) |
| Jumps | 7 (`ForestCombsTest`) |
| Jump chain | 5 beside hanging-hive (`ForestCombsTest`) |
| First meeting | none required: nothing is introduced; the lift, the hive, the spider, the leg-hold, the stone and the red mob were all met earlier |
| Optional | none in the room; no coin and no page. The decoy portal of `forest-combs-cave` ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands over the entrance on three stacked one-way ledges (x 16-48 @232, x 16-112 @160 and x 16-144 @88), 72 px apart, off the route: no running jump from the floor or from the stump reaches the top (`Forest4CombsCaveTest`) |
| D26 | the exit is reachable: the lifts run all the time, the hive is calm most of its cycle, the spider can be struck, the jaws shut and the leading stone falls once and is spent |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The lifts rise 48 px each over pits and the ledges stand at 240 and 192; **one hive** over the first lift's landing (the second hive is cut: its trunk failed the contrast gate and a second wait cost 2 s); no ceiling block and no spider on a thread: a floor spider stands over the leg-hold; a leading stone 150 px before the RedMob. |
| Landmark | the two lifts and the hive over the first |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 950 px instead of 1150 and rises of 64 and 48 px instead of 88 and 80 (a lift costs a wait and a ride, and the draft's route ran past 20 s); no ceiling block and no thread drop: a floor spider with a range stands over the jaws instead, and a leading stone before the red mob stops a runner who passes the rest, the second hive of the draft is cut (its trunk stood over the moon where the contrast gate refuses a trunk, and a second wait cost 2 s of the 20); the hives hang over the landings of the lifts. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 330. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the foreground's `near-fern` stands at x -200 (not -88) and its `rise-reeds` at -160 (not -58) so that no piece covers a ledge (rule B); Beats, Beat time (12.92 s), Jumps, the first meeting and the blind-runner share (0 of 100) are unchanged. Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) a low swarm (x 136) on 48 px of new floor before the first lift, and three roots (x 648, 672, 696) on 64 px more behind the drop: 950 px became 1062 px. The jaws, the spider and the leading stone moved 12 to 24 px further than the floor did, so that the leap over the roots has its landing. The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D115, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9525), `RoomStart` (id 9526) (8, 256), `RoomExit` (id 9527) x 1030, y 256.
- Floors: x 0-200 top y 304, the ledge x 288-400 top y 240, the platform x 480-560 top y 192, x 560-1062 top y 304; stumps x 64-96 and x 348-380 (top y 272 and 224) and a hidden block x 288-400, y 288-304 inside the ledge, on which the hive's trunk and the tree stand (its top must lie in the room, D162); walls (ids 9528, 9529).
- `Escalator` (ids 9537, 9538) x 216 and x 408, vertical, 48 px of travel up; `HangingHive` (id 9539) x 300, y 96, on its trunk (id 9540), `period` 3.6, `curtain` 0.9; `Spider` (id 9541) x 836, `offNeg` 2; `LegHold` (id 9542) x 796; `FallingStone` (id 9543) x 934, `ahead`; `RedMob` (id 9544) x 992.
- A tree: the trunk (id 9545) x 378 under a round crown (id 9546), on the ledge.
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12627, 12628, 12629) x 648, 672, 696; `MosquitoSwarm` (id 12630) x 136, low, y 272, `offPos` 1.

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12633 x 908, floor line y 304.
