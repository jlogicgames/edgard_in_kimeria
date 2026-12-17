package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import java.util.function.BooleanSupplier;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.both;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-thicket-cave}, the briar run (#960, #1103): two pairs of brambles face each other across a stretch of floor with a
 * swarm bobbing over it. Wait at each arm until it has just withdrawn and the bat over it has gone up, and hop over it and its root; stand in the gap, wait for
 * the swarm to rise and go under it; hop the next arm and stand still while the leading stone that its far side wakes falls. Between the pairs and beyond them
 * the low bats and swarms are waited for one by one.
 */
final class ForestThicketCaveRoute {
    /** Timed actions: four arms, nine more waits for a flyer or a stone, four take-offs. */
    static final int TIMED = 17;

    private ForestThicketCaveRoute() {}

    /** The arm has withdrawn {@code within} frames ago or less (the cycle begins with its rest). */
    static BooleanSupplier restJustBegan(Level level, int index, int within) {
        Bramble b = ForestVergeDenRoute.all(level, Bramble.class).get(index);
        int[] rested = {within};
        return () -> {
            rested[0] = b.currentPhase() == Bramble.Phase.REST ? rested[0] + 1 : 0;
            return rested[0] > 0 && rested[0] <= within;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(108).waitFor(swarmHigh(level, 120, 245, 260, 52))
            .walkTo(150).waitFor(both(restJustBegan(level, 0, 6), batHigh(level, 196, 120, 184, 70)))
            .jumpAgainst(152, 248).walkTo(269).waitFor(swarmHigh(level, 292, 218, 251.6f, 0))
            .walkTo(337).waitFor(both(restJustBegan(level, 1, 6), batHigh(level, 384, 120, 184, 70)))
            .jump(337, 437).waitFor(both(ForestTumbleCaveRoute.spent(level, 520), swarmHigh(level, 484, 245, 260, 50)))
            .walkTo(543).waitFor(both(batHigh(level, 548, 190, 262.5f, 55), swarmHigh(level, 574, 245, 260, 60)))
            .walkTo(690).waitFor(both(restJustBegan(level, 2, 6), batHigh(level, 776, 120, 184, 80)))
            .jump(714, 814).walkTo(845).waitFor(swarmHigh(level, 868, 218, 251.6f, 0))
            .walkTo(913).waitFor(both(restJustBegan(level, 3, 6), batHigh(level, 960, 120, 184, 70)))
            .jump(913, 1013).waitFor(both(ForestTumbleCaveRoute.spent(level, 1100), swarmHigh(level, 1060, 245, 260, 55)))
            .walkTo(1138).waitFor(batHigh(level, 1150, 190, 262.5f, 40))
            .walkTo(1176).waitFor(swarmHigh(level, 1184, 245, 260, 44))
            .walkTo(1214).waitFor(batHigh(level, 1226, 190, 262.5f, 40))
            .walkTo(1262);
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
