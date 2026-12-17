# forest-roots

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 5 of 19 (1160 px, 1.8 screens, x 0-1160) |
| Role | combination |
| Shape | shelves, two one-way shelves above the floor for the Mushroom |
| Purpose | Cross the owl's sight in two spells of dark by a row of three stumps, draw a beetle from the near side of a lance root, jump the pit under the bat when it is low and the thorn root after it. |
| Introduces | ingredient |
| Develops | owl: the sight is crossed by jumps from stump to stump, three in a row between two stops, not by walking |
| Combines | beetle + clocked-column: the way back from a committed beetle ends at a lance root, so the beetle is drawn from the near side of the burl and the burl's column is left clear |
| Mastered route | 12.25 s from the entrance (`ForestRootsTest.rootsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.27 s from any of them, and 14.25 to 19.70 s with the longer-warnings assist, the waits for the lance root and the bat included): a stump, then three stumps in one spell of dark, the lance root in its calm, the beetle drawn and left to burst, the pit when the bat is low, the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 12 s into the route. A hero who does not look at the owl dies at every start (0 of 300), one who goes past the beetle undrawn dies at every start (0 of 300), and one who jumps the pit without a look at the bat dies from about half of the moments tried (1800 of 3600 pass, a rhythm obstacle as the lance root is) (`ForestRootsTest.rootsKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | owl@412, clocked-column@740, beetle@820, bat-enemy@920, proximity-thorn@1040 |
| Beat time | 12.25 (`ForestRootsTest`) |
| Jumps | 6 (`ForestRootsTest`) |
| Jump chain | 3 beside owl (`ForestRootsTest`) |
| First meeting | none required: the Mushroom is a pickup and no threat is new; the owl was met in `forest-hush`, the lance root in `forest-fissure`, the beetle in `forest-quill`, the bat and the thorn root earlier still |
| Optional | the Mushroom (id 95) on the lower shelf, x 728 (y 160), reached from the floor by a rotten log and that shelf (`ForestRootsTest.rootsMushroomIsReachable`, from sixteen starts); not on the required route; what crumbles on the way stands again when the room is entered again. The cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16-80 @232, x 16-112 @160 and x 16-144 @88, ids 11380-11382), nothing is on them; the cave is `forest-roots-cave` |
| D26 | the exit is reachable: each stone and stump is solid, the lance root sinks every period, the beetle bursts once and the bat never stops; the Mushroom is a pickup, never required |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The lance root stands out of the owl's sight at x 740; four stumps; the beetle at x 820; the pit 880-928 holds a vertical bat (x 920) that straddles its far edge; the Mushroom lies on the lower of two one-way shelves, reached by a rotten log (`ForestRootsTest.rootsMushroomIsReachable`, within 30 s from every start). The drawing's right ledge is not built; the cave's portal came with [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), over the entrance. |
| Landmark | the row of three stumps under the owl, and the Mushroom on the high shelf over the beetle |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1160 px instead of 1350; the lance root stands out of the owl's sight (a root and an owl keep different clocks, so a crossing in its calm would stop the hero in the owl's open eyes under the longer-warnings assist); the pit under the owl is three stumps (the D271 chain); the beetle stands between the lance root and the pit, not between two roots; the owl stands at x 400 so that its sight (x 160 to 672) is crossed in two spells; the Mushroom lies on the lower of two one-way shelves (the upper holds nothing: the moon of the sky layer, fixed at the screen's right edge, lowers a pickup's outline there at the contrast gate), reached by a rotten log (the draft's three logs would put a second crumbling step in the way). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 104. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave's portal stands on three stacked ledges over the entrance (it was not built before). The tree moved right for the ledges, from x 104 (the crowned tree above) to x 240: the trunk (id 9402) x 240 under a round crown (id 9403, 160 x 144, x 168), because the broad crown over x 0-224 covered their place; the first foreground fern moved from x -88 to -200 (rule B). |
| Decisions | D72, D105, D220, D228, D229, D250, D271, D272 |

- `Room` (id 9382), `RoomStart` (id 9383) (8, 256), `RoomExit` (id 9384) x 1128-1144, y 256-304.
- Floors: x 0-880 top y 304, the pit x 880-928, x 928-1160 top y 304; stumps (blocks) 32x32 at x 200, 440, 530 and 620; shelves (`Platform`, ids 9393, 9394) x 712-776 top y 176 and x 792-856 top y 112; walls (ids 9385, 9386).
- `Owl` (id 9395) x 400, y 96, on the snag (id 9396) x 368; `Lance Root` (id 9397) x 740, period 4.0; `Beetle` (id 9398) x 820, `offPos` 2; `FallingPlatform` (id 9399) x 668, y 240, a log; `Bat` (id 9400) x 920, y 190 to 290; `ThornRoot` (id 9401) x 1040; the Mushroom (id 95) x 728, y 160.
- A tree: the trunk (id 9402) x 240 under a round crown (id 9403).
