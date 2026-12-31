package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;

/**
 * A peat post in the Swamp's black water. Under whoever stands on it it goes down at {@link #SINK_SPEED}, and empty it comes back up at {@link #RISE_SPEED}; it never sets off
 * by itself. Once its top is under the water it holds nobody, until it stands {@link #SURFACED} px out again: he falls through as into any pit, and the water kills, not the post.
 * World Y grows downward, so it sinks to a larger y.
 */
public final class Hummock extends FallingPlatform {
    /** px/s; the longer-warnings assist halves the sinking. */
    public static final float SINK_SPEED = 24, RISE_SPEED = 12;
    static final float SURFACED = 8;
    /** The drawn post, from its top down; the water is laid over its foot. */
    private static final float WIDTH = 48, HEIGHT = 40;
    private final TextureRegion post;
    private final TrapWarnings warnings;
    private final float rest, water;
    private boolean ridden, under, loaded, stirred;

    /** The post's top at rest is {@code y}, the water's surface {@code water}. */
    public Hummock(Assets assets, float x, float y, float w, float h, float water, TrapWarnings warnings) {
        super(assets, x, y, w, h, torch -> { }, warnings);
        if (!(water - y > SURFACED && water - y < HEIGHT))
            throw new IllegalArgumentException("needs its top between " + (int) SURFACED + " and " + (int) HEIGHT + " px over the water");
        if (w != WIDTH) throw new IllegalArgumentException("is " + (int) WIDTH + " px wide");
        post = SpriteSheets.BOG_HUMMOCK.frame(assets, 0, 0);
        this.warnings = warnings;
        this.water = water;
        rest = y;
    }

    /** The y of the water it stands in. */
    public float waterLine() { return water; }

    @Override public boolean carries() { return !under; }

    /** Told in every step in which somebody stands on it. */
    @Override public void collideWithActor() { ridden = true; }

    /** True in the step in which it takes a weight or loses it: the water round it moves. */
    public boolean stirred() { return stirred; }

    @Override public void update(float dt) {
        stirred = ridden != loaded;
        loaded = ridden;
        if (ridden) position.y = Math.min(water, position.y + SINK_SPEED * dt / warnings.duration(1f));
        else position.y = Math.max(rest, position.y - RISE_SPEED * dt);
        ridden = false;
        if (position.y >= water) under = true;
        else if (position.y <= water - SURFACED) under = false;
    }

    @Override public void restore(Snapshot snapshot) {
        super.restore(snapshot);
        under = position.y > water - SURFACED;
        loaded = stirred = false;
    }

    @Override public void render(Batch batch) { batch.draw(post, position.x, position.y, WIDTH, HEIGHT); }
}
