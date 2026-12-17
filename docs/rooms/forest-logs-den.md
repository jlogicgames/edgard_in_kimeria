# forest-logs-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-logs` (1280 px, x 0-1280; not in the linear list, [D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123), [D261](../DECISIONS.md#d261-a-caves-width-goes-by-its-level-960-2026-12-11-amends-d205)) |
| Role | challenge |
| Shape | cave |
| Purpose | The hollows, a hell den ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)): a rolling trunk loosed by a line, and a row of three hollows behind it; which hollow is safe? The near ones hold hedgehogs, the far one is empty, and a leg-hold lies between the line and the hollows. One coin lies in the middle hollow, where a hedgehog lives. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | rolling-trunk, hedgehog, leg-hold, falling-stone |
| Mastered route | the escape, measured, not a time budget (D173): **7.8 to 9.6 % of 1000 imprecise tries get out** on each of four seeds (77: 9.3, 4242: 9.6, 9001: 8.6, 31337: 7.8), mean 8.8 % (the aim is 7 %, met within D277's preferred band of 2 points; `Forest4LogsDenTest` runs 1000 on each seed and holds the mean of the four within 3 points of it). A try that is hit, or that falls into a hollow and cannot be played on by the script, ends there. The imprecise hero looks at the trunk before each jump back and is late by two beats of his own (never early; the learned route has none). The learned route is **16.3 s (979 frames)** from the entrance, at most 17 s (`Forest4LogsDenTest`; it was 35.2 s with two trunks, and the author's decision of 2026-12-13 shortened the den to a normal room's length, D105): it waits for the stone, trips the jaws and passes them shut, crosses the line, jumps back over the jaws and the two hedgehog hollows into the empty one, sits out the trunk, jumps forward over the hollows again, climbs the hill it came from and walks to the exit. |
| First learning | not measured ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)) |
| Retry cost | the whole side room, instantly (D3): the hero stays in it and the trunk, hedgehogs, jaws and stone are rebuilt. A try is about 17 s at most. After **15 deaths in a row** in one stay a violet return portal opens at the left (`ReturnPortal`, room x 16-24, y 256-304; [TRAPS.md](../TRAPS.md#decoy-portal-decoyportal)). The pause menu's Restart Level leaves the den. |
| Optional | the **coin** (`Collectable`, room x 288, y 336) lies in the middle hollow, beside a hedgehog (x 284); the hero drops in while the hedgehog unrolls (soft), takes it and hops out onto the stub. Taken, it is kept when carried out and lost with the room on a death (D26). The one-way ledge at x 48-112 @240 is the start alcove's step and holds nothing. In `forest-logs` the cave's decoy portal ([D205](../DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)) stands on two stacked one-way ledges at room x 16-80 @152 and x 24-120 @80 over the entrance bank (72 px apart, climbed by hopping; a running jump from the bank does not reach them: `Forest4LogsDenTest`). |
| D26 | nothing one-shot closes the way out: the trunk rolls once and breaks, the hollows can be jumped out of (48 deep), the jaws shut for 1 s and open again, the stones fall once, the exit is on the floor, x 704-720, in mid-cave and no answer needs ammunition |
| Hints | none |
| Landmark | a row of three dark hollows in the floor with a trunk on a hill behind its line |
| Look | a **cave** ([ART_DIRECTION.md](../ART_DIRECTION.md#cave-side-rooms-873-playtest-5-f6-the-authors-decision-of-2026-12-06)): the hanging rock is typed in `tools/cave_rooms.py`; its wall (face and far pieces) is its own. The floor from x 216 to 376 is drawn by the layer `play-half`, 8 px off the tile columns, so each hollow shows its true 32 px and the trunk's worn edges lie on its corners (D297). |
| Side of | forest-logs |
| Status | built 2026-12-13 ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) from the draft in [FOREST_CAVES_DRAFTS.md](../FOREST_CAVES_DRAFTS.md); measured with scripted heroes, not played by a person yet. Changes from the draft: the snares are cut (a hung hero is safe from the trunk, which would give the den a second answer) and a leg-hold lies between each line and its hollows instead; the trunk rolls LEFT from a hill on the right (the hero comes from the left, `RollingTrunk` rolls toward the line side), so the hollows lie behind the line on the left and the break is an 80 px sheer face (the start bank for the first trunk, the first hill's face for the second: D244); there are two hedgehogs in each row (the near hollows) and the far hollow is the empty, safe one, which is the tightest race (one hollow, fixed margin of about 1 frame, so a few frames of lateness kill: the share); the first row has hollows at x 232, 280, 328 and the second at 736, 784, 832, the trunks at x 584 (line 448) and x 1096 (line 960), the coin at x 792. Simplest-path choices and the open points are in the report. Reworked 2026-12-13 (the author's decision: the learned route was 35.2 s, far too long to replay): ONE trunk section instead of two (the second row, its trunk, hill, jaws, stone and hedgehogs are cut), the hill has one 16 px tread instead of four, the exit stands at x 704-720 instead of against the right wall (the den keeps its 1280 px; the stretch right of the exit is bare cave nobody needs), the coin moved to the first row's middle hollow. The share of one race alone was 28 % (the second race had made it 7 %); it is now 8.8 % by the hero looking at the trunk before each jump back, two beats late and never early, which costs the learned route nothing. For the playtest: the den now rests on one race, so a real player who dawdles after crossing the line is caught as the scripted one is; the exit mid-room is the simplest way to shorten the walk. |
| Decisions | D3, D26, D45, D167, D173, D205, D209, D244, D260, D261, D277, D297 |

| Object | Place (x from the room's left edge) | Note |
| --- | --- | --- |
| `RoomStart` | x 32, floor | |
| start alcove | bank block x 112-160, top y 224; one-way ledge x 48-112 @ 240 | the 80 px face that breaks the first trunk; nobody can climb back (D244) |
| floor | x 0-1280, top y 304 | hollows at x 232-264 (the safe one), 280-312 and 328-360 (32 wide, 48 deep) |
| `FallingStone` (ahead) | x 184 (zone x 48-200), lip y 48 | waits at the alcove |
| `Hedgehog` | x 284, x 332 (hollows 280 and 328) | one in each hollow but the far one; the coin's is x 284 |
| `LegHold` | x 392, zone 40, `window` 1 | between the hollows and the line; tripped and passed shut on the way in, jumped on the way back |
| `RollingTrunk` | x 584 (line x 448), on a hill of one 16 px tread and a 168 px top | rolls left, over the hollows, and breaks on the bank |
| hill | tread x 464-488 (top y 288), top x 488-656 @ 272 | one required jump up to the tread and one to the top |
| `Collectable` (coin) | x 288, y 336 | in the middle hollow |
| `RoomExit` | x 704-720, floor | right after the hill; the cave runs bare to its right wall |
| `ReturnPortal` | x 16-24, y 256-304 | |
