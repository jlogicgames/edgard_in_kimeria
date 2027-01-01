package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.List;
import java.util.function.Supplier;

/**
 * The black water of a beaver's lodge, which comes up (D355, docs/SWAMP_LODGE.md). It lies still while the hero stays on the first bank. When the middle of his body
 * has passed the bank's end, the plug in the back wall bursts, and after a warning the water climbs from mark to mark, always at {@link #SPEED}, with a stop at each.
 * It kills nobody itself: a bank or a plank whose top it has reached holds nobody any more, and he sinks into it and drowns at its surface ({@code world.BlackWater}, D359). The swarms over it
 * keep their height and ride up with it. At the last mark it stays; only the room built anew puts it back.
 *
 * <p>This object is what is seen on the back wall, behind the hero: plug, jet and marks. {@link #surface()} is the water itself, drawn over him.
 * World Y grows downward, so it climbs to a smaller y.
 */
public final class RisingWater extends Entity {
    /** Each sheet holds two frames: the plug whole and burst, the jet in two beats, a mark dry and wet. */
    private static final int LOOKS = 2;
    /** px/s, a tile a second; movement, so the assist does not scale it. */
    public static final float SPEED = 16;
    /** The upper end of a swarm's line stays this far (px) under the roof. */
    public static final float ROOF_GAP = 12;
    /** What lies beyond the last mark stands this far (px) over it or more. */
    public static final float DRY = 16;

    /** What is heard and thrown up when it acts; {@code world.TrapCues} in play. */
    public interface Listener {
        /** The plug at ({@code x}, {@code y}) gives way. */
        void plugBurst(float x, float y);
        /** It is about to climb on from a mark. */
        void waterStirs();
        /** A bubble breaks at ({@code x}, {@code surface}): through every warning. */
        void bubble(float x, float surface);
    }

    public enum State { STILL, WARNING, CLIMBING, RESTING, FULL }

    /** Seconds; sparse enough that the bubbles leave room in the shared grit for the crumbs of the boughs. */
    private static final float BUBBLE_EVERY = .035f;
    private static final float TWO = 2;
    /** Each bubble comes up this share of the width beyond the one before: never twice running in one place. */
    private static final float BUBBLE_STRIDE = .618034f;
    /** The jet runs down this fast, px/s. */
    private static final float JET_SPEED = 220;
    /** The line of a mark lies in the middle of its sprite. */
    private static final float MARK_LINE = 4;

    private final BogSurface surface;
    private final RoomGround ground;
    private final TrapWarnings warnings;
    private final Supplier<Rectangle> hero;
    private final Listener listener;
    private final float start, bankEnd, plugX, plugY, roof;
    private final float[] marks;
    /** The stretches of open back wall at each mark, as pairs of from and to. */
    private final float[][] wall;
    /** The plug whole and burst, the two lengths of the jet, a mark dry and wet. */
    private final TextureRegion[] plug, jet, tide;
    private State state = State.STILL;
    private int next;
    private float left, clock, bubbleClock, bubbleAt;

    /** The water of {@code layout} in the room {@code ground}; {@code hero} is his body, or null while nothing can happen to him. */
    public RisingWater(Assets assets, RisingWaterLayout layout, RoomGround ground, TrapWarnings warnings, Supplier<Rectangle> hero, Listener listener) {
        super(layout.box().x, layout.box().y, layout.box().width, layout.box().height);
        surface = new BogSurface(assets, position.x, position.y, size.x, size.y, false);
        this.ground = ground;
        this.warnings = warnings;
        this.hero = hero;
        this.listener = listener;
        start = position.y;
        marks = layout.marks();
        bankEnd = layout.bankEnd();
        plugX = layout.plugX();
        plugY = layout.plugY();
        roof = layout.roof();
        wall = layout.wall();
        plug = SpriteSheets.LODGE_PLUG.row(assets, LOOKS);
        jet = SpriteSheets.LODGE_JET.row(assets, LOOKS);
        tide = SpriteSheets.LODGE_TIDE.row(assets, LOOKS);
    }

    public BogSurface surface() { return surface; }
    public State state() { return state; }
    /** The y of the water now. */
    public float level() { return surface.getY(); }
    public boolean burst() { return state != State.STILL; }
    /** The bubbles run and the next mark is wet: it will climb in a moment. */
    public boolean warns() { return state == State.WARNING || state == State.RESTING && left <= warnings.duration(TrapWarnings.FLOOD_WARNING_SECONDS); }

    @Override public void update(float dt) {
        clock += dt;
        switch (state) {
            case STILL -> {
                Rectangle body = hero.get();
                if (body == null || body.x + body.width / TWO <= bankEnd) return;
                state = State.WARNING;
                left = warnings.duration(TrapWarnings.FLOOD_WARNING_SECONDS);
                listener.plugBurst(plugX, plugY);
            }
            case WARNING -> { if ((left -= dt) <= 0) state = State.CLIMBING; }
            case CLIMBING -> climb(dt);
            case RESTING -> {
                boolean warned = warns();
                left -= dt;
                if (!warned && warns()) listener.waterStirs();
                if (left <= 0) state = State.CLIMBING;
            }
            case FULL -> { }
        }
        if (warns()) bubble(dt);
    }

    private void climb(float dt) {
        float y = Math.max(marks[next], level() - SPEED * dt);
        surface.riseTo(y);
        if (y == marks[next]) {
            state = ++next == marks.length ? State.FULL : State.RESTING;
            left = warnings.duration(TrapWarnings.FLOOD_REST_SECONDS);
        }
        drown(y);
        for (int i = 0; i < ground.objects.size(); i++)
            if (ground.objects.get(i) instanceof MosquitoSwarm swarm && swarm.isVertical) swarm.ride(start - y, roof + ROOF_GAP);
    }

    /** What the surface has reached holds nobody from now on. The walls and the roof, whose tops it never reaches, stay. */
    private void drown(float y) {
        List<CollisionBlock> blocks = ground.collisionBlocks;
        for (int i = 0; i < blocks.size(); i++) if (blocks.get(i).getY() >= y) blocks.get(i).setActive(false);
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) if (ground.fallingPlatforms.get(i).getY() >= y) ground.fallingPlatforms.get(i).drown();
    }

    private void bubble(float dt) {
        if ((bubbleClock += dt) < BUBBLE_EVERY) return;
        bubbleClock %= BUBBLE_EVERY;
        bubbleAt = (bubbleAt + BUBBLE_STRIDE) % 1;
        listener.bubble(position.x + bubbleAt * size.x, level());
    }

    @Override public void render(Batch batch) {
        for (int i = next; i < marks.length; i++) renderMark(batch, i);
        float wide = SpriteSheets.LODGE_PLUG.width(), high = SpriteSheets.LODGE_PLUG.height();
        if (level() <= plugY - high / TWO) return; // all of it is under
        batch.draw(plug[burst() ? 1 : 0], plugX - wide / TWO, plugY - high / TWO, wide, high);
        if (burst()) renderJet(batch);
    }

    /** The line an old flood has left on the wall, dull (the author, 2027-01-01); the next one grows wet before the water sets off for it. */
    private void renderMark(Batch batch, int mark) {
        float w = SpriteSheets.LODGE_TIDE.width(), h = SpriteSheets.LODGE_TIDE.height();
        TextureRegion line = tide[mark == next && (warns() || state == State.CLIMBING) ? 1 : 0];
        for (int i = 0; i < wall[mark].length; i += RisingWaterLayout.ENDS)
            for (float x = wall[mark][i]; x + w <= wall[mark][i + 1]; x += w) batch.draw(line, x, marks[mark] - MARK_LINE, w, h);
    }

    /** From the hole down to the water, which is drawn over the jet's end: lengths that run down, the first cut off at the hole. */
    private void renderJet(Batch batch) {
        float wide = SpriteSheets.LODGE_JET.width(), length = SpriteSheets.LODGE_JET.height(), run = clock * JET_SPEED;
        int lengths = (int) (run / length);
        float cut = 1 - (run - lengths * length) / length;
        for (float y = plugY; y < level(); lengths--) {
            TextureRegion part = jet[lengths & 1];
            float high = length * (1 - cut), from = part.getV2() + (part.getV() - part.getV2()) * cut; // a region's second v is drawn at the smaller y
            batch.draw(part.getTexture(), plugX - wide / TWO, y, wide, high, part.getU(), from, part.getU2(), part.getV());
            y += high;
            cut = 0;
        }
    }
}
