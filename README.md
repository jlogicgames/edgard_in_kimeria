# Edgard in Kimeria

**[Play in your browser](https://jlogicgames.github.io/edgard_in_kimeria/)**

A remake and remaster of the original **1994 MS-DOS game**. In the kingdom of
Rufardus the Wise, the banished witch L'Kardina casts a curse that hides the sun
and plunges Kimeria into eternal night. A wandering warrior, Edgard, sets out to save
the kingdom, guided by an old healer.

Explore the forest, overcome enemies and cunning traps, and face its guardian in this
arcade puzzle-platformer. [Watch a playthrough of the original](https://www.youtube.com/watch?v=8hD09QE4U3Q).

The visual direction preserves the original artist's character and style while adding
richer color, finer detail and more natural illustration. See [art direction](docs/ART_DIRECTION.md).

## About the game

- The Forest in four playable levels, with a boss and an ending.
- Sword combat, platforming, moving platforms, traps and optional collectibles.
- Instant room retries with unlimited attempts; progress saves between levels.
- English, Ukrainian, Polish, German and Belarusian; keyboard, gamepad and touch controls,
  plus a left-handed mode.

The game is currently a five-level test version (the tutorial and four levels of the Forest, the last one with the boss). The planned full campaign spans
Forest, Swamp, Steppe and Fortress; see the [game design](docs/GAME_DESIGN.md) and
[development roadmap](docs/ROADMAP.md).

## Technology

Written in **Java** using **[libGDX](https://libgdx.com/)**. Runs on desktop
(Windows, macOS and Linux), in the browser and, as an app for testers, on Android 8.0 or newer. Ported from the project's Flutter/Flame
version, with the Rust/Bevy version as an additional reference.

## Android (for testers)

A signed APK for Android 8.0 or newer is on the [Releases page](https://github.com/jlogicgames/edgard_in_kimeria/releases)
(tags starting `android-v`, files `edgard-in-kimeria-<version>.apk`). It is a pre-release for testers only: download it on the
phone and install it by hand (allow installing from unknown sources for the app that opens it, or run
`adb install -r edgard-in-kimeria-<version>.apk`). It is not on Google Play. Steps for releasing:
[Android app](docs/DEVELOPMENT.md#releasing-the-android-app).

## Run locally

Install a **JDK 17 or newer**, then run from the repository root. Gradle is included
through the wrapper; no separate installation is needed.

```sh
./gradlew run       # Desktop
./gradlew runWeb    # Browser development server
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

With an Android SDK (platform 36) and a JDK that is not GraalVM, `./gradlew :android:assembleDebug -PwithAndroid` builds
a debug APK at `android/build/outputs/apk/debug/android-debug.apk`; see [Android app](docs/DEVELOPMENT.md#android-app).

Builds handed out (`buildDesktop`, `buildWeb`, the Android release APK) carry no tester
tools: no FPS counter and no debug keys. The development targets and a debug APK keep
both ([D316](docs/DECISIONS.md#d316-builds-handed-out-carry-no-tester-tools-2026-12-23-ends-d222)). In them the FPS counter sits at the far right and the HUD reserves space for
it; the fireball stock is three fixed 32×32 icons (a fourth only while the healer's fireball is held, D304), with spent charges darkened
and no ammunition number. Coin icons use the same slot size.
`runDev` selects debug mode through DevHost as well as the ordinary launcher's
configuration. After updating DevHost itself, stop and restart `runDev` once:
F7 restarts the hosted game, not the dev launcher/host.

## Basic controls

| Action | Keyboard | Gamepad |
| --- | --- | --- |
| Move / climb | A / D, W / S | Left stick / D-pad |
| Jump | J | A (south button) |
| Sword | K | X / B (west / east button) |
| Pick up or use (press Up) | W | Stick up / D-pad up |
| Put down (press Down) | S | Stick down / D-pad down |
| Throw held object / fireball | L | Y (north button) |
| Pause | Esc | Start |

The game also pauses when you leave it: a hidden browser tab, a minimized window or a window that loses focus (D164).
Choose Resume to go on.

Touch devices show on-screen controls. Options sets the language; its Audio screen switches sound effects and music on or
off, each saved separately; its Video screen offers optional retro colors (CGA and ZX Spectrum), a CRT monitor look and a text filter, all off by default; the Controls screen there shows both hand layouts and holds the Left-handed switch. Empty-handed ranged attacks spend one fireball; object throws spend none.
A new game starts with one fireball. Carry at most three charges (four from the healer's fireball purchase until the boss falls, D304). Five authored pickups restore one each on contact;
a full stock leaves the pickup available and displays a local hint.
See [directional controls](docs/DIRECTIONAL_CONTROLS.md) for both layouts and recovery rules.

Translations live in editable UTF-8 catalogs. See [localization](docs/LOCALIZATION.md)
for editing, validation and font generation.

## Documentation

See the [documentation index](docs/README.md) for the
[full game design](docs/GAME_DESIGN.md), [roadmap](docs/ROADMAP.md),
[full controls and gameplay rules](docs/GAMEPLAY.md),
[build instructions and technical details](docs/DEVELOPMENT.md),
[story](docs/STORY.md), [original DOS references](docs/ORIGINAL_DOS.md) and [pre-release checklist](docs/PRE_RELEASE_TODO.md).

## Licence

The repository is licensed under the **Apache License 2.0** (see [`LICENSE`](LICENSE)): the source code and everything else the author made (art, music, sound, text, maps, data, shaders, tools), one licence for all of it ([D207](docs/DECISIONS.md#d207-licence-of-the-authors-own-art-music-and-sound-apache-20-not-cc0-774-2026-12-06)). The rights in the material from the author's 1994 DOS game are held by the author, with the oral consent of the two other credited people (no written document). Third-party
material (the font, the libraries and the other notices) is **not** licensed by this repository: it stays under its creators' terms, listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md); the hero is derived from a CC0 pack and is under Apache-2.0 too, and [docs/ASSET_INVENTORY.md](docs/ASSET_INVENTORY.md) says who made every asset.
