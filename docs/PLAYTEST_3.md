# Third external playtest: feedback, analysis and decisions

**Status: open** (2026-12-04). The feedback reached the author on 2026-12-04 and the author decided all four findings the same day; the changes are filed and none has landed. This document records the feedback, its analysis against the current build, the author's decisions and the GitHub issue that tracks each change. Decisions are summarized in [D184](DECISIONS.md#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04).

## Session

| Field | Value |
| --- | --- |
| Build | The native Android app installed from the APK (GitHub Releases, [D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61)); "the latest" by the author's word, so probably `android-v0.0.0-2026-12-02`, the newest release on 2026-12-04; the Android version was not recorded |
| Participants | One player who did not know the game (by the author's count the third person to play, besides the author); one Samsung Galaxy phone (the model was not recorded), "a small screen"; a screen 360 to 412 dp tall in landscape puts the picture at about 1.0 to 1.14 dp per unit |
| Content | English text. The player went through the opening, the start tale and the `forest-0` tutorial rooms up to the stone room (the platform where stones are thrown) and the room after it (by the room order `forest-0-lever`, `-ladder`, `-wall`, `-platform`, `-stone`, `-traps`: `forest-0-stone` and `forest-0-traps`; the room names are read from the author's description). They did not reach `forest-1`, the farewell tale or the boss; deaths were not recorded |
| Form | Written feedback, four remarks, collected by the author and passed on as a list |
| Received | 2026-12-04 |

These are observations of another person, kept separate from the author's own play-throughs (ROADMAP, D33) and from headless replay checks (`RoomReplayTest`).

## What this playtest did not measure

The feedback is qualitative and comes from one player on one phone. So:

- **No measured values.** No reading speed, time to the first jump, death count or device model; the remarks name no room and no trap.
- **Not covered:** every other device, Android 8, a tablet, a gamepad, the desktop and web builds, and everything after the tutorial: `forest-1`, `forest-2`, the boss, the healer's pre-boss meeting and the ending were not reached.
- **One language.** The player read English, so nothing here says how the font reads in Ukrainian, Polish, German or Belarusian; the font comparison in F1 covers them from the glyphs.

## What this playtest verified

Nothing was ticked. The one box it touches is contradicted, not confirmed:

| Issue | Box | What the round shows |
| --- | --- | --- |
| [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368) | the text boxes (touch and device checks of the 16/18 px text) | stay open: the player could not read the text on a phone (F1); linked from [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771) |
| [#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491) (closed) | the real-phone check of D137, accepted by the author without a capture (2026-11-25) | the report says the text is unreadable on a real phone: the check is superseded by [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771) |
| [#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765) | the device checks of the Android app | stay open: the phone and the Android version are not recorded, so no box can be ticked |

## Feedback, analysis and decisions

The feedback arrived in Russian; it is translated here (AGENTS.md: docs are English). "Analysis" says what the current build does and why the remark is valid. "Decision" is the author's answer of 2026-12-04. F-numbers follow the order of the remarks; F2 and F3 are one design change, filed as two issues.

### Text

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | The text in the game cannot be read: very small and thin. Replace the font. On a small screen nothing is legible. | All text is the pixel font QuestSquare baked at 16, 18, 20 and 30 px (`FontSizes`). The capital H is 7, 8 and 10 px at 16, 18 and 20 and strokes are one unit wide (D137, [#615](https://github.com/jlogicgames/edgard_in_kimeria/issues/615)). On a Pixel-class phone in landscape the picture is about 1.14 dp per unit, so body text has a capital H of about 8 dp. D137's minimum counts the em box (11 CSS px), which this font leaves mostly empty, so the rule passes while the text does not read; the app already passes the density, so the measure is right and the rule too weak. Compared in a render of both TTFs (2026-12-04): QuestSquare is designed at 15 px (capital 7, x-height 5, stencil gaps) and baked at 16, 18, 20, off its pixel grid; NanoPlus (designed at 13 px: capital 8, x-height 6, two-pixel closed strokes) reads clearly better in English but is wider, lacks Ё, І and ў, and its Cyrillic д, г and р look like Latin g, r and p. The second Android report of the same problem (Chrome, 2026-11-19, D137). | Author: replace the font. One face for everything: Liora Chip 10x12 (OFL-1.1), chosen by the author from the scan of 461 free pixel fonts; no second face, no smooth face. One size, 12, for the labels, body, dialogue, zone message and buttons, 24 for the title and the story; shown on the author's Pixel before the full swap; D137 then measures the glyph (capital height, stroke width), not the em box. Reverses the choice of QuestSquare (D70). Built in [D185](DECISIONS.md#d185-one-font-liora-chip-for-all-text-and-the-minimum-is-measured-on-the-glyph-771-2026-12-04): the zone message is 24 px at the author's request; the book's text was re-cut to four leaves in #772 ([D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)). | [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771) |

### Opening and story pacing

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | The introduction in dialogue is too long. Make it short and show it more often, as with the thread on the first death. | Before the first jump there are two blocks of text: the book opening of twelve leaves ([D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24), `INTRO_LEAF_1` to `_12`, 30 px) and the nine-line healer start tale ([D41](DECISIONS.md#d41-the-healers-tales-around-the-forest-0-tutorial)). The first-death line (D81, `HEALER_FIRST_DEATH`) is the one short piece told at the moment it matters. | Author: the opening shrinks to two spreads (four leaves: the kingdom, the witch and the curse, Edgard setting out, the meeting with the healer), then play starts at once; one spread was rejected as too little of the world. The book comes back later with more of the story: "The tale so far" in the pause menu ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), agreed), the book at story beats ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), agreed, the beats accepted as proposed: the book speaks for a place and its guardian, the healer for the moments between him and Edgard, so the silent `forest-1` to `forest-2` seam gets the first spread), lore pages found in the world ([#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777), proposal); the author declined spreads in rest rooms and a one-line tale on the black of a level change. New lore needs the author's approval. Amends D133 (length) and D77. **Built (#772, [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)):** the book is four leaves, two spreads, 385 EN characters (1336 before). Played on the web build and accepted by the author, 2026-12-04. **Built (#773, [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)):** the nine-line healer start tale is cut into pieces (see F3), so before the first jump there is one line, the fairy's. | [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777) |
| F3 | Do the dialogue as the tutorial was done: start the arcade at once, then after a few screens insert a dialogue of one or two screens at most, and give the text bit by bit to bring the player into the world. Nobody likes long texts. | The tutorial is taught by play with no explanation (D34 to D40); the story is not (the same two blocks as F2). The tales carry six subjects at once: the handles, the lift, the witch's traps, the thread, the fire gift and the fairy. They are scripted, never repeat and pause the game (D41, `UiState.HEALER`). | Author: the start tale is cut into pieces of one or two screens, each told where its subject is first used (handles and lift at the lever room, the witch's traps at the first trap, the fire at the first fireball, the fairy at the first thing she points at, the thread with the first death); the exact split is a proposal until the author approves the card in the issue. Amends D41 and the order of D81. **Built (#773, [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)), card and English texts approved by the author, 2026-12-04:** three one-line pieces and the thread. The fairy is told at the start of `forest-0`, before the first room (the only piece in the tutorial; the farewell is unchanged); the witch's traps on entering `forest-1-traps` (room 4 of 12, Tiled `tale=witch`); the fire gift on entering `forest-1-route` (room 9 of 12, `tale=fire`); the thread is the first-death line (`HEALER_FIRST_DEATH`, now three lines, the thread drawn in on it). A piece opens only on a change between rooms, never inside a room, once per New Game; the witch and the fire are saved like the first-death flag (the issue had them in run state, which would repeat them after Continue). The handles and the lift are no longer told (the rooms' own hints teach them). Run in the game on touch, desktop and web is an open box in the issue. | [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773) |

### Release

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F4 | Publish the APK through f-droid.org. | The app ships as a signed APK in GitHub Releases with our own key registered for Google's developer verification (D178, [#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)). F-Droid builds from source, takes free-software code only, flags non-free assets and signs with its own key unless the build is reproducible. The repository has no LICENSE file; THIRD_PARTY_NOTICES.md lists packs under their creators' own terms (Root Imp, Forest Tileset by Arcade Island): their originals are not in the repository or the APK, but the art derived from them is; both fonts are CC0 (recorded 2026-12-04); [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189) (original artwork) is open. | Author: an extra channel next to GitHub Releases (D178 stays); the code is licensed under the Apache License 2.0; nothing is submitted before the author approves it. Added 2026-12-04: `LICENSE` (the standard Apache-2.0 text), a README "Licence" section and a "Licence scope" section in THIRD_PARTY_NOTICES.md that excludes third-party material and lists the paths derived from Root Imp and Forest Tileset (the author accepted the approach). Open: the final list from the audit, the creators' word, a redraw or the `NonFreeAssets` anti-feature, and the licence of the author's own art and sound. | [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774) |

## Patterns

- **Reading is the cost** (F1, F2, F3): the player was asked to read too much, in a font that is hard to read on a phone. The author's answer is less text before play, in pieces where it is used, and a readable face; not a text-size option.
- **The second Android report of the same text problem** (F1; D137 answered the first): a rule measured on the em box passed while the glyphs stayed small, which is why the new rule measures glyph height and stroke width.
- **The tester liked what the build already does well** (F2, the thread on the first death): short, told at the moment it matters. The new pieces copy that.

## Maintenance

When an issue above lands, update its row (status) in the same change. When all rows are done, mark this document as historical. Decisions recorded here are summarized in [D184](DECISIONS.md#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04); each change that lands gets its own D-number, linked from its row.
