# Sixth external playtest: feedback, analysis and decisions

**Status: historical** (2026-12-10). Every change this round started has landed and its issues are closed, so the rows below record what was found and decided, not the current build. The one part of F9 that waits for later content, a boss's second phase, is tracked on its own ([#912](https://github.com/jlogicgames/edgard_in_kimeria/issues/912)). The remarks are dated 2026-12-07 and reached the author on 2026-12-09; the author decided all of them the same day. This document records the feedback, its analysis against the current build, the author's decisions and the GitHub issue that tracks each change. Decisions are summarized in [D213](DECISIONS.md#d213-sixth-external-playtest-findings-and-direction-899-to-906-2026-12-09); the umbrella is [#906](https://github.com/jlogicgames/edgard_in_kimeria/issues/906).

## Session

| Field | Value |
| --- | --- |
| Build | The **web build**, with the level and room label of [#869](https://github.com/jlogicgames/edgard_in_kimeria/issues/869) (PR 881, 2026-12-06) and the loading screen of D201 (the one before [#896](https://github.com/jlogicgames/edgard_in_kimeria/issues/896)); the commit and the date were not recorded |
| Participants | "Player 1" in the author's words; the device, the browser and the input were not recorded. Whether this is one of the earlier testers was not recorded |
| Content | **Ukrainian text.** The remarks cover the loading screen, the menus (Options, Controls, Accessibility, About), the pause menu on the first game screen, and a proposal for the story. How far the player got was not recorded |
| Form | Written remarks in Ukrainian, dated 2026-12-07, relayed by the author as a numbered list; the author added a proposal of their own (video modes), recorded separately below |
| Received | 2026-12-09 |

These are observations of other people, kept separate from the author's own play-throughs (ROADMAP, D33) and from headless replay checks (`RoomReplayTest`).

## What this playtest did not measure

- **No measured values** and no play report: nothing about rooms, traps, monsters, deaths or the boss. The round is about the menus and the look.
- **One language, one person.** The text remarks (F2 to F4) are about the Ukrainian catalog; F2 also holds for be and pl, which shorten On/Off the same way.
- **The device is not known,** so the menu remarks are not tied to a screen size.

## What this playtest verified

Nothing was ticked. The open boxes waiting for players (the running-game collector #368, the phone box of #896) are about parts this round did not report on.

## Feedback, analysis and decisions

The feedback arrived in Ukrainian; it is translated here (AGENTS.md: docs are English). F-numbers follow the order of the message.

### Look

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | Has the art style been settled: vector or pixel art everywhere? The loading screen is vector and everything else is pixel art, which is frustrating. | The tester saw the loading screen of D201 (a script render of the arms, not on the pixel grid). It was already replaced by a hand-typed pixel shield and bar ([D212](DECISIONS.md#d212-the-web-loading-screen-is-a-hand-typed-pixel-shield-with-a-progress-bar-again-824-2026-12-09-supersedes-d201), [#896](https://github.com/jlogicgames/edgard_in_kimeria/issues/896)). | Answered (author, 2026-12-09): **everything is pixel art**; the new loading screen is the answer. No new issue. | [#896](https://github.com/jlogicgames/edgard_in_kimeria/issues/896) |

### Menus

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | "Увімк." / "Вимк." can be written in full ("Увімкнено" / "Вимкнено"): there is room on the screen. | `ON` / `OFF` in `uk.json`; be and pl are cut too, en and de are whole words. The longer words widen the toggles (see F5). | Fix: whole words in uk, be and pl, checked by `LocalizationLayoutTest`. **Done**: Увімкнено / Вимкнено, Уключана / Выключана, Włączone / Wyłączone. Checked on the web build of `main` at 161acef8 (headless Chromium, uk, 1280x720, 2026-12-09): "Звук: Увімкнено" / "Вимкнено" in Options and the three Accessibility items show whole words, nothing cut or overlapping. | [#899](https://github.com/jlogicgames/edgard_in_kimeria/issues/899) |
| F3 | The key list under the menus ("Стрілки/Tab - рух - Enter/...") would read better with another separator between the items than the dash. | `MENU_HINT` in `uk.json` uses the dash both between key and action and between items. be, pl and de write `key: action - key: action`; the problem is Ukrainian only. | Fix: uk follows the other catalogs. **Done**: `Стрілки/Tab: рух - Enter/Пробіл/A: підтвердити - Esc/B: назад`. Checked on the same build: the key list under Options, Controls and Accessibility reads as three items. | [#899](https://github.com/jlogicgames/edgard_in_kimeria/issues/899) |
| F4 | On Options > Controls, "Left / Right" instead of "Arrows". | The Move row of `ui.ControlsView` reads `A / D, Стрілки` (`KEY_ARROWS`). | Fix: EN wording approved first, then all five catalogs. **Done**: EN "Left / Right" approved by the author 2026-12-09; `KEY_ARROWS` is replaced by `KEY_LEFT` and `KEY_RIGHT` (uk Вліво / Вправо, pl Lewo / Prawo, de Links / Rechts, be Улева / Управа), joined like Up / Down. Checked on the same build: the Move row reads "A / D" and "Вліво / Вправо" on one line. Desktop checked too (2026-12-09, the desktop build of `main` at d3451f1a driven from source in uk at 1280x720, windowed, private preferences, keyboard only): Options, Controls and Accessibility show the same whole words, the key list and "Вліво / Вправо" with nothing cut or overlapping; #899 is closed. | [#899](https://github.com/jlogicgames/edgard_in_kimeria/issues/899) |
| F5 | On Accessibility the items are much wider than on every other screen. | `assistMenu` was built 440 px wide; every other menu uses `Overlay.BUTTON_W` = 220 px, and a button grows only to its longest label plus 48 px (measured with the whole On/Off words of #899: 220 px in en and de, 240 in uk and pl, 284 in be). | Decided (author, 2026-12-09): **drop the 440 px floor**; the buttons grow to the longest label as in every other menu. Rejected: one width for all menus, a separate value field, two-line labels. **Done** 2026-12-09 ([PR 909](https://github.com/jlogicgames/edgard_in_kimeria/pull/909)); web checked 2026-12-09 in all five languages (D213); the author looked at it in the running game 2026-12-09 and #900 is closed. | [#900](https://github.com/jlogicgames/edgard_in_kimeria/issues/900) |
| F6 | The Game rules page under About keeps the title "About" instead of "Game rules". | `aboutMenu` has a fixed title; its first item only swaps the body (`aboutRules`). | Merged with F7. **Done** ([#901](https://github.com/jlogicgames/edgard_in_kimeria/issues/901), PR 913, 2026-12-09): the page and its toggle are gone. | [#901](https://github.com/jlogicgames/edgard_in_kimeria/issues/901) |
| F7 | Move Game rules to the main menu, as now it confuses the player, or better, join the two pages into one, since they hold similar information. | The About page is the store-style page of [#531](https://github.com/jlogicgames/edgard_in_kimeria/issues/531); the rules page is reached by a toggle inside it. | Decided (author, 2026-12-09): **one About page for the game and its rules.** **Done** in [#901](https://github.com/jlogicgames/edgard_in_kimeria/issues/901), PR 913, 2026-12-09 (amends D135): one page of four paragraphs and the Back button. Rejected: the title fix alone; Game rules in the main menu. | [#901](https://github.com/jlogicgames/edgard_in_kimeria/issues/901) |
| F8 | On the first game screen, with the pause menu open, the key list runs into the `forest-0 \| ...` label. | Measured: the room label (`ui.RoomLabel`, D208) covers y 340 to 355 of 360; the menu key list is drawn at y 348 (`LOGICAL_H - Overlay.HINT_BOTTOM_MARGIN`), both centred. `RoomLabelTest` does not check the menu key list. | Fix (bug): the two never overlap, pinned by a layout test. The label stays and the key list steps up above it while the label shows (`KimeriaGameMenuHintTest`). **Done** 2026-12-09 ([PR 911](https://github.com/jlogicgames/edgard_in_kimeria/pull/911)); checked in a headless web build, as D213 records. | [#902](https://github.com/jlogicgames/edgard_in_kimeria/issues/902) |

### Story

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F9 | A "meta-story" behind the tale, in the background: the source is a simple boy's tale, and a second plan would add artistic value. Example, "The little reader": (a) every menu is drawn as a book, as in *Storyteller*; (b) every so often, *deus ex machina*, the tale is changed from outside (a death undone, a beaten boss gets a stronger second phase, an unusual screen or level appears); (c) after the last level the book can be closed to show a library card or the owner's stamp on the endpaper. The tester knows this is a lot of rework. | The game is already told as a book: the intro spreads, The tale so far in the pause menu ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), [#821](https://github.com/jlogicgames/edgard_in_kimeria/issues/821), D200) and the book at the seams between levels ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776)). So (a) extends what exists; (b) changes play and must pass the room (D72, D105), boss and room-state rules. | Decided (author, 2026-12-09): **(a) yes**, all pixel art; **(b) and (c) are wanted but how to use them is still to be invented**, tracked as an idea and not built yet. **Update (2026-12-09):** every screen that tells the story becomes the book, and the little reader is designed ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)); the second boss phase moves to L'Kardina ([#912](https://github.com/jlogicgames/edgard_in_kimeria/issues/912)). **Update (2026-12-10):** (a) and (c) and the little reader's drawings and fifth death are built; the author confirmed the running-game checks of #903 and #904 (2026-12-10; #904 not tried with outside players). | [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), [#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904) |

### The author's proposal

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| A1 | Video settings with the modes "CGA colors" and "CRT monitor". | No video filter exists; the contrast tiers (D76, D120), trap visibility (D71) and text sizes (D185) are measured on the default picture. | Decided (author, 2026-12-09): full-screen shader filters, off by default. On CGA the project's contrast and readability checks do not apply (the look is strange by design); they keep measuring the default picture. Only part of the filters apply to text, chosen on frames. **Done** 2026-12-09 ([PR 922](https://github.com/jlogicgames/edgard_in_kimeria/pull/922) and [PR 924](https://github.com/jlogicgames/edgard_in_kimeria/pull/924), D214): Options > Video holds the CGA colors, CRT monitor and Text filter, all off by default; the author confirmed on 2026-12-10 that both modes were played on desktop and on the web build on a phone, and approved the uk, be, pl and de strings; no frame-rate numbers were recorded. #905 is closed. | [#905](https://github.com/jlogicgames/edgard_in_kimeria/issues/905) |

## Patterns

- **The menus, not the forest.** For the first time a round says nothing about rooms or traps; every remark is about the frame around the play (menus, text, loading screen) and the story's frame.
- **The style question was already answered** (F1): the vector loading screen was the last piece off the pixel grid, and the same day it was replaced.
- **The book keeps coming back** (F9): the intro book, The tale so far and the seams were built from earlier rounds; this round asks for the menus to join it.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching update line in [D213](DECISIONS.md#d213-sixth-external-playtest-findings-and-direction-899-to-906-2026-12-09). All rows are done and the document is historical.
