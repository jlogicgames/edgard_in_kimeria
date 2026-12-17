# forest-1-guard-cave

| Field | Value |
| --- | --- |
| Level | forest-1, side room of `forest-1-guard` (640 px, one screen, x 0-640; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The first cave of the game, a simple one: a ride over a pit on a running platform, where the question is when to jump ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | running-platform, bat-enemy, falling-stone, redmob, fireball-refill |
| Mastered route | the escape, measured, not a time budget (D173): **77.0 % of 6000 imprecise tries get out** (the aim for this cave is about 75 %; 75.5 to 78.0 % on three other seeds; `Forest1GuardCaveTest`). The learned route, 6.65 s from the entrance: run to the lip of the pit as the platform comes in, step on to it, jump from it when its centre is at room x 284 (over the first bat and through the fireball) and come down on it again, leap from it at 332 over the second bat on to the far floor, and jump the RedMob. The imprecise hero is the dens' one: started up to 1 s late, and the start of each of the four actions he times (going for the platform, the jump, the leap, the jump over the guard) moved by up to 0.2 s; where he stops on the platform and how far he steers in the air he judges exactly. **Only the first jump can fail him**: it comes through from 0.1 s early to 0.2 s late, and the other three take the whole 0.2 s either way, so this is milder than the dens' sweeps and the figures are not to be compared as like for like. The bats' round is half the platform's, so every ride is alike. With 0.1 s of error 100 % get out, with 0.3 s 49.7 %. Take-off points that work, the platform's centre: 280 to 292 for the jump, 288 to 348 for the leap. A rider who does nothing is caught by the first bat, one who jumps only once by the second; a hero who only walks forward never gets out. **The sword is an accepted answer too**: a rider who never jumps and swings about every 0.4 s (25 frames) gets out whenever he begins; at other rhythms it depends on when he begins (of 15, 30, 40, 60 frames: 14, 16, 8, 44 starting frames work), and mashing every 0.2 s fails |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it, the monsters and the platform are rebuilt, the fireball is given back. A try is about 7 s: the platform starts 64 px out, coming in, and a hero who sets out up to 1.6 s after landing in the room still makes that first ride; one who misses it stands at the lip at most 6.55 s until he is on it again. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304, 25 px from the start body; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | the fireball charge (`FireballRefill`, room x 316, y 206, over the pit), which was the roof's of `forest-1-guard`: the learned jump goes through it. Carried out it is the hero's, a death in the cave gives it back, a full stock leaves it (D27, `Forest1GuardCaveTest`) |
| D26 | nothing one-shot closes the way out: the platform runs for ever and the portal back is on the floor against the right wall, in view from the start; no answer needs ammunition |
| Hints | none |
| Landmark | the platform over the black pit, the fireball above it |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)), the first with a pit and a running platform: the hanging rock reads the platform's whole travel and keeps clear of a jump from anywhere on it (`tools/cave_rooms.py`). Built frame: [guard cave](../references/soft-caves/built-guard-cave.png) |
| Side of | forest-1-guard |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft the author approved that day; measured with scripted heroes, not played by a person yet ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). Reviewed and retuned the same day (the author: the platform starts at the near edge). Where the build departs from the draft: the pit ends at x 384, not 480, so a missed ride comes back sooner; the falling stone stands over the far floor (x 496), not over the pit (x 350), because a stone needs a solid floor under it (D45); the bats stand at x 300 and 352 (drafted 300 and 410) and the fireball at 316 (330); the second jump is a leap off the platform to the far floor, and the sword is a second answer |
| Decisions | D3, D27, D45, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-160 and 384-640, top y 304 | a pit between |
| running platform (`Escalator`) | 32 px, top y 296, its left edge runs x 160 to 352 at 50 px/s | starts at x 224 moving left, to the hero (`startNeg`) |
| `Bat` 1 | x 300, vertical, y 194 to 290, starts at the bottom going up | |
| `FireballRefill` | x 316, y 206 | |
| `Bat` 2 | x 352, vertical, y 194 to 290, starts at y 251 going down | its round, like the first's, is half the platform's |
| `FallingStone` | x 496, from the ceiling (y 48), zone x 480-528, y 272-304 | falls behind a hero who walks on |
| `RedMob` | x 545, patrol 2 tiles each way | |
| `RoomExit` (portal) | x 608-624, y 256-304 | |
