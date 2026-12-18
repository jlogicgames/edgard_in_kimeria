package com.jlogicsoftware.kimeria.world;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.batLow;
import static com.jlogicsoftware.kimeria.world.Flyer.both;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-1-hive-cave}, the swarm's lane (#1008, #960), and the errand for its coin. Nothing here is a chance: every wait ends on what the hero sees.
 */
final class ForestHiveCaveRoute {
    static final int TIMED = 6;
    /** Frames of the flyers' windows a wait asks for before he sets out. */
    private static final int F1 = 32, F3 = 40, F6 = 40;
    /** Where he takes off (body-centre room x): over the tuft, up the lower and the upper ledge, over the beetle. */
    private static final float AT_TUFT = 204, AT_A = 296, AT_C = 372, AT_BEETLE = 500;

    private ForestHiveCaveRoute() {}

    static CaveHero out(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(106).waitFor(both(swarmHigh(level, 130, 238, 256, F1), batHigh(level, 168, 224, 260, F1)))
            .jump(AT_TUFT, 268)
            .walkTo(370).waitFor(swarmHigh(level, 420, 244, 256, F3))
            .walkTo(468).waitFor(both(batLow(level, 540, 274, 236, F6), batLow(level, 588, 274, 236, F6))).jump(AT_BEETLE, 1600)
            .walkTo(612);
    }

    /** The errand for the coin: up the two rises (A at 320, C at 416), the coin at C's left end, and off C's left edge to the floor, where the way on is the learned one. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(106).waitFor(both(swarmHigh(level, 130, 238, 256, F1), batHigh(level, 168, 224, 260, F1)))
            .jump(AT_TUFT, 268)
            .walkTo(286).jump(AT_A, 344, 240)
            .walkTo(AT_C).jump(AT_C, 436, 176)
            .walkBackTo(408).stand(20)
            .walkTo(410).waitFor(swarmHigh(level, 420, 244, 256, F3))
            .walkTo(468).waitFor(both(batLow(level, 540, 274, 236, F6), batLow(level, 588, 274, 236, F6))).jump(AT_BEETLE, 1600)
            .walkTo(612);
    }

    static CaveHero walker(Level level, int delay) { return new CaveHero(level, delay, null).walkTo(612); }
}
