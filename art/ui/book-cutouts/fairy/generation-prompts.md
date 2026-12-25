# The paper cut-out of the fairy: how it was made

Made on 2026-12-25 with the Codex CLI (`codex exec -m gpt-6.3-astra`, its built-in image_gen tool, no API key), one folder per run.
The model is named because the default in the local Codex settings may be another one, which has no image tool. The tool has no size
setting: 1024x1024 was asked for, every picture came out at 1312x1199 (width x height). The files in `candidates/` are untouched originals with a real alpha channel;
`fairy-master.png` is `candidates/fairy-cut-g.png` with only its faint haze cleared (alpha 1 to 9 set to 0). The one exception in
`candidates/` is `fairy-script-trimmed.png`, a rejected master whose paper a script had recut and whitened; no pixel of it is shipped.

| File | Attached, in order | Prompt | Codex thread |
| --- | --- | --- | --- |
| candidates/fairy-a.png | candidates/sprite-reference.png, art/ui/map/edgard-figure-master.png, art/ui/map/map-master.png | section 1 | `01a2ab72-ef83-7c50-aec9-7a59fedf2a9f` |
| candidates/fairy-b.png | the same three | section 1, a second run | `01a2ab72-ef7f-70a2-9ebc-1ceaa3126d46` |
| candidates/fairy-c.png | candidates/fairy-b.png | edit C | `01a2ab74-afeb-79a2-a239-e4d087db9efb` |
| candidates/fairy-d.png | candidates/fairy-b.png | edit C, a second run | `01a2ab74-afeb-7ab0-898d-5774e7db7bd5` |
| candidates/fairy-e.png | candidates/fairy-b.png | edit E | `01a2ab75-f799-74d2-bc4b-c8b44a76c606` |
| candidates/fairy-f.png (first master, even white edge) | candidates/fairy-b.png | edit E, a second run | `01a2ab75-f799-7333-809c-e35ef427641e` |
| candidates/fairy-wings-down-a.png | candidates/fairy-f.png | wings edit | `01a2ab77-28f2-7c90-9e66-ec760fc681f7` |
| candidates/fairy-wings-down-b.png (not used: she does not flap) | candidates/fairy-f.png | wings edit, a second run | `01a2ab77-28f2-71b0-981d-0cd50af82e68` |
| candidates/fairy-cut-a.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png | the cut edit | `01a2ac06-b640-7f41-9bcb-9c8fc27078f0` |
| candidates/fairy-cut-b.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png | the cut edit, a second run | `01a2ac06-b60f-7171-832b-2bd0ac02dd64` |
| candidates/fairy-cut-c.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png | the cut edit, a third run | `01a2ac06-b610-7203-b31d-2e57023966fe` |
| candidates/fairy-cut-d.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png | section 5, round 2 | `01a2ac9e-5f01-7310-90d7-ec1eaff979cb` |
| candidates/fairy-cut-e.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png | section 5, round 2, a second run | `01a2ac9e-5f0c-72e2-a1ca-f61ce0883e7c` |
| candidates/fairy-cut-f.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png, candidates/fairy-script-trimmed.png | section 5, round 2 with the guide line | `01a2ac9e-5f1b-7a52-a8d5-f2778ffe1f61` |
| candidates/fairy-cut-g.png | candidates/fairy-cut-f.png, art/ui/map/edgard-figure-master.png | section 5, round 3 A; **fairy-master.png** | `01a2aca0-50a2-7fa1-98d6-94ae289ec25b` |
| candidates/fairy-cut-h.png | candidates/fairy-cut-b.png, art/ui/map/edgard-figure-master.png | section 5, round 3 B | `01a2aca0-50a3-7de3-82e0-61c4a45e95fa` |
| candidates/fairy-cut-i.png | candidates/fairy-f.png, art/ui/map/edgard-figure-master.png, candidates/fairy-script-trimmed.png | section 5, round 3 C | `01a2aca0-50a3-7431-89a8-f03bd501dd48` |

`candidates/sprite-reference.png` is frames 0 and 8 of `assets/images/objects/fairy-body.png`, enlarged 32 times with nearest neighbour on grey.

Instruction to Codex before every prompt:

> Use your built-in image_gen tool to make exactly one image, 1024x1024, highest quality, with a real transparent background (set transparent_background to true). Pass the attached images as the reference images, in this order, by these absolute paths: <paths>. Pass the prompt below to the tool word for word. Do not run shell commands, do not write code to draw, do not use an API key. Make one image only and stop.

## 1. The fairy

> A small paper cut-out figure of the fairy of an old illustrated adventure book for children, for a child to move over the open book. She is the companion piece to the paper hero in image 2 and is made by the same artist in the same way: fine brown-black pen line, transparent watercolour washes with soft connected shading, slightly visible paper grain in the paint, light from the upper right. Image 3 shows the same artist's map: match its restrained, slightly muted colour.
>
> WHO SHE IS: image 1 shows her as two tiny enlarged game sprites, the second one holding her wand. It is ONLY the reference for her identity: colours, proportions, silhouette. Do not copy its pixels or blocky edges. She is a tiny young woman of the woods, calm, kind and a little solemn. Copper-red hair, smooth over the crown and falling simply to her shoulders. A plain long-sleeved teal dress, darker teal at the sides, with a pale aqua-white band at the edge. Below the hips the dress swells into a rounded lantern-shaped skirt of pale aqua-white cloth, like a lit paper lantern or a firefly's belly, closing in again at the ankles; it is the brightest part of her. Two small plain dark shoes just show under it. Four long narrow dragonfly wings of pale blue with clearly drawn darker blue veins: two large upper wings raised up and outward in a wide V, two shorter lower wings spread out and down. In her front hand she holds out a thin straight pale-blue wand, pointing forward and slightly up to the right, with a small four-pointed aqua-white star at its tip, the star outlined in ink.
>
> POSE: hovering in the air, upright, body turned three-quarters to the RIGHT and looking right, feet together and a little behind her. One single full figure, head to feet, wings and wand complete.
>
> READABILITY: she is shown only 32 to 64 pixels tall. Large head, about one third of her height without the wings; clear simple face with dark eyes; big simple shapes; firm pen contour around head, dress, skirt and each wing; the wings a clear mid pale blue, distinctly darker than white paper, with only a few bold veins. The wand is thicker than is natural and the star is large, about as big as her hand and forearm together. The wings, the head and the wand do not overlap one another.
>
> THE CUT EDGE: the whole figure, wings, wand and star included, has one continuous even solid white paper edge, about 4 percent of the picture's height wide, following the silhouette with smooth scissor-cut curves, as in image 2. Small gaps close up with white paper. Fully transparent outside that edge: no glow, no sparkles, no cast shadow, no specks, no background. Leave empty space on every side.
>
> An original character: no leaf dress, no short skirt, no hair bun, no blonde hair, no pointed cap, no crown, no resemblance to any known film, cartoon or game fairy. No text, no base, no other object. No pixel art, no 3D, no anime.

## 2. Edit C (not used: five-pointed star, wings too blue, contour too thick)

> Keep this picture exactly as it is. Change only these things, so that she reads better when shown only 32 pixels tall: (1) Her head, with the hair, is about one sixth larger, on the same neck and in the same place, turned a little more towards us so that both dark eyes are clearly seen; the eyes a little larger and darker, the brows simple, the same calm kind expression. She stays a young woman, not a doll, not anime. (2) The star at the tip of the wand is now almost white and melts into the paper edge: paint it a clear light aqua-turquoise with a pale centre, and give it a firmer dark ink outline. The wand is half as thick again, in a deeper blue with dark ink outlines. (3) The wings are one step deeper blue, still pale blue watercolour, with the same veins and shape. (4) The outer ink contour of the figure, wings and dress is slightly bolder. (5) The white paper edge has the same even width everywhere. Everything else stays the same: the pose, turned to the right, the copper hair, the teal dress, the bright pale lantern skirt, the hands, the shoes, the pen line, the paper grain and the light. Outside the white edge everything is fully transparent: no glow, no shadow, no sparkles, no specks, no background.

## 3. Edit E (the drawing that was chosen)

> Keep this picture exactly as it is: the same drawing, the same fine pen line, the same pale muted watercolour. Change only three small things. (1) Her head, with the hair, is about one tenth larger, on the same neck and in the same place, turned a little more towards us so that both dark eyes are clearly seen, still looking to the right; eyes a little darker, the same calm, slightly solemn face with the mouth closed. She is a young woman, not a doll, not anime. (2) The star at the tip of the wand keeps exactly its shape: FOUR points only, one up, one down, one left, one right, long and narrow like a compass star, NOT a five-pointed star. Only its colour changes: light aqua-turquoise with a small pale centre, muted like the dress, with the same dark ink outline. (3) The wand's stick is a little thicker and one step darker, a muted slate blue. Everything else stays exactly the same: the wings with their pale grey-blue colour and veins, the thickness of all contours, the pose, the copper hair, the teal dress, the bright pale lantern skirt, the hands, the shoes, the paper grain, the light, and the even white paper edge. Outside the white edge everything is fully transparent: no glow, no shadow, no sparkles, no specks, no background.

## 4. The second wing position (not used)

> Keep this picture exactly as it is, at exactly the same size and place on the canvas. Change only the four wings: this is the second of two pictures of the same paper fairy beating her wings. The two large upper wings are lowered on the same shoulder joints: instead of standing up in a V they are spread out sideways, pointing outward and only a little upward, about 20 degrees above the horizontal. The two small lower wings are lowered with them and point steeply down and outward. All four keep their length, narrow dragonfly shape, pale grey-blue colour and dark blue veins. The right upper wing passes BEHIND her outstretched arm, hand and wand, which stay fully visible and unchanged in front of it. The white paper edge follows the new outline with the same even width. Everything else is unchanged to the last line: head, face, hair, dress, lantern skirt, both arms and hands, wand, four-pointed star, shoes, colours, pen line, size, position. Outside the white edge everything is fully transparent: no glow, no shadow, no sparkles, no specks, no background.

## 5. The hand-cut edge

The author wanted cut paper like Edgard's, not a sticker with an even white ring, and painted by the image tool, not recut by a script.

### Round 1 (`fairy-cut-a` to `-c`: narrow places right, but a wide cream margin)

> Image 1 is a painted paper cut-out of a fairy. Image 2 is another paper cut-out by the same artist, only a reference for how the paper is cut. Keep the painted fairy of image 1 exactly as she is, to the last line, at the same size and place on the canvas: face, hair, dress, lantern skirt, hands, shoes, all four wings raised in the same position, wand, four-pointed star, colours, pen line, paper grain. Change ONLY the white paper around her. Now it is an even white ring, like a printed sticker. Make it look like a figure a child's parent cut out of a sheet of thick white drawing paper by hand with scissors. (1) Narrow places are NOT cut out: scissors cannot get in there, so plain white uncut paper fills them from side to side, as between the arm and the body of the man in image 2. Fill with plain solid white paper: the gap between her rear arm and her waist and skirt; the notch between the upper and lower wing on each side; the wedge between the lower rear wing, her rear hand and the skirt; the wedge between the lower front wing and the skirt, down to about the middle of the skirt; the whole space between the front upper wing, her outstretched arm, the wand and the star, closed by one simple cut from the wing's outer edge across to the star; the notch between the head and each upper wing. (2) The outer cut is made of long, simple scissor strokes: nearly straight runs and broad curves that meet in slight soft corners, cutting straight across small dents instead of following them. The margin varies naturally, narrow in some places, up to three times wider in others, never touching the drawing. It is a clean cut, not torn, not jagged, not wavy. (3) No outline and no grey line along the paper's edge: the white paper simply ends. The paper is matt, warm-white, with the same faint grain, no folds, no shading. Outside the paper everything is fully transparent: no glow, no shadow, no specks, no background.

### Round 2 (`fairy-cut-d` to `-f`: white and narrow, but the notches cut open and the ring too even)

> Image 1 is a painted paper cut-out of a fairy. Image 2 is the paper hero she stands beside, by the same artist: match how HIS paper is cut and its white. Keep the painted fairy of image 1 exactly as she is, to the last line, at the same size and place on the canvas: face, hair, dress, lantern skirt, hands, shoes, all four wings, their joints at the shoulders, wand, four-pointed star, colours, pen line, paper grain. Change ONLY the white paper around her. Now it is a perfectly even white ring, like a printed sticker. Make it look cut out by hand with scissors, close to the drawing. (1) The margin stays NARROW, as in image 1 and image 2: about the width of her wand hand's fingers, a little less in some places, up to one and a half times that in others. She must not sit on a big white patch. (2) Only the narrow places are left uncut and are filled with plain solid white paper: the gap between her rear arm and her waist and skirt; the tight notch between the upper and lower wing on each side; the wedge between the lower rear wing, her rear hand and the skirt; the upper, tight part of the wedge between the lower front wing and the skirt; the inner, tight half of the space between the front upper wing and her outstretched arm, up to about her hand. The wide open spaces ARE cut away: above her head between the wings the cut goes down close to her hair, and between the tip of the front upper wing and the star the cut goes in deep, so that the star and the upper half of the wand stand free with their own narrow margin. (3) The scissor edge is slightly uneven: short nearly straight snips and curves that meet in slight soft corners, the margin changing a little all the way round. A clean cut, not torn, not jagged, not wavy. (4) No outline and no grey line along the paper's edge: the paper simply ends. The paper is the same clean neutral white as in image 2, not cream, no folds, no shading. Outside the paper everything is fully transparent: no glow, no shadow, no specks, no background.

`fairy-cut-f` had this added:

> > Image 3 shows roughly where the scissors should go: about this margin, and these narrow places left as white paper. Take only the course of the cut from it, not its drawing or colours.

### Round 3

A, `fairy-cut-g`, **chosen**:

> Image 1 is a painted paper cut-out of a fairy, but its white edge follows her too closely and evenly, like a printed sticker. Image 2 is the paper hero she stands beside. Make her look cut out of white drawing paper by hand with scissors.
>
> Keep the painted fairy of image 1 exactly as she is, to the last line, at the same size and place on the canvas: face, hair, dress, lantern skirt, hands, shoes, all four wings raised in the same position, wand, four-pointed star, colours, pen line, paper grain. Change ONLY the white paper around her.
>
> WHERE THE PAPER STAYS UNCUT, plain solid white from side to side, because scissors do not go into narrow places: between her rear arm and her waist; the whole V between the upper and lower rear wing, closed by one short cut near the wing tips' inner third; the whole wedge between the lower rear wing, her rear hand and the skirt; the wedge under the lower front wing beside the waist and upper skirt, closed by a short slanting cut; the corner between the lower front wing and her sleeve; the space between the front upper wing, her outstretched arm and the wand, white up to a line from the middle of the wing to the middle of the wand; the two corners between her hair and the upper wings, filled with a shallow curve. No thin slits and no sharp notches anywhere.
>
> THE SCISSOR LINE: cut by hand in short, nearly straight snips that meet in slight soft corners, so the outline is a little angular, like a many-sided shape, never a smooth even ring. The margin is narrow but visibly changes all the way round: in some places half as wide as in others. It cuts straight across small dents such as fingers, shoes and skirt folds. Clean, not torn, not jagged.
>
> THE PAPER: clean neutral white exactly as in image 2, not cream, no folds, no shading, no outline and no grey line along the edge. Outside the paper everything is fully transparent: no glow, no shadow, no specks, no background.

B, `fairy-cut-h`: the same text, but its first paragraph is

> Image 1 is a painted fairy on a piece of cream paper, cut out far too generously. Image 2 is the paper hero she stands beside. Cut her paper closer with scissors, to a narrow margin of about the width of two of her fingers, as his is, and make the paper white.

C, `fairy-cut-i`: the same text, but its first paragraph is

> Image 1 is a painted paper cut-out of a fairy with an even white edge, like a printed sticker. Image 2 is the paper hero she stands beside. Image 3 is a cutting pattern: the outline of its white paper is the exact line the scissors must follow. Repaint the white paper of image 1 so that its outer outline is the outline of image 3.

## Using the files

- `fairy-master.png` is 1312x1199 with the haze already cleared. Trim it to x 136 to 1219, y 35 to 1163.
- Solid areas are alpha 250 to 254, as the tool gives them.
- The candidates still need alpha 1 to 9 set to zero before trimming.
- Resize with premultiplied alpha.
- She faces right; mirror her for left.
