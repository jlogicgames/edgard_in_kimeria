# forest-midges

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 7 of 18 (1300 px, 2 screens, x 0-1300) |
| Role | combination |
| Shape | descent, the floor steps down 32 px after the stump and ends 48 px lower than it began |
| Purpose | Jump the first loop only while the swarm that sinks through the hanging place is low, jump the loop in the snail's sight, hop the low swarm and the last loop, then the pit. |
| Introduces | - |
| Develops | - |
| Combines | snare + mosquito-swarm: a hero hung in the loop is stung when the swarm sinks through the hanging place, and a hero in the air over the loop is stung when it is high, so the loop is jumped while the swarm is low; snare + snail: the second loop lies in the snail's sight, a hero hung in it hangs above the gob and is let down at 3 s; mosquito-swarm + snail: the low swarm lies beyond the snail, so the snail is killed from a safe stand before the swarm is hopped |
| Repeats | snare, mosquito-swarm, snail, leg-hold |
| Mastered route | 12.77 s from the entrance (`Forest4RoomsTest.midgesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.07 s from any of them, and 13.60 to 17.90 s with the longer-warnings assist, the wait for the swarm, the gob and the snail included): the first loop when the swarm is low, a stump, the second loop, the snail from a stand where its gob can be hopped, the low swarm, the last loop, the pit and the jaws, which are crossed shut |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who walks into the loops dies at every start (0 of 300), one who walks into the low swarm dies at every start (0 of 300), one who does not wait for the jaws dies at every start (0 of 300), and one who jumps the first loop without a look at the sinking swarm passes 188 of 300 starts, a rhythm obstacle (`Forest4RoomsTest.midgesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | snare@296, mosquito-swarm@300, snare@500, snail@730, mosquito-swarm@820, snare@990, leg-hold@1210 |
| Beat time | 12.77 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside mosquito-swarm (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the snare was met in `forest-noose`, the swarm in `forest-hollow` and the snail in `forest-1` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the snare never kills by itself and a hung hero is let down at 3 s (D251), the swarm and the snail run on their own clocks, and the pit is 48 px wide |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The swarm over the first loop sinks only 72 px (a hung hero is always stung); the snail's sight begins at the second loop's edge (snare x 500, snail x 730); the hollow at y 336 is a floor step of 32 px and the room ends 48 px lower; the third swarm is low and horizontal and hopped; the loop at y 336 and the YellowMob are cut; two stumps and a leg-hold after the pit were added. |
| Landmark | the swarm over the first loop |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1300 px as drafted, the floor 288, 320 and 336 high (descent) instead of 304 and 336; two stump blocks 32x24 (x 100 and x 360) for the jumps of D271 and a leg-hold at x 1210 after the pit, crossed shut (a hero who ran blind passed 2 of 100 tries without it); the swarm over the first loop sinks only 72 px (y 184 to 256) so that a hero hung in the loop is always stung within the 3 s of the hold; the third swarm is a low horizontal one at x 820 to 836 that is hopped, instead of one at the hanging height (a swarm that hangs over the last loop cannot be crossed by a jump); the draft's loop at y 336 and the YellowMob are cut for time. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 104. |
| Decisions | D72, D105, D220, D228, D271, D272 |

- `Room` (id 9425, `leaves` 10), `RoomStart` (id 9426) (8, 240), `RoomExit` (id 9427) x 1268-1284, y 288-336.
- Floors: x 0-460 top y 288, x 460-1090 top y 320, the pit x 1090-1138, x 1138-1300 top y 336; the stumps x 100-132 and x 360-392 top y 264; walls (ids 9428, 9429).
- `Snare` (ids 9435, 9437, 9440) x 296, 500 and 990, bend left; `MosquitoSwarm` (id 9436) x 300, y 184 to 256, vertical, and (id 9439) x 820, y 296, horizontal, `offPos` 1; `Snail` (id 9438) x 730; `LegHold` (id 9441) x 1210, y 320.
- A tree: the trunk (id 9442) x 104 under a broad crown (id 9443).
