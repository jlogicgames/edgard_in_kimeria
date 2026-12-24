# forest-boss

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 19 of 19 (448 px, map x 96-544, the 96 px before it are view; after `forest-flight`; moved from `forest-3` with [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959), D262; the healer's door is the exit of `forest-flight`) |
| Role | boss |
| Shape | arena |
| Purpose | The Forest boss. |
| Introduces | boss |
| Develops | flying-beetle: summoned by the boss, it has no line to read, it follows the hero and dives one at a time, so the platforms are the shelter |
| Combines | - |
| Mastered route | 29.32 s unempowered with no charges, 8.83 s with the elixir, four sword hits (D317; 6.77 s with x5's three; 3.65 s before #874, two hits; 30.48 s before D175's beetle summon, which the sword fight now meets; 26.87 s before D174's treant, its reach and its platform lift, which the sword fight now meets; 29.20 and 3.65 s before D172; 27.12 and 3.37 s before D169) (`BossFightRouteTest`: a scripted hero with real input, from the arrival at the entrance to the boss's defeat; 10.55 s with six fireballs, resupplied by the test). The row stays the scripted hero's time: timing mastered player runs was dropped by the author, 2026-12-05 ([#384](https://github.com/jlogicgames/edgard_in_kimeria/issues/384), closed as not planned) |
| First learning | not measured (#135) |
| Retry cost | the whole fight, from the chamber entrance with the boss on its throne (29.32 s scripted, unempowered) |
| Status | D72 audit 2026-11-16: keep. 2026-11-28: the boss gained three attacks and poise (#625, D157). 2026-12-01: the boss became a treant at twice the size with a fourth attack, the platform lift; the four platforms are `BossLift` objects (#699, D174). 2026-12-01: every third special is a summon of three flying beetles (#713, D175) |
| Decisions | BOSS.md, D243, D157, D174, D175 |
