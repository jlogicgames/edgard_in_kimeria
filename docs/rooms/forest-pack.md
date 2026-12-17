# forest-pack

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 9 of 19 (1000 px, 2 screens, x 0-1000) |
| Role | combination |
| Shape | rise, the floor climbs 64 px in four 16 px steps at the end (y 304 to 240) |
| Purpose | Jump a thorn root, stop in front of a stump with a wolf that answers a swing, jump its lunge so it runs under the hero into the stump and land on its back while it recovers, wait for the leading stone, climb four steps and strike the YellowMob. |
| Introduces | - |
| Develops | wolf: the stump behind the hero stops the lunge where he can land on the wolf's back (D165), the answer the plain floor does not give (it runs on 118 px past him) |
| Combines | wolf + proximity-thorn: the root lies before the stump, so he jumps it and then must stand still, in the wolf's sight, for the fight |
| Repeats | proximity-thorn, wolf, falling-stone, yellowmob |
| Mastered route | 12.40 s from the entrance (`Forest4RoomsTest.packIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.92 s from any of them, and 12.82 to 18.33 s with the longer-warnings assist, the wait for the wolf and for the stone included; how long he waits depends on where the wolf trots when he arrives): the root, the stump, the stand, the jump of the lunge and the stomp, the leading stone, four steps and the YellowMob |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last step is made about 12 s into the route. A hero who stands and does not jump the lunge, one who runs on past the wolf, one who does not wait for the leading stone and one who walks into the thorn root all die at every start (0 of 300 each, `Forest4RoomsTest.packKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | proximity-thorn@150, wolf@458, falling-stone@520, yellowmob@940 |
| Beat time | 12.40 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 4 beside yellowmob (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the wolf, the thorn root, the stone and the YellowMob were met in `forest-1` to `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the wolf's lunge is a fixed line that a jump clears and the stump stops, its recovery lasts 0.5 s, the stone falls once, and the steps are 16 px |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The plain stone, the perch, the pit and **both snares are cut** (a snare alone is harmless out of the wolf's reach); a thorn root takes the first snare's place and a stump behind the hero's stand is the wolf's answer: the lunge runs under a jump and stops against it, and the hero lands on the wolf while it recovers (D165); the floor climbs 64 px in four steps with the YellowMob on top. |
| Landmark | the stump with the wolf's range beyond it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1000 px instead of 1350 (the wolf's wait made the draft 23 s); the wolf's range is x 330-490 (the draft's 420) and the plain stone, the perch, the pit and both snares are cut: a snare under a wolf that bays out of reach was not lethal (the hung hero passed 300 of 300), and the second beat is a thorn root instead; a stump 32x32 stands 58 px short of the wolf's range, the answer the draft's flat floor lacked (the wolf runs 118 px past a hero who jumps its lunge and the swing at its wind-up makes it hop back: 364 of 1200 starts hung for ever); the floor climbs 64 px in four steps (D271 jumps) and the YellowMob stands on top. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). The stump was lifted 8 px onto its picture (D294) and moved from x 232 to 240, onto the tile grid: in place it let one run of the hundred through. That is the luck of the seed, no harder room: of 60,000 blind runs 68 passed the old map (0.11 %), 90 with the step only lifted (0.15 %) and 100 as it is now (0.17 %). One crowned tree (D162), x 184. |
| Decisions | D72, D105, D115, D158, D165, D220, D228, D271, D272 |

- `Room` (id 9465), `RoomStart` (id 9466) (8, 256), `RoomExit` (id 9467) x 968-984, y 192-240.
- Floors: x 0-752 top y 304, then four steps x 752-800 top y 288, x 800-848 top y 272, x 848-896 top y 256 and x 896-1000 top y 240; the stump x 240-272 top y 272; walls (ids 9468, 9469).
- `ThornRoot` (id 9476) x 150; `Wolf` (id 9477) x 458, range x 330-490 (`offNeg` 8, `offPos` 2); `FallingStone` (id 9478) x 520, striking ahead; `YellowMob` (id 9479) x 940, y 240.
- A tree: the trunk (id 9480) x 184 under a broad crown (id 9481).
