# forest-midges-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-midges` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The wolves' den ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995), [D306](../DECISIONS.md)), a hell den entered by falling in: the hero lands on a plateau under an open shaft, and between him and the portal lies a floor that eight wolves patrol, under a course of four one-way perches. He hops from the plateau over each gap onto the next perch, the second of which holds page 8, and over a thorn root to the portal; a miss, a late jump or a swarm in the way drops or stings him among the wolves, and the mosquitoes hang over every perch. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | wolf, den-pit, proximity-thorn, falling-stone, bat-enemy, mosquito-swarm, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **11.4 to 14.3 % of 1000 imprecise tries get out** on each of four seeds (77: 12.4, 4242: 14.3, 9001: 13.3, 31337: 11.4), mean 12.85 % (the aim is 12 %, inside D277's band of 9 to 15 %, met within the test's 3 points; `ForestMidgesDenTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that falls into the wolves' yard or is stung ends there. The learned route is **9.3 s (556 frames)** from the landing, at most 17 s: it walks to each edge and jumps each gap 8 px after the earliest take-off that lands (a jump over a gap of 104 to 128 px lands from 21 px before the edge for the narrowest to 3 px past it for the widest, and from any take-off up to 40 px past the edge, the coyote time), takes the page on the second perch as it walks over it, jumps the thorn root and walks to the portal. The imprecise hero is moved by -12 to +12 frames on each timed action, so the early ones fall short, the late ones are stung or miss the next perch. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the landing plateau, instantly (D3): a death sets the hero back on it by the same silver thread, never a second fall from the top, and never over the pit again; every wolf, swarm, bat and stone is rebuilt. A try is about 10 s. After **10 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 176-224; the caves keep 15; `returnAfterDeaths` on the `SideRoom` marker; [TRAPS.md](../TRAPS.md#wolf-den-pit-denpit)). The pause menu's Restart Level leaves the den. Continue from inside the den puts him on the floor behind the pit, not in the den (the D205 `startAtDecoy` rule: the hero beside the decoy's start, the long room as authored); harmless, nothing is lost but the den's try. |
| Optional | **page 8** (`Collectable`, `page` 8, room x 528, y 216) lies on the second perch (x 472-600, top y 240), on the way: the hero walks over it. Taken, it is kept when carried out and lost with the room on a death (D26, D199); there is no coin. |
| D26 | nothing one-shot closes the way out: the perches and the plateaus stay, the stones fall once and rebuild with the room, the jump over every gap lands from a window of at least 36 px, the exit is on the far plateau at x 1248, and no answer needs ammunition |
| Hints | none |
| Landmark | the dark yard with the wolves under four narrow shelves, and the open shaft of light over the landing |
| Look | a **burrow** ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995), card "Den burrows" in [ART_DIRECTION.md](../ART_DIRECTION.md#den-burrows-995-the-authors-decision-of-2026-12-18)): a cave in rule (D209: solid ceiling 48 px, no sky, moon, forest layer, foreground, tree or wind glint) but of dark packed earth, not stone: the `SideRoom` carries `cave` and `burrow`; roots through the walls and hanging from the roof, framing the open shaft; clay lumps, claw scratches low on the walls, bones and a skull on the floor, heaps of bones in the far corners; the earthen lip (gids 141, 142) on every open top; its own typed pieces in `tools/cave_rooms.py` (`forest-midges-den`). |
| Side of | forest-midges |
| Status | built 2026-12-18 ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995)) from `docs/WOLF_DENS.md`, measured with scripted heroes (a scripted hero enters through the real pit of `forest-midges` and falls onto the plateau), not played by a person; the author accepted it as built, unplayed, 2026-12-18, D306. Numbers against the aim of the doc (the author's decisions of 2026-12-18): 8 wolves (yes), 16 bats and 16 swarms with half threatening (yes), 19 falling stones (the aim said 24: the course leaves room for 19 in groups of three with a place to stand between them, no more without a stone over a swarm's column, which `MosquitoSwarm.problem` refuses), thorn root 1, no beetles and no snail's gob (the yard is the wolves'), the hell share 12.85 % (aim 12, band 9 to 15). The perches are one-way ledges whose top lies 64 px over the wolves' floor, so a hero on one is never bitten; a hero who drops below one is. The wolves patrol overlapping stretches of 160 to 288 px under the course (x 440, 480, 520, 600, 680, 760, 800, 840), none within sight of the landing, the exit or the return portal. For the playtest: the swarms over the perches decide the share (they take the heroes who land or take off a few frames off), and the bats fly the same pockets without ever stinging one of the sweep's imprecise heroes, so they threaten only a hero who leaves the learned way. |
| Decisions | D3, D26, D45, D100, D105, D167, D173, D199, D205, D209, D261, D277, D297, D300, D306 |

**The den**

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `SideRoom` | the whole room, `cave`, `returnAfterDeaths` 10 | |
| `RoomStart` | x 72 (the body's centre 96), the landing plateau, y 192 | the landing; the hero falls in over the shaft x 64-128 from the room's top edge |
| landing plateau | x 0-160, top y 240; shaft x 64-128 open to the top | the roof (`cave-ceiling`, 48 px) covers x 0-64 and 128-1280 |
| floor of the yard | x 160-1120, top y 304 | the wolves' floor, 64 px under the perches |
| perches (one-way) | x 288-352, x 472-600, x 720-816, x 920-1016, top y 240 | gaps 128, 120, 120, 104 and 104 px to the next place |
| exit plateau | x 1120-1280, top y 240 | |
| `Wolf` (8) | x 440, 480, 520, 600, 680, 760, 800, 840, floor y 304, ranges 5, 7 or 9 tiles | drawn tells, routed leaps checked at load; nothing stands in sight of the landing, the exit or the return portal |
| `ThornRoot` | x 1184 on the exit plateau | jumped at x 1144 |
| `Collectable` (page 8) | x 528, y 216 | on the second perch |
| `RoomExit` | x 1248-1264, y 192-240 | the far end |
| `ReturnPortal` | x 16-24, y 192-240 | opens after 10 deaths in a row |
| `FallingStone` (plain, 19) | x 184, 210, 236; 376, 402, 428; 488; 624, 650, 676; 840, 866, 892; 1040, 1066, 1092; 1144, 1170, 1196 | lips on the ceiling's underside (y 48), zone 32 px wide; groups of at most three with a place to stand between; over the gaps they land on the wolves' floor, over the second perch and the exit plateau on those |
| `Bat`, threatening (8) | vertical: x 316, y 143 to 153; x 512, y 148 to 160; x 548, y 153 to 167; x 572, y 144 to 150; x 762, y 149 to 161; x 776, y 154 to 164; x 962, y 145 to 159; x 976, y 150 to 156 | over the places he walks, in the band his head crosses |
| `Bat`, only in the air (8) | across: y 62 to 70, x 170 to 230; y 86, x 400 to 470; y 64, x 660 to 720; y 100, x 860 to 930; vertical: x 318, y 70 to 98; x 560, y 74 to 102; x 800, y 96 to 124; x 1000, y 68 to 96 | never where his head can be, from any floor, ledge or platform, with any jump |
| `MosquitoSwarm`, threatening (8) | vertical: x 322, y 176 to 188; x 516, y 179 to 190; x 538, y 176 to 188; x 556, y 179 to 190; x 764, y 176 to 188; x 774, y 179 to 190; x 964, y 176 to 188; x 974, y 179 to 190 | over each perch, between the landing and the next take-off; the sword does not answer them (D151); each one takes the hero whose jump or landing is off by a few frames |
| `MosquitoSwarm`, only in the air (8) | vertical: x 146, y 64 to 100; x 296, y 70 to 106; x 332, y 62 to 98; x 521, y 66 to 104; x 538, y 72 to 108; x 580, y 62 to 96; x 745, y 68 to 100; x 925, y 64 to 102 | never where his head can be |
