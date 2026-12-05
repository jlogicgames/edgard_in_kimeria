#!/usr/bin/env python3
"""The web loading screen's art (#824): the arms of Kimeria as a detailed illustration, and its runtime atlas.

The loading screen (`KimeriaPreloader`) shows the shield dim, with a put-out sun, and lights the sun ray by ray as the files
arrive. This script renders that drawing in the finish of the dialogue portraits (contour, natural shading, warm gold, the
moon's light from the upper right) and exports two files:

  art/loading/loading-arms-master.png     the lit arms, transparent, at SS times the logical size (the master, 1024x1536)
  assets/images/ui/loading-arms.png       the runtime atlas: the dim arms plus the lit pieces (a PNG8 with a palette alpha),
                                          at EXPORT texels to a logical pixel (2x: the dim arms are 512x768 texels)

The picture is a numerical render, not a hand drawing: signed distance fields of the shapes, a height map for the bevels and
a light from the upper right, supersampled and reduced. It paints with array maths only; it never uses `ImageDraw` or
`putpixel`, which is why the old art gate passed it and why it is the one argued exception to "tools never paint art" (D201,
`ART_SCRIPT_EXCEPTIONS` in `tools/check_sprite_art.py`). Run it from the repository root, `python3 tools/loading_arms.py`, after editing a constant below; the layout the
game reads is `ui.LoadingArms`, and `LoadingArmsTest` fails when the two disagree.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
MASTER = ROOT / 'art/loading/loading-arms-master.png'
TARGET = ROOT / 'assets/images/ui/loading-arms.png'

# ---- canvas -----------------------------------------------------------------------------------------------------------
# Units: the drawing constants below are in LOGICAL pixels (the arms picture is 256x384, the size the loading screen lays out).
# The master is SS samples to a logical pixel; the atlas is EXPORT texels to a logical pixel (a clean SS / EXPORT box reduction
# of the master, 2x2 samples to a texel). ui.LoadingArms.PIECES and PIECE_PAD / ATLAS_W below are in TEXELS.
SS = 4                              # supersampling: the master is SS times the logical size
EXPORT = 2                          # texels per logical pixel in the runtime atlas (#824, author 2026-12-05: the atlas is 2x)
REDUCE = SS // EXPORT               # master samples per atlas texel along each axis
CANVAS_W = 256                      # the arms picture, logical pixels
CANVAS_H = 384
TEX_W = CANVAS_W * EXPORT           # the dim arms in the atlas, texels
TEX_H = CANVAS_H * EXPORT
CHANNELS = 3
EPS = 1e-6
HALF = 0.5
POLY_MARGIN = 5.6                  # how far past a polygon's box its distance is computed
RIM_W = 1.7
GLINT_COLOUR = 0xfff6c8
BLOCK_AXES = (1, 3)                 # the REDUCE blocks' axes after a reshape
FAR = 1e4                           # a distance for "outside every window"

# ---- colours (RGB as 0xRRGGBB) ----------------------------------------------------------------------------------------
INK = 0x0b0814                      # the arms' contour (art/heraldry/kimeria-arms.png)
BYTE = 255
SHIFT_R = 16
SHIFT_G = 8
# Ramps are (position, colour) stops; a shading value in 0..1 picks a colour along them.
GOLD_STOPS = ((0.00, 0x241204), (0.16, 0x5a360a), (0.34, 0x946010), (0.52, 0xcf9a1a), (0.70, 0xf5c52e),
              (0.80, 0xffd23a), (0.90, 0xffe58a), (1.00, 0xfff6c8))
BLUE_STOPS = ((0.00, 0x080d26), (0.25, 0x14214f), (0.45, 0x1f2f6e), (0.62, 0x2c4491), (0.80, 0x4565b8), (1.00, 0x8aa8ee))
RED_STOPS = ((0.00, 0x2e050c), (0.30, 0x6e0e18), (0.55, 0xb02a2a), (0.80, 0xe2493c), (1.00, 0xffc2a8))
ASH_STOPS = ((0.00, 0x07081a), (0.40, 0x12142c), (0.70, 0x262c52), (1.00, 0x464e70))   # the put-out sun (D95)
BORDER_LINE = 0x2a1606              # the thin dark line between the gold border and the blue field
MOON_RIM = 0xcfe0ff                 # the moon's pale rim on the upper right edges
MOON_GLOW = 0xffc44a                # the warm light the lit sun throws on the field

# ---- light: the moon, up and right -------------------------------------------------------------------------------------
LIGHT = (0.55, -0.55, 0.64)         # toward the light (x right, y DOWN in the picture, z toward the viewer)
LIGHT_Z = LIGHT[2]
RIM_DIR = (0.7071, -0.7071)         # the edge normal that catches the rim light
AMBIENT = 0.06
DIFFUSE_GAIN = 1.04
SPEC_POWER = 28
SPEC_GAIN = 0.5

# ---- the shield -------------------------------------------------------------------------------------------------------
CX = 128                            # the picture's axis
SHIELD_TOP = 98
SHIELD_TIP = 360
SHIELD_SIDE_END = 228
SHIELD_HALF_W = 112
SHIELD_CURVE = 1.4                  # the bottom's bulge: the half width is HALF_W * (1 - t ** CURVE)
SHIELD_CURVE_STEPS = 140
INK_W = 2.6                         # the contour's width, outside the shape
BORDER_W = 13.0                     # the gold border
BORDER_H = 4.0                      # the height of its rounded profile
BORDER_LINE_W = 1.3
FILLET_AT = 10.0
FILLET_W = 1.8
FILLET_H = 1.6
FIELD_SHADOW_SHIFT = (5.0, -5.0)    # where the border's shadow falls: the border lies toward the light
FIELD_SHADOW_REACH = 7.0
FIELD_SHADOW_GAIN = 0.34
FIELD_BASE = 0.36
FIELD_SHEEN_GAIN = 0.34
FIELD_DEPTH_GAIN = 0.13
FIELD_SHEEN_AXIS = (0.7071, -0.7071)
FIELD_SHEEN_LO = -0.35
FIELD_SHEEN_HI = 1.0
FIELD_SHEEN_SPAN = 150.0

# ---- the sun ---------------------------------------------------------------------------------------------------------
SUN_CX = CX
SUN_CY = 203.0
SUN_R = 36.0
SUN_DOME = 0.62                     # how round the disc is (height over radius)
SUN_RING_AT = 0.74
SUN_RING_W = 1.3
SUN_GLINT_AT = (0.36, -0.40)
SUN_GLINT_R = 0.13
RAY_ANGLES = (0, 45, 90, 135, 180, 225, 270, 315)  # clockwise from the top, degrees: top first
RAY_GAP = 6.0                       # between the disc and a ray's inner point
RAY_LONG = 42.0
RAY_SHORT = 30.0
RAY_WIDE = 7.0
RAY_NARROW = 5.4
RAY_WIDEST_AT = 0.16                # where the blade is widest along its length (share of the length)
RAY_FOOT = 0.45                     # the blade's inner end: this share of its width
RAY_RIDGE = 3.2                     # the blade's ridge height
GLOW_REACH = 78.0
GLOW_GAIN = 0.28
GLOW_FALL = 2.0

# ---- the crown --------------------------------------------------------------------------------------------------------
CROWN_TOP = 25
CROWN_HALF_W = 94
CROWN_BAND_TOP = 50
CROWN_BAND_BOTTOM = 76
CROWN_TIPS = ((-79, 4), (0, -4), (79, 4))           # (x from the axis, y relative to CROWN_TOP)
CROWN_VALLEY_HALF = 39.5
CROWN_OUTER_HALF = 15.0
CROWN_FLARE = 0.8                                   # < 1: thin at the tip, flaring toward the base
CROWN_STEPS = 220
BAND_H = 3.0
PEARL_R = 6.5
PEARL_LIFT = 3.0
BAND_JEWELS = ((-70, 63), (-23, 63), (23, 63), (70, 63))
BAND_JEWEL_RX = 7.5
BAND_JEWEL_RY = 6.5
CROWN_JEWEL = (0, 31)
CROWN_JEWEL_RX = 10.5
CROWN_JEWEL_RY = 13.5
JEWEL_DOME = 0.7
COLLAR_W = 2.4                      # the gold bezel round a jewel

# ---- the runtime atlas: what ui.LoadingArms mirrors ----------------------------------------------------------------------
PIECE_PAD = 2                       # transparent margin round each lit piece in the atlas, TEXELS (ui.LoadingArms.GUTTER)
ATLAS_W = 960                       # the atlas width in texels: the dim arms (TEX_W) on the left, the lit pieces packed on the right
GLOW_LEVELS = 40                    # the glow's alpha is kept in this many steps: one palette entry each
KMEANS_ROUNDS = 10                  # refinement rounds of the palette
ALPHA_WEIGHT = 2.0                  # alpha counts this much against a colour channel when palette entries are matched
CHUNK = 4096                        # colours matched to the palette at a time
PALETTE_SIZE = 256
OPAQUE_BYTE = 255
VERIFY_MEAN = 0.8                   # how far the atlas may stray from the render, in 0..255: mean
VERIFY_MAX = 56                     # and worst channel


def rgb_of(value):
    return ((value >> SHIFT_R) & BYTE, (value >> SHIFT_G) & BYTE, value & BYTE)


def stops_arrays(stops):
    pos = np.array([p for p, _ in stops], np.float32)
    cols = np.array([rgb_of(c) for _, c in stops], np.float32) / BYTE
    return pos, cols


def ramp(stops, t):
    """Colour (H, W, 3) along the stops for a shading array t in 0..1."""
    pos, cols = stops_arrays(stops)
    t = np.clip(t, 0, 1)
    return np.stack([np.interp(t, pos, cols[:, c]) for c in range(CHANNELS)], axis=-1).astype(np.float32)


def solid(value, shape):
    out = np.empty(shape + (CHANNELS,), np.float32)
    out[...] = np.array(rgb_of(value), np.float32) / BYTE
    return out


def smoothstep(lo, hi, x):
    t = np.clip((x - lo) / (hi - lo), 0, 1)
    return t * t * (SMOOTH_A - SMOOTH_B * t)


SMOOTH_A = 3.0
SMOOTH_B = 2.0


class Scene:
    """The supersampled canvas: premultiplied colour and coverage, and the pixel grid in runtime pixels."""

    def __init__(self):
        self.h, self.w = CANVAS_H * SS, CANVAS_W * SS
        axis_x = (np.arange(self.w, dtype=np.float32) + HALF) / SS
        axis_y = (np.arange(self.h, dtype=np.float32) + HALF) / SS
        self.x, self.y = np.meshgrid(axis_x, axis_y)
        self.shape = (self.h, self.w)

    def blank(self):
        return np.zeros(self.shape + (CHANNELS,), np.float32), np.zeros(self.shape, np.float32)


def coverage(sdf):
    """Antialiased coverage of the shape whose signed distance (runtime pixels, negative inside) is `sdf`."""
    return np.clip(HALF - sdf * SS, 0, 1).astype(np.float32)


def paint(layer, colour, cover):
    """Source-over of a straight `colour` (H, W, 3) with `cover` (H, W) onto the premultiplied layer."""
    rgb, alpha = layer
    rgb *= (1 - cover)[..., None]
    rgb += colour * cover[..., None]
    alpha *= (1 - cover)
    alpha += cover


def polygon_sdf(scene, points, margin=POLY_MARGIN):
    """Signed distance to a closed polygon (negative inside), exact, computed only near it; FAR elsewhere."""
    pts = np.asarray(points, np.float64)
    x0 = int(max(0, np.floor((pts[:, 0].min() - margin) * SS)))
    x1 = int(min(scene.w, np.ceil((pts[:, 0].max() + margin) * SS)))
    y0 = int(max(0, np.floor((pts[:, 1].min() - margin) * SS)))
    y1 = int(min(scene.h, np.ceil((pts[:, 1].max() + margin) * SS)))
    px, py = scene.x[y0:y1, x0:x1], scene.y[y0:y1, x0:x1]
    best = np.full(px.shape, FAR, np.float32)
    inside = np.zeros(px.shape, bool)
    count = len(pts)
    for i in range(count):
        ax, ay = pts[i]
        bx, by = pts[(i + 1) % count]
        dx, dy = bx - ax, by - ay
        length = dx * dx + dy * dy
        if length < EPS:
            continue
        t = np.clip(((px - ax) * dx + (py - ay) * dy) / length, 0, 1)
        qx, qy = px - (ax + t * dx), py - (ay + t * dy)
        np.minimum(best, qx * qx + qy * qy, out=best)
        cross = ((ay <= py) != (by <= py)) & (px < ax + (py - ay) * dx / (dy if abs(dy) > EPS else EPS))
        inside ^= cross
    dist = np.sqrt(best)
    out = np.full(scene.shape, FAR, np.float32)
    out[y0:y1, x0:x1] = np.where(inside, -dist, dist)
    return out


def circle_sdf(scene, cx, cy, rx, ry=None):
    """A circle or an axis-aligned ellipse (a first-order distance, good within a few pixels of the edge)."""
    ry = rx if ry is None else ry
    nx, ny = (scene.x - cx) / rx, (scene.y - cy) / ry
    k = np.sqrt(nx * nx + ny * ny)
    grad = np.sqrt(np.square(nx / rx) + np.square(ny / ry)) / np.maximum(k, EPS)
    return ((k - 1) / np.maximum(grad, EPS)).astype(np.float32)


def shifted(array, dx, dy):
    """out[y, x] = array[y + dy, x + dx] (runtime pixels), edges repeated."""
    sx, sy = int(round(dx * SS)), int(round(dy * SS))
    out = np.roll(array, (-sy, -sx), axis=(0, 1))
    if sy > 0:
        out[-sy:, :] = out[-sy - 1:-sy, :]
    elif sy < 0:
        out[:-sy, :] = out[-sy:-sy + 1, :]
    if sx > 0:
        out[:, -sx:] = out[:, -sx - 1:-sx]
    elif sx < 0:
        out[:, :-sx] = out[:, -sx:-sx + 1]
    return out


def normals(height):
    """The unit surface normal (nx, ny, nz) of a height map in runtime pixels."""
    gy, gx = np.gradient(height)
    gx, gy = gx * SS, gy * SS
    inv = 1 / np.sqrt(gx * gx + gy * gy + 1)
    return -gx * inv, -gy * inv, inv


def lighting(height):
    """Diffuse and specular terms of a height map under the moon's light."""
    nx, ny, nz = normals(height)
    lx, ly, lz = LIGHT
    norm = np.sqrt(lx * lx + ly * ly + lz * lz)
    lx, ly, lz = lx / norm, ly / norm, lz / norm
    diffuse = np.clip(nx * lx + ny * ly + nz * lz, 0, 1)
    hx, hy, hz = lx, ly, lz + 1
    hn = np.sqrt(hx * hx + hy * hy + hz * hz)
    spec = np.power(np.clip((nx * hx + ny * hy + nz * hz) / hn, 0, 1), SPEC_POWER)
    return diffuse, spec


def metal(stops, height, base=AMBIENT):
    diffuse, spec = lighting(height)
    return ramp(stops, base + DIFFUSE_GAIN * diffuse + SPEC_GAIN * spec)


def rim_light(scene, layer, sdf, strength, width=RIM_W):
    """The moon's pale rim just inside the upper right edge of a shape."""
    gy, gx = np.gradient(sdf)
    gx, gy = gx * SS, gy * SS
    facing = np.clip(gx * RIM_DIR[0] + gy * RIM_DIR[1], 0, 1)
    band = np.clip(1 - np.clip(-sdf, 0, None) / width, 0, 1) * (sdf < 0)
    paint(layer, solid(MOON_RIM, scene.shape), (strength * facing * band * coverage(sdf - 0.0)).astype(np.float32))


def contour(layer, scene, sdf, width=INK_W):
    paint(layer, solid(INK, scene.shape), coverage(sdf - width))


# ---- the shield -------------------------------------------------------------------------------------------------------
def shield_points():
    left, right = CX - SHIELD_HALF_W, CX + SHIELD_HALF_W
    pts = [(left, SHIELD_TOP), (right, SHIELD_TOP), (right, SHIELD_SIDE_END)]
    steps = SHIELD_CURVE_STEPS
    for i in range(1, steps + 1):
        t = i / steps
        pts.append((CX + SHIELD_HALF_W * (1 - t ** SHIELD_CURVE), SHIELD_SIDE_END + t * (SHIELD_TIP - SHIELD_SIDE_END)))
    for i in range(steps - 1, 0, -1):
        t = i / steps
        pts.append((CX - SHIELD_HALF_W * (1 - t ** SHIELD_CURVE), SHIELD_SIDE_END + t * (SHIELD_TIP - SHIELD_SIDE_END)))
    pts.append((left, SHIELD_SIDE_END))
    return pts


def draw_shield(scene, layer):
    sdf = polygon_sdf(scene, shield_points())
    contour(layer, scene, sdf)
    depth = -sdf                                       # distance inside the outer edge
    # the gold border: a rounded bar
    u = np.clip(depth / BORDER_W, 0, 1)
    border_h = BORDER_H * (1 - np.square(1 - 2 * u))
    gold = metal(GOLD_STOPS, border_h)
    paint(layer, gold, coverage(sdf))
    # the field: night blue enamel, lit from the upper right
    field_depth = depth - BORDER_W
    field_cover = coverage(-field_depth)
    sheen_t = ((scene.x - CX) * FIELD_SHEEN_AXIS[0] + (scene.y - SUN_CY) * FIELD_SHEEN_AXIS[1]) / FIELD_SHEEN_SPAN
    sheen = smoothstep(FIELD_SHEEN_LO, FIELD_SHEEN_HI, sheen_t)
    low = np.clip((scene.y - SHIELD_SIDE_END) / (SHIELD_TIP - SHIELD_SIDE_END), 0, 1)
    tone = FIELD_BASE + FIELD_SHEEN_GAIN * sheen - FIELD_DEPTH_GAIN * low
    # the border shades the field next to it, on the side away from the light
    shadow_depth = shifted(field_depth, *FIELD_SHADOW_SHIFT)
    shade = np.clip(1 - shadow_depth / FIELD_SHADOW_REACH, 0, 1)
    tone = tone - FIELD_SHADOW_GAIN * shade * shade
    # an engraved fillet: a ridge of height that catches the light on its upper right side
    ridge = FILLET_H * np.clip(1 - np.abs(field_depth - FILLET_AT) / FILLET_W, 0, 1)
    diffuse, _ = lighting(ridge)
    norm = np.sqrt(sum(c * c for c in LIGHT))
    tone = tone + (diffuse - LIGHT_Z / norm) * FILLET_TONE
    field = ramp(BLUE_STOPS, tone)
    paint(layer, field, field_cover * coverage(sdf))
    # the thin dark line where the border meets the field
    line = coverage(np.abs(field_depth + BORDER_LINE_W / 2) - BORDER_LINE_W / 2)
    paint(layer, solid(BORDER_LINE, scene.shape), line * coverage(sdf))
    rim_light(scene, layer, sdf, RIM_GAIN_SHIELD)
    return field_depth


FILLET_TONE = 1.6
RIM_GAIN_SHIELD = 0.55


def sun_disc(scene, lit):
    """The disc as (colour, sdf): the lit gold sphere, or the put-out one (D95)."""
    sdf = circle_sdf(scene, SUN_CX, SUN_CY, SUN_R)
    r = np.sqrt(np.square(scene.x - SUN_CX) + np.square(scene.y - SUN_CY)) / SUN_R
    dome = SUN_R * SUN_DOME * np.sqrt(np.clip(1 - np.square(r), 0, 1))
    ring = np.clip(1 - np.abs(r - SUN_RING_AT) * SUN_R / SUN_RING_W, 0, 1)
    height = dome - ring * RING_DEPTH
    diffuse, spec = lighting(height)
    if lit:
        warm = 1 - np.clip(r, 0, 1) * DISC_RIM_DARK
        tone = (AMBIENT + DIFFUSE_GAIN * diffuse) * warm + SPEC_GAIN * spec
        colour = ramp(GOLD_STOPS, tone)
    else:
        tone = DIM_BASE + DIM_GAIN * diffuse + DIM_SPEC * spec
        colour = ramp(ASH_STOPS, tone)
    return colour, sdf, r


RING_DEPTH = 2.2
DISC_RIM_DARK = 0.16
DIM_BASE = 0.0
DIM_GAIN = 0.62
DIM_SPEC = 0.5


def draw_dim_sun(scene, layer):
    colour, sdf, _ = sun_disc(scene, False)
    contour(layer, scene, sdf, INK_W * SUN_CONTOUR)
    paint(layer, colour, coverage(sdf))
    rim_light(scene, layer, sdf, RIM_GAIN_SUN, SUN_RIM_W)


SUN_CONTOUR = 0.9
RIM_GAIN_SUN = 0.6
SUN_RIM_W = 2.0


def ray_polygon(angle_deg):
    """The blade of one ray as a polygon in picture pixels, and its axis unit vector."""
    cardinal = angle_deg % RIGHT_ANGLE == 0
    length, half = (RAY_LONG, RAY_WIDE) if cardinal else (RAY_SHORT, RAY_NARROW)
    theta = np.radians(angle_deg)
    ux, uy = np.sin(theta), -np.cos(theta)             # clockwise from the top
    vx, vy = -uy, ux
    a0 = SUN_R + RAY_GAP
    a1 = a0 + length
    mid = a0 + length * RAY_WIDEST_AT
    foot = half * RAY_FOOT
    pts = [(a0, -foot), (mid, -half), (a1, 0), (mid, half), (a0, foot)]
    poly = [(SUN_CX + a * ux + b * vx, SUN_CY + a * uy + b * vy) for a, b in pts]
    return poly, (ux, uy), (vx, vy), (a0, a1, mid, half, foot)


RIGHT_ANGLE = 90


def draw_ray(scene, layer, angle_deg):
    poly, (ux, uy), (vx, vy), (a0, a1, mid, half, foot) = ray_polygon(angle_deg)
    sdf = polygon_sdf(scene, poly)
    a = (scene.x - SUN_CX) * ux + (scene.y - SUN_CY) * uy
    b = (scene.x - SUN_CX) * vx + (scene.y - SUN_CY) * vy
    # facets: a ridge along the axis, as high as the blade is wide
    width = np.where(a < mid, foot + (half - foot) * (a - a0) / (mid - a0), half * (a1 - a) / (a1 - mid))
    height = RAY_RIDGE * np.clip(width - np.abs(b), 0, None) / half
    diffuse, spec = lighting(height)
    colour = ramp(GOLD_STOPS, AMBIENT + RAY_TONE_BASE + DIFFUSE_GAIN * diffuse + SPEC_GAIN * spec)
    contour(layer, scene, sdf, INK_W * SUN_CONTOUR)
    paint(layer, colour, coverage(sdf))
    rim_light(scene, layer, sdf, RIM_GAIN_SUN, RAY_RIM_W)


RAY_TONE_BASE = 0.0
RAY_RIM_W = 1.4


def draw_lit_disc(scene, layer):
    colour, sdf, r = sun_disc(scene, True)
    contour(layer, scene, sdf, INK_W * SUN_CONTOUR)
    paint(layer, colour, coverage(sdf))
    glint = circle_sdf(scene, SUN_CX + SUN_GLINT_AT[0] * SUN_R, SUN_CY + SUN_GLINT_AT[1] * SUN_R, SUN_GLINT_R * SUN_R,
                       SUN_GLINT_R * SUN_R * GLINT_FLAT)
    paint(layer, solid(GLINT_COLOUR, scene.shape), coverage(glint) * GLINT_GAIN * (sdf < 0))
    rim_light(scene, layer, sdf, RIM_GAIN_SUN, SUN_RIM_W)


GLINT_FLAT = 0.7
GLINT_GAIN = 0.85


GLOW_EDGE = 6.0                     # the glow fades to nothing over this many pixels inside the border


def draw_glow(scene, layer, field_depth):
    """The lit sun's warm light on the field: soft, strongest at the disc, never past the border."""
    r = np.sqrt(np.square(scene.x - SUN_CX) + np.square(scene.y - SUN_CY))
    fall = np.clip(1 - (r - SUN_R) / GLOW_REACH, 0, 1)
    gain = GLOW_GAIN * np.power(fall, GLOW_FALL) * smoothstep(0, GLOW_EDGE, field_depth)
    paint(layer, solid(MOON_GLOW, scene.shape), gain.astype(np.float32))


# ---- the crown --------------------------------------------------------------------------------------------------------
def crown_top_y(x):
    """The crown's upper edge (relative to CROWN_TOP) at x from the axis: three flared spires and the valleys between."""
    y = np.full_like(x, CROWN_BAND_TOP, dtype=np.float64)
    for index, (tx, ty) in enumerate(CROWN_TIPS):
        dx = x - tx
        if index == 0:
            span = np.where(dx < 0, CROWN_OUTER_HALF, CROWN_VALLEY_HALF)
        elif index == len(CROWN_TIPS) - 1:
            span = np.where(dx > 0, CROWN_OUTER_HALF, CROWN_VALLEY_HALF)
        else:
            span = CROWN_VALLEY_HALF
        s = np.clip(np.abs(dx) / span, 0, 1)
        y = np.minimum(y, ty + (CROWN_BAND_TOP - ty) * np.power(s, CROWN_FLARE))
    return y


def crown_points():
    xs = np.linspace(-CROWN_HALF_W, CROWN_HALF_W, CROWN_STEPS)
    ys = crown_top_y(xs)
    top = [(CX + x, CROWN_TOP + y) for x, y in zip(xs, ys)]
    return top + [(CX + CROWN_HALF_W, CROWN_TOP + CROWN_BAND_BOTTOM), (CX - CROWN_HALF_W, CROWN_TOP + CROWN_BAND_BOTTOM)]


COLLAR_H = 1.4                      # the gold bezel's height (relief)


def jewel(scene, layer, cx, cy, rx, ry):
    sdf = circle_sdf(scene, cx, cy, rx + COLLAR_W, ry + COLLAR_W)
    contour(layer, scene, sdf, INK_W * JEWEL_CONTOUR)
    dome_sdf = circle_sdf(scene, cx, cy, rx, ry)
    nx, ny = (scene.x - cx) / rx, (scene.y - cy) / ry
    r2 = np.clip(np.square(nx) + np.square(ny), 0, 1)
    height = rx * JEWEL_DOME * np.sqrt(1 - r2)
    diffuse, spec = lighting(height)
    collar_height = COLLAR_H * np.clip(1 - np.abs(np.sqrt(np.square(nx) + np.square(ny)) - 1 - COLLAR_W / (2 * rx)) * rx
                                       / (COLLAR_W / 2), 0, 1)
    paint(layer, metal(GOLD_STOPS, collar_height), coverage(sdf))
    paint(layer, ramp(RED_STOPS, AMBIENT + DIFFUSE_GAIN * diffuse + SPEC_GAIN * spec), coverage(dome_sdf))
    paint(layer, solid(JEWEL_SPARK, scene.shape), coverage(circle_sdf(scene, cx + JEWEL_SPARK_AT[0] * rx,
          cy + JEWEL_SPARK_AT[1] * ry, JEWEL_SPARK_R)) * JEWEL_SPARK_GAIN * (dome_sdf < 0))


JEWEL_CONTOUR = 0.8
JEWEL_SPARK = 0xffe8dc
JEWEL_SPARK_AT = (0.34, -0.38)
JEWEL_SPARK_R = 1.5
JEWEL_SPARK_GAIN = 0.9


def pearl(scene, layer, cx, cy):
    sdf = circle_sdf(scene, cx, cy, PEARL_R)
    contour(layer, scene, sdf, INK_W * JEWEL_CONTOUR)
    r = np.sqrt(np.square(scene.x - cx) + np.square(scene.y - cy)) / PEARL_R
    height = PEARL_R * JEWEL_DOME * np.sqrt(np.clip(1 - np.square(r), 0, 1))
    paint(layer, metal(GOLD_STOPS, height), coverage(sdf))
    paint(layer, solid(JEWEL_SPARK, scene.shape), coverage(circle_sdf(scene, cx + PEARL_R * JEWEL_SPARK_AT[0],
          cy + PEARL_R * JEWEL_SPARK_AT[1], JEWEL_SPARK_R)) * JEWEL_SPARK_GAIN)


def draw_crown(scene, layer):
    sdf = polygon_sdf(scene, crown_points())
    contour(layer, scene, sdf)
    # the body: one metal, a horizontal bar for the band and a vertical swell across each spire
    band_u = np.clip((scene.y - (CROWN_TOP + CROWN_BAND_TOP)) / (CROWN_BAND_BOTTOM - CROWN_BAND_TOP), 0, 1)
    height = BAND_H * (1 - np.square(1 - 2 * band_u))
    spire = np.zeros(scene.shape, np.float32)
    for tx, ty in CROWN_TIPS:
        rise = np.clip((scene.y - (CROWN_TOP + ty)) / (CROWN_BAND_TOP - ty), 0, 1)
        width = np.power(rise, 1 / CROWN_FLARE) * CROWN_VALLEY_HALF
        spire = np.maximum(spire, SPIRE_H * np.clip(width - np.abs(scene.x - (CX + tx)), 0, None) / CROWN_VALLEY_HALF)
    depth = np.clip(-sdf, 0, None)
    inset = INSET_H * np.clip(1 - np.abs(depth - INSET_AT) / INSET_W, 0, 1)
    spire = spire + inset
    height = height + inset
    height = np.where(scene.y < CROWN_TOP + CROWN_BAND_TOP, spire, height)
    paint(layer, metal(GOLD_STOPS, height), coverage(sdf))
    seam = coverage(np.abs(scene.y - (CROWN_TOP + CROWN_BAND_TOP)) - SEAM_W / 2)
    paint(layer, solid(BORDER_LINE, scene.shape), seam * coverage(sdf) * SEAM_GAIN)
    # the moon's rim goes on the bare crown first: laid over the pearls it would draw a pale hairline across the dark joint
    # between a pearl and its spire (seen at 2x)
    rim_light(scene, layer, sdf, RIM_GAIN_SHIELD)
    for tx, ty in CROWN_TIPS:
        pearl(scene, layer, CX + tx, CROWN_TOP + ty - PEARL_LIFT)
    jx, jy = CROWN_JEWEL
    jewel(scene, layer, CX + jx, CROWN_TOP + jy, CROWN_JEWEL_RX, CROWN_JEWEL_RY)
    for jx, jy in BAND_JEWELS:
        jewel(scene, layer, CX + jx, CROWN_TOP + jy, BAND_JEWEL_RX, BAND_JEWEL_RY)


SPIRE_H = 22.0
INSET_AT = 3.6
INSET_W = 1.3
INSET_H = 1.2
SPIRE_HALF = 20.0
SEAM_W = 1.2
SEAM_GAIN = 0.8


# ---- composition ------------------------------------------------------------------------------------------------------
def render_layers(scene):
    """The dim arms (the base) and the separate lit pieces, each a premultiplied (rgb, alpha) layer."""
    base = scene.blank()
    field_depth = draw_shield(scene, base)
    draw_dim_sun(scene, base)
    draw_crown(scene, base)
    rays = []
    for angle in RAY_ANGLES:
        layer = scene.blank()
        draw_ray(scene, layer, angle)
        rays.append(layer)
    disc = scene.blank()
    draw_lit_disc(scene, disc)
    glow = scene.blank()
    draw_glow(scene, glow, field_depth)
    return {'base': base, 'rays': rays, 'disc': disc, 'glow': glow}


def over(dst, src):
    rgb, alpha = dst
    srgb, salpha = src
    rgb *= (1 - salpha)[..., None]
    rgb += srgb
    alpha *= (1 - salpha)
    alpha += salpha


def compose_lit(layers):
    lit = tuple(a.copy() for a in layers['base'])
    over(lit, layers['glow'])
    for ray in layers['rays']:
        over(lit, ray)
    over(lit, layers['disc'])
    return lit


def to_image(layer):
    rgb, alpha = layer
    straight = np.where(alpha[..., None] > EPS, rgb / np.maximum(alpha[..., None], EPS), 0)
    out = np.concatenate([straight, alpha[..., None]], axis=-1)
    return Image.fromarray(np.clip(np.rint(out * BYTE), 0, BYTE).astype(np.uint8), 'RGBA')


def downsample(layer):
    """Premultiplied box reduction by REDUCE (SS / EXPORT), then back to a straight RGBA image in atlas texels (TEX_W x TEX_H)."""
    rgb, alpha = layer
    h, w = alpha.shape
    small_rgb = rgb.reshape(h // REDUCE, REDUCE, w // REDUCE, REDUCE, CHANNELS).mean(axis=BLOCK_AXES)
    small_a = alpha.reshape(h // REDUCE, REDUCE, w // REDUCE, REDUCE).mean(axis=BLOCK_AXES)
    return to_image((small_rgb, small_a))


def piece_of(image):
    """The tight box (x0, y0, x1, y1) of the visible pixels of an RGBA image."""
    box = image.getchannel('A').getbbox()
    if box is None:
        raise ValueError('an empty lit piece')
    return box


def glow_piece(layers):
    """The sun's glow as one warm colour with a stepped alpha: a soft overlay that costs GLOW_LEVELS palette entries."""
    image = downsample(layers['glow'])
    rgba = np.asarray(image).copy()
    alpha = np.rint(rgba[..., -1] / OPAQUE_BYTE * GLOW_LEVELS) / GLOW_LEVELS
    rgba[..., -1] = np.rint(alpha * OPAQUE_BYTE)
    rgba[alpha == 0] = 0
    return Image.fromarray(rgba, 'RGBA')


def shelf_pack(boxes, width, pad):
    """Place boxes (w, h) left to right in rows no wider than `width`, each with `pad` clear texels on every side (the right
    edge of a row too: a box never touches the atlas edge); returns each box's (x, y) and the height used."""
    places = []
    x = y = row = 0
    for w, h in boxes:
        if x + pad + w + pad > width:
            x, y, row = 0, y + row, 0
        places.append((x + pad, y + pad))
        x += w + pad
        row = max(row, h + pad)
    return places, y + row + pad


def box_size(box):
    x0, y0, x1, y1 = box
    return x1 - x0, y1 - y0


def build_atlas(layers):
    """The atlas image and the piece table: (name, src box in the atlas, destination in the arms picture), all in texels."""
    base = downsample(layers['base'])
    pieces = [('glow', glow_piece(layers)), ('disc', downsample(layers['disc']))]
    pieces += [(f'ray{index}', downsample(layer)) for index, layer in enumerate(layers['rays'])]
    boxes = [piece_of(image) for _, image in pieces]
    sizes = [box_size(b) for b in boxes]
    places, used = shelf_pack(sizes, ATLAS_W - TEX_W, PIECE_PAD)
    atlas = Image.new('RGBA', (ATLAS_W, max(TEX_H, used)), (0, 0, 0, 0))
    atlas.paste(base, (0, 0))
    table = []
    for (name, image), box, size, place in zip(pieces, boxes, sizes, places):
        src = (TEX_W + place[0], place[1])
        atlas.paste(image.crop(box), src)
        table.append((name, src + size, (box[0], box[1])))
    return atlas, table


def kmeans_palette(colours, counts, size):
    """`size` RGBA centres for weighted colours (N, 4): a median-cut start, then Lloyd rounds."""
    boxes = [np.arange(len(colours))]
    while len(boxes) < size:
        spans = [(colours[i].max(axis=0) - colours[i].min(axis=0)) * np.array([1, 1, 1, ALPHA_WEIGHT]) for i in boxes]
        weights = [spans[n].max() * counts[boxes[n]].sum() if len(boxes[n]) > 1 else -1 for n in range(len(boxes))]
        pick = int(np.argmax(weights))
        if weights[pick] < 0:
            break
        idx = boxes.pop(pick)
        axis = int(np.argmax(spans[pick]))
        order = idx[np.argsort(colours[idx, axis], kind='stable')]
        cum = np.cumsum(counts[order])
        cut = int(np.searchsorted(cum, cum[-1] / 2)) + 1
        cut = min(max(cut, 1), len(order) - 1)
        boxes += [order[:cut], order[cut:]]
    centres = np.array([np.average(colours[i], axis=0, weights=counts[i]) for i in boxes])
    scale = np.array([1, 1, 1, ALPHA_WEIGHT], np.float64)
    for _ in range(KMEANS_ROUNDS):
        owner = nearest(colours, centres, scale)
        for n in range(len(centres)):
            members = owner == n
            if members.any():
                centres[n] = np.average(colours[members], axis=0, weights=counts[members])
    return centres


def nearest(colours, centres, scale):
    out = np.empty(len(colours), np.int32)
    weighted = centres * scale
    for start in range(0, len(colours), CHUNK):
        part = colours[start:start + CHUNK] * scale
        dist = np.square(part[:, None, :] - weighted[None, :, :]).sum(axis=-1)
        out[start:start + CHUNK] = dist.argmin(axis=1)
    return out


def quantize(atlas, glow_box):
    """An indexed copy, no dithering (the portraits' rule): entry 0 is clear, the next GLOW_LEVELS are the glow's alpha steps,
    the rest is a palette fitted to everything else, so the smooth gradients of the field and the gold keep their steps."""
    pixels = np.asarray(atlas).astype(np.float64)
    h, w, _ = pixels.shape
    flat = pixels.reshape(-1, pixels.shape[-1])
    gx0, gy0, gx1, gy1 = glow_box
    in_glow = np.zeros((h, w), bool)
    in_glow[gy0:gy1, gx0:gx1] = True
    in_glow = in_glow.reshape(-1) & (flat[:, -1] > 0)
    clear = flat[:, -1] == 0
    others = ~clear & ~in_glow
    glow_colour = flat[in_glow][:, :CHANNELS].mean(axis=0)
    reserved = [np.zeros(CHANNELS + 1)]
    reserved += [np.append(glow_colour, level * OPAQUE_BYTE / GLOW_LEVELS) for level in range(1, GLOW_LEVELS + 1)]
    unique, inverse, counts = np.unique(flat[others], axis=0, return_inverse=True, return_counts=True)
    fitted = kmeans_palette(unique, counts.astype(np.float64), PALETTE_SIZE - len(reserved))
    palette = np.vstack(reserved + [fitted])
    index = np.zeros(len(flat), np.uint8)
    index[others] = (nearest(unique, fitted, np.array([1, 1, 1, ALPHA_WEIGHT])) + len(reserved))[inverse.reshape(-1)]
    glow_alpha = np.rint(flat[in_glow][:, -1] / OPAQUE_BYTE * GLOW_LEVELS).astype(np.int32)
    index[in_glow] = glow_alpha
    image = Image.frombytes('P', (w, h), index.reshape(h, w).tobytes())
    rgb = np.clip(np.rint(palette[:, :CHANNELS]), 0, OPAQUE_BYTE).astype(np.uint8)
    image.putpalette(rgb.reshape(-1).tolist())
    image.info['transparency'] = bytes(np.clip(np.rint(palette[:, -1]), 0, OPAQUE_BYTE).astype(np.uint8).tolist())
    return image


def reconstruct(atlas, table, state):
    """The arms as the game draws them with every piece fully lit (state 1) or none (state 0), in texels."""
    arms = atlas.crop((0, 0, TEX_W, TEX_H)).convert('RGBA')
    if state:
        for _, (sx, sy, w, h), (dx, dy) in table:
            arms.alpha_composite(atlas.crop((sx, sy, sx + w, sy + h)), (dx, dy))
    return arms


def java_table(table):
    """The piece table as the rows `ui.LoadingArms.PIECES` holds, in texels: srcX, srcY, w, h, dstX, dstY."""
    rows = [f'        {{{sx}, {sy}, {w}, {h}, {dx}, {dy}}},  // {name}' for name, (sx, sy, w, h), (dx, dy) in table]
    return '\n'.join(rows)


def main(argv):
    """Render, check the atlas against the render, write the master and the runtime atlas.

    With a directory argument the pictures go there for inspection and the repository is left alone."""
    preview = Path(argv[1]) if len(argv) > 1 else None
    scene = Scene()
    layers = render_layers(scene)
    lit = compose_lit(layers)
    atlas, table = build_atlas(layers)
    _, (glow_x, glow_y, glow_w, glow_h), _ = table[0]
    indexed = quantize(atlas, (glow_x, glow_y, glow_x + glow_w, glow_y + glow_h))
    decoded = indexed.convert('RGBA')
    expect = downsample(lit)
    got = reconstruct(decoded, table, 1)
    diff = np.abs(np.asarray(got, np.int16) - np.asarray(expect, np.int16))
    print(f'atlas {atlas.size}, palette {PALETTE_SIZE}, lit vs render: mean {diff.mean():.3f}, max {diff.max()}')
    if diff.mean() > VERIFY_MEAN or diff.max() > VERIFY_MAX:
        raise ValueError('the quantized atlas strays from the render')
    print('PIECES (ui.LoadingArms):\n' + java_table(table))
    if preview:
        preview.mkdir(parents=True, exist_ok=True)
        atlas.save(preview / 'atlas.png')
        decoded.save(preview / 'atlas_q.png')
        expect.save(preview / 'lit.png')
        got.save(preview / 'lit_q.png')
        downsample(layers['base']).save(preview / 'base.png')
        reconstruct(decoded, table, 0).save(preview / 'base_q.png')
        target, master = preview / 'atlas_idx.png', preview / 'master.png'
    else:
        target, master = TARGET, MASTER
        target.parent.mkdir(parents=True, exist_ok=True)
        master.parent.mkdir(parents=True, exist_ok=True)
    indexed.save(target, optimize=True, transparency=indexed.info['transparency'])
    to_image(lit).save(master, optimize=True)
    print(f'{target}: {target.stat().st_size} bytes; {master}: {master.stat().st_size} bytes')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv))
