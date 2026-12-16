# What was recorded anew for `forest-3`

**`forest-3` was split into room maps (#977, PR 7c) and its lines were recorded again on purpose.** The digest holds its backdrop and one block per room map. The room saves
moved by the room's old x and nothing else. The blind-runner report and the pinned cards did not change.

**Traces:** 255 of 9,720 runs end on another frame, in `forest-perch` 56, `forest-tumble-cave` 54, `forest-burr` 53, `forest-teeth` 65, `forest-ruts` 10, `forest-fork-den` 5,
`forest-copse-den` 4, `forest-ridge` 2, `forest-copse` 2 and one each in `forest-fork`, `forest-chimes`, `forest-thicket` and `forest-brow`. Nearly all end 1 to 3 frames later
(a fall closes 16 px under the room now). Larger steps (old, new): `forest-ridge` 75: 647, 642; `forest-ruts` 19: 251, 230; `forest-teeth` 41: 408, 377;
`forest-copse-den` 55: 229, 461 (all deaths before and after); `forest-brow` 101: stuck at 1500, passes at 1376.

**Cause:** a float at x 5,000 to 21,000 has a step of 0.0005 to 0.002 px, so an object that moves by `speed * dt` every frame gathered a rounding error in the long map. In a room that
starts at x 0 the error is gone. Measured on idle rooms (old long map against the room map, largest gap of any object): the `forest-ridge` wolf 0.7 px after 1 s, 2.0 px after 5 s,
9.7 px after 15 s; the `forest-wolfrun` wolf 0.04 to 0.12 px; the `forest-chimes` bat 0.01 to 0.04 px. The room maps give the exact motion; the room plays as designed.

**Side trips:** `side-trips.txt` hashes the positions of the monsters, which are room positions now, so every hash moved; the monster counts are the same.
