# Fifth external playtest: feedback, analysis and decisions

**Status: historical** (2026-12-07). Every change this round started has landed and its running-game checks are closed, so the rows below record what was found and decided, not the current build. The feedback reached the author on 2026-12-06 and the author decided all seven findings the same day; all seven landed, in PR 878 to 884 (2026-12-06 and 2026-12-07). On 2026-12-07 the author played the merged build and reported it OK (platform not stated): the running-game check of #868 to #874, which are closed with all boxes ticked. This document records the feedback, its analysis against the current build, the author's decisions and the GitHub issue that tracks each change. Decisions are summarized in [D208](DECISIONS.md#d208-fifth-external-playtest-findings-and-direction-868-to-874-2026-12-06); the umbrella is [#875](https://github.com/jlogicgames/edgard_in_kimeria/issues/875).

In the same remark of 2026-12-07 the author said that the long rooms `forest-copse` and `forest-fork` (not the dens) have very few traps and enemies; this is new feedback, outside this round, and is taken up separately ([#890](https://github.com/jlogicgames/edgard_in_kimeria/issues/890)).

## Session

| Field | Value |
| --- | --- |
| Build | The **web build**, from **before [#866](https://github.com/jlogicgames/edgard_in_kimeria/issues/866)** (the side-room portal made plain red, 2026-12-06), by the author's word; the commit and the date were not recorded. It has the side rooms `forest-copse-den` and `forest-fork-den` ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), 2026-12-05) and the boss redrawn ([D203](DECISIONS.md#d203-the-forest-boss-is-redrawn-from-scratch-829-2026-12-05-supersedes-d174-choice-3)), so the portal the tester saw was the violet one with the red halo that #854 built |
| Participants | One player on Windows in Chrome (the web build), playing with the keyboard; the device model was not recorded. Whether this is a new person or one of the earlier testers was not recorded |
| Content | **Polish text.** The tester played every room up to the boss and finished the game (the boss was beaten with the elixir, F7). They died many times, most of all in the side rooms ("hell rooms" in the tester's and the author's words); no counts and no times were given. The remarks quote the opening (page 4 of the book), the healer's witch tale, the side rooms and the elixir fight |
| Form | Written remarks, relayed by the author as a list of seven items in Russian, marked "Feedback #4" by the author (the numbering of this document is by round, so it is the fifth round). The relay does not separate what the tester wrote from what the author added: F2, F5 and F6 read as the author's own design answers (a label for reports, a way back after many deaths, a cave look), F1, F3, F4 and F7 as the tester's remarks. The findings are recorded as the author's items, since the author decided each |
| Received | 2026-12-06 |

These are observations of other people, kept separate from the author's own play-throughs (ROADMAP, D33) and from headless replay checks (`RoomReplayTest`).

## What this playtest did not measure

- **No measured values.** No reading speed, no death count (only "many", most in the side rooms), no time in the side rooms, no frame rate, no device model.
- **One language, one device, one person.** Nothing here says how the English, German, Ukrainian or Belarusian text reads; F1 concerns the English wording and the other four catalogs follow it, and F3 is Polish only. The Polish text itself had a second native-speaker read on 2026-12-06 (by this round's Polish-speaking tester, reported by the author); the Polish question is closed, and F3 is the one change it produced.
- **The build is known only as "before #866".** F4 was written against the violet portal with the red halo, not the plain red one of today; the commit and the date are not recorded.

## What this playtest verified

Nothing was ticked. One closed box is contradicted, not confirmed:

| Issue | Box | What the round shows |
| --- | --- | --- |
| [#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796) (closed) | "Check in the running game: the witch tale on entering `forest-1-traps` reads as a warning about traps, fits its box in all five languages" (left open when the issue closed) | the list inside the tale confuses a player who has met the traps ([#868](https://github.com/jlogicgames/edgard_in_kimeria/issues/868)); the box stays open and #868 is linked from it |

The tester played every room to the boss and finished the game, but reported only the items below; silence is weak evidence ([kimeria-issue](../.agents/skills/kimeria-issue/SKILL.md)), so no box is ticked. The side rooms were played, but the round says nothing that confirms or refutes the boxes of [#864](https://github.com/jlogicgames/edgard_in_kimeria/issues/864) (closed, accepted by the author on 2026-12-06), so nothing is claimed.

## Feedback, analysis and decisions

The feedback arrived in Russian; it is translated here (AGENTS.md: docs are English). "Analysis" says what the current build does and why the remark is valid. "Decision" is the author's answer, given on 2026-12-06. F-numbers follow the order of the message.

### Healer's text and the opening

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | The healer's phrase that lists traps, stumps and so on confuses: the player has already seen them and does not see why the healer says it now. Make it shorter and more of a tale. | `HEALER_TALE_WITCH` is told on entering `forest-1-traps`, the fourth room of `forest-1`, after three rooms where the thorns, the branch and the stump were met ([HEALER.md](HEALER.md), tale 2). Its list came with the old wording; [#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796) kept the list and replaced "gifts" with "traps". The list tells the player what they know. | Decided (author, 2026-12-06, option "tale, sown"): "Edgard, the wicked witch has sown this wood with traps. Keep quick feet. Go on." The word "traps" stays; uk, pl, de, be follow. **Landed in PR 878 (2026-12-06): text in all five catalogs, docs updated; checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated); #868 is closed with all boxes ticked.** Rejected: "...the witch's wood is full of traps..." and "Beware the witch's traps, Edgard. Go on." | [#868](https://github.com/jlogicgames/edgard_in_kimeria/issues/868) |
| F3 | Replace "Tyle słowem wstępu: bajka zaczyna się tutaj" with "To dopiero przygrywka. Bajka dopiero się zaczyna." | `INTRO_LEAF_4` in `pl.json`: "W drodze spotkał mnie, starego znachora. Tyle słowem wstępu: bajka zaczyna się tutaj." The en, uk, de and be sentences say the same thing in their own idioms ("only the saying", "nur das Vorspiel"); the remark is about the Polish phrase. | Decided (author, 2026-12-06): the Polish line only, as written. The other catalogs are unchanged unless the author decides otherwise. **Landed in PR 879 (2026-12-06): `INTRO_LEAF_4` in `pl.json` only; checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated).** | [#870](https://github.com/jlogicgames/edgard_in_kimeria/issues/870) |

### Reporting

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | Add debug information to the current web build: the room number and the level, so it is easier to report. | The FPS label and F1 to F6 exist only in debug mode ([DEVELOPMENT.md](DEVELOPMENT.md), the #153 release contract); the release builds show nothing about where the player is, so a report has to say it in words. | Decided (author, 2026-12-06): a small label with the level and the room, always shown, in every build, desktop too. F1 to F6 stay debug-only. Landed in PR 881 (2026-12-06): `forest-2 | room 5/12 | forest-roost` at the bottom centre, `|` as the separator; the author approved the layout on 2026-12-06; checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated) ([D208](DECISIONS.md#d208-fifth-external-playtest-findings-and-direction-868-to-874-2026-12-06), frames in `docs/references/room-label/`). | [#869](https://github.com/jlogicgames/edgard_in_kimeria/issues/869) |

### The side rooms ("hell rooms")

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F4 | Make the portal into the hell rooms even redder and add a red halo around it. | The tester's build was before [#866](https://github.com/jlogicgames/edgard_in_kimeria/issues/866), so the portal they saw (`DecoyPortal`, `PortalFx.placeDecoy`) was violet with a clearly visible red halo (D205, #854). They still ask for it redder and with a red halo around it: the halo was not noticed or was not red enough, and the report does not say which. Since #866 (2026-12-06, "just red", at the author's word, D205 "Look changed") it is plain crimson with no halo. | Decided (author, 2026-12-06, option "redder and a red halo"): this **reverses the look change of the same day** (the tester never saw the plain red one). D71 (visible at rest) and D76 keep; the card is written and approved first. **Landed in PR 880 (2026-12-06):** redder ramp `6b0612 b30c1b f01b22 ff4f40 ff9a8a` and the halo back; the author approved the look on the frame `docs/references/decoy-portal/decoy-portal-frame.png` the same day; checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated). | [#871](https://github.com/jlogicgames/edgard_in_kimeria/issues/871) |
| F5 | In the hell rooms, after 15 deaths in a row, a blue "portal back" opens on the left (growing from the centre to full size); it leads where the exit portal of the hell room leads. | A side room is hard on purpose: about 1 in 10 learned runs escape the copse den and 6.75 % of the fork den's sweep ([D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)), so about 15 tries for one escape; the tester died many times, most in these rooms (no count), which fits. Only the pause menu's Restart Level helps a stuck player; the boss fight has a way out after 10 deaths (D183, `BossRetryOffers`), the dens have none. The grow of a portal exists ([D206](DECISIONS.md#d206-a-rooms-exit-can-be-shut-until-a-lever-opens-it-852-2026-12-06-amends-d123-d72-d105)). | Decided (author, 2026-12-06): 15 deaths in a row, a blue return portal at the left, grown from its centre; landed in PR 882 (2026-12-06): the count is per stay, run state only, never saved, and the author approved the positions; checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated). | [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872) |
| F6 | Make every hell room a cave: no foliage, with dense thick walls on all sides, as in the boss room. | The dens are drawn as forest rooms (sky, parallax, a crowned tree each, wind glints, a foreground). The foliage rules (D108, D153, D162, D163) and the contrast tiers (D76, D120) were built for a forest room; the escape figures of D205 are pinned on the present geometry. | Decided (author, 2026-12-06): both dens and every future side room. A card and an approved sample come first; exemptions are argued on what a cave carries; the escape figures are re-measured, never re-tuned. **Landed in PR 884 (2026-12-07):** both dens are caves (hand-typed rock wall, bare-stone floor, no sky, foreground, tree or glint), with the author's additions: a solid flat ceiling 3 tiles low and five (copse) and four (fork) falling stones, the two far ones of each leading. Re-measured: copse 12 of 121, unchanged; fork learned route 9.48 % (was 6.75 %, band now 7 to 13 %), forgiving Mushroom route 50.15 % (was 83.63 %), taken by the author with the ceiling ([D209](DECISIONS.md#d209-every-side-room-is-a-cave-873-2026-12-07-amends-d108-d153-d162-d163-d177-d205)). **The build with the low ceiling was checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated).** | [#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873) |

### The boss

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F7 | Reduce the elixir's strength: with it the boss dies almost from one hit. Now it is x10; it could be x5. | `ArtifactInventory.bossWeaponDamageMultiplier` returns 10 while the elixir is drunk; the boss has 12 energy, so two hits kill it (the mastered fight is 3.65 s, [BOSS.md](BOSS.md)). Fireballs always take 2 and are not changed by the elixir. With 5, a full-energy boss takes three hits. | Decided (author, 2026-12-06): the multiplier is 5; the price of the bargain and the fireballs are unchanged. The tests are re-measured and recorded. Landed in PR 883 (2026-12-06): multiplier 5, HUD `x5`, three hits, the mastered elixir fight 6.77 s (was 3.65 s); checked in the running game: the author played the merged build on 2026-12-07 and reported it OK (platform not stated). | [#874](https://github.com/jlogicgames/edgard_in_kimeria/issues/874) |

## Patterns

- **The side rooms dominate the round** (F4 to F6): how the way in looks, how long it is hard, and what the room is. D205 built them on 2026-12-05 and 2026-12-06 and this round, a day later, asks for three changes to them, one of which undoes a change made the same day. The look of the portal has now flipped twice (violet with a halo, plain red, redder with a halo); a card that says why, written before the code, is the way to stop a third.
- **Wording that was just fixed is questioned again** (F1): #796 settled "traps" on 2026-12-05 and the same sentence now reads as too long. A tester's first read of the tale is on a build the author has not seen in play with that text; the check box of #796 was still open.
- **A reporting aid** (F2): this is the first request that is about the testers' way to report, not about the game.
- **The elixir is a big lever** (F7): a bargain that turns a fight into two hits is a skip, not a payoff; the number is one the author can still tune after the next round.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching update line in [D208](DECISIONS.md#d208-fifth-external-playtest-findings-and-direction-868-to-874-2026-12-06). All rows are done and the document is historical.
