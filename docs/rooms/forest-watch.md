# forest-watch

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 17 of 19 (1100 px, 1.7 screens, x 0-1100) |
| Role | combination |
| Shape | flat, one floor from end to end with no pit and no step over 16 px (a 16 px stump at each end), and a slab 200 px long, 48 px over the floor, in the middle |
| Purpose | Hop a leg-hold and a snare in one dark spell of the first owl, cross the slab that hides him from both owls, and when the second owl, half a cycle behind the first, has its eyes shut, hop a snare and a leg-hold in its dark and the last stump out of its sight. Two thorn tufts are leapt behind the last stump. |
| Introduces | - |
| Develops | owl: two owls watch the room and their clocks are half a cycle apart, so the dark of one is the open eyes of the other, and the slab between their sights is where the hero rests and waits for the second owl's dark |
| Combines | owl + leg-hold: the jaws stand in the owl's sight and the hop over them is made in one dark spell; owl + snare: the snare stands 95 px after the first jaws so both hops fit one spell (1.9 s of the 2.8 s), and the same pair is met again under the second owl; leg-hold + proximity-thorn: the stump and the tufts behind it follow the jaws at once |
| Repeats | owl, leg-hold, snare, proximity-thorn |
| Mastered route | 12.43 s from the entrance (`ForestWatchTest.watchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.42 s from any of them, and 13.17 to 17.55 s with the longer-warnings assist, the waits included): the stump, then a stop short of the first owl's sight until its eyes are shut, the hop over the jaws and the snare, the walk under the slab, a wait there until the second owl has shut its eyes, the snare, the jaws, the last stump and the tufts; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second owl is met about 6 s in. A hero who does not look at the owls dies at every start (0 of 300) and one who leaves the slab without a look at the second owl passes 40 of 300 (a rhythm obstacle, asserted under half, `ForestWatchTest.watchKillsAHeroWhoDoesNotLook`) |
| Beats | leg-hold@150, snare@235, owl@370, snare@690, owl@700, leg-hold@770, proximity-thorn@984 |
| Beat time | 12.43 (`ForestWatchTest`) |
| Jumps | 6 (`ForestWatchTest`) |
| Jump chain | 3 beside owl (`ForestWatchTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the snare in `forest-noose`, the leg-hold in `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: each owl shuts its eyes every 4 s for 2.8 s, the slab hides the hero from both, the jaws and the snares can be hopped and the stumps are 16 px |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The drawing's pits are a leg-hold and snares (the author, 2026-12-13: shape flat); the hive, the leading stone and the YellowMob are cut; the owls stand 330 px apart so that their sights overlap by 182 px, and a slab 200 px long and 80 px high hides the hero from both there (a slab of 16 px high needed 41 decor exemptions, D281); two 16 px stumps; the room stands 16 px further left than the drawing's place so that the fairy's glint in its middle clears the moon's disc. |
| Landmark | the slab between the two owls |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1100 px instead of 1500 (the draft's 16-20 s did not fit with the jumps D271 asks for); decided by the author 2026-12-13 the shape is `flat`: the draft's two pits are floor traps (leg-hold and snare, twice) and the hive, the leading stone and the yellow mob are cut; the slab is 200 px long, 80 px thick, and covers the whole stretch where both owls see (the owls stand 330 px apart so that the two sights overlap by 182 px only), the room stands after `forest-pale` (the author, 2026-12-13: two `flat` rooms may not be neighbours, D272), so there is no stretch to cross in the dark of both; the stumps give the jumps D271 asks for. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 296 (#1033). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) two thorn tufts (x 984, 1000) between the last stump and the exit. The room keeps its width and is one of the hardest already, so it got no more. The room looks at a piece of the backdrop 160 px further left, so that the wind lights every view beside the new traps (D163). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9629), `RoomStart` (id 9630) (8, 256), `RoomExit` (id 9631) x 1068-1084, y 256-304.
- Floor: x 0-1100 top y 304 (id 9634); stumps (ids 9635, 9637) x 70-102 and x 880-912, top y 288; the slab (id 9636) x 450-650, y 176-256; walls (ids 9632, 9633).
- `Owl` (ids 9638, 9642) x 370 and x 700 (the second 2.0 s behind), snags (ids 9639, 9643); `LegHold` (ids 9640, 9645) x 150 and x 770; `Snare` (ids 9641, 9644) x 235 and x 690.
- A tree (#1033): the trunk (id 9646) x 296 under a round crown (id 9647).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornTuft` (ids 12627, 12628) x 984, 1000.
