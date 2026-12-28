---
name: kimeria-progress-settings
description: Implements and reviews Edgard in Kimeria persisted options, room saves, Continue/New Game and preference compatibility. Use when adding a setting, changing save validation or menu behavior, or fixing desktop/browser persistence without conflating it with in-memory room rollback.
---

# Kimeria progress and settings

Work from the repository root. Documentation links are relative to this file;
source paths and commands are relative to the repository root.

## Read and trace the persistence boundary

Read D6, D8, D9 and D11 as relevant in
[design decisions](../../../docs/DECISIONS.md), and Game state, progress and saves
in [README](../../../README.md). For elixir lifetime consult
[healer](../../../docs/HEALER.md). Explicitly requested persistence changes may
revise these defaults; update the corresponding rule and compatibility behavior.

Under `core/src/main/java/com/jlogicsoftware/kimeria/`, inspect:
- `Settings.java`: typed Option keys, defaults, decoders, loaded snapshot and
  per-key writes, shared Preferences name and next-level key.
- `SavedProgress.java`: index validation, reload, save, clear and save existence.
- `KimeriaGame.java`: StartData, Continue/New Game confirmation, menu refresh,
  settings application and level completion.
- `ui/Menu.java` and `ui/MenuItem.java`: visibility, selection and navigation.
- `RoomSave.java`: what the save knows of the room last entered (D226), as one text value.
- `ArtifactInventory.java`: run state; what it has secured is written by the room save.

For startup display options also inspect
`lwjgl3/src/main/java/com/jlogicsoftware/kimeria/lwjgl3/Lwjgl3Launcher.java`:
the desktop launcher must read settings before Gdx.app exists.

## Change only the intended state

- Settings and saved progress share one Preferences file with separate keys.
  Use the typed Settings.Option path for new persisted options. Update only the
  changed key and flush; clearing a run removes only the run's keys. Never clear
  the whole file or rewrite the Settings snapshot over a newer save.
- Boolean decoders accept backend boolean values and valid boolean strings;
  invalid values use the defined fallback. Language stores enum names and
  defaults to English independently of system locale. Settings read failure
  falls back; failed writes keep the in-session choice and report the error.
  SavedProgress has a different error policy: do not silently convert a failed
  save/clear into success just to match settings handling.
- Apply settings to the running feature and restore them on startup. Fullscreen
  persists the actual resulting mode, is desktop-only, and changes outside the
  render pass; window size/position are not currently saved. Assist toggles are
  independent and carry no reward penalties. Sound and Music (D141) are two
  levels, 0 to 100 % in steps of 10, on Options, Audio (D216, #969), applied at once (a save with the old `sound` and `music` switches reads Off as 0 and On as 100); a new effect or track must read its level (a one-shot cue played as a stream, like the exit fanfare, reads Sound, D189). Localize option labels in every
  `assets/localization/*.json` catalog using typed `Msg` keys; follow
  [localization](../../../docs/LOCALIZATION.md) and run `validateLocalization`.
- Saved progress is a zero-based level index and the room save (D226, [decisions](../../../docs/DECISIONS.md)). Validate the index against the
  current level count; missing, malformed or out-of-range data hides Continue
  rather than clamping to an unrelated level. The order is `forest-0` to `forest-4`
  (`KimeriaGame.levelNames()`): save index 1 after `forest-0`, 2 after `forest-1`, and so on up to 4 after `forest-3`. Saves carry a `level-order` key (`Settings.LEVEL_ORDER`);
  a save with another order or none is no save (D286): raise the number when the order of the levels changes. A room save names its room and every object by
  room and id (`RoomObject`); a text of another `RoomSave.FORMAT` opens the level at its start. The final level (`forest-4`,
  after the boss exit and final guide advance) opens the ending; clear only the run save after that scroll finishes/skips,
  then return to the menu without Continue. Never wrap/save index zero. See
  [MVP](../../../docs/MVP.md) for interruption and legacy-index behavior.
- Entering a main-route room saves (D226): a room change, a collection return, the return from a side room, a level's start and
  Restart Level. Continue opens that room as a death in it would. A malformed room save starts the level. Death does not save,
  except the first-death flag (`KEY_FIRST_DEATH_TOLD`, D81): written false by New
  Game and true when the healer's first-death line opens; absent counts as told.
- A healer scene that is a page of the book writes its bit of the told mask as it opens (`SavedProgress.addTold`, D328; with no
  save yet the first room save writes it); a save from before that gets the bits from the older flags (`KimeriaGame.healerBits`).
  Everything a death in the room would undo stays in memory only; new run state needs a decision whether a room entry secures it.
- Continue is hidden until a valid save exists and preselected when one exists.
  Visibility must affect layout, rendering, mouse hit areas and keyboard/gamepad
  navigation. Reload save state when showing the main menu.
- New Game over a save defaults its confirmation to Cancel. Cancel preserves the
  old run; Confirm clears it before the intro. The replacement save is written as the first room opens. Resume unpauses the live run and is not Continue.

## Verify persistence and menu integration

Use existing suites under `core/src/test/java/com/jlogicsoftware/kimeria/`:
```sh
./gradlew :core:test --tests '*SettingsTest' --tests '*SavedProgressTest' --tests '*MenuTest' --tests '*CampaignFlowTest'
```
Add focused assertions for changed defaults/decoders, restart round trips,
malformed data, storage failures, saving while retaining options and changing
options while retaining the save. Test New Game cancel/confirm and menu selection
when their orchestration changes, not just the underlying preference methods.
Do not assume preference mocks prove that the real UI is wired correctly.

For startup/storage changes, relaunch the affected desktop/browser build and
verify the selected setting or Continue behavior through the actual backend.
Use isolated test preferences or a separate browser profile for destructive
save/reset cases; preserve the user's normal game progress. Browser storage is
local to that browser/origin and the game implements no cloud sync. The Android app (D178) keeps the same names and keys in
its shared preferences; check them there too (`adb shell run-as com.jlogicsoftware.kimeria.debug`).
Report actual backend checks separately from unit-test results.
