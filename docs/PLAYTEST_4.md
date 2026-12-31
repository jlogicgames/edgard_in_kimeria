# Fourth external playtest: feedback, analysis and decisions

**Status: open** (2026-12-04). The feedback reached the author on 2026-12-04; the author confirmed the build and the language the same day. Five findings are filed as proposals; **none is decided yet**, so no change has landed and none is built. One remark (F1) was already fixed by the change that landed after the tester's build. This document records the feedback, its analysis against the current build, and the GitHub issue that tracks each change. The summary is [D190](DECISIONS.md#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04).

## Session

| Field | Value |
| --- | --- |
| Build | The **web build of 2026-12-03** ("yesterday's", by the author's word; the commit was not recorded). It predates [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772) and [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), which landed on 2026-12-04, so it had the twelve-leaf opening book and the nine-line start tale (D133, D41), not the short pieces of [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82) |
| Participants | "Tester 1" of this round, by the author's word. Whether this is a new person or one of the earlier testers was not recorded; the device and the browser were not recorded (an Esc key is named, so a keyboard) |
| Content | **Ukrainian text.** The tester played the opening and the healer's start tale (the remarks quote both); the leg-hold trap of `forest-2` (room `forest-entry`) is on the screenshot, so that room was reached. Deaths, time played and the rooms in between were not recorded |
| Form | Four written remarks about the opening and the dialogue, in Ukrainian, collected by the author and passed on as a list. The author added two remarks of their own on the same build, in the same message: the trap on a screenshot (F5) and the thread's spark (F6); the message does not say whether the tester or the author made them, so they are recorded as the author's, on the same build |
| Received | 2026-12-04 |

These are observations of other people, kept separate from the author's own play-throughs (ROADMAP, D33) and from headless replay checks (`RoomReplayTest`).

## What this playtest did not measure

- **No measured values.** No reading speed, no time in the dialogues, no death count, no device model.
- **Not covered:** the current build. The tester saw the book and the start tale as they were before D186 and D188, so remarks about their length and wording (F1, F2) were made against text that has since changed.
- **One language, one build, one person.** Nothing here says how the Polish, German, Belarusian or English text reads; F2 concerns the English wording and the Ukrainian and Belarusian catalogs follow it only if the author decides.

## What this playtest verified

Nothing was ticked. One closed box is contradicted, not confirmed:

| Issue | Box | What the round shows |
| --- | --- | --- |
| [#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561) (closed) | "Check in the running game: the leg-hold is seen before it springs and reads as a forest snare, desktop and web" (ticked by the author, 2026-11-24) | the report says the resting look does not show what it is ([#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799)); the box stays as it was ticked, and [#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799) is linked from it |

The tester used Esc in the opening book, so the skip hint of [#534](https://github.com/jlogicgames/edgard_in_kimeria/issues/534) (closed) was seen; nothing else is claimed.

## Feedback, analysis and decisions

The feedback arrived in Ukrainian and Russian; it is translated here (AGENTS.md: docs are English). "Analysis" says what the current build does and why the remark is valid. "Decision" is the author's answer; where it says "Open", the issue holds a proposal and the author has not chosen. F-numbers follow the order of the message.

### Healer's text

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | In the intro the word "handle" (Ukrainian "руків'я") does not read as a switch or anything like it. | The tale line `HEALER_TALE_FAIRIES` of the nine-line start tale said "This wood is full of old handles" (uk: "старих руків'їв") and named a lever by an object word nobody uses for it. **Already done:** [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773) ([D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)) removed `HEALER_TALE_FAIRIES` and `HEALER_TALE_LIFT`; the handles and the lift are no longer told, and the rooms' own hints say "lever" (uk: "важіль"). No catalog has the word "руків'я" now. | Already done; no issue. The tester's build was from before the change. | none |
| F2 | "The witch's gifts": better to write it directly, "beware the witch's traps". | `HEALER_TALE_WITCH` (told on entering `forest-1-traps`) reads "Edgard, you know the wicked witch's gifts by now: thorns that rise, branches that fall, stumps that burst." The tester's build had "Beware the wicked witch's gifts: ..." (uk: "дари злої відьми"). "Gifts" is the tale voice by rule (`TEXT_STYLE.md`: a tale uses story words, no mechanic names), and the healer's fire and fairy are also gifts, so one word names help and danger. | Decided (author, 2026-12-05, option a): `HEALER_TALE_WITCH` says "traps" plainly, "trap" is a tale word by an exception in `TEXT_STYLE.md`; D188 update. Check in the running game still open. | [#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796) |

### Dialogue controls

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F3 | Any key brings the next page of the dialogue; maybe add a Back key. | `KimeriaGame.updateHealer` feeds every fresh key press, any gamepad button, a tap, and the arrows and WASD (when no choice is shown) to `HealerDialogue.advance`; Esc alone is excluded. There is no way back to a line. D41 chose "skipping is pressing through". A Back key cannot be Left or A unless the any-key rule changes. | Decided by the author, 2026-12-04 ([D196](DECISIONS.md#d196-back-in-the-dialogue-and-esc-stays-the-pause-797-798-2026-12-04-amends-d41-d9)): Back on Backspace, the pad's B and a tap on the left third of the box; every other key keeps advancing. | [#797](https://github.com/jlogicgames/edgard_in_kimeria/issues/797) |
| F4 | In the dialogue the ability to skip with Esc is gone. | In the opening book Esc skips (`INTRO_SKIP_KEYBOARD`); in a healer conversation Esc opens the dialogue pause menu (Resume / Restart Level / Exit to Menu), by the author's earlier decision (HEALER.md, D41). The same key does two things in two places and the dialogue screen says nothing. The tales are one or two lines now (D188), so pressing through is short. | Decided by the author, 2026-12-04 ([D196](DECISIONS.md#d196-back-in-the-dialogue-and-esc-stays-the-pause-797-798-2026-12-04-amends-d41-d9)): nothing changes, Esc stays the pause and nothing skips a conversation. | [#798](https://github.com/jlogicgames/edgard_in_kimeria/issues/798) |

### Readability and effects

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F5 | This trap does not show what it is (the author named it: the leg-hold trap; screenshot). | The screenshot is `LegHold` at rest in `forest-2` (the pale tooth tips, the peg and the cord match `trap-leghold`, frame `open`). D128 made it DISGUISED on 2026-11-22: a flat mound of leaf litter over the jaws with four fixed cue parts; the open-jaw look was rejected then. At game scale the litter reads as a low mat with a rail and a stick, so the first meeting teaches the danger by the act, not by the shape. Rules the change keeps: D71 (visible before it fires, a disguised trap needs an always-drawn cue and a teaching room), D76 contrast tiers, D93. | Decided by the author (relayed, 2026-12-05): keep it disguised and show jaw arcs at the rim of the litter; built as [D197](DECISIONS.md#d197-the-leg-holds-resting-picture-shows-two-toothed-jaw-arcs-799-2026-12-05) (card first); redrawn again after playtest 13 ([D340](DECISIONS.md#d340-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)). Open: the check in the running game and a stranger naming it. | [#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799) |
| F6 | In the dialogue a spark runs along the thread, first only when the speakers pass something to each other, and later with every line. It seems it should not be like this. | `HealerDialogueView.thread` runs a 13 px glint from the speaker to the listener on every line once the thread is whole (the #495 update in D78). Before that the only moving light is the hand-over flights (D132). So the same light means "something is handed over" first and "someone is speaking" later. | Decided (author, 2026-12-05, [D195](DECISIONS.md#d195-the-thread-glints-only-when-something-passes-800-amends-d78-d132-2026-12-05)): one meaning only. The light runs only when something passes (the tying of the thread and the hand-overs); a plain line has none. | [#800](https://github.com/jlogicgames/edgard_in_kimeria/issues/800) |

## Patterns

- **The dialogue screen is where this round's remarks cluster** (F2 to F4, F6): wording, how to move through it, and what its light means. The tales became much shorter after this build (D186, D188), so the tester's view of length is already outdated; the controls were settled in D196 (a Back action, Esc stays the pause); the glint was settled in D195.
- **A tester's build lags the author's** (F1): the "handle" remark was answered by a change that landed the day after the build. The record notes the build date so a remark is read against the right text.
- **The disguised trap costs readability** (F5): D128 chose a hidden look on purpose; this is the first outside report that the resting picture does not say "trap".

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching update line in [D190](DECISIONS.md#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04). When all rows are done, mark this document as historical.
