# Fourteenth playtest: the magpie, the book's binding and the debug keys

**Status:** filed on 2027-01-01 at the author's request as [#1287](https://github.com/jlogicgames/edgard_in_kimeria/issues/1287) to [#1291](https://github.com/jlogicgames/edgard_in_kimeria/issues/1291) ([D356](DECISIONS.md#d356-fourteenth-playtest-the-magpies-arc-the-books-binding-and-the-debug-view-1287-to-1291-2027-01-01)). The shape of each change is a proposal in its issue; nothing was built when they were filed (a row below says what is built since). One written list passed on by the author.

## Session

| Field | Value |
| --- | --- |
| Received | 2027-01-01 |
| Build | Not recorded |
| Participants | Not recorded: who wrote the list was not said |
| Device and input | Not recorded |
| Language | The notes are in Ukrainian; the language of the game was not recorded |
| Content | `forest-3` room 1 (`forest-nest`), the book's last page, the debug view |
| Run time and deaths | Not recorded |
| Form | A written list, passed on by the author, translated here (AGENTS.md: docs are English) |

## What this playtest did not measure

- **Times, deaths and difficulty:** no remark speaks of them.
- **Everything else in the game:** the list holds these five remarks only. Which other levels were played was not recorded.

## What this playtest verified

No open box is ticked on this round.

The findings were analysed against the code at `628df7f7`. The running game was not looked at.

## Feedback, analysis and decisions

The numbers after each finding are those of the notes.

### The forest

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F1 | "f-2, r1/16: I would rework the magpie a little: the path of its throw is not parabolic and that is strange. Let it throw along a parabola." | `Magpie.conePath`: a toss of 22 px up, then a cubic ease down; x arrives at 0.45 of 0.6 s, so the end is straight down (D240). The label does not match the room count: `forest-2` has 14 rooms, the level with 16 is `forest-3`, whose first room has a magpie. The throw is the same in every magpie room. | Built: one high parabola to the same spot, with the same shadow, warning and flight time ([D358](DECISIONS.md#d358-the-magpies-cone-flies-one-high-parabola-1287-2027-01-01-amends-d221-d240-and-d356)), checked by the author in the running game (2027-01-01). It amends D221 and D240. | [#1287](https://github.com/jlogicgames/edgard_in_kimeria/issues/1287) |

### The book

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F2 | 8.2: "Under the last torn-out page (34/34) it would be more logical to see the binding showing through than one more empty page." | Every torn leaf draws a stub over a plain next leaf (D327); leaf 34 is the last, so none lies under it. The inside of the back cover is already art (`ui.Endpaper`). | Built as proposed: the stub of leaf 34 lies on the bare board, without the library card of the ending ([D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215), update). | [#1288](https://github.com/jlogicgames/edgard_in_kimeria/issues/1288) |
| F3 | 8.3: "Something could be drawn on the binding that adds information about the world and the heroes, as is logical to see on the binding of a children's book." | The board carries only the library card, after the ending (D217). It can be seen from the first opening of the book once F2 lands, so a drawing there must give nothing away. | Built (2027-01-01): of three sketches the author chose the little reader's chalk drawing, two children and their dog playing Edgard, the witch and the king ([D356](DECISIONS.md#d356-fourteenth-playtest-the-magpies-arc-the-books-binding-and-the-debug-view-1287-to-1291-2027-01-01)); recognised by the author in the running game (2027-01-01). | [#1289](https://github.com/jlogicgames/edgard_in_kimeria/issues/1289) |

### Developer tools

| # | Feedback | Analysis | Decision | Issue |
| --- | --- | --- | --- | --- |
| F4 | Additional features 1: "[REQUEST] I think the game could turn the collision zones on; please make them show on a function key." | F1 does this already, in a developer run or a debug APK only (D316). `Level.renderDebug` draws solids, ladders, the lethal strip and actors, not the lethal areas of the other traps nor thrown things. | Proposal: F1 shows those too; builds handed out stay without debug keys. Built 2027-01-01 ([D356](DECISIONS.md#d356-fourteenth-playtest-the-magpies-arc-the-books-binding-and-the-debug-view-1287-to-1291-2027-01-01)); looked at in the running desktop game in `forest-cones`, `forest-fork` and `forest-brow`; checked by the author (2027-01-01). | [#1290](https://github.com/jlogicgames/edgard_in_kimeria/issues/1290) |
| F5 | Additional features 2: "[REQUEST] Please make the list of debug keys visible on screen, for example on pressing `~` at the top." | The keys are listed only in `GAMEPLAY.md` and `DEVELOPMENT.md`. | Proposal: `~` toggles the list in builds that have the debug keys. Built and checked by the author in the running game (2027-01-01). | [#1291](https://github.com/jlogicgames/edgard_in_kimeria/issues/1291) |

## Patterns

- **A thrown thing is expected to fly as a thrown thing does:** the magpie's path, shaped to drop on a spot, read as strange.
- **The book is read as a real object:** what lies under a torn page, and what a binding carries, are noticed.

## Maintenance

When an issue above lands, update its row (decision and status) in the same change, and the matching line in D356.
