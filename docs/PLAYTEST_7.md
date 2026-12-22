# Seventh playtest: the author plays the longer Forest

**Status: open** (2026-12-11). The author played the whole of the Forest as built so far and sent the remarks the same day; the author decided all of them the same day. This document records the feedback, its analysis against the build, the author's decisions and the GitHub issue that tracks each change. Decisions are summarized in [D270](DECISIONS.md#d270-seventh-playtest-the-forest-asks-for-jumps-and-variety-971-to-975-2026-12-11); the work is listed on the Forest umbrella [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942).

## Session

| Field | Value |
| --- | --- |
| Build | The **desktop build** of `main` after [PR 968](https://github.com/jlogicgames/edgard_in_kimeria/pull/968) (ba09cfe4 or later, the author's word): `forest-0`, `forest-1` (12 rooms), `forest-2` (14 rooms), `forest-3` (16 rooms) with the healer and the boss at its end, the first cave in `forest-1-guard` |
| Participants | The author. This is the author's own run, kept apart from external rounds (ROADMAP, D33) |
| Input | A gamepad |
| Content | Everything to the end: "I finished it completely" |
| Run time | Not timed on this run; the author's words on it: "the first time was not easy". Timed on a later run (2026-12-13, the desktop build on macOS, played with the keyboard, of `main` after [PR 1007](https://github.com/jlogicgames/edgard_in_kimeria/pull/1007): `forest-0` to `forest-4`, the healer and the boss, without the caves of `forest-4`): 2797 s of build time, about 2200 s (about 36.5 minutes) of play once some 10 minutes of interruptions are taken off, the author's estimate. That is about 3 times the clean run of about 12 minutes (docs/FOREST_PLAN.md) and about 33 s a room over 66 rooms, half the 60 s a room D218 assumes for a new player (F6). The author closed the request for a further timed run on 2026-12-22 |
| Form | A written message in Russian, translated here (AGENTS.md: docs are English) |
| Received | 2026-12-11 |

## What this playtest did not measure

- **No death counts, and one time only.** The author timed a later run (F6), counted from the build's running time; deaths were not counted, and first learning by a new player is still unmeasured as a whole ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- **One player, the author,** who knows every room; the web build and touch were not played. The first run was played with a gamepad, the later timed one (F6) with the keyboard on macOS.
- **`forest-4` and the caves of `forest-2` to `forest-4`** were not in the build (they are being built under [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958), [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) and [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)).

## What this playtest verified

The author played every room of `forest-1` to `forest-3` through. The remarks said nothing about the boxes below, so each was ticked on the author's word (2026-12-11), with a comment citing this document:

| Issue | Box | Evidence |
| --- | --- | --- |
| [#946](https://github.com/jlogicgames/edgard_in_kimeria/issues/946) | An unhurried player passes each reworked `forest-1` room as easily as before | the author's run, accepted by the author |
| [#949](https://github.com/jlogicgames/edgard_in_kimeria/issues/949) | The magpie's shadow on the floor is seen in time to stop | the author's run, accepted by the author |
| [#950](https://github.com/jlogicgames/edgard_in_kimeria/issues/950) | A player understands from the hedgehog's body alone when it is soft | the author's run, accepted by the author |
| [#951](https://github.com/jlogicgames/edgard_in_kimeria/issues/951) | The trunk's hollow is understood as the hiding place | the author's run, accepted by the author |
| [#952](https://github.com/jlogicgames/edgard_in_kimeria/issues/952) | Every new `forest-2` room is played through, every danger seen before it kills (D71) | the author's run, accepted by the author |
| [#953](https://github.com/jlogicgames/edgard_in_kimeria/issues/953) | `forest-2` leads into `forest-3`, and Continue works in both | the author's run, accepted by the author |
| [#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954) | Every new `forest-3` room is played through, every danger seen before it kills (D71) | the author's run, accepted by the author |

**Checked again on 2026-12-12.** The author went through [#945](https://github.com/jlogicgames/edgard_in_kimeria/issues/945), [#949](https://github.com/jlogicgames/edgard_in_kimeria/issues/949), [#950](https://github.com/jlogicgames/edgard_in_kimeria/issues/950) and [#951](https://github.com/jlogicgames/edgard_in_kimeria/issues/951) in the running game, saw each in play and approved it: the stone that strikes ahead is told apart from a plain stone before it falls (#945, the one box that waited for a player), and the three boxes above are now the author's own sight, no longer an acceptance by silence. The four issues are closed.

**Checked on 2026-12-13, after the timed run (F6).** On the author's word the following running-game boxes were ticked, each with a comment citing this document: [#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958) (every `forest-4` room played through, every danger seen before it strikes), [#972](https://github.com/jlogicgames/edgard_in_kimeria/issues/972) (no two rooms in a row feel like the same room; only the owl rooms feel a little alike, "but on the whole fine"), and [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974) and [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975) (the hero has to jump in every room; played with the keyboard, not the gamepad the boxes name, and accepted by the author). [#971](https://github.com/jlogicgames/edgard_in_kimeria/issues/971) was ticked the same day on the author's later word: a few places where the hero must land on the very edge are interesting, a test of skill; most jumps feel routine, "but that is fine, better than just running right".

The box of [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942), "the author plays the whole Forest through", was ticked on the author's word on 2026-12-13: the run of F6 went from `forest-0` to the boss; the caves of `forest-4` ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) were not in the build, and the author judged that they change nothing much.

## How the rooms were measured

The analysis below is measured on the maps (`assets/tiles/forest-1.tmx` to `forest-3.tmx`), the room cards and `BlindRunnerTest`, at ba09cfe4:

- **Ground:** for every 16 px column of a room, the top of the solid stack joined to the map's bottom (one-way platforms and room walls left out). A **step** is a change of that height; a **pit** is a run of columns with no such stack. The jump reaches 77 px (GAME_DESIGN, hero), and there is no step-up: every rise needs a jump.
- **Floor traps:** `LegHold`, `ThornRoot`, `ThornTuft`, `LanceRoot`, `Deadfall`, `ExplosiveRoot`, `ExplosiveStump`, `FalseHoneyFungus`, `Puffball`.
- **Mastered time:** the `Beat time` of each card. `forest-1` (its ten carded rooms with a time) 71 s (about 114 s for the twelve rooms after [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973)), `forest-2` 114 s (about 120 s after [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974)), `forest-3` 204 s; with `forest-0` (about 43 s) and the boss (29 s), about 7.7 minutes. `forest-4` adds about 5 minutes by its plan ([FOREST_PLAN.md](FOREST_PLAN.md)).
- **Blind runs** (`BlindRunnerTest`, `core/build/reports/blind-runner.txt`): every room is within its level's limit; no room of `forest-3` lets a blind run through (0 of 100), and `forest-2`'s worst is 5 of 100.

| Level | Rooms with no step and no pit | Rooms with only 16 px steps or one pit | Rooms with 0 or 1 floor trap | Rooms with a run of 3 or more jumps |
| --- | --- | --- | --- | --- |
| `forest-1` | guard, bramble, tree | mob, deadfall, escalators, traps | all 12 | escalators (supports), the branch climbs |
| `forest-2` | walls (a branch climb), roost, gate, hollow | entry, canopy, scree, ditch, verge | 9 of 14 | canopy (platforms), walls (branches) |
| `forest-3` | (none; perch, teeth, fork and wolfrun have pits only) | nest, ridge, copse | 10 of 16 | teeth (five pits), tumble, ruts, chimes, brow (bumps) |

**Repeated rooms** (same ground, same threats): `forest-tumble`, `forest-ruts`, `forest-chimes` and `forest-brow` share one ground of bumps and hollows (15 to 16 steps of up to 80 px) and two trunks each; the magpie stands in 7 of the 16 rooms of `forest-3`; `forest-copse` and `forest-fork` share seven threat types and one long shape; `forest-glade`, `forest-ridge` and `forest-wolfrun` are each a wolf with thorn roots; in `forest-2`, `forest-hollow` and `forest-sieve` are swarms over thorn roots on flat floor, `forest-weir` and `forest-gate` a stone and a RedMob on nearly flat floor.

## Feedback, analysis and decisions

The feedback arrived in Russian; it is translated here. F-numbers follow the order of the message.

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F0 | "I played the new version and finished it completely; I like it. It is fine for now, but it is still not hard enough." "I did not time my run, I will count it later, but the first time was not easy." | A positive report on the whole of `forest-0` to `forest-3`; the blind-run gate (D228) is met everywhere, so "not hard enough" is not about blind running but about what a skilled player is asked to do (F1, F2). | Recorded; the boxes above ticked on the author's word. The run time is to come. | [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942) |
| F1 | "We need more traps on the floor." | Measured above: 31 of 42 rooms hold 0 or 1 floor trap. No rule sets an amount: D105 counts beats of any kind, D220 ties uneven ground to a trap without saying how much of either. | Decided (author, 2026-12-11): more floor traps on the route, in the reworks of every level (F3) and through the jump rule, which counts a floor trap that must be jumped as a required jump. | [#971](https://github.com/jlogicgames/edgard_in_kimeria/issues/971), [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974), [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975) |
| F2 | "And more steps and ledges on the route, so that you have to jump rather than just run; sometimes ones that need more than one jump, with mosquitoes, spikes and so on there." | Measured above: seven rooms can be crossed on level ground and most of `forest-1` and `forest-2` ask for a 16 px step at most, while the jump reaches 77 px. Runs of jumps exist in five rooms. Plain geometry is not a beat (D105), so nothing asks for it today. | Decided (author, 2026-12-11): **a new room rule with a gate**: at least 3 / 4 / 5 / 6 required jumps on the mastered route of every ordinary room of `forest-1` / `forest-2` / `forest-3` / `forest-4`, and from `forest-2` one chain of jumps in a row with a threat beside it, 2 jumps in `forest-2`, 3 from `forest-3`. A required jump: without it the hero falls in a pit, cannot climb a ledge, or steps on a floor trap. Applied to `forest-1` to `forest-3` (the reworks) and to `forest-4` as it is built. Rejected: reworking the flat rooms without a rule; only new rooms; 4/6/8 or 2/3/4. Open: whether caves fall under it (#971). | [#971](https://github.com/jlogicgames/edgard_in_kimeria/issues/971) |
| F3 | "Still, the game is quick to finish: we need to make it longer." | About 7.7 minutes mastered today, about 13 with `forest-4` (above). | Decided (author, 2026-12-11): **longer rooms, not more rooms**: every room of `forest-1` to `forest-3` grows by about 2 to 4 s through its new jumping stretch, never over 20 s at its slowest start (D219), keeping D105's density, so the stretch carries threats and is not padding (D218). `forest-copse` and `forest-fork` have under 1 s left and take their jumps in place of a flat stretch. Rejected: more rooms; both; waiting for `forest-4` and the timed run. | [#973](https://github.com/jlogicgames/edgard_in_kimeria/issues/973), [#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974), [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975) |
| F4 | "And make the rooms more varied, so the player meets no repetition and no boredom." | D72 keeps threats from repeating as a list, but nothing compares the shape of rooms; the repeats are listed above. | Decided (author, 2026-12-11): **a new room rule with a gate**: each card names the room's shape from a fixed list; no two rooms in a row of one shape and no shape more than twice in a level; the repeats are reworked (in `forest-3` the trunk rooms, the magpie's spread, copse and fork). Rejected: reworking the repeats without a rule; leaving them. | [#972](https://github.com/jlogicgames/edgard_in_kimeria/issues/972), [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975) |
| F5 | "I played the desktop version with a gamepad." | Session data. | Recorded in the session table. | - |
| F6 | (2026-12-13, a later build, desktop on macOS, the keyboard) "I finished the latest build in 2797 s." "Take off about 10 minutes, I was interrupted." "It feels somehow easy, even the hell rooms. Although I am an experienced player and know the mechanics. A speedrun no longer works: you have to count the traps' timing. But there are few traps, to my mind very few; that is for later." "I would like more traps in the Forest as a whole: more fun and more jumping, more attention to the game." | About 36.5 minutes of play, 3 times the clean run and about 33 s a room (the session table). The blind-run gate (D228) and the jump rule (D271) hold: the run cannot be held-right through. What is missing is density: a known room asks for little attention. | Decided (author, 2026-12-13): more traps in the Forest as a whole, not only in the hell rooms; how much and by which rule was still open then. The amounts were set on 2026-12-17 and built on 2026-12-18 (fourteen caves, 211 objects in the rooms; forecast of the run 72.9 minutes, scripted heroes); the author accepted the result unplayed ([Playtest 9](PLAYTEST_9.md#since-the-playtest), [D307](DECISIONS.md#d307-the-harder-forest-as-built-replaces-its-aims-1013-2026-12-18-amends-d300-d301-d302-d303)). | [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013) |

## What other sessions take in

- **`forest-4`** ([#958](https://github.com/jlogicgames/edgard_in_kimeria/issues/958)): its rooms are built to both rules now (6 required jumps, a chain of 3, a shape on each card, more floor traps), so they need no rework later; a comment on #958 says so.
- **The caves** ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): exempt from D72 and D105 (D205); whether the jump rule applies is open in #971, and a comment on #960 says so.

## Where the reworks stand

- **`forest-2`** ([#974](https://github.com/jlogicgames/edgard_in_kimeria/issues/974), 2026-12-12): thirteen of fourteen rooms ask for at least 4 required jumps and a chain of 2 beside a threat, each card carries its `Shape`, `Jumps` and `Jump chain`, and `forest-2` is out of `SHAPE_RATCHET`. `forest-roost` stays in `JUMP_RATCHET` by the author's decision: widening it fails the D76 contrast gate. *Follow-up, 2026-12-22 ([#1004](https://github.com/jlogicgames/edgard_in_kimeria/issues/1004), D310): a width of 192 px passes the contrast gate with `backdropx` 1952 and the tree moved, and `forest-roost` has left `JUMP_RATCHET`; the sentence above is the state of 2026-12-12.* The level's mastered time grows from 114 s to about 120 s, less than the 2 to 4 s a room the author asked for (`DECISIONS.md`). Blind runs: no room over 5 of 100. Every number is a scripted hero's, none was played by a person, so the issue stays open until the author plays the level. Landed in [PR 998](https://github.com/jlogicgames/edgard_in_kimeria/pull/998).
- **`forest-3`** ([#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), 2026-12-12): all sixteen ordinary rooms are rebuilt to D271 and D272 and each card carries its `Shape`, `Jumps` and `Jump chain`; the level's mastered time grows from about 3 min 24 s to about 3 min 45 s (`docs/FOREST_PLAN.md`). The four trunk rooms now differ in ground, the magpie leaves `forest-ridge` and `forest-wolfrun` (it stood in 7 of 16 rooms), and no room is over 20 s at its slowest start in either setting of the longer-warnings assist. Every number is a scripted hero's, none was played by a person, so the issue stays open until the author plays the level. Landed in [PR 996](https://github.com/jlogicgames/edgard_in_kimeria/pull/996); the decision and the one pin that moved (`DecorTest`, crowns of `forest-3` 24 to 25) are in [D270](DECISIONS.md#d270-seventh-playtest-the-forest-asks-for-jumps-and-variety-971-to-975-2026-12-11).

## Patterns

- **Hard enough to stop a blind run, but asking little skill** ([#971](https://github.com/jlogicgames/edgard_in_kimeria/issues/971)). The blind-run gate did its job; the author asks for skill, which means jumps and floor traps, not more threats in the air.
- **Variety was guarded for threats, not for shapes.** D72 keeps the list of threats fresh, while four rooms of one level can share one ground.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D270](DECISIONS.md#d270-seventh-playtest-the-forest-asks-for-jumps-and-variety-971-to-975-2026-12-11). "Run time" in the session table is final: no further timed run is asked for (the author, 2026-12-22).
