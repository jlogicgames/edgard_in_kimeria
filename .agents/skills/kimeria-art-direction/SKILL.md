---
name: kimeria-art-direction
description: Creates and reviews Edgard in Kimeria portraits, gameplay sprites, items, projectiles and illustrations with separate native pixel-art world sprites and detailed HUD/portrait artwork. Use for new or revised game artwork and any visual placeholder for a world object.
---

# Kimeria art direction

Read [art direction](../../../docs/ART_DIRECTION.md) and the relevant
[original DOS references](../../../docs/ORIGINAL_DOS.md) before drawing.
How art fits the rest of the game's style (readable before lethal, a hazard warns and answers):
[the style system](../../../docs/STYLE_SYSTEM.md). A trap's at-rest frame is VISIBLE by default (D71,
[TRAPS.md](../../../docs/TRAPS.md)): a silhouette or colour no scenery shares, in the "active" contrast tier
(D76 and the "Contrast tiers" section of ART_DIRECTION.md; gate `python3 tools/check_contrast.py`, `validateContrast`).
Open levels are at night (`2c3f66`, D92): measure over it, and where an ink contour falls under the floor give the sheet
the moon rim through its exporter flag (`tools/moon_rim.py`), never by hand; keep a trap's ink cue out of it (`RIM_KEEP`);
the hero and every monster take it on top edges only (D168, D176), with a typed glint lower down only where the gate needs one;
decor and the foreground take the depth palette instead (D120: a neutral dark palette with real hues, leaf green, bark brown,
moss; never near black, never grey or slate; a trunk kind keeps 0.02 from the terrain colours, D130, so a tree never reads as ground),
and the scenery layers turn bluer, lighter and greyer with depth;
the giant `edge-giant-*` foreground leaves are the only blurred art (D143: `blur=` in the grid, baked at export), in `foreground-near-<room>` at factor 2.2, clear of open pits, hiding at most 35 % of a sharp piece (50 % at a
resting camera); the HUD draws over every layer and needs no clearance; for a layer or foreground change follow
[kimeria-parallax](../kimeria-parallax/SKILL.md);
use [kimeria-trap-design](../kimeria-trap-design/SKILL.md) for anything that can kill.
The author clarified the scope on 2026-10-22 after seeing detailed icons used in
world gameplay. Choose the asset's destination BEFORE choosing a style or reference.
Portrait approval does not authorize the same treatment for gameplay sprites.

## Three distinct asset contracts

- **World gameplay:** inspect the actual shipped sprite sheets (`assets/images/Items.png`,
  the hero sheets `assets/images/hero/` (D168: Hero Knight 2, CC0, recoloured by `tools/hero_sprites.py`) and the
  relevant map tiles). Preserve native tiny pixel
  art, low resolution, a very limited palette, solid outlines and hard pixel boundaries.
  New small items normally use 8×8, 8×16 or 16×16 canvases (up to 32×32 when the object
  warrants it), at most 16 palette entries INCLUDING transparency, binary alpha,
  no antialiasing, no gradients, no dithering and nearest filtering. Draw them at native
  logical dimensions or integer multiples; never shrink detailed portrait/HUD artwork
  into a gameplay object. Existing sheets contain multiple frames/palettes; inspect a
  frame rather than imposing a global 16-color limit on an entire legacy sheet.
- **HUD inventory icons:** separate 128×128 exports, at most 256 palette entries including
  transparency, clean detailed illustration, no dithering, linear filtering in the small
  HUD slot. Use the world sprite as the identity reference: the Bat ingredient stays a dried
  bat wing in a corked jar (an item, never a creature: #345) and the purple mushroom a mushroom
  (healer ingredients, D43). The tiny world sprite
  remains unchanged; its detailed HUD counterpart is a different asset/path.
- **Dialogue portraits / illustrations:** preserve the accepted richer remake/remaster
  style and character identity described below. Portrait runtime exports stay 256×256,
  up to 256 palette entries, with linear filtering. Coarse NES blocks are superseded
  for these illustrations only, not for world gameplay.

Use original GAMEPLAY sheets as world-style references. Detailed portrait masters
are references for illustrations, not a world sprite style baseline. For HUD icons,
combine the original item identity with a clean remastered finish. Record each asset's
category, native dimensions, palette, alpha and filter. Inspect the actual exported
pixels and the in-game result, not just the high-resolution source.

## Branches grow from trunks (D122)

A sprite drawn as a branch or a bough leaves its root open at the frame's edge, where it lies over a `Decor` trunk's bark. A branch
on a trunk blends into the bark at its root (D130): its last 5 to 8 px ramp through a half step into the trunk's red-brown bark
and flare into a collar, the outermost column the trunk's furrow `220e09`; put the ramp keys in `RIM_KEEP` in
`tools/forest_trap_sprites.py`, or the moon rim draws a pale cut across the joint. Rot, cracks and break cues stay off the joint. See `docs/ART_DIRECTION.md`, "A branch always grows from a trunk (D122)".

## Trees and crowns (D162)

About one tree per screen: a trunk under a big crown hung at y 0 and centred on it, no opaque crown pixel within 12 px of gameplay,
over a solid block or play tile or outside its room; the decor contrast limits hold at every camera, mirrored crowns measured as
drawn. Kinds, placement table and accepted gaps: `docs/ART_DIRECTION.md`, "Trees and crowns"; gates `DecorTest`,
`check_tiled_links.py`, `validateContrast`.

A leaf crown types where its leaves are, a `leaves x y w h` line under its frame, so the wind's gusts light it (D163); then run
`python3 tools/wind_spots.py` (`validateWindSpots`).

## Viewpoint of interactive objects

The author specified on 2026-10-23 that actionable world objects are seen on the
hero's left-hand side, with their working face readable to the viewer. The latest
lever revision explicitly selects **three-quarter (3/4) view**, superseding its
previous en-face/front-only requirement. Since #413 it is a floor lever: a block
standing on the ground (top, front and right side visible) with an iron handle
leaning right for on and left for off, drawn in `art/objects/lever.grid`; do not
return to a thin profile, a wall mount or bilateral frontal symmetry. Preserve the
same base, pivot, angle and canvas registration across both poses, with the base's
bottom row on the floor line.
Other interactive objects retain the existing front-facing default unless their
own design is revised; do not silently redraw every item because the lever changed.
Check the selected viewpoint in prompts, tiny runtime exports and actual gameplay.
Keep native pixel-art constraints, and keep character/HUD/portrait style separate.

## Group related frames and keep selected sources

Pack the states/animation frames of one object into one registered sprite sheet,
with a documented order, shared palette and fixed base/pivot. Load regions of that
texture; do not make separate texture files for the lever's up/down states.
Keep unrelated objects separate, and never mix nearest-filtered world art with
linear-filtered HUD art. Preserve selected source masters/sheets and exact prompts
for reproducible exports. Remove rejected iterations, unused masters and obsolete
or duplicate verification captures; update their documentation links at the same time.

## Gameplay artwork must be a sprite

Physical game artwork (characters, enemies, items, weapons, torches, rocks,
projectiles and scenery) must be an authored raster sprite/animation loaded from
`assets/images/`. Reuse suitable existing artwork or use the imagegen skill.
Do not replace it with `renderHolder`, coloured white quads, tinted particle dots,
ShapeRenderer/Pixmap drawings, SVG/Canvas/PIL/Java2D shape painting or any other
code-generated silhouette. This rule includes prototypes and small objects;
"temporary", "simple" and "only a few pixels" are not exemptions.

Inspect existing assets and style references before generation. Keep transparent
masters and the exact generation prompts under `art/`; export the selected drawing
repeatably. Code may crop alpha, resize or quantize an authored image without
inventing its drawing. Validate the actual in-game silhouette, contrast, filtering
and alpha in both relevant renderers. A missing sprite is missing work; do not
silently substitute procedural artwork.

UI frames/focus rectangles, debug collision measurements, blank GPU storage and
truly time-varying VFX are separate categories. They carry interface geometry,
measurements or simulated/transient state, rather than an object's authored identity.
They may use primitives for that purpose. A torch's flame particles may be procedural;
its physical handle/head must be a sprite. A static dot is not a stone/projectile
sprite, and calling an object an "effect" does not change the category.

Run `python3 tools/check_sprite_art.py` (or `./gradlew validateSpriteArt`). The
project's PostToolUse/Stop hook and release-build gate reject primitive object-art
sources, including newly named helpers, and validates the new world/HUD PNG contracts. Art sources in `tools/` and
`art/` may copy and resize authored artwork, never paint it (`ImageDraw`, `putpixel`, Java shape painting, or a numpy pixel-grid render). The one
argued exception is `tools/loading_arms.py` and its two outputs (D201: the web loading screen's one-off UI illustration, not a world object, sprite or
HUD icon; deterministic, regenerable, replaceable by an imagegen master: only the piece table in `ui.LoadingArms` and its test change; lost: hand-drawn nuance and prompts), named in
`ART_SCRIPT_EXCEPTIONS` of `tools/check_sprite_art.py`; a second procedural script needs its own decision and entry (the gate is a tripwire for the common grid idioms, not a proof; review catches the rest). Do not weaken the gate to make an item pass;
replace the item drawing with artwork. New legitimate UI/VFX permissions must name
the exact method and primitive kind and explain what non-art state they carry.

## References and portrait continuity

Inspect the actual original identity reference and the current detailed masters
in `art/portraits/`, accepted by the author as the future style baseline on 2026-10-22.
Use both as image inputs: DOS art establishes identity;
remaster masters establish consistent finish, contours, shading and palette family.
Keep the warm ochre/brown tones, black hair/shadows and red accents, recognizable
face proportions and character silhouettes. Preserve Edgard's long black hair,
narrow red headband and angular clean-shaven face; preserve the healer's age,
bald crown, very long ochre beard and red hooked staff. Avoid generic fantasy
redesigns, photorealism, 3D/anime styling, noisy texture and dithering.

For raster creation or substantive edits, use the available image-generation skill.
Keep selected high-resolution transparent masters in the repository and record exact
prompts/reference roles. Current portrait exports are 256×256 PNGs, at most 256 palette
entries including transparency, with no dithering. `tools/PortraitExport.java` performs
the repeatable export; use [portrait instructions](../../../docs/PORTRAITS.md).
Use the established master as a style reference for the next related image rather
than reconstructing the style from a text prompt alone. Keep new characters' unknown
design choices distinct from documented original-artist facts.

Compare the export with its DOS identity source and the other remastered characters,
then inspect it in its actual dark dialogue frame at game size. Use the rendering
skill for desktop/web orientation, transparency, scaling and paused presentation;
use the dialogue skill for speaker/text behavior. Record author artwork review for
each revision separately from automated/layout checks. Approval of an older image
does not automatically approve a new revision.

## Named export and sprite formats

Use `SpriteSheets` for runtime frame geometry and `tools/sprite_layouts.py` for
exports/PNG contracts. Keep frame dimensions separate from TMX cells and collision
bodies; retain measured palm/head/clip tables as named authored data. Follow
[parameter ownership](../../../docs/NAMED_PARAMETERS.md), run the named-parameter
check (it reads every script under `art/`, with or without PIL), and compare exported pixels after a format refactor.
