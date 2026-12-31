---
name: kimeria-playtest
description: How an agent looks at Edgard in Kimeria in the running web build - build and serve it, start at a given level or room, send keys, step the game clock, take frames at desktop and phone size, and the pitfalls that gave false reports. Use before checking a change in the running game, taking screenshots of a room, menu or effect, or replaying a route in the browser.
---

# Looking at the running game

Project-owned. Each recipe worked on the date given; when one fails, correct it here in the same change.

## Build and serve

- `./gradlew buildWeb` (some minutes: run it in the background), then serve a **copy** of `web/build/dist/js/release/webapp` from
  the scratchpad with `python3 -m http.server <port> --bind 127.0.0.1`. Every edit below goes into that copy, never into `assets/`.
- Not `runWeb`: look at the release build, the one that ships.
- To build beside a check that is running in the worktree, copy it without `.git`, `build` and `.gradle` into the scratchpad and run
  `./gradlew buildWeb -x validateAllocations -x validateNamedParameters -x validateCopies` there (2026-12-31). The skipped gates
  stay for `:core:check`.
- No free port: Playwright's `page.route('http://kimeria.test/**')` with `route.fulfill({path})` serves the folder without a server.
- Headless Playwright: about 6 s to the menu, click Play, then Continue, about 14 s to the room. Playwright MCP
  leaves a `.playwright-mcp` folder in the **main** checkout, also when you work in a worktree: delete it there.

## Start at a level or a room

- Level: `localStorage` `pref:app:edgard-in-kimeria:next-leveli` = the level's index (0 is `forest-0`) and
  `pref:app:edgard-in-kimeria:level-orderi` = `Settings.LEVEL_ORDER` (3 since D286; a save with another number is dropped). Set them with
  `page.evaluate`, reload (the game reads them at its start), then Play, Continue.
- Room: in the served copy put its `room <name>` line first in `assets/tiles/<level>.level` (D286), and start that level. The line at the bottom
  of the HUD (`f-1-2`: room 2 of `forest-1`, D342) counts the lines of that file, so a room put first reads `f-1-1` whatever it is: tell the room
  by its look (both recipes 2026-12-17, the label 2026-12-31).
- Elsewhere in a level's first room: rewrite the `RoomStart` x of the served map with `page.route`, without editing the `.level` (2026-12-30).
  A start moved beside a swarm or a thorn root is rejected at load: remove those spawns in the served copy and say so with the frame (2026-12-31).
- Cave: a cave cannot be a room line. In the served copy put its host room first in the `.level` file and move the host's `DecoyPortal`
  onto its `RoomStart` (x = start x - 8, same y); the hero enters the cave at once. To see further along, move the cave's `RoomStart`
  and empty its `SpawnPoints` (keep the collectables), or the load check rejects the start (2026-12-22).
  To come back out, leave the spawns in: the cave's return portal opens after 15 deaths (10 in a wolf den). In `forest-weir-den` hold D
  until then, and walk left (2026-12-31).
- Healer before the boss (2026-12-23): in the served copy cut `assets/tiles/forest-4.level` to the rooms `forest-flight` and `forest-boss`
  (boss last, properties kept); in `forest-flight.tmx` remove the `tale` property, empty `SpawnPoints` and move `RoomStart` to x 1552, y 64.
  Hold D briefly, then press Enter once per line or page: 6 presses reach the two choices in Polish and German.
- Its three choices (2026-12-23): also put a `Collectable` coin on the way to the exit (start x 1480, coin at x 1520, y 104) and set
  `fireballPrice` to 1 in the `.level` file; 9 presses reach them.
- Language: `localStorage` `pref:app:edgard-in-kimeria:languages` = `POLISH` or `GERMAN`; instant text:
  `pref:app:edgard-in-kimeria:instant-textb` = `true`. Enter passes Play and Continue at any viewport (2026-12-23).
- Seeded save (2026-12-31): set to `false` every told flag you do not mean as heard (`pref:app:edgard-in-kimeria:<key>b`), since
  a missing flag mostly counts as told: `first-death-told`, `witch-tale-told`, `fire-tale-told`, `den-tale-told`,
  `tablet-tale-told`, `forest-chapter-told`, `wolves-chapter-told`, `owls-chapter-told` (`Settings`, `SavedProgress`).
- A level that stays on "Loading..." was rejected by a load check: the reason is one line in the browser console.

## Keys and time

- Keys of the right-handed set: A and D move, J jump, K sword, L fireball. A synthetic `KeyboardEvent` needs `keyCode` forced with
  `Object.defineProperty`; Playwright's `keyboard.down` and `up` need nothing.
- A tool call takes 0.5 to 1 s, so exact jumps need a stepped clock: `page.clock.install()` before `goto`, `pauseAt`, then
  `runFor(16)` per game frame (2026-11-28). Key frames dumped from a headless route test replay a whole route that way.
- To replay a headless route exactly: in a scratchpad copy let `FrameTime.seconds()` return `1f / 60f` and print the update count and the hero's box
  after `level.update` in `KimeriaGame.updatePlay`; dump the route's keys with 30 idle frames first, and set the keys of update N + 1 after seeing N.
  The count starts anew at each cave entry and return (2026-12-31).
- Without Playwright's clock override `Date.prototype.getTime` (the build reads it) and advance it 1000/60 ms a frame.
- One frame of play is clamped to 0.05 s (D160), and a hidden tab pauses the level: check that the game is not paused.

## Frames

- `browser_take_screenshot` writes only inside the checkout. To save in the scratchpad use `browser_run_code_unsafe` with
  `page.screenshot({path})`.
- Sizes to look at: 1280x720, phone landscape 844x390, and 390x844 with `hasTouch` and `deviceScaleFactor` 3.
- The hidden built-in browser pane gives black screenshots and slows animation frames: prefer Playwright.
- Look at the frame itself. A file that exists proves nothing.

## What misled earlier checks

- Page errors collected up to `context.close()` include errors that closing throws: read the log before closing.
- Playwright turns the back and forward cache off: pass `ignoreDefaultArgs: ['--disable-back-forward-cache']` to test Back.
- macOS has no `timeout`: `perl -e "alarm 100; exec @ARGV" <command>`.
- A room started out of its order can differ at its entrance and exit from the same room in play: say so with the frame.
- Sound, feel and difficulty cannot be judged this way. They stay with a person.
