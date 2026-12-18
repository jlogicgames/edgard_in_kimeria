# forest-pale-cave

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-pale` (1280 px, x 0-1280; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | The three storeys (#960): a soft cave of hedgehogs, a snail, two bats and a leading stone in three storeys, climbed from left to right in one short way (the author, 2026-12-13: a cave tried again and again is an ordinary room's length). Can you find the way and keep your head? The page lies in a short dead end off the first climb. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | hedgehog, snail, bat-enemy, falling-stone, lore-page, mosquito-swarm |
| Mastered route | the escape, measured, not a time budget (D173): **25.9, 25.1, 25.8 and 27.0 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337 (mean 25.95 %; 26.15 % before #977 PR 7d; aim 26 %, was 25 %, D300; within D277's +-2; `Forest4PaleCaveTest` holds the mean of the four within 3 points)**. The learned route is 16.1 s from the entrance (966 frames; 1080 frames, 18.0 s, with the page): wait the hedgehog soft and pass it, stop before the snail and hop its gob in the 48 px low passage, up the first shaft onto the middle storey (the snail turns and fires at his back as he stands in the shaft), along it past two hedgehogs, up the second shaft onto the top storey, right under two bats (each crossed while it is high) and a leading stone, out; since D300 the flyers and stones that came with the filling stand clear of this way. The imprecise hero starts up to 1 s late and each timed action moves up to 12 frames; what costs the tries is the gob hop in the 48 px passage, the shaft with the second gob behind him and the two bats' windows |
| First learning | not measured (#135) |
| Tuning (#977 PR 7d) | on the cave's own map the same route let 28.1 % of 10,000 imprecise tries per seed out (27.3, 28.2, 28.7, 28.1 %) against 25.4 % (24.6, 25.8, 25.9, 25.6) on the long map of before the split: the long map's rounding had moved the hero by fractions of a pixel and the cave was tuned like that. The author's aim of 25 % (D277) stands, so the first top-storey bat (id 12016) starts 1 px lower, `y` 137 to 138 (its range and speed are unchanged): 25.3 % of 10,000 tries (24.4, 25.5, 25.7, 25.6 %), 25.95 % on the 1000 of the test. 1 px up gave 32 %, 2 px down 22.9 %; the patrol amplitude changed nothing. A small tuning of the room, not a restored state. |
| Retry cost | the whole side room, instantly (D3). A try is up to about 17 s (page excluded); the way out is under 20 s, the length of an ordinary room. After 15 deaths in a row a violet return portal opens at the left. The pause menu's Restart Level always works |
| Optional | lore page 6 (#960) in the dead end under the middle storey's first stretch (a `Collectable`, `page` 6, room x 700, floor, 100 px right of the first shaft): a detour of 114 frames from the route (with the page 1080 frames, the snail's second gob hopped in the dead end). No coin. A death loses it, carried out it is the hero's (D26, D199) |
| D26 | nothing one-shot closes the way: no answer needs ammunition; hedgehogs soften again, the stones are spent after they land |
| Hints | none |
| Landmark | three storeys of low passages, two shafts |
| Look | a cave (ART_DIRECTION.md, "Cave side rooms"): typed rock in `tools/cave_rooms.py`, entry `forest-pale-cave`; slabs 16 px thick make the 48 px passages (low ceiling x 16-544 @240, middle floor x 640-1000 @240, middle ceiling x 640-920 @176, top floor x 1000-1264 @176) and 16 px walls close the shafts (x 544, x 904, x 1000) and the page's dead end (x 736) |
| Side of | forest-pale |
| Status | built 2026-12-13 (#960) from the draft, shortened the same day (the author: the first build's way out was 40.2 s, far too long to replay again and again; now 16.1 s); measured with scripted heroes, not played yet. Changes from the draft: the way climbs only to the right through two shafts, not back and forth over the full width (three storeys of 1170 px each), so the cave is short; the snail stands in the low passage and the hedgehogs in the middle one (a snail that turned is shot at by it from behind, so the hero is in its sight in the shaft); TWO bats on the top storey (fewer elements did not reach the aim) and one leading stone, the hedgehog at the entrance side stands 200 px from the start (D221) and the snail 400 px from it so that its gob does not fall on the entrance. The portal stands on two stacked one-way ledges over the 224 px block of `forest-pale` (room x 760-824 @152 and x 716-844 @80, 72 px apart; 96 px further right since #1114), not over the entrance: the crown at the entrance conflicts. Two hops up from the block take him in; no running jump from the floor or the block does (`Forest4PaleCaveTest`). **Filled 2026-12-18** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): the cave now holds 19 bats, 19 swarms and 5 falling stones (4 new beside the leading one), the author's numbers; 10 bats and 10 swarms threaten, 9 and 9 fly where his head never is. Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where his head can be, from any floor, ledge or platform of the cave, running jumps off their ends included (`CaveFlyersTest`). With the longer warnings 25.8 % of the imprecise tries get out, before the filling and after; without them 25.95 %, unchanged. The aim is 26 % (it was 25 %), set in the plan of 2026-12-17 as a working setting of D300's curve. The ten threatening swarms all hang over the top storey, the only reachable air where their lines cross no stone or wall; the rest of the cave the hero reaches is the 48 px passages. The flyers of the sealed space over the low passage's roof and of the walled-off strips under the storeys are harmless. The two old bats on the top storey are found by place in `Forest4PaleCaveRoute` now, not by their order in the map. Not played by a person since. |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D230, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge; of a monster, the stone and the page the centre) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor, ceiling, walls | floor top y 304; `cave-ceiling` 48 thick; walls 16 | |
| low ceiling (solid) | x 16-544, top y 240, 16 thick | the low passage is 48 px high; a wall x 544-560 from y 48 closes its right end |
| middle floor (solid) | x 640-1000, top y 240, 16 thick | roof of the page's dead end (x 640-736, closed by a wall x 736 from y 256) |
| middle ceiling (solid) | x 640-920, top y 176, 16 thick | the middle passage is 48 px high; a wall x 904-920 from y 48 closes the left of the second shaft |
| top floor (solid) | x 1000-1264, top y 176, 16 thick | a wall x 1000-1016 from y 192 closes the right of the second shaft; the shafts are x 560-640 and x 920-1000 (80 px) |
| `Hedgehog` | floor x 250 (low); middle storey x 740, 850 | |
| `Snail` | floor x 470 | |
| `Bat` (vertical) | x 1050 and 1140, top y 122 (the first bat 1 px lower, #977 PR 7d), offsets 2.6875 and 2.9375 | top storey |
| `FallingStone` (ahead) | x 1235 | zone y 128, 48 high |
| `Collectable` page 6 | x 700 | dead end |
| `RoomExit` | x 1248, top storey | |
| `ReturnPortal` | x 16 | opens after 15 deaths |
| `DecoyPortal` (in `forest-pale`) | room x 724-756, y 32-80 | on the upper ledge; ledges are `Platform`s |
| `Bat`, threatening (8, and the old ones) | vertical: x 572, y 172 to 188; x 716, y 256 to 280; x 928, y 108 to 156; x 948, y 108 to 124; x 1064, y 68 to 100; x 1152, y 72 to 88; x 1216, y 84 to 100; x 1248, y 52 to 68 | clear of every way that got out before; they take the hero who leaves those ways. |
| `Bat`, only in the air (9) | vertical: x 214, y 112 to 118; x 322, y 106 to 112; x 374, y 114 to 118; x 388, y 110 to 118; x 406, y 110 to 114; x 704, y 50 to 54; across: y 50, x 642 to 678; y 52, x 736 to 756; y 52, x 780 to 852 | never where his head can be, from any floor, ledge or platform, with any jump |
| `MosquitoSwarm`, threatening (10) | vertical: x 984, y 100 to 116; x 994, y 64 to 80; x 1016, y 72 to 88; x 1022, 1164, y 112 to 128; x 1096, 1184, y 108 to 124; x 1098, 1168, y 76 to 92; x 1192, y 52 to 68 | clear of every way that got out before; they take the hero who leaves those ways. the sword does not answer them (D151) |
| `MosquitoSwarm`, only in the air (9) | vertical: x 344, y 82 to 86; x 346, 466, y 104 to 114; x 366, y 60 to 68; x 372, y 86 to 90; x 394, y 90 to 94; x 398, y 62 to 72; x 422, y 106 to 114; x 444, y 98 to 102 | never where his head can be, from any floor, ledge or platform, with any jump |
| `FallingStone` (plain, new: 4) | x 578, zone y 272-304; x 932, zone y 208-240; x 1058, 1136, zone y 144-176 | zone 32 px wide around the column; no two lips touch, at most three in a row |
