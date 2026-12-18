# Pre-release TODO

**Status — deferred by the author, 2026-10-20.** Run this acceptance pass after the
planned gameplay mechanics have been added, before preparing a release. It is too early
to perform the full release pass now. The current implementation/review stages in the
source documents are complete for the test version; these future checks do not keep them open.
Unchecked items below mean deferred work, not a failure or a claimed pass.

This is the single list for deferred release checks formerly scattered across
[BOSS.md](BOSS.md), [HEALER.md](HEALER.md), [ROOMS.md](ROOMS.md), [MVP.md](MVP.md),
[POST_BOSS_VALIDATION.md](POST_BOSS_VALIDATION.md), [SKILL_VALIDATION.md](SKILL_VALIDATION.md)
and [STORY.md](STORY.md). Their completed test results and limitations remain historical
records. This defers the broad release acceptance pass; focused regression checks for
new changes and the existing design contracts still apply during development.

The [roadmap](ROADMAP.md) separates prototype checks, first external playtests
during campaign production, and this final release acceptance pass. Early playtests
do not wait for every campaign room or every item in this checklist to be finished.

## Starting the pass

- [ ] Confirm the planned mechanics are implemented and identify the release revision.
  Update affected expectations below against the agreed design before testing.
- [ ] Set `KimeriaGame.TESTER_TOOLS` to false ([D222](DECISIONS.md#d222-every-build-handed-out-is-a-testers-build-2026-12-11-amends-d178-d208-and-the-release-contract-of-153)) and check that the release builds show no FPS counter and ignore the debug keys.
- [ ] Run the core tests and build desktop and release web output:
  `./gradlew :core:test buildDesktop buildWeb`. Record actual results for that revision;
  historical test counts are not release evidence.
- [ ] Use isolated test saves/preferences. Record build, OS/browser, device/controller,
  language, handedness and assist settings for each run. Use normal play with
  invulnerability off for acceptance; record any developer-shortcut diagnostic separately.

## Devices and controls

Sources: [MVP](MVP.md#validation), [post-boss validation](POST_BOSS_VALIDATION.md),
[skill audit limits](SKILL_VALIDATION.md#limits-and-cleanup), [healer](HEALER.md).

- [-] **Cancelled (D61): will not be implemented.** (original text kept below)
  *Android:* the app of [D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61) has its own phone check ([#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623), Pixel 3a XL, Android 12: full screen, rotation, intro, a room, pause, restart, saved progress); it did not itemise this item or the four after it (handedness layouts, bar sizes, sharpness and frame rate, control art, mobile-browser layout), so they stay cancelled.
  Play on a real touchscreen with simultaneous movement/jump/attack touches, in both
  handedness layouts. Check mirrored drawing and hit areas, separate dialogue choices,
  reveal/advance and pause/Resume. Mouse clicks do not establish multitouch behavior.
  Include the top-centre pause button ([#259](https://github.com/jlogicgames/edgard_in_kimeria/issues/259), D52):
  it must open the pause menu in play and in healer dialogue, in portrait and landscape, be easy
  to hit with a thumb, and Resume / Restart Level / Options / Main menu must all work by touch.
  The author reported on 2026-11-07 that the button works on a real iPhone; the cases listed
  here were not itemised, so keep this open until they are (tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)).
- [-] **Cancelled (D61): will not be implemented.** (original text kept below)
  Landscape touch layout (D56, [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226)): **iPhone Safari OK (author, 2026-11-07).** Still to check on a real Android phone
  and a tablet ([#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)): the picture is
  centred and slightly smaller (about 8% on an iPhone without toolbars, 25% on a 16:9 window), bars on both sides,
  stick and buttons completely inside them and comfortable, nothing over the picture, pause button easy to hit, both handedness modes.
- [-] **Cancelled (D61): will not be implemented.** (original text kept below)
  Sharpness (D57, [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226)): **iPhone Safari OK (author, 2026-11-07): text and pixel art are sharp.** Still to check on a real Android phone ([#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)): the same in portrait and landscape (compare `docs/references/mobile-sharpness-*-before-after.png`); and the frame rate on a mid-range phone with the canvas at about 3 M physical pixels (not measured on any device; see also [#265](https://github.com/jlogicgames/edgard_in_kimeria/issues/265)).
- [-] **Cancelled (D61): will not be implemented.** (original text kept below)
  Touch control art (D55, [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226)): **light controls accepted on a real iPhone (author, 2026-11-07).** Still to check on a real Android phone ([#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)): stick, Fireball,
  Sword/Action, Jump and pause button are easy to see on the dark strip / side bars and over the picture
  (16:9, 4:3), button pictograms (D138: sword, flame, stone, jump arrow; no text on the buttons) readable, pressed state (amber) obvious, in daylight and in a dark room.
- [-] **Cancelled (D61): will not be implemented.** (original text kept below)
  Mobile browser layout and wake lock ([#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), D53): **real iPhone, Safari tab: portrait and landscape layouts OK and the screen stays on during play (author, 2026-11-07).**
  Fullscreen and the Add to Home Screen app are **not needed (author decision, 2026-11-07)**, so their checks (home-screen
  icon, name, status bar, full-height landscape, the Display option on Android Chrome) are dropped; the code stays. Still to check
  on a real Android phone and tablets ([#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)): portrait picture on top with the stick and buttons in the strip below,
  landscape bars, both handedness modes (D54), the rotate hint in all five languages, no scroll, bounce or
  pinch-zoom, and the wake lock (write down the auto-lock timeout without it).
- [ ] Play with a physical gamepad in both layouts, including the unchecked left-handed
  layout: right-stick movement and D-pad actions, disjoint bindings, unchanged menus/Start.
  Author reported on 2026-11-06 a desktop keyboard and gamepad check in both layouts (build,
  rooms and these specifics not itemized), so this stays open until the specifics are confirmed.
- [ ] Recheck both keyboard layouts after the new mechanics, including Shoot when its
  mechanic is implemented. Confirm About matches the selected layout in all five supported languages.
- [ ] Hold movement/action/confirm through web start, menu, opening, dialogue entry,
  choices, Resume, level loading and ending. Only the intended fresh press may act;
  navigation must not confirm a choice. Check live layout changes and persistence.
- [ ] Complete normal end-to-end runs in the release web build, including mobile browsers
  on real devices (the mobile-browser and real-device part is **Cancelled (D61): will not be implemented**). Earlier development-browser and seeded runs retain their limited scope.
  Evidence so far: one author iPhone browser play-through of the forest-0 tutorial on 2026-11-05
  (playable; the problems it found were fixed under [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226) and checked on an iPhone on 2026-11-07, see the mobile items above). It is not
  a full run and not a release-build pass.

## Rooms, pickups and traps

Sources: [rooms](ROOMS.md), [healer state policy](HEALER.md).

- [ ] Artifact pickup/rollback/retention and optional completion:

  In `forest-2`, collect Bat in room one: it disappears and its icon appears after the
  coin count without increasing that count. Die before leaving: the icon disappears and
  Bat returns. Collect it again and leave the room: a later death must keep Bat.
  Repeat for Mushroom in the side room of `forest-fork` (the decoy portal, #856), then enter the boss chamber to secure both. Restart Level
  must restore the inventory from level entry, and exiting to the main menu must clear it.
  Finishing without either artifact must remain possible.

- [ ] Bomb timing, readability, lethal area and cleanup:

  With Assist off, touch a bomb in `forest-2`: contact must be safe, the sprite must
  alternate warm tint and normal art for 0.4 s, then explode once. Repeat with
  Assist on (0.8 s). Check readability against the forest background at normal
  scale; the bomb must stay visible throughout. Repeated contact must not restart
  the countdown, and leaving must not cancel it. Stay inside the centered 64x64
  blast square to die; leave it before detonation to survive. Passing through the
  remaining shader effect after detonation must be safe. Die during the warning
  and after the explosion on the first visit: each retry must restore an idle bomb with no
  old effect. A collection revisit instead restores its secured trap snapshot, as specified
  in [HEALER.md](HEALER.md).
  Pause during warning and resume: the countdown must resume with the game.

- [ ] Room transitions and retries:

  Start New Game and reach `forest-2` (the first level) through the opening, with
  invulnerability off. Walk through the original room to its far-right
  exit and verify the ripple with the hero going into the portal, fade out, a black
  midpoint, fade in at the second entrance without the hero, then on the clear screen
  the ripple there with an idle hero appearing out of it, control only after that, and
  no camera travel. In `forest-canopy` climb the rotten
  logs past the vine to the room's one coin, take it and die: the hero must
  return to that room's entrance, the coin must lie in its place again, and mutable mechanisms/platforms
  must match the room-entry baseline (authored on first visit, latest secured on revisit);
  the coins secured before it must remain. Then enter the red portals of `forest-copse` and `forest-fork`:
  a coin of the side room (three in the first, two in the second) must come back on a death there
  and count once it is carried out through the portal. Check [D26](DECISIONS.md#d26-observe-plan-before-committing):
  a spent support may close an optional pickup route until Restart Level, but never the
  required exit/boss route, and its consequence must be readable before commitment. Verify
  Restart Level restores authored state. Repeat a death, meet the healer, choose to enter the third room, defeat the boss, and watch the
  automatic victory scene (the piece appears, the hero takes it, then the walk to the portal, D308). Also pause
  mid-fade and in the clear pause before and after it, Resume, Restart Level, and play all the `forest-1` rooms (since #363 the deadfall room: check that the tied log and the trip vine read as a trap before the trip and that the creak warns before the swing, without any hint; the trap course, since #418 the lever lesson room: check that one pull lowers the ladder and stops the lift in the same view, without any hint; since #187 the route room: check the lever, the ladder, the lift and the refill without any hint, and since #104 the guard room: check the lever, the ladder, the roof, the RedMob in its tunnel and the spore puffball's swell before its cloud, again without any hint).

- [ ] Perform a fresh all-artifact/all-coin route and repeated collection returns with
  missed pickups, surviving/defeated enemies, warning/exploded traps and restored linked
  traversal objects. Include destroyed-platform approaches once authored. Compare HUD,
  recipe checklist and actual world state before/after death and room exits. Existing
  seeded return routes do not prove first-time discovery or every surviving-enemy state.
- [ ] Remeasure the finished rooms at the final movement/combat timings. Record mastered
  required and all-optional-pickup routes separately against the 5 to 10 s room target and the 20 s ceiling (D218),
  including combat/waiting and active real time; exclude loading, pause and presentation.
  Keep slow required segments in the measurement. Test relevant frame rates beyond 60 fps.
- [ ] Assess first-time discovery, threat readability, input comfort and fair deaths with
  the final mechanics. Observe unfamiliar players and record first-learning time
  to first successful exit against the roughly 60 s hypothesis for ordinary rooms,
  including observation and retries; record deaths and presentation separately.
  Treat this as playtest evidence, not a player deadline. Preserve the accepted MVP Bat/Mushroom placements unless a new
  author decision changes them.

- [ ] Check the revised teaching layout (`9d5e630`, #73/#75) with Assist off and on:
  the 64 px runway after the bomb must let the player escape without meeting the mob;
  the shortened bat patrol over the second pit (x 496-608, pit x 560-608) must remain readable; assess
  the optional collapse of the canopy's logs on the way to its one coin. Ask the player to explain
  failures involving stomp, sword, bomb and falling platform without prompting.
  Earlier acceptance of the previous layout and automated route success do not
  establish readability of these changed placements.

## Boss combat, teaching and replay time

Source: [boss validation](BOSS.md#validation-record-7375). Repeat on the final mechanics,
with invulnerability off; the earlier keyboard/gamepad author acceptance remains valid
for the test version.

- [ ] Observe the throne before approaching. Approach just inside/outside 160 px, retreat,
   and confirm the boss never re-seats until retry.
- [ ] Hit during the wind-up, sweep strike and completion boundary. Confirm orange warning,
   no old strike damage/shake, and one energy loss per swing. Jump away once sword recovery
   ends; repeat near both walls and under the four authored platforms. Test a deliberately
   late reaction to distinguish a fair death from an unavoidable one.
- [ ] Strike repeatedly during warning/counter. Confirm hits cause no damage or feedback and
   cannot restart or cancel the sequence. Confirm a contacting fireball is consumed.
   Complete/miss attacks, pause during shake, resume, die, retry and transition: no residual
   shake or delayed damage.
- [ ] Land on the head while falling, including near a sweep or counter strike. Confirm bounce with no
   energy loss or player death. Test side contact both idle and swinging.
- [ ] Complete without artifacts, then with #84's consumed elixir.
   Check 12 versus 2 sword hits and six landed fireballs both with and without the elixir.
   Confirm fireballs always remove 2 energy, starting energy and starting ammunition stay
   unchanged, the effect persists after death, the bargain does not repeat, and Restart
   Level/Continue starts a fresh effect-free run.
- [ ] Watch death and automatic exit. Hold left/jump/attack; verify the hero crosses the right
   wall, cannot die, leaves the viewport, then opens the post-boss guide; its final advance completes/saves once. Try Checkpoint/F5 before
   defeat and during exit. Check the next level on Continue.
- [ ] With a new player, ask them to explain head contact versus sword damage and the orange
   warning without prompting. Record misunderstood rules for #73; do not mark teaching
   complete merely because the scripted scenarios pass.
- [-] **Cancelled 2026-12-05 ([#384](https://github.com/jlogicgames/edgard_in_kimeria/issues/384), closed as not planned): the author dropped timing mastered player runs; the boss card keeps the scripted hero's time.** (original text kept below)
  Time at least three mastered normal fights and three elixir fights from usable entrance
   input to boss defeat, recording failed attempts separately. Also record the fixed death
   presentation and exit walk separately. Record fight replay cost alongside the
   20 s room ceiling (D218); evaluate bosses separately from ordinary-room
   first learning. Keep old measurements labeled with their original criteria and tune on evidence.

## Dialogue and localization

The opening was revised on 2026-10-20 using the author's DOS world history. It has no
collection/recipe instructions. Keep those in the healer encounter; expansion of the
historical healer story is later work. Use [original DOS references](ORIGINAL_DOS.md)
for portrait work; the shared PNGs from #90 and their author approval are recorded in
[portrait validation](PORTRAITS.md).

Sources: [healer](HEALER.md), [post-boss guide](POST_BOSS_VALIDATION.md), [story](STORY.md),
[localization validation](LOCALIZATION_VALIDATION.md).

- [ ] Read the introduction, every refusal/offer/payment line and choices in EN/UK/PL/DE/BE.
  Review portrait readability on the target devices and the healer's voice as the recurring guide.
- [x] Have native speakers review Polish, German and Belarusian wording, control terminology,
  names and the healer's voice. Technical catalog/font checks do not approve prose quality.
  Done 2026-12-02 ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)): accepted by the author, a native speaker of uk, pl, de and be. Polish: a second native-speaker read of the Polish text was done on 2026-12-06 (by the Polish-speaking tester of [playtest 5](PLAYTEST_5.md), reported by the author) and the Polish question is closed.
- [ ] Use a physical controller and touch device, in both handedness modes (the touch-device part is **Cancelled (D61)**). Hold inputs into
  entry, reveal, choices and Resume; navigate without confirming; pause during typing.
- [ ] Miss pickups, return repeatedly, collect more, die before/after a room exit and compare
  the checklist, HUD, enemies and traps. Include burned-platform approaches when authored.
- [ ] Fight normally and with the elixir; die repeatedly, then win. Check the impact shake,
  thicker, longer-trailed blood, effect expiry, automatic exit and absence of another healer return.
- [ ] Verify Restart Level/New Game/Continue and a clean subsequent run. Continue opens the room last entered (D226).
- [ ] Recheck every opening, pre-boss, post-boss, ending and About line in EN/UK/PL/DE/BE with
  the actual baked fonts and final assets: glyphs, clipping, wrapping, speaker colors,
  stable alignment during reveal and Next prompt visibility. Include all five languages in
  the release browser run; desktop measurements do not replace that observation.
- [x] Review the remastered 256-color dialogue portraits/character identity with the author.
  On 2026-10-22 the author accepted this version as the style reference for future
  illustrations; see [art direction](ART_DIRECTION.md) and [artwork review](PORTRAITS.md#author-review).
  Physical-device readability remains a separate check above.
- [ ] Confirm the recurring guide's voice and guidance match the added mechanics and
  agreed lore. Final campaign assets/writing are follow-up work where replacements are
  needed, not a reason to reopen the accepted test-version implementation.

## Rendering and audio

Sources: [skill audit limits](SKILL_VALIDATION.md#limits-and-cleanup), [MVP](MVP.md#validation),
[room effect evidence](ROOMS.md), [boss feedback](BOSS.md).

- [ ] Check native desktop fullscreen/windowed modes, high-DPI displays, resize and
  letterboxing. Check world/text orientation, HUD and dialogue readability, paused-scene
  post-processing and a crisp pause menu through the real renderer.
- [ ] Observe the explosion in actual gameplay on desktop and release web, at normal scale:
  warning remains visible, original plume rises above ground, fades cleanly, no lingering
  damage/effects. Shader-only captures do not establish in-world appearance.
- [ ] Listen to menu/opening/ending music, dialogue transitions, boss hit/restoration and
  elixir feedback. Review subjective quality, volume and fades.
- [ ] Listen with the Options → Audio Sound and Music switches off and on, each alone and both, on desktop
  and in the web build, a phone browser included (the exit fanfare at a level's end follows Sound only, D189, [#793](https://github.com/jlogicgames/edgard_in_kimeria/issues/793))
  ([D141](DECISIONS.md#d141-options-has-a-sound-switch-and-a-music-switch-494-2026-11-25), [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144)):
  a switched-off channel is silent, it stays silent after a relaunch, and browser audio still starts
  when a channel is switched on after both were off.
- [ ] Check release-browser audio after the required user gesture, including mobile:
  startup/unlock, music transitions, mute/volume and restart/reload (the mobile part is **Cancelled (D61)**). Desktop `isPlaying`
  and headless spies do not establish browser autoplay behavior.

## Campaign, saves and completion

Sources: [MVP](MVP.md), [post-boss validation](POST_BOSS_VALIDATION.md).

- [ ] Play New Game → opening → forest entry/canopy → healer → normal boss defeat →
  protected exit → guide → controllable `forest-1` → checkpoint delay → ending → menu.
  Repeat without optional artifacts/elixir and with the paid recipe.
- [ ] Confirm exactly one save of index 1 after the guide's final advance; no early save,
  duplicate transition or campaign wrap. The second-level hero can move, jump and attack.
- [ ] Read the ending's spreads to the end (the arms' leaf turns by itself once lit); separately skip with a fresh
  key/controller press and touch. Held entry input cannot skip it. Check the closed book's one-second hold, the
  picture and music fades and the menu return.
- [ ] Finish/skip the ending, reload/relaunch, and confirm Continue is absent. Preserve
  language, handedness, display and assist settings. New Game starts the opening/forest.
- [ ] Close during the ending: Continue opens the boss's room (D226).
  Recheck Restart Level, Exit, New Game cancel/confirm and clean subsequent runs on desktop
  and browser; coins, artifacts and the elixir come back as the room was entered with them (D226).

## Recording completion

- [ ] Record observed results against each item, with evidence and any defects. Distinguish
  actual device/human play from automated, seeded or scripted checks. Recheck fixed defects.
- [ ] Obtain final author acceptance of the release experience, readability and audio after
  mechanics are in place. Record any new deferral explicitly rather than marking it passed.
- [ ] Remove temporary previews, hooks, test saves/preferences, processes, contexts and other
  artifacts created for the pass. Preserve the user's normal data and intended evidence.

## Directional controls (#95)

- [ ] Check a physical gamepad and physical multitouch device (the multitouch part is **Cancelled (D61)**) in both layouts: sword
  while carrying, pickup/place, mechanism choice, throw/fireball and zero stock.
- [ ] Check entrance practice hints/target marker at gameplay scale and after resize/
  letterboxing, in all five languages. Automated font layout and simulated devices
  are recorded in [directional controls](DIRECTIONAL_CONTROLS.md), not physical checks.
- [ ] Check ladder entry, climbing, jump-off and spent-press (Up/Down interaction, D126) ownership with a
  physical gamepad and a physical multitouch device (the multitouch part is **Cancelled (D61)**) in both layouts. Simulated-device
  tests are in [directional controls](DIRECTIONAL_CONTROLS.md#ladders-99); they are not physical checks.


## Fireball refill and HUD acceptance (#98, 2026-10-25)

Automated stock/identity rollback and live-hazard jump-route checks pass; browser
HUD inspection is recorded in [ROOMS.md](ROOMS.md#fireball-refill-revision-98-2026-10-25).
Before release, manually check desktop and browser:

- Find refill 121 before the first boss-room entrance and jump from moving platform
  17 to refill 25 on level two. Confirm the native sprite is readable against terrain.
- At three charges (four in the boss fight after the healer's fireball, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227): pickups follow the current capacity), touch the pickup: it remains; the local full-stock hint fades
  and slides using the torch/lever system, including outside the tutorial. Check
  all five languages, leaving/re-entering contact, and carrying a stone/torch.
- Spend a charge while touching it: refill +1 exactly once and dismiss the message.
  Check three bright icons at full stock and three dark icons at zero, without a
  number, after resize and in release mode without FPS.
- Confirm full-stock contact does not secure a pickup; death restores provisional
  stock/pickups together; healer returns cannot farm secured charges; Restart Level
  restores authored opportunities and entry stock. Physical controls/novice balance
  remain separate acceptance work (#100/#101/#118).
