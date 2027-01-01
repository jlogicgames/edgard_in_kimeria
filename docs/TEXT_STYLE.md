# Text style: voices, limits and glossary for player-facing strings

**Status: accepted by the author, 2026-11-16, D74 ([#339](https://github.com/jlogicgames/edgard_in_kimeria/issues/339),
from the draft in [TEXT_AUDIT.md](TEXT_AUDIT.md#4-draft-style-system-not-approved)).** These rules bind every
new or changed string in `assets/localization/*.json`. Shipped strings that break them are listed in the
gate's allowlist (`tools/text_style.json`), each entry tied to the rewrite issue that removes it; see
[the audit](TEXT_AUDIT.md) for the findings.

Related: [STORY.md](STORY.md) (world facts and the healer's role), [LOCALIZATION.md](LOCALIZATION.md)
(catalog format, per-key context, fonts), [LOCALIZATION_VALIDATION.md](LOCALIZATION_VALIDATION.md)
(technical checks), D33/D49/D50 in [DECISIONS.md](DECISIONS.md) (hint sizes).

## 1. Three voices, never mixed in one string

| Voice | Keys | Rules |
| --- | --- | --- |
| **Tale** | `INTRO_LEAF_1` to `INTRO_LEAF_4`, `CHAPTER_FOREST_LEAF_1` and `_2`, `CHAPTER_WOLVES_LEAF_1` and `_2`, `CHAPTER_OWLS_LEAF_1` and `_2` (the book's chapters in the Forest, [D192](DECISIONS.md#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41), [D293](DECISIONS.md#d293-every-silent-seam-of-the-forest-has-a-spread-2026-12-16-amends-d192)), `LORE_PAGE_1` to `_8` (the lore pages, [D199](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132)), `ENDING_STORY`, every spoken `HEALER_*` / `EDGARD_*` line (not the buttons `HEALER_RETURN`, `HEALER_BREW`, `HEALER_BUY_FIREBALLS`, `HEALER_FIGHT`, `HEALER_RETRY_GO_BACK`, `HEALER_RETRY_FIGHT_ON`) | Story words only: no control, key, button or mechanic name and no game jargon (boss, retry, checkpoint, lives, damage, list, level, HUD). One exception, argued: **"trap"** may be used for the witch's hazards (`HEALER_TALE_WITCH`, [#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796), [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)): a tester read "gifts" as help, because the healer's fire and fairy are gifts too, and a warning that is not understood does not warn; the word is not new to the player, because the store text already says "trap" (`ABOUT_GAME_PLAY`; the hints describe each trap by its cue and never name the word), and it names a thing the witch lays, not a control or a game system. The gate does not enforce the limit: no register group lists "trap", so it would not flag the word in another tale; T1 only requires every translation of a string that says "trap" to carry its glossary form. Keeping the word to the witch's hazards is a review rule. Past tense for narration, present for speech. The healer addresses Edgard by name at the start of a scene. Numbers only where the tale itself counts ("ten times", "three gifts"). The healer speaks as himself; he never narrates the player's action as a system message ("You drink the elixir"). |
| **Plain** | `HINT_*` zone messages, `MENU_HINT`, `MENU_HINT_GAMEPAD`, their `_FULLSCREEN` forms, `ABOUT_*`, `ROTATE_HINT`, `NEW_GAME_CONFIRMATION` | Imperative or a short statement of what happens. One idea per string, at most two short sentences. No tale imagery and no character names (`ABOUT_GAME_*` may name Edgard, Kimeria and L'Kardina: the store description, D135). Zone messages name no key or button: the label above the hero supplies the live binding, and names walk, jump, throw and sword at first use (until the action is done and for at least 3 s, again after a retry, D284) ([D282](DECISIONS.md#d282-each-key-is-shown-once-at-its-first-use-979-2026-12-13-amends-d97-details-d100-d138-d139-d273), reusing the labels `MOVE`, `JUMP`, `THROW`, `ATTACK`); the one exception is `HINT_TUTORIAL_WALK_TOUCH`, the touch variant of the first room's walk message, which names the on-screen stick (D139, [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496): the playtest's complaint was that nothing on screen was called "stick"). Zone messages follow one formula (section 1.1, [D97](DECISIONS.md#d97-zone-messages-follow-one-formula-the-cue-then-what-to-do-373-2026-11-17)). |
| **Label** | Menu items, buttons, the label above the hero, HUD words | One to three words. Verb first for actions ("Pick up", "Put down"), a noun for targets ("Lever", "Torch"). One concept has one label everywhere (glossary below). |

### 1.1 The zone-message formula ([D97](DECISIONS.md#d97-zone-messages-follow-one-formula-the-cue-then-what-to-do-373-2026-11-17))

Every zone message ends with one imperative that says what to do. It may start with one short statement of what
the player sees and what follows. At most two sentences and 60 EN characters. Fixed forms:

| Kind | Form | Example |
| --- | --- | --- |
| Lever | "Use the lever to `<do X>` or `<undo it>`" ("Use" is the action label) | Use the lever to raise the wall or lower it. One exception (D323): `HINT_PLATFORM_LEVER` gives the reason first, "The exit is up high. Use the lever to start the platform" |
| Trap | "`<the cue>` `<what follows>`. `<how to get past>`", the cue named as [TRAPS.md](TRAPS.md) draws it | The cracked stone above will fall. Step out of its shadow |
| Exit | "Head for the exit ahead", one wording everywhere | Head for the exit ahead |
| Touch walk (the one exception, D139) | "Drag the stick right to find the way out": one imperative naming the on-screen stick, with its purpose; shown instead of the walk message while the touch tutorial guides the player | Drag the stick right to find the way out |

Present tense; no retry, lives or key words (but for the touch walk row above); no tale images; one verb per trap (the stump "explodes"). The length is
checked by T3; the shape is a review rule.

## 2. Tale craft

- **Formulae.** The healer opens a tale with a fixed opening and closes it with a blessing or a sending-off
  (EN: opening "Listen, Edgard", closing "Go on"). Each language uses its own traditional equivalent,
  fixed here when the rewrite settles it, not a word-for-word translation. Settled by the tutorial tales
  ([#370](https://github.com/jlogicgames/edgard_in_kimeria/issues/370)) and the first-death line (#341): opening UK
  "Слухай, Едгарде", PL "Słuchaj, Edgardzie", DE "Höre, Edgard", BE "Слухай, Эдгардзе"; closing UK "Рушай",
  PL "Ruszaj", DE "Geh weiter", BE "Рушай". The ending ([#372](https://github.com/jlogicgames/edgard_in_kimeria/issues/372))
  is the healer's tale too, and so is the opening ([D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24)): it opens "Hear my tale of Kimeria, and hear it to the end" (UK "Послухай мою казку про Кімерію, і дослухай її до кінця", PL "Posłuchaj mojej opowieści o Kimerii i wysłuchaj jej do końca", DE "Höre meine Geschichte von Kimeria, und höre sie bis zum Ende", BE "Паслухай маю казку пра Кімерыю і даслухай яе да канца"), begins the tale with the tradition's own "once upon a time" (UK "Жило-було колись", PL "Dawno, dawno temu", DE "Es war einmal", BE "Жыло-было калісьці") and closes "a tale is soon told, but a deed is not soon done" (UK "Швидко казка мовиться, та не швидко діло робиться", PL "Prędko się bajka opowiada, ale nie prędko się czyn dokonuje", DE "Schnell ist ein Märchen erzählt, doch nicht so schnell eine Tat getan", BE "Хутка казка кажацца, ды не хутка справа робіцца"). The ending ([#372](https://github.com/jlogicgames/edgard_in_kimeria/issues/372)) opens "Hear how my tale ends" and closes with the tale's own ending formula, EN "So ends my
  tale of Kimeria", UK "Тут і казці про Кімерію кінець", PL "I tak kończy się moja opowieść o Kimerii", DE "So endet meine
  Geschichte von Kimeria", BE "Тут і казцы пра Кімерыю канец", followed by the closing line (THE END) in capitals.
- **Three where it fits.** Three gifts, three warnings, three images in a list; the third is the
  strongest or breaks the pattern.
- **Show what the tale names.** A helper or magical object the tale names is visible in play, or the
  tale marks it as not yet met. Fairies ([#338](https://github.com/jlogicgames/edgard_in_kimeria/issues/338)),
  the fire ([#340](https://github.com/jlogicgames/edgard_in_kimeria/issues/340)) and the thread
  ([#341](https://github.com/jlogicgames/edgard_in_kimeria/issues/341)) follow this rule.
- **True in play.** Every mechanic the healer explains matches the game (STORY.md). An image that
  stands for a room's object names that object's kind (a stump is not a berry).
- **Propp as a checklist, not a template.** The function map in [TEXT_AUDIT.md](TEXT_AUDIT.md#2-the-story-against-propps-functions-and-roles)
  shows which functions a scene fills; a new scene names the function it adds.

## 3. Measurable limits

| Channel | Limit | Enforced by |
| --- | --- | --- |
| Zone message (`HINT_*`) | 24 px font, 560 px wide, at most two lines in every language (D50, D185, sizes in `ui.FontSizes`) | `LocalizationLayoutTest` |
| Zone message source | EN at most 60 characters and at most two sentences, leaving room for translations (German runs about 25 % longer); the formula of section 1.1 (D97) | `tools/check_text_style.py` (T3); the formula in review |
| Label above the hero | 12 px font (D185), 200 px wide (D50); each label at most three words | `LocalizationLayoutTest`; review |
| Dialogue line | 24 px font, 30 px a line (D217); the right leaf of the book, 236 px wide, at most eight lines a page and two pages a line. A page break is a blank line (`\n\n`) in the catalog value, where a sentence or a clause ends, chosen in each language. EN at most 160 characters a page (a line may have two, D217), one image or one instruction per line | `HealerDialogueTest`; review |
| Opening and ending | Per page (paged screens, [#336](https://github.com/jlogicgames/edgard_in_kimeria/issues/336)): at most three paragraphs, EN at most 300 characters. The opening's page is a leaf of the book ([D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24)): one or two paragraphs, EN at most 200 characters, 24 px font (the title's, D185), four leaves in two spreads ([D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41), [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772)), a 236 px column, text between 40 and 304 px from the screen top, in every language | `IntroPagesTest`; review |

## 4. Glossary

One form per concept per language. The machine-readable copy (stems, avoided forms) is
`tools/text_style.json`; the gate checks that every form below is listed here (T6) and that a concept named
in the English source is named in each translation (T1).

| Concept | EN | UK | PL | DE | BE | Avoid |
| --- | --- | --- | --- | --- | --- | --- |
| Hero | Edgard | Едгард | Edgard | Edgard | Эдгард | |
| Kingdom | Kimeria | Кімерія | Kimeria | Kimeria | Кімерыя | |
| Villain | L'Kardina | Л'Кардіна | L'Kardina | L'Kardina | Л'Кардына | the typographic ’ (catalogs use the ASCII apostrophe) |
| King | Rufardus the Wise | Руфардус Мудрий | Rufardus Mądry | Rufardus der Weise | Руфардус Мудры | |
| Donor | healer | знахар | znachor | Heiler | знахар | "old man" outside Edgard's speech |
| Witch (common noun) | witch | відьма | wiedźma | Hexe | ведзьма | pl "czarownica" |
| Boss in the tale, as a HUD label and on the healer's fight button | forest guardian | лісовий вартовий | strażnik lasu | Waldwächter | лясны вартавы | "boss" in spoken lines. As the HUD label the same name is capitalised in the catalogs ("Forest Guardian", "Лісовий вартовий", "Strażnik lasu", "Waldwächter", "Лясны вартавы"): playtest F30, [#542](https://github.com/jlogicgames/edgard_in_kimeria/issues/542). `HEALER_FIGHT` names it too ([#1184](https://github.com/jlogicgames/edgard_in_kimeria/issues/1184)) |
| Land on the map: the first ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)) | Forest | Ліс | Las | Wald | Лес | Not in `tools/text_style.json`; `MAP_FOREST`. The names of the four lands are approved by the author in all five languages, 2026-12-31 ([#1201](https://github.com/jlogicgames/edgard_in_kimeria/issues/1201)) |
| Land on the map: the second | Swamp | Болото | Bagna | Sumpf | Балота | `MAP_SWAMP` |
| Land on the map: the third | Steppe | Степ | Step | Steppe | Стэп | `MAP_STEPPE` |
| Land on the map: the fourth | Fortress | Фортеця | Twierdza | Festung | Крэпасць | `MAP_FORTRESS` |
| The Swamp's old master ([D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308)) | vodyanoy | водяник | wodnik | Wassermann | вадзянік | Not in `tools/text_style.json` and in no catalog yet ([#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)): the forms are those of the [approved texts](LOCALIZATION.md#approved-texts-of-the-swamp-not-in-the-catalogs-yet) |
| Silver thread | silver thread | срібна нитка | srebrna nić | silberner Faden | срэбная нітка | |
| Ranged magic | Fireball | Вогонь | Ogień | Feuer | Агонь | a second EN name ("Ranged", "fireballs"). #340 kept these labels and named the fire the healer's gift (`HEALER_TALE_FIREGIFT`); the Belarusian label now says "Запас агню поўны" (glossary "Агонь"; the old "вогненных шароў" is gone), settled in [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369, the native-speaker review, 2026-12-02); EN "Fireball" stays the English name |
| Tablet and its piece (the healer's broken tablet, [#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308) | tablet; piece | скрижаль; частина | tablica; część | Tafel; Stück | скрыжаль; частка | "slab", "stone", "fragment" and "tablet piece" as a UI word (the tale says "piece", never "fragment", which is the design's word). Not in `tools/text_style.json`: the catalogs hold the forms in `HEALER_TALE_TABLET`, `HEALER_VICTORY` and `LORE_PAGE_4`, and the author's approval of the five texts is the check |
| Elixir | elixir | еліксир | eliksir | Elixier | эліксір | |
| Healer ingredient (the bat) | Bat wing | крило кажана | skrzydło nietoperza | Fledermausflügel | крыло кажана | bare "Bat" for the ingredient: it is the name of the enemy (playtest F19, [#345](https://github.com/jlogicgames/edgard_in_kimeria/issues/345)) |
| Fern flower (the Swamp's, lit by the fairy, D350) | Fern flower | Цвіт папороті | Kwiat paproci | Farnblüte | Папараць-кветка | "mechanism", "lever". The midsummer tale's name of the flower in uk, pl and be. Not in `tools/text_style.json`; `FERN_FLOWER` |
| Fairy | fairy | фея | wróżka | Fee | фея | confirmed by [#338](https://github.com/jlogicgames/edgard_in_kimeria/issues/338) (D82): one fairy, the healer's gift |
| Trap (a hazard the witch laid; in the witch tale and the store text, #796, D188, #868) | trap | пастка | pułapka | Falle | пастка | "gift" for a hazard (the earlier witch piece, #796: the healer's other gifts are the fire and the fairy, so one word named help and danger), "snare", "hazard". The one mechanic word a tale may use, and only for the witch's hazards (see section 1) |
| Lever in the tale | old handle | руків'я | rękojeść | Griff | ручка | 'lever' in spoken lines |
| platform (lever-driven, moving: the platform a lever starts and stops, D127) | platform | платформа | platforma | Plattform | платформа | "lift", "winda", "Aufzug", "підйомник", "пад'ёмнік" (the #589 lift wording, reverted). A falling support (`FallingPlatform`) is not one: `HINT_TRAP_PLATFORM` calls it the log it is drawn as (EN log, uk колода, pl kłoda, de Stamm, be калода, D323) |
| Video menu (Options entry and title, #905, D214) | Video | Відео | Wideo | Video | Відэа | "Graphics" (the screen holds the window mode and the filters, not quality settings) |
| Audio menu (Options entry and title, D216) | Audio | Аудіо | Audio | Audio | Аўдыё | "Sound" and its translations (that is the first row on the screen, beside Music) |
| Accessibility menu (Options entry and title, #533, D116) | Accessibility | Доступність | Dostępność | Barrierefreiheit | Даступнасць | "Assist", "Допомога", "Ułatwienia", "Spielhilfen", "Дапамога" (the old label) |
| Tale reader (pause menu label, #775, D191) | Tale so far | Казка дотепер | Dotychczasowa opowieść | Bisherige Geschichte | Казка дагэтуль | "Story so far", "History", "Chronicle", "Lore" (the book is the healer's tale, not a log or a codex). Not in `tools/text_style.json`: the tale word has several forms in the tale-voice keys (pl "bajka", de "Märchen"), so a stem check would flag them; this row is documentation and the `LocalizationLayoutTest` fit check |

The healer's checklist names no item since the book (#903): it shows each ingredient's picture and count, and the keys `BAT`,
`MUSHROOM` and `FOREST_COINS_COUNT` are gone from the catalogs.

## 5. Keys

- Zone messages: `HINT_<ROOM>_<LESSON>` (`HINT_LADDER_CLIMB`), authored as the `message` property of a
  `Hint` object in the map.
- Dialogue: `HEALER_<SCENE>_<BEAT>` and `EDGARD_<SCENE>_<BEAT>`; the `EDGARD_` prefix selects Edgard's
  portrait (`HealerDialogue.edgardSpeaking`).
- Labels: the bare noun or verb (`LEVER`, `PICK_UP`).
- Every key is read by code (`Msg.KEY`) or authored in a map; an unread key fails T5.

## 6. Workflow for a new or changed string

1. Find where it appears and pick its voice (section 1).
2. Write the English text only. Check it against the voice, the limits and the glossary. Show it to the
   author and wait for approval.
3. Translate into uk, pl, de and be with the glossary forms; add or update the key's row in
   [LOCALIZATION.md](LOCALIZATION.md#message-context).
4. Run the checks:

   ```sh
   python3 tools/check_text_style.py
   ./gradlew validateLocalization
   ./gradlew :core:test
   ```

   Rebake fonts (`./gradlew :lwjgl3:bakeFonts`) only when new glyphs are reported.
5. Report what was measured (zone message lines per language) and what was not checked: native-speaker
   review and the look in the running game.

## 7. The gate

`tools/check_text_style.py` (test: `tools/test_check_text_style.py`; Gradle: `validateTextStyle`, which first runs that
test as `testTextStyleGate`, a dependency of `:core:check`, the desktop jar and the web release build):

| Check | Rule |
| --- | --- |
| T1 | A glossary concept named in the English source is named in every translation; avoided forms never appear. A stem matches anywhere in any case, except in the languages a concept lists under `caseSensitive` (German "Falle", a noun the verb "fallen" would otherwise satisfy) |
| T2 | Tale-voice keys contain no term of the register groups (controls, lives, respawn, retry, checkpoint, damage, boss, list); the word lists are per language; stems match at the start of a word (inflections match, "alive" does not trip "live"), listed words only as whole words |
| T3 | English `HINT_*` within 60 characters and two sentences (the length part of D97's formula) |
| T4 | No zone message names a key (a binding token followed by `+`, `:` or `/`) |
| T5 | Every catalog key is read by code or authored in a map |
| T6 | Every glossary form appears in this document |

Procedure for agents: `.agents/skills/kimeria-game-text/SKILL.md` (Claude pointer `.claude/skills/kimeria-game-text/SKILL.md`).
`HealerDialogueTest` reads the same register groups from `tools/text_style.json` for the tutorial tales,
which have no allowlist. Pixel limits stay in the Java layout tests.

**Allowlist policy.** An entry in `tools/text_style.json` suppresses one finding (one key, one language, one
term) and names the open issue (`#NNN`) that removes it and what the shipped text carries (usually an author-approved wording awaiting the rewrite).
An entry that matches nothing fails the gate, so the list shrinks as the rewrite lands. Adding an entry
for new text is not allowed: fix the text (AGENTS.md, gate exemptions).
