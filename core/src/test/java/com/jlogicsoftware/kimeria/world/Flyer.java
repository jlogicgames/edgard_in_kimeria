package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import java.util.function.BooleanSupplier;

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

    /** The way under the bat at room x {@code x} is free: its box top is above {@code y} and stays there for {@code frames} more, up to its turn at {@code top} and back down. */
    static BooleanSupplier batHigh(Level level, float x, float top, float y, int frames) { return of(level, Bat.class, x).high(top, y, frames, 50 / 60f); }

    /** As {@link #batHigh}, for a swarm. */
    static BooleanSupplier swarmHigh(Level level, float x, float top, float y, int frames) { return of(level, MosquitoSwarm.class, x).high(top, y, frames, 25 / 60f); }

    /** A jump over the bat at room x {@code x} is free: its box top is below {@code y} and stays there for {@code frames} more, down to its turn at {@code low} and back up. */
    static BooleanSupplier batLow(Level level, float x, float low, float y, int frames) {
        Flyer bat = of(level, Bat.class, x);
        return () -> {
            bat.look();
            if (bat.defeated()) return true;
            float now = bat.y();
            return bat.way != 0 && now > y && (bat.way > 0 ? low - now + low - y : now - y) / (50 / 60f) >= frames;
        };
    }

    /** Both at once; each is looked at every frame, so that both ways are known. */
    static BooleanSupplier both(BooleanSupplier one, BooleanSupplier other) { return () -> one.getAsBoolean() & other.getAsBoolean(); }

    private BooleanSupplier high(float top, float y, int frames, float pxPerFrame) {
        return () -> {
            look();
            if (defeated()) return true;
            float now = y();
            return way != 0 && now < y && (way < 0 ? now - top + y - top : y - now) / pxPerFrame >= frames;
        };
    }

    /**
     * The flyer is {@code from..to} frames into its round, counted from the top of its range {@code lo..hi} going down at {@code perFrame} px
     * a frame: how a scripted hero sees a flyer whose range he knows (#981). False while its way is still unknown.
     */
    BooleanSupplier phaseIn(float lo, float hi, float perFrame, float from, float to) {
        return () -> {
            look();
            if (way == 0) return false;
            float leg = (hi - lo) / perFrame, psi = way > 0 ? (y() - lo) / perFrame : leg + (hi - y()) / perFrame;
            return psi >= from && psi <= to;
        };
    }

    /** Two looks in one frame see it at one place: its way is the last one seen. */
    private void look() {
        float now = flyer.position.y;
        if (now != last) { if (!Float.isNaN(last)) way = now - last; last = now; }
    }
}
