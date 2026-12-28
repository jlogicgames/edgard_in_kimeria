# Twelfth playtest: Player 2 reads the book and plays the tutorial on the web

**Status: historical** (2026-12-28). Every change this round started has landed and its issues are closed, so the rows below record what was found and decided, not the current build. The notes are of 2026-12-26 and 2026-12-27. An external player, "Player 2", played the web build and sent two lists of remarks; the author decided them on 2026-12-28. This document records the feedback, its analysis against the build, the decisions and the GitHub issues: [#1215](https://github.com/jlogicgames/edgard_in_kimeria/issues/1215) to [#1222](https://github.com/jlogicgames/edgard_in_kimeria/issues/1222) and [#1224](https://github.com/jlogicgames/edgard_in_kimeria/issues/1224) to [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228), under the umbrella [#1223](https://github.com/jlogicgames/edgard_in_kimeria/issues/1223) ([D330](DECISIONS.md#d330-twelfth-playtest-the-pause-is-a-page-the-book-reads-as-one-the-mechanism-is-shown-1215-to-1228-2026-12-28)). Merged on 2026-12-28: [PR 1229](https://github.com/jlogicgames/edgard_in_kimeria/pull/1229) (#1215, #1216, #1220, #1222), [PR 1230](https://github.com/jlogicgames/edgard_in_kimeria/pull/1230) (#1225, #1226, #1227), [PR 1232](https://github.com/jlogicgames/edgard_in_kimeria/pull/1232) (#1224), [PR 1233](https://github.com/jlogicgames/edgard_in_kimeria/pull/1233) (#1218), [PR 1235](https://github.com/jlogicgames/edgard_in_kimeria/pull/1235) (#1217, #1219), then [PR 1240](https://github.com/jlogicgames/edgard_in_kimeria/pull/1240) (#1221); a box with no evidence was not ticked. [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228) ([D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)) was built last. [PR 1238](https://github.com/jlogicgames/edgard_in_kimeria/pull/1238) ([#1236](https://github.com/jlogicgames/edgard_in_kimeria/issues/1236), D331), found in the running game, landed the same day.

## Session

| Field | Value |
| --- | --- |
| Build | The **web build**, from **before PR 1213** (the book's one pair of arrows, deployed 2026-12-28). The commit was not recorded |
| Participants | One external player, "Player 2". Whether they played an earlier round was not recorded |
| Device and input | A keyboard; the computer, the browser and whether it was full screen were not recorded |
| Language | Ukrainian |
| Content | The menus, the book's opening and a dialogue, rooms 1 to 6 of `forest-0` (no remark names room 5) and the map. How far they played after that was not recorded |
| Run time and deaths | Not recorded |
| Form | Two written lists in Ukrainian, passed on by the author, translated here (AGENTS.md: docs are English) |

## What this playtest did not measure

- **Times, deaths and difficulty:** no remark speaks of them.
- **Anything after the tutorial,** a phone, touch, a gamepad and the desktop build.
- **The new arrows of the book** ([#1212](https://github.com/jlogicgames/edgard_in_kimeria/issues/1212)): the player saw the build before them.

## What this playtest verified

No open box is ticked on this round.

The agent that analysed the round looked at some of it in a web build of 2026-12-28 (1280x720, Ukrainian): the main menu's hint, rooms 1 and 4 of `forest-0`, the stone's shadow, the log and the pause glitch. The wall, the map and a healer scene were read in the code only, and no sound was heard.

**Update (2026-12-28):** the author has played `main` at 04b1b3e6 and seen it all; device and rooms not named, and reported no fault. On that word, with an agent's frames where a box also asks for the web build or a phone size, the running-game boxes of [#1215](https://github.com/jlogicgames/edgard_in_kimeria/issues/1215), [#1220](https://github.com/jlogicgames/edgard_in_kimeria/issues/1220), [#1221](https://github.com/jlogicgames/edgard_in_kimeria/issues/1221), [#1222](https://github.com/jlogicgames/edgard_in_kimeria/issues/1222), [#1224](https://github.com/jlogicgames/edgard_in_kimeria/issues/1224), [#1225](https://github.com/jlogicgames/edgard_in_kimeria/issues/1225) and [#1226](https://github.com/jlogicgames/edgard_in_kimeria/issues/1226) were ticked, and the part of [#1216](https://github.com/jlogicgames/edgard_in_kimeria/issues/1216) with no gamepad. The author also heard the ladder and the lift in play and accepts both sounds ([#1218](https://github.com/jlogicgames/edgard_in_kimeria/issues/1218)). Not checked by then: [#1216](https://github.com/jlogicgames/edgard_in_kimeria/issues/1216) with a gamepad connected, and [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228) in play: it was built after that. For #1228 the author accepted the wall's two sounds and, having seen the brighter light in frames and a clip of the web build, said to merge it; agents looked at it in the web build at 1280x720, 844x390 and 390x844.

**Update (2026-12-28, later):** the author checked the main menu with a gamepad connected ([#1216](https://github.com/jlogicgames/edgard_in_kimeria/issues/1216); Options with a gamepad and the web build were dropped, not ticked). Asked about the last boxes of [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228), the author answered that it was seen and the light is not mistaken for anything; no device, rooms or picture size named. Its box on a light softer than the sketch, with traps and thorns on the wave's way still readable, was dropped, not ticked: the author chose the brighter light, and no lever's way passes a trap or thorns today.

## Feedback, analysis and decisions

### Menus and hints

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "The Controls page has Back on the left, while all other pages have it on the right." | True: the control rows fill the right leaf, so Back stands at the foot of the left one. | Back goes to the right leaf. Merged in [PR 1229](https://github.com/jlogicgames/edgard_in_kimeria/pull/1229). | [#1215](https://github.com/jlogicgames/edgard_in_kimeria/issues/1215) |
| F2 | "The hint names the keys A and B as if they did something, but pressing them does nothing." | They are gamepad buttons; the hint shows them with no gamepad connected. | Named only while a gamepad is connected; the hint then names only its buttons. Merged in [PR 1229](https://github.com/jlogicgames/edgard_in_kimeria/pull/1229). | [#1216](https://github.com/jlogicgames/edgard_in_kimeria/issues/1216) |
| F3 | "In the settings the hint says 'Esc/B: back', which reads as 'to the menu before', but it works as 'undo the settings'." | The code does not undo: a setting is saved at once and Esc does what Back does. A guess, not checked: in full screen the browser itself takes Esc and leaves full screen. | No change. The player is asked which setting went back. | - |

### The book

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F4 | "The text appears on the left page first and then on the right one, and that confuses: either both at once, or with some magic effect." | The book tells a spread leaf by leaf, with a press between (D133). | Both leaves appear as one wave of ink, the right one when the left is about 15 % in. Merged in [PR 1230](https://github.com/jlogicgames/edgard_in_kimeria/pull/1230) (D327). | [#1226](https://github.com/jlogicgames/edgard_in_kimeria/issues/1226) |
| F5 | "The pages have numbers, but in a dialogue they disappear; it is not clear why." | On purpose (D215): the numbers count the tale's pages, and a healer scene was not one of them. It could not be read again either. | The healer's words become numbered pages of the tale that can be read again, 34 pages in all; the words after the victory wait for the next land (#805). Merged in [PR 1230](https://github.com/jlogicgames/edgard_in_kimeria/pull/1230) (D328). | [#1227](https://github.com/jlogicgames/edgard_in_kimeria/issues/1227) |
| F6 | "At the start of the book there is a down arrow, but it is not a key. Let the reader turn every page with the arrows." | The build before PR 1213. The down arrow is gone, and one pair of arrows works on every page. | Already done. | [#1212](https://github.com/jlogicgames/edgard_in_kimeria/issues/1212) |
| F7 | "In a dialogue Left and Right do not turn the pages." | As F6. | Already done. | [#1212](https://github.com/jlogicgames/edgard_in_kimeria/issues/1212) |
| F8 | "Add location codes to the book's episodes too, so they are easy to refer to." | The room label (D208) exists only in play and in the pause. | A small code under dialogues and chapters. Merged in [PR 1229](https://github.com/jlogicgames/edgard_in_kimeria/pull/1229). | [#1222](https://github.com/jlogicgames/edgard_in_kimeria/issues/1222) |
| F9 | "Behind the torn-out pages one sees something like the cover, though in reality one would see the pages that are left. And a drawing repeats on each of them; I have no idea what it means." | The board and the ghost of the rolled lore page (D200). At the book's scale the ghost reads as a fish or a boot. | A ragged stub, its shadow and the next leaf beneath; the ghost goes. Merged in [PR 1230](https://github.com/jlogicgames/edgard_in_kimeria/pull/1230) (D327). | [#1225](https://github.com/jlogicgames/edgard_in_kimeria/issues/1225) |
| F10 | "The map disappears too fast; I had no time to look at it." | It ends by itself after 4.5 s, 1.5 s with Instant text (D318). | It stays until a press. Merged in [PR 1229](https://github.com/jlogicgames/edgard_in_kimeria/pull/1229). | [#1220](https://github.com/jlogicgames/edgard_in_kimeria/issues/1220) |

### The pause

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F11 | "On Esc a glitch plays behind the menu; that is cyberpunk and goes against a fairy tale. Perhaps a book could appear." | The author's own choice ([#3](https://github.com/jlogicgames/edgard_in_kimeria/issues/3)); D217 kept the pause menu out of the book. | The room moves back and becomes an ink drawing on the left leaf, Edgard alone in colour, the menu on the right leaf; the glitch leaves the code. Merged in [PR 1232](https://github.com/jlogicgames/edgard_in_kimeria/pull/1232) (D326). | [#1224](https://github.com/jlogicgames/edgard_in_kimeria/issues/1224) |

### The tutorial, `forest-0`

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F12 | Room 1: "One can reach the portal without the lever; it would be more logical on the platform above." | On purpose (D127): the first room lets the player try the lever, and the jump is taught in room 2. | No change. | - |
| F13 | Rooms 1 and 3: "The platform and the wall look industrial, against the fairy tale." | Both were meant as grey wood; the platform reads as steel, and the wall has iron bands and rivets. | Warm wood, ropes and roots, no rivets. Built: logs and rope, chosen from three sketches ([D325](DECISIONS.md#d325-the-lift-and-the-wall-are-warm-wood-and-rope-1221-2026-12-28)). Merged in [PR 1240](https://github.com/jlogicgames/edgard_in_kimeria/pull/1240). | [#1221](https://github.com/jlogicgames/edgard_in_kimeria/issues/1221) |
| F14 | Room 2: "'Head for the exit ahead' would be more logical in room 1, where the portal first appears." | Room 1 has an exit line, too long to be taken as one. | The plain line in room 1. Merged in [PR 1235](https://github.com/jlogicgames/edgard_in_kimeria/pull/1235) ([D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)). | [#1219](https://github.com/jlogicgames/edgard_in_kimeria/issues/1219) |
| F15 | Room 2: "The ladder moves without a sound." | True, and the platform too. | Both are heard when they move. Merged in [PR 1233](https://github.com/jlogicgames/edgard_in_kimeria/pull/1233) (D324). | [#1218](https://github.com/jlogicgames/edgard_in_kimeria/issues/1218) |
| F16 | Room 3: "The wall rises as if a mechanism worked there, while the fairy's magic should lift it." | A mechanism does lift it, but nothing shows it, while the fairy's glow stays on the wall (D87). | First a rope and a counterweight; then, the same day, the forest's magic for everything a lever moves: a wave of light in the grass, the thing glows while it moves, a creak and a knock in place of the rumble. Built: [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330). | [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228) |
| F17 | Room 4: "'A shadow shows where a stone will fall' misleads: I saw no shadow, though I looked for one." | Frames confirm it: a dark shadow on an almost black floor, under the hero's feet, for about 1 s. | A readable shadow; the hint also names the stone overhead. Merged in [PR 1235](https://github.com/jlogicgames/edgard_in_kimeria/pull/1235) ([D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)). | [#1217](https://github.com/jlogicgames/edgard_in_kimeria/issues/1217) |
| F18 | Room 4: "The hint about the lever repeats the one of room 1." | Word for word. | A line this room needs, or none. Merged in [PR 1235](https://github.com/jlogicgames/edgard_in_kimeria/pull/1235) ([D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)). | [#1219](https://github.com/jlogicgames/edgard_in_kimeria/issues/1219) |
| F19 | Room 4: "The platform rises above the ledge; it is not clear why." | On purpose: 32 px more give about 1.3 s to step off. | No change. | - |
| F20 | Room 6: "'A cracked platform falls soon after you land. Cross quickly' is not clear: it reads as a platform that falls after its own landing, and no crack is seen." | The platform has been a log since [#551](https://github.com/jlogicgames/edgard_in_kimeria/issues/551), and its crack is hard to see. | The hint says log and "after you step on it". Merged in [PR 1235](https://github.com/jlogicgames/edgard_in_kimeria/pull/1235) ([D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)). | [#1219](https://github.com/jlogicgames/edgard_in_kimeria/issues/1219) |

## Patterns

- **What is seen wins over what is meant.** The fairy's glow was seen and the wall's mechanism was not, so the player took the wall for magic; the stone's shadow was named and not seen.
- **The book is taken at its word.** The player expects every page of it to have a number, to turn the same way and to be made of paper.
- **Nothing may fall out of the tale:** the glitch, the grey platform and the rivets were named as strangers in it, as the torches were in [PLAYTEST_11.md](PLAYTEST_11.md) (F2).

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D330](DECISIONS.md#d330-twelfth-playtest-the-pause-is-a-page-the-book-reads-as-one-the-mechanism-is-shown-1215-to-1228-2026-12-28).
