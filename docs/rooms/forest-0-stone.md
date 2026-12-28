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
| Mastered route | 7.58 s, 8.78 s setting the stump off from afar (`StoneLessonTest`; 7.40 and 8.60 s before the lever's light, [D332](../DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)). **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking on through the lit stump is a death (with the assist it passes); a jump from any take-off clears it, and turning back works only within 0.05 s of the touch. The route jumping the stump takes 7.58 s. The stump stands at x 496, 64 px of floor behind it, the least its bypass needs (D47): a late jump over it can come down on the waiting platform; with the platform away, let go of the way once past the stump (held on, take-offs from the last 26 px run into the pit). |
| First learning | not measured (#135) |
| Retry cost | about 7.6 s at worst |
| D26 | the stone comes home when it falls or hits the lever (D39); the stump has a floor bypass (D47). **The pit is 176 px (x 576 to 752); the 64 px platform waits hanging in the air over it, its left end flush with the near floor (x 576 to 640), and travels 112 px until its right end is flush with the far floor** ([D331](../DECISIONS.md#d331-the-platform-of-the-stone-room-hangs-over-the-pit-and-no-platform-runs-into-a-solid-1236-2026-12-28-amends-d39-d48-d166)). **The throw is made from the platform:** the stone reaches the lever (x 752, `throwReach` 8) when the body's right edge is at x 624 or farther, the last 30 px of what the hero can stand on there; from the floor it falls short into the pit and comes home. No jump from the floor or the parked platform, coyote time included, reaches the far floor (112 px beyond the platform). The throw starts the platform under the thrower. **Nothing locks the hero in:** a second throw can stop the platform anywhere; a stopped platform is left by one jump, to the near floor from every stop up to 96 px out and to the far floor from every stop from 72 px on, and one jump from the near floor boards it again with the stone in hand, to throw from there. The overhang (x 688 to 768, 48 px over the floor line) caps the leap to the far side and leaves the sky open over the near one. |
| Hints | throw, stump, exit, across, live controls label (`coach` ranged, D139), key prompt "L: Throw" while the stone is carried (`coach` key-throw, D282) |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D39, D47, D48, [D331](../DECISIONS.md#d331-the-platform-of-the-stone-room-hangs-over-the-pit-and-no-platform-runs-into-a-solid-1236-2026-12-28-amends-d39-d48-d166) |

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 1083 x 420, floor line y 304.
