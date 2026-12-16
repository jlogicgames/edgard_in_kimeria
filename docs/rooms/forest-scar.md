# forest-scar

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 13 of 18 (840 px, 1.3 screens, x 0-840) |
| Role | combination |
| Shape | descent, a bank 80 px high at the start, a hollow, a hill of three steps up and two down, the floor 80 px lower than the bank and a ledge of 16 px at the exit |
| Purpose | Cross the trunk's line, go back into the hollow and let the trunk roll over, climb the hill it came from, then cross the owl's sight in its dark spells: hop a stump, jump the thorn root, strike the yellow mob and climb the last ledge. |
| Introduces | - |
| Develops | rolling-trunk: the hero meets the trunk with no snare and no leg-hold, so the whole answer is the hollow and the way out of it; owl: its sight begins where the hill ends, so the climb is made unseen and the walk that follows is made only in the dark |
| Combines | owl + rolling-trunk: the trunk's hill ends where the owl's sight begins, a hero who waits out the trunk in the hollow arrives at the edge of the eyes with the clock of the owl already running; owl + proximity-thorn + yellowmob: the stump, the root and the mob stand in its sight, and the stroke at the mob is made only in the dark |
| Repeats | rolling-trunk, owl, proximity-thorn, yellowmob |
| Mastered route | 14.23 s from the entrance (`Forest4RoomsTest.scarIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.93 s from any of them, and 14.65 to 17.70 s (18.00 before #977 PR 7d) with the longer-warnings assist, the waits for the trunk and for the owl's dark included): the hop over the hollow, the line, back into the hollow, out when the trunk is broken, the three steps up, a stop short of the owl's sight, the stump, the thorn root, the yellow mob struck down in the dark and the ledge; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the trunk comes about 4 s in, the owl's sight about 9 s in. A hero who does not look at the owl, one who stands where he crossed the line, one who walks into the thorn root and one who does not strike the mob die at every start (0 of 300 each, `Forest4RoomsTest.scarKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | rolling-trunk@326, proximity-thorn@640, owl@660, yellowmob@730 |
| Beat time | 14.23 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside rolling-trunk (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the trunk, the owl, the root and the mob were met earlier in `forest-4` and in `forest-3` |
| Optional | none in the room; no coin and no page. The decoy portal of `forest-scar-den` ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges over the entrance (x 16-80 @152 and x 16-144 @80); three hops up from the floor take him in, no running jump does |
| D26 | the exit is reachable: the trunk rolls once and is gone, the hollow can be jumped out of, the owl shuts its eyes every 4 s for longer than a hop, the root pops and sinks and the mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The owl does not watch the trunk's line (every such version ran 19 to 23 s): its sight begins where the hill of three steps ends, so the trunk and the owl are two beats; **the magpie and its cone are cut** and there is no pit; a stump, a thorn root, the YellowMob on the floor and a 16 px ledge at the exit. The den's portal waits for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960). |
| Landmark | the hollow under the hill with the trunk on top of it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 840 px instead of 1450 (a route with the trunk, the hollow and the owl over the whole of it ran to 23 s with the waits); the owl no longer watches the trunk's line, its sight begins where the hill ends, so the hollow does not hide the hero from the owl and the owl's part is a separate beat; the magpie and its cone are cut (its snag is 200 px tall and reaches the moon on any floor above 304, as in `forest-gorge`); the hard den's portal is not built ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); a hill of three steps (as in `forest-logs`) stands under the trunk for the jumps D271 asks for, and a stump and a ledge of 16 px at the exit; the yellow mob stands on the floor before the ledge. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 250. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the hard den with one coin is built; the foreground `near-fern` moved from x -88 to -230 so that no piece covers the ledges (rule B). |
| Decisions | D72, D105, D115, D221, D228, D244, D250, D271, D272 |

- `Room` (id 9547, `leaves` 10), `RoomStart` (id 9548) (8, 176), `RoomExit` (id 9549) x 808-824, y 240-288.
- Floors: the bank x 0-48 top y 224, x 48-80 top y 304, the hollow x 80-112 (floor y 352), x 112-278 top y 304, the hill's steps x 278-302 top y 288, x 302-326 top y 272, its top x 326-390 top y 256, then x 390-414 top y 272, x 414-438 top y 288, x 438-792 top y 304, the ledge x 792-840 top y 288; the stump x 480-512 top y 280; walls (ids 9550, 9551).
- `RollingTrunk` (id 9566) x 326, line x 190; `Owl` (id 9564) x 660, y 104, on the snag (id 9565) x 708; `ThornRoot` (id 9567) x 640; `YellowMob` (id 9568) x 730.
- A tree: the trunk (id 9569) x 250 under a broad crown (id 9570).
