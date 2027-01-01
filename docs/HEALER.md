# Forest healer (#84)

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

The same healer who narrates the opening meets Edgard before `forest-boss`. The meeting
opens at the black midpoint of the exit fade of the last room before the boss (`forest-flight` since [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959), when the boss and the healer moved to `forest-4`; `forest-brow`, `forest-fork` and `forest-canopy` before), before entering the boss room.
The world, player input and gameplay effects stop. The dialogue screen
([D78](DECISIONS.md#d78-the-dialogue-is-a-codec-style-storybook-screen-playtest-f3f10-337-2026-11-16),
#337, playtest F3/F10; a spread of the book since [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)) shows two portrait windows, Edgard
left and the healer right, joined by the silver thread once the healer has tied it, with each name under its window. See
[portrait assets and replacement instructions](PORTRAITS.md) and the
[frame art](ART_DIRECTION.md#dialogue-screen-d78-playtest-f3f10-337). The speaker's window
and portrait are lit and the listener's are dimmed; both portraits stand still and nothing else marks the speaker
([D142](DECISIONS.md#d142-the-dialogue-screen-stands-still-centred-names-an-even-text-box-a-darker-listener-616-amends-d78-d134-2026-11-25)). The thread carries light only when
something passes between the two: a glint rides its end while the healer's line ties it, and the hand-overs have their own
moves ([D132](DECISIONS.md#d132-things-fly-to-where-they-go-one-flight-helper-for-the-pickup-the-hand-over-the-elixir-and-the-fairy-539-540-541-557-2026-11-24)); a plain line has no glint, since the lit portrait already shows the speaker
([#800](https://github.com/jlogicgames/edgard_in_kimeria/issues/800), [D195](DECISIONS.md#d195-the-thread-glints-only-when-something-passes-800-amends-d78-d132-2026-12-05)). Until the first-death line is told no dialogue shows the thread (the short pieces, the farewell, the pre-boss meeting, the victory scene, the boss-retry offer): that line (`HEALER_FIRST_DEATH`) ties it, drawing it from Edgard's wrist to the healer, or, for a player who has not died by then, the extra line of the first pre-boss meeting (`HEALER_TALE_THREAD_BOSS`, after Edgard's reply); every later conversation
has it from the opening (author's decision, 2026-12-04; [#495](https://github.com/jlogicgames/edgard_in_kimeria/issues/495), [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)). All five supported languages use the shared baked pixel font.
Names and words are ink on the paper (the listener's name in the quiet ink). Both portraits stand side by side on the left leaf,
and the words of whoever speaks are written left-aligned on the right leaf at 24 px, 236 px wide, at most eight lines (the author,
2026-12-10, for phones). A longer line is cut into two pages by a blank line in its catalog value; "next" and "back" turn the pages
as they turn lines. Every page fits in all five languages (`HealerDialogueTest`). At the pre-boss stop the three ingredients and
their counts stand in a row under the portraits, and after the last page the choices take the words' place. They take no answer for 0.6 s, and a confirm or a tap meanwhile starts the
wait again, so presses that were turning the pages never choose; the arms and the underline show once they are ready. The screen
opens in 0.3 s (the windows unfold, a thread already tied draws in) before the first letter.
Complete-line layout stays fixed while letters reveal. The book's "next" arrow ([D320](DECISIONS.md#d320-the-book-has-one-pair-of-arrows-and-one-set-of-controls-1212-2026-12-28-amends-d77-d118-d196-d217)) appears
below the book only after the line is fully revealed; it hides during typing and when choices are displayed (the "back" arrow on its left, below).
This applies to first and repeat meetings, brewing/payment lines, the post-victory guide scene and the
tales and the first-death line.

Localization expanded to EN/UK/PL/DE/BE in #85 / PR #150 on 2026-10-21. Text lives
in the [UTF-8 catalogs](LOCALIZATION.md); dated EN/UK checks below retain their
original scope. See [localization validation](LOCALIZATION_VALIDATION.md) for the
five-language rendering/storage checks and the remaining device review (the native-speaker review of uk, pl, de and be was accepted by the author on 2026-12-02, [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369); a second native-speaker read of the Polish text was done on 2026-12-06 (by the Polish-speaking tester of [playtest 5](PLAYTEST_5.md), reported by the author) and the Polish question is closed).

## Narrative boundary

The opening tells Kimeria's history and Edgard's departure without recipe or collection
instructions. The existing pre-boss conversation remains the place for the implemented
elixir requirements. The original DOS healer's seven-component remedy and trap warning are preserved in
[ORIGINAL_DOS.md](ORIGINAL_DOS.md) for a later narrative revision; this change does not
rewrite the current bargain or add ingredients. Portrait replacement in #90 must take
its character inspiration from the supplied DOS screenshots recorded there.

For the future campaign, required tablet fragments and optional ingredients/coins
have distinct roles; see [collection design](GAME_DESIGN.md#collection-and-elixirs).
The author has selected limited coins and a spending choice between boss elixirs
and additional fireballs, and it is built for the Forest ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)): the eleven coins of the
Forest pay the elixir's six (`coinPrice`, [D227](DECISIONS.md#d227-the-healer-asks-a-fixed-price-in-coins-of-the-whole-forest-2026-12-11-amends-d6)) and the fireballs' five (`fireballPrice`), so a hero who found every coin
buys both and a hero short of the elixir's ingredients still buys the fireballs. A second currency is unselected.
See [campaign economy](GAME_DESIGN.md#economy-proposals) and
[D18](DECISIONS.md#d18-directional-controls-steppe-double-jump-and-replay-target).

## Dialogue and choices

**Built ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903)):** every healer scene is a spread of the book, in the middle of a level too; the portraits, lines and input rules are those of D78 and D142.

Text appears at 38 characters/second. A fresh keyboard/gamepad button press or tap first
reveals the whole current line; the next fresh press advances. Held entry inputs and OS
key repeats are ignored. Opening choices never confirms a choice with the same event.

At choices, arrows/WASD or controller stick/D-pad move the selection. Enter/Space or the
active gameplay action keys confirm; controller A and gameplay action buttons confirm.
Navigation takes priority over confirmation, including the mirrored D-pad mappings.
Back takes priority over confirmation: the pad's B, which is also an action button, never chooses at a choice (D196).
Touch/mouse selects a choice directly. **Back** (#797, D196) shows the previous line of the same
conversation: Left, Backspace, the controller's B or D-pad left, or a tap on the lower left third of the screen (from the line's top down; not at the choices, which stand there).
Every other key, button and tap keeps advancing exactly as above, WASD included (D320).
The line returned to is whole at once (no typing again, the thread not tied again, no hand-over replayed;
a line already read is not typed again when going forward either). A Back press never also advances. It is spent without
effect on the first line, while the screen opens, at the choices (it never chooses) and once the conversation is finished.
The "back" arrow shows from the second line. All these inputs
feed `HealerDialogue.back()`; the press that opens the dialogue and the one that returns from the pause answer nothing (D164).
**Esc stays the pause key and nothing skips a conversation** (#798, D196): the opening book skips on Esc because it is
a story page, while a conversation is read line by line (one or two lines per tale since D188) and holds choices and hand-overs
that a skip would have to step over. Esc, the system Back, the controller's Start (D198) and the touch pause button open the pause menu in a tale,
at a choice and after a Resume alike (`KimeriaGameHealerInputTest`); the pause press never also advances. Start closes the pause menu again,
as it does in play. Only these open pause during the dialogue;
Resume returns to the same line/choice with held inputs suppressed. Pausing freezes typing.
Leaving the window does not pause the dialogue, which already waits for a press; the first frame back answers nothing (D164).
On pause ([D326](DECISIONS.md#d326-the-pause-is-a-page-of-the-book-the-room-becomes-an-ink-drawing-1224-2026-12-28-amends-d191-d208-d214-d217)) the left leaf turns to ink where it stands, Edgard's portrait in color, and the
pause menu takes the place of the words on the right leaf. The underlying gameplay room is never shown.

The checklist names Bat, Mushroom and the coins held of the price asked, with `[+]`/`[-]` markers
and a collected/total count; since D132 (#540) each item has its picture, since D318 a paper cut-out at 48 px in a row under the thread, faded when the item is missing. Refusal text distinguishes missing ingredients, insufficient
payment and both. If the recipe is incomplete, offer return or an unempowered fight;
return is the initial selection. On the first meeting, both recipe branches start with the
healer's account of the guardian blocking the path and Edgard's question. **The thread line (#773, D188, author-approved 2026-12-04):** if the player has not died yet (`firstDeathTold` false), the first meeting adds one healer line, `HEALER_TALE_THREAD_BOSS`, right after Edgard's question and before the ingredient, payment or ready line (line index 2; the meeting has one line more in every variant): "Before you go in, Edgard, let me tie a silver thread about your wrist, and I will hold the other end. If the night swallows you, I will draw it, and you will rise again at the path's edge." The thread draws in on that line over `HealerDialogue.THREAD_TIE_SECONDS`, exactly as on the first-death line, and is whole for the rest of the meeting and every later scene (paid, victory, boss retry). Opening the meeting with the line marks the first death as told and saves it at once (`SavedProgress.setFirstDeathTold`), so a later death in the boss fight opens no first-death line. Return meetings, a player who already died, and the paid scene do not get the line (`HealerDialogue.tiesThread`; `HealerDialogueTest`, `HealerThreadTest`, `KimeriaGameDeathTimingTest`). Three lines of the text box in all five languages. If the full recipe is secured, the healer then
acknowledges that everything is available and announces brewing, without a refusal/return offer. Advancing that announcement
consumes the recipe and drinks the elixir automatically; there is no redundant payment choice,
return or unempowered fight option on this branch. The chosen answer carries the arms and an ink
underline, as a chosen row of a menu page (D217). After payment, two lines acknowledge consumption and explain the encounter lock, followed
by a single fight choice. The author reviewed the wording in play and accepted it for the
test version (2026-10-20); replacement artwork review is recorded separately in
[portrait validation](PORTRAITS.md#author-review).

**Tale voice ([#371](https://github.com/jlogicgames/edgard_in_kimeria/issues/371), 2026-11-17).** Every pre-boss and
victory line is now in the tale voice of [TEXT_STYLE.md](TEXT_STYLE.md) (D74): the healer names "the guardian", never the
boss; the elixir makes the sword "strike three times harder" and does not touch "my fire" (the fireball, his gift); the
encounter lock is told with the silver thread (the elixir stays when the night swallows Edgard and fades when the guardian
falls); he names what is missing himself instead of pointing at the checklist; the paid line no longer narrates the
player drinking. A returning visit opens with Edgard's name, and the lock line closes with the sending-off "Go on". The
mechanics above are unchanged. The two retry lines are at most 152 EN characters (`HealerDialogueTest`); for every line what binds is that each page fits its leaf; how many lines each takes on a leaf is pinned in `HealerDialogueTest`.

**The fireballs' choice ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), #1118).** While the hero holds the fireballs' price (`fireballPrice`, 5) and has not bought them, the meeting gains ONE healer line, `HEALER_FIREBALLS` (tale voice, no number: "Edgard, I can give you my fire again, and a spark beyond what the road lets you keep, until the guardian falls. For it I ask as many coins as the fingers of one hand.", on two pages, approved by the author on 2026-12-18; the price is counted on the fingers, with no digit, as the elixir's is: "a hand of coins and one more"), and a choice of its own, `HealerDialogue.Choice.FIREBALLS` (`HEALER_BUY_FIREBALLS`, "Pay for the fire", the price after a colon: "Pay for the fire: 5"). It stands: (a) beside the elixir on the ready branch, where brewing is then a choice and no longer automatic, as `[Brew, Fireballs]`; (b) on the refusal branch, in the middle of three rows, `[Return, Fireballs, Fight]`, 84 px apart; (c) on the paid screen, before the single fight choice, `[Fireballs, Fight]`, which a purchase there turns back into `[Fight]` without replaying the hand-over. Buying on an unpaid meeting goes on with the same meeting from the line of what the coins left can still do (no greeting, question or thread again), and ends in the choice `[Brew, Fight]` when the elixir can still be paid for: the two purchases are separate (the author), so the elixir is never brewed by the press that ends the meeting, and the fight with the fire alone stays open. With nothing else to buy (the fireballs not on offer) the brewing is still automatic, as before. The meeting with the offer has one line more than before (six lines at most, `LONGEST_MEETING`). The coins held and the price are not on the checklist's count row, which is the elixir's; the choice carries its own price. A hero who cannot pay, or who has bought them, sees none of this and the meeting is as before.

The first unpaid pre-boss meeting uses the introduction above. After Edgard returns from a
collection trip, the healer greets him as a returning visitor and restates the existing Bat,
Mushroom and coins recipe before checking what he brought. The following refusal,
ready line and choices use the currently secured inventory. Later returns repeat this recognition
and check. Recognition belongs to the live `Level`: it survives collection return and room death,
but a full level restart or a newly loaded level begins with the first-meeting introduction again.
Preparation, paid acknowledgement and the post-victory guide do not count as meetings. The room save
keeps that the healer was met ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)).

## Recipe, payment and encounter boundary

- Require a secured Bat and Mushroom and the price in coins, the map's `coinPrice` (6 in `forest-4`), counted over every
  level of the Forest ([D227](DECISIONS.md#d227-the-healer-asks-a-fixed-price-in-coins-of-the-whole-forest-2026-12-11-amends-d6)). `forest-1` holds three coins, `forest-2` three, `forest-3` two and `forest-4` three, in its dens and caves: eleven in all (D305); the Bat lies in `forest-gorge` and the Mushroom in `forest-roots`, both rooms of `forest-4` (D262). Provisional
  pickups become secured at healer entry. A level with no price sells no elixir. Each pickup identity is counted once, including after repeated visits/deaths.
- **The fireballs ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227), #1118).** A level that writes `fireballPrice` (5 in `forest-4`; 0 or no line sells none) sells the boss fight
  a fourth fireball apart from the elixir: only the coins, no ingredient, once per boss encounter. Buying sets the stock to
  **four** whatever it held (0 to 3: a full refill and one more), takes the coins at once and raises the stock's capacity to four
  (a fourth icon in the HUD; refill pickups fill to four) until the boss is defeated, when the capacity is three again and a stock of four is cut
  to three. A hero short of an ingredient cannot brew but can buy the fireballs and fight; a hero with eleven coins and both ingredients buys
  both, in either order. Fireball damage is unchanged (2 energy, with or without the elixir) and the fight stays winnable with no coin. The
  choice is shown only while the hero can pay and has not bought them. Brewing is not blocked by the purchase: the six coins left pay for it.
- Consume Bat, Mushroom and exactly the price once; the surplus coins stay (five of them buy the fireballs, above).
  Remove the two inventory icons, immediately drink the elixir and acknowledge payment. The state is settled before the paid screen opens; D132 (#541) only adds the picture, and since [D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293) it is moved like paper by an invisible reader (no hand and no cursor is ever drawn). One figure moves at a time: the three cut-outs are lifted from their row in turn, carried in small hops with a slight tilt and set down on the healer's picture (0.55, 0.95, 1.35 s, 0.35 s each, a `handover` sound as each is set down), then the elixir is laid there and carried to Edgard's (1.8 s, 0.5 s, a soft green light, an `elixir` sound). As it is lifted the three ingredients melt away in small gold and green sparks (0.4 s, the sparks at most 0.5 s): they went into the brew, and only the elixir remains. What is set down lies still. Nothing waits for it, the pause freezes it, and with instant text the end is shown at once, the elixir alone with no sparks (one `elixir` sound). On the fairy piece (`HEALER_TALE_FAIRY`, the start of `forest-0`) the paper fairy lies by the healer's portrait, is carried to Edgard's, rocks twice as if still held and lies still until the tale closes.
  Spent artifact identities and the unique coin completion record remain separate from
  remaining inventory/currency. No duplicate brewing exists: the save of the boss's room keeps the payment and the elixir together (D226).
- The elixir strengthens physical sword strikes threefold ([D317](DECISIONS.md#d317-the-boss-elixir-makes-the-sword-three-times-stronger-2026-12-24-amends-874); fivefold before, tenfold before #874) against this boss only; starting/max
  energy stays 12. Magical fireballs always remove exactly 2 energy, with or without elixir.
  Six landed fireballs defeat the boss from full energy if ammunition is available.
  Each empowered hit emits 48 blood droplets instead of 32, with 1.8x thickness and 4x trails,
  and starts a 0.18-second room-bounded impact shake. The lethal hit retains its own blood and impact shake while
  cancelling the old attack shake. Normal hits, misses, body contact and stomps do not
  receive this empowered feedback. Existing completed boss-attack shakes remain unchanged.
- Choosing the fight commits the encounter. Until this boss is defeated, neither return
  to the healer/collection route nor progression to the next level is available, except through the offer below. Death
  retries this boss at full energy with the elixir still active; the pre-boss dialogue does not repeat.
  Boss defeat ends the elixir immediately. It never transfers to another level/boss. The same defeat ends the fourth fireball ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)): the capacity is three again and the stock is cut to three. A retry of the committed boss gives the four charges again (the stock restored at the room's entry is the four bought).
- **The offer after repeated deaths ([D183](DECISIONS.md#d183-after-repeated-deaths-in-the-boss-fight-without-the-elixir-the-healer-offers-the-way-back-763-2026-12-02-amends-d26), #763).**
  Deaths in the committed boss fight while the elixir is not drunk are counted (`world.BossRetryOffers`, owned by the live `Level`). After
  the 10th the healer opens where the first-death line opens (the black of the death fade, after the room is rebuilt; after a pit, on the
  rebuild frame) with `HealerDialogue.Kind.BOSS_RETRY`: `HEALER_RETRY_WEAK`, `HEALER_RETRY_GATHER`, then the choices
  `HEALER_RETRY_GO_BACK` ("Go back and gather", `Choice.GATHER`) and `HEALER_RETRY_FIGHT_ON` ("Fight on", `Choice.FIGHT_ON`), navigated
  exactly like the pre-boss choices. No checklist, no payment. "Fight on" keeps the lock and the next offer comes after 15 more deaths
  counted from the refusal, then 20, 25 and so on (+5 each time), never stopping. "Go back and gather" calls
  `Level.returnAfterBossRetryOffer`: the lock is lifted, Edgard goes back like a collection return (the way back, below), and the
  level's mutable world is rebuilt as authored (platforms, traps, levers, doors, carried objects, surviving monsters) while the secured
  loot (coins, ingredients, the coin count, fireball stock and refills) and the killed monsters stay as they are. He then walks forward
  to the usual pre-boss meeting (a returning visit); fighting again without the elixir restarts the count from 10. Deaths with the
  elixir drunk are never counted. The count and the schedule are run state: they restart on acceptance, on brewing, on Restart Level,
  New Game and on leaving the run or level, and are never written to the save.
- Restart Level restores the level-entry inventory/currency and rebuilds the entire level; the coins return to the level's start and the fireballs bought in the level are undone with them, as the elixir is (one bought before the level began stays, as its coins are gone already; [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)).
  New Game and level transition clear the effect. Continue opens the last room entered as a death in it would
  ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)): in the boss's room with the elixir if it was drunk and the coins paid; in the room
  before it, after a quit between payment and fight, with neither. The fireballs follow the same line: the room save carries a flag
  of the purchase (the optional 14th field of the `RoomSave` text, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)) and Continue in the boss's room gives the capacity of four and the stock
  of four back; a save without the field (an older one) reads as no purchase. The field says `1` for a purchase made in the level and `2` for one made before it began (the way back across levels): Restart Level undoes the first with its coins and keeps the second.

## The way back across levels and the thread's pull (#959, D262)

**Built, 2026-12-13.** The healer stands at the end of `forest-4`, 18 rooms long, and the Bat and the Mushroom lie in it, but the coins of the price lie mostly in the
levels before it. So the collection return (and the "go back and gather" of D183) no longer leads to the first room of the healer's level:

- `Level.wayBackWithinLevel` picks the last room of the healer's level from which what is lacking can still be gathered (an ingredient the hero does not hold and that lies there, or coins
  that still lie there); with nothing lacking it is the room of the healer, which stays the one the hero walks on from.
- When the coins that still lie in this level cannot make up the price (`forest-4` holds its caves' three coins, D283), `KimeriaGame.goBackAcrossLevels` leads into the nearest earlier level, to the last room
  from which they can. The run remembers every level it leaves, in the 13th optional field of `RoomSave`, `earlier` (the coins taken there, a mark that the level was recorded, the healer met and his price), so no coin
  is taken twice and Restart Level does not give one back. A level with no such mark (a save from before it; `forest-0` and `forest-1` were never written down) is never gone back to.
- **The thread's pull (the author, 2026-12-11).** When the healer has been met, the price is held and both ingredients are secured, the silver thread pulls the hero to the healer's room at the next
  main-route room he enters: the black of the death fade, no blow, no new art, text or sound, then the healer opens with the returning greeting. It never fires in a cave, on the way out of a
  cave, in the boss's room, at the healer or under the elixir, and the world stands still under it, so nothing can hit the hero during the pull. A level restart forgets a meeting held in that level.
- Tests: `KimeriaGameRoomSaveTest` (`theWayBackCrossesIntoAnEarlierLevelForTheCoinsStillMissing`, `theWayBackAcrossLevelsSurvivesAQuit`, `theSilverThreadPullsTheHeroToTheHealerWhenEverythingIsGathered`,
  `theSilverThreadsGreetingSurvivesAQuitDuringTheMeeting`, `theThreadPullsOnEnteringARoomNeverBesideACavesPortal`, `aWayBackThatFindsNoLevelWritesNothingIntoTheRunsMemory`),
  `RoomSaveTest.whatTheRunRemembersOfLevelsLeftBehindComesBackAndOldTextHasNone`, `RoomReplayTest.theWayBackLeadsToTheLastRoomThatStillHoldsWhatIsLacking`. Not yet checked in the running game: [#959](https://github.com/jlogicgames/edgard_in_kimeria/issues/959) (its "check in the running game" box).

## State policy

Leaving a room secures its pickups, enemy defeats and trap state. Healer entry and return
also secure the current room idempotently. Return teleports to the room the way back picks (below) with a
fresh idle hero and camera relocation; it does not invoke Restart Level. It saves, as every room entry does (D226).
Rooms are then traversed forward again. No free backward-room navigation is added. The one return that rebuilds the world is the
offer after repeated boss deaths (D183, above): it lifts the encounter lock and restores the mutable state of every room to authored,
keeping only secured loot and killed monsters; the table below describes the ordinary collection return.

| Content | Collection return / re-entry | Death in the active room |
| --- | --- | --- |
| Secured coins/artifacts | Remain absent, including paid ingredients | Remain absent |
| Fireball stock and refill identities | Keep stock and consumed authored IDs; never refill or respawn a secured charge | Restore room-entry stock and provisional refills together |
| The fireballs bought at the healer ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)) | Kept (the capacity of four and the stock) until the boss is defeated; no second purchase | The stock of the room's entry is restored, four after the purchase |
| New provisional pickups | Secured before leaving/returning | Roll back, including coin counter and artifact icons |
| Secured defeated enemies | Remain absent, even if their death animation had not finished | Remain absent |
| Surviving enemies | Resume retained position, direction, animation/AI and velocity with the new hero reference | Rebuilt at authored spawn/AI state; defeats from this attempt roll back |
| Bomb traps | Resume secured idle/warning/exploded state; warnings do not advance off-room | Restore the last secured trap snapshot; first-visit traps start idle |
| Moving platforms | Resume secured position, direction, animation and active state | Restore the latest secured state; first visit starts authored |
| One-shot falling / vanished platforms | Resume the latest secured position, phase, timers and removed state; warning light is reconstructed | Restore the latest secured snapshot; first visits begin authored |
| Triggers and levers | Recreated; each lever derives its display and action from its linked torch | Recreated |
| Portable tools, fixed torches, linked doors and actionable walls | Resume their latest secured logical/physics state | Restore the latest secured state; first visit starts authored |
| Static collision terrain and one-way platforms | Rebuilt from the authored descriptions | Rebuilt |
| Pickup sparks and rings, old explosions, platform warning particles | Discarded; never replayed from a previous visit | Discarded |

Falling platforms use the same one-snapshot-per-room rule as other mutable owners. A
collapsed platform (115, 5493 or 5494) of the canopy can make its one coin unreachable until Restart Level (it also held Mushroom 95 until [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) moved it to the side room `forest-fork-den`); this is
an accepted consequence of preserving the level as played (the return after repeated boss deaths, D183, is the exception:
it restores the platform). The mandatory canopy exit and
boss route must stay passable even when that optional route support is spent. Death restores
the latest secured platform state; first visits begin from authored state. A warning-phase
restore creates a fresh transient torch and never replays old particles. Other mutable room
owners also use one secured snapshot per room; each new secure replaces that entry. Removed
owners remain in the identity registry until capture, then are pruned from every live list
after restore. Inactive rooms do not update. Rebuilt levers derive their state from the
restored torch, and enemy support references are rebound to the new traversal graph.

A held carryable is released onto clear static collision support near its owning room's
authored entrance before securing. This removes the old hero reference while keeping the
tool available in that room after a transition.

The shipped forest has falling platform 115 at x=1568, y=240 and Mushroom 95 at x=1728, y=192 (map values, before the `SpawnPoints` -16 offset).
The real-input replay collapses 115, returns from the healer, and confirms the mandatory canopy exit remains reachable.
Since [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) Mushroom 95 no longer lies in the canopy (it lies in the side room of `forest-fork`; the healer's door was then the exit of `forest-brow`, and is the exit of `forest-flight` since the move to `forest-4`, D262),
and the replay asserts that no run of the canopy, spent platform or fresh, holds or collects it. A fresh Level restores the authored platform. Synthetic fixtures separately cover linked walls, escalators, falling
platform phases and shared target names; the `forest-1` wall trigger remains operable. No
map geometry or author art is changed for this feature.

Because a one-shot support can permanently close an optional pickup route until reset, its
warning and intended consequence must be clearly telegraphed during manual acceptance.
This ticket does not add a new UI or dialogue system; any additional teaching is separate
work.

## Local validation, 2026-10-16

The platform-rearm assertions in this dated room-state test record predate the accepted
D26 contract and are superseded for current design by D26/#158. Other results below remain
historical evidence only for the behavior and test version described at that date.

120 core tests pass. New regressions cover missing Bat/Mushroom/coins, combined refusal,
prior-level currency, empty authored coin sets, payment exactly once, separate completion
and inventory, encounter lock, effect expiry on defeat, retained effect on boss retry,
48/32 droplets and hit shake, fresh/held input, reveal/advance, safe choice navigation,
touch target separation and both languages.

Room-state tests cover repeated trips, live enemy retention, secured defeats during the
death animation, provisional pickups after a revisit death, warning/exploded bombs,
restored vanished platforms and linked wall/moving-platform switches. The burned-platform
fixture misses Bat, destroys its approach platform, returns and checks that the
platform, Bat and operable switch chain are restored on three collection trips while
secured coins stay absent. It is a state/geometry regression, not a human traversal test.

A separate real-physics replay on the shipped forest starts after enemies were defeated,
a bomb detonated and coins secured but Bat/Mushroom missed. Ordinary A/D/J/K input then
traverses both rooms and collects the artifacts, using the retained enemy/trap state and
rebuilt geometry. It repeats three trips without invulnerability, additional coin pickups
or duplicated artifacts, then pays the complete recipe. Initial revisit times are 14.78 s
(entry) and 5.13 s (canopy); later passes are 14.25 s and 5.00 s. These cover that specific
second-pass state, not first-time discovery or every possible surviving-enemy arrangement.

Desktop and TeaVM release builds pass. A temporary hidden-window libGDX harness, using
isolated preferences, rendered missing/ready/paid dialogue and both About pages in English
and Ukrainian (About was two pages then; #901 merged them into one). The full text of every dialogue line fits its actual baked font and box;
framebuffer images were visually inspected. About with controller instructions also fits
both handedness layouts in both languages (312-pixel content panel at 640x360). The harness is not part of the shipped game.
Only local checks were used, per the author's choice; no source was sent to Snyk.

## Room-state retention validation, 2026-10-24 (#158)

### Earlier validation, superseded platform policy

The first set of #158 checks used a platform-rearm rule that was later replaced by the
accepted “optional Mushroom may be missed until Reset Level” policy. Its 212-core-test, named
parameter, sprite-art, localization, desktop/web build results and browser handoff smoke
are historical evidence for that earlier revision, not validation of the final platform
snapshot behavior. The browser smoke did verify held-tool handoff with debug room skips and
F2 invulnerability; it did not exercise a full unassisted route. The separate 2026-10-16
results above predate #158 and remain historical as well.

### Final platform-preservation policy

The focused `RoomTest`, `RoomReplayTest` and `ArtifactInventoryTest` run passed **42 tests**.
It covers latest secured falling-platform warning and mid-fall snapshots, inactive-room
freeze, fresh transient warning-light reconstruction, removed-owner pruning and death
rollback. The real-input forest replay collapses platform 115,
returns from the healer, and reaches the mandatory canopy exit. (Written when Mushroom 95 lay on the ascent; since [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856) it lies in the side room of `forest-fork`, and the replay asserts that the canopy holds no Mushroom.) A fresh
Level restores the authored platform.
The full suite passed **213 core tests**, with zero failures or skips. The named-parameter,
sprite-art, five-language localization, `:core:check`, desktop JAR and TeaVM release-build
checks also passed. These are automated route/build checks, not a desktop/web human
playthrough. Manual fair-warning acceptance remains open.

### Speaker-region layout audit, 2026-10-24 (#156)

The baked-font regression now derives its spoken-line set from every typed `HEALER_` and
`EDGARD_` message key, excluding the three choice labels and the separate continuation hint.
Each catalog is measured against the view's computed two-thirds speaker region and the height
available inside the frame. The general localization layout test no longer repeats the older
full-width measurement.
**Superseded 2026-11-16 by D78 (#337):** the speaker regions are gone; every line is measured against the one
556 px text box and must take at most three of its four lines (`HealerDialogueTest`).
**Revised 2026-11-25 by [D142](DECISIONS.md#d142-the-dialogue-screen-stands-still-centred-names-an-even-text-box-a-darker-listener-616-amends-d78-d134-2026-11-25):** a line is 402 px wide and may fill all four lines; the cases that do are pinned.
**Replaced 2026-12-10 by the book ([#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)):** the words are pages of the right leaf, 24 px, 236 px wide, at most eight lines a page and two pages a line.

A temporary LWJGL preview used the shared `KimeriaGame` renderer, `HealerDialogueView` and
shipped baked font to capture 55 desktop frames at 1280×720 for the five catalogs. Each set
covers partial and complete text for both speakers, choices, paused partial text and choices,
the paid acknowledgement/lock and all three post-victory lines. The states were seeded by the
preview harness; this verifies presentation, not the input or gameplay transitions. Contact
sheets were visually inspected for wrapping, portrait highlights, alignment and pause layering.
The release TeaVM build passed. A Chromium smoke run against the TeaVM development build
covered English full healer text, partial then complete Edgard text, fresh-Return advancement
through refusal into choices, and Esc pause followed by Resume. The dialogue remained legible
without clipping, and Resume preserved the fully revealed line. The browser run did not cover
the other four catalogs, paid acknowledgement or post-victory guide; those presentation states
are covered by the five-language desktop captures and baked-font checks above. This is not a
native-speaker wording review (done later by the author for the final catalogs, 2026-12-02, #369; a second native-speaker read of the Polish text was done on 2026-12-06 (by the Polish-speaking tester of [playtest 5](PLAYTEST_5.md), reported by the author) and the Polish question is closed); existing browser observations remain in
[localization validation](LOCALIZATION_VALIDATION.md).

For #157, the updated desktop renderer displayed the returning greeting, recipe reminder and
current-inventory line in all five catalogs at 1280×720. The text stayed within each speaker's
two-thirds region, with portraits, speaker highlights and continuation prompt in their expected
positions. This presentation check is separate from the wording review of uk, pl, de and be (done 2026-12-02, #369).

The #157 TeaVM browser smoke covered English in IAB Chromium. A fresh game showed the original
first-meeting introduction; returning with no items showed the new greeting, missing-both
checklist and choices. The recipe reminder fit its two-thirds region. Pausing during partial
reveal and resuming retained the partial text, and a second collection return showed returning
recognition again on the third meeting. Debug room skips and invulnerability were used to reach
these scenes; this was not a full human route playthrough. The browser check did not cover the
other four catalogs, which were checked with the desktop renderer above.

### Author review completed for the test version (#73/#75)

The release acceptance checklist has moved to
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#dialogue-and-localization). Automated movement
and framebuffer checks retain their recorded scope.

Status (reported 2026-10-20): the author completed this review on keyboard and on a
physical gamepad, including the pre-boss healer and the post-boss guide scene, and
accepted that version for the test build. At that time the elixir was described as a sword
bonus; the later correction in #155 clarifies that it does not strengthen magical fireballs.
The left-handed layout was also checked on keyboard. Touch devices, and
the left-handed layout on touch (**Cancelled, D61**), and on gamepad, are deferred to the pre-release list.
The post-victory scene is implemented by #86 as described below.

## Author feedback, 2026-10-18

After the author's follow-up, the complete-recipe branch retains the opening guardian
introduction and Edgard's question, then acknowledges the full recipe and announces brewing.
A fresh advance after that fully revealed line pays and drinks automatically. Return and
unempowered fight choices appear only when the recipe is incomplete. The gold selected
label and both edge markers use the same renderer as ordinary menu buttons.

Further author feedback: remove the top Pause button; only Esc opens the dialogue pause
menu (Resume / Restart Level / Exit to Menu). Empowered hits now emit 48 droplets versus
32 normally, preserving a mix of large and fine drops. Latest author
tuning uses 1.8x droplet thickness, 4x trail length (up to 18 pixels), stronger crimson and
wider floor splashes for an unmistakable strength-elixir hit. Lifetime and cleanup remain
unchanged.

Pause background correction: Esc is processed before rendering the pause frame. The current
dialogue, including its exact revealed text and selected choice, is drawn into the existing
post-process buffer; the pause menu is rendered above it (since D326 the buffer is the drawing on the left leaf). A real libGDX render/input
check asserts that the world is never rendered or updated throughout dialogue/pause/Resume,
that text stays frozen on pause, and that Resume preserves the same dialogue state.
123 core tests and desktop/web builds pass.

## Post-victory guide scene (#86)

After the forest guardian's death animation, the hero's taking of the tablet's piece and his complete automatic exit,
`Level.victoryExitComplete()` gates a second meeting with the same healer. Defeat,
damage, boss retry and ordinary room exits do not open this scene. The same dialogue
model, portraits, speaker frames, font and reveal/advance input path are reused;
recipe/payment UI and fight/return choices are absent.

The three lines acknowledge the guardian's defeat and name the piece of the tablet he carries (`HEALER_VICTORY`, one line, [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123): "You carry the first piece of my tablet, and the road lies open."), Edgard notes
that darkness still hangs over the kingdom, and the healer promises to guide him
as the journey continues. The author approved this meaning on 2026-10-19. Since [D340](DECISIONS.md#d340-the-tale-goes-on-into-the-swamp-805-2026-12-31-amends-d199-d308) (2026-12-31) his last line, `HEALER_GUIDE`,
is also his parting words before the Swamp, two pages: the second piece is there, and its ground does not hold one who stands still.
They end this scene instead of opening one of their own, so the map follows with no second text. Text lives
in the five `assets/localization/*.json` catalogs, addressed by typed `Msg` keys;
no quest or explanation of the darkness is added; the Swamp is the one destination named.

A fresh final advance emits CONTINUE once. KimeriaGame then performs its existing
level completion: secures pickups, and, as `forest-4` is the last level, opens the map, where Edgard walks to the Swamp, and then
the ending instead of wrapping ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)). No save is written at dialogue entry,
and no dialogue/checkpoint flag is persisted; see [MVP.md](MVP.md).
Paused Restart Level still restarts the
outgoing level; Exit leaves its existing save untouched. Continue after exit follows
the previous completed-level save. Restart/Exit discard the conversation normally.

Input and Esc pause/Resume follow the pre-boss rules above, including frozen text,
dialogue-only pause background and held-input suppression. The new hero has no
victory-walk lock. See [post-boss validation](POST_BOSS_VALIDATION.md) for automated,
desktop and browser evidence. Deferred device and release checks are tracked in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md).

## Tutorial tales (#220, D41; cut into pieces by #773, D188)

The same dialogue system opens in fairy-tale language and with no named controls. Since
[D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)
([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773)) the nine-line start tale of D41 is gone: three **short tales** of
one healer line each are told in play (the fairy, the witch's traps, the fire gift), the silver thread is told on the first death, and the
four-line **farewell** is unchanged: when the last room's `Checkpoint` of `forest-0` is reached (praise, "you are ready" and a parting
blessing), after which forest-1 loads as before. They are scripted (`HealerDialogue.Kind.TALE_FAIRY`, `TALE_WITCH`, `TALE_FIRE`,
`TUTORIAL_END`, and `FIRST_DEATH` below): no checklist, no choices, one `CONTINUE`. Reveal/advance, the dialogue screen (D78), the arrows
and Esc pause are the ones described above; the game is in the HEALER state, so no level timer advances.

Each piece opens at most once per New Game run (consumed on opening) and is never repeated by death, retry, Restart Level or repeated
Checkpoint callbacks. The farewell and the fairy piece are run state, nothing saved: Continue never lands in `forest-0`, and legacy saves
skip it. The witch and the fire pieces are saved (below). Wording was approved by the author, 2026-12-04, and the pieces follow the card
below; see [D41](DECISIONS.md#d41-the-healers-tales-around-the-forest-0-tutorial) for the farewell and the rules that stay, and D188 for
the texts, the rules, what was played and what was not.

**Played (author, 2026-12-04, desktop):** the author played the build on desktop from New Game through every room up to the boss, and the fairy piece, the witch piece, the fire piece, the thread on the first death and the farewell were all fine. He then played the first pre-boss meeting, where the healer ties the thread for a player who has not died (`HEALER_TALE_THREAD_BOSS`), and it was fine too. The web build and touch were not played.

**Playtest 3 (2026-12-04, [PLAYTEST_3.md](PLAYTEST_3.md)):** the author decided to cut the start tale into pieces of one or two screens told where each subject is first used, so play starts at once. Built in two halves: the opening ([#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)): the book before `forest-0` is four leaves and no longer tells the three gifts; and the pieces below ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), D188), which are where the spark, the fairy and the thread are told.

### Short tales: the card ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), approved by the author, 2026-12-04; Built and played on desktop)

The nine-line start tale became three short pieces told in play, plus the thread told on the first death. A screen is one healer line; each piece is one screen. Author rules, 2026-12-04: **a piece never interrupts an action, so it opens only on a
change between rooms** (or at the black of the first death), never inside a room; **`forest-0`, the tutorial, holds only the
fairy**: the witch and the fire are told later, in `forest-1`; the pieces are spread out; the number of deaths does not matter.
Each piece opens once per New Game and the game is paused while it is open (`UiState.HEALER`). The English texts below were approved by the
author with the card; the uk, pl, de and be texts are in the catalogs.

| # | Piece (kind, key) | Opens | EN text (approved) |
| --- | --- | --- | --- |
| 1 | **The fairy** (`TALE_FAIRY`, `HEALER_TALE_FAIRY`) | At the start of `forest-0`, before the first room is played (where the start tale opened). The first lever is the first thing the player meets, so the third gift is told at once; she arrives with her twinkle as the piece closes (D82, unchanged). | "Listen, Edgard. I give you a fairy, one of the little lights the night could not put out. Reach for a thing, and she flies to it and lights it. Go on." (two pages in every language; English got its break with [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215), wording unchanged) |
| - | **Farewell** (`TUTORIAL_END`) | End of `forest-0`, unchanged (author: fine as it is) | 4 lines, the blessing in two pages (English got its break with [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215), wording unchanged); Edgard's line `EDGARD_TALE_READY` is reworded to "The kingdom still waits, healer. Am I ready for the road, then?" (author-approved 2026-12-04), since "Forgive my haste" answered the removed `EDGARD_TALE_NO_TIME` |
| 2 | **The witch's traps** (`TALE_WITCH`, `HEALER_TALE_WITCH`) | On the change from `forest-1-escalators` (room 3) into `forest-1-traps` (room 4 of 12), the trap course (Tiled property `tale=witch` on that `Room` object). Three rooms of `forest-1` played, the thorns, the branch and the stump long since met, so the piece lists none of them (#868); told whether or not he has died. | "Edgard, the wicked witch has sown this wood with traps. Keep quick feet. Go on." |
| 3 | **The fire gift** (`TALE_FIRE`, `HEALER_TALE_FIREGIFT`) | On the change from `forest-1-climb` (room 8) into `forest-1-route` (room 9 of 12; `tale=fire` on that `Room` object): five rooms after the witch, and after the first refill (room 1) and the first ranged monsters (room 6). | "Edgard, the spark that leaps from your hand is my own fire. The sparks you find on the road are the same, but it is not endless.\n\nSpend it as you would your last bread, and bring me the coins you find: before the guardian I will trade them for more of my fire." Since [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227) the second page also hints that coins buy more fire (the fireballs sold before the boss), so that the player has a reason to look for them. The words fit the single spark a new game starts with ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27)) and did not change: "the spark that leaps from your hand" is that one, "the sparks you find on the road" are the refills. |
| 3b | **The wolf dens' pits** (`TALE_DEN`, `HEALER_TALE_DEN`, [#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995)) | On the change into `forest-teeth` (forest-3; `tale=den` on that `Room` object), the first room with a den pit; the key is `den-tale-told`, and a save without it counts as told only when the run is already past forest-3. It names no page and no treasure: players find out. | "Edgard, some of the pits in this wood are no graves. Where roots hang down and bones lie pale in the dark, a wolf den waits below. Leap in, if you dare. Go on." |
| 3c | **The healer's tablet** (`TALE_TABLET`, `HEALER_TALE_TABLET`, [#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)) | On the change into `forest-flight` (forest-4, the room before the boss; `tale=tablet` on that `Room` object), not at the healer's door, which is that room's exit and carries the elixir offer; the key is `tablet-tale-told`, and a save without it counts as told only when the run is already past forest-4 (the last level, so never). | "Edgard, you do not walk this road for nothing. The witch broke my tablet in four and hid the pieces in Kimeria.\n\nThe guardian ahead keeps one, a part of what lifts the curse. Take it from him. Go on." (two pages; author-approved 2026-12-18, shortened to fit the dialogue page of 8 lines) |
| 4 | **The thread** (`FIRST_DEATH`, `HEALER_FIRST_DEATH`; or `HEALER_TALE_THREAD_BOSS` in the first pre-boss meeting) | The first death of a New Game run, at the black of the death fade (D81, the order unchanged); for a player who has not died by the boss, the first pre-boss meeting ties it instead (author-approved 2026-12-04), once, whichever comes first. | "I tied a silver thread about your wrist, Edgard, and I hold the other end. The night swallowed you, so I drew it, and you rise again at the path's edge. Go on." (3 lines in all five languages, pinned by `HealerDialogueTest`; was 2) |

One screen before play (nine lines before), then nothing until the witch piece. Removed with the start tale: `HEALER_TALE_ROAD`,
`EDGARD_TALE_NO_TIME`, `EDGARD_TALE_UNDERSTOOD`, `HEALER_TALE_FAIRIES`, `HEALER_TALE_LIFT` and `HEALER_TALE_THREAD` (the last is merged into
`HEALER_FIRST_DEATH`); the handles, the lift and the stone are taught by the rooms' own hints and play. Pieces 2 and 3 are told after he has
used the thing for many rooms, so they name it as a gift he already knows, not as a warning of what is coming.

**As built:** the Tiled property `tale` on the `Room` object that is entered (the maps of `forest-1`: `witch` on `forest-1-traps`, `fire` on
`forest-1-route`, `forest-flight` with `tablet`) names the piece, and it opens only on a room change (`KimeriaGame.enterNextRoom`, under the black or the ripple, as the
pre-boss meeting does), so none can open during a fall or a swing. `tale` is not an element and needs no registry row
([ROOM_CARDS.md](ROOM_CARDS.md)). The fairy piece keeps the slot of the old start tale in `beginLevelPlay`.
A piece keeps the room fade and resumes it when the piece closes (the room is already built); the pre-boss meeting is unlike it and cancels the fade.

**The book, not the healer, at the silent seam ([D192](DECISIONS.md#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41), [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776)).** The healer speaks at three beats (the farewell after `forest-0`, the meeting before the guardian, the victory) and no more are added between levels: each level whose end has no healer scene, `forest-1`, `forest-2` and `forest-3`, tells a two-leaf spread of the book instead ([D293](DECISIONS.md#d293-every-silent-seam-of-the-forest-has-a-spread-2026-12-16-amends-d192)) ([STORY.md](STORY.md#the-book-at-the-seams--accepted-2026-12-04-776-d192)). The healer is the voice for the moments between him and Edgard; the book is the voice for a place and its guardian. The spread opens on entering a room of its level (`forest-1-tree`, `forest-swing`, `forest-wolfrun`; `tale=chapter`, [D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)), where no healer piece stands, so it never stacks on a healer scene, and it adds no healer line, key or choice.
**Saves, a change from the issue:** the witch and the fire are told in `forest-1`, where Continue lands, so a told set held only in run
state would repeat them after Continue. They are saved like the first-death line (D81): written at once when the piece opens
(the `Settings` keys `witch-tale-told` and `fire-tale-told`), New Game writes them false, a save without
the key counts as told (legacy saves), so `SavedProgress` gains two flags. The fairy piece stays run state (Continue never lands in
`forest-0`); Restart Level replays rooms but never repeats a piece already told.
**Told pieces and the reader ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), [D191](DECISIONS.md#d191-the-pause-menu-keeps-the-tale-so-far-775-2026-12-04-amends-d133-d186)):** the pause menu's "Tale so far" shows again every spread of the book the run has been told (the whole book since [D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199): what has not been told is a torn-out leaf). The healer's pieces of [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773) (D188) are pages of that book since [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215): the fairy 5 and 6, right after the opening, the silver thread 7 and 8 (with the words the player heard, at the first death or before the boss), the farewell 9 to 13, the witch 14, then, past the lore pages, the fire 23 and 24, the dens 29 and 30, the tablet 33 and 34, out of 36 (the order is [D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328)). A piece is held from the moment its scene opens, read or skipped, and its words' leaf shows its number while it is told. The trade before the boss, the offer after repeated deaths and the victory's words are no pages. The reader is never opened from a conversation: it opens from the pause menu, also while a conversation is paused behind it. Since [#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904) three of its pages carry a child's drawing in the margin, once found (D217), and since [#1181](https://github.com/jlogicgames/edgard_in_kimeria/issues/1181) the two leaves of the Forest chapter carry one each, once the chapter has been told.

## First-death line (#341, D81, D188)

The same screen opens once per New Game run after Edgard's first death, with one healer line,
`HEALER_FIRST_DEATH` ("I tied a silver thread about your wrist, Edgard, and I hold the other end. The night swallowed you, so I drew
it, and you rise again at the path's edge. Go on."). Since D188 it is the line that ties the thread: the start tale no longer
explains it, so this line carries the whole image (`HEALER_TALE_THREAD` is merged into it and removed), and the dialogue screen shows no
thread until it is told, in any conversation; it draws in on this line (`HealerDialogue.THREAD_TIE_SECONDS`) and stays in every later conversation. It
is scripted like the tales (`HealerDialogue.Kind.FIRST_DEATH`: no checklist, no choices, one `CONTINUE`) and opens at the black of the death
fade, after the room is rebuilt (after a pit, on the rebuild frame); "next" returns to play and the fade-in continues. It is consumed on
opening. Unlike the fairy piece it is saved at once (`Settings.KEY_FIRST_DEATH_TOLD`), because a death can come after Continue: New Game
writes it false, the line writes it true, a save without the key counts as told. Never on a later death, Restart Level or a collection
return, which is not a death. The fifth death in a room (a cave counts as its own) shows the little reader's page instead, once per room, a drawing and "No! Not like that!"
([#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904), D217, D276; see GAME_DESIGN.md). A player who reaches the first pre-boss meeting without dying is told the thread there instead (`HEALER_TALE_THREAD_BOSS`, see "Dialogue and choices"), which also marks it told, so a death in the boss fight does not open this line. It takes three lines of the text box in all five languages (two before D188). Rule and measurements:
[D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16) and
[D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82).

## Ingredient rename (D43, #229)

The optional ingredients are Bat and Mushroom (formerly Chicken and Key); the rules above are
unchanged. Level property: `ingredients=BAT,MUSHROOM`. Legacy saves load as before because the
inventory is run-only.
