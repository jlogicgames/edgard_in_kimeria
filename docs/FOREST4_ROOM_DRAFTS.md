# The last Forest level: drafts

Drafts of the rooms of `forest-4` ([#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)) and of the healer's and the boss's move there
([#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)), **approved by the author, 2026-12-11**, for the build. **Built, 2026-12-13:** all 18 rooms, the
healer, the boss and both ingredients stand in `forest-4`. The built rooms, measured, are in [ROOM_CARDS.md](ROOM_CARDS.md), which wins over this page; the page stays as the record of what was
drawn, and each room's **Built** line says how it differs from the drawing (the drawing is kept below it). Plan: [FOREST_PLAN.md](FOREST_PLAN.md).

**The play order built** differs from the order of this page in one place: `forest-gorge` is room 6 and `forest-midges` room 7, and `forest-wake` (15) comes before
`forest-pale` (16) and `forest-watch` (17), so that wake and watch, both `flat`, are not neighbours (D272). Every room is under the 20 s of D219 at its slowest start, has the jumps of
D271 (6 or more, a chain of 3 or more beside a threat), a shape from D272 and 0 of 100 blind passes (D228). **Cut across the level:** the magpie (`forest-gorge`, `forest-scar`, `forest-spines`:
its snag is 200 px tall and reaches the moon on any floor above 304, so the contrast gate refuses it), the rolling trunk in `forest-wake` and `forest-flight` (a trunk needs a hollow
48 px deep, and a hollow is a step), the hollow of `forest-flight` and the cave portals of `forest-roots`, `forest-logs`, `forest-scar` and `forest-pale`, which wait for the caves of
[#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960); the soft cave and the hard dens are not built. The first drawing of each room below is the approved one.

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
- **Built:** room 1, 1200 px, shape ledges, 14.98 / 18.23 s (longer 15.40 / 19.05). The pit in the owl's sight is a ledge 32 px high; a stair of three 16 px steps stands beside the snail and a stump 32x24 before the last stone (the jumps of D271); the slab is 68 px wide, 64 px clear of the thorn root; the owl stands at x 390 and the thorn root at x 518 (the first-meeting pocket, D105). Dropped for time: 150 px.

### forest-eaves

- **Size, time:** 1250 px, 14-18 s
- **Knots:** 1: two rotten logs in the owl's sight. 2: an islet to freeze on, shared with a swarm. 3: two more logs with a bat between.
- **Passed by:** Two logs in one spell of dark, freeze on the islet's right edge, two logs as the bat rises.
- **Ground:** 0-340 @ 304, 548-612 @ 304, 804-1250 @ 304; rotten logs 372-420 @ 304, 468-516 @ 304, 644-692 @ 304, 724-772 @ 304
- **Objects:** owl 640 at y 88, swarm 566 (y 200 to 284), bat 708 (y 190 to 290), leading stone 930, RedMob 1080
- **Built:** room 2, 1200 px, shape pits, 12.70 / 19.60 s (longer 12.92 / 19.80). Two rotten logs, not four (one dark spell holds two jumps), the islet 528-648; the owl at x 330 so the second chain is out of its sight; the swarm over the islet's right half; the vertical bat became a low horizontal bat at y 272 that is jumped (the vertical one never killed a walker); two blocks 32x24 for the jumps; the RedMob is cut.

### forest-noose

- **Size, time:** 1300 px, 14-17 s
- **Knots:** 1: a snare at a pit's landing under a hive. 2: a snare between two leg-holds. 3: a snare with a bat at the hanging height. Pocket: the first loop, on safe floor.
- **Passed by:** Jump long; cross shut jaws and jump the loop; caught, cut at once.
- **Ground:** 0-400 @ 304, 448-620 @ 304, 620-900 @ 288, 900-1300 @ 304
- **Objects:** snare 200, snare 482, hive 482 at y 56, leg-hold 680, snare 752, leg-hold 830, snare 1080, bat 1140 (1020-1140 at y 226)
- **Built:** room 3, 1250 px, shape bumps, 13.35 / 18.20 s (longer 14.18 / 19.10). Two stumps 32x24 (x 540 and 1130) and the hive at y 104 with a curtain of 0.9 s in a period of 3.6 s; the bat is low and horizontal, jumped before the last snare (it hung at the hanging height in the draft and left no way to dodge it in a jump). Jumps 7, chain 4.

### forest-pebble

- **Size, time:** 1300 px, 14-17 s
- **Knots:** 1: a plain stone in the owl's sight: no standing, no walking. 2: the same past a pit. 3: a plain stone over the place where one stops for a leading one.
- **Passed by:** Enter a stone's zone as the eyes shut; trip the leading stone and step back.
- **Ground:** 0-330 @ 304, 330-470 @ 288, 518-800 @ 304, 800-960 @ 288, 960-1300 @ 304
- **Objects:** owl 560 at y 96, plain stone 400, plain stone 640, leading stone 900, plain stone 868, beetle 1090
- **Built:** room 4, 1100 px, shape pits, 11.80 / 15.78 s (longer 12.20 / 16.58). The beetle is cut (a runner always escapes it); the entrance is two 16 px stairs and a gap, out of the owl's sight (owl x 510, y 136); two thorn roots (x 650, 992) give the jumps; the leading stone's zone starts 136 px ahead of it; a ledge 760-900 @ 288.

### forest-roots

- **Size, time:** 1350 px, 15-19 s
- **Knots:** 1: a lance root in the owl's sight. 2: a beetle between two roots out of step. 3: a pit with a bat at the edge of the sight.
- **Passed by:** Cross a root in the dark; draw the beetle from outside. The portal of the cave (#960, red like every cave's: D260) stands on the right ledge.
- **Ground:** 0-420 @ 304, 468-900 @ 304, 948-1350 @ 304; one-way 462-510 @ 112, 1150-1230 @ 240; rotten logs 600-648 @ 240, 530-578 @ 176
- **Objects:** owl 680 at y 88, lance root 560, lance root 760, beetle 660, bat 924 (y 180 to 290), thorn root 1060, the Mushroom 486 at y 96
- **Built:** room 5, 1160 px, shape shelves, 12.25 / 16.27 s (longer 14.25 / 19.70). The lance root stands out of the owl's sight at x 740; four stumps; the beetle at x 820; the pit 880-928 holds a vertical bat (x 920) that straddles its far edge; the Mushroom lies on the lower of two one-way shelves, reached by a rotten log (`Forest4RoomsTest.rootsMushroomIsReachable`, within 30 s from every start). The draft's right ledge and the cave's portal are not built: they wait for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960).

### forest-midges

- **Size, time:** 1300 px, 15-19 s
- **Knots:** 1: a swarm sinks through the hanging place. 2: a snare over a snail's line. 3: a swarm flies at the hanging height.
- **Passed by:** Jump the loops with the swarm high; hanging over the snail, cut after a gob.
- **Ground:** 0-480 @ 304, 480-800 @ 336, 800-1020 @ 304, 1068-1300 @ 304
- **Objects:** snare 340, swarm 340 (y 200 to 290), snail 760 (its line from 533), snare 590 at y 336, snare 920, swarm 980 (850-980 at y 228), YellowMob 1180
- **Built:** room 7, 1300 px, shape descent, 12.77 / 17.07 s (longer 13.60 / 17.90). The swarm over the first loop sinks only 72 px (a hung hero is always stung); the snail's sight begins at the second loop's edge (snare x 500, snail x 730); the hollow at y 336 is a floor step of 32 px and the room ends 48 px lower; the third swarm is low and horizontal and hopped; the loop at y 336 and the YellowMob are cut; two stumps and a leg-hold after the pit were added.

### forest-gorge

- **Size, time:** 1400 px, 15-19 s
- **Knots:** 1: a running platform goes under a thorn vine. 2: a cone on the second platform. 3: a rotten log with a bat over it.
- **Passed by:** Stand on the platforms, walk back from the vine; take the log as the bat rises.
- **Ground:** 0-300 @ 304, 500-564 @ 304, 800-848 @ 304, 996-1400 @ 304; one-way 736-792 @ 164; rotten logs 896-944 @ 304, 664-712 @ 224; moving 316-372 @ 288, to x 440; moving 584-640 @ 288, to x 736
- **Objects:** thorn vine 452 at y 40, magpie 700 (a cone near 640), bat 920 (y 190 to 290), the Bat 764 at y 148, thorn root 1120
- **Built:** room 6 (before midges), 1168 px, shape rise, 14.40 / 19.05 s. One running platform with 96 px of travel, not two; the vine hangs at y 204 and its period is the platform's cycle, so a rider always meets it; **the magpie and its cone are cut** (its snag is 200 px tall and reaches the moon on every floor above 304); one rotten log with a vertical bat over a pit that straddles the far edge; three steps up make the room end 48 px higher; the Bat lies on a one-way shelf over the steps, reached by a rotten log (`Forest4RoomsTest.gorgeBatIsReachable`, within 30 s from every start).

### forest-warren

- **Size, time:** 1300 px, 15-18 s
- **Knots:** 1: a leg-hold at the tunnel's mouth, a hedgehog inside. 2: a flying beetle dives at the far mouth. 3: a hedgehog, then a leading stone. (forest-quills in the plan; renamed, too close to forest-quill.)
- **Passed by:** Wake the hedgehog, let the jaws snap, strike it soft; draw the dive from inside.
- **Ground:** 0-1300 @ 304; solid blocks x 360-560 y 176-256, x 800-960 y 176-256
- **Objects:** leg-hold 310, hedgehog 470, flying beetle 640 at y 228, hedgehog 880, leading stone 1020, YellowMob 1160
- **Built:** room 8, 1290 px, shape tunnel, 15.50 / 16.18 s (longer 17.17 / 17.18). The ground is no longer flat: three pits and three stumps (D271); the first ceiling is 160 px, not 200; the flying beetle hangs 64 px over the floor on a 48 px line between the tunnels; the YellowMob is cut; the leading stone's zone is 152 px.

### forest-pack

- **Size, time:** 1350 px, 15-18 s
- **Knots:** 1: a snare in front of a wolf that answers jumps. 2: a perch under a plain stone. 3: a leading stone on one lip, a snare on the other.
- **Passed by:** Draw the wolf to the near side of the loop and kill it there; jump the pit long.
- **Ground:** 0-760 @ 304, 824-1350 @ 304; one-way 560-640 @ 240
- **Objects:** wolf 420, snare 300, plain stone 600, leading stone 735, snare 870, YellowMob 1100
- **Built:** room 9, 1000 px, shape rise, 12.35 / 17.85 s (longer 12.77 / 18.27). The plain stone, the perch, the pit and **both snares are cut** (a snare alone is harmless out of the wolf's reach); a thorn root takes the first snare's place and a stump behind the hero's stand is the wolf's answer: the lunge runs under a jump and stops against it, and the hero lands on the wolf while it recovers (D165); the floor climbs 64 px in four steps with the YellowMob on top.

### forest-logs

- **Size, time:** 1400 px, 15-17 s
- **Knots:** 1: a snare between the trunk's line and its hollow. Hanging over the trunk is safe. 2: a thorn root on the bump. 3: a leg-hold between the line and the hollow.
- **Passed by:** Jump the loop both ways, or hang and do not cut; send the second trunk over shut jaws.
- **Ground:** 0-240 @ 304, 272-560 @ 304, 560-576 @ 288, 576-650 @ 272, 650-666 @ 288, 666-784 @ 304, 816-1060 @ 304, 1060-1076 @ 288, 1076-1150 @ 272, 1150-1400 @ 304; hollows 240-272, 784-816
- **Objects:** snare 316, rolling trunk 592 (hollow 256), thorn root 610 at y 272, leg-hold 860, rolling trunk 1136 (hollow 800), leading stone 1260
- **Built:** room 10, 960 px, shape bumps, 17.70 s at every start (longer 18.95). **One rolling trunk, not two**: the second trunk, its hollow and the leg-hold between a line and a hollow are cut (two trunks ran to 22 s); a bank 80 px high at the start stops the trunk; the hill is three rises of 16 px (the chain); the leg-hold stands after the hill, the thorn root on the flat floor after it, a leading stone ends the room. The draft's den portal waits for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960).

### forest-hook

- **Size, time:** 1300 px, 15-19 s
- **Knots:** 1: a snare in the owl's sight beside a puffball: the cut is a movement. 2: a bank hides him, the snare behind it lifts him into sight. 3: a leading stone with a low swarm behind.
- **Passed by:** Hang still, cut in the dark; hug the bank short of the loop.
- **Ground:** 0-340 @ 304, 388-620 @ 304, 620-690 @ 256, 690-1300 @ 304
- **Objects:** owl 540 at y 96, snare 410, puffball 448, snare 712, swarm 1010 (880-1010 at y 286), leading stone 950, YellowMob 1150
- **Built:** room 11, 1110 px, shape ledges, 13.07 / 16.57 s (longer 13.48 / 17.38). The bank that hid the hero from the owl, the second snare, the answer "hang still and cut in the dark" and the low swarm are cut; the bank is a 32 px ledge in the owl's sight; snare and puffball are 40 px apart so that one hop in a dark spell clears both; a stump and a stair of three rises lead to the YellowMob.

### forest-combs

- **Size, time:** 1150 px, 16-20 s
- **Knots:** 1: a lift arrives under a hive. 2: the same again, higher. 3: a leg-hold under a spider.
- **Passed by:** Board so as to arrive in the calm; meet the spider short of the jaws.
- **Ground:** 0-260 @ 304, 330-450 @ 208, 520-700 @ 128, 700-1150 @ 304; solid blocks x 820-960 y 176-208; moving 264-324 @ 296, to y 208; moving 455-515 @ 208, to y 128
- **Objects:** thorn root 160, hive 390 at y 56, hive 610 at y 16, spider 890 at y 212, leg-hold 880, RedMob 1060
- **Built:** room 12, 950 px, shape shaft, 12.92 / 17.28 s (longer 13.58 / 18.87). The lifts rise about 56 px each over pits and the ledges stand at 248 and 192; **one hive** over the first lift's landing (the second hive is cut: its trunk failed the contrast gate and a second wait cost 2 s); no ceiling block and no spider on a thread: a floor spider stands over the leg-hold; a leading stone 150 px before the RedMob.

### forest-scar

- **Size, time:** 1450 px, 15-19 s
- **Knots:** 1: a trunk in the owl's sight; the hollow hides him from both. 2: a thorn root at the edge of the sight. 3: a cone on a pit's lip.
- **Passed by:** Cross the line as the eyes shut and go back into the hollow. A red portal to a hard den with one coin stands on the right ledge, instead of the plan's soft cave.
- **Ground:** 0-480 @ 304, 512-800 @ 304, 800-816 @ 288, 816-890 @ 272, 890-906 @ 288, 906-1090 @ 304, 1138-1450 @ 304; hollows 480-512; one-way 1330-1410 @ 240
- **Objects:** owl 720 at y 88, rolling trunk 832 (hollow 496), thorn root 960, magpie 1060 (a cone near 1010), YellowMob 1240, decoy portal 1370
- **Built:** room 13, 840 px, shape descent, 14.23 / 17.93 s (longer 14.65 / 18.00). The owl does not watch the trunk's line (every such version ran 19 to 23 s): its sight begins where the hill of three steps ends, so the trunk and the owl are two beats; **the magpie and its cone are cut** and there is no pit; a stump, a thorn root, the YellowMob on the floor and a 16 px ledge at the exit. The den's portal waits for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960).

### forest-spines

- **Size, time:** 1450 px, 16-20 s
- **Knots:** 1: two hedgehogs out of step under a swarm. 2: a hedgehog in a tunnel in a snail's line. 3: a cone past a pit.
- **Passed by:** One hedgehog at a time; enter the tunnel after a gob; stop at the lip.
- **Ground:** 0-820 @ 304, 868-1450 @ 304; solid blocks x 520-720 y 176-256
- **Objects:** hedgehog 290, hedgehog 400, swarm 450 (260-450 at y 236), hedgehog 620, snail 780 (its line from 553), magpie 960 (a cone near 900), YellowMob 1280
- **Built:** room 14, 1066 px, shape tunnel, 13.45 / 14.45 s (longer 14.28 / 15.28). **The snail and the magpie are cut** (a third wait did not fit; the snag reaches the moon); the two hedgehogs are not side by side: the first on open floor under a swarm that sweeps 64 px (a hop clears the hedgehog but meets the swarm), the second under a ceiling 160 px long; stumps and two pits for the jumps; the YellowMob stands at the end.

### forest-pale

- **Size, time:** 1300 px, 16-20 s
- **Knots:** 1: a bramble at a step. 2: a rotten log whose landing is under a second bramble. 3: a lance root at a pit's lip, a bat over the pit.
- **Passed by:** Read the second arm from the first step and go as it draws in. The soft cave with page 6 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) is entered from this room; its portal's ledge is not drawn below.
- **Ground:** 0-380 @ 304, 380-500 @ 272, 660-760 @ 272, 760-860 @ 224, 860-1040 @ 304, 1088-1300 @ 304; rotten logs 556-604 @ 272
- **Objects:** bramble 296 at y 304, bramble 700 at y 272, lance root 960, bat 1064 (y 190 to 290)
- **Built:** room 16 (after wake), 1080 px, shape shelves, 11.47 / 17.87 s. No cave portal ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); the ground rises 32 px and then 48 px at the arms' faces and drops 80 px; the second arm is 92 px long and lies over the landing beside the log; the lance root's jet lasts 1.5 s; the last pit holds two one-way stones flush with the floor; the draft's log 556-604 is a log at x 444 over a 110 px pit.

### forest-watch

- **Size, time:** 1500 px, 16-20 s
- **Knots:** 1: a pit and a hive in the first owl's sight. 2: where both see, under a second of dark. 3: a pit in the second owl's sight.
- **Passed by:** From cover to cover; the slab hides him from both. The owls' clocks are half a cycle apart.
- **Ground:** 0-360 @ 304, 408-820 @ 304, 868-1500 @ 304; solid blocks x 668-740 y 240-256
- **Objects:** owl 480 at y 96, owl 900 at y 96, hive 570 at y 56, leading stone 1060, YellowMob 1260
- **Built:** room 17, 1100 px, shape flat, 12.43 / 16.42 s (longer 13.17 / 17.55). The draft's pits are a leg-hold and snares (the author, 2026-12-13: shape flat); the hive, the leading stone and the YellowMob are cut; the owls stand 330 px apart so that their sights overlap by 182 px, and a slab 200 px long and 80 px high hides the hero from both there (a slab of 16 px high needed 41 decor exemptions, D281); two 16 px stumps; the room stands 16 px further left than the draft's place so that the fairy's glint in its middle clears the moon's disc.

### forest-wake

- **Size, time:** 1500 px, 16-20 s
- **Knots:** 1: a pit and a snare in the owl's sight. 2: a hedgehog in the owl's sight: soft and dark at once. 3: a snare on the way back to the hollow, a bat at the hanging height.
- **Passed by:** Stand still by the hedgehog until both agree; jump the loop on the way back.
- **Ground:** 0-330 @ 304, 378-820 @ 304, 852-1130 @ 304, 1130-1146 @ 288, 1146-1220 @ 272, 1220-1500 @ 304; hollows 820-852
- **Objects:** owl 540 at y 96, snare 404, hedgehog 650, snare 900, rolling trunk 1172 (hollow 836), bat 940 (860-940 at y 226), RedMob 1340
- **Built:** room 15 (before pale), 1090 px, shape flat, 12.95 / 16.35 s (longer 12.03 / 16.05). The draft's pit and hollow are a leg-hold, a snare and a stump; **the rolling trunk is cut** (author, 2026-12-13: a trunk needs a hollow 48 px deep, which is a step, so a room with it cannot be flat) and a thorn root takes its place; the RedMob is cut; the hedgehog stands under a ceiling 208 px long, out of the owl's sight; the bat is low and horizontal and jumped. Wake comes before pale so that watch and wake are not neighbours of one shape (D272).

### forest-flight

- **Size, time:** 1700 px, about 15 s
- **Knots:** 1: a leading stone. 2: a trunk and a hollow. 3: a hedgehog in a tunnel; all with the thorns coming. Pocket: short of the start line.
- **Passed by:** Run evenly; about 4 s of stops in all. The healer opens at the exit. The trunk stands nearer its hollow than in other rooms, or the wait is longer than the thorns allow: to be tuned when built.
- **Ground:** 0-360 @ 304, 408-700 @ 304, 732-920 @ 304, 920-936 @ 288, 936-1010 @ 272, 1010-1026 @ 288, 1026-1240 @ 304, 1240-1480 @ 304, 1528-1700 @ 304; hollows 700-732; solid blocks x 1240-1400 y 176-256
- **Objects:** bramble chase 56 (start line 220), leading stone 520, rolling trunk 952 (hollow 716), hedgehog 1320, thorn root 1600
- **Built:** room 18, 1200 px, shape climb, 10.30 s at every start (nothing stands on a clock; longer 10.72). **The trunk, the hollow, the hedgehog's tunnel and the bumpy ground are cut** (the author: no hollow, so no trunk); the way is a stump, a pit, a thorn root and a leading stone, then a snag with two branches up to a ledge 192 px high where the exit stands and the healer opens. The start line is 296 px, so the hero keeps 2 s ahead of the wall at the closest.

## The healer, the ingredients and the boss (#959)

**Built, 2026-12-13** ([D262](DECISIONS.md#d262-the-boss-the-healer-and-both-ingredients-move-to-forest-4-959-2026-12-11-amends-d226-to-d230)); the text below is the approved plan, with what was built after each part.

**Level order.** `forest-0` to `forest-4`, boss last. A level is saved by its index, and the two new ones are added at the end, so every index already saved keeps its level.
*Built:* `LEVEL_NAMES` has `forest-4`; the boss room, the healer's props (`coinPrice`, `healerBeforeBoss`) and the ingredients moved there; `forest-3` ends on a checkpoint after `forest-brow`.

**Ingredients and coins.** The Bat lies on a ledge of `forest-gorge`, the Mushroom on a ledge of `forest-roots` (the plan put it in that room's soft cave, which is
[#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). About 75 % of the Forest's coins lie in hell dens (D230), one treasure a cave. **Decided by the author,
2026-12-11:** `forest-scar` gets a hard den with one coin instead of its soft cave, and the soft cave moves to `forest-pale`, in place of the den planned there. With the den of
`forest-logs` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) that is two coins in this level, both in dens.
`coinPrice` and `healerBeforeBoss` move to `forest-4.tmx` and leave the map that held them.
*Built:* the Bat and the Mushroom lie in `forest-gorge` and `forest-roots` (`Forest4RoomsTest.gorgeBatIsReachable`, `rootsMushroomIsReachable`: taken within 30 s from every start with real
controls). `forest-4` holds no coin until the dens of [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) are built, so the six coins come from the earlier levels
(the fork den's coin 95 stands where the Mushroom lay).

**The healer's way back** reaches across levels and always makes sense (the author, 2026-12-11, #960): to the last room before the boss from which the elixir can still be
gathered. From that room on, the coins held plus the coins still lying there (a den's coin lies in the room of its portal) reach six, and the Bat and the Mushroom are each held or
still lie there. With nothing missing (the offer after ten deaths, D183)
it goes to the room before the boss, at whose exit the healer stands. When everything is gathered on such a trip, the silver thread pulls the hero straight to the healer (the author,
2026-12-11). The rooms are rebuilt as authored, keeping loot and kills, as that offer does today: what crumbled on the way to a coin stands again. A level left behind must keep
which of its pickups are taken, or a coin could be taken twice.
*Built:* `Level.wayBackWithinLevel` and `KimeriaGame.goBackAcrossLevels`. The run remembers each level it leaves in the 13th field of `RoomSave`, `earlier` (tokens `level:n` recorded,
`level:<coinId>` taken, `level:h<price>` the healer met): this answers the "taken twice" question, which the save of D226 (the current level only) could not. It is written only when
not empty, so a 12-field save still loads; a level with no mark (a save from before it) is never gone back to. The silver thread is checked on entering a main-route room (never on
the way out of a cave, never in the boss's room, at the healer or under the elixir) and pulls the hero through the black of the death fade, with no blow, no new art, text or sound. Tests: `RoomSaveTest.whatTheRunRemembersOfLevelsLeftBehindComesBackAndOldTextHasNone`;
`KimeriaGameRoomSaveTest`: `theWayBackCrossesIntoAnEarlierLevelForTheCoinsStillMissing`, `theWayBackAcrossLevelsSurvivesAQuit`, `theSilverThreadPullsTheHeroToTheHealerWhenEverythingIsGathered`,
`theSilverThreadsGreetingSurvivesAQuitDuringTheMeeting`, `theThreadPullsOnEnteringARoomNeverBesideACavesPortal`, `aWayBackThatFindsNoLevelWritesNothingIntoTheRunsMemory`,
`theSilverThreadWorksInsideTheHealersLevelToo`, `anIngredientOfAnEarlierLevelCountsAndSurvivesTheQuit`.

**The chapter page about the guardian** (`FOREST_CHAPTER_SEAM`) is told after `forest-1` (D192). The plan proposed moving it to after `forest-3`; **decided by the author,
2026-12-13: it stays after `forest-1`, as it was.** Nothing changed.

**Saves.**

| A save made | Opens |
| --- | --- |
| in a room that stays | that room, as today |
| in a room that moved to another level, the boss's old room included | the start of the level it was saved in, with what that start held: coins paid to the healer come back, the elixir is not drunk, so nothing is lost and nothing is paid twice |
| in `forest-boss` of `forest-4`, after paying | the fight; the coins and ingredients are spent and the elixir drunk |
| at the healer, after paying and before the fight | the start of `forest-flight`, with everything still unpaid (D226) |
| after the boss fell, before the ending ended | the boss's room (D226) |

*Built:* `MovedRooms` moves an old save and writes the `earlier` records of the levels it left (`forest-2:n`, `forest-3:n` and their taken coins), drops the ids 94 and 95 from `taken`
when the old Bat or Mushroom was held, so the fork den's coin 95 is not hidden. Old saves of levels `forest-0` and `forest-1` were never written down by the old build, so the way back skips them.
Tests: `KimeriaGameRoomSaveTest`: `anOldSaveInAMovedRoomContinuesInForestThreeInThatRoomWithWhatItHeld`, `anOldSaveInTheBossRoomContinuesInForestFourWithTheSavesItHeld`,
`anOldSaveInTheBossRoomShortOfCoinsCanStillGoBackForThem`, `anOldSaveInForestTwosBossRoomShortOfCoinsReachesForestTwosUntakenCoin`, `aForestThreeSaveInTheBossRoomContinuesInForestFourWithThePaidElixir`,
`anOldSaveInTheForkKeepsTheWholeElixirInReach`, `anOldSaveInTheBossRoomKeepsThePaidElixir`, `anOldSaveInARoomThatStayedContinuesThereAndItsBatIsTheOneOfForestFour`,
`anOldSaveOfAWonFightWhoseEndingWasNotReachedContinuesAtTheBoss`, `thePaymentIsNeitherLostNorRepeatedByReloading`, `theBossWithoutTheElixirCanStillSendHimBackAfterAContinue`; the
route of the whole level to the boss: `Forest4RoomsTest.flightLeadsOnToTheBossRoom`, `flightsExitLeadsToTheBossRoomFromTheEnd`; the campaign order of five levels and the ending's save: `CampaignFlowTest` (the ending after the boss itself is the running-game check of [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)).
