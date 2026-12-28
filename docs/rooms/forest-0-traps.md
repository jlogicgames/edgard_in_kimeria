# forest-0-traps

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 6 of 6 (800 px, x 0-800) |
| Role | lesson |
| Shape | pits |
| Purpose | A support that gives way: cross the falling platform before it drops. |
| Introduces | crumble-support |
| Develops | touch-explosive: the stump now stands on the walking route and is lit by touch, not by a throw |
| Combines | - |
| Repeats | honey-fungus |
| Mastered route | 5.35 s (`TrapsLessonTest`). **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the route jumps the stump (walking through it lit is a death; with the assist it passes), turning back works only within 0.05 s of the touch. |
| First learning | not measured (#135) |
| Retry cost | about 5.4 s at worst |
| D26 | the pit is a retry, never a soft-lock (D40). It is 176 px, past any running or coyote jump (D166) |
| Hints | log ("This log falls soon after you step on it. Cross quickly"), stump |
| Status | D72 audit 2026-11-16: keep. The map's `lesson` property is `falling-platform` (was `existing-traps`, renamed in [#377](https://github.com/jlogicgames/edgard_in_kimeria/issues/377)). |
| Decisions | D40, D47, D323 |

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 1083 x 604, floor line y 304.
