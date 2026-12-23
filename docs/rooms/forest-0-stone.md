# forest-0-stone

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 5 of 6 (848 px, x 0-848) |
| Role | lesson |
| Shape | pits |
| Purpose | Carry a stone and throw it at a lever out of reach across the chasm. |
| Introduces | carry-throw, touch-explosive |
| Develops | - |
| Combines | - |
| Repeats | lever-platform, honey-fungus |
| Mastered route | 7.27 s, 8.47 s setting the stump off from afar (`StoneLessonTest`). **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking on through the lit stump is a death (with the assist it passes); a jump from any take-off clears it, and turning back works only within 0.05 s of the touch. The route jumping the stump takes 7.27 s. |
| First learning | not measured (#135) |
| Retry cost | about 7.3 s at worst |
| D26 | the stone comes home when it falls or hits the lever (D39); the stump has a floor bypass (D47). The chasm is 112 px; the 64 px platform parks on the near floor, then moves across the gap. Neither a floor jump nor a running or coyote jump from the parked platform reaches the far floor. The stone uses the standard throw and reaches the lever from the floor edge; the lever catches it 8 px in front (`throwReach`). A hero on a stopped platform can jump to the nearer lip ([#714](https://github.com/jlogicgames/edgard_in_kimeria/issues/714), `StoneLessonTest`). |
| Hints | throw, stump, exit, across, live controls label (`coach` ranged, D139), key prompt "L: Throw" while the stone is carried (`coach` key-throw, D282) |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D39, D47, D48 |

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 1083 x 420, floor line y 304.
