# forest-1: drafts of the jumping rooms (#973)

**Status: proposed for the author's approval (2026-12-11).** No map is changed by this page. After the author approves it, each draft moves into its card in
[ROOM_CARDS.md](ROOM_CARDS.md) (Beats, Jumps, Jump chain, Shape, times, First meeting) and into the map, one room at a time, as
[#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) lists. Rules served: [D271](DECISIONS.md#d271-a-room-asks-for-jumps-971-2026-12-11-details-d105-d167-d220)
(3 required jumps in `forest-1`, no chain needed), [D272](DECISIONS.md#d272-no-two-rooms-in-a-row-share-a-shape-972-2026-12-11-details-d72) (shapes), D105
(density), D167 (passages of 48 px or more), D220 (uneven ground comes with a trap), D228 (a blind runner passes at most 20 of 100), D219/D218 (each room up to
20 s at its slowest start, a stretch carries threats and is no padding).

Every new floor trap below is an element the player has already met (D72: no new element is introduced by this rework); the positions are the plan, the
final x of each object is fixed when the map is built and measured. Times are the zero-charge mastered route (`Beat time`), old to planned.

## Shapes in play order

| # | Room | Shape | Old shape (map today) |
| --- | --- | --- | --- |
| 1 | `forest-1-mob` | pits | pits |
| 2 | `forest-1-deadfall` | shelves | pits (flat with a pit) |
| 3 | `forest-1-escalators` | ledges | pits |
| 4 | `forest-1-traps` | bumps | pits |
| 5 | `forest-1-lever` | rise | rise (stays a lesson, unchanged) |
| 6 | `forest-1-spider` | pits | shelves |
| 7 | `forest-1-bramble` | climb | flat |
| 8 | `forest-1-climb` | shaft | climb |
| 9 | `forest-1-route` | rise | rise |
| 10 | `forest-1-guard` | shelves | flat |
| 11 | `forest-1-hive` | climb | climb |
| 12 | `forest-1-tree` | shaft | climb (the level's reward room, unchanged) |

No two rooms in a row alike; pits, shelves, rise, climb and shaft twice each, ledges and bumps once.

## The rooms

| # | Room | Today | New jumping stretch (what the player jumps, what threatens there) | Required jumps | Floor traps (today to planned) | Mastered time (today to planned) |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `forest-1-mob` | log, 48 px pit, stump, refill; 5.23 s | After the pit a second, wider pit (64 px) whose far lip has a 32 px ledge, then the stump; the loose branch falls over the second pit's landing, so the hero jumps and reads the branch in the air. Jumps: the log, pit one, pit two, the ledge, the stump | 5 | 1 stump to 1 stump (and the log, which is not a trap) | 5.2 to about 8.2 s |
| 2 | `forest-1-deadfall` | vine over the deadfall, 48 px pit, stone, mob; 4.55 s | Before the mob two one-way shelves stacked 64 px apart over a second pit, the stone dropping beside the second shelf; an exploding stump on the floor before the shelves. Jumps: the pit, the stump, shelf one, shelf two | 4 | 1 deadfall to 1 deadfall and 1 stump | 4.6 to about 7.6 s |
| 3 | `forest-1-escalators` | falling supports over a pit, the lever, a step block, the escalator; 4.93 s | Before the lever a staircase of 32 px ledges going up (three steps) with an exploding stump on the middle one; the supports and the lift stay. Jumps: three ledges, the supports' pit, the step block | 5 | 0 to 1 (a stump) | 4.9 to about 8.0 s |
| 4 | `forest-1-traps` | puffball, RedMob, support over a 176 px pit; 4.85 s | A rolling floor of 16 and 32 px bumps (six steps) between the puffball and the mob, with a second puffball in the hollow between two bumps (the cloud is seen before it is reached, D71); the supports stay. Jumps: three bumps, the puffball's hollow, the supports | 5 | 1 puffball to 2 puffballs | 4.9 to about 8.0 s |
| 5 | `forest-1-lever` | the lever lesson, 7.45 s | Unchanged: a lesson (D84), outside the rule | (lesson) | 0 to 0 | 7.45 s |
| 6 | `forest-1-spider` | spider, snail, stone, tuft; 9.13 s | Two pits (48 and 64 px) between the spider's pounce and the snail: the hero crosses the first on the heels of the pounce and meets the snail's gob over the second, jumping both the pit and the gob; the tuft's floor and the 32 px step stay. Jumps: pit one, pit two, the tuft, the step | 4 | 1 tuft to 1 tuft | 9.1 to about 12.1 s |
| 7 | `forest-1-bramble` | thorn root, branch, bramble arm on the ladder; 9.02 s | A 48 px pit and a second thorn root (more than 96 px from the first: two beats' worth of floor) on the way to the ladder; the arm still sweeps the upper deck. Jumps: the pit, root one, root two | 3 | 1 root to 2 roots | 9.0 to about 11.5 s |
| 8 | `forest-1-climb` | stone, step, block, snail, spider, lift; 10.07 s | Before the block a 48 px pit with a 32 px ledge beyond it under the falling stone's column; the block, the platform and the lift stay. Jumps: the pit, the ledge, the platform, the block | 4 | 0 to 0 | 10.1 to about 13.1 s |
| 9 | `forest-1-route` | snail, spider's drop, bat, lift; 10.72 s | Three rising 32 px steps before the snail, a thorn tuft on the second, so the gob is jumped from a step; the ladder, the drop and the lift stay. Jumps: the three steps, the tuft | 4 | 0 to 1 (a tuft) | 10.7 to about 13.7 s |
| 10 | `forest-1-guard` | puffball, RedMob, beetle, upper deck; 5.03 s | Before the beetle a 48 px pit and two one-way shelves 64 px apart, the beetle bursting behind the hero as he lands; the roof route to the cave stays. Jumps: the pit, the puffball's cloud, shelf one, shelf two | 4 | 1 puffball to 1 puffball and 1 stump | 5.0 to about 8.0 s |
| 11 | `forest-1-hive` | two hives, ladder, spider; 7.88 s | A 48 px pit with an exploding stump on its far lip before the first hive, so the hero crosses it while a hive is about to swing; the ladder and the spider stay. Jumps: the pit, the stump, the block | 3 | 0 to 1 (a stump) | 7.9 to about 10.4 s |
| 12 | `forest-1-tree` | the reward room: coin and a climb through branches; 3.97 s | Unchanged: a `reward` room is outside the rule (nothing in it can kill); it climbs four branches already | (reward) | 0 to 0 | 3.97 s |

Total over the twelve rooms: 82.8 s today to about 112 s planned (ten rooms grow by 2.5 to 3.3 s each, the lesson and the reward room stay), the 2 to 4 s per room the author asked for (F3).

## Open for the author

- **The reward room `forest-1-tree`** and the **lesson `forest-1-lever`** stay as they are: the rule leaves out lessons and reward rooms. #973 lists `forest-1-tree`
  among the flat rooms; say so if it should grow a jumping stretch too (it would then stop being a calm room, D84 and #352).
- **The definition of a required jump** (landing 12 px higher, a block on the floor, a pit, a floor trap) and **the list of shapes** are proposed in D271 and D272
  and wait for the author's yes.
- **The caves** are outside D271 as built; whether they ask for jumps is the question left open on #971.
