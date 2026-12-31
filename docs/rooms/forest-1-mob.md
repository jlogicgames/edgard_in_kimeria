# forest-1-mob

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 1 of 12 (1216 px, x 0-1216; 32 px more floor before pit one since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105), D303; first in the level's list, `assets/tiles/forest-1.level`, which sets the play order) |
| Role | variation |
| Shape | pits, two thorn roots, two pits (48 and 64 px) and a 32 px ledge between the log and the stump |
| Purpose | The first enemy: it walks its ground, notices you in half a second and charges, hopping over a fallen log after you (D336); read its raised arm and sword it, or stomp it as you jump the log (or run on past it); two thorn roots in one leap, two pits (the second with a loose branch over its landing), a 32 px ledge and an exploding stump on the way to the refill, which is the new game's second charge ([D339](../DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27)) or gives a spent one back. |
| Introduces | redmob, fireball-refill |
| Develops | - |
| Combines | - |
| Repeats | falling-branch, touch-explosive, proximity-thorn, honey-fungus |
| Mastered route | 8.45 s, zero charges (8.20 s before the thorn roots, #1105): the hero runs in, jumps the log and comes down on the walking mob (a stomp; its rhythm is the property `rhythm` 9, D173), leaps the two thorn roots, jumps pit one, then pit two (the branch's zone opens as he lands, its warning gives him time to run on), jumps the 32 px ledge, jumps the stump and takes the refill (`RoomReplayTest`, `Forest1MobTest`; 9.25 s at the slowest start, with and without the longer-warnings assist, `Forest1MobTest`); he never has to swing (never hit, `Forest1MobTest`); stepping onto the log and swording the mob works too |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 8.00 s at worst (standing beside the stump when it blows, `Forest1MobTest`); a hero who walks on at the thorn roots dies there at every start, with and without the longer-warnings assist (0 of 300, `theRootsLeftOutAreNotWalkedThrough`), 3.05 s in at once, 3.55 s at the latest start (`aDeathAtTheRootsIsPinned`); 2.08 s for a hero who stops on the near end of the log inside the whip's reach (further on he comes down on the mob) |
| Beats | redmob@256, proximity-thorn@448, falling-branch@848, touch-explosive@1040 |
| Beat time | 8.45 (`RoomReplayTest`) |
| First meeting | redmob: beat 1, pocket at x 160, on the floor short of its range (hero centre x 192-304) and of the log (x 208-240): it walks its ground in view, and from x 196 it is seen to notice him and run, and he is back in the pocket before its whip reaches him, the branch's column 456 px away (`FirstMeetingPocketTest.forest1MobTheRedMob`, acting `WALK`) |
| Jumps | 6 (`Forest1MobTest`) |
| D26 | no lever, support or one-shot state; the log is plain geometry; the mob hops over it but goes no further than its range, so the hero can always step back out of that (x 192), and he is the faster; the sword or a stomp needs no charge, pit one (48 px) is jumped from a take-off strip of at least 60 px (`Forest1MobTest`), pit two (64 px) from the 176 px of floor after it, the ledge (32 px) from the 64 px of floor after pit two, and the stump is jumped (outrun only with the assist, D172) |
| Hints | key prompt "K: Sword" over the whole room (`coach` key-sword, D282); no zone message (forest-1 has none, D33) |
| Status | #973 (D271, the author's decision 2026-12-12: rooms may grow 2 to 4 s when the added stretch holds work): the room grew from 800 to 1184 px and from 5.23 to 8.20 s (a second pit, a ledge, the branch moved over the second pit's landing, the stump and the refill 320 px farther on). Before that: new, [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375) (cards approved by the author 2026-11-17); `Forest1MobTest` checks the mob and the refill are met one at a time. Role `variation`, not `lesson`: lesson rooms follow the tutorial rules D33-D40 and D48 (hint zones, one lesson element plus at most one trap), and this room has two elements, neither a trap, and no hints (forest-1 has none, D33); it is held to the two-introduction cap instead, which it meets. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a pit past the branch and the stump 32 px farther right, since a hero who ran blind passed 57 of 100 tries (`BlindRunnerTest`; 18 now). A hero who jumps the stump as late as he can flies over the refill; a jump from farther off, or a step back, takes it [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303, 2026-12-18): two thorn roots (ids 6235, 6236) at x 448 and 464, `zoneLeft` 88, `zoneRight` 64, leapt in one jump. The brief placed two tufts at x 412 and 428; a tuft is first met in `forest-1-spider`, later in the level (`TrapTeachingRoomTest`), so they are roots, the same element and the same leap, known since `forest-0-ladder`. At x 412 the stomp off the mob threw a hero over most of their zone, and 214 of 300 who never jumped them got through with the longer-warnings assist; 32 px more floor before pit one (16 px was not enough) and the roots 36 px further right make every such hero die there. The blind runner passes 0 of 100. Measured with scripted heroes, not played by a person; left as built, for the author to judge after play. |
| Decisions | D85, D72, D105, D303, D336 |

Sketch (Y grows downward, floor top y 304; walls at room x 0-16 and 1168-1184; drawn before #1105: the thorn roots stand at x 448-480, and everything from x 448 on, in the sketch and the list below, lies 32 px further right):

```
room x  0  32       192  208-240  256   352     512-560   736-800  864-912   1008   1072   1120  1184
        |wall|start   [ hero-centre range ]        pit 1   pit 2     ledge      s      R     exit  |wall|
        |    | @       .   [log]   M   .           ~~~     ~~~~     [32 px]     !      o     [ ]   |    |
        =====+=============================== ====== ======= ============ ================================  floor y 304
                                                          b: branch over the landing 800-864
```

Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): a fallen log, a loose branch and an exploding stump were added, and the mob's range grew one tile to the left. Under [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) the first pit came, and under #973 (D271) the second pit, the ledge, the longer floor and the move to x 0. Since [#1253](https://github.com/jlogicgames/edgard_in_kimeria/issues/1253) (2026-12-30, [D336](../DECISIONS.md#d336-a-chasing-mob-hops-over-a-block-1253-2026-12-30-amends-d105-d173)) the log no longer holds the mob; map, route and times are unchanged, and 0 of 100 blind runs pass.

- Room x below. RoomStart (32, 256). RedMob, the old id 11 moved here, at room x 256, y 272, `offNeg` 4, `offPos` 3 tiles (wakes for a
  hero centre in room x 192-304, span x 192-352; the calm walk stays in that span, property `rhythm` 9, D173).
- Solid log (plain `Collisions`, id 176) room x 208-240, y 288-304, two tiles wide: the sword reaches 22 px past the body (17 px before D166), so
  across a 16 px stump it would kill the mob from cover and its whip would never be read.
  Until D336 the log held the mob; now a chase hops over it (having lost him, the mob comes back to its own floor), and a hero who stands short of it inside the range is whipped after about 3 s
  (`Forest1MobTest`). The pocket at room x 160 lies short of the range. The tree (trunk 176, crown 80) stands over the start.
- Pit one (#946) room x 512-560 (a tile row of 48 px), floor after it to x 736: 176 px, the landing of pit one and the take-off of pit two.
- Pit two (#973) room x 736-800 (64 px), then 64 px of floor (the landing, x 800-864) and the ledge: a solid block 32 px high, room x 864-912 (id 2971, plain `Collisions`, name Ledge), jumped, not climbed (a 32 px step is no walk, D271).
- `FallingBranch` (id 177) room x 816, y 192 (zone x 808-856, y 192-304) over pit two's landing, its trunk the snag (id 2, room x 800, D122): the zone opens as the hero lands from pit two, the branch's warning gives him time to run on and jump the ledge, and the branch falls on the landing behind him (`Forest1MobTest`).
- `ExplosiveStump` (id 178) room x 1008, y 288, jumped (outrun only with the assist, D172); 96 px past the ledge (open floor 64 px either side, D47), clear of the refill (x 1072) and the exit (x 1120).
- FireballRefill, the old id 25 moved here (identity kept), at room x 1072, y 272 (one tile over the floor), picked up by walking.
  With the camera clamped to the room, it is off screen while the hero stands in the mob's range, so the refill is seen only after the mob.
- Trees (D162, about one per screen): the old tree at room x 176 (trunk, crown-droop crown) over the start, and since #973 a second one, trunk id 2972 at room x 360 with a `crown-broad-fine` (id 2973, room x 256-480, y 0-128) over the mob's floor, 12 px or more clear of every object (`DecorTest`); the snag (id 2) is the branch's trunk. No tree stands in the right half (from room x 544): every crown shape measures a body of 0.219 to 0.284 against the moon there; the author accepted the gap on 2026-12-12 and it is revisited after the playtest (`ART_DIRECTION.md`, "Trees and crowns"). It stands no further right than room x 440: a trunk right of that crosses the moon disc at some camera and fails the contrast gate (D76). The crown gives the room's middle cameras the leaf glints the wind check needs (`WindRoomsTest`: 11 glints near per gust).
- RoomExit (1120, 256, 32 x 48).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 6237 x 384, floor line y 304.
