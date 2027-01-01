package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Affine2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.Sway;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.Locale;

/**
 * Cosmetic scenery (#239 step 4): a hand-placed sprite, some of which answer an actor walking through them. No collision, not saved, never read by gameplay; {@code Level} draws it behind everything but the
 * background. Tiled type {@code Decor}, properties {@code kind} (see {@link #KINDS}) and optional boolean {@code mirror}.
 * <p>
 * Five kinds brush: the bush (D64) and the four flower kinds (#833, #840, D202): the clump {@code flowers} and the single
 * {@code flower-one}, {@code flower-tall} and {@code flower-two}, harmless bright decoys that are rare on purpose. The flowers
 * never glow or pulse at rest; only a passer moves them, and each kind has its own body insets.
 * <p>
 * #1055 (D291): the bush never rotates, it plays its drawn brush frames, slowly; a flower's rest frame sways by the {@link Sway} it shares with the
 * monsters' bodies. {@code flower-one} and {@code flower-tall} stand on one stem and turn about its foot. The clump and {@code flower-two} have
 * roots as wide as they are: turned, these would dig into the floor on one side and hang over it on the other, so they lean instead (a shear:
 * the floor line stays where it is, the tops go as far as the turn would take them) and take {@link #WIDE_SWAY} of the swing.
 * <p>
 * The Swamp (#781, D344): {@code ledum} is its bush and brushes as the bush does; {@code cattail} and {@code cotton-grass} lean like the clump, and the
 * cattail lets a little down go ({@link #takeDown}). The lily pads and the duckweed <b>float</b>: no passer moves them, only a wave of the black water
 * they lie on ({@link #rock}); a pad tilts about its middle, the duckweed is carried aside and back.
 * <p>
 * A {@code still} kind (#299) has one frame, ignores {@link #notice} and {@link #update}, and so never moves.
 * <p>
 * Frame 0 is the rest pose; the bush's frames 1.. play at {@link #FPS} and it returns to frame 0. It restarts only when
 * finished, so it cannot flicker. Timing depends only on the passers' positions and {@code dt}.
 * <p>
 * Y grows downward: {@code position.y + size.y} is the floor line. The sprite is drawn at its native size, centred on the
 * rectangle and standing on its bottom edge. A {@code hangs} kind (a crown, #421, #635) is placed by its top edge instead (the
 * room's top or under a solid, tools/check_tiled_links.py); its rectangle is its sprite's size, so it is drawn the same way.
 */
public final class Decor extends Entity {
    /** Frames per strip: idle, brush1, brush2, settle (tools/sprite_layouts.py DECOR_SHEETS). */
    public static final int FRAMES = 4;
    /** The brush holds each of its three drawn frames for 0.25 s, 0.75 s in all (author, 2026-12-15, D291). */
    public static final float FPS = 4f;
    /** The share of the swing a flower with wide roots takes (the clump, {@code flower-two}): its first peak is about 15 degrees. */
    public static final float WIDE_SWAY = .6f;
    /**
     * The visible body of the bush inside its 32x24 frame (opaque pixels of every frame: x 3..30, y 6..24, measured on
     * {@code decor-bush.png}). The brush starts only when the hero's body box overlaps this body, not the whole rectangle.
     * The flower kinds have their own insets ({@link #FLOWERS_INSET_LEFT} and the like); a kind's body is its own.
     */
    public static final float BODY_INSET_LEFT = 3f, BODY_INSET_RIGHT = 2f, BODY_INSET_TOP = 6f;
    /**
     * The visible body of the flowers inside their 24x16 frame (#833): the opaque pixels of the four frames together cover
     * x 0..24 and y 0..16 (measured on {@code decor-flowers.png}: the clump's heads and stems lean over the whole frame), so
     * every inset is 0 and the brush starts when the hero's body box overlaps the frame itself.
     */
    public static final float FLOWERS_INSET_LEFT = 0f, FLOWERS_INSET_RIGHT = 0f, FLOWERS_INSET_TOP = 0f;
    /**
     * The visible bodies of the three single-flower kinds (#840), the opaque pixels of the four frames together, measured on
     * {@code decor-flower-one.png} (12x16: x 1..12, y 1..16), {@code decor-flower-tall.png} (12x24: x 1..12, y 1..24) and
     * {@code decor-flower-two.png} (16x16: x 0..16, y 1..16). The bottom is the floor, so there is no bottom inset.
     */
    public static final float FLOWER_ONE_INSET_LEFT = 1f, FLOWER_ONE_INSET_RIGHT = 0f, FLOWER_ONE_INSET_TOP = 1f;
    public static final float FLOWER_TALL_INSET_LEFT = 1f, FLOWER_TALL_INSET_RIGHT = 0f, FLOWER_TALL_INSET_TOP = 1f;
    public static final float FLOWER_TWO_INSET_LEFT = 0f, FLOWER_TWO_INSET_RIGHT = 0f, FLOWER_TWO_INSET_TOP = 1f;
    /** The visible bodies of the Swamp's two leaning plants, measured on their sheets: the cattail's 32x44 (x 1..31), the cotton grass's 28x26 (x 2..27). */
    public static final float CATTAIL_INSET_LEFT = 1f, CATTAIL_INSET_RIGHT = 1f, COTTON_INSET_LEFT = 2f, COTTON_INSET_RIGHT = 1f;
    /** The share of the swing a wave gives what floats: the first peak of a full wave tilts a pad by about 14 degrees, 2 px at the edge of the large one. */
    private static final float FLOAT_SWAY = .55f;
    /** The drawing lies this deep (px) under the water's top edge, where the surface is painted. */
    private static final float FLOAT_SINK = 2f;
    /** The duckweed goes this far aside for a degree of its swing. */
    private static final float ADRIFT_PX_PER_DEGREE = .25f;
    /** How fast a wave runs over the water, px/s: the nearer leaf rocks first. */
    public static final float WAVE_SPEED = 90f;
    /** Horizontal hero speed (px/s) below which the hero counts as standing. */
    public static final float MIN_SPEED = 1f;
    /**
     * One kind: its sheet, its frame count, whether it {@code brushes} (plays its brush-past frames when the hero walks
     * through it, D64) and whether it is {@code still}. A still kind (#299, the pale look-alike mushroom) has one frame and
     * never reacts to the hero, so motion stays the cue that an active mushroom is alive. A kind that neither brushes nor is
     * still (the trunk, #349) is plain scenery: one frame, no reaction, and none of the look-alike's placement rules. A kind
     * that {@code hangs} (a crown, #421, #635) is attached by its top edge, not its bottom; read only by tools/check_tiled_links.py.
     * {@code sway} is the share of the {@link Sway} a brushing kind takes, 0 for one that plays its frames instead (the bush); one that
     * {@code leans} is sheared, not turned. A kind drawn {@code behindTiles} (the trunk, D122) is drawn before the play tiles, so a tree passes behind a ledge.
     * A kind that {@code floats} lies on black water: its {@code sway} answers waves, not passers, and with {@code leans} it is carried aside instead of tilted.
     */
    private record Kind(SpriteSheets.Sheet sheet, int frames, boolean brushes, boolean still, boolean hangs, boolean behindTiles,
                        float insetLeft, float insetRight, float insetTop, float sway, boolean leans, boolean floats) {
        /** A kind that does not brush needs no body: its insets are never read. */
        Kind(SpriteSheets.Sheet sheet, int frames, boolean brushes, boolean still, boolean hangs, boolean behindTiles) {
            this(sheet, frames, brushes, still, hangs, behindTiles, 0f, 0f, 0f, 0f, false);
        }

        /** A kind that stands on the ground or hangs. */
        Kind(SpriteSheets.Sheet sheet, int frames, boolean brushes, boolean still, boolean hangs, boolean behindTiles,
             float insetLeft, float insetRight, float insetTop, float sway, boolean leans) {
            this(sheet, frames, brushes, still, hangs, behindTiles, insetLeft, insetRight, insetTop, sway, leans, false);
        }
    }

    private static final String CATTAIL = "cattail";

    /**
     * One entry per kind: a new kind is one sheet and one table entry. The names and the {@code still} and {@code hangs} flags
     * are read by tools/check_tiled_links.py, which keeps still kinds away from active mushrooms, hint zones and pickups, and
     * stands every kind on a solid except a hanging one, which it hangs from the room's top or a solid's underside.
     */
    private static final java.util.Map<String, Kind> KINDS = java.util.Map.ofEntries(
        java.util.Map.entry("bush", new Kind(SpriteSheets.DECOR_BUSH, FRAMES, true, false, false, false,
            BODY_INSET_LEFT, BODY_INSET_RIGHT, BODY_INSET_TOP, 0f, false)),
        // #833 (D202): the harmless flower decoy, bright and rare. D291: a passer sways it. It is not still, but never glows or
        // pulses at rest. Its body is its whole 24x16 frame.
        java.util.Map.entry("flowers", new Kind(SpriteSheets.DECOR_FLOWERS, 1, true, false, false, false,
            FLOWERS_INSET_LEFT, FLOWERS_INSET_RIGHT, FLOWERS_INSET_TOP, WIDE_SWAY, true)),
        // #840 (D202 update): three single-flower kinds beside the clump, the same rules (brush, never still, stand on the floor).
        java.util.Map.entry("flower-one", new Kind(SpriteSheets.DECOR_FLOWER_ONE, 1, true, false, false, false,
            FLOWER_ONE_INSET_LEFT, FLOWER_ONE_INSET_RIGHT, FLOWER_ONE_INSET_TOP, 1f, false)),
        java.util.Map.entry("flower-tall", new Kind(SpriteSheets.DECOR_FLOWER_TALL, 1, true, false, false, false,
            FLOWER_TALL_INSET_LEFT, FLOWER_TALL_INSET_RIGHT, FLOWER_TALL_INSET_TOP, 1f, false)),
        java.util.Map.entry("flower-two", new Kind(SpriteSheets.DECOR_FLOWER_TWO, 1, true, false, false, false,
            FLOWER_TWO_INSET_LEFT, FLOWER_TWO_INSET_RIGHT, FLOWER_TWO_INSET_TOP, WIDE_SWAY, true)),
        // #781 (D344): the Swamp's plants, quiet decor all four; the bush of the bog, two clumps that lean, and what floats.
        java.util.Map.entry("ledum", new Kind(SpriteSheets.DECOR_LEDUM, FRAMES, true, false, false, false,
            BODY_INSET_LEFT, BODY_INSET_RIGHT, BODY_INSET_TOP, 0f, false)),
        java.util.Map.entry("cattail", new Kind(SpriteSheets.DECOR_CATTAIL, 1, true, false, false, false,
            CATTAIL_INSET_LEFT, CATTAIL_INSET_RIGHT, 0f, 1f, true)),
        java.util.Map.entry("cotton-grass", new Kind(SpriteSheets.DECOR_COTTON_GRASS, 1, true, false, false, false,
            COTTON_INSET_LEFT, COTTON_INSET_RIGHT, 0f, WIDE_SWAY, true)),
        java.util.Map.entry("lily-pad", new Kind(SpriteSheets.DECOR_LILY_PAD, 1, false, false, false, false, 0f, 0f, 0f, FLOAT_SWAY, false, true)),
        java.util.Map.entry("lily-pad-small", new Kind(SpriteSheets.DECOR_LILY_PAD_SMALL, 1, false, false, false, false, 0f, 0f, 0f, FLOAT_SWAY, false, true)),
        java.util.Map.entry("duckweed", new Kind(SpriteSheets.DECOR_DUCKWEED, 1, false, false, false, false, 0f, 0f, 0f, FLOAT_SWAY, true, true)),
        java.util.Map.entry("lookalike", new Kind(SpriteSheets.DECOR_LOOKALIKE, 1, false, true, false, false)),
        // #349 (D80): the trunk behind tree branches. No brush, and not `still`, which means a look-alike mushroom. D122: every
        // branch grows from one, and it is drawn behind the play tiles (a ledge in front of it hides it).
        java.util.Map.entry("trunk", new Kind(SpriteSheets.DECOR_TRUNK, 1, false, false, false, true)),
        // D122: a dead tree snapped off 200 px up, where a full trunk would cross the moon; drawn like the trunk.
        java.util.Map.entry("snag", new Kind(SpriteSheets.DECOR_SNAG, 1, false, false, false, true)),
        // D350: a post of the old footbridge; the planks fall, it stays.
        java.util.Map.entry("bridge-post", new Kind(SpriteSheets.DECOR_BRIDGE_POST, 1, false, false, false, false)),
        // D348: the Swamp's dead tree, which the rotten boughs grow from; a trunk kind like the snag.
        java.util.Map.entry("bog-snag", new Kind(SpriteSheets.DECOR_BOG_SNAG, 1, false, false, false, true)),
        // #635: the second trunk, a hollow and a burl on the same bark; a trunk kind like the trunk.
        java.util.Map.entry("trunk-knot", new Kind(SpriteSheets.DECOR_TRUNK_KNOT, 1, false, false, false, true)),
        // #635 (D162): the leaf crowns over a trunk, hung from the room's top and centred on the trunk (they replace the 96x40
        // crown of #421): weeping, broad and round, each also drawn mirrored.
        java.util.Map.entry("crown-droop", new Kind(SpriteSheets.DECOR_CROWN_DROOP, 1, false, false, true, false)),
        java.util.Map.entry("crown-broad", new Kind(SpriteSheets.DECOR_CROWN_BROAD, 1, false, false, true, false)),
        java.util.Map.entry("crown-round", new Kind(SpriteSheets.DECOR_CROWN_ROUND, 1, false, false, true, false)),
        // The same three in the fine-clump style (D162, author 2026-11-28: both styles stay, some trees take each).
        java.util.Map.entry("crown-droop-fine", new Kind(SpriteSheets.DECOR_CROWN_DROOP_FINE, 1, false, false, true, false)),
        java.util.Map.entry("crown-broad-fine", new Kind(SpriteSheets.DECOR_CROWN_BROAD_FINE, 1, false, false, true, false)),
        java.util.Map.entry("crown-round-fine", new Kind(SpriteSheets.DECOR_CROWN_ROUND_FINE, 1, false, false, true, false)));

    public static java.util.Set<String> kindNames() { return KINDS.keySet(); }

    /** Whether a kind never animates and never reacts ({@code lookalike}); an unknown kind is not still. */
    public static boolean isStillKind(String kind) {
        Kind k = KINDS.get(kind.toLowerCase(Locale.ROOT));
        return k != null && k.still();
    }

    private final String kind;
    private final SpriteSheets.Sheet sheet;
    private final boolean still, brushes, behindTiles, floats;
    private final float insetLeft, insetRight, insetTop;
    private final TextureRegion[] frames;
    private final boolean mirror;
    private boolean playing, leanLeft;
    private float elapsed;
    /** A flower's swing; null for a kind that does not sway. */
    private final Sway sway;
    private final boolean leans;
    private final Affine2 lean = new Affine2();
    /** A wave on its way to what floats: its push, 0 without one, and the seconds until it arrives. */
    private float wave, waveIn;
    /** The way (+1 right, -1 left) the cattail was shaken out of its rest, until {@link #takeDown} asks; else 0. */
    private float down;
    /** The hero, or a monster, is moving through the flower this frame, and was on the frame before: apart, so neither hides the other. */
    private boolean heroIn, heroWasIn, monsterIn, monsterWasIn;

    public Decor(Assets assets, String kind, float x, float y, float w, float h, boolean mirror) {
        super(x, y, w, h);
        Kind k = KINDS.get(kind.toLowerCase(Locale.ROOT));
        if (k == null) throw new IllegalArgumentException("Unknown decor kind '" + kind + "', known: " + KINDS.keySet());
        this.kind = kind.toLowerCase(Locale.ROOT);
        sheet = k.sheet();
        still = k.still();
        brushes = k.brushes();
        behindTiles = k.behindTiles();
        insetLeft = k.insetLeft();
        insetRight = k.insetRight();
        insetTop = k.insetTop();
        sway = k.sway() > 0 ? new Sway(k.sway()) : null;
        leans = k.leans();
        floats = k.floats();
        frames = new TextureRegion[k.frames()];
        for (int i = 0; i < frames.length; i++) frames[i] = sheet.frame(assets, i, 0);
        this.mirror = mirror;
    }

    public static Decor fromMap(Assets assets, TiledObject o, String label) {
        if (!(o.width > 0 && o.height > 0)) throw new IllegalArgumentException("Decor " + label + ": needs a positive size");
        try {
            return new Decor(assets, o.prop("kind", ""), o.x, o.y, o.width, o.height, o.propBool("mirror", false));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Decor " + label + ": " + e.getMessage());
        }
    }

    /**
     * Told of the hero, every frame. Starts the brush, or pushes the flower, when the body box overlaps the kind's visible body (the rectangle inset by the kind's own left,
     * right and top insets, {@link #BODY_INSET_LEFT} and the like for the bush, {@link #FLOWERS_INSET_LEFT} and the like for the
     * flowers and {@link #FLOWER_ONE_INSET_LEFT} and the like for the single flowers; the bottom is the floor) and the
     * hero moves horizontally ({@code heroVelocityX}, px/s); the sprite leans the way the hero is heading. Touching
     * edges do not count. The bush does nothing while playing; a flower is pushed once per arrival, also while it still sways.
     */
    public void notice(Rectangle heroBody, float heroVelocityX) {
        if (!touches(heroBody, heroVelocityX)) return;
        brush(heroVelocityX, heroIn || heroWasIn);
        heroIn = true;
    }

    /** As {@link #notice} for every monster and the boss (D119): the hero in the flower does not keep one from pushing it, nor the other way round. */
    public void noticeMonster(Rectangle body, float velocityX) {
        if (!touches(body, velocityX)) return;
        brush(velocityX, monsterIn || monsterWasIn);
        monsterIn = true;
    }

    private boolean touches(Rectangle body, float velocityX) {
        return brushes && Math.abs(velocityX) >= MIN_SPEED
            && body.x < position.x + size.x - insetRight && body.x + body.width > position.x + insetLeft
            && body.y < position.y + size.y && body.y + body.height > position.y + insetTop;
    }

    private void brush(float velocityX, boolean alreadyIn) {
        if (sway != null) {
            if (alreadyIn) return;
            if (!sway.moving() && CATTAIL.equals(kind)) down = Math.signum(velocityX);
            sway.push(Math.signum(velocityX));
            return;
        }
        if (playing) return;
        playing = true;
        elapsed = 0f;
        leanLeft = velocityX < 0;
    }

    /** The way (+1 right, -1 left) down flies out of the cattail's heads now, once for each time it is shaken out of its rest; else 0. */
    public float takeDown() {
        float way = down;
        down = 0;
        return way;
    }

    /** True for what lies on black water and is drawn over its surface. */
    public boolean floats() { return floats; }

    /** The water it lies on was struck at world {@code x}: the wave comes at {@link #WAVE_SPEED} and tilts it away; a wave under way is not overtaken. */
    public void rock(float x, float strength) {
        if (!floats || wave != 0) return;
        wave = centerX() >= x ? strength : -strength;
        waveIn = Math.abs(centerX() - x) / WAVE_SPEED;
    }

    /** True while it moves: the brush plays, or the flower sways. */
    public boolean playing() { return sway != null ? sway.moving() : playing; }
    /** The flower's sway now, in degrees (0 at rest and for every other kind; positive: its top leans right). */
    public float swayAngle() { return sway != null ? sway.angle() : 0; }
    /** The map's {@code kind}, lower case (a key of {@link #KINDS}: {@code bush}, {@code trunk}, {@code crown-droop}, ...). */
    public String kind() { return kind; }
    /** True for a kind that never animates (#299). */
    public boolean isStill() { return still; }
    /** True for a kind drawn before the play tiles (the trunk, D122): a ledge in front of a tree hides it. */
    public boolean behindTiles() { return behindTiles; }
    /** True when the frame is drawn flipped left to right (the map's {@code mirror}). */
    public boolean mirror() { return mirror; }
    /** True for a kind that moves when an actor walks through it (the bush, D64, and the four flower kinds, #833, #840). */
    public boolean brushes() { return brushes; }
    /** The frame drawn now: 0 at rest and for a flower, 1..frames-1 while the brush plays. */
    public int frameIndex() { return playing ? Math.min(1 + (int) (elapsed * FPS), frames.length - 1) : 0; }
    public int frameCount() { return frames.length; }

    @Override
    public void update(float dt) {
        if (sway != null) {
            heroWasIn = heroIn;
            monsterWasIn = monsterIn;
            heroIn = monsterIn = false;
            if (wave != 0 && (waveIn -= dt) <= 0) { sway.push(wave); wave = 0; }
            sway.update(dt);
            return;
        }
        if (!playing) return;
        elapsed += dt;
        if (elapsed * FPS >= frames.length - 1) { playing = false; elapsed = 0f; }
    }

    @Override
    public void render(Batch batch) {
        float w = sheet.width(), h = sheet.height();
        float x = position.x + (size.x - w) / 2f, y = position.y + size.y - h;
        if (floats) {
            float aside = leans ? sway.angle() * ADRIFT_PX_PER_DEGREE : 0;
            batch.draw(frames[0], x + aside, y + FLOAT_SINK, w / 2f, h / 2f, w, h, mirror ? -1 : 1, 1, leans ? 0 : sway.angle());
            return;
        }
        if (sway != null) {
            if (leans) {
                // A shear about the floor line (Y grows downward, so it is the frame's bottom, h): each row goes sideways by its height times the sine.
                float sin = MathUtils.sinDeg(sway.angle());
                lean.m00 = mirror ? -1 : 1;
                lean.m01 = -sin;
                lean.m02 = (mirror ? x + w : x) + h * sin;
                lean.m10 = 0;
                lean.m11 = 1;
                lean.m12 = y;
                batch.draw(frames[0], w, h, lean);
            } else batch.draw(frames[0], x, y, w / 2f, h, w, h, mirror ? -1 : 1, 1, sway.angle());
            return;
        }
        // The strip is drawn leaning right; mirroring turns it to lean left (heading) and `mirror` flips the whole bush.
        drawTurned(batch, frames[frameIndex()], x, y, w, h, (playing && leanLeft) != mirror, w);
    }
}
