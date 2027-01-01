# Documentation

Start with the [project overview](../README.md), then choose the question you need
to answer below. The full campaign design and the current two-level test build have
different scopes; a design decision is not evidence that a feature is implemented.

## Reading order and document roles

| Document | Purpose and scope |
| --- | --- |
| [Full game design](GAME_DESIGN.md) | The remake's intended experience, stage → level → room structure, four-stage campaign, player tools, collection and progression. Distinguishes author decisions from proposals and open questions. Start here when designing the expanded game. |
| [Development roadmap](ROADMAP.md) | Working sequence: mechanics MVP for the four stages → campaign production and first external playtests → release completion. Defines outputs and exit criteria, with links to existing tasks. |
| [First external playtest](PLAYTEST_1.md) | Feedback of the first external playtest (2026-11-15), its analysis, the author's decisions and the follow-up issues #335-#352. |
| [Second external playtest](PLAYTEST_2.md) | Feedback of the second external playtest (2026-11-21), its analysis, the author's decisions and the follow-up issues #531-#562 (umbrella #563). |
| [Third external playtest](PLAYTEST_3.md) | Feedback of the third external playtest (2026-12-04, Android app), its analysis, the author's decisions and the follow-up issues #771-#777. |
| [Fourth external playtest](PLAYTEST_4.md) | Feedback of a fourth round (2026-12-04, web build of 2026-12-03, Ukrainian): the dialogue's wording, controls and thread glint, and the leg-hold trap's look; its analysis and the open issues #796-#800. |
| [Fifth external playtest](PLAYTEST_5.md) | Feedback of a fifth round (2026-12-06, web build in Chrome on Windows, Polish): the witch tale, a level and room label, the side rooms (portal, a way back, caves) and the elixir; its analysis, the author's decisions and the issues #868-#874 (umbrella #875). |
| [Sixth external playtest](PLAYTEST_6.md) | Feedback of a sixth round (2026-12-09, web build, Ukrainian): the art style, the menus (On/Off, key list, Controls, Accessibility, About), the pause overlap, menus as a book, a second plan for the story, and the author's CGA and CRT modes; its analysis, the author's decisions and the issues #899-#905 (umbrella #906). |
| [Seventh playtest](PLAYTEST_7.md) | The author's own run of the longer Forest (2026-12-11, desktop, gamepad, Russian): not hard enough yet, too quick, too alike; the measured flat routes, floor traps and repeated rooms, the author's decisions (a jump rule, a shape rule, longer rooms) and the issues #971-#975 (D270). |
| [Eighth playtest](PLAYTEST_8.md) | Feedback of an eighth round (2026-12-11, web build of 2026-12-10, PC browser, Ukrainian): a game to unwind with, a bit easy; keys named once, volume levels, finds counted at the level end, sharp giant leaves, tall caves; its analysis, the author's decisions and the issues #969, #970, #979-#981 (D273). |
| [Ninth playtest](PLAYTEST_9.md) | The author's own timed run of the whole Forest (2026-12-17, desktop, keyboard, Russian): 50:52; a bough missing, ten roots too loud, brambles in the stone, two empty shelves, and a Forest that does not grow harder; its analysis, the answers to two questions the issues #1098-#1105 and #1013 (D299), and what was decided and built after it (D300; about 81 minutes forecast for the amounts chosen). |
| [Tenth playtest](PLAYTEST_10.md) | The author's own run of the whole Forest on an iPhone (2026-12-19, web build, touch, Polish): 1:15:26 to the victory; hard and not boring, both wolf dens right; no owls or magpies in caves, a greater wave for the tablet's piece; its analysis, the author's decisions and the issues #1165-#1167 (D311). |
| [Eleventh playtest](PLAYTEST_11.md) | The author's own run of the whole Forest on a macOS desktop (2026-12-22, Polish): 1:34:50; no torches in the forest, more harmless honey fungi and flowers, a child's drawing on the Forest chapter, the healer's button without "boss"; its analysis, decisions and issues |
| [Twelfth playtest](PLAYTEST_12.md) | An external player on the web build, in Ukrainian, with a keyboard (notes of 2026-12-26 and 2026-12-27): the menus, the book, the tutorial and the map; the pause becomes a page of the book, the healer's words can be read again, a lever answers with a wave of light in the grass; its analysis, decisions and issues |
| [Thirteenth playtest](PLAYTEST_13.md) | An external player on the web build, with a keyboard (notes of 2026-12-29): Esc in full screen, the book's page numbers, the room label, sprites that were not recognised, the fireballs, `forest-1` and `forest-2`; its analysis, decisions and issues |
| [Fourteenth playtest](PLAYTEST_14.md) | Notes passed on by the author (2027-01-01, Ukrainian): the magpie's throw, the binding under the last torn page and a drawing on it, the debug view of collision zones and a list of the debug keys; its analysis and issues |
| [Gameplay reference](GAMEPLAY.md) | How the current test build plays: controls, room flow, artifacts and the forest elixir. Start here when playing or checking existing behavior. |
| [Two-level MVP](MVP.md) | The accepted existing test-version scope, campaign order, ending and save compatibility. Distinct from the upcoming mechanics MVP in the roadmap and from the full campaign. |
| [Design decisions](DECISIONS.md) | Accepted campaign decisions and rationale, including D26's observe-plan-commit rule, death, retries, input, hitboxes and saves. Accepted entries may describe planned behavior; consult implementation documents for status. |
| [Story and recurring characters](STORY.md) | Established world facts, the healer's role, implemented appearances and unresolved narrative details. |
| [Asset inventory](ASSET_INVENTORY.md) | #189: every asset group with its source, evidence and disposition, third-party material that stays or is gone, and the rows still open. |
| [Original DOS references](ORIGINAL_DOS.md) | Historical story, screenshot transcriptions and character references. Source material for the remake; historical mechanics and region order are not automatically remake requirements. |
| [Original DOS traps](ORIGINAL_TRAPS.md) | #188 evidence (closed): the original game's traps, collectibles and HUD from the author's screenshots and notes, and the adaptation the author accepted (D42, built; current cards in TRAPS.md). Historical evidence, not remake requirements. |
| [Directional actions](DIRECTIONAL_CONTROLS.md) | #95/#175 controls, close pickup reach, contextual reminders, carrying/fireball refills and capacity HUD, recovery and dependencies. |
| [Rooms in Tiled](ROOMS.md) | Map authoring, room transitions, retry/rollback rules, replay budgets and measured routes. |
| [Rollback verification](ROLLBACK_VALIDATION.md) | #100 test and Chrome results; separate F4 defect #170. |
| [Forest boss](BOSS.md) | The implemented forest encounter: attacks, balance, hit feedback, retry and completion rules. Its values do not automatically apply to future bosses. |
| [Style system](STYLE_SYSTEM.md) | Entry point to keeping the game in one style (D75): the six design principles, which document, gate and skill own text, traps, rooms, sizes, effects, sound and art, the card-first order of work, and the gates and hooks. |
| [Trap design system](TRAPS.md) | D71: the visibility rule, the card template, the catalogue the gate reads and every trap's card. |
| [Room cards](ROOM_CARDS.md) | D72: the card format, the element registry and the index of rooms in play order; each card is its own file in `docs/rooms/`; the novelty audit. |
| [Cave drafts](FOREST_CAVES_DRAFTS.md) | The drafts of the Forest's caves (four with a page, four new hell dens, three empty), and the treasure table of the whole Forest, for the author's approval ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)). |
| [Forest plan](FOREST_PLAN.md) | D219: the room-by-room plan of the longer Forest (`forest-2` to `forest-4`, all built), where rooms, coins, ingredients and pages go, and where the plan meets older rules. Approved by the author, 2026-12-11; [room cards](ROOM_CARDS.md) (one file per room in `docs/rooms/`) record what is shipped. |
| [Swamp, level 1](SWAMP_1.md) | D338: the ground, monsters, traps, fern flower, rain and the 12 rooms of `swamp-1`. |
| [The beaver's lodge](SWAMP_LODGE.md) | D355: the Swamp's side room and its rising water: why the first lodge is as built, and ideas for the next ([#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)). |
| [Swamp weight card](SWAMP_WEIGHT.md) | Ideas kept for `swamp-2` and later, not approved: the pair of hummocks, the stone as a weight, and three trial rooms. |
| [Text style](TEXT_STYLE.md) | D74: voices, limits, glossary and the gate for player-facing strings; the findings behind it are in the [text audit](TEXT_AUDIT.md). |
| [Sound direction](SOUND_DIRECTION.md) | How the crude voice-synth sound effects are generated, auditioned and wired. |
| [Art direction](ART_DIRECTION.md) | Accepted remake/remaster direction: preserve the original artist's style while improving color, detail and naturalness; references for future artwork. |
| [Dialogue portraits](PORTRAITS.md) | Editable PNG locations, replacement instructions, desktop/web validation and separate author artwork approval for #90. |
| [Forest healer](HEALER.md) | The implemented encounter: dialogue, recipe/payment, collection returns and the detailed state retention/reset table. |
| [Development and implementation](DEVELOPMENT.md) | Build/run instructions, architecture, persistence backends, assets and troubleshooting. |
| [Named parameters](NAMED_PARAMETERS.md) | Ownership of tuning/geometry, authored tables and automated checks |
| [Translation catalogs and fonts](LOCALIZATION.md) | Editing/adding translations, message context, strict validation, glyph coverage and font regeneration. |
| [Localization validation](LOCALIZATION_VALIDATION.md) | Dated #85 test, desktop/browser rendering and persistence evidence, with human/device review limits. |
| [Pre-release TODO](PRE_RELEASE_TODO.md) | Outstanding release acceptance checks and how to record completion. This is the active release checklist. |
| [Project skill validation](SKILL_VALIDATION.md) | Dated evidence from the project-skill validation pass, with its limits. |
| [Post-boss guide validation](POST_BOSS_VALIDATION.md) | Dated evidence for the boss exit → healer → next-level boundary and dialogue styling. |

## Find a topic

| Question | Primary reference | Related detail |
| --- | --- | --- |
| What game are we building? | [Full game design](GAME_DESIGN.md) | [Original story](ORIGINAL_DOS.md#supplied-original-story-spelling-and-punctuation-normalized) |
| What should we build next, and when do playtests begin? | [Development roadmap](ROADMAP.md) | [Mechanics MVP](ROADMAP.md#mechanics-mvp), then [campaign and first playtests](ROADMAP.md#campaign-and-playtests) |
| Where are the roadmap implementation tasks? | [GitHub tracking](ROADMAP.md#github-tracking) | Every roadmap checkbox has its own English issue; #95 is reused and #97–#145 cover the other 49 items |
| How do stages, levels and rooms differ? | [Campaign structure](GAME_DESIGN.md#campaign-structure) | [Current map/room authoring](ROOMS.md#authoring) |
| What happens after death? | [D3: room retries](DECISIONS.md#d3-death-resets-the-current-room-and-respawn-is-instant) | [Transition and retry](ROOMS.md#transition-and-retry), [state policy](HEALER.md#state-policy) |
| Can an optional route stay spent, and what must remain reachable? | [D26: observe, plan and commit](DECISIONS.md#d26-observe-plan-before-committing) | [Campaign design](GAME_DESIGN.md#observe-plan-and-commit-d26), [room-authoring contract](ROOMS.md#puzzle-platformer-authoring-contract-d26) |
| How short should a retry be? | [Replay budget: 5 to 10 seconds, 20 at most](ROOMS.md#replay-budget-70) ([D218](DECISIONS.md#d218-ordinary-rooms-are-short-5-to-10-s-mastered-about-12-a-level-2026-12-10-amends-d3-d19)) | [Recorded routes under original criteria](ROOMS.md#current-replay-measurements-after-removing-bat-slow-motion) |
| How long is first-time learning or the whole campaign? | [Pacing and duration](GAME_DESIGN.md#pacing-and-duration) | [D19: about 60 seconds of first learning](DECISIONS.md#d19-test-a-20-second-replay-and-60-second-first-learning); a hypothesis, not a measured genre average |
| What is decided about wind, ladders and jumps? | [Movement progression](GAME_DESIGN.md#wind-and-ladders) | Double jump from the Steppe is accepted in [D18](DECISIONS.md#d18-directional-controls-steppe-double-jump-and-replay-target); the wall jump was removed ([D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)) |
| What survives closing the game? | [D8: automatic level saves](DECISIONS.md#d8-main-menu-has-continue-and-new-game) | [Persistence implementation](DEVELOPMENT.md#game-state-progress-and-saves), [MVP compatibility](MVP.md#state-and-compatibility) |
| How will ranged ammunition reset? | [Full-game death and saves](GAME_DESIGN.md#death-and-saves) | [Existing pickup rollback](ROOMS.md#transition-and-retry); [current ranged stock](DIRECTIONAL_CONTROLS.md#objects-projectiles-and-recovery) |
| What must the player collect? | [Campaign collection design](GAME_DESIGN.md#collection-and-elixirs) | [Current optional artifacts](GAMEPLAY.md#optional-artifacts), [existing D6](DECISIONS.md#d6-collectables) |
| What is the coin-spending choice? | [Campaign economy](GAME_DESIGN.md#economy-proposals) | Limited coins: elixir (6) and a fourth boss-fight fireball (5) are built for the Forest (D304); crystals and other purchasable upgrades remain unselected |
| How do the healer's payment and collection returns work now? | [Recipe and encounter boundary](HEALER.md#recipe-payment-and-encounter-boundary) | [State policy](HEALER.md#state-policy) |
| What are the controls? | [Current controls](GAMEPLAY.md#controls) | [Full-game player tools](GAME_DESIGN.md#player-tools), [left-handed layouts](DECISIONS.md#d9-left-handed-mode-swaps-the-key-bindings-and-mirrors-touch) |
| Where is the approved directional control scheme tracked? | [GitHub #95](https://github.com/jlogicgames/edgard_in_kimeria/issues/95) | [D18](DECISIONS.md#d18-directional-controls-steppe-double-jump-and-replay-target); implemented dispatch; [test evidence and dependencies](DIRECTIONAL_CONTROLS.md) |
| How do hits, stomps and traps stay fair? | [Hitbox conventions](DECISIONS.md#d10-hitbox-and-collision-conventions) | [Trap rules](DECISIONS.md#d7-traps-are-deterministic-puzzle-elements), [assist](DECISIONS.md#d11-assist-mode-a-deliberate-exception-to-d1) |
| How does the current boss work? | [Forest boss](BOSS.md) | [Balance values](BOSS.md#balance-values), [retry and completion](BOSS.md#retry-elixir-and-completion) |
| Which visual effects are planned, and from where? | [Effects from pixelfx](ART_DIRECTION.md#effects-from-pixelfx-plan-2026-11-16-396) | [#396](https://github.com/jlogicgames/edgard_in_kimeria/issues/396) and its per-world sub-issues #397–#402 |
| What is established about the story and portraits? | [Story](STORY.md) | [DOS story and portrait references](ORIGINAL_DOS.md), [original traps](ORIGINAL_TRAPS.md), [editable portrait assets](PORTRAITS.md), [art direction](ART_DIRECTION.md) |
| How do I build, run or edit maps? | [Build and run](DEVELOPMENT.md#building-and-running) | [Live editing](DEVELOPMENT.md#live-editing-gradlew-rundev), [map authoring](ROOMS.md#authoring) |
| What still needs release validation? | [Pre-release TODO](PRE_RELEASE_TODO.md) | [Skill evidence](SKILL_VALIDATION.md), [post-boss evidence](POST_BOSS_VALIDATION.md) |
| How do I keep new work in the game's style? | [Style system](STYLE_SYSTEM.md) | [Skills index](../.agents/skills/README.md), [AGENTS.md](../AGENTS.md) |
| How is design maintained during development? | [Design maintenance](GAME_DESIGN.md#design-maintenance) | [D17](DECISIONS.md#d17-maintain-the-game-design-throughout-development) |
| What sources support the reference-game comparisons? | [Research references](GAME_DESIGN.md#research-references) | Distinguishes manuals, developer descriptions and player/guide evidence |

## Using and updating these documents

The design is a living document. Follow the
[maintenance workflow](GAME_DESIGN.md#design-maintenance) when a design decision,
implementation change or playtest changes an agreed rule; see also
[D17](DECISIONS.md#d17-maintain-the-game-design-throughout-development).

Use the [roadmap](ROADMAP.md) for the current work sequence and exit criteria.
Update it alongside the design when prototype or playtest results change the plan;
do not confuse the existing two-level test MVP with the upcoming mechanics MVP.

- Use the full game design for the expanded campaign's agreed direction. Use the
  gameplay reference, MVP and encounter documents to establish what the test build
  currently does. In particular, required tablet fragments and optional ingredients
  belong to the future campaign; the current Bat/Mushroom recipe remains documented
  as current behavior.
- Read the decision log and the relevant topic document together before changing an
  existing rule. A new campaign direction does not silently change an implementation
  contract. Resolve any conflict explicitly when specifying the implementation.
- Keep proposals and open questions visibly separate from author decisions. Keep
  implementation status separate from acceptance and validation status.
- Update a rule in its owning document and link to it elsewhere. Avoid creating
  another full copy of the same rule in a validation report or a technical guide.
- Validation reports record what was checked at a particular time. A deferred check
  is still outstanding; dated evidence does not replace the active release checklist.
- Add new documents to this index, with their purpose, scope and relevant topic links.
