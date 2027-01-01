# Edgard in Kimeria — full game design

**Working version — 2026-10-24.** Based on the author's remake decisions,
mechanics notes and repository documents. Discussion and drafts are in Russian;
committed documentation is in English.

This document describes the full game. The existing two-level forest test build
is documented separately in [MVP](MVP.md) and [Gameplay reference](GAMEPLAY.md).
A feature appearing in the design does not mean it is implemented.

The [roadmap](ROADMAP.md) defines delivery order and exit criteria: mechanics MVP
for four stages, campaign production and first external playtests, then release
completion. The design describes the game; the roadmap describes the next output.

**Accepted direction** records author decisions. **Proposals** and **open questions**
are labelled separately and require discussion or testing.

## Working pitch

Morning no longer comes to Kimeria. To bring back the sun, wandering warrior
Edgard must cross an enchanted forest, swamps and steppes, enter the fortress
and recover four pieces of a shattered spell tablet.

**Edgard in Kimeria** is a fairy-tale adventure and arcade puzzle-platformer:
spot an opportunity, then seize the moment. Slip between traps? Lure an enemy
within striking distance? Spend your last fireball to clear the way? Carry a
torch to discover what the darkness hides?

Each stage brings new tricks and tests of wit and reflexes. Bring ingredients
and coins to the healer for a boss-fighting elixir. Seek them out, or head straight
for the boss and trust your skill? Four corners of a sleeping kingdom lie ahead.
Beyond them, the sun must rise.

## Intent and player experience

**Accepted direction:** a remake and remaster of the 1994 game, developing the
original puzzle adventure into an arcade puzzle-platformer. Duration will follow
campaign structure and measured play. “Several hours” is no longer a standalone
promise; the working calculation appears below.

The player studies a dangerous space, understands its obstacles and chooses a
route or solution. They execute it using movement, jumps, melee and ranged attacks,
and environmental interaction. Observation and planning matter alongside timing
and precision.

**Principle (D84, 2026-11-17):** the player is never tormented by guesswork, and a puzzle never makes them look stupid.
The working reading, to be confirmed by the author: a new rule or combination is shown safely before it gates
progress, the effect of an action is visible when it happens (or the game points at it), and difficulty comes from
execution and planning, not from hidden rules. Details: [D84](DECISIONS.md#d84-a-puzzle-never-makes-the-player-guess-or-look-stupid-playtest-418-419-2026-11-17).

A puzzle may concern a route, a jump's timing, a way to remove an enemy, or an
object interaction. Item puzzles belong here, but each room need not reduce to
finding one correct item or sequence.

**The author's reference situation:** a bat flies between platforms. Study its
movement and jump at the right moment, wait until it comes within melee range,
or spend a scarce ranged attack to clear the path. Planning and arcade execution
work within the same encounter.

<a id="observe-plan-and-commit-d26"></a>

### Observe, plan and commit (D26)

The player should be able to pause mentally, read the room, and understand its
obstacles before committing to a jump or interaction. This is the campaign's
puzzle-platforming rhythm: observation creates a plan, and precise action tests it.
One-shot supports, switched mechanisms and relocated tools can remain changed after
secured progress. A later search for a secret or ingredient may therefore differ
from the first pass. The player may knowingly spend an optional route opportunity;
that consequence adds choice and makes repeat exploration more interesting.

This is a level-design rule, not a reset shortcut. From every reachable secured
state produced by supported player actions, every mandatory exit, boss and required
tablet fragment must stay reachable without a forced Restart Level.
An optional secret or ingredient may be missed until Restart Level. The behavior
and consequence must be readable before an irreversible action; a hidden trap does
not become fair just because the player can reset. Test the changed route after the
world has been secured, and test that a fresh Restart Level restores the authored
opportunity. See the canonical [D26](DECISIONS.md#d26-observe-plan-before-committing)
and [room-authoring contract](ROOMS.md#puzzle-platformer-authoring-contract-d26).

Paying the full-level reset cost for a missed optional reward is an intentional
consequence, not the ordinary death loop. Keep death retries short under the
short-room target ([D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19)); do not make long repeated sections the price of
every mistake or use that target to erase a deliberate optional choice.

Room changes belong to the live Level: forward exits and healer entry/collection
returns secure them, revisit death rolls back to the latest secured state, and a
first visit starts authored. Restart Level restores level-entry state under its
existing inventory contract. Continue after closing the game opens the last room entered as a death in it
would ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)); mutable objects of the rooms behind it are not saved.

The full game's length should come from developing mechanics, new enemies,
combined obstacles, exploration and optional challenges. Repeating a long,
already-mastered section after every mistake must not substitute for content.

## Visual identity

**Accepted by the author, 2026-10-22:** remake and remaster means a more beautiful,
more natural presentation with richer colors and less grain, preserving the original
artist's style across all future illustrations. The portrait baseline uses 256 colors
and finer source images. Preserve the original character designs, proportions,
silhouettes and warm color family while improving finish and shading. Follow the
[art direction](ART_DIRECTION.md) and [D21](DECISIONS.md#d21-remake-and-remaster-preserving-the-original-artists-style).

## Original game and remake references

- The original supplies the world, characters, eternal-night curse and tablet.
  Keep [historical material](ORIGINAL_DOS.md) as source evidence.
- The author accepts correcting the original design's mistakes and changing the
  journey's structure. DOS limitations and every historical decision need not return.
- **Katana Zero** is the main reference for arcade puzzle-platforming, pace,
  controls, readable dangers and retries; see
  [D1](DECISIONS.md#d1-katana-zero-is-the-design-reference).
  New decisions must also fit Edgard's own tools and intent.
- **The Expendabros** informs short sections between recovery points and retention
  of progress within a run. This does not require a flag graphic at every room boundary.

## World and story objective

Rufardus the Wise rules Kimeria. Banished from a neighboring kingdom, L'Kardina
curses Kimeria with eternal night when its people also try to expel her. Wandering
warrior Edgard hears of the disaster and sets out to save the kingdom.

**Accepted direction:** recover four tablet fragments needed to lift the spell,
one per stage. These are mandatory campaign objectives. Ingredients and coins
serve a separate, optional purpose: the healer's help against bosses.

The healer remains Edgard's narrator and recurring guide. He connects events,
offers advice and prepares elixirs. His role continues if the player skips
collection. Established facts, appearances and visual references are in
[STORY.md](STORY.md) and [ORIGINAL_DOS.md](ORIGINAL_DOS.md).

**The book and its reader ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), 2026-12-09):** whatever tells the tale is told by an open book, and a child is
reading it. It may open in the middle of a level, never while the player controls the hero. Built by [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903) and [#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904).

**Decided for the forest ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123), 2026-12-18):** the stage's fragment is the forest guardian's: the healer tells on the way to the boss that the witch broke his tablet in four and hid the pieces, the guardian keeps one, and when the guardian falls a piece appears where it stood and the hero takes it in a scene (no HUD slot, never saved). Lore page 4 tells it plainly.

**Open:** the locations of the other three fragments and their relationship to the other bosses' victories, how the
assembled tablet is used and L'Kardina's final fate. A proposed ritual or new
plot must not be presented as an accepted decision.

<a id="campaign-structure"></a>

## Stages, levels and rooms

The Forest opens with a **tutorial level**, `forest-0`: six rooms (short: 656, 1024, 944, 960, 848 and 800 px since D166; since D48 the four middle rooms each also hold one forest trap) with no monsters, hints
shown by the map wherever the author places them, and one new element per room (lever,
ladder/bridge, wall, moving platform, thrown stone, existing traps). `forest-2` shows no tutorial hints and `forest-1` one, in its lever room (D131). Status: the lever room is built (a dark torch the lever lights and
darkens, see [D34](DECISIONS.md#d34-the-tutorial-lever-lesson-rule)); the ladder room is built too (a lever lowers a retracted ladder to a ledge holding the exit, see [D35](DECISIONS.md#d35-the-tutorial-ladder-lesson-rule)); the wall room is built (a lever raises and lowers a wall that blocks the corridor, see [D36](DECISIONS.md#d36-the-tutorial-wall-lesson-rule)); the platform room is built (a lever starts and stops a moving platform that carries the hero up to the ledge with the exit, see [D37](DECISIONS.md#d37-the-tutorial-moving-platform-lesson-rule)); the stone room is built (the hero picks up a stone and throws it across a chasm to operate a lever on the far side, which starts the moving platform over the chasm, see [D39](DECISIONS.md#d39-the-tutorial-thrown-stone-lesson-rule)); the traps room is built (a falling platform bridges a pit, then an exploding stump that replaced the contact bomb in #233, each warning before it hurts; a mistake is one room retry, see [D40](DECISIONS.md#d40-the-tutorial-traps-lesson-rule) and [D47](DECISIONS.md#d47-explosive-traps-replace-the-bomb-exploding-stump-and-exploding-root): the exploding stump and root also light from afar by a fireball or thrown stone, and always have a floor bypass), so the tutorial sequence is complete. [D48](DECISIONS.md#d48-traps-in-the-tutorial-rooms-one-new-trap-per-lesson-room) then added one forest trap to each of the middle four rooms (a thorn root before the ladder lever, a falling branch before the wall lever, a falling stone before the platform lever, and an exploding stump in the stone room that the thrown stone can light from afar or the hero can jump over), each with its own hint; the lever room stays pure. The healer frames it with two short fairy-tale dialogues, at the start of a new game and before leaving for forest-1, see [D41](DECISIONS.md#d41-the-healers-tales-around-the-forest-0-tutorial). See [D33](DECISIONS.md#d33-the-forest-0-tutorial-level-and-map-authored-hints).

**Accepted hierarchy: campaign → stages → levels → rooms.**

| Scale | Purpose |
| --- | --- |
| Stage | A large region with its own atmosphere and distinctive leading mechanic. Contains several levels; its objective is a tablet fragment. |
| Level | A step in progression: greater difficulty, new enemies, obstacles or applications of a mechanic. Contains rooms. |
| Room | A short section for learning and developing a skill through repetition and variation. The death-recovery unit; may span several screens. |

**Accepted remake route: Forest → Swamp → Steppe → Fortress.** This replaces the
historical Forest → Castle → Steppe → Fortress route. Castle and Fortress were
poorly differentiated; Swamp makes the journey more varied. “Castle” in the earlier
campaign plan is not an additional fifth stage.

Each stage needs a leading mechanic. Edgard's shared tools remain available;
the new mechanic creates new situations for using them.

| Stage | Material for further design | Status |
| --- | --- | --- |
| Forest | Reconfigure the route through visible linked mechanisms: levers change traversal supports such as ladders, bridges, platforms and obstacles. | Accepted direction. The lever introduction is built in `forest-0` (#186); the optional-route variation is built as a second room of `forest-1` (#187, [D67](DECISIONS.md#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15): one lever lowers a ladder and stops the lift that is the mandatory way, and a one-shot falling step guards a fireball refill; automated tests, played by the author on 2026-11-17); the combination with an enemy is built as a third room (#104, [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15): a RedMob in a tunnel under a spore cloud, and a roof route with a refill; automated tests, played by the author on 2026-11-17). |
| Swamp | Ground that does not let the hero stand still: black water, mire, crust and hummocks. No levers: the fern flower, lit by the fairy, wakes what is joined to it. The Forest's mosquito swarm returns, developed on Swamp ground (first in the four rooms built, more planned, [#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646)). From `swamp-2` the fern flower lit by the fairy draws the swarm ([SWAMP_1.md](SWAMP_1.md), "Left for later levels"). | Direction accepted by the author for `swamp-1` ([SWAMP_1.md](SWAMP_1.md), [#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105)); the ground was played in trial rooms on 2026-12-29; rooms 1 to 4 of the level are built and were played by the author (1 to 3 on 2026-12-31, 4 on 2027-01-01), in no campaign yet ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)). |
| Steppe | Wind as a spatial property: gusts, shelter, effects on movement and objects. | Wind accepted; directions, strength, cycles and interactions need design. The shared gust model `world.Wind` is built for the Forest's looks ([D163](DECISIONS.md#d163-wind-is-shown-as-gust-waves-of-light-through-the-leaves-one-shared-wind-model-593-2026-11-28), [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)): the Steppe gives it its own profile and reads the same front for its forces, shelter and streaks ([#108](https://github.com/jlogicgames/edgard_in_kimeria/issues/108), [#109](https://github.com/jlogicgames/edgard_in_kimeria/issues/109), [#400](https://github.com/jlogicgames/edgard_in_kimeria/issues/400)). |
| Fortress | Carrying, placing and throwing a torch; light affects visibility and creatures. | Preferred prototype direction; complete rules not approved. |

The torch was previously considered for Steppe. Wind is now selected there;
light remains the proposed Fortress mechanic rather than a mechanic for every stage.
The Swamp takes one small piece of it, the flower that draws mosquitoes; the carried torch and creatures that fear light stay with the Fortress.

Standing torches belong to the Fortress, not the Forest, where nobody lives but monsters ([D314](DECISIONS.md#d314-eleventh-playtest-torches-leave-the-forest-and-the-forest-gets-fuller-1180-to-1184-2026-12-22), [#1180](https://github.com/jlogicgames/edgard_in_kimeria/issues/1180)).

Candidate visual effects per stage (plan, not built, [#396](https://github.com/jlogicgames/edgard_in_kimeria/issues/396)): Swamp [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399), Steppe [#400](https://github.com/jlogicgames/edgard_in_kimeria/issues/400), Fortress [#401](https://github.com/jlogicgames/edgard_in_kimeria/issues/401);
see [ART_DIRECTION.md](ART_DIRECTION.md#effects-from-pixelfx-plan-2026-11-16-396).

### Forest: linked route reconfiguration

**Accepted direction (2026-10-26):** Forest's leading mechanic is changing the
configuration of a route through visible links between a mechanism and its traversal
supports. A lever is not the goal by itself: the player reads what it changes, then
chooses when to lower a ladder, move a bridge or platform, or alter an obstacle.
The result should create route and timing decisions rather than a sequence of identical
nearby lever presses.

Ladders, carrying and throwing remain shared tools. They may vary a Forest situation
-- for example, an object may make a distant or obstructed mechanism usable -- but they
are not separate required Forest mechanics. In particular, portable light remains the
distinct proposed leading mechanic for Fortress. The existing toggle ladder is a useful
technical atom for this direction, not yet evidence that the mechanic has enough variety.

A lever that drives more than one mechanism must be taught first, in a safe room, before it gates a route.
`forest-1-route` broke this (playtest 2026-11-17); the teaching room `forest-1-lever` now stands before it: one lever, a lift and a ladder in opposite
states, both in view at the pull, a wrong pull free ([D86](DECISIONS.md#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17),
[D84](DECISIONS.md#d84-a-puzzle-never-makes-the-player-guess-or-look-stupid-playtest-418-419-2026-11-17)). Built with automated tests, and the author played it on 2026-11-17 (desktop; see D86).
When such a lever is selected or pulled, the fairy guide marks every mechanism it drives: those in view glow faintly while it is selected; after the pull the forest's light runs to them through the grass and stays on them while they move ([D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)),
and one outside the camera view sends her to the screen edge in its direction, where she twinkles, then she returns to Edgard; with several outside the view she shows each in turn, 0.8 s at each edge point, for as long as Up is held at the lever and, after a pull, long enough to show every one
([D87](DECISIONS.md#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17), [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419), [D87 update](DECISIONS.md#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17), [#434](https://github.com/jlogicgames/edgard_in_kimeria/issues/434)).

The Mechanics MVP should test an introduction to one visible link, a route choice with
a legible optional consequence, and a combination with a familiar enemy or hazard.
Under D26, every mandatory exit, boss and required fragment must remain reachable from
each secured state produced by supported actions; an optional reward may become
unavailable until Restart Level. Remote or throw activation, one-shot versus reversible
supports, and the recovery rules for each new linked object remain open until a prototype
defines them. (One-shot versus reversible is resolved: see the route variation below.)

**Route variation, built (#187, [D67](DECISIONS.md#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15), 2026-11-15; automated tests, and the author played it on 2026-11-17):**
`forest-1` gained a second room after its trap course. One lever drives two supports in
opposite states: a ladder (raised at the start) and a vertical lift (running at the start). The
lift is the mandatory way to the checkpoint and needs no lever; pulling the lever lowers the
ladder to a slab and stops the lift where it is, so the optional detour has a visible cost until
the lever is pulled again. The single-charge fireball refill (D27) lies on a pad above the slab that
only a **one-shot step** (an existing falling platform, seen collapsing in room 1) can reach: spend
the step without taking the refill and the reward is lost until Restart Level, while the lift route
to the checkpoint stays open from every state (D26, swept in ROOMS.md). **This answers "one-shot
versus reversible":** levers stay reversible, the one-shot is a support that guards an optional
reward. Remote or throw activation is not used here. The mastered route is about 11 s, the refill
detour brings the whole room to about 17 s (since D166). A **Bat** (author's request) patrols the floor stretch before the lift: the
sword, a hop or a fireball from afar deals with it, so zero fireballs are enough, but a hero who
shoots it can take the refill back; that gives the refill a use even at a full stock (since D339 a hero on his first way through holds two at most). The #104 room that
follows offers a fireball as another optional choice (built, next paragraph). The room has
no hint and no hazard.

**Combination, built (#104, [D68](DECISIONS.md#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15), 2026-11-15; automated tests, and the author played it on 2026-11-17):**
`forest-1` gained a third room after the route room. A RedMob that never moves stands in a low tunnel on the floor (32 px high as built, 48 px since D167), and a spore puffball's cloud covers every place from which the sword reaches it, so **melee is a timed risk** (the author's request: a second threat beside the RedMob so the sword does not dominate). The floor through the tunnel is the support-free route and needs no charge; one lever lowers a ladder to the roof, which is the safe route and carries a fireball refill; both routes reach the checkpoint with zero charges. Choices (scripted hero): **timed melee** (6.50 s mastered since #500 batch 3, D110, 6.83 s before; a patient hero always succeeds, 6.36 s on average from a teleport 30 px before the cloud; a player who simply walks in from the entry dies every time, at frame 82 (1.37 s; 101 before #500 batch 3), because the cloud is always at the same phase there, and succeeds with a pause of 0.15 s or more; a sweep over artificial start phases kills 30 of 60); **fireball from afar** (5.82 s, one charge, then the patient crossing); **roof** (7.40 s, nothing threatens it, the refill pays one charge). D26 holds from every swept state (216 runs). **Assessment, stated plainly:** the sword no longer dominates as an instant answer, and the roof pays a charge; but for a hero who knows the cycle at a full stock (the usual arrival) the mastered melee is still best by 0.90 s and the refill pays nothing, so the risk is a learning risk. Whether that is a meaningful decision is the author's call after playing it. The reasoning, the two earlier layouts and the numbers are in D68 and ROOMS.md. **Since D166** (#705, the 14x28 hero at 129 px/s; puffball `phase` 2.82 so the first death and its cure are unchanged): melee 5.22 s, fireball 4.53 s, roof 6.05 s, first walk-in death 1.05 s. **Since D167** (#704) the tunnel is 48 px high; a jump in it lifts the hero's feet only to 8 px under the guard's head, so there is still no way over or past it; the times are unchanged.

**Tree branches, built (#349, playtest F13, [D80](DECISIONS.md#d80-tree-branches-one-way-perches-and-rotten-branches-349-playtest-f13-2026-11-16), 2026-11-16; automated tests only, the author had not played it then):** **Update (2026-12-28):** the author has played `main` at 04b1b3e6 and seen it all; device and rooms not named.
`forest-1` gained a fourth and last room, `forest-1-tree`. A tree is climbed by jumping up through its one-way branches;
a **rotten branch** (dead grey wood, a split, a dry leaf: visible at rest) is the crumble support again, now on a climb. It
gives way after the shared warning and falls behind a climber who keeps going, but it never kills: a hero who stops on one
rides it down to the floor and climbs again. So the cost of hesitating is height, and the escape is upward. Two trees
stand side by side: the near one is a column of rotten branches (5.68 s to the top since D166), the far one a zig-zag of sound
branches (6.67 s); both meet at the crown, which holds the level's checkpoint. A rotten branch is never the only way up
(D26) and never hangs above a sound one (D69); the load refuses either. The room has no lethal trap and its landmark is
the pair of trees. A beetle crawled at the sound tree's foot between #327 and #500 (D100); since #500 the room is forest-1's one
`reward` room (D105): nothing in it can kill. Since D167 (#704) each tree has three branches 64 px apart under a crown 48 px below the room's top; the rotten column takes 3.42 s and the sound tree 4.27 s.

**Forest traps (accepted 2026-11-05, [D42](DECISIONS.md#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan)):**
simple, lethal, organic hazards on the ground and overhead, grouped by trigger family
(proximity, position, touch, rhythm, crumble), taken in spirit from the original
([evidence](ORIGINAL_TRAPS.md)). Every explosive trap on a required path offers a choice
between detonating it from afar and a riskier bypass; the required route never needs
ammunition (D26). The tablet gate is not decided there; see #136 and #139.

**Author's working structure:** the Forest has four levels and the tutorial, the Swamp four with slightly more rooms, which grow gradually as the Forest's do (the author, 2026-12-31), the Steppe six, the Fortress seven.
Levels grow within a stage, and **every stage is somewhat longer than the one before it**: Forest, then Swamp, Steppe and Fortress, the longest
(the author, 2026-12-11, [D219](DECISIONS.md#d219-the-forest-is-five-levels-that-grow-longer-and-harder-2026-12-11-amends-d3-d6-d8-d105-d199-d205-d218)). The Forest is planned at 66 rooms.
The Swamp has as many levels as the Forest, with slightly more rooms (the author, 2026-12-31, [D338](DECISIONS.md#d338-the-swamp-and-its-first-level-what-is-chosen-2026-12-31-details-d104-d129-d151-d332)).
Validate this planning model with authored levels. Distribution of new elements,
boss roster and boss placement remain open.

<a id="pacing-and-duration"></a>

### Pace, duration and cost of failure

Measure these separately:

- **Mastered successful traversal:** one attempt after learning a room. An ordinary
  room takes **5 to 10 seconds between recovery points**, a large combination up to
  about 17, and **20 seconds is the ceiling** ([D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19)). Do not stretch shorter rooms.
  Measure required and collection routes separately; redesign or split a long route
  rather than excluding it from evaluation.
- **First learning:** observation, finding a solution and attempts until the first
  successful exit. The accepted hypothesis is **about 60 seconds per ordinary room**.
  This includes the successful traversal; do not add it on top. Difficult
  and optional challenges may take longer and need separate assessment.
- **Full playthrough:** room learning, exploration, dialogue, transitions and bosses.
  Do not count a boss twice if its fight is already included in a room measurement.

| Length | Rooms | Mastered traversal | First learning at 60 s a room |
| --- | --- | --- | --- |
| One level | about 12 | about 1.5 to 2 min | about 12 min |
| One stage: five levels | about 60 | about 8 to 10 min | about 1 h |
| Campaign: four stages | about 240 | about 30 to 40 min | about 4 h |
| The forest as built, 2026-12-10, before the longer Forest (tutorial 6, `forest-1` 12, `forest-2` and `forest-3` 12) | 30 | 4 min 13 s | about 29 min and the boss |
| The longer Forest, built 2026-12-13 (tutorial 6, `forest-1` 12, `forest-2` 14, `forest-3` 16, `forest-4` 18) | 66 and the boss | about 12 min by the plan ([FOREST_PLAN.md](FOREST_PLAN.md), D219) | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |

The table holds no run with deaths. The author's own run of the whole Forest with its caves took 50:52 on 2026-12-17; the
amounts the author chose after it were forecast at about 81 minutes; built, the forecast is 72.9 minutes, an estimate
([PLAYTEST_9.md](PLAYTEST_9.md#since-the-playtest), [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013)).
The author's run of 2026-12-19, by touch on a phone with several caves skipped, took 1:15:26 and does not confirm that
forecast ([PLAYTEST_10.md](PLAYTEST_10.md)). The run of 2026-12-22 on a macOS desktop took 1:34:50, with three caves not passed and
one missed, and the author is content with that length ([PLAYTEST_11.md](PLAYTEST_11.md)); deaths were not counted.

The forest's mastered time is the sum of the routes on the [room cards](ROOM_CARDS.md): scripted, with no deaths,
story scenes, transitions, optional pickups or side rooms; the boss is counted without the elixir (29.32 s).

**Campaign target (the author, 2026-12-10, D218):** a new player finishes the whole game in **4 to 5 hours**, story and
bosses included, about the main story of Katana Zero. A level then takes about 12 to 15 minutes: its rooms and an assumed
2 minutes of boss and story. The 60 s a room and those 2 minutes are not measured
([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).

The table's equal stages are D218's. Since [D219](DECISIONS.md#d219-the-forest-is-five-levels-that-grow-longer-and-harder-2026-12-11-amends-d3-d6-d8-d105-d199-d205-d218)
the Forest is planned at 66 rooms and every later stage is longer; the Swamp has four levels, as the Forest, with slightly more rooms (D338): 21 levels and the
tutorial. At the Forest's 15 rooms a level, a few more in the Swamp, that is about 321 rooms: by the same arithmetic about 6 hours.

This is arithmetic, not a duration promise. Add separate dialogue, exploration,
optional routes and fights only when room timings have not already included them.
The earlier 5–8 h 20 min estimate assumed the rejected 3–5 minutes of learning per
room and no longer defines the planned campaign length.

These targets are Edgard's own, not established averages for Celeste,
TetherGeist or the genre. A personal Celeste account estimates ordinary death costs
at roughly up to 30 seconds; TetherGeist's developers describe frequent checkpoints
and instant retries. Neither establishes a 60-second average for first learning.

The checked online material does not establish “3–5 minutes per room” for Katana
Zero or The Expendabros. Chapter timestamps in a player's deathless Katana Zero
recording suggest roughly 50 seconds for all of Factory and 78 for all of Hotel.
These are mastered chapter runs, not average first room attempts. Only the indexed
description was inspected; the video was not timed. See [sources](#research-references).

**Proposed validation:** play a coherent level of this size with new players in the
[campaign phase](ROADMAP.md#campaign-and-playtests), after short mechanics-MVP
prototypes. The MVP need not contain a full level for every stage.
Record mastered traversal, first learning, deaths, waiting and optional routes
separately, then revise campaign scope. Never fill a timing target through forced
waiting or required deaths. A minute is a learning guide, not a deadline or failure
timer. Discuss deviations using evidence rather than mechanically speeding up or
slowing down every room. If a single attempt actually lasts several minutes,
reconsider recovery boundaries explicitly rather than silently abandoning cheap death.

The author recalls the nearly unbeatable witch in the original fortress basement,
on its fifth level, extending play through frustrating retries. The remake must
correct this. The new campaign's final-fight placement is not approved. Test readable
attacks, victory without an elixir and retry cost separately; a prolonged deadlock
is not game content.

<a id="wind-and-ladders"></a>

### Wind, ladders and movement progression

**Accepted:** vertical ladders, adding choices of height, route and timing of
ascent/descent. Ladders do not replace every jumping challenge. Entry, exit,
attacking and carrying rules are fixed in [D28](DECISIONS.md#d28-vertical-ladders):
Up/Down to take hold and climb, Jump to let go, ranged and mechanisms still work,
the sword and pick up/put down do not. A first ladder stands in the first Forest room.

**Accepted:** wind is Steppe's leading mechanic. **Prototype proposals:**

- Gust cycles visible in grass, dust or ribbons, with sheltered waiting places.
- A following gust helps cross a gap; headwind changes the chosen timing.
- Wind carries a thrown light object differently from a heavy stone.
- A shutter or mechanism position changes the available airflow.

This is not an approved complete interaction set. Wind should offer readable
solutions rather than only slow the hero. Effects on fireballs and sword attacks
are not decided. Celeste is the author's example; LostWinds uses wind for jumps,
enemies and puzzles, while The Wind Waker uses gusts to move objects and wind for
gliding. These references do not approve flight or direct wind control for Edgard.

**The author's idea (2026-12-30, [#1249](https://github.com/jlogicgames/edgard_in_kimeria/issues/1249)): the weather grows from world to world.** The Swamp's drizzle is only the beginning of the
rain; the Steppe may have the full storm: heavy rain, a hurricane wind and lightning. Lightning there may be a trap as well as
part of the background. It has no card and no rules: as a trap it needs its card and the author's approval first, a cue
before it strikes (D71), and a look that cannot be taken for the harmless flashes behind it. D42 kept lightning for the
castle/fortress only, so that card amends D42 and is told apart from the Fortress's blue discharge
([#642](https://github.com/jlogicgames/edgard_in_kimeria/issues/642)). Lightning's effects are listed in
[#400](https://github.com/jlogicgames/edgard_in_kimeria/issues/400).

**Accepted direction:** double jump becomes available starting in Steppe. Rooms
from there onward account for it, teaching second-jump timing and combinations
with wind. Forest and Swamp do not require it. Unlock method, returning to earlier
stages and its use while carrying/on ladders remain open. A route designed around
this skill must not treat it as an arbitrary optional purchase. Decide acquisition
before authoring dependent routes.

**Implementation correction (superseded: the wall jump was removed, D121):** wall-clamber/jump existed in `Player` and
was used by forest replay tests. Earlier discussion incorrectly assumed it still
needed adding. Its role in the full campaign remains open: retain its behavior,
and how should it combine with ladders, wind and double jump? Do not describe it
as absent or remove it silently; changes need a separate decision and route checks.
It can fit puzzles when rooms account for it. A purchasable higher jump requires
separate geometry validation; double jump is already selected as Steppe progression.

<a id="player-tools"></a>

## Edgard's tools and controls

Use capability names in the design: **movement, jump, melee attack, ranged attack,
environmental interaction and carried-object interaction**. Sword and fireball
are concrete forms of the attacks.

| Capability | Role | Status |
| --- | --- | --- |
| Movement and jump | Positioning, avoiding danger, precision and timing between supports. | Implemented in the test build. |
| Melee | Remove an enemy from the right position at the right moment. | Sword implemented; current limits in D4/D10. |
| Ranged attack | A consumable advantage against distant danger. | Consumable fireball, capacity three and two rare single-charge pickups implemented for the test campaign (#98); the healer's fourth fireball for the boss fight is built ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)). |
| Interaction | Operate a lever or another mechanism. | Up (a fresh press, no Action chord since [D126](DECISIONS.md#d126-up-and-down-interact-no-two-button-chords-548-2026-11-22)) chooses the nearest eligible carryable or mechanism; the smaller Tiled object ID breaks equal-distance ties. While carrying, Up operates a mechanism. Earlier: [D30](DECISIONS.md#d30-one-direction-for-pickup-and-mechanism-interaction) and [#175](https://github.com/jlogicgames/edgard_in_kimeria/issues/175). |
| Pick up and place | Move a stone or torch to change the room situation. | Up picks up a nearby item or uses a mechanism; Down puts down a held item (D126; Action chords before). Ranged throws it; one visible slot is shared (#95/#97/#175). Authored Forest puzzles remain #103–#104, Fortress light puzzles #112–#115. |
| Throw an object | Affect something distant or place an object ahead. | Implemented on Ranged; does not spend fireballs (#95). |
| Vertical ladder | Change elevation, choose a route and movement timing. | Implemented in the test build (#99, [D28](DECISIONS.md#d28-vertical-ladders)); first Forest room. |
| Double jump | An extra airborne jump used in authored routes and wind tasks. | Accepted from Steppe; unlock and exact rules open. |

The current scheme has three action buttons: jump, directional action and ranged.
Keyboard, gamepad, touch and left-handed bindings are in
[GAMEPLAY.md](GAMEPLAY.md#controls).

Currently the sword cannot be used in the air; ordinary enemies can be killed
by stomping from above. Preserve [D4](DECISIONS.md#d4-stomp-is-allowed-from-above-only)
until a separate change is accepted. Future throwing/fireball descriptions do not
implicitly change these existing rules. Among monsters, the accepted exceptions include the
mosquito swarm (the sword never kills it, and landing on it kills the hero,
[D151](DECISIONS.md#d151-the-forest-mosquito-swarm-it-flies-like-the-bat-the-sword-only-scatters-it-and-a-stomp-kills-the-hero-645-240))
and the forest wolf (a stomp kills it only while it recovers, and otherwise bounces the hero off,
[D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)).

**Accepted carrying and throwing rules:**

- Carry **one object in one shared slot**, always visible in the front hand;
  there is no additional pocket slot ([D23](DECISIONS.md#d23-one-visible-carried-object-with-no-separate-pocket)).
  Sword melee remains available.
- Pick up/place uses interaction; throwing uses the ranged button.
- With an object held, ranged throws it. Empty-handed, it uses a fireball if ammunition
  is available. Throwing a stone or torch does not spend fireball ammunition.
- A throw must not also fire a fireball on the same press after the hand becomes
  empty. This separates resource expenditure; it does not forbid multiple linked
  effects from a mechanism interaction.

**Fireball stock (D27, #98):** Capacity is three held charges, not three total
shots per stage. A new game starts with one ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27)); the next level carries the
remaining stock. Five optional authored pickups restore one charge each on contact. At
capacity the pickup stays available and a local hint says the inventory is full.
Three fixed HUD icons (a fourth only while the healer's fireball is bought) show available/spent charges without a number. Room death
rolls back provisional pickups and stock together; secured pickup identities prevent
farming on healer returns. Restart Level restores entry stock and authored pickups.
Required routes remain playable without firing. **The healer's fourth fireball ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), #1118):** the Forest's
healer sells the boss fight a fourth charge for five coins, no ingredient: the stock becomes four whatever it held and the capacity is four,
with a fourth HUD icon, from the purchase until the boss is defeated; then it is three again and a stock of four is cut to three.
See [current rules](DIRECTIONAL_CONTROLS.md#fireball-refills-98).

The one-slot input/state, throwing rules and deterministic target selection are implemented in
[the #95 baseline](DIRECTIONAL_CONTROLS.md); visible front-hand stone rendering
was completed on 2026-10-23.
Actions allowed on ladders are fixed in [D28](DECISIONS.md#d28-vertical-ladders): ranged
and mechanisms work, sword and pick up/put down do not. Carrying alone does not
prohibit normal movement or jumping; no such extra restrictions were accepted.

### One visible carryable slot (D23)

**Accepted by the author, 2026-10-23:** one carried object, always visible in front
of the hero. The pocket-plus-hand alternative below was considered and rejected.
[D23](DECISIONS.md#d23-one-visible-carried-object-with-no-separate-pocket) is the
decision record, including the rationale and conditions for a future revision.

| Area | One visible carried item | Pocket plus hand |
| --- | --- | --- |
| Readability | Show the existing sprite in the front hand, optionally repeat its identity in the HUD. | Show both occupied slots in the HUD and distinguish their roles. |
| Commands | Existing pickup/place/throw priority can remain. | Define which slot each command uses, whether items can swap, and what happens when the destination is full. A new button is one option, not a requirement. |
| Puzzles | Choosing what to carry and where to place it remains a constraint. | Simultaneous light and stone transport becomes possible; review planned obstacle combinations. |
| State | Current room-owned carryable lifecycle can remain. | Define both slots at death, forward exit, collection return and level restart. Two slots do not inherently require persistent saves. |

The chosen model keeps commands unambiguous and preserves choosing, placing and
retrieving tools as puzzle decisions. Carrying both a light and a stone could
simplify planned obstacles while making command selection and teaching more
complex. The old invisible stone was a rendering issue, not a second slot.
Recipe ingredients, coins and fireball ammunition remain separate resources.
Current room lifecycle remains in force, with no new transport/save rules.
The held stone now appears in the animated front hand, drawn after the hero just
like the torch. One-slot state and the existing input rules remain in place.

Reference examples checked against original manuals: [Super Mario World](https://www.nintendo.co.jp/clvs/manuals/common/pdf/CLV-P-SAAAE.pdf)
uses a held item with directional throwing; [Captain Toad: Treasure Tracker](https://www.nintendo.com/eu/media/downloads/games_8/emanuals/wii_u_6/captain_toad__treasure_tracker/ElectronicManual_WiiU_CaptainToadTreasureTracker_EN.pdf)
lets the player carry and throw turnips while a separate headlamp supplies light;
[Oddworld: New 'n' Tasty](https://www.oddworld.com/nntinstructions/) gives throwable
stones, meat and grenades an explicit aiming/throwing interaction. These examples
illustrate different choices; none defines a mandatory two-slot convention.

### Making the shared button understandable

[D24](DECISIONS.md#d24-the-whole-first-room-teaches-including-mechanisms-while-carrying)
sets the whole first Forest room as the contextual teaching room, with repeatable
instructions on retries and returns. The former 320×144 region is removed. A held
stone/torch does not suppress a nearby usable mechanism's lesson: show its activation
alongside any active placement/throwing reminder, near the mechanism. Each new pickup
in the teaching room arms its own reminder, over the hero and going with him (D333); the first camera scroll
after leaving the dead zone (either axis, [D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)) dismisses it until the next pickup. Stopping or returning
does not revive it. Mechanism lessons remain repeatable independently of that
reminder, so the text cannot linger at a screen edge after travelling. Later rooms/levels omit these
control lessons. This is presentation scope, not a change to one-slot/input rules.

A shared button risks picking something up when the player wants to attack, or
spending scarce ammunition when they meant to throw a stone. Distinguish the
action-selection rule from how it is displayed: the rule is accepted, hint visuals
remain open.

**Implemented scheme, [#95](https://github.com/jlogicgames/edgard_in_kimeria/issues/95), revised by [#175](https://github.com/jlogicgames/edgard_in_kimeria/issues/175):**

| Input | Action |
| --- | --- |
| Action without an interaction direction | Sword attack, including while carrying. |
| Up + action, empty hand | Pick up the nearest eligible item or operate the nearest eligible mechanism; the smaller Tiled ID breaks equal-distance ties. |
| Up + action, carrying | Operate an eligible mechanism. |
| Down + action | Put down the held item; with an empty hand it does nothing. |
| Ranged while holding an object | Throw it. |
| Ranged with an empty hand | Fireball, if ammunition is available. |

Test directional conflicts with ladders and the touch stick, both handedness
layouts, and unambiguous target selection. The original behavior shipped on
2026-10-22; the interaction revision shipped on 2026-10-26. See [behavior and
evidence](DIRECTIONAL_CONTROLS.md); simulated-device checks remain distinct from
outstanding physical-device checks. Ladder arbitration uses the same input path (#99).

An earlier alternative used a highlighted nearby object and a labelled contextual
action, as in Zelda. It still conflicts with Edgard's sword during combat; a label
alone does not resolve intent. Do not infer intent from a hidden “enemy nearby” rule.

Comparisons: Super Mario World combines running/attacks and carrying on one button,
holding to carry and releasing to throw. Ocarina of Time labels its contextual
action and keeps the sword separate. Spelunky 2 uses down + attack to pick up/place.
Super Mario 3D World also uses hold/release for carrying/throwing. Edgard need not
copy release-to-throw: the author selected a separate throw command. Sources below.

Possible feedback includes a short device-appropriate prompt at one selected object,
target highlighting and an updated touch-button label/icon. Separately show when
ranged will throw rather than spend ammunition. Exact presentation is unapproved.

Preventing repeated activation means a held button after pickup must not immediately
place the item again. It is not a universal “one button can have only one consequence”
rule: a lever may operate several linked objects. Define fresh-press handling for
new actions during implementation.

## Ranged attack as a scarce resource

**Accepted direction:** ranged attacks are consumable rather than unlimited free
shooting. The author's reference is an item picked up and used once, like throwable
objects in Katana Zero.

The accepted limit is **three held charges**, with rare +1 contact refills (D27,
2026-10-25). This supersedes the earlier “three uses per entire stage” hypothesis.
A new game starts with one ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27), 2026-12-31; three before it); moving between levels carries the
remainder rather than refilling. The Forest has five authored refills ([the table](DIRECTIONAL_CONTROLS.md#fireball-refills-98)).
Full stock retains the pickup and shows a local hint; the HUD uses three icons
with missing charges darkened (a fourth while the healer's fireball is held, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)). Validate campaign supply and prices on real levels.

**Story origin (#340):** the fireball is a spark of the healer's own fire, given with the
silver thread; every refill found on the road is the same fire. The fire piece, told on entering
`forest-1-route` (D188), says it is not endless, which matches the scarcity above ([STORY.md](STORY.md)).

Required routes must remain possible without consumable ranged attacks. The player
chooses where to spend an advantage; empty ammunition must not block progress.
A thrown stone or torch need not share this economy; define each object's rules.

**Accepted:** death restores ammunition with room state. Uses spent in a failed
attempt return, so a retry does not become harder because of the previous mistake.
See the recovery boundary below.

<a id="collection-and-elixirs"></a>

## Collection and elixirs

| Collectible | Required? | Purpose |
| --- | --- | --- |
| Four tablet fragments | Required to complete the campaign. | Lift eternal night; one per stage. |
| Ingredients | Optional. | Healer elixirs that shorten boss fights. |
| Coins | Optional. | Payment for the elixir (6) and the boss fight's fourth fireball (5): the Forest's eleven coins buy both ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)). |

**Finds count at the level end (D274, [#980](https://github.com/jlogicgames/edgard_in_kimeria/issues/980), the author, 2026-12-12):** while the hero salutes at a level's end (D189) the picture shows how many of the level's lore pages and coins the run found, as "found/total" next to a page and a coin: for example page 1/3, coin 2/2. The total is shown on purpose: it tells the player that something was missed, at the cost of telling that the level holds a secret. Digits and icons only, standing on the portrait window's frame so they read on any background (the author's correction after playing it); no percentage, deaths or time; a kind the level lacks is left out, and the tutorial and the boss's level show nothing. It counts the level's cave side rooms with the level, and a coin spent at the healer is still a coin found. The way back to a level for what it missed comes with the world map ([#94](https://github.com/jlogicgames/edgard_in_kimeria/issues/94)). The hero is safe from the moment he reaches the exit: nothing kills him during the salute, which always ends in the next level ([D275](DECISIONS.md#d275-the-hero-is-safe-during-the-level-end-salute-987-2026-12-12-details-d189-d274), [#987](https://github.com/jlogicgames/edgard_in_kimeria/issues/987)).

**Accepted choice:** exploration and collection lengthen the route to a boss but
shorten the fight. Skip collection to reach it sooner and fight longer. An elixir
is not a condition for victory or story progress.

Balance compares the effort of both paths: optional challenges for help versus
fighting without it. A strong collection reward fits this intent.

The original's seven remedy components helped lift the curse. In the remake's
accepted direction, the tablet takes that mandatory role and ingredients offer
help along the way. Seven does not become a mandatory future recipe size.

The existing forest recipe is Bat + Mushroom + six coins of the whole Forest ([D227](DECISIONS.md#d227-the-healer-asks-a-fixed-price-in-coins-of-the-whole-forest-2026-12-11-amends-d6)). Its
elixir multiplies physical sword damage by three ([D317](DECISIONS.md#d317-the-boss-elixir-makes-the-sword-three-times-stronger-2026-12-24-amends-874); five before, ten before #874), reducing required swings from twelve to
four. Magical fireballs always remove two boss energy, so six landed fireballs defeat a
full-energy boss with or without the elixir. This does not increase starting ammunition. Since [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) (D262) the healer and the boss stand at the end of `forest-4`, the last level, and
both ingredients lie in it (the Bat in `forest-gorge`, the Mushroom in `forest-roots`); the coins lie in the earlier levels, so the healer's way back reaches across levels, and the silver thread pulls a
hero who has gathered everything straight to him ([HEALER.md](HEALER.md#the-way-back-across-levels-and-the-threads-pull-959-d262)).
These are current test-encounter values in [HEALER.md](HEALER.md) and
[BOSS.md](BOSS.md), not universal campaign values.

**Open:** stage/boss recipes, ingredient counts, fees, strength, returns for missing
items and each elixir's duration/scope. This document does not change the current
effect-retention rules on boss retries.

<a id="economy-proposals"></a>

### Economy: accepted direction and balancing

**Accepted direction:** coins are limited; the player chooses between an elixir
and extra fireballs. Ingredients enable elixirs; coins pay for help and
ammunition. **Built for the Forest ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), the author, 2026-12-18):** the Forest holds eleven coins, the elixir costs six
(`coinPrice`) and a fourth fireball for the boss fight five (`fireballPrice`), so a full collection buys both and the choice is what a short
collection gives up. The fireballs need no ingredient: a hero short of one can still buy them. Later stages' prices and income are decided
with their levels.

Use coins and ingredient items. A separate crystal currency is not selected.
The earlier surplus-coins proposal was not accepted. Higher jump and two rapid
strikes remain candidates; double jump is already selected as progression from
Steppe, rather than a freely purchased upgrade.

One currency creates a choice between simplifying a section with a fireball and
saving for the boss. Test the full-collection budget too: if it buys the entire
offering, revise income, prices or stock.

Define required/optional-route income, elixir price, ammunition price/purchase
limit and carrying cap per stage. Freely buying ammunition would undo “three per
stage”; explicitly balance total stock including purchases. The Forest's
fixed price (D227) does not automatically become the full-game shop rule.

Mobility changes the solution space: higher jumps can bypass supports and levers.
Rapid strikes change safe windows and fight duration. **Proposal:** test consumable
purchases against individual dangers first; consider those upgrades only with
separate authoring and checks of affected routes. They are not added capabilities;
Steppe/Fortress geometry must already account for the accepted double jump.

Purchases and refills must agree with room rollback. Death must not refund payment
while keeping purchased ammunition or allow farming repeatable coins. Specify
transaction boundaries and Continue behavior before implementation. The current
elixir encounter is unchanged and has no extra sales yet. A one-ammunition-purchase
limit per stage remains an example to test, not an accepted number.

<a id="death-and-saves"></a>

## Death, recovery and saves

Keep one-hit death, unlimited attempts and quick recovery at the current room's
entrance. Earlier rooms' progress remains secured within the run. Death and
continuing after closing the application have different recovery boundaries.

| Event | Rule |
| --- | --- |
| Death in a room | Restore its retry state, including ranged stock. Roll back this attempt's pickups; retain earlier secured progress. The silver thread pulls Edgard back to the room entrance under a death fade, except in the Swamp's black water, which lets nobody be pulled out (D359), and on the fifth death in a room, where a page of the book turns back instead ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142); [D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)). |
| First death of a New Game run | The healer's line that ties the silver thread, on the dialogue screen (`HEALER_FIRST_DEATH`, D81, D188). A flag is saved when it opens, so Continue never repeats it; New Game clears it; never on a later death, Restart Level or a collection return. A player who has not died by the first pre-boss meeting is told the thread there instead (`HEALER_TALE_THREAD_BOSS`, D188), which sets the same flag. |
| Fifth death in a room | Once per room or cave (the locations between portals; each counts its own deaths, in memory only: Restart Level and Continue count again, deaths in different rooms never add up): the book opens on the child's drawing of Edgard lying dead and "No! Not like that!", and the page turns back, in place of the thread ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), [D276](DECISIONS.md#d276-the-childs-page-comes-on-the-fifth-death-in-each-room-992-2026-12-12-amends-d217)). The room restores as on any death. |
| Entering `forest-1-traps` or `forest-1-route` | The healer's one-line piece on the witch's traps or the fire gift, once per New Game, only on the room change (`tale` property, D188); a flag each is saved when it opens, like the first-death flag. |
| Entering `forest-1-tree`, `forest-swing` or `forest-wolfrun` | The book's chapter of the level (`tale=chapter`, [D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)), once per New Game; reading or skipping returns to the room. |
| Entering `forest-flight` | The healer's tale of the tablet (`tale=tablet`, D308), once per New Game, only on the room change; a flag (`tablet-tale-told`) is saved when it opens. |
| Healer's way back, the thread's pull | A collection return or the offer after ten boss deaths leads to the last room, in this level or an earlier one, from which what is lacking can still be gathered, not to the first room; the run remembers the coins it took in each level it left (`RoomSave.earlier`). Once the price and both ingredients are secured, the silver thread pulls the hero to the healer on entering the next main-route room, under the black of the death fade, with no blow ([HEALER.md](HEALER.md#the-way-back-across-levels-and-the-threads-pull-959-d262), D262). |
| Successful room exit | Secure results; remaining stock becomes the next room's starting stock. Entering a room saves ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)). |
| Level completion | Automatically save the next level's start, then show the map of Kimeria, then load the level; after the guardian the map leads to the Swamp and the ending follows ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)). |
| Continue after closing the game | Open the last room entered, at its start, as a death in it would (D226). |
| Restart Level | Restore level-entry state under the existing contract, distinct from a room retry. |

A failed attempt rolls back ammunition expenditure and collection together with
refill-source state, preventing duplicated resources. A healer collection return
uses its corresponding secured boundary in [HEALER.md](HEALER.md#state-policy),
rather than unconditionally resetting the entire previously traversed level.

Death to control (D3, measured and pinned by `KimeriaGameDeathTimingTest`, [D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)):
a death with a visible cause gives control back after **0.967 s** (58 frames at 60 Hz; it was 1.117 s
before the thread), a fall into a pit after **0.417 s** (unchanged), the Swamp's black water after 0.98 to 1.03 s from its surface ([D359](DECISIONS.md#d359-the-swamps-black-water-drowns-the-hero-at-its-surface-1267-2027-01-01-amends-d3-d81-and-d338-for-the-swamp); its fifth death in a room 2.35 s), except that the fifth death in a room, a blow or a pit, takes **1.883 s** once per room, for the page to be read ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)). The thread replaced the camera pan
and the appear clip; it adds no time.

Updated [D3](DECISIONS.md#d3-death-resets-the-current-room-and-respawn-is-instant)
and [ROOMS.md](ROOMS.md#replay-budget-70) target 5 to 10 seconds of mastered
traversal between recovery points, 20 at most ([D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19)). This authoring replay budget is not a player
timer. Preserve historical measurements
with their original conditions. First learning has a separate roughly 60-second
hypothesis, including observation and attempts.

**The pause menu ([D191](DECISIONS.md#d191-the-pause-menu-keeps-the-tale-so-far-775-2026-12-04-amends-d133-d186)):** Resume, Restart Level, Tale so far, Exit to Menu, on the right leaf of the book beside the paused room drawn in ink ([D326](DECISIONS.md#d326-the-pause-is-a-page-of-the-book-the-room-becomes-an-ink-drawing-1224-2026-12-28-amends-d191-d208-d214-d217)). "Tale so far" is always on the menu and opens the whole book over black, seventeen spreads of two leaves and before them the map of Kimeria ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)), one spread at a time (back: Left, Backspace, the pad's left or a tap on the lower left third; on: Right, Enter, Space, the pad's right or A, or a tap elsewhere on the picture; Esc, the system Back, Start, the pad's B or the cross at the top right leaves; [D320](DECISIONS.md#d320-the-book-has-one-pair-of-arrows-and-one-set-of-controls-1212-2026-12-28-amends-d77-d118-d196-d217)). Leaving returns to the pause menu on the same row, with the level paused as it was. Since [D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199) every leaf is in the book from the start: the opening's four, the eight lore pages, each page on its fixed leaf in the order of the tale (pages 1 and 2, 3 and 4, 7 and 5, 8 and 6 on the eighth to eleventh spreads, after the opening and the healer's first pieces, [D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328)), whatever order they were found in, and the three chapters the book tells in `forest-1-tree`, `forest-swing` and `forest-wolfrun` ([D192](DECISIONS.md#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41), [D293](DECISIONS.md#d293-every-silent-seam-of-the-forest-has-a-spread-2026-12-16-amends-d192)), and among them, in the order of the story, the healer's pieces ([D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215)), each torn out until the run has told it (author, 2026-12-05; the later regions' chapters join it when their seams exist, [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)). A leaf the run has not been told or found is a torn-out leaf (the ragged stub at the spine and the next leaf behind it, a little darker; under the last leaf, 34, the bare board of the binding, [#1288](https://github.com/jlogicgames/edgard_in_kimeria/issues/1288); [D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215)) with no story text, so the player sees that pages are missing, and never reads a later part of the story. Every leaf, torn ones too, shows its page number `n / 34` ([D215](DECISIONS.md#d215-every-leaf-of-the-book-carries-its-page-number-920-2026-12-09-amends-d200)). The reader opens on the spread of the first page found that the player has not read, else on the spread the player last had open in this run (the first spread on the first visit and after a New Game or leaving the run).

**Lore pages ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777)):** eight optional pages: pages 1 and 2 lie on short ledge chains in `forest-1-deadfall` and `forest-fissure`, pages 3 to 6 in the caves `forest-burrow-cave` (`forest-2`), `forest-tumble-cave` (`forest-3`), `forest-roots-cave` and `forest-pale-cave` (`forest-4`) ([D283](DECISIONS.md#d283-forest-4-gets-six-caves-and-each-page-lies-in-one-place-960-2026-12-13-details-d205-d209-d261-d277-d278-amends-d230-and-d243)), and pages 7 and 8 in the wolf dens of `forest-3` and `forest-4`, pits that the hero may fall into ([D306](DECISIONS.md#d306-the-wolf-dens-a-pit-you-fall-into-a-burrow-of-hell-two-new-pages-995-2026-12-18-amends-d205-d209-d296-d199-d200-d215-d188-d261)). A page is picked up like a coin (kept at a checkpoint or a level change, lost with the room if the hero dies first, forgotten with the run), costs no time and opens nothing at once: it fills its own leaf of "Tale so far" (the leaf is a torn-out one until then, [D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)), and a small page mark shows on that row until it is read. A page has no HUD slot and no flight: the top HUD shows only the coins and the ingredients ([D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)). A page only deepens the opening, except page 4, which also tells the broken tablet ([D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)). A page is never a beat of D105; the two on the way are off the required route, and a cave's or den's page lies as [ROOMS.md](ROOMS.md#lore-pages-d194) says.

Current persistence is documented in
[D8](DECISIONS.md#d8-main-menu-has-continue-and-new-game) and
[DEVELOPMENT.md](DEVELOPMENT.md#game-state-progress-and-saves).
It saves the room last entered with the inventory and, in the boss's room, the elixir (D226). Beside that, it saves the narrative state: whether this
run's healer has said the first-death line (D81) and the witch, fire, den and tablet pieces (D188, D306, D308), how many deaths the run has had, up to the fifth (D217), and which spreads of the tale the run has been told, lore pages included (the bitmask behind "Tale so far", [D191](DECISIONS.md#d191-the-pause-menu-keeps-the-tale-so-far-775-2026-12-04-amends-d133-d186)). The save is written at every room entry ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)).

**Open for the campaign:** persistent tablet progress and how Continue restores
resources budgeted across several levels. Whether progress can be reconstructed
from the reached level or needs a format extension is a separate decision.
Ingredients, coins and fireballs already survive a quit (D226); the forest's piece of the tablet is shown in the boss's victory scene only and is never saved (D308), so persistent tablet progress waits for [#136](https://github.com/jlogicgames/edgard_in_kimeria/issues/136) and [#127](https://github.com/jlogicgames/edgard_in_kimeria/issues/127).

## Later mechanism and enemy ideas (author requests, 2026-11-05)

Requests, not accepted rules.

- **Floor pressure plate** ([#237](https://github.com/jlogicgames/edgard_in_kimeria/issues/237)):
  a plate that activates a door like a lever (Prince of Persia style), for the castle-fortress
  stage. Open design points: when the plate is released, does the door stay open or close
  again; the D26 recovery rules (a required door must not become unreachable); and linking by
  Tiled `target` like the lever.
- **Enemy readability** ([#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240)):
  an enemy winds up before an attack, with a pause that lets the player run away, and
  notices the player as in Broforce. This follows the warning rule of D7 and relates to
  [#138](https://github.com/jlogicgames/edgard_in_kimeria/issues/138) (bosses) and
  [#104](https://github.com/jlogicgames/edgard_in_kimeria/issues/104) (forest mechanic with an
  enemy or hazard). **Done** (D171, D173, 2026-11-30).

## Forest monster ideas (author requests, 2026-11-13)

Requests, not accepted rules. Numbers (speeds, ranges, cooldowns) are chosen when a monster is
built and then recorded in `DECISIONS.md`. Every monster follows the warning rule of
[D7](DECISIONS.md#d7-traps-are-deterministic-puzzle-elements) and the readability request
[#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240): a visible reaction before
the attack, so the player can run away or act first. A monster that never reacts to the hero and only walks or flies its
route (the bat, the mosquito swarm) needs neither: its constant patrol is the warning
([D173](DECISIONS.md#d173-walking-monsters-are-their-own-warning-the-forest-mobs-walk-their-ground-and-notice-the-hero-240-2026-11-30-amends-d58-d100),
[D151](DECISIONS.md#d151-the-forest-mosquito-swarm-it-flies-like-the-bat-the-sword-only-scatters-it-and-a-stomp-kills-the-hero-645-240)).

All ground monsters patrol back and forth along their own path, and switch to the reaction
below when the hero enters their awareness area (the hearing range).

| Monster | Size and movement | Behavior |
| --- | --- | --- |
| Beetle | About half the hero's height. Crawls to and fro along its path. | Hears the hero in its awareness area, reacts and runs at the hero; explodes when it gets close. Built: the card below (D100). |
| Spider | Same patrol and chase as the beetle. | Bites and kills instead of exploding. Built: the card below (D102). |
| Snail | Slow. Crawls along its path like the others. | Sees the hero and spits at them; a long reload between shots. Built: the card below (D106). |
| Flying beetle | A beetle in flight that flies to and fro along a level line, rising over a ledge or a low rock in its way (asked for as "looks like a bat, flies around on its own"; its card sets the look and the flight). | Explodes near the hero. Built: the card below (D145), met in `forest-roost` ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)). |
| Wolf | Fast runner, faster than the hero. Trots to and fro along its path, or leaps a route of steps and gaps. | Sees and hears the hero, sprints after them and bites in a long, low lunge; answers a jump and a swing; the most dangerous Forest monster. Built: the cards below (D115, D158). |
| Mosquito swarm (author's request, 2026-11-25) | A cloud of mosquitoes. Flies like the Bat: straight to and fro along an authored horizontal or vertical trajectory; it does not react to the hero. Built at half the Bat's speed (the author's playtest, 2026-11-27). | Touching it kills, and so does landing on it (a stomp kills the hero, not the swarm). The sword only scatters it a little and it gathers back; only a thrown stone, a thrown torch (added with the card's approval) or a fireball kills it. Jump over it or go around it. Built: the card below (D151), met in `forest-hollow` ([#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645)); it returns in the Swamp, [#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646). |

Three more are designed for the longer Forest ([D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219)): the magpie, the hedgehog and the owl (cards below). All three are built (D240, D241, D250); the owl's rooms come with [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958).

The inherited RedMob and Bat keep their behaviour, frames, timing and boxes and were redrawn on 2026-11-21 in the danger
family with a red of their own, apart from the bugs' crimson and rose (colours: [ART_DIRECTION.md](ART_DIRECTION.md), section 1,
Danger). The red mob is a hooded whip brigand in wine and scarlet with glowing eyes; its wind-up raises the whip in front, then
cocks it behind the hood with the eyes flaring white, and the strike throws the lash out to the end of its attack box. Its
idle frames now stand on the floor line (they hung 5 px above it). The bat is a sooty, red-eyed bat with scarlet-boned wine
wings; its sheet grew from 80x72 to 80x80 so the four death frames, read 16 px tall from y 64, are whole (they were cut at
row 8). Grids: `art/objects/enemy/red-mob.grid`, `art/objects/enemy/bat.grid`; export and checks: `tools/enemy_sprites.py`,
`tools/test_enemy_sprites.py`.

**Their bodies (D101).** A bat killed in the air falls while its death frames play and lies on the floor below, on its side with
one wing spread flat and its eyes shut; over a pit nothing stays. It is soft, so it lies still when somebody passes (D291). A red mob ends its death clip as a
low heap in its hood and tunic and stays so; it is soft too and lies still. Both are harmless,
crumble under the sword or a stomp and burn under a fireball or a thrown torch, like every body.

**Since 2026-12-01 the forest boss is an ancient treant** ([D174](DECISIONS.md#d174-the-forest-boss-becomes-an-ancient-treant-at-twice-the-size-with-drawn-attacks-and-a-platform-lift-699-2026-12-01-amends-d4-d13-d157),
#699; redrawn from scratch in 2026-12, D203): about twice the old boss's size, dark wine-umber bark under big antler branches, a glowing
yellow-green mouth and eyes. It sweeps a branch arm low at the knees (jump it or step back), counters with a tall crescent
(back off), stamps the rocks down, plunges its arm twigs into the soil for the roots, flares its core for the blow, and rears up
to lift the room's platforms 32 px out of reach for 6 s. The paragraph below is kept as the record of the warlord it
replaced: the sweep's and the counter's timings and answers still hold for the treant, the art, the axe, the boxes and the
reach do not ([BOSS.md](BOSS.md), "The treant, its attack frames and the platform lift").

The forest boss and the YellowMob were redrawn the same way on 2026-11-21 (colours: [ART_DIRECTION.md](ART_DIRECTION.md),
section 1, Danger), with the same frames, timing and boxes. The boss was then a horned warlord in blackened iron and a mulberry tabard
with a long-hafted bearded axe (crescent edge with a lit bevel, a beard hooking down, the eye round the haft, a back spike).
His axe has two attacks that read apart. The normal attack, which starts when the hero touches `NORMAL_BOX`, is low and level: he draws
the axe back to his hip, crouches with it behind his heel (0.31 s, 0.47 s with the longer-warnings assist; the eyes stay red), then sweeps it at knee height through
`NORMAL_BOX`; the hero steps out of reach or hits him before the crouch, which interrupts it (D157). The counter, which follows every landed
sword or fireball hit, is high and overhead: during its invulnerable, orange 1.15 s warning (1.725 s with the assist, [D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)) he raises the axe straight up over
his horns, then lets it hang down his back with the eyes white, then chops down in front through `COUNTER_BOX`, chest to
knee height; the hero jumps and retreats out of reach before it lands (1.35 s after the hit, 1.925 s with the assist) and strikes back during the recovery. At rest
he sits on the ground, one knee up, the axe standing beside him, and he dies to ash. The YellowMob is a hunched,
skull-masked charger in oxblood hide with a yellowed bone mask; its idle frames now stand on the floor line (they hung 4 px
above it), and it falls face down with the whole mask, horns along the ground. Both bodies lie a pixel inside their body hitboxes on every live frame, the YellowMob's drawing covers every row and
column of its hurtbox, and the warlord's axe reached each edge of its attack box on the active frames and left the body box on no
other frame that hurt (D10; the treant's trails are measured the same way, `tools/test_enemy_sprites.py`). Grids: `art/objects/enemy/boss.grid`, `art/objects/enemy/yellow-mob.grid`.
A killed YellowMob stays face down on that last frame as its body (D101): soft, it lies still, and crumbles and burns like the red mob's.
The boss leaves none.

**The boss's fight ([D157](DECISIONS.md#d157-the-forest-boss-gains-rocks-roots-a-blow-and-poise-625-amends-d13-2026-11-28), amends
D13).** Besides the sweep and the counter the boss has five special attacks. Three are built on Forest elements the player
already knows: falling rocks, roots from the ground and a blow round itself; where the hero stands decides which of the
three comes. The platform lift ([D174](DECISIONS.md#d174-the-forest-boss-becomes-an-ancient-treant-at-twice-the-size-with-drawn-attacks-and-a-platform-lift-699-2026-12-01-amends-d4-d13-d157))
runs on its own clock and takes the platforms from a hero on the floor; every third special chosen otherwise is the beetle
summon ([D175](DECISIONS.md#d175-the-forest-boss-summons-three-flying-beetles-713-2026-12-01-amends-d157-d145-d146)). Never
chance, and a hit cannot interrupt the committed sweep or any special. Cards and numbers:
[BOSS.md](BOSS.md#special-attacks-and-poise-625-d157).

The boss's head is not a standing perch ([D204](DECISIONS.md#d204-the-forest-boss-answers-a-fourth-head-stomp-with-a-blast-2026-12-05-amends-d13-d157-d174)): the stomp bounce works three times in a row, then the boss tells for the third
bounce (it stands still, its core flares white, specks are drawn in) and the fourth stomp is answered by a lethal blast
(an ellipse 160 x 72 px round its body, an explosion in the blow's palette). The hero steers away, lands elsewhere or hits it;
the longer-warnings assist doubles the tell. Card: [BOSS.md](BOSS.md#the-head-stomp-blast-d204); checked in the running game and accepted by the author, 2026-12-05 ([#851](https://github.com/jlogicgames/edgard_in_kimeria/issues/851), closed).

Their warning, attack and death effects (the beetle's built, D100, the spider's, D102, the snail's, D106, and the flying beetle's, D145; the wolf's, D115, built and placed in `forest-glade`, #331) are listed in [#398](https://github.com/jlogicgames/edgard_in_kimeria/issues/398).
A monster killed without bursting leaves its body, in a pose that differs from the living monster. A body rocks only if it
lies on something hard and round (a shell, a wing case, stiff spines, a curled chitin belly): it sways when anyone passes
(D119, D291: about 25 degrees, 3.5 s; the beetle, flying beetle, snail, hedgehog and spider). A soft body lies still (the wolf,
owl, magpie, bat and both mobs). A new monster's card says which it is. Either way, also while it still falls, the sword or a stomp crumbles it, a fireball or a thrown torch burns it and flies on, and a stone flies through it
([D101](DECISIONS.md#d101-monster-bodies-a-monster-killed-quietly-leaves-its-body-posed-apart-from-the-living-which-reacts-to-the-hero-and-is-finished-by-a-weapon-327-240-398);
which monsters and how: the list in D101). The bodies are built for the beetle, the flying beetle, the spider, the snail, the
wolf, the Bat, the RedMob and the YellowMob; the mosquito swarm and the boss leave none.

### Beetle card (built, [D100](DECISIONS.md#d100-the-forest-beetle-a-kamikaze-that-hears-commits-and-bursts-monsters-notice-in-body-language-and-are-met-in-play-327-240-398), [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327))

**Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking past a beetle that has committed gets the hero out only with the assist; in `forest-fissure` it dies at 24 of 28
crawl phases and in `forest-1-guard` the floor route jumps it.

A kamikaze, after the Broforce suicide mook: it never bites, it hears the hero, runs up, commits and bursts where it
stands. It is the template for the flying beetle ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330))
and for the notice beat of every monster that reacts to the hero ([#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240)). Like
every new monster it is met in play, with no teaching room and no hint text. Numbers are the built values (D100); the hero's are
the current ones (D166, D168, D169), re-measured on 2026-12-04 under [#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732) with
`BeetleTest` and a scripted check of the jump and the stomp at 60 Hz: run 129 px/s, hitbox 14×28, drawn up to 39 px tall, jump feet rise 77 px
(launch 335.4 px/s under 758.5 px/s², 0.88 s in the air), sword box 22 px beyond the hitbox front, live from 0.2 s of a 0.5 s swing
([D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)).

| Item | Proposal | Why |
| --- | --- | --- |
| Size and look | 24×16 frames, ten in one strip (`crawl1`, `crawl2`, `look`, `wiggle`, `crouch`, `air`, `brace`, `bright`, `white`, `dead`), 14 colours with transparency, 15 with the moon rim (limit 16); drawn about 14 px tall with legs; a dark crimson shell with a rose glint, a near-black head, a glowing `ff6b57` eye and dusty-rose legs (the danger family, #236; green-bronze before); body hitbox `rect(1, 2, 22, 14)`, feet on the floor line | about a third of the hero's 39 px (D168); slightly larger than the drawn body (D10); no reserved hue at rest |
| Contact | **harmless**: no hurtbox; touching or walking into it never kills | only the burst kills, so every death has the one cause the player saw winding up (D5) |
| Patrol | crawls 24 px/s to and fro inside its authored range (Tiled `offNeg`/`offPos`, as the mobs), turns at the ends, never leaves the range, not even in a chase | the author controls where it can burst, so safe spots and the exit are authored (D7, D26) |
| Awareness ("hearing") | the hero's hitbox centre within **96 px** of the body centre horizontally, either side, and the hitbox overlapping the band from the beetle's floor line to 48 px above it; lost beyond 144 px or after 1.0 s out of the band | six tiles: the player sees it well before it hears (read distance about 320 px, D71); the band keeps a hero on a ledge above from pulling it |
| Notice beat (#240) | **body language, no mark over its head**: it stops, raises its head and wiggles its antennae (`look`, `wiggle`, `look`, `wiggle`, 0.1 s each), crouches (`crouch`, 0.06 s), hops on the spot (`air`, drawn 2 px up, 0.1 s; the hitbox stays), lands (`crouch`, 0.04 s), then runs: **0.5 s** in all, not scaled by the assist. Heard: its own call, `beetle_notice`, a dry double click | the reaction is the creature's own, as in a fairy tale (the author rejected a "!" mark); the same pattern holds for every monster that notices the hero: an in-body reaction and a call in its own voice, no shared marker or alert sound; information, not the lethal warning (D7 scales only the warning) |
| Chase | scuttles at **70 px/s** (crawl frames twice as fast) until it is at its range edge (it waits there, facing the hero) or close enough to commit | slower than the hero, so running away always works |
| Trigger | the hero's hitbox touches the body hitbox grown by **8 px** left and right, at body height. A hero above it (jumping over) does not trigger it | close, as a kamikaze is; the blast reaches 40 px either side, so from the trigger the hero needs 21 px (0.16 s) to get out, 29 px (0.22 s) from contact |
| Wind-up (D7 warning) | the beetle commits **on the spot**: it stops, braces and bursts after `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, sampled once: **0.4 s, 0.8 s with the assist**, whatever the hero does. Seen: the body shakes (1 px) and blinks between its own colours and a bright frame, faster and faster, then goes **white** for the last 0.12 s; pale specks are born on the rim of the burst's dome and drawn in to the body, so the reach is read on the particles ([D149](DECISIONS.md#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136)). Heard: `beetle_windup` | the shared warning, so the assist applies (#240's item); 0.4 s leaves little after the escape run: a hero at the trigger must start running within 12 frames (0.20 s) of the commit, 37 frames (0.62 s) with the assist (`BeetleTest.theRunMustStartWithinTwelveFramesOfTheCommitAndTheAssistGivesMore`); accepted with D172 |
| Burst | it kills in the dome it is seen in ([D149](DECISIONS.md#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136)): a **half ellipse on its floor line, 40 px out to either side and 32 px up**, centred on the body; the hero's hitbox is tested **once**, at the instant, through `player.collidedWithActor(false)` (as D47); the beetle is gone. Seen (D136): a white flash with a hot core (both half glows lying on the floor), a halo of 32 dots that runs to the rim of the dome, the flat spray, 14 embers in the eyes' colour, 8 flung shell chips and grey steam, all inside the dome, about 0.6 s. Heard: `beetle_pop` (a pok, a crack, a thump and a hiss, -16.5 dBFS). Felt: a 3.5 px, 0.25 s shake through `ScreenShake` (off with the Screen shake option), whenever the hero survives it, at any distance ([D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)); no hit-stop | low and wide, unlike the 64×64 stump and bomb blasts: outside the dome is safe, its upper corners and above it included (a jump keeps the feet above 32 px for 0.68 s) |
| Fireball, thrown stone | the **only kill**: in any state, wind-up included (the one save after it commits), it dies without bursting (below). The stone stops and drops (D39), the fireball is spent | the safe answer costs ammunition or a stone; the fireball's and stone's own hit effects play as on any enemy |
| Sword, stomp | the sword, in any state (calm, noticing, chasing or winding up), and a stomp on a beetle that has not triggered make it **burst at once, with no wind-up**; the hero is inside the dome (the sword reaches 22 px, so at most 33 px from the beetle's middle against 40 px of dome, `BeetleTest.theSwordAtTheTipOfItsReachStillCatchesItsHero`; the stomp stands on it), so melee kills the hero. A stomp on a triggered beetle bounces the hero off, no kill. No blood (D65 does not apply) | the author's rule: melee is punished; the bounce off a winding-up beetle throws the feet above the dome's 32 px from 0.07 s to 0.80 s after the stomp |
| Death (fireball, stone) | flips onto its back (`dead`, a 4 px hop over 0.2 s) and **stays as a body** (D101); a pale poof of 12 puffs starts 0.08 s after the hit, once the fireball's flash is spent, and five shell chips are knocked out to the floor; the kill sound `bounce` | a kill reads as a kill without a burst, and the body keeps reading after the fireball's ring |
| Body (D101) | the `dead` frame holds 0.3 s, then cross-fades over 0.6 s into the same frame in the live palette, ink and rim (`monster-beetle-body.png`, D117); harmless, blocks nothing, counts as defeated; sways on its low corner (first peak 24.9°, 1.8 swings a second, still in 3.5 s; its top goes 5.9 px, D291) when any actor (the hero, a monster, the boss) moves within 6 px, also while it falls; only the sword and a stomp (with the normal bounce) crumble it and a fireball or a thrown torch burns it (0.3 s) and flies on, unspent; a stone and every other thrown object fly through it, leaving it whole (D119); gone after a reset or when the hero leaves the room | its pose, on its back, tells it from a live beetle; it keeps the live palette, measured as active (D117) |
| Traps and other enemies | the burst hurts only the hero; traps do not hurt the beetle; it does not light stumps or roots | one new element at a time (D72); chaining blasts is a later room idea |
| Rollback (D3, D6) | a death resets it to its authored spawn, direction and calm state; a killed or burst beetle (and its body) stays gone in a passed room and on a healer revisit; one left winding up when the hero exits comes back calm at its spawn | the enemy rules as they are; no room-state snapshot is needed |
| Authoring checks | the range plus 40 px either side lies inside the room on a floor without gaps; the blast's dome at any point of the range never reaches the room entrance body, the `RoomExit` or a `Checkpoint`; no beetle range in front of the forest-2 rubble at x 96 to 128, where its outline falls to 0.21 (the active floor is 0.28) | every retry is survivable and the exit stays reachable (as D46, D47) |

Effects are particles on `KimeriaParticleSystem` (`effects.BeetleFx`, one per level, like `FireballFx`); the only sprite is
the beetle's own sheet (`assets/images/objects/monster-beetle.png`). Contrast of the ten frames (`tools/check_contrast.py`
metrics at the seven RedMob and YellowMob spawns of the three maps): outline 0.329 (`look`, `wiggle`) to 0.515 (`white`),
above the active 0.28; the gate measures every placed `Beetle`. Code: `entity/enemy/Beetle.java`; tests: `BeetleTest`,
`BeetleFxTest`, `RemainsTest` (D101), `AllocationBudgetTest.beetleThroughTheRealLevel`. The body keeps the live palette since D117 and is measured
as active where a beetle can die (outline at least 0.501). Placed (#327, cards approved 2026-11-18): introduced in `forest-1-guard`
past the tunnel (it crawled at the sound tree's foot in `forest-1-tree` until that room became a reward room, #500) ([rooms/forest-1-guard.md](rooms/forest-1-guard.md)); repeated in forest-2 on
the exit ledge of `forest-fissure` ([rooms/forest-fissure.md](rooms/forest-fissure.md), approved by the author 2026-11-18).

### Spider card (built, [D102](DECISIONS.md#d102-the-forest-spider-it-hears-notices-and-pounces-at-where-the-hero-stood-make-it-miss-then-strike-328-240-398), [#328](https://github.com/jlogicgames/edgard_in_kimeria/issues/328); climbing and the silk drop, [D103](DECISIONS.md#d103-the-forest-spider-climbs-and-drops-a-route-of-floors-walls-and-a-silk-thread-two-strikes-one-tell-483-328), [#483](https://github.com/jlogicgames/edgard_in_kimeria/issues/483))

**Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** rushing the `forest-1-spider` spider wins when the swing is pressed with it 26 to 45 px away (7 to 38 px with
the assist; at 60 frames a second the commit comes 43 to 46 px away at every skitter phase, so every press from the commit on is in the window; D172 recorded 58 px as the
upper end), and walking on along the `forest-1-route` slab is bitten (step back at each wind-up, jump early, or leave over the ladder's side).

The beetle teaches "never melee it, get clear"; the spider teaches the opposite. It pounces at the spot where the hero stood,
from further than the sword reaches, then lies flat and harmless while it recovers: make it miss, then strike, or meet its
leap with the blade at the right moment. It is the first monster whose melee answer is a matter of timing, and it is not the
RedMob (a whip at contact range, lethal contact, no notice). Like every new monster it is met in play, with no teaching room
and no hint text. Numbers are the built values (D102, with the wind-up halved by [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)); the hero's are the current ones
(D166, [D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)), re-measured on 2026-12-04 under [#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732) with `SpiderTest`, `Forest1SpiderTest` and
scripted heroes at 60 frames a second on the `spider-test`, `spider-drop` and `forest-1-spider` rooms: run 129 px/s, hitbox 14×28 (drawn 39 px tall, D168),
a standing jump rising 77 px in 0.9 s, the sword box 22 px past the hitbox front, 12 behind and 18 above the body top (46 px above the floor), swung on the floor
only, the swing 0.5 s with the blade live from 0.2 s, the hero stopped while swinging.

| Item | Built | Why |
| --- | --- | --- |
| Size and look | 32×16 frames, nine in one strip (`crawl1`, `crawl2`, `rise`, `tap`, `crouch`, `leap`, `bite`, `recover`, `dead`), 12 colours, 13 with the moon rim; a dark crimson abdomen with a rose chevron of stitches, a smaller head with two glowing `ff6b57` eyes and pale fangs, eight dusty-rose legs with high knees (the danger family, #236; plum and tan before), all rooted on the cephalothorax (four near, four far); drawn about 13 px tall; body hitbox `rect(2, 3, 20, 13)`, feet on the floor line | about half the hero's 28 px body (a third of his 39 px drawn figure), like the beetle; the high-kneed legs make a silhouette no other sprite has; no reserved hue |
| Contact | **harmless**: only the fangs kill, during the leap and the bite | every death comes from the wind-up the player watched (D5, D7) |
| Patrol | it **skitters**: 48 px/s for 0.3 s, still for 0.3 s, inside `offNeg`/`offPos`; it never leaves the range on foot, but its leap may go up to 48 px past an end over floor (#497) | the stop-and-go reads as a spider; the range is the authored safe line |
| Awareness ("feels the ground", D103) | the hero's centre within a **144 px circle** around its body's centre, in its room, through walls and floors; lost after **1.0 s beyond 192 px** | a hero above or below is noticed; hearing never kills, and the whole route is on screen |
| Notice beat (#240) | **body language, no mark**: it rises tall on its legs (`rise`, 0.1 s), drums the ground with a raised foreleg twice (`tap`, `rise`, `tap`, `rise`, 0.08 s each) and settles (`crawl1`, 0.08 s): **0.5 s**, not scaled by the assist. Heard: its own call, `spider_notice` | D100's shared pattern: the creature's own reaction and its own voice |
| Chase | **85 px/s**, crawl frames twice as fast; it waits at its range's end, facing the hero | faster than the beetle (70), slower than the hero (129): running away always works |
| Commit | the hero's hitbox touches the **pounce box** (from the body's middle to **48 px** past its front, from the floor line to 8 px above its top); the target is **locked**: the hero's centre at that instant, clamped into its range and never behind it | a melee collider authored once (D10); the locked target makes the dodge the same every time (D7) |
| Wind-up (D7 warning) | `TrapWarnings.duration(BITE_WARNING_SECONDS)`, sampled once: **0.25 s, 0.5 s with the assist**. Seen: the `crouch` frame (forelegs raised, fangs open), drawn 1 px back from the hero; pale **silk glints** (60 a second) run along the floor from its fangs and gather on the landing spot. Heard: `spider_windup` (`_long`) | the hero needs 10 px (five frames, 0.08 s) to step out of a locked bite, leaving 0.17 s of the wind-up (0.42 s with the assist); a step back started up to 0.38 s after the commit (0.63 s with the assist) still misses, since the fangs land 0.25 s after the wind-up; at the shared 0.4 s the dodge would have 0.32 s to spare |
| Leap and bite | a **0.25 s** low leap (a 6 px arc; the body moves) to the locked spot, a silk line left in the air, `spider_leap`; then the `bite` frame for 0.1 s with two fang glints and floor dust, `spider_bite`, hit or miss (D93). The fang box (inside the drawn head and fangs) is lethal during the leap and the bite, swept every frame. A solid in the way (a wall, a crate, a block) stops the leap and, when the fangs reach him, it bites against it (otherwise it holds); a bite due on the bite's last frame lands before the recovery | the act is seen and heard, hit or miss; nothing leaps through a wall |
| Recovery | **0.6 s** in the `recover` frame, flattened and harmless, not scaled by the assist; then the chase again, and a full new wind-up for each pounce | the punish window: the reward for making it miss |
| Fireball, stone, torch | kill it in any state, the leap included; it leaves its body (D101); no blood (D99) | the safe answer costs a charge or a stone |
| Sword | kills it in any state, with the light spray of D65, and leaves the body. A trade only by timing: rushing during the wind-up works for a hero who goes at once and presses with it 26 to 45 px away (7 to 38 px with the assist; see the note above); a blade that is out when it arrives meets it (it comes out 0.2 s after the press, D169); a swing that ends before it lands, one still winding up, or none, is a bite; after a miss the recovery is a free kill | timed melee, the spider's new decision |
| Stomp | kills it in any state with the normal bounce, and leaves the body; jumping over a leap and landing on the recovering spider is its natural use: a straight jump pressed from the commit to 0.38 s after it (0.63 s with the assist) leaves the fangs underneath and lands on it, unbitten | a low, flat creature is stompable |
| Same frame | a bite that reaches the hero lands at the start of the spider's next frame, so a killing hit on the same frame wins | as the boss rule: an interruption wins a tie |
| Body (D101) | `dead`: on its back, round belly down, eight legs curled up. The active frame holds 0.3 s, then cross-fades over 0.6 s into `monster-spider-body.png` (the live palette, ink and rim, D117); sways like the beetle's (D291), for any actor passing, also while it falls; the sword or a stomp crumble it into crimson and rose chips, a fireball or a thrown torch burns it and flies on; a stone flies through it (D119); the swing that killed it does not crumble it | the pose tells it from a live spider (48.3 % of the silhouette differs from its closest live frame) |
| Traps, other enemies | the bite hurts only the hero; traps do not hurt it | one new element at a time (D72) |
| Rollback (D3, D6) | a death resets it calm at its spawn; killed, it stays gone with its body in a passed room; one left mid-pounce comes back calm | the enemy rules as they are |
| Authoring checks | on the 32×16 spider whatever the Tiled object's size: the range inside the room on gapless floor; no standing place (the entrance body, the `RoomExit`, a `Checkpoint`) inside the pounce box at any point of the range, facing either way (`Spider.problem`) | the hero never enters or stands in a pounce |
| Route (D103) | authored as a Tiled **polyline** of type `Spider`: level pieces are floors, upright pieces along one face of a static solid are walls, an upright piece over open air at either end, hanging from a floor's end, is a silk thread to the floor below (at most 112 px). A box with `offNeg`/`offPos` is the floor-only spider above | the route decides its abilities, so a room meets one new ability at a time (D72) |
| On a wall (D103) | it skitters and chases along the route, climbing at 64 px/s and coming down at 85 px/s, head along its motion, belly against the face, legs spread up and down it (`wall1`, `wall2`; the notice in `walltap`); corners are a one-frame quarter-turn snap. **It never strikes from a wall**: a hero below draws it down to the floor, where the pounce applies | travel never kills; the climb is slower than the hero runs |
| Silk drop (D103) | at the lip of its floor, when the hero touches the **drop box** (the 8 px column its fangs sweep, lip to thread's end): it hangs head down over the edge (`hangwind`, drawn 1 px up) for the same bite warning, **0.25 s, 0.5 s with the assist**, with glints running down the column and `spider_windup`; then it **drops at 384 px/s** (`spider_drop`), fangs lethal and swept, to the thread's end 4 px above the floor, and **bites there** hit or miss (`spider_bite`); **0.6 s hanging, harmless**, then it **reels up at 64 px/s, harmless** (`spider_reel`) and steps back onto its floor; a new drop needs a full wind-up from the lip | one grammar for both strikes: crouch, glints to the spot, strike along that line; the hero needs 11 px (six frames, 0.10 s) to step out of the column, leaving 0.15 s of the wind-up (0.40 s with the assist) |
| Answers off the floor (D103) | every weapon kills it wherever it reaches it: on a wall, at the lip, dropping, hanging, reeling; the sword reaches it hanging low, a stomp from its ledge reaches it on the thread (stepping off the lip and stopping after 13 to 18 frames of walking lands on it); weapons pass through the thread | about 2 s to punish a missed drop |
| Body off the floor (D103) | killed on a wall or a thread, the body is set on the open side and falls to the floor below (gone over a pit); a thread snaps with it: specks drift down, its stub fades in 0.4 s, `spider_snap`, nothing left | the body is the record of the kill (D101) |
| Route checks (D103) | `Spider.routeProblem`: pieces level or upright, walls 32 px or more, corners meeting, every floor as above, the route inside the camera's view of its room; a thread's column clear of solids, one-way platforms and moving or hanging objects, ending on floor that runs 16 px past it on each side, over no climbable or quicksand, and no standing place in its drop box; the contrast gate measures every pose along the route, so a dark wall face rejects the placement | every drop can be stepped out of, and the spider is in view when it acts |

Effects are particles on `KimeriaParticleSystem` (`effects.SpiderFx`, one per level; the body's crumble and burn in the shared
`effects.RemainsFx`); the only sprites are the spider's sheet (`assets/images/objects/monster-spider.png`, with the hanging
frames and the thread's 1×4 tile since D103), its wall sheet (`monster-spider-wall.png`) and its body (live palette, D117).
Contrast of the nine frames (`tools/check_contrast.py` metrics at the seven RedMob and YellowMob spawns and the three beetle
spawns, 2026-11-21): outline 0.300 (`recover`) to 0.331 (`crouch`), above the active 0.28; the gate measures every placed `Spider`
(over every placement and the forest layers: 0.363 to 0.513, 2026-11-27), and
`BODY_SWEEP` the body where a spider can die (active since D117: outline 0.374 to 0.500, #594). Code: `entity/enemy/Spider.java`; tests:
`SpiderTest`, `SpiderFxTest`, `RemainsTest`, `AllocationBudgetTest.spiderThroughTheRealLevel` (and, for D103,
`spiderDropThroughTheRealLevel` and `spiderClimbThroughTheRealLevel`). Placed on room cards ([#484](https://github.com/jlogicgames/edgard_in_kimeria/issues/484)), as the beetle's were, in
the order floor, wall, thread: `forest-1-spider` (on open ground, before the snail; reworked under D105 by #500), `forest-1-climb`
(up the far face of a block where the hero waits for a running lift, beside a snail) and `forest-1-route` (its thread from the ladder slab's lip over the mandatory
floor). The climb and the drop are develops of the one element `spider` (D103).

### Snail card (built, [D106](DECISIONS.md#d106-the-forest-snail-it-looks-ahead-holds-a-line-and-spits-a-slow-gob-cross-its-ground-in-the-reload-329-240-398), [#329](https://github.com/jlogicgames/edgard_in_kimeria/issues/329))

The beetle says "get clear", the spider says "make it miss, then strike". The snail is the first monster that hurts from a
distance and the first that only looks ahead. It holds a stretch of open floor with a slow spit, and its question is new: **when
do you cross?** Wait behind cover for its shot, jump or cut the gob, and walk in during its long reload; or come from behind
while it crawls the other way. Once you reach it, it is harmless. Like every new monster it is met in play, with no teaching
room and no hint text. Numbers are the built values (D106; the gob's speed and reach D166; the wind-up halved by [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)); the hero's are the
current ones (D166, [D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)), re-measured on 2026-12-04 under [#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732) with `SnailTest`, `Forest1SpiderTest` and
scripted heroes at 60 frames a second on the `snail-test` room: run 129 px/s, hitbox 14×28 (drawn 39 px tall, D168), feet rising 77 px in a standing jump, 0.9 s in the air,
the sword box 22 px past the hitbox front, 12 behind and 18 above the body top, swung on the floor only, the swing 0.5 s with the blade live from 0.2 s, the hero stopped while
swinging, the fireball flying 9 to 19 px above the floor.

| Item | Built | Why |
| --- | --- | --- |
| Size and look | 24×16 frames, eight in one strip (`crawl1`, `crawl2`, `look`, `blink`, `draw`, `spit`, `rest`, `dead`) and a ninth cell with the gob's two 8×8 wobble frames; 13 colours, 14 with the moon rim; a crimson shell coiled in two turns (a dark groove, a rose whorl), a dusty-rose foot and neck, two eye stalks with glowing `ff6b57` tips, a crimson gob (the danger family, #236; chestnut, clay and an olive gob before); drawn about 14 px tall; body hitbox `rect(1, 3, 20, 13)`, the stalks outside it | about half the hero's 28 px body (a third of his 39 px drawn figure), like the beetle and the spider; the shell's ink contour and moon rim cover only its top two rows, so it reads as quiet as the spider (outline 0.302 to 0.339) |
| Contact | **harmless**: only the gob kills | every death comes from an act the player watched wind up (D5, D7) |
| Patrol | crawls at **12 px/s** inside `offNeg`/`offPos`, stops **0.8 s** at each end (`blink`), then turns; never leaves its range | slow is the snail; the pause and the turn are the windows to come up behind it |
| Sight (it looks, it does not hear) | **only ahead**: a box from its front edge to **227 px** ahead (176 before D166, grown with the hero: a walker, noticed at 227 px, is about 108 px off when it spits 0.92 s later and walks into the gob 59 px off; with the assist 55 and 31 px), from its floor line to **80 px** above it (48 before D167, so that a hero on a step 64 px up is still seen), **cut at the first solid** at the gob's height; aware, it follows a hero who goes behind it with a turn after **0.4 s** and loses him after **1.5 s** out of sight | a safe back and cover that breaks its line are its new readings; the sight and the firing line are cut by the same solids, so if it can see you, it can hit you |
| Notice beat (#240) | **body language, no mark**: it stops and its stalks shoot up and pull in twice (`look` 0.15 s, `blink` 0.1 s, twice): **0.5 s**, not scaled by the assist. Heard: its own call, `snail_notice`, a wet "mm?" | D100's shared pattern |
| When aware | **no chase**: it holds still and faces the hero, stalks up | it guards a line, not a route |
| Firing line | a band **4 px** tall centred **7 px** above its floor line, from its mouth to 227 px ahead, cut at the first solid; it fires only when the hero's hitbox touches the line and its reload is done; a hero it sees above the line is watched, not shot at | the trigger is the lethal reach itself (D10) |
| Wind-up (D7 warning) | `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, sampled once: **0.4 s, 0.8 s with the assist**, facing locked. Seen: `draw` (reared, throat swollen), a glow swelling at the mouth, pale specks drawn in along the line from its far end. Heard: `snail_windup` (`_long`), a wet gurgling inhale | the warning shows where the shot goes and how far; the gob's flight adds up to 1.46 s on top (227 px at 155 px/s) |
| Spit and gob (D71, D93) | `spit` 0.15 s, `snail_spit` ("ptoo"); the gob flies straight and level at **155 px/s** (120 before D166, raised with the hero's run), an authored 8×8 sprite that sheds drips; its **4×4 core** kills, swept every frame, the hit landing on the snail's next frame. It splats on the hero, on the first solid face, or after 227 px drops to the floor and splats there; droplets and a fading smear, `snail_splat`, hit or miss; no puddle. It passes through one-way platforms, monsters (the spider too), bodies and pickups; one gob per snail | seen in flight, heard when fired and when it ends; faster than the hero runs, so it is jumped, cut or put behind cover, never outrun |
| Reload | **2.4 s** from the spit, harmless, not scaled by the assist (`rest`/`blink`, a slow swallow); then a full new wind-up | from the end of its 227 px line past its body the hero crosses in 2.03 s at 129 px/s (1.77 s to reach it), inside the reload with 0.37 s to spare; one shot every 2.8 s (2.83 s measured spit to spit; 3.2 s with the assist), inside D105's beat range |
| Sword | kills it in any state, with the light spray of D65, and leaves the body; a live sword box that touches the gob cuts it (the blade wins a same-frame tie) | melee is safe once you are there; a cut costs the hero the 0.5 s swing, and the press must come while the gob is 34 to 105 px from the hero's front, 0.22 to 0.68 s before it lands (D169: the blade is out 0.2 s after the press; the same with the assist) |
| Fireball, stone, torch | kill it in any state and leave the body (no blood, D99); against the gob each destroys it (fire with a puff of steam) and **flies on, unspent**; a weapon breaks the gob's drawn 8×6, so the fireball, flying 9 to 19 px above the floor, meets it over the 1 px where it overlaps the gob's 8×6 (4 to 10 px up) | the right tool never costs a charge on a gob |
| Stomp | the normal D10 stomp on the shell, with the bounce; it leaves the body | a low creature is stompable |
| Killed mid-act | during the wind-up it fires nothing (the gob pops on its lips, seen and heard); a gob already in the air flies on | what the player has read still holds |
| Shell | blocks nothing | the safe approach from behind stays safe |
| Body (D101) | `dead`: the empty shell rolled onto its back, its mouth open upward, no foot, no stalks; the active frame holds 0.3 s, then cross-fades over 0.6 s into `monster-snail-body.png` (the live palette, ink and rim, D117); sways like the beetle's (D291) for any actor passing, crumbles (sword, stomp) into crimson and rose chips, burns (a fireball or a thrown torch, which fly on); stones pass through (D119) | 49.3 % of the silhouette differs from its closest live frame |
| Rollback (D3, D6) | a death or a revisit brings it back calm at its spawn with no gob in the air; killed, it stays gone with its body in a passed room | the enemy rules as they are |
| Authoring checks | `Snail.problem`, on the 24×16 snail: the range inside the room on gapless floor; every firing line, from every 4 px of the range facing either way, ends on a solid face or floor inside the room, below the camera's top, and crosses no standing place (the entrance body, the `RoomExit`, a `Checkpoint`), the drop past its range included | every retry can be survived and every shot is seen |

With the spider in one room: the snail controls the far, open floor and forces a jump or a cut on its beat; the spider controls
the near floor and punishes standing still. Both notice in 0.5 s of their own body language and strike along a line drawn in pale
particles (the spider's glints run out to the landing spot, the snail's specks are drawn in to its mouth), and neither changes
the other (the gob passes through the spider). Cover (crates, blocks, steps) breaks the snail's line with no new object.
Effects are particles on `KimeriaParticleSystem` (`effects.SnailFx`, one per level; the body's crumble and burn in
`effects.RemainsFx`); the only sprites are the snail's sheet with the gob's cell (`assets/images/objects/monster-snail.png`) and
its body (live palette, D117). The gate measures a placed `Snail` along its range and its gob along every firing line (`check_contrast.py`).
Code: `entity/enemy/Snail.java`, `entity/enemy/Breakable.java`; tests: `SnailTest`, `SnailFxTest`, `RemainsTest`,
`AllocationBudgetTest.snailThroughTheRealLevel`. Placement: with the spider rooms' rework under D105 ([#499](https://github.com/jlogicgames/edgard_in_kimeria/issues/499)).

### Wolf card (built, [D115](DECISIONS.md#d115-the-forest-wolf-it-sees-far-outruns-the-hero-and-lunges-along-a-line-jump-it-then-strike-331-240-398), [#331](https://github.com/jlogicgames/edgard_in_kimeria/issues/331))

**Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** running from the lunge escapes at no commit gap, with the assist either; the jump clears it when taken up to 0.22 s (at
the muzzle) or 0.30 s (71 px) after the commit. Timings below that come from the former 0.5 s wind-up are of their date.

The beetle says "get clear", the spider "make it miss, then strike", the snail "cross in the reload". Every one of them loses a
foot race, so walking away always answers them. **The wolf is the first monster you cannot outrun**, and the author asked for it
to be the fastest and most dangerous in the Forest (2026-11-20). Its question is: **where do you meet it, and do you act at
once?** Its bite is a long, low, straight lunge along a locked line: jump over it (the first monster beaten by going *over* its
attack, where the spider's dodge is *out of* a spot), turn and strike its back in its short recovery, go up out of its reach, or
meet it with a live sword, a fireball or a stone. Like every new monster it is met in play, with no teaching room and no hint
text. Numbers are the built values (D115; the author approved the card on 2026-11-21 with every recommendation, and the
lunge at 160 px in 0.25 s on 2026-11-21; since D166 it is **182 px**, see the running row). The hero's are measured from the code
(D166: run 129 px/s, hitbox 14×28; a jump lifts the feet about 77 px and keeps them above 15 px for about 0.79 s, from 0.05 s
after take-off; sword box 22 px past the hitbox front, live for the whole 0.7 s swing, the hero stopped while swinging; since
[D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)
the swing is 0.5 s and the blade is out from 0.2 s).

| Item | Built | Why |
| --- | --- | --- |
| Size and look | **48×24 frames**, seventeen in one strip (`stand`, `trot1`, `trot2`, `alert`, `hackle`, `scrape`, `run1` to `run4`, `skid`, `crouch`, `lunge`, `bite`, `shake`, `bay`, `dead`); 11 colours, 12 with the moon rim lit from above only (a full rim made it outline 0.52 to 0.74, far louder than the other monsters); drawn about 20 px tall from paws to ear tips and about 38 px long, two thirds of the hero's 31 px before D168 (about half of his 39 px since), the largest Forest monster. Lean and low-slung, long muzzle, pricked ears, brush tail. Body hitbox `rect(6, 6, 34, 18)` (a pixel past the drawn body on each open side, D10), feet on the floor line (row 23) | big enough to read as the dangerous animal at a glance, low enough that a jump clears it; four long legs and a muzzle are unlike every other sprite |
| Contact | **Harmless**: no hurtbox. Only the jaws kill, during the lunge and the bite | every death comes from the wind-up the player watched (D5, D7) |
| Patrol | **trots at 40 px/s** inside its authored range (Tiled `offNeg`/`offPos`), with a **0.6 s** sniff at each end (`trot1`, head down) before it turns; it never leaves the range on foot | its territory is authored, so every refuge and the exit are placed by the author (D7, D26); the sniff is the window to slip past behind it |
| Sight | **ahead**: a box from its muzzle to **256 px** ahead, from its floor line to **80 px** above it (48 before D167: a perch now stands 64 px up), **cut at the first solid** at eye height, 16 px above its floor (`RoomGround.blocksObject`) | the furthest sense of any monster, yet only 40 % of the view, so the player always sees it first; cover counts, as for the snail |
| Hearing | a **64 px circle** around its body's centre, in its room, through anything | a hero cannot linger near its back; sneaking past further away still works |
| Notice beat (#240, D100) | **body language, no mark**: it stops dead, its head snaps up and its ears prick (`alert`, 0.15 s); it drops its front with its hackles raised (`hackle`, 0.15 s); it scrapes a forepaw once (`scrape` 0.1 s, `hackle` 0.1 s), then bursts into the run. **0.5 s**, **not scaled by the assist**. Heard: `wolf_notice`, a short chesty "wuff" | D100's shared pattern; the scrape points the way it will run |
| Chase | sprints at **160 px/s**, reaching it in **0.25 s** (640 px/s²); a four-frame gallop. It chases to a target (under the hero, or its range's end) and stops on it. **Turning costs time**: when the hero gets behind it, it skids to a stop (1280 px/s², 0.125 s, about 10 px, `skid`, floor dust), then starts the other way from standing | it closes 31 px every second on a running hero; the skid rewards going over it |
| Commit | the hero's hitbox touches the **lunge box**: from its muzzle to **72 px** ahead, from its floor line to **24 px** above it. The **direction is locked** (its facing); the jaws travel the full lunge, they do not aim at a spot | the longest commit of any monster (spider 48 px); the box starts at the jaws' back edge, 7 px behind the muzzle (the jaw box's front edge, the reference of every reach), so a hero in front of the jaws is bitten and one beside its flank is not; one collider authored once (D10); a locked direction makes the jump the same every retry (D7) |
| Wind-up (D7 warning) | `TrapWarnings.duration(BITE_WARNING_SECONDS)`, sampled once: **0.25 s, 0.5 s with the assist**; nothing the hero does changes it. Seen: `crouch` (front low, ears flat, jaws open, drawn 1 px back from the hero); pale **breath streaks** run along its floor line from the jaws to the lunge's end, 60 a second, so the whole 182 px is read (the line is traced at the commit over the floor under it and the lunge flies exactly that line). Heard: `wolf_windup` (`_long`), a rising snarl | the shortest warning in the game, but the jump needs no distance, only timing; at the shared 0.8 s a runner would escape (207 px against 182) |
| Lunge and bite | a **0.25 s** lunge of **182 px** along its floor (728 px/s; the body moves, `lunge` frame, drawn low), `wolf_lunge`; then `bite` for 0.1 s, jaw glints and floor dust, `wolf_bite`, **hit or miss (D93)**. The **jaw box** (about 7×7, 8 to 15 px above the floor line, inside the drawn muzzle) is lethal during the lunge and the bite and **swept every frame**. The lunge stops against a solid face (it bites there) and at the end of its floor (2 px floor probes, the spider's #497 rule); it may leave its range by up to its reach, over floor only. A bite that reaches the hero lands at the start of the wolf's next frame | outreaches any run: a hero who runs from the commit is 169 px off when the jaws end at 182. Low, so a jump clears it. The next-frame landing gives a killing hit the same-frame tie (#503, #505). Every lunge frame re-checks the floor and solids: a floor that goes during the wind-up (a lever-driven wall set inactive) stops the lunge at the last good place, its body never over air, and the bite is still seen and heard |
| Recovery | **0.5 s** in `shake` (it shakes its head, flat-footed), harmless, **not scaled by the assist**; then a standing turn if the hero is behind it, and the chase again. Each new lunge needs a full wind-up | a shorter punish window than the spider's 0.6 s, and it is open only to a hero who turns and swings at once; hesitate and a new wind-up begins |
| Refuge and give-up | when the hero is **out of its reach** (more than its 72 px commit box beyond the range end, so a hero 73 px or more past the muzzle at the range end is safe even though a lunge would cover 182, or on anything whose top is more than 24 px above its floor) it runs to the nearest point it can reach (under a perch, **40 px back** from him, D165), stops facing him and **bays** (`bay`, head up, `wolf_bay`; harmless). After **1.5 s** of holding still at its bay, or **1.5 s** out of both sight and hearing (not while it bays a hero on a perch: there only the 1.5 s of holding still ends it, D165), it **gives up** and trots back to patrol; it will not notice that hero again until he has been out of its sight for **1.0 s** | the chase always ends; the cool-down stops a loop of notice and bay under a ledge (D26) |
| Running away | it commits when the gap closes to 72 px and stops where it is. A hero who runs from the commit is **bitten at every commit gap from 1 to 71 px, with the assist too** ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169), `WolfTest`): jumping the lunge and then running gets him away from that bite, and it strikes again 1.12 s after the first lunge began (1.37 s with the assist). The reach is 182 px (D166, the author's figure; 160 before, approved 2026-11-21). Before D172 the 0.75 s assist let a runner escape from a 53 px gap up | outrunning is not an answer |
| Standing, stepping back | a hero who stands is bitten whatever the assist; one who steps back is the runner above | hesitation is punished: only a jump, a swing or a shot works without the assist |
| Jumping | the jaws reach a hero G px from the muzzle G/728 s into the lunge and pass him 21 px later; the feet stay above the jaws (15 px) from 0.05 s to 0.84 s after take-off, so a take-off up to **0.55 s** after the commit clears them at the edge of its box (71 px) and up to **0.47 s** at its muzzle; with the assist up to **0.82 s** and **0.73 s**, and at the box edge a jump made at the very commit has then landed before the jaws arrive (the first clearing take-off is 0.05 s after it): the jump is timed, not spammed (measured, `WolfTest`). A hero more than 24 px up is never committed to: a jump during its sprint is answered by the landing read or the jump bite (D158); with the assist it runs underneath, and it stops under him (it skids only if he lands behind it) | the answer that always works against the lunge, and the wolf's lesson |
| Sword | kills it in any state, with the light spray of D65, and leaves its body. Its body reaches the sword box (22 px past the hero's hitbox) about 0.6 s after the commit, as the jaws arrive, and the blade comes out 0.2 s after the press (D169). **With the assist** a press 0.08 to 0.38 s after a commit at the box edge kills it (measured with D172; 0.35 to 0.65 s before it). **Without it** a wolf that committed 15 px or more away is no longer met in its lunge: a press in the wind-up is a swing at its wind-up (the jump back, D158) and a later blade comes out after the bite (no press 0 to 80 frames after the commit kills at any whole gap from 15 to 71 px; at 71 px one 0.48 to 0.58 s after it killed before D169). Committed within 14 px, where the blade already covers it, it does not hop back and a press in the first 0.05 s still kills (0.3 s before D172); a blocked hop is still met when pressed within 0.12 s (`WolfDevelopTest`). A swing started early, while it is still noticing or sprinting in, ends before the lunge: a bite. After a jumped lunge, the 0.5 s recovery is a kill from behind for a hero who turns and presses within its first 0.3 s (its haunches end about 15 px away); pressed later, the blade comes out in the next wind-up | timed melee, harder than the spider's because the punish window is shorter and needs a turn first |
| Stomp | **D165:** kills it only while it recovers, with the normal bounce, and leaves its body; otherwise the hero bounces off it | the reward for having dodged |
| Fireball, stone, torch | kill it in any state, the lunge included, and leave its body; no blood (D99). A hit on the frame the jaws arrive wins the tie: a stone thrown then lands it; a fireball cast then lands it too: on its cast frame the ball also meets the jaws (D166, the author's decision of 2026-11-29), so it wins from every commit gap, 52 of 52 from 20 to 71 px (32 with the first re-tune and 40 before D166, when it had to reach the body behind the jaws) | the safe answer costs a charge or a carried stone, and the hero must stand and face it to aim |
| Killed mid-act | killed during the wind-up it never lunges; killed in the lunge the body slides on to the lunge's end over the floor | what the player read still holds |
| Body (D101) | `dead`: **lying flat on its side along the floor, forelegs stretched forward under its flat head, hind legs back, tail limp** (the author's edit: a wolf's paws never stick up). The active frame holds 0.3 s, then cross-fades over 0.6 s into `monster-wolf-body.png` (the live palette, ink and rim from above, D117). **Nobody passing moves it** (the author, 2026-12-15, D291: a soft, heavy body; until then it twitched 1 px for 0.3 s). The sword or a stomp crumble it into fur tufts and dark chips; a fireball or a thrown torch burns it (`RemainsFx`) and flies on; a stone flies through it (D119); the swing that killed it does not crumble it | every live frame stands on four paws, so lying on its side is far from all of them (well over the 25 % floor of `RemainsTest`) |
| Traps, other monsters | the bite hurts only the hero; traps do not hurt it; it passes through other monsters and bodies; a snail's gob passes through it | one new element at a time (D72) |
| Rollback (D3, D6) | a death or a revisit brings it back calm at its spawn, facing its authored way; killed, it stays gone with its body in a passed room; one left mid-chase or mid-lunge comes back calm | the enemy rules as they are |
| Authoring checks (`Wolf.problem`) | on the 48×24 wolf whatever the Tiled object's size: its range inside the room on gapless floor; no standing place (the entrance body, the `RoomExit`, a `Checkpoint`) inside its **sight box or its reach** (its range plus the 256 px sight, which includes the 182 px lunge and the jaw box, facing either way) at any point of the range; **at least 64 px of headroom** above its floor over its whole reach; the range at least **160 px** long | the hero never arrives caught; the jump is always possible; a short range would waste the sprint |
| Assist | only the lethal wind-up is longer, **0.5 s** (since D172; the former 0.75 s let a runner escape, which 0.5 s does not). Notice, speeds, skid, recovery and give-up are not scaled (`TrapWarnings`: movement is not scaled) | the same rule as every monster |

Against the other monsters (built values; D100, D102, D103, D106):

| | YellowMob, RedMob | Beetle | Spider | Snail | **Wolf** |
| --- | --- | --- | --- | --- | --- |
| Chase speed (hero 129 px/s) | 80 px/s | 70 px/s | 85 px/s | none | **160 px/s**, full speed in 0.25 s |
| Senses | its range, at body height | hears 96 px either side | feels a 144 px circle | sees 227 px ahead (176 before D166) | **sees 256 px ahead and hears a 64 px circle** |
| Commits at | contact or whip reach | body + 8 px | 48 px pounce box | its 227 px firing line (176 before D166) | **72 px lunge box** |
| Lethal reach | contact, whip | 40 px either side | 48 px leap to a spot | a gob at 155 px/s | **a 182 px lunge in 0.25 s** along a locked line |
| Wind-up (`TrapWarnings`) | none | 0.4 s (0.8) | 0.25 s (0.5) | 0.4 s (0.8) | **0.25 s (0.5)** |
| Running hero escapes the strike | yes | yes | yes | no: jump, cut or cover | **no**; with the assist, by 19 px |
| Punish window after a miss | none | none | 0.6 s | 2.4 s reload | **0.5 s**, after a turn |

What keeps it fair: two warnings (the 0.5 s notice in its own body, then the wind-up with the whole 182 px line drawn); a jump
always works (low jaws and 64 px of headroom checked at load); contact is harmless; it never strikes over a gap, off a lip or
through a wall; the chase ends at its range and at any refuge more than 24 px up, with a 1.0 s cool-down; locked direction,
fixed reach and timings, so the same dodge works on every retry (D7); the assist lengthens the wind-up but, since D172, does not make running from it work again.

This card is the wolf as first built (D115). The **develop** below (D158, [D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28), [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525)) changes it: the stomp kills only a recovering
wolf, it answers jumps and swings, it bays standing back from a perch and bites a hero coming off it, and a routed wolf leaps steps
and gaps; where a row here disagrees with it, the develop card holds. Its first
meeting is a refuge pocket in `forest-glade`, forest-3's second room ([rooms/forest-glade.md](rooms/forest-glade.md); the author approved
the card on 2026-11-21): a one-way branch above its floor (32 px as built, 64 px since D167), at the near end of its range, out of its reach but in its sight, from
which the hero watches it trot, notice him, sprint up, stand back and bay, give up and trot back (D105). The ledge of that pocket is a one-way
platform: a solid block's face cuts its sight at eye height, so a hero standing on a block beyond its face is not seen (the room's
fallen trunk hides a hero on its top for exactly that reason). The mastered answer there is to step off the branch's end, stop in
the air as it leaps, and strike it with the sword while it recovers; a jump, a swing and the assist's run all work on its floor (`ForestGladeTest`). Sounds (seeds 7301 to 7311, [SOUND_DIRECTION.md](SOUND_DIRECTION.md)): its own call `wolf_notice` (a sharp dog-like bark),
`wolf_run` (a soft paw patter once a gallop cycle while it sprints, in view only), `wolf_windup` (`_long`), `wolf_lunge`, `wolf_bite`,
`wolf_bay` (a double bark); its death plays the shared `bounce`. Art: a crimson pelt in the danger family (#236), the largest Forest
monster ([ART_DIRECTION.md](ART_DIRECTION.md)). Effects are particles on `KimeriaParticleSystem` (`effects.WolfFx`, one per level; the
body's crumble and burn in `effects.RemainsFx`); the only sprites are its sheet (`assets/images/objects/monster-wolf.png`) and its body
(live palette, D117). Code: `entity/enemy/Wolf.java`; tests: `WolfTest` (the fairness pins: a runner bitten without the assist and missed with it, the
window of take-offs that clear the jaws, a hero 24 px up never committed to, the refuge, the bay, the give-up and the cool-down, the
lunge stopping at a gap and at a wall, every weapon in every state, both same-frame ties, the load checks), `WolfFxTest`, `RemainsTest`,
`AllocationBudgetTest.wolfThroughTheRealLevel` (0.2 to 0.6 B/frame before the floor re-check, 0.0 in one run after it) and `wolfBayAndItsBiteThroughTheRealLevel` (D165), `check_contrast.py` (the wolf and its body, once placed),
`FirstMeetingPocketTest.forestGladeTheWolf`, `ForestGladeTest` and `RoomCardsTest` (the placement, #331).

### Wolf develop card (built, [D158](DECISIONS.md#d158-the-forest-wolf-answers-the-heros-habits-and-leaps-on-a-route-525-amends-d115-d4-2026-11-28), [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525))

The bite wind-up was halved ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)); the tells of this card (read 0.25 s, jump bite 0.25 s, jump back 0.10 s) are unchanged.

The wolf lost to one habit: jump over it and come down on it. The develop gives it one deterministic answer per habit, never a roll
(D7). Approved by the author 2026-11-28. Hero numbers from the code (D166): jump 335.4 px/s under 758.5 px/s², 0.88 s in the air,
apex 77 px, feet more than 24 px up from 0.08 s to 0.80 s; run 129 px/s with full steering in the air; sword live 0.7 s (since D169 a 0.5 s swing, out from 0.2 s), 22 px past
the hitbox, the hero stopped.

**Stomp rule ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)).** Landing on it **kills only while it recovers**: after its lunge or jump bite, or after its jump back,
so after the player dodged or baited it. In every other state, bay and wind-up included, the hero **bounces off, no kill**. Sword,
fireball, stone and torch kill it in any state they reach it. It never bays under a hero in the air.

**Bay stand-off (D165).** Under a perch (his feet 24 px or more above its floor) it stands with its **muzzle 40 px** from his near
edge, facing him, on the side it is already on (the other side only when that one alone has the room), and **steps after him** at up
to 155 px/s (`trot` frames; 120 before D166, raised so it still steps faster than he walks) to keep that distance, inside its range (at the range end when the distance does not fit). Steps do not
count toward the 1.5 s give-up, except a step a solid stops: it counts as holding still. A hero it bays under a perch is **not lost by the senses clock**: he may be out of its sight and
hearing there, and only the 1.5 s of holding still ends the bay (D26 holds). A hero out of reach on its own floor it bays at from
the nearest point, as before.

**Shared rules.** The read and the jump bite start only from the chase and its skid (and the bite off the perch from the bay) and
answer **one jump once**: after either, or after a bounce, nothing new starts until the hero has stood on something. One thing a
bounce does change (**the coil re-lock**, D165): bounced off while it gathers for a jump bite, it stays gathered, locks the spot
where the bounce brings his feet back to its floor, faces the side he is on, and holds the coil until the leap will arrive with
him (the glints move to the new arc; stopping or turning back still escapes; a spot it cannot reach leaves the old arc). Every jump
bite faces the hero's side when it gathers. A move whose path meets a solid, leaves its floor or leaves its range plus the lunge's
reach is not made. Each tell is a `TrapWarnings` base of its own.

| Move | Trigger | Tell (seen and heard) | Act | Safe answer | Free counter |
| --- | --- | --- | --- | --- | --- |
| **Landing read** | the hero is airborne, feet more than 24 px above its floor, outside the jump bite's box | **0.25 s**: it brakes, raises its head (`read`), pale marks on the floor where he will land; `wolf_read` | the spot is locked from his speed at that instant; it runs until its muzzle is 36 px short of it, inside its range, and waits; a normal full wind-up follows if he comes into the lunge box | steer in the air to another spot, or land on a perch | it is harmless until the normal wind-up |
| **Jump bite** | the airborne hero's body is in the box 48 px either side of its centre, 24 to 64 px above its floor | **0.25 s**: haunches down, head up (`coil`), glints along the arc; `wolf_pounce`; it faces the side he is on (D165) | **0.20 s** leap (`leap`) to where his body will be (at most 64 px up), jaws lethal all the way, bite hit or miss (D93), then it falls, keeping the `leap` frame until it lands (D165), and recovers **0.5 s** from its landing. Bounced off while it gathers, it stays gathered and times the leap so its jaws arrive where he comes down (D165) | stop or turn back in the air, or walk out if already down | while it recovers a stomp or a swing kills it |
| **Bite off the perch** (D165) | bayed under a perch, and his feet come 2 px or more **below the height he stood at** while he drops or jumps, and within 30 px of the wolf's floor (D167: off a 64 px perch it gathers at the height it did off a 32 px one) | the jump bite's: **0.25 s** `coil`, glints, `wolf_pounce` | the jump bite's **0.20 s** leap to where his body will be, then **0.5 s** recovery from its landing | stay on the perch (jumping on it is safe); moving as it gathers, **stop or steer back in the air** (the spot is locked ahead of him); having let go, **jump or move on out from under it** | while it recovers, the sword or a stomp |
| **Jump back** | a swing begun during its wind-up, facing it, the blade not already touching it (1st, 3rd, ...) | **0.10 s** coil, `wolf_flinch` | **0.20 s** hop **40 px** back along its floor, then **1.4 s** recovery | not needed: it attacks nothing | step in and swing during the recovery |
| **Held lunge** | the next such swing (2nd, 4th, ...) | it stays crouched, its breath streaks held | it waits until the blade is down, then winds up **0.25 s** again and lunges; the count starts over when it gives up or the room resets | jump the delayed lunge | swing in its recovery |
| **Route leap** | its route goes on across a step of at most 16 px or a gap of at most 48 px | **0.30 s** coil at the lip (`coil`), `wolf_leap` (claws, in view) | a **0.30 s** fixed arc (`leap`) to the next floor leg; harmless; no strike across a link | stand more than 24 px above every leg, or beyond the route's ends | a stomp bounces off it; the sword, a shot or a stone kills it |

**Refuges that remain.** Anything more than 24 px above the floor leg it stands on, anything past its range or route plus its lunge
box, and the far side of a solid. A hero **standing** on a refuge is never jump-bitten: a leap gathered while he was in the air,
off a higher perch or on his way up to one, does him no harm once he stands there (a bite that met him in the air still lands on the
next frame). It **never rests off its floor**: after a jump bite, or killed in the air, it passes down through a one-way perch to the
floor of its leg (D165). **Leaving** a perch it bays under draws its bite (D165; the safe answers are in the table). On a route a one-tile step is no refuge. The way past from a perch: come down, dodge, then finish it (sword, or a stomp in
its recovery) or run.

**Assist.** The longer-warnings assist turns the landing read, both jump bites, the jump back and the held lunge **off** (the wind-up
stays 0.5 s). The stomp rule, the bay's stand-off and the route leap stay.

**D115 amended.** "A jump always works" holds for the lunge only: nothing new starts during a wind-up or a lunge. A jump over a
chasing wolf is answered by the jump bite or the read.

**Authoring.** A routed wolf is a Tiled polyline in `SpawnPoints`: floor legs of two points each along the floor lines, joined by
the links it leaps; it starts at the first point. `Wolf.routeProblem` holds every leg to the range wolf's load checks (gapless
floor, nothing of the entrance, exit or checkpoints in its sight, 64 px of headroom), asks 160 px from end to end and a clear air
over every link. It does not see over a step it stands below (the face is at its eye height); it hears there.

**Rooms.** The reactions are every wolf's. The route is first met in `forest-ridge`, forest-3's fifth room
([rooms/forest-ridge.md](rooms/forest-ridge.md)), from a one-way ledge 64 px up (32 before D167); the wolf comes down its route toward him, and the flat
floor between the ledge and the first mound is where a walk forward meets it (D165). `forest-glade` keeps its pocket (a hero standing on the
branch). Both rooms' mastered route (D165): wait on the perch until it bays, step off, stop in the air as it leaps, strike it as it
recovers. **Played by the author 2026-11-28** in the web build, both rooms: much better, fair and audible, to be kept as it is; long
waits on the ridge ledge are accepted; noted, with no change asked, that beating it with a jump is still not hard. The walks that
still pass it unharmed are measured in D165 (for the 14x28 hero, D166 and the 182 px lunge: [rooms/forest-ridge.md](rooms/forest-ridge.md); played by the author 2026-12-01, #721). The build played predates the rule that it never rests off its floor, so that rule was
not part of the verdict; on desktop it was checked only by the agent's scripted harness. Sounds (seeds 7312 to 7316, [SOUND_DIRECTION.md](SOUND_DIRECTION.md)). Code: `entity/enemy/Wolf.java` (`Wolf.Route`),
`effects/WolfFx.java`; tests: `WolfDevelopTest`, `WolfFloorTest`, `ForestRidgeTest`, `ForestGladeTest`, `FirstMeetingPocketTest.forestRidgeTheWolfLeaps`,
`AllocationBudgetTest`, `check_contrast.py` (the wolf along its legs, its leap and fall off the floor).

### Flying beetle card (built, [D145](DECISIONS.md#d145-the-forest-flying-beetle-it-hovers-hears-draws-its-dive-and-bursts-on-the-spot-where-the-hero-stood-330-240-398), [#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330))

**Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the hero must start running within 0.28 s of the commit (0.70 s with the assist).

The ground beetle says "get clear of where it **is**". The flying beetle says "get clear of where it **will be**": the first
monster that brings its blast down from the air. It hovers over the floor, hears the hero below, hangs still while it draws
a line to the spot where the hero stood, dives along it and bursts there. Get away from where its line points, put a roof between you,
or jump and shoot it. Like every new monster it is met in play, with no teaching room and no hint text.

The author approved the card on 2026-11-26. Numbers are the built values (D145); the hero's are the current ones (D166, D169), re-measured on 2026-12-04 under
[#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732) with `FlyingBeetleTest` and a scripted check at 60 Hz: run 129 px/s, hitbox 14×28 (head 28 px
above the floor), jump launch 335.4 px/s under 758.5 px/s² (feet rise 77 px, 0.88 s in the air); the sword box runs from the
floor to **46 px** above it, 22 px past the hitbox front, grounded only, live from 0.2 s of its 0.5 s swing; a fireball flies level, **9 to 19 px** above the feet it
was cast from; a stone thrown standing leaves 12 to 24 px above the floor and its top peaks at **34 px**.

| Item | Built | Why |
| --- | --- | --- |
| Size and look | **40×32 frames**, ten in one strip (`fly1`, `fly2`, `fly3`, `clap`, `tip`, `brace`, `bright`, `white`, `dive`, `dead`), side view, drawn after the author's photos of a beetle in flight (2026-11-26): the two crimson wing covers lifted apart, one upright and one along the back, a long clear hindwing with dark veins beating from under them, a segmented dark belly, a glossy thorax, a near-black head with a glowing `ff6b57` eye, clubbed antennae and jointed legs (the danger family, #236). Body hitbox `rect(10, 17, 22, 15)` on thorax, belly, head and legs, the wings, covers and antennae outside it (D10) | it must read as a beetle in flight, not a bat: the lifted covers, the veined wing and the antennae are unlike the `Bat`'s flat front view |
| Contact | **harmless**: no hurtbox | only the blast kills, as the ground beetle (D5, D100) |
| Flight (D103, [D146](DECISIONS.md#d146-the-flying-beetle-flies-over-what-stands-in-its-line-330-amends-d145)) | a **level line** authored in Tiled (`offNeg`/`offPos`), the body's bottom **46 to 64 px** above the surfaces under it (the floor was 40 px until #732, 2026-12-04, the author's decision: the standing sword box is 46 px since D166); **40 px/s** to and fro, with a 1 px drawn bob. Where a solid or one-way platform stands in the line (cleared by a rise of at most 96 px) it **flies over it**, 48 px above its top, rising and sinking 1 px for each px beside it. It never leaves this route except to dive | the author places it as the Bat; the route comes from the map alone, so every retry is the same (D7). It is not stopped by a ledge. A standing hero (28 px) walks under it and the standing sword (46 px) cannot reach it on any allowed line (`FlyingBeetleTest.theStandingSwordCannotReachItOnItsLine`) |
| Awareness ("hearing") | the hero's centre within **96 px** either side, in a band from the body's top to **112 px** below it (96 before D167: over a ledge 64 px up it flies 16 px higher and still hears the floor), in its room; lost beyond 144 px or after 1.0 s out of the band | the ground beetle's ears, turned downwards; a hero above it on a ledge does not pull it |
| Notice beat (#240, D100) | **body language, no mark**: it stops dead in the air, claps its wing covers shut and drops 3 px, opens them and climbs back, claps again and tips its head down: **0.5 s**, not scaled by the assist. Heard: `flying_beetle_notice`, a high double chirr | the creature's own reaction and voice |
| Chase | **70 px/s** along its route toward the point over the hero; at its range end it waits, facing the hero | slower than the hero: running away always works |
| Commit | the hero's centre within **48 px** either side, a surface under that centre below the body's bottom and no more than 64 px below the **level line** (so from over a platform it reaches the floor beside it), and a **clear straight line** from the body to it: no solid, one-way platform or moving platform (escalators, falling platforms and lever walls included). The target is **locked** there: the hero's centre, on that surface | a roof stops it, and it never bursts over a pit; a locked spot makes the escape the same every time (D7) |
| Wind-up (D7 warning) | it hangs on the spot for `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, sampled once: **0.4 s, 0.8 s with the assist**. Seen: a 1 px shake and the ground beetle's quickening blink, white for the last 0.12 s; specks born on a **ring round the beetle** are drawn in to it, and pale specks run down the **dive line** to the target ([D147](DECISIONS.md#d147-the-flying-beetle-gathers-its-blast-round-itself-and-bursts-up-off-the-ground-330-amends-d145)). Heard: `flying_beetle_windup` (`_long`) | the energy gathers where the blast is; the line is drawn before it moves (D103: it strikes only along a drawn line) |
| Dive | **0.25 s** straight down the drawn line (at most about 430 px/s, from over a platform to the floor), wings folded back, `flying_beetle_dive`. Contact stays harmless. If something moves into the line, it bursts where it meets it | the act is seen and heard (D93) |
| Burst | it kills in the shape it is seen in ([D148](DECISIONS.md#d148-the-flying-beetles-blast-kills-in-the-shape-it-is-seen-in-330-amends-d145-d147)): at the end of a dive a **half ellipse on the floor, 40 px out to either side and 32 px up**, on the surface it dived at even if that has gone since; in the open air an ellipse round the body, 40 px out and 24 px up and down, cut at a surface under it (a cut one is the half ellipse off that surface). Tested **once**; a burst due at the end of a dive resolves on its next frame, so a hit cast or thrown that frame wins (#503, #505). Seen: on a surface a half dome, everything flying up off it (D147); in the air a whole oval; `beetle_pop`, the same survivor's shake (D136, D156) | one blast to learn for both beetles; what is drawn is what kills (D5). The ground beetle's burst kills in the same half ellipse on its floor ([D149](DECISIONS.md#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136)) |
| Escape | run either way: 47 px from the target (half the blast's width and half his body), **0.36 s** of the 0.65 s from commit to burst, **0.28 s** spare (0.70 s with the assist; `FlyingBeetleTest.theRunMustStartWithinAQuarterSecondOfTheCommitAndTheAssistGivesMore`). A jump timed to the burst keeps the feet above 32 px for 0.68 s. A one-way platform or a solid overhead stops the commit | little time, accepted with D172; the target can be a surprise from above |
| Fireball, thrown stone, torch | **the only quiet kill**, in any state, the dive included: no burst; it falls and leaves its body (D101). At patrol height a **jump** is needed (a fireball cast with the feet 27 to 52 px up at a body 46 px up, 30 to 50 px in a scripted jump at 60 Hz, 12 cast frames; a stone or torch thrown while jumping with the feet 6 to 35 px up, 12 frames); in the last part of a dive it is down at standing height (about 0.12 s for a fireball, 0.2 s for a stone, 7 and 12 frames measured on the test fixture) | the right tool costs a charge or a stone, and aiming at a flyer is the new skill |
| Sword, stomp | the sword in any state, and a stomp before it commits, **burst it at once** with no wind-up; the swinging or stomping hero is always caught, also where the shape would just miss him (D148). A stomp on a winding-up or diving one bounces the hero off, no kill. A jump's peak can come down on a body 46 px up, so jumping right under it (a body 46 px up, a jump rising 77 px) is a risk. No blood | the ground beetle's rule: melee is punished |
| Body (D101) | killed quietly, it falls (gravity, harmless; moved sideways first off a step or ledge its body overlaps), turns over and lies on the solid or platform below: on its back, belly up, **one wing spread flat along the floor** and legs in the air, a pose no live frame has; live palette (D117); sways like the beetle's (D291), crumbles, burns (`RemainsFx`), in the air too; stones fly through it (D119). Over a pit it is gone. Its own burst leaves nothing | D101's "partly", as already listed there |
| Traps, other monsters | the burst hurts only the hero; it passes through monsters | one new element at a time (D72) |
| Rollback (D3, D6) | a death or a revisit brings it back calm on its line; killed or burst, it stays gone in a passed room | the enemy rules as they are |
| Load checks (`FlyingBeetle.problem`) | along the whole route (D146): its range inside the room; the body inside the camera's view and clear of solids, platforms, hanging objects and everything a moving one passes through (escalators, falling platforms, lever walls, ladders); no surface, moving or not, closer than 46 px under it; the surfaces under the level line, the flown-over ones aside, at most 64 px below it (gaps allowed); no blast over the entrance body, the `RoomExit` or a `Checkpoint`, on the route or anywhere along any dive on to any surface it could go down to, whether or not its line would be clear | no standing place in its reach; always out of the standing sword (46 px), within a jumping shot |

Effects are particles on `KimeriaParticleSystem`, in the ground beetle's pools (`effects.BeetleFx` gains the gathering ring,
the dive line, the half dome and the burst in the air); the sounds are its notice, its wind-up and its dive, with `beetle_pop` and the death's `bounce` shared.

Code: `entity/enemy/FlyingBeetle.java`, `RoomGround.surfaceUnder`; tests: `FlyingBeetleTest`, `BeetleFxTest`, `RemainsTest`,
`AllocationBudgetTest.flyingBeetleThroughTheRealLevel`. The gate measures a placed one along its route and at its dive ends, and its
body wherever it can fall (`check_contrast.py`).

**Summoned by the boss ([D175](DECISIONS.md#d175-the-forest-boss-summons-three-flying-beetles-713-2026-12-01-amends-d157-d145-d146),
[#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713)).** In `forest-boss` three of them have no authored line:
they fly in from under the ceiling, pass in front of one-way platforms, hear the hero anywhere, hover 56 px over the surface
under him, never lose interest and dive one at a time. Notice, wind-up, dive, burst, body and weapons are this card's.
The full rules: [BOSS.md](BOSS.md), "Beetle summon".

**Placement (built, [#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)).** `forest-roost`, forest-2's fifth room,
between `forest-scree` and `forest-ditch`, among known beats as the wolf's room was: a thorn root, the beetle, a falling stone.
A one-way ledge stands across the beetle's line: it flies over it and sinks behind it (D146). The first meeting's pocket is
under that ledge: the hero stands there while it hears him, flies up and hangs over him, and cannot commit, because the ledge
cuts its dive. Beside the ledge and on it he is dived at and can get out of the blast's reach. The author approved the room on
2026-11-26 and the flight over the ledge on 2026-11-27. Card, sketch and measured times:
[rooms/forest-roost.md](rooms/forest-roost.md).

### Mosquito swarm card (built, [D151](DECISIONS.md#d151-the-forest-mosquito-swarm-it-flies-like-the-bat-the-sword-only-scatters-it-and-a-stomp-kills-the-hero-645-240), [#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645))

Every other monster can be cut. The swarm cannot: the sword only parts it, and landing on it kills. It asks **go over it or
under it, or spend a shot**. It flies like the `Bat` at half its speed, to and fro on an authored line, and never reacts to the
hero, so it has no notice beat and no wind-up: the drawn cloud in motion is the whole warning (D7). Like every new monster it is met in
play, with no teaching room and no hint text.

The movement, the deadly contact and stomp, the harmless sword, the two kills and the free ways past are the author's
decisions of 2026-11-25; the author approved the rest of this card, with every recommendation, on 2026-11-27. Numbers are the
built values (D151). The hero's are the current ones (D166, [D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)), re-measured on 2026-12-04 under
[#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732) with `MosquitoSwarmTest`, `ForestHollowTest`, `RoomReplayTest` and scripted heroes at 60 frames a second on
the swarm fixtures: run 129 px/s, hitbox 14×28, jump launch 335 px/s under 758.5 px/s² (feet rise 77 px, 0.9 s in the air); the sword box runs from the floor to 46 px above it,
22 px past the hitbox front, grounded only, live from 0.2 s to the end of the 0.5 s swing; a fireball flies level, 9 to 19 px above the feet it was cast from; a stone thrown
standing leaves the hand 12 to 24 px up, covers about 97 px and rises to 34 px.

| Item | Built | Why |
| --- | --- | --- |
| Size and look | a loose oval cloud **22×18** px of 28 mosquitoes, **each a dot of 1 or 2 px** (a pale wing beside an ink or rose body, flickering to the wing or the body alone; the danger family, #236), in the plain pixels of the hive's stingers. **Every one flies freely over the whole cloud**, slowly, on its own path (a fixed function of time): the author's playtests of 2026-11-27 rejected the first 5×4 sprites, then a rim of dots that read as a drawn circle, and a flicker twice as fast as a real swarm (they now move about 6 px/s). Most of the cloud is the background between them | the `Bat` is one solid 16×16 shape with red eyes and flapping wings; the hive's stingers are a straight 8 px column of upright streaks falling together. The swarm is separate dots drifting every way at once |
| Lethal shape (D10) | the **core of the cloud: an oval 18×14 px**, 2 px inside the cloud all round (the author, 2026-11-27, with the free flight); the strays at the fringe are harmless. From the rim of the core the nearest dot is typically 1.7 px away, within 3.4 px 95 times in 100, at most 5.4 | what kills is the thick of what is drawn (D5); a rim kept drawn at every moment needed dots standing on it, which read as a circle |
| Movement | a straight line, horizontal or vertical, **25 px/s** (half the `Bat`'s 50: the author's playtest) to and fro inside Tiled `offNeg`/`offPos`; it never reacts to the hero | the author's decision; fixed motion gives the same crossing on every retry (D7) |
| Contact | **lethal on any side**, also during a swing (other monsters' contact is ignored while the hero swings). The death lands on the swarm's next frame, so a fireball or stone released on that frame wins the tie (#503, #505) | the sword must not protect |
| Stomp | **kills the hero**; no bounce | the author's decision; the exception to D4 |
| Sword | **never kills.** A swing that reaches the core scatters the swarm once: the mosquitoes are blown away from the hero. The near edge stays where it was, the far edge goes **12 px** further (the cloud 34×18, its core 30×14): out in 0.1 s, held 0.2 s, gathered in 0.4 s, **0.7 s** in all, longer than the 0.5 s swing: a second swing pressed as soon as the first ends (its blade out 0.2 s later) meets it still 46 % apart and blows it on from there | the blow is seen to land and to do nothing. The swing never pushes the cloud into the hero, and never moves it out of his way |
| Lethal while scattered | **yes, the stretched core.** The flight along the line goes on unchanged. A hero who stands swinging at an oncoming swarm is touched about 0.90 s after the blade first reaches it (`MosquitoSwarmTest`), and dies | a harmless scattered cloud would make the sword a way through, so a third answer the author did not ask for. The scatter does not shield a monster behind it: the same swing still reaches it |
| Fireball | **kills the whole swarm at once**; the ball is spent in its burst, as on any live monster | one rule for live monsters (bodies and gobs let shots fly on) |
| Thrown stone | **kills the whole swarm at once**; the stone stops there and drops, to be picked up again (D39) | the free ranged kill; the same rule as on any live monster |
| Thrown torch | **kills it, as a fireball does** (added to the author's stone and fireball with the card's approval) | it is fire, and it kills every other monster |
| Death, body (D101) | **no body.** The swarm is dead at once; its mosquitoes drop where they were, each one dim pixel (never under the floor), and fade, all gone within 0.8 s; killed by a fireball or torch they burn as 2 px embers in its fire colours for the first 0.25 s. Drawn as their own sprite frames, not particles. Nothing stays, nothing to crumble or burn, `RemainsTest` unchanged. D101's applies-to list gains "Mosquito swarm: no" | a heap of insects would not read at this size, and has no pose that differs from the living cloud |
| Sounds | **none while it flies** (the author's playtest, 2026-11-27: the loop heard while it was in view is removed). Two quiet, thin whines: `mosquito_scatter`, one mosquito darting out of the way, once per swing that scatters it; `mosquito_die`, several whining and falling silent one by one (instead of the shared `bounce`). Each name sounds once in a frame however many swarms start it (`FrameSounds`, #1103, D299). Synthesized, -31 dBFS RMS | D93: its act (evading, dying) is heard; the flight is seen, and mosquitoes are quiet |
| Jumping over | with the cloud 4 to 22 px above the floor, a running jump **towards** it clears it from a take-off window of **0.60 s** (centres 21 to 113 px apart). Jumping after a swarm that flies away leaves 0.51 s (centres 19 to 71 px apart); a jump on the spot never clears it (it drifts too slowly to pass under). On a short line it turns mid-jump: in `forest-hollow` the window is on its room card (measured, `MosquitoSwarmTest`) | the free answer, generous when met head on |
| Going under | a cloud whose bottom is **30 px** or more above the floor passes over the standing hero (28 px tall; its core is then 32 px up) | the other free answer |
| Shooting it | with the cloud 4 to 22 px up (its core 6 to 20), a standing fireball or throw hits it; higher up it takes a jump: a standing fireball hits a cloud whose bottom is up to 16 px up, a throw from about 100 px one up to 8 px up | the paid or carried answer, never required (D26) |
| Load checks (`MosquitoSwarm.problem`, mirrored in `check_tiled_links.py`) | on the whole 22×18 cloud (stricter than the core needs), along the whole line, with the 12 px of scatter either side: inside the room and the camera's view, clear of every solid, platform, hanging and moving object and of the whole fall of a falling branch or stone; no entrance body, `RoomExit` or `Checkpoint` inside it. A horizontal line has gapless floor under it (in the Swamp the crust and the mire count as floor, and so does black water: with hummocks at their tops, open between two banks of one height at the banks' top; the author, 2026-12-31) and a free way past: bottom at least 30 px up (under), or top at most 32 px up with 80 px of clear height (over). A vertical line has, in every cycle, at least **0.75 s** with one of those two ways open. A way **around** (over a ledge) is not judged by the check: such a placement would need the check extended | a free way past every swarm, checked at load (D7, D26) |
| Rollback (D3, D6) | a death or a revisit brings it back whole at its spawn; killed, it stays gone in a passed room | the enemy rules as they are |
| Assist | nothing is scaled | no warning or wind-up to lengthen; movement is never scaled (`TrapWarnings`) |
| Introduces (D72) | element `mosquito-swarm`, a `monster`: **the first the sword cannot kill, the first that a stomp makes deadly to the hero**; answered by passing over or under, or by a ranged kill. The flight of `bat-enemy`, slower, a different answer | new in what the player does, not in how it moves |

There are no particles: the one sprite sheet holds the dot's six 2×1 frames, the dead and the burning one included
(`assets/images/objects/monster-mosquito.png`). The gate measures the gathered cloud along its line
wherever it is placed (`check_contrast.py`): outline 0.354 to 0.605 in `forest-hollow`, above the active 0.28. Code:
`entity/enemy/MosquitoSwarm.java`; tests: `MosquitoSwarmTest`, `ForestHollowTest`,
`FirstMeetingPocketTest.forestHollowTheSwarm`, `AllocationBudgetTest.mosquitoSwarmThroughTheRealLevel`.

**Placement (built, [#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645)).** `forest-hollow`, forest-2's fifth
room, between `forest-roost` and `forest-ridge`, 736 px, four beats, nothing else new: **a swarm on a low
horizontal line** (jump it head on), **a thorn root** (known), and, since [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), **a second thorn root
just before a swarm on a vertical line** between 10 and 58 px up (jump both at once while the swarm hangs low, about 2.2 s of its
cycle; before that root it was walked under while it was high). The first meeting's pocket is on open floor just short of the first swarm's
line, with a **stone** beside the hero: the swarm is seen flying and cannot reach him, it can be thrown at from safety or
jumped, and the second swarm is still off screen. A fireball works too; the route needs neither. Mastered route 11.38 s
(scripted hero, `RoomReplayTest`, 2026-12-11). The author checked the room in the game and accepted it before the
re-tune (2026-11-28, #645). Card, sketch and measured times:
[rooms/forest-hollow.md](rooms/forest-hollow.md).

### Mob card: the RedMob and the YellowMob (built, [D173](DECISIONS.md#d173-walking-monsters-are-their-own-warning-the-forest-mobs-walk-their-ground-and-notice-the-hero-240-2026-11-30-amends-d58-d100), [#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240))

Approved by the author, built and checked by the author in the running game, 2026-11-30.

Before this card both mobs stood idle until the hero entered their range, then ran at him at once. Now **a calm mob lives on
its ground like a person: it walks, stands, looks back, walks again**. Seeing the hero it **notices him in its own body
language**, then does what it did before: the RedMob closes and whips, the YellowMob charges. The question each asks stays
the same; the player now also reads where the mob is going before it is alerted.

The author's decisions of 2026-11-30: the walk-and-stand rhythm that looks random and repeats exactly; notice from both
sides, in the zone and at the mob's height, as today; the YellowMob notices, then runs, with no separate wind-up; a RedMob
whose whip already reaches the hero winds up at once; the walk is the run frames slowed; the tunnel guard, the ranges and the
rooms stay as they are. The author approved the rest of this card with them. The hero's numbers are those of D166 and D169 (run 129 px/s,
hitbox 14×28).

| Item | Built | Why |
| --- | --- | --- |
| Size, boxes, contact | unchanged: 48×32 frames, body `rect(6, 4, 20, 28)`, hurtbox `rect(10, 6, 14, 26)`, the RedMob's whip box `rect(26, 4, 6, 28)`; touching the hurtbox kills in every living state, the walk and the notice included | only the behaviour changes (D5, D10) |
| Ground | the authored range (Tiled `offNeg`/`offPos`): the walk keeps the mob's position inside it, as every patrol does. A solid face or the edge of its floor ends a walk early; it never walks off or into a wall; only on its way home from a chase does it hop over a block or walk down off one (D336). A range of 0 means it never walks (the `forest-1` guard); object 16 keeps its one tile | the author controls where it can be (D7, D26); the spans on the room cards already assume this |
| Walk | **30 px/s** (hero 129, wolf's trot 40, beetle 24) with the run frames slowed in the same ratio, so the feet keep pace with the ground: frame time 0.1 s to about **0.27 s** (RedMob), 0.05 s to about **0.13 s** (YellowMob) | slow enough to read as calm at a glance; no new walk art (the author's choice) |
| Rhythm | a fixed cycle of **8 beats** per mob, each a walk of **0.6 to 2.2 s** and then a stand of **0.5 to 1.8 s** (the idle frames). Each beat's lengths, its walking direction and whether the mob **looks back** halfway through the stand are worked out once at spawn from the Tiled object id and the beat number, into fixed arrays. At an end of its ground it turns and walks the rest of the beat the other way. No random generator, no allocation per frame | looks irregular, differs between mobs, and is the same after every death and retry (D7); the player can learn it |
| Notice trigger | as today: the hero's hitbox centre inside the range and the hitbox overlapping the mob's own height, either side. **Added:** a walking mob also notices a hero at its height whose hitbox comes within **16 px** of its body | detection as today (the author); the added reach keeps a calm walk from running into a standing hero unnoticed (a patrol's far end can lie just outside the range) |
| Notice beat (D100) | **body language, no mark**: it stops, turns to the hero and plays two new frames, `notice1`, `notice2`, `notice1`, `notice2` (0.15, 0.1, 0.15, 0.1 s): **0.5 s**, **not scaled by the assist**. RedMob: `notice1` it straightens, hood thrust toward the hero; `notice2` it snaps the lash taut between its hands. No raised whip and no white eyes, which stay the wind-up's own. YellowMob: `notice1` it throws its mask up; `notice2` it drops its horns forward and stamps | D100's shared pattern; each pose differs from every walk, run and attack frame |
| Notice call | its own voice, once at the start of the notice: `red_mob_notice`, a sharp hiss ending in a short "ha"; `yellow_mob_notice`, a hoarse "hroh" | D100: no shared alert sound |
| Chase | unchanged: **80 px/s** toward the hero while he is in range and at its height. **A solid 16 px high is hopped (D336):** within 12 px of it the mob springs about 20 px up in one arc and runs on, in the run frames; no wind-up and no sound of its own. Calm, it turns at a block; only on its way home from a chase does it hop over one or walk down off it, to the floor it started on | slower than the hero, so running away works; a mob that has noticed the hero must be a threat to him (the author, 2026-12-30) |
| Losing the hero | out of range or height: it **stays alert** for **1.0 s**, standing and facing him. Back within that time, it runs at once with no new notice. After it, the mob is calm again: it stands for the rest of its next beat's pause, walks home without pausing if the chase left it outside its ground or off the floor it started on (D336), and goes on with its rhythm | a jump over the mob does not freeze it or repeat its call; the beetle forgets after the same 1.0 s |
| RedMob's whip | unchanged: it starts as soon as the whip box reaches the hero, **from any state** (calm, noticing, alert, chasing), and cuts a notice short. Wind-up `TrapWarnings` **0.4 s, 0.6 s with the assist** (D171), strike 0.2 s, recovery 0.2 s; afterwards it chases at once if the hero is in range, else it is alert | the wind-up is the warning; the tunnel guard and its room stay as they are |
| Wind-up sound (new) | `whip_windup` (0.4 s) and `whip_windup_long` (0.6 s, with the assist), a creak of the lash drawn back; `whip_crack` unchanged | heard before the strike, as the beetle, spider, snail and wolf are |
| YellowMob's attack | none of its own: after the notice it runs, and its touch kills | the notice is the pause that lets the hero get away (the author) |
| Sword, stomp, fireball, stone, torch | unchanged: each kills it in any state and leaves its body (D101) | no change to the answers |
| Assist | only the whip's wind-up (D171). The walk, the rhythm, the notice and the 1.0 s are not scaled | notices and movement are never scaled |
| Rollback (D3, D6) | a death, a retry or a revisit brings a living mob back calm at its spawn, facing left, at the first beat; killed, it stays gone with its body in a passed room. **Change:** today a revisited mob stands where it was left | the same rhythm every time, and as the other monsters |

**Rooms.** Geometry unchanged. The room tests of all seven rooms with a mob were run: one changed. In `forest-1-mob` the
straight walker who never swings was hit with the rhythm of the object id, so the author gave that mob another one: the
Tiled property `rhythm` (here 9) replaces the object id as the seed. With it the 5.23 s route passes again without a swing;
a probe of start delays 0 to 10 s in 0.1 s steps passed 98 of 101 without a swing (a one-off measurement, 2026-11-30).
Standing on the middle of the log is no longer a death: the walking mob is under that jump and is stomped
([rooms/forest-1-mob.md](rooms/forest-1-mob.md)).

Code: `entity/enemy/WalkingMob.java` (the walk, the notice, the chase, the hop and the alert, and the load check that floor lies under its feet where it starts and no solid in its range is higher than the hop), `RedMob.java`, `YellowMob.java`; the
notice frames are in `art/objects/enemy/red-mob.grid` and `yellow-mob.grid` (sheet cells (0, 3) and (1, 3)). Tests:
`MobWalkTest`, `RedMobWhipSoundTest`, `EnemyWindupAssistTest`, `Forest1MobTest`,
`AllocationBudgetTest.walkingMobsThroughTheRealLevel` (2.5 B/frame measured, ceiling 8). The author accepted the new frames
and sounds with that check.

### Magpie card (approved, D221)

*The idea is the author's, 2026-12-10; the card was approved by the author on 2026-12-11 ([D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219)). Numbers are starting values, tuned when it is built.*

Every monster so far hits the place where the hero is or was, so running on is always right. The magpie hits the place where he **will be**. Its question:
**can you stop?**

| Item | Approved card |
| --- | --- |
| What the player sees first | a black and white bird with a long tail on a bough about 160 px up, tossing a pine cone and catching it again. The bough grows from a trunk (D122); its danger colour is in the eye and the cone |
| Senses, notice (D100) | sees 224 px both ways along the floor, cut by solids. A hero in sight: it freezes with the cone in its beak, cocks its head and gives its own rattling call, 0.5 s. No mark over its head |
| What kills | the cone only. The bird never leaves the bough and is harmless to touch |
| The throw | only at a hero who is **moving along**. Wind-up 0.4 / 0.8 s: it rears back, and the falling stone's dark shadow (D245) grows on the floor at the spot it has chosen, where his speed will have carried him. The cone flies one parabola, a high lob: up about 90 px over the beak, then down on to the spot 0.6 s after the throw, its speed along the floor even all the way ([#1287](https://github.com/jlogicgames/edgard_in_kimeria/issues/1287)). It bursts there, hit or miss. Then 2.0 s until it can throw again |
| Every answer | **stop**, or turn back, once the shadow shows: the spot is fixed. Walk on under it in the 2.0 s. Stand still and it only plays with its cone. Sword: cuts the cone in the air, does not reach the bird. Stomp: only from a ledge above the bough. Fireball, thrown stone or torch: kills it, or breaks the cone and flies on. No answer needs ammunition |
| Why a blind runner fails | about 133 px ahead of him is exactly where he is when the cone lands; a jump does not change his speed. On the floor he is hit from any distance. Only a far throw (150 px and more) comes in at a slant, and a jump at the right moment can then carry him over it |
| A good opposite | a log that crumbles under a hero who stops; a low swarm coming up behind; a plain falling stone, which hits the one who stands |
| Reskin? | no. The snail shoots along a level line at anyone on it and is jumped; the stone that strikes ahead does it once, from a fixed place. The magpie does it again and again wherever he runs |
| With the assist | the longer wind-up lands the cone behind a runner (D220) |
| Fits the rules? | one hit: yes. Room height: yes, the bough hangs at about y 144. The aim is worked out from his speed, never rolled (D7) |
| Body (D101) | it falls and lies on the floor, wings open; soft, it lies still when somebody passes; from the kill on, in the air too, it crumbles and burns (D291) |
| First met | `forest-nest` (`forest-3`): the pocket is beyond its 224 px, where it is seen tossing its cone |

**Built (#949, `Magpie`, `MagpieFx`, `MagpieBough`).** The bird is a 32x24 frame (hitbox 20x19) standing on its own bough sprite, which stays when the bird is gone; `trunk=left|right` says which side the trunk is on and `check_branch_roots` lays the root 3 px over its bark (D122). The load check (`Magpie.problem`, mirrored by `magpie_problems` in `tools/check_tiled_links.py`) wants the bird, its bough and 104 px over it inside the room, no solid in its body or in those 104 px (a lob ends at the room's top as at a solid), the floor 120 to 200 px under its feet and no entrance, checkpoint or portal within 256 px (224 + 32) of its sight, and no magpie in a cave (D311, D313). It sees the hero's centre within 224 px either way from 24 px above its feet down, along a ray from the beak that solids cut, and forgets him 1.5 s after he leaves sight. Notice is 5 x 0.1 s, unscaled by the assist. It commits only at a hero with |vx| above 40 px/s, at the spot `centre x + vx x (0.4 + 0.6 s) - 3 px`, always with the base 0.4 s warning so the longer-warnings assist (D220) lands the cone behind a runner; the spot is clamped inside the room, moved to the nearest pit lip (6 px onto the floor) when it is over a pit, and set at the first standing surface found from a jump's height (77 px) over his feet, so a step of any height does not hide the hero who jumps onto it, never inside a solid and never under a roof or beside a wall the cone cannot pass (the cone's column is checked from 22 px over the beak down; a roof higher than that ends the cone in its flight; a falling platform that has given way is no surface). A hero carried by an escalator counts as moving: the spot lies on the platform's own top, where it will be when the cone lands (the platform's own motion is not followed round its stop, and a vertical carrier moves him up or down, not along, so a still hero on it is not thrown at); standing still on a running platform gets him hit, walking against it or off it saves him. The falling stone's dark shadow grows on the floor at the spot from the commit on ([D245](DECISIONS.md#d245-the-magpies-cone-falls-under-the-falling-stones-shadow-2026-12-11-amends-d221-d240)). The shadow's bottom edge lies on the floor line. The cone ends, with its burst, at the first solid on its swept path (a slab or a wall never lets it through). The cone flies one parabola ([#1287](https://github.com/jlogicgames/edgard_in_kimeria/issues/1287)): its speed along x is even and its fall steady (3600 px/s²), so with the floor 160 px under the bird it rises 88 px over the beak in 0.22 s and lands after 0.6 s; to a spot on a ledge it is lobbed higher. A flatter lob (1900 or 3000 px/s²) struck a hero who had already stopped short of the spot with the bird behind him (`forest-wolfrun`). It is lethal as an 8 px core along its whole path and as a burst of 18 px by 14 px for 0.12 s at the landing (D93); a hit lands on the bird's next frame, so a blade in the same frame wins. A cone breaks to the sword and a stone and burns to a fireball or a torch, which fly on; a cone in the air outlives a bird killed after the throw (the magpie stays until its cone has ended, even if the body is gone), and a bird killed in its wind-up throws nothing. Reload is 2.0 s. The body falls to the floor under it, lies with its wings open (hitbox 24x10) and keeps its live palette (D101). A simulated runner (both ways, 30, 60 and 144 fps, a jump begun at every sixtieth of a second up to 1.6 s) is hit in all 2352 runs, thrown at from close by, and a jump saves nobody from a throw of less than 140 px (`aJumpDoesNotSaveAnEvenRunnerFromANearThrow`); on the floor he is hit from any distance (`anEvenRunnerOnTheFloorIsHitFromAnyDistance`), and from 150 px and more about a third of the jumps carry him over the slanting cone. Who stops or turns back is missed, near and far, up to 0.7 s after the shadow shows (`aHeroWhoStopsOrTurnsBackIsMissedFromNearAndFar`); in the air, up to 0.4 s (`aHeroWhoStopsInTheAirInTimeIsMissed`). The bird's frames hold the cone in its beak (hold, toss1, catch, cock, call, rear); the one drawn apart is the cone in the air of the toss2 frame, so there is never a second one. Tests: `MagpieTest` (a slab, a stub and a wall in the cone's way, a 16 px step, riders on a running and a vertical escalator, the tie, the weapons really thrown), `MagpieFxTest` (peaks soft 54 of 72, hard 115 of 144), `RemainsTest`, `AllocationBudgetTest.magpieThroughTheRealLevel` (0.0 B/frame, ceiling 8), `MagpieLinksTest`.

**In a cave ([D313](DECISIONS.md#d313-the-dripping-stalactite-a-running-drop-in-the-magpies-place-1166-2026-12-22), [#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166)):** no magpie lives there. The [dripping stalactite](TRAPS.md#dripping-stalactite-dripstalactite) asks the magpie's question with the magpie's aim, shadow and reload, shared through `entity/objects/AimedThrow.java`; it has no notice and cannot be broken, only its drop can. The cave with it was seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)); web and phone are not checked ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

### Hedgehog card (built, D221, [#950](https://github.com/jlogicgames/edgard_in_kimeria/issues/950))

*The idea is the author's, 2026-12-10; the card was approved by the author on 2026-12-11 ([D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219)). Built: the table below is the card, the second table what was measured on the build.*

The answers a careless player has are swing, stomp and run. The hedgehog closes all three for a moment. Its question: **can you wait for it?**

| Item | Approved card |
| --- | --- |
| What the player sees first | a small hunched beast, about 14 px tall, shuffling to and fro at 20 px/s with its spines flat; a bare snout is the soft side |
| Senses, notice (D100) | hears 160 px either way at its own height. It stops, its snout goes up, it huffs: 0.5 s |
| What kills | its **spines**, while it is rolled up: touching it, also in the middle of a swing, and landing on it |
| The cycle, while he is near | rolls up with the spines rising (0.4 / 0.8 s, harmless), **rolled up 1.6 s**, unrolls 0.3 s, **sniffs about 1.0 s, soft**, and again. It never moves from its spot while he is near |
| Every answer | **wait until it unrolls**, then sword or stomp it. Rolled up, the sword clinks and does nothing. Fireball, thrown stone or torch: kills it at any time, at a price, never needed. Jumping over it works where there is room |
| Why a blind runner fails | from 160 px he needs 1.2 s, and after 0.9 s it is rolled up. He runs, swings or drops on to spines |
| Where it must stand | **where it cannot simply be jumped:** a 48 px tunnel, or under a swarm or a bat. On open floor it is one hop, so only its first meeting is there |
| A good opposite | something that punishes the wait: a puffball or a hive over the waiting place, a stone that falls on the one who stands, the bramble chase |
| Reskin? | no, with that placing. The snail shoots and is harmless to touch; here touch is the danger and there is no shot. The RedMob in the tunnel of `forest-1-guard` is closest, and the sword beats it at any moment |
| Fits the rules? | one hit: yes. Passage (D167): a 48 px tunnel is the lowest allowed and is enough |
| Body (D101) | on its back, spines down, four paws up |
| First met | `forest-burr` (`forest-3`): from a step 32 px up it is heard and seen rolling up below; the tunnel comes after |

**As built** (`entity/enemy/Hedgehog.java`, `effects/HedgehogFx.java`; tests `HedgehogTest`, `HedgehogFxTest`, `RemainsTest`, `AllocationBudgetTest.hedgehogThroughTheRealLevel`; fixtures `hedgehog-*.tmx`):

| Item | Built |
| --- | --- |
| Frame and body | one 24×16 sheet of 13 frames (`walk1`, `walk2`, `look`, `huff`, `curl1`, `curl2`, `ball1`, `ball2`, `open1`, `open2`, `sniff1`, `sniff2`, `dead`); hitbox 18×13 at (3, 3) of the frame, feet on the frame's bottom. Soft: a low dark-plum beast with a pale bare snout, an ear, an eye and flat spines. Rolled up: a bright crimson ball with long pale-tipped spines, the one hue-and-shape change the eye reads from afar |
| Patrol | `SHUFFLE` 20 px/s inside `offNeg`/`offPos`, `PAUSE` 0.8 s at each end, silent while calm. Only a hedgehog placed with a range walks: the first of `forest-burr` does (`offNeg` 2, `offPos` 1, [#1011](https://github.com/jlogicgames/edgard_in_kimeria/issues/1011)); the other 15 stand where they are placed (range 0/0), so "shuffling to and fro" in the card above holds for one of 16 (a walking hedgehog moves the place where the hero strikes it, so a room takes one only after its route and its 20 s, D19, are measured again; the two other burr hedgehogs and the list of the rest are in [#1011](https://github.com/jlogicgames/edgard_in_kimeria/issues/1011)) |
| Hearing | 160 px either side of the body, from the floor line up 80 px (`HEAR_BAND`, D167: a hero on a 48 px step is heard), not cut by solids. A hero who is out of hearing for 1.5 s is lost, but only at the sniff: never out of the middle of a roll or a ball |
| Cycle | `NOTICE` 0.5 s (`look`, `huff`, `look`, `huff`; its own `hedgehog_notice` huff, not scaled by the assist) → `ROLL` the warning of `TrapWarnings.DEFAULT_WARNING_SECONDS` (0.4 s, 0.8 s with the assist, sampled once; `curl1` then `curl2`, the specks rising; `hedgehog_roll` / `hedgehog_roll_long`, ending in a rattle as the spines lock) → `ROLLED` 1.6 s → `UNROLL` 0.3 s → `SNIFF` 1.0 s → `ROLL` again. Measured by `HedgehogTest.theCycleRunsItsTimesWithBothWarningsAndItNeverMoves` within 1.5 frames, both warnings |
| What kills | only `ROLLED`: any contact, also in a swing (`touchesDuringSwing`), and a landing (no stomp, no bounce). The touch is resolved on its next frame (`contactDue`, as the swarm's), so a fireball, stone or torch of the same frame wins the tie |
| The sword | rolled up, it clinks once a swing (`hedgehog_clink`, five pale sparks away from the blade, no blood) and does nothing; a clink stops the blade only for targets farther from the hero than the ball, so a soft monster nearer than the ball still dies to the same swing and one behind it is shielded (`Player.checkAttackCollisions`; a farther soft monster listed before the ball in the map still dies, as every first-listed target does). The blade reaches 22 px past the hero's body, so a hero 10 px from the spines swings safely. Soft: sword (the usual blood spray) and stomp (the normal bounce) kill. Fireball, thrown stone, torch: kill in every state |
| Blind runner, 48 px tunnel | plain run: dies at every start, both warnings. Jumping: dies at every start without the assist; with it the soft wind-up (0.5 + 0.8 = 1.3 s) outlasts the run in from its hearing (160 px at 129 px/s = 1.24 s), so a hop can land on it: 74 of 84 jumping runs died. Swinging at random (a swing holds the hero still, so he waits outside its reach): 146 of 196 died, the rest arrived while it was soft and passed or killed it. The patient hero (waits outside reach, swings while it is soft) lives and kills it in both warnings |
| Authoring check | `Hedgehog.problem` at load, mirrored by `tools/check_tiled_links.py` (`hedgehog_problems`, constants read from the Java): the range inside the room, whole floor under it, no solid in its body's way, no entrance, checkpoint or return portal within 160 px (`HEAR_RANGE`) of its range, horizontally: a retry point inside its hearing would give a free pass (the exit exempt); floors count one-way platforms, solids do not |
| Cost | `HedgehogFx` pools of 40 and 80 from measured peaks of 30 and 57 (three hedgehogs rolling up at the assist's 0.8 s, clinked twice each, and three dying; 40 seeds, 30/60/144 fps); 0.1 B/frame through the real level (ceiling 8) |
| Body (D101) | `dead` on its back, spines down, four paws up, in its live palette; sways like the beetle's (D291), crumbles by sword or stomp, burns by fire (`RemainsTest`) |

### Owl card (approved, D221)

*The idea is the author's, 2026-12-10; the card was approved by the author on 2026-12-11 ([D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219)). Numbers are starting values, tuned when it is built.*

From the 1994 Forest (the owl on the high branch, [ORIGINAL_TRAPS.md](ORIGINAL_TRAPS.md), scene S13). Its question: **can you stand perfectly still, when you are told to?**

| Item | Approved card |
| --- | --- |
| What the player sees first | a big owl on a high bough, about y 96, asleep; then two great eyes that open, look and shut, over and over. The eyes are the brightest thing in the room |
| The clock | shut 2.4 s, **lids lifting 0.4 / 0.8 s, open 1.2 s**, the same on every try; it starts anew with the room. The first time he comes within 256 px it turns its head to him and hoots, 0.5 s |
| What kills | while the eyes are open, **any movement of his own** within 256 px and in its sight: a step, a jump, a fall, a swing, a throw. It dives on him, 0.35 s, and does not miss. Being carried by a lift is not his movement |
| Every answer | **freeze**, feet on the floor, before the eyes are open; or stand behind something solid, which hides him; or pass while they are shut (about 350 px of running). Stomp: no. Sword: the blade meets the dive if it is already out, a hard answer for the brave. Fireball, thrown stone or torch: kills it. No answer needs ammunition |
| Why a blind runner fails | he is moving, and a jump begun too late is still in the air when the eyes open |
| A good opposite | everything that kills the one who stands: the plain falling stone, a crumbling log, a swarm, the snare (cutting it is a movement) |
| Reskin? | no. Every clocked trap makes one **place** deadly for a time; the owl makes **moving** deadly everywhere it can see |
| Warning | D100 asks for a notice and then a wind-up. Here the lifting lids are the wind-up, and they come before he does anything; the dive needs no second one. The author approved this exception with the card (D221) |
| Fits the rules? | one hit: yes. Room height: yes, it sits at y 96 and the moon is kept clear of it. It must not see farther than the player does, hence 256 px of the 320 in view |
| Body (D101) | falls and lies with one wing spread, eyes shut; soft, it lies still when somebody passes; from the kill on, in the air too, it crumbles and burns (D291) |
| First met | `forest-hush` (`forest-4`): the pocket is just out of its 256 px, the eyes in full view |

**Built (#955, `Owl`, `OwlFx`, `OwlBough`, D250).** The bird is a 32x32 frame (body box 24x28) on its own bough sprite (`OwlBough`, 48x10, stays when the bird is gone); `trunk=left|right` is required and `check_branch_roots` lays the root 3 px over bark (D122). It never moves until it dives. The clock starts with the room (a retry, a revisit and an entry all restart it): shut 2.4 s, lids lifting for the shared `DEFAULT_WARNING_SECONDS` (0.4 s, 0.8 s with the assist, sampled each cycle), open 1.2 s. The optional `phase` property (seconds from 0 up to under 4.0, the cycle at the base warning, read strictly) starts the clock that far in, so two owls can alternate. It looks and hoots (0.5 s, not scaled by the assist, no mark over its head) the first time the hero's centre is within 256 px of its eyes and in its sight; the look changes nothing on the clock. Sight is a line from its eyes to his head, chest or feet that no solid cuts (a one-way platform hides nothing). While open, with the hero alive, in the same room, within 256 px and seen, and moving of his own (`Player.isMovingOfOwn`: in the air, walking, climbing a ladder, swinging, throwing, casting, pulling a lever, carrying or putting down) it dives for 0.35 s, homing on his centre every frame, and kills. Standing still (facing either way), crouching still, hanging still on a ladder and being carried standing by a lift, belt or moving platform are not movement. A dive begun goes on whatever he does; it is harmless if he died of something else meanwhile. The blade, a fireball, a stone or a torch kill it in the dive or on its bough; a dive's touch lands on the owl's next frame, so a hit on the frame of contact wins the tie and he lives; a stomp never kills it. It leaves a body (D101) that falls to the floor, one wing spread, eyes shut. Load checks (`Owl.problem`, mirrored by `owl_problems` in `tools/check_tiled_links.py`): not in a cave (D311), the bird, its eyes and bough inside the room, no solid in its frame, a floor of at least 64 px under its feet, and no entrance, checkpoint or portal within 288 px (256 + 32) that its eyes see; one hidden by a solid is fine. The four sounds (`owl_notice`, `owl_lids`, `owl_lids_long`, `owl_dive`; the lids' creak is heard within 384 px) were heard and accepted by the author in the run of 2026-12-17 ([PLAYTEST_9.md](PLAYTEST_9.md#what-this-playtest-verified), [#955](https://github.com/jlogicgames/edgard_in_kimeria/issues/955)). Gates: `OwlTest`, `OwlFxTest`, `RemainsTest`, `AllocationBudgetTest.owlThroughTheRealLevel`.

**In a cave ([D311](DECISIONS.md#d311-tenth-playtest-no-birds-in-a-cave-and-a-greater-wave-for-the-tablets-piece-1165-to-1167-2026-12-22), [#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165)):** no owl lives there. The [watching crystal](TRAPS.md#watching-crystal-crystal) asks the owl's question with the owl's clock, sight and movement rule, shared through `entity/Watch.java`; it shoots a splinter instead of diving.

## Rooms, dangers and skill development

A room should provide a short meaningful section for observation and execution.
Within a level, familiar mechanics recur under different conditions to develop
skill; the next level increases difficulty or adds an element. A stage develops
its leading mechanic over several levels.

**Every room gives something new ([D72](DECISIONS.md#d72-every-room-gives-the-player-something-new), playtest F20).**
Each room introduces, develops or combines at least one element the player has not met in that form; a reskin or
more of the same geometry does not count, and outside the tutorial a room introduces at most two elements, one unknown
at a time. Since [D105](DECISIONS.md#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) a room is also dense, about one beat every 3 s of the mastered route (3 beats or more),
and a new element is first met in a safe pocket among known beats, not in a room of its own. Familiar mechanics recur
for mastery and fill the room, but never as the whole of it. Every shipped room has a
card in [ROOM_CARDS.md](ROOM_CARDS.md) with its role (lesson, variation, combination, challenge, approach, reward,
rest, boss), purpose, novelty and D19 times, checked against the maps by `RoomCardsTest`; rule and workflow in
[ROOMS.md](ROOMS.md#every-room-gives-something-new-d72). A level plan for campaign planning (#133) is a sequence of
cards whose novelty ledger passes before any map is built. The Primal Planet study (#352, "Reference research")
supports counting a known element on a new surface as a develop and suggests one memorable landmark per room and a
calm, wordless beat after a dangerous one. The 2026-11-16 audit found the Forest's later levels overloaded rather
than repetitive (`forest-1-traps` [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375), `forest-entry` [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376)).

Solutions can involve avoidance, timing, melee/ranged attacks, mechanisms,
carrying or throwing. Every room need not support every option.

Preserve readable danger under [D5](DECISIONS.md#d5-hits-must-be-fair) and
[D7](DECISIONS.md#d7-traps-are-deterministic-puzzle-elements): the player understands
what killed them and can apply that knowledge on retry. New traps keep Accessibility
support for longer warnings.

**Authoring proposals to test:** a safe observation position; light, sound and
movement as clues to hidden dangers; an introduction → variation → combination →
final challenge progression. These are techniques, not a mandatory room template
(the room card of D72 is the mandatory record; the progression is one way to fill its roles).

## Idea reserve

These ideas from the author's notes and discussion remain candidates, not a promise
to implement everything.

| Group | Possible elements |
| --- | --- |
| Mechanisms | Levers/plates opening doors, lowering ladders/bridges or starting platforms; throwing at a distant lever. |
| Supports and weights | A support shaking before it falls; a dropped platform/stone affecting an obstacle or enemy. Activation and damage remain undefined. |
| Traps | Arrows and deflecting them; falling rocks; cutters; electrical discharges; quicksand. |
| Light and creatures | A removable wall torch; throwing it to light the path; insects attracted to light; spiders repelled by it; eyes in darkness. |
| Other items | Protection from one danger type; bottles with different effects; incendiary mixture. Inclusion and readable properties undecided. |
| Movement and combat | Standing look up/down was implemented in #95 and removed in D111; crouching remains open. Visible enemy windups; enemies reacting to the hero's arrival. Vertical ladders are already accepted above. |
| Atmosphere and feedback | Parallax, fireflies, fog, landing/mechanism dust, moving bushes/vines and restrained camera shake. Effect candidates from pixelfx: [#396](https://github.com/jlogicgames/edgard_in_kimeria/issues/396). |

This list does not establish implementation status: old checklist marks refer to
different project versions. Check current behavior against [GAMEPLAY.md](GAMEPLAY.md)
and [feature parity](DEVELOPMENT.md#feature-parity). Candidates such as fog or hit
protection may require explicitly revising previous decisions.

## Open decisions and the existing build

Further discussion must specify:

1. Forest, Swamp and Fortress mechanics, plus concrete Steppe wind rules.
2. Validation of 4, 5, 6 and 7 levels a stage (D219), pacing, bosses and fragment acquisition.
3. Double-jump acquisition (including on ladders) (the wall jump was removed, D121); #95 dispatch and #99 ladders are implemented.
4. Ranged stock, rare refills and restoration after Continue.
5. Later stages' elixir and fireball prices, coin income and recipes (the Forest's are decided, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)).
6. Persistent tablet progress and the story's conclusion.

The test build retains its explicit contracts in [MVP.md](MVP.md),
[DECISIONS.md](DECISIONS.md), [ROOMS.md](ROOMS.md), [HEALER.md](HEALER.md) and
[BOSS.md](BOSS.md). Its two-level limits do not constrain the full campaign's intent.
Accepting a design does not mean current maps and mechanics have changed.

When implementing a campaign feature, explicitly reconcile the relevant contracts
and update status. Earlier checks do not validate new mechanics. The active release
checklist is [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md); use the [index](README.md)
for topic navigation.

<a id="design-maintenance"></a>

## Maintaining the design during development

**This is a living document**, updated through discussion and development.

1. Record accepted author decisions in the relevant section. Clearly label proposals,
   research findings and unselected alternatives.
2. If implementation or testing changes a rule, update this design and the topic
   document alongside that work. An accidental code behavior is not an accepted decision.
3. Record consequential decisions in [DECISIONS.md](DECISIONS.md), including date,
   rationale, scope and a link to the full description here.
4. [GAMEPLAY.md](GAMEPLAY.md) describes available behavior. Do not mark wind, carrying,
   ladders or a shop implemented before they exist.
5. Add documents/topics to the index and check relative links/headings. Keep earlier
   validation reports as history. Update [ROADMAP.md](ROADMAP.md) when order, scope
   or exit criteria change; prototype/playtest evidence refines the plan.
6. Revise duration and content estimates after measurement. Separate targets,
   measured results and author impressions.
7. Discussion and drafts are Russian; prepare documentation in English before
   committing. A commit requires the author's explicit authorization.

**2026-10-20 clarification sequence:** accepted Steppe wind, ladders, one carried
object, sword availability while carrying and a separate throw on ranged. The 5 × 5
model needs measurement. Then accepted #95 controls, double jump from Steppe,
limited coins with an elixir/fireball choice and a roughly 40-second retry target.
The latest clarification replaces both 40 seconds and the earlier 3–5-minute learning
assumption with **about 20 seconds mastered / about 60 seconds first learning**.
This is a testable hypothesis (D19), not verified genre statistics. [D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19) (2026-12-10)
later replaced the 20-second target with shorter rooms and kept 20 seconds as the ceiling. Shop numbers and
exact skill rules remain open.

<a id="research-references"></a>

## Reference research

Checked 2026-10-20. Examples inform decisions; they do not decide for the author or
establish average room durations.

- [Justin Stander interview](https://www.gamerevolution.com/originals/520685-katana-zero-interview):
  Katana Zero's creator connects sustained interest with new enemies, mechanics,
  situations and story; it does not establish a 3–5-minute room norm.
- [Deathless Katana Zero recording description](https://steamcommunity.com/sharedfiles/filedetails/?id=1782557503):
  Factory 00:37 → Hotel 01:27 → Club 02:45 implies 50 and 78 seconds for the first
  two chapters in this run. One fast run cannot establish average first-play time.
  Indexed description inspected; video playback/frame timing not performed.
- [The Expendabros publisher description](https://store.steampowered.com/app/312990/The_Expendabros/):
  ten missions; no average room or flag-to-flag duration stated.
- [LostWinds developer description](https://store.steampowered.com/app/447780/LostWinds/):
  wind supports jumps/gliding, affects enemies and helps solve puzzles.
- [The Wind Waker HD Nintendo manual](https://www.nintendo.com/eu/media/downloads/games_8/emanuals/wii_u_6/thelegendofzelda_windwaker_hd/ElectronicManual_WiiU_TLOZWWHD_EN.pdf):
  the leaf creates gusts that move enemies/objects and uses wind while airborne.
- [Super Mario World Nintendo manual](https://www.nintendo.co.jp/clvs/manuals/common/pdf/CLV-P-SAAAE.pdf):
  shared Y actions, holding to carry and release-to-throw.
- [Ocarina of Time Nintendo manual](https://m1.nintendo.net/docvc/NUS/USA/CZLE/CZLE_E.pdf):
  contextual action labels and a separate sword button.
- [Super Mario 3D World Nintendo manual](https://csassets.nintendo.com/noaext/image/private/t_KA_PDF/manual-WiiU-Super_Mario_3D-World):
  hold/release carrying/throwing, with the fire attack documented separately.
- [Spelunky 2 item-control guide](https://attackofthefanboy.com/guides/spelunky-2-how-to-pick-up-drop-use-and-throw-items/):
  down + attack picks up/places; a third-party guide, not developer documentation.
- [Lies of P Xbox demo impressions](https://news.xbox.com/en-us/2023/06/08/lies-of-p-demo-hands-on-impressions-souls/):
  the author clarified this was the intended Korean puppet game. Boss-lost currency
  appears outside the arena, easing retrieval but unlike Edgard's instant room retry.
  Currency loss and retrieval punishment are not added to Edgard's design.
- [Personal Celeste playthrough analysis](https://kaikuehner.com/blog/difficulty.html):
  estimates ordinary-screen death costs at roughly up to 30 seconds, distinguishing
  later challenges. One player's experience, not a measured average/developer standard.
- [TetherGeist developer interview](https://somanygames.co.uk/articles/tethergeist-developer-interview/):
  frequent checkpoints and instant retries avoid long replays; harder rooms/secrets
  are optional. No average room duration or one-minute learning figure is given.

**Placed (#500, D105, cards approved by the author 2026-11-19):** met in `forest-1-spider` from a one-way step inside its sight and above its line, where it notices and watches without spitting, after the spider and out of view while the spider is met; then on the block top of `forest-1-climb`, where the hero waits for the lift and the spider climbs, and under the ladder slab of `forest-1-route`, before the spider's drop. Room cards: [ROOM_CARDS.md](ROOM_CARDS.md). Since D166 a walker (129 px/s) first seen at the edge of its sight is at its mouth when it spits (176 px of sight is 1.36 s of his walk, notice and wind-up are 1.3 s); the gob flies at 155 px/s, so it is still never outrun.

### Primal Planet level study (playtest F16, [#352](https://github.com/jlogicgames/edgard_in_kimeria/issues/352))

Checked 2026-11-15. Ideas only: no level, art, name or text of the game is copied. **Method
limit:** nobody on this project played Primal Planet or watched footage for this study. It
rests on three reviews and the store page, each read through a page-summary tool, not
frame by frame. The game is a 2025 solo-developed pixel-art **metroidvania** with survival
and crafting (one open, interconnected map), not a screen-by-screen platformer like Edgard,
so room-structure findings transfer only as principles. The sources say little about traps
and nothing about measured contrast; those rows say so instead of guessing. Review scores
are deliberately not cited (no primary page was read).

Sources, used as the tags below: **Gameluster**
([review](https://gameluster.com/primal-planet-review-a-snappy-dinovania/)), **Into Indie**
([review](https://intoindiegames.com/reviews/primal-planet-review/)), **Tech-Gaming**
([review](https://www.tech-gaming.com/primal-planet/)), **Steam**
([store page](https://store.steampowered.com/app/2350270), developer description).

| Aspect | What the sources report | Takeaway |
| --- | --- | --- |
| Structure | One map of biomes: forest, plains, mountains, ocean depths (Steam). A mobile village hub for healing, upgrades and skills; an ocean side with secrets and breath-hold challenges (Gameluster). Hidden alcoves, alternate routes, and revisits with new abilities; this review says players rarely get completely lost (Tech-Gaming). **The reviews disagree on orientation:** with no objectives or quest log, players loop back through the same caves, thorns and cliffs, and the local maps are cluttered and lack useful markers (Into Indie). | Variety and wayfinding are the contested points; sameness and lost players are the named failure ([#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351)). |
| New elements | Opens with a T. rex chase and gives most of the moveset quickly; double jump and air dash come from skill points; aliens appear fairly early; the water section has its own enemies and items, and there is a boss (Gameluster). Weapons and upgrades arrive slowly (Tech-Gaming). The spear can be set on fire to burn overgrown fields and open new areas, and puzzles build on that (Tech-Gaming). Survival items are introduced with little explanation (Into Indie). Too many skills, some redundant (Gameluster). | One tool that changes how the world can be crossed, introduced slowly, gives rooms something new without new assets; unexplained items are a fault ([#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351)). |
| Creature readability | Enemies move fast and sometimes turn without warning, but encounters are short and the speed is not overwhelming (Gameluster). Early enemy attacks are telegraphed; later enemies hit much harder, often without warning, the difficulty spikes instead of rising gradually, and the reviewer is sometimes destroyed in a room without understanding why (Into Indie). Boss fights need pattern recognition (Tech-Gaming). Enemy sprites read as menacing (Gameluster). | Telegraph first, then raise damage; an unexplained death is the complaint ([#348](https://github.com/jlogicgames/edgard_in_kimeria/issues/348)). |
| Traps | Not described by any of the three reviews. Steam lists bait, traps and stealth as player tools. Tech-Gaming says exploration feels risky, with enough unexpected dangers to keep players cautious. | Hazard readability: not established. Surprise danger is praised only in general terms. |
| Colour and contrast | Backgrounds change palette across four times of day, and the ocean is singled out as pretty (Gameluster). Praised colour and detail: jungle treetops, bioluminescent caves, drifting fireflies, shimmering deep water; the review does not say whether hazards separate from the background (Into Indie). Sunsets and shadowy caverns stand out (Tech-Gaming). Complaints are about maps and items: cluttered local maps and hard-to-tell items on a small screen (Into Indie). | Atmosphere is praised; clutter is the complaint, in maps and item lists. Hazard-versus-background contrast: not established ([#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344)). |
| Environmental storytelling | No dialogue; the pixel art carries the story, and a village mural shows a map (Gameluster). Story through movement, music and small moments such as resting by a fire (Into Indie). A hostile, alive jungle and a soundtrack mixing prehistoric instruments with synth (Tech-Gaming). | A single wordless visual beat can carry story and direction at once. |
| Rest vs danger | An intense opening, then a slower loop that the reviewer finds mismatched; checkpoints do not heal; full healing and skills are at the village; enemies and resources respawn quickly so grinding is easy (Gameluster). Rough pacing and a jagged difficulty curve (Into Indie). The customary rhythm of exploration, upgrades and intermittent backtracking, a familiar pattern rather than praise (Tech-Gaming). | Our own principle, not a source finding: a calm beat works as contrast only if the danger after it matches what the calm promised. |

#### Adopt (as principles, in Edgard's own terms)

1. **Give each room one identity and one landmark a player could name afterwards**, so
   rooms do not blur together. This answers the same-caves complaint (Into Indie); it is our
   principle, not something the game is shown to do. [#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351).
2. **A tool or element that changes how the terrain can be crossed** (the way fire opens
   overgrown paths, Tech-Gaming) counts as "something new" for a room, introduced once and
   then reused in later rooms. [#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351).
3. **Telegraph before damage:** a hazard or creature shows its tell on the first encounter,
   and severity rises only once the tell is learned. A death the player cannot explain is a
   defect (Into Indie). [#348](https://github.com/jlogicgames/edgard_in_kimeria/issues/348).
4. **Keep encounters short and the rhythm legible** (Gameluster); this matches Edgard's
   instant room retry. [#348](https://github.com/jlogicgames/edgard_in_kimeria/issues/348).
5. **An atmospheric background is acceptable only with a clear active layer on top.** The
   reviews praise atmosphere and criticise clutter in maps and item lists; the scene-level
   hazard contrast is not reported, so this is our rule supported only indirectly. Fits the
   three-tier background / decor / active rule. [#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344).
6. **Our own principle, not a source finding: a calm beat after a danger beat, told with a
   wordless visual** (the sources show a fire and a mural as wordless visuals, Gameluster and
   Into Indie) rather than text. [#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351).

#### Do not adopt, and why

1. **Open interconnected map, backtracking, survival and crafting loops, grinding:** a
   different genre. Edgard is a room-by-room campaign with instant retry; backtracking and
   resource loops would break the room-novelty rule, which assumes each room is new
   (Gameluster, Tech-Gaming). [#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351).
2. **Intense opening then slower loop, and hard hits without warning:** reviewers name the
   pacing mismatch (Gameluster) and the unannounced hits (Into Indie) as faults. Edgard
   keeps a steady curve and readable hazards. [#348](https://github.com/jlogicgames/edgard_in_kimeria/issues/348).
3. **Cluttered maps, no markers and unexplained items** (Into Indie): the recorded weakness;
   we must not reproduce it. [#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344)
   and [#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351).
4. **Time-of-day palette shifts as a contrast tool:** they vary the background, which the
   fixed three-tier rule must keep stable, and the sources give no evidence they help
   readability (Gameluster). [#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344).
5. **Any concrete hazard, enemy, skill or story element** (flaming spear, T. rex chase,
   alien plot): the value here is the principle, not the content.
