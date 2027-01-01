# swamp-mire

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 2, room 2 of 4 (1232 px, 1.9 screens, x 0-1232) |
| Role | variation |
| Shape | flat, three pools of mire and one sunken log 16 px high |
| Purpose | Learn the mire: it pulls all the time, a jump pulls you out and you start again at its surface. Then use it: hop across a pool too wide to walk without rushing out of it into a reed, and leave the last one, by its log or by hops, on to a bank a slime walks. |
| Introduces | quicksand |
| Develops | mosquito-swarm: it flies over the pool too wide to wade, so the hops are timed from the bank, where a slime walks |
| Combines | quicksand + yellowmob: the bank you must climb out on is walked by a slime, and waiting for it costs a jump every second |
| Repeats | yellowmob, falling-stone |
| Mastered route | 10.18 s from the entrance (slowest start 15.47 s, the wait for the swarm over the wide pool included; 10.60 and 15.88 s with the longer-warnings assist) (`SwampMireTest.theRoomIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes): over the first pool, the sword, the moment of the swarm, two hops over the second pool with one landing in it, a stop until the leading bough has fallen, the log, one more landing in the mire, the bank, the sword; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last slime, about 10 s: the whole room. A hero who does not look at the swarm dies on 139 of 300 starts (`SwampMireTest.whoRunsOnMeetsTheSwarmOnNearlyOneStartOfTwo`) |
| Beats | quicksand@224, yellowmob@416, quicksand@584, mosquito-swarm@586, falling-stone@769, quicksand@864, yellowmob@1120 |
| Beat time | 10.18 (`SwampMireTest`) |
| First meeting | quicksand: beat 1, pocket at x 176, on the dry bank before a pool 64 px wide: the whole pool is in view, he steps in, is pulled down and one jump puts him back on dry ground, and the first slime's ground begins 112 px past it (`FirstMeetingPocketTest.swampMireTheQuicksand`) |
| Jumps | 6 (`SwampMireTest`) |
| Jump chain | 3 beside yellowmob (`SwampMireTest`) |
| D26 | no pool changes, so each can be tried again; the way back over the first two is as open as the way on |
| Hints | none |
| Landmark | the sunken log in the middle of the last pool |
| Status | new, [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782) (card approved by the author 2026-12-31; built and measured with a scripted hero; played by the author on desktop, 2026-12-31: "I played, I like everything" (translated)). Changes from the approved card: 80 px wider (1152 to 1232): the third bank is 144 px, not 112, first for a reed, now for the two boughs in its place, and the last pool is 224 px, not 176, so that without the reed the way out of it is still three required jumps in a row (D271). The second pool takes two hops, not three, for a jump from the mire's surface carries as far as one from dry ground, so the route has 6 required jumps, not 7. The boughs and the swarms were added and approved on 2026-12-31. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D71, D72, D98, D105, D271, D272 |

The slime is the `YellowMob` and the sharp reed the `ThornRoot` in a Swamp look (reskins, D72).

Sketch (floor top and mire surface y 304, the log's top y 288; one character is 16 px; `%` mire, `<s>` a slime, `L` the log, `E` the exit):

```
      0         1         2         3         4         5         6         7
      01234567890123456789012345678901234567890123456789012345678901234567890123456
y 288 |@                        <s>                            LL           <s>  E|
y 304 |============%%%%==============%%%%%%%%%%%%%=========%%%%%%%%%%%%%%===========|
```

- Dry ground: 0-192, 256-480, 688-832, 1056-1232. Mire: 192-256 (64 px, 1.0 s to wade), 480-688 (208 px: wading drowns him after 112 px, so he must hop), 832-1056 (224 px) with the log at 896-928.
- From the log the bank is 128 px away, farther than a jump: he lands in the mire once more and jumps out beside the slime.
- Mosquitoes: one swarm over the second pool, box 500 to 672 (its left edge flies 500-650), bottom 36 px above the mire, there and back in 12.0 s. He sets off when it is near the left end of its line or past its middle: about half of the moments (`SwampMireTest`, a jump tried at every frame of its line). It begins 244 px past the first pool, clear of the pocket of the first meeting.
- Slimes: 368-464 and 1072-1168. Neither enters the mire.
- Rotten boughs: two on a trunk at x 760, over 720-752 and 769-801, in the place of the reed: the landing from the pool lies under the first, the take-off for the last pool under the second (leading).
- Swarms off the way: left edge 40-72, 364-430 and 1146-1178. None flies where a jump out of the mire passes. They fly 28 px over the head of a hero who walks, where the learned way never jumps, and kill whoever jumps there for nothing. High in the air, out of reach of a full jump: 356-414, 450-540, 690-800 and 880-990; none within 96 px of the first pool, the pocket of its first meeting (D105). They ask for nothing on the way and count as no beat, as in the caves (D300).
- Density: 7 beats on 10.18 s are 1.45 s a beat. Both slimes stay: the 1.5 s of D105 is the Forest's limit (D347).
- A jump from the mire's surface is as high as one from dry ground.
