package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-thicket-cave}, the briar run (#960): two pairs of brambles face each other across a stretch
 * of floor with a swarm bobbing over it. Wait at each arm until it has just withdrawn and hop over it and its root; stand in the gap,
 * wait for the swarm to rise and go under it; hop the next arm and stand still while the leading stone that its far side wakes falls.
 */
final class ForestThicketCaveRoute {
    /** Where he stands to wait (body-centre room x): before each first arm, in the gaps either side of the swarm, and beyond the pairs. */
    static float[] STAND = {130, 269, 337, 0, 704, 845, 913};
    /** Take-offs: from the floor over the first arm and its root, and from the near side of the gap over the second arm and its root. */
    static float[] JUMP = {140, 337, 714, 913};
    /** The swarm is waited for when its box top rises through this (his head is at 276 and its box bottom is its top + 18, so it is clear above 258; the swarm's highest is 252: he goes when it is near its top). */
    static float[] RISEN = {251.6f, 251.6f};
    /** Past the swarm's column: where he walks to when it is high. */
    static float[] PAST = {337, 913};
    /** Timed actions: four brambles waited for, four take-offs, two swarms waited for, two stones waited for. */
    static final int TIMED = 12;

    private ForestThicketCaveRoute() {}

    /** True on the frame the arm has just withdrawn: the first frame of its rest (the cycle begins there). */
    static BooleanSupplier restBegins(Level level, int index) {
        Bramble b = ForestVergeDenRoute.all(level, Bramble.class).get(index);
        boolean[] was = {b.currentPhase() == Bramble.Phase.REST};
        return () -> {
            boolean now = b.currentPhase() == Bramble.Phase.REST;
            boolean edge = now && !was[0];
            was[0] = now;
            return edge;
        };
    }

    /** True on the frame the swarm has just risen through {@code y} (box top, going up). */
    static BooleanSupplier swarmRisingThrough(Level level, int index, float y) {
        MosquitoSwarm s = ForestVergeDenRoute.all(level, MosquitoSwarm.class).get(index);
        float[] last = {s.position.y};
        return () -> {
            boolean up = s.position.y < last[0] && s.position.y <= y && last[0] > y;
            last[0] = s.position.y;
            return up;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(STAND[0]).waitFor(restBegins(level, 0)).jump(JUMP[0], JUMP[0] + 100)
            .walkTo(STAND[1]).waitFor(swarmRisingThrough(level, 0, RISEN[0])).walkTo(PAST[0])
            .waitFor(restBegins(level, 1)).jump(JUMP[1], JUMP[1] + 100)
            .waitFor(ForestTumbleCaveRoute.spent(level, 0))
            .walkTo(STAND[4]).waitFor(restBegins(level, 2)).jump(JUMP[2], JUMP[2] + 100)
            .walkTo(STAND[5]).waitFor(swarmRisingThrough(level, 1, RISEN[1])).walkTo(PAST[1])
            .waitFor(restBegins(level, 3)).jump(JUMP[3], JUMP[3] + 100)
            .waitFor(ForestTumbleCaveRoute.spent(level, 1))
            .walkTo(1262);
        return hero;
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
