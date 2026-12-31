# Directional actions (#95, #175, #548)

Implemented 2026-10-22, with the author's final tutorial/carrying clarifications
on 2026-10-23. This replaces the proximity-based Attack/Interact priority from #22.
Desktop and web share the same dispatcher. Accepted choices and their rationale
are retained in [D23](DECISIONS.md#d23-one-visible-carried-object-with-no-separate-pocket)
and [D24](DECISIONS.md#d24-the-whole-first-room-teaches-including-mechanisms-while-carrying).
This document describes the current behavior, including the interaction revision
implemented for [#175](https://github.com/jlogicgames/edgard_in_kimeria/issues/175),
**which [D126](DECISIONS.md#d126-up-and-down-interact-no-two-button-chords-548-2026-11-22) (#548, 2026-11-22) replaced: Up and Down interact on their own and no command needs two buttons.**
Superseded artwork and intermediate UI captures have been removed.

## Author-reported device checks (2026-10-27)

Keyboard was checked in both handedness layouts; gamepad was checked only in the
default layout. Touch has not been checked (no native phone build existed then, D61; [D178](DECISIONS.md#d178-android-a-registered-signed-apk-from-github-releases-outside-google-play-623-2026-12-01-amends-d61) since adds an Android
app).
Still to check: mirrored gamepad, both touch layouts on a phone (**Cancelled, D61**), and any other
unverified criteria in #101. Older device-coverage notes reflect their dates.

Update (2026-11-06, author-reported): the desktop version was checked with keyboard and
gamepad in both the right-handed and left-handed layouts (build and rooms not stated).
This covers the mirrored gamepad item. Touch in both layouts is unchecked and its check is **Cancelled (D61)**.

## Interaction controls (D126, #548)

| Command | Result |
| --- | --- |
| Action | Grounded sword attack, including while holding an object. Never picks up or uses anything. Recovery and jump-buffer restrictions remain. |
| Up, fresh press, empty hand | Pick up the nearest eligible stone/portable torch or activate the nearest eligible mechanism. |
| Up, fresh press, carrying | Activate the nearest eligible mechanism; if none is selected, do nothing. |
| Down, fresh press | Place/drop the held object. With an empty hand, do nothing. |
| Up or Down held | Climb a ladder in reach (unchanged), unless that press was spent on an interaction. |
| Up and Down together | No interaction. |
| Ranged, holding an object | Keep throwing that object without spending ammunition or firing a fireball. |
| Ranged, empty-handed | Keep spending one available charge on one fireball. With zero stock, show Empty. |

When a pickup and mechanism are both eligible with an empty hand, compare their
centres to the player's body centre and choose the nearer one; the smaller Tiled
object ID breaks an equal-distance tie across both types. The hover label and the fairy
identify that same selection. A mechanism selection dispatches once
through its Trigger, which may operate several linked objects. While carrying, only
mechanisms are Up targets. Preserve pickup reach, placement validation,
one-slot carrying and trigger behavior.

**Fresh press, per device.** Interaction needs Up or Down to be newly pressed on that device (keyboard, gamepad
and touch latch independently, as Action does); holding a key never repeats an interaction, and menu/loading/room
entry, resume, death arrival and layout changes suppress a held key. Climbing is on hold. A press that picked up,
used or put down is **spent**: the same held key does not also grab or climb a ladder until it is released and pressed
again. Interaction never happens on a ladder.

**Touch stick.** The stick climbs at any upward or downward lean past its dead zone, but it counts as an interaction
press only when it is more than about 60 degrees from horizontal (tan 60 = 1.732), so a diagonal climb or a run with a
little lean never picks anything up. The touch Action button always shows the sword pictogram (D138).

**Leaving a ladder with a stick** ([D179](DECISIONS.md#d179-on-a-ladder-an-analog-stick-lets-go-only-when-it-points-sideways-750-2026-12-01-amends-d28)).
On a ladder the touch stick and the gamepad stick let go only when past the horizontal dead zone and within 30 degrees of
horizontal. A steeper lean keeps the grip, without moving or turning the hero. The touch angle follows the finger, also past
the stick's rim. Keyboard and D-pad Left/Right let go as they always did.

**Ladder overlap.** A stone or torch lying in a ladder's reach: a fresh Up picks it up first, the next fresh Up
climbs. Down while carrying puts the object down on the floor; at a ladder top Down descends with the object (the
ladder wins).

**Placement rule.** No hand-operated object (a lever the hero pulls, a stone, a carryable torch) stands within 32 px
of a ladder zone in either ladder state, so one key never means two things; a lever that is only thrown at
(`throwActivated`) is exempt. Enforced at load by `RoomChecks.ladderClearance` and by
`tools/check_tiled_links.py` (`check_ladder_clearance`).

## Standing look up/down (removed)

Removed (2026-11-20, [D111](DECISIONS.md#d111-look-up-and-down-are-removed-the-camera-no-longer-pans-for-a-look-d25-d29-superseded-513)): there is no standing look. Holding Up or Down while standing still does
nothing by itself; Up and Down keep every other use (ladders, Up picks up and uses, Down puts down, the touch stick, menus). The
camera follows the hero and the room clamp only ([D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)).

## Bindings and feedback

| Device | Normal layout | Left-handed layout |
| --- | --- | --- |
| Keyboard | A/D horizontal, W/S vertical; J jump, K Action, L Ranged | Left/Right horizontal, Up/Down vertical; Z jump, X Action, C Ranged |
| Gamepad | Left stick or D-pad horizontal/vertical; A jump, X/B Action, Y Ranged | Right stick horizontal/vertical; D-pad Down jump, Left/Right Action, Up Ranged |
| Touch | Two-axis left stick, right action buttons | Two-axis right stick, left action buttons |

The same table is shown in the game on Options > Controls (D135, `ui.ControlsView`), both hands side by side for the input mode in use (touch, then a connected pad, else the keyboard), and Left-handed is switched there; `ControlsViewTest` checks the keyboard rows against `KeyBindings`. About no longer lists bindings.

The mirrored action D-pad is never also a movement direction. Start/Esc and menu
bindings are unchanged. One press of Esc must do in a browser's full screen what it does in a window
(checked by the author in Chrome and Safari; Edge, Firefox, the long press that leaves full screen and the deployed page are still to be checked, [#1250](https://github.com/jlogicgames/edgard_in_kimeria/issues/1250);
[D335](DECISIONS.md#d335-one-esc-in-a-browsers-full-screen-1250-2026-12-30-amends-d53)). The touch Action button shows the sword pictogram; the hover labels distinguish pickup, placement, blocked
placement, mechanism, throw, fireball and empty stock. All contextual teaching uses
the map's `controls` hint zone (today the entire first `forest-2` room, to move into `forest-0`'s
lesson rooms; [D33](DECISIONS.md#d33-the-forest-0-tutorial-level-and-map-authored-hints)), at every position and height,
including retries and collection returns. These labels are shown together with the zone's own `message`, never instead of it (D33, #211). Other rooms/levels omit teaching labels. The full-ammunition pickup message is
status feedback, available at its pickup in every room and level.
The earlier 320×144 rectangle, one-time and 50 px limits are superseded by
[D24](DECISIONS.md#d24-the-whole-first-room-teaches-including-mechanisms-while-carrying).
Carrying shows Put down and Throw over the hero, going with him ([D333](DECISIONS.md#d333-the-label-of-a-carried-thing-goes-with-the-hero-1239-2026-12-28-amends-d24-d282-d284)), until the camera begins
scrolling, once per pickup; in the stone room, on a keyboard or a gamepad, the key prompt "L: Throw" follows it while the stone is in hand, until the first throw. If a mechanism is
usable while carrying, show its Up instruction first, followed by Put down
and Throw while that reminder is active, anchored by the visible mechanism.
After it expires, continue showing the mechanism instruction by itself.
Turn on/Turn off tracks the lever state;
the occupied hand must never mask this lesson. Input/trigger eligibility is unchanged.

All labels ease in over 0.18 s while rising 12 logical UI pixels from below to their
normal local position; they ease out over 0.25 s while continuing 12 pixels upward.
The outgoing text keeps its world anchor until invisible, then replacement content
starts below its own anchor. Interrupted entry/re-entry preserves the current slide
position and opacity, avoiding jumps. The touch button pictograms, target marks and the
ammunition icons remain available throughout gameplay; there is no opaque banner.
The fairy guide marks the selected object itself ([D82](DECISIONS.md#d82-the-fairy-helper-shows-the-interaction-target-instead-of-the-corner-brackets-playtest-f4-f14-338-2026-11-16), replacing the gold corner
brackets): an aqua glow behind it and four fairy-dust glints at its corners from the frame it is selected, while the
fairy flies beside it and points. In-reach targets that are not selected, and the mechanisms a selected lever drives,
get the same glow dimmed. After a pull a mechanism in view has the forest's own light while it moves in place of her mark
([D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)), and one outside the view sends the
fairy to the screen edge to twinkle, and with several outside the view she visits each in turn ([D87](DECISIONS.md#d87-the-fairy-points-at-a-linked-mechanism-that-is-off-screen-and-the-pulled-levers-mechanisms-stay-marked-419-2026-11-17), #434). For Up, a visible
lever is marked at its trigger zone and named Lever, with Turn on/Turn off matching
its linked mechanism. Other mechanisms mark the nearest visible linked object rather
than the invisible trigger volume; a linked torch is named Torch. Usable torches have a solid
handle and cup, including when unlit. Up marks a selected pickup at its actual
position. Down has no target mark because it places the carried object.
There is no floating selection dot above the hero or a trigger zone. Strings are typed `Msg`
keys translated in EN/UK/PL/DE/BE; the shipped fonts already contain every glyph.

Mechanisms are eligible only inside their trigger volume. Carryables are eligible
only in contact with the player's body or within a 3 px tolerance on either axis.
An Up press with no eligible target does nothing and shows no target marker or
hint; it never turns into a sword attack. Enemies never change the selected action.
While carrying, the pickup selection is disabled and the nearest eligible mechanism
remains available. Placement inside solid terrain or beyond the current room is
blocked and retains the object.

## Objects, projectiles and recovery

**Removed 2026-11-17 ([#376](https://github.com/jlogicgames/edgard_in_kimeria/issues/376), D72):** the shipped `forest-2.tmx` no longer has these practice objects;
`forest-0` teaches pickup, throw and the lever. Their tests run on the fixture
`core/src/test/resources/tiles/practice-test.level` (a small fixture with the removed practice objects (116-119), the ladder (123/124) and a `controls` zone in its first room). Historical text follows.

The optional entrance practice objects in `forest-2.tmx` were stone 116, portable
torch 117, trigger 118 and its linked light 119. They require no geometry changes
and do not obstruct the required route. Try W+K, release, K, L, then L again;
W+K also toggles the light when the mechanism is the selected target. S+K puts down
the object. The mirrored keyboard uses Up+X to interact and Down+X to put it down.
The torch, stone and fireball load authored transparent PNG sprites; source
masters and exact built-in ImageGen prompts are in
[the artwork record](../art/objects/generation-prompts.md). No holder/object body is
painted with primitives. Existing flame/smoke VFX remain simulated particles.
Fortress light puzzles remain separate work.

A thrown object follows a gravity arc, hits terrain/ordinary enemies and comes to
rest for reuse. A fireball flies horizontally, stops at terrain or its first enemy,
and expires after two seconds. Both use movement substeps to catch thin obstacles.
The Forest boss absorbs thrown objects without damage. Fireballs damage it for exactly
2 energy each, regardless of the elixir; only the sword receives the elixir's 3x bonus.
Objects never injure the hero. Carrying does not change movement or jump behavior.

Carryables belong to their authored room. Their secured position and motion resume on
collection return; room death rolls them back to the latest secured snapshot, and a fresh
Level starts from authored positions. A held tool is released onto clear, stable collision
terrain within one hero-width of the authored entrance before the room is secured. It stays
with that room at a forward transition and is not persistent inventory. No old hero holder
reference survives.
Stock starts at three for a new/continued test run, is shared by both Forest levels,
and is not refilled at each level. Death restores the active room's entry stock;
forward entry secures remaining stock. Healer preparation/collection return secures
the current stock without replenishing it. Restart Level restores level-entry stock.
The persistent save still contains only a level index.

## Carrying acceptance (#97)

All four criteria in [#97](https://github.com/jlogicgames/edgard_in_kimeria/issues/97)
are implemented (since D126 with Up pickup and Down placement, no Action chord): one visible hand slot with sword use retained; Up pickup
and Down placement; Ranged throw without a fireball; and documented room ownership/rollback.
The mechanics and entrance practice objects shipped in
[PR #154](https://github.com/jlogicgames/edgard_in_kimeria/pull/154), closing #95;
secured mutable-object restoration followed in
[PR #165](https://github.com/jlogicgames/edgard_in_kimeria/pull/165), addressing #158.

Practice in the first `forest-2` room (historical: removed by #376; `forest-0-stone` is the place now): touch stone 116, press W+K, release,
walk with D/A, release movement, press K to use the sword, wait for the swing to end,
press S+K to place, release, approach and pick up again with W+K, then press L to throw.
The mirrored layout uses Up+X, arrows, X and C. Stock remains unchanged
through this sequence; a separate fresh Ranged press with an empty hand fires.

State owners are `Player.carried`, `Carryable.holder` and the authored room's
object ID in `Level`. A secured `Carryable.Snapshot` stores x/y, velocity x/y,
thrown and removed flags. Before securing, release a held object onto safe support;
restoration clears the old holder. First-visit death restores authored state,
revisit death restores the latest secured state, and Restart Level rebuilds authored
objects. Tools never enter the persistent save. See [room lifecycle](ROOMS.md).

Verification on 2026-10-25, before the #175 control revision: `DirectionalActionsTest`,
`RoomTest` and `RoomReplayTest` passed. Coverage included sword use while carrying,
one-slot selection, pickup/place,
throw/fireball separation, shipped entrance practice in both keyboard layouts,
holder cleanup, secured tool restoration and collection-return routes.
This audit adds no new physical-device or human playtest evidence. Authored
environmental puzzles and wider recovery/device acceptance remain separate below.

## Fireball refills (#98)

A new game starts with **one** charge ([D339](DECISIONS.md#d339-a-new-game-starts-with-one-fireball-1255-2026-12-31-amends-d27), author, 2026-12-31; three before it), so the first refills are a reward; a save keeps the stock it was written with.
Author decisions, 2026-10-25: maximum **three held charges** (four from the healer's fireball purchase until the boss is
defeated, [D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227): `RangedStock.capacity()`, so a refill pickup fills to the capacity of the moment), auto-pickup on body
contact, +1 per pickup. A full stock leaves the world sprite untouched and shows
`FIREBALL_STOCK_FULL` above it through the existing `HintTransition` fade/slide,
including outside the first teaching room. All five catalogs translate the message.
Leaving contact, spending a charge or losing gameplay control dismisses the hint.
Holding a stone/torch does not block ammunition collection or use its carryable slot.
The HUD has three permanent 32×32 icons, 4 px apart (a fourth, to the left of them, only while the capacity is four; `Hud.stockLeft`); available charges are bright,
spent charges use 25% RGB brightness. There is no ammunition number. The existing
separate illustrated HUD texture and native 16×16 world sprite are reused.

The five refills, in the order of play. Positions are room coordinates in the room's own map
(`assets/tiles/forest/<room>.tmx`); where the `SpawnPoints` layer has a -16 px offset, the world position is given too.

| Level / room | Authored refill | Position | Purpose |
| --- | --- | --- | --- |
| `forest-1` / `forest-1-mob` (room 1, #375, [D85](DECISIONS.md#d85-forest-1-opens-with-the-first-redmob-alone-in-a-room-of-its-own-375-2026-11-17)) | 25 | (1104, 272) | On the walk to the exit, after the first RedMob: it is the new game's second charge, or gives back one spent on the mob |
| `forest-1` / `forest-1-route` (room 9) | 51 | (432, 96) | Optional pad above a one-shot falling step, reached by lowering a ladder with the lever (which also stops the lift that is the mandatory way); spending the step loses it until Restart Level ([D67](DECISIONS.md#d67-forest-1-grows-a-route-room-one-lever-two-supports-in-opposite-states-and-a-one-shot-step-to-the-refill-187-2026-11-15)) |
| `forest-1` / `forest-1-guard-cave` (the cave of `forest-1-guard`, room 10, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | 76 | (316, 206) | Optional, over the pit of the cave, taken by the learned jump; it lay on the guard room's roof before the cave. A hero below a full stock wins a charge, one at a full stock gains nothing: since D339 a new game's hero has room for it unless he took both refills before it and never shot |
| `forest-2` / `forest-canopy` (room 9) | 121 | TMX (416, 128), world (416, 112) | Optional, above the floor between the second branch and the first rotten log of the climb to the coin |
| `forest-3` / `forest-copse` (room 8, [#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960)) | 3037 | TMX (560, 304), world (560, 288) | Optional, on the floor between the first burl and the snail |

`RoomMemory.pending` / `kept` track the authored map IDs, separately from
recipe artifacts. Full-stock contact records nothing. Death restores room-entry stock
and unsecure refills together; securing a room/healer visit retains both the charge
and consumed identity. Spending a secured charge never respawns its pickup on a
collection return. Restart Level restores level-entry stock and authored pickup
opportunities. The stock stays run-only; there is no automatic level refill. The one persistent addition is the healer's purchase ([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)): the room save carries a flag of it (the optional 14th field of the `RoomSave` text), so Continue in the boss's room gives the capacity of four and the stock of four back.

Audit against main `ae7318a`: [PR #154](https://github.com/jlogicgames/edgard_in_kimeria/pull/154)
(closed #95) already implemented single-press fireball spending, empty-stock labels,
throw/fire separation and stock snapshots. [PR #159](https://github.com/jlogicgames/edgard_in_kimeria/pull/159)
(closed #155) fixed magical boss damage at two independently of the sword elixir;
[PR #166](https://github.com/jlogicgames/edgard_in_kimeria/pull/166) protects orange
retaliation. [PR #165](https://github.com/jlogicgames/edgard_in_kimeria/pull/165)
provides retained room owners. #98 adds the missing authored refill opportunity,
full-stock feedback and icon presentation, merged in
[PR #168](https://github.com/jlogicgames/edgard_in_kimeria/pull/168) on 2026-10-25.
The merge does not by itself establish deployment or manual acceptance.

## Explicit dependencies

- [#99](https://github.com/jlogicgames/edgard_in_kimeria/issues/99) is implemented:
  see [Ladders](#ladders-99). Since D126 `GameplayInput.verticalMovement()` is the plain
  Up/Down hold, and a press spent on an interaction cannot also climb. Only simulated-device tests are claimed; no physical ladder playtest.
- [#97](https://github.com/jlogicgames/edgard_in_kimeria/issues/97) meets its carrying
  criteria; [evidence above](#carrying-acceptance-97). Authored environmental puzzles
  remain #103–#104 (Forest) and #112–#115 (Fortress).
- [#98](https://github.com/jlogicgames/edgard_in_kimeria/issues/98) now has two rare
  single-charge refills and identity/stock rollback; [rules and audit](#fireball-refills-98).
  Campaign shop supply/prices remain future economy work; no shop is advertised.
- [#100](https://github.com/jlogicgames/edgard_in_kimeria/issues/100) and
  [#101](https://github.com/jlogicgames/edgard_in_kimeria/issues/101) retain broader
  authored recovery and physical-device acceptance. These dependencies are not
  marked complete merely because their baseline dispatch is tested here.

## Practice-light lever (2026-10-23)

The author's revised trigger (object 118, x=128/y=320/w=16/h=16 before the -16 layer
offset) now has `appearance=Lever`. The coordinates and object IDs are preserved.
After its linked Torch is spawned, Level creates a native 16×16 Lever sprite at the
trigger's bottom centre. This is a visible control, not a second actionable target:
Up (D126; an Action chord before) still dispatches once through the selected Trigger to the linked torch.
The lever's up/down state reads Torch.isBurning directly, so it cannot drift from
the actual light state. Handle right = on; handle left = off (#413). The prompt/button explicitly says
Turn on/Turn off and names the Lever in all five languages.

The selection glow marks the lever sprite at the revised zone, through the same
fairy guide as stones (D82, #338; it replaced the earlier corner brackets). Other generic triggers keep their linked-object
feedback. Lever declarations must link exactly one torch; malformed map links fail
clearly. The drawing and its exact export are described in
[object sources](../art/objects/generation-prompts.md#floor-lever-413-2026-11-17).
The lever is a 3/4 floor lever (#413; the 3/4 view superseded an earlier en-face
version, the floor stance the wall-mounted plate). A wooden block stands on the
ground and the handle leans right for on, left for off; the same base and pivot stay
registered in both poses. The art skill records this lever-specific revision; other
items keep their prior default.

Both 16×16 poses are stored in one registered 32×16 sheet,
`assets/images/objects/lever.png`: frame 0 = on (handle right), frame 1 = off (handle left).
The runtime regions share the texture, palette, base and pivot; nearest filtering
and binary alpha preserve the native pixels. The drawing is `art/objects/lever.grid`,
exported exactly by `tools/export_object_sprites.py`.

## Verification

The following results predate #175 and do not verify the revised cross-type target
selection or its new direction bindings.

The complete PR was checked in a separate clean checkout: all 198 core tests,
8 art-guard tests, localization (five catalogs, 83 keys), sprite-art validation,
desktop/web release builds and dev-source compilation passed.
`DirectionalActionsTest` exercises keyboard, simulated controller and touch in
both layouts, target selection, fresh presses, pickup/place/throw, carrying plus
sword/mechanisms, camera-dismissed reminders, ammunition and room rollback.
`RoomReplayTest` retains live hazards; required routes use no fireball charges.
These are scripted checks, not physical-device or novice playtests.

Keep only representative captures of the selected presentation:

- Carrying reminder [before camera following](references/controls-carry-before-camera-scroll.png)
  and [after following starts](references/controls-carry-after-camera-scroll.png).
  A new pickup rearms it; mechanism teaching remains available after consumption.
- Falling-platform warning is a one-shot route cue: once its spent state is secured,
  it remains spent until Restart Level. An optional pickup may be missed, while the
  mandatory exit route remains open. Manual acceptance should verify that this
  consequence is telegraphed fairly; this state change adds no new control or UI.
- Floor lever (#413, web release build, forest-0 lever room)
  [off](references/controls-lever-floor-off.png), handle left, label "Turn on", and
  [on](references/controls-lever-floor-on.png), handle right, torch lit, label "Turn off";
  the fairy's selection glow marks it.
- Current [three-slot fireball HUD](references/hud-fireball-capacity-debug.png)
  (#98, 2026-10-25): two bright charges and one dark slot, no ammunition number,
  separate debug FPS column. It supersedes the former icon-plus-number captures.
- Real desktop DevHost FPS at [startup](references/run-dev-fps-start.png)
  and [hot restart](references/run-dev-fps-hot-restart.png).

Browser checks included both handedness layouts, simulated multitouch, held items,
resize/letterboxing and release FPS absence without runtime errors. Physical
controller/phone and novice playtests remain separate acceptance work (#101, #131).
The original #95 artwork review omitted Snyk scanning at the author's instruction.
The later #98 scan found no new issues; only two existing LOW findings in unchanged
`tools/PortraitExport.java`.

After packing/cleanup (2026-10-23), the directional-action suite, all eight
art-guard tests, sprite validation and both release builds pass again. Every
runtime image's RGBA pixels were compared before/after export: both lever frames
are identical to the selected standalone images, and all other runtime art is
unchanged. The release browser loads the shared sheet and renders its lowered
frame, local label and target brackets without console errors.

Standing-look follow-up (2026-10-23, superseded by D111): the look was removed; its record is kept in D25.

<a id="ladders-99"></a>

## Ladders (#99)

Rules and rationale: [D28](DECISIONS.md#d28-vertical-ladders). Implemented 2026-10-25.

| Situation | Up / Down | Action | Ranged | Jump |
| --- | --- | --- | --- | --- |
| Beside rungs, on the ground or airborne | Up takes hold (climb) | Sword as usual | As usual | As usual |
| Grounded on the upper span or at the bottom | Up takes hold; Down does nothing | Sword as usual | As usual | As usual |
| Grounded on an intermediate platform at least one third down the ladder | Up or Down takes hold (climb); hint shows separate `Up: Climb` and `Down: Climb down` lines | Sword as usual | As usual | As usual |
| On the top surface | Down takes hold (descend); Up does nothing | Sword as usual | As usual | As usual |
| Attached | Up/Down climb at 70 px/s; Left/Right (a stick only within 30 degrees of horizontal, D179) releases the ladder and moves normally; both ends step off | Does not swing; no pick up/put down | Throws a held object or spends a fireball; keeps the grip | Lets go with a 0.7× hop |
| Fresh Up/Down, anywhere off a ladder | An interaction (D126): Up picks up or uses, Down places a held object; a spent press does not climb | Sword as usual | As usual | As usual |

The direction pressed for an interaction stays spent until it is released, so one press can
climb or operate, never both, and holding Up after a pick-up does not climb. A stone lying on a ladder: a
fresh Up picks it up, the next fresh Up climbs; at a ladder top a fresh Down descends even while carrying.
Up and Down together climb nothing. Keyboard (both
handedness layouts), gamepad movement stick/D-pad and the touch stick feed the same
input; the lesson text names the device's own label (`W`, `Left stick up`); on touch the label names no stick or button and says only what happens (`Pick up`, `Put down`, `Climb`, `Throw`, D138).

**Touch tutorial (D139, #496).** `forest-0`'s first room teaches the stick and the Ranged button on screen, because a touch player has no key to read: a hand drags the knob to the screen's right (after 0.35 s standing still, until the real stick is touched or the hero has walked 96 px), pushes it up while a lever is in reach (an interaction is the stick past about 60 degrees up, so the hand shows the push), and a ring pulses round the Ranged button while a stone is carried in the stone room (until a throw or the room's end). The drag is always to the screen's right, in both handedness modes. The tutorial is for a touch player only: a keyboard or a gamepad moving the hero ends it for good (`GameplayInput.nonTouchMoved()`), which also puts the key-neutral walk message back. Card, timings and tests: D139.

Tests (`DirectionalActionsTest`, production Player/Level, simulated devices): climb to the
top and step onto the ledge, descend and step off, no regrab at the top, fresh-press interaction on the ground
and the spent press that does not climb, sword/pick up unavailable and ranged working
while attached, jump-off with direction, gamepad stick, touch stick (the 60 degree rule),
and the first-room hint present only in the first Forest room. Not checked: a physical
controller, a physical multitouch phone (**Cancelled, D61**), and novice comprehension.

**Accepted follow-up (2026-10-26):** The ladder top now has a one-way support that follows
the moving sprite, so reaching its top leaves Edgard standing there. A grounded midpoint
platform at least one third down the ladder accepts both vertical directions and shows separate `Up: Climb` and `Down: Climb down`
lines; the upper span and bottom accept Up, while the top surface accepts Down. Left/Right
(for a stick, D179) releases the ladder, and the climbing animation advances only during vertical movement.
These follow-up changes were not exercised by
the automated or physical-device checks recorded above.

## Key prompts at first use (#979, D282)

On a keyboard or a gamepad the label above the hero names each of walk, jump, throw and sword where it is first used, until the action is done, at least 3 s once shown (the throw only while the stone is in hand, D333), and again after a retry, a restart or a re-entry of the room ([D284](DECISIONS.md#d284-key-prompts-follow-the-device-stay-long-enough-to-read-and-come-back-after-a-retry-979-2026-12-14-amends-d282)); before any key is used a connected gamepad is the first guess for the device
("A / D: Move", "J: Jump", "L: Throw", "K: Sword"; left-handed and gamepad names follow the device). Armed by the `coach` values `key-move`, `key-jump`, `key-throw` and
`key-sword` of a `Hint`; a touch player sees the touch coach (D139) instead. `ui.KeyCoach`, [D282](DECISIONS.md#d282-each-key-is-shown-once-at-its-first-use-979-2026-12-13-amends-d97-details-d100-d138-d139-d273).
