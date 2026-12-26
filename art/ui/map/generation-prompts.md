# The painted map of Kimeria: what to paste into the image generator

Three pictures are needed: the **map**, the **figure of Edgard**, and the **small marks**. Do the map first and choose one; the other two take it as their style reference.

## Pictures to attach

| Picture | Path | Role |
| --- | --- | --- |
| Layout guide (no words on it) | not committed | where things stand; **not** a style |
| Healer, painted master | `art/portraits/healer-master.png` | style: contour, shading, warm colours |
| Edgard, painted master | `art/portraits/edgard-master.png` | style; for the figure, also who he is |
| Arms of Kimeria | `art/heraldry/kimeria-arms.png` | the marks sheet only |

Do not attach pixel mocks, because the generator copies their pixels, or a guide with labels, because generators copy words.

## 1. The map

The prompt below is the one of 2026-12-25 and asks for an oak with a face. Since D319 no boss is painted into the map: the shipped `map-master.png` is the edit of section 4, with an eagle owl where the oak was. A new prompt asks for no boss.

Size **1536x1024** (landscape), opaque, highest quality. Order of attachments: guide, healer, Edgard.

> Paint the map from the endpapers of an old illustrated adventure book for children: a hand-drawn picture map of a fantasy kingdom, in fine brown-black pen line with transparent watercolour washes.
>
> Image 1 is ONLY a layout guide: it shows where things go. Do not copy its flat colours, its hard edges, its outlined boxes or its grey strip. Images 2 and 3 are the STYLE references: match their fine drawn contours, their smooth connected shading, their rich but restrained colour and warm ochre-brown family, so that the map looks painted by the same artist for the same book.
>
> BACKGROUND: pure white everywhere that is not painted. The picture will be printed over parchment, so do not paint parchment, paper texture, stains, burnt or torn edges, a page, a book, a frame or a border. Leave the top 11 percent and the bottom 11 percent of the canvas completely white. The washes fade out softly and unevenly towards white, as real watercolour does.
>
> THE LANDS. The map is one spread of two pages. Each land has about the same size.
> Upper left, THE FOREST: an old dense wood, dark pines and broad oaks drawn as many small individual trees in loose groups, deep greens. In it: a small travellers' tent with a camp fire at the far left near the top; a great fallen mossy log; a heap of grey rocks near the upper right of the wood; a grey wolf howling on a rock in the lower right of the wood; at the far left, a huge ancient oak, much larger than the other trees, whose hollow trunk looks like a stern face.
> Lower left, THE SWAMP: still dark pools with soft reflections, reeds and bulrushes, bare drowned willows, thin mist; muted blue-green and grey.
> Lower right, THE STEPPE: open rolling grassland, waves of pale feather grass bent by the wind, low burial mounds, one weathered standing stone figure in its right part; dry gold and ochre.
> Upper right, THE FORTRESS: bare crags and a steep hill with a dark many-towered fortress on top, small lit windows, a wide gate at the foot of the walls; cold violet-grey stone. It is the largest and most striking thing on the right page.
> At the very top right corner a small full moon in a soft patch of night blue.
> Neighbouring lands melt into each other: trees thin out into reeds, grass climbs into rock.
>
> OPEN GROUND FOR THE ROAD: the pale winding band in image 1 is open, almost empty ground: only the lightest wash, a few grass strokes, nothing tall. Do NOT draw a road, path, dots, dashes, footprints, stones in a row, arrows or markers there: they are added later. Trees and rocks stand beside this band and never on it.
>
> KEEP EMPTY AND WHITE four places of image 1, where names are printed later: the white corner at the upper left above the wood; the white box at the lower left of the swamp; the white area at the upper left of the right page, beside the fortress; the white box at the bottom of the steppe.
>
> THE FOLD: the vertical grey strip in the middle is where the pages meet. Let only pale ground wash run through it, no object, no tree, no detail.
>
> LIGHT: soft light from the upper right on everything, shadow on the left sides.
>
> No text, letters, numbers, names, compass, scale, title, banner, coat of arms, people, signature or watermark anywhere. No pixel art, no blocky edges, no dithering, no halftone or stipple dots, no photographic texture, no 3D render, no cartoon outlines, no modern flat vector look.

**Choose** the picture on which: the four lands read at arm's length; the band is open the whole way; nothing stands in the fold; the four name places are white; there is no lettering. A road that lies a little differently is fine, because the game's road is moved to fit the painting. **To correct one thing**, send the chosen picture back with: "Keep this picture exactly as it is. Change only: ..."

### Map candidates made on 2026-12-25

Made with the Codex CLI (`codex exec`, its built-in image_gen tool, no API key), started in an empty folder. The tool has no size or quality setting; all four came out at 1536x1024, opaque. The layout guide and the candidates are not committed. The author chose candidate A, kept untouched as `map-master.png` until D319 replaced it (section 4).

| Picture | Attached, in order | Prompt | Codex thread |
| --- | --- | --- | --- |
| candidate A, `map-master.png` | the layout guide, `art/portraits/healer-master.png`, `art/portraits/edgard-master.png` | the prompt of section 1, word for word | `01a2ab58-b524-7501-873b-e35b671347e2` |
| candidate B | the same three | the same prompt, a second run | `01a2ab58-b524-7251-ba58-0fd266408dd4` |
| candidate C | candidate A only | edit C below | `01a2ab5a-eb4b-78d1-b1a7-96df0e10d485` |
| candidate D | candidate B only | edit D below | `01a2ab5a-eb4b-7b72-905f-4283e8f365d6` |

Instruction to Codex before the prompt, for A and B:

> Use your built-in image_gen tool to generate exactly one image, 1536x1024 landscape, opaque, highest quality, with the three attached images passed as reference images in this order (image 1, 2, 3). Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.

Instruction to Codex before the prompt, for C and D:

> Use your built-in image_gen tool to edit the one attached image: pass it as the only reference image, by its absolute path <copy of the picture>. Output one image, 1536x1024 landscape, opaque, highest quality. Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.

Edit C:

> Keep this picture exactly as it is. Change only: (1) The winding open ground is now a tan, sandy colour and looks like a painted road. Bleach it to almost pure white with only the faintest trace of warm wash and a few thin grass strokes, its edges dissolving softly into the grass, reeds and rocks beside it, so that it reads as empty unpainted paper and not as a road. Keep its course and width. (2) The background and the open ground have a faint paper grain: remove it, clean pure white, no paper texture. (3) The vertical strip in the middle of the picture, between the forest and swamp on the left and the mountains and steppe on the right, is a yellow-tan wash: make it almost white too, and let the trees, reeds and rocks on both sides end before it. (4) Make the empty white place under the swamp at the lower left, and the one under the steppe, a little taller: the water and the grass above them end a little higher. Everything else stays the same: every tree, the tent and camp fire, the log, the rocks, the wolf, the oak with a face, the swamp, the mounds, the stone figure, the fortress, the moon, the pen line, the colours and the light. No text, no path, no dots, no new objects.

Edit D:

> Keep this picture exactly as it is. Change only: (1) The winding open ground is now a tan, sandy colour and looks like a painted road. Bleach it to almost pure white with only the faintest trace of warm wash and a few thin grass strokes, its edges dissolving softly into the grass, reeds and rocks beside it, so that it reads as empty unpainted paper and not as a road. Keep its course and width. (2) The background and the open ground have a faint paper grain: remove it, clean pure white, no paper texture. (3) The vertical strip in the middle of the picture, about 6 percent of the width, is the fold of the book and must be empty: remove the trees, willow twigs, reeds, rocks and grass that reach into it from both sides, so that the forest and swamp end a little further left and the mountains and steppe begin a little further right, with only a faint pale wash between them. (4) The tallest pine tops of the forest and the highest tower's flag reach too near the top: make those few a little shorter. (5) Make the empty white place under the swamp at the lower left, and the one under the steppe, a little taller: the water and the grass above them end a little higher. Everything else stays the same: every tree, the tent and camp fire, the log, the rocks, the wolf, the oak with a face, the swamp, the mounds, the stone figure, the fortress, the moon, the pen line, the colours and the light. No text, no path, no dots, no new objects.

## 2. The figure of Edgard

He is a **little paper figure the reading child moves over the map**: one drawing, a white cut edge round it. No walk frames are needed, and generators do not keep several frames alike.

Size **1024x1536**, transparent background. Attach: Edgard's master, the chosen map.

> A small paper cut-out figure of the hero in image 1, for a child to move over the map in image 2. Full figure from head to feet, one single figure, walking to the RIGHT in a clear mid-stride pose, seen in three-quarter view. The same man as image 1: stern angular clean-shaven face, long straight black hair, thin vivid red headband, bare tanned chest and arms. Blue cloth trousers, brown leather boots, a plain straight sword held low in his hand and close to the body. Slightly large head and simple strong shapes, so that he still reads when only 36 pixels tall. Drawn in the same fine pen line and watercolour as image 2, light from the upper right.
> The whole figure has an even, slightly uneven-cut white paper edge, about 4 percent of its height wide, following the silhouette closely. Transparent background outside that edge. No base, no stand, no cast shadow, no text, no other object. No pixel art, no 3D, no anime.

## 3. The small marks

Size **1536x1024**, transparent background. Attach: the chosen map, the arms of Kimeria.

> A sheet of six separate small drawings on a transparent background, in two rows of three, wide empty space between them, each centred in its cell, in the pen line and watercolour of image 1.
> Top row: (1) a flat round stepping stone seen slightly from above, plain grey-brown, drawn in pen. (2) The same stone, same size and angle, softly glowing warm pale gold. (3) A rough X made with two strokes of a child's red pencil, waxy texture, slightly crooked.
> Bottom row: (4) one short thick dab of the same red pencil, a soft oval. (5) One short thick dab of brown-black ink, a soft oval of the same size. (6) The coat of arms of image 2, repainted in this style without changing its design: a night-blue shield with a gold border, a gold sun with a round disc and eight straight rays, a gold crown with red jewels on top.
> No text, no numbers, no grid lines, no shadows. No pixel art.

### Figure and marks made on 2026-12-25

Made as the map was, with the author's choice `map-master.png`. All files are untouched originals with a real alpha channel; only the two masters in bold are committed.

| File | Attached, in order | Prompt | Codex thread |
| --- | --- | --- | --- |
| figure candidate A | `art/portraits/edgard-master.png`, `map-master.png` | section 2, word for word | `01a2ab60-d93d-7aa3-ad6c-c1d772aad893` |
| figure candidate B | the same two | section 2, a second run | `01a2ab60-d93d-7493-90f3-9d94753e168d` |
| **`edgard-figure-master.png`** | figure candidate A | figure edit | `01a2ab62-1a0c-74f0-a110-fb0a00ee2773` |
| marks candidate A | `map-master.png`, `art/heraldry/kimeria-arms.png` | section 3, word for word | `01a2ab60-d93d-7ae3-a591-8219ca1197b0` |
| marks candidate B | marks candidate A, the arms enlarged 20 times (480x720, nearest neighbour) | marks edit B | `01a2ab62-1a0c-7421-baba-ddbe58835884` |
| marks candidate C | marks candidate B | marks edit C | `01a2ab63-1669-7bf0-a490-bf60fa53afcb` |
| **`marks-master.png`** | marks candidate A, the arms enlarged as above | marks edit D | `01a2ab63-b80b-7542-bf74-d19bdf74744f` |

Instruction to Codex before every prompt (size 1024x1536 for the figure, 1536x1024 for the marks):

> Use your built-in image_gen tool to make exactly one image, <size>, highest quality, with a real transparent background (set transparent_background to true). Pass the attached images as the reference images, in this order, by these absolute paths: <paths>. Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.

Figure edit:

> Keep this picture exactly as it is. Change only: (1) The white paper edge round the figure is far too thin. Make it about three times as wide, an even border of about 4 percent of the figure's height, following the silhouette with smooth scissor-cut curves, solid opaque white. Small gaps, such as between the arm and the body, may close up with white paper. Make the figure a little smaller on the canvas so that the whole wide edge fits with empty space on every side. (2) The sword is too short and looks like a dagger: make the blade a plain straight sword of full length, about one and a half times as long as now, still held low and close to the body, pointing the same way. Everything else stays the same: the man, his face, hair, red headband, pose, blue trousers, boots, the pen line, the colours and the light. Outside the white edge everything is fully transparent: no glow, no shadow, no specks, no background.

Marks edit B:

> Keep the sheet in image 1 exactly as it is. Change only the jewels of the crown on the coat of arms, so that they match the coat of arms in image 2: one large square red jewel in the middle of the crown under its central point, and four small red jewels in a row, evenly spaced, along the darker gold band at the foot of the crown. Remove the two round jewels on the left and right points. Everything else stays the same: the crown's three points, the shield, its gold border, the sun with eight straight rays, both stones, the red X, the red dab, the dark dab, their places and sizes, the pen line and the colours. The background stays fully transparent: no haze, no specks, no paper, no shadows.

Marks edit C:

> Keep this sheet exactly as it is. Change only the second drawing of the top row, the golden stone: give it back a soft warm pale gold glow close around it, an even halo about as wide as one fifth of the stone's height, that fades smoothly to full transparency. The stone itself keeps its shape, size, angle, place and outline, the same as the plain stone beside it. Everything else stays the same: the plain stone, the red X, the red dab, the dark dab, and the coat of arms with its one large square red jewel and four small red jewels on the crown's foot band. The background stays fully transparent: no haze, no specks, no paper, no shadows.

Marks edit D:

> Keep the sheet in image 1 exactly as it is, including the soft warm gold glow around the second stone of the top row. Change only the jewels of the crown on the coat of arms, so that they match the coat of arms in image 2: one large square red jewel in the middle of the crown under its central point, and four small red jewels in a row, evenly spaced, along the darker gold band at the foot of the crown. Remove the two round jewels on the left and right points. The gold glow belongs to the second stone alone: the plain stone, the red X, the red dab, the dark dab and the coat of arms have clean edges with no glow round them. Everywhere else the background is fully transparent.

### Title ribbon made on 2026-12-25

The instruction to Codex before each prompt was the one used for the figure and marks, with the size 1536x1024; all six came out at 2172x724. The first two were about ten times as wide as high instead of five, so two edits made the ribbon taller. A first run of ribbon edit 1 made no picture (usage limit) and was repeated.

| File | Attached | Prompt | Codex thread |
| --- | --- | --- | --- |
| `candidates/ribbon-a.png` | `map-master.png` | ribbon prompt | `01a2ac06-c655-74f3-9fa4-6e401ab61da9` |
| `candidates/ribbon-b.png` | `map-master.png` | ribbon prompt, a second run | `01a2ac06-c667-73d3-93c5-1d9aaf271ea2` |
| `candidates/ribbon-c.png` | `candidates/ribbon-b.png` | ribbon edit 1 | `01a2ac6d-2916-7d40-a968-5c6e93535ed0` |
| `candidates/ribbon-d.png` | `candidates/ribbon-c.png` | ribbon edit 2 | `01a2ac6e-20af-7de0-ac1f-b351a3df08ac` |
| `candidates/ribbon-e.png` | `candidates/ribbon-d.png` | ribbon edit 3 | `01a2ac95-8452-78a0-b3d8-97ccbec7fe0b` |
| **`ribbon-master.png`** | `candidates/ribbon-e.png` | ribbon edit 4 | `01a2ac96-5872-7cb1-bc26-a4715d2253e0` |

`candidates/ribbon-d.png` (5.2:1) was the first `ribbon-master.png`. On the map the 24 px title touched its edges, so edits 3 and 4 made the ribbon taller (3.3:1). The author chose the taller ribbon, so that the title stays at 24 px.

Ribbon prompt:

> A blank title ribbon for the hand-painted map in image 1, as on the maps of old illustrated adventure books. Image 1 is ONLY the style and palette reference: the same fine brown-black pen line, the same soft watercolour, its warm ochre and parchment colours. Do not draw any of the map.
> One single flat horizontal banner, seen straight on, perfectly level, not waving and not arched. It is long and low: about five times as wide as it is high, filling most of the width of the canvas and centred on it, with empty space on every side. The front panel is one long plain rectangle with straight, parallel top and bottom edges and takes up at least 80 percent of the whole width. At each end the ribbon folds back once behind the panel, a small darker ochre-brown fold, and ends in one short forked tail with a simple V cut, set slightly lower than the panel. The left and right ends mirror each other. Simple strong shapes that still read when the ribbon is only 30 pixels tall.
> The front panel is light parchment cream, almost even in tone, only a breath of warmer wash along its edges, and completely empty, so that dark ink lettering can be printed on it later: no letters, no lines, no ornaments, no creases, no stains there.
> Fully transparent background outside the ribbon. No glow, no halo, no cast shadow, no paper, no other object. No text anywhere. No pixel art, no 3D render, no glossy or satin look, no modern flat vector look.

Ribbon edit 1:

> Keep this ribbon in its drawing, pen line, colours and light. Change only its proportions: it is much too low and long. Make the whole ribbon exactly twice as tall at the same length, so that its total height is one fifth of its total width (for example 2000 wide and 400 high). The plain front panel becomes twice as tall and keeps its full length, still at least 80 percent of the whole width; it stays one plain light parchment-cream rectangle with straight parallel edges, completely empty, no lines, no creases, no ornaments, no letters. The folds and the short forked tails become taller with it but do not become longer: each end stays within one tenth of the whole width, and left and right mirror each other. The pen line keeps its thickness; do not stretch it. Fully transparent background outside the ribbon: no glow, no halo, no shadow, no other object.

Ribbon edit 2:

> Keep this ribbon in its drawing, pen line, colours and light. Change only its height: it is still too low for its length. Make the whole ribbon one and a half times as tall at the same length, so that from the top of the panel to the lowest tip of the tails it fills about 60 percent of the height of this canvas. The plain front panel grows taller and keeps its full length, still at least 80 percent of the whole width; it stays one plain light parchment-cream rectangle with straight parallel edges, completely empty, no lines, no creases, no ornaments, no letters. The folds and the short forked tails become taller with it but not longer: each end stays within one tenth of the whole width, and left and right mirror each other. The pen line keeps its thickness. Fully transparent background outside the ribbon: no glow, no halo, no shadow, no other object.

Ribbon edit 3:

> Keep this ribbon in its drawing, pen line, colours and light. Change only its height: it is too low, a line of large lettering would touch its edges. Make the whole ribbon clearly taller at the same length, about one and a half times as tall as now, so that from the top of the panel to the lowest tip of the tails it fills about 85 percent of the height of this canvas, with a narrow empty strip above and below. The whole ribbon is then only about 3.4 times as wide as it is high. The plain front panel takes nearly all of the added height and keeps its full length, more than 80 percent of the whole width, so that it is about 4 times as wide as it is high; it stays one plain light parchment-cream rectangle with straight parallel edges, completely empty, no lines, no creases, no ornaments, no letters. The tails become taller with it but not longer: each end stays within one tenth of the whole width, forked with a simple V cut, folded once behind the panel, and hangs only a little below the panel; left and right mirror each other. The pen line keeps its thickness. Fully transparent background outside the ribbon: no glow, no halo, no shadow, no other object.

Ribbon edit 4:

> Keep this ribbon in its drawing, pen line, colours and light. Change only its height: make it taller once more, about one quarter taller than now at the same length, using the empty space above and below it, so that from the top of the panel to the lowest tip of the tails it fills about 90 percent of the height of this canvas and leaves only a thin empty strip above and below. The front panel takes all of the added height and keeps its full length; it stays one plain light parchment-cream rectangle with straight parallel edges, completely empty, no lines, no creases, no ornaments, no letters. The tails become taller with it but not longer: forked with a simple V cut, folded once behind the panel, hanging only a little below it; left and right mirror each other. The pen line keeps its thickness. Nothing touches the edge of the canvas. Fully transparent background outside the ribbon: no glow, no halo, no shadow, no other object.

## 4. No painted boss, and the Imp-tree figure (D319, made on 2026-12-26)

Made with the Codex CLI (`codex exec`, built-in image_gen, no API key; the figures with `-m gpt-6.3-astra`), one picture a run, each in an empty folder. The author chose from previews. The masters are untouched originals; the other drawings are not committed.

| File | Attached, in order | Prompt | Codex thread |
| --- | --- | --- | --- |
| **`map-master.png`** (eagle owl) | the `map-master.png` of 2026-12-25 | map edit below | `01a2b134-4d10-7d70-8ad3-6bc9c7f43a80` |
| `guardian-b.png` | arms, stand, hero, map | figure drawing B | `01a2b135-08a2-7e92-97b4-d8bd1c15537a` |
| **`imp-tree-figure-master.png`** (`guardian-b2.png`) | `guardian-b.png`, hero | scissor edit | `01a2b136-f6fc-7f42-9705-0fd1cee5920f` |

References of the figure: "arms" and "stand" are frames of `assets/images/enemy/Boss.png` (row and column from 0: arms 8/2, stand 2/3), cropped, 14 times, nearest neighbour, on `#b8a47c`; "hero" is `edgard-figure-master.png` laid on `#b8a47c`; "map" is the `map-master.png` of 2026-12-25.

The map had two other creatures to choose from (a stag, a boar), and the figure two other poses (walking, hunched).

Map edit (instruction to Codex, then the prompt):

> Use your built-in image_gen tool to edit the one attached image: pass it as the only reference image, by its absolute path <the map-master.png of 2026-12-25>. Output one image, 1536x1024 landscape, opaque, highest quality. Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.
>
> Keep this picture exactly as it is. Change only: the huge old oak with a stern face in its trunk, at the far left edge of the forest, below the tent and camp fire. Remove that whole oak: its crown, its trunk with the face, its roots. In its place paint a large brown eagle owl with ear tufts, sitting upright on a broken mossy tree stump, seen from the front with its head turned a little to the right, the owl and its stump together about one and a half times as tall as the howling wolf. It is an ordinary wild animal, calm and natural, not a monster, with no human face and no glowing eyes. It is drawn in the same fine brown-black pen line and transparent watercolour as the howling wolf on the rock in this picture, lit softly from the upper right, and it is easy to recognise when the picture is printed small. Around and behind it, where the oak's crown was, paint the same dense dark green wood of small pines and low leafy bushes as in the rest of the forest, no higher than the oak's crown was, with no large tree and no face in any trunk or bark. The animal and the new bushes stay inside the area the oak covered: the pale open ground above it, to the right of it and below it stays just as wide and as empty as now, and the tent and the camp fire stay as they are. Everything else stays the same, in the same place, size and colours: the pines, the other oaks, the mossy log, the grey rocks, the howling wolf, the swamp, the steppe with its stone figure, the fortress, the moon, the white background and its soft edges. No text, no signature.

Instruction to Codex before each figure prompt:

> Use your built-in image_gen tool to make exactly one image, 1024x1536, highest quality, with a real transparent background (set transparent_background to true). Pass the attached images as the reference images, in this order, by these absolute paths: <paths>. Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.

Figure drawing B:

> A small paper cut-out figure for a children's storybook: the guardian of the Forest, the Imp-tree, an old tree that walks. A child puts it on the painted map of the book beside the paper figure of the hero.
> Images 1 and 2 are ONLY the identity reference, enlarged pixel sprites of this same monster from the game: keep who he is, his build, his face, his antlers and his colours, but not the pixels, the stepped edges, the pale blue edge pixels or the flat tan background. Image 3 is the STYLE reference, the paper hero he stands beside, by the same artist (the tan behind him is only a backdrop). Image 4 is the map of the same book, for the pen line and the washes; its oak with a face shows how bark is drawn, but the guardian is NOT that oak: he has no leaves, no crown of foliage, no beard and no human nose.
> WHO HE IS: a hunched, massive giant of dark red-brown bark. Head and trunk are one thick block without a neck, a heavy flat bark brow over the eyes. The face sits high in the trunk: two small narrow burning yellow-green eyes in deep black hollows, and under them a wide open mouth burning yellow-green from within, with a few blunt dark teeth. Eyes and mouth are the only glowing colour and the brightest part of him; no other glow, no holes or lights in the chest or belly. On the head two tall bare antlers of dark boughs, like a stag's, spreading in a V, each with only three or four short thick forks. Two long heavy bark arms, each ending in three or four thick claw twigs. Two short thick legs like stumps, with broad root feet flat on one ground line.
> POSE: he bars the way: upright, legs apart, both arms lifted out to the sides and bent up at the elbows, claws spread at the height of his mouth, the mouth roaring wide. The arms stay close enough that the figure is no wider than two thirds of its height.
> He faces to the RIGHT in three-quarter view, both eyes and the whole mouth clearly seen. Full figure from antler tips to feet, one single figure. Big simple shapes: a large face, thick antlers and claws, few strong bark lines, clear light and dark, because he must still read when only 60 pixels tall. Painted in the same fine brown-black pen line and watercolour as image 3 and image 4, warm light from the upper right, dark shadow at the lower left. Stern and old, a little uncanny, for children: no blood, no gore.
> THE PAPER: he is cut by hand with scissors out of thick white drawing paper, as the man in image 3. A white paper margin of about 4 percent of his height goes round him, a little narrower in some places and a little wider in others, with calm, slightly uneven cuts and soft corners; it is not an even sticker outline, and it has no waves, no torn edge and no thin slits. Scissors do not go into narrow places: there the paper stays uncut, plain solid white from side to side: between the forks of each antler, in the lower part of the V between the two antlers, between the claw twigs, between an arm and the body, and between the legs. The paper is flat clean white, no shading, no line along the edge. Outside the paper everything is fully transparent: no glow, no halo, no cast shadow, no specks, no background. No base, no stand, no ground, no grass, no text, no other object. The whole paper fits on the canvas with empty space on every side. No pixel art, no 3D render, no anime, no glossy look.

Scissor edit:

> Image 1 is a painted paper cut-out of a tree giant with antlers, but its white edge follows him too closely and evenly, like a printed sticker. Image 2 is the paper hero he stands beside, only a reference for the white of the paper: do not draw the man. Keep the painted giant of image 1 exactly as he is, to the last line, at the same size and place on the canvas: antlers, face, burning eyes and mouth, arms, claws, legs, colours, pen line, light. Change ONLY the white paper around him, so that he looks cut out of a sheet of thick white drawing paper by hand with scissors.
> WHERE THE PAPER STAYS UNCUT, plain solid white from side to side, because scissors do not go into narrow places: between all the forks of each antler, so that each antler lies on one simple white shape cut with a few long calm cuts from tip to tip; the lower half of the V between the two antlers, closed by one shallow curve; between the claw twigs of each hand, closed by one short cut from tip to tip; the narrow gaps between arms, body and legs. No deep narrow bays, no thin slits, no sharp notches.
> THE CUT: long, slightly uneven scissor cuts with soft corners, one or two almost straight stretches, the margin a little narrower in some places and up to twice as wide in others. He must not sit on one big white patch: along the back, the head, the outer arms and the feet the margin stays narrow, as now. No waves, no torn edge.
> THE PAPER: flat clean neutral white exactly as in image 2, no folds, no shading, no line along the edge. Outside the paper everything is fully transparent: no glow, no halo, no haze, no shadow, no specks, no background. Empty space on every side.

## Afterwards

Hand over the untouched originals. They go to `art/ui/map/` as `map-master.png`, `edgard-figure-master.png`, `<name>-figure-master.png` for a boss and `marks-master.png`, with the exact prompts and the pictures attached recorded beside them, as for the portraits.

`tools/world_map.py` cuts `ribbon-master.png` to its drawn part (its faint haze keyed out, as for the marks) and fits it into the last cell of `map-marks.png`, 165 x 50 screen px; the title is centred on the clear middle of its panel.
