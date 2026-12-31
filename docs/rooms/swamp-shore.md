# swamp-shore

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 1, room 1 of 3 (1184 px, 1.9 screens, x 0-1184) |
| Role | combination |
| Shape | pits, two broad islets and two narrow ones in black water |
| Purpose | Learn that black water is a pit: it holds nobody. Then prove the known answers on small ground: leap to an islet a drowned man walks, clear a reed that leaves no run-up, and cross two narrow islets under a mosquito swarm, choosing the moment of every jump, to a bank where the second drowned man waits. |
| Introduces | black-water |
| Develops | mosquito-swarm: it flies over islets no wider than two steps. He may stand under it, and must not jump into it |
| Combines | redmob + proximity-thorn: a landing beside the whip and a take-off beside the reed on islets with water on both sides, so neither can be given room by stepping back |
| Mastered route | 11.25 s from the entrance (slowest start 15.70 s, the waits for the first drowned man, the leading bough and the swarm included; 11.67 and 16.12 s with the longer-warnings assist) (`SwampShoreTest.theRoomIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes): the reed, a run on from under the first bough, two waters with the sword drawn, a stop until the leading bough has fallen, the second reed with the jump cut short, the moment of the swarm, three waters, the sword; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last drowned man, about 11 s: the whole room. A hero who does not look at the swarm dies on 150 of 300 starts (`SwampShoreTest.whoRunsOnMeetsTheSwarmOnOneStartOfTwo`) |
| Beats | proximity-thorn@168, falling-stone@192, redmob@390, proximity-thorn@616, falling-stone@625, mosquito-swarm@861, redmob@1064 |
| Beat time | 11.25 (`SwampShoreTest`) |
| Jumps | 7 (`SwampShoreTest`) |
| Jump chain | 3 beside redmob (`SwampShoreTest`) |
| D26 | nothing is spent on the way: every gap is crossed by a plain jump from either side, and every monster can be jumped over or killed with the sword |
| Repeats | falling-stone |
| Hints | none |
| Landmark | two islets no wider than two steps, the dead wood mirrored between them |
| Status | new, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267) (card approved by the author 2026-12-31; built and measured with a scripted hero; played by the author on desktop, 2026-12-31: "I played, I like everything" (translated)). Change from the approved card: 48 px wider (1136 to 1184), because a reed needs 64 px of floor on both sides (`ThornTrap`): the third bank is 144 px, not 96, with 64 px behind the reed instead of 32, so the hop over it still has to be cut short. The boughs and the swarms were added and approved on 2026-12-31. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D71, D72, D105, D167, D220, D271, D272 |

The drowned man is the `RedMob` and the sharp reed the `ThornRoot` in a Swamp look: a reskin, so the card claims no introduction for them (D72).

Sketch (floor top y 304, water surface y 320; one character is 16 px; `^` a reed, `<D>` a drowned man, `~` black water, `E` the exit):

```
      0         1         2         3         4         5         6         7
      01234567890123456789012345678901234567890123456789012345678901234567890
y 288 |@         ^            <D>              ^                       <D>      E|
y 304 |===============~~~~~~=======~~~~~~=========~~~~~~==~~~~~==~~~~~===========|
```

- Banks and islets: 0-240, 336-448, 544-688, 784-816, 896-928, 1008-1184. Water: 96, 96, 96, 80 and 80 px; a jump from flat ground carries about 114 px.
- Reeds: x 160-176 on the first bank, dry ground on both sides, the first thing met, 80 px from the hero's start; x 608-624 on the third, 64 px after its edge. 64 px of ground lie behind it, so the hop over it is cut short by letting go of the direction in the air; a full jump ends in the water.
- Mosquitoes: one swarm, box 800 to 922 (its left edge flies 800-900), bottom 36 px above the ground, there and back in 8.0 s. Whoever stands is under it (the hero is 28 px tall); whoever jumps through that height beside it dies. He sets off when it is just past the first narrow islet going right, or near the right end of its line, going or coming back: about four moments of ten (`SwampShoreTest`, a jump tried at every frame of its line).
- Rotten boughs: one on a trunk at x 232, over x 192-224, where the hop over the first reed lands: in view from the entrance, 112 px from the hero's start, and it punishes a stop between the reed and the water (the author, 2026-12-31: away from the entrance; it hung over x 72-104); two on a trunk at x 616, over 576-608 and 625-657: the first punishes a stop before the reed, the second (leading) a run on past it.
- Swarms off the way: left edge 376-412 and 1072-1130. They fly 28 px over the head of a hero who walks, where the learned way never jumps, and kill whoever jumps there for nothing. High in the air, out of reach of a full jump: 90-170, 255-340, 440-520, 690-770 and 940-1030. They ask for nothing on the way and count as no beat, as in the caves (D300).
- Drowned men: one walks 344-436, one 1016-1112. The first is watched from the bank before the jump.
