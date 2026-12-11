# The last Forest level: drafts

Drafts of the rooms of `forest-4` ([#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)) and of the healer's and the boss's move there
([#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)), **approved by the author, 2026-12-11**, for the build. They are not in [ROOM_CARDS.md](ROOM_CARDS.md), which
holds built rooms only: a room's draft moves there, measured, with its map, and leaves this page; the page goes when the last one is built.
Plan: [FOREST_PLAN.md](FOREST_PLAN.md). Where the two differ the draft wins.

Positions are room-relative px, starting values. Ground is `x0-x1 @ top y` (a gap is a pit; a hollow has its floor at y 352). An owl sees 256 px to each side. Times are
estimates; a room that measures over 20 s at its slowest start is cut. A coin or an ingredient is never on the required route, and what crumbles on the way to it stands again
when the room is entered again.

## Rooms

### forest-hush

- **Size, time:** 1350 px, 14-17 s
- **Knots:** 1: a pit in the owl's sight. 2: a thorn root in its sight. 3: the slab hides the hero from the owl and stands in the snail's line. Pocket: the entrance, out of its 256 px.
- **Passed by:** Run while the eyes are shut, freeze as the lids stir; under the slab hop the gob.
- **Ground:** 0-420 @ 304, 468-920 @ 304, 968-1350 @ 304; solid blocks x 712-800 y 240-256
- **Objects:** owl 560 at y 96, thorn root 640, snail 850 (its line from 623), leading stone 1060, YellowMob 1200

### forest-eaves

- **Size, time:** 1250 px, 14-18 s
- **Knots:** 1: two rotten logs in the owl's sight. 2: an islet to freeze on, shared with a swarm. 3: two more logs with a bat between.
- **Passed by:** Two logs in one spell of dark, freeze on the islet's right edge, two logs as the bat rises.
- **Ground:** 0-340 @ 304, 548-612 @ 304, 804-1250 @ 304; rotten logs 372-420 @ 304, 468-516 @ 304, 644-692 @ 304, 724-772 @ 304
- **Objects:** owl 640 at y 88, swarm 566 (y 200 to 284), bat 708 (y 190 to 290), leading stone 930, RedMob 1080

### forest-noose

- **Size, time:** 1300 px, 14-17 s
- **Knots:** 1: a snare at a pit's landing under a hive. 2: a snare between two leg-holds. 3: a snare with a bat at the hanging height. Pocket: the first loop, on safe floor.
- **Passed by:** Jump long; cross shut jaws and jump the loop; caught, cut at once.
- **Ground:** 0-400 @ 304, 448-620 @ 304, 620-900 @ 288, 900-1300 @ 304
- **Objects:** snare 200, snare 482, hive 482 at y 56, leg-hold 680, snare 752, leg-hold 830, snare 1080, bat 1140 (1020-1140 at y 226)

### forest-pebble

- **Size, time:** 1300 px, 14-17 s
- **Knots:** 1: a plain stone in the owl's sight: no standing, no walking. 2: the same past a pit. 3: a plain stone over the place where one stops for a leading one.
- **Passed by:** Enter a stone's zone as the eyes shut; trip the leading stone and step back.
- **Ground:** 0-330 @ 304, 330-470 @ 288, 518-800 @ 304, 800-960 @ 288, 960-1300 @ 304
- **Objects:** owl 560 at y 96, plain stone 400, plain stone 640, leading stone 900, plain stone 868, beetle 1090

### forest-roots

- **Size, time:** 1350 px, 15-19 s
- **Knots:** 1: a lance root in the owl's sight. 2: a beetle between two roots out of step. 3: a pit with a bat at the edge of the sight.
- **Passed by:** Cross a root in the dark; draw the beetle from outside. The portal of the cave (#960, red like every cave's: D260) stands on the right ledge.
- **Ground:** 0-420 @ 304, 468-900 @ 304, 948-1350 @ 304; one-way 462-510 @ 112, 1150-1230 @ 240; rotten logs 600-648 @ 240, 530-578 @ 176
- **Objects:** owl 680 at y 88, lance root 560, lance root 760, beetle 660, bat 924 (y 180 to 290), thorn root 1060, the Mushroom 486 at y 96

### forest-midges

- **Size, time:** 1300 px, 15-19 s
- **Knots:** 1: a swarm sinks through the hanging place. 2: a snare over a snail's line. 3: a swarm flies at the hanging height.
- **Passed by:** Jump the loops with the swarm high; hanging over the snail, cut after a gob.
- **Ground:** 0-480 @ 304, 480-800 @ 336, 800-1020 @ 304, 1068-1300 @ 304
- **Objects:** snare 340, swarm 340 (y 200 to 290), snail 760 (its line from 533), snare 590 at y 336, snare 920, swarm 980 (850-980 at y 228), YellowMob 1180

### forest-gorge

- **Size, time:** 1400 px, 15-19 s
- **Knots:** 1: a running platform goes under a thorn vine. 2: a cone on the second platform. 3: a rotten log with a bat over it.
- **Passed by:** Stand on the platforms, walk back from the vine; take the log as the bat rises.
- **Ground:** 0-300 @ 304, 500-564 @ 304, 800-848 @ 304, 996-1400 @ 304; one-way 736-792 @ 164; rotten logs 896-944 @ 304, 664-712 @ 224; moving 316-372 @ 288, to x 440; moving 584-640 @ 288, to x 736
- **Objects:** thorn vine 452 at y 40, magpie 700 (a cone near 640), bat 920 (y 190 to 290), the Bat 764 at y 148, thorn root 1120

### forest-warren

- **Size, time:** 1300 px, 15-18 s
- **Knots:** 1: a leg-hold at the tunnel's mouth, a hedgehog inside. 2: a flying beetle dives at the far mouth. 3: a hedgehog, then a leading stone. (forest-quills in the plan; renamed, too close to forest-quill.)
- **Passed by:** Wake the hedgehog, let the jaws snap, strike it soft; draw the dive from inside.
- **Ground:** 0-1300 @ 304; solid blocks x 360-560 y 176-256, x 800-960 y 176-256
- **Objects:** leg-hold 310, hedgehog 470, flying beetle 640 at y 228, hedgehog 880, leading stone 1020, YellowMob 1160

### forest-pack

- **Size, time:** 1350 px, 15-18 s
- **Knots:** 1: a snare in front of a wolf that answers jumps. 2: a perch under a plain stone. 3: a leading stone on one lip, a snare on the other.
- **Passed by:** Draw the wolf to the near side of the loop and kill it there; jump the pit long.
- **Ground:** 0-760 @ 304, 824-1350 @ 304; one-way 560-640 @ 240
- **Objects:** wolf 420, snare 300, plain stone 600, leading stone 735, snare 870, YellowMob 1100

### forest-logs

- **Size, time:** 1400 px, 15-17 s
- **Knots:** 1: a snare between the trunk's line and its hollow. Hanging over the trunk is safe. 2: a thorn root on the bump. 3: a leg-hold between the line and the hollow.
- **Passed by:** Jump the loop both ways, or hang and do not cut; send the second trunk over shut jaws.
- **Ground:** 0-240 @ 304, 272-560 @ 304, 560-576 @ 288, 576-650 @ 272, 650-666 @ 288, 666-784 @ 304, 816-1060 @ 304, 1060-1076 @ 288, 1076-1150 @ 272, 1150-1400 @ 304; hollows 240-272, 784-816
- **Objects:** snare 316, rolling trunk 592 (hollow 256), thorn root 610 at y 272, leg-hold 860, rolling trunk 1136 (hollow 800), leading stone 1260

### forest-hook

- **Size, time:** 1300 px, 15-19 s
- **Knots:** 1: a snare in the owl's sight beside a puffball: the cut is a movement. 2: a bank hides him, the snare behind it lifts him into sight. 3: a leading stone with a low swarm behind.
- **Passed by:** Hang still, cut in the dark; hug the bank short of the loop.
- **Ground:** 0-340 @ 304, 388-620 @ 304, 620-690 @ 256, 690-1300 @ 304
- **Objects:** owl 540 at y 96, snare 410, puffball 448, snare 712, swarm 1010 (880-1010 at y 286), leading stone 950, YellowMob 1150

### forest-combs

- **Size, time:** 1150 px, 16-20 s
- **Knots:** 1: a lift arrives under a hive. 2: the same again, higher. 3: a leg-hold under a spider.
- **Passed by:** Board so as to arrive in the calm; meet the spider short of the jaws.
- **Ground:** 0-260 @ 304, 330-450 @ 208, 520-700 @ 128, 700-1150 @ 304; solid blocks x 820-960 y 176-208; moving 264-324 @ 296, to y 208; moving 455-515 @ 208, to y 128
- **Objects:** thorn root 160, hive 390 at y 56, hive 610 at y 16, spider 890 at y 212, leg-hold 880, RedMob 1060

### forest-scar

- **Size, time:** 1450 px, 15-19 s
- **Knots:** 1: a trunk in the owl's sight; the hollow hides him from both. 2: a thorn root at the edge of the sight. 3: a cone on a pit's lip.
- **Passed by:** Cross the line as the eyes shut and go back into the hollow. A red portal to a hard den with one coin stands on the right ledge, instead of the plan's soft cave.
- **Ground:** 0-480 @ 304, 512-800 @ 304, 800-816 @ 288, 816-890 @ 272, 890-906 @ 288, 906-1090 @ 304, 1138-1450 @ 304; hollows 480-512; one-way 1330-1410 @ 240
- **Objects:** owl 720 at y 88, rolling trunk 832 (hollow 496), thorn root 960, magpie 1060 (a cone near 1010), YellowMob 1240, decoy portal 1370

### forest-spines

- **Size, time:** 1450 px, 16-20 s
- **Knots:** 1: two hedgehogs out of step under a swarm. 2: a hedgehog in a tunnel in a snail's line. 3: a cone past a pit.
- **Passed by:** One hedgehog at a time; enter the tunnel after a gob; stop at the lip.
- **Ground:** 0-820 @ 304, 868-1450 @ 304; solid blocks x 520-720 y 176-256
- **Objects:** hedgehog 290, hedgehog 400, swarm 450 (260-450 at y 236), hedgehog 620, snail 780 (its line from 553), magpie 960 (a cone near 900), YellowMob 1280

### forest-pale

- **Size, time:** 1300 px, 16-20 s
- **Knots:** 1: a bramble at a step. 2: a rotten log whose landing is under a second bramble. 3: a lance root at a pit's lip, a bat over the pit.
- **Passed by:** Read the second arm from the first step and go as it draws in. The soft cave with page 6 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) is entered from this room; its portal's ledge is not drawn below.
- **Ground:** 0-380 @ 304, 380-500 @ 272, 660-760 @ 272, 760-860 @ 224, 860-1040 @ 304, 1088-1300 @ 304; rotten logs 556-604 @ 272
- **Objects:** bramble 296 at y 304, bramble 700 at y 272, lance root 960, bat 1064 (y 190 to 290)

### forest-watch

- **Size, time:** 1500 px, 16-20 s
- **Knots:** 1: a pit and a hive in the first owl's sight. 2: where both see, under a second of dark. 3: a pit in the second owl's sight.
- **Passed by:** From cover to cover; the slab hides him from both. The owls' clocks are half a cycle apart.
- **Ground:** 0-360 @ 304, 408-820 @ 304, 868-1500 @ 304; solid blocks x 668-740 y 240-256
- **Objects:** owl 480 at y 96, owl 900 at y 96, hive 570 at y 56, leading stone 1060, YellowMob 1260

### forest-wake

- **Size, time:** 1500 px, 16-20 s
- **Knots:** 1: a pit and a snare in the owl's sight. 2: a hedgehog in the owl's sight: soft and dark at once. 3: a snare on the way back to the hollow, a bat at the hanging height.
- **Passed by:** Stand still by the hedgehog until both agree; jump the loop on the way back.
- **Ground:** 0-330 @ 304, 378-820 @ 304, 852-1130 @ 304, 1130-1146 @ 288, 1146-1220 @ 272, 1220-1500 @ 304; hollows 820-852
- **Objects:** owl 540 at y 96, snare 404, hedgehog 650, snare 900, rolling trunk 1172 (hollow 836), bat 940 (860-940 at y 226), RedMob 1340

### forest-flight

- **Size, time:** 1700 px, about 15 s
- **Knots:** 1: a leading stone. 2: a trunk and a hollow. 3: a hedgehog in a tunnel; all with the thorns coming. Pocket: short of the start line.
- **Passed by:** Run evenly; about 4 s of stops in all. The healer opens at the exit. The trunk stands nearer its hollow than in other rooms, or the wait is longer than the thorns allow: to be tuned when built.
- **Ground:** 0-360 @ 304, 408-700 @ 304, 732-920 @ 304, 920-936 @ 288, 936-1010 @ 272, 1010-1026 @ 288, 1026-1240 @ 304, 1240-1480 @ 304, 1528-1700 @ 304; hollows 700-732; solid blocks x 1240-1400 y 176-256
- **Objects:** bramble chase 56 (start line 220), leading stone 520, rolling trunk 952 (hollow 716), hedgehog 1320, thorn root 1600

## The healer, the ingredients and the boss (#959)

**Level order.** `forest-0` to `forest-4`, boss last. A level is saved by its index, and the two new ones are added at the end, so every index already saved keeps its level.

**Ingredients and coins.** The Bat lies on a ledge of `forest-gorge`, the Mushroom on a ledge of `forest-roots` (the plan put it in that room's soft cave, which is
[#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). About 75 % of the Forest's coins lie in hell dens (D230), one treasure a cave. **Decided by the author,
2026-12-11:** `forest-scar` gets a hard den with one coin instead of its soft cave, and the soft cave moves to `forest-pale`, in place of the den planned there. With the den of
`forest-logs` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) that is two coins in this level, both in dens.
`coinPrice` and `healerBeforeBoss` move to `forest-4.tmx` and leave the map that held them.

**The healer's way back** reaches across levels and always makes sense (the author, 2026-12-11, #960): to the last room before the boss from which the elixir can still be
gathered. From that room on, the coins held plus the coins still lying there (a den's coin lies in the room of its portal) reach six, and the Bat and the Mushroom are each held or
still lie there. With nothing missing (the offer after ten deaths, D183)
it goes to the room before the boss, at whose exit the healer stands. When everything is gathered on such a trip, the silver thread pulls the hero straight to the healer (the author,
2026-12-11). The rooms are rebuilt as authored, keeping loot and kills, as that offer does today: what crumbled on the way to a coin stands again. A level left behind must keep
which of its pickups are taken, or a coin could be taken twice; the save of D226 keeps that for the current level only.

**The chapter page about the guardian** (`FOREST_CHAPTER_SEAM`) is told today after `forest-1`. Proposed: after `forest-3`, right before the guardian's level. Its flag keeps a
player who was told it from hearing it twice. Text unchanged.

**Saves.**

| A save made | Opens |
| --- | --- |
| in a room that stays | that room, as today |
| in a room that moved to another level, the boss's old room included | the start of the level it was saved in, with what that start held: coins paid to the healer come back, the elixir is not drunk, so nothing is lost and nothing is paid twice |
| in `forest-boss` of `forest-4`, after paying | the fight; the coins and ingredients are spent and the elixir drunk |
| at the healer, after paying and before the fight | the start of `forest-flight`, with everything still unpaid (D226) |
| after the boss fell, before the ending ended | the boss's room (D226) |

**Tests to write:** the way back with the Bat, the Mushroom, one coin, several coins or nothing missing (never to a room that cannot complete the price); an old save in each room that moved, opened by the new levels; the coins and both ingredients
reached by scripted routes; payment, quit and Continue on both sides of the boss's door; the ending after the boss.
