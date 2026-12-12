package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-tumble-cave}, the gap (#960): run the rotten logs without stopping on one (each gives way half a
 * second after it is landed on), stop on the near end of each islet while its stone falls, and go on. Page 4 lies on the high log of the second gap.
 */
final class ForestTumbleCaveRoute {
    /** Take-offs, body-centre room x. */
    static float[] AT = {112, 190, 256, 340, 404, 468, 692, 770, 846};
    /** Timed actions of the escape: twelve take-offs and five waits. */
    static final int TIMED = 17;
    /** The page route has the same timed steps. */
    static final int TIMED_PAGE = 17;

    private ForestTumbleCaveRoute() {}

    static BooleanSupplier spent(Level level, int index) {
        List<FallingStone> stones = ForestVergeDenRoute.all(level, FallingStone.class);
        return () -> stones.get(index).state() == FallingTrap.State.SPENT;
    }

    /** True on the frame the bat is going down through {@code y} (its box top), the moment the hero starts a crossing that meets it low. */
    static BooleanSupplier batGoingDown(Level level, int index, float y) {
        Bat bat = ForestVergeDenRoute.all(level, Bat.class).get(index);
        float[] last = {bat.position.y};
        return () -> {
            boolean down = bat.position.y > last[0] && bat.position.y >= y && bat.position.y < y + 6;
            last[0] = bat.position.y;
            return down;
        };
    }

    /** Where each bat is waited for, box top going down. */
    static float[] BAT = {216, 219, 230};

    /** How far left of a log's middle he steers his landing, px: the near half, where the next take-off has room. */
    static final float LEFT = 7.5f;

    static CaveHero out(Level level, int delay, int[] shifts) {
        float d = LEFT;
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(112).waitFor(batGoingDown(level, 0, BAT[0])).jump(AT[0], 186 - d)
            .jump(AT[1], 250 - d)
            .jump(AT[2], 298)
            .waitFor(spent(level, 0))
            .waitFor(batGoingDown(level, 1, BAT[1])).jump(AT[3], 408 - d)
            .jump(AT[4], 472 - d)
            .jump(AT[5], 532)
            .walkTo(680).jump(AT[6], 752 - d)
            .jump(AT[7], 824 - d)
            .jump(AT[8], 888)
            .waitFor(spent(level, 1))
            .walkTo(940).waitFor(batGoingDown(level, 2, BAT[2])).jump(956, 1008 - d).jump(1012 - d, 1080 - d).jump(1084, 1156).walkTo(1262);
        return hero;
    }

    /** The same to the second islet, then the high log of the second gap for the page, and down over the last log to the floor. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        float d = LEFT;
        hero.walkTo(112).waitFor(batGoingDown(level, 0, BAT[0])).jump(AT[0], 186 - d)
            .jump(AT[1], 250 - d)
            .jump(AT[2], 298)
            .waitFor(spent(level, 0))
            .waitFor(batGoingDown(level, 1, BAT[1])).jump(AT[3], 408 - d)
            .jump(AT[4], 472 - d)
            .jump(AT[5], 532)
            .walkTo(680).jump(AT[6], 752 - d)
            .jump(AT[7], 824 - d)
            .jump(AT[8], 888)
            .waitFor(spent(level, 1))
            .walkTo(944).waitFor(batGoingDown(level, 2, BAT[2])).jump(950, 1026).jump(1030, 1076 - d).jump(1080, 1156).walkTo(1262);
        return hero;
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
