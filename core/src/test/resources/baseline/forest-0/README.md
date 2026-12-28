# What was recorded anew for `forest-0`

**`forest-0` was split on 2026-12-15 and its lines were recorded again on purpose.** The digest now holds its backdrop and one block per room map. The room saves
moved by the room's old x and nothing else. The blind-runner report and the pinned cards did not change. 18 of 9,720 traces end on another frame, all of them still deaths in
`forest-0-stone` (run: old, new): 1: 376, 375; 23: 342, 341; 28: 357, 327; 33: 413, 414; 48: 399, 398; 50: 312, 311; 51: 298, 297; 53: 327, 326; 56: 403, 402; 61: 331, 330;
62: 396, 395; 66: 339, 338; 69: 353, 352; 70: 401, 400; 73: 295, 294; 80: 297, 296; 86: 405, 406; 90: 334, 333.

**More living flowers ([#1183](https://github.com/jlogicgames/edgard_in_kimeria/issues/1183), 2026-12-23):** `Decor` flowers added in forest-0-platform, forest-0-wall. Recorded anew on purpose: in the digest only those maps (`SpawnPoints`); no collision, tile layer or gameplay object changed.

**Harmless honey fungi in the open rooms ([#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), D314, 2026-12-23):** one or two `HoneyFungus` were added to most open rooms and the floor decor laid anew around them. Recorded anew on purpose: the digest, the room saves and the traces; every changed run keeps its end, frame and last position and differs only in the frame hash.

**The platform of `forest-0-stone` hangs over the pit ([#1236](https://github.com/jlogicgames/edgard_in_kimeria/issues/1236), D331, 2026-12-28):** the near floor ends 64 px earlier, and the overhang, stump, stone, bush, room start, hint zones, floor decor and one giant leaf moved with it. Recorded anew on purpose: the digest, the room save and the 120 traces of `forest-0-stone`; no other room changed.

**A lever's light runs to the thing before it starts ([#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228), D332, 2026-12-28):** a lift, ladder or wall sets off 7 to 17 frames after the pull. Recorded anew on purpose: the traces of four of the five
lever rooms (`forest-0-stone` did not change), no other file. Runs that differ, of 120 each (another end; another end or frame): `forest-0-lever` 77 (1; 12), `forest-0-ladder` 36 (0; 0), `forest-0-wall` 85 (1; 5), `forest-0-platform` 81 (10; 65: a blind
runner meets the lift elsewhere on its way). The proof that nothing else changed: with the wait taken out of `LeverMagic`, all 10,320 runs of the game were equal to the old record, frame by frame.

**Three messages of `forest-0-stone` hang higher ([#1239](https://github.com/jlogicgames/edgard_in_kimeria/issues/1239), D333, 2026-12-28):** `textY` 112 on the stump, exit and across hints. Recorded anew on purpose: the digest of that room only; no collision, object position or trace changed.

**The exit of `forest-0-traps` reaches the floor ([#1244](https://github.com/jlogicgames/edgard_in_kimeria/issues/1244), 2026-12-28):** its `RoomExit` is 48 px high, not 32, so its portal stands on the floor and no longer hangs over it. Recorded anew on purpose: the digest of that room only; every trace is as it was.
