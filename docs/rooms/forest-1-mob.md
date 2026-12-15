# forest-1-mob

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 1 of 12 (1184 px, x 0-1184: the last room of the map since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), D271 (it lay at x 3520-4320, 800 px), first in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | pits, two pits (48 and 64 px) and a 32 px ledge between the log and the stump |
| Purpose | The first enemy: it walks its ground, notices you in half a second and charges, but a fallen log holds it; step up on the log and read its raised arm, then sword or stomp it (or run on past it); two pits (the second with a loose branch over its landing), a 32 px ledge and an exploding stump on the way to the refill, which gives a spent charge back. |
| Introduces | redmob, fireball-refill |
| Develops | - |
| Combines | - |
| Repeats | falling-branch, touch-explosive |
| Mastered route | 8.20 s, zero charges: the hero runs in, jumps the log and comes down on the walking mob (a stomp; its rhythm is the property `rhythm` 9, D173), jumps pit one, then pit two (the branch's zone opens as he lands, its warning gives him time to run on), jumps the 32 px ledge, jumps the stump and takes the refill (`RoomReplayTest`, `Forest1MobTest`; 8.98 s at the slowest start, `Forest1PitRoomsTest`); he never has to swing (never hit, `Forest1MobTest`); stepping onto the log and swording the mob works too |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 7.75 s at worst (standing beside the stump when it blows, `Forest1MobTest`); 2.08 s for a hero who stops on the near end of the log inside the whip's reach (further on he comes down on the mob) |
| Beats | redmob@256, falling-branch@816, touch-explosive@1008 |
| Beat time | 8.20 (`RoomReplayTest`) |
| First meeting | redmob: beat 1, pocket at x 196, on the floor behind the log inside its range (x 192-352), where it notices him, runs at him and is stopped by the log (x 208-240), its whip short of him, the branch's column 456 px away (`FirstMeetingPocketTest.forest1MobTheRedMob`, acting `RUN`) |
| Jumps | 5 (`Forest1MobTest`) |
| D26 | no lever, support or one-shot state; the log is plain geometry the mob cannot climb, so the hero can always step back behind it; the sword or a stomp needs no charge, pit one (48 px) is jumped from a take-off strip of at least 60 px (`Forest1PitRoomsTest`), pit two (64 px) from the 176 px of floor after it, the ledge (32 px) from the 64 px of floor after pit two, and the stump is jumped (outrun only with the assist, D172) |
| Hints | key prompt "K: Sword" over the whole room (`coach` key-sword, D282); no zone message (forest-1 has none, D33) |
| Status | #973 (D271, the author's decision 2026-12-12: rooms may grow 2 to 4 s when the added stretch holds work): the room grew from 800 to 1184 px and from 5.23 to 8.20 s (a second pit, a ledge, the branch moved over the second pit's landing, the stump and the refill 320 px farther on) and moved to the end of the map, so that no other room's x, tile layer or test moved; its old stretch (x 3520-4320) is empty soil no room owns. Before that: new, [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375) (cards approved by the author 2026-11-17); `Forest1MobTest` checks the mob and the refill are met one at a time. Role `variation`, not `lesson`: lesson rooms follow the tutorial rules D33-D40 and D48 (hint zones, one lesson element plus at most one trap), and this room has two elements, neither a trap, and no hints (forest-1 has none, D33); it is held to the two-introduction cap instead, which it meets. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a pit past the branch and the stump 32 px farther right, since a hero who ran blind passed 57 of 100 tries (`BlindRunnerTest`; 18 now). A hero who jumps the stump as late as he can flies over the refill; a jump from farther off, or a step back, takes it |
| Decisions | D85, D72, D105 |

Sketch (Y grows downward, floor top y 304; walls at room x 0-16 and 1168-1184):

```
room x  0  32       192  208-240  256   352     512-560   736-800  864-912   1008   1072   1120  1184
        |wall|start   [ hero-centre range ]        pit 1   pit 2     ledge      s      R     exit  |wall|
        |    | @       .   [log]   M   .           ~~~     ~~~~     [32 px]     !      o     [ ]   |    |
        =====+=============================== ====== ======= ============ ================================  floor y 304
                                                          b: branch over the landing 800-864
```

Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): a fallen log, a loose branch and an exploding stump were added, and the mob's range grew one tile to the left. Under [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) the first pit came, and under #973 (D271) the second pit, the ledge, the longer floor and the move to x 0.

- Room x below. RoomStart (32, 256). RedMob, the old id 11 moved here, at room x 256, y 272, `offNeg` 4, `offPos` 3 tiles (wakes for a
  hero centre in room x 192-304, span x 192-352; the calm walk stays in that span, property `rhythm` 9, D173).
- Solid log (plain `Collisions`, id 176) room x 208-240, y 288-304, two tiles wide: the sword reaches 22 px past the body (17 px before D166), so
  across a 16 px stump it would kill the mob from cover and its whip would never be read; across 32 px the hero must step onto
  the log, inside the whip's reach. The mob blocked at the log's right face cannot reach the pocket at room x 196. The tree (trunk 176, crown 80) stands over the start.
- Pit one (#946) room x 512-560 (a tile row of 48 px), floor after it to x 736: 176 px, the landing of pit one and the take-off of pit two.
- Pit two (#973) room x 736-800 (64 px), then 64 px of floor (the landing, x 800-864) and the ledge: a solid block 32 px high, room x 864-912 (id 2971, plain `Collisions`, name Ledge), jumped, not climbed (a 32 px step is no walk, D271).
- `FallingBranch` (id 177) room x 816, y 192 (zone x 808-856, y 192-304) over pit two's landing, its trunk the snag (id 2, room x 800, D122): the zone opens as the hero lands from pit two, the branch's warning gives him time to run on and jump the ledge, and the branch falls on the landing behind him (`Forest1MobTest`).
- `ExplosiveStump` (id 178) room x 1008, y 288, jumped (outrun only with the assist, D172); 96 px past the ledge (open floor 64 px either side, D47), clear of the refill (x 1072) and the exit (x 1120).
- FireballRefill, the old id 25 moved here (identity kept), at room x 1072, y 272 (one tile over the floor), picked up by walking.
  With the camera clamped to the room, it is off screen while the hero stands in the mob's range, so the refill is seen only after the mob.
- Trees (D162, about one per screen): the old tree at room x 176 (trunk, crown-droop crown) over the start, and since #973 a second one, trunk id 2972 at room x 360 with a `crown-broad-fine` (id 2973, room x 256-480, y 0-128) over the mob's floor, 12 px or more clear of every object (`DecorTest`); the snag (id 2) is the branch's trunk. No tree stands in the right half (from room x 544): every crown shape measures a body of 0.219 to 0.284 against the moon there; the author accepted the gap on 2026-12-12 and it is revisited after the playtest (`ART_DIRECTION.md`, "Trees and crowns"). It stands no further right than room x 440: a trunk right of that crosses the moon disc at some camera and fails the contrast gate (D76). The crown gives the room's middle cameras the leaf glints the wind check needs (`WindRoomsTest`: 11 glints near per gust).
- RoomExit (1120, 256, 32 x 48).
