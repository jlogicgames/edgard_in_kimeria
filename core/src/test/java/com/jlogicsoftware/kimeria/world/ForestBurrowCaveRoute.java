package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;

/**
 * The learned way through {@code forest-burrow-cave}, the snails' stair (#960, #1103): hop the three ledges (take-offs at body-centre x 70, 188
 * and 320), each from a place where nothing reaches him and when the flyers over the next one let him, then either drop past the end of the
 * third ledge to the floor behind the first floor snail, hop over the second, the bat and the swarm there and the rock step, wait under the
 * last ledge for the swarm and leave, or go on over the fourth, fifth and sixth ledges for the page and drop to the exit from the last one.
 *
 * <p>Every threatening flyer's round is 232 frames (or half of it), so the cave keeps one beat and a wait is a look at one flyer, not at four.
 */
final class ForestBurrowCaveRoute {
    static final float[] AT = {70, 188, 320, 606, 774};
    /** Timed actions of the escape: five take-offs and four waits. */
    static final int TIMED = 9;
    /** Where he stands (body centre, room x) on the first, the second and the third ledge and behind the rock step: clear of every flyer. */
    private static final float ON_FIRST = 122, ON_SECOND = 314, ON_THIRD = 460, BEHIND_THE_STEP = 826;

    private ForestBurrowCaveRoute() {}

    /** Floor to the third ledge (the stair); the first hop starts from the entrance. */
    private static CaveHero stair(Level level, int delay, int[] shifts) {
        Flyer swarm = Flyer.of(level, MosquitoSwarm.class, 281), bat = Flyer.of(level, Bat.class, 346);
        return new CaveHero(level, delay, shifts)
            .walkTo(60).jump(AT[0], 115, 240)
            .walkTo(ON_FIRST - 2).walkBackTo(ON_FIRST).waitFor(() -> swarm.rising() ? swarm.y() > 116 : swarm.y() >= 142).jump(AT[1], 265, 176)
            .walkTo(ON_SECOND).waitFor(() -> bat.sinking() && bat.y() >= 132 && bat.y() <= 148).jump(AT[2], 413, 112)
            .walkTo(ON_THIRD);
    }

    /** Off the third ledge, down behind the floor snail, and to the exit. */
    static CaveHero out(Level level, int delay, int[] shifts) {
        Flyer bat = Flyer.of(level, Bat.class, 604), swarm = Flyer.of(level, MosquitoSwarm.class, 850);
        return stair(level, delay, shifts)
            .waitFor(() -> bat.rising() && bat.y() <= 263 && bat.y() >= 240)
            .walkTo(470).then((hh, held, pressed) -> {
                if (hh.ground() && hh.stepFrames() > 3) return true;
                held.add(Input.Keys.D);
                return false;
            })
            .jump(AT[3], 690).jumpAgainst(AT[4], 825)
            .walkTo(BEHIND_THE_STEP).waitFor(() -> swarm.y() <= (swarm.rising() ? 262 : 250))
            .walkTo(930);
    }

    /** The stair, then the three far ledges (a sword blow for the snail on the fourth) and the page, down to the exit. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        return stair(level, delay, shifts)
            .walkTo(464).jump(464, 558, 176).walkTo(558).swing().stand(30)
            .walkTo(606).jump(608, 719, 240)
            .walkTo(766).jump(768, 842, 176).walkTo(930);
    }

    /** The floor walker: right all the way. */
    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(930); }
}
