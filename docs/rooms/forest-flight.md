# forest-flight

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 18 of 18 (1200 px, 1.9 screens, x 0-1200) |
| Role | challenge |
| Shape | climb, the floor stays flat and the route gains its 192 px by a tree: two one-way branches (64 px apart) up to a stone ledge, with the exit on the ledge |
| Purpose | Run from a wall of thorns that comes once the hero crosses its line: jump a stump, a pit and a thorn root, stop for the leading stone, then climb the snag by its two branches onto the ledge and the way out before the wall takes him. |
| Introduces | bramble-chase |
| Develops | - |
| Combines | bramble-chase + falling-stone: the stone stands 36 px short of the climb, so the one stop of the room is made with the wall coming; bramble-chase + branch-climb: the climb is three jumps in a row with the wall behind |
| Repeats | proximity-thorn, falling-stone, branch-climb |
| Mastered route | 10.30 s from the entrance (`Forest4RoomsTest.flightIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, there is nothing on a clock; 10.72 s with the longer-warnings assist, the stone's wait is longer): 290 px of floor to the line, the stump, the pit, the thorn root, the leading stone, the two branches and the ledge. The wall is never closer than 209 px (2 s) to the hero's back |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room, 10 s: the wall is met from the entrance and the climb ends it. A hero who stands 2.5 s anywhere on the way, one who does not wait for the leading stone and one who stays on the floor under the tree all die at every start (0 of 300 each, `Forest4RoomsTest.flightKillsAHeroWhoLeavesOutAnAnswer`); a stop of 2.0 s passes |
| Beats | bramble-chase@0, proximity-thorn@620, falling-stone@830, branch-climb@930 |
| Beat time | 10.30 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest4RoomsTest`) |
| First meeting | bramble-chase: beat 1, pocket at x 250, short of its start line (x 296) and 98 px past the torn earth, nothing lethal within 96 px of it: the wall heaves and throws its canes out and back, never past its 48 px of torn earth, and does not come (`FirstMeetingPocketTest.forest4FlightTheBrambleChase`, acting `LASH`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: nothing in the room is on a clock, the hero chooses when the wall starts, the stone falls once, the branches are 64 px apart and the ledge 64 px over the upper one, and a 2 s stop is within the wall's lead |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The trunk, the hollow, the hedgehog's tunnel and the bumpy ground are cut** (the author: no hollow, so no trunk); the way is a stump, a pit, a thorn root and a leading stone, then a snag with two branches up to a ledge 192 px high where the exit stands and the healer opens. The start line is 296 px, so the hero keeps 2 s ahead of the wall at the closest. |
| Landmark | the snag with its two branches at the foot of the ledge |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: decided by the author 2026-12-13 the shape is `climb` and the trunk and the hollow go (a rolling trunk needs a 48 px hollow, which is a step), so the hedgehog's tunnel and the pit-and-hollow ground go with them; 1200 px instead of 1700 (the draft's 15 s); the way on is up a snag by two branches onto a ledge; the leading stone stands beside the climb (the threat of its chain); a stump, a pit and a thorn root give the jumps D271 asks for. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D72, D105, D220, D221, D228, D252, D271, D272 |

- `Room` (id 9648, `leaves` 10), `RoomStart` (id 9649) (104, 256), `RoomExit` (id 9650) x 1168-1184, y 64-112.
- Floors: x 0-470 and x 518-1016 top y 304 (ids 9653, 9654, the pit between them), the ledge x 1016-1200 top y 112 (id 9655); the stump (id 9656) x 330-362 top y 280; walls (ids 9651, 9652).
- `BrambleChase` (id 9659) x 0-48, `start` x 296; `ThornRoot` (id 9660) x 620; `FallingStone` (id 9661) x 830, striking ahead.
- A tree (#1033): the trunk (id 12333) x 664 under a broad crown (id 12334), left of the snag.
- A snag (id 9662) x 960 with two one-way branches (ids 9657, 9658) x 930 (mirrored, y 240) and x 976 (y 176); no crown (a snag stays crownless, D162).
