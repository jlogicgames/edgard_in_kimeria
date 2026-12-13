package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-verge-den}, the jaws (#960): five jumps over the leg-holds (take-offs at body-centre x 92, 241,
 * 444, 623 and 845, windows of 27 to 54 px) between waits for the three mosquito swarms to rise, for the two lance roots to be calm
 * and for the two "ahead" stones to be drawn (the hero steps into a stone's zone, back out, and waits for it to be spent).
 */
final class ForestVergeDenRoute {
    static final float[] AT = {92, 241, 444, 623, 845};
    /** Timed actions of the route: the five jumps and the seven waits. */
    static final int TIMED = 12;

    private ForestVergeDenRoute() {}

    static <T> List<T> all(Level level, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) out.add(type.cast(o));
        out.sort(Comparator.comparingDouble(o -> ((com.jlogicsoftware.kimeria.entity.Entity) o).position.x));
        return out;
    }

    /** True while the swarm's bottom is at least {@code clear} px over the floor line. */
    static boolean high(MosquitoSwarm s, float clear) { return s.position.y + s.size.y <= 276 - clear; }

    /** Seconds the root stays calm from now (its warning not counted), -1 while it warns or jets. */
    static float calmLeft(LanceRoot r) {
        if (r.currentPhase() != EmberFissure.Phase.CALM) return -1;
        return 2.8f - r.jetSeconds() - r.warningSeconds() - r.cycleTime();
    }

    static CaveHero hero(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    /** The same, with a hop onto the far ledge for the coin while the second stone is drawn. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        List<MosquitoSwarm> swarms = all(level, MosquitoSwarm.class);
        List<LanceRoot> roots = all(level, LanceRoot.class);
        List<FallingStone> stones = all(level, FallingStone.class);
        java.util.function.IntFunction<BooleanSupplier> spent = i -> () -> stones.get(i).state() == FallingTrap.State.SPENT;
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.jump(AT[0], 232)
            .waitFor(() -> high(swarms.get(0), 26)).jump(AT[1], 345)
            .waitFor(() -> high(swarms.get(1), 46)).walkTo(396).walkTo(440).walkBackTo(402).waitFor(spent.apply(0))
            .waitFor(() -> high(swarms.get(1), 26) && calmLeft(roots.get(0)) > 0.9f).jump(AT[2], 560)
            .jump(AT[3], 738)
            .waitFor(() -> high(swarms.get(2), 46));
        if (coin) hero.hop(765).walkBackTo(716);
        else hero.walkTo(758).walkBackTo(716);
        hero.waitFor(spent.apply(1))
            .waitFor(() -> high(swarms.get(2), 26) && calmLeft(roots.get(1)) > 0.9f).jump(AT[4], 935);
        return hero.walkTo(930);
    }
}
