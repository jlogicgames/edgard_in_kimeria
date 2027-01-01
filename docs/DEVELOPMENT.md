# Development and implementation

Builds, live editing, troubleshooting, feature parity and implementation details.
See [gameplay reference](GAMEPLAY.md) for controls and detailed game rules, or the
[documentation index](README.md) for design and validation records.

## Building and running

```sh
./gradlew run              # builds and launches the desktop build
./gradlew buildDesktop     # builds a runnable fat jar at lwjgl3/build/libs/ (needs a local JRE)
./gradlew packageDesktop   # builds a native installer at lwjgl3/build/jpackage/ (bundles its own JRE)

./gradlew runWeb     # web build, dev server with auto-reload
./gradlew buildWeb   # static, minified output at web/build/dist/js/release/webapp/

./gradlew runDev     # desktop, development only: edits show up in the running game
```

(`./gradlew` is the Gradle wrapper committed to this repo — no separate Gradle install
needed. `run`/`runDev`/`buildDesktop`/`packageDesktop`/`runWeb`/`buildWeb` are root-level aliases
for the underlying per-module tasks, so no module path or plugin-generated task name
needs memorizing. `packageDesktop` uses the
[badass-runtime](https://github.com/beryx/badass-runtime-plugin) plugin's `jpackage`
integration to produce a native, self-contained build: `.exe`/`.msi` on Windows,
`.app`/`.dmg` on macOS, `.deb`/`.rpm` on Linux — no local Java install needed to play it.
jpackage can only target the OS it runs on, so `.github/workflows/deploy-desktop.yml`
builds all three on a Windows/macOS/Linux matrix. The app icon (the Kimeria shield with the sun, [D187](DECISIONS.md#d187-the-app-icon-is-the-kimeria-shield-with-the-sun-on-every-platform-785-2026-12-04-amends-d53)) is exported for every platform by `python3 tools/icon_sprites.py` from `art/icon/icon.grid` and the arms; never edit an exported icon by hand (`validateIcons` fails it). On macOS a packaged `.app` shows it from `Info.plist` (`tools/check_mac_app_icon.py` runs on the macOS runner); a run from source or the jar is a bare process with no bundle, so `lwjgl3`'s `MacDockIcon` sets the Dock icon at start ([#820](https://github.com/jlogicgames/edgard_in_kimeria/issues/820); `-Xdock:icon` did nothing here). The web build uses the
[gdx-teavm](https://github.com/xpenatan/gdx-teavm) backend, which compiles ordinary JVM
bytecode to JavaScript via [TeaVM](https://teavm.org/) — see `web/build.gradle.kts` and
`web/src/main/java/.../WebLauncher.java`. `.github/workflows/deploy-web.yml` builds and
deploys the release output to GitHub Pages on every push to `main`.)

### Android app

The `android` module ([D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61), [#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623)) wraps `core` and
`assets/` in a libGDX `AndroidApplication` (`android/src/main/java/.../AndroidLauncher.java`): package
`com.jlogicsoftware.kimeria` (a debug build adds `.debug`), Android 8.0 (API 26) and newer, target 36, no permission,
one APK for every processor type.

The module is **opt-in**: `settings.gradle.kts` includes it only with the Gradle property `-PwithAndroid` (or
`withAndroid=true` in your own `~/.gradle/gradle.properties`). Without it no build, CI's included, fetches the Android
Gradle plugin or needs an SDK, and asking for an `:android:` task fails with that hint. It needs, besides what the other
builds need:

- an Android SDK with platform 36 and build tools 36.0.0, named by `sdk.dir=` in an untracked `local.properties` or by
  `ANDROID_HOME`; opted in without one, the build fails and says so. Gradle may download a missing SDK package whose
  licence was accepted; `-Pandroid.builder.sdkDownload=false` forbids it;
- a JDK 17 or newer that is **not GraalVM**: the Android plugin's `jlink` step fails on GraalVM 25 (`Module
  jdk.internal.vm.ci not found`). Temurin 25 builds it; set `JAVA_HOME` if another JDK is the default.

```sh
./gradlew :android:assembleDebug -PwithAndroid     # android/build/outputs/apk/debug/android-debug.apk
adb install -r android/build/outputs/apk/debug/android-debug.apk
adb shell am start -n com.jlogicsoftware.kimeria.debug/com.jlogicsoftware.kimeria.android.AndroidLauncher
```

A debug build is signed with the local Android debug key and installs beside a release build. It shows the FPS counter and
takes the debug keys; a release build does neither, as `KimeriaGame.TESTER_TOOLS` is false ([D316](DECISIONS.md#d316-builds-handed-out-carry-no-tester-tools-2026-12-23-ends-d222)). A debug build
installs over an earlier debug build only when both were signed with the same machine's debug key. `versionName` is dated
(`0.0.0-yyyy-mm-dd`) and `versionCode` is `yyyymmddNN`; both come from `android/version.properties`, and
`-PandroidVersionName=0.0.0-2026-12-01.2` overrides them (the code then follows from the name). A release build runs the
same gates as the web release and, except for F-Droid's unsigned one (below), needs the release key (below): without it `assembleRelease` fails and names what is missing.

In the app: immersive full screen in landscape (either way up), the picture and the touch controls inside the display
cutout's safe insets (`DisplayControl.safeInset*`, `ui.TouchLayout`, `ui.PlayfieldViewport`), the screen kept on, no
Display item on the Options "Video" screen, system Back acting as Esc (`input.SystemBack`) and never closing the app, and the same
preferences names and keys as the other builds. During a level the launcher keeps the system's edge swipe off the stick
and the three buttons, Jump, Action and Ranged (`ui.TouchControls.edgeAreas`, `DisplayControl.setTouchAreas`,
[`setSystemGestureExclusionRects`](https://developer.android.com/develop/ui/views/touch-and-input/gestures/gesturenav)):
from the window edge to the far side of each control. Android counts at most 200 dp of an edge's height, except while the
navigation bar is hidden stickily, as here
([`View.setSystemGestureExclusionRects`](https://developer.android.com/reference/android/view/View#setSystemGestureExclusionRects(java.util.List%3Candroid.graphics.Rect%3E))); while a swipe has the bars showing, the limit may apply again. The swipe works
elsewhere on the edge and on every other screen. The app asks for one window (`resizeableActivity="false"`); on a large
screen (smallest width 600 dp or more) Android 12 and newer
[allow split screen anyway, in a compatibility mode](https://developer.android.com/develop/ui/views/layout/support-multi-window-mode),
and a manufacturer may change that. Android 16 ignores such limits there only for apps that are not games, and this one is
declared a game. `core` code runs on Android 8: Java library desugaring covers newer Java
methods such as `Stream.toList`, not every API, so check a newer JDK call against API 26 before using it. Textures built
from a `Pixmap` must be managed (`effects.KeptPixmapTexture`) or they are lost with the graphics context.

Checked on 2026-12-01 on an API 36 emulator with 16 KB pages (Pixel 9 image, run headless and without sound output): full
screen, the cutout on either side, Home and return, the notification shade, Back (key and gesture), a touch level, Exit and
relaunch, options and the level save across a restart, and the excluded edge areas (listed by `dumpsys window`; a scripted
swipe over the stick or the buttons did not pause the level, one elsewhere on the edge did). The first tester release (`android-v0.0.0-2026-12-01`) was then
downloaded and checked on a real Pixel 3a XL (Android 12). Not yet checked: Android 8
(API 26), a tablet or other large screen, split screen, a physical
gamepad and a lost graphics context on a device (on 2026-12-23 a debug build on the Pixel 3a XL was sent Home for 4 minutes
with a `COMPLETE` trim-memory request and came back in the same process to the pause menu with every picture intact, but no
log showed the context being lost; sound was heard on a debug build on the Pixel 3a XL, 2026-12-01)
([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
A third outside player on the app (2026-12-04, [PLAYTEST_3.md](PLAYTEST_3.md)) could not read the text; the font is replaced in [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771). F-Droid as an extra channel is [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774).

#### Releasing the Android app

A tester build is a signed APK on a GitHub pre-release ([D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61), "Releases").

1. **Once:** the author runs `GH_TOKEN=$(gh auth token --user a-merezany) tools/android_release_key.sh` in a terminal (it
   needs admin rights on the repository). It makes `~/.kimeria/kimeria-release.p12` (never overwritten), asks for a password,
   sets the secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`,
   and prints the key's SHA-256 fingerprint (lowercase hex, no colons, as in the release notes). If it fails after making the
   key, delete the file and run it again: before the first release that is always safe, the secrets are overwritten. Back up the file and the password outside GitHub: without them no release installs
   over an earlier one.
2. **Each release:** set `versionName` and `versionCode` in `android/version.properties` to today's date (`.2`, `.3` for a
   later one the same day), add the release note `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, and merge that
   ([D315](DECISIONS.md#d315-f-droid-our-own-signature-by-a-reproducible-build-the-version-in-a-file-backup-stays-774-765-2026-12-23-amends-d178)).
   Then tag that commit of `main` and push the tag:
   `git tag android-v0.0.0-2026-12-01 <commit> && git push origin android-v0.0.0-2026-12-01`. The date must be real and no
   later than tomorrow UTC, and the tag must sort after every earlier `android-v*` tag.
3. **The workflow** (`.github/workflows/release-android.yml`) checks the tag, the date, the order against the other tags, that
   the commit is on `main`, that the tag matches `android/version.properties` and that the secrets exist (all before the build tools are set up), builds `:android:assembleRelease` with the gates on JDK 21 (as F-Droid builds it), verifies the signature, and publishes
   `edgard-in-kimeria-<version>.apk` and its `.sha256` as a pre-release whose notes give both checksums and the signing
   certificate's SHA-256. If the release of that tag already exists (a rerun), it adds the files to it instead.
4. **A tester** downloads the APK on the phone, allows installing from unknown sources for the app that opens it, and opens it
   (or runs `adb install -r edgard-in-kimeria-<version>.apk`). A later release installs over it and keeps the save.

#### Releasing the Windows installer

A tester build is the jpackage installer (`.exe`, a bundled JRE, no Java to install) on a GitHub pre-release. It needs no secrets.

1. **Each release:** tag a commit of `main` and push the tag, with today's date (`.2`, `.3` for a later one the same day):
   `git tag windows-v0.0.0-2026-12-14 <commit> && git push origin windows-v0.0.0-2026-12-14`. The date must be real and no
   later than tomorrow UTC.
2. **The workflow** (`.github/workflows/release-windows.yml`, on `windows-latest`) checks the tag, the date and that the commit is
   on `main`, runs `./gradlew packageDesktop` with the gates, and publishes `edgard-in-kimeria-<version>.exe` and its `.sha256` as a
   pre-release. If the release of that tag already exists (a rerun), it adds the files to it instead.
3. **A tester** downloads the installer and runs it. It is not code-signed, so SmartScreen shows "Windows protected your PC":
   More info, then Run anyway.

**F-Droid** ([#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774)) builds the tagged commit itself, unsigned,
and publishes our APK if the content is the same: `./gradlew :android:assembleRelease -PwithAndroid -PfdroidBuild`. The
recipe to submit is `docs/fdroid/com.jlogicsoftware.kimeria.yml` (a draft, not yet submitted,
[#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774): before submitting it, set its version, commit hash and
current version to the released tag); the listing is `fastlane/metadata/android/`.

A signed APK on your own machine, with a key of your own (a throwaway one is enough to try the build). The keystore path
must be absolute. Every task that compiles the release variant (`build`, `check`, lint, the release unit tests) needs the key,
by design: without `-PfdroidBuild` a release APK is never unsigned, and it is never debug-signed.

```sh
export ANDROID_KEYSTORE_FILE=/absolute/path/key.p12 ANDROID_KEYSTORE_PASSWORD=... ANDROID_KEY_ALIAS=... ANDROID_KEY_PASSWORD=...
./gradlew :android:assembleRelease -PwithAndroid   # android/build/outputs/apk/release/android-release.apk
APKSIGNER=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
"$APKSIGNER" verify --print-certs android/build/outputs/apk/release/android-release.apk
```

### Live editing (`./gradlew runDev`)

Development only. Leave `runDev` running and edit code, images, levels or shaders: the game in
the window updates within about two seconds (the sources and `assets/` are polled once a
second). Like Flutter, it picks the least disruptive way for each change:

- **Hot reload, the run keeps going** — a method-body edit is swapped into the live classes;
  an edited image is re-uploaded into the same texture; an edited sound or shader is reloaded
  on its next use (a shader that does not compile is rejected and the old one keeps running);
  an edited `.tmx`, `.tsx` or `.level` of the current level rebuilds it with the player left where they stood
  (enemies and items reset).
- **Hot restart, back to the main menu** — when the JVM cannot redefine the change: adding or
  removing a field, method, class member or **lambda**, or editing a fonts/music file. A game
  that crashed also restarts on the next save. **F7** forces a restart.
- A source file that does not compile prints its errors and the running game stays as it was.

Limits of hot reload: `static final` constants are inlined into their users and static
initializers do not rerun, so edits to those need a restart (F7); a texture replaced by one of
a different size keeps its old regions. Gradle is not involved after startup: `DevLauncher`
compiles `core` itself into `core/build/dev-classes`.

None of this can reach a release. It lives in the separate `dev` source set of `lwjgl3`
(`lwjgl3/src/dev`), which only `runDev` uses; the game jar, `packageDesktop` and CI build from
`main`, and `core` has no reference to it.

### Troubleshooting: window fails to open with a `Checks.check` NullPointerException

```
Exception in thread "main" java.lang.NullPointerException
	at org.lwjgl.system.Checks.check(Checks.java:188)
	at org.lwjgl.glfw.GLFW.nglfwGetMonitorPos(...)
```

Two different causes produce this same crash:

1. **The display is asleep or locked** when the game launches — GLFW can't enumerate
   monitors in that state. Wake the screen and re-run.
2. **LWJGL's bundled GLFW native fails to enumerate monitors** even on an awake display,
   observed on very new macOS releases; not specific to this game. Two mitigations are
   already applied in `lwjgl3/build.gradle.kts`: forcing a newer LWJGL (3.4.3) via a
   dependency resolution override, and, if a system GLFW is installed, pointing LWJGL at it
   instead of its bundled copy:

   ```sh
   brew install glfw
   ```

   The `run` task auto-detects `/opt/homebrew/lib/libglfw.dylib` (or the Intel Homebrew
   path) and passes `-Dorg.lwjgl.glfw.libname=...` when present.

## Feature parity

- [x] Player movement, jump, gravity, coyote time, quicksand slowdown (the wall clamber/jump was removed, D121)
- [x] Tile collision — solid, one-way platform, wall, quicksand
- [x] Tilemap rendering from the unmodified `.tmx`/`.tsx`, with viewport culling
- [x] Bat, Yellow mob, Red mob — patrol/chase/attack, without proximity slow motion
- [x] Sword attack killing enemies
- [x] Collectables (coin, bat, mushroom + pickup spark burst and ring, #402), artifact HUD and room rollback;
      Bomb (explosion, kills player)
- [x] Falling platform — warning torch, delay, drop; carries the player down without
      losing contact
- [x] Falling branch and falling stone (#232, D45) — zone-triggered, shared D7 warning, lethal while falling; placed in the Forest's levels
- [x] Decor bush (#239 step 4) — cosmetic `Decor` object (`kind` = `bush`), brushes when the hero walks past; no collision; see [ART_DIRECTION.md](ART_DIRECTION.md) section 4
- [x] Trees (#635, D162) — `Decor` trunks (`trunk`, `trunk-knot`, behind the play tiles) under big crowns hung from the room top (`crown-droop`, `crown-broad`, `crown-round`), about one per screen in the forest maps; see [ART_DIRECTION.md](ART_DIRECTION.md), "Trees and crowns"
- [x] Hanging vine (#239 step 5) — cosmetic `HangingVine` object (no properties), sways when a falling stone lands within 160 px (off with the Screen shake option); needs a falling stone in its room (`tools/check_tiled_links.py`); see [ART_DIRECTION.md](ART_DIRECTION.md) section 4
- [x] Honey fungus and false honey fungus (#295, D63) — Tiled types `HoneyFungus` (harmless, 16 golden `KimeriaParticleSystem` spores, no hitbox) and `FalseHoneyFungus` (lethal lime spore cloud, 1 s, hitbox = drawn 24x24; first the `trap-spores` sprite, now `SporeCloud` sparks and a ring, D152), one base class `FungusTrap` (idle, zone-triggered swell over the shared `TrapWarnings` duration, one burst, then spent; no re-arming); optional properties `zone`, `zoneLeft`, `zoneRight` (px, default 64); load-time placement rules in `RoomChecks.fungus` mirrored by `tools/check_tiled_links.py`; placed in `forest-0-lever` (room x 150), `forest-0-wall` (room x 380) and `forest-canopy` (room x 392; these were the first three; since [#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182) harmless ones stand in most open forest rooms, [TRAPS.md](TRAPS.md#honey-fungus-and-false-honey-fungus-honeyfungus-falsehoneyfungus))
- [x] Escalator — patrol, carries the player (including vertically), trigger toggles it
- [x] Directional actions (#95), one carried stone/portable torch, deliberate throwing and consumable fireballs with two authored +1 refills, capacity three, full-stock hints and a three-icon HUD; see [contract and dependencies](DIRECTIONAL_CONTROLS.md)
- [x] Trigger → actionable wall removal and torch toggle via Up (D126; Up + Action when it shipped)
- [x] Checkpoint → next level or ending; death in slow motion, the silver thread's pull under a death fade, then a room reset and respawn (no lives; D81; the fifth death in a room turns a page of the book instead, D217, D276; the Swamp's black water drowns him with no slow motion and no pull, D359)
- [x] Torch and firefly ambience (no torch stands in the Forest since #1180); the violet fog only in menus and between levels (since #903 the menus lie on the book, so it is seen while a level loads); a flat background colour per world (the property `background` of its `backdrop.tmx`, D92)
- [x] Shockwave/ripple/bomb-explosion shaders (ported to GLSL, see Assets below)
- [x] HUD, main menu, About, Options, pause menu
- [x] Continue / New Game with overwrite confirmation and automatic saves on entering each room ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205))
      on desktop and web; finishing the last level shows the ending, then clears the run save
- [x] Options → Accessibility → Longer warnings: an independent, persisted toggle (off by default), with no
      penalties. It makes every timed warning taken from `TrapWarnings.duration` twice as long, sampled when the warning
      starts: the traps' (a falling platform 1 s instead of 0.5 s) and the monsters' lethal wind-ups (both beetles, the
      snail, the spider's and the wolf's bite, the boss's specials). The RedMob's whip and the boss's sweep and counter
      warning (`TrapWarnings.unhalvedDuration`) are 1.5 times longer with it ([D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170), [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)).
      Movement and cooldowns are not scaled. It also turns off the wolf's answers to jumps and swings (D158, D165)
- [x] Options → Accessibility → Screen shake (D62): a persisted On/Off toggle, on by default; on the web the default
      follows `prefers-reduced-motion: reduce` until the player chooses. Off silences every camera shake,
      the boss shake included.
- [x] Options → Accessibility → Instant text (D11, #342): a persisted On/Off toggle, off by default. On, every healer
      dialogue line (`HealerDialogue.setInstantText`) is whole on its first frame and the first press advances.
      `KimeriaGame.instantText()` is read by the paged intro (#336): with it on, each page of the opening and the
      ending appears whole and turns at once.
- [x] Keyboard, mouse and gamepad menu navigation
- [x] English/Ukrainian/Polish/German/Belarusian localization, switchable from Options and remembered across launches
- [x] Shared local settings for language, display mode, sound, music, left-handed controls and
      longer-warnings assist; missing or invalid values use defaults (English on first launch, regardless
      of system locale). Settings use desktop preferences / browser local storage and keep
      the run's save in the same file without overwriting it.
- [x] Desktop build starts fullscreen; Options → Video has a Display toggle to opt into a windowed
      1280x720 window; the mode is remembered across launches (`~/.prefs/edgard-in-kimeria`).
      Window size and position are not persisted.
- [x] Main-menu music with fade in/out, button click/hover sounds, gameplay SFX
- [x] Options → Audio: Sound and Music (D141, #494; their own screen since D216), two persisted levels (#969, D273) of 0 to 100 % in steps of 10, 100 % by default, 0 is off; a press steps the
      level up by 10 % and past 100 % to Off. A save with the old On/Off keys keeps its choice (Off is 0 %, On 100 %). Sound scales and silences every effect,
      loops and the exit fanfare included (D189, #793); Music the menu and story tracks ([SOUND_DIRECTION.md](SOUND_DIRECTION.md)).
- [x] Options → Video ([#905](https://github.com/jlogicgames/edgard_in_kimeria/issues/905), D214): Display (where the host has it), a colour palette (off, three CGA palettes, 16
      colours, ZX Spectrum), a CRT monitor look and how much of them the text takes; all saved, all off by default. Card:
      [ART_DIRECTION.md](ART_DIRECTION.md#video-modes-d214-905).
- [x] NES-style story intro on every new game (#336, playtest F2): static pages in all five supported languages,
      black fades and a separate placeholder music loop. The text is cut into pages of whole paragraphs at load
      (`IntroPages`, measured with the body font; a paragraph taller than a page fails loudly instead of overflowing).
      On the book both leaves of a spread appear as one wave of ink, the right one 0.135 s after the left ([D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215)); on a page on
      black the paragraphs fade in one after another. Nothing scrolls and nothing turns
      by itself. A fresh key, gamepad button or click/tap shows the rest of the page or spread, then turns it; the last turn
      fades out. Left, Backspace, the pad's B or D-pad or stick left, or a tap on the lower left third goes back one page instead
      ([D320](DECISIONS.md#d320-the-book-has-one-pair-of-arrows-and-one-set-of-controls-1212-2026-12-28-amends-d77-d118-d196-d217), `ui.BookNav`). Escape, the system Back key, the pad's Start or the exit sign at the top right leaves the story at once; the pad's B does not. Input is ignored for
      `IntroScreen.INPUT_LOCK_SECONDS` after a page starts and after it is whole, so a held button cannot skip pages,
      and menu holds are ignored on entry. White arrows under the book (no words) show which way a press would act.
      The opening and the ending are each one page in all five languages (the longest opening, German, ends 258 px from
      the top of a 304 px page area). The layouts are cached per paragraph (`Overlay.bodyBlock`); the paged intro
      measured 0.0 B/frame until the book took the story over (#932); `AllocationBudgetTest.endingArms` measures the ending now. Paging by touch is single-finger (a tap while another finger is held turns no page). An icon-only skip button (top right, on every device since D320; D77) leaves the story and never also turns a page; the Ukrainian opening pages on the web were accepted by the author after playtest 2 raised nothing (2026-11-21, [PLAYTEST_2.md](PLAYTEST_2.md)); the ending page, de and be, and desktop: [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).
      `assets/audio/intro.wav` was made by the author by hand (not by `tools/audio`, [ASSET_INVENTORY.md](ASSET_INVENTORY.md)); replace it and
      `Msg.INTRO_LEAF_1` to `INTRO_LEAF_4` when revising the healer-narrated account of Kimeria and L'Kardina.
- [x] Optional forest healer: dialogue in all five supported languages, recipe checklist, paid elixir and
      repeated collection returns; D26 requires retained world state and passable mandatory routes (runtime work tracked in #158; see [authoring contract](ROOMS.md#puzzle-platformer-authoring-contract-d26))
      After repeated deaths in the boss fight without the elixir the healer offers to send Edgard back to gather (D183, #763: the
      10th death, then 15, 20, 25 ... after each refusal; accepting lifts the fight lock and rebuilds the level's mutable world as
      authored, keeping the secured loot and the killed monsters; run state, never saved)
- [x] Dev hotkeys: F1–F6, F8–F10 (video modes) and `~`, the list of these keys on the screen ([#1291](https://github.com/jlogicgames/edgard_in_kimeria/issues/1291)), in debug mode
      (see [Controls](GAMEPLAY.md#controls)). One table, `input.DevKey`, drives the key handling, what a browser must not act on and the list
      (`ui.DevKeyList`): a new debug key is a line there and its case in `KimeriaGame.onDevKey`. Under `./gradlew runDev` only, **F7** is the host's hot restart
      ([Live editing](#live-editing-gradlew-rundev)) and not in the list. A release build ignores all of them. The one exception to "nothing
is shown in release" is the level and room label ([#869](https://github.com/jlogicgames/edgard_in_kimeria/issues/869)) and, on the book, the scene's location code ([#1222](https://github.com/jlogicgames/edgard_in_kimeria/issues/1222)), drawn in every build
- [x] The pause as a page of the book (D326): the paused frame becomes an ink drawing on the left leaf, the menu stands on the
      right one; see Deviations below

## Known gaps

The Feature parity list above is a list of what works, not a promise that nothing is missing. Every open gap in this document is
here with its issue; when an issue closes, the same change removes the line here and the note where it is described.

- **Android app checks:** Android 8 (API 26), a tablet or other large screen, split screen, a physical gamepad and a lost
  graphics context on a device are not yet checked ([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765), see [Android app](#android-app)). The text on the app was
  unreadable for a third outside player and the font is being replaced ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771)); F-Droid as an extra channel, not yet
  submitted, is [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774).
- **Playtest changes seen only in the running game:** the ending page and German and Belarusian text on screen
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).
- **Released web build:** audio playback and load and frame times on the deployed Pages site are not measured
  ([#265](https://github.com/jlogicgames/edgard_in_kimeria/issues/265), see [Audit records](#audit-records)).
- **Batch flushes on the web build** are not measured; the per-level texture atlas work covers them ([#284](https://github.com/jlogicgames/edgard_in_kimeria/issues/284), see "Why a
  custom system and not `ParticleEffect`").
- **Third-party assets:** no row is open any more (the boss elixir icon was redrawn in #847); the provenance of every asset is in [ASSET_INVENTORY.md](ASSET_INVENTORY.md), and the remaining review is tracked in [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189).
- **Tablet fragments:** the F3 ripple's wave is the one picture of taking the forest guardian's piece of the tablet ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308, see Deviations); persistent tablet progress stays with [#136](https://github.com/jlogicgames/edgard_in_kimeria/issues/136) and [#127](https://github.com/jlogicgames/edgard_in_kimeria/issues/127).
- **`packageDesktop` Gradle deprecation** from `org.beryx.runtime`: no fixed release exists; it blocks the move to Gradle 10 until a
  plugin fix or the `Exec` fallback lands ([#267](https://github.com/jlogicgames/edgard_in_kimeria/issues/267), see "Known JVM / Gradle startup warnings").

## Deviations from the source projects

- **A pickup has no screen ripple (#402).** The Flame and Bevy versions distort the scene around a picked-up coin; here a pickup
  plays a spark burst and a faint ring (`effects.PickupSparksFx`, see Particles below) instead, because the lens hid the sparks.
  `RippleEffect` and its `screen_effects.frag` pass are kept for the room-change ripple ([#553](https://github.com/jlogicgames/edgard_in_kimeria/issues/553)) and the F3 debug hotkey; the wave is also the whole picture of the hero taking the piece of the tablet in the boss's victory scene ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308, [#136](https://github.com/jlogicgames/edgard_in_kimeria/issues/136): the ripple wave alone, without sparks or a ring, centred on the piece, with numbers of its own, guarded against mirroring and edge smear (`Level.PIECE_RIPPLE_*`, #1167), and `Level.activeRipple`): the offscreen buffer is rendered
  only while a ripple is live, a video mode is on (D214) or the game is paused (D326), and a second F3 ripple takes over from the first. The wave phase travels with
  time, as in Rust; Flame freezes it.
- **`Torch`'s particle system is an allocation-free reimplementation** on the shared
  `effects.KimeriaParticleSystem` (fixed struct-of-arrays, 96 slots per torch, a full pool drops the
  oldest particle, one seeded `RandomXS128` per system; 0.1 B/frame measured), not a port of
  dozens of independent per-particle timers driving Skia canvas draws with blur mask
  filters (`SpriteBatch` has no blur-mask equivalent). Visual language (flickering core
  flame, rising embers, drifting smoke, green magic sparkles) is kept, tuned down from an
  early pass that over-saturated to white with too many concurrent additive particles.
- **There is no chromatic-aberration glitch.** It is off by default in the Rust version and dead code in the Flame version; here it
  was the look of the pause until [D326](DECISIONS.md#d326-the-pause-is-a-page-of-the-book-the-room-becomes-an-ink-drawing-1224-2026-12-28-amends-d191-d208-d214-d217). Now `KimeriaGame.renderPausePage` draws the paused world, or the healer's scene, into the
  scene buffer without the HUD and marks the hero in the buffer's alpha (`markHero`, colour writes off), and `ui.PauseBook` draws that
  buffer over the open book through `pause_ink.frag`. With a video mode on, the page goes through a second buffer into
  `screen_effects.frag`. `UiState` stays `PAUSED` on the way back; `giveControlBack` ends it. If a driver rejects the shader, the plain
  frame lies on the leaf.
- **Mobile browsers** (**Implemented and supported: D61 cancelled only the native mobile version (its Android part is amended by [D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61), see [Android app](#android-app)), and a problem found on the browser version on a touch screen is real work ([D137](DECISIONS.md#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)).** Author iPhone play-through, 2026-11-05; fixes in D53 to D57, [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), closed 2026-11-07; the author confirmed portrait and landscape layout, sharpness, the light touch controls, the wake lock and the pause button on a real iPhone in Safari. The standing Android Chrome, tablet and mid-range-phone frame-rate check campaign is **Cancelled (D61): will not be implemented** (was tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)); a check an issue asks for is not part of it. The Android Chrome text, pictogram and tutorial boxes of [#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491), [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492) and [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496) were ticked by the author on 2026-11-25 without a recorded real-phone capture; the evidence recorded is an Android emulator run (Pixel 9 AVD, Chrome 133, portrait and landscape, 2026-11-25), and the notes are in D137, D138 and D139):
  in portrait the picture is pinned to the top and the stick and buttons sit in the strip below it
  (`ui.TouchLayout`), with a large rotate prompt above the controls (a pictogram of a phone that turns to landscape and back, and the text in a 30 px font, D140, in menus, the story, dialogues and play; `ui.RotatePrompt` places it clear of the controls, the touch tutorial's hand and ring and the pause button, and on a short strip drops the pictogram and then, in play, the text); in landscape on a window wider than 16:9 the stick is in the left bar
  and the buttons in the right bar beside the picture (D54); on every touch landscape window the picture shrinks to leave bars of at least 104 units so nothing covers it (D56); the canvas is backed with physical pixels (`usePhysicalPixels`, width x `devicePixelRatio`, D57) so pixel art and text stay crisp on 2x/3x phones; the page uses the visible viewport (`100dvh`), no scroll or
  zoom; text has a minimum size on the screen (D137): when the picture is drawn below 1 CSS px per unit, which is every touch window but a large tablet, the label and the body take their 18 px fonts and the dialogue its 20 px one (`ui.FontSizes`, chosen from `TouchLayout.cssPerUnit()`), at least 11 CSS px on a 390 px portrait phone (`TextMinimumSizeTest`; a 360 px wide portrait phone draws the body at 10.1, below that rule, whose stated range starts at 384 px); the screen wake lock is requested while the page is visible. **What iOS cannot do:** iPhone
  Safari has no page Fullscreen API and a web page cannot hide its toolbars, so there is no fullscreen
  button on iPhone and a Safari tab always loses some height to the toolbars. Fullscreen and the
  Add to Home Screen app were dropped as not needed (author decision, 2026-11-07); the code stays
  (`DisplayControl`, the release page's standalone metadata and manifest, the Options → Video "Display" item
  where the Fullscreen API exists) but is not required or verified on a device. Android
  Chrome and desktop browsers do have the Fullscreen API and get a "Display" item under Options → Video. The wake
  lock needs iOS 16.4 or newer; before that the screen still auto-locks.
- **Fullscreen:** desktop windows via Options → Video (LWJGL), browsers that have the Fullscreen API via
  `DisplayControl` (web launcher, `PageFullscreen`; Esc there is [D335](DECISIONS.md#d335-one-esc-in-a-browsers-full-screen-1250-2026-12-30-amends-d53)). The [Android app](#android-app) is always full screen and offers no Display item
  ([D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61)). There is no iOS app ([D61](DECISIONS.md#d61-no-native-mobile-version-the-release-is-desktop-and-web)).
- **Menus are hand-drawn immediate-mode UI**, not Scene2D, to avoid pulling in a full
  Scene2D skin for a handful of simple screens. A menu frame allocates nothing ([#464](https://github.com/jlogicgames/edgard_in_kimeria/issues/464)):
  `ui.Overlay` lays a string out the first time it is shown and keeps the `GlyphLayout` (the body and hint ones are dropped
  when the text tier changes, D137), queues text draws in reused arrays and keeps the mouse position in fields. The kept
  layouts assume a **fixed set of strings** (the catalogs and what is built from them): a new "Label: value" button uses
  `ui.ValueLabel`, which joins the two only when one changes, and a string that changes freely needs a layout of its own,
  as the FPS counter has in `Overlay.topRight`. A `GlyphLayout` is drawn in the colour it was laid out with:
  `BitmapFont.setColor` at draw time does not tint it.

## Architecture

The whole game renders through a **Y-down** `OrthographicCamera`
(`camera.setToOrtho(true, ...)`, see `KimeriaGame`) on purpose: every coordinate in the
source projects, and in the raw `.tmx` level files, has (0,0) at the top-left with Y
growing downward. Matching that convention meant the ported physics, collision and spawn
code (`Player`, `CollideBody`, `Level`) could be translated close to line-for-line instead
of flipping signs throughout. The consequence: every loaded `TextureRegion` (see `Assets`)
is pre-flipped vertically to compensate, since libGDX's default texture orientation assumes
a Y-up camera. Text is the exception — a `BitmapFont`'s glyph quads are built from UVs
baked into each `Glyph` at generation time, not from its page `TextureRegion`, so flipping
the region has no effect on it; text is instead drawn through a separate, plain Y-up
projection sized to the same logical resolution (see `Overlay`'s and `Hud`'s class docs).

Level data (`.tmx`/`.tsx`) is read with a small hand-rolled parser (`tiled.TiledMapData`)
instead of libGDX's `gdx-tiled` extension, specifically to avoid that extension's
row-flipping (which assumes the same Y-up convention) and keep tile/object coordinates
identical to the source file.

**How a level loads (D286, [#977](https://github.com/jlogicgames/edgard_in_kimeria/issues/977)).** `world.LevelPlan` reads `tiles/<level>.level` and the maps it names (a cave through its room's `DecoyPortal`, a wolf den through its room's `DenPit`, D306); there is no other way to load a level.
`RoomLayout` holds the rooms with their bounds, entrances and exits, and `RoomMap` is one room's map: checks, spawning and collisions read a room only through it. `Level` works in the
current room's coordinates. Rooms overlap there, so never look for an object's room by its x across a level, and never name an object by its id alone: `RoomObject` is a room's name and
an id, and it is what the kept pickups, the killed monsters, the inventory and the save use. All maps of a level load together; an unknown property, a missing map, a room named twice, an
object of an unknown type or a cave without rock fails the load and names the line or the object, on the web too. A room kills in a strip 16 px under its bottom edge.

**Who knows the `Level` (#977).** `Level` runs the frame, the rooms and the levers. What moves in a room does not know it: `RoomGround` answers what is solid, where the room ends and what else is in it, and
`RoomFx` holds the effects, the shake and the camera's view; `Spawner` hands both to every monster and the ground to the carried stone and torch; `Player` makes the fireball with both. Traps get callbacks, and what they sound, throw and shake is in
`TrapCues`. `LevelUsersTest` lists the five files that may
name `Level`, each with its reason, and the list only shrinks.

The hero's body is 14x28 at offset (17, 20) in his 48x48 box, bottom on the floor line; its size, run speed, gravity and jump
are constants of `Player` ([D166](DECISIONS.md#d166-the-heros-body-is-1428-and-he-runs-and-jumps-in-proportion-705-2026-11-28-amends-d79-d98-d151-d154)), mirrored by `tools/check_tiled_links.py` and `tools/parallax_mock.py`. The monsters keep `GravityBody`'s values.

The follow camera (`Player.updateCameraPosition`) is clamped to the current room. Sideways its focus has a dead zone three hitbox
widths (42 px) wide. Vertically the focus has slack upward only, and the camera eases to it (`VerticalCameraFollow`, [D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)).
Room changes cut under black; a respawn pans (D3).

### Scenery layers and the foreground (parallax, [#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236))

`TiledMapData` keeps three things apart. The **play layer** is every tile layer that is not scenery: it fills `backgroundGrid`, nothing
else reads the other layers' cells for collision. A **scenery layer** (`SceneryLayer`) is a tile layer with a `parallaxx` or `parallaxy`
attribute (Tiled writes them for a factor other than 1) or the layer property `scenery=true` (the factor-1 `floor-decor`, `play-above`, `play-below`, and `play-half` and `play-aside-N`, play tiles 8 or N px right of the columns, D297, D299).
It carries its factors, `offsetx`/`offsety`, `opacity`, the cloud properties `driftx` (px/s) and `wrapx` (px), and its cells already
resolved to `TextureRegion`s; its width and height are its own. A **foreground group** (`ForegroundGroup`) is an object group whose name
starts with `foreground`: tile objects (`gid`, flips; Tiled stores the bottom edge, the parser keeps the top) positioned relative to one
room, the group property `roomx` that room's x in the map and `parallaxx`/`parallaxy` the factor (1.6; a room's second group
`foreground-near-<room name>`, the giant leaves, 2.2, D143). A map may list several tilesets
(sheets and collections of images, `region(gid)`); the first one is the play layer's.

`world.ParallaxRenderer` draws them from `Level.render`: `renderBack` (the scenery layers in file order) before `renderBackground`,
`renderFront` (the current room's foreground groups, in file order) after `fairy.renderFront`; the HUD stays its own later pass. The maths: a layer
point sits at `x - f * (camX - originX)` on screen, with `originX` 0 for a map-wide scenery layer (minus the room's `backdropx` for the layers of a world's `backdrop.tmx`, which repeat every `wrapx`) and the room's left edge for the
foreground, and at `(y - originY) - f * (camTop - originY)`, with `originY` the room's floor camera top
(`FallingTrapLayout.floorCameraTop`) and `camX`, `camTop` the camera's true edges; neither is snapped (D154, so the layers glide with the
camera), and a factor of 1 draws exactly on the play layer. Clouds add an accumulated drift, fractional and never snapped so they glide (advanced in `Level.finishUpdate`, wrapped at `wrapx`), the moon is a
factor-0 layer. A layer with the property `fogtop` has a bank of shader fog over it (`world.GroundFog`, D353, the Swamp). A room change moves the foreground's origin: `RoomFade` hides the jump; map-wide layers hold their place while the rooms share a floor camera top (all forest rooms do). The clouds run on game time (`Level.update`), so they stop in the pause and the fades. A group's `y` is in map coordinates and the group must be named `foreground-<room name>` or `foreground-near-<room name>` with `roomx` = that room's x (checked at load). Nothing allocates per frame (index loops, regions
resolved at load; `AllocationBudgetTest.forest1ParallaxLayersAndForeground`).

`tools/parallax_game.py` installs the exported layers into `assets/` and lays the drawn layers of each room map over its collisions; it keeps the foreground, the floor decor and every tile that is already right (`--floor <room>` lays the decor anew) (idempotent, tested by `test_parallax_game.py`;
it also retiles each play layer, D112; a cave, D209, gets its rock layers, bare-stone floor and ceiling tiles instead of a foreground, `tools/cave_rooms.py`);
`python3 tools/parallax_mock.py --check --game` checks the foreground of every room that has one against the map's objects
(`validateParallax`), the middle of every long room (D153) and, in the Swamp's rooms, the twin trees (D346) and the moon (D354). Every room has a foreground, except the caves.

**Which maps make a level, for the tools ([#977](https://github.com/jlogicgames/edgard_in_kimeria/issues/977)).** `tools/tmx.py` (standard library) is the one place that
knows how a level is stored. `tmx.level(name)` gives `[(room, map path)]` in play order from `assets/tiles/<level>.level` (`property <name> <value>`
and `room <name>` lines), one `assets/tiles/<world>/<room>.tmx` per room from x 0, a cave named by the `DecoyPortal` of its room (a wolf den by its `DenPit`, D306); the
distant layers are `<world>/backdrop.tmx`. Around it: `level_names`, `level_maps`, `room_file`, `level_name(path)` (the level a map belongs to), `map_files`,
`is_shipped`, `read` (a root that remembers its folder, which its tileset sources are relative to) and `check_layout()`, which `check_tiled_links.py` runs
and which fails a listed map that is missing, a map no list or portal names, a map beside the lists and a room name used twice. The tools read inside
a map with `xml.etree` and ask `tmx` for the maps. The Java tests do the same through `testsupport.LevelMaps`; a test map of one room (`<name>.tmx` of the test resources) is served as a level of one room by
`testsupport.FixtureFiles`, several rooms are a list and a folder there too.

### Wind and leaf glints ([#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593))

The card is [ART_DIRECTION.md](ART_DIRECTION.md#wind-in-the-crowns-d163-593) (D163). A world whose `backdrop.tmx` has the property `wind` gets gusts in its rooms (a cave has none).

- **`world.Wind`** is the gust model: `reset(seed, left, right)` on every room start, `update(dt)` only from `Level.updateWorld`, then
  `gust`, `blowing`, `width`, `frontX(lag)`, `strength(lag)` and `intensityAt(x, lag)`. A stage passes its own `Wind.Profile`; the
  forest's is `CrownGlintFx.FOREST_WIND`. Widths and periods come from the stateless `Wind.hash(seed, gust, salt)`, the seed from the
  room's id, so desktop and web show the same gusts.
- **Patches** are baked: `python3 tools/wind_spots.py` lays its typed masks on the art in the grids' `leaves` boxes and writes
  `assets/wind/forest-spots.txt` (a patch per line: its top-left, then runs of leaf pixels).
  Run it after any change to a crown grid, `mid.grid`, `grove.grid` or a glint colour; `validateWindSpots` (`--check`, in
  `:core:check` and the release builds) fails a stale file, a sheet that differs from its grid or a colour over its limit. A new
  crown joins once its grid types a box under its frame; its `Decor` kind must be the grid's name. `world.WindSpots` places the
  patches into a room at load: crowns by `Decor`'s draw position and mirroring, in draw order (a later crown's frame removes the
  earlier patches under it), mid and grove by walking the layer's cells (`SceneryLayer.gids`, `TiledMapData.tileSource`).
- **`effects.CrownGlintFx`** lights them, one particle system per depth. Mid and grove particles stay in layer coordinates and are
  drawn at the layer's base through `ParallaxRenderer.LayerOverlay`, right after their layer; `ParallaxRenderer.layerBaseX/Y` is
  the one formula both the draw and the effect use (sideways snapped, vertically the camera's true top, D154), so a glint stays on
  its leaf while the camera eases up and down (`WindRoomsTest`).

Package layout:

- `entity.player.Player`, `entity.enemy.{Enemy,RemainsEnemy,BodyEnemy,FallenEnemy,Bat,YellowMob,RedMob}` — actors (`RemainsEnemy` is the one body machine: fall, stomp, sway, crumble, burn; on it stand `BodyEnemy`, which also holds what the living ones share (notice, warning, patrol, the check of their range), for the eight monsters with their own death pose, Beetle, Hedgehog, Snail, Spider, Wolf, Owl, Magpie and FlyingBeetle, and `FallenEnemy` for the Bat and the two mobs); `entity.Sway` — the one damped swing of the bodies and the flowers (D291)
- `entity.items.*`, `entity.environment.*`, `entity.objects.*` — level objects
- `physics.{GravityBody,CollideBody,CollisionUtils}` — gravity and AABB collision (which face a body leaves a solid block by: [D10](DECISIONS.md))
- `effects.*` — particle/shader effects
- `world.Level` — a level in play: the current room, the per-frame update/render pass; `world.ParallaxRenderer` — its scenery layers and foreground
- `world.RoomMap` — one room with the map objects that stand in it, the view through which checks, spawning and collisions read a room (#977);
  `world.Spawner` — makes a room's objects as it starts; its table `TYPES` gives every object type its load check and its maker, so a new monster or trap is one line there;
  `world.RoomMemory` — what is remembered of the rooms (pickups, the dead, each room as it was left, the side trip); an object with a state to keep implements
  `entity.Restorable`; `world.RoomHints` — a room's hint zones;
  `world.RoomChecks` — its load checks: every room is checked when the level loads and sees only its own objects, so a lever drives a mechanism of its own room
  (`RoomChecksTest` has a broken map for each check); `world.LevelFacts` — what a level holds and its healer asks (coins, pages, ingredients, price, the
  healer's and the boss's room), counted once from the room maps, also for a level that is not being played
- `ui.*` — HUD, menus, keyboard/gamepad/mouse navigation
- `localization.*` — typed `Msg` keys, five UTF-8 catalogs, English fallback and strict
  validation; see [localization](LOCALIZATION.md)
- `input.GamepadInput` — generic Xbox-style controller mapping via `gdx-controllers`
- `input.GameplayInput` — per-device action and ranged fresh presses and the active-device prompts; behind it `RangedStock`
  (root package) owns run and level ammunition, and `Level` snapshots the room's stock;
  `entity.items.Carryable` and `entity.items.Fireball` are the real handlers behind the directional dispatcher
  ([DIRECTIONAL_CONTROLS.md](DIRECTIONAL_CONTROLS.md))
- `ui.TouchControls` — two-axis on-screen stick and the three buttons, **Jump**, **Action** and **Ranged** (the one place they are named here; [GAMEPLAY.md](GAMEPLAY.md#controls) has the bindings) (the Action and Ranged ones carry a pictogram per state, `ui.TouchGlyph`, D138; the first rooms of `forest-0` show a touch tutorial, `ui.TouchCoach`, D139) and a top-centre pause button (D52); in portrait they move into the strip under the picture, in any touch landscape window into the side bars (`ui.TouchLayout`, `ui.PlayfieldViewport`, D53, D54); their art is the light high-contrast set in `assets/images/HUD/touch/`, authored as grids in `art/hud/touch/` and exported with `tools/touch_control_sprites.py` (D55)
- `KimeriaGame` — the whole game and its menu states in one place
- `lwjgl3/src/dev` — `runDev`'s launcher, compiler, watcher and reloader (`DevHost`); a source
  set of its own that no release build includes, see "Live editing" above

A fixed-timestep physics accumulator (matching the source projects) was tried and dropped:
even at a rock-steady 60fps average, real frame durations wobble slightly around 1/60, so
the accumulator would sometimes step physics twice in one rendered frame and zero times in
the next — invisible in an FPS counter but visible as jittery movement. `Player` instead
steps physics once per rendered frame with that frame's own (clamped) delta. The whole of play takes the same step:
`KimeriaGame.updatePlay` limits the frame time to 0.05 s before anything advances, so after a stall (a dragged window, a hidden
tab, sleep) the world moves no further than the hero, and below 20 fps all of play slows down together (D160).
Every reader of the frame time takes `FrameTime.seconds()`, which is never below zero: the web build measures a frame with the
system clock, so a clock that is set back would otherwise run timers backwards. `KimeriaGameClockSetBackTest` fails a second
reader of `getDeltaTime` in `core/src/main` or `web/src/main`. So `dt` can be exactly 0: guard a division by it.

### Per-frame allocation

Per-frame code (`update*`, `render*`, `draw*` and what they call) must not allocate; the rule is in `AGENTS.md`. It is guarded twice:
[`AllocationBudgetTest`](../core/src/test/java/com/jlogicsoftware/kimeria/AllocationBudgetTest.java) measures bytes per frame
(`ThreadMXBean`) against ceilings, and [`tools/check_allocations.py`](../tools/check_allocations.py) (`validateAllocations`;
by default the whole branch since the merge-base with `origin/main` plus uncommitted edits, `-PallocationBase=HEAD` for
uncommitted edits only) rejects allocation on changed lines of per-frame methods. What exists and its measured ceilings: "Particles and the allocation guard" below.

### Game state, progress and saves

Gameplay rules and their rationale are in [docs/DECISIONS.md](DECISIONS.md). The
parts that shape the code:

- **A run is described by `KimeriaGame.StartData`** (level index, coins at the level's start). `startGame(data)`
  builds a player and a level from it, and `Continue` and `New Game` are just two ways of
  producing a `StartData`: `New Game` uses `StartData.newGame()`, `Continue` uses the saved one.
- **Saved progress** lives in the same libGDX `Preferences` file as settings
  (`Settings.PREFS_NAME`), under `Settings.KEY_NEXT_LEVEL`, managed by `SavedProgress` (a save whose `level-order` is not `Settings.LEVEL_ORDER` is no save, D286): the level to play, the room last entered with what is secured there
  (`RoomSave` under `Settings.KEY_ROOM_SAVE`, written by `KimeriaGame.saveRoom` at every room entry, [D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)), plus the told spreads of the tale as a bitmask over `ui.TaleSpreads` under `Settings.KEY_TALE_UNLOCKED`
  (#775, D191; written in the same flush by `save(index, taleMask)`, cleared with the run, a legacy save shows the opening), and no death count (the child's page counts deaths per room in memory, D276; `Settings.KEY_RUN_DEATHS` is a legacy key that a New Game's clear removes). The lore pages the run holds (#777, D199) are the bits of that mask for the ten page entries (`TaleSpreads.PAGES_MASK`; pages 7 and 8 are bits 11 and 12, D306; pages 9 and 10 are bits 21 and 22, D355); the reader ("Tale so far") draws the whole book from that mask, eighteen spreads of two leaves (`TaleSpreads.BOOK_ORDER` places the entries in the order of the tale: the opening, the healer's words up to the witch, the lore pages with 7 and 5, 8 and 6, then the rest, D337, and last the Swamp's 9 and 10), a leaf whose bit is not set as a torn-out leaf ([D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199); the save format is unchanged and the mask keeps its bits, gaining bits 13 to 20 for the healer's pieces ([D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215): written the moment a scene opens by `SavedProgress.addTold`, and read off the older flags for an older save by `KimeriaGame.healerBits`) and bits 8 to 10 for the chapters of the forest seams (`ChapterSeam`, D293), each set when its seam opens and, when restoring, read off its flag (`forest-chapter-told`, `wolves-chapter-told`, `owls-chapter-told`) by `KimeriaGame.chapterBits` so a run saved before the book listed it shows it held; a later chapter registers as D200 says, [#805](https://github.com/jlogicgames/edgard_in_kimeria/issues/805)), and where it opens is session memory in `KimeriaGame.taleSpread`, never saved (the first unread page's spread, else the spread last left; reset by New Game and by a released game); the pages already read are a second key, `Settings.KEY_PAGES_READ` (`pages-read`), written in the same flush by `save(index, taleMask, pagesRead)` and cleared with the run. In play the pages are in `ArtifactInventory` (`collectPage`, `pagesMask`, `securedPagesMask`), the same provisional and kept sets as the ingredients, so a death before a checkpoint loses them (D26); a Continue restores them with `restorePages`. The save is written automatically on entering each room of the main route and when a level is completed (no manual save; D226), plus one optional key beside the room save,
  `Settings.KEY_SIDE_TRIP` (`side-trip`, `"<level index>:<side room name>"`, [D205](DECISIONS.md#d205-the-decoy-portal-and-the-side-trip-854-853-2026-12-05-amends-d71-d72-d105-d123)): `SavedProgress.setSideTrip` writes it when the hero goes into a side room and `clearSideTrip` removes it when he comes out, and `save`, `clear`, Restart Level and the level load that used it remove it too; `SavedProgress.sideTrip()` returns the side room only for the saved next level, so a Continue opens that level in the long room beside the decoy, and an old save, a stale or a malformed value Continues at the level's first room as before (a side trip in the first level of a new run, or a second quit after a Continue has spent the mark, has no mark to continue from; kept as it is, accepted by the author 2026-12-06, [#860](https://github.com/jlogicgames/edgard_in_kimeria/issues/860))
  (the last level shows the map and then the ending, [D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293); completing the ending deletes the run save), and read once when the main menu is built or shown. "A save exists" is a single predicate that the main
  menu uses to decide whether to show `Continue`.
- **The main menu hides `Continue` until a save exists.** `MenuItem` has an optional visibility predicate
  (default: always visible), honoured by layout, drawing, mouse and keyboard/gamepad navigation.
  Continue is preselected whenever the main menu opens with a valid save.
  Missing, malformed or out-of-range saved indices hide Continue; no index is clamped.
- **`New Game` over an existing save asks for confirmation** before overwriting it, using the
  same `Menu` mechanism as the other screens (a small confirm menu state, Cancel selected
  by default). Confirming clears the old save before the story intro; the new run
  saves as its first room opens. Cancelling leaves progress untouched.
- **Persistence uses each platform’s libGDX `Preferences` backend** and flushes every write:
  desktop preferences are stored on disk, web preferences in browser local storage, Android preferences in the app's
  shared preferences.
  `Settings` loads one snapshot, exposes typed option keys and flushes each changed setting
  through one write path. A failed settings read uses defaults; failed settings writes keep
  the choice for the current session and report the storage error. The desktop launcher uses
  the same helper with `Lwjgl3Preferences` before libGDX starts. A phone's browser version uses browser local
  storage; the Android app has its own preferences, with the same names and keys, and shares no save with the browser.
- **Death does not touch the save.** It resets the current room in memory (see D3), with a fast path
  that bypasses the loading screen, and the save only changes as a room is entered.
- **Continue vs Resume:** `UiState.PAUSED` and the pause menu's *Resume* continue the live run;
  *Continue* on the main menu loads a saved run into a fresh `StartData`.
- **Leaving the game (D164):** `KimeriaGame.pause()`/`resume()` are the backends' calls, not the pause key. `pause()` opens the
  pause menu only over a running level and `updatePlay` holds one that becomes ready meanwhile. The LWJGL3 backend calls them
  when the window is minimized and, set in `Lwjgl3Launcher`, when it loses focus; the TeaVM backend calls them for a hidden
  page, and `WebLauncher` adds window `blur`. The focus-loss half is off in a developer run. A minimized desktop window keeps calling
  `render()`, so nothing may rely on frames stopping. The Android backend calls them when the activity pauses and resumes, and
  `AndroidLauncher` also on every change of window focus, in debug builds too.

## Assets

Images, audio and the original Tiled maps come from the Flame project's `assets/`.
`forest-2` has since been extended in the same tileset, and `forest-3` holds the rooms moved out of it (D243).
`main_menu.mp3` is pulled
from the Rust version, which has it and the Flame baseline doesn't (libGDX's WAV decoder
rejects `WAVE_FORMAT_EXTENSIBLE`; every sound effect is now generated as plain PCM, see
"Original synthesized sound effects"). The GLSL shaders under `assets/shaders/*.frag` are ported from the
Flame project's Flutter `FragmentProgram` shaders (already GLSL, just wrapped in Flutter's
`runtime_effect.glsl` macros) to plain desktop GLSL consumed via libGDX's `ShaderProgram`.

### Web loading screen ([#822](https://github.com/jlogicgames/edgard_in_kimeria/issues/822), [#824](https://github.com/jlogicgames/edgard_in_kimeria/issues/824), [#921](https://github.com/jlogicgames/edgard_in_kimeria/issues/921))

`web/.../KimeriaPreloader.java` is the TeaVM backend's preloader. Its contract is unchanged: load the logo art first, preload the assets,
watch the queue, call `setPreloadReady()`. The logo is the closed book (`images/ui/book-cover.png`); the font's two files and the chosen
language's catalog are asked for ahead of the rest, so the title can be drawn on the cover while loading. `ui.LoadingScene` (core) draws the
whole picture, the cover (`ui.BookCover`), the title and the bar on black, laid out on the game's 640x360 screen through the game's own
picture layout (`PlayfieldViewport.follow`), so the web start screen draws the cover on the same pixels. The progress follows the share of the
queue loaded, at most 1.6 per second (`KimeriaPreloader.FILL_SPEED`), and the hand-off follows as soon as the bar is full. With the cover
missing the bar still shows, the start screen shows the title and "Play" on black, and the game starts (`BookCover.orNull`). The art is
described in [ART_DIRECTION.md, "The book tells the tale"](ART_DIRECTION.md#the-book-tells-the-tale-d217-903-904); the decision is
[D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), which replaces the look of [D212](DECISIONS.md#d212-the-web-loading-screen-is-a-hand-typed-pixel-shield-with-a-progress-bar-again-824-2026-12-09-supersedes-d201).
The picture ships on every platform. `LoadingSceneTest`, `tools/test_book_cover.py` and the allocation test cover it. Checked on 2026-12-09 on
the web build in headless Chromium at 1280x720, 390x844 and 844x390: the cover, the title and the bar while loading, "Play" in the bar's
place after it, and with the cover answered by 404 the bar alone, then the start screen. A real phone and a real throttled network are not
checked yet ([#921](https://github.com/jlogicgames/edgard_in_kimeria/issues/921)).

### Original synthesized sound effects

Every sound effect is project-original (`jump`, `hit`, `bounce`, `collect`, `disappear`, `boss_hit`, `boss_restore`, `button_click`, `dust_puff`, `wall_rumble`, `grit_fall`, `explosion`, `stone_impact`, `branch_impact`, `platform_crack`, `decoy_enter`, `decoy_return`, `portal_open`, `ladder_move`, `lift_move`, `wall_creak`, `wall_knock`, `flower_open`, `log_rise`, `mire_step`, `mire_pull`, `mire_deep`, `mire_free`, `mire_drown`, `crust_crack`, `crust_break`, `water_drown`, `flood_burst`, `flood_gurgle`, and the non-effect `keepalive`): synthesized by
`tools/audio/generate_sounds.py` (stdlib only, fixed random seeds, byte-identical on every run; 44.1 kHz,
16-bit mono PCM). Licence: the author's own work, Apache-2.0 like the code (D207), the same as `intro.wav`, which is hand-made and not generated. Regenerate with
`python3 tools/audio/generate_sounds.py`; every parameter is a named constant at the top of the script.
`tools/test_generate_sounds.py` checks determinism, format, duration bounds, peak (at most -1 dBFS), no DC
offset, and that the shipped files equal the script's output. `python3 tools/audio/analyze_sounds.py [--png DIR] FILE...`
prints duration, peak, RMS and spectral figures and can render waveform previews.

- The jump (inherited from the Flame/Rust versions) was replaced on 2026-11-12 by a synthesized
  breathy, throaty effort "ha!" grunt. The author chose it on audition (earlier "hup" and nasal "hm" versions were
  rejected) and wants the crude, 90s-speech-synthesizer character kept. The sound approach, recipes and the
  procedure for new sounds are recorded in [SOUND_DIRECTION.md](SOUND_DIRECTION.md).
- `dust_puff.wav`, `wall_rumble.wav` and `grit_fall.wav` are the sounds of the environment effects in #239: `Player.playerJump` plays the first on a ground jump (and the landing at 0.6 volume), neither in the Swamp's mire (`MireCues`, #782), and
  `Level.bossLiftMove` plays the other two when the boss's lifts move (the rumble is a seamless loop, stopped when they stop; a lever's wall has its own sounds since D332) (all behind `game.playSounds()`).
- **First sound lost (2026-11-13, web build; desktop is not affected as far as the code shows).** The sounds were created on
  their first play. On the web that makes a new Howler instance in the middle of the game, which also creates the audio
  context after the key press that would have unlocked it, so the first jump was silent and the second was heard. Howler also
  suspends its context after 30 s without sound and resumes it from the next play, which comes from the render loop and not
  from an input event; a browser may refuse that, so the first sound after a pause was lost again. Fix: `Assets.preloadSounds()`
  creates every effect at start-up (`Assets.SOUND_EFFECTS`, checked by `SoundPreloadTest`), and `WebLauncher.keepAudioAwake()`
  turns `Howler.autoSuspend` off and resumes a not-running context inside every key, pointer and touch event. The root cause
  was read from the Howler 2.2.4 source and the backend, not reproduced in a browser: the author has to listen in the web
  build (first jump after load, and after more than 30 s of idle).
- **Sound starts late after silence (macOS desktop, #316, open).** Reported: after about a second without any sound the
  next one is audible only from ~0.5 s on (its start is lost); while sounds follow one another all are heard. The
  symptoms match an output pipeline that idles after a silent second and needs ~0.5 s to wake (Bluetooth, some macOS
  outputs). Mitigation, desktop only: `KimeriaGame.updateAudioKeepAlive` loops `keepalive.wav` (-65 dBFS RMS noise, see
  [SOUND_DIRECTION.md](SOUND_DIRECTION.md)) through the same `loops` map while `playSounds` is on; it stops when sounds are
  switched off and on `dispose`, and is restarted if its handle is gone. `Lwjgl3Launcher` enables it
  (`KimeriaGame.setAudioKeepAlive`); `-Dkimeria.nokeepalive=true` turns it off for an A/B comparison; the web build does not
  use it (it has its own hardening above). With `-Dkimeria.debug=true` the console logs once per sound the time `play()`
  took and the keep-alive state. The Lwjgl3 audio config (`setAudioConfig`: 16 sources, buffer size 512, count 9) is left
  alone: buffer size and count are used only by `AudioDevice` (raw PCM streaming), not by `Sound`, so shrinking them cannot
  change this latency. **Not verified on hardware:** the cause is a hypothesis and nobody has listened on a Mac; the author
  must test with the affected output device (#316 stays open until then; remove this note when it is closed).
- **All sound effects are voice-synth in the jump's style (#313, done 2026-11-13).** The author decided that every effect is
  redone in the jump's voice-synth style and accepted each of three audition batches (the hero: `hit`, `bounce`, `collect`,
  `disappear`, `dust_puff`; boss and menu: `boss_hit`, `boss_restore`, `button_click`; environment: `wall_rumble` growling
  loop, `grit_fall` whispered patter). Files were replaced in place, so names and call sites are unchanged. Inventory,
  recipes and levels are in [SOUND_DIRECTION.md](SOUND_DIRECTION.md); `tools/test_generate_sounds.py` pins the levels (voice
  set within 3 dB of the jump's RMS, ambient sounds quieter) and checks that every effect is audible and plain PCM.
  The bomb and explosive-trap explosions have their own `explosion` (#324, awaiting the author's audition; `Bomb.explode`
  and `TrapCues.explosiveBlast`). `main_menu.mp3` (written by the author) and
  `intro.wav` (made by the author by hand) are the two files not synthesized.

### Known JVM / Gradle startup warnings

`./gradlew run` and the packaged build start with no JVM `WARNING:` lines on JDK 25+:
`lwjgl3/build.gradle.kts` passes `--enable-native-access=ALL-UNNAMED` (libGDX's
`SharedLibraryLoader` calls the restricted `System::load`) and selects LWJGL's FFM memory
backend instead of its `sun.misc.Unsafe` one. Two cases remain, both outside our scripts:

- **Running the fat jar with `java -jar`** (`buildDesktop`) still prints LWJGL's
  `sun.misc.Unsafe::objectFieldOffset` warning on JDK 25. The jar's flattened layout drops
  LWJGL's multi-release FFM classes, so the backend can't be switched there. The warning is
  harmless; the jar's manifest already carries `Enable-Native-Access`.
- **`packageDesktop`** prints one Gradle deprecation ("Invocation of Task.project at
  execution time", from `jpackageImage`) from `org.beryx.runtime` 2.0.1. Checked 2026-12-04:
  2.0.1 (2025-11-06) is still the latest release and upstream has no commit since, so there is
  nothing to upgrade to. The plugin reads `Project` inside its task actions
  (`JPackageImageTask`, `JPackageImageTaskImpl`), so no setting in our scripts silences it.
  Gradle's message says it becomes an error in **Gradle 10**; the wrapper is pinned to 9.7.1, so
  nothing breaks until that upgrade. The build must not move to Gradle 10 before one of these
  lands: a fixed plugin release, or the fallback of replacing the plugin's `jpackage` step with
  `Exec` tasks that call the JDK's `jlink` and `jpackage` directly with the arguments already
  in the `runtime {}` block (`org.panteleyev.jpackageplugin`, 2.1.0, is the one maintained
  wrapper found, not yet tried). Either is verified on all three OSes through
  `deploy-desktop.yml` ([#267](https://github.com/jlogicgames/edgard_in_kimeria/issues/267)).

## Sprite artwork guard

`./gradlew validateSpriteArt` runs the source-art policy and new world/HUD PNG contract checks.
The source policy reads the core Java sources and the offline art sources in `tools/` and `art/`: Python there
may not use `ImageDraw` or `putpixel`, and Java there may not paint shapes.
The latter inspect PNG metadata with the Python standard library: world native
dimensions, indexed palette up to 16 entries and binary alpha; HUD 128×128 indexed
exports up to 256 entries; the touch-control PNGs in `assets/images/HUD/touch/` (D55) are 64x64 / 32x32 indexed (the book's arrow 14x16), up to 16 entries, binary alpha; the dialogue screen PNGs in `assets/images/ui/dialogue-*.png` (D78) are indexed, up to 16 entries, opaque or binary alpha (`sprite_layouts.DIALOGUE_SHEETS`). Legacy multi-frame sheets remain separate authored assets. Core `check`, the
actual desktop JAR/native-packaging dependency and TeaVM release-build task depend
on it, including when called directly instead of using the root aliases. Python 3
is required for this developer check; no Python is shipped with the game. Asset
export alone additionally uses Pillow. `python3 tools/test_sprite_art_guard.py`
exercises rejection and hook exit behavior.

The checked-in `.codex/hooks.json` (Codex) and `.claude/settings.json` (Claude Code) configure synchronous
PostToolUse/Stop checks, including the style-system dispatcher (below). `.claude/settings.json` also runs the agent and
finish guards around a pull request (D298: `gh pr create`, a `git push` to a branch with an open PR, `gh issue close`, and a reminder at Stop, once per commit, when the session's edits lie on a branch with no PR; AGENTS.md "The agents run themselves"). Review/trust the Codex hooks through `/hooks`
before automatic session enforcement; see
[artwork rules and test limits](ART_DIRECTION.md#gameplay-sprites-and-procedural-art-prohibition-2026-10-22).

## Named gameplay and artwork parameters

Follow [parameter ownership](NAMED_PARAMETERS.md) for map cells, sprite frames,
collision bodies, projectile timing and UI geometry. `validateNamedParameters`
runs on core check and release packaging alongside the sprite-art check. It covers the production Java sources,
`tools/` (Python there only when it imports PIL) and `art/` (every script); see
[the exact scope](NAMED_PARAMETERS.md#automated-check-and-its-exact-scope).
By default it judges the whole branch (the merge-base with `origin/main`, plus uncommitted edits; HEAD with a note
when `origin/main` is absent), so a clean pull-request checkout is checked too; `-PnamedParameterBase=HEAD` checks
uncommitted edits only.
The PostToolUse/Stop hooks also run this changed-code gate. Run
`python3 tools/test_named_parameters.py` to verify rejection and recovery behavior.

## The copy gate

`./gradlew validateCopies` (`tools/check_copies.py`, part of `:core:check`, about 2 s; [D292](DECISIONS.md#d292-a-change-adds-no-copied-code-977-2026-12-16)) rejects a change that
adds copied code to `core/src/main` and names the two places. It counts tokens that stand in a run of 50 found twice. Names are compared by their shape inside the run and
numbers, strings and constants all look alike, so a copy with other names and numbers still counts; comments, imports, `static final` fields and rows repeated back to back do not.

- **What fails:** a count over the count at the merge-base with `origin/main` (`-PcopyBase=<commit>` to compare with another), or a raised `LIMIT`.
- **`LIMIT`:** the recorded count, on one line of the tool with the tree it was measured on. It only goes down. Two changes that each pass can add up to more on `main`; then a change
  that adds nothing passes with a notice, and the copy is removed in a change of its own.
- **Without `origin/main`** the count is held against `LIMIT` alone. A `--base` that cannot be read, or no common ancestor (a shallow clone cut too short), fails with exit code 2:
  `git fetch --unshallow origin main`.
- It is a count and not a share, so removing other code or moving a file never fails it. `python3 tools/check_copies.py --list 30` prints the count and the longest copies.

When it fails, use the shared helper or base class one of the two places already has, or make one and call it from both. When they are only alike in shape and one place could not
carry both, add the printed fingerprint to `ALLOWED` with the number of places and a reason that says what each carries.

What it does not see: the same statements in another order; a copy shorter than 50 tokens (a few lines), or one changed every few tokens; a row repeated back to back; code inside a
`static final` field (a table of lambdas); copies in tests and tools; and a change that removes as much copied code as it adds. Deleting code between two halves can join them into a
new match, which the gate then reports.

## Levels under the browser's arithmetic

TeaVM compiles a Java `float` to a JavaScript number (a double) and never rounds a result back, so a load check can pass on the desktop and refuse
the same map on the web ([D289](DECISIONS.md#d289-checks-that-add-up-times-allow-for-rounding-and-every-level-is-loaded-with-the-browsers-arithmetic-977-2026-12-16)).
`BrowserArithmeticTest` (in `:core:test`, about 5 s) loads every shipped level and builds every room that way without a browser: the class loader
`testsupport/BrowserFloats` rewrites the compiled classes with ASM (a test dependency only) so that floats are doubles, except constants, parsed numbers and
the elements of a `float[]`. It covers arithmetic only, not missing TeaVM classes, WebGL or asset loading; those still need `buildWeb` and a browser.

## Tests in CI: shards

`.github/workflows/check.yml` runs the Java tests as four parallel jobs, `java-tests (i/4)`, each `./gradlew :core:test -PtestShard=i/4
-x :core:allocationTest`, plus one `allocation-tests` job that runs `:core:allocationTest` alone (the allocation classes need a JVM with
nothing beside it, so they are in no shard). The `gates` job leaves out the Java tests, the allocation tests and the sweeps; `tool-tests` runs the Python tool tests. Every job uploads its XML results and HTML report
as an artifact, pass or fail (the XML holds the class times for the table below). `fail-fast` is off, so one red shard does not hide the others.

- **The Gradle cache** (`.github/workflows/gradle-cache.yml`): `gradle/actions/setup-gradle@v4` saves its cache only from the default branch,
  and `check.yml` runs only on pull requests. The only entries on `main` were the deploy workflows', which resolve no test dependencies; the PR
  jobs restored the newest of those (setup-gradle falls back from same job id to any job on the OS), lacked JUnit, and the six Gradle jobs of
  `check.yml` downloaded it from Maven Central at once (one got a 429). `gradle-cache.yml` runs on each push to `main` (and by hand) and resolves
  what the test jobs use. `GRADLE_BUILD_ACTION_CACHE_KEY_JOB: core-tests` on that job, on the Gradle jobs of `check.yml` and on the nightly
  `sweep` job gives them one job id in the cache key, so they restore each other's entries, not a deploy workflow's. The variable is read by
  setup-gradle's `cache-key.ts` and is undocumented: recheck it before moving off `@v4`. If a test job downloads a dependency, add the task
  that resolves it to the warm job.
- **The mechanism** (`core/build.gradle.kts`, the block marked "Test shards"): `-PtestShard=i/N` (1-based) restricts the `test` task to the
  classes of shard `i`. Without the property all classes run. It is for `test` only: another task, such as the nightly sweeps, takes its own
  property, because Gradle ORs include patterns and two shard options on one task would run a union.
- **The assignment** balances by measured time: `core/test-times.txt` lists seconds per class; classes are dealt longest first to the
  least-loaded shard. A class missing from the table (a new test) goes to shard `hash(name) mod N`, so nothing is skipped; the table
  is only a balance hint.
- **The guard**: `validateTestShards` (part of `:core:check`, run by the gates job) compiles the tests and then asks Gradle's own include
  patterns, for every N from 1 to 8, which shard each compiled test class file (nested classes too) falls in: it fails if one is in no shard or
  in two, if the compiled classes differ from the `*Test.java` sources, or if a file that does not end in `Test.java` holds test methods. It
  warns about rows of `core/test-times.txt` for classes that no longer exist, and about rows of `core/sweep-shards.txt` for classes that hold
  no `@Sweep` method any more.
- **Run one shard locally**: `./gradlew :core:test -PtestShard=2/4 -x :core:allocationTest` (add `-PtestForks=2` to mimic a CI runner).
  `./gradlew :core:validateTestShards` runs the guard alone.
- **Refresh the table** when tests have moved or a new class takes more than a few seconds: run the suite on a quiet machine (or download the
  `java-test-results-*` artifacts of a CI run into one folder per shard), then
  `./gradlew :core:test -x :core:allocationTest && python3 tools/test_times.py [DIR ...]` (default: `core/build/test-results/test`, the `test`
  task only; reports of several runs are averaged), and commit `core/test-times.txt`. `python3 tools/test_times.py --simulate 4` prints the
  load each shard gets from the table. The tool's test: `python -m unittest discover -s tools -p 'test_test_times.py'`.
- **A new, split or renamed test class needs no entry** in `core/test-times.txt` or `core/sweep-shards.txt`, the Gradle build or CI: a class a
  table does not list goes to a shard or slice by its name, and a row for a class that is gone is only a warning. So work on single rooms or
  levels leaves both tables alone; whoever merges the last of several such changes refreshes both in a change of their own
  (`test-times.txt` by the tool above, `sweep-shards.txt` by hand: simple class name and the seconds of its `:core:sweepTest` XML report).
  Three things hold for a split class: its file name ends in `Test.java`; a `@Sweep` method is written in that file itself, not inherited from a
  base class (the nightly slices take the files that say `@Sweep`); and the literal of a card's `Beat time` is asserted in the class the card names
  (`RoomCardsTest` reads that file).
- **One test class per room and per cave, named after it** (#977): `forest-hush` has `ForestHushTest`, `forest-tumble-cave` has `ForestTumbleCaveTest`. It holds the room's route, every-start sweep,
  wrong answers, jumps and entrance, and plays another room only where the test is about the way between them (the harness parses each level once per JVM and builds every level it gives through `room` or `roomOf` over a copy of those maps, `LevelPlanReuseTest`; a test that puts other files in place of the harness's parses them every time. On one busy local machine `:core:test` took 45 to 91 s with it against 92 to 107 s without; for `:core:sweepTest` the two runs disagreed. A room test still builds every room of its level, on purpose: a lone room would be the last of its level, and building a level over a copy and walking it to the room took 2 to 7 ms in the rooms timed on one local machine), so the forks, the shards and the nightly slices balance: keep a class under about 60 s of sweeps. What judges a whole level or several
  rooms stands apart (`RoomReplayTest`, `ForestPagesOnceTest`, the `Forest<N>FreshTracesTest`, `DenCoinsTest`, `WolfFloorTest`). Older names stay: the tutorial's `LadderLessonTest` and its
  siblings, `ForkRoomTest` and `ForkDenEscapeTest`, and the caves of `forest-4` (`Forest4RootsCaveTest` and five more).
- **Where the shared helpers live:** `testsupport/RouteHero` is the scripted hero (the steps, `everyStart`, `startZero`, `goodOfSample`, `entrancesAreSafe`), with `Watch` (a clock or a patrol read as a
  player reads it) and `JumpRules` (the one counter of D271's jumps, whose per-level options keep each card's numbers). What more than one room of a level uses is in `world/Forest2RouteHero`,
  `world/Forest3RouteHero` and `world/Forest4RouteHero`; the caves of `forest-2` and `forest-3` share `world/Forest2CaveRouteHero` and `world/Forest3CaveRoom`. A `...Route` class beside a test
  (`ForestRidgeRoute`) holds a route that a second class runs too. A new room class extends its level's hero and copies no step.
- **What is and is not checked**: the Python `assign` in `tools/test_times.py` repeats the Kotlin deal for `--simulate` only; nothing compares the
  two, so `--simulate` can differ from the real deal.
- **Choosing N and the wall clock**: a shard cannot finish before its longest class. With the sweeps out of `:core:test` (D285) the
  table sums to about 201 s of class time on a local machine (2026-12-17) and the longest class, `RoomTracesTest`, is about 13 s, so
  four shards get about 50 s each and compiling and setting up a runner weighs more than the tests; more shards buy little. Measured on
  GitHub Actions (ubuntu-latest, 2026-12-14, job start to end with checkout and setup): on PR #1032 (run 49381074886) the four shard jobs
  took 2 min 35 s to 2 min 47 s each, and 1 min 14 s to 1 min 59 s in run 49383434977 (after the cache key fix, before it reached `main`);
  `allocation-tests` took 1 min 3 s. Before, one `java-tests` job took 50 to 65 min (sweeps in), and 22 min on #1029 (effects off, sweeps
  still in). If you change N, change it in the matrix and in the run line of the workflow.
- **The Python jobs**: `gates` is now the longest job of a pull request, 5 min 44 s, and `tool-tests` takes 2 min 51 s (run 49493116571,
  2026-12-15, the first with #1038 and #1039 both in). Before them `gates` took 6 min 44 s to 12 min 51 s and `tool-tests` 7 min 52 s to
  21 min 23 s (five runs of `gates`, four of `tool-tests`, 2026-12-14 and 2026-12-15): runner speed varies that much, so compare several runs.

## How hard a room is, and how long the author takes

`RoomDifficultyTest` measures every room and cave of the Forest with the route its own test pins, played imprecisely ([#1013](https://github.com/jlogicgames/edgard_in_kimeria/issues/1013)).
It is a measure, not a gate: both its tests are skipped unless their variable is set, in CI too. The variable's number is the tries on each of four seeds.

- **The share** of imprecise tries that get through, every room and cave, about ten minutes, into `build/room-difficulty.tsv`:
  `ROOM_DIFFICULTY=1000 ./gradlew :core:test --tests '*RoomDifficultyTest'`. Read the column `share`; the javadoc of `RoomDifficulty.main` explains the others. With
  `ROOM_DIFFICULTY_ONLY=forest-4/forest-watch` only that room is measured, into `build/room-difficulty-only.tsv`, and the full table stays.
- **The forecast** of the author's run of the whole Forest, about ten minutes, into `build/room-forecast.txt`: `ROOM_FORECAST=250 ./gradlew :core:test --tests '*RoomDifficultyTest'`.
  Its one free number, `RoomForecast.JITTER`, is set so that the Forest of 2026-12-17 gives the 50:52 the author played. After another timed run add `ROOM_FORECAST_PLAYED=<minutes>`: it
  prints the number that explains that time.

What the numbers are:

- Each timed action comes up to 12 frames early or late. The error lies around an aim the hero has learned in that room (or the script's own, where that gets out more often), not
  around the route as it is written. Tries in which the script gets stuck, though nothing hurts him, are left out of `share`.
- The share ranks rooms well and is not exact to the point; a scripted hero measures timing, not finding out what to do. `forest-canopy` is measured from the 34 of 60 starts that its
  undisturbed route passes. `forest-fork-den` and `forest-copse-den` have no share here; in the forecast the fork den's stuck tries count as deaths.
- 7.8 of the forecast's minutes (tutorial, boss, room changes, texts) are assumed, not measured; the forecast was 50.8 minutes before the roots, thorns, fungi and swarms of #1105 and 72.9 on `main` 54872cfb with them. Against the author's run of 2026-12-13 the forecast is about 17 % too high, so compare
  two builds with it rather than trust one sum. The author's 1:15:26 of 2026-12-19 is not such a run: by touch, with several caves skipped
  ([PLAYTEST_10.md](PLAYTEST_10.md)). The desktop run of 2026-12-22 took 1:34:50, with three caves not passed and one missed
  ([PLAYTEST_11.md](PLAYTEST_11.md)).
- Both tests fail when the maps hold a cave that `RoomDifficulty` has no route for, and they name a room whose process died.

## Particles and the allocation guard

Built under [#285](https://github.com/jlogicgames/edgard_in_kimeria/issues/285) (steps 0 to 5, 2026-11-11 and 2026-11-12) so that
the particle code of the game allocates nothing per frame and the dust and grit of
[#239](https://github.com/jlogicgames/edgard_in_kimeria/issues/239) are instances of one shared system. This section describes
what is on `main`; the numbers are read from the code and the tests named next to them.

Headless tests run with the ambient effects off (`effects.VisualFx.enabled`, set by `HeadlessLevelHarness.setUp`): the exit portals' particles, leaves, fireflies and wind glints are not simulated. A new ambient-only effect checks `VisualFx.enabled`, and a test that asserts on one calls `harness.visualEffects(true)` before building the level.

### The rule and the two guards

`AGENTS.md` ("No allocation in `update` and `render`") is the rule; "Per-frame allocation" under "Architecture" summarises it. Two checks
enforce it, for different reasons, and neither replaces the other:

- **`AllocationBudgetTest`** (runtime, `:core:allocationTest`, which `:core:test` runs, so part of `check`). `AllocationProbe` runs a scenario through a no-op `Batch` and
  reads `ThreadMXBean.getThreadAllocatedBytes` for the current thread; each scenario asserts a named ceiling in bytes per frame, with the
  measured values in the constant's Javadoc. The test fails, never skips, if the JVM cannot report per-thread allocation
  (`theProbeCanReadAllocatedBytes`). It sees every allocation on a path it runs (iterators, boxing, varargs, library internals) and
  nothing on a path it does not run. It is HotSpot only: escape analysis removes some allocations that a browser build would still pay,
  and it says nothing about TeaVM, GC pauses or frame time. Before the warm-up the probe interns the string literals of the frame's
  top-level class (`testsupport/StringLiterals`): HotSpot creates a method's missing literals on the thread that queues its
  optimizing compile, which would otherwise be charged to whichever window that falls in
  ([D161](DECISIONS.md#d161-the-allocation-probe-interns-the-test-classs-string-literals-first-464-2026-11-28-replaces-d159)).
  `:core:test` shares the other test classes between several JVMs (`-PtestForks=1` for one). Every class that uses the probe
  runs in `allocationTest` instead, in one JVM after them, because a busy machine moves the moment the JIT removes an allocation.
  To run one alone: `./gradlew :core:allocationTest --tests '*AllocationBudgetTest'`.
- **`tools/check_allocations.py`** (static; `./gradlew validateAllocations`, a dependency of `:core:check`, the desktop jar and the web
  release build; the same command runs in `.codex/hooks.json` as a PostToolUse and a Stop hook with `--hook`). It checks **changed
  lines** against `--base` (`auto` by default: the merge-base with `origin/main` when it exists, else HEAD; `HEAD` with `--hook`;
  `-PallocationBase=<ref>` for another) inside methods named `update*`, `render*`,
  `draw*` and the helpers listed in its `HOT_METHODS` table (the torch spawners, `EnvironmentFx.emitGrit`, `dustPuff`, `ceilingGrit`,
  the `FireballFx` spawners, `RingPool.start`, `SporeCloud.sparks`).
  It flags `new`, `String.format`/`valueOf`/concatenation, stream and collection-factory calls, for-each over a declared collection, and
  lambdas; it does not follow calls and has no types, so varargs and boxing are invisible to it. Existing code needs no baseline: touching
  an allocating line means fixing it. An `ALLOWED` entry must say what the excluded code carries (today one: the F1 debug overlay in
  `Level.renderDebug`). `python3 -m unittest discover -s tools -p 'test_*.py'` runs `tools/test_check_allocations.py`.

Ceilings are never raised to make a test pass: a change is reported and recorded in `docs/DECISIONS.md` with the measured value.
Current ceilings (`AllocationBudgetTest`; measured values are in the Javadoc of each constant):

| Scenario | Ceiling, B/frame | Measured |
| --- | --- | --- |
| One `Torch` | 8 | 0.1 (was 190.9 to 195.1 before the migration) |
| One 32-drop blood spray, spawn + update + render | 8 | 0.0 (was 97.6) |
| One 48-drop empowered spray | 8 | 0.0 |
| Camera-shake query as `KimeriaGame.render` makes it | 8 | 0.0 (was 24.0 for the returned `Vector2`) |
| Jump dust through `RoomFx.environment` | 8 | 0.0 |
| A lever's whole pull, its wave, light and drawing, in a room with a ladder and a lift and in one with a wall, its shake included (`LeverMagicTest.aPullItsWaveItsLightAndTheirDrawingAllocateNothing`, D332) | 8 | 0.0 to 0.6 (2026-12-28) |
| A stump detonating every 60 frames in the real stone room, its blast frames drawn and the camera shake queried (#448, D156) | 8 | 0.0 in 3 runs (2026-11-28; headless: no sound is played) |
| `BossHud.render` with an empowered boss | 8 | 0.0 in 3 runs (2026-11-27, in the boss room; was 96.0) |
| forest-1 trap course (room 2) | 665 | 328.0 to 544.3 (the same before and after #430 removed the rain and sky, D92) |
| forest-2 room 0 / room 1 / room 2 | 9,720 / 2,360 / 2,120 | 8,920.6 to 9,000.0 / 2,184.0 / 1,960.0 to 1,960.6 |
| forest-2 boss room with an empowered spray every 60 frames through `RoomFx.blood` | 1,250 | 464.0 to 464.1 in 3 runs (2026-11-27; was 1,991.9 to 1,992.6) |
| A fireball flying through the real level, halo and trail drawn, a new ball every 60 frames (#397) | 8 | 0.0 to 2.8 (the 2.8 is a one-time ~3.4 KB in a fresh JVM's first measurement, 0.0 on repeats; its source is not identified: JIT warm-up or a one-time lazy initialisation) |
| A fireball burst every 60 frames through `RoomFx.fireball` (light, heavy, burn-out in turn), with the ring slots | 8 | 0.0 to 0.3 (headless: the ring's shader draw is skipped) |
| A pickup burst (12 sparks and a ring) every 60 frames through `Level.pickupSparks()` (#402) | 8 | 0.0 (headless: the ring's shader draw is skipped) |
| `FlightFx` with a pickup pop and flight every 6 frames, six to eight live (D132, #557) | 8 | 0.0, 0.0, 0.0 |
| The dialogue screen's paper fairy, carried and then lying with her light (D132, D318) | 8 | 0.2, 0.2, 0.0 (2026-12-25) |
| The paid screen's hand-over through a real paid `HealerDialogue`, a new one every 300 frames, its paper cut-outs carried by `ui.PaperMoves` and melting in `effects.MeltFx` sparks (D132, D318) | 8 | 2.6, 2.6, 2.6 (2026-12-25) |
| Ten false honey fungi swelling and bursting in turn, the live cloud tested against the hero every frame and drawn (#295; sparks and a ring since #608) | 8 | 0.0 (2026-11-27; headless: the ring's shader draw is skipped) |
| A hundred falling leaves (ten before #1017) of forest-1's deadfall room through `Level.leafFx()`, update and render (#473) | 8 | 0.0 (the whole room is the existing deadfall room row, 320.0 to 536.0 of 620) |
| Beetles crawling, noticing, committing, winding up with specks, bursting or dying, their bodies rocking, crumbling and burning (D101), with `RoomFx.beetle`, through beetle-test.tmx (#327) | 8 | 0.1 in 3 runs (0.2 before the body; headless: no sound is played). The placed beetles (#327) are in the whole-room scenes: guard room 544.5, tree room 224.0 B/frame in 3 runs, each beetle crawling; this row covers their other states, which run the same `Beetle` and `BeetleFx` code (and, since #328, `RoomFx.remains` for the body's end); with the dome (#618, 2026-11-27) 0.0, 0.1 and 0.3 in 3 full-suite runs |
| Spiders skittering, noticing, chasing, winding up with their silk, leaping, biting and recovering, or killed and leaving a body that rocks, crumbles and burns, with `RoomFx.spider` and `RoomFx.remains`, through spider-test.tmx (#328, D102) | 8 | 0.0 in 3 runs (headless: no sound is played); 0.1 in 3 runs after #483 |
| Spiders on their silk thread: hearing the hero under the shelf, winding up at the lip, dropping, biting at the thread's end, hanging and reeling up, the thread drawn every frame, or killed hanging (the thread snaps) and their bodies falling, crumbling and burning, through spider-drop.tmx (#483, D103) | 8 | 0.0, 0.0 and 0.0 in 3 runs (0.0, 0.1 and 0.1 before #483's review moved the shared particle textures to level load) |
| Spiders climbing a wall head up to the hero on the ledge and coming down head first, or killed on the wall and their bodies falling to its foot, through spider-climb.tmx (#483, D103) | 8 | 0.1, 1.1 and 1.1 in 3 runs, 0.0 in the full check; 0.5, 0.6 and 0.6 with the measured frames doubled to 2400, so the 1.1 is about 1.3 KB once per run, not per frame (the shared particle textures are built at level load, so kill order does not matter) |
| Wolves trotting and sniffing, noticing, sprinting, skidding on a turn, winding up with their breath streaks, lunging, biting, recovering, baying under a hero out of reach, or killed in the lunge and leaving a body that lies still (a twitch until D291), crumbles and burns, with `RoomFx.wolf` and `RoomFx.remains`, through wolf-test.tmx (#331, D115) | 8 | 0.2, 0.6 and 0.6 in 3 runs before the floor re-check, 0.0 in the one run after it (headless: no sound is played) |
| Wolves reading a jump, biting in the air, hopping back from a swing and waiting the next one out, with `RoomFx.wolf`, through wolf-long.tmx (#525, D158) | 8 | 0.1 (one run, 2026-11-28; headless: no sound is played) |
| Wolves bayed under a perched hero, stepping after him, leaping as he comes down, bounced off while gathered and biting where he falls, with `RoomFx.wolf`, through wolf-long.tmx (#525, D165) | 8 | 0.8, 0.8 and 0.2 in 3 runs (2026-11-28; headless: no sound is played) |
| Wolves coiling and leaping the links of their route after a hero, through wolf-route.tmx (#525, D158) | 8 | 0.1 (one run, 2026-11-28; headless: no sound is played) |
| Flying beetles flying, noticing, chasing under a platform that blocks their line, committing with specks gathering into them and down their dive lines, diving, bursting or killed in the dive, falling and leaving a body that rocks, crumbles and burns, with `RoomFx.beetle` and `RoomFx.remains`, through flying-beetle-roof.tmx (#330, D145), with a ledge its route is lifted over (D146) | 8 | 0.1, 0.1 and 0.1 in 3 runs; 0.0 with the ledge (2026-11-27) (headless: no sound is played) |
| Mosquito swarms flying, their twenty-eight mosquitoes wandering and flickering, tested against the hero, scattered by the sword and gathering, killed by a stone or by fire, their mosquitoes dropping and fading, through mosquito-run.tmx (#645, D151) | 8 | 0.0, 0.0 and 0.0 in 3 runs (2026-11-27; headless: no sound is played) |
| Snails crawling and pausing, noticing, winding up with their specks and swelling gob, spitting, their gobs flying with drips and ending (past their range, cut or burnt), reloading, or killed with their gob in the air and leaving a body that rocks, crumbles and burns, with `RoomFx.snail` and `RoomFx.remains`, through snail-test.tmx (#329, D106) | 8 | 0.2, 0.2 and 0.1 in 3 runs (headless: no sound is played) |
| Hedgehogs shuffling and pausing, hearing the hero, noticing, rolling up with their specks, rolled up, clinked by the blade, unrolling, sniffing, losing him, or killed and leaving a body that rocks, crumbles and burns, with `RoomFx.hedgehog` and `RoomFx.remains`, through hedgehog-test.tmx (#950, D221) | 8 | 0.1 in 1 run (headless: no sound is played) |
| A whole menu frame (#464): `KimeriaGame.renderOverlay`, the FPS counter and `Overlay.flushText` on each screen it draws (web start, main, New Game confirmation, About (one page since #901), Options, Video, Audio, Controls, Assist, pause, loading), the cursor passing over the rows and the selection moving every frame. The scene is a desktop build at the nominal text size with the keyboard Controls table (the touch and gamepad tables have `ControlsViewTest`); the touch controls are not part of it; the fog and fireflies are not in it (the fireflies' update is its own 8 B scenario, the fog needs a GPU shader) | 8 | 0.0 to 1.0 per screen in 3 runs (2026-11-27); the Video screen of #905, added later, 0.0 in one run (2026-12-09); before #464, 872 to 20,464 B/frame with the same scene |
| The web loading screen (#921, D217): `LoadingScene.draw`, the cover, its title and the bevelled progress bar (20 rectangles when filled), the progress sweeping 0 to 1 and back. Not covered: the rest of `KimeriaPreloader.render` (the backend's asset-queue calls and the screen clear need a browser), which is accepted as not measured ([#824](https://github.com/jlogicgames/edgard_in_kimeria/issues/824)) | 8 | under the ceiling (`AllocationBudgetTest.loadingScene`, 2026-12-09, D217) |
| The video modes (#905, D214) with a palette, the CRT look and the fullest text treatment on: the scene buffer with the picture behind a menu (the book, its cover, or the fog and fireflies), `screen_effects.frag`, and the text pass with `ui_filter.frag`, through a real `SpriteBatch` on a GL that does nothing; the palette changes every frame. The world drawn into the buffer is the level scenes' cost | 8 | 0.1, 0.1 and 0.1 in 3 isolated runs (`AllocationBudgetTest.videoModes`, 2026-12-09) |
| The pause page (D326): the drawing on its way in and back, with the page filtered by a changing video mode and not, on the same GL that does nothing; the room in it is the level scenes' cost | 8 | 0.0 and 2.2 in two runs (`AllocationBudgetTest.videoModes`, 2026-12-28) |
| Owls and magpies killed on their perch, passed by the hero while they fall (soft: no sway) and crumbled or burnt in the air, with `RoomFx.remains`, through the real level (#1055, D291) | 8 | 0.0 (2026-12-16; headless: no sound is played) |
| The bat, the red mob and the yellow mob alive, killed, falling, their soft bodies lying still, crumbling and burning, with `RoomFx.remains`, through bat-test.tmx (#478, D101) | 8 | 0.2 in 3 runs (headless: no sound is played) |

The room figures are the harness, entities and level code; the particle objects contribute almost nothing.
The cause of forest-2 room 0's large `update` share was never attributed.

### The shared system: `effects.KimeriaParticleSystem`

Fixed struct-of-arrays storage allocated in the constructor (`float[] x, y, fromX, fromY, toX, toY, life, maxLife, size, r, g, b`,
`byte[] kind`). `spawn(kind, startX, startY, endX, endY, life, size, r, g, b)` writes the next free slot; a full pool drops the **oldest**
particle, so nothing allocates after construction and an undersized capacity is invisible except as a thinner effect. Every particle
flies in a straight line from start to end over its life (`Vector2.lerp`'s form, kept so positions match the pre-migration torch to the
float; `KIND_SPARK` eases it out). `update(dt)` ages, moves and removes the dead, keeping spawn order; `clear()` empties it; `render(batch, region)` draws the
normal-blend particles first, then the additive ones, with one blend switch per pass (none for an empty pass), and restores white and
normal blending. Each system owns one `RandomXS128` (`random()`, the algorithm behind `MathUtils.random`), seeded in the constructor, so
a seed reproduces a run. World Y grows downward: a rising particle has an end Y smaller than its start Y.

Nine kinds (`t = 1 - life / maxLife`; the first three multiply alpha by a fixed peak of 0.7):

| Kind | Blend | Size | Alpha | Used by |
| --- | --- | --- | --- | --- |
| `KIND_GLOW` | additive | `size * (1 - 0.4 t)` | `0.7 * (1 - t)^2` | torch flame core, embers, sparkles; the fireball's hit halos |
| `KIND_SMOKE` | normal | `size * (1 + t)` | `0.7 * (1 - t)` | torch smoke, jump dust |
| `KIND_GRIT` | normal | `size` (constant) | `0.7 * (1 - t)` | ceiling grit (#239) |
| `KIND_FLAME` | normal | `size * (1 - t)` | `1` (opaque) | the fireball's trail, splash and sparks (#397): it shrinks out instead of fading, because a fading warm colour over the blue sky turns olive or magenta. Also the melt sparks of the healer's screen (D318) |
| `KIND_LEAF` | normal | long side `size`, width flips edge-on to full | `0.85`, ramped in and out over the first and last 12 % of life | the falling leaves (#473): a sine sway and a rotation by phase, spawned with `spawnLeaf` |
| `KIND_ORBIT` | additive | `size` (constant) | ramped in and out over the first and last 25 % of life, full between | the portal, the soft lights and the room ripple (#552, D123, D124): rides an ellipse, spawned with `spawnOrbit` |
| `KIND_DOME` | additive | as `KIND_GLOW`, half as tall | as `KIND_GLOW` | the flash of a burst on a surface (D147): the upper half of the dot, its flat edge on the particle's y |
| `KIND_SPARK` | normal | head `size * (1 - 0.4 t)` and a streak up to 5 px back along its flight, closing as `(1 - t)^3` | `1` until `t = 0.7`, then down to `0.45` | the false honey fungus burst (#608, D152): it brakes along its line, `1 - (1 - t)^4` |
| `KIND_GLINT` | normal | a patch: runs of native pixels from its top-left, never moving | its own peak, ramped in over the first 30 % and out over the last 50 % | the wind's gust glints, patches of leaf (D163), spawned with `spawnGlint` (the runs array is shared, not copied); `render(batch, region, offsetX, offsetY)` draws particles kept in a layer's coordinates |

Owners:

- **`Torch`** owns one system of **96** slots (`PARTICLE_CAPACITY`), drawn with `SoftDot.region()`. `TorchParticleCapacityTest` measured a
  peak of 59 live particles (40 seeds x 3 frame rates x 20,000 frames; it requires 50 % headroom).
- **`effects.KimeriaBloodSystem`** is owned by `RoomFx`, one per `Level` (`RoomFx.blood.spray(...)`), with **96** drops
  (`RoomFx.BLOOD_CAPACITY`). It has its own arrays because a drop is ballistic (velocity, gravity, a floor to land on and splash on,
  its own colour), not a lerp between two points. A spray is 32 drops, 48 when empowered; `KimeriaBloodSystemCapacityTest` measured a
  peak of 48 (one empowered spray) and requires 100 % headroom. Drawn with the cached `Shaders.whiteQuad()`; `Boss` calls
  `RoomFx.blood.spray(...)`, so no object is created per hit. It is cleared with the room.
- **`effects.EnvironmentFx`** (`RoomFx.environment`) owns two more systems and the `ScreenShake` manager: **dust** (32 slots,
  `KIND_SMOKE`, 6 particles per `dustPuff`, called after the ordinary ground jump in `Player.playerJump`, not out of the mire) and **grit** (48 slots,
  `KIND_GRIT`, 24 particles per `ceilingGrit` burst emitted over 0.6 s, called when the boss's lifts move; no lever's wall has grit since D332). `mireDrops` and `mireBubbles`, the mire's splash and bubbles (#782, called by `world.MireCues`), spawn into the grit pool too. Each has its own seeded
  stream (the grit seed is the dust seed XOR a constant), so the two do not disturb each other or the torches. Both ignore the
  Screen shake option; they advance only in `Level.update` (pause freezes them) and are cleared with the room.
- **`effects.FireballFx`** (#397, `RoomFx.fireball`) owns two systems: **soft** (8 slots, `KIND_GLOW` with
  `SoftDot`, one warm halo per hit) and **hard** (240 slots, `KIND_FLAME` with `Shaders.whiteQuad()`, 1 to 3 px flame and sparks),
  plus 4 fixed slots (`effects.RingPool`) for the impact ring drawn through the existing `shockwave.frag` (no object per hit).
  `Fireball.update` sheds one trail flame per 2 px flown and calls `hit`, `heavyHit` (the boss) or `fizzle` where the ball stops;
  `Fireball.render` draws the ball's steady halo with `FireballFx.drawBallHalo`. `FireballFxTest` measured peaks of 3 soft and 185 hard
  (three balls, three boss bursts 0.1 s apart, 40 seeds) and requires 25 % headroom. Cleared with the room with the blood.
- **`effects.PickupSparksFx`** (#402, owned by `Level`, `Level.pickupSparks()`) is what a pickup shows: 12 `KIND_FLAME` sparks of 1.5 to 3 px
  (the sparkle's white and `fff4aa`, 0.4 to 0.6 s, 60 slots, a full pool drops the oldest) and one faint warm ring (4 slots of the shared
  `effects.RingPool`, 16 px radius, 2 px wide, 0.2 s, colour intensity 1.7, 1.3, 0.4), fired from `Spawner.collectable`'s pickup
  callback, so it is the same for the coin, the Bat and the Mushroom. Drawn after the hero (the item is at his hand when taken). Cleared
  with the room, so a pickup that returns after a death replays nothing. `RingPool` holds the ring slots, the eased progress and the
  `shockwave.frag` draw for it, `FireballFx` and `SporeCloud` (and the room ripple); per-pool values only (colour, size, life).
- **`effects.SporeCloud`** (#608, D152, one per false honey fungus) is the lethal burst: 36 `KIND_SPARK` on a system of 36 slots (one
  burst per mushroom, so that is its peak) drawn with `Shaders.whiteQuad()`, and one slot of `effects.RingPool` (12 px radius, 3 px
  wide, 0.4 s). `FalseHoneyFungus` updates it only while the cloud is live and clears it with the hitbox.
- **`effects.FlightFx`** (D132, #557) flies a cached sprite from A to B in screen space: a Bezier bowed up, `EASE_IN`/`EASE_OUT`/`EASE_IN_OUT`, whole pixels, a fade, a `KIND_FLAME` trail and an optional four-spark landing twinkle; 12 slots and 48 sparks, a full pool drops the new request. One instance, the HUD's (`KimeriaGame`, started by `GameContext.startPickupFlight` after a pickup's state change); the dialogue view's cut-outs are moved by `ui.PaperMoves` since D318. A pause freezes it (it ages only in `update`), it uses real dt clamped to 1/20 s, and it is cleared on death, retry, level load and room change. `PickupSparksFx` is unchanged and plays first.
- **`effects.MeltFx`** (D318, owned by the dialogue view) is the sparks the three ingredients melt into as the elixir is lifted: 8 `KIND_FLAME`
  sparks of 6 to 9 px each (gold and the elixir's green, 0.3 to 0.5 s) on one system of 24 slots, drawn with `SoftDot.discRegion()`, so they
  read on the pale page. It advances only while the screen runs.
- **`effects.CrownGlintFx`** (D163, owned by `Level`, `Level.glints()`) owns three systems of `KIND_GLINT` with `Shaders.whiteQuad()`:
  **64** crown, **24** mid and **16** grove slots (most seen alive 42, 13, 7; one quad per run of a patch). A full pool skips the new glint instead
  of dropping the oldest, and `CrownGlintFxTest` and `WindRoomsTest` hold the caps and the skip rate. Cleared with the room.
- `SoftDot.region()`, `SoftDot.glowRegion()`, `SoftDot.discRegion()` and `Shaders.whiteQuad()` each return one cached `TextureRegion`; callers must not mutate it.

`ParticleGoldenTest` pins the torch and blood numerically (positions, sizes, alphas at chosen frames of a fixed seed); it passed
unchanged through the migration and must not be edited to pass. `KimeriaParticleSystemTest`, `KimeriaBloodSystemTest`,
`EnvironmentFxTest` and `ScreenShakeTest` cover the classes themselves.

### What the effect classes spawn: `TwoPoolFx` and `EffectSpawnRecordingTest` (#977)

The tests of the `*Fx` classes check peaks of particle counts, so a wrong colour, speed, size, life or number of particles passes them.
`EffectSpawnRecordingTest` records every public spawning call of 18 effect classes with a fixed seed (not `FlightFx`, `PortalFx`, `RoomRippleFx` or `CrownGlintFx`, and not `render` or `clear`, which `TwoPoolFxDrawTest` checks): each live particle (kind, start, end, life,
size, colour, arc, sway) and the state of the seeded streams afterwards, which pins the number and the order of the random draws. It is
the baseline `core/src/test/resources/baseline/effect-spawns.txt` (see its README); a change that must not alter the picture leaves the file
as it is, and a new effect call gets scenes in the test and a rewritten file in the same change (`KIMERIA_EFFECTS_UPDATE=1`).

An effect class of a monster, a body or a weapon (`BeetleFx`, `BossFx`, `FireballFx`, `HedgehogFx`, `MagpieFx`, `OwlFx`, `RemainsFx`,
`SnailFx`, `SpiderFx`, `WolfFx`) extends `TwoPoolFx`: one soft pool (drawn with `SoftDot`) and one hard pool (drawn with
`Shaders.whiteQuad()`), the second seeded with its own `HARD_SEED_MIX`, updated, drawn and cleared together. It hands the base its pool
sizes, and for what is the same in all of them it hands the recipes its own numbers as records, never copies the loop:
`poof(Poof, x, y)` (the ring of puffs of a death), `fall(Fall, x, y, endY)` (its chips, flecks or feathers), `dust(Dust, x, floorY)` (floor
dust of a bite or a crumble) and `steamUp(count, x, y)`. A look of its own (a monster's specks, its blast, its colours) stays in its own
class. The recipes draw in the order the classes always did; a new recipe takes its place only when a second class would have to change
with it, and its methods go in `HOT_METHODS` of `tools/check_allocations.py`.

### Why a custom system and not `ParticleEffect`

Decision of 2026-11-11 (option B; option A kept in reserve for large authored effects such as explosions). A spike of libGDX
`ParticleEffect` + `ParticleEffectPool` was run on 2026-11-10 in a scratch copy of the repository (never committed, so these figures
cannot be reproduced from the tree): it built under TeaVM with no reflection configuration and ran in the browser; three pooled effects
allocated 0.4 B/frame on the desktop JVM; the web bundle grew by 52,049 B raw (+4.2 %) and 14,478 B gzip; an emitter at angle 90 moved
down on screen until `flipY()` was applied, the Y-down trap of `AGENTS.md`. Option B won because the torch and blood were already tuned
by hand and can be kept exactly and pinned by a numeric test (option A can only approximate them), blood needs a floor splash and
per-particle colour that `ParticleEmitter` does not offer, and a fixed-array system exposes its state to headless tests. Not measured:
GC pauses or memory in the browser build (all allocation figures are from a desktop JVM), frame times and batch flushes
([#284](https://github.com/jlogicgames/edgard_in_kimeria/issues/284) covers batch flushes with the atlas work).

### Style system gates and hooks

[STYLE_SYSTEM.md](STYLE_SYSTEM.md) (D75) is the entry point: which document, gate and skill own text, traps, rooms,
sizes, effects, sound and art, and when each gate runs. The tooling it added:

- `tools/check_style_hook.py`: the hook dispatcher; from the changed files it runs the fast gates that apply (text
  style, map links, doc gaps, skills, and D76's contrast tiers for sprites and maps) and prints the Gradle command of the trap and room tests when their inputs change.
  `python3 tools/check_style_hook.py` shows what it would run now.
- `tools/check_contrast.py` (`validateContrast`) measures the placements, flight routes, body spots, fairy sweeps and floor maps in a process pool,
  one worker per core and the same output as a serial run; `--jobs N` or `CONTRAST_JOBS=N` sets the workers, `1` runs in this process.
- `tools/check_doc_gaps.py` (`validateDocGaps`): a gap marker on a changed doc line needs an issue reference
  (AGENTS.md). It judges the whole branch (changes since the merge-base with `origin/main`, plus the working tree), or
  only uncommitted changes when `origin/main` is absent, and says so. `-PdocGapBase=<ref>` picks another base.
- CI: [`.github/workflows/check.yml`](../.github/workflows/check.yml) runs on every pull request to `main` as seven jobs
  side by side, JDK 17 as in the deploy workflows. The Java tests are four shard jobs `java-tests (i/4)` (`:core:test`, sweeps out, see
  "Sweeps run nightly" below) and `allocation-tests` (`:core:allocationTest` alone); the shards, the cache and the timings are in
  "Tests in CI: shards". `gates` runs `./gradlew :core:check` without the Java tests, the allocation tests, the sweeps and the gate-test tasks, on a full-history checkout
  (`fetch-depth: 0`, so `origin/main` and the merge-base exist). `:core:check` also runs `:web:test` (the web build's preferences and wiring, on the JVM, #977). `tool-tests` runs
  `python -m unittest discover -s tools -p 'test_*.py'`, so every tool test runs once (`test_check_contrast.py` never re-runs the shipped-art measure of `validateContrast`: it reads the placements and the tier table, keeps the boss bar, trunk soil and tile report checks that run on the shipped files, stubs `run()` for its own loops, and proves the fairy's sensitivity on `forest-1` alone); a new `test*Gate` task joins
  the `-x` list of `gates`. Both Python jobs install Pillow (which `test_forest_trap_sprites.py` needs) and numpy (the
  contrast and parallax gates); `tool-tests` also installs `glslang-tools`, the GLSL compiler of `test_shaders.py`, which
  compiles every shader as GLSL ES 1.00 (skipped where `glslangValidator` is missing, but a failure in CI). No deploy and no secrets; the two deploy workflows still build the releases on a push
  to `main`.
- **Sweeps run nightly ([D285](DECISIONS.md#d285-the-statistical-sweeps-run-nightly-not-on-a-pull-request-2026-12-14-details-d205-d228)).** A test method that is a
  statistical or exhaustive sweep and takes over 5 s (a room passed from each of 1200 start delays, a wrong-answer sample, an escape or
  imprecision share over several seeds) carries `@Sweep` (`testsupport.Sweep`, JUnit tag `sweep`). `:core:test` excludes the tag, so a pull
  request still checks that every room passes from start 0 with its pinned times, and every other test. `:core:sweepTest` runs only the tag
  (`-PsweepShard=K/N` runs the K-th of N slices of its classes, dealt out by the measured seconds in `core/sweep-shards.txt`; N may not exceed the number of sweep classes); `:core:check` depends on it, so `./gradlew :core:check` still runs everything
  locally. [`nightly.yml`](../.github/workflows/nightly.yml) runs it on `main` at 02:17 UTC and on "Run workflow", in four parallel slices (6 min 35 s to 8 min 20 s each in run 49376873887, 2026-12-14; one slice rerun after a Maven Central 429 took 4 min 33 s; since the split by rooms, 2026-12-17, the longest sweep class takes 53 s locally and the four slices differ by 1 s in the table);
  a failed slice turns the run red and opens, or comments on, the issue labelled `nightly-failure`. A new sweep over 5 s gets `@Sweep` on its method, and its room keeps an untagged `...PassesFromStartZero` test (the mastered route at start 0 in both settings, its seconds pinned) so a pull request still checks it. GitHub switches scheduled workflows off after 60 days without repository activity; then "Run workflow" (`workflow_dispatch`) on `nightly.yml` is the fallback, and enabling the workflow again restarts the schedule.
  Commands: `./gradlew :core:test` (pull request path), `./gradlew :core:sweepTest` (the sweeps), `./gradlew :core:sweepTest --tests '*ForestHushTest'` (one room; the rooms of a level have no common name, so give one `--tests` per room).
- `org.gradle.parallel=true` runs the Python gates (root project) beside `:core:test`; `allocationTest` waits for them,
  since its numbers move when the machine is busy.
- `tools/check_skills.py` (`validateSkills`): shared skills, [their index](../.agents/skills/README.md) and the Claude
  pointers agree; English only.
- Both run after `testStyleSystemGates` (their unit tests, the dispatcher's and the finish guard's; `test_agent_guard.py` takes over a minute and runs in CI only) in `:core:check`, not in the release
  builds: docs and skills ship nothing.
- `TrapTeachingRoomTest` (`:core:test`) checks TRAPS.md's teaching rooms against the room cards (`docs/rooms/`); TRAPS.md,
  ROOM_CARDS.md, `docs/rooms/` and `tools/text_style.json` are declared inputs of the test task.

### Player-facing text gate

[TEXT_STYLE.md](TEXT_STYLE.md) (D74) is the rule; `tools/check_text_style.py` enforces the text part of it (glossary across
languages, tale register, English hint budget, key names in hints, unused keys, glossary documented) with data in
`tools/text_style.json`. `./gradlew validateTextStyle` runs it (after `testTextStyleGate`, its unit tests) and is a dependency of `:core:check`, the desktop jar and the web
release build; `python3 -m unittest discover -s tools -p 'test_check_text_style.py'` runs its test. Pixel limits stay in
`LocalizationLayoutTest` and `HealerDialogueTest`, which reads the same register word lists. Procedure:
[`kimeria-game-text`](../.agents/skills/kimeria-game-text/SKILL.md) (Claude pointer: `.claude/skills/kimeria-game-text/`).

### Vendored skills and the project skills

Every skill, project-owned and vendored, is listed in [.agents/skills/README.md](../.agents/skills/README.md) with what
it is for; each `kimeria-*` skill has a Claude Code pointer of the same name in `.claude/skills/`.

- Six skills from [kyu-n/gdx-claude-skills](https://github.com/kyu-n/gdx-claude-skills) at commit `0887af2` (MIT) are vendored under
  `.agents/skills/`: `libgdx-particles`, `libgdx-collections-json`, `libgdx-2d-rendering`, `libgdx-application-lifecycle`,
  `libgdx-camera-viewport`, `libgdx-tiled`, each as its `SKILL.md` only, each with a project note (Y-down world, TeaVM not GWT, what
  the game does not use). No upstream tracking. [`SOURCE.md`](../.agents/skills/SOURCE.md) holds the provenance, every local edit, what
  was checked against the libGDX 1.14.2 sources and what was not, and the security review.
- **Pools:** in the 1.14.2 sources `Pools` and `ReflectionPool` are `@Deprecated`; `DefaultPool` (supplier constructors) and
  `PoolManager` exist. Any pooled object therefore uses those. `KimeriaParticleSystem` needs no pool (fixed arrays).
- Trap design: [`kimeria-trap-design`](../.agents/skills/kimeria-trap-design/SKILL.md), the procedure from a trap
  idea to a placed, tested trap under D71; the substance is in [TRAPS.md](TRAPS.md) and the gate is `TrapCatalogTest`.
- Two project-owned skills: [`kimeria-libgdx-rules`](../.agents/skills/kimeria-libgdx-rules/SKILL.md) (Y-down world and Y-up text, no
  allocation, pools, cached regions, `Nearest`, the sprite-versus-VFX rule, TeaVM limits, English only) and
  [`kimeria-particles`](../.agents/skills/kimeria-particles/SKILL.md) (which class to use, the recipe to own and render an emitter, how to
  add a kind, the tests and guards). The `Kimeria` prefix on the two classes (renamed 2026-11-12, no behaviour change) exists so that
  nobody mixes them with libGDX's 3D `ParticleSystem`.

## Audit records

Dated records of two audits of the development and release setup. They are history, not the current contract: the Building
and running section above and the release workflow are.

#### Dev FPS fix and GH Pages release audit — 2026-10-23

`runDev` loads the game through DevHost rather than Lwjgl3Launcher. DevHost now
explicitly calls the `(platformTouch=false, debugMode=true)` constructor on startup
and hot restart. Previously the no-argument constructor silently selected release
mode despite the `[dev]` title. Stop/restart `runDev` once after this host update;
F7 reloads only the hosted game. An isolated real desktop window showed FPS at
[startup](references/run-dev-fps-start.png) and after a structural-source
[hot restart](references/run-dev-fps-hot-restart.png). The user's running dev process
was left intact; the isolated test sources/probe were removed after verification.

The published GH Pages workflow and successful
[run 39802877036](https://github.com/jlogicgames/edgard_in_kimeria/actions/runs/39802877036)
confirm `buildWeb`, the named release compile/build tasks, and the upload directory
`web/build/dist/js/release/webapp`. At the time, gdx-teavm 1.6.2 defaulted to
`BALANCED` optimization and `debugInformation=false`; the release target enabled
obfuscation only, F1–F6 were polled in release mode, and copied assets included
editor and host metadata. Minification alone did not remove debug functionality or
prove maximum performance.

#### [Issue #153 release contract](https://github.com/jlogicgames/edgard_in_kimeria/issues/153) — 2026-10-24

The named `release` target now explicitly selects TeaVM's strongest supported
`AGGRESSIVE` optimization, retains obfuscation, and disables debug information and
source maps. Its effective compile-task values are checked before compilation.
The release entry point is `WebLauncher`; development uses a separate launcher.
`KimeriaGame` ignores F1–F6 unless it was constructed in debug mode, which remains
enabled for desktop `run`/`runDev` and the browser development target.
**Update (2026-12-06, [#869](https://github.com/jlogicgames/edgard_in_kimeria/issues/869), PR 881, [D208](DECISIONS.md#d208-fifth-external-playtest-findings-and-direction-868-to-874-2026-12-06)):** the contract is
unchanged for F1 to F6 and the FPS label (debug mode only), with one addition: a small level and room label (`ui.RoomLabel`, drawn by `KimeriaGame.renderOverlay`; `f-1-2`, in a pause in its usual place with the key list above it, D342) is
drawn in every build, release web and desktop, so a tester can say where they were; it is hidden where the FPS label is hidden. In healer scenes, chapters,
the opening and the ending, where the label is hidden, a location code stands in its place, also in every build (`KimeriaGame.queueSceneCode`,
`ui.RoomLabel`, [#1222](https://github.com/jlogicgames/edgard_in_kimeria/issues/1222)). Frames of its first, longer form:
`docs/references/room-label/`. The audit text above is the state of 2026-10-24 (FPS not shown).

**Update (2026-12-11, [D222](DECISIONS.md#d222-every-build-handed-out-is-a-testers-build-2026-12-11-amends-d178-d208-and-the-release-contract-of-153)):** every build handed out is a testers' build. While `KimeriaGame.TESTER_TOOLS` is true the web, Android and
desktop releases are constructed in debug mode, so F1 to F6, F8 to F10 and the FPS label work there. The compile settings
and the artifact check below are unchanged.

**Update (2026-12-23, [D316](DECISIONS.md#d316-builds-handed-out-carry-no-tester-tools-2026-12-23-ends-d222)):** `KimeriaGame.TESTER_TOOLS` is false, so the releases are no longer constructed
in debug mode: F1 to F6, F8 to F10 and the FPS label work only in a developer run or a debug APK, and so does `~`, the list of these keys
([#1291](https://github.com/jlogicgames/edgard_in_kimeria/issues/1291)).

`./gradlew clean buildWeb` clears prior build output and verifies the exact
directory uploaded by Pages. The release build removes generated servlet
metadata, Tiled project/session files, `.DS_Store`, and the authored boss-art
README. Runtime TMX/TSX maps, all five localization catalogs, fonts, audio,
shaders, images, and the bundled Howler MIT notice remain present. The checker
rejects source maps, TeaVM debug sidecars, Java source/classes, editor metadata,
OS metadata, server/dev payloads, missing runtime sentinels, or a missing Howler
license notice. To recheck an existing build directly, run
`python3 tools/check_web_release_artifact.py`; it always validates the repository's
fixed Pages upload directory.

`python3 tools/check_web_pad.py`, run by hand after `buildWeb`, loads that build in headless Chrome with a fake gamepad
already connected. gdx-controllers-web (1.6.2, the same code in 1.7.1) crashes when a pad is visible while it starts, so
`web/.../WebPads.java` starts it with no pad in sight; run the check when that class, `WebLauncher` or the gdx-teavm
version changes. It needs Chrome, so it is not part of `buildWeb`.

The gdx-teavm 1.6.2 backend disposes the game on `pagehide`, and its `visibilitychange` listener then calls the disposed
game (a `TypeError` on every leave). `WebLauncher.keepGameOnPageHide` stops its `pagehide` listener, so a page kept for
Back returns with a running game. A page script cannot rely on `pagehide` after `WebLauncher` has run.

The clean BALANCED baseline was built from current `main` before these changes; the
clean AGGRESSIVE artifact uses the same main base after the release and debug-mode
changes. Sizes below sum individual files; gzip uses level 9 per file with
deterministic timestamps. The before/after size difference includes those code and
artifact-cleanup changes, so it does not isolate optimization-level impact.

| Build | Files | Raw total | Per-file gzip total | `app.js` raw / gzip |
| --- | ---: | ---: | ---: | ---: |
| BALANCED baseline | 80 | 3,870,521 B | 2,782,747 B | 672,177 / 235,771 B |
| AGGRESSIVE release | 76 | 4,284,018 B | 2,866,193 B | 1,089,746 / 321,210 B |

The final local Pages artifact was opened in the Codex in-app Chromium browser and
reached the title screen, main menu, and forest gameplay with terrain and HUD assets
loaded. FPS was not shown; F1, F4 and F6 did not reveal debug drawing or skip rooms.
A reliable audio playback check and comparable browser load/frame-time measurement
were not captured because performance instrumentation could not attach to the active
browser profile. No measurement is inferred from bundle size. Repeat an audio and
performance check after deployment; the deployed Pages site has not been tested by
this change ([#265](https://github.com/jlogicgames/edgard_in_kimeria/issues/265)).

Automated validation: `./gradlew clean buildWeb`,
`./gradlew :core:test --tests '*BossCombatTest'`, and
`python3 tools/test_web_release_artifact.py` pass. The separate desktop DevHost FPS
constructor fix remains outside issue #153.
