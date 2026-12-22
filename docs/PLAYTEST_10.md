# Tenth playtest: the author plays the whole Forest on a phone

**Status: open** (played 2026-12-19, recorded 2026-12-22). The author played the Forest from start to victory by touch, in Polish. This document records the feedback, its analysis against the build, the decisions and the GitHub issue that tracks each change. Three issues came out of it, [#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165) to [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167); the crystal of #1165 is built, looked at by an agent in the web build but not played by a person ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)), the tablet's wave ([#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167)) is built, and accepted by the author without anyone watching it or hearing its new sound ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)), and the stalactite of #1166 is built but not seen or heard in the running game ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)) (as of that day; since then the author has seen and accepted all three on a macOS desktop, 2026-12-22, [PLAYTEST_11.md](PLAYTEST_11.md), and has listened to their sounds and likes them, 2026-12-23, while web and phone stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)) ([D311](DECISIONS.md#d311-tenth-playtest-no-birds-in-a-cave-and-a-greater-wave-for-the-tablets-piece-1165-to-1167-2026-12-22)).

## Session

| Field | Value |
| --- | --- |
| Build | The **web build** in a phone's browser, 2026-12-19. The commit was not recorded; the web builds live that day run from 8f2e1fe3 to 21d2d49a, and all of them hold the wolf dens (D306) and the tablet's piece (D308) |
| Participants | The author. This is the author's own run, kept apart from external rounds (ROADMAP, D33) |
| Device and input | An iPhone (the model and the browser were not recorded), landscape, touch |
| Language | Polish; every text was read |
| Content | The whole game from start to victory. Everything the elixir needs was collected; no more coins than that. Only as many caves as those coins took: the others were not entered, or left after 15 deaths. Both wolf dens were played |
| Run time | 1:15:26 |
| Deaths | Not counted |
| Form | A written message in Russian, translated here (AGENTS.md: docs are English) |
| Received | 2026-12-22 |

## What this playtest did not measure

- **No deaths and no time by room, level or cave.** Which caves were entered, and which were left after 15 deaths, is not recorded.
- **The forecast of 72.9 minutes** (D307) is not confirmed by the 75:26 of this run: the forecast is for the author at a keyboard with the caves, this run was by touch, with every text read and several caves skipped.
- **One player, the author,** who knows the traps. First learning by a new player stays unmeasured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- **The gamepad, the keyboard, the desktop build, Android and the portrait layout** were not played; the handedness of the touch layout was not recorded.
- **Sounds** were not mentioned, `tablet_piece.wav` among them.

## What this playtest verified

| Issue | Verified by the run | Where it stands |
| --- | --- | --- |
| [#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995) (closed) | both wolf dens played by a person for the first time, by touch: passed normally, the difficulty is right (F6) | D306 said "not played"; it is revised |
| [#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994) (closed) | the scene of the tablet's piece seen by a person for the first time: it works, its wave is too weak and too short (F5) | [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167) |
| [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) | touch: finishing `forest-1` shows the forest spread before `forest-2` | ticked on the author's word, 2026-12-22 |
| [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) | web and touch: the spreads after `forest-2` and `forest-3` and the book in "Tale so far", read and skipped by tap | ticked on the author's word, 2026-12-22 |

The message itself says only that all texts were read; the two boxes of [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144) rest on the author's answer when asked. This run ticks no box of [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942): its timed-run box asked for a clean run as well, and the author had dropped it on 2026-12-22 (struck, not done) when the issue was closed.

## Feedback, analysis and decisions

### Difficulty

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "Playing is quite hard, and not boring." 1:15:26 from the beginning to the victory. | The author's run of 2026-12-17 took 50:52 at a keyboard, with the caves, and found the Forest itself not hard ([PLAYTEST_9.md](PLAYTEST_9.md) F9). Since then the rooms got 211 more objects (D301 to D303). The two runs differ in input and in the caves played, so the difference is not all due to the rooms. | Recorded; no change. | [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942) |
| F2 | "Many traps are placed in an interesting way: you stop before a root so that it comes out, you do not jump it at once because a mosquito is there, but a stone comes down on your head: you sat too long. Good." | This is the pattern the denser rooms aim at: one threat makes the hero wait and another punishes the wait (D220). | Recorded as the author's approval; no change. | - |
| F3 | "I went only into as many caves as the coins took, and then no further, or left after 15 deaths. The controls on a phone cannot be felt with the fingers, so the game can be finished, but not at its greatest difficulty." "It is hard to survive in the caves on a phone." | The caves are side trips made to be hard (D205, D277), and the violet portal lets a player out after 15 deaths. The elixir needs fewer coins than the Forest holds (D227), so a phone player can finish without the hardest caves, as this run did. | Recorded; no change. The required route is playable by touch to the end. | - |
| F6 | "I passed both wolf dens normally, the difficulty is suitable." | `forest-teeth-den` and `forest-midges-den`, built for about one learned escape in ten (D306). They had been accepted unplayed. | Recorded; no change. | [#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995) |

### The caves' animals

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F4 | "There must be no magpies in caves. And owls do not live in caves either. They can be replaced by something like them that belongs in a cave, because they really make it harder, and that is good. Something that is a full equivalent, but in the dark of a cave; anything will do, even a mechanical trap." | Two caves have them: two owls in `forest-scar-den`, two magpies in `forest-noose-den`, all on ledges of rock (`perch=rock`, D209, D283). The owl kills whoever moves while its eyes are open; the magpie throws where a runner will be. No other cave has either bird. | Decided (author, 2026-12-22): a **crystal** that lights up and shoots a splinter at whoever moves takes the owl's place; a **dripping stalactite** that drops ahead of a runner takes the magpie's. The rules and the difficulty of both caves stay; the birds of the open Forest stay. Weighed and not chosen: a cave toad, a cave rat. The crystal is built (2026-12-22), looked at by an agent in the web build, not yet played by a person ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)); the stalactite is built (D313), not yet seen or heard in the running game ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)). Both caves were then seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)); web and phone stay open; the sounds heard and liked (2026-12-23). | [#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165), [#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166) |

### The tablet's piece

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F5 | "The effect of picking up the tablet must be much stronger and longer, three or four times. The player should stop before picking it up, then step up to take it, wait while the wave runs, and then go to the exit." | The game moves the hero in this scene (D308). He walks onto the piece without a stop; the wave takes the coin ripple's numbers (0.75 s, radius 120 px, strength 12 px), small for a picture 640 px wide; he stands 0.9 s and leaves. | Decided (author, 2026-12-19): three to four times stronger and longer, in the order stop, step up, take, wait for the wave, leave. The wave stays the only effect (D308). Built 2026-12-22 (2.7 s, radius 480, strength 42); not checked in the running game. The issue was closed on the author's word without that check, which stays in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). Then seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)); web and phone stay open; the sound heard and liked (2026-12-23). | [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167) |

## Patterns

- **What was accepted unplayed gets its first test in play.** Of the two things accepted that way and named here, the dens held and the tablet's wave did not.
- **A thing must belong to its place.** The birds were put on rock because no tree grows in a cave; the author's eye asks what a bird does there at all.
- **Touch has a ceiling of its own.** The required route can be finished by touch; the hardest side trips are for a keyboard or a gamepad.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D311](DECISIONS.md#d311-tenth-playtest-no-birds-in-a-cave-and-a-greater-wave-for-the-tablets-piece-1165-to-1167-2026-12-22).
