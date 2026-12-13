package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;

/**
 * The learned way through {@code forest-burrow-cave}, the snails' stair (#960): hop the three ledges (take-offs at body-centre x 70, 181
 * and 337), then either drop past the end of the third ledge to the floor behind the first floor snail and walk out past the second, or go on over the
 * fourth, fifth and sixth ledges for the page and drop to the exit from the last one. The hop windows are 93, 57 and 54 px, and over 90 px for the floor hops.
 */
final class ForestBurrowCaveRoute {
    static final float[] AT = {70, 181, 337, 596, 774};
    /** Timed actions of the escape: five take-offs. */
    static final int TIMED = 5;

    private ForestBurrowCaveRoute() {}

    /** Floor to the third ledge (the stair); the first hop starts from the entrance. */
    private static CaveHero stair(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(60).jump(AT[0], 115, 240)
            .walkBackTo(120).jump(AT[1], 265, 176)
            .walkBackTo(268).jump(AT[2], 413, 112);
    }

    /** Off the third ledge, down behind the floor snail, and to the exit. */
    static CaveHero out(Level level, int delay, int[] shifts) {
        return stair(level, delay, shifts)
            .walkTo(470).then((hh, held, pressed) -> {
                if (hh.ground() && hh.stepFrames() > 3) return true;
                held.add(Input.Keys.D);
                return false;
            })
            .jump(AT[3], 690).jump(AT[4], 825)
            .walkTo(930);
    }

    /** The stair, then the three far ledges (a sword blow for the snail on the fourth) and the page, down to the exit. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        return stair(level, delay, shifts)
            .walkTo(464).jump(464, 558, 176).walkTo(558).swing().stand(30)
            .walkTo(606).jump(608, 719, 240)
            .walkTo(766).jump(768, 842, 176).walkTo(858)
            .walkTo(930);
    }

    /** The floor walker: right all the way. */
    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(930); }
}
