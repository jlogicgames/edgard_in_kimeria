# Forest plan

The room-by-room plan of the longer Forest
([D219](DECISIONS.md#d219-the-forest-is-five-levels-that-grow-longer-and-harder-2026-12-11-amends-d3-d6-d8-d105-d199-d205-d218),
[D220](DECISIONS.md#d220-a-blind-run-fails-colliding-opposites-striking-ahead-and-the-knot-2026-12-11-details-d219),
[D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219)). **Approved by the author, 2026-12-11.** Times of new rooms are estimates and change
when a room is built and measured. [ROOM_CARDS.md](ROOM_CARDS.md) records
the shipped rooms and nothing else: a room of this plan gets its card there when its map is built.

How to read the tables: rooms stand in play order; **today** is a shipped room (its name stays), **new** is a working name. A **knot** is a spot where floor
and air are both dangerous and only a short window lets the hero through (D220). **Time** is a clean run, then in brackets the slowest start: an estimate for
a new room, the measured time for a shipped one before its new knot. **New (D72)** says what the room introduces, develops or combines. The stone that
strikes ahead is written *leading stone*.

## The Forest at a glance

| Level | Rooms | Of them new | Knots a room | Clean run, whole level | New here |
| --- | ---: | ---: | ---: | ---: | --- |
| `forest-0` | 6 | 0 | none | about 43 s | unchanged |
| `forest-1` | 12 | 0 | 0 to 1 | about 114 s | order unchanged; four rooms changed against blind running (#946), ten grown by 3 to 4 s each with jumps (#973) |
| `forest-2` | 14 | 7 | 1 | about 2 min | leading stone; the first soft cave |
| `forest-3` | 16 | 12 | 2 | about 3 min 45 s | magpie, hedgehog, trunk, wolf; a soft cave and both hard dens |
| `forest-4` | 18 and the boss | 18 | 3 | about 5 min | owl, snare, bramble chase; two soft caves and two hard dens; healer and boss |

A clean run of all of it is about 12 minutes, three times today's. 37 new rooms; new caves: four soft ones and, in `forest-4`, two hard dens. The Forest grows from 29 rooms and the boss to 66 and the boss.
It is the shortest stage: the Swamp, the Steppe and the Fortress have five, six and seven levels (D219).

Built so far (2026-12-11; `forest-3` reworked to the jump and shape rules on 2026-12-12, [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), the times of its table are the reworked ones): `forest-3` holds all sixteen rooms of its table (today's four reworked, and nest, perch, burr, quill, tumble, ruts, cones, teeth, chimes, wolfrun, thicket and brow of [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954), measured), the two dens and, until `forest-4` is built ([#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)), the healer, the
boss and the Bat; `forest-2` has all fourteen rooms of its table ([#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952), the times of the new ones are measured), without the soft cave ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960); [D243](DECISIONS.md#d243-forest-3-opens-with-the-wolf-rooms-953-2026-12-11-details-d219-amends-d206)).

## forest-1: which rooms changed

Order and number stay. Four rooms let a blind run through too often (the limit is 20 of 100) and were changed in
[#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946), D229; passes are `BlindRunnerTest`'s, before and after. Their cards and times:
[ROOM_CARDS.md](ROOM_CARDS.md).

| Room | Blind passes | What was built |
| --- | ---: | --- |
| `forest-1-mob` | 57 to 18 | a pit before the stump, which moved right; the room lost one fire flower |
| `forest-1-escalators` | 57 to 19 | a pit |
| `forest-1-deadfall` | 33 to 10 | a pit |
| `forest-1-spider` | 26 to 16 | a rock behind the loose stone |

[#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) then made ten of the twelve rooms ask for jumps (D271) and
grow (the lever room and the reward tree stay as they were). Mastered route, before and after, in seconds, with the required
jumps: mob 5.2 to 8.2 (5), deadfall 4.6 to 8.2 (5), escalators 4.9 to 8.7 (6), traps 4.9 to 8.6 (5), spider 9.1 to 12.3 (7),
bramble 9.0 to 11.3 (7), climb 10.1 to 12.5 (7), route 10.7 to 13.3 (5), guard 5.0 to 8.8 (4, a pit bat on the leap), hive 7.9 to 10.7 (6); the whole
level grows by about 31 s. The shapes follow D272. No human has played them yet: they were checked with a scripted hero and the
blind runner (every room at most 11 passes of 100).

## forest-2: 14 rooms, one knot each

| # | Room | Role | Threats | Knot | Ground | Time | New (D72) | Side room, finds |
| ---: | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `forest-entry` (today) | variation | YellowMob, Bat, leg-hold | a second leg-hold on the lip of the last pit, the Bat crossing at jump height | stair, two pits, a 48 px terrace at the exit | 5.5 s (6) | introduces YellowMob, leg-hold | no coin (D230) |
| 2 | `forest-walls` (today) | variation | YellowMob, RedMob | a Bat across the leap to the second wall: wait on the top branch | climb, two walls | 6.9 s (8.7) | develops the branch climb | the Bat ingredient leaves |
| 3 | `forest-fissure` (today) | variation | two lance roots, beetle | the root lances through the branch, the beetle waits above | climb to a ledge, two 32 px blocks before the first root | 7.2 s (9.4) | introduces the lance root | page 3 on the way |
| 4 | `forest-scree` (new) | variation | leading stone, thorn root, YellowMob | a leading stone, then a log that crumbles: stop, and then do not | first bumps of 16 px | 9.5 s (10) | develops the falling stone: it strikes ahead | |
| 5 | `forest-roost` (today) | variation | thorn root, flying beetle, stone | the beetle dives, and its stone becomes a leading one | flat, one ledge | 5.5 s (7) | introduces the flying beetle | |
| 6 | `forest-ditch` (new) | combination | leg-hold, Bat, snail | a leg-hold between two pits, the gob coming along the floor | two short pits, one of 80 px | 8.4 s (10.5) | combines leg-hold + snail: no standing still for the jaws | |
| 7 | `forest-hollow` (today) | variation | two swarms, thorn root, thorn tuft | the second swarm sinks over a second root; the leap over both lands on a step with a thorn tuft before the exit | flat, two steps at the exit | 13.5 s (13.6) | introduces the swarm | |
| 8 | `forest-weir` (new) | combination | leading stone, swarm, RedMob | **stone, then swarm**: stop for one, go for the other | a step up, a step down, two steps at the exit, the RedMob on the first | 8.4 s (11.9) | combines leading stone + swarm | |
| 9 | `forest-canopy` (today, earlier) | challenge | RedMob, false fungus, vine, root, stone | a leading stone beside the exploding root | platforms over a drop, a hurdle block at the start | 8.6 s (9.6) | introduces the vine, the false fungus | page 5 leaves; one coin high over the vine (D230) |
| 10 | `forest-sieve` (new) | combination | thorn root, swarm, beetle | **pit, stake and swarm** in one jump | a 48 px start terrace that steps down to the first pit, two pits with a stake past the lip | 7.3 s (12) | combines proximity thorn + swarm over a pit | |
| 11 | `forest-burrow` (new) | variation | deadfall, beetle, snail, YellowMob | a jump over the trip vine comes down on the beetle, running on meets the log | a bank of 32 px, a pit, two steps with a YellowMob on the first | 13.1 s (13.9) | introduces the side-room portal | **soft cave**: page 2, a coin |
| 12 | `forest-gate` (today) | variation | RedMob, leg-hold | a leading stone over the snapped leg-hold | a 16 px start step, blocks, a 48 px terrace | 7.5 s (8.0) | introduces the lever portal | |
| 13 | `forest-swing` (new) | combination | vine, hive, running platform | a platform that carries him under the vine, to an islet under the hive | a 48 px start terrace that steps down to where the platform is boarded, a wide pit | 8.0 s (15.7) | combines vine + running platform | |
| 14 | `forest-verge` (new) | challenge | leading stone, lance root, YellowMob, swarm | the root's clock, a leading stone at its foot, a swarm behind | two pits, a step, two steps in the entrance | 10.7 s (14.3) | combines lance root + leading stone | |

## forest-3: 16 rooms, two knots each

| # | Room | Role | Threats | Knots | Ground | Time | New (D72) | Side room, finds |
| ---: | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `forest-nest` (new) | variation | **magpie**, thorn roots, snail | a cone on a pit's lip; a cone over a snail's line | pits of 48 px | 15.6 s (15.6) | **introduces the magpie**: pocket at the entrance, out of its sight | |
| 2 | `forest-glade` (today) | variation | wolf, two thorn roots, leading stone | the wolf's lunge by a stake; a leading stone where it died | a trunk, a branch | 10.8 s (16.4) | introduces the wolf | |
| 3 | `forest-perch` (new) | combination | magpie, crumbling logs, Bat | a cone over the logs: stop, but the log will not hold; a Bat in the next jump | logs over a pit | 12.2 s (14.0) | combines magpie + crumbling support | |
| 4 | `forest-burr` (new) | variation | **hedgehog**, puffball, leading stone | the hedgehog in a tunnel under the spores; a stone at the tunnel's far mouth, a hedgehog past it | a step, a 48 px tunnel | 13.6 s (18.1) | **introduces the hedgehog**: pocket on a step | |
| 5 | `forest-ridge` (today) | variation | wolf on mounds, tuft, roots, magpie | the wolf in the trench; a magpie over the last two thorns | two mounds, a trench | 10.0 s (15.3) | develops the wolf | |
| 6 | `forest-quill` (new) | combination | hedgehog, swarm, beetle | rolled up below, a swarm above: neither over nor through; the same with a beetle behind | flat, low bank | 13.3 s (13.3) | combines hedgehog + swarm | |
| 7 | `forest-tumble` (new) | variation | **trunk**, thorn root, Bat | a thorn root behind the first bump; a second trunk with a Bat over the hollow | bumps, hollows | 15.8 s (18.6) | **introduces the trunk**: pocket is the hollow | **soft cave**: page 4, a coin |
| 8 | `forest-copse` (today) | combination | all it has today | the flying beetle over the first lance root (as today); a leading stone by the second | a pit and a step | 17.3 s (19.4) | combines flying beetle + lance root | **hard den** (today): fireball, a coin |
| 9 | `forest-ruts` (new) | combination | trunk, puffball, lance root | two hollows, spores in the near one; a hollow with a lance root | three hollows | 14.3 s (17.6) | combines trunk + puffball, trunk + lance root: the right hollow, the right moment | |
| 10 | `forest-cones` (new) | combination | magpie, deadfall, spider | the trip vine under the magpie; a spider where he stops | a ledge over a trench | 14.5 s (14.5) | combines magpie + spider: one says stop, one says never | |
| 11 | `forest-teeth` (new) | challenge | leg-holds, Bats, leading stones | jaws between pits, twice, each with something over it | five short pits | 15.0 s (18.3) | combines leg-hold + leading stone: the shut jaws are the place to stand | |
| 12 | `forest-fork` (today) | challenge | all it has today | snail and stake (as today); a magpie over the lance root | its flat floor gets pits | 16.5 s (19.0) | combines magpie + lance root | **hard den** (today): a fireball, a coin; the Mushroom leaves |
| 13 | `forest-chimes` (new) | combination | hive, trunk, Bat | the hollow lies under a hive; a swarm upright in the next | hollows, a bank | 13.4 s (18.5) | combines trunk + hive | |
| 14 | `forest-wolfrun` (new) | combination | wolf, magpie, leading stone | the wolf makes him run, the magpie punishes it; a perch that crumbles | ledges | 13.2 s (16.2) | combines wolf + magpie | |
| 15 | `forest-thicket` (new) | combination | bramble, hedgehog, lift | a hedgehog in the bramble's lane; a lift that stops under the arm | a ladder, a shelf | 11.7 s (18.1) | combines bramble + hedgehog | |
| 16 | `forest-brow` (new) | challenge | magpie, trunk, hedgehog | a trunk under a magpie; a hedgehog in the only hollow | bumps and hollows | 17.2 s (17.2) | combines the level's three | |

## forest-4: 18 rooms, three knots each, then the healer and the boss

The room drafts and the move of the healer and the boss are in [FOREST4_ROOM_DRAFTS.md](FOREST4_ROOM_DRAFTS.md), approved by the author on 2026-12-11; where they
differ from this table, the drafts win. The owl, the snare and the bramble chase are built (D250 to D252); the rooms are [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958).

| # | Room | Role | Threats | Knots | Ground | Time | New (D72) | Side room, finds |
| ---: | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `forest-hush` (new) | variation | **owl**, stones, thorn roots | the owl over a pit; over a stake; over a low bank that hides him | pits, a bank | 14 s (17) | **introduces the owl**: pocket out of its sight | |
| 2 | `forest-eaves` (new) | combination | owl, crumbling logs, Bat | three logs under the owl: each holds half a second, the owl looks for more | logs over a drop | 14 s (18) | combines owl + crumbling support | |
| 3 | `forest-noose` (new) | variation | **snare**, hive, leg-hold | a snare under a hive; between two leg-holds; under a Bat | steps | 14 s (17) | **introduces the snare**: first on safe floor | |
| 4 | `forest-pebble` (new) | combination | owl, plain and leading stones | stop for the owl, and the stone falls on the one who stands; then the other way round | bumps | 14 s (17) | combines owl + falling stone | |
| 5 | `forest-roots` (new) | combination | lance roots, owl, beetle | two roots out of step under the owl; a beetle in the gap | hollows | 15 s (19) | combines owl + lance root | **soft cave**: page 5; the Mushroom on a ledge |
| 6 | `forest-midges` (new) | combination | snare, swarms, snail | a swarm rising through the place he hangs in; a gob under it | a trench | 15 s (19) | combines snare + swarm | |
| 7 | `forest-gorge` (new) | challenge | magpie, vine, running platforms | a cone on the platform; a vine at its end; a Bat at the landing | one wide gorge | 15 s (19) | combines magpie + running platform | the Bat on a ledge |
| 8 | `forest-warren` (new) | combination | hedgehog, flying beetle, leg-hold | the tunnel's far mouth under a dive; jaws at its near mouth | tunnels | 15 s (18) | combines hedgehog + flying beetle | |
| 9 | `forest-pack` (new) | combination | wolf, snare, leading stone | a wolf that sees him hang; a perch under a stone | ledges, a trench | 15 s (18) | combines wolf + snare | |
| 10 | `forest-logs` (new) | combination | trunks, snare, thorn root | a snare on the hollow's lip; two trunks, one after the other | bumps, hollows | 15 s (17) | combines trunk + snare | **hard den**: a coin |
| 11 | `forest-hook` (new) | combination | owl, snare, puffball | hang still or cut? the owl decides, the spores do not wait | a bank | 15 s (19) | combines owl + snare | |
| 12 | `forest-combs` (new) | challenge | hives, lift, spider | a lift through two hives, a spider on the shelf | a shaft, a shelf | 16 s (20) | combines hive + lift | |
| 13 | `forest-scar` (new) | combination | owl, trunk, magpie | the hollow hides him from the trunk **and** the owl: get in before the eyes open | deep ruts | 15 s (19) | combines owl + trunk | **hard den**: a coin |
| 14 | `forest-spines` (new) | combination | hedgehogs, swarm, magpie | two hedgehogs out of step; a swarm above; a cone on the way out | a tunnel, pits | 16 s (20) | combines hedgehog + magpie | |
| 15 | `forest-pale` (new) | combination | brambles, lance root, crumbling logs | two arms and a log between them | shelves over a drop | 16 s (20) | combines bramble + crumbling support | **soft cave**: page 6 |
| 16 | `forest-watch` (new) | challenge | two owls, hive, leading stone | their eyes open in turn; a bank hides him from one at a time | banks, pits | 16 s (20) | develops the owl: two of them | |
| 17 | `forest-wake` (new) | challenge | owl, snare, trunk, hedgehog | the level's threats, one knot each | everything | 16 s (20) | combines owl + snare + trunk | |
| 18 | `forest-flight` (new) | challenge | **bramble chase**, leading stones, trunk, hedgehog | a leading stone; a hollow and a trunk; a tunnel: all with the thorns coming | bumps, pits, a tunnel | 15 s (15) | **introduces the bramble chase**: pocket before its start line | the healer opens at its exit |
| 19 | `forest-boss` (today) | boss | the guardian | not judged | as today | 29 s | introduces the boss | |

Rooms 12 and 14 to 17 stand at the ceiling on their slowest start: they are cut, not excused, when they measure over 20 s.

## Where each threat is first met

| Threat | Room | The safe pocket (D105) |
| --- | --- | --- |
| leading stone | `forest-2`, `forest-scree` | short of its zone, with the shards in view: it falls when he steps in and back, in front of him |
| magpie | `forest-3`, `forest-nest` | the entrance, beyond the 224 px it sees: it plays with its cone |
| hedgehog | `forest-3`, `forest-burr` | a step 32 px up: it hears him, rolls up and unrolls below |
| rolling trunk | `forest-3`, `forest-tumble` | the hollow: the trunk rolls over him |
| owl | `forest-4`, `forest-hush` | just out of its 256 px, its eyes opening and shutting in view |
| snare | `forest-4`, `forest-noose` | the loop on safe floor: caught, he only hangs |
| bramble chase | `forest-4`, `forest-flight` | before the start line: the wall heaves and does not come |

## Coins, ingredients and pages

The caves and every place are set in the [cave drafts](FOREST_CAVES_DRAFTS.md) ([D230](DECISIONS.md#d230-three-forest-coins-in-four-lie-in-the-hell-dens-2026-12-11-amends-d219), D260, D261; approved by the author, 2026-12-11);
where a room's row above names another cave or treasure, the drafts hold.

| What | On the way or high up | In caves |
| --- | --- | --- |
| Coins: eight, price six | two: `forest-1-tree`, `forest-canopy` | six, one in each hell den |
| Pages: six | two: page 1 in `forest-1-deadfall`, page 2 in `forest-fissure` | four: pages 3 to 6, in `forest-burrow`, `forest-tumble`, `forest-roots`, `forest-pale` |
| Ingredients | the Bat on a ledge of `forest-gorge`, the Mushroom on a ledge of `forest-roots` | |

One cave of the fourteen holds a fireball and three hold nothing. The elixir asks for four of the six hell dens at least.
The four pages that leave `forest-1-spider`, `forest-1-hive`, `forest-canopy` and `forest-hollow` free their ledges. The pages keep the order of the tale.

**Why both ingredients lie in `forest-4` (the author, 2026-12-11).** In their rooms of today the Bat would end up in `forest-2` and the Mushroom in `forest-3`,
while the healer, at the end of `forest-4`, would send a player back only within `forest-4`: whoever missed either could never get the elixir in that run. The way back
now reaches across levels ([the drafts](FOREST4_ROOM_DRAFTS.md#the-healer-the-ingredients-and-the-boss-959)); both ingredients still lie in `forest-4`.

## Where the plan meets older rules

Each line: the clash, then what was decided on 2026-12-11, or a recommendation that stays open for the step that builds it.

1. **The way back from the healer (D6).** A collection return goes to the first room of the level: in `forest-4` that is 18 rooms, about 5 minutes, the chase
   included. **Decided:** the return leads to the room where the nearest missing thing lies. **Refined (the author, 2026-12-11):** it reaches across levels, to the last
   room before the boss from which the elixir can still be gathered ([the drafts](FOREST4_ROOM_DRAFTS.md#the-healer-the-ingredients-and-the-boss-959), [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959)).
2. **Continue (D6, D8).** Coins and ingredients are forgotten when the game is closed. Over five levels that would cost the elixir to anyone who plays on two
   evenings. **Built:** the game saves on entering each room and keeps them, with the pages ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)).
3. **Surplus coins (GAME_DESIGN, economy; D18).** "Full collection should not create enough surplus" was the direction. The author's ten for six replaces it
   for the Forest. *Recommendation:* the four left over buy nothing for now ([#137](https://github.com/jlogicgames/edgard_in_kimeria/issues/137)).
4. **Pages in caves (D199).** A page lies on a safe ledge with nothing lethal within 96 px; a cave is the opposite. *Recommendation:* the rule stays for the
   two pages on the way; a cave page follows the cave's own rule, kept when carried out through the portal (D205).
5. **What a soft cave looks like from outside (D71, D205).** Red with a halo meant "hard to leave". **Decided:** every cave has the same red portal (D260; a blue one was
   decided first and dropped). The first one, in `forest-burrow`, then introduces the side-room portal instead of `forest-copse`.
6. **Caves skip the density and novelty rules because they are late (D205).** `forest-burrow` is room 11 of `forest-2`, hardly late. *Recommendation:* keep the
   exemption: the cave is optional and its crowd is known monsters. No cave in `forest-1`.
7. **The 15 s split (D105).** `forest-4` rooms replay for 14 to 20 s. Decided by the 20 s (D219); it binds `forest-0` to `forest-2` still.
8. **Short rooms are not padded (D218).** `forest-entry`, `forest-walls`, `forest-roost` and `forest-gate` run 5 to 6.5 s, under the level's 7 to 11.
   *Recommendation:* they get their knot and whatever time it brings; the band is a guide.
9. **Two rooms over their level's band.** `forest-copse` (17.3 s, 19.4 at the slowest) and `forest-fork` (16.5 s, 19.4) pass the 10 to 15 s of `forest-3`, and
   `forest-copse` has 0.6 s left for its second knot. *Recommendation:* keep both, as the long rooms of the level; the copse's knot replaces a beat.
10. **No slopes.** The engine has only blocks of 16 px. A bump is steps; the trunk hops down them.
11. **No leaves over falling things (D113).** A room with a falling stone takes no canopy in the foreground, and most new rooms have one or a magpie.
    *Recommendation:* keep the rule (the player must see the stone) and let the middle of those rooms stay open, as D153 allows.
12. **Wind in long rooms (D163).** `WindTest` holds every room but the copse to a gust at most every 12 s. Rooms over about 1850 px break it. *Recommendation:*
    no new room is wider than that; 14 to 20 s come from waits and climbs, not from length.
13. **First learning about 60 s (D19) and 4 to 5 hours for the game (D218).** Rooms of three knots will take longer to learn than 60 s. Neither figure has been
    measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
14. **Moving the wolf moves its lessons.** Nothing in `forest-2` may use the wolf or a side room before its new place; the order above keeps to it.
