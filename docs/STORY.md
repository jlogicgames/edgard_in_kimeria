# Story and recurring characters

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

This document records agreed narrative roles for future story, dialogue and level-design
work. Accepted direction is not a claim that the corresponding scenes are implemented.
See [DECISIONS.md, D14](DECISIONS.md#d14-the-healer-is-edgards-recurring-guide).
How story text is written (voices, glossary of names, limits) is in [TEXT_STYLE.md](TEXT_STYLE.md) (D74);
the story's beats against Propp's functions, and its open gaps, are in [TEXT_AUDIT.md](TEXT_AUDIT.md#2-the-story-against-propps-functions-and-roles).

## The healer: Edgard's recurring guide

**Accepted by the author, 2026-10-16.** The healer (знахарь) is the narrator at the very
beginning of the game, the character met before the forest boss, and the same person who
returns after the victory. He is Edgard's guide through the journey, not only the provider
of an optional combat elixir.

His importance to the game is continuity: a familiar character connects the hero's
encounters and the stages of the journey. His dialogue gives a story context to what
Edgard has achieved and what comes next. Use this role as the basis for future appearances
and dialogue decisions; the elixir bargain is one encounter with this character, not his
entire purpose.

He also provides practical guidance on how to progress through the game: what to do next,
how to overcome obstacles and how game mechanics work. Use his voice for story-linked
explanations and progression advice, keeping them consistent with actual gameplay. The
specific hints, their timing and final wording remain implementation and writing work.

### Opening account and established world facts

At the very start, **the healer tells the story** and introduces the world and its kingdom.
Darkness has descended upon the kingdom. It was brought about by the evil witch
**L'Kardina (Л’Кардина)**. These are accepted story facts and the healer's role as narrator
is explicit; the opening must not read as an account by an unrelated, anonymous narrator.

**Original-game source supplied by the author, 2026-10-20:** Kimeria is ruled by
Rufardus the Wise. L'Kardina was banished from a neighboring kingdom; Kimeria's attempt
to expel her provokes the curse of eternal night. The sun stops shining. A wandering
warrior, Edgard, hears of the disaster and sets out to save the kingdom, meeting the old
healer on his way. These facts now form the opening in all five supported languages.

The opening introduces the world and Edgard's journey. **Do not include Bat, Mushroom,
coins, an elixir recipe, collection instructions or a boss-shopping checklist.** Explain
those mechanics in the healer encounter. The historical seven-component remedy is
reference material for a later healer story, not a new mechanic to implement now.
The opening retains the healer's narrative voice without turning into a tutorial.

**Presentation (#336, playtest F2, [D77](DECISIONS.md#d77-story-screens-are-static-pages-playtest-f2-336-2026-11-16)):** the opening is shown as static pages, not a scroll. On black the paragraphs appear one
after another from the top and stay (on the book both leaves of a spread appear as one wave of ink, [D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215)); the player turns the page with a fresh key, button or tap; Left, Backspace, the pad's B or
D-pad or stick left, or a tap on the lower left third turns back ([D320](DECISIONS.md#d320-the-book-has-one-pair-of-arrows-and-one-set-of-controls-1212-2026-12-28-amends-d77-d118-d196-d217)), and Escape, the system Back, the pad's Start or the
exit sign leaves it. With the Instant text option (D11) a page appears whole. The text is cut at paragraph
breaks only, so wording is never changed to fit. **Since [D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24) ([#535](https://github.com/jlogicgames/edgard_in_kimeria/issues/535), [#536](https://github.com/jlogicgames/edgard_in_kimeria/issues/536))** the opening is a tale on an open book: twelve leaves (six spreads; six of two paragraphs before #615 set the story at the title's 30 px) of one or two paragraphs, one key each (`INTRO_LEAF_1` to `INTRO_LEAF_12`), in the healer's tale formulae, naming the fairy as the third gift after the thread and the spark. The ending stays on black with the arms. **Playtest 3 (2026-12-04, [PLAYTEST_3.md](PLAYTEST_3.md)):** the author decided the opening shrinks to two spreads and the rest of the story is told in short pieces during play ([#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773)); [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41) built the opening half ([#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772)): the book is four leaves, two spreads, and `forest-0` starts at once after it (the card below); the start tale in pieces is [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773); the book's later returns are [#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775) (the pause-menu page), [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776) (story beats) and [#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777) (lore pages, a proposal).

**The opening card (#772, [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)), approved by the author in English on 2026-12-04:** two spreads, one paragraph a leaf, spoken by the healer in the tale voice.

| Spread | Leaf (`INTRO_LEAF_n`) | EN text | Fact it keeps |
| --- | --- | --- | --- |
| 1 | 1 | Hear my tale of Kimeria. Beyond the dark woods lay a kingdom, ruled by Rufardus the Wise. | The kingdom and the king; the tale's frame opens |
| 1 | 2 | When Kimeria drove out the witch L'Kardina, she cursed it: the sun ceased to shine, and the night had no end. | The witch, the attempt to expel her, the curse of eternal night |
| 2 | 3 | Word of the endless night reached Edgard, a wandering warrior, and he set out to save the kingdom. | Edgard hears of it and sets out |
| 2 | 4 | On the road he met me, an old healer. All this was only the saying: the tale begins here. | The meeting with the healer; the frame closes onto play |

Not in the book any more: that a neighbouring land banished the witch, the three gifts (thread, spark, fairy) and the line about cunning traps. These are told as short pieces in play ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773)); they are existing facts, never new lore.

**The tale so far ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), [D191](DECISIONS.md#d191-the-pause-menu-keeps-the-tale-so-far-775-2026-12-04-amends-d133-d186), [D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)):** the pause menu keeps the spreads the player has been told ("Tale so far") and shows them again on the same open book, in order and in the current language, one spread at a time. Since D200 the whole book is always there, eighteen spreads of two leaves (seventeen before D355, nine before D328, eight before D306, six before D293), and only what has not been told or found is hidden: its leaf is torn out and carries no words, so nothing that has not been told is ever read. Every leaf, held or torn, shows its page number as "n / 36" ([D215](DECISIONS.md#d215-every-leaf-of-the-book-carries-its-page-number-920-2026-12-09-amends-d200)), so the reader sees which pages are missing; the opening and each chapter in its room show the same numbers. Before the first spread lies the map of Kimeria, with no number ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)). The opening's two spreads are the first two entries of its registry (`ui/TaleSpreads`), and a spread counts as told the moment its words begin to appear (both leaves as one wave of ink, D327), so a player who skipped the opening early re-reads only what they saw. The eight lore pages follow (7 and 8 before 5 and 6, D306), then, in the order of the story, the healer's pieces and the three chapters of the book at the forest seams ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), D192, D293): each torn out until the run has told it in `forest-1-tree`, `forest-swing` or `forest-wolfrun`, held from then on, read or skipped, and kept by Continue; none is ever a new item, since it opens by itself in the story flow. The later regions' chapters join the book the same way when their seams exist ([#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)). The healer's short pieces ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), D188) are pages too ([D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215), which lists the order up to page 34): each is held from the moment its scene opens, with the words the player heard, and carries the same number in the scene. The trade before the boss, the offer after repeated deaths and the victory's words are not. The Swamp's pages 9 and 10 are the last spread (D355). The reader adds no lore and no words of its own.

The original also describes a spell tablet broken into four pieces, four regions, and a
seven-component remedy. Preserve these in [Original DOS references](ORIGINAL_DOS.md).
In the forest the tablet is told since D308: the healer says on the way to the guardian that the witch broke his tablet in four and hid the pieces, the guardian keeps the first, and Edgard takes it after the fight; lore page 4 says it plainly. Only the forest's piece exists; the other three come with their regions.
For the expanded campaign, the author has now selected Forest → Swamp → Steppe →
Fortress, one required tablet fragment per stage, and optional ingredients/coins
for the healer's boss elixirs (2026-10-20). This explicitly revises the DOS route
and the remedy's mandatory story role. It does not add those regions or pickups
to the current build, which ends after the Forest. See [full game design](GAME_DESIGN.md#campaign-structure)
and [D16](DECISIONS.md#d16-expanded-campaign-wind-ladders-and-carried-objects);
future implementation is tracked separately from this narrative decision.

### Agreed appearances

1. **At the beginning of the game.** The healer narrates the introduction: the kingdom,
   the darkness that has fallen over it, and the evil witch L'Kardina who caused it.
   The account includes Rufardus, the attempted expulsion, eternal night and Edgard's
   departure. Collection and elixir instructions belong to the healer's later encounter.
2. **Before the forest boss — [#84](https://github.com/jlogicgames/edgard_in_kimeria/issues/84).**
   The healer meets Edgard in a dedicated NES-style dialogue scene and offers the optional
   elixir bargain. Bat, Mushroom and six coins of the whole Forest ([D227](DECISIONS.md#d227-the-healer-asks-a-fixed-price-in-coins-of-the-whole-forest-2026-12-11-amends-d6)) are
    ingredients/payment; the elixir is immediately drunk and gives 3x physical sword damage
    against this boss. Magical fireballs always remove two energy; the elixir does not
    strengthen them. Edgard may proceed without it. Collection-return and payment details remain
   specified in #84 and [D6](DECISIONS.md#d6-collectables).
3. **After the forest boss — [#86](https://github.com/jlogicgames/edgard_in_kimeria/issues/86).**
   After boss death and the hero's automatic exit, the same healer returns on a separate
   dialogue screen before the next playable level. The conversation acknowledges the
   victory and establishes his continuing role as guide. Reuse the character's portrait,
   visual identity and dialogue presentation from #84. The author approved the three-line meaning on 2026-10-19: victory opens the path,
   darkness remains, and the healer will guide Edgard onward. Since [D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308) he names
   one destination, the Swamp, where the second piece of his tablet is.

### Consequences for future decisions

- Treat subsequent healer scenes as meetings with the same recurring character. Keep his
  portrayal consistent with earlier appearances and the role of guide.
- His role continues whether or not the player bought the optional elixir. Collectibles
  and payment are not prerequisites for continuing the story or defeating the boss.
- Place the agreed post-boss scene at a successful progression boundary. Do not repeat it
  on boss-room death/retry or add dialogue delays to the existing fast retry loop.
- New scenes must respect the existing save contract ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)). Being a guide does not
  imply a new checkpoint, resurrection, healing or persistence mechanic. The silver-thread
  explanation of Edgard's returns (below) is narrative only and does not change this.

### Kingdom heraldry — accepted 2026-11-16 ([#350](https://github.com/jlogicgames/edgard_in_kimeria/issues/350), playtest F12)

The arms of Kimeria, the arms of King Rufardus the Wise: **a gold sun in splendour, eight rays, on a night-blue
shield with a gold border, under a royal crown.** Gold on night blue is the kingdom's story in one picture: the sun
that L'Kardina's curse put out, held against the eternal night.

- **The sun alone** is the kingdom's mark on small things. Every coin of Kimeria carries it (the world coin and the
  HUD coin), so the coins the healer asks for are the kingdom's own money.
- **The full arms** (crown, shield and sun) belong to the king and his places: banners and shields in the fortress
  ([#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)) and Kimeria on the world map
  ([#94](https://github.com/jlogicgames/edgard_in_kimeria/issues/94)).
- **The lit arms close the story** ([#416](https://github.com/jlogicgames/edgard_in_kimeria/issues/416),
  [D95](DECISIONS.md#d95-the-sun-on-the-kimeria-arms-lights-up-on-the-ending-page-416-2026-11-17)): the ending page shows
  the full arms with the sun put out; the sun lights again first, and only then do the words tell how the light came back
  ([#573](https://github.com/jlogicgames/edgard_in_kimeria/issues/573)). The opening shows no arms.
- **The menus** carry the full arms as the mark of the chosen line: the player meets the kingdom's sign on the first
  screen, beside the button they are about to press ([#415](https://github.com/jlogicgames/edgard_in_kimeria/issues/415)).

### Not yet decided

The healer's personal name, origin, motives, relationship to the boss, exact knowledge of
Kimeria, quests and what waits in the lands after the Swamp are not established. Neither are
specific later appearances beyond the opening and agreed forest encounters. Propose these explicitly
when extending the story; do not treat an implementation placeholder as accepted lore.

## Implementation status

The opening tells the original world history in EN/UK/PL/DE/BE, narrated by the healer, without
recipe or collection instructions. About also leaves recipe details to the encounter.
The revision changes localized text only; opening timing/input and save rules are unchanged.

The original EN/UK wording was preserved when #85 added Polish, German and Belarusian
in PR #150. Translations now live in [UTF-8 catalogs](LOCALIZATION.md), with separate
[technical validation and remaining wording/device review](LOCALIZATION_VALIDATION.md).
This language expansion does not imply author approval of every new translation.

The pre-boss dialogue, checklist, paid elixir and collection return are implemented by
#84. The author accepted the dialogue wording in play for the test version
(2026-10-20). The shared PNG portraits from #90 follow the author's revised 2026-10-22 remake/remaster
direction: richer color and more natural drawing, preserving the original artist's style.
See [art direction](ART_DIRECTION.md) and [current portrait review](PORTRAITS.md). Release presentation/device review
remains in [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#dialogue-and-localization).
The post-boss guide scene is implemented by #86 after the automatic exit and before
normal next-level loading. It reuses the pre-boss portrait/dialogue presentation and
introduces no new quest or persistent checkpoint; the Swamp is the one destination it names ([D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308)). See [HEALER.md](HEALER.md).


## The fairy helper — accepted 2026-11-16 ([#338](https://github.com/jlogicgames/edgard_in_kimeria/issues/338), playtest F4, F14)

**Accepted by the author, 2026-11-16 ([D82](DECISIONS.md#d82-the-fairy-helper-shows-the-interaction-target-instead-of-the-corner-brackets-playtest-f4-f14-338-2026-11-16)).** The healer's third gift, after the silver
thread and the spark of his fire, is a fairy of the wood: one of the little lights the night could not put out, a tiny
maid with dragonfly wings whose skirt glows like a firefly's lantern. In Propp's terms she is the magical helper the
donor gives. She has no name (names stay undecided, above).

- **Shown, not only told:** she arrives at Edgard's shoulder with a twinkle when the fairy piece at the start of forest-0 closes (D188), and
  stays with him in every level. When he reaches for a thing his hand can wake or take, her light falls on it at
  once, and she flies to it and points; when what a lever wakes lies beyond the edge of his sight, she flies to that edge and twinkles toward it ([D87](DECISIONS.md#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17)). She fights nothing and carries nothing.
- **Approved texts (EN source, 2026-11-16, variant V1 of the Phase A proposal):**
  - New healer line `HEALER_TALE_FAIRY`, after `HEALER_TALE_FIREGIFT` (start tale, 9 lines; since D188 the line is the fairy piece, shortened, with the text in the table "Where the gifts are told" below): "And my last gift,
    Edgard: a fairy, one of the little lights the night could not put out. When you reach for a thing, she flies to it
    and lights it."
  - `HEALER_TALE_FAIRIES`: "a sleeping fairy wakes the torch with a touch" became "a sleeping torch wakes at a touch"
    (the fairy is not given yet at that line).
  - `HEALER_TALE_LIFT`: "A far-off fairy can be woken by a stone sent like a wish" became "What your hand cannot
    reach, a stone sent like a wish can wake."
  - `HEALER_TALE_BLESSING`: "May the fairies light your road" became "May your fairy light your road."
  - The other images in those lines (ladder, wall, golden boat, "Do not be afraid to ask") were rewritten by
    [#370](https://github.com/jlogicgames/edgard_in_kimeria/issues/370) ("The tutorial tales in tale voice", below).


## Where the gifts are told — accepted 2026-12-04 ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82))

**Accepted by the author, 2026-12-04 (card and English texts).** The facts of the three gifts are unchanged; what changed is where each is told. The nine-line start tale
is gone, and the healer tells one gift at a time, in one line, at the moment it is used (never in the middle of an action: a piece opens only on a change between rooms).
The opening book no longer tells them (D186). Only the healer is the donor here; no new lore.

| Gift | Told | Key | Approved text (EN source) |
| --- | --- | --- | --- |
| The fairy (third gift) | At the start of `forest-0`, before the first room | `HEALER_TALE_FAIRY` | "Listen, Edgard. I give you a fairy, one of the little lights the night could not put out.\n\nReach for a thing, and she flies to it and lights it. Go on." |
| The spark of fire (second gift) | On entering `forest-1-route` (room 9 of 12) | `HEALER_TALE_FIREGIFT` | "Edgard, the spark that leaps from your hand is my own fire. The sparks you find on the road are the same, but it is not endless.\n\nSpend it as you would your last bread, and bring me the coins you find: before the guardian I will trade them for more of my fire." (the coins hint is from [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)) |
| The silver thread (first gift) | On Edgard's first death of a run | `HEALER_FIRST_DEATH` | "I tied a silver thread about your wrist, Edgard, and I hold the other end. The night swallowed you, so I drew it, and you rise again at the path's edge. Go on." |
| The silver thread (first gift), if he has not died by the boss | In the first pre-boss meeting, right after Edgard's question (once: it ties the thread, so no first-death line follows) | `HEALER_TALE_THREAD_BOSS` | "Before you go in, Edgard, let me tie a silver thread about your wrist, and I will hold the other end. If the night swallows you, I will draw it, and you will rise again at the path's edge." |
| The witch's traps (what the wood holds) | On entering `forest-1-traps` (room 4 of 12) | `HEALER_TALE_WITCH` | "Edgard, the wicked witch has sown this wood with traps. Keep quick feet. Go on." |
| The wolf dens' pits (#995) | On entering `forest-teeth` (forest-3), the first room with a den pit, once per run | `HEALER_TALE_DEN` | "Edgard, some of the pits in this wood are no graves. Where roots hang down and bones lie pale in the dark, a wolf den waits below. Leap in, if you dare. Go on." |
| The healer's tablet ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994)) | On entering `forest-flight` (forest-4, the room before the boss), once per run | `HEALER_TALE_TABLET` | "Edgard, you do not walk this road for nothing. The witch broke my tablet in four and hid the pieces in Kimeria.\n\nThe guardian ahead keeps one, a part of what lifts the curse. Take it from him. Go on." |
| The guardian has fallen | After the boss's piece is taken and the exit walked | `HEALER_VICTORY` | "Edgard, the forest guardian has fallen, and the old wood breathes again. You carry the first piece of my tablet, and the road lies open." |

The spark is told to a hero who has used it for many rooms, so it speaks of it as his own; the thread keeps its fact (tied about the wrist, the healer holds the other end, he rises
at the path's edge) and is told by the first death, as D81 settled. The fairy keeps her facts (one of the little lights the night could not put out, she flies to what he reaches for and
lights it). Removed with the start tale: the handles, the boat of the air and the stone lines (`HEALER_TALE_FAIRIES`, `_LIFT`, `_ROAD`, `HEALER_TALE_THREAD`, and Edgard's two answers
`EDGARD_TALE_NO_TIME` and `EDGARD_TALE_UNDERSTOOD`); the farewell (`HEALER_TALE_PRAISE`, `EDGARD_TALE_READY`, `HEALER_TALE_HEROES`, `HEALER_TALE_BLESSING`) is unchanged except that Edgard's line is reworded ("The kingdom still waits, healer. Am I ready for the road, then?", author-approved 2026-12-04), since "Forgive my haste" answered the removed `EDGARD_TALE_NO_TIME`. (`HEALER_TALE_BLESSING` is two pages in every language: English got its page break with D328, wording unchanged.) The texts of the
sections below are the record of the start tale as it was before D188; the keys the table names are the shipped ones.

## The tutorial tales in tale voice — accepted 2026-11-17 ([#370](https://github.com/jlogicgames/edgard_in_kimeria/issues/370))

**Accepted by the author, 2026-11-17 (variant V1 of the Phase A proposal).** The forest-0 tales follow the tale voice
of [TEXT_STYLE.md](TEXT_STYLE.md) (D74) and say only what the rooms do (text audit G5, G6, G7, G16). Every mechanism
in forest-0 is a lever, and "lever" is a control word in tale voice, so the tale calls them old handles. The healer
opens with "Listen, Edgard" and closes the end tale with "Go on"; the witch's three kinds of gifts (what rises, what
falls, what bursts) stand before the healer's three gifts (thread, spark, fairy). Approved texts (EN source):

- `HEALER_TALE_ROAD`: "Listen, Edgard. The road ahead is short, yet it is a tale all the same, so hear it before you walk it."
- `HEALER_TALE_FAIRIES`: "This wood is full of old handles. One wakes a sleeping torch, one lets down a ladder, and one moves a
  stubborn wall out of your way." (lever, ladder and wall rooms)
- `HEALER_TALE_LIFT`: "Another sets a boat of the air sailing up to the high ledge. What your hand cannot reach, a stone sent
  like a wish can wake." (platform and stone rooms; "Do not be afraid to ask" is gone, nobody can be asked)
- `HEALER_TALE_WITCH`: "Beware the wicked witch's gifts: thorns that rise, branches, stones and bridges that fall, and stumps
  that burst. Answer her riddles with quick feet." (the text of the start tale before D188; the shipped text names her traps, see the table above and #796) (all five forest-0 traps; the berry written for the bomb is now the stump)
- `EDGARD_TALE_READY`: "Forgive my haste, healer. Am I ready for the road, then?" (Edgard takes back his haste, so the
  donor's test is passed in words too; reworded by #773 to "The kingdom still waits, healer. Am I ready for the road, then?")
- `HEALER_TALE_BLESSING`: "Take my blessing: walk lightly, look keenly, and trust no path that seems too kind, for the witch
  smiles sweetest. May your fairy light your road. Go on."
- Unchanged: `EDGARD_TALE_NO_TIME`, `EDGARD_TALE_UNDERSTOOD`, `HEALER_TALE_PRAISE`, `HEALER_TALE_HEROES`, and the lines
  settled earlier (`HEALER_TALE_THREAD`, `HEALER_TALE_FIREGIFT`, `HEALER_TALE_FAIRY`).


## MVP ending — accepted 2026-10-19

**Decided 2026-12-09 ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)):** the ending moves onto the book's last spreads and is followed by the endpaper. The two spreads are built ([#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903)): the road on two leaves, then the arms and the last paragraph; then the endpaper ([#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904)): "The End" and the child's drawings, and the library card in the back cover, after which a press closes the book.

The playable MVP is finite: the Forest's five levels, `forest-0` to `forest-4`, with the
boss's level `forest-4` last. The forest guide scene follows the boss, then the map, where Edgard walks to the Swamp ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)). After
them, the ending plays as spreads of the book, with the same music.
Its localized text establishes that Edgard defeated every enemy, cleared the kingdom of
monsters and brought light back to the world. This outcome is now agreed; no new account
of L'Kardina's fate or the mechanism of dispelling darkness is added.
On a leaf of their own, which has no words, the Kimeria arms show the same outcome: the sun on the shield is dark as
the leaf arrives and lights up, and the paragraph that brings the light back follows beside it (#416, D95, D217, see
"Kingdom heraldry"). With the Instant text option the arms are lit at once.

**Told by the healer (2026-11-17, [#372](https://github.com/jlogicgames/edgard_in_kimeria/issues/372)).** The healer who
opens the game also closes it, so the frame closes: "Hear how my tale ends." He tells that from the forest Edgard walked a
long road with the healer as his guide (which keeps the guide scene's "I will be your guide"), defeated every enemy and left
no monster in Kimeria; then the sun shone again and the sleeping kingdom woke to the light (the sleep of the opening is
the curse's image, ended by the light). The accepted outcome above is unchanged. The light has its own paragraph in every
language, before the closing line, for the arms on the ending page (#416).

After the ending, the game returns to the main menu and removes the run save. A new run
starts from the opening and the `forest-0` tutorial. Later mechanics will expand these levels;
additional stages and quests are outside the agreed MVP. See [MVP.md](MVP.md).


## The little reader — accepted 2026-12-09 ([#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904), [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142))

A child is reading the book the healer's tale is written in. The pages lost in the forest are the child's doing. The child has no name, is never seen and is never spoken of by Edgard or the healer: the player meets only the marks of a red pencil and, on the dark inside of the binding, of chalk. They are drawings in the margins of The tale so far, on the fifth death in a room (once per room, D276) a drawing of Edgard lying dead, with "No! Not like that!" beside it, whose page turns back, and a library card in the back cover after the ending. The chalk on the binding ([#1289](https://github.com/jlogicgames/edgard_in_kimeria/issues/1289)) shows two children and their dog playing the tale: Edgard with a saucepan on his head, the witch in a paper hat, the dog crowned as King Rufardus. It does not say whether the reader is one of them. Built 2026-12-10: the witch, a sun and a knight in the margins of pages 2, 4 and 5 (the forest guardian and scribbles at the foot of the two leaves of the Forest chapter came with [#1181](https://github.com/jlogicgames/edgard_in_kimeria/issues/1181), also where the book tells the chapter); the words are `FIFTH_DEATH` and `LIBRARY_CARD` in the five catalogs. The card says the book was lent in 1994 and again in 2026. The lost pages are not shown taped back in at the end (the author, 2026-12-10). L'Kardina's second phase, which the child asks for, is [#912](https://github.com/jlogicgames/edgard_in_kimeria/issues/912).

## Why Edgard returns after every fall — accepted 2026-11-10 ([#228](https://github.com/jlogicgames/edgard_in_kimeria/issues/228))

**Accepted by the author, 2026-11-10.** Edgard can rise again after every fall because the
healer helps him. In the tale it is a silver thread: the healer tied it about Edgard's wrist
and holds the other end. When the night swallows Edgard, the healer draws the thread and Edgard
rises again at the edge of the path. The returning is certain ("you will rise"), and the healer
may name the fall ("when the night swallows you"). Once in each room (a cave counts
as its own), on the fifth death there, a page of the book turns back in place of the thread ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), [D276](DECISIONS.md#d276-the-childs-page-comes-on-the-fifth-death-in-each-room-992-2026-12-12-amends-d217), [#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904)). This is narrative only: it adds no
checkpoint, resurrection, healing or persistence mechanic and changes no rule in
[HEALER.md](HEALER.md#state-policy). The healer's name, origin and powers beyond this image stay
undecided.

Approved texts (EN source; the five catalogs hold the translations):

- **Forest-0 start tale, one new healer line** after the witch line, key `HEALER_TALE_THREAD` (the record of 2026-11-10; D188 removed the key and merged the image into `HEALER_FIRST_DEATH`):
  "Edgard, I tied a silver thread about your wrist, and I hold the other end. When the
  night swallows you, I draw the thread, and you will rise again at the path's edge."
- **Opening narration**, one sentence in the paragraph where he meets the healer (`INTRO_STORY`, then `INTRO_LEAF_9` under [D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24); cut from the book by [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41), the thread is now told in the healer's own scenes):
  "I gave him my counsel. I tied a silver thread about his wrist and kept the other end in my
  hand, and he ventured onward."
- **#340 (2026-11-16), the healer's second gift: the fireball.** Author-approved (variant A).
  Start tale, 8 lines, new healer line after the thread, key `HEALER_TALE_FIREGIFT`: "And one
  more gift, Edgard. Here is a spark of my own fire, and it will leap from your hand at what you
  fear. Sparks found on the road are this same fire, but it is not endless, so spend it as you
  would your last bread." Opening narration, the same paragraph, one added sentence after the
  thread: "I tied a silver thread about his wrist and kept the other end in my hand. I gave him a
  spark of my own fire, and he ventured onward." In Propp's terms the healer is the donor and the
  spark is the magical agent; refills on the road are the same fire, and the text says it is
  not endless (the scarcity rule of GAME_DESIGN.md). The line says "spark" and "fire", never
  "fireball", so it names no mechanic.

Not used by the author's decision: the farewell (no line there) and any answer from Edgard.
**Revised 2026-11-15 after the first external playtest ([PLAYTEST_1.md](PLAYTEST_1.md), D66):** a healer
line on the first death and a visible thread pull on every death are now wanted, and built
([#341](https://github.com/jlogicgames/edgard_in_kimeria/issues/341), [D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)):
- **Every death with a visible cause** (but not drowning in the Swamp's black water, D359) shows the thread drawing out from Edgard's wrist to the room start,
  tightening and pulling him back under a fade; he lands at the start with the thread slack. A fall into a
  pit shows only the landing with the slack thread.
- **First death of a New Game run, one healer line**, key `HEALER_FIRST_DEATH`, author-approved:
  "Edgard, the night swallowed you, so I drew the silver thread, and you rise again at the path's edge. Go on."
  Since D188 (2026-12-04) the line carries the whole image of the thread (the text is in "Where the gifts are told" above); it is shown once per run, saved when it opens,
  so Continue never repeats it, and never on a later death, Restart Level or a collection return.
- The thread stays narrative: the one saved "told" flag is not a checkpoint, healing or persistence mechanic.

Also revised after the playtest:
the fireball becomes the healer's second gift, given with the thread
([#340](https://github.com/jlogicgames/edgard_in_kimeria/issues/340)); the fairies of the start
tale become a visible fairy helper ([#338](https://github.com/jlogicgames/edgard_in_kimeria/issues/338), done: "The fairy helper" above);
all story texts are audited against the magic-tale structure first
([#339](https://github.com/jlogicgames/edgard_in_kimeria/issues/339)). Until those land, the
texts above are the record of the start tale; since D188 the pieces run once per New Game run and are never repeated by death,
room retry or Restart Level; the opening plays once per New Game. Wording rules, tests and
measured sizes: [D41 note](DECISIONS.md#d41-the-healers-tales-around-the-forest-0-tutorial) and
[localization validation](LOCALIZATION_VALIDATION.md).

## The book at the seams — accepted 2026-12-04 ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), [D192](DECISIONS.md#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41))

**Accepted by the author, 2026-12-04 (card and English texts).** The book of the opening comes back at story beats, one spread each. The book is the narrator's voice for a place and its guardian (the chapter page of a region); the healer is the voice for the moments between him and Edgard. So a seam that has a healer scene (the tutorial farewell after `forest-0`, the meeting before the guardian and the victory in `forest-4`) has no spread: a spread after a dialogue would stack two texts, which the playtest feedback asked to avoid ([PLAYTEST_3.md](PLAYTEST_3.md), F2, F3). The levels whose end is silent (`forest-1`, `forest-2`, `forest-3`) tell a spread each ([D293](DECISIONS.md#d293-every-silent-seam-of-the-forest-has-a-spread-2026-12-16-amends-d192)). Since 2026-12-25 ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)) the spread opens in a room of its level, not at the seam, and the seam shows the map.

| Beat | Opens | What it tells | Leaves | Key | Text (EN source) |
| --- | --- | --- | --- | --- | --- |
| The forest guardian | On entering `forest-1-tree`, the last room of `forest-1`; once per New Game | The wood grows old and the night thick, and a guardian keeps the road; Edgard walks on | 2 (one spread) | `CHAPTER_FOREST_LEAF_1` | "Deeper in, the wood grew old, and the night grew thick. There a guardian kept the road." |
| | | | | `CHAPTER_FOREST_LEAF_2` | "Edgard walked on, and the old wood held its breath." |
| The wolves | On entering `forest-swing`, the last room but one of `forest-2`; once per New Game | Wolves and the magpie in the close wood; Edgard does not turn back | 2 (one spread) | `CHAPTER_WOLVES_LEAF_1` | "Ahead the wood drew close. Grey wolves ran among the trunks, and the magpie kept watch from the boughs." |
| | | | | `CHAPTER_WOLVES_LEAF_2` | "Yet Edgard did not turn back, for a kingdom waited in the dark." |
| The owls | On entering `forest-wolfrun`, the last room but two of `forest-3`; once per New Game | The owls' watch; the guardian is near | 2 (one spread) | `CHAPTER_OWLS_LEAF_1` | "Beyond the wolves the owls kept watch. Their eyes opened in the dark, and closed, and opened again." |
| | | | | `CHAPTER_OWLS_LEAF_2` | "The guardian was near. Edgard drew breath and went to meet him." |

The first leaves of the wolves' and the owls' spreads were reworded on 2026-12-25 (D318) to fit their new places; their uk, pl, de and be versions await the author's approval ([#1201](https://github.com/jlogicgames/edgard_in_kimeria/issues/1201)).

No new lore: the guardian keeps the road (`HEALER_GREETING`) and the wood breathes again when he has fallen (`HEALER_VICTORY`); who the guardian was is not told, and nothing but the tablet (the witch broke the healer's tablet in four and hid the pieces; the guardian keeps one, [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)) is added about what the witch took: anything more needs the author's explicit approval before any page tells it. Tale voice (D74), narration in the past tense, no mechanic names. The leaves are one paragraph each, at the story's 24 px, under the limits of TEXT_STYLE.md section 3.

**Behaviour.** A spread opens on entering its room (`tale=chapter` on the `Room` marker), after the room is saved, on the same book as the opening; the level waits behind it. It is skippable like the opening (Escape, the system Back, Start, the exit sign) and turns back like it, and reading or skipping returns to the room's start. A run that finishes the level without having entered that room (a save already past it) gets the chapter in the book without opening it. Each is told once per New Game: its flag (`forest-chapter-told`, `wolves-chapter-told`, `owls-chapter-told`) is written false by a New Game and true the moment the spread opens, so Continue, Restart Level, a death retry and a collection return never repeat it. A save from before the guardian's spread counts it as told. A save from before the wolves' or the owls' spread counts it as told only when the run is already past its level (the saved level is later, or the run remembers leaving the seam's level); a run still before that point hears it, and its leaves stay torn out until then. The spreads are also in "The tale so far" ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), D200), pages 25 to 28 and 31 to 32, which read the same keys.

**Later seams.** Every later region (Swamp, Steppe, Fortress) gets one chapter spread by the same rule, written when that region is built: its card, its text and the room that tells it come to the author first. Tracked in [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805); the forest spreads are already registered in "The tale so far" (`TaleSpreads`, D200), and a later chapter registers there by appending a two-leaf row at the end of `SPREADS` and placing it in `BOOK_ORDER` where the story has it, beginning on a left leaf (the steps are in the `TaleSpreads` class comment; [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215)); when a region lands, this table gets its row and the issue's boxes for that seam are ticked.

## The tale goes on into the Swamp (D340)

**Approved by the author, 2026-12-31 (texts in five languages, and the places below), [D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308).** Only the healer's parting words are in the game. The chapter and the two pages wait for `swamp-1`, and so does the victory as a numbered page of the book, because the run still ends after the Forest (tracked in [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)). Their translations are kept in [LOCALIZATION.md](LOCALIZATION.md#approved-texts-of-the-swamp-not-in-the-catalogs-yet).

| Beat | Where it is told | Key | Text (EN source) | Fact it keeps |
| --- | --- | --- | --- | --- |
| The healer's parting words | The last line of the victory scene, then the map; no scene of its own, so two texts are never stacked | `HEALER_GUIDE` | "Then your tale is not over, Edgard, and I will be your guide in it. Beyond the wood lies the Swamp: the second piece is there." / "The ground there is greedy and will not hold one who stands still. Tread lightly, as on thin ice, and do not stop to look back. Go on." | He stays the guide; one piece of the tablet lies in each land; the bog does not hold one who stands still |
| The Swamp's chapter | On entering room 4 of `swamp-1`, where the fern flower grows | `CHAPTER_SWAMP_LEAF_1` | "Beyond the old wood the road sank into black water. A thin rain fell there, and the ground would not bear a man for long." | The place: black water, drizzle, ground that gives way |
| | | `CHAPTER_SWAMP_LEAF_2` | "There the old vodyanoy was master. What sank in his water he kept, and he gave nothing back." | **New:** who the vodyanoy is |
| A found page, the coins | `swamp-fern-lodge`, on the nest | `LORE_PAGE_9` | "Every coin of Kimeria bore a golden sun. When the sun in the sky went out, only the coins remembered it." | The gold sun on every coin ("Kingdom heraldry") |
| A found page, the tablet | `swamp-1`, its room not chosen yet | `LORE_PAGE_10` | "The tablet told how to lift the curse. The witch feared that someone would read it, so she hid its pieces at the four ends of the land." | **New to the remake's tale**, from [the original](ORIGINAL_DOS.md): the witch's fear, and the four ends of the land |

**The vodyanoy** is the old master of the swamp. The witch did not enchant him: he keeps whatever sinks in his water, and so he has the piece. How he met the witch, and what becomes of him, is not told; anything more needs the author's yes.

## The map at the seams (D318)

**Decided by the author, 2026-12-25 ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)).** The map of Kimeria is the book's front endpaper. After each of the five Forest levels the book opens on it, Edgard is moved on to the next stop, and the next level loads; after the guardian he walks to the Swamp and the ending follows. It adds no lore: its only words are the kingdom's name and the four lands'. A land's boss stands on it as a paper figure that the young reader puts down at the boss's level and takes off once the boss is beaten ([D319](DECISIONS.md#d319-bosses-are-paper-figures-on-the-map-of-kimeria-2026-12-26-amends-d318)). Card: [ART_DIRECTION.md](ART_DIRECTION.md#the-map-of-kimeria-d318).

## Lore pages (D199, #777)

**Approved by the author in English, 2026-12-04, including the wording of page 1; translated into the five catalogs and built, 2026-12-05.** Eight pages (six at first; 7 and 8 added by D306 below the table), each one paragraph in the tale voice, spoken by the healer, shown on a leaf of "The tale so far" ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775)): pages 1 and 2, 3 and 4, 7 and 5, 8 and 6 are the left and right leaves of the eighth to eleventh spreads (since D337), each at its fixed place whatever order they were found in, and a page not yet found is a torn-out leaf ([D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)). By the author's decision of 2026-12-04 a page only deepens the opening: every sentence below restates a fact already in this document, so no new lore is introduced. The rooms were checked against each map when built; a room with no fair ledge is swapped, never forced (page 5 moved, below) ([ROOMS.md](ROOMS.md#lore-pages-d194)). The pages are told in the order of the tale, and the player may find them in any order.

| Page | Room | EN text | Fact it keeps |
| --- | --- | --- | --- |
| 1 | `forest-1-deadfall` | Beyond the dark woods lay Kimeria, and Rufardus the Wise kept it well. No one wanted for a fire or a roof. | The kingdom and its king (the wording of the roof and the fire is the one place that goes a little beyond the opening: the author decides whether to keep or cut it) |
| 2 | `forest-2` `forest-fissure` | A neighbouring land had cast out the witch L'Kardina, and she came wandering to Kimeria's border. | The witch was banished from a neighbouring kingdom |
| 3 | `forest-2` `forest-burrow-cave` | Rufardus would not keep her, and bade her go. She did not take it kindly. | Kimeria's attempt to expel her |
| 4 | `forest-3` `forest-tumble-cave` | She cursed Kimeria with endless night, then broke the healer's tablet in four and hid the pieces in the land. | The curse of eternal night, and the tablet broken in four and hidden (the one page that goes beyond the opening, D308) |
| 5 | `forest-4` `forest-roots-cave` | Word of the endless night reached a wandering warrior, Edgard, and he took up his sword. | Edgard hears of it and sets out |
| 6 | `forest-4` `forest-pale-cave` | On the road an old healer waited, and gave him three gifts for the dark: a thread, a spark and a fairy. | The meeting with the healer and the three gifts |
| 7 | `forest-3` `forest-teeth-den` | Darkness swallowed the land, its fields, its woods and its towns, and the kingdom slept on beneath it. | What the curse did to the land (restored from the opening's old leaves, D186; #995) |
| 8 | `forest-4` `forest-midges-den` | He was no king and no prince, only a man with a sword and a road under his feet. A tale is soon told, but a deed is not soon done. | Who Edgard is, and the healer's formula (restored the same way) |

**Pages 7 and 8 ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995), D306)** lie in the two wolf dens and are the only ones in a burrow, not a stone cave. They are cut from the opening's old leaves that D186 dropped and the author approved in D133, so no new fact enters the tale; in the book they take the order of the tale, not of their finding: the leaves read 1 and 2, 3 and 4, **7 and 5, 8 and 6**, pages 15 to 22 of the book, after the opening and the healer's first pieces and before his later ones and the chapters ([D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328)). Their bits are 11 and 12 (page n is bit n + 1 only for pages 1 to 6). The English texts above were approved by the author on 2026-12-18; the five catalogs hold them.

Pages 3 to 6 lie in caves since [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960) (D283), each page in one place (`ForestPagesOnceTest`); page 2 lies in `forest-fissure`, where the plan put it. A run that already held a page from its old place can take it again in its cave: the book does not change and the level-end count counts it as found there. The text and the fact it keeps are unchanged.

**Page 4 tells the tablet ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123), amends D199).** D199 said a page only retells facts already in this file; the author decided on 2026-12-18 that page 4 may carry the tablet, new to the tale as the healer tells it (the original has it, [ORIGINAL_DOS.md](ORIGINAL_DOS.md)), so it says the curse and the broken tablet in one sentence. The first approved wording was longer; it did not fit the 264 px leaf, and the author approved this shortened one. No other page changes.

The limit is EN 300 characters a page (TEXT_STYLE.md, section 3), and these are under 140. The five catalogs follow (`kimeria-game-text`).
