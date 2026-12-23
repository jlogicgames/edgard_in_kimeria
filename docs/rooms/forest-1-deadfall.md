# forest-1-deadfall

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 2 of 12 (1104 px, x 0-1104) |
| Role | variation |
| Shape | shelves, two one-way shelves 64 px apart over a 256 px pit, after a stump |
| Purpose | A trap whose trigger is in plain sight: jump the trip vine, or trip it, stop and let the log swing by; then jump a pit and an exploding stump, cross a second, wide pit by two stacked shelves, land right by a loose stone and beat the RedMob on the far bank. |
| Introduces | deadfall, lore-page |
| Develops | - |
| Combines | - |
| Repeats | falling-stone, redmob, touch-explosive, honey-fungus |
| Mastered route | 8.15 s jumping the vine (take-offs 2 to 60 px before it, the pit and the stump jumped, the stone walked under, the mob swung at, the two shelves climbed and the far floor leapt to from the upper one; 8.65 s at the slowest start, with and without the assist, `Forest1DeadfallTest`), 9.05 s tripping it and stopping (9.45 s with the longer-warnings assist) (`Forest1DeadfallTest`; 5.55 s, 5.80 s slowest, 6.45 and 6.85 s in the 640 px room, 4.55, 4.80 s slowest, 5.45 and 5.85 s before the climb, [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973); 4.67, 5.97 and 6.38 s before D169, the 0.5 s swing that hurts from 0.2 s, [#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729)) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 7.85 s at worst: a hero stopping under the stone, past the second pit, is hit 7.85 s after the entrance, one who walks on past the mob without a swing 6.95 s, one who stands against the stump when it blows 3.92 s; walking into the swing costs 1.30 s (1.62 s with the assist) (`Forest1DeadfallTest`) |
| Beats | deadfall@224, touch-explosive@512, falling-stone@896, redmob@976 |
| Beat time | 8.15 (`Forest1DeadfallTest`) |
| First meeting | deadfall: beat 1, pocket at x 140, on the vine (x 132-148): the hero trips it and stands, 75 px short of the swing band (x 222-322), and sees the log slip and swing past, never hit (`FirstMeetingPocketTest.forest1DeadfallTheDeadfall`, acting `SWING`); a touch trap whose trigger lies outside its lethal band (D88, D105, ROOMS.md "Density and first meetings") |
| Optional | lore page 1 of 8 ([D199](../DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777)): a rolled page at x 48, y 160 (16 x 16) on step B (a plain one-way `Platform` x 40-72, top y 176), the end of a two-hop chain over the entrance: step A (x 16-48, top y 240, 64 px over the floor) and step B, 64 px higher and one step right; each hop is the 77 px jump of the ladder rooms, with a take-off strip of 54 px (floor to A, x 22-75) and 57 px (A to B, x 22-78) for the body centre. Off the route (it walks the floor and the steps stand left of the trap's run), 140 px from the log's swing band (x 204-340), clear of the vine (x 132-148); a miss or a walk off either end lands on the floor with nothing lethal near. A take-off for the vine never meets a step (the approach keeps 112 px over the floor from x 68, `check_tiled_links.py`). No beat: `Beats` and `Beat time` are unchanged (`Forest1DeadfallTest`) |
| D26 | no support, no one-shot state the route needs (the 48 px pit is jumped either way; the shelves are fixed and can be climbed again from the floor after any fall; the stump is jumped, or set off and left behind, and the room is rebuilt by a retry): a jump leaves the log tied, a trip leaves it hanging from the snag above head height and the vine cut, and the exit is reachable from both (`Forest1DeadfallTest`) |
| Jumps | 5 (`Forest1DeadfallTest`) |
| Hints | none (forest-1 has none, D33) |
| Landmark | the log hauled up and lashed to the bough by the tree trunk |
| Status | new, [#363](https://github.com/jlogicgames/edgard_in_kimeria/issues/363) (card, art and placement approved by the author 2026-11-17). Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): the deadfall moved 64 px left (box x 224-336, trunk x 332), a falling stone (id 179, x 432, zone x 416-464) and a RedMob (id 180, x 512, `offNeg` 3, `offPos` 0) before the exit. The trap is in view from the entrance with the exit (D84) D169 ([#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729)): `RoomExit` 122 x 576 to 584, so the shorter swing keeps 1.5 s per beat. Not yet seen by the author. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a pit x 368-416 (room x 368-416; the approved card gave 356-412, set to the tile grid and 16 px of floor past the trunk) puts the hero down at the stone's zone; a hero who ran blind passed 33 of 100 tries (`BlindRunnerTest`; 10 now). [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (drafts approved by the author 2026-12-11, D271, D272): the room is widened from 640 to 1104 px (the author asked for the stump, which needs 144 px of open floor, and for the second pit, 2026-12-12): the stump (id 2960) stands at x 512, 96 px past the first pit (the jump over the pit lands 49 px short of its trigger), jumped (a take-off window of at least 69 px, never touching it); then a second pit, 256 px (x 624-880), crossed by two one-way shelves (ids 2962 and 2963, x 664 and 736, tops y 240 and 176, 64 px apart and 64 px over the floor, D167): the first from the floor, the second from the first, and from the second a 112 px leap to the far floor; no jump from the first shelf crosses the pit (it is 184 px from its edge, a jump from 64 px up reaches about 135), so both shelves are required (`Forest1DeadfallTest`). The stone (x 896, zone x 880-928) stands at the far lip, not beside the second shelf as the draft had it (the hero lands in its zone as he leaves the shelf), the RedMob (x 976) and the exit (x 1048) stand on the far bank. The mastered route makes five counted required jumps (the pit, the stump, the two shelves and the leap; the vine is no required jump) and the beat time rises 4.55 to 8.15 s (the draft guessed 7.6 s; slowest start 4.80 to 8.65 s). The first version of this rework (a 640 px room with a solid exit shelf, 5.55 s, three jumps) is replaced: no exit shelf and no exit on a ledge any more. The trap is no longer in view with the exit from the entrance (D84 asked for it of the narrow room): the vine and the tied log are, and the exit is walked to. Foreground: the end sprig moved to room x 1000, the stone-side low giant left and the tuft moved 229 to 300 (`tools/parallax_game.py`). Not yet seen by the author. |
| Decisions | D88, D72, D105 |

Sketch (Y grows downward, floor top y 304; room x 0-1104, walls x 0-16 and 1088-1104; P is the rope knot, x 272, y 230; since #500 the
trap is 64 px left of where D88 first placed it, to make room for the stone and the mob; since D166 the bough is 6 px
higher and the vine 20 px farther from the knots, #705; positions below are room x):

```
x    0   32   132-148   222-322    368-416   512   624 ------- 880 896   976  1048 1104
     |wall|start  vine   [swing band]  pit    stump  [  pit 256  ]  o     M    exit |wall|
     |    |  @     =      bough==P==log |  |    ^       A_   B_      (lip)          [ ]  |    |
=====+======================+===+=====+======+========+ . . . . . .+==================  floor y 304
```

- RoomStart (32, 256). Deadfall (the bough, 112 x 24) at (224, 221), `swing` left: the log is tied on the right
  and swings left, at a hero coming from the entrance. A `Decor:trunk` at x 332 holds the bough's thick end.
- Pit one room x 368-416 (ids 117 and 2645 end and start the floor). `ExplosiveStump` (id 2960) x 512, y 288, 16 x 16: open floor 64 px either side and 96 px free air above (D47), its blast clear of every standing place.
- Pit two room x 624-880 (floor ids 2645 and 2961); shelf one (id 2962) x 664, y 240, 32 x 16 and shelf two (id 2963) x 736, y 176, 32 x 16, both one-way `Platform`s (take-off for shelf one from body centre x 528, just past the stump, to 610, with and without the assist, `Forest1DeadfallTest`).
- `FallingStone` (id 179) x 896, zone x 880-928, y 272-304; `RedMob` (id 180) x 976, `offNeg` 3, `offPos` 0; RoomExit (1048, 256, 32 x 48).

Harmless `HoneyFungus` ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), not in the sketch): id 6235 x 480, floor line y 304; id 6236 x 944, floor line y 304.
