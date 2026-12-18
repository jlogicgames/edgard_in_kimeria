# forest-hollow

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 7 of 14 (928 px, 1.45 screens, x 0-928; widened by 192 px before the exit for the jump rule, [D271](../DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974)) |
| Role | variation |
| Shape | flat, two steps of 16 px before the exit |
| Purpose | Meet the mosquito swarm on open floor with a stone beside the hero, find that the sword cannot kill it, then jump a low swarm head on, jump a thorn root, and jump a second root and the rising swarm behind it in one leap while the swarm hangs low. |
| Introduces | mosquito-swarm |
| Develops | - |
| Combines | - |
| Repeats | proximity-thorn |
| Mastered route | 13.52 s from the entrance (`RoomReplayTest`, three identical attempts), with no charge and the stone left lying: wait short of the low swarm until it comes, jump it, leap the two thorn roots, wait before the next two roots until the rising swarm has sunk and jump all at once, which lands him on the first of the two steps (16 px high and 176 px wide), leap the two thorn tufts on it and on to the second (32 px, #974) with the exit; 11.38 s before the steps (14.10 s while the first step was 48 px wide and bare); 7.12 to 13.53 s over every start delay through 12 s, the same with and without the longer-warnings assist (`ForestHollowTest`), at most 13.57 s over 720 starts one frame apart (`ForestHollowTest`); 7.70 s on a collection return, the swarms gone if killed (`RoomReplayTest`); the second root and tuft of each pair ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)) changed none of these times |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room, at most about 14 s (a death at the tufts on the first step, the review of #974, costs the whole route: 12.03 s at once, 13.43 s at the latest start, `ForestHollowTest.aDeathAtTheNewThornsIsPinned`; at the first pair of roots 6.70 to 7.97 s, at the second 8.15 to 9.42 s): walking blind into the low swarm costs 1.28 s, into the thorn roots 2.80 s; jumping the second pair blind meets the rising swarm at 64 of 145 start moments, the soonest after 4.70 s (`ForestHollowTest`); a hero who walks on at any of the three pairs dies there at every start, with and without the longer-warnings assist (0 of 300, `aDangerLeftOutIsNotWalkedThrough`) |
| Beats | mosquito-swarm@224, proximity-thorn@416, proximity-thorn@604, mosquito-swarm@660, proximity-thorn@784 |
| Beat time | 13.52 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside proximity-thorn (`RoomReplayTest`) |
| First meeting | mosquito-swarm: beat 1, pocket at x 134, on open floor 40 px short of the swarm's sweep (x 180), the stone beside him: the swarm flies to and fro in front of him and cannot reach him, and the second swarm is out of the camera's view (`FirstMeetingPocketTest.forestHollowTheSwarm`) |
| Optional | kill a swarm with the stone in the pocket (21 of 32 throws sampled over its period reach the low one) or with a fireball (every sampled cast); a missed stone can be picked up again. Lore page 6 lay on two planks in the entrance corner until [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): it moved into `forest-pale-cave`, so that each page lies in one place (`ForestPagesOnceTest`). The two planks (ids 1771, 1772) led to nothing after that and are gone since [#1101](https://github.com/jlogicgames/edgard_in_kimeria/issues/1101) (D299, the author's remark of 2026-12-17), and with them the shape `shelves`. The route, the jumps and the blind runner's passes (3 of 100) are unchanged (`ForestHollowTest`, `RoomReplayTest`, `BlindRunnerTest`) |
| D26 | the exit is always reachable: nothing in the room is one-shot, both swarms have a free way past at every phase (checked at load and swept in `ForestHollowTest`), no ammunition or stone is needed |
| Hints | none (forest-2 has none, D33; new monsters are met in play, D100) |
| Landmark | the cloud rising and sinking before the exit |
| Status | new, [#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645) (card and room approved by the author 2026-11-27). The jump over the low swarm in the room: taken standing 18 px short of its line it clears from 271 of the 384 frames of the swarm's period, 36 px short from 184 (it turns at the ends of its 80 px line). D84 check: the first swarm is in view from the entrance; its danger lies inside what is drawn; the stone lies where he first watches it. Built and tested with a scripted hero; checked in the game and accepted by the author 2026-11-28 ([#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645)). Re-tuned for the 14x28 hero afterwards (#705, D166): the rising swarm flies 6 px higher (the same share of its period is open under the 30 px clearance, 51 of 145 blind starts die as before) and the thorn zone grew from 64 to 80 px Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a second thorn root (id 5491, x 620) just before the rising swarm turns the walk under it into a jump over both, open for about 2.2 s of the swarm's cycle, while it hangs low (`ForestHollowTest`). A hero who runs blind passed 8 of 100 tries (`BlindRunnerTest`), 4 now. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): a second thorn root beside each (x 432 and 604, one leap each) and a second tuft on the first step (the old one moved from x 768 to 800, the new one at 784); the roots have `zoneLeft` 88 and the tufts 80, so a hero who walks on is hit with the longer-warnings assist too. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D72, D100, D105, D151, D166, D303 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 0; `@` the entrance, `o` the stone, `m` a swarm on its line, `^` a thorn root, `E` the exit):

```
col   0         1         2         3         4         5       
      0123456789012345678901234567890123456789012345678901234567
y 272 |                                                  ###   E |
y 288 |  @   o     <mm..m>       ^           ^  m     ######     |
y 304 ============================================================
```

- `Room`, `RoomStart` (32, 256), `RoomExit` x 896-912, y 256-304, on the floor against the right wall. Since #974 (D271) two steps stand before it, after the rising swarm (`#` in the sketch): x 704-880 up to y 288 (16 px) and x 880-912 up to y 272 (32 px), against the wall, with the exit on the second. Since the review of #974 a `ThornTuft` (id 9126, x 768, `zone` 64, a known trap, proximity-thorn) stands on the first step, so the steps are no longer bare ground (D220): the leap over the second root and the rising swarm comes down on the first step, short of the tuft, and the hero jumps the tuft and then the second step, the last two in a row with the tuft and the rising swarm (x 656-678) within 96 px. The first step is 176 px wide, more than a running jump carries from its foot (at most 97 px to the body's front), so no jump from the floor lands on the second; the room is 192 px wider than before (the sketch shows the room before the steps).
- Walls x 0-16 and x 912-928, y 0-304; floor x 0-928, y 304-368, gapless.
- `MosquitoSwarm` (id 596) x 192, y 298 in the map (the SpawnPoints layer is drawn 16 px up: top y 282, its bottom 4 px over the floor), `offPos` 5: it flies x 192-272 (5 tiles of 16 px).
- `ThornRoot` (id 597) x 416, y 296 in the map, `zone` 88 (80 with the first D166 re-tune, 64 before), and beside it (id 9696) x 432, `zoneLeft` 88, `zoneRight` 64 (#1105).
- `ThornRoot` (id 5491) x 620, y 296 in the map: the second root, 36 px before the rising swarm, and beside it (id 9697) x 604, both `zoneLeft` 88, `zoneRight` 64 (#1105); `ThornTuft` (ids 9698, 9126) x 784 and 800 on the first step, `zoneLeft` 80, `zoneRight` 64 (id 9126 stood at x 768 with `zone` 64 before #1105).
- `MosquitoSwarm` (id 598) x 656, y 292 in the map, `isVertical`, `offNeg` 3: its bottom 10 to 58 px over the floor.
- `Stone` (id 599) x 100, y 308 in the map (resting on the floor).
