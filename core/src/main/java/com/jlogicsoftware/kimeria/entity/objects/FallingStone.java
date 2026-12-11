package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.effects.Shaders;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Falling stone trap (D45), reusable across worlds through a {@link Skin}. The stone is NOT the hero's
 * throwable {@code Carryable} stone: it cannot be picked up, thrown, pushed or stood on and no tool of the
 * hero touches it. At rest its start point shows the loose overhang (#360, D71 at-rest cue): a cracked rock lip with
 * the stone's crown wedged in it and a grit trickle from the lip's two cracks. While the hero is in its zone the trickle
 * stops and a growing ground shadow shows where it will land; then it appears and falls and the lip shows the empty
 * socket; on impact it shows the cracked frame and stays as harmless scenery until the room is rebuilt.
 *
 * <p>A stone that strikes {@code ahead} (#945, D220) is triggered long before its column and lands where a runner will be, so it looks
 * different: a long pointed stone tilted to the left in roots, and a bed of pale shards always lying where it lands. The fall, the
 * warning, the trickle and the lethal box are the plain stone's.
 */
public class FallingStone extends FallingTrap {
    /**
     * Stone, shadow and lip (the at-rest cue, #360) art for one world, then the same for a stone that strikes ahead (#945) and its
     * shards; add an entry to {@link #SKINS} for a new world.
     */
    public record Skin(SpriteSheets.Sheet stone, SpriteSheets.Sheet shadow, SpriteSheets.Sheet lip,
                       SpriteSheets.Sheet aheadStone, SpriteSheets.Sheet aheadLip, SpriteSheets.Sheet shards) {
        /** How far below the top of the lip the at-rest cue reaches. */
        public float lipReach(boolean ahead) { return ahead ? aheadLip.height() - ROOTS_RISE_PX : lip.height(); }
    }

    public static final String DEFAULT_SKIN = "forest";
    // tools/check_tiled_links.py reads the skin names from the string keys of this map: keep them literals.
    private static final java.util.Map<String, Skin> SKINS = java.util.Map.of(
        "forest", new Skin(SpriteSheets.TRAP_STONE, SpriteSheets.TRAP_SHADOW, SpriteSheets.TRAP_STONE_LIP,
            SpriteSheets.TRAP_AHEAD_STONE, SpriteSheets.TRAP_AHEAD_ROOTS, SpriteSheets.TRAP_AHEAD_SHARDS));

    /** Names accepted by the {@code skin} property. */
    public static java.util.Set<String> skinNames() { return SKINS.keySet(); }
    /** The shadow starts at this fraction of its full width and grows linearly to full by the end of the warning. */
    public static final float SHADOW_START_SCALE = 0.35f;
    public static final int SHADOW_FRAMES = 3;
    private static final int LAST_SHADOW_FRAME = SHADOW_FRAMES - 1;
    private static final int STONE_FRAMES = 2;
    /** Lip frames (#360): 0 loose (the crown wedged in, at rest and through the warning), 1 broken (the empty socket). */
    public static final int LIP_LOOSE = 0, LIP_BROKEN = 1;
    private static final int LIP_FRAMES = 2;
    /** ahead-roots.grid: its top rows reach this far up into the rock above the lip's top, and its stone hangs this far below it. */
    public static final float ROOTS_RISE_PX = 4f, ROOTS_STONE_DROP_PX = 2f;

    // The grit trickle (#360): every TRICKLE_PERIOD s, TRICKLE_SPECKS specks TRICKLE_SPACING s apart from one crack, alternating.
    public static final float TRICKLE_PERIOD = 1.5f, TRICKLE_SPACING = 0.1f, TRICKLE_LIFE = 0.8f;
    public static final int TRICKLE_SPECKS = 4, GRIT_CAPACITY = 8;
    /** The cracks sit this far left and right of the stone's centre (lip columns 6 and 18 of 24); specks start this far below its top. */
    public static final float CRACK_OFFSET_PX = 6f, GRIT_START_PX = 5f;
    /** Specks fall TRICKLE_FALL_PX, give or take FALL_JITTER_PX, and leave the crack up to CRACK_JITTER_PX to either side. */
    public static final float TRICKLE_FALL_PX = 48f, FALL_JITTER_PX = 6f, CRACK_JITTER_PX = 1f;
    private static final int SMALL_SPECK_ONE_IN = 3;
    private static final float SMALL_SPECK_PX = 1f, LARGE_SPECK_PX = 2f, TWO = 2f;
    // stone.grid's d 34314a and h d8d6e8: the dark specks read on sky, the light ones on dirt.
    private static final float DARK_R = 0.204f, DARK_G = 0.192f, DARK_B = 0.290f;
    private static final float LIGHT_R = 0.847f, LIGHT_G = 0.839f, LIGHT_B = 0.910f;
    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    /** Resolves a map {@code skin} property; an unknown name fails loudly. */
    public static Skin skin(String name) {
        Skin skin = SKINS.get(name.toLowerCase(Locale.ROOT));
        if (skin == null) throw new IllegalArgumentException("Unknown falling stone skin '" + name + "', known: " + SKINS.keySet());
        return skin;
    }

    private final Skin skin;
    private final TextureRegion[] stoneFrames = new TextureRegion[STONE_FRAMES];
    private final TextureRegion[] shadowFrames = new TextureRegion[SHADOW_FRAMES];
    private final TextureRegion[] lipFrames = new TextureRegion[LIP_FRAMES];
    private final TextureRegion shards;
    private final boolean ahead;
    private final KimeriaParticleSystem grit;
    /**
     * The lip's top (world Y grows downward), from {@code FallingTrapLayout}: the stone's own start y (#792: the stone leaves from where its
     * lip is drawn), lowered to the camera's top edge while the hero stands on the floor when it starts in the off-screen band (rooms 8 px
     * taller than the view hide their top rows).
     */
    private final float lipTop;
    private float trickleClock;
    private int trickleEmitted, trickles;

    /** A plain stone. */
    public FallingStone(Assets assets, Skin skin, Rectangle body, Rectangle zone, float landingBottom, float lipTop,
                        TrapWarnings warnings, Supplier<Rectangle> hero, BooleanSupplier heroGrounded, Runnable kill) {
        this(assets, skin, false, body, zone, landingBottom, lipTop, warnings, hero, heroGrounded, kill);
    }

    /**
     * @param ahead  the stone strikes ahead of a runner and looks it (#945)
     * @param lipTop the world y of the lip's top edge (the stone's start y, lowered into view by {@code FallingTrapLayout})
     */
    public FallingStone(Assets assets, Skin skin, boolean ahead, Rectangle body, Rectangle zone, float landingBottom, float lipTop,
                        TrapWarnings warnings, Supplier<Rectangle> hero, BooleanSupplier heroGrounded, Runnable kill) {
        super(body, zone, landingBottom, warnings, hero, heroGrounded, kill);
        this.skin = skin;
        this.ahead = ahead;
        this.lipTop = lipTop;
        for (int i = 0; i < STONE_FRAMES; i++) stoneFrames[i] = stoneSheet().frame(assets, i, 0);
        for (int i = 0; i < SHADOW_FRAMES; i++) shadowFrames[i] = skin.shadow().frame(assets, i, 0);
        for (int i = 0; i < LIP_FRAMES; i++) lipFrames[i] = lipSheet().frame(assets, i, 0);
        shards = ahead ? skin.shards().frame(assets, 0, 0) : null;
        grit = new KimeriaParticleSystem(GRIT_CAPACITY, (Float.floatToIntBits(body.x) * SEED_MIX) ^ Float.floatToIntBits(body.y));
    }

    /** True when it strikes ahead of a runner (#945). */
    public boolean ahead() { return ahead; }

    private SpriteSheets.Sheet stoneSheet() { return ahead ? skin.aheadStone() : skin.stone(); }
    private SpriteSheets.Sheet lipSheet() { return ahead ? skin.aheadLip() : skin.lip(); }

    /** Where the lip hangs, from its top down (for tests); the roots of a stone that strikes ahead also grow up into the rock. */
    public Rectangle lipBounds() {
        return new Rectangle(centerX() - lipSheet().width() / 2f, lipTop, lipSheet().width(), skin.lipReach(ahead));
    }

    /** Where the shards always lie (for tests), or null for a plain stone. */
    public Rectangle shardBounds() {
        return ahead ? new Rectangle(centerX() - skin.shards().width() / 2f, landingBottom() - skin.shards().height(),
            skin.shards().width(), skin.shards().height()) : null;
    }

    /**
     * The top of the stone's drawing: it stands on the bottom of the lethal box. The pointed stone is taller than the box, so it
     * leaves the roots only once the box has fallen past its point, and never shows above where it hung.
     */
    public float stoneDrawTop() {
        float top = position.y + size.y - stoneSheet().height();
        return ahead ? Math.max(lipTop + ROOTS_STONE_DROP_PX, top) : top;
    }

    /** The trickle's particles (for tests). */
    public KimeriaParticleSystem grit() { return grit; }

    /** The lip frame drawn now: loose until the stone falls, then broken. */
    public int lipFrame() { return state() == State.FALLING || state() == State.SPENT ? LIP_BROKEN : LIP_LOOSE; }

    @Override
    public void update(float dt) {
        super.update(dt);
        if (state() == State.ARMED) updateTrickle(dt);
        grit.update(dt);
    }

    /**
     * Emits the specks that are due: the first of a trickle at once, then one every TRICKLE_SPACING s; a new trickle every
     * TRICKLE_PERIOD s from the other crack. Only while armed: once the hero triggers it the warning is the shadow alone.
     */
    private void updateTrickle(float dt) {
        trickleClock += dt;
        if (trickleClock >= TRICKLE_PERIOD) {
            trickleClock -= TRICKLE_PERIOD;
            trickleEmitted = 0;
            trickles++;
        }
        RandomXS128 random = grit.random();
        float crackX = centerX() + ((trickles & 1) == 0 ? -CRACK_OFFSET_PX : CRACK_OFFSET_PX);
        float startY = lipTop + GRIT_START_PX;
        while (trickleEmitted < TRICKLE_SPECKS && trickleClock >= trickleEmitted * TRICKLE_SPACING) {
            boolean dark = (trickleEmitted & 1) == 0;
            trickleEmitted++;
            float x = crackX + (random.nextFloat() * TWO - 1f) * CRACK_JITTER_PX;
            float fall = TRICKLE_FALL_PX + (random.nextFloat() * TWO - 1f) * FALL_JITTER_PX;
            float size = random.nextInt(SMALL_SPECK_ONE_IN) == 0 ? SMALL_SPECK_PX : LARGE_SPECK_PX;
            grit.spawn(KimeriaParticleSystem.KIND_GRIT, x, startY, x, startY + fall, TRICKLE_LIFE, size,
                dark ? DARK_R : LIGHT_R, dark ? DARK_G : LIGHT_G, dark ? DARK_B : LIGHT_B);
        }
    }

    /** True while the ground shadow is drawn: through the warning and the fall, until the stone lands. */
    public boolean shadowVisible() { return state() == State.WARNING || state() == State.FALLING; }

    /** Shadow width as a fraction of the sheet's frame width: grows through the warning, full while falling. */
    public float shadowScale() { return shadowScale(warningProgress()); }

    /** The shadow's width, as a fraction of its frame's, {@code progress} (0 to 1) through its growth; the magpie's cone has the same shadow (D245). */
    public static float shadowScale(float progress) { return SHADOW_START_SCALE + (1f - SHADOW_START_SCALE) * progress; }

    /** Shadow frame: 0 small, 1 medium, 2 large by thirds of the warning. */
    public int shadowFrame() { return shadowFrame(warningProgress()); }

    /** The shadow's frame, {@code progress} (0 to 1) through its growth (D245). */
    public static int shadowFrame(float progress) { return Math.min(LAST_SHADOW_FRAME, (int) (progress * SHADOW_FRAMES)); }

    /** The stone stays hidden above the screen of the room while only the shadow warns. */
    public boolean stoneVisible() { return state() == State.FALLING || state() == State.SPENT; }

    /** 0 stone, 1 cracked (impact). */
    public int stoneFrame() { return state() == State.SPENT ? 1 : 0; }

    @Override
    public void render(Batch batch) {
        SpriteSheets.Sheet lip = lipSheet();
        batch.draw(lipFrames[lipFrame()], centerX() - lip.width() / 2f, ahead ? lipTop - ROOTS_RISE_PX : lipTop, lip.width(), lip.height());
        if (grit.count() > 0) grit.render(batch, Shaders.whiteQuad());
        if (shadowVisible()) {
            SpriteSheets.Sheet sheet = skin.shadow();
            float w = sheet.width() * shadowScale(), h = sheet.height();
            batch.draw(shadowFrames[shadowFrame()], centerX() - w / 2f, landingBottom() - h, w, h);
        }
        if (ahead) {
            SpriteSheets.Sheet bed = skin.shards();
            batch.draw(shards, centerX() - bed.width() / 2f, landingBottom() - bed.height(), bed.width(), bed.height());
        }
        if (!stoneVisible()) return;
        if (!ahead) batch.draw(stoneFrames[stoneFrame()], position.x, position.y, size.x, size.y);
        else batch.draw(stoneFrames[stoneFrame()], centerX() - skin.aheadStone().width() / 2f, stoneDrawTop(),
            skin.aheadStone().width(), skin.aheadStone().height());
    }
}
