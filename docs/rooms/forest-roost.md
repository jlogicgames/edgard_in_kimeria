# forest-roost

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 5 of 14 (736 px, 1.15 screens, x 0-736) |
| Role | variation |
| Shape | flat |
| Purpose | Meet the flying beetle from under a low ledge it cannot dive through, watch it hear the hero, fly up over the ledge and hang above him, then get away from where its dive points; a thorn root before it and, after it, a stone that strikes ahead of a runner (stop short and let it fall). |
| Introduces | flying-beetle |
| Develops | - |
| Combines | - |
| Repeats | proximity-thorn, falling-stone |
| Mastered route | 5.45 s from the entrance, 5.87 s with the longer-warnings assist, whose stone falls later (5.17 s before #947, 5.07 s before the review's 88 px root zone moved the entrance 12 px left) (`RoomReplayTest`, three identical attempts, `ForestRoostTest` asserts it with and without the assist and with starts delayed through a whole patrol): jump the thorn root and walk on: the beetle notices him, comes after him, draws its dive and bursts behind him, then stop short of where the stone falls and walk on to the exit; as long on a collection return (the route never meets the beetle, `RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death on the mastered pace is under the falling stone, 4.62 s from the entrance for a hero who runs on under it (5.37 s before #947), the beetle's burst 3.35 s for one who stops in its reach (`ForestRoostTest.stoppingUnderTheBeetleOrTheStoneDiesAtTheCardsTimes`). The beetle is beat 2, so its first meeting has no retry limit. **Since [D172](../DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the flying beetle is outrun by starting within 0.28 s of its commit (0.70 s with the assist). |
| Beats | proximity-thorn@132, flying-beetle@470, falling-stone@616 |
| Beat time | 5.45 (`RoomReplayTest`) |
| First meeting | flying-beetle: beat 2, pocket at x 344, on the floor under the one-way ledge (x 320-384, top y 240, 64 px up) the beetle's line crosses: it hears him, notices, flies up over the ledge and hangs above him, and cannot commit because the ledge cuts the line of its dive. A hero whose centre is at x 319 to 366 is never committed to, beside the ledge on either side he is. The thorn root (x 132-148) is 196 px from the pocket (`FirstMeetingPocketTest.forestRoostTheFlyingBeetle`, acting `NOTICE`) |
| Optional | the ledge: a hero on it is dived at from above and can leave the blast's reach either way (`ForestRoostTest`). Killing the beetle with a thrown or cast shot takes a jump (D145) and is never needed. No lore page ([D199](../DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132)): the room has no fair ledge (a plank puts a walk off under the thorn root or the falling stone), so page 5 is not here: it lies in `forest-roots-cave` |
| D26 | the exit is always reachable: nothing on the route is one-shot but the stone, which closes nothing, the ledge is not needed for the exit, and the beetle can never hold a place (running on always leaves its blast's reach) |
| Hints | none (forest-2 has none, D33; new monsters are met in play, D100) |
| Landmark | the low ledge the beetle flies over |
| Status | new, [#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330) (card approved by the author 2026-11-26: a new room, fifth in forest-2). D84 check: the beetle is in view from the entrance, what it does is shown before it acts (the gathering and the line), the answer on the floor is to keep running. Built and tested with a scripted hero (`ForestRoostTest`, `FirstMeetingPocketTest`, `RoomReplayTest`). Re-tuned for the 14x28 hero (#705, D166): the thorn root's zone grew from 64 to 80 px, so a hero who walks into it at 129 px/s is still hit; the root moved 4 px right (x 132) and the entrance 12 px left (x 20), because the wider zone may not cover the entrance and the root stays 96 px from the beetle's line. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the ledge and the beetle's line rose 16 px and its hearing grew to 112 px; the times are unchanged. Card approved by the author 2026-11-29, after the build. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): the stone (id 420) strikes ahead (`ahead`): its zone is x 500-632, y 128-304, 116 px before the column and tall enough that a jump does not pass over it, so an even run is hit at every start and a 0.3 s stop passes (`ForestRoostTest`). A hero who ran blind passed 42 of 100 tries (`BlindRunnerTest`), 0 now. The beetle punishes a long stand behind the ledge (17 of 24 starts at x 390); from the stone's zone on it has burst behind the hero, so a stop there is free. The stone hangs 4 px higher, its roots grown into the soil: at y 96 they read 0.277 against the overhang's dark fringe (the active tier's floor is 0.28). [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): the thorn root ordered for this room stands in `forest-scree`. Beside the old root (x 148) it lay 82 px from the beetle's first meeting, which needs 96 px free of other lethal objects, and further left its zone of 80 px or more would reach the entrance (the load check refuses it); widening the room by 16 px to make the place moved the beetle and the stone against every timing this card pins. |
| Decisions | D72, D100, D105, D145, D146, D147, D148, D166, D167, D194, D303 |

Sketch (Y grows downward, floor top y 304, ledge top y 240; one character is 16 px, column 0 is x 0; `@` the entrance, `^` the thorn root, `====` the ledge, `<..ww` the beetle on its line, `.<<<<<<.` its way over the ledge, `####` the soil overhang with the stone's lip `v` under it, some rows left out, `E` the exit):

```
col   0         1         2         3         4
      0123456789012345678901234567890123456789012345
y  32 |                                     ####     |
y  80 |                                     ####     |
y  96 |                                      v       |
y 176 |                   .<<<<<<.                   |
y 224 |               <..         <..ww              |
y 240 |                    ====                      |
y 272 |                                              |
y 288 |  @     ^                                   E |
y 304 ================================================
```

- `Room` (id 425), `RoomStart` (id 426) (8, 256; 20 until the root's zone grew to 88 px, which reached the entrance body), `RoomExit` (id 427) x 704-720, y 256-304, on the floor against the right wall.
- Left wall `Wall` (id 421) x 0-16; floor (id 422) x 0-736, y 304-368, gapless; right wall `Wall` (id 424) x 720-736, y 0-304.
- One-way `Platform` ledge (id 423, no skin: it is not a branch-climb beat) x 320-384, y 240 (256 before D167).
- `ThornRoot` (id 418) x 132, y 296 in the map (the SpawnPoints layer is drawn 16 px up: top y 280, standing on the floor line), `zone` 88 (80 with the first D166 re-tune, 64 before).
- `FlyingBeetle` (id 419) x 470, y 224 in the map (40x32: top y 208, the body's bottom y 240, 64 px above the floor), `offNeg` 14, `offPos` 0: its frame flies x 246-510, rising to a body bottom of y 192 over the ledge; it hears a hero up to 112 px under its body's top (96 before D167).
- `FallingStone` (id 420) x 616, y 108 in the map (top y 92: the layer is drawn 16 px up), `ahead`, trigger zone x 500-632, y 128-304 (`zoneX` 500, `zoneY` 128, 132x176; x 600-632, y 272-304 until #947): it hangs under a drawn soil overhang x 592-656, y 0-96 (Background tiles; since #947 solid to y 92, where the stone hangs) and starts at its lip's top, y 92, a 196 px drop (y 96 and 192 px until #947; D194, #792; it started at the room top, y 0, with 288 px and 0.80 s). On the default line the lip showed only half at the screen's top edge beside the fireball icons (seen in the web build, D71), and at y 48 the drifting cloud lay behind it once the camera scrolled (D146).
