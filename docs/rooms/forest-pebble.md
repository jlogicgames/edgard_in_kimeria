# forest-pebble

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 4 of 18 (1100 px, 1.7 screens, x 0-1100) |
| Role | combination |
| Shape | pits, two steps and a gap before a ledge |
| Purpose | Cross the owl's sight in two spells of dark with a plain stone in the way of every stop, then stop short of a leading stone's shards, outside the column of the plain stone that stands over the place one would stand. |
| Introduces | - |
| Develops | - |
| Combines | owl + falling-stone: the owl forbids movement while its eyes are open and the plain stone forbids standing in its column, so the hero stands only on the safe floor between the columns; falling-stone + falling-stone: the leading stone's shards lie beside a plain stone's column, so the place to wait for it is short of that column |
| Mastered route | 11.80 s from the entrance (`Forest4RoomsTest.pebbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 15.78 s from any of them, and 12.20 to 16.58 s with the longer-warnings assist): two hops up the steps outside the owl's sight, the gap and the first two stones in the first spell of dark, the thorn root and the step in the second, a stop short of the plain stone while the leading one lands, the last thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second spell of dark ends about 9 s into the route. A hero who does not look at the owl dies at every start (0 of 300), one who runs on into the leading stone dies at every start (0 of 300) and one who stands under the plain stone beside its shards dies at every start (0 of 300) (`Forest4RoomsTest.pebbleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | falling-stone@350, owl@516, proximity-thorn@650, falling-stone@850, proximity-thorn@992 |
| Beat time | 11.80 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the stones in `forest-0-stone` and `forest-gate` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a stone falls once and is spent, the owl shuts its eyes every 4 s, and every stop the route needs lies between the columns |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The beetle is cut (a runner always escapes it); the entrance is two 16 px stairs and a gap, out of the owl's sight (owl x 510, y 136); two thorn roots (x 650, 992) give the jumps; the leading stone's zone starts 136 px ahead of it; a ledge 760-900 @ 288. |
| Landmark | the owl over a floor of stone columns |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1100 px instead of 1300 and the beetle at its end is cut (a beetle that bursts after a runner has gone by is no obstacle, and the room had no time for it); the pit at the entrance is three steps and a gap (the chain of three jumps D271 asks for stands outside the owl's sight, so it costs no spell of dark); the owl stands at x 510 so that its sight (x 270 to 782) is crossed in two spells; two thorn roots instead of the stone at the pit, to give the jumps; the leading stone's zone starts 136 px before its column (a drop of 288 px, `docs/TRAPS.md`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two crowned trees (D162, #1033), x 184 and x 984. |
| Decisions | D72, D105, D220, D228, D229, D250, D271, D272 |

- `Room` (id 9361, `leaves` 10), `RoomStart` (id 9362) (8, 256), `RoomExit` (id 9363) x 1068-1084, y 256-304.
- Floors: x 0-190 top y 304, the steps x 190-222 top y 288 and x 222-254 top y 272, the gap x 254-302, the floor x 302-760 top y 304, the ledge x 760-900 top y 288, x 900-1100 top y 304; walls (ids 9364, 9365).
- `Owl` (id 9372) x 510, y 136, on the snag (id 9373) x 478; `FallingStone` (ids 9374, 9375) x 350 and x 450, plain; `ThornRoot` (id 9376) x 650; `FallingStone` (id 9377) x 850, plain, and (id 9378) x 880, `ahead`; `ThornRoot` (id 9379) x 992.
- Trees (#1033): the trunk (id 9380) x 184 under a mirrored broad crown (id 9381), and the trunk (id 12331) x 984 under a mirrored fine round crown (id 12332).
