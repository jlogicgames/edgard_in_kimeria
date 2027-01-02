# Art direction: remake and remaster

## Accepted direction — 2026-10-22

Edgard in Kimeria is a **remake and remaster** of the 1994 DOS game. The author wants
a more beautiful version: richer color, finer detail, less visible grain and more
natural drawing, while preserving the original artist's style throughout the game.
This applies to future illustrations as well as the current dialogue portraits.
It does **not** prescribe the world sprite style: see the author's later clarification below.
See [D21](DECISIONS.md#d21-remake-and-remaster-preserving-the-original-artists-style).

The supplied [DOS screenshots](ORIGINAL_DOS.md) establish the artist's character
identities and drawing language. Their hardware limits are historical context.
Coarse enlarged pixels, a tiny palette and the green screenshot background are not
requirements for new dialogue/illustration artwork. The current portrait production baseline is a 256-color
palette with fine, smoothly shaded forms and clean transparent contours.

The author reviewed the new portraits beside the DOS originals and actual game frames,
then accepted the remastered version as the style reference for future illustrations
on 2026-10-22 ("Принимаю как образец стиля"). The selected masters in `art/portraits/`
are that approved baseline; see [artwork review](PORTRAITS.md#author-review).

## World sprites and HUD icons — author clarification, 2026-10-22

The author rejected detailed 256-color item art in gameplay. The original Items.png
has 6 colors for the first coin frame, 9 for the cooked chicken and 4 for the key (the retired Chicken and Key items, replaced by Bat and Mushroom in D43),
including transparency; its frames are 16×16 with small occupied silhouettes.
The hero (D168) uses 80×64 frames with a figure 37 to 39 px tall (15 colors plus
transparency over the three sheets). Frame canvas, occupied pixels and a complete
multi-frame sheet are different measurements.

- **Gameplay:** preserve tiny native pixel art, low color counts, black contours,
  binary transparency, no antialiasing/dithering and nearest filtering. New torch:
  8×16; stone: 8×8; fireball and lever poses: 16×16; static platform: 32×16; each at most 16 palette entries including alpha.
  Their render sizes match those native dimensions. Original collectable sprites
  remain original; do not replace them with detailed UI assets. Static platforms use
  `assets/images/objects/platform.png`, repeated across wider collision spans; the
  selected source is `art/objects/platform-pixel.png`.
  The healer ingredients (D43) are original redraws, never copies of the DOS art: Bat and
  Mushroom, each a native 32×16 strip of two 16×16 frames (`art/objects/{bat,mushroom}-pixel.png`
  → `assets/images/objects/`), at most 16 palette entries with alpha, black-navy contour,
  binary transparency. The coin is a native 32×16 strip too (`art/objects/coin-pixel.png` → `assets/images/objects/coin.png`, #350): the
  original coin's four colours and white rim, with the sun of the Kimeria arms on its face (see "Kingdom arms"). The Bat is drawn as an item, not a
  creature ([#345](https://github.com/jlogicgames/edgard_in_kimeria/issues/345), playtest F19: the flapping
  bat read as an enemy): a corked glass jar tied with twine, one dried bat wing inside; frame 2 moves the glint.
  A pickup must never share a silhouette with an enemy.
- **Pickup cue (#345):** every `Collectable`, and nothing else, bobs 2 px up and back every 1.2 s in whole pixels
  (only the drawing moves, the pickup box stays), glows and sparkles, so the cue says "pick me up". Since D124 (#544) the glow is
  a soft animated warm-white light (`SoftGlowFx.PICKUP`, pixelfx's orb light ported to `KimeriaParticleSystem`): a pool about 22 px across that breathes, five dots on the
  item's oval and a few specks drifting round it, additive and never gold or ember (those are reserved); the old 24×24 `pickup-glow.png` is gone. **The coin has no light:** its white rim
  washes out against added light (outline 0.123 against the D76 floor of 0.28 at forest-2 x 336), and the rim
  already does a halo's job; it keeps the bob and the sparkle (`Collectable.hasHalo`, `check_contrast.NO_HALO`). The sparkle is `pickup/sparkle.grid`, a 5×5 glint of three 0.1 s
  frames every 2.4 s, 3 px right of the item's centre and 2 px above it, started later per tile of x.
- **Pickup burst (#402, approved by the author 2026-11-18):** at the moment of pickup, the same for every `Collectable`, a burst of
  12 sparks (`effects.PickupSparksFx`, `KIND_FLAME`: opaque 1.5 to 3 px squares that shrink out, in the sparkle's white and
  `fff4aa`, 0.4 to 0.6 s, flying 10 to 26 px from the item's centre) and a faint quick ring behind them (the existing
  `shockwave.frag` through `RingPool`, 16 px radius, 2 px wide, 0.2 s, colour intensity 1.7, 1.3, 0.4: dim on purpose, the sparks are
  the main read). Drawn after the hero, because the item is at his hand when he takes it. It goes with the `collect` sound and the cue
  above; there is no screen ripple on a pickup (the lens hid the burst); `RippleEffect` is used by the F3 debug hotkey, the room change and the piece of the healer's tablet that the hero takes after the boss ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308, [the card](#the-tablet-piece-994); the fragment pickup of [#136](https://github.com/jlogicgames/edgard_in_kimeria/issues/136) is that scene): that pickup plays only the ripple wave, without sparks or a ring, and since [#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167) with numbers of its own, several times the coin ripple's ([BOSS.md](BOSS.md)). No sprite,
  shader edit, shake or flash.
  **Pickup flight (D132, #557):** after the burst the item's own sprite pops 6 px and flies (`effects.FlightFx`, 0.40 s, ease-in, an arc 24 px up, 20 to 10 px, fading over the last 35%, a warm spark trail) to its HUD slot, landing with a four-spark twinkle; cosmetic only. A lore page does not fly: it has no HUD slot ([D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)).
- **HUD:** separate 128×128 indexed PNGs, up to 256 entries including transparency,
  detailed clean illustration and linear filtering. Preserve the same identity:
  Bat wing jar, mushroom (D43), the gold coin with the Kimeria sun (#350) and fireball. These appear
  in the small existing HUD slots, not as 128-pixel gameplay objects.
- **Fireball capacity HUD (#98, 2026-10-25):** reuse the illustrated icon in three
  fixed 32×32 slots, 4 px apart, no number; spent slots use 25% RGB brightness.
  The stationary world refill reuses the nearest-filtered 16×16 projectile art.
  [Current browser capture](references/hud-fireball-capacity-debug.png).
- **Portraits:** the accepted 256×256 illustrated remaster remains in force.

The new pixel sources use the actual original Items.png as style reference.
Portrait masters are not a gameplay style reference. Source assets and exact prompts
live under `art/objects/` and `art/hud/`; the repeatable exporter only crops, resizes
and quantizes authored art. The source guard/hook also checks dimensions, indexed
palette and binary world alpha in the new world/HUD PNG exports, without a Pillow
build dependency. Renderer checks still have to verify filtering and visual fit.

The two look poses (D79, the idle body with the head turned up or down) are no longer played (D111); since D168 the hero sheets
hold only the clips the game plays.

## Group artwork by meaning

Store related states or animation frames of the same object in one registered
sprite sheet. The lever uses `assets/images/objects/lever.png`, 32×16, with two
16×16 frames: on (handle right) at x=0 and off (handle left) at x=16. Its drawing is the grid
`art/objects/lever.grid` (frames `on`, `off`, the same order). Keep a shared
palette, base and pivot; use texture regions instead of separate textures.
Unrelated single-frame world objects keep their own assets. HUD illustrations use
separate textures and filtering from world sprites; their selected detailed masters,
including the fireball, live under `art/hud/`.

The lever-driven wall (an `Actionable` Wall with `movement=vertical`: `forest-0-wall` room x 784, `forest-1-escalators` room x 480) is a wooden palisade,
`assets/images/objects/wall-gate.png`, one 48×96 world-sprite frame drawn at the Wall's rect, which follows the collision
object as it rises. Its source is the hand-typed grid `art/objects/wall-gate.grid`, exported exactly by
`tools/export_object_sprites.py` (`export_gate_wall`, then the moon rim: `RIM_OBJECTS`). The light in its grooves is `wall-gate-light.grid` (D332). A mechanism, so the active
family, in the browns of the ladder and the lift ([D325](DECISIONS.md#d325-the-lift-and-the-wall-are-warm-wood-and-rope-1221-2026-12-28)):
a palisade of five round logs (`3f2413`, `55321b`, `704222`, `8c5a2c`, `a46c38`, lit `cc9c4c`, ink `1c100a`), each lit from the right (the moon is up
and to the right, D114), with knots and pale cut ends on top, bound by two bands of rope (`c4b07e`, `a08a58`, `7d6238`) and a knot in the middle of the
upper one. No iron and no rivets. The rope is a step darker than the walk cue `e1cfa5`, because nobody climbs it.
Outline 0.595 at its worst (`forest-1-escalators`), body 0.353 at most (2026-12-28), the outline as with the grey planks it replaced.

Retain selected sources and exact prompts needed to reproduce current runtime art.
Remove rejected iterations, unused masters, redundant previews and screenshots of
superseded behavior from the change. Keep only representative current validation
captures, with valid documentation links. Git history already records past revisions.

## Preserve the artist's identity

[D23](DECISIONS.md#d23-one-visible-carried-object-with-no-separate-pocket) fixes one
carryable slot, with every held object visible in the animated front hand and drawn
in front of the hero. This includes stones; the earlier hidden-stone treatment was
replaced on 2026-10-23 with foreground rendering of the existing 8×8 sprite. Keep native sprite size and
attach to the measured palm rather than placing the object behind the body. A HUD
representation, if added, follows the separate detailed-icon contract above.

The lever is a **floor lever in three-quarter (3/4) view** (#413, 2026-11-17; the
3/4 view is the author's choice of 2026-10-23, the floor stance replaced the earlier
wall-mounted plate). A wooden block stands on the ground with its top face, front face
and right side visible; an iron handle comes out of a slot in its top and ends in the
knob, the part you grab, in the walk-and-grab straw `e1cfa5` shaded `c4b07e` (the active family, [#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236),
2026-11-20; it was red `e82026`); the export gives the sheet the moon rim (`RIM_OBJECTS`). The handle leans right for on and left for off. The base's bottom row rests
on the floor line, and the base, pivot and viewing angle are identical across poses;
do not return to a thin profile or to a wall mount. Other interactive items retain the frontal default unless revised
separately. The hero's side-view animation does not dictate every object's angle.
This keeps the native world pixel-art contract and separate character/HUD styles.

Use the original screenshots together with the current remaster masters in
`art/portraits/` as visual references for every related new image. Inspect the actual
images before composing a prompt. Text descriptions alone cannot keep the style stable.

- **Drawing:** retain the original faces' proportions, strong brows, angular features,
  recognizable hair/beard silhouettes and direct, characterful expressions. Refine
  anatomy and form gently while preserving the artist's design choices.
- **Color:** preserve the warm ochre/brown family, deep black hair and shadows, and clear
  red accents. Add intermediate skin, cloth and hair tones for volume and readable
  separation on a dark background. Use coherent shading and restrained highlights.
- **Finish:** natural, hand-drawn fantasy illustration with smooth contours and broad
  shading. Avoid coarse pixel blocks, stippling, noisy texture and error-diffusion
  dithering. Photographic skin, 3D materials, anime proportions or a generic fantasy
  character redesign would change this direction.
- **Edgard:** long black hair; narrow red forehead band; stern, elongated, angular,
  clean-shaven face with strong dark brows; warm tan/ochre skin; visible shoulders.
- **Healer:** visibly old; bald crown and sparse side hair; very long ochre beard and
  moustache; warm brown/ochre clothing; upright staff with a distinctive red hooked top.
  Preserve the age, beard and staff silhouette together.

These are reference-derived constraints. Unseen characters, environments and new poses
still need design work; do not invent the original artist's undocumented intent.
Maintain the same handling of faces, contours, light and color across the new work.

## The hero ([D168](DECISIONS.md#d168-the-hero-is-hero-knight-2-recoloured-to-edgard-mirrored-for-the-other-facing-706-2026-11-29-amends-d79-d23-d82), [#706](https://github.com/jlogicgames/edgard_in_kimeria/issues/706))

Edgard in the world is a work derived from [Hero Knight 2 by LuizMelo](https://luizmelo.itch.io/hero-knight-2) (a CC0 pack), recoloured to Edgard, with
the clips the game needs built from its parts; the derived hero is the author's work under Apache-2.0 ([D207](DECISIONS.md#d207-licence-of-the-authors-own-art-music-and-sound-apache-20-not-cc0-774-2026-12-06)). The pack's sheets and its `License.txt` are kept in `art/hero/knight/source/`,
and the licence ships beside the sheets in `assets/images/hero/` (a courtesy credit, not an obligation). `tools/hero_sprites.py` exports exactly, by
`tools/hero_knight_recolour.py` and `tools/hero_knight_clips.py`, three sheets of 80×64 cells, one clip per row
(`tools/sprite_layouts.py HERO_SHEETS`): `hero-right.png` (idle 11, run 8, jump 4, fall 4, attack 6, hit 2, disappear 4; then
carry idle 11, carry run 8, carry jump 4, carry fall 4, throw 3, land 1, pull 3, hang 2, drown 3), `hero-left.png` (the same, mirrored) and
`hero-ladder.png` (up 4, down 4, hold 1; a back view used by both facings).

- **Identity:** long black hair falling down the neck, a red headband, a bare torso in warm skin, brown bracers, belt and boots,
  blue breeches, a steel blade. The pack's helmet, tabard, armour and knee pads are recoloured region by region (D168). No
  reserved accent hue (gold, ember, violet, lime, magenta). No ink contour (the pack's style); binary alpha, 15 colours plus
  transparency for all three sheets.
- **Registration:** feet on row 63, the body axis between columns 39 and 40 (the 14×28 body spans columns 33..46, rows 36..63).
  The game draws the frame at (x − 16, y − 16) from the 48×48 box: world Y grows down, so the frame's bottom row is the floor
  line. Standing, running and carrying poses stay within rows 24..63 (a 40 px figure); the run's flight frames lift both feet.
- **Facing:** the left sheet is the right one mirrored (x → 79 − x), as Katana Zero mirrors its characters: the sword changes
  hands on a turn.
- **Ladder:** climbing up, climbing down (the head turned to look down over the shoulder) and holding still are different clips,
  built symmetric about the axis from the pack's leg and arm sizes; every fist stays in the ladder's 16 px and every frame stands
  on its last row.
- **Attack:** six frames in 0.5 s: the four wind-up frames 0.05 s each (0.2 s), the strike with its trail 0.15 s and the
  follow-through 0.15 s. The blade hurts only from the strike frame, so what is drawn as a wind-up harms nothing
  ([D169](DECISIONS.md#d169-the-sword-hurts-only-after-a-02-s-wind-up-in-a-05-s-swing-729-2026-11-30-amends-d10-d13-d102-d151-d168)).
  The trail is the pack's crescent scaled to end at the sword box (22 px ahead of the body); the drawn strike never promises
  more reach than the hit has. The wind-up and the follow-through blade leave the box (accepted).
- **Contrast (D76):** active; the moon rim on top edges only (D92, D168): 0.336 worst at the spawn points (idle and carry idle,
  both facings). The ladder clips stay under 0.28 at 10 of 78 real ladder places (worst 0.204, the top rungs of the three tall
  ladders against the sky, clouds and moon): an exception the author accepted, the threshold unchanged (D168).
- **Gates:** `tools/test_hero_sprites.py` (the export is the pack recoloured and rebuilt, one palette, every layout frame drawn,
  the mirror, the licence, the grips in `Player`), `HeroFrameTest` (feet on the last row and on the floor line in play, the 40 px
  limit, the mirror, the carried object in the free fist in both facings, the ladder clips), `check_sprite_art.py` (16-entry
  indexed PNGs, binary alpha), `check_contrast.py`.
- **Carry and throw:** the object is held forward in the **free hand**, the sword in the other (D23 as amended by D168), standing,
  running, jumping, falling and during an attack; on a ladder it rides on his back. A throw starts where D79's hand was, so no
  throw changed, except during an attack, where it starts at the drawn fist (D168). **Land** is a squat with the sword lowered.
- **Drown ([D359](DECISIONS.md#d359-the-swamps-black-water-drowns-the-hero-at-its-surface-1267-2027-01-01-amends-d3-d81-and-d338-for-the-swamp)):** row 15 of both facing sheets, three frames for the Swamp's black water: both arms flung up, one hand slapping the water, one reaching. Built by `tools/hero_knight_clips.py` from the first
  attack frame without the sword. Only what is over the surface is ever seen, and `test_hero_sprites.py` holds that the reaching hand goes under too.
- **Thread pull ([#341](https://github.com/jlogicgames/edgard_in_kimeria/issues/341)):** tug, lift and land. The thread is tied
  to the back hand's wrist (D168), recorded per frame in `Player` and checked by `HeroFrameTest` to be the drawn arm.

## Silver thread on death (D81, #341)

Every death with a visible cause shows the silver thread of #228 pulling Edgard back to the room start
([D81](DECISIONS.md#d81-the-silver-thread-pulls-edgard-back-on-every-death-the-healer-speaks-on-the-first-playtest-f7-f9-341-2026-11-16)).
There are two exceptions: the fifth death in a room, which the book takes ([The book tells the tale](#the-book-tells-the-tale-d217-903-904)), and drowning in the
Swamp's black water, which lets nobody be pulled out ([D359](DECISIONS.md#d359-the-swamps-black-water-drowns-the-hero-at-its-surface-1267-2027-01-01-amends-d3-d81-and-d338-for-the-swamp)).

- **Art:** `art/objects/silver-thread.grid` -> `assets/images/objects/silver-thread.png` (6 x 5, exported exactly by
  `tools/silver_thread_sprites.py`): the 1 x 2 strand, silver `d8dee9` over ink `0b0d18`, and a 5 px glint star (the
  one D78 first drew; the dialogue screen's grew to 13 px in #495). The
  game stamps the strand one pixel step at a time along a chord with a parabolic sag between the wrist and the start
  (`effects.SilverThread`); only that curve is computed, the colours are authored (D81's argued exception to principle 6:
  a line between two moving points, not an object sprite).
- **Tier (D76):** active. Worst outline 0.335 over every RoomStart of the three maps, taut and slack, level and sloped,
  over each map's background (`tools/test_silver_thread_sprites.py`; 0.340 over the old sky, see D92); the D78 dialogue silvers
  measured 0.104 on the old sky.
- **Hero poses:** the three pull frames of #343 (row 13 of both facing sheets): tug, lift, land. The thread is tied to
  the **left** wrist in both facings, and the frames are drawn yanked backward by it, so the pull faces **away** from the
  start (a start on the left, a smaller X, means facing right). Wrists, frame pixels: tug and lift (17, 44) facing right
  and (46, 44) facing left, land (23, 52) and (24, 52); `Player.pullWrist` gives the pixel centre in world coordinates
  and the thread starts there (`SilverThreadTest` checks it lands on an opaque pixel of the drawn frame, both facings).
  Tug from 0.10 s, lift from 0.45 s, land under the fade-in (0.20 s) or after a pit (0.25 s).
- **Verified (playtest 2, 2026-11-21, web build; [PLAYTEST_2.md](PLAYTEST_2.md)):** the beat's look on the web; the testers raised nothing, which the author accepted as the check.
- **Not verified:** the beat on desktop and the pluck sound (desktop and web), by the author's eye and ear:
  [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

## The fairy helper (D82, playtest F4, F14, [#338](https://github.com/jlogicgames/edgard_in_kimeria/issues/338))

The healer's fairy is an original pixel drawing in two sheets, from grids in `art/objects/fairy/`
(`tools/forest_trap_sprites.py fairy:body fairy:glint`; layouts in `tools/sprite_layouts.py FAIRY_SHEETS`).

- **Identity:** a tiny maid, not a winged ball of light. She has copper hair, a teal dress with a pale edge, a
  lantern skirt glowing pale aqua-white (the firefly), and pale blue dragonfly wings with blue veins. Ink contour
  `020106`, a shade deeper than the hero's `0b0814`, lit from above in her lantern white `f2fff4` (the exporter's
  `RIM_STYLE`: the moon rim's recolour on the up side only, in a colour she already has), so half her contour is light and
  half dark ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236), 2026-11-20). 10 colours, binary alpha.
- **`fairy-body.png`, 16×16 frames:**
  - idle ×4, 0.12 s each, the wings beating;
  - fly ×2, 0.06 s each;
  - point ×3, 0.1 s each, a thin wand held out, its star lighting, the last frame held;
  - the three point frames flipped (grid `flip`, never at runtime);
  - appear ×2, 0.2 s each: the one-time twinkle after the fairy piece (the one-line tale at the start of `forest-0`, D188), looped for the twinkle at the screen edge toward an off-screen linked mechanism (D87).
  - Idle and fly are symmetric (grid `mirror`), so they need no facing.
- **Her light and the target marks (D124, #544; replaced `fairy-glow.png`):** soft animated aqua lights, `SoftGlowFx.FAIRY_SELF` under her frame (a pool 28 px across at 0.6, no rim dots, no specks) and
  `SoftGlowFx.FAIRY_TARGET` on each marked target (a pool, eight rim dots hugging the target's oval grown by 6 px, and specks); the strengths of D82 stay (selected 1.0, passive 0.3; the
  changed 0.8 went in D332). Additive, on `KimeriaParticleSystem`'s `KIND_ORBIT`, not a sprite; aqua means helping magic, hers and the light a pulled lever wakes in the grass (D332): the pickup light is warm white (#345).
  Since D332 a mechanism in view that a pull has set off carries that light and not her mark.
- **`fairy-glint.png`, 5×5 ×2:** an aqua-white star with an ink edge lit on top, big and small, at the selected target's
  corners; the small star's side points stay ink (`K`, `RIM_KEEP`).
  It is not the pickup sparkle (warm yellow, one per item, every 2.4 s).
- **Contrast (D76):** active. `check_contrast.py` sweeps every map, since she has no placement, over what the game draws
  (forest-1's scenery layers too): her frames over her light at its dimmest, 0.292 to 0.346 (D124; 0.308 to 0.360 with the old
  glow sheet); the glints over the selected target light at its brightest, 0.322 (big) and 0.420 (small). Over the layered forest-1 the plain ink contour had fallen to 0.136 to 0.269 (her
  light lifts the near-black play band toward her ink) and a full moon rim to 0.035 (over the moon and the clouds); lit
  from above only she clears both. Without her light three frames still fail (0.269 to 0.278); `test_check_contrast.py`
  pins that.

## The forest answers a lever (D332, [#1228](https://github.com/jlogicgames/edgard_in_kimeria/issues/1228))

**The rule, for every world.** From a lever to what it moves there is always something to see, and each world has its own. In the Forest it is the forest's
magic: light in the grass. In the Fortress it will be machines. Decision: [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330). Code: `world.LeverMagic` (what waits, what glows) and `world.GrassWave`
(the light on the ground).

**The Swamp's** is the fern flower (card: [SWAMP_1.md](SWAMP_1.md), "Fern flower card"): the fairy flies into the bud in 0.12 s, then the light runs over the bank's edge and on under
the black water, and the woken log has a line of light on the water under it. From the press to the start it keeps the same 0.30 s limit. The order and the table below are the Forest's.

**One pull, in order.**

1. The lever turns in the frame of the press. It never waits for the light, and no pull is lost while a wave runs.
2. A wave of aqua light runs through the grass to the thing: 800 px/s, at least 0.10 s and at most 0.30 s, however long the way. One lever that moves two
   things sends two waves, and both arrive together.
3. The thing starts, and is heard, in the frame the wave arrives. It glows while it moves: the light climbs the grooves of the wall in 0.35 s, a soft
   edge 13 px wide stands round it, a line of light lies under it. Specks of light rise to it from the grass below, which stays lit and glows.
4. It stops, and the light goes out over 0.4 s. A lift that a lever has started runs on, so it keeps its light until a lever stops it.

**The light on the ground.** The room's own ground tiles are drawn again in 4 px columns, their top 7 rows tinted aqua and lit, the 7 rows
of hanging blades under them weaker row by row: only turf that is there lights up, with no new line on or in the ground. The head swells over 24 px and is
white hot over 72 px more; behind it the light is pure aqua and fades over 0.6 s. Over the turf the light stands 18 px high in the air, fading upward. Every
column lets a spark rise, 3 to 4 px, additive and shrinking. Aqua is `7fe9dc`, the sparks are `9ffff2`. **It must be bright:** the author refused a softer first
build (light on the turf only, no white head, no glow in the air) as pale and hardly seen, 2026-12-28; do not dim it to be safe.

**What lies in the way.**

| In the way | What the wave does |
| --- | --- |
| a step or a ledge, up to 128 px | runs on at the new height; sparks mark its edge |
| a pit | leaps over it as sparks in a low arc and goes on in the grass behind it, or ends at the thing that hangs there |
| ground without grass (no lever stands on any today) | the same light on the top of the bare ground |
| a thing in the air | the wave ends in the grass under it, and specks rise to it; over a pit they come up out of the dark |
| a target off the screen | runs out of the picture that way, in the same time; the fairy points as in D87 |
| a trap, a flower, a pickup | passes under it: the light is on the ground tiles only, behind every object |

**The levers (10 levers, 12 things; `forest-2` to `forest-4` have none but `forest-gate`).** Room x; frames of 1/60 s from the pull to the start, measured
(`LeverMagicTest`).

| Room | Lever x | Moves | Frames | On the way |
| --- | --- | --- | --- | --- |
| `forest-0-ladder` | 624 | ladder 768 | 11 | flat |
| `forest-0-lever` | 456 | lift 512 | 7 | step 16 px up |
| `forest-0-platform` | 576 | lift 784 | 17 | flat |
| `forest-0-stone` | 752 | lift 576, 64 px wide | 12 | leftward, over the pit |
| `forest-0-wall` | 576 | wall 784 | 17 | flat |
| `forest-1-escalators` | 272 | wall 480 | 17 | over a low platform |
| `forest-1-guard` | 128 | ladder 176 | 7 | flat |
| `forest-1-lever` | 208, on a ledge | ladder 416 and lift 96 | 16 | off the ledge, down to the floor |
| `forest-1-route` | 160 | ladder 256 and lift 1008 | 18 | steps up to 96 px; the lift is off the screen |
| `forest-gate` (`forest-2`) | 1408 | portal 1504 | 8 | step 48 px up; sparks rise into the portal and it grows |

**Kept apart from the other lights.** Aqua was the fairy's alone (D124); now it means the forest's helping magic, hers and the grass's. She points before
the pull and at things off the screen; after the pull a thing on the screen has the forest's light instead of her mark, never both. The wind (D163) is pale,
high in the leaves and slow; the wave is on the ground and answers a press. Pickups stay warm white, traps keep their own hues.

**Lifts that run without a lever** have the soft edge and the line of light all the time, at 0.45, with no wave and no specks; so has a lift that a lever drives but
that runs since the room began (`forest-1-lever`, `forest-1-route`), until the first pull. The boss's lifts have none: he raises
them himself (D174).

**State.** The wave only shows a delay and is never saved. A death, a retry, a cave or a save in the middle of a wave keeps the pulled state or rolls it
back as before, and no light is left.

**Art and sound.** The light in the wall's grooves is authored: `art/objects/wall-gate-light.grid`, pixel for pixel the ink of `wall-gate.grid`; change the one
and the other follows. The soft edge, the line and the specks are time-varying light (`check_sprite_art.py` names each). The wall creaks as it
moves and knocks as it stops ([SOUND_DIRECTION.md](SOUND_DIRECTION.md)); it shakes the screen as before, and no grit falls.

## Production and continuity

Current portraits have a **256 × 256 px** runtime canvas, at most **256 palette entries
including transparency**, and are displayed at 160 × 160 logical pixels in the dialogue
screen's portrait windows ([D78](DECISIONS.md#d78-the-dialogue-is-a-codec-style-storybook-screen-playtest-f3f10-337-2026-11-16); 64 × 64 before #337). Keep higher-resolution transparent masters under `art/portraits/` so future work
has a detailed style reference rather than an enlarged thumbnail. Runtime exports use
smooth resizing, palette quantization without dithering, and linear texture filtering.
Other game textures keep their existing rendering policy. See
[portrait replacement and validation](PORTRAITS.md) for paths and export instructions.

When making another image, reference both its original identity source (when available)
and an existing remastered master for style. Keep related characters at comparable
levels of detail, contrast, lighting and naturalness. Reuse the existing palette family;
a 256-entry budget does not mean introducing arbitrary unrelated hues.

Record source references, exact prompts, selected masters, production dimensions and
palette/filter settings. Compare the final export at actual dialogue size on its dark
frame, in addition to viewing the master. Record author review for each artwork revision
separately from renderer checks. Earlier approval of the coarse portrait version does
not automatically approve its remaster or every future image.

## Forest look and parallax layers (accepted, D108)

Card of 2026-11-19, from the author's decisions of that day; the answers given that day are recorded in section 6. **Accepted by the author on 2026-11-24
([D108](DECISIONS.md#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236)).** The order of work for a change is the
[kimeria-parallax](../.agents/skills/kimeria-parallax/SKILL.md) skill.
Built so far: the game reads and draws these layers in forest-1 (2026-11-19, code and layers below) and in forest-0 and forest-2
(2026-11-20, [D112](DECISIONS.md#d112-forest-0-and-forest-2-take-the-forest-look-and-the-third-party-terrain-sheet-is-retired-236)). **Goal (author, 2026-11-19, second pass): as beautiful as Hollow Knight or Dead Cells.** This is a remaster:
no palette size, alpha, banding or value-band limit applies to the background or the foreground; only the readability rules of section 3
do. Mood: a blue night forest under a big moon (references: a silhouette forest with hazy blue depth and ground mist; a moonlit
deciduous forest with dark framing trees; Replaced and Magnet for a lit walk edge, red enemies with glowing eyes and a little bloom).
**Colour by meaning:** background blue; terrain brown with a lit cue where you can stand or grab; mechanisms the active family; traps
and enemies the danger family (red, or their own hue if it clearly separates from blue); the hero stays Edgard (D79) and always stands
out; pickups keep their cue. **Value structure (inverted, author, second pass):** near black at the ground, lighter going up, so the hero
and the play read against black in the play band and the light sky stays above it. Aerial perspective still holds at every height
(far lighter than grove, grove lighter than mid), but every layer darkens toward its foot, and mist bands lie between the layers.
View 640x360.

### 1. Colour roles

The background ramps are generated in OKLab along one night hue (indigo-navy in the dark, cooler and greyer in the light) and dithered
with an ordered 4x4 pattern, so the gradients are smooth with no visible band; the values below are the anchors, not a palette limit.

| Role | Hue family | OKLab L (anchors) | Tier (D76) | Notes |
|---|---|---|---|---|
| Sky, top to ground | deep navy-indigo (third pass, author: a real night) | 0.285 at the top, 0.22 at y 150, 0.18 at y 205, 0.13 at y 255, 0.07 at y 300, 0.04 at the bottom | Background | a little lighter going up, near black at the ground; the D92 clear colour `2c3f66` stays the fallback |
| Stars | pale blue-white | 0.88, 0.72, 0.58 | Background (shared) | sparse: 64 in the upper 208 px of the view, thinner toward the horizon, 1 px and a few 2x2; none within 18 px of the moon; fixed on screen |
| Moon | white, ice-blue maria | disc `f4fbff`-like 0.985; maria in three flat tones 0.93, 0.87, 0.80 (pale cyan to ice blue); glow two hard rings of flat alpha (0.15, 0.07) | Background (shared) | radius 38 px (77 px across), fixed on screen; a hard stepped circular edge, crisp pixel clusters, no smooth halo; the brightest thing in the frame and the rim's light (D92) |
| Clouds | periwinkle and lavender | white edge 0.93 toward the moon; body 0.70, 0.60, 0.51, 0.43 | Background (shared) | cumulus masses with a 1 px white edge on the outline facing the moon (up and right), flat tones, stepped edges; below the moon's 0.985 |
| Far ridge | grey night blue, hue 263, C 0.026 ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21): the palest and greyest layer) | since D120 every key is L x1.30 + 0.040 (0.10 to 0.39; the tops below become 0.255 and 0.215). Drawn as: back row 0.165, front row 0.135 at their tops, a moonlit right edge +0.03, valley mist +0.088 at y 232 and +0.05 at y 211 (wispy: its height and thickness wave along the strip, fourth pass), 0.04 at the foot | Background | two overlapping rows of small spruces, a shade darker than the sky behind them: classic stepped tiers with ragged, slightly drooping tips and a narrow spire, about twice as tall as wide (base about half the height, 15 to 31 px), with sky between them; their stems fade into the valley mist |
| Grove (new) | slate blue, hue 257, C 0.030 ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21)) | since D120 every key is L x1.80 + 0.055 (0.12 to 0.45; tops 0.10 become 0.235). Drawn as: 0.10 at the tops with a moonlit right edge (+0.06), wispy mist +0.085 at y 262 (fourth pass), 0.035 at the foot | Background | nearer, larger spruces: they fill the depth between mid and far; the same stepped spruce silhouette, about twice as tall as wide (base 64 to 96 px), seven per strip with gaps, so the far layer shows between them |
| Mid forest | dark blue, hue 250, C 0.034 ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21): darker, a touch greener and more saturated than grove) | since D120 every key is L x1.75 + 0.045 (0.10 to 0.39; trunk tops 0.085 become 0.19). Drawn as: trunks 0.085 at the top to 0.03 at the floor, a faint mist veil +0.03 at y 276, moonlit right edge up to +0.10, leaf masses 0.05 to 0.13, undergrowth 0.02 to 0.04 | Background | big trunks, some leaning or curved; leaf masses at branch ends and entering from the top edge. The moon is fixed on screen and the mid layer scrolls at 0.4, so trunks and branches cross the moon and its glow at many cameras (not only 0, 320 and 640): accepted as a dark silhouette against the moon, which stays the brightest thing in the frame; at cameras 0, 320 and 640 the previews keep the disc clear, with two thin trunks in the gaps beside it and the branches toward it shortened or dropped |
| Terrain body | brown | soil `4a3424` 0.346 (topsoil `5c412c` 0.400, darker toward the bottom to `150e0a`); rock `3c3731` (0.340) down to `2b2724` (0.276) and the ink `272320`, never lighter than the soil (the boulder interior tiles 53 and 54 are low-contrast speckle, no per-tile feature, so the wall shows no repeat; an interior tile used as a top shows no lit cue: accepted) | Active (terrain) | replaces `Tileset.png` (#189), sketch `art/terrain/forest/` (`python3 tools/parallax_mock.py --terrain` renders it over the layers); the walk edge is a lit lip: blade tips, a 2 px straw line, a moss band and moss hanging over a shadow line. Blocks have faces ([D114](DECISIONS.md#d114-terrain-blocks-get-faces-an-underside-and-soil-variants-236)): the moon is up and to the right, so a block's right side is lit (2 px `5c412c` and a 2 px `765639` rim) and its left side in shadow (`150e0a`, `22180f`, `2f2117`, `3c2a1d` from the edge in); a block with air below ends in an underside (the soil darkens to `2f2117`, a lit lip `4a3424`, then a near-black underside `22180f`/`150e0a` with root tips); a wall's foot is soil with moss in the corner (no straw: the walk edge ends at the wall); a one-tile column shows both faces; the soil body has three variants so it shows no 16 px repeat. `retile` picks them from the drawn ground around each cell. **Rock edges ([#547](https://github.com/jlogicgames/edgard_in_kimeria/issues/547), playtest 2 F9, author approved the sample 2026-11-21, `docs/references/rock-edge-sample.png`):** the room end walls (the first and last column of every Room, a collision column 16 px wide) are drawn as natural rock instead of built soil pillars, since the wall jump is gone ([D121](DECISIONS.md#d121-the-wall-jump-is-removed-walls-are-solid-and-cannot-be-grabbed-546-2026-11-21)) and nothing climbs them. Grey-brown rock in the boulder's tones (body `39332e`, light patches `463e37` (L 0.370, a touch lighter than the soil's 0.346, the lit facets), dark patches `2a2522`, the dark ramp of a left face `241f1c` and `1c1815`, cracks `0e0a07`, the lit rim `574d43` (0.43); the soil's brown stays the warmer, ground-coloured one), three variants for a face with air on its right (`rock-r-*`, lit rim on the moon side) and three for air on its left (`rock-l-*`, a dark ramp), and a foot each where the wall meets the floor. They reuse the unused sheet ids 1-3, 5-7 and 9-10 (gids 2-4 right, 6-8 left, 10 and 11 the feet; the old ground-top, ground-body and ground-bottom variants there were deleted). The outer edge wobbles up to 3 px inward inside the 16 px collision column and never passes it; the top and bottom rows of each variant are plain, so any variant stacks on any other, and the inner columns are plain, so the two columns of a room join show no seam. `retile` (`edge_columns`, from the Room rectangles, so an edge made by an untyped collision such as the boss room's counts too) replaces the soil faces and the one-tile pillar cells (forest-2's walls with air on both sides) in those columns, facing the room, from the top down to the last row above the floor (the first row whose inner neighbour is ground), the last one a foot; the floor rows below keep the soil faces, and a wall that ends in open air (forest-canopy's last column, forest-boss's first) keeps its foot on the room's floor row and the soil faces below it, the variant chosen by place (`variant`, never the one above), so a reinstall gives the same maps; collisions and tile emptiness are unchanged. A 32 px join is still a column: a boulder-shaped mass would need wider collisions |
| Walk and grab cue | pale straw | `e1cfa5` 0.859 | Active | 1 px lit top edge, and a 1 px lit side where a wall is grabbable (the Replaced/Magnet edge). Approved by the author, 2026-11-19. Not the draft's `e0b869`: that is the honey fungus's reserved `e2b25a` (OKLab distance 0.017) |
| Foreground | dark real colours ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21), 2026-11-21; was one neutral near-black palette) | leaves: body `061206` 0.17, `020903` 0.13 toward the foot of a standing piece, midribs `1a0d03` 0.17, the near pieces' steps `0f1b0c` 0.21, `192413` 0.24, `252f1c` 0.29 (hue 130 to 150, C 0.024 to 0.036); the wood pieces (`trunk-near`, `roots-curtain`, `rise-trunk`) the same steps in bark (`170d04`, `0d0602`, `201409`, `2a1e10`, `35291b`, hue 62 to 72, keys `A B K L M`, fringe `G H I`); the moon rim a moonlit grey-green: the solid 1 px line `596f65` (0.52) on the edges facing the moon with `324538` (0.37) behind it, dithered with `192b21` (0.27) toward the foot. Before D120: body `030303` 0.097, rim `7d8db0` 0.643, `3c4865` 0.404. The alpha steps of the edge (0.75, 0.50, 0.28, the last dithered) and the lit fringe are unchanged. The foreground reads nearer than the layers by its scale, its local colour (green and brown against the blue layers) and its rim; its body (0.13 to 0.17) is darker than the mid trunks (0.19 at their tops) | Foreground (new, below) | open, lacy shapes: separate stems, fronds, blades and leaves with gaps the play shows through; a few clumps with open ground between them, not a continuous band. No Gaussian blur, except the giant leaves of [D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25) (below, "Giant leaves"). The near pieces (`near-*`, [D113](DECISIONS.md#d113-the-foreground-takes-big-near-pieces-drawn-by-hand-236)) add three body steps between the body and the rim: `0f1b0c`, `192413` and `252f1c` (before D120 `0d0e14`, `1a1e2c`, `2a3248`), the turn of a leaf toward the moon; their edges are two or three typed outer steps with dither (`h`, `g`, a dithered `i` away from the moon; `m`, `e`, a dithered `j` toward it), not a dark outline |
| Ambient lights, by stage | Forest and Swamp: fireflies, the #472 lime `b8f23a` (`Firefly.smallGlow`); Steppe and Castle: pale spirit lights, hue to be chosen with those stages (Steppe [#651](https://github.com/jlogicgames/edgard_in_kimeria/issues/651), Castle [#652](https://github.com/jlogicgames/edgard_in_kimeria/issues/652)) | Forest and Swamp: Active (play layer, #472); spirit lights: Background | The fireflies replace the draft's periwinkle distant lights (author, 2026-11-19, section 6). Spirit lights: tiny, drifting; hue bans in 3 |
| Hero | D168 | ink and hair shade `0b0814` 0.146, hair `241a26` 0.235, skin `e6a86c` 0.777 / `c27a45` 0.645, breeches `2f4a8a` 0.423, headband `c22a24`, rim `c4cfe8` on top edges, hair rim `9aa6b4` / `5a6383` | Active | the top-edge moon rim carries the outline (D92); ladder exception (D168) |
| Danger | red | enemy body `86101f` 0.400, eyes and glow `ff6b57` 0.708 | Active | dark body, glowing eyes; never the hero's headband `c22a24` (0.14 apart). Traps may keep their own hue (bark, stone, spore lime). The beetle, the spider and the snail are in this family since 2026-11-20 (section 6, answer 1): dark crimson `86101f` with shade `4a0c22`, `2a0612`, rose lights `9c2050`, `b85a80`, `c87896` (each at least 0.095 from the headband, which is orange-red), `ff6b57` eyes, dusty-rose legs `9a6070`, `b07c8c` (off the hero's copper and tan); their bodies (D101) keep the live palette, ink and moon rim ([D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21), [#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571); before, a dusky indigo or a dark dried umber, too dark on the night ground) The red mob and the bat (2026-11-21, redrawn from teal and grey as grids in `art/objects/enemy/`, exported by `tools/enemy_sprites.py`) take their own red so they stay apart from the crimson-and-rose bugs: dark wine `6c0014` with folds `3a0010` and scarlet lights `f80440` (OKLab L 0.62, 0.11 from the headband, 0.25 from `86101f`), `ff6b57` eyes in a shadow face `1a1016`; the red mob adds charcoal trousers `2c2430`/`4a4048`, leather `5c3a2a`/`7a4a30` and a bone whip `b8a898`/`d0c4b8` (its wind-up flares the eyes white), the bat a sooty body `2a1418`/`4c2a30` with scarlet finger bones on wine membranes and pale fangs `f0e0c8`. The boss and the yellow mob (2026-11-21, redrawn from violet and olive as grids in `art/objects/enemy/`, same exporter) take the two corners of the family nobody holds: the boss was blackened iron under a mulberry tabard with an axe until 2026-12-01, when it became an ancient treant (#699, [D174](DECISIONS.md#d174-the-forest-boss-becomes-an-ancient-treant-at-twice-the-size-with-drawn-attacks-and-a-platform-lift-699-2026-12-01-amends-d4-d13-d157)) in its **own hue**: wine-umber bark `1e0e12`/`33171a`/`4e2422`/`70362c`/`965238` (redder than the decor trunks' orange-brown `4a2e1c`/`8a5a30`/`c08a4c`), ink `0b0814`, a burning mouth (in its lower face) and eyes in the blow's yellow-green `4e5200`/`8a8e00`/`b8bc00`/`e6ea7a` (D157), the hurt mouth in the family's `86101f`/`ff6b57`, white `ffffff` for the flash and the counter's eyes; it is lit by the moon from above only, as the hero (D168), since its antlers and arm twigs are one pixel thick and a three-sided rim painted them pale from end to end; the yellow mob is a hunched charger in oxblood hide `2e1a16`/`5e2218` with rust lights `8e3420`, leather wraps `3a2a24`/`6a5040` and a yellowed bone skull mask `74684a`/`b0a474`/`d4ccaa` with `ff6b57` eyes in sockets `140c14`. Neither shows skin, so copper and tan stay the hero's; the boss's counter wind-up and the yellow mob's death hit flare the eyes white `ffffff` (the boss's normal wind-up keeps them in the core's colour, so the two attacks read apart) |
| Mechanisms | active family | the walk cue `e1cfa5` on the part you use (lift top, lever handle), a wood body (the lever keeps its steel handle), ink and rim. The lever's knob is the walk cue `e1cfa5` shaded `c4b07e` (was red `e82026`), the sheet has the moon rim: outline 0.439 at its worst, forest-1 (was 0.077 over the near-black play band; 2026-11-20, [#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)). The lift (`GreyOff.png`, `GreyOn.png`, 32x8, hand-typed in `art/objects/escalator.grid`, exported by `export_object_sprites.export_escalators` with the moon rim; 2026-12-28, [D325](DECISIONS.md#d325-the-lift-and-the-wall-are-warm-wood-and-rope-1221-2026-12-28), #1221; the file names are older than the look; a 64 px lift has sheets of its own, `GreyOffWide.png` and `GreyOnWide.png`, 64x8, from `art/objects/escalator-wide.grid`): a straw `e1cfa5` top row in both states; stopped, a log lashed with rope; running, a lit plank over a pale twisted rope that runs 1 px per frame along it, on a horizontal lift the way it travels, so even a single frame reads as running at play scale. The straw row (row 2 of the frame, `Escalator.SURFACE_ROW`) is drawn on the object's top edge, the line a rider stands on, so the sprite starts 2 px above it and the contrast and parallax gates place it there (`TOP_LIFT`; centred in the 16 px footprint, as before 2026-11-28, the hero floated 6 px above the plank); measured there, the outline at its worst is 0.341 stopped and 0.328 running (`forest-1-climb`, the lift at x 384); `EscalatorSurfaceTest`. The falling platform is not a mechanism: since 2026-11-21 it is always the rotten log, a VISIBLE trap ([TRAPS.md](TRAPS.md)) | Active | no reserved accent: gold `ffd23a` is fire and the coin, honey `e2b25a` the fungus traps |
| Pickups | warm white, violet | halo `ffffff`/`fff4aa` (#345), jar, Mushroom | Active | unchanged: the bob, halo and sparkle cue |

### 2. Layers

| Layer | Factor | Content | Art and tiling (sketch) | Draw pass | Tiled |
|---|---|---|---|---|---|
| Sky | 0 | smooth gradient | one dithered 16 px column per tile row (`forest-sky`), repeated | back | layer `sky`, `parallaxx` and `parallaxy` 0 |
| Stars | 0 (x and y) | sparse small stars | five 128x208 pieces side by side, `art/parallax/shared/` | back | layer `stars`; fixed on screen, shared by every world |
| Moon | 0 (x and y) | the moon and its stepped glow | one 128 px piece, `art/parallax/shared/`; recoloured in `swamp/` | back | layer `moon`; **fixed on screen, the same position in every world** |
| Clouds | 0, plus drift | cumulus | pieces in one 1024 px loop, `art/parallax/shared/`; recoloured in `swamp/` | back | layer `clouds`, properties `driftx` (px/s) and `wrapx` (px) |
| Far ridge | 0.15 | two rows of small spruces, valley mist | one seamless 512 px strip (four pieces in order) | back | layer `far`, `parallaxx` and `parallaxy` 0.15; `offsety` -16 (raised with the floor, D144), a repeated last row still runs 16 px past the room bottom (bleed, D111) |
| Grove | 0.25 | nearer spruces, mist at their foot | one seamless 768 px strip (three pieces in order) | back | layer `grove`, `parallaxx` and `parallaxy` 0.25, `offsety` -16 (D144); 16 px of bleed past the room bottom (D111) |
| Mid forest | 0.4 | trunks, branches, leaf masses, undergrowth | one seamless 1024 px strip (four full-height pieces in order) | back | layer `mid`, `parallaxx` and `parallaxy` 0.4, `offsety` -32: the strip starts 32 px over the room top (drawn, not mirrored: each canopy mass the room top cut closes in its own lumpy crown, a lone trunk carries on along its slope), so its grass stands on the floor line (D144), and runs 16 px past the bottom (D111) |
| Floor decor ([D177](DECISIONS.md#d177-dead-branches-and-fallen-trunks-on-the-far-trunks-mushrooms-and-sticks-on-the-forest-floor-2026-12-01-amends-d108-d120)) | 1.0 | still mushrooms and sticks standing on the floors | `forest-floor`, 16 pieces (8 and their mirrored twins); "Floor decor" below | back (behind the play tiles) | layer `floor-decor`, `scenery=true`, no collision |
| Play | 1.0 | terrain (`forest-terrain`), decor, traps, enemies, hero | floor line y 304 over a 64 px soil band (D144); one row (16 px) of deep soil past the room bottom (`deep-1` in the terrain sketch, `deep-3` under a pit, near black) and the decor layer `play-above` (1 row, `offsety` -16) carrying walls and roots on over the room top | world | existing layers, plus `play-above` (no collision) |
| Foreground | 1.6 (kept, third pass: see the cover-time rule in section 3); the giant leaves' own near group 2.2 ([D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25)) | few big, readable shapes, not a band (Hollow Knight, Dead Cells): a vine curtain (a sagging bough, vines with big pointed leaves) and a root curtain (roots of very different lengths, the deepest almost to the floor) hanging from the top, leaves and a bough in the top-left corner; big leaves, fern fronds and grass in a few low clumps on the floor line and a tuft; the tips of two tall leaves at the room end. Since D113 most rooms take near pieces from the top edge (author 2026-11-20 and 2026-11-21: right in front of the camera, big and dark, not small bushes): `near-canopy` (224x112, a leaf mass with gaps: broad tilted leaves, small turned ones, some seen edge-on, the back ones a tone lighter), `near-fern` (224x128, four fern fronds from a leafy clump above the frame) and `near-sprig` (128x112, a twig with a few leaves); rooms with a falling or thrown stone take no canopy (gated since D153), one earlier curtain or the reeds stay beside them. They are drawn by hand in `art/parallax/forest/near/`: the typed glyphs (`leaf-broad.txt`, `leaf-small.txt`, `leaf-edge.txt`, `pinna.txt`, `rachis.txt`) and placement lists (`canopy.spec`, `fern.spec`, `sprig.spec`, every position and size typed); `python3 art/parallax/forest/near/stamp.py canopy.spec fern.spec sprig.spec` copies them into rows (the later in front, the back leaves through a palette swap) and the result replaces everything after the near-pieces comment at the end of `fg.grid`. `stamp.py` only copies typed characters and slices the bleed pieces; it draws no shape, adds no noise and applies no filter (the author accepted this copy-only stamp on 2026-11-21). Tall pieces rising from the screen bottom (`rise-fern`, `rise-trunk`, `rise-reeds`, up to two thirds of the view, sprites unchanged in size) go only where no camera carries their stems over an excluded rect (none in the busy mock room; two clear runs in the calm mock room); they are open (lace) and thinnest where they cross the hero's band | modular pieces placed by hand as tile objects, `forest-fg` is a collection of images over one packed sheet, a sub-rectangle per piece (pixel defocus) | front | objectgroup `foreground` of tile objects per room, `parallaxx` and `parallaxy` 1.6, formula in Offset; every standing piece has a `-foot` under it and every hanging piece a `-top` over it (bleed) |

- **Trees on the play tier, the decor tier's density ([D162](DECISIONS.md#d162-a-tree-with-a-big-crown-on-every-forest-screen-635-2026-11-28), [#635](https://github.com/jlogicgames/edgard_in_kimeria/issues/635)).** Nearest the hero the forest is about
  one tree per screen (one per 500 to 650 px where gameplay allows): a `Decor` trunk (`trunk` or `trunk-knot`, behind the play
  tiles) under a big crown hung from the room top (`crown-droop`, `crown-broad`, `crown-round`, each also mirrored and each also
  in a fine-clump style, `-fine`, about half the trees each), its leaves
  down to y 119 to 156. The mid layer's 1024 px repeat is left as it is. Kinds, sizes, palette, the placement table and the
  accepted gaps: "Trees and crowns" in "Active decor objects" below.
- **Dead branches and fallen trunks in the mid layer ([D177](DECISIONS.md#d177-dead-branches-and-fallen-trunks-on-the-far-trunks-mushrooms-and-sticks-on-the-forest-floor-2026-12-01-amends-d108-d120), author 2026-12-01).** The straight mid trunks read as posts, so
  boughs, twigs and broken stubs grow from them, and two fallen trunks (a thick barked one and a thin mossy one) lean across the
  strip. In the mid layer's own keys: a root wears its trunk's bark, so no seam shows; a fallen trunk is lit along its upper side,
  toward the moon; leaf clusters lie in front, and bark added inside a `leaves` box uses keys the wind never glints on. Most twigs rise
  or run level, about one in ten sags (author, 2026-12-05). Drawn by hand for this game (#830): the first shapes were adapted
  from a third-party pack and were redrawn from scratch with new silhouettes, so nothing of the pack remains; `mid.grid` is the source.
- **Floor decor ([D177](DECISIONS.md#d177-dead-branches-and-fallen-trunks-on-the-far-trunks-mushrooms-and-sticks-on-the-forest-floor-2026-12-01-amends-d108-d120)).** `art/parallax/forest/floor.grid`: `shroom-toad`, `shroom-cluster`, `shroom-tall`,
  `shroom-pair` (9 to 23 px high) and `twig-curl`, `twig-low`, `twig-long`, `twig-snag` (9 to 30 px), each with a mirrored `-m`
  twin. Still, one frame. Decor tier with real dark hues (russet, ochre, slate-teal and bark brown), no contour, no moon rim, no
  red, violet, lime or honey, and no tuft of three caps, so none reads as a trap, its look-alike or a pickup. Placed by rule
  (`tools/floor_decor.py`): one typed pattern along every static floor from y 240 down (mushrooms from y 272 down: higher, the crowns behind have their tone), 16 px clear of gameplay objects near the
  floor and of anything that falls, 64 px between mushrooms and fungi (and the healer's mushroom) and between sticks and root
  traps, never over a trunk or bush and never in the column beside a bare tile tree (a cave side room has its own clearance and pattern, "Cave side rooms" below). About one piece per 70 px of floor. Measured over every camera: outline at most 0.195, body
  0.083 to 0.198.
  The installer (`tools/parallax_game.py --floor ROOM`) measures each piece as the contrast gate does; where one would leave the decor tier it tries the next piece of the pattern, and leaves the place empty when none fits ([D281](DECISIONS.md)).
- **Shared sky objects (author, 2026-11-19).** One moon and one set of clouds serve every world (Forest, Swamp, Steppe, Castle); in the
  Castle they are seen through the windows. Their shapes are shared; the Swamp recolours them through `base` (`art/parallax/swamp/`, the clouds in three sheets; on the screen in `swamp/backdrop.tmx`, [#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)). The moon is fixed on screen (factor 0 in x and y): it never moves with the camera and sits
  at the same screen position in every room. The clouds drift continuously over time at a constant speed per cloud layer, independent of
  the hero and the camera, and wrap at `wrapx`; the sketch uses 3 px/s. The drift is not snapped to whole pixels, so the clouds glide.
- **Grass on every open top ([D295](DECISIONS.md#d295-grass-on-every-open-top-of-the-forest-1092-2026-12-17), [#1092](https://github.com/jlogicgames/edgard_in_kimeria/issues/1092), author 2026-12-17).**
  Every top of earth under the open sky wears the pale grass cap: floors, steps, cliffs, hanging blocks, ledges and the floors of hollows. It is the
  walk cue, so it lies on all ground the hero can stand on and on nothing else: earth with no solid in it is scenery and stays bare (D112), a cave has its lip of
  bare stone (D209, D296). The installer lays it from the tiles there are; `CollisionVisibilityTest` fails a bare top,
  and any ground of a cave drawn where no solid carries the hero (D297). No mound and no floor decor stands over a pit (`tools/test_cave_rooms.py`).
- **Floor line and soil band (D144, [#648](https://github.com/jlogicgames/edgard_in_kimeria/issues/648), 2026-11-26).** The floor
  line of every forest room is **y 304**, so **64 px** of soil (four tile rows, y 304 to 368) show under it for the bottom foreground
  detail. Everything measured from the floor sits 16 px higher than before; the ceiling, sky, moon and clouds stay. The `far`,
  `grove` and `mid` layers rose by the same 16 px (`offsety`), so the grass stands on the floor line and the spruces show as deep as
  before; every standing foreground piece rose with them. The y positions in the colour and value tables of this section are the
  layers' art rows and measurements from before the raise: `far`, `grove` and `mid` are now drawn 16 px higher.
- **Sketch files.** `art/parallax/{forest,shared,swamp}/*.grid` (one char per pixel, colours `RRGGBB` or `RRGGBBAA`)
  are the drawing; soft edges are drawn there as flat colours with alpha, the exporter applies no filter; `tools/parallax_sprites.py` exports the sheets and `.tsx` files; `tools/parallax_game.py` installs them into the game (`assets/` and the drawn layers of every room map); `tools/parallax_mock.py` builds
  `mock.tmx` over the first room of forest-1, renders previews at cameras 0, 320 and 640 and checks the
  foreground (section 3); `--room calm` does the same for the calm room (`mock-calm.tmx`, terrain sketch, `preview-calm-{a,b,c}.png`
  at cameras 0, 80 and 160 and 2x copies), and `--check` checks both mocks. `--room calm` also writes `preview-calm-walk.gif` (start to exit at
  the hero's run speed, `MOVE_SPEED`, 129 px/s since D166, steady camera, run cycle), 70 ms a frame (14.3 frames/s) at 2x nearest with one global 127-colour palette (under 5 MB).
  All `preview-*` files are local output (git ignores them): run the tool to see them.
  The look frames (`-up`, `-down`) and `preview-calm-look.gif` went with the look up/down (D111).
- **Code (built 2026-11-19, forest-1).** The game does not use libGDX's `TmxMapLoader` or `OrthogonalTiledMapRenderer`; `tiled/TiledMapData`
  keeps the scenery apart: a tile layer is scenery when it has a `parallaxx` or `parallaxy` attribute or the layer property `scenery=true`
  (the factor-1 `floor-decor`, `play-above`, `play-below` and the layers of play tiles beside the columns, `play-half` and `play-aside-N`, D297, D299); it is read into a `SceneryLayer` (factors, `offsetx/y`, `opacity`, `driftx`, `wrapx`, cells
  resolved to regions) and never reaches `backgroundGrid` or collision. Several tilesets per map work (sheets and collections of images).
  `<imagelayer>` and `repeatx` stay unread: the layers are tile layers, as wide as their factor needs. `world/ParallaxRenderer` draws the
  scenery in `Level.render` before `renderBackground` and the room's foreground after `fairy.renderFront`; the HUD stays its own later pass
  ([DEVELOPMENT.md](DEVELOPMENT.md#scenery-layers-and-the-foreground-parallax-236), D108). `python3 tools/parallax_game.py` copies the sheets
  into `assets/` and lays the drawn layers of every room map from the sketch pieces (the world's distant layers, `forest/backdrop.tmx`, it never touches, D286); their play tileset is the terrain sketch (`assets/tiles/ForestTerrain.tsx`,
  `assets/images/Tileset/ForestTerrain.png`); the third-party `Tileset.png` and `Forest.tsx` are deleted (D112). It also installs the
  Swamp's play tileset (`art/terrain/swamp/terrain.grid` to `SwampTerrain.png` and `SwampTerrain.tsx`, [#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)), which the maps of `assets/tiles/swamp/` draw.
- **Offset.** `x * (1 - factor)` from the camera, **not snapped** to whole pixels on either axis
  ([D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)): the camera moves by
  fractions of a pixel, and a snapped offset stepped every layer back and forth while it did. To match what Tiled shows, use the view centre measured from
  the map's `parallaxoriginx` (Tiled lines the layers up when the view is centred on the origin), not the camera's left edge. The
  distant layers are the world's own (`forest/backdrop.tmx`), one pattern each, drawn again every `wrapx` (far 512 px, grove 768, mid 1024, the
  clouds 1024; the factor-0 sky, stars and moon are one 672 px screen); a room sees them from its `backdropx` (originX minus it), which carries them
  on from the room before ([ROOMS.md](ROOMS.md)). Across a room change they hold their place vertically only while the rooms share a floor camera top
  (all forest rooms do, `everyForestRoomSharesOneFloorCameraTop`); the foreground's origin is the new room, so it jumps, and `RoomFade` hides
  the jump.
- **Vertical parallax (author, 2026-11-19).** Each layer's vertical factor is its horizontal factor (sky, stars, moon, clouds 0; far
  0.15, grove 0.25, mid 0.4, play 1, foreground 1.6), measured from the floor camera, so the steady frame is the authored one:
  `screenY = (y - originY) - f * (camTop - originY)`, with y the art's y in the room, originY = room y + 8 (`FallingTrapLayout.floorCameraTop`
  for a 368 px room and the 360 px view) and camTop the camera's true top edge, not snapped (see Offset). The mock draws whole
  pixels: it is exact at the floor camera and within half a pixel of the game at any other camera top; its bleed check uses the
  game's exact vertical offset. The hero no longer looks up or down
  (D111): the camera top lies between the room top (0, with the follow focus at y 200 or higher) and 8 (at y 208 or lower, so on the floor). The focus is the top of the
  hero's box with 24 px of slack upward, and the camera eases to it ([D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)), so a jump from the floor leaves the top at 8. The top also moves during
  a room change, so a layer of factor f is seen at most 8 f px off its authored place (12.8 px at the foreground's 1.6), and the screen
  shake (at most `ScreenShake.BLAST_AMPLITUDE_PX`, 5 px, clamped to the room so it never carries the view
  past the room's top or bottom) travels only as far as the camera has room left: at each camera top the margin counts that
  travel (1 + f) times, conservatively, and nothing below the floor camera or above the top one
  ([D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)). The bleed art is trimmed to that plus one tile row (D111): far and grove 16 px below the room, mid
  32 above (`offsety` -32) and 16 below (far and grove `offsety` -16, D144), `play-above` 1 row and the deep soil 1 row (the ground's bottom row on the room's last row
  becomes its buried variant, tile ids 61 to 63 become 70 to 72 of the terrain sketch: no nubs, graded `2f2117` to `150e0a` into the
  deep soil), the sky 24 rows. Over a hanging piece its `-top` (2 tile rows, room y -24 to 7) draws what it hangs from, open; under a
  standing piece its `-foot` (2 tile rows since the floor raise, D144) carries the same stems and blades straight on down (author, answer 10); the two `edge-*`
  pieces are 4 rows tall (to room y 375 since D144) and need no foot; the piece's own rows 0 to 7 are empty. Bleed art lies outside the steady
  frame (y 8 to 368), so the steady previews are unchanged by it; only the buried bottom row (room y 352 to 368) and `rise-trunk`'s shell
  show there. Trimming it changed no pixel of any room's frame at camera tops 0 to 8 (63 frames of the three game rooms, before and after).
  Tiled: the layers' `parallaxy` equals their `parallaxx` and the map's `parallaxoriginy` is 188 (8 + half the view): Tiled has one
  origin per map, as for x, but every forest room lies at y 0, so in y it is right for every room.
- **Foreground origin per room.** A factor of 1.6 cannot be authored on one map-wide layer: on the long map of forest-1 (before D286) it would have had to be about 10.6k px wide
  (every room's art 1.6 times its length). The foreground is therefore an objectgroup `foreground` of tile objects, each room's pieces
  positioned relative to that room, and the game draws `screenX = (x - roomX) - f * (camX - roomX)` with f = 1.6, x the object's x relative to
  the room origin, roomX the room's left edge and camX the camera's true left edge (the mock and its gate draw whole pixels; the game is never
  more than half a pixel past the places the gate checks). Tiled draws the group with one parallax origin,
  so it shows the foreground correctly for one room origin (the group's property `roomx`; the mock shows room 0). A room's map holds only that
  room's groups (D286). The game reads up to two groups per room (`foreground-<room>` at 1.6 and, drawn after every sharp group,
  `foreground-near-<room>` at 2.2; `roomx` the room's x in the map, objects relative to the room) and draws the current room's in file order. The mock (`tools/parallax_mock.py`) implements the formula for one room; `--check --game` reads the game
  map's own groups.
- **Web.** Each layer texture at most 2048 px wide; NPOT is fine with clamp and Nearest. Soft-alpha art is drawn 1:1 at integer
  offsets with Nearest, never scaled.
- **Pixel defocus is a new category, argued on its merits.** The foreground carries depth of field and the moon's glow
  carries light, not objects: no outline, no tier to be loud in, nothing to interact with. They, the cave wall sheets (below) and the Swamp's sky, moon and water are the art
  allowed partial alpha, drawn by hand in the grid as flat stepped tones and an ordered-dither fringe (no Gaussian blur: the author found blurred smudges clash with
  the pixel art, third pass; the one exception from 2026-11-25 to 2026-12-14 was the giant leaves, [D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25), blurred into the sheet by the exporter; the author took it back, #970, so nothing is blurred), never computed at run time (no shader, no render target; the Swamp's fog is not a sheet but a shader, [D353](#the-fog-of-the-swamp-d353)). The background strips carry gradients and mist and may use as
  many colours as the dither needs. `tools/sprite_layouts.py` registers the two categories and `check_sprite_art.py` (`validateSpriteArt`)
  checks every PNG in `assets/images/parallax/`: `PARALLAX_LAYER_SHEETS` (sky, far, grove, mid, floor, swamp-plants, swamp-floor, swamp-haze, swamp-far, swamp-mid, swamp-mirror, swamp-hills, swamp-thicket, stars, clouds, the Swamp's three cloud sheets: indexed, binary alpha, native
  size) and `PARALLAX_SOFT_SHEETS` (`forest-fg`, `swamp-fg`, the moon, the cave and den wall sheets `forest-cave*` and `forest-den*`, `swamp-sky`, `swamp-moon`, `swamp-water` and `swamp-boughs`: 8-bit RGBA, native size, alpha not limited; the gate reads the PNG
  header, not the pixels). A PNG there that is in neither fails.
- **The cave sheet's shade and light** ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873)). The grain, cracks, stones and far rock of a cave side room are translucent
  shade and light, so that one drawing takes the value of whatever gradient band it lies on; opaque colours would need a copy per band or
  show flat square patches. It carries no object either: it is the back wall. Only the typed alpha values 0, 24, 36, 48, 85 and 255 are
  allowed, pinned by `tools/test_cave_sheet.py`, because the sheet gate does not read the pixels. Since D312 each cave has its own
  wall sheet (sixteen `forest-cave-<id>` over `forest-cave`, `forest-den-teeth` and `forest-den-midges` over `forest-den`); the
  same test holds them all to these values.
- **Open items:** still open is the spirit-light hue of the Steppe and Castle stages (section 3; Steppe [#651](https://github.com/jlogicgames/edgard_in_kimeria/issues/651), Castle [#652](https://github.com/jlogicgames/edgard_in_kimeria/issues/652)). Built: `check_contrast.py` now composites what the game draws behind a sprite (the flat colour, the scenery layers at every steady camera x
  where the placement is on screen, drift phases of the clouds, then the play layer), and over that real background every sprite now passes the
  tiers; the decor rule is now relative to the composited background (D108, author decision 2026-11-20: no absolute ink floor). A monster
  body is measured only where it can lie (D108: along its monster's range or route, dropped to the floor below); since [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21) a body keeps its live
  palette and is measured as active, so the body numbers below are history. The remains and the bush
  were repainted by tone role (`art/objects/{monster/*-body,decor/bush}.grid`). Measured, outline max and body range per world: beetle 0.176 /
  0.163 (forest-1), 0.171 / 0.176 (forest-2); spider 0.181 / 0.097 to 0.177 and snail 0.181 / 0.099 to 0.173 (forest-1, their only world);
  bush 0.156 / 0.148 (forest-0), 0.198 / 0.198 (forest-1), at most 0.198 / 0.198 over all three worlds, the forest-2 bush at x 1060 0.156 / 0.147. `validateContrast` passes: the forest-2 bush that stood in front of the third-party cliff tiles
  ([#189](https://github.com/jlogicgames/edgard_in_kimeria/issues/189)) moved from x 1040 to 1060 (outline 0.156, body 0.147; D108). The trunk, the lever and the fairy were recoloured on 2026-11-20 (trunk
  outline 0.351 to 0.197, body 0.160 to 0.407 to 0.084 to 0.194; lever 0.077 to 0.439;
  fairy 0.136 to 0.269 to 0.314 to 0.376, glints 0.179 and 0.215 to 0.323 and 0.377);
  **Cancelled (D61): will not be implemented** (original text kept): the draw-call and fill budget on mobile
  web, measured on a phone (through `NoopBatch`, the layers and the foreground of a `forest-1-mob` frame are 3 187 region draws and 9 texture
  switches at 640 px and 3 698 and 9 at 800 px, after 4 198 and 15, and 4 866 and 21); swaying trees (deferred from #239; no sway since 2026-11-25, wind gusts of light instead, "Wind in the crowns" below, [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)). Built: the
  parser, the renderer (`ParallaxRendererTest`, `TiledMapParallaxTest`), `AllocationBudgetTest.forest1ParallaxLayersAndForeground` (0.0 B/frame)
  and the game-map check (`python3 tools/parallax_mock.py --check --game`, `validateParallax`).

### 3. Readability rules

These are the only limits on the layers.

- **Foreground cover (rule B, author, 2026-11-19).** On screens and in places with no trap the foreground may cover the terrain's
  walk edge and the hero, even fully (like the full-screen chains of Dead Cells). It never covers what section 3 excludes (next
  rule), at any camera x of the room with the steady camera (camera top 8); while the camera top moves by 0 to 8 px the foreground
  shifts by at most 12.8 px (17.6 px for the near group, that is 9.6 px against the play layer), which the 16 px margin around each excluded rect absorbs. One exception for the hero: at the RoomStart and RoomExit boxes he stays visible above the
  waist (the top 25 px of his 40 px figure, plus 16 px around), so a respawn and an exit always read. A wolf den's host room (D306) is protected the same way: its `DenPit` (the pit with 16 px lips each side, down to the room's edge) and its `DenReturn` (a 48 px box, the hero above the waist) are never covered. These rules and the cover time
  are checked at the steady camera (camera top 8), where heights are exact: the hero walks and stands there.
- **Cover time (extends rule B, author, 2026-11-19, third pass; tightened in its review).** The foreground may cover the hero
  where there is no trap or enemy, but never hides him (near) fully where he stands, and never for more than 0.5 s of walking. Hidden
  means 85 % or more of his figure (a 14x40 px rect: the body's width, x 17 to 31 of the 48 px box (`Player.BODY_WIDTH`, D166), and the drawn
  figure's 40 px up from the floor line, D168) lies under foreground pixels of alpha 128 or more (128, not 200: the dark fringe at alpha 192
  hides the dark hero as well as the solid body). The camera is the game's steady camera: the box centre (box x + 24,
  `Player.centerX`) minus half the view, clamped to the room. Two rules, both in `python3 tools/parallax_mock.py --check`:
  - *Standing:* at every box x of his floor route (1 px apart, from the RoomStart box to where he triggers the RoomExit) he is
    never hidden.
  - *Walking:* walking that route at 129 px/s (`Player.MOVE_SPEED`), on the floor and at a jump's apex (77 px up), the longest
    hidden run is at most 0.5 s.

  Sideways, the game's camera follows a focus kept in a dead zone 42 px wide (`Player.DEAD_ZONE_WIDTH_FACTOR` 3 x the 14 px body) around
  the box centre, so while he walks it lags him by up to 21 px (D166; the replay below was run at the old 11 px body); replaying the walk with the dead zone and the camera's chase
  changed the longest hidden run by at most 0.01 s, so the check uses the centred camera. Measured on the mocks after the review
  pass: standing hidden at 0 of 665 box x in the calm room (39 before: by the reeds at x 138 to 159 and the trunk at x 411 to 427)
  and 0 of 1145 in the busy room; walking 0 s on the floor and 0.19 s at the apex in the calm room (0.22 and 0.20 s before), 0 s in
  the busy room. Sprite sizes stay; the pieces are drawn open instead (lace: separate stems, fronds and blades with gaps, thinnest
  in the hero's band). A gap shows him only where it is 5 px or wider, since the fringe 2 px out from a piece still counts; so the
  reeds are four 2 to 3 px blades about 10 px apart down to the ground, and the trunk is an old hollow trunk whose bark shell is
  5 px on each side of an arched opening through the hero's band. While the camera follows, a piece of factor f passes the hero
  at f times his run speed (129 px/s since D166), so a higher factor shortens the cover; where the camera is clamped at a room end the piece stands still and he
  passes it at his run speed whatever the factor. Factor measured (third pass, at the 100 px/s run before D166, calm mock room, floor and apex, alpha 200): 1.6 gives
  0.17 and 0.16 s, 1.8 0.17 and 0.14 s, 2.0 0.17 and 0.13 s; the busy mock room 0 s at all three. The longest cover was at a
  clamped camera (the reeds by the start), which a factor cannot shorten, while 1.8 and 2.0 narrow the clear runs a tall piece
  needs (calm room: 230 px at x 464 to 205 and 180 px; the 41 px reed run closes at 2.0), so the factor stays 1.6.
- **Exclusion.** The foreground never covers a floor trap or a hanging trap, its at-rest cue (D71), an enemy, a pickup, a hint, the used
  part of a mechanism, a D7 warning or a hint zone (author, second pass, confirms hanging traps). Each room is checked against those
  rectangles (plus 16 px, none under what stands on the floor) at every camera x of the steady camera; a failing room is fixed in the map. The excluded
  set is the active tier of `tools/check_contrast.py` plus a red mob's patrol range, a lift's travel and a spider's route (its silk
  and leap range); the hero's start and exit boxes keep only the waist rule above. The sketch check is `python3 tools/parallax_mock.py --check` (objects of the room, every 1 px of camera; it
  checks what is on screen at each offset and exits 1 on any cover, on the hero above the waist at RoomStart or RoomExit, or on a
  cover time over 0.5 s, and prints the longest cover time of each mock; all at the steady camera); the game
  gate is `python3 tools/parallax_mock.py --check --game` (`validateParallax`). The excluded rects decide where the big pieces go: in the
  busy mock room every column crosses a floor trap or a mechanism at some camera, so the big shapes hang from the top (each strand
  as deep as its place allows) and the low clumps stay on the floor line.
- **Giant leaves ([D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25), author 2026-11-25).** The nearest layer: very large dark leaves on thick stems, **sharp** like every other piece (they were baked out of focus from D143 until the author chose
  them sharp on before and after frames, 2026-12-14, [#970](https://github.com/jlogicgames/edgard_in_kimeria/issues/970): the blur fell out of the pixel style). Nothing in the foreground is blurred, and no room loses a piece for them.
  Six pieces (`edge-giant-left` 208x352, `edge-giant-right` 240x288, `edge-giant-low-a` to `-d` 112 px tall) from two typed leaves
  (`leaf-giant-a.txt`, `leaf-giant-b.txt`, 85x112 and 88x89, front tones, the back ones a tone darker by palette swap) and typed
  stem lengths (`stem.txt`) in `art/parallax/forest/near/`, stamped by `stamp.py` from the `giant-*.spec` placement lists;
  the `blur=` option is gone from the exporter and the stamp tool; a piece line with options is an error. **Factor 2.2:** they lie
  in the room's own group `foreground-near-<room>`, drawn after `foreground-<room>`, and cross the screen 1.375 times as fast as the
  sharp pieces (1.6). A side mass stands on the screen's left edge at the first camera or the right edge at the last one (23 of 24
  rooms have the left one, 12 the right one), the 122 clumps along the bottom, mostly under the floor line; **43 of them, in 23
  rooms, rise until their leaves reach the floor line** (author, 2026-11-25: too few; now and then up to floor level, for variety,
  never over a trap), and 24 of the sharp low clumps in 21 rooms rise the same way. `forest-entry` has no raised leaf clump: its
  pits and objects leave none a place.
  **Bottom detail (author: "add more of the bottom pieces that were there before, then they will be visible"):** 140 more sharp
  pieces, 3 to 11 a room (`MORE_BOTTOM` in `tools/parallax_game.py`: ferns, clumps, tufts, reeds and rising ferns), in the gaps
  between and beside the giant leaves; nothing was removed.
  On top of rule B the giant leaves stay clear of every open pit plus 16 px (`check_giant`), and hide at most **35 %** of any sharp
  piece's on-screen pixels over the room's cameras together and at most **50 %** at the first or last camera, judged where at least a
  quarter of the piece is on screen (`check_share`); both are part of `validateParallax`. The hero cover time counts both groups
  together. **The HUD needs no clearance (author, 2026-11-25):** it is drawn after the world, over every layer, so a foreground
  piece under it is acceptable and nothing is moved or gated for it.
- **The middle of a long room ([D153](DECISIONS.md#d153-the-middle-of-a-long-forest-room-is-not-left-empty-spread-hanging-pieces-and-rising-stems-664-2026-11-27-amends-d113), [#664](https://github.com/jlogicgames/edgard_in_kimeria/issues/664), author 2026-11-27).**
  In a room 736 px wide or wider the near pieces at the ends are not enough. Between them go **occasional** hanging pieces, spread
  along the room with open sky between them, and rising stems on the stretches with no traps, where the player only walks through,
  placed in Tiled in the room's own groups. Prefer a light piece (`near-sprig`, `near-fern`); in a room with a falling or thrown stone
  never the canopy, and by a falling stone's swaying `HangingVine` objects a fern rather than a vine curtain. Leave room for the
  trees of [D162](DECISIONS.md#d162-a-tree-with-a-big-crown-on-every-forest-screen-635-2026-11-28).
  `validateParallax` (`check_middle`) fails a room with, in foreground px, more than **320** without a hanging piece, more than
  **480** without a tall rising piece, less than **96** of open sky between hanging pieces at some camera, a hanging or rising piece
  at a top y its table does not allow, or a `near-canopy` beside a stone; for a long stretch it names the piece and x that would
  fit. A longer stretch passes only where no piece passes rule B, the cover time, the giant leaves' share and (hanging) the open
  sky at any x of it, **64 px** clear of the pieces at its ends and, at an end of the room's foreground, with at least **0.3** of
  its width in view. In most long rooms that is so for the tall stems: only a few of their stretches are free of traps for the
  whole sweep of a piece at factor 1.6, so several rooms take a stem partly out of view at an end. In a Swamp room a tall piece
  stands in the corners at the room's ends, 160 px of it in view at most, or over a long run where nothing happens, and low clumps
  under the walk line hold the 480 px ([D345](DECISIONS.md#d345-in-the-swamp-a-tall-fern-stands-in-the-corners-or-over-a-quiet-run-781-2026-12-31-amends-d153)).
- **Bleed (vertical parallax).** `python3 tools/parallax_mock.py --check` (also `--game`) runs `check_bleed`: at every camera top from
  0 to 8, the range the camera moves in (D111), no layer shows a cut edge, with a margin of 2 (1 + f) px for the screen shake (conservative:
  the shake is clamped to the room). Every layer of the map must be present (`play-above`, and `play-below` in the game map); a tile
  layer whose art touches its first image row must start above the screen, and a strip layer (sky, far, grove, mid) must end below
  it at its last drawn row; the play layer, `play-above` and `play-below` count as one stack (first and last drawn rows). Every foreground
  piece that has a `-top` or `-foot` in `fg.grid` must have it at the position `with_bleed` gives (a removed or moved partner fails); a
  `-top` must start above the screen at its first drawn row (its piece's own rows 0 to 7 are empty) and a `-foot` or an `edge-*` piece
  must end below it. No edge is accepted. Not vacuous: `BleedCheckTest` (in `test_parallax_game.py`) removes each `-top` and `-foot` in turn
  in every room and mock, then `play-above`, `play-below`, `mid` and `sky`, and each removal fails the check; the shipped rooms pass.
  The seam-run heuristics of the look-range check are gone with the look (D111).
- **Calm room (bottom-rising foreground).** `python3 tools/parallax_mock.py --scan` measures every forest room: protected rects per
  1000 px, the longest stretch no rect touches and where a column from the screen bottom to y 120 stays clear at every camera.
  `forest-1-mob` (history: the figures below are those of the 800 px room of the time, one red mob at room x 256, one fireball refill at x 688; since #973 it is 1,184 px with its refill at room x 1072) had the longest clear stretch of all 22 rooms
  (304 px), 5.0 rects per 1000 px (each object counted once, with the hero's start and exit boxes; the first room, `forest-1-traps`:
  14.8, longest gap 96 px, widest tall run 16 px) and, among the rooms whose camera moves 160 px, the widest clear run for a tall piece
  (230 px, x 464 to 694), best once the tutorial rooms are set aside (`forest-0-platform` has 279 px). Only the stems cross the floor band (y 256 to 304 since D144); fronds, boughs and blades spread above it and the
  stems run straight on below the floor line, where nothing is protected. Its foreground: `rise-trunk` (a near trunk about 34 px wide where the hero passes, a
  rounded snapped top with no spiky crown, bark furrows, a bough with a few broad rounded leaves on short stalks and gaps between
  them, its bark shell running straight on into the soil, no roots: answer 10) and `rise-fern` (four separate arching fronds on thin stems from a loose base, pairs of small rounded
  leaflets with clear gaps between them, no spikes or hooks: a saw edge reads as thorns, the trap language) together in the clear run,
  `rise-reeds` (five separate blades straight from the ground, no bare stalk, soft rounded tips, close together through the floor band
  and parting above it) in the 41 px run at x 151, the vine curtain and the corner leaves from the top, and three low clumps; the hero
  passes behind the trunk, the fern and the reeds, hidden at most 0.17 s at a time (cover time, above; before the lace redraw 0.22 s on
  the floor and 0.36 s at the apex).
  **After #507 (2026-11-19) the room is no longer this calm:** a red mob at x 192 (patrol 192 to 400), a falling branch at x 464 and an explosive
  stump at x 592 now lie on the route, and the first sketch's middle stretch is protected. No x of the room takes `rise-trunk` any more and the
  fern and the reeds fit only at the room's ends: the foreground is the vine curtain and the corner bough from the top, `rise-reeds` at x -50 (left
  end), `rise-fern` at x 780 (right end) and three low clumps (`CALM_FOREGROUND` in `tools/parallax_mock.py`, the game map's group
  `foreground-forest-1-mob` until D113 gave the room the near canopy and fern beside the vine curtain). Rule B and the bleed check pass in the game map (0 covered objects, standing hidden at 0 of 665 box x, the hero
  hidden 0.00 s on the floor and at the apex, 0 visible layer edges in 8694 frames); `mock-calm.tmx` and its previews were rebuilt.
- **Ambient lights, by stage (author, 2026-11-19).** Forest and Swamp use fireflies: the #472 lime fireflies in the play layer, under
  their own rules (the Fireflies (#472) paragraph below). The draft's periwinkle distant lights are withdrawn. Steppe and Castle use pale
  spirit lights instead: 1 to 2 px, at most 12 on screen, alpha at most 0.6, drawn in the mid pass so they never lie over the play layer.
  Their hue is to be chosen with those stages (Steppe [#651](https://github.com/jlogicgames/edgard_in_kimeria/issues/651), Castle [#652](https://github.com/jlogicgames/edgard_in_kimeria/issues/652)). Banned hues for
  spirit lights: lime and sulphur (spores, fungi), yellow, gold and ember (fire), magenta, red (danger), violet (pickups), aqua and teal
  (the fairy, D82). A spirit light drifts at most 8 px/s and breathes on a 3 to 5 s irregular period, never on the fungus's 2.5 s or the
  fissure's 0.5 s beat. No trails.
- **Motion.** Clouds drift at a constant speed (sketch 3 px/s); spirit lights at most 8 px/s (fireflies keep the #472 flights); the
  moon never moves; the foreground moves only with the camera; nothing flashes, sways fast or changes colour, except the wind's gust
  glints ("Wind in the crowns" below, [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)), which lighten single leaf
  pixels as the front passes and move nothing. The ambience stays slower than the slowest trap telegraph.
- **The light stays above the play.** The play band (the floor up to a jump's height) sits on the dark foot of every layer; the light
  sky, the moon, the clouds and the lit tree tops stay above it.

### Wind in the crowns (D163, [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593))

Approved by the author on 2026-11-27; on 2026-11-28, after seeing it in the game, the author chose to strengthen it, from specks of
1 or 2 px to patches of leaf ([D163](DECISIONS.md#d163-wind-is-shown-as-gust-waves-of-light-through-the-leaves-one-shared-wind-model-593-2026-11-28)).
Wind is shown as **gust waves of light through the leaves**. No tree, bush or sprite moves, bends or animates. There is no random
flicker: a glint appears only where a gust front passes. Built: `world.Wind`, `effects.CrownGlintFx`, `KIND_GLINT`
([DEVELOPMENT.md](DEVELOPMENT.md#wind-and-leaf-glints-593)).

**The gust.** One model, `world.Wind`, shared with the Steppe ([#108](https://github.com/jlogicgames/edgard_in_kimeria/issues/108),
[#109](https://github.com/jlogicgames/edgard_in_kimeria/issues/109), [#400](https://github.com/jlogicgames/edgard_in_kimeria/issues/400)).
World X grows to the right.

| Value | Number |
| --- | --- |
| Direction | left to right (+x) in every forest room, the way the clouds drift |
| Front speed | 180 px/s |
| Band width | 72 to 96 px, drawn per gust |
| Period (start to start) | 8 to 12 s, drawn per gust; never shorter than the sweep plus 0.3 s, so a very long room stretches it |
| First gust | starts at the room's left edge 1.5 s after the room starts |
| Sweep | from the room's left edge until the band has left the right edge for the deepest layer and the latest spot, and 0.1 s more; 7.8 s at most in a 1120 px room, so two gusts never overlap |
| Calm | no glint at all between gusts: a leaf beyond the room's edges never lights, and one found too late to finish within the sweep (a frame over 0.1 s) stays dark |

**Envelope.** `s = 0.35 + 0.65 * sin(pi * p)`, where p (0 to 1) is the front's progress across the room. The gust enters faint, is
brightest mid-room and dies out. s sets the share of spots that light, `0.45 + 0.30 * s` (55 % at the ends, 75 % mid-room), and
each glint's peak alpha, `0.5 + 0.5 * s`.

**Ragged front.** Every leaf spot has its own fixed delay of 0 to 0.20 s (up to 36 px of front). Which spots light is decided per
room and per gust, so a retry shows the same gusts and two gusts differ.

**One glint.** A small ragged **patch of leaf**: one of a few typed leaf-cluster masks, of which only the pixels on leaves of its
depth are drawn, so it takes the edge of the leaves under it. It stands still for the time the band takes to pass (band width /
speed: 0.40 to 0.53 s), fades in over the first 30 % of that, holds, and fades out over the last 50 %. Normal blending, never
additive, no halo. A spot is looked at once per gust, as the front reaches it: a leaf the camera brings in behind the front stays
dark.

**Depth: deeper is later and bluer.** Each depth's contrast against its own leaves is comparable to the crowns' (0.109 to 0.178 on
the mid layer against 0.109 to 0.158 on the crowns), because the mid and grove art is near black. By the author's decision of
2026-11-28 this replaces the "deeper is weaker" part of the first card and of [#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)
(D120's colours of depth, bluer and greyer, still hold).

| | Decor crowns | Mid leaf clusters | Grove spruces |
| --- | --- | --- | --- |
| Front delay | 0 | 0.35 s (63 px behind) | 0.70 s (126 px behind) |
| Patch, px (median) | 27 to 38 (32 to 35 by crown), masks about 10x7 | 29 to 47 (44), masks 11x7 | 9 to 24 (17), masks 9x4 |
| Colour | `3d5538` leaf green (OKLab L 0.42) | `0a343a` blue-teal (L 0.30) | `213d49` grey-blue (L 0.34) |
| Fleck, one glint in 8 (the whole patch) | `545a2b` warm yellow-green (L 0.45) | `1a3626` green (L 0.31) | none |
| Leaf pixels it may cover | the crowns' keys `m`, `l`, `n` (L 0.30 to 0.31) | leaf-cluster keys `4` to `9` (L 0.14 to 0.20) | upper-bough keys `7` to `a` (L 0.21 to 0.24), above the mist (art rows above 120) |
| Least share of a mask on leaf | 75 % | 60 % | 50 % |
| OKLab distance from the leaf under it, measured / limit | 0.109 to 0.158 / 0.17 | 0.109 to 0.178 / 0.18 | 0.108 to 0.138 / 0.14 |
| Spots | one per 150 leaf px (broad 68, droop 80, round 58; fine style 88, 81, 71), at least 9 px apart | up to 7 per cluster, at least 7 px apart (37 in a 1024 px loop) | up to 7 per spruce, at least 7 px apart (42 in a 768 px loop) |
| Live cap (most seen alive) | 64 (42) | 24 (13) | 16 (7) |

Every distance stays far under the active floor of 0.28 (D76), and no colour is near the fireflies' lime `b8f23a` or the fungus
honey `e2b25a`. The total cap is **104**. A full pool skips the new glint; it never cuts a live one short; in the shipped rooms
none is skipped.

**Crown keys.** On the crowns of D162 only the leaf green `m` and `l` and the olive tips `n` light. The lit tops `p` and `o` (L 0.35
and 0.38) lie 0.07 and 0.04 from the leaf-green glint, which would not be seen on them; the contour `k` and the shades `d` and `q`
lie under the glint's reach (the fleck is 0.17 to 0.23 from them); the bark never lights.

**Measured on the shipped rooms (2026-11-28; `WindRoomsTest`).** At the first, middle and last camera each gust lights at least
**11** crown or mid glints and the calm none. The last camera of `forest-nest`, whose right half has no crown either, lights none (grove only, 24). **forest-4 (#1033, 2026-12-15):** the first and middle cameras of all 18 rooms keep the 11 crown or mid glints a gust, after the first tree of nine rooms moved to room x 184 to 304 and five trees were added ("Trees and crowns"); the last camera of nine rooms (`forest-eaves`, `-roots`, `-gorge`, `-midges`, `-warren`, `-logs`, `-wake`, `-pale`, `-watch`) lights 0 to 10 near glints a gust and the grove 2.8 to 19.8 (listed in `NO_NEAR_GLINT_AT`). Since [D301](DECISIONS.md#d301-the-dangers-of-forest-4-in-the-authors-amounts-1105-2026-12-17) `forest-eaves` and `-wake` light at least 16 and 40 there and left that list; seven rooms are on it. `forest-1-escalators` and `forest-1-climb` have no tree (D162) and no mid glint in
view: there only the grove shows the gust, at least 10 glints per gust. A full pool skips nothing (ten seeds, three cameras;
ceiling 2 %).

**Seen in the web build (2026-11-28, still camera, frames 50 ms apart, pixels that differ by 6 or more from the same run without
wind, in 640x360 px; captured before the fine-clump crowns of D162 returned and before the final map and calm fixes).**

| Room | Changed px at the peak, first glints to patches | Lit time per gust, patches | Largest channel difference |
| --- | --- | --- | --- |
| `forest-walls` (two crowns then, one since #947) | 24 to 860 | 3.2 to 3.7 s | 49 of 255 |
| `forest-1-spider` (two crowns) | 27 to 1,106 | 2.8 to 3.9 s | 49 |
| `forest-1-escalators` (no tree) | 3 to 80 | 0.8 to 1.7 s (the second gust cut by the capture) | 36 |

On the crowns the wave reads at 1x as leaves catching light from left to right. The mid clusters and the spruces read as quiet
accents behind it; in a room without a tree the gust is a few strokes on one spruce and is easy to miss.

**Spots.** Each grid types where its leaves are, `leaves x y w h` boxes under its frame or piece (`mid.grid`, `grove.grid`, every
crown grid: a crown's box is its frame below row 8, the rows over the floor camera's top edge). `tools/wind_spots.py` lays the
depth's patch masks (typed in the tool) on the art in those boxes, keeps the pixels of the allowed keys, takes patches in a fixed
order and no closer than the spacing, and writes `assets/wind/forest-spots.txt`; a mid or grove patch stays inside one 16 px
tile. A crown carries one patch per so many leaf pixels, so a bigger crown carries the same wave. A mirrored crown's patches are
mirrored with it, and where two crowns overlap, the patches of the one drawn first that reach under the other's frame are dropped.
`--check` (`validateWindSpots`) fails a stale file, a runtime sheet that differs from its grid and a glint colour over its
distance limit on any patch pixel.

**Draw order.** Grove glints directly after the `grove` layer, so the mid trunks cover them; mid glints directly after `mid`; crown
glints after the play-tier decor drawn over the play tiles (the crowns, D162, and the bushes) and before every vine, object, trap
and the hero. The foreground and the HUD cover all of them. A mid or grove glint moves with its layer's unsnapped vertical offset
([D154](DECISIONS.md#d154-the-camera-eases-up-and-down-with-slack-above-the-hero-678-2026-11-27-amends-d24-d111)), so it stays on
its leaf while the camera eases up and down.

**Exclusions.** No patch starts over a trap's column (the columns of the falling leaves: each trap's x range plus 24 px; on the mid
and grove layers widened by the layer's drift during one glint, 32 and 40 px, tested at the patch's on-screen place). No crown patch
starts within 16 px of the placed box of a lever, a lever-driven wall, an escalator, the checkpoint, a pickup or a monster (a
route's bounds). None starts off screen.

**Time.** The gust runs on the world's clock: it stops in the pause menu, the healer scene and a room change, slows with the death
slow motion, and starts again from the beginning on every room entry, death and retry.

**Where.** Maps with the map property `wind` (the forest maps), except in a cave side room (below). The effect shakes no leaves loose. Wind has no sound.

### Den burrows ([#995](https://github.com/jlogicgames/edgard_in_kimeria/issues/995), the author's decision of 2026-12-18)

The two wolf dens, `forest-teeth-den` and `forest-midges-den`, are a burrow, not a stone cave: packed earth, the `SideRoom` property `burrow` (read by `cave_rooms.burrows`). Every D209 rule holds (solid ceiling 48 px with the shaft open, no sky, moon, forest layer, foreground, tree, crown or wind glint, floor decor 8 px clear of what is read); only the look differs, and building the burrows changed no other cave by one pixel.

- **Earth.** Walls, ceiling and floor are dark packed earth in the forest ground's palette family, warm and dark: tiles 141 to 158 of the terrain sheet (`terrain.grid`, `den-*`), the sheet's eighth row; the scenery from `art/parallax/forest/den.grid` (tileset `forest/den`), placed by `tools/cave_rooms.py` with the `BURROW` look, each den with its own typed pieces. Since [D312](DECISIONS.md#d312-every-cave-has-a-back-wall-of-its-own-997-2026-12-22-amends-d209-details-d306) each den's wall has its own grid over it: `den-teeth.grid`, a cool grey-brown with old bones and ribcages set in the earth, strewn in place of most of the roots; `den-midges.grid`, red clay with curtains of roots hanging from the roof, claw scratches strewn over the wall.
- **Roots and clay.** Roots push through the walls and hang from the ceiling (more than the caves' horns, within the reach rule of 12 px over the apex), clay lumps and small stones, claw scratches low on the walls, far roots behind, hanging from room tile row 2 as the caves' far stalactites do. Where the roof is a lintel, its open ends slant and it slants beside a root too, as in a stone cave ("Cave side rooms", "Roof behind"). Roots frame the shaft; it shows no sky. The shipped `forest-den` sheet did not match `den.grid` for the far root falls until it was rebuilt on 2026-12-22, so they look different from the builds before that. No rock mass stands in the shaft's columns: with no ceiling over it, a buttress there would end in a flat cut. Packed earth has no upright side: below the ceiling a column goes at most one row deeper than the one beside it, and the burrow's `mass-under-left`, `-right` and `-both` draw each step as a slant, so a buttress or a roof drop is a wedge; no root hangs under a slant.
- **Floor.** Trodden earth with bones and a skull (`floor-decor`, `BURROW_PATTERN` in `tools/floor_decor.py`) on the lowest floor only, never on the landing ledge; gnawed heaps of bones in the far corners (the back plane). Bones sit in the decor tier (outline at most 0.20, body 0.08 to 0.20, `validateContrast`), so they are dim, not white.
- **The lip (D296).** Open tops wear an earthen lip with a root fringe (`den-lip-a`, `den-lip-b`, gids 141 and 142), not the stone lip and not grass (no sky).
- **Gate.** `GroundPicture` takes the den lip as the cap of a cave whose play layer is drawn with the burrow tiles; a stone cave still needs the stone lip, the open sky the grass (`CollisionVisibilityTest`). Python: `BurrowRoomsTest` in `tools/test_cave_rooms.py`.

### Beaver's lodges (D355)

The Swamp's ordinary side room keeps every rule of "Cave side rooms" below and looks like the inside of a beaver's lodge (`lodge` on its `SideRoom`; `LODGE_KIT` in `tools/parallax_game.py`, the lodge look of `tools/cave_rooms.py`, tiles `lodge-*` in `art/terrain/swamp/terrain.grid`).

- **Every lodge:** walls and roof of sticks laid across one another and packed with clay, gnawed ends pale; warm brown against the Swamp's green, darker than the hero. What holds is clay with sticks and a cobble here and there, under a smooth pale lip; no moss, no grass. **Clay holds, bare wood gives way** (D350).
- **A rotten bough** grows straight down out of the woven roof, its split pale at the root (the author's choice of three sketches, 2027-01-01).
- **The water's things** (plug, jet, marks, bubbles) belong to the active tier and are drawn by `RisingWater`, not by the wall: a round hole with a rim of clay and cobbles, stopped with log ends, dripping.
- **From outside** a lodge is a heap of sticks on a bank with a shelf of pale clay (`decor-lodge-heap`), the red portal on it.
- **Of `swamp-fern-lodge` alone** (D352): gnawed log butts seen end on, in leaning fans on a warm brown wall (`art/parallax/swamp/lodge.grid`), and the nest of pale shavings.

### The tablet piece ([#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308)

A world sprite of 16 x 16 px, one frame, hand-typed in `art/objects/tablet-piece.grid` and exported by `export_tablet_piece()` in `tools/export_object_sprites.py` to `assets/images/objects/tablet-piece.png` (exact export, binary alpha). A slab of **pale grey stone** with a jagged broken edge on the left and below and **three amber rune strokes** on its face. It is the one pale, cut thing on the boss room's floor, so it reads at once (D71). Lit from the moon, up and to the right: the moon-pale rim is typed on the top edges only (D176), the right side is lit, the shade is low and left in blue-grey; no near-black contour. It rests on the floor row (its lowest painted row is 15, `TabletPiece` draws it from floor - 16 to the floor) and fades in over 0.6 s. It exists only in the boss's victory scene ([BOSS.md](BOSS.md)); it has no HUD icon and no flight (D132). Original art (D21). **Accepted by the author unplayed (2026-12-18, [#994](https://github.com/jlogicgames/edgard_in_kimeria/issues/994), D308):** he will not play it and accepts the piece as built; nobody has seen it in the running game. **Update (2026-12-22):** the author saw the scene on 2026-12-19; its wave was made greater and the hero now stops before it ([#1167](https://github.com/jlogicgames/edgard_in_kimeria/issues/1167), [BOSS.md](BOSS.md)); the author accepted that version unwatched (2026-12-22). Later that day he saw its wave on a macOS desktop and accepted it ([PLAYTEST_11.md](PLAYTEST_11.md)); the web and phone checks stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368); the author listened to its sound and likes it (2026-12-23).

### Cave side rooms ([#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873), playtest 5 F6, the author's decision of 2026-12-06)

**Wolf dens are burrows (D306).** `forest-teeth-den` and `forest-midges-den` keep every rule of this section and look like a burrow of packed earth, not a stone cave: see "Den burrows" above.

**The rule.** Every side room (D205: `forest-copse-den`, `forest-fork-den`, `forest-1-guard-cave`, and any later one) is a **cave**: no foliage, and thick,
dense rock on all four sides, as in the boss chamber. A cave is a different place from the forest rooms around it, so the rules that
exist to dress a forest (the foreground of D108 and D153, the crown of D162, the wind's glints of D163, the sky, moon and forest layers
of D108) do not apply to it, each for a reason argued below; the rules about the hero and the crowd (D71, D76, D167, D205) apply in
full.

**Redrawn on 2026-12-07 on the author's remarks** (the author accepted the result the same day, with the flat 3-tile ceiling in both
dens; a few more small stones and cracks were added after that word): the back wall had square steps between
three value tiers and the same boulders at the top as at the bottom, "which does not happen in nature"; a gradient is allowed, as in
the forest. After the gradient the room read as empty: more mushrooms on the floor, and more on the wall (cracks large and small,
protruding stones large and small). Still too empty, and a flowstone pattern was cut straight at its top: far more small vertical
cracks, far more small and medium stones, as full as a forest room. Then, the same day: the whole ceiling lower by 3 tiles, "so
that it is narrow and the stones more dangerous"; the ceiling as wide as the floor, the walls butting into it and never crossing
it, as they butt into the floor; and about three times more medium stones and cracks on the wall.

**A pit and a running platform ([#960](https://github.com/jlogicgames/edgard_in_kimeria/issues/960), 2026-12-11).** `forest-1-guard-cave` is the first cave with a gap in its floor: the pit is the
bare dark of the rock under it, no mound or floor decor stands over it, and the stone lip ends square at its sides. The hanging rock reads the platform's whole travel, so
a jump from anywhere along it clears the rock (`tools/cave_rooms.py`, `platform_travel`). A bat killed over the pit can lie
on the platform, so the contrast gate measures its body there too (`tools/check_contrast.py`, `platform_travel`). Built frame of that time: [guard cave](references/soft-caves/built-guard-cave.png).

**A tall cave ([#981](https://github.com/jlogicgames/edgard_in_kimeria/issues/981), D309, 2026-12-18).** `forest-burrow-cave` is 544 px high (34 rows) and entered at its top. Every rule above holds over the whole height:
the walls' face features and the back wall's gradient (stretched over the added rows, `tools/cave_rooms.py`, `extra_rows`) reach the top ledge, the ceiling may be two stacked solid blocks
(a step 80 px thick, y 48 to 128, `ceiling_profile`; the rock hangs from the step as from the ceiling), the floor lip and the floor decor lie on the floor at y 480 (`tools/floor_decor.py` skips the
one-screen limits for a tall cave), and a cave of one screen is laid byte for byte as before. The contrast gate reads a tall cave's top row as seen (`seen_top`, as
`FallingTrapLayout.seenTop`), since the camera follows the hero up and down. Rooms of the forest are untouched.

**Status.** The author approved this card as written on 2026-12-06 (drawn thick walls with no collision change, the bare-stone floor
lip, no light in the roof, the platforms as built), and both dens are built to it under #873. On 2026-12-07 the author replaced
the first of these: the ceiling is now solid and 48 px thick (below). The same day, after the approval, the
author added two things, built too: the whole floor is bare stone, so that traps read against it, and each den has falling stones
(four to five, many more since D300; the two far ones of each den lead since 2026-12-07, so they can catch a running hero; the rows below, [TRAPS.md](TRAPS.md#falling-stone-fallingstone) and [ROOM_CARDS.md](ROOM_CARDS.md)). The frames are composed by
`tools/parallax_mock.py`'s renderer from the maps as shipped then (sprites at the gate's own placements), not captured from the running game, and not redrawn for later changes to the caves:
[copse den](references/caves/copse-den-cave.png) (before: [copse-den-before.png](references/caves/copse-den-before.png)),
[fork den](references/caves/fork-den-cave.png) (before: [fork-den-before.png](references/caves/fork-den-before.png)). The sketches
the author judged: [copse](references/caves/copse-den-cave-sample.png), [fork](references/caves/fork-den-cave-sample.png),
[the two floor lips](references/caves/floor-lip-options.png). The author played the merged build, with the solid ceiling and the redrawn wall, on 2026-12-07 and reported it OK (platform not stated;
[#873](https://github.com/jlogicgames/edgard_in_kimeria/issues/873)). A web capture of 2026-12-06 showed the art and the ceiling as they were before, and was removed as stale. The stones' sound has not been heard in a den.

| Part | Look | Why it is drawn this way |
|---|---|---|
| Back wall | no sky, no stars, no moon, no clouds, no far, grove or mid layer: one wall of dark rock as a smooth gradient, `262d4a` at the top, `1e243c` to `1b2136` between y 128 and 208, `090c15` at the floor, one tile per room row, no step and no shelf (`cave`; these values are the shared rock of the guard cave, every other cave retints them, D312) | D108's value structure kept: near black at the floor, lighter going up. The floor is dark for the floor decor's body (the decor tier) and the middle light for the bat's dark ink (the active tier): both are measured below |
| Wall features | translucent over the gradient, so they take its value. On the wall (`cave-face`): per den about 20 medium stones and 20 medium cracks and seams, two large stones, and between them about 85 small cracks and stones; the large and some medium ones are typed in place per room, the others placed by the installer's cell hash (never the same medium piece within 9 columns and 5 rows, nor the same small one within 4 tiles; no medium stone where a flier's body passes, its pale face would take the flier's edge away). Over the whole wall a fine grain (`cave-grain`). Behind them (`cave-far`): a ragged column from roof to floor, long and short stalactites that start behind the ceiling, at room tile row 2, so no strip of wall shows over them (2026-12-22), and far stalagmites that fade into the dark | the author, 2026-12-07: as full as a forest room, nothing that starts or ends in a straight cut, far more small cracks and stones, then thirty times the fine marks, then three times the medium stones and cracks |
| Ceiling | **solid** rock 48 px (3 tiles) thick over the whole width of the room, as the floor is: a dark top course, two courses of the floor's bare stone, and a broken underside with a thin rock rim that ends 10 to 15 px down its last tile (`ceil-a..d`). The two end walls start under it, each with a head (`cave-head-r`, `cave-head-l`: its foot turned over), so a wall butts into the ceiling and never crosses it | the author, 2026-12-07: narrow, and the stones closer. The floor's material says "this stops you"; the underside is not a straight line |
| Roof behind | a mass of darker rock `1a1928` hanging from the ceiling's underside to a lower edge of horns (stalactites, 16 or 32 px wide, 11 to 39 px long) with a thin wet lit edge `3c4570`, in the back plane, not solid. Where the reach rule leaves it only 11 px (`lintel`, over a high ledge), a run of it ends in a slant on each open side, and beside a horn or a root, never in a square edge, and it joins the ceiling over it and the mass beside it with no gap (2026-12-22) | the far side of the same ceiling. It hangs as low as the hero and the crowd allow (the reach rule below) |
| Sides | the 16 px wall columns are the game's rock edge as built (D114, `rock-l-*` and `rock-r-*`, lit rim on the moon side), from the ceiling to the floor; behind them the roof's mass runs down each side as a back-plane buttress, 78 px thick under the ceiling and thinning to nothing by y 198 (on the fork den's right the reach rule cuts it just under the ceiling: its last platform stands 32 px off the wall), its inner face rimmed `333a5a` where it looks toward the light | thick walls without a thicker wall collision (next paragraph) |
| Floor | the 64 px band of D144 in **bare stone**, no soil: the rock fill's drawing without its moss specks, one step lighter in the side walls' rock tones (`463e37`, `3c3731`, `39332e`, `312c28`), the room's bottom row and the bleed under it a step darker (the author's addition, 2026-12-06). The geometry is the same | the author: traps read against stone. It is also the thickest side, and now of one material with the walls |
| Floor lip | a lit lip of bare stone, `e2decf` over `cfcabd`, `a39d90`, `6e675c`, `3a342d`, the same height as the straw lip and as light (OKLab L 0.90 on the top two rows over 0.84 on the next two, against the straw cue's 0.86), no blades and no hanging moss | the straw, blades and moss are grass: foliage the author excludes, and a grass lip under a stone roof reads wrong. The lip is the terrain's lit cue (D76, the outline of the terrain tier), so it keeps its value and only changes its material. With it go the mossed wall feet, the two rock faces with a moss speck and the mossed inner corners (`bare_cave` in `tools/parallax_game.py`). The lip has no end pieces: at a pit and on a raised block it ends square over the stone |
| Every other top | the same: each solid top (ledge, step, hill, pillar, the floor of a hollow) wears the lip, and every block is the floor's stone with square sides, no soil. An end wall is rock above and below a ledge that meets it. There is no exception ([D296](DECISIONS.md#d296-one-bare-stone-in-every-cave-of-the-forest-2026-12-17), [D299](DECISIONS.md#d299-ninth-playtest-what-was-drawn-heard-and-left-over-1098-to-1101-2026-12-17)) | the pale edge says where the hero can stand, as the grass does outside; the silk is as pale as the lip and is the warning of the drop (D71), so no ledge is drawn behind it |
| Depth | back-plane stalagmite mounds standing on the floor, 25 to 80 px tall, darker than the wall behind them, with a thin lit right edge (light from up and right, D117); behind them the far column and stalactites of `cave-far` | planes without a layer's parallax: the rooms are one screen wide, the camera never moves sideways in them |
| Light | none drawn. Sprites keep their rim lit from up and right (D168, D176: a sprite convention of the world's light, not a visible moon) | a drawn light shaft would put a bright shape behind the crowd, against D76. The author's choice, 2026-12-06 |
| Decor | the floor decor of D177, thick with mushrooms (`CAVE_PATTERN` in `tools/floor_decor.py`: 12 mushrooms in the copse den, 9 in the fork den, a low twig now and then). In a cave a piece keeps 8 px (16 in the forest) from traps, pickups and portals, and nothing from the walls, the start mark or the monsters' spawn spots | the author, 2026-12-07: the bare floor read as empty. The pieces are drawn behind every object and trap, in the decor tier, so none covers anything; `validateContrast` measures every one |
| Falling stones | the forest's own trap as it is (D45, D194: `trap-stone-lip`, its grit, the ground shadow), hung from the underside of the solid ceiling (y 48), where the lip is drawn against the dark rock behind: thirty over the copse den's two screens, twenty in the fork den's two screens (four until D300; the author's addition, 2026-12-06), the two far ones of each den with a trigger 136 px ahead of the column (the author, 2026-12-07, [TRAPS.md](TRAPS.md#falling-stone-fallingstone)). No new art | the lip's outline measures 0.49 to 0.53 there (the active tier's floor is 0.28), so the rock behind it does not hide it (D71) |
| Gone | the tree (trunk and crown), the foreground and near-foreground groups, the wind's glints, the giant leaves | the argument is in the table below |

**What is solid, and what only looks thick: the numbers.** The dens are 640 px wide and the camera is 640 px wide, so the view
is exactly the room: the camera never scrolls sideways and there is no room outside the walls to grow them into. The walls are the
16 px columns at x 0 to 16 and 624 to 640 of the room; the hero starts 32 px (copse) or 40 px (fork) from the left wall, the
`ReturnPortal` of #872 stands flush in the left wall's face (copse x 16 to 24, fork x 16 to 32, y 256 to 304) and the exit stands
against the right wall (copse) or 8 px off it (fork). A wall thick enough to read as thick would take the portal, the start and the
first 48 px of the floor, so the walls stay 16 px and their thickness is drawn in the back plane (the author, 2026-12-06). The
ceiling is different since 2026-12-07 (the author): one `Collisions` block per den named `cave-ceiling`, x 0 to 640, y 0 to 48, and
the two `Wall`s from y 48 to the floor (y 304). The open room is 256 px high; over the fork den's high ledge (top y 128) it is 80
px, so a jump there meets the rock, and every passage is still at least 48 px (D167). Floor, platforms, monsters and roots are
where they were; the falling stones start under the ceiling. Everything that reads a route or a timing was re-measured, not
re-tuned.

**The reach rule (what keeps the rock off the play).** The rock is placed by a rule, never by eye: its lowest edge at an x stays at
least 12 px above the highest point the hero's head reaches there (the body is 28 px tall, D166, and the jump rises 76.97 px, `JumpFrameRateTest`: from a platform whose top is
y the head's apex is y - 28 - 77), the highest reach over the platform's span grown by 28 px each side, and at least 24 px above the top of any flier's patrol at that
x. The rock then slopes away from such a spot at 1.1 px per px, so a high ledge sits in a dome, never a notch. No collision is added: no thrown
stone, fireball or monster meets the back-plane rock, because none comes within 12 px of it. The rule never lifts the rock above
the solid ceiling's underside (y 48): where the hero's head is stopped by the ceiling, the rock behind may reach as far.

| Den | Reach that binds the rock (room px) | Roof as built |
|---|---|---|
| `forest-copse-den` | the two platforms (top y 240, head apex y 135, rock at most y 123); the bats' routes start at y 160 (at most y 136) | the ceiling to y 48, then 2 to 3 tiles of mass with horns under it, no lower than 104 px under the ceiling |
| `forest-fork-den` | the high ledge P4 (x 432 to 496: the ceiling itself binds, y 48); the three spider platforms (top y 192, at most y 75); the bat at y 134 (at most y 110) | the same, stopping at the ceiling over the ledge |

The buttresses run down to y 198 and are cut by the same rule, not by the roof's 104 px (on the fork den's right, just under
the ceiling).
`tools/test_cave_rooms.py` reads the shipped map and fails a roof, side or horn pixel below the rule's limit, and a wall that
crosses the ceiling.

The caves of all four forest levels are under these checks ([#1097](https://github.com/jlogicgames/edgard_in_kimeria/issues/1097)):
no typed feature lies on another, on the wall or in the far plane. Where the reach rule leaves no room under the ceiling at all beside
a wall (`forest-pale-cave`, a bat flush against the right wall), the back-plane rock has no tile over that wall column below the ceiling;
the wall and its `cave-head` tile stay. A partition inside a maze cave is a wall too: the
ceiling over it is plain stone, without the broken underside. A cave's walk floor, which the mounds stand on, is the widest top of the
solids that reach the room's bottom, so the bottom of a pit is not taken for the floor (`forest-logs-den`).
A block off the 16 px columns is drawn by a `play-*` layer beside them, so its `Background` cell stays empty; what that layer draws is
bare stone too.

**Exemptions, each argued on what the excluded content carries.** None is for convenience: each names what the rule
protected and why a cave has no such thing, and each has a gate that fails the other way (a cave with a leaf, or a forest room without
its own dressing).

| Rule | What it carries | Why a cave is a different category | Gate |
|---|---|---|---|
| D108, D153: every forest room has a foreground (`foreground-<room>`, `foreground-near-<room>`) | Leaf, fern, vine and giant-leaf pieces at factors 1.6 and 2.2 that frame the room and give it depth as the camera moves, and the rule B and cover-time checks that keep them off the play | Every piece in the dens is foliage (near ferns, vine curtain, clumps, giant leaves). In a one-screen room the camera moves 8 px at most, so a piece at 1.6 shifts at most 13 px: the depth the foreground carried is not there to lose. The cave's own near plane is its rock frame. Rule B and cover time guard the hero against those pieces: with none, nothing can cover him or a trap | `tools/test_parallax_game.py`: every forest room has a foreground **unless its `SideRoom` carries `cave`**, and a cave room has none (so the exemption cannot be taken by a room that is not a cave); `validateParallax` finds no group to check |
| D162: a tree with a big crown on every forest screen, or an accepted gap on the card | The forest's identity at the hero's level (one tree per 500 to 650 px), the shape of the room's top, its dark framing | A crown is foliage, and a trunk is a tree: a cave has neither, and its roof is the framing now. The accepted gap is the category, not a spot that failed a contrast measure | `DecorTest` pins every crown that ships (hung at y 0 over a trunk of its room) and their number: the two dens' trunk and crown objects are removed, so forest-2's count goes from 18 to 16; the tree table above loses the two den rows |
| D163: wind glints on leaf pixels (and `WindRoomsTest`'s floors per camera) | A gust of light through the leaves: glints cover only `leaves` boxes of the crown, `mid` and `grove` grids | A cave has no leaf pixel: the model has nothing to light. `WindRoomsTest` walks the rooms in play order, and side rooms are not in it (D205), so the test neither covers the dens nor needs an exception; what changes is the engine: a room with `cave` starts no glints and draws none | `CaveSideRoomTest`: a cave starts no gust and lights no glint, the room outside still does; `validateWindSpots` unchanged (the forest grids do not change) |
| D108, D120: sky, stars, moon, clouds, the far, grove and mid layers, depth colours by layer | The night forest's mood, the moon as the fixed light (the moon is fixed on screen and objects were placed against it), the aerial perspective by layer | There is no sky in a cave. The moon's role as a contrast hazard goes with it (the flying beetle's patrol limit in the fork den, x 12408 on the map, was set by the contrast gate against the backdrop there; it is **not** loosened: the route and the pins stay as measured). The wall is one plane in the background tier | `validateContrast` over the cave's layer (below) |
| D76: three contrast tiers | Readability: the active tier is outline at least 0.28 against what is behind it | **Not exempt**: the tiers hold unchanged, only the backdrop changes. Measured below | `validateContrast` |
| D167: passages at least 48 px | No walkable passage narrows | **Not exempt**: the ceiling leaves 256 px over the floor and 80 px over the high ledge | `check_tiled_links.py` (`check_passages`) |

**Contrast as built** (`tools/check_contrast.py`, `validateContrast`, 2026-12-07, with the redrawn wall, the stone floor and the
falling stones; no limit changed). Lowest outline per den and sprite, active limit 0.28; the bats and flying beetles over their
routes and dive ends, with the pale pixels of [D211](DECISIONS.md#d211-flying-monsters-are-measured-over-their-whole-route-2026-12-07-amends-d176).
Copse den: bat 0.317, beetle 0.357, falling-stone lip 0.531, fireball charge 0.541, flying beetle 0.302, platform 0.516, spider
0.343, stone 0.644, thorn root 0.597. Fork den: bat 0.329, beetle 0.366, falling-stone lip 0.486, mushroom 0.427, flying beetle
0.327, platform 0.480, spider 0.327, stone 0.644, thorn root 0.597. Floor decor in the dens: outline at most 0.188 (limit 0.20),
body 0.118 to 0.164 (limit 0.08 to 0.20). A change to the wall's values or to where a stone or a far silhouette lies is measured.
The per-den figures above were taken on the shared wall the two dens then had; since D312 each draws its own and they were not
measured again per den. `validateContrast` on the new walls (2026-12-22) passes with no limit changed; it prints one figure per
sprite over every map, not per cave.

**How it is built.**
- Art: `art/parallax/forest/cave.grid` (the back wall, the roof and side masses, horns and mounds) and fourteen pieces in
  `art/terrain/forest/terrain.grid` (two lips, two bare rock feet, three floor bodies of stone and the darker one under them, four
  ceiling undersides and two wall heads).
  **How `cave.grid` was made** (2026-12-07; the grids of the other walls, [D312](DECISIONS.md#d312-every-cave-has-a-back-wall-of-its-own-997-2026-12-22-amends-d209-details-d306), were not all made this way, see there): the coding agent typed every colour and pixel row by hand, as runs; no script and no
  image model made or computed any of it (D21, no exception, D212). The grid reader only copies: `| 3a 2b` is the run shorthand of
  one typed row (`tools/parallax_sprites.py`). The grid is the source; hand-drawn or imagegen art would replace it and nothing else.
- Placement: `tools/cave_rooms.py` (it copies tile ids, never pixels) lays five scenery layers into the cave's own map, `cave` (the wall), `cave-grain` (the fine grain), `cave-far` (the far silhouettes),
  `cave-face` (the features on the wall) and `cave-rock`, over the room's columns, by the reach rule above from the room's own
  platforms and fliers; the roof's thickness, horns, mounds, silhouettes and the large and some medium features are typed there per room, the other medium and the small ones placed by the installer's cell hash. `tools/parallax_game.py` calls it, so a reinstall gives the same map. A new
  cave room without its typed entry fails the installer. The same installer swaps the cave rooms' soil for stone from the floor
  row down (`stone_floor`), and lays the ceiling's tiles over the `cave-ceiling` block (`lay_ceiling`).
- Every cave wall sheet has flat translucent light and shade over a gradient, so it is listed with the soft sheets of
  `tools/sprite_layouts.py` (`PARALLAX_SOFT_SHEETS`): its pixels are crisp, but not a palette on a transparent ground.
- The mark: the room's `SideRoom` object carries the property `cave` (bool). The installer writes no foreground for it, `Level`
  starts no wind in it, and `ParallaxRenderer` draws the cave's own rock layers and none of the world's distant layers (`forest/backdrop.tmx`).
- **Every cave has its own wall** ([#997](https://github.com/jlogicgames/edgard_in_kimeria/issues/997), D312): `cave.grid` is the guard cave's and the base of the
  rest. A `cave-<id>.grid` (a den: `den-<id>.grid` over `den.grid`) starts with `base forest/<name>`, retypes the colours it tints and
  types its own motif pieces; `flip <name> <of>` copies a piece upside down. `tools/cave_rooms.py` names each room's wall (`WALLS`,
  `DEN_WALLS`). A motif that grows out of the cave is placed by `ANCHORS`: it hangs from the roof, stands on the floor, runs from one
  to the other (a column) or crosses the whole wall (the scar's cleft); the others are strewn with the cracks. A new cave needs its own
  wall: `tools/test_cave_rooms.py` fails two caves with one tileset or one set of back-wall colours. What each cave shows is its card's
  `Background` row.
- A cave is a side room: `cave` on any other room marker fails `check_tiled_links.py` and `RoomLayout`, so the main route stays a
  forest. Every side room of the forest is a cave (`CaveSideRoomTest`).
- The map's fireflies (a map-wide property) are not touched: this card does not decide whether they belong in a cave.

### 4. Value check (OKLab L, `tools/check_contrast.py` formula; throwaway script, not in the repo)

Measured on `preview-320.png` (fourth pass): ground band behind the hero 0.04, a mid trunk 0.08, the mist at y 230 0.19 (median) and
0.215 in its lighter wisps (the column below uses the wisps), the sky top 0.285.

| Colour (L) | vs ground 0.04 | vs mid trunk 0.08 | vs mist 0.215 | vs sky top 0.285 |
|---|---|---|---|---|
| Walk cue `e1cfa5` (0.859), hero rim `c4cfe8` (0.854) | 0.819, 0.814 | 0.779, 0.774 | 0.644, 0.639 | 0.574, 0.569 |
| Terrain body `4a3424` (0.346) | 0.306 | 0.266 | 0.131 | 0.061 |
| Hero skin `e6a86c` / `c27a45` | 0.737 / 0.605 | 0.697 / 0.565 | 0.562 / 0.430 | 0.492 / 0.360 |
| Hero ink `0b0814`, hair `241a26`, breeches `2f4a8a` | 0.106, 0.195, 0.383 | 0.066, 0.155, 0.343 | 0.069, 0.020, 0.208 | 0.139, 0.050, 0.138 |
| Danger body `86101f` (0.400) / eyes `ff6b57` (0.708) | 0.360 / 0.668 | 0.320 / 0.628 | 0.185 / 0.493 | 0.115 / 0.423 |

In the play band (ground and trunk feet) every bright part clears the D76 floor of 0.28 by far, and the terrain body (0.306 and 0.266 over the
ground and a trunk), the breeches and the enemy body separate by value too; the lit lip carries the terrain's outline. The ink and the hair sink into the dark, so **every active outline comes from the rim, the cue,
the glow or a bright body**, as D92 already requires at night. The night sky helps high play: against the mist wisps every listed colour but
the ink, the hair, the enemy body (0.185, fourth pass: the mist is lighter) and the terrain body (0.131) clears 0.20, and against the sky top only the enemy body, the breeches and the terrain body fall under 0.20.
**D92's rim rule is final (author, 2026-11-26),** except that monsters are lit from above only since
[D176](DECISIONS.md#d176-monsters-take-the-moon-rim-on-top-edges-only-2026-12-01-amends-d92-d101-d117): no further measurement of high play is asked for and `RIM_SHEETS` is unchanged; the
positions listed as not covered below are accepted unmeasured.

What `tools/check_contrast.py` (`validateContrast`) measures over the real layers today (recorded 2026-11-26):

- **Covered:** every sprite placed in `forest-0`, `forest-1` and `forest-2` (`SpawnPoints` and `Collisions`), at the poses the gate derives
  from the placement (a spider's route, a snail's range and its gob lines, the fissure and lance columns, the hive's drop, the deadfall and
  leg-hold parts), over the flat colour, the scenery layers at every steady camera x where it is on screen (4 px apart; clouds at 8 drift
  phases) and the play layer. So a sprite placed high is measured over the sky, moon and cloud layers behind it. Also over the layers:
  monster bodies wherever they can lie, the fairy and her glints on a grid of x and y over every map, and the boss health bar's frame
  (these sweeps step the camera 128 px, the bar 4 px).
- **Not covered:** the hero away from the one `Player` object of each map (no other room, no jump, ledge or ladder height; only the idle
  and carry-idle frames); a beetle, wolf, bat, red mob, yellow mob or routeless spider away from its authored x (their patrol, flight and attack positions);
  the Boss away from its authored throne spot (accepted by the author, 2026-11-26: a one-off sweep of its throne frames along the
  `forest-boss` floor that day, not part of the gate, gave outline 0.461 at worst against the 0.28 limit; jump heights were not swept);
  lifts, falling, carried and thrown objects away from their authored place; frames a `SPRITES` row does not list; the camera top's
  0 to 8 px vertical shift (the steady camera only); the foreground groups, which are not composited (`validateParallax` limits what they
  cover, not how a sprite reads next to them); particles and effects.

### 5. Supersedes

- **D76:** "Background ... static" becomes "no louder than decor, and moving only as the layers allow" (parallax, clouds, ambient lights).
  "Decor ... no idle animation" stays for play-layer decor. The gate composites the layers at several camera offsets; `foreground` gets
  its own row.
- **D92:** `2c3f66` stays as the clear colour, the fallback and the horizon; the sky, far and mid replace it as what sprites are measured
  over. The decor night palettes (mixed 35 % toward `2c3f66`) are re-measured over the darker mid band.
- **D76, moon and clouds:** the Background tier rule "no louder than decor" is superseded for the moon, the cloud edges and the stars: the
  moon (0.985) is the brightest thing in the frame and the cloud edge (0.93) and stars (0.88) are brighter than decor by design.
- **D92 rim:** D92 lights a sprite's up, left and right edges; this card's rim faces the moon (up and right) on clouds and on the foreground.
  D92's rule wins for sprites, and is final (author, 2026-11-26; section 4); monsters take its top side only (D176).
- **D101 bodies and `RemainsFx`:** the chip colours (`SHELL_CHIPS`, `SPIDER_CHIPS`, `SNAIL_CHIPS`, `WOLF_CHIPS`, and the `CHIPS`
  of `Bat`, `RedMob` and `YellowMob`) take the live monsters'
  colours with the bodies ([D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21), [#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571)).
- **#451 (moon and clouds)** is built as the shared moon and cloud layers of this card
  ([D108](DECISIONS.md#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236), PR 508).
- **Falling leaves (#236, re-measured 2026-11-24):** the old `526666`, `5b6f70`, `616764` (L 0.49 to 0.53, hue 165 to 200) read as pale
  grey-teal ghosts over the new layers, lighter than all of them and over the decor ceiling (mean distance 0.22 to 0.33, mid 0.30 to
  0.33). They take D120's near leaf greens `2c3a28`, `2c3d2e`, `2c3724`: 0.090 to 0.172 (see Falling leaves). They stay in front of the
  mid layer, not in the foreground.
- **No scenery ends in a vertical edge ([#607](https://github.com/jlogicgames/edgard_in_kimeria/issues/607), playtest 3, 2026-11-27):**
  the author saw "a bush cut off vertically". Two shapes read so, both on the play layer. The wide tile bush (gids 127 to 129, four
  places in `forest-2`, one in `forest-1`) is gone; a `Decor` bush stands at each place, moved off the false honey fungus (x 1632) and
  beside the bush already there (x 392 and 776 in `forest-2`, mirrored). The back rock ([D112](DECISIONS.md#d112-forest-0-and-forest-2-draw-the-same-world-and-the-play-layer-is-retiled-236))
  stood on straight sides: the mounds are now mounds with sloping sides (the four `back-boulder` corner pieces in `terrain.grid`), and the
  ruin at the entry keeps its dome shoulders (`ruin-cap-l`, `ruin-cap-r`) and slopes down to the floor in two flank tiles
  (`ruin-flank-a` over `ruin-flank-b`, one column out every two rows), with three joint tiles where two slopes meet (`ruin-joint`,
  `ruin-top-a` over `ruin-top-b`). Same palette, no collision changed.
- **Tile scenery props, redrawn (#831, part of #189):** `forest-terrain` and the new layers replace `Tileset.png`, deleted with D112. Its
  props (the bare trees and the floor tuft) were first copied pixel for pixel into the terrain sheet at their old tile ids (`prop-<id>` in
  `terrain.grid`); they were redrawn by hand on 2026-12-05 at the same ids, so no map changed, and the source (MOMONGA's pack) is recorded
  in `THIRD_PARTY_NOTICES.md`. They stay reported, not gated, as tile scenery.
  Their colours are in the depth palette ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21)): the trees in bark `2d2621`, the tuft in moss
  `222c1d / 2c3627 / 38412f`; measured outline 0.134 (dead trees) and 0.103 (the tuft, gid 138, `forest-2`), body 0.157 and 0.147, both inside the decor
  ceilings (outline at most 0.20).
  The bare trees are made of the gids 91, 92, 95, 96, 110 to 113, 115 to 117, 131 to 133, 135 and 136 (`TREE_TILES` in `tools/floor_decor.py`):
  two forked trees 3 tiles wide and 3 tall (91, 92 / 110 to 112 / 131, 132, and 95, 96 / 115 to 117 / 135, 136) and a single twig 2 tiles
  tall (113 over 133). They stand in the boss room (`forest-3`, columns 169 to 180) and, since 2026-12-02, on the floor of the other rooms
  that have a free place: 27 trees in the three forest maps, one or two a room, plain `Background` tiles with their foot on a floor row.
  A tree keeps 32 px from every gameplay object, counting a patrolling monster's whole route, a mover's travel and a ladder's whole drop
  column (the ladder's top to the floor), and 48 px from a room's start, exit and edges; it stands at least one floor column inside the
  ends of its floor, clear of trunks and bushes, with four empty rows over it (no ceiling block, hanging root or hanging decor within
  16 px of it), and two trees of one room are at least 160 px apart, measured edge to edge. A new tree never shares a shape with the tree
  next to it when that one is within 1400 px. The floor decor keeps one empty column from every tree (`floor_decor.py`, `TREE_TILES`). Trees go in before
  `tools/parallax_game.py` runs. Three rooms have no tree because nothing keeps those distances: `forest-2` walls, `forest-2` fissure and
  `forest-1` escalators; `forest-1` traps and `forest-2` entry keep the single twig they had (`forest-1` traps column 76, `forest-2`
  entry column 14), and `forest-2` canopy now holds its twig (column 92) and a forked tree.
  The sheet's village sign (tile ids 29, 30, 49, 50) is removed with its three placements in forest-2
  ([#595](https://github.com/jlogicgames/edgard_in_kimeria/issues/595), 2026-11-25): it came from the first mock images, the game has no
  village, and its lettering could not be read over the depth palette.

### 6. Author answers (2026-11-19)

Recorded here; sections 1 to 5 carry them. Nothing is still open except what the links say.

1. **Recolour to the families.** The beetle and the spider go to the danger family: dark crimson body, glowing `ff6b57` eyes. The lever's
   red knob `e82026` goes to the active family: the walk cue `e1cfa5` on its handle, no red. The recolour is made after the layers exist,
   and the contrast gate measures over them (built). The lever's landed on
   2026-11-20 (the knob in straw, section 1). The beetle, the spider and the snail
   landed on 2026-11-20 (section 1, Danger, and their sections).
2. **Walk-edge cue.** Pale straw `e1cfa5` approved (section 1).
3. **Foreground cover.** Superseded by rule B (answer 8): the waist limit holds only at RoomStart and RoomExit. It never covers a
   floor trap or the other objects listed in section 3. Hanging traps are excluded too (answer 5).
4. **Ambient lights by stage.** Forest and Swamp use fireflies (#472), and the periwinkle distant lights are withdrawn. Steppe and Castle
   use pale spirit lights; their hue is to be chosen with those stages (Steppe [#651](https://github.com/jlogicgames/edgard_in_kimeria/issues/651), Castle [#652](https://github.com/jlogicgames/edgard_in_kimeria/issues/652)).
5. **Second pass (same day).** Beauty first (Hollow Knight, Dead Cells): the palette, alpha, value-band and banding limits are dropped,
   only the readability rules stay. Values inverted: black at the ground, lighter going up. More depth between mid and far (the grove
   layer and mist bands). A much bigger moon, fixed on screen and shared by every world; clouds that read as cumulus, drifting over time
   and shared by every world (the Castle shows both through its windows). The foreground right in front of the camera: large, very dark,
   strongly blurred, factor 1.6, up to the waist in the play band and big below the floor and at the screen edges. Hanging traps are
   excluded from foreground cover like floor traps.
6. **Third pass (same day).** The direction stays, but the sky was far too bright: a real night, deep navy-indigo, a little lighter
   up high and near black at the ground, with sparse small stars; the layers and mist darken with it and the moon stays the brightest
   thing. The moon becomes a big pixel moon: a hard stepped edge, a near-white disc with pale ice-blue maria in flat tones, no smooth
   halo; the clouds take periwinkle bodies with white edges toward the moon. The blurred foreground looked like another game: no
   Gaussian blur; two pixel-consistent variants (A crisp silhouettes with a moonlit rim, B a hand-drawn pixel defocus), larger, for the
   author to pick (section 1, Foreground).
7. **Fourth pass (same day).** The foreground question is answered: **variant B, the pixel defocus**; variant A (crisp) is
   removed. B no longer melts into a dark band: a cool blue-violet body a step lighter than the ground (since answer 9 the neutral
   near-black palette of section 1), a stepped moonlit rim
   toward the moon, and a few big clumps with open ground between them (section 1, Foreground). The mid layer stays clear of the
   moon at every preview camera, and the mist between far, grove and mid is a little more legible, still at night.
8. **Rule B (same day).** The foreground may cover the walk edge and the hero, even fully, on screens and in places without traps;
   never a trap (floor or hanging) or its cue, a hint, an enemy with its patrol, leap or silk range, a pickup or a used mechanism
   part; the hero stays visible above the waist at RoomStart and RoomExit. The foreground turns bold: a few tall, readable shapes
   placed where no excluded rect is near at any camera, plus the low clumps (section 1, Foreground; section 3).
9. **Cover time (same day).** The tall near pieces hid the hero fully and for too long. Sprite sizes stay; the foreground is redrawn
   open (lace) instead, and the hero is never (near) fully hidden where he stands, nor for more than 0.5 s of walking (section 3,
   Cover time). Every
   foreground piece moves to one neutral near-black palette with a solid moon rim; the trunk's top is rounded and its leaves broad
   and rounded, with no hooks or spikes. The factor stays 1.6 (measured in section 3).
10. **Look review (same day).** Below the floor the foreground's stems simply continue straight down, the same stems and blades,
    darkening to near black: no roots and no clods ("you never see roots through earth"). No layer edge is accepted: the look check
    is replaced by the bleed check (section 3). The exclusions and the waist rule hold at the steady camera, and the factor stays 1.6.
11. **Near foreground (2026-11-20, reviews 2026-11-21).** The foreground must read as right in front of the camera: big, dark shapes
    (Hollow Knight, Dead Cells), not small bushes; it may cover the hero's lower body, never a trap, its cue, a hint, a monster, a pickup
    or a lever. Big shapes need drawn soft edges and a cool rim or inner value steps, or they read as flat black slabs or holes, as
    `trunk-near` and `rise-trunk` did. The pieces are drawn by hand: no generated shapes, no noise, no filter (a first set made by a
    script with a Gaussian blur was rejected); no lens-shaped copies of one hard-edged leaf (they read as eggs, boulders and, under a
    falling-stone hint, stones); nothing spiky over the floor (a hazard read) and nothing wholly under the floor line (answer 10). Built
    as the three `near-*` pieces of D113 (section 2, Foreground).
12. **Giant leaves (2026-11-25, [#597](https://github.com/jlogicgames/edgard_in_kimeria/issues/597)).** The big leaves are approved,
    "but should be blurred like not in focus, because a player is in focus"; a first sketch with only leaves was boring: the stems
    and the earlier pieces stay. Final: soft blur on the big leaves only, the rest stays as it was ([D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25)). This amended the
    third pass's "no Gaussian blur" for these pieces. **Withdrawn 2026-12-14 (#970):** player 5 of playtest 8 asked for the blur to go; the author chose sharp leaves on frames of `forest-1-mob`, and "no Gaussian blur" holds again.
13. **HUD (2026-11-25, [#597](https://github.com/jlogicgames/edgard_in_kimeria/issues/597)).** "HUD must be on the foreground and cover all the elements, so no layer should cover HUD, so there
    should be no need to move anything below it." The game already draws the HUD after the world, so this drops the issue's
    "clear of the HUD" aim ([D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25)).
14. **Faster leaves, more below (2026-11-25).** "Just add more of the bottom pieces that were there before, then they will be
    visible. Is the parallax of the blurred leaves the fastest, or the same as the other unblurred ones? If it's the same, that's
    strange." The leaves take their own faster layer and every room more low pieces ([D143](DECISIONS.md#d143-giant-out-of-focus-leaves-frame-the-forest-rooms-597-2026-11-25)).
15. **More leaves, some up to the floor (2026-11-25).** Translated from the author: "there are blurred leaves, but somehow very
    few; let them now and then reach floor level, and the other layer of leaves and ferns may also rarely rise to floor level: more
    variety, but traps must not be covered."

### The hanging root ([#727](https://github.com/jlogicgames/edgard_in_kimeria/issues/727), the author's choice, 2026-12-01)

A solid column that hangs from the room top over open air is drawn as a **twisted root**, never as a plain column: the plain one
(`forest-1-lever`, `forest-1-climb`) read as a trunk floating over the floor. It splits into three upper roots that leave by the
top of the screen (they carry on into `play-above`), its body twists with the dark furrows running diagonally, a few knots and
rootlets grow beside it, and it ends in a frayed tip. The body is exactly the collision's 16 px and ends at its foot; the knots
and rootlets lie in the empty cells beside it and are not solid. Terrain colours only, lit on the right, the moon's side.

In the map it is a collision block named `Hanging Root`, one tile wide, from the room top (or from the foot of a soil overhang, see below), an even number of tiles high;
`tools/parallax_game.py` lays its tiles (`terrain.grid`, `Hanging root`) into the `Background` layer. Never lay them by hand.

A root that hangs from the top edge of the screen over open sky reads as a log floating in the air: with nothing to see above it, nothing
holds it ([#1009](https://github.com/jlogicgames/edgard_in_kimeria/issues/1009), the author's screenshot of `forest-1-climb`, 2026-12-13). In
`forest-1-climb` the root therefore hangs from a **soil overhang**, a solid `Overhang` block at the room top, 3 tiles wide and 2 high (a plain
collision block, no registry row), whose soil goes on over the top edge in `play-above` like a wall's. The root's crown (`ROOT_CROWN`) starts at the
overhang's underside, so its three upper roots enter the soil, and the root's object starts at the overhang's foot (`y` 32, an even number of rows
below it); `hanging_roots` reads the root's `y`, `lay_overhangs` lays the soil above. The author accepted this look without playing the room (2026-12-18: "I will not play it, it is OK for me"), and the
roots of `forest-1-escalators` and `forest-1-lever` stay as they are, hanging from the room top: the same verdict leaves them unchanged ([#1009](https://github.com/jlogicgames/edgard_in_kimeria/issues/1009)).

## The look of the Swamp ([#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781), accepted as a sketch, 2026-12-30)

The author accepted a one-screen animated sketch: the palette on 2026-12-29, the drizzle and the trees on 2026-12-30. The sketch was drawn by a throwaway script and none of it goes into
the game. Every layer was authored anew (D21; PRs 1260 to 1263) and is assembled in `assets/tiles/swamp/backdrop.tmx`, with hills and dead stands added ("As built", below; [#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781)). Contents of the level: [SWAMP_1.md](SWAMP_1.md).

**Mood.** Bottle green under a dim mist, far from the Forest's blue night: a lighter gap in the middle, dark frames at the sides, wooded hills and many thin dead trunks in the haze, the wood mirrored in black water with
duckweed on it, nearly black earth with a green edge. The sky has far more clouds than the Forest's: the shared clouds and moon in this palette. No warm lanterns: fire has a meaning in the game.
Rejected: an olive grey palette (background and earth run together) and black water with turquoise mist (too near the Forest, and the aqua of the magic could be lost in it).

**Palette** (OKLab lightness, chroma, hue in degrees; a layer runs from its dark to its light lightness). Depth follows D120's order: the farther, the lighter. From the sky down to the middle wood the values are those of the grids as built, 2026-12-31 (before a layer's opacity in the map), with the sketch's in brackets where they differ.

| Part | Lightness | Chroma | Hue |
| --- | --- | --- | --- |
| Sky, from the top: y 0 / 90 / 170 / 235 | 0.213 / 0.290 / 0.348 / 0.337 (sketch: 0.25 / 0.32 / 0.36 / 0.38) | 0.027 / 0.037 / 0.046 / 0.046 | 170 / 160 / 152 / 151 |
| Sky behind the water: y 262 / 300 / 367 | 0.235 / 0.109 / 0.061 (sketch: 0.28 / 0.12 / 0.07) | 0.027 / 0.021 / 0.010 | 162 / 175 / 195 |
| Clouds | 0.17 to 0.37 (sketch: 0.22 to 0.52) | 0.022 | 165 |
| Moon, drawn at 0.84 alpha over the clouds | 0.58, its marks down to 0.49 (sketch: 0.58; until 2027-01-01: 0.374 to 0.351, lost in the sky) | 0.045 | 142 |
| Fog, in five strengths of alpha ([below](#the-fog-of-the-swamp-d353)): the two nearer banks / the farthest | 0.338 / 0.342 (sketch: 0.41) | 0.042 | 155 |
| Wooded hills, behind every trunk | 0.263, one flat colour (not in the sketch) | 0.037 | 156 |
| Haze, the farthest trunks | 0.232 to 0.258 (sketch: 0.295 to 0.33) | 0.032 | 158 |
| Dead stands | 0.196 to 0.230 (not in the sketch) | 0.028 | 160 |
| Far wood | 0.180 to 0.214 (sketch: 0.225 to 0.27) | 0.025 | 162 |
| Middle wood | 0.155 to 0.265; a fallen trunk to 0.345 | 0.032 | 165 |
| Near reeds | 0.09 to 0.19 | 0.034 | 155 |
| Foreground, leaves and ferns (`fg.grid`) | bodies 0.09 to 0.29, the rim 0.35 and 0.53 (until 2026-12-31: 0.045 to 0.165, the rim to 0.30); the hanging fern `near-fern` and sprig `near-sprig` bodies 0.121 to 0.222 with the moon's edge 0.53, as dark as the boughs (2027-01-01) | 0.018 to 0.050 | 132 to 138 |
| Foreground, mossy boughs (`boughs.grid`) | 0.080 to 0.240, as dark as the leaves (until 2027-01-01: 0.080 to 0.380, olive; until 2026-12-31: 0.045 to 0.125, without the moon's edge) | 0.040 | 134 |
| The moon's edge (added 2026-12-31) | boughs 0.53 (a thin twig 0.40), leaves 0.53, middle trees 0.39 (0.30), fallen trunks 0.43 (0.34) | 0.034 | 150; middle trees and fallen trunks 158 |
| Water | 0.10 to 0.30 | 0.032 | 170 |
| Duckweed and lily pads | 0.26 to 0.47 | 0.085 | 130 |
| Drizzle | 0.80 | 0.020 | 170 |
| Earth | the Forest's, darkened to 0.62 | 0.022 | 95 |
| Grass edge | the Forest's | 0.095 | 128 |

**The moon's edge and no twins (the author, 2026-12-31).** As in the Forest, what faces the moon, up and right, carries a pale line one pixel wide: the mossy boughs, the leaves and the middle trees. `trees/import_trees.py`
(`rim` in `trees.spec`) changes the colour of edge pixels that exist, as `tools/moon_rim.py` does, and adds none; the row a tree is cut by at the top is left. Since 2027-01-02 an edge of a tree or a mossy bough is lit only where the moon's ray
reaches it: on a slope that faces left every step of the pixel stair was open above and took the line too, so the left of the leaning trunk, of the giants' feet and of the moss was lit (the author saw it in the game). A left slope gentler than 45 degrees faces up and keeps a broken line. The same tree, mirrored or not, never stands twice close
together: 480 px at least between two middle trees and 320 px between two far ones at every camera ([D346](DECISIONS.md#d346-the-same-tree-never-stands-twice-close-together-in-the-swamp-781-2026-12-31)).

**As built, 2026-12-31** (`assets/tiles/swamp/backdrop.tmx`). The author found the distance empty, chose the dark version over one with an open light horizon and asked for no bare horizon: hills at the back and many dead
trees, as in photographs of swamps on Wikipedia; they approved the result the same day. Two rows of wooded hills (`hills.grid`, half a turn of their 1280 px loop apart) close the sky down to the water. In front of them
the wood is dense: two rows each of haze, dead stands (`thicket.grid`), far trunks and middle trees, with sedge on the far shore and the middle trees mirrored in the water (`mirror.grid`). The clouds are raised. What stands lower in the picture is nearer and is drawn later, so a fallen trunk lies over the giants behind it (`SwampBackdropTest`).

**The moon (2027-01-01, [D354](DECISIONS.md#d354-the-swamps-moon-hangs-where-every-worlds-does-and-is-found-at-a-glance-781-2027-01-01-amends-d108)).** It hangs up and right at the place it has in every world, the side every moon edge is lit from. The three cloud layers drift behind it and show
faintly through its disc: in front, the upper clouds alone would leave as little as 0.16 of it open. The rows of the middle wood, its fallen trunks and its reflections are turned round their loop, each tree as it was, so that no thick
trunk stands before the moon where a room begins. `check_moon` in `tools/parallax_mock.py` holds the place, the open part and the brightness.

**The hero over the built layers**, two measurements that are not one series, both from before the fog replaced the painted mist (the hero over the fog: [below](#the-fog-of-the-swamp-d353)). Over this backdrop, by a scratch script over many camera places in the three rooms (mean OKLab lightness difference of his outline to what is
behind it, floor 0.28): standing 0.355 at worst; jumping under 0.28 in at most 1 % of places, 0.271 at worst; falling in at most 9 %, 0.231 at worst. Over the earlier backdrop, without the hills, measured another way:
0.312 standing in the air, 0.296 rising and 0.254 falling (the Forest: 0.300, 0.281 and 0.256). An agent saw all three rooms in the web build (2026-12-31), and the author played them on desktop the same day and said
"I played, I like everything" (translated).

**Trees.** The Forest's straight trunks and round crowns are not used here. From the author's references and photographs of real swamps:

- Most trunks are tall and nearly straight and many leave the top of the picture. One or two in a view are crooked, with one or two smooth bends, never a zigzag.
- A trunk widens smoothly to its foot, often to twice its width, and the ridges of the bark run on into the roots. Roots begin only there, never higher on the trunk.
- A tree stands on a bank or an islet with sedge, not on bare water. Low root knees stand near the giants.
- Behind the giants stand many thin dead trunks of different heights, some broken, paler with the distance.
- Some trees have fallen: half sunk with the root plate up, or leaning on a neighbour.
- A branch is thinner than its trunk, comes out from behind the bark and tapers. Moss hangs only from wood. Nothing hangs in the air: wood at the top of the picture enters from its edge.

**Ground and walls** (the author approved the look on stills, 2026-12-31). The floor is moss cushions over a bank of cut peat (`art/terrain/swamp/terrain.grid`). An end wall, and any face taller than three tiles (a high
step, above and below a ledge), is the side of that same bank: six tiles a side, in one of four orders by the cell's place (`swamp_rows`, `tools/parallax_game.py`); a pit's bank of up to three tiles keeps the face tiles.
A face that looks right is lit by the moon, one that looks left is in shadow with a wet edge; the edge is uneven, with moss and roots standing out, and a wall that stands on a floor or a ledge ends in the floor's moss
climbing it. Grey stone is the boulder, the slope and small stones in the peat, never a wall beside peat. The authored ground differs from the sketch's "Earth" and "Grass edge" rows: the peat runs from
L 0.15 to 0.31 (chroma 0.011 to 0.028, hue 76 to 125), and the moss's main greens are at hue 121 to 138.

**The top of the frame is filled** (the author, 2026-12-30): root-vines, leaves and moss hang from above in the foreground, as in the Forest, so that the picture is lush. Each runs off the top edge
or grows from a bough, never from mid-air, and the Forest's foreground rules hold (rule B, 96 px of open sky between hanging pieces, D153).

**Reused from the Forest in this palette** (the author, 2026-12-30): the big and giant leaves, ferns, grass tufts, hanging vines, roots and leaves, the bush (as the wild rosemary, [below](#the-swamps-living-decor-d344)), the floor sticks, stumps and mushrooms, the clouds and
the moon. Not reused: straight trunks, round crowns, the foreground reeds, the look-alike mushroom, the bright flowers (they would compete with the fern flower).

**Outline contrast in the sketch** (`tools/check_contrast.py` formula, floor 0.28):

| Figure | In its place | Worst place on the screen |
| --- | --- | --- |
| Hero on the ground | 0.39 | 0.37 |
| Hero 40 / 80 / 110 px up | 0.31 / 0.26 / 0.27 | 0.29 / 0.23 / 0.25 |
| Frog | 0.45 | 0.37 |
| Leech | 0.37 | 0.36 |
| Hummock | 0.31 | 0.277 |

**Measured later, on the composed sketch and not on a map:** over the authored backdrop with the sketch's trees the hero is at worst 0.377 on the ground and 0.278 / 0.260 / 0.275 at 40 / 80 / 110 px up
(PR 1262); on the authored ground, where they stand, the hero has 0.396, the frog 0.506, the leech 0.371 and the hummock 0.268, so the hummock needed a lighter edge (PR 1263).

**The hummock, redrawn** (the author approved the look, 2026-12-31; the one before was rejected: it looked like a cement block). A cushion of the ground's moss with uneven tufts overhangs a worn neck
of the ground's dark peat, darker toward the water, on bare roots; the colours are those of `art/terrain/swamp/terrain.grid`, the left edge is wet and the moon lights the right one. The shape, not a
foreign colour, tells it from firm ground: the cap overhangs and the neck is eaten away. As it sinks, the roots go under first, then the neck, and last only the moss cushion shows. It is one frame,
`post`, 48x40. Its outline is 0.322 at worst over the six hummocks of `swamp-posts` (floor 0.28; `tools/check_contrast.py`, 2026-12-31), reached with the moss and the lit edge: the peat was not bleached and the gate was not changed. An agent saw it in the running
web build, standing and sinking under the hero (2026-12-31).

**Open, tracked in [#781](https://github.com/jlogicgames/edgard_in_kimeria/issues/781):** the hero, jumping or falling, is still under the outline floor in some places over the real layers and must reach it; the aqua of the fairy and of
the magic is on this background since `swamp-fern` (the fern flower), but whether it stands out there has not been judged.

### The fog of the Swamp ([D353](DECISIONS.md#d353-the-swamps-fog-is-drawn-by-a-shader-and-drifts-781-2027-01-01-amends-d3))

Low fog between the far trunks, before the great ones and at their feet on the water, in soft uneven patches with dark gaps, which plainly drift, never in bands. `world.GroundFog` draws it with `assets/shaders/ground_fog.frag`, straight over the layer of
`backdrop.tmx` that carries its properties, so it moves with that layer and every later layer covers it.

| Over the layer | Factor | `fogtop`, `fogheight` (map px) | `fogdrift` (px/s) | `fogalpha` (the thickest step) |
| --- | --- | --- | --- | --- |
| `haze` | 0.1 | 136, 112 | 6 | 0.8 |
| `far` | 0.2 | 144, 128 | 9 | 0.95 |
| `mid` | 0.4 | 176, 112 | 14 | 0.95 |

- **Seen at a glance:** a first version, fainter, slower and behind every trunk, was refused by the author: in the running game no fog was seen (2027-01-01). What shows it is the bank that crosses the dark great trunks (`mid`).
- **Colour:** `fogcolor` `#253e2e`, `#263f2f` for the farthest: a step under the painted mist it replaced (`#2b4632`, lightness 0.366), so that the jumping hero stays readable over it.
- **Shape:** one tiling noise (`effects.FogNoise`, 256x64, built once) read at two scales. The large reading drifts, the small one goes the other way at half the pace and rises, so a patch changes as it
  moves. The fog thins to nothing at a bank's top and foot, where only the peaks of the noise reach: no straight edge. One value for a whole art pixel, five flat steps, no dither.
- **Time:** the world's, as the clouds': it holds in the pause and slows in the death. Each way is wrapped on its own period, so nothing grows and nothing jumps.
- **Cost:** three quads, together 352 of the view's 360 rows, two texture reads a pixel; less than one pass over the screen.
- **Contrast:** `validateContrast` draws the same fog (`tools/ground_fog.py`) at eight places, two in each of four states of its two readings (a sample: the game runs through all the states between); `fogheight` is a multiple of 16 for it. The colours of three pieces were raised for it: the planks of the
  footbridge (`bog-plank`), the cattail, whose green and brown are also warmer, and the dead tree `bog-snag`. At worst, 2027-01-01: the planks 0.294 (floor 0.28), the cattail's body 0.083 and the dead tree's 0.094
  (floor 0.08). These and the hero's numbers were taken before the wood was turned for the moon ([D354](DECISIONS.md#d354-the-swamps-moon-hangs-where-every-worlds-does-and-is-found-at-a-glance-781-2027-01-01-amends-d108)); since then: the planks 0.298,
  the cattail 0.080, the dead tree 0.098. The hero over the fog, by a scratch script, before: 0.368 standing, and 0.281, 0.278 and 0.281 at 40, 80 and 110 px up (floor 0.28; one place of 2069 under it). Since, by another script with other places:
  0.322 standing, 0.271 at 40 px up (38 of 2976 places under the floor) and 0.272 at 77 px up (1 of 2976). The previews of
  `tools/parallax_mock.py` leave the fog out.
- **References** (ideas only, no code taken): [drifting 2D fog in steps of a pixel grid](https://godotshaders.com/shader/procedural-2d-fog-with-pixelation/), whose readers report that it stops when the time grows large;
  [scrolling noise read at whole pixels and posterised](https://www.cyanilux.com/tutorials/2d-water-shader-breakdown/); [sums of noise octaves](https://iquilezles.org/articles/fbm/).

### The Swamp's living decor ([D344](DECISIONS.md#d344-the-swamps-living-decor-781-2026-12-31-details-d64-d202-d291))

The Swamp's answer to the Forest's bush and flowers, chosen by the author from five sketches (2026-12-31). All are `Decor` kinds: harmless, no collision, still until something passes or
the water is struck, nothing random. Sources `art/objects/decor/<kind>.grid`, sheets `assets/images/objects/decor-<kind>.png`.

| Kind | Size | What it is, where it stands | How it moves | Taken for |
| --- | --- | --- | --- | --- |
| `cattail` | 32×44 | Cattail with brown heads, on the bank by the water | Leans its whole height as the clump of flowers does, the full swing of `entity.Sway` (3.5 s); shaken out of its rest it lets six specks of down go, 1.45 to 2.2 s | The sharp reed (its Swamp look is not drawn yet, [#1267](https://github.com/jlogicgames/edgard_in_kimeria/issues/1267)): planned pale and pointed, out of the ground. 48 px apart |
| `cotton-grass` | 28×26 | Cotton grass, on the edge of a mire and on wet banks | Leans, 0.6 of the swing | The sharp reed, 48 px apart; the fern flower: its wool is a matt grey green and never lit |
| `ledum` | 32×24 | Wild rosemary with dull cream umbels, the Swamp's one bush, on the drier bank | The bush's three brush frames, 0.75 s | - |
| `lily-pad`, `lily-pad-small` | 20×4, 12×3 | Lily pads on black water, seen from the side | A wave tilts them about their middle, away from where the water was struck | The toothed lily (`LegHold`), 48 px apart; a support: they are at most 4 px thin, without flower or teeth |
| `duckweed` | 24×2 | Duckweed on black water | A wave carries it aside and back, about 3 px for a full wave, under 5 px where waves add | - |

**The wave** (`world.WaterStir`). The water is struck when a hummock takes a weight or loses it, and when the hero or a monster falls through the surface (60 px/s or faster), and always when it takes the hero (D359). The wave runs at 90 px/s,
so the nearer leaf rocks first, fades to nothing at 160 px and stays in its own water. It is a picture only.

The dead tree `bog-snag` (28×200, D348) is not of this family: it is a still trunk, `snag` of the Forest in the Swamp's bark, and the rotten boughs grow from it ([TRAPS.md](TRAPS.md#the-rotten-bough-of-the-swamp)).

**Placing.** What stands has its bottom edge on a floor; what floats has its bottom edge on the top edge of a `BlackWater`, whole within it, and never over a hummock (`check_decor`,
`check_bog_decor` in `tools/check_tiled_links.py`). Keep plants off the mushrooms and sticks of the floor decor: they hide each other. The still cattails, reeds and sedge of the scenery layers stay
still: those behind the water are nearly black, these in front are lighter.

**Contrast** (decor tier: outline at most 0.20, body 0.08 to 0.20), measured on the 48 pieces of the four rooms that place them, `swamp-shore`, `swamp-mire`, `swamp-posts` and `swamp-fern`: cattail 0.046 to 0.196 (recoloured for the fog, [D353](#the-fog-of-the-swamp-d353)), cotton grass 0.140 to 0.193,
wild rosemary 0.159 to 0.199, lily pads 0.159 to 0.183, duckweed 0.168 to 0.186; bodies 0.083 to 0.198. Cotton grass and wild rosemary pass only in some places, the cattail in all measured ones; the floor decor keeps off all three (`STANDING_DECOR`, `tools/floor_decor.py`). `validateContrast` measures each one where a room places it.

**Left out:** hanging moss that swings (it needs a low bough over the way, and no room has one), the plumed reed (too near the sharp reed), fern and white water lily (they compete with the fern
flower), sundew and puffball (they look like traps).

## Environment effects (author checklist, 2026-11-05, [#239](https://github.com/jlogicgames/edgard_in_kimeria/issues/239))

A checklist of ideas, not implemented rules:

- vines sway and shake when a stone falls and the ground shakes;
- a bush shakes when the player walks past;
- a dust puff under the player on a jump, and a smaller one when it lands;
- the screen shakes, and dust may fall from the ceiling, when a lever lowers a wall.

**Accessibility note:** screen shake must be **optional or reducible** (an Assist-style
setting, D11), and no effect may hide a trap warning.

**Fireflies (#472, approved by the author).** A Forest room's gameplay fireflies are small lime lights, not black dots:
`Firefly.smallGlow` in `b8f23a` (the menu backdrop's lime), a glow of 1.75 to 2.25 px radius (about 4 px across), alpha
0.65 at the peak with flights of 3 to 7 s, drawn additively (`Level.render` sets the blend around them). every Forest map (forest-0 to forest-4) has 240 (ten times the first 24, which only forest-2, forest-3 and forest-4 had; the author set 3x then 10x by playing, 2026-12-13, #1017, #1018, #1021, #1023).
The menu backdrop keeps its larger `Firefly.glowing` (4 to 6 px). Lime is not a reserved hue: aqua is the light of helping
magic, the healer's fairy and the forest's grass ([D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)), warm white is the pickup halo and fire orange the fireball and torches. A firefly is one small dot that drifts;
a lime spore burst (`SporeCloud`, D152) is a lethal area, so the two must stay apart in size and motion. A firefly is
never a pickup, a trap cue or a warning. Allocation is pinned on the whole room, fireflies included:
`AllocationBudgetTest.forest2RoomWithFireflies`, 400.0 B/frame in isolation with 240 (568 with 24, 400.0 with 72; the count does not change it; #1017).

### Environment effects plan (#239)

Plan approved by the author (revised after the review). **Status, 2026-11-12:** steps 1 to 5 of section 7 are built (the shake manager and
its option, jump dust, ceiling grit, the `Decor` bush, the stone-linked `HangingVine`); the sections that describe them (2 to 5, 6) are
plan text unless marked "built" or "as built". Author
constraints: anything that is a *thing* (a vine, a bush, a flower) is a pre-drawn sprite or
sprite-sheet animation through the art pipeline (nearest filter, at most 16 palette entries, binary
alpha). Dust and grit are **particles**, the same category as the torch's flame, sparks, embers and
smoke (the "time-varying particle VFX" category in the procedural-art section below): they carry no
artwork of an object. Movement-only effects (an offset or rotation of an existing region, a camera
offset) draw nothing new. Every effect is cosmetic: no collision, hitbox, damage, timing or route
depends on it.

#### 1. The particle code on `main` (read from the code after #285 steps 0 to 5)

- `effects.KimeriaParticleSystem` is the shared system: fixed struct-of-arrays storage allocated in the constructor
  (`spawn` writes the next free slot; a full pool drops the oldest), one seeded `RandomXS128` per system
  (`random()`), `update(dt)` (straight-line lerp from start to end over the particle's life, dead ones
  removed, spawn order kept), `clear()`, and `render(batch, region)` (normal-blend particles first, then
  additive ones, white and normal blending restored). Three kinds: `KIND_GLOW` (additive, shrinks to 0.6,
  alpha `(1-t)^2`), `KIND_SMOKE` (normal blend, grows to 2×, alpha `1-t`) and `KIND_GRIT` (normal blend, constant size,
  alpha `1-t`), all scaled by a fixed `PEAK_ALPHA` of 0.7.
- No Forest map stands a `Torch` since [#1180](https://github.com/jlogicgames/edgard_in_kimeria/issues/1180): standing torches belong to the Fortress. The class, its art and its particles are kept.
- `Torch` owns one `KimeriaParticleSystem` of **96 slots** (`PARTICLE_CAPACITY`) for its flame core, embers,
  sparkles and smoke, drawn with `SoftDot.region()`. Its sprite body is `SpriteSheets.TORCH`; its glow is
  one more additive `SoftDot` quad, not a translucent sprite.
- `effects.KimeriaBloodSystem` is owned by `RoomFx`, one per `Level` (`RoomFx.blood.spray(...)`), with its own
  arrays because a drop is ballistic (velocity, gravity, a floor), not a lerp. It is updated, rendered and cleared
  with the room by `RoomFx`.
- `SoftDot.region()`, `SoftDot.glowRegion()` and `Shaders.whiteQuad()` return cached regions. `Level.cameraShakeOffset`
  returns one reused `Vector2` field (and the doc comment says it must not be kept or mutated).
- Guards: `AllocationBudgetTest` (runtime ceilings in bytes per frame, scenarios include one torch, one blood
  spray, a camera-shake query and the forest rooms) and `tools/check_allocations.py` (a changed-line scan of
  `update*`, `render*`, `draw*` and listed helpers). Both are described in `docs/DEVELOPMENT.md`, "Particles and the allocation guard".
- Life cycle, verified in the code and still true: pause works because `Level.update` is not called; a room
  rebuild clears `objects` and `RoomFx` and calls `clearCameraEffects()`; `Torch.toggleFire(false)` and
  `Torch.restore` clear the torch's particles.
- The dust and grit of #239 are two more `KimeriaParticleSystem` instances on this base (**built in step 5 of
  [#285](https://github.com/jlogicgames/edgard_in_kimeria/issues/285)**): `effects.EnvironmentFx` owns them (dust 24 slots,
  grit 32 slots) with the `ScreenShake` manager; `RoomFx.environment` holds it. Section 3 records the design and how it was built.

#### 2. The four items

| Item | Today in the code | Hook | Effect kind | New art | Web cost |
| --- | --- | --- | --- | --- | --- |
| **Vines sway; shake with a falling stone** | `ThornVine` (D46) already swings as a lethal pendulum (`angle()` feeds `lethalAt`, forest-2 only). No scenery vine exists. `FallingStone` had `landed()` (a protected no-op in `FallingTrap`; replaced by `FallingTrap.onImpact`, D155). | New Tiled type `HangingVine` (non-lethal scenery, `Level.spawn` switch next to `ThornVine`). `FallingStone` gets `onImpact(Runnable)` set by `Level.spawnFallingTrap`, which calls `fx.groundShake(x, strength)`; each `HangingVine` within reach adds a decaying sway. The lethal `ThornVine` is **not** shaken (its drawn pose must equal its hitbox). | Movement only: rotation about the top centre, as `ThornVine.render` does. | `decor-vine` 8×40, 1 frame, vine `8a8a2a / 4a4a18`, leaves `3b2a5c / 7a5ab0`, contour `0b0814`. Not `trap-vine` (its thorn ball is trap art). | 1 draw per vine, no allocation. |
| **Bush (decor) reacts when the player walks past** | No decor object exists. Bushes are part of the `Background` tile layer (`Level.renderBackground`), which stays as it is. | New Tiled type `Decor` (section 4): an animated sprite placed by hand, plays a brush-past animation when the hero walks past. | Sprite animation. | The decor sheets in section 4. | 1 draw per decor object, no pool needed. |
| **Dust under the player on a jump** (**built**, step 2) | `Player.playerJump(dt)` is the single jump entry (ground jump and ladder hop branches; the wall jump branch went in D121). | After the ordinary ground branch only, and not out of the Swamp's mire (`MireCues`, #782): `fx.dustPuff(feetX, feetY)` with `feetY = position.y + hitbox.offsetY + hitbox.height`. Y grows downward, so particles start at `feetY` and rise (negative vy). | **Particles**, `Torch` model. | **None.** | Section 3. |
| **Lever lowers a wall: screen shake, optional ceiling dust** (**built**, steps 1 and 3; since [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330) the shake starts with the wall, when the light has come, and no grit falls) | `Level.activateTrigger` calls `performAction()` on each linked `Actionable`; `Wall` moves over `moveDurationSeconds` (private, no getter). `Level.shakeRemaining` and `cameraShakeOffset` already exist (boss feedback). | In `activateTrigger`, if an activated `Actionable` is a `Wall` with `movesVertically()`, call `fx.shake(...)` for the wall's move duration (add a `Wall` getter) and `fx.ceilingGrit(wallCenterX, roomTop)`. | Shake is a camera offset. Grit is **particles**. | **None.** | Section 3. |

#### 3. Dust puff and ceiling grit as particles

- **Pools.** `EnvironmentFx` owns two `KimeriaParticleSystem` instances created once with the `Level`:
  **dust 24** slots (a jump emits 6, so 4 overlapping jumps fit; a full pool drops the oldest) and
  **grit 32** (a lever emits 24 over about 0.6 s). Each has its **own `RandomXS128`** (the system's
  `random()`), seeded from the level's seed pattern, so a seed reproduces a run and the two streams do not
  disturb each other or the torches.
- **Landing puff (feel fix, D64).** `EnvironmentFx.landingPuff(feetX, feetY)` is the same dust (same colours, life, drift)
  with 4 puffs instead of 6. `Player.update` fires it when the hero goes from airborne to grounded in the vertical
  collision pass with a downward speed of at least `Player.LANDING_MIN_FALL_SPEED` = 140 px/s (gravity adds 9.8 per step,
  so about 14 frames of falling, a 16 px drop); not in the mire, where the hero's squat plays without the puff or its sound (#782). Walking off a ledge keeps the coyote flag until the
  speed passes 147, nothing slows a fall (the wall slide is gone, D121), a ladder step-off bypasses the pass, so none of them puffs.
  The `dust_puff` sound plays with it at 0.6 of the sound volume (`GameContext.playSound(name, volumeScale)`).
- **Dust puff fits `KIND_SMOKE`.** 6 `spawn` calls from the feet: start X ±8 px around the hero centre,
  start Y `feetY`, end Y `feetY - (10 to 22 px/s * life)`, end X start X `± 25 px/s * life` away from the
  centre, life 0.25 to 0.4 s, base size 3 px, colours from `5b5870`, `9a97ad`, `d8d6e8`
  (0.357/0.345/0.439, 0.604/0.592/0.678, 0.847/0.839/0.910). Checked against the real curves in
  `KimeriaParticleSystem.drawSize`/`alpha`: **matches** the size (base 3 px grows linearly to 6 px at the end of life,
  `1 + SMOKE_GROWTH * t` with `SMOKE_GROWTH = 1`), the straight-line motion (a constant-speed rise, no
  gravity) and the fade (linear `1 - t`); normal blending. **Differs** from my earlier text in one way: alpha
  starts at the fixed `PEAK_ALPHA` of 0.7, not at 1, and a particle cannot override it, so the puff is a little
  translucent from the first frame. Drawn with the cached `SoftDot.region()`. No new kind is needed.
- **Ceiling grit did not fit either kind (built as `KIND_GRIT`).** `KIND_GLOW` is additive and shrinks; `KIND_SMOKE` grows and is drawn
  soft. Grit needs hard white-quad squares, normal blending, constant size, falling, linear alpha. This needed
  a **third kind `KIND_GRIT`**, added to `KimeriaParticleSystem`: normal blend (it joins the `KIND_SMOKE` pass in
  `render`), `drawSize` = base size (no scaling), `alpha` = `(1 - t) * PEAK_ALPHA`. It was a small change to the shared
  class (three branches in `drawSize`, `alpha` and `draw`), made in the grit step with its own unit
  test (constant size, linear alpha, drawn in the normal pass) and the golden/allocation tests kept
  green. The grit system is drawn with `Shaders.whiteQuad()` as the region: 24 particles from the wall's
  width ±24 px at the room's top edge, falling 70 to 110 px/s for up to 64 px (end Y = start Y + speed * life),
  life 0.5 to 0.9 s, size 1 to 2 px, colours `5b5870` and `9a97ad`. The shared 0.7 peak alpha also applies to grit; the
  plan accepts it.
- **As built (#285 step 5).** The grit burst is emitted evenly over 0.6 s by `EnvironmentFx.update` (first particle at
  once; a new lever pull replaces a running burst); its X spread is the wall's width plus 24 px on each side. The doc's
  "falling up to 64 px" and "end Y = start Y + speed * life" disagree at the top of the ranges (110 px/s * 0.9 s = 99 px),
  so the fall is `min(speed * life, 64)`, which keeps the 64 px bound. Measured peaks: 24 live grit (capacity 32 at the time), 12 live
  dust for a jump every quarter second (capacity 24 at the time; both pools grew in D73, #347: 48 and 32). Dust and grit ignore the Screen shake option, as section 5 says; the
  grit burst and both sounds start with the lever shake in `Level.perform`, so a pause cannot replay them.
- **Falling stone impact (#347, accepted by the author 2026-11-16).** Every `FallingStone` landing (all skins) calls
  `EnvironmentFx.stoneImpact(centerX, floorY, width)` from the impact callback (`TrapCues.stoneLanded`): 10 dust puffs (`KIND_SMOKE`, 4 px,
  0.35 to 0.6 s) along the stone's width, 8 stone chips (`KIND_GRIT`, 1.5 to 2.5 px, 0.25 to 0.45 s) that fly out and drop to the
  floor, and 6 specks of debris that lie on the floor 2 to 3 s and fade (`KIND_GRIT`, linear alpha). The cracked stone frame
  stays. A 3.5 px, 0.25 s shake through `ScreenShake` (off with the Screen shake option, D62; dust and debris stay). Everything
  rests on the floor line (`y + h` of the stone; Y grows downward), pinned by `FallingTrapsTest`. Pool sizes grew (D73): dust 24 to
  32, grit 32 to 48 slots. The warning (the growing ground shadow) was checked in the capture and reads before the fall. Checked in
  playtest 2 (2026-11-21, web build, [PLAYTEST_2.md](PLAYTEST_2.md)): the look on the real forest-0 tiles raised no remark,
  which the author accepted as the check (#368).
- **Falling branch impact (#443, [D155](DECISIONS.md#d155-the-falling-branch-lands-with-chips-leaves-dust-and-a-rustle-and-no-shake-443-2026-11-28), 2026-11-28).** The branch's landing is a lighter
  version of the stone's: `EnvironmentFx.branchImpact(centerX, floorY, width)` from the same `FallingTrap.onImpact` hook throws 6
  dust puffs (`KIND_SMOKE`, 3 px, 0.3 to 0.5 s), 6 bark chips (`KIND_GRIT`, 1 to 2 px, 0.25 to 0.45 s; `a8703a` and `937049`, the
  sheet's lighter barks, since its dark bark sits too close in lightness to the forest's `2c3f66`), 5 leaves (`KIND_LEAF`, 3 to 4 px, 0.5 to
  0.9 s; `a98ae0` and `3b2a5c` in turn) that flutter down from the fallen limb, and 4 specks of debris (1.5 to 2.5 s). No shake and no
  vine sway. Measured peaks in `EnvironmentFxTest`: with the lever burst of `forest-0-wall` 39 of 48 grit, with a stone 29 grit and
  22 of 32 dust; the pools are unchanged. A branch, a stone and a lever burst at once would ask for 53 grit and drop the oldest 5:
  no shipped room has a stone beside a branch.
- **Blast shake (#448, [D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136); the author, 2026-11-28).** The exploding stump and root and the bomb shake **5 px
  for 0.35 s** when they go off, the beetles' bursts 3.5 px for 0.25 s, through `ScreenShake` only (off with the Screen shake
  option, D62; the blast frames, the shader blast and the sounds stay). One rule for all five (`RoomFx.shakeAfterBlast`): felt at
  any distance by a hero who survives, none when the blast kills him, whose feedback is the death beat (D81). Accepted by the
  author in the running game, 2026-11-28 (the first values, 2 px for 0.2 s, were barely noticeable).
- **The Swamp's mire ([#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782)).** `world.MireCues` throws 4 drops as the hero's feet go in and 7 as he
  jumps out (`EnvironmentFx.mireDrops`, 1 to 2 px, 0.22 to 0.4 s), and 2, 3 and 5 bubbles at 8, 16 and over 24 px of depth (`mireBubbles`, 2 px, rising 4 px over
  0.25 to 0.5 s). Both are `KIND_GRIT` in the grit pool, in the three lighter greens of the mire's tile (`424520`, `676b31`, `9ea352`; bubbles only the last two).
  `EnvironmentFxTest` measured a peak of 35 of 48 grit with a falling branch's landing beside them. Seen in the release web build (drops and sinking); not yet
  judged by the author: [#782](https://github.com/jlogicgames/edgard_in_kimeria/issues/782).
- **Which shared texture is needed.** Only the two that exist: `SoftDot` (dust) and the 1×1 white quad
  (grit). No new image, no `fx-dust-puff`/`fx-grit` sheet, nothing in `tools/sprite_layouts.py`.
- **Life cycle.** Both systems advance only in `Level.update(dt)` (pause freezes them), render
  allocation-free through `KimeriaParticleSystem.render`, and `clear()` runs from `clearCameraEffects()`/the room
  rebuild (death, retry, Restart Level, room change).
- **Web cost.** Worst case 24 + 32 = 56 quad draws for about 1 s after a lever, at most 24 for 0.4 s after a
  jump, nothing while idle (`render` returns at once when the count is 0). Torches already draw more every
  frame. Both textures are already bound by torches and fireflies; a frame that mixes these draws
  with sprites may flush the batch a few extra times. Measuring that belongs to the atlas work,
  [#284](https://github.com/jlogicgames/edgard_in_kimeria/issues/284); #239 adds no atlas.

#### 4. Active decor objects (`decor-bush` and the flower kinds)

- **Object.** Tiled type `Decor` in `SpawnPoints`, a rectangle placed by hand, with a string property
  `kind` (`bush`) and an optional boolean `mirror`. One `Decor` class draws one animated
  sprite: frame 0 at rest; when the hero's body box overlaps the bush's **visible body** (the rectangle
  inset by 3 px left, 2 px right and 6 px top, the opaque pixels of `decor-bush.png`; no widened zone, so
  it never moves before the hero touches it; the feel fix of 2026-11-13, D64) **and** the
  hero moves horizontally, it plays the three brush-past frames once, 0.25 s each, 0.75 s in all (the author, 2026-12-15, D291; 10 fps before), and returns to
  frame 0. It is never turned: a bush is too wide for that. It ignores a passer while it plays, so it cannot flicker. The brush direction comes from the hero's heading by
  drawing the sheet mirrored (negative width), so no second set of frames is needed. Timing depends only
  on hero position and `dt`, never on a random value.
- **One kind in #239: `decor-bush`.** One horizontal strip `assets/images/objects/decor-bush.png`, source
  `art/objects/decor/bush.grid`, at most 16 palette entries with alpha:

| Sheet | Frame size | Frames | Palette notes |
| --- | --- | --- | --- |
| `decor-bush` | 32×24 | idle, brush1, brush2, settle | Depth palette ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21), 2026-11-21): dark leaf green in the same tone order and lightness (hue 145, C 0.03), contour `071307`, twigs `0f1b0f / 182619`, leaves `152215 / 172417 / 1e2b1e`, foot row `1d2a1d`; outline 0.120 to 0.135. Before, forest (D108, 2026-11-20): dark slate in tone order, contour `0a1016`, twigs `14181c / 1e2227`, leaves `191f25 / 1b2127 / 22282f`, a lighter foot row `21272e` where it meets the floor's lit top. Before, decor tier (D76, 2026-11-16): muted grey-green leaves `597059 / 677d62 / 758b6a`, dull olive highlights `858358 / 676547`, contour `4d6151` (its own darker green, no ink). Was violet `3b2a5c / 7a5ab0` with ink `0b0814`, which read like the pickups (F15). |

  `kind` accepts `bush` here; the class is written so that a new kind is one sheet and one table entry (`lookalike` was added by #299, below).
- **Other kinds.** The planned shrub, fern and decor mushroom are dropped ([#833](https://github.com/jlogicgames/edgard_in_kimeria/issues/833),
  [D202](DECISIONS.md#d202-flowers-a-bright-harmless-decoy-decor-kind-833-2026-12-05-amends-d76)): the foreground and scenery layers already
  carry ferns, grass and reeds (D108), the floor decor carries mushrooms and sticks (D177), and a shrub would be a small bush. The flowers
  are below; the Swamp's six kinds are in [The Swamp's living decor](#the-swamps-living-decor-d344).
- **Flowers (`decor-flowers`, `decor-flower-one`, `decor-flower-tall`, `decor-flower-two`; D202, #833, #840).** A harmless decoy in four
  kinds, all **active** `Decor` kinds like the bush, four frames each (`idle`, `brush1`, `brush2`, `settle`; the game draws `idle` only since D291), sheets
  `assets/images/objects/decor-<kind>.png`, sources `art/objects/decor/<kind>.grid` (`flowers.grid` for the clump), previews
  `docs/references/forest-traps/decor-flowers-comparison.png` (the clump) and `decor-flower-variants-preview.png` (the three variants):

| Kind | Size | What it is | Body inset (left/right/top) |
| --- | --- | --- | --- |
| `flowers` | 24×16 | a clump of three (the honey fungus tuft's footprint) | 0/0/0 |
| `flower-one` | 12×16 | one flower | 1/0/1 |
| `flower-tall` | 12×24 | one taller flower on a long stem | 1/0/1 |
| `flower-two` | 16×16 | two flowers | 0/0/1 |

  The insets are per kind, measured on the sheets (the bush keeps 3/2/6). A flower **sways** when an actor walks through
  it ([D291](DECISIONS.md#d291-bodies-and-flowers-sway-so-that-the-player-sees-it-1055-2026-12-16-amends-d64-d101-d119-d202)), one push per arrival the way the actor moves, in the swing of the bodies (`entity.Sway`): `flower-one` and `flower-tall` turn about the
  foot of the stem (first peak 24.9 degrees, 6.3 and 9.7 px at the top), the clump and `flower-two` take 0.6 of it (15.0 degrees, 4.1 and 3.9 px) and lean row by
  row about the floor line, because their feet stand too wide to turn without sinking. At rest again after 3.5 and 3.2 s.
  It **never glows or pulses** at rest: the honey fungi glow (D63), the flowers keep still, and that stillness is what tells them
  apart up close. Look (all four kinds, the palette and the light of the clump): round open blossoms with petals and a centre on thin
  leaf-green stems with small leaves, in the honey and bone of the honey fungus (`e2b25a`, `c08a4c`, `efe6c4`, `a89c78`; centre `4a2e1c`;
  greens `5aa466`, `78c284`, `3f7d4a`; ink `0b0814`, moon rim `c4cfe8` painted by hand on the top edges, D176). No cap, ring or gills, so
  the shape is never the tuft's. Forbidden colours: lime and sulphur (the false fungus and its spores), violet and magenta (pickups,
  tuft), red (danger), ember `ffd23a` and coin yellow (reserved for the coin and the pickups). **Loudness:** outline measured in the active
  tier (at least 0.28) on purpose: it must read as bright as a honey fungus for a moment, so it cannot live in the decor tier (D76).
  Measured on a flat night background: the clump 0.316, one flower 0.299, the tall flower 0.304, two flowers 0.311 (the honey fungus
  0.462); at the 7 placements of #840 0.417 to 0.480 (`validateContrast`). They are quieter than the fungus because they have no
  ink-and-rim cage: a full outline round small blossoms made them read as caps.
  **Placement (decoys, each one safe).** The author asked for much more living flowers, with no rule loosened
  ([#1183](https://github.com/jlogicgames/edgard_in_kimeria/issues/1183), 2026-12-23; the earlier counts are in
  [D202](DECISIONS.md#d202-flowers-a-bright-harmless-decoy-decor-kind-833-2026-12-05-amends-d76)). Every forest room (no cave, D209) was scanned at a 4 px step, each kind on
  each floor, against `check_flowers_decor` and rule B of the foreground (`validateParallax`): 28 are placed (8 in `forest-0`, 8 in
  `forest-1`, 3 in `forest-2`, 1 in `forest-3`, 8 in `forest-4`). `forest-0`, `forest-1` and `forest-4` stop at the cap of a level;
  `forest-2` and `forest-3` have no more legal room. `forest-0-lever` (the first harmless fungus,
  `DecorTest.forestZeroMeetsTheHarmlessFungusBeforeTheFlowers`), the boss's room and `forest-hush` hold none:
  the flowers of `forest-hush`, the first room of its level, were left out for the harmless fungi that [#1182](https://github.com/jlogicgames/edgard_in_kimeria/issues/1182) put there
  (x 144 and 432), since a flower must not stand before the first one of its level.
  At most 8 per level (`FLOWERS_MAX_PER_LEVEL`); 32 px edge to edge between two flowers
  (`FLOWERS_APART`); two flowers of one kind never neighbour in the rooms' play order or in x order; 64 px from a honey fungus (and its
  zone), the false honey fungus, the puffball, the healer's Mushroom pickup and every other pickup (Collectable, Stone, FireballRefill),
  so the real-or-false puzzle of D63 is never muddied; 48 px from every lethal area (route, patrol, zone, blast square, including the
  rising swarm's 12 px scatter, `SWARM_REACH`, and the drop columns of falling stones and branches) and from monster reach; 48 px from a
  checkpoint, the room's entrance (the start body) and its exits; 16 px from the travel area of a moving object (a ladder's drop, an
  escalator's range, a vertical wall's stops, a falling platform's fall; mirrors `RoomChecks.movingAreas`) and from every other gameplay
  object; no overlap with, and 16 px from, other floor decor (bush, trunk); 48 px of unbroken floor on either side; not over a trap,
  pickup, mechanism or solid block; right of the first harmless honey fungus in a map that has one (in the rooms' play order: the doubt
  comes after the lesson); not on a hint zone. **The running-jump rule:** no lethal area of the same room lies within
  `FLOWERS_JUMP_REACH` of the flower, either side, wherever floor of the flower's own level lies under the overlap (jump length 114.08 px
  plus the 14 px body, band 74.15 px plus the 28 px body height, both derived from the `Player` constants in Java), so a short running jump
  from a flower never lands in danger; a monster's strike reach (the snail's spit, the wolf's lunge) counts as such a danger area (`MONSTER_STRIKE`,
  #842; the noticing keeps only the 48 px rule).
  A flower needs solid floor for one running jump (128 px) on each side. Quicksand and a pit are not floor; only a wall the hero cannot
  get over (at least `JUMP_RISE`, 74 px, high) stops the run, and a lower step is cleared, so the floor must go on beyond it (#842). The
  48 px lethal-gap rule sees the whole map: only the running-jump rule against lethal areas is limited to the flower's own room.
  A hero who lands on a lower floor needs no rule of its own: every drop within one jump is
  already a pit, a ledge a jump clears included.
  Built (`x` is the object's left edge in its room; floor is the `y` of the surface it stands on, drawn at floor minus the sprite's height):

| Level | Room | Kind | x | Floor y |
| --- | --- | --- | --- | --- |
| `forest-0` | `forest-0-ladder` | `flower-tall` | 656 | 304 |
| `forest-0` | `forest-0-wall` | `flower-two` | 536 | 304 |
| `forest-0` | `forest-0-wall` | `flowers` | 628 | 304 |
| `forest-0` | `forest-0-wall` | `flower-tall` | 720 | 304 |
| `forest-0` | `forest-0-platform` | `flower-one` | 540 | 304 |
| `forest-0` | `forest-0-platform` | `flower-two` | 608 | 304 |
| `forest-0` | `forest-0-platform` | `flowers` | 672 | 304 |
| `forest-0` | `forest-0-platform` | `flower-one` | 756 | 304 |
| `forest-1` | `forest-1-escalators` | `flower-tall` | 380 | 304 |
| `forest-1` | `forest-1-bramble` | `flower-one` | 112 | 192 |
| `forest-1` | `forest-1-bramble` | `flower-two` | 180 | 192 |
| `forest-1` | `forest-1-guard` | `flower-one` | 324 | 192 |
| `forest-1` | `forest-1-tree` | `flower-tall` | 356 | 304 |
| `forest-1` | `forest-1-tree` | `flower-one` | 420 | 304 |
| `forest-1` | `forest-1-tree` | `flowers` | 464 | 304 |
| `forest-1` | `forest-1-tree` | `flower-one` | 544 | 304 |
| `forest-2` | `forest-fissure` | `flower-one` | 180 | 304 |
| `forest-2` | `forest-burrow` | `flower-tall` | 1000 | 304 |
| `forest-2` | `forest-gate` | `flowers` | 120 | 304 |
| `forest-3` | `forest-fork` | `flowers` | 1632 | 304 |
| `forest-4` | `forest-roots` | `flower-one` | 580 | 304 |
| `forest-4` | `forest-midges` | `flower-tall` | 88 | 288 |
| `forest-4` | `forest-watch` | `flowers` | 328 | 304 |
| `forest-4` | `forest-watch` | `flower-one` | 384 | 304 |
| `forest-4` | `forest-watch` | `flowers` | 452 | 304 |
| `forest-4` | `forest-watch` | `flower-two` | 508 | 304 |
| `forest-4` | `forest-watch` | `flowers` | 568 | 304 |
| `forest-4` | `forest-watch` | `flower-tall` | 628 | 304 |

  Every outline at these placements passes `validateContrast` (active tier). The check
  `check_flowers_decor` in `tools/check_tiled_links.py` (`FlowersDecorLinksTest`, generalised to `FLOWER_KINDS`, each rule with a
  failing-case test) knows the pits (solid floor for 48 px either side), the reach of the snail, wolf, spider, beetle and boss (read from
  their constants, clipped to the monster's room), the moving travel areas and the play order of the rooms.
  **One exemption:** "not on a hint zone" is not applied in `forest-0` (`FLOWERS_HINT_EXEMPT_MAPS`): its message zones tile every standing place,
  and a flower in a hint zone is harmless (a hint is text, not a trap). Every other map keeps the rule.
  Draw order is the decor's (behind the hero and every object), so a flower never hides a trap. The floor decor keeps off it
  (`STANDING_DECOR` in `tools/floor_decor.py`; the installer re-laid it in all three maps for #840).
- **Draw order and independence.** `Level.render` draws decor right after `renderBackground` and
  before platforms, objects and the hero, so decor is always behind the hero and behind every trap, hint
  and pickup, and can never hide one. The class reads only its own rectangle and the hero box; it never
  reads the tile layer. The unchanged `Background` layer, and a later split of the backgrounds into
  parallax layers (#236), do not affect it: decor sits in the main layer between the background layers
  and the hero. A foreground parallax layer is owned by that task.
- **Collision and gameplay.** None: no collision block, no hitbox, not an `Actionable`, not saved or
  restored (the room rebuild recreates it at frame 0).
- **Cost.** One `batch.draw` per decor object, the frame `TextureRegion`s held in the object, nothing
  allocated in `render`, no pool needed. The sheet adds to the web download only by its size (one strip
  of 128×24 px).
- **Status: built (step 4).** `entity/objects/Decor.java`; `Level.decor` (a list apart from `objects`, cleared
  with the room, updated in `updateWorld`, drawn right after `renderBackground`; a trunk kind just before it, D122); the sheet is exported from
  the hand-authored `art/objects/decor/bush.grid` by `tools/forest_trap_sprites.py decor:bush` (layout
  `DECOR_SHEETS` in `tools/sprite_layouts.py`, contract in `validateSpriteArt`). `kind` is checked at load and
  by `tools/check_tiled_links.py`, which also requires the bush's bottom edge (`y + height`) to equal the top of
  a solid block. The grid is an original drawing in the palette above (three leaf tones); the 2026-11-16 recolour
  changed only its palette lines (D76). In a map the rectangle is 32×24,
  so `y = floor - 24` (forest-2's SpawnPoints layer is offset by -16, so its file `y` is `floor - 24 + 16`).
- **Trees and crowns ([D162](DECISIONS.md#d162-a-tree-with-a-big-crown-on-every-forest-screen-635-2026-11-28), [#635](https://github.com/jlogicgames/edgard_in_kimeria/issues/635), author 2026-11-28).**
  About one tree per screen on the play tier: a trunk standing on the floor under a big leaf crown hung from the room top. The
  crowns are large and hang low, as real trees do (author: "the crowns must be bigger and lower; it will not spoil the game"):
  their leaves reach y 119 to 156, so the camera's top 8 px hide only a sliver and the crown fills about the top 40 % of the view.
  Three crown shapes, one frame each, each in two styles (six kinds, below), typed grids (`art/objects/decor/crown-*.grid`):

  | Kind | Frame | Lowest leaf | Look |
  |---|---|---|---|
  | `crown-droop` | 208×160 | y 156 | weeping: a deep leaf mass over a curtain of strands, longest at the sides; under the heart the trunk carries on as a leader and parts into two limbs |
  | `crown-broad` | 224×128 | y 119 | a broad dome, hanging lower on the left; an open bay under the middle shows the leader and two limbs |
  | `crown-round` | 160×144 | y 127 | tall and round, deepest over the trunk; one limb leaves the trunk on the left into the lower leaves |

  Each crown may be mirrored (`mirror=true`), so six silhouettes; the trunks alternate between `trunk` and `trunk-knot` (the same
  bark with a hollow and a burl, `art/objects/decor/trunk-knot.grid`, a trunk kind like the trunk). A crown's object is its frame's
  size, at y 0 (forest-2's SpawnPoints file y 16), centred on its trunk: crown x = trunk x + 8 - width / 2, so mirroring keeps it
  over the trunk. The frame's middle 23 columns cover the trunk's cap (rows 16 to 20). They replaced the 96×40 `crown` of #421
  (retired with its grid, sheet and kind; it hung too high, its top rows under the camera, and stamped one shape).
  **Structure (author, rounds 3 and 4):** in the running game one small clump stamped in even rows read as roof tiles and the three
  crowns looked alike, so each crown is built from 9 to 12 big leaf masses of clearly different sizes (radius 13 to 30 px) and
  shapes (one to three tufted lobes), at irregular offsets, with deep shadow `141f14` in the gaps between them; every mass is lit
  on top (`35492f` toward the moon, `2e4030`), shadowed toward its underside and on its left, the side away from the moon. Each kind
  has its own build: the broad crown three tiers of wide masses, lower on the left; the round crown a column of round masses
  narrowing to the trunk; the droop crown a ceiling of masses over its strands (whose gaps take `1b291b`, one step lighter, where
  its edge crosses the moon). A contour runs round every crown and a dark seam inside its left edge, so a crown in front of another
  shows its own edge (forest-walls: the broad crown at 976 is unmirrored so the seam faces the round crown behind it). The
  silhouettes are those of round 3, pixel for pixel, so the placement checks hold.
  **Two styles (author, 2026-11-28, after comparing both in the game: "I like both"):** the round-3 drawing stays as three more
  kinds, `crown-droop-fine`, `crown-broad-fine` and `crown-round-fine` (even rows of small lit leaf clumps, the art of the playtest
  build, `art/objects/decor/crown-*-fine.grid`), with the same frames, silhouettes and limbs as their big-mass twins, so either
  style fits any placement. About half the trees take each, neighbours alternate, and both styles show in every map; in
  forest-walls the round crown behind is fine and the broad crown in front is big-mass (still unmirrored: its seam faces the
  fine crown). Palette (D120 leaf
  green, hue 145): contour `1b291b`, leaves `202e20 / 233223 / 273627`, olive tips `2f301e`, lit `2e4030` and `35492f` (toward the
  moon, up and right), shadow `141f14` (OKLab L 0.225 to 0.381); limbs and leader in the trunk's own bark keys; no ink, no violet,
  chroma p90 0.033. Opaque, no hole (D130).
  **Placement** (x of the trunk object on the level's long map as it was before D286; a room's own map counts from 0, so its x there is this one less the map's `backdropx`. m: mirrored crown; fine: the fine-clump style, else big masses; `kept`: a trunk that
  was there, carrying branches):

  | Map | Trees |
  |---|---|
  | forest-0 | 264 droop, 1056 round fine, 1984 droop m (kept, the falling branch's tree), 2760 round and 3480 round m fine (`forest-0-platform`, since #705), 3832 broad fine, 4680 droop |
  | forest-1 | 840 broad fine, 2472 droop, 3000 broad m fine, 3696 droop m, 4552 broad fine, 5292 round (kept), 5984 broad fine (kept), 15256 round m fine, 15500 round (the old tree of `forest-1-spider`, moved from trunk x 7320 with the room: its droop crown measured a body of 0.208 against the moon at the room's new place at the map's end, #973), 16520 round m fine (the spider room's second tree, in the stretch added by #973), 14504 broad (kept: the hive room's tree, at x 14000 since #973, 504 px into its 1088 px; a droop crown measured 0.208 against the moon there); 11864 round (`forest-1-route`, a `trunk-knot` in the room's entry stretch, #973: `check_contrast.py`'s `measure_placement` at every 4 px of trunk x from 11844 to 11916 measures an outline of 0.119 to 0.131 and a body of 0.102 to 0.179 for the round crown, either style, mirrored or not; the droop and broad crowns also pass at trunk x 11868 to 11880); crownless kept trunks 3168, 3264 (the climbing tree) and 14796 (the hive's tree) |
  | forest-2 | 136 round, 864 round fine (kept), 1424 broad m fine, 2000 round m, 3152 broad fine, 4888 round, 5520 droop fine; since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) (D303) these trees stand elsewhere, in room x of the trunk (the old place in brackets): `forest-weir` 392 round (240), `forest-burrow` 1232 round m (1048), `forest-sieve` 372 broad (384, round fine), `forest-swing` 208 broad (100, round) and 896 round m (728, round fine); and four are new, each lighting a last view that had no crown clear of the moon: `forest-weir` 1160 round m, `forest-canopy` 1240 droop, `forest-gate` 1416 round (on 64 px added after the stone); since [#1091](https://github.com/jlogicgames/edgard_in_kimeria/issues/1091) `forest-gate` 1432 round (its crown stood 2 px from the ceiling block beside it) and the crown of `forest-canopy` at trunk 720 is not mirrored (round m measured 10 px from a coin). `forest-sieve` keeps its wind glints with `backdropx` 9408 (10176). `forest-roost` ([#1004](https://github.com/jlogicgames/edgard_in_kimeria/issues/1004), D310) is 192 px wider, looks at `backdropx` 1952 and its one tree stands at trunk x 360 in room x (`4888 round` in the list above is that tree's earlier place, on the long map). `DecorTest` pins 23 crowns in `forest-2` |
  | forest-3 | 164 broad (`forest-nest`), 3544 droop m and 3824 round fine m (`forest-glade`), 4852 droop (`forest-burr`), 5860 broad and 6712 round m (`forest-ridge`, with the crownless snag 6528; the second tree stands at the room's right end so that its last camera lights a crown, `WindRoomsTest`), 6940 round and 8630 round m (`forest-copse`), 10432 droop and 11864 round m (`forest-fork`, [#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856)), 14072 droop m (`forest-tumble`, a drooping crown since #975: more leaf boxes than the broad one, for the wind floors), 14816 round fine and 15328 broad (`forest-ruts`), 18048 round (`forest-chimes`), 18848 round fine m and 19596 round m (`forest-wolfrun`), 20184 broad fine (`forest-thicket`), 20928 broad m (`forest-brow`), 21780 droop fine m and 22476 round m (`forest-perch`), 23268 broad fine m (`forest-quill`), 24240 round and 25048 round m (`forest-cones`), 25728 broad fine m and 26664 round m (`forest-teeth`); the crownless snags of the boughs 300, 840, 11204, 17908, 18952, 19496, 21231, 22140, 24332, 24548 and 24908 (positions after the rework of [#975](https://github.com/jlogicgames/edgard_in_kimeria/issues/975), PR 996; `DecorTest` pinned 25 crowns then, 28 since #1105); since [#1105](https://github.com/jlogicgames/edgard_in_kimeria/issues/1105) these trees stand elsewhere, in room x (the old place in brackets): `forest-ridge` 388 broad fine (268) and 1480 round fine m (1120), `forest-quill` 408 round fine (356), `forest-ruts` 680 broad m (736), `forest-chimes` 406 round m (240), `forest-wolfrun` 252 broad fine (round fine m at 176 before #1105 and at 252 until [#1091](https://github.com/jlogicgames/edgard_in_kimeria/issues/1091), when it stood 11.7 px from the magpie's perch) and 1096 round m (924); and three are new: `forest-glade` 1168 round, `forest-quill` 1416 round fine m on its deck, `forest-brow` 984 round fine m on its ledge |
  | forest-4 | 27 crowns (`DecorTest` pins them; 21 before D301), one to two a room (`forest-boss` has none), each over a plain `trunk` (no crown is mirrored but where listed; `-fine` the fine style), the first tree of the nine rooms it moved (`forest-hush`, `-eaves`, `-pebble`, `-gorge`, `-logs`, `-hook`, `-wake`, `-pale`, `-watch`) standing at room x 184 to 304 since [#1033](https://github.com/jlogicgames/edgard_in_kimeria/issues/1033) (it hung at room x 104 to 300, out of the middle camera's view; the trees of `forest-midges`, `-pack`, `-combs`, `-scar` and `-spines` moved clear of play with [#1048](https://github.com/jlogicgames/edgard_in_kimeria/issues/1048), below): 3456 broad fine m and 4272 round fine (`forest-hush`), 4816 round m (`forest-eaves`), 6296 round and 6808 droop fine (`forest-noose`, the second at the pocket of room x 888), 7528 broad m and 8328 round fine m (`forest-pebble`), 8848 round (`forest-roots`), 10176 round fine m (`forest-gorge`), 11408 broad (`forest-midges`), 13036 broad (`forest-warren`), 14376 broad (`forest-pack`), 15632 broad m (`forest-logs`), 16784 round fine (`forest-hook`), 18090 round (`forest-combs`), 19132 broad m (`forest-scar`), 20024 broad (`forest-spines`), 21416 round (`forest-wake`), 22680 broad fine (`forest-pale`), 23912 round (`forest-watch`), 25560 broad (`forest-flight`, at the pocket of room x 664); the crownless snags and the crownless trunks at 2700 (`forest-boss`), 6394 (`forest-noose`, the hive's and the snare's tree) and 18006 (`forest-combs`, the hive's tree) stay. The x above are those of the rooms before [D301](DECISIONS.md#d301-the-dangers-of-forest-4-in-the-authors-amounts-1105-2026-12-17), in the one map the level then was. **Since D301** six new trees stand at room x 712 of `forest-pebble` (round), 748 of `forest-hook` (broad), 764 of `forest-scar` (round), 486 of `forest-spines` (broad fine), 1062 of `forest-wake` (droop) and 1096 of `forest-flight` (broad); the trees of `forest-pale` and `forest-flight` moved to x 452 and 580, the second with a round crown; `forest-hush`'s first moved 8 px left and its owl's snag 32 px up. Every placement was measured with `check_contrast.py`'s `measure_placement` (trunk and crown, 4 px camera steps) and the 14 trees that [#1033](https://github.com/jlogicgames/edgard_in_kimeria/issues/1033) moved (9) or added (5) are cleared of every gameplay box and route by 12 px. The five older crowns that did not keep the 12 px moved on 2026-12-17 ([#1048](https://github.com/jlogicgames/edgard_in_kimeria/issues/1048); room x of the trunk, trunk outline / body, crown outline / body at worst): `forest-midges` 104 to 144 (0.143 / 0.162, 0.130 / 0.176) and `forest-pack` 104 to 184 (0.137 / 0.150, 0.129 / 0.179; past the thorn root, so that the trap is not drawn on the bark), whose leaves lay over the room's left wall; `forest-combs` 104 to 330 (0.137 / 0.141, 0.098 / 0.166), whose crown covered a platform and the decoy portal: left of the ledge every place covers the platforms or the hive and right of it the trunk crosses the moon (outline 0.204 to 0.239 or body 0.261 to 0.270 at trunk x 456 to 704), so the tree stands on the ledge, 84 px from the hive's trunk and 12 px from the hive (moved from x 254 to 252 for it: one step further right the foot of the trunk shows past the ledge over the pit), with a round crown because a broad or drooping one comes nearer than 12 px to it; the hanging twig of the foreground moved from x 322 to 402 so that it never covers the hive; `forest-scar` 250 to 252, mirrored (0.138 / 0.147, 0.098 / 0.161), 17 px from the platform it stood 6 px from; `forest-spines` 130 to 136 (0.128 / 0.148, 0.134 / 0.166), clear of the wall it stood 10 px from. All 27 crowns of forest-4 keep the 12 px, which `DecorTest` checks; since [#1091](https://github.com/jlogicgames/edgard_in_kimeria/issues/1091) every level does (the exceptions are in "Rules of the placement" below) |

  Rules of the placement: no opaque crown pixel within 12 px of a gameplay object, its travel, patrol or fall column (traps,
  levers, pickups, monsters, branches, hives, falling stones, ladders, lifts, exits; in every level since [#1091](https://github.com/jlogicgames/edgard_in_kimeria/issues/1091), `DecorTest`), with two exceptions the test names: the wall that closes a room at its left or right edge (a 16 px `Wall` from y 0 to 304 flush with the room's side) may stand against a crown, because it is the room's limit and carries nothing a leaf could hide (a leaf over it still fails), and `forest-walls`' tree A (`CROWN_SHORT`; both accepted by the author, 2026-12-18), whose leaves stand 11 px from wall 1, 1 px short: its trunk carries the four branches of the room's climb and the leap over wall 1 (D193), and no other kind or mirror of the crown clears both wall 1 and the bat. None over a solid block or play tile (the
  crowns are drawn after the play tiles), the crown inside its room, the decor contrast limits at every camera; dead snags stay
  crownless. **Accepted deviations (author, 2026-11-28; the copse, 2026-12-06):** `forest-copse`'s middle, x 7010 to 8560, takes a crownless snag at x 7760 instead of a crowned tree: every crown style measures a body over the 0.20 ceiling there (0.21 to 0.28) because the moon crosses it at some camera, while a snag passes at every x (the same ruling as forest-1-mob's snag at x 3968, below); `forest-walls`' second tree (x 960) is a crownless snag since [#947](https://github.com/jlogicgames/edgard_in_kimeria/issues/947): a bat flies where its crown hung;  `forest-1-escalators` (1,072 px wide since #973, at x 12928: a trunk at x 13576, 13632 and 13688 measures a trunk outline of 0.233 to 0.244 and a body up to 0.261 against the moon; the author accepted the gap on 2026-12-12 and it is revisited after the playtest), `-climb` (880 px wide since #973, x 6240-7120: a crown hangs from y 0 and the exit deck, 112 px under it, is where the hero jumps, so every crown would cover gameplay; the author accepted the gap on 2026-12-12 and it is revisited after the playtest) and `forest-boss` have no
  tree (every spot would cover gameplay or cross the moon past the 0.20 body ceiling), so forest-1 has a 1,632 px stretch without
  one (840 to 2472); `forest-0-platform` had none until the wider room of D166 (#705) took two, before its first ceiling block and over its ledge; the climbing tree's two trunks and the hive's trunk stay crownless (a
  crown would cover their branches or the hive); the stretch after the beetle in `forest-1-guard` (x 2720 to 3360, #973: the one crown tried there, `crown-broad-fine` at trunk x 3224, measures an outline of 0.214 and a body up to 0.210 against the moon at camera 2648, over the 0.20 ceiling, and a crown can meet the moon only right of about room x 300; the author accepted the gap on 2026-12-12), the stretch of `forest-1-spider` between its two trees (x 15596 to 16448, 852 px of crowns' edges apart, #973: `check_contrast.py`'s `measure_placement` at every 16 px of trunk x from room x 420 to 1408 measures a trunk outline of up to 0.252 and a body of 0.203 to 0.264 against the moon at some camera for every trunk between room x 452 and 1344, over the 0.20 ceiling, so no trunk stands there; the author accepted the gap on 2026-12-12 and it is revisited after the playtest), the stretch of `forest-1-traps` right of its second bump (x 1068 to 1612, #973: `check_contrast.py`'s `measure_placement` at every 24 px of trunk x with all six crown shapes, 138 combinations, measures a body of 0.21 to 0.287 against the moon at some camera, over the 0.20 ceiling, and an outline up to 0.212; left of x 1068 a crown passes only 60 to 190 px from the tree at x 840, which would make a pair, and right of x 1596 it hangs over the pit's lip and out of the room; the author accepted the gap on 2026-12-12 and it is revisited after the playtest), the right part of `forest-1-mob` (from x 11104, #973: all five crown shapes measure a body of 0.219 to 0.284 against the moon at trunk x 11200 to 11420; the author accepted the gap on 2026-12-12 and it is revisited after the playtest), the right parts of `forest-nest` (from x 470), `forest-burr` (from x 4884) and `forest-quill` (from x 13012) have none ([#954](https://github.com/jlogicgames/edgard_in_kimeria/issues/954)): at every trunk position the birds, the rock and the hedgehogs leave free, every shape fails the decor contrast limit before the moon at some camera, or covers one of them; the middle of `forest-cones` (x 15728 to 16536, 808 px) has none, for the same reason: the birds, the deadfall and the spider's rock; so have the middle of `forest-teeth` (x 16960 to 17688), the right half of `forest-chimes` (from x 18216) and the middle of `forest-wolfrun` (x 18848 to 19600), the right part of `forest-thicket` (from x 20144) and of `forest-brow` (from x 21000): the rocks, the birds or the contrast limit; `forest-fork` (1,792 px) has a tree at each end and none between them (x 10432 to 11864, 1,432 px): at every trunk position the stone, the snail and the spider leave free, a crown fails the decor contrast limit against its backdrop (`check_contrast.py` scanned x 10576 to 11826 at the three shapes, mirrored or not, and the fine style: none passes), so the stretch is an accepted gap, carried by the foreground pieces (D153) and the floor decor ([#856](https://github.com/jlogicgames/edgard_in_kimeria/issues/856), the author's answer on the room's length, 2026-12-05; since the denser rooms of [#890](https://github.com/jlogicgames/edgard_in_kimeria/issues/890) those pieces include no tall rising stem in the middle of the fork or of the copse, [ROOMS.md](ROOMS.md#forest-fork-and-forest-fork-den-856-d205)); a crown edge crosses the moon at some cameras (spider, guard, roost, bramble), as
  the mid trunks do. Some crowns stand behind a foreground curtain (forest-1-tree, forest-entry). **forest-4 (#1033, 2026-12-15, proposed to the author).** The moon is fixed on the screen at x 432 to 527, y 16 to 111, and the mid layer only hides it in a few stretches, so in forest-4 a trunk or a crown passes the decor limits only left of about room x 400 or at a pocket where the layers cover the moon (the trees at room x 1072 of `forest-hush`, 888 of `forest-noose`, 984 of `forest-pebble` and 664 of `forest-flight` stand in such pockets). The last camera (view from room x 440 to 660) of nine rooms has no tree for that reason, each measured over every crown shape (six, mirrored or not) at every trunk x in steps of 8, with the trunk and the crown at 4 px camera steps, among the places 12 px clear of gameplay and standing on a floor block: `forest-eaves` 566 shape and x combinations reach the view, on 49 trunk x of which 2 pass, and their 24 crowns measure a body of 0.201 or more; `forest-roots` 352 on 44, 5 pass, 32 crowns, body 0.200 or more; `forest-gorge` 4 on 1 trunk x (the monsters and traps leave no more), outline 0.233 and body 0.256; `forest-midges` none (the flying monsters' routes and the traps leave 0 of 960); `forest-warren` 582 on 52, none passes (outline 0.209 or more, body 0.200 or more); `forest-wake` 698 on 65, 8 pass, 72 crowns, body 0.207 or more; `forest-pale` 112 on 13: the trunks at room x 360 to 384 pass with round crowns but stand over the 272 block, so the trunk would have to be raised, and the crown's in-view part sits in Bramble and FallingPlatform columns (0 crown glints in a test run); the other 9 trunk x fail (outline 0.229 or more); `forest-watch` 402 on 47, 3 pass, 12 crowns, body 0.227 or more; `forest-logs` 528 on 47, 10 pass, but a crown that passes on a valid floor stands at room x 272 or left (12 % of it reaches the view, over the rolling trunk's column, where no glint starts), or the trunk stands at room x 320 to 392, which passes at floor height, but a crown there needs the trunk raised onto the hill step, and then the trunk outline measures 0.253 at camera 15276 (over the limit); besides, a crown on the hill's far side (trunk x 424 to 440) measures a body of 0.228 to 0.272 and the trunk x 824 to 896 that passes lies under the falling stone's column (x 840). Those cameras are in `NO_NEAR_GLINT_AT`; their first and middle cameras keep the floor, and the grove still shows the gusts there (2.8 to 19.8 glints a gust). Of them `forest-logs` also falls under `ANY_PER_GUST` (3 to 6 glints a gust at its last camera against 10: four trap columns, the rolling trunk, the leg-hold, the thorn root and the falling stone, cover the last view, leaving with the test's margin and drift 94 px of its 640 px free for grove glints, 131 for mid and 350 for crown, where no crown can reach because of the moon; D287), which is listed in `NO_ANY_GLINT_AT`. The wind test (`WindRoomsTest`) exempts the middle camera of `forest-fork` and the last one of `forest-nest`, of `forest-1-mob` and of `forest-1-traps` and, since #1033, the last camera of nine forest-4 rooms from the near-glint floor (0 crown and 0 mid glints at the first two, the grove 18.8 and 24 per gust; 2.0 and 2.8 mid glints a gust at the mob's and the traps'; [D271](DECISIONS.md#d271-a-room-asks-for-jumps-971-2026-12-11-details-d105-d167-d220)); their other cameras keep it.
  Measured (`check_contrast.py`, every camera, mirrored crowns as drawn; re-run 2026-12-15 with the forest-4 trees of #1033, which now set the worst: `crown-broad` body 0.200 at `forest-flight`, the crown at room x 560, on the ceiling, and `crown-droop-fine` 0.159 / 0.199 at `forest-noose`, the crown at room x 792): outline / body at worst, limits 0.20 / 0.08 to 0.20: `crown-droop` 0.150 / 0.192 (mirrored 0.161 / 0.198), `crown-broad` 0.187 / 0.200 (mirrored 0.124 / 0.168), `crown-round` 0.192 / 0.194 (0.188 / 0.198); fine style: `crown-droop-fine` 0.159 / 0.199 (0.119 / 0.175), `crown-broad-fine` 0.191 / 0.196 (0.183 / 0.172), `crown-round-fine` 0.193 / 0.193 (0.182 / 0.197), `trunk` 0.177 / 0.193, `trunk-knot` 0.167 / 0.159; every trunk kind 0.026 from the terrain colours (minimum 0.02); the crowns' tightest spots are where an edge crosses the moon (forest-1 7320, forest-2 4888).
  Gates and tests: `DecorTest` (kinds, opaque frames, every shipped crown hung at y 0 over a trunk of its room with no opaque pixel
  over a gameplay object, mirroring included), `Forest1TreeTest`, `SpriteSheetContractsTest`, `test_forest_trap_sprites.py`
  (frames, the cap covered), `check_tiled_links.py` (hanging kinds, branch roots on bark), `check_contrast.py`. Previews:
  `docs/references/forest-traps/decor-crown-droop-preview.png`, `decor-crown-broad-preview.png`, `decor-crown-round-preview.png`,
  their `-fine-preview.png` twins,
  `decor-trunk-knot-preview.png`.
- **A branch always grows from a trunk ([D122](DECISIONS.md#d122-a-branch-always-grows-from-a-trunk-555-2026-11-21)).** Every
  object drawn as a branch or hanging from a bough (the sound and rotten branches, `Platform` and `FallingPlatform` with
  `skin=branch`; `FallingBranch`; the `HangingHive`'s bough; the `Deadfall`'s bough) lays its root at least 3 px over the bark of
  a trunk kind, on the root's side and below the trunk's cap; `tools/check_tiled_links.py` (`check_branch_roots`, tested by
  `BranchRootLinksTest`, shipped maps included) fails a map where one does not. A trunk is a `Decor` kind drawn behind the play
  tiles (`behindTiles` in `Decor.KINDS`): `trunk`, and `snag`, a dead tree snapped off 200 px up (`decor-snag` 28×200,
  `art/objects/decor/snag.grid`: a typed snapped top over the trunk's rows 94-287 copied as typed) for a tree that must stop below
  the moon. Trunks are drawn before the play tiles, so a ledge in front of a tree hides it (forest-1-bramble). `decor-trunk` is
  28×288 since D122 (was 16 px): its bark is 23 px (frame columns 3 to 25, from the object's x - 3 to x + 19), so a branch whose
  box starts at the trunk's x + 16, or ends at its x - 1, lays 3 to 4 px of root over the bark; the middle bark columns were
  copied from the 16 px drawing, the top five rows and the roots retyped. A branch that stays (the sound branch, the hive's and
  the deadfall's boughs) shows a joint where it meets the trunk: its root swells a row up and down into a dark bark collar
  (`4a2e1c`), and its root column (grid `J`) is kept out of the moon rim (`RIM_KEEP` in `tools/forest_trap_sprites.py`), which
  otherwise drew a pale cut across the joint at the frame's edge. A branch that breaks off keeps its break at the trunk: the
  falling branch's split joint (#361, its D71 cue; its trunk side stays there as a stub, D150) and the rotten branch's rimmed end lie on the bark.
  *Since [D130](DECISIONS.md#d130-decor-trees-and-bushes-are-solid-and-calm-and-a-trunk-is-apart-from-the-ground-amends-d76-and-d120-555-2026-11-24) (2026-11-24, the author: "the left branch is a completely different colour and has an obvious cut"):* **a branch's
  root blends into the trunk bark.** On every branch that hangs on a trunk (sound, rotten and falling branch, hive and deadfall
  boughs) the last 5 to 8 px at the root ramp, row by row with staggered steps, from the branch's own colours through a half step
  into the trunk's red-brown bark (`47302a`, `2e1813`, `28130e`, `220e09`), and the root flares a row up and down into a bark collar.
  The outermost column is the trunk's furrow colour `220e09`, the pixel the trunk draws under it, so no line shows at the joint. The
  ramp keys (`1` to `7` in each grid) are in `RIM_KEEP`. The rotten branch keeps its rot and split along its length, none at the
  joint; the falling branch keeps its pale split (the D71 cue) just beside the collar, and its
  `falling` frame a torn end with no pale wood ([D150](DECISIONS.md#d150-the-branches-are-redrawn-and-the-falling-branchs-split-stays-on-the-trunk-556-2026-11-27)). Decor tier over the
  shipped layers: trunk outline 0.076 to 0.144, body at most 0.140; snag outline 0.087 to 0.119, body at most 0.103. A full trunk
  at forest-1-mob x 3968 crossed the moon disc at the room's first camera (body 0.211, over the 0.20 ceiling), so that tree is a snag (since #973 the room lies at x 10560 and the snag, the falling branch's trunk, stands at x 11360 over pit two's landing; the contrast gate measures it there).
  Previews: `docs/references/forest-traps/decor-trunk-preview.png`, `decor-snag-preview.png`, `perch-preview.png`, `hive-preview.png`,
  `deadfall-bough-preview.png`. Status: built; the look awaits the author's review. Seen in play on 2026-12-28; no review of the art was given.
- **Placement (all levels, by hand, standing on the ground floor away from traps, pickups, checkpoints and exits):**

| Map | Bushes | World x (left edge) |
| --- | --- | --- |
| `forest-0` | 12 (two per room) | 200, 300, 700, 1140, 1560, 1860, 2340, 2620, 3140, 3420, 3860, 4230 |
| `forest-1` | 4 | 240, 392, 560, 832 |
| `forest-2` | 10 | 392, 432, 776, 816, 944, 1380, 1580, 1632, 1808, 3064 |
| `forest-3` | 1 | 2700 |

  `DecorTest` pins these counts and measures every bush against the floor line. The brush trigger is the visible
  body (`Decor.BODY_INSET_LEFT/RIGHT/TOP`), pinned by `DecorTest`.

##### Hanging vine (#239 step 5), as built

- **Object.** Tiled type `HangingVine` in `SpawnPoints`, an 8×40 rectangle, no properties, drawn with the `decor-vine` frame
  (`assets/images/objects/decor-vine.png`, source `art/objects/decor/vine.grid`, preview
  `docs/references/forest-traps/decor-vine-preview.png`, layout `DECOR_SHEETS['vine']`). `entity/objects/HangingVine.java`, kept in
  `Level.vines` (cleared with the room, updated in `updateWorld`, drawn right after the decor, so behind platforms, objects and the hero).
  No collision, not an `Actionable`, not saved; the room rebuild recreates it at rest. World Y grows downward: `y` is the **top**
  (anchor) edge and must be the room's ceiling line or the bottom of a solid block (`forest-0` hangs its vines at y 80 under two slabs, #550, D131); the vine hangs to `y + 40`.
- **The stone link.** `FallingTrap.onImpact(Runnable)` is called once at the landing, for both falling traps; for a stone
  `TrapCues.stoneLanded` calls `HangingVine.shake(x, strength)` on every vine of the room. The vine sways only if
  its anchor is within `HangingVine.REACH` = 160 px of the stone's centre; there is no explicit id property, the link is
  geometric and `tools/check_tiled_links.py` requires a `FallingStone` of the same room within that reach (read from the Java
  constant) so a vine that nothing can move fails the check. The branch (`FallingBranch`) does not shake vines: its callback
  throws its own impact (D155, section 3). The doc's `fx.groundShake` is
  that one loop: with one listener a broadcast manager would be an empty indirection.
- **Motion.** `angle = direction * A * exp(-t / 0.5 s) * sin(2 pi * 1.6 Hz * t)`, `A` = 14 degrees times the strength times
  `(1 - distance / REACH)`, started away from the stone, ending after 1.6 s; a stronger running swing is never cut by a weaker
  one. Deterministic, advances only in `update` (pause freezes it), rotation about the top centre as `ThornVine.render` does. No idle
  sway. `ThornVine` is not shaken.
- **Screen shake option.** With `SCREEN_SHAKE` off (`ScreenShake.enabled()`) the vines ignore the impact and stay still.
- **Placement (by hand, in rooms that have a falling stone: a vine nothing can move would be dead art):**

| Room | Vines | Room x (left edge), y = room top (file y 16 in a SpawnPoints layer offset -16, as in `forest-canopy`) |
| --- | --- | --- |
| `forest-0-platform` | 3 (stone at room x 336) | 242, 388, 426, at y 80 (under the collision slabs x 240-320 and x 384-512, D131) |
| `forest-1` | 0 (none placed) | none |
| `forest-canopy` | 3 (stone at room x 1008) | 930, 1070, 1130 |

  Later levels place a vine when they place a falling stone. `HangingVineTest` pins the counts and measures every vine against the ceiling line or the underside of a solid block.
- **Cost.** One rotated `batch.draw` per vine; the sheet is 8×40 px. `AllocationBudgetTest.hangingVinesSwayingThroughTheRealLevel` measures the allocation.
- The grit leaves are small (2 px) on purpose: the vine is a thin background accent; the author reviews the sprite before merge.
- **Colour (decor tier, D76, recoloured 2026-11-16).** Pale dull olive stem `9d9f7b / 8a8c6d`, grey-green leaves `88a083 / 738b73`,
  contour `757a67` (no ink), light enough to stay quiet in front of the clouds of the old screen-fixed sky (outline at most 0.16; it was
  0.57 in front of a cloud with the ink contour and violet leaves); 0.059 over the flat background of D92. Over the layered forest
  (D112) no colour stays quiet in front of both the moon or a cloud and a near-black mid trunk (0.315 at best), so the vines hang in
  front of a dark canopy clump of the play layer (`canopy-*`, `terrain.grid`) and are darkened (L x0.6): outline 0.120, body 0.139.
  Since [D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21) the vine is moss green (`2b3526`, `2d3828`, `333d2d`, `333d2e`, hue 136) with a bark contour `352b23`, and the canopy clump
  dark leaf green (`040d04`, `0d190d`, `1a2514`; was navy `070a12 / 0c111c / 121a28`): outline 0.099 to 0.100.

##### Static look-alike mushroom (#299), as built

Author-approved design, revised 2026-11-13. The whole point is doubt: the player has learned that a mushroom bursts when approached
(the honey fungus pair, D63), so a mushroom that does nothing must look **enough like one of them to make the player stop and think**
("is this a trap?"), yet differ in a way that can be learned. Rules:

- **Why the first design was dropped.** The first version was a bracket (shelf) fungus on a dead trunk, grey-brown. The author judged
  it looked nothing like the dangerous mushrooms, so it would scare nobody and teach nothing. A look-alike must share the active
  pair's silhouette family; it is the colour and the ring that differ. The "never a ground tuft on the route" rule and the
  trunk idea were dropped with it.
- **Shape.** The same family as the active pair: a tuft of three small caps on stems, 24×16 px, standing on the floor, possibly near
  the route. The stems have a **visible ring**, like the harmless honey fungus and **unlike** the ringless lethal false honey fungus,
  so the learnable shape cue stays consistent (a ring means harmless).
- **Colour (decor tier, D76, recoloured 2026-11-16 after playtest F15).** Muted grey-beige: caps `aa9c8a`, `998b7a`, `897b6a`
  with paler speckles `b4ada0`, stems `a7a194`, `958e82`, gills `796c60`, contour `6d6154` (its own hue, no ink). It reads as scenery
  (outline 0.16; the active pair 0.36 and up); the tuft and rings stay, so the shape still recalls the family. Before: pale grey-lilac
  `cfc8de / 9d93b6 / 6b6188` with bone `f2eef8`, ink contour `0b0814` (outline 0.45, as loud as a trap). **No golden glow, no honey
  brown, no lime** (those mark the active mushrooms).
  Since [D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21) one step lighter (+0.05 L) in real colours: caps a mushroom grey-brown `2a2019`, `241b14`, `2e251d`, gills `201710`,
  stems grey-beige `2b2720`, `26221a`, `2f2b23`, contour `1c130c`; outline 0.129, body 0.130 (over the depth palette's lighter
  layers the old violet-grey measured body 0.076, under the 0.08 floor).
- **No animation at all.** One frame; no idle glow, no reaction to the hero. Motion is the cue that an active mushroom is alive.
- **Implementation.** A static `still` kind of `Decor` (`kind` = `lookalike`): a picture, no object logic. `Decor.notice` and `update`
  do nothing for it. Sheet `assets/images/objects/decor-lookalike.png`, 24×16, one frame `static`, source
  `art/objects/decor/lookalike.grid`, preview `docs/references/forest-traps/decor-lookalike-preview.png`, layout
  `DECOR_SHEETS['lookalike']`, eight palette entries plus transparency (original drawing, nearest filter, at most 16). The rectangle is
  24×16 with `y = floor - 16` (add 16 in forest-2's offset layer), the same footprint as the active pair.
- **Placement.** One or two per level (the check allows at most two), only after the player has met an active mushroom, **never** on an
  active mushroom's trigger zone (which holds its swell), on a hint zone, or over a trap, pickup or mechanism. Built: `forest-2`, world
  x 1980 (file `y` 304), after the lethal mushroom at x 1672 (zone to x 1760); none in `forest-0` or `forest-1` yet.
- **Checks.** `tools/check_tiled_links.py` `check_still_decor` rejects a static look-alike on an active mushroom's zone, a hint zone or a
  trap/pickup rectangle, and more than two per map (`StillDecorLinksTest` in `tools/test_check_tiled_links.py`). `DecorTest` pins the
  stillness, the floor line, the placement after the active mushrooms and the count per map; `tools/test_forest_trap_sprites.py` and
  `SpriteSheetContractsTest` pin the sheet; `validateSpriteArt` guards the art.
- Not verified: how the look-alike reads at game scale in the running game; the author reviews the sprite before merge. Seen in play on 2026-12-28; no review of the art was given.

#### 5. Shared design

- **One manager for events, per-object code for motion.** An `effects.EnvironmentFx` owned by `RoomFx`
  (`RoomFx.environment`, one per `Level`): the screen-shake state, the two particle pools, and a broadcast of ground-shake
  events. `HangingVine` and `Decor` keep their own animation state, because it belongs to the object.
- **Camera shake model.** `ScreenShake.start(amplitudePx, seconds)` keeps the stronger of the running
  and the new shake. The offset is `amplitude * remaining/total * sin(...)`. The **existing boss shake
  migrates into `ScreenShake`**: `Level.shakeRemaining`, `shakeAfterBossAttack`, `shakeAfterEmpoweredHit`,
  `clearCameraEffects` and `cameraShakeOffset` keep their **public method names and signatures** and delegate to the manager,
  with **identical numbers** (1.25 px peak, 0.18 s, frequencies 110 and 137, the same room clamp), so
  `BossCombatTest` and `RoomTest` pass unchanged. `cameraShakeOffset` keeps returning **one reused
  instance** (the field added by #285 step 4). With the `SCREEN_SHAKE` option off the boss shake is
  also zero. The lever shake is the new case: about 1.5 px for the wall's move time (1 s default). The
  offset is deterministic and is added only to `camera.position` in `KimeriaGame`, as today; the clamp to the room
  bounds stays. Physics, hitboxes, trap timers and the Y-up text projection never read it. `KimeriaGame`
  will restore the unshaken camera position before drawing the HUD (the hint anchor is placed through
  `camera.project`), so the hint label does not move with the shake (D33/D49/D50 geometry stays pinned).
- **Reduced-motion option.** `Settings.SCREEN_SHAKE` (key `screen-shake`, boolean) under Options → Accessibility
  (D11, `assistMenu`), item "Screen shake: On/Off". **Default:** on for desktop; on the web build it follows
  the browser's reduced-motion preference (`prefers-reduced-motion: reduce` gives off, anything else on).
  **A saved choice always wins:** the default is read only while the key is absent, so a player who ever
  toggles the item keeps that choice whatever the browser says. When off, the manager returns a zero offset
  for **every** shake, including the existing boss feedback, and vines ignore shake events. New
  `Msg.SCREEN_SHAKE` in `Msg.java` and the five bundles `en`, `uk`, `be`, `de`, `pl`. The menu is the existing
  `Menu`, so keyboard, gamepad and touch reach it exactly as they reach "Longer warnings". Dust, grit and
  decor stay on: they are small and local and move no screen area.
- **Reading the browser preference (researched, section 5a).** See section 5a.
- **Purely cosmetic.** Effect state advances only in `Level.update(dt)` and is cleared with
  `clearCameraEffects()` on death, retry and room change. Nothing in gameplay reads effect state back.
- **Allocation rules.** New code must pass `tools/check_allocations.py` and the `AllocationBudgetTest`
  scenarios in section 6. (The old per-frame `Rectangle`/`Vector2` of `KimeriaGame` and
  `Level.cameraShakeOffset` were removed by #285 step 4; nothing here depends on that work.)

#### 5a. Reduced-motion default on the web (researched)

- **Can the web build read it? Yes, by the mechanism the project already uses.** `web/.../WebLauncher.java`
  already declares `@JSBody(script = "...") private static native` methods for browser facts it needs
  (`navigator.maxTouchPoints`, `devicePixelRatio`, the Fullscreen API, wake lock), compiled by TeaVM 0.15.0 with
  gdx-teavm 1.6.2 into the shipped release. The same form reads the preference:
  `@JSBody(script = "return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);") private static native boolean prefersReducedMotion();`.
- **Evidence.** (1) The existing `@JSBody` methods above. (2) I searched the `teavm-jso-apis-0.15.0` sources in
  the Gradle cache: `org.teavm.jso.browser` has `Window`, `Navigator`, `Screen`, `Location`, `History`,
  `Storage`, `Performance` and timers but **no** `matchMedia`/`MediaQueryList` binding, so there is no
  typed API to call and `@JSBody` is the route. (3) I did not open the gdx-teavm `backend-web` sources for a
  media-query helper; the plan does not rely on one.
- **How it reaches the game.** `WebLauncher` passes the boolean into `KimeriaGame` as a constructor argument next to
  `hasTouchScreen` (desktop passes `false`). `Settings` gains a way to read an option with a platform default
  while the key is absent, so `SCREEN_SHAKE` resolves as: saved value, else `!prefersReducedMotion`.
- **Not verified.** No browser was run: that `matchMedia` returns the OS setting in the supported browsers
  (including iOS Safari and Firefox) and that the compiled release keeps the call are unchecked; the step 1 pull request
  tests the default with a stubbed platform value and checks the real value once in a browser with the OS
  setting on and off.

#### 5b. Sound

- **Events that get a sound** (the author said yes): the **dust puff** on a ground jump, the **lever rumble**
  when a lever lowers a wall (for the wall's move time), and the **falling grit** after the lever. Since [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330) both belong to the boss's
  lifts alone; a wall creaks and knocks.
- **How sounds work here (read from the code).** `KimeriaGame.playSound(name)` does nothing when sounds are
  off, else plays `assets/audio/<name>.wav` through `Assets.sound(path)`, which creates each `Sound` on first use and
  caches it, at the global `soundVolume`. The suffix `.wav` is fixed in `playSound`. Callers guard with
  `if (game.playSounds())` and use snake_case names (`jump`, `bounce`, `hit`, `collect`, `disappear`,
  `boss_hit`, `boss_restore`, `button_click`). Music (`main_menu.mp3`, `intro.wav`) is separate. There is
  no `docs/AUDIO*.md`, and `AGENTS.md` has no sound rule; the audio facts live in `docs/DEVELOPMENT.md`
  ("Assets": libGDX's WAV decoder needs plain PCM; every effect is an original synthesized sound and `intro.wav` is the author's hand-made track, see
  `docs/SOUND_DIRECTION.md`) and the web release check lists the audio files it expects.
- **Existing sounds do not cover these events.** `jump` already plays on every jump, so a dust sound is a
  separate, quieter sound layered on it. The lever has no sound today: `Trigger`/`Lever` call no `playSound`.
  `bounce` is used for impacts (enemy, boss, bomb, falling platform) and would be the wrong rumble.
- **The audio files exist already (2026-11-12, PR 293).** `dust_puff.wav` (0.1 s, a quiet scuff), `wall_rumble.wav`
  (1.0 s, low, matching the wall's move time) and `grit_fall.wav` (0.5 s, dry patter) are synthesized by
  `tools/audio/generate_sounds.py`, accepted by the author on listening, and shipped in `assets/audio/` but played
  by nothing yet: steps 2 and 3 wire them in. The same change replaced the legacy `jump.wav` by an original synthesized
  jump, so the dust sound layers on the new jump. The approach, recipes and the way to make more sounds are in
  [SOUND_DIRECTION.md](SOUND_DIRECTION.md); the steps add no audio files. What each step still owes: the
  `game.playSounds()` guard and the sound-off behaviour (nothing plays when `playSounds()` is false). The older sounds were
  all replaced in #313; the files not synthesized are the author's own `main_menu.mp3` and hand-made `intro.wav`.
- **Since 2026-12-28 (D332) a lever's wall has neither the rumble nor the grit:** it shakes, creaks and knocks (`MechanismCues`), and the light of the
  forest carries it. The rumble, its loop and the grit below belong to the boss's lifts alone (`Level.bossLiftMove`, D174).
- **The rumble loops (feel fix, D64).** `wall_rumble.wav` is a seamless one-second loop (no fade at the edges, every component
  periodic). Since [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330) only the boss's lifts play it: it starts with `GameContext.loopSound` and stops with `stopSound`
  when they stand; `clearCameraEffects` (pause, death, retry, room change, level change)
  stops it at once, so a paused or dead game is silent. `Sound.loop(volume)` and
  `Sound.stop(id)` exist in the desktop backend and in the web (Howler) backend `HowlSound`; the loop id is kept in
  `KimeriaGame` per sound name.
- **Hooks.** Dust: in `EnvironmentFx.dustPuff`'s caller in `Player.playerJump`, beside the existing `jump` call. Rumble
  and grit: in the `Level.activateTrigger` wall branch (since D332 in `Level.bossLiftMove` only). All three sit behind `game.playSounds()` and play
  only when the effect starts, so pause (no `update`) cannot replay them.
- **Not verified.** Web playback latency of a sound that is created on its first use (`Assets.sound` is lazy), and
  that browsers play it after the start gesture; the existing `docs/PRE_RELEASE_TODO.md` already asks for a
  release-browser audio check.

#### 6. Tests (steps 1 to 3 are built: `ScreenShakeTest`, `EnvironmentFxTest`, the `AllocationBudgetTest` scenarios; the rest belong to steps 4 and 5)

- `ScreenShakeTest`: offset is zero with the option off; amplitude decays to zero at `seconds`; a
  stronger shake replaces a weaker one; deterministic across two runs; room clamp honoured.
- `EnvironmentFxTest`: a ground jump emits exactly one puff (6 particles); a ladder hop and a wall
  jump emit none; a full pool drops the oldest slot and `count()` never exceeds the capacity; the same
  seed and event sequence give identical particle positions; no `update` (pause) leaves positions
  unchanged; `clear()` (death, room rebuild) leaves no live particle; particles die by their lifetime.
- `KimeriaParticleSystemTest` addition (grit step): `KIND_GRIT` keeps its base size for the whole life, fades
  linearly to 0 and is drawn in the normal-blend pass; `KIND_GLOW` and `KIND_SMOKE` results are unchanged.
- **Allocation proof, not only array lengths.** New `AllocationBudgetTest` scenarios through the real
  `Level`: (a) a jump puff over its whole life, (b) a lever that lowers a wall: shake plus the grit burst over its
  whole life (since D332 `LeverMagicTest`'s whole pull stands for (b)). Ceilings are a few tens of bytes per frame or less, like the torch and blood ceilings after #285,
  stated in the PR with the measured value. The new code also passes `tools/check_allocations.py`.
- `WallLessonTest` additions: a lever that lowers the wall starts one shake, one grit burst and one rumble request (since [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330) one shake, one creak and one knock); a
  non-moving wall (`setActive(false)`) starts none. A jump requests one dust sound; with `playSounds()` false none is requested.
- `FallingTrapsTest` addition: the stone's impact notifies exactly once; a branch does not
  (replaced by D155: the branch's landing notifies too).
- `Decor` and vine tests: a hero walking past starts the brush animation once and it restarts only when
  finished; a standing hero or one outside the widened box starts nothing; a decor object has no
  collision block; vine sway never changes `ThornVine.lethalAt`/`everLethalIn`; an unknown `kind` fails
  the load (like the falling stone `skin`), and `tools/check_tiled_links.py` mirrors that check.
- `SettingsTest`: default on for desktop; with the platform value `reduced` the default is off; a saved value always wins in both cases; round trip; `LocalizationLayoutTest` and the catalog validation
  (new key present in all five bundles, label fits its row on the Accessibility page, D217).
- Sprite contracts: `SpriteSheetContractsTest`, `tools/sprite_layouts.py` and `validateSpriteArt` gain
  the `decor-*` and `decor-vine` sheets; the exporter and its tests gain a table for them.
- Regression guard, no new test needed: `BossCombatTest` and `RoomTest` call
  `shakeAfterBossAttack`/`clearCameraEffects`/`cameraShakeOffset`, so keeping those method names
  (delegating to the manager) leaves them untouched. The mastered-route tests (`Forest1TrapsTest`,
  `ForestCanopyTest`, `RhythmTrapsTest`, `TutorialLevelTest`) must pass unchanged, which is the proof
  that no effect touches physics.

#### 7. Order, cost and decisions

| Step | Content | Rough cost | Lands in |
| --- | --- | --- | --- |
| 1 | `EnvironmentFx` shell, `ScreenShake` (the boss shake migrates, same numbers and method names), the `SCREEN_SHAKE` option with its web default and strings, lever shake | medium | #239, independent of #285 |
| 2 | Jump dust: the dust `KimeriaParticleSystem`, the `Player.playerJump` hook and the dust sound | small (no art; the sound already exists). **Done (#285 step 5).** | #285 step 5 |
| 3 | Ceiling grit: `KIND_GRIT` in `KimeriaParticleSystem`, the grit system, the lever hook, the rumble and grit sounds, the `kimeria-particles` skill update | small (no art; the sounds already exist). **Done (#285 step 5).** | #285 step 5 |
| 4 | The one-kind `Decor` object and `decor-bush` only, with placement in all levels | medium (art plus map editing). **Done (#239 step 4).** | #239 |
| 5 | Stone-linked `HangingVine` and `decor-vine`, placement in all levels with a falling stone | medium. **Done (#239 step 5).** | #239 |

**Who lands what.** #285 step 5 is the dust and grit particle work (plan steps 2 and 3), built on the
`KimeriaParticleSystem` that #285 steps 2 to 4 already put on `main`; it adds `KIND_GRIT`. #239 owns the rest.
#239 step 1 (`ScreenShake`, the option and the strings) does not use particles, so it is independent of #285
and can land first or in parallel; steps 2 and 3 need only `EnvironmentFx` to exist (a minimal holder created in
whichever of step 1 or #285 step 5 lands first).

Each step is its own pull request; its sprites are reviewed by the author before the code that draws them.

#### Decisions (2026-11-12)

The author approved the plan with these answers:

- **Order.** Step 1 first (`EnvironmentFx` shell, `ScreenShake`, the `SCREEN_SHAKE` option and strings, the
  boss-shake migration, the lever shake); then the rest in the table's order.
- **Placement.** Decor objects and vines go in **all levels** (forest-0, forest-1, forest-2 and later levels),
  placed by hand in Tiled.
- **Motion.** Reaction only: the hero walking past, a shake, a falling stone and similar events. There is **no idle
  sway** in #239. A slow idle sway for forest trees was deferred to the parallax work; the author decided against it
  on 2026-11-25, and wind is to be shown as gusts of light through the crowns instead
  ([#593](https://github.com/jlogicgames/edgard_in_kimeria/issues/593)).
- **Decor kinds.** The bush (#239), the look-alike (#299) and the four flower kinds (`flowers`, `flower-one`, `flower-tall`, `flower-two`; D202, #840). The shrub, fern and decor mushroom were dropped
  ([#833](https://github.com/jlogicgames/edgard_in_kimeria/issues/833), section 4, "Other kinds").
- **`SCREEN_SHAKE` default.** Desktop on. Web: follows `prefers-reduced-motion: reduce` (off), else on. A saved
  choice always wins (sections 5 and 5a).
- **Sound.** Yes for the dust, the lever rumble and the falling grit (section 5b; the last two are the boss's lifts' alone since [D332](DECISIONS.md#d332-the-forest-answers-a-lever-a-wave-of-light-in-the-grass-1228-2026-12-28-amends-d62-d64-d82-d87-d124-d330)). The files were generated and
  accepted (PR 293); steps 2 and 3 only wire them in.
- **Particles.** Dust and grit are particles on `KimeriaParticleSystem` (not sprite strips); the atlas is out
  of scope ([#284](https://github.com/jlogicgames/edgard_in_kimeria/issues/284)).

## Effects from pixelfx (plan, 2026-11-16, [#396](https://github.com/jlogicgames/edgard_in_kimeria/issues/396))

The wind-up timings and particle-pool measurements of the traps and monsters in this section date from before the
warnings were halved ([D172](DECISIONS.md#d172-the-halved-warnings-are-built-and-several-answers-stop-working-617-2026-11-30-amends-d7-d11-d102-d115-d157-d169)) unless they say otherwise; the pools and their current peaks are in the
effect classes (`SpiderFx` is 64 and 112 since then, peaks 50 and 84).

A plan agreed with the author; the built effects are listed below. [patch-gg/pixelfx](https://github.com/patch-gg/pixelfx) is a library of
244 procedural pixel art effects (MIT; the notice file is `THIRD_PARTY_NOTICES.md`, started by the portal, D123: add every new effect to it).

- **Category.** Only time-varying VFX come from it (blasts, smoke, dust, sparks, splashes, slashes, flashes, shock
  waves, transitions), the same category as the torch particles in the section below. Anything that depicts a thing
  (a creature, a torch body, a boulder, a coin, an eyeball) stays an authored sprite; pixelfx is only a motion reference.
- **Route.** Default: a sprite sheet exported with its `tools/sheets.mjs`, recoloured to our palette and scaled down
  (its default frames are large, e.g. 300x240 for `small-explosion`), played as an `Animation`. Port a recipe to
  `KimeriaParticleSystem` only when the effect must react to the game. No allocation per frame, D7 warnings stay
  visible, shakes follow the reduced-motion option.

| Area | Issue | Main candidates |
| --- | --- | --- |
| Forest, existing objects | [#397](https://github.com/jlogicgames/edgard_in_kimeria/issues/397) | fireball done; bomb, stump and root blasts, stone and branch landing, spores kept as they are; falling leaves: **built** (see Falling leaves); boss strike, counter and death → [#474](https://github.com/jlogicgames/edgard_in_kimeria/issues/474) |
| Forest monsters | [#398](https://github.com/jlogicgames/edgard_in_kimeria/issues/398) | beetle: **built** (see Forest beetle, D100), with its body's crumble and burn (D101); spider: **built** (see Forest spider, D102), its bite and silk, and its climb and silk drop (D103); snail: **built** (see Forest snail, D106), its specks, gob and splat; hedgehog: **built** (see Forest hedgehog, D221), its roll-up specks, clink sparks and death poof; wolf: **built** (see Forest wolf, D115), its breath streaks, skid and bite dust, jaw glints and death poof; flying beetle: **built** (see Forest flying beetle, D145), its dive line, gathering ring and burst on `BeetleFx`; the notice is body language in each monster's own frames, no "!" pop (D100) |
| Swamp | [#399](https://github.com/jlogicgames/edgard_in_kimeria/issues/399) | the mire's surface and bubbles, splashes and ripples (its drops and bubbles are built, #782), swamp gas, the fire geyser |
| Steppe | [#400](https://github.com/jlogicgames/edgard_in_kimeria/issues/400) | wind and gust streaks, double-jump puff, arrow impact and deflection, lightning |
| Fortress | [#401](https://github.com/jlogicgames/edgard_in_kimeria/issues/401) | torch flame and light shafts, plate dust, cutters, incendiary fire |
| All worlds | [#402](https://github.com/jlogicgames/edgard_in_kimeria/issues/402) | pickup sparks and ring: **done** (see Pickup cue). The other items of #402 are not applicable or belong elsewhere: lost heart, no hearts exist (D2/D6); respawn beam, the silver thread already covers respawn (D81); the room-change ripple: **built** (D123, see Portal and ripple); level transitions belong to [#126](https://github.com/jlogicgames/edgard_in_kimeria/issues/126) (D3) |

**Portal, ripple and soft lights, built (#552, #553, #544; D123, D124; approved by the author 2026-11-22).** Three effects whose *behaviour* comes from pixelfx
(`arcane/portal`, `water/ripples`, the orb and halo lights), rebuilt on `KimeriaParticleSystem` with this game's numbers and no copied source; the licence and the Sprite Fusion
credit are in `THIRD_PARTY_NOTICES.md`. `KimeriaParticleSystem` gained `KIND_ORBIT` (a point riding an ellipse: centre, radii, start turn, sweep, radius factor from and to; additive; alpha ramps in and out over a quarter of its life each) and a render overload that scales every alpha.
- **Portal (`PortalFx`):** a violet oval on every `RoomExit`, a gated one (D206) once its lever grows it from the centre in 1 s (pixelfx's arcane ramp `481c88 6b2cc0 9a48ec c684ff ecc8ff`): a sparking rim, three arms of motes winding in, motes pulled in, a soft light on the rim and a hot spot running round with the
  spin. **Light only**, drawn behind every object and the hero, so it never hides anything and darkens nothing; the exit trigger is unchanged. 256 motes and 48 lights at most; 0.0 B/frame.
- **Level-end portal (#605, D123 extended):** the same `PortalFx` with a deep amber ramp (`7a3a10 b8611c e8892e ffc277 fff0d6`) on the final `Checkpoint` of a level without a boss; in the boss level it opens at the right end of the boss room, on the floor there, when the boss dies, where the victory walk leaves (a hero in mid-air comes down to it first). Violet means the next room, amber the end of the level; the author approved the amber on 2026-11-25. The portal is cosmetic and `Checkpoint` is unchanged.
- **Room ripple (`RoomRippleFx`):** three violet rings one after another (`shockwave.frag` through `RingPool`, 3 px wide, colour 1.87, 0.94, 3.23), 2 px motes pulled into the hero on leaving and sent out on entering, and the existing `RippleEffect` screen distortion (kept weak: it swells whatever sits at its centre); a 0.20 s clear pause before the fade; on entering, the ripple starts once the fade-in is clear, the hero appears 0.15 s into it and the world waits 0.35 s (D123, #606).
- **Soft lights (`SoftGlowFx`):** the pickup's warm light and the fairy's aqua light and target marks (D124); the PNG glows are removed.
- **Review frames:** `docs/references/pixelfx/` (`portals-forest-1.png`, `room-ripple-strip.png`, `glows-old-vs-new.png`), composed from the real effect states over the real forest backgrounds and sprites by a throwaway script (CPU approximation, not kept in the repo), uncaptioned: portals are bramble, edge, climb, ground across and two moments down; the ripple is leave over enter, with the first build's strength and timing; the glows are old, new, new 0.4 s later across.

**Forest audit (#397, author's decision 2026-11-18).** The Forest effects that already exist are kept, not replaced by pixelfx
versions: the bomb's explosion shader (`BombExplosionEffect`), the stump and root blast sheet (`ExplosiveTrap`), the falling stone's
impact (`EnvironmentFx.stoneImpact`), the boss strike's `ShockwaveEffect`, the honey fungus spores (`SporeCloud`; the false one's burst was redrawn later, D152) and the D65 blood.
The one gap was the hero's fireball, which had no trail and vanished where it stopped.

**Fireball, done (#397, approved by the author 2026-11-18).** Route: particles on `KimeriaParticleSystem` (`effects.FireballFx`, one
per `Level`), not an exported sheet, because the effect must follow the ball and react to what it hits; the ball keeps its authored
sprite. pixelfx's `fire/fireball`, `impacts/hit-spark` and `impacts/blunt-hit` were a motion, colour and timing reference only: no
code, no exported asset and no constant was copied, so no notice file is needed for it. The look, after the author's first review:

- **Warm palette only**, from the fireball sprite: pale `fdfaa0`, yellow `fde902`, orange `fc5601`, red `c50e10`. No smoke, no grey,
  no debris.
- **Hard pixels that shrink out**: trail, splash and sparks are 1 to 3 px opaque squares (`KIND_FLAME`, added for this), so nothing
  fades into olive or magenta over the sky. A trail flame's colour sets its life (pale .04 to .06 s, red .12 to .17 s), so the
  trail is short (about 50 px of flight at most) and cools from the ball outward; one flame per 2 px flown, so it looks the same at
  any frame rate.
- **Warm halo**: a steady additive `SoftDot` light under the flying ball (30 px) and one fading halo per hit (30 px, 0.2 s; 46 px,
  0.3 s on the boss; 16 px on a burn-out).
- **Where it stops**: a flame splash that rises and dies out (24 flames and 14 sparks, living 0.2 to 0.32 s) thrown back off a wall
  or on along the blow into a creature, stump, root or hive; on the boss a squashed ring of 30 flames and 22 sparks (0.3 to 0.44 s)
  over the boss's own hurt flash (a fireball the boss's orange counter sequence rejects bursts lightly, like a wall hit); at the end of its life a burn-out of 4 small rising flames. No blood (D99), no shake, the same with
  and without the elixir.
- **Impact ring** (author's addition, approved 2026-11-18): an expanding fire-coloured ring at every hit, drawn through the existing
  `shockwave.frag` with the uniforms `ShockwaveEffect` sets (the F3 debug ring), from a fixed pool of 4 ring slots (`RingPool`, owned by `FireballFx`), so
  no object is created per hit; no existing shader was edited, and there is no screen ripple (`RippleEffect`). Light hit: 0.26 s,
  20 px radius, 3 px wide; boss: 0.36 s, 36 px, 5 px; none on a burn-out. The ring ends a little before the burst's particles, so
  the two read as one blast. The shader grows the ring with a slow start, so it is fed an eased progress, `0.3 + 0.58 * (1 - (1 -
  t)^2)`: visible from the first frame of contact, fast, and stopped at 0.88 while still orange (the shader's last stretch reads
  grey over the blue sky). It is drawn additively with a warm colour intensity (4, 2.2, 0.3), because the shader's premultiplied
  output darkens the sky under normal blending. Where the shader cannot be built (`Shaders.tryLoad`) the ring is skipped.
- **Sound**: `fireball_fizzle` on a terrain hit and, at 0.6 volume, on a burn-out (SOUND_DIRECTION.md); a creature, stump or hive hit
  keeps its own sound.

**Falling leaves (#473, look approved by the author for testing 2026-11-18).** Quiet Forest ambience, particles not a sprite (the author's
choice after a capture: a tiny authored leaf stays the fallback). `effects.LeafFx`, one per `Level`, owns one `KimeriaParticleSystem` of
`KIND_LEAF`; pixelfx's `weather/falling-leaves` was a motion reference only (no code or constant copied).
- **Where.** A `Room` marker's property `leaves` (int, default 0) is how many leaves drift down that room; the author's list (2026-11-18)
  is every Forest room with trees or branches, 10 each (100 each since #1017, 2026-12-13, and every room of forest-0 and forest-1 but the bare guard cave, D209, #1023): `forest-0-wall`, `forest-1-deadfall`, `-hive`, `-tree`, `forest-2`'s
  `forest-entry`, `-fissure`, `-canopy`, `-boss`. The list may shrink after the author plays: the rooms whose trap warns by falling specks or
  a shaking branch (tree, wall, deadfall, hive, canopy) are the ones to judge. The leaves start part-way down when the room is entered and
  are cleared on every room change, death and retry (`Level.activateRoom`); they react to nothing (#239: no idle or event-driven sway of decor).
- **Never from a trap.** No leaf appears over the columns of the room's trap objects (`Level.LEAF_AVOIDED`, each object's x-range plus 24 px);
  leaves start in the top 48 px of the room, so none comes from a trap's position. A leaf may still drift across a trap column later. They
  must never hide a D7 warning or a D71 at-rest cue: judge in play.
- **Look.** 5 to 6 px on the long side, 2 to 2.4 px thick, a thin plate that flips about its long axis (width runs from edge-on to full
  every 2.2 s) and swings ±50° with its sway; falls 12 to 20 px/s with up to 8 px/s drift and a ±4 to 9 px sine sway (3.4 s); lives 9 to
  14 s, fades in and out over the first and last 12 %. Colours (D120 near palette, 2026-11-24) `2c3a28` leaf green (OKLab L 0.33, C 0.036, hue 139), `2c3d2e` cool leaf green (0.34, 0.034,
  148) and `2c3724` olive leaf green (0.32, 0.036, 132): dark real leaf colours, not grey or teal ghosts, a step lighter than the decor
  bushes (L 0.15 to 0.31) so a leaf still reads over the dark mid band. Measured with `tools/check_contrast.py`'s `oklab` and `Scene`
  (no particle tier there): each colour blended at the leaf's 0.85 alpha over every 2 px of air in the composited frame of all nine leaf
  rooms of the three maps, at the room's camera range in quarters (five positions, one for a room no wider than the view), grouped by
  the topmost layer. Mean distance: sky 0.132 to 0.137, far 0.090 to 0.100, grove 0.093 to 0.102, mid 0.159 to 0.172, all inside the
  decor body band 0.08 to 0.20 (D76); mean L step +0.02 to +0.16 (lighter than every layer behind, a quiet outline). The colours they
  replace, `526666`, `5b6f70`, `616764` (set 2026-11-18 at 0.14 to 0.17 from the flat `2c3f66`), measured 0.219 to 0.241 over sky, far and
  grove and 0.299 to 0.326 over mid, over the decor ceiling: grey ghosts lighter than the whole scenery (first look, 2026-11-18, was
  `6e8466`, `889e79`, `948f62`, dimmed by the author). `LeafFxTest.leafColoursAreDarkRealLeafGreens` pins every leaf colour to L 0.30 to
  0.36, C 0.024 to 0.036, hue 130 to 150.
  What tells a leaf from those cues: grit is grey-violet, 1 to 2 px, 70 to 110 px/s for 0.5 to 0.9 s from a trap lip; bark chips are brown,
  1 to 2 px, about 60 px/s for 0.35 to 0.6 s; leaves are green, 5 to 6 px, 12 to 20 px/s for 9 to 14 s, from the room's top.
- **Cost.** 240 slots (24 before #1017; `leaves` 100 per room, was 10), 0.0 B/frame (`AllocationBudgetTest.fallingLeavesThroughTheRealLevel`); tests `LeafFxTest`, `LeafRoomsTest`.

**Forest beetle, built (#327, #398, D100, approved by the author 2026-11-18 as a concept, and in the game in `forest-1-guard` and `forest-1-tree` the same day; it left `forest-1-tree` under #500).**
The body is an authored sprite; every effect is a particle on `KimeriaParticleSystem` (`effects.BeetleFx`, one per `Level`). pixelfx's
`explosions/grenade`, `explosions/small-explosion`, `ui/exclamation` and `spawn/poof` named the needs only: nothing was copied or exported.

**Which body moves (D291).** A body rocks only if it lies on something hard and round (a shell, a wing case, stiff spines, a
curled chitin belly), and then rolls on the low corner of that side: the beetle, flying beetle, snail, hedgehog and spider. A
soft body lies still when somebody passes, never turned, shaken or nudged: the wolf, owl, magpie, bat and both mobs. Decide
it with the lying pose.

- **Sheet** `assets/images/objects/monster-beetle.png`, ten 24×16 frames in one strip, drawn in `art/objects/monster/beetle.grid` and
  exported by `tools/forest_trap_sprites.py monster:beetle` (layout `MONSTER_SHEETS` in `tools/sprite_layouts.py`) with the moon rim:
  `crawl1`, `crawl2` (patrol and chase), `look`, `wiggle`, `crouch`, `air` (the notice: head up, antennae wiggle, a hop; `air` is drawn
  2 px up), `brace`, `bright`, `white` (the wind-up), `dead` (on its back). Feet on row 15, facing right, mirrored about the body centre.
- **Palette** (14 entries with transparency, 15 with the rim; the danger family since 2026-11-20, #236): ink `0b0814`; shell
  `4a0c22`, `86101f`, `9c2050`; rose glint `b85a80`; head `2a0612`; eye `ff6b57`; legs `9a6070` (light enough that the rim leaves them
  alone); bright frame `a8406a`, `e0a0b8`, `f4d4de` and `ffffff`; white frame `ffffff` with a pale contour `d8d6e8`. No reserved hue:
  crimson and rose, at least 0.095 from the hero's headband. Before: green-bronze `1c2616` to `9a8458`, eye `efe6c4`, legs `7a7f6a`.
  Outline at the RedMob and YellowMob spawns 0.329 to 0.515 then; over forest-1's layers and the other maps 0.320 to 0.834 after the
  recolour (0.334 before; active floor 0.28); `check_contrast.py` measures every placed `Beetle` in all ten frames.
- **Notice:** frames only, no mark over the head and no particles (D100: the "!" was rejected as not belonging in the tale).
- **Wind-up** (the shared D7 warning): a 1 px shake, `brace`/`bright` blinking from 0.2 s to 0.05 s, `white` for the last 0.12 s; 2 px
  specks (`KIND_FLAME`; a third `ffffff`, most of the rest `d8d6e8`, a few `9a97ad`) born on the rim of the burst's dome (the curve of the
  half ellipse, rx 40, ry 32 on the floor line; [D149](DECISIONS.md#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136), the 80×32 box's sides and top before) and
  drawn in to the body over 0.3 to 0.4 s, 50 a second rising to 150: the reach is read on them (denser and brighter after the look
  check of 2026-11-18, which found 30 to 90 too sparse at game scale).
- **Burst** ([D136](DECISIONS.md#d136-the-beetles-burst-is-seen-felt-and-heard-559-2026-11-24), #559; [D149](DECISIONS.md#d149-the-ground-beetles-burst-kills-in-the-dome-it-is-seen-in-618-amends-d100-d136), #618): a white additive flash lying on the floor as a half glow (`KIND_DOME`, 44 px, 0.12 s) with a 20 px core (0.07 s); a **halo** of 32 dots (`KIND_FLAME`, 4 px, white and pale) that
  run from the body to the rim of the dome that kills (rx 40, ry 32 on the floor line) in 0.16 s (a circular ring would not fit
  it); 26 white and pale droplets 1 to 3 px (`KIND_FLAME`); 14 embers (`KIND_FLAME`, 2 px, `ff6b57`, one in three white)
  and 8 shell chips (`KIND_GRIT`, `86101f` and `9c2050`, 2 to 3 px) flung to the floor; 10 grey steam puffs (`KIND_SMOKE`, 4 to 7 px, `d8d6e8`, `9a97ad`, `5b5870`) rising up to
  16 px over 0.40 to 0.60 s. Every particle is born and ends inside the dome, the droplets, embers and steam cut 2 px inside its
  rim, so its upper corners stay empty (tested). A 3.5 px, 0.25 s shake through `ScreenShake` for a hero who survives, at any distance (off with the
  Screen shake option; [D156](DECISIONS.md#d156-every-blast-the-hero-survives-shakes-the-camera-at-any-distance-448-2026-11-28-amends-d93-d136)). No shader, no `RingPool`; no new hue.
- **Death** (a fireball or a stone): it flips onto its back (`dead`, a 4 px hop over 0.2 s) and stays as a body (D101). 0.08 s after
  the hit, once the fireball's flash is spent, 12 puffs in a ring (two pale `d8d6e8` to one grey `9a97ad`, 5 to 8 px, 0.4 to
  0.55 s) and five shell chips (`KIND_GRIT`, `9c2050` and `86101f`) knocked out to the floor. The look check of 2026-11-18 found the old
  0.3 s grey poof hidden by the fireball's ring. No blood, from any weapon.
- **Body (D101):** the pose tells it from a live beetle (on its back, legs up). The active `dead` frame holds 0.3 s, then cross-fades
  over 0.6 s into `assets/images/objects/monster-beetle-body.png`. Since [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21) that sheet is the same frame in the live palette, ink and rim; before, it was the same frame recoloured in a decor-tier palette
  (`art/objects/monster/beetle-body.grid`, a dusky indigo since 2026-11-20, D108: contour `0f0d23` in its own hue, shell `13112a`,
  `16142e`, `1a1832`, glint `1e1c34`, head `110f27`, legs `18172e`; no ink, no rim). Measured by `check_contrast.py` where a beetle can
  die (D108: along its range, on its floor): outline 0.167 to 0.176, body 0.163 to 0.176, p90 chroma 0.050 (decor: at most 0.20, 0.08 to
  0.20, 0.10). Before, a dim plum `4a1842` to `66325c` measured on every floor top. Before, grey-olive `4f5452` to `7b786a`: outline 0.083 to 0.156 and body 0.104 to 0.178 over
  the flat `2c3f66`, outline 0.445 and body to 0.454 over forest-1's layers. Left as it is, the active
  `dead` frame fits neither tier (outline 0.217 to 0.379, ink down to L 0.146). It sways, rolling on the low corner of the shell (D291), which is
  reactive, like the bush's brush, not an idle loop.
  - **Crumble** (the sword or a stomp, D119; `RemainsFx` since #328, with the beetle's `BeetleFx.SHELL_CHIPS`): 16 chips (`KIND_GRIT`, 1 to 2.5 px) from inside the body to the floor in the body's
    indigos `16142e`, `0f0d23`, `1a1832` and `1e1c34` (plums, and browns and green-bronze before #236), and 5 dust puffs.
  - **Burn** (a fireball or a torch): one warm glow (`FireballFx.HALO`, 28 px), 70 flames a second in the fireball's own ramp
    (`FireballFx.RAMP`) rising 6 to 14 px, the body darkening to 15 % over 0.3 s, and a dark wisp of 4 puffs at the end.
- **Cost:** `BeetleFx` pools of 92 and 400 from measured peaks of 69 and 318 (`BeetleFxTest`; 84 and 240 from 67 and 192 before #559; 108 and 296 while the body's crumble
  and burn lived here); the body's end is the shared `RemainsFx` (pools 57 and 218 from peaks of 45 and 174, `RemainsFxTest`);
  0.1 B/frame through the real level.

**Forest spider, built (#328, #398, D102; the card, the eight-legged art and the sounds approved by the author 2026-11-19).**
The body is an authored sprite; every effect is a particle on `KimeriaParticleSystem` (`effects.SpiderFx`, one per `Level`; the body's
crumble and burn in the shared `effects.RemainsFx`). pixelfx's `melee/claw-swipe`, `impacts/hit-spark` and `spawn/poof` named the
needs only: nothing was copied or exported.

- **Sheet** `assets/images/objects/monster-spider.png`, nine 32×16 frames in one strip, drawn in `art/objects/monster/spider.grid` and
  exported by `tools/forest_trap_sprites.py monster:spider` with the moon rim: `crawl1`, `crawl2` (the skitter and the chase), `rise`,
  `tap` (the notice: up on its legs, a foreleg drumming), `crouch` (the wind-up: forelegs up, fangs open), `leap`, `bite` (fangs to the
  floor), `recover` (flattened), `dead` (on its back, legs curled up). Feet on row 15, facing right, mirrored about the body centre.
  The author's art review of 2026-11-19 asked for eight legs: every frame shows eight, each root, high knee and foot, all rooted on the
  cephalothorax and drawn behind the body, four near with pale knees and four far in a darker shade (tan, dusty rose since #236).
- **Palette** (12 colours, 13 with the rim; the danger family since 2026-11-20, #236): ink `0b0814`; abdomen `4a0c22`, `86101f`,
  `9c2050` with a rose chevron `b85a80`; head `6a0e1e`, `86101f`; eyes `ff6b57`; fangs `e8e0cc`; near legs `b07c8c`, knees `d8b0c0`;
  far legs `8e5a6a` (all legs light enough that the rim leaves them alone, and off the hero's tan). Before: plum `22141e` to `6e4656`,
  an ochre chevron `c89a4a`, eyes `f0e2a8`, tan legs `c09670`, `e8c894`, `9c7a5c`. Outline at the RedMob, YellowMob and beetle spawns
  0.300 (`recover`) to 0.331 (`crouch`) then; over forest-1's layers and the other maps 0.415 to 0.587 after the recolour (0.470 to
  0.639 before; active floor 0.28); `check_contrast.py` measures every placed `Spider` in all nine frames.
- **Notice:** frames only, no mark and no particles (D100).
- **Wind-up** (the D7 warning, `BITE_WARNING_SECONDS`): the `crouch` frame drawn 1 px back from the hero, and 1 px silk glints
  (`KIND_FLAME`, half `ffffff`, half `d8d6e8`, 0.22 to 0.32 s), 60 a second, born on the floor line between the fangs and the locked
  landing spot and running to it, so the reach is read on them, as the beetle's specks show its blast.
- **Leap:** a silk line, one pale 1 px dot (`KIND_GRIT`, 0.3 s) per 2 px flown, left in the air behind the abdomen.
- **Bite** (hit or miss, D93): two white fang glints (`SoftDot`, 7 px, 0.1 s) 2 px either side of the fangs and four dust puffs
  (`KIND_SMOKE`, a brown and `9a97ad`) at its feet.
- **Death** (any weapon): it flips onto its back and stays as a body (D101); 0.08 s after the hit, 12 puffs in a ring (pale and grey, as
  the beetle's) and four leg flecks (`b07c8c` and `86101f`) to the floor. The sword's kill adds the light spray of D65; fire and stones none (D99).
- **Body (D101):** `assets/images/objects/monster-spider-body.png`, the `dead` frame in the live palette, ink and moon rim since [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21); before, recoloured in a decor-tier palette
  (`art/objects/monster/spider-body.grid`, a dark dried umber since 2026-11-20, D108: contour `1e0600` in its own hue, abdomen `220800`,
  `270b00`, `2d1001`, head `2a0e00`, `2f1202`, fangs `341b0c`, legs `2a1103`, `2f1608`, `270e01`; no ink, no rim). Measured by
  `BODY_SWEEP` where a spider can die (D108: its floor legs and the pounce's reach up to the first solid, #594, its walls and threads dropped to the floor below):
  outline 0.038 to 0.181, body 0.097 to 0.177, p90 chroma 0.055 (decor: at most 0.20). A cool plum cannot clear the blue night forest
  behind the forest-1 ledges by 0.08; the warm umber does. Before, a dim plum `4a1842` to `66325c`. Before, plum-grey `58505a` to `7c7676`: outline 0.075 to
  0.184 and body 0.110 to 0.174 over the flat `2c3f66`, outline 0.474 and body to 0.459 over forest-1's layers. The pose differs from its closest live frame (`recover`)
  in 48.3 % of the silhouette (`RemainsTest`, floor 25 %). It sways on the low corner of its belly (D291); its crumble chips
  are the body's umbers `270b00`, `2a1103`, `2f1202` and `341b0c` (`SpiderFx.SPIDER_CHIPS`; plums, and plum and leg tans before #236).
- **Cost:** `SpiderFx` pools of 64 and 112 (104 before D172) from measured peaks of 50 and 84 (`SpiderFxTest`: three spiders winding up at the assist's
  0.5 s, leaping and biting while three others die); 0.0 B/frame through the real level.

**Forest spider on walls and on its thread (#483, D103; the card approved by the author 2026-11-19, the wall poses drawn at the
author's request rather than turned).** Previews: `build/spider-capture/` (not shipped).

- **Wall sheet** `assets/images/objects/monster-spider-wall.png`, three 16×32 frames in `art/objects/monster/spider-wall.grid`
  (`tools/forest_trap_sprites.py monster:spider-wall`, with the moon rim), same 12 colours: `wall1`, `wall2` (the climb: the legs spread
  up and down the face, knees out away from it, feet on it above the head and below the abdomen, the body close to the wall with its
  belly dark against it and the chevron down its back), `walltap` (the notice on a wall: risen 1 px off the face, a foreleg
  drumming in the air). Drawn head up with the wall on the right; the game mirrors it for a wall on the left and flips it for a head
  going down. The turned floor frames of Phase 1 fanned every leg to one side like a comb and did not read as clinging.
- **Hanging frames** in the floor strip: `hang` (head down, legs splayed) and `hangwind` (the drop's wind-up and the drop: legs drawn
  in, fangs spread), drawn upright and mirrored about the thread, their far legs in a lighter shade (`b08c68` tan, `9a6070` rose since #236). The floor sheet has 14 colours, 15 with the rim: the
  hanging frames' far legs and the silk's glint `f0e2a8`, its own entry since the eyes left that pale (#236). `silk`: the thread's 1×4
  tile (`e8e0cc` with one `f0e2a8` texel, unchanged), repeated down the thread every frame; the last few
  pixels are drawn one texel at a time, so nothing is allocated.
- **Effects** (`SpiderFx`): drop wind-up glints (the floor glints turned vertical, 60 a second, down the column to the thread's
  end); shed specks (one pale 1 px `KIND_GRIT` per 6 px of thread paid out, 0.35 s); the snap (five specks drifting down the broken
  thread, 0.35 to 0.55 s); the stub of a snapped thread fades over 0.4 s. The bite at the thread's end reuses the floor bite.
- **Contrast** (the `check_contrast.py` metrics; the gate measures a placed route in every pose, `spider_parts`): wall frames on
  every face of a static solid at least 32 px tall in the three maps, both sides, both ways up: outline 0.198 to 0.415, at least
  0.28 on 63 of 65 faces; forest-2 x 16 and x 1296 are too dark beside it, so a route there fails (the placement rule). Hanging
  frames at every lip with a floor 48 to 112 px below: 0.311 to 0.391. The thread: 0.537 to 0.549. The body differs from `hang`
  in 68.5 % and from `hangwind` in 64.6 % of the silhouette (`RemainsTest`).
- **Cost:** the drop's worst case peaks at 50 soft and 69 hard, inside the same pools; 0.0 to 0.1 B/frame for the drop and 0.2 for
  the climb through the real level (`AllocationBudgetTest`).

**Forest snail, built (#329, #398, [D106](DECISIONS.md#d106-the-forest-snail-it-looks-ahead-holds-a-line-and-spits-a-slow-gob-cross-its-ground-in-the-reload-329-240-398); the card approved by the author 2026-11-19, the shell toned down at the
author's request).** The body and the gob are authored sprites; every effect is a particle on `KimeriaParticleSystem`
(`effects.SnailFx`, one per `Level`; the body's crumble and burn in `effects.RemainsFx`). Concept previews: `build/snail-capture/`
(not shipped).

- **Sheet** `assets/images/objects/monster-snail.png`, eight 24×16 frames and a ninth cell in one strip, drawn in
  `art/objects/monster/snail.grid` and exported by `tools/forest_trap_sprites.py monster:snail` with the moon rim: `crawl1`,
  `crawl2` (the crawl), `look`, `blink` (the notice: stalks shot up, then pulled in), `draw` (the wind-up: reared back, neck
  tall, throat swollen, shell tipped back), `spit` (thrust forward, low and long, mouth open), `rest` (the reload: head low,
  stalks half in), `dead` (the empty shell rolled onto its back, its mouth open upward). The ninth cell, `gob`, holds the gob's
  two 8×8 wobble frames at its top-left (`fly1` at x 0, `fly2` at x 8). Sole on row 15, facing right, mirrored about the body
  centre (x 11).
- **Palette** (13 colours, 14 with the rim; the danger family since 2026-11-20, #236): ink `0b0814`; shell groove `4a0c22`, whorls
  `86101f`, `9c2050`, rose highlight `c87896`, the shell's lip `b85a80`; foot and neck `9a6070`, `b07c8c`; eye tips `ff6b57`; mouth
  `2a0612`; the gob `86101f`, `c87896`, `f4d4de` (a crimson slime, away from the fireball's gold). No reserved hue. Before: chestnut
  `4a2a20` to `b89a78`, lip `a07656`, foot `8c7c6e`, `a89a8a`, eyes `d8d0c0`, the gob olive `6c6a3e`, `b8b886`, `f2f2dc`.
- **Loudness.** The first concept (orange shell, full ink contour) measured 0.41 to 0.44 and read big and icon-like beside the
  spider. Now the shell's ink contour, and so its moon rim, covers only its top two rows; below them the shell's edge is its own
  light lip, and the foot and neck keep their own colour as their edge. Outline at the 23 RedMob, YellowMob, beetle and
  spider spawns, both facings: 0.302 (`look`) to 0.339 (`draw`), the spider's band (active floor 0.28; without any rim 0.222); over
  forest-1's layers along its range 0.467 after the recolour (0.493 before).
- **The gob** (8×8, a pale core, a crimson rim (olive before #236), an ink edge, rimmed): 0.298 to 0.504 every 8 px along 176 px (as measured then; since D166 the line is 227 px and `check_contrast.py`, which reads `Snail.GOB_RANGE`, measures the gob's outline at 0.525 at its worst, 2026-11-29)
  of line either side of each spawn; over forest-1's layers along every firing line 0.578 after the recolour (0.582 before). The gate measures a placed snail along its range and the gob along every firing line (`snail_parts`).
- **Notice:** frames only, no mark and no particles (D100).
- **Wind-up** (the D7 warning, `DEFAULT_WARNING_SECONDS`): the `draw` frame; a glow swelling at the mouth (`KIND_GLOW`, 1 to 3 px,
  `f4d4de`, 30 a second); 1 px specks (`KIND_FLAME`, half white, half `c87896`, 0.25 to 0.4 s), 40 a second, born along the firing
  line at the gob's height and drawn into the mouth, so the reach and the height are read on them.
- **Flight and splat** (D93): a 1 px drip (`KIND_GRIT`, `c87896`) every 12 px flown, falling to the floor; where the gob ends,
  seven droplets thrown back and up (1 to 2 px, the gob's three colours, 0.2 to 0.3 s) and a 4 px smear (along the floor, or
  down a wall face) that fades in 0.4 s. Fire takes a gob with a puff of five pale and grey smoke dots rising, then the splat.
- **Death** (any weapon): it rolls onto its back (a 3 px hop) and stays as a body (D101); 0.08 s after the hit, 12 puffs in a ring
  and four shell and foot chips to the floor. The sword's kill adds the light spray of D65; fire and stones none (D99).
- **Body (D101):** `assets/images/objects/monster-snail-body.png`, the `dead` frame in the live palette, ink and moon rim since [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21); before, recoloured in a decor-tier palette
  (`art/objects/monster/snail-body.grid`, a dark dried umber since 2026-11-20, D108: contour `1e0600` in its own hue, groove `250900`,
  whorls `2a0e00`, `301302`, highlight `341b0c`, lip `270d00`, mouth `170400`; no ink, no rim). Measured by `BODY_SWEEP` where a snail
  can die (D108: along its range, on its floor): outline 0.043 to 0.181, body 0.099 to 0.173, p90 chroma 0.055 (decor: at most 0.20).
  Before, a dim plum `4a1842` to `66325c`. Before, grey-brown `4c403c` to `988a7a`: outline 0.091 to 0.157 and body 0.100 to 0.181 over the
  flat `2c3f66`, outline 0.432 and body to 0.441 over forest-1's layers. The pose differs from its closest live frame (`draw`) in
  49.3 % of the silhouette (`RemainsTest`, floor 25 %). It sways on the low corner of its shell (D291); its crumble
  chips are the body's umbers (`SnailFx.SNAIL_CHIPS`; plums, and shell browns, cream and foot before #236), the death's chips the live shell
  and foot.
- **Cost:** `SnailFx` pools of 64 and 112 from measured peaks of 51 and 84 (`SnailFxTest`: three snails winding up at the
  assist's 1.2 s, their gobs flying their range and splatting, a gob steamed and three snails dying); 0.1 to 0.2 B/frame through the
  real level (`AllocationBudgetTest.snailThroughTheRealLevel`).

**Forest hedgehog, built (#950, [D221](DECISIONS.md#d221-six-new-forest-threats-2026-12-11-details-d219); the card approved by the author 2026-12-11).** The
hedgehog and its body are authored sprites; every effect is a particle on `KimeriaParticleSystem` (`effects.HedgehogFx`, one per
`Level`; the body's crumble and burn in `effects.RemainsFx`).

- **Sheet** `assets/images/objects/monster-hedgehog.png`, thirteen 24×16 frames in one strip, drawn in `art/objects/monster/hedgehog.grid`
  and exported by `tools/forest_trap_sprites.py monster:hedgehog` with the moon rim (top edges only): `walk1`, `walk2`, `look`, `huff`,
  `curl1`, `curl2`, `ball1`, `ball2`, `open1`, `open2`, `sniff1`, `sniff2`, `dead`. Readability is the point (D71): the soft side is a low
  dark-plum beast with an ear, an eye, a pale bare snout and flat jagged spines; rolled up it is a bright crimson ball with long
  pale-tipped spines (the danger family, #236). The roll-up and unroll frames show the change; the sniff frames put the snout out.
- **Body (D101)** `assets/images/objects/monster-hedgehog-body.png`, the `dead` frame (on its back, spines down, four paws up) in the live
  palette and rim (D117). Contrast: `Hedgehog` is measured along its range in every frame and `Hedgehog:body` by `BODY_SWEEP` wherever a
  hedgehog is placed (`check_contrast.py`, `hedgehog_parts`); the least measured over its placements in `forest-3` is outline 0.43 live and 0.52 for the body.
- **Effects** (`HedgehogFx`): the roll-up specks rise from inside the ball's rim over the whole warning; a clink throws five pale
  sparks away from the blade; the death is a pale poof with four chips (D7, D93). 1 px squares and soft dots, at most 0.55 s.
- **Cost:** `HedgehogFx` pools of 40 and 80 from measured peaks of 30 and 57 (`HedgehogFxTest`); 0.1 B/frame through the real level
  (`AllocationBudgetTest.hedgehogThroughTheRealLevel`).

#### Dripping stalactite (#1166, D313)

A cave thing, lit from up and right: `trap-dripstone` 16×24 in the cave rock's blue-greys with a bead in the danger family's
colours (`full`, `swell`, `ripe`, `empty`), its drop `trap-drip` 10×10 (`run`, `fall`), the lit wet groove `trap-drip-groove`
16×4 tiled under the ceiling and the fading `trap-drip-stain` 24×4. All typed by hand (D21); the growth and the drop wear the
moon rim as the other traps. Effects: `effects.DripFx`. The cave with it was seen and accepted by the author on a macOS desktop build, 2026-12-22 ([PLAYTEST_11.md](PLAYTEST_11.md)); web and phone are not checked ([#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368)).

#### Magpie (#949, D221)

A black-and-white bird in the night palette: back and wings dark blue-violet (`2a2250`, sheen `40377c`), belly and shoulder patch
`f4f0ff` and `c8c4e8`, a long tail trailing left, and the danger family's eye `ff6b57` as its one hot pixel; the pine cone is
`5a1e14`, `9a3a1c`. Moon rim on top edges only (D176).

- **Sheet** `assets/images/objects/monster-magpie.png`, thirteen 32x24 cells in one strip, drawn in `art/objects/monster/magpie.grid`
  and exported by `tools/forest_trap_sprites.py monster:magpie`: `hold`, `toss1`, `toss2`, `catch` (the play: the cone is held in the beak, flicked up, and in `toss2` the code draws the one in the air), `cock`,
  `call` (the notice) and `rear` (the wind-up) with the cone in the beak, `throw`, `empty1`, `empty2` (the reload, the beak empty), `fall`, `dead` (on its back, legs up); cell 12 is the cone (two
  10x10 tumble frames at its top-left). The shadow at the cone's spot is not on the sheet: it is the falling stone's `trap-shadow` ([D245](DECISIONS.md#d245-the-magpies-cone-falls-under-the-falling-stones-shadow-2026-12-11-amends-d221-d240), lying on the floor since D323).
- **Bough** `assets/images/objects/trap-magpie-bough.png`, 48x10, `art/objects/forest-traps/magpie-bough.grid`: a bark bough whose
  root is a dark bark collar (keys `1246`, kept out of the rim) over a trunk (D122), mirrored for a trunk on the right. It is its own
  entity (`MagpieBough`) and stays when the bird is gone.
- **Body (D101):** `assets/images/objects/monster-magpie-body.png`, the `dead` frame (lying with its wings open) in the live palette,
  ink and moon rim (D117).
- **Effects** `effects.MagpieFx` (soft 72, hard 144): sparks shed along the cone, scales and dust at the burst, steam and scales
  where fire or a blade takes the cone, a poof and feathers at the bird's death; all particles on `KimeriaParticleSystem`.

#### Snare (#956, D251)

A young tree in the forest's bark browns (`4a2e1c`, `8a5a30`, `b88a50`, a few leaf-green tufts `3f5a1e`, `7a9a3a` on the bough) bent in a bow, a taut pale cord (`e6dcb8`, `a89c78`) from its tip and a loop of the same cord on the floor: the pale rope is the lightest thing on the floor, so it is not scenery. Moon rim on the tree's top edges only (D176).

- **Sheets** (hand-typed grids in `art/objects/forest-traps/`, exported by `tools/forest_trap_sprites.py`): `trap-snare` 40x48 (`rest`), `trap-snare-tree` 24x120 x 2 (`whip`, `up`: the tree springing, tip 72 and 114 px up), `trap-snare-ring` 12x6, `trap-snare-stub` 12x22 x 2 (`loop`, `cut`: the empty or cut cord's end hanging from the tip) and `trap-snare-cord` 6x1 x 2 (`cord`, `fray`; stretched, never scaled in art). A right bend is the mirror.
- **Contrast** (D76, active tier) over the flat `2c3f66`: rest 0.398, whip 0.331, up 0.318, ring 0.429, loop 0.396, cut 0.441 (the floor is 0.28); `tools/check_contrast.py` measures them at the placed snares.
- **The hanging hero:** row 14 of `hero-right.png` and `hero-left.png` (`hang`, two frames), built by `tools/hero_knight_clips.py` from the pack's fall frames (legs dangling, arms up), upright, never painted by code. The two frames are alike, so the sway is not in the art ([#956](https://github.com/jlogicgames/edgard_in_kimeria/issues/956)): once the lift ends, the whole drawn hero, his ring and the thing in his hand swing 2 px to each side of the loop's middle, one full swing in 1.4 s, first away from the tree's root, in whole pixels; the cord stays tied to the tip and leans after him in 1 px steps. Only the picture swings, his box stays. The ring is drawn round his chest and the cord from the tip to it behind his head.
- **Check:** `docs/references/forest-traps/snare-in-place-preview.png` at 4x over `2c3f66`: at rest with the hero beside it, hanging, and after the cut; the contact sheets are `snare-preview.png` and its siblings.

#### Bramble chase (#957, D252)

A wall of thorns that will come, never a green hedge: thick violet-brown canes (`4e2a48`, `2e1830`, light `7a4a66`) reaching out of an almost black thicket, crimson at their ends (`a8285e`, `6e1650`, the creeping bramble's magenta gone dark), with big bone thorns and hooked bone tips (`efe6c4`, `a89c78`), all pointing the way it comes.

- **Sheets** (hand-typed grids in `art/objects/forest-traps/`, exported by `tools/forest_trap_sprites.py`): `trap-chase-cane` 48x24 x 10 (four canes; the same four with tips and thorns gone pale, the warning; `lash` and `stem`, a resting cane and what it runs back into), `trap-chase-inner` 48x24 x 5 (the four canes dim, and `fill`, the opaque dark), `trap-chase-earth` 48x10 (the torn ground and its ridge).
- **Built of rows:** a cane every 15 px in two layers, shifted and set back 0 to 4 px by a fixed pattern and heaving 0 to 2 px, so the front reads as a tangle and not as a comb; behind it the dim canes over the fill, so the eye stays on the front.
- **Moon rim** on the canes' and the earth's top edges only (D176); none inside the thicket, where no light falls, nor on the canes' roots (ink `0b0813`, `RIM_KEEP`).
- **Contrast** (D76, active tier) over the flat `2c3f66`, outline: canes 0.296, 0.303, 0.298, 0.315, pale the same; the torn earth 0.345. `tools/check_contrast.py` measures them at a placed wall.
- **Check:** `docs/references/forest-traps/bramble-chase-in-place-preview.png` at 4x: at rest, in the warning, coming; the sheet at 6x is `bramble-chase-preview.png`.

#### Owl (#955, D250)

A grey-violet night owl in the forest palette: back and wings dark blue-violet (`3a2c4a`, `5c4a6e`), a pale breast (`b4a488`, shade `8c7c6c`), a face disc `6a5a7c`, a bill and talons in amber (`f0b92e`, `d08a3a`), and the eyes pale yellow (`fff3a8`) as the brightest pixels of the room. Moon rim on top edges only (D176).

- **Sheet** `assets/images/objects/monster-owl.png`, ten 32x32 cells in one strip, drawn in `art/objects/monster/owl.grid` and exported by `tools/forest_trap_sprites.py monster:owl`: `shut`, `lids`, `open` (front view, mirrored), `look_shut`, `look_lids`, `look_open` (the head turned to the hero), `dive1`, `dive2`, `fall`, `dead`.
- **Bough** `assets/images/objects/trap-owl-bough.png`, 48x10, `art/objects/forest-traps/owl-bough.grid`: as the magpie's, a bark collar over a trunk (D122), its own entity (`OwlBough`).
- **Body (D101):** `assets/images/objects/monster-owl-body.png`, the `dead` frame (lying, one wing spread, eyes shut), live palette, ink and moon rim (D117); its silhouette differs from every live frame by at least a quarter (`RemainsTest`).
- **Effects** `effects.OwlFx` (soft 72, hard 160; measured peaks 48 and 96 in `OwlFxTest`): feathers shed along the dive, a ring of feathers at the leap, a poof and feathers at its death; all on `KimeriaParticleSystem`.

#### Watching crystal (#1165, D311)

The caves' watcher, where no owl lives: three long pointed shards growing from a ledge of rock, in the danger family (dark crimson `2a0612` to `9c2050`, pale rose `b85a80`, `c87896`, ember `ff6b57`), light from up and right. An ember point in its heart never goes out.

- **Sheets** (hand-typed grids in `art/objects/forest-traps/`): `assets/images/objects/trap-crystal.png`, six 32x32 cells from `crystal.grid` (`dark`, `kindle`, `rise`, `lit`, `shot`, `broken`), and `trap-crystal-splinter.png`, two 8x3 cells from `crystal-splinter.grid` (`splinter`, turned along its flight, and `glint`).
- **Light:** it climbs from the root (`kindle`, `rise`) through the warning and drains back the same way in 0.2 s when the clock turns it dark.
- **Contrast** (D76, active tier): outline 0.291 at worst in `forest-scar-den`, over its own back wall (D312), against the floor of 0.28 (`check_contrast.py`).
- **Effects:** ember and rose chips on `KimeriaParticleSystem` where the splinter or the crystal breaks.
- **Previews:** `docs/references/forest-traps/crystal-preview.png`, `crystal-splinter-preview.png`.
- **Seen (2026-12-22):** an agent looked in the web build at 1280x720 and at 844x390 (phone landscape), with a scripted hero and the cave's hazards stripped for most frames: the dark crystal reads on both ledges, and the lighting, lit and draining states, the glint with its chime's moment, a standing hero left alone, a moving one shot and a splinter breaking on a bramble post all showed. Noted: the drain reads as "goes out", the glint and the burst chips are very small, and at 16:9 the two crystals are never on screen together. Not checked when #1165 closed: a person playing, a real desktop build and phone, the sounds by ear, and the fireball, the sword and the longer warnings in the browser. Since then the author saw and accepted the cave on a macOS desktop build (2026-12-22, [PLAYTEST_11.md](PLAYTEST_11.md)); the author listened to the sounds and likes them (2026-12-23); the web and phone play and the browser checks stay in [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

**Forest wolf, built (#331, #398, [D115](DECISIONS.md#d115-the-forest-wolf-it-sees-far-outruns-the-hero-and-lunges-along-a-line-jump-it-then-strike-331-240-398); the art approved by the author 2026-11-21, with the author's edits to `dead` and `bay`).** The body is an authored sprite; every
effect is a particle on `KimeriaParticleSystem` (`effects.WolfFx`, one per `Level`; the body's crumble and burn in `effects.RemainsFx`).
Concept sheet: `docs/references/forest-traps/monster-wolf-concept.png` (every frame and the body at 4× over forest-2's blue night forest,
not game art); the exporter's contact sheets are `monster-wolf-preview.png` and `monster-wolf-body-preview.png` beside it.

- **Sheet** `assets/images/objects/monster-wolf.png`, twenty 48×24 frames in one strip (960×24), drawn in
  `art/objects/monster/wolf.grid` and exported by `tools/forest_trap_sprites.py monster:wolf`: `stand` (idle), `trot1`, `trot2` (the
  patrol; `trot1`, head carried lowest, is the sniff), `alert` (the notice: head snapped up, ears pricked, tail stiff), `hackle` (front
  dropped, shoulders raised in a bristled ridge of spiky texels), `scrape` (the hackle with a forepaw drawn back), `run1` to `run4` (the
  four-beat gallop: gathered, extended and two between, tail streaming straight out, ears back), `skid` (braced on stiff forelegs, rump
  dropped, head turned back), `crouch` (the wind-up: front pressed low, rump and tail high, jaws open, fangs bared), `lunge` (stretched
  flat out and low, forelegs reaching under the open jaws), `bite` (landed, head down, jaws shut), `shake` (the recovery: head down and
  turned away, ears askew), `bay` (half-sitting, haunches low, forelegs straight, open muzzle raised to the sky, ears up), `dead` (lying
  flat on its side along the floor, forelegs stretched forward under its flat head, hind legs back, tail limp: the author said a wolf
  does not lie with its paws up, as the first drawing did and read as a beetle or a log). Drawn about 20 px tall and 38 px long; feet on
  row 23, facing right, mirrored about the body centre (x 23). Every harmful moment has its own silhouette (`crouch`, `lunge`, `bite`);
  the harmless pauses turn the head away (`shake`) or point the muzzle at the sky (`bay`). A bayed wolf stepping to keep its distance
  from a perch (D165) shows `trot1` and `trot2`.
- **The develop's frames** (D158, [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525), 2026-11-28; composed from
  the approved frames; the author approved them on 2026-11-28 from an enlarged frame sheet and ruled that enough, without a
  separate look in play, [#525](https://github.com/jlogicgames/edgard_in_kimeria/issues/525)): `read` (standing hindquarters,
  head and muzzle raised after a jumping hero, jaws shut), `coil` (haunches dropped, chest and head up: the jump bite's and the
  leap's tell, and the flinch), `leap` (the lunge's stretched body tipped up toward the jaws: the jump bite and the leap). A
  bite in the air keeps the `leap` frame: the shut-jawed `bite` measured outline 0.258 against the sky 64 px up (active floor
  0.28), and so does the fall after it: until it lands the recovery keeps `leap`, as the standing `shake` stood on nothing
  (author, 2026-11-29). `check_contrast.py` measures the wolf along its range or legs, and `leap` off the floor (`Wolf` 0.331,
  `Wolf:leap` 0.308 at worst over the shipped maps). Effects: pale 2 px marks where a read jump will land, 1 px glints along a
  jump bite's arc, two jaw glints for a bite in the air.
- **Palette** (11 colours, 12 with the rim; the danger family, #236): ink `0b0814`; pelt `2a0612`, `4a0c22`, `86101f`; rose lights
  `9c2050`, `b85a80`, `c87896`; legs `9a6070`, `b07c8c`; eyes `ff6b57`; fangs `e8e0cc`. A grey or brown wolf would sink into the blue
  night forest or read as decor.
- **Loudness.** With the full moon rim (up, left, right) the 38 px body measured outline 0.52 to 0.74, far louder than the other
  danger-family monsters. It is rimmed from above only (as the fairy, and since D176 every monster: its back and head take the rim, its sides and legs
  keep their ink): outline at the 15 RedMob, YellowMob, beetle, spider and snail spawns of the three maps, both facings, every steady
  camera: 0.315 (`alert`) to 0.367 (`shake`) for the live poses at worst, 0.388 (`bay`) and 0.425 (`dead`) (active floor 0.28; the
  spider 0.300 to 0.331, the snail 0.302 to 0.339). Placed in `forest-glade` (#331) and measured over its range by `check_contrast.py`:
  live frames 0.411 to 0.542, body (decor, ceiling 0.20) 0.152 to 0.197.
- **Notice:** frames only, no mark and no particles (D100). **Wind-up** (the D7 warning, `BITE_WARNING_SECONDS`): the `crouch` frame,
  drawn 1 px back from the hero; 1 px breath streaks (`KIND_FLAME`, half white, half `d8d6e8`, 0.22 to 0.32 s), 60 a second, born along
  its floor line between the jaws and the end of the line its lunge will cover (traced at the commit) and running to that end.
- **Skid and bite** (D93): a puff of floor dust, thrown back, under the brake and at the commit; at the bite two white jaw glints
  (`KIND_GLOW`, 7 px, 0.1 s) and four dust puffs at its feet, hit or miss.
- **Death** (any weapon): it drops onto its side (a 3 px hop) and stays as a body (D101); 0.08 s after the hit, 12 puffs in a ring and
  four fur flecks (`86101f`, `b07c8c`) to the floor. The sword's kill adds the light spray of D65; fire and stones none (D99).
- **Body (D101):** `assets/images/objects/monster-wolf-body.png`, the `dead` frame in the live palette, ink and moon rim since [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21); before, recoloured in a decor-tier palette
  (`art/objects/monster/wolf-body.grid`, the dried umber of the spider's and the snail's bodies: contour `1e0600`, shade `250a00`,
  coat `2d1001`, flank `2f1202`, belly and fang `341b0c`, legs `2a1103`, `2f1608`; no ink, no rim). Measured by `BODY_SWEEP` where a wolf
  can die (along its range, widened by the lunge's reach over floor up to the first solid, #594, as the body slides on when it is killed in the lunge): outline
  0.068 to 0.184, body 0.101 to 0.185, p90 chroma 0.055 (decor: at most 0.20; 0.20 to 0.204 only where the 48 px body overhangs a
  lit block beside the snail's narrow range at forest-1 x 1576, where no wolf can lie). The pose differs from its closest live frame (`bay`),
  either way round, in 52.5 % of the silhouette (`RemainsTest`, floor 25 %); `bay` differs from `alert` in 50.1 %. Soft: nobody
  passing moves it (D291; until then a 1 px twitch for 0.3 s); its crumble chips are the body's four umbers
  (`WolfFx.WOLF_CHIPS`).
- **Cost:** `WolfFx` pools of 64 and 72 from measured peaks of 50 and 55 (`WolfFxTest`: three wolves braking and winding up at the
  assist's 0.75 s, then biting, while three others die); 0.2 to 0.6 B/frame through the real level before the floor re-check, 0.0 in one run after it
  (`AllocationBudgetTest.wolfThroughTheRealLevel`).

**Forest flying beetle, built (#330, #398, [D145](DECISIONS.md#d145-the-forest-flying-beetle-it-hovers-hears-draws-its-dive-and-bursts-on-the-spot-where-the-hero-stood-330-240-398); the card and the redrawn sprites approved by the author 2026-11-26; placed in `forest-roost`, [#330](https://github.com/jlogicgames/edgard_in_kimeria/issues/330)).** The body is an authored sprite; every effect is a particle on `KimeriaParticleSystem`, shared with
the ground beetle (`effects.BeetleFx`).

- **Reference** (the author, 2026-11-26): photos of beetles in flight; the side view with one cover raised upright and the
  hindwing swept up behind it, and the spread views for the covers, the veins and the segmented underside. A first drawing with
  scalloped bat-like wings on a domed shell was rejected.
- **Sheet** `assets/images/objects/monster-flying-beetle.png`, ten 40×32 frames, drawn in `art/objects/monster/flying-beetle.grid`
  and exported by `tools/forest_trap_sprites.py monster:flying-beetle` with the moon rim: `fly1`, `fly2`, `fly3` (hindwing up,
  level, down; played 1 2 3 2), `clap`, `tip` (the notice), `brace`, `bright`, `white` (the wind-up), `dive`, `dead`. Side view,
  facing right: two wing covers lifted apart (one upright, one along the back), a long hindwing with veins, a segmented belly, a
  glossy thorax, the head with a glowing eye, clubbed antennae and jointed legs. It reads apart from the `Bat` (a flat front
  view of two wings) by the covers, the antennae and the legs.
- **Palette** (15 entries with transparency, 16 with the rim): the ground beetle's colours plus one new one, the wing membrane
  `bc98a8`, veined in the legs' `9a6070`, with pale glints in its `f4d4de`. The photos are brown; the danger family keeps it crimson. No reserved hue.
- **Wind-up:** the ground beetle's shake, blink and white frame; 2 px specks run down the dive line (60 a second) and others
  are drawn in to the body from a ring 28 to 32 px round it ([D147](DECISIONS.md#d147-the-flying-beetle-gathers-its-blast-round-itself-and-bursts-up-off-the-ground-330-amends-d145)).
- **Burst:** `BeetleFx.burstAt`: where a surface cuts the blast, a half dome lying on it (half-glow flash and core, `KIND_DOME`,
  the half-ellipse halo rx 40, ry 32; spray, embers, chips and steam all flying up from it); in the air the flash and a whole
  oval halo (rx 40, ry 24).
- **Body (D101):** on its back, belly up, legs in the air, one wing spread flat along the floor (`monster-flying-beetle-body.png`, the live
  palette, D117). Placed in `forest-roost` and measured along its route and dive ends
  by `check_contrast.py`: live outline 0.283 to 0.834 ([D211](DECISIONS.md#d211-flying-monsters-are-measured-over-their-whole-route-2026-12-07-amends-d176)), body outline 0.331 to 0.514 (active floor 0.28). These are the figures of the room as placed; since [#1004](https://github.com/jlogicgames/edgard_in_kimeria/issues/1004) widened it ([D310](DECISIONS.md#d310-forest-roost-grows-by-192-px-and-the-thorn-root-counts-as-a-threat-of-a-chain-1004-2026-12-18-amends-d271), `backdropx` 1952) the live outline there is 0.282 at worst.

**Forest mosquito swarm, built (#645, [D151](DECISIONS.md#d151-the-forest-mosquito-swarm-it-flies-like-the-bat-the-sword-only-scatters-it-and-a-stomp-kills-the-hero-645-240); the card approved by the author
2026-11-27; redrawn as dots after the author's playtest the same day; the dots accepted by the author in the game 2026-11-28, #645).**

- **Sheet** `assets/images/objects/monster-mosquito.png`, six 2×1 frames, each a dot of 1 or 2 px: `dark1` (a pale wing and an
  ink body), `dark2` (the wing alone), `fed1` and `fed2` (the same with a rose body), `dead` (one dim pixel), `ember` (two
  burning pixels); drawn in `art/objects/monster/mosquito.grid` and exported by `tools/forest_trap_sprites.py monster:mosquito`;
  no moon rim (the pale pixels carry the contrast).
- **The cloud** is twenty-eight of them in a 22×18 oval, half of them mirrored, flickering 20 times a second, each flying
  freely over the whole cloud on its own slow path, about 6 px/s. No dot keeps to the rim: the author's playtest (2026-11-27)
  read a rim of dots as a drawn circle. What kills is the 18×14 core, where they are thickest; the strays outside it are
  harmless. Scattered, the cloud and its core stretch 12 px away from the sword. It speaks the plain pixels of the hive's
  stingers and reads apart from them (a straight falling column of upright streaks) and from the `Bat` (one solid shape) as
  separate dots drifting every way, the sky between them.
- **Palette** (7 entries with transparency): ink `0b0814`, rose `c87896`, pale rose `f0d0dc` and `d09cac`, and for the ember
  two of the fireball's own ramp, `fde902` and `fc5601`.
- **Death:** no body and no particles: each mosquito drops 6 to 17 px (never under the floor), drifting up to 4 px, drawn
  `dead` and fading, gone within 0.8 s; a fire kill draws it `ember` for the first 0.25 s.
- **Contrast** (the gathered cloud along its line, `check_contrast.py`): outline 0.354 to 0.605 in `forest-hollow`, active
  floor 0.28 (the 5×4 sprites measured 0.306 to 0.372).

## Gameplay sprites and procedural-art prohibition (2026-10-22)

The author explicitly requires sprites for world artwork, including prototypes.
A torch's handle/head, a stone or a projectile must load an authored image; a
`renderHolder` made from coloured quads or a tinted particle dot is not acceptable
art. Do not paint substitutes in Java, ShapeRenderer, Pixmap, PIL, Canvas or SVG.
Reuse existing suitable artwork or generate real raster assets, preserve masters
and prompts, and export them repeatably. Cropping/resampling/quantizing an authored
image is asset preparation; it does not invent the drawing. Current examples:
[object sprite sources and exact prompts](../art/objects/generation-prompts.md).

UI focus frames, collider/debug measurements, blank GPU storage and time-varying
particle/shader VFX carry different information from a physical object's artwork.
For example, a torch uses a sprite for its body plus simulated flame/smoke particles.
These are principled categories, not exceptions for an inconvenient small object.
A static glowing dot is not made into a stone by calling it an effect.

`tools/check_sprite_art.py` checks source after edits and before completion through
[the project hook](../.codex/hooks.json), and is also a mandatory release/check
dependency (`validateSpriteArt`). Permissions name an exact method AND primitive
kind, with a reason. New/renamed object helpers, procedural substitutes in different
Java packages, ImageDraw/pixel painting in Python and Java2D shape painting in Java
export sources (`tools/` and `art/`) are rejected. This is a source guardrail against
known primitive paths, not a semantic proof about arbitrary programs. Skills and
art review remain required; do not weaken the scanner to pass an object placeholder.

The hooks are synchronous PostToolUse and Stop checks of real files; shell-written
source is covered as well as patches. They do not undo a completed edit.
[Codex requires review/trust of a new hook definition](https://learn.chatgpt.com/docs/hooks);
use `/hooks` to review the project hook before expecting automatic agent enforcement.
The Gradle release gate works independently of that trust step. Hook payloads were
executed locally and guard regression tests cover both primitive-art rejection and world/HUD PNG contracts.

The standard skill-creator validator could not start because PyYAML is absent from
both installed Python runtimes. Both skills' YAML/frontmatter were instead parsed
with Ruby's YAML.safe_load; required fields/names/description limits and relative
references were checked. No successful standard-validator run is claimed. To run
that specific tool in an isolated environment with its dependency available:

```sh
uv run --with pyyaml python /Users/amerezhanyi/.codex/skills/.system/skill-creator/scripts/quick_validate.py .agents/skills/kimeria-art-direction
uv run --with pyyaml python /Users/amerezhanyi/.codex/skills/.system/skill-creator/scripts/quick_validate.py .agents/skills/kimeria-rendering
```

## Contrast tiers (D76, playtest F15, #344)

What the player can interact with must be the loudest thing on screen, and scenery must not compete with it. Every
sprite belongs to one of three tiers. It is measured against what the game draws behind it at every placement:
`tools/check_contrast.py`, part of `:core:check`. Metrics and reasons are in
[D76](DECISIONS.md#d76-three-contrast-tiers-background-decor-active-344-playtest-f15-2026-11-16). The gate measures the default picture only, not the
optional [video modes](#video-modes-d214-905).

| Tier | Belongs | Check (OKLab, worst placement) | Drawing language |
|---|---|---|---|
| Active | hero, traps and their at-rest cues (D71), enemies and their bodies (D101, [D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21)), collectables, mechanisms, terrain | outline at least 0.28 | ink contour `0b0814` (or the sheet's own near-black); the accent hues are reserved here |
| Decor | `Decor` kinds (except the four flower kinds, which are measured in the active tier on purpose, D202), `HangingVine` | outline at most 0.20, body 0.08 to 0.20, p90 chroma at most 0.10, no ink pixel; a trunk kind (trunk, snag) at least 0.02 from the terrain colours (D130) | contour in its own darker hue, no ink, no accent hue, no idle animation (it may react to the hero or the world) |
| Background | the level's flat `background` colour (D92), tile scenery, and the parallax layers with the sky, stars, moon and clouds (D108) | no louder than decor; the moon, the cloud edges and the stars are brighter by design (D108) | desaturated; moves only as the layers allow (parallax, clouds, ambient lights) |

The one picture outside the tiers is the ground shadow where a thing will land (`trap-shadow`, [D323](DECISIONS.md#d323-the-landing-shadow-lies-on-the-floor-and-four-tutorial-hints-say-what-the-player-sees-1217-1219-2026-12-28-amends-d245-d97)): it is dark and
flat, so the outline rule does not fit it. Its rule (`check_ground_shadows`) is a mean colour distance of at least 0.16 from the floor it covers.

- **Outline** is the mean lightness difference between each silhouette pixel and the background pixel just outside it.
- **Body** is the mean colour distance between each opaque pixel and the background under it.
- **Chroma** is the 90th percentile of the sprite's chroma.

**Monster bodies are active ([D117](DECISIONS.md#d117-a-monster-body-keeps-its-live-palette-ink-and-moon-rim-the-pose-is-the-cue-571-2026-11-21), [#571](https://github.com/jlogicgames/edgard_in_kimeria/issues/571)).** A body (D101) is its monster's `dead` frame in the live palette, ink and moon rim,
with no recolour, tint or halo; its pose, not its palette, tells it from a live monster (`RemainsTest`). `check_contrast.py` measures it
as active at every spot where it can lie (`BODY_SWEEP`; a solid stops the pounce and the lunge, so no spot is inside or past a
wall, #594): outline at least 0.28, worst 0.331 (the flying beetle); the spider 0.374 (the 0.284 measured before #594 was a spot
inside a block).
**The mobs' notice and walk (D173).** Two frames each in sheet cells (0, 3) and (1, 3): the red mob straightens, its hood
thrust forward and its eyes tall, then holds the lash taut level between its hands (no raised whip, no white eyes, which are
the wind-up's); the yellow mob throws its skull mask back with the jaw dropped, then drops its horns, rears its shoulders and
stamps. The calm walk is the run slowed to 30 px/s in the same ratio. Accepted by the author in the running game, 2026-11-30.

The bat, the red mob and the yellow mob keep their bodies in their own sheets, not in a body strip: the bat's `dead` frame (lying
on its side, one wing flat, floor on row 14) and each mob's last death frame (`down`, on row 31); worst outlines 0.538, 0.508 and
0.487 (2026-11-27, facing right; a one-off check of the mirrored mobs gave 0.518 and 0.474).

**What is behind the world ([D92](DECISIONS.md#d92-the-world-is-drawn-over-a-flat-per-level-background-the-forest-rain-and-sky-are-gone-430-2026-11-17)).** Each map sets a flat colour in its map property `background` (a Tiled colour); the
game clears to it. Every shipped map must set it. Open levels are at night: the forest maps use `2c3f66` and draw the sky,
the stars, a screen-fixed moon and drifting clouds over it as scenery layers, with the forest layers in front
([D108](DECISIONS.md#d108-the-forest-parallax-layers-are-read-and-drawn-by-the-game-scenery-apart-from-the-play-layer-a-foreground-per-room-236);
card: "Forest look and parallax layers"). The gate composites every sprite over that colour, the scenery layers and the play
layer, at the steady cameras where the placement is on screen and, where the clouds can show through, at 8 phases of their
drift. Glowing sprites are measured at their dimmest glow, and the bush in every frame. Collectables are measured over
their pickup halo (#345), at rest with the dimmest halo and at the top of the bob with the brightest (the coin, which has
none, at both positions).

**At night (D92): the moon rim.** The ink contour reads against a light sky, not against `2c3f66`. An active sprite
whose outline does not reach 0.28 on its level's background carries the moon rim: its outermost contour pixels darker than
OKLab L 0.50 that face up, left or right become `c4cfe8`; those facing down keep their ink. Nothing is added or moved. The
exporters apply it (`tools/moon_rim.py`; `RIM_SHEETS`, `RIM_OBJECTS`, the CLI for the inherited sheets), never a hand
painting pixel by pixel; it is idempotent, so a rim softened by hand in the grid where it reads like a sticker survives a
re-export, and the gate keeps the softening honest. **Monsters and their bodies are lit from above only**
([D176](DECISIONS.md#d176-monsters-take-the-moon-rim-on-top-edges-only-2026-12-01-amends-d92-d101-d117), as the hero): only edges with nothing above them take the rim; a glint lower down is typed in the grid, and only
where the sprite would fall under 0.28 (the bat's lower wing tips and its claws, a few pixels of the flying beetle's underside
and left edge). A flying monster is measured at every pixel of its route, and a placed beetle at its dive ends too. The
beetles' dive lines, the summons' dives, paths and moves with a lift, the wind-up shake and a scattered swarm are not measured;
a review's model of the dive lines and summons' paths reads 0.269 to 0.279 there ([#893](https://github.com/jlogicgames/edgard_in_kimeria/issues/893),
[D211](DECISIONS.md#d211-flying-monsters-are-measured-over-their-whole-route-2026-12-07-amends-d176)). A trap's ink cue on a lit edge is kept (`RIM_KEEP`, the falling
platform's crack). It costs one palette entry (the hero's hair highlight was merged into the hair for it). Glowing sprites
keep the rim over the floor at their dimmest glow (the honey fungi breathe from 0.80). Which sheets have it, and every
measured value: D92.

**Decor at night (D92).** The decor keeps its own-hue contour and quiet tier; every decor colour is mixed 35 % toward
`2c3f66` in its grid, so the body stays at most 0.20 over the night (it was 0.215 to 0.273). The day values in the sheet
notes below are the drawings' history. Superseded for every decor sheet by the depth palette ([D120](DECISIONS.md#d120-depth-palette-the-near-layers-take-dark-real-colours-the-scenery-turns-bluer-lighter-and-greyer-with-depth-236-2026-11-21), 2026-11-21): the trunk is a bark
brown (`140a03` to `3d3126`, hue 62, moss `1b2416`, a lichen-grey lit edge `454339`; since D130 a red-brown bark `1c0805` to `47302a`, hue 35, apart from the soil), the bush, crown, vine and look-alike as in their
notes; the table below is history:

| Sheet | Day → night (contour first) | Outline / body over `2c3f66` |
|---|---|---|
| `decor-bush` | `4d6151`→`415558`, `597059`→`495f5e`, `677d62`→`526763`, `758b6a`→`5b7069`, `858358`→`666b5d`, `676547`→`525852` | 0.106 / 0.151 |
| `decor-lookalike` | `6d6154`→`56555a`, `aa9c8a`→`7e7b7d`, `998b7a`→`737073`, `897b6a`→`686669`, `796c60`→`5e5c62`, `a7a194`→`7c7f84`, `958e82`→`707278`, `b4ada0`→`84868c` | 0.106 / 0.157 |
| `decor-trunk` | `6d665e`→`565861`, `8b8379`→`6a6b72`, `9a9288`→`74757c`, `7a736a`→`5f6169`; layered forest ([#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236), 2026-11-20): →`2a2e38`, `2b2f3a`, `2d303b`, `2b2e39` (OKLab L 0.301 to 0.312, just above the ink floor); bark redraw (#236 art review, 2026-11-21, the flat pole read as a lamp post): a cool slate trunk in a grid of its own, shadow side and furrows `101116`, bark `16171d` / `1b1c23`, lit ridges `24262f` / `2f3340`, a broken moon rim `3a4258` on the right edge, a knot `0b0c10`, a snapped stub on the shadow side, roots flaring to 16 px with moss `1a2322`; the mean lightness kept at the pole's (OKLab L about 0.23) | 0.095 / 0.160; over forest-1's layers and forest-0's `2c3f66`: 0.069 to 0.197 / 0.084 to 0.194; after the redraw, over the shipped layers: outline 0.118 to 0.175, body 0.097 to 0.184 (the flat pole: outline up to 0.170, body up to 0.189) |
| `decor-vine` | `757a67`→`5b6567`, `9d9f7b`→`757d74`, `8a8c6d`→`69716b`, `88a083`→`687e79`, `738b73`→`5a706e` | 0.130 / 0.173 |
| `decor-crown` (retired by D162) | `607660`→`4e6362`, `6e8466`→`576c66`, `7b9170`→`5f746c`, `889e79`→`687d72`, `948f62`→`707363` | 0.111 / 0.180 |

**Decor is solid, calm and apart from the ground ([D130](DECISIONS.md#d130-decor-trees-and-bushes-are-solid-and-calm-and-a-trunk-is-apart-from-the-ground-amends-d76-and-d120-555-2026-11-24), [#555](https://github.com/jlogicgames/edgard_in_kimeria/issues/555)).** Playtest 2 F17 saw
pale, see-through trees and bushes with the branch trap and the log hung in the air. The decor sheets are opaque (binary alpha,
no enclosed hole in the trunk, snag, crown or bush), drawn in D120's dark real colours, every branch grows from a trunk (D122), and
the D76 limits stay as they are: they keep the decor a step quieter than every active sprite (active at least 0.28, decor outline
at most 0.20). A trunk kind must also not read as ground: its bark was the soil's own browns (mean 0.012 from the nearest terrain
colour, `2f2117` against the bark's `302419`) and a tree looked like a pillar of earth (the terrain sheet has one-tile pillars and
rock walls). It is now a red-brown pine bark (hue 35, C 0.036, each key 0.01 lighter: `1c0805` to `47302a`; moss and lit edge
unchanged), 0.026 from the terrain colours, and `check_contrast.py` holds every trunk kind at least 0.02 from them (one
just-noticeable step, the step D76 counts in). Measured (2026-11-24, worst placement): trunk outline 0.074 to 0.142, body at most
0.142 (was 0.076 to 0.144 / 0.140); snag 0.080 to 0.120 / 0.114 (was 0.079 to 0.119 / 0.103); bush 0.120 to 0.135, crown 0.026
to 0.165, unchanged.

Reserved accent hues (active only):
- magenta (thorn tuft);
- lime (spores);
- ember and gold (`ffd23a`, fire, coin);
- the honey (`e2b25a`) and sulphur (`dcdc50`) of the fungi;
- the violet of the Bat and Mushroom pickups and of the room portal;
- the deep amber of the level-end portal (`7a3a10 b8611c e8892e ffc277 fff0d6`, #605): more orange and redder than the honey and the gold, a slow swirl with no flicker (the torch and the fireball flicker).

The forest boss's blow and its head-stomp blast ([D204](DECISIONS.md#d204-the-forest-boss-answers-a-fourth-head-stomp-with-a-blast-2026-12-05-amends-d13-d157-d174), which adds only the tints `e6ea7a` and `8a8e00` of the same hue and a neutral smoke, and gives the blow the same explosion at its dome's size) share a particle hue of their own, the yellow-green `b8bc00` (OKLab L 0.77, hue 111; at least 0.09 from the
spore lime `a6e04a` and farther from the firefly lime, gold, honey, the walk cue and the danger family), on no sprite and no
other effect ([D157](DECISIONS.md#d157-the-forest-boss-gains-rocks-roots-a-blow-and-poise-625-amends-d13-2026-11-28)).

In short: **ink and accent colour mean "interact with me"; scenery gets neither.** Contrast is necessary, not
sufficient. The stump measured 0.39 and still read as scenery by shape and colour (F18), so D71's silhouette and
cue rules still apply; its fix was an idle tell in the ember accent, not more contrast (#346).

Measured 2026-11-16 (outline, worst placement; `python3 tools/check_contrast.py` prints the current table):

| Tier | Sprites |
|---|---|
| Active: traps | branch 0.48, log platform 0.48, honey fungus 0.45, bomb 0.42, root 0.35 (idle tell; was 0.41), thorn vine 0.41, puffball 0.40, stump 0.33 (idle tell; was 0.39), false honey fungus 0.36, thorn tuft 0.36, thorn root 0.38 (tip and barbs at rest, #359; was 0.35), falling stone lip 0.32 (loose-overhang cue, #360; 0.39 in forest-0), hanging hive 0.47 at worst over its frames (falling 0.65, fallen 0.64 on the floor line) and its stingers 0.40, in `forest-1-hive` (#365) |
| Active: collectables | with the pickup halo (#345): Bat wing jar 0.54 (the flapping bat was 0.41), Mushroom 0.53, coin 0.37 (no halo); fireball refill 0.43 |
| Active: mechanisms | lever 0.47 (both frames; was 0.25 to 0.32, below the floor in front of the forest-2 rubble), ladder 0.43, vertical wall 0.42, carried torch 0.39, platform 0.37, lift 0.44 (the escalator's straw top, 2026-11-21, #236; was 0.37), stone 0.30 |
| Active: enemies and hero | hero 0.35 (D79, both facings; the old 48 px hero was 0.46), RedMob 0.32, Boss 0.30, Bat 0.29, YellowMob 0.28 (2026-11-21, on the forest layers with the moon rim: hero 0.56, the redrawn RedMob 0.70 over its four idle frames with body 0.45, below the hero's 0.56, and the redrawn Bat 0.59 over its four flap frames; the redrawn Boss 0.72 over its four THRONE frames with body 0.47 and the redrawn YellowMob 0.56 over its four IDLE frames with body 0.45, both bodies below the hero's 0.56) |
| Decor (after the recolour) | bush 0.12 to 0.18 (was 0.31 to 0.39), look-alike 0.16 (was 0.45), hanging vine 0.06 to 0.16 (was 0.47 to 0.57) |
| Background (tile layer) | the props (dead trees outline 0.134, tuft 0.103) are inside the decor ceiling since the redraw ([#831](https://github.com/jlogicgames/edgard_in_kimeria/issues/831); the village sign, 0.37, is gone, [#595](https://github.com/jlogicgames/edgard_in_kimeria/issues/595); the tile bushes, 0.36, are gone, [#607](https://github.com/jlogicgames/edgard_in_kimeria/issues/607)). Reported, not gated. |

Since 2026-12-28 the lift and the vertical wall are redrawn ([D325](DECISIONS.md#d325-the-lift-and-the-wall-are-warm-wood-and-rope-1221-2026-12-28)): the gate
measures the stopped lift at 0.341 and the wall at 0.595; the table's 0.44 and 0.42 are older figures.

The decor recolour changed only the palette lines of `art/objects/decor/{bush,lookalike,vine}.grid`; the drawings, frames
and the D64 brush trigger are unchanged. The lever (then the author's wall-mounted 3/4 drawing, `art/objects/lever-pixel.png`) gained a 1 px
outline in its own near-black `010000` around both frames, painted into the master's cells so the export is exact; colours,
frame, pivot and bottom line were unchanged. The floor lever that replaced it (#413, `art/objects/lever.grid`) keeps the
near-black contour and measures 0.51 in both frames. Over forest-1's layered near-black play band that ink fell to 0.077; the knob
went to the walk-cue straw and the sheet got the moon rim (2026-11-20, [#236](https://github.com/jlogicgames/edgard_in_kimeria/issues/236)): 0.439. It was the one active sprite under the floor: 0.25 in front of the rubble tiles
at forest-2 x 128 (up frame), 0.27 for the pulled frame. How it looks in the running game: [#368](https://github.com/jlogicgames/edgard_in_kimeria/issues/368).

## Video modes (D214, [#905](https://github.com/jlogicgames/edgard_in_kimeria/issues/905))

Two optional looks over the finished picture, **off by default**: a retro palette (CGA or ZX Spectrum) and a CRT monitor. Each works alone or with the
other. They are the player's choice to make the picture strange, so the art rules of this document describe the default picture.

| Retro colors (Options) | Colors besides black |
|---|---|
| CGA 1 | cyan `55ffff`, magenta `ff55ff`, white |
| CGA 2 | green `55ff55`, red `ff5555`, yellow `ffff55` |
| CGA 3 | cyan `55ffff`, red `ff5555`, white |
| CGA 16 | the full CGA set |
| ZX Spectrum | blue, red, magenta, green, cyan, yellow and white, each normal (`d7`) and bright (`ff`): 15 colors with black |

- **Palette:** each pixel is lifted by a gamma (0.6 for four colors and the ZX Spectrum, 0.8 for the sixteen of CGA) so the dark-blue forest does not fall to
  black, dithered by a 4x4 ordered pattern (0.5, 0.3 on the ZX Spectrum, 0.15 in sixteen) and set to the nearest palette color. In CGA 16 the dark forest
  reads mostly grey. On the Spectrum the sky is dotted blue, the crowns green
  and the trunks red, and the darkest layers are black ([D321](DECISIONS.md#d321-a-zx-spectrum-palette-joins-the-video-modes-2026-12-28-amends-d214)); its
  attribute squares (two colors per 8x8 cell) are not imitated.
- **CRT:** half a logical pixel of horizontal bloom, scanlines (depth 0.25, one per logical row in whole screen
  pixels and at least two pixels each, so every scale shows even lines), an RGB mask (0.25, only from 3 screen pixels per
  logical pixel) and a vignette (0.35). No curvature.
- **Text treatment:** how much of the modes the HUD, text and menus take, never dither, bloom, mask or curvature, which break a
  12 px glyph. Off: untouched. Light: the palette. Medium: also scanlines. Full: also the vignette. Scanlines and the vignette
  come from the CRT, so with the CRT alone Light changes nothing. The story pages, the tale and the healer scenes are drawn in
  the text pass, so they follow this choice, not the scene's.
- **Menu pages:** the open book and the leaf turning over it are the scene; the rows and words on them are text, in flight too.
- **Letterbox:** the bars around the picture are outside the filtered area.
- **Where the player chooses:** Options → Video, with Display above the three rows where the host has it. The screen itself
  shows the choice at once.
- **Gates:** `check_contrast.py` (D76, D120), trap visibility (D71), the parallax gate (D108) and `TextMinimumSizeTest` (D185)
  measure the default picture only. A mode is never turned on by default.
- **Debug keys** (debug mode, never saved): F8 palette, F9 CRT, F10 text treatment, on any screen but Video; opening Video puts
  the saved choice back on the screen.

## Typeface (D185, playtest 3 F1, [#771](https://github.com/jlogicgames/edgard_in_kimeria/issues/771))

One face for all text: Liora Chip 10x12 (OFL-1.1), baked at 12 and 24 px (whole multiples of its 12 px grid; never another size, it would blur the pixels).
Capital 10 px, x-height 8, strokes 2 px, a line of 15 px at 12 (30 at 24). 12 is the working size; 24 is for the title, the story, the zone message
and the rotate prompt. The hierarchy comes from colour, frames and these two sizes, not from a third size. Nothing is blurred, tinted or outlined in
the font itself; the moon rim and shadows of D117 do not apply to text. The licence and the Reserved Font Name rule: THIRD_PARTY_NOTICES.md.

## Story book (D133, playtest F5/F6, #535, #536)

The opening is read on an open book ([D133](DECISIONS.md#d133-the-opening-is-a-tale-on-an-open-book-535-536-amends-d77-2026-11-24)); since [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903) the ending is on it too ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)). The look is the dialogue screen's
storybook (D78): walnut leather and muted gilt corner plates, parchment leaves, and the healer's silver thread as the bookmark.

| Piece | Art (`art/ui/intro-book/*.grid`, composed by `tools/intro_book_sprites.py`) | Notes |
|---|---|---|
| Cover | `cover`, 24 px nine-patch (insets 10), mirrored | walnut `1d120c` `3a2416` `5a3a22` `7d5534`, gilt `6e5226` `a8844a` `d8c08a`; (16, 10) to (624, 326) |
| Leaf | `leaf` (`left`; `right` is its flip), 24 px nine-patch (insets 8) | parchment `b8a47c` with stacked page edges on the outer side and the bottom and a darker band toward the spine; 290 x 298 at y 20 |
| Paper fibres | `fibres`, a 48 px tile laid over each leaf's middle | two quiet tones, `c3af86` `ad9870` |
| Gutter | `gutter`, the leaves dip at the spine top and bottom | the cover leather shows through |
| Fleuron | `fleuron`, a small ink vine in each leaf's bottom margin | |
| Bookmark | `ribbon`, 7 x 40, at (60, 312) | silver `5d6577` `9aa3b6` `d8dee9` as the dialogue thread; clear of the arrows |

- **Exports:** `assets/images/ui/intro-book.png` (640 x 360, the book on black, both leaves blank) and `intro-leaves.png` (the two leaves
  side by side, for the leaf in flight); opaque, at most 256 palette entries (`validateSpriteArt`); drawn with the nearest filter. The
  script only places, tiles, nine-patches and mirrors the authored grids. `python3 tools/intro_book_sprites.py` also writes the 2x preview
  `docs/references/intro-book.png` (and `docs/references/intro-torn-leaf.png` and `intro-torn-last-leaf.png`, all local, not committed); `docs/references/intro-book/spread-*.png` are hand-made references (the exported book with the real text and the font's own glyphs laid over it by a one-off script, not by this tool or the game): they show the fit in en, uk, de and pl, not the running game.
- **Text:** 24 px (the title's size in Liora Chip, strokes 2 px wide, D185; QuestSquare 30 before it, and the 20 px face with one pixel strokes before #615 faded into the parchment), dark ink `2a1a10`, left-aligned in a 236 px column at x 56 and 348, first line 40 px from the screen top, nothing under 304 px, and on a numbered leaf (the opening, the chapters, The tale so far, a healer scene that is a page) nothing under 290 px, where the [page number](#page-numbers-920) is. At this size a numbered leaf holds at most eight lines (a leaf of the ending nine of one paragraph or eight of two), so the tale is four leaves (two spreads) of one paragraph each since [#772](https://github.com/jlogicgames/edgard_in_kimeria/issues/772) ([D186](DECISIONS.md#d186-the-opening-is-two-spreads-then-play-starts-at-once-772-2026-12-04-amends-d133-d77-d41); twelve leaves before it), cut at the author's paragraph breaks; the `docs/references/intro-book/spread-*.png` mock-ups predate it and show the old six-leaf, 20 px book and its text.
  Ink on every colour a column can sit on is at least 4.5:1 (`tools/test_intro_book_sprites.py`). Geometry lives in `ui.IntroBook`; the test
  reads it back against `sprite_layouts.INTRO_BOOK_*`.
- **The turn:** the right leaf narrows to the spine and the left one widens from it (0.4 s, shaded to 80 % at the middle), with the words and
  numbers on them ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)): what has been told is never
  faded out. A new leaf of the tale comes in with its number and no words, and they then appear as one wave of ink, the right leaf 0.135 s after the left ([D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215)). Instant text has no flight.
- **Skip:** the exit sign (D77, on every device since [D320](#the-books-arrows-and-exit-sign-d320-1212)) lies over the cover's top-right corner and keeps its white outline.

## The torn leaf (D200, #821; look of D327, #1225)

**Look decided by the author, 2026-12-28** ([D327](DECISIONS.md#d327-a-torn-page-shows-the-next-leaf-and-a-spread-is-one-wave-of-ink-1225-1226-2026-12-28-amends-d133-d200-d215), variant A of the sketch); before it a torn leaf was the dark board with the silhouette of a rolled page. The book always shows both leaves of all its spreads; a leaf that is not held is drawn as the place where a page was torn out: its stub, and behind it the next leaf (under the last leaf, 36, the board of the binding with the child's chalk on it). It carries no words, only its page number ([D215](DECISIONS.md#d215-every-leaf-of-the-book-carries-its-page-number-920-2026-12-09-amends-d200)).

| Part | Drawn how | Notes |
|---|---|---|
| Size | the leaf rectangle of the book, 290 x 298 px at (30, 20) on the left and (320, 20) on the right | one opaque strip, `assets/images/ui/intro-torn-leaves.png` (580 x 298): the left leaf and the right leaf side by side, like `intro-leaves.png`; each has its own tear |
| Next leaf | `next-leaf` and `next-fibres` | the parchment of a held leaf about 20 % darker, with its own fibres (the darkest `8d7b5b`), plain: no words and no drawing |
| Stub | `stub`, 40 x 298, a frame for each side (the tear profile was laid out once with a one-off helper outside the repo, then judged by eye; the committed grid is the source and is retouched by hand, never regenerated) | the torn paper left at the spine, 14 to 30 px wide, in the light parchment of a held leaf, with a pale torn edge and a soft shadow that falls on the next leaf; an ink contour on its first and last row |
| The last leaf (36) | `board` and `grain`, mirrored, under `stub-last`: the right leaf's own stub (`base stub`) with its shadow retyped for the walnut | no leaf is left under the last one, so the board of the binding shows ([#1288](https://github.com/jlogicgames/edgard_in_kimeria/issues/1288)); its own picture, `assets/images/ui/intro-torn-last-leaf.png` (290 x 298). The little reader's chalk is on the board ([#1289](https://github.com/jlogicgames/edgard_in_kimeria/issues/1289), "The chalk on the binding" below). No library card: it belongs to the ending |
| Gutter | the left half of the `gutter` dips at the top and the bottom | stamped into the asset, so a torn leaf beside a held one keeps the bound look at the spine |

- **The bookmark:** the silver cord of the book (`ribbon`) lies over the bottom of the left leaf; a torn left leaf is drawn over it, so the game draws the cord's three columns again on top (`IntroBook.drawTorn`), cut from the book image, and the cord stays whole.
- **Contract:** opaque, indexed, at most 256 palette entries (`validateSpriteArt`, `INTRO_BOOK_IMAGES`), nearest filter, exact export; `tools/test_intro_book_sprites.py` (`TornLeafTest`) pins the stub's width and shadow, the next leaf's shade (0.74 to 0.86 of the held one), a tear of its own on each side and the join at the spine. The script places and tiles authored art; it draws nothing and scales nothing.
- **The last leaf's checks:** `TornLeafTest` pins the same tear as on any torn right leaf, a shadow darker than the board and nothing else on the board but the child's chalk; `TaleReaderTest` that only leaf 36 shows it, also beside a turning leaf.
- **The board** (`board`, `grain`) is the inside of the back cover: under the torn last leaf, and under the library card after the ending ([The book tells the tale](#the-book-tells-the-tale-d217-903-904)).

## Page numbers (#920)

**Approved by the author, 2026-12-09; built and seen in the web build 2026-12-10 (the opening, the reader, the forest chapter, an emulated 390 px portrait; no numbers on menus or healer scenes, which got theirs with D328); closed by the author the same day without a separate desktop or real-touch check ([#920](https://github.com/jlogicgames/edgard_in_kimeria/issues/920)).** Every leaf of the book carries its page number, held or torn, so the reader sees where they are and which pages are missing. It amends D200, where a torn leaf carried no text: it now carries its number and nothing else. The decision and its reasons: [D215](DECISIONS.md#d215-every-leaf-of-the-book-carries-its-page-number-920-2026-12-09-amends-d200).

| Part | Decided | Notes |
|---|---|---|
| Form | **`n / 36`** (`n / 34` before D355, `n / 18` before D328, `n / 16` before D306, `n / 12` before D293): the number, a slash and the page count, from the first spread | see the notes below |
| Numbering | 1 to 36 in the book order of `ui.TaleSpreads`: the opening 1 to 4, what the healer says up to the witch 5 to 14, lore pages 15 to 22 (the two den pages, D306, among them), then the healer's later pieces and the chapters in the order of the story, and last the Swamp's pages 9 and 10 at 35 and 36 ([D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328) has the list; [D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215) the reasons); odd on the left | a page keeps its number whatever order it was found in, and later chapters (#805) take the place the story gives them. The last number is the page count |
| Healer scenes | the words' leaf, the right one, carries the number its page has in The tale so far, odd or even | the trade before the boss, the offer after repeated deaths and the victory's words are no pages and carry none |
| Place | bottom outer corner of the leaf, digit rows y 297 to 306: left edge x 40 on a left leaf, right edge x 600 (the first free column) on a right leaf | the same spot held or torn. 4 px from the stacked page edges at the side and below |
| Size | `KimeriaChip` 12 (D185), digits and the slash: capital 10 px, stroke 2 px; "12" is 13 px wide, "12 / 12" 38 px | 6 CSS px capital and 1.2 CSS px stroke at picture scale 0.6, the D185 floor; 24 would compete with the story |
| Colour, held leaf | the story ink `2a1a10` | 6.89:1 on the parchment `b8a47c`, 5.98:1 and 7.81:1 on its fibres |
| Colour, torn leaf | `1a0e07`, darker than the story ink, on the next leaf's darker parchment | 4.61:1 at worst (its darkest fibre). On the dark board, under the torn leaf 36 ([#1288](https://github.com/jlogicgames/edgard_in_kimeria/issues/1288)) and after the ending, the number and the key names take the pale `a69168` (`IntroBook.BOARD_INK`): 5.46:1 and 6.01:1 at worst under the last leaf (measured when it was leaf 34). The key's name in the reader takes the ink of the page in sight under it, also while a leaf turns (`TaleReader.spreadUnderKey`); only the frame in which the leaf's edge passes the name shows a part of it on the other page |

- **Form notes:** same corners, ink and size as the table says; 3 px clear on each side of the slash (placed as three pieces: the font's own space gives 5 px, which splits the pair apart, and with no space the slash crowds the digits). Digits and a slash only, so no catalogue string. When a chapter is appended (#805) the count grows on every leaf, and pages after it move on (D328 moved the chapters).
- **Rejected:** the plain number `n` (the count would show only on the last spread: the opening shows 1 to 4 and a reader sees 11 and 12 only at the end), a paper scrap under a torn leaf's number, and numbering 2 to 13 (even numbers on the left, as in a printed book).
- **Clearances:** 4 px from the stacked page edges; the bookmark cord (x 62 to 64 from y 312) is 5 px below; the closest the shipped text of any language comes is 27 clear px above (lore page 1 in uk, de and be); the fleuron, the torn stub and the book's arrows are farther.
- **The child's drawings (found when built):** the margin drawings of [The book tells the tale](#the-book-tells-the-tale-d217-903-904) came after this card was measured. On the right leaves the witch (lore page 2) touched "6 / 12" and the sun (lore page 4) lay over "8 / 12". The number stays where it was decided; the witch stands 4 px and the sun 11 px further in from the corner, which leaves 4 px or more (`ChildPagesTest`); the knight (lore page 5, whose leaf now lies after page 7) stands 27 px in (`ChildMarks.KNIGHT_INSET`, D306). The author accepted the moved drawings, 2026-12-10. Since [D337](DECISIONS.md#d337-the-healers-tutorial-words-follow-the-opening-in-the-book-1251-2026-12-31-amends-d215-d328) their pages are 16, 18 and 20, and a number of two digits is longer: the witch stands 11 px and the sun 18 px in, 4 px clear as before; the knight did not move. The author has not judged these new places yet ([#1251](https://github.com/jlogicgames/edgard_in_kimeria/issues/1251)).
- **Honest limit:** the number reaches under the text column (x 40 to 76 for "11 / 12", 562 to 599 for "12 / 12"), so only height keeps them apart. A leaf's text must then end by y 290 instead of 304 (a ninth line would cross the number), pinned by a test (`LocalizationLayoutTest`); the shipped leaves end at y 270 or above. The ending's leaves carry no number and keep 304.
- **Where it shows:** the same number for the same leaf in the opening, in each chapter in its room (25 and 26, 27 and 28, 31 and 32, not 1 and 2), in a healer scene that is a page ([D328](DECISIONS.md#d328-the-healers-words-are-numbered-pages-of-the-book-1227-2026-12-28-amends-d191-d200-d215)) and in the reader (`ui.TaleReader`).
- **Opening and chapter spread:** a number is printed on the page, not told: both numbers of the open spread are there before the words appear. On a turn each number moves with its leaf, squeezed with it, so a number never floats over the turning leaf ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)). The story's black fade covers them as it covers the text.
- **Reader:** both numbers are whole at once when a spread appears and turn with their leaves; so do the words, but for a lore page not read yet, which fades in (0.4 s) once its spread lies open. Instant text changes nothing about them.

## Lore page (D199, #777)

**Redrawn, chosen by the author on real frames, 2026-12-31 ([#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254), [D343](DECISIONS.md#d343-the-page-the-leg-hold-and-the-split-stone-are-redrawn-1254-2026-12-31-amends-d197-d199)); the card of 2026-12-04 held a rolled sheet, which a player could not name.** The page is a world sprite of 16 x 16 px, drawn natively (never scaled from the book's art), in two frames like the other pickups: a leaf torn out of the book, standing upright: a ragged left edge, the top right corner folded over, a red initial and lines of writing. Lit from the moon, up and to the right: the top and right edges pale, the shade on the left and under it. Its palette is pale and cool (bone parchment, blue-grey shadow), so it never reads as a coin (warm gold), an ingredient or a monster; it takes the halo of every pickup except the coin ([D124](DECISIONS.md#d199-lore-pages-are-optional-pickups-on-ledges-six-in-the-forest-777-2026-12-04-amends-d26-d132)). The cue is the shared one (D76, #345): a 2 px bob, the pulsing halo and a sparkle. The pickup sound is its own short paper rustle through the generator, never a sample (`kimeria-sound`), and it has no HUD slot and no flight ([D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)); the pause menu shows a "new page" mark beside "The tale so far". The art is judged on the real forest background at the real size, not before the ledge it lies on is placed (`kimeria-art-direction`).

**Production (2026-12-04):** `art/objects/page.grid` (the grid format of the lever) is exported by `export_page()` in
`tools/export_object_sprites.py` to `assets/images/objects/page.png`, a 32 x 16 strip of two registered 16 x 16 frames like the
coin and the ingredients (`ItemType.sheet`, sprite (0, 0), frames sliced as the other collectables). 8 palette entries with
transparency, binary alpha, exact export. The leaf stands on row 14, 12 px wide with its torn tabs and 14 px tall; its left edge is torn, the folded
corner shows its shaded back, the initial is `9c3a34` and the writing `4a5068`; frame b lifts the folded corner by one pixel. The
light is typed in the grid (`fbf9f0` on the top and right edges); the shade is low and left in blue-grey (`a6aec6`, `bcc2d2`). There
is no near-black outer contour: on the halo-lit night a dark contour would vanish. Measured on every placed page over every camera
and halo level: outline 0.426 at worst (the active limit is 0.28), D343 (`Collectable:Page` in `check_contrast.py`). A page has no HUD slot, no HUD icon and no flight (the author, 2026-12-05, [D200](DECISIONS.md#d200-the-whole-book-is-visible-unfound-pages-are-torn-out-leaves-821-2026-12-05-amends-d191-d199)): the top HUD shows the coins and the ingredients only, and a page is seen again as a leaf of "The tale so far". Seen in the running web build on
its ledge in `forest-1-deadfall`, 2026-12-31 ([#1254](https://github.com/jlogicgames/edgard_in_kimeria/issues/1254)).

## The book tells the tale (D217, #903, #904)

**Card and sketches approved by the author, 2026-12-09. Built: the cover, the loading screen and the menus ([#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), [#921](https://github.com/jlogicgames/edgard_in_kimeria/issues/921)), then the healer scenes and the ending ([#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903), 2026-12-10), then the child's marks ([#904](https://github.com/jlogicgames/edgard_in_kimeria/issues/904), 2026-12-10).** Rule: [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142). Sketches: [all.png](references/book/all.png), one file per screen in `docs/references/book/`. They are composed by a one-off script from the exported art and the baked font at the game's own geometry; they are not frames of the running game.

| Screen | Left leaf | Right leaf |
| --- | --- | --- |
| Web start | the closed book: the cover with the shield and the title, "Play" under it | |
| Main menu, New Game, Options, Audio | the title; the arms on the main menu, the question on New Game | the rows in the 24 px face, at least 36 to 44 px high; a setting's value on its own line under its name, at the right; on New Game, Cancel first |
| Video, Accessibility | the title and the first two settings | the other settings and Back, from the same top (y 92): the rows do not fit one leaf |
| Controls | the left hand, then Left-handed at y 238 | the right hand, then Back at y 262, where About has it ([#1215](https://github.com/jlogicgames/edgard_in_kimeria/issues/1215)); the hand that is on is boxed in an ink frame |
| About | the title and two paragraphs | two paragraphs and Back |
| A healer scene | both portraits in their frames, side by side, the names and the thread under them | the speaker's words, a page at a time |
| The pre-boss choice | the three ingredients in a row under the thread | the healer's words, then in their place the choices |
| Fifth death in a room | "No! Not like that!" in red | the child's drawing of Edgard lying dead, in red pencil; then the right leaf turns back |
| Ending | two spreads: two leaves of text, then the arms and the last paragraph | |
| Endpaper | "The End" and the child's drawings | the inside of the cover with the child's chalk and the library card in its pocket |
| The pause (D326) | the paused room as an ink drawing, its code under it | Resume, Restart Level, Tale so far, Exit to Menu |
| The map (the front endpaper, D318) | the healer's camp, the Forest and the Swamp | the Fortress and the Steppe, the title and the arms |

- **Margins (author, 2026-12-09):** nothing on a page touches its edge. Menus and the pictures of a healer scene keep to a 224 px column (x 62 to 286 and 354 to 578), between y 36 and 304; the 24 px story text and the healer scenes' words keep the opening's 236 px column (D133).
- **The chosen row (author, 2026-12-09)** carries one shield of the arms, at its left inside the column, and an ink underline under its words (under the whole row for a setting), two pixels thick. Rows are left-aligned, in the 24 px face (the author, 2026-12-10: at 12 px they were hard to read on a phone) and 208 px wide, with no button box on the page, the pause menu's too (D326). An unread page of the tale is marked by the lore page, 16 px, 8 px after the last line of the row's words.
- **The hand that is on** (the author, 2026-12-09, on the built Controls page: without a box it was not clear which one was) is boxed in a frame ruled in ink, a heavy rule and a thin one with a lozenge at each corner (`art/ui/book/ink-frame.grid`, a nine-patch, `ui.InkFrame`), and its text is in the darker ink. The frame moves to the other leaf with Left-handed.
- **The cover** is one picture, 264x316 at (188, 10) on the 640x360 screen (`assets/images/ui/book-cover.png`, `tools/book_cover.py`, `ui.BookCover`): the intro book's leather, a double gilt frame (`art/ui/book/cover-frame.grid`) and the arms of `art/ui/loading/loading-shield.grid` at 2x, the title in gilt `d8c08a` from y 252. "Play" is white on the black at y 332 in the 24 px face (the author, 2026-12-10: at 12 px it could not be seen on a phone); the whole cover and the band under it start the game. While loading, the pixel bar of D212 (58x11 cells of 2 px, as wide as the arms) stands on that line from y 332. It is drawn through the game's picture layout, Nearest: its pixels are whole where the picture's fit is (2x at 1280x720) and not on other sizes, the price of "nothing jumps".
- **The blank between settings** (the author, 2026-12-10): a value stands 10 px under its name, and 18 px of blank (`BookPage.SETTING_GAP`) follow a setting that has a row below it on the same leaf, so the next row starts 34 px or more under the value (38 before Back on the 44 px pages). Video's right leaf then ends at the foot of the page, y 304. Controls has one setting, which stands 26 px or more under the hand over it. The blank belongs to the setting's target.
- **Left and Right** (arrow keys, the pad's D-pad and stick) on Video, Accessibility and Controls go to the row of the other leaf nearest in height; at the outer side nothing happens, there is no wrap, and no value changes. Up, Down and Tab keep their order. Pages with rows on one leaf, the pause among them, do not answer them.
- **The leaf between menu pages:** opening a sub-page turns a leaf from the right (0.4 s); returning (Back, Cancel on New Game, Esc or pad B) flies the same leaf from the left to the right (the author, 2026-12-10). The words turn with it, as in a book: the leaf's front carries the earlier page's right half, its back the later page's left half, both squeezed with it; a page it has not reached keeps its old words, and new ones show only where it has passed. Input is never held, and a turn against the running one takes the leaf from where it is. None with Instant text; the web start screen's Play and leaving a level turn nothing.
- **Video modes** ([Video modes](#video-modes-d214-905)): on a page the book is the picture behind the menu, filtered as the scene; its rows and words, and the turning leaf, take the text treatment.
- **Portraits** are the same pictures in the same frames, drawn at 88 px in a 104 px frame so that both stand on one leaf.
- **Ink:** text `2a1a10`, the quiet text (the listener's name, the other hand) `402e1c`, the child's words `660c08`, each at least 4.5:1 on `b8a47c` and `ad9870`. The child's drawings are `9c2a1c` and are not text.
- **Measured on the sketches, Ukrainian:** the longest healer lines take six lines at 12 px (five in English, six in the other four languages) and end at y 296; the ending's first paragraph does not fit one leaf at 24 px (eleven lines, a leaf holds nine), so it is cut between two sentences (a paragraph break before its last one, in all five catalogs), and the words do not change. In Belarusian "Longer warnings" wraps to two lines in its row. Built, in all five languages: every page of every healer line fits eight lines of 24 px and no line takes more than two pages (`HealerDialogueTest`), every ending leaf fits (`IntroPagesTest`; the Belarusian last paragraph with the closing word under it needs 262 of the leaf's 264 px, with half the opening's paragraph gap).
- **The thread** spans 120 px between the two portraits, under the names, in every scene: the two ends of the 148 px strand of `art/ui/dialogue/thread.grid`, joined ([Dialogue screen](#dialogue-screen-d78-playtest-f3f10-337)). The sheet holds that one frame.
- **Loading between levels is not the book (the author, 2026-12-10):** it keeps the fog and fireflies and "Loading..."; the page turn of sketch `15-loading.png` is withdrawn.
- **The child's drawings** are typed by hand in red pencil (`art/ui/book/child/*.grid`, exported 1:1 by `tools/child_drawings.py`, `ui.ChildMarks`) and drawn Nearest at whole scales: the witch (3x), the small sun (2x) and the small knight (2x) in the lower outer corner beside pages 2, 4 and 5 of The tale so far (on the right leaves the witch stands 11 px and the sun 18 px in from the corner, clear of the [page number](#page-numbers-920)); the forest guardian and a sheet of scribbles (3x, [#1181](https://github.com/jlogicgames/edgard_in_kimeria/issues/1181)) centred at the foot of the two leaves of the Forest chapter, where the book tells it and in The tale so far, never on a torn leaf; the sun and the knight (3x) on the last page; Edgard lying dead (4x) on the fifth death. A drawing never meets the words in any of the five languages (`ChildPagesTest`). The witch stands 8 px lower than the sun and the small knight, into the foot of the page, so that her hat keeps clear of the German words.
- **The chalk on the binding** ([#1289](https://github.com/jlogicgames/edgard_in_kimeria/issues/1289); chosen by the author from three sketches, 2027-01-01: the king before the night and Edgard's belongings, both as a printer's gilt stamp, were the others): two children and their dog at play, drawn by the little reader in pale chalk `c6b896` on the bare board, where red pencil would not show. Edgard has a saucepan for a helmet, its lid for a shield and a stick for a sword; the witch a paper hat and a broom; the dog a paper crown, as King Rufardus; and a smiling sun. Hand-typed grids (`art/ui/book/chalk/*.grid`), laid at 2x (the sun 3x) at the places of `BOARD_CHALK` in `tools/sprite_layouts.py` by `intro_book_sprites.chalked`, baked into both pictures of the board: under the torn leaf 36 and on the ending's last spread, in the same place on both. The three figures stand in a column at the outer side, clear of the page number, the key's name, the stub and the library card; the card covers the sun whole. It has no words and shows only what the opening tells (Edgard, the witch and the king), as the board can be seen from the first time the book is opened. Gate: `BoardChalkTest` in `tools/test_child_drawings.py`.
- **The endpaper** is one picture of the right leaf (`book-endpaper.png`: the binding's board and grain with the chalk, then the card and its pocket from `card.grid`, `card-rule.grid`, `pocket.grid`, `pocket-mouth.grid`). The card and its pocket stand 50 px further left than before [#1289](https://github.com/jlogicgames/edgard_in_kimeria/issues/1289) (card x 32 to 160, pocket 20 to 172 in the leaf), so that the chalk beside them is whole. The card's name takes at most three lines at 12 px; the years are in the child's ink. No found pages are taped back (the author, 2026-12-10). The press on this last page closes the book: the cover lies whole for 1 s, then fades; a fresh press (not before 0.6 s) or a skip cuts it short.

### The pause: the room as an ink drawing (D326, [#1224](https://github.com/jlogicgames/edgard_in_kimeria/issues/1224))

**Chosen by the author on a sketch, 2026-12-28.** `ui.PauseBook` holds the clock and the places, `pause_ink.frag` the look.

- **Place:** the drawing is 236 x 148 at (56, 62) on the left leaf: a part of the screen twice as large round the hero, never past the
  screen's edge, at half its size. One cell of the drawing is four pixels of the art. The room's code (`f-1-2`)
  stands at the foot of the screen, y 340, as in play, and the key list between it and the book ([D342](DECISIONS.md#d342-a-short-room-label-at-the-foot-of-the-screen-in-the-pause-too-1252-2026-12-31-amends-d208-d326)).
- **Ink:** five tones between the ink of the text and the bare paper, their steps softened by a two by two dither; a dark line where a
  light shape meets a dark one; a torn edge of up to 5 px. A night room is brightened first (gamma 0.6), a conversation's bright page is not.
- **Edgard** keeps his colors, the only color on the leaf, with a cell of bare paper round him, so he is found at a glance. The HUD
  is not in the drawing, and a death's or a room change's black lifts as the drawing forms.
- **The way in and back:** 0.4 s each, eased at both ends: the whole screen shrinks to the drawing and turns to ink on the way, and the
  right leaf is uncovered from its outer edge. Resume plays it backwards. None with Instant text.
- **A conversation** (246 x 262 at (50, 30)) turns to ink where it stands: the healer and the thread in ink, Edgard's portrait in color.

### The book's arrows and exit sign (D320, [#1212](https://github.com/jlogicgames/edgard_in_kimeria/issues/1212))

**Chosen by the author on mock-ups over real frames, 2026-12-28.** Every screen of the book shows the way the same (`ui.BookNav`):

- **Arrows:** one solid white triangle, 14 x 16 (`art/hud/touch/book-arrow.grid`), under the book on black: "next" at x 587, "back"
  mirrored at x 83, tops at y 335. Steady, no words. An arrow is drawn only when a press on it acts: in a story and a healer scene once
  the page is complete, in The tale so far where a spread waits, on the map once it waits.
- **Exit sign:** the round button at the top right (606, 22) on every device: the skip sign on the opening, the chapters and the ending,
  a cross (`close.grid`) on The tale so far. On a keyboard or a pad the key is named left of it, on the paper (`Esc`; `Start` for a story,
  `B` for the reader; none over the reader's map). A healer scene and the map have no sign.
- **Controls:** next is Right, Enter, Space, the pad's A and a tap on the page (a story and a scene go on at any other press too); back is
  Left, Backspace, the pad's D-pad or stick left (in a story and a scene also the pad's B; in the reader B returns to the pause menu) and a tap on
  the lower left third of the screen, under y 204.

## Dialogue screen (D78, playtest F3/F10, #337)

**A spread of the book since [#903](https://github.com/jlogicgames/edgard_in_kimeria/issues/903) ([D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)).** The rules of D78 and D142 on who speaks, the thread and the hand-overs stand; the walnut page, the crests, the name plates, the text box and the choice buttons are gone.

**Paper cut-outs on this screen (D132, D318; built; an agent saw the screen in the web build before the final melt sparks; the author saw it in play on 2026-12-28, device not named; a skip and Instant text are still unchecked, [#1201](https://github.com/jlogicgames/edgard_in_kimeria/issues/1201)):** the ingredients, the elixir and the fairy are painted paper cut-outs with a white cut edge, as Edgard on the map; world sprites and the HUD stay pixel art. An invisible reader moves them, never a hand or a cursor, and only one at a time: lifted, carried in small hops (4 px, 6 degrees to either side, 0.12 s a hop, the fairy 0.15 s), set down, and then still. A figure that changes direction turns over like a slip of paper (0.16 s: it narrows to its edge and opens mirrored). On payment the three cut-outs go from their row to the healer's picture one after another, then the elixir from the healer's to Edgard's, from 0.55 s after the dialogue starts and all down by 2.3 s; the fairy (D188, the one-line tale at the start of `forest-0`; one pose, no wing beat, turned over to the left while carried and back when set down) is carried from the healer's window to the far side of Edgard's, never within 8 px of the thread, and rocks twice (5 degrees, 0.7 s) before she lies still. As the elixir is lifted the three ingredients melt into the brew: they fade over 0.4 s while `effects.MeltFx` lets 8 sparks each (gold and the elixir's green, opaque discs of 6 to 9 px, normally blended so they read on the pale page, at most 0.5 s) drift towards where the elixir was laid; this is the reader's fancy, and only the elixir remains. With Instant text the end is shown at once. The masters and prompts are in `art/ui/book-cutouts/`; `tools/book_cutouts.py` clears the haze, trims, resizes and places them into `assets/images/ui/cutouts/` (`items.png`, four 96 px cells; `fairy.png`, 96 px), drawn at 48 px with Linear filtering. It paints nothing (D21). The flight strips in [references/flights/](references/flights/) show the look before D318.

Every healer conversation is one spread of the open book: Edgard's portrait window and the healer's side by side on the left leaf, each
with its name under it, and the speaker's words on the right leaf (the author, 2026-12-10: under the speakers they were too small on a
phone); the silver thread (#228), once the healer has tied it (#495), hangs under the names, from one portrait to the other. First rule: [D78](DECISIONS.md#d78-the-dialogue-is-a-codec-style-storybook-screen-playtest-f3f10-337-2026-11-16).

| Element | Art (`art/ui/dialogue/*.grid` → `assets/images/ui/dialogue-*.png`) | Speaker / listener |
|---|---|---|
| Portrait window | `window`, 32 px nine-patch (insets 12), 104 px at y 36, x 62 and 182: walnut band 8 px, gilt bead, corner rosettes; opening dusk blue `3d4a68` | `lit` / `dim` (every colour × 0.5, the two brightest gilts capped) |
| Name | 12 px text under the window, from y 148 | ink `2a1a10` / quiet ink `402e1c` |
| Words | 24 px text on the right leaf, 236 px wide from y 40, at most eight lines a page and two pages a line | ink |
| Silver thread | `thread`, 120 × 16 at y 162: the two ends of the `spread` strand joined; silver inside an ink edge above and below, 5.5 px sag | not there until it is tied (below); once tied, draws in over each opening |
| Glint | `glint`, 13 × 13 star, rides the thread's end while it is tied and flashes where a hand-over lands (D132); a plain line has none (D195) | |

- **Before the boss:** the three ingredients stand in a row under the thread, 48 px, each with its count at 24 px under it (`1/1`, `12/14`) and no name; a missing one is faded (alpha 0.35). After payment the words of the payment stand under them.
- **Choices:** rows of 120 px on the right leaf from y 48, in 24 px, after the last page of the line; a single one stands between the two places. The chosen one has the shield and an ink underline.
- **Pages:** a blank line in a catalog value cuts a line into pages. The book's [arrows](#the-books-arrows-and-exit-sign-d320-1212) turn them, as they turn lines; a page already read shows whole.
- **The thread is tied on screen ([#495](https://github.com/jlogicgames/edgard_in_kimeria/issues/495), playtest 2026-11-19: "the line between them is unclear"):** the dialogue opens with no thread until the first death is told ([D188](DECISIONS.md#d188-the-start-tale-is-cut-into-short-pieces-told-in-play-773-2026-12-04-amends-d41-d81-d82): the forest-0 start tale is gone). On `HEALER_FIRST_DEATH`, the line that ties it (or on `HEALER_TALE_THREAD_BOSS`, the extra line after Edgard's reply in the first pre-boss meeting of a player who has not died), it draws in from Edgard's wrist to the healer over 1.2 s (`HealerDialogue.THREAD_TIE_SECONDS`) with the glint on its leading end; when it is whole the glint is gone, and no glint runs back along it on this line or any other (#800, D195: the glint means that something passes, never that someone speaks; the lit portrait shows the speaker). The thread stays for the rest of that line, and every later conversation (the short pieces, the farewell, the pre-boss meeting, the victory scene, the boss-retry offer) has it from the opening. No dialogue shows it before that line is told, so a player who has not died yet sees it first on the pre-boss thread line, never earlier (author's decision, 2026-12-04, D188). Leaving the line early leaves the thread whole; with instant text it is whole on the line's first frame; a pause freezes the draw-in.
- **The glint on a phone (#495):** the 5 px star was 3.0 CSS px on a 390 px portrait phone (0.61 CSS px per unit, D137) and went unnoticed. It is now 13 px, 7.9 CSS px there (12.9 in the 844 × 390 landscape side-bar layout), with a white core. On the thread of the book it spans y 162 to 181, under the names (end y 161) and above the ingredients (y 184). The paid screen's arrival flash (D132) is the same sprite and grew with it. `HealerThreadTest` holds the size and the clearances, and that a plain line draws no glint while the tying and a hand-over do (D195).
- **Palette:** walnut `1d120c` `3a2416` `523420` `5a3a22` `7d5534` (`523420` is the window's shadow sides, D134); gilt `6e5226` `a8844a` `d8c08a`, dim gilt caps `44361e` `3e3728` (muted, never the reserved gold
  `ffd23a` or honey `e2b25a`); silver `5d6577` `9aa3b6` `d8dee9` with the book's quiet ink `402e1c` as the thread's edge; at most 16 colours per sheet.
- **Portraits:** 88 px, filling the opening, linear filtering, still; the listener is multiplied by (0.46, 0.49, 0.60).
  The opening is dusk blue, not navy: on the first navy the portraits' dark contours vanished (dimmed healer outline 0.05).
- **Who speaks (D142, [#616](https://github.com/jlogicgames/edgard_in_kimeria/issues/616)):** the highlight alone. The speaker's window, portrait and name are lit or in ink, the listener's are dim or in the quiet ink; nothing
  moves with the speaker and nothing points at them. Both inks are at least 4.5:1 on the leaf (`BookContrastTest`).
- **Tiers (D76 by analogy, `tools/test_dialogue_frame_sprites.py`, layout read from `HealerDialogueView` and `BookPage`):** an element's
  loudness is its loudest colour against the ground it sits on, now the parchment of the leaf. Active (at least 0.28): the speaker's
  bead on the opening (0.40) and window band on the leaf (0.53), and the thread's outline (0.40). Decor (at most 0.20): the listener's
  bead on its opening (0.07). **The listener's window band on parchment (the author, 2026-12-10):** it stays dark, as on the approved
  sketch. A dim walnut band measures 0.58 against the leaf, so the decor limit does not apply to it there; instead no pixel of it is
  lighter than the speaker's and on average it is 0.17 darker (at least 0.15, `test_the_listener_window_is_the_speakers_dimmed`). The dimmed portraits keep an outline of 0.20 and 0.20 against the opening
  (at least 0.15) and are 0.16 and 0.19 darker in mean L than when lit (at least 0.15).
- **Even band (D134, playtest F7, [#537](https://github.com/jlogicgames/edgard_in_kimeria/issues/537)):** the window's visible band is the same on all four sides, lit and dim (`test_the_band_reads_the_same_on_all_four_sides`).
- **Production:** edit a grid, run `python3 tools/dialogue_frame_sprites.py` (exports and the local contact sheet
  `docs/references/dialogue-frame-art.png`, not committed); the tool test fails when an export is stale.
- **Portrait facing:** both portraits face the viewer for now (author, 2026-11-16); the healer is never mirrored, since
  that would move his staff to the other hand.

## The finds count at the level end (D274, [#980](https://github.com/jlogicgames/edgard_in_kimeria/issues/980))

HUD art that is not a HUD sprite: during the 3 s level-end salute the picture shows a page and a coin with "found/total" beside each (D189, D273), on a frame (the author's correction after playing the first build, 2026-12-12). No art was authored for it. The frame is the **lit frame of the healer dialogue's portrait window**, `images/ui/dialogue-window.png` (D78/D134: a carved walnut band, gilt corners, a dusk-blue opening `3d4a68`), drawn by the same nine-patch (`HealerDialogueView.Patch`, 32 px frame, 12 px insets) round the block: the block's bounds plus 12 px on every side, so two rows span 88 to 180 px, and the icons and digits stay where they were (digits white on the opening, about 8.8 to 1). It lies behind the icons and fades with them. It is for contrast on a busy, colourful background. The icons are the **world sprites**, frame 0 of `images/objects/page.png` and `images/objects/coin.png` (16 x 16), drawn at **2x (32 px) with the Nearest filter**, so they stay whole pixels (the coin's 128 px HUD image is linear-filtered and is not used here). The digits are the 24 px `KimeriaChip` tier (D185) with the hints' one-pixel shadow. The rows sit 100 px down the 640 x 360 picture, centred, 32 px high and 4 px apart; they fade with the salute (0.3 s clear, 0.3 s in, 0.4 s out). A kind the level does not hold is not drawn, and the book is not used (D217: the HUD and the salute are not the book). The author may later want detailed HUD icons for this block (the coin already has one in `images/HUD/`, the page has none, D200); that would be new art under `kimeria-art-direction`, not a change to this block's code. The first build (no frame) was played by the author and works; the framed build is judged by measurement only (`LevelEndFinds` tests) and was seen by the author in the run of 2026-12-17 with no remark (#980, closed).

## HUD touch art (D55, D138, D139, D140)

The touch controls are HUD art (separate 64x64 and 32x32 baked sprites, linear filter, never a world sprite). Source grids live in
`art/hud/touch/`, are exported by `tools/touch_control_sprites.py` to `assets/images/HUD/touch/`, and are registered in
`tools/sprite_layouts.py` (`TOUCH_CONTROL_SIZES`); the contact sheet is `docs/references/touch-controls-art.png` (local, not committed).

- **Style (D55):** a cream disc (`fdf3d0`, shade `d2bf84`) inside a 2 px white ring and a dark navy outline (`14122b`), 94% opaque, so it reads on the dark
  strip, the night sky and the ground; the pressed disc is amber (`ffc83a`, shade `c98a10`) and drawn 8% smaller. Glyphs are dark navy; slate
  `3f4670` is the one allowed accent. No new colour.
- **Pictograms on the Action and Ranged buttons (D138, [#492](https://github.com/jlogicgames/edgard_in_kimeria/issues/492)):** the buttons carry no text. One glyph per state
  (`ui.TouchGlyph`): the sword (Action, always), the solid flame with two speed ticks (Ranged, fireball), the stone on a dotted arc with an arrowhead
  (Ranged, carrying), the hollow dashed flame outline in slate (Ranged, empty). Each is a 64x64 disc face with the glyph centred, idle and `-down`, drawn as
  a full-width grid frame (never a mirrored half: the glyphs are asymmetric and are not mirrored in left-handed mode).
- **Rules for a new glyph:** keep it inside 36x36 art px (the cream face is 54 px wide), every stroke, dot and tick at least 4 px (the Ranged button is
  drawn at 0.85 and a 640x360 touch picture at 0.755, so 4 px is 2.6 px at the smallest), contrast against its face at least 7:1 on cream and amber
  (slate on amber is 5.9:1, so a slate glyph turns navy when pressed), and a **shape** that no other glyph shares, so no state relies on colour
  alone. A new state needs its two PNGs, its grids and a `TouchGlyph` constant; `TouchGlyphArtTest` fails without them.
- **Look at it:** open the contact sheet and the exported PNGs at 1x, at 0.85 and at 0.755 before asking for approval; a glyph that needs the 3x
  zoom to be understood is redrawn.
- **Touch tutorial art (D139, [#496](https://github.com/jlogicgames/edgard_in_kimeria/issues/496)):** four more HUD sprites in the same pipeline, registered in
  `TOUCH_CONTROL_SIZES`, drawn by `TouchControls.drawCoach` over the cluster: `hand` and `hand-down` (32x32; a cream pointing hand, navy outline, amber cuff;
  the pressed hand has the finger bent shorter and three amber press rays; the fingertip hotspot is at (13, 2) idle and (13, 5) pressed, the constants
  `HAND_TIP_*` of `TouchControls`), `chevron` (16x16, amber with a navy outline, pointing right; code rotates it for up), `ring` (64x64, amber and hollow,
  outer radius 31, so it clears the Ranged button and the pictogram shows through). The same eight colours as the buttons (cream and shade, amber and
  shade, navy). The hand is the only art that is flipped in code, for the left-handed layout; the drag it shows is always to the screen's right. Each
  reads on the dark bar, the night background and the ground at 3:1 by its fill or its outline (`TouchCoachArtTest`). Timing and conditions: D139.

- **Rotate-the-phone prompt art (D140, [#493](https://github.com/jlogicgames/edgard_in_kimeria/issues/493)):** two more HUD sprites in the same pipeline and the same eight colours, registered in `TOUCH_CONTROL_SIZES`: `rotate-phone` (64x64, a portrait phone of 20x32 px with its white ring, cream body and navy outline, a slate screen showing an amber sun and a navy hill so it reads as "the picture", a speaker slot and a home bar; centred, so it turns about its middle) and `rotate-arrow` (64x64, an amber arc over the upper right with a navy outline and an arrowhead pointing down; the code draws it mirrored on the phone's way back). Drawn by `TouchControls.drawRotatePrompt` into the portrait strip at 72 units, the phone turned 0 to 90 degrees by `batch.draw` with a rotation (`RotatePrompt.angle`, 2 s loop). Both are light on the dark strip. Rule: the arrow must not touch the phone at any angle of its turn, mirrored or not (`RotatePromptArtTest`), so the phone is not drawn larger than the arc leaves room for. Looked at on the dark bar at 3x and at the drawn size at 0, 30, 60 and 90 degrees; the contact sheet shows both.

## Boss health bar (playtest 2 F31, [#543](https://github.com/jlogicgames/edgard_in_kimeria/issues/543))

Author approved variant A, 2026-11-24 (an iron plate with ruby segments). The bar was a hair-line frame with two flat slabs and read as ceiling
decoration. It is native pixel art in the boss's own materials, hand-drawn in `art/ui/boss/*.grid` and exported exactly by
`tools/boss_hud_sprites.py` (sizes in `sprite_layouts.BOSS_HUD_SHEETS`, so `BossHud`, `ELIXIR_OFFSET` and the label fit test are unchanged):

- **Frame** (`frame.png`, 224 x 26): blackened iron (`1e1c2a`, `44425c`, `5c5a7a`, lit edge `9a98ba`) in a 1 px **bone rim** (`d8cab0`, the horn bone), a riveted rim, a brace between
  segment pairs, a mulberry gem (`6e1460`, `b03a8c`) in each end cap and a bone-horn crest (`c8b8a0`) with one ember eye (`ff6b57`) at the top centre.
  The frame is opaque: its well (x 10..213, y 4..21) is the dark backing the twelve segments sit in, so an empty socket and a half segment read
  against one colour whatever scenery is behind (the old frame had a transparent interior).
- **Elixir icon** (`elixir.png`, 16 x 16, [#847](https://github.com/jlogicgames/edgard_in_kimeria/issues/847)): hand-drawn in `art/ui/boss/elixir.grid` (it replaced a pixel copy of the old `Items.png` potion):
  a tall straight-sided phial, light from the upper right, 12 opaque colours, binary alpha: ink `0b0814`, bone stopper and lit right wall (`d8cab0`, `8e8068`), blackened-iron collar and base
  (`1e1c2a`, `44425c`, `9a98ba`) with a mulberry gem (`6e1460`, `b03a8c`) in the collar, green liquid (`14502a`, `2a9a46`, `62d870`) and a glint (`d4ffd8`). It has no ember and no red, so it never
  reads as a health segment or the fireball icon. The green liquid stays (author, 2026-12-05): it matches the green glow of the healer screen. The look as a whole is drawn, not yet accepted by the author; judged in the running game under #847. Seen in play on 2026-12-28; no review of the art was given.
- **Segments** (`segment-filled.png`, `segment-empty.png`, 14 x 16): a faceted ruby (`c41a3a`, `e02a4c`, glint `ffd2d6`) in an iron-dark setting, light from the top
  left; the empty one is the same silhouette as a hollow socket with a ghost of the facets and a lit lower lip, so the fill hides it exactly. Red stays
  health; nothing here is the orange of the fireball icon, so the two counters never read as one. A lost segment's glow and the restore glow are code
  (`BossHud`), tinted additive over these same sprites.
- **Contract:** at most 15 opaque colours each, binary alpha, no dithering, nearest filtering; `validateSpriteArt` checks the sizes and palettes
  (`BOSS_HUD_SHEETS`, the frame in `OPAQUE_BOSS_HUD_IMAGES`).
- **Contrast** (`check_boss_hud` in `tools/check_contrast.py`, row `BossHud:frame`, active tier, outline at least 0.28): the frame is fixed on screen over the boss room, so it is
  measured at every steady camera x of `forest-boss` and at the room's highest and lowest camera y, over the scenery as the game draws it (background lightness
  0.16 to 0.62: the dark sky above and the pale tree band below). The first drawing, with an ink outline (L 0.146), measured **0.101**: the ink sank into the sky. A lit
  iron rim measured 0.178 and still failed; the bone rim measures **0.380** at worst. The fix is in the art (the rim colour), not in the tier. The segments'
  own contrast is a lit gem against a dark socket inside the well: mean OKLab L 0.462 against 0.245, a gap of 0.216 (the pair it replaced, 0.205), pinned at 0.2 by
  `tools/test_boss_hud_sprites.py`.
- **Rejected:** variant B, a bone frame with ember flame segments: bolder, but the flame reads as the fireball HUD icon and fire is the hazards' colour.
- The contact sheet `docs/references/boss-hud/boss-hud-art.png` (made by the exporter, not committed) shows the full and the empty bar at 3x on the night colour.
  Checked in the running game by the author, 2026-11-24 ([#543](https://github.com/jlogicgames/edgard_in_kimeria/issues/543)): the look on desktop and a phone.

## The map of Kimeria (D318)

**Decided by the author, 2026-12-25 ([D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)): the look, the layout, when it shows.** Built; the painting is the author's choice of the candidates. An agent saw it in the web build at desktop and phone size (2026-12-25); the author saw it in play on 2026-12-28, device not named; the checks still open are in [#1201](https://github.com/jlogicgames/edgard_in_kimeria/issues/1201).

- **Place:** a spread inside the front cover, the whole kingdom visible from the start, nothing torn or covered. Left page: the healer's camp, the Forest, below it the Swamp. Right page: the Steppe, above it the Fortress, the title "Kimeria" with the arms.
- **Look:** painted, as the portraits and the maps of old books: pen line and watercolour, smooth washes, no dithering, no pixel art. Besides the portraits, the game's painted pictures are this map, its title ribbon and figures, and the healer scene's paper cut-outs (D318); world sprites and the book's leaves stay pixel art.
- **Stops:** 17, the camp and four in each land. The Forest's are its levels. The other twelve are decoration and promise no number of levels. The road crosses the fold once and no stop or name stands in it.
- **Art and layers:** sources in `art/ui/map/` (five masters: the map, the marks, the ribbon and the two figures, Edgard and the Imp-tree; the prompts, `route.txt`), exported by `tools/world_map.py` to `assets/images/ui/map/`, drawn with Linear filtering.

| Layer, back to front | File | Drawn as |
| --- | --- | --- |
| The painted spread | `map-spread.png`, 1160x596, opaque true colour: the painting multiplied over the book's two leaves, so the fibres, edges and fold run through it | 580x298 over the leaves, with the bookmark's cord on top |
| Stones, dots, crosses, arms | `map-marks.png`, soft alpha, 3x | the road's dots in ink, red where walked; a red cross on each stop left behind; the next stone glows |
| The title's ribbon | `map-marks.png`, soft alpha, 3x | 165x50 under the title, which keeps 8 px of air in its clear middle; only resized (`ribbon-master.png`) |
| Names and title | the baked font | 12 px and 24 px in the book's ink |
| Edgard, a paper figure with a white cut edge | `map-edgard.png`, soft alpha, 3x | 24x36, one drawing: a 2 px hop and a 4 degree tilt at each dot; he faces the way the road goes under him, turning over like paper (0.16 s) where it turns back, and keeps his side on a nearly upright step |

- **Boss figures ([D319](DECISIONS.md#d319-bosses-are-paper-figures-on-the-map-of-kimeria-2026-12-26-amends-d318)):** a land's boss is not painted into the map: it is a paper figure with a white cut edge, as Edgard (`map-<name>.png`, soft alpha, 3x, one `boss <stop> <name> x y` line of `route.txt`). The Forest's guardian, the Imp-tree, barring the way (the author's choice of the drawings, 2026-12-26): 48x64, drawn facing right, feet at (66,162), left of the `forest-4` stop and facing Edgard on it. It partly covers the eagle owl while it stands there. The painted Imp-tree oak gave way to an eagle owl on a stump (the author's choice).
  - **Put down** on the walk to `forest-4`: from 3.2 s, once Edgard stands, to 3.8 s, hopping in from the left edge (2 px hop, 4 degree tilt), then still.
  - **Taken off** on the walk that leaves `forest-4`, the guardian beaten: from 0.4 s to 1.0 s, out over the left edge, before Edgard sets out at 1.4 s; its end overlaps the start of the red road line (0.7 s).
  - **The tale so far** shows it only while the level in play is `forest-4` and the guardian is not beaten. With Instant text each walk shows the end of the move. A press during the walk finishes it, with the figure at the end of its move; the next press leaves.
- **The road is not painted:** `route.txt` types the stops and the road's points by hand, so a later land can move its stops without a new painting.
- **The walk (3.8 s), then the wait:** the book comes up from black (0 to 0.4 s), the road to the next stop turns red (0.7 to 1.4), the figure is moved along it (1.4 to 3.2), stands (a boss's figure is put down then, by 3.8; it is taken off earlier, above). Then the map waits for the player, with the "next" arrow, and never closes by itself ([#1220](https://github.com/jlogicgames/edgard_in_kimeria/issues/1220)): a fresh key, button or tap closes the picture on his stop (0.4 s), then the loading screen or the ending. A press during the walk, after its first 0.3 s, only finishes the walk. With Instant text he stands on the new stop at once and a press leaves without the closing.
- **In The tale so far:** the spread before the first, with the walked road red and Edgard on the stop of the level in play, no walk and no page number.
- **Video modes:** the map is the scene and its names take the text treatment, as on every page.

## Kingdom arms (#350, playtest F12)

The arms of Kimeria, the arms of King Rufardus ([STORY.md, "Kingdom heraldry"](STORY.md#kingdom-heraldry--accepted-2026-11-16-350-playtest-f12)):
a gold sun in splendour with eight straight rays, on a night-blue shield with a gold border, under a royal crown with
red jewels. The author chose it on 2026-11-16 from three options. The reference drawing is `art/heraldry/kimeria-arms.png`:
24×36 native pixel art, 8 colours, binary alpha, ink `0b0814` contour, the gold `ffd23a` of the sun.

One mark, scaled to purpose. The sun always has a round disc and eight rays, so the coin and the arms read as the same
mark. Small things carry the sun alone, because the shield and crown do not read at 7×7. Banner size and above shows the
full arms.

| Use | Form | Tier and colour |
|---|---|---|
| World coin | the sun alone: a white disc, eight navy rays, on the coin's gold face | active (collectable); outline 0.371 from the white rim; no halo |
| HUD coin | the sun engraved in the painted 3/4 coin, in place of the original "C" | HUD illustration |
| Fortress banners and wall shields ([#116](https://github.com/jlogicgames/edgard_in_kimeria/issues/116)) | the full arms, or the sun on blue cloth | **decor** (D76): no ink contour, none of the reserved gold, p90 chroma at most 0.10. A dull ochre sun on grey-blue cloth with a darker blue contour. Only a banner the player interacts with may use full colour, and then it is active and measured as such. |
| World map ([#94](https://github.com/jlogicgames/edgard_in_kimeria/issues/94), [D318](DECISIONS.md#d318-the-map-of-kimeria-in-the-book-and-the-chapters-told-in-their-rooms-2026-12-25-amends-d192-d293)) | the full arms mark Kimeria, at 24x36 beside the title | repainted with the map in pen and watercolour (`map-marks.png`), soft alpha, Linear |
| Ending ([#416](https://github.com/jlogicgames/edgard_in_kimeria/issues/416), [D95](DECISIONS.md#d95-the-sun-on-the-kimeria-arms-lights-up-on-the-ending-page-416-2026-11-17)) | the full arms at 3x above the ending's text; the sun is dark while the page appears and lights with the paragraph that brings the light back | UI art, full colour, Nearest; no dark arms on the opening |
| App icon ([#785](https://github.com/jlogicgames/edgard_in_kimeria/issues/785), [D187](DECISIONS.md#d187-the-app-icon-is-the-kimeria-shield-with-the-sun-on-every-platform-785-2026-12-04-amends-d53)) | the shield without the crown: the arms' own 24×28 pixels at a whole-number scale on every size from 32 px up, and a hand-drawn 16×16 shield with a plain eight-ray sun for the favicon (`art/icon/icon.grid`). Exported by `tools/icon_sprites.py` to the web icons, the Android launcher art (dark square `#141418`, inside the round mask's safe zone), the desktop window icons and the `.ico`, `.icns` and `.png` of the installers | outside the game: UI art, full colour, Nearest, no tier; gate `validateIcons` |
| Menu selection marker ([#415](https://github.com/jlogicgames/edgard_in_kimeria/issues/415), [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142)) | the full arms at native 24×36 (scale 1). **Pages of the book**, the pause menu among them (D326): one, at the left of the chosen row inside the column, with an ink underline. They move with the selection (keyboard, gamepad, mouse hover, touch). Frame `lit` of the strip below through `ui/KimeriaArms`. Allocation: a whole menu frame under 8 B (`AllocationBudgetTest.menuFrame`, [#464](https://github.com/jlogicgames/edgard_in_kimeria/issues/464)). Drawn only by the selected row (`BookMenuTest`) | UI, full colour, nearest filter |
| Web loading screen ([#921](https://github.com/jlogicgames/edgard_in_kimeria/issues/921), [D217](DECISIONS.md#d217-the-book-tells-the-tale-903-904-2026-12-09-amends-d78-d95-d133-d142), which replaces the sky, the stars and the bare shield of [D212](DECISIONS.md#d212-the-web-loading-screen-is-a-hand-typed-pixel-shield-with-a-progress-bar-again-824-2026-12-09-supersedes-d201)) | the closed book on black ([The book tells the tale](#the-book-tells-the-tale-d217-903-904), "The cover") and D212's bevelled gold bar under it. The arms on the cover are D212's hand-typed 58x92 grid (`art/ui/loading/loading-shield.grid`, 14 opaque colours, moon light from the upper right) at 2x. The bar: ink outline `0b0814` on the columns of the arms' outer ink, a 2-cell bevelled gold frame, an ink seam, a 50x3 track filled in whole cells by three gold bands with a lit last cell. The fill follows the queue at most 1.6 per second (`KimeriaPreloader.FILL_SPEED`), with no hold after it. The title appears once the font and the catalog have arrived; with no art the bar still shows | UI art, full colour, **Nearest**; no tier |

The ending's frames are one strip, `art/ui/arms/arms.grid` → `tools/arms_sprites.py` → `assets/images/ui/kimeria-arms.png`
(six 24×36 frames: dark, ember, glow, kindle, lit, flare; 10 colours, binary alpha). Frame `lit` is the reference drawing
pixel for pixel, and only the sun changes between frames (`tools/test_arms_sprites.py`). The put-out sun is a black disc
`12142c` with a cold ash rim `464e70` and no rays; the crown and the gold border stay gold in every frame, because they
are metal, not light. Code draws the strip through `ui/KimeriaArms` at a whole-number scale.
[Frames at 8x](references/kimeria-arms-frames.png).

## Falling platform splinters (#444)

When the rotten log or the rotten branch gives way, `EnvironmentFx.splinters` throws 6 splinters from the break (the middle of the
platform, 40 % of its height under its top edge): `KIND_GRIT` squares of 1.5 to 2.5 px that fly 8 to 22 px, alternately left and
right, and fall to between the platform's resting bottom edge and 12 px under it (the closest floor under a shipped platform is
16 px down), fading over 0.35 to 0.6 s while the platform drops away from them. Each wood has its own three colours, taken from its
sheet: the log `8a5a30`/`c08a4c`/`efe6c4`, the rotten branch `7a6e6c`/`b8ad9c`/`efe6c4`; no accent hue and no screen shake (it is
not an impact). They share the level's grit pool (48; a full pool drops its oldest speck). Sound: [SOUND_DIRECTION.md](SOUND_DIRECTION.md),
"Platform crack".

The Swamp's crust (#1267) is no wood: `EnvironmentFx.crumbs` throws 6 crumbs of 1.5 to 2 px off the whole width of the broken piece, 2 to 9 px to the side and down into the water, in the straw and the peat of
`bog-crust.grid` (`c9b483`, `a08a5c`, `6e5a3a`; its darkest, `463824`, vanishes over the water). Behind a runner at most 35 are alive at once in the grit pool (`EnvironmentFxTest`).

## Forest trap sprites (#230)

First-pass native sprite sets for the D42 forest traps, hand-drawn for this remake (the DOS
screenshots were consulted only for silhouettes and readability, nothing was copied).
Nothing draws them yet: the code tickets #231-#235 load them through the inert
`SpriteSheets.TRAP_*` constants. Each set is one horizontal strip,
`assets/images/objects/trap-<name>.png`, native size, indexed with at most 16 palette entries
including binary alpha (guard contract in `tools/sprite_layouts.py` `FOREST_TRAP_SHEETS`, checked
by `validateSpriteArt`). Frame order is the order in the table.

| Sheet | Frame size | Frames (in order) | Notes |
| --- | --- | --- | --- |
| `trap-stump` | 16×16 | idle1..idle4, windup1, windup2, windup3, spent | exploding stump: idle tell (#346: a crack with a dull-red `7a1a14`/`b3201a`/`d8461c` ember pulsing and a 1 px `5b5870`/`9a97ad` wisp rising, 0.25 s a frame), then cracks, smoke, glow; charred remains |
| `trap-bomb` | 16×16 | idle1, idle2 | round iron bomb with a bone fuse and a smouldering tip (dull red / orange, no flame: the lit state is the D7 warm tint flash drawn over it); the blast is the `BombExplosionEffect` shader, not a sprite |
| `trap-root` | 16×24 | idle1..idle4, windup1, windup2, windup3, spent | exploding root, same idle tell (ember crack down the root, wisp from its tip) and wind-up language |
| `trap-blast` | 32×32 | blast1..blast12 | 12 steps (#250): pale ball, orange ball with sparks, burst of puffs with a ground ring, fire mushroom under a dark-brown smoke cap, brown smoke saucer, ring, fade; the gameplay blast is 64×64 px, so draw at 2× (nearest) or keep the sprite as the visual core |
| `trap-thorn-root` | 16×24 | hidden, peek1, peek2, rising, up | bone-coloured stake; peek1/peek2 is the wobble |
| `trap-thorn-tuft` | 16×16 | calm, bristle, spiked | crimson-magenta stems with bone tips, deliberately not green like the bushes |
| `trap-bramble` | 16×24 | rest, rustle1, rustle2, cane1, cane2, tip | creeping bramble (#364, D89): a clump of the tuft's magenta canes rooted in a face on the left, bone tips always showing (rest), shifting and poking a first then a second tip (the warning); the arm is `cane1`/`cane2` alternating behind `tip` at the current extent; drawn mirrored for `root=right`; active tier, outline in `forest-1-bramble` (`check_contrast.py`, all six frames): rest 0.419, worst 0.414 (`cane1`, `cane2`) |
| `trap-branch` | 32×16 | resting, rustle, sag, falling | a crooked tan limb with forked twigs and violet leaves (#556, D150). resting and rustle carry the at-rest cue (#361): a pale raw-wood wedge opening into an ink crack at the joint and a leaf bunch under its trunk side; rustle = leaves shift, sag = the limb hinges down and the split gapes; falling = the torn-off piece, no pale wood. The leftmost 11 columns of resting are the stub left on the trunk (`FallingBranch.STUB_WIDTH`, pinned by `tools/test_forest_trap_sprites.py`); grid `branch.grid` |
| `trap-perch` | 32×16 | perch, perch-left | the sound branch (#349, D80): living bark in lengthwise streaks with a knot, a pale walkable top line, tapering to a leaf tuft at its tip (dark leaves `3a5e22`/`2f5a2c` with pale moonlit tips `c4e89a` on top, the darker leaf pixels on a lit edge taking the moon rim, #594); nothing hangs under its middle (#556); outline 0.318 at worst (was 0.299); grid `perch.grid` |
| `trap-rotten-perch` | 32×16 | intact, crumble1, crumble2, and their copies for the left of a trunk | the rotten branch (D80): dead grey wood tapering to a broken tip, a mid-top split with a pale splinter, one pale tan dry leaf `d9a688` under the tip (#594; away from the fungi's reserved honey); outline 0.330 at worst (was 0.299); grid `rotten-perch.grid` |
| `trap-stone` | 16×16 | stone, cracked | boulder and impact frame: two halves with a gap, no crack on a face of the stone, because marks there read as an eye and a mouth (D343); the boss's rock lands in the same frame |
| `trap-stone-lip` | 24×8 | loose, broken | the falling stone's at-rest cue (#360): a cracked rock lip with the stone's crown wedged in it, then the empty socket; centred on the stone's column at the stone's own start y, where the stone appears and drops from (D194, #792; no `lipTop`; on screen with the hero on the floor; forest-0 y 112 under a soil block, #550, D131, raised a tile by D194; forest-2 y 48 and 96 under drawn dirt blocks); stone palette; with a grit trickle (`KIND_GRIT`, dark `34314a` and light `d8d6e8` specks) while armed |
| `trap-deadfall` | 32×16 | tied, strain, slip, swing, caught | the trip-line deadfall's log (#363, D88): a 24×10 bark log seen broadside with its end grain (`e8c890`/`9c6a34`) on the left; tied/strain/slip carry the bone lashing (`efe6c4`/`b8ad9c`) up to the bough, strain adds frayed fibres, slip draws the log one row lower; swing has three bone speed streaks on its trailing side; caught has a frayed cord stub. Rope eyes at x 8 and 23, row 4. Active tier, worst outline 0.410 tied (forest-1-deadfall; the same over the old sky and the D92 background) |
| `trap-deadfall-bough` | 112×24 | bough | the bough the deadfall hangs from: the sound branch's bark (`4a2e1c`/`8a5a30`/`c08a4c`), two bone rope knots at x 40 and 55, a bare snag from its underside to (8, 17) where the log ends, a leaf tuft at the thin end; its thick end grows from a `Decor:trunk` (D122): no end grain since 2026-11-21 (a sawn end read as cut), it swells a row up and down into a dark bark collar open at the frame's edge (`J`, never moon-rimmed), 7 px over the bark; mirrored for `swing=right`. Outline 0.464 when drawn, 0.452 over the D120 layers before the collar, 0.430 after |
| `trap-deadfall-vine` | 24×8 | taut, tugged, cut | the trip vine: bone (`efe6c4`/`b8ad9c`) between two dark pegs, 4 px over the floor; tugged into a V during the warning, cut in two after the release. Outline 0.323 taut |
| `trap-deadfall-rope` | 1×8 | rope | a twisted bone cord strip the game stretches and rotates from a knot to a log eye (as the silver thread's strand) |
| `trap-rolling-trunk` | 48×48 | turn1, turn2, turn3, turn4 | rolling trunk (#951, D221): a thick cut log seen end on, its face offset up and right with the bark body as a crescent at the lower left so it reads as a heavy log, not a wheel; eccentric rings, notched bark rim, four cracks that turn 22.5° a frame while the light and the contour stay put; the moon rim on the up and side contour (`RIM_SHEETS`). Active tier (`check_contrast.py`, `RollingTrunk`) |
| `trap-rolling-trunk-stake` | 8×24 | whole, strain, snapped | the stake that holds the resting trunk: whole, bent in the second half of the warning, snapped as it rolls; drawn for a trunk on its right and flipped in code for the other side (its rim light flips with it) |
| `trap-rolling-trunk-lip` | 8×4 | left, right | the worn lips of the hollow a rolling trunk rolls over (#951, D221): drawn by the trunk itself, found at load, 1 px under the floor line over each top corner of a hollow, six columns over the floor and two over the hollow; the pale top row rounded off in the floor tiles' own colours (cream `e1cfa5`, moss `8e8a50`, earth), no rim |
| `trap-shadow` | 24×8 | small, medium, large | near-black ground shadow, one ink, 12, 18 and 24 px wide (growing warning; the boss's rocks, the magpie's cone and the stalactite's drop use it too, D245, D313). `GroundShadow` draws it 75 % opaque with its top row on the floor line, over the pale lip, never scaled, cut to its floor (D323); measured by `check_ground_shadows` |
| `trap-puffball` | 16×16 | idle1, idle2, swell1, swell2, burst, spent | spore puffball (#558, D125): a crimson, pear-shaped spore sac of the danger family (`2a0612`, `4a0c22`, `86101f`, rose `b85a80`, `c87896`) with a chimney mouth and veins in the lethal lime (`5fa02a`, `a6e04a`, `e6f26a`); two breaths, two swell steps, the torn `burst`, the empty `spent`; its spores are particles (`effects.PuffballFx`), not a sprite; 10 colours, 11 with the rim |
| `trap-vine` | 24×40 | hang, swing-left, swing-right | anchored top centre; pendulum by swing frames or rotation; the left contour pixel of the stem and knot is the dim olive `4a4a18` in every row, not ink (a lit edge, #594; `swing-right` mirrors it, the game draws only `hang`), outline 0.350 at worst (was 0.300) |
| `trap-log` | 32×16 | intact, crumble1, crumble2 | rotten log bridge, same footprint as `platform.png` |
| `trap-honey-fungus` | 24×16 | idle1, idle2, idle3, swell1, swell2, spent | harmless honey fungus: three honey-brown caps, bone stems **with rings** (#295, D63; drawn by `HoneyFungus`, the sprites still await the author's review; seen in play 2026-12-28) |
| `trap-hive` | 24×32 | rest, shake1, shake2, release, bare, falling, fallen | hanging hive (#365, D90): a paper wasp hive in the danger family (rose and crimson, never the walk cue's straw) on a bough drawn into the top 5 rows, the bough the frame's top edge; the bough's root (column 0) swells into a 2 px collar over rows 0-5 that lies 4 px over a `Decor:trunk`'s bark (D122; the root column `J` is never moon-rimmed, so no pale cut crosses the joint; outline 0.432 before, 0.395 after, at worst); `shake2` and `release` show stinger tips; `bare`, `falling` and `fallen` are the knock-down; specks are `KIND_GRIT` particles |
| `trap-stingers` | 8×16 | fall1, fall2 | the hive's lethal band, drawn a row at a time from the mouth to the solid, the pattern moving down with the stream: rose `c87896` shafts with ink `0b0814` tips (the tips are what read on the mid-blue sky: 0.401) |
| `trap-fissure` | 16×12 | rest1, rest2, warn1, warn2, vent, spent | ember fissure (#366, D91): an ash crust on the floor line (top = floor − 4) with a pale `d8d6e8` sky-facing rim and a glowing slit; the frames step the slit through the ember palette (dull red at rest, pulsing every 0.5 s; orange, then yellow with the lips lifted in the warning; white-hot `vent` during the jet; sooted `spent` for 0.4 s after); the rising and falling sparks are `KIND_GLOW` particles. Drawn for the night of D92: the light rim and the ink crack against the floor carry the outline, not ink against the sky |
| `trap-ember-jet` | 8×16 | jet1, jet2, top1, top2 | the fissure's lethal column, drawn a row at a time up from the floor line (`jet1`/`jet2` swapped every 0.05 s so the flame climbs) under the 8 px tip (`top1`/`top2`, the upper half of the frame): orange `f07a1a` and yellow `ffd23a` edges around a white-hot `fff4b0` core, a red-orange `d8461c` fleck inside |
| `trap-leghold` | 32×16 | open, rattle1, rattle2, snap, shut, rearm | leg-hold trap (#561, D128), DISGUISED: five big bone teeth `efe6c4` on an iron jaw `a9b3d0`/`4a4f6a` under dry leaves, an iron chain and a low stake (D343, #1254; the jaw arcs of D197 before it); `rattle1`/`rattle2` shiver the leaves and teeth; `snap` throws the leaves and springs the jaws up 14 px, teeth interlocking; `shut` the folded dull jaws; `rearm` the leaves settling back; moon rim on the iron's top edges only; outline 0.433 at worst, two teeth on their own 0.665 and 0.668 (D76); grid `art/objects/forest-traps/leghold.grid` |
| `trap-lance-root` | 16×12 | rest1, rest2, warn1, warn2, vent, spent | lance root (#562, D129): a bark burl on the floor line with crimson heartwood pulsing in a dark hollow; `warn1`/`warn2` the lips lifting and the bone tip rising; moon rim; outline 0.449 at worst; grid `lance-root.grid` |
| `trap-lance-shaft` | 8×16 | shaft1, shaft2, top1, top2 | the lance root's lethal column, drawn a row at a time up from the floor line like the ember jet: pale bleached-wood edge round crimson heartwood with dark bark rings (an ink outline vanishes on the night), `top1`/`top2` the 8 px bone tip in the upper rows; no rim (a repeating tile); 0.529 and 0.482 at worst; grid `lance-shaft.grid` |
| `trap-false-honey-fungus` | 24×16 | idle1, idle2, idle3, swell1, swell2, spent | poisonous look-alike: same tuft and size, sulphur-yellow to orange caps with a green tinge, olive gills, greenish stems, **no ring**, a bump on the big cap (#295, D63; drawn by `FalseHoneyFungus`; its lethal cloud is `effects.SporeCloud`, particles plus a shader, no sprite) |

**Bomb:** the stump and root sets replace the glass-bottle bomb in the tutorial (#233, D47: `ExplosiveStump`/`ExplosiveRoot` use these sheets, the blast frames are drawn at 2x). The `Bomb` trap type stays separate (D51) and has its own redrawn sprite, `trap-bomb` (#263, D60); the glass bottles in `images/Items.png` are no longer drawn (the sheet is removed, the elixir icon was redrawn by hand as `ui/boss/elixir.png`, #847; the coin moved to `objects/coin.png`, #350).

**Honey fungus pair (#295, D63), built (phase 2, 2026-11-13); the sprites await the author's review** (seen in play 2026-12-28, no review given). Sources `art/objects/forest-traps/honey-fungus.grid` and `false-honey-fungus.grid`, previews `docs/references/forest-traps/honey-fungus-preview.png` and `false-honey-fungus-preview.png` (the strip at 6x on the night, canopy and trunk backgrounds, and at 1x). Both are 24×16 with six frames: three idle frames (same silhouette; **currently only `idle1` is drawn**: the runtime now modulates its brightness with a smooth sine glow on the level clock instead of swapping frames, because the author found the frame swap blinking; `idle2` and `idle3` are unused, kept in the sheet and not redrawn), two swell frames for the D7 telegraph, and a deflated `spent` frame. They are near twins on purpose: the same tuft and footprint; the honey fungus has rings on its stems and honey-brown caps, the false one has no rings, sulphur-yellow to orange caps with an olive tinge, olive gills and a small bump on the big cap. Not a fly agaric, not the purple healer Mushroom (D43), not the spore puffball (a crimson sac since #558, D125, once a pale round cap). The lethal burst is drawn by `effects.SporeCloud` (below); the harmless burst is golden particles, so it needs no sprite. **As built:** the `HoneyFungus` and `FalseHoneyFungus` objects draw the strips (`idle1` tinted by a smooth brightness glow on the object's own clock, 2.5 s period, 0.80 to 1.0 since D92 (#430: the moon rim must stay over the active floor at the dimmest glow on the night; it was 0.55, and before that 0.8, found too subtle by day), the same for both; the two swell frames over the shared warning; `spent` after the burst); the harmless burst is 16 golden `KIND_GLOW` particles, the lethal burst is `SporeCloud` (it first used `trap-spores` at 24x24, then a swirling shader haze, #296; sparks and a ring since D152). Remaining: static scenery look-alikes are [#299](https://github.com/jlogicgames/edgard_in_kimeria/issues/299); the swell duration comes from `TrapWarnings` and is tuned by [#300](https://github.com/jlogicgames/edgard_in_kimeria/issues/300).

**Spore puffball redrawn (#558, D125, approved by the author, 2026-11-22).** Playtest F19: the pale cap on a stem read as food, and its cloud sprite as a yellow blob. Now a crimson sac in the danger family with the lethal lime inside it, so the poison is visible at rest; it breathes (0.6 s a frame), swells in two steps with lime specks leaking from the chimney in the second, tears open (`burst`, 0.25 s) and deflates (`spent`). The spores are two `KimeriaParticleSystem`s (`effects.PuffballFx`): crisp 1 to 2 px `KIND_GRIT` squares drawn with `Shaders.whiteQuad()` over the whole 20x20 lethal rectangle from the first lethal frame (40 spores, a jet of 6 out of the chimney, a `KIND_GLOW` flash), plus a `KIND_SMOKE` haze of 8 puffs; spores and puffs are kept up while the cloud is lethal and everything is cleared with the hitbox (D5). No shader layer. It is told apart from the false honey fungus by motion: an upward jet, grit squares and a haze here, radial sparks and a ring there (D152). The sheet `trap-spores` is removed. Every frame and the release at 4x over forest-1: `docs/references/forest-traps/puffball-concept.png` (a CPU model of the release, so an approximation of the GPU image). Contrast (D76, `check_contrast.py`): outline 0.655 to 0.686 at the shipped placements (was 0.625 to 0.653).

**False honey fungus spore burst (#608, D152, final: card and built look approved by the author, 2026-11-27).** Playtest 3 found the swirling shader haze of #296 an ugly whirlwind; it is replaced by sparks and one ring (`effects.SporeCloud`). Live simulated particles and a ring, not sprite art (they depict no object). Palette unchanged: `e6f26a` bright (half of the sparks), `a6e04a` mid (35 %), `5fa02a` dark (15 %). **Sparks:** 36 `KIND_SPARK`, all out of the cap tuft (the middle of the lethal square) at once and in all directions: 24 reach 75 to 100 % of the way to the square's edge along their direction (corners included), 12 stop at 30 to 65 %. A square head of 1.6 to 2 px (shrinking to 60 %) drags a streak up to 5 px long that closes into the head; normal blending, drawn with `Shaders.whiteQuad()`. They fly fast and brake (`1 - (1 - t)^4`: about two thirds of the way in the first 0.25 s), then almost hang, opaque until 0.7 of their life and dimming to 0.45 at its end. **Ring:** one, from the tuft to a 12 px radius, 3 px wide and thinning, over 0.4 s, lime, through `effects.RingPool` and the existing `shockwave.frag`; without that shader only the sparks are drawn. Everything is cleared the frame the 1.0 s hitbox ends. **Why it stays inside the hitbox (D5):** every spark starts and ends half its largest size inside the square, moves on the straight line between and drags its streak back along it; the ring's quad is the square itself (tested every frame, `SporeCloudTest`). **Apart from the others:** the harmless fungus rises as soft golden glows; the puffball throws an upward jet, grit squares, a haze and a flash and keeps feeding its cloud, here it is one radial burst with a ring, no haze and no flash. The mushroom, the swell, the sound and the timing are unchanged. Frames from the web build (the burst from its first frame to its end, zoomed 5x, frame numbers of the capture): `docs/references/forest-traps/false-honey-fungus-burst-web.png`.

**Palette (shared families, each sheet uses at most 15 colours + transparency):** near-black
contour `0b0814`; wood `4a2e1c / 8a5a30 / c08a4c`; ember `7a1a14 / b3201a / d8461c / f07a1a / ffd23a / fff4b0` (the two dim reds are the stump and root idle tell, #346: red at rest, orange and yellow only in the wind-up); the ember fissure uses the same steps, red at rest, orange and yellow in its warning and jet, #366);
smoke and stone `2a2638 / 34314a / 5b5870 / 9a97ad / d8d6e8`; bone `efe6c4 / a89c78`; thorn tuft
`c2307a / 6e1650`; spores `a6e04a / 5fa02a / e6f26a`; honey fungus caps `e2b25a / c08a4c / 8a5a30`, false honey fungus caps `dcdc50 / d2a62c / 8f8a26`, its greenish stems `d4dc9c / 98a468`; vine `8a8a2a / 4a4a18`; leaves `3b2a5c / 7a5ab0`.
Warm ember, bone and magenta were chosen to separate the traps from the dark night, purple
canopy and cyan trunks of the forest backdrop.

**Sources and tools:** the drawings are `art/objects/forest-traps/<name>.grid`, one character
per pixel, hand-authored (a text-format pixel file; frames, palette and an optional left-half
`mirror` / `flip` symmetry aid are described in `tools/forest_trap_sprites.py`).
`python3 tools/export_object_sprites.py` writes the 1:1 masters `art/objects/trap-<name>-pixel.png`,
the runtime sheets and contact sheets `docs/references/forest-traps/<name>-preview.png`
(x6 on night, canopy and trunk backgrounds plus a native-size row). Contact sheets are not committed (git ignores them):
the `-preview.png` files this document names appear when the exporter runs; the few hand-made ones that no tool draws are tracked. `tools/test_forest_trap_sprites.py`
checks grid, layout and shipped PNG agree.

**Conflicts with the sprite guard / process flagged:**

- The guard's spirit says new world art comes from imagegen/source artwork and rejects PIL
  painting in `tools/`. No image generator was available, so the art was drawn as text pixel
  grids. `tools/forest_trap_sprites.py` only parses and converts them (no ImageDraw, no
  `putpixel`), so the scanner passes, but a reviewer may argue this is still hand-painted art
  by code-adjacent means. The scanner was not loosened.
- The blast is drawn at 32×32 native, not the 64×64 gameplay blast area. Every blast frame's lowest opaque row is the frame's last row, and `ExplosiveTrap.render` stands the 2× frame on the trap sprite's bottom (#255), so the blast sits on the stump's base and floor line instead of starting underground (the hit square stays centred on the object; `docs/references/forest-traps/blast-on-floor-preview.png` shows stump and floor).
- Vine swing frames: `swing-left` is hand-laid, `swing-right` is a mirror copy; the left/right
  stem offsets were laid out systematically rather than drawn freehand.

**Quality (after the review fixes):** the sprites are text pixel grids under
`art/objects/forest-traps/` drawn by hand and converted, not imagegen artwork. Final enough to
integrate and playtest: stump and thorn root (the stump's third wind-up frame is now bright
cracks and heavy smoke on an intact stump, so the blast frames carry the explosion; the root's
wind-up follows the same rule), thorn tuft, stone, puffball. Acceptable but rough, to be
redrawn by a human artist: root (reads as a spike), blast (redrawn in #250 after the author disliked the first one: 12 frames, fire mushroom and brown smoke saucer in the spirit of an author-supplied reference, nothing copied; **the blast is 32×32
and needs 2× nearest scaling to cover the 64×64 gameplay blast area**), spore clouds (cloud3 is
now an irregular puff), shadow (a k/d checker standing in for translucency at first;
one ink drawn translucent on the floor's lip since D323), vine (thin stem, small thorns,
mechanical swing) and log.

Run the sprite tests the way the project runs its tools tests:
`python3 tools/test_forest_trap_sprites.py` (like `python3 tools/test_sprite_art_guard.py`;
`python -m unittest tools.<name>` does not work for any tools test because they import sibling
modules).
