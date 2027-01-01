# swamp-fern-lodge

| Field | Value |
| --- | --- |
| Level | swamp-1, side room of `swamp-fern` (960 x 368 px, 1.5 screens, x 0-960; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) |
| Role | challenge |
| Shape | cave |
| Purpose | **The drowning stair:** three chambers, each 64 px higher than the last, go under behind him one after another, and each gap is easy for a quick hero and hard for a slow one, for the mosquitoes ride up into it on the water. Look first, then do not dawdle |
| Introduces | rising-water |
| Develops | mosquito-swarm: it keeps its height over the water and rises with it. Early he jumps over it, late it hangs across his jump and he must choose the moment while the water climbs |
| Combines | - |
| Repeats | falling-stone, crumble-support, lore-page |
| Mastered route | 10.17 s from the entrance (slowest start 16.17 s; 10.30 and 16.30 s with the longer-warnings assist) (`SwampFernLodgeTest.theRoomIsPassedFromEveryStart`, 600 start moments one frame apart, every one passes). From the first bank a way through exists at each of the 224 pairs of phases of the swarms tried (the two over the first gap keep step), in both settings (`RisingWaterTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole lodge: the last ground goes about 17 s after he leaves the first bank, 22 s with the assist, and the look from the bank comes on top. After 15 deaths in a row the violet portal opens on the first bank (`ReturnPortal`, x 16-24), which is dry at every start |
| First meeting | rising-water: pocket at x 100 (`FirstMeetingPocketTest.swampFernLodgeTheRisingWater`), on the first bank; water, marks, plug and the open water before him are in view and nothing there can reach him. It acts only after he leaves, as a touch trap does (D109): he jumps off, sees the plug burst and the water come up, and the next bank is dry for another 2.8 s |
| Optional | the whole room. One treasure: the page `LORE_PAGE_9` (room x 880, on the nest), which he walks over on his way to the portal; no coin |
| D26 | the way out never closes. Whoever is stuck is drowned within seconds and starts again; nothing is secured before the portal |
| Hints | none |
| Landmark | the nest of pale shavings high on the right, seen over drowned chambers |
| Look | a beaver's lodge ([ART_DIRECTION.md](../ART_DIRECTION.md#beavers-lodges-d355)): a cave of sticks and clay, its roof woven |
| Background | a wall of its own (D312, D352): warm dark brown; gnawed log butts, seen end on, stacked in leaning fans that grow from the floor of each chamber |
| Side of | swamp-fern |
| Status | new, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267) (card approved by the author 2027-01-01; its water played and accepted in a trial room the same day, the hanging boughs and the plug chosen from sketches; built with its own art and sounds and measured with scripted heroes; played by the author the same day, who asked for more mosquitoes and accepted the new difficulty, 57 of 100, on 2027-01-01; its sounds are not judged by them yet) |
| Decisions | D26, D71, D72, D109, D205, D209, D277, D312, D352, D355 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| Ceiling | y 0-48, full width | woven sticks, solid; the side walls 16 px |
| First chamber | banks 16-144 and 208-304 @ 304, step 272-304 @ 272 | the open water between them is 64 px |
| Middle chamber | banks 304-400 and 544-640 @ 240, step 608-640 @ 208 | the gap is 144 px, more than a jump |
| Upper chamber | bank 640-720 @ 176, step 848-880 @ 144 | the gap is 128 px with a rise of 32, more than a jump |
| Nest | 880-944 @ 112 | 16 px over the last mark, 64 px under the roof |
| Partitions | 304-320, y 48-176; 640-656, y 48-112 | hang from the roof and leave doors 64 px high |
| Rotten planks (`FallingPlatform`, `plank`) | 456-488 @ 240, 768-800 @ 176 | on stakes that stand in the water; each gap needs its plank |
| Rotten boughs (`FallingStone`, `roof-bough`) | 216-248; 560-592 (leading); 672-704; top y 48, 32 px high | they grow straight down out of the woven roof. Do not stop, do not run on, do not stop |
| Mosquitoes | three, up and down at 25 px/s: two over the first wide gap, one on either side of its plank, x 417 (line 38 px) and x 505 (80 px), and one over the second, x 813 (70 px). At the lowest point a swarm's box ends 48 px over the water | all ride the water. The one at x 417 came after the author had played the lodge (2027-01-01) |
| `RisingWater` | surface y 336, marks y 256, 192 and 128, bank end x 144, plug at x 168, y 150 | [card](../TRAPS.md#rising-water-of-a-beavers-lodge-risingwater) |
| Page, way out | x 880, y 96; x 912-928, y 64-112 | on the nest |
| `RoomStart`, `ReturnPortal` | x 32; x 16-24 | on the first bank |

**How hard.** The aim of the approved card was about 50 % of imprecise tries (D277, as the first cave of `forest-3`). Measured 2027-01-01: **57** (`RoomDifficultyTest`, 1000 tries, four seeds, 52 to 59); with one swarm over the first gap it was 88 to 89. The author played that lodge and asked for
more mosquitoes, over the first gap only, with the water left alone. So a second swarm flies there before the plank, on a short line, and the two keep step: he studies them from the first bank, where the water waits. Nearly every failed try ends at that gap, 85 % at the new swarm. Timings nearer 50 were tried
and left some phases with no way through, so it stops at 57.

**One of a kind** (D352). What every lodge shares is the material (sticks and clay) and the rising water. This one's own use of the water: it drowns a stair behind him and lifts the mosquitoes into his next jump.

| Nearest room | Alike | Different |
| --- | --- | --- |
| `forest-burrow-cave`, the snails' stair (nearest Forest cave) | a climb with bats, swarms and things that fall, a page at the top | there every ledge stays, he may wait for the best moment as long as he likes, and the swarms keep their lines. Here the wait is what costs: the ground goes, and the gap he puts off gets harder |
| `forest-pale-cave`, the three storeys | three levels, a page | there the question is which way; here the way is plain and the question is when |
| `forest-flight`, the bramble chase (a room of the route, no side room) | something deadly comes on behind him and starts when he crosses a line | the brambles come from the side at 104 px/s and never stop: he runs. The water comes from below in steps, a tile a second: he looks, chooses, goes |

**When each place is lost**, counted from the moment he leaves the first bank:

| Place | Lost after | With the assist |
| --- | --- | --- |
| First chamber, its step | 2.8 s, 4.8 s | 3.6 s, 5.6 s |
| Middle chamber, its step | 8.8 s, 10.8 s | 11.6 s, 13.6 s |
| Upper chamber, its step | 14.8 s, 16.8 s | 19.6 s, 21.6 s |
