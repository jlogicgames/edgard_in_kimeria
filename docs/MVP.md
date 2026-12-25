# Two-level MVP

This document describes the existing four-level test build (tutorial `forest-0`, `forest-1`, `forest-2`, `forest-3`, boss level `forest-4`). The next development
phase is a separate **mechanics MVP** for all four campaign stages, followed by
campaign production and first external playtests; see the [roadmap](ROADMAP.md).
The scope constraints below belong to this accepted test version, not to the
new prototype phase or the full campaign.

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

Accepted by the author on 2026-10-19. Future mechanics will expand these two existing
levels. This MVP does not add another map, another boss, a new quest or destination.

The current Bat and Mushroom placements in `forest-2` were accepted as final for this MVP
(author decision, 2026-10-19, #72); the author moved the Mushroom on 2026-12-05 into the side room `forest-fork-den` of the decoy room
`forest-fork` ([#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856), [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)), the Bat stays. No other relocation or
additional artifact challenge paths are planned. Both artifacts and the healer elixir
remain optional. Under the campaign-wide [D26 authoring rule](DECISIONS.md#d26-observe-plan-before-committing),
a one-shot support may make the optional coin ascent unavailable until Restart Level, but
the canopy exit remains reachable without it. Runtime retention is tracked in #158;
acceptance for each campaign map is verified separately. `forest-1` has no artifact set
or full-set reward in this MVP.

## Complete game loop

1. New Game plays the existing healer-narrated opening.
   A one-line healer tale about the fairy opens `forest-0` and a four-line farewell closes it before `forest-1`
   (run state only, nothing saved; [D41](DECISIONS.md#d41-the-healers-tales-around-the-forest-0-tutorial), [D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)); two more one-line pieces open in `forest-1` (saved like the first-death flag).
2. Level 0, `forest-0`: the tutorial skeleton (D33); then level 1, `forest-1`, the trap
   course followed by the route room and the guard room (three rooms, #187/D67 and #104/D68). Completing a level saves the next index, shows the map of Kimeria ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)) and loads it with a fresh hero.
3. Level 2, `forest-2`: fourteen rooms, from the forest entry to the verge (the gate among them, whose lever opens its portal). Then `forest-3`: nest → glade → perch → burr → ridge → quill → tumble → copse → ruts → cones → teeth → fork → chimes → wolfrun → thicket → brow (the copse and the fork with
   an optional side room) → the last level, `forest-4`: eighteen rooms from `forest-hush` to `forest-flight` ([ROOM_CARDS.md](ROOM_CARDS.md), D262) → pre-boss healer → forest boss ([D243](DECISIONS.md#d243-forest-3-opens-with-the-wolf-rooms-953-2026-12-11-details-d219-amends-d206)).
   Existing collection returns, optional elixir, room retries and boss rules remain.
4. Boss death animation → protected automatic exit → post-boss healer guide scene.
   Its final advance, as the last level's completion, shows the map, where Edgard walks to the Swamp, and then opens the ending instead of wrapping.

   Intended Forest order, recorded in [D32](DECISIONS.md#d32-forest-level-order-and-identity):
   `forest-0` (tutorial) → `forest-1` → `forest-2` → `forest-3` → `forest-4` (boss).
5. Ending: black background, the opening's static pages and fade (#336) and `audio/intro.wav`.
   Text in all five supported languages says Edgard defeated every enemy, freed the kingdom of monsters and
   restored light to the world. A fresh key/controller press or tap can skip with the
   same fade as the opening; held gameplay input cannot dismiss it on entry.
6. Once the ending fades out, remove only `Settings.KEY_NEXT_LEVEL` and return to the
   menu. Continue disappears; New Game is selected. Language, handedness, display and
   assist preferences remain. New Game runs the opening again and starts `forest-0`.

## State and compatibility

The save remains a zero-based level index: 0 = `forest-0`, 1 = `forest-1`, 2 = `forest-2`, 3 = `forest-3`.
A save of another form, or of none (the `level-order` key is missing or is not `Settings.LEVEL_ORDER`), is no save: it is
dropped, Continue is hidden and the options stay (D286). Entering a room saves the run with its coins, ingredients and fireballs (D226); completing a level saves the next one. Final-level completion
writes no index 0: while the ending runs, the previous save remains; finishing/skipping
it clears that save. Closing the app during the ending therefore lets Continue continue
at the boss. New Game still clears an existing run before its opening.

The ending releases the live level, hero, encounter effects and room fade; it cannot
resume gameplay or respond to level-skip callbacks by loading another map. Its input,
pages and music follow the opening. The ordinary menu track returns afterward.
Both tracks follow the Music switch on Options → Audio, independently of Sound
([D141](DECISIONS.md#d141-options-has-a-sound-switch-and-a-music-switch-494-2026-11-25)).

## Validation

The original MVP verification below records EN/UK checks before the language
expansion. #85 / PR #150 subsequently added Polish, German and Belarusian; see
[localization validation](LOCALIZATION_VALIDATION.md) for its 141-test run,
five-language desktop/browser observations and remaining review limits. Those
checks do not replace a final full-campaign playthrough on real devices.

`CampaignFlowTest` covers the level order (`forest-0` to `forest-3`) and the first-level opening, first-level save,
ending text in both languages, held-input suppression and fresh skip, intro-music
fade/play/stop routing, exactly one ending entry, save deletion on completion, retained
settings, hidden Continue, and New Game returning to the first level. `BossCombatTest` covers
boss death/exit/guide → controllable second-level hero and one save write. Existing
IntroScreen/Input tests cover scroll/fade timing and keyboard/touch edges.

All **130 core tests passed**, together with desktop and TeaVM release builds.

Actual LWJGL/macOS checks in a temporary harness exercised the opening, first-level
boss death/exit, post-boss guide, loading the real single-room second level, its real
checkpoint timer, ending and main menu. Both EN/UK runs used isolated disk preferences;
assertions checked that `intro.wav` was playing in the ending, stopped on menu return,
that held K could not skip the ending, that the run save was removed and a handedness
setting survived. Both localized ending captures were visually inspected. The harness
seeded the boss fight with lethal hits and invoked the second checkpoint directly;
this was not a human traversal from the first entrance. It also advanced the scroll
clock for the capture/completion; automatic scrolling/fades are covered by timeline tests.

The release web build was checked in the Codex in-app browser on an isolated local
origin. New Game entered the forest first (in the then-current order, `forest` was level one). Developer F4 reached the single-room second
level; F5 exercised its real checkpoint completion delay. The English ending scrolled
automatically to the menu with Continue absent. Reloading the browser retained this
cleared-save state. A fresh New Game still offers the opening. These debug shortcuts
verify orchestration, not human traversal or normal boss defeat in that browser run.
Desktop checks and BossCombatTest cover the normal boss exit/guide boundary.

Temporary harness classes/preferences and the local server were removed; retained
captures are outside the repository. After this validation the author completed a full
human playthrough on keyboard and on a physical gamepad, and checked the left-handed layout
on keyboard (reported 2026-10-20). Touchscreens and the left-handed layout on touch (**Cancelled, D61**), the left-handed layout on gamepad,
subjective audio quality and final author readability review are deferred to
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md); they do not keep the current MVP stage open.
Headless music spies establish routing/envelopes; desktop `isPlaying` confirms the real
music backend, not browser autoplay behavior.
