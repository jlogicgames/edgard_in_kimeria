# Ninth playtest: the author plays the whole Forest with its caves

**Status: open** (2026-12-17). The author played the whole Forest from start to end and sent the remarks the same day. This document records the feedback, its analysis against the build, the decisions and the GitHub issue that tracks each change. The four faults were repaired with this document ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107), [D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17)); the author has not checked them in the game yet, except F5 and F6 ([#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100)), which he accepted unplayed on 2026-12-18. Of the harder Forest only the first three caves have landed ([#1109](https://github.com/jlogicgames/edgard_in_kimeria/pull/1109)); the other caves and the rooms have not ([Since the playtest](#since-the-playtest)).

## Session

| Field | Value |
| --- | --- |
| Build | The **desktop build** on macOS of `main` at 55fabfee |
| Participants | The author. This is the author's own run, kept apart from external rounds (ROADMAP, D33) |
| Input | The keyboard |
| Content | The whole game from start to end, with the caves; the texts read quickly, the traps known |
| Run time | 50:52 |
| Deaths | Not counted |
| Form | A written message in Russian, translated here (AGENTS.md: docs are English) |
| Received | 2026-12-17 |

## What this playtest did not measure

- **No deaths and no time by room or level.** One number for the whole run; how it divides between the rooms, the caves and the book is not known.
- **One player, the author,** who knows every trap. First learning by a new player stays unmeasured as a whole ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- **The gamepad, the web build, Android and touch** were not played.
- **The repairs of this round** were not in the build: each has its own box "check in the running game" in its issue.

## What this playtest verified

At first no box was ticked. The same day the author said that their run, the book read, counts as the check of what it went through, and asked for the boxes to be ticked and the finished issues closed. A plain play-through on desktop with the keyboard, not a targeted check; it covers what was in 55fabfee and drew no remark.

| Issue | Verified by the run | Where it stands |
| --- | --- | --- |
| [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947) | the knots of `forest-2` | closed |
| [#955](https://github.com/jlogicgames/edgard_in_kimeria/issues/955) | the owl and its sounds, accepted; its eyes read | closed |
| [#957](https://github.com/jlogicgames/edgard_in_kimeria/issues/957) | the bramble chase wall and its sounds, accepted | closed; the frame rate on the web and Android moved to [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) and [#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765) |
| [#980](https://github.com/jlogicgames/edgard_in_kimeria/issues/980) | the framed count at a level's end | closed |
| [#1010](https://github.com/jlogicgames/edgard_in_kimeria/issues/1010) | the way back from `forest-verge-den` | closed |
| [#1012](https://github.com/jlogicgames/edgard_in_kimeria/issues/1012) | the hero stands on a ledge (desktop) | closed; web in [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) |
| [#1048](https://github.com/jlogicgames/edgard_in_kimeria/issues/1048) | the moved crowns of `forest-4` | closed |
| [#1055](https://github.com/jlogicgames/edgard_in_kimeria/issues/1055) | the sway of bodies, bush and flowers; soft bodies lie still (desktop) | closed; web and phone in [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) |
| [#1092](https://github.com/jlogicgames/edgard_in_kimeria/issues/1092) | grass on every open top (desktop) | closed; web in [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) |
| [#956](https://github.com/jlogicgames/edgard_in_kimeria/issues/956) | the snare and its sounds, accepted | open: the swaying pose, a caught player finding the sword |
| [#1082](https://github.com/jlogicgames/edgard_in_kimeria/issues/1082) | the spreads after `forest-2` and `forest-3` (desktop) | open: the uk, pl, de and be texts (the language read is not recorded) |
| [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805) | the spread after `forest-1` (desktop) | open: the later regions |
| [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368) | the desktop build, the rotten log, the trap cues, the recoloured decor, the pluck (desktop) | open: German and Belarusian, touch labels, the ending pages, document notes |

The repairs of this round ([#1098](https://github.com/jlogicgames/edgard_in_kimeria/issues/1098) to [#1101](https://github.com/jlogicgames/edgard_in_kimeria/issues/1101)) and the new caves came after the build and are not covered.

## Feedback, analysis and decisions

F-numbers follow the order of the message.

### Faults

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "`forest-2`, room 7 of 14: why are the shelves there, when the page is gone?" | `forest-hollow`. The page moved into a cave with [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960); its two planks stayed only to keep the shape `shelves` (D272). The plank over the entrance of `forest-canopy` was left over in the same way. `forest-1-hive` has no ledge left, and the step of `forest-1-spider` is the pocket of the snail's first meeting. | Done ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107); not checked in game by the author): the three planks are gone, `forest-hollow` is `flat` (its neighbours are `pits` and `ledges`). The mastered times, jumps and the blind runner's passes are unchanged. | [#1101](https://github.com/jlogicgames/edgard_in_kimeria/issues/1101) |
| F3 | "`forest-4`, room 5 of 19: the owl sits in the air beside the tree, there is no branch." | `forest-roots`. The bough was made together with the bird. A room entered again, for example out of its cave, does not make its monsters anew but gives back the ones it remembers, alive or dead, so nothing made the bough and the owl sat in the air. Every room with an owl or a magpie on a bough had it. | Done ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107); not checked in game by the author): the bough belongs to the room and is made on every entry. | [#1098](https://github.com/jlogicgames/edgard_in_kimeria/issues/1098) |
| F4 | "`forest-combs-cave`: the roots are much louder than everything else." | Ten roots on one clock played one sample ten times in the same frame: up to 20 dB over one root. One root is no louder than the other trap sounds (`root_creak` RMS -19.4 dBFS, `root_thrust` -21.6, the median of the others about -22). | Done ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107); not checked in game by the author): traps that act in one frame sound once; the two sounds are unchanged. | [#1099](https://github.com/jlogicgames/edgard_in_kimeria/issues/1099) |
| F5 | "`forest-combs-cave`: a shelf is not drawn to its end." | The shelves end 3 to 12 px beside the 16 px tile columns and were drawn up to 13 px too wide on a side. So that the pale lip did not hide the spider's silk, the last tile had no lip (D296), which looked like a missing end. | Done ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107); the author did not play it and accepted it as it is, 2026-12-18): the shelves are drawn where they are, by layers of the same tiles beside the columns, with the lip to both ends; the exception of D296 is gone. | [#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100) |
| F6 | "`forest-scar-den`: the side roots go into the stone." | Two brambles grow from the true side of a block that was drawn 10 and 4 px wider. A scan of every room found one more, the first bramble of `forest-pale`, 12 px deep in the earth. | Done ([#1107](https://github.com/jlogicgames/edgard_in_kimeria/pull/1107); the author did not play it and accepted it as it is, 2026-12-18): the three blocks are drawn where they are, and a gate checks everything fixed to a side in every room. | [#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100) |

### Difficulty and time

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | "`forest-ruts-cave` is not hard at all." | The caves have a difficulty on their cards, the share of imprecise tries that get out (77 % down to 5 %, D277). | Decided (author, 2026-12-17): more bats, mosquito swarms and falling stones in every cave, by the tables of [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) and [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104); this cave gets its share there. Three caves were built first ([#1109](https://github.com/jlogicgames/edgard_in_kimeria/pull/1109)), this one after them: 45 % of imprecise tries get out, 67 % before ([#1113](https://github.com/jlogicgames/edgard_in_kimeria/pull/1113)). The author did not play it and accepted it as it is, 2026-12-18. | [#1102](https://github.com/jlogicgames/edgard_in_kimeria/issues/1102) |
| F7 | A question: "What is the target time of the Forest for an experienced player?" | None was ever set for a practised player with deaths. The mastered routes add up to about 12 minutes (D219); the author's run of 2026-12-13 took about 36.5 minutes without the caves of `forest-4` ([PLAYTEST_7.md](PLAYTEST_7.md)), this one 50:52 with them; 60 s a room for a new player (D218) is about 66 minutes and the boss. | Answered, and a target set (author, 2026-12-17): the author's own run shall take 60 minutes instead of 50:52, through harder and longer rooms. Later the same day the author chose amounts that are forecast above 60 minutes (below). | [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942), [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013) |
| F8 | A question: "Why eleven coins, when six are needed?" | D227, after the author's own example of ten coins for a price of six: some may be skipped. The surplus buys nothing yet ([#137](https://github.com/jlogicgames/edgard_in_kimeria/issues/137)); since 2026-12-18 it buys the fireballs, five coins ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), [#1118](https://github.com/jlogicgames/edgard_in_kimeria/issues/1118)). | Answered; no change. [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008) moves the extra coins of two dens to caves of their own. | [#137](https://github.com/jlogicgames/edgard_in_kimeria/issues/137), [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008) |
| F9 | "The caves are difficult, but the Forest itself is not, it does not feel as if the difficulty grows. Only one moment was hard, the one with two owls; everything else goes quickly." | The room cards agree: a beat takes 2.33, 2.18, 2.45 and 2.46 s in `forest-1` to `forest-4`, and a room asks for 5.7, 3.9, 6.0 and 6.2 jumps, so `forest-4` is no denser than `forest-3`. A cave has a measured difficulty, an ordinary room only the blind runner, so nothing holds the growth. | Decided (author, 2026-12-17): more roots, thorns, false fungi and mosquito swarms in the rooms, two to five times today's number by level ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)), aimed at the 60 minutes of F7, and later the same day all of them (below). The share of imprecise tries that pass, falling by level, is the measure before and after. All of it is built since (below). | [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013) |

## Since the playtest

- **Caves ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103), [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104)).** The author's numbers: bats and swarms in every cave, from five of each in the first to nineteen in the last, and more falling stones. All fourteen are built: `forest-1-guard-cave`, `forest-burrow-cave` and `forest-verge-den` ([#1109](https://github.com/jlogicgames/edgard_in_kimeria/pull/1109)), then the five of `forest-3` (tumble, copse den, ruts, fork den, thicket; [D300](DECISIONS.md#d300-the-caves-of-the-forest-hold-more-bats-swarms-and-stones-1103-1104-2026-12-17-amends-d72-d205-d260-d277)), the copse den with 30 stones and the fork den with 10 a screen (20 since it grew to two screens, D305), not 40 and 16: so many do not fit with a place to stand between them, and the author chose room to stand over the higher number; then the six of `forest-4` (noose den, roots, logs den, combs, scar den, pale) with the planned counts. The aims of difficulty are working settings, not the author's. The count for a cave that had no stone (4 in `forest-ruts-cave`, 5 in `forest-noose-den`, `forest-combs-cave` and `forest-scar-den`) was set by the orchestrating session; the author, who will not play these caves, accepted them as built (2026-12-18, in the author's words: they will not play these caves and are fine with them as they are). No way out of `forest-verge-den` with the longer warnings is known (`forest-scar-den` has one since #1108, 2026-12-18), and the learned way of `forest-logs-den` is caught there, though 29 % of its imprecise tries get out; that is older than this change ([#1108](https://github.com/jlogicgames/edgard_in_kimeria/issues/1108)).
- **The measure ([#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013), [#1110](https://github.com/jlogicgames/edgard_in_kimeria/pull/1110)).** A test plays every room and cave imprecisely and forecasts the author's run ([DEVELOPMENT.md](DEVELOPMENT.md#how-hard-a-room-is-and-how-long-the-author-takes)). On the maps of 55fabfee the share of tries that get through, mean of a level, was 78 / 85 / 83 / 76 % from `forest-1` to `forest-4`: the Forest does not grow harder, as F9 says. `forest-watch`, the two owls, came out at 58 %, among the ten hardest of the 58 rooms compared.
- **The amounts and the length (the author, 2026-12-17).** A first stage of 93 of the 211 new objects of [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) was forecast at about 60 minutes, all 211 at about 81 (66 to 106). The author chose **all 211**, so the target of the author's run moves from 60 to about 81 minutes. The 81 minutes are a forecast, not a measurement.
- **Built (2026-12-18).** All 211 objects of [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) are on `main`: `forest-3` ([D302](DECISIONS.md#d302-more-roots-thorns-false-fungi-and-swarms-in-forest-3-1105-2026-12-17)), `forest-4` ([D301](DECISIONS.md#d301-the-dangers-of-forest-4-in-the-authors-amounts-1105-2026-12-17)), then `forest-2` and `forest-1` ([D303](DECISIONS.md#d303-more-roots-thorns-false-fungi-and-swarms-in-forest-2-more-thorns-in-forest-1-1105-2026-12-18)), with the fourteen caves of D300. Final measure on `main` 54872cfb (scripted heroes only): mean share of imprecise tries that pass, from `forest-1` to `forest-4`, 81.3 / 81.8 / 72.6 / 63.5 % (81.4 / 84.7 / 82.8 / 75.8 before); forecast of the author's run 72.9 minutes (50.8 before; 7.8 of it assumed), not the 81 forecast for the plan. The share now falls from `forest-2` on; `forest-1` stays the mildest by thorns and the hardest by fights, as the brief said.
- **Accepted by the author, not played (2026-12-18).** The author will not play the Forest again and is content with it as built. This is an acceptance, not a result of play: the run of 72.9 minutes is a forecast and nobody has timed it. Everything left as built for the author's judgement after play stands as built: `forest-ridge`'s wolf on long pauses, `forest-copse`'s two roots with the longer warnings, `forest-cones` and `forest-1-mob` far easier than drawn, weir, burrow, gate and swing easier by the careless measure, faint mosquito swarms on a phone, `forest-weir`'s and `forest-verge`'s first dangers near the entrance, the caves' stone lips and lost rock ([D300](DECISIONS.md#d300-the-caves-of-the-forest-hold-more-bats-swarms-and-stones-1103-1104-2026-12-17-amends-d72-d205-d260-d277) to D303).
- **Open.** Before the measurement the author gave starting aims for the share in the rooms, 80 / 65 / 50 / 35 % by level. The forecast's own table puts all 211 objects at 75 / 77 / 69 / 62 %; whether the aims still stand is not decided ([#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013)).

## Patterns

- **What is left over shows.** Two planks without their page were seen in a run of 51 minutes; an object goes when the thing it carried goes.
- **The eye trusts the edge.** Three of the five faults are a picture that does not agree with the object on it by 3 to 13 px.
- **A state only a second visit shows.** The missing bough was never seen in a test or a frame, because both enter a room for the first time.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17).
