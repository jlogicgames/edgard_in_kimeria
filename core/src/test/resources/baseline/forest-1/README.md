# What was recorded anew for `forest-1`

**`forest-1` was split on 2026-12-16 into 12 room maps and `forest-1-guard-cave`, and its lines were recorded again on purpose.** The digest now holds its backdrop
and one block per room map. The room saves moved by the room's old x and nothing else. The pinned cards did not change. The blind-runner report keeps every room's passes, deaths and stuck counts; five of its death-place counts moved by one run
(`forest-1-escalators` x 640..671: 28, 27 and x 608..639: 19, 20; `forest-1-spider` x 256..287: 23, 22; `forest-1-route` x 576..607: 23, 22 and x 608..639: 6, 7: old, new).
`baseline/blind-runner.txt` is left as it was; `BlindRunnerTest` passes on its limits.
29 of 9,720 traces end on another frame, all of them still deaths (run: old, new): `forest-1-escalators` 13: 372, 373; `forest-1-spider` 6: 329, 330; 8: 242, 243;
12: 178, 179; 14: 547, 548; 15: 261, 262; 21: 220, 221; 23: 253, 254; 27: 315, 316; 38: 189, 190; 42: 259, 260; 47: 249, 250; 49: 366, 368; 51: 562, 551; 52: 187, 188;
58: 345, 346; 59: 333, 334; 65: 518, 519; 71: 262, 263; 73: 291, 292; 74: 276, 277; 75: 324, 325; 79: 266, 267; 86: 454, 455; 89: 317, 318; 90: 557, 558; 92: 219, 220;
97: 321, 322; 98: 307, 308. Three more `forest-1-spider` runs, 101, 110 and 112, are armed runs that time out at frame 1,500 (the hero cannot be hurt) with the hero still falling under the pit, and end 260, 208 and 258 px farther along (x 1055.6, 2080.9, 1668.4 to x 1315.6, 2289.2, 1926.2; y 8074.7, 8107.0, 7894.1 to 8068.3, 8100.5, 7887.7): the hero runs off the pit's edge one frame later.
`side-trips.txt`: the hash of `forest-1-guard` after its cave changed, as it holds the monsters' x, now the room's own.

**Grass on every open top ([#1092](https://github.com/jlogicgames/edgard_in_kimeria/issues/1092), D295, 2026-12-17):** in the digest of 3 rooms the play tiles moved; objects, sizes and every other layer are equal. Traces, room saves and side trips were not recorded again.
