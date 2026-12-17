# forest-logs

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 10 of 19 (960 px, 1.5 screens, x 0-960) |
| Role | combination |
| Shape | bumps, a bank at the start, a hollow, then a hill of three steps up and two down (y 304 to 256) |
| Purpose | Cross the trunk's line from behind a snare, go back over the snare into the hollow and let the trunk roll over, climb the hill it came from, wait for the jaws, jump the thorn root and wait for the leading stone. |
| Introduces | - |
| Develops | rolling-trunk: the snare lies between the hollow and the line, so the way back is a jump over the loop and then the drop into the hollow (a hero hung in the loop is safe under the trunk, and so a hero who is caught has no better answer than to jump) |
| Combines | rolling-trunk + snare: the loop is on the road to the hollow, both ways; rolling-trunk + proximity-thorn + leg-hold: after the hill he waits for the jaws and jumps the root |
| Repeats | snare, rolling-trunk, leg-hold, proximity-thorn, falling-stone |
| Mastered route | 17.70 s from the entrance, 18.95 s with the longer-warnings assist (`ForestLogsTest.logsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, the trunk and the jaws are on fixed clocks): the hollow, the snare, the line, back over the snare into the hollow, out when the trunk is broken, the three steps up, the jaws shut, the thorn root, the stone, the exit; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the trunk comes about 2.4 s in, the stone about 14 s in. A hero who stands where he crossed the line, one who does not wait for the jaws, one who does not wait for the leading stone and one who walks into the thorn root all die at every start (0 of 300 each, `ForestLogsTest.logsKillsAHeroWhoLeavesOutAnAnswer`), and a hero who runs back past the hollow and stands behind it dies at every one (`ForestLogsTest.logsLeavesNoPlaceBehindTheHollow`) |
| Beats | snare@150, rolling-trunk@326, leg-hold@500, proximity-thorn@640, falling-stone@840 |
| Beat time | 17.70 (`ForestLogsTest`) |
| Jumps | 7 (`ForestLogsTest`) |
| Jump chain | 3 beside rolling-trunk (`ForestLogsTest`) |
| First meeting | none required: nothing is introduced; the trunk, the snare, the jaws, the root and the stone were met in `forest-3` and earlier in `forest-4` |
| Optional | none in the room itself; no coin and no page. The cave portal of `forest-logs-den` ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) stands on two stacked one-way ledges at room x 16-80 @152 and x 24-120 @80 over the entrance bank (the decoy portal at room x 32, y 32; `DecoyStart` at x 98) |
| D26 | the exit is reachable: the trunk rolls once and is gone, the hollow can be jumped out of, the steps are 16 px, the jaws shut for 2 s and the stone falls once |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **One rolling trunk, not two**: the second trunk, its hollow and the leg-hold between a line and a hollow are cut (two trunks ran to 22 s); a bank 80 px high at the start stops the trunk; the hill is three rises of 16 px (the chain); the leg-hold stands after the hill, the thorn root on the flat floor after it, a leading stone ends the room. The den's portal came with [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), on two ledges over the entrance bank. |
| Landmark | the trunk on top of the hill with the snare before it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 960 px instead of 1400 and ONE trunk, not two (two trunks, with the waits at each, ran to 22 s); the second hollow, the second snare line and the leg-hold between a line and a hollow are cut, the leg-hold stands after the hill; the thorn root stands on the flat after the hill, not on the bump (a thorn root needs 152 px of flat floor); the hill has three 24 px steps up so the climb is the chain of three required jumps beside the trunk (D271), and a bank 80 px high at the start stops the trunk (D244). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 272 (#1033). Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave portal and `forest-logs-den` are built; the room's near-fern at the entrance moved from x -88 to x -208 so that no foreground piece covers the ledges (rule B). |
| Decisions | D72, D105, D115, D221, D228, D244, D271, D272 |

- `Room` (id 9482), `RoomStart` (id 9483) (8, 176), `RoomExit` (id 9484) x 928-944, y 256-304.
- Floors: the bank x 0-48 top y 224, x 48-80 top y 304, the hollow x 80-112 (floor y 352), x 112-278 top y 304, the hill's steps x 278-302 top y 288, x 302-326 top y 272, its top x 326-390 top y 256, then x 390-414 top y 272, x 414-438 top y 288, x 438-960 top y 304; walls (ids 9485, 9486).
- `Snare` (id 9497) x 150; `RollingTrunk` (id 9498) x 326, line x 190; `LegHold` (id 9499) x 500; `ThornRoot` (id 9500) x 640; `FallingStone` (id 9501) x 840, striking ahead.
- A tree: the trunk (id 9502) x 272 under a mirrored broad crown (id 9503) (#1033).
