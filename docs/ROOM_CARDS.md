# Room cards

One card per shipped room, in play order (`KimeriaGame.LEVEL_NAMES`, then each map's room order). The rules the
cards serve are [D72](DECISIONS.md#d72-every-room-gives-the-player-something-new): every room introduces, develops or
combines at least one element the player has not met in that form; and
[D105](DECISIONS.md#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499):
every room keeps the player busy, about one beat every 3 s of the mastered route, and a new element is met in a safe
pocket, not in a room of its own. How to write a card and when:
[ROOMS.md, "Every room gives something new (D72)"](ROOMS.md#every-room-gives-something-new-d72) and its section
"Density and first meetings (D105)". The skill `kimeria-room-design` (`.agents/skills/`) walks through it.

`RoomCardsTest` (`:core:test`) reads this file and the maps. It fails when a shipped room has no card, a card names
no room, a required field is empty, an element id is unknown, a Tiled type in a map is missing from the registry, the
room where an element is first met does not list it under **Introduces**, a card introduces something already met,
or develops or combines something not met yet, or a non-lesson room introduces more than two elements without an
**Overload reason** that cites an issue. For D105 it also fails when an element has no **Beat kind**, a room outside the
exempt roles has fewer than 3 beats, fewer than 2 distinct elements or more than 4.0 s per beat (no shipped room is
exempt: #500 reworked the rooms that were below D105), has
fewer than 1.5 s per beat without an **Overload reason** that cites an issue (`#` and digits), lists a beat that is a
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

A card is a `### <room>` heading (the room's `Room` name; a map without a `Rooms` layer uses the map name) followed
by a two-column table. Keys, in this order:

| Key | Required | Value |
| --- | --- | --- |
| Level | yes | map name, play order, room index |
| Role | yes | one of `lesson`, `variation`, `combination`, `challenge`, `approach`, `reward`, `rest`, `boss` |
| Purpose | yes | one sentence: what the player learns or proves here |
| Introduces | one of these three | element ids met here for the first time, comma-separated, or `-` |
| Develops | one of these three | `id: what changes the answer`, entries separated by `;`, or `-` |
| Combines | one of these three | `id + id: why both are needed`, entries separated by `;`, or `-` |
| Repeats | no | known element ids repeated for mastery |
| Mastered route | yes | measured time and the test that measures it, against 5 to 10 s, at most 20 (D218) |
| First learning | yes | measured value and source, or "not measured" with the issue that will measure it (D19: about 60 s) |
| Retry cost | yes | what the most expensive death replays |
| Beats | yes, outside `lesson`, `boss`, `rest`, `reward` | the required route's beats in rising map x, `id@x`, comma-separated: one placed instance of an element whose Beat kind counts, `x` inside that object's span (its box, a polyline's points, a horizontal patrol), each object backing one beat; a `skill` beat names its geometry's x; two instances of one element within 96 px are one beat, listed once (D105) |
| Beat time | with Beats | `seconds (`TestClass`)`: the zero-charge mastered required time, the first time `Mastered route` states, pinned within 0.1 s in that test as a float literal (D105) |
| First meeting | when a room outside `lesson` and `boss` introduces an element that counts as a beat | one entry per such element, separated by `;`: `id: beat k`, then `, retry R s` when it is not among the first two beats, then `pocket at x N` (the hero's centre at the safe spot just before that beat) and the test method that pins it in backticks (`FirstMeetingPocketTest.method`, whose body names the room, the element id and N); no `;` inside an entry (D105) |
| Shape | yes, every card | one of `flat`, `ledges`, `rise`, `descent`, `pits`, `bumps`, `shelves`, `climb`, `shaft`, `tunnel`, then a few words; `arena` for the boss's room, `cave` for a side room; no two rooms in a row of one shape and none more than twice in a level (D272, [ROOMS.md](ROOMS.md#a-rooms-shape-d272)) |
| Jumps | outside `lesson`, `boss`, `rest`, `reward`, side rooms and `forest-0`, unless the room stands in `JUMP_RATCHET` | ``N (`TestClass`)``: the required jumps of the mastered route, counted by the route test with `RouteJumps` and asserted there as `assertEquals(N, ..., "jumps")`; at least 3, 4, 5 and 6 in `forest-1` to `forest-4` (D271, [ROOMS.md](ROOMS.md#a-room-asks-for-jumps-d271)) |
| Jump chain | from `forest-2`, same exemptions | ``N beside <element id> (`TestClass`)``: required jumps in a row with no flat floor between, the threat one of the card's Beats, asserted as `assertEquals(N, ..., "chain")`; at least 2 in `forest-2`, 3 in `forest-3` and `forest-4` (D271) |
| Below density | none: no shipped room is exempt since #500 (the gate rejects the field) | the measured beats, time and pace, and the issue that reworks the room (D105) |
| Optional | no | optional routes and rewards |
| D26 | no | how every mandatory exit stays reachable |
| Hints | no | hint zones, if any |
| Landmark | no | the one thing the player will remember the room by (a suggestion from the Primal Planet study, #352) |
| Overload reason | when over a cap | why more than two introductions, or fewer than 1.5 s per beat (D105), and the issue that resolves it |
| Status | no | the D72 audit verdict and follow-up |
| Decisions | no | the D-numbers the room implements |
| Side of | no | **Approved in outline by the author, 2026-12-05 ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [#854](https://github.com/jlogicgames/edgard_in_kimeria/issues/854)).** `<long room id>`: this room is the one-screen side room that the `DecoyPortal` of that long room leads to; it is not in the linear room list. It exempts this card, and only this card, from D72 and D105 (below). The long room keeps both |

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
element met here for the first time is still announced by the card; the card and the map agree on which rooms are side rooms (a card with `Side of` is the room a
`DecoyPortal` leads to, `Side of` names the long room that holds it, and that room has a card); a side room never carries `Role` `lesson` or `boss`; the check is
`RoomCardsTest.aSideRoomCardIsExemptFromNoveltyAndDensityAndNothingElse` and its two siblings, on synthetic cards, since no shipped room is a side room yet. D105 keeps binding the long rooms (the decoy is a `Rooms`-layer marker, so it is no
element of the long room and adds no beat).

## Element registry

What counts as an element is what changes what the player does. A Tiled type maps to one element; several types may
map to the same element when only the look differs (a **reskin**, not novelty under D72). Keys are the object's
`type`, then `:` and the `Actionable` `type`, the `Decor` `kind`, a non-default `skin`, `lever`/`running` for an
`Escalator` (`running` = false or not), or the `Collectable` name; `Collisions:` prefixes a collision type.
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
| lever-platform | `Escalator:lever` | starts and stops a platform and rides it | mechanism |
| running-platform | `Escalator:running` | times a jump onto a platform that never stops | platform |
| carry-throw | `Stone` | picks up a stone and throws it (at a lever, at a trap) | mechanism |
| carry-torch | `CarryableTorch` | carries a torch and lights things with it | mechanism |
| crumble-support | `FallingPlatform`, `FallingPlatform:log`, `FallingPlatform:branch` | crosses before the support gives way | hazard |
| proximity-thorn | `ThornRoot`, `ThornTuft` | jumps thorns that rise when the hero comes near | hazard |
| falling-branch | `FallingBranch` | keeps walking under a branch that falls behind him | hazard |
| falling-stone | `FallingStone` | reads the shadow and does not stand under it | hazard |
| touch-explosive | `ExplosiveStump`, `ExplosiveRoot`, `Bomb` | jumps it, walks clear of the wind-up, or sets it off from afar; no Forest room places the `Bomb` since D128 (it is kept for the Fortress, [#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)) | hazard |
| leg-hold | `LegHold` | stands short of open jaws, lets them snap empty and walks over them shut within their window, or jumps them (D128) | hazard |
| puffball | `Puffball` | crosses a rhythmic spore cloud in its calm | hazard |
| thorn-vine | `ThornVine` | passes a swinging vine by watching its rhythm | hazard |
| bramble | `Bramble` | waits out a thorn arm that grows across a lane on a clock and passes in its open window (D89) | hazard |
| hanging-hive | `HangingHive` | passes under, or climbs through, a falling curtain of stingers in its calm; may knock the hive down | hazard |
| clocked-column | `LanceRoot`, `EmberFissure` | waits beside a burl on the floor for its lance of root to sink and passes in the calm (D91, D129); the `EmberFissure` (a fire jet) is a reskin kept for the Swamp ([#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105), [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399)) | hazard |
| honey-fungus | `HoneyFungus` | sees a harmless mushroom swell and burst | harmless |
| false-honey-fungus | `FalseHoneyFungus` | tells the lethal twin apart and jumps or waits out its cloud | hazard |
| deadfall | `Deadfall` | jumps a trip vine, or trips it, stops and lets the log swing past | hazard |
| rolling-trunk | `RollingTrunk` | hides in the hollow the trunk rolls over, or jumps it late and exactly; waiting on the floor or running on is hit (D221) | hazard |
| quicksand | `Collisions:QuickSand` | keeps moving across sinking ground; no Forest room uses it (moved to the Swamp, planned under [#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105), [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782)); the engine support stays | hazard |
| redmob | `RedMob` | beats a walking enemy with a visible whip wind-up (sword or stomp) | monster |
| yellowmob | `YellowMob` | stomps a walking enemy | monster |
| bat-enemy | `Bat` | passes or beats a flying enemy | monster |
| beetle | `Beetle` | gets clear of a beetle that commits and bursts (a step back, a jump; running on only with the assist, D172), or kills it from afar with a fireball or a stone (D100) | monster |
| flying-beetle | `FlyingBeetle` | gets away from where a flying beetle's dive points, puts a platform between them, or jumps to shoot it (D145) | monster |
| mosquito-swarm | `MosquitoSwarm` | passes over or under a swarm the sword cannot kill and a stomp makes deadly, or kills it with a stone, a fireball or a torch (D151) | monster |
| snail | `Snail` | crosses a snail's line during its reload, jumps or cuts its gob, comes up behind it or hides behind cover, or shoots it (D106) | monster |
| magpie | `Magpie` | stops or turns back once the shadow shows where its cone will fall (the spot is fixed, D221), walks on under it in the 2.0 s reload, cuts the cone in the air, or kills the bird with a fireball, a stone, a torch or a stomp from a ledge above its bough | monster |
| hedgehog | `Hedgehog` | waits until a hedgehog that heard him has unrolled and strikes or stomps it soft; rolled up it is struck and stomped in vain and kills who touches it, unless jumped over (D221) | monster |
| owl | `Owl` | freezes, feet on the floor, before the owl's eyes are open (movement of his own within 256 px kills; a lift carries him safely), crosses while they are shut, hides behind a solid, or kills it with a fireball, a stone, a torch or a blade already out (D221, D250) | monster |
| snare | `Snare` | jumps the loop, springs it with a stone from afar, or is caught and cuts the cord (a swing) or hangs still until the cord frays at 3 s, whichever the room's other threat allows (D221, D251) | hazard |
| bramble-chase | `BrambleChase` | keeps ahead of a wall of thorns that comes at 104 px/s once he crosses its line, and may not stop long at anything on the way (D221, D252) | hazard |
| spider | `Spider` | steps out of a spider's locked pounce and strikes it while it recovers, meets its leap with the sword, or shoots it (D102); a spider on a route (a polyline) also climbs walls and drops on its thread (D103): each of those is a **develop** of `spider`, one per room, listed under Develops by the room that first shows it: the climb in `forest-1-climb`, the drop in `forest-1-route` (#484) | monster |
| wolf | `Wolf` | jumps a wolf's low lunge, timed on its drawn line; strikes it in its recovery (as it comes only with the longer-warnings assist, where its jump back is blocked, or when it committed within 14 px, D169); goes up out of its reach and watches it bay; or shoots it (D115); it cannot be outrun without the longer-warnings assist. Every wolf also reads a jump, bites in the air and hops back from a swing at its wind-up, and a stomp kills it only while it recovers; bayed, it stands back from a perch and bites a hero coming down off it (D158, D165). A wolf on a route (a polyline) leaps steps and trenches: a **develop** of `wolf`, listed under Develops by `forest-ridge` (#525) | monster |
| boss | `Boss`, `BossLift` | fights the stage boss; its platforms (`BossLift`, D174) are the boss's own, lifted out of reach and let down by its lift attack | monster |
| fireball-refill | `FireballRefill` | picks up a ranged-attack charge | pickup |
| coin | `Collectable:Coin` | collects coins, often off the required route | pickup |
| ingredient | `Collectable:Bat`, `Collectable:Mushroom` | collects a healer ingredient | pickup |
| lore-page | `Collectable:Page` | walks a short ledge chain to a rolled page that opens a spread of The tale so far | pickup |
| branch-climb | `Geometry:branch` (skill) | climbs a tree by jumping up through one-way branches (`Collisions:Platform` with `skin=branch`, D80) | skill |
| decoy-portal | `DecoyPortal` | sees a red portal with a red halo beside the room's way on (the room's own exits are violet), and leaves it, or takes it to a side room, not knowing how hard that room is or whether it holds anything (D260); it is a choice, never on the required route, so it adds no beat. Added with [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123); first met in `forest-1-guard` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | harmless |
| lever-portal | `RoomExit:dormant` | finds a room whose way out is not there, sees the lever, pulls it and watches the portal grow from the middle of its oval, then walks into it; a death or a restart closes it again. It is a **gate on the lever**, not a danger and not a beat of its own: the pull is the beat of the known `lever`, "with what it drives" (D105). Added with [#852](https://github.com/jlogicgames/edgard_in_kimeria/issues/852) | harmless |

Not elements (scenery, markers, plain geometry): `Decor:bush`, `Decor:flowers` (D202), `Decor:flower-one`, `Decor:flower-tall`, `Decor:flower-two` (D202), `Decor:lookalike`, `Decor:trunk`, `Decor:trunk-knot`, `Decor:snag` (D122), `Decor:crown-droop`, `Decor:crown-broad`, `Decor:crown-round`, `Decor:crown-droop-fine`, `Decor:crown-broad-fine`, `Decor:crown-round-fine` (D162), `HangingVine`, `Torch`
(decorative), `Checkpoint`, `Player`, `Deadline`, `Collisions:Wall` (solid room walls, never grabbed since D121), `Collisions:Platform`
(one-way platforms), plain `Collisions`, the `Rooms` markers (`Room`, `RoomStart`, `RoomExit` and, with D205, `SideRoom`, `DecoyStart` and, with #872, `ReturnPortal`) and `Hints` (a `Hint`'s `coach` property, D139, arms a step of the touch tutorial; it is not an element and needs no registry row).
The Tiled property `tale` on a `Room` object (`witch` on `forest-1-traps`, `fire` on `forest-1-route`, [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)) names a healer piece that opens on entering the room (one line, paused, once per New Game; [HEALER.md](HEALER.md#short-tales-the-card-773-approved-by-the-author-2026-12-04-built)); it is not an element, adds no beat and needs no registry row. The cards keep it out of Beats and Beat time: the piece is paused time, not play time.

## forest-0 (tutorial, play order 1)

### forest-0-lever

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 1 of 6 |
| Role | lesson |
| Shape | shelves |
| Purpose | Cause and effect, safely: a lever starts and stops a lift beside it, which hangs above the walking line and never bars the exit (D127). |
| Introduces | lever, lever-platform, honey-fungus |
| Develops | - |
| Combines | - |
| Mastered route | about 3.9 s (`LeverLessonTest`) |
| First learning | not measured (#135) |
| Retry cost | none: the room has no hazard |
| D26 | the exit is reachable with the lift stopped, running or stopped mid-air, or the lever never touched (D34, D127). Since D166 a jump reaches the resting lift (64 px over the floor), which gates nothing; the ledge 160 px up still needs the running lift (`LeverLessonTest.theLedgeStillNeedsTheRunningLift`) |
| Hints | walk (`coach` stick-drag, touch text `HINT_TUTORIAL_WALK_TOUCH`, D139), key prompt "A / D: Move" (`coach` key-move, D282), lever, exit, live controls label (`coach` stick-up, D139) |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D33, D34, D63, D127 |

### forest-0-ladder

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 2 of 6 |
| Role | lesson |
| Shape | rise |
| Purpose | A lever changes the route: it lowers the ladder to the exit ledge. |
| Introduces | ladder, proximity-thorn |
| Develops | - |
| Combines | - |
| Repeats | lever |
| Mastered route | 8.43 s (`LadderLessonTest`; 8.20 s before the ledge rose 16 px after the D166 review) |
| First learning | not measured (#135) |
| Retry cost | the thorn root hit comes about 2.6 s in. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the root rises about 0.3 s before a straight walker reaches it (about 0.1 s after, before), so he walks into raised thorns; jumping it works (89 take-off pixels, 95 with the assist). With the assist, walking through an 80 px thorn zone is a hit too. |
| D26 | toggle ladder; the exit is reachable from every state (D35). The raised ladder hangs with its foot 176 px over the floor, out of the 77 px jump's reach (D166); the exit ledge is 128 px high (top y 176), so the floor jump stays 51 px under it (`LadderLessonTest` asks more than 40) |
| Hints | root, key prompt "J: Jump" over the root's span (`coach` key-jump, D282), lever, climb, exit |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D35, D48 |

### forest-0-wall

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 3 of 6 |
| Role | lesson |
| Shape | flat |
| Purpose | A lever moves an obstacle: the wall across the corridor. |
| Introduces | lever-wall, falling-branch |
| Develops | - |
| Combines | - |
| Repeats | lever, honey-fungus |
| Mastered route | 6.27 s (`WallLessonTest`) |
| First learning | not measured (#135) |
| Retry cost | the branch is met in the first few seconds; about 6.3 s at worst. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** a walker from the branch zone's edge is not hit, but clears the column 0.08 s after the branch starts to fall (0.32 s before it, formerly); the jump window is 5 to 46 frames before impact (5 to 49 with the assist). |
| D26 | the wall is a toggle; the exit is reachable from every state (D36) |
| Hints | branch, lever, pass |
| Status | D72 audit 2026-11-16: keep, watched. The branch carries the novelty; the wall repeats the ladder room's "press, the way opens" and is the fourth lever press in a row. A timing develop is an option if the author wants one. |
| Decisions | D36, D48 |

### forest-0-platform

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 4 of 6 |
| Role | lesson |
| Shape | rise |
| Purpose | Ride a platform the lever starts and stops, up to the exit ledge. |
| Introduces | falling-stone |
| Develops | lever-platform: met as the lift of `forest-0-lever` (D127), now the only way up to the exit ledge |
| Combines | - |
| Repeats | lever |
| Mastered route | 11.60 s (`PlatformLessonTest`) |
| First learning | not measured (#135) |
| Retry cost | the stone is met first; about 11.6 s at worst |
| D26 | the platform is a toggle; the exit is reachable from every state (D37) |
| Hints | stone, lever, ride |
| Status | D72 audit 2026-11-16: keep. The stone starts at its lip, y 112 under the soil block (raised one tile from 128 so the zone message no longer lies over the lip), a 176 px drop with a flight of 0.63 s (D194, [#792](https://github.com/jlogicgames/edgard_in_kimeria/issues/792); it started at the room top, 288 px and 0.80 s); the mastered route and the retry cost are unchanged |
| Decisions | D37, D48, D194 |

### forest-0-stone

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 5 of 6 |
| Role | lesson |
| Shape | pits |
| Purpose | Carry a stone and throw it at a lever out of reach across the chasm. |
| Introduces | carry-throw, touch-explosive |
| Develops | - |
| Combines | - |
| Repeats | lever-platform |
| Mastered route | 7.27 s, 8.47 s setting the stump off from afar (`StoneLessonTest`). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking on through the lit stump is a death (with the assist it passes); a jump from any take-off clears it, and turning back works only within 0.05 s of the touch. The route jumping the stump takes 7.27 s. |
| First learning | not measured (#135) |
| Retry cost | about 7.3 s at worst |
| D26 | the stone comes home when it falls or hits the lever (D39); the stump has a floor bypass (D47). The chasm is 112 px; the 64 px platform parks on the near floor, then moves across the gap. Neither a floor jump nor a running or coyote jump from the parked platform reaches the far floor. The stone uses the standard throw and reaches the lever from the floor edge; the lever catches it 8 px in front (`throwReach`). A hero on a stopped platform can jump to the nearer lip ([#714](https://github.com/jlogicgames/edgard_in_kimeria/issues/714), `StoneLessonTest`). |
| Hints | throw, stump, exit, across, live controls label (`coach` ranged, D139), key prompt "L: Throw" while the stone is carried (`coach` key-throw, D282) |
| Status | D72 audit 2026-11-16: keep |
| Decisions | D39, D47, D48 |

### forest-0-traps

| Field | Value |
| --- | --- |
| Level | forest-0, play order 1, room 6 of 6 |
| Role | lesson |
| Shape | pits |
| Purpose | A support that gives way: cross the falling platform before it drops. |
| Introduces | crumble-support |
| Develops | touch-explosive: the stump now stands on the walking route and is lit by touch, not by a throw |
| Combines | - |
| Mastered route | 5.35 s (`TrapsLessonTest`). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the route jumps the stump (walking through it lit is a death; with the assist it passes), turning back works only within 0.05 s of the touch. |
| First learning | not measured (#135) |
| Retry cost | about 5.4 s at worst |
| D26 | the pit is a retry, never a soft-lock (D40). It is 176 px, past any running or coyote jump (D166) |
| Hints | platform, stump |
| Status | D72 audit 2026-11-16: keep. The map's `lesson` property is `falling-platform` (was `existing-traps`, renamed in [#377](https://github.com/jlogicgames/edgard_in_kimeria/issues/377)). |
| Decisions | D40, D47 |

## forest-1 (play order 2)

### forest-1-mob

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 1 of 12 (1184 px, x 10560-11744: the last room of the map since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), D271 (it lay at x 3520-4320, 800 px), first in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | pits, two pits (48 and 64 px) and a 32 px ledge between the log and the stump |
| Purpose | The first enemy: it walks its ground, notices you in half a second and charges, but a fallen log holds it; step up on the log and read its raised arm, then sword or stomp it (or run on past it); two pits (the second with a loose branch over its landing), a 32 px ledge and an exploding stump on the way to the refill, which gives a spent charge back. |
| Introduces | redmob, fireball-refill |
| Develops | - |
| Combines | - |
| Repeats | falling-branch, touch-explosive |
| Mastered route | 8.20 s, zero charges: the hero runs in, jumps the log and comes down on the walking mob (a stomp; its rhythm is the property `rhythm` 9, D173), jumps pit one, then pit two (the branch's zone opens as he lands, its warning gives him time to run on), jumps the 32 px ledge, jumps the stump and takes the refill (`RoomReplayTest`, `Forest1MobTest`; 8.98 s at the slowest start, `Forest1PitRoomsTest`); he never has to swing (never hit, `Forest1MobTest`); stepping onto the log and swording the mob works too |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 7.75 s at worst (standing beside the stump when it blows, `Forest1MobTest`); 2.08 s for a hero who stops on the near end of the log inside the whip's reach (further on he comes down on the mob) |
| Beats | redmob@10816, falling-branch@11376, touch-explosive@11568 |
| Beat time | 8.20 (`RoomReplayTest`) |
| First meeting | redmob: beat 1, pocket at x 10756, on the floor behind the log inside its range (x 10752-10912), where it notices him, runs at him and is stopped by the log (x 10768-10800), its whip short of him, the branch's column 456 px away (`FirstMeetingPocketTest.forest1MobTheRedMob`, acting `RUN`) |
| Jumps | 5 (`Forest1MobTest`) |
| D26 | no lever, support or one-shot state; the log is plain geometry the mob cannot climb, so the hero can always step back behind it; the sword or a stomp needs no charge, pit one (48 px) is jumped from a take-off strip of at least 60 px (`Forest1PitRoomsTest`), pit two (64 px) from the 176 px of floor after it, the ledge (32 px) from the 64 px of floor after pit two, and the stump is jumped (outrun only with the assist, D172) |
| Hints | key prompt "K: Sword" over the whole room (`coach` key-sword, D282); no zone message (forest-1 has none, D33) |
| Status | #973 (D271, the author's decision 2026-12-12: rooms may grow 2 to 4 s when the added stretch holds work): the room grew from 800 to 1184 px and from 5.23 to 8.20 s (a second pit, a ledge, the branch moved over the second pit's landing, the stump and the refill 320 px farther on) and moved to the end of the map, so that no other room's x, tile layer or test moved; its old stretch (x 3520-4320) is empty soil no room owns. Before that: new, [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375) (cards approved by the author 2026-11-17); `Forest1MobTest` checks the mob and the refill are met one at a time. Role `variation`, not `lesson`: lesson rooms follow the tutorial rules D33-D40 and D48 (hint zones, one lesson element plus at most one trap), and this room has two elements, neither a trap, and no hints (forest-1 has none, D33); it is held to the two-introduction cap instead, which it meets. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a pit past the branch and the stump 32 px farther right, since a hero who ran blind passed 57 of 100 tries (`BlindRunnerTest`; 18 now). A hero who jumps the stump as late as he can flies over the refill; a jump from farther off, or a step back, takes it |
| Decisions | D85, D72, D105 |

Sketch (Y grows downward, floor top y 304; room x 0 is map x 10560; walls at room x 0-16 and 1168-1184):

```
room x  0  32       192  208-240  256   352     512-560   736-800  864-912   1008   1072   1120  1184
        |wall|start   [ hero-centre range ]        pit 1   pit 2     ledge      s      R     exit  |wall|
        |    | @       .   [log]   M   .           ~~~     ~~~~     [32 px]     !      o     [ ]   |    |
        =====+=============================== ====== ======= ============ ================================  floor y 304
                                                          b: branch over the landing 800-864
```

Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): a fallen log, a loose branch and an exploding stump were added, and the mob's range grew one tile to the left. Under [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) the first pit came, and under #973 (D271) the second pit, the ledge, the longer floor and the move to x 10560.

- Room x below (map x = room x + 10560). RoomStart (32, 256). RedMob, the old id 11 moved here, at room x 256, y 272, `offNeg` 4, `offPos` 3 tiles (wakes for a
  hero centre in room x 192-304, span x 192-352; the calm walk stays in that span, property `rhythm` 9, D173).
- Solid log (plain `Collisions`, id 176) room x 208-240, y 288-304, two tiles wide: the sword reaches 22 px past the body (17 px before D166), so
  across a 16 px stump it would kill the mob from cover and its whip would never be read; across 32 px the hero must step onto
  the log, inside the whip's reach. The mob blocked at the log's right face cannot reach the pocket at room x 196. The tree (trunk 176, crown 80) stands over the start.
- Pit one (#946) room x 512-560 (a tile row of 48 px), floor after it to x 736: 176 px, the landing of pit one and the take-off of pit two.
- Pit two (#973) room x 736-800 (64 px), then 64 px of floor (the landing, x 800-864) and the ledge: a solid block 32 px high, room x 864-912 (id 2971, plain `Collisions`, name Ledge), jumped, not climbed (a 32 px step is no walk, D271).
- `FallingBranch` (id 177) room x 816, y 192 (zone x 808-856, y 192-304) over pit two's landing, its trunk the snag (id 2, room x 800, D122): the zone opens as the hero lands from pit two, the branch's warning gives him time to run on and jump the ledge, and the branch falls on the landing behind him (`Forest1MobTest`).
- `ExplosiveStump` (id 178) room x 1008, y 288, jumped (outrun only with the assist, D172); 96 px past the ledge (open floor 64 px either side, D47), clear of the refill (x 1072) and the exit (x 1120).
- FireballRefill, the old id 25 moved here (identity kept), at room x 1072, y 272 (one tile over the floor), picked up by walking.
  With the camera clamped to the room, it is off screen while the hero stands in the mob's range, so the refill is seen only after the mob.
- Trees (D162, about one per screen): the old tree at room x 176 (trunk, crown-droop crown) over the start, and since #973 a second one, trunk id 2972 at room x 360 with a `crown-broad-fine` (id 2973, room x 256-480, y 0-128) over the mob's floor, 12 px or more clear of every object (`DecorTest`); the snag (id 2) is the branch's trunk. No tree stands in the right half (from room x 544, map x 11104): every crown shape measures a body of 0.219 to 0.284 against the moon there; the author accepted the gap on 2026-12-12 and it is revisited after the playtest (`ART_DIRECTION.md`, "Trees and crowns"). It stands no further right than room x 440: a trunk right of that crosses the moon disc at some camera and fails the contrast gate (D76). The crown gives the room's middle cameras the leaf glints the wind check needs (`WindRoomsTest`: 11 glints near per gust).
- RoomExit (1120, 256, 32 x 48).

### forest-1-deadfall

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 2 of 12 (1104 px, x 9312-10416: since #973 at the end of the map, behind the cave rooms, second in the `Rooms` list, which sets the play order; it was 640 px at x 4960-5600) |
| Role | variation |
| Shape | shelves, two one-way shelves 64 px apart over a 256 px pit, after a stump |
| Purpose | A trap whose trigger is in plain sight: jump the trip vine, or trip it, stop and let the log swing by; then jump a pit and an exploding stump, cross a second, wide pit by two stacked shelves, land right by a loose stone and beat the RedMob on the far bank. |
| Introduces | deadfall, lore-page |
| Develops | - |
| Combines | - |
| Repeats | falling-stone, redmob, touch-explosive |
| Mastered route | 8.15 s jumping the vine (take-offs 2 to 60 px before it, the pit and the stump jumped, the stone walked under, the mob swung at, the two shelves climbed and the far floor leapt to from the upper one; 8.65 s at the slowest start, with and without the assist, `Forest1PitRoomsTest`), 9.05 s tripping it and stopping (9.45 s with the longer-warnings assist) (`DeadfallTrapTest`; 5.55 s, 5.80 s slowest, 6.45 and 6.85 s in the 640 px room, 4.55, 4.80 s slowest, 5.45 and 5.85 s before the climb, [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973); 4.67, 5.97 and 6.38 s before D169, the 0.5 s swing that hurts from 0.2 s, [#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729)) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 7.85 s at worst: a hero stopping under the stone, past the second pit, is hit 7.85 s after the entrance, one who walks on past the mob without a swing 6.95 s, one who stands against the stump when it blows 3.92 s; walking into the swing costs 1.30 s (1.62 s with the assist) (`DeadfallTrapTest`) |
| Beats | deadfall@9536, touch-explosive@9824, falling-stone@10208, redmob@10288 |
| Beat time | 8.15 (`DeadfallTrapTest`) |
| First meeting | deadfall: beat 1, pocket at x 9452, on the vine (x 9444-9460): the hero trips it and stands, 75 px short of the swing band (x 9534-9634), and sees the log slip and swing past, never hit (`FirstMeetingPocketTest.forest1DeadfallTheDeadfall`, acting `SWING`); a touch trap whose trigger lies outside its lethal band (D88, D105, ROOMS.md "Density and first meetings") |
| Optional | lore page 1 of 6 ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777)): a rolled page at x 9360, y 160 (16 x 16) on step B (a plain one-way `Platform` x 9352-9384, top y 176), the end of a two-hop chain over the entrance: step A (x 9328-9360, top y 240, 64 px over the floor) and step B, 64 px higher and one step right; each hop is the 77 px jump of the ladder rooms, with a take-off strip of 54 px (floor to A, x 9334-9387) and 57 px (A to B, x 9334-9390) for the body centre. Off the route (it walks the floor and the steps stand left of the trap's run), 140 px from the log's swing band (x 9516-9652), clear of the vine (x 9444-9460); a miss or a walk off either end lands on the floor with nothing lethal near. A take-off for the vine never meets a step (the approach keeps 112 px over the floor from x 9380, `check_tiled_links.py`). No beat: `Beats` and `Beat time` are unchanged (`Forest1LorePagesTest`, `DeadfallTrapTest`) |
| D26 | no support, no one-shot state the route needs (the 48 px pit is jumped either way; the shelves are fixed and can be climbed again from the floor after any fall; the stump is jumped, or set off and left behind, and the room is rebuilt by a retry): a jump leaves the log tied, a trip leaves it hanging from the snag above head height and the vine cut, and the exit is reachable from both (`DeadfallTrapTest`) |
| Jumps | 5 (`DeadfallTrapTest`) |
| Hints | none (forest-1 has none, D33) |
| Landmark | the log hauled up and lashed to the bough by the tree trunk |
| Status | new, [#363](https://github.com/jlogicgames/edgard_in_kimeria/issues/363) (card, art and placement approved by the author 2026-11-17). Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): the deadfall moved 64 px left (box x 5184-5296, trunk x 5292), a falling stone (id 179, x 5392, zone x 5376-5424) and a RedMob (id 180, x 5472, `offNeg` 3, `offPos` 0) before the exit. The trap is in view from the entrance with the exit (D84) D169 ([#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729)): `RoomExit` 122 x 5536 to 5544, so the shorter swing keeps 1.5 s per beat. Not yet seen by the author. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a pit x 5328-5376 (room x 368-416; the approved card gave 356-412, set to the tile grid and 16 px of floor past the trunk) puts the hero down at the stone's zone; a hero who ran blind passed 33 of 100 tries (`BlindRunnerTest`; 10 now). [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (drafts approved by the author 2026-12-11, D271, D272; the x values above are the room's old place at x 4960-5600, add 4352 for the new one): the room is widened from 640 to 1104 px and moved to x 9312 at the end of the map (the author asked for the stump, which needs 144 px of open floor, and for the second pit, 2026-12-12): the stump (id 2960) stands at x 9824, 96 px past the first pit (the jump over the pit lands 49 px short of its trigger), jumped (a take-off window of at least 69 px, never touching it); then a second pit, 256 px (x 9936-10192), crossed by two one-way shelves (ids 2962 and 2963, x 9976 and 10048, tops y 240 and 176, 64 px apart and 64 px over the floor, D167): the first from the floor, the second from the first, and from the second a 112 px leap to the far floor; no jump from the first shelf crosses the pit (it is 184 px from its edge, a jump from 64 px up reaches about 135), so both shelves are required (`DeadfallTrapTest`). The stone (x 10208, zone x 10192-10240) stands at the far lip, not beside the second shelf as the draft had it (the hero lands in its zone as he leaves the shelf), the RedMob (x 10288) and the exit (x 10360) stand on the far bank. The mastered route makes five counted required jumps (the pit, the stump, the two shelves and the leap; the vine is no required jump) and the beat time rises 4.55 to 8.15 s (the draft guessed 7.6 s; slowest start 4.80 to 8.65 s). The first version of this rework (a 640 px room with a solid exit shelf, 5.55 s, three jumps) is replaced: no exit shelf and no exit on a ledge any more. The trap is no longer in view with the exit from the entrance (D84 asked for it of the narrow room): the vine and the tied log are, and the exit is walked to. Foreground: the end sprig moved to room x 1000, the stone-side low giant left and the tuft moved 229 to 300 (`tools/parallax_game.py`). Not yet seen by the author. |
| Decisions | D88, D72, D105 |

Sketch (Y grows downward, floor top y 304; room x 9312-10416, walls x 9312-9328 and 10400-10416; P is the rope knot, x 9584, y 230; since #500 the
trap is 64 px left of where D88 first placed it, to make room for the stone and the mob; since D166 the bough is 6 px
higher and the vine 20 px farther from the knots, #705; positions below are room x):

```
x    0   32   132-148   222-322    368-416   512   624 ------- 880 896   976  1048 1104
     |wall|start  vine   [swing band]  pit    stump  [  pit 256  ]  o     M    exit |wall|
     |    |  @     =      bough==P==log |  |    ^       A_   B_      (lip)          [ ]  |    |
=====+======================+===+=====+======+========+ . . . . . .+==================  floor y 304
```

- RoomStart (9344, 256). Deadfall (the bough, 112 x 24) at (9536, 221), `swing` left: the log is tied on the right
  and swings left, at a hero coming from the entrance. A `Decor:trunk` at x 9644 holds the bough's thick end.
- Pit one room x 368-416 (ids 117 and 2645 end and start the floor). `ExplosiveStump` (id 2960) x 9824, y 288, 16 x 16: open floor 64 px either side and 96 px free air above (D47), its blast clear of every standing place.
- Pit two room x 624-880 (floor ids 2645 and 2961); shelf one (id 2962) x 9976, y 240, 32 x 16 and shelf two (id 2963) x 10048, y 176, 32 x 16, both one-way `Platform`s (take-off for shelf one from body centre x 9840, just past the stump, to 9922, with and without the assist, `DeadfallTrapTest`).
- `FallingStone` (id 179) x 10208, zone x 10192-10240, y 272-304; `RedMob` (id 180) x 10288, `offNeg` 3, `offPos` 0; RoomExit (10360, 256, 32 x 48).

### forest-1-escalators

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 3 of 12 (1072 px, x 12928-14000 since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), D271: it was the 640 px first screen of the old trap course, x 0-640, split under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), D110; it stands at the end of the map so that no other room's x, tile layer or test moved, and its old stretch is empty soil no room owns) |
| Role | variation |
| Shape | ledges, three 32 px ledges on a level floor after the lever's wall, no pit |
| Purpose | Machinery that runs by itself: cross the crumbling platforms, pass the escalators that never stop, open the wall with its lever; then, on the level floor behind it, climb three 32 px ledges, the RedMob guarding the way between the first two and the exploding stump on the middle one, hopped. |
| Introduces | running-platform |
| Develops | - |
| Combines | - |
| Repeats | crumble-support, lever, lever-wall, redmob, touch-explosive |
| Mastered route | 8.67 s to the room exit (`RoomReplayTest`; 4.93 s before [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973)): the falling platforms and the step block hopped, the lever pulled, the lift and the escalator ridden, the wall passed, ledge 1 jumped, the RedMob killed with the sword, ledge 2 jumped, the stump hopped, the 48 px gap dropped into and ledge 3 jumped; from any start 10.53 s at the slowest, 720 of 720 starts passing at once, with and without the assist (`Forest1PitRoomsTest`); six counted jumps (`Forest1EscalatorsTest`), never hit and the stump never lit |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 7.42 s at worst: walking on over ledge 2 without the stump's hop lights it and the blast kills (`Forest1EscalatorsTest`); the falling platforms drop the hero onto the floor (D69, D107) |
| Beats | crumble-support@13088, running-platform@13232, lever-wall@13408, redmob@13584, touch-explosive@13776 |
| Beat time | 8.67 (`RoomReplayTest`) |
| Jumps | 6 (`Forest1EscalatorsTest`) |
| First meeting | running-platform: beat 2, pocket at x 13168, on the floor past the falling platforms (x 13008-13136, which drop the hero onto the floor, so D107 does not count them), under the escalator's patrol (it passes over his head), 112 px short of the step block, the escalator seen running (`FirstMeetingPocketTest.forest1EscalatorsTheEscalator`); the RedMob and the stump are met in `forest-1-mob`, no first meeting here |
| D26 | no support the route needs: the platforms drop the hero onto the floor and the step blocks are hops; the wall's lever is a reversible toggle, and it is the only way past: a root hangs from the ceiling into the wall's top (x 13408-13424, y 0-224, [#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715)), so no jump from a running escalator or lift passes over (`Forest1TrapsTest.noJumpFromARunningEscalatorPassesTheLoweredWall`); past the wall the floor is whole, a hero who never jumps stops at ledge 1 (`Forest1EscalatorsTest`), the stump is hopped from a window of the ledge and a death at it, or at the mob, replays the room |
| Hints | none (forest-1 has none, D33) |
| Status | split from `forest-1-traps` under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (batch 3, D110, approved by the author 2026-11-20): the room is x 0-640 of the old course, with a seam wall at x 624 and the exit 16 px wide before it; lever 33 and its overhead escalator 34, a repeat with no role (the escalator ran above the hero's body), were removed. D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)): at 129 px/s the room fell to 1.42 s per beat (minimum 1.5), so the route was lengthened inside the room: `RoomStart` 221 x 32 to 0 (the body starts 1 px off the left wall) and `RoomExit` 222 x 608, 16 px wide, to x 614, 10 px wide: 1.56 s per beat.. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the falling platforms stand at y 240, 240, 224 and 224 over the floor and the step block (y 256, 256, 256, 240 before) and 16 px farther left (x 80-208), so the escalator, which keeps its travel, passes beside the last one at its height; lift 19's lowest stop rests on the floor (`offPos` 1 to 1.5: 16 px of passage before). Measured (scripted jumps over the lever wall, old map to new): from the platforms 7 to 0 of 1,584, from the lift 2,804 to 2,506 of 9,000, from the escalator 1,247 to 1,204 of 9,000; the lift and escalator skips are older ([#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715)). Card approved by the author 2026-11-29, after the build. [#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715): the lever wall could be jumped from the running lift and escalator; the hanging root over it (collision 1474) closes that, with no beat or time changed. A plain post and this card were approved by the author 2026-12-01, after the build; it is drawn as a root since [#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727). [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): the pit x 352-416 past the second step block, since a hero who ran blind passed 57 of 100 tries (`BlindRunnerTest`; 19 now); flower 2352 has no legal place beside it and is gone, bush 586 moved from x 392 to x 40. [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, D272; the author decided on 2026-12-12 that a room may grow 2 to 4 s when the added stretch is real work): moved to the end of the map (x 12928; everything left of the wall moved with it, the wall at x 13408) and widened from 640 to 1072 px with a level floor behind the wall (the pit x 352-416 of #946 is gone: shape `ledges` has no pit), three 32 px solid ledges (`Collisions` named Ledge, ids 3778 to 3780: room x 544-592, 768-928 and 976-1024, tops y 272), a RedMob (id 3777, room x 656, reach to x 704, `offNeg` 2 tiles) between the first two and an exploding stump (id 3776, room x 848, 80 px of ledge to its left and 64 to its right, D47) on the middle one; `RoomExit` 222 to room x 1046. The RedMob took over the pit's work against blind runs (#946, D228): the stump alone lets 57 of 100 blind runs pass, with the mob 24, and with the mob at the face of ledge 2 (80 px of floor between its reach and the ledge, so a landing runner is in its whip) 2 of 100 pass (limit 20; `BlindRunnerTest`; 55 die, 43 stop at the wall). Take-off windows (body right edge before the face, swept 2 to 3 px apart by `Forest1EscalatorsTest`): ledge 1 18 to 58 px (shorter, the jump flies over it), ledge 2 24 to 78 px (shorter, he lands on the stump and lights it), the stump's hop 3 to 69 px, ledge 3 0 to 18 px from the floor of the 48 px gap; a hero who never jumps stops at ledge 1. Beat time 8.67 s over five beats is 1.73 s a beat (D105: 1.5 to 4.0 s); the ledges are no beat (plain geometry), the RedMob and the stump are. Played by a scripted hero only. Pit tests of #946 (`Forest1PitRoomsTest`: the pit's death 3.90 s, the jump back to the lever) are gone with the pit; `escalatorHero` takes the ledges. Scenery: `tools/parallax_game.py` tables (far canopy, fern and sprigs moved right with the room, the low giant at x 560 and the rising fern are gone: they hid the stump's ledge or covered the stump; tall rising reeds stand at both ends, no piece fits between them). No tree (D162): a trunk at x 13576, 13632 and 13688 (room x 648 to 760, the span clear of the wall's root and the exit, with a crown 12 px clear of everything) fails the decor contrast limit against the moon at some camera (`check_contrast.py`: trunk outline 0.233 to 0.244 and body up to 0.261, `crown-broad-fine` outline up to 0.213 and body up to 0.243, `crown-droop-fine` body 0.248 at x 13576, over the 0.20 ceilings; other trunk x and the other four shapes were not scanned), so the room stays without a tree, as its 640 px did; the gap is listed in `ART_DIRECTION.md` ("Trees and crowns") and the author accepted the gap on 2026-12-12; it is revisited after the playtest ([#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) keeps the box). |
| Decisions | D58, D67, D72, D85, D105, D110, D167 |

### forest-1-traps

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 4 of 12 (1120 px, x 640-1760 since #973, it was one 640 px screen: the trap course, split from the escalators under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), D110, widened in place into the stretch the route room left empty) |
| Role | variation |
| Shape | bumps, a rolling floor of three bumps (six steps in the ground) between the puffballs and the mob |
| Purpose | A spore cloud that keeps its own time, read from the entrance and crossed in its calm; then a rolling floor of three bumps (jumped, 16, 32 and 32 px high) with a second cloud in the hollow before the last, seen out while the hero is still short of the second bump; then the known RedMob and a log that crumbles over a lethal pit. |
| Introduces | puffball |
| Develops | crumble-support: the log crumbles over a lethal pit, not a recoverable drop; puffball: the second cloud keeps its own rhythm (a different phase) and is crossed in the calm after a jump lands the hero in its hollow |
| Combines | - |
| Repeats | redmob |
| Mastered route | 8.58 s to the room exit with no wait at either puffball: jumps over the three bumps (body right edge 12, 20 and 20 px before each face), the puffballs crossed in their calm, the mob swung at, the pit jumped onto the log and from the log (`Forest1TrapsTest`, `RoomReplayTest`; 4.85 s in the 640 px room, 5.03 s before D169; [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973)) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 8.83 s for a death at the log, standing on it until it drops (`Forest1TrapsTest`; 5.10 s in the 640 px room, 12.73 s before the split) |
| Beats | puffball@784, puffball@1128, redmob@1408, crumble-support@1584 |
| Beat time | 8.58 (`RoomReplayTest`) |
| First meeting | puffball: beat 1, pocket at x 744, between the entrance and the cloud (x 782-802), 344 px short of the second puffball and 584 px short of the RedMob's wake range (x 1376-1440), the cloud seen out at the entry and sinking (`FirstMeetingPocketTest.forest1TrapsThePuffball`, acting `CLOUD`); the second puffball, an element already met, is no first meeting |
| D26 | the pit is the level `Deadline`, a retry; nothing is re-armed (D58) |
| Jumps | 5 (`Forest1TrapsTest`) |
| Hints | none |
| Status | D72 audit 2026-11-16: change; done by [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375) (D85). Split under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (batch 3, D110, approved by the author 2026-11-20): the escalators became `forest-1-escalators`; the puffball (x 944 to 768, `phase` 0 to 3.4) and the RedMob 38 (x 864 to 928) swapped order so the puffball is met first from a pocket: its cloud is out at the entry, sinks at 0.6 s, the straight walker crosses its column at 0.8 to 1.1 s in the calm and a hero who waits sees the swell at 2.8 s before the next cloud at 3.6 s (`Forest1TrapsTest`); the thorn tuft 35 left (forest-1 keeps one in `forest-1-spider`). D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)): the 14x28 hero jumped the 144 px pit without the log, so the pit is 176 px (x 1024-1200), the log moved to x 1104 (80 px of pit before it, 64 after), `RoomExit` 45 is x 1248, 16 px wide (48 px clear of the pit), and the puffball moved 768 to 784 so the faster walker still reaches its column after the cloud has sunk (0.6 s; he is in it 0.73 to 1.00 s, the swell is at 2.8 s). `Forest1TrapsTest.withTheLogGoneNoJumpFromTheLipCrossesThePit` sweeps lip and coyote jumps. [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, D272; the author decided on 2026-12-12 that a room may grow 2 to 4 s when the added stretch is real work): widened in place from 640 to 1120 px (x 640-1760, into the stretch the route room left empty; nothing else moved) with a rolling floor of three solid bumps standing on the floor (`Bump` ids 3490 to 3492: x 864, 48 px wide, 16 px high; x 992, 64 wide, 32 high; x 1232, 64 wide, 32 high; six steps in the ground, `RoomRulesTest`), a second puffball (id 3489, x 1128, `phase` 2.0) in the 176 px hollow between the last two (a hero on the second bump cannot cross it by any jump: his body's left edge reaches 130 px at most, a coyote jump taken up to 8 frames late, 46 px short of the third bump; `Forest1TrapsTest.noJumpFromTheSecondBumpCrossesTheHollowToTheThird`) and the RedMob 928 to 1408 (its reach x 1360-1456), the log 1104 to 1584, the pit x 1504-1680 (176 px, lip x 1504), `RoomExit` 45 to x 1728 (48 px clear of the pit) and the far block to x 1680. The second cloud is out from 1.0 to 2.0 s, seen from the entrance and while the hero is short of the second bump (his body is at x 818 when it first shows), and he crosses its column at 3.40 to 3.67 s, in the calm with the default warning and with the longer-warnings assist (swell 2.6 s, 2.2 s with the assist; `Forest1TrapsTest.theSecondPuffballIsSeenInItsCloudBeforeItIsReachedAndCrossedInTheCalm`). Take-off windows (body right edge before each face, swept by `eachBumpIsJumpedFromAWindowOfTheFloor`): 34, 60 and 78 px wide; a hero who never jumps stops at the first bump. Mastered 8.58 s (4.85 s before; +3.73 s), retry at the log 8.83 s. Beat time 8.58 s over four beats is 2.15 s a beat (D105: 1.5 to 4.0 s); the bumps are no beat (plain geometry, D105), the second puffball is. Played by a scripted hero only. No second tree: the new stretch right of the second bump (x 1068 to 1612) has no crown that passes the decor contrast limit against the moon (all six shapes, every 24 px, a body of 0.21 to 0.287 over the 0.20 ceiling), so the room's one tree stays at x 840; the gap is listed in `ART_DIRECTION.md` ("Trees and crowns") and the author accepted the gap on 2026-12-12, as the guard room's; it is revisited after the playtest. |
| Decisions | D58, D72, D85, D105, D110 |

The course since #973 (x 640-1760, 1120 px; the camera scrolls, the second puffball and the bumps are in view from the first screen on):

```
x  656    784        864-912  992-1056    1128         1232-1296  1360-1456   1504-1680      1728
   start  puff 1     bump 1   bump 2      puff 2       bump 3     M38 (reach) pit, log 1584  exit
          cloud      16 px    32 px       in the hollow 32 px                  lip 1504
          780-804                         cloud 1124-1148                      far floor from 1680, 16 px block
```

- Walls x 624-640 (`forest-1-escalators`) and 640-656 (`forest-1-traps`) are drawn and solid; the floor is cut at the seam
  (x 0-640 and 640-1504) so each room owns its floor; the right wall stands at x 1744-1760.
- The 96 px rule: the first puffball's box is 344 px from the second and the second 216 px from the RedMob's reach.
- The scenery of the stretch: `tools/parallax_game.py` tables (far canopy 540 to 972, the reeds 168 to 330, the far clump 516 to 900, the low giant near the exit
  removed, a middle: two hanging pieces at 420 and 760, a stem at 416 and one at 1231, out of view); `parallax_mock --check --game` passes.

### forest-1-lever

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 5 of 12 (640 px, one screen) |
| Role | lesson |
| Shape | rise |
| Purpose | One lever drives two mechanisms in opposite states: pulling it lowers the ladder and stops the lift, pulling again raises the ladder and restarts the lift; both are in view when it is pulled, and a wrong pull costs nothing. |
| Introduces | - |
| Develops | lever: one lever now drives two mechanisms at once, a ladder and a lift, so the player must read both effects, not one |
| Combines | ladder + running-platform: the lift is the only way up to the lever's ledge and the lowered ladder is the only way on to the exit ledge, so the way forward needs both, one after the other, and the same lever is what changes both |
| Repeats | lever, ladder, running-platform |
| Mastered route | 7.45 s (`Forest1LeverLessonTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)); the author played the room on 2026-11-17 (D86) |
| Retry cost | none: the room has no enemy, trap or pit; a wrong pull costs the pull that undoes it (about 0.1 s) |
| D26 | the lever is a reversible toggle; the floor runs under the lever ledge, so from the floor the hero either rides the running lift to the lever or, with the ladder down, climbs it to the exit; 312 lever-timing, pull-count and drop runs and every floor start in both lever states reach the exit without Restart Level (`Forest1LeverLessonTest`) |
| Hints | lever (`HINT_LEVER_BOTH`, #554, D131: one message-only zone over the whole room; the one D33 exception in forest-1) |
| Landmark | the lift beside the lever, the ladder hanging above the gap, the ledge it will reach |
| Status | New (#418, D86, after the D84 playtest). D84 check: (1) taught before gating: the combination is met here, with nothing at stake, before the route room gates progress with it; (2) the effects land on screen: the room is one screen wide (640 px = the camera's view), the lift is 80 px and the ladder 192 px from the lever; since D166 a hanging solid root (x 4688-4704, y 0-256, from the ceiling; drawn as a root since [#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727)) between the slab and the ladder keeps the 14x28 hero's coyote leap from the slab at least 48 px short of the raised ladder (measured 55 px), with 48 px of floor walk under it ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)); (3) a stuck player always sees something untried: the lever, the running lift or the hanging ladder; (4) the challenge is only boarding a moving lift. The room is built and tested with a scripted hero; the author played it on 2026-11-17, and no novice has played it yet (#129-#131). |
| Decisions | D84, D86, D67 |

### forest-1-spider

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 6 of 12 (1504 px, x 15120-16624: at the map's end, behind `forest-1-hive`, listed after `forest-1-lever` in the `Rooms` list, which sets the play order; widened from 640 to 1120 px by #500 and moved from x 6880 to the map's end and widened to 1504 px by #973) |
| Role | variation |
| Shape | pits, two pits (48 and 64 px) between the spider and the snail and a third (48 px) after the tuft |
| Purpose | Two monsters, one at a time, then two known traps: make the spider miss and strike it; step up out of the snail's line and watch it notice you, then jump its gob; keep going under a loose stone and over the rock behind it; jump a thorn tuft; then, in the last stretch, a third pit, a second rock and a second tuft before the exit. The way to the snail asks for jumps first (D271, #973): a 48 px pit on the heels of the spider's pounce and a 64 px pit that the hero jumps together with the snail's gob. |
| Introduces | spider, snail |
| Develops | - |
| Combines | - |
| Repeats | falling-stone, proximity-thorn |
| Mastered route | 12.27 s, zero charges (9.28 s before the added stretch, 9.13 s before the pits, #973): baiting the spider's pounce, stepping back and striking it in its recovery, jumping the first pit (x 15584-15632) with the spider just behind him, then jumping the snail's gob in flight over the second pit (x 15760-15824, one arc over the pit, the gob and the snail: he stands at its lip, his body 3 px over the edge, until the gob is close; a jump from the lip's last 3 px sooner lands on the snail's back, a stomp that kills it) (since its reach grew to 227 px, 2026-11-29; as it reared with the first re-tune) and walking on past the snail in its reload without a swing (it is left alive behind the hero and its next gob falls short of him: pinned, it spat and is alive at the exit), walking on under the stone, jumping the rock behind it and the tuft, then the stretch added under #973 (the third pit, x 16256-16304, the second rock, x 16384-16416, and the second tuft, x 16496), the same on a retry (14.25 s at the slowest start, 14.92 s with the assist, `Forest1PitRoomsTest`; 11.28 s and 11.95 s before the added stretch, 9.63 s and 9.88 s before the pits: a start that reaches the second pit before the snail has spat now stands there for the gob); 11.90 s with one fireball at the spider from afar (`Forest1SpiderTest`; 8.92 s before the added stretch, 7.83 s before the pits, 9.38 s before D172, 9.57 s before D169: the fast routes now wait at the second pit for the snail). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** rushing the spider with the sword wins when pressed with it 26 to 45 px away (the spider commits 43 to 46 px away; re-measured under [#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732), 58 px was never reproducible): 11.90 s from 30 px, walking on at once (8.92 s before the added stretch, 8.33 s before the pits); pressed from under 26 px it is a bite (with the assist that press wins, 12.32 s after a 0.43 s stand; 9.33 s before the added stretch, 8.48 s before the pits). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 11.77 s at worst (8.73 s before the added stretch, 8.58 s before the pits, #973): a hero who answers everything up to the second tuft and walks into it once it has bristled is hit 11.77 s after the entrance; a hero who answers the spider and the snail and stops in the stone's column is struck 8.73 s after the entrance; walking into the first bristled tuft 8.68 s; walking into the gob after the first pit, without the second jump 6.02 s (5.95 s before); stopping in the spider's reach 1.80 s (`Forest1SpiderTest`) |
| Beats | spider@15424, snail@15840, falling-stone@15984, proximity-thorn@16112, proximity-thorn@16496 |
| Beat time | 12.27 (`Forest1SpiderTest`) |
| Jumps | 7 (`Forest1SpiderTest`) |
| First meeting | spider: beat 1, retry 1.80 s, pocket at x 15270 (the hero's centre), inside its hearing, where it notices him and chases to its range's end without reaching him, with the snail off screen (the camera ends at x 15760 while the spider is met) (`FirstMeetingPocketTest.forest1SpiderTheSpider`); snail: beat 2, pocket at x 15696 on a one-way step (x 15680-15712, top y 240, 64 px up since D167), inside its sight (80 px high) and above its firing line, where it notices him and watches without spitting (D106), out of the spider's hearing (`FirstMeetingPocketTest.forest1SpiderTheSnail`) |
| Optional | none: no coin and no page. Lore page 2 lay on two one-way steps at the entrance (ids 1766 and 1767, x 15144-15208) until [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): it went back to `forest-fissure`, where the plan of 2026-12-11 put it, and the steps were taken out with it, so that each page lies in one place (`ForestPagesOnceTest`). `Beats` and `Beat time` are unchanged (`Forest1SpiderTest`) |
| D26 | no lever, no support, no one-shot state; the sword or a stomp answers both monsters, the stone, the rock (a 32 px hop) and the tuft need no ammunition, and a retry rebuilds everything calm |
| Hints | none (no hint for a monster: new monsters are met in play, D100) |
| Landmark | the snail turning its stalks up at the hero on the log step |
| Status | new, [#484](https://github.com/jlogicgames/edgard_in_kimeria/issues/484) (cards approved by the author 2026-11-19); reworked under D105 by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) with the snail (#329) (card approved by the author 2026-11-19): the room grew from 640 to 1120 px so the snail is off screen while the spider is met (one unknown at a time, D72), and `forest-1-climb` moved 480 px right. Built and tested with a scripted hero. D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)): the snail's patrol is one tile shorter and the exit 32 px farther right; at 129 px/s the hero is at its mouth when the gob leaves, so the gob is jumped as the snail rears. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the step rose to y 240 (a walker passes under it with 48 px) and the snail's sight to 80 px, so the pocket still shows its notice; the times are unchanged. Card approved by the author 2026-11-29, after the build. [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) (approved by the author 2026-12-11): a solid rock x 16000-16032, y 272-304, right behind the stone's column: a hero who butts into it stands under the stone; one who ran blind passed 26 of 100 tries (`BlindRunnerTest`; 16 now). [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (drafts approved by the author 2026-12-11): two pits are cut out of the floor between the spider and the snail, 48 px at x 15584-15632 (the spider's fangs reach x 15543, so the hero is out of reach at its lip; the tree's trunk, x 15500-15516 since the move below, stands on the floor before it) and 64 px at x 15760-15824 (it ends at the snail's range; the hero jumps it with the gob); the floor object `151` is split (ids 2939 and 2940 are the two floors after the pits). The beat time rose only 0.15 s, to 9.28 s (the route is walk-gated and a pit cut out of the floor adds no distance), so the author decided on 2026-12-12 that the room may grow 2 to 4 s when the added stretch is real work. The room moved from x 6880 to the end of the map (x 15120, behind `forest-1-hive`; `forest-1-climb` and the cave stay) and grew from 1120 to 1504 px: its first 1008 px are as they were (shifted by 8240 px) and 384 px come between the first tuft (room x 992) and the exit, which moved to room x 1456. The stretch has a third 48 px pit at room x 1136-1184 (x 16256-16304, floor object `2940` now ends at it and the new floor `4369` runs from it to the wall), a second rock (id `4370`, x 16384-16416, 32 px high, like the first) and a second thorn tuft (id `4371`, x 16496, zone 80, 96 px past the rock's last edge and 80 px before the exit); the three are known elements (D72), and the tuft is a second beat of `proximity-thorn` 368 px (2.9 s) after the first, so the beats keep their interval (4 s at most, D105; two of one element within 96 px would be one). The mastered route makes seven required jumps (pit one, pit two, the rock, the first tuft, the third pit, the second rock, the second tuft), `RouteJumps`; the added stretch carries three of them in a row (the pit, the rock and the tuft, each 80 to 96 px after the last landing) and nothing else: no empty floor. The beat time rose 9.28 to 12.27 s (+2.99 s, 2.45 s a beat over five beats) and the slowest start 11.28 to 14.25 s (14.92 s with the assist; the limit is 20 s, D219), because a hero who reaches the second pit before the snail has spat stands at its lip for the gob. A hero who runs blind passes the room 0 times in 100 (51 die, 49 stand stuck; 4 passed before the added stretch, 16 before the pits; `BlindRunnerTest`, limit 20). The tree of the room's far half moved: every trunk between room x 452 and 1344 fails the decor contrast against the moon (outline up to 0.252 and body up to 0.264, over the 0.20 ceiling) now that the room lies at the map's end, so the old tree's trunk stands at x 15500 (room x 380, was 440) with a `crown-round` (the droop crown measured a body of 0.208 at its old place) and a new tree stands at the room's last stretch, trunk x 16520 (room x 1400) with a mirrored `crown-round-fine` (id `4372` and `4373`; the crown ends at x 16608, the wall's face, so no leaf covers it); the gap between the two crowns is 852 px (room x 476 to 1328), over the 650 px of D162, and is listed in `ART_DIRECTION.md` ("Trees and crowns"); the author accepted the gap on 2026-12-12 and it is revisited after the playtest. The near giant leaves of this room moved to the two ends (x of the near group below 400 or above 2221 in `tools/parallax_game.py`, which keeps them clear of the three pits) and its far foreground pieces moved by the added width (the end sprig 1308 to 1922, the rise-fern the same, the clump 1195 to 1809, two hanging sprigs and the tall reeds added in the middle, which `validateParallax` asked for). The near giant leaves of this room moved to the two ends (x of the near group below 400 or above 1296) so none sweeps over a pit (`tools/parallax_game.py`). Not yet seen by the author. |
| Decisions | D72, D100, D101, D102, D105, D106, D167, D271 |

Sketch (Y grows downward, floor top y 304; walls x 15120-15136 and 16608-16624; `^` the one-way step x 15680-15712, top y 240; `u` the pits, `R` the rocks, `*` the tufts):

```
x    15120 15152     15376  15424  15472   15680-15712  15824 15840        15984  16000  16112  16256   16384  16496  16576  16624
     |wall|start   [ spider range ]     ^step     [snail]          stone  rock   tuft   pit3    rock2  tuft2  exit |wall|
     |    | @         <  S  >    u1             u2 < n >          (lip)   R      *      u       R      *     [ ]  |    |
=====+======================================================================================================================+=====  floor y 304
```

- `Spider` (id 148) x 15424, y 288, 32 x 16, `offNeg` 3, `offPos` 3: `position.x` 15376-15472, its fang reach x 15329-15543 at most.
- One-way `Collisions:Platform` (id 169) x 15680-15712, y 240-256 (272-288 before D167), drawn as the plain platform.
- `Snail` (id 168) x 15840, y 288, `offNeg` 1, `offPos` 0 (range 15824-15840; `offPos` 1 until D166, so that it faces the faster
  hero as he comes in and a walker is still hit in front of it): its lines end on the floor clear of the entrance and the exit; from
  the step the hero is in its sight and 55 px above its line.
- Pit one x 15584-15632 (48 px) and pit two x 15760-15824 (64 px), #973 (D271): the floor `151` ends at x 15584, `2939` runs 15632-15760, `2940` 15824-16256; no floor, tile or decor in the pits, the room's bottom (y 368) is the fall.
- `FallingStone` (id 170) column x 15984 (zone x 15968-16016, y 272-304); `ThornTuft` (id 171) x 16112, zone 80 (a tuft: the 88 px of 2026-11-29 are for the roots).
- #973, the added stretch (D271): pit three x 16256-16304 (48 px: floor `2940` ends at x 16256, the new floor `4369` runs 16304-16624; lip tiles on the floor columns either side, as at pits one and two); a second `Rock` (id `4370`) x 16384-16416, y 272-304, like the first; a second `ThornTuft` (id `4371`) x 16496, y 288, zone 80. The hero takes off from the same 4 px short of the lip as at pit one, jumps the rock from 30 px short and the tuft from 30 px short.
- Trees (D162): trunk id 893 x 15256 with the round crown 894 (unchanged); trunk id 895 x 15500 with `crown-round` id 896 (x 15428, 160 x 144); the new trunk id `4372` x 16520 with the mirrored `crown-round-fine` id `4373` (x 16448, 160 x 144). No crown within 12 px of the stone's column (x 15968-16016) or any object.
- `RoomStart` (id 161) (15152, 256); `RoomExit` (id 162) x 16576-16608, y 256-304 (x 16544 until D166 in the old numbering). Floors ids 151, 2939, 2940 and `4369`; walls ids 152, 153 (x 16608).

### forest-1-bramble

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 7 of 12 (640 px, one screen, x 5600-6240: appended at the map's end, listed after `forest-1-spider` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | climb, the ladder up to the shelf; a 48 px pit and a second thorn root on the floor before it, a thorn tuft and two rocks on the shelf and the deck after it |
| Purpose | A thorn arm grows over a ladder top on a clock: jump a thorn root, walk under a loose branch, watch the arm from the ladder's foot, wait on the ladder, climb out when it pulls back. The floor asks for jumps first (D271, #973): a 48 px pit on the heels of the entrance, then two thorn roots more than 96 px apart before the branch. After the arm the shelf runs on as a one-way deck over the floor (#973, the 2 to 4 s of the draft): a thorn tuft on the shelf, then two rocks on the deck, one after the other, to an exit at the deck's far end. |
| Introduces | bramble |
| Develops | ladder: its top is now a place to wait and watch, and leaving it is timed |
| Combines | - |
| Repeats | ladder, proximity-thorn, falling-branch |
| Mastered route | 11.25 s from a fresh start (9.02 s before the deck, #973), the same with the longer-warnings assist; 9.88 to 13.25 s over every start offset (0.05 s steps; 7.65 to 11.02 s before the deck) for a hero who jumps the pit from its lip (any take-off from the entrance on clears it, `thePitTakeOffWindowReachesTheLadderFromEveryPixel`), jumps the new root (x 5776) and the old one (x 5896) one after the other, walks under the branch and goes when the lane is open or waits on the ladder for the arm to come back, then runs left along the shelf and the deck, jumping the tuft (x 6032) and the two rocks (x 5840, x 5728) to the exit at x 5632 (`Forest1BrambleTest`). The pit and the second root did not lengthen the room (the arm's 4 s clock gates it, the hero only waits less); the deck does: it is walked after the arm, 272 px (2.2 s) longer than the old run to the shelf's end |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 5.40 s (5.15 s before the pit and the second root, #973; the deck lies after the arm and does not change it): a hero who climbs straight out from a fresh start is caught 5.40 s after the entrance and replays the room from its entrance (`Forest1BrambleTest`; 6.70 s before the entrance first moved) |
| Beats | proximity-thorn@5776, proximity-thorn@5896, falling-branch@6000, proximity-thorn@6032, bramble@6160 |
| Beat time | 11.25 (`Forest1BrambleTest`) |
| Jumps | 7 (`Forest1BrambleTest`) |
| First meeting | bramble: beat 5, retry 5.40 s, pocket at x 6170 at the ladder's foot, where its band never reaches and the arm is seen growing and pulling back, 128 px from the branch column and 258 px from the nearest root (`FirstMeetingPocketTest.forest1BrambleTheBramble`) |
| D26 | no lever, no support, no one-shot state the route needs: the ladder is always down and the arm comes back every 4 s, so waiting on the ladder always gives another window; the band never reaches the floor, so the walk to the ladder is safe; the pit and both roots are jumped (a take-off anywhere from the entrance to the lip clears the pit) and the branch falls behind a walker; the deck's tuft and rocks are jumped from 30 px short (`Forest1BrambleTest`) |
| Hints | none (forest-1 has none, D33) |
| Landmark | the thorn arm sweeping over the ladder top under the shelf's end |
| Status | Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): `RoomStart` x 5632 to 5760 (the route comes back left along the shelf, so every added beat lies left of the bramble; the nearer entrance cuts the blind-climb death from 6.70 s to 5.42 s), `Bramble` `phase` 1.28 (a fresh start meets the clock as before), a thorn root (id 181, x 5872, `zone` 64) and a loose branch (id 182, x 6000, y 208, under the shelf). Originally: new, [#364](https://github.com/jlogicgames/edgard_in_kimeria/issues/364) (card, art and placement approved by the author 2026-11-17). D84 check: the bramble is the room's only hazard and is in view, cycling, from the entrance; the hero walks the whole floor under it out of reach before the climb, so its rhythm is shown before it gates progress. Built and tested with a scripted hero; played by the author 2026-11-17, approved. Jumps added by [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, 2026-12-11): four required jumps, the pit, the two thorn roots and the ladder (`RouteJumps` reads the climb as a jump that lands 112 px higher; the three floor jumps follow each other with no flat floor between, a chain that forest-1 does not ask for); `RoomStart` x 5760 back to 5632 (a thorn root needs 64 px of floor either side, so the pit and the second root need the 128 px of floor the entrance gave up in #500; the retry cost stays under D105's 6 s, 5.40 s), a 48 px pit x 5664-5712, a second thorn root (id 2944, x 5776, `zone` 64) whose envelope starts at the pit's far lip, the first root moved from x 5872 to 5896 (104 px between the two, D105: two beats). The pit and the second root did not grow the room's time (the arm's clock gates it); the deck did, in a second step (2026-12-12, the author's rule that a room grows 2 to 4 s only with real work, D105, D218): the beat time 9.02 to 11.25 s (+2.23 s), the slowest start 13.25 s (was 10.17 s, D219 limit 20 s). Why on the deck and not on the floor: D105 admits the bramble as beat 5 only with a retry of at most 6 s (5.40 s now), and every px of floor added before the ladder is a px more on the blind climb's walk, so floor work would push the retry past 6 s; the deck is walked after the arm. The solid shelf (x 5904-6192, top y 192) is unchanged; a one-way deck (`Platform`, id 4674, x 5616-5904, y 192, 16 px thick, the room's left wall to the shelf) continues it over the pit and the roots, so the hero's floor jumps (apex head at y 199, the solid shelf's underside at y 208) are not bumped and his feet at the apex (y 227) stay clear of it (the one-way catch reaches y 211); a `ThornTuft` (id 4675, x 6032, y 176, `zone` 80) stands on the solid shelf 120 px from the old root (two beats), two `Rock`s (ids 4676 and 4677, x 5840 and x 5728, y 160, 32 x 32, tiles 42/44 as the hive's rocks, `CollisionVisibilityTest`) on the deck 112 px apart, and `RoomExit` moved from x 5920 to x 5632 (the deck's far end). The required jumps are now seven (pit, two roots, the ladder, the tuft, the two rocks). Foreground: the roots-curtain, the tall reeds, the broad-leaf clump and the left giant moved or left (they covered the new entrance or the new root); the deck needed none (`parallax_mock --check --game` 0 covered objects). The decoy `flower-one` (x 5648, D202) moved to `forest-1-tree` x 3424: no standing place is left in this room. |
| Decisions | D89, D72, D105, D167, D271 |

Sketch (Y grows downward, floor top y 304, shelf top y 192; walls x 5600-5616 and 6224-6240; since #973 the entrance is at x 5632, a 48 px pit at x 5664-5712 and a second root at x 5776 come before the first root, now at x 5896, and the sketch below shows the room before them and before the deck, a one-way platform x 5616-5904 at the shelf's height with a tuft at x 6032 and rocks at x 5840 and 5728, #973):

```
x    5600 5760              5904 5920                    6160     6192 6208 6224 6240
     |wall|start             [ shelf 5904-6192, y 192-208 ]  B~~~~~~~~~~~~~~~~|wall|
     |    | @                 E (exit 5920-5952, y 160-192)          | L  |    |    |
=====+=====================================================================+====+====  floor y 304
```

- `Bramble` (id 127) x 6160, y 168, 64 x 24, `root=right`: rooted in the right wall's face at x 6224, the band y 174-190,
  the grown arm over x 6160-6224, the always-lethal clump x 6212-6224.
- Static `Ladder` (id 126) x 6192-6208, y 192-304, no lever: one tile off the wall, so its top is clear of the clump (D89).
- `RoomExit` (id 125) x 5632-5664, y 160-192, on the deck's far end (x 5920-5952 on the shelf's left end until #973). `RoomStart` (5632, 256) since #973 (5760 before).
- One-way deck (`Platform`, id 4674) x 5616-5904, y 192, 16 px thick, over the pit and the roots; `ThornTuft` (id 4675) x 6032, y 176, `zone` 80, on the solid shelf; `Rock`s (ids 4676, 4677) x 5840 and x 5728, y 160, 32 x 32, on the deck (#973, D271).
- `ThornRoot` (id 181) x 5896 (5872 until #973), y 280, `zone` 64 (a root's zone is at least 64 px a side): jumped on the walk; `ThornRoot` (id 2944) x 5776, y 280, `zone` 64, 104 px before it (footprint to footprint).
- Pit x 5664-5712 (48 px, #973, D271): floor `128` ends at x 5664, `2943` runs 5712-6240; no floor, tile or decor in the pit, the room's bottom (y 368) is the fall.
- `FallingBranch` (id 182) x 6000, y 208, hanging under the shelf, zone x 5992-6040, y 208-304: it falls behind a walker.

### forest-1-climb

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 8 of 12 (880 px, x 6240-7120: since #973 in the slot behind `forest-1-bramble` that the old hive and spider rooms left empty, listed after `forest-1-bramble` in the `Rooms` list, which sets the play order; it was 640 px at x 8000, after #500 moved it 480 px right when `forest-1-spider` grew) |
| Role | combination |
| Shape | shaft, the block, the lift and the shelf are the way up; a 48 px pit and a 32 px ledge open the approach, two rocks and a thorn tuft on a deck lead to the exit |
| Purpose | The hero must wait on the block for the lift: the snail on the block top makes him jump, the spider coming up the block's far face punishes him for standing still; finish the snail, bait the spider and strike it, shoot it as it tops the edge, or be bitten waiting. The way to the block asks for jumps first (D271, #973): a 48 px pit and, beyond it, a 32 px ledge under the falling stone's column, then the step and the block. After the lift the exit lies at the far end of a deck (#973, the 2 to 4 s of the draft): two 32 px rocks and a thorn tuft between them, 80 px apart, jumped one after the other. |
| Introduces | - |
| Develops | spider: the wall climb. It comes up the block's far face to a hero it cannot reach on the floor (it never strikes from a wall), so a block is no refuge: the hero must meet it on the block top |
| Combines | spider + running-platform: the running lift is the only way up to the exit, so the hero must wait on the block for it, and the wait is what the climbing spider punishes; snail + spider: both on the block top where the hero waits: its gob must be jumped and moving is what makes the spider's locked pounce miss, while a hero who stands still is the spider's target |
| Repeats | falling-stone, proximity-thorn |
| Mastered route | 12.52 s with no charge (the required route; 10.07 s before the deck, #973): over the pit and the ledge under the stone's column (one jump: the stone arms in the air and lands behind him; landing short on the ledge, he must run on), up the step, the snail finished on the block top (the gob jumped, then the sword), the spider baited on the block top and struck in its recovery, then the lift and, off its top, the exit deck: the first rock, the thorn tuft and the second rock jumped, 80 px apart, to the exit; the same on a retry; 9.92 s with one fireball, shot the moment it tops the block's far edge; both at every sampled pause (every 4 frames) before 1.2 s on the step; a shot fired even after its leap has begun still wins (D102's tie rule); the lift ride alone (no spider) is 9.92 s (`Forest1ClimbTest`; the bait route was 9.87 s before D169 re-tuned the lift). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** both hold for pauses up to 1.13 s and again from 2.33 to 3.47 s. From 1.2 to 2 s (13 of the 31 sampled pauses) the snail's gob hits the hero as he lands on the block, in the bait, the shot and the lift ride without a spider alike; with the assist the bait route lives at all 31. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 10.87 s at worst, a hero who rides the lift and walks into the deck's tuft once it has bristled (`Forest1ClimbTest.walkingIntoTheDecksTuftIsItsDeath`; the deck lies after the lift, so every other death is as it was); 5.33 s at worst before the deck (7.98 s before D172, 6.65 s before D166), pinned at every sampled pause; standing on the snail's line at the block's left end is hit by the gob 4.22 s in; stopping on the ledge under the stone 1.47 s in (`Forest1ClimbTest`; 1.45 s before the pit, #973). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the latest death on the sampled pauses of 0 to 2 s is 5.33 s: waiting under the lift or walking to it is bitten 4.65 to 5.33 s in up to a 1.13 s pause, and from 1.2 s the gob kills 3.98 to 4.72 s in. |
| Beats | falling-stone@6360, snail@6584, running-platform@6624, spider@6672, proximity-thorn@6864 |
| Beat time | 12.52 (`Forest1ClimbTest`) |
| Jumps | 7 (`Forest1ClimbTest`) |
| D26 | no lever, support or one-shot state (the deck has no gap to fall through: from the lift's top the hero walks right to the exit and a death replays the room): the lift never stops, the step is a static one-way platform (D167), and the spider's pounce on the block top never reaches the shelf or the exit; the snail's lines never reach the shelf or the exit; the lift's underside stops 35 px above the spider's body, clear of its leap's 6 px arc, and 32 px above the snail's shell, so the lift never touches either (a full-cycle test with the spider waiting under it); a retry rebuilds both calm |
| Hints | none (D100) |
| Landmark | the snail on the block top under the lift, the spider coming up the far face |
| Status | new, [#484](https://github.com/jlogicgames/edgard_in_kimeria/issues/484) (cards approved by the author 2026-11-19; the layout reworked to the author's Option A after review, 2026-11-19: the first layout, a ledge climbed beside its face, let the jump onto the ledge stomp the spider as it came over the lip in 1,700 of 1,736 measured runs). Reworked under D105 by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) with the snail (#329) and a falling stone (card approved by the author 2026-11-19); the mastered route finishes the snail before the spider hears the hero, so the climb is still first seen alone. The whole room is in view from the entrance. Built and tested with a scripted hero. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the step rose to y 240 and the second, solid step (y 224, which would lie on it) is gone: a jump from the floor cannot reach the block (112 px up), one from the step climbs it (48 px). The lift's lowest stop rose to y 128 (48 px over the block, 32 before) and it starts at its top, y 68 (72 before): of the settings measured it keeps the bite at every pause for both waiting places. Card approved by the author 2026-11-29, after the build. The 7.97 s worst retry accepted by the author the same day. D169 ([#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729)): with the swing 0.2 s shorter the hero waiting under the lift, or walking to it, got away at 3 of the 31 pauses on the D167 lift, so it now starts at y 88 and runs y 63 to 128 (`offNeg` 0.78125, `offPos` 1.25): both bites hold at every pause again. [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (drafts approved by the author 2026-12-11): the approach has a 48 px pit (x 6304-6352) and a 32 px high, 32 px wide ledge beyond it (x 6352-6384, top y 272), the falling stone's column over the ledge (x 6360, zone x 6344-6392, y 208-272, tall enough to arm in the air); the approach has the pit and the ledge. The mastered route made four required jumps (the pit and ledge in one, the step, the block, the lift), `RouteJumps`, and the time stayed at 10.07 s: the route is gated by the lift (it boards at frame 540, 136 frames after the spider falls), and a longer approach only ate that waiting. The author decided on 2026-12-12 that a room may grow 2 to 4 s when the added stretch is real work, so the 2.45 s come after the lift, where nothing waits: the room moved from x 8000 to the empty slot behind `forest-1-bramble` (x 6240; nothing else moved; the old slot is empty soil like the hive's and the spider's) and grew from 640 to 880 px: its first 608 px are as they were (shifted by 1760 px), 240 px come between the spider's floor and the right wall. The shelf and the lift stay; a solid deck (id 4978, x 6656-7104, top y 112) runs from the lift's right edge to the wall with two rocks (ids 4979 and 4980, x 6752 and x 6960) and a thorn tuft between them (id 4981, x 6864, `zone` 80), all known elements (D72), 80 px of deck between each; the exit moved to the deck's far end (x 7072, y 80). The deck lies at y 112, not at the shelf's y 80, because a jump peaks 77 px up and the 28 px body would otherwise leave the room's top edge; it has no gap, so no hero can fall off it to the spider's floor (a fall there is a dead end, D26). The beat time rose 10.07 to 12.52 s (+2.45 s, 2.5 s a beat over five beats), the fireball route 7.47 to 9.92 s, and the slowest start is 12.52 s as well (a hero who waits on the step meets the same lift window; `Forest1ClimbTest` samples pauses to 3.5 s; D219 limit 20 s). The mastered route makes seven required jumps (the pit and ledge, the step, the block and the lift, then the first rock, the tuft and the second rock: a chain of three 80 px apart, which forest-1 does not ask for but does not forbid), `RouteJumps`. Every death before the lift is as it was (the pinned frames moved by nothing); the new one is the tuft, 10.87 s, the room's dearest retry (a tuft is a known element; D105 caps only the first meeting's retry). The camera now runs 240 px, so the whole room is no longer in view from the entrance: the first 640 px are, the spider's floor and face included (`Forest1ClimbTest`), and the deck is seen when the hero rides up. The room has no tree (the crowns of D162 would cover the deck's jumps, and there is no tree row to spare; listed in `ART_DIRECTION.md`, "Trees and crowns"; the author accepted the gap on 2026-12-12 and it is revisited after the playtest). Foreground (`tools/parallax_game.py`): the near-group giants over the pit stay at the left end, the far giant moved to x 960, the far-end sprig to 1060 and the far clump to 800, and hanging and rising pieces were added in the middle (`validateParallax`: 0 covered objects). Not yet seen by the author. |
| Decisions | D72, D103, D105, D106, D167 |

Sketch (Y grows downward, floor top y 304, step top y 240, block top y 192, shelf top y 80; walls x 6240-6256 and 7104-7120 (the deck's end); `P` the root that
hangs from the ceiling at x 6400-6416 down to y 192 since the D166 review):

```
x    6240 6272  6352 6400 6448  6480  6528 6576 6624-6656 6672  6752 6864 6960   7072 7120
     |wall|start  :    P              [shelf 6528-6624, y 80]L==deck y 112=[R]==t====[R]==E=|wall|
     |    |       :    P             [ block 6528-6672, y 192 ]|<- face                      |    |
     |    |       :          s==(240)[     n                    ]|                   |    |
     |    | @     o                 [                          ]|  ~~~~S~~~~        |    |
=====+=========================+==========================+===================+=====  floor y 304
```

- Pit x 6304-6352 (the floor block `154` ends at x 6304, the next, id 2938, starts at x 6352) and `Ledge` (id 2937) x 6352-6384, y 272-304 (#973), a 48 px pit and a 32 px ledge on the approach.
- `FallingStone` (id 172) column x 6360-6376, over the ledge (zone x 6344-6392, y 208-272: the zone is 64 px tall so a hero in the air over the ledge arms it, one who lands short on it too; the stone lands on the ledge top y 272).
- Hanging root (collision id 1184, named `Hanging Root`, D166 review) x 6400-6416, y 0-192, drawn as the lever room's root
  ([ART_DIRECTION.md](ART_DIRECTION.md), "The hanging root"):
  the snail's left line (227 px since D166, it reached x 6350 and its gob fell on the entrance body) splats on its face at x 6416.
  It leaves 112 px of floor walk under it and a jump from the floor under it keeps the head 7 px below it (the apex body top is
  y 199); it stands 32 px left of the step, clear of the jumps on to it.
- `Snail` (id 173) on the block top x 6576, y 176, `offNeg` 0, `offPos` 1 (range 6576-6592), left of the lift: its left line runs
  off the block's left edge to the root (x 6416), where its gob splats; its right line ends on the floor 227 px out (x 6803), under the deck.
- `Spider` (id 149) polyline from (6752, 304): `0,0 -80,0 -80,-112 -160,-112`: the floor right of the block (x 6672-6752), up its
  right face (x 6672, 112 px, the block on its left) and along its top (x 6592-6672). Its pounce on the top reaches x 6544 at
  most, so the block's left 16 px are out of its reach; a hero there is out of its hearing too, and it waits on the face.
- `Escalator` (id 167) x 6624-6656, vertical, running, its top between y 63 and 128, starting at y 88 on the way down
  (`offNeg` 0.78125, `offPos` 1.25 since D169; between 68 and 128 from the top with D167, between 72 and 144 with D166), so a
  hero waiting under it is still bitten at every pause; its underside at most y 144, 48 px over the block; at x 6624 it is clear of the moon, which is fixed on screen at x 432-528 of the room's one
  camera: `check_contrast.py`. Block (id 157) x 6528-6672, y 192-304; shelf (id 166) x 6528-6624, y 80-112. Step (D167): the
  one-way `Platform` 158 x 6448-6512, top y 240 (64 px over the floor, 48 under the block top; D166 had it at y 272 with a solid
  block step x 6480-6512, top y 224, now removed).
- Exit deck (#973, id 4978, name `Exit Deck`, plain `Collisions`, solid) x 6656-7104, y 112, 16 px thick, from the lift's right edge (the lift's column is x 6624-6656) to the wall: the exit is at its far end and the hero walks it after the ride. It is a way, never a trap: no gap in it, so a hero cannot fall off it to the spider's floor, which no ladder or lift leaves. `Rock`s (ids 4979, 4980) x 6752 and x 6960, y 80, 32 x 32, with soil cells under them in `Background` (`CollisionVisibilityTest`); `ThornTuft` (id 4981) x 6864, y 96, `zone` 80, between them: 80 px of deck between each pair (the rock's end to the tuft, the tuft to the second rock, the second rock to the exit), the spacing of the spider room's stretch. A jump on it peaks 77 px up, 7 px under the room's top edge, so the deck cannot lie higher than y 112.
- The shelf (id 166, x 6528-6624, y 80) stays, left of the lift: the old way to the exit, now a ledge the lift also reaches. The deck's first 16 px (x 6656-6672) lie over the block's last 16 px: a hero standing there has 36 px between his head and the deck's underside (y 128), so a jump from that strip is cut short; nothing in the room asks for one (the fight is at x 6560 and left, the ride starts under the lift at x 6632).
- `RoomStart` (id 164) (6272, 256); `RoomExit` (id 165) x 7072-7104, y 80-112 on the deck's far end (x 6544-6576, y 48-80 on the shelf until #973).

### forest-1-route

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 9 of 12 (1184 px, x 11744-12928: since #973 the room lies at the end of the map and a 352 px stretch of three steps and a thorn tuft lies between the bat and the lift; it was 832 px at x 1280) |
| Role | variation |
| Shape | rise |
| Purpose | A snail under the ladder slab fires along the entrance floor: jump its gob and finish it; then one lever, two supports in opposite states: choose the optional ladder or the mandatory lift, and pay a one-shot step for a refill; a spider on the ladder slab drops on its silk thread at anyone who stops under the slab's end; the bat guards the lift. |
| Introduces | bat-enemy |
| Develops | crumble-support: a one-shot step whose loss closes the optional refill until Restart Level; fireball-refill: the bat gives a reason to spend a charge, so the refill is worth something; spider: it drops from above on its thread at a hero under the slab's lip, so stepping back along the floor is no longer the answer: never stop under a lip, or step aside and strike it as it hangs |
| Combines | ladder + running-platform: one lever lowers the ladder and stops the lift, so the two routes exclude each other (first taught by forest-1-lever, D86, so here it is a choice) |
| Repeats | lever, snail, proximity-thorn |
| Mastered route | 13.27 s required: the snail first (its gob jumped, then the sword), then the drop, the bat, the three steps with the tuft on the second, and the lift; 19.10 s with the optional refill (the lever pulled in passing, the snail finished while the ladder comes down) (`Forest1RouteTest`); the walker sets off the spider's drop and is past the column when it falls, and the detour walks across its slab without stopping |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | up to about 13.3 s (a death at the lift replays the room); a hero who walks straight in is hit by the gob 1.58 s after the entrance, 55 px in front of the snail (his body's front edge at x 11985, the snail at x 12040: `Forest1RouteTest.walkingStraightInIsHitByTheSnailsGob`) (its 227 px reach, 2026-11-29; the entrance moved from x 11808 to 11752 so that the longer line stays off it); one who stops under the slab's lip is bitten 3.28 s in (`Forest1ShelfSpiderTest`); one who answers the snail and walks into the bat is hit 4.80 s in; one who climbs to the slab on the optional detour and walks on along it 3.57 s in (with the assist, stopping in its middle, 5.50 s) (`Forest1RouteTest`). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking on along the slab is bitten before its middle, 3.57 s in; stepping back at each wind-up, an early jump or leaving over the ladder's side works. With the assist the walker reaches the middle and is bitten once he stops. |
| Beats | snail@12040, spider@12096, bat-enemy@12320, proximity-thorn@12576, running-platform@12752 |
| Beat time | 13.27 (`Forest1RouteTest`) |
| Jumps | 5 (`Forest1RouteTest`) |
| First meeting | bat-enemy: beat 3, retry 4.80 s, pocket at x 12224, past the known spider's drop column and 96 px short of the bat's patrol, where it is seen flying, with the snail behind it unable to fire to its right (the stump) (`FirstMeetingPocketTest.forest1RouteTheBat`) |
| Optional | the fireball refill on the pad over the one-shot step |
| D26 | every state reached by supported actions reaches the exit without Restart Level (D67); the snail and its stump never block the lift, the ladder's foot or the exit: the stump is a 16 px hop, and the snail, finished or passed, never fires to the right of it; the spider never blocks the lift or the exit: its slab is on the optional ladder route only, its thread lands 298 px short of the lift, and a retry rebuilds it calm on its slab. The detour meets it (`Forest1RouteTest`'s teleporting pad checks remove the spider, the bat and the snail, as they are about geometry, #497): it holds at the slab's end while the hero climbs (its leap may leave the slab's range only over authored floor, and a ladder's top step is not floor to it, so its bite cannot reach the ladder's top and it does not wind up, #497), and a hero who walks on along the slab makes it wind up and is past when it lands (asserted: at least one wind-up, never a bite); the drop off the pad's left end then stomps it, with and without the assist (it was left on its slab without it), at every skitter phase (`Forest1RouteTest`) |
| Hints | none (no hint for a monster, D100) |
| Status | D72 audit 2026-11-16: keep. Since #418 (D86) the two-mechanism lever is taught in forest-1-lever first, so this room uses it as a choice, not as a new rule. [#484](https://github.com/jlogicgames/edgard_in_kimeria/issues/484) (cards approved by the author 2026-11-19): the silk drop's first room. `Spider` (id 150), a polyline from (1632, 304): `0,0 0,-112 -80,-112`, a 112 px thread from the slab's right lip (it hangs at x 1638, drop box x 1635-1643) and the slab (x 1552-1632, top y 192); it starts at the lip. The drop is on the mandatory floor 218 px before the bat's beat; a walker sets it off and is past the column when it falls, so the first drop is seen and heard missing behind him, at every skitter phase with and without the assist (`Forest1ShelfSpiderTest`). Reworked under D105 by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) with the snail (#329) (card approved by the author 2026-11-19): `Snail` (id 174) x 1576, y 288, no patrol (it holds still facing the entrance), under the slab right of the lowered ladder's foot; its line ends on the floor at x 1388, clear of the entrance body; a solid 16 x 16 stump (id 175, x 1600-1616, y 288-304) ends its line and its sight to the right, so it never fires at the drop column, the bat's pocket or a hero who passed it, and the drop column keeps floor 16 px past it on each side (x 1619-1659, D103). The snail is met and answered before the drop, which is still seen alone. The bat stays the room's only new element. Built and tested with a scripted hero. D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)): the spider's slab leg is 56 px, not 80 (polyline `0,0 0,-112 -56,-112`, its left end at x 1574), so it is back at the lip before a walker at 129 px/s reaches the drop column; the one-shot step is now reached by a running jump from about 68 px short of the slab's end and the pad by a running jump from the step's left half (a held jump from the slab's end flies over the step). Known and unchanged from before D166: a stomp on the hanging spider bounces the hero onto the slab without the lever [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, D272; drafts approved by the author 2026-12-11): the room moved to the end of the map, x 11744-12928 (the old x 1280-2112 is left empty, as for the mob and deadfall rooms), and grew 352 px: three rising 32 px steps and a thorn tuft stand between the bat and the lift (x 12432-12480 top y 272, x 12480-12656 top y 240 with the tuft at x 12576, x 12656-12704 top y 208, then 48 px of floor before the lift; the hero drops 96 px off the third step). The stretch is after the bat because the bat is the room's introduced element and D105 wants its first meeting at a cheap retry (4.80 s): nothing may come before it. The tuft (id 2993, `zone` 64) needs 64 px of level floor either side (`ThornTrap`'s load check), so step 2 is 176 px wide; the jump from the floor onto step 2 (or from step 1's middle onto it) lands the hero 17 px or more before the tuft, from where one jump of 6 to 18 px before it crosses the tuft onto step 3 (24 px or more falls short, 0 hits it); a hero who lands on step 1 too close to step 2 steps back and jumps again (`RouteStretch`). The mastered route makes five required jumps (the 16 px stump, the floor onto step 2, the tuft onto step 3, the floor onto the lift, the lift onto the ledge), `RouteJumps` (the draft asked for four). The lift now starts at its bottom (y 288, `offNeg` 4, `offPos` 0, it first rises): the hero reaches it at about 8.1 s, and with the old phase it had just left the floor, so he waited a whole 5.12 s cycle and the route took 15.85 s; with the new one it is back at the floor from 10.0 s and the route takes 13.27 s, 2.55 s more than before (the draft's 13.7 s asked for 3.0 s; the stretch adds about 3.1 s of walking and jumping, the lift's wait gives back 0.6 s; the hero still waits about 1.9 s at the lift's foot, the same wait the lift always caused: 2.7 s before). The required-route cap in `Forest1RouteTest` rose from 12 s to 14 s with the measured 13.27 s, and its pin from 10.72 s to 13.27 s; the optional detour with the refill is 19.10 s, inside the 20 s budget. The bat-hop test still clears 30 of 42 take-off gaps (the other 12 meet the bat). Foreground: the near fern and canopy, the low giants and the middle pieces moved or left (`tools/parallax_game.py`) so none covers the steps, the tuft or the lift. Not yet seen by the author. |
| Decisions | D67, D86, D103, D105, D106 |

- Trees (D162): since #973 the room has one, in its entry stretch: `trunk-knot` id 5300 at x 11864 (room x 120) with `crown-round` id 5301 (x 11792-11952, y 0-144), 48 px clear of the ladder (x 12000) and more than 12 px clear of every other object (`DecorTest`). `check_contrast.py`'s `measure_placement` at every 4 px of trunk x from 11844 to 11916 measures the round crown (either style, mirrored or not) at an outline of 0.119 to 0.131 and a body of 0.102 to 0.179, inside the limits of 0.20 and 0.08 to 0.20; the trunk measures 0.147 to 0.164. The tree gives the first camera 35.8 crown glints a gust (`WindRoomsTest`), so the room needs no exemption from the near-glint floor.

### forest-1-guard

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 10 of 12 (1248 px, x 2112-3360: since #973 a pit-and-shelves stretch of 480 px lies after the beetle, and the tail and the `forest-1-tree` room moved 480 px right; it was 768 px) |
| Role | combination |
| Shape | shelves, a 48 px pit, then two one-way shelves 64 px apart over a 256 px pit, after the beetle |
| Purpose | A guard that cannot be jumped, under a spore cloud: time the sword, pay a charge, or take the roof route; then a beetle on the open floor past the tunnel: shoot it, lure it to commit and step back, or jump past it (D172); then, past it, a 48 px pit and a wide pit crossed by two stacked shelves (D271). |
| Introduces | beetle, decoy-portal |
| Develops | redmob: a guard in a 48 px tunnel that still cannot be jumped or stomped (a jump there lifts the hero's feet to 8 px under the guard's head), so it must be beaten or avoided by the roof |
| Combines | redmob + puffball: the cloud covers every place the sword reaches from, so the melee needs the calm |
| Repeats | lever, ladder, bat-enemy |
| Mastered route | 8.77 s timed melee (5.03 s before the stretch of #973, 5.22 s before D169), 8.27 s with a fireball, 9.77 s by the roof (6.05 s before #973; 6.50, 5.82 and 7.33 s before D166, when the puffball's `phase` moved 2.52 to 2.82 so the faster walk meets the cloud at the same point of its cycle), none changed by the beetle: the floor routes jump it and it bursts behind the hero, and the roof run drops past it without triggering it and reaches the exit alive (`Forest1CombatTest`); from the tunnel's mouth to the exit, 7.62 s killing the beetle with a fireball and 7.62 s luring it (6.80 and 7.23 s before the pit bat, 3.08 and 3.52 s before #973): both reach the second shelf before the bat's window opens and wait for it (step out, step back into the tunnel, let it burst). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** running on past the beetle is a death without the assist; the floor routes jump it 0 to 0.32 s after it commits, with the times above unchanged, and the lure works. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) the roof route walks under the decoy portal's ledge; its time is unchanged by the portal. **Since [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271)** every route jumps on after the beetle: the 48 px pit (x 2816-2864), the first shelf (top y 240, x 2984-3016, from the floor), the second (top y 176, x 3056-3088, 64 px higher) and the leap from it over the rest of the 256 px pit (x 2944-3200) to the far floor and the exit (x 3280); the roof walker drops at x 2704 and meets the same stretch. +3.74 s on each route (`Forest1CombatTest`). **Since the pit bat (#973, review of the added stretch):** a `Bat` (id 5611) bobs at x 3232 between y 140 and 270, one trip every 5.2 s (312 frames), over the landing of the leap from the second shelf: the hero comes down through its column 1.2 s after he leaves, and a bat in the way hits him or is stomped. He waits on the second shelf until the bat will be above his body then (it rises, or sinks while still high: a window of 3.0 s) and leaps through it, so the bat is a beat of the stretch and no new jump. The timed melee (leaves at 7.3 s), the fireball and the roof route reach the shelf inside the window and lose no time (8.77, 8.27 and 9.77 s unchanged); the beetle's lure and fireball routes arrive earlier and wait for it (+0.4 and +0.8 s). A hero who leaves without watching the bat is hit in 15 of 80 phases and lands on it in a further 17; the longest wait for the window is 2.2 s (`Forest1CombatTest`). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)); a straight run from the entrance dies once by design (D68) |
| Retry cost | about 1.05 s for the first walk-in death (the cloud); 4.28 s for a death in the beetle's burst: the mastered melee from the entrance (x 2208), then a stop beside the beetle when it commits; 6.72 s for a fall into the second pit after the melee, the beetle and the first pit, and 10.45 s for a hit by the pit bat on the leap from the second shelf (the whole room again: the melee, the beetle, both pits and both shelves, then a leap into the sinking bat, after waiting for it to come round) (`Forest1CombatTest`) |
| Beats | puffball@2375, redmob@2394, beetle@2632, bat-enemy@3232 |
| Beat time | 8.77 (`Forest1CombatTest`) |
| First meeting | beetle: beat 3, retry 4.28 s (Forest1CombatTest), pocket at x 2550, in the tunnel's mouth under the roof, where it hears him, notices, chases and waits at its range end facing him, never committing, its blast (x 2572 on) short of the tunnel, 158 px past the guard (`FirstMeetingPocketTest.forest1GuardTheBeetle`, acting `NOTICE`) |
| Optional | the roof route and the decoy portal over it (`DecoyPortal`, room x 500-532, y 80-128, on a one-way ledge at x 484-548, y 128, 64 px over the roof), the way to [`forest-1-guard-cave`](#forest-1-guard-cave) and the refill, which moved there ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), [D260](DECISIONS.md#d260-every-caves-portal-looks-the-same-960-2026-12-11-amends-d205-d219)). The room's fireball refill lay on this roof and is now in the cave. It never blocks the roof: a hero walks under the ledge both ways (48 px, D167) and a jump up on to it takes him in, pressed with his front anywhere from x 2508 to 2640 (`Forest1CombatTest.theRoofWalkerPassesUnderThePortalBothWaysAndAJumpOnToTheLedgeTakesHimIn`). The way back from the cave, and Continue from it, stand him on the roof at `DecoyStart` (x 2671) past the ledge, from where walking right and the stretch's four jumps reach the exit (`ForestGuardCaveTest`) |
| D26 | the floor route needs no support; the roof is optional (D68), and with it the portal, which is never on a required route; the beetle never blocks the exit: its blast (x 2572-2716 at most) reaches neither the tunnel (it ends at x 2560), nor the roof's drop (x 2704 on; its trigger ends at x 2696), nor the exit (x 3280), and a hero with no charge passes it by luring or by jumping on; the stretch after it needs no support and no one-shot state: the shelves are fixed, a fall off one lands on the floor of the first pit or in the second pit and is a plain death, and every route (floor, shot, lure, roof) reaches the exit with the stretch's four jumps (`Forest1CombatTest`); the pit bat never blocks the way either: its window comes every 5.2 s and a hero who waits for it crosses at every one of 320 phases of its trip, never stomping it (`Forest1CombatTest.aHeroWhoWaitsOnTheSecondShelfForTheBatCrossesAtEveryPhaseOfItsTrip`) |
| Jumps | 4 (`Forest1CombatTest`) |
| Hints | none (no hint for the beetle: new monsters are met in play, D100) |
| Landmark | the beetle crawling under the roof's end, in view from the entrance, and the red portal on its ledge over the roof |
| Status | D72 audit 2026-11-16: keep. [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327) (card approved by the author 2026-11-18): the beetle's first room. It is the only unknown on screen (the guard and the puffball are known) and is met after the tunnel, apart from the guard and the cloud; it is in view, crawling, from the entrance and hears the hero from inside the tunnel, which is a shelter its burst never reaches. Built and tested with a scripted hero; the author played the room on 2026-11-18 and approved the beetle's look and sounds ("all good", #327). Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) batch 3 (D110, 2026-11-20): `RoomStart` 61 x 2176 to 2208, the lever 63 x 2224 to 2256 and the puffball 77 `phase` 2.2 to 2.52, together, so every route is 0.32 s shorter and the beetle's retry 5.82 s, while the first death and the price list of D68 are unchanged; the entrance-to-cloud clearance is asserted 117 px (was 140), D68 revised. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the roof block is 16 px thinner (y 208-256), the roof above it unchanged; scripted jumps at four frame rates never pass the guard, stomp it or clear the cloud; the times are unchanged. Card approved by the author 2026-11-29, after the build. On 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), the draft approved by the author) the roof's fireball refill moved into the new cave and the game's first decoy portal went on to a ledge over the roof (the author: it must not block the roof); not played by a person yet ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). Reworked under [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) for D271 and D272 (2026-12-12, the author: a room may grow 2 to 4 s when the added stretch holds real work): the room grew from 768 to 1248 px with a 48 px pit (x 2816-2864), 80 px of floor and a 256 px pit (x 2944-3200) crossed by two one-way shelves (ids 2982 and 2983, x 2984 and 3056, tops y 240 and 176); the floor object 72 was cut into three (72, 2980, 2981), the exit (82) and the right wall (71) moved +480, and `forest-1-tree` moved +480 with them (nothing else in it changed). The draft put the stretch before the beetle; it lies after it so the beetle's first-meeting pocket (the tunnel's mouth), its blast, the roof route and the portal stay as they were and tested. No second tree (D162, about one a screen): the stretch (x 2720-3360) has none, because a crown there fails the decor contrast limit against the moon at some camera (`crown-broad-fine` at trunk x 3224: outline 0.214, body up to 0.210 at camera 2648, ceiling 0.20), so the gap is accepted by the author (2026-12-12) and listed in `docs/ART_DIRECTION.md`, "Trees and crowns". Beat time 5.03 to 8.77 s (+3.74 s, the draft said about 8.0); no new beat kind (pits and shelves are the D271 jumps, not beats): 3 beats in 8.77 s is 2.92 s a beat (D105). Review finding 2 (2026-12-12): the added stretch held no threat, and rough floor with nothing on it breaks D220; a thorn tuft could not stand on the far floor (its 64 px of floor either side and the exit 48 px from the wall leave no place, and a walker passes a zone of 64 px unhurt), so a known `Bat` (id 5611, a vertical patrol like the cave's, x 3232, y 140 to 270) hangs over the landing of the leap from the second shelf: 4 beats in 8.77 s is 2.19 s a beat. It stands over the far floor because the contrast gate (D76) measures a bat's whole route at every steady camera and the moon stands at screen x 468 to 484, y 97: a bat at x 3112 (y 34 to 166) failed against it (outline 0.166 of 0.28), one at x 3200 (y 34 to 190) did too (0.217 at camera 2716), and the body check needs a floor under the route (none over the pit); so it keeps below y 140 and right of x 3216. The hero stomps it from above or is hit, and its beat is the scripted hero's wait. The foreground moved for it (`near-fern` 1224 to 1500, a hanging sprig at 1220 in `tools/parallax_game.py`). The blind runner passes 0 of 100 (D228). Not played by a person yet. |
| Decisions | D68, D100, D101, D167, D205, D260 |

### forest-1-guard-cave

| Field | Value |
| --- | --- |
| Level | forest-1, side room of `forest-1-guard` (640 px, one screen, x 8640-9280; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The first cave of the game, a simple one: a ride over a pit on a running platform, where the question is when to jump ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | running-platform, bat-enemy, falling-stone, redmob, fireball-refill |
| Mastered route | the escape, measured, not a time budget (D173): **77.0 % of 6000 imprecise tries get out** (the aim for this cave is about 75 %; 75.5 to 78.0 % on three other seeds; `ForestGuardCaveTest`). The learned route, 6.65 s from the entrance: run to the lip of the pit as the platform comes in, step on to it, jump from it when its centre is at room x 284 (over the first bat and through the fireball) and come down on it again, leap from it at 332 over the second bat on to the far floor, and jump the RedMob. The imprecise hero is the dens' one: started up to 1 s late, and the start of each of the four actions he times (going for the platform, the jump, the leap, the jump over the guard) moved by up to 0.2 s; where he stops on the platform and how far he steers in the air he judges exactly. **Only the first jump can fail him**: it comes through from 0.1 s early to 0.2 s late, and the other three take the whole 0.2 s either way, so this is milder than the dens' sweeps and the figures are not to be compared as like for like. The bats' round is half the platform's, so every ride is alike. With 0.1 s of error 100 % get out, with 0.3 s 49.7 %. Take-off points that work, the platform's centre: 280 to 292 for the jump, 288 to 348 for the leap. A rider who does nothing is caught by the first bat, one who jumps only once by the second; a hero who only walks forward never gets out. **The sword is an accepted answer too**: a rider who never jumps and swings about every 0.4 s (25 frames) gets out whenever he begins; at other rhythms it depends on when he begins (of 15, 30, 40, 60 frames: 14, 16, 8, 44 starting frames work), and mashing every 0.2 s fails |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it, the monsters and the platform are rebuilt, the fireball is given back. A try is about 7 s: the platform starts 64 px out, coming in, and a hero who sets out up to 1.6 s after landing in the room still makes that first ride; one who misses it stands at the lip at most 6.55 s until he is on it again. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304, 25 px from the start body; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | the fireball charge (`FireballRefill`, room x 316, y 206, over the pit), which was the roof's of `forest-1-guard`: the learned jump goes through it. Carried out it is the hero's, a death in the cave gives it back, a full stock leaves it (D27, `ForestGuardCaveTest`) |
| D26 | nothing one-shot closes the way out: the platform runs for ever and the portal back is on the floor against the right wall, in view from the start; no answer needs ammunition |
| Hints | none |
| Landmark | the platform over the black pit, the fireball above it |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)), the first with a pit and a running platform: the hanging rock reads the platform's whole travel and keeps clear of a jump from anywhere on it (`tools/cave_rooms.py`). Built frame: [guard cave](references/soft-caves/built-guard-cave.png) |
| Side of | forest-1-guard |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft the author approved that day; measured with scripted heroes, not played by a person yet ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). Reviewed and retuned the same day (the author: the platform starts at the near edge). Where the build departs from the draft: the pit ends at x 384, not 480, so a missed ride comes back sooner; the falling stone stands over the far floor (x 496), not over the pit (x 350), because a stone needs a solid floor under it (D45); the bats stand at x 300 and 352 (drafted 300 and 410) and the fireball at 316 (330); the second jump is a leap off the platform to the far floor, and the sword is a second answer |
| Decisions | D3, D27, D45, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-160 and 384-640, top y 304 | a pit between |
| running platform (`Escalator`) | 32 px, top y 296, its left edge runs x 160 to 352 at 50 px/s | starts at x 224 moving left, to the hero (`startNeg`) |
| `Bat` 1 | x 300, vertical, y 194 to 290, starts at the bottom going up | |
| `FireballRefill` | x 316, y 206 | |
| `Bat` 2 | x 352, vertical, y 194 to 290, starts at y 251 going down | its round, like the first's, is half the platform's |
| `FallingStone` | x 496, from the ceiling (y 48), zone x 480-528, y 272-304 | falls behind a hero who walks on |
| `RedMob` | x 545, patrol 2 tiles each way | |
| `RoomExit` (portal) | x 608-624, y 256-304 | |

### forest-1-hive

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 11 of 12 (1088 px, x 14000-15088: lengthened from 640 px by [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) and moved to the end of the map, behind `forest-1-escalators`; listed after `forest-1-guard` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | climb, the ladder up to the exit ledge; two pits, an exploding stump and two rocks on the floor before it |
| Purpose | Pass under the floor hive in its calm, climb through the ladder hive's curtain, then step off the ladder onto the ledge where a spider guards the exit: make it miss and strike it. The floor asks for jumps first (D271, #973): a 48 px pit and, 96 px past it, an exploding stump (met in `forest-1-mob`), a 32 px rock before the floor hive, then, past its band, a second rock and a 48 px pit before the ladder. |
| Introduces | hanging-hive |
| Develops | - |
| Combines | hanging-hive + ladder: the second hive's band covers the whole ladder to the exit ledge, so the climb must start right after a curtain and fit its window; hanging-hive + spider: the curtain pushes the hero off the ladder onto a strip the spider cannot reach, and only there can he bait it |
| Repeats | ladder, carry-throw, spider, touch-explosive |
| Mastered route | 10.70 s from a fresh start (7.87 s before the lengthening, #973; 10.62 to 15.55 s over start offsets of 0 to 9 s in 0.1 s steps, with and without the longer-warnings assist; 12.62 s before) for a hero who jumps the first pit (x 14160-14208) and the stump (x 14304, from a few px before it: the pit's landing is 28 px short of it), jumps the rock (x 14416-14448; the arc lands at x 14512, 16 px short of the floor hive's band, on the waiting strip) and crosses the band in its calm, jumps the second rock (x 14576-14608) and the second pit (x 14704-14752), lands at the ladder's foot, starts the climb right after a curtain, then baits the spider's pounce, steps back and strikes it in its recovery (`Forest1HiveTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | 10.5 s at most (6.9 s before the lengthening, #973): the hives 5.5 to 10.5 s after the entrance (32 of 45 start offsets die under the ladder hive), the spider 8.68 s for a hero who walks on along the ledge without baiting it (`Forest1HiveTest`) |
| Beats | touch-explosive@14304, hanging-hive@14520, hanging-hive@14812, spider@14960 |
| Beat time | 10.70 (`Forest1HiveTest`) |
| Jumps | 6 (`Forest1HiveTest`) |
| First meeting | hanging-hive: beat 2, pocket at x 14500, just short of the floor hive's band, where its curtain is seen falling, 196 px from the stump (the only lethal object before it), 292 px from the ladder hive and 460 px from the spider (`FirstMeetingPocketTest.forest1HiveTheFloorHive`) |
| Optional | knock the floor hive down: with the stone beside the rock by a jump-throw (19 of 28 tested throw points, body right edge x 14410 to 14518, set down at each point because the rock bars the walk; 23 of 28 before the rock, #973), or with a fireball in a jump (6 of 13 tested jump timings from x 14480, one charge); after that the floor pass is free. The ladder hive hangs out of reach of both. Lore page 3 lay on two plain one-way steps in the entrance corner until [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): it moved with them into `forest-burrow-cave`, so that each page lies in one place (`ForestPagesOnceTest`); the room holds no pickup. `Beats` and `Beat time` are unchanged (`Forest1HiveTest`) |
| D26 | no lever, support or one-shot state on the route: both hives are passed by timing alone (the floor hive's phase is 1.7 s and the ladder hive's 3.6 s since #973, so the mastered route crosses the first band and starts up the ladder without waiting), from every start offset, and the spider's reach (x 14913-15031) never covers the ladder, the ladder hive's band or the exit; a hero on the strip x 14832-14913 is outside it; the sword answers it with no charge; a knock-down only removes a danger, and a retry rebuilds everything calm (`Forest1HiveTest`) |
| Hints | none (forest-1 has none, D33; no spider hint, D100) |
| Landmark | the ladder with the hive hanging over it, its curtain running down the rungs |
| Status | Lengthened by [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973) (D271, 2026-12-12; the author allowed 2 to 4 s more when the stretch holds real work): the room moved to the end of the map (x 14000, behind `forest-1-escalators`; nothing right of its old slot had to shift) and grew from 640 to 1088 px. After the entrance corner (the page steps, x 14016-14072, were taken out with page 3 by #960) come a 48 px pit (x 14160-14208) and, 96 px past it (the deadfall's geometry), an exploding stump (x 14304, id 4073; the stump needs 64 px of open floor either side and 96 px of air, which the corner cannot give); the stone moved with the rock (x 14400, 16 px left of it), then the rock (x 14416-14448), the floor hive (x 14520, band x 14528-14536), a second rock (id 4074, x 14576-14608), a 96 px strip, the second pit (x 14704-14752) and the ladder hive at the ladder (x 14812 / x 14816). The six required jumps are the pit, the stump (a floor trap), the two rocks, the second pit and the ladder's top onto the ledge (the ladder counts because the hero leaves the floor and lands 112 px higher, as `RouteJumps` reads it). The beat time grows from 7.87 to 10.70 s: 2.8 s more, all of it added floor. The route no longer stands waiting at a band: the first pass of a longer floor had made the hero reach the floor hive's strip just after a curtain (12.4 s with the old phases, 0 and 2 s), so the floor hive's phase is 1.7 s and the ladder hive's 3.6 s: the mastered route meets each calm as it arrives, and a hero off the route still waits as before (slowest of 180 start offsets 15.55 s, under D19's 20 s). Stump beat: a known element (D72), the first beat; the first hive is therefore beat 2 and its pocket keeps the stump 196 px away (D105). Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19): a spider (id 183) on the exit ledge (the load check keeps its reach 9 px short of the exit, x 15040); since D166 ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)) it stands at x 14960, `offNeg` 0.5 (range x 14952-14992, was 6736-6784 before the move), so a hero who walks on at 129 px/s is bitten again from a fresh start. Originally: new, [#365](https://github.com/jlogicgames/edgard_in_kimeria/issues/365) (card, art, sound and placement approved by the author 2026-11-17). D84 check (since #973 the room is 1088 px, so only the floor hive, 500 px from the entrance, is in the first screen; the ladder hive comes into view from the floor hive's strip): the floor hive is met first among the hives, alone, over open floor after the stump (the ladder is known); the danger falls where it is drawn; the waiting places (beside each band, the ladder's foot) are obvious; the ladder hive's sounds play only while it is in view. Built and tested with a scripted hero; played by the author 2026-11-17, approved |
| Decisions | D90, D72, D102, D105, D167, D271 |

Sketch (Y grows downward, floor top y 304, ledge top y 192; walls x 14000-14016 and 15072-15088; x of the sketch, not to scale):

```
x     14000 14032 14160-14208 14304 14400-14448 14520  14576-14608 14704-14752 14796-14832    15040  15072
      |wall|start  pit one     stump  stone rock  hive A  rock two    pit two    trunk/hive B/ladder  exit  wall|
floor ============== .......... ===== ===== ==== ======= ==== ======= .......... ====== ledge y 192 ====== =====
```

- `HangingHive` (id 135) x 14520, y 216 (mouth y 242, band x 14528-14536, 62 px to the floor), period 4 s, phase 1.7 (#973); its bough
  meets a `Decor:trunk` (id 139) at x 14504. Its body (y 223-241) is reached by a jump-throw or a jump-fire.
- `HangingHive` (id 136) x 14812, y 112 (mouth y 138, band x 14820-14828, 166 px down the ladder to the floor; y 96 before, which put its body against the moon's lower rim at some camera of the wider room, D76), period 4.5 s,
  phase 3.6 (out of step with the first; 2 before #973); its bough meets a `Decor:trunk` (id 140) at x 14796.
- Static `Ladder` (id 137) x 14816-14832, y 192-304, no lever, against the ledge (id 144, x 14832-15072, y 192-304).
- `ExplosiveStump` (id 4073) x 14304, y 288, 16 x 16 (#973, D271): 96 px past the first pit, its jump envelope (x 14240-14384, 96 px of air) is open floor; the pit's jump lands 28 px short of it, so the hop is made from a few px before it (a window of at least 20 px, swept in `Forest1HiveTest`).
- `Rock` (id 2941) x 14416, y 272, 32 x 32, on the floor (#973, D271): a block the route jumps; the arc from its face lands the body at x 14512, short of the floor hive's band (x 14528-14536), the strip x 14448-14528 is where the hero waits for the curtain. A second `Rock` (id 4074) x 14576-14608, y 272, after the band.
- Pit one x 14160-14208 (48 px; the floor block `141` ends at x 14160, the middle one, id 4072, runs x 14208-14704) and pit two x 14704-14752 (48 px; the last block, id 2942, starts at x 14752), the second between the second rock and the ladder hive's trunk (x 14796); the jump from its lip lands at x 14808, at the ladder's foot (#973, D271).
- `Stone` (id 138) x 14400, y 292 (16 px left of the rock). `RoomStart` (id 133) (14032, 256); `RoomExit` (id 134) x 15040-15072, y 144-192, on the ledge.
- `Spider` (id 183) x 14960, y 176, 32 x 16, on the ledge (floor top y 192), `offNeg` 0.5, `offPos` 0: the strip x 14832-14913 between
  the ladder hive's band (x 14820-14828) and its reach is the safe place to bait it from.
- `Decor` crown (id 892) `crown-broad` x 14400, y 0 (224 x 128), over the floor hive's trunk (x 14504); the droop crown it had before measured a body of 0.208 against the moon at some camera of the wider room (limit 0.2, `check_contrast.py`), the broad one passes.

### forest-1-tree

| Field | Value |
| --- | --- |
| Level | forest-1, play order 2, room 12 of 12 (640 px, one screen, x 3360-4000: since #973 it stands 480 px right of where it was, x 2880-3520, behind the longer `forest-1-guard`) |
| Role | reward |
| Shape | shaft, the tree is the way up (no more than two rooms of the level share a shape) |
| Purpose | The calm after the hive and the level's one reward room: nothing in it can kill. Walk to the first coin, then climb a tree by jumping up through its branches (a grey branch gives way and carries you down alive, so keep climbing) to the level's end on the crown. |
| Introduces | branch-climb, coin |
| Develops | crumble-support: on a climb a broken branch costs height, not life, and the escape is upward (the next branch), not across, and the rotten column falls behind the climber, so a stop rides him down to the floor |
| Combines | - |
| Mastered route | 3.97 s by the rotten column (3.42 s before D182), 4.27 s by the sound tree (`TreeClimbTest`; three branches and the crown, 64 px steps, D167; 5.68 and 6.67 s with five 48 px steps) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | none: nothing in the room kills; the most expensive mistake (stopping on the top rotten branch, riding it down, then the sound tree) finishes in 7.83 s, 4.42 s more than the fast line (`TreeClimbTest`) |
| D26 | the sound tree reaches the crown with any rotten branch gone (load check `FallingPlatform.branchProblem`, swept over all 8 states in `TreeClimbTest`); nothing lethal is placed in the room (`TreeClimbTest`) |
| Optional | one coin on the floor at x 3520 (id 145), 128 px from the entrance and left of the first trunk, off the climb: the level's first coin, a pure first sighting (forest-1 has no healer, but its coin counts for the elixir: the healer counts the coins of the whole Forest, D227) |
| Hints | none |
| Scenery | one clump of decoy flowers at x 3824 (D202): a harmless `Decor`, no beat and no element, which swings when the hero walks through it |
| Landmark | the two trees, with the level's end on the sound tree's crown |
| Status | Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (2026-11-19, the author chose "Alternative B" of the batch-2 design): the room is forest-1's one `reward` room; the beetle (id 147, [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327)) left it, nothing lethal was added, the level's end stays on the crown (checkpoint id 7, D80). A `reward` room is exempt from the density minimum and the first-meeting pocket and may hold nothing lethal; a rotten branch over the floor is not lethal (D107). Earlier: [#417](https://github.com/jlogicgames/edgard_in_kimeria/issues/417) (D96): the first coin was added here, so `forest-entry` meets coins as a repeat. [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327) (card approved by the author 2026-11-18): the beetle's second room, met after `forest-1-guard` and `forest-1-hive`; it is known here, so the branch climb and the coin stay the only unknowns; the author played the room on 2026-11-18 and approved the beetle's look and sounds ("all good"). Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): stacked branches 64 px apart: rotten branches 85, 86, 87 at x 3664, y 240, 176, 112 (88 and 89 removed); sound branches 90 (x 3760, y 240), 91 (x 3712, y 176), 92 (x 3760, y 112) (93 and 94 removed); the crown 97 at x 3712, y 64 (32 before: it left 32 px under the room's top) with the checkpoint on it; the trunks unchanged. The load check's support step is 64 px. Card approved by the author 2026-11-29, after the build. Three branches per tree accepted by the author the same day. |
| Decisions | D80, D96, D105, D107, D167 |

## forest-2 (play order 3)

### forest-entry

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 1 of 14 (x 0-736, 736 px, 1.15 screens) |
| Role | variation |
| Shape | rise, the ground ends 48 px higher on the exit terrace (D272) |
| Purpose | New ground, a new enemy and a new, hidden trap before any climbing: a YellowMob charges, is stopped by a low earth block and is stomped from it; climb the stair over the first pit past a Bat; on the floor after it a leg-hold trap lies under leaves (two tooth tips, sinew wraps and a peg show): stand short of it, let it snap empty and walk over it shut (or jump it); then jump the second pit from its edge, over a second leg-hold on the far lip, to the exit. |
| Introduces | yellowmob, leg-hold |
| Develops | - |
| Combines | - |
| Repeats | bat-enemy |
| Mastered route | 5.50 s required (#974: a 48 px terrace stands at the exit and the exit lies on it, one jump up after pit 2; 5.45 s before; jump the cover onto the YellowMob, the stomp, up the stair past Bat 41, off the end of platform 9 down to the floor, stand short of the leg-hold until it snaps empty and walk over it shut, over pit 2 and the second leg-hold from the lip to the exit; 5.95 s from the slowest start, 6.37 s with the longer-warnings assist, `Forest2KnotRoomsTest`) and 5.45 s on a collection return (`RoomReplayTest`, three identical attempts; since D180) |
| First learning | not measured (#135) |
| Retry cost | the whole room, about 5.5 s (the required route, 5.50 s, `RoomReplayTest`), for a fall into pit 2; the leg-hold, beat 3, about 3.3 s (the floor under the stair's end, the soonest the hero can touch its teeth) |
| Beats | yellowmob@192, bat-enemy@352, leg-hold@496 |
| Beat time | 5.50 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside leg-hold (`RoomReplayTest`) |
| First meeting | yellowmob: beat 1, pocket at x 100, on the floor behind the 32 px cover (x 112-144) inside its range (hero centre x 96-192): it wakes, runs at him and is stopped by the cover, 112 px from Bat 41's column (x 352). The Bat is known (met since forest-1-route) and in view from the pocket, and cannot reach it (`FirstMeetingPocketTest.forestEntryTheYellowMob`, acting `RUN`); leg-hold: beat 3, retry 3.3 s, pocket at x 476, on the floor short of which a hero who walks off the stair lands, inside the trap's 24 px zone (from x 476) and 17 px clear of its litter (the 14 px body's edge to x 500, D166): the cue (the two toothed jaw arcs, sinew wraps, a peg and its cord) is in view, then the leaves shiver, burst and the jaws spring up to 14 px and snap empty, shut and settle back, and the cycle repeats while he stands there, and he is never caught. Bat 41 is 128 px from the jaws (`FirstMeetingPocketTest.forestEntryTheLegHold`, acting `SNAP`) |
| Optional | none: its three coins (ids 37, 39, 57) lie in `forest-3`'s side room `forest-copse-den` since [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (the author, 2026-12-11); the Bat ingredient that stood on the ledge at x 416-480 moved to `forest-walls` (#417) |
| D26 | no one-shot support or object: the leg-hold re-arms after its shut window and never blocks, it is crossed shut or jumped; the second one, on pit 2's far lip, is cleared by a jump from the last 18 px before the pit (`Forest2KnotRoomsTest`); a fall into a pit (the level's Deadline, y 384) is a retry into the room, never a soft-lock; the required route crosses the pits by the stair and by a jump over pit 2 from its edge (`RoomReplayTest`, which fails if the route falls) |
| Hints | none (the D24 controls zone is removed by #376: forest-0 teaches the controls) |
| Landmark | the stair of three platforms (x 240-400) over the first pit |
| Status | D72 audit 2026-11-16: change, done by [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376): the practice stone, carryable torch, practice light and ladder (objects 116-119, 123, 124) are removed and the room is split at x 736. Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (batch 4, 2026-11-20): the step became a 32 px cover (x 112-144), the mob came down behind it, Bat 41 moved 80 px right, the twig moved to the pit lip. D116 (playtest 2, F27, [#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561), approved by the author 2026-11-21): the Bomb (id 54) became a leg-hold (D128); Bat 43 moved from x 512 to x 672, `offNeg` 1 (patrol x 656-688, `RoomReplayTest.theExitIsReachedSafelyPastBat43AtEveryBatPhase` passes at every start offset) for the 96 px clearance of the leg-hold's first meeting and a clear pit-2 landing. The approved proposal put the leg-hold on the ledge; the ledge is not on the required route (the route walks the floor under it), so it stands on the floor at x 496-528. Re-tuned for the 14x28 hero (#705, D166): the one-way ledge (id 122, x 416-480, empty since #417) is removed, because the new jump flew from it over the leg-hold and pit 2; the entrance moved from x 64 to x 40 for length. With the halved warnings ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)) the route fell to 5.97 s, 1.49 s per beat; on the author's choice of 2026-11-30 the entrance (`RoomStart` 89 and the `Player` spawn 3) moved from x 40 to x 34 (6.02 s, 1.505 s per beat; the hero's body starts 3 px right of the coin at x 32-48), and the foreground reed stem at the left edge (`rise-reeds`) from x -40 to x -41, which covered the hero at the new start by the margin of rule B. Not yet played since ([#617](https://github.com/jlogicgames/edgard_in_kimeria/issues/617)). Bat 43 is removed ([#716](https://github.com/jlogicgames/edgard_in_kimeria/issues/716), [D180](DECISIONS.md#d180-forest-entry-loses-its-second-bat-no-jump-over-pit-2-can-meet-a-monster-716-2026-12-01-amends-d105-d128-d166), the author's choice of 2026-12-01): no jump over pit 2 can meet a monster (`RoomReplayTest.noMonsterReachesTheSecondPitOrTheFloorBehindIt`); the room has three beats in 5.45 s, 1.82 s per beat. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a second leg-hold (id 4881) at x 624-656 on the far lip of pit 2 (the approved card gave x 608, 80 px from the first one; its first meeting keeps 96 px), so a short jump lands in its teeth (x 628-652) and only a take-off from the last strip before the pit (the body's left edge x 542-558) clears it; it stands 96 px past the first one, so the two are one beat and `Beats` is unchanged. A hero who ran blind passed 6 of 100 tries (`BlindRunnerTest`), 5 now. A foreground clump (`clump-mixed`, x 652) that covered it is gone. |
| Decisions | D72, D96, D105, D128, D166, D180 |

Quicksand leaves the Forest ([#486](https://github.com/jlogicgames/edgard_in_kimeria/issues/486)). Each former pool becomes a
plain pit, as in `forest-0`: the floor block stops and restarts (x 0-240, x 320-560, x 608-736) and the level's `Deadline`
(id 125, y 384) kills a fall. Pit 1 is x 240-320 (80 px) under the stair; pit 2 is x 560-608 (48 px) (the leg-hold stands before it; the second Bat that patrolled past it since D128 is removed, D180). A hero's run jump covers about 116 px (D166), so pit 1 leaves about 35 px of margin
and pit 2 about 67 px (the second leg-hold takes the landing to x 652). The first YellowMob chases only while the hero's centre is within x 96-192 (since #500), so its hitbox ends
never travels right of its spawn (`offPos` 0), so its hitbox (x 198-218 at rest) ends at x 218, 22 px short of pit 1's edge (x 240). The YellowMob keeps its place; the leg-hold is described above (D128). No new element: a pit is plain `Collisions` plus the `Deadline`, both outside the registry.

Split detail ([#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376); history, the Bomb was removed by D128). The free floor between the
Bomb's blast (x 632-696) and the second YellowMob (x 832, left patrol end x 752, hitbox from x 758) is 56 px, too
narrow for this room's exit and right wall plus the next room's left wall and a 48 px safe entrance. The split is at
**x 736**: `forest-entry` ends with its exit at x 704-720 (8 px clear of the blast) and a wall at x 720-736;
`forest-walls` starts with a wall at x 736-752 and its entrance at x 752. To keep that entrance safe, the second
YellowMob's left patrol was shortened from `offNeg` 5 to 1 (left end x 816, hitbox from x 822, 41 px from the hero's
body); history: #500 moved that mob past the walls (x 1040) and the note no longer applies. The floor block x 608-1280 is cut at x 736 so each room owns its
own floor.

### forest-walls

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 2 of 14 (x 736-1296, 560 px, 0.875 screen; was 544 px, #794) |
| Role | variation |
| Shape | climb |
| Purpose | The two tall walls cannot be climbed: climb the tree in front of them and wait on its top branch for the bat that flies up and down between the walls, then leap across the first wall on to the second while the bat sinks; drop from it on to the YellowMob, then the RedMob guards the exit. |
| Introduces | - |
| Develops | branch-climb: the climb is no longer the goal (the crown of `forest-1-tree`) but the run-up for a leap: from the top branch a run jump crosses the first wall and lands on the second wall's 16 px top |
| Combines | - |
| Repeats | bat-enemy, yellowmob, redmob |
| Mastered route | 6.90 s required (1.13 s of it waiting for the bat on the top branch; 8.70 s from the slowest start, `Forest2KnotRoomsTest`; 5.77 s before #947, 5.65 s before D193, 5.28 s before D182, 5.52 s before D167; climb the three branches, leap on to the second wall, walk off on to the YellowMob, a stomp, and sword the RedMob) (`RoomReplayTest`, three identical attempts; `ForestWallsTest` asserts the route) |
| First learning | not measured (#135) |
| Retry cost | the whole room, at most 6.90 s (the required route; the RedMob is reached about 5.70 s in, `ForestWallsTest`; 4.83 s before #947); the cheapest death is the latest leap (x 873, at wall 1's face) that overshoots the second wall on to the floor beside the YellowMob, for a hero who does not swing: 4.83 s from the entrance (`ForestWallsTest.aLateLeapOvershootsTheSecondWallAndIsBittenByTheYellowMobUnlessHeSwings`; 4.00 s before #947, 3.83 s before D193, 3.47 s before D182, 3.73 s before D167); a swing there kills it |
| Beats | branch-climb@848, bat-enemy@932, yellowmob@1032, redmob@1152 |
| Beat time | 6.90 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 4 beside bat-enemy (`RoomReplayTest`) |
| First meeting | none: `branch-climb` was introduced in `forest-1-tree`, the yellowmob in `forest-entry` and the redmob in `forest-1`. The wall-jump pocket (`FirstMeetingPocketTest.forestWallsTheWallJump`) is removed, not replaced, and the wall jump itself is gone (D121) |
| Optional | none: the Bat ingredient (id 94) that lay on the second wall is in `forest-ridge` since D243 |
| D26 | no one-shot object: the branches are sound one-way platforms and never break; the floor is gapless (no pit). Every fall lands on the floor or a branch: a hero who drops left of the first wall climbs tree A again, one who walks right on the top branch stops at wall 1's face (its top is 16 px higher since the D166 review), one who walks off wall 1's top lands on the gap's floor (x 969, 953 before D193, `ForestWallsTest`), one who drops into the gap climbs out by B1 to the second wall's top in 1.48 s (`ForestWallsTest.aHeroWhoDropsIntoTheGapClimbsOutByTheSecondTreeToTheTopOfTheSecondWall`); a hero who overshoots the second wall lands among the mobs and is retried or beats them. The bat that flies between the walls reaches neither the top branch, nor the gap's floor, nor wall 1's top, so the hero may wait at any of them for as long as he likes: every cycle has a long safe moment to leap from the branch (`Forest2KnotRoomsTest`) and to walk off wall 1 (2.3 s; at the other moments the bat kills him, or he lands on it and bounces on, `ForestWallsTest`), and the climb out of the gap never meets it (`ForestWallsTest`). The RedMob's range (x 1136-1248) does not meet the YellowMob's (x 1048-1064) |
| Hints | none (forest-2 has none, D33) |
| Landmark | the tree in front of the two walls, and the leap from its top on to the second wall |
| Status | redesigned, [#545](https://github.com/jlogicgames/edgard_in_kimeria/issues/545) (card approved by the author 2026-11-21: branches, a second tree with one branch in the gap, the stomp as the mastered answer, role `variation`, no crowns, the shipped branch and trunk sprites), after D116 removed the wall jump ([#546](https://github.com/jlogicgames/edgard_in_kimeria/issues/546)). Earlier: new room from the D72 split of `forest-entry`, [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376); took the Bat from `forest-entry`, [#417](https://github.com/jlogicgames/edgard_in_kimeria/issues/417); the YellowMob moved to the second wall's foot under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (batch 4). D84 check: the whole room is in view from the entrance; the tree and its branches are the only thing to try in front of the wall; every mistake is a slower way, never a death except the overshoot into the YellowMob. Built and tested with a scripted hero (`ForestWallsTest`: the route, the leap strip, the walker, the late leap, the gap). Re-tuned for the 14x28 hero (#705, D166): the 77 px jump reached the first wall from branch A1, so the wall rose to 80 px over A1 (top y 176) and the whole climb moved left. A steered jump from A2 can still reach the first wall and skip the top branch, as it could before. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the climb, both walls and the Bat rose 16 px (A1 and B1 from y 256 to 240), the crowns unchanged. Card approved by the author 2026-11-29, after the build. Layout change, [#794](https://github.com/jlogicgames/edgard_in_kimeria/issues/794) (card drafted 2026-12-04 for the author's approval; the author chose to lengthen the room, 2026-12-04): the top branches A1 and A3 (ids 232, 234) laid their roots in the trunk's middle (x 832 on a trunk at x 824-840, bark x 821-843) because wall 1 stood 40 px from the trunk, so they came out of the bark instead of its edge. They now start at the trunk's x + 16 (D122: 3 px of root over the bark) and end flush at wall 1. Trunk 230 and its crown (id 1282) move 8 px right (x 832), branch 233 with it (x 800); wall 1 (id 44, tile column 54 to 55), the second tree, wall 2, the Bat, both mobs, the exit, the room's end wall and the Rooms object move 16 px right (branches 232 and 234 to x 848, 235 to x 920). The room is 560 px wide (x 736-1296) and `forest-canopy` (x 1280-2464) moves 16 px right into the 96 px gap before `forest-boss` (x 2560), which shrinks to 80 px; nothing else moves. The beats keep their order and kinds; built and measured (`RoomReplayTest`, `ForestWallsTest`, [D193](DECISIONS.md#d188-forest-walls-is-16-px-longer-so-the-top-branches-grow-from-the-trunks-edge-794-2026-12-04-amends-d122-d167)): the mastered route 5.65 to 5.77 s, the RedMob reached at 4.83 s (4.72), the cheapest death 3.83 to 4.00 s, the collection return 5.40 to 5.53 s, the climb out of the gap unchanged at 1.48 s; `forest-canopy` is unchanged at 8.20 s. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a vertical `Bat` enemy (id 4882, x 932, map y 112, world y 96, `offNeg` 3, `offPos` 3: it flies y 48-144 and back in 3.84 s) between the walls, across the leap. The hero waits on the top branch, out of its reach, and leaps while it sinks between y 75 and 135 (1.2 s of every cycle); a leap under it as it rises dies, and one that meets it near its top or bottom stomps it and bounces on. The approved card gave y 144, `offNeg` 3, `offPos` 2; that flight stays under the mastered leap and never met it, so it flies higher. Tree B's crown (id 1282) hung in that flight (D162: 12 px clear of what moves), so it is gone and its trunk is a snag. |
| Decisions | D243 (the Bat ingredient moved to `forest-ridge`), D72, D80, D96, D105, D116, D166, D167 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 736, positions rounded to a column; `T` trunks,
`=` branches, `W` the two walls, `v` the bat's flight, `Y` YellowMob, `R` RedMob, `E` the exit, `@` the entrance):

```
       00000000001111111111222222222233333
       01234567890123456789012345678901234
y  48  |    T      vT                    |    the bat flies x 932, y 48-144
y 128  |    T  W   vT                    |    wall 1 top y 128
y 144  |    T==W   vT                    |    A3 x 848-880
y 160  |    T  W    T                    |
y 176  |    T  W    T                    |
y 192  |    T  W    T W                  |    wall 2 top y 192
y 208  |  ==T  W    T W                  |    A2 x 800-832 (mirror), y 208
y 224  |    T  W    T W                  |
y 240  |    T==W  ==T W                  |    A1 x 848-880; B1 x 920-952 (mirror)
y 256  |    T  W    T W                EE|
y 272  |@   T  W    T W  YY      RR    EE|
y 288  |@   T  W    T W  YY      RR    EE|
y 304  ==================================
```

- Walls (ids 44, 45) x 880-896 y 128-304 and x 976-992 y 192-304, drawn in the Background tiles; the YellowMob (id 16) x 1032, `offPos` 1; the RedMob (id 60) x 1152, the entrance (752) and the exit (id 147, x 1248-1280, against the right wall x 1280-1296: a stomp bounce off the RedMob carries the hero past x 1232).
- Tree A: `Decor` trunk (id 230) x 832 and `Collisions:Platform` branches `skin=branch` A1 (id 232) x 848-880 y 240, A2 (id 233, `mirror`) x 800-832 y 208, A3 (id 234) x 848-880 y 144 (each of A1 and A3 starts at the trunk's x + 16, D122, and ends flush at wall 1): steps of 64 px from the floor, then 32 and 64 px. The whole climb, both walls and the Bat stand 16 px higher since D167 (a passage of 48 px under A1 and B1), so every jump inside it keeps its size; wall 1's top is 80 px over A2, out of the 77 px jump (`ForestWallsTest.noJumpFromTheSecondBranchSkipsTheTopBranch`), and a jump from the floor no longer reaches A2 (96 px). Tree B: trunk (id 231) x 952 and B1 (id 235, `mirror`) x 920-952 y 240, 64 px above the gap's floor and 48 px below the second wall's top. The trunks are map y 32 (the SpawnPoints layer is drawn 16 px up), 288 tall, as in `forest-1-tree`.
- The leap, measured by the body's centre x at the take-off from A3 (`ForestWallsTest.theLeapFromTheTopBranchLandsOnTheSecondWallFromA26PxStripOfTheBranch`): 842 (the branch's left end) to 867 lands on the second wall's top (centre x 973-998); from further right it overshoots the wall among the mobs. The mastered take-off is x 856.
- A walker on A3 stops at wall 1's face; a hero on wall 1's top who walks off it lands on the gap's floor (centre x 969) and climbs out by B1.

### forest-fissure

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 3 of 14 (832 px, 1.3 screens, x 14976-15808: moved to the map's end behind the caves and widened by 192 px of start floor for the jump rule, [D271](DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974), listed after `forest-walls` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | rise |
| Purpose | A burl on the floor lances a root up on a clock: watch the first one alone on open floor, pass as soon as it sinks and jump the pit right behind it to the branch, then climb through the branch the second one pierces, waiting on the branch for a thrust to end; on the ledge a beetle guards the exit: shoot it from the lip, lure it to commit and step back, or, with the assist only (D172), walk on past it. |
| Introduces | clocked-column |
| Develops | - |
| Combines | - |
| Repeats | beetle |
| Mastered route | 7.15 s from the entrance by the lure (at start offset 0 the first root has already sunk when he arrives, so the 192 px of new floor and the two hops take the place of the wait he used to spend there), the answer that needs no charge (`RoomReplayTest`, three identical attempts; `ForestFissureTest`), 6.72 s with one fireball from the ledge's lip, 6.50 s on every collection return (the beetle stays gone; `RoomReplayTest`); 6.47 to 9.35 s over start offsets of 0 to 3.5 s (0.05 s steps), with and without the longer-warnings assist, for a hero who waits short of each column until a jet ends and lures the beetle (`ForestFissureTest`); 8.97 s from the slowest start of `Forest2KnotRoomsTest`, 9.38 s with the assist |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the most expensive death is a stop beside the beetle when it commits, after the mastered climb: 6.23 s from the entrance at start offset 0, and 8.15 s at worst over start offsets of 0 to 3.5 s counted from the end of the wait (the old card's basis and that of the offset times above; 9.85 s from entering with the wait included) (`ForestFissureTest`); a careless walker dies at the floor fissure at 23 of 71 start offsets, at most 3.5 s after entering. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** walking straight past the beetle once it commits dies at 24 of 28 sampled crawl phases (at none with the assist); the lure and the fireball are the answers. |
| Beats | clocked-column@15384, clocked-column@15504, beetle@15668 |
| Beat time | 7.15 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside beetle (`RoomReplayTest`) |
| First meeting | clocked-column: beat 1, pocket at x 15360, just short of the first column on open floor, where it is seen lancing, 104 px from the second (`FirstMeetingPocketTest.forestFissureTheFirstFissure`) |
| Optional | lore page 2 of 6 ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777)): page 2 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): page 4, which lay here, moved into `forest-tumble-cave`; page 2 came from `forest-1-spider`, back to where the plan of 2026-12-11 put it): a rolled page (id 9410) at x 15000, y 224 (16 x 16) on a plain one-way `Platform` (id 1765, restored) x 14992-15024, top y 240, 64 px over the floor against the left wall: one hop of the 77 px jump from the entrance, with a take-off strip of at least 90 px for the body centre (every take-off x 14999-15088 reaches it, `Forest2LorePagesTest`). Off the route (the route walks the floor right of the plank), 176 px from the first lance column (x 15384-15400, y 208-304) and farther from every other reach; a miss or a walk off either end lands on the floor of the entrance, unhurt, at every phase of the lances. The plank stands where no jump from it can vault the clocked beat: the farthest landing from it keeps the body clear of the first column, so it never clears the column nor lands in it (`Forest2LorePagesTest.noJumpFromTheFissurePlankReachesTheFirstColumn`); a plank nearer to the column, or a second one above it, would be a vault past beat 1. No beat: `Beats` and `Beat time` are unchanged (`ForestFissureTest`, `RoomReplayTest`) |
| D26 | no lever, support or one-shot state on the route: a fall into the pit (the level's Deadline, y 384) is a retry, and both roots are passed by timing alone from every start offset (`ForestFissureTest`), and the clock restarts with the room. The beetle never blocks the exit: its blast (x 15640-15752 at most, y 160-192) reaches neither the ledge's lip (x 15584-15640), nor the branch below it (a hero on it has his top at y 212), nor the exit (x 15760); it needs no charge: the lure, or walking straight past it, which reaches the exit at every crawl phase with and without the assist (it bursts behind him). A retry rebuilds it at its spawn |
| Hints | none (forest-2 has none, D33; no hint for the beetle: new monsters are met in play, D100) |
| Landmark | the root lancing up through the branch, seen across the screen from the entrance |
| Status | new, [#366](https://github.com/jlogicgames/edgard_in_kimeria/issues/366) (card, art, sound and placement approved by the author 2026-11-17). D84 check: one screen, so both fissures are in view and jetting from the entrance; the first is met alone on open floor; the danger is lethal exactly where drawn; the waiting places (short of the first column, the branch) are obvious; the sounds play only while a fissure is in view. The author played the room and heard `fissure_rumble` and `ember_jet` in play on 2026-11-18 ([#463](https://github.com/jlogicgames/edgard_in_kimeria/issues/463)). [#327](https://github.com/jlogicgames/edgard_in_kimeria/issues/327) (card approved by the author 2026-11-18): the beetle's third room and forest-2's only one. It crawls the exit ledge, in view from the entrance, and hears the hero only once he is on the ledge (never on the floor or the branch). The approved card counted it as a develop ("walking into it kills: the exit is 1 s away"); measured, a hero who keeps walking always clears the blast (80 px in the 0.8 s wind-up, its whole width), as in forest-1, so the card records it as a repeat. Built and tested with a scripted hero. Re-tuned for the 14x28 hero (#705, D166): the branch and the second root moved 16 px left, because a jump from the branch could clear the second column onto the ledge (`ForestFissureTest.noJumpFromTheBranchReachesTheLedgeWithoutPassingThroughTheSecondColumn`). D116 (playtest 2, F28, [#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562), approved by the author 2026-11-21): both `EmberFissure` objects (ids 151, 152) became `LanceRoot` (D129), with the same clock, phases, column and beats; the ember fissure returns as a Swamp geyser. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the branch, the ledge, its beetle and exit rose 16 px and the second root's column grew to 112 px, so every jump keeps its size and the column still cannot be cleared from the branch; the times are unchanged. Card approved by the author 2026-11-29, after the build. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a pit x 15424-15488 right behind the first root, jumped to the branch as soon as the root sinks, and the second root's phase 1.75 to 0.6 s. A rush that starts within 0.7 s of the sinking clears both roots in one go; a later one waits, on the 24 px between the root and the pit or on the branch. A hero who ran blind passed 6 of 100 tries (`BlindRunnerTest`), 3 now. The giant leaf in front of the pit moved 56 px left. Jump rule ([D271](DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974)): the room moved to the end of the map and gained 192 px of start floor with two 32 px blocks (x 15104-15136 and 15216-15248, placed by a scan of twelve positions: a blind runner passes 5 of 100 here against 6 to 9 elsewhere, limit 5, `BlindRunnerTest`) before the first root, so the route asks for 4 jumps (block, block, pit to the branch, branch to the ledge) and a chain of 2 beside the beetle, and its slowest start rose from 7.67 to 9.35 s; the right-hand giant leaves went and a sprig and a reed stem moved in where the foreground gate put them (`validateParallax`). The pins moved with it (the card's own, `ForestFissureTest`, `Forest2KnotRoomsTest`, `Forest2LorePagesTest`); no tolerance was changed. |
| Decisions | D91, D129, D72, D100, D101, D166, D167 |

Sketch (Y grows downward, floor top y 304, ledge top y 192; since #974 the room stands at the map's end and two 32 px blocks (x 15104-15136 and 15216-15248, the hero's first two required jumps) stand on the 192 px of start floor added before the first root, the sketch below shows the room before them, its positions already moved to the map's end; walls x 14976-14992 and 15792-15808):

```
x    14976 15008       15384-40           15472    15504-60 15536   15584      15668-15724          15760-15792 15808
     |wall|start        A   {pit 15424-15488} [ branch 15472-15536 ]   [ ledge 15584-15808, y 192 ]  b  >>  E |wall|
     |    | @           |||                      |||B         |                               |
=====+===================      =========================================================+========  floor y 304
```

- `LanceRoot` A (id 151, an `EmberFissure` until D129) x 15384 (15392 before #705), y 316 in the map (the SpawnPoints layer is drawn 16 px up: top y 300, 4 px above the
  floor line), period 3.5 s, jet 1.0 s, height 96, phase 0.
- Pit x 15424-15488 (64 px): the floor is block 154 (x 14976-15424) and block 4883 (x 15488-15808); the `Deadline` (id 125) runs under it.
- One-way `Collisions:Platform` branch (ids 155, 156) x 15472-15536, y 240 (256 before D167); `LanceRoot` B (id 152) x 15504, y 316, phase
  0.6 (1.75 before #947): its column (112 px high since D167, 96 before: it still reaches the ledge's top) passes through the branch (embers pass one-way platforms).
- Ledge (id 157) x 15584-15808, y 192-304, tiled with the ground-edge tiles; `RoomStart` (id 149) (15008, 256); `RoomExit`
  (id 150) x 15760-15792, y 144-192, on the ledge against the wall (moved 16 px right by #327, from x 15744).
- `Beetle` (id 159) map x 15668, map y 192 (top y 176, floor line 192, on the ledge), `offNeg` 0, `offPos` 2: its centre crawls
  x 15680-15712, its blast covers at most x 15640-15752, y 160-192. The lip x 15584-15640 is outside every blast and its trigger
  (from x 15661), so a hero there is heard and waited for, never reached.

### forest-scree

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 4 of 14 (960 px, 1.5 screens, x 5952-6912: in the map's free stretch after `forest-hollow`, listed after `forest-fissure` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | pits |
| Purpose | Meet the stone that strikes ahead of a runner in a room of its own, stop short of its shards and let it fall, then stop again for a second one on the lip of a pit, run the two rotten logs over the pit without a stop, jump a thorn root and beat the yellow mob. |
| Introduces | - |
| Develops | falling-stone: the stone strikes ahead of a runner (D229), so the hero stops short of the shards and lets it land before he walks on, and the second one lands on the pit's lip, where the logs behind it must be run without a stop: stop, and then do not |
| Combines | - |
| Repeats | crumble-support, proximity-thorn, yellowmob |
| Mastered route | 9.47 s from the entrance (`Forest2NewRoomsTest.screeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 9.97 s from any of them, and 9.88 to 10.38 s with the longer-warnings assist): walk up to the first stone's shards, stand until it has landed, hop up the 16 px bump in front of the second one's shards and stand, run the two rotten logs, jump the thorn root, beat the yellow mob; far under the 20 s of D19. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the yellow mob, about 9 s into the route; a hero who runs on under either stone dies at every start (0 of 300 pass, `Forest2NewRoomsTest.screesStonesStrikeAheadOfARunner`); a log gives way 0.5 s after it is stepped on, so a hero who stops on it falls into the pit and the room starts again |
| Beats | falling-stone@6240, falling-stone@6376, crumble-support@6456, proximity-thorn@6712, yellowmob@6824 |
| Beat time | 9.47 (`Forest2NewRoomsTest`) |
| Jumps | 5 (`Forest2NewRoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced here, the stone is a known element (`forest-0-stone`) and what it does ahead of a runner is its develop. The first stone (x 6240) lies 280 px from the entrance and its shards are in view from it; the hero reaches its zone (x 6124) after 116 px of walking, with nothing else lethal within 96 px of it |
| Optional | none; no coin and no page (the rooms of [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) hold none, the author, 2026-12-11) |
| D26 | the exit is reachable: the stones land on their columns and are spent, nothing in the room closes the way, and a hero who falls with a log or off the pit starts the room again (no pickup is lost) |
| Hints | none (forest-2 has none, D33) |
| Landmark | the two rotten logs over the dark pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: 9.5 s, not about 8 s; the stones hang from rock blocks of 100 and 120 px (`Collisions` ids 6105, 6106) instead of the room top (at y 100 and 120 the stone's outline clears the active tier's 0.28, at the room top it read 0.221 to 0.249 against the soil, `validateContrast`), with zones 132 and 124 px wide, 116 and 108 px ahead of the column so that an even run is hit at every start; the logs are 32 px wide, 48 to 56 px apart. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6113 to 6116) keep the crowns clear of the rocks and the moon. |
| Decisions | D72, D105, D167, D194, D229 |

- `Room` (id 6117, `leaves` 10), `RoomStart` (id 6118) (5960, 256), `RoomExit` (id 6119) x 6880-6896, y 256-304.
- Walls (ids 6100, 6101) x 5952-5968 and x 6896-6912, y 0-304; floor (id 6102) x 5952-6352, the bump (id 6103) x 6352-6400 up to y 288, floor (id 6104) x 6624-6912; the pit x 6400-6624 is 224 px wide.
- `FallingStone` (id 6107) x 6240, y 116 in the map (lip top y 100), `ahead`, zone x 6124-6256, y 128-304, under the rock block (`Collisions` id 6105, x 6224-6288, y 0-100); `FallingStone` (id 6108) x 6376, y 136 in the map (lip top y 120), `ahead`, zone x 6268-6392, under the rock block (id 6106, x 6352-6416, y 0-120), landing on the bump (a 168 px drop); its shards end at the lip.
- `FallingPlatform` skin `log` (ids 6109, 6110) x 6456 and x 6536, y 304 in the map (top y 288), 32 px wide.
- `ThornRoot` (id 6111) x 6712, y 296 in the map; `YellowMob` (id 6112) x 6824, y 288 in the map, `offPos` 1.

### forest-roost

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 5 of 14 (736 px, 1.15 screens, x 4480-5216: appended at the map's end, listed after `forest-fissure` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | flat |
| Purpose | Meet the flying beetle from under a low ledge it cannot dive through, watch it hear the hero, fly up over the ledge and hang above him, then get away from where its dive points; a thorn root before it and, after it, a stone that strikes ahead of a runner (stop short and let it fall). |
| Introduces | flying-beetle |
| Develops | - |
| Combines | - |
| Repeats | proximity-thorn, falling-stone |
| Mastered route | 5.45 s from the entrance, 5.87 s with the longer-warnings assist, whose stone falls later (5.17 s before #947, 5.07 s before the review's 88 px root zone moved the entrance 12 px left) (`RoomReplayTest`, three identical attempts, `ForestRoostTest` asserts it with and without the assist and with starts delayed through a whole patrol): jump the thorn root and walk on: the beetle notices him, comes after him, draws its dive and bursts behind him, then stop short of where the stone falls and walk on to the exit; as long on a collection return (the route never meets the beetle, `RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death on the mastered pace is under the falling stone, 4.62 s from the entrance for a hero who runs on under it (5.37 s before #947), the beetle's burst 3.35 s for one who stops in its reach (`ForestRoostTest.stoppingUnderTheBeetleOrTheStoneDiesAtTheCardsTimes`). The beetle is beat 2, so its first meeting has no retry limit. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the flying beetle is outrun by starting within 0.28 s of its commit (0.70 s with the assist). |
| Beats | proximity-thorn@4612, flying-beetle@4950, falling-stone@5096 |
| Beat time | 5.45 (`RoomReplayTest`) |
| First meeting | flying-beetle: beat 2, pocket at x 4824, on the floor under the one-way ledge (x 4800-4864, top y 240, 64 px up) the beetle's line crosses: it hears him, notices, flies up over the ledge and hangs above him, and cannot commit because the ledge cuts the line of its dive. A hero whose centre is at x 4799 to 4846 is never committed to, beside the ledge on either side he is. The thorn root (x 4612-4628) is 196 px from the pocket (`FirstMeetingPocketTest.forestRoostTheFlyingBeetle`, acting `NOTICE`) |
| Optional | the ledge: a hero on it is dived at from above and can leave the blast's reach either way (`ForestRoostTest`). Killing the beetle with a thrown or cast shot takes a jump (D145) and is never needed. No lore page ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132)): the room has no fair ledge (a plank puts a walk off under the thorn root or the falling stone), so page 5 lies in `forest-canopy` instead |
| D26 | the exit is always reachable: nothing on the route is one-shot but the stone, which closes nothing, the ledge is not needed for the exit, and the beetle can never hold a place (running on always leaves its blast's reach) |
| Hints | none (forest-2 has none, D33; new monsters are met in play, D100) |
| Landmark | the low ledge the beetle flies over |
| Status | new, [#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330) (card approved by the author 2026-11-26: a new room, fifth in forest-2). D84 check: the beetle is in view from the entrance, what it does is shown before it acts (the gathering and the line), the answer on the floor is to keep running. Built and tested with a scripted hero (`ForestRoostTest`, `FirstMeetingPocketTest`, `RoomReplayTest`). Re-tuned for the 14x28 hero (#705, D166): the thorn root's zone grew from 64 to 80 px, so a hero who walks into it at 129 px/s is still hit; the root moved 4 px right (x 4612) and the entrance 12 px left (x 4500), because the wider zone may not cover the entrance and the root stays 96 px from the beetle's line. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the ledge and the beetle's line rose 16 px and its hearing grew to 112 px; the times are unchanged. Card approved by the author 2026-11-29, after the build. Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): the stone (id 420) strikes ahead (`ahead`): its zone is x 4980-5112, y 128-304, 116 px before the column and tall enough that a jump does not pass over it, so an even run is hit at every start and a 0.3 s stop passes (`Forest2KnotRoomsTest`). A hero who ran blind passed 42 of 100 tries (`BlindRunnerTest`), 0 now. The beetle punishes a long stand behind the ledge (17 of 24 starts at x 4870); from the stone's zone on it has burst behind the hero, so a stop there is free. The stone hangs 4 px higher, its roots grown into the soil: at y 96 they read 0.277 against the overhang's dark fringe (the active tier's floor is 0.28). |
| Decisions | D72, D100, D105, D145, D146, D147, D148, D166, D167, D194 |

Sketch (Y grows downward, floor top y 304, ledge top y 240; one character is 16 px, column 0 is x 4480; `@` the entrance, `^` the thorn root, `====` the ledge, `<..ww` the beetle on its line, `.<<<<<<.` its way over the ledge, `####` the soil overhang with the stone's lip `v` under it, some rows left out, `E` the exit):

```
col   0         1         2         3         4
      0123456789012345678901234567890123456789012345
y  32 |                                     ####     |
y  80 |                                     ####     |
y  96 |                                      v       |
y 176 |                   .<<<<<<.                   |
y 224 |               <..         <..ww              |
y 240 |                    ====                      |
y 272 |                                              |
y 288 |  @     ^                                   E |
y 304 ================================================
```

- `Room` (id 425, `leaves` 10), `RoomStart` (id 426) (4488, 256; 4500 until the root's zone grew to 88 px, which reached the entrance body), `RoomExit` (id 427) x 5184-5200, y 256-304, on the floor against the right wall.
- Left wall `Wall` (id 421) x 4480-4496; floor (id 422) x 4480-5216, y 304-368, gapless; right wall `Wall` (id 424) x 5200-5216, y 0-304.
- One-way `Platform` ledge (id 423, no skin: it is not a branch-climb beat) x 4800-4864, y 240 (256 before D167).
- `ThornRoot` (id 418) x 4612, y 296 in the map (the SpawnPoints layer is drawn 16 px up: top y 280, standing on the floor line), `zone` 88 (80 with the first D166 re-tune, 64 before).
- `FlyingBeetle` (id 419) x 4950, y 224 in the map (40x32: top y 208, the body's bottom y 240, 64 px above the floor), `offNeg` 14, `offPos` 0: its frame flies x 4726-4990, rising to a body bottom of y 192 over the ledge; it hears a hero up to 112 px under its body's top (96 before D167).
- `FallingStone` (id 420) x 5096, y 108 in the map (top y 92: the layer is drawn 16 px up), `ahead`, trigger zone x 4980-5112, y 128-304 (`zoneX` 4980, `zoneY` 128, 132x176; x 5080-5112, y 272-304 until #947): it hangs under a drawn soil overhang x 5072-5136, y 0-96 (Background tiles; since #947 solid to y 92, where the stone hangs) and starts at its lip's top, y 92, a 196 px drop (y 96 and 192 px until #947; D194, #792; it started at the room top, y 0, with 288 px and 0.80 s). On the default line the lip showed only half at the screen's top edge beside the fireball icons (seen in the web build, D71), and at y 48 the drifting cloud lay behind it once the camera scrolled (D146).

### forest-ditch

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 6 of 14 (880 px, 1.4 screens, x 6912-7792: in the map's free stretch, listed after `forest-roost` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | pits |
| Purpose | Stand still on a ledge before a leg-hold while the snail across the pit spits exactly there, hop the gob on the spot, cross the shut jaws and the wide pit behind them, and take the last pit while the bat flies high. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + snail: the jaws lie on the lip of an 80 px pit, so no jump clears both and they are waited out standing, and the snail on the far lip sees the hero as he lands and its gob comes as the jaws shut, so standing still kills him and jumping forward too soon drops him into the pit |
| Repeats | bat-enemy |
| Mastered route | 8.40 s from the entrance (`Forest2NewRoomsTest.ditchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 10.50 s from any of them, and 8.82 to 10.92 s with the longer-warnings assist, the wait for the bat included): jump the first pit, stand short of the jaws, hop the gob on the spot, walk over the shut jaws, jump the wide pit, kill the snail with the sword or a stomp, stand at the last pit until the bat is high and jump it; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the bat, about 7 s into the route; a hero who does not hop the gob dies at every start (0 of 300 pass), so does one who does not wait for the jaws or jumps them from within 48 px, and one who never looks at the bat passes 92 (`Forest2NewRoomsTest.theDitchKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | leg-hold@7276, snail@7396, bat-enemy@7588 |
| Beat time | 8.40 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside snail (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the leg-hold (`forest-entry`), the snail and the bat are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the jaws stay shut for 2 s and are walked over, the snail and the bat never hold a place, the entrance is out of the snail's sight, and the widest pit is 80 px from a lip 16 px lower, jumped by a run of 108 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the jaws and the snail's line over a row of pits |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the leg-hold lies at x 364, on the lip, the pit behind it is 80 px and the snail's floor 16 px higher, so that the jaws cannot simply be jumped; the snail stands still at x 484, facing the hero; the bat flies at x 676 (y 152 to 216), 12 of its 16 px over the last pit and the rest over the lip, because a monster that dies over a pit leaves no body spot (`validateContrast`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6129 to 6132). |
| Decisions | D72, D105, D106, D128, D167 |

- `Room` (id 6133, `leaves` 10), `RoomStart` (id 6134) (6920, 256), `RoomExit` (id 6135) x 7760-7776, y 256-304.
- Walls (ids 6120, 6121) x 6912-6928 and x 7776-7792; floors (ids 6122 to 6125) x 6912-7120, x 7168-7312, x 7392-7552 (top y 288) and x 7600-7792; the pits are x 7120-7168 and 7552-7600 (48 px) and x 7312-7392 (80 px).
- `LegHold` (id 6126) x 7276, y 304 in the map; `Snail` (id 6127) x 7396, y 288 in the map, standing (no range), its line from about x 7170; `Bat` (id 6128) x 7588, y 168 in the map, vertical, `offPos` 4 (y 152 to 216).

### forest-hollow

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 7 of 14 (928 px, 1.45 screens, x 16960-17888: moved to the map's end behind `forest-burrow` and widened by 192 px before the exit for the jump rule, [D271](DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974); listed after `forest-roost` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | shelves |
| Purpose | Meet the mosquito swarm on open floor with a stone beside the hero, find that the sword cannot kill it, then jump a low swarm head on, jump a thorn root, and jump a second root and the rising swarm behind it in one leap while the swarm hangs low. |
| Introduces | mosquito-swarm |
| Develops | - |
| Combines | - |
| Repeats | proximity-thorn |
| Mastered route | 13.52 s from the entrance (`RoomReplayTest`, three identical attempts), with no charge and the stone left lying: wait short of the low swarm until it comes, jump it, jump the thorn root, wait before the second root until the rising swarm has sunk and jump both at once, which lands him on the first of the two steps (16 px high and 176 px wide), jump the thorn tuft on it and on to the second (32 px, #974) with the exit; 11.38 s before the steps (14.10 s while the first step was 48 px wide and bare); 7.12 to 13.53 s over every start delay through 12 s, the same with and without the longer-warnings assist (`ForestHollowTest`), at most 13.57 s over 720 starts one frame apart (`Forest2KnotRoomsTest`); 7.70 s on a collection return, the swarms gone if killed (`RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room, at most about 14 s (a death at the tuft on the first step, the review of #974, costs the whole route, about 13 s): walking blind into the low swarm costs 1.28 s, into the thorn root 2.80 s; jumping the second root blind meets the rising swarm at 64 of 145 start moments, the soonest after 4.70 s (`ForestHollowTest`) |
| Beats | mosquito-swarm@17184, proximity-thorn@17376, proximity-thorn@17580, mosquito-swarm@17620, proximity-thorn@17728 |
| Beat time | 13.52 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside proximity-thorn (`RoomReplayTest`) |
| First meeting | mosquito-swarm: beat 1, pocket at x 17094, on open floor 40 px short of the swarm's sweep (x 17140), the stone beside him: the swarm flies to and fro in front of him and cannot reach him, and the second swarm is out of the camera's view (`FirstMeetingPocketTest.forestHollowTheSwarm`) |
| Optional | kill a swarm with the stone in the pocket (21 of 32 throws sampled over its period reach the low one) or with a fireball (every sampled cast); a missed stone can be picked up again. Lore page 6 lay on two planks in the entrance corner until [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): it moved into `forest-pale-cave`, so that each page lies in one place (`ForestPagesOnceTest`). The two planks (ids 1771, 1772) stay: they are the two one-way shelves that give the room its D272 shape `shelves` (`RoomRulesTest`), the steps lead up to a bare ledge, and the author may rather re-shape the room than keep a step to nothing. `Beats` and `Beat time` are unchanged (`ForestHollowTest`, `RoomReplayTest`) |
| D26 | the exit is always reachable: nothing in the room is one-shot, both swarms have a free way past at every phase (checked at load and swept in `ForestHollowTest`), no ammunition or stone is needed |
| Hints | none (forest-2 has none, D33; new monsters are met in play, D100) |
| Landmark | the cloud rising and sinking before the exit |
| Status | new, [#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645) (card and room approved by the author 2026-11-27). The jump over the low swarm in the room: taken standing 18 px short of its line it clears from 271 of the 384 frames of the swarm's period, 36 px short from 184 (it turns at the ends of its 80 px line). D84 check: the first swarm is in view from the entrance; its danger lies inside what is drawn; the stone lies where he first watches it. Built and tested with a scripted hero; checked in the game and accepted by the author 2026-11-28 ([#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645)). Re-tuned for the 14x28 hero afterwards (#705, D166): the rising swarm flies 6 px higher (the same share of its period is open under the 30 px clearance, 51 of 145 blind starts die as before) and the thorn zone grew from 64 to 80 px Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a second thorn root (id 5491, x 17580) just before the rising swarm turns the walk under it into a jump over both, open for about 2.2 s of the swarm's cycle, while it hangs low (`Forest2KnotRoomsTest`). A hero who runs blind passed 8 of 100 tries (`BlindRunnerTest`), 4 now. |
| Decisions | D72, D100, D105, D151, D166 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 16960; `@` the entrance, `o` the stone, `m` a swarm on its line, `^` a thorn root, `E` the exit):

```
col   0         1         2         3         4         5       
      0123456789012345678901234567890123456789012345678901234567
y 272 |                                                  ###   E |
y 288 |  @   o     <mm..m>       ^           ^  m     ######     |
y 304 ============================================================
```

- `Room` (`leaves` 10), `RoomStart` (16992, 256), `RoomExit` x 17856-17872, y 256-304, on the floor against the right wall. Since #974 (D271) two steps stand before it, after the rising swarm (`#` in the sketch): x 17664-17840 up to y 288 (16 px) and x 17840-17872 up to y 272 (32 px), against the wall, with the exit on the second. Since the review of #974 a `ThornTuft` (id 9126, x 17728, `zone` 64, a known trap, proximity-thorn) stands on the first step, so the steps are no longer bare ground (D220): the leap over the second root and the rising swarm comes down on the first step, short of the tuft, and the hero jumps the tuft and then the second step, the last two in a row with the tuft and the rising swarm (x 17616-17638) within 96 px. The first step is 176 px wide, more than a running jump carries from its foot (at most 97 px to the body's front), so no jump from the floor lands on the second; the room is 192 px wider than before (the sketch shows the room before the steps).
- Walls x 16960-16976 and x 17872-17888, y 0-304; floor x 16960-17888, y 304-368, gapless.
- `MosquitoSwarm` (id 596) x 17152, y 298 in the map (the SpawnPoints layer is drawn 16 px up: top y 282, its bottom 4 px over the floor), `offPos` 5: it flies x 17152-5488.
- `ThornRoot` (id 597) x 17376, y 296 in the map, `zone` 88 (80 with the first D166 re-tune, 64 before).
- `ThornRoot` (id 5491) x 17580, y 296 in the map: the second root, 36 px before the rising swarm.
- `MosquitoSwarm` (id 598) x 17616, y 292 in the map, `isVertical`, `offNeg` 3: its bottom 10 to 58 px over the floor.
- `Stone` (id 599) x 17060, y 308 in the map (resting on the floor).

### forest-weir

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 8 of 14 (880 px, 1.4 screens, x 7792-8672: in the map's free stretch, listed after `forest-hollow` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | ledges |
| Purpose | Stop for a stone that strikes ahead exactly where a low swarm crawls along the floor, so that the one who stands is stung and the one who hops on is struck; then beat a RedMob. |
| Introduces | - |
| Develops | - |
| Combines | mosquito-swarm + falling-stone: the whole ground on which the stone must be waited for is the swarm's line, which ends at the shards. The swarm asks for a hop forward, which lands under the stone, and the stone asks for a stop, which the swarm crawls on to. He waits out of its reach by the step, hops it as it turns back, and lets go of the jump short of the shards |
| Repeats | redmob |
| Mastered route | 8.40 s from the entrance (`Forest2NewRoomsTest.weirIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 11.43 s from any of them, and 8.82 to 11.85 s with the longer-warnings assist, the wait for the swarm included): over the 32 px step, stand by it until the swarm will be at its near end, hop it short of the shards, stand until the stone has landed, over the 16 px bump, jump on to the first of the two steps (16 px high and 112 px wide), where the RedMob walks, beat it there and climb the second (32 px, #974) to the exit; 8.33 s before the steps; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the RedMob, about 8 s into the route; a hero who hops the swarm and does not stop dies at every start (0 of 300 pass), so does one who waits for the stone on foot without a hop, and one who lands short of the shards with no look at the swarm passes 48 (`Forest2NewRoomsTest.theWeirKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@8124, falling-stone@8160, redmob@8544 |
| Beat time | 8.40 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside redmob (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the swarm (`forest-hollow`) and the stone are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the swarm leaves a way over it open at every phase (checked at load), the floor from the step to x 8060 and the step itself are out of its reach, the stone lands on its column and is spent, nothing else closes the way |
| Hints | none (forest-2 has none, D33) |
| Landmark | the low cloud on the floor under the hanging rock |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the stone (room x 368) stands just past the end of the swarm's line (x 268-332, its box to 354), not over it, because the load check forbids a stone's column in the swarm's sweep: the hero's stop before the shards (body x 344-358) is still in the swarm's reach; the step is at x 96-192, the room 880 px instead of 1040 (the cut 160 px were an empty walk); the rock is 130 px (id 6143), a 174 px drop. With the assist the stone lands later and a runner is past it (as the dens' leading stones, [TRAPS.md](TRAPS.md)), while a hero who stops stands longer in the swarm's way. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One tree (D162, ids 6147 and 6148, x 240); the right half has none, an accepted gap: at every trunk position from x 496 on, every crown shape, mirrored or not, stands before the moon at some camera and breaks the decor tier's 0.2, or reaches into the wall. The stone's rock and the foreground pieces (D153) carry the stretch. |
| Decisions | D72, D105, D151, D167, D194, D229 |

- `Room` (id 6151, `leaves` 10), `RoomStart` (id 6152) (7800, 256), `RoomExit` (id 6153) x 8640-8656, y 256-304.
- #974 (D271): after the RedMob two steps stand against each other at the end of the room: x 8496-8608 up to y 288 (16 px, 112 px wide, more than a running jump carries from its foot, so no jump from the floor reaches the second) and x 8608-8656 up to y 272 (32 px), and the exit (id 6153, now a thin box x 8640-8656, y 264-272) lies on the second: the hero's third and fourth required jumps, the last two in a row (the second take-off at the first landing). Since the review of #974 the RedMob walks on the first step (x 8544-8592, patrol x 8528-8608), so the chain is made beside a living RedMob, not beside one beaten on the floor before it. The room's width stays 880 px, and nothing stands in the swarm's or the stone's ground.
- Walls (ids 6136, 6137) x 7792-7808 and x 8656-8672; floors (ids 6138, 6140, 6142) x 7792-7888, x 7984-8272 and x 8352-8672; the step (id 6139) x 7888-7984 up to y 272 and the bump (id 6141) x 8272-8352 up to y 288.
- `MosquitoSwarm` (id 6145) x 8124, y 302 in the map (top y 286), `offNeg` 4: it flies x 8060-8124; `FallingStone` (id 6144) x 8160, y 146 in the map (lip top y 130), `ahead`, zone x 8056-8176, y 128-304, under the rock (id 6143) x 8144-8208; `RedMob` (id 6146) x 8544, y 272 in the map (on the first step), `offNeg` 1, `offPos` 1.

### forest-canopy

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 9 of 14 (x 1296-2480, 1184 px; x 1280-2464 before #794) |
| Role | approach |
| Shape | shelves |
| Purpose | The forest's trap families one at a time before the boss. |
| Introduces | thorn-vine, false-honey-fungus |
| Develops | touch-explosive: the exploding root, with fireballs now in hand, makes the from-afar choice cost ammunition; crumble-support: the falling platforms hold an optional ascent to a coin that a bad landing spends; honey-fungus: its lethal look-alike twin |
| Combines | - |
| Repeats | redmob, falling-stone, coin |
| Mastered route | 8.57 s (`RoomReplayTest`; 8.48 s before the hurdle block of [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974); with the stop for the stone that strikes ahead, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947)); 9.62 s from the slowest of 720 starts (9.95 s before #974), 10.03 s with the longer-warnings assist (`Forest2KnotRoomsTest`; 412 of 720 starts pass at once, 377 before). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** the routes jump the exploding root (walking through it lit is a death; with the assist it passes). |
| First learning | not measured (#135) |
| Retry cost | about 8.5 s for a death at the falling stone; a death at the vine 5.00 s at the soonest (a walker held 37 frames at the entrance, `Forest2TrapsTest.theCheapestDeathAtTheVineOnTheMasteredPaceIsPinned`): the mastered pace, held up to 36 frames, passes |
| Beats | redmob@1488, false-honey-fungus@1688, thorn-vine@1866, touch-explosive@2144, falling-stone@2304 |
| Beat time | 8.57 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside redmob (`RoomReplayTest`) |
| First meeting | false-honey-fungus: beat 2, pocket at x 1656, inside its trigger zone (from x 1624) and 26 px short of its cloud (x 1688-1712): it swells and bursts in front of him and is spent, a trip-and-stand pocket (D109), 136 px from the RedMob's span (`FirstMeetingPocketTest.forestCanopyTheFalseFungus`, acting `BURST`); thorn-vine: beat 3, retry 5.00 s (measured, hero hit, at most 6 s), pocket at x 1818, 9 px short of the tip's sweep, 326 px from the exploding root: the vine is seen swinging toward him and back (`FirstMeetingPocketTest.forestCanopyTheThornVine`, acting `SWING_LEFT`) |
| Optional | one coin (id 64, x 1944, y 104) at the top of a climb ([#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), the author's choice of 2026-12-11; the other two, ids 63 and 87, went to `forest-fork-den`): from the second branch (x 1664-1696, top y 176) over two more rotten logs (ids 5493, x 1752, top y 160; 5494, x 1840, top y 144), over the swinging vine, to a perch (x 1936-1968, top y 128), and down on its far side past a Bat (id 5495, x 1986-2066, y 192; on the near side waits the vine); 11.10 s entrance to exit by that way, 12.40 s from the slowest of 720 starts, 12.82 s with the assist, no charge (`ForestCanopyRoute`, `Forest2KnotRoomsTest`); no blind run of 100 takes it (`BlindRunnerTest`). A fallen log does not grow back (D26) (the Mushroom, map object 95, lay on this ascent until [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) moved it to the side room `forest-fork-den`: the author's decision of 2026-12-05, so that a player has a reason to go into the decoy rooms). Lore page 5 lay on a plank over the entrance until [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): it moved into `forest-roots-cave`, so that each page lies in one place (`ForestPagesOnceTest`). The plank (id 2006) stays: without it `Forest2TrapsTest.theMasteredRouteArrivesAtTheVine...` no longer sees the blind walker killed at the vine, and a ledge over the entrance is no harm. `Beats` and `Beat time` are unchanged (`Forest2TrapsTest`, `RoomReplayTest`) |
| D26 | the spent platform closes only the optional coin ascent (no healer ingredient is behind it any more, #856); the exit stays reachable |
| Hints | none |
| Status | D72 audit 2026-11-16: keep. Reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) for D105 (batch 4, 2026-11-20): Bat 65 (x 1760) left the room, so the false honey fungus has its pocket and the vine is beat 3 instead of 4; the vine's `phase` went from 0 to 2.77 s so its cheapest death is 5.93 s, inside D105's 6 s (it was 6.45 s); the mastered route was unchanged at 9.48 s and the room left the first-meeting list. Re-tuned for the 14x28 hero (#705, D166): the room grew 64 px (vine 1896 to 1946, root 2064 to 2128, stone 2224 to 2288, exit 2320 to 2384), the entrance moved from x 1344 to 1296, the vine hangs 4 px higher (floor 68 px under its anchor) with `phase` 0.6 s. Vine moved for [#717](https://github.com/jlogicgames/edgard_in_kimeria/issues/717) (the author, 2026-12-01): x 1946 to 1850 with its dirt block and snag, `period` 4.5 to 3.7 s, `phase` 0.6 to 0.2; its whole sweep is in view from the entrance, 3.85 s before the mastered hero reaches it (before, it first showed 2.35 s ahead); the blind walker's safe window is 1.00 s (1.30). Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the first platform of the optional ascent rose to y 240 (collision 76, y 256 before) and the one after the falling platform to y 176 (collision 78, y 192 before): with 76 raised a jump from it reached 78 and skipped the falling platform in 79 of 1,584 scripted jumps, now none; the times are unchanged. Card approved by the author 2026-11-29, after the build. Moved 16 px right with every object, tile and foreground piece when `forest-walls` was lengthened by 16 px ([#794](https://github.com/jlogicgames/edgard_in_kimeria/issues/794), D193): entrance 1296 to 1312, RedMob 1472 to 1488, fungus 1672 to 1688, vine 1850 to 1866, root 2128 to 2144, stone 2288 to 2304, exit 2384 to 2400; the room is the same 1184 px, the times are unchanged (8.20 s). Lore page 5 ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777); the author chose this room because `forest-roost` has no fair ledge): one plank (id 2006) and a page (id 2007) in the entrance corner; the foreground's `rise-reeds` moved from x -58 to -75 so that no piece covers the plank or the page (rule B); no other object, tile or time changes. | The stone starts at its lip, world y 48 under the dirt block, a 240 px drop with a flight of 0.73 s (D194, [#792](https://github.com/jlogicgames/edgard_in_kimeria/issues/792); it started at the room top, 288 px and 0.80 s); the times are unchanged. Mushroom moved out to `forest-fork-den` ([#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856), D205): `Beats`, `Beat time` and every other object, tile and time are unchanged (8.20 s). Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): the stone (id 129, x 2304) strikes ahead of a runner: its zone x 2178-2320 reaches from y 128 to the floor, so a jumper triggers it as well; after the exploding root the hero must stop, out of the blast and short of the shards. It falls from a rock at the room top (`Collisions` id 5497). A hero who runs blind passed 9 of 100 tries (`BlindRunnerTest`), 0 now. D271 jumps, [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974) (2026-12-12): a hurdle block (`Collisions` id 8550, x 1376-1408, top y 288, 32 x 16) 40 px past the start. The hero jumps it from the entrance floor, lands at x 1449 and jumps again at once onto the first branch (id 76) over the RedMob: 4 required jumps (the block, the branch, the false fungus, the exploding root) and a chain of 2 (block and branch, landing and take-off at one place) beside the RedMob. The RedMob's patrol shrank on its left side (`offNeg` 4 to 1: it walks x 1472-1504 instead of 1424-1504), because with the old range a hero landing at x 1449 met it in the air in 189 of 720 starts. The page plank's walk-off to the right now lands on the block (top y 288) as often as on the floor (`Forest2LorePagesTest`); the mastered and the coin routes of `ForestCanopyRoute` and `Forest2TrapsTest` jump the block first. Beats unchanged; no new element, so no first meeting. The room stays 1184 px: no lengthening was needed (8.57 s). Blind runner: 0 of 100 (limit 5, `BlindRunnerTest`). |
| Decisions | D271, D59, D63, D105, D109, D166, D167, D193, D194, D199, D205 |

### forest-sieve

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 10 of 14 (928 px, 1.45 screens, x 10176-11104: in the map's free stretch, listed after `forest-canopy` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | One jump with three answers: over a pit, past a vertical swarm in the air and short of a thorn root where a running jump lands; then root and beetle in one jump, a second pit and a last root. |
| Introduces | - |
| Develops | - |
| Combines | mosquito-swarm + proximity-thorn: the jump over the pit passes the swarm's column just past the lip, so it starts only while the swarm will be high, and it comes down in the root's zone, so a hero who runs on is on the root as it rises: go when the swarm says, stop where the root says, and the hop over the root must also clear the beetle waiting behind it |
| Repeats | beetle |
| Mastered route | 7.33 s from the entrance (`Forest2NewRoomsTest.sieveIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 12.02 s from any of them, and 7.73 to 12.42 s with the longer-warnings assist, the wait for the swarm included): walk to the pit, take off a step early while the swarm will be high, land short of the root, let it rise, jump it and the beetle at once, jump the second pit and the last root; far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the last root, about 5.5 s into the route; a hero who takes off with no look at the swarm passes 76 of 300 starts, one who runs on at the landing none (`Forest2NewRoomsTest.theSieveKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@10492, proximity-thorn@10544, beetle@10604, proximity-thorn@10832 |
| Beat time | 7.33 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside mosquito-swarm (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the swarm, the root and the beetle are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the swarm leaves a way under it open at every phase (checked at load), the beetle is outrun or jumped, and no pit is wider than 48 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the cloud climbing and sinking over the landing |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (card approved by the author 2026-12-11 as a draft; built and reviewed, measured with a scripted hero). Deviations from the draft: the swarm climbs and sinks 12 px past the pit's lip (x 316, y 176 to 240) and not over the pit at x 280, because the load check wants a floor under a swarm's whole sweep: the jump over the pit still has to pass its column; the beetle (x 396 to 428) waits behind the root and is jumped with it, instead of stepped back from: touched or stomped it bursts. A hero who ran blind passed 2 of 100 tries (`BlindRunnerTest`). Two trees (D162, ids 6163 to 6166). |
| Decisions | D72, D100, D105, D151, D167 |

- `Room` (id 6167, `leaves` 10), `RoomStart` (id 6168) (10184, 256), `RoomExit` (id 6169) x 11072-11088, y 256-304.
- Walls (ids 6154, 6155) x 10176-10192 and x 11088-11104; floors (ids 6156 to 6158) x 10176-10432, x 10480-10720 and x 10768-11104; the pits x 10432-10480 and x 10720-10768 (48 px). The start terrace (ids 8835 to 8837) is 48 px high at x 10192-10224 and steps down at x 10224 (y 272, 64 px wide) and x 10288 (y 288, 96 px wide) to the floor at x 10384, 48 px short of the first pit under the swarm (the review of #974: it stood alone at x 10192-10288 before, D220).
- `MosquitoSwarm` (id 6159) x 10492, y 192 in the map, `isVertical`, `offPos` 4 (y 176 to 240); `ThornRoot` (id 6160) x 10544, `zone` 64; `Beetle` (id 6161) x 10604, `offNeg` 2; `ThornRoot` (id 6162) x 10832, `zoneLeft` 64, `zoneRight` 88.

### forest-burrow

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 11 of 14 (1152 px, 1.8 screens, x 15808-16960: moved to the map's end behind `forest-fissure` and widened by 224 px after the pit for the jump rule, [D271](DECISIONS.md), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974); listed after `forest-sieve` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | bumps, a 16 px lead-in step (112 px wide) before the bank makes six steps in the ground (D272) |
| Purpose | A trap that asks for a jump where the jump is wrong: the beetle waits where a leap over the trip vine comes down. Trip it, step back, let both spend themselves; then a snail on a bank. |
| Introduces | - |
| Develops | - |
| Combines | deadfall + beetle: the vine is jumped in safety everywhere else, here the landing is on the beetle and it bursts at once, while the hero who trips the vine and runs on meets the log, so he trips it, steps back, and lets the log swing and the beetle burst |
| Repeats | snail, yellowmob |
| Mastered route | 13.08 s from the entrance (13.47 s with the 48 px steps, 14.22 s before the lead-in step of D272; `Forest2NewRoomsTest.burrowIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; 13.08 s from the slowest, and 13.92 s with the longer-warnings assist): trip the vine on foot, step back from the log, run at the beetle and step back once it has committed, hop the 16 px lead-in step (112 px wide, so no jump from the floor reaches the bank), jump on to the bank, hop the gob, cut the snail, jump the pit, jump on to the first of the two steps (16 px and 112 px wide) where the YellowMob walks, beat it and climb the second (32 px, #974); 10.98 s before the new stretch; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the YellowMob or the steps, about 12 s into the route (at the pit, about 8 s); a hero who jumps the vine from 4 to 36 px short of it and runs on passes none of 300 starts, one who trips it and runs on none (`Forest2NewRoomsTest.theBurrowKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | beetle@16066, deadfall@16088, snail@16358, yellowmob@16592 |
| Beat time | 13.08 (`Forest2NewRoomsTest`) |
| Jumps | 5 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside yellowmob (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the deadfall, the beetle and the snail are known |
| Optional | the decoy portal (`DecoyPortal`, x 16808-16840, y 192-240) on the right of the one-way ledge past the pit and the new stretch (id 6421, x 16752-16848, top y 240, 96 px; the portal stands beyond the reach of any jump over the pit); it takes a hero to the side room `forest-burrow-cave` (page 3, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). The hero who comes back stands at x 16878 on the floor, a walk of flat floor from the exit and the room is as it was |
| D26 | the exit is reachable: the log swings once, the beetle bursts once or is left behind, and the pit is 64 px wide |
| Hints | none (forest-2 has none, D33) |
| Landmark | the trip vine with the beetle behind it |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: everything stands 80 px nearer the entrance; the beetle stands at x 258 of the room and not 285, where the jumps of the last 36 px come down; a jump taken 45 px or more before the vine lands short of the beetle and passes about half the time (a probe, not pinned); the bank is 192 px and a 64 px pit follows it, because a blind runner passed 10 of 100 tries without the pit (limit 5) and passes 2 with it (`BlindRunnerTest`); the room is 80 px shorter. Two trees (D162); the deadfall's trunk (id 6425) has no crown. #974 (D271): the room stands at the map's end and 224 px of floor lie between the pit and the ledge of the portal, so that the way back (a walk from the portal's foot to the exit, `Forest2CavesTest`) stays on flat floor: a `YellowMob` (repeated, patrol 16 px to the right) and two steps (x 16640-16688 up to y 288, 16 px; x 16688-16736 up to y 272, 32 px), the hero's third and fourth required jumps, the last two in a row with the YellowMob within 96 px. A hero who runs blind passes 0 of 100 tries, before and after (`BlindRunnerTest`). |
| Decisions | D72, D88, D100, D105, D167 |

- `Room` (id 6430, `leaves` 10), `RoomStart` (id 6431) (15816, 256), `RoomExit` (id 6432) x 16928-16944, y 256-304.
- Floors x 15808-16224 and 16480-16960 at y 304, the lead-in step x 16224-16336 at y 288 (16 px, D272; 112 px wide since the review of #974), the bank x 16336-16416 at y 272 (80 px), the pit x 16416-16480; the two steps x 16576-16688 (up to y 288, 112 px wide) and x 16688-16736 (up to y 272); one-way platform (id 6421) x 16752-16848, y 240.
- `Deadfall` (id 6422) x 16088, y 221; `Beetle` (id 6423) x 16066, `offNeg` 1; `Snail` (id 6424) x 16358 on the bank, its gobs fly at y 265; `YellowMob` x 16592 on the first step (its top y 272 in the map), `offPos` 1: it walks x 16592-16656 of the step, so the hero lands on the step beside it.

### forest-burrow-cave

| Field | Value |
| --- | --- |
| Level | forest-2, side room of `forest-burrow` (960 px, x 14016-14976; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The snails' stair, a hard cave with a page ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): a stair of three ledges to climb by hops, a floor snail under it, one to meet on the way down and a page at the top of a second stair. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | snail, falling-stone, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **48.4 to 50.6 % of 2000 imprecise tries get out** on each of four seeds (the aim for this cave is about 50 %; `Forest2CavesTest` runs 1000 on each seed and holds 45 to 55 %). A try that lands a hop off its ledge is played on, as a player would be, and counted only if it gets out. The learned route, 9.57 s from the entrance (574 frames): hop to the first ledge (take-off at room x 70), to the second (181) and to the third (337), walk off the third ledge's end (x 472) and land on the floor behind the first snail (x 520, it faces left), hop over the second floor snail's gob (take-off at 596, on to the floor at 690, on the snail: a stomp), and clear the one-high rock step (x 784-816) from 774 on to the exit. The imprecise hero is the dens' one: started up to 1 s late, and each of the five take-offs moved by up to 12 frames (26 px). The windows are 93 px (the first hop), 57 and 54 px (the second and third, 92 px gaps) and over 90 px for the floor hops: a hero who lands a hop short falls to the floor in front of the first snail, and one who only walks on is shot by it. [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960): the third snail was moved from the page ledge to the floor (x 690), so that the escape is decided beyond the first screen again |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the monsters and stones are rebuilt. A try is 8 s to 10 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | lore page 3 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) on the sixth ledge (a `Collectable`, `page` 3, room x 864, map y 176, top y 160, 16 x 16; the SpawnPoints layer is drawn 16 px up): the learned route goes on from the third ledge over the fourth (a sword blow for its snail), the fifth and the sixth, takes the page, and drops off the sixth ledge to the exit; 8.33 s (500 frames). A death in the cave loses the page, carried out it is the hero's (D26, D199; `Forest2CavesTest`). **Open: two caves hold page 3.** `forest-1-hive` (id 1772) still holds page 3 until the pages move; the hive's is removed then ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), to be ticked when the renumbering lands) |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall, and no answer needs ammunition |
| Hints | none |
| Landmark | the stair of ledges climbing to the third, the snail under it |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own, not the guard cave's. Built frame: [burrow cave](references/soft-caves/built-burrow-cave.png) |
| Side of | forest-burrow |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Where the build departs from the draft: the ledges are 64 px wide (a static platform is whole 32 px segments), the gaps 92 px on the stair (the first build's 100 px let 60 % out once misses were played on), the far ledges at x 544-608 @176, 704-768 @240 and 832-896 @176; the second snail stands at 578 on the fourth ledge, the third on the floor at 690 (drafted 880: a gob that crosses the exit is refused at load, so a rock step of one tile, 32 x 16 at x 784, ends its line); two stones remain, over the first hop (x 168) and over the fifth ledge (x 720): the stone drafted over the fourth ledge struck the hero on his landing. The portal stands at x 11880 on the existing one-way ledge (id 6421), which grew from 64 to 96 px (x 11824-11920), so that no jump over the pit reaches it (`Forest2CavesTest`); the hero's way back stands at x 11950 |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-960, top y 304 | |
| ledges (`Platform`, 64 px) | x 112-176 @240, 260-324 @176, 408-472 @112, 544-608 @176, 704-768 @240, 832-896 @176 | one-way; 64 px apart in height |
| rock step | x 784-816, top y 288 | one tile high |
| `Snail` 1, 2, 3 | x 520 (floor), x 578 (fourth ledge), x 690 (floor) | |
| `FallingStone` | x 168 and x 720, map y 64 (the lip's top y 48), zones x 144-192 and x 704-752, y 208-240 | |
| `Collectable` (page 3) | x 864, map y 176 | the sixth ledge |
| `RoomExit` (portal) | x 928-944, y 256-304 | |

### forest-gate

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 12 of 14 (800 px, 1.25 screens, x 9376-10176: listed after `forest-burrow` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | ledges, a 16 px start step, the blocks and the 48 px terrace; the ground ends 32 px above where it began (D272) |
| Purpose | A way out that is not there until you open it: walk a short gauntlet of known dangers to a lever beside a bare wall, pull it, and watch the exit portal grow from the middle of its oval; then walk into it. |
| Introduces | lever-portal |
| Develops | - |
| Combines | - |
| Repeats | lever, redmob, leg-hold, falling-stone |
| Mastered route | 7.50 s from the entrance (the 16 px start step of D272 adds 0.10 s; #974: two blocks, 32 and 48 px, stand before the RedMob and are jumped one after the other, a third after the jaws, and a 48 px terrace carries the portal; 6.95 s before; `RoomReplayTest`, three identical attempts; no healer sends him back here since D243): beat the RedMob, stand short of the leg-hold until it snaps empty, walk over the shut jaws and stop short of the shards of the stone that strikes ahead until it has landed, pull the lever, walk the 96 px to the portal; 7.95 s from the slowest of 720 starts, 8.78 s with the longer-warnings assist (`Forest2KnotRoomsTest`); far under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is at the leg-hold, 4.28 s into the route (`RoomReplayTest`); a death or a restart closes the portal again and the lever stands unpulled, so a retry always pulls it again. Nothing lethal lies between the lever and the exit, so no death comes after the pull |
| Beats | redmob@9712, leg-hold@9872, falling-stone@10004, lever@10048 |
| Beat time | 7.50 (`RoomReplayTest`) |
| Jumps | 4 (`RoomReplayTest`) |
| Jump chain | 2 beside redmob (`RoomReplayTest`) |
| First meeting | none required: `lever-portal` is `harmless` (it kills nothing), and the lever is a known element. The lever stands calm all the same: the stone before it has fallen when the hero gets there and stays down, the leg-hold is 176 px short and nothing lies past it, and the portal is in the camera's view when it is pulled (the lever at x 10048, the portal at x 10152, the camera's right stop shows x 9536-10176) |
| Optional | none |
| D26 | the exit is reachable by pulling the lever, which can never be spoiled: the pull is one way (the lever stays down, the portal stays open until a death or a restart), nothing can fall on or block the lever, and a second pull does nothing |
| Hints | one zone message by the lever, EN first: "Use the lever to open the portal" (32 characters, shown from x 10024, past the column of the stone, so the words never lie over the falling stone; the formula of D97, a cue sentence is not needed because the lever is in view); forest-2 has no other hint, so this is the one exception and says why: a way out that is not drawn is the one thing a player cannot be expected to guess (D84) |
| Landmark | the portal that is not there, and then grows from a point |
| Status | new, approved by the author, [#852](https://github.com/jlogicgames/edgard_in_kimeria/issues/852) (2026-12-06): slot before `forest-canopy`, so the canopy stays the room before the boss (until #856 put `forest-fork` between them) and the pre-boss healer scene is untouched Knot, [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) (approved by the author 2026-12-11): a `FallingStone` with `ahead` (id 5492, x 10004) strikes the hero who runs on over the shut jaws, on the floor or in the air: its zone x 9868-10020 reaches from y 128 to the floor, it falls from the room top (a 24 px rock, `Collisions` id 5498, hides it). Between the jaws and its shards there is room to stand for one hero (`Forest2KnotRoomsTest`); the shut jaws never open under a foot, so a hero who stops on them is safe there too. The lever moved from x 10016 to 10048. The thorn root that stood at x 9520 was taken out (the author, 2026-12-11): with the stone the room had 1.39 s per beat. A hero who runs blind passed 1 of 100 tries (`BlindRunnerTest`), 0 now. |
| Decisions | D206, D72, D84, D105, D123 (amended), the new D-number of #852 |

Sketch (Y grows downward, floor top y 304; one character is 16 px, column 0 is x 9376; `@` the entrance, `r` the RedMob's patrol, `x` the leg-hold, `s` where the stone lands, `L` the lever, `E` the exit; the portal is drawn there only after the pull):

```
col   0         1         2         3         4         5
      01234567890123456789012345678901234567890123456789
y 288 |@                    r         x       s L     E  |
y 304 ==================================================
```

- `Room` (`leaves` 10), `RoomStart` (9408, 256), `RoomExit` (id 3594) x 10144-10160, y 256-304, on the floor against the right wall, with the property `dormant` = true.
- The map keeps the plain shape of the late rooms: a gapless floor, the two room walls, no pit (the pace comes from the four known dangers, not from a jump).
- `RedMob` at x 9712 (a short patrol; no cover block, since nothing in the room is met for the first time); `LegHold` x 9872; `FallingStone` x 10004 (`ahead`); the lever `Trigger` x 10048 whose `target` is the `RoomExit`; one `Hint` zone x 9920-10176 (the right 256 px).
- Tree (D162): a `Decor` trunk at x 9664 under a `crown-droop-fine` crown at x 9568 (208 x 160, centred on the trunk), kept left of the moon (screen x 432-512) at every camera of the room, because a crown over the moon lifts its body past the decor tier at the room's left camera (`validateContrast` measured 0.226 against the 0.200 limit there with the crown at x 9680; 0.160 at x 9568).

### forest-swing

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 13 of 14 (832 px, 1.3 screens, x 3648-4480: in the map's free stretch after `forest-fissure`, listed after `forest-gate` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | descent, a 48 px start terrace that steps down in three 16 px steps to the first threat (D272, D220) |
| Purpose | A platform that carries the hero into trouble: under the vine as it swings low, then to an islet as the hive rains. Walk against it, pass behind the vine, land on the islet's edge. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the platform's 7.68 s ride and the vine's 3.85 s swing keep step, so a hero carried along standing is always under the vine as it passes its low point and has to walk against the platform until it has swung away, and the hive over the islet keeps the same step, so a jump straight on comes down in the rain |
| Repeats | hanging-hive, proximity-thorn |
| Mastered route | 8.00 s from the entrance (8.35 s before #974, which took the leap off the islet at once) (`Forest2NewRoomsTest.swingIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 15.70 s from any of them, the wait for the platform included, the same with the longer-warnings assist): jump on the platform's near end as it sets off, walk against it, run through as the vine swings away, jump to the islet's edge, wait there for the calm and leap on at once, held to the far floor (the take-off stands within 32 px of the landing, so the two jumps are one chain beside the hive, D271), jump the last root; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the last root, about 7.5 s into the route; a hero who rides the platform standing passes none of 300 starts, one who jumps on through the rain none (`Forest2NewRoomsTest.theSwingKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | running-platform@3888, thorn-vine@4042, hanging-hive@4192, proximity-thorn@4360 |
| Beat time | 8.00 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside hanging-hive (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; all four are known |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the platform, the vine and the hive repeat for ever, and the platform comes back to the near bank |
| Hints | none (forest-2 has none, D33) |
| Landmark | the vine under its rock over the wide pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: the hive hangs from a snag, because a whole trunk there crosses the moon and fails the decor contrast; the floor after the islet is 128 px shorter, for a short finish. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two trees (D162). |
| Decisions | D72, D90, D105, D167 |

- `Room` (id 6448, `leaves` 10), `RoomStart` (id 6449) (3656, 256), `RoomExit` (id 6450) x 4448-4464, y 256-304.
- Floors x 3648-3872, 4160-4224 (the islet) and 4272-4480, all at y 304, with the start terrace stepping down 48 px in three 16 px steps (D272; `RoomStart` y 208): x 3664-3696 at y 256, x 3696-3760 at y 272 and x 3760-3824 at y 288, so the last step comes down 48 px short of where the running platform is boarded over the pit (the review of #974: it stood alone at x 3664-3760 before, D220); the vine's rock (id 6438) x 4016-4080, y 0-192.
- `Escalator` (id 6439) x 3888, y 272, 64 px wide, `offPos` 6 (its left edge runs to x 4080); `ThornVine` (id 6440) x 4042, y 204, `amplitude` 50, `period` 3.85, `phase` 3.44, `tether` 12; `HangingHive` (id 6441) x 4192, y 150, `period` 3.85, `phase` 3.68, `curtain` 1.6; `ThornRoot` (id 6442) x 4360, `zone` 88.

### forest-verge

| Field | Value |
| --- | --- |
| Level | forest-2, play order 3, room 14 of 14 (928 px, 1.45 screens, x 12032-12960: at the map's end, last in the `Rooms` list, which sets the play order; its `Checkpoint` ends the level) |
| Role | challenge |
| Shape | bumps, the entrance mound steps down again in 16 px, six steps in the ground (D272) |
| Purpose | One place to wait for a lance root, under a stone that strikes ahead and at the end of a swarm's line: draw the stone first, hop the swarm, wait, cross. Then a mob and a second stone past the last pit. |
| Introduces | - |
| Develops | - |
| Combines | clocked-column + falling-stone: the only floor to wait for the root on is where the stone falls, and the swarm crawls along all the floor before it, so the hero draws the stone from outside the swarm's line, hops the swarm into the place the stone has left free, and crosses in the root's calm |
| Repeats | mosquito-swarm, yellowmob |
| Mastered route | 10.67 s from the entrance (10.57 s before the step down of D272; `Forest2NewRoomsTest.vergeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes; at most 14.25 s from any of them, and 11.50 to 15.08 s with the longer-warnings assist, the waits for the swarm and the root included): up the two steps of the entrance (16 px, then 32 px, #974), step into the stone's zone and back, hop the swarm, cross in the calm, jump the pit, cut the mob, draw the second stone from the lip, jump the last pit; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the most expensive death is the second stone, about 8.8 s into the route; a hero who does not draw the first stone and runs on passes none of 300 starts, one who does not hop the swarm none, one with no look at the root 76, one who does not draw the second stone none (`Forest2NewRoomsTest.theVergeKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | mosquito-swarm@12204, falling-stone@12308, clocked-column@12328, yellowmob@12632, falling-stone@12818 |
| Beat time | 10.67 (`Forest2NewRoomsTest`) |
| Jumps | 4 (`Forest2NewRoomsTest`) |
| Jump chain | 2 beside mosquito-swarm (`Forest2NewRoomsTest`) |
| First meeting | none required: nothing is introduced; all four are known |
| Optional | the decoy portal (`DecoyPortal`, x 12864-12896, y 192-240) on a new one-way ledge (x 12848-12912, top y 240) at the end of the room, after its last stone and before the Checkpoint (x 12928), reached by one jump from the floor; it takes a hero to the side room `forest-verge-den` (a coin, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). The hero who comes back stands at x 12940 on the floor by the Checkpoint and the room is as it was |
| D26 | the exit is reachable: both stones fall once and stay down, the swarm and the root repeat for ever, and no pit is wider than 64 px |
| Hints | none (forest-2 has none, D33) |
| Landmark | the two rocks with a stone under each, over the first wait and over the last pit |
| Status | new, [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) (draft card approved by the author 2026-12-11; built, measured with a scripted hero). Deviations from the draft: the lance root stands 20 px past the stone and not 62, so there is one place to wait and no safe floor between; its clock (2.8 s, a jet of 1.2 s) keeps step with the swarm's 5.6 s; the swarm crawls nearer the stone; the last floor is 240 px shorter. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). #974 (D271): two steps in the entrance stretch, before the swarm and the first stone, the hero's third and fourth required jumps (the pits give the first two), the last two in a row with the swarm (x 12204, within 96 px of the second step) beside them; the room stays 928 px and nothing in the swarm's, the stone's or the root's ground moved. One tree (D162) and a snag: a crown in the middle of the room crosses the moon and fails the decor contrast. |
| Decisions | D72, D105, D151, D167, D229, D243 |

- `Room` (id 6468, `leaves` 10), `RoomStart` (id 6469) (12040, 256); in `SpawnPoints` the level's end, a `Checkpoint` (id 6464) x 12928-12944, y 256-304.
- Floors x 12032-12384, 12544-12720 and 12784-12960 at y 304, the two entrance steps (x 12096-12128 up to y 288, 16 px, and x 12128-12160 up to y 272, 32 px, then x 12160-12176 down to y 288 again, D272) and the step x 12448-12544 at y 288; the pits x 12384-12448 and 12720-12784 (64 px); the stones' rocks (ids 6457, 6458) x 12288-12352 and 12800-12864, y 0-100.
- `MosquitoSwarm` (id 6459) x 12204, y 286, `offPos` 4.375; `FallingStone` (`ahead`, id 6460) x 12308, its zone x 12188-12324; `LanceRoot` (id 6461) x 12328, `period` 2.8, `jet` 1.2; `YellowMob` (id 6462) x 12632, `offPos` 1; `FallingStone` (`ahead`, id 6463) x 12818, its zone x 12698-12834.

## forest-3 (play order 4)

The wolf rooms with the side rooms of the last two, the first rooms of [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) and, until [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) moved them to `forest-4` (D262), the healer and the boss: [D243](DECISIONS.md#d243-forest-3-opens-with-the-wolf-rooms-953-2026-12-11-details-d219-amends-d206). Object ids, x and play of the wolf rooms and the boss's are those they had in
`forest-2`.

### forest-verge-den

| Field | Value |
| --- | --- |
| Level | forest-2, side room of `forest-verge` (960 px, x 12960-13920; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The jaws, a hell den with a coin ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): five rows of leg-holds the hero must jump, between three swarms and two roots he must wait out, and two stones he must draw. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | leg-hold, mosquito-swarm, clocked-column, falling-stone, coin |
| Mastered route | the escape, measured, not a time budget (D173): **12.2 to 13.8 % of 2000 imprecise tries get out** on each of four seeds (the aim for this den is about 15 %; `Forest2CavesTest` runs 1000 on each seed and holds 11 to 17 %). The learned route, 21.35 s from the entrance (1281 frames): jump the first hold from room x 92, wait for the first swarm to rise and jump the second from 241 onto the near ledge, wait for the second swarm, step into the first stone's zone and back and wait until it has fallen (D194), wait for the root to be calm and jump the third pair from 444, the fourth from 623, draw the second stone, wait for the third swarm and the second root, and jump the last pair from 845. The imprecise hero is the dens' one: started up to 1 s late, and every timed action (five take-offs and seven waits that end on something he sees) moved by up to 12 frames (26 px). The take-off windows are 36, 36, 54, 54 and 27 px (the holds come in pairs 20 px apart, the last 12); a hero who jumps every hold on the run is caught. **The route is over D105's 20 s and the author allows it (2026-12-11): "a cave is allowed over 20 s"** ([DECISIONS.md](DECISIONS.md#d230-three-forest-coins-in-four-lie-in-the-hell-dens-2026-12-11-amends-d219)); its time is waiting: the swarms' rise (25 px/s over 72 px) and the roots' calm (1.6 s of 2.8 s) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and everything is rebuilt. A try is up to 21 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | one coin ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), the eighth of the Forest, [D230](DECISIONS.md#d230-three-forest-coins-in-four-lie-in-the-hell-dens-2026-12-11-amends-d219); a `Collectable`, room x 760, map y 240, top y 224, 16 x 16; the SpawnPoints layer is drawn 16 px up) on the far ledge (x 736-800 @240): the learned route hops up onto it from the floor at room x 740 while the second stone is being drawn, takes the coin and steps down. A death gives a coin back, carried out it counts (`Forest2CavesTest`) |
| D26 | nothing one-shot closes the way out: the swarms and roots repeat for ever, both stones fall once and stay down, and the portal back is on the floor against the right wall |
| Hints | none |
| Landmark | the jaws, pair after pair of open leg-holds |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [verge den](references/soft-caves/built-verge-den.png) |
| Side of | forest-verge |
| Status | built 2026-12-11 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Where the build departs from the draft: the first build had one hold at 150, 290, 500, 690 and 850 and let 54 % of imprecise tries out, so the holds come in pairs (centres 290, 500 and 690, 20 px apart; 885, 12 apart; the first, at 172, 12 apart too); the swarms are at 225, 425 and 840 (drafted 225, 425, 768: a swarm over the far ledge touches it), the roots at 455 and 800 (period 2.8 s, jet 1.2 s), the stones at 555 and 872 (drafted 555, 890; both "ahead", zones x 435-571 and 752-888), the ledges are 64 px wide, the near one at x 320-384 @240 is empty. The portal stands at the end of `forest-verge` (the author, 2026-12-11), after its last beat and before the Checkpoint (x 12928): a new one-way ledge x 12848-12912 @240 (64 x 16) with the portal at x 12864-12896, y 192-240; the hero's way back stands at x 12940 on the floor by the Checkpoint. No running jump from the room's start, or right from the way-back spot, reaches it (`Forest2CavesTest`). The den lies first on the map and the burrow cave 96 px after it, so that the den's last objects clear the burrow's return portal |
| Decisions | D3, D26, D45, D71, D167, D173, D194, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-960, top y 304 | |
| ledges (`Platform`, 64 px) | x 320-384 @240 (empty), 736-800 @240 (the coin) | one-way |
| `LegHold` | x 172 and pairs at 290, 500, 690 (20 apart) and 885 (12 apart) | 32 x 16 objects, their open jaws 24 x 6 |
| `MosquitoSwarm` | x 225 (starts low), 425 (starts high), 840 (starts low); vertical, 72 px of travel | |
| `LanceRoot` | x 455 and x 800, `period` 2.8, `jet` 1.2 | |
| `FallingStone` | x 555 and x 872, `ahead`, map y 64 (the lip's top y 48), zones x 435-571 and x 752-888 | |
| `Collectable` (coin) | x 760, map y 240 | the far ledge |
| `RoomExit` (portal) | x 928-944, y 256-304 | |

### forest-nest

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 1 of 17 (1152 px, 1.8 screens, x 0-1152): the first room of the level |
| Role | variation |
| Shape | bumps, six steps and two pits: a pit and two logs before the magpie, a log after the snail |
| Jumps | 6 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside magpie (`Forest3NewRoomsTest`) |
| Purpose | Meet the magpie, which throws at where a running hero will be: stop for its cone at a pit, and stop for it again where a snail shoots along the floor. |
| Introduces | magpie |
| Develops | - |
| Combines | magpie + snail: the stop the cone asks for is on the line of the gob, and the gob hopped at a run carries him on into the cone, so he stands, and hops where he stands |
| Repeats | proximity-thorn |
| Mastered route | 15.62 s from the entrance (was 12.63 s before #975; slowest start 15.62 s (18.12 s with the longer-warnings assist)) (`Forest3NewRoomsTest.nestIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, and 14.72 s with the longer-warnings assist): run, stop when the shadow shows short of the pit, jump the pit in the calm, stop for the next cone, jump the thorn root, stop, jump the second pit, stop on the far side for the cone over the snail's line and hop the gob there, strike the snail, stop twice more for the cone on the way to the exit |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the cone of the second knot falls about 9 s into the route; a hero who does not stop for the first cone dies at every start (0 of 300), so does one who jumps the pit at a run from any of 12 places, one who hops the gob at a run and one who stops with no hop (`Forest3NewRoomsTest.theNestKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | magpie@350, proximity-thorn@518, magpie@890, snail@896 |
| Beat time | 15.62 (`Forest3NewRoomsTest`) |
| First meeting | magpie: beat 1, pocket at x 64, the entrance, beyond the 224 px it sees: it plays with its cone and does not notice him (`FirstMeetingPocketTest.forestNestTheMagpie`, acting `PLAY`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a magpie throws at a moving hero only, at most once in 2.4 s, and a cone is gone when it bursts; the pits are 48 px; the snail can be killed or passed in its reload |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the bird tossing its cone on the bough of a dead tree |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bird stands at x 332 and the second over the snail (x 872 and 884), where their cones fall on a runner; the room is 1040 px instead of 1200, the cut being an empty walk after the snail. A step 16 px high (x 928-976) stops the snail's gob before the exit, which the load check asks for. The cone's shadow is the falling stone's dark one (the author, D245). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 164) and the two snags of the boughs; the right half takes no crown, an accepted gap: from x 470 on every crown shape stands before the moon at some camera or covers a bird. #975 (D271, D272): the room grows 112 px (1040 to 1152) and its first stretch is a pit and logs between the entrance and the magpie, then three hops in a row after the snail (a log, a pit, a log) beside the magpie and the snail: 6 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D167, D220, D221, D228, D240, D271, D272 |

- `Room` (id 7015, `leaves` 10), `RoomStart` (id 7016) (8, 256), `RoomExit` (id 7017) x 1008-1024, y 256-304.
- Floors (ids 7002, 7003, 7004, 7006) x 0-352, x 400-640, x 688-928 and x 976-1040, top y 304; the step (id 7005) x 928-976, top y 288; walls (ids 7000, 7001).
- `Magpie` (ids 7007, 7009) x 332 and x 872, y 136 in the map (top y 120, the floor 160 px under its feet), `trunk=left` on the snags (ids 7011, 7012) x 300 and x 840; `ThornRoot` (id 7008) x 510; `Snail` (id 7010) x 884.

### forest-glade

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 2 of 17 (1056 px, 1.65 screens, x 3424-4480: 224 px longer on the left for #975 (D271); 832 px, x 3648-4480 before; where it stood in `forest-2` until [D243](DECISIONS.md#d243-forest-3-opens-with-the-wolf-rooms-953-2026-12-11-details-d219-amends-d206)) |
| Role | variation |
| Shape | ledges |
| Purpose | Walk into the room over a leg-hold and a log, then meet the wolf from a branch it cannot reach: jump a thorn root, hop on to a fallen trunk that hides you from the wolf, step out on the one-way branch, watch it notice you, sprint up, stand back and bay, then step off, dodge its bite and strike it; then a knot: a second thorn root stands in the reach of the wolf's lunge, and a stone that strikes ahead lands where the jump over it comes down. |
| Introduces | wolf |
| Develops | - |
| Combines | - |
| Repeats | leg-hold, proximity-thorn, falling-stone |
| Mastered route | 10.82 s from the entrance (`RoomReplayTest`, three identical attempts; `ForestGladeTest` asserts it, 10.75 s with the assist; from 1200 start moments 10.62 to 16.42 s, with the assist 10.55 to 16.35 s, `Forest3WolfRoomsTest.gladeIsPassedFromEveryStart`; 9.50 s before the leg-hold and the log): jump the leg-hold, jump the log, jump the thorn root, jump on to the trunk, wait on the branch until the wolf bays, step off the branch's end, stop in the air as it leaps, strike it with the sword while it recovers (with the assist it does not leap: strike as its lunge comes), run to the foot of the second thorn root, stand until the stone has burst, jump the root, walk to the exit; no ammunition; 9.13 s on every collection return (the wolf stays gone with its body, D101, pinned in `RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the most expensive deaths on the mastered pace come after the wolf: the second thorn root at 8.60 s for a hero who walks straight into it (`ForestGladeTest.aHeroWhoWalksStraightIntoTheSecondThornRootAfterTheWolfIsHit`), the stone a moment later for one who jumps the root at a run from any of eight places (0 of 300 starts pass, `Forest3WolfRoomsTest.theGladeKillsAHeroWhoLeavesOutAnyAnswer`; with the longer-warnings assist the stone falls behind that runner and all pass), the whole room replayed. A hero who runs past the live wolf without waiting for the bay still passes from 81 of 300 starts (`Forest3WolfRoomsTest.theGladeKillsAHeroWhoLeavesOutAnyAnswer`). D105's 6 s limit is for a first meeting that is not among the first two beats: the wolf is beat 3, a first meeting that is not among the first two beats, and a death at it replays 5.85 s (5.72 to 5.95 s over a hop off the branch), under the 6 s; 8.60 s is under the 15 s at which D105 asks for a split. A hop off the end of the branch in front of the wolf is bitten at 5.72 to 5.95 s (hops at x 3930 to 3960, `ForestGladeTest.aHeroWhoHopsDownInFrontOfTheWolfIsBittenWithinSixSeconds`). A walk forward without the dodge, without the assist ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)): of 41 pauses of 0 to 4 s on the branch 37 are bitten and 4 get out past the live wolf (16 and 25 with the assist), none stomps it; of the 40 longer pauses, up to the 8 s cap of the sweep, 35 are bitten and 5 get out (23 and 17 with the assist); of 121 start moments without a pause 80 are bitten and 41 get out (44 and 77 with the assist); every walk on within 0.9 s of the bay is bitten (`ForestGladeTest`). The leg-hold at the soonest 0.48 s (a hero who walks straight on; it stands 45 to 61 px from the entrance and shuts on one who does not jump it); the leg-hold or the log left unjumped, a hasty stake jump and a missing second jump kill every one of 300 starts (`Forest3WolfRoomsTest.theGladeKillsAHeroWhoLeavesOutAnyAnswer`). **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** a jump clears the lunge when taken 0 to 0.22 s (muzzle) or 0 to 0.30 s (71 px) after the commit (to 0.44 and 0.55 s before); running does not escape, with the assist either; with the assist a swing kills it when pressed 0 to 0.30 s (muzzle) or 0.08 to 0.38 s (71 px) after the commit. |
| Jumps | 5 (`Forest3WolfRoomsTest`) |
| Jump chain | 3 beside proximity-thorn (`Forest3WolfRoomsTest`) |
| Beats | leg-hold@3512, proximity-thorn@3776, wolf@4144, proximity-thorn@4288, falling-stone@4360 |
| Beat time | 10.82 (`RoomReplayTest`) |
| First meeting | wolf: beat 3, retry 5.95 s, pocket at x 3976, standing on the one-way branch (top y 240, 64 px above the wolf's floor), which does not cut its sight as the trunk's face does: it notices him, sprints up, stands back and bays, gives up and trots on its patrol, and he is never committed to or leapt at while he stands or jumps on the branch (a hero more than 24 px up is out of its reach). The leg-hold (x 3512) and the thorn root (x 3776-3792) lie before it, the root is 192 px from the wolf's span (x 3984-4192), 184 px from the pocket (`FirstMeetingPocketTest.forestGladeTheWolf`, raised pocket at y 240, acting `BAY`) |
| Optional | none |
| D26 | the exit is always reachable: the wolf can never hold a place. It bays for at most 1.5 s of holding still, gives up and does not notice that hero again until he has been out of its sight for 1.0 s. The answers on its floor (a jump over the lunge, a swing while it recovers or as it lunges, a stomp while it recovers, running with the assist; D165) work and the trunk top and the branch are refuges for a hero who stays on them. The wolf never commits to a hero from x 4264 on, and the exit (x 4448) stands there. The first root (x 3776) is off the wolf's floor because the trunk stands between them, the second (x 4288) lies past the floor it commits to and inside its lunge, which ends at x 4373 (`ForestGladeTest.theSecondThornRootStandsInsideItsLungeFromTheRangeEnd`), so the wolf is killed first. The stone falls once and is gone. Both roots stay up in their own columns and are jumped (`ForestGladeTest`) |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the fallen trunk with its branch over the wolf's run, and the wolf baying past its end |
| Status | Reworked for D271 and D272 ([#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), 2026-12-12): the room grew 224 px to the left (entrance x 3424) over free map, with a leg-hold at x 3512 and a log at x 3664 before the old route, which stands where it was (every x of the wolf, roots, trunk, branch and stone is unchanged); the two crowned trees moved 224 px left (trunks x 3544 and 3824, crowns x 3448 and 3752) because at the new first cameras the tree at x 4048 stood in front of the moon and read over the decor limit (D76, `check_contrast.py`); 3 jumps with a chain of 2 before, 5 and 3 now, measured with scripted heroes, not played. Made harder for `forest-3` ([#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954), 2026-12-11, [FOREST_PLAN.md](FOREST_PLAN.md)): the second root moved from x 4376 into the lunge, a stone that strikes ahead hangs behind it; a hero who runs blind passes 0 of 100 (12 before, `BlindRunnerTest`); measured with scripted heroes, not yet played. The canopy over the exit went (D113), the crowned tree moved from x 4320 to x 4048, under a round crown (D162). Re-tuned for the 14x28 hero afterwards (#705, D166: lunge 182 px, thorn zones 80, the second root 16 px farther; scripted checks only). new, [#331](https://github.com/jlogicgames/edgard_in_kimeria/issues/331) (card approved by the author 2026-11-21: a new room, fourth in forest-2, the stomp from the branch as the mastered answer, the wall jump as the third beat, replaced on 2026-11-21 by a second thorn root after D116 removed the wall jump, #545 #546). D84 check: one screen and a third; the wolf is in view from the branch, the danger is what the wolf card draws (the breath line, the crouch), the waiting places (the branch, the trunk top) are obvious, nothing hides the wolf from a hero on the branch. Built and tested with a scripted hero (`ForestGladeTest`: the route, the walk forward, the jumping perch, the hop bite, the root, a jump from every commit gap with and without the assist, a runner with and without it, a swing, the refuges and the reach, a wait for the give-up). The mastered answer became the dodge and the sword on 2026-11-28 (D165); played by the author 2026-11-28 in the web build: much better, fair and audible, kept as it is ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)); the bare soil under the exit found in that play is fixed. The rule that the wolf never rests off its floor came after that build and was not played by the author; desktop was checked only by the agent's scripted harness. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the trunk is 64 px high and the branch flush with it; the wolf's sight rose to 80 px and, bayed, it leaps once the hero's feet are within 30 px of its floor; scripted checks first, then played by the author 2026-12-01 (all eleven rooms, no change asked, [#721](https://github.com/jlogicgames/edgard_in_kimeria/issues/721)). Card approved by the author 2026-11-29, after the build. The same day the author asked for the wolf's leap at a hero climbing back on to the branch, lost with the 64 px height: the trunk moved from x 3920 to 3856, the branch grew to x 3888-4016, the first root moved to x 3776 and the entrance to x 3648, so that the root's load check holds; the author played this layout 2026-12-01 and asked for nothing (#721) |
| Decisions | D72, D100, D105, D115, D158, D165, D166, D167 |

Sketch (Y grows downward, floor top y 304, trunk and branch tops y 240; one character is 16 px, column 0 is x 3648; the sky above y 256 is empty):

```
col   0         1         2         3         4         5
      0123456789012345678901234567890123456789012345678901
y 80  |                                           ####     |
y 96  |                                           #oo#     |
y 240 |            TT========                          E|
y 256 |            TT                                  E|
y 272 |            TT                                  E|
y 288 |@      ^    TT      <ww       <ww     ^         E|
y 304 ====================================================
```

- `RoomStart` (id 195) (3648, 256; 3680 before D167): the hero's body x 3665-3679, 48 px outside the wolf's sense box (x 3727-4447).
- `ThornRoot` (id 192) x 3776 (3808 before D167), y 296 in the map (the SpawnPoints layer is drawn 16 px up: top y 280, standing on the floor line), `zoneLeft` 88 (64 until D166: a walker at 129 px/s passed it unhurt; 80 with the first re-tune, 0.01 s of margin), `zoneRight` 64, as far as the trunk's face.
- Left wall `Wall` (id 186) x 3648-3664; floor (id 187) x 3648-4480, y 304-368 (one gapless block, the wolf's range must have none under it).
- Trunk (untyped solid, id 188) x 3856-3888, y 240-304 (x 3920-3952, y 272-304 before D167): its right face cuts the wolf's sight at the eye height of 16 px and the lunge stops against it; its top is a refuge 64 px up, out of the sight band's reach on the left, so a hero on it is not seen.
- One-way `Platform` branch (id 189, no skin: it is not a branch-climb beat) x 3888-4016 (3952-4016 before D167), y 240: flush with the trunk top, so the hero walks out on to it; a hero who jumps under it lands on it, and one climbing back from the floor past its end is leapt at. A platform is not a solid for sight, so a hero on it is seen from the wolf's floor.
- `Wolf` (id 193) x 4144, y 296 in the map (48x24: top y 280, floor line y 304), `offNeg` 10, `offPos` 0: its body trots x 3984-4144, the minimum range of 160 px (a load check); sight x 3727-4447 and 80 px high (48 before D167), its lunge box at the range end x 4184-4263.
- Second `ThornRoot` (id 197) x 4288 (4376 until #954), y 296 in the map, `zoneLeft` 88, `zoneRight` 64: its column lies inside the wolf's longest lunge (which ends at x 4373) and 96 px from its span (x 3984-4192); its trigger zone (x 4200-4368) begins on the floor the wolf commits to (up to x 4264).
- `FallingStone` (id 8931) x 4360, y 116 in the map (its lip under the rock at y 100), `ahead`, zone x 4244-4376, y 128-304: it lands where the jump over the root comes down, for a hero who does not stop. The rock is a `Wall` (id 8932) x 4336-4400, y 0-100.
- `Decor` trees under their crowns: x 3768 (ids 1289, 1290) and x 4048 (ids 1291, 1292).
- Right wall `Wall` (id 191) x 4464-4480, y 0-304; `RoomExit` (id 196) x 4448-4464, y 256-304, on the floor against the wall: 16 px wide so it lies outside the wolf's sense box (x 3727-4447). `Room` (id 194), `leaves` 10.

### forest-perch

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 3 of 17 (1216 px, 1.9 screens, x 21632-22848) |
| Role | combination |
| Shape | climb, one-way platforms and falling supports up and over the thorn roots; the room is not a flat walk |
| Jumps | 7 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside proximity-thorn (`Forest3NewRoomsTest`) |
| Purpose | The cone asks for a stop where only a rotten log bears him: send the magpie to throw at the edge, then run over the log and jump the pit while it reloads; the same again, with a bat in the way of the jump. |
| Introduces | - |
| Develops | - |
| Combines | magpie + crumble-support: the cone asks him to stand, and where he would stand the last 32 px before the pit are a rotten log that does not bear him, so the cone has to be spent from the firm ground before it; magpie + bat-enemy: from the islet the same must be done in the reload and as the bat is up off the edge |
| Repeats | proximity-thorn |
| Mastered route | 12.15 s from the entrance (was 9.00 s before #975; slowest start 13.98 s (15.23 s with the longer-warnings assist)) (`Forest3NewRoomsTest.perchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 10.83 s from any of them, and 10.25 to 12.08 s with the longer-warnings assist, the wait for the bat included): to the edge, a step back as the bird aims, so that the cone falls behind him, over the log and a jump to the islet, the same there as the bat is high, jump the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the thorn root is about 7 s into the route. A hero who runs on without spending the cone dies at every start (0 of 300), so does one who stops for it on the log, one who does not spend it on the islet, and one who clears either pit at one jump with the cone not spent; one who does all that with no look at the bat passes 112 (`Forest3NewRoomsTest.thePerchKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | crumble-support@21952, magpie@22108, bat-enemy@22168, crumble-support@22192, proximity-thorn@22424, proximity-thorn@22560 |
| Beat time | 12.15 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the magpie was met in `forest-nest` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a log that fell stays fallen when the healer sends him back (secured), and each pit, 96 px and 80 px, is one full jump then (`Forest3NewRoomsTest.thePerchIsPassedWithItsLogsGone`); the bird throws at a moving hero only, the bat can be cut down |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the islet under the magpie's dead tree |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the pits are 96 px and 80 px, not 192, with one 32 px log at each near lip instead of two in the middle, because a log that fell stays fallen on a collection return and the way to the healer must not close (D26); the bat flies at the islet's far lip (x 528, y 240-288), not over the second pit. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Trees (D162) at x 1348 and x 2036, the bough's snag between them. #975 (D271, D272): moved to x 21632 (the map's free stretch, 1216 px wide, was 976) so that nothing right of it moves; a second thorn root at x 22552 and three one-way platforms (x 22664 to 22760) end the room as a climb: 7 jumps, a chain of 3 beside the second root. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D220, D221, D228, D240, D271, D272 |

- `Room` (id 7033, `leaves` 10), `RoomStart` (id 7034) (1208, 256), `RoomExit` (id 7035) x 2144-2160, y 256-304.
- Floors (ids 7020, 7021, 7022) x 1200-1504, x 1600-1744 and x 1824-2176, top y 304; walls (ids 7018, 7019).
- `FallingPlatform` (`skin=log`, ids 7024, 7025) x 1504 and x 1744, top y 304; `Magpie` (id 7023) x 1660, `trunk=right` on the snag (id 7028) x 1708; `Bat` (id 7026) x 1728, y 240-288; `ThornRoot` (id 7027) x 1984.

### forest-burr

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 4 of 17 (1064 px, 1.7 screens, x 4480-5544) |
| Role | variation |
| Shape | tunnel, a stepped entrance and a low mouth: the hedgehog tunnel with a pit, a log, a step and a second pit in front of the hedgehog |
| Jumps | 5 (`Forest3NewRoomsTest`) |
| Jump chain | 4 beside hedgehog (`Forest3NewRoomsTest`) |
| Purpose | Meet the hedgehog from a step, then strike one at the mouth of a tunnel whose floor there fills with spores: wait outside until it is soft and the air clear; stop at the far mouth for a stone with another hedgehog past it. |
| Introduces | hedgehog |
| Develops | - |
| Combines | puffball + hedgehog: the only place the sword reaches the hedgehog in the tunnel is in the spores, so the wait for it to unroll is done short of them; falling-stone + hedgehog: the stone at the far mouth asks for a stop and the hedgehog past it, rolled up by then, closes the run under it and the place to strike |
| Repeats | yellowmob |
| Mastered route | 13.62 s from the entrance (was 12.30 s before #975; slowest start 18.08 s (19.90 s with the longer-warnings assist)) (`Forest3NewRoomsTest.burrIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.28 s from any of them, and 13.55 to 18.63 s with the longer-warnings assist, the waits for the hedgehog and the spores included): over the step, strike the first hedgehog soft, wait short of the puffball, strike the second as it unrolls with the spores gone, run the tunnel, stop short of the shards, jump the third, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the YellowMob is about 11 s into the route. A hero who runs on into the tunnel dies at every start (0 of 300), so does one who waits for the hedgehog in the spores, and one who does not stop at the far mouth, on foot or at a jump (`Forest3NewRoomsTest.theBurrKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | hedgehog@4872, puffball@5020, hedgehog@5049, falling-stone@5256, hedgehog@5288, yellowmob@5444 |
| Beat time | 13.62 (`Forest3NewRoomsTest`) |
| First meeting | hedgehog: beat 1, pocket at x 4720, on the step (top y 272), out of its reach: it hears him, rolls up and unrolls below, and stays where it stands (`FirstMeetingPocketTest.forestBurrTheHedgehog`, raised pocket at y 272, acting `ROLLED`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle and can be struck or jumped, the spores clear for 0.9 s or more in every 2.5 s, the stone lands once and is spent |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the tunnel with the puffball at its mouth |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the tunnel's hedgehog stands at its near mouth beside the puffball (x 517 and 492), not in its middle, because there the spores could be waited out apart from it; a third hedgehog (x 756) stands past the stone, because a stone alone at the mouth asks for a stop and nothing contradicts it; the step is 32 px high, not 48, because no floor decor stays in its contrast tier on a floor at y 256. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 4860); the right half takes none, an accepted gap: from x 4884 on every crown shape stands before the moon at some camera or over the rock, which carries the stretch. #975 (D271, D272): 40 px wider (1024 to 1064): a pit (x 4536 to 4584), a log (x 4608), the step now 40 px wide and a second pit (x 4720 to 4768) put four hops in a row beside the first hedgehog, then the log under the far mouth; no leg-hold (the first hedgehog keeps 96 px clear, D105). Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D113, D167, D220, D221, D228, D229, D241, D271, D272 |

- `Room` (id 7051, `leaves` 10), `RoomStart` (id 7052) (4488, 256), `RoomExit` (id 7053) x 5472-5488, y 256-304.
- Floors (ids 7038, 7040) x 4480-4640 and x 4720-5504, top y 304; the step (id 7039) x 4640-4720, top y 272; the rock over the tunnel (id 7041) x 4992-5184, y 0-256, down from the room's top; the stone's rock (id 7042) x 5184-5248, y 0-100; walls (ids 7036, 7037).
- `Hedgehog` (id 7043) x 4820, `offNeg` 1, `offPos` 1; `Puffball` (id 7044) x 4972, `period` 2.5, `cloud` 0.8; `Hedgehog` (ids 7045, 7047) x 4997 and x 5236, standing; `FallingStone` (`ahead`, id 7046) x 5208, its zone x 5090-5226; `YellowMob` (id 7048) x 5380, `offNeg` 2, `offPos` 2.

### forest-ridge

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 5 of 17 (1224 px, 1.9 screens, x 5592-6816: 360 px longer on the left for #975 (D271); 864 px, x 5952-6816 before; where it stood in `forest-2` until D243) |
| Role | variation |
| Shape | flat |
| Purpose | A hurdle row (a log, a leg-hold, a log), then the wolf on a route: jump a thorn root, jump up to a one-way ledge and watch the wolf come down its two mounds, leaping a trench and a step, notice you, sprint up, stand back and bay; step off, dodge its bite and strike it; cross the mounds, the tuft and a second thorn root in the wolf's reach (the magpie that stood over them is gone, D271). |
| Introduces | ingredient |
| Develops | wolf |
| Combines | - |
| Repeats | leg-hold, proximity-thorn |
| Mastered route | 10.02 s from the entrance (`RoomReplayTest`, three identical attempts; `ForestRidgeTest` asserts it, 9.52 s with the assist; from 1200 start moments 10.02 to 15.33 s, with the assist 9.52 to 14.85 s, `Forest3WolfRoomsTest.ridgeIsPassedFromEveryStart`; 9.65 s before the hurdle row, with the magpie): jump the log, the leg-hold and the second log in a row, jump the thorn root, jump on to the ledge, wait there until the wolf bays, step off its far end, stop in the air as it leaps, strike it with the sword while it recovers (with the assist it does not leap: strike as its lunge comes), jump up the first mound and out of the trench, jump the tuft and the second root, walk to the exit; no ammunition; 8.95 s on every collection return (the wolf stays gone, D101, pinned in `RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: a hurdle left unjumped is a death at once (0 of 300 pass, each of the three, `Forest3WolfRoomsTest.theRidgeKillsAHeroWhoLeavesOutAnyAnswer`); walking into the second thorn root after the mastered route started at once is a death at 9.58 s (the tuft 8.68 s, the first root 3.55 s; `ForestRidgeTest.aHeroWhoMissesAThornJumpIsHitAtTheCardsTimes`); on the slowest start moment the route itself runs 15.33 s (14.85 s with the assist), so a death at the end replays about the 15 s at which D105 asks for a split, and the exit is under the 20 s limit. **The magpie is gone (D271):** it stopped a careless runner here; a blind runner still passes 0 of 100 with and without it (`BlindRunnerTest`), but a scripted hero who runs past the live wolf and stops at nothing passes from 103 of 300 starts (`Forest3WolfRoomsTest.theRidgeKillsAHeroWhoLeavesOutAnyAnswer`, phase-sensitive to the wolf's rhythm). The wolf alone, as the card measured it with the magpie taken away, at the old entrance: a walk forward without the dodge, without the assist: of 41 pauses of 0 to 4 s on the ledge 22 are bitten and 19 get out (3 bitten with the assist); of 121 start moments without a pause 92 are bitten and 29 get out (30 bitten with it); all 610 walks on 0 to 0.9 s after the bay are bitten (none with it); none stomps it outside its recovery. The sweeps at the new entrance are pinned in `ForestRidgeTest`. **Since [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (accepted by the author, 2026-11-30):** with the assist leaving the ledge is no longer always safe. |
| Jumps | 7 (`Forest3WolfRoomsTest`) |
| Jump chain | 3 beside proximity-thorn (`Forest3WolfRoomsTest`) |
| Beats | leg-hold@5770, proximity-thorn@6080, wolf@6520, proximity-thorn@6608 |
| Beat time | 10.02 (`RoomReplayTest`) |
| First meeting | wolf: beat 3, pocket at x 6208, standing on the one-way ledge (top y 240, 64 px above the wolf's lower floor, 48 px above its mounds): from there the wolf is seen leaping its route, noticing him, coming down, standing back and baying, and it neither commits nor starts a move at a hero who stays on the ledge, standing or jumping (`FirstMeetingPocketTest.forestRidgeTheWolfLeaps`, `ForestRidgeTest.aHeroWhoJumpsOnTheLedgeAndLandsBackOnItIsNeverBitten`); the first thorn root is 112 px from the pocket, the leg-hold 438 px |
| Optional | the Bat ingredient (id 94, x 6200, y 148-164) high over the one-way ledge: a jump straight up from the ledge's middle takes it, no jump from the floor reaches it (`RoomReplayTest.theBatIsOutOfReachOfEveryJumpFromTheRidgesFloor`), and the route only stands on the ledge for the wolf. Moved here from `forest-walls` by D243, so that the elixir can be gathered whole from `forest-3`; its place until `forest-4` is built, [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) |
| D26 | the Bat stays reachable from the ledge, whatever the wolf does; the exit is always reachable: nothing in the room is one-shot, the wolf gives up after at most 1.5 s of holding still at its bay, the mastered answer needs no ammunition, and a retry rebuilds everything calm; the leg-hold and the logs stand in the first 330 px, far from the wolf's floor |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the two mounds with the trench between them, and the wolf leaping down them toward the ledge |
| Status | Reworked for D271 and D272 ([#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), 2026-12-12): the room grew 360 px to the left (entrance x 5600) over free map with a hurdle row (a two-tile log x 5648-5680, a leg-hold x 5770, a two-tile log x 5888-5920; the boxes are the drawn logs, on the 16 px grid, after the review of PR 996); the wolf, its route, the ledge, the mounds and the thorns stand where they were, and the magpie left, the crowned tree moved from x 6168 to x 5860 (crown x 5756) to stay off the moon at the new first cameras (D76), and a second tree stands at x 6712 (a round crown, mirrored) so that the last camera still lights a crown (`WindRoomsTest`; no other place within 6256-6700 passes D76); 4 jumps with a chain of 2 before, 7 and 3 now (shape flat: logs and a trap only, nothing over 16 px); measured with scripted heroes, not played. Made harder for `forest-3` ([#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954), 2026-12-11, [FOREST_PLAN.md](FOREST_PLAN.md)): the magpie over the mounds and the last two thorns; the wolf, its route and the thorns stand where they did; a hero who runs blind passes 0 of 100 (4 before, `BlindRunnerTest`); measured with scripted heroes, not yet played. Re-tuned for the 14x28 hero afterwards (#705, D166): lunge 182 px; the ledge 32 px right, the lower leg 16 px shorter, the first mound 48 px long, the roots' zones widened; the tuft and the second root now lie 96 px apart, so D105 counts them as one beat; checked with scripted heroes only, not played. new, [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525) (card and the develop approved by the author 2026-11-28: one new room for the route leap, the reactions on every wolf). Built and tested with a scripted hero. A mound is no refuge: a hero who stays on one is leapt to and bitten (`ForestRidgeTest.aHeroWhoStopsOnAMoundIsReachedAndBitten`). Reworked on 2026-11-28 so that a walk forward meets the wolf ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)): the ledge, the mounds, the route, the entrance and the thorns moved, and the mastered answer is the dodge and the sword. Then played by the author 2026-11-28 in the web build: much better, fair and audible, kept as it is ([D165](DECISIONS.md#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28)); long waits on the ledge being mostly safe is accepted, and the remark that beating it with a jump is still not hard is noted with no change asked. The rule that the wolf never rests off its floor came after that build and was not played by the author; desktop was checked only by the agent's scripted harness. Passages 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), D167): the ledge rose to y 240; the wolf's sight rose to 80 px and, bayed, it leaps once the hero's feet are within 30 px of its floor; scripted checks first, then played by the author 2026-12-01 (all eleven rooms, no change asked, [#721](https://github.com/jlogicgames/edgard_in_kimeria/issues/721)). Card approved by the author 2026-11-29, after the build. The bite count of a walk on without a pause (88 of 121) accepted by the author the same day. Entrance 7 px left and the first root's left zone 88 px (#719, the author's decision of 2026-12-01); measured with scripted heroes. The tuft stays where it is although a hero who clears the trench with a jump taken at the mound's face can pass over it, and the wolf's re-strike after the assisted lunge stays at 3.07 s (the author, 2026-12-04, [#718](https://github.com/jlogicgames/edgard_in_kimeria/issues/718)). |
| Decisions | D243, D72, D100, D105, D115, D158, D165, D166, D167 |

Sketch (Y grows downward, floor top y 304, mound tops and the ledge as listed below; one character is 16 px, column 0 is x 5952; `m` the magpie on its bough, `@` the entrance, `^` a thorn, `w` the wolf's start, `#` a mound, `=` the ledge (top y 240), `B` the Bat, `E` the exit):

```
col   0         1         2         3         4         5
      012345678901234567890123456789012345678901234567890123
y 160 |               B                                    |
y 128 |                                 m  |                |
y 240 |              ====                                  |
y 256 |                                                    |
y 272 |                                   w                E|
y 288 |@       ^                   ###  ###     ^      ^   E|
y 304 ======================================================
```

- `Room` (id 1044, `leaves` none), `RoomStart` (id 1045) (5600, 256; 5961 before #975, 5968 before #719), `RoomExit` (id 1046) x 6784-6800, y 256-304, on the floor against the right wall: past the wolf's sight from its right mound.
- Left wall `Wall` (id 1034) x 5592-5608; floor (id 1035) x 5592-6816, y 304-368, gapless (x 5952-6816 before #975; the hurdle row of the Status row lies on the added 360 px, which the sketch above leaves out); right wall (id 1039) x 6800-6816, y 0-304.
- Mounds (untyped solids, ids 1036, 1037) x 6400-6448 and 6480-6528, y 288-304: the trench between them is 32 px wide.
- One-way ledge `Platform` (id 1038) x 6176-6240, y 240 (272 before D167): in the wolf's sight band from its lower floor, more than its lunge box above it. It ends 64 px short of the lower floor leg (x 6304), so a hero stepping off lands in front of the bayed wolf (D165; D158 had it at x 6224-6288, y 256).
- `Wolf` (id 1041) a polyline at x 6520, y 304 in the map (floor line y 288), points `0,0 -40,0 -72,0 -120,0 -120,16 -216,16`: three legs, x 6304-6400 on the floor, 6400-6448 and 6480-6520 on the mounds; drawn from the right, so it starts on the right mound facing left. Its load checks (`Wolf.routeProblem`) pass: the entrance outside its sight, the exit 1 px past it.
- `Magpie` (id 8933) x 6480, y 136 in the map (top y 120), `trunk=right` on the crownless `Decor` snag (id 8934) x 6528, y 104-304: it sees 224 px either way, from the lower floor (x 6272) to the second root (x 6720).
- `ThornRoot` (id 1040) x 6080, `zoneLeft` 88 (the zone starts at x 5992, where the entrance body ends; the entrance moved 7 px left for it, [#719](https://github.com/jlogicgames/edgard_in_kimeria/issues/719)), `zoneRight` 64, and (id 1043) x 6720, `zoneLeft` 144, `zoneRight` 64, y 296 in the map; `ThornTuft` (id 1042) x 6608, y 304 in the map, `zone` 80. The second root's long zone reaches back over the tuft so that it is already rising when a hero comes down from any take-off at the tuft: with a shorter one a hero who jumped the tuft and not the root walked past before it rose. A hero who clears the trench with a jump taken at the mound's face can pass over the tuft.

### forest-quill

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 6 of 17 (1072 px, 1.7 screens, x 22912-23984: in the map's free stretch, listed after `forest-ridge` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | rise, a thorn root, then four steps of 48 px up to a deck 192 px over the floor (the first step 16 px wide, x 832-848, so that no stick stands on it, D177) |
| Jumps | 6 (`Forest3NewRoomsTest`) |
| Jump chain | 4 beside hedgehog (`Forest3NewRoomsTest`) |
| Purpose | A rolled hedgehog cannot be run through and the swarm over it cannot be jumped: wait and strike it soft; the second time a beetle stands before it, to be drawn from the bank first. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm hangs at the height of every jump over the spines, so neither over nor through is open and he waits; beetle + hedgehog: the place to wait for the hedgehog is the beetle's, which bursts on the one who stands, so it is drawn off the bank and left to burst before the wait |
| Mastered route | 13.32 s from the entrance (was 11.08 s before #975; slowest start 13.33 s (14.17 s with the longer-warnings assist)) (`Forest3NewRoomsTest.quillIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 11.10 s from any of them, and 11.92 to 11.93 s with the longer-warnings assist): wait short of the hedgehog until it unrolls, strike it, up on the bank, step off it so that the beetle commits, back up, then strike the second hedgehog as it unrolls |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is struck about 9 s into the route. A hero who jumps over the first dies at every start from all ten places tried (0 of 300), and over the second from nine of ten (6 of 300 from the tenth); one who jumps off the bank past the beetle dies at every start (`Forest3NewRoomsTest.theQuillKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | proximity-thorn@23120, hedgehog@23244, mosquito-swarm@23254, beetle@23564, hedgehog@23644, mosquito-swarm@23645 |
| Beat time | 13.32 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced; the hedgehog was met in `forest-burr` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a hedgehog is soft in every cycle, the swarms hang above a hero on the floor, the beetle bursts once; nothing else closes the way |
| Hints | none (forest-3 has none, D33; new monsters are met in play, D100) |
| Landmark | the cloud of mosquitoes over the ball of spines |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the swarms fly lines of 20 px at y 222, not 120 px at y 236, so that no moment and no place lets a jump over; the second hedgehog stands 130 px from the bank (x 722), in the beetle's reach, and the room is 912 px instead of 1150, the cut being an empty walk. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162, x 12852); none from x 13012 on, an accepted gap: every crown shape there stands before the moon at some camera. #975 (D271, D272): moved to x 22912 (1072 px wide, was 912); a thorn root early and four 48 px steps up to the deck, the second hedgehog and swarm beside them: 6 jumps, a chain of 4. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D151, D220, D221, D228, D241, D271, D272 |

- `Room` (id 7066, `leaves` 10), `RoomStart` (id 7067) (12616, 256), `RoomExit` (id 7068) x 13488-13504, y 256-304.
- Floors (ids 7056, 7058) x 12608-13056 and x 13200-13520, top y 304; the bank (id 7057) x 13056-13200, top y 272; walls (ids 7054, 7055).
- `Hedgehog` (ids 7060, 7062) x 12938 and x 13330, standing; `MosquitoSwarm` (ids 7059, 7063) x 12926 and x 13318, top y 222, `offPos` 1.25; `Beetle` (id 7061) x 13248, `offNeg` 1.5, `offPos` 3.

### forest-tumble

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 7 of 17 (1024 px, 1.6 screens, x 13568-14592: at the map's end, listed after `forest-quill` in the `Rooms` list, which sets the play order) |
| Role | variation |
| Shape | bumps, the entrance bank, the first trunk's hill reached by a stair of four treads (the third one 16 px wide, so that no stick stands on it, D177), the second trunk's bump (15 steps in the ground, map-checked: at least 6) |
| Jumps | 7 (`Forest3TrunkARoomsTest`) |
| Jump chain | 3 beside rolling-trunk (`Forest3TrunkARoomsTest`) |
| Purpose | Meet the rolling trunk: cross its line, go back and let it roll over the hollow you stand in; the second time a bat owns the way into the hollow and out of it. |
| Introduces | rolling-trunk |
| Develops | - |
| Combines | rolling-trunk + bat-enemy: the second hollow is the only place the trunk misses, and the bat flies down to its lip, so the trunk may be sent only when the bat will be high as he drops in |
| Repeats | proximity-thorn |
| Mastered route | 15.82 s from the entrance (`Forest3TrunkARoomsTest.tumbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.60 s from any of them, and 16.23 to 19.02 s with the longer-warnings assist, the waits for the bat included): jump the first hollow, cross the line, go back and stand in it, out when the trunk has passed and on up the stair in two hops (out of the hollow, onto the second tread, onto the hill), off the cliff and over the thorn root below it; into the second hollow and out of it under the high bat, cross the second line when the bat will be high, back into the hollow, out, over the second bump; under the 20 s of D19. The 7 jumps counted include one repeat of a climb the route makes twice (the same hollow is left twice); 6 are distinct places, still over the level's 5 (review of PR 996, #975). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides from neither the first trunk nor the second dies at every start (0 of 300), and so does one who does not look at the bat (`Forest3TrunkARoomsTest.theTumbleKillsAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`Forest3TrunkARoomsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | rolling-trunk@14000, proximity-thorn@14128, bat-enemy@14240, rolling-trunk@14470 |
| Beat time | 15.82 (`Forest3TrunkARoomsTest`) |
| First meeting | rolling-trunk: beat 1, pocket at x 13744, the hollow itself (floor y 352): he sets the trunk off at its line, and it rolls over him and breaks (`FirstMeetingPocketTest.forestTumbleTheTrunk`) |
| Optional | the tumble cave's decoy portal on the ledges over the entrance (#960); no coin and no page on the route |
| D26 | the exit is reachable: each trunk rolls once and is gone, a hollow can be jumped out of, and the bat never stops |
| Hints | none (forest-3 has none, D33) |
| Landmark | the trunk rolling over the hero's head |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1024 px instead of 1350 and the bat flies 70 px (y 220 to 290), not 120, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 1 of 100 tries (`BlindRunnerTest`). One crowned tree, x 14072 (a drooping crown, mirrored: more leaf boxes than the broad one it replaced, for the wind floors, #975). The thorn root stands behind the first hill, not on it: a tree may stand only on the floor (`DecorTest`), and the wide top the thorn root needs left no place for one. The entrance bank and the first trunk's bump are 80 px high with a sheer right side, a bank and a hill (D244): a hero cannot get back onto them |
| Decisions | D26, D71, D72, D105, D219, D221, D228 |

- `Room` (id 7272, `leaves` 10), `RoomStart` (id 7273) (13576, 176), `RoomExit` (id 7274) x 14560-14576, y 256-304.
- Floors (ids 7254-7265): the bank x 13568-13648 top y 224, x 13648-13728 and x 13760-13888 top y 304, the first hollow x 13728-13760 (floor y 352), the hill's steps (ids 8290-8293) x 13888-13952 top y 288 to 240, its top x 13952-14016 y 224, x 14016-14224 top y 304, the second hollow x 14224-14256, x 14256-14432 top y 304, the second bump x 14432-14528 top y 288 and 272, x 14528-14592 top y 304; walls (ids 7266, 7267).
- `RollingTrunk` (id 7268) x 13960, line x 13824; `ThornRoot` (id 7269) x 14120, top y 280; `Bat` (id 7270) x 14232, top y 220, `offPos` 4.375, vertical; `RollingTrunk` (id 7271) x 14456, line x 14320.

### forest-tumble-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-tumble` (1280 px, x 26880-28160; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The gap, a simple cave with a page ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two gaps in the floor crossed on rotten logs that give way, an islet in each where the hero stops while a stone falls, and a bat over the logs. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | crumble-support, falling-stone, bat-enemy, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **68.35 to 69.4 % of 2000 imprecise tries get out** on each of four seeds (the aim is 70 %, met within D277's band of 2 points; `Forest3CavesTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that falls or is hit ends there; no hop is "missed and played on" here, a hop either lands on a log or the hero falls. The learned route is 19.1 s from the entrance (1148 frames, three waits for a bat in them): to the floor's end and wait for the first bat to be low (it is crossed 64 frames after the take-off), run the logs (take-offs at body-centre x 112, 190 and 256 for the first, second and the islet; steer to the near half of each log), stop on the islet's near end (x 298) while its stone falls (the stone is drawn first, the hero waits for it to be spent), then the three hops of the second half of the gap (340, 404 and 468), a walk over the floor, the second gap in the same way (692, 770 and 846), a stop on its islet while the second stone falls and the last bat is low, and three hops over its logs to the floor (950 or 956, 1012, 1084). The imprecise hero is the dens' one: started up to 1 s late, and each of the 17 timed actions (twelve take-offs, five waits) moved by up to 12 frames (26 px). A log is 32 px wide and gives way 0.5 s after it is landed on, so a late take-off walks him off its end: what costs the tries is the late hop, and the bat that is low there |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the logs, the bats and the stones are rebuilt. A try is up to about 21 s (a start up to 1 s late and the waits; a cave may run over 20 s, the author, 2026-12-11, D230). After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | lore page 4 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) on the high log of the second gap (a `Collectable`, `page` 4, room x 1024, map y 192, top y 176; the SpawnPoints layer is drawn 16 px up): from the islet's near end the hero hops up onto the log (take-off 950, landing 1026, 64 px up), takes the page and drops over the last log to the floor; 19.8 s (1190 frames). The first gap's high log (x 408) is empty. A death in the cave loses the page, carried out it is the hero's (D26, D199; `Forest3CavesTest`). **Open: two caves hold page 4** (`forest-2`'s page 4, id 1767, stays until the pages move; [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) tracks it) |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall, a fallen log never carries him, and no answer needs ammunition. A hero who falls dies at the room's Deadline and begins again at the entrance |
| Hints | none |
| Landmark | the gap with the logs hanging over it |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. A rotten log moves nothing the roof rule reads: the rule takes its resting top as the surface (`PlatformReachTest.test_a_rotten_log_binds_the_rock_at_its_resting_top`). Built frame: [tumble cave](references/soft-caves/built-tumble-cave.png) |
| Side of | forest-tumble |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. As drafted: the floor, two islets, ten logs, three bats, two "ahead" stones, the page. The portal does not stand where `forest-tumble` has room for it on the ground: every stretch of its floor lies within 96 px of a rolling trunk's whole roll, a thorn root or the bat, and the way back must stand clear of them (`check_tiled_links.py`, `check_decoys`). It stands on the upper of two stacked one-way ledges over the entrance (x 13584-13648 @152 and x 13600-13728 @80, 72 px apart), the way back on the upper one at x 13690: a hero who comes back stands above the entrance, out of every trunk's roll. No running jump from the entrance ledge and no jump over the first hollow enters it (`Forest3CavesTest`) |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-128, 512-704 and 1136-1280, top y 304 | between them two gaps with the Deadline under them |
| islets | x 288-352 and x 880-960, top y 272 | solid |
| rotten logs (`FallingPlatform`, `skin` log, 32 x 16) | x 168 @288, 232 @280, 392 @288, 456 @288 and 408 @208; 736 @288, 808 @280, 992 @288, 1064 @288 and 1016 @208 | the high ones (@208) are the optional stops |
| `Bat` (vertical) | x 216, 440 and 1048, map y 240, `offNeg` 2, `offPos` 2 | the three are in step; the third hangs 8 px right of the draft, clear of the high log (`tools/check_contrast.py` cannot vouch for a bat over a rotten log). **No slack:** its 16 px column (x 1048-1064) touches the high log (1016-1048) and the low log (1064-1096) exactly at their edges, and the gap between those logs is as wide as the bat; the gate passes only because its bounds are strict. Move the bat or either log by 1 px and `validateContrast` fails on the `FallingPlatform`: re-measure then |
| `FallingStone` ("ahead") | x 312 and x 912, lip top y 48, zones x 200-336 and 800-936, y 128-304 | the stone lands on the islet's far half; the near end is safe |
| `Collectable` (page 4) | x 1024, map y 192 | on the high log of the second gap |
| `RoomExit` (portal) | x 1248-1264, y 256-304 | |
| `DecoyPortal` (in `forest-tumble`) | x 13608-13640, y 32-80 | on the upper ledge; the ledges are `Platform`s at x 13584 @152 (64 px) and x 13600 @80 (128 px) |

### forest-ruts-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-ruts` (1280 px, x 28256-29536; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The spore run, a simple cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): four bats bobbing over the floor out of step and two puffballs between them; can you hold your hand? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bat-enemy, puffball |
| Mastered route | the escape, measured, not a time budget (D173): **65.8 to 68.2 % of 2000 imprecise tries get out** on each of four seeds (the aim is 65 %; the mean of the four seeds is 66.6 %, inside D277's band of 2 points, though the seed 31337 alone is 68.2 %; `Forest3CavesTest` runs 1000 on each seed and holds the mean within 3 points of the aim). A try that is hit ends there. The learned route is 12.8 s from the entrance (770 frames, four waits for a bat in them): to a bat's column and wait there until it has risen out of the way, run under it, jump the puffball's cloud at x 260 and again at 828 (a running jump from 28 px before the cloud clears it by half its apex, whatever the puffball's breath), and on to the exit. The imprecise hero is the dens' one: started up to 1 s late, and each of the 6 timed actions (four waits, two take-offs) moved by up to 12 frames (26 px). What costs the tries is the late wait under a bat (the bat is low again within about half a second of rising clear: its box top ranges from 244 to 249 down to 288, the head of a standing hero is at 276 and the bat's body (its box top plus 15) is clear of it above 261) and the late take-off at a puffball (a hop begun after the hero is over the cloud's edge, which breathes 0.9 s in 2.5 s). Nothing is "missed and played on" here: a hit ends the try |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the bats and the puffballs are rebuilt (a puffball restarts at its authored phase). A try is about 14 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 1056-1120 @240 is empty (it is a way over the last bat, and a place to stand, nothing more). In `forest-ruts` the cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges over the entrance (x 14608-14672 @152 and x 14608-14736 @80), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the four bats bobbing over the floor, the puffballs on it |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [ruts cave](references/soft-caves/built-ruts-cave.png) |
| Side of | forest-ruts |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. As drafted: a full-width floor, four vertical bats, two puffballs (period 2.5 s, cloud 0.9 s, the second a half period behind the first) and the empty ledge. The bats' ranges differ (box top 244 to 249, bottom 288) so that they are out of step and each rises 12 to 17 px above the clear line (261), the width of the windows that set the share. The portal stands on the upper of two stacked one-way ledges over the entrance of `forest-ruts` (x 14608-14672 @152 and x 14608-14736 @80, 72 px apart, clear of the room's wall; the bank is 72 px under the first), the way back on the upper one at x 14672, out of every trunk's roll (`check_tiled_links.py`, `check_decoys`: a way back must stand 96 px clear of every lethal reach). Two hops up from the entrance bank take him in; no running jump from the bank and no jump from the floor does (`Forest3CavesTest`) |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| `Bat` (vertical) | x 180 y 248 (`offPos` 2.5), x 400 y 247 (2.5625), x 760 y 249 (2.4375), x 960 y 244 (2.75); `offNeg` 0 | out of step; box top at its highest 244 to 249, 288 at its lowest |
| `Puffball` | x 290 and x 860, floor, 16 x 16; `period` 2.5, `cloud` 0.9, `phase` 0 and 1.25 | the second is half a period behind the first |
| one-way ledge | x 1056-1120 @ 240 | empty |
| `DecoyPortal` (in `forest-ruts`) | x 14608-14640, y 32-80 | on the upper ledge; the ledges are `Platform`s at x 14608 @152 (64 px) and x 14608 @80 (128 px) |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |

### forest-thicket-cave

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-thicket` (1280 px, x 29632-30912; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The briar run, a hard cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two pairs of brambles face each other across a stretch of floor with a swarm bobbing over it, and a stone that falls ahead of him after each pair; over or under? |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | bramble, mosquito-swarm, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): **39.45 to 41.45 % of 2000 imprecise tries get out** on each of four seeds, mean 40.3 % (the aim is 40 %, met within D277's band of 2 points; `Forest3CavesTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that is hit ends there. The learned route is about 21 s from the entrance (about 1250 frames, with its waits; a cave may run over 20 s, the author, 2026-12-11, D230): to the first root, wait there until the first arm has just withdrawn, hop its pillar and arm in one jump (take-off at body-centre x 140), stand in the gap (x 269) until the swarm is near its top and go under it, wait at the second arm (x 337) until it has withdrawn and hop its arm and root (337), stand still while the stone that its far side wakes falls, and the same again: the third arm (take-off 714), the gap (845), the second swarm, the fourth arm (913), the second stone, and out. Every place where he waits stands at least 16 px clear of an arm's tip and of a swarm's column on both sides, so that a hero who stops a few pixels off is still safe. The imprecise hero is the dens' one: started up to 1 s late, and each of the 12 timed actions (four waits for an arm, four take-offs, two waits for a swarm, two for a stone) moved by up to 12 frames (26 px). What costs the tries is the late go under a swarm: it bobs between y 251 and 284 (box top), is clear of his head only above 258, so it is high enough for about half a second of each bob, and the walk under its 22 px column takes 0.3 s |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the arms, the swarms and the stones are rebuilt (an arm restarts at its authored phase). A try is up to about 23 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 608-704 @240 is empty, clear of every swarm and stone (the draft's x 840-920 lay under the second swarm, which does not fly through a ledge: the map gate forbids it). In `forest-thicket` the cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 19728-19792 @232, x 19728-19824 @160 and x 19728-19856 @88), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the four pillars with a bramble at the foot of each, a swarm in each gap |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. Built frame: [thicket cave](references/soft-caves/built-thicket-cave.png) |
| Side of | forest-thicket |
| Status | built 2026-12-12 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: a bramble must be rooted in a solid face over its band (`Bramble.placementProblem`), so each stands against a 16 x 32 px pillar the hero hops, and the roots moved to tile columns (x 192, 368, 768 and 944, arms of 48 px, the shortest the bramble allows, not 200, 400, 780 and 980 of 64 px: the pairs are spread so that every waiting place is 16 px clear of each arm and swarm); the swarms hang at x 292 and 868 and bob between y 251 and 284 (the draft's y 200-290 reached the floor, which the map gate forbids); the pairs' phases are 0 and 1.6 s, 0.8 and 2.4 s, so no two arms are out together. The portal stands on the top of three stacked one-way ledges over the entrance of `forest-thicket` (x 19728-19792 @232, x 19728-19824 @160 and x 19728-19856 @88, 72 px apart, clear of the room's wall), the way back on the top one at x 19800 (`check_decoys`: 96 px clear of every lethal reach). Three hops up from the start floor take him in; no running jump from it does (`Forest3CavesTest`) |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D230, D260, D261 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| pillars (solid, 16 x 32) | x 176, 416, 752 and 992, top y 272 | the roots' faces |
| `Bramble` | x 192 (root left), x 368 (root right), x 768 (root left), x 944 (root right); reach 48, `period` 3.25, `hold` 0.9, `phase` 0, 1.6, 0.8 and 2.4 | each rooted at a pillar's face |
| `MosquitoSwarm` (vertical) | x 292 and x 868, box top 251 to 284 | between the arms of a pair |
| `FallingStone` (ahead) | x 500 (zone x 388-524) and x 1100 (zone x 988-1124), lip y 48 | wakes when he comes within its zone |
| one-way ledge | x 608-704 @ 240 | empty |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |

### forest-copse

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 8 of 17 (1920 px, 3 screens, x 6816-8736: where it stood in `forest-2` until D243; its side room `forest-copse-den` is appended after it at x 8736-10016 and is not in the linear list) |
| Role | combination |
| Shape | pits, one pit and then the second root and the 16 px step with no flat floor between them |
| Jumps | 5 (`Forest3CopseForkRoomsTest`) |
| Jump chain | 3 beside spider (`Forest3CopseForkRoomsTest`) |
| Purpose | A long walk through the late Forest that combines two things the player already knows: a lance of root that sinks on a clock, with a flying beetle patrolling over the place where he must wait for it. Along the way a snail, a wolf, a low swarm, a spider, a pit, a thorn root and a 16 px step under the decoy's ledge; then a stone that strikes ahead falls where he would wait for the second burl, with a leg-hold trap right after it, before the exit. Two portals stand near the end; one is the exit, violet, the other, red with a red halo, is a choice that leads to a side room and is never on the route. |
| Introduces | - |
| Develops | - |
| Combines | flying-beetle + clocked-column: the first burl's waiting place lies within the flying beetle's hearing, so the wait the column asks for is the wait the beetle punishes, and the one-way platform over the burl's foot (the nook, x 7200-7264) is the shelter: the hero must wait there and cross in the burl's calm, neither answer alone is enough; falling-stone + clocked-column: the place to wait for the second burl is the column of the stone that strikes ahead, so he first stops short of the shards and only then goes up to the burl |
| Repeats | proximity-thorn, mosquito-swarm, falling-stone, snail, wolf, spider, leg-hold, decoy-portal, fireball-refill |
| Mastered route | 17.25 s from the entrance, 1.57 s per beat (`RoomReplayTest`, three identical attempts; `Forest3CopseForkRoomsTest.copseIsPassedFromEveryStart`: 1200 start moments one frame apart, every one passes, in 15.17 to 19.42 s, and in 16.08 to 19.65 s with the longer-warnings assist; `ForestCopseTest` asserts that it never touches the decoy): jump the first thorn root, walk into the nook under the one-way platform and wait there until the first burl's calm has time to cross, cross while the beetle's dive points at where he stood, jump the snail's gob, answer the wolf (the sword, or a bounce off the snail that carries him over its lunge), wait short of the rising swarm until it is high and walk under it, strike the spider with the sword, jump the pit and the second thorn root, hop the step under the decoy's ledge, stop short of the shards of the stone that strikes ahead, wait short of the second burl's calm and cross it, jump the leg-hold, walk to the exit; no ammunition; 15.23 s on every collection return (the monsters gone with their bodies, D101, pinned in `RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: a death at the leg-hold, the last beat (128 px before the exit), replays about 16 s (measured once, not pinned: the mastered route without its last jump is caught 16.28 s from the entrance), over the 15 s at which D105 asks for a split. **This is the author's decision, not a slip (approved 2026-12-06):** the room is three screens long by order ([#853](https://github.com/jlogicgames/edgard_in_kimeria/issues/853)), and 1880 px of floor is 14.6 s of walking by itself, so no honest three-screen room stays under 15 s. Argued exemption, what it carries: D105's 15 s guards a learner from a long replay; the room has no new element, its beats are all known, and the author asked for the length so that the decoy is met after a real walk. What is lost: a late death costs 16 s. No checkpoint, by the author's decision. A hero who does not stop for the stone dies at every start (0 of 300, `Forest3CopseForkRoomsTest.theCopseKillsAHeroWhoRunsIntoTheShards`) |
| Beats | proximity-thorn@6990, flying-beetle@7152, clocked-column@7260, snail@7500, wolf@7600, mosquito-swarm@7880, spider@8000, proximity-thorn@8200, falling-stone@8496, clocked-column@8540, leg-hold@8576 |
| Beat time | 17.25 (`RoomReplayTest`) |
| First meeting | none: nothing is new here; the decoy portal is first met in `forest-1-guard` and adds no beat (D205) |
| Optional | the fireball charge (`FireballRefill`, id 3037, a prize only, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) on the floor at x 7376-7392, on the way between the burl at x 7260 (100 px from its foot) and the snail at x 7500 (124 px, inside the snail's sight of 227 px, which the hero crosses anyway: it adds no beat, no pocket to keep and no lethal object within 96 px); picked up it is rolled back by a death in the room and kept once secured, as it was in the den (`RoomTest`); the decoy portal (`DecoyPortal`) at x 8392-8424, on a one-way ledge at top y 208 (x 8312-8440), 80 px above the step, reached by one jump from the step and not from the floor; it stands 280 px short of the real exit (x 8704). It takes a hero to `forest-copse-den`. The room has no other optional route |
| D26 | the exit is always reachable: nothing in the room is one-shot except the stone's fall, and the pit is 48 px wide; no answer needs ammunition; the waits are on a clock, the decoy is off the floor route and a death in the side room never changes the long room |
| Hints | none (forest-3 has none, D33; the red colour and its halo are the side-room portal's at-rest cue, D71 and D205) |
| Landmark | the second portal, red with its halo, on its ledge, before the violet exit |
| Status | built 2026-12-06 ([#855](https://github.com/jlogicgames/edgard_in_kimeria/issues/855)); the card was approved by the author before the build, except the middle-tree gap (x 7010 to 8560), which the author asked to fill with a tree: a crownless snag at x 7760 does (see the placement list, #855); the map and the scripted routes are checked, and the author played the room on desktop and web and accepted it, 2026-12-06 ([#864](https://github.com/jlogicgames/edgard_in_kimeria/issues/864)). D72: a combination of two known elements. Denser since 2026-12-07: the author played the room, found it thin and asked for almost twice as much from known monsters and traps (a wolf, a spider, a snail, a falling stone, a leg-hold); the author played that version on 2026-12-07 and accepted it, platform not stated ([#890](https://github.com/jlogicgames/edgard_in_kimeria/issues/890)). D105: eleven beats of nine distinct elements, no first meeting; the decoy is a `Rooms`-layer marker and adds no beat. The decoy is never on the mastered route (`ForestCopseTest`). A hero who waits for the first burl in the open instead of the nook is dived on in some start moments (`ForestCopseTest.theNookIsWhatKeepsTheFlyingBeetleOffAHeroWaitingForTheBurl`) |
| Reworked | 2026-12-11, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954), the second knot of D219 (the draft approved by the author): the plain stone at x 7376 and its block are gone, a pit (x 8064-8112), a step (x 8304-8448, top y 288; x 8288-8448 since #975) and a stone that strikes ahead (x 8488) are new. Deviations from the draft: the pit is 16 px nearer the spider and the step starts 8 px later and ends 8 px later, because the thorn root at x 8200 needs 64 px of floor on each side and the floor is cut in tiles; the decoy's ledge went up 32 px with the portal, so that the jump over the step does not land on it. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Not yet played |
| Reworked for jumps | 2026-12-12, [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), D271 and D272 (not played; scripted measurements only): the step under the decoy's ledge starts 16 px earlier (x 8288, id 7317 widened to 160 px; top y 288 and the ledge unchanged), so that the pit, the second thorn root and the step follow one another with no flat floor between them: the hero lands from the pit at x 8122, takes off for the root 19 px later and for the step 15 px after landing from it, three required jumps in a row beside the spider (`Forest3CopseForkRoomsTest.theCopseAsksForJumps`: 5 jumps, chain 3; it was 5 and 2: the step's take-off was 32 px after the root's landing, over the 32 px of D271). The thorn root could not move: its trigger zone needs 88 px of open floor on its left (the pit lip is at x 8112) and 64 px on its right. No object moves, the time and the beats are unchanged (17.25 s mastered, 15.17 to 19.42 s over 1200 starts, 16.08 to 19.65 s with the longer-warnings assist). |
| Decisions | D72, D105, D167, D173, D205, D219, D220, D271, D272 |

Sketch (Y grows downward, floor top y 304, one character is 32 px, column 0 is x 6816; `@` the entrance, `^` a thorn root, `L` a burl (lance), `n` the nook platform, `b` the flying beetle's patrol, `S` the lip of the stone that strikes ahead, `s` the snail, `w` the wolf's route, `x` the spider's route, `t` the leg-hold, `m` a swarm, `D` the decoy on its ledge, `E` the exit):

```
col   0         1         2         3         4         5         6
      0123456789012345678901234567890123456789012345678901234567890
y 100                                                       S
y 160                                                  D
y 208                                                ====
y 240             nn
y 256           b                      m
y 288 @    ^       L       s  wwwwww   m   xx    ^    =====L t   E
y 304 ====================================== ======================
```

- `Room` x 6816-8736, `RoomStart` (6840, 256), `RoomExit` x 8704-8720, y 256-304, on the floor against the right wall.
- The beats added on 2026-12-07: a `Snail` x 7500, far enough right that the nook is outside its sight; a `Wolf` with the route x 7600-7776, whose left end keeps the nook outside its sight; a `Spider` with the route x 8000-8064; a `LegHold` x 8576, just past the second burl, its jump more than 96 px from the decoy and clear of the right tree's crown, whose wind glints a trap column under it would take (`WindRoomsTest`).
- Thorn roots x 6990 and 8200 (`zoneLeft` 88, `zoneRight` 64); burls (`LanceRoot`) x 7260 (phase 0) and 8540 (phase 1.75 s); the flying beetle x 7152, y 232 (`offNeg` 0, `offPos` 1; just short of the nook, over the floor 56 px, so its route never climbs the platform); the vertical swarm x 7880, y 292 (`offNeg` 3). Three trees stand in the long room: two crowned (trunks x 6940 and 8630, `crown-round`, the second mirrored so that no leaf reaches the room's end wall at x 8720) and, between them, a crownless snag at x 7760 (`Decor` kind `snag`, D122; D162: snags stay crownless), so the trunks stand 820 px (6940 to 7760) and 870 px (7760 to 8630) apart, wider than D162's 500 to 650 px, and the room keeps three trees where the snag closes what would be a 1690 px gap (the crowns span 6868-7028 and 8558-8718, the snag stands 732 px from the first and 782 px from the second). This spacing is the author's decision (2026-12-06): a crownless snag instead of a crowned tree, because no crown passes the decor contrast limit there. Why a snag: the author asked for a tree in the middle (2026-12-06) and no crown fits there, because the moon is fixed on the screen and at some camera lies behind any trunk or crown: `validateContrast` (D76) measures every crown style (`crown-round`, `-broad`, `-droop`, each also `-fine`) at x 7200 to 8560 with a body at 0.21 to 0.28 against the decor limit of 0.2, and a bare trunk passes only at x 7580 to 7640, while a snag passes at every x (outline 0.06 to 0.13, body 0.10 to 0.14). It is decor behind the play tiles: no object, no collision, no beat, no change to the routes or to the escape pin (`ForestCopseTest`, `ForestCopseDenTest`). What is lost: this one tree has no crown, so the middle screen carries a dead trunk, not a leafy tree. The den has one crowned tree (trunk x 8836, `crown-round` mirrored).
- One-way `Platform`s: the nook x 7200-7264, y 240; the decoy's ledge x 8312-8440, y 208. `DecoyStart` (8328, 160) on the ledge, 64 px left of the decoy and 128 px from the second thorn root.
- Foreground: `foreground-forest-copse` and its near group, made by `tools/parallax_game.py`; the passes of `validateParallax` and `validateContrast` hold. Since the denser room (#890) the middle has no tall rising stem ([ROOMS.md](ROOMS.md#forest-2-copse-rooms-855-d205)).
- The rework of 2026-12-11: floors x 6816-8064 (id 3011) and x 8112-8304 (id 7316), top y 304, the step (id 7317) x 8288-8448, top y 288 (x 8304 until #975), x 8448-8736 (id 7318), top y 304; the `FallingStone` (id 7319, `ahead`) x 8488, y 100, under its dirt block (id 7320, x 8464-8528), its zone x 8372-8504, y 128-304. The first stone's id 4567 is not used again.

### forest-copse-den

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-copse` (1280 px, two screens, x 8736-10016: the first screen is the den of #855 unchanged, the second the crowd again, 640 px on, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), D261; not in the linear list, D205) |
| Role | challenge |
| Shape | cave |
| Purpose | A gauntlet of known monsters between the hero and a portal at the far end of two screens, with the room's three coins as the prizes on the second (its fireball charge now lies in `forest-copse`, #960). He fights or dodges his way across a floor of thorn roots, beetles and bats, and a pair of platforms with a spider on each, and the way out is a route he learns, never a roll. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | beetle, flying-beetle, spider, bat-enemy, proximity-thorn, falling-stone, carry-throw, coin |
| Mastered route | the escape, measured, not a time budget (D173): **12 of 121 scripted attempts leave alive (9.9 %, about 1 in 10; the second decoy room's target is about 1 in 20, the author, 2026-12-05)**; **Two screens since #960 (2026-12-12): 12 of 121 again (9.9 %, `ForestCopseDenTest`, band 11 to 15 of 121), inside D277's accepted ±3 points around the aim of about 12 %, outside ±2 (D278 records it); the first screen alone measures the same, so the second screen costs no start.** The learned run leaves alive in 9.65 s. The second screen is built to be survived by the learned keys: its beetles stand still (a stone kills each from 60 px), its thorn roots are jumped, its bats and flying beetles keep above a hero who walks the floor, and its stones fall as the first screen's. The sweep below is the figure of the first screen's design and holds for the whole den; the sweep is the ridge's kind: a hero who has learned one escape (stones picked up beside the start and under the first platform, thrown at each beetle from 100 px, the two thorn jumps) replays exactly those keys from 121 start moments, 0 to 12 s in 0.1 s steps, and `ForestCopseDenTest` pins the number (within the band 11 to 15 of 121, 9 to 12 %: D277's ±3 around the measured range, inside the aim's 9 to 15 %); the learned run itself leaves alive in 9.65 s (4.3 s on the first screen alone, 2026-12-06); a hero who only walks forward never leaves alive (0 of 121); of the 109 who die, 42 die at the first beetle (x 160-200 from the room's edge), 12 under the first bat and the first platform (x 280-320), 47 at the second pair (x 360-400) and 8 at the last bat and roots. **Re-measured on 2026-12-07 on the first screen with the five falling stones in and the two far ones leading (#873): every figure the same** (12 of 121, 0 of 121 walking forward): the learned route stops for its second throwing stone after the leading zone at x 440 begins, so it is late for both. A hero who runs on without that pause is hit. A leading trigger on the stone at x 216 or 312 was measured too and **not taken**: the learned route is then hit and 0 of 121 get out. **Measured again the same day under the den's solid ceiling (y 48): 12 of 121, unchanged** (`ForestCopseDenTest`). The other three punish standing or lingering under a lip (`DenFallingStonesTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it, the monsters are rebuilt, the coins are given back; a death costs the seconds since entering, never the long room. After **15 deaths in a row** in one stay a violet return portal opens at the left of the room (`ReturnPortal`, room x 16-24, y 256-304, flush with the left wall, 25 px from the start body, 136 px from the first thorn root; grown from its centre in 1.0 s with the `portal_open` sound; it leads where the room's own exit leads and stays open until the hero leaves, [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872), [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The count is per stay and never saved; leaving by any portal, Restart Level and a new visit clear it. The pause menu's Restart Level always works |
| Optional | three coins ([#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), the author's choice of 2026-12-11), all on the second screen since #960 (ids 37, 39, 57 at room x 776, 1104 and 1228, on the floor, y 288), each off the learned escape: a late jump over the second screen's first thorn root, over the second, and a walk past the third. A death gives a coin back, carried out it counts, and one a visit is enough: the rest wait for the next. **D278 (the author, 2026-12-12): a coin of a hell den is earned by mastering the den**; each way is the learned escape with one take-off moved, so a scripted hero carries each coin out alive from the same 12 of 121 start moments as the escape, and from the best start in 12.8, 9.8 and 8.3 % of runs with every key moved by up to 2 frames and at most 0.8 % with the presses moved by up to 12 frames from any start (`DenCoinsTest` pins floors just under the first figures; **the sweep from any start is not gated for these coins**, D278; no key is tighter than 0.08 s). Coin 37 (x 776-792) also lies under the short falling stone at x 768 (zone 752-784), so taking it means standing under a lip; the learned escape takes none. No fireball here: its charge moved to `forest-copse` (below) because the den's treasure is the coins |
| D26 | the portal is at the far end of the second screen (D261: a two-screen cave hides its far end) and the learned route reaches it with no charge; nothing one-shot closes it |
| Hints | none |
| Landmark | the crowd laid out across two screens, the violet return portal at the far wall |
| Look | a **cave** ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873), the author's decision of 2026-12-06, card in [ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): no sky, moon, forest layer, foreground, tree or wind glint; one gradient rock wall with stones, cracks and far stalagmites on it, a **solid ceiling** 48 px thick over the whole width with the walls butting into it (the author, 2026-12-07), more rock with horns hanging behind it where no hero or monster reaches, back-plane rock down the sides, a floor of bare stone; the `SideRoom` carries the property `cave`. The ceiling is the one solid change: the open room is 256 px high. The author's addition of 2026-12-06, five falling stones from the ceiling, is the one new thing that moves; the escape pins were re-measured with both in. Built frame: [copse-den-cave](references/caves/copse-den-cave.png); the tree at x 100 (trunk and round crown, `Decor`) is gone with the forest. |
| Side of | forest-copse |
| Status | built 2026-12-06 ([#855](https://github.com/jlogicgames/edgard_in_kimeria/issues/855)), the card approved by the author before the build; measured with scripted heroes. Exempt from D72 and D105 by `Side of` (D205). Monsters keep their notice and wind-up as built (D100, D173); D5 and D59 hold; the beetles and the bats have fixed rhythms, never rolled. Tuning: the issue's crowd list had one bat and the author accepted two (2026-12-06); the second bat (x 424) and the longer patrols of the first beetle (3 tiles) and the first bat (5 tiles down) were what brought the measured rate from 35 of 121 to 12, the author's about 1 in 10. The cave rebuild ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873), 2026-12-07) came after; the author played the merged build on 2026-12-07 and reported it OK (platform not stated) |
| Decisions | D100, D102, D105, D145, D173, D205, D261, D277, D278 |

The crowd, the stones and the roots, per screen: **2 flying beetles, 2 crawling beetles, 2 platforms with a spider on each, 2 bats; 2 stones to throw, 3 thorn roots, 5 falling stones** (eight monsters a screen, sixteen in the den, against the second room's ten or more); the fireball charge left for `forest-copse` (#960). The table is the first screen; **the second screen (room x 640-1280) is the same crowd with these differences, all fixed by the search that measured 12 of 121 (#960):** stones at x 712 and 956; thorn roots at x 800, 1128 and 1184 (zones 88 left, 64 right); crawling beetles standing still at x 824 and 1028 (a thrown stone kills each); flying beetles at x 920 and 976, y 208, patrol 5 tiles; spiders at x 880 and 976, y 224, on two platforms x 880-944 and 976-1040 (top y 240); bats at x 940 (y 144) and 960 (y 160), vertical; falling stones at x 768, 856, 952 (short) and 1080, 1160 (leading); the three coins; the exit at x 1248-1264. Places of the first screen, x from the room's left edge (the floor top is y 304, one-way platforms stand 64 px up at y 240):

| Object | Place | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | no lethal object within 96 px (`check_tiled_links.py`) |
| `Stone` 1 | x 72 | beside the start: a stone kills a beetle from afar without a burst |
| `ThornRoot` 1 | x 160, zones 88 left, 64 right | the first thing between the hero and the room |
| `Beetle` 1 | floor patrol x 184-232 (3 tiles) | under platform 1 |
| `FlyingBeetle` 1 | x 248, patrol 3 tiles right, y 224 | its dive points at where he stands |
| platform 1 + `Spider` 1 | `Platform` x 240-304, top y 240; the spider at x 240 | a raised route above the first beetle |
| `Bat` 1 | x 312, vertical, from y 144 down to 272 | passes over the middle of the floor |
| `Stone` 2 | x 316 | for the second beetle or the spider |
| platform 2 + `Spider` 2 | `Platform` x 336-400, top y 240; the spider at x 336 | the second raised route |
| `FlyingBeetle` 2 | x 320, patrol 4 tiles right, y 224 | over the second pair |
| `Beetle` 2 | x 356, patrol 1 tile right | under platform 2 |
| `Bat` 2 | x 424, vertical, from y 144 down to 256 | the last bat |
| `ThornRoot` 2, 3 | x 488 and x 544, zones 88 left, 64 right | the last roots guard the portal |
| `FallingStone` 1 to 5 | x 128, 216, 312, 440, 520, from the ceiling's underside (y 48, where the lip is drawn), zones y 272-304: x - 16 to x + 16 for the first three, x - 136 to x + 16 for those at 440 and 520 (leading) | #873: all land on the floor, between the platforms; the first lands 65 px from the start body and 104 px from the return portal, the last 72 px short of the exit |
| `Coin` 37, 39, 57 | second screen: x 776, 1104 and 1228, y 288 (the old places x 216, 344 and 448 are gone) | off the learned escape ([#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), D278) |
| `RoomExit` (portal) | x 1248-1264, y 256-304, on the floor against the right wall | two screens from the start |

### forest-ruts

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 9 of 17 (960 px, 1.5 screens, x 14592-15552) |
| Role | combination |
| Shape | descent, the entrance bank 80 px above the floor, the ground ends 80 px lower than it starts (map-checked: at least 48); a stair of four 32 px treads up the first trunk's hill |
| Jumps | 6 (`Forest3TrunkARoomsTest`) |
| Jump chain | 4 beside rolling-trunk (`Forest3TrunkARoomsTest`) |
| Purpose | Choose the hollow: the near one is full of spores, so run on past it to the clean one; then the only hollow has a lance of root in it, so send the trunk as the root sinks. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + puffball: the hollow a runner reaches first is the puffball's and kills who hides there, so he jumps over it to the farther one; rolling-trunk + clocked-column: the hollow the trunk misses has a clock of its own, so the moment he crosses the line is set by the root |
| Mastered route | 14.33 s from the entrance (`Forest3TrunkARoomsTest.rutsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.60 s from any of them, and 15.17 to 18.43 s with the longer-warnings assist, the waits for the root included): jump both hollows, cross the line, back over the near hollow into the far one, out when the trunk has passed, over the spore hollow onto the second tread of the stair and up onto the hill and off the cliff; jump the root's hollow while it is calm, cross the second line as the root sinks, back into the hollow, out before it rises, over the second bump; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk starts about 10 s into the route. A hero who hides in the near hollow dies at every start (0 of 300), so does one who does not hide from the second trunk and one who sends it as the root rises; one who does not look at the root passes 65 of 300, when its clock happens to suit him (`Forest3TrunkARoomsTest.theRutsKillAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`Forest3TrunkARoomsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | puffball@14848, rolling-trunk@15040, clocked-column@15200, rolling-trunk@15440 |
| Beat time | 14.33 (`Forest3TrunkARoomsTest`) |
| First meeting | none required: nothing is introduced; the trunk was met in `forest-tumble` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: each trunk rolls once and is gone, the spores and the root follow their clocks, and every hollow can be jumped out of |
| Hints | none (forest-3 has none, D33) |
| Landmark | the puff of spores in the near rut |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 960 px instead of 1250, the cut being empty walks, because the draft's spacing ran past the 20 s limit. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees at x 14816 and 15328. The entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244) |
| Decisions | D26, D71, D72, D105, D219, D221, D228 |

- `Room` (id 7296, `leaves` 10), `RoomStart` (id 7297) (14600, 176), `RoomExit` (id 7298) x 15520-15536, y 256-304.
- Floors (ids 7275-7289): the bank x 14592-14656 top y 224, then top y 304 to x 15552 but for the hollows x 14736-14768, x 14832-14864 and x 15184-15216 (floor y 352), the first trunk's hill x 14944-15072 (steps, ids 8294, 8295, 7283 and 7281, top y 288 to 240, then its top y 224 and a cliff) and the second bump x 15392-15472 (tops y 288 and 272); walls (ids 7290, 7291).
- `Puffball` (id 7292) x 14840, `period` 2.5, `cloud` 0.9; `RollingTrunk` (id 7293) x 15016, line x 14880; `LanceRoot` (id 7294) x 15192, `period` 3.5; `RollingTrunk` (id 7295) x 15416, line x 15280.

### forest-cones

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 10 of 17 (1296 px, 2.0 screens, x 24064-25360) |
| Role | combination |
| Shape | shelves, one-way platforms over a trench: two platforms at x 25112 and 25176 and the deadfall under the first |
| Jumps | 5 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside proximity-thorn (`Forest3NewRoomsTest`) |
| Purpose | A cone asks for a stop where a trip vine or a spider's thread punishes it: make the magpie throw at once, then do the other thing in its reload. |
| Introduces | - |
| Develops | - |
| Combines | magpie + deadfall: the stop for the cone falls on the vine, where the log swings, so the cone is spent before it and the vine tripped in the reload; magpie + spider: the cone's shadow stops a runner right under the spider's thread, so the second cone is spent under the rock, and the spider is met on its thread with the sword or run past while the bird reloads |
| Mastered route | 14.50 s from the entrance (was 11.47 s before #975; slowest start 14.50 s (16.55 s with the longer-warnings assist)) (`Forest3NewRoomsTest.conesIsPassedFromEveryStart`, the same from each of 1200 start moments, and 13.25 s with the longer-warnings assist; with the spider cut down on its thread 12.10 s and 14.17 s, `theConesSpiderIsMetWithTheSwordFromEveryStart`): wait for the magpie to take aim, turn back, run on and trip the vine, stop for the log, down into the trench and under the rock, turn back as the second bird aims, pass the thread or strike the spider on it, up and out; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the spider drops about 7 s into the route. A hero who does not spend the first cone dies at every start (0 of 300), so does one who runs on past the vine, one who stops for every shadow, with or without a jump over the vine, one who does the first knot right and only then stops for every shadow (the second bird's stops him under the thread, at x 16245, and the spider drops on him), and one who does not spend the second cone (`Forest3NewRoomsTest.theConesKillAHeroWhoLeavesOutAnyAnswer`) |
| Beats | magpie@24372, deadfall@24452, spider@24672, magpie@24872, proximity-thorn@24972 |
| Beat time | 14.50 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a magpie throws at a moving hero only, at most once in 2.4 s, the log swings once, the spider drops only on a hero in its column, and the trench is left by one jump |
| Hints | none (forest-3 has none, D33) |
| Landmark | the spider on its thread under the lip of the rock |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1088 px instead of 1200, the cut being the empty walk at its end; the spider's lip is a silk drop (D103), and since a thread is at most 112 px the rock is a ledge with its top at y 240, hung from a stem of rock that comes down from the room's top on its near side and keeps the hero off it; the deadfall stands 14 px nearer (x 376), so that its log covers the spot where the cone stops him; the second magpie stands at x 796 instead of 880, and 28 px lower, and the ledge is 16 px thick, so that a runner sees it 45 px sooner and its shadow stops him under the thread. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees at x 15728 and 16536; between them none passes the decor contrast limit or leaves the birds and the spider clear, so it is an accepted gap of D162 #975 (D271, D272): moved to x 24064 (1296 px wide, was 1088); two one-way platforms and a thorn root before the second magpie: 5 jumps, a chain of 3 beside the root. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D103, D105, D219, D221, D228, D240, D271, D272 |

- `Room` (id 7313, `leaves` 10), `RoomStart` (id 7314) (15560, 256), `RoomExit` (id 7315) x 16608-16624, y 256-304.
- Floors (ids 7299, 7301) x 15552-16112 and x 16352-16640, top y 304; the trench (id 7300) x 16112-16352, top y 336; the rock: a stem (id 7302) x 16112-16144, y 0-272, and a ledge (id 7303) x 16144-16224, y 240-256; walls (ids 7304, 7305).
- `Magpie` (id 7306) x 15852, `trunk=left` on the snag (id 7307); `Deadfall` (id 7308) x 15928, its bough on the snag (id 7309); `Spider` (id 7310), its route the ledge's top from x 16144 to the lip at x 16224 and the thread down to y 336; `Magpie` (id 7311) x 16348, `trunk=right` on the snag (id 7312).

### forest-teeth

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 11 of 17 (1360 px, 2.1 screens, x 25408-26768) |
| Role | challenge |
| Shape | pits, two pits and a row of stones in front of the exit |
| Jumps | 8 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside yellowmob (`Forest3NewRoomsTest`) |
| Purpose | Jaws on small islets, each with something over it: let them snap and cross them in the time they stay shut. The bat that sweeps the first islet is cut on landing; on the second the shut jaws are the only floor to stand on while the stone ahead falls. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + bat-enemy: the hero lands between a sweeping bat and open jaws, so he cuts the bat standing; leg-hold + falling-stone: he stops for the stone on the shut jaws, which open again after 2 s |
| Mastered route | 15.02 s from the entrance (was 12.32 s before #975; slowest start 18.30 s (19.63 s with the longer-warnings assist)) (`Forest3NewRoomsTest.teethIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 15.60 s from any of them, and 13.57 to 16.93 s with the longer-warnings assist): jump to the islet as the bat flies away, cut it, let the jaws snap and cross them, two pits, jump short of the second jaws, stand on them shut until the stone has landed, over the pit to a 64 px islet, over the last pit as the second bat is low, strike the YellowMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last pit is about 10 s into the route. A hero who does not cut the first bat dies at every start (0 of 300), so does one who runs on into the first jaws, one who jumps onto the second open and one who does not stop on them for the stone; one with no look at the second bat passes 111 (`Forest3NewRoomsTest.theTeethKillAHeroWhoLeavesOutAnyAnswer`) |
| Beats | bat-enemy@25672, leg-hold@25712, leg-hold@26020, falling-stone@26124, bat-enemy@26307, yellowmob@26424 |
| Beat time | 15.02 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: jaws open again after 2 s, the stone lands once and is spent, the bats can be cut or waited out, and every pit is 48 px |
| Hints | none (forest-3 has none, D33) |
| Landmark | the two pairs of jaws on their islets |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the first bat flies lower and nearer (x 264-304, y 268 to 284), so that a hero who lands must cut it; the floor with the second jaws is 176 px long and the rock of the stone hangs over its end (the stone at x 716), because a stone that strikes ahead needs its lip and 116 px of lead; the second bat flies up and down (x 899, y 196-256) at the far lip of the last pit, so that its body has floor to fall on. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 16960 and 17688 #975 (D271, D272): moved to x 25408 (1360 px wide, was 1168): pits and three stones (x 26520 to 26768) before the exit, three hops in a row beside the mob: 8 jumps, a chain of 3. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D105, D128, D167, D220, D228, D229, D271, D272 |

- `Room` (id 7581, `leaves` 10), `RoomStart` (id 7582) (16648, 256), `RoomExit` (id 7583) x 17776-17792, y 256-304.
- Floors (ids 7566 to 7571) x 16640-16848, x 16896-17024, x 17072-17168, x 17216-17392, x 17440-17504 and x 17552-17808, top y 304; the stone's rock (id 7577) x 17328-17392, y 0-100; walls (ids 7572, 7573).
- `LegHold` (ids 7574, 7576) x 16944 and x 17252; `Bat` (id 7575) x 16904, y 268, `offPos` 2.5; `FallingStone` (`ahead`, id 7578) x 17356, its zone x 17240-17372; `Bat` (id 7579) x 17539, y 196-256; `YellowMob` (id 7580) x 17656, `offNeg` 2, `offPos` 2.

### forest-fork

Part of [#853](https://github.com/jlogicgames/edgard_in_kimeria/issues/853), built under [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856), mechanism [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123).
It was the last ordinary room of the Forest until [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) put four rooms after it; the healer's door was `forest-brow`'s exit until the healer moved to `forest-4` (D262).

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 12 of 17 (1792 px, 2.8 screens, x 10176-11968: where it stood in `forest-2` until D243, after the rooms of [#855](https://github.com/jlogicgames/edgard_in_kimeria/issues/855), listed after `forest-teeth` in the `Rooms` list, which sets the play order) |
| Role | combination |
| Shape | shelves, a one-way shelf in front of the gate snail beside the decoy's ledge, with two pits and a run of floor traps between them |
| Jumps | 6 (`Forest3CopseForkRoomsTest`) |
| Jump chain | 4 beside bat-enemy (`Forest3CopseForkRoomsTest`) |
| Purpose | One long walk through known obstacles, with two pits and a magpie over the lance root (the cone is spent first, then the root crossed in its calm inside the bird's reload), and with two portals in it: the real exit at the end, violet, and, before it, a red portal with a red halo on a ledge off the route. A walker who keeps to the floor passes the red portal and never touches it; the colour and the halo are the warning, and the player decides. |
| Introduces | - |
| Develops | - |
| Combines | clocked-column + magpie: the wait for the root's calm is done under the bird, so its cone is drawn by a step back, and the calm is crossed inside the reload |
| Repeats | bat-enemy, proximity-thorn, leg-hold, snail, clocked-column, spider, falling-stone, redmob, flying-beetle |
| Mastered route | 16.50 s with no charges and no ammunition, started at once (`ForkRoomTest`, `RoomReplayTest`: a scripted hero with real input from the entrance to the exit: the low bat struck with the sword, both thorn roots and the leg-hold jumped one after the other with no flat floor between them, up onto the shelf in front of the snail (its gob flies under him) and off its end, the first pit jumped, a step back short of the burl as the bird aims so that the cone falls behind him, the burl crossed in its calm inside the reload, the spider struck with the sword as it leaps, the second pit jumped clear of the cone, under the stone, the red mob struck, past the beetle; it never climbs to the decoy). From 1200 start moments one frame apart every one passes, in 16.10 to 18.98 s, and in 16.67 to 19.18 s with the longer-warnings assist (`Forest3CopseForkRoomsTest.forkIsPassedFromEveryStart`); `ForkRoomTest.theRouteSurvivesEveryStartDelayWithAndWithoutTheAssist` checks 29 of them without touching the decoy. The side trip (the Mushroom) is measured on the side room's card, and each room stands alone inside the 30 s collection budget (`RoomReplayTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the worst death, at the flying beetle (the last beat), costs 14.18 s (measured, `ForkRoomTest`; 14.22 s before #975), inside D105's about 15 s. A hero with an eye for neither the magpie nor the lance root dies at every start (0 of 300); one with no eye for the magpie alone passes 47, one who does not wait for the root 205, for it burns only a third of its cycle (`Forest3CopseForkRoomsTest.theForkKillsAHeroWhoLeavesOutAnyAnswer`; one who walks into the leg-hold's open jaws dies at every start) |
| Beats | bat-enemy@10356, proximity-thorn@10464, leg-hold@10576, proximity-thorn@10720, snail@10892, clocked-column@11104, magpie@11156, spider@11256, falling-stone@11392, redmob@11488, flying-beetle@11606 |
| Beat time | 16.50 (`ForkRoomTest`) |
| First meeting | none: the room introduces nothing. The decoy is no element of the room and adds no beat (D205) |
| Optional | the decoy and the side room `forest-fork-den` with the Mushroom (the healer's ingredient moved here from `forest-canopy`) |
| D26 | the real exit is always reachable and the required route never enters the decoy (`ForkRoomTest`: the hero is never at the decoy on the route, at every start delay); nothing in the room is one-shot except the stone's fall; both pits are 48 px and a magpie throws at a moving hero only; no answer needs ammunition; the decoy is a choice, and a death in the side room never costs the long room |
| Hints | none (a hint for a decoy would defeat it; D33, no teaching room, D205) |
| Landmark | the red portal and its halo on its ledge, seen in the same view as the real exit's violet one |
| Status | built under [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) (2026-12-06), the author's slot and length answers of 2026-12-05 (about three screens); the author approved the card's decisions in the design questions of 2026-12-06 (slot, crowd, Mushroom detour, length), before the build. Denser since 2026-12-07: the author played the room, found it thin and asked for almost twice as much from known monsters and traps (a red mob, a bat, a leg-hold, a clocked column); the author played that version on 2026-12-07 and accepted it, platform not stated ([#890](https://github.com/jlogicgames/edgard_in_kimeria/issues/890)). Reworked under [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; measured, not yet played): two pits, a magpie on the dead tree over the lance root, the bat, the leg-hold, the snail, the spider and the beetle moved by 10 to 40 px. A hero who ran blind passes 0 of 100 tries now (2 before), so its row in `BlindRunnerTest` is gone |
| Reworked for jumps | 2026-12-12, [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), D271 and D272 (not played; scripted measurements only): the leg-hold moved 30 px left (x 10606 to 10576) and is jumped instead of waited for, the second thorn root 32 px left (x 10752 to 10720), and a 64 px one-way shelf (`Platform`, x 10832-10896, top y 240, 64 px over the floor, D167) ends at the gate snail's shell (x 10892): the first root, the leg-hold, the second root and the shelf are four required jumps in a row (each take-off 2 to 15 px after the last landing), beside the low bat; the two pits make six. The shelf is the second one-way platform of the room, with the decoy's, and gives the shape `shelves`; the snail's gob still flies at the floor, under a hero on the shelf, and the floor route over the snail stays open. The magpie stays: the room is the combination of the lance root and the magpie (Combines), so a room with no magpie would need a new card; the leg-hold's wait (a standstill before the open jaws) is gone, so the mastered route is 0.03 s shorter (16.50 s, 1.50 s per beat, the floor of D105) and the slowest start 0.37 s shorter (18.98 s; 19.18 s with the assist). |
| Decisions | D72, D105, D173, D205, D220, D228, D240, D271, D272 |

Layout (Y grows downward, floor top y 304, local x from the room's left edge, map x = 10176 + local x):

```
x      0          180    288     400       544       716   800    928  980  1080  1136   1216   1312     1430    1576  1616         1760
       wall       bat    root    teeth     root      snail  pit   burl bird spider pit   stone  red mob  f-beetle @     ledge+decoy  [exit]
============================================================ ===================== ================================================== floor y 304
```

- `RoomStart` (8, 256); `RoomExit` x 1760-1776, y 256-304 (the real exit, a violet portal, D123), both at the walls since the second thorn root counts as a beat: eleven beats need 16.5 s (D105).
- Beats in rising x: a horizontal `Bat` 180 (patrol x 180-220, y 272: low enough that a walker is touched, so he strikes it or jumps it; over the whole patrol its outline reads 0.30 or more against D76's 0.28 floor, measured at every pixel of it), thorn roots 288 and 544 (`zoneLeft` 88, `zoneRight` 64; the second stood at 576 until #975), a `LegHold` 400 between them (`zone` 64; it stood at 430), `Snail` 716, a one-way shelf x 656-720, top y 240, ending at its shell (#975), the first pit x 800-848, a `LanceRoot` 928 (phase 2.6 s), a `Magpie` 980 (id 7639, `trunk=right` on the snag 1028, id 7640) over it, `Spider` 1080 (range x 1056-1104), the second pit x 1136-1184, a `RedMob` 1312 (range x 1280-1344), past the stone's column, `FallingStone` column 1216 under its dirt block, seven tiles tall, so the lip hangs at y 112 and drops 160 px (a lip higher up hangs in front of the moon, which stays fixed on the screen, and fails the active-object outline limit of D76; a room with a falling stone takes no canopy, D113), `FlyingBeetle` 1430 (patrol x 1382-1430, flying left only: its dives must not reach the decoy's start, the load check; it is the one stretch left of the exit where its outline passes D76).
- The decoy: a one-way `Platform` x 1600-1664, top y 240 (64 px over the floor, D167), the `DecoyPortal` x 1616-1648, y 192-240 standing on it: past the first view (the camera at the start ends at x 640) and 112 px short of the real exit, which stands in the same view.
  A walker never overlaps it (the walker's top is y 276); no required jump is within 96 px of it.
- `DecoyStart` (1576, 256): on the floor, 40 px short of the decoy, 344 px from the stone's column and clear of the flying beetle's dives (the load check), where the hero stands on return and on Continue.
- Trees (D162): a droop crown over the trunk at x 256 and a round crown (mirrored) over the trunk at x 1688; the middle of the room, x 400 to 1650, has none: a crown there fails the decor contrast limit (D76: the decor body must stay between 0.08 and 0.2 OKLab against its backdrop) at every trunk position the stone, the snail and the spider leave free, so the stretch is an accepted gap of about 1.2 screens (`validateContrast` measures it), accepted together with the `WindRoomsTest` exemption of this room's middle camera (the author, 2026-12-06, D205). The foreground carries the middle (D153): sprigs and a fern, none over a protected object (`validateParallax`); since the denser room (#890) no tall rising stem stands there ([ROOMS.md](ROOMS.md#forest-fork-and-forest-fork-den-856-d205)).

### forest-fork-den

| Field | Value |
| --- | --- |
| Level | forest-3, side room of `forest-fork` (one screen: 640 px wide, x 11968-12608, floor top y 304; appended after the linear rooms, D205). **Stays 640 px until after the playtest (the author, 2026-12-12):** the plan to grow it to 1280 px ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), D261) is held, [#1000](https://github.com/jlogicgames/edgard_in_kimeria/issues/1000) stays open for it; its two coins stay as they are |
| Role | challenge |
| Shape | cave |
| Purpose | A gauntlet of known monsters with the Mushroom as the prize and the way back in view from the first frame: it is escaped by one learned route, not by luck (D173). The crowd stands on the floor and on three platforms; the escape is the floor, the Mushroom a detour over the platforms. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | ingredient, falling-stone, coin |
| Mastered route | the escape, not a time budget (D173). The learned route (`ForkDenRoute.ESCAPE`, eleven segments of ordinary controls, three jumps, no ammunition, never the Mushroom) takes 4.58 s from the first move to the portal; the trip that takes the Mushroom and leaves (`ForkDenRoute.DETOUR`, over the platforms and down, searched again under the ceiling on 2026-12-07) takes 4.83 s: an upper bound, not the fastest trip, since the searched route stands still once and steps back once. The sweep of `ForkDenEscapeTest` (6,000 runs of an imprecise hero, seed 77: he starts 0 to 59 frames late and every jump or sword start is moved by -12 to +12 frames, 0.2 s) escapes **569 of 6,000 = 9.48 %** of the time with the learned route, about 1 in 10, the band 7 % to 13 % of the copse den (the other seeds: 9.18, 8.17, 8.20 %); the same sweep takes the Mushroom and leaves in **1,626 of 6,000 = 27.10 %** of the runs with the detour route. A route searched against the sweep itself (`PATIENT`, 44 segments, found by a hill-climb over the real level, not a way a player would learn) escapes 5,990 of 6,000 (99.83 %), and its Mushroom fellow (`DETOUR_PATIENT`) 3,009 of 6,000 (50.15 %): the den is beaten by a hero who has learned its timing. The share depends on how precise the hero is: the learned route escapes 28.70 % of the runs with shifts of 3 frames (0.05 s), 13.40 % with 6 (0.1 s) and 9.48 % with 12 (0.2 s, about a human's reaction time, the size the sweep uses); 47 of the 60 entrance delays work for the unshifted route (`ForkDenEscapeTest`). **The solid ceiling of 2026-12-07 moved these figures, and the author took them with it** (#873): before it the learned route escaped 6.75 % (the band 3 % to 7 %, D205), the detour 21.70 %, the forgiving detour 83.63 %. The cause is the ceiling alone (with the stones falling from y 48 and no solid ceiling the old figures come back): a jump off the high ledge and a bounce over the floor reach above y 48. A ceiling of 2 tiles and a high middle were measured and offered; the author chose the flat 3 tiles. **The four falling stones, the two far ones leading (#873), do not move any of them**: the routes are late for both leading stones. A leading trigger on the stone at x 216 was measured before the ceiling and **not taken**: it took the searched forgiving route from 99.83 % to 44.25 %. A hero who runs on without a pause is hit by the stones at x 352 and 496; the others punish standing or lingering under a lip (`DenFallingStonesTest`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the side room only, from its entrance (D3: a death replays it, the hero stays in it, and the Mushroom taken here is rolled back, `ForkDenEscapeTest`); 4.6 s a try with the learned route, so the imprecise hero of the sweep (the model, not a player) needs about 11 tries (1 / 0.0948) for one escape, and **after 15 deaths in a row** in one stay a violet return portal opens at the left of the room (`ReturnPortal`, room x 16-32, y 256-304, flush with the left wall, 25 px from the start body, 184 px from the first beetle; grown from its centre in 1.0 s with the `portal_open` sound; it leads where the room's own exit leads and stays open until the hero leaves, [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872), [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)); the count is per stay and never saved, and leaving by any portal, Restart Level and a new visit clear it. The menu's Restart Level always works |
| Optional | two coins ([#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947), the author's choice of 2026-12-11), each off the learned escape: on the floor under the second platform (id 63, x 12312, y 288) and between the second and the third platform, a jump over the floor (id 87, x 12440, y 232). A death gives a coin back, carried out it counts. A scripted hero carries it out alive from 17 (id 63) and 27 (id 87) of 121 start moments, with no charge, and from the best of them in 97 and 98 % of runs with every key moved by up to 2 frames (69 and 71 % with the presses moved by up to 12 frames from any start, the measure of the den's escape); no key is tighter than 0.11 s (`DenCoinsTest`); the learned escape takes none |
| D26 | the return portal is in view from the start and reachable on foot along the floor (the learned route does it); no answer needs ammunition; nothing is one-shot; a retry rebuilds the room calm; the escape does not need the Mushroom |
| Hints | none |
| Side of | forest-fork |
| Landmark | three platforms in a row, a high ledge over the second with the Mushroom's glow, the violet portal back at the far end of the floor |
| Look | a **cave** ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873), the author's decision of 2026-12-06, card in [ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): no sky, moon, forest layer, foreground, tree or wind glint; one gradient rock wall with stones, cracks and far stalagmites on it, a **solid ceiling** 48 px thick over the whole width with the walls butting into it (the author, 2026-12-07), more rock with horns hanging behind it where no hero or monster reaches, back-plane rock down the sides, a floor of bare stone; the `SideRoom` carries the property `cave`. The ceiling is the one solid change: 256 px of open room over the floor, 80 px over the high ledge P4, where a jump meets the rock. The author's addition of 2026-12-06, four falling stones from the ceiling, is the one new thing that moves; the escape pins were re-measured with both in. Built frame: [fork-den-cave](references/caves/fork-den-cave.png); the tree at x 128 (trunk and round crown, `Decor`) is gone with the forest. |
| Status | built under [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) (2026-12-06): the room, the crowd, the Mushroom and the portals; measured on the shipped map and played by the author on desktop and web, accepted 2026-12-06 ([#864](https://github.com/jlogicgames/edgard_in_kimeria/issues/864)). The cave rebuild ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873), 2026-12-07) came after; the author played the merged build on 2026-12-07 and reported it OK (platform not stated) |
| Decisions | D173, D205 |

The detour, as the author set it (2026-12-05: the Mushroom is not on the escape route): the way back is the floor, along the bottom of the room. The Mushroom lies on a ledge **P4** (x 12400-12464, top y 128, 176 px over the floor) over the second spider's platform. The platforms are P0 x 12112-12176 (top y 240, the 64 px step off the floor, D167), then three platforms 112 px over the floor, one per spider: U1 x 12208-12304, U2 x 12352-12448, U3 x 12496-12560 (top y 192). The detour leaves the floor, climbs P0, U1 and U2, takes the ledge's Mushroom and comes down on the far side of the crowd; the escape never leaves the floor.

The room's objects (x from the room's left edge, floor top y 304): `RoomStart` (40, 256), `RoomExit` x 584-616, y 256-304 (violet, D123), `Collectable:Mushroom` at (456, 120) over P4 (the old object 95, moved from the canopy with its id so that the inventory keys keep working), and the crowd the author set: two stones (x 72, 120), a spider on each of U1, U2, U3 (x 272, 416, 544), three crawling beetles on the floor (x 216, 256, 456, patrolling 7, 8 and 9 tiles), three thorn roots (x 288, 416, 544), three flying beetles at the lowest height the load check allows (body 48 px over the floor, x 234, 394, 408), and two bats (a horizontal one at x 288, y 150 sweeping 9 tiles, a vertical one at x 560 sweeping 4). Since #873 (the author's addition, 2026-12-06) four falling stones hang from the ceiling's underside (y 48), at x 128, 216, 352 and 496 (zones y 272-304: x - 16 to x + 16 for the first two, x - 136 to x + 16 for the two far ones, which lead), in the gaps between the platforms, so each lands on the floor the escape runs along; the first lands 57 px from the start body. Placement is the product of the sweep and the gates: a thorn root needs 64 px free either side (`zoneLeft`, `zoneRight` stay 64) and 96 px of air over it, a flying beetle may not reach the exit or sweep over P0, a floor beetle may not burst over the entrance or the exit, and the contrast gate (D76) failed a flying beetle patrolling to x 12426 (outline 0.273 against 0.28), so none reaches past x 12408. About twenty crowds were tried (denser, wider patrols, lower flying beetles): the lowest share a searched route reached was 50 % (shifts of 12 frames, 90 s of search), and this crowd was chosen because its fastest route landed in the band the author accepted on 2026-12-06 (3 % to 7 %; with the ceiling of 2026-12-07 it is about 10 %, above). `ForkRoomTest` pins the layout, `ForkDenEscapeTest` the routes and the sweep, `AllocationBudgetTest.forestForkDenWithItsWholeCrowdAlive` the cost per frame (the crowd's own cost, the den with it minus the same den without it, is 1.6 to 4.5 B/frame in 5 isolated runs, under the 8 B ceiling of every monster).

### forest-chimes

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 13 of 17 (864 px, 1.35 screens, x 17808-18672) |
| Role | combination |
| Shape | ledges, a stair of three risers of 16 px a hop apart after the second hollow lifts the ground to a ledge at y 256, 32 px under the entrance bank, so the ground ends within 48 px of where it began and has no pit |
| Jumps | 5 (`Forest3TrunkBRoomsTest`) |
| Jump chain | 3 beside mosquito-swarm (`Forest3TrunkBRoomsTest`) |
| Purpose | Two hollows to hide in from a trunk, each with its own clock: the first lies under a hive, the second under a swarm that sinks to its mouth. The trunk is sent at the moment that leaves the hollow safe. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + hanging-hive: the hero waits out the trunk in the hollow the stingers rain on, so it is sent just after a rain; rolling-trunk + mosquito-swarm: the way out of the second hollow is shut while the swarm hangs at its mouth, so the trunk is sent as the swarm rises or the climb out waits for it |
| Repeats | bat-enemy |
| Mastered route | 13.40 s from the entrance (`Forest3TrunkBRoomsTest.chimesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.52 s from any of them, and 14.18 to 18.52 s with the longer-warnings assist): just after the rain over the hollow to the line, back under the trunk, up its hill and off the cliff, over the second hollow with an eye on the swarm, to the second line, back into the hollow, out of it, two hops up the stair to the ledge, cut the bat; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk is hidden from about 10 s into the route. A hero who sends the first trunk just before the rain dies at every start (0 of 300), so does one who does not hide from it, one who sends the second as the swarm sinks and climbs out with no look, and one who does not hide from the second (`Forest3TrunkBRoomsTest.theChimesKillAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`Forest3TrunkBRoomsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | hanging-hive@17924, rolling-trunk@18152, mosquito-swarm@18261, rolling-trunk@18504, bat-enemy@18604 |
| Beat time | 13.40 (`Forest3TrunkBRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a trunk rolls once and is gone, and the hollow and its bank are left by a jump; the hive rains for 0.5 s of every 4.2 s; the swarm rises again and never closes the mouth for good |
| Hints | none (forest-3 has none, D33) |
| Landmark | the hive hanging over the first hollow |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 864 px instead of 1300, the cut being empty walks; the swarm sinks to the mouth of the second hollow (its lowest bottom edge is y 286), not into it, because a swarm is kept above the floor line at load; the bat flies low (y 268), where a runner meets it. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). The entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244). One crowned tree (D162, x 18048); the right half takes none, an accepted gap: from x 18216 on every crown shape fails the decor contrast limit #975: the second half after the hollow is a stair of 16 px risers a hop apart (x 18288 to 18558) and the room ends on a ledge at y 256 (it ended on the floor, y 304); the second trunk (id 7608) moved from x 18488 to 18504, its line from x 18352 to 18368, the exit (id 7612) from y 256 to y 208 and the bat (id 7609) to x 18604, y 232 on the ledge. Baseline was 4 jumps, chain 1, 13.45 s (18.43, 19.35 with the assist); now 5, chain 3, 13.40 s (18.52, 18.52): the hops replace walking. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`) |
| Decisions | D72, D90, D105, D151, D220, D221, D228, D271, D272 |

- `Room` (id 7610, `leaves` 10), `RoomStart` (id 7611) (17816, 176), `RoomExit` (id 7612) x 18640-18656, y 256-304.
- Floors (ids 7588 to 7601, 8296, 8297): the entrance bank x 17808-17856, top y 224; the floor, top y 304, with the first trunk's hill, 16 px steps from x 18080 to its top y 224 at x 18144-18208 and a cliff, and a bump of 16 px steps, top y 272 at x 18480-18544; the hollows (ids 7590, 7596) x 17920-17952 and x 18256-18288, floor y 352; walls (ids 7602, 7603).
- `HangingHive` (id 7605) x 17924, y 160, `period` 4.2, `curtain` 0.5, its bough on the snag (id 7604) x 17908; `RollingTrunk` (id 7606) x 18152, `trigger` 18016; `MosquitoSwarm` (id 7607) x 18261, y 236-268; `RollingTrunk` (id 7608) x 18488, `trigger` 18352; `Bat` (id 7609) x 18576, y 268, `offPos` 2.75.

### forest-wolfrun

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 14 of 17 (1040 px, 1.6 screens, x 18672-19712) |
| Role | combination |
| Shape | rise, four steps of 16 px up to the exit, 64 px over the floor (the third tread 16 px wide, the hero hops from the second onto the fourth) |
| Jumps | 5 (`Forest3NewRoomsTest`) |
| Jump chain | 5 beside falling-stone (`Forest3NewRoomsTest`) |
| Purpose | The wolf makes him run and the magpie punishes the run: fight the wolf standing. Then a pit with a stone on the near lip and a cone on the far one: two stops. |
| Introduces | - |
| Develops | - |
| Combines | wolf + magpie: a hero who runs from the wolf runs into the cone, one who stands to fight gives the bird nothing to throw at; falling-stone + magpie: the stop for the stone is at the lip, and the cone asks for another one there |
| Repeats | crumble-support, proximity-thorn |
| Mastered route | 13.22 s from the entrance (was 11.62 s before #975; slowest start 16.17 s (19.70 s with the longer-warnings assist)) (`Forest3NewRoomsTest.wolfrunIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.58 s from any of them, and 13.45 to 19.10 s with the longer-warnings assist): stand for the wolf, jump its lunge and strike it in its recovery, stop short of the stone, stop for the cone, jump the pit, stop again, jump the thorn root; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the thorn root is about 10 s into the route. A hero who runs on past the wolf dies at every start (0 of 300), so does one who does not stop for the stone and one who does not stop for the cone at the pit (`Forest3NewRoomsTest.theWolfrunKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | magpie@18984, wolf@19072, falling-stone@19336, proximity-thorn@19488 |
| Beat time | 13.22 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | the two rotten logs and the perch behind them; no coin and no page |
| D26 | the exit is reachable: the floor runs under the logs and the perch to the pit, so nothing is lost with the logs, which stay fallen on the healer's return; the perch can be jumped onto from the floor; the pit is 64 px; the stone lands once; a magpie throws at a moving hero only |
| Hints | none (forest-3 has none, D33) |
| Landmark | two dead trees, a magpie on each |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 1040 px instead of 1200 and its objects lie up to 148 px further left, the cut being empty walks; the rotten support is two logs of 32 px, the one size the game has. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Crowned trees (D162) at x 18848 and 19596; between them the birds, the logs and the rock leave no place #975 (D271, D272): in place: four 16 px steps replace the flat stretch before the exit, the thorn root moved from x 19522 to 19488 and the second magpie went (it stood in 7 of 16 rooms, #975): 5 jumps, a chain of 5 beside the stone; the added stretch is +1.85 s only, the room sits at the 20 s cap. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D26, D72, D105, D158, D167, D220, D228, D229, D240, D271, D272 |

- `Room` (id 7630, `leaves` 10), `RoomStart` (id 7631) (18680, 256), `RoomExit` (id 7632) x 19680-19696, y 256-304.
- Floors (ids 7615, 7616) x 18672-19360 and x 19424-19712, top y 304; the perch (id 7624), a one-way platform x 19168-19264, top y 240; the stone's rock (id 7625) x 19312-19376, y 0-100; walls (ids 7617, 7618).
- `Magpie` (id 7619) x 18984, `trunk=left` on the snag (id 7620) x 18952; `Wolf` (id 7621) x 19072, `offNeg` 5, `offPos` 5; `FallingPlatform` (`skin=log`, ids 7622, 7623) x 19088 and x 19120, top y 240; `FallingStone` (`ahead`, id 7626) x 19336, its zone x 19220-19352; `Magpie` (id 7627) x 19448, `trunk=right` on the snag (id 7628) x 19496; `ThornRoot` (id 7629) x 19522, `zone` 64.

### forest-thicket

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 15 of 17 (992 px, 1.6 screens, x 19712-20704) |
| Role | combination |
| Shape | climb, a cliff top with a pit in it and a leg-hold before the exit |
| Jumps | 6 (`Forest3NewRoomsTest`) |
| Jump chain | 3 beside leg-hold (`Forest3NewRoomsTest`) |
| Purpose | A hedgehog stands just past the reach of a thorn arm, in a trench 48 px high: wake it from outside, enter while the arm rests, strike it soft. Then a lift rises under a second arm, and is left while that arm rests. |
| Introduces | - |
| Develops | - |
| Combines | bramble + hedgehog: the hero has to find the moment when the arm lies at rest and the hedgehog is soft, so he wakes it at the right point of the arm's clock; bramble + running-platform: the lift's top lies in the second arm's lane, so he boards it for the arm's rest |
| Repeats | redmob |
| Mastered route | 11.73 s from the entrance (was 10.60 s before #975; slowest start 18.13 s (18.55 s with the longer-warnings assist)) (`Forest3NewRoomsTest.thicketIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.50 s from any of them, and 11.02 to 17.92 s with the longer-warnings assist): wait for the arm's clock, wake the hedgehog, go in and strike it soft, jump out, jump to the lift, leave it in the second arm's rest, beat the RedMob; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second arm is about 8 s into the route. A hero who runs on into the trench dies at every start (0 of 300), so does one who waits for the arm alone and not for the hedgehog; one who waits for the hedgehog alone meets the arm at rest at 84 of 300, and one who rides the lift with no look at the second arm lives at 48 of 300: both are clocks, and some moments are lucky (`Forest3NewRoomsTest.theThicketKillsAHeroWhoLeavesOutAnyAnswer`) |
| Beats | bramble@19900, hedgehog@19980, running-platform@20310, bramble@20350, leg-hold@20536, redmob@20600 |
| Beat time | 11.73 (`Forest3NewRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the arms and the lift run on their clocks for good, a dead hedgehog stays dead, and the trench is left by a jump |
| Hints | none (forest-3 has none, D33) |
| Landmark | the lift that rises into the thorns |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 992 px instead of 1250, the cut being empty walks; the tunnel is a trench (floor y 336 under a rock), because the arm roots in a face at the floor; the lift rises 52 px to a cliff (top y 160) instead of 120 px, and is boarded from a one-way ledge, with a pit under it #975 (D271, D272): in place: a pit in the cliff top (x 20464 to 20512 area), a leg-hold at x 20528 and a pit before the exit: 6 jumps, a chain of 3 beside the leg-hold; +1.1 s only, the room sits near the 20 s cap. Measured with scripted heroes, 1200 start moments, not played by a person. |
| Decisions | D72, D89, D105, D167, D220, D221, D228, D271, D272 |

- `Room` (id 7944, `leaves` 10), `RoomStart` (id 7945) (19720, 256), `RoomExit` (id 7946) x 20672-20688, y 256-304.
- Floors (ids 7928 to 7932): x 19712-19872 and x 20128-20272, top y 304; the trench x 19872-20128, floor y 336, under the rock x 19920-20096, y 208-288 (id 7935), hung from the room's top by a stem x 19936-20064 (id 8615); a pit x 20272-20368; the cliff x 20368-20464, top y 160; x 20464-20704, top y 304; walls (ids 7933, 7934).
- `Bramble` (id 7936) x 19872-19968, `root=left`, `period` 3.25, `hold` 0.9; `Hedgehog` (id 7937) x 19974, stands still; the ledge (id 7939), a one-way platform x 20240-20304, top y 192; `Escalator` (id 7938) x 20304-20368, top y 192 to 244; `Bramble` (id 7940) x 20288-20368, floor line y 192, `root=right`, `period` 3.25, `hold` 0.9, `phase` 2.5; `RedMob` (id 7941) x 20592, `offNeg` 1, `offPos` 1.
- A tree: the trunk (id 7942) x 20184 under a broad fine crown (id 7943).

### forest-brow

| Field | Value |
| --- | --- |
| Level | forest-3, play order 4, room 16 of 17 (880 px, 1.4 screens, x 20704-21584): the last room of the level, whose checkpoint ends it; before D262 it was the last room before the boss, so the healer's door was its exit |
| Role | challenge |
| Shape | descent, the ground ends 48 px under the entrance bank (a ledge at y 272 after two risers of 16 px; it ended on the floor, y 304, behind a bump) |
| Jumps | 7 (`Forest3TrunkBRoomsTest`) |
| Jump chain | 3 beside hedgehog (`Forest3TrunkBRoomsTest`) |
| Purpose | The level's three new threats together: a trunk that sends the hero back to the hollow where the magpie's cone is about to fall, then a second trunk whose only hollow holds a hedgehog. |
| Introduces | - |
| Develops | - |
| Combines | rolling-trunk + magpie: the turn back to the hollow draws the cone into it, so the cone is spent before the trunk is sent; rolling-trunk + hedgehog: the only hollow is taken, so the hedgehog is stomped soft before the second trunk is sent; rolling-trunk + leg-hold: after the hollow two risers come a hop apart and the first tread carries a leg-hold the hop to the ledge clears |
| Mastered route | 17.22 s from the entrance (`Forest3TrunkBRoomsTest.browIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, and 15.73 s with the longer-warnings assist): up the first step into the magpie's sight, turn back to spend the cone, send the trunk, hide from it, up the hill, stop for the next cone, off the cliff onto the hedgehog before it rolls up, send the second trunk, hide, then out of the hollow and over the leg-hold's tread to the ledge in two hops, stopping for the cone between them; under the 20 s of D19. The 7 jumps counted include one repeat of a climb the route makes twice (the step at x 20936); 6 are distinct places, still over the level's 5 (review of PR 996, #975). |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second trunk is hidden from about 12 s into the route. A hero who does not spend the cone dies at every start (0 of 300, whether he turns at the line or up to 40 px past it), so does one who leaves the hedgehog in the second hollow, and one who hides from neither trunk (`Forest3TrunkBRoomsTest.theBrowKillsAHeroWhoLeavesOutAnyAnswer`). Running back is no answer (D244): a hero who hides from neither and stands on any spot he can reach behind a hollow dies at every one of the 1200 starts (`Forest3TrunkBRoomsTest.theTrunksLeaveNoPlaceBehindTheirHollows`) |
| Beats | rolling-trunk@21140, magpie@21200, hedgehog@21260, leg-hold@21410, rolling-trunk@21500 |
| Beat time | 17.22 (`Forest3TrunkBRoomsTest`) |
| First meeting | none required: nothing is introduced |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a trunk rolls once and is gone, a dead hedgehog stays dead, and the hollows and bumps are left by a jump; a magpie throws at a moving hero only |
| Hints | none (forest-3 has none, D33) |
| Landmark | the dead tree with the magpie between the two trunks |
| Status | new, [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the room is 880 px instead of 1400, the cut being empty walks; the magpie sits past the first trunk instead of before it, so that its sight opens 24 px before the first line and the turn back draws the cone; the entrance bank and the first trunk's hill are 80 px high with a sheer right side (D244); the hill begins before the line, at x 20960, so that its step at y 256, where the mist behind swallows a fallen cone, is far enough left for the contrast gate #975: the end after the second hollow is a stair of two risers a hop apart and a ledge at y 272 that carries the second trunk (it stands where it stood: y 240 in the file, x 21488), the exit (id 7972) moved from y 256 to y 224; a leg-hold (new id) on the first tread, x 21404, is the fifth beat (17.22 s over four beats was 4.3 s a beat). The magpie stays: the card's purpose is the three new threats together. Baseline was 5 jumps, chain 2, 15.77 s; now 7, chain 3, 17.22 s (15.73 s with the assist). A hero who ran blind passed 0 of 100 tries |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 7970, `leaves` 10), `RoomStart` (id 7971) (20712, 176), `RoomExit` (id 7972) x 21552-21568, y 256-304.
- Floors (ids 7947 to 7960, 8298, 8299): the entrance bank x 20704-20752, top y 224; the floor, top y 304, with the first trunk's hill, 16 px steps from x 20960 to its top y 224 at x 21024-21184 and a cliff, and a bump of 16 px steps, top y 272 at x 21488-21536; the hollows (ids 7949, 7955) x 20816-20848 and x 21248-21280, floor y 352; walls (ids 7961, 7962).
- `RollingTrunk` (id 7963) x 21136, `trigger` 21000; `Magpie` (id 7964) x 21183, y 120, `trunk=right` on the snag (id 7965) x 21231; `Hedgehog` (id 7966) x 21252, in the second hollow; `RollingTrunk` (id 7967) x 21488, `trigger` 21352.
- A tree: the trunk (id 7968) x 20928 under a broad mirrored crown (id 7969).

### forest-boss

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 19 of 19 (after `forest-flight`; x 2560-3008 as before D243; moved from `forest-3` with [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959), D262; the healer's door is the exit of `forest-flight`) |
| Role | boss |
| Shape | arena |
| Purpose | The Forest boss. |
| Introduces | boss |
| Develops | flying-beetle: summoned by the boss, it has no line to read, it follows the hero and dives one at a time, so the platforms are the shelter |
| Combines | - |
| Mastered route | 29.32 s unempowered with no charges, 6.77 s with the elixir (3.65 s before #874's x5, three sword hits instead of two; 30.48 s before D175's beetle summon, which the sword fight now meets; 26.87 s before D174's treant, its reach and its platform lift, which the sword fight now meets; 29.20 and 3.65 s before D172; 27.12 and 3.37 s before D169) (`BossFightRouteTest`: a scripted hero with real input, from the arrival at the entrance to the boss's defeat; 10.55 s with six fireballs, resupplied by the test). The row stays the scripted hero's time: timing mastered player runs was dropped by the author, 2026-12-05 ([#384](https://github.com/jlogicgames/edgard_in_kimeria/issues/384), closed as not planned) |
| First learning | not measured (#135) |
| Retry cost | the whole fight, from the chamber entrance with the boss on its throne (29.32 s scripted, unempowered) |
| Status | D72 audit 2026-11-16: keep. 2026-11-28: the boss gained three attacks and poise (#625, D157). 2026-12-01: the boss became a treant at twice the size with a fourth attack, the platform lift; the four platforms are `BossLift` objects (#699, D174). 2026-12-01: every third special is a summon of three flying beetles (#713, D175) |
| Decisions | BOSS.md, D243, D157, D174, D175 |

## forest-4 (play order 5)

### forest-hush

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 1 of 18 (1200 px, 1.9 screens, x 3200-4400) |
| Role | combination |
| Shape | ledges, a ledge 32 px high in the owl's sight and a stair of three 16 px steps beside the snail |
| Purpose | Meet the owl: cross its sight in two hops made while its eyes are shut, freeze when the lids stir, then climb a stair of three steps under the snail's line and wait out a leading stone. |
| Introduces | owl |
| Develops | - |
| Combines | owl + proximity-thorn: the ledge and the thorn root both stand in the owl's sight, so every move is made in a spell of dark and the root's trigger is taken in one of them; snail + falling-stone: the stair stands in the snail's line, so it is climbed in the reload, and the leading stone's shards lie beyond the stair |
| Repeats | yellowmob |
| Mastered route | 14.98 s from the entrance (`Forest4RoomsTest.hushIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.23 s from any of them, and 15.40 to 19.05 s with the longer-warnings assist): a stop short of the owl's sight, two hops in its dark spells, the stair in the snail's reload, the wait for the leading stone, the yellow mob struck down |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who does not look at the owl dies at every start (0 of 300) and one who walks on under the leading stone dies at every start (0 of 300) (`Forest4RoomsTest.hushKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | owl@3590, proximity-thorn@3718, snail@3900, falling-stone@4170, yellowmob@4330 |
| Beat time | 14.98 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside snail (`Forest4RoomsTest`) |
| First meeting | owl: beat 1, pocket at x 3264, on the entrance floor, 362 px from the bird, out of its 256 px of sight: it stands on its bough with its eyes shut and open in turn and never dives (`FirstMeetingPocketTest.forest4HushTheOwl`, acting `OPEN`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the stone falls once and is spent, the snail reloads, and the yellow mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The pit in the owl's sight is a ledge 32 px high; a stair of three 16 px steps stands beside the snail and a stump 32x24 before the last stone (the jumps of D271); the slab is 68 px wide, 64 px clear of the thorn root; the owl stands at x 390 and the thorn root at x 518 (the first-meeting pocket, D105). Dropped for time: 150 px. |
| Landmark | the owl on its bough over the first ledge |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1200 px instead of 1350 (the draft measured over 20 s with the jumps D271 asks for); the pit in the owl's sight is a ledge 32 px high and the slab over the snail's line is 68 px wide, 64 px clear of the thorn root; a stair of three 16 px steps stands beside the snail, and a stump block 32x24 before the last stone, for the jumps and the shape; the owl stands at x 390 (the draft's x 560) so that the entrance is out of its sight, and the thorn root at x 518 (the draft's 640 less the shift) lies 96 px from the owl's body for the pocket of the first meeting (D105). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two crowned trees (D162, #1033), x 3456 and x 4272. |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9300, `leaves` 10), `RoomStart` (id 9301) (3208, 256), `RoomExit` (id 9302) x 4368-4384, y 256-304.
- Floors: x 3200-3470 top y 304, the ledge x 3470-3566 top y 272, x 3566-3930 top y 304, the stair x 3930-3978 top y 288, x 3978-4026 top y 272 and x 4026-4074 top y 256, x 4074-4400 top y 304; the slab x 3798-3866, y 240-256; the stump x 4240-4272 top y 280; walls (ids 9303, 9304).
- `Owl` (id 9314) x 3590, y 112, on the snag (id 9315) x 3558; `ThornRoot` (id 9316) x 3718; `Snail` (id 9317) x 3900; `FallingStone` (id 9318) x 4170, `ahead`; `YellowMob` (id 9319) x 4330, `offNeg` 2, `offPos` 2.
- Trees (#1033): the trunk (id 9320) x 3456 under a mirrored fine broad crown (id 9321), and the trunk (id 12325) x 4272 under a fine round crown (id 12326).

### forest-eaves

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 2 of 18 (1200 px, 1.9 screens, x 4560-5760) |
| Role | combination |
| Shape | pits, two pits crossed by a rotten log each, with an islet between |
| Purpose | Cross two pits on rotten logs in the owl's dark, freeze on an islet under a swarm that rises and falls, jump a low bat and wait for a leading stone. |
| Introduces | - |
| Develops | owl: the sight is crossed by hops from log to islet and from islet to log, two in a spell of dark, never a wait on a log |
| Combines | owl + crumble-support: a log gives way under a hero who stands on it, so the hops run in one spell of dark and every stop is on the ground or the islet; mosquito-swarm + owl: the swarm rises over the islet, so the hero stands on its left half and crosses while it is high; bat-enemy + falling-stone: the low bat is jumped, and a leading stone lands beyond it |
| Mastered route | 12.70 s from the entrance (`Forest4RoomsTest.eavesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.60 s from any of them, and 12.92 to 19.80 s with the longer-warnings assist, the waits for the owl and the swarm included): a stop on the ground short of the pit, log and islet in one spell of dark, a wait for the swarm, islet and log and ground in the next, two blocks, the low bat jumped, the leading stone |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 15 s into the route. A hero who does not look at the owl dies at every start (0 of 300) and one who walks into the low bat dies at every start (0 of 300) (`Forest4RoomsTest.eavesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | owl@4890, crumble-support@4968, mosquito-swarm@5140, crumble-support@5232, bat-enemy@5440, falling-stone@5680 |
| Beat time | 12.70 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside mosquito-swarm (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the logs in `forest-2`, the swarm in `forest-hollow` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the swarm rises and falls without end, the logs stand again when the room is entered again, and the stone falls once and is spent |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | Two rotten logs, not four (one dark spell holds two jumps), the islet 528-648; the owl at x 330 so the second chain is out of its sight; the swarm over the islet's right half; the vertical bat became a low horizontal bat at y 272 that is jumped (the vertical one never killed a walker); two blocks 32x24 for the jumps; the RedMob is cut. |
| Landmark | the owl over two rotten logs and a swarm over the islet |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1200 px instead of 1250; two rotten logs instead of four (a dark spell holds two jumps at most and a jump takes 0.9 s); the islet is 120 px wide; the owl stands at x 330 (the draft's x 640) so that the second chain is out of its sight and the entrance holds a pocket; the swarm hangs over the islet's right half; the vertical bat became a low horizontal one that is jumped (the vertical bat kept the owl's phase and never killed a walker); two blocks 32x24 were added for the jumps of D271; the RedMob at the end is cut (time). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 4816 (#1033). |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9322, `leaves` 10), `RoomStart` (id 9323) (4568, 256), `RoomExit` (id 9324) x 5728-5744, y 256-304.
- Floors: x 4560-4900 and x 5088-5208 (the islet) and x 5308-5760 top y 304, the pits between; blocks 32x24 at x 5344 and x 5532 (top y 280); walls (ids 9325, 9326).
- `FallingPlatform` (ids 9332, 9333) x 4968 and x 5232, y 320, logs; `Owl` (id 9334) x 4890, y 104, on the snag (id 9335) x 4858; `MosquitoSwarm` (id 9336) x 5140, `isVertical`, `offPos` 5.25; `Bat` (id 9337) x 5440, y 288, horizontal, `offPos` 3; `FallingStone` (id 9338) x 5680, `ahead`.
- A tree: the trunk (id 9339) x 4816 under a mirrored round crown (id 9340) (#1033).

### forest-noose

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 3 of 18 (1250 px, 2 screens, x 5920-7170) |
| Role | combination |
| Shape | bumps, two stumps and a step 16 px up over the floor |
| Purpose | Meet the snare: jump the loop, jump the loop under the hive's curtain in its calm, and hold for the jaws; the last snare lies behind a low bat that is jumped. |
| Introduces | snare |
| Develops | - |
| Combines | snare + hanging-hive: a hero hung in the loop under the hive is stung, so the loop is jumped in the hive's calm and never walked into; snare + leg-hold: the loop lies a stride from the jaws, so the landing waits for the jaws to shut; bat-enemy + snare: the low bat flies over the loop's approach and is jumped |
| Mastered route | 13.35 s from the entrance (`Forest4RoomsTest.nooseIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 18.20 s from any of them, and 14.18 to 19.10 s with the longer-warnings assist, the waits for the hive, the jaws and the bat included): the first loop jumped, the hive's calm and the second loop, a stump and a step up, the jaws, the bat and the last loop |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who walks into the loop under the hive dies at every start (0 of 300), one who does not wait for the jaws dies at every start (0 of 300) and one who walks into the bat dies at every start (0 of 300) (`Forest4RoomsTest.nooseKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | snare@6120, snare@6402, hanging-hive@6402, leg-hold@6600, snare@6672, leg-hold@6750, bat-enemy@6920, snare@7000 |
| Beat time | 13.35 (`Forest4RoomsTest`) |
| Jumps | 7 (`Forest4RoomsTest`) |
| Jump chain | 4 beside snare (`Forest4RoomsTest`) |
| First meeting | snare: beat 1, pocket at x 6132, standing in the first loop on safe floor, nothing lethal within 96 px (the pit is 188 px away): the tree whips up and holds him, harmless, and lets him down at 3 s (`FirstMeetingPocketTest.forest4NooseTheSnare`, acting `HELD`) |
| Optional | none; no coin and no page. The decoy portal of `forest-noose-den` ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16 @232, @160 and @88, the portal on the top one), off the mastered route |
| D26 | the exit is reachable: the snare never kills by itself and a hung hero is let down at 3 s (D251), the hive and the jaws run on their clocks, and the bat never stops |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | Two stumps 32x24 (x 540 and 1130) and the hive at y 104 with a curtain of 0.9 s in a period of 3.6 s; the bat is low and horizontal, jumped before the last snare (it hung at the hanging height in the drawing and left no way to dodge it in a jump). Jumps 7, chain 4. |
| Landmark | the hive over the bent tree |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1250 px instead of 1300; two stump blocks 32x24, one after the loop under the hive (the chain pit, loop, stump, step) and one that the last loop is jumped onto (x 7050); the hive's period is 3.6 s and its curtain 0.9 s and it hangs at y 104 (higher, it read against the cloud at the contrast gate); the bat is low and horizontal at x 6920-6984 and is jumped before the last snare (the draft's bat at hanging height could not be dodged by a jump). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Three trees since #1033 (D162): the crownless trunk x 6394 and two crowned, x 6296 and x 6808. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the portal of `forest-noose-den` stands on three stacked one-way ledges at room x 16; the foreground `near-fern` and `rise-reeds` moved 112 px left so that none covers a ledge (rule B). |
| Decisions | D72, D105, D220, D221, D228, D251, D271, D272 |

- `Room` (id 9341, `leaves` 10), `RoomStart` (id 9342) (5928, 256), `RoomExit` (id 9343) x 7138-7154, y 256-304.
- Floors: x 5920-6320 top y 304, the pit x 6320-6368, x 6368-6540 top y 304, x 6540-6820 top y 288, x 6820-7170 top y 304; the stump x 6460-6492 and x 7050-7082 top y 280; walls (ids 9344, 9345).
- `Snare` (ids 9352, 9353, 9357, 9359) x 6120, 6402, 6672 and 7000, bend left; `HangingHive` (id 9354) x 6402, y 104, `period` 3.6, `curtain` 0.9; `LegHold` (ids 9356, 9358) x 6600 and x 6750; `Bat` (id 9360) x 6920, y 288, horizontal, `offPos` 4.
- Trees: the trunk (id 9355) x 6394, crownless; since #1033 the trunk (id 12327) x 6296 under a round crown (id 12328) and the trunk (id 12329) x 6808 under a fine droop crown (id 12330).

### forest-pebble

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 4 of 18 (1100 px, 1.7 screens, x 7344-8444) |
| Role | combination |
| Shape | pits, two steps and a gap before a ledge |
| Purpose | Cross the owl's sight in two spells of dark with a plain stone in the way of every stop, then stop short of a leading stone's shards, outside the column of the plain stone that stands over the place one would stand. |
| Introduces | - |
| Develops | - |
| Combines | owl + falling-stone: the owl forbids movement while its eyes are open and the plain stone forbids standing in its column, so the hero stands only on the safe floor between the columns; falling-stone + falling-stone: the leading stone's shards lie beside a plain stone's column, so the place to wait for it is short of that column |
| Mastered route | 11.80 s from the entrance (`Forest4RoomsTest.pebbleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 15.78 s from any of them, and 12.20 to 16.58 s with the longer-warnings assist): two hops up the steps outside the owl's sight, the gap and the first two stones in the first spell of dark, the thorn root and the step in the second, a stop short of the plain stone while the leading one lands, the last thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second spell of dark ends about 9 s into the route. A hero who does not look at the owl dies at every start (0 of 300), one who runs on into the leading stone dies at every start (0 of 300) and one who stands under the plain stone beside its shards dies at every start (0 of 300) (`Forest4RoomsTest.pebbleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | falling-stone@7694, owl@7860, proximity-thorn@7994, falling-stone@8194, proximity-thorn@8336 |
| Beat time | 11.80 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the stones in `forest-0-stone` and `forest-gate` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: a stone falls once and is spent, the owl shuts its eyes every 4 s, and every stop the route needs lies between the columns |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The beetle is cut (a runner always escapes it); the entrance is two 16 px stairs and a gap, out of the owl's sight (owl x 510, y 136); two thorn roots (x 650, 992) give the jumps; the leading stone's zone starts 136 px ahead of it; a ledge 760-900 @ 288. |
| Landmark | the owl over a floor of stone columns |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1100 px instead of 1300 and the beetle at its end is cut (a beetle that bursts after a runner has gone by is no obstacle, and the room had no time for it); the pit at the entrance is three steps and a gap (the chain of three jumps D271 asks for stands outside the owl's sight, so it costs no spell of dark); the owl stands at x 510 so that its sight (x 270 to 782) is crossed in two spells; two thorn roots instead of the stone at the pit, to give the jumps; the leading stone's zone starts 136 px before its column (a drop of 288 px, `docs/TRAPS.md`). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). Two crowned trees (D162, #1033), x 7528 and x 8328. |
| Decisions | D72, D105, D220, D228, D229, D250, D271, D272 |

- `Room` (id 9361, `leaves` 10), `RoomStart` (id 9362) (7352, 256), `RoomExit` (id 9363) x 8412-8428, y 256-304.
- Floors: x 7344-7534 top y 304, the steps x 7534-7566 top y 288 and x 7566-7598 top y 272, the gap x 7598-7646, the floor x 7646-8104 top y 304, the ledge x 8104-8244 top y 288, x 8244-8444 top y 304; walls (ids 9364, 9365).
- `Owl` (id 9372) x 7854, y 136, on the snag (id 9373) x 7822; `FallingStone` (ids 9374, 9375) x 7694 and x 7794, plain; `ThornRoot` (id 9376) x 7994; `FallingStone` (id 9377) x 8194, plain, and (id 9378) x 8224, `ahead`; `ThornRoot` (id 9379) x 8336.
- Trees (#1033): the trunk (id 9380) x 7528 under a mirrored broad crown (id 9381), and the trunk (id 12331) x 8328 under a mirrored fine round crown (id 12332).

### forest-roots

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 5 of 18 (1160 px, 1.8 screens, x 8608-9768) |
| Role | combination |
| Shape | shelves, two one-way shelves above the floor for the Mushroom |
| Purpose | Cross the owl's sight in two spells of dark by a row of three stumps, draw a beetle from the near side of a lance root, jump the pit under the bat when it is low and the thorn root after it. |
| Introduces | - |
| Develops | owl: the sight is crossed by jumps from stump to stump, three in a row between two stops, not by walking |
| Combines | beetle + clocked-column: the way back from a committed beetle ends at a lance root, so the beetle is drawn from the near side of the burl and the burl's column is left clear |
| Mastered route | 12.25 s from the entrance (`Forest4RoomsTest.rootsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.27 s from any of them, and 14.25 to 19.70 s with the longer-warnings assist, the waits for the lance root and the bat included): a stump, then three stumps in one spell of dark, the lance root in its calm, the beetle drawn and left to burst, the pit when the bat is low, the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 12 s into the route. A hero who does not look at the owl dies at every start (0 of 300), one who goes past the beetle undrawn dies at every start (0 of 300), and one who jumps the pit without a look at the bat dies from about half of the moments tried (1800 of 3600 pass, a rhythm obstacle as the lance root is) (`Forest4RoomsTest.rootsKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | owl@9020, clocked-column@9348, beetle@9428, bat-enemy@9528, proximity-thorn@9648 |
| Beat time | 12.25 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside owl (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the lance root in `forest-fissure`, the beetle in `forest-quill`, the bat and the thorn root earlier still |
| Optional | the Mushroom (id 95) on the lower shelf, x 9336 (y 160), reached from the floor by a rotten log and that shelf (`Forest4RoomsTest.rootsMushroomIsReachable`, from sixteen starts); not on the required route; what crumbles on the way stands again when the room is entered again The cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 8624-8688 @232, x 8624-8720 @160 and x 8624-8752 @88, ids 11380-11382), nothing is on them; the cave is `forest-roots-cave` |
| D26 | the exit is reachable: each stone and stump is solid, the lance root sinks every period, the beetle bursts once and the bat never stops; the Mushroom is a pickup, never required |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The lance root stands out of the owl's sight at x 740; four stumps; the beetle at x 820; the pit 880-928 holds a vertical bat (x 920) that straddles its far edge; the Mushroom lies on the lower of two one-way shelves, reached by a rotten log (`Forest4RoomsTest.rootsMushroomIsReachable`, within 30 s from every start). The drawing's right ledge and the cave's portal are not built: they wait for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960). |
| Landmark | the row of three stumps under the owl, and the Mushroom on the high shelf over the beetle |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1160 px instead of 1350; the lance root stands out of the owl's sight (a root and an owl keep different clocks, so a crossing in its calm would stop the hero in the owl's open eyes under the longer-warnings assist); the pit under the owl is three stumps (the D271 chain); the beetle stands between the lance root and the pit, not between two roots; the owl stands at x 400 so that its sight (x 160 to 672) is crossed in two spells; the Mushroom lies on the lower of two one-way shelves (the upper holds nothing: the moon of the sky layer, fixed at the screen's right edge, lowers a pickup's outline there at the contrast gate), reached by a rotten log (the draft's three logs would put a second crumbling step in the way). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 8712. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave's portal stands on three stacked ledges over the entrance (it was not built before). The tree moved right for the ledges: the trunk (id 9402) x 8848 under a round crown (id 9403, 160 x 144, x 8776), because the broad crown over x 8608-8832 covered their place; the first foreground fern moved from x -88 to -200 (rule B). |
| Decisions | D72, D105, D220, D228, D229, D250, D271, D272 |

- `Room` (id 9382, `leaves` 10), `RoomStart` (id 9383) (8616, 256), `RoomExit` (id 9384) x 9736-9752, y 256-304.
- Floors: x 8608-9488 top y 304, the pit x 9488-9536, x 9536-9768 top y 304; stumps (blocks) 32x24 at x 8808, 9048, 9138 and 9228; shelves (`Platform`, ids 9393, 9394) x 9320-9384 top y 176 and x 9400-9464 top y 112; walls (ids 9385, 9386).
- `Owl` (id 9395) x 9008, y 96, on the snag (id 9396) x 8976; `Lance Root` (id 9397) x 9348, period 4.0; `Beetle` (id 9398) x 9428, `offPos` 2; `FallingPlatform` (id 9399) x 9276, y 240, a log; `Bat` (id 9400) x 9528, y 190 to 290; `ThornRoot` (id 9401) x 9648; the Mushroom (id 95) x 9336, y 160.
- A tree: the trunk (id 9402) x 8712 under a broad crown.

### forest-gorge

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 6 of 18 (1168 px, 1.8 screens, x 9936-11104) |
| Role | combination |
| Shape | rise, three steps up from the floor after the platform, so the room ends 48 px higher than it began |
| Purpose | Ride a running platform under a swinging thorn vine by walking back from the vine, climb the steps, and cross a pit by a rotten log when the bat under it is low. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + thorn-vine: the vine swings through the platform's whole ride, so the hero boards at the near end, walks on the plank with the vine's swing and leaves at the far end; crumble-support + bat-enemy: the rotten log gives only a moment to leave, so the hero takes the log only when the bat under it is low |
| Repeats | bat-enemy, proximity-thorn |
| Mastered route | 14.40 s from the entrance (`Forest4RoomsTest.gorgeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 19.05 s from any of them, the same with the longer-warnings assist, the waits for the platform and the bat included): board the platform as it comes back, walk back from the vine, leave at the far end, three steps, the pit by the log when the bat is low, the thorn root |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who rides the platform standing dies at every start (0 of 300) and one who leaves the log without a look at the bat dies from two starts in three (94 of 300 pass: a rhythm obstacle, as the bat of `forest-roots`) (`Forest4RoomsTest.gorgeKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | running-platform@10220, thorn-vine@10304, crumble-support@10732, bat-enemy@10828, proximity-thorn@10976 |
| Beat time | 14.40 (`Forest4RoomsTest`) |
| Jumps | 8 (`Forest4RoomsTest`) |
| Jump chain | 4 beside thorn-vine (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the platform, the vine, the rotten log, the bat and the thorn root were all met in `forest-1` to `forest-3` |
| Optional | the Bat ingredient (id 94) on the one-way shelf, x 10672, reached from the floor by a rotten log and the shelf (`Forest4RoomsTest.gorgeBatIsReachable`, from sixteen starts); not on the required route; what crumbles on the way stands again when the room is entered again |
| D26 | the exit is reachable: the platform and the vine repeat for ever and the platform comes back to the near bank, the steps are solid and the bat never stops; the Bat is a pickup, never required |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | One running platform with 96 px of travel, not two; the vine hangs at y 204 and its period is the platform's cycle, so a rider always meets it; **the magpie and its cone are cut** (its snag is 200 px tall and reaches the moon on every floor above 304); one rotten log with a vertical bat over a pit that straddles the far edge; three steps up make the room end 48 px higher; the Bat lies on a one-way shelf over the steps, reached by a rotten log (`Forest4RoomsTest.gorgeBatIsReachable`, within 30 s from every start). |
| Landmark | the vine swinging over the platform, and the Bat on the high shelf over the steps |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: the magpie is cut (a magpie's snag stands 200 px tall, so on the steps' floor its top lies at y 56 and reads against the moon at the screen's edge, which the contrast gate refuses at every x tried, and a magpie nearer the start would throw its cone on the moving plank); 1168 px instead of 1400; one running platform instead of two, 96 px of travel, and the vine hangs 204 px high over it as in `forest-swing` (the draft's vine at y 40 hung out of reach); the vine's period equals the platform's cycle (3.84 s) so that a hero who stands on the plank meets it at every start; one rotten log with a vertical bat over the pit instead of two logs (the draft's bat crossed the log's column, which the contrast gate refuses); three 16 px steps up (shape rise and the D271 jumps); the Bat lies on a one-way shelf over the steps, reached by a rotten log. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 10176 (#1033). |
| Decisions | D72, D105, D220, D228, D229, D271, D272 |

- `Room` (id 9404, `leaves` 10), `RoomStart` (id 9405) (9944, 256), `RoomExit` (id 9406) x 11072-11088, y 208-256.
- Floors: x 9936-10204 top y 304, the pit x 10204-10396, x 10396-10444 top y 304, the steps x 10444-10492 top y 288 and x 10492-10540 top y 272, x 10540-10716 top y 256, the pit x 10716-10836, x 10836-11104 top y 256; the vine's rock x 10276-10356, y 0-192; walls (ids 9407, 9408).
- `Escalator` (id 9417) x 10220, y 272, 64 px wide, `offPos` 3 (its left edge runs to x 10316); `ThornVine` (id 9418) x 10304, y 204, `amplitude` 50, `period` 3.84, `phase` 2.3, `tether` 12; `FallingPlatform` (id 9419) x 10628, y 192, a log, and (id 9420) x 10732, y 256, a log; `Bat` (id 9421) x 10828, y 142 to 242; `ThornRoot` (id 9422) x 10976; the Bat ingredient (id 94) x 10696, y 112 on the one-way shelf (id 9416) x 10672-10736, top y 128.
- A tree: the trunk (id 9423) x 10176 under a mirrored fine round crown (id 9424) (#1033).

### forest-midges

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 7 of 18 (1300 px, 2 screens, x 11264-12564) |
| Role | combination |
| Shape | descent, the floor steps down 32 px after the stump and ends 48 px lower than it began |
| Purpose | Jump the first loop only while the swarm that sinks through the hanging place is low, jump the loop in the snail's sight, hop the low swarm and the last loop, then the pit. |
| Introduces | - |
| Develops | - |
| Combines | snare + mosquito-swarm: a hero hung in the loop is stung when the swarm sinks through the hanging place, and a hero in the air over the loop is stung when it is high, so the loop is jumped while the swarm is low; snare + snail: the second loop lies in the snail's sight, a hero hung in it hangs above the gob and is let down at 3 s; mosquito-swarm + snail: the low swarm lies beyond the snail, so the snail is killed from a safe stand before the swarm is hopped |
| Repeats | snare, mosquito-swarm, snail, leg-hold |
| Mastered route | 12.77 s from the entrance (`Forest4RoomsTest.midgesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.07 s from any of them, and 13.60 to 17.90 s with the longer-warnings assist, the wait for the swarm, the gob and the snail included): the first loop when the swarm is low, a stump, the second loop, the snail from a stand where its gob can be hopped, the low swarm, the last loop, the pit and the jaws, which are crossed shut |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 13 s into the route. A hero who walks into the loops dies at every start (0 of 300), one who walks into the low swarm dies at every start (0 of 300), one who does not wait for the jaws dies at every start (0 of 300), and one who jumps the first loop without a look at the sinking swarm passes 188 of 300 starts, a rhythm obstacle (`Forest4RoomsTest.midgesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | snare@11560, mosquito-swarm@11564, snare@11764, snail@11994, mosquito-swarm@12084, snare@12254, leg-hold@12474 |
| Beat time | 12.77 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside mosquito-swarm (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the snare was met in `forest-noose`, the swarm in `forest-hollow` and the snail in `forest-1` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the snare never kills by itself and a hung hero is let down at 3 s (D251), the swarm and the snail run on their own clocks, and the pit is 48 px wide |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The swarm over the first loop sinks only 72 px (a hung hero is always stung); the snail's sight begins at the second loop's edge (snare x 500, snail x 730); the hollow at y 336 is a floor step of 32 px and the room ends 48 px lower; the third swarm is low and horizontal and hopped; the loop at y 336 and the YellowMob are cut; two stumps and a leg-hold after the pit were added. |
| Landmark | the swarm over the first loop |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1300 px as drafted, the floor 288, 320 and 336 high (descent) instead of 304 and 336; two stump blocks 32x24 (x 11364 and x 11624) for the jumps of D271 and a leg-hold at x 12474 after the pit, crossed shut (a hero who ran blind passed 2 of 100 tries without it); the swarm over the first loop sinks only 72 px (y 184 to 256) so that a hero hung in the loop is always stung within the 3 s of the hold; the third swarm is a low horizontal one at x 12084 to 12100 that is hopped, instead of one at the hanging height (a swarm that hangs over the last loop cannot be crossed by a jump); the draft's loop at y 336 and the YellowMob are cut for time. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 11368. |
| Decisions | D72, D105, D220, D228, D271, D272 |

- `Room` (id 9425, `leaves` 10), `RoomStart` (id 9426) (11272, 240), `RoomExit` (id 9427) x 12532-12548, y 288-336.
- Floors: x 11264-11724 top y 288, x 11724-12354 top y 320, the pit x 12354-12402, x 12402-12564 top y 336; the stumps x 11364-11396 and x 11624-11656 top y 264; walls (ids 9428, 9429).
- `Snare` (ids 9435, 9437, 9440) x 11560, 11764 and 12254, bend left; `MosquitoSwarm` (id 9436) x 11564, y 184 to 256, vertical, and (id 9439) x 12084, y 296, horizontal, `offPos` 1; `Snail` (id 9438) x 11994; `LegHold` (id 9441) x 12474, y 320.
- A tree: the trunk (id 9442) x 11368 under a broad crown (id 9443).

### forest-warren

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 8 of 18 (1290 px, 2 screens, x 12736-14026) |
| Role | combination |
| Shape | tunnel, two ceilings 48 px over the floor (x 13096-13256 and x 13556-13716) with a hedgehog under each |
| Purpose | Cross shut jaws, strike a hedgehog soft under a low ceiling, hop stump and pit under the flying beetle's line, strike the second hedgehog, wait for the leading stone, and jump the last pit. |
| Introduces | - |
| Develops | - |
| Combines | leg-hold + hedgehog: the jaws lie at the first tunnel's mouth, so the hero crosses them shut and then strikes the hedgehog as it unrolls, where the ceiling leaves no room to jump; flying-beetle + hedgehog: the beetle's line lies between the two tunnels, over a stump and a pit, so the hero hops them in its sight and never stands still under it |
| Repeats | leg-hold, hedgehog, flying-beetle, falling-stone |
| Mastered route | 15.50 s from the entrance (`Forest4RoomsTest.warrenIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.18 s from any of them, and 17.17 to 17.18 s with the longer-warnings assist, the waits for the jaws, the hedgehogs and the stone included): a stump and a pit, the jaws, the first hedgehog, a stump, a pit and a stump, the second hedgehog, the leading stone and the last pit |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 15 s into the route. A hero who does not wait for the jaws, one who walks on into the hedgehogs, one who does not wait for the leading stone and one who stands in the flying beetle's line all die at every start (0 of 300 each, `Forest4RoomsTest.warrenKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | leg-hold@13026, hedgehog@13186, flying-beetle@13436, hedgehog@13636, falling-stone@13846 |
| Beat time | 15.50 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside flying-beetle (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the leg-hold, the hedgehog, the flying beetle and the stone were met in `forest-1` to `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the jaws shut, the hedgehogs unroll in their cycle, the beetle is a dive that a hero who keeps moving leaves behind, the stone falls once, and the pits are 48 px wide |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The ground is no longer flat: three pits and three stumps (D271); the first ceiling is 160 px, not 200; the flying beetle hangs 64 px over the floor on a 48 px line between the tunnels; the YellowMob is cut; the leading stone's zone is 152 px. |
| Landmark | the low ceilings with a hedgehog under each |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1290 px instead of 1300; the ground is no longer flat: two pits (x 12906-12954 and x 13376-13424, then x 13886-13934) and three stump blocks 32x24 give the jumps of D271, both tunnels are 160 px long (the draft's first was 200); the flying beetle's line is 48 px (shorter lines read against the stump or the crown at the contrast gate), over the stretch between the tunnels (not at a tunnel's mouth, where its frame would cross the ceiling), and it hangs 64 px over the floor, lower than the draft's y 228; the YellowMob is cut for time; the leading stone's zone is 152 px (a shorter one let a hero walk on at every start). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 13036. |
| Decisions | D72, D105, D220, D228, D271, D272 |

- `Room` (id 9444, `leaves` 10), `RoomStart` (id 9445) (12744, 256), `RoomExit` (id 9446) x 13994-14010, y 256-304.
- Floors: x 12736-12906, x 12954-13376, x 13424-13886 and x 13934-14026 top y 304, the pits between them; the stumps x 12806-12838, x 13286-13318 and x 13478-13510 top y 280; the ceilings x 13096-13256 and x 13556-13716, y 176-256; walls (ids 9447, 9448).
- `LegHold` (id 9458) x 13026; `Hedgehog` (ids 9459, 9461) x 13186 and x 13636; `FlyingBeetle` (id 9460) x 13436, y 208, `offNeg` 3; `FallingStone` (id 9462) x 13846, striking ahead.
- A tree: the trunk (id 9463) x 13036 under a broad crown (id 9464).

### forest-pack

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 9 of 18 (1000 px, 2 screens, x 14192-15192) |
| Role | combination |
| Shape | rise, the floor climbs 64 px in four 16 px steps at the end (y 304 to 240) |
| Purpose | Jump a thorn root, stop in front of a stump with a wolf that answers a swing, jump its lunge so it runs under the hero into the stump and land on its back while it recovers, wait for the leading stone, climb four steps and strike the YellowMob. |
| Introduces | - |
| Develops | wolf: the stump behind the hero stops the lunge where he can land on the wolf's back (D165), the answer the plain floor does not give (it runs on 118 px past him) |
| Combines | wolf + proximity-thorn: the root lies before the stump, so he jumps it and then must stand still, in the wolf's sight, for the fight |
| Repeats | proximity-thorn, wolf, falling-stone, yellowmob |
| Mastered route | 12.35 s from the entrance (`Forest4RoomsTest.packIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.85 s from any of them, and 12.77 to 18.27 s with the longer-warnings assist, the wait for the wolf and for the stone included; how long he waits depends on where the wolf trots when he arrives): the root, the stump, the stand, the jump of the lunge and the stomp, the leading stone, four steps and the YellowMob |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last step is made about 12 s into the route. A hero who stands and does not jump the lunge, one who runs on past the wolf, one who does not wait for the leading stone and one who walks into the thorn root all die at every start (0 of 300 each, `Forest4RoomsTest.packKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | proximity-thorn@14342, wolf@14650, falling-stone@14712, yellowmob@15132 |
| Beat time | 12.35 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 4 beside yellowmob (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the wolf, the thorn root, the stone and the YellowMob were met in `forest-1` to `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the wolf's lunge is a fixed line that a jump clears and the stump stops, its recovery lasts 0.5 s, the stone falls once, and the steps are 16 px |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The plain stone, the perch, the pit and **both snares are cut** (a snare alone is harmless out of the wolf's reach); a thorn root takes the first snare's place and a stump behind the hero's stand is the wolf's answer: the lunge runs under a jump and stops against it, and the hero lands on the wolf while it recovers (D165); the floor climbs 64 px in four steps with the YellowMob on top. |
| Landmark | the stump with the wolf's range beyond it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1000 px instead of 1350 (the wolf's wait made the draft 23 s); the wolf's range is x 14522-14682 (the draft's 420) and the plain stone, the perch, the pit and both snares are cut: a snare under a wolf that bays out of reach was not lethal (the hung hero passed 300 of 300), and the second beat is a thorn root instead; a stump 32x24 stands 66 px short of the wolf's range, the answer the draft's flat floor lacked (the wolf runs 118 px past a hero who jumps its lunge and the swing at its wind-up makes it hop back: 364 of 1200 starts hung for ever); the floor climbs 64 px in four steps (D271 jumps) and the YellowMob stands on top. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 14296. |
| Decisions | D72, D105, D115, D158, D165, D220, D228, D271, D272 |

- `Room` (id 9465, `leaves` 10), `RoomStart` (id 9466) (14200, 256), `RoomExit` (id 9467) x 15160-15176, y 192-240.
- Floors: x 14192-14944 top y 304, then four steps x 14944-14992 top y 288, x 14992-15040 top y 272, x 15040-15088 top y 256 and x 15088-15192 top y 240; the stump x 14424-14456 top y 280; walls (ids 9468, 9469).
- `ThornRoot` (id 9476) x 14342; `Wolf` (id 9477) x 14650, range x 14522-14682 (`offNeg` 8, `offPos` 2); `FallingStone` (id 9478) x 14712, striking ahead; `YellowMob` (id 9479) x 15132, y 240.
- A tree: the trunk (id 9480) x 14296 under a broad crown (id 9481).

### forest-logs

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 10 of 18 (960 px, 1.5 screens, x 15360-16320) |
| Role | combination |
| Shape | bumps, a bank at the start, a hollow, then a hill of three steps up and two down (y 304 to 256) |
| Purpose | Cross the trunk's line from behind a snare, go back over the snare into the hollow and let the trunk roll over, climb the hill it came from, wait for the jaws, jump the thorn root and wait for the leading stone. |
| Introduces | - |
| Develops | rolling-trunk: the snare lies between the hollow and the line, so the way back is a jump over the loop and then the drop into the hollow (a hero hung in the loop is safe under the trunk, and so a hero who is caught has no better answer than to jump) |
| Combines | rolling-trunk + snare: the loop is on the road to the hollow, both ways; rolling-trunk + proximity-thorn + leg-hold: after the hill he waits for the jaws and jumps the root |
| Repeats | snare, rolling-trunk, leg-hold, proximity-thorn, falling-stone |
| Mastered route | 17.70 s from the entrance, 18.95 s with the longer-warnings assist (`Forest4RoomsTest.logsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, the trunk and the jaws are on fixed clocks): the hollow, the snare, the line, back over the snare into the hollow, out when the trunk is broken, the three steps up, the jaws shut, the thorn root, the stone, the exit; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the trunk comes about 2.4 s in, the stone about 14 s in. A hero who stands where he crossed the line, one who does not wait for the jaws, one who does not wait for the leading stone and one who walks into the thorn root all die at every start (0 of 300 each, `Forest4RoomsTest.logsKillsAHeroWhoLeavesOutAnAnswer`), and a hero who runs back past the hollow and stands behind it dies at every one (`Forest4RoomsTest.logsLeavesNoPlaceBehindTheHollow`) |
| Beats | snare@15510, rolling-trunk@15686, leg-hold@15860, proximity-thorn@16000, falling-stone@16200 |
| Beat time | 17.70 (`Forest4RoomsTest`) |
| Jumps | 7 (`Forest4RoomsTest`) |
| Jump chain | 3 beside rolling-trunk (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the trunk, the snare, the jaws, the root and the stone were met in `forest-3` and earlier in `forest-4` |
| Optional | none in the room itself; no coin and no page. The cave portal of `forest-logs-den` ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) stands on two stacked one-way ledges at room x 16-80 @152 and x 24-120 @80 over the entrance bank (the decoy portal at room x 32, y 32; `DecoyStart` at x 98) |
| D26 | the exit is reachable: the trunk rolls once and is gone, the hollow can be jumped out of, the steps are 16 px, the jaws shut for 2 s and the stone falls once |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **One rolling trunk, not two**: the second trunk, its hollow and the leg-hold between a line and a hollow are cut (two trunks ran to 22 s); a bank 80 px high at the start stops the trunk; the hill is three rises of 16 px (the chain); the leg-hold stands after the hill, the thorn root on the flat floor after it, a leading stone ends the room. The drawing's den portal waits for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960). |
| Landmark | the trunk on top of the hill with the snare before it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 960 px instead of 1400 and ONE trunk, not two (two trunks, with the waits at each, ran to 22 s); the second hollow, the second snare line and the leg-hold between a line and a hollow are cut, the leg-hold stands after the hill; the thorn root stands on the flat after the hill, not on the bump (a thorn root needs 152 px of flat floor); the hill has three 24 px steps up so the climb is the chain of three required jumps beside the trunk (D271), and a bank 80 px high at the start stops the trunk (D244). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 15632 (#1033). Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave portal and `forest-logs-den` are built; the room's near-fern at the entrance moved from x -88 to x -208 so that no foreground piece covers the ledges (rule B). |
| Decisions | D72, D105, D115, D221, D228, D244, D271, D272 |

- `Room` (id 9482, `leaves` 10), `RoomStart` (id 9483) (15368, 176), `RoomExit` (id 9484) x 16288-16304, y 256-304.
- Floors: the bank x 15360-15408 top y 224, x 15408-15440 top y 304, the hollow x 15440-15472 (floor y 352), x 15472-15638 top y 304, the hill's steps x 15638-15662 top y 288, x 15662-15686 top y 272, its top x 15686-15750 top y 256, then x 15750-15774 top y 272, x 15774-15798 top y 288, x 15798-16320 top y 304; walls (ids 9485, 9486).
- `Snare` (id 9497) x 15510; `RollingTrunk` (id 9498) x 15686, line x 15550; `LegHold` (id 9499) x 15860; `ThornRoot` (id 9500) x 16000; `FallingStone` (id 9501) x 16200, striking ahead.
- A tree: the trunk (id 9502) x 15632 under a mirrored broad crown (id 9503) (#1033).

### forest-hook

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 11 of 18 (1110 px, 1.7 screens, x 16480-17590) |
| Role | combination |
| Shape | ledges, a ledge 32 px high in the owl's sight, a stump after the leading stone and a stair of three 16 px rises (its two lower steps 32 px wide) to the yellow mob and a last drop of 16 px |
| Purpose | Hop a snare and a puffball in one spell of the owl's dark, climb the ledge in the next, wait for the leading stone, hop the stump, climb the stair and strike the yellow mob. |
| Introduces | - |
| Develops | owl: the first thing in its sight is a floor trap to hop, so the hop must be made in one dark spell with a take-off and a landing clear of both traps |
| Combines | owl + snare + puffball: the snare and the puffball stand 40 px apart in the owl's sight, one hop in the dark clears both and a hero who stands on either is seen; yellowmob + falling-stone: the stump and the stair lie in the stone's shards and the mob waits on top |
| Repeats | owl, snare, puffball, falling-stone, yellowmob |
| Mastered route | 13.07 s from the entrance (`Forest4RoomsTest.hookIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.57 s from any of them, and 13.48 to 17.38 s with the longer-warnings assist, the waits for the owl's dark and for the stone included): a stop short of the owl's sight, the hop over the snare and the puffball, the ledge, the wait for the leading stone, the stump, the stair and the yellow mob struck down; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last step is made about 13 s into the route. A hero who does not look at the owl and one who walks on under the leading stone die at every start (0 of 300 each, `Forest4RoomsTest.hookKillsAHeroWhoLeavesOutAnAnswer`); one who walks into the snare and the puffball passes half the starts, a rhythm obstacle (asserted under three quarters of the sample) |
| Beats | snare@16780, puffball@16820, owl@16860, falling-stone@17240, yellowmob@17470 |
| Beat time | 13.07 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 4 beside yellowmob (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the snare in `forest-noose`, the puffball in `forest-1`, the stone and the mob earlier |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s, the snare and the puffball can be hopped, the stone falls once and is spent, the steps are 16 px and the yellow mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The bank that hid the hero from the owl, the second snare, the answer "hang still and cut in the dark" and the low swarm are cut; the bank is a 32 px ledge in the owl's sight; snare and puffball are 40 px apart so that one hop in a dark spell clears both; a stump and a stair of three rises lead to the YellowMob. |
| Landmark | the owl over the snare and the puffball |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1110 px instead of 1300 (an owl's waits made the draft's route run past 20 s with the jumps D271 asks for); the bank that hides the hero from the owl and the second snare behind it are cut, and so are the low swarm and the cut of the snare in the dark (a hung hero who waits for the dark is a second answer the script does not measure); the bank became a ledge 32 px high in the owl's sight, and a stump and a stair of 16 px steps came instead of the swarm so that the room asks for 6 jumps and a chain of 4, and the last floor drops 16 px so that the ground ends within 48 px of where it began (the shape `ledges`, D272). A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 304 (#1033). |
| Decisions | D72, D105, D115, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9504, `leaves` 10), `RoomStart` (id 9505) (16488, 256), `RoomExit` (id 9506) x 17558-17574, y 224-272.
- Floors: x 16480-17000 top y 304, the ledge x 17000-17080 top y 272, x 17080-17360 top y 304, the stair x 17360-17392 top y 288, x 17392-17424 top y 272 and x 17424-17550 top y 256 and the last drop x 17550-17590 top y 272; the stump x 17280-17312 top y 280; walls (ids 9507, 9508).
- `Snare` (id 9519) x 16780; `Puffball` (id 9520) x 16820; `Owl` (id 9517) x 16860, y 104, on the snag (id 9518) x 16828; `FallingStone` (id 9521) x 17240, `ahead`; `YellowMob` (id 9522) x 17470, `offNeg` 2, `offPos` 2.
- A tree: the trunk (id 9523) x 16784 under a fine round crown (id 9524) (#1033).

### forest-combs

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 12 of 18 (950 px, 1.5 screens, x 17760-18710) |
| Role | combination |
| Shape | shaft, two lifts take the hero 56 and 56 px up by a route that is mostly vertical, and a drop of 112 px brings him back to the floor |
| Purpose | Board a lift, leave it at the top only while the hive over the landing is clear, take a second lift higher, drop to the floor, strike the spider as it recovers, wait for the jaws, wait for the leading stone and strike the red mob. |
| Introduces | - |
| Develops | - |
| Combines | running-platform + hanging-hive: the first lift tops out where the hive's band falls, so the hop off it is made only in the hive's calm, and the hop onto the second lift follows within a step; leg-hold + spider: the jaws stand inside the spider's range, so a hero who waits for them without striking it is bitten |
| Repeats | running-platform, hanging-hive, spider, leg-hold, falling-stone, redmob |
| Mastered route | 12.92 s from the entrance (`Forest4RoomsTest.combsIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.28 s from any of them, and 13.58 to 18.87 s with the longer-warnings assist, the waits for the lifts and the hives included): a stump, the hop onto the first lift, the hop off it in the hive's calm, a stump, the second lift, the drop, the spider baited and struck in its recovery, the jaws shut, the thorn root and the red mob struck down; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the last jump is made about 12 s into the route. A hero who walks into the spider, one who does not strike the red mob and one who walks into the thorn root die at every start (0 of 300 each, `Forest4RoomsTest.combsKillsAHeroWhoLeavesOutAnAnswer`); one who hops off the first lift with no look at the hive and one who crosses the jaws without waiting pass part of the starts, rhythm obstacles (asserted under three quarters of the sample) |
| Beats | running-platform@17928, hanging-hive@18014, running-platform@18120, leg-hold@18420, spider@18460, falling-stone@18570, redmob@18640 |
| Beat time | 12.92 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 5 beside hanging-hive (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the lift, the hive, the spider, the leg-hold, the stone and the red mob were all met earlier |
| Optional | none in the room; no coin and no page. The decoy portal of `forest-combs-cave` ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands over the entrance on three stacked one-way ledges (x 17776-17808 @232, x 17776-17872 @160 and x 17776-17904 @88), 72 px apart, off the route: no running jump from the floor or from the stump reaches the top (`Forest4CombsCaveTest`) |
| D26 | the exit is reachable: the lifts run all the time, the hive is calm most of its cycle, the spider can be struck, the jaws shut and the leading stone falls once and is spent |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The lifts rise about 56 px each over pits and the ledges stand at 248 and 192; **one hive** over the first lift's landing (the second hive is cut: its trunk failed the contrast gate and a second wait cost 2 s); no ceiling block and no spider on a thread: a floor spider stands over the leg-hold; a leading stone 150 px before the RedMob. |
| Landmark | the two lifts and the hive over the first |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 950 px instead of 1150 and rises of 56 px instead of 88 and 80 (a lift costs a wait and a ride, and the draft's route ran past 20 s); no ceiling block and no thread drop: a floor spider with a range stands over the jaws instead, and a leading stone before the red mob stops a runner who passes the rest, the second hive of the draft is cut (its trunk stood over the moon where the contrast gate refuses a trunk, and a second wait cost 2 s of the 20); the hives hang over the landings of the lifts. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 104. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the foreground's `near-fern` stands at x -200 (not -88) and its `rise-reeds` at -160 (not -58) so that no piece covers a ledge (rule B); the portal's ledges stand under the entrance tree's crown (D162), and Beats, Beat time (12.92 s), Jumps, the first meeting and the blind-runner share (0 of 100) are unchanged. |
| Decisions | D72, D105, D115, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9525, `leaves` 10), `RoomStart` (id 9526) (17768, 256), `RoomExit` (id 9527) x 18678, y 256.
- Floors: x 17760-17912 top y 304, the ledge x 18000-18112 top y 248, the platform x 18192-18272 top y 192, x 18272-18710 top y 304; stumps x 17824-17856 and x 18060-18092 (top y 280 and 224) and a hidden block x 18000-18032, y 288-304 inside the ledge, on which the hive's trunk stands (its top must lie in the room, D162); walls (ids 9528, 9529).
- `Escalator` (ids 9537, 9538) x 17928 and x 18120, vertical, 48 px of travel up; `HangingHive` (id 9539) x 18014, y 104, on its trunk (id 9540), `period` 3.6, `curtain` 0.9; `Spider` (id 9541) x 18460, `offNeg` 2; `LegHold` (id 9542) x 18420; `FallingStone` (id 9543) x 18570, `ahead`; `RedMob` (id 9544) x 18640.
- A tree: the trunk (id 9545) x 17864 under a broad crown (id 9546).

### forest-scar

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 13 of 18 (840 px, 1.3 screens, x 18880-19720) |
| Role | combination |
| Shape | descent, a bank 80 px high at the start, a hollow, a hill of three steps up and two down, the floor 80 px lower than the bank and a ledge of 16 px at the exit |
| Purpose | Cross the trunk's line, go back into the hollow and let the trunk roll over, climb the hill it came from, then cross the owl's sight in its dark spells: hop a stump, jump the thorn root, strike the yellow mob and climb the last ledge. |
| Introduces | - |
| Develops | rolling-trunk: the hero meets the trunk with no snare and no leg-hold, so the whole answer is the hollow and the way out of it; owl: its sight begins where the hill ends, so the climb is made unseen and the walk that follows is made only in the dark |
| Combines | owl + rolling-trunk: the trunk's hill ends where the owl's sight begins, a hero who waits out the trunk in the hollow arrives at the edge of the eyes with the clock of the owl already running; owl + proximity-thorn + yellowmob: the stump, the root and the mob stand in its sight, and the stroke at the mob is made only in the dark |
| Repeats | rolling-trunk, owl, proximity-thorn, yellowmob |
| Mastered route | 14.23 s from the entrance (`Forest4RoomsTest.scarIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.93 s from any of them, and 14.65 to 18.00 s with the longer-warnings assist, the waits for the trunk and for the owl's dark included): the hop over the hollow, the line, back into the hollow, out when the trunk is broken, the three steps up, a stop short of the owl's sight, the stump, the thorn root, the yellow mob struck down in the dark and the ledge; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the trunk comes about 4 s in, the owl's sight about 9 s in. A hero who does not look at the owl, one who stands where he crossed the line, one who walks into the thorn root and one who does not strike the mob die at every start (0 of 300 each, `Forest4RoomsTest.scarKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | rolling-trunk@19206, proximity-thorn@19520, owl@19540, yellowmob@19610 |
| Beat time | 14.23 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside rolling-trunk (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the trunk, the owl, the root and the mob were met earlier in `forest-4` and in `forest-3` |
| Optional | none in the room; no coin and no page. The decoy portal of `forest-scar-den` ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges over the entrance (x 16-80 @152 and x 16-144 @80); three hops up from the floor take him in, no running jump does |
| D26 | the exit is reachable: the trunk rolls once and is gone, the hollow can be jumped out of, the owl shuts its eyes every 4 s for longer than a hop, the root pops and sinks and the mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The owl does not watch the trunk's line (every such version ran 19 to 23 s): its sight begins where the hill of three steps ends, so the trunk and the owl are two beats; **the magpie and its cone are cut** and there is no pit; a stump, a thorn root, the YellowMob on the floor and a 16 px ledge at the exit. The den's portal waits for [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960). |
| Landmark | the hollow under the hill with the trunk on top of it |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 840 px instead of 1450 (a route with the trunk, the hollow and the owl over the whole of it ran to 23 s with the waits); the owl no longer watches the trunk's line, its sight begins where the hill ends, so the hollow does not hide the hero from the owl and the owl's part is a separate beat; the magpie and its cone are cut (its snag is 200 px tall and reaches the moon on any floor above 304, as in `forest-gorge`); the hard den's portal is not built ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); a hill of three steps (as in `forest-logs`) stands under the trunk for the jumps D271 asks for, and a stump and a ledge of 16 px at the exit; the yellow mob stands on the floor before the ledge. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 19130. Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the hard den with one coin is built; the foreground `near-fern` moved from x -88 to -230 so that no piece covers the ledges (rule B). |
| Decisions | D72, D105, D115, D221, D228, D244, D250, D271, D272 |

- `Room` (id 9547, `leaves` 10), `RoomStart` (id 9548) (18888, 176), `RoomExit` (id 9549) x 19688-19704, y 240-288.
- Floors: the bank x 18880-18928 top y 224, x 18928-18960 top y 304, the hollow x 18960-18992 (floor y 352), x 18992-19158 top y 304, the hill's steps x 19158-19182 top y 288, x 19182-19206 top y 272, its top x 19206-19270 top y 256, then x 19270-19294 top y 272, x 19294-19318 top y 288, x 19318-19672 top y 304, the ledge x 19672-19720 top y 288; the stump x 19360-19392 top y 280; walls (ids 9550, 9551).
- `RollingTrunk` (id 9566) x 19206, line x 19070; `Owl` (id 9564) x 19540, y 104, on the snag (id 9565) x 19588; `ThornRoot` (id 9567) x 19520; `YellowMob` (id 9568) x 19610.
- A tree: the trunk (id 9569) x 19130 under a broad crown (id 9570).

### forest-spines

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 14 of 18 (1066 px, 1.7 screens, x 19888-20954) |
| Role | combination |
| Shape | tunnel, one ceiling 48 px over the floor (x 20394-20554) with a hedgehog under it, and a stretch of open floor under a swarm before it |
| Purpose | Strike a hedgehog soft where a swarm hangs over the hop that would clear it, hop a stump, strike the second hedgehog under a low ceiling, hop stump, pit and stump in a row, and strike the yellow mob that waits at the end. |
| Introduces | - |
| Develops | - |
| Combines | hedgehog + mosquito-swarm: the swarm sweeps 64 px over the first hedgehog at a height a walker passes under and a jumper does not, so the hop that would clear the hedgehog meets the swarm and the hero waits for it to unroll; hedgehog + yellowmob: the hedgehog's wait is learned twice and the mob at the end is the one that is struck at once |
| Repeats | hedgehog, mosquito-swarm, yellowmob |
| Mastered route | 13.45 s from the entrance (`Forest4RoomsTest.spinesIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 14.45 s from any of them, and 14.28 to 15.28 s with the longer-warnings assist, the waits for the hedgehogs included): a stump and a pit, the first hedgehog struck as it unrolls under the swarm, a stump, the second hedgehog struck in the tunnel, a stump, a pit and a stump, the yellow mob |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second hedgehog is met about 7 s in. A hero who walks on into the hedgehogs, one who hops the first hedgehog under the swarm and one who does not strike the mob die at every start (0 of 300 each, `Forest4RoomsTest.spinesKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | mosquito-swarm@20184, hedgehog@20218, hedgehog@20464, yellowmob@20874 |
| Beat time | 13.45 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside yellowmob (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the hedgehog, the swarm and the mob were met in `forest-3` and earlier in `forest-4` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the hedgehogs unroll in their cycle and are struck soft, the swarm hangs above a walker's head, the pit is 48 px wide and the mob is struck down |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The snail and the magpie are cut** (a third wait did not fit; the snag reaches the moon); the two hedgehogs are not side by side: the first on open floor under a swarm that sweeps 64 px (a hop clears the hedgehog but meets the swarm), the second under a ceiling 160 px long; stumps and two pits for the jumps; the YellowMob stands at the end. |
| Landmark | the swarm over the first hedgehog and the low ceiling over the second |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1066 px instead of 1450 (the route is 13.5 to 15.3 s); the snail and its line are cut (a third wait did not fit, and the second hedgehog already stands in a tunnel); the magpie and its cone are cut (its snag is 200 px tall and reaches the moon on any floor above 304, as in `forest-gorge`); the two hedgehogs are no longer out of step side by side: the first stands under a swarm on open floor, the second in a tunnel; four stumps and two pits (x 20058-20106 and x 20664-20712) give the jumps of D271. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 20018. |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 9571, `leaves` 10), `RoomStart` (id 9572) (19896, 240), `RoomExit` (id 9573) x 20922-20938, y 256-304.
- Floors: x 19888-20058, x 20106-20664 and x 20712-20954 top y 304, the pits between them; the stumps x 19958-19990, x 20304-20336, x 20576-20608 and x 20766-20798 top y 280; the ceiling x 20394-20554, y 176-256; walls (ids 9574, 9575).
- `Hedgehog` (ids 9584, 9586) x 20218 and x 20464; `MosquitoSwarm` (id 9585) x 20184, y 226, horizontal, `offPos` 4; `YellowMob` (id 9587) x 20874.
- A tree: the trunk (id 9588) x 20018 under a broad crown (id 9589).

### forest-wake

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 15 of 18 (1090 px, 1.7 screens, x 21120-22210) |
| Role | combination |
| Shape | flat, one floor from end to end with no pit and no step over 16 px (a 16 px stump at x 70 and x 802), and a ceiling 208 px long, 48 px over the floor, in the middle |
| Purpose | Hop a leg-hold and a snare in one dark spell of the owl, slip under the ceiling that hides him from it, strike the hedgehog when it has unrolled, hop the thorn root and the stump, jump the low bat and hop the last jaws. |
| Introduces | - |
| Develops | owl: the owl watches only the first stretch, and the ceiling is the place the hero reaches in its dark and rests in |
| Combines | owl + leg-hold: the jaws and the snare stand in the owl's sight, one dark spell holds both hops, and a hero who walks into the owl's open eyes is seen, hedgehog + ceiling: the hedgehog stands under a 48 px roof where it cannot be hopped, and it rolls up as the hero comes, so he waits for it to unroll and strikes it soft, bat-enemy + thorn-root: the root and the stump come first and the low bat after them is jumped as it turns |
| Repeats | owl, leg-hold, snare, hedgehog, proximity-thorn, bat-enemy |
| Mastered route | 12.95 s from the entrance (`Forest4RoomsTest.wakeIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.35 s from any of them, and 12.03 to 16.05 s with the longer-warnings assist, the waits for the owl's dark and for the hedgehog included): the stump, a stop short of the owl's sight, the hops over the jaws and the snare, the walk under the ceiling, the hedgehog struck when it has unrolled, the thorn root, the stump, the low bat jumped as it turns and the last jaws; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the hedgehog is met about 6 s in. A hero who walks on into the hedgehog and one who walks into the low bat die at every start (0 of 300 each) and one who does not look at the owl dies at all but 5 of 300 (`Forest4RoomsTest.wakeKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | leg-hold@21270, snare@21365, owl@21490, hedgehog@21680, proximity-thorn@21830, bat-enemy@21980, leg-hold@22090 |
| Beat time | 12.95 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside owl (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the hedgehog in `forest-3`, the thorn root, the leg-hold and the snare earlier |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: the owl shuts its eyes every 4 s for 2.8 s, the hedgehog unrolls every cycle and is soft when struck, the root, the stump and the jaws can be hopped and the bat turns |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The drawing's pit and hollow are a leg-hold, a snare and a stump; **the rolling trunk is cut** (author, 2026-12-13: a trunk needs a hollow 48 px deep, which is a step, so a room with it cannot be flat) and a thorn root takes its place; the RedMob is cut; the hedgehog stands under a ceiling 208 px long, out of the owl's sight; the bat is low and horizontal and jumped. Wake comes before pale so that watch and wake are not neighbours of one shape (D272). |
| Landmark | the ceiling over the hedgehog |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft). Deviations from the draft, decided by the author 2026-12-13: the shape is `flat`, so the draft's pit and hollow are floor traps (a leg-hold and a snare, a thorn root and a stump) and the rolling trunk and its hollow are cut (a trunk needs a 48 px hollow, which is a step), the thorn root stands in its place. 1090 px instead of 1500, the red mob is cut, the room stands before `forest-pale` and not after `forest-watch` (the author, 2026-12-13: two `flat` rooms may not be neighbours, D272), the hedgehog stands under a 208 px ceiling out of the owl's sight (on open floor it is passed while soft and was no obstacle), the bat is low and horizontal and is jumped. Built, measured with a scripted hero, not yet played. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 296 (#1033). |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9590, `leaves` 10), `RoomStart` (id 9591) (21128, 256), `RoomExit` (id 9592) x 22178-22194, y 256-304.
- Floor: x 21120-22210 top y 304 (id 9595), stumps (ids 9596, 9598) x 21190-21222 and x 21922-21954, top y 288, ceiling (id 9597) x 21530-21738, y 176-256, walls (ids 9593, 9594).
- `Owl` (id 9599) x 21490, snag (id 9600), `LegHold` (ids 9601, 9606) x 21270 and x 22090, `Snare` (id 9602) x 21365, `Hedgehog` (id 9603) x 21680, `ThornRoot` (id 9604) x 21830, `Bat` (id 9605) x 21980, horizontal, 48 px.
- A tree (#1033): the trunk (id 9607) x 21416 under a round crown (id 9608).

### forest-pale

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 16 of 18 (1080 px, 1.7 screens, x 22384-23464) |
| Role | combination |
| Shape | shelves, two one-way stones flush with the floor over the last pit (the room also has two pits and a 32 px and a 48 px step up) |
| Purpose | Cross a bramble's lane to a 32 px ledge in its rest, hop a rotten log over a pit to land beside a second arm and cross that in its rest to the next ledge, pass a lance root in its calm, and hop the last pit over its stones as the bat rises and falls. |
| Introduces | - |
| Develops | - |
| Combines | bramble + crumble-support: the log holds only moments, so the hero cannot wait on it and lands beside the second arm, whose clock he has read from the first ledge; clocked-column + bat-enemy: a lance root at the last pit's lip and a bat over its stones, both read before the hop |
| Repeats | bramble, crumble-support, clocked-column, bat-enemy |
| Mastered route | 11.47 s from the entrance (`Forest4RoomsTest.paleIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 17.87 s from any of them, and the same with the longer-warnings assist, the waits included): wait for the first arm's rest and hop the 32 px step, hop the log and the pit as the second arm rests, cross its lane and hop up the ledge, drop to the floor, pass the lance root in its calm, hop the stone and the pit as the bat is low |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second arm is met about 4 s in. A hero who does not wait for the lance root dies at every start (0 of 300), one who crosses the arms without looking passes 73 of 300 and one who does not look at the bat 136 of 300 (rhythm obstacles, asserted under a third and under a half, `Forest4RoomsTest.paleKillsAHeroWhoLeavesOutAnAnswer`) |
| Beats | bramble@22620, crumble-support@22828, bramble@22932, clocked-column@23252, bat-enemy@23368 |
| Beat time | 11.47 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside bramble (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the bramble was met in `forest-3`, the lance root, the rotten log and the bat earlier in `forest-4` |
| Optional | none in the room; no coin and no page. The soft cave `forest-pale-cave` (page 6, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) is entered by a decoy portal on two stacked one-way ledges over the 224 px block (x 620-748 @152 and @80); the room's route is unchanged (11.47 s) |
| D26 | the exit is reachable: both arms have a rest in every cycle, the log holds long enough for the hop onto the ledge, the lance root has a calm and the bat is low for the hop |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | No cave portal ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)); the ground rises 32 px and then 48 px at the arms' faces and drops 80 px; the second arm is 92 px long and lies over the landing beside the log; the lance root's jet lasts 1.5 s; the last pit holds two one-way stones flush with the floor; the drawing's log 556-604 is a log at x 444 over a 110 px pit. |
| Landmark | the second arm over the landing beyond the log and the stones over the last pit |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1080 px instead of 1300; the ground steps up 32 px and 48 px (the arms stand at the faces) and drops 80 px after the second ledge; the lance root's jet lasts 1.5 s of a 3.2 s cycle; two one-way stones lie over the last pit Since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (2026-12-13) the cave portal stands on two stacked ledges over the high block (x 664 @152 and x 620 @80), not over the entrance (the entrance tree's crown is there); the foreground `near-fern` at x 727 was removed so that none sweeps over the upper ledge (rule B). |
| Decisions | D72, D105, D220, D221, D228, D271, D272 |

- `Room` (id 9609, `leaves` 10), `RoomStart` (id 9610) (22392, 256), `RoomExit` (id 9611) x 23432-23448, y 256-304.
- Floors: x 22384-22684 top y 304 (id 9614), x 22684-22794 and x 22904-23024 top y 272 (ids 9615, 9616, the pit between them x 22794-22904 with the log), x 23024-23124 top y 224 (id 9617, the ledge), x 23124-23304 top y 304 (id 9618) and x 23400-23464 top y 304 (id 9619); one-way stones (ids 9620, 9621) x 23312-23344 and x 23360-23392, top y 304; walls (ids 9612, 9613).
- `Bramble` (ids 9622, 9624) x 22620 (floor 304, root right at the ledge face x 22684, 64 px) and x 22932 (floor 272, root right at x 23024, 92 px); `FallingPlatform` log (id 9623) x 22828; `LanceRoot` (id 9625) x 23252; `Bat` (id 9626) x 23368, vertical, 100 px.
- A tree (#1033): the trunk (id 9627) x 22680 under a fine broad crown (id 9628).

### forest-watch

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 17 of 18 (1100 px, 1.7 screens, x 23616-24716) |
| Role | combination |
| Shape | flat, one floor from end to end with no pit and no step over 16 px (a 16 px stump at each end), and a slab 200 px long, 48 px over the floor, in the middle |
| Purpose | Hop a leg-hold and a snare in one dark spell of the first owl, cross the slab that hides him from both owls, and when the second owl, half a cycle behind the first, has its eyes shut, hop a snare and a leg-hold in its dark and the last stump out of its sight. |
| Introduces | - |
| Develops | owl: two owls watch the room and their clocks are half a cycle apart, so the dark of one is the open eyes of the other, and the slab between their sights is where the hero rests and waits for the second owl's dark |
| Combines | owl + leg-hold: the jaws stand in the owl's sight and the hop over them is made in one dark spell; owl + snare: the snare stands 95 px after the first jaws so both hops fit one spell (1.9 s of the 2.8 s), and the same pair is met again under the second owl |
| Repeats | owl, leg-hold, snare |
| Mastered route | 12.43 s from the entrance (`Forest4RoomsTest.watchIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes, at most 16.42 s from any of them, and 13.17 to 17.55 s with the longer-warnings assist, the waits for the owls' dark included): the stump, then a stop short of the first owl's sight until its eyes are shut, the hop over the jaws and the snare, the walk under the slab, a wait there until the second owl has shut its eyes, the snare, the jaws and the last stump; under the 20 s of D19 |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room: the second owl is met about 6 s in. A hero who does not look at the owls dies at every start (0 of 300) and one who leaves the slab without a look at the second owl passes 40 of 300 (a rhythm obstacle, asserted under half, `Forest4RoomsTest.watchKillsAHeroWhoDoesNotLook`) |
| Beats | leg-hold@23766, snare@23851, owl@23986, snare@24306, owl@24316, leg-hold@24386 |
| Beat time | 12.43 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside owl (`Forest4RoomsTest`) |
| First meeting | none required: nothing is introduced; the owl was met in `forest-hush`, the snare in `forest-noose`, the leg-hold in `forest-3` |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: each owl shuts its eyes every 4 s for 2.8 s, the slab hides the hero from both, the jaws and the snares can be hopped and the stumps are 16 px |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | The drawing's pits are a leg-hold and snares (the author, 2026-12-13: shape flat); the hive, the leading stone and the YellowMob are cut; the owls stand 330 px apart so that their sights overlap by 182 px, and a slab 200 px long and 80 px high hides the hero from both there (a slab of 16 px high needed 41 decor exemptions, D281); two 16 px stumps; the room stands 16 px further left than the drawing's place so that the fairy's glint in its middle clears the moon's disc. |
| Landmark | the slab between the two owls |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author 2026-12-11 as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: 1100 px instead of 1500 (the draft's 16-20 s did not fit with the jumps D271 asks for); decided by the author 2026-12-13 the shape is `flat`: the draft's two pits are floor traps (leg-hold and snare, twice) and the hive, the leading stone and the yellow mob are cut; the slab is 200 px long, 80 px thick, and covers the whole stretch where both owls see (the owls stand 330 px apart so that the two sights overlap by 182 px only), the room stands after `forest-pale` (the author, 2026-12-13: two `flat` rooms may not be neighbours, D272), so there is no stretch to cross in the dark of both; the stumps give the jumps D271 asks for. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). One crowned tree (D162), x 296 (#1033). |
| Decisions | D72, D105, D220, D221, D228, D250, D271, D272 |

- `Room` (id 9629, `leaves` 10), `RoomStart` (id 9630) (23624, 256), `RoomExit` (id 9631) x 24684-24700, y 256-304.
- Floor: x 23616-24716 top y 304 (id 9634); stumps (ids 9635, 9637) x 23686-23718 and x 24496-24528, top y 288; the slab (id 9636) x 24066-24266, y 176-256; walls (ids 9632, 9633).
- `Owl` (ids 9638, 9642) x 23986 and x 24316 (the second 2.0 s behind), snags (ids 9639, 9643); `LegHold` (ids 9640, 9645) x 23766 and x 24386; `Snare` (ids 9641, 9644) x 23851 and x 24306.
- A tree (#1033): the trunk (id 9646) x 23912 under a round crown (id 9647).

### forest-flight

| Field | Value |
| --- | --- |
| Level | forest-4, play order 5, room 18 of 18 (1200 px, 1.9 screens, x 24896-26096) |
| Role | challenge |
| Shape | climb, the floor stays flat and the route gains its 192 px by a tree: two one-way branches (64 px apart) up to a stone ledge, with the exit on the ledge |
| Purpose | Run from a wall of thorns that comes once the hero crosses its line: jump a stump, a pit and a thorn root, stop for the leading stone, then climb the snag by its two branches onto the ledge and the way out before the wall takes him. |
| Introduces | bramble-chase |
| Develops | - |
| Combines | bramble-chase + falling-stone: the stone stands 36 px short of the climb, so the one stop of the room is made with the wall coming; bramble-chase + branch-climb: the climb is three jumps in a row with the wall behind |
| Repeats | proximity-thorn, falling-stone, branch-climb |
| Mastered route | 10.30 s from the entrance (`Forest4RoomsTest.flightIsPassedFromEveryStart`, 1200 start moments one frame apart, every one passes in the same time, there is nothing on a clock; 10.72 s with the longer-warnings assist, the stone's wait is longer): 290 px of floor to the line, the stump, the pit, the thorn root, the leading stone, the two branches and the ledge. The wall is never closer than 209 px (2 s) to the hero's back |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole room, 10 s: the wall is met from the entrance and the climb ends it. A hero who stands 2.5 s anywhere on the way, one who does not wait for the leading stone and one who stays on the floor under the tree all die at every start (0 of 300 each, `Forest4RoomsTest.flightKillsAHeroWhoLeavesOutAnAnswer`); a stop of 2.0 s passes |
| Beats | bramble-chase@24896, proximity-thorn@25516, falling-stone@25726, branch-climb@25826 |
| Beat time | 10.30 (`Forest4RoomsTest`) |
| Jumps | 6 (`Forest4RoomsTest`) |
| Jump chain | 3 beside falling-stone (`Forest4RoomsTest`) |
| First meeting | bramble-chase: beat 1, pocket at x 25146, short of its start line (x 25192) and 98 px past the torn earth, nothing lethal within 96 px of it: the wall heaves and throws its canes out and back, never past its 48 px of torn earth, and does not come (`FirstMeetingPocketTest.forest4FlightTheBrambleChase`, acting `LASH`) |
| Optional | none; no coin and no page |
| D26 | the exit is reachable: nothing in the room is on a clock, the hero chooses when the wall starts, the stone falls once, the branches are 64 px apart and the ledge 64 px over the upper one, and a 2 s stop is within the wall's lead |
| Hints | none (forest-4 has none, D33) |
| Differs from the drawing | **The trunk, the hollow, the hedgehog's tunnel and the bumpy ground are cut** (the author: no hollow, so no trunk); the way is a stump, a pit, a thorn root and a leading stone, then a snag with two branches up to a ledge 192 px high where the exit stands and the healer opens. The start line is 296 px, so the hero keeps 2 s ahead of the wall at the closest. |
| Landmark | the snag with its two branches at the foot of the ledge |
| Status | new, [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (card approved by the author as a draft; built, measured with a scripted hero, not yet played). Deviations from the draft: decided by the author 2026-12-13 the shape is `climb` and the trunk and the hollow go (a rolling trunk needs a 48 px hollow, which is a step), so the hedgehog's tunnel and the pit-and-hollow ground go with them; 1200 px instead of 1700 (the draft's 15 s); the way on is up a snag by two branches onto a ledge; the leading stone stands beside the climb (the threat of its chain); a stump, a pit and a thorn root give the jumps D271 asks for. A hero who ran blind passed 0 of 100 tries (`BlindRunnerTest`). |
| Decisions | D72, D105, D220, D221, D228, D252, D271, D272 |

- `Room` (id 9648, `leaves` 10), `RoomStart` (id 9649) (25000, 256), `RoomExit` (id 9650) x 26064-26080, y 64-112.
- Floors: x 24896-25366 and x 25414-25912 top y 304 (ids 9653, 9654, the pit between them), the ledge x 25912-26096 top y 112 (id 9655); the stump (id 9656) x 25226-25258 top y 280; walls (ids 9651, 9652).
- `BrambleChase` (id 9659) x 24896-24944, `start` x 25192; `ThornRoot` (id 9660) x 25516; `FallingStone` (id 9661) x 25726, striking ahead.
- A tree (#1033): the trunk (id 12333) x 25560 under a broad crown (id 12334), left of the snag.
- A snag (id 9662) x 25856 with two one-way branches (ids 9657, 9658) x 25826 (mirrored, y 240) and x 25872 (y 176); no crown (a snag stays crownless, D162).

### forest-noose-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-noose` (1280 px, x 26336-27616; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | A hell den between two: the wolf below or the magpie above? Two arches of rotten logs over a floor the wolf patrols and over pits, a thorn root between them, a magpie over each arch whose stone lands where he will be; one coin on the second arch's middle log. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | wolf, magpie, crumble-support, proximity-thorn, hedgehog |
| Mastered route | the escape, measured, not a time budget (D173): 7.9, 7.9, 9.3 and 8.0 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337, mean 8.3 % (aim 8 %, within D277's band; `Forest4NooseDenTest` runs 1000 on each seed). The learned route is about 11.9 s (713 frames) from the entrance, and it takes the coin. |
| First learning | not measured (#135) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths in a row a violet return portal opens at the left (`ReturnPortal`). |
| Optional | one coin on the middle log of the second arch (x 1031 @200), on the route. |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the two arches of logs under a bird on a stone shelf |
| Look | a cave (D209): hanging rock typed in `tools/cave_rooms.py` (`forest-noose-den`, face and far pieces shifted from the thicket's so the walls differ). |
| Side of | forest-noose |
| Status | built 2026-12-13, measured with scripted heroes, not played by a person yet. Changes from the draft: logs 40 px higher (top 200-240, D167), five on the first arch at pitch 139 and three on the second at pitch 139-143 over a pit (the draft's pitch of 64 let a hero pass at 60 to 70 %; the hop window is about 160 minus the pitch); a pit before the first arch and one under the second; wolf at 346 with range 346-602 (the load check wants low >= 340); one thorn root at 808 (not three); magpies at 512 and 1220 on stone shelves, `perch=rock` (2026-12-13, the author: no tree grows in a cave, D162, D209, so no snag or trunk stands here and D122 asks for none): each shelf is a `MagpieBough` drawn from `trap-magpie-rock.png`, its root over a far column of the cave's rock (`far` columns at tile 30 and 74 in `tools/cave_rooms.py`), pinned by `Forest4NooseDenTest.theDenHoldsNoTreeAndItsMagpiesSitOnRockShelvesRootedInFarColumns`; the hedgehog at 1200. |
| Decisions | D3, D26, D45, D100, D122, D167, D173, D205, D209, D261, D277 |

### forest-roots-cave

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-roots` (1280 px, x 27712-28992; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | In step, a hard cave with page 5 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): two waves of lance roots with plain stones between them and three pits (one before the first wave, two between the waves); can you walk to the roots' beat and jump from the edge? Every wait and every jump window is at least 15 frames wide (the author's decision of 2026-12-13). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | clocked-column, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): 35.0 % of imprecise tries get out (aim 35 %, D277 band; `Forest4RootsCaveTest` runs 1000 on each of four seeds and holds the mean within 3 points). The learned route is 11.5 s (688 frames) from the entrance: jump the first pit from its edge (first pit x 96-226), stand at x 272 and go the moment the first root (x 320) has sunk, walk through the second root (x 440) without a stop (the stone at 380 does not let him rest), jump the second pit (x 496-626) and, on the 24 px of floor behind it, the third (x 650-780), stand at x 800 and go the moment the third root (x 848) has sunk, walk on to the rest at x 905, wait for the fourth root (x 968) to sink and walk through it and the fifth (x 1088) to the exit. **Windows, in frames, measured by shifting one timed action at a time (`Forest4RootsCaveTest.everyWindowTheLearnedRouteMustHitIsAtLeastFifteenFrames`, which fails under 15):** the first pit 16 (8 early, 8 late), the first wait 36 late, the second pit 16 (8, 8), the third pit 21 (12, 9), the second wait 80 late, the third wait 59 late. A wait is a window of lateness only (he cannot leave before he sees the root sink): the next root fires 36 frames (first wave), 80 frames (second wave, first root), 73 and 60 frames (the last two, one wait) after the hero has cleared it. A pit jump is two-sided: 8 frames either side of the aimed take-off (a take-off from 8 frames before the hero walks off the edge to 8 frames after it, 15 frames after he has walked off his coyote time ends). Root x in this row are the columns' centres, the objects stand 8 px left of them |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the roots restart at their authored phase. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304). The pause menu's Restart Level always works |
| Optional | page 5 (id 11240) on the high ledge x 976-1040 @176, reached from the rest (x 905) by one hop onto the low ledge x 880-944 @240 and a jump over the fourth root's column of the second wave (`Forest4RootsCaveTest.thePageOnTheHighLedgeIsTakenAndKeptWhenCarriedOut`; the page route's windows are all at least 15 frames, `theRouteThatTakesThePageKeepsEveryWindowAtLeastFifteenFramesToo`); no coin and no other pickup. A hero who drops off the high ledge's right end lands at about x 1122 on the floor, clear of every pit. In `forest-roots` the cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 16-80 @232, x 16-112 @160 and x 16-144 @88), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the first pit a few steps from the entrance, and the two ledges under the second wave |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own |
| Side of | forest-roots |
| Status | built 2026-12-13 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: **no spiders** (they do not take part in the question, and a spider on a ledge under a lance root's column would add a second hazard); no first-screen ledges; the ledges are 64 px wide (x 880-944 @240 and 976-1040 @176) and the page lies at x 1008; the second wave's stone at 1020 moved to x 1056 (a stone lands on the first solid under it, and 1020 is over the high ledge); all roots have period 2.8 and jet 1.0, heights 96. **Reworked 2026-12-13 (the author's decision: a wait of 4 to 5 frames between two thrusts is not for human reaction, even 250 ms = 15 frames is hardcore).** The first build set its share by the roots' phases alone: the waits left 4, 5 and 5 frames, so the imprecise hero (0 to 12 frames late) failed at every wait. Now every wait leaves 36 frames or more and the share comes from jumps instead: with all waits over 12 frames of lateness the imprecise hero never fails one, so the 35 % is made of two-sided windows, the pit jumps. The cave gained three pits (96-226, 496-626 and 650-780), lost the first wave's third root (x 416) and the second wave's first root (x 720) and the stone at 780 (it stood over a pit): five roots remain (x 312, 432, 840, 960, 1080), phases 0, 2.6, 0.9, 2.3667 and 1.6667 s, period 2.8 s, jet 1.0 s, height 96. Each of the first two pits is 130 px wide, about the longest a jump from its edge clears: the hero's jump is 114 px long and the 15 frames of coyote time after the edge add some 22 px for a late take-off, so the window is the 16 frames from just before the edge to the end of the coyote time (8 either side of the aimed frame); the third pit is 120 px (a window of 21, 12 early and 9 late). The share is 35.0 % (35.7, 36.9, 33.2 and 34.0 % on the four seeds) from the three jump windows (16 x 16 x 21 over 25 equal shifts of the imprecise hero is 34.4 %); the waits and the page route add none. Simplest-path choices for the playtest: the pit jump is learned "from the edge, a little after you walk off"; the third pit follows the second after 24 px of floor. Decor: the tree of `forest-roots` moved right (trunk x 240, a round crown) to leave the ledges' place free. |
| Decisions | D3, D26, D45, D129, D167, D173, D205, D209, D230, D260, D261, D277 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-96, 226-496, 626-650 and 780-1280, top y 304 | three pits: x 96-226, 496-626 and 650-780 (130, 130 and 120 px), each over the level's Deadline |
| `LanceRoot` | x 312 and 432 (phases 0 and 2.6) and x 840, 960 and 1080 (phases 0.9, 2.3667 and 1.6667) | period 2.8, jet 1.0 (defaults), height 96 |
| `FallingStone` (plain) | x 372 and 1056 | zone 32 x 32 on the floor, lead 16 |
| `Platform` | x 880-944 @240 and x 976-1040 @176 | |
| `Page` (id 11240) | x 1008, y 160-176 | page 5 |
| `RoomExit` | x 1248-1264, y 256-304 | |

### forest-logs-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-logs` (1280 px, x 29088-30368; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The hollows, a hell den ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): a rolling trunk loosed by a line, and a row of three hollows behind it; which hollow is safe? The near ones hold hedgehogs, the far one is empty, and a leg-hold lies between the line and the hollows. One coin lies in the middle hollow, where a hedgehog lives. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | rolling-trunk, hedgehog, leg-hold, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): **7.8 to 9.6 % of 1000 imprecise tries get out** on each of four seeds (77: 9.3, 4242: 9.6, 9001: 8.6, 31337: 7.8), mean 8.8 % (the aim is 7 %, met within D277's preferred band of 2 points; `Forest4LogsDenTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that is hit, or that falls into a hollow and cannot be played on by the script, ends there. The imprecise hero looks at the trunk before each jump back and is late by two beats of his own (never early; the learned route has none). The learned route is **16.3 s (979 frames)** from the entrance, at most 17 s (`Forest4LogsDenTest`; it was 35.2 s with two trunks, and the author's decision of 2026-12-13 shortened the den to a normal room's length, D105): it waits for the stone, trips the jaws and passes them shut, crosses the line, jumps back over the jaws and the two hedgehog hollows into the empty one, sits out the trunk, jumps forward over the hollows again, climbs the hill it came from and walks to the exit. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the trunk, hedgehogs, jaws and stone are rebuilt. A try is about 17 s at most. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level leaves the den. |
| Optional | the **coin** (`Collectable`, room x 288, y 336) lies in the middle hollow, beside a hedgehog (x 284); the hero drops in while the hedgehog unrolls (soft), takes it and hops out onto the stub. Taken, it is kept when carried out and lost with the room on a death (D26). The one-way ledge at x 48-112 @240 is the start alcove's step and holds nothing. In `forest-logs` the cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges at room x 16-80 @152 and x 24-120 @80 over the entrance bank (72 px apart, climbed by hopping; a running jump from the bank does not reach them: `Forest4LogsDenTest`). |
| D26 | nothing one-shot closes the way out: the trunk rolls once and breaks, the hollows can be jumped out of (48 deep), the jaws shut for 1 s and open again, the stones fall once, the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | a row of three dark hollows in the floor with a trunk on a hill behind its line |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. |
| Side of | forest-logs |
| Status | built 2026-12-13 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: the snares are cut (a hung hero is safe from the trunk, which would give the den a second answer) and a leg-hold lies between each line and its hollows instead; the trunk rolls LEFT from a hill on the right (the hero comes from the left, `RollingTrunk` rolls toward the line side), so the hollows lie behind the line on the left and the break is an 80 px sheer face (the start bank for the first trunk, the first hill's face for the second: D244); there are two hedgehogs in each row (the near hollows) and the far hollow is the empty, safe one, which is the tightest race (one hollow, fixed margin of about 1 frame, so a few frames of lateness kill: the share); the first row has hollows at x 232, 280, 328 and the second at 736, 784, 832, the trunks at x 584 (line 448) and x 1096 (line 960), the coin at x 792. Simplest-path choices and the open points are in the report. Reworked 2026-12-13 (the author's decision: the learned route was 35.2 s, far too long to replay): ONE trunk section instead of two (the second row, its trunk, hill, jaws, stone and hedgehogs are cut), the hill has one 16 px tread instead of four, the exit stands at x 704-720 instead of against the right wall (the den keeps its 1280 px; the stretch right of the exit is bare cave nobody needs), the coin moved to the first row's middle hollow. The share of one race alone was 28 % (the second race had made it 7 %); it is now 8.8 % by the hero looking at the trunk before each jump back, two beats late and never early, which costs the learned route nothing. For the playtest: the den now rests on one race, so a real player who dawdles after crossing the line is caught as the scripted one is; the exit mid-room is the simplest way to shorten the walk. |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D244, D260, D261, D277 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| start alcove | bank block x 112-160, top y 224; one-way ledge x 48-112 @ 240 | the 80 px face that breaks the first trunk; nobody can climb back (D244) |
| floor | x 0-1280, top y 304 | hollows at x 232-264 (the safe one), 280-312 and 328-360 (32 wide, 48 deep) |
| `FallingStone` (ahead) | x 184 (zone x 48-200), lip y 48 | waits at the alcove |
| `Hedgehog` | x 284, x 332 (hollows 280 and 328) | one in each hollow but the far one; the coin's is x 284 |
| `LegHold` | x 392, zone 40, `window` 1 | between the hollows and the line; tripped and passed shut on the way in, jumped on the way back |
| `RollingTrunk` | x 584 (line x 448), on a hill of one 16 px tread and a 168 px top | rolls left, over the hollows, and breaks on the bank |
| hill | tread x 464-488 (top y 288), top x 488-656 @ 272 | one required jump up to the tread and one to the top |
| `Collectable` (coin) | x 288, y 336 | in the middle hollow |
| `RoomExit` | x 704-720, floor | right after the hill; the cave runs bare to its right wall |
| `ReturnPortal` | x 16-24, y 256-304 | |

### forest-combs-cave

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-combs` (1280 px, x 30464-31744; not in the linear list, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | Which way do I look? A hard cave with nothing to take ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): three stations of one pattern. A lip spider's silk column hangs over the place where he would wait, a stationary beetle stands where he would pass, and from the first step past the wait to the far side of the root a **comb** of ten lance roots on one clock fills the floor, about 19 px apart, so that no one can stand between two (the hero is 14 px wide, a thrust 8 px): the whole stretch of about 170 px thrusts for 1.5 s of every 3.1. Up for the silk, down and ahead for the beetle, and the root clock: he waits for the thrust to sink and runs through the comb, hopping the beetle, and has to be past the last root before it thrusts again. There is no ground in the stretch to wait on, whatever he does to the silk or the beetle (the author's decision of 2026-12-13, [D283](DECISIONS.md#d283-forest-4-gets-six-caves-and-each-page-lies-in-one-place-960-2026-12-13-details-d205-d209-d261-d277-d278-amends-d230-and-d243)). |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | spider, beetle, clocked-column |
| Mastered route | the escape, measured, not a time budget (D173): **29.4 to 30.8 % of 1000 imprecise tries get out** on each of four seeds (30.7, 29.4, 30.8 and 29.7), mean 30.15 % (the aim is 30 %, met within D277's band of 2 points; `Forest4CombsCaveTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that is hit ends there. The learned route is 940 frames (15.7 s) from the entrance with its waits (under 20 s, the author's decision of 2026-12-13): to the stand just left of the comb (body-centre x 260.3, 640.9 and 972.1: the last place the walk can end before the first root's column, which lies 0.1 to 0.2 px from his body), wait there until the roots have just sunk (up to 3.1 s), run through the comb, hop the beetle (take-offs at 326, 706 and 1037, holding right through the whole jump) and be past the last root's column (x 454, 836 and 1172) before the next thrust. The calm of the roots, with its warning, is 1.6 s and the run from the stand is about 1.55 s, so the leaving has a margin of 4 frames; each station lets through about 67 % of the tries (a late start of 0 to 4 frames; a start of 5 or more is caught by the thrust). A hero who walks on is hit at the first station; one who jumps at every step is hit. **No cheat does better than the learned route** (author's decision of 2026-12-13, after the first two builds left ground close to the root: the free ground between the beetle and the root, 30 to 70 px from it, from which a hero who hopped the beetle and waited got out at up to 100 % of his tries, and the spot right of the silk columns that a hero reached by baiting the beetle). Each is a scripted hero of `Forest4CombsCaveTest`, four seeds of the stated number of tries with the learned route's imprecision, played at each station alone (the others learned) and at all three; the limit is 35 % (the aim and five points): the beetle bait (touches it, backs out, waits closer): 0.0 % at every station and at all three (4 x 250); the careful bait (sets the spiders off first): 0.0 % (4 x 100); a hero who runs through without waiting, starting anywhere in the roots' 3.1 s: 0.0 % (4 x 250); a hero who hops the beetle and waits where he lands, for every landing from 14 to 154 px past the take-off in steps of 20, at each station and at all three: 0.0 % at every landing (4 x 100; on the build before, 29.5 to 100 %, 100 % at landings 54 to 94 px at all three stations); a hero who climbs the station's shelf with every spider and beetle already dead and waits at its east end: 14.0, 29.8 and 29.9 % at the stations alone, **34.1 % at all three** (4 x 250), the closest to the limit (the same distance from the first root as the learned stand, within one frame of walking). The comb is the reason: with ten thrusts about 19 px apart nothing from the stand to the last root can be stood on, so the only ground close to the root is the stand itself (`Forest4CombsCaveTest`: `aHeroWhoBaitsABeetleToWaitCloser...`, `aCarefulBait...`, `aHeroWhoRunsThrough...`, `aHeroWhoHopsTheBeetleAndWaits...`, `aHeroWhoClimbsTheShelves...`) |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the spiders, beetles and roots are rebuilt (a root restarts at its authored phase). The slowest imprecise try is about 22 s (three waits of up to 3.1 s), the learned route 15.7 s. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level always works |
| Optional | none: no coin, no page, no fireball. The one-way ledge at x 876-972 @176 is empty; it lies over the third spider's shelf (a hop of 64 px from the shelf, 64 px over it), so he reaches it only past that spider. In `forest-combs` the cave's decoy portal ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on three stacked one-way ledges over the entrance (x 17776-17808 @232, x 17776-17872 @160 and x 17776-17904 @88), nothing is on them |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the three combs of ten lance roots, each with a spider's shelf before it and a beetle in it |
| Look | a **cave** ([ART_DIRECTION.md](ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py` (the thicket cave's arrangement, mirrored: roof, horns, mounds, face and far pieces); its wall is its own |
| Side of | forest-combs |
| Status | built 2026-12-13 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](FOREST_CAVES_DRAFTS.md), reworked twice the same day on the author's decisions; measured with scripted heroes, not played by a person yet. Changes from the draft: the spiders are three (one per station, as drafted; the draft's two at 220 and 860 stood on two ledges), each on an 80 px solid shelf at y 240 (x 188-268, 568-648, 899-979) with a lip at the east end and a silk thread of 64 px to the floor (`Spider` on a traced route); the beetles are stationary (`offNeg` and `offPos` 0) at x 326, 706 and 1037 (draft 380, 820, 1020); the roots are **thirty**, ten to a station, `period` 3.1 and `jet` 1.5 (the longest a thrust may last, and the loader keeps a calm of 1.6 s with the assisted warning) with phases 0, 1.0 and 2.0 s per station (all ten of a station on one clock): the last of each at x 432, 816 and 1150 (draft 300, 500, 1120), the first at x 263.5, 644.1 and 975.2, the others between them 18.7 to 19.4 px apart (a column is 8 px wide: the gap is 10.7 to 11.4 px, under the hero's 14), so the learned stand lies 0.1 to 0.2 px from the first column; the empty ledge is 96 px wide (a one-way platform is built of 32 px segments) and lies over the third shelf. **Not kept:** "the ledges are the slower, safer way": the shelves are guarded by their spiders, and the learned route is the floor. **History:** the first build had no ground to stop a hero from waiting 30 to 70 px from the root after the beetle (hop-then-wait: up to 100 %); the first rework added a second spider and shelf to each station so that backing out of the beetle's trigger crossed the silk (bait 0 %), which left the hop-then-wait and a careful bait (set the spiders off first: 100 % in 33.9 s); this rework (the author: no ground close to the root at all) fills the stretch with the comb and takes the second spiders and shelves out again (they closed only the bait, and the 22 px shelf at y 208 was a perch 30 px nearer the root). **Open for the playtest:** the thirty roots thrust on three clocks at once (the sound of ten roots' warning on one frame has not been heard; the burl sprites stand about 19 px apart under the beetle's 24 px frame, so the beetle is drawn over two burls); a person may find the beetle redundant now that the comb forbids waiting (it still forces the hop and the blast to be outrun). The portal stands on the top of three stacked one-way ledges over the entrance of `forest-combs` (the foreground's `near-fern` moved from x -88 to -200 and `rise-reeds` from -58 to -160 so that no piece covers a ledge, rule B). |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D230, D260, D261, D277 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor | x 0-1280, top y 304 | no gaps |
| shelves (solid, 80 x 16) | x 188, 568 and 899, top y 240 | the spiders' floors |
| `Spider` (traced route) | from each shelf's west end to its east lip, then a thread of 64 px; silk column x 264-272, 644-652 and 975-983 | `Lip Spider`, the Forest-3 shape |
| `Beetle` | x 326, 706 and 1037 (centres 338, 718, 1049), stationary | trigger from body-centre x 312, 692 and 1023; stands in the comb |
| `LanceRoot` (the comb) | ten per station, 9 at x 263.5-413.3, 644.1-796.9 and 975.2-1130.6 (ids 11680-11706) and the last at x 432, 816 and 1150 (ids 11670-11672); `period` 3.1, `jet` 1.5, `phase` 0, 1.0, 2.0 (one per station) | columns 8 px wide, gaps 10.7 to 11.4 px: no standing between; the first column 0.1 to 0.2 px right of the learned stand |
| one-way ledge | x 876-972 @ 176 | empty |
| `RoomExit` | x 1248, floor | |
| `ReturnPortal` | x 16, floor | opens after 15 deaths |

### forest-scar-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-scar` (1280 px, x 31840-33120; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | The hell den: in the dark, can you stand still where nothing lets you? Two owls (they dive at a hero who moves while their eyes are open), puffballs, brambles and lance roots, all on a 4.0 s clock. He moves only while an owl's eyes are shut and stands still in pockets between the hazards. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | owl, puffball, bramble, clocked-column |
| Mastered route | the escape, measured (D173): about 5 % of imprecise tries get out; 4.1 to 6.1 % on four seeds of 1000, mean 5.4 % (aim 5 %, D277 band). The learned route is about 17.3 s (1036 frames). Stand at 150, 330, 490, 548, 685, 868, 1074, 1128, hops at 210, 396, 756, 972. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths a violet return portal opens at the left |
| Optional | one coin on the one-way ledge x 868-932 @240 under the second owl (coin at x 892 in map, 900 centre). Taken in the second dark window, then off the ledge's right end to the take-off at 972. Lost on a death (D26) |
| D26 | the way out needs no ammunition |
| Side of | forest-scar |
| Status | built 2026-12-13 from the draft; measured with scripted heroes, not played yet. Changes from the draft: ledge 224 -> 240 (a jump apex is 77 px); first-screen ledge dropped; owl A 320 -> 344 (must not see the portal within 288 px); puffballs 168/506/700/1090, brambles 240 (w72)/408 (w56, right)/790 (w64)/980 (w64, right), lances 570/1146, owl B 900 phase 2.0, all periods 4.0 and phases tuned for the share; no tree grows in a cave (D162, D209), so each owl stands on a one-way ledge of rock 64 x 16 (x 32168-32232 and 32724-32788, top on its feet line, world y 96; no bough drawn): the owl's `perch` property `rock`, allowed only in a cave (`Owl.problem`, `OwlTest`; `check_tiled_links.py` mirrors it). The ledges are one-way, so they hide nothing from the owl's sight and the share is unchanged. |
| Decisions | D3, D26, D167, D173, D205, D209, D261, D277 |

### forest-pale-cave

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-pale` (1280 px, x 33216-34496; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | The three storeys (#960): a soft cave of hedgehogs, a snail, two bats and a leading stone in three storeys, climbed from left to right in one short way (the author, 2026-12-13: a cave tried again and again is an ordinary room's length). Can you find the way and keep your head? The page lies in a short dead end off the first climb. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | hedgehog, snail, bat-enemy, falling-stone, lore-page |
| Mastered route | the escape, measured, not a time budget (D173): **26.1, 26.1, 26.0 and 26.4 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337 (mean 26.15 %; aim 25 %, within D277's +-2; `Forest4PaleCaveTest` holds the mean of the four within 3 points)**. The learned route is 16.1 s from the entrance (966 frames; 1080 frames, 18.0 s, with the page): wait the hedgehog soft and pass it, stop before the snail and hop its gob in the 48 px low passage, up the first shaft onto the middle storey (the snail turns and fires at his back as he stands in the shaft), along it past two hedgehogs, up the second shaft onto the top storey, right under two bats (each crossed while it is high) and a leading stone, out. The imprecise hero starts up to 1 s late and each timed action moves up to 12 frames; what costs the tries is the gob hop in the 48 px passage, the shaft with the second gob behind him and the two bats' windows |
| First learning | not measured (#135) |
| Retry cost | the whole side room, instantly (D3). A try is up to about 17 s (page excluded); the way out is under 20 s, the length of an ordinary room. After 15 deaths in a row a violet return portal opens at the left. The pause menu's Restart Level always works |
| Optional | lore page 6 (#960) in the dead end under the middle storey's first stretch (a `Collectable`, `page` 6, room x 700, floor, 100 px right of the first shaft): a detour of 114 frames from the route (with the page 1080 frames, the snail's second gob hopped in the dead end). No coin. A death loses it, carried out it is the hero's (D26, D199) |
| D26 | nothing one-shot closes the way: no answer needs ammunition; hedgehogs soften again, the stones are spent after they land |
| Hints | none |
| Landmark | three storeys of low passages, two shafts |
| Look | a cave (ART_DIRECTION.md, "Cave side rooms"): typed rock in `tools/cave_rooms.py`, entry `forest-pale-cave`; slabs 16 px thick make the 48 px passages (low ceiling x 16-544 @240, middle floor x 640-1000 @240, middle ceiling x 640-920 @176, top floor x 1000-1264 @176) and 16 px walls close the shafts (x 544, x 904, x 1000) and the page's dead end (x 736) |
| Side of | forest-pale |
| Status | built 2026-12-13 (#960) from the draft, shortened the same day (the author: the first build's way out was 40.2 s, far too long to replay again and again; now 16.1 s); measured with scripted heroes, not played yet. Changes from the draft: the way climbs only to the right through two shafts, not back and forth over the full width (three storeys of 1170 px each), so the cave is short; the snail stands in the low passage and the hedgehogs in the middle one (a snail that turned is shot at by it from behind, so the hero is in its sight in the shaft); TWO bats on the top storey (fewer elements did not reach the aim) and one leading stone, the hedgehog at the entrance side stands 200 px from the start (D221) and the snail 400 px from it so that its gob does not fall on the entrance. The portal stands on two stacked one-way ledges over the 224 px block of `forest-pale` (room x 664-728 @152 and x 620-748 @80, 72 px apart), not over the entrance: the crown at the entrance conflicts. Two hops up from the block take him in; no running jump from the floor or the block does (`Forest4PaleCaveTest`). Map width widened to column 2158 and the Deadline to 35136 px by hand; the integrator redoes both |
| Decisions | D3, D26, D45, D167, D173, D199, D205, D209, D230, D260, D261, D277 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| floor, ceiling, walls | floor top y 304; `cave-ceiling` 48 thick; walls 16 | |
| low ceiling (solid) | x 16-544, top y 240, 16 thick | the low passage is 48 px high; a wall x 544-560 from y 48 closes its right end |
| middle floor (solid) | x 640-1000, top y 240, 16 thick | roof of the page's dead end (x 640-736, closed by a wall x 736 from y 256) |
| middle ceiling (solid) | x 640-920, top y 176, 16 thick | the middle passage is 48 px high; a wall x 904-920 from y 48 closes the left of the second shaft |
| top floor (solid) | x 1000-1264, top y 176, 16 thick | a wall x 1000-1016 from y 192 closes the right of the second shaft; the shafts are x 560-640 and x 920-1000 (80 px) |
| `Hedgehog` | floor x 250 (low); middle storey x 740, 850 | |
| `Snail` | floor x 470 | |
| `Bat` (vertical) | x 1050 and 1140, top y 121, offsets 2.6875 and 2.9375 | top storey |
| `FallingStone` (ahead) | x 1235 | zone y 128, 48 high |
| `Collectable` page 6 | x 700 | dead end |
| `RoomExit` | x 1248, top storey | |
| `ReturnPortal` | x 16 | opens after 15 deaths |
| `DecoyPortal` (in `forest-pale`) | room x 628-660, y 32-80 | on the upper ledge; ledges are `Platform`s |

