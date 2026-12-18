# What was recorded anew for `forest-3`

**`forest-3` was split into room maps (#977, PR 7c) and its lines were recorded again on purpose.** The digest holds its backdrop and one block per room map. The room saves
moved by the room's old x and nothing else. The blind-runner report and the pinned cards did not change.

**Traces:** 255 of 9,720 runs end on another frame, in `forest-perch` 56, `forest-tumble-cave` 54, `forest-burr` 53, `forest-teeth` 65, `forest-ruts` 10, `forest-fork-den` 5,
`forest-copse-den` 4, `forest-ridge` 2, `forest-copse` 2 and one each in `forest-fork`, `forest-chimes`, `forest-thicket` and `forest-brow`. Nearly all end 1 to 3 frames later
(a fall closes 16 px under the room now). Larger steps (old, new): `forest-ridge` 75: 647, 642; `forest-ruts` 19: 251, 230; `forest-teeth` 41: 408, 377;
`forest-copse-den` 55: 229, 461 (all deaths before and after); `forest-brow` 101: stuck at 1500, passes at 1376.

**Cause:** a float at x 5,000 to 21,000 has a step of 0.0005 to 0.002 px, so a monster that moves by `speed * dt` every frame rounded each step in both maps, but differently at a large x and at x 0. The monsters turn at the same places (the ranges are equal), but a cycle takes another number of frames: the den beetles 80 to 82 and 240 to 242, the flying beetles 144 to 146 (also 192 to 194 and 240 to 242), the `forest-ridge` wolf 474 to 468, the copse wolf 604 to 602, the quill swarm 98 to 96. The gap between an old and a new monster grows with time: in the dens it reaches 8 px after 15 s (`forest-copse-den` flying beetle 8.0 px, beetle 8.4 px; `forest-fork-den` flying beetles 6 px, `forest-fork` flying beetle 8.0 px), and the `forest-ridge` wolf is 3.7 px away after 1 s, 8 px after 5 s and 40 px after 15 s (idle rooms, old long map against the room map, largest gap of any object). Neither motion is the exact one; the room plays as before, only scripted tries moved.

**Side trips:** `side-trips.txt` hashes the positions of the monsters, which are room positions now, so every hash moved; the monster counts are the same.

**The mob of `forest-thicket` (#977):** RedMob 7941 stood over the pit at x 880 and fell out of the room; it stands at x 848 now. The digest of that map, the side trip of that room and its 120 traces moved (its monsters are in the hash); 119 of the 120 runs end as before, at the same frame and place, and one armed run passes the room at frame 1192 instead of 1369.

**The end of `forest-thicket` (2026-12-17, the author's choice):** a rock hangs over the drop from the cliff, because the leap from it skipped the leg-hold, the mob and the last pit. The room is 1104 px (was 992); the digest of that map, one room-save line, its side-trip hash and its 120 traces were recorded again.

**Grass on every open top ([#1092](https://github.com/jlogicgames/edgard_in_kimeria/issues/1092), D295, 2026-12-17):** in the digest of 13 rooms the play tiles moved; objects, sizes and every other layer are equal. Traces, room saves and side trips were not recorded again.

**One bare stone in every cave (D296, 2026-12-17):** in the digest of the 4 caves the play tiles moved; objects, sizes and every other layer are equal. Traces, room saves and side trips were not recorded again.

**Crowns 12 px from what they cover ([#1091](https://github.com/jlogicgames/edgard_in_kimeria/issues/1091), D162, 2026-12-18):** in the digest of `forest-wolfrun` the `Decor` crown 10445 became `crown-broad-fine`, not mirrored (x 148); no solid, trap or monster moved. Traces, room saves and side trips were not recorded again.

**One coin a cave and the grown fork den ([#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000), D305, 2026-12-18):** `forest-copse-den` lost two coins (ids 37 and 39) and `forest-fork-den` grew from 640 to 1280 px, lost its floor coin (id 63) and holds its ledge coin (id 95) at room x 1048 now. In the digest the two rooms' blocks moved (the fork den's map is 80 columns wide, with the new crowd and stones of its second screen); the other rooms are equal. Of the traces the 120 runs of each of the two dens were recorded again and no other room's; the room saves and the side trips did not change.
