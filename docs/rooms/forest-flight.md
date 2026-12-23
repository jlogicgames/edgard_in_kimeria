# forest-flight

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 18 of 19 (1600 px, 2.5 screens, x 0-1600) |
| Role | challenge |
| Shape | climb, the floor stays flat and the route gains its 192 px by a tree: two one-way branches (64 px apart) up to a stone ledge, with the exit on the ledge |
| Purpose | Run from a wall of thorns that comes once the hero crosses its line: jump a stump, a pit and a thorn root, stop for the leading stone, then climb the snag by its two branches onto the ledge and the way out before the wall takes him. A new stretch lies between the pit and the stone: two roots, three roots, a false honey fungus and two tufts, one leap each, with the wall coming. |
| Introduces | bramble-chase |
| Develops | - |
| Combines | bramble-chase + falling-stone: the stone stands 36 px short of the climb, so the one stop of the room is made with the wall coming; bramble-chase + branch-climb: the climb is three jumps in a row with the wall behind; bramble-chase + proximity-thorn + false-honey-fungus: four leaps on the run, and a leap begun too early or too late has no time to be mended |
| Repeats | proximity-thorn, falling-stone, branch-climb, false-honey-fungus, honey-fungus |
| Mastered route | 13.15 s from the entrance (`ForestFlightTest.flightIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 13.17 s from any of them, and 13.57 to 13.58 s with the longer-warnings assist, the waits included): the floor to the line, the stump, the pit, the two roots, the three roots, the fungus, the tufts, the leading stone, the two branches and the ledge, with the wall of thorns behind him all the way |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room, 13 s: the wall is met from the entrance and the climb ends it. A hero who stands 2.5 s anywhere on the way, one who does not wait for the leading stone and one who stays on the floor under the tree all die at every start (0 of 300 each, `ForestFlightTest.flightKillsAHeroWhoLeavesOutAnAnswer`); a stop of 2.0 s passes |
| Beats | bramble-chase@0, proximity-thorn@620, false-honey-fungus@896, proximity-thorn@1016, falling-stone@1230, branch-climb@1330 |
| Beat time | 13.15 (`ForestFlightTest`) |
| Jumps | 7 (`ForestFlightTest`) |
| Jump chain | 3 beside falling-stone (`ForestFlightTest`) |
| First meeting | bramble-chase: beat 1, pocket at x 190, short of its start line (x 216) and 38 px past the torn earth, nothing lethal within 96 px of it: the wall heaves and throws its canes out and back, never past its 48 px of torn earth, and does not come (`FirstMeetingPocketTest.forest4FlightTheBrambleChase`, acting `LASH`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: nothing in the room is on a clock, the hero chooses when the wall starts, the stone falls once, the branches are 64 px apart and the ledge 64 px over the upper one, and a 2 s stop is within the wall's lead |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The trunk, the hollow, the hedgehog's tunnel and the bumpy ground are cut** (the author: no hollow, so no trunk); the way is a stump, a pit, a thorn root and a leading stone, then a snag with two branches up to a ledge 192 px high where the exit stands and the healer opens. The start line is 216 px (296 until D301), so the hero keeps 2 s ahead of the wall at the closest. |
| Landmark | the snag with its two branches at the foot of the ledge |
| Status | **The healer's tablet tale opens here** ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308): on entering the room (`tale=tablet` on its `Room` object) once per New Game, not at the healer's door, which is this room's exit; it changes no `Role`, `Beats` or time. New, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: decided by the author 2026-12-13 the shape is `climb` and the trunk and the hollow go (a rolling trunk needs a 48 px hollow, which is a step), so the hedgehog's tunnel and the pit-and-hollow ground go with them; 1200 px instead of 1700 (the draft's 15 s); the way on is up a snag by two branches onto a ledge; the leading stone stands beside the climb (the threat of its chain); a stump, a pit and a thorn root give the jumps D271 asks for. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D301, the counts are the author's) one root beside the old one (x 636), three roots (x 748, 768, 788), a false honey fungus (x 896) and two tufts (x 1016, 1048) on 400 px of new floor: 1200 px became 1600 px. The start line moved from x 296 to x 216: the longer run gave the hero a lead in which a stop of 2.5 s went unpunished, now 2.0 s pass and 2.5 s do not, as before. The pocket of the first meeting is at x 190. The tree moved from x 664 to x 580, behind the pit, and wears a round crown; a second one, the trunk x 1096 under a broad crown, stands on the new floor (D162). The room looks at a piece of the backdrop 432 px further left, where both keep the decor limit. The x of the deviations above are those of the room as it was first built; the object lines below are the room as it is. |
| Decisions | D72, D105, D220, D221, D228, D252, D271, D272, D301 |

- `Room` (id 9648), `RoomStart` (id 9649) (104, 256), `RoomExit` (id 9650) x 1568-1584, y 64-112.
- Floors: x 0-470 and x 518-1416 top y 304 (ids 9653, 9654, the pit between them), the ledge x 1416-1600 top y 112 (id 9655); the stump (id 9656) x 330-362 top y 272; walls (ids 9651, 9652).
- `BrambleChase` (id 9659) x 0-48, `start` x 216; `ThornRoot` (id 9660) x 620; `FallingStone` (id 9661) x 1230, striking ahead.
- A tree (#1033): the trunk (id 12333) x 580 under a round crown (id 12334), behind the pit.
- A snag (id 9662) x 1360 with two one-way branches (ids 9657, 9658) x 1330 (mirrored, y 240) and x 1376 (y 176); no crown (a snag stays crownless, D162).
- Added by D301 ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)): `ThornRoot` (ids 12627, 12628, 12629, 12630) x 636, 748, 768, 788; `ThornTuft` (ids 12632, 12633) x 1016, 1048; `FalseHoneyFungus` (id 12631) x 896.
- A tree (D301): the trunk (id 12634) x 1096 under a broad crown (id 12635).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 12640 x 1184, floor line y 304.
