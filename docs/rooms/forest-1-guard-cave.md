# forest-1-guard-cave

| Field | Value |
| --- | --- |
| Level | forest-1, side room of `forest-1-guard` (640 px, one screen, x 0-640; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The first cave of the game, a simple one: a ride over a pit on a running platform, where the question is when to jump, among bats and mosquitoes ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). |
| Introduces | mosquito-swarm |
| Develops | - |
| Combines | - |
| Repeats | running-platform, bat-enemy, falling-stone, redmob, fireball-refill |
| Mastered route | the escape, measured, not a time budget (D173): **65.5 % of 6000 imprecise tries get out** (the aim for this cave is about 65 %, a working setting until the author has played it; 65.4 to 65.8 % on three other seeds; `Forest1GuardCaveTest` holds 60 to 70 %). Before [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) it was 77.0 % for an aim of 75 %. The learned route, 6.88 s from the entrance: run up to the swarm over the lip of the pit, stand until it is high and the platform is there or in reach, go under it on to the platform, jump from it when its centre is at room x 284 (over the first bat and through the fireball) and come down on it again, leap from it at 332 over the second bat and the swarm behind the pit on to the far floor, stand at room x 470 until the third bat rises past, go under it, and jump the RedMob and the swarm over it. The imprecise hero is the dens' one: started up to 1 s late, and the start of each of the five actions he times (going for the platform, the jump, the leap, going under the third bat, the jump over the guard) moved by up to 0.2 s; where he stops on the platform and how far he steers in the air he judges exactly. The first jump comes through from 8 frames early to 10 late, going under the third bat from 11 early, the jump over the guard from 11 early to 13 late; the boarding and the leap take the whole 0.2 s either way, so this is milder than the dens' sweeps and the figures are not to be compared as like for like. The round of every flyer on the way is half the platform's, so every ride is alike. With 0.1 s of error 100 % get out, with 0.3 s 27.6 %. Take-off points that work, the platform's centre: 280 to 292 for the jump, 288 to 344 for the leap. A rider who does nothing is caught by the first bat, one who jumps only once by the second; a hero who only walks forward never gets out. **The sword is an accepted answer to the two bats over the pit**: a rider who swings about every half second (30 frames) and then leaps gets out from 29 of 30 starting frames; at other rhythms it depends on when he begins (of 15, 20, 25, 40, 50, 60 frames: 5, 15, 6, 11, 15, 35), and mashing every 0.2 s fails. No blade stops a swarm (D151), so the leap over the one behind the pit stays: who steps off the platform there is caught |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it, the monsters and the platform are rebuilt, the fireball is given back. A try is about 7 s: the platform starts 64 px out, coming in, and a hero who sets out up to 1.37 s after landing in the room still makes that first ride; one who misses it stands at the lip at most 8.38 s until he is on it again. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304, 25 px from the start body; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | the fireball charge (`FireballRefill`, room x 316, y 206, over the pit), which was the roof's of `forest-1-guard`: the learned jump goes through it. Carried out it is the hero's, a death in the cave gives it back, a full stock leaves it (D27, `Forest1GuardCaveTest`) |
| D26 | nothing one-shot closes the way out: the platform runs for ever and the portal back is on the floor against the right wall, in view from the start; no answer needs ammunition |
| Hints | none |
| Landmark | the platform over the black pit, the fireball above it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)), the first with a pit and a running platform: the hanging rock reads the platform's whole travel and keeps clear of a jump from anywhere on it and of every flyer (`tools/cave_rooms.py`). Built frame: [guard cave](../references/soft-caves/built-guard-cave.png) |
| Background | the shared rock of `cave.grid`, kept as the reference the other caves differ from (D312) |
| Side of | forest-1-guard |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft the author approved that day; measured with scripted heroes, not played by a person yet ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). Reviewed and retuned the same day (the author: the platform starts at the near edge). Where the build departs from the draft: the pit ends at x 384, not 480, so a missed ride comes back sooner; the falling stone stands over the far floor (x 496), not over the pit (x 350), because a stone needs a solid floor under it (D45); the bats stand at x 300 and 352 (drafted 300 and 410) and the fireball at 316 (330); the second jump is a leap off the platform to the far floor, and the sword is a second answer. Filled 2026-12-17 (the flyers [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), the second stone [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): 5 bats, 5 swarms and 2 stones, the author's numbers; 3 bats and 3 swarms threaten, the rest fly out of his reach. The swarm is seen here before `forest-hollow` introduces it on the way ([D300](../DECISIONS.md#d300-the-caves-of-the-forest-hold-more-bats-swarms-and-stones-1103-1104-2026-12-17-amends-d72-d205-d260-d277)). Which flyers threaten is measured on the learned way and pinned by object id; the rest never come where any part of him can be: not from any floor, ledge or platform of the cave, running jumps off their ends included, nor thrown by one stomp on a threatening bat (`CaveFlyersTest`; a second stomp in the same flight is not followed). Not played by a person. **Flyers placed again 2026-12-22** ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), D300): the harmless flyers (ids 6237 and 6242) moved so that no part of the hero, thrown by a stomp on a threatening bat, can touch one (`CaveFlyersTest`); counts, which flyers threaten and the learned way did not change. |
| Decisions | D3, D27, D45, D205, D209, D260, D261, D277, D300 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-160 and 384-640, top y 304 | a pit between |
| running platform (`Escalator`) | 32 px, top y 296, its left edge runs x 160 to 352 at 50 px/s | starts at x 224 moving left, to the hero (`startNeg`) |
| `Bat` 1 | x 300, vertical, y 194 to 290, starts at the bottom going up | |
| `FireballRefill` | x 316, y 206 | |
| `Bat` 2 | x 352, vertical, y 194 to 290, starts at y 251 going down | its round, like the first's, is half the platform's |
| `Bat` 3 | x 476, vertical, y 190 to 286, starts at y 222.5 | threatens: he waits for it to rise |
| `Bat` 4, 5 | y 88, x 176 to 340; x 16, vertical, y 94 to 182 | only fill the air |
| `MosquitoSwarm` 1 | x 122, vertical, y 238 to 286, starts at the bottom | threatens: over the lip of the pit |
| `MosquitoSwarm` 2 | x 396, vertical, y 238 to 286, starts at y 254.75 | threatens: behind the pit, for who steps off instead of leaping |
| `MosquitoSwarm` 3 | x 545, vertical, y 262 to 286, starts at y 270.5 | threatens: over the guard |
| `MosquitoSwarm` 4, 5 | y 124, x 44 to 120; x 28, vertical, y 92 to 172 | only fill the air |
| `FallingStone` | x 436, from the ceiling (y 48), zone x 420-468, y 272-304 | falls behind a hero who walks on |
| `FallingStone` | x 496, from the ceiling (y 48), zone x 480-528, y 272-304 | falls behind a hero who walks on |
| `RedMob` | x 545, patrol 2 tiles each way | |
| `RoomExit` (portal) | x 608-624, y 256-304 | |
