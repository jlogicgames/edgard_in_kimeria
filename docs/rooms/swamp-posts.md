# swamp-posts

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 3, room 3 of 3 (1216 px, 1.9 screens, x 0-1216) |
| Role | variation |
| Shape | pits, three waters with one, two and three hummocks |
| Purpose | Learn the hummock: it sinks while you stand on it and comes up when you leave. Then cross rows of them past mosquitoes: you must wait for the swarm, and the ground does not let you wait long. |
| Introduces | hummock |
| Develops | mosquito-swarm: it is waited for on ground that sinks, so the wait is at most 1.3 s and the moment is chosen before the jump, from the bank |
| Combines | - |
| Mastered route | 10.82 s from the entrance (slowest start 17.10 s, the waits for both swarms on the banks included; the longer-warnings assist changes nothing) (`SwampPostsTest.theRouteFromEveryStart`, 1200 start moments one frame apart, every one passes): two hops, a look at the first swarm and three hops once it goes down, a look at the second and four hops; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last hummock of the third water, about 9 s: the whole room. A hero who does not look at the swarms dies on 230 of 300 starts (`SwampPostsTest.whoRunsOnMeetsASwarm`) |
| Beats | hummock@248, hummock@488, mosquito-swarm@536, mosquito-swarm@811, hummock@824 |
| Beat time | 10.82 (`SwampPostsTest`) |
| First meeting | hummock: beat 1, pocket at x 152, on the bank 24 px before the first water: he hops on to the hummock, feels it go down and hops back, and the first swarm's line lies 253 px past it (`FirstMeetingPocketTest.swampPostsTheHummock`) |
| Jumps | 9 (`SwampPostsTest`) |
| Jump chain | 4 beside mosquito-swarm (`SwampPostsTest`) |
| D26 | an empty hummock always comes up again (12 px/s, under 3 s from the bottom), and the swarms repeat, so a hero on a bank can always wait for a new try |
| Hints | none |
| Landmark | three hummocks in a row under a swarm that patrols them |
| Status | new, [#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646) (card approved by the author 2026-12-31; built and measured with a scripted hero, not yet played by a person). Built as the approved card. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D71, D72, D105, D151, D173, D220, D271, D272 |

Sketch (bank top y 304, hummock tops y 288, water surface y 320; one character is 16 px; `HHH` a hummock, `:` the line of a swarm, `~` black water, `E` the exit):

```
      0         1         2         3         4         5         6         7
      0123456789012345678901234567890123456789012345678901234567890123456789012345
y 240 |                                 :                ::::::::::::::::         |
y 288 |@             HHH            HHH : HHH            HHH   HHH   HHH        E |
y 304 |===========~~~   ~~~======~~~   ~~~   ~~~======~~~   ~~~   ~~~   ~~~=======|
```

- Banks: 0-176, 320-416, 656-752, 1088-1216. Hummocks (48 px wide, 48 px apart): 224; 464 and 560; 800, 896 and 992.
- First swarm: up and down in the gap between the two hummocks of the second water. High, he passes under it; low, he jumps over it.
- Second swarm: to and fro along the three hummocks of the third water, at the height of a jump. He sets off behind it and goes at its back; who runs on without looking meets it on the second hummock.
