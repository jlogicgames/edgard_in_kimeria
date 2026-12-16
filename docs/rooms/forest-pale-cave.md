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
| Repeats | hedgehog, snail, bat-enemy, falling-stone, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **26.1, 26.1, 26.0 and 26.4 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337 (mean 26.15 %; aim 25 %, within D277's +-2; `Forest4PaleCaveTest` holds the mean of the four within 3 points)**. The learned route is 16.1 s from the entrance (966 frames; 1080 frames, 18.0 s, with the page): wait the hedgehog soft and pass it, stop before the snail and hop its gob in the 48 px low passage, up the first shaft onto the middle storey (the snail turns and fires at his back as he stands in the shaft), along it past two hedgehogs, up the second shaft onto the top storey, right under two bats (each crossed while it is high) and a leading stone, out. The imprecise hero starts up to 1 s late and each timed action moves up to 12 frames; what costs the tries is the gob hop in the 48 px passage, the shaft with the second gob behind him and the two bats' windows |
| First learning | not measured (#135) |
| Split (#977 PR 7d) | on the cave's own map 28.1 % of 10,000 imprecise tries per seed get out (27.3, 28.2, 28.7 and 28.1 %) against 25.4 % (24.6, 25.8, 25.9, 25.6) on the long map: 107 of 4,000 tries of seed 77 that died at a bat of the top storey (steps at x 1061 and x 1151) now pass, none the other way. The bats move alike on both maps; the scripted hero's own position differs by fractions of a pixel. `Forest4PaleCaveTest` stands red until the author decides. |
| Retry cost | the whole side room, instantly (D3). A try is up to about 17 s (page excluded); the way out is under 20 s, the length of an ordinary room. After 15 deaths in a row a violet return portal opens at the left. The pause menu's Restart Level always works |
| Optional | lore page 6 (#960) in the dead end under the middle storey's first stretch (a `Collectable`, `page` 6, room x 700, floor, 100 px right of the first shaft): a detour of 114 frames from the route (with the page 1080 frames, the snail's second gob hopped in the dead end). No coin. A death loses it, carried out it is the hero's (D26, D199) |
| D26 | nothing one-shot closes the way: no answer needs ammunition; hedgehogs soften again, the stones are spent after they land |
| Hints | none |
| Landmark | three storeys of low passages, two shafts |
| Look | a cave (ART_DIRECTION.md, "Cave side rooms"): typed rock in `tools/cave_rooms.py`, entry `forest-pale-cave`; slabs 16 px thick make the 48 px passages (low ceiling x 16-544 @240, middle floor x 640-1000 @240, middle ceiling x 640-920 @176, top floor x 1000-1264 @176) and 16 px walls close the shafts (x 544, x 904, x 1000) and the page's dead end (x 736) |
| Side of | forest-pale |
| Status | built 2026-12-13 (#960) from the draft, shortened the same day (the author: the first build's way out was 40.2 s, far too long to replay again and again; now 16.1 s); measured with scripted heroes, not played yet. Changes from the draft: the way climbs only to the right through two shafts, not back and forth over the full width (three storeys of 1170 px each), so the cave is short; the snail stands in the low passage and the hedgehogs in the middle one (a snail that turned is shot at by it from behind, so the hero is in its sight in the shaft); TWO bats on the top storey (fewer elements did not reach the aim) and one leading stone, the hedgehog at the entrance side stands 200 px from the start (D221) and the snail 400 px from it so that its gob does not fall on the entrance. The portal stands on two stacked one-way ledges over the 224 px block of `forest-pale` (room x 664-728 @152 and x 620-748 @80, 72 px apart), not over the entrance: the crown at the entrance conflicts. Two hops up from the block take him in; no running jump from the floor or the block does (`Forest4PaleCaveTest`). Map width widened to column 2158 and the Deadline to 35136 px by hand; the integrator redoes both |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D230, D260, D261, D277 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor, ceiling, walls | floor top y 304; `cave-ceiling` 48 thick; walls 16 | |
| low ceiling (solid) | x 16-544, top y 240, 16 thick | the low passage is 48 px high; a wall x 544-560 from y 48 closes its right end |
| middle floor (solid) | x 640-1000, top y 240, 16 thick | roof of the page's dead end (x 640-736, closed by a wall x 736 from y 256) |
| middle ceiling (solid) | x 640-920, top y 176, 16 thick | the middle passage is 48 px high; a wall x 904-920 from y 48 closes the left of the second shaft |
| top floor (solid) | x 1000-1264, top y 176, 16 thick | a wall x 1000-1016 from y 192 closes the right of the second shaft; the shafts are x 560-640 and x 920-1000 (80 px) |
| `Hedgehog` | floor x 250 (low); middle storey x 740, 850 | |
| `Snail` | floor x 470 | |
| `Bat` (vertical) | x 1050 and 1140, top y 121, offsets 2.6875 and 2.9375 | top storey |
| `FallingStone` (ahead) | x 1235 | zone y 128, 48 high |
| `Collectable` page 6 | x 700 | dead end |
| `RoomExit` | x 1248, top storey | |
| `ReturnPortal` | x 16 | opens after 15 deaths |
| `DecoyPortal` (in `forest-pale`) | room x 628-660, y 32-80 | on the upper ledge; ledges are `Platform`s |
