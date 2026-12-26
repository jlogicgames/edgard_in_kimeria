---
name: kimeria-art-direction
description: Creates and reviews Edgard in Kimeria portraits, gameplay sprites, items, projectiles and illustrations with separate native pixel-art world sprites and detailed HUD/portrait artwork, and the painted book art (map, paper cut-outs); the agent generates raster art itself and never asks the author to. Use for new or revised game artwork and any visual placeholder for a world object.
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
the giant `edge-giant-*` foreground leaves are sharp pixel art like every piece (D143; the blur was dropped, #970), in `foreground-near-<room>` at factor 2.2, clear of open pits, hiding at most 35 % of a sharp piece (50 % at a
resting camera); the HUD draws over every layer and needs no clearance; for a layer or foreground change follow
[kimeria-parallax](../kimeria-parallax/SKILL.md);
use [kimeria-trap-design](../kimeria-trap-design/SKILL.md) for anything that can kill.
The author clarified the scope on 2026-10-22 after seeing detailed icons used in
world gameplay. Choose the asset's destination BEFORE choosing a style or reference.
Portrait approval does not authorize the same treatment for gameplay sprites.

## Make the pictures yourself

Never ask the author to generate a picture in Codex, ChatGPT or any other tool, and never hand them prompts to paste: the
author corrected exactly this on 2026-12-25. Raster art (paintings, portraits, paper cut-outs) is yours to generate from
Claude Code, through the Codex CLI and its built-in `image_gen` tool (the ChatGPT login, no API key). The author asked for
picture work to run in sessions of its own, on Opus.

One run, one picture, each in its own empty scratch folder:

```bash
/Applications/ChatGPT.app/Contents/Resources/codex-cli/bin/codex exec --ignore-user-config -m gpt-6.3-astra \
  -c model_reasoning_effort=low --skip-git-repo-check -s read-only -C "$run_dir" \
  -i "$ref1" -i "$ref2" -- "$prompt" < /dev/null > "$run_dir/log.txt" 2>&1
```

- `--ignore-user-config` and `-m`: the local Codex settings may name another model and server, without the image tool.
- `--` ends the list of `-i` references; without it the prompt is read as one more file.
- The picture lands in `~/.codex/generated_images/<session id>/`; the log prints the session id.
- Start the prompt with the instruction used before: use the built-in `image_gen` tool, exactly one image, the size wanted,
  highest quality, the attached images as references in this order (give their absolute paths), pass the prompt below word
  for word, run no shell commands, draw nothing with code, use no API key. For a cut-out add "a real transparent background
  (set transparent_background to true)".
- The tool has no size setting: a size asked in words is not always what comes out. Check each file.
- A correction is an edit: attach the chosen picture and write "Keep this picture exactly as it is. Change only: ...".
- A usage limit ("You've hit your usage limit ... try again at <time>", HTTP 429) is not a reason to hand the work over:
  set a timer for the reset time, then run the same command again. Say in one line that you are waiting, and until when.

Recipes and prompts that worked, to copy before writing new ones: [the map](../../../art/ui/map/generation-prompts.md),
[paper items](../../../art/ui/book-cutouts/items/generation-prompts.md),
[the paper fairy](../../../art/ui/book-cutouts/fairy/generation-prompts.md).

Fallback when the Codex limit is reached: the local ComfyUI (`/Applications/Comfy Desktop.app`, install in
`~/ComfyUI-Installs/ComfyUI`) with Qwen Image 2.1 (`~/ComfyUI-Shared/models/`), driven over its HTTP API. Tested on one item on
2026-12-25: native transparency, no limit, 8 to 10 minutes a picture, one usable picture in four and none better than Codex.
Start the server headless on 127.0.0.1 with `--disable-api-nodes --disable-all-custom-nodes`, its own `--base-directory` and
the app's extra model paths, and stop it afterwards; use the shipped `image_qwen_image_2_1_*` templates, not the author's saved
workflows. Generate anew rather than edit, give only the hero figure as the style reference, describe the finished paper shape
rather than the cutting, expect several seeds. It takes much swap: do not run it beside Gradle or browser tests.

## Painted book art and paper cut-outs

The author's taste, learned on 2026-12-25:

- The book's illustrations are painted and detailed, like the portraits: no pixel art, no dithering. World sprites and the
  HUD stay pixel art, and so do the book's leaves built from grids (D318): do not repaint those unasked.
- The map is a whole double-page endpaper, as in classic adventure books, with the names lettered on it (in the game, by the
  baked font: the painting itself is generated without text) and a ribbon under the title only.
- Figures and items in the book are paper cut-outs like `art/ui/map/edgard-figure-master.png`: uncut white paper in the
  narrow places scissors cannot enter, a slightly uneven scissor edge with soft corners, never an even sticker outline,
  and no waves or torn paper.
- A paper figure does not flap or animate frame by frame: one drawing, which is moved.

Keeping the batch:

- Show the author previews at the real sizes, beside the hero figure and on the parchment they will lie on, **before**
  wiring anything into the game.
- A chosen file is `*-master.png`; drafts and rejected pictures go under `candidates/` and are never committed (nothing
  ignores them, so stage by path).
- Each batch gets its `generation-prompts.md`: every file, its references in order, the exact prompt, the Codex thread id.
- Scripts may crop, key, clear the faint alpha haze (alpha 1 to 9) and resize (with premultiplied alpha: transparent pixels
  carry hidden colours). They never paint (D21, D318).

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
`assets/images/`. Reuse suitable existing artwork or generate it yourself ("Make the pictures yourself").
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
`art/` may copy and resize authored artwork, never paint it (`ImageDraw`, `putpixel`, Java shape painting, or a numpy pixel-grid render). Besides the portraits, the painted pictures are the book art of D318: the paper cut-outs (`art/ui/book-cutouts/`, exported by `tools/book_cutouts.py`, which only clears the alpha haze, crops, resizes and places them) and the map of Kimeria with its title ribbon and figures: authored masters in `art/ui/map/`, a true-colour spread with no 256-colour limit, exported by `tools/world_map.py`, which only crops, keys, scales, places and multiplies them (D318; card: `docs/ART_DIRECTION.md`, "The map of Kimeria"). There is no exception (D212): the book's cover is composed from hand-typed grids (`art/ui/book/`, `art/ui/loading/loading-shield.grid`) by `tools/book_cover.py`, which only places and resizes them, and `ART_SCRIPT_EXCEPTIONS` of `tools/check_sprite_art.py` is empty; a procedural art script needs its own decision and entry (the gate is a tripwire for the common grid idioms, not a proof; review catches the rest). Do not weaken the gate to make an item pass;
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

For raster creation or substantive edits, generate the picture yourself ("Make the pictures yourself").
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
