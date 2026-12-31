# swamp-mire

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 2, room 2 of 3 (1184 px, 1.9 screens, x 0-1184) |
| Role | variation |
| Shape | flat, three pools of mire and one sunken log 16 px high |
| Purpose | Learn the mire: it pulls all the time, a jump pulls you out and you start again at its surface. Then use it: hop across a pool too wide to walk without rushing out of it into a reed, and leave the last one, by its log or by hops, on to a bank a slime walks. |
| Introduces | quicksand |
| Develops | - |
| Combines | quicksand + yellowmob: the bank you must climb out on is walked by a slime, and waiting for it costs a jump every second |
| Repeats | yellowmob, proximity-thorn |
| Mastered route | 9.97 s from the entrance (over every start 9.95 to 11.18 s; the longer-warnings assist changes nothing) (`SwampMireTest.theRouteFromEveryStart`, 1200 start moments one frame apart, every one passes): over the first pool, the sword, two hops over the second pool with one landing in it, the reed, the log, the bank, the sword; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last slime, about 10 s: the whole room |
| Beats | quicksand@224, yellowmob@416, quicksand@584, proximity-thorn@760, quicksand@864, yellowmob@1072 |
| Beat time | 9.97 (`SwampMireTest`) |
| First meeting | quicksand: beat 1, pocket at x 176, on the dry bank before a pool 64 px wide: the whole pool is in view, he steps in, is pulled down and one jump puts him back on dry ground, and the first slime's ground begins 112 px past it (`FirstMeetingPocketTest.swampMireTheQuicksand`) |
| Jumps | 6 (`SwampMireTest`) |
| Jump chain | 3 beside yellowmob (`SwampMireTest`) |
| D26 | no pool changes, so each can be tried again; the way back over the first two is as open as the way on |
| Hints | none |
| Landmark | the sunken log in the middle of the last pool |
| Status | new, [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782) (card approved by the author 2026-12-31; built and measured with a scripted hero, not yet played by a person). Changes from the approved card: 32 px wider (1152 to 1184), because a reed needs 64 px of floor on both sides (`ThornTrap`): the third bank is 144 px, not 112. The second pool takes two hops, not three, for a jump from the mire's surface carries as far as one from dry ground, so the route has 6 required jumps, not 7. A hero who ran blind passed 1 of 100 tries (`BlindRunnerTest`). |
| Decisions | D71, D72, D98, D105, D271, D272 |

The slime is the `YellowMob` and the sharp reed the `ThornRoot` in a Swamp look (reskins, D72).

Sketch (floor top and mire surface y 304, the log's top y 288; one character is 16 px; `%` mire, `<s>` a slime, `^` a reed, `L` the log, `E` the exit):

```
      0         1         2         3         4         5         6         7
      012345678901234567890123456789012345678901234567890123456789012345678901
y 288 |@                        <s>                  ^        LL       <s>      E|
y 304 |============%%%%==============%%%%%%%%%%%%%=========%%%%%%%%%%%===========|
```

- Dry ground: 0-192, 256-480, 688-832, 1008-1184. Mire: 192-256 (64 px, 1.0 s to wade), 480-688 (208 px: wading drowns him after 112 px, so he must hop), 832-1008 (176 px) with the log at 896-928.
- From the log he reaches the bank only by the mire or by a full jump (80 px) that lands beside the slime.
- Slimes: 368-464 and 1024-1120. Neither enters the mire.
- Reed: x 752-768, 64 px past the second pool's edge, with 64 px of ground behind it to land on.
- A jump out of the mire rises 24 px, too low to stomp a slime: the answer from the pool is the sword, from the log the stomp.
