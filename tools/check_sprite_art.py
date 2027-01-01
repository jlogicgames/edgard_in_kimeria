#!/usr/bin/env python3
"""Reject primitive-based game artwork, including renamed/new render helpers.

UI geometry, debug colliders, dynamic VFX and blank GPU storage are different
categories: they describe interface/measurements/time-varying effects, not an
object's authored appearance. Permissions are per method AND primitive kind;
no entity, directory or whole source file is excluded. Tools never paint art; the only way past that is a script named in
ART_SCRIPT_EXCEPTIONS (D212: empty today; D201's one entry was withdrawn): a numpy pixel-grid render needs its own entry and its own decision. The detection is a tripwire for the
common grid idioms, not a proof that a script paints nothing; review catches the rest.
"""
from pathlib import Path
import argparse
import ast
import json
import re
import struct
import sys
from sprite_layouts import (ENEMY_IMAGES, WORLD_IMAGES, OPAQUE_WORLD_IMAGES, HERO_IMAGES, HUD_ICON_SIZE, SILVER_THREAD_SIZE,
    WORLD_PALETTE_SIZE, HUD_PALETTE_SIZE, HUD_ICONS, TOUCH_CONTROL_SIZES, DIALOGUE_IMAGES, OPAQUE_DIALOGUE_IMAGES,
    ARMS_IMAGE_SIZE, BOOK_COVER_SIZE, MAP_IMAGE_DIR, MAP_SPREAD_IMAGE_SIZE, MAP_MARKS_IMAGE_SIZE, MAP_EDGARD_IMAGE_SIZE, MAP_BOSS_IMAGE_SIZE, BOOK_CUTOUT_IMAGE_DIR, BOOK_CUTOUT_ITEMS_IMAGE_SIZE, BOOK_CUTOUT_FAIRY_IMAGE_SIZE, BOOK_INK_LINE_SIZE, BOOK_INK_FRAME_SIZE, BOSS_HUD_SHEETS, OPAQUE_BOSS_HUD_IMAGES, INTRO_BOOK_IMAGES, PARALLAX_IMAGE_DIR, PARALLAX_LAYER_SHEETS,
    PARALLAX_SOFT_SHEETS, PARALLAX_MAX_SIDE, CHILD_DRAWINGS, INTRO_BOOK_LEAF_SIZE)

ROOT = Path(__file__).resolve().parents[1]
MIN_REASON_CHARS = 200  # an exception's reason is an argument, not a label
EXPORT_DIRS = ('tools', 'art')  # offline art sources: they may copy and resize authored artwork, never paint it
BASE = 'core/src/main/java/com/jlogicsoftware/kimeria/'
RULES = {
    'quad': re.compile(r'\b(?:Shaders\s*\.\s*)?whiteQuad\s*\('),
    'particle': re.compile(r'\bSoftDot\s*\.\s*(?:region|glowRegion|discRegion)\s*\('),
    'raster': re.compile(r'\bnew\s+Pixmap\s*\(|\.\s*(?:drawPixel|fillRectangle|fillCircle|fillTriangle)\s*\('),
    'shape': re.compile(r'\bnew\s+(?:[\w]+\.)*ShapeRenderer\s*\('),
    'shape_draw': re.compile(r'\b(?:sr|shapeRenderer|renderer|graphics|pixmap)\s*\.\s*(?:rect|circle|ellipse|triangle|line)\s*\('),
}
# Each permission records what would be lost by replacing this with static art.
ALLOWED = {
    ('KimeriaGame.java', 'create', 'shape'): 'F1 debug renderer allocation',
    ('KimeriaGame.java', 'create', 'quad'): 'GPU quad prewarm, no depicted object',
    ('KimeriaGame.java', 'createTexture', 'raster'): 'blank framebuffer storage for TeaVM, no artwork',
    ('world/Level.java', 'renderDebug', 'shape_draw'): 'F1 collision/attack measurements',
    ('world/Level.java', 'drawHitbox', 'shape_draw'): 'F1 collider measurements',
    ('world/ZonePainter.java', 'box', 'shape_draw'): 'F1 outlines of what kills (#1290): measurements, depict no object',
    ('world/ZonePainter.java', 'oval', 'shape_draw'): 'F1 outlines of what kills (#1290): measurements, depict no object',
    ('world/ZonePainter.java', 'bar', 'shape_draw'): 'F1 outlines of what kills (#1290): measurements, depict no object',
    ('effects/Shaders.java', 'whiteQuad', 'raster'): 'one white GPU shader/UI texel',
    ('effects/SoftDot.java', 'build', 'raster'): 'shared radial particle kernel, no object silhouette',
    ('effects/FogNoise.java', 'build', 'raster'): 'the tiling noise the fog shader of the Swamp reads (D353): never drawn itself, depicts no object',
    ('effects/ParticleTextures.java', 'prepare', 'particle'): 'builds the shared soft dot and glow once at level load (#483); draws nothing and depicts no object',
    ('effects/ParticleTextures.java', 'prepare', 'quad'): 'builds the shared white texel once at level load (#483); draws nothing and depicts no object',
    ('effects/Torch.java', 'render', 'particle'): 'live simulated flame/smoke particles around a separate torch sprite',
    ('effects/EnvironmentFx.java', 'render', 'particle'): 'simulated jump dust puff (#239, approved particle category): lives 0.4 s, depicts no object',
    ('effects/EnvironmentFx.java', 'render', 'quad'): 'simulated falling ceiling grit (#239, approved particle category): 1 to 2 px specks, depict no object',
    ('effects/TwoPoolFx.java', 'render', 'particle'): "the soft pool (soft additive and smoke dots, no object) of the effect classes listed in TWO_POOL_SUBCLASSES and of no other: the gate fails a class that extends TwoPoolFx without an entry there, so what this base may draw is what those entries argue (#977)",
    ('effects/TwoPoolFx.java', 'render', 'quad'): "the hard pool (1 to 4 px squares, no object) of the effect classes listed in TWO_POOL_SUBCLASSES and of no other: the gate fails a class that extends TwoPoolFx without an entry there, so what this base may draw is what those entries argue (#977)",
    ('effects/RingPool.java', 'render', 'quad'): 'the fireball impact ring (#397), the pickup ring (#402) and the false honey fungus burst ring (D152) through the existing shockwave.frag, like ShockwaveEffect: a time-varying shader ring that lives at most 0.5 s, depicts no object',
    ('effects/FireballFx.java', 'drawBallHalo', 'particle'): 'the warm light around the flying fireball (#397), like the torch glow: one additive light quad under the authored fireball sprite, depicts no object',
    ('effects/LeafFx.java', 'render', 'quad'): 'falling leaf ambience (#473, particles approved by the author on 2026-11-18; colours in the near leaf greens of D120, #602): 5 to 6 px thin plates that sway and flip, live 9 to 14 s, drift down a Forest room as scenery and depict no object the hero meets, hits or collects (the trees, branches and traps are authored sprites)',
    ('effects/CrownGlintFx.java', 'render', 'quad'): "the wind's gust glints (#593, D163, approved particle category): 1 px high runs of light covering a few dozen leaf pixels of the authored crown and parallax sprites as a gust passes, live at most 0.54 s, move nothing and depict no object; the leaf shape under it is the authored art",
    ('effects/MeltFx.java', 'render', 'particle'): "the gold and green sparks a paper cut-out leaves as it melts into the healer's brew on the open book (D318, the author approved the effect on 2026-12-25, particle category): discs of 6 to 9 px that shrink out and live at most 0.5 s, depict no object; the cut-out that melts is the authored picture",
    ('effects/FlightFx.java', 'render', 'quad'): 'the 2.5 to 3 px trail and landing sparks behind a flying sprite (D132, the same approved particle category as the pickup sparks): live at most 0.2 s, depict no object; the thing that flies is always an authored sprite region passed to start()',
    ('effects/PickupSparksFx.java', 'render', 'quad'): 'the pickup spark burst as 1 to 3 px squares that shrink out (#402, approved particle category, like the fireball sparks): live at most 0.6 s, depict no object; the item is the authored sprite',
    ('effects/PortalFx.java', 'render', 'particle'): 'the soft violet light of the room-exit portal (#552, D123, approved particle category, behaviour of the pixelfx portal): additive dots that live at most 2.4 s round the exit rectangle, depict no object the hero meets or collects; the exit itself is a Tiled trigger with no sprite',
    ('effects/PortalFx.java', 'render', 'quad'): 'the rim sparks, spiral arms and pulled-in motes of the room-exit portal (#552, D123, approved particle category, like the fireball sparks): 1 to 2 px additive squares that live at most 1.3 s, depict no object',
    ('effects/RoomRippleFx.java', 'render', 'quad'): 'the motes of the room-change ripple (#553, D123, approved particle category, like the pickup sparks) and its rings through the existing shockwave.frag: live at most 0.5 s, depict no object; the hero is the authored sprite',
    ('effects/SoftGlowFx.java', 'render', 'particle'): "the soft light of a pickup and of the fairy's marks (#544, D124, approved particle category, replaces the pickup-glow and fairy-glow sprites): additive dots that live at most 1.6 s, depict no object; the item, the fairy and the target are authored sprites",
    ('effects/SoftGlowFx.java', 'render', 'quad'): 'the specks drifting round a pickup or a fairy mark (#544, D124, particle category, like the pickup sparks): 1 px additive squares that live 1.2 s, depict no object',
    ('effects/SporeCloud.java', 'render', 'quad'): "the lime spore sparks of the false honey fungus burst (D152, #608, approved particle category, D63): 1 to 2 px squares with a short streak that live up to 1.05 s inside the lethal rectangle, depict no object; the mushroom is the authored trap-false-honey-fungus sprite",
    ('effects/PuffballFx.java', 'render', 'quad'): 'simulated lime spores of the puffball (#558, D125, approved particle category): 1 to 2 px specks that live up to 0.9 s inside the lethal rectangle and depict no object; the puffball is the authored trap-puffball sprite',
    ('effects/PuffballFx.java', 'render', 'particle'): 'simulated lime spore haze and release flash of the puffball (#558, approved particle category): live up to 1 s inside the lethal rectangle, depict no object',
    ('entity/objects/FallingStone.java', 'render', 'quad'): 'simulated grit trickle from the loose overhang (#360, approved particle category like the ceiling grit): 1 to 2 px specks that live 0.8 s, depict no object; the lip and the stone are the authored trap-stone-lip and trap-stone sprites',
    ('entity/objects/Crystal.java', 'render', 'quad'): 'simulated chips of the watching crystal and its splinter (#1165, D311, the particle category of the hive specks): 1 px KIND_GRIT specks that fly for 0.5 s where the splinter or the crystal breaks and depict no object; the crystal and its splinter are the authored trap-crystal and trap-crystal-splinter sprites',
    ('entity/objects/HangingHive.java', 'render', 'quad'): 'simulated specks of the hanging hive (#365, D90, the particle category of the stone grit): 1 px KIND_GRIT specks that drift, gather and scatter for 0.3 to 0.8 s and depict no object; the hive and its stinger band are the authored trap-hive and trap-stingers sprites',
    ('entity/objects/EmberFissure.java', 'render', 'quad'): 'simulated sparks of the ember fissure (#366, D91, the particle category of the torch embers): 1 px KIND_GLOW sparks that rise from the slit in the warning and fall from the jet as it sinks, 0.4 to 0.5 s, depicting no object; the fissure and its jet are the authored trap-fissure and trap-ember-jet sprites',
    ('entity/objects/BrambleChase.java', 'renderWall', 'quad'): 'simulated torn earth and leaf flecks of the bramble chase (#957, D252, the particle category of the leg-hold specks): 2 px KIND_GRIT specks thrown from its front while it comes, at most 0.55 s, depicting no object; the wall is the authored trap-chase-cane and trap-chase-inner sprites',
    ('entity/objects/LegHold.java', 'render', 'quad'): 'simulated specks of the leg-hold trap (#561, D128, the particle category of the deadfall chips): 1 px KIND_GRIT specks that hop from the hinges in the warning and fly up from the jaws at the snap, 0.3 to 0.4 s, depicting no object; the jaws are the authored trap-leghold sprite',
    ('entity/objects/RollingTrunk.java', 'render', 'quad'): 'simulated bark chips of the rolling trunk (#951, D221, the particle category of the deadfall chips): 1 to 2 px KIND_GRIT specks that fly from the snapped stake at the release and from the trunk at the break, 0.3 to 0.5 s, depicting no object; the trunk and its stake are the authored trap-rolling-trunk and trap-rolling-trunk-stake sprites',
    ('entity/objects/HoneyFungus.java', 'renderBurst', 'particle'): 'simulated golden spore burst (#295, approved particle category, D63): lives up to 1 s, depicts no object; the mushroom itself is the authored trap-honey-fungus sprite',
    ('effects/Firefly.java', 'render', 'particle'): 'time-varying ambient firefly light',
    ('world/GrassWave.java', 'renderSparks', 'quad'): 'the sparks of the wave of light a pulled lever sends through the grass (#1228, D332, approved particle category, like the pickup sparks): 3 to 4 px KIND_GLOW specks, additive and shrinking, that live at most 1.3 s, depict no object; the grass that lights up is the authored ground tile itself, drawn again',
    ('world/GrassWave.java', 'glow', 'quad'): 'the light in the air over the grass while the wave passes and under a lit thing (#1228, D332): nine 2 px rows of additive light, 50 % down to 2 % alpha, gone 0.6 s after the head; a time-varying light and no object, the grass under it is its authored tile',
    ('world/GrassWave.java', 'thread', 'quad'): 'the light of a fern flower on its way under the black water (#1267, D350, the wave of D332 where there is no turf to light): eight 2 px rows of additive light, 90 % alpha in the middle, that follow the head and are gone 0.6 s after it; a time-varying light that depicts no object: the water is the authored trap-bog-water sprite and the log it wakes trap-bog-log',
    ('world/LeverMagic.java', 'renderFront', 'quad'): 'the specks of light that rise from the grass to a wall, lift or ladder while a pulled lever moves it (#1228, D332, the same approved particle category): 3 to 4 px KIND_GLOW specks, additive and shrinking, that live at most 1.4 s, depict no object; the thing is its authored sprite and the light in the gate is the authored wall-gate-light',
    ('world/LeverMagic.java', 'renderBehind', 'quad'): 'the soft edge of light round a wall, lift or ladder while it moves (#1228, D332): thirteen additive steps, 5 % alpha and less, 1 to 13 px out, that come in 0.1 s and are gone 0.4 s after it stops; a time-varying light and no object, whose own look is its authored sprite',
    ('world/LeverMagic.java', 'under', 'quad'): 'the light under a thing a pulled lever moves (#1228, D332): nine 1 px rows of additive light that fade downward, lit only while it moves; a time-varying light and no part of the thing, whose look is its authored sprite',
    ('effects/BombExplosionEffect.java', 'render', 'quad'): 'time-varying explosion shader',
    ('effects/ShockwaveEffect.java', 'render', 'quad'): 'time-varying shockwave shader',
    ('effects/FogEffect.java', 'render', 'quad'): 'moving menu atmosphere shader',
    ('effects/RainFx.java', 'fill', 'quad'): 'the drops of the Swamp drizzle (#781, approved particle category): streaks 1 px wide that fall in half a second and splash in three 1 px specks or a 1 px ring line for 0.24 to 0.42 s; they depict no object and nothing can be done with them',
    ('effects/KimeriaBloodSystem.java', 'render', 'quad'): 'simulated impact particles',
    ('ui/Overlay.java', 'panel', 'quad'): 'UI panel/fade geometry',
    ('ui/Overlay.java', 'buttons', 'quad'): 'menu focus/button geometry',
    ('ui/ControlsView.java', 'quad', 'quad'): 'Controls screen hand-panel and phone-frame geometry: menu chrome behind text, the same category as Overlay.panel (the stick and buttons inside use the authored touch art)',
}
# A script that turns a numpy coordinate grid into pixels computes a picture from formulae: procedural art, even though it never calls
# ImageDraw or putpixel, so the ban above would pass it by the letter. Every such script is listed here by exact path with the
# decision that allows it, and nothing else may be (D212: none today). A second one needs its own decision and its own entry. What an entry must
# say: what the picture carries, what is lost by not painting it by hand, which files it writes, and that the web build is the only
# one that ships them. `native_excluded` names the asset paths the desktop and Android builds must leave out.
# The check below is a tripwire for the common grid idioms (numpy grid constructors, the `np.arange(n)[None, :]` broadcast grid, a
# per-pixel write computed from loop counters), not a proof that a script paints nothing: review catches the rest (D212).
GRID_CONSTRUCTORS = frozenset({'meshgrid', 'mgrid', 'ogrid', 'indices', 'fromfunction'})
RANGE_CONSTRUCTORS = frozenset({'arange', 'linspace'})
PICTURE_LIBRARIES = ('PIL', 'imageio', 'cv2', 'skimage')
# The classes that extend TwoPoolFx, whose render draws the soft and the hard pool (see the two entries above); one argued entry each.
TWO_POOL_USE = re.compile(r'\bextends\s+(?:[\w.]+\.)?TwoPoolFx\b|\bnew\s+(?:[\w.]+\.)?TwoPoolFx\s*\(')
NESTED_CLASS = re.compile(r'\bclass\b[^{;]*\{(?:.|\n)*\bclass\b')
TWO_POOL_SUBCLASSES = {
    'effects/BeetleFx.java': "the beetle's burst flash, steam and death poof (#327, D100) as soft dots that live at most 0.6 s, and its wind-up specks, burst spray, embers and death shell chips as 1 to 4 px squares that live at most 0.45 s; none depicts an object, the beetle is the authored monster-beetle sprite",
    'effects/BossFx.java': "the forest boss's blow and head-stomp blast (#625, D157, D204): soft flash, blobs and smoke that live at most 0.95 s, and specks, sparks, embers, bark chunks (at most 0.8 s), soil and bark flecks as 1 to 5 px squares; none depicts an object, the boss and its roots are authored sprites",
    'effects/FireballFx.java': "the fireball's hit halos (soft additive, at most 0.3 s) and its trail flame and sparks as 1 to 3 px squares that shrink out (at most 0.44 s) (#397); none depicts an object, the ball is the authored fireball sprite and its impact ring is RingPool's",
    'effects/HedgehogFx.java': "the hedgehog's death poof as soft smoke dots that live at most 0.55 s, and its roll-up specks, the sword's clink sparks and death chips as 1 px squares that live at most 0.45 s (#950, D221); none depicts an object, the hedgehog is an authored sprite",
    'effects/DripFx.java': "the splash, cut and steam of the dripping stalactite's drop as soft dots and 1 to 2.5 px squares that live at most 0.45 s (#1166, D313); none depicts an object, the stalactite and its drop are authored sprites",
    'effects/MagpieFx.java': "the magpie's cone-burst dust, the steam of a burnt cone and its death poof as soft dots that live at most 0.55 s, and the cone's sparks, cut scales and feathers as 1 to 2.5 px squares that live at most 0.6 s (#949, D221); none depicts an object, the magpie and its cone are authored sprites",
    'effects/OwlFx.java': "the owl's death poof as soft smoke dots that live at most 0.55 s, and its shed and launch feathers and death feathers as 1 to 2 px squares that live at most 0.65 s (#955, D250); none depicts an object, the owl is the authored monster-owl sprite",
    'effects/RemainsFx.java': "a monster body's crumble dust, burn glow and burnt wisp as soft dots that live at most 0.7 s, and its crumble chips and burn flames as 1 to 3 px squares that live at most 0.6 s (D101, #478); none depicts an object, the body is the monster's authored decor sprite",
    'effects/SnailFx.java': "the snail's swelling gob glow, the steam of a burnt gob and its death poof as soft dots that live at most 0.55 s, and its wind-up specks, drips, droplets, smear and shell chips as 1 to 2 px squares that live at most 0.45 s (#329, D106); none depicts an object, the snail and gob are authored sprites",
    'effects/SpiderFx.java': "the spider's fang glints, bite dust and death poof as soft dots that live at most 0.55 s, and its silk glints, silk line, shed specks and leg flecks as 1 px squares that live at most 0.55 s (#328, D102); none depicts an object, the spider is an authored sprite",
    'effects/WolfFx.java': "the wolf's jaw glints, skid and bite dust and death poof as soft dots that live at most 0.55 s, and its breath streaks, floor marks, arc glints and fur flecks as 1 to 2 px squares that live at most 0.45 s (#331, D115, D158); none depicts an object, the wolf is an authored sprite",
}

ART_SCRIPT_EXCEPTIONS = {}  # empty: no procedural art script is allowed today (the loading screen's arms are hand-typed pixel art now)
# Pictures only the web build ships: the desktop and Android builds leave each out with an exclude(...) call. path -> what it is.
WEB_ONLY_ASSETS = {}  # empty: since the closed book (#921) every build ships every picture
NATIVE_BUILD_FILES = ('core/build.gradle.kts', 'lwjgl3/build.gradle.kts', 'android/build.gradle.kts')
CORE_SOURCES = 'core/src/main/java'  # the code every build runs: a file it names must be in every native build
NOT_GAME_FILES = ('.DS_Store', '.tiled-session', '.tiled-project', '.md')  # editor leftovers and notes: nothing loads them
STRING_LITERAL = re.compile(r'"((?:\\.|[^"\\\n])*)"')
NON_CODE = re.compile(r'//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'')
METHOD = re.compile(r'\b(?:public|private|protected)\s+(?:(?:static|final|synchronized|abstract)\s+)*(?:[\w<>?\[\],.]+\s+)?(\w+)\s*\([^;{}]*\)\s*(?:throws\s+[\w.,\s]+)?\{')


def code_only(text):
    return NON_CODE.sub(lambda m: ''.join('\n' if c == '\n' else ' ' for c in m[0]), text)


def methods(text):
    found = []
    for match in METHOD.finditer(text):
        start = match.end() - 1
        depth = 1
        end = start + 1
        while end < len(text) and depth:
            depth += (text[end] == '{') - (text[end] == '}')
            end += 1
        found.append((start, end, match[1]))
    return found


def violations(path, source):
    code = code_only(source)
    spans = methods(code)
    declarations = {m.start(1) for m in METHOD.finditer(code)}
    result = []
    if TWO_POOL_USE.search(code) and not (path in TWO_POOL_SUBCLASSES and len(TWO_POOL_USE.findall(code)) == 1 and not NESTED_CLASS.search(code)):
        result.append(f'{path}: extends TwoPoolFx, whose render draws particles and squares; list it in TWO_POOL_SUBCLASSES with its own argued reason (one top-level class, no nested, qualified or anonymous TwoPoolFx)')
    for kind, pattern in RULES.items():
        for match in pattern.finditer(code):
            if match.start() in declarations:
                continue
            owner = next((name for a, b, name in reversed(spans) if a <= match.start() < b), '<initializer>')
            if (path, owner, kind) not in ALLOWED:
                line = code.count('\n', 0, match.start()) + 1
                result.append(f'{path}:{line} ({owner}): procedural {kind}; use an authored sprite in assets/images')
    return sorted(result)


def python_art_violations(path, source):
    tree = ast.parse(source, filename=path)
    issues = []
    for node in ast.walk(tree):
        if isinstance(node, ast.ImportFrom) and (node.module or '').startswith('PIL'):
            if 'ImageDraw' in (node.module or '') or any(alias.name == 'ImageDraw' for alias in node.names):
                issues.append(f'{path}:{node.lineno}: ImageDraw paints new artwork; use imagegen/source artwork')
        if isinstance(node, ast.Import) and any('ImageDraw' in alias.name for alias in node.names):
            issues.append(f'{path}:{node.lineno}: ImageDraw paints new artwork; use imagegen/source artwork')
        if isinstance(node, ast.Call) and isinstance(node.func, ast.Attribute) and node.func.attr == 'putpixel':
            issues.append(f'{path}:{node.lineno}: pixel painting is not an authored sprite export')
    return issues


def imports_root(tree, name):
    return any(isinstance(n, ast.Import) and any(a.name.split('.')[0] == name for a in n.names)
               or isinstance(n, ast.ImportFrom) and (n.module or '').split('.')[0] == name for n in ast.walk(tree))


def numpy_aliases(tree):
    """The names that stand for numpy in a script: (module aliases, {local name: member name} for `from numpy import ...`)."""
    modules, members = set(), {}
    for node in ast.walk(tree):
        if isinstance(node, ast.Import):
            modules.update((a.asname or a.name).split('.')[0] for a in node.names if a.name.split('.')[0] == 'numpy')
        elif isinstance(node, ast.ImportFrom) and (node.module or '').split('.')[0] == 'numpy':
            members.update((a.asname or a.name, a.name) for a in node.names)
    return modules, members


def numpy_member(node, aliases):
    """The numpy member a node names (`np.meshgrid`, or `meshgrid` after `from numpy import meshgrid`), else None. A variable or an
    attribute of some other object that happens to be called `indices` is not numpy's."""
    modules, members = aliases
    if isinstance(node, ast.Name):
        return members.get(node.id)
    if isinstance(node, ast.Attribute):
        root = node.value
        while isinstance(root, ast.Attribute):
            root = root.value
        return node.attr if isinstance(root, ast.Name) and root.id in modules else None
    return None


def builds_numeric_grid(tree):
    """A numpy grid constructor, or a numpy range broadcast into a grid (`np.arange(n)[None, :]`, `np.linspace(...)[:, None]`)."""
    aliases = numpy_aliases(tree)
    for node in ast.walk(tree):
        if numpy_member(node, aliases) in GRID_CONSTRUCTORS:
            return True
        if isinstance(node, ast.Subscript) and isinstance(node.value, ast.Call) and numpy_member(node.value.func, aliases) in RANGE_CONSTRUCTORS:
            axes = node.slice.elts if isinstance(node.slice, ast.Tuple) else [node.slice]
            if any(isinstance(a, ast.Constant) and a.value is None or numpy_member(a, aliases) == 'newaxis' for a in axes):
                return True
    return False


def is_range_loop(node):
    """`for x in range(...)` or `for x in np.arange(...)`: a loop counter, not an iteration over authored data (`enumerate(rows)`)."""
    if not (isinstance(node, ast.For) and isinstance(node.target, ast.Name) and isinstance(node.iter, ast.Call)):
        return False
    func = node.iter.func
    return isinstance(func, ast.Name) and func.id in ('range', 'arange') or isinstance(func, ast.Attribute) and func.attr == 'arange'


def uses_name(node, names):
    """True when a name from `names` occurs in the expression outside any subscript index (`src[x, y]` reads, it does not compute)."""
    if isinstance(node, ast.Name):
        return node.id in names
    if isinstance(node, ast.Subscript):
        return uses_name(node.value, names)
    return any(uses_name(child, names) for child in ast.iter_child_nodes(node))


def paints_pixels_from_coordinates(tree):
    """A pixel-access object (`px = im.load()`) written as `px[x, y] = value` inside range loops, with `value` computed from the
    counters. A copy (`px[x, y] = src[x, y]`) or an authored character grid read with `enumerate` is an export, not a render."""
    loaded = {t.id for n in ast.walk(tree) if isinstance(n, ast.Assign) and isinstance(n.value, ast.Call)
              and isinstance(n.value.func, ast.Attribute) and n.value.func.attr == 'load' for t in n.targets if isinstance(t, ast.Name)}
    counters = {n.target.id for n in ast.walk(tree) if is_range_loop(n)}
    for node in ast.walk(tree):
        if not isinstance(node, (ast.Assign, ast.AugAssign)):
            continue
        for target in node.targets if isinstance(node, ast.Assign) else [node.target]:
            if (isinstance(target, ast.Subscript) and isinstance(target.value, ast.Name) and target.value.id in loaded
                    and isinstance(target.slice, ast.Tuple) and uses_name(target.slice, counters) and uses_name(node.value, counters)):
                return True
    return False


def is_procedural_render(source, filename='<source>'):
    """True for a script that computes a picture from formulae: with a picture library (PIL, imageio, cv2, skimage), either numpy
    builds a coordinate grid (`meshgrid`, `mgrid`, `np.indices`, an `np.arange(n)[None, :]` broadcast...) or pixels are written from
    loop counters. A tripwire for the common idioms, not a proof; review catches the rest (D212)."""
    tree = ast.parse(source, filename=filename)
    if not any(imports_root(tree, library) for library in PICTURE_LIBRARIES):
        return False
    return imports_root(tree, 'numpy') and builds_numeric_grid(tree) or paints_pixels_from_coordinates(tree)


def procedural_script_violations(path, source, allowed=None):
    """A procedural render that is not in the exception registry is rejected; a listed one passes."""
    allowed = ART_SCRIPT_EXCEPTIONS if allowed is None else allowed
    if path in allowed or not is_procedural_render(source, path):
        return []
    return [f'{path}: computes a picture from a pixel grid or from loop counters (numpy, PIL and kin); art is imagegen/authored, never painted by a script. '
            f'A script of this kind needs its own decision in docs/DECISIONS.md and an entry in ART_SCRIPT_EXCEPTIONS (D212)']


GRADLE_TOKEN = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//[^\n]*|/\*[\s\S]*?\*/')
EXCLUDE_CALL = re.compile(r'\bexclude\s*\(([^)]*)\)')


def code_without_comments(text):
    """Gradle source with `//` and `/* */` comments removed; string literals stay (a glob such as "**/*.png" is not a comment)."""
    return GRADLE_TOKEN.sub(lambda m: m[0] if m[0][0] in '"\'' else ' ', text)


def build_excludes(code, asset):
    """True when `asset` is a string literal argument of an `exclude(...)` or `resources.exclude(...)` call in comment-free code."""
    return any(f'"{asset}"' in call[1] for call in EXCLUDE_CALL.finditer(code))


def exception_registry_issues(root, registry=None):
    """The registry stays true: each entry names a live script that is still procedural, its decision and reason, the outputs it
    writes, and the native builds that leave the asset out."""
    registry = ART_SCRIPT_EXCEPTIONS if registry is None else registry
    issues = []
    for path, entry in sorted(registry.items()):
        script = root / path
        if not script.is_file():
            issues.append(f'{path}: listed in ART_SCRIPT_EXCEPTIONS but missing; remove the entry')
            continue
        source = script.read_text(encoding='utf-8')
        if not is_procedural_render(source, path):
            issues.append(f'{path}: listed in ART_SCRIPT_EXCEPTIONS but no longer a procedural render; remove the entry')
        if not entry.get('decision') or len(entry.get('reason', '')) < MIN_REASON_CHARS:
            issues.append(f'{path}: an exception names its decision and says what the picture carries and what is lost')
        for output in entry['outputs']:
            if not (root / output).is_file():
                issues.append(f'{path}: its output {output} is missing; run the script')
            elif Path(output).name not in source:
                issues.append(f'{path}: does not write {output}; the entry and the script disagree')
        for asset in entry.get('native_excluded', ()):
            issues.extend(native_exclude_issues(root, asset, f'the {path} picture'))
    return issues


def native_exclude_issues(root, asset, owner):
    """Each native build file leaves the web-only `asset` out with an exclude(...) call (a comment naming it does not count)."""
    issues = []
    for build in NATIVE_BUILD_FILES:
        if not (root / build).is_file():
            issues.append(f'{build}: missing; it must leave {asset} out of the native build ({owner} is web only)')
        elif not build_excludes(code_without_comments((root / build).read_text(encoding='utf-8')), asset):
            issues.append(f'{build}: must leave {asset} out of the native build with an exclude(...) call ({owner} is web only)')
    return issues


def web_only_asset_issues(root, assets=None):
    """The web-only pictures stay out of the desktop and Android builds."""
    assets = WEB_ONLY_ASSETS if assets is None else assets
    return [issue for asset, owner in sorted(assets.items()) for issue in native_exclude_issues(root, asset, owner)]


def glob_pattern(pattern):
    """A Gradle exclude pattern as a regex over a path under assets: `**/` is any depth, `*` stays inside one name."""
    parts = re.split(r'(\*\*/|\*\*|\*)', pattern)
    return re.compile(''.join({'**/': '(?:.*/)?', '**': '.*', '*': '[^/]*'}.get(part, re.escape(part)) for part in parts))


def named_by_code(asset, literals):
    """True when a string literal names `asset`: its path, its file name, or the front of its path (a name built from parts)."""
    name, top = asset.rsplit('/', 1)[-1], asset.split('/', 1)[0] + '/'
    return any(literal == name or literal.endswith('/' + name) or literal.startswith(top) and asset.startswith(literal)
               for literal in literals)


def native_missing_asset_issues(root):
    """No native build leaves out a file the shared code names: the web build alone would find it, and the others crash (#904)."""
    assets, sources = root / 'assets', root / CORE_SOURCES
    files = [path.relative_to(assets).as_posix() for path in sorted(assets.rglob('*')) if path.is_file()]
    literals = {literal for path in sorted(sources.rglob('*.java'))
                for literal in STRING_LITERAL.findall(code_without_comments(path.read_text(encoding='utf-8')))}
    issues = []
    for build in NATIVE_BUILD_FILES:
        if not (root / build).is_file():
            continue  # a missing build file is reported where a file has to be left out
        code = code_without_comments((root / build).read_text(encoding='utf-8'))
        patterns = [glob_pattern(literal) for call in EXCLUDE_CALL.finditer(code) for literal in STRING_LITERAL.findall(call[1])]
        issues.extend(f'{build}: leaves {asset} out of a native build, but {CORE_SOURCES} names it'
                      for asset in files if not asset.endswith(NOT_GAME_FILES)
                      and any(pattern.fullmatch(asset) for pattern in patterns) and named_by_code(asset, literals))
    return issues


def png_contract(path, data, size, colors, alpha_mode):
    """Inspect PNG metadata without adding an imaging dependency to release builds."""
    if data[:8] != b'\x89PNG\r\n\x1a\n':
        return [f'{path}: not a PNG']
    chunks = {}
    offset = 8
    while offset + 12 <= len(data):
        length = struct.unpack('>I', data[offset:offset + 4])[0]
        if offset + length + 12 > len(data):
            return [f'{path}: truncated PNG chunk']
        chunks[data[offset + 4:offset + 8]] = data[offset + 8:offset + 8 + length]
        offset += length + 12
    header = chunks.get(b'IHDR', b'')
    if len(header) != 13:
        return [f'{path}: missing PNG header']
    width, height, depth, mode = struct.unpack('>IIBB', header[:10])
    issues = []
    if (width, height) != size:
        issues.append(f'{path}: expected native {size}, found {(width, height)}')
    palette = chunks.get(b'PLTE', b'')
    if mode != 3 or not palette or len(palette) // 3 > colors:
        issues.append(f'{path}: expected indexed PNG with at most {colors} palette entries including transparency')
    alpha = chunks.get(b'tRNS', b'')
    if alpha_mode != 'opaque' and (not alpha or 0 not in alpha):
        issues.append(f'{path}: transparent background required')
    if alpha_mode == 'binary' and any(value not in (0, 255) for value in alpha):
        issues.append(f'{path}: gameplay alpha must be binary; no antialiased edges')
    if alpha_mode == 'opaque' and any(value != 255 for value in alpha):
        issues.append(f'{path}: full-frame world surface must be opaque')
    return issues


def rgba_contract(path, data, size):
    """A soft parallax sheet: 8-bit RGBA at its native size. Its alpha is deliberately free (pixel defocus, glow)."""
    if data[:8] != b'\x89PNG\r\n\x1a\n' or data[12:16] != b'IHDR' or len(data) < 26:
        return [f'{path}: not a PNG']
    width, height, depth, mode = struct.unpack('>IIBB', data[16:26])
    issues = []
    if (width, height) != size:
        issues.append(f'{path}: expected native {size}, found {(width, height)}')
    if (depth, mode) != (8, 6):
        issues.append(f'{path}: expected an 8-bit RGBA PNG (a soft-alpha sheet)')
    return issues


def parallax_contracts(root):
    """The scenery and foreground sheets: each registered one meets its category, and no unregistered PNG lies beside them."""
    issues = []
    for name, size in {**PARALLAX_LAYER_SHEETS, **PARALLAX_SOFT_SHEETS}.items():
        relative = f'{PARALLAX_IMAGE_DIR}/{name}.png'
        path = root / relative
        if max(size) > PARALLAX_MAX_SIDE:
            issues.append(f'{relative}: registered size {size} exceeds the {PARALLAX_MAX_SIDE} px texture side limit')
        if not path.is_file():
            issues.append(f'{relative}: missing authored image')
        elif name in PARALLAX_SOFT_SHEETS:
            issues.extend(rgba_contract(relative, path.read_bytes(), size))
        else:
            issues.extend(png_contract(relative, path.read_bytes(), size, HUD_PALETTE_SIZE, 'binary'))
    for path in sorted((root / PARALLAX_IMAGE_DIR).glob('*.png')):
        if path.stem not in PARALLAX_LAYER_SHEETS and path.stem not in PARALLAX_SOFT_SHEETS:
            issues.append(f'{PARALLAX_IMAGE_DIR}/{path.name}: unregistered parallax sheet; add it to tools/sprite_layouts.py')
    return issues


def rgb_contract(path, data, size):
    """The painted map spread (D318): 8-bit RGB with no alpha at its native size. Washes this wide band visibly in a 256-colour palette."""
    if data[:8] != b'\x89PNG\r\n\x1a\n' or data[12:16] != b'IHDR' or len(data) < 26:
        return [f'{path}: not a PNG']
    width, height, depth, mode = struct.unpack('>IIBB', data[16:26])
    issues = []
    if (width, height) != size:
        issues.append(f'{path}: expected native {size}, found {(width, height)}')
    if (depth, mode) != (8, 2):
        issues.append(f'{path}: expected an opaque 8-bit RGB PNG (the painted map spread)')
    return issues


def map_contracts(root):
    """The map of Kimeria: the painted spread in true colour, its marks and the paper figures with soft alpha; nothing else is a picture there."""
    soft = {'map-marks': MAP_MARKS_IMAGE_SIZE, 'map-edgard': MAP_EDGARD_IMAGE_SIZE, 'map-imp-tree': MAP_BOSS_IMAGE_SIZE}
    contracts = {'map-spread': (rgb_contract, MAP_SPREAD_IMAGE_SIZE)} | {name: (rgba_contract, size) for name, size in soft.items()}
    return registered_pictures(root, MAP_IMAGE_DIR, contracts)


def cutout_contracts(root):
    """The paper cut-outs of the book (D318): soft-alpha RGBA at their native size; nothing else is a picture there."""
    return registered_pictures(root, BOOK_CUTOUT_IMAGE_DIR, {'items': (rgba_contract, BOOK_CUTOUT_ITEMS_IMAGE_SIZE),
                                                             'fairy': (rgba_contract, BOOK_CUTOUT_FAIRY_IMAGE_SIZE)})


def registered_pictures(root, directory, contracts):
    """Every picture of {name: (contract, size)} lies in ``directory`` and meets it, and no other PNG does."""
    issues = []
    for name, (contract, size) in contracts.items():
        relative = f'{directory}/{name}.png'
        if not (root / relative).is_file():
            issues.append(f'{relative}: missing authored image')
        else:
            issues.extend(contract(relative, (root / relative).read_bytes(), size))
    for path in sorted((root / directory).glob('*.png')):
        if path.stem not in contracts:
            issues.append(f'{directory}/{path.name}: unregistered picture; add it to tools/check_sprite_art.py')
    return issues


def image_contracts(root):
    issues = []
    contracts = [(f'assets/images/objects/{name}.png', size, WORLD_PALETTE_SIZE,
        'opaque' if name in OPAQUE_WORLD_IMAGES else 'binary') for name, size in WORLD_IMAGES.items()]
    contracts += [(f'assets/images/HUD/{name}.png', HUD_ICON_SIZE, HUD_PALETTE_SIZE, 'soft')
                  for name in HUD_ICONS]
    # Touch controls are small indexed pixel art with binary alpha, on the world-art palette limit.
    contracts += [(f'assets/images/HUD/touch/{name}.png', size, WORLD_PALETTE_SIZE, 'binary')
                  for name, size in TOUCH_CONTROL_SIZES.items()]
    # The dialogue screen frame (#337, D78): native pixel art on the world-art palette limit.
    contracts += [(f'assets/images/ui/dialogue-{name}.png', size, WORLD_PALETTE_SIZE,
                   'opaque' if name in OPAQUE_DIALOGUE_IMAGES else 'binary') for name, size in DIALOGUE_IMAGES.items()]
    # The boss health bar (#543): native pixel art on the world-art palette limit; the frame plate is opaque, the segments binary.
    contracts += [(f'assets/images/ui/boss/{name}.png', size, WORLD_PALETTE_SIZE,
                   'opaque' if name in OPAQUE_BOSS_HUD_IMAGES else 'binary') for name, size in BOSS_HUD_SHEETS.items()]
    # The Kimeria arms (#350, #416): the menu mark and the ending's sun, native pixel art, binary alpha.
    contracts.append(('assets/images/ui/kimeria-arms.png', ARMS_IMAGE_SIZE, WORLD_PALETTE_SIZE, 'binary'))
    # The closed book (#921, D217): the cover of the loading and start screens, composed from hand-typed grids, opaque.
    contracts.append(('assets/images/ui/book-cover.png', BOOK_COVER_SIZE, HUD_PALETTE_SIZE, 'opaque'))
    contracts.append(('assets/images/ui/book-ink-line.png', BOOK_INK_LINE_SIZE, HUD_PALETTE_SIZE, 'opaque'))
    contracts.append(('assets/images/ui/book-ink-frame.png', BOOK_INK_FRAME_SIZE, HUD_PALETTE_SIZE, 'binary'))
    # The little reader (#904, D217): the red-pencil drawings, copied from their grids, and the inside of the back cover.
    contracts += [(f'assets/images/ui/child-{name}.png', size, WORLD_PALETTE_SIZE, 'binary') for name, size in CHILD_DRAWINGS.items()]
    contracts.append(('assets/images/ui/book-endpaper.png', INTRO_BOOK_LEAF_SIZE, HUD_PALETTE_SIZE, 'opaque'))
    # The intro book (#536, D133): opaque indexed UI art composed from authored grids, on the HUD palette limit.
    contracts += [(f'assets/images/ui/{name}.png', size, HUD_PALETTE_SIZE, 'opaque') for name, size in INTRO_BOOK_IMAGES.items()]
    # The hero (#343, D79): world pixel art, 16 palette entries including transparency, binary alpha.
    contracts += [(f'assets/images/hero/hero-{name}.png', size, WORLD_PALETTE_SIZE, 'binary') for name, size in HERO_IMAGES.items()]
    # The redrawn enemy sheets (2026-11-21): RedMob and Bat from art/objects/enemy grids, world pixel art, binary alpha.
    contracts += [(f'assets/images/enemy/{name}.png', size, WORLD_PALETTE_SIZE, 'binary') for name, size in ENEMY_IMAGES.items()]
    # The silver thread on death (#341, D81): the strand and glint the computed curve is stamped with.
    contracts.append(('assets/images/objects/silver-thread.png', SILVER_THREAD_SIZE, WORLD_PALETTE_SIZE, 'binary'))
    for relative, size, colors, alpha_mode in contracts:
        path = root / relative
        if not path.is_file():
            issues.append(f'{relative}: missing authored image')
        else:
            issues.extend(png_contract(relative, path.read_bytes(), size, colors, alpha_mode))
    return issues + parallax_contracts(root) + map_contracts(root) + cutout_contracts(root)


def two_pool_registry_issues(root, registry=None):
    """Each TWO_POOL_SUBCLASSES entry names a live class that still extends TwoPoolFx and argues itself in at least MIN_REASON_CHARS."""
    registry = TWO_POOL_SUBCLASSES if registry is None else registry
    issues = []
    for path, reason in registry.items():
        file = root / BASE / path
        if not file.is_file() or not re.search(r'\bextends\s+TwoPoolFx\b', code_only(file.read_text(encoding='utf-8'))):
            issues.append(f'{path}: listed in TWO_POOL_SUBCLASSES but does not extend TwoPoolFx')
        if len(reason) < MIN_REASON_CHARS:
            issues.append(f'{path}: its TWO_POOL_SUBCLASSES reason is under {MIN_REASON_CHARS} characters')
    return issues


def check(root):
    directory = root / BASE
    if not directory.is_dir():
        raise ValueError(f'Java source directory is missing: {directory}')
    issues = []
    for path in sorted(directory.rglob('*.java')):
        issues.extend(violations(path.relative_to(directory).as_posix(), path.read_text(encoding='utf-8')))
    if (root / BASE / 'effects/TwoPoolFx.java').is_file():
        issues.extend(two_pool_registry_issues(root))
    for name in EXPORT_DIRS:
        for path in sorted((root / name).rglob('*.py')):
            relative, source = path.relative_to(root).as_posix(), path.read_text(encoding='utf-8')
            issues.extend(python_art_violations(relative, source))
            issues.extend(procedural_script_violations(relative, source))
        for path in sorted((root / name).rglob('*.java')):
            code = code_only(path.read_text(encoding='utf-8'))
            for match in re.finditer(r'\.\s*(?:fillRect|fillOval|fillPolygon|drawLine|drawOval|drawPolygon|setRGB)\s*\(', code):
                issues.append(f'{path.relative_to(root).as_posix()}:{code.count(chr(10), 0, match.start()) + 1}: shape painting is not an authored sprite export')
    if (root / 'assets').is_dir():
        issues.extend(image_contracts(root))
        issues.extend(exception_registry_issues(root))
        issues.extend(web_only_asset_issues(root))
        issues.extend(native_missing_asset_issues(root))
    return issues


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--root', type=Path, default=ROOT)
    parser.add_argument('--hook', action='store_true')
    args = parser.parse_args()
    try:
        if args.hook:
            # Read only the stable event envelope, never transcripts or credentials.
            json.load(sys.stdin)
        issues = check(args.root.resolve())
    except (OSError, ValueError, SyntaxError, json.JSONDecodeError) as error:
        print(f'Sprite art guard could not run: {error}', file=sys.stderr)
        return 2
    if issues:
        print('Game objects require authored sprites; primitive placeholders are forbidden.\n' + '\n'.join(issues[:15]), file=sys.stderr)
        return 2
    if args.hook:
        print('{}')
    else:
        print('Sprite art guard passed: authored object art and separate world/HUD PNG contracts.')
    return 0


if __name__ == '__main__':
    sys.exit(main())
