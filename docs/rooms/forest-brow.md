# forest-brow

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 16 of 17 (880 px, 1.4 screens, x 0-880): the last room of the level, whose checkpoint ends it; before D262 it was the last room before the boss, so the healer's door was its exit |
| Role | challenge |
| Shape | descent, the ground ends 48 px under the entrance bank (a ledge at y 272 after two risers of 16 px; it ended on the floor, y 304, behind a bump) |
| Jumps | 7 (`Forest3TrunkBRoomsTest`) |
| Jump chain | 3 beside hedgehog (`Forest3TrunkBRoomsTest`) |
| Purpose | The level's three new threats together: a trunk that sends the hero back to the hollow where the magpie's cone is about to fall, then a second trunk whose only hollow holds a hedgehog. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + magpie: the turn back to the hollow draws the cone into it, so the cone is spent before the trunk is sent; rolling-trunk + hedgehog: the only hollow is taken, so the hedgehog is stomped soft before the second trunk is sent; rolling-trunk + leg-hold: after the hollow two risers come a hop apart and the first tread carries a leg-hold the hop to the ledge clears |
| Mastered route | 17.22 s from the entrance (`Forest3TrunkBRoomsTest.browIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, and 15.73 s with the longer-warnings assist): up the first step into the magpie's sight, turn back to spend the cone, send the trunk, hide from it, up the hill, stop for the next cone, off the cliff onto the hedgehog before it rolls up, send the second trunk, hide, then out of the hollow and over the leg-hold's tread to the ledge in two hops, stopping for the cone between them; under the 20 s of D19. The 7 jumps counted include one repeat of a climb the route makes twice (the step at x 232); 6 are distinct places, still over the level's 5 (review of PR 996, #975). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk is hidden from about 12 s into the route. A hero who does not spend the cone dies at every start (0 of 300, whether he turns at the line or up to 40 px past it), so does one who leaves the hedgehog in the second hollow, and one who hides from neither trunk (`Forest3TrunkBRoomsTest.theBrowKillsAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`Forest3TrunkBRoomsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | rolling-trunk@436, magpie@496, hedgehog@556, leg-hold@706, rolling-trunk@796 |
| Beat time | 17.22 (`Forest3TrunkBRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a trunk rolls once and is gone, a dead hedgehog stays dead, and the hollows and bumps are left by a jump; a magpie throws at a moving hero only |
| Hints | none (forest-3 has none, D33) |
| Landmark | the dead tree with the magpie between the two trunks |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 880 px instead of 1400, the cut being empty walks; the magpie sits past the first trunk instead of before it, so that its sight opens 24 px before the first line and the turn back draws the cone; the entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244); the hill begins before the line, at x 256, so that its step at y 256, where the mist behind swallows a fallen cone, is far enough left for the contrast gate #975: the end after the second hollow is a stair of two risers a hop apart and a ledge at y 272 that carries the second trunk (it stands where it stood: y 240 in the file, x 784), the exit (id 7972) moved from y 256 to y 224; a leg-hold (new id) on the first tread, x 700, is the fifth beat (17.22 s over four beats was 4.3 s a beat). The magpie stays: the card's purpose is the three new threats together. Baseline was 5 jumps, chain 2, 15.77 s; now 7, chain 3, 17.22 s (15.73 s with the assist). A hero who ran blind passed 0 of 100 tries |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 7970, `leaves` 10), `RoomStart` (id 7971) (8, 176), `RoomExit` (id 7972) x 848-864, y 256-304.
- Floors (ids 7947 to 7960, 8298, 8299): the entrance bank x 0-48, top y 224; the floor, top y 304, with the first trunk's hill, 16 px steps from x 256 to its top y 224 at x 320-480 and a cliff, and a bump of 16 px steps, top y 272 at x 784-832; the hollows (ids 7949, 7955) x 112-144 and x 544-576, floor y 352; walls (ids 7961, 7962).
- `RollingTrunk` (id 7963) x 432, `trigger` 296; `Magpie` (id 7964) x 479, y 120, `trunk=right` on the snag (id 7965) x 527; `Hedgehog` (id 7966) x 548, in the second hollow; `RollingTrunk` (id 7967) x 784, `trigger` 648.
- A tree: the trunk (id 7968) x 224 under a broad mirrored crown (id 7969).
