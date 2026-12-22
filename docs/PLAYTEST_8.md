# Eighth playtest: a player who plays to unwind

**Status: open** (2026-12-12). An external player played the web build in a PC browser and sent written remarks on 2026-12-11; the author decided all of them on 2026-12-11 and 2026-12-12. This document records the feedback, its analysis against the build, the author's decisions and the GitHub issue that tracks each change. Decisions are summarized in [D273](DECISIONS.md#d273-eighth-playtest-keys-once-volume-finds-at-the-level-end-tall-caves-969-970-979-to-981-2026-12-12).

## Session

| Field | Value |
| --- | --- |
| Build | The **web build** of 2026-12-10 (the author's word); the commit is not recorded |
| Participants | One external player (player 5 by the author's count), new to the game; the author's own runs are kept apart (ROADMAP, D33) |
| Device | A PC browser; the browser and the system are not recorded |
| Input | The keyboard (the player looked the keys up in the settings) |
| Video modes | Off: the player found them hard on the eyes (F10) |
| Content | "Played a little": how far is not recorded |
| Run time, deaths | Not recorded |
| Form | A written message in Ukrainian, passed on by the author; translated here (AGENTS.md: docs are English) |
| Received | 2026-12-11 |

## What this playtest did not measure

- **No times, no deaths and no point reached.** The player "played a little"; which rooms were played is not known.
- **Touch and the gamepad** were not played; the player does not play anything but puzzles on a phone (F7).
- **The video modes** were not played with (F10).

## What this playtest verified

Nothing was ticked. The remarks are general and do not say which rooms or features were played, so no open box rests on them.

## Feedback, analysis and decisions

The feedback arrived in Ukrainian; it is translated here. F-numbers follow the order of the message, with the closing praise as F0.

### Overall

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F0 | "Not boring; the game fits what I usually play when I need to unwind, so I liked it." "Very atmospheric and pleasant to look at: simply drawn, but it does not look primitive, the style is kept strictly. The controls respond well and without delay, which is critical for platformers. The story and its telling are charming. I like the visual and technical design of the levels." | A positive report on the look (D55, D120), the controls and the book's telling of the tale (D217). | Recorded. | - |
| F1 | "A bit easy for me, because modern games taught me a bigger gap in difficulty between levels." | The longer, harder Forest is being built (D219, D228, D270 and its rules D271, D272); this build was before most of it. | Decided (author, 2026-12-11): no change now; look at the difficulty again after a later playtest of the reworked Forest, which may still need to be harder. Looked at (2026-12-22 update): the author's run of 2026-12-17 ([PLAYTEST_9.md](PLAYTEST_9.md), F9) led to more traps ([#1103](https://github.com/jlogicgames/edgard_in_kimeria/issues/1103) to [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105)), accepted unplayed. | [#942](https://github.com/jlogicgames/edgard_in_kimeria/issues/942) |
| F2 | "I like that the levels are fairly short: I do not have time to get stuck, especially with the one-hit system." | Rooms are short by rule (D105, D218: 5 to 10 s mastered, never over 20 s). | Recorded: supports keeping rooms short while levels grow longer (D219). | - |

### Levels and finds

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F3 | "To make it harder, instead of only making levels longer horizontally, add verticality: platforms above on later levels (and that is where secrets are usually nice to hide)." | Every room is one screen high (23 tiles, 368 px against a 360 px view; D154 leaves 8 px of vertical camera travel). There never were tall rooms: the old look up and down (D25, a 100 px pan up and 150 px down) was removed in D111 because no room needed it and it carried the parallax past its drawn edges. A tall forest room needs parallax art and gates for the height; a cave (D209) has no sky, forest layer or foreground, so height costs far less there. | Decided (author, 2026-12-11 and 2026-12-12): **no tall forest room for now; caves become tall and deep.** The hero may enter a cave at its bottom or at its top, on a ledge or a platform. A cave's height grows by level in the steps of its width (D261): one screen in `forest-1`, one and a half in `forest-2`, two in `forest-3` and `forest-4`, as an upper limit. More traps and monsters as needed to keep it as hard, and the ceiling may step down, with falling stones hung from it. Landed for the first cave, `forest-burrow-cave`, entered at its top ([D309](DECISIONS.md#d309-tall-caves-a-caves-height-goes-by-its-level-entered-at-the-top-981-2026-12-18-amends-d154-d209-d261-details-d205), 2026-12-18); the other caves stay as built. The author accepted it unplayed on 2026-12-19: nobody has played it and no frame of it was seen. | [#981](https://github.com/jlogicgames/edgard_in_kimeria/issues/981) |
| F4 | "The pages are placed a bit too obviously." | The pages lie on safe ledges (D199). Four of the six are being moved into caves and new ones planned. | Decided (author, 2026-12-11): covered by the work already under way. | [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), [#940](https://github.com/jlogicgames/edgard_in_kimeria/issues/940) |
| F5 | "To give a reason to take everything, show a short count or a percentage of finds when a cluster of levels is done (when the hero stands in the portal, raises his hand and the victory music plays); then players come back and replay, if not on the first run, then on the second." | Nothing tells the player what was missed: found pages show only in the book. The salute is the level end (3 s, the fanfare, D189). There is no level select, so a return means a New Game. | Decided (author, 2026-12-11 and 2026-12-12): during the level-end salute, icons with "found / total" for pages and coins (for example page 1/2, coin 2/3). The total is shown on purpose, though it tells that the level holds a secret. No percentage, deaths or time. The way back to a level comes with the world map ([#94](https://github.com/jlogicgames/edgard_in_kimeria/issues/94)). Built, [D274](DECISIONS.md#d274-the-level-end-counts-what-was-found-pages-and-coins-as-foundtotal-980-2026-12-12-details-d189-d273): the page and the coin sprites at 2x with digits, in the salute only. The author played it on 2026-12-12 and said it works (platform not stated), with one correction: show the block on a frame like the heroes' portraits in the book, to read better against a busy background. Done: the lit portrait window frame of the dialogue, no new art; the framed build is gated by tests and not yet seen by the author ([#980](https://github.com/jlogicgames/edgard_in_kimeria/issues/980)). | [#980](https://github.com/jlogicgames/edgard_in_kimeria/issues/980) |

### Look, sound and controls

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F6 | "The rooms do not look empty, but I would remove the blur of things like leaves in the nearest foreground: it falls out of the pixel retro style of the game." | The giant `edge-giant-*` leaves are the one blurred art, baked at export (D143, `tools/parallax_sprites.py`, `blur=`). | Decided (author, 2026-12-11): try it: the leaves stay where they are, made sharp; the author chooses on before and after frames. **Built, and the author chose sharp on frames of `forest-1-mob` (web build), 2026-12-14**: `blur=` is gone from the six pieces (D143 amended, D273). | [#970](https://github.com/jlogicgames/edgard_in_kimeria/issues/970) |
| F7 | "Sorry, on a phone I play only puzzles: for every other game the fingers' friction makes it simply uncomfortable." | A preference about touch play in general, not a defect of the touch controls (D138, D139). | Recorded; no change. | - |
| F8 | "I would add a way to turn the sound and the music down: I usually play with a podcast or a YouTube video, so I set sounds to 50 % and music to about 20 %." | Options, Audio (D216) has only On/Off for Sound and Music (D141); the volume is fixed at 1. | Done (#969): a level for each, 0 to 100 % in steps of 10, a saved On or Off carried over (Off is 0 %, On 100 %). Heard in the running game by the author on desktop and web, 2026-12-12 (touch not heard separately: it presses the same row): the volume works ([PR 985](https://github.com/jlogicgames/edgard_in_kimeria/pull/985)). Closed. | [#969](https://github.com/jlogicgames/edgard_in_kimeria/issues/969) |
| F9 | "In the instructions of the first levels I missed the formula action plus its key ('to jump, press J'); I had to go to the settings and look at the controls." | On a keyboard the label above the hero names a key only at a hand-operated object ("W: ..." at a lever, D138); zone messages name no key (D97). Walk, jump, sword and throw are never named on screen; only the touch tutorial shows its controls (D139). Katana Zero, the reference (D1), shows its prompts in the tutorial only. | Decided (author, 2026-12-11): **each key at its first use, until the action is done** (first decided as "once, never again"; D284 made it stay at least 3 s and return after a retry): jump at the first obstacle, throw when the stone is first carried, the sword at the start of `forest-1` before the first monster (no text at a monster, D100). **Walking is named too** (the author, 2026-12-13, on the first screen, when the player starts). D97 is unchanged. **Built and merged ([PR 1019](https://github.com/jlogicgames/edgard_in_kimeria/pull/1019), [D282](#d282-each-key-is-shown-once-at-its-first-use-979-2026-12-13-amends-d97-details-d100-d138-d139-d273)).** Seen in the running web build (keyboard) on 2026-12-14: "A / D: Move" over the hero at the start. The author then played it with a gamepad on macOS and found three defects (keyboard text at the start, no prompt after a restart, gone too early); fixed by [D284](DECISIONS.md#d284-key-prompts-follow-the-device-stay-long-enough-to-read-and-come-back-after-a-retry-979-2026-12-14-amends-d282) ([PR 1027](https://github.com/jlogicgames/edgard_in_kimeria/pull/1027)) and confirmed fine, 2026-12-14. Closed. | [#979](https://github.com/jlogicgames/edgard_in_kimeria/issues/979) |
| F10 | "I played without the graphics modes: they are hard on the eyes (maybe because I did not grow up on such games and my eyes are not used to reading them)." | The CGA and CRT modes are off by default (D214). | Recorded: supports keeping them off by default. | - |

## Patterns

- **A player who plays to unwind** asks for comfort around the game (volume under a podcast, the keys named on screen) and a reason to come back (F5), not for more challenge in the first place; yet they still found it a bit easy (F1).
- **Pixel purity is noticed.** The one blurred art in the game (F6) was singled out by a new player, as the author had removed blur before; it is sharp now (2026-12-14).

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D273](DECISIONS.md#d273-eighth-playtest-keys-once-volume-finds-at-the-level-end-tall-caves-969-970-979-to-981-2026-12-12).
