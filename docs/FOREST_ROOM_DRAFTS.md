# Forest room card drafts

The cards of the rooms of [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952), [#953](https://github.com/jlogicgames/edgard_in_kimeria/issues/953) and
[#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954), approved by the author on 2026-12-11, for the build. They are not in [ROOM_CARDS.md](ROOM_CARDS.md), which holds built rooms only:
a room's draft moves there, measured, with its map, and leaves this page; the page goes when the last one is built. Plan: [FOREST_PLAN.md](FOREST_PLAN.md).
Where the two differ the draft wins: about 75 % of the Forest's coins lie in the hell dens (the author, 2026-12-11). Five of the seven do: three in
`forest-copse-den`, two in `forest-fork-den`, and they move to `forest-3` with the dens; the other two lie in `forest-1-tree` and `forest-canopy`. The price is six, so the
elixir needs at least four from the dens. The rooms drafted here hold no coin.

Positions are room-relative px, starting values. Ground is `x0-x1 @ top y` (a gap is a pit, unless listed as a hollow with its floor at y 352). Times are estimates.

## forest-2

### forest-scree

- **Size, time:** 960 px, about 8 s
- **Knot:** A leading stone in a pocket (its shards in view), then a second one on a pit's lip with two rotten logs behind it.
- **Passed by:** Stop for the stone, then run the logs without a stop.
- **Ground:** 0-400 @ 304, 400-448 @ 288, 672-960 @ 304; rotten logs 496-544 @ 288, 592-640 @ 288
- **Objects:** leading stone 288, leading stone 424, thorn root 752, YellowMob 850

### forest-ditch

- **Size, time:** 880 px, 8-9 s
- **Knot:** A leg-hold waited out inside a snail's line; a bat over the last pit.
- **Passed by:** Hop the gob on the spot while the jaws snap, cross them shut; jump the pit with the bat high.
- **Ground:** 0-208 @ 304, 256-400 @ 304, 448-640 @ 304, 688-880 @ 304
- **Objects:** leg-hold 312, snail 500 (its line from 273), bat 664 (y 200-290)

### forest-weir

- **Size, time:** 1040 px, 9-11 s
- **Knot:** A leading stone on the line of a low swarm.
- **Passed by:** Wait for the swarm to turn on the 32 px step, drop in after it, trip the stone, stop, hop the swarm.
- **Ground:** 0-160 @ 304, 160-256 @ 272, 256-560 @ 304, 560-640 @ 288, 640-1040 @ 304
- **Objects:** leading stone 400, swarm 440 (300-440 at y 286), RedMob 800

### forest-sieve

- **Size, time:** 928 px, 8-11 s
- **Knot:** Pit, vertical swarm and a root at a lip jump's landing (64 px past the pit).
- **Passed by:** Take off early, with the swarm high, and land short of the root; step back from the beetle.
- **Ground:** 0-256 @ 304, 304-544 @ 304, 592-928 @ 304
- **Objects:** swarm 280 (y 160-290), thorn root 368, beetle 460, thorn root 656

### forest-burrow

- **Size, time:** 1008 px, about 9 s
- **Knot:** A beetle just past a deadfall's vine: a jump lands on it, a stop brings it.
- **Passed by:** Trip the vine, step back, let log and beetle spend themselves. The ledge is the blue portal's; the cave is issue 960.
- **Ground:** 0-480 @ 304, 480-656 @ 272, 656-1008 @ 304; one-way 720-800 @ 240
- **Objects:** beetle 285, deadfall 360, snail 620 (its line from 490)

### forest-swing

- **Size, time:** 960 px, 9-11 s
- **Knot:** A running platform carries the hero under a thorn vine to an islet under a hive (the hive hangs over the islet, never over the platform: its load check).
- **Passed by:** Walk against the platform; land on the islet's edge in the calm.
- **Ground:** 0-224 @ 304, 512-576 @ 304, 624-960 @ 304; moving platform 240-304 @ 272, to x 496
- **Objects:** thorn vine 400, hive 544, thorn root 760

### forest-verge

- **Size, time:** 1168 px, 10-11 s
- **Knot:** A lance root waited for under a leading stone with a low swarm behind.
- **Passed by:** Draw the stone, hop the swarm, cross in the root's calm; a second stone past the last pit.
- **Ground:** 0-400 @ 304, 464-560 @ 288, 560-752 @ 304, 816-1168 @ 304
- **Objects:** swarm 200 (120-200 at y 286), leading stone 268, lance root 330, YellowMob 650, leading stone 850

## forest-3

### forest-nest

- **Size, time:** 1200 px, 10-12 s
- **Knot:** 1: a cone on a pit's lip. 2: a cone over a snail's line. Pocket: the entrance, out of the magpie's 224 px.
- **Passed by:** Stop when the shadow shows; two seconds to jump the pit; hop the gob standing.
- **Ground:** 0-352 @ 304, 400-640 @ 304, 688-1200 @ 304
- **Objects:** magpie 400 (a cone near 370), thorn root 510, magpie 900 (a cone near 860), snail 980 (its line from 753)

### forest-perch

- **Size, time:** 1100 px, 11-12 s
- **Knot:** 1: cones over rotten logs: stop, but the log does not hold. 2: the same with a bat.
- **Passed by:** Spend the cone at the edge, then run two logs to the islet inside the reload.
- **Ground:** 0-256 @ 304, 448-512 @ 304, 704-1100 @ 304; rotten logs 288-336 @ 304, 368-416 @ 304, 544-592 @ 304, 624-672 @ 304
- **Objects:** magpie 480 (a cone near 390), bat 608 (y 180-290), thorn root 880

### forest-burr

- **Size, time:** 1150 px, 12-15 s
- **Knot:** 1: a hedgehog in a 48 px tunnel, a puffball at its mouth. 2: a leading stone at the far mouth. Pocket: a step 48 px up.
- **Passed by:** Wait off the spores, strike it soft, stop at the far mouth.
- **Ground:** 0-160 @ 304, 160-240 @ 256, 240-1150 @ 304; solid blocks x 480-720 y 176-256
- **Objects:** hedgehog 350, puffball 446, hedgehog 600, leading stone 748, YellowMob 940

### forest-quill

- **Size, time:** 1150 px, 12-15 s
- **Knot:** 1: rolled up below, a swarm above at jump height. 2: the same with a beetle behind.
- **Passed by:** Wait and strike it soft; draw the beetle from the bank first.
- **Ground:** 0-500 @ 304, 500-640 @ 272, 640-1150 @ 304
- **Objects:** hedgehog 330, swarm 390 (270-390 at y 236), beetle 690, hedgehog 860, swarm 920 (800-920 at y 236)

### forest-tumble

- **Size, time:** 1350 px, 14-16 s
- **Knot:** 1: a thorn on the first trunk's bump. 2: a second trunk with a bat over the hollow. Pocket: the hollow.
- **Passed by:** Cross the line, go back, hide; for the second choose the bat's high moment.
- **Ground:** 0-128 @ 288, 128-208 @ 304, 240-528 @ 304, 528-720 @ 288, 720-800 @ 304, 832-1120 @ 304, 1120-1136 @ 288, 1136-1210 @ 272, 1210-1226 @ 288, 1226-1350 @ 304; hollows 208-240, 800-832
- **Objects:** rolling trunk 560 (hollow 224), thorn root 650, bat 816 (y 170-290), rolling trunk 1148 (hollow 816)

### forest-copse

- **Size, time:** 1920 px, 17-19.5 s
- **Knot:** 1: as today. 2: a leading stone at the second lance root. The plain stone at 560 leaves, so the time does not grow; a pit after the spider, a 16 px step under the decoy's ledge.
- **Passed by:** As today, stopping short of the shards.
- **Ground:** 0-1256 @ 304, 1304-1480 @ 304, 1480-1624 @ 288, 1624-1920 @ 304; one-way 384-448 @ 240, 1496-1624 @ 240
- **Objects:** thorn root 174, flying beetle 350, lance root 444, snail 684 (its line from 470), wolf 900, swarm 1064 (y 286-240), spider 1190, thorn root 1390, decoy portal 1576, leading stone 1670, lance root 1724, leg-hold 1768

### forest-ruts

- **Size, time:** 1250 px, 12-15 s
- **Knot:** 1: the near hollow holds a puffball, the clean one is farther. 2: the only hollow has a lance root in it. A thorn root cannot stand in a hollow (64 px of floor each side), so the plan's stake is a puffball.
- **Passed by:** Run past the near hollow; send the second trunk as the root sinks.
- **Ground:** 0-64 @ 288, 64-144 @ 304, 176-272 @ 304, 304-600 @ 304, 600-616 @ 288, 616-690 @ 272, 690-706 @ 288, 706-800 @ 304, 832-1090 @ 304, 1090-1106 @ 288, 1106-1180 @ 272, 1180-1250 @ 304; hollows 144-176, 272-304, 800-832
- **Objects:** puffball 288, rolling trunk 628 (hollow 160), lance root 816, rolling trunk 1118 (hollow 816)

### forest-cones

- **Size, time:** 1200 px, 12-13 s
- **Knot:** 1: a deadfall vine under a magpie. 2: a trench under a spider's lip and a second magpie.
- **Passed by:** Spend the cone, trip the vine; in the trench stand and meet the spider with the sword.
- **Ground:** 0-560 @ 304, 560-800 @ 336, 800-1200 @ 304; solid blocks x 560-720 y 176-208
- **Objects:** magpie 300 (a cone near 250), deadfall 390, spider 640, magpie 880 (a cone near 780, past the lip, so rock does not stop it)

### forest-teeth

- **Size, time:** 1120 px, 11-13 s
- **Knot:** 1: a leg-hold islet swept by a low bat. 2: shut jaws with a leading stone ahead: they reopen after 2 s.
- **Passed by:** Cut the bat; stand on the shut jaws until the stone lands.
- **Ground:** 0-208 @ 304, 256-384 @ 304, 432-528 @ 304, 576-704 @ 304, 752-816 @ 304, 864-1120 @ 304
- **Objects:** leg-hold 304, bat 340 (250-340 at y 262), leg-hold 618, leading stone 690, bat 840 (y 190-290), YellowMob 980

### forest-fork

- **Size, time:** 1792 px, 15-19 s
- **Knot:** 1: as today. 2: a magpie over the lance root. Two pits. The Mushroom stays in the den until step 5 (issue 959).
- **Passed by:** Spend the cone, then cross in the calm inside the reload.
- **Ground:** 0-800 @ 304, 848-1136 @ 304, 1184-1792 @ 304; one-way 1600-1664 @ 240
- **Objects:** bat 180 (220-180 at y 272), thorn root 288, leg-hold 430, thorn root 576, snail 736 (its line from 509), lance root 928, magpie 980 (a cone near 1070), spider 1056, plain stone 1216, RedMob 1312, flying beetle 1430, decoy portal 1632

### forest-chimes

- **Size, time:** 1300 px, 13-16 s
- **Knot:** 1: the hollow lies under a hive. 2: a vertical swarm enters the second hollow.
- **Passed by:** Send each trunk just after the rain, or as the swarm rises.
- **Ground:** 0-96 @ 288, 96-208 @ 304, 240-540 @ 304, 540-556 @ 288, 556-630 @ 272, 630-646 @ 288, 646-704 @ 304, 736-1010 @ 304, 1010-1026 @ 288, 1026-1100 @ 272, 1100-1116 @ 288, 1116-1300 @ 304; hollows 208-240, 704-736
- **Objects:** hive 224, rolling trunk 568 (hollow 224), swarm 720 (y 350-230), rolling trunk 1038 (hollow 720), bat 1190 (1130-1190 at y 262)

### forest-wolfrun

- **Size, time:** 1200 px, 12-15 s
- **Knot:** 1: the wolf makes him run, the magpie punishes it; the log to the perch crumbles. 2: a leading stone on one lip, a cone on the other.
- **Passed by:** Fight the wolf standing; stop twice at the pit.
- **Ground:** 0-820 @ 304, 884-1200 @ 304; one-way 560-640 @ 240; rotten logs 470-518 @ 240
- **Objects:** magpie 360 (a cone near 470), wolf 520, leading stone 800, magpie 900 (a cone near 960), thorn root 1010

### forest-thicket

- **Size, time:** 1250 px, 14-18 s
- **Knot:** 1: a hedgehog just past a bramble's reach in a 48 px tunnel. 2: a lift that ends under a second bramble.
- **Passed by:** Wake the hedgehog from outside, enter in the arm's rest, strike it soft; leave the lift in the arm's rest.
- **Ground:** 0-700 @ 304, 820-1250 @ 304; solid blocks x 300-560 y 176-256; one-way 820-960 @ 176; moving lift 730-790 from 296 to 176
- **Objects:** bramble 320, hedgehog 440, bramble 850, RedMob 1120

### forest-brow

- **Size, time:** 1400 px, 14-17 s
- **Knot:** 1: running back to the hollow draws a cone into it. 2: the only hollow holds a hedgehog.
- **Passed by:** Spend the cone before sending the trunk; stomp the hedgehog soft before sending the second.
- **Ground:** 0-128 @ 288, 128-240 @ 304, 272-560 @ 304, 560-576 @ 288, 576-650 @ 272, 650-666 @ 288, 666-800 @ 304, 832-1090 @ 304, 1090-1106 @ 288, 1106-1180 @ 272, 1180-1400 @ 304; hollows 240-272, 800-832
- **Objects:** magpie 330 (a cone near 200), rolling trunk 588 (hollow 256), hedgehog 816, rolling trunk 1118 (hollow 816)
