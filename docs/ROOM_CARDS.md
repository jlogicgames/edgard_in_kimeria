# Room cards

One card per shipped room, each in its own file, `docs/rooms/<room>.md`, so that two people editing two rooms never meet in one
file; the index at the end of this file lists them in play order. The rules the cards serve are [D72](DECISIONS.md#d72-every-room-gives-the-player-something-new): every room introduces, develops or
combines at least one element the player has not met in that form; and
[D105](DECISIONS.md#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499):
every room keeps the player busy, about one beat every 3 s of the mastered route, and a new element is met in a safe
pocket, not in a room of its own. How to write a card and when:
[ROOMS.md, "Every room gives something new (D72)"](ROOMS.md#every-room-gives-something-new-d72) and its section
"Density and first meetings (D105)". The skill `kimeria-room-design` (`.agents/skills/`) walks through it.

**Played by a person (2026-12-22).** On 2026-12-19 the author played the Forest from start to victory by touch
([PLAYTEST_10.md](PLAYTEST_10.md)). So "not played" on the card of a room on the required route says how it stood when the
card was written. No time or death was recorded by room, so the card's figures remain scripted, and which ordinary caves
were entered is not recorded.
**Update (2026-12-28):** the author has played `main` at 04b1b3e6 and seen it all; device and rooms not named, so the cards' figures stay scripted.

`RoomCardsTest` (`:core:test`) reads this file, every card in `docs/rooms/` and the maps. It fails when a shipped room has no
card, a card names no room, a card stands in two places or outside `docs/rooms/` (a file that is not `<room>.md` with `# <room>` as its first line, a card heading in this file, a second card in a file), a room is missing from the index below, a required field is empty, an element id is unknown, a Tiled type in a map is missing from the registry, the
room where an element is first met does not list it under **Introduces**, a card introduces something already met,
or develops or combines something not met yet, or a non-lesson room introduces more than two elements without an
**Overload reason** that cites an issue. For D105 it also fails when an element has no **Beat kind**, a room outside the
exempt roles has fewer than 3 beats, fewer than 2 distinct elements or more than 4.0 s per beat (no shipped room is
exempt: #500 reworked the rooms that were below D105), has
fewer than 1.5 s per beat without an **Overload reason** that cites an issue (`#` and digits; not in a `swamp-` level, D347), lists a beat that is a
pickup, has no map object (or, for a skill, geometry) of its own at that x, is out of rising-x order, or lies within
96 px of a listed beat of the same element; gives a **Beat time** that is not the first time of **Mastered route** or
that the named route test does not pin as a float literal; or introduces an element without a **First meeting** entry
that is among the first two beats or cheap to retry (at most 6 s), clear of other lethal objects by 96 px, with its
`pocket at x N`, and naming a test method that names the room, the element and N (`FirstMeetingPocketTest`, which
stands the hero there in the real camera view and asserts he is never hit while the element is seen acting). A beat
time must be asserted (`assertEquals`) as a float literal in the route test the card names. An exempt role is checked against the room: a `lesson`
in `forest-0` or the test's fixed list, a `boss` with the boss, a `rest` or `reward` with nothing lethal. What the test
cannot judge (whether a develop really changes the answer) is the reviewer's and the author's job.

**Halved warnings ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)).**
The author accepted the changed answers on 2026-11-30; rows marked "Since D172" state them. `forest-entry` fell to 1.49 s per
beat, under D105's 1.5 s; the author chose to fix the room and keep the rule, so its entrance moved 6 px left (6.02 s, 1.505 s
per beat). The author confirmed the moved room on the desktop build on 2026-11-30. Since D180 it holds 5.45 s over three beats,
1.82 s per beat.

## Card format

A card is the file `docs/rooms/<room>.md` whose first line is `# <room>` (the room's `Room` name; a map without a `Rooms` layer uses the map name), followed
by a two-column table. Keys, in this order:

| Key | Required | Value |
| --- | --- | --- |
| Level | yes | level name, play order, room index |
| Role | yes | one of `lesson`, `variation`, `combination`, `challenge`, `approach`, `reward`, `rest`, `boss` |
| Purpose | yes | one sentence: what the player learns or proves here |
| Introduces | one of these three | element ids met here for the first time, comma-separated, or `-` |
| Develops | one of these three | `id: what changes the answer`, entries separated by `;`, or `-` |
| Combines | one of these three | `id + id: why both are needed`, entries separated by `;`, or `-` |
| Repeats | no | known element ids repeated for mastery |
| Mastered route | yes | measured time and the test that measures it, against 5 to 10 s, at most 20 (D218) |
| First learning | yes | measured value and source, or "not measured" with the issue that will measure it (D19: about 60 s) |
| Retry cost | yes | what the most expensive death replays |
| Beats | yes, outside `lesson`, `boss`, `rest`, `reward` | the required route's beats in rising room x, `id@x`, comma-separated: one placed instance of an element whose Beat kind counts, `x` inside that object's span (its box, a polyline's points, a horizontal patrol), each object backing one beat; a `skill` beat names its geometry's x; two instances of one element within 96 px are one beat, listed once (D105) |
| Beat time | with Beats | `seconds (`TestClass`)`: the zero-charge mastered required time, the first time `Mastered route` states, pinned within 0.1 s in that test as a float literal (D105); `TestClass` here and in the two rows below is the room's own class, named after it (`ForestHushTest`, [DEVELOPMENT.md](DEVELOPMENT.md)) |
| First meeting | when a room outside `lesson` and `boss` introduces an element that counts as a beat | one entry per such element, separated by `;`: `id: beat k`, then `, retry R s` when it is not among the first two beats, then `pocket at x N` (room x: the hero's centre at the safe spot just before that beat) and the test method that pins it in backticks (`FirstMeetingPocketTest.method`, whose body names the room, the element id and N); no `;` inside an entry (D105) |
| Shape | yes, every card | one of `flat`, `ledges`, `rise`, `descent`, `pits`, `bumps`, `shelves`, `climb`, `shaft`, `tunnel`, then a few words; `arena` for the boss's room, `cave` for a side room (it may be taller than one screen, [D309](DECISIONS.md#d309-tall-caves-a-caves-height-goes-by-its-level-entered-at-the-top-981-2026-12-18-amends-d154-d209-d261-details-d205) and the card says its height and where the hero enters); no two rooms in a row of one shape and none more than twice in a level (D272, [ROOMS.md](ROOMS.md#a-rooms-shape-d272)) |
| Jumps | outside `lesson`, `boss`, `rest`, `reward`, side rooms and `forest-0`, unless the room stands in `JUMP_RATCHET` | ``N (`TestClass`)``: the required jumps of the mastered route, counted by the route test with `RouteJumps` and asserted there as `assertEquals(N, ..., "jumps")`; at least 3, 4, 5 and 6 in `forest-1` to `forest-4` (D271, [ROOMS.md](ROOMS.md#a-room-asks-for-jumps-d271)) |
| Jump chain | from `forest-2`, same exemptions | ``N beside <element id> (`TestClass`)``: required jumps in a row with no flat floor between, the threat one of the card's Beats, asserted as `assertEquals(N, ..., "chain")`; at least 2 in `forest-2`, 3 in `forest-3` and `forest-4` (D271); a `proximity-thorn` is a threat of a chain in `forest-2` (D310, `JumpRules.FOREST_2`) |
| Below density | none: no shipped room is exempt since #500 (the gate rejects the field) | the measured beats, time and pace, and the issue that reworks the room (D105) |
| Optional | no | optional routes and rewards |
| D26 | no | how every mandatory exit stays reachable |
| Hints | no | hint zones, if any |
| Landmark | no | the one thing the player will remember the room by (a suggestion from the Primal Planet study, #352) |
| Background | every side room that is a cave or a burrow | how this cave's wall differs from every other cave's: its tint and its motif, inside the contrast limits (D312); no two caves share one wall |
| Overload reason | when over a cap | why more than two introductions, or fewer than 1.5 s per beat in the Forest (D105, D347), and the issue that resolves it |
| Status | no | the D72 audit verdict and follow-up |
| Decisions | no | the D-numbers the room implements |
| Side of | no | **Approved in outline by the author, 2026-12-05 ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [#854](https://github.com/jlogicgames/edgard_in_kimeria/issues/854)).** `<long room id>`: this room is the one-screen side room that the `DecoyPortal` of that long room leads to; it is not in the linear room list. It exempts this card, and only this card, from D72 and D105 (below). The long room keeps both |

**What a card does not repeat.** The `leaves` property of the `Room` marker (how many leaves fall in the room, 100 where a map sets it) is read off the map,
never written on a card. The `Level` row counts "room N of M" over the rooms of the level's `.level` list: a cave is a side room and is not counted, the
boss's room is a line of that list and is counted.

**Room x.** Every x on a card is room x: counted from the room's left edge (the x of its `Room` marker, which `RoomEdge.x(map, room)` reports in tests), so a card does not change when the room moves on the map or its level is converted to one map per room (#977). `Beats`, `pocket at x N` and the x values in the notes are all room x; a first-meeting test method adds the edge itself and takes N as a literal. A note that names a room's old place on the map as history ("it lay at x 3520-4320", "moved from x 6880") keeps the map x of that time.

Lesson rooms (`Role` = `lesson`) follow D33-D40 and D48 (one lesson element, plus at most one trap) instead of the
two-introduction cap and the density of D105. Outside `forest-0` a lesson room holds no lethal element (a `hazard` or
`monster`) and must be on the test's fixed list (`LESSON_ROOMS`, today only `forest-1-lever`, D86): it teaches a
combination with nothing at stake (D84). `boss` rooms are outside the density too (D19 measures them apart), only when
they hold the boss; `rest` and `reward` rooms, the calm beat after danger (#352), are exempt from its minimum only
with nothing lethal in them, at most one per level.

**Side rooms ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)).**
A card with `Side of` is the side room of a decoy portal ([TRAPS.md](TRAPS.md#decoy-portal-decoyportal)), kept out of the linear list. The key is a
per-room property that `RoomCardsTest` honours, never a loosened threshold. For such a card `RoomCardsTest` stops asking for `Introduces`, `Develops` or
`Combines` (D72: they may be `-`, and the two-introduction cap does not apply) and for `Beats`, `Beat time`, `First meeting` and the pace bounds (D105: no minimum of
beats or distinct elements, no 1.5 s or 4.0 s per beat, no first-meeting pocket). What the exemption carries: D72 and D105 keep an early room new and busy and
pace a learner; a late gauntlet of known monsters carries neither (the author, 2026-12-05). What stays checked: the room has a card, every required field
(`Level`, `Role`, `Purpose`, `Retry cost` and `Mastered route`, the measured escape, not a time budget: D173), every element id known, every Tiled type in the registry, and an
element met here for the first time is still announced by the card (under `Introduces`). Many players leave a side room out, so such an element counts as met in the side rooms after it
only: the linear room that shows it next still introduces it, with its pocket ([D300](DECISIONS.md#d300-the-caves-of-the-forest-hold-more-bats-swarms-and-stones-1103-1104-2026-12-17-amends-d72-d205-d260-d277)); the card and the map agree on which rooms are side rooms (a card with `Side of` is the room a
`DecoyPortal` leads to, `Side of` names the long room that holds it, and that room has a card); a side room never carries `Role` `lesson` or `boss`; the check is
`RoomCardsTest.aSideRoomCardIsExemptFromNoveltyAndDensityAndNothingElse` and its two siblings, on synthetic cards. D105 keeps binding the long rooms (the decoy is a `Rooms`-layer marker, so it is no
element of the long room and adds no beat).

## Element registry

What counts as an element is what changes what the player does. A Tiled type maps to one element; several types may
map to the same element when only the look differs (a **reskin**, not novelty under D72). Keys are the object's
`type`, then `:` and the `Actionable` `type`, the `Decor` `kind`, a non-default `skin`, `lever`/`running` for an
`Escalator` without a `skin` (`running` = false or not), or the `Collectable` name; `Collisions:` prefixes a collision type.
Skills are what the geometry asks for; their first sighting is declared on the cards only. Their `Geometry:` keys are not Tiled types: `RoomCardsTest` derives them for D105 beats only, `Geometry:branch` from any object with `skin=branch` (the `Geometry:wall` key went with the wall jump, D121).
How each trap looks and warns is its own card in [TRAPS.md](TRAPS.md) (D71); this registry only groups traps by
what the player does about them.

**Beat kind** (D105) says whether a placed instance counts as a beat on the required route: a `hazard` (a trap) and a
`monster` once per instance; a `mechanism` once per lever the route pulls or hits, with everything it drives (pull,
ladder and climb are one beat; a ladder with no lever is not a beat of its own); a `platform` once per running
platform the route boards or must pass while it moves; a `skill` once per obstacle that needs it (one wall, one tree),
posed by its geometry. A `pickup` and a `harmless` element never count. Two instances of one element whose spans lie
within 96 px of each other are one beat (a row of falling platforms, the two walls of `forest-walls`); plain geometry
(a pit, a step) is not a beat.

| Element id | Tiled keys | What the player does | Beat kind |
| --- | --- | --- | --- |
| lever | `Trigger` | operates a lever and reads its linked effect (a lift in `forest-0-lever`, D127) | mechanism |
| ladder | `Ladder` | lowers a ladder by lever and climbs it | mechanism |
| lever-wall | `Actionable:Wall` | raises and lowers a wall that blocks the way | mechanism |
| fern-flower | `Trigger:flower`, `Escalator:sunken` | sends the fairy's light from a bud to a log asleep under the water and rides the log; what is lit stays lit ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267), D350) | mechanism |
| lever-platform | `Escalator:lever` | starts and stops a platform and rides it | mechanism |
| running-platform | `Escalator:running` | times a jump onto a platform that never stops | platform |
| carry-throw | `Stone` | picks up a stone and throws it (at a lever, at a trap) | mechanism |
| carry-torch | `CarryableTorch` | carries a torch and lights things with it | mechanism |
| crumble-support | `FallingPlatform`, `FallingPlatform:log`, `FallingPlatform:branch`, `FallingPlatform:plank` | crosses before the support gives way | hazard |
| proximity-thorn | `ThornRoot`, `ThornTuft` | jumps thorns that rise when the hero comes near | hazard |
| falling-branch | `FallingBranch` | keeps walking under a branch that falls behind him | hazard |
| falling-stone | `FallingStone`, `FallingStone:bough`, `FallingStone:roof-bough` | reads the shadow and does not stand under it | hazard |
| touch-explosive | `ExplosiveStump`, `ExplosiveRoot`, `Bomb` | jumps it, walks clear of the wind-up, or sets it off from afar; no Forest room places the `Bomb` since D128 (it is kept for the Fortress, [#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)) | hazard |
| leg-hold | `LegHold` | stands short of open jaws, lets them snap empty and walks over them shut within their window, or jumps them (D128) | hazard |
| puffball | `Puffball` | crosses a rhythmic spore cloud in its calm | hazard |
| thorn-vine | `ThornVine` | passes a swinging vine by watching its rhythm | hazard |
| bramble | `Bramble` | waits out a thorn arm that grows across a lane on a clock and passes in its open window (D89) | hazard |
| hanging-hive | `HangingHive` | passes under, or climbs through, a falling curtain of stingers in its calm; may knock the hive down | hazard |
| clocked-column | `LanceRoot`, `EmberFissure` | waits beside a burl on the floor for its lance of root to sink and passes in the calm (D91, D129); the `EmberFissure` (a fire jet) is a reskin, chosen as the fire geyser of `swamp-1` ([#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105), [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399)) | hazard |
| honey-fungus | `HoneyFungus` | sees a harmless mushroom swell and burst | harmless |
| rising-water | `RisingWater` | goes up before the ground he stands on is under: the water waits while he looks, then climbs in steps (D355) | hazard |
| black-water | `BlackWater` | jumps it: a pit that drowns him at its surface (D359), plain geometry and no beat ([SWAMP_1.md](SWAMP_1.md)) | harmless |
| false-honey-fungus | `FalseHoneyFungus` | tells the lethal twin apart and jumps or waits out its cloud | hazard |
| deadfall | `Deadfall` | jumps a trip vine, or trips it, stops and lets the log swing past | hazard |
| rolling-trunk | `RollingTrunk` | hides in the hollow the trunk rolls over, or jumps it late and exactly; waiting on the floor or running on is hit (D221) | hazard |
| quicksand | `Collisions:QuickSand` | jumps out of a mire that pulls him down all the time, and starts again at its surface; under for 28 px he drowns. No Forest room uses it; it is the Swamp's ([SWAMP_1.md](SWAMP_1.md), [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782)) | hazard |
| hummock | `Hummock` | crosses by a post that sinks under him and comes up when he has left ([#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646)) | hazard |
| redmob | `RedMob` | beats a walking enemy with a visible whip wind-up (sword or stomp) | monster |
| yellowmob | `YellowMob` | stomps a walking enemy | monster |
| bat-enemy | `Bat` | passes or beats a flying enemy | monster |
| beetle | `Beetle` | gets clear of a beetle that commits and bursts (a step back, a jump; running on only with the assist, D172), or kills it from afar with a fireball or a stone (D100) | monster |
| flying-beetle | `FlyingBeetle` | gets away from where a flying beetle's dive points, puts a platform between them, or jumps to shoot it (D145) | monster |
| mosquito-swarm | `MosquitoSwarm` | passes over or under a swarm the sword cannot kill and a stomp makes deadly, or kills it with a stone, a fireball or a torch (D151) | monster |
| snail | `Snail` | crosses a snail's line during its reload, jumps or cuts its gob, comes up behind it or hides behind cover, or shoots it (D106) | monster |
| frog | `Frog` | crosses before its tongue, jumps or cuts it, or stomps it; its hops sink the hummocks ([SWAMP_1.md](SWAMP_1.md)) | monster |
| leech | `Leech` | lands on a hummock while the leech is under the water, or strikes it on the top ([SWAMP_1.md](SWAMP_1.md)) | monster |
| dripstone | `DripStalactite` | stops or turns back once the shadow shows where the drop will fall (the spot is fixed, D313), walks on under it in the 2.0 s reload, or cuts or burns the falling drop; the growth cannot be broken | hazard |
| magpie | `Magpie` | stops or turns back once the shadow shows where its cone will fall (the spot is fixed, D221), walks on under it in the 2.0 s reload, cuts the cone in the air, or kills the bird with a fireball, a stone, a torch or a stomp from a ledge above its bough | monster |
| hedgehog | `Hedgehog` | waits until a hedgehog that heard him has unrolled and strikes or stomps it soft; rolled up it is struck and stomped in vain and kills who touches it, unless jumped over (D221) | monster |
| owl | `Owl`, `Crystal` (the caves' own look of it, D311) | freezes, feet on the floor, before the owl's eyes are open (movement of his own within 256 px kills; a lift carries him safely), crosses while they are shut, hides behind a solid, or kills it with a fireball, a stone, a torch or a blade already out (a `Crystal` breaks only to a fireball; the other weapons break its splinter) (D221, D250) | monster |
| snare | `Snare` | jumps the loop, springs it with a stone from afar, or is caught and cuts the cord (a swing) or hangs still until the cord frays at 3 s, whichever the room's other threat allows (D221, D251) | hazard |
| bramble-chase | `BrambleChase` | keeps ahead of a wall of thorns that comes at 104 px/s once he crosses its line, and may not stop long at anything on the way (D221, D252) | hazard |
| spider | `Spider` | steps out of a spider's locked pounce and strikes it while it recovers, meets its leap with the sword, or shoots it (D102); a spider on a route (a polyline) also climbs walls and drops on its thread (D103): each of those is a **develop** of `spider`, one per room, listed under Develops by the room that first shows it: the climb in `forest-1-climb`, the drop in `forest-1-route` (#484) | monster |
| wolf | `Wolf` | jumps a wolf's low lunge, timed on its drawn line; strikes it in its recovery (as it comes only with the longer-warnings assist, where its jump back is blocked, or when it committed within 14 px, D169); goes up out of its reach and watches it bay; or shoots it (D115); it cannot be outrun without the longer-warnings assist. Every wolf also reads a jump, bites in the air and hops back from a swing at its wind-up, and a stomp kills it only while it recovers; bayed, it stands back from a perch and bites a hero coming down off it (D158, D165). A wolf on a route (a polyline) leaps steps and trenches: a **develop** of `wolf`, listed under Develops by `forest-ridge` (#525) | monster |
| boss | `Boss`, `BossLift` | fights the stage boss; its platforms (`BossLift`, D174) are the boss's own, lifted out of reach and let down by its lift attack | monster |
| fireball-refill | `FireballRefill` | picks up a ranged-attack charge | pickup |
| coin | `Collectable:Coin` | collects coins, often off the required route; a cave holds one (D305) | pickup |
| ingredient | `Collectable:Bat`, `Collectable:Mushroom` | collects a healer ingredient | pickup |
| lore-page | `Collectable:Page` | takes a page (up a short ledge chain on the way, or inside a cave or den) that opens a spread of The tale so far | pickup |
| branch-climb | `Geometry:branch` (skill) | climbs a tree by jumping up through one-way branches (`Collisions:Platform` with `skin=branch`, D80) | skill |
| decoy-portal | `DecoyPortal` | sees a red portal with a red halo beside the room's way on (the room's own exits are violet), and leaves it, or takes it to a side room, not knowing how hard that room is or whether it holds anything (D260); it is a choice, never on the required route, so it adds no beat. Added with [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123); first met in `forest-1-guard` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | harmless |
| den-pit | `DenPit` | sees a pit with roots out of its walls and bones on its floor among the room's bare pits, and either jumps it or falls into it: down into a hell den of wolves, bats, swarms and falling stones, which he leaves by a far portal he must reach, or by a return portal after 10 deaths (D306, [#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995)). It is a choice, the pit is the room's own pit of the route and the jump over it a plain pit's jump, so it adds no beat; first met in `forest-teeth` | harmless |
| lever-portal | `RoomExit:dormant` | finds a room whose way out is not there, sees the lever, pulls it and watches the portal grow from the middle of its oval, then walks into it; a death or a restart closes it again. It is a **gate on the lever**, not a danger and not a beat of its own: the pull is the beat of the known `lever`, "with what it drives" (D105). Added with [#852](https://github.com/jlogicgames/edgard_in_kimeria/issues/852) | harmless |

Not elements (scenery, markers, plain geometry): `Decor:bush`, `Decor:bog-snag` (D348), `Decor:bridge-post` (D350), `Decor:ledum`, `Decor:cattail`, `Decor:cotton-grass`, `Decor:lily-pad`, `Decor:lily-pad-small`, `Decor:duckweed` (D344), `Decor:flowers` (D202), `Decor:flower-one`, `Decor:flower-tall`, `Decor:flower-two` (D202), `Decor:lookalike`, `Decor:trunk`, `Decor:trunk-knot`, `Decor:snag` (D122), `Decor:crown-droop`, `Decor:crown-broad`, `Decor:crown-round`, `Decor:crown-droop-fine`, `Decor:crown-broad-fine`, `Decor:crown-round-fine` (D162), `HangingVine`, `Torch`
(decorative), `Checkpoint` (the loader makes it of the last room's `RoomExit`), `Player`, `Collisions:Wall` (solid room walls, never grabbed since D121), `Collisions:Platform`
(one-way platforms), plain `Collisions`, the `Rooms` markers (`Room`, `RoomStart`, `RoomExit` and, with D205, `SideRoom`, `DecoyStart` and, with #872, `ReturnPortal`; with #995 `DenReturn`, the point beyond a den's pit) and `Hints` (a `Hint`'s `coach` property, D139, arms a step of the touch tutorial; it is not an element and needs no registry row).
The Tiled property `tale` on a `Room` object (`witch` on `forest-1-traps`, `fire` on `forest-1-route`, `den` on `forest-teeth` (D306, #995), [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)) names a healer piece that opens on entering the room (one line, paused, once per New Game; [HEALER.md](HEALER.md#short-tales-the-card-773-approved-by-the-author-2026-12-04-built)); it is not an element, adds no beat and needs no registry row. The cards keep it out of Beats and Beat time: the piece is paused time, not play time. A fourth value, `chapter` (on `forest-1-tree`, `forest-swing` and `forest-wolfrun`), opens the book's chapter of the level in play, once per New Game ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)); a level without a chapter refuses it at load.

## Rooms in play order

The room list of each level, in the order of its `assets/tiles/<level>.level` (the rooms in play order, then the caves in the order of the rooms that lead to them). Each card is the file linked here; a new room's card is added here and in `docs/rooms/`, and `RoomCardsTest` fails a room or a card the index leaves out, repeats or invents, and an order that is not the level list's (so two people meet in this list only when the order of rooms changes).

**forest-0**

- [forest-0-lever](rooms/forest-0-lever.md)
- [forest-0-ladder](rooms/forest-0-ladder.md)
- [forest-0-wall](rooms/forest-0-wall.md)
- [forest-0-platform](rooms/forest-0-platform.md)
- [forest-0-stone](rooms/forest-0-stone.md)
- [forest-0-traps](rooms/forest-0-traps.md)

**forest-1**

- [forest-1-mob](rooms/forest-1-mob.md)
- [forest-1-deadfall](rooms/forest-1-deadfall.md)
- [forest-1-escalators](rooms/forest-1-escalators.md)
- [forest-1-traps](rooms/forest-1-traps.md)
- [forest-1-lever](rooms/forest-1-lever.md)
- [forest-1-spider](rooms/forest-1-spider.md)
- [forest-1-bramble](rooms/forest-1-bramble.md)
- [forest-1-climb](rooms/forest-1-climb.md)
- [forest-1-route](rooms/forest-1-route.md)
- [forest-1-guard](rooms/forest-1-guard.md)
- [forest-1-hive](rooms/forest-1-hive.md)
- [forest-1-tree](rooms/forest-1-tree.md)
- [forest-1-guard-cave](rooms/forest-1-guard-cave.md)
- [forest-1-hive-cave](rooms/forest-1-hive-cave.md)
- [forest-1-tree-cave](rooms/forest-1-tree-cave.md)

**forest-2**

- [forest-entry](rooms/forest-entry.md)
- [forest-walls](rooms/forest-walls.md)
- [forest-fissure](rooms/forest-fissure.md)
- [forest-scree](rooms/forest-scree.md)
- [forest-roost](rooms/forest-roost.md)
- [forest-ditch](rooms/forest-ditch.md)
- [forest-hollow](rooms/forest-hollow.md)
- [forest-weir](rooms/forest-weir.md)
- [forest-canopy](rooms/forest-canopy.md)
- [forest-sieve](rooms/forest-sieve.md)
- [forest-burrow](rooms/forest-burrow.md)
- [forest-gate](rooms/forest-gate.md)
- [forest-swing](rooms/forest-swing.md)
- [forest-verge](rooms/forest-verge.md)
- [forest-weir-den](rooms/forest-weir-den.md)
- [forest-burrow-cave](rooms/forest-burrow-cave.md)
- [forest-verge-den](rooms/forest-verge-den.md)

**forest-3**

- [forest-nest](rooms/forest-nest.md)
- [forest-glade](rooms/forest-glade.md)
- [forest-perch](rooms/forest-perch.md)
- [forest-burr](rooms/forest-burr.md)
- [forest-ridge](rooms/forest-ridge.md)
- [forest-quill](rooms/forest-quill.md)
- [forest-tumble](rooms/forest-tumble.md)
- [forest-copse](rooms/forest-copse.md)
- [forest-ruts](rooms/forest-ruts.md)
- [forest-cones](rooms/forest-cones.md)
- [forest-teeth](rooms/forest-teeth.md)
- [forest-fork](rooms/forest-fork.md)
- [forest-chimes](rooms/forest-chimes.md)
- [forest-wolfrun](rooms/forest-wolfrun.md)
- [forest-thicket](rooms/forest-thicket.md)
- [forest-brow](rooms/forest-brow.md)
- [forest-tumble-cave](rooms/forest-tumble-cave.md)
- [forest-copse-den](rooms/forest-copse-den.md)
- [forest-ruts-cave](rooms/forest-ruts-cave.md)
- [forest-teeth-den](rooms/forest-teeth-den.md)
- [forest-fork-den](rooms/forest-fork-den.md)
- [forest-thicket-cave](rooms/forest-thicket-cave.md)

**forest-4**

- [forest-hush](rooms/forest-hush.md)
- [forest-eaves](rooms/forest-eaves.md)
- [forest-noose](rooms/forest-noose.md)
- [forest-pebble](rooms/forest-pebble.md)
- [forest-roots](rooms/forest-roots.md)
- [forest-gorge](rooms/forest-gorge.md)
- [forest-midges](rooms/forest-midges.md)
- [forest-warren](rooms/forest-warren.md)
- [forest-pack](rooms/forest-pack.md)
- [forest-logs](rooms/forest-logs.md)
- [forest-hook](rooms/forest-hook.md)
- [forest-combs](rooms/forest-combs.md)
- [forest-scar](rooms/forest-scar.md)
- [forest-spines](rooms/forest-spines.md)
- [forest-wake](rooms/forest-wake.md)
- [forest-pale](rooms/forest-pale.md)
- [forest-watch](rooms/forest-watch.md)
- [forest-flight](rooms/forest-flight.md)
- [forest-boss](rooms/forest-boss.md)
- [forest-noose-den](rooms/forest-noose-den.md)
- [forest-roots-cave](rooms/forest-roots-cave.md)
- [forest-midges-den](rooms/forest-midges-den.md)
- [forest-logs-den](rooms/forest-logs-den.md)
- [forest-combs-cave](rooms/forest-combs-cave.md)
- [forest-scar-den](rooms/forest-scar-den.md)
- [forest-pale-cave](rooms/forest-pale-cave.md)

**swamp-1** (under construction, in no campaign yet: [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267))

- [swamp-shore](rooms/swamp-shore.md)
- [swamp-mire](rooms/swamp-mire.md)
- [swamp-posts](rooms/swamp-posts.md)
- [swamp-fern](rooms/swamp-fern.md)
- [swamp-fern-lodge](rooms/swamp-fern-lodge.md)
