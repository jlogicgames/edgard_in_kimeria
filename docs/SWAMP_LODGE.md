# The beaver's lodge: cards before the build

**Status: the cards are approved by the author, 2027-01-01; nothing is built.** Tracked in [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267). Approved with them: the water rises in steps with a stop at each mark, the mosquitoes rise with it, and the first
lodge stands beside `swamp-fern`. Every number is a starting value for the trial lodge, which finds the speed of the water in play. The look was approved on two sketches; the motif of the back wall was described in words only.

**Why the cards stand here.** A card in `docs/rooms/` without a map fails `RoomCardsTest`, and a trap card in `TRAPS.md` without a type fails `TrapCatalogTest`. So both wait in this file, as the cave drafts did in
[FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md), and move with the change that builds the map.

## In short

A beaver's lodge has a wet way in at the bottom and a dry nest at the top. The hero enters at the bottom, in the lowest of three chambers, each 64 px higher than the last. Black water stands under him. While he stays on the
first bank it does not stir. Once he leaves it, a plug in the back wall bursts and the water climbs, mark by mark, and takes the chambers one after another. The nest stays dry: there lie the page and the way out.

**New against a Forest cave:** the ground behind him is lost for good, so waiting costs something; and the mosquitoes ride up with the water, so the same gap is easy for a quick hero and hard for a slow one.
Everything else he knows: black water, rotten boughs, mosquitoes, rotten planks.

## Room card (for `docs/rooms/swamp-fern-lodge.md`)

| Field | Value |
| --- | --- |
| Level | swamp-1, side room of `swamp-fern` (960 x 368 px, 1.5 screens; not in the linear list, D205) |
| Role | challenge |
| Shape | cave, three chambers in steps, entered at the bottom |
| Purpose | **The drowning stair:** three chambers go under behind him, one after another, and each gap is easy for a quick hero and hard for a slow one, for the mosquitoes ride up into it on the water. Look first, then do not dawdle |
| Differs from | "One of a kind" below (D352) |
| Introduces | rising-water (a new registry id) |
| Develops | mosquito-swarm: it keeps its height over the water and rises with it. Early he jumps over it; late it hangs across his jump and he must choose the moment while the water climbs |
| Combines | - |
| Repeats | falling-stone (as the rotten bough), crumble-support (as the rotten plank), lore-page |
| Mastered route | about 7 s in a rough model without the boughs, from the entrance to the way out; about 9 s is expected with them. Measured by a route test when built |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole lodge: the last ground goes about 17 s after he leaves the first bank, 22 s with the assist, and the look from the bank comes on top. After 15 deaths in a row the violet portal opens on the first bank (`ReturnPortal`, x 16-24), which is dry at every start |
| How hard | aim: about 50 % of imprecise tries get out (D277), as the first cave of `forest-3`. A later lodge may be harder |
| First meeting | rising-water: pocket at x 100, on the first bank (at most x 120: the first bough, 216-248, is 96 px away): water, marks, plug, the open water before him, that bough and the swarm over the middle gap are in view, and nothing there can reach him |
| Optional | the whole room. One treasure: a page (`LORE_PAGE_9` or `LORE_PAGE_10`, [STORY.md](STORY.md), both approved for `swamp-1` without a room), on the nest beside the way out; no coin |
| D26 | the way out never closes. Whoever is stuck is drowned within seconds and starts again; nothing is secured before the portal |
| Hints | none |
| Landmark | the nest of pale shavings high on the right, seen over drowned chambers |
| Look | a lodge: "Look" below |
| Background | a wall of its own (D312, D352). Tint: warm dark brown. Motif: gnawed log butts, seen end on, pale with tooth marks, stacked in leaning fans that grow from the floor of each chamber. The weave is every lodge's, and so are the tide marks, since the water needs them |
| Side of | swamp-fern |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| Ceiling | y 0-48, full width | woven sticks, solid; the side walls 16 px |
| First chamber | banks 16-144 and 208-304 @ 304, step 272-304 @ 272 | the open water between them is 64 px |
| Middle chamber | banks 304-400 and 544-640 @ 240, step 608-640 @ 208 | the gap is 144 px, more than a jump |
| Upper chamber | bank 640-720 @ 176, step 848-872 @ 144 | the gap is 128 px with a rise of 32, more than a jump |
| Nest | 872-944 @ 112 | 16 px over the last mark, 64 px under the roof |
| Partitions | 304-320, y 48-176; 640-656, y 48-112 | hang from the roof and leave doors 64 px high |
| Rotten planks (`FallingPlatform`, `plank`) | 456-488 @ 240, 768-800 @ 176 | on stakes that stand in the water; each gap needs its plank |
| Rotten boughs (`FallingStone`, `bough`) | 216-248; 560-592 (leading); 672-704; top y 48 | do not stop, do not run on, do not stop |
| Mosquitoes | up and down at x 505 and x 813, line 80 and 70 px, 25 px/s; at the lowest point the swarm's box ends 48 px over the water | both ride the water, see below |
| Plug | about x 168, y 150, in the back wall over the first open water | in the first view; a jet falls from it to the water |
| Page, way out | x 880; x 912-928, on the nest | |

### One of a kind ([D352](DECISIONS.md#d352-every-side-room-is-one-of-a-kind-in-every-world-2027-01-01-details-d72-d209-d306-d312))

What every lodge shares is the material (sticks and clay) and the rising water. **This one's own use of the water:** it drowns a stair behind him and lifts the mosquitoes into his next jump.

| Nearest room | Alike | Different |
| --- | --- | --- |
| `forest-burrow-cave`, the snails' stair (nearest Forest cave) | a climb with bats, swarms and things that fall, a page at the top | there every ledge stays, he may wait for the best moment as long as he likes, and the swarms keep their lines. Here the wait is what costs: the ground goes, and the gap he puts off gets harder |
| `forest-pale-cave`, the three storeys | three levels, a page | there the question is which way; here the way is plain and the question is when |
| `forest-flight`, the bramble chase (a room of the route, no side room) | something deadly comes on behind him and starts when he crosses a line | the brambles come from the side at 104 px/s and never stop: he runs. The water comes from below in steps, a tile a second: he looks, chooses, goes |

**Other lodges, so that the water is not spent at once** (ideas, not designed):

- **The dive:** the way in is at the top and the page at the bottom. Taking the page bursts the plug, and he climbs back the way he came, which he has already seen. The question: how do I get back? Leeches fit here, past room 10.
- **The raft:** one tall chamber with no stair. A loose log floats on the water and lifts him past boughs and swarms: the water he fled from is now what carries him. The question: where do I stand while it rises?

**The leech stays out of this lodge.** Its first meeting is planned for room 10 and it lives on a hummock, whose water does not move (`Hummock` takes one fixed water line). A later lodge, past room 10, may hold it ("The dive" above). To meet it
earlier, a lodge would need a hummock in still water, seen from a bank with no other lethal thing within 96 px (D105), and the water here never stays still.

## Card of the rising water (for `TRAPS.md`, type `RisingWater`)

| Field | Value |
| --- | --- |
| Family | position |
| Visibility (D71) | VISIBLE |
| At rest | black water under the first bank, y 336; a plug of sticks in the back wall, dripping; three pale tide marks of dried mud and duckweed right across the back wall, at y 256, 192 and 128: how high it will come |
| Reads from | the entrance: water, plug and marks are in the first view, and the room is one screen high, so the water never leaves the picture |
| Trigger | the centre of the hero's body passes the end of the first bank (x 144). Until then the water waits for as long as he likes |
| Telegraph (D7) | the plug bursts and a jet falls into the water, with a sound; bubbles run along the surface. Before every later rise the bubbles come again and the next mark grows wet. Plug, marks, jet and bubbles are drawn by `RisingWater` in the active tier (D76), not by the wall's sheet |
| Warning | 0.8 s / 1.6 s with the assist after the plug bursts; a stop of 2 s / 4 s with the assist at each mark, its last 0.8 s with bubbles. New constants of `TrapWarnings` |
| Movement | 16 px/s, one tile a second, always the same; not scaled by the assist (unlike the hummock's sinking): the assist lengthens the warning and the stops. 336 to 256 in 5 s, then two rises of 64 px in 4 s each. At y 128 it stays |
| Lethal part | the rule of black water as it is: it holds nobody. A bank holds while its top is out of the water; once the surface reaches the top, he falls through, out of sight, and dies at the deadline under the screen. The hummock has taught it |
| Counter | go up. The last mark is 16 px under the nest. Sword, fireball and stone do nothing |
| Rotten boughs | fall as ever while there is ground under them; over flooded ground one goes through the surface with a splash and is gone |
| Planks and banks | hold nobody once their tops are under |
| Mosquitoes | the lower end of their line stays 48 px over the water (the box's lower edge), the upper end stops 12 px under the roof. They are never drowned |
| Leeches | none here, see above |
| Reset | a death builds the room anew: water at 336, plug whole. Every entry builds it anew too, as every side room. No healer stands in a side room, so a healer revisit never meets the water and there is nothing to restore (no `Restorable`). A pause stops it |
| Taught in | `swamp-fern-lodge`, from its first bank |
| Load checks | the marks rise, on the 16 px grid; the first bank is dry at the start; the nest, the way out and the page stand 16 px or more over the last mark; no start, no return portal and no hint under the first level |
| Art and sound | water: the sheet of `BlackWater`. New: plug, jet, bubbles, a wet mark. A new sound for the burst and a low gurgle for a rise (`kimeria-sound`); the `Consequence (D93):` line names them when the card moves |
| Tests | written with the build: the speed, stops and trigger, the load checks, the lodge's route at every phase of both swarms |
| Decision | D355 |

**When each place is lost**, counted from the moment he leaves the first bank:

| Place | Lost after | With the assist |
| --- | --- | --- |
| First chamber, its step | 2.8 s, 4.8 s | 3.6 s, 5.6 s |
| Middle chamber, its step | 8.8 s, 10.8 s | 11.6 s, 13.6 s |
| Upper chamber, its step | 14.8 s, 16.8 s | 19.6 s, 21.6 s |

**Why 16 px/s with a stop of 2 s.** A rough model of the jumps, the water, the planks and the two swarms (no boughs; 16 pairs of swarm phases), the share of pairs for which a hero who chooses his moment can still get
through after losing some seconds in the middle chamber:

| Water | lost 0 s | 1 s | 2 s | 3 s | 4 s | 5 s |
| --- | --- | --- | --- | --- | --- | --- |
| 12 px/s | 100 | 100 | 75 | 100 | 94 | 62 |
| **16 px/s** | **100** | **94** | **88** | **62** | **44** | **0** |
| 20 px/s | 69 | 62 | 62 | 25 | 12 | 0 |
| 24 px/s | 88 | 81 | 31 | 12 | 0 | 0 |
| 16 px/s with the assist | 100 | 100 | 75 | 100 | 100 | 88 |

At 20 px/s and more even a faultless hero meets a closed way at some phases. A share can dip and rise again along a row, since the lost seconds also shift the swarms' phase. The model did not cut the swarms' lines under the roof. It is a scratch script and proves no room: the trial lodge and its route test decide the speed ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).

**Swarms on a clock beside a chase.** The bramble chase bans everything on a clock from its room, since he chooses when it starts and some starts would leave no way through (D26). Here swarms on a clock are the idea, so the
route test must show what that ban guards: from the first bank a way through exists at every phase of both swarms, with the assist on and off. In the model it does at 16 px/s; if the real room fails it, the swarms start their lines when the plug bursts.

**Rising without stops was weighed and is not proposed.** One slow climb is simpler to read, but then every lost second follows him to the end, and there is no moment to look at the next chamber.

### What carries it in the code (read 2027-01-01)

| Need | There already | New |
| --- | --- | --- |
| The water's picture over the hero | `BogSurface`, drawn after him from `Level.bogs` | it is `final`, lies still and takes whole tiles: a surface that moves, filled down to the room's edge |
| Ground that stops holding | `CollisionBlock.setActive` (the opening wall uses it) and the fall through `Hummock` | switching off a bank once the surface reaches its top; the side walls and the ceiling stay. `FallingPlatform` has no such state for a plank |
| The death | `RoomGround.touchesDeadline`, asked by `Player` | nothing |
| Waves for floating leaves | `WaterStir` reads the surface's place each step | a floating `Decor` stands still; none in the trial lodge |
| The swarm that rides | `MosquitoSwarm`, its line and its core | the line follows the water. Its load check and `RoomChecks.swarmWays` must judge the line at each mark |
| The rotten bough from a roof | `FallingStone` with the skin `bough` | it must hang on a `trunk` today (`FallingTrapLayout`, D348); here it grows from the woven roof. Its landing is fixed at load, so falling on through the surface is new too. All three hang 112 px or more over their ground, as `BOUGH_CLEARANCE` asks |
| The way in and back, the 15 deaths | `DecoyPortal`, `DecoyStart`, `ReturnPortal`, `SideRoomReturn` | nothing |
| The trigger and the stops | - | one class with a clock, `RisingWater`, its line in `Spawner.TYPES`, its beats in `TrapCues` |

One point for the build: `FirstMeetingPocketTest` wants an element seen acting from its pocket, and this one acts only after he leaves it. D109 solved the same for touch traps (trip it, then stand clear), and its form must be fitted to the water or argued anew.

## Where it stands

**First lodge: beside `swamp-fern`, room 4** (approved by the author, 2027-01-01). By then he has met everything the lodge holds, its widest water (256 px) has room for the heap, and there is a free bank to jump from. The heap of sticks stands in the
water behind the log's way; a shelf of it packed with clay, about 472-536 @ 240, one-way, carries the red portal and holds for good (clay holds, bare wood gives way; no branch, so D122 does not ask for a trunk). He sees it from the fern flower and jumps to it from the bank (64 px up), or from the log as it leaves. The required route does not
change: the log passes 64 px under the shelf. The `DecoyStart` must stay 96 px from every swarm and 24 px from the portal (D205). One swarm flies x 528-682 at y 150-168, over the shelf, so the start stands on the bank,
and that swarm moves if a jump from the shelf meets it. The exact places are settled on the map.

**Second lodge, only after the first has been played:** beside room 11, past the leech's room, harder, with leeches and a task of its own ("The dive", proposed).

Weighed: `swamp-posts` (room 3) has wider water (336 px) but no free bank, and its swarms and boughs fill the air; rooms 5 to 12 have no map.

## Look

Of every lodge:

- **Walls and roof:** sticks laid across one another and packed with clay, gnawed ends pale. Warm brown against the Swamp's green, darker than the hero.
- **What holds:** banks of clay with sticks in them and a smooth, pale wet lip; no moss, no grass. So the rule of the footbridge stands (D350): **clay holds, bare wood gives way.**
- **Back wall:** the same weave, very dark and no louder than decor. The three tide marks lie over it, drawn by `RisingWater`.

Of this lodge alone:

- **Motif and tint:** the fans of gnawed log butts on a warm brown wall.
- **Nest:** a bed of pale shavings, the one light place.

Two throwaway sketches, the room at two levels of the water and the walls beside the Swamp's peat, were made for the author and are kept outside the repository. The motif was added after them and is in neither. None of it goes into the game (D21).

## The decision

[D355](DECISIONS.md#d355-the-swamps-ordinary-side-room-is-a-beavers-lodge-1267-2027-01-01-amends-d209-d122-d296-d348-details-d205-d312-d352): what stays from the caves and what changes.

**Gates and tools that must learn the new kind** (none is changed now):

| Where | What |
| --- | --- |
| `tools/cave_rooms.py`, `tools/test_cave_rooms.py` | a third look beside stone and burrow, chosen by a property of the `SideRoom` as `burrow` is; the tests look for the tilesets `forest-cave` and `forest-den`. The check that no two share a wall must take in the lodges (D352) |
| `tools/sprite_layouts.py`, `tools/test_cave_sheet.py` | the new wall sheet and its alpha values |
| `tools/parallax_game.py`, the Swamp's terrain sheet | a lip of clay in a Swamp cave; today a Swamp map gets moss on every open top. The sheet has no cave ceiling, wall or floor tiles yet: the lodge needs its own, and the tool must lay them |
| `CollisionVisibilityTest`, `testsupport/GroundPicture` | the same: a Swamp map is read with the moss caps before anybody asks whether it is a cave |
| `CaveSideRoomTest`, `TiledMapParallaxTest` | lists and counts of caves and their layers, the Forest's only |
| `RoomLayout`, `ParallaxRenderer` | nothing for `cave`: the rule that a cave without its rock layers fails at load holds as it is |
| `RoomChecks`, `FallingTrapLayout` | the checks of `RisingWater`, a bough without a tree in a lodge, a swarm judged at every mark |
| `tools/check_tiled_links.py` | the mirrors of those, `check_branch_roots`, and `swamp-1` in `SIDE_ROOM_WIDTHS` (960 px; today 640) |
| `tools/check_contrast.py`, `tools/floor_decor.py` | the lodge's wall and lip; what stands over the water at each level |
| `RoomCardsTest`, `TrapCatalogTest`, `TrapTeachingRoomTest`, `FirstMeetingPocketTest` | rows for `rising-water` and the cards moved from here |
| `TrapCuesTest`, `AllocationBudgetTest` | the burst and the rise; a scene with the water climbing |
| `RoomDifficultyTest` | a route for the lodge; it must know every cave |
| `LevelFindsTest` and the page's texts | one page more, in five catalogs (`kimeria-game-text`) |
