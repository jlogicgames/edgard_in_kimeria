package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.Entity;

/**
 * One bat or swarm of a cave as a scripted hero watches it (#1103): where it is now and which way it goes. It is asked once a frame while he
 * waits; on the first look he does not know its way yet. World Y grows downward: rising is a smaller y.
 */
final class Flyer {
    private final Entity flyer;
    private float last = Float.NaN, way;

    private Flyer(Entity flyer) { this.flyer = flyer; }

    /** The vertical flyer of {@code type} whose box starts at room x {@code x}. */
    static Flyer of(Level level, Class<? extends Entity> type, float x) {
        for (var o : level.objects) if (type.isInstance(o)) {
            Entity e = type.cast(o);
            if (Math.abs(e.position.x - level.ground.bounds().x - x) < 1) return new Flyer(e);
        }
        throw new IllegalStateException("no " + type.getSimpleName() + " at room x " + x);
    }

    /** The top of its box. */
    float y() { return flyer.position.y; }

    boolean defeated() { return flyer instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy e && e.isDefeated(); }

    boolean rising() { look(); return way < 0; }
    boolean sinking() { look(); return way > 0; }

    /** Two looks in one frame see it at one place: its way is the last one seen. */
    private void look() {
        float now = flyer.position.y;
        if (now != last) { if (!Float.isNaN(last)) way = now - last; last = now; }
    }
}
