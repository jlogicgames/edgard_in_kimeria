# Thirteenth playtest: an external player in the Forest on the web

**Status:** decided by the author on 2026-12-30; the work is in the issues [#1250](https://github.com/jlogicgames/edgard_in_kimeria/issues/1250) to [#1257](https://github.com/jlogicgames/edgard_in_kimeria/issues/1257) ([D334](DECISIONS.md#d334-thirteenth-playtest-one-esc-a-short-label-one-fireball-at-the-start-1250-to-1257-2026-12-30)). The fix for Esc in full screen is built ([D335](DECISIONS.md#d335-one-esc-in-a-browsers-full-screen-1250-2026-12-30-amends-d53)); [#1250](https://github.com/jlogicgames/edgard_in_kimeria/issues/1250) stays open. The goblin's fix is built ([D336](DECISIONS.md#d336-a-chasing-mob-hops-over-a-block-1253-2026-12-30-amends-d105-d173)); the author has not played it. One written list of 2026-12-29 from an external player of the web build.

## Session

| Field | Value |
| --- | --- |
| Build | The **web build**; the commit was not recorded |
| Participants | One external player. Whether they played an earlier round was not recorded |
| Device and input | A keyboard, in full screen; the computer and the browser were not recorded |
| Language | The notes are in Ukrainian; the language of the game was not recorded |
| Content | The menus, the opening, the map, `forest-0`, `forest-1` with its first cave, `forest-2` to room 14 of 14 |
| Run time and deaths | Not recorded |
| Form | A written list, passed on by the author, translated here (AGENTS.md: docs are English) |

## What this playtest did not measure

- **Times, deaths and difficulty:** no remark speaks of them.
- **`forest-3`, `forest-4` and the boss,** a phone, touch, a gamepad and the desktop build.

## What this playtest verified

No open box is ticked on this round.

The agent that analysed it looked at a local web build of 2026-12-29 (1280x720, Ukrainian): the opening and the fairy's scene, `forest-1-deadfall` in play and in the pause, `forest-entry` and the first screen of `forest-verge`. The rest was read in the code, the maps and the sprites. Esc in full screen was not tried in a browser.

## Feedback, analysis and decisions

The numbers after each finding are the player's own.

### Menus, browser and book

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | 1.1, main menu: "In the browser the first press of Esc leaves full screen instead of going back to the menu before." | The browser takes Esc in full screen and the game never sees the press. Probably also what playtest 12 F3 saw. | One Esc does what it does in a window: locked in Chrome and Edge, an ended full screen taken as Esc in Firefox and Safari. Built ([D335](DECISIONS.md#d335-one-esc-in-a-browsers-full-screen-1250-2026-12-30-amends-d53)), with a "Hold Esc to leave full screen" line in the key list where the game holds Esc. The author checked Esc in Chrome and Safari before that line was added; Edge, Firefox, the long press and the deployed page are not checked. | [#1250](https://github.com/jlogicgames/edgard_in_kimeria/issues/1250) |
| F2 | 2.1: "The first page number of the dialogue is 14/34, though 3/34 would be logical, as the one before was 2/34." | Confirmed on frames: the opening is pages 1 to 4, the fairy 13 and 14, with eight unfound lore pages between (D328). | What the healer says in `forest-0` follows the opening; the fairy becomes pages 5 and 6. Built ([D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328)). | [#1251](https://github.com/jlogicgames/edgard_in_kimeria/issues/1251) |
| F3 | 3.1, `forest-0` room 1/6: "The first press of Esc leaves full screen instead of opening the pause." | As F1. | As F1: built, the issue stays open. | [#1250](https://github.com/jlogicgames/edgard_in_kimeria/issues/1250) |
| F4 | 4.1: "The map is in the style of children's book illustrations; it is beautiful, but does not match the pixel art of old games." | On purpose (D217, D318): the book is painted, the game is pixel art. | Not adopted: the book and the game keep their two styles. | - |

### The screen in play, and the fireballs

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F5 | 5.1: "In the pause the location label moves under the illustration; I need it at its old place at the bottom, because I type my notes in the pause." | D326 put it under the drawing, where it wraps to two lines; the key hint is at the bottom. | At the bottom of the screen in the pause too, with the key hint above it. Built ([D342](DECISIONS.md#d342-a-short-room-label-at-the-foot-of-the-screen-in-the-pause-too-1252-2026-12-31-amends-d208-d326)). | [#1252](https://github.com/jlogicgames/edgard_in_kimeria/issues/1252) |
| F6 | 5.2: "The labels are too long; better something like f-1-2." | `forest-1 \| room 2/12 \| forest-1-deadfall` (D208). | A short code: `f-1-2`, a cave `f-2-14-cave`, a scene `f-1-4-witch`. Built ([D342](DECISIONS.md#d342-a-short-room-label-at-the-foot-of-the-screen-in-the-pause-too-1252-2026-12-31-amends-d208-d326)). | [#1252](https://github.com/jlogicgames/edgard_in_kimeria/issues/1252) |
| F7 | 5.3, `forest-1` room 2/12: "What is the thing at the top left meant to be?" | Most likely the rolled lore page on its ledge; on a frame it reads as a boot or a sheep. | Redrawn as a leaf torn out of the book ([D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)). | [#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254) |
| F8 | 5.4: "The coin counter could go, or show other items too." | Ingredients already stand beside the coins once found; the lore pages are in the book only. | No change. | - |
| F9 | 5.5: "It would be better to start with no fireballs." | A new game starts with three (D27). | Start with one, since the fire is the healer's gift; the capacity stays three. Built ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27)). | [#1255](https://github.com/jlogicgames/edgard_in_kimeria/issues/1255) |

### The first cave

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F10 | 6.1: "It holds a fireball, which is no reward with three already; better something more important, a coin for example." | True with a full stock. | The fireball stays: with F9 it is a reward, unless the hero took both refills before it and never shot ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27)). | [#1255](https://github.com/jlogicgames/edgard_in_kimeria/issues/1255) |
| F11 | 6.2: "All falling stones have a smiley; I would make that rare, or a single one in the game." | No face was meant: the cracks of the landed stone look like an eye and a mouth. | The landed stone is split into two halves, no crack on its face ([D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)). | [#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254) |
| F12 | 6.3: "At the end, where the book is, the child's drawings stand strictly in the middle; a child draws anyhow, askew across the page." | True for the two drawings of the forest chapter; the lore pages' are in the corners. | Not adopted: children differ. | - |

### `forest-2`

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F13 | 7.1, room 1/14: "The monster (a goblin?) does not attack the hero." | Confirmed on frames: it notices him, runs, stops at a 16 px block and turns away. | Fix, and look at two rooms with a like block. Built ([D336](DECISIONS.md#d336-a-chasing-mob-hops-over-a-block-1253-2026-12-30-amends-d105-d173)): a chasing mob hops over a block, in `forest-entry` and `forest-1-mob`; `forest-canopy` was in order by a test. The author has not played it. | [#1253](https://github.com/jlogicgames/edgard_in_kimeria/issues/1253) |
| F14 | 7.2: "It would be interesting if the game counted kills too, not only coins." | The level end counts pages and coins (D274). | Rejected by the author, 2026-12-31: it pulls the game in a strange direction ([D334](DECISIONS.md#d334-thirteenth-playtest-one-esc-a-short-label-one-fireball-at-the-start-1250-to-1257-2026-12-30)). | [#1256](https://github.com/jlogicgames/edgard_in_kimeria/issues/1256) |
| F15 | 7.3: "And if one could finish as a pacifist, and the healer said at the end how clean the sword is." | The boss must be defeated to go on, and in `forest-teeth` a scripted hero who does not cut the first bat always dies. | Rejected with F14: it would mean reworking too much of the game. | [#1256](https://github.com/jlogicgames/edgard_in_kimeria/issues/1256) |
| F16 | 7.4: "What is the first trap meant to be? I did not recognise it." | The leg-hold under its leaves. The second round to say so, after playtest 4 (D197). | Redrawn: a row of big teeth on an iron jaw under leaves ([D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)). | [#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254) |
| F17 | 7.5: "The snail curls into its shell after the first jump on it and never comes out; it would be nice if it did, scared and not killed." | A stomp kills it; the empty shell sways when someone passes (D101), so it looks alive. | No change. | - |
| F18 | 8.1, room 14/14: "The bonus portal stands in the same place as before; better to rework it." | True: in rooms 11 (`forest-burrow`) and 14 (`forest-verge`) it stands on a like ledge near the exit. | The portal of `forest-verge` gets a place of its own. Built ([D341](DECISIONS.md#d341-the-portal-of-forest-verge-hangs-over-the-last-pit-1257-2026-12-31-details-d205)): it hangs over the last pit, and the way to it leads back from the far side. Measured with a scripted hero; the author has not played it. | [#1257](https://github.com/jlogicgames/edgard_in_kimeria/issues/1257) |

## Patterns

- **Small sprites are not named by themselves:** the page, the trap and the cracked stone were each taken for something else or for nothing.
- **A thing that moves is alive:** the swaying shell was read as a snail in hiding.
- **A fix brings the next question:** the dialogue's page numbers and the label under the pause drawing both came from playtest 12.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in D334.
