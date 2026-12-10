# Detailed HUD inventory icons (2026-10-22)

Mode: built-in image generation tool, transparent output. These are UI illustrations,
never world sprites. Runtime files: `assets/images/HUD/{coin,bat,mushroom,fireball}.png`,
128×128 indexed, at most 256 entries including transparency, no dithering, linear
texture filtering in matching 32 px item and ammunition slots.

Identity references: the coin is a nearest-enlarged crop from original `assets/images/Items.png`
(0,0,16,16). The Bat and Mushroom icons (D43, replacing the chicken and key) are not generated.
The Bat icon is the Bat wing jar (#345, 2026-11-16, accepted): `bat-master.grid` is a hand-drawn 128×128 pixel
grid (19 colours; the grid format of `tools/forest_trap_sprites.py`). Its jar, wing vertices and shading bands were
placed by hand and laid into the grid by a one-off scratch script; pores, glints and twine shine were set per pixel.
The Mushroom icon (2026-12-10, accepted, replacing the world frame smoothed up by Scale2x and bicubic, which read flat beside
the jar and the coin) is `mushroom-master.grid`, a hand-typed 128×128 grid in the same format (22 colours): the world
sprite's identity (purple cap with pale spots, cream stem, ink `1b1226` outline 2 px thick) lit by the moon from the
upper right. The cap carries seven shading bands from `3c1850` to `e0a8ea` and a specular arc; eight irregular spots
each with its own shade and darker lower-left edge, the six in the light also with a glint (the two in the
cap's shadow have none); a lit lip at the far rim; gills in 2 to 3 px runs that converge toward the stem (`3a2034` to `86606e`)
with a thin cap lip along the near rim; under the cap's shadow a pale stem with a pleated, scalloped ring, fibres and
a glint; a bulbous foot with soil smudges. Every run and pixel was chosen by hand; the rows were typed as
run-lengths and expanded 1:1 by a scratch decoder, with no shape, gradient or noise computed.
`bat-master.png` and `mushroom-master.png` are their grids converted 1:1 (`grid_master` in
`tools/export_object_sprites.py`); the exporter crops each to its opaque bounds and fits it to 128×128 like
every icon here. No image-generation prompt exists for either. The retired chicken and key
icons were removed with their masters.
The original world sheet remains unchanged. Export via `python3 tools/export_object_sprites.py`.
The detailed fireball source is `fireball-master.png` in this directory; its
selected-source prompt is recorded below. It is used only for the HUD.

## coin-master

Reference role: the corresponding original item crop establishes identity.
Selected source: `exec-7becbdf6-9b76-4d06-b132-7fcc70969d47.png`; stored as `coin-master.png`.

**Repainted with the Kimeria sun (#350, 2026-11-16, approved by the author).** No image generator was available, so the
painted master below was edited, not regenerated. The hooked "C" engraving was filled with the face's own gold
(diffused in from the surrounding face, then the face's own brush texture from a clean patch to the right of the C).
The sun of the Kimeria arms (STORY.md, "Kingdom heraldry") was then engraved in the centre: a raised pale-gold disc in
an engraved ring, and eight tapering rays. The rays are foreshortened to the face's 3/4 ellipse (x scale 0.84). The
engraving reuses the C's own dark recess texture, inner shadow and bright bevel. The same disc and eight rays are on the
world coin (`art/objects/coin-pixel.png`). The exact prompt below produced the original painting.

Exact prompt of the original painting:

> Create a detailed HUD inventory icon for Edgard in Kimeria, a beautiful hand-painted remaster of the gold coin in reference image. Reference establishes identity: a thick gold coin seen nearly front on with slightly angled right rim, inner dark hooked C-shaped engraving, white-yellow highlights. Preserve its simple silhouette. Rich controlled golden shades, strong dark contour, smooth clean illustration, readable at 32 pixels; source intended for 128x128/256-color HUD export. Centered single isolated coin filling most of square canvas, true transparent background, no shadow outside, no text or labels, no extra items. This is UI art, NOT low resolution gameplay pixel art.

## fireball-master

Selected source: imagegen `exec-6e69a005-3ffa-4e89-8c44-0df8ffc0419b.png`.

Exact prompt:

> One isolated magical fireball projectile sprite for a 2D side-view fantasy game. Compact round golden-white hot core surrounded by orange-red tongues of flame, a short tapered trailing flame pointing LEFT so the projectile travels RIGHT. Strong single clear silhouette, broad hand-painted colour shapes with restrained highlights, dark red edge for sky readability. Genuine transparent background, no black rectangle, no cast shadow, no floor, no environment, text or other objects. Fill 85 percent of square canvas. Finished warm ochre/red fantasy DOS-remaster artwork, clean natural contours, not photorealistic, no gritty noise or dithering. Must remain legible in a 16 by 16 logical-pixel in-game slot. This raster replaces a code-coloured glowing dot.

