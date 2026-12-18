package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.both;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-roots-cave}, in step (#960): jump the first pit from its edge, stand a few steps before the first lance root
 * and go the moment its column has sunk, walk through the second root and jump the second and the third pit one after the other, stand before the
 * second wave and go the moment its first root has sunk, rest between its first and second root and go the moment the second has sunk, through the
 * last root to the exit. Every wait is a window of tens of frames (the next root fires 29 frames or more after the hero has passed it); the three pit
 * jumps are the only two-sided windows: a take-off from the edge to 15 frames after it, the hero's coyote time. Page 5 lies on the high ledge between
 * the second and the third root of the second wave.
 */
final class Forest4RootsCaveRoute {
    /** Where he stands to wait, body-centre room x: before the first wave, before the second wave, between the first and second root of the second. */
    static final float STAND_A = 284, STAND_B = 800, REST = 905;
    /** The three pits' take-off (body centre, room x) and the landing target past each far edge. */
    static final float PIT_A_AT = 119.1f, PIT_A_TARGET = 248, PIT_B_AT = 519.1f, PIT_B_TARGET = 648, PIT_C_AT = 673.1f, PIT_C_TARGET = 792;
    /** Timed actions of the escape: a pit jump, a wait, two pit jumps in a row, two waits. */
    static final int TIMED = 6;
    /** Which timed action is a jump (two-sided window) and which a wait (a window of lateness only). */
    static final boolean[] JUMP = {true, false, true, true, false, false};
    /** The same for the page's route: three pit jumps, a wait, the hop onto the low ledge (late only), a wait, the jump to the high ledge, a wait. */
    static final int PAGE_TIMED = 8;
    static final boolean[] PAGE_JUMP = {true, false, true, true, false, false, true, false};

    private Forest4RootsCaveRoute() {}

    /** True on the frame the column of the root number {@code index} (by x) has just sunk. */
    static BooleanSupplier sunk(Level level, int index) {
        LanceRoot root = ForestVergeDenRoute.all(level, LanceRoot.class).get(index);
        boolean[] was = {false};
        return () -> {
            boolean now = root.jetActive();
            boolean fell = was[0] && !now;
            was[0] = now;
            return fell;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.jump(PIT_A_AT, PIT_A_TARGET).walkTo(STAND_A).waitFor(firstWave(level))
            .jump(PIT_B_AT, PIT_B_TARGET).jump(PIT_C_AT, PIT_C_TARGET).walkTo(STAND_B).waitFor(secondWave(level))
            .walkTo(REST).waitFor(sunk(level, 3)).walkTo(1262);
        return hero;
    }

    /** The same to the rest, then up onto the low ledge, over the second root's column of the second wave to the high ledge for the page, and down its far end to the floor and the last root. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.jump(PIT_A_AT, PIT_A_TARGET).walkTo(STAND_A).waitFor(firstWave(level))
            .jump(PIT_B_AT, PIT_B_TARGET).jump(PIT_C_AT, PIT_C_TARGET).walkTo(STAND_B).waitFor(secondWave(level))
            .walkTo(REST).hop(REST).waitFor(sunk(level, 3)).jump(936, 1000)
            .walkTo(1020).waitFor(sunk(level, 4)).walkTo(1262);
        return hero;
    }

    /**
     * The moment he leaves the first stand (#1103): the first root has just sunk, and the two swarms and the bat between him and the second root are up and stay up
     * while he passes. They fly the roots' round of 2.8 s, so in the learned rhythm they are always up then; a hero who goes at another moment meets them low.
     */
    static BooleanSupplier firstWave(Level level) {
        return both(sunk(level, 0), both(both(swarmHigh(level, 294, 236, 258, 24), swarmHigh(level, 318, 236, 258, 30)), batHigh(level, 340, 218, 258, 36)));
    }

    /** The moment he leaves the second stand: the third root has just sunk, and the two swarms and the bat before the rest are up. */
    static BooleanSupplier secondWave(Level level) {
        return both(sunk(level, 2), both(both(swarmHigh(level, 820, 236, 258, 30), swarmHigh(level, 846, 236, 258, 40)), batHigh(level, 862, 218, 258, 52)));
    }

    /** Over the first pit, then on without a stop. */
    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).jump(PIT_A_AT, PIT_A_TARGET).walkTo(1262); }

    static List<LanceRoot> roots(Level level) { return ForestVergeDenRoute.all(level, LanceRoot.class); }
}
