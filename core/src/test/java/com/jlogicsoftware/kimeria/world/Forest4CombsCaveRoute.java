package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-combs-cave}, "which way do I look" (#960): three stations of one pattern. At each a comb of ten lance roots
 * on one clock, 19 px apart (columns 8 px, the hero 14 px), fills the floor from the stand to the last root, so there is no ground in it to wait on;
 * a lip spider's silk and a stationary beetle stand in it. He waits at the stand (his walk ends 0.1 to 0.2 px from the first column) for the thrust
 * to sink, runs through the comb, hops the beetle and has to be past the last root's column before the next thrust: the calm (1.6 s with the
 * warning) is only just longer than the run (about 1.55 s), so he must leave the moment the roots sink. {@link #cheater} scripts every way
 * of waiting nearer.
 */
final class Forest4CombsCaveRoute {
    /** Where he waits for each comb (body-centre room x): the walk ends at 260.3, 640.9 and 972.1, the last place before the first column. */
    static final float[] STAND = {260, 640, 971};
    /** Where he takes off over the beetle (body-centre room x); he holds right all the way up and down. */
    static final float[] AT = {326, 706, 1037};
    static final float[] TARGET = {1600, 1600, 1600};
    /** Where he is past the root's column (its right edge plus his half width). */
    static final float[] AFTER = {454, 836, 1172};
    /** Timed actions: three waits for a root to sink, three take-offs. */
    static final int TIMED = 6;
    /** Where he ends: against the exit. */
    static final float EXIT = 1262;

    private Forest4CombsCaveRoute() {}

    /** Room x of the last (rightmost) root of each station: the one his run has to clear; the others of the comb stand on the same clock. */
    static final float[] LAST_ROOT = {432, 816, 1150};

    static LanceRoot lastRoot(Level level, int station) {
        float x = level.currentRoomBounds().x + LAST_ROOT[station];
        for (LanceRoot r : ForestVergeDenRoute.all(level, LanceRoot.class)) if (Math.abs(r.position.x - x) < 1) return r;
        throw new IllegalStateException("no root at " + x);
    }

    /** True on the frame the root's thrust has just sunk: the first frame of its calm. */
    static BooleanSupplier calmBegins(Level level, int index) {
        LanceRoot r = lastRoot(level, index);
        boolean[] was = {r.currentPhase() == EmberFissure.Phase.JET};
        return () -> {
            boolean now = r.currentPhase() == EmberFissure.Phase.JET;
            boolean edge = was[0] && !now;
            was[0] = now;
            return edge;
        };
    }

    /** One station: wait at STAND for the root's calm, hop the beetle at AT and carry on past the root. */
    static void station(CaveHero hero, Level level, int i) {
        hero.walkTo(STAND[i]).waitFor(calmBegins(level, i)).jump(AT[i], TARGET[i]).walkTo(AFTER[i]);
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        for (int i = 0; i < STAND.length; i++) station(hero, level, i);
        hero.walkTo(EXIT);
        return hero;
    }

    /** Where the beetle's trigger starts (body-centre x): a step into it and the beetle commits, its blast 0.4 s later. */
    static final float[] TOUCH = {313, 693, 1024};
    /** Where the shelf of each station begins and ends (room x): the perch of a hero who climbs it. */
    static final float[] SHELF_LEFT = {188, 568, 899}, SHELF_RIGHT = {268, 648, 979};

    /** The scripted cheats of the author's decision of 2026-12-13: every way a hero might wait nearer the last root than the learned stand. */
    enum Cheat { LEARNED, BAIT, CAREFUL_BAIT, HOP_WAIT, PERCH, RUN }

    /**
     * A hero who plays the stations in {@code at} (all when null) as {@code cheat} and the others as the learned route. {@code landing} is how far past the take-off
     * (body-centre x) a {@link Cheat#HOP_WAIT} hero steers his hop over the beetle to. He has no imprecision of his own beyond the shifts of the timed steps and the start delay.
     * <ul>
     * <li>BAIT: waits in the beetle's hearing, touches its trigger, backs out of the blast to {@code STAND - 40}, waits for the burst and then waits for the
     * root at the closest place, right of the silk column.</li>
     * <li>CAREFUL_BAIT: first sets each spider off from outside (the near column, then the far one), waits for them to reel, and then baits.</li>
     * <li>HOP_WAIT: walks to the stand, hops the beetle at once (no wait for the root), lands at {@code landing}, waits there for the root's calm and runs on.</li>
     * <li>PERCH: climbs the station's shelf (the test has killed every spider and beetle first), waits at its east end for the root's calm, drops off and runs on.</li>
     * <li>RUN: holds right through the station without waiting for anything.</li>
     * </ul>
     */
    static CaveHero cheater(Level level, int delay, int[] shifts, Cheat cheat, boolean[] at, float landing) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        float[] near = {270, 650, 981};
        for (int i = 0; i < STAND.length; i++) {
            if (cheat == Cheat.LEARNED || at != null && !at[i]) { station(hero, level, i); continue; }
            switch (cheat) {
                case BAIT -> hero.walkTo(STAND[i] - 20).stand(45).walkTo(TOUCH[i]).walkBackTo(STAND[i] - 40).stand(45)
                    .walkTo(CLOSEST[i]).waitFor(calmBegins(level, i)).walkTo(AFTER[i]);
                case CAREFUL_BAIT -> hero.walkTo(STAND[i] - 20).stand(45).walkTo(near[i]).walkBackTo(STAND[i] - 40).stand(30)
                    .walkTo(near[i] + 19).walkBackTo(STAND[i] - 40).stand(40)
                    .walkTo(TOUCH[i]).walkBackTo(STAND[i] - 40).stand(60).walkTo(CLOSEST[i]).waitFor(calmBegins(level, i)).walkTo(AFTER[i]);
                case HOP_WAIT -> hero.walkTo(STAND[i]).jump(AT[i], AT[i] + landing).waitFor(calmBegins(level, i)).walkTo(AFTER[i]);
                case PERCH -> hero.walkTo(SHELF_LEFT[i] - 20).jump(SHELF_LEFT[i] - 14, SHELF_LEFT[i] + 30, 240).walkTo(SHELF_RIGHT[i] - 8)
                    .waitFor(calmBegins(level, i)).jump(AT[i], TARGET[i]).walkTo(AFTER[i]);
                case RUN -> hero.walkTo(AFTER[i]);
                default -> station(hero, level, i);
            }
        }
        hero.walkTo(EXIT);
        return hero;
    }

    /** The first place right of the silk column of a station (body-centre x): the closest a hero can wait once the beetle has burst. */
    static final float[] CLOSEST = {309, 689, 1020};

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(EXIT); }
}
