# Design decisions

A log of gameplay and product decisions. Each entry says what was decided, why, and where it
is tracked. Technical structure lives in the [development guide](DEVELOPMENT.md#architecture).

The [full game design](GAME_DESIGN.md) records the expanded campaign. Later entries
explicitly marked as future design do not claim that the current test build implements them.

**Tie-breaker rule (D1): when a design question is disputed, we do what Katana Zero does.**

Status: *Accepted* means decided but not necessarily built yet; the ticket shows build status.
Current test-version implementation/review stages are complete by author decision
(2026-10-20). Remaining release acceptance checks are deferred until the planned gameplay
mechanics are added; see [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Design contracts and
verification of subsequent implementation changes still apply.

## D1. Katana Zero is the design reference

- **Status:** Accepted
- **Decision:** The game is a puzzle-platformer with arcade elements. Puzzles and precision
  come first. Any disputed design question is settled by asking what Katana Zero does.
- **Why:** One reference avoids re-arguing every detail and keeps the feel consistent.
- **Exceptions:** a deliberate departure from Katana Zero is recorded as its own decision with
  its reasoning (D11).
- **Tracked in:** #47

## D2. One hit kills, attempts are unlimited

- **Status:** Accepted
- **Decision:** Any fatal hit kills the player instantly. There are no lives, no health, no
  game over. The player retries until it works.
- **Why:** Strict hits only feel fair when failing is cheap. Lives and game over fight that.
- **Tracked in:** #45

## D3. Death resets the current room, and respawn is instant

- **Status:** Accepted
- **Decision:**
  - A level is a chain of **rooms**, as in Katana Zero. A room may span several screens; what
    is capped is how much a retry costs to replay, not the screen count. A level without room
    markers is one room.
  - A mastered route between recovery points should replay in **about 20 seconds**
    (latest author hypothesis, 2026-10-20; D19), replacing D18's 40-second target.
    Measure required and all-pickup routes separately. Do not pad shorter rooms to
    reach 20 seconds or exclude a long route from review. First-time learning until
    the first successful exit, including observation and attempts, has a separate
    **about 60 seconds** hypothesis for ordinary rooms. These are playtest targets,
    not verified reference-game averages or hard player deadlines. This guides room
    authoring, never imposes a timer on the player. Measure active real time,
    including combat, waiting, and slow motion, from usable entrance input to the
    exit contact; exclude loading, pauses, fades, and death/exit presentation.
    Reference routes and results are recorded in [ROOMS.md](ROOMS.md) (#70).
  - On death the **current room** resets the player and surviving enemies to authored
    spawn/AI state, and mutable room owners to their latest secured snapshot; new
    provisional pickups roll back. On its first visit, the authored map is the baseline.
    On a collection revisit, secured pickups and
    killed enemies stay absent, and traps return to the state secured on the previous exit.
    Falling platforms restore the latest secured snapshot like other mutable room owners.
    A spent support may make optional Key 95 unreachable until Restart Level; mandatory
    exits and boss routes must remain passable. The player respawns at the room entrance.
    The complete first-visit/revisit policy is in [HEALER.md](HEALER.md).
  - **Rooms already passed keep progression** for the rest of the level: killed enemies stay
    dead and collected pickups stay collected. The optional healer collection return (D6)
    preserves enemy/trap state and mutable room-owner snapshots, including one-shot
    falling platforms. An optional item may be missed until Restart Level.
    It is distinct from a same-room death reset. See [HEALER.md](HEALER.md).
  - Death plays in slow motion, as in Katana Zero (about 0.7 s of real time at a fifth of
    normal speed), so the player sees what killed them and does not walk into it twice. Only
    the hit animation is cut short, not played to its end. A fall into a pit has nothing to
    look at and skips the slow motion. Each level authors a `Deadline` trigger volume to
    define where off-play falls become this instant pit death; death is not tied to a global
    player-Y threshold. See [ROOMS.md](ROOMS.md#authoring).
  - Then the respawn is instant: well under half a second. The camera returns to the entrance
    with a fast, eased pan of fixed duration (about 0.3 to 0.4 s, whatever the distance), never
    a hard cut, and the player appears as it arrives. **Amended by
    [D81](#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)
    (#341):** after a death with a visible cause the silver thread pulls Edgard back under a death fade and the camera
    snaps at black; death to control is 0.967 s (was 1.117 s); a pit keeps its pan and 0.417 s.
  - Entering the next room uses a whole-scene **fade out → fade in**: about 0.25 s
    each way, in real time. The world and input freeze during it. The room, player
    position, and camera switch only at full black; at least one black frame is
    shown. The hero has no disappearance/appearance animation for this transition.
    Death retains the separate respawn animation and eased camera return above.
    **Amended by [D123](#d123-a-portal-marks-every-room-exit-and-a-ripple-marks-the-room-change-552-553-2026-11-22)**
    (#553, #606): a clear pause comes before and after the fade, the hero goes into the exit's portal on leaving
    and appears out of a ripple on entering; the fade itself is unchanged.
  - Rooms are traversed forward through explicit exit zones. Passed rooms are
    frozen with their state retained. The camera is bounded by the current room;
    a room smaller than the viewport is centred on that axis.
  - Tiled authoring and transition behaviour are documented in [ROOMS.md](ROOMS.md).
  - The `Checkpoint` object completes a level without a boss. A boss level completes after
    defeat and its automatic exit walk (D13). There are no mid-level save checkpoints.
- **Why:** Deterministic attempts make precision puzzles learnable, as in Katana Zero. A reset
  that throws the player far back (TMNT: Shredder's Revenge) makes dying tedious instead of
  cheap; keeping passed rooms, as Expendabros keeps what was destroyed, means a death costs
  only the room being attempted. A hard camera cut disorients, so the camera always pans.
- **Tracked in:** #45, #47, #60

Bat proximity does not change time scale; the old proximity slow motion has been removed.
Death retains its own slow-motion presentation. Gameplay levels have no fog; fog remains
only in the menu backdrop.

## D4. Stomp is allowed, from above only

- **Status:** Accepted
- **Decision:** The player kills a bat or mob by landing on it from above, and bounces off.
  The forest boss is the exception: top contact bounces without hurting either actor. The mosquito swarm is another
  (D151, #645): landing on it kills the hero, and the sword never kills it.
  Its solid sides and underside block passage without damage; only axe strikes kill.
  Ordinary enemies kill the player on side or bottom contact and remain unharmed. The sword is the other way
  to kill, and it cannot be used while airborne, so the stomp is the player's only airborne
  answer. It is described in About and introduced early in the levels.
- **Amended by [D165](#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28):** the forest wolf is a
  further exception (first [D158](#d158-the-forest-wolf-answers-the-heros-habits-and-leaps-on-a-route-525-amends-d115-d4-2026-11-28)): a stomp kills it only while it recovers, and otherwise the
  hero bounces off it unharmed.
- **Why:** Gives a second, intuitive way to deal with enemies without special rules.
- **Tracked in:** #44

## D5. Hits must be fair

- **Status:** Accepted
- **Decision:** Hit and stomp checks use entity hitboxes, which are smaller than the sprite frames
  (sizing in D10). No enemy kills from a distance the player cannot see (an enemy hitbox
  overhangs its drawn body by about a pixel, no more), and enemies never teleport.
- **Why:** Instant death is only acceptable when every death is understandable.
- **Tracked in:** #44

## D6. Collectables

- **Status:** Accepted
- **Decision:**
  - Hearts are removed, since there is nothing for them to restore.
  - Coins are optional healer payment in `forest-3` (now `forest-2`) (#82/#84); collection is never required.
    Dialogue, payment and collection returns are described in [HEALER.md](HEALER.md);
    boss combat is described in [BOSS.md](BOSS.md).
  - **Artifacts** are optional: the game can be finished without them. The MVP set
    for `forest-3` (now `forest-2`) is **Chicken + Key**; `forest-1` has no artifacts or full-set reward yet.
    The author accepted their existing map positions as final for the MVP on 2026-10-19
    (#72). Keep Chicken and Key in those positions; relocating them or adding harder
    artifact side paths is not required or planned for this MVP. Under [D26](#d26-observe-plan-before-committing),
    a secured one-shot consequence may make an optional artifact route missable until
    Restart Level, but it cannot block a mandatory exit or future tablet fragment.
  - The boss always starts at full normal energy. Merely holding Chicken and Key gives
    no bonus. The optional healer bargain consumes Chicken, Key and every forest coin;
    the hero immediately drinks the elixir, granting **10x physical sword damage to this boss**.
    Starting/max energy is unchanged. Magical fireballs always remove two boss energy;
    the elixir never increases their damage.
    The effect belongs only to this boss encounter and its retries until this boss is defeated;
    clear it immediately on boss defeat. Empowered sword hits emit 48 thicker droplets with longer trails and shake the
    screen. After committing to the fight, no backward return or onward passage is possible
    until victory. The bargain/dialogue does not repeat on retry. It is run-only and also
    clears on Restart Level, leaving the level or leaving the run.
  - Payment consumes Chicken, Key and every unique authored forest coin, never prior-level
    currency. Collection identities and completion remain recorded after spending. Brewing is
    once per encounter; an empty/undefined authored coin set cannot satisfy the recipe.
  - At healer entry and collection return, secure the current room's pickups, enemy/trap
    state and mutable room-owner snapshots. Collection return teleports to the first room;
    it is not Restart Level or free backward traversal. Restore each visited room's secured
    objects and dependent chains when re-entered, including falling-platform progress.
    An optional item may remain inaccessible until Restart Level; retain enemy/trap state
    and collected pickup identities.
  - An artifact **counts once secured at room/level exit or healer entry/return**.
    Dying before that returns the new provisional pickup to its place (D3).
  - Pickups appear immediately in a single HUD row after the coin counter, in collection
    order. Their world sprites use two 16x16 frames at 0.3 seconds per frame, like coins.
    Artifacts do not increase the coin counter.
  - Secured artifacts remain available across levels in the live run. Restart Level restores
    the inventory at level entry. New Game, Continue, and leaving the live run clear it.
    Artifacts are not written to disk; the level-only save contract (D8)
    is unchanged. Persistent artifacts require a separate explicit decision.
- **Why:** Optional artifacts give players a reason to explore without requiring collection
  to finish. Harder side paths inspired the original design, but the accepted MVP uses the
  existing placements and optional healer recipe without further challenge-layout work.
- **Tracked in:** #46, #47, #60, #72, #155

## D7. Traps are deterministic puzzle elements

- **Amended by
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)
  (built, [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)):** the default warning
  went from 0.8 s to 0.4 s and the falling platform's from 1.0 s to 0.5 s; the former values are now the assist.
- **Status:** Accepted
- **Decision:** Bombs are the first of many planned traps. Each first-visit retry starts from the same
  trap state and warns before killing. On a healer revisit, retain the secured trap state,
  including a partially elapsed warning or prior explosion; death restores that secured
  baseline (D3/D6). Falling platforms retain the same secured snapshots as other room
  owners, including warning/fall progress and removal; transient warning lights are rebuilt.
  Every trap takes its warning time from one shared place, so the assist option for longer
  warnings (D11) applies to every trap, including new ones.
  Implementation rule: obtain `game.trapWarnings()` and call `duration(baseSeconds)` once
  when a timed warning starts. Store that result for the countdown; repeated contact must
  not restart it. Scale only the warning, never movement or cooldowns. Falling platforms use
  `TrapWarnings.FALLING_PLATFORM_SECONDS` (1 s normally, 1.5 s with assist).
- **Contact bombs (#71):** The art-sized 10x13 activation hitbox starts a one-shot countdown
  of `TrapWarnings.DEFAULT_WARNING_SECONDS` (0.8 s normally, 1.2 s with assist), a shared
  default available to future traps. The sprite alternates
  warm tint and normal art every 0.15 s without disappearing. Leaving does not cancel the
  countdown; repeated contact and setting changes do not restart or rescale it. At detonation,
  check the player's current hitbox against a 64x64 square centered on the bomb exactly once,
  then remove the bomb. The cosmetic shader uses a separate 64x64 quad, with its origin
  at the bomb's visible bottom and 85% of its height above that point, so the original plume rises
  from the ground rather than the quad's center. Fade just above the baseline, with no
  visible pixels below it, and fade before removal. The lethal
  square, including its corners, is deliberate: no shader sampling,
  circular hitbox or expanding lethal wave. Assist changes only the warning duration.
- **Future trap contract:** Keep activation, warning and lethal event distinct. Each trap owns
  its state and samples shared timing once at activation. Spawn transient effects through
  `Level.queueSpawn`; never leave damage in a cosmetic effect. Room retries rebuild traps from the applicable initial/secured baseline
  and discard both active and queued effects. No trap base class is needed yet: bombs and
  falling platforms share warning timing but have distinct collection-return retention rules
  and activation/damage logic (see [HEALER.md](HEALER.md)).
- **Tracked in:** #47, #71
- **Note (author, 2026-11-12): the warning durations are placeholders.** The numbers above (0.8 s default, 1.2 s with
  the assist, 1 s and 1.5 s for the falling platform) are values from the first implementation that were recorded by
  accident; they have **not been playtested** and are not a design decision. The author's direction is shorter
  warnings in the spirit of Celeste and Katana Zero (candidates from 0 to about 0.125 s). Before a number changes:
  a person's visual reaction time is usually 0.2 to 0.3 s, so such a warning cannot be reacted to and fairness
  must come from a learnable trigger zone, an understandable death (D5) and instant retries (D3), which means
  rewording "warns before killing" and D26 for those traps; the assist (D11) multiplies the base by 1.5, so it
  needs an absolute minimum window; and because every trap takes its time from one shared place and tests pin the
  literals, a global change moves all existing traps and routes. Tuned by playtest, tracked by
  [#300](https://github.com/jlogicgames/edgard_in_kimeria/issues/300) (playtest plan:
  [PLAYTEST_WARNING_TIMES.md](PLAYTEST_WARNING_TIMES.md)); until then the current values stand.
- **Update (author, 2026-11-15, [D66](#d66-first-external-playtest-closed-findings-and-direction-2026-11-15)):**
  after the first external playtest the author closed #300. No tester reported a warning-time problem, so the
  current values (0.8 s, 1.2 s with the assist; 1 s and 1.5 s for the falling platform) are the accepted values,
  not placeholders. No comparison of values was run; a later change needs a new decision.

## D8. Main menu has Continue and New Game

- **Status:** Accepted
- **Decision:**
  - The player has persistent progress, so the main menu has two entries: **Continue** and
    **New Game**.
  - **Continue** is hidden (not just disabled) until a save exists, because it is impossible
    to continue without having started.
  - **New Game** is always shown. If a save exists, it asks for confirmation before replacing
    it. Confirmation clears the old save; the new run creates a save only on its first
    level completion. Cancelling preserves the old save.
  - Progress is saved when a level is completed (`Checkpoint` or the boss victory walk) and holds the
    next level to play, and nothing else. The first-level boss route completes after its post-boss healer dialogue. It is not saved mid-level or per room.
    Continue starts that level from its beginning. Missing, malformed or out-of-range indices
    hide Continue (for example, after removing levels).
  - Saving is **automatic**. The game writes the save the moment a level is completed, with no
    save button, no prompt and no manual save slots. The player never has to save.
  - Settings and progress share `Settings.PREFS_NAME`, with separate keys. Settings writes
    update only the changed setting; clearing a run removes only `KEY_NEXT_LEVEL`.
  - The save holds **only the level**. Coins and the consumed elixir are run-only (D6), so they are not saved and a
    continued run starts with 0 coins and no elixir. Do not add coins
    to the save format.
  - The MVP order is `forest-1` (one room), then `forest-3` (now `forest-2`) (three rooms and boss, the last level);
    see [D32](#d32-forest-level-order-and-identity). Since #195 the order is `forest-0` (tutorial),
    `forest-1`, `forest-3` (now `forest-2`); the save indices are 0, 1, 2 and older saves are migrated (D33).
    Completing the **last level** opens the ending scroll with the intro music; after
    it finishes or is skipped, delete only the run save and return to the main menu.
    Continue is then hidden and New Game starts a fresh run. There is no level wrap.
    If the application closes before the ending finishes, the previous level-only save
    remains available, so Continue restarts the last level.
  - **Continue** (a saved run, from the main menu) is different from **Resume** (unpausing the
    current run, from the pause menu). The names stay distinct.
- **Why:** Standard for games with progress, and the same shape as Katana Zero's menu. The
  confirmation guards a destructive action.
- **Tracked in:** #48

## D9. Left-handed mode swaps the key bindings and mirrors touch

- **Status:** Accepted
- **Decision:**
  - One **Left-handed** option (Options menu, saved across launches) switches both input
    methods at once, immediately, with no restart.
  - **Touch:** the layout is mirrored horizontally (stick right, buttons left), keeping the
    relative arrangement of Jump / Shoot / Attack-Interact. Hit areas mirror with the drawing.
  - **Keyboard:** movement is the **arrow keys**; **Z** jump, **X** attack/interact, **C**
    shoot. The two sets are **disjoint**: the arrow keys work only in this mode, and
    A/D and J/K/L work only in the default mode.
  - **Gamepad:** southpaw layout. The **right stick** moves and the D-pad takes the face
    buttons' place: **Down** jump, **Left**/**Right** attack/interact, **Up** shoot. As with the
    keyboard, the sets are disjoint (left stick and D-pad left/right do not move the player in
    this mode). Start still pauses and menu navigation is identical in both modes.
  - ~~The About screen lists the keyboard bindings for the current mode.~~ Amended by [D135](#d135-about-describes-the-game-and-options-gets-a-controls-screen-531-532-2026-11-24): Options > Controls lists both hands.
- **Why:** Keeping the default keys live in parallel would leave a second control scheme under
  the hand that is meant to be doing the other job, and A/D sit under the same hand as Z/X/C. A clean
  swap keeps the About text honest and the behaviour predictable. Z/X/C is the usual
  left-hand cluster beside the arrows.
- **Tracked in:** #42
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** proposed, not yet approved: the Controls screen moves from About into Options and focusing Left-handed shows both hand layouts and swaps them on toggle; if approved, this decision is revised by issue [#532](https://github.com/jlogicgames/edgard_in_kimeria/issues/532). Approved and built as [D135](#d135-about-describes-the-game-and-options-gets-a-controls-screen-531-532-2026-11-24).

## D10. Hitbox and collision conventions

*Amended by [D169](#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168) (2026-11-30): the hero's sword is dangerous only after its 0.2 s wind-up.*

- **Status:** Accepted
- **Decision:** Every actor follows the same rules, so a new enemy or item cannot reintroduce
  the "dies from nowhere / teleports at a wall" class of bug (#44).
  - **Hitboxes are the single source of truth.** Contact, stomp, sword hits and aggro all use
    the body `Hitbox`, never the sprite box or raw `position`/`size`. Every hitbox is smaller
    than its sprite frame, and the sizing is deliberately in the player's favour: the
    **player's** hitbox is slightly *smaller* than the drawn body (forgiving near misses), an
    **enemy's** body hitbox is slightly *larger* than its drawn body (easy to hit and stomp).
    Anything lethal that is not an actor (a bomb) gets a hitbox that matches the art.
    One exception, by the author (2026-11-21): the redrawn RedMob keeps its body hitbox
    `rect(6, 4, 20, 28)` although its back edge is drawn from x 5 and the run's trailing foot reaches x 2, so a
    hit on that trailing sliver misses. The author kept both the drawing and the box rather than make the mob
    easier to kill; its hurtbox `rect(10, 6, 14, 26)` stays inside the art.
  - **An enemy has two boxes when it needs them.** The body hitbox (generous) is what the sword
    and stomps hit and what terrain collides with. The **hurtbox** (`Enemy.hurtbox`) is what
    kills the player on touch, and never reaches past the drawn art, so an enemy cannot kill
    before it visibly touches. Without a separate hurtbox the body is both for ordinary enemies;
    the forest boss instead uses a solid harmless body and lethal axe boxes.
  - **Hitboxes are rectangles**, for every actor including the bat, so what is drawn in F1 is
    exactly what is tested. A circle `Hitbox` is still supported and tested as a real circle
    (`CollisionUtils.overlaps`), but nothing uses one now.
  - **Turning pivots about the body hitbox centre.** Boxes are authored once, for the
    right-facing sprite, in sprite space. Facing left mirrors them (and the art) about the
    centre of the body hitbox, in `Actor.boundsOf` / `Actor.render`. The body therefore never
    moves when an actor turns. Never mirror about the sprite centre: with an off-centre
    hitbox that shifts the body sideways on every turn, which pushes it into walls.
  - **A melee attack is its own collider**, authored the same way (RedMob's whip, the player's
    sword). It is dangerous only on its active frames, after a wind-up that is long enough to
    react to. Enemies start the wind-up when that collider, as it will be at the strike,
    overlaps the player, so there is no separate trigger distance that can drift out of sync.
    F1 draws attack colliders: yellow while winding up, magenta while dangerous.
  - **A stomp** needs the player moving down and with their feet above the enemy's top edge on
    the previous frame (`Enemy.isStomp`). Any other contact hurts the player and leaves the
    enemy alone, except the solid forest boss, whose body blocks without contact damage.
    A sword hit kills ordinary enemies; boss energy and counter rules are in D13.
    A dying enemy is harmless.
  - **One-way platforms** (`Platform`, `FallingPlatform`, `Escalator`) support only from
    above. They are ignored by horizontal collision; their landing test (feet-based, with a
    catch-up margin at rest) is only valid vertically.
  - **A body inside a solid block leaves by the nearer face, up or down** (#600, 2026-11-27). In the vertical pass
    (`CollideBody.leaveSolid`) a contact no deeper than the body's travel this step is a fresh one: a fall lands on
    the top face and a rise hits the underside, at any frame time and block thickness (the frame time of most enemies
    is not clamped, so a pure least-overlap rule would drop one through a 16 px floor after a stall). A deeper contact leaves
    by the face it overlaps least, whatever the sign of the vertical velocity; the underside counts only when it leads
    clear of every other solid block. Otherwise the body leaves by the top, except a rising one that only clips the
    block from the side: that block does not move it. A falling one leaves by the top as before #600, even where a side
    clip puts that top far above. A rise's fresh depth includes a jump's launch lift. Velocity stops only when it points
    into the face left by. The vertical pass never moves a body sideways, and one with zero vertical velocity stays put.
- **Why:** Instant death is only acceptable when every death is understandable (D5), and the
  deaths players reported all came from geometry that did not match what was drawn.
- **Known gap:** collision resolution only pushes an actor out of a wall while it is moving
  (`velocity.x != 0`). Nothing in the current levels embeds a stationary actor in a wall, but
  a block that activates around an actor (a toggled `Actionable` wall) could. Not fixed yet.
- **Tracked in:** #44

## D11. Assist mode, a deliberate exception to D1

- **Amended by
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)
  (built, [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)):** the longer-warnings
  assist multiplies by 2 instead of 1.5, except for the three enemy
  wind-ups of [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170),
  which keep 1.5.
- **Status:** Accepted
- **Decision:**
  - Settings have an **Assist** section of independent toggles, as in Dead Cells and Celeste,
    not a single "easy mode".
  - Assist never shames or penalises: no "you are playing on easy" labels, no locked endings,
    no reduced rewards.
  - The first option is **longer trap warnings** (D7; labelled "Longer warnings" since D171), under Options → Assist: an independent
    On/Off toggle, off by default, multiplying timed warnings by 1.5. It is saved in the same
    player preferences as the other settings and restored at startup. Other options (game speed,
    wider jump windows, skipping a room, invulnerability) are candidates only, each to be decided on its
    own. **Screen shake** (On/Off, D62) is the second item; it defaults to on, and on the web to
    the browser's reduced-motion preference. **Instant text** (On/Off, #342, playtest F8) is the third: off by
    default (letters still appear one by one), it shows each healer dialogue line whole from its first frame, so
    the first press advances the line. Key `instant-text`, read live; no platform default.
- **Why:** Katana Zero has no assist mode, but the audience is wider than hardcore players.
  One hit kills (D2) stays the default; assist lets more players finish without changing it.
- **Tracked in:** #59

## D12. Jumping needs a fresh press, with a short buffer

- **Status:** Accepted
- **Decision:**
  - A jump needs a new press. Holding the button through a landing never jumps again (no
    auto-bunnyhop).
  - A press made shortly before the player can jump (about 0.1 s, tuned by feel) is buffered
    and fires on the first frame a jump is possible.
  - Coyote time (jumping just after walking off a ledge) already exists and stays.
- **Why:** Holding jump a little too long before a ledge or a trap fired an unintended jump,
  and an early press was silently lost. Both cause deaths the player does not understand (D5).
- **Tracked in:** #58

## D13. Forest boss (#82/#83)

*Amended by [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170) (2026-11-30): the longer-warnings assist lengthens the sweep's wind-up and the counter warning.*

*Amended by [D169](#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168) (2026-11-30): the swing takes 0.5 s and hits only after 0.2 s.*

*Amended by [D157](#d157-the-forest-boss-gains-rocks-roots-a-blow-and-poise-625-amends-d13-2026-11-28) (2026-11-28): three
special attacks also kill, and a landed hit no longer interrupts the committed part of the sweep or a special.*

The boss wakes once per attempt, pursues on the ground and attacks at visible axe range.
Its solid body blocks passage without contact damage; top contact bounces. Only active
axe strikes kill. Sword hits emit a conspicuous crimson particle spray, including lethal hits.
Normal melee lasts approximately 0.6222 s (two successive +50% speed increases, author revision
on 2026-10-16); the hero remains at 0.7 s. A landed sword hit during ordinary
pursuit, normal melee or ordinary recovery interrupts that action,
removing its damage and completion shake, then starts a distinct, visibly warned counter.
The orange HURT, WARNING, COUNTER and COUNTER_RECOVERY states are invulnerable to all
damage sources. Rejected hits do not emit landed-hit feedback or change the counter timer;
their projectile is still consumed, and each sword swing remains consumed once. After
counter recovery, ordinary actions become vulnerable and interruptible again.
Lethal damage always cancels combat. The player can jump away after sword recovery.
Each completed attack produces one mild, room-bounded visual shake, even on a miss.
Death resets the boss to full energy and throne at the boss-room entrance, retaining the elixir.
Boss defeat freezes hero control, shows death, then walks the hero safely through terrain
to the level-end portal (D123, #658). The world keeps updating throughout: fireflies, fire, platforms and hazards
continue moving, while the scripted hero is protected from damage. Pause still freezes it. Only then does the existing level completion/save path run, exactly once.
Authored checkpoints cannot bypass boss defeat or its victory walk. See [BOSS.md](BOSS.md).


## D14. The healer is Edgard's recurring guide

- **Status:** Accepted, 2026-10-16; opening, pre-boss and post-boss (#86) scenes implemented.
- **Decision:** The healer (знахарь) from the optional pre-boss elixir encounter is a
  recurring character and Edgard's guide through the journey. He narrates the very
  beginning: darkness has descended upon the kingdom, brought about by the evil witch
  L'Kardina (Л’Кардина). He provides practical explanations and advice on how to progress
  through the game, as well as story context. He returns after the forest
  boss, following the death animation and automatic hero exit, on a separate dialogue
  screen before the next level. Use the same character and dialogue presentation.
- **Opening revision, 2026-10-20:** Use the author's original DOS story: Rufardus the
  Wise, L'Kardina's expulsion and curse of eternal night, and Edgard's departure. The
  opening is world history, with no Chicken/Key/coin checklist or elixir instructions.
  Collection and remedy explanations belong to the healer encounter; expanding that
  story is later work. Historical tablet pieces and seven ingredients are references,
  not new implemented mechanics. See [ORIGINAL_DOS.md](ORIGINAL_DOS.md).
- **Why:** A familiar guide gives continuity between encounters and helps connect the
  hero's victory to the next stage of the story. His significance extends beyond the
  optional elixir bargain; declining it does not remove his role in the story.
- **Constraints:** Do not replay progression dialogue on death/retry or change the fast
  respawn and level-only save contracts. The post-boss dialogue meaning was approved
  on 2026-10-19; no new destination or quest was added. New lore still needs agreement. See [STORY.md](STORY.md) for the character's role, agreed appearances and open
  questions; consult it when extending the narrative.
- **Tracked in:** [#84](https://github.com/jlogicgames/edgard_in_kimeria/issues/84),
  [#86](https://github.com/jlogicgames/edgard_in_kimeria/issues/86).


## D15. Two-level MVP with a finite ending

- **Status:** Accepted by the author, 2026-10-19.
- **Decision:** Play the single-room `forest-1`, then `forest-3` (now `forest-2`) with three rooms, the
  pre-boss healer and forest boss (order reconciled in [D32](#d32-forest-level-order-and-identity);
  this entry originally played the forest first). The existing death animation, automatic exit and
  guide dialogue after the boss lead to a black scrolling ending using
  `IntroScreen` and `audio/intro.wav`, with the same fade and fresh-input skip behavior
  as the opening. Localized text says Edgard defeated every enemy, freed the kingdom of
  monsters and brought light back to the world. After the ending, clear the saved run
  and return to the menu; retain settings. Future mechanics expand these two levels.
- **Why:** This is the complete playable MVP loop, with a clear beginning and ending.
- **Persistence:** D8 remains level-only. Save index 1 after the first level
  (`forest-1`); never write index 0 on final completion. See [MVP.md](MVP.md) for scope
  and validation. This supersedes the former final-level wrap behavior.

## D16. Expanded campaign, wind, ladders and carried objects

- **Status:** Accepted direction, 2026-10-20; future design, not implemented by this entry.
- **Decision:** The campaign has four stages, Forest → Swamp → Steppe → Fortress.
  Each stage contains levels; levels contain short retry rooms. One required tablet
  fragment per stage serves the goal of lifting eternal night. Ingredients and coins
  remain optional help against bosses. Wind is the Steppe's leading mechanic.
  Add vertical ladders. Wall jumping already exists in the current player;
  its role or changes in the expanded campaign remain undecided.
- **Carrying:** One object occupies one hand; sword attacks remain available.
  The same interaction command picks up and puts down. The ranged command throws
  a held object; with no held object it uses a fireball if ammunition is available.
  Throwing an object does not spend fireball ammunition or also fire after the hand
  becomes empty. Directional attack/interact arbitration is now accepted in D18
  and implemented in #95 with device feedback; ladder actions are decided in
  [D28](#d28-vertical-ladders) and implemented in #99.
- **Retry:** Ranged ammunition follows room rollback, including pickups and their
  sources, without duplication. Successful-room expenditure carries forward.
  Persistent ammunition/tablet handling on Continue still needs a separate decision;
  this entry does not extend D8's save format.
- **Planning assumptions:** Five levels per stage and five rooms per level are a
  working content model. The earlier three-to-five-minute first-learning hypothesis
  has been replaced by D19's 20-second replay / 60-second first-learning hypothesis.
  D18 subsequently accepts the coin-spending choice and double jump from the Steppe;
  crystals, higher jumps and faster sword combos remain unselected.
- **Why:** Preserve cheap experimentation while expanding the original's adventure,
  with environmental mechanics and alternative combat/traversal solutions.
- **Details:** [Campaign](GAME_DESIGN.md#campaign-structure),
  [pacing](GAME_DESIGN.md#pacing-and-duration), [player tools](GAME_DESIGN.md#player-tools),
  [economy proposals](GAME_DESIGN.md#economy-proposals).

## D17. Maintain the game design throughout development

- **Status:** Accepted documentation workflow, 2026-10-20.
- **Decision:** Keep [GAME_DESIGN.md](GAME_DESIGN.md) current as design is discussed,
  implemented and evaluated. Record accepted changes in the relevant section and
  update affected topic documents with the implementation work. Keep proposals,
  accepted direction, implemented behavior and validation evidence distinguishable.
  Date consequential decisions here and maintain topic links in the documentation index.
- **Why:** A one-time design snapshot drifts away from the game and obscures which
  rules apply. The full-campaign design and test-build contracts must remain explicit.
- **Language:** Discussion and working drafts are Russian; prepare repository
  documents in English before a commit. A commit still requires explicit author approval.
- **Details:** [Design maintenance](GAME_DESIGN.md#design-maintenance).

## D18. Directional controls, Steppe double jump and replay target

- **Status:** Accepted future direction, 2026-10-20; not implemented by this entry.
- **Controls:** Action without an interaction direction attacks with the sword;
  Down + Action picks up/puts down; Up + Action activates a mechanism. Ranged throws
  the held object, or uses a fireball when empty-handed. One carried object and
  sword availability remain as in D16. Implementation:
  [#95](https://github.com/jlogicgames/edgard_in_kimeria/issues/95), implemented 2026-10-22;
  [original contract and dependencies](DIRECTIONAL_CONTROLS.md). The author-requested
  directional revision is recorded in D30 and tracked by #175.
  **D126 (2026-11-22) reverses the Action chords above:** Up picks up and uses a mechanism, Down puts down, Action is the sword only.
- **Movement progression:** Double jump becomes available starting with the Steppe.
  Design subsequent rooms around that ability rather than an arbitrary optional
  upgrade purchase. The unlock event and exact movement rules still need design;
  the already implemented wall jump's future role remains undecided (settled by [D121](#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21): removed).
- **Economy:** Limited coins create a real choice between the healer elixir and
  extra fireballs. Do not author a surplus that buys every offered advantage.
  Prices, income, purchase limits and the resulting ranged-ammunition budget still
  need balancing. Ingredients remain recipe objects; a second currency is unselected.
- **Replay (superseded by D19):** About 40 seconds of mastered traversal between recovery points replaced
  the former 20-second required / 30-second collection targets in D3. Measure both
  routes separately; short rooms need no padding. First-time learning with failed
  attempts remains a different metric. Historical measurements retain their original
  conditions; current replay tests still check the stricter old limits on existing maps.
- **Why:** Keep attacks intentional, make double jump part of the authored puzzle
  progression, preserve meaningful spending choices and bound the cost of a late mistake.
- **Details:** [Player tools](GAME_DESIGN.md#player-tools),
  [movement](GAME_DESIGN.md#wind-and-ladders), [economy](GAME_DESIGN.md#economy-proposals),
  [pacing](GAME_DESIGN.md#pacing-and-duration).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** Up alone interacts and Down puts down, so the Up + Action and Down + Action chords go; Up and Down also climb ladders. This decision will be revised by issue [#548](https://github.com/jlogicgames/edgard_in_kimeria/issues/548).

## D19. Test a 20-second replay and 60-second first learning

- **Status:** Accepted working hypothesis, 2026-10-20; subject to playtesting.
- **Decision:** Target about 20 seconds for a mastered successful traversal of an
  ordinary room. Target about 60 seconds from first usable entrance input to the
  first successful exit, including observation, planning, failed attempts and the
  successful traversal. The successful 20 seconds are included in the 60, not added.
- **Revision:** This supersedes D18's 40-second replay target and the earlier
  3–5-minute first-learning model. Measure required and collection routes separately;
  retain historical measurements under their original criteria. Short rooms need
  no padding; hard/optional rooms and bosses require separate evaluation.
- **Evidence:** Sources support short retries and frequent recovery points, but do
  not establish 20/60 as a measured average for Celeste, TetherGeist or the genre.
  Sixty seconds is our initial hypothesis, not an inferred published statistic.
- **Validation:** Observe new players, record both metrics and deaths separately,
  and revise the targets from evidence. These are authoring targets, not timers
  or penalties. The provisional 100-room model now implies about 100 minutes of
  first learning before any separately counted activities, not the previous 5–8h20.
- **Why:** Keep retries cheap while giving the player time to read and learn a room.
- **Details:** [Pacing](GAME_DESIGN.md#pacing-and-duration),
  [measurement protocol](ROOMS.md#replay-budget-70),
  [research references](GAME_DESIGN.md#research-references).

## D20. Mechanics MVP before campaign production and playtests

- **Status:** Accepted development sequence, 2026-10-20; detailed roadmap is a working plan.
- **Decision:** First build a mechanics MVP covering the four stages on small
  prototypes. Then build the full campaign and conduct the first external playtests;
  release completion and acceptance follow. The existing two-level test MVP is the
  starting baseline, not evidence that the new mechanics MVP is complete.
- **Scope:** Prototype checks and author trials still happen during mechanics work.
  First external learning/pacing playtests begin in the campaign phase on a coherent
  playable section; the plan does not require producing all provisional 100 rooms first.
  Dates and final content counts remain open until prototypes and measurements inform them.
- **Why:** Validate each stage's gameplay before scaling content production, then
  use player observations to refine learning, difficulty and campaign scope.
- **Details:** [Roadmap](ROADMAP.md), [mechanics MVP](ROADMAP.md#mechanics-mvp),
  [campaign and playtests](ROADMAP.md#campaign-and-playtests).


## D21. Remake and remaster preserving the original artist's style

- **Status:** Accepted by the author, 2026-10-22.
- **Decision:** Make a more beautiful version of the original, with more colors,
  finer detail, less grain and more natural illustration. Preserve the original
  artist's style, recognizable faces, silhouettes and characteristic palette family
  consistently across the many images still to be produced.
- **Current baseline:** Rework Edgard and the healer with a palette of up to 256 colors,
  detailed transparent source masters and smoothly rendered 256 × 256 portrait exports.
  This supersedes the earlier coarse 64 × 64 / tiny-palette NES treatment for these
  illustrations. Existing gameplay sprites are not replaced by this portrait revision.
- **Continuity:** Use the supplied DOS originals for identity and the remaster masters
  as style references; retain exact prompts and export settings. Review each final
  artwork revision at game size separately from automated checks.
- **Details:** [Art direction](ART_DIRECTION.md), [portraits](PORTRAITS.md),
  [original references](ORIGINAL_DOS.md).


## D22. Native world pixels and separate detailed HUD icons

- **Status:** Explicit author correction, 2026-10-22.
- **Decision:** World art keeps the existing tiny, limited-color pixel style with
  crisp boundaries and no smoothing. New small objects use 8×8/8×16/16×16 frames
  and at most 16 entries including binary transparency. D21's detailed portrait
  finish is not the world sprite baseline.
- **HUD:** Separate 128×128, up to 256-entry illustrated icons may show the same
  objects with more detail. The world chicken and the HUD chicken keep the same
  cooked-food identity, while their resolutions and finish differ.
- **Presentation (clarified 2026-10-23, D24):** All item teaching is contextual and
  repeatable throughout the entire first Forest room, including while carrying.
  The earlier 320×144 area, one-time and 50 px limits are superseded.
  Text fades and slides upward
  through its normal local position. The earlier hidden carried-stone presentation
  is superseded by D23: every carried object must be visible in the front hand.
  The torch's animated free-front-palm attachment remains the positioning baseline.
- **Details:** [Art direction](ART_DIRECTION.md), [directional actions](DIRECTIONAL_CONTROLS.md).

## D23. One visible carried object, with no separate pocket

- **Status:** Explicitly accepted by the author, 2026-10-23: “Выбираю один слот.” **Amended by
  [D168](#d168-the-hero-is-hero-knight-2-recoloured-to-edgard-mirrored-for-the-other-facing-706-2026-11-29-amends-d79-d23-d82):**
  the object is held forward in the free hand (the sword stays in the other), also airborne and during an attack.
- **Decision:** The hero has exactly **one carryable slot** shared by stones,
  portable torches and other movable puzzle objects. Its object is always visible
  in the animated front hand, in front of the hero. A stone does not occupy a
  separate hidden pocket; stone plus torch cannot be carried simultaneously.
- **Controls:** Keep the existing pickup/place and ranged-throw rules. With an
  object held, Ranged throws that object; empty-handed it can spend a fireball.
  Sword melee, normal movement and jumping remain available while carrying.
  No slot selection, swapping command or second-slot priority is introduced.
- **Why:** Visible carrying communicates what the hero has without remembering
  a hidden state. One slot preserves a meaningful puzzle choice: which tool to
  bring, where to leave it and when to retrieve it. Two slots would remove some
  of these choices, potentially simplifying light-plus-stone obstacles, while
  adding ambiguity to throwing, placement, full-slot pickup and teaching across
  keyboard, gamepad and touch. Additional inventory management is not the aim
  of the current arcade puzzle-platforming design.
- **Rejected alternative:** A pocket stone plus a hand torch, with two HUD slots.
  This is not a presentation-only change: it permits simultaneous tools and
  requires different command/state rules and puzzle balancing. Hiding a stone
  in the renderer is not a reason to create this mechanic. A future proposal
  should demonstrate a concrete authored puzzle need and explicitly revise D23;
  do not reopen the decision merely because the item is hard to see.
- **Scope:** Recipe ingredients, coins and fireball stock keep their separate
  existing inventory/resource rules; they do not consume this carryable slot.
  A HUD icon may mirror the held object without creating another slot. Current
  room ownership remains: secured tools resume on collection return, death rolls
  back to the latest secured state, and a held tool is released onto safe support
  before forward exit. This decision adds no cross-room transport or save fields.
- **Implementation status:** One-slot input/state and visible front-hand carrying
  for both stone and torch are implemented (2026-10-23). Both use the player's
  foreground pass and animated palm attachment. A carried-item HUD icon is not
  implemented by this change; it remains optional presentation.
  The four carrying criteria in #97 were verified on 2026-10-25 against PR #154
  and secured-state retention in PR #165; see the
  [acceptance evidence](DIRECTIONAL_CONTROLS.md#carrying-acceptance-97).
- **Details:** [Carrying model](GAME_DESIGN.md#one-visible-carryable-slot-d23),
  [current behavior](DIRECTIONAL_CONTROLS.md), [room lifecycle](ROOMS.md),
  [mechanics MVP](ROADMAP.md#mechanics-mvp).

## D24. The whole first room teaches, including mechanisms while carrying

- **Status:** Explicit author correction, 2026-10-23.
- **Decision:** The entire first Forest room is the tutorial scope for contextual
  item/mechanism instructions, at all positions and heights. Use active room/level
  identity, with no separate 320×144 rectangle or fixed travel-distance budget.
  Instructions remain repeatable after death and on collection
  return to this room; subsequent rooms and levels omit these teaching labels.
- **Revised (#195, 2026-11-04, see [D33](#d33-the-forest-0-tutorial-level-and-map-authored-hints)):**
  the "first room" rule is now a map-authored **hint zone** (`Hint` object with `controls`),
  not a room index or level name. `tutorialRoom` and `Level.tutorialHintsActive()` are gone.
  Every behavior below is unchanged inside such a zone and absent outside it. Today the only
  `controls` zone is `forest-3` (now `forest-2`), room 0 (whole room); the control lessons are meant to move to
  `forest-0`'s lesson rooms as those tickets (#186, #196–#200) land, after which that zone is
  removed from `forest-3` (now `forest-2`) and this entry is closed.
- **Closed (2026-11-17, [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376), D72):** the control lessons now live in `forest-0`'s lesson rooms, so the practice
  stone, carryable torch, practice lever and torch, and the ladder (objects 116-119, 123, 124) are removed from
  `forest-2` and its `controls` zone (Hint 126) is removed with them; `forest-entry` is split at x 736. The behaviour
  below is unchanged inside any `controls` zone; its tests run on the fixture
  `core/src/test/resources/tiles/practice-test.tmx`.
- **Carrying:** Holding the one stone/torch slot must not hide a usable mechanism's
  instruction. Near a lever, show Up + Action and its current Turn on/Turn off
  action together with any still-active Put down/Throw reminder. Place this combined
  label by the visible lever rather than at the earlier pickup point. Elsewhere,
  retain the carrying label's pickup anchor. Mechanism lessons remain available
  even after that pickup's carrying reminder has ended.
- **Pickup reminder lifetime (clarified 2026-10-23):** Show Put down/Throw at each
  new pickup in the first teaching room. Keep the world anchor fixed while the
  player moves within the camera's dead zone. As soon as camera following begins
  to scroll the room-clamped view, fade/slide this reminder out once for that
  pickup; stopping or returning must not revive it or pin it to the viewport edge.
  A new pickup arms it again, including retries. Use camera movement, not distance
  walked, facing, screen shake or scripted respawn pans: movement against a clamped
  room edge may leave the camera still. This is per pickup, not a global learned flag.
  Existing fade/slide timings remain unchanged.
- **Why:** The first room exists for learning. A hidden rectangle suppresses
  instruction without communicating why, and carrying does not make a switch
  unusable. Teaching only placement/throwing in that situation hides a valid action
  and prevents the player from learning how their tools work together.
- **Scope:** Reach, trigger eligibility, the one-slot model and action bindings are
  unchanged. Context determines which instructions appear; whole-room scope does
  not mean showing every instruction continuously. Device-specific button labels
  and target brackets remain available outside the teaching room.
- **Validation:** Check both handedness layouts, stone and torch, state changes,
  first-room positions beyond the former rectangle, retries/collection returns and
  suppression in later rooms. Scripted checks do not replace novice playtests.
- **Tracked in:** [#131](https://github.com/jlogicgames/edgard_in_kimeria/issues/131),
  [author clarification and playtest checks](https://github.com/jlogicgames/edgard_in_kimeria/issues/131#issuecomment-6360805528),
  [directional actions](DIRECTIONAL_CONTROLS.md), [room authoring](ROOMS.md).
- **Amended by [D154](#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111) (2026-11-27):** the carrying reminder still ends when the camera starts to scroll, and vertically that is now
  later: a jump from the floor no longer scrolls.

## D25. Standing look with delayed vertical inspection

- **Status:** Superseded by [D111](#d111-look-up-and-down-are-removed-the-camera-no-longer-pans-for-a-look-d25-d29-superseded-513), 2026-11-20 (was: accepted by the author, 2026-10-23; distance/timing are initial tuning values).
- **Decision:** Up/Down alone while stationary and grounded immediately replaces idle
  with a registered static head-up/head-down sprite. After 0.3 seconds, ease the camera
  over 1 second: 100 logical pixels up or 150 down. Permit the full offset beyond current vertical room bounds
  and even with the hero outside the view, as explicitly requested during tuning.
  Release or another action restores the ordinary camera smoothly over 0.2 seconds, matching the restored idle pose.
  A reversed direction starts a fresh hold: normally 0.3 s, or 1 s when a
  reachable pickup/usable mechanism is available. Select this delay at hold start;
  carry-only reminders do not extend it. Movement, jump, sword,
  directional interaction, ranged, climbing and UI/room ownership take priority.
  Held input across UI/layout boundaries cannot begin a new inspection until released.
- **Why:** Short directional taps and interaction chords must not drag the camera.
  A visible pose acknowledges the hold immediately, while the delay distinguishes
  deliberate inspection. The current 368 px rooms barely exceed the 360 px viewport;
  an explicit vertical-only exception to the normal room camera clamp is necessary
  for a useful peek. Horizontal room limits, transitions and collision remain unchanged.
- **Tracked in:** #95 author follow-up; ladder behavior remains #99. Details and
  validation: [directional controls](DIRECTIONAL_CONTROLS.md).

  Current author tuning: 100 px up, 150 px down; 0.3 s delay, 1 s travel,
  0.2 s return after release (2026-10-23).

  Author correction: releasing Up/Down restores idle immediately; return the camera
  in 0.2 s so the view agrees with the hero's restored gaze (2026-10-23).

  Author clarification: while standing at a pickup/activation target, wait 1 s
  before inspection so its directional interaction can be entered first.

  **2026-10-26 interaction-focus update:** When Up/Down selects an eligible mechanism
  or carryable and its interaction outline is visible, that target owns the vertical
  input. Standing inspection is suppressed for as long as the outline remains visible;
  if an inspection was already underway, cancel it and return the camera to its ordinary
  target using the existing 0.2-second return.

<a id="d26-observe-plan-before-committing"></a>

## D26. Observe and plan before committing

- **Status:** Accepted for the full campaign, 2026-10-24.
- **Decision:** Edgard in Kimeria is a puzzle-platformer where the player should
  first observe the room, infer how its obstacles and mechanisms work, then choose
  when and how to act. One-shot supports, switched mechanisms, moved tools and
  other secured world changes remain as played during the live Level. Their state
  can change later searches for secrets and optional ingredients; this is an
  intentional source of planning, consequence and replay variety.
- **Authoring contract:** Mandatory exits, bosses and required future tablet
  fragments must remain reachable without a forced Restart Level from every
  reachable secured state produced by supported player actions, including after
  one-way or mutable-object consequences. Optional secrets and ingredients may
  become unavailable until Restart Level. Before an irreversible action, the
  one-shot behavior and its meaningful consequence must be legible to an attentive
  player. A hidden trap is not made fair by the presence of a reset button. Do not
  clear or rearm objects merely to pass a route gate; author and verify routes under
  the retained state.
- **State boundary:** Forward room exits and healer entry/collection returns
  secure the current room. Death restores the latest secured mutable-object state
  on a revisit and authored state on the first visit. Restart Level rebuilds the
  level from its authored state and restores level-entry inventory under existing
  rules. Continue after closing the game still starts the saved level from its
  beginning; this decision adds no object persistence to disk. Ordinary death and
  room retries remain distinct from the optional full-level reset cost.
- **Why:** A player who studies a space and chooses a risk should feel that choice
  shape later exploration. Retaining a changed world supports richer puzzles and
  more interesting searches, while clear signals and an unblocked mandatory route
  keep consequence fair. The desired feel is “look around and think, then jump,”
  not trial-and-error through hidden traps. A full Restart Level to recover a missed
  optional reward is a deliberate cost of that choice, not the routine death-retry
  loop or a substitute for the short replay targets.
- **Scope:** This does not change death's secured rollback, Restart Level,
  Continue/save boundaries, the 20-second mastered replay target or 60-second
  first-learning hypothesis. It introduces no UI, controls, mechanics or geometry.
- **Implementation status:** The design rule applies to the whole campaign.
  Runtime retention is tracked in #158; acceptance for each campaign map is
  verified separately.
- **Amended by [D183](#d183-after-repeated-deaths-in-the-boss-fight-without-the-elixir-the-healer-offers-the-way-back-763-2026-12-02-amends-d26)
  (#763):** the one return the healer offers after repeated deaths in the boss fight rebuilds every room's mutable world as authored
  (secured loot and killed monsters stay); every other return and death keeps the rule above.
- **Details:** [Campaign design](GAME_DESIGN.md#observe-plan-and-commit-d26),
  [room-authoring contract](ROOMS.md#puzzle-platformer-authoring-contract-d26),
  [state boundaries](HEALER.md#state-policy), [#158](https://github.com/jlogicgames/edgard_in_kimeria/issues/158).


## D27. Three held fireballs and rare single-charge refills

- **Status:** Accepted by the author, 2026-10-25 (#98); implemented in PR #168,
  merged on 2026-10-25.
- **Decision:** Keep the test run's initial stock at three and cap held stock at
  three. Carry the remainder between levels. This replaces the tentative “three
  uses per stage” assumption with a capacity rule: authored refills can permit
  more than three shots over a stage, while keeping no more than three at once.
- **Pickups:** Place one before the first level's boss-room entrance and one above
  a moving platform in the second level. Body contact grants exactly one charge.
  At full stock, retain the pickup and show a local full-inventory message using
  the existing torch/lever hint animation, in every room. Ammunition remains
  separate from recipe artifacts and the one visible carryable slot.
- **HUD:** Three fixed icons at the top right, no number; missing charges are
  darkened. Preserve development FPS spacing and separate world/HUD artwork.
- **Recovery:** Record authored refill IDs with room pickups; roll provisional
  stock and identity back together on death, retain secured identities on healer
  returns, and restore entry stock/authored objects on Restart Level. No save fields.
- **Why:** Make scarce ranged capacity readable at a glance, offer a deliberate
  optional jump reward and pre-boss replenishment, and avoid wasting full-stock
  pickups or farming charges through room returns. Required routes need no shots.
- **Details:** [Rules and audit](DIRECTIONAL_CONTROLS.md#fireball-refills-98),
  [placements and route evidence](ROOMS.md), [gameplay](GAMEPLAY.md).

## D28. Vertical ladders

- **Status:** Accepted and implemented for the Mechanics MVP, 2026-10-25 ([#99](https://github.com/jlogicgames/edgard_in_kimeria/issues/99)).
- **Amended by [D179](#d179-on-a-ladder-an-analog-stick-lets-go-only-when-it-points-sideways-750-2026-12-01-amends-d28)
  ([#750](https://github.com/jlogicgames/edgard_in_kimeria/issues/750)):** an analog stick releases the ladder only when it
  points clearly sideways.
- **Decision:** A ladder is an authored `Ladder` rectangle, one 16 px frame wide and a whole
  number of 16 px frames tall. Its top edge is a one-way support where the hero can stand;
  its bottom edge is where the hero steps off. The ladder passes through any one-way platform
  at its top; while attached the hero ignores terrain, so authors must put support at both ends.
- **Entering:** Held Up takes hold of a ladder whose rungs the hero's body centre is over, from
  the ground or in the air, once the feet are more than 2 px below the top surface. Held Down
  takes hold from the top surface. From a grounded intermediate platform at least one third
  down the ladder, either direction takes hold; on the upper span and in the air, only Up does.
  At the bottom, only Up does. The hero is centred on the rungs and gravity and horizontal movement stop.
  Up/Down held with Action, or released out of a chord, never enters.
- **Climbing:** Up/Down climb at 70 logical px/s, and the pose holds still while the hero does.
  The climbing animation advances only while Up/Down moves the hero. Left/Right releases the
  ladder and resumes normal horizontal movement; leaving the ladder returns to the normal movement
  animation. Reaching the top or bottom steps off onto that surface.
- **Jumping off:** A fresh Jump press lets go with a 0.7× hop; the held horizontal direction
  carries the hero away as in any airborne jump. A released ladder is ignored for 0.25 s so
  a held Up cannot snatch it straight back.
- **Actions while attached:** Ranged works (throw a held object or spend a fireball) and keeps
  the grip. Up + Action still operates a mechanism in reach. The sword and pick up/put down
  need footing and do nothing, matching D4's rule that the sword is not used in the air.
  Carrying changes nothing else: a held object stays in the front hand.
- **Interaction priority:** An Action chord owns its Up/Down. While Action is held the vertical
  input is zero, and it stays spent until released, so one press can climb or operate, never both.
  Releasing Action while still holding Up does not climb; press Up again.
- **Teaching:** Only the first Forest room teaches ([D24](#d24-the-whole-first-room-teaches-including-mechanisms-while-carrying)):
  beside a ladder's rungs the hint reads `Up: Climb`; at a grounded intermediate platform it shows
  separate `Up: Climb` and `Down: Climb down` lines; from its top surface it reads
  `Down: Climb down`. Hints use the active
  device's label. A pickup or mechanism hint takes precedence. Nothing is shown once attached,
  and later rooms do not repeat it.
- **Why:** Clear, rule-of-thumb arbitration; Action and vertical input already share one chord
  language (D18), so the ladder needed a rule for who owns Up/Down. Sideways exit is deliberate
  through Left/Right; Jump remains the deliberate hop away from the ladder.
- **Not decided:** Double jump on ladders (#110), wind on ladders (#108/#109), and a dedicated
  climbing animation: the existing raised-arms
  pose is reused until the author supplies art.
- **Details:** [Directional controls](DIRECTIONAL_CONTROLS.md#ladders-99), [room authoring](ROOMS.md#ladder-practice-revision-99) and the [toggle ladder update](ROOMS.md#toggle-ladder-update-2026-10-26).

## D29. Interaction outline takes priority over standing look

- **Status:** Superseded by [D111](#d111-look-up-and-down-are-removed-the-camera-no-longer-pans-for-a-look-d25-d29-superseded-513), 2026-11-20, the look it yielded to is gone (was: accepted by the author, 2026-10-26). The interaction target and its eligibility are unchanged.
- **Decision:** When Up/Down selects an eligible mechanism or carryable and the game draws
  its interaction outline, suppress standing look and vertical camera inspection until that
  outline disappears. If inspection was already active, cancel it and return to the ordinary
  camera target with D25's existing 0.2-second easing. The outline and its usable target retain
  the same interaction eligibility.
- **Why:** The highlight tells the player which object will receive Action. Vertical camera
  motion during that selection makes the target and hint drift while the player is deciding.
- **Details:** [Standing look](#d25-standing-look-with-delayed-vertical-inspection),
  [directional controls](DIRECTIONAL_CONTROLS.md#standing-look-updown-removed), and
  [gameplay controls](GAMEPLAY.md#controls).
- **Note, D82 (#338):** the outline is now the fairy guide's glow, glints and fairy. Look suppression still keys on
  the same selection (`Player.interactionFeedbackTarget()`), so this rule is unchanged.

## D30. One direction for pickup and mechanism interaction

- **Status:** Implemented 2026-10-26 ([#175](https://github.com/jlogicgames/edgard_in_kimeria/issues/175)).
- **Decision:** Up + Action is the single affirmative interaction chord. With an empty hand,
  it picks up a selected nearby carryable or activates a selected mechanism. With an object
  held, it remains available to activate a mechanism. Down + Action only places/drops the
  held object; with an empty hand it does nothing. Plain Action remains the sword, and
  Ranged keeps its throw/fireball behavior.
- **Selection and feedback:** When both a pickup and mechanism are eligible, select the
  nearest target across both types, with the smaller Tiled object ID breaking equal-distance
  ties. The outline and contextual hint must identify the target that Up + Action will affect.
- **Compatibility:** Preserve the existing pickup reach, placement checks, single carry slot,
  trigger behavior, and directional-input suppression across keyboard, gamepad, touch and
  both handedness layouts. Update About text, contextual labels, touch labels and all
  localization catalogs with implementation.
- **Why:** Pickup and mechanism use are both interactions; assigning both to Up + Action
  gives the player one consistent direction for acting and leaves Down + Action as the
  explicit put-down command.
- **Details:** [Interaction contract](DIRECTIONAL_CONTROLS.md#interaction-controls-175),
  [gameplay controls](GAMEPLAY.md#controls), and [#175](https://github.com/jlogicgames/edgard_in_kimeria/issues/175).
- **Note, D82 (#338):** "the outline" in this decision is now the fairy guide (glow, glints, fairy); it identifies
  the same nearest target with the same tie-break.
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the one direction for pickup and mechanism interaction becomes the Up key alone (no Action chord); a placement rule keeps interactive objects away from ladders. Reversed by [D126](#d126-up-and-down-interact-no-two-button-chords-548-2026-11-22) (#548, implemented 2026-11-22).

## D31. Forest uses linked route reconfiguration

- **Status:** Accepted direction, 2026-10-26 ([#102](https://github.com/jlogicgames/edgard_in_kimeria/issues/102)).
- **Decision:** Forest's leading mechanic is route reconfiguration through visible
  linked mechanisms. Levers change traversal supports--including ladders, bridges,
  platforms and obstacles--so the player can observe a connection and its consequence,
  then choose when to change the route. A lever is not an end in itself; Forest rooms
  must create route or timing decisions rather than repeat identical nearby activations.
- **Scope:** Ladders, carrying and throwing remain shared tools that may vary an
  interaction, not separate mandatory Forest mechanics. Portable light remains the
  proposed distinct mechanic for Fortress. The current toggle ladder is a technical
  atom, not proof of a complete Forest prototype. Remote/throw activation and
  object-specific recovery rules remain open until prototyping resolves them. **One-shot
  versus reversible (resolved by the author's decision of 2026-11-15, [D67](#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15)):**
  linked levers stay reversible toggles; a one-shot support (an existing falling platform)
  guards an optional reward, so spending it loses the reward until Restart Level while the
  mandatory exit stays reachable.
- **State contract:** D26 applies to every linked route change. From every secured
  state created by supported actions, mandatory exits, bosses and required fragments
  remain reachable without Restart Level. An optional reward may become unavailable
  until Restart Level only when the consequence is legible before the commitment.
- **Why:** This gives Forest a coherent puzzle-platforming identity: inspect the
  space, understand a visible relationship, then act precisely. It develops the shared
  tools without making the stage a series of lever presses or overlapping Fortress light.
- **Next check:** #103 must test introduction, variation and a readable optional
  consequence; #104 must establish that combining the route change with a familiar
  enemy or hazard creates a new decision while keeping a zero-fireball required route.
  **#104 built ([D68](#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15), 2026-11-15; automated tests, then the author's play-through of 2026-11-17):** the first two layouts did not add enough (a guard alone on the floor added no risk; a guard at the top of the ladder was a 0.1 s reflex that paid nothing at a full stock); the third puts a spore puffball's cloud over the places where the sword reaches the guard, so melee is a timed risk with a visible telegraph, and the roof route is the safe alternative. The author accepted the room as it is after the play-through of 2026-11-17 (see D68).
- **Details:** [Forest design](GAME_DESIGN.md#forest-linked-route-reconfiguration),
  [D26](#d26-observe-plan-before-committing), and [roadmap](ROADMAP.md#12-forest).

## D32. Forest level order and identity

- **Status:** Accepted, 2026-11-04 ([#194](https://github.com/jlogicgames/edgard_in_kimeria/issues/194)); `forest-2` was open then and is settled by [D51](#d51-forest-3-renamed-forest-2-the-bomb-stays-a-separate-trap) (2026-11-06): the boss level `forest-3` below is now named `forest-2`.
- **Decision:** The intended Forest order is `forest-0` (tutorial, no monsters, hints everywhere)
  → `forest-1` → (`forest-2`?) → `forest-3` (the boss level, formerly `forest`; now `forest-2`, D51). The boss level
  is renamed `forest-3` (`assets/tiles/forest-3.tmx`, now `forest-2.tmx`). **Open question:** whether `forest-2`
  exists is not decided here. `forest-0` was added by #195 (D33): `KimeriaGame.LEVEL_NAMES` is
  `forest-0`, `forest-1`, `forest-3` (now `forest-2`); saves are a zero-based index into that list (0 = `forest-0`,
  1 = `forest-1`, 2 = `forest-3`, now `forest-2`). Before #195 the list was `forest-1`, `forest-3`. This reconciles earlier docs (D15 and others), which said the forest
  was played first: the code order had been `forest-1` then `forest` since #193.
- **Level configuration, not names:** game logic never tests a level's name. Map-level
  properties in the TMX configure it: `fireflies` (count), `healerBeforeBoss` (true when a healer meets
  the player before the boss room) and `ingredients` (healer recipe artifacts, e.g.
  `CHICKEN,KEY`). The post-boss flow keys on the level having a boss encounter.
- **Why:** A tutorial level and further Forest levels need the same mechanisms without
  inheriting behavior from the name `forest`.

## D33. The forest-0 tutorial level and map-authored hints

- **Status:** Accepted, 2026-11-04 ([#195](https://github.com/jlogicgames/edgard_in_kimeria/issues/195)); revises D24.
- **Decision:** `forest-0` is the first level: six long rooms (1280 px; since shortened, see the lesson rules D34-D40), no monsters (hazards only in the last room, D40),
  each a plain corridor with a safe entrance and a clear exit; the last room ends with the usual
  `Checkpoint` level exit. *Note (#200): the rooms were later shortened and the last room is 720 px with a falling platform and a bomb, see [D40](#d40-the-tutorial-traps-lesson-rule).* The rooms are reserved, in order, for one lesson each (room property
  `lesson`): `lever` (#186), `ladder-bridge` (#196), `wall` (#197), `moving-platform` (#198),
  `thrown-stone` (#199), `falling-platform` (#200, was `existing-traps`, renamed in #377). Each lesson ticket fills only its room.
- **Hints are authored in the map.** An object layer `Hints` holds `Hint` rectangles inside one
  room. Property `message` names a `Msg` key (shown at the zone: centred on it, 30% down it; see Hint presentation)
  and/or `controls=true` turns on the contextual pickup/lever/ladder instructions of D24 while the
  hero's body is inside. A bad key, an empty zone or a zone crossing a room boundary fails the level
  load. Zones are stateless, so hints repeat after death, Restart Level and returns, and a level
  with no `Hints` layer (`forest-1`) shows none. The fireball-stock-full message is status
  feedback, not tutorial, and is unchanged. Texts live in the five `assets/localization` catalogs.
- **Hint presentation (#206):** a message hint is drawn about 45% down its zone (mid-screen, above the
  standing hero's head; moved to 30%, higher up, by #211), not at the room's top edge. It is held back until the hero has stayed in the zone for
  0.35 s (#209; was 0.8 s, which made it appear after the player had walked past the object), then fades in over 0.45 s while sliding up from 22 px below with a small overshoot, so it draws the eye
  instead of sitting on screen from the first frame. Controls-zone labels (pickup, lever, ladder) and the
  fireball-stock message stay immediate and show alongside it. Leaving before the delay shows nothing and restarts the wait (a gap under 0.25 s is forgiven, so boundary jitter does not restart it). **Linger and hysteresis (#209):** a shown message stays 2.5 s after the hero leaves its zone, is cancelled back to full opacity if the hero returns, and is not replaced by another tutorial message before it has been up 0.7 s; a message replacing a shown label crossfades in without a new appear delay (only a first message waits it out). **Two channels (#211, supersedes the #209 rule that an immediate label replaces a lingering message):** the zone message and the immediate contextual label (pickup, lever, mechanism, ladder, controls, fireball-full) are separate channels, each with its own `HintTransition`, and are drawn at the same time. A contextual label never hides, replaces, resets or delays the message, so the lever's "Up + Action: Turn on - Lever" shows below the zone text instead of in its place; the contextual label keeps its immediate behaviour. `Player.zoneHint()` (position only: it does not depend on attacking or direction conflicts) feeds the first channel, `Player.contextHint()` the second. **Layout (`HintLayout`):** the message never moves: it sits 45% down its zone (near the screen's middle, #206; #211 had raised it to 30% so a label above a hero on the exit ledge fits under it, which was reverted: the label is lowered instead), growing upward, pinned by `DirectionalActionsTest`. The contextual label keeps its anchor (by the object or above the hero's head, growing upward) unless that would leave less than a 24 px gap below the message's bottom (larger than the message's 22 px slide-in, so even its faint start cannot touch a shown label); then the label is lowered to 24 px under it. The reservation depends on the message being present (requested, pending or lingering), not on its opacity, so nothing jumps when a label crossfades ("Turn on" to "Turn off") or the message fades. Checked at floor, jump apex, ledge, climbing height, ladder raised and lowered, camera 0 and 8 px, and the widest label of every language for keyboard, gamepad (both handedness) and touch wording (`LadderLessonTest`, `LeverLessonTest`, `LocalizationLayoutTest`). The one case not avoided is a hero airborne or climbing right under the message (within about 60 px, e.g. the ladder climb), where the 24 px gap leaves no room and the lowered label may touch the top of the hero's hitbox by up to about 6 px; a hero on the floor is never crossed. Death, checkpoint and victory clear a lingering label (the HUD clears it when the hero cannot fight). **Zones start well before the object** they explain, and the approach is long enough that a continuous walk sees the message fully visible for about 1 s before the object is in reach (`HintLeadTest`). The HUD feeds the timer frame times clamped to 0.05 s, so a load hitch cannot skip the delay.
  Timing lives in `HintTransition` and is unit-tested headlessly. Alternatives such as torches above the hint were rejected.
- **forest-3 (now forest-2) room 0:** keeps its control lessons for now through one `controls` zone covering the
  room, so playtested behavior is unchanged. Moving them to `forest-0` is the lesson tickets' job. (Done: the zone and
  the practice objects were removed on 2026-11-17 by [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376), see D24.)
- **Saves:** the save stays a bare level index, so inserting `forest-0` at the front would shift
  it. A new `level-order` preference stamps saves written since #195; a save without it is read as
  the old order (0 = `forest-1`, 1 = `forest-3` (now `forest-2`)) and shifted by one, so Continue lands on the
  same level. New Game and the ending remove both keys.
- **Why:** The tutorial needs hints that belong to rooms and objects, are authored by level
  designers in Tiled, and can be removed in later levels without code changes.
- **Author acceptance (2026-11-05):** the author played the whole tutorial on desktop (keyboard only) and checked the web build; all six rooms, both healer dialogues and the transition into forest-1 were checked with no remarks. Not checked in that session: gamepad, touch controls, native-speaker quality of de/pl/uk/be. No novice playtest (#129–#131). On 2026-11-06 the author reported a desktop keyboard and gamepad check in both layouts (build and rooms not stated); touch, translations and novice playtests remain open. Details: [ROOMS.md](ROOMS.md#author-acceptance-of-forest-0-2026-11-05).
- **Earlier note (superseded by the acceptance above for the desktop and web play):** at #195 the rooms were empty placeholders without a human playtest; the #206 animation and hint height and the #211 two-channel layout were checked headlessly only (anchors and font metrics).

## D34. The tutorial lever lesson rule

- **Status:** Accepted, 2026-11-04 ([#186](https://github.com/jlogicgames/edgard_in_kimeria/issues/186)); first lesson room of D33.
- **Decision:** The `forest-0-lever` room teaches exactly one new element: a lever that **toggles** a
  linked torch (dark at start, `Intensity` 0) on and off, any number of times, with Up + Action (D30).
  The effect is a light and flame beside the lever, visible from it and from the approach. It is
  **decorative and never gates the route**: the exit is reachable with the lever off, on, after death and after
  Restart Level (D26 holds trivially). Operating it is encouraged by hints, not forced.
- **Recovery:** the room is not secured until its exit is taken, so death/room retry returns the torch to its
  authored dark state; Restart Level rebuilds it dark. (A later visit to a secured room would keep the lit state,
  per D26.) No lever is one-shot in the tutorial.
- **Length (#206, #209):** after playtests the room is 576 px (was 768 after #206, 1280 before): lever at x=376, torch at x=456, exit at x=512; the lever message zone starts 216 px before the lever. Later rooms moved 192 px left (#209).
- **Hints:** one `controls` zone over the whole room (live lever instruction near the lever) plus three
  position-only message zones that tile it: walk (before the lever), "this lever lights the torch and puts it
  out" (around lever and torch), "the exit is ahead; the lever works any time" (after). Message zones cannot see
  object state, so each text is true with the torch lit, dark, or the lever never touched.
- **Why:** a reversible, route-independent first lesson lets a novice experiment safely and read cause and effect
  before ladders, walls and platforms (which reconfigure the route) arrive in later rooms.
- **Not verified:** no novice playtest (#129–#131); the mastered route (walk, operate, exit) was measured headlessly.
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the forest-0 lever stops driving the decorative torch and drives another visible mechanism, still with no gating; amended by [D127](#d127-the-tutorial-lever-drives-a-lift-not-the-torch-amends-d34-549-2026-11-22) (#549, implemented 2026-11-22).

## D35. The tutorial ladder lesson rule

- **Status:** Accepted, 2026-11-05 ([#196](https://github.com/jlogicgames/edgard_in_kimeria/issues/196)); second lesson room of D33, after D34.
- **Decision:** `forest-0-ladder` (704 px) teaches exactly one new element: a lever that **toggles a retracted ladder**
  down and up (D28 toggle ladder, Up + Action per D30). The ladder starts raised, hanging y 96–208 with its foot 112 px
  above the floor (a jump reaches about 58 px, and a ladder is grabbed in the air only when the body overlaps its rungs,
  so no jump reaches it). The exit stands on a 112 px ledge (top y=208, plain collision, not a wall-jumpable `Wall`) whose
  edge meets the lowered ladder's top; there is no other way up. The lever is on the floor 200 px left of the ladder
  and linked by Tiled `target` (`check_tiled_links.py`); the lowered ladder reaches the floor (about 0.7 s at 160 px/s).
- **Ladder, not bridge:** the engine already animates a lever-linked `Ladder` (D28), snapshots it for room retry, and mirrors
  its state on the lever sprite. A bridge or drawbridge would need a new mechanism or a re-skinned Escalator. A wall/ledge
  obstacle rather than a pit keeps the room free of falling hazards: no death trap, so no new death rule to teach.
- **Interaction:** Up + Action at the lever, then Up at the ladder's rungs; the controls hint zone supplies the live labels.
  The lever prompt reads "Turn on/off - Lever" (the lever's on state, handle right since #413, means ladder lowered).
- **Recovery / D26:** the lever is reachable only from the floor and is never in reach from the ledge or the ladder (the
  hero cannot pull it while climbing), so the ladder cannot be raised under the hero. Dropping off the ledge or ladder lands
  on the floor with the lever in reach, so every reachable state can lower (or re-lower) the ladder. Death / room retry restores
  the authored retracted ladder (the room is unsecured until the exit is taken); Restart Level rebuilds it. The lever toggles;
  it is never one-shot.
- **Hints:** one `controls` zone over the room plus three position-only message zones: lever (lowers *and raises* the ladder), ladder
  (climb it when it is down), exit (ahead, up on the ledge). Each is true in either ladder state.
- **Length (#196, #209):** 704 px (was 768): the exit ledge shrank from 384 to 224 px and the approach before the lever grew by 96 px so the lever message is readable before the lever is in reach; ladder and ledge-top geometry (jump margins) are unchanged, RoomStart moved to x=624, lever x=824. Later rooms moved a further 64 px left (256 px with the lever room's 192 px, #209); the climb message zone starts 128 px before the ladder.
- **Not verified:** no novice playtest (#129–#131); not seen in the running game when written, later covered by the author's desktop and web play-through of 2026-11-05 (see D33); the route, jump-reach and hint
  coverage are measured headlessly (`LadderLessonTest`, mastered route about 6.9 s).

## D36. The tutorial wall lesson rule

- **Status:** Accepted, 2026-11-05 ([#197](https://github.com/jlogicgames/edgard_in_kimeria/issues/197)); third lesson room of D33, after D34 and D35.
- **Decision:** `forest-0-wall` (640 px) teaches exactly one new element: a lever that **raises and lowers a wall** blocking the corridor. The
  wall is the existing vertical `Wall` Actionable (48×96 px, `movement`=vertical, 1.5 s, as in `forest-1`), starting lowered on the floor, taller
  than a jump (about 58 px) and not wall-climbable, so nothing but the lever gets the hero past it. Raised, it leaves a 96 px gap under it. The lever
  is on the floor 232 px before the wall, linked by a Tiled `target` reference (`check_tiled_links.py`), Up + Action per D30.
- **Interaction / reuse:** all existing: `Wall`, `Lever`, the lever sprite mirrors the raised state, room snapshot restores it. No new asset or code.
- **Recovery / D26:** the lever only comes into reach well clear of the wall (more than 120 px on the entrance side), never beside or under the wall,
  so the wall cannot be lowered onto the hero and the hero cannot be shut on the far side without the lever (the exit is on that side; the entrance
  side with the lever stays reachable by walking left). Toggling is free: the lever works any number of times, lowering the wall from the entrance
  side never blocks the exit because it can be raised again. Death / room retry restores the authored lowered wall (the room is unsecured until the exit
  is taken, so retry from under the wall restarts on the entrance side); Restart Level rebuilds it. No monsters, no hazards, no one-shot.
- **Hints:** one `controls` zone over the room plus two position-only message zones that butt together: lever (raises *and lowers* the wall,
  starts 232 px before the lever) and pass ("Walk under the wall once it is raised", starts 176 px before the wall, covers the exit side). Each is
  true in either wall state. A continuous walk from RoomStart reads the lever message about 1 s before the lever is in reach and the pass message
  about 1 s before the body meets the wall (`HintLeadTest`).
- **Length:** 640 px (was 1280): approach 200 px to the lever, 232 px between lever and wall, 48 px wall, exit 48 px beyond. Later rooms and the `Checkpoint` moved 640 px left.
- **Not verified:** no novice playtest (#129–#131); not seen in the running game when written, later covered by the author's desktop and web play-through of 2026-11-05 (see D33); route, jump-block, retry and hint coverage are measured
  headlessly (`WallLessonTest`, mastered route about 5.1 s).

## D37. The tutorial moving-platform lesson rule

- **Status:** Accepted, 2026-11-05 ([#198](https://github.com/jlogicgames/edgard_in_kimeria/issues/198)); fourth lesson room of D33, after D34-D36.
- **Decision:** `forest-0-platform` (640 px) teaches exactly one new element: a lever that **starts and stops a moving platform**. The platform is the
  existing vertical `Escalator` (32×16 px, 50 px/s, as in `forest-1`), the only way up to a 112 px ledge that holds the exit (not jumpable, clamberable
  or wall-climbable; `PlatformLessonTest` checks every approach x). It shuttles between its two ends for as long as it runs: bottom y=304 (16 px above the
  floor, a hop from the floor) and top y=176 (32 px above the ledge top, so the hero can step off for about 1.3 s each pass instead of two frames). The
  lever is on the floor 216 px before the platform, linked by a Tiled `target` reference (`check_tiled_links.py`), Up + Action per D30.
- **Rule (what stopping and starting do):** the lever is a plain toggle. The platform starts **stopped at the bottom**. Pulling the lever starts it
  and it moves up; pulling it again **stops it exactly where it is** (it does not return to an end and does not snap); a further pull continues in the
  direction it was going and it keeps turning at the ends. The lever sprite mirrors running/stopped. A rider is carried with the platform while it
  moves and stays standing on it when it stops. The platform is one-way (supports from above only), so it never crushes or blocks a hero on the floor,
  and it ignores horizontal collision.
- **Recovery / D26:** there is no pit and no death trap: under the platform and the ledge is plain floor, so every fall (off the platform, off the
  ledge, 112 px, no damage) lands on the floor on the entrance side of the lever or on the platform. The lever stays on the floor, 216 px from the platform, so it can
  never be pulled from the platform or the ledge; a hero on the platform when it stops (only possible by a toggle from elsewhere, tested through the
  mechanism) hops off to the floor, walks to the lever and starts it again. Therefore the exit is reachable from every state: stopped at any height, running, repeated
  toggling at any rhythm, after riding down again, after walking off the ledge. The room has no secured state before the exit; death or room retry
  restores the authored stopped platform at the bottom (the room snapshot owns it) and puts the hero at the entrance; Restart Level rebuilds it.
  Passed rooms freeze, so the platform is never needed again after the exit. No monsters, no hazards, no one-shot.
- **Hints:** one `controls` zone over the room plus two position-only message zones that butt together: lever ("starts the platform and stops it again",
  starts 232 px before the lever) and ride ("Jump on the platform and ride it up to the exit", starts 184 px before the platform and covers the ledge).
  Each is true whether the platform runs or stands. A continuous walk reads the lever message about 1.0 s fully visible before the lever is in reach and
  the ride message about 1.1 s before the body reaches the platform (`HintLeadTest`).
- **Length:** 640 px (was 1280): 232 px to the lever, 216 px lever to platform, 32 px platform, 128 px ledge with the exit 80 px from its edge. Later
  rooms and the `Checkpoint` moved 640 px left.
- **Not verified:** no novice playtest (#129–#131); not seen in the running game when written, later covered by the author's desktop and web play-through of 2026-11-05 (see D33); route, ledge-block, stop-at-any-height, retry and hint
  coverage are measured headlessly (`PlatformLessonTest`, mastered route about 9.6 s including the wait for the shuttling platform to come back down to the bottom; the platform cycles in about 5 s).

## D38. Every room has an invisible ceiling

- **Status:** Accepted, 2026-11-05 ([#215](https://github.com/jlogicgames/edgard_in_kimeria/issues/215)); found in a forest-0 playtest after #198.
- **Problem:** the side walls of a room are `Wall`-typed collision blocks, which can be clambered and wall-jumped (hold toward the wall, Jump). They end at the
  map top (y=0) and nothing closed the room above, so repeated wall jumps took the hero over the top (hitbox y below 0, about 3 s after starting) and out of
  the room and level. Reproduced headlessly in `forest-0` (all four finished rooms, either wall), `forest-1` and the `forest-3` (now `forest-2`) entry/canopy rooms
  (`RoomCeilingTest`; every forest-0 room, skeletons included, is tested); the same happened from the ladder and platform exit ledges, which give a 112 px head start.
- **Decision:** `Level.addCollisions` adds, for every room it builds, one invisible plain collision slab directly above the room (x = room x, width = room
  width, 64 px thick, underside at the room's top edge), the ceiling. Chosen over making the walls slippery (no grab) because wall climbing and wall jumping
  is a shipped mechanic the later levels (forest-3 (now forest-2) canopy) are built on and the issue is the room being open, not the mechanic; a ceiling fixes the
  exploit at its cause for every present and future lesson room and level (the stone and traps rooms copy the recipe and get it for free) without
  editing any map, so no map SHA, `check_tiled_links` or web-release-gate hash changes. The slab lies wholly outside the room, so it cuts no jump, ladder,
  platform, ledge or hint zone, and a vertical moving platform stays below it. 64 px is far more than one frame of jump travel, so nothing tunnels through.
- **Consequences:** a head bump on the room top stops upward motion like any block. A carried stone thrown straight up used to leave the room (and was then removed above it, `Carryable`); it now stops
  at the slab and falls back (`blocksObject` already refused placement outside the room). Nothing may be authored above a room's top edge.
- **Update ([D121](#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21), 2026-11-21):** the wall jump is gone, so the walls are no longer climbable. The ceiling slab stays and its assertions are unchanged.
- **Not verified:** the ceiling is invisible; behavior is measured headlessly (`RoomCeilingTest`); the rooms it affects were played by the author on 2026-11-05 (see D33), with no remarks.

## D39. The tutorial thrown-stone lesson rule

- **Status:** Accepted, 2026-11-05 ([#199](https://github.com/jlogicgames/edgard_in_kimeria/issues/199)); fifth lesson room of D33, after D34-D38. Design set by the author: a chasm in the middle of the room.
- **Decision:** `forest-0-stone` (528 px) teaches exactly one new element: a **stone that is picked up (Up + Action) and thrown (Ranged) at a lever the hero cannot reach by walking**. A 96 px chasm
  with no floor cuts the room in two. The lever stands at the far lip, linked by a Tiled `target` reference (`check_tiled_links.py`) to the **horizontal moving platform** of the platform room
  (the existing `Escalator`, 32×16, 50 px/s, started and stopped by the lever, D37), parked stopped at the near lip, flush with both lips. The platform is not a new element; only the throw trigger and the stone are.
  No monster, no wall, no second element.
- **Engine changes (all opt-in, `forest-1` and `forest-3` (now `forest-2`) unchanged because none of their objects carries the properties):** (1) a thrown carryable that touches a `Trigger` with the Tiled bool `throwActivated` operates it once per throw
  (`Level.throwHitsLever`, from `Carryable.update`); the engine had no remote activation. A stone only put down (Down + Action) never fires it. (2) a `Stone` with the bool `respawn` returns to its authored spot when it falls out of the room, when it is lifted
  out of the room above (a throw that starts inside a wall the hero presses against is lifted onto that wall's top) and after it hit a lever (`Carryable.returnHome`); without the flag nothing changes. Stones do not rest on a moving platform (it is not in the stone's collision list), they fall through it and come home.
- **Reach and jump rules (measured, `StoneLessonTest`):** a thrown object leaves the hand at 220 px/s sideways and 110 px/s up, so it flies about 100 px at hand height and rises only about 10 px. The lever's trigger is tall (y 272–320) and an
  **overhang** (plain collision, y 0–272, x 2864–3024) makes sure a stone launched under it cannot pass above it, and **caps jumps** to about 26 px of rise over the approach and the chasm. With the platform parked, 64 px remain between its end and the far lip: no running
  jump crosses them (swept from every takeoff x, platform parked at six stop positions) and the lever cannot be reached from the near side.
- **Throw window (real, swept up to the lever):** the stone reaches the lever when the body's right edge is from 8 px **before** the near lip (so a throw from the floor edge works) to the far lip (100 px beyond the near lip, on the platform); the window ends at the lever because that is the end of what the hero can stand on.
  A hero 8 or more px behind the edge throws short and the stone returns home. The room does not make a throw from further back work: the hint says to take the stone to the edge of the chasm. The route throws from 28 px onto the platform, which starts the platform under the hero's feet.
- **Fall rules:** falling into the chasm is the level's `Deadline`: death and the usual room retry. The room is unsecured until the exit is taken, so a retry restores the authored room (stone at its spot, lever down, platform parked stopped, empty hand, hero at the entrance); Restart Level rebuilds the whole level. The chasm is therefore a
  mistake that costs one retry, never a trap, because no state exists in which the room cannot be left. Stepping off the platform at the far lip needs the hero near the platform's far end (a late boarder walks to it on the way, tested).
- **Miss rules:** a stone that falls short, flies away from the lever, drops into the chasm, is put down on the platform (it falls through) or is thrown while pressed into a side wall **returns home** (the spot where it lay, on the entrance side). A stone that lands on the near floor stays there and can be picked up. A stone that hits the lever also returns home,
  so a stone is never stranded across the chasm and the platform can always be toggled again from the entrance side. `StoneLessonTest` sweeps over 200 throws (both facings, platform parked and running), jump throws at every phase, wall-pressed throws on both sides and put-downs on a platform at five stop positions, parked and running.
- **Repeated throws:** every hit toggles the lever (a real double and triple throw from the floor edge is tested): a second hit stops the platform where it is, a third starts it, as in D37. From the far side the lever is within hand reach (Up + Action), which also toggles it.
- **Recovery / D26:** the required route is reachable from every state. Platform stopped anywhere: the hero on the near side fetches the stone and throws again; the hero standing on a platform stopped mid-chasm (only possible by their own second hit) is never more than 32 px from the nearer lip, within the capped jump (tested at every stop position); the hero on the far side restarts the platform by hand.
  Platform running: it shuttles between the lips; a mistimed step costs a retry or at most one 2.6 s cycle.
- **No leaking:** carrying the stone into the exit puts it down inside its room when the room is secured (`releaseCarriedForRoomSecure`); the next room has no stone and an empty hand.
- **Hints:** one `controls` zone over the room plus three position-only message zones that butt together, each true wherever it shows: take the stone to the edge and throw it at the lever (starts 272 px before the stone, ends just past it), hit the lever with the stone, then ride the platform across (from there to the far lip: stone, edge, platform), and the exit is just ahead (far lip to the end, so a hero who crossed is no longer told to throw).
  The live label supplies "Up + Action: Pick up - Stone" beside the stone and the put-down/throw reminder while it is in hand (D30), drawn together with the message (#211). A continuous walk reads the first message about 1.2 s fully visible before the stone is in reach (`HintLeadTest`); the second starts 40 px before the edge of the chasm, which a walker never needs because the first message stays up while the hero carries the stone there.
- **Length:** 528 px (was 1280): entrance, the stone 224 px from it (lead for its hint), the near lip 64 px beyond the stone, the 96 px chasm, 80 px of far floor with the exit. The last room and the `Checkpoint` moved 752 px left. Mastered route about 4.8 s.
- **Not verified:** no novice playtest (#129-#131); the visuals (overhang and chasm tile art, the lever sprite at the far lip, the stone's flight and its return) were seen only in the author's desktop and web play-through of 2026-11-05, with no remarks; route, throw window, jump limits, miss, retry and hint coverage are measured headlessly (`StoneLessonTest`).

- **Update ([#714](https://github.com/jlogicgames/edgard_in_kimeria/issues/714)):** the stone room has a 112 px chasm and a 64 px platform parked on the near floor. The stone uses the same 220/110 px/s throw as other carryables and visibly reaches the far lever. The lever's `throwReach` stays 8 px. The current geometry and scripted measurements are in [ROOMS.md](ROOMS.md).

## D40. The tutorial traps lesson rule

- **Status:** Accepted, 2026-11-05 ([#200](https://github.com/jlogicgames/edgard_in_kimeria/issues/200)); sixth and last lesson room of D33, after D34-D39.
- **Decision:** `forest-0-traps` (720 px, the level's last room) teaches exactly one new element, the two **existing** traps, in sequence and with their D7 warnings unchanged: a **falling platform** bridging a pit, then a **contact bomb** on the floor before the level's `Checkpoint`.
  No lever, no mechanism, no monster; no new trap and no new asset or engine change (the traps of #188 are taught later). A 144 px pit (x 3328-3472, no floor, the level-wide `Deadline` below it) is wider than any jump (a full jump from the lip flies about 88 px, tested from every takeoff x with the platform removed), so the
  platform (32x16, x 3392-3424, flush with the floor at y=320) is the only way across. It sits 64 px past the lip and 48 px before the far floor, so the natural full jump from the lip lands on it and a full jump from its far end lands on the far floor.
- **Platform rule (D7, unchanged):** landing on it lights it; after the shared warning `TrapWarnings.FALLING_PLATFORM_SECONDS` (1.0 s, 1.5 s with assist) it falls and is removed. The hero may jump off while it sinks: a dawdle of up to about 1.45 s after landing still crosses (swept, `TrapsLessonTest`), so a mistimed step costs nothing and a hero who stands there until it is gone falls into the pit.
- **Bomb rule (D7, unchanged; *replaced by an exploding stump of the same geometry and timing in [D47](#d47-explosive-traps-replace-the-bomb-exploding-stump-and-exploding-root)*):** a bomb lies on the far floor 176 px past the pit (x 3648). Touching it lights the fuse (0.8 s, 1.2 s with assist; it flashes warm, leaving does not cancel it) and then a 64x64 blast around its centre (x 3624-3688) is checked once. Three ways pass without damage and are all tested: **jump over it** (it is never lit),
  **walk on through it** (the blast is behind the hero: a continuous walker's body is at least 25 px clear when it goes off) and **back away** at least 27 px from the touch point; the hero who stands still on it is hit.
- **Damage rule for the tutorial:** the game has one-hit death and no hit points, so a mistake is the existing cheap retry: death with the usual 0.7 s slow motion, then the room restarts from its entrance (about 6 s to walk back). Nothing is added: the pit, the fallen platform and the blast all end the attempt, never the game. A room that is shorter than its walking time keeps a retry cheap.
- **Recovery / D26:** the room is secured only when the level ends, so every retry rebuilds the authored room (platform unlit and in place, bomb unlit, hero at the entrance) and Restart Level rebuilds the whole level; both are tested. The required route is reachable from every state: a hero on the entrance floor after the platform has fallen (they stepped back during the warning) cannot cross, but the pit is the `Deadline`, so dropping in is a retry
  (tested). That recovery is told to the player by the platform hint, which is true in every state, rather than by resetting or re-arming the trap (D7: a spent platform stays spent until the retry, D26: no re-arming to make a gate pass). The pit's walls cannot be climbed back (swept wall-jump inputs from inside the pit, `TrapsLessonTest`), so the pit is neither a bypass nor a trap with no exit: it is a retry. Nothing can make the retry itself impossible. After the bomb has gone off the way to the `Checkpoint` is free. The bomb cannot be unavoidable: it lies on open floor, can be jumped, and the `Checkpoint` stands 72 px beyond its blast.
- **Assist and pause:** warnings are pinned to `TrapWarnings` (1.0 s platform, 0.8 s bomb; 1.5 s and 1.2 s with the longer-warnings assist), tested in this room within 3 frames in both settings, and the route still passes with the assist. Pause stops `KimeriaGame` from calling `Level.update` (it only runs while `gameStarted`), and both traps tick only inside it, so a paused warning does not advance; this is read from the code, not covered by a headless test.
- **Level end:** the room has no `RoomExit`; the `Checkpoint` (x 3760, inside the right wall, 72 px clear of the blast) finishes the level, loading `forest-1` as before (`DirectionalActionsTest` walks the whole level, now including the jumps).
- **Hints:** two position-only message zones that butt together, each true wherever it shows: the platform falls soon after landing and a fall into the pit just retries (x 3104-3440, starts at the room edge, about 1.05 s fully visible before a continuous walk reaches the pit lip), and a touched bomb flashes then explodes, so jump over it or run clear (*since #233 `HINT_TRAP_STUMP`, "A touched stump smokes, then explodes. ...", D47*) (x 3440-3792, starts 208 px before the bomb, about 1.4 s fully visible before the touch and
  kept up while the hero runs clear). No `controls` zone (no lever). `HINT_TRAP_PLATFORM` ("The platform falls soon after you land. Falling into the pit just retries"), `HINT_TRAP_BOMB` in all five catalogs, no key names, at most two lines (`LocalizationLayoutTest`, `HintLeadTest`).
- **Length:** 720 px (was 1280): entrance 32 px past the left wall, 208 px of run-up (its hint needs the lead), the pit, 176 px of floor to the bomb, 160 px beyond it to the `Checkpoint` and the wall. Mastered route about 6.1 s (author check, `TrapsLessonTest`).
- **Not verified:** no novice playtest (#129-#131); the visuals (pit tile edges, the platform's light, the bomb's flash and blast art) were seen only in the author's desktop and web play-through of 2026-11-05, with no remarks; route, jump span, warning timing, damage, retry and hint coverage are measured headlessly.

## D41. The healer's tales around the forest-0 tutorial

- **Status:** Accepted for implementation, 2026-11-05 ([#220](https://github.com/jlogicgames/edgard_in_kimeria/issues/220)); the wording is a proposal for author review, not approved story. Adds no plot fact: it uses only the STORY.md healer, the wicked-witch image (L'Kardina is never named or claimed here) and generic fairy-tale imagery.
- **Decision:** two short, fixed healer/Edgard conversations reuse the existing `HealerDialogue` / `HealerDialogueView` (portraits, typewriter, speaker regions, `Next >` prompt, Esc pause). No new UI. New `HealerDialogue.Kind` values `TUTORIAL_START` and `TUTORIAL_END` join `VICTORY`: scripted scenes with no checklist and no choices, finishing with a single `CONTINUE`.
- **Start tale (6 lines, the last one Edgard's):** a new game's first entry into forest-0, after the loading screen and before the first room is played. Pending only for a New Game run (`StartData.newRun`); consumed the moment it opens.
- **End tale (4 lines):** when `Level` calls `loadNextLevel()` for forest-0 (the last room's `Checkpoint`, or the F4 debug skip) and it has not yet opened in this run. Finishing it calls the ordinary `completeLevel()` (D32 order, save of the next level index, load of forest-1); until then nothing is saved.
- **Never repeats:** both are run state of `KimeriaGame` (`tutorialIntroPending`, `tutorialOutroShown`), consumed on opening, so death (room rebuild), retry, Restart Level and the repeated Checkpoint callbacks never open the start tale again. The farewell is the exception for one case: Restart Level pressed while it is open (Esc, Restart) replays forest-0, so `restartLevel()` clears `tutorialOutroShown` there and the farewell opens again when the tutorial is finished, instead of being lost for good (review of #220). Death and retries never reopen it. Exit to menu and New Game start a new run and re-arm them. Continue never arms the start tale.
- **Saves: no new field.** `SavedProgress` writes only after a level is completed (`nextLevelIndex` >= 1 once forest-0 is done), so a save can never place Continue inside forest-0 and a one-time flag would be dead data. Consequences, all tested: Continue (even a hypothetical save pointing at forest-0) never plays the start tale; a legacy save with no order key (D32 shift) resolves to forest-1 or later and never meets the tutorial or its tales; the end tale cannot replay after the save because forest-0 is not entered again. Exiting during the end tale leaves no save, so Continue is hidden or points at the previous save, as before. If saves ever gain mid-level points, the flags must then be persisted with them.
- **Pause, skip, input:** while a tale is open `KimeriaGame` is in `UiState.HEALER`: `Level.update` / `updatePresentation` and `roomFade` do not run, so enemy, trap, platform and warning timers do not advance and the hero cannot move. Input follows HEALER.md: the first fresh press reveals a line, the next advances (keyboard, gamepad and tap all feed the same path; held entry input is ignored). Skipping is pressing through (at most two presses per line, 12 for the longest tale; tested); Esc opens the dialogue pause menu (Resume / Restart Level / Exit to Menu). The start tale hands control back with jump input and gamepad jump suppressed until release; a skipped or finished tale never leaves the game blocked.
- **Texts** (EN, source; `HEALER_TALE_*` / `EDGARD_TALE_*` keys, five catalogs, no em dashes, no new glyphs, so no font rebake):
  Start: (Healer) "Edgard, the road ahead is short, yet it is a tale all the same. Hear it before you walk it." (Edgard) "A tale? The kingdom waits, and I have no time for stories." (Healer) "In this wood a sleeping fairy wakes the torch with a touch, a ladder is let down for kind hands, and a stubborn wall rises when the right spell is spoken." (Healer) "A golden boat of the air carries the bold over the dark gap. A far-off fairy can be woken by a stone sent like a wish. Do not be afraid to ask." (Healer) "Beware the gifts of the wicked witch: a bridge that crumbles and a berry that bursts. Answer her riddles with quick feet, and the wood will let you pass." (Edgard) "I understand, old man. Now let me go, the kingdom cannot wait."
  End: (Healer) "Well done, Edgard. The enchanted wood has told you all its tales, and you have solved every one of its riddles." (Edgard) "Then I am ready for the road?" (Healer) "Ready as the heroes of old tales, who were afraid and went on all the same. A true warrior needs no more than that." (Healer) "Take my blessing: walk lightly, look keenly, and look twice at any path that seems too kind, for witches smile the sweetest. May the fairies light your road."
  The healer never names a control or mechanic (lever, jump, button); `HealerDialogueTest` scans all five languages. Every line is measured by the existing baked-font speaker-region test (all `HEALER_`/`EDGARD_` keys).
- **Unchanged:** forest-1 and forest-3 (now forest-2) (the boss pre/post scenes, `afterVictory`, level order, saves, ending); the lesson rooms and `RoomCeilingTest`.
- **Note, #228 (2026-11-10): the silver thread.** The author accepted that Edgard returns after every fall because the healer helps him (narrative only, no mechanic; see [STORY.md](STORY.md#why-edgard-returns-after-every-fall--accepted-2026-11-10-228)). The start tale therefore has **7 lines** (was 6): `HEALER_TALE_THREAD` sits after `HEALER_TALE_WITCH` and before Edgard's last line, text: (Healer) "Edgard, I tied a silver thread about your wrist, and I hold the other end. When the night swallows you, I draw the thread, and you will rise again at the path's edge." The same image is one sentence in `INTRO_STORY`. The farewell stays at 4 lines and Edgard has no answer. Same one-shot rules as above. Skipping is still at most two presses per line, so the longest tale is now 14 presses (was 12); `CampaignFlowTest` asserts `2 x lines` instead of a fixed 12, and no width or height threshold changed. Measured with `QuestSquare-15` in the 370.67 px speaker region (limit 72 px, five wrapped lines): the new line is 3 lines / 37 px in EN (171 chars before trimming, 166 shipped), UK, PL, DE and BE. `HealerDialogueTest` also scans all five languages for game terms.
- **Note, #340 (2026-11-16): the fire-gift line.** The start tale has **8 lines** (was 7): `HEALER_TALE_FIREGIFT` sits after `HEALER_TALE_THREAD` and before Edgard's last line; text and the matching `INTRO_STORY` sentence are in [STORY.md](STORY.md). The line names no mechanic ("spark", "fire") and says the fire is not endless, so it keeps the fireball scarce. Skipping is still at most two presses per line, so the longest tale is now 16 presses; `CampaignFlowTest` expects 8 lines instead of 7 (no width or height threshold changed). Measured with `QuestSquare-18` (D70) in the 370.67 px region (limit 72 px): 4 lines in all five languages, widest line EN 363, UK 365, PL 367, DE 365, BE 356 px, about 66 px high. UK, PL, DE and BE are machine-quality drafts awaiting native review ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369), [localization validation](LOCALIZATION_VALIDATION.md)).
- **Author play (2026-11-05):** the start tale and farewell were played on desktop (keyboard) and the web build with no remarks (see D33). **Not verified in that session:** gamepad and touch (the author later reported a desktop gamepad check in both layouts on 2026-11-06, without naming what was played; touch stays unverified), and the native-speaker quality of the de, pl, uk and be translations (machine-quality drafts in the same register as the existing healer text).
- **Update (2026-12-04, playtest 3, [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04)):** the author decided to cut the start tale into pieces of one or two screens told where each subject is first used, so play starts at once; "before the first jump" above is revised by [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82) (built): the nine-line start tale is gone, replaced by three one-line pieces told in play (the fairy at the start of `forest-0`, the witch and the fire in `forest-1`); the farewell and the rest of this entry (pause, skip, input, the farewell's rules) stand. The "Saves: no new field" bullet holds for the fairy piece and the farewell only; the witch and fire pieces are saved.

- **Update (2026-12-04, [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)):** the "everything before play" order is shortened: the book before `forest-0` is now two spreads, and play follows at once. The nine-line start tale before the first jump was unchanged by this update; cutting it into pieces told in play is [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), built in [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82).
- **Update (2026-12-04, playtest 4, [D190](#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04), open):** a tester on the web build of 2026-12-03 found that Esc skips the opening book but only pauses a conversation, and that every key advances with no way back; the author has not decided ([#798](https://github.com/jlogicgames/edgard_in_kimeria/issues/798) Esc, [#797](https://github.com/jlogicgames/edgard_in_kimeria/issues/797) Back). The rules above stand until then.


## D42. Forest trap set, explosive-trap choice and tutorial plan

- **Status:** Accepted by the author, 2026-11-05 ([#188](https://github.com/jlogicgames/edgard_in_kimeria/issues/188), closed 2026-11-25); built by #230-#235 (D44-D48) and placed in the Forest maps; the current cards are in [TRAPS.md](TRAPS.md). Evidence: [ORIGINAL_TRAPS.md](ORIGINAL_TRAPS.md). It adds traps on top of D7 and keeps D7's rules.
- **Framing:** the 1994 original's traps are history; the remake is a retro-styled new work for the 2020s. The spirit is simple organic hazards on the ground and overhead, with variety by **trigger family**; more traps are welcome. **All traps are lethal** (or a moving block); each kill is preceded by a readable telegraph (D7) and recovers by room retry (D3, D26).
- **Forest trap set:**

  | Family | Trap | Behaviour |
  | --- | --- | --- |
  | Proximity | Thorn root / stake | When the hero approaches, the tip peeks out and wobbles (the warning), then it rises and stays up until the retry. |
  | Proximity | Bristling thorn tuft | Replaces the original's "camouflaged root". A clearly different colour from bushes; bristles on approach. |
  | Position | Falling branch | Visible tell plus a short delay, then a fall with real flight time; the hero may jump or run away during the fall. |
  | Position | Falling stone | A growing shadow on the ground is the warning. |
  | Touch | Exploding stump, exploding root | The existing bomb behaviour (shared fuse, one blast, D7). Replaces the glass-bottle bomb. |
  | Rhythm | Spore puffball mushroom | The cap swells, then a spore cloud. |
  | Rhythm | Swinging thorn vine | Periodic swing. |
  | Crumble | Rotten log bridge | The existing falling platform in a forest skin. |

  **Castle/fortress (later):** blade cutters (Prince of Persia style) and blue sparks / lightning appear **in the castle/fortress only** (the author's wording, 2026-11-05; the stage naming of STORY.md is not resolved here); the falling stone may also appear there.
- **Explosive-trap rule:** every explosive trap on a **required path** offers a choice: pay by **detonating it from afar** with a fireball or a thrown stone, or take a **riskier bypass** (jumps, a higher edge). The required route never needs ammunition (D26), so the **bypass is mandatory**.
- **Art:** the explosion is currently a shader, so **sprites are needed**: a stump/root wind-up (cracks, smoke, glow) and then the blast. The glass-bottle bomb is redrawn or replaced by the stump/root. Tracked by #230. **Style (author, 2026-11-05):** the remake's own style ([ART_DIRECTION.md](ART_DIRECTION.md)) without the 1990s limitations (palette, resolution, flat colours); only the original's silhouettes and readability ideas are kept.
- **Tutorial plan:** not all traps go to the tutorial. One new trap per existing `forest-0` room: ladder room, thorn root; wall room, falling branch; platform room, falling stone; stone room, an exploding stump that the thrown stone can detonate from afar or that can be bypassed; traps room, the glass-bottle bomb replaced by the exploding stump; the lever room stays pure. This **deliberately relaxes** the one-new-element-per-room rule (D34-D40). **D35-D40 will be updated when the integration (#235) lands**; until then they describe the current build.
- **Later ideas (author requests, 2026-11-05; not part of the forest set, not implemented):** the **falling stone is reusable across worlds** (stone skin and shadow per world, #232); **arrow shot from the side** ([#238](https://github.com/jlogicgames/edgard_in_kimeria/issues/238)) for world 2 and later, the projectile may change per world and the player dodges, with the **D7 telegraph required** before it fires; **floor pressure plate** activating a door like a lever, for the castle-fortress stage ([#237](https://github.com/jlogicgames/edgard_in_kimeria/issues/237); open: stays open or closes when released, D26, link by `target`). Related requests: parallax [#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236) and environment effects [#239](https://github.com/jlogicgames/edgard_in_kimeria/issues/239) (ART_DIRECTION.md), enemy wind-up [#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240) (GAME_DESIGN.md).
- **Rejected by the author:** a carnivorous flower (does not grow in this forest), a rolling log (no slopes), a non-lethal burnable bramble (all traps are lethal), and the camouflaged root as such (the original root's colour already differed from the scenery, so it was never truly hidden).
- **Not decided here:** the tablet (its gate and use) lives in [#136](https://github.com/jlogicgames/edgard_in_kimeria/issues/136) and [#139](https://github.com/jlogicgames/edgard_in_kimeria/issues/139), where the original's gate stays an option. The original's video-only facts (blast delay and size, zero lives, stake retract, tall roots on approach, S14 castle versus fortress) are not needed for the remake; answer only if an original behaviour is wanted one-to-one (author, 2026-11-05). **No other decision is open in D42.**
- **Tickets:** #230 art (forest trap sprites, bomb replacement), #231 code A proximity (thorn root/stake, thorn tuft), #232 code B falling (branch, stone), #233 code C explosive stump/root replacing the bomb, #234 code D rhythm (puffball, vine), #235 tutorial integration; also #224 impaled-death sprite, #225 decompose screens, #229 Bat and Mushroom replace Chicken and Key.
- **Verified:** built and placed in `forest-0` to `forest-2`, played in [PLAYTEST_1.md](PLAYTEST_1.md) (F17, F18, F22) and [PLAYTEST_2.md](PLAYTEST_2.md); the fixes landed in #346-#348 and #359-#362. The castle/fortress cutters and lightning are tracked in #641 and #642.

## D43. Bat and Mushroom replace Chicken and Key as the healer ingredients

- **Status:** Accepted by the author, 2026-11-05 ([#229](https://github.com/jlogicgames/edgard_in_kimeria/issues/229)); implemented. Evidence: [ORIGINAL_TRAPS.md](ORIGINAL_TRAPS.md) (the original's item page: "You have 2 component ingredients of the potion: Bat, Mushroom"). It supersedes the Chicken/Key names in D16 and the earlier healer entries above; every rule in them (optional, secured only at room exits, consumed with the forest's coins, rollback, no combat bonus without payment) is unchanged.
- **Decision:** the level property `ingredients` of `forest-3` (now `forest-2`) is `BAT,MUSHROOM`. `ItemType` is `COIN`, `BAT`, `MUSHROOM`; the map objects are `Collectable` named `Bat` / `Mushroom` (ids 94 and 95, positions unchanged; the object type `Bat` stays the enemy). They are still optional (D16), carry no door or other special rule (the Key was never a door key: it was only a collectable), and behave exactly like the Chicken and Key did. Healer texts, checklist labels (`BAT`, `MUSHROOM`) and tests use the new names in all five languages.
- **Art:** original redraws, not DOS copies: a small purple bat (wings up/down) and a purple spotted mushroom, each a native 32×16 two-frame strip in `assets/images/objects/` (16 palette entries with alpha, binary alpha) plus 128×128 HUD icons. The coin kept `Items.png` (since removed: the coin is `objects/coin.png`, #350). Masters are hand-placed pixel maps in `art/objects/*-pixel.png` and `art/hud/*-master.png`; the HUD icons are the world frames smoothed up, not separately painted illustrations (no image generator was available). A later hand-painted HUD pass is welcome.
- **Art revised ([#345](https://github.com/jlogicgames/edgard_in_kimeria/issues/345), playtest F19, 2026-11-16):** the flapping purple bat read as an enemy (a Bat enemy also exists), so players avoided it. The ingredient stays the Bat (`ItemType.BAT`, map objects and checklist logic unchanged) but is drawn as an item: a corked glass jar tied with twine, one dried bat wing inside (`art/objects/bat-pixel.png`, two frames, the glass glint moves; outline 0.425 at its one placement, D76). Its label is "Bat wing" in all five languages (`BAT` text and the five healer lines that name it; glossary row in TEXT_STYLE.md). Every collectable wears one pickup cue, enemies none: a 2 px bob up and back every 1.2 s in whole pixels (only the drawing moves, the pickup box stays), a 24×24 warm-white halo drawn additively behind it with alpha 0.5 at rest to 0.9 at the top of the bob (every collectable but the coin, below), and a 5×5 sparkle (three 0.1 s frames) every 2.4 s, started 0.4 s later per 16 px of x (`Collectable`, `art/objects/pickup/{glow,sparkle}.grid`; `CollectableTest`; `AllocationBudgetTest.collectablesWithThePickupCue` 0.0 B/frame in 3 runs). **The coin has no halo** (`Collectable.hasHalo`): its white rim washes out against added light, outline 0.123 at forest-2 x 336 against the D76 floor of 0.28, and the rim already does a halo's job; it keeps the bob and the sparkle. `check_contrast.py` measures every collectable as drawn, at rest with the dimmest halo and at the bob top with the brightest (`NO_HALO` for the coin): Bat wing jar 0.541, Mushroom 0.533, coin 0.371. The HUD icon is a hand-drawn 128×128 pixel grid of the same jar (`art/hud/bat-master.grid`, accepted 2026-11-16). The detailed 128×128 HUD icon of the jar replaces the old bat icon.
- **Saves:** unchanged. Ingredients were never persisted (only the next level index is saved; the inventory is run-only), so a legacy save needs no mapping and a test pins it.
- **Placement note:** the Mushroom hovers at the Key's old spot like every other pickup; a stepping platform under it was tried and rejected because it made the pickup a walk-through of the main route (the optional jump is the point).
- **Verified:** automated tests and guards only; the sprites are not yet seen in the running game.

## D44. Proximity traps: thorn root and bristling thorn tuft

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** with the halved warning a straight walker is hit on an 80 px zone with the assist too, and in `forest-0-ladder` the thorns are up before he reaches them; the jump answers.
- **Status:** Implemented, 2026-11-05 ([#231](https://github.com/jlogicgames/edgard_in_kimeria/issues/231)); the proximity family of [D42](#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan). **Not placed in any shipped level**: the tutorial integration is #235. Tested in test-resource maps only (`thorn-*.tmx`, `ProximityTrapsTest`).
- **Decision:** two Tiled object types in `SpawnPoints`, both one class (`ThornTrap`): `ThornRoot` (the stake, sprite `TRAP_THORN_ROOT`, 16×24) and `ThornTuft` (`TRAP_THORN_TUFT`, 16×16). The object rectangle is the footprint; its bottom edge is the floor. Both sit quiet and **harmless** until the hero's body hitbox overlaps the **trigger zone**, then run one fixed sequence and stay lethal until the room is rebuilt.
- **Zone:** the footprint widened by `zone` px on each side (default **80**; optional `zoneLeft` / `zoneRight` override a side, 0 makes it one-sided; each **used** side must be at least **64 px**), from 32 px above the footprint down to the floor. A hero standing beside the trap outside the zone is safe forever. The zone is checked against the same body box that dies (11×22), so what triggers is what kills.
- **Warning (D7):** on trigger the warning lasts `TrapWarnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS)`: **0.8 s, 1.2 s with the longer-warnings assist**, fixed at the trigger like the bomb's fuse. Root: the tip peeks out and wobbles between `peek1` and `peek2` every 0.1 s. Tuft: it bristles (`bristle` frame). Nothing hurts during the warning, not even a hero standing in the column.
- **Lethal phase:** root: `rising` frame for 0.12 s (movement, not scaled) during which the lower half of the column (11 px) kills, then `up` for good (22 px tall, 6 px wide, centred); tuft: `spiked` frame, 12×12 px centred, lethal at once. Hero hitbox overlapping the column is instant death through the ordinary hero death (slow motion, then room retry), as the other lethal traps. Beside the column or above it (a jump) is safe.
- **Determinism:** once triggered the sequence **always completes**: leaving the zone does not cancel it, and a bristling tuft does **not** re-calm (same as the bomb's lit fuse). A lethal trap **stays lethal** until the room is rebuilt: Retry, Restart Level and re-entering the room all reset it to hidden/calm (it has no saved state, so a returned-to room starts hidden; a deliberate simplification: forgiving, and no extra snapshot type). Timers tick only inside `Level.update`, so pause freezes them.
- **Fairness and D26:** a trap is always passable on a floor with headroom. A full jump clears an armed root from take-offs 7 to 63 px before it (body right edge to the column; 57 px wide window) and an armed tuft from 2 to 61 px (measured every pixel). Walking straight through the default zone takes about 0.97 s, longer than the 0.8 s warning, so it is hit; with the assist (1.2 s) it passes, which is the intent of the assist. Jumping, or waiting for the rise and then jumping, always passes, and a hero in front of an armed trap can always walk back: the route is never closed. No ammunition, no lever.
- **Who can be hurt (same guard as the other hazards):** the `Deadline`, enemy contact and the bomb's trigger all run in `Player.checkGameplayOverlaps`, which only runs while `Player.canLeaveRoom()` (not dying, resetting or arriving, not after the checkpoint). The thorn traps use exactly that guard: `Level` hands them no hero body when `canLeaveRoom()` is false, so a hero who is already dying neither triggers the next trap nor is killed again, and a trap already running keeps its timer (as a lit bomb fuse does). Rhythm and falling traps must use the same rule.
- **Authoring rules (enforced when the map loads, `Level` fails with a message naming the object; `check_tiled_links.py` mirrors them for what a map alone can say, except the hero entrance):** the **jump envelope**, the footprint widened by `max(zone side, 64)` px on each side and **96 px** above the floor, must lie inside the room; have **floor under all of it** (floor blocks whose top is the floor line, joined end to end; no pit, ledge edge or step beside the trap); and be free of anything solid: every collision block including one-way `Platform`, and the swept space of `FallingPlatform`, `Escalator` (with its travel), `Ladder` (with its drop), wall `Actionable` (with its travel). Nothing may stand in the trap's own column. Together this means never a one-tile corridor or low tunnel, where it could not be jumped, and always a take-off and a landing run. The room entrance body must be outside the zone (it never starts triggered). **Bad numbers fail**: `zone`, `zoneLeft`, `zoneRight` must be plain decimals (no `NaN`, `inf`, exponent, suffix), non-negative, at least one side used; they are validated inside the trap class on the raw property strings, never defaulted. Recipe: [ROOMS.md](ROOMS.md#proximity-traps-231).
- **Art:** existing frames only; no frame was missing. The root's `rising` frame is drawn for the 0.12 s rise at full height (no clipping), and its lethal half-height during it is an approximation of the art.
- **Not verified:** how the traps look and feel in the running game (sprites, wobble readability, draw order against the hero), no playtest; the F1 debug view does not outline the zones; behaviour is measured headlessly.

## D45. Falling traps: the position-triggered branch and stone

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** a walker through the branch zone is still not hit but no longer clears the column before the fall starts; the 0.15 s margin no longer holds.
- **Status:** Implemented, 2026-11-05 ([#232](https://github.com/jlogicgames/edgard_in_kimeria/issues/232)); realises the "position" family of [D42](#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan). Not placed in any shipped level yet (the tutorial integration is #235).
- **Common rule (`FallingTrap`):** a trap is **armed** until the hero's body box overlaps its authored **trigger zone**; then a **warning** of `TrapWarnings.DEFAULT_WARNING_SECONDS` (0.8 s, 1.2 s with the longer-warnings assist; the zone stays "used" even if the hero leaves) shows the telegraph; then the body **falls straight down** with constant acceleration 900 px/s² from rest (`FallingTrap.GRAVITY`; an 80 px drop takes 0.42 s, a 304 px drop 0.82 s) to the top of the first solid below it; **it kills on contact** (the usual instant death and room retry, with the death slow motion showing the cause; exact rule per trap below). Death goes through the hero's `collidedWithActor(false)` and `die()`, **the same entry and guards as the bomb blast** (already hit, victory walk, debug invulnerability); the falling platform never kills, it only drops, so there is no other kill path to align with. The bomb's blast also kills after a checkpoint was reached, as these do; after impact it is **spent: harmless, non-solid scenery** until the room is rebuilt. **Single-shot:** a spent trap never re-arms by itself. Retry, Restart Level and re-entering the room rebuild the room from the map, so they re-arm it (traps are not part of the room-visit snapshot, so a spent trap is armed again whenever its room is entered again, e.g. the healer-return). Timers advance only inside `Level.update`, so pause stops them (read from the code; as D40, not covered by a headless test).
- **Landing and fairness limits (`FallingTrapLayout.validate`, run for **every** trap of **every** room when the `Level` is constructed, so a bad trap in room 5 fails the load, never mid-play; the object is named; `tools/check_tiled_links.py` mirrors all of it):** it must start inside its room (never in the D38 ceiling slab: above the room is "outside rooms"); have a solid below it in the same room (`Collisions` layer, not `QuickSand`; one-way `Platform` blocks count); a flight time of at least `FallingTrap.MIN_FLIGHT_SECONDS` = 0.3 s (a drop of at least about 41 px); the zone properties are parsed from the raw strings and must be finite positive-size numbers (the shared `propFloat` would silently read garbage as 0), inside the room; the zone must overlap the trap's x-range (the lethal column) and the hero's body standing on the floor (22 px above the landing top), otherwise a walking hero can never trigger it; the room entrance must not put the hero inside both the zone and the column; a **stone must start at the room top or directly under a solid block** (never pop into view mid-air); and no `Actionable` (e.g. a lever-raised `Wall`), `Escalator` or `FallingPlatform` may stand in the fall column, because the landing could not be fixed. `FallingTrap.HERO_BODY_*` mirrors the `Player` hitbox and a test pins it.
- **Tiled objects (layer `SpawnPoints`):** `FallingBranch` and `FallingStone`. The object's own rectangle is where it hangs / starts and **its lethal footprint** (author it as the sprite size, 32x16 and 16x16). Required properties `zoneX`, `zoneY`, `zoneWidth`, `zoneHeight` (the zone, absolute world pixels). `FallingStone` only: `skin` (default `forest`).
- **Falling branch:** hangs as harmless scenery (it neither blocks nor hurts at rest; the hero may jump through it). The **first half of the warning rustles** (frames resting/rustle alternate every 0.1 s), **the second half sags**, then it falls. The `TRAP_BRANCH` sheet has no landed frame, so a landed branch shows the "falling" frame lying on the floor. **Kill rule (revised after review, matches the author's "it falls on your head if you do not jump"):** during the fall the swept box hurts only a hero who is **on the ground** (`Player.isOnGround()`); at the **impact update** the landed box (the branch's own 32x16 at the floor) hurts anyone overlapping it, grounded or not. So standing still dies, leaving the column before impact survives (run on, run back, or a running jump), and a **jump in place survives** if the hero is airborne above the landed branch's top (16 px) at impact. The swept box is still used for the grounded check, so a long frame cannot tunnel through a standing hero. **Measured jump window** (real jump arc, 60 fps, hero standing in the column, Jump pressed N updates before the impact update): N = 3 to 48 (0.05 s to 0.8 s before impact, 46 frames wide), identical with and without the assist because it is relative to the impact; too late is still below the branch top, too early lands back under the falling branch and dies (`FallingTrapsTest`). A continuous run from the first pixel of the zone leaves the column 0.2 s before the branch starts to fall; every takeoff frame of a running jump survives, with and without the assist. A hero airborne in the column passes the branch visually without harm until impact; that is the price of the jump rule. A landed branch is non-solid scenery. **The falling stone keeps hurting on any contact** (an airborne hero is hit too): a rock does not spare a jumper.
- **Falling stone:** the stone is **hidden while the shadow warns** (it starts at the top of the room, flush with it or lower, "from above"); a ground **shadow** (`TRAP_SHADOW`, drawn on the landing surface under the stone) **grows through the warning**: frame small, medium, large by thirds and width from 35% to 100% of the frame; then the stone appears and falls (`TRAP_STONE` frame 0) and on impact shows the cracked frame (frame 1) and stays. It is **not** the hero's throwable `Carryable` stone: it cannot be picked up, thrown, pushed or stood on, no fireball or sword interacts with it, and it never enters the carry code.
- **Reusable across worlds (author, 2026-11-05):** the `skin` property selects the stone and shadow sheets from `FallingStone.SKINS` (only `forest` exists: `TRAP_STONE`, `TRAP_SHADOW`; a name outside the table fails the level load, and `tools/check_tiled_links.py` knows the same list). A new world adds one entry and its two sheets, no other code.
- **Skins, single source of truth:** the names are the string keys of `FallingStone.SKINS`; `tools/check_tiled_links.py` reads them from that Java file (`falling_stone_skins()`), so the two cannot differ, and a Java and a Python test pin the set to `forest`.
- **Warning length, exact:** the trap adds one float 1/60 s step per update, so the base 0.8 s warning is exactly **49 updates** (48 float steps sum to just under 0.8) and the assisted 1.2 s is **73** at 60 fps; the test computes the same sum and pins both literals. A pause test shows that without `Level.update` calls nothing advances and that resuming continues the remaining warning (the pause itself is the existing `KimeriaGame` behaviour of not updating the level).
- **Recovery (D26):** a required route may pass a trap by walking on from the edge of its zone with the telegraph in view, or by a running jump, and survives the assist; a hero who stands still in the column dies and retries (a jump in place is also a valid answer at the branch, within the window above) from the room entrance. The trap never blocks the route afterwards.
- **Not verified:** how it looks in the running game (tell frames, shadow growth, the death view), no novice playtest (#129-#131), no human check of the art frames used; everything else is measured headlessly in `FallingTrapsTest` with fixtures `falling-traps-test.tmx` and `falling-bad-*-test.tmx`.

## D46. Rhythmic traps: spore puffball, swinging thorn vine and the rotten-log skin

- **Status:** Implemented by [#234](https://github.com/jlogicgames/edgard_in_kimeria/issues/234) from [D42](#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan); not placed in any shipped level (the tutorial integration is #235). Automated tests only; nobody has seen the sprites move in the running game.
- **Shared rules.** Both traps are deterministic functions of time since the room began: the clock is `elapsed`, which advances only in `Level.update` (so pause freezes it and resuming continues exactly where it stopped) and which a room retry, Restart Level, a room re-entry or a death reset to the authored phase, because those rebuild the objects. There is no randomness and no dependence on the hero. Lethal contact uses the hero's body box and kills exactly like the bomb blast: one overlap test, then `player.collidedWithActor(false)` with **no extra state guard** (the bomb blast has none; `Player.die` alone ignores it while the hero is already hit, in the victory walk or invulnerable in debug). The falling platform is not lethal and has no kill rule. Death, then the room retry (D26). Placement makes the guard unnecessary: **a lethal area may never cover the room entrance (hero body at `RoomStart`), the `RoomExit` or a `Checkpoint` of its room, at any phase**, so every retry is survivable and the exit is always reachable (the vine is tested over its whole swing, the puffball over its whole cloud box); the load fails with the object named. Authoring errors fail the load with the object named: the danger area must lie inside the owning room, the properties must be finite numbers (the traps read the raw strings themselves, so `1,5`, `NaN` or `Infinity` fail instead of silently falling back to a default), and the rhythm must pass the minimum rules below. `tools/check_tiled_links.py` repeats the property rules.
- **Spore puffball** (Tiled object type `Puffball`, a 16×16 rectangle on the floor; sheets `TRAP_PUFFBALL` frames idle, swell1, swell2, burst and `TRAP_SPORES` cloud1-3). One cycle of `period` seconds is **calm, then swell, then cloud**, measured as `(elapsed + phase) mod period`. The swell is the **shared warning** `TrapWarnings.DEFAULT_WARNING_SECONDS` through `TrapWarnings.duration`: **0.8 s, 1.2 s with the longer-warnings assist** (the cap swells over the first and second half, then bursts); the cloud is lethal for `cloud` seconds (default 1.0) while the collapsed cap and the animated cloud are drawn; then calm. Properties: `period` (default 4.0 s), `phase` (default 0 s, shifts the clock), `cloud` (default 1.0 s). **Lethal volume:** the 24×24 cloud sprite, centred on the mushroom and sitting on its base line, shrunk by 2 px per side, so 20×20; the mushroom body itself is never lethal, so a hero standing next to it is safe in every phase. Because the assist lengthens the swell at the expense of calm, the **minimum calm** is checked with the longest swell: `period >= cloud + 1.2 + 0.8`, so the defaults leave 2.2 s of calm (1.8 s with the assist) and at least 0.8 s of calm plus the swell (a pass from the first calm frame needs about 0.38 s: the 38 px crossing at 100 px/s). A hero inside the cloud's column when the swell ends dies; the swell is the warning to leave.
- **Swinging thorn vine** (type `ThornVine`, 24×40, sheet `TRAP_VINE` frame hang, rotated about its top centre; the swing frames are unused because they lean without being anchored at the top centre). A pendulum: angle from the vertical `amplitude * sin(2 pi (elapsed + phase) / period)`, continuous and deterministic, so **the motion is the warning and D7 needs no extra tell**: the hero reads the rhythm by watching it, and the pass is by timing, never by reaction. Properties: `period` (default **4.5 s**, minimum 3.5), `amplitude` (default **50°**, allowed 35-60), `phase` (default 0). **Lethal part:** the lower half only, the segment from half the vine length (20 px) to the tip (40 px), 4 px half-width (effectively a thorn part of 8 px, tested as the segment against the hero's box grown by 4 px, so the capsule's round ends are slightly generous); the upper stem is harmless. The whole swept area (length plus the half-width around the anchor) must lie inside the room. **Recipe:** hang the vine so the **floor is 64 px below the object's top edge** (anchor), then the hanging tip reaches 6 px into the hero's head height and the tip only clears the hero's head (26 px) when it is raised by the swing: the vine is lethal while it is within about 32° of vertical and harmless beyond that, and the hero runs under it while it is lifted to the side. That gives a safe window of about 1.2 s per swing at the defaults (two per period, about 1.5 s of start offsets measured by the blind walker), against a 0.7-0.8 s crossing of the danger column. Do not hang a vine lower than that recipe without re-measuring.
- **Rotten log** (map property `skin=log` on a `FallingPlatform`, default unchanged): identical behaviour (the same falling platform, the shared 1 s warning, the same fall), only the picture changes, `TRAP_LOG` intact until landed on, crumble1 for the first half of the warning, crumble2 for the rest and the fall; it is drawn over the whole object rectangle (32×16 like the platform sprite). The tutorial traps room is untouched. An unknown `skin` fails the load.
- **Frames not used / nearest used:** none is missing; the vine uses `hang` for every angle (rotation instead of the two lean frames, see ART_DIRECTION.md "pendulum by swing frames or rotation").
- **Rooms:** authoring recipe and hint-zone advice for #235 in [ROOMS.md](ROOMS.md#rhythmic-traps-234-d46).
- **Tests:** `RhythmTrapsTest` (headless, the real map `core/src/test/resources/tiles/rhythm-test.tmx` and two broken fixtures): swell tell equals the shared warning (literal 0.8 and 1.2), cloud lethal only inside the cloud while it lasts, a hero beside it is safe, safe windows exist and a scripted ordinary-controls walker passes at every phase offset (0.05 s steps) for both traps, vine hitbox and period, determinism, reset on retry, pause, the log falls like the platform, nothing in forest-0/1/3 changes.
- **Not decided or not verified:** the sprites' look in motion, the sound (none yet), whether 4.0 s and 4.5 s feel right to a first-time player, and any shipped placement (#235).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the plain yellow falling-platform skin is replaced everywhere by the rotten-log look (`skin=log`); this decision will be revised by issue [#551](https://github.com/jlogicgames/edgard_in_kimeria/issues/551).
- **Update (2026-11-21, author: "replace all flying logs with the rotten log", "delete the code of the flying yellow platforms and the flying logs"):** every plain `FallingPlatform` (forest-0 x 4096, forest-1 x 96 to 192 and x 1648, forest-2 x 1568) now carries `skin=log`, like the log over the pit; `Skin.PLATFORM`, the plank sheet `trap-falling-platform`, its grid, the rope sway constants, its contrast, rim and crack-pin entries are deleted. An object with no `skin` is the log. The shared 1 s warning, the fall and the boxes are unchanged (a look-only swap). D7, D69 and D71 stand: the falling platform is now VISIBLE (the rotten look is its cue, D71), no longer DISGUISED.

## D47. Explosive traps replace the bomb: exploding stump and exploding root

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** walking on through a lit stump or root is a death without the assist; jumping it is the answer, turning back only at once.
- **Status:** Implemented by [#233](https://github.com/jlogicgames/edgard_in_kimeria/issues/233) from [D42](#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan). The only shipped placement is the replacement of the bomb in the `forest-0-traps` room ([D40](#d40-the-tutorial-traps-lesson-rule)); the other tutorial rooms are #235. Automated tests only; nobody has seen the new sprites animate in the running game.
- **Author decisions (2026-11-05):** the stump and the root **replace** the glass-bottle bomb; they explode on **touch** (the original's behaviour); **every explosive on a required path offers a choice**: pay by detonating it from a distance with a fireball or a thrown stone, or take a riskier bypass; the required route never needs ammunition ([D26](#d26-observe-plan-before-committing)), so the bypass is mandatory; all traps are lethal.
- **Tiled objects (layer `SpawnPoints`):** `ExplosiveStump` (16x16, sheet `TRAP_STUMP`) and `ExplosiveRoot` (16x24, `TRAP_ROOT`). No properties. The object rectangle is the sprite footprint; the **trigger box** is the same inner box as the old bomb's activation hitbox, 10x13 inside the 16x16 frame (3 px in per side, 2 px down from the top, scaled with the object: the root's is 10x19.5), so the empty corners of the art do not trigger it and touching and jumping behave exactly as with the bomb; author it standing on the floor (stump y = floor - 16, root y = floor - 24). Class `ExplosiveTrap`.
- **Sequence, one way:** `IDLE` -> `WINDUP` -> `BLAST` -> `SPENT`. **Touch:** the hero's body box overlapping the trigger box starts the wind-up (same guard as the other hazards: the hero is only seen while `Player.canLeaveRoom()`, but a running wind-up keeps ticking). **Wind-up:** the shared D7 warning `TrapWarnings.DEFAULT_WARNING_SECONDS` through `TrapWarnings.duration`, **0.8 s, 1.2 s with the longer-warnings assist, sampled once when it starts**, through the three wind-up frames (cracks, smoke, glow, each a third of the warning). It always runs to the end: leaving the box does not cancel it, a second touch neither restarts nor postpones it. **Blast:** one **64x64 square centred on the object** (the existing bomb blast); the hero's body box is tested **once at the instant of detonation** and is killed through `player.collidedWithActor(false)` exactly as the bomb blast did (no extra guard; `Player.die` holds them). The four `TRAP_BLAST` frames (32x32, drawn at 2x) then play for 0.4 s without hurting: a hero walking into the square after detonation is safe. The old shader effect is not used for these traps. **Spent:** the object stays in the room as **non-solid, harmless scenery** in its `spent` frame (nothing blocks the way afterwards and it cannot be lit again). A retry after a death on the first visit and Restart Level rebuild the authored room, so it is whole again. **Room-state retention (like the bomb and the falling platform):** the trap is a registered room-state owner (`registerRoomStateOwner`, `ExplosiveTrap.Snapshot` of phase, phase time and warning length), so when the hero leaves the room alive and comes back, or retries a room already secured by a visit, a spent trap stays spent and a winding-up one resumes its saved countdown. Every timer ticks in `update` only, so pause freezes it.
- **Detonation from afar:** a **fireball** (`Fireball`) or a **thrown stone** (`Carryable` of kind stone in flight) that reaches the trigger box of an **intact** trap starts the very same wind-up with the **full warning**: a distant hit shortens nothing, so the hero can still step away from the square, and the assist lengthens it as for a touch. Only an intact trap is hit: a fireball or stone **flies on through** a trap that is already winding up, in its blast or spent, so no ammunition is wasted on it. **Fireball:** one charge is paid when fired (D26 ammunition), the lit fireball is spent. **Stone (D39 rules):** a stone costs no charge and is **not consumed**: like after hitting an enemy it stops at the trap (`thrown = false`, horizontal speed 0), falls and lies at rest, and the hero can pick it up and throw it again. A thrown **torch does not** light it (only the stone and the fireball are this trap's ammunition). Walls and blocks stop both projectiles first, as everywhere (a trap behind terrain cannot be lit). Nothing else interacts with it: the sword and `throwActivated` levers are unrelated.
- **The bypass rule (`ExplosiveTrap.problem`, run for **every** explosive of **every** room when the `Level` is constructed, so a bad trap fails the load with the object named; `tools/check_tiled_links.py` mirrors it, and both are tested against the same fixtures):** a hero with **no ammunition** must be able to get past without touching the trap. Precisely, the trap must stand on **open floor with the jump envelope of the thorn traps (D44, `ThornTrap.openFloorProblem`, shared code) clear**: floor under the footprint and 64 px either side (take-off and landing; no pit, pillar or ledge edge), **96 px of free height over all of it** counting every solid thing (collision blocks including one-way platforms, falling platforms, walls with their travel, ladders, escalators with their travel; so **not a one-tile corridor, not under a low roof, not between walls**), nothing solid in the trap's own column, the envelope inside the room. The hero jumps over the trigger box and lands beyond it; the blast is not a factor because nothing was lit. Two more rules for the **blast square**: it must lie inside the room, and it must not cover a place the hero has to stand (the entrance body, the `RoomExit`, a `Checkpoint` of the room), because a hit from afar may light the trap while the hero waits there. **What the rule cannot know:** which objects are on a required route; so it is applied to **all** explosives. **Explicit routes:** an author may add a higher ledge or platform line as an extra, riskier path; it is never counted in place of the floor bypass (the validator does not trace routes), and it must itself pass the D26 checks.
- **The two answers, both tested:** (1) with the fireball stock set to 0, a scripted ordinary-controls walker (D, J) jumps over a stump and a root on the fixture and over the forest-0 stump without lighting them, with and without the assist, from a range of take-off points; (2) paying a fireball, or a stone, from outside the square, waiting out the warning and walking through the spent remains.
- **Replacing the bomb in `forest-0-traps` (D40):** `Bomb` (id 73) at x=3648, y=304 became `ExplosiveStump` (id 73, "Exploding Stump") at the same place, so the lesson geometry is unchanged: 176 px of floor from the pit, the blast square x 3624-3688, the `Checkpoint` at x=3760 (72 px beyond it) and the unchanged 720 px room. The validator accepts it (open floor from x 3584 to 3728, nothing above). The hint `HINT_TRAP_BOMB` is renamed `HINT_TRAP_STUMP` in all five catalogs and rewords "A touched bomb flashes, then explodes" to a stump that smokes and then explodes ("A touched stump smokes, then explodes. Jump over it or run clear"); still position-only and true in every state (it states the rule of the trap, not the state of the one in the room, so it stays true after the stump is spent), no key names, at most two lines; zone renamed `forest-0-traps-stump`. The room still teaches only the touch and the two free answers (jump, run clear); detonating from afar is **not** taught here (the tutorial plan puts that stump in the stone room, #235). **Mastered route re-measured** (`TrapsLessonTest`, author check, not a novice playtest): walking through the lit stump **6.12 s**, jumping over it **6.12 s** (about 6.1 s before, geometry and timing are the same), warning 0.78 s (0.8 s) and 1.18 s (1.2 s) with the assist, assisted route still passes. The healer tales (D41) mention no bomb or bottle ("a berry that bursts" left alone, it does not contradict a stump).
- **Other uses of the old `Bomb`:** the class, the `Bomb` object type, `BombExplosionEffect`, the shader and the bottle art stay and work. `forest-3.tmx` (now `forest-2.tmx`) still has one `Bomb` (id 54, x=656, y=320): it is **not replaced here** (D51: the author later kept the Bomb as its own trap type) because that level is outside this ticket's scope and the object sits at y=320, which is the top of the floor strip (its footprint is inside the ground), so it would also fail the new open-floor rule as it stands; replacing it needs a layout decision. The test rooms (`room-test.tmx`) use `Bomb` too, and `BombTest`, `RoomTest` and `RoomReplayTest` keep covering it.
- **Not decided or not verified:** how the sprites and the 2x blast look in motion (the 32x32 blast art scaled to 64x64 is the open visual question), the sound (the old "bounce" sound plays at detonation, no new one), any placement beyond forest-0 (#235), whether the stone's arc and the fireball height find a 16 px stump comfortably in play (measured headlessly: a standing hero's fireball hits the 16 px stump and the 24 px root, and stones thrown from a range of distances reach the stump; no novice playtest, #129-#131).
- **Tests:** `ExplosiveTrapsTest` (fixtures `explosive-*.tmx`, including `explosive-rooms.tmx` for the room re-entry tests), `TrapsLessonTest` (the real forest-0 room), `HintLeadTest` and `LocalizationLayoutTest` (hint), `TutorialLevelTest` (object census), `tools/test_check_tiled_links.py` (`ExplosiveTrapLinksTest`, agrees with every Java fixture).

## D48. Traps in the tutorial rooms: one new trap per lesson room

- **Status:** Implemented by [#235](https://github.com/jlogicgames/edgard_in_kimeria/issues/235), 2026-11-06 (revised the same day after review), from [D42](#d42-forest-trap-set-explosive-trap-choice-and-tutorial-plan). Automated tests only; nobody has played the new rooms, and nobody has seen the new telegraphs in motion in the running game. The author's acceptance of `forest-0` (2026-11-05) is of the revision **before** this change.
- **Rule relaxed on purpose (author, D42):** the recipe's "one new element per room" now reads "one new lesson element, plus at most one trap in the four middle rooms". The lever room stays pure; the traps room is unchanged apart from moving (D47 stump).
- **The trap comes first in each of the three rooms with a lever (changed in review):** entrance, trap, lever, lesson object. Three rules force this order, and no lever-first layout satisfies them together: (1) the lesson object must stay within one screen of the lever's reach (the lesson tests assert < 320 px, measured 316 px at most); (2) a hint needs about 160 px between its zone start and the thing it warns about for 0.9 s of fully visible text (`HintLeadTest`, measured: 162 px gives 0.93-1.0 s); (3) the trap hint must last past the trap's column and the next text must start beyond it (review item), so a walking hero never watches a text swap mid-crossing. Lever-first needs lever reach -> trap trigger 161 px + column 16-48 px + object lead 161 px = 338-370 px, over the 319 px cap in the wall (by 45 px) and platform rooms; in the ladder room it also put the armed root only 85 px from where a hero who walks off the ledge to the left lands (he was killed in the air). Trap-first needs entrance -> trigger 165 px (first message) + column + lever lead 161 px + object lead 161 px, with no cap problem. The stone room has no lever before the stone, so its stump stays after the stone. A retry after the trap now costs only the first few seconds (the root hit comes 2.6 s in).
- **Placements** (final `forest-0.tmx` x; every room grew only by what the trap, its 64 px jump envelope and its hint leads need, in tiles of 16; later rooms, the tile layer, `Deadline` and `Checkpoint` moved, ids unchanged, new ids 77-84; the levers of the ladder, wall and platform rooms moved right of their trap):

| Room | Trap | Where | Room length | Mastered route (headless) |
| --- | --- | --- | --- | --- |
| ladder (x 576) | `ThornRoot` (id 77), `zone` 64 | x 896, trigger from 832; lever 1080, ladder 1216 | 704 -> 896 px | 6.9 -> 8.82 s (jumps the root) |
| wall (x 1472) | `FallingBranch` (id 78) | column x 1744-1776, 64 px above the floor, zone x 1728-1776; lever 1944, wall 2096 | 640 -> 784 px | 5.1 -> 6.48 s (walks on) |
| platform (x 2256) | `FallingStone` (id 79), skin `forest` | column x 2544-2560 from the room top, zone x 2512-2560; lever 2728, platform 2880 | 640 -> 800 px | 9.6 -> 11.85 s (walks on) |
| stone (x 3056) | `ExplosiveStump` (id 80) | x 3488 on the near floor, between the stone (3328) and the chasm lip (3616); blast square x 3464-3528 | 528 -> 736 px | 4.8 -> 6.88 s walking through or jumping it, 8.47 s setting it off from afar and waiting |
| traps (x 3792) | unchanged (platform, stump) | | 720 px | 6.1 s |

  What forces each length (the minimum reached under all rules): *ladder* 896: first message 165 px (T = 832) + root column and 64 px landing + lever lead 164 px + the climb text lead (128 px) and the lever-to-ladder clearance (the lever's reach band ends 20 px past its x, and the existing test wants the ladder centre more than 120 px beyond that, so 216 px) + the 224 px ledge; *wall* 784: 165 + 48 (branch) + 164 (lever lead) + 162 (wall lead) + 96 px tail to the exit; *platform* 800: the same chain with a 16 px stone column and the 176 px ledge tail; *stone* 736: the stone sits 208 px from the entrance (its lead was 1.18 s and now is 1.02 s; 16 px less would break 0.9), the stump hint zone starts at the stone (the throw text must still show at the pickup spot), the stump is 164 px later (0.9 s lead), and the overhang may not start within 80 px of it (the 64 px floor rule and the 96 px headroom rule of D44/D47), then the unchanged 48 px overhang lead, chasm and far side. Nothing was relaxed: not the 0.9 s lead, not the lever-to-object cap, not the 64 px floor rule. The two `TutorialLevelTest` thresholds "wall-lever and platform-lever message lead the lever by 200 px" became 160 px, the same 0.9 s as `HintLeadTest`, because those messages now start after the trap text instead of at the room start.
- **Hint zones and texts** (new keys in all five catalogs, `Msg`, `LocalizationLayoutTest`; plain wording, no key names, two lines (D49 made it 39 px / 608 px, D50 now 20 px / 400 px; was 13 px / 200 px), true in every state because zones are position-only). A trap text covers the whole crossing: its zone ends at or beyond the trap's column, and the next text starts there (`HintLeadTest.eachTrapHintStaysTheZoneTextAcrossTheTrapsWholeColumn`, `TutorialLevelTest`):
  - `HINT_LADDER_ROOT` (zone x 592-912, from the room start): "Thorns rise when you come near. Jump over it".
  - `HINT_WALL_BRANCH` (x 1488-1776): "A branch falls soon after you walk under it. Run on or jump".
  - `HINT_PLATFORM_STONE` (x 2272-2560): "A shadow on the ground shows where a stone will fall. Do not stand under it".
  - `HINT_STONE_STUMP` (x 3322-3576, from the stone's pickup spot): "A thrown stone lights the stump from afar. It smokes, then blasts. Or jump it". The throw message keeps the stone's pickup spot, so the lever lesson stays the first and last word of the room; the stump text never mentions the lever.
  The lever hints keep their 0.9 s lead (zones start about 164 px before the lever's reach); zones of a room butt against each other, and the controls zone still spans the room.
- **Rules per trap:**
  - *Thorn root:* triggered at x 832 (zone 64 either side), rises 0.8 s later (1.2 s with the assist); walking straight in is a hit 2.6 s after the entrance and one very cheap retry; a running jump from 2 to 66 px before the root clears it (measured); the root stays up for the rest of the attempt but is 200+ px from the ladder, so a hero who drops off the ledge to the left, holding Left the whole way and then jumping, never meets it (tested). The hero never needs to go back past it.
  - *Falling branch:* walking on is safe from every start inside the zone, and a running jump from anywhere in the zone is too; standing still in the column is a hit; stepping back out of the column is safe. The landed branch is harmless scenery.
  - *Falling stone:* the shadow shows during the 0.8 s warning; walking on is safe from every start, and so is a running jump; waiting under it is a hit. The stone starts at the room top (under the D38 slab).
  - *Stump:* touch lights it (walking on through it is safe, as in the traps room); a thrown stone lights it from 2 to 100 px before it (hits from beyond the 36 px blast reach exist), costs no ammunition and is **not consumed** (D47): it drops where it hit, the hero waits out the 0.8 s fuse and picks it up again, still the stone that works the lever (so no second stone is needed; a stone that falls into the chasm still comes home, D39). The bypass is the D47 floor bypass: a jump from 4 to 70 px before the stump clears it without lighting it, with no ammunition at all (30 of 34 sampled take-offs). The blast does not reach the entrance, the stone's home, the lip, the throwing spot or the exit.
- **Retry:** every trap is rebuilt by a retry, Restart Level and room entry. A retry on the first visit makes the stump whole again.
- **Tests:** `LadderLessonTest`, `WallLessonTest`, `PlatformLessonTest`, `StoneLessonTest` (new per-trap tests: placement, telegraph, scripted walkers and jumpers at every offset, one cheap retry and what it restores, soft-lock, zero ammunition, the held-Left drop from the ladder top, no leak into other rooms), `HintLeadTest` (trap leads, lever leads, trap text across the column), `TutorialLevelTest` (census, room widths, zone butting, leads, text past the column), `RoomCeilingTest` (the stone starts under the slab), `LocalizationLayoutTest`, `FallingTrapsTest`/`ExplosiveTrapsTest` (shipped-level guards updated: `forest-0` has exactly one branch, one stone and two stumps, `forest-1` and `forest-3` (now `forest-2`) none). The old geometry sweeps (hint coverage, label overlap, lesson geometry) run with the room's trap removed so teleported standing heroes are not killed; the trap cases are separate tests, and the route tests (taught route, retry, restart, soft locks) run with the trap in place and jump or walk past it.
- **Foliage over the branch (#421, 2026-11-17):** the branch no longer hangs in open sky. A `Decor:trunk` (id 102, x 1736) stands on the floor behind the branch's knob, and a new decor kind `crown` (id 103, x 1696, 96×40, `art/objects/decor/crown.grid`) hangs from the room top over the trunk's cap, as in the original screen (S7: trunk, canopy, branch at mid height). The branch, its zone, its timing and its tests are unchanged; the cracked joint (#361) lies right of the trunk, against the sky. The crown is a hanging kind (`hangs` in `Decor.KINDS`): `check_tiled_links.py` holds its top edge to the room's top or a solid's underside, the HangingVine rule, instead of standing it on a solid. Decor tier over forest-0's map `background` `4a92b8` (D92) and its tile layer, measured after #455: crown outline 0.087, body 0.119 (ceiling 0.20, body 0.08 to 0.20); the new trunk placement outline 0.121, body 0.119 (by day; over the night `2c3f66` with the D92 night palettes: crown 0.111 / 0.180, trunk 0.095 / 0.160); the branch stays at 0.463 (resting) and 0.429 (rustle), and the joint's own edges at 0.416 with or without the tree behind it.
- **Not decided or not verified:** how the rooms look and feel in the running game (the stone starts flush with the room top), the novice reading of the hints, the translations (de, pl, uk, be are drafts like the other hints), the gamepad and touch feel of the jumps over the root and the stump, and whether the four longer rooms (+144 to +208 px) still feel short to the author, who asked for short rooms: the trap, its envelope and two hint leads are the cost.

## D49. Hint font sizes: zone message 3x, label above the hero 1.5x

- **Status:** Superseded by D50 (sizes, widths, `HINT_TRAP_PLATFORM` wording and the 8 px bound are back or changed there). Implemented by [#249](https://github.com/jlogicgames/edgard_in_kimeria/issues/249), 2026-11-06, from the author's feedback after playing `forest-0` ("the general hint is too small: 3 times larger; the contextual hint above the player 1.5 times larger"). Automated tests only; not seen in the running game.
- **Sizes (logical px, the 640x360 view):** the zone message (D33, the map-authored `Hint` text) was 13 px / 200 px wide and is now **39 px (3x) / 608 px wide** (the menu width: the 640 px screen minus the 2 x 8 px `HintLayout.SIDE_MARGIN`... laid out in 608 like every other screen-wide text), a new baked font size. The contextual label over the hero (pickup, lever, ladder, controls, fireball-full) was 13 px / 200 px and is now **20 px / 300 px wide** (13 x 1.5 = 19.5, rounded to the existing 20 px size, so no extra font; the width scales with it). All other 13 px text (FPS, menu hint, touch-button labels, 62 px labels) is unchanged. `Hud.ZONE_FONT_SIZE`, `CONTEXT_FONT_SIZE`, `ZONE_WIDTH`, `CONTEXT_WIDTH` are the single source; `FontCharacters.SIZES` gained 39 and `assets/fonts/generated/QuestSquare-39.{fnt,png}` was baked with `./gradlew lwjgl3:bakeFonts` (the other four sizes came out byte-identical).
- **Unchanged on purpose:** the zone anchor (45% down the zone, `Player.HINT_ZONE_HEIGHT_FRACTION`), the 0.35 s dwell, the 2.5 s linger and the fade/slide (`HintTransition`), the 24 px `HintLayout.GAP`, the top/bottom/side margins. `HintLayout.contextTop` has an overload taking each label's own cap height, because the two channels now use different fonts.
- **Texts:** at 39 px / 608 px every hint of all five languages wraps to at most two lines except `HINT_TRAP_PLATFORM` in Ukrainian and Belarusian (3 lines). Those two were shortened ("...Падіння в яму лише повторює спробу" became "...Яма лише повторює спробу", the Belarusian likewise); the other languages and all other keys needed no change. The English/German/Polish wording of that hint is untouched.
- **Tests:** `LocalizationLayoutTest` now measures the zone messages in the real 39 px font at 608 px and the fireball-full label in the 20 px font at 300 px, asserting a **line count of at most two** (`GlyphLayout.runs`) instead of the old pixel threshold (40 px, which at 13 px also let a third line through); the widest-contextual-stack test uses the two real fonts and the 24 px gap rule unchanged. `HintGeometry` (used by the lesson tests) measures with the same two fonts.
- **One bound relaxed, with the measurement:** `LadderLessonTest.messageAndLiveLabelsNeverOverlap...` allowed the lowered label to touch the top of a hero's hitbox by 8 px when the hero is not standing on the floor (D33's one unavoided case). With the taller message the measured worst case is **10 px**, on the ledge (hero y 160, x 1220-1224); the bound is now 12 px. Standing on the floor is still 0 (no overlap), and the 24 px message-to-label gap is unchanged in every case.
- **Not verified:** how the 39 px text reads in the running game (the 3x pixel font on a 640x360 view, the two-line message next to the HUD and the pit/ceiling in each room), the touch layout, and the web build at runtime.

## D50. Hint fonts halved after D49, label raised above the hero

- **Status:** Implemented by [#254](https://github.com/jlogicgames/edgard_in_kimeria/issues/254), 2026-11-06, from the author's feedback after playing D49 (the uk zone message ran across nearly the whole screen; the label was drawn on top of the hero). Automated tests only; not seen in the running game.
- **Sizes (logical px, 640x360 view):** zone message 39 -> **20 px** ("50% smaller", the existing baked 20), width 608 -> **400 px** (inside the view with 120 px either side; two lines in all five languages, tested). Label above the hero 20 -> **13 px**, width 300 -> **200 px**. The author asked for 50% of 20 = 10 px, but no 10 px size is baked and a 10 px QuestSquare is below the pixel font's readable grid, so the smallest existing size (13, the pre-D49 size) was taken instead: **this is 65%, not 50%, of the D49 size**. Say so if a real 10 px is wanted (it needs a new baked size). `FontCharacters.SIZES` loses 39 (unused); `QuestSquare-39.{fnt,png}` removed. `Hud.ZONE_FONT_SIZE`, `CONTEXT_FONT_SIZE`, `ZONE_WIDTH`, `CONTEXT_WIDTH` remain the single source.
- **Label raised:** the hero-anchored label (controls, ladder, carried item, lever beside the hero) was anchored 12 px below the sprite's top edge and grew downward over the hero. `Player.HINT_PLAYER_OFFSET_Y` was **-24** (24 px above the sprite top, the label 36 px up) and the author later tuned it to **-6** (18 px higher than the original +12, 18 px lower than -24, so the label sits closer to the hero and is not detached from it; author-edited 2026-11-06); its bottom edge (anchor minus one cap height, about 10 px) is then about 14 px above the sprite top, clearing the head, the raised sword and a climbing hero. Targets lower than the hero (`HINT_TARGET_OFFSET_Y` 24) still anchor to the nearer of the two, so a lever's label follows the hero's new height. The 24 px gap to the zone message may still push the label lower when a message is present near the screen top (D33's unavoided case).
- **Unchanged:** zone anchor 45%, 0.35 s dwell, 2.5 s linger, `HintLayout.GAP` 24, all margins, `HintLayout`.
- **Texts:** uk and be `HINT_TRAP_PLATFORM` back to the full pre-D49 wording (two lines at 20 px / 400 px); no other text changed.
- **Tolerance:** `LadderLessonTest` label-over-hero bound for an airborne/climbing hero is back to **8 px** (D49 had relaxed it to 12); it passes. A hero on the floor is still 0.
- **Not verified:** how it looks and reads in the running game (13 px label and 20 px zone text on 640x360, label clearance on ladder and with sword raised, the touch layout), web build at runtime.

## D51. forest-3 renamed forest-2; the bomb stays a separate trap

- **Status:** Implemented by [#262](https://github.com/jlogicgames/edgard_in_kimeria/issues/262), author decisions of 2026-11-06. Automated tests only; the renamed level was not played by hand.
- **Rename:** the boss level `forest-3` is now `forest-2`, so the Forest order is `forest-0` (tutorial) → `forest-1` → `forest-2` (boss). This closes the open question "`forest-2`?" of D32: there is no extra level between them. `assets/tiles/forest-3.tmx` became `assets/tiles/forest-2.tmx` (`git mv`; the map content has no level name inside), and `KimeriaGame.LEVEL_NAMES` is `forest-0`, `forest-1`, `forest-2`. Tests, the web release check (`tools/check_web_release_artifact.py` and its test) and the docs follow. Dated records above keep the old name and say "(now `forest-2`)" where they quote it; `forest-3` in this entry and in such records is intentional history.
- **Saves are unaffected:** a save is only the zero-based next-level index plus the `level-order` key (D33); it stores no level name, and the list keeps its length and order (index 2 was and is the boss level). So existing saves and Continue work unchanged, the pre-`forest-0` migration (index 1 = the boss level) is unchanged, and `SavedProgressTest` and `CampaignFlowTest` pass. Artifact and coin keys are in-memory only (nothing persists them), so no renamed key can be lost.
- **Bomb:** author decision of 2026-11-06: the bomb is **not replaced** by the exploding stump (D42 said "redraw or replace"; D47 swapped the tutorial one and left the old `Bomb` in the boss level). `Bomb` stays its own trap type, to be redrawn and to explode with the shader (the redrawn art is [#263](https://github.com/jlogicgames/edgard_in_kimeria/issues/263)). D47's statement that the class, the object type, `BombExplosionEffect` and the shader stay is therefore the final plan, not a stopgap, and the one `Bomb` in `forest-2.tmx` (id 54) stays.
- **Not verified:** the renamed level in the running game (desktop and web), and the bomb art (redrawn later, see D60).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the forest `Bomb` becomes a leg-hold trap and the bomb moves to the Fortress later. **Done by [D128](#d128-the-leg-hold-trap-replaces-the-forest-bomb-561-2026-11-22) ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561)):** the one forest `Bomb` (id 54) became a leg-hold trap; the `Bomb` class, art, shader and tests stay for the Fortress.

## D52. Touch pause button at the top centre

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Status:** Implemented by [#259](https://github.com/jlogicgames/edgard_in_kimeria/issues/259), 2026-11-06, after the author found no way to open the menu on a phone. Automated tests (`TouchPauseButtonTest`). Author checked on a real touch device on 2026-11-07: the button works (the author's one-line report; device, browser and which screens were not recorded).
- **What:** `TouchControls` draws a round pause button (`assets/images/HUD/PauseButton.png`, the joystick disc with two white bars; drawn like the other buttons, at 55% opacity, 90% pressed) at logical (320, 19), drawn radius 13, **hit radius 26 (52 px across)**. A finger that *starts* on it is the touch twin of Esc / gamepad Start: `Player` (play, death, victory), the room-fade branch and `updateHealer` all read `TouchControls.pausePressed()`, an edge-triggered flag. Healer dialogue also shows the button (`update(active, pausable)`; the stick and buttons stay play-only).
- **Why there:** the top centre is the one free spot in play. Left: coin and artifact HUD (ends near x 200). Right: fireball stock (starts at x about 526, further left only while the debug FPS counter shows). Below: boss label from y 32. Stick (left bottom) and action buttons (right bottom) are far away, hints stay inside y 52..320, and in healer dialogue the portraits (y 32..120) and choices (y 252+) are clear.
- **Left-handed (D9):** the centre is its own mirror image, so the button does not move; it is placed through the same mirror helper as the other controls, and a test checks both modes and that no other control's centre pauses.
- **Pause menu by touch:** unchanged; its buttons already respond to `justTouched` and the touch position.
- **Portrait:** the game is a fixed 640x360 `FitViewport`, so portrait is a letterboxed small view and the button shrinks with it (about 52 px logical, smaller than a thumb on a narrow phone). Portrait got its own layout in D53 (#226): the picture stays at the top and the button keeps its place in it, with a larger hit circle.
- **Not verified in detail:** beyond the author's "works" report, the healer-dialogue case, both handedness layouts, portrait, thumb reach and accidental taps while moving were not recorded as checked. Still open as itemised cases in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) (release acceptance: [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144)).

## D53. Mobile browser: portrait strip, rotate hint, fullscreen, wake lock, home-screen app

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Status:** Implemented for [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), 2026-11-07. Automated tests plus a headless-browser look at the release build in a 390x844 phone emulation (Android user agent): picture on top, controls in the strip, pause button and hint visible. **Not verified on a real iPhone or Android phone** when written (see "Not verified"). *Update 2026-11-07:* the author then checked a real iPhone in Safari (see "Update" below); #226 is closed.
- **Portrait layout (`ui.TouchLayout`, `ui.PlayfieldViewport`, `TouchControls.setLayout`):** with a touch screen and a window whose strip below the width-fitted 640x360 picture is at least 190 units tall (a 390 px phone: 625 px of strip), the picture is pinned to the **top** of the window and the stick and the Jump / Ranged / Action buttons move into the **strip below**, in their own 360-unit-wide space (about 1.08 px per unit, so the 44-unit stick and 32-unit buttons are thumb-sized; at the picture's 0.61 px per unit they would not be). Nothing is drawn over the playfield. Left-handed mode (D9) mirrors the strip layout. Otherwise (landscape phone, 4:3 tablet window, no touch screen) the layout is unchanged: full fit, controls over the picture. The strip is cleared to a dark colour, the scene colour only behind the picture (scissor).
- **Why top-aligned, not centred:** the free space is then one block under the picture where both thumbs rest, instead of two bars. Cost: the picture sits against the top edge, and the pause button (top centre of the picture) is a reach for a thumb.
- **Pause button (D52):** stays in the picture at logical (320, 19) in every layout. In portrait its hit circle grows from radius 26 to **40 units** (about 48 px across on a 390 px phone; at 26 it was about 32 px). Drawn size is unchanged.
- **Rotate hint:** a one-line `ROTATE_HINT` (en, de, pl, uk, be) is drawn at the top of the strip in portrait, in menus too. It is text only; the game does not lock or force orientation (browsers cannot lock it outside fullscreen / installed mode anyway). **Revised by [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25):** the hint is now a large prompt, a turning phone pictogram over two lines of 30 px text, in play too; it is still not a lock.
- **Fullscreen:** `DisplayControl` (core) is implemented by the web launcher with the browser Fullscreen API on the whole page, and adds the same "Display: Fullscreen / Windowed" Options item the desktop build has, **only where `document.fullscreenEnabled` is true** (Android Chrome, desktop browsers). **iPhone Safari has no page Fullscreen API** (it exists on iPad), so the item is not offered there: iOS cannot be made fullscreen from a page. The only iOS route is Add to Home Screen (next point).
- **Home-screen app:** the release `index.html` gets `apple-mobile-web-app-capable`, `mobile-web-app-capable`, status bar style `black` (not `black-translucent`, which would draw the picture under the notch), title, theme colour, `manifest.webmanifest` (`display: fullscreen`, falling back to `standalone`), a 180 px `apple-touch-icon.png` and a 512 px icon. The icons were the 32 px hero favicon enlarged with nearest-neighbour on a dark square (an author decision whether to commission real icon art); since 2026-12-04 they are the Kimeria shield with the sun ([D187](#d187-the-app-icon-is-the-kimeria-shield-with-the-sun-on-every-platform-785-2026-12-04-amends-d53)). Launched from the home screen the page has no Safari toolbars, which is the closest thing to fullscreen on an iPhone. `tools/check_web_release_artifact.py` now requires these files and tags.
- **Landscape fit:** the generated page used `height: 100vh`, which on iOS Safari is the *large* viewport (under the toolbars), so the bottom of the canvas was cut off. The release build now adds `height: 100dvh` (and the launcher injects the same at runtime for the dev server), blocks page scroll / rubber-band / pinch-zoom (`maximum-scale=1, user-scalable=no`, `touch-action: none`, `overscroll-behavior: none`), and re-sends a `resize` after `orientationchange` and visual-viewport changes. **In a normal Safari tab the browser toolbars still take space and cannot be hidden by a page**: landscape in Safari shows the whole picture, but smaller. Only the home-screen app removes the toolbars.
- **Screen wake lock:** the launcher requests `navigator.wakeLock.request('screen')` on the first touch / click / key, re-requests it on `visibilitychange` (the browser drops it whenever the page is hidden), and ignores failure. It is held while the page is visible, **including menus and pause**, not only during play: simpler, and a paused phone is usually about to be picked up again; the cost is that a forgotten open tab keeps the screen on until it is closed or hidden. Unsupported browsers (iOS before 16.4 in Safari, older Chrome) keep auto-locking as before. The auto-lock timeout the author saw was not measured.
- **Touch detection:** the web launcher now also treats `'ontouchstart' in window` as touch, not only `navigator.maxTouchPoints > 0` (the latter read 0 in one emulation; real iPhones report > 0).
- **Tests:** `PortraitTouchLayoutTest` (layout decision for phone, landscape, no touch, tablets; strip maps pixels to units; every control inside the strip with its grab radius; stick, Jump, Ranged and Action driven from the strip in both handedness modes; touches on the picture never drive them; pause works in the picture and has the wider portrait target; landscape unchanged), `TouchPauseButtonTest` unchanged and green, `test_web_release_artifact.py` for the mobile metadata. Localization validation covers the new key and its glyphs (the uk text avoids the em dash, which the baked fonts lack).
- **Update, 2026-11-07 (author, real iPhone, Safari tab):** portrait and landscape layouts are OK and the screen stays on during play, so the **wake lock is confirmed**. **Fullscreen and the Add to Home Screen app were dropped as not needed (author decision):** the code stays (`DisplayControl`, the manifest, the home-screen metadata, the Options "Display" item where the Fullscreen API exists), but nothing is required of it and it is not on the acceptance list. Remaining checks (Android, tablets) are in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).
- **Not verified when written (history):** a real iPhone (Safari tab and home-screen app), a real Android phone (fullscreen item, wake lock), thumb comfort of the strip layout and the 48 px pause target, whether the home-screen status bar and safe-area insets look right, the actual auto-lock timeout, orientation changes on a device (only a resized desktop window was tried). Then tracked by #226, now by [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) and [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144).

## D54. Landscape: stick and buttons in the side bars beside the picture

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Superseded in part by [D56](#d56-touch-landscape-the-controls-never-cover-the-picture):** the 24-unit minimum bar and the "16:9 / 4:3 keep the controls over the picture" rule below no longer apply; every touch landscape window now gets bars of at least 104 units.

- **Status:** Implemented as a follow-up to D53 / [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), 2026-11-07, after the author's iPhone test (landscape in a Safari tab: the stick and buttons covered the picture although empty bars were left and right of it). Automated tests only when written; **not verified on a real phone** then (the bars are 30 to 140 units wide on real phones, see below; thumb comfort of the column is a guess). Superseded by D56. *Update 2026-11-07:* the author found the iPhone landscape layout OK after D56; Android and tablets remain in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).
- **Decision (`ui.TouchLayout.sideBars()`, `TouchControls`):** a touch window that is not portrait and is wider than 16:9, with each bar at least **24 picture units** wide (bar = (window width / (height / 360) - 640) / 2), uses the side layout. Controls space = the whole window at the picture's scale (X from the window's left edge, 360 units high, picture at X offset `sideBar()`). The **stick sits in the left bar, the three buttons in a single column in the right bar** (Action y 108, Ranged y 190, Jump y 272; stick y 270), mirrored in left-handed mode (D9). Each is centred in its bar when the bar is wide enough, otherwise as far out as fits (stick 52 units from the window edge, buttons 46.4 units), so the overlap with the picture is the smallest possible. The pause button (D52) is untouched: top centre of the picture, landscape hit radius 26, drawn in the picture.
- **Measured bar widths (picture units):** iPhone landscape 844x390 without toolbars 69.5; 19.5:9 with Safari toolbars (844x330) 140; 844x300 about 186. A stick needs 104 (radius 44 plus margin on both sides), so on the full-height window it still overlaps the picture by about 27 units (translucent), the button column by about 9; with toolbars both fit completely. A window of exactly 16:9, a 4:3 tablet and a desktop (no touch) have no bars and keep the old layout (controls over the picture, unchanged); portrait keeps the D53 strip.
- **Why a column:** the old triangle is 134 units wide, which would overlap the picture by about 90 units in a 69-unit bar; a column is 64 wide. Cost: the buttons are no longer in the triangle the desktop touch layout uses, so muscle memory from the over-picture layout does not carry over.
- **Hit areas:** stick grab radius is 60 units (was 76) in this layout so it reaches less into the picture; button hit radius unchanged (38.4). A finger that starts on the picture never drives a control (tested over the whole picture for bars wide enough; in the narrow case only the overlapping edge is shared by design).
- **Rendering:** the bars are cleared to the same dark colour as the portrait strip with the scene colour scissored to the picture (before, the bars showed sky colour and looked like part of the game); the controls are drawn in their own viewport covering the whole window, then the game view is restored.
- **Test change, stated plainly:** `PortraitTouchLayoutTest.theLandscapeLayoutIsUnchangedWithoutAPortraitLayout` used an 844x390 window as its "controls over the picture" case; that window now has side bars, so the test uses a 1024x768 4:3 window instead (same assertion: stick at 80 units over the picture). No tolerance was changed.
- **Tests:** `SideBarTouchLayoutTest` (layout decision for iPhone 14/15/Pro Max landscape, with and without toolbars, 16:9, 4:3, no touch, portrait; space mapping; controls fully inside wide bars and as far out as fits in narrow ones; stick and all buttons driven in both handedness modes on four windows; picture touches never drive them; pause still works and a bar touch does not pause).
- **Not verified:** a real iPhone or Android phone; whether a 70-unit bar is wide enough for the stick to feel right (alternative: shrink the controls a little in narrow bars); the iPad / Android tablets with other aspect ratios; Safari toolbar show/hide changing the window size mid-play (the layout follows `resize`, not tested on a device).


## D55. Touch controls: new light, high-contrast art (refines D53 / D54)

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Status:** Implemented as a follow-up to [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), 2026-11-07, after the author's iPhone test: with the dark strip and side bars (D53, D54) the old controls (dark grey discs at 55% alpha) were hard to see. Automated tests plus a headless-browser look at the release build (390x760, 844x390, 640x360); not verified on a real phone when written. *Update 2026-11-07:* the author accepted the light controls on a real iPhone; Android is in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).
- **Decision:** the stick base, knob, Action/Ranged discs, Jump arrow and pause button use new art under `assets/images/HUD/touch/` (`disc`, `base`, `knob`, `jump`, `pause`, each with a `-down` pressed variant for the buttons and knob), same 64x64 / 32x32 sizes and the same drawn radii. Light cream fill, 2 px white ring inside a dark navy outline (the navy reads on sky, the white on the dark bars and ground), dark navy icons; pressed state is amber and drawn 8% smaller. Idle alpha 0.94 (was 0.55 / 0.85), pressed 1.0. ~~The Action and Ranged buttons **keep their text labels** (they change with the situation: Sword / Use / Pick up / Turn on / Fireball / Throw / Empty and so on, in five languages; the author ruled out icons). The labels are drawn in dark navy `TouchControls.LABEL_COLOR` (13 px) instead of white because the buttons are light; the portrait rotate hint stays white on the dark strip.~~ **Superseded by [D138](#d138-the-touch-action-and-ranged-buttons-show-pictograms-not-text-492-2026-11-24) (2026-11-24, [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492)):** the two buttons now carry pictograms and no text, `LABEL_COLOR` and the label widths are gone; the portrait rotate hint stays text, white on the dark strip. The old `Joystick.png`, `JumpButton.png`, `Knob.png`, `PauseButton.png` are untouched and no longer loaded by `TouchControls` (no other user in the code). They were deleted on 2026-11-20 with the unused `Tileset/Village_tileset.png` (art review of #236).
- **Source and tooling:** hand-authored pixel grids in `art/hud/touch/*.grid` (left half, mirrored; same format as the forest traps), exported by `tools/touch_control_sprites.py` into the PNGs and the contact sheet `docs/references/touch-controls-art.png`. The grid text was first laid out by a one-off script, then treated as the art; edit the grids, not the PNGs. `validateSpriteArt` now also checks these nine PNGs (native size, indexed, at most 16 colours, binary alpha) via `sprite_layouts.TOUCH_CONTROL_SIZES`.
- **Label fit (superseded by [D138](#d138-the-touch-action-and-ranged-buttons-show-pictograms-not-text-492-2026-11-24): no label is drawn on the buttons any more, and `LocalizationLayoutTest`'s touch label width tests were removed with them; kept as the record of what the numbers were) (test change, stated plainly):** the new art has about 5 px of dark outline and white ring on every side, so the cream area is about 51 px wide on the Action button and about 43 px on the smaller Ranged button. Measured at 13 px (all five languages): the widest one-line labels are be `NO_ACTION` "Няма дзеяння" 59 px, de `NO_ACTION` "Keine Aktion" 53 px, de "Einschalten" / "Ausschalten" 48 px; Ranged labels are at most 40 px. Labels now wrap at `ACTION_LABEL_WIDTH` 50 px / `RANGED_LABEL_WIDTH` 40.4 px (diameter minus 14, was minus 2) and may take two lines. `LocalizationLayoutTest` previously required every touch label on a single line within 62 px (Action) / 52.4 px (Ranged); it now requires every word to fit 50 / 40.4 px, at most two lines and height at most 32 (the old height limit is kept), and also covers `NO_ACTION`, which was missing. That is a stricter width and a looser line count, both measured above; no label is wider than the cream area.
- **Layouts:** unchanged (positions, hit areas, D52 to D54). Over-picture layouts (16:9, 4:3, narrow bars) use the same art; the dark outline and white ring keep it readable on sky and ground, at the cost of covering the picture at 94% instead of seeing through it at 55%.
- **Tests:** `TouchControlArtTest` measures the shipped PNGs and the label colour with WCAG luminance (fill vs dark bar at least 7:1, label colour vs idle and pressed fill at least 7:1, knob vs base at least 3:1, outline or ring at least 3:1 against bar, sky and ground, opaque centres, pressed differs from idle, alpha at least 0.9). Existing touch layout tests pass unchanged; no threshold was changed.
- **Previews:** `docs/references/touch-controls-art.png` (all sprites on bar, sky and ground), `touch-controls-portrait.png` (390x760), `touch-controls-landscape-bars.png` (844x390), `touch-controls-landscape-640x360.png` (16:9 touch window; before D56 this showed the controls over the picture).
- **Not verified when written:** a real iPhone / Android phone (sunlight glare, finger occlusion, whether the cream is too bright at night); the author's taste on the palette (cream / amber / navy) and the dark label text. The author accepted the look on an iPhone on 2026-11-07; Android, daylight and dark-room checks remain in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).

## D56. Touch landscape: the controls never cover the picture

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Status:** Implemented as a follow-up to D54 / D55 / [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), 2026-11-07, after the author's test in a ~16:9 touch window (634x360 picture, no bars by D54, so the stick and buttons covered the game). Automated tests plus a headless-browser look at the release build (640x360, 844x390, 1280x720, 390x760); not verified on a real phone when written. *Update 2026-11-07:* the author found the landscape layout OK on a real iPhone (Safari); tablets and Android remain in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277).
- **Decision (`TouchLayout`, `PlayfieldViewport`, `TouchControls`, `KimeriaGame`):** on a touch window that is not portrait the stick and buttons are *always* in side bars, never over the picture. Each bar is at least `REQUIRED_BAR` = **104 picture units** (the stick needs 2 x (radius 44 + margin 8) = 104, the button column 2 x (hit radius 38.4 + 8) = 93, so the larger one rules and both bars are equal). The picture is drawn at `min(height / 360, width / (640 + 2 x 104))` pixels per unit (`PlayfieldViewport.setMaxScale`) and centred both ways; a wider window simply gets wider bars (D54 behaviour, e.g. 844x330 is unchanged at 140.4 units); a taller window gets dark bands above and below. The controls space is the whole window at the picture's scale with the picture at offset (`sideBar`, `sideTop`); the stick and the buttons are centred in their bars (52 units from the window edge when the bar is 104). Desktop without touch and the portrait strip (D53) are unchanged.
- **Measured picture scale (pixels per unit; share of the full fit):** iPhone landscape 844x390 without toolbars 0.995 (91.9%, picture 637x358 px instead of 693x390, bars 104); 844x330 with toolbars 0.917 (100%, bars 140); 844x300 0.833 (100%); 932x430 1.099 (100%); 640x360 0.755 (75.5%, picture 483x272); 1280x720 1.509 (75.5%); 1024x768 tablet 1.208 (75.5%); 1366x1024 1.611 (75.5%); 500x480 0.590 (75.5%).
- **Floor:** 75.5% (= 640 / 848) is the worst case for any window narrower than or equal to 848:360, and wider windows are better, so the picture never drops below 75.5% of what it was; the author's suggested 60% floor is never reached and no smaller-bar fallback exists. If a smaller bar is wanted on tiny screens, `REQUIRED_BAR` is the one number to change (the stick would then overlap the picture).
- **Hit areas:** the stick grab circle is `min(60, bar - stick centre)` = 52 units at the minimum bar, so it ends exactly at the picture's edge; a finger that starts on the picture never drives a control (tested on a grid of picture points, both handedness modes, 5 windows). The pause button (D52) stays at the top centre of the picture; because the picture can be drawn at 0.755 px per unit its hit radius is `max(26, 24 px / scale)` units, i.e. never under 48 px across (31.8 units at 640x360).
- **Test changes, stated plainly:** `SideBarTouchLayoutTest`: the test that required no bars on 16:9 / 4:3 / 680x360 windows and a 24-unit minimum is replaced by one requiring bars of at least 104 units, a picture of at least 75.5% of the full fit and the measured scales above for 13 window sizes; the "narrow bar, controls as far out as fits" test (the stick overlapped the picture by about 27 units) is replaced by an "every control completely inside its bar on 7 windows" test and a minimum-bar geometry test; the old stick-grab allowance of one margin into the picture (`nearEdge`) is gone (a touch on any picture point must now drive nothing); controls-space Y now carries `sideTop`; the pause test adds 640x360 and 1280x720 and a new test pins the 48 px pause target. `PortraitTouchLayoutTest.theLandscapeLayoutIsUnchangedWithoutAPortraitLayout` used a 4:3 window for "controls over the picture"; that window now has bars, so the test (renamed `theOverPictureLayoutIsUnchangedWithoutATouchLayout`) checks the same classic layout by setting no `TouchLayout` on `TouchControls`; that layout is now reachable only that way. `PlayfieldViewport.setMaxScale` itself is not unit-tested (it needs a GL context); it was checked in the browser previews.
- **Previews (`docs/references/`):** `touch-controls-landscape-640x360.png`, `touch-controls-landscape-bars.png` (844x390), `touch-controls-landscape-1280x720.png`, `touch-controls-portrait.png`.
- **Not verified when written (iPhone landscape later found OK by the author, 2026-11-07; the rest is in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)):** a real phone (is a picture 8% smaller on a full-height iPhone acceptable? is a thumb comfortable 52 units from the edge?); iPad / Android tablet; touch laptops (a Windows touch screen also gets the side layout because the peripheral reports touch).

## D57. Web canvas backed with physical pixels (refines D53 / D56)

- **Supported, not frozen ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** implemented. D61 cancelled only the *native* mobile version; the browser version on touch screens is supported, and a problem found on it in a playtest is real work. The "not verified" and "still open" lines below are the record of what was checked when this was written; the standing device-check campaign they tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277) stays cancelled (D61), a real-device check named by an issue is not.
- **Status:** Implemented as a follow-up to [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226), 2026-11-07, after the author's iPhone test of D55/D56 ("text completely unreadable, graphics squeezed, pixel artifacts"). Automated tests plus a phone-emulated headless browser (devicePixelRatio 3, touch) on the release build before and after; not verified on a real phone when written. *Update 2026-11-07:* the author confirmed on a real iPhone (Safari) that text and pixel art are sharp; the frame rate is still not measured on a device.
- **Root cause (measured, not guessed):** `WebLauncher` left `WebApplicationConfiguration.usePhysicalPixels` at its default `false`, so the gdx-teavm backend sized the canvas backing store in *CSS* pixels (`canvas.width = window.innerWidth`). On an iPhone (`devicePixelRatio` 3) a 390x844 CSS window had a 390x844 backing store that the browser then stretched 3x with its own smoothing. Probe at DPR 3 on the pre-fix release build: canvas 390x844 / 844x390 / 844x330 for CSS boxes of the same size. On top of that D53/D56 draw the 640x360 picture at 0.61 px per unit in portrait and 0.92 to 0.99 in landscape, so the baked bitmap fonts (13 to 30 px) and the sprites were first *minified* to well under 1 backbuffer pixel per source pixel (dropped rows and columns, which is what made letters unreadable) and then magnified 3x by the browser. Texture filters were not the cause: sprites and the baked font pages are already `Nearest` (`Assets`); only the portraits and HUD icons use `Linear`, and that is right for them.
- **Decision:** `config.usePhysicalPixels = true` in `WebLauncher`. The backend now sets `canvas.width = innerWidth x devicePixelRatio` (CSS size unchanged), `Gdx.graphics.getWidth()/getHeight()` and the back buffer are the same physical size, input is scaled by the backend to canvas pixels, so `resize`, the viewports, the D53/D56 layout maths (all in picture units), `HdpiUtils.glScissor` and the scene buffer (`ensureSceneBuffer`, ratio 1) stay correct unchanged. The picture is now drawn at **1.83 px per unit in portrait** (was 0.61) and **2.99 at 844x390, 2.75 at 844x330** (was 0.99 / 0.92), always with `Nearest` filtering. Desktop (LWJGL) is untouched; a desktop browser with `devicePixelRatio` 1 behaves as before, with ratio 2 it is now sharp instead of blurry.
- **Only pixel constant that needed a fix:** the pause button's minimum hit radius (D56, 24 px) is now 24 *CSS* px: `TouchLayout.pixelRatio()` (set from the new `DisplayControl.pixelRatio()`, default 1, `devicePixelRatio` on the web) multiplies it (`TouchControls.pauseHitRadius`). Everything else is in picture units.
- **Cost:** no cap on the ratio. Backbuffer pixels, before then after: iPhone portrait 390x844 0.33 M to 1170x2532 **2.96 M**; landscape 844x390 0.33 M to **2.96 M**; 844x330 0.28 M to 2.51 M; a 2x desktop at 1440x900 5.2 M. The game is a sprite batch with one picture-sized pass at most (the paused and ripple scene buffer is picture-sized), so fill rate, not geometry, is what grows (about 9x on a phone). If a low-end Android phone drops frames, the lever is to cap the ratio (a custom canvas size in `WebLauncher`), not the layout.
- **Non-integer scale:** 1.83 and 2.99 are not integers, so on-screen pixels of the art are 1 or 2 (resp. 2 or 3) device pixels wide. At 3 device pixels per CSS pixel this is not visible in the previews; an integer-scale offscreen buffer was considered and rejected because it adds a smoothing pass (blur) to gain evenness that is not needed at this density.
- **Previews (`docs/references/`):** `mobile-sharpness-portrait-before-after.png` (390x844 at DPR 3: menu, healer dialogue, play; left before, right after) and `mobile-sharpness-landscape-before-after.png` (844x390 at DPR 3, same screens).
- **Tests:** `SideBarTouchLayoutTest.thePauseTargetIsMeasuredInCssPixelsOnAPhysicalPixelCanvas` (a 1920x1080 window at ratio 3 hits the same CSS area as 640x360 at ratio 1) and `thePixelRatioNeverChangesTheLayoutInPictureUnitsAndIsAtLeastOne`. No test was weakened. The canvas size itself is backend behaviour and is checked in the browser, not in a unit test.
- **Not verified:** Android Chrome on a real phone; frame rate at 2.96 M pixels on a mid-range Android (the author reported no problem on an iPhone but did not measure it); tracked in [#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277). Sharpness on a real iPhone: confirmed 2026-11-07 (see Status).

## D58. forest-1 traps and a second RedMob: three traps and one enemy in the open stretch

*Amended by [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170) (2026-11-30): the RedMob's whip wind-up follows the longer-warnings assist, 0.6 s instead of 0.4 s.*

- **Status:** Implemented by [#260](https://github.com/jlogicgames/edgard_in_kimeria/issues/260), 2026-11-09, from the placement plan the author approved in ROOMS.md ("forest-1 trap placement plan"). Automated tests only: nobody has played the stretch, and the tuft, puffball and log art has not been seen on this map in the running game (the issue stays open for that check).
- **Author's choices (2026-11-09):** three traps (not four); the full-route retry cost is accepted and `forest-1` is **not** split into rooms (still true for the trap course; D67 later appended a separate route room after it); the first trap is the **thorn tuft** (not the learned root); the **rotten log goes last**; **no exploding root** and no fireball choice in this level; and, changing the plan's recommendation, **an enemy is added in the trap stretch** so the level alternates things instead of keeping the RedMob alone.
- **Decision:** in the 620 px of empty floor between the wall (x 480-528) and the checkpoint (x 1216), one thing at a time, left to right (Y grows downward, floor top y 320): `ThornTuft` at x 696, y 304 (zone 80, trigger x 616-792; id 35); the second `RedMob` at x 864, y 288, `offNeg`/`offPos` 2 tiles (hero centre x 832-896, worst reach of body and whip x 816-912; id 38); `Puffball` at x 944, y 304 (`period` 4, `cloud` 1, `phase` 0; cloud x 940-964 with margin; id 36); a 144 px pit at x 1024-1168 with a `FallingPlatform` `skin=log` at x 1088, y 320 (id 37). The floor collision rectangle (id 3) is split (x 0-1024, new id 39 x 1168-1280), the three floor tile rows lose columns 64-72, with edge tiles at columns 63 and 73. `nextobjectid` 40. No hints (forest-1 has none, D33).
- **Enemy choice:** a second **RedMob**, the only walking enemy the player already met in forest-1 (YellowMob and Bat are not in forest-0 or forest-1). Its telegraph is the whip's raised arm, 0.4 s of wind-up before the 0.2 s strike (`RedMob`); enemy wind-ups are **not** scaled by the longer-warnings assist (D11 applies to traps, `TrapWarnings`), so the assist changes nothing here. A sword hit or a stomp defeats it, so the required route needs **no ammunition** (D26). It is a ground blocker that chases only while the hero's centre is in its small range, so it never enters the tuft zone (24+ px clear), the cloud (28 px clear) or the log, and is beyond the pit (tested: the mob's worst reach is checked against every trap area).
- **Telegraphs (D7, no hints):** the tuft bristles for 0.8 s (1.2 s with the assist) when the hero enters its zone, then stays lethal; the puffball cap swells 0.8 s (1.2 s) before a 1.0 s cloud; the log shows the shared falling-platform warning (1.0 s, 1.5 s with the assist), the same behaviour as the four platforms at x 96-224. A tuft or puffball needs no bypass rule (not explosive; the jump envelope and the cloud's calm window are the loader's checks).
- **Required route (D26):** after the lever-272 wall: jump the tuft, sword or stomp the mob, cross the cloud in the calm, jump the pit onto the log and on to the far floor, step to the checkpoint. A hero who steps back off the log while it falls finds it gone; the pit is the level `Deadline`, so it is a retry (the pit is wider than any jump and not climbable), never a soft-lock; nothing is re-armed to make the gate pass. The checkpoint stays 48 px past the pit and the spawn is far from every trap.
- **Measured (scripted hero, real input, zero ammunition, `Forest1TrapsTest` and `RoomReplayTest`):** mastered route **12.27 s** (was 11.58 s), 0.00 s waiting for the puffball, 14.98 s with the longer-warnings assist (the swell lasts 1.2 s then); budget 20 s. A death at the log replays about 12.7 s. Author check, not a novice playtest (#129-#131).
- **Test changes, stated plainly:** (1) `RoomReplayTest.singleRoomSecondLevelRequiredRouteFitsTwentySeconds`: its scripted takeoff list changed from `{125, 260, 540, 1120}` to `{125, 260, 540, 637, 993, 1089}`, because the old walker no longer passes the tuft and the pit; the 20 s limit, the zero-ammunition assertions and the three-identical-attempts check are unchanged. (2) `RhythmTrapsTest.SHIPPED_ALLOWANCE`: `forest-1` goes from nothing to `Puffball` and `skin` (the rest stay empty). No threshold or tolerance was relaxed. New: `Forest1TrapsTest`.
- **Not verified (tracked by #260):** the new sprites and the pit edge tiles on this map by eye; novice playtests; a human feel of a 12-13 s retry loop. No new text, so no translation review.
- **Revised by [D85](#d85-forest-1-opens-with-the-first-redmob-alone-in-a-room-of-its-own-375-2026-11-17) (#375, 2026-11-17):** "not split" no longer holds for the level's first stretch. The first RedMob (id 11) and the refill (id 25) left `forest-1-traps` for a new first room, `forest-1-mob`, and the lever-and-torch pair (ids 12, 13) was removed, because the room met four new elements at once (D72). The trap course described above (tuft, second RedMob, puffball, log; x 616-1280) is unchanged and still one room with the 12.73 s retry at the log.


## D59. forest-2 traps in the approach to the boss: a thorn vine, an exploding root and a falling stone

- **Status:** Implemented by [#261](https://github.com/jlogicgames/edgard_in_kimeria/issues/261), approved by the author on 2026-11-10 (plan and answers in [ROOMS.md](ROOMS.md#forest-2-trap-placement-plan-261-d59)). Automated tests only; nobody has seen the new sprites, the earth blocks that hold the vine and the stone, or the lengthened room in the running game (tracked by #261).
- **Decision:** `forest-entry` is not touched: it has no free floor (gaps of 64, 16 and 48 px between its hazards), already takes 16.27 s and holds the level's Bomb. `forest-canopy` is lengthened by **448 px (28 tiles) at x = 1808**: floor, tile layer (28 columns), the `Deadline` and everything right of the cut move or grow; the old exit 1872 became 2320 and the **boss room is only translated by +448** (Room 2560-3008, entrance 2640,304, Boss object 2912,304; nothing inside it changed). Map width 160 -> 188 tiles. Three traps stand in the new stretch, one at a time, each alone, no enemy added: T1 `ThornVine` x 1896 (anchor x 1908, y 256, floor 64 below, `period` 4.5, `amplitude` 50, `phase` 0); T2 `ExplosiveRoot` x 2064, y 296 (stands on the floor, blast square x 2040-2104); T3 `FallingStone` x 2224 from the room top (320 px drop, zone x 2208-2240, y 288-320). Both the vine and the root are placed for the first time in any level. No hints, no Bomb companion, no extra stone pickup. The Bomb (x 656, entry room) is unchanged.
- **Rules kept:** D7 (the vine's motion, the root's wind-up and the stone's growing shadow are the telegraphs), D26 (no ammunition on the route; the root's bypass is the floor jump the loader validates), D42/D47 explosive rule, D3 room retry, D44-D47 placement rules (every gap between a lethal area and the entrance, the exit and the other traps is at least 48 px: Bat reach to vine 80, vine to root envelope 48, root envelope to stone zone 64, stone zone to exit 80).
- **Measured (scripted hero, real input, zero ammunition; `Forest2TrapsTest`, `RoomReplayTest`):** `forest-canopy` mastered route **9.48 s** (was 5.00 s), the same jumping the root or walking through it and with the longer-warnings assist; collection route 9.48 s (was 5.00 s); collection returns through the canopy 9.62 s then 9.48 s (was 5.13 / 5.00 s); `forest-entry` 16.27 s and 20.00 s unchanged. The vine is reached at 4.87 s and passed with 0.8 s of slack; a blind walker started at every 0.1 s offset is killed in 15 of 45 cases. The root is passed unlit by a takeoff with the body's right edge 5 to 57 px before it (measured every pixel); walking through the lit root survives. The stone warns for 49 / 73 updates (0.8 / 1.2 s).
- **Test changes, stated plainly (no tolerance relaxed):** new `Forest2TrapsTest`; `BossCombatTest` coordinates 2112 -> 2560 and 2192,304 -> 2640,304; `RhythmTrapsTest` allowance (`ThornVine` in forest-2); `ExplosiveTrapsTest` census (one root in forest-2); `FallingTrapsTest` census (one stone, no branch in forest-2); `RoomReplayTest` unchanged. `tools/check_tiled_links.py` now applies an object group's `offsetx` / `offsety` like the game's loader (it ignored forest-2's -16 `SpawnPoints` offset); test added.
- **Deviation from the approved plan:** the vine object is at x 1896, not 1908 (1908 is its anchor), so the plan's swept-area gaps hold.
- **Agent check in the web build (Chrome, 2026-11-17, by the orchestrator, this branch before the merge of D86):** in `forest-1-route`, standing at
  the lever with Up held, the lever and the ladder glowed and the fairy flew to the right screen edge and twinkled there, toward the off-screen
  lift; at the pull the ladder dropped with the strong glow and the corner glints while she stayed at the edge; about 2 s later she was back with
  Edgard; no console errors. This is an agent's look, not the author's play-through.
- **Not verified:** the look in the running game, novice playtests, the feel of the 9.5 s retry loop, the vine's `phase` as a teaching choice (0 was kept because the mastered route passes with slack).

## D60. The Bomb gets its own redrawn sprite; the explosion shader is untouched

- **Status:** Implemented by [#263](https://github.com/jlogicgames/edgard_in_kimeria/issues/263), approved by the author on 2026-11-10. Automated checks only; nobody has seen the sprite in the running game.
- **Decision:** the glass-bottle art of `Bomb` (`images/Items.png` frames at x 32 and 48, a green and a blue potion that alternated at 10 Hz) is replaced by `trap-bomb`, a native 16x16, two-frame strip (`idle1`, `idle2`): a round iron bomb (steel greys `34314a / 5b5870 / 9a97ad`, near-black contour `0b0814`, a red collar `b3201a`, a bone fuse `efe6c4`), with a smouldering tip that pulses dull red to orange/yellow between the frames. Source: `art/objects/forest-traps/bomb.grid`; exports `art/objects/trap-bomb-pixel.png`, `assets/images/objects/trap-bomb.png` and the preview `docs/references/forest-traps/bomb-preview.png` through the existing `tools/export_object_sprites.py` pipeline (`FOREST_TRAP_SHEETS['bomb']`, `SpriteSheets.TRAP_BOMB`).
- **Kept unchanged (author rules):** `Bomb` stays a separate trap type (D51); behaviour, the 10x13 hit box inside the 16x16 frame (body rows 2..14, columns 3..12), the D7 telegraph (shared 0.8 s / 1.2 s warning with the warm tint flash drawn over the sprite), D42 (detonate from afar or bypass) and the 64x64 blast. **No new explosion:** `BombExplosionEffect` and `bomb_explosion.frag` are untouched. The code has no separate wind-up or spent frame for `Bomb` (the warning is the tint, the bomb is removed on detonation), so none was drawn.
- **Readability:** the body is mid grey with a lighter rim and a dark contour so it separates from both the dark night/trunk backgrounds and the lit HUD (preview on the three forest backgrounds in `bomb-preview.png`); the red collar and the ember tip are the warm accents the forest traps use (D42 palette).
- **Used by:** `forest-2` `forest-entry` (id 54, x 656), `room-test.tmx` and the tests that load them; all draw the same class, so one change covers every use.
- **Not verified:** the sprite at game scale in the running game (desktop and web) and on a real touch device.

## D61. No native mobile version: the release is desktop and web

- **Status:** Decided by the author on 2026-11-10 ([#266](https://github.com/jlogicgames/edgard_in_kimeria/issues/266)). Documentation only; no code changed.
- **Amended for Android by [D178](#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61) (author, 2026-11-25, [#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623)):** a native Android version is made, as an APK outside Google Play. Everything this entry says against a *native Android* module, its preferences backend and its touch and fullscreen work no longer holds. The iOS part, the App Store and Google Play releases and the standing device-check campaign stay cancelled.
- **Decision:** there will be no native mobile version: no libGDX Android or iOS module and no App Store or Google Play release. The release targets are the desktop build (LWJGL) and the web build.
- **Why:** the focus group said they are not interested in a mobile version (author, 2026-11-10).
- **What stays as it is:** the mobile-browser support already merged under [#226](https://github.com/jlogicgames/edgard_in_kimeria/issues/226) (touch controls and pause button, portrait strip, side bars in landscape, physical-pixel canvas, screen wake lock; D52 to D57) stays in the code with its tests; the author played it on an iPhone and accepted it. Desktop-only fullscreen (Options, LWJGL) and the browser Display item where the Fullscreen API exists stay as they are. Persistence uses the existing backends only: desktop preferences on disk and browser local storage.
- **What gets no further investment:** no native mobile version, no native mobile preferences backend, no touch pause or fullscreen work for a native app, and no standing Android phone, tablet or frame-rate check campaign. *Corrected by [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24):* the first version of this line read "Mobile browsers keep working as a side effect of the web build, but a mobile-only problem is not a release blocker unless the author says so"; that was wrong about the browser.
- **Scope of the cancellation:** the native Android and iOS versions, and the standing device-check campaign. Every planned, unfinished or "not verified" mobile item in the docs (real-device touch, Android, tablet and frame-rate checks, touch on native, phone builds) is marked **Cancelled (D61): will not be implemented**, with the original text kept; that mark stands for the campaign items. D52 to D57 are implemented records of the browser version on touch screens, which is supported.
- **Scope clarification (author, 2026-11-19, [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)):** D61 cancelled only the *native* Android and iOS versions. The browser version on touch screens is supported, and playtest problems on it are real work, not "maintenance only".
- **What would reopen it:** only a new author decision; a request from players or testers alone does not. That is about a native version; a problem on the browser version is work without a new decision (D137).

## D62. Screen shake: a manager, an Assist option and the lever-wall shake (#239 step 1)

- **Status:** Implemented by [#239](https://github.com/jlogicgames/edgard_in_kimeria/issues/239) step 1; plan approved by the author on 2026-11-12 (`docs/ART_DIRECTION.md`, "Environment effects plan (#239)"). Automated checks; the look in the running game was not seen (see Not verified).
- **Decision:** `effects.EnvironmentFx` (owned by `Level`, `level.fx()`) holds `effects.ScreenShake`. `ScreenShake.start(amplitudePx, seconds)` keeps the stronger of the running and the new shake (an equal one restarts, as the boss attack always did); the offset is `amplitude * remaining/total * sin(age * 110 | 137)`, clamped to the room bounds as before. The boss shake moved out of `Level` into it with the same numbers (1.25 px, 0.18 s, frequencies 110 and 137) and the same public methods (`shakeAfterBossAttack`, `shakeAfterEmpoweredHit`, `clearCameraEffects`, `cameraShakeOffset`, still one reused `Vector2`). A lever that really moves a vertical `Wall` (`Level.activateTrigger`) starts a 1.5 px shake for that wall's move time (`Wall.moveDurationSeconds()`; forest-0's wall is authored at 1.5 s); a wall that cannot move starts none.
- **New user-visible option (D11):** Options -> Assist -> "Screen shake: On/Off" (`Settings.SCREEN_SHAKE`, key `screen-shake`, `Msg.SCREEN_SHAKE` in en, uk, be, de, pl). Off gives a zero offset for **every** shake, the boss shake included, read live. **Default:** on on desktop; on the web it is `!prefers-reduced-motion: reduce` (`WebLauncher.prefersReducedMotion()`, a `@JSBody` `matchMedia` call, passed to `KimeriaGame` next to `hasTouchScreen`). `Settings.get(option, platformDefault)` applies the platform value only while the key is absent or unreadable; a saved choice always wins, and merely reading the default saves nothing.
- **Why:** reduced-motion players and players who dislike camera movement need a way off (the author's checklist, #239); the lever shake is the first new shake, so the option and the manager land with it.
- **Hint geometry (D33, D49, D50):** `KimeriaGame.render` now puts the camera back to the unshaken position after the world is drawn and before the HUD, so `Hud.renderInteractionHint` (which places the label through `camera.project`) no longer moves with a shake. Before this change the hint anchor was projected through the shaken camera (boss shake only).
- **`GameContext.screenShakeDisabled()`:** inverted on purpose. The test proxies of `GameContext` answer `false` to every boolean, so an "enabled" question would have turned the boss shake off in `BossCombatTest` and `RoomTest`, which must pass unchanged.
- **Test changes, stated plainly (no tolerance relaxed, no existing test edited except by additions):** new `ScreenShakeTest` (includes a bit-identical comparison with a verbatim copy of the old `Level.cameraShakeOffset` over several room shapes and 14 frames), `WallLessonTest` (a moving wall starts one shake for its move time, a non-moving one none), `SettingsTest` (default, reduced-motion default, saved value wins, round trip), the new label in `LocalizationLayoutTest`, and `AllocationBudgetTest.leverShakeThroughTheRealLevel`.
- **Measured:** `camera shake query` still 0.0 B/frame; lever shake through the real `Level` 4.5 B/frame in 3 runs (ceiling 16; the 4.5 is the `HashSet` that `activateTrigger` makes once per lever pull, the shake, its update and its offset are 0.0). `Forest1TrapsTest`, `Forest2TrapsTest`, `RhythmTrapsTest`, `TutorialLevelTest`, `BossCombatTest`, `RoomTest` pass unchanged (physics untouched).
- **Not verified:** how the 1.5 px lever shake looks and feels in the running game (desktop and web); the label wording in de, pl, uk and be (machine-quality drafts, native review pending, [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369), [LOCALIZATION_VALIDATION.md](LOCALIZATION_VALIDATION.md)); `prefers-reduced-motion` in iOS Safari and Firefox (see the browser check in the pull request).


## D63. Honey fungus and false honey fungus: a pair of look-alike proximity mushrooms (#295, phase 1: decision and art)

- **Status:** Phase 1 (this record and the art) and **phase 2 built** for [#295](https://github.com/jlogicgames/edgard_in_kimeria/issues/295) (2026-11-13): the objects `HoneyFungus` and `FalseHoneyFungus` on the shared base class `FungusTrap`, the tests, the Tiled checker and the placement below ("As built"). The author's decisions of 2026-11-12 are recorded here; the **sprites and the look in the running game still await the author's eye**. The placement proposal was not objected to and is treated as accepted, with the one change forced by the measurement: the false fungus stands in `forest-canopy`, not `forest-entry` (see "As built").
- **Decisions (author, 2026-11-12):**
  - **Death:** the false honey fungus's spore cloud kills by an overlap of its rectangle with the hero's body box, as the bomb blast and the spore puffball (D46, D3). The honey fungus's burst has **no hitbox**.
  - **Trigger:** the hero entering the mushroom's zone, as for the other proximity traps (D44).
  - **Telegraph (D7):** both swell for the shared warning before they burst; the warning is the only thing the longer-warnings assist scales. It is read from `TrapWarnings` (`DEFAULT_WARNING_SECONDS`, today 0.8 s, 1.2 s with the assist), **never a literal**. The value was accepted after the first external playtest (D7 update, D66); any later change must flow through without touching these objects.
  - **Idle animation:** both play a subtle deterministic idle (level clock, no randomness, independent of the hero), so a live mushroom can be told from a static one at a distance. Static look-alike scenery is [#299](https://github.com/jlogicgames/edgard_in_kimeria/issues/299), built as the `lookalike` kind of `Decor`: a pale, ringed, motionless tuft of the same family, after the first design (a bracket fungus on a trunk) was dropped as too unlike the trap to create doubt (docs/ART_DIRECTION.md, "Static look-alike mushroom").
  - **Look:** real fungi (tufts of small caps on thin stems), not a fly agaric, not the healer's Mushroom pickup (D43), not `trap-puffball` (D46). Harmless: honey-brown caps, pale stems **with a ring**. Poisonous: sulphur-yellow to orange caps with a greenish tinge, olive gills, **no ring**. Spores: warm golden particles (harmless) against the lime cloud (lethal; the `trap-spores` palette).
  - **Objects:** two new Tiled types, `HoneyFungus` and `FalseHoneyFungus`, with one shared base class (proximity, swell, burst); not an extension of `Puffball` (a rhythmic timer trap, no proximity, no harmless variant).
  - **Burst:** the harmless one uses particles (`KimeriaParticleSystem`, an `AllocationBudgetTest` scenario, `tools/check_allocations.py`); the lethal one first used a sprite cloud, then particles plus a swirling shader haze ([#296](https://github.com/jlogicgames/edgard_in_kimeria/issues/296), see "#296 final" below), and since D152 draws `SporeCloud` as sparks and a ring.
- **Art built in phase 1 (original drawings, grids in `art/objects/forest-traps/`, exporter `tools/forest_trap_sprites.py`, layouts in `FOREST_TRAP_SHEETS`, `SpriteSheets.TRAP_HONEY_FUNGUS` and `TRAP_FALSE_HONEY_FUNGUS`, previews in `docs/references/forest-traps/`):**
  - `trap-honey-fungus` and `trap-false-honey-fungus`: **24x16 px per frame**, six frames each in one strip of 144x16 px: `idle1`, `idle2`, `idle3` (a brightness pulse only, the silhouette is identical, so the runtime may play them as a ping-pong loop on the level clock), `swell1`, `swell2` (the caps grow and brighten: the D7 telegraph) and `spent` (deflated, darker: the state after the burst, shown for the harmless one and for the lethal one once its cloud has gone). Each uses 7 colours plus transparency (limit 16), binary alpha.
  - The two are drawn to be **near twins**: the same three-cap tuft, the same stem positions and the same bounding box on every frame. They differ in three small things: the colour (honey `e2b25a / c08a4c / 8a5a30` caps and bone `efe6c4 / a89c78` stems; against sulphur `dcdc50 / d2a62c / 8f8a26` caps and greenish stems `d4dc9c / 98a468`), the **rings** on all three stems of the honey fungus (none on the false one) and a small **bump** on the false one's big cap. The gills are `4a2e1c` (brown) and `4a4a18` (olive) respectively.
  - The footprint is 24x16: an object `y = floor - 16`, with the tuft's bottom row on the floor line (world Y grows down). The trigger zone and the cloud rectangle are phase 2 data, not art.
  - **The lethal cloud first reused `trap-spores` unchanged (superseded by #296, see below)** (24x24, `cloud1` puff, `cloud2` bloom, `cloud3` thin drift, lime `a6e04a / 5fa02a / e6f26a`): it already is the lethal-lime cloud the author asked for and the puffball uses it, so no new cloud art was drawn. If the author finds 24x24 too small for a tuft's cloud, phase 2 may scale it by an integer factor (nearest) with its hitbox equal to the drawn size; that choice is for phase 2 and the author. The golden burst needs no sprite (particles).
- **Proposed placement (as proposed in phase 1; the as-built coordinates follow it; D58 and D59 placements stay untouched):** teach by contrast, safe first.
  1. **Harmless, first sight:** `forest-0-lever` (the first room, x 0-576), on open floor at about x 150, between the spawn (64) and the first bush (200): in plain view, nothing to avoid, so the player watches a pretty burst of golden spores. No hint needed; if the author wants words, they follow the hint rules of ROOMS.md.
  2. **Harmless, repeat:** `forest-0-wall` (x 1472-2256), after the lever (1944) at about x 2060, off the route's critical path, so the shape is seen twice before it matters.
  3. **False, the first lesson:** `forest-2` room `forest-entry`, on the floor between the second YellowMob (832) and the RedMob (1136), at about x 980, where the route has to pass its zone and the swell is the only warning. Candidate if that stretch has no free floor after the mobs' reach is measured: `forest-canopy` before the D59 stretch (x 1808-2320). Nothing is proposed for `forest-1`: its trap stretch (D58) is full and stays as it is.
  - The false mushroom needs a bypass in the D26 sense (no ammunition; passable by outrunning the swell or by a jump over its zone), a calm window or a clear line, and a distance of at least 48 px from entrances, exits, checkpoints and other lethal areas (the rule of D44 to D47); the phase 2 tests prove it.
- **As built (phase 2, 2026-11-13).** Shared rules in `FungusTrap`: idle (a smooth, deterministic brightness glow of the fixed `idle1` frame on the object's own clock: sine between `GLOW_MIN` 0.55 (2026-11-13: was 0.8, a 20 % dip the author could not see on the desktop build; now about 45 %) and 1.0, `GLOW_PERIOD_SECONDS` 2.5, the batch tint is set around the draw and restored; the same for both so only the swell tells them apart; the swell, burst and spent draw at full brightness) until the hero's body box enters the zone, then swell for `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)` (two swell frames; leaving the zone does not cancel it), then one burst, then spent for good (no re-arming, D26). Everything ticks in `update` only (pause freezes it); a retry rebuilds the room (D3) and re-arms both. The zone is the footprint widened by `zone` (default 64 px, or `zoneLeft` / `zoneRight`) from 32 px above it to the floor; the hero is seen only while `Player.canLeaveRoom()`.
  - **Idle revised (2026-11-13).** The first build swapped idle1, idle2, idle3, idle2 at 0.45 s a step; the author played it and found the constant blinking strange and unclear, so the idle is now the continuous glow above (brightness only, no hue shift, so colour-blind safe and the pair is still told apart by shape and colour). `idle2` and `idle3` are currently unused (the sheet is unchanged; the sheet contract tests still expect six frames). `AllocationBudgetTest` idle scenario: see the report numbers below the ceiling of 8 B/frame.
  - `HoneyFungus`: 16 golden `KIND_GLOW` spores on its own `KimeriaParticleSystem` (24 slots, seeded from its position), rising 14 to 34 px over 0.6 to 1.0 s; no hitbox, not a `LethalHazard`. `AllocationBudgetTest`: **0.0 B/frame** (3 runs, ceiling 8).
  - `FalseHoneyFungus`: a 24x24 lethal square (`CLOUD_SIZE`; first drawn by the `trap-spores` sprite, now by `SporeCloud`, #296 final below), centred on the mushroom with its bottom edge on the floor line, live for 1.0 s; lethal exactly where drawn (the hitbox is the lethal square, no inset), through `LethalHazard` and the same `Level.killOnLethalHazards` entry as the puffball and the bomb blast. `AllocationBudgetTest`: **0.0 B/frame**.
  - Authoring rules (load-time errors in `Level.validateFungus`, mirrored by `tools/check_tiled_links.py`): the thorn jump envelope (64 px of floor either side, 96 px of free height; a bypass: jump the cloud, or wait it out outside it), a zone that does not cover the entrance, zone sides of at least 64 px for the lethal one (24 px for the harmless one), and for the lethal one a cloud at least 48 px (`FungusTrap.CLEARANCE`) from the entrance, the exit and checkpoints. The distance of 48 px to other lethal areas (mobs' patrol, bat, vine) is asserted by `HoneyFungusTest` on the map.
  - Placement as built (world coordinates; footprint 24x16, `y = floor - 16 = 304`; `forest-2`'s SpawnPoints layer is offset by -16, so its Tiled `y` is 320):
    1. `forest-0-lever`: `HoneyFungus` at **x 150** (zone 40 px each side, so the zone starts at x 110 and stays off the entrance body), between the spawn (64) and the first bush (200).
    2. `forest-0-wall`: `HoneyFungus` at **x 1804** (zoneLeft 24, zoneRight 48: zone x 1780 to 1876, off the falling branch's zone, which ends at 1776). The proposed x 2060 was not usable: the wall's travel box (x 2048 to 2192) is inside the jump envelope, so the fungus stands before the lever (1944) instead of after it.
    3. `forest-2` **`forest-canopy`**, `FalseHoneyFungus` at **x 1672** (cloud x 1672 to 1696, y 296 to 320; zone x 1608 to 1760). `forest-entry` has no usable floor (`ROOMS.md`: the free gaps are 16 to 64 px between hazards, and the Bomb's blast, the YellowMob's patrol from x 752 and the bat leave less than the 120 px a cloud with its 48 px clearances needs), so the D63 fall-back applies. The stretch x 1664 to 1680 is the only one in the canopy before the D59 stretch that satisfies all of: envelope clear of the falling platform (column 1568 to 1600), 48 px from the RedMob's patrol (ends 1536), 48 px from the bat (hurts from 1752), 48 px from the vine at 1896. D58 (`forest-1`) and the D59 stretch (x 1808 and on) are untouched.
  - The mastered routes of the canopy: the first pass flies over it on the falling platform and the ledge (no change); a floor walker (the second pass, the later collection trips, the required route) takes off at hero x 1600 (body right edge 43 px before the cloud). `RoomReplayTest` and `Forest2TrapsTest` carry that jump; their budgets (20 s and 30 s) and identical-attempt checks were not changed. Measured by `HoneyFungusTest` with a scripted hero from the zone's edge: waiting beside the cloud and then walking past is safe with and without the assist, a jump over it from three take-off distances survives at every start delay tried, and a walker without a jump is killed in 14 of 21 start delays and passes in 7 (the others wait it out), so the lesson has teeth and a bypass.
  - **#296 final (2026-11-13; the look is replaced by D152).** The lethal cloud is `effects.SporeCloud` only: 34 lime `KIND_SMOKE` puffs and 12 `KIND_GLOW` specks over the swirling shader haze `spore_cloud.frag`, all inside the lethal square (D5: nothing drawn outside what kills). The author played it on macOS desktop and checked the shader in a browser, and approved the look. The switches `FalseHoneyFungus.PARTICLE_CLOUD` and `SporeCloud.SHADER_LAYER` and the sprite drawing path are removed. Fallback: `Shaders.tryLoad` returns null when a context cannot compile the shader and the particles alone are drawn (headless tests take this path); debug runs (`-Dkimeria.debug=true`) log once on the first burst whether the shader loaded. **Gameplay unchanged:** hitbox `FalseHoneyFungus.CLOUD_SIZE` = 24x24 (now defined by that constant, not by a sprite), centred on the mushroom with its bottom on the floor line, 1.0 s life, same telegraph and D5 fairness; no test tolerance changed. **The `trap-spores` sheet stays**: the spore puffball (D46) still draws it; only `FalseHoneyFungus` stopped using it. `AllocationBudgetTest` cloud scenario: ceiling 8 B/frame, unchanged.
- **Rules kept:** D3 (retry), D7 (telegraph, assist), D26 (no ammunition, no re-arming), D42 and D44 to D47 (placement and zone distances), D43 (the pickup's look stays distinct), D58 and D59 (placements untouched).
- **Not verified:** the sprites and bursts at game scale in the running game and by the author's eye (the headless tests prove geometry, timing and allocation, not the look); that the pair is told apart "only on a close look" at the real scale; the gap for static look-alikes ([#299](https://github.com/jlogicgames/edgard_in_kimeria/issues/299)) and the polish ([#296](https://github.com/jlogicgames/edgard_in_kimeria/issues/296)) are separate issues.
- **Static look-alike recoloured (D76, #344, 2026-11-16).** After playtest F15, readability wins over the deception: the static look-alike (#299) is in the decor tier (muted grey-beige, no ink contour, outline 0.16 against 0.36 and up for the active pair), so it no longer imitates the trap at full contrast. It keeps the tuft shape and the rings. The real-or-false game stays between the two active fungi, whose art and glow are unchanged.

## D64. Feel fixes for the #239 environment effects: landing dust, bush trigger, looping wall rumble (2026-11-13)

- **Status:** Implemented after the author played the game; automated checks only, the look and sound were not judged by a human yet.
- **Landing dust:** a smaller puff (4 particles, same dust) and the `dust_puff` sound at 0.6 volume on an airborne-to-grounded transition with a downward speed of at least `Player.LANDING_MIN_FALL_SPEED` = 140 px/s (about a 16 px fall). Ledge walk-offs, wall slides, ladder step-offs and quicksand do not puff. New `GameContext.playSound(name, volumeScale)` (default ignores the scale).
- **Bush trigger:** the brush starts when the hero's body box overlaps the bush's visible body (rectangle inset 3 / 2 / 6 px left / right / top, measured on the art), not the rectangle widened by 6 px. `Decor.REACH` is removed.
- **Wall rumble:** `wall_rumble.wav` is regenerated as a seamless 1 s loop and played with `GameContext.loopSound` for `Wall.moveDurationSeconds()`, then `stopSound`; `Level.clearCameraEffects` (pause, death, retry, room change) stops it. Chosen over tiling or a longer file because the loop stops exactly with the wall for any `time` property (the shipped maps use 1.5 s, the default is 1 s) and on pause, death and room change, and both backends support `loop`/`stop(id)`.
- **Tests changed, stated plainly (no tolerance relaxed):** `DecorTest.aStandingHeroOrOneOutsideTheWidenedBoxStartsNothing` became `aStandingHeroOrOneBesideTheVisibleBodyStartsNothing` because the widened zone is exactly what was wrong; `WallLessonTest` rumble assertions read the loop request instead of a one-shot `playSound`; `tools/test_generate_sounds.py` no longer requires the loop file to start and end at exactly 0 (a seamless loop has no fade) and instead requires the wrap step to be no larger than the largest step inside the file. The one-shots still start and end at 0.
- **Measured:** landing dust through the real `Level.fx()` 0.0 B/frame (ceiling 8, same as the jump dust).
- **Not verified:** how the landing puff looks, the bush timing and whether the abrupt start and stop of the loop sound acceptable in the running game (desktop and web); web loop/stop behaviour in a release browser.

## D65. Light blood spray when the sword kills a monster (#319, 2026-11-13)

- **Status:** Implemented; automated checks only, the look was not judged by a human yet.
- **Decision (author):** every monster dies from one hit, so the spray happens when the sword hits it; a monster killed by a fireball dies without any spray. Thrown stones and stomps (also kills) spray nothing either, and no other killer calls it.
- **Mechanism:** `Player` calls `Enemy.hitBySword(level)` for non-boss enemies; it does nothing when the enemy is already defeated, otherwise defeats it exactly as `collidedWithActor(true)` and then calls `Level.mobBlood` once, so repeated frames of one swing, defeated mobs and room resets produce one spray at most. `KimeriaBloodSystem.sprayLight` emits `LIGHT_DROPLETS` = 12 (3 thick), speed x0.75, size x0.8, streaks x0.6, same colour, from the body's near edge at 45% of its height, direction away from the hero (world Y downward). Floor line: the body's bottom edge; a `Bat` (airborne) lets the drops fall 256 px so they fade before landing. Covered: `RedMob`, `YellowMob`, `Bat`.
- **Capacity measured, unchanged at 96:** `KimeriaBloodSystemCapacityTest.bossSprayPlusSwordKillsStayBelowCapacityWithoutEvictingDrops` (a boss spray whenever it can be hit, a kill on every 0.7 s swing, 40 seeds, 30/60/144 fps) peaks at 72 live drops (48 + 2 x 12); a swing kills at most one monster (the hit loop stops at the first enemy), and three simultaneous kills plus an empowered boss spray would still be only 84. No existing test was weakened (the old boss-only peak of 48 is unchanged).
- **Allocation:** `AllocationBudgetTest.forest2Room2WithMobKillBlood` 1896.0 B/frame inside the boss-room scene against its 2120 ceiling (the scene itself costs about 1960); the blood system adds no allocation (`oneBloodSpray` 0.0 B/frame).
- **Settings:** there is no violence or blood option; none was added.
- **Not verified:** the look in the running game.

## D66. First external playtest closed: findings and direction (2026-11-15)

- **Status:** Accepted by the author, 2026-11-15 (questionnaire after the first external playtest). Record and
  analysis: [PLAYTEST_1.md](PLAYTEST_1.md).
- **Playtest:** external players, web build, written feedback (22 remarks, F1-F22). Qualitative only: no room
  times, death counts or per-trap data.
- **Closed by the author:** #129 (first external observation, done), #130 and #131 (not measured; closed by
  decision, the D19 hypotheses stay hypotheses), #300 (warning times accepted as they are, see the D7 update)
  with its tooling issues #306, #307, #308 (not needed).
- **Direction (each a tracked issue; the detailed rule gets its own D-number when it lands):**
  - Readability first: minimum text size raised for everyone (#335); static intro pages (#336); instant-text
    accessibility toggle, off by default (#342).
  - A contrast rule with three tiers (background, decor, active); decor is muted. Readability wins over
    deception: static look-alike mushrooms (#299) are muted, the real/false game stays between the active
    mushrooms of D63 (#344). The exploding stump gets an idle tell (#346); a trap visibility audit and
    visible-by-default rule (#348); falling-stone impact feedback (#347); the Bat ingredient is drawn as an item,
    D43's rule unchanged (#345).
  - The story is shown, not only told: codec-style dialogue screen with two facing portraits in a fairy-tale frame
    (#337); a visible fairy helper replaces the interaction outline, D29/D30 eligibility unchanged (#338); the
    fireball is the healer's gift (#340); a silver-thread pull on every death within today's death-to-control time
    (D3) and a healer line on the first death only, reversing the #228 exclusion in STORY.md (#341); a text audit
    against the magic-tale structure (Propp) before any rewrite (#339).
  - A bigger hero with separate left/right frames and distinct ladder up/down; hitbox and physics unchanged (#343).
  - Level design: every room gives something new (#351); tree branches as a forest mechanic candidate (#349);
    a Primal Planet reference study (#352); a Kimeria coat of arms on coins, reused later (#350).
- **Not verified:** none of the direction is implemented.

## D67. forest-1 grows a route room: one lever, two supports in opposite states, and a one-shot step to the refill (#187, 2026-11-15)

- **Status:** Implemented by [#187](https://github.com/jlogicgames/edgard_in_kimeria/issues/187) (part of [#103](https://github.com/jlogicgames/edgard_in_kimeria/issues/103)); automated tests, then the author's play-through of 2026-11-17: the author played the whole game on desktop and confirmed that everything is clearly visible and done. Refines D58 (see "Placement") and answers D31's open "one-shot versus reversible" question (see "One-shot").
- **Placement (author decision, 2026-11-15):** `forest-1` becomes a multi-room level. Room 1, `forest-1-traps` (x 0-1280), is the #260 trap course with every object, id and measured behaviour unchanged: its `RoomStart` is the old `Player` spawn (32, 272) and a `RoomExit` (1216, 272, 32 x 48) stands where the `Checkpoint` was, so a retry still restarts at x 32 (the course stays one room; D58's "not split" holds). Room 2, `forest-1-route` (x 1280-2112), is new; the `Checkpoint` (id 7) moved to its end. **Update (#104, D68):** the combination room was appended after room 2 as planned: this room's checkpoint became a `RoomExit` (2048, 112, 48 x 32, the old checkpoint's x, so the times below are unchanged) and the level `Checkpoint` moved to the end of room 3. `forest-1` still has no hints (D33, `TutorialLevelTest`). **Update (#375, D85):** a new first room, `forest-1-mob`, now comes before the trap course, which became room 2; its `RoomStart` is no longer the level spawn.
- **Update (#418, D86, 2026-11-17):** a teaching room, `forest-1-lever`, now precedes this one in play order (the level's room 4): the two-mechanism lever is taught there first. No coordinate of this room changed.
- **Update (D84, playtest 2026-11-17):** the two-mechanism legibility claimed below failed in play: the author got stuck, because only the ladder visibly reacted to the pull. [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418) and [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419) track the fix; see [D84](#d84-a-puzzle-never-makes-the-player-guess-or-look-stupid-playtest-418-419-2026-11-17).
- **Rule (D31, the "optional route" check):** one lever drives two supports **in opposite states**. A `Ladder` starts raised (its foot 112 px above the floor, out of every jump) and a vertical lift (`Escalator`) starts running, from its top (y 176) on its way down. One pull lowers the ladder **and stops the lift where it is**; the next pull raises the ladder and starts the lift again. The lift is the **mandatory** way to the checkpoint ledge and needs no lever; the ladder is the **optional** way up to a slab. So the lever is a real choice, readable before it is made: the entrance shows the lever, a raised ladder over a slab with a refill pad above it, and a lift in motion beside the exit; pulling it shows at once that the ladder comes down and the lift freezes, so the way on is closed until the lever is pulled again.
- **One-shot (author decision, 2026-11-15: "a one-shot element is needed, after which the reward is lost until Restart Level"):** the single-charge fireball refill (D27) lies on a pad 80 px above the slab, out of reach of a jump (the first hop can be made only from a platform in between). That platform is an existing `FallingPlatform` (the same look and the same shared warning as the four platforms of room 1, D46), the **step**, 40 px above the slab and 40 px below the pad. Standing on it starts a 1 s warning (1.5 s with the longer-warnings assist), then it falls and is gone for good. Whoever hops onto it and on to the pad in time takes the refill; whoever steps on it and back, hesitates or falls off has **spent the one-shot** and the pad is out of reach: the refill is lost until Restart Level (or, before the room is secured, until a death retry). The exit stays reachable through the lift in every such state. **Legibility without a hint:** the step is in plain sight from the slab (and from the entrance), it looks and behaves like the platforms the player has already seen collapse in room 1, and the reward it guards is in sight above it; the consequence (the platform lights, then drops) is the one the level has already shown twice. **Why a falling platform and not a jamming lever:** it is an existing, snapshot-aware one-shot object (the room snapshot keeps its position, timers and removed state, so D26's state boundary needs no new code), whereas a one-shot lever would need a new owner class, a save snapshot and a visual. Answer to D31: the lever toggles stay **reversible**; the one-shot belongs to a **support the optional reward depends on**; no new code.
- **The bat (author's request, 2026-11-15):** one existing `Bat` (no new art) patrols horizontally at the hero's own height over the floor stretch before the lift, x 1856-1904 (id 59, (1856, 296), 16 x 16, `offNeg` 0, `offPos` 3, 50 px/s). It never chases; it blocks the walk to the lift, so the mandatory route has to deal with it: the **sword** (one hit), a **stomp or a hop over it** (a scripted hop clears it from 39 of 42 takeoff gaps) or a **fireball from afar**. **Zero fireballs are enough**, and a fireball is an optional shortcut (D26, #104's rule). Its beat stays clear of everything the one-shot decision involves: 300+ px from the lever's reach, 100+ px from the ladder, 80+ px from the step and 14 px before the lift's boarding point; and a hero who drops off the pad lands clear of it: the second review found that holding Right off the pad's right edge drifts about 90 px (the first beat, starting at x 1760, killed 20 of 58 swept bat phases), so the beat now starts at x 1856 and `droppingOffEitherPadEdgeWhateverTheBatsPhaseNeverLandsInItsBeat` sweeps 54 bat phases for a walk off the right edge and a walk or jump off the left (the farthest landing is centre x 1838.5, the bat's reach starts at 1859). A deliberate running jump to the right off the pad can land in the beat; that is an act, not a drift. The decision at the slab is never made under attack (`theBatPatrolsTheFloorLevelStretchBeforeTheLiftAndNothingElse`, `theBatNeverReachesTheLeverOrTheSlabHeroAndNeverChases`). **Retry rules:** a death or room retry on a first visit brings the bat back alive at x 1856 (the existing enemy rule); a kill is secured with the room (a room appended after it, #104, or a healer return), so a secured kill stays a kill (`deathAndRetryBringTheBatBackAndASecuredKillStaysAKill`).
- **State boundary (D26):** while the room is unsecured a death or room retry restores the authored state (step intact, ladder raised, lift running from its top, lever down, refill back, the unsecured charge rolled back, hero at x 1344). Room 2 is no longer the last room (D68): its forward exit secures it, as does a healer return. The room snapshot then keeps the step spent and the ladder as left, the refill stays out of reach and the lift route still reaches the exit (`aSecuredSpentStepStaysSpentOnARevisitAndTheExitStillWorks` secures the room through the package-private `Level.secureVisit()` the room transition uses, then takes the reset path (`resetCurrentRoom`, which applies the snapshot as a revisit does; only the stock bookkeeping of `activateRoom(revisit = true)` is not exercised, since that needs a next room)). **Restart Level** rebuilds the level from the map: the step is intact and the refill is back. Room 1 is secured when the hero leaves it, so a death in room 2 never replays the trap course.
- **Link:** the lever, the ladder and the lift share the name `Route` (the legacy name link of `Level.spawnLevers` and `tools/check_tiled_links.py`: the ladder is the lever's face, an `Escalator` never counts as the face). No code was needed for the room. A wall and a ladder cannot be paired this way (a lever needs exactly one `Actionable`, and neither has an authored start state); the lift is the one support with both properties, and its stop-in-place rule (D37) is what makes "closed until undone" without a second lever.
- **Recovery and D26:** the lever is a reversible toggle and the lever is in reach only on the floor, 96 px from the ladder and about 430 px from the lift, never from the slab, the step, the pad, the ladder, the lift or the checkpoint ledge, so no support is taken from under the hero. Every drop (slab, step, pad, ladder) lands on the floor with the lever in walking reach (a 190 px fall from the pad is harmless). From every state reached by supported actions (lever pulled any number of times at any rhythm, lift stopped at any of 53 moments 0.1 s apart over its 5.12 s cycle, step intact or spent, hero on the floor or on the slab, refill taken or lost) the hero flips the lever back if needed and reaches the checkpoint; none needs Restart Level (`Forest1RouteTest`).
- **Geometry (Y grows downward, floor top y 320; room 2 is 832 px wide):** lever (1440, 304); ladder (1536, 96, 16 x 112, `dropDistance` 112; lowered y 208-320); slab (1552, 208, 80 x 16), a floating slab so the floor passes under it and the lever stays reachable; step `FallingPlatform` (1648, 168, 32 x 16); refill pad (1696, 128, 48 x 16) with the `FireballRefill` (1712, 112); lift (1936, 176, 32 x 16, vertical, `offPos` 4, 50 px/s, between y 176 and y 304, starting at the top); bat (1856, 296, patrol x 1856-1904); exit ledge (1968, 144, 128 x 176); room exit (2048, 112, 48 x 32; the checkpoint stood here until #104). Why the numbers: from the slab (top y 208) the pad (top y 128) is 80 px up, more than a hero can reach (a platform is boarded up to 71.8 px above the feet, measured, thanks to the platform catch-up margin), and the step splits it into two hops of 40; the pad is 128 px from the lift and the exit ledge, so neither reaches it (swept). The exit ledge is 16 px **above** the lift's top (a hop, not a step off) because a lift stopped at y 248 or lower can be boarded from the floor: the first version had the ledge top at y 208 and a sweep found the exit reachable from a stopped lift without the lever.
- **Reward and its worth:** one existing `FireballRefill` (D27); the room starts a retry with the stock rolled back to its entry value. The required route needs zero charges. At a full stock of three (a run starts with three and room 1 needs none) the refill alone would be worth nothing. **The bat changes that (author's request):** it gives a reason to spend a fireball in this room, so a hero who shoots it arrives at the pad with a free slot and the refill returns the charge (`theRefillPaysForTheFireballTheBatCostsAndAFullStockCanBeSpentHere`: stock 2, shoot, detour, stock 2 again; at a full stock the touch leaves the pickup in place, D27). The fireball buys **safety, not time**: the shot route measured the same as the sword route (the lift's schedule decides both). The #104 room that follows (a RedMob, [D68](#d68-forest-1-grows-a-guard-room-a-redmob-in-a-low-tunnel-under-a-spore-cloud-and-a-roof-route-with-a-refill-104-2026-11-15)) offers a fireball as another optional choice: built, a held charge shoots the guard from afar, and that room has a refill of its own on its roof, which returns the charge (D68).
- **Measured (scripted hero, real input, zero charges, `Forest1RouteTest`):** required route (walk, beat the bat with the sword, ride the lift, hop onto the exit ledge, walk to the checkpoint) **11.02 s**, three identical attempts after retries; with one fireball on the bat 11.02 s (same: the lift's schedule, which is boardable from the floor in the windows 1.5-3.7 s and 6.6-8.8 s after room start, decides it); the optional detour (lever, ladder, slab, step, pad, refill, drop, back to the lever, lever again) **8.03 s**, the whole room with the refill **18.32 s**, inside the 20 s budget. The lift starts at its top so that the sword fight does not make a hero miss the first window (starting at the bottom, the bat pushed the route to 13.35 s). Author check, not a novice playtest (#129-#131). Allocation: the route room (bat alive) measures about 1,026 B/frame in the budget harness (ceiling 1,130; the riding scene measured 930 here and 993.8 for the reviewer: JIT-dependent whole-scene numbers that do not isolate the rider path); the rider path itself is guarded by `ridingARunningEscalatorCostsNoMoreThanStandingStill` (a hero riding a running horizontal escalator minus the same hero standing: 0.0 B/frame, ceiling 8; with the old `Vector2` code it measured 24.0 and fails); room 1 is unchanged (1,322 against 1,450).
- **Code change, small (review finding):** `Player` allocated a `Vector2` every frame while riding an escalator (`Escalator.currentMoveDirection()` then `scl`). It now reads the new allocation-free `Escalator.riderVelocityX()`; `currentMoveDirection()` stays for its test. The lift is the mandatory way in this room, so the rider path now matters. `Level.secureVisit()` lost `private` (package-private) so that a test can secure a room without reflection.
- **Tests changed, stated plainly (no tolerance relaxed):** `Forest1TrapsTest` now ends a run at the room exit instead of at the checkpoint touch (same x, same measured 12.27 s); `RoomTest.unmarkedMapKeepsItsOriginalPlayerEntrance` became `aMapWithoutRoomMarkersIsOneRoomAtItsPlayerSpawn` (no shipped map is unmarked any more, so the fallback is exercised by stripping the Rooms layer in memory) plus `forestOneIsTheTrapCourseThenTheRouteRoomWithTheCheckpoint`; `RoomCeilingTest` covers both forest-1 rooms and the 176 px exit-ledge head start; `AllocationBudgetTest` gains the route room's ceiling (measured), the riding scene and the isolated rider-path guard. New: `Forest1RouteTest` (census and links, the bat's patrol and clearances, the sword, hop and fireball answers, the refill's worth at stock 2 and 3, the bat's retry and secured kill, the optional route closed without the lever, the one-shot step and the closed pad, the required route and its time, the optional detour, the D26 sweeps with the step intact and spent, the refill-lost state reaching the exit, Restart Level, retry and a secured revisit, entrance).
- **Author's answers (2026-11-15):** (1) append rooms to forest-1, the checkpoint moves to the new room; (2) the optional reward is a single-charge fireball refill; (3) no hints, existing art only; (4) "a one-shot element is needed, after which the reward is lost until Restart Level"; (5) "add a Bat to the route room: it harasses the hero and a fireball can shoot it down, so a second fireball becomes useful in this room too" (the bat patrols and blocks rather than chases, see above).
- **Not verified:** the room and its pad and slab tiles in the running game, whether the step reads as a one-shot without a hint (it relies on the player having seen the room-1 platforms collapse), the feel of the lift wait (the lift is boardable from the floor while it is within 56 px of its bottom, windows of 2.2 s every 5.12 s, the first 1.5-3.7 s after room start; a hero who just misses one waits up to about 2.9 s) and of the bat fight. The author's play-through of 2026-11-17 gave only the general confirmation above, so these questions were not answered separately; the novice playtests (#129-#131) remain open.
- **Update (#104, D68):** the room is no longer last. `Forest1RouteTest` now ends its runs at the room exit instead of at the checkpoint touch (same x, the same measured 11.02 s, 8.03 s and 18.32 s, nothing relaxed); its census asserts that the checkpoint is gone from this room and the exit stands on the ledge; `theRouteRoomIsEnteredFromTheTrapCourseExitAndRetriesStayInTheRouteRoom` now expects a next room.
- **Details:** [ROOMS.md](ROOMS.md#forest-1-route-room-187-d67), [Forest design](GAME_DESIGN.md#forest-linked-route-reconfiguration), [D31](#d31-forest-uses-linked-route-reconfiguration), [D26](#d26-observe-plan-before-committing).


## D68. forest-1 grows a guard room: a RedMob in a low tunnel under a spore cloud, and a roof route with a refill (#104, 2026-11-15)

*Amended by [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170) (2026-11-30): the guard's whip wind-up follows the longer-warnings assist.*

- **Status:** Implemented by [#104](https://github.com/jlogicgames/edgard_in_kimeria/issues/104) (part of [#103](https://github.com/jlogicgames/edgard_in_kimeria/issues/103)); stacks on D67 (#187, PR #334). Revised twice after review (see "Finding"). Automated tests, then the author's play-through of 2026-11-17: the author played the whole game on desktop, confirmed that everything is clearly visible and accepted the room as it is, without a separate answer to the questions below. There is still no novice playtest (#129-#131).
- **Placement (author decision, 2026-11-15):** `forest-1` gets a third room, `forest-1-guard` (x 2112-2880, 768 px), appended after `forest-1-route`. Room 2's checkpoint became a `RoomExit` (2048, 112, 48 x 32, the old checkpoint's x, so room 2's measured times did not move) and the level `Checkpoint` (id 7) moved to the end of room 3, on the floor at (2800, 288). `forest-1.tmx` is 180 x 23 tiles (2880 x 368 px); the level-wide `Deadline` was widened from 3872 to 4640 px so that it still spans the map. The threat is a RedMob, the enemy already met in room 1 (D58). No hints, no hazards beyond the one trap, no new art, no production code change.
- **Layout (Y grows downward, floor top y 320):** a **tunnel** on the floor: a solid block (2304, 224, 256 x 64) under the slab (2304, 208, 400 x 16) leaves a 32 px opening (y 288-320) between x 2304 and 2560. In it, left to right: a **spore puffball** (`Puffball`, 2375, 304, 16 x 16, `period` 4, `cloud` 1, `phase` 2.52 since #500, D110 (2.2 before); its cloud is x 2373-2393, y 298-318) and the **guard** (`RedMob`, art (2394, 288), body x 2400-2420, `offNeg` 0, `offPos` 0: it never moves; it faces left and strikes only a hero within 6 px of its body). **The floor through the tunnel is the support-free route** (start (2208, 272) since #500 (2176 before) to the checkpoint; it needs no lever, ladder or other support): there is no way over the guard (the opening is too low to jump or stomp) and no way past it but to kill it. The **optional route is the roof**: the lever (a `Trigger`, 2256, 304 since #500; 2224 before) and a `Ladder` (2288, 96, `dropDistance` 112, starts raised) share the name `Bridge`; the lowered ladder reaches the slab, which runs over the tunnel to x 2704, with a **`FireballRefill`** (2640, 192, id 76; not a coin, coins feed the healer recipe) on its far part. **Both routes reach the checkpoint with zero charges**, so the zero-fireball requirement (D26, D27) holds on each; the roof is not a bypass of a mandatory fight, it is the second way through. The roof is unreachable without the lever (`theRoofIsUnreachableWithoutTheLever...` fuzzes 40 six-second runs of jumps, wall-jumps and clambers against the tunnel block's left face and the raised ladder; the feet never got above y 245, the roof is at y 208). Full table: [ROOMS.md](ROOMS.md#forest-1-guard-room-104-d68).
- **Why a second threat, and why this one (the author's decision of 2026-11-15: "add a second threat next to the RedMob so the sword does not dominate"):** the sword out-reaches the whip (17 px against 6 px) and its swing keeps its hitbox active while the guard walks into it, so a RedMob alone is no danger to a hero who can swing (measured in the first layout: one swing started at any gap of 0-64 px killed it, 33 of 33). The candidates: a **thorn tuft** at the guard's flank bristles when the hero enters its zone and then **stays** lethal, so it is a one-way trap, not a timing; a **falling branch or stone** is a one-shot and would need its own recovery rules (D26); a **bat** is killed by the same swing. A **spore puffball** is the one existing trap that repeats on a rhythm (D46): the hero can see where it is in its cycle (the cap swells for 0.8 s, the shared warning of D7, then a 1 s cloud), wait, and act in the calm. It is already known from room 1 (D58), so the telegraph needs no hint. Placed so that its cloud (x 2373-2393) covers **every place from which the sword reaches the guard without the whip reaching the hero** (a gap of 7-17 px; asserted for every half pixel), a swing is possible only in the calm, and a swing that is still going when the cloud arrives is fatal (the hero is frozen while it plays). The tunnel's 32 px ceiling closes the other doors: no hop over the guard, no stomp. A fireball from afar needs none of this (it flies into the tunnel, and the guard never moves); the roof route avoids the tunnel entirely.
- **The choices (scripted hero, real keyboard input, no invulnerability; author check, not a novice playtest):**

| Choice | What the hero does | Time (entrance to checkpoint) | Succeeds | Charges | Guard | Roof, refill |
| --- | --- | ---: | ---: | ---: | --- | --- |
| Timed melee, mastered (the support-free route) | arrives in the calm (the phase is deterministic), swings from within 16 px, walks on | **6.50 s** | always | 0 | dead | untouched |
| Timed melee, patient, phase unknown | waits outside the cloud until 1.0 s of calm are left, then as above | 6.36 s on average over 60 start phases (measured from a teleport 30 px before the cloud, wait included, `Forest1CombatTest`) | 60 of 60 | 0 | dead | untouched |
| Melee, impatient, at artificial start phases | teleported 30 px before the cloud, walks straight in and swings | 5.33 s when it works | 30 of 60 phases (50 %); otherwise the cloud kills | 0 | dead | untouched |
| **Straight run from the room's entry (what a player does first)** | holds Right from the start and swings from 16 px | dies at frame 82 | **0 of 1: deterministic first death**; works with a pause of 9 frames (0.15 s) or more | 0 | (dead) | untouched |
| Fireball from afar, then a patient crossing | one shot from x 2290 (the guard dies in its tunnel), then waits outside the cloud for 0.5 s of calm | **5.82 s** | 30 of 30 phases | one spent | dead | untouched |
| Roof route (environment) | lever, ladder, roof, refill, drop | **7.40 s** | 10 of 10 phases | **+1** (the refill) | alive, asleep | taken |

Times are pinned within 0.1 s by the tests; every route is well inside the 20 s mastered budget. The impatient window is exact: the melee works when the hero reaches the cloud's edge in a 2.0 s stretch of the 4 s cycle (calm with at least about 1 s left), 30 of the 60 start phases swept 4 frames apart.
- **Update (#500 batch 3, D110, author-approved 2026-11-20, revised in place):** the beetle was met as beat 3 with a 6.08 s retry, over D105's 6.0 s. The mastered melee is gated by the puffball's clock, not by the walk, so moving only the start would not have shortened it. `RoomStart` 61 (x 2176 to 2208), the lever `Trigger` 63 (x 2224 to 2256) and the puffball 77 `phase` (2.2 to 2.52) moved **together**, by 32 px and 0.32 s: the hero reaches the cloud 0.32 s sooner and meets it at the same point of its cycle, so the first death and its cure are unchanged (a straight run still dies, with a pause of 0 to 6 frames; a pause of 9 frames succeeds, sweep of 0-90 frames in steps of 3: 3 deaths, then 28 successes) and the price list moves by the same shift. Measured (`Forest1CombatTest`, pinned within 0.1 s): melee 6.83 to **6.50 s**, shot 6.15 to **5.82 s**, roof 7.67 to **7.40 s** (so the roof costs **0.90 s** over the melee, was 0.84 s; a charge still buys 0.68 s), the first walk-in death at frame 82 (1.37 s, was frame 101), the beetle's burst after the mastered melee 6.08 to **5.82 s**. Lever reach x 2246.5-2281.5, 91.5 px from the danger and 69.3 px from a climber (the rule: 48 px). **The one assertion changed:** `theEntranceIsSafeAndFarFromTheTrapsAndTheExitIsClearOfTheRightWallAndTheDrop` asserted the cloud at least **140 px** from the entrance's 48 px square (`CLOUD_LEFT - (START_X + 48)`); it is **117 px** now (2373 - 2256) and the assertion is `>= 117`. What the 140 carried: the distance D68 had measured, not a rule. The rule it stands for is that the cloud never covers a place where the hero stands at the entrance (`Puffball.validate`, `everLethalIn` the entrance body), which still holds, and the lever and climber clearances keep their 48 px rule. The beetle's pocket (the tunnel's mouth, x 2550) is in `FirstMeetingPocketTest.forest1GuardTheBeetle`.
- **Finding (does the sword still dominate? Honest assessment, with the history):**
  1. **First layout (guard alone on the floor, hole in a slab above it):** no. One swing killed it at any gap of 0-64 px (33 of 33) and a hop over it passed from 22 of 42 takeoff gaps. The sword dominated.
  2. **Second layout (guard at the ladder's top):** a real risk but a 0.1 s one (a swing within 5 frames of stepping off, 6 of 15 delays), a refill that paid nothing at a full stock, and no timing answer: superseded by the author's request for a second threat.
  3. **This layout (second threat, cloud over the sword's standing places):** the sword no longer dominates *as an instant answer*. An unaware or impatient hero dies in half of the cycle (30 of 60 start phases), a patient one never does (60 of 60) and pays for the wait (6.36 s on average from the teleport against 5.33 s for the impatient who live); a hero who knows the phase loses nothing (6.50 s). The alternatives now have a price list a player can read: a **charge** buys 0.68 s and removes the risk; the **roof** buys safety and **+1 charge** for **0.90 s** over the mastered melee (7.40 s against 6.50 s); the sweeps start at a teleport 30 px before the cloud and the roof at the entrance, so the two are not compared. **What still holds:** at a **full stock of three** the refill pays nothing (D27: the shot route is 3 -> 2, and the roof route 3 -> 3), so for a hero who knows the cycle the mastered melee is still the best route (0.90 s faster than the roof, free, risk-free once learned); the decision then is only whether to spend 0.90 s as insurance. Below a full stock, the roof is the better route unless the hero is sure of the phase. The risk is a *learning* risk, not an execution risk: once the cycle is known the melee is deterministic. Whether that is a meaningful decision is the author's play-through to judge.
  **A real player does not arrive at an arbitrary phase.** The 50 % comes from a sweep with the hero teleported to 30 px before the cloud at 60 artificial start phases; a player enters at the room's start, where the cloud is always at the same point of its cycle (2.52 s into its cycle since #500, D110: the clock starts 0.32 s further on and the walk is 0.32 s shorter, so the hero meets it at the same point), and the retry replays the identical phase. Measured with the hero holding Right from the entry and swinging from 16 px (no teleport): **a straight run with no pause dies, every time, at frame 82** (the hero reaches the cloud's edge as the swell ends); a pause before setting off of 0, 3 or 6 frames (up to 0.1 s) dies the same way, and **a pause of 9 frames (0.15 s) or more succeeds** (sweep of 0-90 frames in steps of 3: 3 deaths, then 28 successes). So the first walk-in is a deterministic first death and the retry teaches the stop-and-wait; whether the swell and the cloud read as that cue is the author's play-through to judge.
  The hole of the first layout, the plank bridge and the guard on the slab were all removed; they do not appear in the shipped room.
- **D7 telegraphs (no hints):** the puffball's cap swells for 0.8 s (1.2 s with the longer-warnings assist; the assist changes only the warning, and the melee window does not depend on it because the cloud starts at the same cycle time) before the cloud; the guard's whip is raised for 0.4 s before it strikes (unchanged, not scaled). `check_tiled_links.py` (and `Puffball.validate`) accept the trap: the calm is 2.2 s, above the 0.8 s minimum with the assist, and the cloud never covers a place where the hero stands at the entrance.
- **D26 (swept by `Forest1CombatTest`):** the exit stays reachable with **zero charges and no Restart Level** from every state the player can produce: the lever pulled 0, 1 or 2 times (ladder raised, lowered, raised), the guard alive or dead, the refill taken or not, the cloud at four points of its cycle (0, 1.2, 2.3 and 3.5 s into the room), and the hero at the entrance, at the ladder's foot, at the tunnel's mouth, on the ladder's top, on the roof, by the refill or (guard dead) on the far side of the guard (the roof positions only with the ladder down: the lever is in reach only on the floor, so the ladder is never taken from under a hero): **216 runs, 0 failures**. The recovery is the patient floor route, which needs no support. Death (an impatient melee, killed by the cloud) and room retry on a first visit restore the authored room: the guard alive in its place, **the puffball's cycle back at its authored phase (2.52 s)**, ladder raised, lever down, refill back, the unsecured charge rolled back, hero at x 2208; the same route takes the same time twice. A **secured** room (a forward exit, a healer return: `keepPickups()` and the package-private `Level.secureVisit()` in the test, as in D67) keeps a dead guard dead, a taken refill gone and the ladder as left, and the floor still finishes. Restart Level rebuilds the level from the map.
- **Clearances (asserted, measured):** the lever's reach (the hero standing and at every height of a jump over the lever) is x 2246.5-2281.5, y 282.5-320; a climber on the ladder occupies x 2290.5-2303.7; the danger (the guard's body and whip, the cloud) is x 2373-2420, y 292-320. They are **91.5 px** from the lever's reach and **69.3 px** from a climber (the rule: 48 px or more); the cloud lies wholly under the roof. The cloud is 117 px or more from the entrance's 48 px square (140 px before #500, D110: see the Update below). A hero standing still outside the cloud (40 px short of the guard) for 10 s is never touched and the guard never moves.
- **Allocation:** the guard room measures 1,162.1 to 1,162.2 B/frame with the guard asleep and 849.7 to 1,017.8 with its attack running (the puffball cycles in both; the second is JIT-dependent and always the lower) (`AllocationBudgetTest.forest1GuardRoom`, `forest1GuardRoomWithTheGuardAwake`, ceiling 1,280 = highest run plus about 10 %). No production code changed (a stale comment in `Level.renderBackground`), so `check_allocations.py` has nothing to flag.
- **Tests (no tolerance relaxed):** new `Forest1CombatTest` (22 tests: census and coordinates, the entrance, the post, the tunnel (no hop, no stomp), the cloud over the sword's places and its phase lengths, the start-phase sweeps of melee and shot, the straight run from the room's entry (death with no pause, success from 0.15 s), the roof unreachable without the lever, the mastered melee, the mistimed melee and retry, the roof route at ten phases, a full stock, the outcome table, the clearances for a standing, a jumping and a climbing hero, the empty-stock routes, the D26 sweep, the secured and death states, Restart Level, the room chain, the lever's reach); route times are asserted within 0.1 s of the measured values and the sweeps against their exact counts. Changed existing tests: `RoomTest.forestOneIsTheTrapCourseThenTheRouteRoomWithTheCheckpoint` became `forestOneIsTheTrapCourseThenTheRouteRoomThenTheGuardRoomWithTheCheckpoint`; `RoomCeilingTest` covers all three forest-1 rooms; `AllocationBudgetTest` gains the two scenes; `Forest1RouteTest` ends its runs at the route room's exit, same x and same times, and **its assertions were changed, with the reasons**: `theMapKeepsNoHintsAndTheCheckpointStandsOnTheExitLedge` lost its direct checkpoint-x and "stands on the ledge top" assertions (the checkpoint is no longer in room 2) and became `theMapKeepsNoHintsAndTheRoomExitStandsOnTheExitLedgeAtTheOldCheckpointsX`, which asserts the exit rectangle instead (not reached 12 px short of its left edge, reached inside it, hero standing on the ledge top, the exit well in from the ledge's edge); and **one more assertion was reworded and weakened**: the entrance test's `ROOM_END - 16 - CHECKPOINT_X >= 48` ("the checkpoint is clear of the right wall") became `>= 16` ("the exit rectangle ends at the right wall"), because the 16 x 32 checkpoint was replaced by a 48 x 32 exit rectangle that is meant to reach the wall (2048-2096); the player triggers it at its left edge, the old checkpoint's x, and nothing hurts there, so no safety margin is lost.
- **Not verified:** whether the puffball's swell reads as the signal for the guard's spot without a hint, and whether the first walk-in reads as a stop-and-wait cue (it relies on the player having met the puffball in room 1 and on the guard and the cap being visible together); how a person, not a script, judges the 1 s swing-and-wait; the feel of the tunnel. The tiles were seen, and a fireball route was played through to the checkpoint, in the running web build by an agent check on 2026-11-15 ([ROOMS.md](ROOMS.md#agent-check-in-the-running-web-build-chrome-2026-11-15)). The author's play-through of 2026-11-17 did not answer these questions separately; the novice playtests (#129-#131) remain open. Measured times are a scripted hero's, not a player's.
- **Author's answers (2026-11-15):** (1) append a third room to forest-1 after the route room, its checkpoint becomes a room exit and the level checkpoint moves to the new room; (2) the threat is a RedMob; (3) no hints, existing art and objects only; (4) the fireball is offered as one optional choice here; (5) after the first review: **"add a second threat next to the RedMob so the sword does not dominate"**, keeping the RedMob where the player meets it with the sword (this entry), with the refill on the slab kept.
- **Details:** [ROOMS.md](ROOMS.md#forest-1-guard-room-104-d68), [Forest design](GAME_DESIGN.md#forest-linked-route-reconfiguration), [D67](#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15), [D58](#d58-forest-1-traps-and-a-second-redmob-three-traps-and-one-enemy-in-the-open-stretch), [D46](#d46-rhythmic-traps-spore-puffball-swinging-thorn-vine-and-the-rotten-log-skin), [D31](#d31-forest-uses-linked-route-reconfiguration), [D26](#d26-observe-plan-before-committing), [D27](#d27-three-held-fireballs-and-rare-single-charge-refills), [D7](#d7-traps-are-deterministic-puzzle-elements).


## D69. A collapsing FallingPlatform never carries a body into the floor under it (#355, 2026-11-16)

- **Status:** Implemented. Fixes [#355](https://github.com/jlogicgames/edgard_in_kimeria/issues/355); the platform rule is [D45](#d45-falling-traps-the-position-triggered-branch-and-stone) and the room rule [D40](#d40-the-tutorial-traps-lesson-rule).
- **Bug:** a `FallingPlatform` falls its full 200 px and `CollideBody.checkVerticalCollisions` snapped the feet to its top after the solid-block pass, even once the platform had sunk below a solid floor. The next frame `checkHorizontalCollisions` (it runs first) found the body inside the floor block and, with a direction held, moved it to the block's far edge: x -11 holding Right, x 1024 (the pit edge) holding Left on forest-1 room 1, platform (128,272), floor block x 0-1024. Standing still was fine.
- **Choice (the issue's option a):** the platform snap is skipped when the snapped body would overlap a solid block (`CollideBody.overlapsSolidAt`: active blocks that are not one-way platforms or quicksand, the same `CollisionUtils.checkCollision` test). The platform keeps falling and removes itself as scenery; the body is left where the solid pass put it, so it stands on the floor line (feet y = floor top) and gravity does the rest. Why not (b) or (c): (b) needs a second "lose support" state in the hero and in every `CollideBody` user (mobs too) for the same result; (c) changes the platform's authored fall and its snapshot, and would not cover a platform that sinks beside a step block (forest-1 (128,272) borders the block at (160,304)). (a) is one guard at the one place that moves the body into the floor.
- **Unchanged:** over a pit nothing solid is beneath, the guard never fires and the hero is carried down exactly as before (forest-1 rotten log, forest-0 traps room; tested, feet within 0.5 px of the platform top, measured max difference 0.0). A platform that has not sunk into a solid snaps as before.
- **At the crossing:** the platform passes the floor line, the snap is skipped and the hero free-falls for 3 frames (feet 318.83, 319.16, 319.65, then 320.0, the floor line) with `isOnGround()` staying true throughout (coyote time), so no input or animation notices (traced in the PR #367 review).
- **What counts as solid:** every active block that is not a one-way platform or quicksand, so walls and step blocks count as well as the floor. One-way platforms are excluded on purpose: they never block from the side or below, and a body resting on one must still be carried by a falling platform. A body overlapping a wall by a float epsilon would skip the snap; shipped coordinates are integers, so it does not occur.
- **Affected platforms fixed:** forest-1 (96,272), (128,272), (160,272), (192,256); forest-2 (1568,256). Coordinates: the tmx says y=256 for forest-2, the loaded platform sits at y=240 because the SpawnPoints layer has `offsety=-16` (forest-1 has none, its y is as authored). The step (1648,168) of the open PR #334 gets the fix once both are merged (the code is generic).
- **Tests:** `FallingPlatformFloorTest` rides forest-1 (96,272), (128,272), (160,272), (192,256) and forest-2 (1568,256), each mounted 8 px left of, at and 8 px right of the platform's left edge (so the hero stands over the plain floor, 320, or over the step block (160,304), 304, as asserted per case), holding Right, holding Left and (for (128,272)) with no input, sweeping the key-press frame from 22 frames before the crossing to 6 after. Each ends on the floor line under the body, grounded, within 60 px of where it was (a shove is 900+ px), never sunk into a solid, inside the level. Pit tests: the rotten log and the forest-0 traps platform still carry the hero. Without the fix the floor tests fail, with it they pass; the pit tests pass both ways. No existing expectation or tolerance changed.
- **Allocation:** `overlapsSolidAt` and `checkVerticalCollisions` are in `HOT_METHODS` of `tools/check_allocations.py`; the scan passes. It does not see `for (x : level.list)` (it only follows plain field names), so the older for-each loops in `checkVerticalCollisions` are not flagged; no `AllocationBudgetTest` scene covers a hero on a sinking platform.
- **Not verified:** the look in the running game.

## D70. Minimum text size raised for everyone (playtest F1, #335)

- **Superseded in part by [D185](#d185-one-font-liora-chip-for-all-text-and-the-minimum-is-measured-on-the-glyph-771-2026-12-04) (2026-12-04):** the face is Liora Chip, baked at 12 and 24 px; the sizes and the "QuestSquare only" line below are the record of 2026-11-16.
- **Decision (author, 2026-11-15):** raise the minimum text size for all players; no separate text-size option.
- **Sizes (logical px, 640x360 view; approved by the author, 2026-11-16):** `ui.FontSizes` holds all of them. Labels and hints (hero label, FPS counter, menu hint, boss label) 13 -> **16**; paragraph body (About, rules, menu body, story text) 15 -> **16**; dialogue (healer/Edgard lines, choice buttons, checklist, speaker names) 15 -> **18**; zone message, buttons, coin count (20) and titles (30) unchanged. Touch button labels stay **13** (author decision): 15 and 16 overflow the 50 px / 40.4 px button face (D55) in uk, de and be by 2 to 3 px, and the fix would need new words or bigger art.
- **Fonts:** only QuestSquare is baked (NanoPlus is not used for text, it lacks Belarusian glyphs). `FontCharacters.SIZES` goes from {13,15,20,30} to {13,16,18,20,30}; `QuestSquare-15.{fnt,png}` removed, `FontSizesTest` keeps used and baked sizes equal. 16 and 18 baked with the existing charset (192 glyphs incl. Cyrillic, Polish, German); the other sizes came out byte-identical.
- **Measured:** cap height 6 -> 7 px (13 -> 16), 7 -> 8 (15 -> 18, 16 gives 7). Hero label stack (3 lines, 200 px wide) height 32 -> 39 px, still 3 lines in all five languages. Dialogue: worst line 3 -> 4 lines (37 -> 62 px of the 72 px box). About controller help panel: 319 -> 327 px at 16 (limit 332, screen 360); 18 would need 380 px and overflows.
- **Tests:** D33/D49/D50 pinned geometry (24 px gap, two-line zone messages, label on screen) pass unchanged with the label at 16; no tolerance changes. Only the font-size literals in `LocalizationLayoutTest` and `HealerDialogueTest` change; the touch-label checks now measure the 13 px font explicitly. `HintLayoutTest` cap-height inputs moved from 29/15 to 10/7 (measured from the "H" glyph in the .fnt: the 20 px font gives 10, the 16 px font gives 7); its assertions are unchanged. `ingredientChecklistAndChoiceButtonsFitAtTheDialogueSize` is new in `LocalizationLayoutTest`: the 18 px checklist (width at most 361 px, top 48 plus height at most 130) and the three choice labels in the 560 px button, in all five languages. `FontSizesTest` is new.
- **Status:** Accepted by the author, 2026-11-16 (sizes; touch labels stay 13).
- **Verified (web release build, 2026-11-16, English, 4:3 pane):** main menu and menu hint (one line), About (panel fits), intro pages (2 to 3 lines), healer dialogue at 18 px (2 and 3 line replies inside the frame, speaker names under the portraits), and the forest-0 zone message with the 16 px hero label (no overlap). Playtest 2 (2026-11-21, web build, Ukrainian; [PLAYTEST_2.md](PLAYTEST_2.md)) covered the Ukrainian text at 16 and 18 px, the boss HUD label size and the three-choice dialogue: the testers raised nothing, which the author accepted as the check (weak evidence, not a measurement). De/be, the touch layout and the desktop build were checked by font metrics only (`LocalizationLayoutTest`, `HealerDialogueTest`), not rendered in the game; those in-game checks stay open in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

## D71. Traps are visible before they fire (2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 ([#348](https://github.com/jlogicgames/edgard_in_kimeria/issues/348),
  playtest F22 in [PLAYTEST_1.md](PLAYTEST_1.md)). The rule, vocabulary, card template, catalogue and cards live in
  [TRAPS.md](TRAPS.md).
- **Rule:** every trap is **VISIBLE** at rest by default: drawn before it can fire and reading as active, not as
  scenery (a silhouette or colour no scenery shares, the "active" tier of
  [#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344), or motion). A trap may be **DISGUISED**
  (drawn, but looks like scenery) or **HIDDEN** (nothing drawn at rest) only with all three: an always-drawn
  **at-rest cue**, the same on every instance of the type (a hint text is not a cue); the
  [D7](#d7-traps-are-deterministic-puzzle-elements) **telegraph** after the trigger, unchanged; and a first meeting in
  a **teaching room**. A cue not drawn yet is allowed only as `pending #NNN` with an open issue.
- **Audit (2026-11-16, from sprites and code, not frames of the running game):** VISIBLE: thorn tuft, bomb, spore
  puffball, thorn vine, both honey fungi, the rotten-log skin. DISGUISED: falling branch, exploding stump and root
  (cue: #346), plain falling platform (the author counts it as a trap, 2026-11-16; cue: #362, a hairline crack). HIDDEN: thorn root (a brown
  mound), falling stone (nothing until it falls; in `forest-2` its zone starts 16 px before the column and no hint
  teaches it there). Each pending cue has an issue: root #359, stone #360 (a "loose overhang":
  cracked lip and grit trickle; the author chose the cue alone, no wider zone, then measure), branch
  #361; the platform's crack is done (#362).
- **Consistent with earlier decisions:** D42's default ("hidden-trigger traps stay deterministic but get a visible
  cue") becomes the rule; D63's look-alike mushrooms stay allowed, because both glow as active and the puzzle is which
  one kills, not whether something is there. Supporting input: the #352 reference study ([GAME_DESIGN.md, "Primal Planet level study"](GAME_DESIGN.md#primal-planet-level-study-playtest-f16-352)).
- **New visible traps chosen for later work (cards first, nothing built):** trip-line deadfall (#363), creeping
  bramble (#364), hanging hive (#365). Candidate: an ember fissure (#366). Rejected: a snap burr (too close to the
  carnivorous plant D42 rejected).
- **Enforcement:** `TrapCatalogTest` (`:core:test`) reads the spawn switch of `world/Level.java` and the catalogue of
  TRAPS.md: a spawned type with no row, a stale row, an empty column, an unknown visibility or family word, a missing `###` card heading, a
  DISGUISED or HIDDEN row without a cue or `pending #NNN`, or one with no teaching room fails. The procedure for agents
  is the `kimeria-trap-design` skill; AGENTS.md has a "Traps" section.
- **Not verified:** the at-rest judgements and the ~320 px read distance (camera centred on the hero, from the code)
  were not checked on frames of the running game; the gate checks what the catalogue declares, not the art. In-game check: #368.

## D72. Every room gives the player something new

- **Status:** Accepted by the author, 2026-11-16 ([#351](https://github.com/jlogicgames/edgard_in_kimeria/issues/351)), from
  playtest remark F20 ([PLAYTEST_1.md](PLAYTEST_1.md), D66). Gate built (`RoomCardsTest`); the two room changes it found are
  follow-up issues ([#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375), [#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376)).
  **Revised by [D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499)
  (#499, 2026-11-19):** "first met where it is the only unknown thing on screen" stays, but it never meant the only
  object in the room; a room also keeps the player busy (at least 3 beats, 1.5 to 4.0 s per beat) and a first meeting
  gets a safe pocket among known beats instead of a room of its own.
- **Decision:** every room (the death-recovery unit) contains at least one novelty in play order: it **introduces** an element
  the player has never met (mechanic, enemy, trap, pickup, interaction, view or reward), **develops** a known element under a
  condition that changes the answer, or **combines** known elements whose solution needs both. A room that only repeats is
  changed, merged into a neighbour or cut. A **reskin** (new look, same trigger, same answer) and more of the same geometry are
  not novelty. Outside the tutorial a room introduces **at most two** elements, each first met where it is the only unknown
  thing on screen before it is combined; more needs an `Overload reason` that cites an issue. Repetition for mastery stays
  allowed beside a novelty.
- **Relation to earlier rules:** generalises the tutorial's one new element per lesson room (D33-D40) and its D48 form (one
  lesson element plus at most one trap) to every room: D34-D40 and D48 stay the strict form for lesson rooms, D72 is the
  floor for all rooms and the ceiling for ordinary ones. It restates the #73/#75 "teach alone, then combine" rule in the
  current play order (D32). D19 (about 20 s mastered, about 60 s first learning) and D26 are unchanged and recorded per room.
- **System:** one card per shipped room in [ROOM_CARDS.md](ROOM_CARDS.md) (role, purpose, novelty by element id, D19 times,
  retry cost, D26), with an element registry that maps Tiled types to elements so reskins share one id; the rule and workflow
  in [ROOMS.md](ROOMS.md#every-room-gives-something-new-d72); the skill `kimeria-room-design` (`.agents/skills/`, with a
  Claude pointer in `.claude/skills/design-room/`, renamed `kimeria-room-design` by D75); a line in `AGENTS.md`; and `RoomCardsTest` in `:core:test`, which
  derives each element's first sighting from the maps and checks the cards against it (the Gradle test task declares the
  card file as an input).
- **Audit (2026-11-16, verdicts on the cards; the forest-1 part redone after #187/D67 and #104/D68 added two rooms):**
  the six `forest-0` rooms, `forest-1-route`, `forest-1-guard`, `forest-canopy` and `forest-boss` keep
  (`forest-0-wall` watched: its wall repeats the ladder room's "press, the way opens"); `forest-1-traps` and
  `forest-entry` change. The Forest's problem is overload and misplaced repeats, not too little novelty:
  `forest-1-traps`, the unchanged #260 course that D67 kept as one room, introduces four elements and meets its first
  enemy beside two other first sightings, the running escalators and the fireball refill (x 256-450; not on the falling
  platforms, which the hero has crossed 128 px earlier, measured on the map), so it is not met alone (splitting it
  reopens D58's choice); the new route room
  (one introduction, the bat) and guard room (no introduction, two combinations) pass. `forest-entry` introduces six
  (the bat is now first met in `forest-1-route`) and keeps the D24/#95 practice stone, light, ladder and carryable
  torch that `forest-0` now teaches (the author chose to remove the carryable torch too). Both overloaded cards carry
  an `Overload reason` until the follow-ups land.
- **Reference input:** the Primal Planet study (#352, GAME_DESIGN.md "Reference research") supports "develop" (a known
  element on a new surface) and suggests a landmark per room and calm beats after danger; the card has an optional
  `Landmark` field, not gated.
- **Why:** players notice a screen that offers nothing new (F20). The tutorial already followed the rule; the later levels
  had none and showed both failure modes.
- **Not verified:** whether a "develop" really changes the answer and whether each element is first met alone (the gate
  cannot judge it; review does); first-learning times (none measured, #135); how the follow-up splits will feel.

## D73. Falling stone impact feedback (#347, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (frames and sound reviewed). Closes playtest finding F17.
- **Decision:** every `FallingStone` landing, in every skin, throws dust, flying chips and debris that lies 2 to 3 s and fades
  (`EnvironmentFx.stoneImpact`, pooled `KimeriaParticleSystem`), plays the new `stone_impact.wav` (voice-synth, seeds 3601/3602,
  RMS -16.5), and shakes the screen 1.5 px for 0.15 s through `ScreenShake` (off with the Assist Screen shake option, D62).
  Particles rest on the floor line. Details: ART_DIRECTION.md "Environment effects", SOUND_DIRECTION.md "Stone impact".
- **Changed numbers:** pool capacities `DUST_CAPACITY` 24 to 32 and `GRIT_CAPACITY` 32 to 48 (a stone adds 10 dust and 14 grit
  particles to a pool a jump or lever also uses). Peak live grit: a lever burst (24) plus a stone (14) is 38 of 48. No test threshold or tolerance was changed.
- **Allocation:** new scenario `stoneImpactThroughTheRealLevel` 0.0 B/frame (ceiling 8); existing scenarios unchanged.
- **Verified (playtest 2, 2026-11-21, web build; [PLAYTEST_2.md](PLAYTEST_2.md)):** the dust and grit on the real forest-0 tiles; the testers raised nothing, which the author accepted as the check.
- **Not verified:** the sound on a real output (audio was not recorded in playtest 2): tracked in #368 (in-game verification of the playtest changes; also update this document when it is closed).

## D74. Text style system: two voices, glossary and a gate (#339, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (all drafts of [TEXT_AUDIT.md](TEXT_AUDIT.md) section 4). Rules:
  [TEXT_STYLE.md](TEXT_STYLE.md). No shipped string is changed by this decision; the rewrite follows in its own issues.
- **Decision:** narration and the healer speak in the tale voice (no control names, no game jargon such as boss,
  retry, checkpoint, lives, damage, list); hints are plain imperative; labels are one to three words; one form per
  concept per language from the glossary. English source first, author approval, then all five catalogs.
- **Limits:** the pixel limits of D50 are unchanged. New: EN zone messages at most 60 characters and two sentences
  (the five shipped hints over it measure 64 to 77 characters and fit two lines today, so the budget is a margin for
  translations, not a fix of a measured overflow).
- **Gate:** `tools/check_text_style.py` (T1 glossary, T2 tale register, T3 hint budget, T4 key names in hints, T5 unused
  keys, T6 glossary documented), test `tools/test_check_text_style.py` (Gradle `testTextStyleGate`, run before the gate),
  Gradle `validateTextStyle` in `:core:check`, the desktop jar and the web release build. Data: `tools/text_style.json`.
  Register word lists are per language; stems match at a word start, listed words only whole. 43 allowlist entries, one
  per finding (key, language, term), cover today's 43 findings, each naming the open issue (#NNN) that removes it
  (#371: 32, #373: 5, #369: 5, #374: 1); a stale entry or a non-issue reference fails the gate.
- **Test change, stated plainly:** `HealerDialogueTest.tutorialTalesStayInFairyTaleRegisterWithoutNamingControlsOrMechanics`
  now reads its word lists from `tools/text_style.json` (one list for Java and Python, found by walking up to the
  repository root). Its matching changed on purpose: before, every word was a substring checked in every language
  ("alive", "monkey", "sticky" would have failed); now each word is checked in its own language at a word start (or as
  a whole word for short English terms such as key, stick, press, live). The new
  `sharedRegisterListKeepsEveryWordThisTestUsedToPin` asserts every word the test pinned before is still held by its
  group and language; the shared list adds inflections, damage, boss and list, and the tutorial tales pass.
- **Not verified:** native-speaker review of the glossary forms for uk, pl, de and be; whether the 60-character hint
  budget is the right margin (it is a proposal from the audit, not measured against a rewritten hint).

## D75. One style system: the design language, card first, rules land complete (#386, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 ([#386](https://github.com/jlogicgames/edgard_in_kimeria/issues/386), the
  synthesis of the first-playtest audits #335, #339, #340, #347, #348, #351 and #352). Entry point:
  [STYLE_SYSTEM.md](STYLE_SYSTEM.md).
- **Decision:** the game is built in one design language of six principles, each owned by its existing decision:
  (1) readable before lethal (D70, D71, the contrast tiers of D76, [#344](https://github.com/jlogicgames/edgard_in_kimeria/issues/344));
  (2) fair and deterministic with cheap retries (D2, D3, D7, D26); (3) every room gives something new, taught alone then
  combined (D72, D33-D40, D48); (4) **a hazard warns before it acts and shows a consequence after**: the D7 telegraph
  before, a visible and audible result after (screen shake only through `ScreenShake` and its Assist option, D62), and
  no effect hides a warning (the D73 pattern, generalised; measured and refined by [D93](#d93-principle-4-measured-a-hazards-own-act-is-seen-and-heard-hit-or-miss-388-2026-11-17));
  (5) the tale is shown, not only told, in two voices (D74); (6) crude original craft: native pixel art from authored
  sprites, voice-synth sounds generated, never sampled (D21, ART_DIRECTION.md, SOUND_DIRECTION.md).
- **Card first:** a trap, a room or a string is designed on its card (TRAPS.md, ROOM_CARDS.md, the TEXT_STYLE workflow)
  and approved by the author before it is built; a change that spans systems follows the order in STYLE_SYSTEM.md.
- **A rule lands complete:** a new design rule arrives in one change with its D-number, a reference document, a gate
  (or a stated reason that review checks it instead), a shared skill with its Claude pointer when it has a procedure,
  an AGENTS.md paragraph and a row in STYLE_SYSTEM.md.
- **Enforcement (new in this change):**
  - `TrapTeachingRoomTest` (`:core:test`): a trap's `Taught in` (TRAPS.md) starts with its teaching room, a shipped room
    with a card that shows the trap; no earlier room shows the type; a DISGUISED or HIDDEN trap's room introduces its
    element on its card (D71, D72). Five catalogue rows named a map or put the room second and were rewritten; no
    rule or tolerance of `TrapCatalogTest` or `RoomCardsTest` changed (two helpers became visible to the new test).
  - `docs/TRAPS.md` and `tools/text_style.json` are declared `:core:test` inputs, like ROOM_CARDS.md: before, an edit to
    either alone left the tests up to date and `TrapCatalogTest` or `HealerDialogueTest` did not run.
  - `tools/check_doc_gaps.py` (`validateDocGaps`, `:core:check`): on lines of `docs/**/*.md` changed on the branch
    (since the merge-base with `origin/main`, plus the working tree), a block with a gap marker (TODO, not yet, known
    gap, to be measured, needs upstream fix, pending) names an issue (`#362` or `.../issues/362`; an anchor such as
    `#2-foo` or the `#NNN` placeholder is not one). Not judged: headings, fenced code and inline code (quoted syntax),
    and "not yet" followed by a verb of the player's progress ("not yet met": play order, not project state). Run over the last 40 commits it found two real untracked gaps
    (TRAPS.md "the plain skin is the one pending", now #362; D62 "native review pending", now #369), both linked here.
  - `tools/check_skills.py` (`validateSkills`, `:core:check`): shared skills, the index `.agents/skills/README.md` and the
    Claude pointers agree; English only. Every `kimeria-*` skill has a Claude pointer of the same name (`design-room`
    and `game-text` were renamed); seven Russian `openai.yaml` files were translated.
  - `.github/workflows/check.yml` (author's choice, 2026-11-16): every pull request to `main` runs `:core:check` on a
    full-history checkout, then the Python tool tests; before it, no workflow ran `:core:check` or the new gates.
  - The changed-line gates `validateAllocations`, `validateNamedParameters` and `validateDocGaps` default to the base
    `auto` (`tools/git_base.py`): the merge-base with `origin/main` when it exists, else HEAD with a note. Before, the
    first two compared with HEAD, so on a clean checkout (CI) they checked nothing; shown in a scratch clone, where a
    committed `new` in `KimeriaParticleSystem.render` and four literal draw coordinates passed with the old base and fail
    with the new one. The hooks (`--hook`) keep HEAD; `validateSpriteArt` reads the whole tree and needed no base.
  - `tools/check_style_hook.py`, run by the PostToolUse and Stop hooks of Codex and Claude Code: the fast gates that
    apply to the files an edit touched (after the edit) or to every changed file (at Stop), including D76's
    `check_contrast.py` for sprites and maps (about 2.5 s), and the Gradle command of the trap and room tests when
    their inputs change.
- **Stray skill folders:** the Codex desktop app's Claude import ("Migrate skills from ... to ...", on when
  `external-agent-import-sync-enabled` is set in `~/.codex/config.toml`) copied `.claude/skills/design-room` and
  `game-text` to `.agents/skills/` as Codex pointers in every worktree. With the pointers named like their shared skills
  there is no missing folder to create; a folder it does create is unlisted and fails `check_skills.py`.
- **New skill:** `kimeria-sound`, the order of work of SOUND_DIRECTION.md.
- **Why:** the audits each left a working system written in parallel; without one entry point and one workflow the
  next feature picks one system and misses the others.
- **Not verified:** principle 4's gaps, found by the audit of [D93](#d93-principle-4-measured-a-hazards-own-act-is-seen-and-heard-hit-or-miss-388-2026-11-17), are [#443](https://github.com/jlogicgames/edgard_in_kimeria/issues/443) to [#448](https://github.com/jlogicgames/edgard_in_kimeria/issues/448) (#443 and #447 are delivered, see D93; enemies were delivered by D171 and D173); whether the Codex import overwrites
  an existing `.agents/skills` folder of the same name (its code was read only as strings; `check_skills.py` fails if a
  shared skill turns into a pointer); Codex reading the `hookSpecificOutput` reminder (Claude Code's format). All three
  are checked in [#389](https://github.com/jlogicgames/edgard_in_kimeria/issues/389).

## D76. Three contrast tiers: background, decor, active (#344, playtest F15, 2026-11-16)

- **Status:** Rule accepted by the author, 2026-11-16, with the 0.28 active floor; the recolour of the bush, the static
  look-alike mushroom and the hanging vine, and the lever outline, approved and built the same day. Playtest F15 in [PLAYTEST_1.md](PLAYTEST_1.md).
  Section and measured inventory: [ART_DIRECTION.md, "Contrast tiers"](ART_DIRECTION.md#contrast-tiers-d76-playtest-f15-344).
  *Update 2026-11-17 (D92):* the background is now each map's flat `background` colour, one sample per placement; the
  sky and its offsets below are history. Since D108 the gate samples the map's scenery layers over that colour.
- **Rule:** every sprite belongs to one tier. It is measured against what the game draws behind it (the screen-fixed
  sky at several horizontal offsets plus the tile layer) at every placement, in its rest frame (glowing sprites at full
  and dimmest glow, the bush in every frame); the worst placement counts.
  - **Active** (the hero, traps and their at-rest cues, enemies, collectables, mechanisms, terrain): outline
    **at least 0.28**. The near-black ink contour and the accent hues (magenta, lime, ember and gold, honey, sulphur,
    the pickup violet) belong to this tier only.
  - **Decor** (scenery sprites in the play plane: the `Decor` kinds and `HangingVine`): outline **at most 0.20**, body
    **0.08 to 0.20**, p90 chroma **at most 0.10**, no accent hue, no idle animation. *(The absolute ink floor, no pixel under OKLab L 0.30, is superseded by D108, 2026-11-20.)*
  - **Background** (sky, tile scenery, later parallax layers): no louder than decor, and static.
- **Metrics (OKLab):** outline is the mean lightness difference between each silhouette pixel and the background pixel
  just outside it. Body is the mean colour distance between each opaque pixel and the background under it. Chroma is
  the 90th percentile of the sprite's chroma.
- **Why these numbers (measured 2026-11-16 on forest-0, forest-1 and forest-2):**
  - Active sprites measured 0.25 to 0.48. Only the lever fell under 0.28 (below); no playtester reported any active
    sprite as hard to see except the stump (F18, reads as scenery by shape and colour, not by contrast: it measures 0.39).
  - The decor measured 0.31 to 0.57 with the same ink contour as the traps; the bush used the pickups' violet. That was F15.
  - 0.20 leaves 0.08, about four just-noticeable lightness steps, between the tiers; the body ceiling sits at the
    quietest tile scenery nobody complained about (rocks, 0.21); the body floor keeps the decor and the bush's
    brush-past (D64) visible.
- **Recolour (palette lines of `art/objects/decor/{bush,lookalike,vine}.grid` only; every pixel, frame and size
  unchanged):**
  - The bush is muted grey-green instead of violet.
  - The look-alike is muted grey-beige, keeping its tuft and rings.
  - The vine is pale dull olive.
  - All three lost the ink contour for a darker shade of their own hue.
  - Measured after: bush outline 0.12 to 0.18 in all four frames, look-alike 0.16, vine 0.06 to 0.16 (it was 0.57 in
    front of a cloud).
  - The brush-past changes the same pixels as before, with a smaller colour step per pixel (0.10 to 0.12, was 0.26 to 0.32).
- **Lever raised (author-approved art, 2026-11-16):** every `Trigger` draws the lever, and the one in front of the tile
  rubble at forest-2 x 128 measured 0.25 (the pulled frame 0.27 to 0.30 everywhere). A 1 px outline in the lever's own
  near-black `010000` around both frames, painted into `art/objects/lever-pixel.png` (removed in #413), lifts it to 0.47 to 0.58; the 3/4
  drawing, colours, frame, pivot and bottom line are unchanged. Active sprites now measure 0.28 (YellowMob) to 0.58.
- **Consistent with:**
  - [D71](#d71-traps-are-visible-before-they-fire-2026-11-16): "the active tier" is this tier, and at-rest cues are
    drawn in it.
  - [D63](#d63-honey-fungus-and-false-honey-fungus-a-pair-of-look-alike-proximity-mushrooms-295-phase-1-decision-and-art):
    both honey fungi are active (0.36 and up). The static look-alike is decor and no longer imitates them at full
    contrast, so the real-or-false game stays between the active pair.
  - [D64](#d64-feel-fixes-for-the-239-environment-effects-landing-dust-bush-trigger-looping-wall-rumble-2026-11-13):
    the bush trigger and frames are unchanged.
- **Not sufficient alone:** contrast does not make a trap read as a trap; D71's silhouette and cue rules still apply.
- **Update 2026-11-21 ([D120](#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21)):** the decor tier is drawn in a neutral dark palette with real hues (leaf green,
  bark brown, moss), not slate, teal or grey; the limits above are unchanged and every decor sprite passes them over the new layers.
- **Enforcement:** `tools/check_contrast.py` (test `tools/test_check_contrast.py`, Gradle `testContrastGate`, run
  before the gate), Gradle `validateContrast` in `:core:check`, the desktop jar and the web release build. It fails an
  active sprite under the floor (the lever in both frames), a decor sprite over a ceiling or under the body floor, and any object type in
  SpawnPoints or Collisions that is classified neither as a sprite with its tier nor as drawing nothing of its own.
  There are no exemptions.
- **Known gap:** the third-party tile scenery is louder than the background ceiling (rocks 0.29, signs, dead trees
  and tile bushes 0.36 to 0.37). The gate reports it without gating; replacing the tileset is
  [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189) (its checklist carries the D76 background ceiling).
- **Update ([#595](https://github.com/jlogicgames/edgard_in_kimeria/issues/595), 2026-11-25):** the village sign is removed from the tileset and from forest-2, so the gate no longer reports it.
- **Not verified:** the recoloured decor in the running game, by the author's eye (desktop and web): tracked in
  [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** trees and bushes are drawn opaque and clear in another palette, a little paler or darker than the active elements, and the glows are replaced by softer pixelfx effects, so the tier numbers are re-measured; this decision will be revised by issues [#555](https://github.com/jlogicgames/edgard_in_kimeria/issues/555), [#544](https://github.com/jlogicgames/edgard_in_kimeria/issues/544).

- **Update ([#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571), 2026-11-21, [D117](#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21)):** monster bodies (D101) leave the decor tier: a body keeps its live
  palette, ink and moon rim and is measured as active (outline at least 0.28 at every spot where it can lie).

## D77. Story screens are static pages (playtest F2, #336, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (the plan of 2026-11-15 and this draft).
- **Decision:** the opening and the ending are cut at paragraph breaks into pages, measured with the body font (D70) at
  load; a paragraph taller than a page fails the load and is never allowed to overflow, so no wording changes to fit.
  Paragraphs fade in (0.9 s each, 1.6 s apart) from the top and stay; nothing scrolls and nothing turns by itself.
- **Controls:** any fresh key, gamepad button or tap shows the rest of the page, then turns it; the last turn fades out.
  Escape or the pad's Back/Start leaves at once. Input is ignored for 0.6 s after a page starts and after it is whole,
  so a held button cannot skip pages. With Instant text (D11) a page appears whole and turns at once.
- **Measured:** the opening and the ending are one page in all five languages (the longest opening, German, ends 258 px
  from the screen top; the page area ends at 304 px). `AllocationBudgetTest.pagedIntro`: 0.0 B/frame, instant text off
  and on (ceiling 8), with the touch skip button's `updateSkip` and `renderSkipButton` in the measured loop. The harness's
  proxied `Gdx.input` allocates 120 B/frame by itself (24 B for each of the 5 polled pointers; measured alone, and the
  JIT sometimes removes it), so the scenario subtracts that baseline: 0.0 B/frame left in 3 runs.
- **No new string:** a pulsing triangle marks a page that waits for the button. (Amended by [D118](#d118-the-intro-names-its-skip-key-534-2026-11-21): the skip hint is a string.)
- **Touch skip button (author-approved, 2026-11-16; "good enough for now, polish later"):** on touch devices only, an
  icon-only button (skip to end, a play triangle and a bar, no string) sits top right of the picture at (606, 22),
  radius 13, hit radius 26 like the pause button. Paging is single-finger: a tap while another finger is already down turns no page (libGDX reports `justTouched` without a pointer index; `IntroInputTest` pins it); the button polls every pointer on its own, so any finger skips. A tap calls the same `IntroScreen.skip()` as Escape and Back, also
  during the input lock and on the ending, and that tap never also turns a page (the skip wins in the same frame).
  Art: `art/hud/touch/skip.grid` and `skip-down.grid` (exported by `tools/touch_control_sprites.py`). The outermost
  outline is white: the navy outline of the other discs measures 0.20 (OKLab) against the black story screen, under the
  0.28 active floor of [D76](#d76-three-contrast-tiers-background-decor-active-344-playtest-f15-2026-11-16); the white one
  measures 0.99. `TouchControlArtTest` pins it; `validateContrast` covers world sprites, not touch art.
- **Verified (playtest 2, 2026-11-21, web build, Ukrainian; [PLAYTEST_2.md](PLAYTEST_2.md)):** the opening pages in Ukrainian on the web build; the testers raised nothing about reading them, which the author accepted as the check.
- **Not verified:** the ending page, the de and be pages, the look on desktop and the button on a real touch device
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the intro shows a small skip hint, reversing "no new string" (author decision); [D118](#d118-the-intro-names-its-skip-key-534-2026-11-21) (issue [#534](https://github.com/jlogicgames/edgard_in_kimeria/issues/534)) revises it. The intro retold in tale formulae over six leaves on an open book is [D133](#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24): the opening is no longer one page cut by paragraph, but six leaves (three spreads) on a book; the ending is unchanged.

- **Update (2026-12-04, [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)):** the opening these pages show is four leaves (two spreads), not twelve; a player who skips with Esc, Back, Start or the touch icon misses far less, because the book now carries only what a player needs to start. The static pages, the skip keys and hint, fresh-press paging and the Instant text option are unchanged.

## D78. The dialogue is a codec-style storybook screen (playtest F3/F10, #337, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (Phase A mock-up, style A "walnut and gilt"; frontal portraits; a 1 px
  speaker bob; the frame as authored art).
- **Decision:** every healer conversation (the forest-0 start tale, the farewell, the pre-boss stop, the post-victory
  guide and later the first-death line, #341) uses one screen: two 176 px portrait windows face each other (Edgard
  left, the healer right; portraits 158 px, was 64), in a carved walnut frame with a gilt bead, crests and name plates,
  joined by the silver thread of [#228](https://github.com/jlogicgames/edgard_in_kimeria/issues/228). The speaker's
  window, crest and plate are lit and the portrait lifts 1 px for half of every 1.2 s; the listener's window, crest and
  plate are at half brightness (the two brightest gilts capped lower, see Contrast) and the portrait is multiplied by (0.55, 0.58, 0.70). A gilt notch on the text box points at
  the speaker; Edgard's text stays white and left-aligned, the healer's green and right-aligned. A glint runs along the
  thread from the speaker to the listener as each line starts (0.8 s).
- **Text box:** one box, 556 px of text, four lines of the 18 px dialogue font (D70). Every spoken line in all five
  languages fits in three (the longest, de `HEALER_TALE_FIREGIFT`, 1459 px), so one line stays spare for the
  first-death line. `HealerDialogueTest` holds both; the old two-thirds speaker regions (D41) are gone.
- **Pre-boss stop:** the checklist and the choices move to the column between the windows (232 px); the longest choice
  (uk, 173 px) fits with its markers in every language (`LocalizationLayoutTest`).
- **Opening:** 0.3 s (`HealerDialogue.OPEN_SECONDS`): the windows unfold (0 to 0.15 s), the box opens (to 0.2 s), the
  thread draws in from Edgard's wrist (0.1 to 0.3 s); the first letter comes after it. Instant text (D11) shows the line
  whole once the frame is whole. Paused time does not advance it; gameplay timing is unchanged (the world is stopped
  during a dialogue, as before). **Input waits for it** (review, 2026-11-16): `HealerDialogue.interact` takes no press,
  tap or choice before the screen is open, since no text is drawn yet; a press would otherwise skip the typewriter
  unseen, or with instant text advance lines nobody read. `HealerDialogueTest.inputDuringTheOpeningIsIgnored` covers both
  settings.
- **Art:** native pixel art, hand-drawn grids in `art/ui/dialogue/` exported by `tools/dialogue_frame_sprites.py` to
  `assets/images/ui/dialogue-*.png` (nine-patches, at most 16 colours, `check_sprite_art.py` contracts). The gilt is a muted
  `d8c08a`/`a8844a`, not the reserved gold `ffd23a` or honey `e2b25a`. The window opening is a dusk blue `3d4a68`: on the
  first dark navy the portraits' dark contours vanished (healer outline 0.05 dimmed).
- **Contrast (D76 by analogy):** `check_contrast.py` measures world sprites only, so `tools/test_dialogue_frame_sprites.py`
  holds every element of the frame to the tiers, on the exported art, with the layout read from `HealerDialogueView`.
  An element's loudness is its loudest colour against the ground it sits on (OKLab L; a window without its opening,
  which is measured with the portraits):
  - active, at least 0.28, what names the speaker or can be chosen: the speaker's bead 0.40 on the opening; the speaker's
    window band, crest and plate 0.64 on the page (the plate's rule 0.58 on its fill); the notch 0.64; the choices, idle
    0.29 on the page and 0.30 on the ink, selected 0.65; the thread's outline 0.43 to 0.44 on the screen it crosses;
  - decor, at most 0.20, the ornament and the listener: the listener's bead 0.07 on the opening; the listener's window
    band 0.17, crest 0.17 and plate 0.17 on the page (its rule 0.17 on its fill); the page border 0.17; the text box border
    0.17 on the page and 0.18 on the ink. The first build had the dim sheets at plain half brightness, whose rosette
    highlights measured 0.32: the two brightest dim gilts are capped at `44361e` and `3e3728` (0.18 at most from the page
    and the ink; review, 2026-11-16);
  - the dimmed portraits' outline 0.21 (Edgard) and 0.20 (healer) on the opening (at least 0.15), and visibly darker.
  Text against its ground (WCAG): lines 19.4 (Edgard) and 11.6 (healer), listener names 7.9 and 5.0, the prompt 8.8.
- **Allocation:** `AllocationBudgetTest.healerDialogueScreen`, two full runs: the tale line revealing 0.0 to 0.3 B/frame
  with instant text off or on, the pre-boss checklist and choices 0.0 (ceiling 8). Text is drawn from blocks built when a line, the language
  or a label changes (a new line every frame measured 16 B/frame, an event); the checklist's inventory and coin facts are
  read once per dialogue, since the world is paused while it is open. The screen queues at most 8 text blocks a frame
  (two names, the line, the checklist, two choices, two markers); `Overlay`'s block queue holds 16 before it grows, room
  for the first-death line (#341) and the fairy (#338). Headroom was chosen over a failing check: libGDX `Array.clear`
  keeps its storage, so an overflow would cost one growth, not one per frame.
- **No new string.**
- **Update (playtest, [#495](https://github.com/jlogicgames/edgard_in_kimeria/issues/495), author decision 2026-11-19; supersedes "joined by the silver thread" for the start tale and the 0.8 s glint):** the thread appears
  only when the healer explains it, and stays from then on. The start tale has none before `HEALER_TALE_THREAD`; that
  line draws it from Edgard's wrist to the healer over 1.2 s (`HealerDialogue.THREAD_TIE_SECONDS`), the glint on its
  leading end, then the speaker-to-listener glint runs. Every later conversation has it from the opening. Instant text
  shows it whole on that line's first frame (no motion, as D132's flights). Nothing is saved: the tale plays once per run
  and every other conversation comes after it. The glint is 13 px for 1.4 s (was 5 px for 0.8 s): 7.9 CSS px on a
  390 px portrait phone (was 3.0); D132's arrival flash uses the same sprite and grew with it.
  `AllocationBudgetTest.healerDialogueThreadTying` covers the draw-in. Measurements and rule:
  [ART_DIRECTION.md](ART_DIRECTION.md#dialogue-screen-d78-playtest-f3f10-337).
  Checked by the agent, 2026-11-25: the web release build in headless Chromium, English, the forest-0 start tale, with a
  stepped clock. At 390 × 844 (3×, portrait): no thread on lines 1 to 5, the draw-in on line 6 with the glint on its end,
  then the glint back from the healer; the glint measured 7.3 to 8.0 CSS px. At 844 × 390 (landscape): the thread there
  from the start of line 7 with its glint. That run did not reach the later conversations or a real phone; the author
  saw all the dialogues on a phone the same day (no device or capture recorded), and
  [#495](https://github.com/jlogicgames/edgard_in_kimeria/issues/495) was closed.
- **Checked (2026-11-16, agent):** the web release build in headless Chromium at 1280 × 720, English, the forest-0 start
  tale: the healer's first line, Edgard's answer (the lit side, notch and name colours swap) and the fire gift (three
  lines, one spare). Those captures predate the dim-gilt cap above (only the listener's rosette highlights changed). Playtest 2 (2026-11-21, web build, Ukrainian; [PLAYTEST_2.md](PLAYTEST_2.md)) played the dialogue and raised no fit problem; the author accepted that as the check. **Not verified:** the desktop build, the other languages and the pre-boss stop in a running game
  (font metrics only), the opening's timing on screen, and a touch device
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).
- **Update (author review, [#616](https://github.com/jlogicgames/edgard_in_kimeria/issues/616), 2026-11-24, [D142](#d142-the-dialogue-screen-stands-still-centred-names-an-even-text-box-a-darker-listener-616-amends-d78-d134-2026-11-25)):** supersedes the 1 px speaker bob, the gilt notch, the 158 px portrait size and the
  listener's (0.55, 0.58, 0.70) multiplier above: the portraits are still and fill the 160 px opening, no pointer, a darker
  listener. A spoken line is 402 px wide, not 556, and may fill all four lines.
- **Update (2026-12-04, playtest 4, [D190](#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04), open):** the author saw the glint run on every line but on a hand-over only at first, and thinks it should not; proposal: only on a hand-over and on tying the thread ([#800](https://github.com/jlogicgames/edgard_in_kimeria/issues/800), open). The #495 update above stands until then.


## D79. The hero is redrawn bigger, with two facings and ladder up and down (playtest F11, F21, #343, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (the Phase A art spec, as recommended); the core set is built, the
  second set follows (below). **Superseded in its art by
  [D168](#d168-the-hero-is-hero-knight-2-recoloured-to-edgard-mirrored-for-the-other-facing-706-2026-11-29-amends-d79-d23-d82)**
  (Hero Knight 2 recoloured, 80×64 frames drawn at (x − 16, y − 16), a 40 px figure, the left facing mirrored); the box and the
  ladder's separate clips stay.
- **Frame and box:** the hero is drawn in **64×64** frames; the 48×48 Entity box (`position`, `size`, spawn and room
  geometry) and the 11×22 hitbox are unchanged, so physics, every route test and the label anchor are untouched.
  The frame is registered with the feet on its last row (63) and the body axis on x 31.5, and drawn at
  `(position.x + pivotX() - 31.5, position.y + 48 - 64)` = **(x − 8, y − 16)**. World Y grows down: the frame's top is
  16 px above the box and its bottom is the hitbox bottom, the floor line (`Player.frameX/frameY`).
- **Size:** standing and running poses are at most **31 px** tall (the old figure was 24 to 25 px, about ×1.25), because
  the lowest gap the hero walks under is 32 px (forest-1 x 2296 to 2500; forest-2 x 240 and 1488 under a `Platform`).
  The head is drawn 9 px above the hitbox top; something passing over the drawn head does not kill (accepted).
- **Two facings:** `hero-right.png` and `hero-left.png` share one layout and nothing is mirrored at runtime. The sword is
  always in Edgard's **right hand**: in front of the body facing right, behind it facing left (the near left fist is
  empty), so it no longer jumps hands when he turns (F11). Left frames start as the mirror of the right ones in the
  grid (`frame ... flip`) and are then redrawn where the sword is.
- **Ladder:** `hero-ladder.png`, a back view used by both facings, with separate clips for climbing **up**, climbing
  **down** (the head turned to look down over the shoulder) and **holding still**, chosen by the ladder direction (the
  input, since a ladder zeroes the velocity). The old per-frame drop table (`LADDER_FRAME_DROP`) is gone: every ladder
  frame stands on its last row.
- **Clips (0.1 s a frame):** idle 4, run 6 (was 4), jump 2 (rise, apex; holds the apex), fall 2, attack **7**, look up
  and down 1 each, wall clamber 1, hit **2**, appear **4**, disappear **4**; ladder up 4, down 4, hold 1. The counts in
  bold are gameplay timing and did not change. The attack's blade ends at the unchanged sword box (x 9..46 of the box,
  17 px ahead of the body).
- **Carried object:** the grip is the near hand's palm, measured per facing on the new frames (`Player.heldObjectGrip`).
  Standing and running, the carry clips' near fist holds it (second set below); jumping, falling and attacking keep the
  core frames' palm. `DirectionalActionsTest` pins the palms: carrying, x 32 facing right and 15 facing left (the carry
  fist; the core idle palm was 31 and 16); the facing-left jump palm moved from (26, 17), measured on the old 48 px art,
  to (16, 22), the raised empty left fist of the new frame.
- **Art:** original, hand-drawn as a pixel grid (`art/hero/hero.grid`, 15 colours plus transparency, ink contour
  `0b0814`), exported exactly (no quantizing) by `tools/hero_sprites.py`; `tools/test_hero_sprites.py` checks the
  export, the palette and the binary alpha. `Player.png`, `Look.png` and `tools/export_player_look.py` are retired.
- **Measured:**
  - Contrast (D76): idle in both facings at every spawn point, worst outline **0.349** (floor 0.28); `check_contrast.py`
    measures both sheets under the `Player` key. The Phase A sweep over every walkable surface gave 0.320 worst for
    the sample frames.
  - Label above the hero (D33, D49, D50, unchanged and green): against the **drawn** hero
    (`LadderLessonTest.theLabelClearsTheDrawnHeroAsWellAsItsHitbox`), the label clears it by at least **16 px** on the
    floor in every sampled position (asserted: never crossing). Airborne or climbing under the zone message (D33's one
    accepted case) the label overlaps the drawn head by up to **7 px**, which is reported, not asserted.
  - `AllocationBudgetTest.heroDrawPathInBothFacingsAndOnTheLadder`: **0.0 B/frame** (ceiling 8), every state in both
    facings and the three ladder clips, with the grip.
  - `HeroFrameTest`: every grounded and ladder frame stands on its last row; the drawn feet meet the floor line in
    every grounded frame of a walk, a turn and an attack each way; idle, run and look are at most 31 px tall; the
    ladder plays up, hold and down as separate clips with the feet on the rung line.
- **Second set (#343 part 2, approved by the author 2026-11-16):** 34 more frames, rows 10 to 14 of both facing sheets
  (now 448×960):
  - **Carry idle 4 and carry run 6:** the sword sheathed on his back, the object in the near fist.
  - **Throw 3:** wind-up, release, follow-through.
  - **Land 1:** a squat, the sword lowered.
  - **The thread pull of [#341](https://github.com/jlogicgames/edgard_in_kimeria/issues/341), 3:** tug, lift and land.

  `Player` draws them over its states without changing the state machine or any timing:
  - Carrying draws the carry clips in place of idle, look and run.
  - A throw plays its clip for 0.3 s.
  - A landing that kicks up dust (and is not carrying) plays the squat for 0.1 s, counted from the first frame it
    shows.
  - The pull is drawn in place of everything else while `showPull(PULL_TUG | PULL_LIFT | PULL_LAND)` holds a frame
    (`NO_PULL` stops). `pullWrist(frame, out)` gives the world position (Y down) of the centre of the left wrist's
    pixel, where the thread is tied. The thread is on the left wrist in both facings: the far hand facing right, the
    near one facing left.

  Measured:
  - **Wrist pixels (frame):** tug and lift (17, 44) facing right and (46, 44) facing left; land (23, 52) and (24, 52).
    `HeroFrameTest` checks each one is the drawn forearm's skin.
  - **Contrast (D76, sweep over every walkable surface):** worst 0.324 (`l.throw1`) against 0.340 for the core idle;
    the gate measures carry idle in both facings.
  - **`HeroFrameTest`:** the carry clips while holding, with the feet on the floor line; the throw for 17 or 18 frames
    at 60 Hz; the squat for 5 or 6; the pull frames and the wrists in both facings.
  - **`AllocationBudgetTest.heroDrawPathInBothFacingsAndOnTheLadder`:** with the pull frames, 0.0 and 0.6 B/frame in
    two runs (ceiling 8).
  - **Known limit:** jumping while carrying still draws the core jump frame, so facing right the object rides in the
    raised sword hand for the jump.
- **Not verified:** the hero in the running game, by the author's eye (desktop and web):
  [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

## D80. Tree branches: one-way perches and rotten branches (#349, playtest F13, 2026-11-16)

- **Superseded in part:** the tree room's "no enemy, no death" is superseded for the beetle by D100 (#327, 2026-11-18): a
  beetle at the sound tree's foot makes standing in its burst the room's one death; the branch rules below stand. **The beetle was
  removed again by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (2026-11-19, D105, D107): the room is forest-1's one `reward` room and nothing in it kills.**
- **Status:** Accepted by the author, 2026-11-16 (the Phase A card and placement: a non-lethal break, a decor trunk, no
  coin, the room at the end of `forest-1`). Built; playtest F13 in [PLAYTEST_1.md](PLAYTEST_1.md).
- **Decision:** a tree is climbed by jumping up through one-way branches: a sound branch is a `Collisions` `Platform`
  with `skin=branch` (one 32x16 segment; `mirror` draws it on the left of its trunk). A rotten branch is the `branch` skin
  of `FallingPlatform`: VISIBLE at rest (D71: dead grey wood, a split with a pale splinter mid-top, one dry leaf), with the
  log's frames (crumble1, crumble2) and the shared `TrapWarnings.FALLING_PLATFORM_SECONDS` warning. Behaviour is the
  existing platform's: nothing new in the physics. The trunk is a `Decor` kind (`trunk`, one frame, decor tier); each kind now says explicitly whether it `brushes` (the bush) beside `still` (the look-alike), and the trunk does neither.
- **Elements (D72):** the rotten branch is a reskin of `crumble-support`; the new element is the climb, `branch-climb`
  (a skill). Its room develops crumble-support: on a climb a break costs height, not life, and the escape is upward.
- **Placement, checked at load** (`FallingPlatform.branchProblem`, mirrored in `tools/check_tiled_links.py`):
  - **D26:** a fallen branch stays fallen until death or a healer revisit, and a fall on a climb does not kill, so a rotten
    branch is never the only way up: the room's exit or checkpoint must be reachable from its entrance over plain blocks
    and one-way platforms alone (each step at most 48 px up and 32 px across; ladders, lifts and other falling platforms
    are not counted).
  - **D69:** no one-way platform lies under a rotten branch within its 200 px fall (its span widened by 16 px each side),
    so a sinking branch never carries the hero onto a sound one. D69's floor guard then stands him on the floor line. The
    boundary is pinned on both sides: 16 px beside passes, 15 px fails, 200 px down fails, 201 px passes
    (`TreeClimbTest`, `test_check_tiled_links.py`). The shipped room sits exactly on it (the crown and the zig-zag start
    16 px right of the rotten column).
  - **What the D26 check does not model:** it is a coarse reachability over top edges, not a movement simulation. Every
    plain block counts as a step (a wall's top or a ceiling slab too), and nothing blocks a jump: no ceiling, wall or block
    in the way, no head room, no run-up. It can therefore pass a room the hero cannot climb; it only catches a rotten
    branch that is the sole support in reach. A room's D26 claim rests on its route test (`TreeClimbTest` climbs the sure
    line with real input with every combination of rotten branches gone), not on this check.
  - **Two copies of the rules:** the check exists in Java (`FallingPlatform.branchProblem`, at load) and in Python
    (`branch_problems` in `tools/check_tiled_links.py`, for maps), as every placement rule here does. The Python side
    reads the numbers from the Java class, but the logic is written twice, so the two must change together; both have
    the same boundary tests.
- **Reads apart from `FallingBranch`:** underfoot versus overhead, dead grey versus tan with violet buds, a mid-top split
  versus the pale cracked band at the joint (#361). From the plain falling platform (a striped slab) and the log (brown, intact
  until landed on): by material; the crumble frames are shared on purpose, because it is the same element.
  *Redrawn by D150 (2026-11-27): the falling branch carries violet leaves and a split by the trunk.*
- **Room:** `forest-1-tree` (forest-1's fourth and last room; the guard room's checkpoint became its `RoomExit` at the
  same x, so D68's times are unchanged). Two trees: a column of five rotten branches next to the entrance (the fast line)
  and a zig-zag of five sound branches that starts on the far side (the sure line), meeting at a crown branch (y 32) that
  holds the level `Checkpoint`. No enemy, no lethal trap, no coin, no hint.
- **Measured** (`TreeClimbTest`, scripted hero, real keyboard input; an author check, not a novice playtest): fast line
  4.95 s, sure line 6.23 s, so the rotten column saves 1.28 s. A first layout, with the zig-zag starting on the near side,
  saved only 0.27 s, so the zig-zag was moved to start on the far side, as the Phase A card said. Stopping on a rotten
  branch and riding it down: 7.72 s (lowest branch) to 11.05 s (top branch) in total, so the worst fall costs 6.10 s.
  The hero never dies; the sure line reaches the crown with any of the 32 subsets of rotten branches gone. A rotten
  branch falls one frame after the shared 1.0 s warning; rising through it from below starts nothing.
- **Allocation (5 full-suite runs of `:core:test` and `:core:check`, with the `CollideBody` index loops below):**
  `AllocationBudgetTest.forest1TreeRoom` 537.8 to 897.8 B/frame (ceiling 990) and
  `forest1TreeRoomRidingARottenBranchDown` 611.3 to 923.3 (ceiling 1,020); each ceiling is the highest full-suite run
  plus about 10 %, the whole-room convention of the route and guard rooms; the cost is the harness and level code, as the
  other room scenarios. The value moves with JIT state together with the other room scenes (the 897.8 runs had the
  route room at 897.9 and the guard room at 906.2); a first ceiling of 880, set from the first 3 runs, failed the next 2. Before the index loops they measured 713.9 (881.7 in the full suite) and 1,050.9. A control run
  then, with the hero stood on a sound branch and nothing falling, measured 1,025.8, so the warning, the fall and the
  floor guard add about 25 B/frame: the shared warning light spawned at each trigger, as the log's is. No new per-frame
  code: the skin is chosen in the constructor.
- **`CollideBody` index loops:** the hero's and the mobs' collision passes iterated `level.collisionBlocks`, `escalators`
  and `fallingPlatforms` with for-each, which AGENTS.md forbids in per-frame code (the iterators D69 noted that
  `check_allocations.py` does not see). They are index loops now (behaviour unchanged, same order and `break`s).
  `checkHorizontalCollisions` takes a `List<CollisionBlock>` instead of an `Iterable`, so it can index; every caller
  already passed a list (`level.collisionBlocks`, and `List.of(...)` in `OneWayPlatformTest`). The change stays on its
  own merit: it removes those iterators, and the whole-room scenes allocate less (forest-1 room 1 1,322 to 938 B/frame,
  the tree room 881.7 to at most 801.8 in the full suite). No ceiling was lowered or raised for it.
- **Known intermittent failure:** `ridingARunningEscalatorCostsNoMoreThanStandingStill`, fixed by D83 (#391).
- **Changed existing tests (no threshold relaxed):** `RoomTest` (four forest-1 rooms, the guard room's exit, the
  checkpoint in room 4), `RoomCeilingTest` (four forest-1 rooms), `RoomCardsTest` (13 cards), `Forest1CombatTest` (the
  guard room ends at its `RoomExit`, at the checkpoint's x: the same three route times), `DecorTest` (the `trunk` kind;
  the bush count skips kinds that do not brush), `SpriteSheetContractsTest` (three new sheets), `test_check_tiled_links.py`
  (the decor kind set includes `trunk`; it pins that set and was missed in the first run, since `:core:check` does not run
  the tools' tests).
- **Not verified:** the look and the read distance in the running game, desktop and web
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)); first learning
  ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)). The jump height the layout relies on (about 58 px,
  48 px steps) is measured only at the 60 Hz step of the tests: gravity is added per physics step.

## D81. The silver thread pulls Edgard back on every death; the healer speaks on the first (playtest F7, F9, #341, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (the Phase A proposal as recommended: timeline, look, line A, legacy
  saves told, the pluck). Built; playtest F7 and F9 in [PLAYTEST_1.md](PLAYTEST_1.md). Amends
  [D3](#d3-death-resets-the-current-room-and-respawn-is-instant)'s respawn presentation; D3's room reset is unchanged.
- **Decision:**
  - **Every death with a visible cause shows the silver thread** of [#228](STORY.md): it draws out from Edgard's wrist
    toward the room start (0.10 to 0.30 s after the killing frame, hanging 16 px), tightens while a glint runs from
    the start to the wrist (0.30 to 0.45 s), and pulls (from 0.45 s: the hero is drawn up to 10 px toward the start and
    2 px up; his box stays). The world keeps its ×0.2 slow motion until black, so the cause stays live. A death fade
    (`RoomFade`, its 0.25 s halves) starts as the thread goes taut and reaches black at 0.70 s, where the slow motion
    used to end; the room is rebuilt there and the camera snaps to the start (no pan). Edgard lands at the start with
    the thread slack under the 0.25 s fade-in (the landing pose for 0.20 s, then idle; the slack thread dissolves
    from its far end while the landing pose is drawn) and takes input on the first frame after it.
  - **A fall into a pit** (nothing to see, D3) keeps its instant rebuild and 0.35 s camera pan; the 0.40 s appear clip is
    replaced by the landing pose (0.25 s) and idle (0.15 s), with the slack thread dissolving over the landing pose.
  - **Death to control** (first frame the hero moves with Right held, real `KimeriaGame` frame code, 60 Hz,
    `KimeriaGameDeathTimingTest`): before, a hit took **67 frames, 1.117 s** (0.70 s slow motion, then the 0.40 s
    appear clip under a 0.35 s pan; the same on forest-0, -1 and -2, 1.111 s at 144 Hz, 1.133 s at 30 Hz) and a pit
    **25 frames, 0.417 s**; there was no fade. Now a hit takes **58 frames, 0.967 s** (also at 144 Hz, within a frame) and
    a pit **25 frames, 0.417 s**. Both are pinned; neither may grow without a new decision (D3 fast retry).
  - **Trade-off, accepted:** the cause of death is fully visible for 0.45 s instead of 0.70 s; the fade dims it to black
    by 0.70 s (readable to about 0.55 s).
  - **The look (D76 active tier):** 2 px, silver `d8dee9` over ink `0b0d18`, and the 5 px glint star D78 first drew
    (the dialogue screen's grew to 13 px in #495; this one did not), authored in
    `art/objects/silver-thread.grid` and exported exactly by `tools/silver_thread_sprites.py`. The D78 dialogue silvers
    (`9aa3b6` over `5d6577`) measured 0.104 on the forest sky, and `d8dee9` over `5d6577` 0.196; with the ink, the worst
    outline over every RoomStart of forest-0, -1 and -2, four thread shapes (taut and slack, level and sloped) and eight
    sky offsets is **0.340** (forest-0's lever room, with the landing wrist as the anchor; floor 0.28), pinned by `tools/test_silver_thread_sprites.py`. The dialogue thread keeps
    its own palette: it sits on the walnut page, not the sky.
  - **A deliberate, argued exception to principle 6** ("nothing procedural stands in for an object",
    [STYLE_SYSTEM.md](STYLE_SYSTEM.md)): the thread is not an object sprite but a line between two moving points (the
    wrist of a falling hero and the room start), whose length and slope change with every death; a fixed sprite cannot
    carry that. What is computed is only the curve: a chord with a parabolic sag, stamped one pixel step at a time with
    the authored 1x2 strand (`effects.SilverThread`), so it stays native pixel art in authored colours with no rotation,
    scaling or blending. Nothing else is procedural; the hero's poses stay authored frames. `check_sprite_art.py` guards
    the strand image like any world sprite; no gate exemption is used.
  - **The sag stops at the floor** (review of #341): while the thread draws out, its 16 px sag never takes it below the
    higher of the two floor lines (the hero's and the start's); where the chord itself is lower (a death below the start),
    the thread follows the chord. Without it, a death 48 px below the start hung the thread up to 27 px under the
    start's floor line (`SilverThreadTest.aDeathBelowTheStartNeverSagsUnderTheStartsFloor`, which fails with the clamp
    off). The slack thread after the pull is a drape that meets the floor at its lowest point and a coil lying on it,
    on the tied wrist's side of the body (the side is taken from the wrist's position against the body's centre; it is
    behind him, since he always lands facing right), and it is drawn only with the landing frame (0.20 s after a pull,
    0.25 s after a pit), dissolving over it. The
    web build showed both earlier versions wrong (2026-11-17): a drape always to the right crossed his legs, and a
    slack thread that outlived the landing frame hung in the air where the hand no longer was. `SilverThreadTest` checks
    the side, the dissolve and the lifetime on both paths (`arriveUnderThread`, `arriveAfterReset`); either old
    behaviour fails it.
  - **Facing and poses:** the pull frames of [#343](https://github.com/jlogicgames/edgard_in_kimeria/issues/343)'s
    second set (D79), drawn through `Player.showPull`: the tug from 0.10 s, the lift from 0.45 s, the land after a
    respawn (0.20 s under the fade-in, 0.25 s after a pit), `NO_PULL` after. The thread is tied to the **left** wrist in
    both facings and the frames are drawn yanked backward by it, so the pull faces **away** from the start: a start on
    the left (a smaller X) turns him to face right, one on the right to face left; the turn happens when the thread
    appears (0.10 s), so the cause of death is seen in his own facing first. The thread starts at
    `Player.pullWrist` (the wrist pixel's centre in world coordinates: tug and lift (17, 44) facing right, (46, 44)
    facing left; land (23, 52) and (24, 52), frame pixels) and ends at the landing frame's left wrist at the room start;
    `SilverThread` maps points to pixels by floor, since they are pixel centres. `SilverThreadTest` checks, in both
    facings, that the first stamp lies on an opaque pixel of the frame actually drawn. A death within 32 px of the start
    sends the thread straight up out of the view, to the healer's end, without a turn.
  - **Sound:** a plucked "tinn" as the thread goes taut (`thread.wav`, `THREAD_VOICE` in `tools/audio/generate_sounds.py`,
    seed 2701, RMS -19.0 dBFS, 0.22 s), a consequence sound after the hit's voice (principle 4).
  - **The first death of a New Game run** opens one healer line on the dialogue screen (D78), `HEALER_FIRST_DEATH`, at the
    black of the death fade (a pit: on the rebuild frame); `Next >` closes it into the fade-in. EN, approved: "Edgard, the
    night swallowed you, so I drew the silver thread, and you rise again at the path's edge. Go on." It takes 2 of the
    text box's 4 lines in all five languages. No reply from Edgard.
  - **Once per run, saved at once:** `Settings.KEY_FIRST_DEATH_TOLD` is written false when a New Game starts and true
    when the line opens (consumed on opening, like the tales), not with the level save, because a death can come after
    Continue and before the next level is completed. Continue reads it; a save without the key (written before this
    change) counts as told; New Game and the end of a run (`SavedProgress.clear`) remove it. Never on a later death,
    Restart Level or a collection return (neither is a death). This is the one persisted narrative flag; it adds no
    checkpoint, healing or persistence mechanic ([STORY.md](STORY.md#why-edgard-returns-after-every-fall--accepted-2026-11-10-228)).
  - The respawn-beam candidate of the effects plan ([#402](https://github.com/jlogicgames/edgard_in_kimeria/issues/402))
    is to be checked against this decision before it lands, as #341 asked; the thread is the respawn effect.
- **Why:** playtest F7 and F9: the thread was told twice and never shown (principle 5); the animation fits inside the
  old retry cost (D3, principle 2) by replacing the camera pan and the appear clip, which said nothing.
- **Allocation (`AllocationBudgetTest.silverThreadBeat`, 3 runs):** the thread beat's draw path through the real
  `Player`, every stage (draw-out, tighten with the glint, pull, landing with the slack thread, pit arrival), with the
  #343 pull frames drawn through `showPull`, **0.6 to 0.7 B/frame** (2026-11-17, 3 runs; 0.0 before #343, when the
  beat drew fixed regions; the hero's own draw path, `heroDrawPathInBothFacingsAndOnTheLadder`, measures the same 0.6, and
  the thread adds no per-frame `new`); a dying hero's update, **0.0 to 0.1 B/frame** once the 40.0 B/frame of the harness's `Proxy` stubs are taken
  off (a boxed frame time and the pause key's argument array; the real backends allocate neither); ceiling 8. The
  game's per-frame additions are field reads and one `Runnable` held in a field (`rebuildUnderBlack`).
- **Changed existing tests (no threshold relaxed):** `BossCombatTest` asserted `Player.State.APPEARING` after a pit
  respawn. That clip no longer plays on a respawn: D81 replaces it with the landing (respawn phase `ARRIVING`, the
  landing pose drawn over the `IDLE` state, `Player.drawsLandingPose`), which keeps the clip's 0.40 s. The test now asserts
  exactly that state, the same 26 frames, then phase `NONE`, no landing pose and `canFight`; it is no looser than the old
  state check (a first rewrite to a bare `!canFight()` was, and the review sent it back). It also called the
  no-argument `rebuildRoom`, now `rebuildRoom(false)` (the pit path).
- **Tests added:** `KimeriaGameDeathTimingTest` (death to control at 60 and 144 Hz, the rebuild at black, the
  once-per-run rule, including that a collection return from the pre-boss healer opens no line and leaves it untold);
  `HealerDialogueTest.theFirstDeathLineTakesTwoOfTheFourLinesInEveryLanguage`; `SilverThreadTest` (where the thread is
  drawn, from the real batch calls); `AllocationBudgetTest.silverThreadBeat`; `tools/test_silver_thread_sprites.py`.
- **Verified (playtest 2, 2026-11-21, web build; [PLAYTEST_2.md](PLAYTEST_2.md)):** the thread pull's look on the web; the testers raised nothing, which the author accepted as the check.
- **Not verified:** the pluck on a real output and the beat on desktop, by the author's eye and ear:
  [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). Native-speaker review of the uk, pl, de
  and be line: [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369).
- **Update (2026-12-04, [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)):** the first-death line now ties the thread: `HEALER_FIRST_DEATH` is three lines in all five languages (two before) and carries the whole image of the thread ('I tied a silver thread about your wrist, Edgard, and I hold the other end. The night swallowed you, so I drew it, and you rise again at the path's edge. Go on.'), because the start tale that explained it (`HEALER_TALE_THREAD`) is gone. The dialogue screen shows no thread until this line is told, and draws it in on this line (D81's order, trigger, timing, once-per-run and saved flag are unchanged). The 'takes 2 of the text box's 4 lines' above is the record of 2026-11-16.

## D82. The fairy helper shows the interaction target instead of the corner brackets (playtest F4, F14, #338, 2026-11-16)

- **Status:** Accepted by the author, 2026-11-16 (Phase A proposal: glow and glints, the text as the third gift, the
  one-time appear twinkle, her look, this number; D81 is left to #341). Built.
- **Story:** the healer gives Edgard a fairy of the wood, one of the little lights the night could not put out, as his
  third gift after the silver thread and the spark of fire ([STORY.md](STORY.md#the-fairy-helper--accepted-2026-11-16-338)).
  She is narrative and feedback only: no attack, no pickup, no collision, no save field.
- **First appearance:** when the forest-0 start tale closes, she arrives at Edgard's shoulder in a one-time 0.4 s
  twinkle (`FairyGuide.arrive`, called by `KimeriaGame` on the tale's CONTINUE). After that, and in every other level,
  on Continue, after death and on Restart Level, she is simply there. The first-death line (D81) closes through the
  same CONTINUE case; the call is guarded to the start tale, so closing that line does not replay the twinkle
  (`KimeriaGameDeathTimingTest.closingTheFirstDeathLineDoesNotReplayTheFairysArrival`, which fails without the guard,
  and `closingTheStartTaleStartsTheFairysArrival`).
- **Idle:** frame centre beside his face, 26 px behind him (14 before the 40 px hero, D168; on the side away from where he faces), 16 px under his box
  top, with a 1.5 px bob over 1.6 s. World Y grows down, so that is level with his face, never above his head where
  the label is anchored. She follows with exponential smoothing (rate 10 /s).
  Where a solid block (a wall) covers that side (the hero at a room's start close to its wall, turned to the room: `forest-1-escalators`
  and `forest-1-traps` put her into theirs), she keeps to his other shoulder (`FairyGuide.Solids`, `FairyClearanceTest`, [#728](https://github.com/jlogicgames/edgard_in_kimeria/issues/728)).
- **Selected target** (`Player.interactionFeedbackTarget()` is non-null: Up held, Down not, a target eligible):
  - **On the frame of selection,** before she moves, an aqua glow is drawn additively behind the target at full
    strength (the target box grown by 6 px, a nine-slice of `fairy-glow.png`). Four fairy-dust glints are drawn on top
    at its corners (grown by 2 px), the diagonal pairs alternating every 0.25 s. They show even when the hero stands
    over the target. Both disappear on the frame the selection ends.
  - **She flies** (rate 14 /s, about 0.3 s over 60 px) to a point beside the target on the side away from the hero,
    with the wand tip 2 px off its upper far corner, and points (three frames, the last held). She does not cover the
    target, and she stays under the context label anchored above it.
- **Passive targets** (in reach and eligible but not selected, and the mechanisms a selected lever drives; were the
  grey brackets): the same glow at 0.3, with no glints and no fairy (`Player.collectPassiveTargets`).
- **D29 and D30 kept:**
  - The eligibility, the nearest-target rule with its ID tie-break, the single target, the label anchor and the look
    suppression are untouched, since she only reads the hero's selection.
  - Down + Action still marks nothing.
  - `DirectionalActionsTest` asserts, at every interaction-target check, that the fairy shows the same target.
- **Hidden** while the hero cannot act (death, respawn, checkpoint, victory walk): she fades out in 0.1 s, and the
  glows go. She comes back at his shoulder without a flight. During a dialogue she is frozen with the level.
- **Draw order:** the glows after the vines and before the platforms and objects (light behind, the objects stay
  crisp); the glints, her light and her frame after the hero.
- **Art** (original, authored grids `art/objects/fairy/{body,glow,glint}.grid`, exported by
  `tools/forest_trap_sprites.py fairy:<name>`):
  - `fairy-body.png`: 14 frames of 16×16 (idle 4, fly 2, point 3, the same three flipped, appear 2), 10 colours.
  - `fairy-glow.png`: 24×24, three aqua rings, used as a nine-slice.
  - `fairy-glint.png`: 2 frames of 5×5.
  - Details: [ART_DIRECTION.md](ART_DIRECTION.md#the-fairy-helper-d82-playtest-f4-f14-338).
- **Contrast (D76), all active tier:**
  - Without light, her ink contour fell to 0.187 on dark tiles. So she is drawn over a 20×20 copy of the glow at
    alpha 0.6 to 0.9 (her own light, the firefly glow); a 16×16 light at 0.6 still failed (0.227).
  - Measured by `check_contrast.py` over a sweep of every map (x every 64 px, y 40 to 328 every 48 px, two sky
    offsets), since she has no placement: frames 0.314 to 0.440, glints over the selected glow 0.336 (big) and
    0.380 (small).
  - Over forest-1's scenery layers ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236), 2026-11-20) her ink
    fell to 0.136 to 0.269 (glints 0.179, 0.215): the play band is near black and her own light lifts it toward the ink.
    Her ink went to `020106` and her top edges are lit in her lantern white `f2fff4` (up only, `RIM_STYLE` in
    `tools/forest_trap_sprites.py`; a full up-left-right rim fell to 0.035 over the moon): frames 0.314 to 0.376, glints
    0.323 and 0.377. Her ink changed (`0b0814` to `020106`) and her top edges are lit; the rest of her palette, her identity, frames and timings are unchanged; no threshold changed.
  - The glow only adds light behind a target and raised every measured target's outline (stone 0.293 to 0.686,
    lever 0.579 to 0.881).
  - The gate now takes about 5.6 s (was about 2.5 s).
- **Allocation:** `AllocationBudgetTest.fairyGuideWithPassiveGlows` (was `passiveInteractionOutlines`, the
  passive-outline scene; its ceiling constant is now `FAIRY_GUIDE_CEILING`, still 8 B/frame) measures the fairy guide
  (update and both render passes): 0.1. `Level.linkedMechanisms` returned a new list per call, every frame a lever was
  selected. It is now `linkedMechanismsInto(trigger, Array)`: `linkedMechanismsOfASelectedLever` measures 0.0 under
  the same ceiling.
- **Removed:** `InteractionHighlight` and its `check_sprite_art.py` permission (`corners`, white quad).
  `test_sprite_art_guard.py` now checks the same "UI geometry versus object art" distinction on the menu panel's
  permission, and that the old permission is gone. No threshold changed.
- **Text:** the fairy words of `HEALER_TALE_FAIRIES`, `HEALER_TALE_LIFT` and `HEALER_TALE_BLESSING` changed, and
  `HEALER_TALE_FAIRY` was added after the fire gift (the start tale has 9 lines; see STORY.md). The rest of those
  lines is [#370](https://github.com/jlogicgames/edgard_in_kimeria/issues/370)'s.
- **Changed existing tests (no threshold relaxed):**
  - `DirectionalActionsTest` gains the fairy assertions and five fairy tests (the instant glow, hiding and the
    twinkle, the call order, following the hero, and the point clip restarting when the target changes where she
    already hovers).
  - `LinkedMechanismTest` uses `linkedMechanismsInto` and checks each mechanism appears once.
  - `HealerDialogueTest` and `CampaignFlowTest` expect 9 start-tale lines: still at most two presses a line, now 18
    presses; the speakers are `HEHHHHHHE`.
  - `test_sprite_art_guard.py`: see "Removed" above.
- **Update ([D87](#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17), #419):** a linked mechanism outside the camera view sends her to the screen edge in its direction to twinkle, and the pulled lever's mechanisms keep a clear glow for 1.5 s after the pull.
- **Not verified:** the look, the read distance and the timing in the running game, desktop, web and touch
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)); the native-speaker quality of the uk, pl, de and be lines ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the fairy's aqua glow is replaced by a softer pixelfx effect; this decision was revised by issue [#544](https://github.com/jlogicgames/edgard_in_kimeria/issues/544) (D124). Approved 2026-11-24 and built (D132): on the dialogue screen she flies from the healer's portrait to Edgard's ([#539](https://github.com/jlogicgames/edgard_in_kimeria/issues/539)).
- **Update (2026-12-04, [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)):** the one-time twinkle now happens when the fairy piece (`HEALER_TALE_FAIRY`, the one-line tale at the start of `forest-0`) closes, in place of the start tale; the twinkle, the idle and the guard against replaying it on the first-death line are unchanged. The order 'thread, spark, fairy' of the story is told as: the fairy first (start of `forest-0`), the spark in `forest-1` (room 9), the thread on the first death.

## D83. The rider-path allocation test is measured as a median of paired windows; the per-frame for-each and stream are gone (#391, 2026-11-17)

- **Problem:** `AllocationBudgetTest.ridingARunningEscalatorCostsNoMoreThanStandingStill` compared two single windows of
  about 870 B/frame each against an 8 B ceiling on the difference, and failed at random: on main (4ac6ed1) 2 of 40
  isolated runs, 18 of 40 with the machine loaded (differences up to 311 B/frame).
- **Cause (two parts):** (1) `Player.update` really allocated: for-each iterators in `selectedMechanism`, `ladderEntry`,
  `checkGameplayOverlaps` and the carry and refill searches, and a stream in `Level.touchesDeadline`. HotSpot's C2 removes
  about 310 B of that at an arbitrary moment (also with escape analysis off), the interpreter and C1 do not, and TeaVM has
  no C2; so the riding window and the standing window could sit in different JIT states. (2) The rest, 536 B/frame, is the
  headless harness's `Gdx.input` and `Gdx.graphics` proxy stubs.
- **Code change:** index loops in `Player` (`selectedMechanism`, `ladderEntry`, `checkGameplayOverlaps`,
  `selectedCarryable`, `fullFireballRefill`) and `Level.touchesDeadline`. Measured at C1 (stable): `Player.update` standing
  872 to 536 B/frame, forest-1 route room 897.8 to 561.9, tree room 897.7 to 561.8. No ceiling was changed.
- **Measurement change:** `AllocationProbe.medianPairedDifference` warms both states up twice, then takes 15 pairs of
  300-frame windows alternately (riding then standing, standing then riding) and the test asserts the **median** of the
  differences. A JIT change lands in one pair; a real difference shows in every pair. The ceiling stays **8 B**
  (`RIDER_PATH_CEILING`).
- **Verified:** 0 of 40 failures isolated and 0 of 40 with 20 busy processes (before 2 and 18); a deliberate 24 B
  allocation in the rider branch gives a median of 24.0 and fails 10 of 10, isolated and loaded. The ordinary median
  difference (no injection) was 0.0 B/frame in all 80 runs (min 0.0, max 0.0, printed to 0.1 B), so the margin under the
  8 B ceiling is the whole 8 B.

## D84. A puzzle never makes the player guess or look stupid (playtest, #418, #419, 2026-11-17)

- **Status:** the one-sentence principle and the two applications (#418, #419) are the author's, 2026-11-17. The four
  rules and the checks below are the agent's reading of that sentence, which the author kept after the play-through of 2026-11-17 (a general confirmation, "everything is clearly visible, everything is done", not an answer point by point). The
  applications are the issues
  [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418) (built, [D86](#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17):
  automated tests, then the author's play-through of 2026-11-17) and
  [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419) (built, see D87).
- **Decision:** the author's words (translated from Russian): "Don't torment the player with guesswork; a puzzle must not
  make the player look stupid." Agent's reading, for room and mechanism design, as four rules:
  1. **Teach before gating.** Every new mechanic, and every new combination of known ones (for example one control that
     drives several mechanisms), is shown first in a safe place, where failing costs nothing, before it stands between the
     player and progress.
  2. **Cause and effect are visible.** The effect of every player action is visible at the moment it happens. If the
     effect lands off screen, the game points at it (the fairy of D82 is the tool, extended by [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419) to off-screen targets).
  3. **A stuck player can see what to try next.** From any reachable state the player can see something they have not
     tried yet: a lever not pulled, a mechanism that reacted, a path that changed. A room that looks impassable while a
     solution exists is a defect of the room, not of the player.
  4. **Difficulty is execution and planning.** Challenge comes from timing, precision, route choice and resource use
     (consistent with D26), never from a hidden rule or an unreadable state.
- **Why:** a puzzle that is solved by trying everything is not a puzzle, and a player who finds the answer by luck learns
  nothing. Worse, a failure the player cannot explain reads as the player's own stupidity (agent's gloss).
- **Relation to earlier rules:** it extends, and does not replace:
  - [D7](#d7-traps-are-deterministic-puzzle-elements): a trap is deterministic and warns before it kills, so its
    telegraph is the trap form of rule 2.
  - [D26](#d26-observe-and-plan-before-committing): observe, plan, then commit; D84 asks that what the player observes
    is enough to plan with.
  - [D31](#d31-forest-uses-linked-route-reconfiguration): a lever's effect is a visible link; D84 requires the link to be
    seen when it fires, whatever the number of links.
  - [D72](#d72-every-room-gives-the-player-something-new): each new element is first met alone, then combined; D84 makes
    the same demand of a new combination of known elements, which D72 counts as a combination but does not require to be
    shown on its own.
  - [D82](#d82-the-fairy-helper-shows-the-interaction-target-instead-of-the-corner-brackets-playtest-f4-f14-338-2026-11-16):
    the fairy points at the selected target; D84 extends that to a linked mechanism that is off screen.
- **How to apply (checks for a room, a mechanism or a review):**
  - List every control that drives more than one mechanism, and every combination of mechanics the room asks for. For each,
    name the earlier safe place where the player met it, or add one.
  - For each player action, name the frame where its effect is seen and whether it is on screen. If not, say how the game
    points at it.
  - From each stuck state the room can reach, name what the player can try next and where they see it.
  - Agent proposal: if the only way to find the answer is to try everything, the room fails this decision, whatever its measured time.
  - A room card records the check; see the kimeria-room-design skill.
- **Case that broke the principle:** the `forest-1-route` room ([D67](#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15)),
  playtest 2026-11-17. The `Route` lever is the only lever in the game that drives two mechanisms (it lowers the ladder and
  stops the lift). Nothing taught that earlier, and after the pull only the ladder visibly reacted, so the room looked
  impassable and the author got stuck, although the lift was the way on.
- **Applications (first two):**
  - [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418): a teaching room for a lever that drives two
    mechanisms, placed in forest-1 between `forest-1-traps` and `forest-1-route` (rule 1). Built as `forest-1-lever`
    ([D86](#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17)).
  - [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419): the fairy guide (D82) flies to the screen edge and
    twinkles toward a linked mechanism that is off screen (rule 2). Built by [D87](#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17).
  - #418 and #419 are built; the author's play-through of 2026-11-17 is recorded in D86 and D87. When one lands, its PR updates this list and the document it changes.
- **Details:** playtest of 2026-11-17 (the forest-1 route room); [GAME_DESIGN.md](GAME_DESIGN.md#intent-and-player-experience),
  [GAME_DESIGN.md](GAME_DESIGN.md#forest-linked-route-reconfiguration).

## D85. forest-1 opens with the first RedMob alone, in a room of its own (#375, 2026-11-17)

- **Status:** Implemented by [#375](https://github.com/jlogicgames/edgard_in_kimeria/issues/375), cards approved by the author
  on 2026-11-17. Automated tests only: nobody has played the new room. Revises D58 ("not split") and D67's room list.
- **Revised by [D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) (#499), done by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (2026-11-19):** a room of its own for the first RedMob is the "met alone" reading D105 drops; `forest-1-mob` now holds a log that stops the mob (the pocket), a falling branch and an exploding stump (ROOMS.md, "Reworked under D105, batch 2").
- **Problem (D72 audit, #351):** `forest-1-traps` introduced four elements (redmob, running-platform, fireball-refill,
  puffball), and the first RedMob was met in the stretch x 256-450 together with the running escalators and the refill. The
  lever-and-torch pair (ids 12, 13) repeated `forest-0-lever` with no role.
- **Decision:** a new room, `forest-1-mob`, is played first. It lies after the tree room on the map (x 3520-4320, 50 tile
  columns appended; map width 220 to 270 tiles) and is first in the `Rooms` list, which sets the play order (`RoomLayout`),
  so no existing object, collision or tile moved. It holds the RedMob id 11 (moved from x 352 to x 3776, y 288, range
  `offNeg`/`offPos` 3 tiles instead of 10) and the FireballRefill id 25 (moved from x 312, y 176 to x 4208, y 288; identity
  kept), with RoomStart (3552, 272) and RoomExit (4256, 272, 32 x 48). The `Player` object moved to the new RoomStart;
  the `Deadline` grew to cover the new room. The lever-and-torch pair is removed. `forest-1` has five rooms.
- **Met alone:** the camera centres on the hero and clamps to the room, so the refill stays off screen while the mob is alive
  and the hero's centre is in its range; `Forest1MobTest` checks that frame by frame on a real walk. In `forest-1-traps` the
  escalators (x 256-464) are now met with no other new element in view; the puffball (x 944) enters the screen after them.
- **Not done, and why:** the trap course was not cut further. Cutting it at the wall would put the new entrance inside the
  tuft's 48 px clearance and would need the tuft moved; the author kept the 12.73 s retry D58 accepted.
- **Measured (scripted hero, real input, `RoomReplayTest`):** `forest-1-mob` 7.43 s required with zero charges (the sword
  takes the mob), 6.97 s to the refill with two charges, three identical attempts each; `forest-1-traps` 12.27 s, the same
  as before (the removed lever and mob cost no time on the scripted route), 12.73 s retry at the log, 14.98 s with the
  longer-warnings assist. Budget 20 s. Map: `forest-1.tmx` SHA-256 `c5acdc5a30bac873735246ccda12cdd5edbcf5ea1dc96a238d9cd0f7058ec9b8`.
- **Test changes, stated plainly:** the tests that build `forest-1` and step into a later room take one more
  `enterNextRoom` (`Forest1TrapsTest`, `Forest1RouteTest`, `Forest1CombatTest`, `TreeClimbTest`,
  `FallingPlatformFloorTest`, `RoomReplayTest`), and `AllocationBudgetTest` room indices shift by one; the room count in
  `RoomTest` and `RoomCardsTest` goes from 4 to 5 for forest-1 (13 to 14 rooms in all). `Forest1TrapsTest` now expects one
  RedMob in the trap course (the first one moved). `RoomReplayTest.secondLevelRefillCanBeCollectedByJumpingWithLiveHazards`
  now walks the new room to the refill and is renamed `secondLevelRefillIsCollectedAfterTheFirstRedMob`. New: `Forest1MobTest`, `RoomReplayTest.forestOneMobRoomRequiredRouteFitsTwentySeconds`,
  `AllocationBudgetTest.forest1MobRoom`. Allocation ceilings, each the highest of 3 isolated runs plus about 10 %:
  `FOREST_1_MOB_CEILING` **620** (561.8, 561.8, 345.8 B/frame); `FOREST_1_CEILING` (the trap course) lowered from 1450 to
  **665** (601.8, 602.3, 290.3 B/frame; the old ceiling was set when the room held the torch, 1,322 B/frame). Both tighten
  the gate. No threshold or tolerance was relaxed.
- **Checked in the running game** (camera, wall tiles, the refill's place by eye) by playtest 2 and the author, 2026-11-24
  ([#422](https://github.com/jlogicgames/edgard_in_kimeria/issues/422)). Not verified: novice playtests (#135).

## D86. forest-1 gets a lever lesson room: one lever, a ladder and a lift in opposite states (#418, 2026-11-17)

- **Status:** Built by [#418](https://github.com/jlogicgames/edgard_in_kimeria/issues/418) as the first application of [D84](#d84-a-puzzle-never-makes-the-player-guess-or-look-stupid-playtest-418-419-2026-11-17).
  Automated tests, then the author's play-through of 2026-11-17 (see the note below); the Chrome agent check and the clean-session review were done before the merge. The split below says which details
  are the author's decision and which are the agent's; the agent's part is which the author kept after the play-through of 2026-11-17 (a general confirmation, "everything is clearly visible, everything is done", not an answer point by point).
- **Author's decision (2026-11-17):** add a short teaching room in `forest-1` between `forest-1-traps` and `forest-1-route`:
  one lever, two mechanisms next to it, both in view at the same time as the lever, a mistake that costs nothing; it
  follows D84 (no guesswork) and D72 (room card first); no hint text (forest-1 shows none, D33); existing objects and art only.
- **Agent's design (details to confirm), as built (docs/ROOMS.md, "forest-1 lever room"; card in ROOM_CARDS.md):**
  - **The room:** `forest-1-lever`, 640 px wide (one camera view: the whole room is on screen wherever the hero stands), the level's room 3 (after the first-RedMob room and the trap course).
    A running vertical lift beside a floating slab that holds the lever; a ladder hanging in the air to the right over a
    112 px ledge that holds the exit. One `Trigger` linked by name (`Lesson`) to the `Ladder` and the `Escalator`, as the route
    room's `Route`: the same combination, the same authored state (ladder raised, lift running), the same pull (ladder down,
    lift stopped; pull again, ladder up, lift running).
  - **Why this teaches the link:** the way on needs both mechanisms in turn (the lift is the only way to the lever, the ladder
    the only way to the exit) and the lever changes both, so the player pulls it with the lift 80 px away (it just carried the
    hero there and now stops) and the ladder 192 px away (it comes down), both inside one view. The other designs weighed:
    a lever on the floor with the lift required running and the ladder required lowered (the pull stops the lift anywhere, so the
    way back depends on when the hero pulled, a timing puzzle in a teaching room); a lift whose stop matters (the same);
    a lever on a ledge with a thick block under it (a soft-lock, found by the sweep, see below).
  - **D84 check (the four rules):** (1) teach before gating: the combination is met here, with nothing at stake, before the
    route room gates progress with it; (2) the effect of the pull is on screen at once (one-screen room, both mechanisms at most 192 px away);
    (3) a stuck player always sees something untried: the lever, the running lift or the hanging ladder (the room has no state without one);
    (4) the difficulty is execution only: boarding a moving lift (the route room's own skill).
  - **A wrong pull costs nothing:** no enemy, hazard, pit, pickup or one-shot object; the lever is a reversible toggle; the floor is unbroken.
  - **D26:** from every reachable state the exit stays reachable with zero charges and no Restart Level. The first geometry
    (a slab solid down to the floor) had a soft-lock that the sweep found: a hero who pulled and dropped left of the slab, with the lift stopped out of
    reach, had no way back to the lever. The floating slab (the floor runs under it) removes it: with the ladder down it reaches the floor, with the ladder raised
    the lift runs and is boarded from the floor. 312 lever-timing, pull-count and drop runs and every floor position in both states reach the exit.
  - **D72 (card first):** the room introduces nothing; it develops `lever` (one lever now drives two mechanisms) and combines
    `ladder + running-platform`, all met before it; role `lesson`. The route room's card now says the combination was first taught here.
  - **Measured:** the required route 8.43 s (scripted hero, real input), inside the 20 s target.
- **Placement (no shift, follows #425's precedent):** the room is authored after the end of the map, x 4320-4960 (the map grows from 270 to 310 tiles, the `Deadline` from 6176 to 6816 px, `nextobjectid` 115), and listed in the `Rooms` list between `forest-1-traps` and `forest-1-route`; the list, not x, sets the play order (mob, traps, lever, route, guard, tree), as D85 (#375) did for `forest-1-mob`. So no existing object, collision, tile or test coordinate moves, and no float-resolution side effect on the measured times. Transitions rely only on what the mob-to-traps transition already relies on: the target room's `RoomStart`, the camera clamped to the room's bounds and the room's end walls (`Forest1LeverLessonTest` pins the hero's start and the camera for traps to lever and lever to route). An earlier version of this branch inserted the room at x 1280 and shifted everything after it 640 px; it was dropped for this. Checked by script against origin/main: the first 270 tile columns and every old object are identical (only the `Deadline` width changed); the new objects use ids 104-114 (D85 took 98-103).
- **Test changes (no tolerance or threshold relaxed):**
  - `Forest1RouteTest`, `Forest1CombatTest`, `TreeClimbTest`: one more room entered and the room-chain assertions name the lever room; no coordinate changed.
  - **No existing room's measured time moved** (route 11.02 s and 18.32 s, mob 7.43 s, guard 6.83 s, 6.15 s and 7.67 s, tree 4.95 s and 6.23 s, trap course 12.27 s); the route test's swing policy is unchanged.
  - `RoomCeilingTest`: the generic wall sweep skips the lever room's right wall (a hero put on the floor there starts inside the 112 px exit ledge); the dedicated test sweeps it from the ledge's top. Forest-1 has six rooms.
  - `RoomTest`, `RoomCardsTest` (16 rooms): the new room in the chain and the cards. `AllocationBudgetTest`: room indices and three lever room scenes (at rest, riding the lift, pulling the lever). Measured in 10 isolated runs (after main's #375, with the mob room first): 513.8 to 564.5 B/frame over the three scenes (pulling the lever the highest, 564.3 to 564.5; an earlier run of the rest scene measured 345.8: JIT state, D83). The ceiling `FOREST_1_LEVER_CEILING` follows D85's rule (highest measured + about 10 %): **620** (564.5 + 10 %), not the route room's 1,130 as in the first version of this branch.
- **Agent check in the running web build (Chrome, 2026-11-17, observed by the orchestrator):** the room renders as one view; the hero rode the lift up, hopped onto the slab, pulled the lever (Up + Action), dropped, climbed the lowered ladder and walked to the exit, and the route room loaded (observed on the first version of the branch, which inserted the room at x 1280 instead of appending it; the room's layout and mechanics are identical); no console errors. **Chrome check of the appended version (2026-11-17, orchestrator):** the room chain `forest-1-mob` to `forest-1-traps` to `forest-1-lever` to `forest-1-route` ran in the web build; each transition put the hero at the next room's RoomStart with the camera inside the room; no console errors. The full lever-room route was played on the first version only; on the appended version the lift boarding was not repeated (tool latency). Observation that matters: while the hero holds Up at the lever, the fairy glows the lever, the ladder **and** the lift (the in-view glow works). At the pull the glow disappears at once; the ladder visibly drops, while the lift just stops with no cue, so the lift's change at the moment of the pull is shown only by its stopping. [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419) covers this: its checklist item "Keep a cue on in-view linked mechanisms briefly after the pull".
- **Author play-through (2026-11-17):** the answer to (0) is no: the author did not notice that the lift stopped, and asked to keep the room as it is for now, so nothing in the room was changed. The questions as they were asked before the play-through: (0) **"did the player notice that the lift stopped?"**; if not, the stopped lift needs a use that does not create a timing puzzle (open for the author, no design proposed here). (a) the lift's stop is visible and reversible but not needed: nothing in the room makes the player wait for it to stop. A design where the stop
  is required was rejected as a timing puzzle in a teaching room; whether the lift's stop should matter is parked by the author ("leave it like this for now", 2026-11-17), not resolved. (b) The route room is not changed: after the pull a player there still has to notice the lift
  stopped; this room only teaches that the lever does both. Whether that is enough was left to the play-through; the author kept the room as it is. (c) No sound or visual cue was added beyond the existing lever picture (D82's fairy marks the selected target only; [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419) extends it).
- **Details:** [ROOMS.md](ROOMS.md#forest-1-lever-room-418-d86), [ROOM_CARDS.md](ROOM_CARDS.md#forest-1-lever), `Forest1LeverLessonTest`.

## D87. The fairy points at a linked mechanism that is off screen, and the pulled lever's mechanisms stay marked (#419, 2026-11-17)

- **Status:** built by [#419](https://github.com/jlogicgames/edgard_in_kimeria/issues/419); the three author decisions below are
  from 2026-11-17, the numbers and the selection rule are the agent's design, which the author kept after the play-through of 2026-11-17 (a general confirmation, "everything is clearly visible, everything is done", not an answer point by point). Automated
  tests, then the author's play-through of 2026-11-17: the author played the whole game on desktop and confirmed that everything is clearly visible.
  Applies [D84](#d84-a-puzzle-never-makes-the-player-guess-or-look-stupid-playtest-418-419-2026-11-17) rule 2 and extends
  [D82](#d82-the-fairy-helper-shows-the-interaction-target-instead-of-the-corner-brackets-playtest-f4-f14-338-2026-11-16).
  No new HUD element ([D7](#d7-traps-are-deterministic-puzzle-elements): still no text hints).
- **Author's decisions (2026-11-17):**
  1. When a lever is selected or has just been pulled and a linked mechanism is outside the camera view, the fairy flies to
     the screen edge in that mechanism's direction and twinkles there (while the lever is selected, and for a short time
     after the pull), then returns to Edgard. No arrows, no text.
  2. The in-view linked mechanisms keep a cue for a short time after the pull, so the change on each of them is marked when it
     happens (the Chrome check showed the glow vanishing at the pull: the ladder dropped, the lift just stopped).
  3. Investigate why the lift's glow was not noticed; record the finding.
- **Design (agent's):**
  - **The marked set.** `Level.activateTrigger` ends by filling `FairyGuide.beginChanged()` with
    `linkedMechanismsInto(trigger)`: the mechanisms the pull drives, for **1.5 s** (`CHANGED_SECONDS`). Any trigger counts,
    so a lever thrown at with a stone marks them too. The set is cleared when the hero cannot act (death, checkpoint).
    1.5 s is the time to see two things: she needs about 0.4 s to fly to an edge (rate 14 /s) and about 0.4 s back, which
    leaves about 1 s of twinkle on the edge, and a lift stopping or a ladder dropping takes under 1 s to read. The
    longer-warnings assist (`TrapWarnings`, x1.5) is a trap-warning aid, not a cue timer, so it is not wired in: the cue is not a
    hazard warning and the player cannot lose by missing it.
  - **In-view marks.** A marked mechanism gets the glow at **0.8** (`CHANGED_ALPHA`; passive stays 0.3, the selected target 1.0)
    for 1.1 s, fading to 0 over the last 0.4 s (`CHANGED_FADE_SECONDS`), with the four glints on its corners. A mechanism that is
    both passive and marked is drawn once, at the stronger value. `FairyGuide.glowAlpha` reports the same number.
  - **Off-screen test.** A mechanism is off screen when its box does not overlap the camera's visible world rect (the supplier
    `KimeriaGame.visibleWorldRect` that `Level` already received for the rain, now also given to the fairy). With no view or an
    empty one (a headless test that passes none) nothing is off screen, so every existing scene behaves as before D87.
  - **Edge point.** `FairyGuide.edgePoint`: the point where the ray from the view centre to the mechanism's centre leaves the view
    inset by **16 px** (`EDGE_MARGIN`; her 16 px frame then sits 8 px inside the edge, clear of the picture border), so the direction on
    screen is the mechanism's true direction, diagonals included. World Y grows downward: a mechanism below the view has the
    larger y and gets a point on the bottom edge. She flies there at the existing target rate (14 /s) and, within 8 px of the point
    (`TWINKLE_RANGE`: the point moves while a lift runs, and her smoothing lags it by a few px), plays the existing twinkle (the two
    "appear" frames looping) with the four glints around her frame. No new art.
  - **Which one (D87 as built, one target).** The nearest to the view centre (ties: smaller x, then y) of the selected lever's mechanisms and the marked ones that
    are off screen; the one she already serves keeps the job while it stays off screen (no flip-flop between near-equal distances).
    **Superseded by the update (#434) below:** with several off screen she now cycles through them; with exactly one the rule is the
    one above, unchanged.
  - **While and after.** She goes to the edge while a lever is selected (Up held at it) and for 1.5 s (see the update below) after a pull, whether or not it
    is still selected. When no mechanism is off screen she behaves exactly as in D82 (points beside the selected target, idles at
    his shoulder). When the cue ends she flies back at the follow rate. The selection itself (`selected()`, the label, eligibility, D29,
    D30) is untouched: only her position and the glows change.
- **Finding 1, the in-view lift glow (decision 3).** The glow code is correct: while the lever is selected, the passive glow at 0.3 is
  drawn behind the in-view mechanisms (`FairyOffscreenTest`, and the Chrome check). Measured with `check_contrast.py`'s functions over
  the six lifts in the shipped maps against the sky and background tiles (the sprite's outline contrast, OKLab, worst of the sky
  offsets): the bare lift 0.365; with the 0.3 glow 0.493; with 0.8, 0.655; with 1.0, 0.666 (the active gate is 0.28). The halo itself
  over the plain background: mean lightness change 0.076 at 0.3, 0.192 at 0.8 and 0.228 at 1.0. So 0.3 is legible by the metric
  and `PASSIVE_ALPHA` is **not changed**; what the author missed was not contrast but attention: a stopping lift gives nothing to
  look at (it looks like a lift that was never moving), and the post-pull mark at 0.8 with glints is the answer.
  Not measured by eye.
- **Finding 2, the lift is off screen from the lever.** In the real route room, with the real camera rule (`Player.roomCameraTarget`),
  a hero at the lever (x 1440) has the view x 1280 to 1920 (the room's left clamp), and the lift (x 1936 to 1968) lies **16 px
  beyond the right edge**: off screen (`FairyOffscreenTest.fromTheLeverTheLiftIsOffScreenAndTheLadderIsInView...`). The camera's
  dead zone moves the focus by under 50 px, which cannot bring it in. The Chrome check of 2026-11-17 that saw the lever, the ladder and
  the lift glow was made in the lever lesson room `forest-1-lever` ([D86](#d86-forest-1-gets-a-lever-lesson-room-one-lever-a-ladder-and-a-lift-in-opposite-states-418-2026-11-17); #418: the lift 80 px from the lever, the whole room one view), not in the
  route room, so it does not contradict this: the in-view glow works, and in the route room, standing at the lever, the lift is off
  screen, which is the case this decision fixes. (In the author's original playtest screenshot of the route room the hero stood
  mid-room, where the lift was in view.) The design covers both cases (in view: the mark; out of view: the edge twinkle).
- **Found while measuring:** `Player.selectedInteraction` made a record every frame any target was selected (24 B/frame; the
  D82 fairy scene never selected one, it only had passive targets). It is now one reused instance
  (`Player.InteractionTarget`, read at once by each caller). The new scene showed 24.6 B/frame before the fix.
- **Allocation:** `AllocationBudgetTest.fairyGuidePointingOffScreenWithAPostPullGlow` (the hero at the route lever with Up held,
  the lift off screen, marks renewed every 60 frames; the fairy's update and both render passes): 0.6 to 2.0 B/frame in 3 isolated
  runs before the merge of D86 and 0.6, 0.6, 0.6 in 3 isolated runs after it (the route room is room 3 now), ceiling `FAIRY_GUIDE_CEILING` 8 B (the shared isolated-scene ceiling of the D82 and #303 fairy scenes, not D85's room rule of highest run plus 10 %, which
  applies to whole rooms; for this scene that rule would give 2.2, and the shared 8 B absorbs the JIT noise of one object per few hundred frames). The existing
  `fairyGuideWithPassiveGlows` measures 0.1 to 0.7. `HeadlessLevelHarness.roomOf` now passes one shared empty view instead of
  `Rectangle::new` (a supplier that makes a rect per call would itself allocate under the fairy). The new helpers are in
  `tools/check_allocations.py` `HOT_METHODS`.
- **Room changes.** `Level.activateRoom` (next room, retry, collection return and the dev `reloadAt`) calls the new `FairyGuide.reset()`: the marks,
  the selection and the off-screen cue go and she comes back to his shoulder without a flight. Found in review: without it she flew toward the old
  room's lift for 1.5 s after a pull and a room change.
- **Tests (new, `FairyOffscreenTest`, 21):** the edge point for right, left, above, below, both corners, direction kept and inside the
  inset, and an inside point unchanged (Y down); on the real route room: the lift off and the ladder in view from the lever, the
  selected cue (twinkle at the right edge), the post-pull cue and its 1.5 s end with the return to his shoulder, the 0.8 glow and
  its fade, Up held through the pull, every mechanism in view (unchanged D82 behaviour plus the mark), no view, a real pull of a trigger that drives nothing,
  nearest and sticky choice among two, above and below, the selection and position identical with and without the cue, a room change and a room
  reset dropping the marks, and a thrown stone hitting a lever (`throwHitsLever`) marking its mechanisms. No existing test changed and no threshold
  moved; `./gradlew test` 1,013 tests, 1 skipped (as before), 0 failures.
- **Not verified:** the look and timing in the running game on desktop, web and touch (the glints around her, the 1.5 s, the 16 px
  top edge point, where she can sit under the HUD row (the coin and artifact icons top left, the fireball stock top right, y 10 to 42), which is
  drawn over her: cosmetic; the touch controls sit in the portrait strip or side bars and never overlap the picture). The author's play-through of 2026-11-17 (desktop) confirmed that the cues are clearly visible; for
  the shared visual checks, [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

- **Update (#434, 2026-11-17): several off-screen mechanisms are shown in turn.**
  - **Author's decision (2026-11-17, #434):** when several linked mechanisms are off screen, the fairy shows each of them, cycling,
    not only the nearest. She stays at the edge for as long as Up is held at the lever (as built) and for the post-pull window.
    Everything below is the agent's design, which the author kept after the play-through of 2026-11-17 (a general confirmation, "everything is clearly visible, everything is done", not an answer point by point); that keeps the cycle order, the 0.8 s dwell and the post-pull window as built.
  - **Order.** The cycle starts at the nearest off-screen mechanism to the view centre (the D87 rule, so one target and the first of
    several are chosen as before), then goes **clockwise round the view centre**: the next target is the one with the smallest
    `atan2(dy, dx)` (Y down, so an increasing angle is clockwise on screen) greater than the last one's, ties by smaller x then y; after
    the last it wraps to the smallest. Why not by distance: a distance order jumps between the near and far edge points of the
    screen and back (zig-zag); every edge point lies on the view's border on the ray toward its mechanism, so angle order is the order
    of the points along the border and each flight is to the neighbouring point, except the one wrap. The key is the target's place when it was
    chosen (frozen, so a lift swinging past another target's angle during its dwell does not make the next hop skip that target), its angle
    taken round the view centre at the hop (so a moving camera does not make it stale); it is kept after a target leaves the view, so the
    cycle goes on after its place. When the current target is no longer in the selected lever's or the cue's set (another lever, Up released,
    the cue ended) the key is dropped and a new cycle starts at the nearest.
  - **Dwell.** 0.8 s of twinkle (`DWELL_SECONDS` = two loops of the 0.4 s appear/twinkle clip), counted from her arrival within 8 px
    of the point (flight time is not part of it), then she flies to the next at the usual rate 14 (about 0.2 to 0.4 s). A hop ends
    after 2 s at the latest (`HOP_MAX_SECONDS`) so a point she cannot reach (a fast-moving lift) never holds the cycle. 0.8 s is
    long enough to read as "here" and short enough that three targets fit in a few seconds; it is not tested on a player.
  - **No flicker.** The set is read again only at a hop. A target that comes into view (or is removed) ends its dwell at once and gets
    the in-view mark instead; one that leaves the view joins at the next hop, not in the middle of a dwell. With one off-screen
    target nothing hops: it keeps the job while it stays off screen and its dwell timer just restarts, so her position, mode and
    twinkle clip are those of D87 (pinned step by step, `aSingleOffScreenTargetFliesTheD87PathAndNeverLeavesItsTwinkle`).
    With none, nothing changed.
  - **The post-pull window with several (agent's proposal, for the author).** 1.5 s cannot show three targets (about 1 s each).
    The in-view marks keep 1.5 s (the glow is about the change itself), but the fairy's cue now has its own window,
    `max(1.5 s, n x (0.8 s dwell + 0.4 s flight))` with n the number of marked mechanisms off screen at the first frame after the
    pull (`FairyGuide.sizeCue`; two: 2.4 s, three: 3.6 s). For one it is 1.5 s as before. While Up is held at the lever she cycles
    without a limit. The author kept these windows after the play-through of 2026-11-17 (general confirmation, not a separate answer).
  - **Room change** (`reset()`) drops the cycle, its key and the cue copy, so the next cue starts at the nearest.
  - **Tests.** `FairyOffscreenTest` +13 (now 34): three targets (nearest first, clockwise, wrap, 0.8 s of twinkle at each, the last one
    inside its window), the flight between two edge points (goal = `edgePoint`, FLY then TWINKLE), the held-lever cycle (ladder, lift,
    ladder, ... over 12 s), a target coming into view mid-dwell, a target leaving the view joining only at a hop, the window for three
    and for one, the single target step for step (twinkling on every frame once arrived), a room change, a set across the +-pi seam, targets on one ray (ties by x), Up released mid-cycle (the next hold starts at the nearest), a new pull mid-cycle (current target kept and dropped), and a moving target passing a static one's angle. The scenarios are built in the tests (the shipped maps have no room
    with two off-screen mechanisms for one lever; the route room's lift and ladder, plus its fireball refill as a third marked
    entity). The old "nearest and sticky" test still passes: it holds within the first dwell. No threshold moved.
  - **Allocation.** `AllocationBudgetTest.fairyGuideCyclingBetweenTwoOffScreenTargets` (the route lever held, view far left, ladder and
    lift both off screen, at least 10 hops in the 1,200 measured frames; update and both render passes): 0.0, 0.0, 0.0 B/frame in
    3 isolated runs; `fairyGuidePostPullCueCyclingBetweenTwoOffScreenTargets` (nothing selected, the pull renewed every 150 frames, so `sizeCue` and the `cue` scan run) 0.6, 0.0, 0.0; ceiling `FAIRY_GUIDE_CEILING` 8 B (the shared isolated fairy-scene ceiling, as D87 argues). The ordering is a
    scan per hop over the two fixed arrays, with no sort and no new object. New helpers are in `tools/check_allocations.py` `HOT_METHODS`.
  - **Not verified:** the look on web and touch and the 0.4 s feel (the author's desktop play-through of 2026-11-17 found everything clearly visible and kept the numbers as built), and that a player reads the
    sequence as "each of these". No shipped room has two off-screen mechanisms for one lever, so only a test map shows it. Tracked by
    [#434](https://github.com/jlogicgames/edgard_in_kimeria/issues/434) (Chrome check; the author's play-through of 2026-11-17 is recorded above).

## D88. The trip-line deadfall: a touch trap whose trigger is drawn on the floor (#363, 2026-11-17)

- **Status:** built by [#363](https://github.com/jlogicgames/edgard_in_kimeria/issues/363). The card, the art and the
  placement were approved by the author on 2026-11-17; the room was played and the two sounds auditioned by the author on 2026-11-17, approved.
- **Revised by [D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) (#499), done by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (2026-11-19):** the deadfall as its room's only object is the "met alone" reading D105 drops; `forest-1-deadfall` moved the trap 64 px left and added a falling stone and a RedMob; its pocket is on the vine ([D107](#d107-the-first-meeting-clearance-counts-what-can-kill-a-crumble-support-over-a-floor-is-not-a-lethal-neighbour-500-499)).
- **Decision:** a new VISIBLE trap of the touch family (D47), `Deadfall` (card: TRAPS.md, "Trip-line deadfall"). A log is
  hauled up on the far side of a bough and lashed there; a pale trip vine lies across the floor in front of it. The vine is
  the only trigger (the hero's body box, from either side; no stone or fireball), so the answer is in the hero's own feet:
  jump the vine and nothing fires, or trip it, stop and let the log go by. The trip starts the shared D7 warning
  (`TrapWarnings.DEFAULT_WARNING_SECONDS`, 0.8 / 1.2 s), then one eased 0.5 s swing on two parallel 56 px ropes from +80
  to -78 degrees, where the ropes meet a snag on the near side; the log kills only while it swings and is at body height
  only 0.16-0.34 s into it. Afterwards the log eases in under the snag over 0.25 s (no jump at the catch) and hangs there above head height, and the vine lies cut: harmless until the
  room is rebuilt (retry, Restart Level, re-entry), so no state is carried across a visit.
- **Why this geometry:** the log swings at the hero, not with him, so a walker who trips the vine and keeps going is hit
  with either warning length (the assist does not turn the trap into a free pass), while the vine lies 104-120 px before the
  knots (a hero who trips it has his centre 125 px before them, about 70 px short of the swing band) so that stopping is a generous answer (measured: safe up to 0.68 s after the trip with either warning).
- **Placement (D72):** a new one-screen room, `forest-1-deadfall`, second in forest-1's play order, introduces the
  `deadfall` element alone (registry row in ROOM_CARDS.md). No existing room could take it: the mob room, the trap course
  and forest-canopy are at the two-introduction cap, the forest-0 lesson rooms hold their one trap (D48), the lever and
  tree rooms are built to have no death, and in the route, guard and walls rooms it would not be met alone.
- **Consequence (D75):** the creak at the trip is the warning's sound, the knock and six bark chips at the snag are the
  consequence (SOUND_DIRECTION.md, "Trip-line deadfall").
- **Checks:** `DeadfallTrap.problem` at load for every room, mirrored in `tools/check_tiled_links.py`; the contrast gate
  measures the bough, the tied log and the vine where they are drawn (worst 0.464, 0.410, 0.323); `DeadfallTrapTest`;
  `AllocationBudgetTest.deadfallTripAndSwing` (0.0 B/frame) and `forest1DeadfallRoom`.

## D89. The creeping bramble: a clocked thorn arm across a lane, taught at a ladder exit (#364, 2026-11-17)

- **Status:** card, art, sound plan and the new room `forest-1-bramble` approved by the author on 2026-11-17
  ([#364](https://github.com/jlogicgames/edgard_in_kimeria/issues/364), trap N3 of the #348 proposals). The trap, its art,
  its sounds, its load checks, its tests and its room `forest-1-bramble` (fifth in forest-1's play order, after the lever
  lesson) are built. Played and auditioned by the author on 2026-11-17, approved.
- **The trap** (Tiled type `Bramble`, class `entity/objects/Bramble`, card in [TRAPS.md](TRAPS.md)): VISIBLE, rhythm family
  (the D46 rules: a deterministic clock `(elapsed + phase) mod period`, advanced only in `Level.update`, reset by every room
  rebuild, lethal by one overlap test with the hero's body box). One cycle: rest, the shared warning
  (`TrapWarnings.DEFAULT_WARNING_SECONDS`, 0.8 s / 1.2 s), grow 0.25 s, hold `hold` s (default 1.0, 0.6-1.5), retract 0.5 s.
  Default `period` 4.0 s: rest 1.45 s (1.05 s with the assist), and rest plus warning, when the lane is open, 2.25 s either
  way. Load rule: at least 0.8 s of rest with the assisted warning, `period >= 2.75 + hold`.
- **Geometry (world Y grows downward).** The object box is the full grown reach (width 48-96 px) by 24 px (the sprite); its
  bottom edge is the floor line. The lethal band runs from `floor - 18` to `floor - 2`: every hero standing on that floor
  (body `floor - 22` to `floor`) overlaps it, a body above its top does not. Along the lane it covers the first 12 px from the
  root face in every phase (the clump, drawn at rest: the danger is always shown), and from the root face to the tip while the
  arm grows, holds and retracts; the tip moves linearly, about 208 px/s out and 104 px/s back, so the hero (100 px/s) cannot
  outrun the grow: the warning means leave now or wait.
- **Placement rule** (`Bramble.placementProblem` with `Level.requireSafeSetting`, run by `Level.validateBramble` for every bramble of
  every room when the level loads, as the deadfall, the branch, the fungi and the explosives are; mirrored in
  `tools/check_tiled_links.py`, which reads its numbers from `Bramble.java` and `TrapWarnings.java`):
  `root` is `left` or `right` and names the side whose edge must lie against a solid face (a collision that is not a one-way
  platform) over the whole band; the floor (or a shelf top) at the box's bottom must run under the tip end and 16 px beyond it
  (faces and floors may be split into several collisions and may be off by up to 0.5 px: their spans are merged with
  `FLOOR_TOLERANCE`, DeadfallTrap's rule),
  so the hero can stand clear of the grown arm; the D46 rule that the lethal part never covers the entrance, the `RoomExit`
  or a `Checkpoint` (`Level.requireSafeSetting`, at full reach); the properties are `root`, `period`, `phase`, `hold` only.
- **The ladder exit recipe (found while building).** The clump is lethal at every moment and reaches 12 px from the root
  face, so a ladder whose top the bramble guards must stand at least one tile off that face: the ladder is at x 592-608 of
  the room, the 16 px beside it open down to the floor, and the root face is the wall at x 624. With the ladder against the
  wall the hero on its top is inside the clump and no exit exists (the first fixture showed it; a pillar tried in the gap
  was not needed and made the wall sweep of `RoomCeilingTest` stand the hero inside it, so it was removed). A static ladder
  (no lever, `dropDistance` 0) stands where it is authored and carries the hero up.
- **Measured** (`BrambleTest` on `core/src/test/resources/tiles/bramble-test.tmx`): a hero who waits on the ladder with the
  head under the band and climbs out when the retract ends reaches the exit from every start offset (0.05 s steps over the
  period); a blind climb-out after a fixed wait survives 37 of 80 offsets, the longest safe run 1.85 s; waiting on the ladder
  is safe for two whole cycles; the warning lasts the shared warning in play with and without the assist; the cues fire once
  per cycle. `AllocationBudgetTest.brambleCycles`: 0.0 to 0.7 B/frame (ceiling 8).
- **Art:** `trap-bramble` 16x24 x 6 (`rest`, `rustle1`, `rustle2`, `cane1`, `cane2`, `tip`; grid
  `art/objects/forest-traps/bramble.grid`): the tuft's magenta cane and bone tips, a shape no scenery has. A `root=right`
  bramble is drawn mirrored (`Batch.draw` with scale x -1; `check_contrast.py` measures the mirrored clump at the root end).
  The arm is drawn as alternating cane segments behind a tip at the current extent; the mock-up's straight cane with paired
  thorns read as a centipede and was redrawn wavy with irregular hooked thorns before approval.
- **Sound:** `bramble_rustle` (dry snaps over a whispered bed, 0.36 s, RMS -27 dBFS) at the warning start and
  `bramble_lash` (a rising "shk", 0.16 s, RMS -21 dBFS) at the grow start, generated by `tools/audio/generate_sounds.py`
  (seeds 6401, 6402); heard only while the bramble's box overlaps the camera's visible world rect (`Level.brambleInView`), so an off-screen
  clock does not tick, and the warning is heard from the entrance of its one-screen room (`Forest1BrambleTest`).
  Auditioned by the author on 2026-11-17, approved.
- **The room** (`forest-1-bramble`, x 5600-6240 of `forest-1.tmx`, card in ROOM_CARDS.md): the floor under a shelf, a static
  ladder at the shelf's right end one tile off the right wall, the bramble rooted in that wall over the ladder top, the exit on
  the shelf's left end. No existing room could take the first meeting (the route
  room's only climb-top lane ends at its exit, the lever and tree rooms have no death by design, the guard room would combine
  it at once, the rest are at the introduction cap). Measured (`Forest1BrambleTest`): mastered 10.73 s (the same with the
  assist), 9.42 to 12.80 s over every start offset, a blind climb from a fresh start caught at 6.70 s; the room scene in
  `AllocationBudgetTest` 536.1 to 536.3 B/frame (the deadfall room 536.0 in the same runs). Contrast (`check_contrast.py`, all six frames at the root end): rest 0.419, worst frame 0.414 (`cane1`, `cane2`).
- **Not decided or not verified:** nothing open: the look in motion, the sounds and the room were played and auditioned by the author on 2026-11-17, approved.

## D90. The hanging hive: a rhythm trap whose stingers fall as a band (#365, 2026-11-17)

- **Status:** card, art, sound plan and placement approved by the author on 2026-11-17 (through the orchestrating session);
  built by [#365](https://github.com/jlogicgames/edgard_in_kimeria/issues/365) with its teaching room `forest-1-hive`
  (appended to `forest-1.tmx` after #363 and #364, played after `forest-1-guard`). The author played the room and auditioned
  its sounds on 2026-11-17, approved.
- **What it is.** A VISIBLE ([D71](#d71-traps-are-visible-before-they-fire-2026-11-16)) rhythm trap (family of
  [D46](#d46-rhythmic-traps-spore-puffball-swinging-thorn-vine-and-the-rotten-log-skin)): a paper wasp hive hanging from a
  bough (Tiled type `HangingHive`, a 24×32 object whose top edge is the bough's top), specks drifting at its mouth. Card:
  [TRAPS.md, "Hanging hive"](TRAPS.md#hanging-hive-hanginghive).
- **Rhythm.** The puffball's clock: `(elapsed + phase) mod period`, calm, then the shared warning
  (`TrapWarnings.DEFAULT_WARNING_SECONDS`, 0.8 s, 1.2 s with the assist, taken from the calm), then the release for the last
  `curtain` seconds of the period (default period 4.0 s, curtain 1.0 s). The release begins at the same point of every
  cycle, so the assist never shortens the pass window, only the calm before the shake.
- **The lethal part is a falling band, not a column switched on.** Stingers leave the mouth (object top + 26) for `curtain`
  seconds and fall at 240 px/s to the first solid under it (any Collisions block but quicksand; a ladder is not solid), so the
  band runs from `mouth + 240 max(0, s - curtain)` to `mouth + 240 s`, cut at the solid, 8 px wide (the drawn stinger tile).
  Every height is lethal for exactly `curtain` seconds, later the lower it is. Chosen over an instant column because the
  stingers are seen to fall (the consequence of the shake, D75), and because a climber or a walker can read where the danger
  is now. A release that would have begun before the room started counts from the room's start, so nothing is in the air when
  the hero arrives. The hive's body never hurts.
- **Counter.** Free: pass in the calm. Optional, never required ([D26](#d26-observe-plan-before-committing)): knock the hive
  down by hitting its 20×19 body box (x + 2, y + 7, above the mouth) with a thrown stone (free, D39: the stone stops and drops)
  or a fireball (one charge, spent). A standing throw rises only about 10 px, so from the floor it is a **jump-throw**
  (measured: the stone leaves the hand at y 226 to 270 depending on the moment of the jump, and a hive whose body is at y 239
  to 258 is hit from 27 of 45 tested distances, body right edge 192 to 296). The knocked hive falls (gravity 900 px/s²,
  harmless), lies split on the solid, the bough is left bare and the specks scatter; no stinger leaves after the hit, those
  already falling finish their fall (they are visible).
- **Load checks** (`HangingHive.fromMap` and `Level.hiveFor`, at load, for every room; mirrored in `tools/check_tiled_links.py`): only `period`, `phase`,
  `curtain` (finite numbers; any other key fails); the 24×32 size; a solid under the mouth in its room at least 32 px down;
  `period >= curtain + depth / 240 + 1.2 + 0.8` (0.8 s of calm at the lowest point with the longest warning); no
  `Actionable`, `Escalator` or `FallingPlatform` in the band; the band never over the entrance body, the exit or a checkpoint
  (D46's rule).
- **Measured** (`HangingHiveTest`, `hive-test.tmx`): the band's first lethal frame at depth d is `3 + d / 240` s into a 4 s cycle
  and lasts 1.0 s (two depths, within two frames); a walker who waits outside the band while it is in the air or about to be
  passes at every 0.05 s offset, with and without the assist; one who ignores it dies at some offsets. On a 112 px ladder under a
  hive with a 198 px band and a 4.5 s period, the window from the last stinger leaving the foot to the next head reaching a
  hero standing on the ledge is 2.94 s; a climber who starts right after a curtain (cycle time under 1.2 s) passes at every
  offset with and without the assist, and one who starts as the release begins is killed. Speck pool peak below its 24.
- **Art and sound.** `trap-hive` 24×32 × 7 and `trap-stingers` 8×16 × 2, authored grids; the stingers are a sprite because they
  are the lethal object, the specks are particles (`KIND_GRIT`). Outline where they are drawn in `forest-1-hive`: hive frames
  0.450 at worst, falling 0.438, fallen 0.343 (drawn on the floor line, over the floor tiles), stingers 0.346 (active tier, D76). A first stinger draft with a darker bone tip measured 0.208
  on the mid-blue sky; ink tips are what make them read. Sounds `hive_buzz` (warning), `stinger_rain` (release), `hive_fall`
  (knock-down), generated ([SOUND_DIRECTION.md](SOUND_DIRECTION.md#hanging-hive-365-seeds-6501-6504-d90); seeds 6501-6504, since 3701 is the deadfall creak).
- **The room** (`forest-1-hive`, card in [ROOM_CARDS.md](ROOM_CARDS.md#forest-1-hive), `Forest1HiveTest`): the floor hive
  first, alone over open floor with the stone by the entrance, then a hive over the static ladder up to the exit ledge
  (period 4.5 s, phase 2). Mastered route 7.12 s from a fresh start, 6.85 to 12.22 s over start offsets of 0 to 9 s with and
  without the assist; a hero who never waits dies in all 45 tested offsets, 3.1 to 7.5 s in (12 at the floor hive, 33 at the
  ladder). In the room the stone's jump-throw knocks the floor hive down from 28 of 28 throw points, a fireball near the top of
  a jump from 10 of 13 timings; the ladder hive is out of reach of both, so its answer is timing alone.
- **Review patterns of #363 and #364, applied:** every hive of every room is built and checked when the level loads
  (`Level.hiveFor`), not only when its room spawns; the hive's sounds play only while its frame or band is in the camera
  view (`Level.hiveInView`), so an off-screen hive never buzzes; sizes and the floor search use a 0.5 px tolerance;
  `check_tiled_links.py` reads the hive's numbers from `HangingHive.java` (`java_constant`); `check_contrast.py` gates every
  frame where the game draws it (`hive_parts`: the hive's frames, the falling and fallen hive, the stinger tile down the band).
- **Allocation:** `AllocationBudgetTest.hangingHivesCycleAndOneIsKnockedDown` 0.1 to 0.9 B/frame in 3 isolated runs and 0.0 to 0.1 in 2 full-suite runs, ceiling 8 B
  (the shared isolated-scene ceiling); the room scene `forest1HiveRoom` 536.7 B/frame in 3 isolated runs and 536.0 in the full
  check, ceiling 590 (highest run + about 10 %), the same as the deadfall and bramble rooms. The band is drawn a row at a time from 32 cached one-row regions, so both of its ends clip
  exactly without a region per frame.

## D91. The ember fissure: a clocked fire jet from a floor crack, taught in forest-2 (#366, 2026-11-17)

- **Status:** card, art, sound plan and placement approved by the author on 2026-11-17 (through the orchestrating session);
  built by [#366](https://github.com/jlogicgames/edgard_in_kimeria/issues/366) with its teaching room `forest-fissure` in
  `forest-2.tmx`, added after the night colour of D92 reached every forest map (#461).
- **What it is.** A VISIBLE ([D71](#d71-traps-are-visible-before-they-fire-2026-11-16)) rhythm trap (family of
  [D46](#d46-rhythmic-traps-spore-puffball-swinging-thorn-vine-and-the-rotten-log-skin)): a crust of ash on the floor line
  with a glowing slit (Tiled type `EmberFissure`, a 16×12 object whose top is 4 px above the floor line). Card:
  [TRAPS.md, "Ember fissure"](TRAPS.md#ember-fissure-emberfissure). A vertical danger rising from the floor, the one
  direction no earlier trap covers; its ember palette is the stump's, and it echoes the healer's gift of fire (#340).
- **Rhythm.** The hive's clock: `(elapsed + phase) mod period`, calm, then the shared warning
  (`TrapWarnings.DEFAULT_WARNING_SECONDS`, 0.8 s, 1.2 s with the assist, taken from the calm), then the jet for the last
  `jet` seconds (default period 3.5 s, jet 1.0 s: rise 0.1 s, hold, sink 0.2 s). The jet starts at the same point of every
  cycle, so the assist shortens the calm and never the open window. **Timing rule:** `period >= jet + 1.2 + 0.8`, the
  assisted warning plus at least 0.8 s of calm (the bramble's minimum, D89). A cycle whose warning would have begun before
  the room started stays calm: every jet is announced in full.
- **Lethal part.** A column 8 px wide (the drawn width of the jet) from the floor line up to the jet's top, default 96 px,
  so it cannot be jumped (the jump reaches about 58 px). Embers pass through one-way platforms; a solid block above cuts
  the column. Lethal exactly where drawn. No ammunition answer, by design: the counter is reading the rhythm (D26 holds:
  nothing is spent).
- **Consequence (D93).** Every jet, hit or miss: the column itself, `ember_jet`, seven sparks falling from the upper column
  as it sinks, and the sooted `spent` frame for 0.4 s. Warning sound `fissure_rumble`. Both heard only while the fissure or
  its column is in the camera view (D89, D90).
- **Art.** Original native pixel art, `trap-fissure` 16×12 × 6 and `trap-ember-jet` 8×16 × 4. Drawn for the night of D92:
  the outline is led by the pale ash rim against the sky and the ink crack against the floor, not by ink against the sky,
  which no longer separates over `2c3f66`. The contrast gate at the two placed fissures over `2c3f66`: fissure 0.377, jet
  tile 0.349, tip 0.398 at worst (floor 0.28), so neither sheet takes the moon rim (`RIM_SHEETS`). Over the day blues the
  jet measured 0.091 (the dry run before #461), which is why the room waited for the night.
- **Placement (D72).** A new room `forest-fissure` in forest-2 (x 3008-3648, appended at the map's end, which grows from
  188 to 228 tiles; listed after `forest-walls`, so it is played before `forest-canopy`; forest-1 already holds nine rooms,
  forest-2 had three before the boss): one screen, a fissure on open floor met alone, then a second, half a period out of
  step, under a one-way branch on the step to the exit ledge. Card: [ROOM_CARDS.md, `forest-fissure`](ROOM_CARDS.md#forest-fissure).
  Every forest-2 room after it moved one index on (canopy 3, boss 4); the tests that walk the level were updated to match,
  none of their thresholds changed.
- **Measured.** `EmberFissureTest`: a walker who goes when a jet ends passes at every 0.05 s offset, with and without the
  assist; a blind walker dies at 23 of 71 offsets; the branch climb passes at every offset (3.75 to 6.73 s after the
  start delay). In the shipped room (`ForestFissureTest`, `RoomReplayTest`): the mastered route 8.08 s from the entrance
  (three identical attempts and every collection return), 5.18 to 8.63 s over start offsets of 0 to 3.5 s (0.05 s steps)
  with and without the assist; a careless walker dies at the floor fissure at 23 of 71 offsets, at most 3.5 s after
  entering. Allocation: `AllocationBudgetTest.emberFissuresCycle` 1.1 B/frame when it runs alone in a fresh JVM (about
  1.3 KB once over the 1200 measured frames: first use and JIT), 0.3 after the same code is warm, 0.0 in the full check; the
  trap's own cost is `emberFissuresCostNothingOverAnEmptyFrame`, the median of 15 paired windows of the four fissures minus an
  empty frame, 0.0 B/frame in 3 isolated runs (the empty frame alone 0.0). Ceiling 8 B for both, unchanged; the room
  scene `forest2FissureRoom` 536.8 B/frame in 3 isolated runs and 328.0 to 472.0 in 3 full-suite runs, ceiling 590 (the hive room's).
- **Verified in play:** the author played every room, `forest-fissure` included, and heard `fissure_rumble` and `ember_jet`
  in play on 2026-11-18 ([#463](https://github.com/jlogicgames/edgard_in_kimeria/issues/463)). No novice playtest (#135).
- **Later (#327, 2026-11-18):** a beetle guards the exit ledge and the `RoomExit` moved 16 px right (x 3600); the route
  times above are from before it. Current numbers: [ROOMS.md, forest-2 fissure room](ROOMS.md#forest-2-fissure-room-366-d91).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the ember fissure leaves the forest for a new forest-natural clocked trap with the same beat timing, and returns later as a Swamp geyser. **Done by [D129](#d129-the-lance-root-replaces-the-forests-ember-fissure-562-2026-11-22) ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562)):** `forest-fissure` places the lance root; the clock, the column and the rules above stand; the fissure's code, art and sounds stay for the Swamp.

## D92. The world is drawn over a flat per-level background; the forest rain and sky are gone (#430, 2026-11-17)

- **Status.** Built in three changes of [#430](https://github.com/jlogicgames/edgard_in_kimeria/issues/430), approved by the
  author on 2026-11-17: (1) the removal, the map property and the gate switch (PR 455); (2) the moon rim tool, every flag
  off (PR 456); (3) **the night**: every forest map's `background` is `2c3f66`, with the moon rim, the decor night
  palettes and the honey fungus breath (`FungusTrap.GLOW_MIN` 0.55 to 0.80, a change to D63) in the same change, because
  the gate cannot pass on night with day sprites, nor on day with rimmed ones. Swamp weather: part 2 of #430, parked.
- **Night sky (update, [D108](#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236),
  [#451](https://github.com/jlogicgames/edgard_in_kimeria/issues/451)).** Open levels show a night sky (the castle shows night
  through its windows; author, 2026-11-17). The flat night is no longer all there is behind the forest: its maps draw the
  sky, the stars, a screen-fixed moon and drifting clouds as scenery layers, with the forest layers in front (PR 508; the
  fractional cloud drift: PR 510). `2c3f66` stays as the clear colour, the fallback and the horizon. The contrast gate now
  composites every sprite over the real layers (the flat colour, the scenery layers at the steady cameras and 8 cloud drift
  phases, the play layer), which supersedes the one flat sample per placement described below, and it passes.
- **Moon rim (rule).** On the night background the near-black ink contour
  of D71/D76 no longer separates a sprite from the sky (below about OKLab L 0.40; over `2c3f66` 31 active sprites fall
  under 0.28). An active sprite whose outline does not reach the active floor on its level's background carries the moon
  rim:
  - its outermost contour pixels darker than OKLab L 0.50 that face **up, left or right** (a transparent 4-neighbour on
    that side, or the frame's edge) are `c4cfe8`; contour pixels facing **down** keep their ink, so the underside still
    reads on the ground. No pixel is added or moved: the silhouette and the hitbox are unchanged;
  - it is applied by the exporter, never painted pixel by pixel: `tools/moon_rim.py` (`rim(image, cell)`), switched on
    per sheet by `RIM_SHEETS` in `tools/forest_trap_sprites.py` and `tools/hero_sprites.py`, and by its CLI for sheets
    with no grid source (`python3 tools/moon_rim.py SHEET.png --cell W H`). It is idempotent, so a rim softened by hand
    in the grid (where it reads like a sticker) survives a re-export; the gate keeps the softening honest;
  - it is used only where the gate needs it: on every sprite it lowers the Bat pickup to 0.266 against its own halo;
  - it costs one palette entry. The hero grid had all 15 opaque colours in use; the author chose to merge the hair
    highlight `h` `4a3a4e` (100 px over every frame) into the hair `H` `241a26` (2026-11-17, option B of two; the other
    merged the belt brown into the boots, 867 px). `hero_sprites.indexed` refuses a 16th colour. The brick wall's
    generated master also had 15; `export_object_sprites.rim_objects` quantizes it to 14 first (its closest pair merges);
  - a trap's at-rest cue drawn in ink on a lit edge is never repainted: grid chars in `forest_trap_sprites.RIM_KEEP`
    (the falling platform's crack, #362, its own char `c` in the same ink; `SpriteSheetContractsTest` checks it);
  - companions, same change: decor keeps its own-hue contour and is tinted toward the level's background until its body
    is at most 0.20; a glowing sprite's dimmest brightness keeps its rim over the floor (the honey fungi:
    `GLOW_MIN` 0.80);
  - the inherited sheets get the rim through the CLI as an interim, every frame (cell in brackets): `enemy/Bat.png`
    (16×16, `--pad`: its last row is 8 px), `enemy/Mobs.png`, `enemy/yellow_mob.png` (48×32), `objects/GreyOff.png`
    and `objects/GreyOn.png` (32×8; since 2026-11-21 drawn in `art/objects/escalator.grid` and rimmed by
    `export_object_sprites.export_escalators`, #236), and the author's `enemy/Boss.png` (48×32). They have no source to re-export from, so
    the rim is in the shipped PNG; the redraws of [#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)
    follow this rule instead;
  - where it is on: the hero (all three sheets); the traps `bomb`, `bramble`, `branch`, `deadfall`, `deadfall-bough`,
    `falling-platform`, `false-honey-fungus` (so the honey pair stays alike), `hive`, `honey-fungus`, `log`, `perch`,
    `puffball`, `root`, `rotten-perch`, `stone-lip`, `stump`, `thorn-root`, `thorn-tuft`
    (`forest_trap_sprites.RIM_SHEETS`); the objects `ladder`, `stone`, `fireball`, `wall-gate` (`wall-brick` until 2026-11-21), `platform`
    (`export_object_sprites.RIM_OBJECTS`; since #236 also the lever and the bat and mushroom pickups, D112); the inherited sheets
    above. Off where the gate passes without it (the coin, the torch, the stingers, the deadfall vine, the fairy);
  - Tests: `tools/test_moon_rim.py` (lit sides rimmed, underside kept, light edges and the silhouette untouched, frames
    in a strip independent, idempotent, mirror-symmetric, the CLI, the thorn tuft on a plain `2c3f66` patch 0.226 to
    0.411 against the 0.28 floor, a flagged sheet rimmed with one more colour, the hero's palette with the rim slot and a
    16th colour refused, kept pixels, the falling platform's crack kept in ink, the CLI's `--pad`).
- **Measured over `2c3f66` (`check_contrast.py`, 2026-11-17): 0 errors** (37 before the change, the crown of #421
  included). Active worst: the Mushroom pickup 0.290, the Bat pickup and the false honey fungus 0.299, the hero 0.311
  (forest-2 x 64, against the light rubble wall), the floor lever of #413 0.306 (no rim needed); the Bat enemy 0.057 to 0.473, the RedMob 0.123 to
  0.467, the thorn tuft 0.189 to 0.383. Decor (outline / body max): bush 0.106 / 0.151, look-alike 0.106 / 0.157,
  trunk 0.095 / 0.160, hanging vine 0.130 / 0.173, crown 0.111 / 0.180. The tile scenery report falls to 0.116 to 0.130,
  under the decor ceiling. `TouchControlArtTest` passes against `2c3f66`.
- **Why.** The forest-1 rain (`RainDrop`, one `WorldObject` per drop, a mutable static wind) and sky (`SkyBackground`,
  `sky.png`) were Dart-port leftovers chosen by level name in `Level`. The gate measured every sprite of all three maps
  over `sky.png`, but forest-0 and forest-2 never drew it: they showed the clear colour `87ceeb`. Over `87ceeb` the gate
  fails 10 checks (bush, look-alike, trunk and vine too loud; the coin 0.185 and the hive's stingers 0.262 below the active
  floor). For two of the three maps it had measured a background the player never saw.
- **Decision.** Each map sets the colour behind the world in its map property `background`, a Tiled colour (`#AARRGGBB` with
  alpha `ff`, or `#RRGGBB`). `Level` reads it once at load (`Level.parseBackground`; a malformed or translucent value fails
  the load) and `KimeriaGame` clears to it at both clear sites (the direct pass and the post-processed scene buffer, which
  had its own copy of the old literal). Before a level loads, and on a map without the property (test maps), the default is
  `Level.DEFAULT_BACKGROUND` `4a92b8`, `sky.png`'s own blue without its clouds. In PR 455 the three forest maps set `4a92b8`
  explicitly. forest-1 loses its clouds and rain; forest-0 and forest-2 move from the pale `87ceeb` to the same blue.
- **Gate.** `tools/check_contrast.py` composites every sprite over its map's `background` colour plus the tile layer, one
  sample per placement (no sky offsets), and fails a shipped map without the property (`map_background`;
  `test_check_contrast.BackgroundTest`). The run takes 2.6 s instead of about 8 s. Measured on 2026-11-17: 0 errors; every
  active worst value equals the old sky's (worst YellowMob 0.284), because clouds were never an active sprite's worst case;
  two decor sprites got quieter (hanging vine 0.156 to 0.059, trunk 0.174 to 0.121). The silver thread's worst moved from
  0.340 to **0.335** (forest-2, `forest-walls`): the old composite pasted the 360 px sky strip into 368 px maps, so the bottom
  8 rows were transparent and measured as black. `TouchControlArtTest` and `tools/touch_control_sprites.py` use
  `4a92b8` in place of `87ceeb`.
- **Allocation (measured, unchanged ceilings).** Three isolated runs of `AllocationBudgetTest` on `origin/main` and three
  after the removal, same machine, B/frame: forest-1 trap course 328.1 to 544.3 before, 328.0 to 544.3 after; mob room
  320.0 to 488.0 / 346.1 to 536.0; deadfall 320.0 to 536.0 / 320.0 to 536.0; lever 440.0 to 488.0 / 352.0 to 536.0;
  bramble 320.0 to 536.0 / 320.0 to 536.0; route 320.0 to 536.0 / 320.0 to 536.0; guard 232.7 to 544.7 / 232.7 to 544.4;
  hive 224.0 to 536.0 / 224.0 to 536.7; tree 320.0 to 488.0 / 352.0 to 536.0; tree ride 250.8 to 563.4 / 346.8 to 562.8.
  The rain and sky cost nothing measurable: the 536 B/frame runs are the harness and level code (D83), so the earlier
  comments that called the sky and rain dominant were wrong and are corrected. No ceiling changed.
- **Tests changed.** The `replay-forest-1` file aliases in `BossCombatTest`, `DirectionalActionsTest`,
  `FallingPlatformFloorTest`, `Forest1TrapsTest` and `RoomReplayTest` are gone (forest-1 loads as shipped);
  `RhythmTrapsTest` now loads forest-1 like the other maps; `CampaignFlowTest` loads forest-1 instead of completing it
  unloaded; `FallingTrapsTest` no longer stubs GL. `HeadlessLevelHarness` keeps its GL stub with its real reason: rendering
  builds the shared `SoftDot` and `Shaders.whiteQuad` textures. New: `LevelBackgroundTest` (parsing; a sign such as
  `#-4a92b` is rejected digit by digit) and `ShippedBackgroundTest` (every shipped map sets `background`, even if the Python
  gate is skipped). No threshold changed.
- **Update 2026-11-26 (author): the moon rim rule is final over the forest layers.** The parallax card no longer asks for a re-measurement of
  the rim in rooms with high play; what `check_contrast.py` does and does not measure over the layers is recorded in ART_DIRECTION.md,
  "Forest look and parallax layers", section 4. `RIM_SHEETS` is unchanged.

## D93. Principle 4 measured: a hazard's own act is seen and heard, hit or miss (#388, 2026-11-17)

- **Status:** Accepted by the author, 2026-11-17 (through the orchestrating session), from the audit of [#388](https://github.com/jlogicgames/edgard_in_kimeria/issues/388). Refines
  principle 4 of [D75](#d75-one-style-system-the-design-language-card-first-rules-land-complete-386-2026-11-16); the
  falling stone ([D73](#d73-falling-stone-impact-feedback-347-2026-11-16)) stays the model.
- **Decision:**
  - **Before:** a visible [D7](#d7-traps-are-deterministic-puzzle-elements) telegraph whose length comes from
    `TrapWarnings` (the assist ×1.5); a continuous motion is its own warning
    ([D46](#d46-rhythmic-traps-spore-puffball-swinging-thorn-vine-and-the-rotten-log-skin), the thorn vine). A warning
    sound is welcome but not required.
  - **After:** when a hazard acts (fires, falls, bursts, strikes) it shows a visible result (frames or particles) and
    plays a generated sound **whether or not it hits**. The shared death beat (`hit`, ×0.2 slow motion, the thread,
    [D81](#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16))
    is the hero's consequence and does not count as the hazard's.
  - Screen shake stays optional, through `ScreenShake` only (and its Assist option,
    [D62](#d62-screen-shake-a-manager-an-assist-option-and-the-lever-wall-shake-239-step-1)), for heavy impacts.
  - A clocked hazard is heard only while it is in the camera view (D89, D90).
  - Look-alikes share their sound: a sound never tells which of a D63 pair kills.
- **Audit (measured from the code, not in the running game):** complete for the falling stone, the deadfall, the bramble,
  the hive, the thorn root and tuft ([#446](https://github.com/jlogicgames/edgard_in_kimeria/issues/446): `thorn_spring`, accepted by the author 2026-11-28, [#520](https://github.com/jlogicgames/edgard_in_kimeria/issues/520)), the exploding stump and root and the bomb; none needed for the thorn vine (D46) and for a pit's warning (static
  geometry, D3). Gaps, one issue each: the falling branch's landing [#443](https://github.com/jlogicgames/edgard_in_kimeria/issues/443) (delivered: `branch_impact`, [D155](#d155-the-falling-branch-lands-with-chips-leaves-dust-and-a-rustle-and-no-shake-443-2026-11-28)); the falling platform and its log and
  branch skins [#444](https://github.com/jlogicgames/edgard_in_kimeria/issues/444) (delivered: `platform_crack` and splinters; accepted by the author 2026-11-28, [#682](https://github.com/jlogicgames/edgard_in_kimeria/issues/682)); the puffball and the honey fungi [#445](https://github.com/jlogicgames/edgard_in_kimeria/issues/445) (delivered: `spore_puff`, and `puffball_burst` for the puffball since D125; accepted by the author 2026-11-28, [#520](https://github.com/jlogicgames/edgard_in_kimeria/issues/520)); the thorn root and tuft [#446](https://github.com/jlogicgames/edgard_in_kimeria/issues/446) (done); the RedMob's and
  the boss's strikes [#447](https://github.com/jlogicgames/edgard_in_kimeria/issues/447) (delivered: `whip_crack`, `boss_sweep` and `boss_sweep_counter` play once per strike, hit or miss; accepted by the author 2026-11-28, [#520](https://github.com/jlogicgames/edgard_in_kimeria/issues/520)); whether blasts shake [#448](https://github.com/jlogicgames/edgard_in_kimeria/issues/448) (decided: [D156](#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)). Enemy warnings (the wind-ups under the assist,
  [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170); the notice beats, D173) are delivered.
  The table: STYLE_SYSTEM.md, "Known gaps"; the trap cards' "Art and sound" rows in TRAPS.md.
- **Gate:** `TrapCatalogTest.everyTrapCardStatesTheConsequenceOfItsAct` (`:core:test`): the card of every catalogue trap
  holds exactly one `Consequence (D93):` statement, and it is one of three forms: sound names in backticks, each a file in
  `assets/audio` listed in `Assets.SOUND_EFFECTS`; `none yet (#NNN)`; or `intentionally none (Dxx)`. Its rules are shown to
  fire by `aConsequenceIsASoundAnIssueOrADecision` and `aCardWithoutAValidConsequenceFails`. Whether the code plays that
  sound at the act is each trap's own test (`DeadfallTrapTest`, `BrambleTest`, `HangingHiveTest`, `FallingTrapsTest`);
  enemies and the boss have no cards, so their strikes ([#447](https://github.com/jlogicgames/edgard_in_kimeria/issues/447))
  are checked in review and in their combat tests.
- **Why:** the death beat already tells the player that they died; what a survivor needs is to see and hear what the
  hazard just did, and a miss teaches as much as a hit. Only the stone and the three traps of wave 5 did that.
- **Not verified:** the new and missing sounds on a real output and the look in the running game
  ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

## D95. The sun on the Kimeria arms lights up on the ending page (#416, 2026-11-17)

- **Status:** Accepted by the author, 2026-11-17 (through the orchestrating session), from the phase A frames and
  mock-ups of [#416](https://github.com/jlogicgames/edgard_in_kimeria/issues/416) (part of #350, playtest F12). The
  opening keeps no arms: the author chose not to show the dark arms there.
- **Before:** the ending was text only, although it says Edgard brought light back to the world.
- **Decision:**
  - The ending page draws the Kimeria arms ([ART_DIRECTION.md, "Kingdom arms"](ART_DIRECTION.md#kingdom-arms-350-playtest-f12))
    at 3x (72x108), centred, top at 40 (`IntroPages.TEXT_TOP`). The ending's text starts 20 px under them, at 168
    (`IntroScreen.ENDING_TEXT_TOP`); the page bottom stays 304 (`IntroPages.PAGE_BOTTOM`), so the ending has 136 px of text.
  - The arms are dark (the sun put out) while the page appears. The sun lights as the paragraph that brings the light
    back starts to fade in: the last paragraph before the closing line (THE END), in every language. The steps are
    ember, glow, kindle (0.12 s each) and a flare (0.24 s), then the lit arms hold: 0.6 s in all.
  - D77 holds unchanged: with instant text, and after a press while the page appears, the arms are lit at once (the
    final state). The animation never delays a press; Escape fades the arms out with the frame they had.
  - **Amended 2026-11-21 ([#573](https://github.com/jlogicgames/edgard_in_kimeria/issues/573), author's playtest): the sun
    first, the text after.** The text no longer fades in while the sun lights ("otherwise you just skip past the
    animation"). Before: the sun lit in 0.6 s as the light paragraph started to fade in, 1.6 s after the page began. Now,
    from the start of the ending page: the shield stays dark 0.5 s, the sun lights in 1.0 s (ember 0.2, glow 0.2, kindle
    0.2, flare 0.4; slowed from 0.6 s so it can be seen), a beat of 0.25 s, and only then does the first paragraph start to
    fade in (1.75 s in all; `IntroScreen.TEXT_START_AT`); the paragraph stagger and fade are unchanged. The input rule:
    **the first press during the sun completes it at once (the lit end state, no text yet) and the text then reveals as
    usual; the next press shows the whole page (D77) and a third turns it.** A press never skips the sun unseen, and none
    is delayed beyond the existing 0.6 s lock (re-armed after the completing press, so a held button cannot run on).
    Instant text still shows the lit arms and the whole page at once. The opening (no arms) is unchanged. Escape and the
    skip hint (D118) are untouched. The timing numbers still need the author's sign-off (#573 stays open until then).
  - The art is one strip, `art/ui/arms/arms.grid` exported by `tools/arms_sprites.py` to `assets/images/ui/kimeria-arms.png`
    (six 24x36 frames, 10 colours, binary alpha). Frame `lit` is `art/heraldry/kimeria-arms.png` pixel for pixel, and
    only the sun changes between frames (`tools/test_arms_sprites.py`). `ui/KimeriaArms` cuts the regions once and is
    shared with the main menu (#415).
- **Measured:** with the real body font, the ending ends at 244 of 304 in all five languages today; the healer's ending
  of [#372](https://github.com/jlogicgames/edgard_in_kimeria/issues/372) ends at 237 in EN and at 253 with a German
  written long on purpose (337 characters). `IntroPagesTest` keeps the ending one page under the arms. The ending's
  frame loop allocates 0.0 to 0.1 B/frame (`AllocationBudgetTest.endingArms`, 3 runs, instant text off and on).
- **Gate:** `IntroPagesTest` (one page and the text top; the ending's structure in all five catalogs and in #372's
  text: one closing line in capitals, the same paragraphs as English, and the light paragraph is the first to speak of
  light or the sun), `IntroScreenTest` (the frame sequence, instant text, a press, Escape), `KimeriaArmsTest` (the
  caller's batch colour survives), `AllocationBudgetTest.endingArms`, and `check_sprite_art.py` for the strip.

## D96. The first coin is met in the tree room and the Bat ingredient in the wall room (#417, 2026-11-17)

- **Why.** After the D72 split of `forest-entry` (#376) it still introduced four elements (yellowmob, quicksand, coin,
  ingredient). No `forest-2` room could take the coin (the canopy is at the cap, the wall room had one free slot), and
  `forest-0` and `forest-1` held no pickup at all.
- **Decision (author, 2026-11-17).** The Bat ingredient (`forest-2` id 94) moves from the entry ledge (448, 240) to the top
  of the second wall in `forest-walls` (map y 224; the SpawnPoints layer is drawn 16 px up, so the item's bottom edge is wall id 45's top, y 224, pinned by `RoomReplayTest.theBatRestsOnTopOfTheSecondWall`). A first draft used map y 208, which drew the Bat 16 px above the wall; the review caught it. One new
  coin (`forest-1` id 145) stands on the floor of `forest-1-tree` at (3040, 304), off the climb. Entry keeps its three
  coins, now a repeat.
- **Result.** Introductions: `forest-entry` yellowmob, quicksand (2); `forest-walls` wall-jump, ingredient (2);
  `forest-1-tree` branch-climb, coin (2). The entry `Overload reason` is removed; `RoomCardsTest` is green.
- **Healer and saves are unchanged.** Coins are counted per level (`Level.authoredCoins`) and the healer pays from the coins
  collected since the level began (`entryCoins`), so the forest-1 coin is a sighting that feeds no recipe; the healer text
  already says coins from earlier lands do not count. The Bat keeps its id and level name, so the ingredient bookkeeping
  is the same; only the room that owns it changed (a room retry in the entry room no longer restores it).
- **Measured** (`RoomReplayTest`, `TreeClimbTest`): `forest-entry` 6.80 s required, 10.40 s all coins (unchanged: the
  route never detoured for the Bat); `forest-walls` 8.80 s required; collection return entry 6.12 s (was 6.12-6.72 s with
  the Bat), walls 7.32 s (7.3167 s, re-measured after the Bat moved, all three trips; the Bat is taken on the way); the tree room's two climbs are unchanged. No
  threshold was changed.
- **Tests changed.** `TreeClimbTest` no longer forbids a coin: it asserts exactly one, on the floor line and left of the
  first trunk (still no enemy and no lethal trap); `RoomReplayTest` expects the Bat after the walls replay and not after the
  entry replay, and the room-retry test enters the wall room first.

## D97. Zone messages follow one formula: the cue, then what to do (#373, 2026-11-17)

- **Status:** Accepted by the author, 2026-11-17 (through the orchestrating session), from the phase A draft of
  [#373](https://github.com/jlogicgames/edgard_in_kimeria/issues/373) (text audit G17). Refines the plain voice of
  [D74](#d74-text-style-system-two-voices-glossary-and-a-gate-339-2026-11-16) for `HINT_*` zone messages.
- **Before:** the 19 zone messages of `forest-0` used several shapes ("This lever ... and ... again", three wordings of
  "the exit is ahead", trap lines of up to three sentences and 77 EN characters, one that said a fall "just retries").
- **Decision:** every zone message ends with one imperative that says what to do. It may start with one short statement
  of what the player sees and what follows. At most two sentences and 60 EN characters (T3). Fixed forms:
  - Lever: "Use the lever to `<do X>` or `<undo it>`" ("Use" is the action label `INTERACT`).
  - Trap: "`<the cue>` `<what follows>`. `<how to get past>`", naming the cue as TRAPS.md draws it (cracked branch,
    shadow, cracked platform, smoking stump).
  - Exit: "Head for the exit ahead", one wording everywhere (`HINT_LEVER_EXIT` keeps its own first sentence, D34).
  - Present tense; no retry, lives or key words (T4); no tale images; one verb per trap (the stump "explodes").
- **Applied:** 14 of 19 messages rewritten in all five languages; 5 already fit and stay (`HINT_TUTORIAL_WALK`,
  `HINT_LADDER_CLIMB`, `HINT_WALL_PASS`, `HINT_PLATFORM_RIDE`, `HINT_STONE_EXIT`). Keys and maps are unchanged.
- **Measured:** longest EN 59 characters. With the 20 px zone font in 400 px (`LocalizationLayoutTest`), every message is
  one line in en and pl; `HINT_TRAP_PLATFORM` and `HINT_TRAP_STUMP` take two lines in uk, de and be, and `HINT_STONE_STUMP` two in de;
  all others one.
  The five T3 allowlist entries of #373 are removed.
- **Amended by [D139](#d139-the-touch-tutorial-shows-how-to-use-the-stick-and-the-buttons-496-2026-11-24) (2026-11-24):** "no key words" gets one narrow exception, the touch variant of the first room's walk message (`HINT_TUTORIAL_WALK_TOUCH`, 40 EN characters), which names the on-screen stick; every other zone message still names no key, button or control.
- **Gate:** T3 of `tools/check_text_style.py` checks the length and the sentence count. Whether a message ends with an
  imperative and uses the fixed forms is a review rule (TEXT_STYLE §1; a script cannot tell an imperative reliably).
- **Not verified:** native-speaker review of the translations ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369))
  and the look in the running game ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

## D98. Gravity and the jump launch are integrated per second, so the jump is as high at every frame rate (2026-11-17)

- **Status:** Bug fix from the author's web playtest, 2026-11-17: on GitHub Pages in Chrome the hero jumped lower than
  on the macOS desktop build, and the lever ledge of `forest-1-lever` (32 px above the running lift's highest point) could
  not be reached from the lift.
- **Cause (measured):** `GravityBody.applyGravity` added `gravityAcceleration()` (9.8 px/s) to the velocity once per
  *frame*, not per second, and `Player.playerJump` added a launch-frame lift of `velocity.y * dt`. The desktop build is
  capped at 60 fps (`Lwjgl3Launcher`), but a browser runs `requestAnimationFrame` at the display's refresh rate (120 Hz
  on a ProMotion Mac, 144 Hz on many monitors) with uneven frame times, so gravity per second scaled with the frame rate.
  Feet rise of a standing jump in `JumpFrameRateTest`, before the fix: 30 Hz 119.34 px, 60 Hz 59.67 px, 120 Hz 29.83 px,
  144 Hz 24.86 px, an uneven 120 Hz browser pattern 37.51 px, an uneven 60 Hz pattern 65.99 px. At 120 Hz the 32 px
  ledge is out of reach. Every body with `GravityBody` (the hero, `RedMob`, `YellowMob`, `Boss`) fell faster at high frame
  rates for the same reason; one standing on a floor is snapped to it every frame, so it does not drift (all forest RedMobs,
  YellowMobs and the Boss measured 0.00 px/s at 30 to 144 Hz).
- **Decision:** keep one variable physics step per rendered frame (the `Player.update` comment explains why a fixed
  accumulator was dropped) and make that step independent of its length:
  - `GravityBody.REFERENCE_STEP` = 1/60 s, the frame time the movement was tuned at. Gravity is
    `gravityAcceleration() / REFERENCE_STEP` = 588 px/s².
  - The position step is exact for constant acceleration and reproduces the old 60 Hz semi-implicit Euler arc: that arc
    is the continuous one with the velocity raised by `g * REFERENCE_STEP / 2`, so each step moves
    `v1 * dt + g * dt * (REFERENCE_STEP - dt) / 2`, where the second term is zero at 60 Hz. A step that reaches the velocity
    clamp (terminal fall speed) moves at the clamped velocity, as before.
  - The launch frame's own lift is one reference step at launch speed (4.33 px for a ground jump), whatever the frame time.
    A jump taken in the second `tryJump(0f)` call of a frame (a buffered press on landing) keeps no launch lift, as before.
  - Quicksand (`CollideBody.QUICKSAND_SINK_SPEED`, 9.8 px/s): the quicksand branch stops a body without snapping it, so a
    body at rest sinks by one resting gravity step per frame. That was 9.8 px/s at every rate when gravity was per frame;
    the per-second step alone gives `g * (dt + 1/60) / 2` per second: 14.70 px/s at 30 Hz, 7.35 at 120, 6.94 at 144, 8.84
    and 10.75 on the uneven patterns. A resting step in quicksand now moves exactly `QUICKSAND_SINK_SPEED * dt` (the
    correction is zero at 60 Hz). It is the same branch for the hero and every enemy.
  - Coyote time (`Player.COYOTE_SECONDS`, 0.25 s): after walking off a ledge the hero may jump until his fall speed passes
    147 px/s. That was 15 frames, so 0.25 s on desktop and 0.125 s on a 120 Hz browser; it is now 0.25 s at every rate,
    still the 15th frame at 60 Hz.
- **Measured after:** the standing jump rises 59.67 px at all six patterns (spread 0.00 px), the same 59.67 px as before
  the fix at 60 Hz. The jump lasts 0.900 s at 30 and 60 Hz, 0.892 s at 120 Hz, 0.889 s at 144 Hz and 0.896 and 0.895 s on the
  uneven patterns: the same within one frame, because landing is seen on a frame boundary. Quicksand sinks 9.80 px/s at all six
  patterns, for the hero and for a YellowMob. The lift-to-ledge hop of `forest-1-lever`, taken at the top of the lift's run, lands on the ledge at
  every pattern. All room tests, `RoomReplayTest` times and `AllocationBudgetTest` pass unchanged (60 Hz steps).
- **Left as it is, with the reason:** two per-frame rules remain and do not change what the player can reach. The wall
  clamber damps the fall with `velocity.y *= 0.1` per frame, which holds the hero within about 1 to 2 px/s at any rate.
  The one-way platform catch-up margin (`CollisionUtils`, "at rest" below 20 px/s) sees 9.8 px/s after one 60 Hz step and
  19.6 px/s after a 30 Hz step; only frames longer than 34 ms (below 29 fps) exceed it, and then a rider on a descending
  platform may re-snap once.
- **Gate:** `JumpFrameRateTest` pins the apex to 59.67 px at 60 Hz and its spread across 30, 60, 120, 144 Hz and two
  uneven browser patterns to 0.1 px, the air time to 0.9 s at 60 Hz and to it within one frame of the coarser rate at
  every pattern, the quicksand sink speed to 9.8 ± 0.2 px/s for the hero and an enemy, and rides the reported lift to the
  ledge at each pattern.

## D99. Blood comes only from the sword; a fireball hit sprays none (#397, 2026-11-18)

- **Status:** Accepted by the author, 2026-11-18.
- **Decision (author):** a fireball hit on any enemy, the forest boss included, sprays no blood. Blood comes only from a sword hit (D65 for monsters, the boss landed-hit spray for the boss). This replaces the earlier BOSS.md rule that a fireball hit on the boss sprays 32 droplets.
- **The elixir never touches the fireball:** damage stays 2 per landed fireball (BOSS.md), and its look and sound are the same with and without the elixir: no empowered variant, no impact shake.
- **What a boss fireball hit shows:** the 75 ms impact sound, the 250 ms glow over the lost HP slots and the heavy fireball burst (#397), drawn over the boss's hurt flash.
- **Why:** the fire is the healer's gift (D66) and reads as burning, not cutting; blood stays with the blade, so the two weapons feel different.
- **Tests:** a boss fireball hit with and without the elixir removes 2 energy, leaves zero live blood drops and spawns the same burst; a sword hit sprays as before.

## D100. The forest beetle: a kamikaze that hears, commits and bursts; monsters notice in body language and are met in play (#327, #240, #398)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** walking past a committed beetle is a death in most phases without the assist; get clear early, jump, lure or shoot.
- **Status:** Accepted (author, 2026-11-18). *Amended by [D149](#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136): the burst kills in the half ellipse inscribed in the 80×32 box, and the wind-up specks are born on its rim.* *Amended by [D173](#d173-walking-monsters-are-their-own-warning-the-forest-mobs-walk-their-ground-and-notice-the-hero-240-2026-11-30-amends-d58-d100): a monster that only walks or flies its route and never reacts needs no notice and no wind-up.*
- **Decision:**
  - **Body.** One strip of ten 24×16 frames (`crawl1`, `crawl2`, `look`, `wiggle`, `crouch`, `air`, `brace`, `bright`,
    `white`, `dead`), 15 colours with the moon rim; drawn about 14 px tall, half the hero; a dark green-bronze shell, no
    reserved hue. *Recoloured by #236 (2026-11-20): the danger family, a dark crimson `86101f` shell with `ff6b57` eyes; its body
    (D101) a dusky indigo, L 0.176 to 0.242 (`docs/ART_DIRECTION.md`, Forest beetle).* Body hitbox `rect(1, 2, 22, 14)`. **Contact is harmless** (no hurtbox): only the burst kills.
  - **Patrol** 24 px/s inside the authored range (`offNeg`/`offPos`); it never leaves the range, chasing included.
  - **Hearing** 96 px either side, centre to centre, within a 48 px band above its floor line; lost beyond 144 px or after
    1.0 s out of the band.
  - **Notice, in body language** (#240): it stops, raises its head and wiggles its antennae (`look`, `wiggle`, `look`,
    `wiggle`, 0.1 s each), crouches (0.06 s), hops on the spot (`air` drawn 2 px up, 0.1 s; the hitbox stays) and lands
    (0.04 s): 0.5 s, then the chase. Its own call `beetle_notice` (a dry double click) plays at the start. Not scaled by
    the assist: it is information, not the lethal warning (D7).
  - **Chase** 70 px/s (the hero runs 100).
  - **Trigger:** the hero's hitbox touches the body grown 8 px left and right, at body height; a hero above it does not
    trigger it. The trigger is a fixed inner part of the blast box, so it cannot drift from the reach (the purpose of
    D10's melee rule, which does not fit a centred burst).
  - **Commit (the Broforce rule):** once triggered it stops where it is and bursts after
    `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, sampled once: 0.8 s, 1.2 s with the assist. Nothing the hero does
    moves, stops or restarts it; the hero lives by being outside the blast box at the instant. This closes #240's item
    "enemy wind-ups follow the trap assist" for this enemy.
  - **The warning is the body:** a 1 px shake, a blink between its own colours and the `bright` frame that quickens from
    0.2 s to 0.05 s, then `white` for the last 0.12 s; pale specks born on the blast box's edges are drawn in to the body,
    so the reach is shown. Heard: `beetle_windup` (0.8 s) or `beetle_windup_long` (1.2 s).
  - **Burst:** an 80×32 box centred on the body, bottom on its floor line, tested once through
    `player.collidedWithActor(false)` (D47); a white flash, a flat white spray inside the box and grey steam; `beetle_pop`.
    No shake (a small burst; D62, #448). *Amended by [D136](#d136-the-beetles-burst-is-seen-felt-and-heard-559-2026-11-24): the burst now has a halo, embers, a louder sound and a small shake for a near survivor.*
  - **Answers:** a fireball or a thrown stone kills it in any state, the wind-up included (the one save after it
    commits), without a burst: the `dead` frame under a small grey poof, removed at 0.3 s. *Update (D101, 2026-11-18): the
    body stays, on its back; the poof is larger, paler and starts 0.08 s after the hit, so it reads over the fireball's
    ring.* The sword in any state, and a stomp on a beetle that has not triggered, burst it at once with no wind-up; the
    hero is inside the box, so melee kills the hero. A stomp on a triggered beetle bounces the hero off without a kill. No blood (D65 does not apply to it).
  - **Shared pattern for every monster that notices the hero (#240):** the notice is the creature's own body language
    (a stop and a reaction drawn in its frames) and a short call in its own voice; no mark over its head and no shared
    alert sound, which do not belong in a fairy tale. Its length is set per monster, about 0.5 s, not scaled by the assist;
    the lethal wind-up after it takes its length from `TrapWarnings`.
  - **New monsters are met in play:** no monster (the beetle, the spider, the snail, the flying beetle, the wolf) gets a
    teaching room or a hint text; the player learns it by meeting it. Its first room lists it as an introduction on its
    room card (D72), with no zone message about it.
  - **Room rules:** D3/D6 as for every enemy (reset on death; killed or burst stays gone in passed rooms and on revisits;
    one left winding up returns calm at its spawn). Load-time checks: range ±40 px inside the room on gapless floor; no
    blast position covers the entrance body, `RoomExit` or a `Checkpoint`. Placement: no beetle range in front of the
    forest-2 rubble at x 96 to 128.
  - **Effects** on `KimeriaParticleSystem` only (one owner per `Level`); the beetle's strip is the only sprite.
- **Measured from the code (hero) and the concept sheet:** from the trigger the hero needs 21 px (0.21 s) to leave the
  box, 29 px (0.29 s) from contact, leaving at least 0.51 s of the 0.8 s warning (0.91 s with the assist); a jump keeps
  the feet above 32 px for 0.61 s; the bounce off a triggered beetle keeps them above it from 0.08 s to 0.81 s after the
  stomp. Contrast (`tools/check_contrast.py` metrics, frames at the seven RedMob and YellowMob spawns of the three maps):
  outline 0.329 (`look`, `wiggle`) to 0.515 (`white`), active floor 0.28; p90 chroma 0.055; along the floors it falls to
  0.21 only in front of the forest-2 rubble, hence the placement rule.
- **Why:** a bomb on legs puts the explosive family's lesson in motion: read the commit, then get clear. Harmless contact
  and a fixed spot keep every death attributable to the burst the player watched wind up (D5). Melee bursts it because the
  player should learn to keep their distance; the ranged answer costs ammunition or a stone. A creature that shows it has
  noticed you with its own body stays inside the tale; a floating mark does not.
- **Exception, stated:** the instant burst from the sword or a stomp has no D7 wind-up. It is the consequence of the hero's
  own act on a creature known to burst; the first meeting may cost one retry (D2, D3).
- **Verified in play:** the author played `forest-1-guard` and `forest-1-tree` with the placed beetles on 2026-11-18 and
  approved the look, the timing and the sounds ("all good", #327). No novice playtest (#135).
- **Built (#327):** `entity/enemy/Beetle.java` (Tiled type `Beetle` in `SpawnPoints`, `offNeg`/`offPos` as the mobs; the
  load-time checks are `Beetle.problem`, run by `Level` for every room), `effects/BeetleFx.java` (one per `Level`; pools
  108 soft and 296 hard since D101, from measured peaks of 85 and 236; 84 and 240 since #328, from peaks of 67 and 192, once the
  body's crumble and burn moved to the shared `RemainsFx`; the look check of 2026-11-18 made the wind-up specks
  denser, 50 to 150 a second instead of 30 to 90, and brighter), the sheet `assets/images/objects/monster-beetle.png` from
  `art/objects/monster/beetle.grid` (`tools/forest_trap_sprites.py monster:beetle`), the four sounds from
  `tools/audio/generate_sounds.py` (seeds 6801-6806). The wind-up sound is a one-shot like the other warnings: it plays to
  its end even when the beetle is killed during it. Placed by #327 (cards approved by the author 2026-11-18): it is
  introduced in `forest-1-guard` (x 2632, `offNeg` 2, `offPos` 2, past the tunnel) and developed in `forest-1-tree` until #500 made that a reward room and removed it (x 3264,
  `offNeg` 0, `offPos` 6, at the sound tree's foot); see `docs/ROOM_CARDS.md`; the placements are tested in
  `Forest1CombatTest` and `TreeClimbTest`. Tests: `BeetleTest` (the real `Level` on `beetle-test.tmx` and two failing
  fixtures), `BeetleFxTest` (capacity), `AllocationBudgetTest.beetleThroughTheRealLevel` (0.2 B/frame in 3 runs, ceiling
  8; 0.1 with the body of D101).
- **Placed in forest-2 (#327, card approved by the author 2026-11-18):** on the exit ledge of `forest-fissure` (map x 3508,
  y 224, `offNeg` 0, `offPos` 2; blast at most x 3480-3592; the `RoomExit` moved 16 px right to x 3600), tested in
  `ForestFissureTest`: the lure 9.30 s from the entrance, a fireball from the lip 8.60 s, a death in its burst after the
  climb 8.35 s at start offset 0 and 8.75 s at worst after the wait (11.70 s from entering, the wait included). A hero who
  keeps walking clears the blast at every crawl phase, so the room repeats the beetle rather than developing it. Contrast
  at this placement (the `check_contrast.py` rows for forest-2 x 3508, the ten frames over the ledge): outline 0.334 to
  0.519, body at most 0.591, the same as at both forest-1 spawns.

## D101. Monster bodies: a monster killed quietly leaves its body, posed apart from the living, which reacts to the hero and is finished by a weapon (#327, #240, #398)

- **Status:** Accepted (author, 2026-11-18). *Amended by [D119](#d119-a-stone-passes-through-bodies-everyone-sways-bodies-and-bushes-amends-d101): a stone flies through a body, and any moving actor rocks it.*
- **Decision:**
  - **What stays.** A monster that is killed and does not burst or explode leaves its body where it fell. A monster
    that bursts or explodes leaves nothing: the beetle's burst (whether it bursts on its own, under the sword or under a
    stomp, D100) and the flying beetle's blast. Its end is the effect.
  - **The pose tells the body apart (the readability rule).** A body's pose differs from every live frame of its monster,
    so it never reads as a monster at rest: the beetle lies on its back, legs up. Every future body follows this rule. A
    recoloured live frame is not a body. The pose is the guarantee, not the palette.
  - **Contrast tier (D76): decor.** A body is harmless scenery in the play plane that reacts to the hero, like the bush
    (D64), so it belongs to the decor tier. It shows the kill in the monster's own active `dead` frame, then cross-fades
    into the same frame in an ink-free, muted palette (the beetle: hold 0.3 s, fade 0.6 s). The active frame cannot stay,
    because it fits neither tier as a lasting sprite: the beetle's `dead` frame measures outline 0.217 to 0.379 along the
    floors of the three maps (over the decor ceiling of 0.20, under the active floor of 0.28 at its worst) and has ink
    pixels down to OKLab L 0.146. The decor variant measures outline 0.083 to 0.156, body 0.104 to 0.178 and p90 chroma
    0.018, with no ink. It is the same pixels, recoloured by the grid pipeline, and is not a new drawing.
  - **Harmless, in nobody's way.** A body has no hurtbox. It blocks neither the hero nor monsters nor projectiles, and it
    counts as defeated (D6), so the combat loops never treat it as an enemy.
  - **It reacts to the hero passing.** When the hero's body enters the body's box grown 6 px either side, the body takes
    a push the way the hero moves and rocks on its back. This is a damped swing of the same frame about the bottom of the
    shell: the beetle's first peak is 10°, at about 2.5 swings a second, and it comes to rest about 1.4 s after a push.
    Each new arrival pushes it again. The rocking is reactive, not an idle animation (D76).
  - **Weapons finish it.**
    - **The sword, a thrown stone or a stomp** crumble it: it is gone at once, brown and shell chips fall to the floor
      under a little dust, and `remains_crumble` plays. A stomp gives the hero the normal stomp bounce.
    - **A fireball or a thrown torch** burns it: it darkens for 0.3 s inside flames in the fireball's own ramp under
      one warm glow, ends in a dark wisp, and `remains_burn` plays.
    - **No weapon is spent or stopped by a body.** The fireball and the stone fly on, and the sword's swing still
      reaches a live monster behind it. A body never shields a monster and never costs ammunition. This holds for
      every body.
  - **Room rules (D3, D6).** A body is not saved room state. A death or a room reset rebuilds the room as authored, so
    the monster is back alive and its body is gone. A body lasts until the hero leaves the room. A monster killed in a
    passed room stays gone on revisits, and so does its body.
  - **No cap per room.** A room has at most one body per killed monster. The bodies are the monsters' own objects, and
    the particle pools are sized from measured worst cases.
  - **Sound.** The rocking is silent: it plays on every pass and would nag. `remains_crumble` (a dry crunch) and
    `remains_burn` (a flaring hiss with crackles) are shared by every monster's body.
- **Applies to:**
  - **Beetle (#327): yes, built.** A fireball or a stone kills it quietly and leaves the body. The sword and a stomp
    burst it (D100) and leave nothing.
  - **Spider (#328): yes, built (D102).** Its body lies on its back with its eight legs curled up, and rocks like the beetle's.
  - **Snail (#329): yes, built ([D106](#d106-the-forest-snail-it-looks-ahead-holds-a-line-and-spits-a-slow-gob-cross-its-ground-in-the-reload-329-240-398)).** Its empty shell stays, rolled onto its back with its mouth open upward, and rocks like the others.
  - **Mosquito swarm (#645): no ([D151](#d151-the-forest-mosquito-swarm-it-flies-like-the-bat-the-sword-only-scatters-it-and-a-stomp-kills-the-hero-645-240)).** Its mosquitoes drop and fade within 0.8 s; nothing stays.
  - **Flying beetle (#330): partly, built ([D145](#d145-the-forest-flying-beetle-it-hovers-hears-draws-its-dive-and-bursts-on-the-spot-where-the-hero-stood-330-240-398)).** Its own blast leaves nothing. Killed in the air by a fireball or a stone, it falls
    and its body lies on the floor below. Over a pit it falls out and leaves nothing.
  - **Wolf (#331): yes, with its own reaction ([D115](#d115-the-forest-wolf-it-sees-far-outruns-the-hero-and-lunges-along-a-line-jump-it-then-strike-331-240-398)).** A large body does not rock. It twitches (a 1 px shudder of the same
    frame) when the hero passes. It crumbles and burns like the others.
  - **Bat (existing): yes, built ([#478](https://github.com/jlogicgames/edgard_in_kimeria/issues/478), see the update below).** It falls when killed. Over a pit it leaves nothing.
  - **RedMob: yes, built; YellowMob: yes, built (author, 2026-11-27, [#478](https://github.com/jlogicgames/edgard_in_kimeria/issues/478)).** Their death clips and the sword's blood (D65) stay;
    the clip's last frame now stays as the body.
  - **Boss: no.** Its defeat is a scripted scene with the healer.
  - **Traps** (stump, root, bomb, hive): **no.** They are not monsters, and their spent states are already authored.
- **Why:** the body is the clearest record of what the hero did. It keeps a quiet kill readable after the hit's flash,
  where the fireball's ring hid the old 0.3 s poof (look check, 2026-11-18). It also turns the room into a small toy that
  answers every weapon, at no cost in danger or puzzle state. A burst leaves nothing because the burst is the death: a
  body there would contradict what the player saw. The pose rather than the colour carries the difference, because a
  colour-only difference is the look-alike problem of F15 in reverse.
- **Built (#327):**
  - **Code.** The interface `entity/enemy/Remains.java` (`isRemains`, `remainsInto`, `crumble`, `burnUp`). The beetle's
    `DEAD` state is the body, plus a `BURN` state. The sword (`Player`), the thrown stone or torch (`Carryable`) and the
    fireball (`Fireball`) test bodies after live enemies and fly on.
  - **Effects.** `BeetleFx.crumble`, `burnGlow`, `burnFlame` and `burnOut`, with the fire colours shared from
    `FireballFx.RAMP`.
  - **Art.** The decor body sheet `assets/images/objects/monster-beetle-body.png`, from
    `art/objects/monster/beetle-body.grid`.
  - **Contrast gate.** `check_contrast.py` measures every body on every floor top of every shipped map (`BODY_SWEEP`),
    since a body has no placement of its own.
  - **Sounds.** Seeds 6807 and 6808.
  - **Gate:** `RemainsTest`. It lists every `Remains` class and fails on an unlisted one. Through the real level it
    checks that the pose differs (the closest live frame differs in 30.5 % of the silhouette, floor 25 %), that the
    body counts as defeated, that it rocks, crumbles and burns, that a reset or a passed room leaves no body, and that a
    burst leaves none.
  - **Tests and budgets.** Behaviour in `BeetleTest`. `BeetleFxTest` sizes the pools at 108 and 296 from peaks of 85 and
    236, including three bodies crumbling and three burning at once. `AllocationBudgetTest.beetleThroughTheRealLevel`
    measured 0.1 B/frame in 3 runs.
  - **The other monsters have followed** (see the updates below).
- **Update (#503, 2026-11-19): a fireball wins the same-frame tie too.** The hero updates after the monsters, and a cast ball used
  to join the object list a frame late, so on the frame a bite (or the snail's gob, D106) became due the ball had not moved, and on
  the next one the monster landed its hit first and the ball met a hero who could no longer fight. Now a ball cast this frame flies
  its first step on that frame (`Level.stepNewFireballs`, straight after the hero's update and before the boss's combat), so it
  kills, burns a gob or lights a trap before the pending hit lands: the sword and the fireball win the tie (and, since #505, a thrown stone: see the next update). Its second
  step is the next frame's, as before. A ball in flight when the hero cannot fight any more goes out like a burn-out, seen and
  heard (`fireballFx().fizzle`, the quiet fizzle sound, D93), no longer silently. The beetle needs no tie: its burst is
  immediate in its own update, before the hero can cast; a ball cast on the burst frame is never spawned (the hero is dead, nothing is
  spent), pinned by `BeetleTest.aCastOnTheBurstFrameSpawnsNoBallAndSpendsNoCharge`. Tests: `SpiderTest.aFireballCastOnTheFrameTheFangsArriveWinsTheSameFrameTie`,
  `SnailTest.aFireballCastOnTheFrameTheGobReachesTheHeroWinsTheTie`, `FireballEffectTest.aBallInFlightWhenTheHeroDiesFizzlesSeenAndHeard`.
- **Update (#505, 2026-11-20): a thrown stone wins the same-frame tie too.** `Carryable.release` only set the stone's velocity, so a
  stone thrown on the frame a bite was due first moved in the next frame's `updateWorld`, after the monster had updated and landed
  the hit. The rule is the fireball's: a throw flies its first step on its release frame. Frame order before: `updateWorld` (the
  monsters; the due bite lands on their next update) then `player.update` (release, velocity only) then the next frame's
  `updateWorld`, where the monster hits first. After: `updateWorld`, `player.update` (release), `Level.stepNewThrows` (the stone's
  first step, straight after `stepNewFireballs`), and the next frame's `updateWorld` is its second step; the stone was already
  updated this frame as held, and `Carryable.firstStepPending` (set by a throw, cleared by any update or restore) lets only a throw
  just released take the extra step, so nothing moves twice in a frame. The first step runs the whole `Carryable.update`: it breaks
  a gob (`Breakable`) before the enemy test, crumbles bodies (D101), kills an enemy, lights a stump and knocks down a hive, as on any
  step. **The tie is real for the spider, and for the snail when it stands above the hero's floor:** the gob flies 7 px above the
  snail's floor (`Snail.GOB_HEIGHT`) and a stone leaves the hero's hands above that band, so on a shared floor the two never meet
  on the release frame whatever the frame order (a stone breaks a gob at range, D106); but with the snail 6 to 16 px up (a one-tile
  ledge is 16) the gob is at the stone's height and, before this change, the hero died with the stone a frame late. Tests:
  `SpiderTest.aStoneThrownOnTheFrameTheFangsArriveWinsTheSameFrameTie`,
  `SnailTest.aStoneThrownOnTheFrameTheGobArrivesFromALedgeWinsTheTie` (lifts 6, 8, 12, 16; fails without `stepNewThrows`),
  `SnailTest.onASharedFloorAStoneThrownWhenTheGobArrivesIsAboveItsBand` (pins the shared-floor geometry),
  `SnailTest.aThrownStoneNeverMovesTwiceInAFrame` (one step of 220 px/s on the release frame, one on the next), and
  `AllocationBudgetTest.stoneThrowWithTheRealKeyPress` (a real pick-up and throw, 3.5 B/frame over the same room with none;
  ceiling 16). A thrown torch takes the same first step, and its flame is updated once that frame by construction (`Carryable.fly` is the flight alone and does not touch the flame; no test observes the flame's clock).
- **Update (#328, 2026-11-19): the second body.** The spider leaves one (D102). The crumble and the burn moved out of `BeetleFx`
  into `effects/RemainsFx.java`, one per `Level`, shared by every body: each monster passes its own chip colours (the beetle's
  `BeetleFx.SHELL_CHIPS`, the spider's `SpiderFx.SPIDER_CHIPS`); pools 57 and 218 from peaks of 45 and 174 (`RemainsFxTest`:
  three bodies crumbled and three burnt, then as many again 0.2 s later). The rocking is `entity/enemy/RemainsSwing.java`, the
  same swing for both. A sword kill leaves the body: the swing that killed a monster skips its body for the rest of that swing
  (`Player`), so the blade does not crumble what it has just killed. `RemainsTest` lists the beetle and the spider; each case
  names how its body reacts to the hero passing. `BODY_SWEEP` in `check_contrast.py` measures both bodies.

- **Update ([#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571), 2026-11-21, [D117](#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21)): the body keeps the live palette.** The "Contrast tier (D76): decor"
  bullet above is superseded: a body is the `dead` frame in the monster's live palette, ink and moon rim, with no recolour,
  tint or halo, and is measured as active. The pose stays the readability rule; the behaviour (harmless, rocks, crumbles, burns) is unchanged.
- **Update ([#478](https://github.com/jlogicgames/edgard_in_kimeria/issues/478), 2026-11-27): the bat, the red mob and the yellow mob.** The author decided that both mobs leave a body.
  - **Code.** `entity/enemy/FallenEnemy.java` is the base of the three: the death clip plays while the monster falls
    (`CollideBody`, gone below the room over a pit), then it lies as a `Remains` with the shared crumble, burn and `RemainsFx`.
    No poof and no cross-fade: the sword's blood (D65) and the death clip already show the kill.
  - **Pose and art.** The bat gains one frame, `dead` in `bat.grid` (cell (4, 4) of `Bat.png`): lying on its side, one wing
    spread flat, eyes shut. A mob's body is its death clip's last frame (`down`); the red mob's moved 1 px down, so it rests
    on the floor line instead of a pixel above it. Closest live frames: bat 84.0 %, red mob and yellow mob 84.5 %.
  - **Reaction.** The bat is small and rocks (`RemainsSwing`); the two mobs are big and twitch like the wolf, 1 px for 0.3 s.
  - **Reach.** A body's box is its drawing, not the standing hitbox: bat 16x6, red mob 26x7, yellow mob 26x9, mirrored with
    the facing. A mob falls with its standing box, so a body near a wall lands as the live mob stood.
  - **A red mob killed mid-whip** drops its attack at once.
  - **Contrast** (`BODY_SWEEP`, active): outline at worst bat 0.538, red mob 0.508, yellow mob 0.487 (floor 0.28). The gate
    measures a body facing right; a one-off check of the mirrored mobs in review gave red 0.518 and yellow 0.474.
  - **Found in review and fixed with this:** a swing that killed two monsters on following frames crumbled the first one's
    body (the hero now remembers every kill of the swing); a flying bat set no velocity, so it moved no body or bush (D119);
    a body no longer reacts before its death clip is over. A bat that starts its fall overlapping a solid leaves it by the
    nearer face (#600), and the contrast gate models that.
  - **Allocation:** `AllocationBudgetTest.inheritedMonsterBodiesThroughTheRealLevel` 0.2 B/frame in 3 runs (ceiling 8).
  - **Tests changed, none loosened.** `RemainsTest` now lists the `Remains` classes from the compiled classes (its regex would miss
    a subclass), reads frames from any row of a sheet, and checks the three bodies' cell, box, floor line, pit fall, stomp and
    the dropped whip. `test_enemy_sprites` no longer exempts the red mob's `down` frame from the floor line, and `Bat.png`
    has one more read cell. The test harness's empty sprite regions remember their sheet and cell. `RoomReplayTest`'s bot
    waits only for a live bat: a body left beside it held the `forest-entry` collection route for ever. Every pinned room
    time is unchanged (that route: 12.70 s of 30).

## D102. The forest spider: it hears, notices, and pounces at where the hero stood; make it miss, then strike (#328, #240, #398)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** rushing the spider needs an earlier press in `forest-1-spider`, and walking on along the `forest-1-route` slab is bitten.
*Amended by [D169](#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168) (2026-11-30): the sword wins a same-frame tie only with a blade that is already out.*

- **Amended by
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)
  (built, [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)):** the bite wind-up
  went from 0.5 s to 0.25 s, 0.5 s with the assist.
- **Status:** Accepted (author, 2026-11-19: the card, the eight recommendations, the art with eight legs and the five sounds).
- **Placement revised by [D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) (#499), done by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (2026-11-19):** the three spider rooms were reworked with the snail (D106): `forest-1-spider` grew to 1120 px and meets the spider, then the snail, then a falling stone and a thorn tuft; `forest-1-climb` adds a stone and a snail on the block top; `forest-1-route` a snail under the slab (D105, "Reworked under #500"). The spider's rules are unchanged.
- **Decision:**
  - **Body.** One strip of nine 32×16 frames (`crawl1`, `crawl2`, `rise`, `tap`, `crouch`, `leap`, `bite`, `recover`,
    `dead`), 12 colours, 13 with the moon rim; drawn about 13 px tall; a plum-black abdomen with an ochre chevron, eight tan
    legs with high knees, all rooted on the cephalothorax (four near, four far); no reserved hue. *Recoloured by #236 (2026-11-20):
    the danger family, a dark crimson `86101f` body, `ff6b57` eyes, dusty-rose legs; its body (D101) a dark dried umber, L 0.143 to 0.253.* Body hitbox
    `rect(2, 3, 20, 13)`. **Contact is harmless** (no hurtbox): only the fangs kill, during the leap and the bite.
  - **Patrol:** it skitters (48 px/s for 0.3 s, still for 0.3 s) inside its authored range (`offNeg`/`offPos`) and never
    leaves the range on foot. *Amended by #497 (see "Leap past the range end" below): its leap may leave the range by up to its reach.*
  - **Hearing:** 112 px either side, centre to centre, within a 40 px band above its floor line; lost beyond 160 px or
    after 1.0 s out of the band. *Amended by [D103](#d103-the-forest-spider-climbs-and-drops-a-route-of-floors-walls-and-a-silk-thread-two-strikes-one-tell-483-328):
    a 144 px circle around the body's centre, in its room, blocked by nothing; lost after 1.0 s beyond 192 px.*
  - **Notice, in body language (D100's shared pattern):** it freezes and rises on its legs, drums the ground twice with a
    raised foreleg and settles (`rise` 0.1 s, then `tap`, `rise`, `tap`, `rise`, `crawl1` 0.08 s each): 0.5 s, not scaled by
    the assist; its own call `spider_notice`. No mark, no shared sound.
  - **Chase** 85 px/s (the hero runs 100). It chases to a target (under the hero, or its range's end) and the last step is
    clamped to land on it; at the target it holds still, facing the hero, with no overshoot and no turning back (#488; a wall
    climb, D103, clamps the same way). Held under a hero it cannot reach, it keeps its x and its facing for as long as he does.
  - **Commit:** when the hero's hitbox touches the pounce box (from the body's middle to 48 px ahead of its front, from the
    floor line to 8 px above its top) it locks its target, the hero's centre at that instant, clamped into its range and
    never behind it, and winds up on the spot for `TrapWarnings.duration(BITE_WARNING_SECONDS)`, sampled once: 0.5 s,
    0.75 s with the assist. Nothing the hero does changes it.
  - **The warning is the body and the reach:** the `crouch` frame (forelegs raised, fangs open, drawn 1 px back from the
    hero) and pale silk glints, 60 a second, that run along the floor from its fangs and gather on the landing spot;
    `spider_windup` (`_long`).
  - **Leap past the range end (#497, 2026-11-19, author's option B).** A spider at its range end used to commit on a hero standing
    just past it, inside its 48 px pounce box, and clamp the leap to the range: it landed where it stood, bit nothing, recovered,
    committed again and leapt in place for ever while the wind-up glints ran to the hero. Now the leap may leave the range by
    up to `POUNCE_REACH` (48 px) towards the hero, never behind the spider, and is cut short by what the spider cannot cross:
    it goes in 2 px steps over **authored floor under the whole body at the spider's floor line** (a collision box of the map, as
    `monsterFloors` counts for the load check: not quicksand, not a ladder's top step, not an object that moves) and stops at the
    last step that has it, so it never leaves the floor over a gap or a lip; a solid in the body's way still stops it at runtime
    as before and it bites against it. **It commits only when the landing, or the flight to it, puts the fangs on the hero**
    (swept from where they are now to where they would land, a solid cutting the flight at its face, on the hero's x span and in
    the height of the bite box): otherwise it holds, facing him, never leaping in place. This replaces D102's leaping at a hero
    behind a wall and biting against it; a leap still stops against a solid at runtime and bites there when the fangs reach him
    (`aCrateInTheWayStopsTheLeapAgainstItsFaceAndBitesThere`). The gate predicts the stop on the 2 px grid at the floor line and the leap is locked to that same stop (`leapToX`), so prediction and flight agree (`aLongFlightAndAMarginalOverlapStillBiteAgainstTheFace`). A bump of 7 px or less (the 6 px arc plus the 1 px raise) would be flown over at runtime but the gate treats it as a wall, so the spider holds rather than leaping over it. The recovery does not snap it back: it crawls back into its range at the chase speed and the #488 hold
    rule applies (the last step lands on the target, no overshoot, no turning); `clampToRange` only stops it moving further out.
    A route spider (D103) leaps only along a floor leg: its leg ends are the polyline's vertices, so past a vertex where the floor
    goes on it overshoots like a box spider, and where the leg ends at a wall (a solid) or a lip (no floor) the clamp cuts the
    leap there. **Load check:** the standing-place reach grew from the pounce box (+70, -46 px from `position.x` at a range end) to the fangs' real
    maximum extent (`FANG_EXTENT`: 48 + the fangs' middle 20 + half their width 3 = +71, -47), so no standing place is inside it;
    `floorProblem` still requires gapless floor under the body's sweep over the range; floor under the
    reach is not required at load: the runtime clamp to the real floor is enough, because a gap beyond the range end is a map the
    author may want (the spider simply cannot cross it) and a hero across it is out of the fangs' reach. Measured pins that moved:
    `forest-1-spider` walk-in death 3.58 to 2.32 s, `forest-1-route` mid-slab death 5.22 to 5.55 s; the detour's spider no longer
    winds up while the hero climbs and is stomped by the drop in both assist modes (`Forest1SpiderTest`, `Forest1RouteTest`,
    `SpiderTest`: `spider-edge.tmx` has a gap beyond the range end, `spider-crate.tmx` a crate in the flight). `Forest1RouteTest.aSecuredSpentStep…` removes the slab's spider before its teleporting `assertPadClosed`, as the geometry-only test beside it does: a teleported hero is a legitimate bite.
  - **Pounce:** a 0.25 s low leap (a 6 px arc; the body really moves) to the locked spot (`spider_leap`), leaving a silk line
    in the air, then the bite (`bite` frame 0.1 s, two fang glints and floor dust, `spider_bite`, hit or miss, D93). The fang
    box (`rect(17, 3, 6, 8)` in the leap frame, `rect(17, 7, 6, 9)` on the floor, inside the drawn head and fangs) kills
    through `player.collidedWithActor(false)` during the leap and the bite, swept every frame from where the fangs were.
    **A solid stops the leap:** a wall, a crate, a block or a platform's side in the way (`Level.blocksObject`) ends the
    flight against it, short of the spot, and it bites there; it never passes through. This is a runtime rule rather than a
    load-time one, so a solid that moves into the range (a lowered wall) is covered too. A bite that reaches the hero on the
    bite's last frame keeps the spider biting until it lands, so a bite never lands during the harmless recovery.
    It bites once per leap: a hero the bite cannot kill (the developer's invulnerability, the victory walk) is not bitten again
    every frame, and the spider always goes on to recover.
    Then **recovery**: 0.6 s flattened and harmless, not scaled by the assist; then the chase again, with a full wind-up for
    each new pounce.
  - **Answers:** a fireball, a thrown stone or torch, the sword and a stomp (with the normal bounce) kill it in any state,
    the leap included, and it leaves its body (D101). A bite that reaches the hero lands at the start of the spider's next
    frame, so a killing hit on the same frame wins the tie. The sword is a trade only by timing: rushing it during the wind-up
    works for a hero who goes at once (31 px of 48 to cover in 0.5 s); a swing that is live when it arrives meets it; a swing
    that ends before it lands, or no swing, is a bite. After a miss its recovery is a free kill. The sword's kill sprays the
    light blood of D65, as on every monster it kills; fire and stones spray none (D99).
  - **Body (D101):** on its back, legs curled up; it rocks, crumbles and burns as the beetle's.
  - **Room rules:** D3/D6 as for every enemy: a death resets it calm at its spawn; killed, it stays gone with its body in a
    passed room; one left mid-pounce comes back calm. Load-time checks (`Spider.problem`, run by `Level` for every room), on the
    spider as the game builds it whatever the Tiled object's size (the 32×16 frame): the frame's sweep inside the room, the
    body's sweep on gapless floor, and no standing place (the entrance body, the `RoomExit`, a `Checkpoint`) inside the pounce
    box at any point of the range facing either way (`position.x` - 46 to `position.x` + 70). Met in play: no teaching room, no hint text (D100). Placed by [#484](https://github.com/jlogicgames/edgard_in_kimeria/issues/484)
    on room cards: first met alone in `forest-1-spider` (see D103, "Placed").
  - **Effects** on `KimeriaParticleSystem` only (`SpiderFx`, one per `Level`; the body's crumble and burn in the shared
    `RemainsFx`, D101 update); the spider's strip and its decor body are the only sprites.
- **Why:** the beetle teaches the player to stay out of melee; the spider teaches them to bait and punish. Its lunge
  outreaches the sword, so standing still in its reach is the one mistake; the locked target makes the dodge one step and
  the same on every retry (D7), and the long recovery rewards the player who made it miss. Harmless contact keeps every death
  on the fangs the player watched wind up (D5). The wind-up is shorter than the shared 0.8 s because the target is locked:
  at 0.8 s the dodge would be trivial and the rush would always win.
- **Measured:** from the code, the hero needs 11 px (0.11 s) to step out of a locked bite, which leaves 0.39 s of the 0.5 s
  warning (0.64 s with the assist). Contrast (the `check_contrast.py` metrics at the seven RedMob and YellowMob spawns and
  the three beetle spawns of the three maps): outline 0.300 (`recover`) to 0.331 (`crouch`), `leap` 0.321, over the active
  0.28; the decor body over every floor top of the three maps (`BODY_SWEEP`) outline 0.075 to 0.184 (decor ceiling 0.20). The
  pose: the body differs from its closest live frame (`recover`) in 48.3 % of the silhouette (`RemainsTest`, floor 25 %).
- **Built (#328):** `entity/enemy/Spider.java` (Tiled type `Spider` in `SpawnPoints`, `offNeg`/`offPos` as the mobs, 32×16),
  `effects/SpiderFx.java` (pools 64 soft and 104 hard from measured peaks of 50 and 83, `SpiderFxTest`),
  `TrapWarnings.BITE_WARNING_SECONDS`, the sheets `assets/images/objects/monster-spider.png` and `monster-spider-body.png`
  from `art/objects/monster/spider.grid` and `spider-body.grid` (`tools/forest_trap_sprites.py monster:spider`), and the five
  sounds from `tools/audio/generate_sounds.py` (seeds 6901-6907). The wind-up sound is a one-shot like the other warnings.
  Tests: `SpiderTest` (the real `Level` on `spider-test.tmx`, a low wall in `spider-wall.tmx`, and two failing fixtures,
  `spider-entrance.tmx` and `spider-gap.tmx`; the same-frame tie is driven through `Level.update`: the objects update before the hero, and the tie
  holds because the bite lands on the spider's next frame and a sword, fireball or stone takes effect on its own frame: #503, #505), `SpiderFxTest`, `RemainsTest`, `AllocationBudgetTest.spiderThroughTheRealLevel` (0.0 B/frame in 3 runs,
  ceiling 8). Placed in three forest-1 rooms by #484 (D103, "Placed"); the author judges the look, the timing and the sounds there in play.

## D103. The forest spider climbs and drops: a route of floors, walls and a silk thread; two strikes, one tell (#483, #328)

- **Status:** Accepted (author, 2026-11-19: the Phase 1 card and its ten recommendations, with one change: the wall poses are
  drawn, not turned, so the legs grip above and below the body). Built (#483); placed in three forest-1 rooms (#484, below).
- **Placement revised by [D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499) (#499), done by [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500) (2026-11-19):** the three spider rooms were reworked with the snail (D106): `forest-1-spider` grew to 1120 px and meets the spider, then the snail, then a falling stone and a thorn tuft; `forest-1-climb` adds a stone and a snail on the block top; `forest-1-route` a snail under the slab (D105, "Reworked under #500"). The spider's rules are unchanged.
- **Amends D102:** hearing is a **144 px circle**, from the body's centre to the hero's centre, in the spider's own room, and
  **nothing blocks it** (walls and floors do not: it feels the hero through rock and roots). It loses the hero after **1.0 s
  beyond 192 px**. The 40 px band is gone for every spider. Everything else in D102 holds on a floor.
- **Decision:**
  - **Route.** A spider may be authored as a Tiled **polyline** of type `Spider` (`Spider.Route.trace`); a box with
    `offNeg`/`offPos` stays the D102 floor-only spider. A horizontal piece is a **floor** (its points on the floor line; the
    body stays on it). A vertical piece flush with one face of a static solid (an untyped or `Wall` collision box) over its
    whole length is a **wall**, climbed on the open side. A vertical piece over open air, at either end of the polyline, hanging
    from the end of a floor, is a **thread** down to the floor below. No ceilings, no undersides, nothing that moves. Floors and
    walls alternate; corners meet at a wall's foot (the floor on the open side) or over its top (the floor along the solid). A
    floor-only route is the D102 spider. The climb and the drop are **develops** of the element `spider` (ROOM_CARDS.md), one
    new ability per room (D72), listed under Develops by the room that first shows it; the route decides which (#484).
  - **On a route** it skitters (48 px/s for 0.3 s, still for 0.3 s) from end to end, and chases to the route point nearest the
    hero (the leg it is on wins a tie). On a wall it climbs at 64 px/s and comes down at 85 px/s, head along its motion, its
    belly against the face; a corner is a one-frame quarter-turn snap. **It never strikes from a wall**: a hero below draws it
    down to the floor, where D102's pounce applies. At the lip of its floor it waits facing over the edge, harmless.
  - **The silk drop.** On the floor that ends at a thread, when the hero's hitbox touches the **drop box** (the column the
    fangs sweep: 8 px wide, from the lip to the fang tips at the thread's end, the trigger being the reach as D10 asks) and the
    spider is at the lip after its notice: it hangs head down over the edge (`hangwind`, legs drawn in, fangs spread, drawn
    1 px up) for `TrapWarnings.duration(BITE_WARNING_SECONDS)` (**0.5 s, 0.75 s with the assist**, sampled once) while silk
    glints run down the column to the thread's end and `spider_windup` (`_long`) plays. Then it **drops at 384 px/s**
    (`spider_drop`), the thread paying out and shedding specks, the fangs lethal and swept every frame, to the thread's end,
    which leaves the hanging frame's bottom **4 px above the floor**; it never lands there. It **bites** there, hit or miss
    (`hang` frame, two fang glints and floor dust, `spider_bite`, 0.1 s, D93), once per drop; a bite resolves on its next
    frame, so a same-frame kill wins. Then **0.6 s hanging, harmless**, then it **reels up at 64 px/s, head down, harmless**
    (`spider_reel`), and steps back onto its floor at the lip. A new drop needs a full wind-up from the lip; it never drops or
    pounces from the thread. The thread hangs out from the lip so that the hanging body clears the ledge's face by 1 px on either
    side (`Spider.threadOut`: 6 px from a lip on the right of its floor, 8 px from one on its left, since the thread leaves the
    frame just left of its mirror axis); a thread is at
    most 112 px from lip to floor.
  - **Answers.** Every weapon kills it wherever it reaches it: on a wall, at the lip, in the drop, hanging or reeling. The sword
    reaches it hanging low (with D65's light spray), a stomp from its ledge reaches it on the thread, and weapons pass through
    the thread, which is not a target.
  - **Body (D101).** Killed on a wall or a thread, its body is set on the open side where it was (off the face, out past the
    lip) and falls to the floor below, where it lies, rocks, crumbles and burns as on a floor; over a pit it is gone. **A thread
    snaps** with its spider: five specks drift down from it, its stub fades over 0.4 s, `spider_snap` plays, and nothing is left.
  - **Load checks** (`Spider.routeProblem`, run by `Level` for every room): every piece is level or upright; walls are at least
    32 px and inside the room; corners meet; every floor passes D102's checks (in the room, gapless, no standing place in a
    pounce box facing either way); the route stays inside the camera's view of its room (`FallingTrapLayout.floorCameraTop`);
    a thread is at most 112 px, its column misses every solid, one-way platform and object that moves or hangs (`Actionable`,
    `Escalator`, `FallingPlatform`, `FallingBranch`, `HangingVine`, `ThornVine`, `HangingHive`, `Deadfall`), it ends on
    floor that runs 16 px past the drop box on each side (somewhere to step), it lands on no climbable (`Ladder`,
    `HangingVine`) and no quicksand, and no standing place (the entrance body, the `RoomExit`, a `Checkpoint`) is in its drop box.
  - **Contrast placement rule.** `tools/check_contrast.py` measures a placed polyline spider in every pose along its route
    (`spider_parts`): floor frames every 16 px, wall frames every 16 px up each wall head up and head down, the hanging frames
    every 8 px down the thread and the silk tile every 4 px. A wall face too dark for the climbing spider fails the placement,
    not the art (two faces of the shipped maps today, below).
  - **Art.** `assets/images/objects/monster-spider-wall.png`: three drawn 16x32 frames (`wall1`, `wall2`, `walltap`) in
    `art/objects/monster/spider-wall.grid`, head up with the wall on the right, the legs spread up and down the face with the
    knees out and the feet on it, the body close to the wall, the ochre chevron down its back; mirrored for a wall on the left,
    flipped for a head going down; the notice on a wall rises 1 px off the face and drums a raised foreleg (`walltap`). Three
    cells added to the floor strip: `hang` and `hangwind` (upright, head down, mirrored about the thread; their far legs a lighter
    tan `b08c68`), and `silk`, the thread's 1x4 tile (the fang pale with one pale-yellow texel), tiled down the thread every
    frame without allocation. The drop is drawn in `hangwind`: the turned `leap` frame of Phase 1 hung its legs through the floor
    at the thread's end and put its head 3 px off the thread.
  - **Sounds** (seeds 6908-6910): `spider_drop` (0.25 s, a falling "zzzip": noise swept 4.2 to 0.9 kHz, chopped by a flutter
    slowing from 90 to 45 Hz, after a tick), `spider_reel` (0.30 s, ten dry ticks rising in band and level, quiet),
    `spider_snap` (0.12 s, a small 2.3 kHz pluck over a noise transient, with the kill sound). The rest are D102's.
- **Why:** the D102 spider asks "make it miss, then strike" on one floor. Following the hero up walls and dropping from above
  asks the same question from new directions, and the player brings the reading they already have: a crouch, glints along the
  strike line to the spot, a strike along that line hit or miss, then a harmless recovery. Every lethal act runs along a straight
  line the glints drew first, after a notice and a wind-up (D5, D7, D71, D100); travel never kills. The route is checked at
  load, so the spider is always on screen when it acts and every drop can be stepped out of. Hearing through walls costs no
  fairness, since hearing never kills and the whole route is in view; a line-of-sight rule would have failed exactly at the lip,
  where a ledge's own corner hides the hero below.
- **Measured:** the hero needs 10 px (0.10 s at 100 px/s) to leave the 8 px drop box, which leaves 0.40 s of the 0.5 s warning
  (0.65 s with the assist); a drop of the longest thread takes 0.24 s; the punish window after a miss is 0.6 s hanging plus
  1.4 s reeling up a 92 px thread. Contrast (`check_contrast.py` metrics over the night composites of the three maps): the wall
  frames on every face of a static solid at least 32 px tall, every 16 px, both ways up and both sides: outline 0.198 to 0.415,
  at least 0.28 on 63 of 65 faces; forest-2 x 16 (the map's left wall, as low as 0.198 at 44 % of heights) and forest-2 x 1296
  (0.257 at 4 %) fail a placement there. The hanging frames at every lip of the three maps with a floor 48 to 112 px below:
  0.311 to 0.391 (Phase 1's `hang` was 0.274 under one lip; the lighter far legs lifted it). The thread: 0.537 to 0.549. The pose
  rule: the body differs from the hanging frames in 64.6 % (`hangwind`) and 68.5 % (`hang`) of the silhouette (floor 25 %).
  `SpiderFx` pools unchanged (64 and 104): the drop's worst case (three spiders at the assist's warning down the longest thread,
  biting, snapping and dying together) peaks at 50 soft and 69 hard (`SpiderFxTest`).
- **Built (#483):** `entity/enemy/Spider.java` (`Spider.Route`, the states `SET`, `DROP`, `DANGLE`, `HANG` and `REEL`, the wall
  pose through `CRAWL`, `NOTICE` and `CHASE`, `routeProblem`), the polyline in `tiled/TiledObject` and `TiledMapData`, `Level`
  (spawn and load checks), `effects/SpiderFx.java` (`silkDown`, `shed`, `snap`), `SpriteSheets.MONSTER_SPIDER_WALL`, the
  sheets from `spider.grid` and `spider-wall.grid` (`tools/forest_trap_sprites.py monster:spider monster:spider-wall`),
  `tools/check_contrast.py` (`spider_parts`), `tools/check_allocations.py` (the new per-frame helpers) and three sounds in
  `tools/audio/generate_sounds.py`. `Level` builds the shared particle textures once at load (`effects/ParticleTextures.java`:
  `SoftDot` and `Shaders.whiteQuad`, an argued `check_sprite_art.py` entry: it draws nothing), never on the first frame that
  draws one. **Tests:** `SpiderTest` (20 new cases on `spider-climb.tmx`, `spider-drop.tmx`, the
  mirrored fixtures `spider-climb-left.tmx` (the solid on the wall's left, floors run right to left), `spider-left-drop.tmx` (a
  thread left of its lip) and `spider-start-drop.tmx` (a thread at the route's start), and the failing fixture
  `spider-drop-checkpoint.tmx`: tracing, patrol up and back, hearing and climbing, coming down head first, a
  kill on the wall, the drop's wind-up with and without the assist, the miss, hang and reel, a full new wind-up, the sword and
  the snapped thread, a kill in the drop, the same-frame tie, the reset, the route load checks, and that a floor-only route is
  D102's spider; the mirrored paths; no snap for a kill in the drop's wind-up, where no thread is drawn; and the Java route
  against the shared fixture `spider-routes.json`, which pins `check_contrast.spider_route` too); `SpiderFxTest` (the drop's pools and the glints' column); `RemainsTest` (the hanging frames join the pose rule;
  bodies killed on a wall and on a thread lie on the floor below); `AllocationBudgetTest.spiderDropThroughTheRealLevel` (0.0, 0.0
  and 0.0 B/frame in 3 isolated runs) and `spiderClimbThroughTheRealLevel` (0.1, 1.1 and 1.1 B/frame; with the measured frames doubled to
  2400, 0.5, 0.6 and 0.6: the same 1.3 KB spread over twice the frames, so it is a one-time cost of the run, not a per-frame
  one), ceiling 8, measured after
  the textures moved to load, so no scenario depends on which kill comes first; all three spider scenarios 0.0 in the full
  `:core:check`; `test_check_contrast.py` (the route sweep, the
  dark-face rule and the shared route fixture); `test_generate_sounds.py` (the three sounds' bounds).
- **Tests changed by the hearing, and why:** `SpiderTest.itLosesAHeroWhoGetsFar` became `itLosesAHeroWhoStaysFarForASecond`: the
  spider no longer drops the hero at once beyond 160 px, it keeps chasing for 1.0 s beyond 192 px. `SpiderTest` gained
  `itHearsAHeroAboveItInACircle` for the circle. `AllocationBudgetTest.spiderThroughTheRealLevel` now requires the floor states
  only (`FLOOR_STATES`), because the enum grew by the drop's states, which its floor-only scenario cannot reach; its measured
  0.1 B/frame is unchanged in kind. No threshold or tolerance changed. The other D102 tests pass unchanged.
- **Placed (#484, cards approved by the author 2026-11-19).** No shipped room could show the spider alone (D72): every room's own
  new element is in view from its entrance, or the room is at the two-introduction cap, and the shipped wall faces were poor (the
  `forest-walls` posts are drawn as thin poles 14 px from their collision face, the route room's exit block has the lift sliding over
  it, the fissure ledge is crowded). So forest-1 grew two one-screen rooms (510 tiles, 11 rooms), as the traps of #363-#366 did:
  `forest-1-spider` (room 5, a D102 box spider alone on a flat floor, **introduces** `spider`) and `forest-1-climb` (room 7, a
  polyline up the far face of a block the hero must wait on for a running lift, **develops** the climb and combines it with the
  lift), and `forest-1-route` (room 8) got a spider on its ladder slab whose
  thread hangs from the slab's lip over the mandatory floor (**develops** the drop). Order: floor, wall, thread, each the only new
  reading on its screen. Measured with a scripted hero (`Forest1SpiderTest`, `Forest1ClimbTest`, `Forest1ShelfSpiderTest`):
  clearing 6.90 s baiting and striking, 5.85 s rushing with the sword, 5.17 s with a fireball, death 2.32 s in (3.58 s before #497; walking on without
  a strike is bitten); climb 10.77 s with a fireball as it tops the block's far edge, 13.33 s baiting and
  striking it on the block top, death 5.33 to 6.38 s in waiting under the lift and 5.57 to 6.92 s walking to it once it holds the block
  top, each pinned at every pause on the second step (the first layout, a ledge climbed beside its face, let the jump onto the ledge stomp it in 1,700 of 1,736 runs, so the
  author chose this one after review); route unchanged at 11.02 s and
  18.32 s (a walker sets off the drop and is past when it falls, at every skitter phase, with and without the assist), death
  under the lip 3.43 s in. The optional ladder detour meets the spider on its slab: it holds while the hero climbs (#497; it used
  to wind up) and misses a hero who walks on, at every skitter phase with and without the assist; the ladder's top is out of its
  bite, and a hero who stops mid-slab is bitten 5.55 s in (5.22 s before #497). Contrast along the three routes passes (`check_contrast.py`). The placement
  previews were review images only and are not kept in the repo.

## D104. Quicksand leaves the Forest for the Swamp; the engine support stays (#486)

- **Status:** Accepted (author, 2026-11-19: the `forest-entry` card without sand, with a plain pit where each pool stood).
- **Decision:** the Forest has no quicksand pit, no quicksand tiles in use and no quicksand teaching. Quicksand is a Swamp
  mechanic by theme (`docs/GAME_DESIGN.md` stage table); its rules, tiles, sprites, sound and teaching room are designed with
  the Swamp (#105, #399, #782).
- **Forest change:** in `forest-entry` the two pools (x 240-320 and x 560-608) became plain pits, as in `forest-0` (the floor block stops and restarts; the level's `Deadline` kills a fall). The room introduces only
  `yellowmob`; the Bomb now develops against the second pit (a 24 px pocket, x 608-632, at its edge, between the pit and the
  blast) instead of against sand.
- **Kept:** `CollisionBlock.quickSand`, the `CollideBody` sink branch and D98's sink speed, and the load checks that skip
  `QuickSand`, because the Swamp reuses them. The physics stays covered on the test map `practice-test.tmx`
  (`JumpFrameRateTest`, `RoomTest`).

## D105. Rooms are dense: one beat about every 3 s, and a first meeting gets a safe pocket, not a room of its own (#499)

- **Status:** Accepted (author, 2026-11-19: the Phase 1 draft and its ten recommendations,
  [#499](https://github.com/jlogicgames/edgard_in_kimeria/issues/499)). Gate built (`RoomCardsTest`). The rooms shipped below it
  were all reworked under [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), done: the three spider rooms with the snail ([#504](https://github.com/jlogicgames/edgard_in_kimeria/pull/504)),
  five sparse forest-1 rooms ([#507](https://github.com/jlogicgames/edgard_in_kimeria/pull/507), D107), `forest-1-traps` and `forest-1-guard` ([#509](https://github.com/jlogicgames/edgard_in_kimeria/pull/509), D110) and the three forest-2 rooms (batch 4, D109). Revises D72's "met alone" reading and the placements built on it (D85, D88, D102 and D103 "Placed", #484).
- **Problem:** the author found the rooms built so one mechanic sits alone "dull and empty" and asked for one mechanic per
  3 s of play, so that a room holds 3 to 4 at once. D72 never asked for empty rooms: it says a new element is first met
  where it is the only *unknown* thing on screen, and known things were always allowed beside it. The emptiness came from
  applying it as "the only object" or "a room of its own" (D85's first RedMob, D88's deadfall, #484's spider), and from
  nothing on the card measuring how much a room asks of the player. The spider's own room was a teaching room in all but
  name, which D100 rules out for monsters.
- **Decision, density:** a **beat** is one placed instance of a registry element that the **required route** makes the player
  read and answer. The registry's **Beat kind** says what counts: a `hazard` (a trap) and a `monster` once per instance; a
  `mechanism` once per lever the route pulls or hits, with everything it drives (pull, ladder and climb are one beat; a
  ladder with no lever is not a beat of its own); a `platform` once per running platform the route boards or must pass while
  it moves; a `skill` once per obstacle that needs it (one wall, one tree). A `pickup` and a `harmless` element never count;
  plain geometry (a pit, a step) is not a beat; identical instances crossed in one movement (a row of falling platforms) are
  one beat; mechanically, **two instances of one element whose spans lie within 96 px of each other are one beat** (the
  span is the object's box, a polyline's points, widened by a horizontal patrol; 96 px is about 1 s of walking at the
  hero's 100 px/s, the same yardstick as the pocket's clearance). A `skill` beat is posed by map geometry, never free: a
  wall jump by a free-standing `Collisions:Wall` at least 96 px tall, a branch climb by an object with `skin=branch`.
  Beats are listed in route order, which the gate reads as rising map x (every shipped required route runs left to
  right), so "the first two beats" are the route's first two. The **beat time** `T` is the card's mastered time for the
  required route with zero charges spent (D26, D27), the first time its `Mastered route` field states;
  with `N` beats the room's pace is `T / N`. Outside the exempt roles a room has **at least 3 beats** of **at least 2
  distinct elements** and **at most 4.0 s per beat**; the aim is about **3 s**. Under **1.5 s per beat** it needs an
  `Overload reason` that cites an issue. At the 20 s target of D19 a room holds up to six or seven beats; the author's 3 to
  4 is a room of about 9 to 12 s. 4.0 s is the 3 s aim with slack for walking and a lift's wait; 1.5 s is just under the
  densest room the author has played and accepted (`forest-canopy`, 1.58 s).
- **Decision, newness (what stays of D72):** every room introduces, develops or combines; a reskin or more geometry is not
  novelty; outside lessons at most **two** introductions; **one unknown at a time**; repetition for mastery is welcome and is
  now what fills a room to its density. **Dropped:** "met alone" read as the only object or a room of its own, and a new
  trap or monster getting its own one-screen room as the default when no room has space: the default is now to put it into
  a room of known beats. An element may be introduced and then developed or combined in the same room, its first
  instance met under the pocket below and the later one after it on the route.
- **Decision, first meetings:** a new element's first instance gets a **pocket**: (1) a safe spot on the required route,
  outside every danger zone, from which it is in view and acting, where the player may stand as long as they like (D26,
  D84); (2) no other lethal beat's danger zone within **96 px** of its own along the route, and nothing else lethal active
  in view from the pocket (a known lever, lift or ladder may share the stretch); (3) it is among the room's **first two
  beats**, or a death at it replays at most **6 s**; (4) it is not combined on first sight. A **monster** stays met in play
  (D100: no teaching room, no hint); its danger zone for the pocket is its whole reach, its range plus its strike plus its
  hearing (D103's 144 px circle for the spider). A DISGUISED or HIDDEN trap keeps its teaching room (D71), which is dense
  too.
- **Decision, times and retry:** D19 is unchanged (about 20 s mastered, about 60 s first learning, both hypotheses). Density
  fills a room, it does not lengthen it. The most expensive retry stays within the 20 s; a room whose retry passes about 15 s
  because of density is split, each half passing the band, never padded. A room under about 6 s rarely holds 3 beats without
  falling under 1.5 s per beat: merge it or give it more route. First learning will rise with density; it is not measured
  yet (#135).
- **Decision, exempt roles, each earned, not declared:** `lesson` (D33-D40, D48: one lesson element plus at most one trap) is
  outside the band in the tutorial level and in a fixed, shrink-only list of lessons elsewhere (`LESSON_ROOMS`), each
  argued here and holding no lethal element. Today it holds only `forest-1-lever`, a different category from a play
  room: it is a combination lesson (one lever driving a ladder and a lift in opposite states, taught before the route room
  gates progress with it, D84, D86) with nothing lethal in it, so its retry cost is the pull that undoes a wrong pull,
  about 0.1 s. Density measures how much a room asks of a player who can die; a room built so nobody can is a teaching
  aid, not a sparse play room. A new lesson outside the tutorial needs its own decision, not an entry in the list. `boss` (D19: measured apart) is outside the band only in a room
  that holds the boss. `rest` and `reward`, the calm beat after danger (#352), are exempt from the minimum only in a room
  with no lethal element, at most one per level; `forest-1-tree` is the first (#500, D107).
- **Gate:** `RoomCardsTest` reads the registry's `Beat kind` (a row without one fails with its name) and, per card:
  `Beats` (`id@x` in rising x, each backed by its own map object of that element, told apart by map id, whose span holds
  `x` within 16 px; a skill by the geometry above; two listed beats of one element within 96 px fail as one beat);
  `Beat time` (`seconds (TestClass)`: the first time `Mastered route` states, matched as a whole token, and pinned in that
  test as a float literal that an `assertEquals` uses as its expected value, directly or through the constant it
  initialises, within 0.1 s); `First meeting` (per introduced element that counts as a beat: `id: beat k` as it really is
  in the Beats, `, retry R s` when it is not among the first two; `pocket at x N`, the hero's centre at the safe spot on
  the required route just before that beat; no other lethal object within 96 px of its span on the map; and a named test
  method, `FirstMeetingPocketTest.method`, whose body names the room, the element id and N: it stands the hero there for
  12 s in the real camera view (the target the player hands the camera, at the logical resolution), asserts every frame
  that he is never hit and the element is in view, and that the element is seen acting during the wait: the spider
  notices him, the bramble grows, the bat flies, the hive releases, the fissure jets); `Below density`. An issue citation is `#` and digits. The exempt roles are checked against the room (the
  level, the fixed lesson list, a boss object, nothing lethal). Synthetic cases pin each rule. Every route test the cards
  name now pins its time within 0.1 s (before, `RoomReplayTest`, the deadfall, bramble, route, hive and tree tests only
  checked "under 20 s"): no threshold was loosened.
- **Rooms shipped below it (history, done: the lists were emptied by #500 and then deleted from the test, so no shipped room is exempt and none can be added back):** a fixed, shrink-only list in the test (`GRANDFATHERED`), each card with `Below density` citing
  [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500); the test fails when a listed room passes and keeps the field, and a room not on the list cannot use it. Argued, not
  taken for convenience: the field carries a tracked rework that removes it, the same mechanism as D72's `Overload reason`
  while #375 and #376 were open. Beats verified against each room's route test (the scripted routes of `RoomReplayTest`
  were traced object by object; the others from their tests), under the mechanical rules above:

| Room | Beats on the required route | T (s) | s per beat | Result |
| --- | --- | ---: | ---: | --- |
| `forest-1-mob` | redmob | 7.43 | 7.43 | below, #500 |
| `forest-1-deadfall` | deadfall | 5.17 | 5.17 | below, #500 |
| `forest-1-traps` | crumble-support, running-platform (the two escalators, 48 px apart: one beat), lever-wall, lever-platform, proximity-thorn, redmob, puffball, crumble-support | 12.27 | 1.53 | passes |
| `forest-1-spider` | spider, snail, falling-stone, proximity-thorn (since #500; before, spider alone in 6.90 s) | 11.53 | 2.88 | passes (#500) |
| `forest-1-bramble` | bramble | 10.73 | 10.73 | below, #500 |
| `forest-1-climb` | falling-stone, snail, running-platform, spider (since #500; before, the lift and the spider) | 13.33 | 3.33 | passes (#500) |
| `forest-1-route` | snail, spider, bat-enemy, running-platform (the snail since #500) | 11.02 | 2.76 | passes (#500) |
| `forest-1-guard` | puffball, redmob, beetle | 6.83 (6.50 since #500 batch 3, D110) | 2.28 (2.17) | passes |
| `forest-1-hive` | hanging-hive x2 (140 px apart) | 7.12 | 3.56 | below (one element), #500 |
| `forest-1-tree` | branch-climb (the beetle never commits on the fast line) | 4.95 | 4.95 | below, #500 |
| `forest-entry` | yellowmob, bat-enemy x2, touch-explosive | 6.80 | 1.70 | passes |
| `forest-walls` | yellowmob, wall-jump (the two walls, 64 px apart: one beat), redmob | 8.80 | 2.93 | passes |
| `forest-fissure` | ember-fissure x2 (112 px apart: two beats, each waited out), beetle | 9.30 | 3.10 | passes |
| `forest-canopy` | redmob, false-honey-fungus, bat-enemy, thorn-vine, touch-explosive, falling-stone | 9.48 | 1.58 | passes |

  Seven of the fourteen passed and seven were below; at that point, after the spider rooms' rework (#500, below), nine passed and five were below (history: all rooms pass since #500 finished). `forest-1-traps` passes by a hair: 12.27 s over 8 beats is 1.534 s per
  beat, 0.03 s above the 1.5 s floor, so a faster mastered route would push it over; it was a candidate for the #500
  rework, done by batch 3 (D110: split, 2.00 s per beat). Against the first count: `forest-1-tree` has one beat, not two
  (`TreeClimbTest`: on the fast line the beetle never commits); with the 96 px rule `forest-1-traps` has eight, not nine,
  and is no longer too dense, so it carries no `Overload reason`; `forest-walls` has three, not four, and still passes.
  `forest-fissure` keeps two fissure beats: they are 112 px apart and the route waits out each jet.
- **First meetings found late, crowded or idle by the gate:** eight rooms built before D105 break the pocket:
  `forest-1-mob` (the RedMob stands idle until the hero is in its reach: measured, idle for a hero centre up to x 3728, a
  hit from x 3732, so no safe spot shows it acting), `forest-1-deadfall` (a touch trap acts only when its vine is tripped,
  D88), `forest-1-traps` (the escalators' patrol 32 px from the falling platforms; the puffball beat 7 of 8, beside the
  RedMob's patrol), `forest-1-guard` (the beetle beat 3 with a 6.08 s retry), `forest-1-tree` (the climb is the rotten
  column itself and the beetle's patrol is 48 px from it), `forest-entry` (the YellowMob's patrol 16 px from the first
  Bat's column), `forest-walls` (the first wall stands inside the YellowMob's patrol: a combination on first sight) and
  `forest-canopy` (the false honey fungus 64 px from the Bat's column; the thorn vine beat 4, its retry not measured).
  They were on a second shrink-only list (`FIRST_MEETING_GRANDFATHERED`), each entry citing [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), which re-measured,
  re-ordered or recorded the author's decision for each (all done by batches 2 to 4; the list was deleted). The five first meetings that pass (the spider, the bramble, the route
  room's bat, the floor hive, the first fissure) are pinned by `FirstMeetingPocketTest`.
- **Reworked under #500 (the spider rooms with the snail, #329; cards approved by the author 2026-11-19, with the five
  recommendations of the Phase 1 proposal).** `forest-1-spider` grew from 640 to 1120 px (x 6880-8000, forest-1 from 510 to 540
  tiles), so `forest-1-climb` moved 480 px right (x 8000-8640); the rooms are found by name, and every later room and test held.
  `forest-1-spider` introduces the spider and the snail, one at a time: the spider (unchanged, pocket x 7030) is met with the
  snail off screen (the camera ends at x 7520 while it is fought, `Forest1SpiderTest`); the snail (x 7600, range 7584-7616) is
  met from a one-way step (x 7440-7472, top y 288), inside its sight and above its firing line, where it notices the hero and
  watches without spitting (`FirstMeetingPocketTest.forest1SpiderTheSnail`, which now stands the hero on a raised support);
  then a falling stone (x 7744) and a thorn tuft (x 7872). Measured: 11.53 s baiting the spider and jumping the gob (the hero walks
  on past the snail in its reload, with no swing: it is pinned alive behind him at the exit, and its next gob falls short), 9.80 s
  with a fireball, 10.48 s rushing the spider; deaths at the spider
  2.32 s, the gob 8.18 s, the tuft 11.08 s, the stone 11.23 s (the retry cost). `forest-1-climb` adds a stone over the approach
  (x 8112) and a snail on the block top (x 8336, range 8336-8352) left of the lift: the mastered route finishes it (the gob
  jumped, then the sword) before the spider hears the hero, so the climb is still first seen alone; 13.33 s, unchanged, the snail
  fitting into the wait for the lift; deaths at the stone 1.98 s, the gob 4.73 s, waiting for the lift 5.33 to 6.65 s (the retry
  cost, 6.92 s before). `forest-1-route` adds a snail under the slab (x 1576, no patrol: it holds still facing the entrance)
  and a 16 x 16 solid stump (x 1600-1616) that ends its line to the right, so it never fires at the drop column, the bat's pocket
  or a hero who passed it; 11.02 s required, unchanged; 18.45 s with the refill (18.32 s); deaths at the gob 1.85 s, the drop
  3.40 s (3.43 s), the bat 5.43 s (its first meeting is now beat 3 and a cheap retry, at most 6 s), mid-slab 5.77 s (5.55 s,
  +0.22 s: the detour now finishes the snail between the lever and the ladder, walking on to it while the ladder comes down and
  back to the ladder's foot, so the climb to the slab starts later; the spider's bite itself is unchanged).
  **Tests changed, and why (no tolerance loosened):** `FallingTrapsTest.onlyForestZeroAndTheForestTwoApproachUseTheFallingTraps`
  became `theFallingTrapsAreTheTutorialsTheForestTwoApproachsAndTheTwoSpiderRoomStones` (a census: forest-1 now has two stones,
  still no branch); `Forest1RouteTest`'s teleporting geometry sweeps, which took the bat out, take the snail out too, and
  `FairyOffscreenTest` takes the snail out of the route room (both are about geometry or the fairy's cue; the snail fires
  along the lever's floor); the scripted routes of `Forest1RouteTest`, `Forest1ShelfSpiderTest` and `Forest1ClimbTest` now
  answer the snail as the mastered route does (`ScriptedAnswers`: jump a gob 24 px away, swing at a snail in reach) and hop
  the stump; `Forest1ClimbTest`'s fireball route is pinned per pause (10.77 s, and 13.32 s for a pause of 1.87 s or more on the
  second step, which meets the snail later and misses a lift), and its late-shot hero stops when the spider commits
  instead of walking into the locked pounce (walking in, a point-blank shot at 15 px missed it at one pause); one test leaves a
  key held from the previous case no longer (`droppingOffEitherPadEdge...`: a held Right walked the waiting hero into the
  snail's line). `RoomCardsTest`'s `GRANDFATHERED` lost `forest-1-spider` and `forest-1-climb`.
- **Why:** a room that asks one thing in 7 s reads as empty; a full room stays fair when each new thing is met in a pocket
  of its own and deaths at it are cheap.
- **Not verified:** how dense rooms feel to a first-time player and what they do to first learning (#135); the 96 px and
  the 6 s are authoring numbers, not measured on players.
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the wall jump is no longer a skill example of this rule; it was removed ([D121](#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)), and the branch climb is the skill the rule still names.

## D106. The forest snail: it looks ahead, holds a line and spits a slow gob; cross its ground in the reload (#329, #240, #398)

- **Status:** Accepted (author, 2026-11-19: the card, all thirteen recommendations of the Phase 1 proposal, and the art with the
  shell toned down to the spider's loudness). D105 is the room density rule of #499.
- **Decision:**
  - **Body.** One strip of eight 24×16 frames (`crawl1`, `crawl2`, `look`, `blink`, `draw`, `spit`, `rest`, `dead`) and a ninth
    cell holding the gob's two 8×8 wobble frames, 13 colours, 14 with the moon rim; a chestnut shell coiled in two turns with a
    dark groove and a cream whorl, a pale clay foot and neck, two eye stalks with pale tips; drawn about 14 px tall; no reserved
    hue. *Recoloured by #236 (2026-11-20): the danger family, a dark crimson `86101f` shell, `ff6b57` eye tips, a crimson gob;
    its body (D101) a dark dried umber, L 0.143 to 0.253.* Body hitbox `rect(1, 3, 20, 13)`. **Contact is harmless**: only the gob kills.
  - **Patrol:** 12 px/s inside its authored range (`offNeg`/`offPos`), a 0.8 s pause at each end (the `blink` frame), then it
    turns; it never leaves its range.
  - **Sight, ahead only:** a box from its front edge to 176 px ahead, from its floor line to 48 px above it, cut at the first
    solid at the gob's height (`Level.blocksObject`). It does not hear. Aware, it follows a hero who goes behind it with a turn
    after 0.4 s (behind it, the same box mirrored) and loses him after 1.5 s out of both. These clocks start with the notice and
    run on through the spit and the reload. It never chases: aware, it holds still and faces the hero.
  - **Notice, in body language (D100's pattern):** its stalks shoot up, pull in, shoot up, pull in (`look` 0.15 s, `blink`
    0.1 s, twice): 0.5 s, not scaled by the assist; its own call `snail_notice`. No mark, no shared sound.
  - **Firing line:** a 4 px band centred 7 px above its floor line, from its mouth to 176 px ahead, cut at the first solid. It
    winds up only when the hero's hitbox touches the line and its reload is done; a hero it sees above the line is watched
    (stalks up) and not shot at.
  - **Wind-up:** `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, sampled once: 0.8 s, 1.2 s with the assist; its facing locked,
    nothing the hero does stops it. Seen: the `draw` frame (reared, neck tall, throat swollen), a glow swelling at the mouth
    from 1 to 3 px, and pale specks born along the firing line and drawn into the mouth (40 a second), so the reach and the
    height read before the shot. Heard: `snail_windup` (`_long`).
  - **Spit and gob:** the `spit` frame for 0.15 s and `snail_spit`; the gob leaves the mouth at 120 px/s, straight and level, an
    authored 8×8 sprite of two wobble frames that sheds a drip every 12 px. Its 4×4 core kills through
    `player.collidedWithActor(false)`, swept every frame; the hit lands at the start of the snail's next frame, so a weapon that
    breaks the gob on the same frame wins. It ends at the first of: the hero, a solid face (it splats on the face), or 176 px out,
    where it falls at 588 px/s² and splats on the floor about 20 px further (or on a wall face it meets as it falls; one that
    left the room would splat at its edge, which the load check makes unreachable). Every end is seen (droplets thrown back and a smear
    that fades in 0.4 s) and heard (`snail_splat`), hit or miss (D93); no puddle, nothing lasting. It passes through one-way
    platforms, monsters (the spider too), bodies, decor, pickups and traps. One gob per snail; it is owned by the snail, with no
    allocation.
  - **Reload:** 2.4 s from the spit, harmless, not scaled by the assist (`rest` and `blink` alternate every 0.4 s, a slow
    swallow); then a full new wind-up for each shot. One shot every 3.2 s, the cadence of D105.
  - **Answers:** the sword (with the light spray of D65), a fireball, a thrown stone or torch and a stomp (the normal bounce)
    kill it in any state and leave its body (D101). Killed during the wind-up it fires nothing: the swelling gob pops on its
    lips, seen and heard. A gob already in the air flies on when its snail dies, and the snail's object stays until the gob ends
    even when its body is crumbled. Every weapon breaks the gob and flies on (`Breakable`): the sword's live box and a thrown stone
    break it apart, a fireball and a thrown torch burn it away with a puff of steam; the fireball is not spent. A weapon breaks
    what it visibly touches: the gob's drawn 8×6, not only its lethal core, since a fireball flies at the hero's chest and meets
    only the gob's top edge. The weapon loops test gobs before enemies (the sword in a pass of its own; a fireball or a throw
    in the same step before the enemy that spends or stops it), so a swing or a shot that also hits an enemy still breaks the
    gob it reached. The shell blocks nothing.
  - **Body (D101):** the empty shell rolled onto its back, its mouth open upward; the `dead` frame holds 0.3 s, then cross-fades
    over 0.6 s into `monster-snail-body.png`; it rocks (`RemainsSwing`), crumbles into shell and foot chips, burns, as the others.
  - **Room rules:** D3/D6 as for every enemy: a death or a revisit brings it back calm at its spawn with no gob in the air.
    Load-time checks (`Snail.problem`, on the 24×16 snail whatever the Tiled object's size): its range inside the room on floor
    without gaps; every firing line, from every 4 px of its range facing either way, ends on a solid face or on floor inside the
    room, stays below the camera's top, and crosses no standing place (the entrance body, the `RoomExit`, a `Checkpoint`),
    including the drop past its range. Met in play: no teaching room, no hint text (D100).
  - **Effects** on `KimeriaParticleSystem` only (`effects.SnailFx`, one per `Level`: pools of 64 and 112 from measured peaks of
    51 and 84; the body's crumble and burn in `RemainsFx`); the snail's strip with the gob's frames, and its decor body, are the
    only sprites.
- **Why:** the beetle and the spider are fights at close range; the snail is the first threat at a distance, and its decision is
  the approach: read its gaze (ahead only, cut by cover) and its rhythm (a 0.8 s warning, then 2.4 s of reload) and cross its
  ground then, or come from behind. Its gob is level at shin height, so a jump, a cut or cover always answers it, and a hero who
  reaches it is safe. Its warning shares the spider's grammar (a line drawn in pale particles before the act), so the two
  combine in one room without a new reading, and the gob never touches the spider, so each threat stays the one the player read.
- **Measured:** live frames outline 0.302 (`look`) to 0.339 (`draw`) at the 23 monster spawns of the three maps, both facings
  (active floor 0.28; the spider measures 0.300 to 0.331). The first concept measured 0.41 to 0.44 and read big and icon-like
  beside the spider, so the shell was toned down: softer browns, and its ink contour, with the moon rim, kept only on the top two
  rows of the shell, below which the shell's own light lip is its edge (without any rim the snail measured 0.222). The gob 0.298
  to 0.504 every 8 px along 176 px of line either side of each spawn. The decor body 0.091 to 0.157 on every floor top
  (`BODY_SWEEP`; ceiling 0.20). The pose differs from its closest live frame (`draw`) in 49.3 % (floor 25 %). Allocation
  (`AllocationBudgetTest.snailThroughTheRealLevel`): 0.2, 0.2 and 0.1 B/frame in 3 runs (ceiling 8).
- **Gates:** `SnailTest` (25: with a swing and a fireball that meet an enemy and a gob together, a gob through a spider, a
  falling gob on a wall, a gob out of the room), `SnailFxTest`, `RemainsTest` (the snail's case), `AllocationBudgetTest`, `check_contrast.py` (`Snail`,
  `Snail:gob` along every line, `Snail:body`).

## D107. The first-meeting clearance counts what can kill: a crumble support over a floor is not a lethal neighbour (#500, #499)

- **Status:** Accepted (author, 2026-11-19: the batch-2 design's decision 2 and, with it, the reward tree room).
  Gate built (`RoomCardsTest`). Revises D105's clearance and calm-room checks only; D69, D80 and the density band are unchanged.
- **Problem:** `RoomCardsTest` judged "lethal" by the registry's Beat kind, and `crumble-support` is a `hazard`. In
  `forest-1-tree` the rotten branches are the climb itself and never kill (D69, D80: a stop rides the hero down alive onto the
  floor), yet they stood 0 px from the first-met `branch-climb` and failed its 96 px clearance whatever else moved. The same
  rule failed `forest-1-traps`' escalator pocket against the falling platforms at x 96-224, which drop the hero 48 px onto the
  floor, and would have failed a `reward` room's "nothing lethal" for the same rotten branches.
- **Decision:** (1) a `FallingPlatform` (element `crumble-support`, any skin) counts as lethal only when what lies under it is
  lethal: no solid collision beneath its span (a pit). Over a floor it carries the hero down alive and so is no neighbour that
  can kill; the rotten log over the pit in `forest-1-traps` (id 37) still counts. (2) An object that is part of the first-met
  skill's own geometry (a `skin=branch` object for `branch-climb`: the rotten branches are branches like the sound ones) is not
  its own neighbour. The relief of (1) also decides whether a `rest` or `reward` room "holds nothing lethal". What the
  excluded content carries: no lethal danger in that placement; a support over a pit, a monster, a trap or any other hazard
  stays counted, and the beats and the band are untouched.
- **Gate:** `RoomCardsTest`: `Placed.carriesNoDeath`, set from the map by `floorUnder`; synthetic cases for support over a floor
  (not counted), over a pit (counted), the skill's own geometry (not its own neighbour, another object still is) and a reward
  room (a support over a floor passes, over a pit or mixed fails); `onTheShippedMapsOnlyTheSupportsOverAFloorCarryNoDeath` pins
  the shipped supports.
- **Also in this batch (the density rework of [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), cards approved 2026-11-19):** `forest-1-mob`,
  `forest-1-deadfall`, `forest-1-bramble` and `forest-1-hive` gained beats (ROOMS.md, "Reworked under D105, batch 2");
  `forest-1-tree` became forest-1's one `reward` room (the beetle left, nothing lethal added, the level's end stays on the
  crown); `GRANDFATHERED` is empty (ceiling 0) and `FIRST_MEETING_GRANDFATHERED` lost `forest-1-mob`, `forest-1-deadfall` and
  `forest-1-tree`. **A touch trap whose trigger lies outside its lethal band** (only the deadfall, D88; superseded by [D109](#d109-a-skills-first-meeting-has-a-pocket-in-view-and-calm-and-the-false-honey-fungus-has-a-trip-and-stand-pocket-500-499), which adds the false honey fungus and a measured condition) has a trip-and-stand
  pocket on its trigger (`DeadfallTrap.phase()`, acting `SWING`); a trap whose trigger is the lethal spot has none.
  `forest-1-traps`' escalator pocket now passes (`forest1TrapsTheEscalator`); the room stays on the first-meeting list for its
  puffball.
- **Not verified:** how the reworked rooms feel to a first-time player (#135); the thresholds are authoring numbers.

## D108. The Forest parallax layers are read and drawn by the game: scenery apart from the play layer, a foreground per room ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236))

- **Status:** Accepted (author, 2026-11-24). Built in forest-1 (2026-11-19) from the card "Forest look and parallax layers" in
  [ART_DIRECTION.md](ART_DIRECTION.md); the card and this number waited for the author's approval ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)), given on 2026-11-24.
- **Problem:** `TiledMapData` merged every tile layer into one play grid and had no notion of parallax, offsets, opacity or a second tileset,
  so a layered night forest could not exist in the game.
- **Decision:** (1) a tile layer is *scenery* when it has a `parallaxx` or `parallaxy` attribute or the layer property `scenery=true`; scenery
  is read apart (`SceneryLayer`: factors, offsets, opacity, `driftx`, `wrapx`, regions resolved at load) and never feeds collision or the
  play layer; (2) the foreground is an object group per room (`foreground-<room>`, `roomx`, tile objects relative to the room, factor 1.6),
  drawn only in that room; (3) the maths is the card's, in whole pixels as Java's `Math.round` (half up): `x - round(f * (camX - originX))` and
  `(y - originY) - round(f * (camTop - originY))` (neither rounded since D154), `originX` 0 for a map-wide layer and the room's x for the foreground, `originY` the room's
  floor camera top; clouds drift by accumulated time, not by the camera; the moon is a factor-0 layer; (4) draw order: scenery, play layer,
  objects and hero, fairy, foreground, HUD; (5) a layer is only as wide as its factor needs; (6) forest-1 uses the terrain sketch as its own
  play tileset (`ForestTerrain.tsx`); forest-0, forest-2 and other worlds keep theirs (forest-0 and forest-2: superseded by D112); (7) the parser is strict: a foreground group needs
  `roomx` and must be named `foreground-<room name>` for a `Room` object at that x, a flipped or rotated scenery cell is refused, the
  factors are doubles (the mock's 0.15, not a float's), and a foreground `y` is in map coordinates (the floor camera top is too; every forest
  room lies at y 0); (8) cost: the installer leaves the cell of a fully transparent tile empty (no draw), `forest-fg` is a Tiled collection
  whose tiles are sub-rectangles of one packed sheet (896 x 1696), the cull rectangle is the view plus one tile (the shake moves the camera
  up to 1.5 px after `visibleWorldRect`), the batch holds 8191 sprites (the libGDX maximum); a frame of `forest-1-mob` with the 640 px view
  went from 4 198 region draws and 15 texture switches to 3 187 and 9 (800 px view: 4 866 and 21 to 3 698 and 9), measured through `NoopBatch`
  with `ParallaxRenderer` alone (play layer, objects and the HUD not counted); (9) the clouds drift with game time (`Level.update`) by a fractional, unsnapped offset (the world is drawn at screen resolution, so the drift glides; the camera parallax stayed whole pixels until D154), the two copies `wrapx` apart so the seam stays closed: they
  stop in the pause, a room fade and after black in a death fade, and slow with the death slow motion; "map-wide layers never jump at a
  room change" holds while the rooms share a floor camera top (`everyForestRoomSharesOneFloorCameraTop`).
- **Gate:** `TiledMapParallaxTest` (the split, factors, foreground groups), `ParallaxRendererTest` (the maths, unsnapped since D154, per-room origin,
  cloud drift, the moon, draw order in a real frame, the cull slack, the batch colour, the shared floor camera top), `AllocationBudgetTest.forest1ParallaxLayersAndForeground` (0.0 B/frame, ceiling 8),
  `python3 tools/parallax_mock.py --check --game` (`validateParallax`: rule B and cover time of every room with a foreground,
  against the game map), `tools/test_parallax_game.py` (the installed map equals what the installer writes).
- **What changed on the way:** `forest-1-mob` (reworked by #507) put a red mob, a falling branch and an explosive stump over the sketch's tall
  pieces, so its foreground lost `rise-trunk` and moved the reeds and the fern to the room's ends (card, "Calm room"). The buried right-edge
  ground tile (`ground-buried-r`, id 72) had a transparent bottom-right pixel that cut the deep soil's top: filled. `check_contrast.py` reads
  the play layer by name (and fails without it) and the sheet and column count of each map's first tileset, and now composites what the
  game draws behind each sprite: the flat colour, the scenery layers at every steady camera x where the placement is on screen (4 px apart,
  clouds at 8 drift phases where they can show) and the play layer; every sprite now passes the tiers over that real background (D108 update).
- **Left open when this was written, since settled ([#640](https://github.com/jlogicgames/edgard_in_kimeria/issues/640), closed):** a shared skill
  (`.agents/skills`) and the STYLE_SYSTEM rows beyond the one added here; the draw-call budget measured on a phone; approval by the author.
  **Update 2026-11-26:** the skill is `kimeria-parallax`, named in the STYLE_SYSTEM "Parallax layers" row, and the parallax sheets have
  checked categories in `tools/sprite_layouts.py`; the author approved the card and this number on 2026-11-24; the draw-call budget measured
  on a phone is **Cancelled (D61): will not be implemented** (author, 2026-11-25). The spirit-light hues are chosen with their stages
  (Steppe [#651](https://github.com/jlogicgames/edgard_in_kimeria/issues/651), Castle [#652](https://github.com/jlogicgames/edgard_in_kimeria/issues/652)).

- **Update 2026-11-20, author decision: the decor tier is relative to the composited background (D76 amended).** The absolute ink floor of D76
  (no decor pixel under OKLab L 0.30, `INK_L_MAX`) is dropped from `check_contrast.py`. It carried one thing: keeping decor off black ink
  contours over the flat navy `2c3f66` (L 0.37), where a near-black outline is loud. It no longer applies because the new Forest ground is
  itself near black (L about 0.035): over it any colour at or above L 0.30 is at least 0.27 away, past the 0.20 ceiling, so the floor made decor
  impossible there. Kept unchanged: outline at most 0.20, body 0.08 to 0.20 against the real composited background at every camera (the 0.08 floor keeps
  decor visible), p90 chroma at most 0.10; the active and background tiers are untouched. `test_check_contrast.py`: a dark decor on a dark ground
  passes, a too bright one fails, one under the 0.08 body floor fails. The remains (beetle, spider, snail) and the bush were re-darkened (palette x0.45 and x0.22 of the old plum and grey-green,
  chips of `BeetleFx`, `SpiderFx`, `SnailFx` follow); results and what still fails are in ART_DIRECTION, open items.
- **Update 2026-11-20 (D108): a monster body is measured only where it can lie.** `BODY_SWEEP` used to stand every body on every floor
  top of every map: cream terrain tops, the lilac sky behind ledges, forest-2's light tiles, rooms where that monster never appears. A body
  (D101) exists only where its monster is killed, and `fall` drops it straight down (`velocity.x = 0`) to the first floor under it or removes
  it below the room. So `check_contrast.py` (`body_spots`) now derives the spots from the placements: a beetle or a snail along its authored
  range on the range's floor (the load checks keep that range on floor without gaps; the notice hop and the flip land there); a spider along
  each floor leg widened by `Spider.POUNCE_REACH` while authored floor stays under its whole body (#497) and, since #594 (D120's
  update), no solid is in its way, and from every wall pose and every
  thread pose, set on the open side as `Spider.die` does and dropped to the first collision box below. The positions removed carry nothing
  for the gate: no body can lie there. A new placement is swept with no edit (`test_check_contrast.py`, a newly placed monster's route).
  The remains were then repainted by tone role (not a uniform multiply): the beetle a dusky indigo (L 0.176 to 0.242), the spider and
  the snail a dark dried umber (L 0.143 to 0.253, hue 50; a cool hue cannot clear the blue night forest behind the forest-1 ledges by 0.08).
  All three pass at every spot (outline at most 0.181, body 0.097 to 0.177). The bush was repainted to a slate with a lighter foot row
  and passes at every placement. It first failed at forest-2 x 1040, in front of the third-party cliff tiles (#189): the background there
  averaged L 0.453, while forest-1's bushes stand on L 0.037, and no palette meets both. The placement was fixed, not the palette: bush id 132
  moved x 1040 to 1060, off those tiles (still on the ground floor, clear of traps, pickups and exits); measured outline 0.156, body 0.147
  there. The threshold is unchanged; `validateContrast` passes. The gate was also hardened: `body_spots` fails when a falling platform,
  escalator, deadfall or quicksand lies in a monster's range or drop column (it reads static collisions only); a placed monster kind
  with no measured body fails; a map with more than one non-scenery tile layer fails (the game overwrites layer by layer, last wins); the 128 px body camera step
  is enough because a 4 px sweep gave identical results for every kind and map (measured).

- **Update ([#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571), 2026-11-21, [D117](#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21)):** the monster bodies are no longer held in the decor band
  (outline 0.08 to 0.20): they keep their live palette and are measured as active at every spot of `BODY_SWEEP`.

- **Update 2026-11-21 ([D120](#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21)): the depth palette.** The foreground's one neutral near-black palette (`030303` with a blue moon rim) gives way to dark real colours (leaf green, a bark brown on
  the wood pieces, a grey-green moon rim), and mid, grove and far are no longer one near-black blue: each is lighter, bluer and greyer than the
  layer in front of it. Targets and measurements in D120; the maths, the draw order and the gates are unchanged.

## D109. A skill's first meeting has a pocket in view and calm, and the false honey fungus has a trip-and-stand pocket (#500, #499)

- **Status:** Accepted (author, 2026-11-20: decisions 1 and 2 of the batch-4 design). Gate built (`FirstMeetingPocketTest.skillPocket`, new
  signals in `signals`). Extends D105's first-meeting pocket; the band and the clearance are unchanged.
- **Problem:** D105 asks a first meeting's pocket to show the new element "in view and acting". A wall jump is geometry and never acts, so
  `forest-walls`, whose first wall stood inside a YellowMob's patrol, had no pocket to pin; and the false honey fungus, a touch trap
  whose trigger zone reaches 64 px beyond its 24 px cloud, was excluded with the stump and the Bomb by a line that said "only the
  deadfall" (D105, ROOMS.md).
- **Decision:** (1) *A skill's pocket* is a spot where the whole first obstacle lies inside the camera view and no enemy, hazard or trap of the room stirs during
  the wait (`skillPocket`: the hero stands 12 s, is never hit, the climbable `Wall` block at the card's geometry x is inside the view every
  frame, and no enemy, hazard or trap changes position, state or phase). It replaces "seen acting" for a skill only. (2) *A touch trap whose trigger lies outside its lethal
  band* has a trip-and-stand pocket. The condition is measured, so no trap is excluded by name (author, 2026-11-20): the deadfall (D88), the false honey fungus (D63) and the thorn root and tuft meet it, while the exploding stump and root and the Bomb, whose trigger lies inside their blast, do not and still have no pocket. At the fungus the hero stands in its zone short of the cloud, sees it swell and burst (`FungusTrap.state()`, acting `BURST`) and is never touched. What the exemption carries: nothing is excused; each pocket is a measured, pinned test.
- **Applied in batch 4 (cards approved 2026-11-20):** `forest-entry` (the YellowMob behind a 32 px cover; Bat 41 moved to x 352; the two known Bats
  stay in view from the pocket, 112 px away, as in the fissure room), `forest-walls` (the wall jump met alone, YellowMob moved to x 1040) and
  `forest-canopy` (Bat 65 removed). `forest-entry`, `forest-walls` and `forest-canopy` left `FIRST_MEETING_GRANDFATHERED` (the list is now empty, ceiling 0, with batch 3, D110). Details and measured times: ROOMS.md, "Reworked under D105, batch 4". The trip-and-stand condition is measured, not a list (`FirstMeetingPocketTest.tripAndStand`, asserted from the map by both pocket tests; the stump and the root fail it): the trigger reaches at least a hero's body width (16 px) past the lethal band and the pocket stands at least that clear of it; the deadfall and the fungus are the members today. The skill pocket also fails when any enemy, hazard or trap of the room (enemies, lethal hazards, deadfalls, fungus, falling, exploding and thorn traps, puffballs) changes position, state or phase (`aSkillPocketTooFarFromTheWallFails`).
- **Found in the build:** the thorn vine, now beat 3 of `forest-canopy`, had a cheapest death at **6.45 s**, not the estimated 5 s (that was the
  mastered hero's arrival), over D105's 6 s. The gate was not loosened: the vine's `phase` went from 0 to 2.77 s (scanned 0 to 4.4 s), which makes
  the cheapest death **5.93 s** with the mastered route unchanged (9.48 s, no wait). The vine is in view for 4.90 s (more than its 4.5 s period) before the
  mastered hero can reach it, so a first-timer sees it swing (D84). The cost: the slack before the vine hits a late walker fell from 0.85 s to **0.6 s**
  (held 0 to 35 frames passes; at phase 2.9 it would be 0.45 s with a 5.80 s retry, at 2.7 0.65 s with a 6.00 s retry). It is no gotcha: the mastered hero
  needs no wait at all, so the 0.6 s is margin on a route that never stops, a first-timer is not killed by arriving on time, he is killed only by arriving
  0.6 s or more late and then sees the swing, and the coin route (the only one with waits, near Bat 41 in `forest-entry`) is another room. `forest-canopy` left the list too.
- **Not verified:** how the reworked rooms feel to a first-time player (#135).
- **Update (playtest 2, [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563), 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)):** the wall-jump skill pocket went with the wall jump, removed by [D121](#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21); a skill that remains (the branch climb) keeps this pocket rule, and `skillPocket` now finds a wall or a one-way branch at the card's geometry x.

## D110. forest-1's trap course is split in two: the escalators and the puffball each get a room, and the course loses a tuft and a lever pair (#500, #499)

- **Status:** Accepted (author, 2026-11-20: batch 3 of [#500](https://github.com/jlogicgames/edgard_in_kimeria/issues/500), option A, the room named `forest-1-escalators`). Built; revises D58's "the course is not split" (which the D72 audit of 2026-11-16 had already asked to revisit) and D68's guard-room start (see its Update).
- **Problem:** `forest-1-traps` was the densest room in the game (8 beats in 12.27 s, 1.53 s per beat) with a 12.73 s retry at the log, and the puffball was beat 7 at x 944, 0 px from the second RedMob's patrol. In place, the puffball could not be met within a 6 s retry without sharing the screen with the escalators (D72: the only unknown on screen), and the 384 px of floor between the wall and the pit fit at most three of the tuft, RedMob, puffball and log with a 96 px clearance. A room of 4 beats in about 5.6 s with both escalators would have been 1.4 s per beat, under D105's 1.5 s floor.
- **Decision:** the room splits at x 640 into two rooms of exactly one screen (640 px = the camera's view, so the puffball is never in view from the escalators and the whole course is in view on entering): `forest-1-escalators` (x 0-640: the falling platforms, the running escalators, the lever and its wall) and `forest-1-traps` (x 640-1280: the puffball, the RedMob 38, the rotten log over the pit). Removed: lever 33 and its overhead escalator 34 (a repeat with no role: it ran above the hero's body and nothing needed it, as the lever-and-torch pair #375 removed) and thorn tuft 35 (a reskin of a known element; forest-1 keeps one in `forest-1-spider`). Moved: the puffball 36 from x 944 to 768 with `phase` 0 to 3.4, the RedMob 38 from x 864 to 928, two bushes. No other room moved; forest-1 has 12 rooms and the game 23. The seam is drawn and solid: walls at x 624-640 and 640-656, the floor cut at x 640, the seam tiles (Background columns 39 and 40) copied value for value from the art-era seam columns 219 and 220 (column 80's top cap tile 105 shows a layer edge above the room, which D108's look check refuses). **The foreground (D108):** the old room's one `foreground-forest-1-traps` group was split with the room: the pieces left of x 600 became `foreground-forest-1-escalators` (`roomx` 0) and the others `foreground-forest-1-traps` (`roomx` 640, x moved 640 to the left); the art's `edge-leaves` and `edge-fern` (with their feet) stood at x 1568 and 1600, where the old room's camera carried them to the room's end; they are placed at x 560 and 592 in the traps group so they frame the 640 px room's right edge the same way. `tools/parallax_game.py` writes both (`ESCALATORS_FOREGROUND`, `TRAPS_FOREGROUND`); `parallax_mock.py --check --game` passes rule B and the look check for both rooms.
- **The puffball's first sight (D84: no gotcha):** its clock starts at the room's entry, so with `phase` 3.4 (period 4: calm 0-2.2, swell 2.2-3.0, cloud 3.0-4.0) the cloud is out at the entry, sinks at 0.6 s, the straight walker is in its column at 0.8 to 1.13 s in the calm with no wait, a hero who waits sees the swell at 2.8 s and the next cloud at 3.6 s (measured, `Forest1TrapsTest.thePuffballIsOutAtTheEntrySinksBeforeTheWalkerArrivesAndSwellsBeforeItsNextCloud`). The rejected alternative, a cloud that meets the straight walker, is a deterministic first death as in the guard room (D68), which D84 forbids at a first meeting.
- **Measured (scripted hero, pinned within 0.1 s):** `forest-1-escalators` 5.48 s (3 beats, 1.83 s per beat); `forest-1-traps` 6.00 s (3 beats, 2.00 s per beat), the death at the log 6.47 s after the entrance (`Forest1TrapsTest`). Both pockets are in `FirstMeetingPocketTest` (`forest1EscalatorsTheEscalator` x 240, `forest1TrapsThePuffball` x 744, acting `CLOUD`), which needed a `Puffball` line in `signals()`: the puffball neither moves nor acts, so nothing would show `CLOUD`.
- **Allocation (`AllocationBudgetTest`, 3 isolated runs, no ceiling raised):** the trap course 544.3, 328.3, 328.3 B/frame under its unchanged ceiling 665; the new escalator room 536.0, 320.0, 320.0 B/frame (its scene `forest1EscalatorsRoom`, ceiling 620 = highest run 536.0 + about 16 %, the same as the other forest-1 room ceilings); the guard room 544.0, 232.0, 232.0 (guard awake 544.0, 328.0, 328.0) under its unchanged 1,280.
- **Gate:** `FIRST_MEETING_GRANDFATHERED` lost `forest-1-traps` and `forest-1-guard` (5 to 3 entries: `forest-entry`, `forest-walls`, `forest-canopy` remain); `RoomCardsTest` counts 23 rooms. `Forest1TrapsTest` lost its tuft tests (the tuft's mechanics stay covered by `ProximityTrapsTest` and `Forest1SpiderTest`) and gained the census of the split course, the seam, the first-sight facts and the pinned route and retry. The tests that walk `forest-1` by room index (`enterNextRoom`, `roomOf`) were re-indexed, none relaxed; the one changed assertion is D68's 140 to 117 px (its Update).
- **Not verified:** how the split course feels to a first-time player (#135); the thresholds are authoring numbers.

## D111. Look up and down are removed: the camera no longer pans for a look (D25, D29 superseded) ([#513](https://github.com/jlogicgames/edgard_in_kimeria/issues/513))

- **Status:** Decided by the author, 2026-11-20. Supersedes D25 (standing look) and D29 (the outline yields to the look); their text stays as the record.
  Amended by [D154](#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111) (2026-11-27): the follow camera has an upward slack and an ease; its range is unchanged.
- **Decision:** Holding Up or Down while standing still no longer shows a head pose or pans the camera (100 px up, 150 px down, after 0.3 s or 1 s by a target). `LookAround`, the `LOOK_UP` and `LOOK_DOWN` states and clips, `GameplayInput.lookDirection` and the look sentence of `ABOUT_BODY` and `ABOUT_BODY_LEFT_HANDED` (all five catalogs, a pure deletion) are gone. Up and Down keep every other use: ladders, Up/Down + Action to pick up and put down, the touch stick, menus. The camera is the ordinary follow camera clamped to the room (`Player.cameraTarget`).
- **Why:** No puzzle, hint or room needs the look. The Forest parallax (D108) is built for the floor camera, and a 100 to 150 px pan moved every layer far past the art and the `parallax_mock.py` check; the author chose to drop the feature rather than keep fixing its interaction with the parallax.
- **Hero frames:** the clips `LOOK_UP` and `LOOK_DOWN` (D79, 1 frame each) are removed from `Player`. The look frames (`r.look1`, `r.look2` and the left pair, sheet row 5) were first left in the grid and the sheets; a follow-up change removed them: the `look` clip left `HERO_CLIPS` (`tools/sprite_layouts.py`), the hero sheets went from 15 to 14 rows (960 to 896 px), and every later row moved up by one (clamber 6 to 5, hit 7 to 6, appear 8 to 7, disappear 9 to 8, carry idle 10 to 9, carry run 11 to 10, throw 12 to 11, land 13 to 12, pull 14 to 13) in `Player`, `HeroFrameTest`, `SpriteSheetContractsTest` and the contrast gate's carry-idle crop.
- **Vertical parallax:** the camera top still changes. A forest room is 368 px tall and the view 360 px, so `Player.cameraTarget` keeps the top between the room top (hero standing high, above y 256) and `FallingTrapLayout.floorCameraTop` (room bottom minus the view, 8 px lower, hero on the floor), and a room change pans it. So the vertical parallax code (`ParallaxRenderer`, factor 1 on `parallaxy`) stays; only the look-sized ranges went: `parallax_mock.py` lost `LOOK_PLAN`, the camera-top sweep (-100 to 158), the look frames and GIF and `check_look` (visible layer edges and open ground at the look tops), keeping rule B, the cover time and the exclusions at the steady camera. The bleed art drawn for the look range was trimmed by the follow-up change, so no gap is left untracked: the bleed a layer of factor f needs over the camera top's 0 to 8 px is at most 8 f plus the shake's 1.5 (1 + f) px (12.8 + 2.4 px at the foreground's 1.6, none for the play layer; the shake, at most `ScreenShake.LEVER_AMPLITUDE_PX` and `STONE_AMPLITUDE_PX` of 1.5 px, is clamped to the room, so counting it is conservative), and every layer keeps one tile row (16 px) of margin. `play-above` 7 to 1 row (`offsety` -112 to -16), the deep soil 10 to 1 row (`deep-2` pieces removed from the terrain grid, tile ids unchanged), `mid` from 30 to 25 rows (`offsety` -48 to -16), `far` 18 to 17, `grove` 21 to 19, the sky and the other factor-0 layers 33 to 24 rows, foreground `-top` pieces 12 to 2 rows, `-foot` pieces 16 to 1 row, the `edge-*` pieces 15 and 13 to 4 rows (their feet removed). `parallax_mock.py --check` gained `check_bleed` (a cut edge or a missing `-top`, `-foot`, `play-above`, `play-below` or strip layer at any camera top 0 to 8, with the shake; `BleedCheckTest` removes each in turn and the check fails). Measured: the frames of the three game rooms at camera tops 0 to 8 (63 frames) are pixel-identical before and after; the shipped assets shrank from 310 to 233 KB (`forest-fg.png` 92 to 55, `forest-1.tmx` 154 to 115, the hero sheets 13 to 12, the mid strip 26 to 25) and the art sources (grids, exports, mocks) by about 1 MB. The stale look previews (`preview-*-up.png`, `preview-*-down.png`) are deleted.
- **Gate:** `AllocationBudgetTest.forest1ParallaxLayersAndForeground` now sweeps the camera top 0 to 8; `ParallaxRendererTest` pins the shift at 0 and 8; `DirectionalActionsTest` keeps the Up + Action lever and the touch pickup tests, and drops the look tests; `LookAroundTest` is deleted. No other assertion was changed in that change. The follow-up that trimmed the bleed changed three pins of `TiledMapParallaxTest` to the new art (shipped geometry, not tolerances): `mid` `offsety` -48 to -16, `play-above` `offsety` -112 to -16, `play-below` 10 to 1 rows; and `HeroFrameTest` and `SpriteSheetContractsTest` follow the hero sheet's 14 rows.

## D112. forest-0 and forest-2 take the Forest look, and the third-party terrain sheet is retired ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236))

- **Status:** Accepted (author, 2026-11-24); proposed 2026-11-20 with D108 ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)); the canopy clumps and the recolours below
  waited for the author's look like the rest of the card.
- **Problem:** forest-0 (6 rooms) and forest-2 (5 rooms) still drew the flat `2c3f66` and the third-party `Tileset.png`: two games side by
  side, a seam through the ground at every room edge (the blocks' outlined ends met there) and a straw rope, the grab cue's colour, over
  every room-edge wall.
- **Decision:** (1) `tools/parallax_game.py` installs the layers of D108 into all three forest maps (sky, stars, moon, clouds, far, grove,
  mid, `play-above`, `play-below`, the buried bottom row) and `ForestTerrain.tsx` as their play tileset; (2) `retile` changes only which
  tile a drawn cell shows, never whether it is drawn (collision and `CollisionVisibilityTest` read that): a ground tile takes its left,
  middle or right column from its neighbours, keeping its authored row, so floors meeting at a room edge read as one; the rope column over
  a `Wall` becomes soil like the other walls (lit top where open air is above it: a short wall in `forest-walls` can be stood on), and a
  slab tile with a floor top on both sides (forest-2, x 1520) becomes the floor's top (a slab lip over a block keeps its caps). The lit
  lip means "stand here", so a drawn cell with no solid collision never carries it: forest-2's 91 rock cells that are scenery (the ruin
  at the entry, cols 1 to 9, and the mounds) draw new back-rock tiles (`back-*` in `terrain.grid`: the boulder and slope drawings with the
  straw lip and the moss in the rock's own tones), and its 20 ground tops with no collision (the floating blocks, the block over the
  stone) show the soil body. forest-0 and forest-1 have no such cell. This also removes forest-1's ropes; its walls stay, so the hero
  can still clamber on them; (3) every room of forest-0 and forest-2 (and, since 2026-11-20, forest-1) has a `foreground-<room>` group, each piece kept only where the room
  passes rule B and the cover time with everything placed before it (lists in `parallax_game.py`); the boss roams its arena, so
  `parallax_mock.py` protects the whole arena above the floor and the boss room keeps low clumps and reeds outside it; (4) the checks know
  rooms narrower than the view (`forest-0-lever` 576 px, `forest-walls` 544 px, `forest-boss` 448 px): one camera, centred as
  `Player.cameraTarget` does (`parallax_mock.room_cameras`, `check_contrast.Scene.cameras`), and the last room's route ends at its right
  wall; (5) the hanging vines (#239) hang in front of a dark canopy clump of the play layer (`canopy-*` in `terrain.grid`, no collision,
  over the room top in `forest-0-platform` and `forest-canopy`): in front of the moving sky no vine colour stays decor (outline 0.315 at best,
  over the moon and the clouds, 0.43 over a mid trunk), in front of the clump one does; `check_tiled_links.py` does not let a stone's lip
  hang from a canopy cell; (6) `Tileset.png` and `Forest.tsx` are deleted. What the maps drew from them: the terrain tiles (ground, slab,
  ledge, boulder, slope) were already redrawn in `terrain.grid` (the sheet the game loaded since D108 for forest-1); the 24 non-empty
  prop tiles (village sign, bare trees, ochre tufts) are copied pixel for pixel into `terrain.grid` (`prop-<id>`, #189), so the exported
  sheet was identical before the canopy and back-rock tiles were added.
- **Measured over the new layers (`check_contrast.py`, every placement and camera):** recoloured in OKLab, hue and tone roles kept: the
  crown (L x0.55) outline 0.036 to 0.184, body 0.144 to 0.190 (was 0.302 and 0.385); the look-alike (L x0.55 - 0.10) 0.157 and 0.145 (was
  0.413 and 0.475); the trunk (L - 0.07, chroma x0.3) 0.072 to 0.170 and 0.090 to 0.189 (was 0.222 and 0.237), forest-1's trunks included;
  the vine (L x0.6) 0.120 and 0.139 over the clump (was 0.428 and 0.457); the beetle body to the spider's and snail's dried umber (hue 1.0
  rad, chroma 0.045, L kept), body 0.094 to 0.175 (was 0.034 over forest-2's grove spruces; `BeetleFx.SHELL_CHIPS` follow). The bat and
  mushroom pickups get the moon rim (D92: an active outline under 0.28 carries it), outline 0.375 and 0.390 at worst (was 0.151 and
  0.057 over their halo on near black). Three forest-2 bushes in front of the third-party ochre tufts moved off them as in D108 (x 400 to
  432, 768 to 816, 1800 to 1808), body at most 0.198. No threshold changed. Rule B: 0 covered objects in 14 rooms, the hero hidden 0.00 s.
- **Gate:** `validateContrast`, `validateParallax` (`--check --game`, now 14 rooms), `tools/test_parallax_game.py` (every map is what the
  installer writes, every forest-0 and forest-2 room has a foreground, `retile` and the narrow-room camera), `TiledMapParallaxTest`.
- **Since D114:** `retile` also gives the blocks faces, an underside, inner corners at a wall's foot and soil variants; a top under a wall
  is no longer drawn with the straw (it shows the wall foot), the rest of this decision is unchanged.
- **Update 2026-11-27 ([#607](https://github.com/jlogicgames/edgard_in_kimeria/issues/607), playtest 3):** a scenery shape ends in no
  vertical edge. The back boulder is a mound with sloping sides, the entry ruin slopes down to the floor (new `ruin-*` tiles), and the
  third-party wide tile bush is replaced by the `Decor` bush ([ART_DIRECTION](ART_DIRECTION.md), "Forest look and parallax layers").
  The back rock now fills 101 cells (91 above), the ruin over columns 1 to 12.

## D113. The foreground takes big near pieces, drawn by hand ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236))

- **Status:** Accepted (author, 2026-11-24); proposed 2026-11-21 with D108 and D112 ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)); the look waited for
  the author like the rest of the card; the author accepted the copy-only `stamp.py` on 2026-11-21 (below).
- **Problem:** the author asked for a foreground that reads as right in front of the camera: big, dark shapes (Hollow Knight, Dead Cells),
  not the thin strands and small clumps of `fg.grid`. The earlier big pieces (`trunk-near`, `rise-trunk`) read as flat black slabs. Two
  first sets were rejected in review: one made by a script (polygons and seeded strokes, then a Gaussian blur: code-generated scenery and a
  Gaussian blur; its root bank lay under the floor line, its mound read as spiky balls, its fern as a smeared block, its trunk as a tube),
  then one built from copies of a single hard-edged lens leaf (the canopy's hanging ovals read as stones under forest-0-platform's
  falling-stone hint, the bush as black eggs or boulders by the floor, the fern's pinnae were placed by a loop and a size rule).
- **Decision:** (1) three pieces in `art/parallax/forest/fg.grid`, after the old ones (their tile ids and the mocks unchanged): `near-canopy`
  224x112, `near-fern` 224x128 and `near-sprig` 128x112, all hanging from the top edge with a `-top`. How they are made, in
  `art/parallax/forest/near/`: three leaves typed row by row (`leaf-broad.txt` 40x29, tilted down to the left; `leaf-small.txt` 32x19,
  turned right; `leaf-edge.txt` 16x37, seen edge-on), each with a body gradient `a`, `k`, `l` toward the moon and soft edges of two or
  three typed outer steps with dither (`h`, `g`, a dithered `i` away from the moon; `m`, `e`, a dithered `j` toward it), no dark outline;
  fern pinnae in three sizes (`pinna.txt`) and a rachis (`rachis.txt`), typed: each fern frond has its own continuous stem glyph
  (`f1` to `f4`, author 2026-11-21: "the stem is broken in several places, that is not natural"), drooping 1 px sideways every 8 to 14
  rows, one way per frond, thinning to a tip; the sprig's stalk uses the short pieces `r20`, `r10`, `r5`. The placement lists
  (`canopy.spec`, `fern.spec`, `sprig.spec`) are typed too: every leaf, pinna and stem has its own line, with irregular spacing, sizes and
  gaps; each fern pinna sits on its own row of its stem, and the fronds differ in length (y 65 to 111), droop (two left, two right) and
  pinna density (5 to 11 px apart, big near the top and smaller toward the tip). `stamp.py` copies the typed
  characters onto a canvas at those positions (the later in front; a back leaf is the same leaf through the palette swap `a k l` to
  `k l m`; a soft edge `g` or `h` landing on an opaque leaf becomes that leaf's dark edge `a`, an `i` or `j` there leaves it as it is,
  so overlaps leave no see-through holes) and slices the canvas into the piece and its `-top`; it draws no shape, adds no noise, applies
  no filter. Its output replaces everything after the near-pieces comment at the end of `fg.grid`. The author accepted this copy-only stamp
  on 2026-11-21 (it is not a shape generator); without it the same rows would be pasted by hand. A trunk and a bush were drawn and dropped (a striped tube; a
  pile of eggs); (2) the rooms of all three forest maps were recomposed (`tools/parallax_game.py`): a big top mass in the start corner
  (canopy and fern in turn) and another in the end corner right of the moon at the last camera (the sprig where only it fits); the 7
  rooms with a falling or thrown stone (forest-0-platform and -stone, forest-1-spider, -climb, -hive and -deadfall, forest-canopy) take no
  canopy. Each piece was kept only where the room still passes rule B and the cover time with everything placed before it, with at least
  a fifth (canopy, fern) or 0.3 (sprig) of it on screen over the room at the first or last camera; one earlier curtain or the reeds stay
  beside them, forest-0-lever keeps its broad-leaf clump (the first room needs a standing piece with a `-foot` for `BleedCheckTest`) and
  the boss room its reeds; (3) the tests follow the pieces (`TiledMapParallaxTest`: the mob room's and the escalators' canopies at x -88,
  the traps room's at 540 and its fern; `test_parallax_game`: the mob room's canopy lowered over the red mob must fail). No threshold or
  rule changed.
- **Measured:** `parallax_mock.py --check --game`: 23 rooms, 0 covered objects, the hero standing hidden at 0 box x, hidden at most 0.00 s
  on the floor and at the jump apex, no visible layer edge. `forest-fg.png` grows from 896x832 to 896x1072 px and from 54 710 to
  68 158 bytes (+13 448).
- **Gate:** `validateParallax`, `tools/test_parallax_game.py`, `TiledMapParallaxTest`, `validateContrast`.
- **Update 2026-11-25 ([D143](#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25), [#597](https://github.com/jlogicgames/edgard_in_kimeria/issues/597)):** a nearer depth in front of these pieces, giant blurred leaves in their own faster group. The near
  pieces stay as built, sharp; D143 allows a Gaussian blur for the giant leaves only. `forest-fg.png` is now 896x1600 px.
- **Update 2026-11-27 ([D153](#d153-the-middle-of-a-long-forest-room-is-not-left-empty-spread-hanging-pieces-and-rising-stems-664-2026-11-27-amends-d113), [#664](https://github.com/jlogicgames/edgard_in_kimeria/issues/664)):** long rooms take pieces between their ends too, and the rule that a
  room with a stone takes no canopy is now gated.

## D114. Terrain blocks get faces, an underside and soil variants ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236))

- **Status:** Accepted (author, 2026-11-24); proposed 2026-11-21 with D108 and D112 ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)); the look waited for
  the author like the rest of the card.
- **Problem:** the art review of the forest maps found the raised blocks flat: no side light, no underside, no bottom edge under an overhang
  (`forest-1-guard`, the block at x 192 to 448; `forest-1-lever`), and the soil body repeating one motif every 16 px.
- **Decision:** (1) new tiles drawn by hand in `art/terrain/forest/terrain.grid` (one character per pixel, exported by
  `tools/terrain_sprites.py`): the ground piece's left and right columns become the faces (the moon of D92 is up and to the right, so the
  right face is lit, `5c412c` with a `765639` rim, and the left face falls to `150e0a` at the edge), its bottom row the underside (the soil
  darkens, a lit lip, a near-black underside with root tips), the buried corners carry the faces into the deep soil; under `Block faces`: a
  second left and right face, three soil bodies (strata and flecks in other places, no round clod: a first clod read as a dot grid), the
  inner corners (moss against the face, no straw) and a one-tile pillar (its top and body are halves of the caps and faces, copied);
  (2) `tools/parallax_game.py` `retile` picks them from the drawn ground around each cell, after its D112 steps (ropes, slabs set into a
  floor, no straw off solid ground): a top with ground above it (a wall's foot) is soil; a body cell with air below is the underside; air on
  the left shows the left face, on the right the right face, on both the pillar; a body cell under a wall whose top-left or top-right cell is
  air carries the inner corner; a face takes one of its two drawings and a soil body one of four by a hash of the cell's row and column
  (`variant`), the body never the same as its left or upper neighbour. Past the map's sides and bottom is ground, above its top air. It only
  changes which tile a drawn cell shows, never whether it is drawn, and touches no collision or object; a second install changes nothing.
  The neighbourhood is the drawn ground, not the collision: the faces show the shape the eye sees (forest-2's scenery blocks have no
  collision and still get faces); the straw keeps following the collision (D112). A slab stays a slab (its open underside is already an
  overhang); a slab lip over a block keeps its caps.
- **Measured:** forest-0, forest-1, forest-2: 950 face cells, 46 underside cells, 59 inner corners, 54 pillar cells, 1 774 soil bodies
  (451, 457, 433, 433 per drawing); no cell's emptiness changed (`test_retile_never_changes_which_cells_are_drawn`). `check_contrast.py`
  passes (no threshold changed); `parallax_mock.py --check --game`: 0 covered objects, the hero hidden 0.00 s.
- **Gate:** `tools/test_parallax_game.py` (the underside under a block with air below, the left and right faces, the wall foot's inner
  corner and no straw on it, no straw on any face, body or corner tile, the variants fixed by place and never alike side by side, the
  maps' drawn cells unchanged, every map what the installer writes), `validateParallax`, `validateContrast`, `CollisionVisibilityTest`.

## D115. The forest wolf: it sees far, outruns the hero and lunges along a line; jump it, then strike (#331, #240, #398)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** running from the lunge escapes at no commit gap, with the assist too (the 0.75 s assist that let a runner escape is now 0.5 s); the jump window closes at 0.30 s.
- **Amended by
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)
  (built, [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)):** the wolf's bite
  wind-up went from 0.5 s to 0.25 s, 0.5 s with the assist.
- **Amended by [D158](#d158-the-forest-wolf-answers-the-heros-habits-and-leaps-on-a-route-525-amends-d115-d4-2026-11-28):** the stomp stopped killing it in every state, it answers jumps and
  swings, and it leaps on a route.
- **Amended by [D165](#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28):** a stomp kills it only in its recovery, and it bays standing back from a perch and
  bites a hero coming down off it.
- **Status:** Accepted and built (author, 2026-11-20: "the wolf must be faster and more dangerous than the other enemies";
  2026-11-21: the card and every recommendation of the proposal, the danger-family crimson, the first meeting in forest-2, the art
  with the author's edits to `dead` and `bay`, the sounds with the barks lowered). Placed in `forest-glade`, forest-2's fourth room (the author approved
  its card on 2026-11-21: [ROOM_CARDS.md](ROOM_CARDS.md#forest-glade), [#331](https://github.com/jlogicgames/edgard_in_kimeria/issues/331)). The lunge is **160 px in 0.25 s**
  (author, 2026-11-21: "Yes, 160"; see Why). Card:
  [GAME_DESIGN.md, "Wolf card"](GAME_DESIGN.md#wolf-card-built-d115-331).
- **Decision:**
  - **The fastest and most dangerous Forest monster.** It is the first monster faster than the hero, it senses the furthest,
    commits from the furthest and strikes the furthest of the monsters that close in, and it gives the shortest window after a
    miss. **Without the assist, only a jump escapes its lunge**: running and stepping out are bitten. Besides escaping, the
    hero can kill it as it comes (a live sword, a fireball, a stone) or go up out of its reach.
  - **Body:** 48×24 frames, seventeen in one strip (`stand`, `trot1`, `trot2`, `alert`, `hackle`, `scrape`, `run1` to `run4`,
    `skid`, `crouch`, `lunge`, `bite`, `shake`, `bay`, `dead`), drawn about 20 px tall and 38 px long, the largest Forest monster;
    a crimson pelt in the danger family (#236), 11 colours, 12 with the moon rim lit from above only. Body hitbox `rect(6, 6, 34, 18)`;
    jaw box `rect(40, 9, 7, 7)` (8 to 15 px above the floor line), whose front edge, the muzzle, is the reference of every reach.
    **Contact is harmless**: only the jaws kill.
  - **Patrol:** it trots at 40 px/s inside its authored range (`offNeg`/`offPos`), with a 0.6 s sniff at each end; it never
    leaves the range on foot and never leaves its floor (no hops up steps, no leaps over gaps; leaping is a later develop,
    [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525); built since, with other changes: D158).
  - **Senses:** sight **256 px** ahead, in a 48 px band above its floor line, cut at the first solid at its eye height (16 px);
    hearing, a **64 px circle** around its body's centre, through anything.
  - **Notice, in body language (D100):** alert, hackles, one paw scrape: **0.5 s**, not scaled by the assist; its own call
    `wolf_notice`. No mark, no shared sound.
  - **Chase:** **160 px/s** (1.6× the hero's 100), full speed in 0.25 s; turning costs a 0.125 s skid (about 10 px).
  - **Commit and wind-up:** when the hero's hitbox touches the **72 px lunge box** (from the jaws' back edge to 72 px past the
    muzzle, 24 px up from its floor line), its direction locks and it stops where it is and winds up for `TrapWarnings.duration(BITE_WARNING_SECONDS)`, sampled once:
    **0.5 s, 0.75 s with the assist**, with pale breath streaks along the whole line its lunge will cover (traced at the commit over the floor under it) and `wolf_windup`
    (`_long`).
  - **Lunge and bite:** **160 px in 0.25 s** (640 px/s) along its floor; a jaw box of about 7×7, 8 to 15 px above the floor line,
    lethal during the lunge and the 0.1 s bite and swept every frame; the bite is seen and heard, hit or miss (D93). The lunge
    stops at a solid face and at the end of its floor (#497's rule), and may pass its range end over floor by up to its reach.
    A bite that reaches the hero lands at the start of the wolf's next frame, so a killing hit on the same frame wins.
  - **Floor re-check:** the line is traced once at the commit, and every lunge frame checks the floor and solids again: a floor
    that goes during the wind-up (a lever-driven wall set inactive) or a solid that comes stops the lunge at the last good place,
    its body never over air, and the bite still lands seen and heard.
  - **Recovery:** **0.5 s**, harmless, not scaled by the assist; then a new full wind-up for each lunge.
  - **Refuge and give-up:** a hero on anything more than **24 px** above its floor, or more than its 72 px commit box beyond its
    range end, is out of reach (the code commits only when the hero touches the commit box; a hero 73 px or more past the muzzle at
    the range end is safe although the 160 px lunge would cover him, the card's "range end plus the lunge" was loose wording): it runs to the nearest reachable point (under him, kept inside its range) and bays, and **gives up after 1.5 s**
    (also after 1.5 s out of both senses); it does not notice that hero again until he has been out of its sight, which looks only
    ahead, for 1.0 s, so it trots away and notices him again at its next turn, a patrol and not a loop under the ledge. A solid's
    face cuts its sight at eye height (16 px), so a hero on a solid block beyond its face is not seen: a refuge for a first meeting
    is a one-way platform, or within its 64 px hearing.
  - **Answers:** every weapon (the sword with the light spray of D65, a fireball, a stone or torch, a stomp with the normal
    bounce) kills it in any state and leaves its body (D101): on its side, legs straight out; it twitches, it does not rock.
    Its death plays the shared `bounce`.
  - **Room rules:** D3/D6 as for every enemy. Load checks (`Wolf.problem`): its range inside the room on gapless floor and at
    least 160 px long; no standing place (the entrance body, the `RoomExit`, a `Checkpoint`) inside its sight box (256 px, which
    includes its reach);
    at least 64 px of headroom over its whole reach. Met in play (D100): its first meeting is a refuge pocket in `forest-glade`,
    a one-way branch 32 px above its floor, from which the hero sees it notice, sprint and bay (D105).
  - **Assist:** only the wind-up is longer (0.75 s); notice, speeds, skid, recovery and give-up are not scaled.
- **Why:** every other Forest monster loses a foot race, so walking away answers all of them; the author asked for one that
  does not. The wolf keeps fair by what it cannot do: it warns twice (the notice, then the wind-up with its whole line drawn),
  its contact is harmless, its jaws run low so a jump always clears them, it never strikes over a gap or through a wall, and its
  chase ends at its range and at any refuge. **Why a 160 px lunge:** a hero who keeps running gains 100 px/s through the wind-up
  *and* the 0.25 s lunge, so his near edge is 72 + 75 = 147 px from the muzzle when the jaws end. At 160 (0.25 s, 640 px/s) he is
  bitten by 13 px without the assist, and with the assist's 0.75 s he is at 172 and missed by 12 px. The shared 0.8 s warning would let a runner escape (177 px against 160), so the
  wolf shares the spider's bite warning. A real hero reacts later than the commit, which only makes the bite more certain; the
  the constant is `Wolf.LUNGE_REACH`.
- **Measured (`WolfTest`, perfect-reaction heroes):** a hero who runs from the commit is bitten at every commit gap from 40 to
  72 px without the assist and missed from about 60 px up with it. The latest take-off after the commit that clears the jaws is
  0.55 s at the edge of the lunge box and 0.45 s at the muzzle (0.82 s and 0.72 s with the assist, where a jump made at the commit
  itself has landed before the jaws arrive: the first clearing take-off is 0.07 s after it). A hero who runs through the assist's
  warning is struck again about 2.0 s after the first lunge began (1.97 s). Allocation (`AllocationBudgetTest.wolfThroughTheRealLevel`):
  0.2, 0.6 and 0.6 B/frame in 3 runs before the floor re-check, 0.0 in the one run after it (ceiling 8). Contrast at the 15 monster spawns of the three maps (outline, active floor 0.28; the
  spider measures 0.300 to 0.331, the snail 0.302 to 0.339): live frames 0.315 (`alert`) to 0.367 (`shake`) at worst; the body (decor,
  ceiling 0.20) 0.068 to 0.184. The body's silhouette differs from its closest live frame (`bay`), either way round, in 52.5 %.
- **Gates:** `WolfTest` (37 tests: the fairness pins above, each its own test; every weapon in every state; the refuge; the
  gap and the wall; a floor that vanishes during the wind-up, `wolf-split.tmx`; the failing load fixtures), `WolfFxTest`, `RemainsTest` (the wolf's case), `AllocationBudgetTest.wolfThroughTheRealLevel`,
  `check_contrast.py` (the wolf and its body, measured from the first placement, with its own `test_check_contrast.py` case),
  `tools/test_generate_sounds.py`, `SoundPreloadTest`; `FirstMeetingPocketTest.forestGladeTheWolf`, `ForestGladeTest` and `RoomCardsTest` with the placement (#331).

## D116. Second external playtest: findings and direction (#563, 2026-11-21)

- **Status:** Accepted by the author where marked, 2026-11-21; the other rows of the record are proposals until the author
  approves them in their issues. Record and analysis: [PLAYTEST_2.md](PLAYTEST_2.md). Umbrella: [#563](https://github.com/jlogicgames/edgard_in_kimeria/issues/563).
- **Playtest:** players unfamiliar with the game, Ukrainian speakers, web build (GitHub Pages) in a desktop browser, written
  feedback (31 remarks, F1-F31, plus the author's note on F21). Qualitative only: no room times, death counts or per-trap data; the
  number of players, whether the ending was reached and the audio were not recorded.
- **Accepted on silence:** the author ticked the open check boxes of #368 (Ukrainian text fit at 16 and 18 px, the boss HUD
  label size, the three-choice dialogue at 18 px, the stone dust on forest-0 tiles, the Ukrainian opening pages and the thread-pull
  visual on the web), #428 (forest-2 seam), #422 (forest-1 seams and the first RedMob), #138 (readable boss attacks, escape and retry cost) and #128
  (a playable build for newcomers) because the testers played those parts and raised nothing: weak evidence, not a measurement. The
  notes under D70, D73, D77, D78, D81 and the art and localization docs say what is covered and what #368 still holds open.
- **Direction (author, 2026-11-21; each change gets its own D-number when its issue lands):**
  - **Up and Down interact, no chords** ([#548](https://github.com/jlogicgames/edgard_in_kimeria/issues/548)): Up picks up and uses a mechanism, Down puts down; Up and Down also climb ladders;
    no interactive object near a ladder, enforced at load and in `tools/check_tiled_links.py`. Interaction on a fresh press, climbing on hold. Reverses D30 and parts of D18.
  - **The wall jump is removed** ([#545](https://github.com/jlogicgames/edgard_in_kimeria/issues/545), [#546](https://github.com/jlogicgames/edgard_in_kimeria/issues/546)): `forest-walls` keeps its two walls and gets a new way over, designed on its
    room card first. Touches D18, D38, D105 and D109.
  - **The decor tier rule changes** ([#555](https://github.com/jlogicgames/edgard_in_kimeria/issues/555)): trees and bushes are drawn opaque and clear in another palette, a little paler
    or darker than the active elements. Amends D76. The pickup and fairy glows become softer pixelfx effects ([#544](https://github.com/jlogicgames/edgard_in_kimeria/issues/544)).
  - **The yellow falling platform is replaced by the log skin** everywhere ([#551](https://github.com/jlogicgames/edgard_in_kimeria/issues/551)), the plain skin dropped from code, sprites, Tiled, docs and text.
  - **The bomb leaves the forest** for a leg-hold trap, and goes to the Fortress later ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561)).
  - **The ember fissure leaves the forest** for a forest clocked trap, and returns later as a Swamp geyser ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562)). Amends D91.
  - **Exits are marked by a portal with a ripple transition** ([#552](https://github.com/jlogicgames/edgard_in_kimeria/issues/552), [#553](https://github.com/jlogicgames/edgard_in_kimeria/issues/553)): a pixelfx portal (MIT, the Sprite Fusion notice kept)
    ported to `KimeriaParticleSystem`, allocation free, and a ripple when the hero leaves and enters a room (D3 timing to be stated).
  - **Smaller author decisions:** the Assist menu is renamed Accessibility ([#533](https://github.com/jlogicgames/edgard_in_kimeria/issues/533)); the boss HUD label is "Forest Guardian"
    ([#542](https://github.com/jlogicgames/edgard_in_kimeria/issues/542)); the forest-0 lever drives another visible mechanism, amending D34 ([#549](https://github.com/jlogicgames/edgard_in_kimeria/issues/549)); the Puffball is rethought and
    redrawn ([#558](https://github.com/jlogicgames/edgard_in_kimeria/issues/558)); the coin's edge-on frame is fixed ([#560](https://github.com/jlogicgames/edgard_in_kimeria/issues/560)); the intro gets a skip hint, amending D77 ([#534](https://github.com/jlogicgames/edgard_in_kimeria/issues/534)).
- **Proposals (not approved), each in its issue:** an About description and Controls under Options ([#531](https://github.com/jlogicgames/edgard_in_kimeria/issues/531), [#532](https://github.com/jlogicgames/edgard_in_kimeria/issues/532)); the intro retold
  in tale formulae on a book ([#535](https://github.com/jlogicgames/edgard_in_kimeria/issues/535), [#536](https://github.com/jlogicgames/edgard_in_kimeria/issues/536)); the dialogue frame band and tale-voice lines ([#537](https://github.com/jlogicgames/edgard_in_kimeria/issues/537), [#538](https://github.com/jlogicgames/edgard_in_kimeria/issues/538)); the fairy on the dialogue
  screen and the healer-screen icons and hand-over ([#539](https://github.com/jlogicgames/edgard_in_kimeria/issues/539), [#540](https://github.com/jlogicgames/edgard_in_kimeria/issues/540), [#541](https://github.com/jlogicgames/edgard_in_kimeria/issues/541)); the boss HUD redraw ([#543](https://github.com/jlogicgames/edgard_in_kimeria/issues/543)); edge rocks
  ([#547](https://github.com/jlogicgames/edgard_in_kimeria/issues/547)); the forest-0 stone and vines lowered ([#550](https://github.com/jlogicgames/edgard_in_kimeria/issues/550)); a hint in `forest-1-lever` ([#554](https://github.com/jlogicgames/edgard_in_kimeria/issues/554)); branch redraws
  ([#556](https://github.com/jlogicgames/edgard_in_kimeria/issues/556)); the pickup flight ([#557](https://github.com/jlogicgames/edgard_in_kimeria/issues/557)); the beetle blast ([#559](https://github.com/jlogicgames/edgard_in_kimeria/issues/559)).
- **Not changed:** no threshold, tolerance or test was changed by this record.

## D117. A monster body keeps its live palette, ink and moon rim; the pose is the cue (#571, 2026-11-21)

- **Status:** Accepted (author, 2026-11-21, [#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571)). Amends D101 (contrast tier), D108 (the decor band for
  bodies) and D76 (bodies leave the decor tier).
- **Context:** in the author's playtest of 2026-11-21 the bodies were "almost invisible": since PR 517 all four sat on one dried umber
  (OKLab L 0.09 to 0.25, outline 0.04 to 0.20), a dark shape on forest-1's near-black ground. Three recolours were tried on the real
  ground (ash with a light contour, a muted crimson with a light contour, a lifted umber over a dust halo; outline 0.15 to 0.31 at the
  death spots): within the decor-to-active gap none read much brighter than the umber, and the halo could read as a pickup glow.
- **Decision (author):** "Let's keep the sprite with no filters at all. That is how other games do it, and nobody will confuse fallen bodies
  with real dangerous enemies." Each body (`art/objects/monster/{beetle,spider,snail,wolf}-body.grid`) is its monster's `dead` frame,
  pixel for pixel, in the live palette with the ink contour and the moon rim (the wolf's from above only, as the live wolf), exported by
  `tools/forest_trap_sprites.py` (the body sheets are in `RIM_SHEETS`): no darkening, no tint, no decor recolour, no halo. The crumble chips
  (`BeetleFx.SHELL_CHIPS`, `SpiderFx.SPIDER_CHIPS`, `SnailFx.SNAIL_CHIPS`, `WolfFx.WOLF_CHIPS`, passed to `RemainsFx`) take the same live
  colours. The kill's cross-fade into the body sheet stays in the code and now fades between two identical frames.
- **What still tells a body from a monster:** the pose (D101's readability rule, `RemainsTest`: the closest live frame differs in at least
  25 % of the silhouette), the stillness and the behaviour (harmless, blocks nothing, rocks or twitches when the hero passes, crumbles or burns).
- **Gate:** `check_contrast.py` measures the four bodies as **active** at every spot of `BODY_SWEEP`: outline at least 0.28 (stricter
  than before; nothing loosened). Measured 2026-11-21: beetle 0.501 at worst (forest-2 x 3508), spider 0.285 (forest-1-climb x 8406, its
  worst spot, 0.285 to 0.294 over x 8382 to 8406, where the body lies over the soil), snail 0.513, wolf 0.433. (Those spider spots
  were inside a block, where no body can lie: see D120's #594 update.)
- **Test changed:** `WolfFxTest.theChipsOfTheBodyAreFourPaletteColours` held every wolf body chip channel at most 0.25 (the dried umber);
  it is replaced by `theChipsOfTheBodyAreFourLivePaletteColours`, which requires each chip to be a colour of the live wolf's palette, a
  stricter pin of the same intent.
- **Not changed:** no threshold or tolerance; the pose, the rocking, the crumble and the burn.

## D118. The intro names its skip key (#534, 2026-11-21)

- **Status:** wording approved by the author, 2026-11-21 (one form in every language: "Esc: skip", "Start: skip" and their translations); amends [D77](#d77-story-screens-are-static-pages-playtest-f2-336-2026-11-16) "No new string". Playtest 2 F10 ([PLAYTEST_2.md](PLAYTEST_2.md), [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)): a tester wanted to skip and did not know how.
- **Decision:** the opening and the ending show a small grey hint in the bottom right corner (right edge 12 px from the screen edge, top 338 px, label font, 55 % brightness times the story's fade), under the page area (ends at 304 px) and clear of the page-turn cue. It names the key of the input mode in use: keyboard `INTRO_SKIP_KEYBOARD` ("Esc: skip"), a connected pad `INTRO_SKIP_GAMEPAD` ("Start: skip"); a touch device shows no text, its skip button is the hint. On a pad, B (back) and Start both call `IntroScreen.skip()` (`KimeriaGame.updateStory`); the hint names Start, as the issue says, the word the pad hints (`ABOUT_GAMEPAD`) already use. Esc, the system Back key, B and Start all skip.
- **Mode:** touch first (`TouchControls.isAvailable`), then a connected pad, else the keyboard; chosen each frame by `IntroScreen.skipHint`. Both layouts are cached once at load (`Overlay.hintBlock`), so the frame only queues a prebuilt block.
- **Input unchanged:** the hint draws only; skipping is still `IntroScreen.skip()` (D77), and the 0.6 s input lock and fresh-press rules are untouched.
- **Strings:** `INTRO_SKIP_KEYBOARD`, `INTRO_SKIP_GAMEPAD` in all five catalogs, plain voice, one form "key: verb" in every language. No native-speaker review yet.
- **Ending:** the ending shares the intro's skip rule ([D77](#d77-story-screens-are-static-pages-playtest-f2-336-2026-11-16), [#336](https://github.com/jlogicgames/edgard_in_kimeria/issues/336)): the same `IntroScreen.skip()` and the same hint.
- **Connected pad:** on the web a pad counts as connected only after its first button press, so a web player sees "Esc: skip" until then; a desktop with a pad plugged in shows "Start: skip" at once, as the Controls screen's pad table does (`ControlsView.modeFor`, D135).
- **Measured / not changed:** the page area and the page split are unchanged (the hint is outside it; `IntroPagesTest` passes in all five languages). The hint's rect is measured with the real QuestSquare-16 font in all five languages and both strings (`LocalizationLayoutTest.skipHintSitsInTheCornerClearOfThePageAndTheCue`): left of it right of the cue (x 324), bottom within 360 px, top (338) below the page bottom (304). Allocation (`AllocationBudgetTest`, the hint queued every frame): `pagedIntro` 0.0 B/frame, instant text off and on (ceiling 8; the harness's own input proxy, 120 B/frame, is subtracted as in D77); the ending scenario 0.0 B/frame (it does not set the hint, which is the same queued block). No threshold or tolerance changed.
- **Checked in the running game** by the author, 2026-11-24 ([#534](https://github.com/jlogicgames/edgard_in_kimeria/issues/534)): the look on desktop, web and a real touch device, and that a pad's B skips on real hardware.

## D119. A stone passes through bodies; everyone sways bodies and bushes (amends D101)

- **Status:** Accepted by the author, 2026-11-21. Amends D101 (what finishes a body, who rocks it) and D64 (who brushes a bush).
- **Author's rule (translated):** "Important! A body must not block a fireball, otherwise it will be annoying. That is: a sword hit
  or a jump from above destroys it; anyone running past (not only the player) makes it sway (bushes too: they sway from everyone);
  but a fireball flies through them, just like a stone or anything else thrown flies through bodies."
- **Author's answers on the open points (2026-11-21, translated):** "The thrown torch burns the body and flies on: acceptable, let it
  burn and fly on." and "Fireball: yes, let it set the body on fire and fly on." So "flies through" means never stopped or spent:
  the fireball and the torch keep burning a body on the way, as in D101.
- **Rule:**
  - Sword or stomp (with the normal bounce): crumbles the body.
  - Fireball and thrown torch: burn the body (flames, burn sound, gone after 0.3 s) and fly on, never stopped, slowed or spent (D101 kept).
  - A thrown stone and every other thrown object pass straight through: the body stays whole, the object is not stopped or deflected.
    Changed from D101, where a stone crumbled the body.
  - Any moving actor (the hero, a monster, the boss) rocks a body it touches (the wolf's body twitches), and brushes a decor bush
    (`Decor.notice`). Changed from D101 and D64, where only the hero did. A mover is the hero or a live `Enemy` (the boss
    included) moving sideways (`velocity.x` not 0); projectiles, thrown or falling objects and a snail's gob are not movers.
- **Why the author met a "block":** no code path stopped the ball (`Fireball` and `Carryable` skipped defeated enemies and let bodies
  be); the ball burnt each body it crossed, which reads as the body taking the ball. The author accepted that burn, so the fireball is unchanged.
- **Implementation:** the stone no longer calls `crumble()` in `Carryable`; `Remains.moverNear` finds a moving live actor in a body's near
  box, and `Level.updateDecor` offers every live enemy to every bush; index loops over `level.objects`, no allocation.
- **Tests:** `BeetleTest.aThrownStonePassesThroughTheBodyAndLeavesItIntact` (replaces `aThrownStoneCrumblesTheBodyAndFliesOn`; the stone is not
  stopped and the body whole), `aFireballBurnsTheBodyAndFliesOnUnslowed` (the ball's step is unchanged on every frame across the body),
  `aMonsterWalkingThroughTheBodyRocksIt`, `DecorTest.aMonsterWalkingThroughABushMakesItSway`. `SpiderTest` and the torch test keep the
  burn. No tolerance changed.

## D120. Depth palette: the near layers take dark real colours, the scenery turns bluer, lighter and greyer with depth ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236), 2026-11-21)

- **Status:** Accepted (author, 2026-11-21: "I approve the direction"). Amends [D108](#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236)
  (the foreground's one neutral near-black palette and the layers' near-black blue) and
  [D76](#d76-three-contrast-tiers-background-decor-active-344-playtest-f15-2026-11-16) (what colour the decor tier is drawn in); every
  threshold is unchanged.
- **Context:** the author, 2026-11-21, after approving the monster bodies in their live colours (D117): "Do the same for the bushes, trees
  and other things in the foreground: don't filter them and darken them to zero. Draw them in a neutral dark palette with dark colours, so
  they don't distract but don't look like ghosts either. The second and third layers and beyond are dark blue." Before, the foreground was
  near black (`030303`, L 0.097) with a blue moon rim (L 0.64), the decor a grey slate or teal, and mid, grove and far all one near-black
  blue (L 0.03 to 0.27, hue 272), so the layers did not separate by depth.
- **Rule:**
  - **Near layers** (the foreground pieces of `fg.grid` and the near pieces, D113; the decor tier in the play layer: the `Decor` kinds,
    `HangingVine`, the canopy clump and the floor tufts and props of the terrain sheet) take a **neutral dark palette with real hues**:
    leaves a dark leaf green (hue 135 to 145), wood a bark brown (hue 55 to 65), moss a moss green, low in value (L 0.13 to 0.38) and in
    chroma (C 0.015 to 0.036). They are colours, not near-black silhouettes and not grey ghosts; they read as plants and wood and stay quiet.
    The foreground's moon rim is a moonlit grey-green (L 0.52, C 0.03), not the blue `7d8db0`.
  - **Scenery layers** turn **bluer, lighter and less saturated with depth** (atmospheric perspective toward the night sky): every key of
    a layer's ramp keeps its order, so the shapes, mist bands and darkening toward the foot stay as drawn.
  - **Unchanged:** the sky, stars, moon and clouds; the play layer's gameplay objects (terrain, traps, monsters, hero, pickups, mechanisms).
- **Targets (OKLab L / C / hue):**

  | Layer | Before | After |
  |---|---|---|
  | Foreground leaves (`a b k l m`) | L 0.07 to 0.32, C 0 to 0.04, neutral or blue | L 0.13 to 0.29, C 0.024 to 0.036, hue 130 to 150 |
  | Foreground wood (`trunk-near`, `roots-curtain`, `rise-trunk`: keys `A B K L M`, `G H I` fringe) | the leaf palette | L 0.13 to 0.29, C 0.020 to 0.030, hue 62 to 72 |
  | Foreground rim (`d e f`, `j`) | L 0.64 / 0.40 / 0.26, hue 267 | L 0.52 / 0.37 / 0.27, C 0.03, hue 155 to 167 |
  | Decor bush, crown, canopy clump | L 0.15 to 0.31, slate (hue 248) or teal (hue 169 to 196) | the same L, C 0.03, hue 145 |
  | Decor vine | L 0.30 to 0.35, teal-olive | the same L, C 0.03, hue 136; contour bark |
  | Decor trunk | L 0.16 to 0.38, slate (hue 275) | the same L, C 0.026, hue 62; moss hue 135; lit edge a lichen grey (C 0.016, hue 95) |
  | Look-alike mushroom | L 0.15 to 0.24, violet-grey | one step lighter, L 0.20 to 0.29: caps a mushroom grey-brown (hue 60), stems grey-beige (hue 85) |
  | Terrain-sheet props (#189) | contour `222034` (violet), sign ochre L 0.43 to 0.70, tufts teal-moss L 0.36 to 0.51 | contour bark L 0.275, sign a dark wood ramp L 0.25 to 0.41 (hue 64), tufts moss L 0.28 to 0.36 |
  | Mid (0.4) | L 0.03 to 0.20, C 0.04, hue 274 | L = 1.75 L + 0.045: 0.10 to 0.39, C 0.034, hue 250 |
  | Grove (0.25) | L 0.04 to 0.22, C 0.05, hue 275 | L = 1.80 L + 0.055: 0.12 to 0.45, C 0.030, hue 257 |
  | Far (0.15) | L 0.04 to 0.27, C 0.05, hue 272 | L = 1.30 L + 0.040: 0.10 to 0.39, C 0.026, hue 263 |

  At their tops the trunks and spruces now step mid 0.19, grove 0.24, far 0.26 (were 0.085, 0.10, 0.165): lighter with depth.
- **How it was made:** palette lines only, typed into the grids (`art/parallax/forest/{fg,mid,grove,far}.grid`,
  `art/objects/decor/*.grid`, the keys `u v w A B D E F H I J K` of `art/terrain/forest/terrain.grid`); the wood pieces of `fg.grid` swap
  their keys for the bark keys. No pixel, frame or size changed; exported with `tools/parallax_sprites.py`, `tools/terrain_sprites.py`,
  `tools/forest_trap_sprites.py` and installed with `tools/parallax_game.py`.
- **Measured (2026-11-21, `check_contrast.py`, every placement over the new layers):** passes. The lighter layers lower every active
  outline; the thinnest margins over the 0.28 floor: `Spider:body` 0.284 (0.285 before), `FallingPlatform:branch` 0.290 (unchanged),
  `ThornVine` 0.300 (was 0.346), `FallingStone` 0.302 (was 0.315). Decor: bush outline 0.120 to 0.135, trunk 0.077 to 0.133, crown 0.025
  to 0.168, hanging vine 0.099 to 0.100, look-alike 0.129 to 0.130 (body 0.130; it measured 0.076, under the 0.08 floor, over the new
  layers until it was lifted). Tile props, report only: sign outline 0.150, tile bush 0.197, dead tree 0.164 (body 0.183), all under the
  decor ceilings now (the sign was 0.223 body before). `parallax_mock.py --check --game`: passes, the same output as before (the cover
  rules read alpha, not colour).
- **Not changed:** no threshold or tolerance; the drawings and the foreground placements; the sky, the moon and the clouds.
- **Update (author, 2026-11-25, [#595](https://github.com/jlogicgames/edgard_in_kimeria/issues/595)):** the village sign is removed instead of
  redrawn: tile ids 29, 30, 49 and 50 are empty in `terrain.grid` (its wood ramp keys `B D E F H` went with them) and its three placements
  in forest-2 are gone. It came from the first mock images, the game has no village, and its lettering could not be read over these
  layers. The sign figures above record the state before.
- **Update ([#594](https://github.com/jlogicgames/edgard_in_kimeria/issues/594), author, 2026-11-27): the thin margins lifted; no
  threshold changed.** The author chose each variant from a before / after sheet on its worst background. Worst outline, before /
  after (floor 0.28):
  - **Thorn vine** 0.300 / 0.350: the left contour pixel of the stem and knot is the vine's dim olive `4a4a18` in every row, not
    ink (a lit edge; the thorns stay bone). `swing-right` mirrors it; the game draws only `hang`.
  - **Rotten branch** 0.299 / 0.330: the dry leaf is a pale tan `d9a688`, was `9c6a34`. The first choice `e0a860` measured the same
    but stood 0.029 (OKLab) from the fungi's reserved honey `e2b25a`; the tan stands 0.070 from it.
  - **Sound branch** 0.299 / 0.318 (left copy 0.340 / 0.388), added to the issue: D150's redraw left it as thin. Darker leaves
    (`G` `3a5e22`, was `5f8f3a`) with pale moonlit tips `c4e89a` on top; more would take redrawing the D130 joint. The darker `G`
    now falls under the moon rim's lightness limit (D92), so the export rims its five lit-edge pixels a frame in `c4cfe8`, as in
    the approved sheet; they carry part of the gain (0.310 without them).
  - **Spider body** 0.284 / 0.374, no art change. The 0.284 was measured inside a block: `BODY_SWEEP` widened the pounce over any
    floor, while the game stops the leap against a solid (`Spider.reachableLanding`, `Wolf.reachableEnd`). The sweep now stops at
    the first solid for both (`solid_in_way`, pinned in `tools/test_check_contrast.py`; a one-way platform does not stop it). Six
    spider spots left the sweep, all inside a block of forest-1; the wolf lost its spots past a block in forest-2 that its lunge
    cannot pass (its body's worst is now 0.460). Nothing that can be seen in play stopped being measured.
  - **Still under 0.33:** `MosquitoSwarm` 0.306, `Ladder` 0.309, the sound branch 0.318, `FlyingBeetle` 0.319, `FallingStone`
    0.322, `HangingHive` 0.323, `Spider:hang` 0.326. The fairy's body frames, measured by their own sweep, stay at 0.286 at worst
    (frame 12).

## D121. The wall jump is removed: walls are solid and cannot be grabbed (#546, 2026-11-21)

- **Status:** Accepted (author, 2026-11-21, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21) direction, playtest 2 F12). Settles [D18](#d18-directional-controls-steppe-double-jump-and-replay-target)'s open question
  ("the already implemented wall jump's future role remains undecided"): it has none. Revises [D38](#d38-every-room-has-an-invisible-ceiling)'s reason and [D109](#d109-a-skills-first-meeting-has-a-pocket-in-view-and-calm-and-the-false-honey-fungus-has-a-trip-and-stand-pocket-500-499)'s skill example. Landed after [#545](https://github.com/jlogicgames/edgard_in_kimeria/issues/545) (PR 579), which gave `forest-walls` its way over by trees.
- **Decision:** a hero who presses into a wall in the air just falls; jumping beside a wall is an ordinary jump. A `Wall` collision block stays solid from the side and from above, as any block.
- **Code:** `Player` loses `clambering`, `wallJumping`, `wallJumpTimer`, the slide (vertical speed times 0.1), the wall-jump launch branch of `playerJump`, the clamber term of `tryJump` and the `CLIMBING` state with its clip. `CollideBody` loses `isClambering`/`setClambering`; its `Wall` branch was the same as the plain-block branch once the grab was gone, so it is merged into it. `CollisionBlock` loses `isWallClimbable` and `setWallClimbable` (and `Wall` its call for a lever wall), every enemy loses the unread `isClambering`/`setClambering` pair, and `YellowMob` its unused `wallJumping`. No per-frame work was added; the paths removed only shrink the frame.
- **Hero art:** the clamber frame is dropped from `art/hero/hero.grid` and `HERO_CLIPS` in `tools/sprite_layouts.py`; `tools/hero_sprites.py` regenerates `hero-right.png`, `hero-left.png` (13 rows, not 14, so every row after the attack moves up one: hit 5, appear 6, disappear 7, carry idle 8, carry run 9, throw 10, land 11, pull 12; `Player` `CLIPS` and the second-set row constants, `HeroFrameTest` and `SpriteSheetContractsTest` follow; `tools/check_contrast.py` crops carry idle at y 512 now, not 576).
- **Maps:** no map relies on climbing. `forest-walls` is crossed by its trees (#545); `RoomReplayTest` and `ForestWallsTest` no longer press jump on a wall, and the routes of every other room never did.
- **Registry (D105, D109):** the `wall-jump` row and `RoomCardsTest`'s `Geometry:wall` derivation (and its 96 px constant) are removed; the one skill left in the registry is `branch-climb` (`Geometry:branch`). The test asserts that `wall-jump` is gone and that `branch-climb` is registered (the old assertion that the wall-jump row exists existed only for it). `FirstMeetingPocketTest.skillPocket` is kept as the gate a skill's pocket needs (D109's rule is about skills, not about the wall jump): it now finds the room's wall or one-way branch at `geometryX` instead of a climbable wall. No shipped card uses it today, because the branch-climb was met in `forest-1-tree` and `forest-walls` records no first meeting.
- **D38 (the ceiling):** the slab was added because climbed walls led out of the room. It stays, unchanged: it still closes every room from above for a jump, a thrown stone and a ledge's head start, and `RoomCeilingTest` keeps every assertion, now naming the reason as a guard.
- **Tests:** assertions that existed only to prove "the hero never grabs a wall" are removed (`ForestWallsTest` its grab checks, `RoomReplayTest` the grab assertion and its jump-on-grab driver step, the `grabbed` flag of the leap scan); the routes and their measured times are unchanged. `JumpBufferTest`, `OneWayPlatformTest`, `Forest1CombatTest`, `TrapsLessonTest` and `RoomCeilingTest` lose the climbing words only; their sweeps (jumping against walls, the pit's lip, the tunnel block) are kept as they are. No threshold or tolerance changed. `WallContactTest` pins the new behaviour: a hero in the air pressing into forest-walls' first wall, with two jump presses, falls exactly as a hero with no input (same speed and height every frame, never pushed up).
- **Checked in the running game** by the author, 2026-11-24 ([#546](https://github.com/jlogicgames/edgard_in_kimeria/issues/546)): the feel of jumping beside a wall, desktop and web.

## D122. A branch always grows from a trunk ([#555](https://github.com/jlogicgames/edgard_in_kimeria/issues/555), 2026-11-21)

- **Status:** Accepted direction (author feedback, 2026-11-21: "All branches on all trees are not attached to the trunk. All branches,
  not only the hive."); the redrawn trunk, snag and collars await the author's review in the running game.
- **Context:** the play layer's trunk (`decor-trunk`, D80) was a 16 px frame with about 10 px of bark, while every branch box was
  placed at the trunk's x - 32 or x + 16, so each sound branch, rotten branch and hive bough hung 1 to 3 px clear of the bark, and the
  moon rim (D92) drew a pale line across the root at the frame's edge, which read as a cut end. Two falling branches (forest-1 x 3984
  and x 6000) had no tree at all (#555).
- **Rule:** every object drawn as a branch or hanging from a bough (`Platform` and `FallingPlatform` with `skin=branch`, `FallingBranch`,
  `HangingHive`, `Deadfall`) lays its root at least 3 px over the bark of a trunk kind on the root's side, below the trunk's cap. A
  trunk kind is a `Decor` kind drawn behind the play tiles (`behindTiles`): `trunk` and `snag`. A branch that stays shows a joint (a
  dark bark collar, its root column kept out of the moon rim); a branch that breaks off keeps its break at the trunk (the falling
  branch's cracked joint, its D71 cue; the rotten branch's end). *Revised by D130 (2026-11-24): a branch's root blends into the trunk
  bark, with no cut at the joint.* *Revised by
  [D150](#d150-the-branches-are-redrawn-and-the-falling-branchs-split-stays-on-the-trunk-556-2026-11-27) (2026-11-27):
  the falling branch's cue is a split with a leaf bunch, and its trunk side stays on the trunk as a stub when the branch falls.*
  Trunks are decor in the D120 bark palette, never solid, and are drawn
  before the play tiles, so a ledge in front of a tree hides it. Gameplay boxes, triggers and timing are not changed by this rule.
- **As built:** `decor-trunk` 28×288 (bark 23 px, x - 3 to x + 19 of its 16 px object); a new kind `snag` (28×200, a dead tree snapped
  off 200 px up) for forest-1-mob, where a full trunk crossed the moon disc at the room's first camera (decor body 0.211, over the 0.20
  ceiling); new trunks: a snag at forest-1 x 3968 and a trunk at x 5984 under a crown; forest-0's trunk and crown moved 8 px left (x 1728,
  1688). Collars on `trap-perch`, `trap-hive` (rest to bare) and `trap-deadfall-bough` (its end grain removed); `RIM_KEEP` `J` for them.
- **Changed test:** `DirectionalActionsTest.everyForestZeroMessageAnchorIsFortyFivePercentDownItsZone` still pins 45 % for every
  zone without `textY`; a zone with `textY` is pinned to it instead, and it must lie between 96 px and the 45 % line (the
  "never at the top" and 40 % of the screen checks apply to the default anchor only). No other threshold moved.
- **Gate:** `tools/check_tiled_links.py` `check_branch_roots` (`BranchRootLinksTest`, shipped maps included; the root columns and the
  trunk's bark columns are typed in the tool from the grids).
- **Measured (2026-11-21, `check_contrast.py`):** passes, no threshold changed. Root over bark: 3 to 9 px for all 21 branch objects (was
  -9 to +3 px gap, two with no trunk). Active outlines at worst, before / after: hive 0.432 / 0.395, deadfall bough 0.452 / 0.430,
  sound branch 0.410 / 0.388 (left copy 0.454 / 0.413), rotten branch 0.290 (unchanged sprite). Decor: trunk outline 0.076 to 0.144,
  body at most 0.140 (was 0.074 to 0.133 / 0.142); snag outline 0.087 to 0.119, body at most 0.103; crown 0.026 to 0.165.
- **References:** [ART_DIRECTION.md](ART_DIRECTION.md) "A branch always grows from a trunk (D122)"; [TRAPS.md](TRAPS.md) falling branch,
  rotten branch, deadfall and hive cards.

## D123. A portal marks every room exit and a ripple marks the room change ([#552](https://github.com/jlogicgames/edgard_in_kimeria/issues/552), [#553](https://github.com/jlogicgames/edgard_in_kimeria/issues/553), 2026-11-22)

- **Status:** Accepted (author, 2026-11-21 and 2026-11-22: portal light only and drawn behind the hero; ripple pause 0.20 s; 2026-11-25, [#606](https://github.com/jlogicgames/edgard_in_kimeria/issues/606): the entering ripple waits for a clear screen, holds the world, brings the hero in and is stronger). Playtest 2 (D116) finding F21:
  in a room whose exit is not at the screen edge it was unclear how to leave, because the `RoomExit` trigger drew nothing.
- **Portal:** every `RoomExit` carries one (`PortalFx`, one per `Level`, placed in `activateRoom` and in the constructor, so it is there on the room's first frame, with its streams filling in over about a second (rim and arms are full after one life of a mote, 0.6 to 1.3 s); the last
  room, which has no exit, has no violet one; it marks the level end instead, see "Level end" below). A violet upright oval (half height the exit's half height, kept between 20 and 28 px; half width 0.6 of it) whose rim sparkles, with
  three spiral arms of motes winding in, motes pulled in from round about, and a soft light on and in the rim. Behaviour ported from pixelfx's `arcane/portal` onto
  `KimeriaParticleSystem` (new `KIND_ORBIT`: a point riding an ellipse, fixed storage); **light only**, so the per-pixel dark well of the original is not drawn and
  the portal never darkens anything. It is drawn after the decor and before every object and the hero, so it never covers the hero, an enemy, a trap or a pickup; it is
  additive and carries no collision or timing (the exit stays the invisible `RoomExit` trigger, `Level.atRoomExit` unchanged). It never touches the parallax foreground, so
  `validateParallax` rule B is unaffected. D76: the portal draws no sprite and is measured by nothing in `check_contrast.py`; it is light on the active tier's side.
- **Ripple and pauses:** when the hero reaches the exit the world holds for **0.20 s** (`RoomRippleFx.LEAVE_HOLD_SECONDS`, `RoomFade.start(hold)`), clear, with three violet rings
  one after another (the existing `shockwave.frag` through `RingPool`), 16 motes pulled into the hero and the existing `RippleEffect` screen distortion (0.6 s). The hero
  goes into the portal at the middle of the pause (`Level.heroLeft`, drawing only). Then the fade as before (0.25 s to black, the room switch, 0.25 s back). The new
  room fades in **without the hero**; when the screen is clear (`ENTER_DELAY_SECONDS`, the whole 0.25 s fade-in) the same ripple plays at the entrance with motes flying out,
  he is drawn 0.15 s into it (`REVEAL_SECONDS`, `RoomRippleFx.heroUnseen`, drawing only), and the world stays held for **0.35 s** after the fade-in
  (`ARRIVE_HOLD_SECONDS`, `RoomFade.holdAfter`, asked for by `KimeriaGame.enterNextRoom`, so the boss room after the healer's Fight gets it too). The rest of the ripple
  plays on after control returns. The pauses ignore input as the fade always did; the hero's keys are polled state, so a direction held
  through them is still held when the new room starts (the game still calls `suppressJumpUntilRelease` on entry). Pause freezes them; a cancelled change (the healer meeting) clears them.
- **Strength (#606):** playtest 3 did not see the entering ripple. It started at full black under the fade panel, nothing held the world after the fade, and it was faint
  (`shockwave.frag`'s ring peaks near a quarter of its colour). For both ends the ring colour is 1.7 times the first build's (`1.87, 0.94, 3.23`), the ring 3 px wide (was 2) and the motes 2 px
  (were 1). The screen distortion keeps strength 6: it is centred on the hero, so it swells him while it is young; at 12 (and visibly at 8) real frames showed an
  enlarged head. The reveal at 0.15 s, not earlier, is for the same reason. Fireball and pickup rings are unchanged.
- **Relation to D3:** D3 makes *death* and retry instant and that is untouched: a retry, a restart and a reset play no ripple and no pause (`PortalPerExitTest`). The pauses are
  on the *forward* room change only, a transition D3 never timed. They add **0.55 s per forward room change** (0.20 before the fade, 0.35 after it) to the 0.50 s fade: 1.05 s in all, about 6.1 s of pauses over the
  11 exits of forest-1, 2.8 s over the 5 of forest-0 or forest-2. `KimeriaGameDeathTimingTest` pins the order on the real game at 60 Hz: ripple 0.25 s after the switch, hero 0.40 s, control after 0.60 s.
- **Measured against D19 (`RoomReplayTest`, 2026-11-25, route to the exit, then plus both pauses):** required routes 5.43 to 11.08 s, 5.98 to 11.63 s with the pauses
  (forest-1 escalators 5.48 / 6.03, mob 6.75 / 7.30, traps 6.00 / 6.55; walls 5.55 / 6.10, fissure 9.30 / 9.85, glade 8.85 / 9.40, canopy 9.48 / 10.03; the slowest is the entry room's sweep of start times, up to 11.08 / 11.63) against the 20 s budget;
  collection routes up to 12.02 s, 12.57 s with the pauses (entry), against 30 s. Every route is asserted with the pauses added (`RoomReplayTest.within`, which prints the
  numbers); no limit was changed. The pauses are not part of the 20 s of a room's replay on a retry (retry stays at the room start), they are the cost of leaving.
- **Measured:** `AllocationBudgetTest`: the portal 0.0, 0.0, 0.0 B/frame (3 runs), the room-change ripple 0.0, 0.0, 0.0 (one `RippleEffect` reused by `RoomRippleFx`, restarted at each leave and enter; 3.2 to 3.5 while each change created its own), ceilings 8; the
  forest rooms with their portal still pass their own ceilings unchanged. Pool peaks (`PortalFxTest`, 30 to 144 fps): 184 of 256 motes and 27 of 48 lights.
- **Level end (#605, 2026-11-24, extends D123):** playtest 3 found no marker for the end of a level. The same `PortalFx` takes a second, deep amber ramp (`7a3a10 b8611c e8892e ffc277 fff0d6`, redder than the honey `e2b25a` and the gold `ffd23a`; slow swirl, no flicker) and is placed on the final `Checkpoint` of a level without a boss (forest-0, forest-1) and, in the boss level, at the right end of the boss room on the floor there once the boss is dead (`Level.placeVictoryPortal`). The portal is cosmetic and `Checkpoint` is unchanged; still light only and behind the hero. A kill that lands in mid-air first left the portal and the walk at the height of the jump (found 2026-11-25: 50 px above the floor), so the hero now comes down to that floor, through any one-way platform, before and during the victory walk (`Player.settleVictory`). Tests: `PortalFxTest`, `PortalPerExitTest`, `BossCombatTest`. The author approved the amber colour on 2026-11-25.
- **Boss exit ([#658](https://github.com/jlogicgames/edgard_in_kimeria/issues/658), author decision 2026-11-26):**
  the victory walk ends at the centre of the amber portal. The hero approaches from either side and
  reaches the exit floor before entering. The standard leave ripple plays with the level-exit sound,
  and the hero vanishes halfway through the 0.20 s hold. The post-boss healer dialogue opens after the hold.
- **Level end, accepted as built (author, 2026-11-25, #605):** forest-1's final `Checkpoint` is at y 0 on the tree's crown, so the oval reaches 4 px above the room: its top is cut off
  by the screen edge and the top branch covers part of it. The author chose to leave it there. The author also accepted the running-game check on web frames of forest-0 and forest-1;
  it rests on that acceptance alone: no run with a new player and no desktop run is recorded, and the boss level's portal was not captured.
- **State and input (`PortalPerExitTest`):** a real room change (leave, fade, switch, fade-in), a retry and a restart end in the same room, kept pickups, inventory and hero with the effects as without; the hero goes
  into the portal only on a leave (`Level.leaving`, set by `beginLeaving` alone, reset by every room start) and is held back only on a forward entry (`heroUnseen`; a retry, a restart and a collection return draw him at once); a direction held through the pause carries him on when
  the room starts, and a jump key held through it needs a fresh press (the exit reset). Coins are counted by `KimeriaGame` (`GameContext.coinsCollected`, a game-level counter the harness does not keep), not reachable from `Level`, so they are not in that comparison; the room change code does not touch them.
- **Licence:** `THIRD_PARTY_NOTICES.md` holds the pixelfx MIT licence and the Sprite Fusion credit; no pixelfx source is copied.
- **Not verified:** how the pauses and the ripple feel to a player (the #606 build was checked frame by frame, two room changes on desktop and two on web, not played); a new player finding the exits of `forest-1-bramble` and `forest-1-climb` without help;
  the frame rate with a portal on the web build ([#552](https://github.com/jlogicgames/edgard_in_kimeria/issues/552) and [#553](https://github.com/jlogicgames/edgard_in_kimeria/issues/553) keep those boxes open).
- **References:** [ART_DIRECTION.md](ART_DIRECTION.md) "Effects from pixelfx", D3, D19, D76, D116; review frames `docs/references/pixelfx/`.

## D124. The pickup halo and the fairy's glow become soft animated lights ([#544](https://github.com/jlogicgames/edgard_in_kimeria/issues/544), 2026-11-22)

- **Status:** Accepted (author, 2026-11-22: soft glows for pickups; for the fairy, brightened until every case clears 0.28). Amends **D76** (what the contrast gate measures) and **D82**
  (the fairy's glow and her own light). Playtest 2 finding F13: object highlights were too bright.
- **Decision:** `pickup-glow.png` and `fairy-glow.png` (and their grids and layout rows) are removed. A `Collectable` (not the coin) carries a `SoftGlowFx.PICKUP`; the fairy
  has `SoftGlowFx.FAIRY_SELF` for her own light and `FAIRY_TARGET` for the selected, passive and just-changed marks (up to 12 slots, one per target, each an oval hugging the
  target grown by 6 px). `SoftGlowFx` takes the look of pixelfx's orb and halo lights: a pool of soft light that breathes between 1 and 2 times its strength (two lights half a life apart),
  dots of light hugging the rim, specks drifting round it; additive, on `KIND_ORBIT`, fixed pools, a strength that dims a whole effect at once (selected 1, passive 0.3, changed 0.8
  fading, as before). The glow no longer bobs a 24 px disc; the strengths of D82 are unchanged.
- **Contrast (D76), measured by `check_contrast.py` against the two bounds of the effect (`SoftGlowFx.POOL_DIM` and `POOL_BRIGHT`, pinned against the real particle alphas by
  `SoftGlowFxTest`), old / new, no limit changed (0.28):**

  | Case | Old | New |
  | --- | --- | --- |
  | Bat wing jar, min / max outline | 0.353 / 0.420 | 0.432 / 0.504 |
  | Mushroom, min / max | 0.358 / 0.482 | 0.449 / 0.575 |
  | Coin (no light) | 0.702 / 0.891 | 0.702 / 0.891 |
  | Fairy body, worst frame | 0.308 (frame 0) | 0.292 (frame 0) |
  | Fairy glint big / small | 0.323 / 0.397 | 0.322 / 0.420 |

  The first soft version (her light 0.40 at 20 px, target light 0.22) fell below the floor on four fairy frames (0.262) and the small glint (0.232); her light was
  brightened to 0.6 at 28 px and the target's to 0.30 pool and 0.50 rim until every one of the 14 frames and both glints passed. Pickups improve because the soft light washes
  out less of their outline than the flat disc did.
- **A light that appears is running at once:** `SoftGlowFx.place` primes the pool (two lights at full alpha half a life apart) and every rim dot at its own age, so the first frame is inside the bounds the gate
  measures. Without it her own light was missing for about 1.2 s each time she appeared (on every room entry and retry), her contour fell to 0.269 to 0.278, and a new target or pickup started unlit, against D82's "full
  strength from its first frame" (`SoftGlowFxTest.aLightThatAppearsShowsAtFullStrengthOnItsFirstFrame` pins it; the gate's dim bound now holds from frame one). A `Collectable` places its light in its constructor, so pickups are lit from their first draw, through a new room's fade-in and the dark phase after a death.
- **Measured:** `AllocationBudgetTest`: pickups with the soft light 0.0, 0.1, 0.1 B/frame and the fairy's light and marks with a selected lever 0.1, 0.1, 0.1 (3 runs each, ceiling 8). Pool peaks (`SoftGlowFxTest`, three looks, 30 to 240 fps): 11 of 16 lights, 6 of 12 specks.
- **Not verified:** that pickups and the fairy are easy to find but not glaring in forest-0, forest-1 and forest-2 in the running game, desktop and web.
- **References:** [ART_DIRECTION.md](ART_DIRECTION.md) "Pickup cue", "The fairy helper", "Effects from pixelfx"; D76, D82, D123.

## D125. The spore puffball is redrawn as a crimson sac with particle spores and its own sound ([#558](https://github.com/jlogicgames/edgard_in_kimeria/issues/558), 2026-11-22)

- **Status:** Accepted by the author, 2026-11-22 (every recommendation of the proposal), from playtest F19 ([PLAYTEST_2.md](PLAYTEST_2.md)).
  Built; checked by the author since (see **Verified** below).
- **Context:** in the second external playtest the "killer mushroom" did not read as dangerous. The author described a white cap with a yellow
  ooze that keeps pouring out and drawing back: the shipped puffball (a pale cap on a stem, drawn like the harmless fungi) and its three-frame
  sprite cloud that grew and shrank every 0.25 s. D71 asks a trap to be visible before it acts, D93 that its act is seen and heard.
- **Decision (gameplay unchanged):** the clock, the shared warning (`TrapWarnings`: 0.8 s, 1.2 s with the assist), the 20x20 lethal rectangle, the
  4 s period and every placement and phase (D58, D110) stay as they are. Only the look and the sound change:
  - **Look:** a crimson, pear-shaped sac of the danger family with a lime mouth and veins (the lethal hue shows at rest). 6 frames: two breaths
    (0.6 s each), two swell steps, the torn `burst` (first 0.25 s of the cloud), the empty `spent` (rest of the cloud and the first 0.4 s of the calm).
  - **Spores as particles:** `effects.PuffballFx`, two `KimeriaParticleSystem`s (96 and 24 slots, from the measured peaks of 71 spores and 14 puffs in 40 seeds at 30, 60 and 144 fps over 20 s each; no new kind): crisp `KIND_GRIT` squares and a
    `KIND_SMOKE` haze plus a `KIND_GLOW` flash. A leak of specks in the second half of the swell; at the release a flash, a jet from the chimney,
    40 spores over the whole rectangle and 8 puffs; spores and puffs kept up while lethal; all cleared the frame the hitbox ends. Every quad stays
    inside the lethal rectangle (D5). A room that opens inside a cloud shows it at once (no sound). The sprite sheet `trap-spores` is removed.
  - **Sound:** a new `puffball_burst` (0.45 s, RMS -21.5 dBFS): a tear, a rattling spray and a wheeze. `spore_puff` stays the honey fungi's shared
    sound (D63). The puffball is no look-alike, so it no longer shares it.
  - **Apart from the false honey fungus:** shape (a sac against a tuft), colour (crimson against sulphur), rest (breathes on a clock against waits),
    cloud (crisp pixel spores against a swirling shader haze; since D152, an upward jet and haze against radial sparks and a ring) and sound.
- **Measured (2026-11-22):** `check_contrast.py` passes, no threshold changed: outline 0.655 to 0.686 (was 0.625 to 0.653). `AllocationBudgetTest`
  `puffballsLeakReleaseAndCloud`: 0.0, 0.3 and 0.3 B/frame in 3 isolated runs (ceiling 8); `Puffball.lethalTo` no longer builds a `Rectangle` per frame
  of a cloud (the box is built once). the 56 other generated sounds byte-identical.
- **Tests:** `PuffballFxTest` (containment on every frame at 30, 60 and 144 fps, the whole rectangle speckled on the first lethal frame, nothing
  outliving the hitbox, the leak only in the swell's second half, pool headroom, determinism, pause), `SporePuffSoundTest` (the puffball plays
  `puffball_burst`, never `spore_puff`), `SpriteSheetContractsTest` (6 frames).
- **Verified:** the sprites, the spores and the release seen and heard in the running game, desktop and web, checked by the author (their word)
  2026-11-24 ([#558](https://github.com/jlogicgames/edgard_in_kimeria/issues/558)); the sound accepted by the author 2026-11-28 ([#520](https://github.com/jlogicgames/edgard_in_kimeria/issues/520)).
- **References:** [TRAPS.md](TRAPS.md) (the card), [ART_DIRECTION.md](ART_DIRECTION.md), [SOUND_DIRECTION.md](SOUND_DIRECTION.md).

## D126. Up and Down interact, no two-button chords ([#548](https://github.com/jlogicgames/edgard_in_kimeria/issues/548), 2026-11-22)

- **Status:** Accepted (author, 2026-11-21, the author's own rule, playtest 2 finding F15, [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)); implemented. Reverses [D30](#d30-one-direction-for-pickup-and-mechanism-interaction) and the Action chords of [D18](#d18-directional-controls-steppe-double-jump-and-replay-target).
- **Decision:** Action is the sword and nothing else. **Up** picks up the nearest eligible carryable or uses the nearest eligible mechanism (D30's nearest-first selection and smaller-id tie-break are unchanged; while carrying, Up still reaches mechanisms). **Down** puts the carried object down (no effect empty-handed). Up and Down still climb ladders. No control needs two buttons.
- **Fresh press and hold:** interaction needs a fresh press, per device, latched like Action (`GameplayInput.upPressed()/downPressed()`; entry, resume and layout changes suppress a held key). Climbing stays on hold. A press that did something is spent: that held key does not also grab or climb a ladder until it is released and pressed again. Up and Down held together interact with nothing.
- **Touch stick:** the stick climbs as before, but counts as an interaction only past about 60 degrees from horizontal (`TouchControls.interactUpHeld()/interactDownHeld()`, tan 60 = 1.732), so a diagonal climb never picks anything up. The touch Action button always reads Sword.
- **Ladder overlap:** a stone or torch lying on a ladder: a fresh Up picks it up first and the next Up climbs. Down while carrying puts down on the floor, and at a ladder top it descends with the object (the ladder wins). Interaction does nothing while on a ladder.
- **Placement rule (every room, at load):** no hand-operated object (a `Trigger` not marked `throwActivated`, a `Stone`, a `CarryableTorch`) stands within 32 px (`Level.LADDER_CLEARANCE`) of a ladder zone, the union of its raised and lowered spans, so one Up never means two things. `Level.validateLadderClearance` throws at load; `tools/check_tiled_links.py` (`check_ladder_clearance`) fails the map; the test fixture `practice-test.tmx` moved its lever from x 448 to x 480.
- **Audit (2026-11-21, a script over the shipped maps):** `forest-0-ladder` (lever 120 px from the ladder zone), `forest-1-route` (80 px) and `forest-1-lever` (192 px) comply. `forest-1-guard`'s lever (id 63, x 2256) stood 16 px from the "Bridge" ladder (x 2288): moved to x 2240 (32 px, the floor lever's reach now x 2230.5-2265.5).
- **Text:** `ABOUT_BODY`, `ABOUT_BODY_LEFT_HANDED`, `ABOUT_GAMEPAD` and `ABOUT_GAMEPAD_LEFT_HANDED` (en approved by the author, translated for uk, pl, de, be; native review under #369) no longer name Action chords; the labels above the hero read "W: Pick up - Stone", "W: Turn on - Lever", "S: Put down - Stone". `NO_ACTION` and `DIRECTION_CONFLICT` are removed from the five catalogs and `Msg`; `ATTACK` stays (the touch button).
- **Measured (2026-11-22, headless, scripted hero):** the replays no longer swing the sword to pull a lever, and the D19 times are unchanged: `forest-1-escalators` 5.48 s (`RoomReplayTest`), `forest-1-traps` 6.00 s; the `forest-1-guard` roof route is 7.33 s with the lever 16 px farther left (7.4 s pinned, within the 0.1 s tolerance), melee 6.50 s, fireball 5.82 s, lure 4.53 s. Tests that hold Up now press it fresh after a released frame, and one fuzz test (`Forest1CombatTest` roof) no longer presses Up beside the lever, where a fresh Up pulls it.
- **Allocation (2026-11-22, `AllocationBudgetTest`, whole class, two runs each, B/frame; no ceiling changed):** the scenes are noisy and bimodal between runs (JIT), so the table gives both runs. A first version of the input code read `Gdx.input` more often per frame and the test's proxy input allocates per call (about 24 B), which showed as +48 B in every scene; the keys are now read once and the per-frame arrays are fields, so no scene is above origin/main.

| Scene | origin/main | this change | ceiling |
| --- | --- | --- | --- |
| forest-1 lever room riding the lift | 512 / 512 | 367 / 377 | 620 |
| forest-1 guard room | 520 / 520 | 232 / 232 | 1280 |
| forest-1 hive room | 512 / 512 | 251 / 247 | 590 |
| forest-1 escalators room | 512 / 512 | 320 / 320 | 620 |
| forest-1 route room | 512 / 512 | 320 / 320 | 1130 |
| forest-1 bramble room | 512 / 512 | 440 / 440 | 620 |
| forest-1 deadfall room | 512 / 512 | 320 / 440 | 620 |
| forest-1 mob room | 470 / 464 | 440 / 328 | 620 |
| forest-1 tree room | 448 / 448 | 448 / 328 | 990 |
| forest-1 lever room | 448 / 448 | 448 / 328 | 620 |
| forest-1 route room riding the lift | 448 / 448 | 448 / 448 | 1130 |
| forest-2 room 0 with fireflies | 480 / 496 | 472 / 360 | 625 |
| forest-2 fissure room | 448 / 448 | 448 / 448 | 590 |
| forest-2 room 2 with mob kill blood | 576 / 576 | 288 / 288 | 1250 |

- **Stone-throw scene** (`AllocationBudgetTest`, median of throw minus no-throw pairs, ceiling 16 B/frame, unchanged): 3.5 / 3.5 on origin/main, 4.7 / 4.7 here (an earlier origin/main run read 2.4). The difference is about 1 B/frame, from the two extra `isKeyJustPressed` reads per frame that the test's proxy input boxes and allocates (D126 reads them for the sub-frame tap rule); the game code allocates nothing new, and the scene stays far under its ceiling.
- **Checked in the running game** by the author, 2026-11-24 ([#548](https://github.com/jlogicgames/edgard_in_kimeria/issues/548)): pick up, use, put down and climb with Up and Down only, on keyboard in both layouts, gamepad and touch; a stone on a ladder; the feel of the 60 degree line and the pad and touch hysteresis (press at 60 degrees or a 0.4 pad axis, release below 55 degrees or 0.3) on real devices.
- **Hysteresis and taps:** an interaction edge needs a press at the line and a release below a lower one (touch 60 to 55 degrees, pad stick 0.4 to 0.3), so a resting finger cannot chatter a lever; a key tap shorter than a frame (the web) counts through `isKeyJustPressed`, like Action. Down at a ladder top descends even inside the short regrab pause after a step-off.
- **Gates:** `DirectionalActionsTest` (rewritten: fresh press, spent press, the ladder-overlap order, the touch angle, the placement rule), `LadderLessonTest`, `LeverLessonTest`, `StoneLessonTest`, `TrapsLessonTest`, `Forest1LeverLessonTest`, `Forest1RouteTest`, `FairyOffscreenTest`, `SideBarTouchLayoutTest`, `RoomReplayTest`, `AllocationBudgetTest`, `test_check_tiled_links.py`, `validateTextStyle`.
- **References:** [DIRECTIONAL_CONTROLS.md](DIRECTIONAL_CONTROLS.md), [GAMEPLAY.md](GAMEPLAY.md#controls), `.agents/skills/kimeria-input-flows/SKILL.md`, [PLAYTEST_2.md](PLAYTEST_2.md) F15.

## D127. The tutorial lever drives a lift, not the torch (amends D34; [#549](https://github.com/jlogicgames/edgard_in_kimeria/issues/549), 2026-11-22)

- **Status:** Accepted (author, 2026-11-21, playtest 2 finding F14); implemented. Amends [D34](#d34-the-tutorial-lever-lesson-rule).
- **Decision:** in `forest-0-lever` the lever (id 41, x 376) starts and stops a lift (`Escalator` id 40, x 432, y 256, 32 x 16, vertical, `offNeg` 3, `running` false) instead of lighting a torch. The lift hangs above the walking line (its deck bottom is y 272, the hero's top), so it rests, runs or stops part-way without ever touching the floor route: the exit (x 512) is never gated, after death, Restart Level and in every lift state (D26). A one-way step (id 142, x 400, y 304) and a two-piece ledge (ids 143, 144, x 472-536, y 160) give the curious player a ride: jump on the step, step onto the lift at its rest, ride to the ledge. The ledge carries nothing.
- **Cards:** `forest-0-lever` introduces lever, lever-platform and honey-fungus (tutorial rooms are exempt from the two-element cap, D72); `forest-0-platform` develops lever-platform and keeps falling-stone as its new element.
- **Text:** `HINT_LEVER_TORCH` "Use the lever to start the lift or stop it" and `HINT_LEVER_EXIT` "Lift moving or still, the way is open. Head for the exit" (D97 formula); the key names are kept. `HEALER_TALE_FAIRIES` still names the torch handle; the fairy's own line is `HEALER_TALE_FAIRY` ([#539](https://github.com/jlogicgames/edgard_in_kimeria/issues/539), D132).
- **Measured (2026-11-22, `LeverLessonTest`, scripted hero):** walk, pull, walk to the exit 4.25 s (about 4.3 s before; the lift sits above the floor route, so it adds no time). Not a novice playtest.
- **Not verified:** whether a new player sees the lift move and understands the ledge (the stopped-lift cue is the weakest, #418/#419). **Checked in the running game** by the author, 2026-11-24 ([#549](https://github.com/jlogicgames/edgard_in_kimeria/issues/549)): a pull, the lift moving, the hint, desktop and web.

## D128. The leg-hold trap replaces the forest Bomb ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561), 2026-11-22)

- **Status:** Accepted by the author, 2026-11-22 (through the orchestrating session): the card and its eight recommendations; then, after three redraws, **the hidden look** ("the trap approved": a real leg-hold lies on the ground under leaves), **the floor placement
  at x 496, Bat 43 with a shortened patrol, and the 6 px open / 14 px snap boxes** ("Yes to both"). From playtest 2 F27 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)). Amends
  [D51](#d51-forest-3-renamed-forest-2-the-bomb-stays-a-separate-trap), whose "the forest Bomb stays" no longer holds. Built and tested with a scripted hero; the sounds heard and the trap checked in the running game by the author, 2026-11-24
  ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561)).
- **Decision:** the only forest `Bomb` (`forest-entry`, id 54, x 656) is replaced by a **leg-hold trap** (Tiled type `LegHold`, [TRAPS.md](TRAPS.md#leg-hold-trap-leghold)), a hunter's trap of hardwood jaws, bone teeth and crimson sinew lying flat
  under leaf litter. The exploding stumps and root (D47) stay. The `Bomb` is for the Fortress ([#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)): its class, art, shader and tests are kept, and its tests run on the fixtures
  `bomb-test.tmx` and `bomb-rooms-test.tmx` since no forest map places one.
- **The trap: DISGUISED (D71)**, family touch. The rest frame is a 5 px mound of leaf litter; the **always-drawn cue**, the same on every instance, is two bone tooth tips through the litter, a sinew wrap at each hinge and a peg with its cord. The telegraph is the
  litter shivering and the jaws' rattle; the teaching room is `forest-entry`, whose card introduces `leg-hold`, and its first meeting is the trip-and-stand pocket at x 478 (D109): there the cue, the tell and the act (leaves burst, jaws spring up to 14 px, snap empty, shut, leaves settle) play on one object
  before any lethal choice. The litter kills on contact at once (a 24×6 px box, floor−6..floor, as drawn); entering the 24 px zone starts the shared D7 warning (0.8 s, 1.2 s with the assist, sampled once, not cancelled by leaving);
  then the jaws snap empty (0.1 s of a 24×14 px arch), stay shut and harmless for 2.0 s (and shut while a foot is on them) and re-arm. Answers, all free (D26): stand short of it, let it snap and walk over it shut; jump the 6 px litter; or snap it from afar with a thrown stone
  landing on it (`LegHoldProjectilesTest`: 22 throw positions hit, the stone is not consumed). **A fireball cannot snap it**: it flies at floor−19..floor−9 and passes over the flat litter (pinned by the same test); no answer needs ammunition, so that costs nothing.
  Monsters are not caught (the author's Q3: a later develop). It is a new element (`leg-hold`): its answer is not any earlier trap's. Consequence (D93): `leghold_snap`, the leaf burst and five chips, hit or miss.
- **Decisions of the build, each approved (2026-11-22) and with its reason:**
  1. *Placement: the floor at x 496-528, not the proposal's ledge (x 448-480).* The ledge (Platform id 122) is not on the required route (the route walks the floor under it, found when the scripted route died on the jaws as it passed under the ledge). The trap
     stands where the stair's jump lands (hero centre about x 480); the pocket is at **x 478**, inside the zone (from x 476) and 16.5 px clear of the litter (the body's edge to x 500), beat 3 of 4, retry 4.63 s (`RoomReplayTest.theLegHoldRetryIsAboutFourSeconds`).
  2. *Bat 43* moved from x 512 (patrol x 496-608, 16 px from the approved jaws: the 96 px first-meeting clearance fails) to **x 672 with `offNeg` 1 (patrol x 656-688)**. The first try (patrol x 624-688) died at the pit-2 landing when the mastered route started 0.8 s late
     (measured by `RoomReplayTest.theExitIsReachedSafelyPastBat43AtEveryBatPhase`); with x 656-688 the route, started 0 to 4 s late in 0.2 s steps, is never hit and the Bat's patrol stays 16 px short of the exit. (Every offset runs; at 2.6 to 4.0 s the scripted hero lands on the ledge above the trap, which cannot see him there, so the script waits for the snap only on the floor and walks off the ledge's end.)
  3. *Boxes 6 px open, 14 px snap.* The open box is the litter as drawn (24×6 px); the snap arch is the approved floor−14..floor. The sprite is 32×16 to draw the 14 px jaws.
- **Rooms:** `forest-entry` introduces `yellowmob` and `leg-hold` (two, D72), `Develops` is empty (the Bomb's develop of `touch-explosive` is gone); beats `yellowmob@192, bat-enemy@352, leg-hold@496, bat-enemy@672`.
  **Mastered route 6.83 s to 8.37 s** (the hero waits about 1.0 s for the snap and fights the Bat at the exit): the `RoomReplayTest` pin `ENTRY_S` and the card's `Beat time` changed with it, measured, not loosened (three identical attempts; all coins 12.02 s,
  collection return 7.00 s); 2.09 s per beat, inside the 1.5 to 4.0 s band. `ENTRY_JUMPS` is unchanged. `FirstMeetingPocketTest.forestEntryTheLegHold` pins the pocket and the trip-and-stand condition (the zone reaches 24 px past the litter);
  `aBombFailsTheTripAndStandCondition` now measures the Bomb on `bomb-test.tmx`.
- **Allocation (`AllocationBudgetTest.legHoldsRattleAndSnap`, four leg-holds cycling, 3 isolated runs):** 0.0, 0.0 and 0.0 B/frame against the ceiling 8, unchanged.
- **Contrast (`validateContrast`):** `LegHold` 0.412 at worst at the placed trap over the night, with the moon rim (the litter's lit edge), and the cue's two bone tooth tips on their own 0.608 and 0.601 (`LegHold:tip`, `LegHold:tip2`). It was 0.537 for the earlier open-jaw art and 0.077 without the rim.
- **Checked in the running game** by the author, 2026-11-24 ([#561](https://github.com/jlogicgames/edgard_in_kimeria/issues/561)): the look, the feel and the sounds on a real output. **Not done:** the Fortress placement of the Bomb ([#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)).
- **Update (2026-12-04, playtest 4, [D190](#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04), open):** a tester did not recognise the resting look as a trap (screenshot, `forest-2`); the author has not decided whether the look changes ([#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799), proposal: keep it disguised, make the shape read as a leg-hold). The disguised look stands until then.


## D129. The lance root replaces the forest's ember fissure ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562), 2026-11-22)

- **Status:** Accepted by the author, 2026-11-22 (the lance root, candidate A, with the proposal's recommendations), from playtest 2 F28 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)).
  Amends [D91](#d91-the-ember-fissure-a-clocked-fire-jet-from-a-floor-crack-taught-in-forest-2-366-2026-11-17). Built and tested with a scripted hero; the sounds heard and the look checked in the running game by the author, 2026-11-24 ([#562](https://github.com/jlogicgames/edgard_in_kimeria/issues/562)).
- **Decision:** both `EmberFissure` objects of `forest-fissure` (ids 151, 152) became a **lance root** (`LanceRoot`, [TRAPS.md](TRAPS.md#lance-root-lanceroot)): a bark burl with crimson heartwood on the floor line that,
  on the clock, lifts its lips, then lances a sharpened root 96 px straight up and sinks it. The fire jet does not fit the forest (F28); it returns later as a Swamp geyser
  ([#105](https://github.com/jlogicgames/edgard_in_kimeria/issues/105), [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399)).
- **Same machine:** D91's rhythm, warning, lethal column, counters, load rules and beats are unchanged (period 3.5 s, jet 1.0 s, 8 px × 96 px, phases 0 and 1.75, `period >= jet + 1.2 + 0.8`). In code `LanceRoot extends EmberFissure`
  (a protected constructor takes the sheets, two spark hooks differ): the clock and the column are one implementation, and `LanceRootTest` pins step for step that the two have the same phases, frames and column
  at both assist values. The map's types, the sounds, the particles and the art differ. `EmberFissure` keeps its code, art (`trap-fissure`, `trap-ember-jet`), sounds (`fissure_rumble`, `ember_jet`) and tests, and `fissure-test.tmx`.
- **One element (the author's Q5):** `clocked-column` in the registry for both types (`LanceRoot`, `EmberFissure`; was `ember-fissure`), a reskin by the rule: the answer is the same. `forest-fissure` introduces it;
  its card keeps the same beats (`clocked-column@3232, clocked-column@3360, beetle@3508`), beat time 9.30 s and pocket at x 3200; the map and the tests changed by the object type only. The `EmberFissure` catalogue row
  keeps `forest-fissure` as its teaching room (the room shows its element) and says no Forest room places it since this decision.
- **Look:** `trap-lance-root` 16×12 × 6 and `trap-lance-shaft` 8×16 × 4 (the column's tile and a bone tip). The column is **pale bleached wood round crimson heartwood with dark bark rings, a bone tip**: an ink outline vanished on the night
  (0.069), and the pale edge carries it. Contrast at the placed roots: burl 0.449, shaft 0.529, tip 0.482 at worst (the burl has the moon rim; the repeating tile has none).
  Particles: soil specks hop from the lips in the warning, six bark chips fall as the root sinks (`KIND_GRIT`), every thrust, hit or miss (D93). Sounds: `root_creak` (warning), `root_thrust` (the thrust), voice-synth, seeds 7403 and 7404.
- **Allocation (`AllocationBudgetTest.lanceRootsCycle`, four roots, 3 isolated runs):** 1.1, 1.1 and 1.2 B/frame against the ceiling 8, unchanged (the ember fissure's own figure is 1.1).

## D130. Decor trees and bushes are solid and calm, and a trunk is apart from the ground (amends D76 and D120, [#555](https://github.com/jlogicgames/edgard_in_kimeria/issues/555), 2026-11-24)

- **Related:** [#596](https://github.com/jlogicgames/edgard_in_kimeria/issues/596) covers the same trunk and soil gap.

- **Status:** Accepted direction (author, 2026-11-21, playtest 2 F17: "trees and bushes are drawn properly, opaque and clear, a bit
  darker than the active elements; everything important is bright"); the red-brown bark and the measured bounds await the author's
  review in the running game (#555 keeps that box open). Amends [D76](#d76-three-contrast-tiers-background-decor-active-344-playtest-f15-2026-11-16)
  (one new decor limit, every old limit unchanged) and [D120](#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21)
  (the play layer's trunk hue).
- **What was already done by D120 and D122:** the decor sheets are opaque (binary alpha, no enclosed hole in `decor-trunk`,
  `decor-snag`, `decor-crown`, `decor-bush`) and drawn in dark real colours, not grey ghosts (D120); every branch, falling branch,
  hive and deadfall bough grows from a brown trunk or snag (D122, `check_branch_roots`, 3 to 9 px of root over the bark). Those trunks
  are the "brown copies of the background trees" the issue asked for: a tree in the play plane, brown, under each branch. Literal
  copies of the parallax trees were not made: D120 keeps the scenery bluer with depth, and a second brown tree kind would only repeat
  the trunk. The falling platforms are all the rotten log since PR 590 (the author: "replace all flying logs with the rotten log over
  the pit, with its behaviour"); the log has no tree by that choice, and no support is added for it.
- **Decision:** the D76 decor limits stay (outline at most 0.20, body 0.08 to 0.20, p90 chroma at most 0.10): measured on
  `forest-1-tree` and every other placement they keep the decor a step under every active sprite (active at least 0.28). One limit is
  added: a **trunk kind** (a `Decor` kind drawn behind the play tiles, D122: trunk, snag) keeps a mean OKLab distance of at least
  **0.02** (one just-noticeable step, the unit of D76's reasons) from the nearest terrain colour (every colour of
  `art/terrain/forest/terrain.grid` but its decor-tier keys `A B D E F H I J K u v w`).
- **Why:** the D120 bark used the soil's own browns (bark `302419` against soil `2f2117`, `251a10` against `22180f`): mean 0.012 from the
  nearest terrain colour, so a trunk standing on the floor read as a pillar of earth, and the terrain sheet does have one-tile pillars
  and rock walls (#547). A lighter or darker bark alone cannot leave the soil, whose ramp covers L 0.12 to 0.48; a hue step can.
- **Recolour (palette lines of `art/objects/decor/trunk.grid` and `snag.grid` only; every pixel, frame and size unchanged):** the
  bark keys `k f d m r l` become a red-brown pine bark, hue 35 (was 62), C 0.036 (was 0.026), each key 0.01 lighter: `1c0805`,
  `220e09`, `28130e`, `2e1813`, `39231d`, `47302a` (were `140a03`, `1a0f06`, `20150b`, `251a10`, `302419`, `3d3126`). The moss `g` and the
  lichen lit edge `h` are unchanged. It stays brown and in D120's chroma band, and it sits nearer the active branches' collar
  (`4a2e1c`, hue 53) than the soil does. The other decor (bush, crown, vine, look-alike) is not a column and is not changed.
- **Measured (2026-11-24, `check_contrast.py`, worst placement; before / after):** from the terrain colours, trunk 0.012 / 0.026,
  snag 0.012 / 0.026. Trunk outline 0.076-0.144 / 0.074-0.142, body at most 0.140 / 0.142; snag outline 0.079-0.119 / 0.080-0.120,
  body at most 0.103 / 0.114. Bush 0.120 to 0.135 (body 0.134), crown 0.026 to 0.165 (body 0.159), vine 0.099 to 0.100, look-alike
  0.129 to 0.130, unchanged. Report only (not trunk kinds): vine 0.015 and look-alike 0.014 from the terrain colours, bush 0.033,
  crown 0.033.
- **Gate:** `tools/check_contrast.py` `check_trunk_soil` (in `validateContrast`; the trunk kinds are read from `Decor.java` through
  `check_tiled_links.decor_trunk_kinds`), `tools/test_check_contrast.py` `TrunkSoilTest` (the old bark fails, the new bark passes,
  the shipped trunks pass); `DecorTest.theTreesAndBushesAreSolidWithNoTranslucentPixelAndNoHole` pins the opaque trunk, snag, crown
  and bush (alpha 0 or 255, no enclosed hole, every bush frame). No threshold or tolerance was loosened.
- **A branch's root blends into the trunk bark (revises D122's joint; the author, 2026-11-24, on the rotten branch: "a completely
  different colour and an obvious cut. Make the colour near the edge change gradually into the trunk's colour"):** on every branch
  that hangs on a trunk, the last 5 to 8 px at the root ramp row by row, with staggered steps, from the branch's own colours through
  a half step (an OKLab midpoint typed per colour) into the trunk's bark (`47302a`, `2e1813`, `28130e`, `220e09`), and flare a row up
  and down into a bark collar; the outermost column is the trunk's furrow `220e09`, the pixel the trunk draws under it. Hand-typed in
  `rotten-perch.grid` (intact, crumble1, crumble2; columns 0-6), `branch.grid` (resting, rustle, sag; columns 0-5, the D71 crack
  band at 6-11 untouched; `falling` keeps its broken end), `perch.grid`, `hive.grid` (rest to bare) and `deadfall-bough.grid`
  (columns 104-111); the `-left` frames are flips and the deadfall is mirrored in code, so both sides match. The old collar key `J`
  (`4a2e1c`) is gone; `RIM_KEEP` keeps the ramp keys. The rotten branch keeps its rot and split along its length, none at the joint.
  *Redrawn by [D150](#d150-the-branches-are-redrawn-and-the-falling-branchs-split-stays-on-the-trunk-556-2026-11-27) (2026-11-27):
  the ramp at the root stays; the crack band at columns 6-11 and the falling frame's broken end are replaced, and the three
  branches' outlines have new measured values there.*
  Boxes, triggers and timing are unchanged; `check_branch_roots` passes as before (3 to 9 px over the bark). Active outline at worst,
  before / after: rotten branch 0.290 / 0.281 (its rimmed end at the frame's edge was its brightest edge; the furrow-coloured edge
  column is what keeps it over the 0.28 floor, a lighter bark edge measured 0.265), falling branch 0.492 / 0.375, hive 0.395 / 0.324,
  sound branch 0.388 / 0.391 (left 0.413 / 0.380), deadfall bough 0.430 / 0.411. No threshold changed.
- **Checked in the running game** by the author, 2026-11-24, desktop and web: trees and bushes solid and calm, important objects brighter, the
  branch and the log not hung in the air (#555).
## D131. Two room touch-ups from playtest 2: the stone lip hangs a third lower in forest-0-platform, and forest-1-lever says what its lever moves ([#550](https://github.com/jlogicgames/edgard_in_kimeria/issues/550), [#554](https://github.com/jlogicgames/edgard_in_kimeria/issues/554), 2026-11-24)

- **Status:** Accepted by the author, 2026-11-24, from playtest 2 F18 and F22 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)); the before and after frames are `docs/references/rooms/550-forest-0-platform-*.png` and `554-forest-1-lever-hint.png` (composed renders, not screenshots). Built and checked with a scripted hero and the gates; the look checked in the running game by the author, 2026-11-24.
- **#550 (F18):** `FallingStone` 79 gets `lipTop` 128 (screen y 120, one third of the 360 px view; was the default line y 8, the camera's top edge). The lip hangs under a soil block (tiles 42, 9, 44 over 62-64, x 2528-2576, y 96-128, drawn only: the stone falls through its column) under a canopy lobe (rows 0-5); the two side canopy clumps grow to y 80. Vines 97, 98, 99 hang from y 80 at x 2476, 2614, 2658 (were y 0 at x 2476, 2616, 2680); two collision slabs (ids 183, 184: x 2448 and x 2592, y 0, h 80) are their anchors. The x moves keep the D76 decor body band 0.08 to 0.20 (the old x at y 80 measured 0.073 and 0.076); the band is not changed. **Thin margins:** at y 80 the vines at x 2476 and x 2614 measure 0.083 and 0.082 against the 0.08 floor (x 2658: 0.108); the gate is deterministic, but a later change to the forest-0 backdrop can tip them (re-measured after the merge of #603: unchanged). The stone lip at y 128 measures outline 0.544, body 0.348 to 0.389. `tools/parallax_game.py`, the installer the map gate demands, renumbers the layer ids of `forest-0.tmx` and `forest-1.tmx` (every scenery and foreground layer, `nextlayerid`, `nextobjectid`), so those two diffs are larger than the change; a second run changes nothing. The stone body, zone, landing (y 320), shadow, fall timing and the D19 time (11.85 s) are unchanged.
- **Pins changed with the map (AGENTS.md: never silently):** `RoomCeilingTest` forest-0's lip y 8 becomes 128; `HangingVineTest` no longer demands a vine's top edge on the room's ceiling line, but on the ceiling line or the underside of a solid block (the rule `check_tiled_links.py` already had, so the vine decision of #239 step 5 is widened to match).
- **#554 (F22):** `forest-1` gets a `Hints` layer with one zone over `forest-1-lever` (x 4320, w 640, whole height), message `HINT_LEVER_BOTH` "Use the lever to move the ladder and the platform" (49 characters, D97 lever form, "platform" per the glossary; the same verb "move" in uk, pl, de, be). The author first approved "Use the lever to lower the ladder and stop the platform" and then replaced it: that text is true only before the first pull, while a zone message must be true in every state of the room (D33, D48), and "move" holds with the ladder up or down and the platform running or stopped, no `controls`. This is an exception to D33's "a level with no `Hints` layer shows none", for this room only; `forest-1-route` stays silent, because it tests the lesson (D67, D86).



## D132. Things fly to where they go: one flight helper for the pickup, the hand-over, the elixir and the fairy ([#539](https://github.com/jlogicgames/edgard_in_kimeria/issues/539), [#540](https://github.com/jlogicgames/edgard_in_kimeria/issues/540), [#541](https://github.com/jlogicgames/edgard_in_kimeria/issues/541), [#557](https://github.com/jlogicgames/edgard_in_kimeria/issues/557), 2026-11-24)

- **Status:** Accepted by the author, 2026-11-24 (the flights proposal, with every recommendation; the proposal file was deleted when this landed, its content is this entry), from playtest 2 F11, F25 and F29 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)). Built and tested headless; the look, the timing and the two new sounds checked in the running game and heard by the author, 2026-11-24.
- **Decision:** one cosmetic helper, `effects.FlightFx`, flies a cached sprite from A to B in screen space (a quadratic Bezier bowed up, an ease, whole pixels, a fade near the end, a `KIND_FLAME` trail and an optional landing twinkle). Fixed 12 slots and 48 trail sparks, no allocation. It reads no state, takes no input and nothing waits for it. It advances only in `update` (a pause freezes it), with real dt clamped to 1/20 s (never the assist's time scale), and is cleared on death, retry, level load, a room change and when the screen closes.
- **#557 pickup:** after the unchanged state change, `Collectable` calls `GameContext.startPickupFlight`; `KimeriaGame` projects the item's world point to the screen and starts a 0.12 s pop (rise 6 px, 16 to 20 px) then a 0.40 s ease-in flight (arc 24 px, 20 to 10 px, fading over the last 35%) to `Hud.slotCenter(type)`: the coin icon or the newest inventory slot. It lands with a four-spark twinkle; no new sound.
- **#540 icons:** each checklist row is the item's HUD icon (20 px, no new art) and the old `[+]`/`[-]` text; a missing item's icon is drawn at 0.25 brightness. `CHECKLIST_Y` is 16 and rows are 21 px apart, so the rows end at y 79, 5 px above the choices. Widest row in five languages: 128.0 of 206.0 px beside the icon.
- **#541 hand-over:** when the paid dialogue opens (after `brewElixir()` has settled everything) the three icons wait in a column at the left of the middle column (the message wraps to their right, so they never overlap it in any language) and take off at 0.5, 0.7 and 0.9 s (bat, mushroom, one coin for the coins), 0.6 s each to the healer's portrait; the elixir (the boss-HUD flask at 2x) leaves the healer at 1.7 s for 0.8 s to Edgard, and a soft green light breathes on his portrait for 0.6 s. New sounds `handover` (three arrivals) and `elixir`. With instant text there is no flight, only one `elixir` sound.
- **#539 fairy:** the start tale shows the fairy on **`HEALER_TALE_FAIRY`**, not the issue's `HEALER_TALE_FAIRIES` (that line speaks of the old handles; she is introduced on the fairy line): she twinkles in beside the healer's portrait (0.4 s), flies 0.9 s to Edgard's window and hovers beside his head with a bob, at 2x with her own light, until the dialogue closes. Her path and hover stay at least 8 px clear of the thread's rectangle (`HealerFlightsTest`). With instant text she is at the hover spot from the first frame.
- **Sounds:** `handover.wav` (0.12 s, seed 4801, -19.4 RMS / -13.9 peak) and `elixir.wav` (0.58 s, seeds 4901 and 4902, -19.0 / -11.7); every other sound is byte-identical.
- **Allocation:** `AllocationBudgetTest.pickupFlights` 0.0, 0.0 and 0.0 B/frame; `dialogueFlightsAndTheFairy` (the fairy) 0.4, 0.4 and 0.4 B/frame (0.0 in a reviewer's run) and `paidScreenHandOver` (a real paid dialogue, a new one every 300 frames, the event included) 2.7, 2.5 and 2.5; the dialogue screen scenarios still 0.4, 0.1 and 0.0 against the ceiling 8 (3 runs each, 2026-11-24).
- **References:** [HEALER.md](HEALER.md), [ART_DIRECTION.md](ART_DIRECTION.md) ("Dialogue screen (D78)", "Pickup burst"), [DEVELOPMENT.md](DEVELOPMENT.md) (particles), [SOUND_DIRECTION.md](SOUND_DIRECTION.md), D78, D82, D116, D124.



## D133. The opening is a tale on an open book ([#535](https://github.com/jlogicgames/edgard_in_kimeria/issues/535), [#536](https://github.com/jlogicgames/edgard_in_kimeria/issues/536), amends D77, 2026-11-24)

- **Status:** Accepted by the author, 2026-11-24, on the proposal of the same day with every recommendation: the English text as written, the fairy as the third gift, palette A (warm parchment), the ending stays black, 20 px text on the book. Playtest 2 F5 and F6 ([PLAYTEST_2.md](PLAYTEST_2.md), [D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)). The uk, pl, de and be leaves are machine-quality drafts with each language's own tale formulae, for native review in [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369).
- **Text:** `INTRO_STORY` becomes six keys, `INTRO_LEAF_1` to `INTRO_LEAF_6`, two paragraphs each, in all five catalogs. The healer tells it as a tale with a frame that matches the ending's ("Hear my tale of Kimeria ... the tale is yet to come"): "Once upon a time", "fair beyond telling in a tale or writing with a pen", word that flew far and wide, "whether his road was long or short", "a tale is soon told, but a deed is not soon done"; threes: the three things the curse takes, "no king and no prince, only a man with a sword", the three gifts. Every fact of [STORY.md](STORY.md) is kept; the one addition is the fairy as the third gift (D82). The breaks between leaves are the author's, never the font's; the limit per leaf is three paragraphs and 300 EN characters ([TEXT_STYLE.md](TEXT_STYLE.md) section 3). EN is 1334 characters, about 1.5 minutes of reading (the shipped opening was 790). The optional cuts of the proposal were not made.
- **Book:** an open book fills the screen (cover (16, 10)-(624, 326), two leaves of 290 x 298 px, spine at x 320), drawn from `art/ui/intro-book/*.grid` and composed by `tools/intro_book_sprites.py` into `assets/images/ui/intro-book.png` (640 x 360, opaque) and `intro-leaves.png` (the two leaves, for the leaf in flight). Palette A: walnut and gilt as the dialogue screen (D78), parchment `b8a47c`, a silver-cord bookmark (the healer's thread, #228). Look and rules: [ART_DIRECTION.md](ART_DIRECTION.md), "Story book". Contract: opaque, at most 256 palette entries (`validateSpriteArt`).
- **Text on the book:** the story font is 20 px (`FontSizes.STORY`, a size already baked, so no rebake: the 16 px body filled half a leaf), dark ink `2a1a10`, left-aligned in a 236 px column at x 56 (left leaf) and 348 (right leaf), paragraphs 20 px apart, first line 40 px from the screen top and nothing below 304 (`IntroPages.TEXT_TOP` and `PAGE_BOTTOM` unchanged). Ink on the parchment colours a column sits on is at least 4.5:1 (`test_intro_book_sprites.py`; 6.9:1 on the main leaf colour).
- **Reading:** a page is a leaf, two leaves are a spread (`IntroPages.ofLeaves`, `IntroScreen.openBook`). The left leaf's paragraphs fade in as before (0.9 s each, 1.6 s apart); a press shows the rest, the next press moves to the right leaf of the spread (no fade, no flight; the left text stays); a press on the right leaf, once whole, turns the spread: both leaves' text fades over 0.4 s, then the right leaf flies over the spine for 0.4 s (`FLIP_SECONDS`, `IntroBook.draw`) and the next spread's left leaf starts. The last leaf fades to black. A press is ignored during the turn.
- **Unchanged:** the skip hint and every skip key and button (D118, D77: Esc, Back, B, Start, the touch button at (606, 22), which lies over the cover's top-right corner and keeps its white outline); fresh-press paging and the 0.6 s input lock after a leaf starts and after it is whole (`IntroInput`); Instant text (a leaf appears whole, turns at once, no fade and no flight); the page-turn cue at (320, 330) under the book; the ending (black, the arms over its text, D95). A language that ever had an odd number of leaves would leave the last right leaf blank; leaves are fixed per key, so there are six everywhere.
- **Measured:** every leaf fits in all five languages (`IntroPagesTest.everyLeafFitsItsPageInEveryLanguageAndKeepsTheTaleLimits`); the longest, German leaf 5, ends at 240 px of the 304 px bottom (the proposal's long drafts measured the same). Allocation (`AllocationBudgetTest.introBook`, 240 leaves, the skip hint queued every frame, the touch skip button polled and drawn, the harness's input proxy of 120 B/frame subtracted as in D77): 0.0 B/frame with instant text off (175 frames with a leaf in flight) and on, against the ceiling 8; `pagedIntro` (the ending's greedy path) 0.0 B/frame. No threshold or tolerance changed.
- **Update (story text size, [#615](https://github.com/jlogicgames/edgard_in_kimeria/issues/615), 2026-11-25):** the author found the story text hard to read on the parchment (the 20 px face has one pixel strokes) and asked for the font of the title, which is the same QuestSquare at 30 px with two pixel strokes (`FontSizes.STORY` 20 to 30, an already baked size, no rebake). Tried first and dropped: a double strike with 1 px letter spacing (merged in PR 626, reverted by this change); it was heavier but the author still found it hard to read. At 30 px the column holds 23 to 26 characters a line and a leaf (264 px) nine lines of one paragraph or eight of two, so the six leaves of two paragraphs (1334 EN characters, de 1551) do not fit (270 to 480 px needed) and the tale is **cut into twelve leaves, six spreads**, in all five catalogs (`INTRO_LEAF_7` to `INTRO_LEAF_12` are new). **The words are unchanged**: every leaf's text is cut from the old text at the same places in all five languages, at sentence ends, and at a colon where a sentence alone fills a leaf in German (leaf 7 ends at "a wandering warrior:", leaf 9 at "three gifts for the road:"); a paragraph break stays where it was. The per-leaf limit of [TEXT_STYLE.md](TEXT_STYLE.md) section 3 becomes one or two paragraphs and 200 EN characters (the longest is 160), the paragraph gap is one line of the 30 px font. Column, leaf breaks of the art, the book and the page-turn flow are unchanged; the opening takes 12 presses instead of 6, so about twice as long to read. **Measured** (`IntroPagesTest`, the real 30 px metrics, all five languages): every leaf fits; the lowest text ends at 294 px of 304 in German (leaf 10), 278 in Polish, 264 in Ukrainian and Belarusian, 248 in English. `AllocationBudgetTest.introBook` (480 leaves, 0.0 B/frame without the harness proxy) and `pagedIntro` are unchanged in method. The ending (the 16 px body font on black) is untouched. The uk, pl, de and be cuts are as machine-quality as their drafts, for the native review of #369.
- **Not verified:** native-speaker review of the four translations ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)); **Checked in the running game** by the author, 2026-11-24 ([#535](https://github.com/jlogicgames/edgard_in_kimeria/issues/535) and [#536](https://github.com/jlogicgames/edgard_in_kimeria/issues/536)): the look and the paging on desktop, web and a real phone; that the touch skip button reads over the book's corner on a real device.
- **Update (2026-12-04, playtest 3, [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04)):** a third outside player on the Android app found the introduction too long. The author decided the book shrinks to two spreads (four leaves), then play starts at once (one spread was rejected as too little of the world) and the book returns later with more of the story ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776)); built in [D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41): the book is four leaves, and the twelve leaves described above (and the 30 px text, the six spreads, the limit of 200 EN characters a leaf) are replaced. The book, its art, the paging and the skip rules of this record are unchanged.

## D134. The portrait band is even on all four sides; the pre-boss and victory lines get the tale voice (amends D78, D74; [#537](https://github.com/jlogicgames/edgard_in_kimeria/issues/537), [#538](https://github.com/jlogicgames/edgard_in_kimeria/issues/538), 2026-11-24)

- **Status:** Accepted by the author, 2026-11-24 (both proposals as drafted, every line), from playtest 2 F7 and F8 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)). Tested with scripted checks; the look and the text checked in the running game by the author, 2026-11-24 ([#537](https://github.com/jlogicgames/edgard_in_kimeria/issues/537), [#538](https://github.com/jlogicgames/edgard_in_kimeria/issues/538)); a native-speaker review of the uk, pl, de and be lines ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)) stays open.
- **Band:** the window's right and bottom sides carried 3 px of near-black that merged with the page, so the visible band measured 7, 7, 5, 5 px (left, top, right, bottom). The outer 2 px inside the outline of those sides are now shadow walnut `523420` (dim `291a10`); the band is 7 px on every side, the bevel and the contrast tiers are unchanged. Same outer size, opening and insets. The test counts the visible band on all four sides (equal within 1 px).
  A plain mirror (a light rim on all sides) was rejected: it also measures 7 px but flattens the bevel.
- **Update ([#616](https://github.com/jlogicgames/edgard_in_kimeria/issues/616), [D142](#d142-the-dialogue-screen-stands-still-centred-names-an-even-text-box-a-darker-listener-616-amends-d78-d134-2026-11-25)):** the text box got the same even band; the portrait windows are unchanged, but the portrait now fills the opening. The line is 402 px wide, so the two-line bound below is now three.
- **Text:** the fourteen lines of the pre-boss meetings (greeting, return, what is missing, the offer, ready, paid, lock) and the victory scene are rewritten in tale voice in all five languages ("my price" for the pay, "the wood still hides", "where this forest begins", "the old wood breathes again", "your tale is not over"). Each keeps its job and its glossary forms; each fits two lines of the 18 px box.
  No allowlist entry. The choice buttons and `HEALER_FIGHT` ("Enter the boss fight") are unchanged; whether it should name the forest guardian like the HUD label (#542) is open.


## D135. About describes the game and Options gets a Controls screen ([#531](https://github.com/jlogicgames/edgard_in_kimeria/issues/531), [#532](https://github.com/jlogicgames/edgard_in_kimeria/issues/532), 2026-11-24)

- **Status:** Accepted by the author, 2026-11-24 (the proposal's recommendations), from playtest 2 F1, F2 and F4 ([D116](#d116-second-external-playtest-findings-and-direction-563-2026-11-21)).
  Amends [D9](#d9-left-handed-mode-swaps-the-key-bindings-and-mirrors-touch) and the placement of #35 (the controls were About's first page). Built and tested headless; checked in the running game by the author, 2026-11-24, on a pad and on a touch screen.
- **About:** two pages switched by one button. **The game** opens first: three short paragraphs (`ABOUT_GAME_STORY`, `ABOUT_GAME_PLAY`, `ABOUT_GAME_MORE`), the store-style description the tester expected (what the game is, who Edgard is, what the player does). **Game rules** shows `ABOUT_RULES` and `ABOUT_RULES_CARRY` (the carry and throw rule, moved from the retired control text). The button is `Game rules` / `The game` (`ABOUT_GAME`); About opens on the game page each time. `ABOUT_BODY`, `ABOUT_BODY_LEFT_HANDED`, `ABOUT_GAMEPAD` and `ABOUT_GAMEPAD_LEFT_HANDED` are removed from the five catalogs.
- **Names in the blurb:** the Plain voice forbids character names ([TEXT_STYLE.md](TEXT_STYLE.md) section 1); `ABOUT_GAME_*` alone may name Edgard, Kimeria and L'Kardina, because a store description cannot say who the hero is without them. The gate does not check Plain strings for names, so no gate changed. The blurb says "throw fire": the glossary lists "fireballs" under Avoid for the ranged magic, whose label is Fireball.
- **Controls:** Options > Controls (between Display and Accessibility). The screen has the title, a table and two buttons, `Left-handed: Off|On` (selected on open) and `Back`; **the Left-handed switch moved here from Options**, so Options has no second switch for one setting. The table has an action column and two hand columns, **Right hand** and **Left hand**, always both visible: the active hand is gold on a lit panel and the other grey, so toggling swaps the highlight (F4). The device follows touch first, then a connected pad, else the keyboard (`ControlsView.modeFor`, as the intro's skip hint, D118). Keyboard and pad show eight rows (Move, Climb, Pick up / use, Put down, Jump, Sword, Throw / Fireball, Pause), the D126 bindings, with the pad's mirrored layout of D9 (right hand: Pick up / use and Put down on the left stick or D-pad up and down, as the code reads them); touch shows two mini screens (stick left and three buttons right, and the mirror) and one line about the stick. The touch preview is **schematic**: it shows the layout order (Sword, Fireball, Jump from top to bottom; the stick on the other side for the left hand) with the jump disc and the live ranged label, not the real button art or positions, and no Pause button (the pause button is not a layout choice). Letters, `Esc` and `Start` are not translated; the words around them are.
- **Code:** `ui.ControlsView` (rows, layout, drawing) and `Overlay.textBlock` / `bodyLines`; `KimeriaGame` state `CONTROLS`. The text is laid out once per mode, language and hand into cached blocks, so a frame allocates next to nothing in the view. Measured with `AllocationProbe` (ThreadMXBean, 1200 frames after 300 warm-up, `NoopBatch`, view draw plus text flush): 0.00 to 0.27 B/frame across keyboard, pad and touch in both hands; `ControlsViewTest` fails above 0.5 B/frame (about twice the worst reading). The menu frame around it allocated at the time; #464 made it allocation free (`AllocationBudgetTest.menuFrame`).
- **Tests:** `ControlsViewTest` (device choice, rows against `KeyBindings`, every cell and the table's bottom in five languages and three modes, allocation); `LocalizationLayoutTest` (both About pages and the new labels). Navigation, toggle and Back reuse the generic `Menu` and `toggleLeftHanded` (persisted by `Settings.LEFT_HANDED`, `SettingsTest`).
- **New strings** (uk, pl, de and be are drafts for native review, [#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)): `ABOUT_GAME_STORY`, `ABOUT_GAME_PLAY`, `ABOUT_GAME_MORE`, `ABOUT_GAME`, `ABOUT_RULES_CARRY`, `RIGHT_HAND`, `LEFT_HAND`, `MOVE`, `JUMP`, `PAUSE`, `PICK_UP_USE`, `THROW_FIREBALL`, `KEY_ARROWS`, `KEY_UP`, `KEY_DOWN`, `PAD_DPAD`, `STICK_HINT`.



## D136. The beetle's burst is seen, felt and heard ([#559](https://github.com/jlogicgames/edgard_in_kimeria/issues/559), 2026-11-24)

- **Status:** Accepted (author, 2026-11-24, every recommendation of the proposal; sound A). The author accepted sound A at **-16.5 dBFS** (confirmed 2026-11-24): lowered 0.5 dB from the auditioned -16.0 because the voice-set balance test caps the spread at 3 dB (see below). Amends D100's "No shake". Built; the look, the feel and the sound checked in the running game by the author, 2026-11-24, desktop and web.
- **Amended** by [D156](#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136) (2026-11-28): the shake has no 160 px range any more (`Beetle.SHAKE_RANGE` is gone); a survivor at any distance feels it.
- **Amended** by [D149](#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136) (2026-11-27): the lethal shape, the flash, and where the burst's particles go. The test `theSprayStaysInsideTheBlastBox` named below is replaced by `everyParticleOfTheGroundBurstStaysInsideTheDome` (`BeetleFxTest`).
- **Why:** playtest 2, F23 (D116): the burst "is not visible at all". D93 asks for an act to be seen and heard; D5 that what kills is what is seen.
- **Decision (the lethal timing, the 80x32 box and the order of `Beetle.burst` are unchanged; everything is cosmetic):**
  - **Halo, not a ring.** 32 `KIND_FLAME` dots (4 px, white and pale) fly from the body to the rim of the half-ellipse inscribed in the box (rx 40, ry 32, centred on the floor line) in 0.16 s. A circle (`RingPool`, the shockwave shader) would overstate the reach upward or understate it sideways by 8 px. All dots spawn at the instant: no emitter, no new kind, no shader.
  - **Flash and core** 44 px for 0.12 s plus a 20 px core for 0.07 s; the old spray kept; **14 embers** in the eyes' colour `ff6b57` (two in three, one white), 2 px, inside the box; **8 shell chips** (`86101f`, `9c2050`, `KIND_GRIT`) flung to the floor, the burst's debris with no body left (D101); steam 0.40 to 0.60 s. No new hue. `theSprayStaysInsideTheBlastBox` still covers every hard particle.
  - **Sound:** `beetle_pop` regenerated (see SOUND_DIRECTION.md): 0.40 s, **-16.5 dBFS**, was -18.0. The author heard -16.0; the gate `test_voice_set_levels_are_balanced` allows a 3 dB spread across the voice set (the wind-ups are -19.4), so it is -16.5, and the tolerance is not touched. All other 60 sounds are byte-identical (`git status`: only `beetle_pop.wav` changed).
  - **Felt: a shake and no hit-stop.** `ScreenShake.BURST_AMPLITUDE_PX` 1.5 and `BURST_SECONDS` 0.15 (the falling stone's numbers), started after the kill test, **only when the hero survives and is within `Beetle.SHAKE_RANGE` 160 px of the burst (centre to centre)**. It goes through `ScreenShake` only, so it is zero with the Screen shake option off (D62; the web default follows `prefers-reduced-motion`). A lethal burst starts none: `Level.playerDied` clears camera effects and the death beat (D81) is that burst's feedback; this is the answer to #448's note about a shake cut by a death, and the survivor-only rule is what #448 is asked to adopt for the other blasts. No hit-stop: it would change every other timing window, has no accessibility option and the game already has one time effect (D81).
- **Measured:** `BeetleFxTest` peaks 69 soft and 318 hard over 40 seeds at 30/60/144 fps (was 67 and 192); pools **92 and 400** (25 % headroom; were 84 and 240). Hard peak 318 is three beetles bursting at once plus three poofs.
- **Tests:** `BeetleTest` (shake on a near miss, none on a lethal burst, none for a far hero, zero with the option off, the halo reaches the box edges and top inside it), `BeetleFxTest`, `AllocationBudgetTest.beetleThroughTheRealLevel`, `tools/test_generate_sounds.py` (bounds row -16.5), `./gradlew :core:check`.
- **Not verified:** the halo on the real forest backgrounds (the strip in `docs/references/beetle-burst/` is a mock over a flat sky); the shake's feel at 30/60/144 fps. **Checked in the running game** by the author, 2026-11-24: the pop.

## D137. Text has a minimum size on the screen, and the D61 scope is clarified ([#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491), 2026-11-24)

- **Superseded by [D185](#d185-one-font-liora-chip-for-all-text-and-the-minimum-is-measured-on-the-glyph-771-2026-12-04) (2026-12-04):** the two text tiers are gone and the minimum is measured on the glyph, not the em box; what follows is the record of 2026-11-24.
- **Status:** Decided by the author, 2026-11-19 (draw the text larger; never branch on the device; the rule is a minimum on-screen size whatever the window), figures and mechanism chosen in this change from measurements (below). Built and tested headless (`TextMinimumSizeTest`) and run in an Android emulator; [#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491) was closed on 2026-11-25 with its real-phone box ticked at the author's instruction, and no real-phone frame was captured (see "Real-phone check" below).
- **Why:** Android Chrome playtest, 2026-11-19: intro, dialogue and hint text unreadable on a phone, the "Next >" prompt not seen, the menu hint hard against the bottom edge. The 640x360 picture is drawn at 0.609 CSS px per unit in portrait (D53) and 0.92 to 0.995 in landscape (D56), so a font of N px is N x that on the screen.
- **Scope clarification of D61 (author, 2026-11-19):** D61 cancelled only the *native* Android and iOS versions. The browser version on touch screens is supported, and a problem found on it in a playtest is real work, not "maintenance only". The D61 text and the notes on D52 to D57 were reworded to say so (they said "frozen; the mobile version is cancelled, maintenance only" and "a mobile-only problem is not a release blocker"). What stays cancelled is the standing device-check campaign (#277) and the native version; a real-device check that an issue asks for (like #491's) is in scope.
- **Measured (the real `TouchLayout`, device pixel ratio 3, CSS px; `TextMinimumSizeTest`):**

  | Window | Picture scale | Label, body 16 px | Dialogue 18 px | After: label, body 18 px | After: dialogue 20 px |
  | --- | --- | --- | --- | --- | --- |
  | 390x844 portrait | 0.609 (390 / 640) | 9.8 | 11.0 | 11.0 | 12.2 |
  | 844x390 landscape | 0.995 (844 / 848) | 15.9 | 17.9 | 17.9 | 19.9 |
  | 844x330 landscape, toolbars | 0.917 (330 / 360) | 14.7 | 16.5 | 16.5 | 18.3 |

  The zone message, buttons, coin count and the book's story are 20 px and were 12.2, 19.9 and 18.3; the title is 30 px; none of them changes. The issue's "10 to 12 CSS px" holds for portrait (9.8) and for a 640x360 touch window (0.755: 12.1); at 844x390 the 16 px text was 15.9. Size here is the baked font size (the em box, the line height), as `FontSizes` and CSS `font-size` count it. This font is small for its box: the capital H is 7 px at 16, 8 at 18 and 10 at 20, so the 18 and 20 px fonts raise the capitals by 14 % and 25 % over 16 and 18 (landscape 844x330: body capitals 6.4 to 7.3 CSS px, dialogue capitals 7.3 to 9.2).
- **Rule:** `FontSizes.MIN_CSS_PX` = **11 CSS px**, the baked size times the picture's CSS px per unit, rounded to a whole CSS pixel (a browser's own minimum font size is whole pixels), for all text except the touch buttons' labels, from a picture scale of `MIN_RULE_FROM_CSS_PER_UNIT` = 0.6 (a portrait window 384 CSS px wide) up; the 390 px phone is 0.609. 11 is the smallest text size of iOS (HIG, 11 pt) and of Material 3 (Label Small, 11 sp); Lighthouse's legibility audit asks 12 for body text. **Why 11 and not 12 to 14:** the portrait picture cannot hold more. At 390 px the About page's body is the limit: 18 px takes 134 px of the 140 px the panel has (150 to 170 at 20 px), and the Controls table, the ending page and the dialogue box set the same wall (probed 2026-11-24: a 20 px body fails the About page and the Controls table, a 22 px body the one-page ending too, and a 22 px dialogue does not fit the four-line box). 12 would need those screens drawn again (About on three pages, a different Controls table). A 360 px wide portrait phone draws the body at 10.1 CSS px, below the rule's 11 px: that width is outside the range the rule is stated for (384 px and wider), so the rule does not cover it; the portrait strip tells the player to turn the phone ([D53](#d53-mobile-browser-portrait-strip-rotate-hint-fullscreen-wake-lock-home-screen-app), [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25)).
- **Mechanism: larger baked sizes by the picture's scale, not by the device.** `FontSizes.large(cssPerUnit)`: when the picture is drawn below 1 CSS px per unit (the scale the layouts were drawn at) the three small roles take the larger baked size of the same role: **label 16 to 18** (hero label, menu hint, boss label, FPS), **body 16 to 18** (About, rules, menu body, Controls, the ending), **dialogue 18 to 20** (lines, names, choices, checklist, the "Next >" prompt). Zone, button, count, story and title are unchanged. A desktop window at 640x360 or larger keeps the nominal sizes; a small desktop window, a phone and a tablet turned upright get the large ones. `TouchLayout.cssPerUnit()` gives the scale (portrait: width over 640; side bars: the picture scale; plain fit: the smaller of the two fits; each over `pixelRatio()`); `KimeriaGame.applyLayout` sets `Assets.setLargeText`, and each view compares `Assets.textGeneration()` (an int) per frame and takes its fonts and lays its text out again when it moved (an event, never per frame). No new bake: 18 and 20 px are already baked, `FontCharacters.SIZES` is unchanged.
- **Why not text drawn in screen pixels:** a larger glyph needs more room in the same box whatever draws it, so the layouts must fit the larger text either way; drawing the bitmap font at a fractional scale through a projection of its own would only blur the baked hinting and still need every wrap width and box measured again. Fitting the baked 18 and 20 px fonts reuses the files, the wrap and the hinting.
- **Geometry in the large tier (the numbers that changed, all tested in both tiers):**
  - Dialogue box: four 20 px lines are 80 px, so the box is **90 px** tall (`BOX_H_LARGE`, was 86) and the prompt under it sits at y 324 (was 320), 20 px high, clear of the page border. The longest line still wraps to three lines (one spare). Superseded by D142: at 402 px it takes all four.
  - **D134 at 20 px:** the fourteen tale-pass lines take at most two lines at 18 px; at 20 px the German `HEALER_OFFER` takes three, every other line stays at two. The rule is unchanged at 18 px; the large tier pins this one exception (`atTheLargeSizeOnlyTheGermanOfferOfTheTalePassTakesThreeLines`), so no other line can grow into it. D81's first-death line stays at two lines. Superseded by D142: the line is 402 px wide, the bound is three lines at both tiers and some lines fill four.
  - Controls table: wider columns at 18 px (`COLUMN_W_LARGE` 198, label 176, cells 182), because "Left stick / D-pad up" and "down" are up to 179 px wide in uk, pl, de and be (the old cell is 154); every row stays on one line, so the table ends where it did.
  - Label above the hero: **18, not 20.** At 20 px the airborne hero under a zone message was crossed by 8.4 px, over the ladder lesson's bound of 8 (D33, D49); the bound is not raised, the size is 18 and the lesson tests (`HintGeometry` takes the worse of the two tiers) pass at it.
  - Menu hint: its baseline keeps **12 units** from the bottom edge (`Overlay.HINT_BOTTOM_MARGIN`, was 6): 7.3 CSS px on the 390 px phone (was 3.7), 12 at one px per unit. The About buttons end 11 units above its top.
- **Tolerances:** none raised. The ladder bound stays 8; the D134 two-line rule stays for 18 px with the one pinned exception above (until D142 made it three lines at both tiers); `FontSizesTest` keeps its floors and lists the large sizes; the box, the Controls columns and the hint margin are new geometry for the large tier, not looser checks on the nominal one.
- **Excluded from the minimum:** the Action and Ranged button labels of `TouchControls` (`TOUCH_LABEL`, 13 px: 7.9 CSS px in portrait, 12.9 and 11.9 in landscape). [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492) replaces them with pictograms ([D138](#d138-the-touch-action-and-ranged-buttons-show-pictograms-not-text-492-2026-11-24) did: the buttons carry no text, `TOUCH_LABEL` is now `ROTATE_HINT`, and the exclusion is the rotate hint alone, measured in its own strip by `TextMinimumSizeTest`); `TextMinimumSizeTest` builds no `TouchControls`; the 13 px font no longer exists (removed by [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25)). The portrait strip's rotate hint is drawn in the strip's own units (1.08 CSS px per unit at 390 px), 14 CSS px. **Revised by [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25):** the hint became a large prompt, 30 px baked: 32.5 CSS px on a 390 px phone and 30 at 360 px, over the minimum by its own strip scale, which `TextMinimumSizeTest` measures.
- **Tests:** `TextMinimumSizeTest` (the scales at the three reference windows; every font the HUD, the Overlay, the Controls table and both dialogue screens ask for, at the three windows and five others, reaches 11 CSS px; the set of fonts is exactly the expected one; a tier change reaches views already built and back; the hint margin; allocation: the median paired difference of a frame at the two tiers is 0.00 B/frame, the composite frame itself cost 704 B/frame at the time, the menu and HUD cost of [#464](https://github.com/jlogicgames/edgard_in_kimeria/issues/464), whose menu part is fixed since), `LocalizationLayoutTest` (every box in five languages at both tiers), `HealerDialogueTest` (large-tier lines, box, prompt), `ControlsViewTest` (both tiers), `FontSizesTest`.
- **Story screens are laid out when they open.** An intro or ending already open keeps the tier it opened with; a phone only crosses the scale limit on a tablet turned over, and the next story opens at the new tier.
- **Real-phone check (closed 2026-11-25):** the real-phone box of [#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491) was accepted by the author on 2026-11-25 without a recorded real-phone capture. The only recorded evidence is an emulator run: an Android emulator (Pixel 9 AVD, Chrome 133), portrait and landscape, 2026-11-25. It showed the portrait menu, the intro, a dialogue with its "Next >" prompt and the landscape side-bar layout at the sizes above. It does not show how the text reads on a real phone in daylight at arm's length. The 360 px wide portrait phone draws the body at 10.1 CSS px; that is the limit of the rule stated above, not a case it covers.
- **Update (2026-12-04, playtest 3, [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771), [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04)):** a third outside player on the Android app could not read the text (very small and thin). The author decided to replace the font; the minimum above counts the em box and is to be replaced by a floor on capital height and stroke width. The real-phone check closed on 2026-11-25 without a capture is superseded by #771.

## D138. The touch Action and Ranged buttons show pictograms, not text ([#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492), 2026-11-24)

- **Status:** Decided by the author, 2026-11-19 (Android Chrome playtest: the 13 px labels cannot be read on a phone; replace them with pictograms); the states, the drawings and the label wording approved by the author, 2026-11-24. Built and tested headless and run in an Android emulator; [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492) was closed on 2026-11-25 with its real-phone box ticked at the author's instruction, and no real-phone frame was captured (see "Real-phone check" below). **Revises [D55](#d55-touch-controls-new-light-high-contrast-art-refines-d53--d54)**, which kept the text labels and ruled icons out before this playtest; the playtest showed that pictograms work better, and D55's statement is marked superseded in place.
- **States (the issue's list is out of date since [D126](#d126-up-and-down-interact-no-two-button-chords-548-2026-11-22)):** Use, Pick up, Put down and Lever are labels above the hero that follow the stick, not button labels. The buttons have these states, listed from the code (`GameContext.actionGlyph()`, `Player.rangedLabel()`):

  | Button | State | When | Glyph (`ui.TouchGlyph`) | Art |
  | --- | --- | --- | --- | --- |
  | Action | Sword | always | `SWORD` | a diagonal blade up and to the right with a crossguard and a grip |
  | Ranged | Throw | the hero carries a stone or a torch | `THROW` | a round stone on a dotted arc that ends in an arrowhead |
  | Ranged | Fireball | empty-handed with ammunition (also before a level is loaded) | `FIREBALL` | a solid teardrop flame trailing left with two speed ticks |
  | Ranged | Empty | empty-handed, no ammunition | `EMPTY` | a hollow flame outline, dashed, in slate |

  `Player.rangedLabel()` stays (the keyboard and gamepad prompts name the state in words); `Player.rangedGlyph()` is its pictogram, one per state, pinned by `DirectionalActionsTest`.
- **Art (D55's eight colours, no new colour):** dark navy `14122b` on the cream disc, slate `3f4670` allowed as the accent (the sword's grip, the empty flame). Each glyph stays inside 36x36 art px (the cream face is 54 px wide): sword 34x34, fireball 35x32, throw 36x33, empty 34x26; every stroke, dot and tick is at least 4 px, so it is still 3 px on the smallest drawing (the Ranged button is drawn at 0.85 and a 640x360 touch picture at 0.755). The three filled glyphs and the empty one differ by **shape**, not by colour (a filled flame, a stone and an arc, a hollow dashed flame), so no state relies on colour alone. The pressed variant is the same glyph on the amber disc (and 8% smaller, as every pressed button, D55). The empty flame is slate on cream (8.1:1) and navy on amber, because slate on amber is 5.9:1, under the 7:1 every glyph keeps (navy on cream 16.4:1, on amber 11.8:1).
- **Files:** 4 states x idle and pressed = 8 baked 64x64 PNGs (`assets/images/HUD/touch/{sword,fireball,throw,empty}{,-down}.png`) from full-width grids `art/hud/touch/*.grid` (a full `frame`, never `mirror`: the glyphs are asymmetric and are **not mirrored** in left-handed mode, only the buttons move), the jump / pause / skip convention. The grids are the disc faces (`disc.grid`, `disc-down.grid`) with the glyph placed on them, the glyph centred on the face. `tools/touch_control_sprites.py` exports them; `TOUCH_GLYPHS` in `tools/sprite_layouts.py` registers the names (`TOUCH_CONTROL_SIZES`); `validateSpriteArt` passes; the contact sheet `docs/references/touch-controls-art.png` shows every glyph on the bar, the night sky and the ground.
- **Code:** `TouchControls` loads the eight regions in its constructor by `TouchGlyph.ordinal()` (a missing PNG fails at load) and draws the glyph per state in every layout (over the picture, the portrait strip, the side bars; the right-handed and the left-handed order). No text is built or drawn on the buttons any more: `label()` and its per-frame `GlyphLayout`, `LABEL_COLOR`, `ACTION_LABEL_WIDTH` and `RANGED_LABEL_WIDTH` are removed. `TouchControls.render` takes a `Batch`. The portrait "rotate the phone" hint stays text (white, on the dark strip); its layout is now cached by language and width, where it was a new `GlyphLayout` per frame. `FontSizes.TOUCH_LABEL` is renamed `ROTATE_HINT` (13 px): the hint is its only user and is drawn in the strip's own units (14 CSS px on a 390 px phone, 13.9 at the narrowest portrait window), so the 11 CSS px rule of [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24) holds for it (`TextMinimumSizeTest`). **Revised by [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25):** the hint became the large prompt, `ROTATE_PROMPT` (30 px), and the 13 px font is no longer baked.
- **The Controls screen (D135)** draws the same pictograms on the discs of its touch preview (sword, fireball, the jump arrow); the caption beside each disc stays, as the legend of the pictogram.
- **Labels above the hero lose their prefix on touch (author, 2026-11-24).** "Stick up: Turn on - Lever" becomes **"Turn on - Lever"**, "Ranged: Throw" **"Throw"**, "Stick down: Put down" **"Put down"**, "Stick up: Climb" **"Climb"** (and the "Climb" / "Climb down" pair, "Pick up - Stone"): a touch player has no key to learn, the button shows a pictogram, so the label says only what happens. The keyboard ("W: Turn on - Lever", "L: Throw") and the gamepad ("Left stick up: Turn on - Lever", "Y: Throw") labels are unchanged. **How touch is decided:** `Player.prompt()` asks `GameplayInput.device()`, the device the player used last, the signal the labels already chose their binding by (a touch on the stick, a button or a jump sets it, a key or a pad input takes it back). It is **not** the touch-available flag (`TouchControls.isAvailable()`): that is true on a touch laptop, whose keyboard player would lose the key names. Cost of that choice: `device()` starts as the keyboard until the first input, so a touch player who meets a label before touching anything (none of the first rooms offers one) would see the keyboard wording. EN needed no approval beyond the author's own, given for exactly these four forms; no catalog string changes in uk, pl, de or be (the prefix was composed in code from `STICK`, `UP`, `DOWN`, `ACTION`, `SHOOT`), so there is nothing to shorten per language; the text style gate and the tests pass.
- **Keys removed:** `SHOOT` ("Ranged") and `ACTION` ("Action") were used only to build the touch prefix; they are removed from `Msg` and the five catalogs (`LocalizationTest` and `validateTextStyle` allow it). `STICK`, `UP` and `DOWN` stay: the Controls screen's touch preview and the gamepad labels use them.
- **Tests:** `TouchGlyphArtTest` (loops `TouchGlyph.values()`: both PNGs exist at 64x64, the glyph is in `TOUCH_GLYPHS`, the grid is a full frame and not `mirror`, idle differs from pressed, no two glyphs share a drawing, the glyph colour against its face is at least 7:1 idle and pressed, the glyph fits 36x36 inside the face), `DirectionalActionsTest` (a distinct glyph for carrying, ammunition and empty; the touch labels drop the prefix and the keyboard's keep it), `AllocationBudgetTest.touchButtonsWithPictograms` (below), `TextMinimumSizeTest` (the rotate hint), `FontSizesTest`, `LocalizationLayoutTest` (the touch label width tests are removed with the labels, the rotate hint is checked on one line in five languages, and the label-overlap test uses the prefix-free touch wording), `TouchControlArtTest` (the label colour test is removed).
- **Allocation (`ThreadMXBean`, `AllocationBudgetTest.touchButtonsWithPictograms`):** the touch cluster drawn every frame through a batch, the Ranged glyph cycling through its three states every 20 frames: 0.0 B/frame, ceiling 8. Before, each button drew its label through a `GlyphLayout` created per frame (two objects per frame in every layout).
- **Tolerances:** none raised. The label width tests that were removed measured text that no longer exists; no other threshold changed.
- **Real-phone check (closed 2026-11-25):** the real-phone box of [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492) was accepted by the author on 2026-11-25 without a recorded real-phone capture. The only recorded evidence is an emulator run: an Android emulator (Pixel 9 AVD, Chrome 133), portrait and landscape, 2026-11-25, in which the sword, fireball and jump pictograms were seen on the buttons. The throw and empty pictograms were not seen in that run, and whether the sword, the flame and the stone read at arm's length in daylight, or the empty flame at 3 px strokes, is not recorded. The touch tutorial uses the same set ([D139](#d139-the-touch-tutorial-shows-how-to-use-the-stick-and-the-buttons-496-2026-11-24)).
- **References:** [ART_DIRECTION.md](ART_DIRECTION.md#hud-touch-art-d55-d138-d139-d140), [DIRECTIONAL_CONTROLS.md](DIRECTIONAL_CONTROLS.md), [LOCALIZATION.md](LOCALIZATION.md), `docs/references/touch-controls-art.png`.


## D139. The touch tutorial shows how to use the stick and the buttons ([#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496), 2026-11-24)

- **Status:** Card approved by the author, 2026-11-24; the touch zone text approved in English the same day, then translated. Built and tested headless and run in an Android emulator; [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496) was closed on 2026-11-25 with its real-phone box ticked at the author's instruction, and no real-phone frame was captured (see "Real-phone check" below). Amends [D97](#d97-zone-messages-follow-one-formula-the-cue-then-what-to-do-373-2026-11-17) and `docs/TEXT_STYLE.md` section 1 (below).
- **Why:** Android Chrome playtest, 2026-11-19: "How do I walk? Nothing is clear." The stick was read as a button to tap. The stick itself stays as it is (author, 2026-11-19: it looks like the stick of every other game); the tutorial shows how it is used. Depends on [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24) and [D138](#d138-the-touch-action-and-ranged-buttons-show-pictograms-not-text-492-2026-11-24).
- **Card (what, where, when):** three steps, one `ui.TouchCoach` (pure: steps, timers, walked distance; no libGDX), fed once a frame by `TouchControls.update` and drawn by `TouchControls.drawCluster` over the stick and buttons, because only `TouchControls` knows where they are in the portrait strip, the side bars, over the picture and left-handed.

  | Step | Where it is armed | Shown | Ends |
  | --- | --- | --- | --- |
  | `stick-drag` | `forest-0-walk` (first room, x 16-160, spawn x 64) | after **0.35 s** of standing still: a hand fades in on the knob, presses (the pressed hand and knob), a ghost knob slides **36 units** to the screen right with two amber chevrons ahead, the hand releases and fades, a **0.4 s** pause, and the loop repeats (**1.6 s**: fade in 0.25, press 0.15, drag 0.65, release 0.15, fade out and pause 0.4) | the real stick is touched, **or** the hero has walked **96 px** from where the step began, **or** a keyboard or a gamepad moves the hero |
  | `stick-up` | `forest-0-lever-controls` (the whole first room) | the same loop pushing the knob up, while a lever (any hand-operated object, `Player.selectedMechanism()`) is in reach, 0.35 s after it came in reach, and hidden while a finger is on the stick | the hero interacts with it; walking past does not end it |
  | `ranged` | `forest-0-stone-controls` (the stone room) | after 0.35 s of the hero carrying something: an amber ring round the Ranged button, growing from 1.2 to 1.5 times its radius and fading as it pulses (**1.2 s**) | a throw (any device) in the zone, or the hero leaving the zone after it showed; a stone that falls home hides it and picking it up again shows it again |

  **The drag is always screen-right**, in both handedness modes: the stick's horizontal is the same whichever side it is on, so only the hand's art is flipped in code for the left-handed layout (so the finger does not point out of the screen). Chevrons sit 52 and 64 units from the stick centre ahead of the drag (the second is outside the stick base).
- **A death does not end the ring.** The hero's death and respawn (`Player.respawnPhase()` not `NONE`, reported as `Signals.respawning`) puts him outside the zone empty-handed, which is not his choice: while it runs the ring is hidden and the leave-the-zone ending is disarmed, so only a throw or walking out of the zone on purpose ends the step, and the ring returns when he is back in the zone carrying the stone. Chevrons keep the stick-drag spacing but are shifted left as a pair (`TouchControls.chevronX`) when a left-handed narrow side bar puts the stick within 64 units of the right edge; where they fit nothing moves.
- **Once per session.** A step that ended never returns: the coach lives in `TouchControls`, which lives as long as the game does. Saves are level-only (`kimeria-progress-settings`), so a Continue into `forest-0` in a new session shows step 1 again; accepted by the author (the tutorial is short and a returning player ends it by touching the stick). Nothing is saved.
- **Hybrid laptops (author, 2026-11-24).** `GameplayInput.device()` starts as the keyboard until the first input, so it cannot start the coach (a phone would never show it) and `TouchControls.isAvailable()` alone would show it to a laptop's keyboard player for ever. The coach starts on **touch availability** and ends for good, the three steps and the touch text with them, **as soon as a keyboard or a gamepad moves the hero** (`GameplayInput.nonTouchMoved()`: a move, up, down or jump key, or a pad's axis, d-pad or jump). `TouchControls.touchGuided()` is that state. Cost: a touch laptop's keyboard player sees the hand and the touch text for as long as the first room's 0.35 s dwell plus the time to reach for a key.
- **Authoring:** a new optional `coach` property on a `Hint` object (`stick-drag`, `stick-up` or `ranged`; a mistyped value fails the load); a `Hint` may now carry only a `coach`. Not a new object type, so the registry of `docs/ROOM_CARDS.md` is unchanged (a note says so). `forest-0.tmx`: `forest-0-walk` (id 39) `coach=stick-drag`, `forest-0-lever-controls` (id 44) `coach=stick-up`, `forest-0-stone-controls` (id 68) `coach=ranged`. Room cards of `forest-0-lever` and `forest-0-stone` list them under Hints. No object is placed, moved or retimed, so D72, D105 and the mastered-route times are untouched.
- **The touch zone text, and the D97 amendment.** New key `HINT_TUTORIAL_WALK_TOUCH`: EN "Drag the stick right to find the way out" (40 characters; D97 form: one imperative with its purpose), uk "Потягни стік праворуч, щоб знайти вихід", pl "Pociągnij drążek w prawo, aby znaleźć wyjście", de "Zieh den Stick nach rechts, um den Ausgang zu finden", be "Пацягні стык направа, каб знайсці выхад" (the glossary forms of `STICK`: Stick, Drążek, Стік, Стык). D97 and `TEXT_STYLE.md` section 1 said "zone messages name no key or button"; that rule is **amended by one narrow exception**: the touch variant of the first room's walk message may name the on-screen stick, because the playtest's whole complaint is that nothing on screen was called "stick" and the player could not find it. Every other zone message still names no key, button or control. The exception is one key, listed in `TEXT_STYLE.md`; a second one needs its own decision.
- **How the touch variant is chosen:** a `Hint` may carry `touchMessage` beside `message` (a `Msg` name, only with a `message`); `Player.zoneHint()` says it instead while `TouchControls.touchGuided()` is true (touch available and no keyboard or pad has moved the hero), `Player.zoneHintPosition` and the HUD's channels are unchanged. It is a map property and a flag, not a branch on the device in the HUD: the message is chosen where the zone is read, the HUD receives one string, and the other 18 zone messages and the label above the hero (D138: `GameplayInput.device()`) are not touched. The flag is `touchGuided()` and not `device()` for the reason in the hybrid-laptop paragraph; it is the same flag that ends the coach, so the text and the hand never disagree.
- **Art (D55 palette, no new colour; `art/hud/touch/*.grid`, `tools/touch_control_sprites.py`, `TOUCH_CONTROL_SIZES`):** `hand` and `hand-down` 32x32 (a cream pointing hand with a navy outline and an amber cuff; the pressed one has the finger bent and three amber press rays; the fingertip hotspot is at (13, 2) and (13, 5), constants in `TouchControls`), `chevron` 16x16 (amber, pointing right; code rotates it for up), `ring` 64x64 (amber, hollow, outer radius 31). Exported to `assets/images/HUD/touch/`; the contact sheet `docs/references/touch-controls-art.png` shows them. Looked at 8x and 1x on the dark bar before the approval.
- **Tests:** `TouchCoachTest` (appears at 0.35 s still and not before; a moving hero restarts the delay; the loop's phases and 1.6 s repeat; the 0.4 s pause and 36 units; the stick, 96 px and keyboard or pad endings and that they never return; no touch screen, nothing; stick-up in reach and free-stick conditions and its ending; the ring's start, pulse, throw and zone-exit endings; a stone that falls home; overlapping zones), `TouchCoachPlumbingTest` (the real `forest-0` map: the hand and the touch text in the first room, a keyboard ending both on a hybrid device, the plain text without a touch screen, the lever in reach, the stone carried and thrown), `TouchCoachArtTest` (sizes, registration, hotspot, colours, hollow ring, contrast on the bar, night and ground), `LocalizationLayoutTest` (the touch text in the zone-message boxes of five languages at both text tiers, D33/D49/D50), `AllocationBudgetTest.touchCoachFedAndDrawnEveryFrame`, `tools/check_text_style.py`.
- **Allocation (`ThreadMXBean`, `AllocationBudgetTest.touchCoachFedAndDrawnEveryFrame`):** `TouchControls.update` and `render` with the three steps in turn (each on screen for hundreds of the measured frames): **0.1 B/frame** once the harness's proxies (the argument arrays of `isTouched` and `coachSignals`, the boxed delta time, 224 B/frame, measured alone) are subtracted; ceiling 8. `Signals` is one reused object, `Level.coachZones` reuses the hint scratch rectangle.
- **Tolerances:** none raised, no allowlist entry.
- **Real-phone check (closed 2026-11-25):** the real-phone box of [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496) was accepted by the author on 2026-11-25 without a recorded real-phone capture. The only recorded evidence is an emulator run: an Android emulator (Pixel 9 AVD, Chrome 133), portrait only, 2026-11-25. It showed the first room's coach (the hand, the ghost knob and the chevrons, with the touch zone text; the hand vanished on a real drag). It did not show the lever's up-push step, the Ranged ring on a thrown stone, the left-handed layout, or the empty and throw pictograms. Whether the loop reads at arm's length and whether the hand hides the knob's travel is not recorded. A native-speaker review of the four translations is not recorded either.
- **References:** [TEXT_STYLE.md](TEXT_STYLE.md), [ROOM_CARDS.md](ROOM_CARDS.md), [ROOMS.md](ROOMS.md#hint-zones-195-d33), [ART_DIRECTION.md](ART_DIRECTION.md#hud-touch-art-d55-d138-d139-d140), [DIRECTIONAL_CONTROLS.md](DIRECTIONAL_CONTROLS.md).


## D140. The portrait strip shows a large rotate-the-phone prompt ([#493](https://github.com/jlogicgames/edgard_in_kimeria/issues/493), 2026-11-25)

- **Status:** Design approved by the author, 2026-11-25 (the pictogram, the large text, the prompt also in play, the animation). Built and tested headless. **Revises the rotate-hint note of [D53](#d53-mobile-browser-portrait-strip-rotate-hint-fullscreen-wake-lock-home-screen-app)** (a one-line 13 px hint at the top of the strip) and the rotate-hint exclusion of [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24) and [D138](#d138-the-touch-action-and-ranged-buttons-show-pictograms-not-text-492-2026-11-24). No real-phone capture is recorded for this decision.
- **Why:** Android Chrome playtest, 2026-11-19: in portrait the picture is very small, and the hint to turn the phone has to be in big letters. The hint was one small white line (14 CSS px) near the top of the strip, under the picture, easy to miss.
- **What the player sees:** on a touch window in the portrait strip layout (`TouchLayout.portrait()`), in every screen (menus, the story, the dialogue, play), the upper part of the strip holds a **phone pictogram** and, under it, `ROTATE_HINT` ("Rotate the phone for a bigger picture", every language, the catalogs unchanged) in the **30 px** font, centred, **two lines** in all five languages (`LocalizationLayoutTest`, width 328 units). The phone is drawn upright, holds, turns clockwise by 90 degrees to landscape, holds and turns back: a loop of **2.0 s** (hold 0.25, turn 0.75, hold 0.25, turn back 0.75; smoothstep on both turns, so it starts and ends slowly). A curved amber arrow bends over its upper right in the way it turns; on the way back the arrow is drawn mirrored, bending the other way. The prompt is not drawn in the landscape side-bar layout, on a window without a touch screen, or on a device that is not a touch device.
- **Geometry (strip units, 360 wide, Y down from the picture's bottom edge; `ui.RotatePrompt`, `TouchControls.drawRotatePrompt`):** the prompt fills the strip from `TOP_MARGIN` 12 to the highest thing the controls can show, minus `GAP_TO_CONTROLS` 10. That height is `CLUSTER_REACH` 78 above the cluster's centre (`TouchControls.portraitClusterY`, the strip's middle plus 8): the stick's grab circle (76), the Ranged button's hit circle (70.4) and its tutorial ring at full pulse (76.8), the stick-up tutorial's two chevrons (72) and ghost knob (52). `TouchControls.clusterReach()` computes it from the constants the cluster and the tutorial use, and `RotatePromptTest` fails if `CLUSTER_REACH` is smaller, so a change to either keeps the prompt clear. In the band: the pictogram, `ICON_MAX` 72 units (64 px art), 6 units of gap and the text (44 units for two lines); the block is centred in the band. The prompt depends on the strip's height only, so it does not move between a menu and play. The prompt is drawn before the cluster, so the tutorial's hand and ring are on top of it, and it never reaches them. The pause button is in the picture, above the strip. The cluster did not move.

  | Window (CSS px) | Strip | Cluster centre | Pictogram | Text | Controls begin |
  | --- | --- | --- | --- | --- | --- |
  | 390x844 | 576.9 | 296.5 | 72 at y 49.2 | y 127 to 171 | 219.7 |
  | 360x800 | 597.0 | 306.5 | 72 at y 54.3 | y 132 to 176 | 229.7 |
  | 412x915 | 596.8 | 306.4 | 72 at y 54.2 | y 132 to 176 | 229.6 |

- **A short strip (what was done):** a strip is portrait from 190 units up, so shorter windows exist, and the band shrinks with the strip (band = strip / 2 - 92: the cluster centre is strip / 2 + 8, less the reach 78, the gap 10 and the top margin 12). The pictogram shrinks first (down to `ICON_MIN` 40, no smaller), then is dropped; the text is drawn alone while the band holds its 44 units. When the band cannot hold the text (strip under 272 units, a window about 360x475 or shorter) **the controls win**: no prompt is drawn in play, and outside play (no controls are drawn) the text alone is drawn at the top of the strip. Measured with the real layout: 360x640 (strip 437) pictogram 72; 390x664 with the toolbars out (411) pictogram 63; 360x560 (357), 768x1024 tablet (277.5) and 360x480 (277) text only; 360x410 (207) nothing in play and the text alone in a menu (`RotatePromptTest.aShortStripShrinksThePictogramThenDropsItAndInPlayDropsTheTextToo`). The strip was not enlarged and the cluster was not moved to make room: a window that short is not a phone held upright. The trade-off: on such a strip in play no prompt is drawn at all, where the old one-line hint was always drawn.
- **Text size:** `FontSizes.ROTATE_PROMPT` = 30 (the title's baked size), drawn in the strip's own units: **32.5 CSS px** on a 390 px phone and 30 at 360 px, over [D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)'s 11 CSS px and more than twice the old 14. `TextMinimumSizeTest.theRotatePromptIsLargeInTheStripAtEveryPortraitWindow` asserts at least 22 CSS px (twice the minimum) and the title's size at four portrait windows; it replaces the test that measured 13.9 to 14 (the expectation is raised, nothing is weakened). 30 was already baked, so **13 left `FontCharacters.SIZES`**: nothing used it any more, `FontSizesTest` fails on a baked size that is unused, and `QuestSquare-13.fnt` and `.png` are deleted (and dropped from `tools/check_web_release_artifact.py`). The baked sizes are now 16, 18, 20 and 30, so `FontSizesTest` also asserts that no size is under 16 (it allowed 13 for the hint).
- **Art (D55 palette, no new colour; `art/hud/touch/rotate-phone.grid`, `rotate-arrow.grid`, `tools/touch_control_sprites.py`, `TOUCH_CONTROL_SIZES`):** `rotate-phone` 64x64, a portrait phone (20x32 px with its white ring) in cream with a navy outline, a slate screen with an amber sun and a navy hill, a speaker slot and a home bar, centred so it turns about its middle (its corners stay inside 64x64 at any angle); `rotate-arrow` 64x64, a navy-outlined amber arc over the upper right with an arrowhead. Both read on the dark strip (cream 17:1, amber 13:1). The arrow never touches the phone at any angle of the turn, mirrored or not (`RotatePromptArtTest` tests every 3 degrees). The contact sheet `docs/references/touch-controls-art.png` shows both. Looked at 3x and at the drawn size at 0, 30, 60 and 90 degrees before the approval; the first drawing (a 24x38 phone) let the phone's corner touch the arrowhead at about 48 degrees, so the phone was drawn smaller and the head narrower.
- **No allocation per frame:** the phone and the arrow are two pre-built regions drawn with `batch.draw(region, ..., rotation)`; the loop reads `TimeUtils.millis()` (no object); the text is laid out when the language changes, never per frame, and its width is fixed, so it is not laid out again for the window. `AllocationBudgetTest.rotatePromptDrawnEveryFrame` (the real portrait layout at 390x844, the menu pass and play alternating each frame, the loop clock swept through the whole turn, 1500 frames, the prompt drawn in every one): 96.1 B/frame in all, all of it the harness's GL and graphics proxies (two viewport applications a frame, measured alone: 96.1), so **0.0 B/frame** for the prompt; ceiling 8.
- **Tests:** `RotatePromptTest` (the loop: eased, smooth, 2.0 s, holds, flips with the return; the reach covers the cluster and the tutorial; room for the pictogram above the controls at 390x844, 360x800 and 412x915, in play and outside, in the same place; the short windows; the prompt drawn in portrait with its two pictogram parts and the text, in the menu pass and in play, and not in three landscape windows; not drawn on a desktop without touch or on a device that is not a touch device; the phone's turn and the arrow's mirror follow the clock; no overlap with any control circle in both handedness modes), `RotatePromptArtTest`, `TextMinimumSizeTest`, `FontSizesTest`, `LocalizationLayoutTest` (two lines at 30 px in five languages), `PortraitTouchLayoutTest`, `AllocationBudgetTest`, `validateSpriteArt`. `NoopBatch` counts rotated region draws and text draws so a test can see them.
- **Checked in a browser:** the release web build in the browser pane with touch emulation (390x844, Android user agent, device pixel ratio 2) on 2026-11-25: the prompt in the menu, the story and play (the phone turning, the arrow mirrored on the way back, the text on two lines, the tutorial's hand on the stick below it and nothing overlapping), no prompt at 844x390, and the text alone in play at 360x480.
- **Tolerances:** none raised, no allowlist entry; the old test's expectation (13.9 CSS px) is replaced by a larger one.
- **References:** [ART_DIRECTION.md](ART_DIRECTION.md#hud-touch-art-d55-d138-d139-d140), [DEVELOPMENT.md](DEVELOPMENT.md) ("Mobile browsers"), `docs/references/touch-controls-art.png`.

## D141. Options has a Sound switch and a Music switch ([#494](https://github.com/jlogicgames/edgard_in_kimeria/issues/494), 2026-11-25)

- **Status:** Accepted. The labels and the tighter Options rows were approved by the author, 2026-11-25.
- **Why:** Android Chrome playtest, 2026-11-19: sound and music could not be turned off.
- **Decision:** two rows in Options after Language and Display, `Sound: On/Off` and `Music: On/Off`, both on by default, saved under the preference keys `sound` and `music` (desktop file, browser local storage) and loaded at start. Sound covers every effect (one-shots, loops, menu blips, the desktop keep-alive loop); Music covers the menu and story tracks. They are independent, apply at once (Sound off ends running loops, Music off stops the track without a fade) and carry no volume slider. See [SOUND_DIRECTION.md](SOUND_DIRECTION.md#the-sound-and-music-switches-d141-494).
- **Layout:** seven rows of 40 units with 8 gaps are 328 high and ran off the 360-unit screen. **This menu only** uses 36-unit rows (the height of the selection arms) with 5-unit gaps, 282 in all, under the title at y 14 and centred between y 46 and y 332, with no panel offset. A portrait phone draws such a row about 22 CSS px tall (24 before). Rejected: Sound and Music side by side in one row, and an Audio submenu.
- **Tests:** `AudioSwitchTest` (a muted channel starts nothing, the other keeps playing, both survive a relaunch, running loops end, the story track follows Music, the seven rows fit between the title and the menu hint in five languages at both text tiers), `SettingsTest`, `MenuSelectionArmsRenderTest`, `LocalizationLayoutTest`.
- **Checked in a browser:** the release web build in the desktop app's browser pane on 2026-11-25. First start: both on, the menu track starts after Play, the seven rows sit above the hint. After a reload with both off the audio context stayed suspended until Play, was running after it, and no game sound or track started; switching Music on then started one track, off stopped it, on again (also after 35 s of silence) started one instance; Sound on brought back the menu blips; both choices were in local storage. Not checked: a real phone, and hearing the output by ear; both are in the release pass ([PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#rendering-and-audio), [#144](https://github.com/jlogicgames/edgard_in_kimeria/issues/144)).
- **Tolerances:** none raised, no allowlist entry.
- **Amended by [D189](#d189-the-exit-fanfare-follows-the-sound-switch-not-music-793-2026-12-04-amends-d141) (#793):** the exit fanfare, first built under Music, follows Sound; Music governs only the menu and story tracks.

## D142. The dialogue screen stands still: centred names, an even text box, a darker listener ([#616](https://github.com/jlogicgames/edgard_in_kimeria/issues/616), amends D78, D134, 2026-11-25)

- **Status:** Changes decided by the author, 2026-11-24 (review of the dialogue screen); the narrower line was added and the
  darker listener approved on a before and after frame of the web build by the author, 2026-11-25. The rest of the check in
  the running game is recorded on [#616](https://github.com/jlogicgames/edgard_in_kimeria/issues/616).
- **Still portraits:** the speaker's 1 px bob on a 1.2 s period is removed (`BOB_PERIOD`, `bobLift`). The 1 px of air around
  the portrait served only the bob, so the portrait is 160 px (was 158) and fills the opening. The fairy's own hover (D132) is
  unchanged.
- **No pointer:** the speech notch on the text box is removed (art, export, layout and draw call). The highlight names the
  speaker.
- **Names:** centred vertically in their plates by the glyphs' visible extent (highest to lowest pixel of that name in that
  font), on a whole pixel, in both text tiers (D137); the line height is not used. Before, the cap top sat 3 px under the
  plate's top whatever the font, leaving 3 px above and 11 below "Healer" at 18 px.
- **Text box:** right and bottom outer 2 px inside the outline are shadow walnut `2d1d11`; the visible band is 5 px on all
  four sides (was 5, 5, 3, 3). Details: [ART_DIRECTION.md](ART_DIRECTION.md#dialogue-screen-d78-playtest-f3f10-337).
- **Darker listener:** portrait multiplier (0.55, 0.58, 0.70) to (0.46, 0.49, 0.60); name multiplier 0.65 to 0.62, close to
  the floor of 4.5:1 for the healer's green on the dim plate (4.6:1; white 7.2:1; 0.61 would fail). Dimmed portrait outlines
  0.21 (Edgard) and 0.22 (healer) against the opening (at least 0.15); mean L drop 0.16 and 0.19.
- **Narrower line (author, 2026-11-25):** a spoken line stops short of the other speaker's picture instead of running the
  whole 556 px of the box: Edgard's from x 42 to the healer's window at x 444, the healer's, right-aligned, from Edgard's
  window at x 196 to x 598; 402 px either way. The box, the fonts and every string are unchanged.
- **Line limits changed (measured 2026-11-25, all five languages):** the narrower line wraps more. Every line still fits the
  four lines, but D78's "one line stays spare" no longer holds: at 18 px `HEALER_TALE_FIREGIFT` (all five) and the German
  `HEALER_TALE_THREAD` fill four; at 20 px also `HEALER_TALE_BLESSING` in uk, pl, de and be. `HealerDialogueTest` pins those
  cases, so no other line can grow into the fourth. D134's "at most two lines" for its fourteen lines becomes at most three,
  at both text tiers (the pinned German `HEALER_OFFER` exception is gone with it). D81's first-death line still takes two.
- **Tests:** `HealerDialogueViewTest` (every line of every script inside its speaker's span, still portraits filling their openings over 360 frames with both speakers, no pointer
  art requested, every name centred within 1 px in five languages at both tiers), `test_dialogue_frame_sprites.py` (the box's
  four sides at both heights, the dimmed name's contrast), `HealerDialogueTest` (the notch and bob cases removed).
- **Thresholds:** `LISTENER_DROP_MIN` raised from 0.10 to 0.15 (measured 0.16 and 0.19), so the listener cannot drift back to
  the old dimming (0.13 for Edgard). Loosened, for the narrower line: the three-line bound on spoken lines is four with the
  cases pinned, and D134's two-line bound is three.
- **Allocation (`AllocationBudgetTest`, two runs, 2026-11-25):** the dialogue screen's tale line and pre-boss stop 0.0 to 0.3
  B/frame, the thread being tied 0.5 to 0.7, the fairy 0.0, the paid hand-over 2.5 to 2.6; ceiling 8.
- **Checked by the agent, 2026-11-25:** the web release build in headless Chromium, the forest-0 start tale. At 1280 × 720,
  English: no pointer; 12 captures over more than 2.4 s of the healer's first line were identical in the windows and plates; the
  margins above and below "Edgard" were equal (12 and 12 screen px) and so were those of "Healer" (14 and 14); the text box
  sides read even in a zoomed capture. At 390 × 844 (3×, the large text tier) the Ukrainian and Belarusian names sat in the
  middle of their plates. After the narrower line, a rebuild at 1280 × 720 in German showed Edgard's answer wrapping before the
  healer's window and the healer's lines, the two four-line ones among them, wrapping after Edgard's window, all inside the box.
  **Not checked:** the desktop build, Polish in a running game, the pre-boss stop and the victory scene, a real phone.

## D143. Giant out-of-focus leaves frame the forest rooms ([#597](https://github.com/jlogicgames/edgard_in_kimeria/issues/597), 2026-11-25)

- **Status:** Accepted (author, 2026-11-25: sketch of `forest-0-ladder`; "build soft blur, but blur only foreground big leaves, the rest looks OK"). The author approved web captures of the built rooms (three `forest-0` rooms, `forest-1-mob` and a walk through the ladder room, 2026-11-26); the author checked the desktop build and reported it OK on 2026-11-26 ([#597](https://github.com/jlogicgames/edgard_in_kimeria/issues/597) closed). Amends [D108](#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236) and [D113](#d113-the-foreground-takes-big-near-pieces-drawn-by-hand-236).
- **Problem:** the D113 near pieces read as modest, and part of them sat behind the HUD; the author wanted big, dark, close shapes right in front of the camera.
- **Decision:** (1) six `edge-giant-*` pieces (two large typed leaves on typed stems) are added to every forest room in a nearer, faster group of their own, in front of its earlier foreground pieces, which all stay; (2) they alone are **blurred** (Gaussian radius 2.6, baked by `tools/parallax_sprites.py` from the `blur=` option of the grid's piece line; nothing is computed at run time), so the hero is the thing in focus: the third pass's "no Gaussian blur" no longer holds for them; (3) they stay clear of open pits at every camera x, and every game room has at least one, both checked by `check_giant` in `tools/parallax_mock.py`; (4) a side mass is left out of a room where it cannot pass (`forest-1-traps` has no left one; 12 rooms have the right one); (5) `forest-0-ladder` also takes `rise-reeds`, `rise-fern` and floor clumps.
- **Own layer, factor 2.2 (author, 2026-11-25: "Is the parallax of the blurred leaves the fastest, or the same as the other unblurred ones? If it's the same, that's strange."):** the first build drew the leaves in each room's `foreground-<room>` group at 1.6, after the older pieces, and hid most of the bottom detail (by bounding box 97 % of a `clump-leaves` in `forest-0-lever`, 100 % of a `rise-reeds` in `forest-0-platform`, found in review). They now lie in `foreground-near-<room>`, drawn after it, at 2.2. Why 2.2: it reads clearly nearer (1.375 times the sharp pieces' speed) and was the one of 2.0, 2.2 and 2.4 where the placement search found a spot for every right-hand mass (at 2.0 and 2.4 it found none in `forest-1-spider` and `forest-canopy`). The loader accepts the second group name; `ParallaxRenderer` already drew every group of the room at its own factor.
- **Bottom detail (author: "Just add more of the bottom pieces that were there before, then they will be visible."):** 140 more sharp low pieces, 3 to 11 a room (`MORE_BOTTOM` in `tools/parallax_game.py`: 37 `clump-fern`, 30 `clump-mixed`, 28 `tuft`, 19 `rise-reeds`, 13 `clump-leaves`, 8 `rise-fern`, 5 `clump-grass`); nothing was removed.
- **More leaves, some up to the floor (author, 2026-11-25, translated: "there are blurred leaves, but somehow very few; let them now and then reach floor level, and the other layer of leaves and ferns may also rarely rise to floor level: more variety, but traps must not be covered"):** the bottom clumps of giant leaves go from 77 to 122; 43 of them, in 23 of 24 rooms, stand with their leaf tips on the floor line (top y 288 or 296; `forest-entry` has none, its pits and objects leave no place), and 24 sharp `clump-*` and `tuft` pieces in 21 rooms are raised to it. No rule or limit changed: rule B (so no trap or its cue is covered), the pit rule, the cover time and the hidden share all still hold.
- **Hidden share:** over the room's steady cameras together a giant leaf hides at most 35 % of a sharp piece's on-screen pixels, and at the first or the last camera at most 50 % where at least a quarter of the piece is on screen (`check_share`). Why: with two layers at different speeds a leaf must cross a piece now and then, so zero is impossible; at one third on average about two thirds of every piece is still seen, enough to read as that plant, and the resting views, where a still screen cannot reveal what is behind, never lose more than half. Bleed pieces (`-top`, `-foot`) are not judged.
- **How drawn:** every row of `leaf-giant-a.txt`, `leaf-giant-b.txt` and `stem.txt` is typed, as runs (`12. 1h 1g 20b`); `stamp.py` unpacks and copies them, no shape generator. The placements were found by a one-off search over the rules above and written into `tools/parallax_game.py` (`NEAR`).
- **HUD (author, 2026-11-25):** "HUD must be on the foreground and cover all the elements, so no layer should cover HUD, so there should be no need to move anything below it." The game draws the HUD in screen space after the world (`KimeriaGame`: `hud.render` after `renderWorld`, which includes the foreground), so no layer can cover it: a piece under the HUD is acceptable, and the earlier top-hung pieces stay where they are. The first build's HUD-clearance gate for the giant leaves is dropped, because it protected nothing; the pit rule is kept, because a pit has no collision and rule B does not see it.
- **Measured:** `parallax_mock.py --check --game`: 24 rooms, 0 covered objects, the hero standing hidden at 0 box x, walking hidden at most 0.14 s (limit 0.5 s; both groups together), no pit cover, sharp pieces hidden at most 33 % over all cameras (limit 35 %) and 44 % at a resting camera (limit 50 %), no visible layer edge. `forest-fg.png` grows from 896x1072 to 896x1600 px and from 68 812 to 184 581 bytes (+115 769); the sheet stays under 2048 px.
- **Gate:** `validateParallax`, `tools/test_parallax_game.py` (a leaf slid over a pit or over a sharp clump, a near group with another factor, out of draw order or missing, fails; the hero cover adds both layers), `ParallaxRendererTest`, `TiledMapParallaxTest`, `AllocationBudgetTest`. The check canvas now reaches every placed object (the earlier 160 px left pad clipped pieces far outside a narrow room). No tolerance raised, no allowlist entry.

## D144. The forest floor is one tile higher: 64 px of soil under it ([#648](https://github.com/jlogicgames/edgard_in_kimeria/issues/648), 2026-11-26)

- **Status:** Accepted. The raise was decided by the author, 2026-11-25; the author approved the desktop before and after frames of all 24 rooms, the web frames and the hand adjustments below on 2026-11-26. The author played the whole game on 2026-11-26 and reported it all well ([#648](https://github.com/jlogicgames/edgard_in_kimeria/issues/648) closed).
- **Problem:** a forest room is 368 px tall on a 360 px view with the floor line at y 320, so only 48 px of soil showed, and the bottom foreground detail had too little room under the blurred leaves of D143.
- **Decision:** the floor line of all 24 forest rooms is y 304 (world Y grows downward) and the soil band under it 64 px. Whatever is measured from the floor moves up 16 px with it (tiles, collisions, hero starts, monsters, traps, levers, pickups, platforms and ledges, trigger zones, trees); the ceiling and what hangs from it stays; the `far`, `grove` and `mid` layers and the standing foreground pieces rise too. The room's play height shrinks from 320 to 304 px. Rejected: two tiles (too much play space lost) and a raise without the backgrounds (the grass would sink behind the soil).
- **Why platforms move with the floor:** they are reached from it, so jumps, patrols, lifts and climbs keep their shape. The one link that shrinks is under what stays high: the top branch of `forest-1-tree` (its jump is 32 px, was 48) and ceiling-hung things, which are 16 px nearer.
- **Migration:** `tools/raise_floor.py` (one time; it refuses a raised map), then `tools/parallax_game.py`.
- **Hand adjustments:** `forest-0`'s first dropping ladder keeps its raised place and drops 96 px instead of 112 (raised, its outline against the moon fell to 0.17, limit 0.28); the hive over `forest-1-hive`'s ladder stays at y 96 (0.26 raised); in `forest-2` two canopy-fringe tiles hang beside the stone at x 2224 (its lip fell to 0.22 against a passing cloud once the trees rose out of its backdrop; 0.358 with the leaves); the `decor-vine` colours are 1.1 times lighter (body 0.076 under the 0.08 floor against the raised trees; 0.081 to 0.180 now). Foreground: seven hanging curtains rise 16 px too (top -16), one `tuft` moves in `forest-0-ladder` and one in `forest-canopy`, one giant leaf moves in `forest-0-traps` and one in `forest-1-traps` and two in `forest-entry` stay at their old height, all so that rule B, the pit rule and the hidden share still hold. No limit changed.
- **Measured:** the retry after a death at the `forest-1-traps` log is 6.58 s (was 6.47 s); every other pinned beat time held within its 0.1 s. `forest-1-hive`'s ladder hive hangs 182 px over the floor (was 198 px).
- **Foreground sheet:** every `-foot` bleed piece is 2 tile rows (the last pixel row repeated), so a standing piece moved up 16 px still ends below the screen; `forest-fg.png` grows from 896x1600 to 896x1632 px.
- **Test geometry moved with the maps:** Y constants in the room tests, the three scripted routes and the parallax tests' offsets and leaf fixture moved by 16 px; the load-rule tests' synthetic maps keep their own floor at y 320. No tolerance changed. `LadderLessonTest` now expects `forest-0`'s retracted ladder foot 16 px past the ledge top.
- **Gate:** `validateParallax`, `validateContrast`, `check_tiled_links.py`, `:core:check`.

## D145. The forest flying beetle: it hovers, hears, draws its dive and bursts on the spot where the hero stood (#330, #240, #398)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** the run from the flying beetle must start within 0.28 s of the commit (0.70 s with the assist).
- **Status:** Accepted (author, 2026-11-26: the card as proposed). Built; the author approved the redrawn sprites and the room, `forest-roost`,
  on 2026-11-26 and played the monster, its sounds and its timing by 2026-11-27 ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)).
- **Amended** by [D146](#d146-the-flying-beetle-flies-over-what-stands-in-its-line-330-amends-d145) (2026-11-27): the beetle flies over what stands in its line, dive depth is
  measured under the level line, and `forest-roost` was widened; the flight, commit, load-check and placement figures below
  that D146 names are replaced there.
- **Amended** by [D147](#d147-the-flying-beetle-gathers-its-blast-round-itself-and-bursts-up-off-the-ground-330-amends-d145) (2026-11-27): its wind-up and burst effects.
- **Amended** by [D148](#d148-the-flying-beetles-blast-kills-in-the-shape-it-is-seen-in-330-amends-d145-d147) (2026-11-27): the lethal shape of its blast.
- **Decision:**
  - **Look.** Ten 40×32 frames after the author's photos of a beetle in flight (2026-11-26; a first drawing with bat-like
    wings on a domed shell was rejected): two crimson wing covers lifted apart, a long veined clear hindwing, a segmented belly,
    jointed legs, clubbed antennae and a glowing eye, in the danger family. Body hitbox `rect(10, 17, 22, 15)`; wings, covers
    and antennae outside it. **Contact is harmless.**
  - **Flight (the D103 rule for a flier).** A straight level line authored with `offNeg`/`offPos`, 40 px/s, the body's bottom
    **40 to 64 px** above every surface under it. No free flight: it leaves the line only to dive, once, along a straight line
    its wind-up has drawn.
  - **Hearing** 96 px either side, in a band from the body's top 96 px down; lost beyond 144 px or after 1.0 s out of the band.
  - **Notice (body language, D100):** claps its wing covers and drops 3 px, opens them, claps, tips its head down: 0.5 s, not
    scaled; `flying_beetle_notice`.
  - **Chase** 70 px/s along its line.
  - **Commit:** the hero's middle within 48 px either side, the first surface under him below the body and at most 64 px under
    it, and a clear straight line from the body's middle to 8 px over that spot (no solid, one-way platform or moving
    platform). The spot is locked.
  - **Wind-up:** `TrapWarnings.duration(DEFAULT_WARNING_SECONDS)`, 0.8 s, 1.2 s with the assist: shake and blink, specks down
    the dive line and round the 80×32 box at the target; `flying_beetle_windup`(`_long`).
  - **Dive** 0.25 s along the line, `flying_beetle_dive`; something moving into the line stops it there.
  - **Burst:** a box 80 px wide, 24 px above and below the body's middle, cut at the surface under it, tested once: at the end
    of a dive it is the ground beetle's 80×32, cut at the drawn surface even if that has gone since (a collapsed platform, a
    lift moved away). A burst due at the end of a dive resolves on the next frame, so a fireball cast
    or a stone thrown that frame wins (#503, #505). The ground beetle's effects (an oval halo in the air), `beetle_pop` and
    near-survivor shake.
  - **Answers.** Fireball, stone, torch: a quiet kill in any state. The sword in any state and a stomp before it commits burst
    it at once; the box always reaches that hero. A stomp on a committed one bounces him off. No blood.
  - **Body (D101):** it falls and lies on the surface below, on its back with one wing flat; over a pit, nothing. A burst leaves
    nothing.
  - **Load checks** (`FlyingBeetle.problem`): the line inside the room and the camera's view, clear of solids, platforms,
    hanging objects and the whole area each moving one passes through; the highest static surface under it 40 to 64 px below,
    nothing that moves closer than 40 px; no burst over the entrance body, the `RoomExit` or a `Checkpoint`, on the line or
    anywhere along any dive on to any surface (conservative: a dive whose line a solid would block counts too).
- **Why:** the first monster that brings its blast to a spot from above: the answer is to leave where it **will** be, to use a
  roof, or to jump and shoot. The level line keeps every retry the same (D7), the drawn line and box keep what kills seen
  beforehand (D5, D103), and the shared box, effects and sound make one blast to learn for both beetles.
- **Measured (2026-11-26):** from the locked spot the hero needs 45.5 px (0.46 s), leaving 0.59 s of the 1.05 s from commit to
  burst (0.99 s with the assist). A body 40 px up: a standing fireball (9 to 19 px) and a standing throw (top 34 px) fly under
  it, and a jumping one hits over at least 8 cast frames (`FlyingBeetleTest`). Pose: the body differs from its closest live frame
  (`clap`) in 76.8 % of the silhouette (floor 25 %). Contrast at trial placements in all 24 forest rooms
  (`check_contrast.py` metrics, floor line y 304, 40 px up): live outline 0.295 to 0.834, above the active 0.28. `BeetleFx`
  peaks with three of them: 69 soft, 347 hard, so the hard pool grew from 400 to **440** (25 % headroom; no threshold changed).
  Allocation, the failing commit of a chase under a platform included: 0.1, 0.1 and 0.1 B/frame in 3 runs (ceiling 8).
- **Review (2026-11-26, a separate session):** eight findings, fixed the same day: a body killed overlapping a step was lifted
  on to it (now moved off sideways); the load checks missed moving objects' travel and dives on to a floor under a ledge; the
  burst followed a surface that had gone; tests, the allocation scene and the contrast mirror did not cover what they named.
  The thin line probe stays: a diving sprite can overlap a corner by a few px, which changes no kill.
- **Placement (2026-11-26):** `forest-roost`, forest-2's fifth room (640 px, appended at the map's end, listed after
  `forest-glade`): a thorn root, the beetle, a falling stone; the first meeting is under a one-way ledge beside the end of its
  line, at its height ([ROOM_CARDS.md](ROOM_CARDS.md#forest-roost)). The ledge's right end is within its commit reach and level
  with it: a hero there is dived at along the ledge, and running off it clears the box. Measured with a scripted hero: the route
  5.48 s with and without the assist, safe at every start delay through a whole patrol; contrast along its line 0.315 to 0.826.
- **Applies to:** the ground beetle shares its effects; D101's flying-beetle line is built as written there.

## D146. The flying beetle flies over what stands in its line (#330, amends D145)

- **Status:** Accepted (author, 2026-11-27, after playing `forest-roost`: the beetle stopped head first against the ledge and
  hung there; the proposal to fly over it was approved). Built; the author played it the same day with no remarks on the flight
  and changed the effects ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330), D147).
- **Decision:**
  - **Route.** The authored level line, lifted over a **static** solid or one-way platform the body's sweep reaches into,
    whose top is not below the line (the body's bottom) and is cleared by a rise of at most **96 px** (`MAX_CLIMB`): the body's
    bottom **48 px** (`CLIMB_HEIGHT`) above that top. Beside it the beetle rises and sinks **1 px for each px** along the
    line, in patrol and chase. Anything taller, and anything that moves or hangs, still bars the line (a load error).
  - **Dive depth** is measured under the **level line** (64 px, `MAX_HEIGHT`), from any height: from over a platform it
    reaches the floor beside it (96 px in the same 0.25 s, at most about 430 px/s). The straight-line test stays: under a
    platform the line is cut, so a roof is still the shelter. It now steps every 2 px (was 3), and the commit tests a wider
    square (4 px) than the dive (2 px), so a committed dive never stops short on a corner.
  - **Load checks** walk the route: the body inside the room and the camera's view and clear of every blocker; no surface
    closer than 40 px under it; surfaces under the level line, the flown-over ones aside, at most 64 px below it; no burst on
    the route, and none along any dive from it on to a surface as deep as the line allows, over a standing place.
  - **Room.** `forest-roost` grew from 640 to **736 px**, because the first meeting's pocket needs 96 px between the beetle's
    reach and the thorn root ([D105](#d105-rooms-are-dense-one-beat-about-every-3-s-and-a-first-meeting-gets-a-safe-pocket-not-a-room-of-its-own-499)): the ledge is at x 4800, the line (x 4726-4950) crosses it and goes on
    behind it, the stone is at x 5096 under a deeper soil overhang (`lipTop` 96). At 48, once the camera scrolls, the drifting
    cloud lay behind its cue (outline 0.214, floor 0.28); now 0.322.
- **Why:** a flier stopped by a waist-high ledge reads as broken. The route still comes from the map alone, so every retry is
  the same (D7), and it is checked at load (D103). The wind-up, the line, the box and the time to escape are unchanged.
- **Measured (2026-11-27, scripted hero):** the route 6.43 s with and without the assist; it commits on the mastered route
  and the hero clears it at every start delay, 5 frames at a time through 12 s; under the ledge a hero's centre at x 4800 to
  4848 is never committed to; beside it and on it he is dived at and can leave the box either way. Contrast along the route:
  live outline 0.319 to 0.827, body 0.331 to 0.514. Allocation with a route over a ledge: 0.0 B/frame (ceiling 8).
- **Amended (author, 2026-12-04, [#732](https://github.com/jlogicgames/edgard_in_kimeria/issues/732)):** the lowest line the load
  check allows rises from 40 to **46 px** (`FlyingBeetle.MIN_HEIGHT`), so the line is 46 to 64 px. Since D166 the standing sword
  box is 46 px tall and reached a body flying 40 to 45 px up (a scripted swing burst it and killed the swinging hero), which
  broke the rule that a standing hero's sword cannot reach it. No shipped room changes (`forest-roost` flies 64 px up). The
  test fixtures `flying-beetle-*.tmx` that flew 40 px up moved 6 px higher (y 248 to 242, a body bottom 46 px up) and the
  constants of `FlyingBeetleTest` with them; `theStandingSwordCannotReachItOnItsLine` passed without swinging (the swing
  starts only on the ground) and now settles first and asserts the swing began. Re-measured at 46 px (scripted, 60 Hz): a jumping
  fireball kills when cast with the feet 30 to 50 px up (12 cast frames), a jumping stone or torch with the feet 6 to 35 px up
  (12), and the dive is down at fireball height for 7 frames and at stone height for 12. No tolerance was raised.

## D147. The flying beetle gathers its blast round itself and bursts up off the ground (#330, amends D145)

- **Status:** Accepted (author, 2026-11-27, after playing it: no rectangle on the ground; the energy gathers as a sphere round
  the beetle, knowing the aim reads a little less; a half dome where it bursts, with nothing flying into the ground). Built;
  the author accepted it the same day from screenshots of the gathering and the burst
  ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)).
- **Amended** by [D148](#d148-the-flying-beetles-blast-kills-in-the-shape-it-is-seen-in-330-amends-d145-d147) (2026-11-27): the kill shape, which this left a box.
- **Decision:**
  - **Wind-up:** the specks are born on a ring 28 to 32 px round the body's middle and drawn in to it (`BeetleFx.gather`).
    Nothing is drawn round the target any more. The dive line's specks stay: they show where it will go (D103).
  - **Burst on a surface** (any burst whose box a surface cuts, the end of a dive above all): the flash and its core are half
    glows lying on the surface (`KimeriaParticleSystem.KIND_DOME`), with the half-ellipse halo; every particle starts just
    above the surface and flies up and away, and none is drawn under it. A burst in the open air stays a whole oval.
  - **Unchanged:** the kill box (80×32 on the surface at the end of a dive), the timings, the sounds, and the ground beetle's
    effects, which outlined its box until [D149](#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136)
    gave it the dome (#618).
- **Why:** the gathering belongs where the blast is stored, and a blast off the ground should not go into it.
- **Known difference:** the reach is no longer drawn before the burst, and the half dome (rx 40, ry 32) does not fill the upper
  corners of the 80×32 box, which still kill.

## D148. The flying beetle's blast kills in the shape it is seen in (#330, amends D145, D147)

- **Status:** Accepted (author, 2026-11-27: "the kill zone is still a rectangle, make it a half-circle"). Built; the author played it the
  same day ([#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)).
- **Decision:**
  - **Off a surface** (the end of a dive, or any burst a surface cuts): the half ellipse standing on it, **40 px** out to
    either side and **32 px** up, the one D147 draws. It is as wide and as high as the old 80×32 box, without its upper
    corners. Nothing under the surface is reached.
  - **In the open air:** the ellipse round the body's middle, 40 px out and 24 px up and down.
  - **Melee stays punished (D145):** a hero whose sword or stomp bursts it is always caught, also at the tip of his reach,
    where the shape would just miss him.
  - **Particles** of the flying burst (halo, spray, embers, chips) stay inside the shape; the steam may drift above it.
  - **Load checks** still test the box round the shape, which is at least as large, so no placement became legal by this.
  - The ground beetle was left unchanged here; its dome is built since, in
    [D149](#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136)
    ([#618](https://github.com/jlogicgames/edgard_in_kimeria/issues/618)).
- **Why:** what kills is what is seen (D5).
- **Measured (2026-11-27, scripted hero):** a standing hero is reached as far out as before (40 px, so 45.5 px from the
  target clears it), and the pinned times of `forest-roost` are unchanged.

## D149. The ground beetle's burst kills in the dome it is seen in (#618, amends D100, D136)

- **Status:** Accepted (the shape: author, 2026-11-24, [#618](https://github.com/jlogicgames/edgard_in_kimeria/issues/618)). Built. Checked in the running game, 2026-11-27: the look accepted by the author after playing the desktop build; the web build checked by screenshots when it was built.
- **Why:** the burst and above all its wind-up read as a rectangle. What kills is what is seen (D5).
- **Decision:**
  - **Lethal shape:** the half ellipse inscribed in the old 80×32 box, standing on the beetle's floor line: **40 px** out to
    either side and **32 px** up. Nothing under the floor line is reached; touching the edge is not. The reach along the floor
    and the height are as before; only the upper corners stop killing. It is the shape of a flying beetle's burst off a
    surface (D148), and both use one test (`FlyingBeetle.reaches`, through `Beetle.reaches`).
  - **Wind-up:** the specks are born on the dome's rim (the curve, not the floor line) and drawn in to the body.
  - **Burst:** the flash and its core are half glows lying on the floor (`KIND_DOME`, 44 and 20 px; round before). The halo is
    unchanged. The spray and embers are cut at 2 px inside the rim and the steam starts and rises no higher than that; the
    shell chips already flew inside it. Every particle is born and ends inside the dome. The soft steam puffs and the halo's
    dots, as they arrive on the rim, may be drawn a few px past it. The chips still fall to the floor (D136); the upward-only
    burst of D147 stays the flying beetle's.
  - **Load check:** the swept blast is the swept dome, so a standing place in a corner past a range end no longer rejects a
    map. The check that the range plus 40 px stays inside the room is unchanged.
  - **Melee stays punished (D100) with no special case:** the sword reaches the beetle from at most 28 px off its middle (11 px
    of body, 17 px of blade) and a stomp stands on it, while the dome reaches 40 px along the floor and 36 px at the height of
    the beetle's top. The flying beetle needs its rule of D148 because its shape is in the air or below it; this one does not. As before,
    only a hero whose whole body is under the floor line survives a swing that sets it off.
  - **Unchanged:** the trigger (still inside the dome), the timings, the sounds, the shake and the flying beetle.
- **Measured (2026-11-27):** a standing hero touches the floor line, so his escape distances of D100 are unchanged; a jump
  that clears 32 px still clears it from any place, and off its middle less height is enough (27.7 px at 20 px to a side).
  Every time the tests print, the pocket and beat times of the beetle's rooms among them, equals the run before the change.
  `BeetleFx` peaks are unchanged (69 soft, 318 hard; pools 92 and 440); allocation of the beetle scene 0.0 B/frame (ceiling 8).
- **Tests:** `BeetleTest` (a hero in a corner outside the dome survives and inside it dies, from both sides; the reach along the
  floor and the height; the trigger inside the dome; the sword at the tip of its reach from both sides and several heights; the
  load check's corners), `BeetleFxTest` (every speck born on the rim and drawn in; every burst particle inside the dome, over
  the floor line).

## D150. The branches are redrawn and the falling branch's split stays on the trunk (#556, 2026-11-27)

- **Status:** Accepted (author, 2026-11-27, from drafts of all frames, native-size room samples and the stub mock).
- **Context:** playtest 2: the falling branch had a drawn break point that fell with it (F16), and the three branch sprites
  looked like dogs (F26): a dark head-like end, a pale collar-like band, a flat body and parts hanging under it like legs.
- **Decision:**
  - **Shapes.** Falling branch: a crooked limb with forked twigs and violet leaves. Sound branch: bark in lengthwise streaks
    with a knot, tapering to a leaf tuft at its tip. Rotten branch: dead grey wood tapering to a broken tip, one dry leaf
    under the tip. Nothing hangs under the middle of a walkable branch.
  - **Cue (replaces #361's band).** A pale raw-wood wedge opening from the top of the joint into an ink crack, with a bunch
    of leaves under its trunk side, in the resting and rustle frames.
  - **Stub.** From the moment the branch falls, the leftmost 11 columns of the resting frame are drawn where it hung
    (`FallingBranch.STUB_WIDTH`); the falling frame has no pale wood. The stub is harmless and goes with the room rebuild.
  - **Unchanged:** frame sizes and counts, hitboxes, zones, timing, routes, and the joint's ramp into the trunk (D130).
- **Measured (2026-11-27, `check_contrast.py`, floor 0.28, no threshold changed):** worst outline, before / after: falling
  branch at rest 0.375 / 0.374, sound branch 0.354 / 0.299 (left copy 0.380 / 0.340), rotten branch 0.308 / 0.299. The two
  walkable branches have less margin than before: their taper and plain underside give the outline less to read by.
  Keeping the underside ink out of the moon rim measured 0.240 and 0.267, so the rim stays.
- **Update ([#594](https://github.com/jlogicgames/edgard_in_kimeria/issues/594), 2026-11-27):** both walkable branches are lifted
  by leaf colours (sound 0.318, rotten 0.330); the figures above record the state before. Details in D120's #594 update.
- **Amends:** D80 (how the rotten branch reads apart from the falling one: violet leaves, not buds) and D122 (the break at the
  trunk is now the stub that stays there).
- **References:** [TRAPS.md](TRAPS.md) falling branch and falling platform cards; [ART_DIRECTION.md](ART_DIRECTION.md)
  "Forest trap sprites".

## D151. The forest mosquito swarm: it flies like the bat, the sword only scatters it and a stomp kills the hero (#645, #240)

*Amended by [D169](#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168) (2026-11-30): the swarm scatters on the strike; its 0.7 s is no longer the swing's length.*

- **Status:** Accepted (author, 2026-11-25 for the movement, the deadly contact and stomp, the harmless sword, the two
  kills and the free ways past; 2026-11-27 for the rest, approving the card with every recommendation). **Amended
  2026-11-27 after the author's playtests:** the mosquitoes are dots of 1 or 2 px that all fly freely, half as fast as
  first built; the swarm flies at 25 px/s; what kills is an 18×14 core inside the cloud; the flight has no sound and the two
  sounds left are quiet whines. The author checked this version in the game, on desktop and web, and accepted it
  (2026-11-28, [#645](https://github.com/jlogicgames/edgard_in_kimeria/issues/645)).
- **Decision:**
  - **Look and shape.** An oval cloud, **22×18 px**, of 28 mosquitoes, **each a dot of 1 or 2 px** (the plain pixels of the
    hive's stingers). All fly freely over the whole cloud, each on a slow path of its own that is a fixed function of the
    swarm's clock (about 6 px/s). **What kills is the cloud's core, an oval of 18×14 px**, 2 px inside it all round, where
    they are thickest; the fringe is harmless (D5, D10). The author chose this on 2026-11-27 after seeing eighteen of the
    dots kept on the rim of a lethal 22×18 oval: the rim read as a drawn circle, which mosquitoes do not fly in.
  - **Flight.** The `Bat`'s kind: horizontal or vertical inside Tiled `offNeg`/`offPos`, at **25 px/s**, half the `Bat`'s
    (the author: a real swarm moves about twice as slowly as the first build). It never reacts to the hero: no notice beat,
    no wind-up; the moving cloud is the warning (D7). Nothing is scaled by the assist.
  - **Contact** is lethal on every side, **also during a swing**, and lands on the swarm's next frame, so a ball cast or a
    stone thrown on the touching frame wins (#503, #505).
  - **Exception to [D4](#d4-stomp-is-allowed-from-above-only):** landing on it kills the hero. No bounce.
  - **The sword never kills it.** Once per swing that reaches the core it blows the mosquitoes away from the hero: the near
    edge stays, the far edge goes **12 px** further, out in 0.1 s, held 0.2 s, gathered in 0.4 s. The core stretches with
    the cloud and stays lethal, and
    its flight goes on. The blade passes through, so the swarm shields nothing behind it.
  - **Kills:** a thrown stone (it stops and drops), a fireball (spent) or a thrown torch, each taking the whole swarm.
    **No body** ([D101](#d101-monster-bodies-a-monster-killed-quietly-leaves-its-body-posed-apart-from-the-living-which-reacts-to-the-hero-and-is-finished-by-a-weapon-327-240-398)): its mosquitoes drop and fade within 0.8 s, as embers first when fire took
    them. They are the swarm's own sprite frames: the art gate rejected a first version that drew them as particle squares.
  - **Sounds:** none while it flies. Two quiet whines: `mosquito_scatter` (one mosquito, when the swarm evades a swing) and
    `mosquito_die` (several, when it dies). The author said mosquitoes whine very quietly and that the swarm may well fly
    without a constant sound; the loop of the first version is removed. Test targets changed with the new files
    (`test_generate_sounds.py`), because the author judged the first level far too loud: RMS -22 and -21 to **-31 dBFS**
    both (measured peaks -23.8 and -18.1, over the unchanged audibility floor of -24), lengths 0.26 to 0.34 and 0.36 to
    0.44 s to **0.4 to 0.5 and 0.65 to 0.75 s**; the whine's loop and level rows are gone with it.
  - **Load checks** (`MosquitoSwarm.problem`, mirrored in `check_tiled_links.py`): on the whole 22×18 cloud, stricter than
    the core needs, with the scatter's 12 px either side, the
    line is inside the room and view, clear of anything solid, one-way, hanging or moving and of the whole fall of a falling
    branch or stone, off every standing place, over floor, and leaves a free way past (D26): under at 24 px up or over at
    most 32 px up with 80 px of clear height; a vertical line leaves one of the two open at least 0.75 s of every cycle. A
    way round is not judged.
- **Why:** the author asked for a monster the sword cannot answer. A harmless scattered cloud, or a sword that held it off,
  would give the sword a use the author did not ask for.
- **Built (#645):**
  - **Code.** `entity/enemy/MosquitoSwarm.java`; `Enemy.stopsSword`, `Enemy.touchesDuringSwing`
    and `Enemy.hitByFire` (the blade passes through it, its contact counts during a swing, fire flares it). What the blade
    passes through reacts in a pass of its own, so a monster listed before the swarm cannot take its scatter, and a dead
    swarm still falling never becomes the swing's kill (it made the swing crumble the body it had just left, D101). A
    dropped level ends the loop it started, the wall's rumble (`KimeriaGame.dropLevel`).
  - **Art.** `art/objects/monster/mosquito.grid` (six 2×1 frames), outline 0.354 to 0.605 in `forest-hollow` against the
    floor of 0.28 (no threshold changed; the first version's 5×4 sprites measured 0.306 to 0.372).
  - **Sounds.** Seeds 7602 and 7603; the other generated files are unchanged.
  - **Room.** `forest-hollow`, forest-2's sixth room ([ROOM_CARDS.md](ROOM_CARDS.md#forest-hollow)).
- **Measured (2026-11-27, scripted hero):** a running jump towards the low swarm clears it over 0.55 s of take-offs, after
  it over 0.41 s, from standing never; a hero who stands swinging at an oncoming one dies 0.68 s after the blade first
  reaches it. Every drawn pixel, gathered over two minutes or scattered, lies inside the cloud (no tolerance); from the rim
  of the core the nearest drawn pixel is 1.68 px away at the median and within 3.42 px 95 times in 100 (widest 5.43).
  Allocation (`AllocationBudgetTest.mosquitoSwarmThroughTheRealLevel`): 0.0 B/frame in 3 runs (ceiling 8). `forest-hollow`:
  the figures on its room card.
- **Tests changed with the free flight**, because what they pinned changed by the author's decision:
  `whatIsDrawnIsInsideTheLethalOval` and `theLethalEdgeIsDrawnAllRound` (no gap over 2 px) became
  `whatIsDrawnStaysInTheCloudRoundTheCore` and `theRimOfTheCoreIsRarelyFarFromAMosquito` (median at most 2 px, 95 in 100 at
  most 4.5); the swing death 0.34 to 0.68 s; the jump after it 0.14 to 0.41 s and the standing jump under 0.2 s to none; the
  room's pins to the card's new figures, the blind walk under the rising swarm now counted over start delays (51 of 145 die)
  instead of one death at 5.98 s.
- **Applies to:** the Swamp swarm ([#646](https://github.com/jlogicgames/edgard_in_kimeria/issues/646)) keeps this behaviour.

## D152. The false honey fungus bursts as sparks and a ring, not a swirl (#608, amends D63)

- **Status:** Accepted (author, 2026-11-27: first the card, with streak sparks, then the built look from frames of the web
  build). Built ([#608](https://github.com/jlogicgames/edgard_in_kimeria/issues/608)).
- **Context:** playtest 3 (2026-11-24) read the swirling shader haze of #296 as an ugly whirlwind.
- **Decision (gameplay unchanged):** the trigger, the swell and its shared warning, the 24x24 lethal square, its 1.0 s, the
  sound `spore_puff` (D63) and every placement stay. Only the lethal burst's look changes:
  - 36 spore sparks out of the cap tuft at once in all directions, 24 reaching the square's edge and 12 stopping nearer,
    as short streaks that close into points; they brake, hang and dim, and are cleared with the hitbox. A spark's head is
    1.6 to 2 px (the card's text said 2 to 2.5 px; its approved mock drew 1.6 to 2). At game scale the streaks show only in
    the first moments and the sparks then read as specks; the author accepted that look.
  - One lime ring from the tuft to a 12 px radius over 0.4 s (`effects.RingPool`).
  - Lime palette `e6f26a / a6e04a / 5fa02a` kept, so it stays apart from the golden harmless burst. Apart from the
    puffball (D125) by motion: radial and a ring here; an upward jet, grit squares, a haze and a flash there.
  - No shader of its own: `spore_cloud.frag`, its fallback path and the test-side `SporeCloudPreview` with its sheet are
    removed.
- **Built:** a new particle kind, `KimeriaParticleSystem.KIND_SPARK` (a braking flight with a streak; none of the existing
  kinds brakes or draws one). Numbers: [ART_DIRECTION.md](ART_DIRECTION.md) "False honey fungus spore burst".
- **Kept:** D5 (every quad and the ring inside the lethal square, `SporeCloudTest` over 40 seeded bursts), D63, D93 (seen
  and heard at the lethal moment).
- **Measured (2026-11-27):** `AllocationBudgetTest.falseHoneyFungusCloudsInTurn` 0.0 B/frame (ceiling 8, unchanged;
  headless there is no GL context, so the ring's shader draw is skipped). No test threshold changed.

## D153. The middle of a long forest room is not left empty: spread hanging pieces and rising stems (#664, 2026-11-27, amends D113)

- **Status:** Accepted (author, 2026-11-27: sample A of `forest-1-spider`, a vine curtain and a sprig, chosen over two sprigs;
  the limits below were proposed with the samples and taken unchanged). Built. Still frames of six of the rooms in the web build
  showed the pieces clear of the hero, monsters and traps in view (agent, 2026-11-27, some room starts moved in a served copy);
  the check on desktop and web by walking the rooms is on [#664](https://github.com/jlogicgames/edgard_in_kimeria/issues/664).
- **Problem:** the near pieces sit at the room ends (D113) with at most one curtain between them, so a long flat room looks empty in
  the middle: before this change up to 1172 foreground px with no hanging piece and 1104 px with no tall rising one
  (`forest-canopy`).
- **Decision:** a forest room 736 px wide or wider (its camera travels 96 px or more) takes occasional pieces between its ends, and
  `parallax_mock.check_middle` (`validateParallax`) holds every room, today's and later ones, to these limits, in foreground px:
  - **Hanging** (`near-canopy`, `near-fern`, `near-sprig`, `vine-curtain`, `roots-curtain`): no stretch over **320 px** without one.
  - **Open sky:** in every camera's view the hanging pieces leave at least **96 px** open: never a continuous band.
  - **Rising** (`rise-fern`, `rise-reeds`; `rise-trunk` counts too): no stretch over **480 px** without one.
  - **A longer stretch passes only where no piece fits it.** The gate itself tries every listed piece at every x of the stretch
    and fails naming the piece and x if one fits: the most central x that passes rule B, the hero's cover time, the giant leaves'
    hidden share and, for a hanging piece, the open sky. A piece fits only at a top y its table allows, **64 px** clear of a piece
    at an end of the stretch; at an end of the room's foreground it may overhang, with at least **0.3** of its width in view (D113's
    measure for an end piece). There is no list of excused rooms. `rise-trunk` counts but is never asked for: the near tier's
    trunks belong to [#635](https://github.com/jlogicgames/edgard_in_kimeria/issues/635). A hanging or rising piece at a top y its
    table does not allow fails the room and counts for nothing.
  - **A room with a falling or thrown stone takes no `near-canopy`** (D113's rule, now gated, in rooms of any width). It had
    slipped: `forest-hollow` (D151, a thrown stone) stood with one at its start, now a `near-fern`.
- **Pieces added** (`MIDDLE` in `tools/parallax_game.py`; no new art and no change to rule B, the cover time or D143): a hanging
  piece in `forest-0-ladder`, `-wall`, `-platform`, `-stone`, `forest-1-mob`, `-route`, `forest-entry`, `-glade`, `-roost` and
  `forest-hollow`, two in `forest-1-spider` and `forest-canopy`. A rising stem in the middle of `forest-1-guard` and
  `forest-hollow`; where none fits further in, one partly out of view at the room's start (`forest-1-mob`, `-route`,
  `forest-entry`, `-glade`, `-roost`, `-hollow`, `-canopy`) and one at the end of `forest-roost`. The giant leaves of that side
  stand in front of the start stems, so they add little to the eye. By a falling stone and its swaying `HangingVine` objects
  (`forest-0-platform`, `forest-canopy`) the middle piece is a fern: no leaf blobs that read as stones, no vines in front of the
  vines that answer the stone.
- **Measured:** longest stretch without a hanging piece, before to after: `forest-canopy` 1172 to 316, `forest-1-spider` 972 to
  292, `forest-1-route` 712 to 312, `forest-0-platform` 660 to 280, `forest-0-ladder` 536 to 280, `forest-roost` 494 to 136.
  Stretches over 480 px without a rising stem where none fits remain in `forest-0-ladder` (648), `forest-0-wall` (576),
  `forest-1-mob` (811), `-spider` (1032), `-route` (729), `forest-entry` (640), `-glade` (617), `-roost` (575) and `-canopy`
  (1017): at factor 1.6 a stem is carried over a wide stretch of the room, across its traps. `validateParallax`: 0 covered
  objects, hero standing hidden at 0 box x. No existing test threshold changed.
- **Review (2026-11-27):** the first build did not try pieces overhanging a room end, so seven rooms passed although a stem fitted
  there; the search, the top-y rule and the tests of the limits and of each fit condition came out of that review.
- **Tests:** `test_parallax_game.MiddleCheckTest` (the limits and one px past them, a removed hanging piece, middle stem and end
  stem fail, a stretch where nothing fits passes, a suggested piece passes the other rules and each of them can refuse it, a
  continuous band, a wrong top y and a canopy in a stone room fail, a new hanging or rising variant must join a table); every room
  of every forest map must now have a foreground, `forest-1` included, so a new room cannot stay outside the gate.

## D154. The camera eases up and down, with slack above the hero (#678, 2026-11-27, amends D24, D111)

- **Status:** Decided by the author, 2026-11-27: the camera follows the hero smoothly on the vertical axis, as it does sideways.
  The slack and the stiffness are first values, to be tuned by feel.
- **Problem:** the camera top was `position.y - 200` clamped to the room, with no slack and no limit that mattered (1400 px/s).
  A shipped room (368 px, view 360) leaves 8 px of vertical travel, and the camera stood still, then covered all 8 px in step
  with the hero while the top of his box crossed y 200 to 208, at jump or fall speed (as little as about 0.03 s). Every full
  jump from the floor (about 58 px; the threshold was 48 px up) made it jolt up and back, and the foreground layers (1.6 and
  2.2) moved about 13 and 18 px with it.
- **Decision:** `Player` keeps a vertical focus and `VerticalCameraFollow` eases the camera to it.
  - *Slack, upward only:* the focus stays while the hero's box top is 0 to `RISE_SLACK` 24 px above it and is pushed beyond
    that. Downward it has none: a hero who comes down takes it at once, so on a floor of a shipped room the camera rests at
    its authored top, 8. A jump from the floor does not scroll; the camera starts when the hero is more than 72 px above it.
  - *Ease:* a critically damped spring (`STIFFNESS` 8 per second) toward `focus - 200`, solved exactly per step, so it does
    not depend on the frame rate (D98). An 8 px move peaks at 23.5 px/s (under 0.4 px a frame at 60 Hz), is 90 % done after
    about 0.5 s and at rest after about 0.9 s, when it snaps to the target. Starting at rest it never leaves the range of the
    targets it has had, so the room clamp on the target keeps the camera in the room.
  - *Unchanged:* the sideways dead zone and its 1400 px/s chase, the room clamp, the room change cut and the respawn pan (D3).
    A pan owns the camera: the ease waits for it. A dev map reload settles both focuses where the hero was left. `Player.roomCameraTarget` (cuts, tests, load checks) has no slack and no ease.
  - *Carry reminder (D24):* it ends when the follow target starts to scroll, on either axis. The target includes the vertical
    slack, so a jump from the floor, which no longer scrolls, no longer ends it.
- **Rejected:** a symmetric vertical dead zone (after a climb and a landing the camera would rest below 8, off the frame the
  rooms, the parallax gates and the load checks assume); an ease with no slack (every jump from the floor would bob the view);
  a speed limit alone (it starts and stops abruptly, and a tall room could leave the hero behind).
- **Parallax and gates:** the camera top still lies between 0 and 8, so `check_bleed` and the steady camera of rule B hold; the
  jump apex that rule B measures at camera top 8 is now what a jump from the floor shows.
- **Parallax (added 2026-11-28, amends D108):** a layer's vertical offset is no longer snapped to whole pixels: a point sits at
  `(y - originY) - f * (camTop - originY)` on screen with the camera's true top. Snapped, a layer moved with the world and jumped
  by a whole world pixel each time the rounded top changed: the fixed sky (factor 0) wobbled up and down by 1 px and the
  foreground (1.6, 2.2) stepped, plain to see at the ease's 23 px a second. The floor camera draws exactly what it drew before;
  at another camera top a layer lies within half a pixel of its old place. `parallax_mock.py` still draws and checks cover in
  whole pixels; its bleed check, whose margins are only a fraction of a pixel wider than needed, now uses the game's exact
  offset (same margins, every shipped room passes). `ParallaxRendererTest.everyLayerGlidesWhileTheCameraMovesVertically` pins
  it; the one older pin it changes is the 0.4 layer at camera top 0, 3.2 px instead of 3.
- **Parallax sideways (added 2026-11-28 on the author's word, amends D108):** the horizontal offset is not snapped either: a point
  sits at `x - f * (camX - originX)` on screen with the camera's true left edge. Snapped, a layer moved with the world and jumped
  by a whole world pixel as the rounded camera x changed, so the fixed moon wobbled sideways by 1 px while the hero walked. A
  factor of 1 still draws exactly on the play layer. `parallax_mock.py` keeps its whole pixels and whole
  camera positions: a layer in the game is never more than half a pixel past the places the gate checks at the two whole
  camera x around it, so rule B's 16 px of clearance is at least 15.5 px in the game (the gate's margin and limits are
  unchanged; the foreground pieces sit against that margin, so a gate 2 px wider would fail 22 of 27 rooms). Pins changed: the three tests of the removed rounding (`snap`, `shift`) became
  `theHorizontalOffsetIsTheFactorTimesTheCameraFromTheOriginNotSnapped` (0.4 layer at camera 1 and 2: 0.4 and 0.8 px instead of
  0 and 1; grove at camera 10 and -10: 2.5 and -2.5 px instead of 3 and -2); `everyLayerGlidesWhileTheCameraMovesSideways` is new,
  and the moon's pin now holds at fractional cameras, within 0.001 px. Desktop run (1280x720, a scripted walk right and left in
  `forest-1-mob`, fixed 60 Hz steps, 200 frames, clouds stopped, the same 132 px camera path with both renderers): with the
  scenery of factor 0 alone, the screen patch holding the moon differed from the first frame in 125 frames snapped and in none
  unsnapped; snapped, a column of the clear colour showed at the left screen edge in 35 frames of the full scene, unsnapped in
  none; no one-pixel seam line over 120 rows in either. Not run in a browser (`buildWeb` passes).
- **Allocation:** the follow writes into one reused vector and the view height is cached (before: two `Vector2` made per frame).
- **Tests:** `VerticalCameraFollowTest` (slack, ease without overshoot, 60 against 144 Hz, the range of the targets),
  `VerticalCameraTest` (in `forest-1-escalators`: room entry, a jump from the floor does not scroll, a pan holds the ease, a
  map reload does not jump; a rise and a fall move at most 0.4 px a frame and rest at 0 and 8). `VerticalCameraRideTest` (a real
  lift ride in `forest-0-platform`, a ladder climb in `forest-1-bramble` and a fall, at 30, 60 and 144 frames a second: no
  step over the spring's peak speed, one direction, an 8 px scroll never under 0.3 s).
  `DirectionalActionsTest.aJumpFromTheFloorKeepsTheCarryingReminder`.
  `DirectionalActionsTest.carryingReminderEndsOnCameraScrollAndRearmsOnEachPickup` now holds the hero in the air for 90 frames
  after its teleport, so the camera is at rest before it measures; its assertions are unchanged.
- **Web run (2026-11-28, release build, a test ladder added to the served `forest-0` only, frames stepped by script):** a jump
  from the floor moved the picture by 0 px; climbing and falling moved it the full 8 px over many frames, at most 1 px between two
  frames. Desktop and a lift were checked in the next run.
- **Desktop and web run (2026-11-28, with the unsnapped parallax):** a lift ride in `forest-0-platform`, a climb in
  `forest-1-bramble`, a jump from the floor and a fall. Desktop (1280x720, scripted input, vsync frames): at most 0.39 px of
  camera a frame, one direction on each leg, 0 for the jump; during the lift ride the patch of screen holding the fixed moon
  changed 42 times with the snapped offset and never without it, and no frame showed a gap between layer rows. Web release (a
  served copy with the start moved to the lift or the ladder and the clouds stopped): the floor line moved at most 1 screen px
  a frame, and the moon did not change while the camera moved on the lift and in the fall. Judged by measurement and captured
  frames, not by a person playing.

## D155. The falling branch lands with chips, leaves, dust and a rustle, and no shake (#443, 2026-11-28)

- **Status:** The card and the choice of no shake approved by the author, 2026-11-28, before the code; the sound accepted by
  the author the same day, in its second version.
- **Context:** the falling branch landed silently, while its twin the falling stone got the D73 impact; principle 4 of D75, as
  measured by [D93](#d93-principle-4-measured-a-hazards-own-act-is-seen-and-heard-hit-or-miss-388-2026-11-17), asks that a
  hazard is seen and heard when it acts.
- **Decision:** on every landing, hit or miss, once: `EnvironmentFx.branchImpact` (6 dust puffs of 3 px, 6 bark chips, 5 violet
  leaves, 4 specks of debris, all on or above the floor line) and the new generated `branch_impact.wav` (unvoiced: a sinking
  rush of air and rustling leaves, seeds 7801/7802, 0.42 s, -21.0 dBFS). It is lighter than the stone's in count, size and level. **No screen shake** (the
  shake stays the mark of heavy impacts) and the hanging vines do not sway (they answer the stone, D73).
- **Rejected on audition:** the approved card's first sound, a voiced wooden thud with a twig crack (the voice read as an
  "ou"). The author asked for the rush and rustle of a real branch falling, an unvoiced effect like `grit_fall`.
- **How:** `onImpact` moved from `FallingStone` to `FallingTrap`, so both traps report their landing the same way.
- **Pools unchanged:** peaks 39 of 48 grit with the lever burst of `forest-0-wall`, 29 grit and 22 of 32 dust with a stone
  (`EnvironmentFxTest`). All three at once would overflow the grit pool by 5; no shipped room has a stone beside a branch.
- **Tests:** `FallingTrapsTest` (once, at the landing, hit and miss; the floor line; no shake), `EnvironmentFxTest`,
  `AllocationBudgetTest.branchImpactThroughTheRealLevel`, `tools/test_generate_sounds.py`.

## D156. Every blast the hero survives shakes the camera, at any distance ([#448](https://github.com/jlogicgames/edgard_in_kimeria/issues/448), 2026-11-28, amends D93, D136)

- **Status:** Decided by the author, 2026-11-28. Built and tested headless; the author checked the shake with the raised
  values in the running game and accepted it, 2026-11-28 ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).
- **Problem:** the bomb and the exploding stump and root are the biggest blasts and did not shake the screen, while the falling
  stone, a lever wall, the beetles' bursts and the boss did (audit [D93](#d93-principle-4-measured-a-hazards-own-act-is-seen-and-heard-hit-or-miss-388-2026-11-17)).
- **Decision:**
  - The stump, the root and the bomb shake **5 px for 0.35 s** (`ScreenShake.BLAST_AMPLITUDE_PX`, `BLAST_SECONDS`), the heaviest
    jolt in the game; both beetles' bursts shake **3.5 px for 0.25 s** (`BURST_AMPLITUDE_PX`, `BURST_SECONDS`). Raised by the
    author the same day: the first values (2 px for 0.2 s, the beetles 1.5 px for 0.15 s) were barely noticeable. Part of the
    reason is the room clamp: on the floor the camera sits at the bottom of a 368 px room, so only the upward half of the
    vertical wobble shows, and a room as wide as the view has no horizontal one. The clamp is unchanged.
  - **One rule for all five** (`Level.shakeAfterBlast`): a hero who survives feels it **at any distance**; a blast that kills him
    starts none, because `Level.playerDied` clears the camera effects and the death beat (D81) is that blast's feedback. "At any
    distance" removes the 160 px range of D136 for both beetles (`Beetle.SHAKE_RANGE` is gone).
  - Only through `ScreenShake`, so the Screen shake option (D62) turns it off. The stronger running shake still wins.
- **Code:** `ExplosiveTrap` now runs `onBlast` after its kill test (the "explosion" sound therefore follows "hit" on a lethal
  frame) and draws the blast frames without making a `Rectangle` each frame (`blastBox()` did).
- **Parallax:** at 2 px, eight low clumps placed at top y 292 (D143's raised ones) ended 2 px short of `check_bleed`'s margin
  and moved down to y 294 (`tools/parallax_game.py`), their `-foot` partners with them; they stay there. At 5 px the old
  margin, `SHAKE` (1 + f) at every camera top, failed 26 foot pieces for a cut that cannot happen: the shake is clamped to the
  room (`ScreenShakeTest.theRoomClampIsHonoured`), so at the floor camera it never moves the view down. **Changed gate, by the
  author's choice** (rather than lowering the pieces by up to 7 px): the margin at each camera top is
  `min(SHAKE, travel left to the room edge)` (1 + f) px (`parallax_mock.bleed_margin`). It carries nothing away: the dropped
  part asked for art where the camera never looks. No art or map changed for 5 px.
- **Tests:** `BlastShakeTest` (stump, root and bomb: full amplitude on the detonation frame for a far and a near survivor, none
  during the warning or on a lethal blast, 0.2 s, zero offset with the option off), `FlyingBeetleTest` (a far survivor, a lethal
  burst), `AllocationBudgetTest.blastShakeThroughTheRealLevel` (0.0 B/frame, ceiling 8), `BleedCheckTest` in
  `tools/test_parallax_game.py` (the clamped margin, and `SHAKE` equal to the game's largest amplitude).
  **Changed test, by the decision:** `BeetleTest.aFarHeroFeelsNoShake` is now `aFarHeroFeelsTheShakeToo` (it asserted the 160 px
  range). No tolerance changed.

## D157. The forest boss gains rocks, roots, a blow and poise (#625, amends D13, 2026-11-28)

*Amended by [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170) (2026-11-30): with the longer-warnings assist the sweep's wind-up, and so its poise window, and the counter warning are longer.*

- **Amended by
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)
  (built, [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)):** the boss's warnings
  went to rocks 0.5 s, roots 0.35 s and blow 0.45 s; the former values are now the assist.
- **Status:** Card approved by the author, 2026-11-28 (numbers, choice by place, poise, existing frames). Built. Checked by
  automated tests, by an agent's screenshots of the web build (BOSS.md, "Web run") and by the author in the running game,
  who accepted it on 2026-11-28 ([#625](https://github.com/jlogicgames/edgard_in_kimeria/issues/625)).
- **Why:** the author, 2026-11-25: the boss was very easy to win. It had one attack, walked to where the hero was, and every
  landed sword hit cancelled the sweep, so swinging was a safe trade (the wolf had the same root cause, #525).
- **Decision** (full card: [BOSS.md](BOSS.md#special-attacks-and-poise-625-d157)):
  - **Three special attacks**, each a Forest element the player knows, thrown by the boss: falling rocks (three, aimed at the
    hero one after another), five 48 px roots round the hero, and a blow in the beetle's 80x32 dome (D149) with
    yellow-green `b8bc00` particles.
  - **Deterministic choice (D7):** a special is ready every 3 s of fight; the hero's place decides (platform or beyond
    160 px: rocks; within 48 px: blow; else roots). No chance anywhere.
  - **Warnings** of their own in `TrapWarnings` (1.0, 0.7, 0.9 s; 1.5 times with the assist), each with a safe answer: keep
    moving; a gap, the outer side or a platform; distance or height.
  - **Poise:** from the sweep's crouch to the end of its strike (0.1556-0.4667 s), and through every special, a landed hit
    takes its energy but causes no recoil or counter; one such hit per attack.
  - **Fairness (D5, D59):** no special's lethal area overlaps the hero's spawn frame or the exit portal's place; a respawned
    hero meets a sleeping boss; the load fails on an arena that cannot hold the attacks. A hero standing in a protected span
    faces the axe alone, a refuge the rule costs.
- **Unchanged:** energy 12, elixir and fireball damage, the stomp bounce (D4), the orange counter, the death reset.
- **Retry-cost check:** a death replays the whole fight from the entrance. The scripted reading hero needs 28.18 s
  unempowered, 3.78 s with the elixir, 11.18 s with six fireballs (`BossFightRouteTest`). A player's mastered times are not
  recorded ([#384](https://github.com/jlogicgames/edgard_in_kimeria/issues/384)).
- **Test changes, stated plainly (no tolerance relaxed):** `BossCombatTest`'s interruption test no longer interrupts on the
  strike frame (that frame is now poised and tested in `BossSpecialsTest`) and is renamed
  `interruptionOnWindupAndCompletionFrameCancelsOldDamageAndShake`; `everyLaterNormalAttackCanBeInterrupted...` restarts the
  special cooldown between rounds so the sweep it tests still comes.
- **Gates and measures:** `AllocationBudgetTest.bossSpecialsThroughTheRealLevel` 0.0 B/frame in 3 runs (ceiling 8);
  `BossFx` pools 8 and 160 for peaks of 2 and 123; `./gradlew :core:check`.

## D158. The forest wolf answers the hero's habits and leaps on a route (#525, amends D115, D4, 2026-11-28)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** the assist (wind-up 0.5 s) no longer lets a runner escape.
- **Amended by [D165](#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28):** the stomp rule below ("committed or bayed") is replaced by "only in its recovery"; a bayed
  wolf no longer starts nothing; the glade's and the ridge's mastered routes and times are D165's.
- **Status:** Decided by the author, 2026-11-25 (the moves: deterministic answers, never a coin) and 2026-11-28 (the card approved;
  the reactions on every wolf with one new room for the route leap; the longer-warnings assist turns the reactions off; the second
  swing at a wind-up is waited out). Built ([#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525)). Card:
  [GAME_DESIGN.md, "Wolf develop card"](GAME_DESIGN.md#wolf-develop-card-built-d158-525).
- **Why:** the wolf lost to one habit. It ran under a hero in the air, and a stomp killed it in any state.
- **Stomp rule (D4's bounce, as the triggered beetle).** A stomp kills only a **committed** wolf: wind-up, lunge, bite, recovery,
  and while it bays, the small steps it takes under a perched hero included. A bayed wolf stays bayed until the hero stands on its
  floor in its reach again, it commits, or it gives up. In every other state the hero bounces off and it lives. The sword, a
  fireball, a stone and a torch kill it in any state they reach it. It never bays under a hero who is in the air.
- **Reactions, from the chase and its skid only, one per jump** (nothing new until the hero has stood on something; a bounce counts):
  - **Landing read:** an airborne hero, feet more than 24 px above its floor, outside the pounce box: 0.25 s braking with its head
    raised and marks on the floor where he will land at that speed; then it runs until its muzzle is 36 px short of the spot (inside
    its range) and waits; a full wind-up follows if he comes into the lunge box.
  - **Jump bite:** an airborne hero whose body is in the box 48 px either side of its centre, 24 to 64 px up: 0.25 s crouch with
    glints along the arc, then a 0.2 s leap, jaws lethal, to where his body will be (at most 64 px up), a bite hit or miss (D93),
    and the 0.5 s recovery counted from its landing. Stopping or turning back in the air escapes it.
- **Reactions to a swing at its wind-up** (a swing begun in the wind-up, facing it, the blade not already on it), taking turns until it
  gives up: the 1st, 3rd, ... a 0.1 s coil and a 40 px hop back along its floor, then a **1.4 s** recovery; the 2nd, 4th, ...
  it holds its crouch until the blade is down and winds up in full again. A hop with no clear floor behind it is not made, and the
  blade meets the lunge. The card proposed a 0.8 s recovery; a test showed a hero 30 to 71 px from the muzzle cannot end his 0.7 s
  swing and step in within it, so it became 1.4 s (`WolfDevelopTest.theNextSwingInItsRecoveryKillsIt`).
- **Route leap:** a wolf authored as a Tiled polyline walks its floor legs (two points each, left to right or right to left) and
  leaps each link, a step of at most 16 px or a gap of at most 48 px, after a 0.3 s coil, on a fixed 0.3 s arc. Harmless; it never
  strikes across a link. It follows the leg the hero last stood by. `Wolf.routeProblem` checks every leg like a range wolf's and
  that no solid hangs over a link. A step's face is as high as its eyes, so it does not see over a step it stands below.
- **Assist:** the longer-warnings assist turns the landing read, the jump bite, the jump back and the held lunge **off** (its
  wind-up stays 0.75 s). The stomp rule and the route leap stay; the leap's coil is movement and is not scaled.
- **D115 amended:** "a jump always works" holds for the lunge only (nothing new starts during a wind-up or a lunge). A jump over a
  chasing wolf is answered by the jump bite or the read. "Every weapon kills it in any state" now excludes the stomp.
- **Room:** the route is first met in `forest-ridge`, forest-2's seventh room, with the first meeting on a high ledge
  ([ROOM_CARDS.md](ROOM_CARDS.md#forest-ridge)). The reactions are not introduced one per room: they are every wolf's behaviour
  (the author's call, an exception to "one new ability per room" in [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525)); `forest-glade` keeps its pocket and its mastered route.
- **Measured:** `forest-glade`: a hop down in front of the wolf is bitten at 4.62 s (was 4.27 s); a hero who hurries over the branch
  no longer stomps the sprinting wolf and is bitten at 5.92 s. `forest-ridge`: the watched route 12.55 s from every start moment;
  the same take-offs without the wait still get past the wolf from 105 of 121 start moments in at most 7.8 s. Allocation 0.1 B/frame
  for the reactions and the leaps (`AllocationBudgetTest.wolfDevelopThroughTheRealLevel`, `wolfLeapsThroughTheRealLevel`; ceiling 8).
- **Tests changed, not weakened:** in `WolfTest` the stomp case now kills a recovering wolf, and the jump-under and live-swing cases
  run with the assist; in `ForestGladeTest` the swing case split in two and the hurried stomp is now a death. The room-index tests
  moved with the new room.
- **Evidence limit:** scripted heroes. The author's verdict by play, on the wolf as D165 changed it, is recorded in
  [D165](#d165-the-wolf-is-not-stomped-for-free-a-stomp-only-in-its-recovery-and-a-bite-off-the-perch-525-amends-d158-d115-2026-11-28).

## D159. The menu frame budget takes the median of three windows (#464, 2026-11-28)

- **Status:** Superseded by [D161](#d161-the-allocation-probe-interns-the-test-classs-string-literals-first-464-2026-11-28-replaces-d159),
  2026-11-28: `menuFrame` measures one window per screen again, and the source of the allocation is identified there.
- **Failure:** `AllocationBudgetTest.menuFrame` failed intermittently on GraalVM CE 25.0.2: the About rules page read 15.5 to
  17.6 B/frame against its ceiling of 8 (2026-11-28: 2 of 10 isolated runs, 2 of 6 class runs, 0.0 in the others).
- **Not the game:** `-Xint` measured 0.0 B/frame on every screen (2 runs). A JFR recording with `-XX:-UseTLAB` of a failing run
  (16.0 B/frame) showed one burst under 1 ms in the measured loop, 476 objects, 19,224 B (238 Strings and their byte arrays), all
  attributed to the compiled frame lambda at the line that only does integer arithmetic (`bci -1`). The same effect was seen in
  `fallingPlatformsGiveWayThroughTheRealLevel`. What in the JVM allocates it was not identified.
- **Change:** each menu screen is measured in three consecutive windows (300 warm-up, 1200 measured frames each) and the median
  is held to the same ceiling of 8. A per-frame allocation shows in all three windows. The ceiling is not raised.

## D160. One frame of play advances 0.05 s at most, for the whole world (2026-11-28)

- **Bug:** neither backend limits frame time (desktop: the `nanoTime` gap; web: the `currentTimeMillis` gap, and
  `requestAnimationFrame` stops in a hidden tab), and the game does not pause on a stall. `Player.update` limited its own step to
  0.05 s while the world took the whole gap.
- **Measured** (headless, `forest-0` lifts, one long `Level.update`): a rising lift left its rider from a 0.4 s frame, a
  horizontal one from 0.5 s. A 30 s frame carried a lift about 1,500 px off its track, and it needs about as long to return.
- **Decision:** `KimeriaGame.updatePlay` limits the frame time to 0.05 s before anything in play advances. Below 20 fps all of
  play now runs in slow motion together; before, only the hero (and the boss, projectiles and flights) did. At 20 fps and above
  nothing changes (D98).
- **Gate:** `KimeriaGameLongFrameTest`.

## D161. The allocation probe interns the test class's string literals first (#464, 2026-11-28, replaces D159)

- **Cause of the D159 bursts:** when HotSpot queues an optimizing compile (C2 or Graal) of a method, the thread that asked for it
  first creates the String objects that the method's class still lacks for its literals. The menu frame lambda lives in
  `AllocationBudgetTest`; when its compile was queued inside a measured window, the test thread paid for the class's remaining
  literals once. Load only moved that moment into or out of a window.
- **Evidence:** on the code before D159, with 14 busy processes and one fresh JVM per run, 12 of 20 runs failed on GraalVM CE
  25.0.2 (any menu screen, 17.7 to 18.3 B/frame), and Temurin 25.0.3 failed too. A JVMTI allocation agent caught one such window:
  265 Strings and 265 byte arrays, 21,232 B (the whole measured excess), all literals of the test class, allocated at bytecode 0
  of the frame lambda. With `-XX:TieredStopAtLevel=1` (no optimizing compiler) 40 of 40 loaded runs passed.
- **Change:** `AllocationProbe` interns the string literals of the frame's nest host before the warm-up (`StringLiterals`); an
  interned literal is found by the JVM, not created. This covers every probe user. `menuFrame` goes back to one window per screen;
  the ceiling stays 8 B/frame. With the change, 150 loaded runs and 100 runs ten at a time passed.
- **Limit:** a game class whose compile is queued inside a window still creates its own literals once. The largest, `Level`, has
  about 8.5 KB of them (7 B/frame over 1200 frames); `KimeriaGame`, the menu frame's class, has 1.3 KB.

## D162. A tree with a big crown on every forest screen (#635, 2026-11-28)

- **Status:** Accepted (author, 2026-11-28: crowns in round 3, the placement and its gaps). Built, then checked in the running
  game by the author on desktop and web (2026-11-28, [#635](https://github.com/jlogicgames/edgard_in_kimeria/issues/635)).
- **Context:** the tier nearest the hero was thin: one tree every 1,500 to 4,000 px, two crowns in the whole forest, one 96×40
  crown sprite hung so high that the camera hid its top rows. The author on round 1: the crowns were too small and too high, "trees
  are not like that"; on round 2: the clumps did not read, "add volume". References for proportion and shape only (nothing traced):
  the tree study of Slynyrd's Pixelblog 15 (a crown about half the tree, a few big clumps lit on top and shadowed under them, limbs
  forking inside it), and the simple clusters of hernandack's side-view tree set (OpenGameArt).
- **Decision:**
  - **Three big crowns** replace #421's `crown`: `crown-droop` 208×160 (weeping), `crown-broad` 224×128 (broad dome),
    `crown-round` 160×144 (tall round), each also mirrored, their leaves down to y 119 to 156; and a second trunk, `trunk-knot`.
    The crown's object is its frame, at y 0, centred on its trunk (crown x = trunk x + 8 - width / 2). Each clump is lit from
    above and shadowed under, and the crown is lit from the top as a whole: new keys `2e4030`, `35492f` and `141f14` on D120's
    leaf green. Card: [ART_DIRECTION.md](ART_DIRECTION.md), "Trees and crowns".
  - **About one tree per 500 to 650 px** in forest-0, forest-1 and forest-2: 26 crowns over 29 trunks, every new trunk crowned.
    A crown keeps every opaque pixel 12 px from gameplay (objects, their travel and fall columns), off solid blocks and play tiles,
    inside its room, and within the decor limits at every camera. Snags stay crownless.
  - **Accepted gaps (author):** no tree in `forest-1-escalators`, `-climb`, `-route` and `forest-boss`; three
    kept trunks crownless (the climbing tree's two, the hive's); crown edges over the moon at some cameras.
  - **Big masses, not rows (author, round 4, after the running game):** one small clump in even rows read as roof tiles and the
    three crowns alike. Each crown is now 9 to 12 leaf masses of different sizes and shapes with shadow gaps between them, lit on
    top and shaded away from the moon, each kind with its own build, a contour round it and a dark seam inside its left edge.
    The silhouettes are unchanged, so the placement holds; forest-2's broad crown at 976 lost its mirror so its seam faces the
    round crown it overlaps, and the two read as two trees.
  - **Both styles stay (author, 2026-11-28, after comparing them in the game: "I like both"):** the round-3 fine-clump drawing
    returns as `crown-droop-fine`, `crown-broad-fine` and `crown-round-fine`, the art of the playtest build, with the same frames,
    silhouettes and limbs as the big-mass kinds. 12 of the 26 crowns take the fine style, the big-mass and fine trees alternate
    along each map, and in forest-walls the fine round crown stands behind the big-mass broad one (still unmirrored). No tree
    moved. The wind lights both styles' leaf keys `m`, `l`, `n` (D163, limits unchanged).
  - **The contrast gate measures a mirrored decor as drawn** (`Decor:<kind>-mirror`); before, it measured the authored frame.
    This only tightens the gate.
- **Changed while building (re-verified on `main` 48769ea6):** no opaque crown pixel may lie over a solid block or a play tile,
  since the crowns are drawn after the play tiles. So `forest-0-platform` lost its tree (every fitting crown covered the ceiling
  block at x 2448 to 2528), `forest-1` 2992 moved to 3000 and `forest-2` 3752 to 3768 (off the room's edge wall), and
  `forest-2` 144 and 1424 took the round and broad crowns, which end above the floating block beside them.
- **Re-verified on `main` 43ddf27a** (vertical camera D154, slopes, wolf leap routes, boss): every placement still clears
  gameplay, solids and tiles. `forest-entry`'s tree moved from x 144 to 136: the new ground there brought its trunk's body to
  0.077, under the 0.08 floor (0.082 at 136). The new `forest-ridge` (#689) has one tree at 6168 (broad crown); its other
  trunk spots lie in the wolf's run and leap over its perches (rel 336 to 592) or behind the moon at every camera (rel 659
  to 709: trunk outline 0.236 to 0.240 and body 0.253 to 0.265, crowns body 0.243 to 0.286; limit 0.20). When the camera rises (top 0 to 8) a crown shows up to 8 more
  rows of leaves; its top edge is the room's top, so nothing is cut.
- **Measured:** `check_contrast.py`, 2026-11-28, outline / body at worst, limits 0.20 / 0.08 to 0.20: `crown-droop` 0.153 / 0.199 (mirrored 0.104 / 0.173), `crown-broad` 0.105 / 0.168, `crown-round` 0.194 / 0.197 (0.158 / 0.195); fine style: `crown-droop-fine` 0.077 / 0.161, `crown-broad-fine` 0.147 / 0.194 (0.138 / 0.182), `crown-round-fine` 0.193 / 0.182 (0.136 / 0.178), `trunk` 0.156 / 0.180, `trunk-knot` 0.184 / 0.179; every trunk kind 0.026 from the terrain colours (minimum 0.02); the crowns' tightest spots are where an edge crosses the moon (forest-1 7320, forest-2 4888). No threshold changed.
- **Tests and gates:** `DecorTest.everyShippedCrownHangsOverATrunkAndNoLeafCoversAGameplayObject` (opaque pixels, mirroring
  included), `DecorTest.theTreesAndBushesAreSolidWithNoTranslucentPixelAndNoHole`, `TreeClimbTest`, `SpriteSheetContractsTest`,
  `test_forest_trap_sprites.py`, `test_check_tiled_links.py`, `test_check_contrast.py` (mirrored decor), `check_tiled_links.py`,
  `check_contrast.py`, `validateParallax`. The wind's glints light the leaf pixels of the crowns' typed `leaves` boxes (D163).

## D163. Wind is shown as gust waves of light through the leaves; one shared wind model (#593, 2026-11-28)

- **Status:** Accepted (author: no sway, 2026-11-25; the card, 2026-11-27; "strengthen now", 2026-11-28, after seeing the game).
  Built, then checked in the running game by the author on desktop and web (2026-11-28,
  [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)).
- **Context:** nothing in the forest showed wind. The author ruled out sway, sprite distortion, animated crown frames and glints at
  random spots: random flicker reads as sparkle, not wind. Wind is the Steppe's leading mechanic (D17, #108, #109, #400).
- **Decision:**
  - **Gust waves.** A soft band crosses the room left to right; leaves it passes lighten and fade behind it, with calm between.
    No tree, bush or sprite moves. Particles only (`KIND_GLINT`), normal blending. The card is
    [ART_DIRECTION.md](ART_DIRECTION.md#wind-in-the-crowns-d163-593).
  - **All three depths** carry the wave: the decor crowns, the mid clusters and the grove spruces, each later and bluer.
    Colours: leaf green with rare warm flecks near; blue-teal and grey-blue deeper, no fleck on the grove.
  - **Deeper is not weaker (author, 2026-11-28).** The mid and grove glints stand out from their own leaves about as much as the
    crowns' do (OKLab distance mid 0.109 to 0.178, grove 0.108 to 0.138, crown 0.109 to 0.158), because those layers are near
    black. This replaces the "weaker" part of the first card and of #593's "Deeper layers take a weaker, bluer shift (D120)".
  - **The calm is guaranteed:** the sweep ends 0.1 s after the slowest band has left the room, and a spot found too late to
    finish within it stays dark, at any frame length.
  - **Replaces the issue's proposal** of a 40 to 80 px/s front and a live cap of 6 to 8: the front runs at **180 px/s** with a
    period of 8 to 12 s (inside the approved 6 to 12 s), which keeps a real calm; the caps are below.
  - **No loose-leaf drop** from a gust, and no sound.
  - **One model.** `world.Wind` holds the direction, the gust cycle and each front's position, width and envelope; it is
    deterministic from (room, time), moves only with the world's update and allocates nothing. The forest reads it for looks only.
    The Steppe gives it its own profile and reads the same front for forces, shelter and streaks, so the cue the player reads and
    the force the player feels come from one source.
  - **Spots are typed and baked,** not read from pixels at load: colour cannot separate leaves from trunks and undergrowth, so each
    grid types `leaves` boxes and `tools/wind_spots.py` writes the patches; no second PNG decode, the same on desktop, web and tests.
  - **Crown leaf keys** `m`, `l` and `n` only. D162's lit tops `p` and `o` would hide the glint (0.07 and 0.04 from it); the
    contour and the shades `d` and `q` are too far under the fleck (0.17 to 0.23).
  - **Overlapping crowns:** the patches of the crown drawn first that reach under the later crown's frame are dropped, so no glint
    stands on another crown's shade (one pair today, in `forest-walls`: 39 patches of the fine round crown behind the broad one).
- **Strengthened (2026-11-28).** The first build drew each glint as a square of 1 or 2 px. In the web build 1 to 4 crown glints
  were alive at once, the mid and grove ones could hardly be seen, and a still view showed 1 to 4 s of a gust. Old value to new:

  | | First build | Now |
  | --- | --- | --- |
  | One glint | 2x2 or 1x1 px | a ragged patch of leaf pixels: crown 27 to 38, mid 29 to 47, grove 9 to 24 px |
  | Spots | 12 per 96 px of crown width, 6 per mid cluster, 4 per spruce | one per 150 crown leaf px, up to 7 per mid cluster and per spruce |
  | Share that lights | 0.30 + 0.20 s | 0.45 + 0.30 s |
  | Peak alpha | s | 0.5 + 0.5 s |
  | Live caps (crown / mid / grove) | 8 / 5 / 3 | 64 / 24 / 16 (most seen alive 42 / 13 / 7) |
  | Fleck | one 2x2 or 1x1 glint | the whole patch, still one glint in 8 |
  | Mid leaf and fleck colour | `082c30`, `133228` | `0a343a`, `1a3626` |
  | Grove colour | `1c343f` | `213d49` |
  | Mid leaf keys | `5` to `9` | `4` to `9` (L 0.137 added, so a dithered cluster takes a solid patch) |
  | Colour limit, mid | 0.16 | **0.18** (measured 0.109 to 0.178) |
  | Colour limit, grove | 0.12 | **0.14** (measured 0.108 to 0.138) |
  | Colour limit, crown | 0.17 | 0.17 (unchanged, measured 0.109 to 0.158) |

  Why the two limits rose: patch size and count came first; the crowns needed nothing more, but with larger patches the mid and
  grove ones were still hardly visible on their near-black art (largest channel difference 27 of 255 against the crowns' 49; now
  36 for a grove-only room). Both limits stay far under the active floor of 0.28 (D76). A spot now also lights only within the
  room, so no glint comes on a gust's first frame from beyond the edge or lives into the calm.
- **Why:** a moving front of lit leaves is read as wind through a canopy without moving any art, so nothing competes with the trap
  motion cues.
- **Measured (2026-11-28, on D162's trees):** at the first, middle and last camera of every room each gust lights at least 11 crown
  or mid glints, except in `forest-1-escalators` and `-climb` (no tree), where the grove lights at least 10. No full pool skips a
  glint (ten seeds, three cameras). The skip ceiling is tightened from 16 %, set when the first build skipped 13.7 %, to 2 %.
  Every crown patch pixel of the shipped rooms shows a leaf of a crown on screen (1,967 patches over the six crown kinds of D162,
  mirrored ones included) and every mid and grove patch pixel (43,506) a leaf of its layer. Allocation of a windy room's wind,
  glints and parallax back pass over whole gusts: 0.0 B/frame (ceiling 8). In the web build, captured before the fine crowns
  returned, the changed area at a gust's peak went from 24 to 860 px of 640x360 in `forest-walls`, 27 to 1,106 in
  `forest-1-spider` and 3 to 80 in `forest-1-escalators`; lit time per gust 2.8 to 3.9 s with crowns, 0.8 to 1.7 s without.
- **Tests and gates:** `WindTest`, `CrownGlintFxTest`, `WindRoomsTest`, `KimeriaParticleSystemTest`,
  `AllocationBudgetTest.windGustsAndCrownGlintsOverWholeGusts`, `tools/wind_spots.py --check` (`validateWindSpots`,
  `test_wind_spots.py`).

## D164. Leaving the game pauses a running level (2026-11-28)

- **Status:** Accepted by the author, 2026-11-28.
- **Failure** (measured on origin/main 21888d74): the game did not override `ApplicationListener.pause()`. A minimized desktop
  window kept playing at 60 fps, and a level still loading started there; a hidden browser tab stopped the frames and play went
  on the moment the player came back; a browser window that only lost focus played on.
- **Leaving** is a hidden browser tab, a minimized window, or a window that loses focus while still visible. The desktop launcher
  sets `setPauseWhenLostFocus`; the web launcher listens for `blur` (the backend reports only a hidden page). Debug runs
  (`./gradlew run`, `runDev`, the web debug launcher) do not pause on focus loss, so code can be edited beside the game; they
  still pause when minimized or hidden.
- **A running level** (a death, a room change, the checkpoint and the boss victory walk included) opens the pause menu with
  **Resume** selected, whatever row an earlier pause left. A level that becomes ready while the player is away starts paused,
  and so does one a background gamepad press would start from a dialogue.
- **Every other screen is unchanged:** the healer, the intro and the ending already wait for a press; menus and an open pause
  menu stay as they are.
- **Coming back** never starts play: the player chooses Resume. The pause menu takes no input while the player is away, and the
  first frame back acts on nothing in the pause menu, the healer dialogue or a story page, so the click that focuses the window
  cannot choose Restart Level or turn a page. A cursor resting on a button takes the selection only after it moves. Jump, sword
  and ranged need a new press; held movement works, as after an Esc pause (D12).
- **Never a toggle:** the backends report one departure more than once and also call `pause()` on exit, so
  `KimeriaGame.pause()` is separate from `togglePause()` (the earlier override that toggled replaced the main menu with an empty
  level, [#38](https://github.com/jlogicgames/edgard_in_kimeria/issues/38)).
- **Pinned by** `KimeriaGamePauseOnLeaveTest`: every `UiState`, so a new one fails it until it is given a rule.
- **Checked in the running game** (2026-11-28): a windowed desktop probe with the focus-loss setting on (minimize, another
  application taking focus, a level loading while minimized) and the web release in Chrome (hidden tab, a second window taking
  focus, the click that returns on Restart Level). Each ended on the pause menu with Resume selected.
- **Evidence limit:** macOS fullscreen, a phone browser and a physical gamepad were not run.

## D165. The wolf is not stomped for free: a stomp only in its recovery, and a bite off the perch (#525, amends D158, D115, 2026-11-28)

- **Amended by [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169) (2026-11-30):** with the assist, leaving the `forest-ridge` ledge is no longer always safe.
- **Status:** Decided by the author, 2026-11-28, after playing D158: "platforms in wolf rooms are placed so that the player almost
  always, just walking forward, kills the wolf with a jump from above, without noticing the wolf is dangerous at all." Built
  ([#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525)) and played by the author (below). Card:
  [GAME_DESIGN.md, "Wolf develop card"](GAME_DESIGN.md#wolf-develop-card-built-d158-525).
- **Verdict (author, 2026-11-28, playing `forest-ridge` and `forest-glade` in the web build):** the wolf is much better, fair and
  audible; **keep it as it is**. Long waits on the ridge ledge being mostly safe is **accepted**. Noted, with no change asked:
  beating it with a jump is still not hard. The same play found bare soil with no grass under `forest-glade`'s exit (x 4400-4464,
  floor line y 304): fixed in the map. The build played predates the rule below that it never rests off its floor, so that rule
  was not part of the verdict. On desktop it was checked only by the agent's scripted harness, not by the author.
- **Second decision (author, 2026-11-28), on the first build:** **accepted** the three things it added beyond the request: the
  ridge ledge moved, every jump bite faces the hero's side, and a bounce off a gathering wolf re-locks the spot and holds the coil
  until the leap arrives with him. **Rework `forest-ridge`**: the goal was not met there (a walk forward pausing 0 to 4 s on the
  ledge got out alive in 39 of 41 runs, one without a pause in 93 of 121 start moments), because the wolf came under the ledge only
  about 5 s after the hero landed, its 64 px legs cut its lunge and blocked its leaps, and about 1.1 s after the bay it lost the
  hearing of him and walked off. The target: without the assist most walk-forward runs of both sweeps end bitten, and the mastered
  route passes from every start moment with and without it.
- **Why:** a bayed wolf walked to right under the perch, started nothing, and a stomp on it was lethal, so "pause on the perch,
  walk on" killed it free, and both rooms' mastered routes were exactly that. A walk forward with no pause stomped it in its
  wind-up.
- **Stomp rule.** A stomp kills **only while it recovers**: after a bite (lunge or jump bite) or after its jump back, so after the
  player dodged or baited it. In every other state, bay and wind-up included, the hero bounces off and it lives. The sword, a
  fireball, a stone and a torch still kill it in any state they reach it.
- **The bay stands back.** Under a perch (a hero standing with his feet 24 px or more above its floor) it takes its place with its
  muzzle **40 px** from his near edge, facing him, on the side it is already on (the other side only when that one alone has the
  room), and keeps it, stepping at up to 120 px/s, inside its range. Where its range is shorter than that, it stands at the range
  end. Steps do not count toward the 1.5 s give-up, except a step that gets it nowhere against a solid: that counts as holding
  still, so a stand point it cannot reach does not keep it bayed forever (`WolfDevelopTest.aBayedWolfWhoseStandPlaceIsBehindASolidStillGivesUp`,
  `wolf-bay-block.tmx`). A hero out of reach on its own floor it bays at as before.
- **The bite off the perch.** A bayed wolf watches the height he stood at. Once his feet come **2 px or more below it** while he is
  in the air or falling (a drop, a walk off, a jump off), it gathers for the jump bite's tell (0.25 s, `coil`, glints along the arc,
  `wolf_pounce`) and leaps (0.2 s, jaws lethal) to where his body will be, then recovers 0.5 s from its landing. A hero who stands
  on the perch, or jumps on it and lands back on it, never gets below it and is never bitten by it. **Safe answer:** a hero still
  moving as it gathers stops or steers back in the air (the spot is locked ahead of him). One who has already let go is the spot, so
  stopping does not save him: he jumps, or moves on out from under it (measured at the ridge ledge's back end, below).
  **Counter:** its recovery, by the sword or a stomp. A leap whose arc meets a solid, leaves its floor or leaves its range plus
  160 px is not made (D158's rule).
- **The jaws toward him.** The jump bite (both) faces the side the hero is on when it gathers, not the side of the locked spot: for
  a spot behind it, it springs back still facing him; where that arc is blocked it is not made. A hero who **bounces off it while it
  gathers** no longer leaves the leap to pass under him: it stays gathered, locks the spot where the bounce brings his feet back
  to its floor, and leaps so that its jaws arrive as he does (the tell is then longer, the glints on the new arc; stopping or
  turning back still escapes). It faces him there too: the re-locked leap takes the side he is on at the bounce. D115 stands: the
  jaws kill, the body never does.
- **A refuge stays a refuge.** A hero standing 24 px or more above its floor is never jump-bitten, also by a leap gathered while
  he was in the air (down from a higher perch on to a lower one, or up on to one): its jaws do him no harm once he stands there. A
  bite that met him in the air still lands on the next frame. The leap itself is made, so its recovery stays the counter.
- **It never rests off its floor.** Seen in the running game: a jump bite whose arc ended above the one-way ledge landed the wolf
  on it, where it recovered, wound up and lunged at the hero standing there, harmlessly, again and again, its rear over the ledge's
  end. The cause was the ordinary fall after a leap: a one-way platform catches whatever falls on to it. D158 as merged has it too,
  and there the bite is lethal: of 1815 scripted runs per room on that build, `forest-glade` ended with the wolf resting on the
  branch in 392, and it bit the hero standing on the branch in 247 (none in `forest-ridge`, whose ledge was 48 px up). Now,
  above the floor line of its leg, nothing catches the wolf or its body: it passes through and lands on that floor (with the floor
  gone it falls on as before). Killed in a route leap, the body comes down on the higher of the link's floors when some of it is
  over that one and still above it, else on the lower. `WolfFloorTest` holds both rooms to it after jump bites off and on to the
  perches, after kills in a jump bite and in both leaps down the ridge; all three of its tests fail without the change. The pinned
  counts and times did not change.
- **It falls in the leap's shape** (author, 2026-11-29, on frames of the running game). After the bite it showed the recovery's
  standing `shake` frame for about 0.3 s in the air above the perch, standing on nothing. Until it lands it now keeps `leap`; the
  `shake` frame, its head turned away, comes with the landing. The rules did not change: it is recovering from the bite on, so a
  stomp or the sword kills it in the fall too. `check_contrast.py` no longer measures `shake` off the floor, where it is not drawn
  any more; the same places are measured with `leap`. Pinned by `WolfFloorTest`.
- **A bay does not lose a perch.** While it bays a hero on a perch, the 1.5 s senses clock does not run (he may be out of its
  sight and hearing there). The 1.5 s of holding still at the bay still ends it, so D26 holds.
- **The side is chosen at each notice.** The side of him it stands back on is forgotten when it notices or gives up.
- **Assist:** the longer-warnings assist turns the bite off the perch off, with the other D158 reactions. The stand-off and the
  stomp rule stay.
- **Rooms.** The perches stay as safe places to watch from. The way past is: come down, dodge, then finish it (the sword, or a
  stomp in its recovery) or leave. `forest-ridge` was reworked (its geometry only; the room's x range, exit and elements stay):

  | Object | D158 | Now |
  | --- | --- | --- |
  | one-way ledge | x 6224-6288, y 256 | x 6144-6208, y 272 (32 px up: the wolf sees him on it) |
  | floor leg | x 6288-6352 | x 6288-6384 |
  | mounds | x 6352-6416 and 6448-6512 | x 6384-6448 and 6480-6528 (trench 32 px, as before) |
  | wolf | starts on the floor leg facing right | starts on the right mound facing left (the polyline drawn from the right) |
  | entrance | x 5984 | x 5968 |
  | thorn root, tuft, second root | x 6096, 6576, 6696 | x 6064, 6600, 6720 |

  So the wolf comes down its route toward a hero who walks in, notices him as he reaches the ledge, and the 176 px of flat floor
  between the ledge and the first mound, with none of the room's jumps on it, is where its lunge and its leap reach him. The
  positions were found by a headless search over the ledge, the mounds, the route and the thorns, scored by the walk-forward runs;
  moving the scripted walker's take-offs by 4 to 8 px or narrowing its mound jump windows changed a count by at most 2.
- **The walker.** Its jump windows at the mounds now reach past each face, so a walker who has walked up to a face jumps it; one
  who stood against it was bitten there by an artefact of the script. Every run through `WolfRoomRuns.run` (both rooms' mastered
  route over its start moments and their walk-forward sweeps) now fails when the walker holds a direction, neither jumps nor
  swings, and does not move.
- **Measured (scripted heroes).** Mastered routes, no ammunition: `forest-glade` 9.33 s (9.03 s with the assist; was 8.85),
  `forest-ridge` 10.68 s (10.12 s; was 12.55), 8.88 to 14.65 s over the start moments. Both pass from every start moment over
  12 s, with and without the assist. Retry cost: glade 8.63 s at most on the mastered pace (the second thorn root), ridge 10.22 s
  for a route started at once (the second root) and under 15 s on every start moment. A careless hero who only walks forward,
  without the assist (bitten / out alive; "stomped" before is a free kill):

  | Room and walk | D158: bitten | D158: stomped it | D158: out, wolf alive | Now: bitten | Now: out, wolf alive |
  | --- | --- | --- | --- | --- | --- |
  | glade, 0 to 4 s pause on the branch (41) | 9 | 17 | 15 | 22 | 19 |
  | glade, no pause, start moments over 12 s (121) | 62 | 41 | 18 | 76 | 45 |
  | glade, walks on 0 to 0.9 s after the bay (610) | 0 | 610 | 0 | 610 | 0 |
  | ridge, 0 to 4 s pause on the ledge (41) | 5 | 2 | 34 | 29 | 12 |
  | ridge, no pause, start moments over 12 s (121) | 16 | 23 | 82 | 83 | 38 |
  | ridge, walks on 0 to 0.9 s after the bay (610) | 0 | 419 | 191 | 585 | 25 |

  With the longer-warnings assist, `forest-ridge`: 7 of 41 and 19 of 121 bitten, none of the 610 after the bay. No walk stomps it
  outside its recovery. The first build of this entry (only the ledge moved) gave the ridge 2 of 41, 28 of 121 and 430 of 610.
- **Longer waits.** The waits swept in 0.1 s steps up to a cap of **8 s** (480 frames; the pins above stop at 4 s), scripted
  heroes, bitten / out alive; none kills the wolf outside its recovery (`ForestGladeTest`, `ForestRidgeTest`). "Back end" is the
  ridge ledge's left end, away from the way on: after the wait he walks off it, lands, and goes forward under the ledge.

  | Walk | No assist, 0 to 4 s (41) | No assist, 4.1 to 8 s (40) | Assist, 0 to 4 s (41) | Assist, 4.1 to 8 s (40) |
  | --- | --- | --- | --- | --- |
  | glade, pause on the branch | 22 / 19 | 23 / 17 | 7 / 34 | 13 / 27 |
  | ridge, pause on the ledge | 29 / 12 | 2 / 38 | 7 / 34 | 0 / 40 |
  | ridge, wait on the ledge, back end, forward at once | 25 / 16 | 11 / 29 | 12 / 29 | 8 / 32 |
  | ridge, back end at once, wait on the floor | 17 / 24 | 11 / 29 | 12 / 29 | 8 / 32 |
  | ridge, back end as it bays, wait on the floor | 41 / 0 | 40 / 0 | 0 / 41 | 20 / 20 |

  **Long waits on the ridge ledge are mostly safe:** of the 40 pauses of 4.1 to 8 s, 38 get out without the assist and all 40 with
  it, so over the whole 0 to 8 s only 31 of 81 pauses are bitten (7 of 81 with the assist). Leaving by the back end after a long
  wait is mostly safe too, except as the wolf bays: without the assist its leap then takes a hero who lets go as he clears the
  ledge and stays there, in all 81 runs. The glade does not become safe with a longer wait without the assist (23 of the 40
  longer pauses bitten); with it the glade is mostly safe at either length (20 of 81 bitten). The target above was set on pauses of
  0 to 4 s and on start moments; the author accepted that longer waits are this safe (the verdict above).
- **The back end's answers** (probed headless over 45 leaps, as it bays and from ledge waits of 0 to 8 s; each answer begun 0,
  0.05, 0.1, 0.15, 0.2 and 0.25 s after it gathers). It gathers with the hero just off the ledge (body x 6133-6144, feet y 277 to
  294, falling) and the wolf at its range end (body x 6288-6322), whole on screen (view x 5952-6592). A hero who let go as he
  cleared the ledge is the locked spot: staying is bitten in all 45. **Walking on away from the wolf** and **jumping** (in place or
  either way) escape all 45 at every delay; walking on from the first frame carries him on to the first thorn root's column by the
  time the leap lands. Steering back toward the ledge works only at once (42 of 45 at 0 s and 41 at 0.05 s, by getting back on to
  it; from 0.1 s none). A hero who holds the direction through the whole fall is not leapt at: the spot would lie past its range plus 160 px. With
  the assist it never gathers. Staying, walking on, jumping and the two positions are pinned for 18 of these leaps (as it bays,
  and ledge waits in 0.1 s steps):
  `ForestRidgeTest.offTheBackEndWalkingOnOrJumpingEscapesTheBaysBiteAndStayingDoesNot`.
- **Where a walk forward is still safe** (about 3 to 5 runs in 10 of the two sweeps the target names; kept by the verdict
  above): in the glade a hero who leaves the branch before it has
  bayed often passes its lunge, which goes the way it faced at the commit, and one who waits past the 1.5 s give-up walks past a
  wolf that ignores him until he has been out of its sight (D115). In the ridge: a pause on the ledge of 2.8 to 4 s mostly outlasts
  the bay, and he follows it while its back is turned, passes it as it notices him again and the mound jumps carry him over it; and
  from start moments of about 4.1 to 7.8 s it is patrolling away up its mounds as he comes down, so he meets it late and gets by
  on the same jumps.
- **Tests changed:** the stomp cases of `WolfDevelopTest` (a stomp now kills only in recovery; the bayed and committed cases
  became no-kill cases), its bounce-off-the-jump-bite case (he is now met if he goes on), both rooms' routes and times
  (`ForestGladeTest`, `ForestRidgeTest`, `RoomReplayTest`, `FirstMeetingPocketTest`; the ridge pocket moved with the ledge to
  x 6184, y 272). For the ridge rework: `ForestRidgeTest`'s counts, times, retry figures (the second root, was the tuft's and the
  root's), leaps seen (now down from the right mound) and mound, the entrance in `RoomTest` and the collection return (7.95 s, was
  7.78); its walk without a pause and its walk after the bay now also assert the assist's counts. One bound is looser: the
  longest careless walk-through of the ridge is now held to 8 s, was 7.85 s (measured 7.95 s: the entrance is 16 px further from
  the exit, and the moved thorns shift the jump timings; the figure is the two changes together). No allocation ceiling was raised. New: the bay, its bite and its safe answers, the refuge below a higher perch (`wolf-steps.tmx`), the bay that keeps a
  perch it cannot sense, the side chosen afresh, jumping while walking along a perch, the assist watched over the whole drop
  (`WolfDevelopTest`), the walk-forward counts and the never-bitten perch (both room tests),
  `AllocationBudgetTest.wolfBayAndItsBiteThroughTheRealLevel` (0.2 to 0.8 B/frame in 3 runs, ceiling 8); the pause sweeps carried
  to 8 s with their counts up to 4 s unchanged, the back-end walks (`ForestRidgeTest`), the blocked bay (`WolfDevelopTest`), the
  walker that must not stand still (`WolfRoomRuns`), the floor it never leaves for a perch (`WolfFloorTest`) and the ground tops
  drawn on both rooms' solids (`ForestRidgeTest`, `ForestGladeTest`).
- **Evidence limit:** every number here is from scripted, headless heroes. The judgement of fairness and sound is the author's own
  play in the web build (the verdict above); no novice has played these rooms
  ([#135](https://github.com/jlogicgames/edgard_in_kimeria/issues/135)).

## D166. The hero's body is 14×28 and he runs and jumps in proportion ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705), 2026-11-28, amends D79, D98, D151, D154)

- **Status:** The body spec is decided by the author, 2026-11-28 (#702, #705). On what the new body broke he decided the same
  day: **rework the rooms** (objects, hint zones and walls move, each room keeps its design), **close the new shortcuts**, and
  **change the game, not the rules** (longer approaches, a longer wolf lunge, moved vines, more length in dense rooms). Built
  ([#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)) and measured with scripted heroes.
  Also amends D35, D39, D40, D44, D46, D48, D88, D106, D115 and D116, and re-measures D165. The author answered the review's open
  items on 2026-11-29 (the snail's reach, the wolf's fireball tie, 88 px thorn roots, `forest-walls`, `forest-entry`'s Bat 43).
- **Decision (author):** the hero becomes 40 px tall, so his body grows to **14×28**, centred in the unchanged 48×48 box with
  its bottom on the floor line (offset 17, 20). Jump, run speed, sword reach and pickup reach grow **in proportion**
  (`Player.PROPORTION` 1.29). Read as: every length, speed and acceleration of the hero's own movement is ×1.29, so air time
  and every timer stay. The 16 px tile, the 640×360 screen, the room height and the monsters' own physics do not change.

| Value | Before | Now |
| --- | --- | --- |
| Body (offset, size) | (18, 26), 11×22 | (17, 20), 14×28 |
| Run | 100 px/s | 129 px/s |
| Gravity | 588 px/s² (9.8 per 60 Hz step) | 758.5 px/s² (12.642) |
| Jump launch, stomp bounce | 260 px/s | 335.4 px/s |
| Standing jump at 60 Hz (rise, air time) | 59.67 px, 0.9 s | 76.97 px, 0.9 s |
| Fastest fall | 300 px/s | 387 px/s |
| Ladder jump (0.7 of the launch) | 182 px/s | 234.8 px/s |
| Landing dust from | 140 px/s (a 16 px drop) | 180.6 px/s (about 21 px) |
| Coyote time | 0.25 s (ends at 147 px/s) | 0.25 s (189.6 px/s) |
| "At rest" on a one-way platform | under 20 px/s | under 25.8 px/s (`GravityBody.restingSpeed`) |
| Sword box past the body (ahead, behind, above) | 17, 9, 14 px | 22, 12, 18 px |
| Pickup reach | 3 px | 4 px |
| Camera rise slack (D154) | 24 px | 30.96 px, so a jump from the floor still does not scroll |
| Camera dead zone (three body widths) | 33 px | 42 px |
| Wolf "he stands" fall speed | 25 px/s | 32.25 px/s |

- **Not scaled:** ladder climb speed (70 px/s; the author named jump and run), placement gap (2 px), every timer, the fireball's
  height over the floor (9 to 19 px; its offset from the body's top changed from 3 to 9 px) and thrown objects.
- **Code that follows the hero:** `FallingTrap.HERO_BODY_*` and `FallingPlatform` read `Player`; the Boss's stomp uses the
  shared bounce; the wolf predicts his jump with **his** gravity, not its own; a fall longer than a one-way platform is thick
  (19 px in a 0.05 s frame at the new fall speed, 16 px platforms) still lands on it (`CollideBody.fellThrough`); a jump's
  launch lift (5.6 px) stops at a low ceiling (`Player.stopAtCeiling`, `LowCeilingJumpTest`): under the 32 px roof of
  `forest-1-guard` it put the body into the roof and the sideways pass threw the hero past the guard (found in the web build).
  Only a solid whose underside the lift itself crossed from below counts: a lever `Wall` the body already overlaps (one coming
  down beside or onto him) is left to the collision pass, so a jump never moves him down through it or sideways (before the
  review fix such a wall snapped him under its underside and the sideways pass threw him about 650 px; `LowCeilingJumpTest`). With
  the D79 art, until the new art ([#706](https://github.com/jlogicgames/edgard_in_kimeria/issues/706)), the frame stayed drawn at
  (x − 8, y − 16) (`FRAME_PIVOT_X` 32, half a pixel right of that art's axis, 31.5, so the art stayed on whole pixels), the figure
  was drawn smaller than the body and the blade 5 px short of its reach.
  [D168](#d168-the-hero-is-hero-knight-2-recoloured-to-edgard-mirrored-for-the-other-facing-706-2026-11-29-amends-d79-d23-d82)
  resolved all three: the frame is drawn at (x − 16, y − 16) (pivot 40), the standing figure is 39 px tall over the 28 px body,
  and the strike's trail ends at the sword box, 22 px ahead of the body.
- **Tool copies:** `check_tiled_links.py` (`HERO_BODY`, offset x, offset y, width, height, pinned to `Player.BODY_*` by
  `test_check_tiled_links.HeroBodyTest`; until the review its entrance box read the numbers in the wrong order, (x + 14, y + 28,
  17x20) instead of the body (x + 17, y + 20, 14x28), so the head was never checked; the corrected check finds no map fault),
  `parallax_mock.py` (figure 14 px wide at +17, 129 px/s, apex 77).
- **Changed checks and thresholds, with the measured values:**
  - Swarm load check `UNDER_CLEARANCE` 24 → **30** px (2 px over the body, as before); the `mosquito-high` fixture holds its
    swarm 30 px up. A jump over an oncoming swarm: window 0.55 → **0.60 s**; jumping after one: 0.41 → **0.51 s**. A hero who
    stands swinging at it dies **0.88 s** after the blade reaches it (0.68; the blade reaches 5 px farther).
  - Boss: the safe offset from a rock's shadow 14 → **16** px (15 px is where a 16 px rock and a 14 px body part). Scripted
    fights 28.18 / 3.78 / 11.18 → **27.12 / 3.37 / 10.90 s**.
  - Falling branch jump window, frames before impact: 3..48 → **5..49**.
  - Parallax: `rise-reeds` stand 2 px lower (top 128 → **130**): at 128 one box position in 15 rooms hid 85.02 % of the 14 px
    figure (limit 85 %, unchanged); at 130 it is 84.8 %.
  - The leg-hold's first-meeting pocket in `forest-entry` moves from x 478 to **476** (17 px clear of the litter; 15 px at 478).
  - Kept, by changing the game (review of 9289fd96): `LadderLessonTest` still asks the floor jump to stay more than 40 px under the
    ladder room's ledge: the ledge rose 16 px (top y 176), so the apex feet (y 227) are 51 px under it (35 px with the first re-tune,
    52 before D166). `Forest1ClimbTest` keeps the lift's 0.5 px tolerance at its top (measured within it). `WolfFloorTest` sweeps
    his jump back to the perch 18 to 30 frames into the recovery, as before, and also 54 to 72, where most jump bites now come; the
    single in-game case moved from 22 to 72 frames, since at 22 it no longer sets off a jump bite in 20 s.
  - `ForestWallsTest`: the take-offs from the top branch that land on wall 2 are a strip 26 px wide (x 826-851; 27 px, x 882-908,
    before), so the route's take-off sits 14 px from its low end and **11** px from its high end (12). The two numbers pin the
    scripted route's place in a measured strip, not a rule; one of them had to give a pixel.
  - `Forest1RouteTest`, the snail's gob: with the first re-tune a walker was hit with the front of his body 3 px into the snail's
    frame (body x 1565-1579, frame from x 1576; about 24 px in front of it before D166), so the assert compared centres; since the
    snail's reach grew to 227 px he is hit 27 px in front of it again and the original front-edge assert is back.
- **Monsters and traps changed so that their rules still hold:**
  - **Wolf (D115, D165):** a fireball cast on the frame its jaws arrive also meets the jaws (`Enemy.strikeOverlaps`, only on the
    ball's cast frame and only while its bite is due), so it wins the tie from every commit gap, 52 of 52 (32 with the first re-tune,
    40 before D166; #503's rule asks every gap): `WolfTest` sweeps gaps 20 to 71 and keeps the original 70 px case. The lunge 160 → **182** px in the same 0.25 s, so a runner is bitten by 13 px without the assist and
    missed by 19 px with it (from a 53 px commit gap up). A bayed wolf steps at 120 → **155** px/s, faster than he walks. Its
    floor probe is strict at both ends (the longer step let the body hang 0.27 px past a floor that had gone).
  - **Snail (D106):** the gob 120 → **155** px/s, faster than he runs. Its sight and its gob's range 176 → **227** px (×1.29;
    the author's decision of 2026-11-29), so a walker is again about 59 px off when it spits (8 px with 176) and `Forest1RouteTest`
    asserts again that the gob hits him in front of the snail, by his body's front edge (body x 1535-1549, the snail from x 1576).
    The snail's load check then moved two rooms: `forest-1-route`'s `RoomStart` 1344 → **1288** (the line crossed the entrance
    body) and `forest-1-climb` got a post hanging from the ceiling (x 8160-8176, y 0-192) that the line splats on (the gob fell on
    the entrance). Fixtures `snail-test`, `snail-wall`, `snail-drop-wall` grew to 768 px with the entrance on the right; `snail-entrance`
    moved its snail to x 250 and `snail-drop-wall` its block to x 70 so that each still makes its own point.
  - **Deadfall (D88):** the bough 6 px higher (knots 74 px over the floor, 68), the vine 20 px farther from the knots (124 to 140 px, 104 to 120), headroom
    96 → 112 px: stopping up to **0.68 s** after the trip is safe and the caught log hangs 14 px over the head.
  - **Thorn vine (D46):** the placement recipe's floor is **68** px under the anchor (64): the fixture's blind window is 1.35 s,
    the shipped canopy's 1.30 s (now asserted at least 1.0 s there too).
  - **Thorn roots:** zone 64 → **80** px wherever a walker at 129 px/s passed before the root rose, then **88** px (the author's
    decision of 2026-11-29): with 80 a straight walker was over the root's 6 px lethal column from about 0.66 to 0.81 s after entering
    the zone, against the 0.8 s rise (0.01 s to spare); with 88 he is over it from about 0.72 to 0.88 s, about 0.08 s on each side
    (0.11 and 0.06 s before D166). `LadderLessonTest.aStraightWalkerMeetsTheRiseWithAMarginOnBothSidesAtEveryFrameRate` asserts at
    least 0.05 s on each side at 60, 30, 144 and 20 Hz. Roots at 88: `forest-0-ladder` 77, `forest-glade` 192 and 197 (left side),
    `forest-roost` 418 (its `RoomStart` 4500 → **4488**, so the wider zone stays off the entrance), `forest-hollow` 597. `forest-ridge`'s root
    1040 (left side) followed on 2026-12-01 ([#719](https://github.com/jlogicgames/edgard_in_kimeria/issues/719), the author's
    decision): its `RoomStart` 5968 → **5961**, so that the zone (from x 5992) stays off the entrance body. Left at 80: the tuft
    1042 (the author's decision named the roots). Moving that root instead broke the escape from the wolf's back-end leap from
    2 px on, and a 16 px entrance move had changed the wolf's cases; the 7 px move changes only these measured pins
    (`ForestRidgeTest`, `RoomReplayTest`, old → new): walkers without a pause bitten 96 → 92 of 121; ledge waits of 4.1 to 8 s
    with the assist bitten 19 → 18 of 40; the mastered route 8.52 → 8.47 s (assist 8.03 → 7.98), its slowest start 12.57 →
    12.67 s, the collection return 6.10 → 6.05 s; deaths on the first root, tuft and second root 0.70, 7.18, 8.07 → 0.75, 7.13,
    8.02 s. `ForestRidgeTest.aStraightWalkerFromTheEntranceMeetsTheFirstRootsRiseWithAMarginOnBothSides` pins the margin.
- **Rooms** (maps `forest-0` to `forest-2`; cards in [ROOM_CARDS.md](ROOM_CARDS.md), re-tune tables in [ROOMS.md](ROOMS.md)):
  - `forest-0`: five rooms grew (656, 1024, 944, 960, 848 px; traps 800) so that every lesson message is again fully visible
    about 1 s before its object. The raised ladder drops 176 px (96, D35); the thrown-stone chasm is **112** px (96) and lever
    65 has the new Tiled property `throwReach` 8 (a floor-edge throw still crosses; D39); the traps pit is **176** px (144, D40).
  - `forest-0-ladder` (review): the exit ledge rose 16 px (top y 176, 128 px high), the ladder is y 0-128 (still `dropDistance`
    176) and the exit y 128, so the floor jump stays more than 40 px under the ledge.
  - `forest-1`: the traps pit 176 px; a solid post (x 4688-4704, y 0-256) hangs from the ceiling between the lever slab and the ladder, so no
    leap passes the raised ladder (55 px short) and the lever stays 192 px from it (D86's "at most about 200"); the escalators'
    start and exit moved for the 1.5 s per beat minimum; the climb lift stops 8 px higher, and its steps changed after review (the first a 64 px one-way step at y 272, the second a
    solid block at y 224), because a jump from the first step reached the block and one from the floor caught the one-way second
    step (a one-way platform also catches feet within its 16 px at the apex: 93 px of reach), so either step could be skipped
    (`Forest1ClimbTest.noJumpSkipsAStep`); its worst retry is 7.05 s (6.65 before D166, 9.03 with the first re-tune); a post hangs
    from the ceiling at x 8160-8176 down to y 192 so that the snail's 227 px gob splats on it (it fell on the entrance body); the route's shelf spider, the hive's
    ledge spider, the spider room's snail and exit and the guard room's puffball phase moved with the faster walk.
  - `forest-2`: `forest-walls` and `forest-fissure` close two new skips (walls and branches moved); after review (the author's
    decision of 2026-11-29) `forest-walls` closes a third: the second branch 233 y 208 → **224** and wall 1 (id 44) top y 176 → **144**
    (160 px tall), so wall 1's top is 80 px over the second branch and 16 px over the top branch; a jump from the second branch reached
    wall 1 in 151 of 3,036 sampled take-offs (9 with the old body and map). `ForestWallsTest.noJumpFromTheSecondBranchSkipsTheTopBranch`
    sweeps standing, running and coyote jumps at 60, 30, 144 and 20 Hz. The leap strip from the top branch is unchanged (x 826-851),
    the mastered route 5.72 → **5.52** s, a walker on the top branch stops at wall 1's face, and the cheapest death is the latest leap
    (x 857, at that face) that comes down beside the YellowMob and does not swing: **3.73** s (3.90 s, x 857, with the old wall). The
    crowns keep at least 18 px from wall 1's top (D162: 12). `forest-entry` lost its
    platform 122 and gained 24 px; `forest-canopy` grew to 1184 px; `forest-hollow`'s rising swarm flies 6 px higher;
    `forest-glade` and `forest-ridge` re-tuned for the wolf, the ridge now 3 beats (its tuft and second root count as one).
  - Mastered times, beat times, pockets, retry costs and the wolf rooms' walk-forward counts are re-measured; the cards hold the
    old and new values. The D165 tables above are the old body's.
- **Changed test scripts and assertions** (each with its reason): a stranded hero's take-off window in the stone room (the old
  script, a jump with the whole body still on the stopped platform's edge, is cut short by the overhang and the 24 px catch-up,
  [#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), and puts him back on the platform; every take-off from 8 px
  of the body over the edge to 12 frames past it reaches the lip); the snail "hit in front" assert in `forest-1-route` compared centres with the first re-tune and is back on the body's front edge
  since the snail's reach grew (2026-11-29); the route room's bat-hop sweep also jumps the snail's gob (the 227 px gob reaches a
  hero before a short hop gap does; 30 of 42 gaps clear, at least 30 asked); the route room's ledge sweep removes the spider (a
  stomp on it reaches the ledge, as it did before); the leap sweep of the lever room ends at the floor landing and its floor
  bound follows the new apex; the wolf's same-frame fireball tie was shot from a 66 px gap with the first re-tune; since the cast-frame ball meets the jaws it is
  shot from 70 px again and swept over every commit gap.
- **Accepted by the author as they are (2026-11-29):** `forest-1-escalators` at 1.56 s per beat (D105 asks 1.5 to 4.0); the
  worst retry of `forest-1-climb`, 7.05 s (6.65 before D166).
- **Known and left as they are, for the author** (found while re-tuning or in the review of 9289fd96; no gate fails; each is
  tracked in the issue its line names, under [#705](https://github.com/jlogicgames/edgard_in_kimeria/issues/705)):
  - Resolved by D182 ([#725](https://github.com/jlogicgames/edgard_in_kimeria/issues/725)): the same margin also pulled a hero
    down onto a platform below the apex of any jump.
  - Resolved by D167 ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704)): a standing jump from a one-way or
    moving platform under a passage lower than about 52 px snapped back to the platform (the 24 px catch-up margin against the
    28 px body).
  - Resolved ([#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715), 2026-12-01): `forest-1-escalators`'
    lever wall could be passed over the running lift, as before D166 (1,679 of 8,640 sampled lift jumps, 1,429 with the old
    body on the old map). A root now hangs from the ceiling into the wall's top.
  - Resolved by D180 ([#716](https://github.com/jlogicgames/edgard_in_kimeria/issues/716)): some take-offs over the second pit
    of `forest-entry` could meet Bat 43; the Bat is removed.
  - Resolved by the author's decision "move and speed up" (2026-12-01,
    [#717](https://github.com/jlogicgames/edgard_in_kimeria/issues/717), amends D46's shipped vine and D59): the
    `forest-canopy` vine was not on screen from the entrance. Its drawn tip entered the view 2.35 s before a hero who does not
    stop reached it, about half of its 4.5 s period; the test measured a box as wide as the vine is long, 6 px of which showed
    from the entrance, and so reported 4.55 s. The vine moved x 1946 to 1850 with its dirt block (columns 120-123 to 114-117)
    and the snag that carries it (x 1904 to 1808); `period` 4.5 to **3.7** s, `phase` 0.6 to 0.2. The whole sweep is in view
    from the entrance, **3.85 s** before the mastered hero reaches it, a full period. 3.5 s was offered and chosen first, but
    the blind walker's safe window fell to 0.95 s, under the 1 s that `Forest2TrapsTest` asks; the build takes 3.7 s (window
    1.00 s, 1.30 before) and the 1 s limit is unchanged. Measured: mastered route 8.20 s (unchanged); a walker held 0 to 36
    frames at the entrance passes (unchanged); cheapest death at the vine 5.00 s (5.73). `Forest2TrapsTest` now measures the
    drawn sweep (the tip at full amplitude), asks it whole in view from the first frame and for at least one period, and pins
    3.85 s (1.75). Other changed test pins: the vine's x, period and death time, the walker's start (66 px short of the vine),
    the pocket in `FirstMeetingPocketTest` (x 1898 to 1802). Scripted measurements; the author played the room on 2026-12-01 (#721) and asked for nothing.
  - Resolved by the author's decision "accept as built" (2026-12-04, [#718](https://github.com/jlogicgames/edgard_in_kimeria/issues/718)),
    no code or map changed, so D158 and D165 stand: (1) a runner who lives through the assisted lunge is struck again after
    3.07 s (1.97), only where the wolf's range goes on: the longer second wait is the proportional result of the hero's speed
    (D166) and the re-strike stays a fixed rule with a drawn tell (D158); (2) `forest-ridge`'s walk-forward runs are still mostly
    bitten without the assist and none with it (20 of 41 pauses and 88 of 121 starts after D167; accepted on 2026-11-29, see
    below); (3) a trench jump from the mound face can pass over the ridge tuft, and the tuft stays where it is: the second
    root's long zone reaches back over it, the two are one beat (D105), so that line still ends at a thorn the hero must jump.
    `WolfTest` and `ForestRidgeTest` pins are unchanged.

## D167. Every walkable passage is at least 48 px ([#704](https://github.com/jlogicgames/edgard_in_kimeria/issues/704), 2026-11-29, amends D68, D80, D103, D106, D115, D145, D165, D166)

- **Status:** The rule is decided by the author, 2026-11-28 (#702, #704): the 16 px tile stays, every walkable passage is at
  least **48 px**, one-way platforms rise too (top 64 px above the floor, reachable with the jump of D166), the 640×360 screen
  and the room height do not change. Built and measured with scripted heroes, then played by the author on 2026-12-01 (see below). The monster and physics
  changes below follow the author's D166 direction ("change the game, not the rules"); their playtest is [#721](https://github.com/jlogicgames/edgard_in_kimeria/issues/721). **Decided by the author, 2026-11-29**, after the
  build was reviewed: the lift exception below; the sight and hearing changes stay; `forest-glade` is changed so that the wolf
  again leaps at a hero climbing back on to the branch; the cards of the eleven rooms are approved (retroactively: the maps
  were built before them); the figures under "Accepted" are accepted.
- **What is judged:** wherever two of these overlap in x, one above the other: solid blocks, one-way platforms, moving and
  falling platforms, branches, lever walls, ladder tops, and the room's top edge; a mechanism at its start and the ends of
  its travel. The places in between are not judged, and **a lift the player stops mid-travel does not count as a passage**
  (the author's exception, 2026-11-29): its lever stops it anywhere, so `forest-0-platform`'s lift 57, `forest-1-route`'s
  lift 50 and `forest-1-lever`'s lift 106 can be left 2 to 46 px over a floor. Pieces are compared inside one room, as the
  game loads them. A box that rests on the surface under it (0 px: a step, a lift at the floor) leaves nothing to walk under.
  A moving platform's lower stop rests on the surface or leaves 48 px. Quicksand and traps are not solid.
- **Gate:** `check_tiled_links.py` (`check_passages`) fails a map with a lower passage;
  `test_check_tiled_links.PassageHeightTest` pins the rule and the shipped maps (CI tool tests; the style hook on map edits).
  Recipe: [ROOMS.md](ROOMS.md#walkable-passages-d167).
- **Measured before** (2026-11-29, every layer, on the maps of D166): 32 px under the guard room's roof block and under 16 other
  platforms, branches and falling supports; 16 px under the steps of `forest-1-spider` and `forest-1-climb`, the perches of
  `forest-glade` and `forest-ridge`, a falling log and a lift in `forest-1-escalators`; and the crown of `forest-1-tree`, 32 px
  under the room's top edge. `forest-0` had none. Every 16 px place was walked under: a one-way platform does not stop a hero
  walking on the floor beneath it.
- **Rooms** (cards in [ROOM_CARDS.md](ROOM_CARDS.md), the change table in [ROOMS.md](ROOMS.md#passages-raised-to-48-px-704-d167-2026-11-29)):
  eleven rooms changed, `forest-1-escalators`, `-spider`, `-climb`, `-guard`, `-tree`, `forest-walls`, `-fissure`, `-glade`,
  `-roost`, `-ridge` and `-canopy`.
  - **New skips are closed:** `forest-canopy`'s platform 78 rose 16 px (from the raised platform 76 a jump reached it past the
    falling platform in 79 of 1,584 scripted tries, none before the change); `forest-1-escalators`' logs moved 16 px left so
    that the escalator keeps its travel beside the raised last log (a shorter travel made the older skip over the lever wall
    more frequent). Past that wall without the lever, old map to new: logs 7 to 0 of 1,584, lift 2,804 to 2,506 and escalator
    1,247 to 1,204 of 9,000 (closed since by [#715](https://github.com/jlogicgames/edgard_in_kimeria/issues/715)'s hanging root).
  - `forest-1-climb` has **one step**: a second one over a 64 px step would lie at the block's own height.
  - `forest-1-tree` has **three** rotten and three sound branches (five and five before) and its crown at y 64: stacked supports
    need 64 px, and the crown 48 px under the room's top. Its check sweeps 8 subsets of rotten branches (32 before).
  - `forest-walls` raises the whole climb, the two walls and the Bat 16 px, so every jump inside it keeps its size.
  - `forest-fissure` raises the branch, the ledge, its beetle and exit 16 px, and the second root's column grows 96 to 112 px.
- **The load check:** `FallingPlatform.BRANCH_JUMP_RISE` 48 → **64** px (D80: a support may be that much higher than the one the
  hero jumps from), pinned at 64 and 65 (`TreeClimbTest.theSupportStepBoundaryIsSixtyFourPixels`).
- **Changed in the game so that the rooms' rules still hold** (each found by a failing room test):
  - **Wolf sight** (D115) and **snail sight** (D106): the band 48 → **80** px above the floor. With 48 neither saw a hero on a
    64 px perch, so the wolf never bayed and the spider room's snail pocket showed nothing.
  - **Flying beetle hearing** (D145): the band under its body 96 → **112** px. Over the raised ledge it flies 16 px higher and
    no longer heard a hero on the floor, so on the mastered route it did not commit from some start moments.
  - **Wolf, bite off the perch** (D165): it still needs his feet 2 px below the perch, and now also within **30 px** of its floor
    (`Wolf.PERCH_STRIKE`). Off a 64 px ledge it gathered while he was still high in the air, and a jump could no longer answer
    it (D165's rule); it gathers at the height it did off a 32 px perch. A lower perch behaves as before.
  - **A bumped head on a platform:** a jump from a one-way or moving platform under a roof about 48 px above it (the parked
    platform of `forest-0-stone`) stopped some 20 px up and the 24 px catch-up margin put the hero back on the platform in one
    frame (D166, "Known and left"). After a ceiling stops his head the margin is off until he stands again, so he falls back
    (`LowCeilingJumpTest.aJumpFromAPlatformUnderALowRoofFallsBackInsteadOfSnapping`).
- **Changed measurements** (scripted heroes, 60 fps; the cards hold the rest):

| Figure | Before | Now |
| --- | --- | --- |
| `forest-1-climb`: mastered (no charge) / fireball / worst retry | 11.78 / 8.90 / 7.05 s | **9.87 / 7.47 / 7.97 s** |
| `forest-1-tree`: rotten column / sound tree / worst fall | 5.68 / 6.67 / +7.17 s | **3.42 / 4.27 / +4.42 s** |
| `forest-walls`: mastered / late-leap death | 5.52 / 3.73 s | **5.28 / 3.47 s** |
| `forest-glade`: mastered, assist / slowest start / second-root death | 7.60, 7.33 / 11.75 / 7.23 s | **8.65, 8.42 / 13.73 / 8.22 s** |
| `forest-glade` walk forward, bitten without the assist: of 41 pauses to 4 s / 40 longer / 121 starts | 28 / 27 / 75 | **37 / 30 / 76** |
| `forest-glade` the same with the assist | 13 / 4 / 54 | **5 / 17 / 22** |
| `forest-glade`: hop off the branch's end, bitten at | 4.05 s | **4.2 to 4.5 s** |
| `forest-ridge`: mastered, assist / slowest start | 8.63, 8.10 / 12.45 s | **8.70, 8.47 / 12.76 s** |
| `forest-ridge` walk forward, bitten without the assist: of 41 pauses / 121 starts | 22 / 69 | **20 / 88** |
| `forest-roost`: centres under the ledge no dive reaches | x 4800-4848 | **x 4799-4846** |

- **Changed test scripts and assertions** (each with its reason): the climb script takes one step; `noJumpSkipsAStep` became
  `noJumpFromTheFloorReachesTheBlock`; the climb lift starts at its top, y 68 (72 before): of the settings tried it is the
  one that keeps a bite at every pause for both waiting places with no overshoot past the stop. `WolfFloorTest`'s pinned
  ledge case moved to x 6250 and 18 frames; its sweep that kills the wolf in the air gained the 18-frame jump back beside 24
  and 60 (with those two alone no glade wolf is killed); on the ridge both sweeps also start the hero on the ledge, beside
  the floor scripts, because those alone set off only 18 jump bites wherever the ledge stands (the sweep needs more than 20).
  The glade needs no start on the branch. `ForestGladeRoute` and `ForestGladeTest` follow the moved trunk, branch and root;
  the hop bite is pinned at 4.33 s (4.05) with the same tolerance. `WallContactTest` named a wall face at x 912 where none
  had stood since D166; it now presses the second wall and asserts the body is on that face. `LowCeilingJumpTest` and
  `Forest1CombatTest` use the 48 px roof. `FallingPlatformFloorTest` uses the moved logs; no log now has the step block's
  edge between its three mounts, so it gained a fourth mount short of log 144 that keeps the floor-beside-the-step case. The
  wolf's bay allocation scene drops its hero to 28 px (30 before), inside the strike height. `RoomCardsTest`'s list of
  supports over a floor lost the two removed branches. New:
  `Forest1CombatTest.noJumpInTheTunnelPassesTheGuardStompsItOrClearsTheCloud`,
  `Forest2TrapsTest.noJumpSkipsTheFallingPlatformOfTheAscent`, `TreeClimbTest.theSupportStepBoundaryIsSixtyFourPixels` and
  `theNextRottenBranchSixtyFourPixelsUpIsReachedWellInsideTheWarning`. No gate threshold or test tolerance was raised.
- **Accepted by the author, 2026-11-29** (no gate fails):
  - `forest-1-climb`: the worst retry is 7.97 s (7.05 s accepted with D166). Every setting that keeps the bite at every pause
    gave 7.8 s or more ([#720](https://github.com/jlogicgames/edgard_in_kimeria/issues/720)).
  - `forest-1-tree`: three branches per tree.
  - `forest-ridge`: 20 of 41 short pauses on the ledge are bitten (22 before), just under half; walking on without a pause is
    bitten more often (88 of 121, 69 before; [#718](https://github.com/jlogicgames/edgard_in_kimeria/issues/718)).
- **Played by the author, 2026-12-01** ([#721](https://github.com/jlogicgames/edgard_in_kimeria/issues/721)): the author played all eleven reworked rooms and found nothing to
  change: the wolf's and snail's sight, the beetle's hearing, the wolf's bite off the perch and the raised supports stay as
  built. The author's word; the platform and a phone were not named. Before that play the open point was
  `forest-glade`'s new layout. The most expensive death
  on its mastered pace, at the second root, is 8.22 s from the entrance (7.23 s before D167); a walk forward that pauses on the
  branch is bitten more often than before without the assist and, past 4 s, with it (the table).

## D168. The hero is Hero Knight 2 recoloured to Edgard, mirrored for the other facing ([#706](https://github.com/jlogicgames/edgard_in_kimeria/issues/706), 2026-11-29, amends D79, D23, D82)

*Amended by [D169](#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168) (2026-11-30): the attack clip is 0.5 s, four wind-up frames in 0.2 s, then two of 0.15 s.*

- **Status:** Decided by the author, 2026-11-29: the hand-drawn 40 px set was rejected; the base is
  [Hero Knight 2 by LuizMelo](https://luizmelo.itch.io/hero-knight-2), recoloured to Edgard, with the clips the game needs
  added from its parts; the other facing is **mirrored**, as Katana Zero (a main reference) mirrors its characters, and the
  sword may change hands on a turn. Accepted the same day, after three rounds on the ladder: the recolour (hair with the red
  headband and a bare torso, not the knight's costume), the trimmed attack trail, the moon rim on top edges only, every built
  clip, and the ladder with the contrast exception below. Built in #706.
- **Source and licence:** the pack's sheets and its `License.txt` (CC0: "Can be used in commercial and non-commercial
  projects", no credit required) are kept unchanged in `art/hero/knight/source/`, and the licence ships beside the sheets in
  `assets/images/hero/License.txt` (author, 2026-11-29). This is third-party art (#189), here CC0, used as the base: D79's
  "an original drawing" and the "references only" rule of #706 do not apply to this pack.
- **Export (exact, no hand edit):** `tools/hero_sprites.py` runs `tools/hero_knight_recolour.py` (the pack's idle, run, jump,
  fall, attack and take-hit, recoloured region by region: the helmet becomes black hair with the headband over the visor's row
  and a face under it, a hair tail is painted down the neck; above the belt cloth, tabard, pauldrons and collar become bare
  skin; below it cloth, tabard and knee pads become blue breeches; leather stays brown, the blade steel) and
  `tools/hero_knight_clips.py` (the clips the pack does not ship, below), packs `sprite_layouts.HERO_SHEETS` and writes 4-bit
  indexed PNGs with one 15-colour palette. `tools/test_hero_sprites.py` checks that the shipped sheets are that export, the
  left sheet the mirror of the right one, the licence beside them and `Player`'s grips and wrists the ones the export records.
  `art/hero/hero.grid` and its parser are retired.
- **Frame (amends D79):** **80×64** cells, the feet on the last row, the body axis between columns 39 and 40
  (`Player.FRAME_PIVOT_X` 40), drawn at **(x − 16, y − 16)** from the 48×48 box, so the frame's bottom is the floor line (world Y
  grows down). The figure stands **37 to 39 px** tall (rows 25..63): standing, running and carrying poses stay at row 24 or
  lower (`HeroFrameTest`, was row 33 for the 31 px figure). The pack draws its run 10 px ahead of its idle; the run is moved back
  10 px so idle to run does not jump. The run's flight frames 1, 2, 5 and 6 lift both feet off the floor (by 8, 2, 4 and 1 px), as
  the pack draws them; every other grounded frame and every ladder frame stands on the last row.
- **Mirroring (amends D79):** `hero-left.png` is `hero-right.png` mirrored cell by cell (x → 79 − x), and the ladder's back view
  serves both facings. `Player` keeps one sheet per facing (no runtime flip); grips and thread wrists are authored facing right
  and mirrored the same way.
- **Clips and frame times:**

  | Clip | Frames | Built from | Frame time |
  | --- | --- | --- | --- |
  | idle | 11 | the pack's Idle | 0.10 s |
  | run | 8 | the pack's Run, moved back 10 px | 0.12 s: the planted foot moves 16 px a frame, 16 / 0.12 = 133 px/s against 129 |
  | jump, fall | 4, 4 | the pack's Jump, Fall (looping) | 0.10 s |
  | attack | 6 | the pack's Attack, its trail trimmed | 0.7 s / 6 (the swing keeps its 0.7 s) |
  | hit | 2 | the pack's Take Hit 1 (flash) and 2 (recoil) | 0.10 s (0.2 s) |
  | disappear | 4 | the attack's raised sword held as a salute, a glint running up the blade | 0.10 s |
  | carry idle, run, jump, fall | 11, 8, 4, 4 | the plain frames, the free arm erased and drawn again holding forward | as plain |
  | throw | 3 | the idle with the free arm cocked, released, followed through | 0.10 s |
  | land | 1 | the attack's last crouch, the sword arm lowered | 0.10 s |
  | pull | 3 | tug and lift: Take Hit 2 and 3 (the back fist thrown back); land: the land frame | as before |
  | ladder up, down, hold | 4, 4, 1 | the back view built from the pack's parts (below) | 0.10 s |

  `APPEARING`, unused since D81, and its frames are removed. Death and dash, which the pack ships, are not used.
- **Carrying (amends D23):** the object is in the **free hand, held forward** (the upper arm hangs by the side, the forearm points
  forward, the fist ahead of the belly), and the sword stays in the other hand: carry idle, run, jump and fall draw the carry
  clips; an attack while carrying swings the plain attack with the object in the free fist (frames 0..3) or held to the chest while
  the lunge hides that hand (4..5); on a ladder it rides on his back. The grips (frame pixels, `Player.CARRY_*_GRIP`,
  `ATTACK_GRIP`, `LADDER_GRIP`) are the fists the export draws (`grips.json`), pinned by `test_hero_sprites.py` and checked on the
  pixels by `HeroFrameTest` in both facings; hit, it is in the fist he throws back (`HIT_GRIP`), and in the level-end salute in
  the free fist (both were left at a grip with no fist under it before). **A throw still starts at D79's hand**
  (`Player.throwOrigin`, the old grips): every thrown-stone route and room was tuned for that point (with the drawn fist
  `StoneLessonTest`'s stone missed the stump), so no throw changes, and the object leaves the drawn fist as the throw clip starts
  by up to 9 px across and 8 px up or down (in box px, drawn fist minus throw point: idle (+6, −6..−8), run (+2, −5..−7), jump
  (+6, +5), fall (+9, +4) facing right, the mirror facing left). **During an attack** the throw starts at the drawn fist (author,
  2026-11-29): D79's raised sword hand was up to 17 px above it in the first 0.2 s.
- **Thread pull (amends D81's wrists):** the thread is tied to the **back hand's wrist**: the hand the tug and the lift throw back
  (frame pixels (22, 36) and (26, 37)) and the lowered sword hand of the landing squat ((35, 52)); mirrored facing left. A death
  at the start sends the thread straight up from the lift's wrist, the frame shown once it is taut (the tug's is 4 px off it).
- **Attack trail:** the pack's crescent reached 49 px ahead of the axis, 37 behind and 51 above the floor. It is the same shape
  scaled by 0.56, ending exactly at the sword box's front (29 px ahead of the axis) and back (19 behind), 28 px above the floor;
  the crouch of the next frame fills the legs the pack hid under it, and the trail is drawn in front of them (he swings on the
  near side, so the trail covers his legs, as the pack draws it; author, 2026-11-29) and behind the rest of him. The wind-up blade (frames 0..1, up to frame row 3) and the
  follow-through (frame 5, 37 px behind) leave the box: accepted by the author, the strike (frame 4) does not.
- **Ladder (back view, the one new drawing):** symmetric about the axis except the sword. One leg, the pack's (attack frame 0's left
  leg, its boot as wide as the idle's), and its mirror; a step lifts the shin and boot a rung (8 px). Arms at the pack's sizes
  (upper arm 5 px, bracer 4 px, fist 4×4), the upper arm rising beside the head, the elbow out to the side, the fist on the rail;
  a high fist (frame row 18) and a low one (26) are a rung apart; every fist stays in the ladder's 16 px (frame columns 32..47).
  Opposite hand and foot climb together. The sword (the idle's blade, mirrored) lies across the back.
- **Palette and moon rim (D76, D92):** 15 colours with transparency. The rim lights **top edges only** (as the fairy): the pack
  draws no ink contour, and the full rim outlined the figure in pale blue; on the hair the top edge takes the steel's shade
  `9aa6b4` and the hair's sides a dim `5a6383`, so the crown does not read as a cap over the headband. The hair's shade is the
  ink `0b0814`. Measured at the spawn points (`check_contrast.py`, idle and carry idle, both facings): **0.336** (minimum 0.28);
  every clip measured the same way passes (fall 0.287 the lowest).
- **Accepted contrast exception (author, 2026-11-29):** measured on the ladder clips at the six real ladders (feet every 8 px,
  every steady camera and cloud phase, the ladder's tiles drawn; 78 places), they stay under the active tier at **10 of 78**
  places, **worst 0.204** (forest-1 ladder x 1536, feet y 96, a cloud behind), all on the top two to four rungs of the three tall
  ladders (forest-1 x 1536 and x 2288, forest-0 x 1216) where the head and arms stand against the sky, the drifting clouds or the
  moon. Over the clouds the background's lightness sits between a dark and a pale edge, so no single edge tone wins there; the
  only measured way to pass was a side rim, which the author ruled out. **The threshold is unchanged** (`ACTIVE_OUTLINE_MIN`
  0.28) and the exception covers these places only; `check_contrast.py` measures the hero at the spawn points, not on ladders.
- **The fairy (amends D82):** `FairyGuide.IDLE_SIDE` 14 → **26** px: at 14 to 22 she overlaps the new figure's hair and raised back
  arm, at 24 she touches the fall frame, at 26 she is 2 px clear in every standing, running, carrying, jumping and falling frame
  (pinned by `test_hero_sprites.FairyClearanceTest`).
- **Changed test thresholds:** `HeroFrameTest`'s walk-and-swing script asked for more than 250 grounded frames measured; it now
  asks for more than **180** and measures **193**: the run's flight frames, half of its 8, have both feet off the floor and are no
  longer measured, so fewer frames count; the feet of every counted frame are still checked on the floor line.
- **The label above the hero:** its anchor is unchanged (`HINT_PLAYER_OFFSET_Y` −6). Its bottom is about frame row 2; standing,
  running and carrying poses start at row 24 or lower (22 px under it, as D79 asked), and a ladder's high fist reaches row 18
  (16 px under it, 22 before). D33, D49 and D50 keep their values.
- **Foreground at the room starts and exits (D108 rule B):** the hero stays clear above the waist at every RoomStart and RoomExit,
  now for his 40 px figure (`parallax_mock.HERO_H` 31 → 40). That made 16 starts and exits fail, where a piece's tip reached his
  head; the author chose to move the pieces, not to keep the old band (2026-11-29). In `tools/parallax_game.py` ten `rise-fern`,
  two `rise-reeds` and one `near-canopy` moved 1 to 10 px sideways, and the `roots-curtain`s of `forest-1-bramble` and
  `forest-roost` (whose top must stay at 0 or −16) 43 and 75 px left, the least that clears him; every room passes
  `validateParallax`. The figure's width in that rule stays the body's 14 px (author, 2026-11-29), though the drawn figure
  above the waist spans 32 px with the sword.
- **Head room:** since D167 every walkable passage is at least 48 px, so the 37 to 39 px figure is never drawn into a roof
  (it was 5 to 7 px into the old 32 px roofs); a lift the player stops mid-travel is D167's accepted exception.
- **Not verified:** see #706's running-game boxes (desktop, web, phone).

## D169. The sword hurts only after a 0.2 s wind-up, in a 0.5 s swing ([#729](https://github.com/jlogicgames/edgard_in_kimeria/issues/729), 2026-11-30, amends D10, D13, D102, D151, D168)

*Amended by [D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170) (2026-11-30): the sweep and counter times below are the default ones; the assist lengthens them.*

- **Status:** The timing is decided by the author, 2026-11-30, playing the build with the new hero: the wind-up is plainly
  seen, yet an enemy died from its first frame. The wind-up takes 0.2 s ("seen, and the hero does not feel unresponsive"),
  the blade hurts only after it, and the whole swing takes about 0.5 s ("fast and arcade-like"). Everything under "What follows"
  is a consequence measured when it was built. Told of them the same day, the author accepted them: a harder game and changed
  timings are fine (the game was very easy before), the protection from contact stays, and no monster change is asked for to
  go with them (D170's halved warnings are a separate decision).
- **Clip (amends D168):** the six attack frames are no longer equally long. The four wind-up frames take 0.05 s each (0.2 s),
  the strike with its trail and the follow-through 0.15 s each (0.3 s): `Player.ATTACK_WINDUP_SECONDS`, `ATTACK_SECONDS`. The
  swing was 0.7 s in six equal frames, the first four about 0.47 s. No sheet changed.
- **The blade (amends D10 for the sword):** it harms and touches nothing in the wind-up: no enemy, no boss, no body, no gob,
  and the mosquito swarm does not scatter (`Player.isBladeLive`). It is live from the strike frame to the swing's end. One
  clock picks the drawn frame and says whether the blade is live, 0 on the frame the swing starts, so the first update that
  can hit is the one that draws the strike: the 13th after the press at 60 frames per second (`SwordTimingTest`, at 30, 60,
  120 and 144 frames per second). A swing is still registered once per target, and only a live overlap registers it.
- **Kept as it was:** the sword's box; the hero stands still while swinging; other monsters' contact does not hurt him while
  he swings, **the wind-up included** (the boss and the swarm excepted, as before), so this protection now lasts 0.5 s; every
  monster's and the boss's timing and rules; fireballs and throws. `Player.swordReaches`, which only the wolf asks, still
  answers for the sword's box during the whole swing, so the wolf's jump back and held lunge are decided as before.
- **What follows (each is the old rule meeting a blade that comes out later):**
  - **A same-frame tie (D102)** is won by a blade that comes out on the frame the bite arrives. A swing pressed on that frame
    is bitten (`SpiderTest`).
  - **Forest boss (amends D13, D157):** the poise window (0.1556 to 0.4667 s of the sweep) and the axe (from 0.3111 s) are
    unchanged. A swing pressed after the sweep has begun can no longer interrupt it: to land in the open first pose it must be
    pressed about 0.05 s or more before the sweep. Pressed in the sweep's first 0.11 s it lands in the poise and the axe still
    comes; later, the axe lands before the blade is out. A hit that interrupts now leaves at most 0.3 s of the swing, so at least
    1.05 s before the counter hurts (0.65 s before). A swing still winding up when the counter's protection ends has touched
    nothing, so its strike lands (before, a swing begun in protection stayed spent: it still does if its blade came out in it).
    The scripted sword fight takes 29.20 s (27.12 s before) with a hero who presses while the boss is still on its way and
    steps back from a sweep; with the elixir 3.65 s (3.37 s); six fireballs 10.90 s, unchanged (`BossFightRouteTest`).
  - **Wolf, the largest change in play:** **without the longer-warnings assist the sword no longer meets the lunge of a wolf
    that committed 15 px or more from the hero.** A press in the wind-up is a swing at its wind-up (the jump back, D158) and a
    press during the lunge leaves the blade winding up when the jaws arrive: at every whole gap from 15 to 71 px, no press 0 to
    80 frames after the commit kills it; those 29 to 35 frames after it (0.48 to 0.58 s) killed before at 71 px (29 to 33 at
    45 px, measured on `main`). Committed within 14 px, the blade already covers it, so it does not hop back, and a press in the
    first 0.3 s still kills (frames 0 to 18; 0 to 19 at 13 and 14 px). A blocked hop is still met.
    With the assist the window for a kill on the lunge narrows from 0.17-0.85 s after the commit to 0.35-0.65 s (gap 71 px).
    What remains without the assist from farther off: jump the lunge, then strike or stomp the recovery, or shoot. The 0.5 s
    recovery takes the hit inside it only if pressed within its first 0.3 s; pressed later the blade comes out in the next
    wind-up, which it still kills (a stomp's rule, D165, is untouched). A held lunge (D158) now waits 0.5 s. No wolf rule or
    time was changed.
  - **Snail and spider up close:** the press must come 0.2 s before the gob or the fangs arrive.
  - **Mosquito swarm (amends D151):** its scatter keeps its 0.7 s, which is no longer the swing's length: a second swing can
    meet it still apart and blows it on from where it is, as the code already did. Its contact still kills during a swing.
- **Rooms:** `forest-1-climb`'s lift was re-tuned: with the snail finished 0.2 s sooner, a hero waiting under the lift, or
  walking to it, got away at 3 of the 31 sampled pauses. It now starts at y 88 and runs y 63 to 128 (y 68, 68 to 128 before;
  `offNeg` 0.78125, `offPos` 1.25): both deaths hold at every pause again, riding times are unchanged (7.47 s), the worst retry
  is 7.98 s (7.97 s), and the bait-and-strike route takes 10.07 s (9.87 s). Of the settings measured with the 48 px passage at
  the lowest stop kept, it is the one found with the lift's travel ending on whole steps and the bait route nearest the old.
- **`forest-1-deadfall`:** the shorter swing left its mastered route at 4.48 s for three beats, 1.49 s each, under D105's
  1.5 s, so `RoomExit` 122 moved 8 px right (x 5536 to 5544): 4.55 s, 1.52 s per beat.
- **Mastered times** (scripted, 60 frames per second; the shorter swing lets the hero go sooner): `forest-1-deadfall` 4.67 to
  4.55 s (with the exit moved), `forest-1-traps` 5.03 to 4.85 s, `forest-1-spider` 9.57 to 9.38 s, `forest-1-guard` 5.22 to 5.03 s, `forest-1-hive`
  8.32 to 8.13 s, `forest-glade` 8.65 to 8.47 s, `forest-ridge` 8.70 to 8.52 s, `forest-1-climb` as above. Every room keeps
  D105's band. In the guard room an impatient melee now succeeds from 33 of 60 start phases (31 before).
- **Changed test scripts (no rule or threshold loosened):** the scripted hero presses earlier where he must: at a snail met
  walking on and at a recovering wolf from 16 px (8 and 10 px before: from there the gob hit him with the assist, and the blade
  landed after the wolf's recovery); after rushing `forest-1-spider`'s spider he stands 26 frames (0.43 s) before walking on
  past the snail (0 to 24 frames walk him into it, 26 to 72 pass); the boss script as above. Tests that pressed the sword and
  looked one frame later now look on the strike. `HeroFrameTest`'s count of attacking frames while carrying was "more than 60"
  (82 measured) and is now exactly 58, both 0.5 s swings in full. `KimeriaBloodSystemCapacityTest` kills on every 0.5 s swing
  (0.7 s before); the peak is still 72 of 96.
- **Allocation:** `AllocationBudgetTest.heroSwingingThroughTheRealLevel` (new) measures 1.9 B/frame more than the same scene
  with the sword at rest (3 runs, 2026-11-30; ceiling 8 B), the scripted keyboard's own allocations for a press included.
- **Checked in the running game (an agent, 2026-11-30, desktop and the web release build, scripted keys, one captured image per
  frame, a scratch copy of the maps with the room start moved):** by a mob and by the boss, the wind-up frames are drawn and
  nothing changes on the target (no blood, no lost energy, no hurt look) until the frame that first draws the trail; on desktop
  that is the 13th frame at 60 frames per second and the swing is over after 30.
- **Warnings measured with:** every time, window and pause above was measured with the warnings before D170 (default /
  assist: traps, beetles and snail 0.8 / 1.2 s; spider and wolf bite 0.5 / 0.75 s; falling platform 1.0 / 1.5 s; boss
  rocks 1.0 / 1.5, roots 0.7 / 1.05, blow 0.9 / 1.35 s; the wolf's read, jump bite and jump back 0.25, 0.25 and 0.1 s).
  The figures with the halved warnings are in [D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169). The swing's own 0.2 s and 0.5 s are not warnings
  and stay.
- **Not verified:** whether the swing feels quick, and a human fight with the boss or the wolf at the new timing; the swarm, a
  gob and a body in the running game (tests only); the phone.

## D170. Trap and monster warnings are halved, today's values become the assist ([#617](https://github.com/jlogicgames/edgard_in_kimeria/issues/617), 2026-11-30, amends D7, D11, D102, D115, D157)

- **Status:** Decided by the author, 2026-11-24 (the halving, monsters included) and 2026-11-30 (the wolf's tells).
  Built 2026-11-30 ([D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)), which lists the answers that changed, accepted by the author on 2026-11-30.
- **Decision:** every warning in the table below is halved, and today's default becomes the assist value, so for them
  the "Longer warnings" multiplier goes from 1.5 to 2. This covers trap warnings and monsters' lethal wind-ups,
  with the exceptions below. The default of 0.4 s is to be tuned in play, possibly lower.

| `TrapWarnings` constant | Before: default / assist | Now: default / assist |
| --- | --- | --- |
| `DEFAULT_WARNING_SECONDS` (traps, beetle, flying beetle, snail) | 0.8 / 1.2 s | 0.4 / 0.8 s |
| `BITE_WARNING_SECONDS` (spider, wolf) | 0.5 / 0.75 s | 0.25 / 0.5 s |
| `FALLING_PLATFORM_SECONDS` | 1.0 / 1.5 s | 0.5 / 1.0 s |
| `BOSS_ROCKS_WARNING_SECONDS` | 1.0 / 1.5 s | 0.5 / 1.0 s |
| `BOSS_ROOTS_WARNING_SECONDS` | 0.7 / 1.05 s | 0.35 / 0.7 s |
| `BOSS_BLOW_WARNING_SECONDS` | 0.9 / 1.35 s | 0.45 / 0.9 s |

- **Exception:** the wolf's `WOLF_READ_SECONDS` 0.25 s, `WOLF_POUNCE_SECONDS` 0.25 s and `WOLF_FLINCH_SECONDS` 0.1 s
  stay unchanged. The assist turns those moves off instead of lengthening them (D158). `WOLF_LEAP_SECONDS` is movement
  and is not scaled, as before.
- **Exception (the author, 2026-11-30):** the RedMob's whip, the boss's sweep wind-up and the boss's counter warning are
  not halved: they keep their base 0.4, 0.311 and 1.15 s and the 1.5 assist multiplier when the warnings of the table
  move to 2
  ([D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)).
- **Why:** the author's review (2026-11-24): the warning before a trap acts is too long (#300 had already noted that
  shorter was the direction).
- **Tracked in:** [#617](https://github.com/jlogicgames/edgard_in_kimeria/issues/617)

## D171. The RedMob's whip and the boss's sweep and counter warning follow the longer-warnings assist ([#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240), 2026-11-30, amends D13, D58, D68, D157, D169, D170)

- **Status:** Decided by the author, 2026-11-30, and built. Automated tests only (`EnemyWindupAssistTest`); not checked in
  the running game ([#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240)).
- **Decision:** three enemy wind-ups take their length from `TrapWarnings`, 1.5 times longer with the assist. Their base
  lengths are unchanged.

| Wind-up | Default | Assist | Unchanged after it |
| --- | --- | --- | --- |
| `RedMob` whip (`WINDUP_TIME`) | 0.4 s | 0.6 s | strike 0.2 s, recovery 0.2 s |
| Boss sweep (`Boss.NORMAL_WINDUP`) | 0.311 s | 0.467 s | strike 0.156 s, recovery pose 0.156 s, recovery 0.3 s |
| Boss counter warning (`Boss.WARNING_DURATION`) | 1.15 s | 1.725 s | recoil 0.2 s before it; strike 0.133 s, recovery 0.3 s |

- **Sampled once (D7)**, when the wind-up starts: a setting change, a repeated contact or a rejected hit does not rescale
  a running warning.
- **Frames and sounds:** the wind-up poses are stretched evenly (each of the two takes half), and the strike frame,
  `whip_crack`, `boss_sweep` and `boss_sweep_counter` follow the new strike time. The whip's drawn frame now comes from the
  attack's own clock, so the strike frame is drawn on the update that first harms; before, it was drawn one update early.
  `boss_sweep_counter` now plays on the update that starts the counter: before, a counter that killed on its first frame
  was silent, against D93.
- **The sweep's poise (D157) moves with the poses:** it still starts at the second (crouch) pose and ends with the damaging
  frame, so 0.1556-0.4667 s by default and 0.2333-0.6222 s with the assist. It is longer with the assist by half the added
  wind-up, 0.078 s. In D169's terms (arithmetic from these times, not measured in play), with the assist a swing pressed up
  to about 0.03 s into the sweep still lands in the open first pose, and one pressed up to about 0.27 s lands in the poise
  before the axe (default: about 0.05 s before the sweep, and 0.11 s into it).
- **Counter:** damage starts 1.925 s after an interruption with the assist (1.35 s by default).
- **Not scaled:** damaging frames, recovery, the boss's recoil, movement and cooldowns. The notice rules of D100 are not
  touched.
- **Strings (approved by the author, 2026-11-30):** the option reads "Longer warnings" and the About rules end
  "Accessibility extends warnings.", since the assist covers monsters too; all five catalogs changed, the keys did not.
  The uk, be, de and pl texts are not yet reviewed by native speakers
  ([#369](https://github.com/jlogicgames/edgard_in_kimeria/issues/369)).
- **Replaces:** "enemy wind-ups are not scaled by the longer-warnings assist" (D58; D68's "unchanged, not scaled").
- **Excluded from the halving (the author, 2026-11-30; amends
  [D170](#d170-trap-and-monster-warnings-are-halved-todays-values-become-the-assist-617-2026-11-30-amends-d7-d11-d102-d115-d157)):**
  these three keep their base lengths and the 1.5 assist multiplier when the other warnings move to 2
  ([D172](#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169), built: they pass through `TrapWarnings.unhalvedDuration`).
- **Tests:** new `EnemyWindupAssistTest` (each wind-up with and without the assist at 30, 60 and 120 updates a second, the
  strike and recovery lengths, the poses and sounds, the single sampling at the warning's start, a poised hit that does
  not rescale the sweep, a counter that kills on its first frame and is heard once, a silent abandoned warning, and a
  hero who gets away with real input). No existing test was changed or weakened.
- **Checked:** by the author in the running game, 2026-11-30: they reported that they had seen everything and it was fine
  (the platform was not stated; a timed fight with the assist is not recorded).

## D172. The halved warnings are built, and several answers stop working ([#617](https://github.com/jlogicgames/edgard_in_kimeria/issues/617), 2026-11-30, amends D7, D11, D102, D115, D157, D169)

- **Status:** Built, and the changed answers **accepted by the author on 2026-11-30**: shown the list of broken answers and
  asked per item whether to keep it, lengthen the warning or change the room, the author played the desktop build of this
  change (`./gradlew lwjgl3:run`) and replied that they like everything (relayed by the coordinating agent session). The
  halved values stay. **`forest-entry` (decided 2026-11-30, relayed by the same session):** it was left under D105's 1.5 s
  per beat; asked how to resolve that, the author chose to fix the room and keep the rule, and its entrance moved 6 px left
  (below). After that move the author was asked whether `forest-entry` was
  fine and replied that all is good (2026-11-30, desktop, relayed by the same session). Later the same day, with the
  running-game checks of this change and of D173 listed as open, they reported that they had seen everything and it was fine;
  the new and shortened sounds are accepted on that reply (it did not name the platform or go sound by sound).
  Also amends D44, D45, D47, D100, D145, D158 and D165, noted
  at each.
- **Values:** the table of D170. The assist multiplier is 2 (`TrapWarnings.duration`). The RedMob's whip and the boss's
  sweep and counter warning go through `TrapWarnings.unhalvedDuration` and keep 1.5
  ([D171](#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170), `EnemyWindupAssistTest`). The wolf's tells are unchanged: the assist turns those moves off,
  so they are never lengthened.
- **Wind-up sounds:** each `_long` file is now the former default recipe (byte-identical to the former default file);
  each default is a new voice of half the length (seeds 6809 beetle, 7506 flying beetle, 7010 snail, 6911 spider, 7317
  wolf, 7907 boss blow). Accepted by the author, 2026-11-30 (see Status).
- **Fixed-length warning sounds** were shortened to end before the lethal event: `deadfall_creak`, `leghold_rattle`
  (five ticks of 25 ms, which keeps its level), `fissure_rumble` and `root_creak` 0.30 s, `hive_buzz` 0.35 s
  (`root_creak` also warns the boss's roots, 0.35 s). Kept: `boss_call` (0.6 s against the rocks' 0.5 s warning: when it
  ends the first rock has fallen only a few pixels of its 0.65 s fall; arithmetic, not measured), `bramble_rustle`
  (0.36 s), `spore_puff` (0.30 s) and `platform_crack` (0.38 s, platform warning 0.5 s). Accepted by the author, 2026-11-30 (see Status).
- **Cyclic traps:** the lethal phase keeps its time in the cycle, the warning starts later and the calm grows. Their
  load rules use the assisted warning, now 0.8 s, so the shortest allowed periods are 0.4 s shorter (puffball: cloud +
  1.6 s; bramble: 3.35 s at the default hold; ember fissure and lance root: jet + 1.6 s; hive: curtain + fall + 1.6 s).
  No map was changed for these rules. The boundary tests and the fixture `bramble-bad-period-test` (period 3.5 to 3.1 s) moved with them.
- **Particles:** `SpiderFx` hard pool 104 to 112: its measured peak rose from 83 to 84 and the 25 % headroom rule
  (`SpiderFxTest`, unchanged) asks 105. `BeetleFx` 69 / 319 (flying 69 / 341) and `WolfFx` 50 / 56 stay inside their pools.

### Answers that changed (accepted by the author, 2026-11-30)

Default warnings unless said; "assist" is the new assisted value, which is the former default. Frames are at 60 a second.
Every room and trap still has a way through without ammunition, pinned by the tests named.

| What the player does | Before | Now | What still works | Tests |
| --- | --- | --- | --- | --- |
| Walks on through a lit stump or exploding root (`forest-0-stone`, `forest-0-traps`, `forest-canopy`) | passes | dies (passes with the assist) | a jump from every sampled take-off; turning back 0 to 3 frames after the touch (still at 10 frames with the assist) | `StoneLessonTest`, `TrapsLessonTest`, `Forest2TrapsTest`, `RoomReplayTest`, `DirectionalActionsTest` |
| Walks straight into a thorn root (`forest-0-ladder`, the 80 px fixture) | the rise comes 0.08 to 0.10 s after he is over it; the assist walks through 80 px | thorns up 0.30 to 0.32 s before he gets there; hit with the assist too | the jump (89 take-off pixels, 95 with the assist) | `LadderLessonTest`, `ProximityTrapsTest` |
| Walks through a falling branch's zone | clear 0.32 s before the fall | clear 0.08 s after it starts; not hit | walking on; the jump | `FallingTrapsTest` |
| Walks past a ground beetle (`forest-fissure`, `forest-1-guard`) | passes | dies at 24 of 28 crawl phases; the guard room's floor route dies | the lure, a fireball, and in the guard room a jump 0 to 19 frames after the commit | `ForestFissureTest`, `Forest1CombatTest` |
| Outruns the flying beetle | half a second to spare | must start within 17 frames of the commit (42 with the assist) | running in time, the jump, a roof | `FlyingBeetleTest` |
| Rushes the `forest-1-spider` spider with the sword | press from under 8 px | that press is a bite | a press with it 26 to 58 px away (7 to 38 with the assist) | `Forest1SpiderTest` |
| Walks on along the `forest-1-route` slab under the pounce | it misses | bitten before the middle | stepping back 9 frames or more at each wind-up, an early jump, leaving over the ladder's side | `Forest1RouteTest` |
| Waits on the `forest-1-climb` step, then jumps to the block | safe at every pause of 0 to 2 s | from 1.2 s the snail's gob hits him as he lands (13 of 31 pauses; none with the assist) | pauses to 1.13 s, and again from 2.33 to 3.47 s | `Forest1ClimbTest` |
| Jumps the wolf's lunge | take-off to 0.44 s (muzzle), 0.55 s (71 px) | to 0.22 s and 0.30 s | the jump in that window | `WolfTest`, `ForestGladeTest` |
| Runs from the wolf's commit | escapes with the assist | bitten at every gap, with the assist too | the jump, then running (it strikes again 1.12 s later), the perch | `WolfTest`, `ForestGladeTest` |
| Meets the lunge with the sword | see the D169 figures below | blocked hop: press 0 to 7 frames after the commit | the windows below; a shot or a stone | `WolfTest`, `ForestGladeTest`, `WolfDevelopTest` |
| Leaves the `forest-ridge` ledge with the assist | never bitten | bitten in 3 of 41 pauses walking forward, 26 of 41 off the back end, 23 of 41 off it as the wolf bays, 30 of 121 starts without a wait | the mastered route, with and without the assist | `ForestRidgeTest` |
| `forest-entry` as a whole | 6.38 s, 1.60 s per beat | 6.02 s, 1.505 s per beat, with the entrance moved (5.97 s and 1.49 before the move, not accepted) | the route | `RoomReplayTest`, `RoomCardsTest` |

### Changed assertions and thresholds

Old to new, all measured 2026-11-30. Times in seconds; "d / a" is default / assist.

| Test | What it pins | Old | New |
| --- | --- | --- | --- |
| `TrapWarningsTest`, `BrambleTest`, `EmberFissureTest`, `HangingHiveTest`, `LanceRootTest`, `LegHoldTest`, `DeadfallTrapTest`, `SpiderTest`, `WolfTest` | warning literals, d / a | 0.8 / 1.2, platform 1.0 / 1.5, bite 0.5 / 0.75 | 0.4 / 0.8, 0.5 / 1.0, 0.25 / 0.5 |
| `TrapWarningsTest`, `EnemyWindupAssistTest` | assist multiplier | 1.5 for all | 2; 1.5 for the three of D171 |
| `BombTest` | second update of the assisted bomb | half a default warning | the rest of the assisted one |
| `LegHoldTest`, `EmberFissureTest` | sample times inside a warning | 0.5 + 0.4; phase 2.0 | 0.25 + 0.2; phase 2.4 |
| `BrambleTest` | rest d / a; shortest period | 1.45 / 1.05; 3.75 | 1.85 / 1.45; 3.35 |
| `EmberFissureTest`, `HangingHiveTest`, `test_check_tiled_links` | shortest periods refused / allowed | fissure 2.9 / 3.0, hive 3.3 / 3.4, puffball 2.9, fixture bramble 3.5 | 2.5 / 2.6, 2.9 / 3.0, 2.5, 3.1 |
| `test_generate_sounds` | length bounds of the 17 regenerated sounds | around the former lengths (+-0.1 or +-0.05) | around the new ones (+-0.05) |
| `BossSpecialsTest` | busy: rocks, roots, blow; frames after a root bite | 2.55, 1.3, 0.9; 60 | 2.05, 0.95, 0.45; 61 (rounding at 1.0 s) |
| `BossFightRouteTest` | sword fight; six fireballs | 29.20; 10.90 | 26.87; 10.55 |
| `Forest1CombatTest` | puffball calm / swell; beetle lure; beetle death | 2.2 / 0.8; 3.93; 4.70 | 2.6 / 0.4; 3.52; 4.28 |
| `Forest1CombatTest` | floor routes past the beetle | run on | jump 8 frames after the commit; running on dies (d), 0 to 19 frames live |
| `Forest1TrapsTest` | retry at the log; swell tell | 5.62; 2.8 | 5.10; 3.2 |
| `DeadfallTrapTest` | stone death; walk-in d / a; trip-and-stop d / a | 4.35; 1.62 / 1.92; 5.85 / 6.27 | 3.93; 1.30 / 1.62; 5.45 / 5.85 |
| `Forest1MobTest` | stump death | 4.95 | 4.53 |
| `Forest1HiveTest` | mastered; spider death | 8.13; 6.08 | 7.88; 5.87 |
| `Forest1SpiderTest` | bait; rush; spider, gob, stone, tuft deaths | 9.38; 8.48; 2.05, 6.42, 9.25, 8.95 | 9.13; 8.33 from 30 px (assist 8.48 from 8 px); 1.80, 5.95, 8.58, 8.55 |
| `Forest1RouteTest` | gob death; detour death | 1.80; 5.50 stopped mid-slab | 1.58; 3.57 walking on (assist 5.50 stopped) |
| `Forest1RouteTest` | way off the slab in the D26 sweeps | walk right off its end | left over the ladder's side; right with 12-frame step-backs |
| `Forest1ClimbTest` | under-lift deaths, frames | 294 to 358, all the spider's | 279 to 320 the spider's, 239 to 283 the gob's from pause 72 |
| `Forest1ClimbTest` | walk-in deaths, frames; retry cost; gob; stone | 294 to 479; 7.98; 4.63; 1.87 | as under the lift; 5.33; 4.22; 1.45 |
| `Forest1ClimbTest` | bait, shot, late shot | safe at all 31 pauses | safe below pause 72 and at 140 to 208; gob from 72 to 120; assist bait safe at all 31 |
| `RoomReplayTest` | `forest-entry`, `forest-fissure` beats | 6.38, 8.97 | 6.02 (5.97 before the entrance moved), 8.55 |
| `RoomTest` | `forest-entry` entrance on a collection return | (40, 256) | (34, 256) |
| `RoomReplayTest` | canopy take-offs | none at the root | one at x 2066 (route still 8.20) |
| `StoneLessonTest`, `TrapsLessonTest`, `Forest2TrapsTest`, `DirectionalActionsTest` | the walk through the stump or root | survives | dies (d), survives (a); the routes jump it (traps room 5.35, stone room 6.73) |
| `StoneLessonTest`, `TrapsLessonTest` | turning back; walking on from on top | not pinned; survives | lives to 3 frames after the touch; dies (d) |
| `LadderLessonTest` | rise against the walker | at least 0.05 after he is over it | d: 0.317, 0.300, 0.319, 0.300 before (+-0.02) at 60, 30, 144, 20 fps; a: the old assertion |
| `ProximityTrapsTest` | assisted walk through 80 px | survives | dies; the waiting jump passes d and a |
| `FallingTrapsTest` | margin before the fall; jump window's end | at least 0.15; 49 | d -0.083, a 0.317 (+-1 frame), never hit; d 46, a 49 |
| `ForestFissureTest` | lure; death; worst from entering / after the wait; fastest; slowest | 8.97; 8.25; 11.63 / 8.25; 5.62; 9.48 | 8.55; 7.83; 11.22 / 7.83; 5.20; 9.08 |
| `ForestFissureTest` | walk past the beetle, 28 phases | all pass, d and a | d `ooxxxxxxxxxxxxxxxxxxxxxxxxoo`, a all pass |
| `FlyingBeetleTest` | latest run start | at least 30 frames | d 17, a 42 |
| `ForestGladeTest` | assisted mastered; hop death; first root | 8.23; 4.33; 0.95 | 7.98; 4.03; 0.82 |
| `ForestGladeTest` | branch pauses {bitten, out} d; a | {37,4,30,10}; {5,36,17,23} | {37,4,35,5}; {15,26,23,17} |
| `ForestGladeTest` | jump after the commit; runner with the assist; assisted swing | 15 frames clears all gaps; escapes to the trunk; pressed at 30 | 12 frames; bitten (the trunk's top stays safe, newly pinned); pressed at 15, a bite at 30 |
| `ForestRidgeTest` | assisted mastered; first root; tuft | 8.28; 0.85; 7.35 | 8.03; 0.70; 7.18 |
| `ForestRidgeTest` | ledge pauses d; a | {20,21,19,21}; {0,41,0,40} | {22,19,21,19}; {3,38,19,21} |
| `ForestRidgeTest` | back end walks / stands d; a | {32,9,18,22} / {26,15,18,22}; {0,41,0,40} | {32,9,20,20} / {26,15,20,20}; {26,15,18,22} |
| `ForestRidgeTest` | back end as it bays a; no wait d; a | {0,41,0,40}; {88,33}; {0,121} | {23,18,21,19}; {96,25}; {30,91} |
| `ForestHollowTest`, `ForestRoostTest` | thorn death; beetle and stone deaths | 2.93; 3.72, 5.95 | 2.80; 3.35, 5.53 |
| `WolfTest` | runner with the assist; latest take-off 71 px / muzzle | missed; 0.55 / 0.44 (+-0.08) | bitten; 0.30 / 0.22 (+-0.02) |
| `WolfTest` | first assisted take-off | later than the commit | at the commit |
| `WolfTest` | second lunge at a runner | 3.07 (+-0.4), assist, never jumped | after a jumped lunge: 1.12 d, 1.37 a (+-0.05) |
| `WolfTest` | assisted swing at the box edge | a press at 24 frames kills | 5 to 23 kill; 3, 4, 24, 25 do not |
| `WolfDevelopTest` | blocked hop | a press at 20 frames kills | 0 to 7 kill; 8 and 20 are bitten |

### Re-measured

- **D169's sword figures.** Wolf without the assist: a press kills only from a commit within 14 px, 0 to 3 frames after it
  (to 4 at 13 and 14 px; to 18 or 19 before); from 15 to 71 px no press 0 to 80 frames after the commit kills it, as
  before. With the assist every gap from 1 to 71 px has a window of 19 or 20 frames, from 0 to 18 at 1 px to 5 to 23 at
  71 px (0.08 to 0.38 s; 0.35 to 0.65 s before). Spider up close: a press 0 to 13 frames after the commit wins (1 to 28
  with the assist). Snail: a press survives 12 to 38 frames after the wind-up starts (37 to 63 with the assist): the 0.2 s
  lead is unchanged. Boss: the sweep and the counter are not halved, so the interrupt window is unchanged; the scripted
  sword fight takes 26.87 s (29.20 s), the elixir fight 3.65 s (unchanged), six fireballs 10.55 s (10.90 s). Not
  re-measured: the `forest-1-climb` lift (not re-tuned). The spider rush's 26-frame stand is now only the assisted
  press's; pressed from 30 px without the assist he walks on at once.
- **Rooms** (mastered, zero charges unless said): `forest-1-spider` 9.38 to 9.13 s, `forest-1-hive` 8.13 to 7.88 s,
  `forest-entry` 6.38 to 5.97 s (6.02 s with the entrance moved, below), `forest-fissure` 8.97 to 8.55 s, `forest-glade` with the assist 8.23 to 7.98 s,
  `forest-ridge` with the assist 8.28 to 8.03 s. Retry costs and counts are in [ROOM_CARDS.md](ROOM_CARDS.md). Every
  first-meeting pocket still holds (`FirstMeetingPocketTest`, unchanged).
- **Test scripts changed to reach the same scene:** `WolfFloorTest` first jumps 6 and 18 to 3 and 6 frames after the commit (the same floor rules and counts);
  `AllocationBudgetTest` spider and flying beetle frame schedules (same ceilings); the boss kill-drop tests hold the
  special attacks off; `HintLeadTest`'s stepped hero cannot die; the flying beetle's speck test samples its whole
  wind-up and no longer the burst; one root-column test runs 61 frames, not 60 (a rounding boundary at 1.0 s);
  `StoneLessonTest`'s walk has a frame limit (without it the suite hung once the walk became fatal) and its scripted walks
  jump a whole stump from 14 to 22 px.
- **`forest-entry`'s entrance** (`forest-2.tmx`: `RoomStart` 89 and `Player` spawn 3) moved from x 40 to x 34, and the
  foreground reed stem at the left edge (`rise-reeds` 1539 and its foot) 1 px left, to x -41, to keep parallax rule B at the
  new start. D105's 1.5 s floor and every other room are unchanged. Required route 5.97 to 6.02 s, all coins 9.92 to 9.90 s, collection
  return 5.40 to 5.45 s, leg-hold first reached at 3.30 s (`RoomReplayTest`); the first-meeting pockets did not move.
  Shortening the exit from the left did not lengthen the route, which enters it from above.
- **Replaces:** the warning values of D7, D11, D102, D115 and D157.

## D173. Walking monsters are their own warning; the Forest mobs walk their ground and notice the hero ([#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240), 2026-11-30, amends D58, D100)

- **Status:** Decided by the author, 2026-11-30 (the rules, then the mob card), and built the same day. The author checked it in the
  running game on 2026-11-30 and reported that they had seen everything and it was fine (the platform was not stated).
- **Decision:**
  - **A constant patrol is its own warning.** A monster that only walks or flies its route and never reacts to the hero
    (the Bat, the mosquito swarm of D151, and future monsters of this kind) has no notice beat and no wind-up. D100's
    notice stays the rule for every monster that reacts to the hero.
  - **The RedMob and the YellowMob react**, so they notice: 0.5 s of their own body language and a call, from both sides,
    inside their range and at their height. The YellowMob then runs, with no separate wind-up. A RedMob whose whip already
    reaches the hero winds up at once.
  - **Calm, they live on their ground:** they walk, stand and look back in a rhythm that looks random, is fixed for each
    mob and repeats exactly after a death or a retry (D7). The walk is the run frames slowed.
  - **The boss needs no separate notice beat:** getting up from the throne is enough.
  - **Unchanged:** the tunnel guard of D68, the authored ranges and the maps' geometry.
- **Wind-up sounds:** the RedMob's whip (`whip_windup`, `_long`) and the boss's normal sweep (`boss_sweep_windup`, `_long`)
  are heard as they start (D93; left to #240 by #447).
  - Numbers and the full behaviour: [GAME_DESIGN.md](GAME_DESIGN.md), "Mob card".
- **One room changed (the author, 2026-11-30: another rhythm, over keeping it):** in `forest-1-mob` a hero who ran straight
  in and never swung was hit at 1.93 s with the rhythm of object 11 (63 of 101 start delays passed, route 5.73 s). Object 11
  now has the Tiled property `rhythm` 9: the route is 5.23 s again, never hit, 98 of 101 delays pass (probes, not kept as
  tests).
- **Changed tests, old and new:** `Forest1MobTest` retry on the log at x 3730 2.25 to 2.08 s; at x 3745 a death at 2.07 s
  to no death (the hero comes down on the walking mob and stomps it); the never-swinging route now also pins that stomp.
  `EnemyWindupAssistTest` and `RedMobWhipSoundTest` put the hero in the whip from its far side whichever way the mob faces
  (the mob now faces left from its first frame, and the old placement overlapped its body); `Forest1TrapsTest` names its mob
  by its spawn, since it has walked by the time it is looked for. No tolerance was widened.
- **Rejected:** true randomness; new walk frames; a notice before a whip that already reaches; a notice beat for the boss.
- **Tracked in:** [#240](https://github.com/jlogicgames/edgard_in_kimeria/issues/240)

## D174. The forest boss becomes an ancient treant at twice the size, with drawn attacks and a platform lift ([#699](https://github.com/jlogicgames/edgard_in_kimeria/issues/699), 2026-12-01, amends D4, D13, D157)

- **Status:** The card (docs/BOSS.md, "The treant, its attack frames and the platform lift") was decided by the author on
  2026-12-01, who took every recommended answer: size C, the boss's own hue, the lift on its own clock. The frames were shown
  to the author the same day and accepted as the base for the code. Built the same day. On 2026-12-01 the author completed
  the game in full and accepted the frames, the animations, the lift, the fight and the sounds (the platform was not stated).
- **Decision:**
  - **The look.** The boss is an ancient treant built on colingx's Root Imp (pixel version, credited in
    `THIRD_PARTY_NOTICES.md`, #189), reduced to 0.8 and to the project palette by `tools/treant_seed.py` from the author's
    local copy, then kept as the hand-editable grid `art/objects/enemy/boss.grid`. No pack file is committed, attached or
    linked. 96 x 96 frames facing right, the feet on row 95; the figure is 45 x 77 px with its antlers, its body box
    `rect(25, 50, 24, 46)` (today's was 18 x 28). The antlers and arm twigs are in no box.
  - **Colour: the boss's own hue.** Bark in wine-umber (`1e0e12` to `965238`), apart from the decor trunks' orange-brown;
    the core and the eyes in the blow's yellow-green (`4e5200`, `8a8e00`, `b8bc00`, `e6ea7a`, D157). The hurt core turns
    the danger family's reds. Lit by the moon from above only (as the hero, D168): its twigs are one pixel thick, so a rim on
    three sides painted them pale from end to end.
  - **Drawn attacks** (replaces D157's held poses): the sweep crouches low and swings a flat trail at the knees; the counter
    draws the arm back (the eyes white) and swings the pack's tall crescent; the rocks are two stamps a rock; the roots plunge
    the arm twigs into the soil; the blow flares the core to white; the lift rears up. The throne is the husk of the death
    clip, one eye smouldering; the death ends as that husk. A row of the sheet is kept empty for #713's summon (D175).
  - **Reach (D13).** The sweep reaches 15 px past the body, as the axe did, so the hero's sword (22 px) still outreaches it.
    The counter's crescent reaches 28 px past the body (the axe 15) and over the head: a hero bouncing on the head during the
    counter is caught. The counter warning and the escape allowance are unchanged (1.35 s).
  - **The stomp (D4)** is unchanged: the body is 46 px high, under a jump's 72 px, and the hero still jumps over it.
  - **The blow** kills in its own dome, 96 x 40 (the beetle's 80 x 32 before), 36 px past the body's side; it is chosen with the hero at
    most 56 px (was 48). The arena must hold 96 px between the protected spans.
  - **The platform lift, a fourth special.** The four platforms of the boss room (ids 100-103) are now `BossLift` objects in
    `SpawnPoints`, drawn from the same tiles as before. Ready 10 s after the wake and 10 s after the platforms are back down,
    and 3 s after the last special as every special, it comes first when the hero stands on the floor; never while they are
    up. Wind-up 0.6 s (`TrapWarnings.BOSS_LIFT_WARNING_SECONDS`, twice with the assist), `boss_lift_call`; then the
    platforms rise 32 px in 0.5 s, hold 6 s and come down in 0.5 s; each move shakes the screen (`LEVER_AMPLITUDE_PX`, off
    with the option, D62), drops one wide burst of ceiling grit over the room and plays `wall_rumble` for the move and
    `grit_fall`, as the wall door (#239). The boss fights on while they are up; the lift is poised (one hit, no counter). A
    hero standing on a platform is carried up. Raised, the low platforms are 96 px over the floor and out of a jump's reach.
    A death resets them with the room; the boss's defeat lets raised ones down.
  - **A special waits for a swing to end**, as it waits for a landing: a hero locked in his 0.5 s swing (D169) could not leave
    a blow chosen under it, and the bigger dome made that the scripted hero's death.
  - **Sounds.** `boss_sweep` and `boss_sweep_counter` are re-voiced from an axe whoosh to a branch: the same whoosh with the
    leaves of the arm twigs rustling and the limb creaking (seeds 7120-7123); `boss_lift_call` is new (seed 7908).
- **The derived sheet in a public repository:** the author accepts the risk (2026-12-01). The pack's terms allow editing for a
  game and forbid sharing the source assets; they do not say whether a reduced, retouched sheet may be public. The reduced,
  recoloured grid and `Boss.png` stay in this repository; no original pack file is committed, attached or linked, and the
  seeder needs the author's local copy. If colingx objects, the sheet is withdrawn.
- **Changed tests:** `BossCombatTest` places the hero against the body instead of the frame (the body is 25 px into the 96
  px frame, it was 7 into the 48 px one); its sheet-row test reads the new rows. `BossSpecialsTest`: the blow's reach 40 to
  48 px and its top 32 to 40 px, the protected spans 39 to 47 px. `BossFxTest` measures the new dome. `BossFightRouteTest`:
  the scripted hero's distances grow with the body and the reach (sword 35.5 to 38.5, counter escape 44 to 60, blow escape
  by 8, too late 35 to 39) and the sword fight now meets the lift: 26.87 to 30.48 s (elixir 3.65 s, fireballs 10.55 s
  unchanged). No tolerance was widened. `tools/test_enemy_sprites.py` measures the new boxes on the new frames.
- **Rejected:** the pack at 1:1 (a body that cuts through the low platforms and can hardly be jumped); the red danger family
  (it loses the pack's look); the lift as one more slot of the special cycle.
- **Tracked in:** [#699](https://github.com/jlogicgames/edgard_in_kimeria/issues/699)

## D175. The forest boss summons three flying beetles ([#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713), 2026-12-01, amends D157, D145, D146)

- **Status:** The card (docs/BOSS.md, "Beetle summon") was approved by the author on 2026-12-01 and built the same day, after
  D174 was merged. Checked by automated tests. On 2026-12-01 the author completed the game in full and accepted the summon,
  its two sounds and its frames (the platform was not stated;
  [#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713)).
- **Decision (the author, 2026-12-01):** the summon is every **third** ready special, whatever the hero's place; **three**
  beetles; they come out of the air **under the ceiling**; **one threat at a time**: a beetle dives only while the boss walks,
  stands or recovers, and the boss starts no sweep during a dive.
- **As built:**
  - **Choice (amends D157).** After two specials chosen by place the next ready one is the summon. The platform lift is not
    counted and goes first when both are due. No special, the lift included, starts while a summoned beetle is alive, and
    the special clock stands still; it then runs its 3 s from zero.
  - **Wind-up** `TrapWarnings.BOSS_SUMMON_WARNING_SECONDS` 0.5 s (1.0 assisted), poised: three drawn frames (sheet row 9),
    `boss_summon_call`, specks gathering at the three places. The beetles come out after the sword of that frame, so a
    lethal hit cancels them, and wait while the hero is in one of the places.
  - **Beetles:** `FlyingBeetle` with a `BossSummon` owner, made with the boss and reused: nothing is allocated in play. They
    fly in at 160 px/s, give the met beetle's notice, then hover with the body's bottom 56 px over the surface under the hero,
    32 px apart (left, over him, right), following at 70 px/s; they hear him anywhere and never lose interest.
  - **They pass in front of one-way platforms (amends D145 and D146 for summoned beetles only);** a platform anywhere over
    the hero's head is shelter, and the dive line stays stopped by anything solid, one-way or moving.
  - **Fairness:** one dive at a time, 1.0 s after the last burst or kill; no commit when the burst anywhere along the line
    would reach the entrance or exit span (D59).
  - **Weapons** act as on the met beetle. The beetle stands before the boss in the room's objects, so a swing that reaches
    both bursts it (the hero dies, the boss takes no hit) and a fireball is spent on it.
  - **Ends:** after a death a dive under way finishes harmless; a retry has none; the boss's defeat drops the live ones in a
    puff; a body still lying crumbles at the next summon.
  - **Load check** (`BossArena.entryProblem`): each place inside the room and the view, clear of solids, platforms and the
    lifts' travel, above every platform, off the protected spans.
- **Contrast (the author, 2026-12-01):** `check_contrast.py` measures a summoned beetle where it hangs (over the floor and
  over each platform, at rest and raised, wherever a hero there draws it) and at its three entry places; the flight between
  them is not measured, as for a placed beetle's flight into its dive ends. All of them pass. After D176 took the rim off the
  monsters' sides, a sweep of the whole arena width at every hover height found 0.272 and 0.279 (limit 0.28) against the
  moon, 16 to 72 px right of the farthest place a beetle hangs at that height: it can only pass there for a moment, flying to
  a hero who jumps on to a raised high platform from the right. Rejected: changing the flight to avoid the spot, and
  brightening the beetle.
- **Changed tests:** `BossFightRouteTest`'s sword time 30.48 to **29.32 s** (the third special is now the summon; elixir
  3.65 s and fireballs 10.55 s unchanged). `AllocationBudgetTest`: the specials' scenario holds the summon counter at zero,
  the met beetle's skips the new `ARRIVE` state, and the summon has its own scenario. No tolerance was widened.
- **Rejected:** beetles that dive together (no safe answer on the floor); entry from the walls (the protected spans lie
  there); beetles that must be killed (the sword cannot reach them).
- **Tracked in:** [#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713)

## D176. Monsters take the moon rim on top edges only (2026-12-01, amends D92, D101, D117)

- **Status:** Accepted (author, 2026-12-01, from screenshots of the red mob, the bat and the yellow mob): "the moon rim is all
  around them; it should be on top only, and below only rarely, as on the hero". Built the same day.
- **Context:** D92 lights a sprite's up, left and right contour. On a monster this drew a pale outline round the whole figure,
  against the moon's direction. The hero (D168), the fairy, the wolf (D115) and the treant (D174) were already lit from above.
- **Decision:** every monster sheet and monster body takes the exporter's rim on edges with nothing above them
  (`moon_rim.UP_SIDE`): every sheet of `tools/enemy_sprites.py` and every `monster:` sheet of `tools/forest_trap_sprites.py`.
  Sides and underside keep their ink. Traps, objects and pickups keep D92's three sides.
- **Glints below, typed in the grid:** two sprites fell under the active floor with the top rim alone: the bat 0.276 (its
  `mid` frame) and the flying beetle 0.279 (`dive`). The bat's two lower wing tips in `mid` are `c4cfe8`; two belly pixels of
  the beetle's `dive` take the leg rose `9a6070`. The floor stays 0.28 and no other frame was touched.
- **Contrast (D76), worst outline, before to after:** bat 0.505 to 0.281, flying beetle 0.339 to 0.281, beetle 0.422 to
  0.318, snail 0.441 to 0.331, spider 0.364 to 0.350, yellow mob 0.654 to 0.346, red mob 0.392 after. The bat and the flying
  beetle are 0.001 over the floor: a new, darker background behind them will fail the gate.
- **Test:** `test_moon_rim.py` fails a monster sheet whose exporter rim lies under a pixel.

## D177. Dead branches and fallen trunks on the far trunks; mushrooms and sticks on the forest floor (2026-12-01, amends D108, D120)

- **Status:** Decided by the author, 2026-12-01: the far trunks after two rounds on mock-ups (no visible seam at a branch's
  root, the fallen trunks lit from above), then "build it in". The floor decor was asked for the same day and built to these
  rules. On 2026-12-01 the author looked at the result in the game and liked it (the platform was not stated;
  [#745](https://github.com/jlogicgames/edgard_in_kimeria/issues/745)).
- **Why:** the straight trunks of the mid layer read as plain posts, and the floor showed only a few bushes and fungi.
- **Decision:**
  - **Mid layer:** dead boughs, twigs and broken stubs grow from the trunks, and two fallen trunks lean on standing ones. A
    branch's root wears the bark of its trunk (the lit side on the right, the shadow side on the left), so no seam shows.
    Everything is lit from the moon, up and to the right; the leaf clusters stay in front, and no added bark takes a leaf key
    inside a `leaves` box, so the wind glints only on leaves (the baked spots did not change).
  - **Floor decor:** four mushrooms and four sticks, each also mirrored, one still frame each, in the scenery tile layer
    `floor-decor` (factor 1): behind the play tiles, every object and the hero, so none can cover a trap.
  - **Never read as a danger:** decor tier (D76), no contour and no moon rim (every trap and pickup has one), no red, violet,
    lime or honey; no tuft of three caps (the honey fungus family and its look-alike). Mushrooms keep 64 px from the fungi and
    the healer's mushroom, sticks 64 px from the root traps, every piece 16 px from any other gameplay object near its floor,
    and none lies under anything that falls.
  - **Only against the dark:** no piece stands on a floor above y 224, where the lit sky or the moon is behind it.
  - **Placement is a rule, not a list:** `tools/floor_decor.py` lays one typed pattern along every static floor and skips the
    places that are not free; a changed room gets its decor at the next `python3 tools/parallax_game.py`.
- **Art:** shapes adapted from [Forest Tileset by Arcade Island](https://arcadeisland.itch.io/forest) (the author's choice),
  recoloured to the layer and decor palettes and relit; terms and credit in
  [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md). The pack's own files are not kept in the repository: the grids
  `art/parallax/forest/mid.grid` and `floor.grid` are the sources from now on.
- **Measured** (`check_contrast.py`, every placement at every camera): floor decor outline at most 0.195, body 0.083 to
  0.198 (limits 0.20, and 0.08 to 0.20); every other sprite stays inside its tier. No limit changed.
- **Gates:** `validateContrast` (now also every floor piece), `validateParallax`, `validateWindSpots`, `validateSpriteArt`,
  `tools/test_floor_decor.py`, `tools/test_parallax_game.py` (the maps match the installer).
- **Rejected:** the pack's red and violet mushroom colours (danger and pickup colours); floor decor as `Decor` objects (about
  three hundred hand-placed objects for still pictures).
- **Tracked in:** [#745](https://github.com/jlogicgames/edgard_in_kimeria/issues/745)

## D178. Android: a registered, signed APK from GitHub Releases, outside Google Play ([#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623), 2026-12-01, amends D61)

- **Status:** Accepted by the author, 2026-12-01. The points under "Decided" are the author's own; the author accepted
  "Registration", "The app" and "Releases" the same day. The app and the release workflow are built ("Built" below).
  The key is made and the first tester pre-release, `android-v0.0.0-2026-12-01`, is published and was checked on a real
  phone (a Pixel 3a XL, Android 12); the registration is not done
  ([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
- **Why:** the author changed D61 on 2026-11-25: the game gets a native Android version that anyone can download and install
  by hand.

### Decided

- **No Google Play** (author, 2026-11-25): no Play Console account, store listing, AAB or store review. The iOS part of D61
  stays cancelled, and so does the standing device-check campaign
  ([#277](https://github.com/jlogicgames/edgard_in_kimeria/issues/277)). The real-phone check that #623 asks for is not part
  of that campaign.
- **Full screen from the first frame** (author, 2026-11-25): no status or navigation bar over the picture, without the player
  asking.
- **Landscape only** (author, 2026-11-25): the portrait strip and the rotate prompt
  ([D53](#d53-mobile-browser-portrait-strip-rotate-hint-fullscreen-wake-lock-home-screen-app),
  [D140](#d140-the-portrait-strip-shows-a-large-rotate-the-phone-prompt-493-2026-11-25)) are not used in the app. The browser
  version keeps them.
- **Distribution in GitHub Releases** (author, 2026-11-25).
- **Until the release the Android version is for testers only** (author, 2026-12-01): people who know how to install an
  APK by hand. Nobody else is expected to use it before then.
- **Minimum Android 8.0, API 26** (author, 2026-11-25).
- **The signing key is a repository secret** (author, 2026-11-25). The author keeps a backup of it outside GitHub.
- **The app is registered for Google's developer verification** (author, 2026-12-01), **as a business with a Polish NIP**
  (author, 2026-12-01).
- **The registration is in the Android Developer Console, not in Play Console** (author, 2026-12-01). A Play Console
  account can register apps distributed outside Google Play too
  ([FAQ](https://developer.android.com/developer-verification/guides/faq), read 2026-12-01) and was considered; the
  Android Developer Console is for distribution only outside the store.
- **Android versions are dated: `versionName` `0.0.0-yyyy-mm-dd`, `versionCode` `yyyymmddNN`** (author, 2026-12-01).
- **The business website for the registration is [jlogicsoftware.com](https://jlogicsoftware.com)** (author, 2026-12-01).

### Registration

- **What changes without it:** certified Android devices (Android 8 and newer) are to accept an unregistered app only through
  ADB or Google's "advanced flow" (developer mode, a restart, a one-day wait once). Enforcement started on 2026-09-30 for
  participating stores in Brazil, Indonesia, Singapore and Thailand; Google's FAQ (updated 2026-07-15) says it does not
  yet cover an APK installed directly, and the global rollout is announced for 2027
  ([developer verification](https://developer.android.com/developer-verification),
  [FAQ](https://developer.android.com/developer-verification/guides/faq); read 2026-12-01, tracked in
  [#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
- **Account:** a *full distribution* account in the Android Developer Console, of the organization type. It needs:
  - a D-U-N-S number from Dun & Bradstreet (mandatory; free; up to 30 days, so it is requested first);
  - the registration extract: from CEIDG for a sole proprietorship, from KRS for a company (a NIP certificate is not on
    Google's list of documents for Poland), and a government photo ID of the authorized representative;
  - the organization's website (jlogicsoftware.com), verified in Google Search Console;
  - a contact email address and phone number confirmed by one-time codes, and a 25 USD fee.

  Sources, read 2026-12-01: [account types](https://support.google.com/android-developer-console/answer/16641046),
  [required information](https://support.google.com/android-developer-console/answer/16640818),
  [documents for Poland](https://support.google.com/android-developer-console/answer/16501669?co=GENIE.CountryCode%3DPL),
  [full distribution](https://developer.android.com/developer-verification/guides/full-distribution). No page names a sole
  proprietorship; that it qualifies is read from the CEIDG extract being accepted for organizations.
- **Rejected:** the free *limited distribution* account. It allows 50 authorized devices at a time, each added by the
  developer in the console, and the APK is for anyone
  ([limited accounts](https://support.google.com/android-developer-console/answer/17131204)).
- **Who does it:** the author, personally; no account data, tax number or identity document goes into the repository or
  through an agent.
- **What is registered:** the package name and the SHA-256 fingerprint of the release key. The console asks to prove the key
  by signing an APK that carries a snippet it provides (documented for a package name already in use).
- **When:** before the first public release, so that download already installs after the global rollout. Tester builds do
  not wait for it: their testers install them by hand, and where Google's check applies, through ADB or the advanced flow.
  The D-U-N-S number is requested early enough for its 30 days.

### The app

- **Module:** `android` (libGDX `AndroidApplication`) next to `core`, `lwjgl3` and `web`, sharing `core` and `assets/`, with
  `gdx-controllers-android`. The root build applies `java-library` to every subproject today, so `android` is excluded
  from that and `google()` is added to the repositories. `local.properties` is ignored by git.
- **Identity:** package name `com.jlogicsoftware.kimeria`, label "Edgard in Kimeria", icon made from the web app's 512 px
  icon. The package name cannot change after registration and the first release. A debug build adds the suffix `.debug`, so
  it installs beside the release.
- **SDK levels:** `minSdk` 26, `compileSdk` and `targetSdk` 36 (Android 15 refuses to install a target below 24). No
  permission is requested, internet access included.
- **Full screen:** immersive sticky mode, set at launch and again when the window regains focus; an edge swipe shows the
  bars for a moment. `screenOrientation="sensorLandscape"` and `appCategory="game"`: Android 16 ignores orientation limits
  on large screens, and games are exempt.
- **Display cutout:** a target of 35 or higher draws under the cutout whatever mode the app asks for, so the layout keeps
  the picture and the touch controls inside the safe insets. What lies under the cutout is empty margin.
- **Screen density:** the launcher passes a `DisplayControl` with `available()` false and `pixelRatio()` equal to the screen
  density. The "Display" item stays hidden, and the text size rule
  ([D137](#d137-text-has-a-minimum-size-on-the-screen-and-the-d61-scope-is-clarified-491-2026-11-24)) and the pause
  button's finger-sized hit circle work as in the browser. Without it the ratio would be 1.
- **System Back** (button or gesture) does what Esc does: it pauses a level or a healer scene, skips the intro and goes one
  screen back in the menus; on the main menu it only moves the selection to Exit. It never closes the app by itself. Android
  16 with this target no longer sends the Back key, so the app registers the new back callback on API 33 and newer and
  catches the key below it. One press acts once, also from a gamepad whose B arrives as Back too.
- **Persistence:** libGDX Preferences under the same name and keys (`Settings`, `SavedProgress`): options and the level-only
  save survive a restart and an update signed with the same key.
- **Leaving and returning:** [D164](#d164-leaving-the-game-pauses-a-running-level-2026-11-28) applies unchanged. The screen
  stays on while the game is in front. Textures built at run time from a `Pixmap` (`effects.Shaders`, `effects.SoftDot`)
  are not restored by libGDX after a lost graphics context, so a return to the app must rebuild them.
- **Other:** the Exit item stays; debug mode is off in a release build; screen shake is on by default, as on the desktop.

### Releases

- **Version:** `versionName` is `0.0.0-yyyy-mm-dd`, the release date; a second release on the same day adds `.2`, the next
  `.3`. This is valid [SemVer 2.0.0](https://semver.org/spec/v2.0.0.html): the date is a pre-release identifier, so the
  zero-padded dates sort in time order and the `.2` sorts after the plain date. Android compares only `versionCode`, which
  is `yyyymmddNN` (`NN` is 01 for the first release of the day, then 02), below Google's ceiling of 2100000000, so every
  later release installs over an earlier one.
- **Trigger:** a pushed tag `android-v<versionName>`, for example `android-v0.0.0-2026-12-01`.
- **Artifact:** one APK for all processor types, `edgard-in-kimeria-<version>.apk`, attached to the GitHub Release of the tag.
- **Signing:** the secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and
  `ANDROID_KEY_PASSWORD`. The workflow fails when one is absent; it never publishes an unsigned or debug-signed APK. Tester
  builds are signed with the same key, so each one, and the public release after them, installs over the last and keeps the
  save. Losing the key means players must uninstall before updating, and the package name's registration depends on it.
- **Built (2026-12-01):** `.github/workflows/release-android.yml` runs on a pushed tag `android-v*` and nothing else.
  - It fails, before any SDK or Python setup, unless the tag is `android-v0.0.0-yyyy-mm-dd` (optionally `.2` to `.99`) with a
    real calendar date no later than tomorrow UTC, its `versionCode` is greater than that of every other `android-v*` tag
    (so each release installs over the last), and the tagged commit is on `main`. The build checks the date too. Pushing the
    tag again for a release that already exists adds the files to it (`gh release upload --clobber`) instead of failing.
  - It fails, naming them, when one of the four secrets is empty. Locally the same holds: `:android:assembleRelease` fails
    when `ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` or `ANDROID_KEY_PASSWORD` is missing, so
    no unsigned or debug-signed release APK is made. By design every task that compiles the release variant (`build`,
    `check`, lint, the release unit tests) needs the key too, and `ANDROID_KEYSTORE_FILE` must be an absolute path.
  - It builds with the gates of a release, checks the signature with `apksigner`, and attaches `edgard-in-kimeria-<version>.apk`
    and its `.sha256` to a GitHub Release marked **pre-release** (testers only until the public release). The notes give the
    version, the APK's SHA-256, the signing certificate's SHA-256 and how to install. The keystore is deleted from the
    runner at the end, whatever happened.
  - The key is made once by the author with `tools/android_release_key.sh` (PKCS12, RSA 4096, alias `kimeria`, 100 years,
    owner `CN=Edgard in Kimeria, O=jlogicsoftware`, no personal data): it never overwrites a key, takes the password at a
    prompt, sets the four secrets (`ANDROID_KEY_PASSWORD` equals the store password, as PKCS12 needs) and prints the
    fingerprint to register, in the form of the release notes (apksigner's lowercase hex, no colons; keytool's own output is
    normalised). Steps: [DEVELOPMENT.md](DEVELOPMENT.md#releasing-the-android-app).
  - The public release will drop the pre-release flag; that change is made when it is decided
    ([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
- **Tracked in:** [#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623) (built), [#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765) (open items)

### Built (2026-12-01)

The `android` module builds a debug APK from `core` and `assets/` ([DEVELOPMENT.md](DEVELOPMENT.md#android-app)). How the
points above are met where the text does not say, and what was added:

- **Module and tools:** Android Gradle plugin 9.5.3 with Gradle 9.7.1 and build tools 36.0.0 (the plugin's
  [compatibility table](https://developer.android.com/build/releases/gradle-plugin) asks for Gradle 9.6 or newer).
  `settings.gradle.kts` includes the module only on request (`-PwithAndroid`: `./gradlew :android:assembleDebug
  -PwithAndroid`), because CI runners have an SDK and the desktop, web and check workflows must not depend on the Android
  plugin; asked for without an SDK, the build fails and says so. The plugin's `jlink` step fails on GraalVM 25, so the APK is built with another JDK (Temurin).
- **Java library desugaring** is on (`desugar_jdk_libs`): `core` calls `Stream.toList`, which Android has only from 14.
- **No permission:** the one `androidx.core` declares for itself is removed from the manifest.
- **System Back:** libGDX registers the system's callback (API 33 and newer) when the launcher catches `Keys.BACK`, and
  reports Back as that key on every version; `core` reads it as Esc (`input.SystemBack`, `GameContext.systemBackPressed`).
  A Back that comes while the pad's B is down, or within 0.25 s after, is that press of B. A hardware keyboard's Esc is
  caught too, or Android would send it again as Back. The launcher also sets an empty input processor: without one the
  Android backend never reports a key as just pressed, Back included (found on the emulator).
- **Cutout:** the launcher passes the insets through `DisplayControl`; the game reads them every frame, because turning the
  phone to the other landscape moves the cutout without resizing the window.
- **Leaving:** losing window focus pauses too (the notification shade, another app beside the game), as D164 has it on the
  desktop and the web.
- **Back swipe and the controls:** during a level the system's edge gestures are excluded over the stick and the three
  buttons, from the window edge, so a thumb there never pauses play
  ([gesture navigation](https://developer.android.com/develop/ui/views/touch-and-input/gestures/gesturenav)). The
  200 dp per edge limit does not apply while the navigation bar is hidden stickily
  ([`View.setSystemGestureExclusionRects`](https://developer.android.com/reference/android/view/View#setSystemGestureExclusionRects(java.util.List%3Candroid.graphics.Rect%3E))).
- **One window:** `resizeableActivity="false"`, so there is no split screen or free-form window and the portrait layout
  does not appear. On large screens (smallest width 600 dp or more) Android 12 and newer allow split screen anyway, in a
  compatibility mode
  ([multi-window](https://developer.android.com/develop/ui/views/layout/support-multi-window-mode), read 2026-12-01).
- **Lost graphics context:** instead of rebuilding on return, the textures made from a `Pixmap` keep it and are managed
  (`effects.KeptPixmapTexture`), so libGDX uploads them again with the others. On Android, a game built again in the same
  process drops the cached textures and shaders of the old one; the desktop and the web keep theirs. The activity handles every configuration change itself and has one
  instance.
- **Debug mode** is on in a debug build, as in the other development builds, and off in a release build.
- **Version:** a build is dated today, first of the day, unless `-PandroidVersionName=` says otherwise; `versionCode`
  follows from the name (`-PandroidVersionCode=`, if also given, must match it).
- **Seen on the emulator, no rule added:** flipping the phone to the other landscape takes the window's focus for a moment,
  so it pauses a running level.
- **Release workflow:** see "Releases" above. Its first run, with the real key, published
  [`android-v0.0.0-2026-12-01`](https://github.com/jlogicgames/edgard_in_kimeria/releases/tag/android-v0.0.0-2026-12-01)
  ([#623](https://github.com/jlogicgames/edgard_in_kimeria/issues/623)).
- **Left at Android's default, not decided:** automatic backup is on (`allowBackup` is not set), so the system may restore
  the save and the options after a reinstall; to be settled before the first public release
  ([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
- **Checked on 2026-12-01** on an API 36 emulator with 16 KB pages, the excluded edge areas included, and on a real Pixel 3a XL
  (Android 12) with the downloaded tester APK; Android 8, a large screen and a gamepad are not checked yet ([#765](https://github.com/jlogicgames/edgard_in_kimeria/issues/765)).
- **Update (2026-12-04, playtest 3, [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774), [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04)):** the author decided to add F-Droid as an extra channel next to GitHub Releases; this decision stays. The code is licensed under the Apache License 2.0, and how the F-Droid signature relates to the registration above is settled in #774.

## D179. On a ladder an analog stick lets go only when it points sideways ([#750](https://github.com/jlogicgames/edgard_in_kimeria/issues/750), 2026-12-01, amends D28)

- **Status:** Accepted by the author, 2026-12-01 (let go only on a clear sideways lean). The 30 degree figure is the build's
  choice, the mirror of the 60 degree interaction rule of [D126](#d126-up-and-down-interact-no-two-button-chords-548-2026-11-22);
  not yet judged on a phone ([#750](https://github.com/jlogicgames/edgard_in_kimeria/issues/750)).
- **Why:** on a phone the two-hive room could not be passed (author, 2026-12-01). Any stick past the horizontal dead zone
  (13.2 units) let go of a ladder, so a climb survived only about 17 degrees either side of straight up, less beyond the rim.
- **Decision:** while attached, the touch stick and the gamepad's analog stick let go only when they are past the horizontal
  dead zone **and** within 30 degrees of horizontal. Any steeper lean keeps the grip: the hero stays on the rungs, neither
  moves sideways nor turns, and climbs when the vertical is past its dead zone. The touch angle is read from the finger, not
  from the knob clipped at the rim. Keyboard and D-pad Left/Right let go as before.
- **Unchanged:** a jump off still takes the held direction, so a leaning stick carries the hero that way; a ladder is taken
  as before; a stick still leaning at either end of the ladder walks him that way; the interaction angle (D126).
- **No hysteresis:** letting go is a single event, so there is no state that could chatter.
- **Rejected:** a wider horizontal dead zone (still a strip that a far finger leaves, and it dulls walking).
- **Tests:** `DirectionalActionsTest` (both sides of the angle, touch and gamepad, both handedness, the `forest-1-hive` ladder).

## D180. `forest-entry` loses its second Bat: no jump over pit 2 can meet a monster ([#716](https://github.com/jlogicgames/edgard_in_kimeria/issues/716), 2026-12-01, amends D105, D128, D166)

- **Status:** Decided by the author, 2026-12-01. Not yet judged in play ([#716](https://github.com/jlogicgames/edgard_in_kimeria/issues/716)).
- **Why:** the author asked on 2026-11-29 that no take-off over pit 2 meet Bat 43. Moving its patrol cannot do that inside the
  room (D166). With the leg-hold removed from a scripted sweep, floor take-offs from x 513 to 536 hit it at some phases.
- **Decision:** Bat 43 (id 43) is removed from `forest-2.tmx`. After pit 2 the way to the exit is free.
- **Tried first:** the author first chose a longer room. Maps widened by 80 to 160 px moved every later room against the
  parallax background: each width failed the contrast gate (trunks, crowns, a Bat and a flying beetle) and the foreground
  gate in `forest-entry`. Nothing of it was kept.
- **Measured:** the mastered route 6.02 to **5.45 s**; three beats (`yellowmob@192, bat-enemy@352, leg-hold@496`), 1.82 s per
  beat (D105: 1.5 to 4.0); all coins 12.97 to 12.40 s; collection return 5.45 s, unchanged. The card said 9.90 s for all
  coins; the map with the Bat measured 12.97 s on the same day, so that figure was out of date.
- **Changed test:** `theExitIsReachedSafelyPastBat43AtEveryBatPhase` is replaced by
  `RoomReplayTest.noMonsterReachesTheSecondPitOrTheFloorBehindIt` (no monster of the room comes past x 496 in 40 s); the
  beat-time pin `ENTRY_S` follows the measurement, with the same 0.1 s margin. `RoomTest`'s collection-return case now keeps
  Bat 41 and defeats the YellowMob (it kept the removed Bat before) and counts one monster after the room is reset, not two.
- **Rejected:** moving pit 2 and the leg-hold left (by estimate it needs more room than the leg-hold's pocket leaves);
  keeping the Bat.

## D181. A zone message can name its own height, so it hides no ledge, wall or lever ([#726](https://github.com/jlogicgames/edgard_in_kimeria/issues/726), 2026-12-01, amends D33)

- **Status:** Implemented; the author's choice between moving the zones and changing the anchor rule was left to the agent
  in the issue. Desktop, web and phone checks of the running game are still open on the issue.
- **Found:** the zone message hangs 45 % down its zone (y 165.6 in a 368 px room), two lines to about y 210. In
  `forest-0-ladder` (ledge at y 176), `forest-0-wall` (the wall's top at y 208), `forest-0-platform` (ledge at y 192) and
  `forest-1-lever` (lever trigger at y 176, ledges at y 192) that band lay over the object the message teaches.
- **Why not move or shrink the zones:** a zone must hold the hero at every standing place in the room, floor to ceiling
  (`LadderLessonTest`, `WallLessonTest`, `PlatformLessonTest`, `Forest1LeverLessonTest`); a shorter one fails them, and the
  loader refuses a zone that leaves its room.
- **Decision:** a `Hint` object takes an optional float property `textY`, the world y of the message's top. Without it the
  anchor is unchanged (45 %). `textY` is 112 on `forest-0-ladder-climb`, `-ladder-exit`, `-wall-pass`, `-platform-ride`,
  `-stone-throw` and `forest-1-lever-both`: two lines end at about y 160, 16 px over the lowest ledge. Text, zones' bounds,
  dwell, linger, the 24 px gap and both font tiers are untouched.
- **Gate:** `tools/check_tiled_links.py` (`check_hint_text`) measures a 400 x 48 px box from each message's anchor against
  levers, wall switches, ledges and platforms whose top is at y 96 or lower; before the change it found 8 overlaps, after
  it none.
- **Not covered:** a ladder or a pillar that runs to the ceiling (the ladder of `forest-0-ladder`, the stump of
  `forest-0-stone`) cannot be cleared by lifting the text; it needs the text moved sideways or narrowed, which is not decided.

## D182. The catch-up margin is for a hero who stands, not one at a jump's apex ([#725](https://github.com/jlogicgames/edgard_in_kimeria/issues/725), 2026-12-01, amends D166, D167)

- **Cause:** `CollisionUtils` adds a 24 px margin to the one-way platform test when the body's vertical speed is under 20 px/s,
  for a rider whose platform sinks away. A jump's apex has a speed under 20 px/s for a frame or two as well, so a platform whose top
  lay up to 24 px below the hero's feet pulled him down onto it in one frame (seen in `forest-walls`, `forest-1-escalators` and
  `forest-1-climb`). D167 had switched the margin off only after a bumped head.
- **Rule:** `Player.catchesUpToPlatforms()` is true only while he is on the ground (and has not bumped his head since): a body in the
  air never gets the margin. A rider keeps `onGround` every frame, so the sinking platform, the lifts and a step off a ledge behave as
  before; a landing from a fall (speed over 20 px/s) never had it. Reach upward is unchanged (the margin only ever pulled down).
  `LowCeilingJumpTest.aJumpTurnsAtItsApexWithoutSnappingOntoAPlatformBelow` pins it at 60, 30 and 144 Hz; the lift scenes of
  `EscalatorSurfaceTest` and `AllocationBudgetTest` now start the hero standing, as a rider is.
- **Measured consequence (accepted by the author, 2026-12-01):** the snap was a free shortcut, so routes that land from an apex are
  slower, none by more than 0.6 s, none beyond D105 or D19: `forest-walls` 5.28 → **5.65 s** (late-leap death 3.47 → 3.83 s, the
  RedMob reached at 4.72 s, was 4.35); `forest-1-tree` rotten column 3.42 → **3.97 s**, each 64 px hop 0.45 → **0.63 s**;
  `forest-ridge` with the assist 7.98 → **7.80 s** (faster). The ridge sweeps move by a few runs of 121 or 81 (`ForestRidgeTest`: without the
  assist 87 bitten of 121 for a walk with no stop, was 92; 23/18/19/21 on a walk with pauses, was 22/19/21/19; with it 21/20/22/18 after a
  leave-and-wait, was 23/18/21/19; 27/14/16/24 and 27/14/17/23 on the back-end walks, was 26/15/18/22).
- **A rule relaxed, for the author's eye:** the 64 px hop between rotten branches no longer fits inside the 0.5 s warning (0.63 s). It
  only matters to a hero who misses and falls back, who finds the branch he left gone; a hero who lands always had the next branch
  fresh, and every branch he left still falls behind him (`TreeClimbTest`). The test now allows 0.7 s; `docs/TRAPS.md` says 0.63 s.

## D183. After repeated deaths in the boss fight without the elixir the healer offers the way back ([#763](https://github.com/jlogicgames/edgard_in_kimeria/issues/763), 2026-12-02, amends D26)

- **Cause:** choosing "fight without the elixir" commits the encounter (`Level.commitBossEncounter`, `fightCommitted`): the pre-boss
  healer and every way back are gone until the guardian falls. A player who cannot beat him without the elixir could only restart the
  whole game or the level (author, 2026-12-02: "in the boss room a player can die without limit").
- **Count:** deaths in the committed fight while the elixir is not drunk (`Level.playerDied`, in the boss room only; a hit and a pit
  alike). Deaths on the way to the boss are ordinary retries and never counted; deaths with the elixir are never counted.
  `world.BossRetryOffers` holds the count and the schedule; it is run state of the `Level`, never saved (no `SavedProgress` change).
- **Offer:** the death that reaches the count opens the healer where the first-death line opens (D81): at the black of the death fade
  after the room is rebuilt (on the rebuild frame after a pit), through `HealerDialogue.Kind.BOSS_RETRY`. Two healer lines
  (`HEALER_RETRY_WEAK`: the guardian is strong, Edgard weak, but the elixir will even the scales; `HEALER_RETRY_GATHER`: go back and
  gather what is missing, he will brew it, the forest will lie as Edgard first found it) and two choices (`HEALER_RETRY_GO_BACK` "Go back
  and gather", `HEALER_RETRY_FIGHT_ON` "Fight on") with exactly the navigation of the pre-boss choices (fresh press, navigation wins over
  confirmation, a tap picks, held input suppressed, Esc pauses). EN text approved by the author in chat, 2026-12-02; uk, pl, de and be
  follow the tale voice (the two buttons are labels, listed beside `HEALER_RETURN`, `HEALER_BREW`, `HEALER_FIGHT`).
- **Schedule:** the first offer after the 10th death. "Fight on" keeps the lock; the next offer comes after 15 more deaths counted from
  the refusal, then 20, then 25, +5 each time, never stopping (`BossRetryOffers.deathsForNextOffer`).
- **Acceptance (amends D26 for this one return only):** `Level.returnAfterBossRetryOffer` lifts the fight lock (`fightCommitted =
  false`) and returns Edgard to the first room like `returnForCollection` (a fresh hero, camera relocated, no save written), but first
  rebuilds every room's mutable world as authored: each secured `Visit` keeps only its set of defeated monsters; its surviving-enemy
  objects, trap snapshots and mutable-object snapshots (falling and vanished platforms, moving platforms, doors and walls, levers' torches,
  ladders, explosive traps, carried objects) are dropped, so the rooms spawn as the map describes them. Kept: the loot already secured
  (collected coin and ingredient identities stay collected, the coin count, the inventory, spent ingredients are not paid twice, fireball
  stock and refill identities) and the monsters already killed. The boss and its room reset as on any retry. A collapsed platform 115 no
  longer hides Mushroom 95 after this return; every other return (the pre-boss healer's) still keeps the world as played (D26).
- **After it:** Edgard walks forward through the usual pre-boss healer meeting (a returning visit); fighting again without the elixir
  starts the count and the schedule again from 10. The counter and schedule also start again on brewing the elixir, on Restart Level, on
  New Game and on leaving the run or the level (a new `Level`).
- **`HEALER_OFFER` reworded (on the author's instruction, 2026-12-02):** its last clause said "once you meet him, no road leads back",
  which this offer contradicts. It now reads "once you meet him, the road back is hard to open" (not an absolute "no road"), in all five
  catalogs. The longer wording first tried ("... unless the night takes you many times over") took four lines in uk, pl, de and be
  (German 3.4 lines wide against the 2.84 the three-line rule allows at 20 px), so it was cut rather than the D142 test relaxed: the
  clause is short, and the German first sentence ends "was dir entging" (it was "was du übersehen hast", same meaning). Every language
  takes at most three lines at both text tiers (`HealerDialogueTest`, `LocalizationLayoutTest`, `TextMinimumSizeTest`; no test or
  threshold changed, the four-line pins are as before). `HEALER_RETRY_WEAK` now opens with Edgard's name ("Edgard, the guardian is
  strong, and you are still weak. ..."), as `HEALER_FIRST_DEATH` does: the healer addresses Edgard by name at the start of a scene
  (`docs/TEXT_STYLE.md`). The button label "Go back and gather" is unchanged.
- **Not changed:** the elixir (it is still brewed only before the fight, D81 keeps it through retries), the first-death line, the saved
  progress.
- **Update (2026-12-02, #369):** the author, a native speaker of uk, pl, de and be, accepted the uk, pl, de and be catalogs; #369 (native-speaker
  review) closes. The "native review pending" notes in the present-tense docs and the one allowlist entry tied to it are removed; the
  Belarusian `FIREBALL_STOCK_FULL` moved to the glossary form ("Запас агню поўны"), which the gate then required. The reworded
  `HEALER_OFFER` clause and the name-first `HEALER_RETRY_WEAK` were made on the author's instruction the same day. Older records above
  stay as written.
- **Tests:** `BossRetryOfferTest` (the schedule 10, then 15, 20, 25 from each refusal; no counting with the elixir or before the commit;
  reset on acceptance; the lock lifted; the collapsed platform restored while secured coins, the Bat and a killed monster stay; a door, a
  lift and a surviving monster back as authored), `KimeriaGameDeathTimingTest` (the real game loop: death 10 opens the offer under the
  black, "Fight on" and the 15 more, "Go back and gather", the walk to the healer again, Restart Level), `HealerDialogueTest`,
  `HealerDialogueViewTest`, `LocalizationLayoutTest`, `TextMinimumSizeTest`. The check in the running game (ten deaths, the offer, the
  refusal, fifteen more, the return with the loot kept; desktop, web and touch) is open in #763.

## D184. Third external playtest: findings and direction ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771) to [#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774), 2026-12-04, amends D133, D137, D41, D178)

- **Status:** Decided by the author, 2026-12-04 (answers to the questions of the triage); nothing is built yet. Record and analysis: [PLAYTEST_3.md](PLAYTEST_3.md).
- **Playtest:** one outside player (by the author's count the third person to play), the latest Android APK on a Samsung Galaxy phone, English text, written feedback in Russian, four remarks (F1 to F4). They played the `forest-0` tutorial up to the stone room and the room after it. Qualitative only; the phone model and the Android version were not recorded.
- **F1, the text cannot be read ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771)):** replace the font with one face for everything, **Liora Chip 10x12 (OFL-1.1, 12 px), chosen by the author, 2026-12-04**: no second and no smooth face; one size, 12, for the small roles and the zone message, 24 for the title and the story. QuestSquare is small for its em box (capital H 7 px at 16), thin (one unit strokes with stencil gaps) and baked off its own 15 px grid; D137's 11 CSS px minimum counts the em box and passes. NanoPlus reads better in English (two-pixel strokes, capital 8 and x-height 6 at its 13 px) but lacks Ё, І and ў, draws Cyrillic д, г, р like Latin g, r, p, and is wider. A scan of 461 free pixel fonts (fontpixel.com, 2026-12-04) found 47 with full Cyrillic and Polish and German letters; Mona Bold was the other finalist. Liora Chip has capital 10, x-height 8, two-pixel strokes, true Cyrillic, and an average catalog string 313 px wide at 12 px (QuestSquare 255, 296, 324 at 16, 18, 20); its Reserved Font Name "Liora" means the baked files are named otherwise. It is shown on the author's Pixel before the full swap; D137 then measures capital height and stroke width in dp (built: [D185](#d185-one-font-liora-chip-for-all-text-and-the-minimum-is-measured-on-the-glyph-771-2026-12-04)). This is the second Android report of the same problem, after the Chrome playtest of 2026-11-19. No text-size option.
- **F2 and F3, the opening is too long ([#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773)):** the book opens as two spreads (four leaves) and play starts at once, and returns later in the game: "The tale so far" in the pause menu ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), agreed), the book at story beats ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), agreed with the beats as proposed: the book speaks for a place and its guardian, the healer for the moments between him and Edgard; the silent `forest-1` to `forest-2` seam gets the first spread), lore pages found in the world ([#777](https://github.com/jlogicgames/edgard_in_kimeria/issues/777), proposal); the author declined spreads in rest rooms and a one-line tale on the black of a level change; new lore needs approval; the start tale is cut into pieces of one or two screens told where each subject is first used, the thread staying with the first death (D81). Amends D133 (twelve leaves), D77 and D41 (nine lines before play). The opening half is built in [D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41); the start tale in pieces is [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), built in [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82). New or reworded text goes through D74, EN first, the author's approval, then all five catalogs.
- **F4, publish through F-Droid ([#774](https://github.com/jlogicgames/edgard_in_kimeria/issues/774)):** an extra channel next to GitHub Releases; D178 stays. The code is licensed under the Apache License 2.0 (author, 2026-12-04; the repository has no LICENSE file yet); the licence is stated in `LICENSE`, the README and a "Licence scope" section of THIRD_PARTY_NOTICES.md that excludes third-party material and lists the paths derived from Root Imp and Forest Tileset (added 2026-12-04, the author accepted the approach); those paths still need the creators' word, a redraw or the `NonFreeAssets` anti-feature; the fonts are CC0 or OFL ([#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)); nothing is submitted before the author approves it.
- **Verified:** nothing ticked; the report contradicts the real-phone text check of [#491](https://github.com/jlogicgames/edgard_in_kimeria/issues/491), which was accepted without a capture.
- **Not changed:** the controls, the rooms, the traps, the saves; no threshold or tolerance changed by this round.

## D185. One font, Liora Chip, for all text, and the minimum is measured on the glyph ([#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771), 2026-12-04, amends D70, D137, D133, D50)

- **Status:** Decided by the author, 2026-12-04 (the font, its two sizes, the hints at twice the size, the book at 24 px with its text re-cut in [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772)); built and tested in this change; shown on the author's Pixel (a debug build beside the release one) before the full swap. Not yet checked in the running game after the swap on the phone, the web build or the desktop: the boxes below tick in #771 when they are.
- **Why:** playtest 3 F1, the second Android report of unreadable text (after the Chrome playtest of 2026-11-19 that produced D137). D137's 11 CSS px minimum counted the em box, which QuestSquare leaves mostly empty: its 18 px body passed at 10.97 CSS px on a 390 px portrait phone with a capital of 4.9 CSS px and strokes of 0.6 (8 px and 1 px at one CSS px per unit). The rule passed while the text did not read.
- **The face:** Liora Chip 10x12 (Liora Chen, OFL-1.1, Reserved Font Name "Liora"), release `LioraChip10x12_261101.ttf`, kept unmodified in `assets/fonts/` with its licence text. Capital 10 px, x-height 8, strokes 2 px, true Cyrillic (д, г, р as Cyrillic; Ё, І, ў, ґ, ї, є present), every one of the 192 characters of the five catalogs (`validateLocalization`). Baked by `FontBaker` as `KimeriaChip-12` and `KimeriaChip-24` (whole multiples of the face's 12 px grid; the name has no "Liora", the OFL's Reserved Font Name rule). QuestSquare, NanoPlus and their baked files are removed. The baker sets the line height to 15 at 12 and 30 at 24 (the face's own is 16 and 32): 15 is the least that keeps the lowest descender off the next line's highest accent (measured on the baked glyphs: lowest 15, highest 1); a smaller line would touch Ą and Ę.
- **Sizes (`ui.FontSizes`):** 12 for the labels, body, dialogue, buttons and count; 24 for the title, the story, the rotate prompt and the map-authored zone message. **The author asked for the in-game hints twice as large (2026-12-04), so the zone message is 24 (it was 20).** The label above the hero stays 12: at 24 its stack of up to three lines crossed the hero's head by 4 to 20 px in `LadderLessonTest`. The hierarchy the three QuestSquare sizes drew is made by colour, frames and these two sizes. There is no text-size option.
- **D137 redone:** the two tiers (`Assets.setLargeText`, `textGeneration`, the `*_LARGE` sizes, `BOX_H_LARGE`, the wide Controls columns) are removed; the face cannot grow by a step smaller than its own size, and a phone below one CSS px per unit gets the same sizes, now with a glyph floor instead of a bigger em box. **Floors (`FontSizes.MIN_CAP_CSS_PX`, `MIN_STROKE_CSS_PX`):** capital height at least **6 CSS px** and stroke width at least **1.2 CSS px**, at every picture scale down to 0.6, which is exactly what the face gives there (10 and 2 times 0.6). Measured (`TextMinimumSizeTest`, read off the baked file): 390x844 portrait (0.609) capital 6.1, stroke 1.22; 844x390 landscape (0.995) 9.95 and 1.99; 844x330 with toolbars (0.917) 9.2 and 1.8. QuestSquare gave 4.9 and 0.6, 8.0 and 1.0, 7.3 and 0.9 at the same windows. No threshold is lowered: the old rule measured the em box, the new one the glyph, and the new one fails the old face on the portrait phone (`theOldFaceWouldFailOnThePortraitPhone`). The rotate prompt keeps its own strip scale (capital at least twice the floor).
- **Layouts refitted (five languages, no tolerance raised):** the zone message is 560 px wide (was 400) so the doubled text stays within two lines; its anchor is lifted by `HintLayout.ZONE_LIFT` = 10, the difference of the capitals (20 against 10), so the message grows upward only and its bottom edge, which the label is kept 24 px under (D33, D49, D50), stays where it was: `LadderLessonTest` kept its bound of 8 px (it measured 10 without the lift). The Controls table took the columns the large tier had, narrowed to fit the 12 px text (labels 112 px, hand cells 192 px, all five languages on one or two lines, eight rows end above the buttons): `ControlsViewTest`. The dialogue box keeps its size (four lines of 15 px = 60 px of its 86). `HealerDialogueTest` pins the spoken lines that fill all four lines: with the new face the two BLESSING lines of uk and be join the six that QuestSquare 18 had (measured 2026-12-04); every line still fits. `HintGeometry` and the other bounds are unchanged except the one font.
- **Overflow of the book, closed by [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772) ([D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)):** the story at 24 px is a third wider than QuestSquare 30, so twelve leaves of the book overflowed their 264 px page in uk, pl, de and be (en fit): uk 1, 8 and 10, pl 1 and 10, de 1, 8 and 10, be 1, 4, 8 and 10 (276 to 340 px). The author kept 24 and had the text re-cut: the opening is now four new leaves that all fit in five languages, and `IntroPagesTest` no longer pins an overflow list.
- **Allocation:** nothing per frame changed (fonts are fetched once in the constructors; `AllocationBudgetTest` passes).
- **Verified:** `./gradlew :core:test` (2313 tests) and `validateLocalization`; the debug build on the author's Pixel 3a XL (the menu drawn in the new face in the final build; the earlier proof build showed the other screens).


## D186. The opening is two spreads, then play starts at once ([#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772), 2026-12-04, amends D133, D77, D41)

- **Status:** Decided by the author, 2026-12-04 ([D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04), playtest 3 F2 and F3): the opening shrinks to two spreads (four leaves) and play starts at once; one spread was rejected because the player would learn too little of the world. The English text was approved by the author on 2026-12-04 as written. The uk, pl, de and be leaves are written in this change in each language's tale formulae (D133); the author's reading of them is the native review.
- **Why:** a third outside player (Android, English) found the introduction too long and said nobody likes to read long texts. The book had twelve leaves, 1336 EN characters and twelve presses before the first room, then the nine-line start tale (D41) before the first jump.
- **Text:** `INTRO_LEAF_1` to `INTRO_LEAF_4` in all five catalogs, one paragraph each, and the keys 5 to 12 are removed. Leaves 1 and 2 are the first spread (the kingdom and its king; the witch and her curse), leaves 3 and 4 the second (Edgard hearing of it and setting out; the meeting with the healer, and the frame closing: "the tale begins here"). EN: "Hear my tale of Kimeria. Beyond the dark woods lay a kingdom, ruled by Rufardus the Wise." / "When Kimeria drove out the witch L'Kardina, she cursed it: the sun ceased to shine, and the night had no end." / "Word of the endless night reached Edgard, a wandering warrior, and he set out to save the kingdom." / "On the road he met me, an old healer. All this was only the saying: the tale begins here." (89, 109, 98, 89 characters, 385 in all). **Kept:** Kimeria and Rufardus the Wise, L'Kardina and the curse of the sun, Edgard setting out to save the kingdom, the healer who tells the tale, the frame of the ending. **Left out of the book:** that a neighbouring land banished the witch, "fair beyond telling", "no king and no prince", the three gifts (thread, spark, fairy; told in the healer's pieces, [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), the thread with the first death, D81) and the line about cunning traps. No new lore: every fact is in [STORY.md](STORY.md) already.
- **Code:** `Msg` loses `INTRO_LEAF_5` to `_12`; `KimeriaGame.introLeaves` gives four leaves; `IntroScreen`, `IntroPages`, `IntroBook`, the skip hint and every skip key (D77, D118, [#534](https://github.com/jlogicgames/edgard_in_kimeria/issues/534)) are unchanged, and `forest-0` starts at once after the book as before. The opening still plays once per New Game and never on Continue (D133); the ending is unchanged.
- **Measured** (`IntroPagesTest`, the real 24 px metrics, five languages): every leaf fits its 264 px page; the lowest text ends at 270 px of 304 in German (leaf 2), 240 in the others (English 240, Ukrainian 240, Polish 240, Belarusian 240). The pinned list `OVERFLOW_UNTIL_772` is removed, so a catalog edit that overflows now fails the test; a second test fixes the count at four leaves in every catalog. The limit per leaf stays one or two paragraphs and 200 EN characters (the longest is 109). `AllocationBudgetTest.introBook` keeps its method (it repeats the four leaves to the same 480 pages). No threshold or tolerance changed.
- **Closes:** the overflow note of D185 and the matching notes in TEXT_STYLE.md, LOCALIZATION_VALIDATION.md and PLAYTEST_3.md (F1).
- **Checked in the running game, 2026-12-04:** the web build of `main` after the merge, in English, played from New Game by the agent in headless Chromium with a screenshot at each page: the two spreads read in order, the text fits every leaf and the skip hint stays, and the healer's start tale follows at once (it is unchanged until [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773)). The author saw those frames and accepted the opening. The desktop and Android builds and the uk, pl, de and be text on screen were not run by the agent; those languages are measured in `IntroPagesTest`.

## D187. The app icon is the Kimeria shield with the sun, on every platform ([#785](https://github.com/jlogicgames/edgard_in_kimeria/issues/785), 2026-12-04, amends D53)

- **Status:** Picture approved by the author, 2026-12-04 (the shield without the crown for the large sizes, from two candidates); built and tested in this change; the macOS `.app` image was built and macOS rendered its `.icns`. Not yet checked in the running game on a browser tab, a phone home screen, the Android launcher, the desktop dock and window, or a Windows/Linux installer ([#785](https://github.com/jlogicgames/edgard_in_kimeria/issues/785))
- **Why:** the author asked for the barbarian (the hero with his sword) to go: the icon, favicon and logo become the arms of Kimeria ("Kingdom arms" in `docs/ART_DIRECTION.md`, [#350](https://github.com/jlogicgames/edgard_in_kimeria/issues/350)), so the mark outside the game is the mark inside it. D53 had shipped the 32 px hero favicon enlarged on a dark square as a stand-in and left real icon art to the author; the desktop build had no icon at all (the window, the dock and the installers showed Java's).
- **The mark:** the arms' shield under the crown (24×28: ink contour, gold border, night-blue field, the sun with its eight rays), the same pixels as `art/heraldry/kimeria-arms.png` from row 8 down. **Why no crown:** it makes the picture 36 high on a square, so the shield and its sun shrink by a quarter, and the crown's jewels are 2 px at the sizes where it would show. **The 16 px favicon is the one size drawn by hand** (`art/icon/icon.grid`, frame `small`, the arms' own colours): the shield does not fit 16 px at scale 1, so the sun is a plain eight-ray star with one highlight pixel, which reads on a light and a dark tab. Every other icon is a whole-number nearest-neighbour scale of the arms' shield, never smoothed.
- **One source, scripted:** `tools/icon_sprites.py` writes every icon from `art/icon/icon.grid` and the arms and checks them (`--check`, gradle `validateIcons`, part of `:core:check` and of the desktop and web release builds; `tools/test_icon_sprites.py` pins the pixels). Web: `favicon.ico` (16, 32), `apple-touch-icon.png` (180, scale 5), `icon-512.png` (scale 12); `manifest.webmanifest` and `tools/check_web_release_artifact.py` are unchanged. Android takes `icon-512.png` as before (`StageIcon`). Desktop: the window icons `lwjgl3/src/main/resources/icons/icon-{16,32,64,128,256}.png` (set in `Lwjgl3Launcher`; macOS shows no window icon, so `run` passes `-Xdock:icon`) and the installers' `lwjgl3/packaging/kimeria.ico` (Windows), `kimeria.icns` (macOS, 16 to 1024 px) and `kimeria.png` (Linux), handed to `jpackage` through `--icon`. The desktop icons are transparent shields filling 87.5 % of the canvas.
- **Square tiles and Android's masks:** the web icons and the launcher art keep the dark square `#141418` (the launcher background is unchanged on purpose: the gold border and ink contour read against it, and it is the colour the old tile had). The shield is scaled smaller there (12 of 16 on the 512 tile) so that its top corners stay inside the circle of 66 of 72 units that Android's round mask always shows (`test_the_launcher_art_stays_inside_the_round_masks_safe_zone`: farthest opaque pixel 221 px against a limit of 234.7). Square and round masks were previewed clean.
- **Rejected:** the full arms with the crown on the large sizes (smaller shield for a detail that does not read below 64 px); the sun alone (the issue and the author asked for the shield).
- **Doc change:** the home-screen note of D53 ("the icons are the 32 px favicon enlarged") is superseded by this entry.

## D188. The start tale is cut into short pieces told in play ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), 2026-12-04, amends D41, D81, D82)

- **Status:** Accepted by the author, 2026-12-04: the card (the pieces, where each opens, the rules below) and the English texts were approved in [#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773) as written; built in this change; played by the author on desktop, 2026-12-04 (see "Played" below). The uk, pl, de and be texts are written in each language's tale formulae; the author, a native speaker, read all four and passed them on 2026-12-04. Follows [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04) (playtest 3 F3) and [D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41) (the opening, #772).
- **Why:** a third outside player found the introduction too long, and the start tale was the second long block before the first jump (nine lines, up to eighteen presses). The author asked for the arcade to start at once and for text in one or two screens, bit by bit, where each subject is first used.
- **Decision:** the nine-line start tale is replaced by three one-line pieces told in play; the thread is told on the first death. The pieces, their places and EN texts are the card in [HEALER.md](HEALER.md#short-tales-the-card-773-approved-by-the-author-2026-12-04-built); the author rules of 2026-12-04 hold:
  - **A piece never interrupts an action**, so it opens only on a change between rooms (or at the black of the first death), never inside a room.
  - **`forest-0` holds only the fairy** (told before the first room, where the start tale opened; she arrives with her twinkle when it closes); the farewell (four lines) is unchanged.
  - **The witch's traps** open on entering `forest-1-traps` (`forest-1` room 4 of 12, Tiled property `tale=witch` on that `Room` object); **the fire gift** on entering `forest-1-route` (room 9 of 12, `tale=fire`). `tale` is a room property, not an element (no registry row, [ROOM_CARDS.md](ROOM_CARDS.md)); a piece opens under the room change in `KimeriaGame.enterNextRoom`, never during a fall or a swing.
  - The pieces are spread out (room 4, room 9; the thread whenever the first death comes), and **the number of deaths does not matter**: the witch and the fire open whether or not he has died.
  - **Kinds:** `HealerDialogue.Kind.TALE_FAIRY`, `TALE_WITCH`, `TALE_FIRE` (one line each, keys `HEALER_TALE_FAIRY`, `HEALER_TALE_WITCH`, `HEALER_TALE_FIREGIFT`); `TUTORIAL_END` is unchanged; `FIRST_DEATH` now ties the thread (`HEALER_TALE_THREAD` is merged into `HEALER_FIRST_DEATH` and removed).
  - **Removed keys:** `HEALER_TALE_ROAD`, `EDGARD_TALE_NO_TIME`, `HEALER_TALE_FAIRIES`, `HEALER_TALE_LIFT`, `HEALER_TALE_THREAD`, `EDGARD_TALE_UNDERSTOOD`; the handles, the lift and the stone are taught by the rooms' own hints and play, and Edgard no longer answers in a start tale. The dialogue shows no thread until the first death is told, **in any conversation**: the pre-boss meeting, the victory scene and the boss-retry offer follow the same rule as the short pieces and the farewell (`HealerDialogue` factories and the pre-boss constructor take `firstDeathTold`, which `KimeriaGame` passes), so a player who never dies sees no thread there either. Author-decided 2026-12-04 (#773); an earlier draft of this change drew it whole in those three scenes always.
  - **The thread in the first pre-boss meeting (author-decided and text approved 2026-12-04):** a player who has not died by the boss would otherwise never hear what the thread is. If `firstDeathTold` is false, the first pre-boss meeting (not a return visit, not the paid scene) gets one more healer line, `HEALER_TALE_THREAD_BOSS`, right after Edgard's question and before the ingredient, payment or ready line: "Before you go in, Edgard, let me tie a silver thread about your wrist, and I will hold the other end. If the night swallows you, I will draw it, and you will rise again at the path's edge." The thread draws in on that line like on the first-death line (`HealerDialogue.tiesThread`, line index 2); it is whole after it, in the rest of the meeting and in the paid, victory and boss-retry scenes. Opening the meeting with the line sets `firstDeathTold` and saves it at once (D81's flag), so a death in the boss fight opens no first-death line; a player who died earlier gets no extra line. New key in Msg and the five catalogs; three lines of the text box in every language (`HealerDialogueTest`); the longest spoken line stays 199 characters (pl `HEALER_TALE_THREAD_BOSS` ties it), so the glyph map's room (`LINE_GLYPHS` 320) and every threshold are unchanged; the first drafts of the uk, de and be texts took four lines and were shortened to three. The author read the uk, pl, de and be texts (native review) and played the line (see "Played" below).
  - **The farewell's Edgard line reworded** (author-approved 2026-12-04): `EDGARD_TALE_READY` was "Forgive my haste, healer. Am I ready for the road, then?", which answered the removed `EDGARD_TALE_NO_TIME`; it is now "The kingdom still waits, healer. Am I ready for the road, then?" and rests on the kingdom the book already named. The other three farewell lines are unchanged.
- **Texts (EN):** fairy: "Listen, Edgard. I give you a fairy, one of the little lights the night could not put out. Reach for a thing, and she flies to it and lights it. Go on." Witch: "Edgard, you know the wicked witch's gifts by now: thorns that rise, branches that fall, stumps that burst. Her wood is full of them. Keep quick feet. Go on." Fire: "Edgard, the spark that leaps from your hand is my own fire. The sparks you find on the road are the same, but it is not endless. Spend it as you would your last bread." Thread (the first death): "I tied a silver thread about your wrist, Edgard, and I hold the other end. The night swallowed you, so I drew it, and you rise again at the path's edge. Go on." No new lore: every fact is in [STORY.md](STORY.md); the witch and fire pieces name the gift as one he already knows.
- **Amends:**
  - **D41:** the start tale of nine lines (six, then seven, eight and nine by the notes of #228, #340 and #338) is gone; the farewell, the pause and input rules and "never repeats" stand; "Saves: no new field" holds for the fairy piece and the farewell only.
  - **D81:** the thread is told on the first-death line, which is now three lines in all five languages (two before; pinned by `HealerDialogueTest`) and draws the thread in on the dialogue screen. Trigger, timing, once-per-run and the saved flag are unchanged.
  - **D82:** the twinkle and the guard against a replay are unchanged; the twinkle now follows the fairy piece instead of the start tale.
- **Saves, a change from the issue wording:** the issue put the told state in run state. The witch and the fire are told in `forest-1`, where Continue lands, so a run-state flag would repeat them after Continue. They are saved like the first-death flag (D81): `Settings` keys `witch-tale-told` and `fire-tale-told`, written true at once when the piece opens, New Game writes them false, a legacy save without the key counts as told, and `SavedProgress` gains two flags. The fairy piece stays run state (Continue never lands in `forest-0`). Restart Level replays rooms but never repeats a told piece.
- **Changed pin:** the first-death line takes 3 of the text box's lines in every language (was 2); `HealerDialogueTest` pins it. No width, height or time threshold was raised for this change, and the box still fits every line in five languages.
- **Played (author, 2026-12-04, desktop):** the author played the build on desktop from New Game through every room up to the boss and found everything fine: the fairy piece at the start of `forest-0`, the witch piece entering `forest-1-traps`, the fire piece entering `forest-1-route`, the thread on the first death, and the farewell; then he reached the pre-boss meeting, where the healer ties the thread for a player who has not died (`HEALER_TALE_THREAD_BOSS`), and that was fine too.
- **Not played:** the web build and touch. Nothing else in this change is claimed beyond the automated tests and the desktop run above. Issue #773 was closed on the author's instruction (2026-12-04), which accepts this scope.
- **Closes:** the "proposal" and "until #773 lands" notes in HEALER.md, PLAYTEST_3.md (F2, F3) and the D41 and D81 updates.
- **Update (2026-12-04, playtest 4, [D190](#d190-fourth-external-playtest-findings-and-open-decisions-796-to-800-2026-12-04), open):** the witch piece says "gifts" and a tester wanted the traps named plainly ([#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796), open, needs the author's wording and a TEXT_STYLE decision); `HEALER_TALE_WITCH` is unchanged until then.


## D189. The exit fanfare follows the Sound switch, not Music ([#793](https://github.com/jlogicgames/edgard_in_kimeria/issues/793), 2026-12-04, amends D141)

- **Status:** Decided by the author, 2026-12-04 (chosen from three options: Sound or Music on, Sound only, leave it). Built and gated in this change. Not heard in the running game after the change: the agent cannot hear it.
- **Cause:** the fanfare (PR #770) was put under the Music switch, and the author's saved preferences on desktop had `music=false` with `sound=true` (the menu and story tracks turned off). The track, the call and the file were all fine: a probe on desktop playing `exit_fanfare.wav` through the same libGDX `Music` calls played it start to end (position 0 to 3 s, then stopped). Before #770 the salute made a sound under the Sound switch, so a player with Music off lost the only cue of the level's end.
- **Rule:** the fanfare is a one-shot cue of the event, not background music: it plays while Sound is on, whatever Music says, and switching Sound off ends one in the air. It stays a streamed `Music` track in code; only the switch it reads changed. The Music switch now governs only the looping tracks (the menu and the story).
- **Amends D141:** the table of what each switch silences moves `exit_fanfare` from Music to Sound.
- **Test:** `AudioSwitchTest.theExitFanfareFollowsTheSoundSwitchOnly` replaces the Music-only test; no threshold changed.

## D190. Fourth external playtest: findings and open decisions ([#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796) to [#800](https://github.com/jlogicgames/edgard_in_kimeria/issues/800), 2026-12-04)

- **Status:** Recorded; **no decision yet** except that F1 was already done. Each issue holds a proposal and waits for the author's choice. Record and analysis: [PLAYTEST_4.md](PLAYTEST_4.md).
- **Playtest:** "tester 1" of a new round, the web build of 2026-12-03 in Ukrainian (before #772 and #773 landed), four written remarks on the opening and the dialogue; the author added two of their own (the leg-hold trap on a screenshot, the thread's spark) on the same build. The device was not recorded.
- **F1, the word "handle" does not read as a lever:** already done. #773 (D188) removed `HEALER_TALE_FAIRIES` and `HEALER_TALE_LIFT`; no catalog says "руків'я" now and the rooms' hints say "lever". No issue.
- **F2, name the witch's traps plainly ([#796](https://github.com/jlogicgames/edgard_in_kimeria/issues/796)):** the tale says "gifts" by the tale-voice rule of TEXT_STYLE.md. Options: the word "traps" with a recorded exception, the plain meaning added next to "gifts", or another story word. Open.
- **F3, a Back action for the dialogue ([#797](https://github.com/jlogicgames/edgard_in_kimeria/issues/797)):** every key advances, so the key, the button and the touch gesture, and whether the other keys keep advancing, are open.
- **F4, Esc in the dialogue ([#798](https://github.com/jlogicgames/edgard_in_kimeria/issues/798)):** Esc skips the opening but pauses a conversation (D41). Options: Esc skips and the pause moves; Esc pauses and a visible skip is added; no change. Open.
- **F5, the leg-hold trap does not read as a trap ([#799](https://github.com/jlogicgames/edgard_in_kimeria/issues/799)):** D128's disguised look stays the starting point; the proposal is a resting picture that reads as a leg-hold (a chain and ring, jaw arcs at the rim, or thinner litter), the card first. The open-jaw look is a fallback the author already rejected. Open.
- **F6, the thread's spark runs on every line ([#800](https://github.com/jlogicgames/edgard_in_kimeria/issues/800)):** the glint of the #495 update in D78 has one meaning on a hand-over (D132) and another on a line. Proposed: only on a hand-over and on tying the thread. Open.
- **Verified:** nothing ticked. The report contradicts the ticked box of #561 ("reads as a forest snare"), which stays as ticked and links #799.
- **Not changed:** no threshold or tolerance, no test, no catalog; no asset.
- **Maintenance:** when an issue lands, it gets its own D-number and the matching row of PLAYTEST_4.md and the update line under the decision it changes (D41, D78, D128, D188) are revised.

## D191. The pause menu keeps the tale so far ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), 2026-12-04, amends D133, D186)

- **Status:** Decided by the author, 2026-12-04 (playtest 3 F2 and F3, [D184](#d184-third-external-playtest-findings-and-direction-771-774-2026-12-04)); the label "Tale so far" approved by the author in English, 2026-12-04 (three words, the Label rule of TEXT_STYLE.md); built and tested in this change. Not yet checked in the running game: pause, open the page, read both spreads, leave, resume; on desktop, touch and the Android app (the open box of #775).
- **Why:** the opening shrank to two spreads ([D186](#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41)) and the rest of the story is told in short pieces in play ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)). A spread that has been turned could not be read again; the pause menu now keeps every spread the player has been told, readable again in order. Nothing is shown that has not been told.
- **The menu:** Resume, Restart Level, **Tale so far**, Exit to Menu. The item is visible only while at least one spread is told. Choosing it opens the reader (`UiState.TALE`) over black: no world, no menu backdrop, no pause glitch. The level and the pause stay exactly as they were; leaving returns to the pause menu with the same item selected, and Resume continues the run. The reader is a plain screen like the story: leaving the window keeps it open.
- **The registry (`ui/TaleSpreads`):** the one ordered list of spreads, each one or two leaf keys: spread 0 is `INTRO_LEAF_1` and `_2`, spread 1 is `INTRO_LEAF_3` and `_4`. The opening is cut from it (`KimeriaGame.introLeaves`), so the book has one source. An entry is never reordered or removed after a build ships, because a save holds a bitmask over the list.
- **What is told (run state `KimeriaGame.taleMask`):** an `int` bitmask over the registry. The opening tells spread k the moment its left leaf has appeared (`IntroScreen.reachedPages`, read each frame), so an early Escape tells only what was reached, and Escape before the first leaf tells nothing. New Game starts it at 0.
- **Saved:** written with the level save when a level is completed (`SavedProgress.save(index, taleMask)`, key `Settings.KEY_TALE_UNLOCKED` = `tale-unlocked`, in the same flush as the level), cleared with the run (New Game, the ending). Continue shows exactly what the save knew: a spread told after the last save is not carried over by Exit to Menu and Continue. A legacy save (no key) or a malformed value shows the opening only; unknown high bits (a later build's spreads) are dropped. `save(int)` is unchanged and never touches the key. D8's level-only save contract still holds: no inventory, no elixir.
- **The reader (`ui/TaleReader`):** built when it opens from the told spreads in registry order, in the current language; the same book (`IntroBook`), leaf layout (`IntroPages.ofLeaves`, the 236 px columns) and story font as the opening, so a page looks as it did when it was told. One spread at a time; its text fades in over `IntroScreen.PAGE_TURN_SECONDS` (whole at once with Instant text, D11). Two small arrows under the book (the page-turn cue turned left and right, pulsing as the cue does) show where a spread waits. The reader has no words of its own: no counter, no hint line.
- **Input:** next is Right, Enter, Space, the pad's right or confirm, or a tap on the right half of the picture; previous is Left, the pad's left or a tap on the left half; next at the last spread does nothing and never leaves. Leaving is Esc, Android Back, the pad's Back or Start, or the touch skip button (the same button as the story's, D77; a tap on it never also turns a spread). Fresh presses only (`IntroInput`, reset at open): the press that chose the row neither turns nor leaves, a held button does nothing, and the press that brings the player back from leaving the window answers nothing (D164, `justReturned`; nothing answers while away).
- **Label (`TALE_SO_FAR`):** EN "Tale so far", UK "Казка дотепер", PL "Dotychczasowa opowieść", DE "Bisherige Geschichte", BE "Казка дагэтуль": two or three words each, the glossary's tale word (казка, opowieść, Geschichte), all five fit the pause button (`LocalizationLayoutTest`). The author, a native speaker, changed the UK form from "Казка досі" to "Казка дотепер" on 2026-12-04 (the reviewer read "досі" as a calque); PL, DE and BE are the agent's proposals in the glossary forms until the author passes them.
- **Allocation:** the reader's frame is allocation free: `AllocationBudgetTest.taleReader` (30 copies of the opening's two spreads, turned both ways, with the skip button, Instant text off and on) measured 0.0 to 0.1 B/frame against the 8 B ceiling, after subtracting the harness's input proxy (120 B/frame) as the story scenario does. No ceiling raised.
- **Not done yet:** the book's spread at the forest seam ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), [D192](#d192-the-book-returns-at-the-seams-between-regions-one-spread-each-776-2026-12-04-amends-d186-d41)) and the seams to come register in `TaleSpreads` (a short entry is one leaf on the left page, its bit set when the piece is told); [#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775) tracks it. The healer's short pieces ([#773](https://github.com/jlogicgames/edgard_in_kimeria/issues/773), [D188](#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82)) landed on `main` while this change was in review as dialogue screens and are not in the reader: whether a told piece becomes a short page there is open, and [#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775) tracks it (its reader box names the healer's pieces); the answer updates this entry, STORY.md and HEALER.md.
- **Tests:** `TaleReaderTest` (registry, page list from a mask, navigation, fade, arrows, fit in five languages), `KimeriaGameTaleTest` (the item, open and leave, Restart and Exit after it, New Game, Continue, the ending, held and fresh input, the skip button, the halves, leaving the window), `SavedProgressTest`, `IntroScreenTest.reachedPagesCountsTheLeavesStartedSoFar`, `KimeriaGameBackTest` and `KimeriaGamePauseOnLeaveTest` (every `UiState` has a rule), `LocalizationLayoutTest`, `AllocationBudgetTest.taleReader`.

## D192. The book returns at the seams between regions, one spread each ([#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), 2026-12-04, amends D186, D41)

- **Status:** Decided by the author, 2026-12-04; card and English texts approved by the author the same day (the five catalogs are translated from them; the author, a native speaker, is the reviewer). Built and gated in this change. Not played in the running game yet (see "Not verified").
- **Decision:** the book of the opening comes back at story beats, one spread (two leaves) each: the book is the narrator's voice for a place and its guardian, the healer is the voice for the moments between him and Edgard. A seam that has a healer scene stays a dialogue (a spread after a dialogue would stack two texts). Today the one silent seam is `forest-1` to `forest-2`; the card is in [STORY.md](STORY.md#the-book-at-the-seams--accepted-2026-12-04-776-d192).
- **Built:** `KimeriaGame.completeLevel` opens the spread when the level that ended is `forest-1` and the run has not heard it: the level save is written first, the level and its healer state are released (`releaseLevelState`, shared with `startLoadingLevel`), then the book opens with `CHAPTER_FOREST_LEAF_1` and `_2` through the same `startStory` as the opening (fresh-input reset, skip by Escape, Back, Start and the touch button, intro music). When it ends, by reading or by skipping, the next level loads. The flag `forest-chapter-told` (`Settings.KEY_FOREST_CHAPTER_TOLD`, `SavedProgress.forestChapterTold`) is written false by a New Game and true at the moment the spread opens, cleared with the run, and absent counts as told, so Continue, Restart Level, a death retry and a legacy save never repeat it. The tutorial farewell and the guardian's scenes are unchanged.
- **Voice:** `CHAPTER_` joins the tale prefixes of `tools/text_style.json` and the tale row of TEXT_STYLE.md. No new lore.
- **Tests:** `CampaignFlowTest` (opens once at its seam with the level released and the progress saved, skippable, never after a retry, Restart Level, Continue or a legacy save, never after the farewell), `SavedProgressTest` (the flag), `IntroPagesTest` (two leaves, one paragraph each, fit the page in five languages, EN at most 200 characters). No threshold or tolerance changed.
- **Not verified:** the spread was not played in the running game on desktop, touch or the Android app; the Belarusian, Polish, German and Ukrainian texts have the author's reading only.
- **Not done:** the spread is not yet listed in "The tale so far" ([#775](https://github.com/jlogicgames/edgard_in_kimeria/issues/775), a separate issue), and the Swamp, Steppe and Fortress seams wait for their regions; both stay in [#776](https://github.com/jlogicgames/edgard_in_kimeria/issues/776), which stays open.
