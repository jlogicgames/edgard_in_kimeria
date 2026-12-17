# forest-0-wall

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 3 of 6 (944 px, x 0-944) |
| Role | lesson |
| Shape | flat |
| Purpose | A lever moves an obstacle: the wall across the corridor. |
| Introduces | lever-wall, falling-branch |
| Develops | - |
| Combines | - |
| Repeats | lever, honey-fungus |
| Mastered route | 6.27 s (`WallLessonTest`) |
| First learning | not measured (#135) |
| Retry cost | the branch is met in the first few seconds; about 6.3 s at worst. **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** a walker from the branch zone's edge is not hit, but clears the column 0.08 s after the branch starts to fall (0.32 s before it, formerly); the jump window is 5 to 46 frames before impact (5 to 49 with the assist). |
| D26 | the wall is a toggle; the exit is reachable from every state (D36) |
| Hints | branch, lever, pass |
| Status | D72 audit 2026-11-16: keep, watched. The branch carries the novelty; the wall repeats the ladder room's "press, the way opens" and is the fourth lever press in a row. A timing develop is an option if the author wants one. |
| Decisions | D36, D48 |
