# Wolf dens

The plan of the two wolf dens of the Forest, one in `forest-3` and one in `forest-4`
([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995)). **Approved by the author and built on 2026-12-18** (decision
[D306](DECISIONS.md#d306-the-wolf-dens-a-pit-you-fall-into-a-burrow-of-hell-two-new-pages-995-2026-12-18-amends-d205-d209-d296-d199-d200-d215-d188-d261)); kept as the record of the plan.
The text below is the plan as it was approved; "What the build changed" at the end lists where the build differs from it, and the shipped facts are in
[ROOM_CARDS.md](ROOM_CARDS.md) (the two den cards), [TRAPS.md](TRAPS.md#wolf-den-pit-denpit) (the pit) and D306. It amends [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123),
[D209](DECISIONS.md) (the ceiling) and [D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132) (the pages).

## What the author decided (2026-12-12 and 2026-12-18)

- A den is an optional side trip: a pit on the hero's way that can be **jumped over or jumped into**; jumping in drops him into a cave.
- **Two dens**, one in `forest-3` and one in `forest-4`, each near the middle of its level.
- A den is crowded and hostile: **several wolves, falling stones, bats and many mosquito swarms.**
- **Hell difficulty**, as the hell dens of today: the learned escape leaves alive from about 12 % of the starts (D277's band, 9 to 15 %), never luck (D173).
- The fall is a **fall, not a teleport**: the hero drops into the den's room from its top edge, with the speed he had in the pit.
- **Wolves: 5 in the `forest-3` den and 8 in the `forest-4` den**; fewer would not be a den, nor hell.
- A death in the den puts the hero back **on the landing ledge by the silver thread**, with no second fall; leaving the den puts him **on the floor behind the pit**.
- The return portal grows after **10 deaths in a row** in a stay, not the 15 of the caves (D205, [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872)).
- **Two new pages** join the book, one lying in each den, and they give back story that the opening lost when D186 cut it from twelve leaves to four.
- The pit looks a little different from the ordinary pits, so that it reads as "something is down there", and it is always drawn (D71).

## Where the pits are

A den pit is a pit on the required floor route, 48 px wide like the ordinary ones, with a drop of 64 px to the room's lower edge. D105 asks for a pocket
around a new element: no other lethal object within 96 px of it. Measured on the shipped cards:

| Level | Room | Why | Pit | Pocket check |
| --- | --- | --- | --- | --- |
| `forest-3` | `forest-teeth` (room 11 of 16) | Already a room of pits; the den pit is one of them | the last, x 1216-1256 (floor x 1184-1216 before it, x 1256-1360 after it) as planned; **as built x 1200-1248** (floor x 1168-1200 before it, x 1248-1360 after it) | planned: the YellowMob at x 1016, 200 px before it; as built it stands at x 1000 and its patrol ends at x 1080, 120 px before the pit: clear; the floor behind it (x 1248-1360) is empty up to the exit |
| `forest-3` | `forest-teeth`, other | | x 1144-1184 | the YellowMob's patrol ends about x 1048, 96 px: borderline |
| `forest-4` | `forest-midges` (room 7 of 19) | One pit, x 1090-1138, floor 320 before and 336 after | x 1090-1138 | the snare at x 990 is 100 px before it: clear; the leg hold at x 1210 is 72 px after it, where the hero is now put: **moves 24 px right** (to x 1234 or beyond) |
| `forest-4` | `forest-warren` (room 8 of 19) | Three pits, x 170-218, x 640-688, x 1198-1246 | none clears 96 px (a leg hold, the flying beetle's line and the thorn roots stand next to them) | a fourth, new pit is needed; recommended against |

The recommendation is `forest-teeth` and `forest-midges`. Rooms 8 and 9 of `forest-3` and room 10 of `forest-4` stand at the exact middle, but
they already have a side room (a decoy portal, D205); a room has one. The author may name another room.

## The fall (amends D205 and D209)

- **The pit.** The ordinary pits kill (D3, the room replays). The den pit is the same hole, 48 px wide, whose walls differ (below). When the
  hero's feet pass the room's lower edge he is in the den: no portal oval, no fade, no pause. A `DenPit` object (a rectangle on the `Rooms` layer, named for its den) marks it.
- **The den's top.** The den is a cave side room (D209), 1280 px, the open room 256 px high. At the x the hero falls in, the **ceiling is open**: a shaft 48 px
  wide through its 48 px ceiling, wider than the hero's body (14 px) and as wide as the pit. His body enters from the room's top edge with the **speed and sideways
  motion he had in the pit** (the same fall, never a stop and a start), and lands on a ledge under the shaft. The shaft is the one break in the
  solid ceiling of D209, and the hero cannot climb out of it (as built: in both real dens a full jump from the landing ledge keeps his head 32 px or more below the ceiling, pinned by `DenDropTest.inBothRealDensAFullJumpFromTheLandingLedgeStaysFarBelowTheCeiling`).
- **The landing ledge.** A solid ledge at least 64 px wide under the shaft, 96 px below the ceiling, with nothing lethal within 96 px of it, no falling stone's zone
  over it for the first moments, no wolf that can reach it before the hero has stood up, and no pit beside it. Fall damage does not exist (one hit kills); the hero walks off the ledge to the floor.
- **Retry.** Death in the den replays the den (D3), but the hero does not fall again: the **silver thread pulls him back onto the landing ledge** (D81), at once, so a
  rebirth is never stretched by a second drop. The fall is seen once per visit, on the way in. A death costs the seconds since he stood up on the ledge.
- **Out of the den he stands beyond the pit.** Whether he leaves by the den's portal or by the return portal, he is put **on the floor right behind the pit**, on the far
  side, never back before it (the standing rules of D290 apply: his body inside the room, in no solid, his feet on a block). Continue from inside a den does the same (the D205 `startAtDecoy` rule): the hero stands on the floor behind the pit, harmless. The pit is therefore a way across as well as a way
  down, and a hero who fell in by a mistaken jump comes out ahead of it, not before it. The place needs the same 96 px of calm as the pit itself, so the neighbouring objects of the room move where it asks.

## The way out (amends D205)

- A **portal at the far end** of the den (room x 1248-1264, on the floor, as the copse den's), reached by the learned escape. Nothing one-shot closes it.
- A **return portal** (`ReturnPortal`) at the left of the room, as D205 and [#872](https://github.com/jlogicgames/edgard_in_kimeria/issues/872), but after **10 deaths in a row in the stay**
  (a property of the den, `returnAfterDeaths`, read by `SideRoomReturn`; the caves keep 15). The count is per stay and never saved; leaving by any portal, Restart Level and a new
  visit clear it. Both portals lead to the floor behind the pit. The pause menu's Restart Level always works.
- The den's coins: **none** (the page is the treasure, one a den). Coins and pages follow D227's "one treasure a cave".

## The crowd (hell den, D260, D277, D300)

The sizes are starting values, set by the sweep; the aim is about 12 % for the learned escape (D277's band, 9 to 15 %), measured as `ForestCopseDenTest` measures
its den, with the imprecise-hand figures reported beside it. The hero has nothing to fight with here that he did not bring.

| | `forest-3` den (`forest-teeth-den`) | `forest-4` den (`forest-midges-den`) |
| --- | --- | --- |
| Width | 1280 px (D261) | 1280 px (D261) |
| Wolves | 5, each with its drawn tell and fixed answers (D158, D165) | 8 |
| Bats | 12, half threatening (D300) | 16, half threatening |
| Mosquito swarms | 12, half threatening | 16, half threatening |
| Falling stones | 24, no two lips touching, at most three in a row, 17 px or more to stand in after a row (`DenFallingStonesTest`) | 24 |
| Other | thorn roots and beetles as the copse den's | thorn roots, beetles and the snail's gob |
| Treasure | page 7 (below) | page 8 (below) |

Rules that hold: a wolf leaps steps of 16 px and gaps of 48 px only, checked at load, and never strikes across one; a wolf bayed from a perch bites
a hero who comes down, never one who stays (D165); the longer-warnings assist turns the wolf's answers off. Passages are 48 px or more (D167). Falling stones act
from where they are drawn (D194). Half the bats and swarms never come where his head can be (D300). No monster or stone wakes within 96 px of the landing ledge.
A den is exempt from D72 and D105 by `Side of` (D205); the pit is not, and its pocket is above.

## The pit's look (D71, `kimeria-art-direction`)

The pit must be seen before it is jumped, differ from the ordinary pits, and not make them look safe. Three candidates, for the author to choose or mix; the art is
drawn by hand and checked at every join with the moon at the upper right:

1. **Roots and bone.** Both walls fringed with bare root ends, a few pale bones at the bottom in the shadow. Reads as a lair.
2. **Gnawed rim.** The lip of the pit is scraped and torn on both sides, with claw marks down the wall, and a dim warm glow from the bottom. Reads as a path used by something.
3. **Eyes.** Two pairs of pale glints low in the dark, still, always drawn (not a blink), so it is a cue at rest and no trap that acts.

The ordinary pits are unchanged and stay black and bare, so a pit without the cue is still a death.

## Pages (amends D199)

D199 said a page only deepens the opening. The two new pages restore sentences that the opening lost when D186 cut twelve leaves to four ("Left out of
the book": "no king and no prince", the fields, woods and towns, the formula "a tale is soon told"). Their wording was approved by the author in D133 and exists in
all five catalogs in the history of `en.json` before #772; the new pages are cut from those leaves, so **no new fact enters the story.** The English is for the author's approval;
then the five catalogs follow (`kimeria-game-text`), taken from the old leaves' uk, pl, de and be wording and read by the author, who is the native reader.

| Page | Den | Place in the tale | EN text (draft) | Fact it keeps |
| --- | --- | --- | --- | --- |
| 7 | `forest-3` den | after page 4 (the curse) | "Darkness swallowed the land, its fields, its woods and its towns, and the kingdom slept on beneath it." | What the curse did to the land |
| 8 | `forest-4` den | after page 5 (Edgard hears) | "He was no king and no prince, only a man with a sword and a road under his feet. A tale is soon told, but a deed is not soon done." | Who Edgard is; the healer's formula |

Both are under the limit of 300 EN characters (TEXT_STYLE.md, section 3).

**Place in the book.** The pages keep the order of the tale, so the leaves read: opening, opening, 1 and 2, 3 and 4, **7 and 5, 8 and 6**, then the chapters (the healer's pieces joined them later; the order now: D337).
The two new pages take **new bits** at the end of the mask (the saved bits of pages 1 to 6 and of the chapters keep their meaning, so no saved game is misread) and the book places
them by a table of leaf positions, not by bit order (`TaleSpreads.leafOfPage`). The leaf count `n / N` grows by two; D215 and D200 are amended in
their layout line. The pages are names of the tale, not of the order they are found in; a torn leaf is still the page's own place. `ForestPagesOnceTest` is extended to pages 7 and 8, `TaleReaderTest` and
`KimeriaGameTaleTest` to the book's new length; no threshold or tolerance changes.

**Where the pages lie.** In the den, on a ledge the escape passes, in view from the portal's side, never one a hero must stop under a stone to take: a den's page follows its cave's own rule and is kept when carried out through the portal (D205); a page lost with the room when the hero dies is the usual D26 rollback. Not on the landing ledge.

## What is built, in order, after the approval

1. The decision D306 and the cards, with the docs of the issue's last box.
2. The pit art and its row in `TRAPS.md`; `DenPit` in `Spawner.TYPES` with its load check (a den pit has a den, a landing ledge and an open shaft over it), the `TrapCatalogTest` row.
3. The two cave rocks typed in `ROOMS` of `tools/cave_rooms.py`, the two den maps and their lines nowhere in a level list (a cave gets none; the `DenPit` names it).
4. The drop in `KimeriaGame`, `Level` and `SideRoomReturn` (the fall's speed carried over, the retry from the top, the 10 deaths as a property of the den).
5. The two pages: the catalogs, `Msg`, `TaleSpreads`, the book's length, the saved mask.
6. Tests: `RoomCardsTest`, a route test and the escape sweep for each den, `DenDropTest`, `BlindRunnerTest` and the jump gates for the two rooms the pits are in, `AllocationBudgetTest`,
   `check_tiled_links.py`, `validateParallax`, `validateContrast`, `validateTextStyle`. Then a look in the running game, desktop and web.

## What the build changed (2026-12-18)

- **Falling stones:** 6 in `forest-teeth-den` and 19 in `forest-midges-den`, not 24: denser rows broke the spacing of the lips and the rules that a hero who lands stands short of the exit.
- **Other monsters:** no beetles in either den, no thorn roots in `forest-teeth-den` (one in `forest-midges-den`, on its exit plateau), no snail's gob in `forest-midges-den`; the crowd is wolves, bats and swarms (5 wolves, 12 bats, 12 swarms; 8 wolves, 16 bats, 16 swarms).
- **Exit:** the far portal of `forest-teeth-den` stands on a second platform (y 128 to 176, two jumps of 64 px) outside the wolves' band, not on the floor; the page lies on the first climbing platform.
- **`DenPit` is no `Spawner.TYPES` entry:** it and `DenReturn` are `RoomLayout` markers on the `Rooms` layer, checked at load by `RoomLayout` and `RoomChecks`; the pit never acts.
- **The pit's card:** consequence (D93) "intentionally none" (the drop passes `ripple=false`; there is nothing to sound at the hero's own fall); first meeting "none required" and no pocket test was written (the card measures the 96 px by the map).
- **Look:** the pit is "roots and bone" (candidate 1), approved by the author; the den is a burrow of packed earth with its own tiles (gids 141 to 158), not a stone cave.
- **The healer** tells of the den pits (`HEALER_TALE_DEN`, once on entering `forest-teeth`), without a word on the page: not in the plan.
- **Pages:** registry entries 11 and 12 (bits 11 and 12), the book had 9 spreads and 18 leaves (`n / 18`; 17 and 34 since [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215)), `TaleSpreads.BOOK_ORDER` places them; `ChildMarks.KNIGHT_INSET` 27.
- **Host rooms:** `forest-teeth`'s last pit is x 1200-1248 and 48 px (was x 1216-1256, 40 px), the floor behind it starts at 1248; the floors just before it moved 16 px left (the floor from x 912 now ends at 1056, then 1096-1128 and 1168-1200; the floors before x 864 did not move; the YellowMob at x 1000) and the tree beside the pit (trunk 1256, crown 1184) did not, so it stands on the floor behind the pit; its foreground `rise-fern` is at x 1684; `forest-midges`' pit moved to x 1056-1104, its leg hold to x 1246 and its exit right, with one new swarm over the jaws.
- **Playtest fixes, as built:** `forest-teeth-den`'s ledge spans x 16-176 with the return portal on it (x 24-32, y 160-208), no pocket under it; gates `DenLandingReachTest` and `tools/check_tiled_links.py` `den_landing_problems`; rule B of `tools/parallax_mock.py` protects a den's `DenPit` (pit and 16 px lips, down to the room's edge) and `DenReturn` (a 48 px box), so the `rise-reeds` of `forest-midges` moved to x 1680 and 1648; `HEALER_TALE_DEN` in Ukrainian has no em dash (the baked font lacks it) and the Belarusian one says "Эдгардзе".
- **Measured:** `forest-teeth-den` 13 of 121 starts, 10.7 % (the test pins 11 to 15 of 121 starts, 9.1 to 12.4 %); `forest-midges-den` 12.85 %; both inside D277's band.
- **Tests that moved only in a count:** `RoomTest`, `CaveSideRoomTest` (17 to 19), `FallingTrapsTest`, `ForestCopseTest` (decoys 5 to 6), `LevelFindsTest`, `StandingPlacesTest`, `RoomCardsTest` (84 to 86); no tolerance changed.
- **Amends also:** D296 (the den wears an earthen lip, not the bare stone's) and D209's ceiling (the shaft); the burrow is in [ART_DIRECTION.md](ART_DIRECTION.md#den-burrows-995-the-authors-decision-of-2026-12-18).
- **Continue from inside a den** puts the hero on the floor behind the pit (the D205 `startAtDecoy` rule), harmless.
- **Review fixes, as built:** `DenPitView` clips each half of the picture to the floor top of its own side (`forest-midges`: 320 left, 336 right); a lethal touch in the same frame beats the drop (no fall follows a hit); the root falls of `den.grid` were retyped at their real size and its `band-*` rows are flat colour; the roots of `den-pit.png` meet the walls at columns 0 and 47; the German `LORE_PAGE_8` stays "kein König, kein Prinz, nur ein Mann mit Schwert und Weg unter den Füßen", because the fuller wording overflowed its page (300 characters) in `LocalizationLayoutTest`.
