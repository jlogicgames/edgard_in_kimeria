#!/usr/bin/env python3
"""Prepare authored raster art: native pixel sprites and separate detailed HUD icons."""
from pathlib import Path
from PIL import Image, ImageOps
import moon_rim

ROOT = Path(__file__).resolve().parents[1]
from sprite_layouts import (WORLD_FRAMES, WORLD_PALETTE_SIZE, HUD_PALETTE_SIZE,
    WORLD_PALETTE_BITS, HUD_PALETTE_BITS, ALPHA_THRESHOLD, OPAQUE_ALPHA,
    LEVER_FRAME_SIZE, LEVER_FRAME_COUNT, LADDER_FRAME_SIZE, LADDER_FRAME_COUNT,
    WALL_FRAME_SIZE, PLATFORM_SIZE, HUD_ICON_SIZE, ESCALATOR_FRAME_SIZE, ESCALATOR_WIDE_FRAME_SIZE, ESCALATOR_ON_FRAMES,
    ITEM_FRAME_SIZE, ITEM_STRIP_SIZE, ITEM_STRIPS, HUD_ICONS, RGB_CHANNELS, DEN_PIT_SIZE, TABLET_PIECE_SIZE)
import forest_trap_sprites as grids
from dialogue_frame_sprites import indexed


def export(source, target, size, pixel_art):
    artwork = Image.open(source).convert('RGBA')
    if pixel_art:
        # Remove generated edge coverage, not draw geometry. World alpha is binary.
        artwork.putalpha(artwork.getchannel('A').point(lambda alpha: OPAQUE_ALPHA if alpha >= ALPHA_THRESHOLD else 0))
    bounds = artwork.getchannel('A').getbbox()
    if bounds is None:
        raise ValueError(f'{source}: no artwork')
    artwork = ImageOps.contain(artwork.crop(bounds), size,
        Image.Resampling.NEAREST if pixel_art else Image.Resampling.LANCZOS)
    output = Image.new('RGBA', size)
    output.paste(artwork, ((size[0] - artwork.width) // 2, (size[1] - artwork.height) // 2))
    output = output.quantize(colors=WORLD_PALETTE_SIZE if pixel_art else HUD_PALETTE_SIZE,
        method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    target.parent.mkdir(parents=True, exist_ok=True)
    output.save(target, bits=WORLD_PALETTE_BITS if pixel_art else HUD_PALETTE_BITS)
    print(target.relative_to(ROOT))


def export_levers():
    # The floor lever (#413) is hand-drawn in art/objects/lever.grid: frames on (frame 0, handle right) and off (frame 1,
    # handle left), sharing one base and pivot. The export is exact: one palette entry per grid colour, nothing merged.
    size, colors, frames = grids.parse(ROOT / 'art/objects/lever.grid')
    if size != (LEVER_FRAME_SIZE, LEVER_FRAME_SIZE) or tuple(name for name, _ in frames) != ('on', 'off'):
        raise ValueError('lever.grid must hold two registered square frames: on, off')
    # Frames side by side, row by row: the strip is the grid's characters looked up in its colour table.
    clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
    data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear
                    for y in range(LEVER_FRAME_SIZE) for _, rows in frames for char in rows[y])
    strip = Image.frombytes('RGBA', (LEVER_FRAME_SIZE * LEVER_FRAME_COUNT, LEVER_FRAME_SIZE), data)
    target = ROOT / 'assets/images/objects/lever.png'
    indexed(strip, False).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
    with Image.open(target) as written:
        if written.convert('RGBA').tobytes() != strip.tobytes():
            raise ValueError('lever: the export changed pixels')
    print(target.relative_to(ROOT))


def export_page():
    # The lore page (#777, D199) is hand-drawn in art/objects/page.grid: two registered 16x16 frames (a, b) in one strip, like the
    # other collectables. The moon rim is typed into the grid (top edges only), so the export is exact: one palette entry per colour.
    size, colors, frames = grids.parse(ROOT / 'art/objects/page.grid')
    if size != (ITEM_FRAME_SIZE, ITEM_FRAME_SIZE) or tuple(name for name, _ in frames) != ('a', 'b'):
        raise ValueError('page.grid must hold two registered square frames: a, b')
    clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
    data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear
                    for y in range(ITEM_FRAME_SIZE) for _, rows in frames for char in rows[y])
    strip = Image.frombytes('RGBA', ITEM_STRIP_SIZE, data)
    target = ROOT / 'assets/images/objects/page.png'
    indexed(strip, False).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
    with Image.open(target) as written:
        if written.convert('RGBA').tobytes() != strip.tobytes():
            raise ValueError('page: the export changed pixels')
    print(target.relative_to(ROOT))


def export_den_pit():
    # The wolf den's pit (#995, D71) is hand-drawn in art/objects/den-pit.grid: one registered 48x64 frame, the inside of the pit.
    # The moon rim is typed into the grid (bone tops only), so the export is exact: one palette entry per colour.
    size, colors, frames = grids.parse(ROOT / 'art/objects/den-pit.grid')
    if size != DEN_PIT_SIZE or tuple(name for name, _ in frames) != ('pit',):
        raise ValueError('den-pit.grid must hold one registered 48x64 frame: pit')
    clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
    data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear for row in frames[0][1] for char in row)
    image = Image.frombytes('RGBA', DEN_PIT_SIZE, data)
    target = ROOT / 'assets/images/objects/den-pit.png'
    indexed(image, False).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
    with Image.open(target) as written:
        if written.convert('RGBA').tobytes() != image.tobytes():
            raise ValueError('den-pit: the export changed pixels')
    print(target.relative_to(ROOT))


def export_tablet_piece():
    # A piece of the healer's tablet (#994) is hand-drawn in art/objects/tablet-piece.grid: one registered 16x16 frame.
    # The moon rim is typed into the grid (top edges only), so the export is exact: one palette entry per colour.
    size, colors, frames = grids.parse(ROOT / 'art/objects/tablet-piece.grid')
    if size != TABLET_PIECE_SIZE or tuple(name for name, _ in frames) != ('piece',):
        raise ValueError('tablet-piece.grid must hold one registered 16x16 frame: piece')
    clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
    data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear for row in frames[0][1] for char in row)
    image = Image.frombytes('RGBA', TABLET_PIECE_SIZE, data)
    target = ROOT / 'assets/images/objects/tablet-piece.png'
    indexed(image, False).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
    with Image.open(target) as written:
        if written.convert('RGBA').tobytes() != image.tobytes():
            raise ValueError('tablet-piece: the export changed pixels')
    print(target.relative_to(ROOT))


def export_escalators():
    # The lift (#1221, D325) is hand-drawn in art/objects/escalator.grid, the 64 px one in escalator-wide.grid: frame off ->
    # GreyOff(Wide).png, frames on1..on8 -> GreyOn(Wide).png in one row (Escalator.java's order). Exact export with the moon rim
    # (D92); nothing merged.
    on = tuple(f'on{n}' for n in range(1, ESCALATOR_ON_FRAMES + 1))
    for source, suffix, expected in (('escalator', '', ESCALATOR_FRAME_SIZE), ('escalator-wide', 'Wide', ESCALATOR_WIDE_FRAME_SIZE)):
        size, colors, frames = grids.parse(ROOT / f'art/objects/{source}.grid')
        if size != expected or tuple(name for name, _ in frames) != ('off', *on):
            raise ValueError(f'{source}.grid must hold {expected} frames: off, ' + ', '.join(on))
        rows = dict(frames)
        clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
        for stem, names in ((f'GreyOff{suffix}', ('off',)), (f'GreyOn{suffix}', on)):
            data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear
                            for y in range(size[1]) for name in names for char in rows[name][y])
            strip = moon_rim.rim(Image.frombytes('RGBA', (size[0] * len(names), size[1]), data), size)
            target = ROOT / 'assets/images/objects' / f'{stem}.png'
            indexed(strip, False).save(target, bits=WORLD_PALETTE_BITS, transparency=0)
            with Image.open(target) as written:
                if written.convert('RGBA').tobytes() != strip.tobytes():
                    raise ValueError(f'{stem}: the export changed pixels')
            print(target.relative_to(ROOT), 'moon rim')


def export_ladders():
    # The master is authored at native size; the two registered frames (top, middle) share one palette.
    source = Image.open(ROOT / 'art/objects/ladder-pixel.png').convert('RGBA')
    expected = (LADDER_FRAME_SIZE * LADDER_FRAME_COUNT, LADDER_FRAME_SIZE)
    if source.size != expected:
        raise ValueError(f'Ladder master must be a native {expected} sheet: top, middle')
    source.putalpha(source.getchannel('A').point(lambda alpha: OPAQUE_ALPHA if alpha >= ALPHA_THRESHOLD else 0))
    strip = source.quantize(colors=WORLD_PALETTE_SIZE, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
    target = ROOT / 'assets/images/objects/ladder.png'
    strip.save(target, bits=WORLD_PALETTE_BITS)
    print(target.relative_to(ROOT))


def export_item_strips():
    # Ingredient masters are native 32x16 sheets (two registered 16x16 frames, one shared palette).
    for name in ITEM_STRIPS:
        source = Image.open(ROOT / 'art/objects' / f'{name}-pixel.png').convert('RGBA')
        if source.size != ITEM_STRIP_SIZE:
            raise ValueError(f'{name} master must be a native {ITEM_STRIP_SIZE} sheet')
        source.putalpha(source.getchannel('A').point(lambda alpha: OPAQUE_ALPHA if alpha >= ALPHA_THRESHOLD else 0))
        strip = source.quantize(colors=WORLD_PALETTE_SIZE, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
        target = ROOT / 'assets/images/objects' / f'{name}.png'
        strip.save(target, bits=WORLD_PALETTE_BITS)
        print(target.relative_to(ROOT))


def export_gate_wall():
    # The lever-driven wooden gate and the light in its grooves (D332): two hand-typed grids of one 48x96 frame, exported exactly.
    for name, frame in (('wall-gate', 'wall'), ('wall-gate-light', 'light')):
        size, colors, frames = grids.parse(ROOT / f'art/objects/{name}.grid')
        if size != WALL_FRAME_SIZE or [title for title, _ in frames] != [frame]:
            raise ValueError(f'{name}.grid must be one {WALL_FRAME_SIZE} frame named {frame}')
        if len(colors) > WORLD_PALETTE_SIZE - 1:  # '.' is one of the entries; the gate's moon rim takes the last free one
            raise ValueError(f'{name}.grid: too many colours to leave room for the moon rim')
        rows = frames[0][1]
        artwork = Image.new('RGBA', size)
        artwork.putdata([colors[char] + (OPAQUE_ALPHA,) if colors[char] else (0, 0, 0, 0) for row in rows for char in row])
        target = ROOT / f'assets/images/objects/{name}.png'
        target.parent.mkdir(parents=True, exist_ok=True)
        artwork.quantize(colors=WORLD_PALETTE_SIZE, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(
            target, bits=WORLD_PALETTE_BITS)
        print(target.relative_to(ROOT))


def export_platform():
    # Fit the authored platform silhouette to its exact native 32x16 gameplay frame.
    source = Image.open(ROOT / 'art/objects/platform-pixel.png').convert('RGBA')
    source.putalpha(source.getchannel('A').point(
        lambda alpha: OPAQUE_ALPHA if alpha >= ALPHA_THRESHOLD else 0))
    bounds = source.getchannel('A').getbbox()
    if bounds is None:
        raise ValueError('Platform master has no artwork')
    artwork = source.crop(bounds).resize(PLATFORM_SIZE, Image.Resampling.NEAREST)
    artwork = artwork.quantize(colors=WORLD_PALETTE_SIZE, method=Image.Quantize.FASTOCTREE,
        dither=Image.Dither.NONE)
    target = ROOT / 'assets/images/objects/platform.png'
    target.parent.mkdir(parents=True, exist_ok=True)
    artwork.save(target, bits=WORLD_PALETTE_BITS)
    print(target.relative_to(ROOT))


# Object sheets exported with the moon rim (D92, tools/moon_rim.py): target stem -> frame cell. Applied to the exported
# sheet, so re-running this script reproduces the rimmed PNG; the rim is idempotent.
RIM_OBJECTS = {'ladder': (LADDER_FRAME_SIZE, LADDER_FRAME_SIZE), 'stone': WORLD_FRAMES['stone'],
               'fireball': WORLD_FRAMES['fireball'], 'wall-gate': WALL_FRAME_SIZE, 'platform': PLATFORM_SIZE,
               'lever': (LEVER_FRAME_SIZE, LEVER_FRAME_SIZE),  # #236: the lever's ink on the near-black forest play band
               # #236: the healer's ingredients over their halo on forest-2's near-black layers (outline 0.151 and 0.057 with ink)
               'bat': (ITEM_FRAME_SIZE, ITEM_FRAME_SIZE), 'mushroom': (ITEM_FRAME_SIZE, ITEM_FRAME_SIZE)}


def rim_objects():
    for name, cell in RIM_OBJECTS.items():
        target = ROOT / 'assets/images/objects' / f'{name}.png'
        sheet = Image.open(target).convert('RGBA')
        if len({p[:RGB_CHANNELS] for p in sheet.get_flattened_data() if p[RGB_CHANNELS]}) >= WORLD_PALETTE_SIZE - 1:
            # The rim is one more colour; a full generated palette first gives up its closest pair.
            sheet = sheet.quantize(colors=WORLD_PALETTE_SIZE - 1, method=Image.Quantize.FASTOCTREE,
                                   dither=Image.Dither.NONE).convert('RGBA')
        rimmed = moon_rim.rim(sheet, cell)
        packed = rimmed.quantize(colors=WORLD_PALETTE_SIZE, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
        if packed.convert('RGBA').tobytes() != rimmed.tobytes():
            raise ValueError(f'{name}: the rimmed sheet does not fit {WORLD_PALETTE_SIZE} palette entries')
        packed.save(target, bits=WORLD_PALETTE_BITS)
        print(target.relative_to(ROOT), 'moon rim')


def grid_master(name):
    # A HUD icon typed by hand as a grid (the Bat wing jar #345, the Mushroom D43) is converted 1:1 into its master PNG:
    # each character looked up in the grid's colour table, nothing drawn. Written only when a pixel changed.
    source = ROOT / 'art/hud' / f'{name}-master.grid'
    if not source.exists():
        return
    size, colors, frames = grids.parse(source)
    if size != HUD_ICON_SIZE or len(frames) != 1:
        raise ValueError(f'{source.name} must hold one {HUD_ICON_SIZE} frame')
    clear = bytes(RGB_CHANNELS + 1)  # one transparent RGBA pixel
    data = b''.join(bytes(colors[char] + (OPAQUE_ALPHA,)) if colors[char] else clear
                    for row in frames[0][1] for char in row)
    master = Image.frombytes('RGBA', size, data)
    target = ROOT / 'art/hud' / f'{name}-master.png'
    if target.exists():
        with Image.open(target) as written:
            if written.convert('RGBA').tobytes() == master.tobytes():
                return
    master.save(target)
    print(target.relative_to(ROOT))


if __name__ == '__main__':
    for name, size in WORLD_FRAMES.items():
        export(ROOT / 'art/objects' / f'{name}-pixel.png',
            ROOT / 'assets/images/objects' / f'{name}.png', size, True)
    export_levers()
    export_page()
    export_den_pit()
    export_tablet_piece()
    export_escalators()
    export_ladders()
    export_item_strips()
    export_gate_wall()
    export_platform()
    rim_objects()
    for name in HUD_ICONS:
        grid_master(name)
        source = ROOT / 'art/hud' / f'{name}-master.png'
        export(source, ROOT / 'assets/images/HUD' / f'{name}.png', HUD_ICON_SIZE, False)
    from forest_trap_sprites import export_all as export_forest_traps
    export_forest_traps()
