# forest-0-platform

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 4 of 6 (960 px, x 0-960) |
| Role | lesson |
| Shape | rise |
| Purpose | Ride a platform the lever starts and stops, up to the exit ledge. |
| Introduces | falling-stone |
| Develops | lever-platform: met as the lift of `forest-0-lever` (D127), now the only way up to the exit ledge |
| Combines | - |
| Repeats | lever |
| Mastered route | 11.87 s (`PlatformLessonTest`; 11.60 s before the lever's light, [D332](../DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)) |
| First learning | not measured (#135) |
| Retry cost | the stone is met first; about 11.9 s at worst |
| D26 | the platform is a toggle; the exit is reachable from every state (D37) |
| Hints | stone ("The cracked stone above will fall. Step out of its shadow"), lever ("The exit is up high. Use the lever to start the platform"), ride |
| Status | D72 audit 2026-11-16: keep. The stone starts at its lip, y 112 under the soil block (raised one tile from 128 so the zone message no longer lies over the lip), a 176 px drop with a flight of 0.63 s (D194, [#792](https://github.com/jlogicgames/edgard_in_kimeria/issues/792); it started at the room top, 288 px and 0.80 s); the mastered route and the retry cost are unchanged |
| Decisions | D37, D48, D194, D323 |
