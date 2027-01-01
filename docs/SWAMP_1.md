# swamp-1: contents of the first Swamp level

**Status (2027-01-01).** The direction is the author's (2026-12-28 to 2026-12-31): the ground, the five monsters, the five traps, the fern flower lit by the fairy, and what each of the 12 rooms introduces.
Played and accepted: the four trial rooms of the ground alone (2026-12-29). Accepted from their trial rooms (2026-12-31): the frog and the leech. Every other number is a proposal until its room is
played, and each room card is approved before its map. Played by the author on desktop (2026-12-31): rooms 1 to 3, "I played, I like everything" (translated); their difficulty stays. Room 4, with its sounds: played and accepted on 2027-01-01. The build is tracked in [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267), the mire in [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782).

**Trial rooms:** six rooms on Forest art, a test fixture in `core/src/test/resources/tiles/swamp-trial`: the frog, the leech, then the ground alone (mire, hummocks, crust, all together; the author
played these four on 2026-12-29 and accepted them). Play them with `./gradlew :lwjgl3:runSwampTrial` and choose Continue; the save of that run is its own. `SwampTrialTest` holds the numbers and a way through each room.

Difficulty: about `forest-3` (author): after the peak of `forest-4` the new world begins lower, and climbs again ([D347](DECISIONS.md#d347-difficulty-rises-and-falls-back-after-a-peak-781-2026-12-31-amends-d105)). Every monster and trap kills in one hit, as in the Forest. The hero learns no new button.

## The ground

| Thing | Rule | First values |
| --- | --- | --- |
| Black water | The Swamp's pit, and it drowns him at its surface: it stops his fall, he comes up once and it closes over him. No key frees him, which is how it differs from the mire | takes him with his feet 4 px under; gone after 0.5 s; see "Drowning card" |
| Mire | Pulls all the time, walking or standing. A jump pulls the hero out and he lands on its surface again; with his head under he dies | run 64 px/s (half), sinks 16 px/s, drowns at 28 px, his height: 1.75 s. The jump rises 24 px at the surface; deeper than 24 px it no longer frees him |
| Crust | A dry skin over black water. It breaks piece by piece behind the hero: he crosses at a run without a stop; if he stands, it breaks under him and he falls into the black water and drowns. It holds one crossing | each piece 16 px, breaks 0.3 s after the first touch (0.12 s to run over one); a quiet crack at the touch, `crust_crack`; a dull wet break, `crust_break`, with crumbs of straw and peat |
| Hummock | A peat post that stands in the black water. It sinks under whoever stands on it and comes up when empty; once it is under, the black water has him | 48 px wide, top 32 px over the water, sinks 24 px/s (1.3 s), rises 12 px/s |

**The mire is heard and seen** (#782, `MireCues`): drops of it fly as the hero's feet go in and as he jumps out; on the way down it gulps at 8 px (0.5 s), gurgles quicker and higher at 16 px (1.0 s: half a second
is left to jump) and bubbles down at 24 px, when it is too late, with a few bubbles on the surface each time. Each sounds once until he is out of it. The sounds: [SOUND_DIRECTION.md](SOUND_DIRECTION.md), "The Swamp's mire".

### Drowning card

Asked for by the author on 2027-01-01 ("not realistic at all", translated) and built the same day ([D359](DECISIONS.md#d359-the-swamps-black-water-drowns-the-hero-at-its-surface-1267-2027-01-01-amends-d3-d81-and-d338-for-the-swamp)). The author accepted how he drowns the same day; the sound `water_drown` is not yet heard by them ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).
Before it he fell through the surface at full speed in the pose of any fall, sword in hand, cut off flat at the line: no splash, no slowing, no sound but the blow's, and the room was back before the eye could tell what had killed him.

| Item | Value |
| --- | --- |
| Ways in | every one is the same: a short jump, a hummock that went under, the crust, a plank of the footbridge, a step off the log. The water asks, not the thing he fell from (`world.BlackWater`) |
| Caught | his feet are 4 px under the surface and his middle is over the water. He is dead in that frame; nothing he presses matters |
| 0 to 0.10 s | the water takes his speed: in up to the eyes (26 px), both arms flung up, two heavy sheets of water at his sides; his way along the water is braked too, and no bank is crossed |
| to 0.26 s | he comes up to the chest (17 px), one hand reaching, the other slapping the water |
| to 0.50 s | he goes down, the reaching hand last (46 px); nothing of him is seen |
| After | rings run out from the place and bubbles stand on it, under the usual death fade, which begins at 0.45 s |
| Cost | from the surface to control 0.98 to 1.03 s, as a blow's 0.97 s; before, 0.58 to 0.78 s. To the rebuilt room 0.72 to 0.77 s; before, 0.18 to 0.38 s |
| Not there | no slow motion, no pull of the silver thread (he lands at the start with it slack, as after a pit), no `hit`; the fifth death in a room still opens the child's page, once he is going under |
| Hummock | the post that went under with him stays under while he drowns |
| Sound | `water_drown`, one low blow of a body into water and bubbles that sink, in place of `hit` |
| A surface that moves | every depth is measured from where the surface is in that frame |
| Art | hero row `drown`, 3 frames without the sword; `trap-bog-splash` 48×28 × 4, `trap-bog-rings` 64×4 × 6, hand-typed grids |
| Tests | `BlackWaterTest`, `KimeriaGameDeathTimingTest` (the times), `LethalZonesTest` (the F1 view) |

**Old quicksand.** `CollisionBlock.quickSand` and the sink branch of `CollideBody` are reused for the mire and take its values. What the mire does not use is deleted in the same change, not
kept beside it: the old run and jump factor, the old sink speed and the tests of the old numbers.

## Monsters

Five, and no more in this level (the author, 2026-12-31).

| Monster | Behaviour | Source |
| --- | --- | --- |
| Drowned man | walks, winds up, strikes | `RedMob`, new look |
| Slime | walks; stomped | `YellowMob`, new look |
| Mosquito swarm | flies its line, the sword does not kill it; over the crust it breaks the hero's run | `MosquitoSwarm`, as it is |
| Frog | leaps along an authored route, hummocks included (they sink under it too); on landing it may open its mouth and lash its tongue along a straight line. The tongue can be jumped or cut; cut, the frog sits stunned and open | route from `Spider`, line and cut from `Snail` |
| Leech | crawls round and round a hummock, over its top and down its sides. The hero jumps on while it is under the water line and is gone before it returns, or strikes it on the top | new |

### Frog card

It leaps along a drawn route (`Frog`, a Tiled polyline of landing places), there and back, and looks only the way it is going. Its question: **when is its mouth shut?**

| Item | Value |
| --- | --- |
| Route | sits 0.8 s at each landing, hops 0.55 s, 30 px high. A hummock sinks under it as under the hero; one that has gone under leaves it swimming |
| Sight | 112 px ahead of its mouth, 64 px up, cut at the first solid |
| Notice | the throat swells twice, 0.5 s, a croak of its own; only the first time, until it has sat a whole rest without seeing him |
| Wind-up | the mouth gapes for the shared warning (0.4 s; 0.8 s with the assist), specks along the line |
| Tongue | 96 px straight and level, 7 px over its floor; out 0.12 s, held 0.1 s, back 0.2 s; once for each landing. It kills |
| Answers | jump it; cut it with any weapon, and the frog sits stunned for 1.2 s; come from behind; stomp the frog. Touching the frog is harmless |
| Body | soft, lies still; on a hummock it sinks the post and is gone |

### Leech card

It crawls round and round one hummock (`Leech`, placed on it): up the left side, over the top, down the right side, back under the water. Its question: **when is the post free?** The post
sinks under the hero, so he cannot wait there for the answer.

| Item | Value |
| --- | --- |
| Round | 28 px/s, 6 s; about 2 s on the top, 1 s wholly under the water. `phase` (0 to 1) says where it starts |
| Warning | none: it never reacts, its round is seen from the bank (D173) |
| Touch | kills, from above too: no stomp. Under the water it neither hurts nor is hurt |
| Answers | land while it is on a side or under the water; the sword, a fireball or a stone |
| Body | soft, lies still, and goes down with the post |

Both were drawn in the danger colours, with the effects of the snail, before the Swamp's palette was accepted; they are checked against its real layers when a room places them ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).

## Traps

| Trap | Behaviour | Source |
| --- | --- | --- |
| Sharp reed | rises when the hero comes near | `ThornRoot`, new look |
| Toothed lily | snaps shut on a touch; shut, it is walked over | `LegHold`, new look |
| Fire geyser | a jet by the clock | `EmberFissure`, kept for the Swamp (D129) |
| Old footbridge | planks that give way under the feet | `FallingPlatform`, new look |
| Gas mushroom | a poisonous cloud by the clock | `Puffball`, new look |

The footbridge and the gas mushroom were added by the author on 2026-12-31. The falling platform is already a rotten log, a rotten branch and, in the trial rooms, a piece of crust; the footbridge brings planks
back as one more look, for the Swamp only. [TRAPS.md](TRAPS.md), which records that the Forest's plank look was removed, is amended by D350 ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).

## The fern flower: the fairy's work

No levers. A fern bud grows on the bank. Edgard reaches for it with the same Up as a lever; **the fairy flies into the bud and the flower opens and burns with her light**, the light runs
under the black water and wakes what is joined to it: a sunken log rises and carries him, or roots across the way draw apart. She points out what will answer, as with a lever.
In the Forest the force is the forest's and she only shows the way (D332); in the Swamp it is hers. The code is the lever's (`Trigger`, `LeverDriven`), the look and the sound are new.

### Fern flower card

For `swamp-fern`, room 4. Approved by the author on 2026-12-31 with one change, the pace of an empty log ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)). Code: `FernFlower`, `SunkenLog`; the light is `LeverMagic` and `GrassWave`.

| Item | Value |
| --- | --- |
| Before the touch | a closed bud among dark fronds, 24 px high, a gold slit in it that breathes slowly. The log is seen asleep under the water, its upper edge lit faintly, so the player sees what will answer. The fairy points at the bud as she does at a lever |
| The reach | Up, on the ground, within the bud's zone, as with a lever; the usual label over the hero. No new button |
| The fairy | darts from his shoulder into the bud in the frame of the press, 0.12 s. The bud opens and burns; she comes out and returns to him, her light stays |
| The light | from the flower over the bank's edge and on under the water, 800 px/s, at least 0.10 s. From the press to the log's first move at most 0.30 s with her flight, the limit of D332 |
| What it wakes | what is joined to it, any `LeverDriven`. Here a sunken log: it rises in 0.6 s, can be stood on once it is up, then goes to and fro for good. Roots that draw apart come in a later room |
| The log's pace | with the hero on it, or in the air beside it, and for 24 px at each bank it keeps 50 px/s; empty, in the middle of its way it hurries at up to 180 px/s with foam behind it, so a missed log can be boarded again after 2.7 s (`SwampFernTest.aMissedLogIsBackWithinThreeSeconds`; at 50 px/s it would take 5.6). The author: a missed log comes back faster. It never hurries off under a jump, so who jumps over the swarm comes down on it |
| Lit twice | nothing: a lit flower stays lit and shows no label, unlike a lever. Nobody can strand himself |
| Death | the room is built anew: bud closed, log asleep. A healer revisit keeps the state, as for a lever (D7) |
| Colour | the petals gold, the level's one bright flower; the glow round it, the light and the sparks aqua, the colour of helping magic (D332). Contrast at rest and lit: outline 0.29 or more (`validateContrast`) |
| Mosquitoes | in `swamp-1` they ignore it; they gather at it from `swamp-2` ([#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646)) |
| Harm | none, lit or not |

## Rain

The author's wish, 2026-12-29: a light drizzle in place of the Forest's falling leaves, under a sky with far more clouds. It is ambience only and changes nothing in play. The author
accepted it in a sketch, 2026-12-30, with the palette and the trees ([ART_DIRECTION.md](ART_DIRECTION.md), "The look of the Swamp"); it is built under [#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781).

- **Few drops:** about 25 on the screen at once. It has only begun to rain; the storm belongs to the Steppe ([#1249](https://github.com/jlogicgames/edgard_in_kimeria/issues/1249)).
- **Fast:** a near drop falls 570 to 670 px/s with a 13 px streak, one in front of the big leaves 670 px/s with 14 px, a far one 400 px/s with 8 px. At 110 to 170 px/s they looked unnaturally slow.
- **They land:** a near drop falls to the first solid thing under it (the hero, a monster the sword can stop, a hummock or crust, the ground) and splashes in 2 or 3 pixels for 0.24 s; on water or mire it opens a ring for 0.42 s. The big leaves stop no drop.
  Known gap ([#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)): by the review's estimate about 65 % of the near drops land on the room's invisible ceiling and never reach the room.
- **Drips:** now and then a heavy drop swells on a mossy bough for 0.8 s and falls with 890 px/s². Not built yet ([#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)).

Built 2026-12-31: `effects.RainFx`, asked for by the `rain` property of the world's `backdrop.tmx` (drops for one screen of width), with `world.RainGround` naming what a drop meets.

## Rooms (12)

Rooms 1 to 4 are built and have been played by the author. Play them with `./gradlew :lwjgl3:runSwamp` and choose Continue; the list is `assets/tiles/swamp-1.level`, which no campaign reads yet
([#126](https://github.com/jlogicgames/edgard_in_kimeria/issues/126)). The drowned man, the slime and the sharp reed still wear the Forest's sprites there ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)).
Its limits are those of `forest-3`, as the author decided on 2026-12-31 (D347): 1 blind try of 100, 5 jumps, a chain of 3.

New elements and what they stand with: approved by the author, 2026-12-31. Rooms 1 to 3 are the first iteration.

| # | New | With | Flower | Shape |
| --- | --- | --- | --- | --- |
| 1 | black water | drowned man, reed, rotten boughs, mosquitoes | - | pits |
| 2 | mire | slime, rotten boughs, mosquitoes | - | flat |
| 3 | hummock | mosquitoes, rotten boughs | - | pits |
| 4 | fern flower, footbridge | drowned man, black water | yes | rise |
| 5 | frog, on firm ground | reed, mire | - | bumps |
| 6 | crust | mosquitoes | - | flat |
| 7 | lily | hummocks, footbridge | yes | ledges |
| 8 | geyser | slime, lily | - | tunnel |
| 9 | gas mushroom | frogs on hummocks | yes | ledges |
| 10 | leech | hummocks, drowned man | - | descent |
| 11 | - | crust, geyser, mosquitoes | yes | bumps |
| 12 | - | hummocks, frog, leech, gas mushroom | yes | climb |

## Side rooms: the beaver's lodge and the bubble

Chosen by the author, 2026-12-31, in place of the Forest's stone caves and wolf dens. What stays from the caves: nobody has to go in, it is hard, and a page waits at the end. The place and the main threat change.
The rules below are the proposal the choice was made on. The first lodge is built (2027-01-01, D355): [its card](rooms/swamp-fern-lodge.md), [SWAMP_LODGE.md](SWAMP_LODGE.md), [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267). The bubble still needs its card and a D-number, since it amends D209 and D306.

**Each one is one of a kind** ([D352](DECISIONS.md#d352-every-side-room-is-one-of-a-kind-in-every-world-2027-01-01-details-d72-d209-d306-d312), the author, 2027-01-01): no two lodges and no two bubbles repeat each other, in the look or in the task, as no two caves of the Forest do. Two lodges share the rising water, so each uses it in its own way.

**The beaver's lodge, the ordinary side room** ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)). A cramped room of branches, clay and roots.

- **New:** the black water inside rises slowly, so standing still is no answer. A cave of the Forest presses with a crowd; the lodge hurries. It must leave time to look around first (look, study, act).
- **Known threats:** mosquitoes, leeches and rotten boughs from the roof (the first lodge has no leech, [SWAMP_LODGE.md](SWAMP_LODGE.md)).
- A death puts the water back to its lowest level.
- The first stands beside `swamp-fern` (built, D355; played by the author, who asked for more mosquitoes over the first gap, which are in). Proposed: one more in `swamp-1`, after it has been played.

**The bubble in the mire, the rare and hardest one, in place of a wolf den** ([#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105)). At one spot the mire bubbles heavily. Elsewhere it drowns; here it draws the hero down into a hollow under the bog.

- The spot is seen from the bank and differs at a glance from plain mire (D71): jumping in is the player's choice, never a trap.
- As in a den (D306), the hero falls in, and a death inside does not repeat the fall.
- Proposed: one a level, from `swamp-2` on.

**In reserve, not chosen:** a climb inside a hollow dead giant, with rotten shelves that break; a sunken hut with its roof above the water, dark inside, for one special place in the tale.

## Left for later levels

A flower that changes the water level (in place of a sluice), the pair of hummocks, the stone as a weight, and bubbles (an idea apart from the bubble side room above). The rules and trial rooms proposed for the pair and
the stone are kept in [SWAMP_WEIGHT.md](SWAMP_WEIGHT.md).

**The boss of the Swamp** is a vodyanoy, agreed in principle; his fight is not designed ([#138](https://github.com/jlogicgames/edgard_in_kimeria/issues/138)).

**From `swamp-2`: the lit flower draws mosquitoes** (accepted by the author, 2026-12-30; [#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646)). `swamp-1` stays as it is.

- When the fairy lights a fern flower, a swarm near it leaves its line and gathers at the light. The way it guarded is free; a flower beside the way brings the swarm onto it. The question:
  **where will they go if I light it?**
- The swarm answers the light only. It still never notices the hero, and touching it still kills (D151, D173).
- No new button: the flower is lit with the same Up.
- The carried torch and creatures that fear light stay with the Fortress ([#112](https://github.com/jlogicgames/edgard_in_kimeria/issues/112)).
- It is a new behaviour of the swarm, so its card and a D-number come before the code.

**For `swamp-2`: the sleeping beast, better left alone** (accepted by the author, 2026-12-31; [#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105)). A riddle for one room: no score, nothing saved, no rule for
the rest of the game, no reward and no word from the healer about it.

- What looks like one more hummock is the mossy back of a beast asleep in the black water. A hummock sinks under the hero; the back holds him.
- **Do not strike it.** The sword, a fireball or a stone wakes it; walking and jumping on it do not. There is no quiet step and no new button.
- Woken, it opens its eye, sighs and dives, and the support is gone. The hero has about half a second to jump off. The beast itself hurts nobody; the black water kills.
- Seen before the first step (D71): the back breathes slowly, a closed eye shows under the water, bubbles rise beside it.
- **The temptation:** a leech crawls onto the back or a frog lands on it. A swing there wakes the beast, so the hero waits, or strikes the monster from the bank. Without it the player would not notice that he had a choice.
- A death puts the beast back to sleep in its place.
- Not chosen: which beast it is (proposed: an old catfish or a bog turtle), and the exact times. Its card and a D-number come before the code.
