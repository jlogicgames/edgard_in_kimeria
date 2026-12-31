# Cave drafts and the Forest's treasure table

For the author's approval, then for the build ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). Fourteen caves were built by 2026-12-13 (the last six, those of `forest-4`); the three of [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008) (`forest-1-hive-cave`, `forest-1-tree-cave`, `forest-weir-den`) and the grown fork den are built (2026-12-18), making seventeen. A cave's draft moves to [ROOM_CARDS.md](ROOM_CARDS.md),
measured, when its map is built; the page goes with the last one. Plan: [FOREST_PLAN.md](FOREST_PLAN.md).

**For every cave (the author, 2026-12-11):**

- **One portal for all**, today's red one, and the way back after 15 deaths in all (D260): the player learns what a cave holds, and how hard it is, only by going in.
- **Width by level** (D261): 960 px in `forest-2`, 1280 px in `forest-3` and `forest-4`, as dense as today's dens. The treasure and the exit lie past the first screen; so does a ledge with nothing on it in the empty caves.
- **One treasure a cave, or none.** No coin with a page, no fireball with a coin.
- Solid ceiling down to y 48, floor top y 304, start (32, 256), return portal x 16-24, the exit on the floor against the right wall unless it says otherwise. No monster within 96 px of the start or the return portal.

Positions are room-relative px and starting values. The aims of difficulty are in the order below. A wider
cave is longer to survive at one go, so the figures may ask for fewer threats than drawn. **The pictures show the first screen only**: the treasure and the exit drawn in them have moved beyond it.

## The order of the caves and how hard each is

Difficulty climbs in a wave (the author, 2026-12-11): a hell den after every one or two milder caves, and each kind harder every time it comes
again; caves 4 and 6 are simple by the author's word. Two hell dens never
follow each other, nor do two empty caves, and a hell den is never empty. The last column is the aim, the share of imprecise tries that get out, measured when the cave is built; an aim is a band, met within ±2 points and ±3 still accepted ([D277](DECISIONS.md#d277-a-caves-aim-is-a-band-not-a-point-960-1000-2026-12-12-details-d205-d261)); today's dens measured 9.9 % and 9.5 %
on one screen.

| # | Room, its place in the level | Cave | Kind | Holds | Aim |
| ---: | --- | --- | --- | --- | ---: |
| 1 | `forest-1-guard`, 10 of 12 | the ride | simple | a fireball | 65 % (75 % until D300; a working setting) |
| 2 | `forest-burrow`, forest-2, 11 of 14 | the snails' stair | hard | page 3 | 50 % |
| 3 | `forest-verge`, forest-2, 14 of 14 | the jaws | hell | a coin | 15 % |
| 4 | `forest-tumble`, forest-3, 7 of 16 | the gap | simple | page 4 | 50 % (70 % until D300) |
| 5 | `forest-copse`, forest-3, 8 of 16 | today's den | hell | a coin | 12 % |
| 6 | `forest-ruts`, forest-3, 9 of 16 | the bats and the puffballs | simple | nothing | 45 % (65 % until D300) |
| 7 | `forest-fork`, forest-3, 12 of 16 | today's den | hell | a coin | 10 % |
| 8 | `forest-thicket`, forest-3, 15 of 16 | over or under | hard | nothing | 40 % |
| 9 | `forest-noose`, forest-4, 3 of 18 | between two | hell | a coin | 8 % |
| 10 | `forest-roots`, forest-4, 5 of 18 | in step | hard | page 5 | 35 % |
| 11 | `forest-logs`, forest-4, 10 of 18 | the hollows | hell | a coin | 7 % |
| 12 | `forest-combs`, forest-4, 12 of 18 | which way | hard | nothing | 30 % |
| 13 | `forest-scar`, forest-4, 13 of 18 | in the dark | hell | a coin | 5 % |
| 14 | `forest-pale`, forest-4, 15 of 18 | the three storeys | hard | page 6 | 25 % |

## The first cave, in `forest-1`

**Built, 2026-12-11:** `forest-1-guard-cave`, the ride, one screen. Its card, with the draft's changes and the measured share (77.0 % of imprecise tries get out, the aim
about 75 %; 65.5 % for an aim of 65 % since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), D300), is in [rooms/forest-1-guard-cave.md](rooms/forest-1-guard-cave.md); the draft it was built from is [draft-guard.png](references/soft-caves/draft-guard.png).

**Built, 2026-12-11:** the two caves of `forest-2`, 960 px each, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960). Their cards, with the draft's changes, are in
[rooms/forest-burrow-cave.md](rooms/forest-burrow-cave.md) and [rooms/forest-verge-den.md](rooms/forest-verge-den.md):
the snails' stair, 48.4 to 50.6 % of imprecise tries get out (aim about 50 %; the figure was an artefact of the script, the true one 88 %, and is 49.0 to 53.0 % since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), D300; [built frame](references/soft-caves/built-burrow-cave.png)), and the jaws,
12.2 to 13.8 % (12.6 to 15.4 % since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103); aim about 15 %; [built frame](references/soft-caves/built-verge-den.png)). Both were measured with scripted heroes (2000 tries on each of four seeds; `ForestBurrowCaveTest` and `ForestVergeDenTest` run 1000 and hold 45 to 55 % and 11 to 17 %), not played by a person yet.
**Pages (2026-12-13):** each page lies in one place: the old pages 3 to 6 (`forest-1-hive`, `forest-fissure`, `forest-canopy`, `forest-hollow`) and their ledges were taken out, 1 stays in `forest-1` and 2 in `forest-fissure`, and `ForestPagesOnceTest` pins it.

## Four caves with a page

### `forest-burrow-cave` (`forest-2`): the snails' stair; when do I climb? ![draft](references/soft-caves/draft-burrow.png)

**Built, 2026-12-11** (the card has what changed): 48.4 to 50.6 % get out. The ledges are 64 px wide, the snails stand at 520 and 690 on the floor and 578 on the fourth ledge, two stones remain.

**Since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) and [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104) (D300):** 7 bats, 7 swarms and 6 stones; 49.0 to 53.0 % get out (the figure above was an artefact of the script).

- **Holds:** page 3, on the far ledge.
- **First screen:** one-way ledges 160-240 @ 240, 272-352 @ 176, 400-480 @ 112, 528-608 @ 176; snail 520 on the floor, snail 566 on the ledge @ 176; plain falling stones 200 and 568.
- **Beyond it:** ledges 704-784 @ 240 and 816-896 @ 176 with the page 856; a third snail 880 on the floor, plain falling stone 720.
- **Passed by:** climb between shots, over the top, drop behind the lower snail; up again to the page between the third one's shots.

### `forest-tumble-cave` (`forest-3`): the gap; where do I stop? ![draft](references/soft-caves/draft-tumble.png)

- **Holds:** page 4, on a high log.
- **First screen:** floor 0-128, islet 288-352 @ 272, floor 512-704, pits between; rotten logs 168 @ 288, 232 @ 280, 392 and 456 @ 288, 408 @ 208; bat 216, leading stone 320 over the islet, bat 440.
- **Beyond it:** a second gap 704-1136 with an islet 880-960 @ 272 under a leading stone 920; logs 736 @ 288, 808 @ 280, 992 @ 288, 1064 @ 288, the high one 1016 @ 208 with the page; bat 1040; floor 1136-1280.
- **Passed by:** run the logs, stop on the islet's near edge; the high log of the first gap is empty, that of the second has the page.

**Built, 2026-12-12** (the card has what changed): 68.8 % of imprecise tries get out (68.35 to 69.4 % over four seeds of 2000; `ForestTumbleCaveTest` runs 1000 on each seed and holds the mean within 3 points of the aim, D277), aim 70 %,
by a scripted hero; since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) 48.2 % for an aim of 50 % (D300). The portal stands on two stacked ledges over the entrance of `forest-tumble`, because every ground stretch of that room lies within 96 px of a rolling trunk's roll, a thorn or a bat.
The cave holds page 4, so `forest-3` now counts one page (`LevelFindsTest` pins it) ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); [built frame](references/soft-caves/built-tumble-cave.png).

### `forest-roots-cave` (`forest-4`): in step; can you walk to the roots' beat? ![draft](references/soft-caves/draft-roots.png)

- **Holds:** page 5, on the far ledge.
- **First screen:** lance roots 176, 296, 416, each a step behind the last; plain falling stones 236 and 356; ledges 240-352 @ 240, 384-464 @ 176, 512-576 @ 176; spider on the second.
- **Beyond it:** lance roots 720, 840, 960, 1080 in a wave that comes towards him; plain falling stones 780 and 1020; ledges 864-944 @ 240 and 976-1056 @ 176 with the page 1020; spider on the last.
- **Passed by:** go with the first wave and against the second; the stones do not let him rest between two roots.

**Built, 2026-12-13, reworked the same day** (the card has what changed): 35.0 % of imprecise tries get out (35.7, 36.9, 33.2 and 34.0 % on four seeds of 1000; `Forest4RootsCaveTest` holds the mean within 3 points of the aim 35 %, D277), by a scripted hero, not yet by a person. The author's rule: every wait and jump window the route must hit is at least 15 frames (a wait of 4 to 5 frames is not for a person). The first build set the share by 4 to 5 frame waits between the roots' thrusts; now each wait leaves 36 to 80 frames, so the imprecise hero never fails a wait, and the share comes from three pits crossed from their edge, each a take-off window of 16, 16 and 21 frames. The cave has five roots (the first wave's third and the second wave's first are gone), three pits (x 96-226, 496-626 and 650-780) and no spiders; page 5 lies on the high ledge and the portal stands on three stacked ledges over the entrance of `forest-roots`; the room's tree moved right to make room for them ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)).

### `forest-pale-cave` (`forest-4`): the three storeys; can you find the way and keep your head? ![draft](references/soft-caves/draft-pale.png)

- **Holds:** page 6, in a dead end.
- **First screen:** floor @ 304, a storey 16-1184 @ 240, a storey 96-1264 @ 176, passages 48 px high; hedgehogs 300 and 545 in the low one, snail 120 in the middle one shooting right, leading stones 330 and 470 on top (the draft, before the shortening above).
- **Beyond it:** hedgehogs 820 and 1180 in the low passage, the page 1240 in its dead end past the last; the way up at 1184; snail 700 in the middle shooting left; bat 800 and leading stone 1010 on top. Exit at the right of the top.
- **Passed by:** wait the hedgehogs soft, hop the shots towards the snail, stop under the top stones.

**Built, 2026-12-13, shortened the same day** (its card has what changed): the first build's learned route was 40.2 s (three storeys of 1170 px, back and forth), far too long to replay again and again, so the author asked for an ordinary room's length. The way now climbs only to the right through two shafts (low passage: hedgehog and snail, 400 px; middle: two hedgehogs, 300 px; top: two bats and a leading stone, 260 px). 26.15 % of imprecise tries get out (26.1, 26.1, 26.0 and 26.4 % on four seeds of 1000), aim 25 %, by a scripted hero only, a person has not played it; the learned route is 16.1 s (18.0 s with the page). Page 6 lies in a 100 px dead end off the first shaft, so `forest-4` counts two pages and three coins (`LevelFindsTest`). The portal stands on two stacked ledges over the 224 px block of `forest-pale`, not over the entrance.

## Four new hell dens

One cave holds one treasure, one coin included, so six coins in hell dens need six dens: the two built ones and these four, **approved by the author, 2026-12-11**; the author approved them as one-screen dens, what lies
beyond the first screen is new. The portal stands on a ledge off the required route of a room already planned; no room is added.

### `forest-verge-den` (`forest-2`): the jaws; where can I stand at all? ![draft](references/soft-caves/draft-verge-den.png)

**Built, 2026-12-11** (the card has what changed): 12.2 to 13.8 % get out; the leg-holds come in pairs; the portal hangs over the last pit of `forest-verge` ([D341](DECISIONS.md#d341-the-portal-of-forest-verge-hangs-over-the-last-pit-1257-2026-12-31-details-d205)); the route is 21.35 s, which the author allows. It leaves with the longer warnings too ([#1147](https://github.com/jlogicgames/edgard_in_kimeria/issues/1147)).

**Since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) and [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104) (D300):** 8 bats, 8 swarms and 6 stones; 12.6 to 15.4 % get out.

- **Holds:** a coin, on the far ledge.
- **First screen:** leg-holds 150, 290, 500; swarms 225 and 425 (y 200-290, out of step); ledge 320-400 @ 240; lance root 455; leading stone 555.
- **Beyond it:** leg-holds 690 and 850; ledge 736-800 @ 240 with the coin 768, a swarm 768 (y 200-290) through it; lance root 800 under its far end; leading stone 890.
- **Passed by:** jump the jaws when the swarm is high; the near ledge is empty, the far one has the coin.

### `forest-noose-den` (`forest-4`): between two; the wolf below or the magpie above? ![draft](references/soft-caves/draft-noose-den.png)

- **Holds:** a coin, on the highest log of the second arch.
- **First screen:** wolf 330 on the floor; magpie 352; rotten logs 184 @ 248, 248 @ 208, 312 @ 168, 392 @ 208, 456 @ 248; thorn root 540.
- **Beyond it:** magpie 872; rotten logs 704 @ 248, 768 @ 208, 832 @ 168, 912 @ 208, 976 @ 248, the coin 832; hedgehog 850 on the floor; thorn roots 1070 and 1160.
- **Passed by:** over the logs at a run, changing pace so that the cone falls behind; the wolf follows under both arches as far as the thorn root.

**Built, 2026-12-13** (its card has what changed): 8.3 % of imprecise tries get out (7.9, 7.9, 9.3 and 8.0 % on four seeds of 1000; `Forest4NooseDenTest` holds the mean within 3 points of the aim 8 %, D277), by a scripted hero. The logs stand 40 px higher at a pitch of about 139 px (the draft's 64 let 60 to 70 % through), a pit lies under each arch, one thorn root, the wolf ranges 346-602, the magpies perch on stone shelves rooted in far columns of the rock (no tree grows in a cave, `perch=rock`). The coin lies on the middle log of the second arch; the portal stands on three stacked ledges over the entrance of `forest-noose` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)).

**Since 2026-12-22 ([#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166), [D313](DECISIONS.md#d313-the-dripping-stalactite-a-running-drop-in-the-magpies-place-1166-2026-12-22)):** the magpies and their shelves are gone; two dripping stalactites hang at x 420 and 944, and 9.25 % get out, by a scripted hero; the cave was seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)), web and phone not checked ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

### `forest-logs-den` (`forest-4`): the hollows; which one is safe? ![draft](references/soft-caves/draft-logs-den.png)

- **Holds:** a coin, in a hollow where a hedgehog lives.
- **First screen:** hollows 144-176, 272-304, 400-432 @ 336; rolling trunk 548; hedgehog 296 in the middle hollow; snare 350; leading stone 222.
- **Beyond it:** rolling trunk 1190; hollows 736-768, 864-896, 1008-1040 @ 336; hedgehog 884 in the middle one with the coin 872; snare 950, leg-hold 1100, leading stone 800.
- **Passed by:** send the trunk and sit it out, the hedgehog soft; the first hollow with a hedgehog is empty. To be fitted to the trunk's own rule of one hollow ([#951](https://github.com/jlogicgames/edgard_in_kimeria/issues/951)).

**Built, 2026-12-13, shortened the same day** (its card has what changed): 8.68 % of imprecise tries get out (9.2, 9.2, 8.5 and 7.8 % on four seeds of 1000; `Forest4LogsDenTest` holds the mean within 3 points of the aim 7 %, D277); the learned route is 16.3 s, down from 35.2 s with two trunks (the author's decision: a den's route is replayed again and again). One rolling trunk, loosed by a line on its one-tread hill and sat out in the one empty hollow behind two hedgehogs, with a leg-hold between the line and the hollows; the coin lies in the middle hollow beside a hedgehog, and the exit stands at x 704 right after the hill. The snares were cut (a hero hung on one is safe from the trunk, a second answer) and the trunk rolls left, toward the line's side. The portal stands on two stacked ledges over the entrance bank of `forest-logs`. It leaves with the longer warnings too ([#1147](https://github.com/jlogicgames/edgard_in_kimeria/issues/1147)).

### `forest-scar-den` (`forest-4`): in the dark; can you stand still where nothing lets you? ![draft](references/soft-caves/draft-scar-den.png)

- **Holds:** a coin, on a ledge in the second owl's sight.
- **First screen:** owl 320 at y 60; puffballs 170 and 460; brambles 250 and 390; ledge 272-368 @ 224; lance root 530.
- **Beyond it:** owl 900, its clock half a cycle behind the first; puffballs 740 and 1050; brambles 820 and 980; ledge 860-940 @ 224 with the coin 900; lance root 1130.
- **Passed by:** move only while the eyes over him are shut, and never end a run beside a puffball or under an arm.

**Built, 2026-12-13** (its card has what changed): 5.4 % of imprecise tries get out (5.4, 6.1, 6.0 and 4.1 % on four seeds of 1000; `Forest4ScarDenTest`), aim 5 %, by a scripted hero. Two owls, four puffballs, four brambles and two lance roots on one 4.0 s clock; the coin lies on the ledge x 868-932 @240 under the second owl; the learned route is 17.3 s. Each owl stands on a ledge of rock (`perch` `rock`; no tree grows in a cave, D209). The portal stands on two stacked ledges over the entrance of `forest-scar`. **Since [#1108](https://github.com/jlogicgames/edgard_in_kimeria/issues/1108) (2026-12-18):** the second owl stands at x 984 on its ledge (it stood at 900), eight flyers moved, and the learned way, 18.9 s now, leaves with the longer warnings too; 8.4 % of imprecise tries get out (mean of four seeds), aim 8.5 % +- 1.5 (the author's decision, D300; D277's was 5 % +- 3). The owl and ledge positions in the draft above are the first draft's.

**Since [#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165) (2026-12-22, D311):** two crystals stand where the two owls stood, with the same clocks; no owl is in the den.

## The two hell dens of today

`forest-copse-den` and `forest-fork-den` move with their rooms to `forest-3` and were planned to grow to 1280 px: today's room is the first screen, the second as crowded again, the coins on
the second screen, the copse den's fireball in the room `forest-copse`.

- **`forest-copse-den`: built 2026-12-12** ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000); [built frame](references/soft-caves/built-copse-den.png), a scripted picture, not played; accepted by the author without playing, 2026-12-18).
  1280 px, the first screen unchanged, the second the same crowd 640 px on (stationary beetles, jumped roots, bats and flying beetles above a hero on the floor, five more falling stones). Since 2026-12-17 the den holds 30 falling stones (D300, [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)): the author's first number, 40, does not fit with places to stand between them, and the author chose room to stand over the higher number.
  **Escape: 12 of 121 start moments = 9.9 %** (aim about 12 %: inside the accepted ±3 of [D277](DECISIONS.md#d277-a-caves-aim-is-a-band-not-a-point-960-1000-2026-12-12-details-d205-d261), 9 to 15 %, outside ±2;
  the first screen alone measures the same). `ForestCopseDenTest` pins 12 and the band 11 to 15 of 121. Its one coin since [D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278) (id 57, room x 1228; ids 37 and 39, room x 776 and 1104, were taken out) rides the learned escape and is earned by mastering the den:
  [D278](DECISIONS.md#d278-a-coin-on-a-hell-dens-second-screen-is-earned-by-mastering-the-den-1000-960-2026-12-12-amends-d227s-hard-not-frame-exact-details-d205-d277). The fireball lies on the floor of `forest-copse` at x 7376.
- **`forest-fork-den`: built 2026-12-18** ([#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000), [D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278); a scripted picture, not played; accepted by the author without playing, 2026-12-18). 1280 px, the first screen unchanged with its ten falling stones (D300), the second the same crowd 640 px on without the horizontal bat and the middle spider, ten more stones, and its one coin (id 95) over the second platform of the second screen (x 1048, top y 96); the floor coin (id 63) is gone. **Escape: 10.17 to 10.98 % of 6,000 imprecise runs on four seeds** (aim about 10 %, inside D277's 7 to 13 %). The measure and the pins that moved are in D305 and on the card.

## Three empty caves

So that the player does not know beforehand and has to explore (the author, 2026-12-11). The healer's way back never counts them. None in `forest-1` and none before the first caves with a treasure
(the author: else players see no reason to go in). **Approved by the author, 2026-12-11**, with the four caves with a page; their places follow the order above.

| Cave | Its question | What is inside | Passed by |
| --- | --- | --- | --- |
| `forest-ruts-cave` (`forest-3`) | can you hold your hand? | bats 180, 400, 760, 960 out of step; puffballs 290 and 860; an empty ledge 1060-1120 @ 240 | under the bats without touching or striking a puffball |
| `forest-thicket-cave` (`forest-3`) | over or under? | brambles 200, 400, 780, 980; swarms 300 and 880 (y 200-290); leading stones 500 and 1100; an empty ledge 840-920 @ 240 | past the arms in their rest, under the swarm as it rises, stop once |
| `forest-combs-cave` (`forest-4`) | which way do I look? | spiders 220 and 860 on ledges @ 240, beetles 380, 820 and 1020, lance roots 300, 500 and 1120; an empty ledge 900-980 @ 176 | no stop longer than a root's calm; the ledges are the slower, safer way |

**`forest-ruts-cave` built, 2026-12-12** (its card has what changed): 66.6 % of imprecise tries get out (65.8 to 68.2 % over four seeds of 2000; `ForestRutsCaveTest` runs 1000 on each seed and holds the mean within 3 points of the aim, D277), aim 65 %,
by a scripted hero; since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) 45.05 % for an aim of 45 % (D300). The bats' ranges differ a little (box top 244 to 249) so that they are out of step and set the windows that make the share; the portal stands on two stacked
ledges over the entrance of `forest-ruts` for the reason the tumble's does ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); [built frame](references/soft-caves/built-ruts-cave.png).

**`forest-thicket-cave` built, 2026-12-12** (its card has what changed): 40.3 % of imprecise tries get out (39.45 to 41.45 % over four seeds of 2000; `ForestThicketCaveTest` runs 1000 on each seed and holds the mean within 3 points of the aim, D277), aim 40 %,
by a scripted hero; since [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) 41.0 % for the same aim (D300). A bramble must be rooted in a solid face, so each arm stands at a 16 x 32 px pillar the hero hops and the roots moved to tile columns; the swarms bob between y 251 and 284 so that the floor does not touch them; the arms are 48 px and the pairs are spread so that every place where the hero waits is 16 px clear of an arm and a swarm;
the empty ledge moved to x 608-704 so that no swarm flies through it. The portal stood on three stacked ledges over the entrance of `forest-thicket` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) until [#1278](https://github.com/jlogicgames/edgard_in_kimeria/issues/1278) moved it on to the rock over the trench (D351); [built frame](references/soft-caves/built-thicket-cave.png).

**`forest-combs-cave` built, 2026-12-13, reworked twice the same day** (its card has what changed): 30.15 % of imprecise tries get out (30.7, 29.4, 30.8 and 29.7 % on four seeds of 1000; `Forest4CombsCaveTest` holds the mean within 3 points of the aim 30 %, D277), by a scripted hero. "Which way do I look" is three stations of one pattern: a lip spider's silk column, a stationary beetle, and a comb of ten lance roots on one clock, about 19 px apart, that fills the floor from the stand to the far side of the last root, whose thrust the hero outruns from the moment it sinks. The spiders are three (one per station) and the shelves are guarded, so the ledges are not the safer way; the empty ledge lies over the third shelf. The comb (the author's decision of 2026-12-13) leaves no ground close to the root: a hero who baits the beetle, one who sets the spiders off first, one who hops the beetle and waits where he lands (every landing from 14 to 154 px past the take-off), one who runs through without waiting and one who waits on the shelf with every monster dead get out of 0.0, 0.0, 0.0, 0.0 and 34.1 % of their tries (the limit is 35 %). The playtest decides whether the thirty roots and the beetle drawn over the comb read well. The portal stands on three stacked ledges over the entrance of `forest-combs` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)).

## The treasure of the whole Forest

**The rule for coins (the author, 2026-12-11, newer than the plan's ten with six in caves):** about 75 % of the coins lie in the hell dens, and needing the dens for the elixir is
intended. A few coins may lie up high or on the way. The price stays six.

How hard: 1 is on the way, 2 needs care, 3 is a high ledge, 4 is a hell den. The player is told none of it (D260). "Step" is where the place comes from.

| Room | Step | Coins | Page | Else | Where | How hard |
| --- | --- | ---: | --- | --- | --- | ---: |
| `forest-1-mob`, `-route` | today | | | a fireball each | off the way | 2 |
| `forest-1-guard-cave` | 6 | | | a fireball | cave | 2 |
| `forest-1-deadfall` (second room) | today | | 1 | | a safe ledge | 1 |
| `forest-1-tree` | 3 | 1 | | | on the way | 1 |
| `forest-1-hive-cave` | 1008 | 1 | | | hard cave | 3 |
| `forest-1-tree-cave` | 1008 | 1 | | | hard cave | 3 |
| `forest-fissure` | today | | 2 | | a safe ledge | 1 |
| `forest-canopy` | 3 | 1 | | a fireball | high | 3 |
| `forest-burrow-cave` | 6 | | 3 | | cave | 2 |
| `forest-tumble-cave` | 6 | | 4 | | cave | 2 |
| `forest-verge-den` | 6 | 1 | | | hell den | 4 |
| `forest-weir-den` | 1008 | 1 | | | hell den | 4 |
| `forest-copse-den` | 3 | 1 | | (its fireball moves to the room `forest-copse`) | hell den | 4 |
| `forest-fork-den` | 3 | 1 | | | hell den | 4 |
| `forest-noose-den` | 6 | 1 | | | hell den | 4 |
| `forest-roots` | 5 | | | the Mushroom | a ledge | 3 |
| `forest-roots-cave` | 6 | | 5 | | cave | 2 |
| `forest-logs-den` | 6 | 1 | | | hell den | 4 |
| `forest-gorge` | 5 | | | the Bat | high | 3 |
| `forest-scar-den` | 6 | 1 | | | hell den | 4 |
| `forest-pale-cave` | 6 | | 6 | | cave | 2 |

**Coins: one a cave since 2026-12-18** ([D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278), [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008)). `forest-copse-den` and `forest-fork-den` keep one coin each, on their second screens (the three coins taken out lie in the three new caves, one each: `forest-1-hive-cave`, `forest-1-tree-cave`, `forest-weir-den`, all built). The Forest's maps hold eleven coins again (`forest-1` 3, `forest-2` 3, `forest-3` 2, `forest-4` 3), counted by `KimeriaGameRoomSaveTest` (the price plus five); the dens' growth was [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000).

| Sum | Coins |
| --- | ---: |
| On the way and up high | 2 |
| Caves with a page | 0 |
| Seven hell dens, one each (verge, weir, copse, fork, noose, logs, scar) | 7 of 11, 64 % |
| All, at a price of six | 11, five to spare |

- **The elixir asks for two of the seven dens** with all four coins outside the dens taken (`forest-1-tree`, `forest-1-hive-cave`, `forest-1-tree-cave`, `forest-canopy`), or six of the seven with none of them. The two caves of `forest-1` are hard caves, so the dens hold 64 % of the coins, under the 75 % of the rule above (D305, the author's choice).
- **No coin in a cave with a page** (the author, 2026-12-11).
- **One treasure a cave** (the author, 2026-12-11): a page in each of four caves, one coin in each of six hell dens, and nothing in the three empty caves. To keep it, proposed: the Mushroom lies on a ledge of the room
  `forest-roots`, as step 5's drafts have it, and the copse den's fireball in the room `forest-copse`.
- **The two dens of today keep one coin each** (D305); the three coins that left them lie in three new caves, so the price is met again, with those built.
- **Pages** go by the order they are met, so the page of `forest-fissure` becomes page 2 and the four caves hold 3 to 6. The book keeps found pages by their number, so an old save keeps its pages.

Where it meets the other steps, for the author:

1. **Step 4's drafts hold five high coins** (`forest-sieve`, `-swing`, `-perch`, `-cones`, `-thicket`) **and step 5's one** (`forest-gorge`). Kept, they make 14 coins, 8 of them outside the dens
   (the dens' share 43 %, and no den needed), so the table leaves them out.
2. **The healer's way back** (the author, 2026-12-11): it reaches as far back as makes sense, across levels. Worked out, for step 5
   ([#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)): it leads to the **last room from which the elixir can still be gathered**: going back room by room from the boss, the first
   where the Bat and the Mushroom are held or lie from there on, and the coins held with those lying from there on make six. A room stands for its cave too, and the offer after ten deaths uses the same rule.
   - With this table, coins held and the dens untaken: missing one to three stays in `forest-4`, four or five leads into `forest-3`, six to the last room of `forest-2`. Dens already emptied push it further.
   - **All gathered, the silver thread pulls him to the healer at once** (the author, 2026-12-11), on a return trip only. A thing lying in a room counts when taken; one from a cave when he has
     carried it out.
   - It needs each level's taken pickups kept, not only the present one's (D226), or a coin taken in `forest-3` would lie there again.

## Three new caves and the grown fork den (approved by the author and built on 2026-12-18, [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008), [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000))

**Status:** the author approved this draft on 2026-12-18 and it was built that day; the decision is [D305](DECISIONS.md#d305-one-coin-a-cave-1008-1000-960-2026-12-18-amends-d230-d278). The cards are `docs/rooms/forest-1-hive-cave.md`, `forest-1-tree-cave.md`, `forest-weir-den.md` and `forest-fork-den.md` (positions, times and measured shares there, not here). Nobody has played it; the author accepted the grown dens without playing them on 2026-12-18 ([#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000)). The text below is the approved draft; the places it gives were starting values, and the cards hold the built ones.

**Rule (the author, 2026-12-13): one coin a cave.** Three coins leave the forest-3 dens (two from `forest-copse-den`, one from `forest-fork-den`) and lie one each in three new caves. The Forest keeps its eleven coins and the price of six.

**Where they stand (the author, 2026-12-18, for the spread of 2026-12-13):** two in `forest-1`, one in `forest-2`; none more in `forest-3` or `forest-4`.

| Level | Rooms | Caves now | Caves after | Per room |
| --- | ---: | ---: | ---: | ---: |
| `forest-1` | 12 | 1 | 3 | 0.25 |
| `forest-2` | 14 | 2 | 3 | 0.21 |
| `forest-3` | 16 | 5 | 5 | 0.31 |
| `forest-4` | 18 | 6 | 6 | 0.33 |

**Kinds (the author, 2026-12-18):** hard caves in `forest-1`, a hell den in `forest-2`. The aim follows the ladder (the same kind is harder each time it comes again, and easier the earlier in the Forest it stands), measured as D277 asks (four seeds, ±2 points, ±3 accepted).

| Order | Host room, place in level | Cave | Kind | Width | Holds | Aim |
| ---: | --- | --- | --- | ---: | --- | ---: |
| 1 (as built) | `forest-1-guard`, 10 of 12 | the ride | simple | 640 | a fireball | 65 % |
| new | `forest-1-hive`, 11 of 12 | `forest-1-hive-cave`: the swarm's lane; where do I stand? | hard | 640 | a coin | 55 % |
| new | `forest-1-tree`, 12 of 12 | `forest-1-tree-cave`: the arms; when do I step? | hard | 640 | a coin | 50 % |
| new | `forest-weir`, 8 of 14 | `forest-weir-den`: the narrows; can I wait? | hell | 960 | a coin | 20 % |

`forest-weir-den` is the first hell den of the game, so it is the mildest (20 %; the jaws, 15 %, come after it, 14 of 14). Two hell dens still never follow each other: the snails' stair (hard, 11 of 14) stands between it and the jaws. **The first cave of the game stays the guard cave, a simple one (the author, 2026-12-18):** no new cave stands in a room before `forest-1-guard` (10 of 12), so both new caves of `forest-1` stand after it, in the last two rooms. The ladder runs simple 65 %, hard 55 %, hard 50 %. `forest-1-tree` is the level's reward room; its cave is only a portal in a calm room, optional and never on the route, and the room itself keeps nothing that can kill. If you would rather keep the reward room bare, the second cave moves to `forest-2` (one in `forest-1`, two in `forest-2`).

**Elements (D205: a cave's crowd is known monsters; each uses only what is met by its host room):**

- `forest-1-hive-cave`: the swarms and bats of the guard cave, a snail, a beetle and thorn tufts; two stones; the coin on a ledge over a swarm's lane that the hero reaches between two rises; the exit at the right wall.
- `forest-1-tree-cave`: red mobs and a spider on the floor, thorn roots and tufts, a bat, a mosquito swarm that rises and sinks over the way between the stones (added at the author's request, 2026-12-18), two falling stones that strike ahead, one bramble arm over a ledge with the coin (x 560-624 @240); the exit at the right wall.
- `forest-weir-den`: the jaws' kind of row, shorter: three rows of leg-holds between swarms and bats, a low swarm along the floor that a falling stone punishes, a lance root pair to wait out, a coin on a ledge reached while the second stone is drawn.

The cards (`docs/rooms/<cave>.md`, with positions and the measured share) were written from these lines on approval; every place above was a starting value.

**Portals:** each host gets the cave's portal on a stack of one-way ledges over its entrance (64 px apart, D167), as the tumble, ruts and thicket caves have; each host's route test and card are re-pinned, and none of its required routes touches the stack. (The stack of `forest-weir` is gone since [#1271](https://github.com/jlogicgames/edgard_in_kimeria/issues/1271): its portal lies in a burrow under the bump after the stone; that of `forest-thicket` since [#1278](https://github.com/jlogicgames/edgard_in_kimeria/issues/1278): its portal stands on the rock over the trench, D351.)

**The dens after it:** `forest-copse-den` keeps its last coin (id 57, x 1228) and gives up ids 37 and 39; `forest-fork-den` is grown to 1280 px and keeps one coin, on its second screen, giving up the one under the second platform (id 63).

**`forest-fork-den` grown to 1280 px (D261, [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000)):** the first screen unchanged, the second the same crowd 640 px on, the kept coin on a ledge over the second screen's second platform (x 1048 @96, as P4 stands on the first), the aim about 10 % (7 to 13 %, D277). The copse den's first screen already lets 9.9 % through alone; the fork den's first screen let 9.75 % through, so its second screen had to cost no start. **As built (D305):** the second screen is the first screen's crowd 640 px on, minus the horizontal bat and the spider of the middle platform (an exact copy let 4 to 5 % of the imprecise heroes out, under the band); it does not have lower bats or moving beetles. Measured 10.27 to 10.98 % on four seeds.

**Checks the builders ran (names only; results are in D305 and on the cards):** `DenCoinsTest`, `ForkDenEscapeTest`, `ForkDenRoute`, `DenFallingStonesTest`, `CaveFlyersTest`, `RoomCardsTest`, `CaveSideRoomTest`, `BlindRunnerTest`, `RoomRulesTest`, `LevelFindsTest`, `KimeriaGameRoomSaveTest`, `validateParallax`, `validateContrast`, `check_tiled_links.py`, `./gradlew :core:check`. A save that holds a moved coin keeps it (the builder reads how coins are saved first and pins it in `KimeriaGameRoomSaveTest`).

## The first tall cave: `forest-burrow-cave` entered at its top ([#981](https://github.com/jlogicgames/edgard_in_kimeria/issues/981), draft of 2026-12-18)

For the author's approval, then for the build. It carries the first box of #981; the new D-number comes with the build. Every number is a starting value that the build measures and the card then pins.

**What the author decided on 2026-12-11:** no tall forest room; caves grow taller by level in the steps of their width (D261: 368 px in `forest-1`, one and a half screens in `forest-2`, two in `forest-3` and `forest-4`, each an upper limit); a cave may be entered at its bottom (as today) or at its top, on a ledge; its crowd grows with its height; its ceiling may step down, with falling stones hung from the low parts.

**Which cave: `forest-burrow-cave` (`forest-2`, the snails' stair).** It already is a climb (six ledges, the page on the last), so height costs it the least, and its page is a treasure worth a longer way. Its host `forest-burrow` and its portal do not change (one portal for all, D260); only what lies behind the portal does. The other `forest-2` caves, `forest-weir-den` and `forest-verge-den`, are flat dens and stay as built. The caves of `forest-1`, `forest-3` and `forest-4` stay as built too: the height limit is an upper limit, and each later tall cave is a card of its own.

**Size:** 960 x 544 px (34 rows). One and a half screens is 552 px; the 16 px grid takes it down to 544. The camera sees 360 px, so it travels 184 px up and down (a forest room: 8). Floor top y 480; ceiling 48 px thick at the top, as every cave (D209).

**Where the hero enters: at the top.** The portal puts him on a ledge at the top left (`RoomStart` x 32, one-way ledge x 16-80 @ 144, 96 px under the ceiling), never in the air over a pit. The violet return portal (after 15 deaths in a row, D260) stands on the same ledge at x 16-24, as it stands beside the start today; no monster within 96 px of either.

**The route: down the left, along the floor, up the right, drop to the exit.**

1. *Down:* two more one-way ledges, x 128-192 @ 240 and x 240-304 @ 336, then the floor, 144 px lower. He may hop down them or fall past them; the way down is the way in, and the crowd of it is bats and swarms in the gaps, with falling stones hung from the ceiling over the ledges.
2. *Along the floor:* the snails of today (two on the floor, now between x 520 and 700) and the rock step; this is the cave as it is built, its floor 176 px lower.
3. *Up:* four ledges of 64 px, 64 px apart in height, x 352-416 @ 416, 508-572 @ 352, 664-728 @ 288, 820-884 @ 224, the third snail on the second of them.
4. *The treasure:* page 3 on the last ledge (x 852, map y 224, top y 208), as today it is the top of the stair.
5. *Out:* the exit portal stays on the floor against the right wall (x 928-944, y 432-480), 256 px below the page: he drops from the page ledge to it, and the camera follows him down. D26: nothing one-shot closes the way out.

**The ceiling steps down** over the climb, from y 48 to y 96, x 480-720 (the ceiling is a 48 px block, the step a second block 48 px thick under it). Falling stones hang from the step (D194: the lip's top y 96, the stone drops from there) over the climb's second and third ledges. D167: every ledge under the step stands at least 48 px under it (the nearest, the third, at @ 288, 192 px), so no passage narrows.

**The crowd grows with the height, but the first tall cave is milder than the flat one** (the author, 2026-12-18): the cave today has 7 bats, 7 swarms, 6 stones and 3 snails; the tall one gets about 8 bats, 8 swarms, 7 stones and 3 snails, in the way of the cave today (flyers over the jumps, snails to stop for), and its aim is **about 55 %** of imprecise tries out, against the flat cave's 50 % (D277: met within 2 points, 3 still accepted), measured by the cave's own test, the learned route about 15 to 20 s. A later tall cave may be harder.

**What the code has to do** (the other boxes of #981; the card does not promise them, the build measures them): the camera already follows the hero vertically in every room (D154) and is clamped to the room, so a taller cave should need no new camera, but the build must show it in a test, and that the parallax and the one-screen assumptions of the forest rooms are untouched (a cave has no parallax layer, D209); `check_tiled_links.py` gets a height limit by level beside `side_room_width`; `tools/cave_rooms.py` covers the whole height with rock and the stepped ceiling; `RoomChecks` and the room save are checked for a height other than 368.

**Approved by the author, 2026-12-18:** grow `forest-burrow-cave` itself; the page on top of the climb, with the drop to the exit; the crowd milder than the +50 % first drawn.
