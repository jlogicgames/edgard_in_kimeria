# forest-burrow

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 11 of 14 (1152 px, 1.8 screens, x 0-1152: moved to the map's end behind `forest-fissure` and widened by 224 px after the pit for the jump rule, [D271](../DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974); listed after `forest-sieve` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | bumps, a 16 px lead-in step (112 px wide) before the bank makes six steps in the ground (D272) |
| Purpose | A trap that asks for a jump where the jump is wrong: the beetle waits where a leap over the trip vine comes down. Trip it, step back, let both spend themselves; then a snail on a bank. |
| Introduces | - |
| Develops | - |
| Combines | deadfall + beetle: the vine is jumped in safety everywhere else, here the landing is on the beetle and it bursts at once, while the hero who trips the vine and runs on meets the log, so he trips it, steps back, and lets the log swing and the beetle burst |
| Repeats | snail, yellowmob |
| Mastered route | 13.08 s from the entrance (13.47 s with the 48 px steps, 14.22 s before the lead-in step of D272; `Forest2NewRoomsTest.burrowIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; 13.08 s from the slowest, and 13.92 s with the longer-warnings assist): trip the vine on foot, step back from the log, run at the beetle and step back once it has committed, hop the 16 px lead-in step (112 px wide, so no jump from the floor reaches the bank), jump on to the bank, hop the gob, cut the snail, jump the pit, jump on to the first of the two steps (16 px and 112 px wide) where the YellowMob walks, beat it and climb the second (32 px, #974); 10.98 s before the new stretch; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the YellowMob or the steps, about 12 s into the route (at the pit, about 8 s); a hero who jumps the vine from 4 to 36 px short of it and runs on passes none of 300 starts, one who trips it and runs on none (`Forest2NewRoomsTest.theBurrowKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | beetle@258, deadfall@280, snail@550, yellowmob@784 |
| Beat time | 13.08 (`Forest2NewRoomsTest`) |
| Jumps | 5 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside yellowmob (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the deadfall, the beetle and the snail are known |
| Optional | the decoy portal (`DecoyPortal`, x 1000-1032, y 192-240) on the right of the one-way ledge past the pit and the new stretch (id 6421, x 944-1040, top y 240, 96 px; the portal stands beyond the reach of any jump over the pit); it takes a hero to the side room `forest-burrow-cave` (page 3, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). The hero who comes back stands at x 1070 on the floor, a walk of flat floor from the exit and the room is as it was |
| D26 | the exit is reachable: the log swings once, the beetle bursts once or is left behind, and the pit is 64 px wide |
| Hints | none (forest-2 has none, D33) |
| Landmark | the trip vine with the beetle behind it |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: everything stands 80 px nearer the entrance; the beetle stands at x 258 of the room and not 285, where the jumps of the last 36 px come down; a jump taken 45 px or more before the vine lands short of the beetle and passes about half the time (a probe, not pinned); the bank is 192 px and a 64 px pit follows it, because a blind runner passed 10 of 100 tries without the pit (limit 5) and passes 2 with it (`BlindRunnerTest`); the room is 80 px shorter. Two trees (D162); the deadfall's trunk (id 6425) has no crown. #974 (D271): the room stands at the map's end and 224 px of floor lie between the pit and the ledge of the portal, so that the way back (a walk from the portal's foot to the exit, `Forest2CavesTest`) stays on flat floor: a `YellowMob` (repeated, patrol 16 px to the right) and two steps (x 832-880 up to y 288, 16 px; x 880-928 up to y 272, 32 px), the hero's third and fourth required jumps, the last two in a row with the YellowMob within 96 px. A hero who runs blind passes 0 of 100 tries, before and after (`BlindRunnerTest`). |
| Decisions | D72, D88, D100, D105, D167 |

- `Room` (id 6430, `leaves` 10), `RoomStart` (id 6431) (8, 256), `RoomExit` (id 6432) x 1120-1136, y 256-304.
- Floors x 0-416 and 672-1152 at y 304, the lead-in step x 416-528 at y 288 (16 px, D272; 112 px wide since the review of #974), the bank x 528-608 at y 272 (80 px), the pit x 608-672; the two steps x 768-880 (up to y 288, 112 px wide) and x 880-928 (up to y 272); one-way platform (id 6421) x 944-1040, y 240.
- `Deadfall` (id 6422) x 280, y 221; `Beetle` (id 6423) x 258, `offNeg` 1; `Snail` (id 6424) x 550 on the bank, its gobs fly at y 265; `YellowMob` x 784 on the first step (its top y 272 in the map), `offPos` 1: it walks x 784-848 of the step, so the hero lands on the step beside it.
