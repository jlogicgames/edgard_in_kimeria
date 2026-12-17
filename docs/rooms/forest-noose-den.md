# forest-noose-den

| Field | Value |
| --- | --- |
| Level | forest-4, side room of `forest-noose` (1280 px, x 0-1280; not in the linear list, D205, D261) |
| Role | challenge |
| Shape | cave |
| Purpose | A hell den between two: the wolf below or the magpie above? Two arches of rotten logs over a floor the wolf patrols and over pits, a thorn root between them, a magpie over each arch whose stone lands where he will be; one coin on the second arch's middle log. |
| Introduces | - |
| Develops | - |
| Combines | - |
| Repeats | wolf, magpie, crumble-support, proximity-thorn, hedgehog |
| Mastered route | the escape, measured, not a time budget (D173): 6.6, 7.5, 8.1 and 7.9 % of 1000 imprecise tries get out on seeds 77, 4242, 9001 and 31337, mean 7.5 % (8.3 % before #977 PR 7d: the script was timed again, see D286) (aim 8 %, within D277's band; `Forest4NooseDenTest` runs 1000 on each seed). The learned route is about 11.9 s (713 frames) from the entrance, and it takes the coin. |
| First learning | not measured (#135) |
| Retry cost | the whole side room, instantly (D3). After 15 deaths in a row a violet return portal opens at the left (`ReturnPortal`). |
| Optional | one coin on the middle log of the second arch (id 11023, x 1041-1057, y 184-200), on the route. |
| D26 | nothing one-shot closes the way out: the portal back is on the floor against the right wall and no answer needs ammunition |
| Hints | none |
| Landmark | the two arches of logs under a bird on a stone shelf |
| Look | a cave (D209): hanging rock typed in `tools/cave_rooms.py` (`forest-noose-den`, face and far pieces shifted from the thicket's so the walls differ). No mound stands over the two pits (D297). |
| Side of | forest-noose |
| Status | built 2026-12-13, measured with scripted heroes, not played by a person yet. Changes from the draft: logs 40 px higher (top 200-240, D167), five on the first arch at pitch 139 and three on the second at pitch 139-143 over a pit (the draft's pitch of 64 let a hero pass at 60 to 70 %; the hop window is about 160 minus the pitch); a pit before the first arch and one under the second; wolf at 346 with range 346-602 (the load check wants low >= 340); one thorn root at 808 (not three); magpies at 512 and 1220 on stone shelves, `perch=rock` (2026-12-13, the author: no tree grows in a cave, D162, D209, so no snag or trunk stands here and D122 asks for none): each shelf is a `MagpieBough` drawn from `trap-magpie-rock.png`, its root over a far column of the cave's rock (`far` columns at tile 30 and 74 in `tools/cave_rooms.py`), pinned by `Forest4NooseDenTest.theDenHoldsNoTreeAndItsMagpiesSitOnRockShelvesRootedInFarColumns`; the hedgehog at 1200. |
| Decisions | D3, D26, D45, D100, D122, D167, D173, D205, D209, D261, D277, D297 |
