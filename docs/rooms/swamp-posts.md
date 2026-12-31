# swamp-posts

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 3, room 3 of 3 (1264 px, 2.0 screens, x 0-1264) |
| Role | variation |
| Shape | pits, three waters with one, two and three hummocks |
| Purpose | Learn the hummock: it sinks while you stand on it and comes up when you leave. Then cross rows of them past mosquitoes: you must wait for the swarm, and the ground does not let you wait long. |
| Introduces | hummock |
| Develops | mosquito-swarm: it is waited for on ground that sinks, so the wait is at most 1.3 s and the moment is chosen before the jump, from the bank |
| Combines | - |
| Mastered route | 11.18 s from the entrance (slowest start 17.47 s, the waits for both swarms and both leading boughs on the banks included; 11.88 and 17.80 s with the longer-warnings assist) (`SwampPostsTest.theRoomIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes): two hops, a stop between two boughs, a look at the first swarm and three hops once it goes down, a stop between the next two, a look at the second and four hops; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last hummock of the third water, about 9 s: the whole room. A hero who does not look at the swarms dies on 229 of 300 starts (`SwampPostsTest.whoRunsOnMeetsASwarm`) |
| Beats | hummock@248, falling-stone@417, hummock@536, mosquito-swarm@584, falling-stone@761, mosquito-swarm@859, hummock@872 |
| Beat time | 11.18 (`SwampPostsTest`) |
| First meeting | hummock: beat 1, pocket at x 152, on the bank 24 px before the first water: he hops on to the hummock, feels it go down and hops back, and the first bough hangs 96 px past it, the first swarm's line 301 px (`FirstMeetingPocketTest.swampPostsTheHummock`) |
| Jumps | 9 (`SwampPostsTest`) |
| Jump chain | 4 beside mosquito-swarm (`SwampPostsTest`) |
| D26 | an empty hummock always comes up again (12 px/s, under 3 s from the bottom), and the swarms repeat, so a hero on a bank can always wait for a new try |
| Repeats | falling-stone |
| Hints | none |
| Landmark | three hummocks in a row under a swarm that patrols them |
| Status | new, [#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646) (card approved by the author 2026-12-31; built and measured with a scripted hero; played by the author on desktop, 2026-12-31: "I played, I like everything" (translated)). 48 px wider than the approved card (1216 to 1264): the second bank is 144 px, not 96, so that its boughs hang clear of the pocket of the first hummock (D105); the boughs and the swarms off the way were added and approved on 2026-12-31. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D71, D72, D105, D151, D173, D220, D271, D272 |

Sketch (bank top y 304, hummock tops y 288, water surface y 320; one character is 16 px; `HHH` a hummock, `:` the line of a swarm, `~` black water, `E` the exit):

```
      0         1         2         3         4         5         6         7
      0123456789012345678901234567890123456789012345678901234567890123456789012345678
y 240 |                                    :                ::::::::::::::::         |
y 288 |@             HHH               HHH : HHH            HHH   HHH   HHH        E |
y 304 |===========~~~   ~~~=========~~~   ~~~   ~~~======~~~   ~~~   ~~~   ~~~=======|
```

- Banks: 0-176, 320-464, 704-800, 1136-1264. Hummocks (48 px wide, 48 px apart): 224; 512 and 608; 848, 944 and 1040.
- Rotten boughs: two on each of the two middle banks, trunks at x 408 and 752, over 368-400 and 417-449, 712-744 and 761-793: the bank he reaches after the hummocks is no place to rest, and he looks at the next swarm from between two falls.
- Swarms off the way: left edge 48-104 and 1168-1208. They fly 28 px over the head of a hero who walks, where the learned way never jumps, and kill whoever jumps there for nothing. High in the air, out of reach of a full jump: 372-428, 494-578, 688-788 and 1048-1138; none within 96 px of the first hummock, the pocket of its first meeting (D105). They ask for nothing on the way and count as no beat, as in the caves (D300).
- First swarm: up and down in the gap between the two hummocks of the second water. High, he passes under it; low, he jumps over it.
- Second swarm: to and fro along the three hummocks of the third water, at the height of a jump. He sets off behind it and goes at its back; who runs on without looking meets it on the second hummock.
