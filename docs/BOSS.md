# Forest boss (#83)

**One phase only (author, 2026-12-09, [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)):** the beaten boss that rises for a second phase is L'Kardina's, in the Fortress ([#912](https://github.com/jlogicgames/edgard_in_kimeria/issues/912)).

**Status — 2026-10-20:** The current implementation/review stage is complete for the
test version by author decision. Remaining release acceptance checks are deferred
until the planned gameplay mechanics have been added and are tracked only in
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md). Deferral does not mean those checks passed.

Current MVP order: `forest-1` (twelve rooms, among them: the first-RedMob room `forest-1-mob`, D85, the deadfall room `forest-1-deadfall`, D88, the trap course, the lever lesson room, D86, the route room, D67, the guard room, D68, and the tree room, D80) is **level one**; the forest boss level `forest-4`
(eighteen rooms, the boss's room after the healer, D262, #959) is the **last** level. After the boss's death, automatic exit and the healer guide dialogue, the map ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)) and then the
ending play, and the game returns to the menu and clears progress; the campaign no longer wraps. The intended
order is `forest-0` → `forest-1` → `forest-2` → `forest-3` → `forest-4` (boss) ([D32](DECISIONS.md#d32-forest-level-order-and-identity)). See [MVP.md](MVP.md).
Historical wrap references in the validation notes below describe earlier builds.

`forest-boss` is the last room of `forest-4`, after the healer who opens at the exit of `forest-flight` (D262, #959; it was the third room of `forest-3` before, and its tiles and coordinates did not change in the move) (its map `forest-boss.tmx`, #977: 448 × 368 from map x 96, as every x here; entrance 176,256, hero feet on the 304 floor line (#572; raised from 320 by D144); the room was moved +448 px by #261/D59, nothing inside it changed).
The author-owned Boss object is at (448,288); the `SpawnPoints` group offset (-16) loads it at y 272, and the boss's
96 × 96 frame stands with its body centred on the marker and its feet on y=304 from the first frame. Since 2026-12-01 the boss
is an ancient treant ([D174](DECISIONS.md#d174-the-forest-boss-becomes-an-ancient-treant-at-twice-the-size-with-drawn-attacks-and-a-platform-lift-699-2026-12-01-amends-d4-d13-d157),
#699), drawn as the original hand-editable grid `art/objects/enemy/boss.grid` (redrawn from scratch in 2026-12, [D203](DECISIONS.md#d203-the-forest-boss-is-redrawn-from-scratch-829-2026-12-05-supersedes-d174-choice-3)), exported by `tools/enemy_sprites.py`;
`tools/test_enemy_sprites.py` measures each frame against the boxes (D10). The four platforms of the room are `BossLift`
objects (below).

## Sheet inspection

Boss.png is 768 × 960: eight 96 × 96 frames per row, indexed from zero below.

| Row | Art | Use |
| --- | --- | --- |
| 0 | The husk standing, one eye hollow smouldering dark, then lighter (4 cells, 3 drawn) | Throne, 0.2 s/frame |
| 1 | Walk (8) | Ground pursuit, 0.1 s/frame |
| 2 | Idle, the mouth breathing (8) | Idle and ordinary recovery |
| 3 | Crouched low twice, the low swing with its flat trail at the knees, the follow-through | Normal sweep, about 0.1556 s/frame |
| 4 | The arm drawn back twice (the eyes white; the game tints them orange), the crescent's upper part, the full crescent | Counter: columns 0–1 warning, 2–3 strike, 3 recovery |
| 5 | Recoil (the mouth reddens) alternating with its white silhouette | Interruption reaction, 0.05 s/frame |
| 6 | The glow going out, the husk standing (6) | Death, 0.133 s/frame |
| 7 | Rocks: two stamps (0–1); roots: the arm twigs into the soil (2–3); blow: the mouth flaring to white (4–6) | The specials |
| 8 | Rearing up, the arm twigs raised (6) | The platform lift |
| 9 | Summon: the arms and antlers rising, raised, the mouth and eyes flaring pale (3) | The beetle summon's wind-up (D175) |

Wake switches throne → walk; that is the boss's whole notice, with no separate beat
([D173](DECISIONS.md#d173-walking-monsters-are-their-own-warning-the-forest-mobs-walk-their-ground-and-notice-the-hero-240-2026-11-30-amends-d58-d100)). After the recoil/white reaction and the existing bounce cue,
the counter shows both preparation poses (0.575 s each, 0.8625 s with the assist), then both strike poses
(approximately 0.0667 s each), then holds the full crescent during recovery (0.3 s). Orange colour
remains throughout this uninterruptible sequence; the warning pulses. Normal attacks keep
row 3 and ordinary recovery returns to row 2. The two attack sequences never share frames.

## Balance values

| Parameter | Value |
| --- | --- |
| Initial/max energy | 12, with or without elixir |
| Normal sword damage / hits required | 1 / 12 distinct swings |
| Consumed elixir sword damage / hits required | 3 / 4 distinct swings ([D317](DECISIONS.md#d317-the-boss-elixir-makes-the-sword-three-times-stronger-2026-12-24-amends-874); 5 and 3 swings before) |
| Fireball damage with or without elixir / hits required | 2 / 6 landed fireballs (four held after the healer's fireballs are bought, D304; three otherwise) |
| Pursuit speed | 65 px/s; the player runs at 129 px/s (D166) |
| Size (D174) | 96 × 96 frames; the figure 45 × 77 px with its antlers; the body 24 × 46 |
| Wake threshold | 160 px horizontal body-centre distance, with vertical body overlap |
| Normal duration | approximately 0.6222 s (0.7778 s with the assist, [D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)) |
| Hero's swing ([D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)) | 0.5 s; the blade hurts from 0.2 s |
| Normal wind-up / damaging / recovery art | 0–0.3111 / 0.3111–0.4667 / 0.4667–0.6222 s; with the assist 0–0.4667 / 0.4667–0.6222 / 0.6222–0.7778 s (each wind-up pose half of it) |
| Recovery before pursuit | 0.3 s |
| Special attack ready (D157) | 3.0 s after the wake and after the last special ended |
| Choice of the special | the lift first, when ready and the hero is on the floor (D174); else rocks: hero on a platform or more than 160 px away; blow: at most 56 px; roots: between; none while the hero is in the air or swinging |
| Platform lift (D174) | ready 10 s after the wake and after the platforms are back down; wind-up 0.6 s (1.2 s with the assist); rise 32 px in 0.5 s, hold 6 s, descent 0.5 s |
| Poise (a hit lands once, no interruption) | sweep 0.1556-0.4667 s (0.2333-0.6222 s with the assist); every special, wind-up included |
| Special warnings (`TrapWarnings`, twice as long with the assist, [D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)) | rocks 0.5 s each; roots 0.35 s; blow 0.45 s; lift 0.6 s |
| After interruption: recoil → warning → counter → recovery | 0.2 → 1.15 (1.725 with the assist) → 0.1333 → 0.3 s |
| Counter escape allowance | 1.35 s from interruption before damage starts; 1.925 s with the assist |
| Death presentation | 0.8 s, then automatic exit at 129 px/s (D166) |
| Completed attack shake | 0.18 s; at most 1.25 world pixels, decaying |
| Wind-up sound (D173) | `boss_sweep_windup` as the normal sweep's wind-up starts, `boss_sweep_windup_long` with the assist; accepted by the author in the running game, 2026-11-30 |
| Strike sounds (#447, D93) | `boss_sweep` at the start of the normal sweep's damaging frame (0.3111 s, 0.4667 s with the assist), `boss_sweep_counter` at the start of the counter strike; one cue per strike, hit or miss; none when the wind-up is cancelled or after `abandonAttack` |

The original balance used a 20 s mastered-room target. After considering 40 s in
D18, the author selected about 20 s mastered / 60 s first learning as an ordinary-room
working hypothesis in D19 (ordinary rooms are shorter since D218). Evaluate boss timing separately; this revision does not
change the boss's balance values or claim a new fight measurement.
The author has played the full route by hand and accepted it for the test version
(2026-10-20), but no fight time was recorded, so the earlier target acceptance rests
on that judgment, not on a measurement. The 3x rule multiplies damage, not fight duration.

Boxes below are in the right-facing 96 × 96 sprite, mirrored around the body centre (D174):

| Box | x, y, width, height |
| --- | --- |
| Sword/stomp/terrain body (the trunk; the antlers and arm twigs lie outside) | 25, 50, 24, 46 |
| Normal sweep: the flat trail at the knees, 15 px past the body | 48, 84, 17, 10 |
| Counter: the tall crescent, 28 px past the body and over the head | 25, 37, 52, 59 |

The boss starts a normal attack when its future sweep box overlaps the hero. Facing and
position stay locked through normal attack, recoil, warning and counter; there is no
tracking lunge. Retreating and jumping are both available after sword recovery. A hit that
interrupts leaves at most 0.3 s of the hero's swing (the blade is out only from 0.2 s of its
0.5 s), so at least 1.05 s remain before the counter can damage (1.625 s with the assist). The orange HURT, WARNING, COUNTER and
COUNTER_RECOVERY states are invulnerable to sword and fireball damage. Rejected hits do
not change energy, feedback, state or timer. After counter recovery, the boss becomes
vulnerable again and each new ordinary attack can be interrupted.

Ordinary approach, normal melee outside its poise window ([D157](#special-attacks-and-poise-625-d157)) and ordinary
recovery all react to a landed sword hit by cancelling their current action and entering the recoil/counter sequence. This closes the
reach-boundary gap: the hero's sword can hit during WALK just before the boss starts a
normal attack. Previously that hit was counted only as damage; the following frame began
an uncancellable normal strike inside the already-counted player swing. Counter recovery
is a separate state and remains protected until it finishes, avoiding recursive counters.

Since [D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)
the sword touches the boss only after its wind-up, so the hero presses 0.2 s ahead of the hit. To interrupt a sweep he must
press about 0.05 s or more before it begins (from a little farther than the sweep reaches, while the boss still walks); pressed in
its first 0.11 s the hit lands in the poise and the sweep still comes; pressed later, the sweep lands while the blade is still
winding up. With the assist
([D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)) the same
limits are about 0.03 s and 0.27 s after the sweep begins. A swing still winding up when a protection ends has touched
nothing, so its strike counts.

Sword swings and landed fireballs reduce energy. A sword swing can hit this boss once;
each fireball removes exactly 2 energy, including with the elixir active. Six landed
fireballs defeat a full-energy boss when ammunition is available. A hero who bought the healer's fireballs
([D304](DECISIONS.md#d304-the-healer-sells-a-fourth-fireball-for-five-coins-for-the-boss-fight-1118-2026-12-18-amends-d6-d18-d27-d227)) starts the fight with four charges instead of three (a fourth HUD icon), the same two energy each, and gets
the four again at every retry; the capacity is three again from the boss's defeat. The elixir strengthens
physical sword strikes only. Top contact snaps the player's feet onto the boss top and
bounces at the hero's jump speed, 335.4 px/s (D166), without damaging either actor; the fourth head stomp in a row is answered by a lethal blast instead ([D204](DECISIONS.md#d204-the-forest-boss-answers-a-fourth-head-stomp-with-a-blast-2026-12-05-amends-d13-d157-d174), [below](#the-head-stomp-blast-d204)). The solid body blocks side and underside passage without contact damage, including while swinging.
Only the active sweep or counter and the special attacks ([below](#special-attacks-and-poise-625-d157)) kill the hero.
Ordinary mobs and the hero's animation, input and movement timing retain their rules.

Sword damage resolves after the player's movement. Fireball damage resolves when its
projectile overlaps the boss during the world update. A same-frame interruption wins over
the normal strike or its pending completion shake, except in the poise window, where the strike stands. A special
attack's harm resolves after the sword too, so a lethal hit wins. Lethal damage wins over that boss's
remaining attack/body damage. A hero already killed by another hazard cannot land a
posthumous sword hit or fireball hit. Hits during the orange retaliation sequence are
rejected before damage, feedback, shake or death handling; a contacting fireball is still
consumed and still bursts, with the light burst and ring of a wall or monster hit (not the heavy one, #397), but gives no
landed-hit feedback (no impact sound, no slot glow, no blood), and a sword swing cannot become a delayed hit after protection ends. When
vulnerable, sword hits use 1x/3x damage and fireballs use 2. A lethal hit cancels the
attack and its completion shake. An empowered sword hit still
creates its own brief impact shake, including on the lethal hit. There is no recursive counter queue.

Shake is only a render-camera offset; it never changes the chase target or collisions.
An axis narrower than the viewport keeps its existing centred framing. In this particular
room horizontal shake is therefore zero; vertical shake uses the eight pixels of available
room framing. Pause, death, room transition and retry clear the effect. Boss death clears old attack
shake; its final empowered sword hit may start its own impact shake. A
completed counter has its own completion shake; the interrupted normal has none.

## Special attacks and poise (#625, D157)

**Status — 2026-11-28:** the card was approved by the author (the numbers, the choice by the hero's place, poise as one
uninterrupting hit, existing frames as poses) and is built ([D157](DECISIONS.md#d157-the-forest-boss-gains-rocks-roots-a-blow-and-poise-625-amends-d13-2026-11-28)).
Checked by automated tests and by an agent in the web release build (scripted keys, screenshots; below). The author checked
the fight in the running game the same day and accepted it ([#625](https://github.com/jlogicgames/edgard_in_kimeria/issues/625)).

The boss keeps its walk, sweep and orange counter. It has three special attacks and a poise window, so neither the
sword nor the walk-in answers everything. These are the first values; the author accepted them unchanged.

### Which attack comes (deterministic, D7)

- A special is **ready 3.0 s** after the boss wakes, and again 3.0 s after the previous special ends. The clock runs through
  walking, sweeps and counters, and stops while a special runs.
- The ready special starts on the first frame the boss is walking or idle and the hero stands on something (a jump delays
  the choice until the landing). Where the hero stands then decides, in this order:

| Where the hero is | Attack |
| --- | --- |
| On a platform, or more than 160 px away (body centres, horizontally) | **Rocks** |
| On the floor, at most 48 px away | **Blow** |
| On the floor, between the two | **Roots** |

- A ready blow comes before a sweep. A special that cannot be placed (below) waits: the boss keeps fighting and it stays ready.

### The three attacks

Warnings are new constants of `TrapWarnings`, each its own length, sampled once when the attack starts, twice as long
with the assist ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169); the sweep and the counter warning keep their lengths and 1.5, [D171](DECISIONS.md#d171-the-redmobs-whip-and-the-bosss-sweep-and-counter-warning-follow-the-longer-warnings-assist-240-2026-11-30-amends-d13-d58-d68-d157-d169-d170)). The boss stands still and keeps facing the way it did until the attack ends, then has the ordinary 0.3 s recovery.

| | Rocks | Roots | Blow |
| --- | --- | --- | --- |
| Wind-up | 0.5 s per rock: the Forest stone's ground shadow grows small, medium, large | 0.35 s: five root burls on the floor, lips lifting, the tip showing, soil hops | 0.45 s: pale specks born on the dome's rim are drawn in to the boss |
| Boss pose (drawn since D174; before, held frames of the old boss) | two stamps a rock | the arm twigs plunged into the soil | the core flaring to white |
| Shape | 3 rocks, 16x16, a new one every 0.45 s, each over the hero's centre at the moment its shadow appears | 5 columns, 8 px wide and 48 px tall, at the hero's centre at the start of the wind-up and 32 and 64 px to both sides (24 px gaps) | the half ellipse in an 80x32 box on the boss's floor line, round its body centre (as the beetle's, D149) |
| Lethal | the rock while it falls and at impact; from the ceiling to the floor (0.65 s), through one-way platforms, as the Forest stone | exactly the drawn column: up in 0.1 s, held, down in 0.2 s, 0.6 s in all | one instant, at the end of the wind-up |
| Safe answer | keep moving: 16 px off the shadow (D166); a platform is no shelter | stand in a gap (10 px to spare), beyond the outer roots, or on a platform (64 px up) | be more than 40 px out, or over 32 px up |
| Boss is busy | 2.05 s (2.55 s assisted) | 0.95 s (1.3 s) | 0.45 s (0.9 s) |
| Afterwards (seen, D93) | a cracked rock for 0.5 s, then gone; grit | the roots sink, bark chips fall | the head-stomp blast's explosion at the dome's size (white flash, fireball fading to yellow-green `b8bc00`, sparks, flung chips, smoke; D204, below), shake |
| Wind-up sound / act sound | `boss_call` / `stone_impact` at each landing | `root_creak` / `root_thrust` (look-alikes share a sound, D93) | `boss_blow_charge` (`boss_blow_charge_long` with the assist) / `boss_blow` |

- **Yellow-green** `b8bc00` (OKLab L 0.77, hue 111) is at least 0.09 in OKLab from the spore and firefly limes and farther
  from gold, honey, the walk cue and the danger family. Only the blow and the head-stomp blast ([D204](DECISIONS.md#d204-the-forest-boss-answers-a-fourth-head-stomp-with-a-blast-2026-12-05-amends-d13-d157-d174)) use it; their flashes stay white.
- The blow's shake is the boss's (0.18 s, 1.25 px; the head-stomp blast's is 4 px, 0.35 s) and goes through `ScreenShake` (off with the option, D62).

### Poise: when a hit does not interrupt

- Sweep: from the crouch pose to the end of the damaging frame, **0.1556 to 0.4667 s** of the attack (0.2333 to 0.6222 s
  with the assist, which stretches the two wind-up poses evenly). The first pose and the recovery after the strike stay
  interruptible, as do walking and idle.
- Specials: the whole attack, wind-up included.
- A hit landed in a poise window takes its energy and shows its blood and sound, but causes no recoil and no counter. Only
  **one** such hit counts per attack; later ones are rejected like hits on the orange boss. The attack goes on, so a swing
  (0.5 s lock, D169) made into it leaves the hero inside it. A lethal hit still wins and cancels every attack.

### Where no special reaches (D59)

- The entrance (x 176-224, the hero's spawn frame) and the exit (x 504-528, where the portal opens): rocks are aimed at the
  nearest place beside them, a root over them is left out, and a blow whose dome would touch them does not start. A hero
  standing there faces the sweep and the counter alone. One narrow exception, the head-stomp blast (D204): it goes off under the
  boss's trunk wherever it stands, so it can kill the hero pogoing on the head over a span, never one beside the boss ([below](#the-head-stomp-blast-d204)).
- A respawned hero meets a sleeping boss on its throne. After a hero's death the attack under way plays on, harmless, so
  what killed him stays seen (a root bites with its first pixel, then rises), and no new rock is thrown; the boss's defeat
  removes every attack.
- The arena runs from wall to wall (x 112-528, floor y 304). The load fails if its floor is not flat, a solid block stands
  in it, or less than the blow's 80 px lies between the two spans (`BossArena`).

### Unchanged

Energy 12, the elixir path (4 swings since D317; 3 since #874, 2 before), the fireball damage (2 energy), the stomp bounce (D4; three in a row, then the head-stomp blast, D204), the harmless solid body, the
orange counter, the death reset and the victory walk (which now takes the tablet's piece first, D308).

### Code, tests and measured times

`Boss` chooses and holds the special; `BossAttacks` runs it (fixed storage), `BossArena` is the load check and
`effects.BossFx` (one per `Level`, pools 36 and 384, measured peaks 27 and 288 since D204, the blow's 22 and 173) its particles. The roots draw the lance
root's sheets through `EmberFissure.Column`. Allocation: 0.0 B/frame in 3 runs
(`AllocationBudgetTest.bossSpecialsThroughTheRealLevel`). Tests: `BossSpecialsTest`, `BossFxTest`, `BossFightRouteTest` (the head-stomp blast has its own, `BossStompBlastTest`, in its own section below).

Since D174 (the treant, its reach and the lift) the same scripted hero wins in **30.48 s** on the sword alone and meets the
lift on the way; the fireballs (10.55 s) are unchanged and the elixir fight, 3.65 s then, is **6.77 s** since #874 (the x5 elixir needed three sword hits, not two). Since [D317](DECISIONS.md#d317-the-boss-elixir-makes-the-sword-three-times-stronger-2026-12-24-amends-874) it takes four swings and **8.83 s** (`BossFightRouteTest.ELIXIR_SECONDS`, tolerance still 0.1 s). Before D174: **26.87 s** on the
sword alone, **3.65 s** with the elixir (29.20 and 3.65 s before D172's shorter special warnings; 27.12 and 3.37 s before
D169, whose blade is out 0.2 s after the press: he now presses while the boss is still on its way and steps back from a
sweep) and **10.55 s** with six fireballs (ammunition
resupplied by the test); one who only walks in and swings dies. These are machine times, not a player's; timing mastered player runs was dropped by the author, 2026-12-05
([#384](https://github.com/jlogicgames/edgard_in_kimeria/issues/384), closed as not planned).

**Web run, 2026-11-28** (release build, the served `forest-2` reordered to start in the boss room, frames stepped by script):
the root burls and then the columns, the blow's specks on the dome's rim, its flash and its yellow-green halo, and the
rocks' falls, landings and cracked frames were all seen, with no console error; the new sound files load. It found one
defect, fixed here: a root froze 1-2 px high when it killed. The rocks' ground shadow (the Forest stone's art) was faint on
this room's dark floor; since D323 it lies on the floor's pale lip. That run did not cover how the sounds are heard, the feel, fairness for a person or the desktop build.

**Author's check, 2026-11-28:** the author checked the fight in the running game and accepted it; no number changed ([#625](https://github.com/jlogicgames/edgard_in_kimeria/issues/625)).

## The head-stomp blast (D204)

**Status — 2026-12-05:** approved by the author in chat and built ([D204](DECISIONS.md#d204-the-forest-boss-answers-a-fourth-head-stomp-with-a-blast-2026-12-05-amends-d13-d157-d174)).
Accepted by the automated tests (`BossStompBlastTest`, `BossFxTest`, `AllocationBudgetTest.bossStompBlastThroughTheRealLevel`) with the
real hero physics, tracked in [#851](https://github.com/jlogicgames/edgard_in_kimeria/issues/851); PR 845. The author checked the look, the tell and the sound in the running game and accepted them (2026-12-05, [#851](https://github.com/jlogicgames/edgard_in_kimeria/issues/851), closed). The author decided on 2026-12-05 that the boss tells and blasts wherever it stands, a protected span included, so a hero can never pogo on its head for good (the narrow D59 exception below).

**Why:** the hero could bounce on the treant's head for ever (the stomp bounce, D4, never hurt it and no attack fired while he was
in the air), so a hero who never came down never fought. Now the head answers a run of stomps. It is not a special attack: it
has its own state, `STOMP_TELL`, no poise and no place in the choice by the hero's place.

### The rule (deterministic, D7)

- **Counted:** a stomp on the head while the boss walks, stands, recovers or tells (the bounce itself is unchanged, D4). A
  stomp while it does anything else, or while it sleeps, is not counted.
- **Reset to zero** by: the hero standing on anything but the boss (the floor, a platform, a lift); a sword hit or a fireball that
  lands on the boss; the boss beginning any sweep, special, counter or hurt (any state but walking, standing, recovering and
  the tell); its defeat; a hero's death; a retry or room reset (a new boss).
- **Tell:** after the **third** stomp the boss tells for the whole of the third bounce's flight. It stands still in the blow's pose
  (the core flaring to white), pale and white specks are drawn in from the zone's rim, and `boss_blow_charge` plays. It is
  not poised: a landed hit takes the tell back and the boss goes into its ordinary hurt and counter.
- **Trigger:** on the fall that would be the fourth stomp, when the hero is falling, his feet are within **8 px** over the head's
  top (or at most 24 px under it, a frame's fall at the slowest frame rate) and his body overlaps the body's columns, the boss sets
  the blast off instead of bouncing him. A hero who is not over the body then is not blasted: the tell goes on, the boss
  standing still, until he stands on something, a hit takes it back or 3 s have gone.
- **After:** the boss recovers 0.3 s like the other specials and its special clock restarts at zero.
- **The assist (D170, D171):** the tell's base length is `TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS` (0.85 s, one bounce's
  flight); the assist doubles it, and the tell then starts after the **second** stomp, so it is shown for two bounces (1.7 s) and
  `boss_blow_charge_long` plays. The third stomp then bounces as usual and the blast still goes off on the fall after it.

### The zone (the numbers)

- **Lethal:** the ellipse round the body centre, **160 px wide and 72 px up and down** from it (the body centre stands 23 px over
  the floor line), cut off at the floor line and at the arena's walls and protected spans. It reaches a hero over the head from
  his feet 8 px over it to a frame under it, at any place the trigger can fire from (`BossStompBlastTest` scans them), and
  stands 80 px out along the floor. Touching its edge is not reaching. The ordinary blow's dome (96 x 40 on the floor line), its
  wind-up, timing, sound and shake are unchanged; only its look is now this explosion at the dome's size (below).
- **Protected spans (D59), a narrow exception:** the tell starts and the blast goes off wherever the boss stands, the entrance's frame
  (x 176-224) and the exit's place (x 504-528) included, and **the zone is not cut at a span**: it is the full ellipse, drawn and
  killing at the normal size. The reason is who it can reach: it is set off only by the hero falling onto the head over the body's
  columns, and there is one hero, so nobody standing beside the boss on a span is a possible victim and the span cut protects no one
  (`BossStompBlastTest.aHeroBesideTheBossOnASpanIsNeverBlasted`: a hero who falls beside the boss is not blasted). What is lost: a hero
  on the boss's own head over a span is not protected by it; the ordinary blow keeps its refusal and every other special its cut
  (D59 unchanged for them). The zone is cut only at the floor line and the arena's walls (x 112 and 528, `BossArena.left` and
  `right`), so nothing is ever drawn or kills outside the room; the right wall and the exit's place are the same ground, so a boss
  against it has the right of its explosion cut by the wall (it is not slid inward: the wall is real and the burst keeps its size on
  the room side). At the entrance's frame the whole explosion fits (the left wall is 64 px further left).
- **Measured with the real hero** (60 fps, `Player` constants: bounce 335 px/s up, run 129 px/s): a bounce from the head to the
  same height lasts **0.85 s (51 frames)**, and the head's body is 24 px wide against the hero's 14, so he must move 19 px
  (0.15 s) to leave its columns. The least steering that was enough was 8 frames (0.13 s) and the latest he could start was
  frame 43 of 51 (0.72 s into the tell): **about 0.7 s of reading time** out of the 0.85 s.

### Safe answers

- Steer away during the third bounce (and land beside the boss, which ends the run).
- Land anywhere else: the floor or a platform (the run ends; the boss walks and fights as before).
- Hit it with the sword before the fall (the hit lands, the run ends, the boss recoils into its counter).
- Stop at three stomps: nothing happens before the third, and the tell can be walked away from.

### Look and sound (an explosion; the blow takes the same one at its dome's size)

The first version was the blow's even dome at twice the size (every dot left at once in one circle) and the author, seeing real
frames, said it did not read as an explosion: small, low contrast on the dark forest, the green halo lost in the boss's own yellow
eyes. It is now built as a fireball with debris, not a ring. Frames at 60 fps from the detonation (`BossFx.stompBlast`).
The author then decided (2026-12-05, [#851](https://github.com/jlogicgames/edgard_in_kimeria/issues/851)) that the ordinary blow
goes off as the same explosion, so the two read as one family: `BossFx.burst` is the same code path (`explode`) with the blow's zone
(the 96 x 40 dome, centred on the floor line, the fireball bursting 14 px over it). Sizes, distances and ranges scale by the
smaller of the two radius ratios (0.556), counts by the square root of the area ratio (0.577), lives and the pops' moments do not
scale. The wind-up, the lethal dome, the timing, `boss_blow` and the shake are untouched; the old uniform dome burst (a 56 px
flash, 32 dome dots, 30 spray dots and 10 chips) is gone.

| Layer | Blow (the same effect at the dome's size) | Head-stomp blast |
| --- | --- | --- |
| Flash on the floor line (white, then pale `e6ea7a`) | **74 px** (all a half-height flash can be in the dome's 37 px), 0.16 s; **56 px** pale, 0.22 s | **140 px**, 0.16 s; **100 px** pale, 0.22 s |
| Fireball (soft additive blobs on the body centre) | white **30 px** 0.11 s, white, pale and deep green **37 px** blobs (a glow is as high as the dome), 0.20, 0.22 and 0.30 s, and a white **37 px** blob 45 % of the radius out on each side so the fireball fills the dome's width | white **54 px** 0.11 s, white **84 px** 0.20 s, pale **92 px** 0.22 s, deep green `8a8e00` **80 px** 0.30 s: brightest in frames 1 to 4, mostly white at the start, green only at the end |
| Smoke and dust (neutral warm greys, normal blend) | **5** puffs, up to 22 px, rising 12 to 32 px, 0.6 to 0.95 s; **6** dust puffs, 8 to 12 px, rolling 19 to 41 px, 0.35 to 0.55 s | **8** puffs, 30 to 46 px, rising 22 to 58 px and drifting, 0.6 to 0.95 s; **10** dust puffs, 14 to 22 px, rolling 34 to 74 px out along the floor, 0.35 to 0.55 s |
| Shockwave ring (white streaks, secondary) | **25**, 2 px, from 30 % of the radii to the whole rim, 0.17 to 0.25 s | **44**, 2 px, from 30 % of the radii to the whole rim, braking, 0.17 to 0.25 s, ragged |
| Sparks (streaks, random angle biased up and out, brake after birth) | **63**, 1.5 to 3 px, reach 11 to 53 px (most short), 0.2 to 0.5 s, white, pale and `b8bc00`; **14** low ones, 22 to 47 px, 0.14 to 0.3 s | **110**, 1.5 to 3 px, reach 20 to 96 px (most short), 0.2 to 0.5 s, white, pale `e6ea7a` and `b8bc00`; **24** low ones skimming the floor, 40 to 84 px, 0.14 to 0.3 s |
| Embers and bark (3 to 5 px, thrown up and falling back on a gravity arc) | **8** embers and **9** bark and soil pieces, 0.5 to 0.8 s, lifted up to 32 px (as far as the dome lets them) | **14** bright embers and **16** bark and soil pieces (the lance root's colours), 0.5 to 0.8 s, lifted 22 to 58 px |
| Pops | **3**, the same moments: a pale glow of 24 to 32 px, **5** sparks and **2** chunks each | **3**, 45, 80 and 115 ms after the first (each +-12 ms): a pale glow of 44 to 58 px, **9** sparks and **3** chunks from a point of the body |
| Shake | 1.25 px, 0.18 s (unchanged) | **4 px, 0.35 s** (`ScreenShake.STOMP_BLAST_*`; none when the hero dies, off with the option, D62) |
| Tell | specks 50 to 150 per s from the dome's rim | specks **60 to 180 per s** from the zone's rim, then holding the rate |

- Every angle, reach, life and size comes from the seeded random (`BossFx`'s own stream, a seed repeats the blast, no new source), so the
  two sides, the sparks and the debris are never alike; a small lean tips more of them to one side.
- No new hue (D157, D174): white, the blow's `b8bc00` with its lighter `e6ea7a` and darker `8a8e00` tints (both already the boss's core
  and eyes), neutral grey smoke, and the lance root's bark colours. The fireball is white-pale in its first frames and fades to green,
  so no bright yellow-green lies over the boss's yellow face for more than a few frames; the face is clear again by frame 8.
- Every hard particle is born and ends inside the zone, over the floor line and on the stretch it is cut to (the ground between the walls; `BossFxTest` also runs grounds that end 12 px from the boss, as at a wall; the arc of a thrown
  chunk is checked at spawn and lowered until it fits); a soft blob's drawn box lies inside the zone's box while it is seen
  (alpha 0.2 or more). Against the right wall (the exit's place) the wall clips the explosion and the white-hot glow sits about 50 px left of the boss, because each blob is fitted inside the room: the author saw the frames and kept it as it is (2026-12-05, [#851](https://github.com/jlogicgames/edgard_in_kimeria/issues/851)).
- `BossFx` pools: 36 soft and 384 hard, peaks 27 and 288 from the head-stomp blast (the blow alone peaks at 22 and 173, with its specks; 40 seeds at 30, 60 and 144 fps, both warning lengths), 33 % headroom.
- **Sound:** the tell is the blow's own `boss_blow_charge` (`_long` with the assist); the blast is **`boss_stomp_blast`**, 0.85 s,
  lower, longer and heavier than `boss_blow`: a driven burst falling 1900 to 90 Hz, a deep thud, a slower boom under it and a low
  rumble (seeds 7913-7916, [SOUND_DIRECTION.md](SOUND_DIRECTION.md)). It plays hit or miss (D93).

### Code, tests and measured times

`Boss` counts the stomps, owns the state and the trigger (`resolveStompBlast`); `BossAttacks` (`Kind.STOMP_BLAST`) holds the
tell and the zone (`stompBlastReaches`), the walls cut it (`BossArena.left` and `right`), `BossFx.stompSpeck` and `stompBlast` the particles (the thrown chunks use `KimeriaParticleSystem.spawnArc`, a gravity arc).
Allocation: 0.1, 0.2 and 0.2 B/frame in 3 runs (`AllocationBudgetTest.bossStompBlastThroughTheRealLevel`; the hero's own update allocates in the
harness, so that scenario steps his fall with the shared gravity). `BossFightRouteTest` times are unchanged: the scripted routes
never stomp the head three times in a row.

On a span (D204, the narrow D59 exception) `BossStompBlastTest` pins, with the real arena and hero: the tell starts and the blast kills the pogoing hero with
the boss on the entrance's frame (x 200), against the right wall on the exit's place (x 516), half on the exit span, and on the
64 px of ground left of the entrance; the zone is cut at the walls and not at the spans (`theZoneIsCutOffAtTheWallsAndNotAtTheSpans`); a hero who falls
beside the boss on a span is never blasted; the escape by steering away on both spans (latest safe start frame 43 and 42 of 51, as on open floor, 43); and
the tell's specks and the explosion stay inside the walls at the normal size (flash at least 80 px, more than 150 dots, the burst reaching 60 px out at the entrance).
`aBossWhoseTrunkIsOnASpanNeverTellsAndTheHeroPogoesOn`, which pinned the old limit, is replaced by them, and `theBlastNearASpanFliesNoParticleOntoIt` became
`theBlastNearASpanFliesOverItAndStopsAtTheWall` on purpose (#851).

## The treant, its attack frames and the platform lift (#699, card)

**Status — 2026-12-01:** card for [#699](https://github.com/jlogicgames/edgard_in_kimeria/issues/699), decided by the
author the same day (every recommended answer: size C, the boss's own hue, the lift on its own clock) and built
([D174](DECISIONS.md#d174-the-forest-boss-becomes-an-ancient-treant-at-twice-the-size-with-drawn-attacks-and-a-platform-lift-699-2026-12-01-amends-d4-d13-d157));
the frames were accepted as the base. Choice 3 (keeping a sheet derived from a third-party pack in this public repository,
accepted 2026-12-01) is superseded: the author decided on 2026-12-05 to redraw the boss from scratch (D203, #829). Checked in the running game and accepted by the author, 2026-12-01 ("Author's check" below).
Where the build differs from the first draft of this card, the card says so: the sweep's box is shorter (15 px
past the body, so the sword still outreaches it), the counter's box also covers the arc over the head, and a special waits for
the hero's swing to end. The beetle summon of
[#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713) builds on this card (D175).

The forest boss becomes an ancient treant: dark bark, big antler branches, glowing eyes and a burning mouth. (The first sheet was
seeded from a third-party pack; since #829 / D203 every frame is original, and the measurements and the pose table below
describe the figure, not that pack.) Its fight keeps D157's structure (walk, sweep, orange counter, rocks, roots,
blow, poise) and gains a fourth special, the platform lift.

### Size (Choice 1)

Measured on the first sheet's idle frame (a figure with antlers y 26-62, head 62-88, chest 88-108, legs 108-123): the body without
antlers was about 30 x 61 px, the whole figure 56 x 97. Today's body box is 18 x 28 and the hero's 14 x 28. Three scales, as the player
meets them (the hero clears up to about 72 px with a jump, D166):

| | A: 1:1 | C: 0.8 (recommended) | B: 0.66 |
| --- | --- | --- | --- |
| Whole figure with antlers | 56 x 97 (about 3x today's boss) | 45 x 77 | 37 x 64 (about 2x today's figure) |
| Body box (antlers and arm twigs outside) | 30 x 60 | 24 x 48 | 20 x 40 |
| Jump over the standing boss | barely: about 50 px of flight above its head for 44 px to cross | easily: about 66 px for 38 | easily: about 77 px for 34 |
| Under the low platforms (48 px clear) | the head and chest pass through the platform | the head just fits; only the antlers pass behind the platform | fits; the antlers pass behind |
| Pixels | (the first sheet's) | scale 0.8 of that figure | scale 0.66 of that figure |

The recommended C keeps a body close to twice today's (48 against 28 px tall) and still lets the hero jump over it and
stomp it (D4 unchanged), and its body fits under the low platforms. With A the hero can hardly get past the boss without a
platform, so the lift would shut him on one side; harder, and the body would visibly cut through the low platforms.

Frames for C: **96 x 96**, facing right, feet on row 95, the trunk in columns 25-48.
Body box `rect(25, 50, 24, 46)`, measured from the finished frames by `tools/test_enemy_sprites.py` (D10), as today. The antlers are in no box: a sword through the antlers does not hit, a
stomp lands on the head.

### Colour (Choice 2)

The first sheet's bark was the decor trunks' brown and its core near the spore lime. Two ways:

- **Recommended: the boss's own hue.** Bark darkened and pulled toward wine-umber, so it stays apart from the decor bark
  (`4a2e1c`/`8a5a30`/`c08a4c`) and keeps the moon rim (D92); core and eyes in the yellow-green `b8bc00` family that the blow
  already uses (D157, 0.09 from the spore and firefly limes). The blow then reads as the core's own light. Recorded as the
  boss's own hue in the danger family table (docs/ART_DIRECTION.md), measured by `validateContrast`.
- **Alternative: the red danger family.** Crimson-black bark and `ff6b57` core and eyes like the other monsters. Loses the
  the first sheet's look; its red "hurt" core then means nothing.

Either way the orange counter tint stays over the whole sprite and is checked against the core colour.

### Poses: which clip plays what

| State | Frames | Source |
| --- | --- | --- |
| Throne (dormant) | 4 (3 drawn) | the death clip's last frame, the standing husk, one eye hollow smouldering dark and then lighter yellow-green; wake switches straight to the walk (D173, unchanged) |
| Walk | 8 at 0.1 s | a contact-and-pass cycle, the arms against the legs |
| Idle, recovery | 8 at 0.1 s | the mouth breathing, the head rising a pixel |
| Normal sweep | 4 (wind-up 2, strike, recovery) | a crouch with the arm raised, the arm tucked low, a low swing with a flat trail at the knees (drawn 48 px long, three times the attack box: it starts as a thin tail low behind the legs, rises unbroken past the body (part of every trunk row stays bare, as the sprite test wants) and swells along the arm to the claws; only the last 16 px lie in the attack box and hurt, the rest is the swing's tail, which the sprite test allows behind the box's left edge), then the follow-through |
| Counter (orange) | warning 2, strike 2, recovery 1 | the arm raised overhead with white eyes, then the tall crescent |
| Recoil | 3, alternating with the white silhouette | thrown back, the mouth reddening |
| Death | 6 at about 0.133 s (0.8 s) | the glow going out, the husk stays standing, then crumbles into 14 bark chips (`BossFx.bark`) as the boss is removed |
| Rocks | 2, one stamp per rock | a heave with the arms up, then a slam: each stamp shakes a rock loose |
| Roots | 2 | low with the arms spread, then the arm twigs pushed 3 px into the soil |
| Blow | 3 | the stance with the mouth flaring one, two and three steps up to white, the eyes white on the last |
| Lift | 6 | a crouch, then reared up with the arms raised, through the wind-up and while the platforms rise |
| Summon (#713, D175) | 3, own row (9) | the arms and antlers rising, raised, the mouth flaring pale |

53 drawn frames on a sheet of 8 columns and 10 rows, 768 x 960 (the tenth row is #713's summon). Lit from above only (D168's rule for the hero): the antlers and arm twigs are one pixel thick, so a three-sided moon rim would paint them pale from end to end. The sweep and the counter never share frames;
the low sweep is still jumped over and the tall crescent is not, which keeps their answers apart (jump over the sweep, back
off from the counter).

### Weapon

The treant has no axe. The sweep is a low swing of its branch arm; the counter is a tall crescent. Boxes, in
the 96 x 96 frame, measured from the drawn trails: sweep `rect(48, 84, 17, 10)` (low, jumped over as today, 15 px past the
body as the axe reached, so the sword's 22 px still outreach it), counter `rect(25, 37, 52, 59)` (chest to feet and over the
head, 28 px past the body: back off, as today). The sounds `boss_sweep`, `boss_sweep_counter` and
the two wind-up cues are re-voiced from an axe whoosh to a creaking branch swish (`kimeria-sound`); every doc line that
names the axe is rewritten.

### The sheet is original (Choice 3, superseded by D203, #829)

The first sheet was seeded from a third-party pack and could not go under the open licence of #774. On 2026-12-05 the author
decided to redraw it. `art/objects/enemy/boss.grid` is now drawn from scratch, frame by frame: a hunched bark giant, a face worn
into the trunk (a sloping brow, two glowing eyes, a nose ridge), two bough antlers on the crown (one tall with four tines, one
shorter with a broken tine), a heavy near arm and a far arm that end in three one-pixel claw twigs, two root legs, and a burning,
burning mouth (yellow-green, from a slit to a gape) in the lower face, its only glow besides the eyes (the author rejected an orb, a
hole in the belly and stripes on the belly; the near arm hangs from a shoulder under the torso, its elbow behind, never from the chin). Sheet layout, frame
size, frame names and counts, the body box, the trail boxes and every timing are unchanged, so no Java changed. Motion plan per
clip: walk, a contact-and-pass cycle with the arms swinging against the legs and the antlers lagging; idle, the mouth breathing
with the head rising a pixel; sweep, a crouch with the arm raised and then tucked low, a flat swing along the floor and a
follow-through; counter, the arm raised overhead with white eyes, then a tall crescent; recoil, thrown back with the mouth red;
death, the glow going out until the husk stands; rocks, a heave with the arms up and a slam; roots, the arms driven low into the
soil; blow, the mouth flaring to white; lift, a crouch and a rise with both arms up; summon, the arms and antlers reared and the maw
and eyes pale yellow.

### What the size changes

- Throne: the boss stays at x 448, its feet on y 304; its antlers stand behind platform 103 (wake distance 160 px unchanged,
  measured from the bigger body's centre).
- Blow dome: from 80 x 32 to 96 x 40 round the body centre, so it still reaches 36 px beyond the body; answer "more than 48 px
  out or over 40 px up". `BossArena`'s room between the spans grows to 96 px (it has 280).
- Choice distances: blow at most 56 px (was 48, +8 for the wider body), rocks beyond 160 px, unchanged.
- Entrance and exit spans (D59), victory walk and portal: unchanged; the load check uses the new boxes.
- The Tiled marker stays 32 x 32; the code places the 96 x 96 frame with the feet on the floor.

### The platform lift (fourth special)

**What the player sees:** the treant crouches, groans and rears up with its arm twigs raised; the four platforms grind up
32 px with a rumble, falling grit from the room top and a screen shake. For six seconds they hang out of reach (low ones 96,
high ones 128 px over the floor; a jump reaches about 72), while the boss fights on below. Then they grind back down, with
the same rumble and grit.

- **When (D7, Choice 4):** recommended: the lift is ready 10 s after the wake and 10 s after the platforms are back down. A
  ready lift starts, before the other specials, when the hero is on the floor (it takes the platforms away from him). It
  never starts while they are up. The lift runs on its own clock and is not counted in the special cycle; #713's beetle
  summon (every third ready special, D175) keeps its place, and when both are due the lift comes first and the summon stays
  due. No special, the lift included, starts while a summoned beetle is alive (D175); the summon may start while the
  platforms are up. Alternative: the lift as one more slot in that cycle (place, place, summon, lift).
- **Wind-up:** 0.6 s, a new `TrapWarnings.BOSS_LIFT`, twice as long with the assist (D172). Wind-up sound a deep groan
  (`boss_lift_call`, new); act sounds `wall_rumble` for exactly each move and `grit_fall` (#239); no lever's wall has them any more (D332).
- **Timing:** rise 0.5 s, held 6.0 s, descent 0.5 s. The boss is busy for the wind-up and the rise (1.1 s, 1.7 s assisted),
  then recovers 0.3 s and fights on. The special clock (3 s) runs again from the end of the rise.
- **Poise:** the whole wind-up and rise, like every special: one hit lands, no recoil, no counter.
- **A hero on a platform as it rises** (he jumped on during the wind-up) is carried up; he can drop down any time. A hero
  up there is what calls the rocks (D157), so a raised platform is no hideout.
- **A stomp bounce off the boss's head (48 + 72 px)** reaches a raised platform. Recommended: allow it, a skilled answer (a run of
  head stomps ends in the head-stomp blast, D204, so it is no standing pogo).
- **Safe answers from the floor while they are up:** sweep: jump over or back off; counter: back off; rocks: keep moving
  (16 px off the shadow); roots: stand in a gap or beyond the outer roots (the platform answer is gone); blow: more than 48 px
  out. Every attack keeps a floor answer.
- **Effects:** `ScreenShake.LEVER_AMPLITUDE_PX` for each move (off with the option, D62); `EnvironmentFx.ceilingGrit`
  extended to one wide burst over the arena, x 112-528 (today it runs one narrow burst at a time).
- **Reset:** the hero's death puts the platforms back at rest at once with the room reset; a pause, a death or a room change
  stops the looping rumble. At the boss's defeat raised platforms come down with the normal descent; the victory scene
  already drops through one-way platforms.
- **Map:** the four `Platform` objects (ids 100-103) become moving one-way platforms (the `Escalator` lift, vertical, driven
  by the boss instead of a lever) drawn as objects; their picture is removed from the `Background` layer. Gates:
  `check_tiled_links.py` (passages stay at least 48 px, D167), `validateParallax`, `RoomCardsTest`.

### Checked so far (2026-12-01)

Automated: `BossLiftTest` (the choice, the wind-up with and without the assist, rise, hold and descent with the
rumble, grit sound and shake, a hero carried up, a raised platform out of a jump's reach, the reset, the defeat and every
floor answer with the platforms up),
`BossCombatTest`, `BossSpecialsTest`, `BossFightRouteTest`, `BossFxTest`, `AllocationBudgetTest` (the lift path included; the head-stomp blast's tests are in its own section),
`tools/test_enemy_sprites.py`, and every gate of `:core:check`.

**Web run, 2026-12-01** (release build, the served `forest-2` reordered to start in the boss room, frames stepped by script,
the scripted sword route's keys replayed): the treant on its throne and the four platforms drawn as objects; the recoil
flash, the orange counter warning and the crescent, and the roots were seen. The replay drifted from the headless route
after about 6 s and the hero died, so the lift, the rocks and the blow were not seen in the browser, and no sound was heard.
Desktop was not run by an agent.

### Author's check

**2026-12-01:** the author completed the game in full, checked it and accepted it: the size and the frames, the attack
animations, the lift seen and heard, the fight and the three re-voiced and new sounds; no number changed (the platform,
desktop or web, was not stated; [#699](https://github.com/jlogicgames/edgard_in_kimeria/issues/699)).

## Beetle summon (#713, built)

**Status — 2026-12-01:** the card was approved by the author and built the same day, after #699 was merged
([D175](DECISIONS.md#d175-the-forest-boss-summons-three-flying-beetles-713-2026-12-01-amends-d157-d145-d146),
[#713](https://github.com/jlogicgames/edgard_in_kimeria/issues/713)). Checked by automated tests. On 2026-12-01 the
author completed the game in full and accepted it, the two sounds and the summon frames included; no number changed (the
platform, desktop or web, was not stated).

The boss calls three flying beetles (D145) that hunt the hero and dive at the spot where the hero stands, one at a time.
The hero has met the beetle in `forest-roost`: the answer is the same, get clear of the drawn line.

### Number and choice

| Item | Value |
| --- | --- |
| Beetles per summon | 3, which is also the cap; fixed storage, built at level load |
| When (D7) | every **third** ready special is the summon, wherever the hero stands; the two before it are chosen by place as today. No chance. The platform lift is not counted: it runs on its own clock (D174), goes first when both are due, and the summon stays due |
| Next summon | the special clock stands still while a summoned beetle is alive, so no special and no new summon starts until all three are gone; it then runs its 3 s from zero |

With a special ready every 3 s, the first summon comes after about 10 to 12 s of fighting. The scripted elixir fight (four swings,
8.83 s) ends before it.

### Wind-up

- `TrapWarnings.BOSS_SUMMON_WARNING_SECONDS`: **0.5 s**, 1.0 s with the assist, sampled once.
- The boss stands, raises its branches and its core flares (three frames, sheet row 9: drawn in `boss.grid`: the arms swung up, the head and antlers
  reared, then the core and eyes pale). Heard: `boss_summon_call`, its own rising
  call. Seen: specks gather at the places the beetles will come out of.
- Poise through the whole wind-up, as every special: one hit lands without interrupting it, and a lethal hit cancels it.
- After the wind-up the beetles come out (after that frame's sword hit; later by the moment it takes the hero to leave a
  place he is in), the boss has the ordinary 0.3 s recovery and goes back to walking and sweeping.

### Entry, flight and behaviour

- **Entry (D103):** three fixed places high in the arena (left of centre, centre, right of centre, under the ceiling and
  above the platforms at their highest), worked out by `BossArena` from the room and checked at load: inside the room and
  the view, clear of solids and platforms, off the protected spans. A beetle never appears on the hero. Each arrival has
  a burst of specks, and the summon one sound (`boss_summon_arrive`).
- **Flight:** each flies from its place at 160 px/s to a point whose body bottom is **56 px** over the surface under the
  hero, the three 32 px apart (left, over him, right), and then follows at the chase speed (70 px/s): above the standing hero and the standing sword (46 px), within a
  jumping shot, and within the met beetle's 64 px dive. It passes in front of one-way platforms (D175 amends D146 for
  summoned beetles only).
- **Same as the met beetle:** the 0.5 s notice in body language (on arriving), the commit within 48 px with a clear
  straight line (a platform anywhere over the hero's head stops it: shelter), the locked spot, the 0.4 s wind-up (0.8 s assisted), the 0.25 s
  dive, the burst and its shape, harmless contact, the sword and stomp bursting it, the quiet kills.
- **Different:** it hears the hero anywhere in the arena and never loses interest, so every one ends in a dive, a sword
  burst or a quiet kill.

### Fairness

- **One dive at a time:** a beetle commits only when no other summoned beetle is winding up or diving and **1.0 s** has
  passed since the last burst or kill. The first to commit is the first in entry order that can.
- **One threat at a time with the boss:** a beetle commits only while the boss walks, stands or recovers; never during a
  sweep, a counter or a special. While a beetle is committed (0.65 s) the boss stands and starts no sweep. A sword hit on
  the standing boss still starts the counter, which cannot hurt until after the dive has ended.
- **Safe answers:** run 47 px from the end of the line either way, jump over the blast as it lands, or stand under a
  platform.
- **Sword only:** nothing has to be killed. Every summoned beetle ends itself by diving, so the hero baits each dive and
  walks out of it. A sword hit on one still bursts it and catches the hero.
- **A burst hurts only the hero**, never the boss.

### Arena (D59)

A beetle does not commit when its burst, anywhere from the start of the line to its end, would overlap the entrance or exit
span; a hero standing there is safe from beetles, the same refuge as from the other specials. A respawned hero meets a
sleeping boss and no beetles.

### Overlaps

- One swing that reaches a beetle and the boss: the burst kills the hero first, so the boss takes no hit (the rule for a
  hero already killed).
- One fireball that reaches both: the beetle takes it, the ball is spent, the boss is untouched.
- A quietly killed beetle leaves its body (D101): harmless, crumbled or burnt as always. A body still lying when the next
  summon starts crumbles then, since its storage is reused.

### Reset

| Moment | What the beetles do |
| --- | --- |
| Hero dies | a dive under way finishes and is seen, harmless; the others hover and commit no more |
| Retry | the room is rebuilt: no beetles, no bodies, the cycle starts again |
| Boss defeated | every live beetle drops out of the air in a puff and is gone, no burst; lying bodies stay |

### Code, tests and measured times

`Boss` chooses and holds the summon (`State.SUMMON`); `BossSummon` owns the three beetles (made with the boss, reused) and
the fairness rules; `FlyingBeetle` gains the summoned mode (`ARRIVE`, the hover); `BossArena` holds the three places and
their load check. Tests: `BossSummonTest`, `BossFightRouteTest` (the sword fight meets the summon and takes **29.32 s**),
`AllocationBudgetTest.bossSummonThroughTheRealLevel` (0.1 to 2.9 B/frame in 3 runs, ceiling 8). `check_contrast.py`
measures the summoned beetles where they hang and where they come out (D175).

## Retry, elixir and completion

Death rebuilds the boss at full energy and throne, respawning the hero at 176,256 with
the existing arrival animation. Consumed elixir is run-only inventory state, outside room
rollback. The healer, who stands in `forest-4`, takes the Bat, the Mushroom and the fixed price in coins (six) after verification; the coins are those of the whole Forest, counted from the first level on (D227, #959), and an ingredient or a coin left in an earlier level is reached by the healer's way back across levels (D262),
then calls `drinkBossElixir("forest-4")`; no automatic artifact activation occurs.
[HEALER.md](HEALER.md) describes the implemented dialogue and collection-return policy.
The encounter locks on choosing the fight: no return or onward passage until boss defeat,
and no repeated bargain on retry, with one way out ([D183](DECISIONS.md#d183-after-repeated-deaths-in-the-boss-fight-without-the-elixir-the-healer-offers-the-way-back-763-2026-12-02-amends-d26),
#763): while the elixir is not drunk, deaths in the boss room are counted, and after the 10th the healer opens at the black of
the death fade and offers to send Edgard back to gather what is missing ("Go back and gather") or to fight on. After a refusal the next
offer comes after 15 more deaths counted from the refusal, then 20, 25 and so on, never stopping. Accepting lifts the lock, resets the
guardian and the level's mutable world to authored (keeping the loot already secured and the monsters already killed) and returns
Edgard along the healer's way back (the last room before the boss from which the elixir can still be gathered, across levels when it must; [D227](DECISIONS.md#d227-the-healer-asks-a-fixed-price-in-coins-of-the-whole-forest-2026-12-11-amends-d6), D262, [HEALER.md](HEALER.md)); the count restarts from 10 if he fights again without the elixir. The count is run state only, never saved.
The effect applies only to this boss and ends immediately
on its defeat; Restart Level, next level, New Game, Continue and exit also clear it.
The removed `bossEnergyMultiplier` must not be restored or combined with this multiplier.

Boss death immediately stops control and damaging interactions. At the end of the 0.8 s
death animation, remove the boss from the room objects and stop drawing it. Keep only its
completion state so the hero begins and finishes the protected victory scene. The camera stays fixed.
The hero comes down to the exit floor through any one-way platform. Terrain, traps, input, contact and falling cannot
block or kill this scripted scene. It has seven beats (the tablet's piece, [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167), [D308](DECISIONS.md#d308-the-guardian-leaves-a-piece-of-the-healers-tablet-and-the-tale-tells-why-994-2026-12-18-amends-d199-d123)):

| Beat | What happens | Time |
| --- | --- | --- |
| 1. The fall | the guardian's death animation, as before | 0.8 s |
| 2. The piece | a `TabletPiece` (16x16, one frame, [ART_DIRECTION.md](ART_DIRECTION.md#the-tablet-piece-994)) fades in on the floor under the place where the guardian stood | 0.6 s |
| 3. The walk | the hero, from either side and from any place the kill was landed, walks to a stop 32 px short of the piece's centre, on his own side of it (over the place where it appears he steps back; a side past the room's wall gives way to the other) | the walk's own length |
| 4. The stop | he stands facing the piece | 0.7 s |
| 5. The step | he steps up onto the piece at half his walking pace and takes it: the piece is gone | 0.5 s |
| 6. The wave | only the `RippleEffect` wave runs, centred on the piece, with numbers of its own (below) and `tablet_piece.wav` ([SOUND_DIRECTION.md](SOUND_DIRECTION.md)); he stands until it has ended; no sparks, no ring, no other particle (#136) | 2.7 s |
| 7. The leave | he walks to the centre of the amber portal; there the standard leave ripple and level-exit sound play | the walk |

The wave of the piece against the coin ripple (`Level.PIECE_RIPPLE_*`; `RippleEffect.COIN_*` and the F3 ripple keep theirs): 2.7 s against 0.75 s, radius 480 against 120, strength 42 against 12, frequency 15 against 60, decay 7.5 against 30. The ring is widened with the push (frequency and decay a quarter) so that the ring does not fold the picture; and the wave is guarded: within three strengths of its centre and of the picture's edges the push fades out, so nothing is mirrored or smeared there. The shader counts the radius in picture heights, so 480 reaches about 270 px on the 640x360 picture.

The piece is a thing of this scene only: no HUD slot, no pickup flight, never saved and never rolled back ([D132](DECISIONS.md), [D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205) unchanged).
The scene is in the world, not in the book (D217 is untouched: the hero has no control, but it is a beat of the fight, not a story page). Pause works throughout.
On reaching the portal floor and centre, the hero stops and the standard leave ripple
and level-exit sound play. The hero vanishes halfway through the 0.20 s ripple hold. After the hold,
completion is latched before calling the existing `loadNextLevel`, which opens the post-boss healer
dialogue (`HEALER_VICTORY`, which names the piece) and saves the next level as every completion does ([D226](DECISIONS.md#d226-entering-a-room-saves-the-run-2026-12-11-amends-d6-d8-d205)). Checkpoint contact and F5 are blocked throughout
a map containing a boss,
including before entering its chamber. The separate F4 developer level-skip remains a
deliberate debug tool.
Tests: `BossCombatTest` (the scene from the left, the right, over the piece, by a wall and mid-air), `KimeriaGameDeathTimingTest`, `AllocationBudgetTest`. The times above are those of the build, scripted. The author saw the first version in play (playtest 10, F5: the wave too weak and too short); Nobody has watched this one in the running game or heard its sound: the author accepted it so and [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167) was closed without that check (2026-12-22). Later that day he saw this version on a macOS desktop and accepted it ([PLAYTEST_11.md](PLAYTEST_11.md)); web and phone are not checked and stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368). The author listened to the new sound and likes it (2026-12-23).

**Update (2026-12-22):** the author saw the first version on 2026-12-19 (web build on an iPhone) and asked for a wave three to four times
stronger and longer, with a stop before the piece ([PLAYTEST_10.md](PLAYTEST_10.md) F5); the beats above are that change. The sound was not mentioned.

## Issue #160 validation (2026-10-24)

All **207 core tests** passed. Focused combat, directional-input, boss-feedback and artifact
inventory suites passed, followed by `:core:check`, the desktop JAR and TeaVM release builds,
localization validation, authored-sprite validation and named-parameter validation against
base `998c138`.

A debug-assisted browser input/render smoke used F2 invulnerability and F6 twice to reach
the healer, then clicked the “Enter the boss fight” button and approached with D. Holding K
for 800 ms landed the first swing; a fresh 140 ms K press during orange left energy at 11/12
in both captured views. After orange ended, a fresh 160 ms K press reduced energy to 10/12 and showed
the expected blood and new orange phase. This confirms the visible protection and accepted
hit in that debug-assisted encounter, but does not measure unassisted balance.

A second no-elixir browser smoke checked fireball charges. A vulnerable sword hit reduced
energy to 9/12. Holding L for 160 ms during orange consumed one charge (3→2) without changing
energy. After orange ended, a fresh 160 ms L press reduced energy to 7/12, consumed one more
charge (2→1), and showed blood plus a new orange phase. Manual elixir testing remains pending.

## Historical validation record (#73/#75)

The dated checks in this section document the earlier design, before issue #160 made the
orange retaliation invulnerable. References below to counter damage or feedback are
historical observations and do not describe current behavior.

`BossCombatTest` exercises the real forest map, player input and room update order with
rendering disabled. It covers throne/wake/pursuit, one damage per swing, normal and elixir
energy, interrupting wind-up/active/completion frames, historical counter damage without interruption,
jump-and-retreat after full sword recovery at 30/60/120 steps per second, top/body contact,
missed-attack shake, reset/arrival with retained elixir, lethal counter damage and exactly-once
completion after the protected walk. `ArtifactInventoryTest` covers clearing the effect at
run/level boundaries. Room tests matched the authored three-room map of that time (the boss's room has stood in `forest-4` since D262) and reject the old
automatic artifact bonus.

2026-10-15 local checks:

- Final desktop and TeaVM release builds succeeded.
- All 89 core tests passed after the completion-boundary sample was corrected. The repeated
  failure was handed to the author under the working agreement; the author explicitly
  authorized the corrected rerun.
- Actual browser rendering/input were checked at approximately 120 FPS: throne at entrance,
  waking/pursuing on approach, orange counter warning after a wind-up interruption, a
  sword/recovery/jump-and-retreat sequence, and death returning to the chamber entrance.
  A temporary local preview booted directly into the room; those preview hooks were removed
  from source and are not part of the shipped game.
- Snyk transmission was rejected by automatic review; the author selected local checks only.

Human validation: the author played the boss encounter through on keyboard and on a
physical gamepad, and accepted that version for the test build (reported 2026-10-20).
That review predates #155, which clarifies the elixir's scope for magical fireballs.
Touch play (**Cancelled, D61**) and
release regression/teaching/timing checks are deferred to
[PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#boss-combat-teaching-and-replay-time).
The automated and limited browser checks above retain their recorded scope.

## Visible health and hit feedback

The active boss room shows a fixed HUD bar with twelve image segments, including while the
boss sits on the throne and during the protected victory scene. It disappears with the room
or level. The label is localized in all five supported languages; a green potion and `x3` (`x5` before D317, `x10` before #874) indicate the
consumed elixir and remain on boss retry. No automatic artifact bonus is implied.

Each accepted sword swing or fireball triggers one 75 ms impact sound and a 250 ms glow/fade over the lost slots.
A sword hit also sprays a 32-droplet crimson blood spray at the contact side (48 droplets with 1.8x thickness, 4x trails
and a brief impact shake while the elixir is active); only an empowered sword hit uses 48 droplets and impact shake.
A fireball sprays no blood ([D99](DECISIONS.md#d99-blood-comes-only-from-the-sword-a-fireball-hit-sprays-none-397-2026-11-18): blood comes only from the sword, and the elixir never changes a fireball's damage, look or sound): its impact is the fireball's own heavy burst of flame
(`FireballFx.heavyHit`, #397), drawn over the boss's hurt flash, with no impact shake.
Hits rejected during orange retaliation produce no landed-hit feedback; a rejected fireball still shows its light burst. Vulnerable lethal
hits still show their impact. Missing a swing or bouncing off the head produces no
sword-damage feedback.

On death, remember the boss's actual remaining energy. The rebuilt boss immediately has
full real energy, but its displayed bar fills from the remembered value to full over **250 ms**
with one quiet restoration cue. This happens inside the existing camera pan/appearance;
there is no extra delay, text message, confirmation or input lock. Even an undamaged boss's
frame briefly glows on retry. Pause freezes the animation and does not replay its sound.
A fresh level/room entry does not play the retry cue. Feedback uses real gameplay time,
so death slow motion does not stretch it, and visual state never affects combat health.

Blood uses code particles with gravity, streaks and brief floor splashes (up to 0.9 s),
including on the lethal hit; contact and stomping emit none. Since #285 step 3 the drops live in
`effects.KimeriaBloodSystem`, one fixed-array, allocation-free system owned by the level's `RoomFx` (`RoomFx.blood.spray(...)`
from `Boss`; no object is created per hit, 0.0 B/frame measured by `AllocationBudgetTest`), with the same
formulas and random-call order as the earlier per-hit object (pinned by `ParticleGoldenTest`).
A monster killed by the player's sword gets a light version of the same spray (#319, D65): 12 drops
(`KimeriaBloodSystem.LIGHT_DROPLETS`) through `RoomFx.blood.sprayLight` via `Enemy.hitBySword`, same crimson, slower and
smaller drops with shorter streaks, from the near edge of the body away from the hero. Fireballs (on the boss too), thrown stones and stomps
spray nothing.
The star texture has been removed.
Planned extra effects for the boss ground strike, empowered hit, counter and death (not built): [#474](https://github.com/jlogicgames/edgard_in_kimeria/issues/474).
The bar is a blackened-iron plate with a riveted rim, mulberry end gems and a bone-horn crest with an ember eye (the boss's own materials),
holding twelve faceted rubies; an empty slot is the same silhouette as a hollow socket ([art direction](ART_DIRECTION.md#boss-health-bar-playtest-2-f31-543); drawn in `art/ui/boss/`, exported by `tools/boss_hud_sprites.py`).
The frame and filled/empty slots are independent PNGs in
[`assets/images/ui/boss`](../assets/images/ui/boss/README.md). Dimensions and gaps are grouped
in `BossHud`; equivalent-sized art replacements require no code change. The short impact
and restore WAVs are independently replaceable too.

`BossFeedbackTest` covers refill duration, elixir feedback (the three slots lost by one elixir hit) and removal of effects
from the previous attempt. The gameplay integration tests check one sound per accepted swing,
no new feedback during invulnerable retaliation, full actual energy during the display refill,
no repeated cue and the unchanged arrival duration.

Follow-up verification on 2026-10-15: all **94 core tests** passed at the time; desktop and
TeaVM release builds succeeded. Real libGDX framebuffer checks verified normal/empty slots,
Ukrainian label, elixir icon, partial restoration during arrival, full restoration, and sword
impact feedback during the counterattack. Those counter-feedback observations predate #160.
The capture harness used isolated preferences and was removed afterwards.

Follow-up on 2026-10-16: the reported hit-and-retreat sequence was reproduced in a failing
regression test before the fix. All **98 core tests** then passed, including repeated normal
interruptions over three counter cycles, approach-range hits after the first counter,
ordinary recovery interruption and the then-current nonrecursive damage during counter recovery.
That counter-damage behavior was superseded by issue #160. The full
second attack row is used for preparation, strike and recovery; normal attack timing and
the existing counter escape allowance are unchanged.

## Author adjustments, 2026-10-16

Normal attack now uses the **7th sheet row**, counterattack the **3rd**, counting from one.
Both the full normal animation and the counter strike play at **1.5x their previous speed**:
1.4 → 0.9333 s and 0.3 → 0.2 s respectively. This supersedes the earlier half-player-speed
normal requirement. The 1.15 s counter warning remains unchanged for the existing sword
recovery and jump-away allowance. Pursuit, health and recovery durations are unchanged.
The lethal axe boxes follow the newly assigned rows.

In a developer run ([D316](DECISIONS.md#d316-builds-handed-out-carry-no-tester-tools-2026-12-23-ends-d222)), **F6** starts the normal fade into the next room, securing pickups just like the room exit.
It ignores paused gameplay, an active fade, death/arrival, victory and the last room. It
never completes a level or writes a save. For a fresh run: **F4** reaches `forest-4`, then
**F6 eighteen times** (seventeen rooms on, then out of `forest-flight`) opens the healer; choose the fight to enter forest-boss. F5 remains blocked on the boss map.

Regression checks cover actual F6 input dispatch and fade from room to room, no-op in the
last room/while paused, exact one-based art rows for every attack pose, accelerated durations,
and removal from the room after death without stopping the exactly-once victory sequence.

## Additional author adjustments, 2026-10-16

Attack speed increased by a further **50%**: the total multiplier is now **2.25x** the
original speed. Normal attack is approximately **0.6222 s** (previously 0.9333 s); the
counter strike is approximately **0.1333 s** (previously 0.2 s). Rows, damage windows within
the animation, movement and energy remain assigned as above. Counter warning and recovery
remain unchanged, preserving time to finish the hero's sword attack and jump away.

During boss death and the protected hero exit, the entire active room now continues its
normal update/cleanup pass: fireflies, any torch fire, moving platforms,
enemies and hazards. Queued visual effects still spawn and finish. The hero uses the same
scripted movement and remains protected from damage and terrain. Pause still stops updates;
completion/save was latched exactly once after the hero left the viewport. The portal now ends
the walk under D123 (#658). No torch stands in the arena since #1180; the test adds its own.

The victory regression exercises real fireflies, a burning torch and a detonating bomb, verifies
movement during the exit and pause behavior, and checks that the living world cannot kill
the scripted hero. The completion-frame interruption check follows the new attack duration.

## Solid body and blood, 2026-10-16

Body contact no longer kills. Horizontal overlap is resolved on the hero's arrival side;
terrain is respected when the boss crowds the hero against a wall. Falling onto the head
still bounces, and jumping into the underside is blocked. Active sweep and counter strikes remain lethal.

The impact-star image and its render/timer code were deleted. Each landed sword hit now
sprays 32 blood droplets (48 empowered) through `RoomFx.blood` into `effects.KimeriaBloodSystem`, directed away from the attacker, with
gravity, red streaks and brief floor splashes. It lasts up to 0.9 s, survives lethal hits
and is cleared with the room on a retry. The system draws with the cached white
quad like other procedural effects, so no new image or particle texture is required. Its capacity is 96 drops
(`RoomFx.BLOOD_CAPACITY`); the measured peak is one empowered spray, 48 (`KimeriaBloodSystemCapacityTest`); with sword-kill sprays (12 each, one kill per 0.5 s swing, D169) beside it the measured peak is 72 and the capacity stays 96 (D65).

At the time, all **104 core tests** passed, and desktop/web builds succeeded. Regression
checks covered blocking held movement from both sides without damage, safe stomp and close
sword contact, counter-hit feedback, and finite particle motion/cleanup. A real libGDX
framebuffer check confirmed the red spray is visible against the boss-room fog and background.

Author tuning: blood droplet count, sizes and streak lengths were halved; floor splashes
are thinner and colours use a darker, less saturated red to match the room palette.

Victory transition fix: advancing to the next level now creates a fresh player before
loading, matching room transitions and Restart Level. The protected exit flag and outgoing
animation can no longer freeze the hero when the final boss wraps back to forest-1.
A regression completes the boss exit, invokes the real level-advance/save path, and checks
movement, running animation, sword input and jumping on the shipped first-level map.
All **105 core tests** pass; desktop and web builds succeed.

The planned next story beat is a separate healer dialogue after the automatic exit and
before the next level (#86), reusing #84's character and dialogue system. The healer's
continuing role as Edgard's guide is recorded in [STORY.md](STORY.md) and D14. This scene
is accepted direction, not part of the currently implemented victory flow.

## Healer integration, 2026-10-16 (#84)

The pre-boss healer, one-time recipe payment and repeated collection returns are implemented;
see [HEALER.md](HEALER.md). F6 into the final room now opens that dialogue first. The effect
applies only to this boss encounter and ends immediately on boss defeat. While active, each
sword hit emits 48 droplets and its own brief impact shake, including the lethal hit.
120 core tests and desktop/TeaVM release builds pass locally. Dialogue/About rendering was
checked in both languages. At the time of this change the post-boss #86 scene was not
included; it has since been added (see [HEALER.md](HEALER.md) and [MVP.md](MVP.md)). The
author has since reviewed the encounter in play on keyboard and a physical controller
(2026-10-20); touch comfort is **Cancelled (D61)**, formerly deferred to [PRE_RELEASE_TODO.md](PRE_RELEASE_TODO.md#devices-and-controls).

## Removed legacy ambience/mechanic

Bat proximity no longer slows gameplay. Death retains its own deliberate slow-motion
presentation. Fog is in the menu backdrop and, since D353, low in the Swamp; no room of the Forest and no boss room
has it. The victory regression retains firefly/torch/hazard update and pause coverage, and
explicitly asserts that gameplay ambience contains no fog.
