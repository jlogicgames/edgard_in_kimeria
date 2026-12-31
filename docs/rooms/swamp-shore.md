# swamp-shore

| Field | Value |
| --- | --- |
| Level | swamp-1, play order 1, room 1 of 3 (1184 px, 1.9 screens, x 0-1184) |
| Role | combination |
| Shape | pits, two broad islets and two narrow ones in black water |
| Purpose | Learn that black water is a pit: it holds nobody. Then prove the known answers on small ground: leap to an islet a drowned man walks, clear a reed that leaves no run-up, and cross two narrow islets to a bank where the second drowned man waits. |
| Introduces | black-water |
| Develops | - |
| Combines | redmob + proximity-thorn: a landing beside the whip and a take-off beside the reed on islets with water on both sides, so neither can be given room by stepping back |
| Mastered route | 10.52 s from the entrance (slowest start 14.97 s, the wait for the first drowned man to leave the landing included; the longer-warnings assist changes nothing) (`SwampShoreTest.theRouteFromEveryStart`, 1200 start moments one frame apart, every one passes): the reed, two waters with the sword drawn, the reed with the jump cut short, three waters, the sword; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the last drowned man, about 10 s: the whole room |
| Beats | proximity-thorn@168, redmob@390, proximity-thorn@616, redmob@1064 |
| Beat time | 10.52 (`SwampShoreTest`) |
| Jumps | 7 (`SwampShoreTest`) |
| Jump chain | 3 beside redmob (`SwampShoreTest`) |
| D26 | nothing is spent on the way: every gap is crossed by a plain jump from either side, and every monster can be jumped over or killed with the sword |
| Hints | none |
| Landmark | two islets no wider than two steps, the dead wood mirrored between them |
| Status | new, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267) (card approved by the author 2026-12-31; built and measured with a scripted hero, not yet played by a person). Change from the approved card: 48 px wider (1136 to 1184), because a reed needs 64 px of floor on both sides (`ThornTrap`): the third bank is 144 px, not 96, with 64 px behind the reed instead of 32, so the hop over it still has to be cut short. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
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
- Reeds: x 160-176 on the first bank, dry ground on both sides, the first thing met; x 608-624 on the third, 64 px after its edge. 64 px of ground lie behind it, so the hop over it is cut short by letting go of the direction in the air; a full jump ends in the water.
- Drowned men: one walks 344-436, one 1016-1112. The first is watched from the bank before the jump.
