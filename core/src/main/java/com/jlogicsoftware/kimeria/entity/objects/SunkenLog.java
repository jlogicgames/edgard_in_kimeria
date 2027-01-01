package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.player.Player;

/**
 * The log asleep in the Swamp's black water (card: {@code docs/SWAMP_1.md}, "Fern flower card"). The light of a fern flower wakes it: it rises in {@link #RISE_SECONDS}, holds the
 * hero once it is up, and goes to and fro for good. With him it keeps the calm pace of every lift. Empty it hurries in the middle of its way and is calm again near the
 * banks, where he boards it. It counts as his from the moment he stands on it, or jumps beside it, until he stands on something else, so it never
 * hurries off under a jump.
 * World Y grows downward: asleep it lies at a larger y.
 */
public final class SunkenLog extends Escalator {
    public static final float WIDTH = 64, HEIGHT = 16;
    /** How far under its floating place it sleeps, and how long it takes to come up. */
    public static final float SUNK = 20, RISE_SECONDS = .6f;
    /** px/s with the hero and near the banks; empty, in the middle of its way; and px/s² from one to the other. */
    public static final float CALM = 50, HURRY = 180, PULL = 600;
    /** A jump so far from its ends may still land on it. */
    private static final float REACH = 64;
    /** So far from each end of its way it is calm, with or without him. */
    public static final float BANK = 24;
    /** The wake behind it (drawn for a log that goes right): faint when it is calm, full when it hurries, one frame every {@code WAKE_STEP} px of its way. */
    private static final float WAKE_WIDTH = 48, WAKE_HEIGHT = 6, WAKE_STEP = 6, CALM_WAKE = .25f;
    /** Seen through the water, from this much of it under the surface: dark and green. */
    private static final float DEEP_RED = .62f, DEEP_GREEN = .8f, DEEP_BLUE = .76f, DEEP_ALPHA = .8f, SEEN_FROM = 8;

    private final TextureRegion log;
    private final TextureRegion[] wake = new TextureRegion[SpriteSheets.BOG_WAKE_FRAMES];
    private final Player hero;
    private final float rest, from, to;
    private float pace = CALM, way;
    private boolean his;

    public SunkenLog(Assets assets, Player hero, float x, float y, float offNeg, float offPos, String targetId, boolean startNeg) {
        super(assets, x, y, WIDTH, HEIGHT, false, offNeg, offPos, targetId, false, startNeg);
        this.hero = hero;
        rest = y;
        var travel = travel(x, y, WIDTH, HEIGHT, false, offNeg, offPos);
        from = travel.x;
        to = travel.x + travel.width - WIDTH;
        position.y = rest + SUNK;
        log = SpriteSheets.BOG_LOG.frame(assets, 0, 0);
        for (int i = 0; i < wake.length; i++) wake[i] = SpriteSheets.BOG_WAKE.frame(assets, i, 0);
    }

    /** It floats; until then it holds nobody. */
    public boolean afloat() { return isRunning() && position.y <= rest; }

    /** The hero stands on it, or is in the air after standing on it, or over it or beside it on a jump that may end on it. */
    public boolean his() { return his; }

    @Override public boolean isActive() { return super.isActive() && afloat(); }

    @Override protected float pace() { return pace; }

    /** Speed without him at {@code x}: from the calm of the bank up to the hurry and down again in time. */
    float emptyPace(float x) {
        float clear = Math.min(x - from, to - x) - BANK;
        return clear <= 0 ? CALM : Math.min(HURRY, (float) Math.sqrt(CALM * CALM + 2 * PULL * clear));
    }

    @Override public void update(float dt) {
        if (isRunning() && position.y > rest) {
            position.y = Math.max(rest, position.y - SUNK / RISE_SECONDS * dt);
            return;
        }
        if (hero.currentEscalator() == this) his = true;
        else if (hero.isRemoved() || hero.isOnGround() && hero.velocity.y == 0) his = false;
        else if (Math.abs(hero.centerX() - centerX()) <= WIDTH / 2 + REACH) his = true;
        float wanted = his ? CALM : emptyPace(position.x), step = PULL * dt;
        pace = MathUtils.clamp(wanted, pace - step, pace + step);
        way = (way + pace * dt) % (WAKE_STEP * wake.length);
        super.update(dt);
    }

    @Override public void restore(Snapshot snapshot) {
        super.restore(snapshot);
        pace = CALM;
        his = false;
    }

    @Override public void render(Batch batch) {
        if (isRunning()) batch.draw(log, position.x, position.y, WIDTH, HEIGHT);
    }

    /** What is seen of it over the water's own picture: the sleeping log through the surface, or the wake behind the one that goes. */
    public void renderOverWater(Batch batch) {
        float water = rest + HEIGHT;
        if (position.y > water - SEEN_FROM) {
            batch.setColor(DEEP_RED, DEEP_GREEN, DEEP_BLUE, DEEP_ALPHA);
            batch.draw(log, position.x, position.y, WIDTH, HEIGHT);
        } else if (afloat()) {
            boolean right = riderVelocityX() > 0;
            batch.setColor(1, 1, 1, CALM_WAKE + (1 - CALM_WAKE) * (pace - CALM) / (HURRY - CALM));
            float room = right ? position.x - from : to - position.x, seen = Math.min(WAKE_WIDTH, room); // the bank ends it
            TextureRegion frame = wake[(int) (way / WAKE_STEP) % wake.length];
            float tail = frame.getU() + (frame.getU2() - frame.getU()) * (1 - seen / WAKE_WIDTH); // its right end touches the log
            if (seen > 0) batch.draw(frame.getTexture(), right ? position.x - seen : position.x + WIDTH, water - 1, seen, WAKE_HEIGHT,
                right ? tail : frame.getU2(), frame.getV2(), right ? frame.getU2() : tail, frame.getV());
        }
        batch.setColor(1, 1, 1, 1);
    }
}
