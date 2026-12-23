# forest-0-ladder

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 2 of 6 (1024 px, x 0-1024) |
| Role | lesson |
| Shape | rise |
| Purpose | A lever changes the route: it lowers the ladder to the exit ledge. |
| Introduces | ladder, proximity-thorn |
| Develops | - |
| Combines | - |
| Repeats | lever, honey-fungus |
| Mastered route | 8.43 s (`LadderLessonTest`; 8.20 s before the ledge rose 16 px after the D166 review) |
| First learning | not measured (#135) |
| Retry cost | the thorn root hit comes about 2.6 s in. **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the root rises about 0.3 s before a straight walker reaches it (about 0.1 s after, before), so he walks into raised thorns; jumping it works (89 take-off pixels, 95 with the assist). With the assist, walking through an 80 px thorn zone is a hit too. |
| D26 | toggle ladder; the exit is reachable from every state (D35). The raised ladder hangs with its foot 176 px over the floor, out of the 77 px jump's reach (D166); the exit ledge is 128 px high (top y 176), so the floor jump stays 51 px under it (`LadderLessonTest` asks more than 40) |
| Hints | root, key prompt "J: Jump" over the root's span (`coach` key-jump, D282), lever, climb, exit |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D35, D48 |

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 1083 x 488, floor line y 304.
