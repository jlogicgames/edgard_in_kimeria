# Ninth playtest: the author plays the whole Forest with its caves

**Status: open** (2026-12-17). The author played the whole Forest from start to end and sent the remarks the same day. This document records the feedback, its analysis against the build, the decisions and the GitHub issue that tracks each change. The four faults are repaired in the same change as this document; they are summarized in [D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17).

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

No box was ticked. The remarks name rooms with a fault; silence about the others is not evidence, and the author was not asked about them.

## Feedback, analysis and decisions

F-numbers follow the order of the message.

### Faults

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "`forest-2`, room 7 of 14: why are the shelves there, when the page is gone?" | `forest-hollow`. The page moved into a cave with [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960); its two planks stayed only to keep the shape `shelves` (D272). The plank over the entrance of `forest-canopy` was left over in the same way. `forest-1-hive` has no ledge left, and the step of `forest-1-spider` is the pocket of the snail's first meeting. | Done: the three planks are gone, `forest-hollow` is `flat` (its neighbours are `pits` and `ledges`). The mastered times, jumps and the blind runner's passes are unchanged. | [#1101](https://github.com/jlogicgames/edgard_in_kimeria/issues/1101) |
| F3 | "`forest-4`, room 5 of 19: the owl sits in the air beside the tree, there is no branch." | `forest-roots`. The bough was made together with the bird. A room entered again, for example out of its cave, does not make its monsters anew but gives back the ones it remembers, alive or dead, so nothing made the bough and the owl sat in the air. Every room with an owl or a magpie on a bough had it. | Done: the bough belongs to the room and is made on every entry. | [#1098](https://github.com/jlogicgames/edgard_in_kimeria/issues/1098) |
| F4 | "`forest-combs-cave`: the roots are much louder than everything else." | Ten roots on one clock played one sample ten times in the same frame: up to 20 dB over one root. One root is no louder than the other trap sounds (`root_creak` RMS -19.4 dBFS, `root_thrust` -21.6, the median of the others about -22). | Done: traps that act in one frame sound once; the two sounds are unchanged. | [#1099](https://github.com/jlogicgames/edgard_in_kimeria/issues/1099) |
| F5 | "`forest-combs-cave`: a shelf is not drawn to its end." | The shelves end 3 to 12 px beside the 16 px tile columns and were drawn up to 13 px too wide on a side. So that the pale lip did not hide the spider's silk, the last tile had no lip (D296), which looked like a missing end. | Done: the shelves are drawn where they are, by layers of the same tiles beside the columns, with the lip to both ends; the exception of D296 is gone. | [#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100) |
| F6 | "`forest-scar-den`: the side roots go into the stone." | Two brambles grow from the true side of a block that was drawn 10 and 4 px wider. A scan of every room found one more, the first bramble of `forest-pale`, 12 px deep in the earth. | Done: the three blocks are drawn where they are, and a gate checks everything fixed to a side in every room. | [#1100](https://github.com/jlogicgames/edgard_in_kimeria/issues/1100) |

### Difficulty and time

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | "`forest-ruts-cave` is not hard at all." | The caves have a difficulty on their cards, the share of imprecise tries that get out (77 % down to 5 %, D277). | Decided (author, 2026-12-17): more bats, mosquito swarms and falling stones in every cave, by the tables of [#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) and [#1104](https://github.com/jlogicgames/edgard_in_kimeria/issues/1104); this cave gets its share there. | [#1102](https://github.com/jlogicgames/edgard_in_kimeria/issues/1102) |
| F7 | A question: "What is the target time of the Forest for an experienced player?" | None was ever set for a practised player with deaths. The mastered routes add up to about 12 minutes (D219); the author's run of 2026-12-13 took about 36.5 minutes without the caves of `forest-4` ([PLAYTEST_7.md](PLAYTEST_7.md)), this one 50:52 with them; 60 s a room for a new player (D218) is about 66 minutes and the boss. | Answered, and a target set (author, 2026-12-17): the author's own run shall take 60 minutes instead of 50:52, through harder and longer rooms. | [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942), [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013) |
| F8 | A question: "Why eleven coins, when six are needed?" | D227, after the author's own example of ten coins for a price of six: some may be skipped. The surplus buys nothing yet ([#137](https://github.com/jlogicgames/edgard_in_kimeria/issues/137)). | Answered; no change. [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008) moves the extra coins of two dens to caves of their own. | [#137](https://github.com/jlogicgames/edgard_in_kimeria/issues/137), [#1008](https://github.com/jlogicgames/edgard_in_kimeria/issues/1008) |
| F9 | "The caves are difficult, but the Forest itself is not, it does not feel as if the difficulty grows. Only one moment was hard, the one with two owls; everything else goes quickly." | The room cards agree: a beat takes 2.33, 2.18, 2.45 and 2.46 s in `forest-1` to `forest-4`, and a room asks for 5.7, 3.9, 6.0 and 6.2 jumps, so `forest-4` is no denser than `forest-3`. A cave has a measured difficulty, an ordinary room only the blind runner, so nothing holds the growth. | Decided (author, 2026-12-17): more roots, thorns, false fungi and mosquito swarms in the rooms, two to five times today's number by level ([#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)), aimed at the 60 minutes of F7. The share of imprecise tries that pass, falling by level, is the measure before and after. | [#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013) |

## Patterns

- **What is left over shows.** Two planks without their page were seen in a run of 51 minutes; an object goes when the thing it carried goes.
- **The eye trusts the edge.** Three of the five faults are a picture that does not agree with the object on it by 3 to 13 px.
- **A state only a second visit shows.** The missing bough was never seen in a test or a frame, because both enter a room for the first time.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17).
