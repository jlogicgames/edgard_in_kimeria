# forest-gate

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 12 of 14 (1536 px, 2.4 screens, x 0-1536) |
| Role | variation |
| Shape | ledges, a 16 px start step, the blocks and the 48 px terrace; the ground ends 32 px above where it began (D272) |
| Purpose | A way out that is not there until you open it: walk a short gauntlet of known dangers to a lever beside a bare wall, pull it, and watch the exit portal grow from the middle of its oval; then walk into it. |
| Introduces | lever-portal |
| Develops | - |
| Combines | - |
| Repeats | lever, redmob, leg-hold, falling-stone, mosquito-swarm, proximity-thorn |
| Mastered route | 13.25 s from the entrance (7.40 s before [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105); 7.50 s until [#1010](https://github.com/jlogicgames/edgard_in_kimeria/issues/1010): the entrance hung 16 px over the floor beside the start step of D272 and the fall took 0.10 s; #974: two blocks, 32 and 48 px, stand before the RedMob and are jumped one after the other, a third after the jaws, and a 48 px terrace carries the portal; 6.95 s before; `RoomReplayTest`, three identical attempts; no healer sends him back here since D243): stand short of the first low swarm and jump it as it comes, beat the RedMob, the same at the second low swarm, leap the two thorn roots and the two tufts, stand short of the leg-hold until it snaps empty, walk over the shut jaws and stop short of the shards of the stone that strikes ahead until it has landed, pull the lever, walk the 96 px to the portal; 16.27 s from the slowest of 720 starts, 17.10 s with the longer-warnings assist (`ForestGateTest`); under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the leg-hold, about 10 s into the route; at the new dangers (`ForestGateTest.aDeathAtTheNewDangersIsPinned`, at once and at the latest start): the first low swarm 3.05 and 5.12 s, the second 6.80 and 9.42 s, the roots 7.72 and 10.72 s, the tufts 8.68 and 11.68 s, and a hero who leaves any of these four answers out dies there at every start, with and without the longer-warnings assist, the swarms flying as shipped (0 of 300, `aDangerLeftOutIsNotWalkedThrough`); a death or a restart closes the portal again and the lever stands unpulled, so a retry always pulls it again. Nothing lethal lies between the lever and the exit, so no death comes after the pull |
| Beats | mosquito-swarm@312, redmob@528, mosquito-swarm@728, proximity-thorn@912, proximity-thorn@1040, leg-hold@1168, falling-stone@1300, lever@1408 |
| Beat time | 13.25 (`RoomReplayTest`) |
| Jumps | 6 (`RoomReplayTest`) |
| Jump chain | 2 beside redmob (`RoomReplayTest`) |
| First meeting | none required: `lever-portal` is `harmless` (it kills nothing), and the lever is a known element. The lever stands calm all the same: the stone before it has fallen when the hero gets there and stays down, the leg-hold is 240 px short and nothing lies past it, and the portal is in the camera's view when it is pulled (the lever at x 1408, the portal at x 1504, the camera's right stop shows x 896-1536) |
| Optional | none |
| D26 | the exit is reachable by pulling the lever, which can never be spoiled: the pull is one way (the lever stays down, the portal stays open until a death or a restart), nothing can fall on or block the lever, and a second pull does nothing |
| Hints | one zone message by the lever, EN first: "Use the lever to open the portal" (32 characters, shown from x 648, past the column of the stone, so the words never lie over the falling stone; the formula of D97, a cue sentence is not needed because the lever is in view); forest-2 has no other hint, so this is the one exception and says why: a way out that is not drawn is the one thing a player cannot be expected to guess (D84) |
| Landmark | the portal that is not there, and then grows from a point |
| Status | new, approved by the author, [#852](https://github.com/jlogicgames/edgard_in_kimeria/issues/852) (2026-12-06): slot before `forest-canopy`, so the canopy stays the room before the boss (until #856 put `forest-fork` between them) and the pre-boss healer scene is untouched Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a `FallingStone` with `ahead` (id 5492, x 628) strikes the hero who runs on over the shut jaws, on the floor or in the air: its zone x 492-644 reaches from y 128 to the floor, it falls from the room top (a 24 px rock, `Collisions` id 5498, hides it). Between the jaws and its shards there is room to stand for one hero (`ForestGateTest`); the shut jaws never open under a foot, so a hero who stops on them is safe there too. The lever moved from x 640 to 672. The thorn root that stood at x 144 was taken out (the author, 2026-12-11): with the stone the room had 1.39 s per beat. A hero who runs blind passed 1 of 100 tries (`BlindRunnerTest`), 0 now. [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): the room grows 192 px before the RedMob, with a low swarm (it flies 22 px over the floor, 48 px to the right and back, so it cannot be gone under and is jumped as it comes, D303) at x 312, and 480 px after it, with a second low swarm at x 728, two thorn roots (x 912 and 928) and two thorn tufts (x 1040 and 1056, from `forest-burrow`, which has no time for them), all with `zoneLeft` 80; and 64 px after the stone, so that a tree (crown-round, x 1416) can stand in the last view, where the moon and the stone's column leave no other place (D162, `WindRoomsTest`). Ordered: a low swarm and a swarm that rises and sinks, each on 192 px, and two roots on 192 px; both swarms are built low (D303). The second swarm stands beside the roots and not after the stone, because nothing may stand between the stone and the exit. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D206, D72, D84, D105, D123 (amended), the new D-number of #852, D303 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 0; `@` the entrance, `r` the RedMob's patrol, `x` the leg-hold, `s` where the stone lands, `L` the lever, `E` the exit; the portal is drawn there only after the pull):

```
col   0         1         2         3         4         5
      01234567890123456789012345678901234567890123456789
y 288 |@                    r         x       s L     E  |
y 304 ==================================================
```

- `Room`, `RoomStart` (32, 256), on the floor beside the start step (x 16-48, top y 288), `RoomExit` (id 3594) x 1504-1520, y 248-256, on the terrace against the right wall, with the property `dormant` = true.
- The floor has no pit and carries the steps of the jump rule (D271), which the sketch leaves out: the start step (id 8834, x 16-48, top y 288), blocks id 7104 (x 80-112, top y 272),
  id 7105 (x 160-192, top y 256) and id 7106 (x 1232-1264, top y 272), and the exit terrace id 7107 (x 1472-1536, top y 256).
- `MosquitoSwarm` (ids 9699, 9694) x 312 and 728, top y 282, `offPos` 3 (low; #1105); `RedMob` at x 528 (a short patrol; no cover block, since nothing in the room is met for the first time); `ThornRoot` (ids 9695, 9696) x 912 and 928, `ThornTuft` (ids 9697, 9698) x 1040 and 1056, `zoneLeft` 80, `zoneRight` 64 (#1105); `LegHold` x 1168; `FallingStone` x 1300 (`ahead`); the lever `Trigger` x 1408 whose `target` is the `RoomExit`; one `Hint` zone x 1384-1536.
- Trees (D162): a second one, crown-round, at x 1416 since #1105; a `Decor` trunk at x 288 under a `crown-droop-fine` crown at x 192 (208 x 160, centred on the trunk), kept left of the moon (screen x 432-512) at every camera of the room, because a crown over the moon lifts its body past the decor tier at the room's left camera (`validateContrast` measured 0.226 against the 0.200 limit there with the crown at x 304; 0.160 at x 192).
