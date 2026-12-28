# Eleventh playtest: the author plays the whole Forest on a desktop

**Status: open** (played and recorded 2026-12-22). The author played the Forest to victory on macOS, in Polish. This document records the feedback, its analysis against the build, the decisions and the GitHub issues that track each change: [#1180](https://github.com/jlogicgames/edgard_in_kimeria/issues/1180) to [#1184](https://github.com/jlogicgames/edgard_in_kimeria/issues/1184) ([D314](DECISIONS.md#d314-eleventh-playtest-torches-leave-the-forest-and-the-forest-gets-fuller-1180-to-1184-2026-12-22)). [#1184](https://github.com/jlogicgames/edgard_in_kimeria/issues/1184) is built, and an agent saw the new button text fit on the book page in Polish and German in the web build (2026-12-23); [#1180](https://github.com/jlogicgames/edgard_in_kimeria/issues/1180) is built (no person has played it); [#1181](https://github.com/jlogicgames/edgard_in_kimeria/issues/1181) is built (its two leaves have not been looked at in the running game); [#1183](https://github.com/jlogicgames/edgard_in_kimeria/issues/1183) is built and the author accepted it (no person has looked at it in the running game, [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)); [#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182) is built (no person has looked at it in the running game: the author chose to merge without the look, [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

## Session

| Field | Value |
| --- | --- |
| Build | The **desktop build** on macOS, full screen. The commit was not recorded |
| Participants | The author. This is the author's own run, kept apart from external rounds (ROADMAP, D33) |
| Device and input | A Mac, right-handed layout (whether keyboard or gamepad was not recorded) |
| Language | Polish |
| Content | The whole Forest. Three caves were not passed and were left through the return portal, one was missed (the level's exit comes before it and the author walked straight in), all the others were passed |
| Run time | 1:34:50 |
| Deaths | Not counted |
| Form | A written message in Russian, translated here (AGENTS.md: docs are English) |
| Received | 2026-12-22 |

## What this playtest did not measure

- **No deaths and no time by room, level or cave.** Which three caves were not passed and which was missed is not recorded.
- **One player, the author,** who knows the traps. First learning by a new player stays unmeasured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).
- **The web build, a phone, Android and the portrait layout** were not played.
- **Sounds** were not mentioned in the message. On 2026-12-23 the author said of the sounds of the three things below: "I listened to the sound and I like it" (translated from Russian). Other sounds are not covered.

## What this playtest verified

Of the boxes in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368), the three "the author hears" ones (crystal, drip, `tablet_piece.wav`) are ticked on the words of 2026-12-23; the others also ask for the web build, a phone or checks this run did not make. Asked after the message, the author named three things as seen and accepted on this desktop run:

| Part | Where it stands |
| --- | --- |
| The crystal cave, `forest-scar-den` ([#1165](https://github.com/jlogicgames/edgard_in_kimeria/issues/1165)) | seen and accepted on desktop; web and phone stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368); sounds heard and liked |
| The stalactite cave, `forest-noose-den` ([#1166](https://github.com/jlogicgames/edgard_in_kimeria/issues/1166)) | seen and accepted on desktop, sounds heard and liked; the rest stays in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368) |
| The tablet's wave ([#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167)) | seen and accepted on desktop, sounds heard and liked; the rest stays in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368) |

## Feedback, analysis and decisions

### Length and difficulty

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "The time to finish is 1:34:50: now that is good." | The run of 2026-12-19 took 1:15:26 by touch with several caves skipped ([PLAYTEST_10.md](PLAYTEST_10.md)); the forecast was 72.9 minutes (D307). Input, build and caves played differ, so the three numbers are not comparable one to one. | Recorded as the author's approval; no change. | - |
| F5 | "The caves are well hard. I did not pass three and came back from them. One I simply skipped: at the start, where the level's exit comes before the cave, and I jumped into the exit at once. That is not bad, I just did not notice; it is even good, because the player will want to play again. All the others I passed." | The caves are side trips made to be hard (D205, D277); the return portal lets a player out after 15 deaths. | Recorded; no change. | - |

### The forest's look

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | "In `forest-2`, room 1 of 14: torches are not needed in the forest, nobody lives there but monsters. Take them out of the forest and move them to the fortress. No need to delete them, just write in the documents that they will stand in the fortress." | Ten `Torch` scenery objects in `forest-entry` (2), `forest-canopy` (3) and the boss's arena (5). | Decided by the author: all leave the Forest and will stand in the Fortress; the class and art are kept. Built (2026-12-23): no Forest map holds a `Torch`. An agent saw the three rooms in the web build of the branch at 1280x720, the arena also at 844x390 and 390x844, and found no readability defect; the guardian's death and each of its four attacks by name were not confirmed, and no person has played it. | [#1180](https://github.com/jlogicgames/edgard_in_kimeria/issues/1180) |
| F4 | "Many more honey fungi are needed in the forest (not deadly, to confuse the player), because the forest looks rather empty. And more flowers." | The harmless `HoneyFungus` stands twice, both in the tutorial, against 12 rooms with the false one. There are 6 living flowers; their safety rules (D202, #840) leave few legal places, and each fungus takes some of those. | Decided (author, 2026-12-22): one or two harmless fungi in every open forest room; more living flowers only where the rules allow, with no still floor flowers and no looser rule. The count may fall short of "much more" and is reported before closing. Flowers built (2026-12-23): 28 (8 in `forest-0`, 8 in `forest-1`, 3 in `forest-2`, 1 in `forest-3`, 8 in `forest-4`); `forest-0`, `forest-1` and `forest-4` stop at the cap of 8 per level, `forest-2` and `forest-3` have no more legal room. An agent looked in the web build before the last placement changes; no person has. Told of this, the author accepted the result (2026-12-23); the check in the running game stays in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). Fungi built (2026-12-23): 69 harmless ones in 55 of the 67 open forest rooms, one or two a room; the other 12 rooms are named with their reasons in [TRAPS.md](TRAPS.md#honey-fungus-and-false-honey-fungus-honeyfungus-falsehoneyfungus). The author chose to merge it without a look in the running game; that check stays in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). **Update (2026-12-28):** the author has played `main` at 04b1b3e6 and seen it all; device and rooms not named; the two named flowers of `forest-watch` and whether a harmless fungus is taken for a dangerous one stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). | [#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182), [#1183](https://github.com/jlogicgames/edgard_in_kimeria/issues/1183) |

### The book and the healer

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F3 | "Pages 13 and 14 of the book have much free space and lack a child's drawing: draw the guardian on 13, and 14 can have just scribbles." | They are the two leaves of the Forest chapter. The child's marks are beside lore pages 2, 4 and 5, on the last page and on the fifth death (D217). | Decided by the author: a drawing of the forest guardian on 13 and scribbles on 14. Built; the two leaves have not been looked at in the running game. **Update (2026-12-28):** the author has played `main` at 04b1b3e6 and seen it all; device and rooms not named. | [#1181](https://github.com/jlogicgames/edgard_in_kimeria/issues/1181) |
| F6 | "'Rozpocznij walkę z bossem' does not sound like a tale at all. He was always a forest guardian, no?" | The healer's button `HEALER_FIGHT` says "boss" in all five languages; no other player string does. | Decided (author, 2026-12-22): "Face the forest guardian" (pl "Stań przed strażnikiem lasu"), in all five languages. Built. An agent looked at the web release on 2026-12-23: in Polish and German the button fits on the book page, with two and with three choices, at 1280x720 and in a headless phone view, landscape and portrait; no real phone was used. | [#1184](https://github.com/jlogicgames/edgard_in_kimeria/issues/1184) |

The message ends: "No more remarks. Good."

## Patterns

- **A thing must belong to its place**, again: after the birds of the caves ([PLAYTEST_10.md](PLAYTEST_10.md), F4), the torches of the forest.
- **The words belong to the tale.** One word of game jargon on a button was noticed.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in [D314](DECISIONS.md#d314-eleventh-playtest-torches-leave-the-forest-and-the-forest-gets-fuller-1180-to-1184-2026-12-22).
