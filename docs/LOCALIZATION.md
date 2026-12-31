# Translation catalogs and bitmap fonts

The same `assets/localization/*.json` files ship in desktop packages and the TeaVM
browser build. Existing messages can be translated without changing Java source.
`Msg` is the typed, stable key list; its enum names are the JSON keys.

| Catalog | Language | Persisted enum name |
| --- | --- | --- |
| `en.json` | English | `ENGLISH` |
| `uk.json` | Українська | `UKRAINIAN` |
| `pl.json` | Polski | `POLISH` |
| `de.json` | Deutsch | `GERMAN` |
| `be.json` | Беларуская | `BELARUSIAN` |

Language changes take effect immediately through existing menu label suppliers.
The saved preference continues to contain the enum name; old English/Ukrainian
preferences remain valid. First launch and an invalid preference use English,
independently of the system locale. Changing language does not rewrite run saves.

## Text style

Wording rules (tale voice for narration and the healer, plain imperative for hints, labels), length
budgets and the glossary of fixed names per language are in [TEXT_STYLE.md](TEXT_STYLE.md) (D74).
`python3 tools/check_text_style.py` (`./gradlew validateTextStyle`, part of `:core:check`) enforces them;
[TEXT_AUDIT.md](TEXT_AUDIT.md) lists where and when every string appears.

## Edit a translation

1. Edit the appropriate JSON file as UTF-8, with a flat object of string values.
   Keep keys unchanged and unique; use standard JSON, without comments or trailing
   commas. Use `\n` for a line break and `\n\n` between paragraphs. Quotes and
   backslashes in text need JSON escaping. Preserve intentional paragraphs.
2. Preserve named placeholders such as `{count}` (no current string has one). You may reorder them. Their names and occurrence
   counts must match English. Braces are reserved for placeholders. The call site passes named values through
   `Msg.<KEY>.format(language, "count", "3")`.
3. Run the checks below. Regenerate the fonts if the new text requires new glyphs.
4. Inspect the actual game in the changed language, including both control layouts
   and help with a controller connected. In `runDev`, F7 forces catalogs to reload.

```sh
python3 tools/check_text_style.py
./gradlew validateLocalization
./gradlew :lwjgl3:bakeFonts
./gradlew :core:test
./gradlew buildDesktop buildWeb
```

`validateLocalization` rejects missing/unknown/duplicate keys, blank values,
malformed JSON, placeholder mismatches, invalid text characters and missing font
glyphs. Errors identify language/key (and JSON line/column for syntax errors).
Resource-level errors identify the resource rather than inventing a key.
The same strict reader is used by the game, validator and baker. Duplicate keys
are detected before map insertion, so they cannot silently overwrite a value.

Desktop JAR/native packaging and the web release-build task depend on this gate,
including the existing GitHub Actions workflows. It never regenerates tracked
fonts silently during a release build: run `bakeFonts` explicitly and review the
changed `.fnt` and `.png` files. Core tests additionally check failure cases,
runtime fallback, settings/menu integration and actual baked font layout metrics.

At runtime a missing/blank translation falls back to the English value. An
unreadable or malformed language catalog falls back as a whole. Diagnostics are
reported once per missing language/key. If English itself is unavailable, the
last-resort visible marker is `[KEY]`; release validation prevents shipping this
state. A language change selects an already loaded catalog, without disk IO in
the render loop.

## Message context

| Keys | Meaning to preserve |
| --- | --- |
| `TALE_SO_FAR` | The pause menu's item that opens the book of the spreads the run has been told (#775, [D191](DECISIONS.md#d191-the-pause-menu-keeps-the-tale-so-far-775-2026-12-04-amends-d133-d186)). A Label of three words at most with the glossary's tale word ("Tale so far", "Казка дотепер", "Dotychczasowa opowieść", "Bisherige Geschichte", "Казка дагэтуль"); it is a row of the pause page, and with the "new" mark after it it must stay on the right leaf in every language (`LocalizationLayoutTest`). The reader has no other string. |
| `CONTINUE` / `RESUME` | Load the saved level / unpause the current game. Keep the distinction. |
| `NEW_GAME_CONFIRMATION` | Starting over replaces the saved run; Cancel preserves it. |
| `HEALER`, `HEALER_*` | The healer is an old man, the recurring narrator/guide. Preserve the agreed story; do not introduce quests or places. |
| `CHAPTER_FOREST_LEAF_1`, `CHAPTER_FOREST_LEAF_2` | The book's chapter spread about the forest guardian, shown on entering `forest-1-tree` ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293); [D192](DECISIONS.md#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41), [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776)). One key per leaf of the book (two, one paragraph each, at the story's 24 px), the narrator's voice, no healer; no new lore. |
| `CHAPTER_WOLVES_LEAF_1`, `CHAPTER_WOLVES_LEAF_2`, `CHAPTER_OWLS_LEAF_1`, `CHAPTER_OWLS_LEAF_2` | The book's spreads about the wolves and the magpie (on entering `forest-swing`) and about the owls before the guardian (on entering `forest-wolfrun`), [D293](DECISIONS.md#d293-every-silent-seam-of-the-forest-has-a-spread-2026-12-16-amends-d192). Same form as the `CHAPTER_FOREST_LEAF_*` row. |
| `MAP_TITLE`, `MAP_FOREST`, `MAP_SWAMP`, `MAP_STEPPE`, `MAP_FORTRESS` | The map of Kimeria ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)): the kingdom's name as its title (24 px) and the four lands' names (12 px). Labels, one word each; each must fit the empty place the painting leaves and keep clear of the road in five languages (`WorldMapTest`). |
| `LORE_PAGE_1` to `LORE_PAGE_8` | The eight lore pages (7 and 8 added by [D306](DECISIONS.md#d306-the-wolf-dens-a-pit-you-fall-into-a-burrow-of-hell-two-new-pages-995-2026-12-18-amends-d205-d209-d296-d199-d200-d215-d188-d261), found in the wolf dens, restored from the opening's old leaves) found on ledges of two forest rooms, in four caves and in the two wolf dens, and read as spreads of "The tale so far" ([D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132), [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777); the rooms and the facts each page keeps are in [STORY.md](STORY.md), "Lore pages"). One key per page, one paragraph each, the healer's tale voice in the past tense (the book's, as `INTRO_LEAF_*`), at the story's 24 px, EN well under the 300 character limit; the sentences restate facts of the opening, no new lore, with two exceptions: page 1 goes a little beyond it (the roof and the fire), and page 4 also tells the broken tablet ([D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)). |
| `INTRO_LEAF_1` to `INTRO_LEAF_4` | The healer tells the opening as a tale ([D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24), cut to two spreads by [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)): Rufardus, L'Kardina's curse, Edgard's departure, the meeting with the healer. One key per leaf of the book (four, one paragraph each, at the story's 24 px); the three gifts are told in the healer's pieces; no ingredient tutorial here. |
| `MENU_HINT`, `MENU_HINT_GAMEPAD` | The one-line key list at the foot of the menus and the pause menu: each control, then what it does. `MENU_HINT` names keys only and never a pad's button ([#1216](https://github.com/jlogicgames/edgard_in_kimeria/issues/1216)); `MENU_HINT_GAMEPAD` is shown on any device while a pad is connected and names the pad only ([#929](https://github.com/jlogicgames/edgard_in_kimeria/issues/929)): the left stick or D-pad (the words of `STICK` and `PAD_DPAD`), A and B. A and B stay untranslated. |
| `MENU_HINT_FULLSCREEN`, `MENU_HINT_GAMEPAD_FULLSCREEN` | The same two lines in the full screen of a browser that gave the game its Esc (web build in Chrome and Edge, [D335](DECISIONS.md#d335-one-esc-in-a-browsers-full-screen-1250-2026-12-30-amends-d53)), with one more item at the end: holding Esc leaves full screen. Keep the first part the same as in the plain line, and all of it at most 546 px wide, clear of the book's bookmark; uk, pl, de and be name the window or the end of full screen shortly for that. |
| `ENDING_STORY` | The implemented test campaign's ending, not a new story branch. Told by the healer (#372): four paragraphs in every language (#903: the first two are the road, one leaf each), the third one (and only it) brings back the sun and the light, the fourth is the closing line in capitals (THE END, КІНЕЦЬ, KONIEC, ENDE, КАНЕЦ), which stands alone at the top of the last page (#904): one line at 24 px in 224 px. Keep this structure: the ending page lights the arms with the light paragraph (#416). |
| `HEALER_READY`, `HEALER_PAID`, `PAID` | Ready to brew / payment completed and elixir already drunk. Physical sword damage is threefold against this boss only (D317; fivefold before, tenfold before #874); magical fireballs always remove 2 energy. The spoken lines say this in the tale voice (#371): the sword strikes the guardian "three times harder", the healer's fire "burns no hotter"; translate with the glossary forms and no register word. #538 (D134) reworded every pre-boss, checklist and victory line ("my price" for the pay, "where this forest begins" for the entrance, the victory scene's "old wood" and "your tale"); Edgard calls the healer "old man" (uk/be "старче/старэча", pl "starcze", de "alter Mann") in `EDGARD_REPLY` and `EDGARD_DARKNESS`. |
| `HEALER_RETURN`, `HEALER_FIGHT` | Return for missing pickups / go on to face the forest guardian, with no return once the fight starts. |
| `ABOUT_GAME_STORY`, `ABOUT_GAME_PLAY`, `ABOUT_GAME_MORE` | The store-style description on the About page (D135): what it is, who Edgard is, what you do, and that lost pages found in the forest tell more of the world ([#821](https://github.com/jlogicgames/edgard_in_kimeria/issues/821)). Plain voice; these three may name Edgard, Kimeria and L'Kardina. About is one page since [#901](https://github.com/jlogicgames/edgard_in_kimeria/issues/901): story, play, `ABOUT_RULES`, more, and the `Back` button. |
| `RIGHT_HAND`, `LEFT_HAND`, `MOVE`, `JUMP`, `PAUSE`, `PICK_UP_USE`, `THROW_FIREBALL`, `KEY_LEFT`, `KEY_RIGHT`, `KEY_UP`, `KEY_DOWN`, `PAD_DPAD`, `STICK_HINT` | The Options > Controls table (D135). Row labels reuse the HUD words (Sword, Fireball, Pick up, Put down, Climb); `PICK_UP_USE` is "Pick up / use". Key names such as A, D, J, K, L, Z, X, C, Esc and Start identify physical controls and stay untranslated; `KEY_*` and `PAD_DPAD` are the translated words beside them. Cells wrap at 154 px in at most two lines (`ControlsViewTest`). |
| `HINT_*` (all zone messages) | **Size (D49, #249):** zone messages are drawn in the 24 px font (D185), 400 px wide, at most two lines in every language (`LocalizationLayoutTest` counts wrapped lines); the label above the hero is 12 px (D185), 200 px wide (D50 reverted D49's 39/20 px; `HINT_TRAP_PLATFORM` was reworded by D323 and fits two lines). |
| `HINT_TUTORIAL_WALK` | Map-authored `Hint` zone message in `forest-0` room 0, shown at the zone with the existing hint fade/slide; avoid device-specific key names. |
| `HINT_TUTORIAL_WALK_TOUCH` | The touch variant of `HINT_TUTORIAL_WALK` (D139, #496): the zone's `touchMessage`, said instead of it while `TouchControls.touchGuided()` is true (a touch device whose hero no keyboard or gamepad has moved). The one zone message that names a control: the on-screen stick (glossary `STICK`: Stick, Drążek, Стік, Стык). |
| `HINT_LEVER_TORCH`, `HINT_LEVER_EXIT` | Lever lesson hints in `forest-0-lever` (#186): lever and platform (state-independent; the keys keep their torch-era names, D127) / the one exit line, "Head for the exit ahead" (D97, D323), true whether or not the lever was used. No key names (the controls zone supplies the live Up label); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_LEVER_BOTH` | Lever hint in `forest-1-lever` (#554, D131): one lever moves both the ladder and the platform, true in every state of the room (D33, D48; D97 lever form, the same verb "move" in every language; "platform" is the glossary word for the lever-driven moving platform). A message-only zone over the whole room, so no key names; at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_PORTAL_LEVER` | Lever hint in `forest-gate` (#852, D206): the exit portal is not drawn until the lever opens it, so the one hint of forest-2 says so (D97 lever form with the verb "open", "portal" is the glossary word for the exit). A zone over the right 152 px of the room, no key names; at most two lines at the 400 px zone-message width, checked in `LocalizationLayoutTest`. EN "Use the lever to open the portal" (32 characters). |
| `HINT_LADDER_LEVER`, `HINT_LADDER_CLIMB`, `HINT_LADDER_EXIT` | Ladder lesson hints in `forest-0-ladder` (#196): use the lever to lower *or raise* the ladder / climb it when it is down / head for the exit ahead (D97 formula). Position-only zones, so each text is true with the ladder up or down. No key names (the controls zone supplies the live `W: Turn on - Lever` and `W: Climb` labels); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_WALL_LEVER`, `HINT_WALL_PASS` | Wall lesson hints in `forest-0-wall` (#197): use the lever to raise *or lower* the wall / walk under the wall once it is raised. Position-only zones, so each text is true with the wall up or down. No key names (the controls zone supplies the live Up label); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_PLATFORM_LEVER`, `HINT_PLATFORM_RIDE` | Platform lesson hints in `forest-0-platform` (#198): the exit is up high, so use the lever to start the platform (D323: why this room needs the lever, not the words of the first room again) / jump on it and ride up to the exit. Position-only zones: the reason and the way are true with the platform running or stopped, and the live label at the lever says which way it turns. No key names (the controls zone supplies the live Up label); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_STONE_THROW`, `HINT_STONE_EXIT`, `HINT_STONE_ACROSS` | Stone lesson hints in `forest-0-stone` (#199): pick up the stone and carry it to the platform (up to the stone) / step onto the platform and throw the stone at the lever (from behind the stump to the far lip; the throw reaches the lever only from the platform, D331) / head for the exit ahead (far side). Position-only zones: the text follows the place, not the state, so the throw text describes the first throw and stays up during the ride. No key names (the controls zone supplies the live `W: Pick up - Stone` and the put-down/throw reminder, which stands over the hero while he carries the stone, as the key prompt "L: Throw" does, D333); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_TRAP_PLATFORM`, `HINT_TRAP_STUMP` | Traps lesson hints in `forest-0-traps` (#200): this log falls soon after you step on it, cross quickly (D97: the cue, then what to do; D323: it is drawn as a log, and "land" read as the platform's own landing) / a touched stump smokes then explodes, so jump it or run clear (D47: `HINT_TRAP_BOMB` was renamed when the exploding stump replaced the glass-bottle bomb). Position-only zones that butt together (D40), each true wherever it shows. No key names (no controls zone in this room); at most two lines at the 400 px zone-message width in the 24 px font (D50, D185), checked in `LocalizationLayoutTest`. |
| `HINT_LADDER_ROOT`, `HINT_WALL_BRANCH`, `HINT_PLATFORM_STONE`, `HINT_STONE_STUMP` | One trap hint per middle tutorial room (#235, D48): thorns rise when you come near, jump over them / a cracked branch falls just after you pass, keep moving / the cracked stone above will fall, step out of its shadow (D323: the stone overhead is seen before the shadow is) / this stump explodes when touched, throw a stone or jump it (the stone room introduces lighting it from afar; D97 formula). Position-only zones that butt against the room's lever hint (true in every state; the trap hint comes first in the ladder, wall and platform rooms and lasts past the trap's column); no key names; at most two lines at 200 px, checked in `LocalizationLayoutTest`. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)); `HINT_PLATFORM_STONE` was reworded after that, and its new texts were accepted by the author on 2026-12-28 ([#1219](https://github.com/jlogicgames/edgard_in_kimeria/issues/1219)). |
| `HEALER_TALE_FAIRY`, `HEALER_TALE_WITCH`, `HEALER_TALE_FIREGIFT` | The healer's start tale (#220, D41), cut by #773 into three short pieces told in play, not three screens before forest-0: the fairy piece at the start of forest-0, the witch piece on entering `forest-1-traps` and the fire piece on entering `forest-1-route`. Each is one healer line of at most two pages (a blank line is a page break, D217), each page at most eight lines of the book's right leaf (`HealerDialogueTest`). `HEALER_TALE_FAIRY` (#338, D82) opens the tale with the formula "Listen, Edgard" and gives the fairy who lights what Edgard reaches for (one fairy, singular everywhere, no control or mechanic named), closed "Go on" (two pages, the English break added by [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215), wording unchanged); `HEALER_TALE_WITCH` warns that the witch has sown the wood with traps, named plainly (#796) and without a list of them (#868), "Keep quick feet", closed "Go on"; `HEALER_TALE_FIREGIFT` (#340) is the spark of the healer's own fire, the sparks found on the road are the same fire and it is not endless (first page), and the coins found are to be brought to him before the guardian, to be traded for more of his fire (second page, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), approved by the author on 2026-12-18: the early hint that gives the player a reason to look for coins; no number), with no closing formula (the thread line `HEALER_FIRST_DEATH` is told at the first death, not here). The road, the old handles, the boat of the air, the stone, the thread and Edgard's two hurried answers were cut by #773 (their keys are gone). Speaker by key prefix; measured against the baked font and the D78 text box by `HealerDialogueTest`. The de, pl, uk and be texts: drafted for #773 on 2026-12-04, the author's native-speaker reading is tracked in #773. |
| `HEALER_TALE_DEN` | The fourth short healer piece (#995), told once per run on entering `forest-teeth`: some pits are no graves, a wolf den waits below, "Leap in", closed "Go on". It names no page and no treasure. "Pit" is plain speech; each language keeps its glossary forms and avoids the control word for the jump (tale voice, T2). | Added with the den pits. |
| `HEALER_TALE_TABLET` | The fifth short healer piece ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)), told once per run on entering `forest-flight`: the witch broke the healer's tablet in four and hid the pieces, the guardian keeps one, "Take it from him", closed "Go on". Two pages. One word for the thing in each language: uk скрижаль (piece: частина), be скрыжаль (частка), pl tablica (część), de Tafel (Stück); the same words in `HEALER_VICTORY` and `LORE_PAGE_4`. The English was shortened from the first approval to fit the 8-line dialogue page; the author approved the shortened texts. |
| `HEALER_GUIDE` | The last line of the victory scene and the healer's parting words before the Swamp ([D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308)), two pages in every language: he stays the guide and the second piece lies in the Swamp; then how the bog behaves, in the tale's voice (the ground is "greedy", tread "as on thin ice"), with no control named. To keep eight lines, the de version says "do not look back" for "do not stop to look back" and "your guide" without "in it". All five texts approved by the author, 2026-12-31. |
| `FIFTH_DEATH` | What the child writes in red beside the drawing of Edgard lying dead, on the fifth death in a room (#904, D217, #992, D276): a child's cry at the book, not the healer's voice. One line at 24 px in the 236 px column. The en and uk words are the author's (#904); the pl, de and be ones were accepted by the author, a native speaker of the three, on 2026-12-10 (#904). |
| `LIBRARY_CARD` | The name printed on the library card in the back cover (#904, D217), in capitals: the library of Kimeria. At most three lines at 12 px in 96 px. The author chose the English wording on 2026-12-10, with the de, pl and be forms shown beside it; uk is from #904. |
| `HEALER_FIRST_DEATH` | The healer's one line after Edgard's first death in a run (#341, D81), and since #773 the only place the tale tells the silver thread: the healer tied it about Edgard's wrist and holds the other end, the night swallowed Edgard, he drew it, and Edgard rises again at the path's edge, "Go on" (the formula of `HEALER_GUIDE`). Three of the text box's four lines in every language. Glossary form of "silver thread"; no em dashes, no new glyphs. The de, pl, uk and be texts: the earlier two-line version was accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)); the #773 rewrite was drafted on 2026-12-04 and its reading is tracked in #773. |
| `HEALER_TALE_THREAD_BOSS` | The healer's line in the first pre-boss meeting of a player who has not died (#773, D188, author-approved 2026-12-04), right after Edgard's reply: he offers to tie a silver thread about Edgard's wrist and hold the other end, and says what it will do if the night swallows him (the same image as `HEALER_FIRST_DEATH`, in the future tense; no "Go on", the meeting continues). Three of the text box's four lines in every language (402 px); glossary form of "silver thread" and "healer"; no em dashes, no new glyphs. The de, pl, uk and be texts were written 2026-12-04 in the register of `HEALER_FIRST_DEATH`; the author, a native speaker of uk, pl, de and be, reads them (#773). |
| `HEALER_RETRY_WEAK`, `HEALER_RETRY_GATHER` | The healer's two lines when he offers to send Edgard back after repeated deaths in the boss fight without the elixir (#763, D183): the guardian is strong and Edgard weak, the elixir will even the scales (the healer's first word is Edgard's name, as in `HEALER_FIRST_DEATH`); go back and gather what is missing, he will brew it, the forest will lie as Edgard first found it. Tale voice, the glossary forms of "guardian" and "elixir"; EN approved by the author, 2026-12-02; no new glyphs. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). |
| `HEALER_FIREBALLS`, `HEALER_BUY_FIREBALLS` | The healer's offer of a fourth fireball for the boss fight (D304, #1118): one spoken line in the tale voice with no number (the healer's "fire" is the fireball, as in `HEALER_READY`, and the label says "fire" too: the glossary's word, "fireballs" is on its avoid list), and the choice label, which the view completes with a colon and the price (`HealerDialogueView.choiceText`). Each fits its leaf and row in the five languages (`HealerDialogueTest`, `LocalizationLayoutTest`; the label's longest form, with a price, is measured). Choice labels stand outside the tale voice. The English was approved by the author on 2026-12-18 (the line counts the price on the fingers of one hand, no digit; it stands on two pages, D217); the other four follow it as drafts for the author's native reading with the PR. |
| `HEALER_RETRY_GO_BACK`, `HEALER_RETRY_FIGHT_ON` | The two choices of that offer: gather again in the forest, or stay in the fight (#763, D183). Labels like `HEALER_RETURN` and `HEALER_FIGHT`, outside the tale voice; each fits its row on the book's right leaf (`LocalizationLayoutTest`). |
| `HEALER_TALE_PRAISE`, `EDGARD_TALE_READY`, `HEALER_TALE_HEROES`, `HEALER_TALE_BLESSING` | The farewell at the end of forest-0 (#220, D41): praise, Edgard's "The kingdom still waits, healer. Am I ready for the road, then?" (#370; reworded by #773 when "Forgive my haste" lost the line it answered; the uk, pl, de and be forms of the new opening: author-approved 2026-12-04), and a parting blessing closed by the formula "Go on" (per-language forms in TEXT_STYLE.md section 2). Same rules; no em dashes, no new glyphs. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). `HEALER_TALE_BLESSING` is two pages; English got the break with [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215), wording unchanged. |
| `FIREBALL_STOCK_FULL` | Local full-ammunition status at a world pickup, in every room; existing hint fade/slide. |
| `ATTACK`, `INTERACT`, `PICK_UP`, `PUT_DOWN`, `THROW`, `FIREBALL`, `NO_AMMO`, `PLACE_BLOCKED` | Compact action labels (the touch Action and Ranged buttons show pictograms, not these words, since D138; the words are the hover labels above the hero and the Controls screen; on touch the hover label drops its stick or button prefix). Up selects the nearest pickup or mechanism; Down only places a held item. Ranged means object throw or consumable fireball. The Controls screen (D135) and all five catalogs describe the same bindings. |
| `CLIMB`, `CLIMB_DOWN` | Ladder hint verbs inside a map `controls` hint zone (D33), shown after the Up/Down input: take hold and climb up, or step onto a ladder from its top edge. |
| `ABOUT_RULES` | The rules paragraph of the one About page (#901): retry from the room, provisional pickup rollback and retained secured pickups, one jump per press, one carried object (the sword stays usable, a throw costs no fireball), longer warnings under Accessibility. Whole page: four paragraphs, at most 188 px of text in the 580 px column (`LocalizationLayoutTest`). |
| `AUDIO` | The Options entry and title of the Audio screen, which holds the Sound and Music levels ([D216](DECISIONS.md#d216-sound-and-music-have-their-own-audio-screen-2026-12-09-amends-d141-and-d214)). Label register (TEXT_STYLE.md): a noun, a pair with `VIDEO`; not the word of `SOUND_LABEL`, the first row on that screen. The author approved the English on 2026-12-09. |
| `SOUND_LABEL`, `MUSIC_LABEL` | The two audio levels on Options → Audio (D141, #494, D216, #969), shown as `<label>: 100%` down to `<label>: Off` (the existing `OFF`; the number needs no string): sound effects, and the menu and story tracks. Label register (TEXT_STYLE.md): a noun. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). |
| `VIDEO`, `VIDEO_COLOURS`, `VIDEO_CRT`, `VIDEO_TEXT_FILTER`, `PALETTE_*`, `TEXT_FILTER_*` | The Options entry and title of the Video screen and its rows ([#905](https://github.com/jlogicgames/edgard_in_kimeria/issues/905), [D214](DECISIONS.md#d214-cga-colors-and-a-crt-look-are-optional-video-modes-off-by-default-905-2026-12-09-details-d213)): which colours the picture is drawn in, the look of an old tube monitor, and how much of both the text takes. Rows read `<label>: <value>`; the values agree in gender with the label where the language needs it (the filter strengths with "filter"). `VIDEO_COLOURS` reads "Retro colors", since the list is no longer CGA only (a bare "Colors" was unclear to the author, 2026-12-09), and each value names its computer, the same in every language: `PALETTE_CGA_1` to `_3` the three four-colour CGA palettes, `PALETTE_16` the full CGA set, `PALETTE_ZX` the ZX Spectrum ([D321](DECISIONS.md#d321-a-zx-spectrum-palette-joins-the-video-modes-2026-12-28-amends-d214)). Off and On are `OFF` and `ON`. The author approved the English on 2026-12-09, "Retro colors" and its values on 2026-12-28. |
| `ASSIST` | The Options entry and the title of the accessibility menu (renamed from Assist, #533, D116); it holds the longer warnings, screen shake and instant text. Glossary row: TEXT_STYLE.md, section 4. |
| `LONGER_TRAP_WARNINGS` | The assist option extends the warnings of traps and monsters (D171), so the text names neither; it does not grant invulnerability. The key keeps its older name. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). |
| `INSTANT_TEXT` | The assist option that shows dialogue lines whole instead of letter by letter (#342); a setting on the Accessibility page, its value under its name (D217), checked in `LocalizationLayoutTest`. Label register (TEXT_STYLE.md): noun phrase, no hint text. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). |
| `SCREEN_SHAKE` | The assist option for camera shake (boss feedback and the lever-driven wall); a setting on the Accessibility page, its value under its name (D62, D217), checked in `LocalizationLayoutTest`. The de, pl, uk and be texts: accepted by the author, a native speaker of uk, pl, de and be, 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)). |

The #95 binding/target prompt keys include `STONE`, `TORCH`, `MECHANISM`,
`UP`, `DOWN`, `STICK`, `LEFT_STICK`, `RIGHT_STICK`, `DPAD_UP` and `DPAD_ACTION`.
See [directional controls](DIRECTIONAL_CONTROLS.md) for exact bindings and test scope.

## Approved texts of the Swamp, not in the catalogs yet

Approved by the author on 2026-12-31 ([D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308)). They enter the catalogs with the rooms of `swamp-1` that tell them ([#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)), because a key no code reads fails the text gate (T5). Counted from
the baked font, each fits the book's leaf (236 px, eight lines) in every language. Where they are told: [STORY.md](STORY.md#the-tale-goes-on-into-the-swamp-d340). The word for the vodyanoy in each language: [TEXT_STYLE.md, the glossary](TEXT_STYLE.md#4-glossary).

| Key | EN | UK | PL | DE | BE |
| --- | --- | --- | --- | --- | --- |
| `CHAPTER_SWAMP_LEAF_1` | Beyond the old wood the road sank into black water. A thin rain fell there, and the ground would not bear a man for long. | За старим лісом дорога пішла в чорну воду. Там сіявся дрібний дощ, і земля недовго тримала людину. | Za starym lasem droga zapadła się w czarną wodę. Siąpił tam drobny deszcz, a ziemia niedługo utrzymywała człowieka. | Hinter dem alten Wald versank der Weg in schwarzem Wasser. Dort fiel ein feiner Regen, und der Boden trug keinen Mann lange. | За старым лесам дарога сышла ў чорную ваду. Там сеяў дробны дождж, і зямля нядоўга трымала чалавека. |
| `CHAPTER_SWAMP_LEAF_2` | There the old vodyanoy was master. What sank in his water he kept, and he gave nothing back. | Там господарем був старий водяник. Що тонуло в його воді, те він лишав собі й нічого не віддавав. | Panem był tam stary wodnik. Co utonęło w jego wodzie, to zatrzymywał i niczego nie oddawał. | Dort war der alte Wassermann der Herr. Was in seinem Wasser versank, behielt er, und er gab nichts zurück. | Там гаспадаром быў стары вадзянік. Што танула ў яго вадзе, тое ён пакідаў сабе і нічога не аддаваў. |
| `LORE_PAGE_10` | The tablet told how to lift the curse. The witch feared that someone would read it, so she hid its pieces at the four ends of the land. | На скрижалі було сказано, як зняти прокляття. Відьма боялася, що хтось її прочитає, і сховала частини в чотирьох кінцях країни. | Tablica mówiła, jak zdjąć klątwę. Wiedźma bała się, że ktoś ją odczyta, więc ukryła części na czterech krańcach kraju. | Auf der Tafel stand, wie der Fluch zu lösen war. Die Hexe fürchtete, jemand könnte sie lesen, und verbarg die Stücke an den vier Enden des Landes. | На скрыжалі было сказана, як зняць праклён. Ведзьма баялася, што яе прачытаюць, і схавала часткі ў чатырох канцах краіны. |
| `LORE_PAGE_9` | Every coin of Kimeria bore a golden sun. When the sun in the sky went out, only the coins remembered it. | На кожній монеті Кімерії було золоте сонце. Коли сонце в небі згасло, його пам'ятали лише монети. | Na każdej monecie Kimerii widniało złote słońce. Gdy słońce na niebie zgasło, pamiętały o nim tylko monety. | Jede Münze Kimerias trug eine goldene Sonne. Als die Sonne am Himmel erlosch, erinnerten sich nur die Münzen an sie. | На кожнай манеце Кімерыі было залатое сонца. Калі сонца ў небе згасла, яго памяталі толькі манеты. |

## Glyph coverage and uppercase

All localized rendering goes through `Assets.font(size)` and the one baked face,
**Liora Chip 10x12** (`KimeriaChip-12` and `KimeriaChip-24`, D185), including menu/body/hint fonts,
HUD, boss HUD and touch controls. FreeType is used only by offline tooling, never
by the shipped desktop or browser game.

`FontCharacters.required` derives a deterministic, deduplicated charset from all
catalog values, native language names and their uppercase forms. It also retains
ASCII for counters/controls/selection markers, the full Belarusian alphabet
(especially `ІіЎўЁё`) and all Polish/German special letters even if a current
translation happens not to use one. Intentional new static UI symbols must be
included here or expressed through a message catalog.

The bundled TTF has an uppercase **ẞ** glyph, but German uppercase text intentionally uses
**SS** (the catalogs' convention, unchanged by the font swap): `FontCharacters.uppercase("Straße")` gives `STRASSE`. Normal text retains
**ß**. Use that helper if introducing uppercase UI transformations; never call
locale-dependent uppercase directly on localized text. Literal `ẞ` in a catalog
is rejected by source-font coverage until a suitable glyph is supplied.

`LioraChip10x12_261101.ttf` covers the required Polish/German/Belarusian characters, and
draws the Cyrillic д, г, р as Cyrillic (D185). Quest Square and Nano Plus are gone
(Nano Plus lacked Belarusian `Ё`, `І`, `ў`, which is why D70 had refused it). The existing Y-up text rendering path is retained.

The gate checks the TTF's actual character map and every required glyph in each
shipped `.fnt`, not merely a replacement character returned by a renderer. It
loads the referenced PNG pages and checks page bounds and nontransparent ink for
each nonspace glyph. Missing, blank or unsupported glyphs fail the build with
language/key context. Glyph tests include uppercase forms.

## Add a key or language

For a new message, add its stable key to `Msg`, add every translation to all five
catalogs and use the typed API at the call site. A new key without translations
fails validation. Put new help/dialogue text through this path too.

A healer's or Edgard's line longer than one leaf of the book holds is cut into two pages by one blank line in its value (`\n\n`). A line that is a page of the book ([D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215)) takes one leaf for each of its pages, so it needs the same number of pages in every language (`LocalizationLayoutTest`).
Put it where a sentence or a clause ends, separately in each language; limits are in [TEXT_STYLE.md](TEXT_STYLE.md) and
`HealerDialogueTest` fails a page that does not fit.

For a new language, append an enum entry with its catalog code/native name to
`Language`, add a complete catalog, update the supported-language documentation
and regenerate fonts. Never rename existing enum values: they are persisted.
The selector cycles through `Language.values()`. The validator and baker discover
the new language through the same list. Check actual layouts as well as glyphs:
longer text may need UI changes even when every character exists.

See [validation evidence](LOCALIZATION_VALIDATION.md) for the scope of #85 checks.
