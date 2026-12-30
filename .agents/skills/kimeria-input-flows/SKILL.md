---
name: kimeria-input-flows
description: Implements and reviews Edgard in Kimeria keyboard, gamepad and touch controls, handedness, and fresh-press handling across menus, gameplay, intro and healer dialogue. Use when adding actions, changing bindings or fixing held-input leakage across game states.
---

# Kimeria input flows

Work from the repository root. Documentation links are relative to this file;
source paths and commands are relative to the repository root.

## Find the input owner

Read controls and platform limits in [README](../../../README.md), D9 and D12 in
[design decisions](../../../docs/DECISIONS.md), and, for dialogue input,
[healer dialogue](../../../docs/HEALER.md). These are current rules; update the
applicable document when an explicit request changes them.

Under `core/src/main/java/com/jlogicsoftware/kimeria/`, inspect:
- `input/KeyBindings.java` for keyboard gameplay actions; `input/GamepadInput.java`
  for controller mappings, polling, edges and suppression after menu confirmation.
- `ui/TouchControls.java` for touch ownership, layout, hit areas and action labels.
- `entity/player/Player.java` and `entity/player/JumpBuffer.java` for held-to-edge
  jump handling, buffer, coyote time and resets.
- `KimeriaGame.java`, `ui/Menu.java` and `input/IntroInput.java` for state routing,
  menu input, opening/ending/dialogue fresh presses and suppression on entry/resume.

Trace the action from device polling through UI state to consumption. Gamepad
edges are updated once per frame before reading getters; do not poll again inside
a consumer. A menu mapping and a gameplay mapping may intentionally differ.

## Preserve action and transition semantics

- Android's system Back is Esc (D178): wherever `Keys.ESCAPE` is read, `GameContext.systemBackPressed()`
  (`input.SystemBack`, which drops a Back that is the pad's own B) counts too, and it never closes the app.
  An Esc a browser kept to end full screen arrives the same way (`DisplayControl.takeEscape`, D335), so ask `systemBackPressed()`, not only the key.
  `KimeriaGameBackTest` lists every `UiState`, so a new screen needs its Back rule.
- Movement is held; jump requires a fresh press with a short buffer and coyote
  time. Holding through landing never auto-jumps. Preserve reset/suppression when
  starting or resuming gameplay rather than clearing input on every frame.
- Action is the sword and nothing else (D126: no two-button chords). A fresh Up press picks up the
  nearest eligible carryable or activates the nearest eligible mechanism, using distance then Tiled ID
  across both target types; while carrying it remains available for mechanisms. A fresh Down press
  only places/drops a held object. `GameplayInput.upPressed()/downPressed()` are per-device edges
  (latched like Action); the touch stick counts as an interaction only past about 60 degrees
  (`TouchControls.interactUpHeld()`), climbing keeps the plain hold. A press spent on an interaction
  does not climb until the key is released and pressed again; at a ladder top Down descends (the
  ladder wins over put-down). Hand-operated objects stay 32 px from ladder zones (`RoomChecks`,
  `check_tiled_links.py`).
  On a ladder a stick lets go only within 30 degrees of horizontal (D179, `GameplayInput.pointsSideways`, each device's
  `sideways()`); side keys and the D-pad let go as before.
  Ranged throws the held object or spends one fireball when empty-handed.
  Follow [directional controls](../../../docs/DIRECTIONAL_CONTROLS.md). Standing Up/Down alone does nothing unless a target is in reach (the look was removed, D111).
  Action, Ranged, horizontal movement, jump and climbing keep their own inputs. Preserve release suppression at UI boundaries.
- Default and left-handed gameplay mappings are disjoint. Use KeyBindings and
  generic controller mappings rather than scattering raw keys/button indices.
  Left-handed gamepad movement uses the right stick and D-pad actions; menu
  navigation remains unchanged. Changing handedness applies live.
- Mirror touch hit areas together with visuals and keep labels aligned. Check
  movement and action with simultaneous pointers, drag/release and state changes.
  The README records the missing gameplay touch pause button; do not claim all
  touch flows are complete or add that feature without it being in scope.
- Leaving the window or the tab (D164) pauses a running level through `KimeriaGame.pause()`, never `togglePause()`. The pause
  menu takes no input while the player is away, and the first frame back (`justReturned`) acts on nothing in the pause menu,
  the healer or a story page; a new screen that a stray press can change must honour it. `KimeriaGamePauseOnLeaveTest` lists
  every `UiState`.
- Resume takes 0.4 s (D326): the state stays `PAUSED` while the room comes back, nothing answers, and `giveControlBack` resets the
  held input when it is whole. On the way in keys and the pad act, a click or a tap does not. A test waits for the way back.
- A confirmation that opens a screen must not also jump, skip or turn a page of its opening/ending, advance
  its first line or activate its initial choice. Snapshot held input at entry,
  ignore OS repeats where a fresh press is required, and require release/repress.
- The book has one set of controls (D320, `ui.BookNav`): back is Left, Backspace, the pad's D-pad left and a tap on the lower left third, plus pad B in a story and a healer scene (in the reader B leaves); at the choices Left moves the choice. Dialogue Back is one path, `HealerDialogue.back()`, and the story's is `IntroScreen.turnBack()`; neither also advances, and every other key keeps advancing.
- Dialogue presses first reveal, then advance. Opening choices does not confirm
  them with the same event. Navigation wins over confirmation, including mirrored
  D-pad actions. Only Esc, the system Back, the pad's Start (D198) and the touch pause button currently open dialogue pause; Resume preserves the
  line/choice and suppresses held inputs. Follow HEALER.md rather than applying
  ordinary gameplay pause bindings to dialogue automatically.

## Verify the affected paths

Tests are under `core/src/test/java/com/jlogicsoftware/kimeria/`. Select relevant
existing suites, for example:
```sh
./gradlew :core:test --tests '*IntroInputTest' --tests '*JumpBufferTest' --tests '*MenuTest' --tests '*HealerDialogueTest'
```
For actual KimeriaGame dialogue pause/resume orchestration, also run
`*BossCombatTest`: HealerDialogueTest exercises the dialogue model, not the game
render loop or pause routing. Use the dedicated new-game confirmation flow when
checking an existing save, rather than assuming every menu Enter starts a run.

Add focused cases for changed behavior, such as held confirmation across entry,
release/repress, mode switching while held, pause/resume, or a navigation/confirm
conflict. For a new controller/touch path without existing coverage, test the
observable action and transition rather than a copy of its mapping constants.

Check affected devices in the running game in both handedness modes. Browser
controllers may appear only after their first button press. Verify mouse/touch
coordinates after resize and letterboxing when those paths change. Update the Controls screen (`ui/ControlsView.java`, D135)
and action labels in all `assets/localization/*.json` catalogs when bindings
change; keep typed keys in `localization/Msg.java`. Follow
[localization](../../../docs/LOCALIZATION.md), run `validateLocalization` and
regenerate fonts when new glyphs are needed.
Report device checks actually performed; keyboard simulation does not prove
physical controller or multitouch behavior.

## Named control tuning

Keep input delays, camera timing/distance and interaction tolerances with their
owning mechanic. Use the item's shared body definition for placement and spawning;
do not repeat another class's dimensions in the input dispatcher. Follow
[parameter ownership](../../../docs/NAMED_PARAMETERS.md) and run the named-parameter
check; its lexical pass cannot judge ownership or meaningful names.
