# forest-1-lever

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 5 of 12 (640 px, one screen) |
| Role | lesson |
| Shape | rise |
| Purpose | One lever drives two mechanisms in opposite states: pulling it lowers the ladder and stops the lift, pulling again raises the ladder and restarts the lift; both are in view when it is pulled, and a wrong pull costs nothing. |
| Introduces | - |
| Develops | lever: one lever now drives two mechanisms at once, a ladder and a lift, so the player must read both effects, not one |
| Combines | ladder + running-platform: the lift is the only way up to the lever's ledge and the lowered ladder is the only way on to the exit ledge, so the way forward needs both, one after the other, and the same lever is what changes both |
| Repeats | lever, ladder, running-platform |
| Mastered route | 7.45 s (`Forest1LeverLessonTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)); the author played the room on 2026-11-17 (D86) |
| Retry cost | none: the room has no enemy, trap or pit; a wrong pull costs the pull that undoes it (about 0.1 s) |
| D26 | the lever is a reversible toggle; the floor runs under the lever ledge, so from the floor the hero either rides the running lift to the lever or, with the ladder down, climbs it to the exit; 312 lever-timing, pull-count and drop runs and every floor start in both lever states reach the exit without Restart Level (`Forest1LeverLessonTest`) |
| Hints | lever (`HINT_LEVER_BOTH`, #554, D131: one message-only zone over the whole room; the one D33 exception in forest-1) |
| Landmark | the lift beside the lever, the ladder hanging above the gap, the ledge it will reach |
| Status | New (#418, D86, after the D84 playtest). D84 check: (1) taught before gating: the combination is met here, with nothing at stake, before the route room gates progress with it; (2) the effects land on screen: the room is one screen wide (640 px = the camera's view), the lift is 80 px and the ladder 192 px from the lever; since D166 a hanging solid root (x 368-384, y 0-256, from the ceiling; drawn as a root since [#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727)) between the slab and the ladder keeps the 14x28 hero's coyote leap from the slab at least 48 px short of the raised ladder (measured 55 px), with 48 px of floor walk under it ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)); (3) a stuck player always sees something untried: the lever, the running lift or the hanging ladder; (4) the challenge is only boarding a moving lift. The room is built and tested with a scripted hero; the author played it on 2026-11-17, and no novice has played it yet (#129-#131). |
| Decisions | D84, D86, D67 |
