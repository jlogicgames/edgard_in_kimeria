# forest-wake

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 15 of 19 (1218 px, 1.9 screens, x 0-1218) |
| Role | combination |
| Shape | flat, one floor from end to end with no pit and no step over 16 px (a 16 px stump at x 70 and x 802), and a ceiling 208 px long, 48 px over the floor, in the middle |
| Purpose | Hop a leg-hold and a snare in one dark spell of the owl, slip under the ceiling that hides him from it, strike the hedgehog when it has unrolled, hop the thorn root and the stump, jump the low bat and hop the last jaws. A swarm rises and falls behind the snare, the thorn root has become two, and a low swarm is leapt behind the last jaws. |
| Introduces | - |
| Develops | owl: the owl watches only the first stretch, and the ceiling is the place the hero reaches in its dark and rests in |
| Combines | owl + leg-hold: the jaws and the snare stand in the owl's sight, one dark spell holds both hops, and a hero who walks into the owl's open eyes is seen, hedgehog + ceiling: the hedgehog stands under a 48 px roof where it cannot be hopped, and it rolls up as the hero comes, so he waits for it to unroll and strikes it soft, bat-enemy + thorn-root: the root and the stump come first and the low bat after them is jumped as it turns; owl + mosquito-swarm: the swarm hangs between the snare and the ceiling, in the owl's sight, so the way under it needs the dark and the swarm high; leg-hold + mosquito-swarm: the hop over the last jaws ends where the leap over the low swarm begins |
| Repeats | owl, leg-hold, snare, hedgehog, proximity-thorn, bat-enemy, mosquito-swarm, honey-fungus |
| Mastered route | 13.97 s from the entrance (`ForestWakeTest.wakeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.00 s from any of them, and 13.05 to 18.70 s with the longer-warnings assist, the waits included): the stump, a stop short of the owl's sight, the hops over the jaws and the snare, the way under the risen swarm in the dark, the walk under the ceiling, the hedgehog struck when it has unrolled, the two roots, the stump, the low bat jumped as it turns, the last jaws and the low swarm; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the hedgehog is met about 6 s in. A hero who walks on into the hedgehog and one who walks into the low bat die at every start (0 of 300 each) and one who does not look at the owl dies at all but 4 of 300 (`ForestWakeTest.wakeKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | leg-hold@150, snare@245, mosquito-swarm@340, owl@370, hedgehog@560, proximity-thorn@694, bat-enemy@860, leg-hold@970, mosquito-swarm@1104 |
| Beat time | 13.97 (`ForestWakeTest`) |
| Jumps | 6 (`ForestWakeTest`) |
| Jump chain | 3 beside owl (`ForestWakeTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the hedgehog in `forest-3`, the thorn root, the leg-hold and the snare earlier |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s for 2.8 s, the hedgehog unrolls every cycle and is soft when struck, the root, the stump and the jaws can be hopped and the bat turns |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The drawing's pit and hollow are a leg-hold, a snare and a stump; **the rolling trunk is cut** (author, 2026-12-13: a trunk needs a hollow 48 px deep, which is a step, so a room with it cannot be flat) and a thorn root takes its place; the RedMob is cut; the hedgehog stands under a ceiling 208 px long, out of the owl's sight; the bat is low and horizontal and jumped. Wake comes before pale so that watch and wake are not neighbours of one shape (D272). |
| Landmark | the ceiling over the hedgehog |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft). Deviations from the draft, decided by the author 2026-12-13: the shape is `flat`, so the draft's pit and hollow are floor traps (a leg-hold and a snare, a thorn root and a stump) and the rolling trunk and its hollow are cut (a trunk needs a 48 px hollow, which is a step), the thorn root stands in its place. 1090 px instead of 1500, the red mob is cut, the room stands before `forest-pale` and not after `forest-watch` (the author, 2026-12-13: two `flat` rooms may not be neighbours, D272), the hedgehog stands under a 208 px ceiling out of the owl's sight (on open floor it is passed while soft and was no obstacle), the bat is low and horizontal and is jumped. Built, measured with a scripted hero, not yet played. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 296 (#1033). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) a rising swarm (x 340), one root beside the old one (x 694), and a low swarm (x 1104) on 128 px of new floor before the exit: 1090 px became 1218 px. The low swarm was meant for `forest-flight`, where nothing may keep a clock beside the wall (D252). A second tree, the trunk x 1062 under a droop crown, stands before the exit (D162). The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272, D301 |

- `Room` (id 9590), `RoomStart` (id 9591) (8, 256), `RoomExit` (id 9592) x 1186-1202, y 256-304.
- Floor: x 0-1218 top y 304 (id 9595), stumps (ids 9596, 9598) x 70-102 and x 802-834, top y 288, ceiling (id 9597) x 410-618, y 176-256, walls (ids 9593, 9594).
- `Owl` (id 9599) x 370, snag (id 9600), `LegHold` (ids 9601, 9606) x 150 and x 970, `Snare` (id 9602) x 245, `Hedgehog` (id 9603) x 560, `ThornRoot` (id 9604) x 710, `Bat` (id 9605) x 860, horizontal, 48 px.
- A tree (#1033): the trunk (id 9607) x 296 under a round crown (id 9608).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (id 12627) x 694; `MosquitoSwarm` (id 12628) x 340, rising, y 188 to 268; `MosquitoSwarm` (id 12629) x 1104, low, y 272, `offPos` 1.
- A tree (D301): the trunk (id 12630) x 1062 under a droop crown (id 12631).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12632 x 476, floor line y 176.
