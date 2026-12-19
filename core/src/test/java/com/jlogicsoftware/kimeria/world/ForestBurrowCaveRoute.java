package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-burrow-cave}, the tall cave entered at its top (#981, D309).
 */
final class ForestBurrowCaveRoute {
    static final float[] AT = {62, 150, 270, 606, 800};
    static final int TIMED = 9;

    private ForestBurrowCaveRoute() {}

    private static final float BAT = 50 / 60f, SWARM = 25 / 60f;

    /** From the top ledge down the left side to the floor ledge A, each hop when the flyer over it has gone (the rounds are 154 frames). */
    private static CaveHero descent(Level level, int delay, int[] shifts) {
        Flyer swarm = Flyer.of(level, MosquitoSwarm.class, 216), bat = Flyer.of(level, Bat.class, 328);
        return new CaveHero(level, delay, shifts)
            .jump(AT[0], 138, 240)
            .walkBackTo(136).waitFor(swarm.phaseIn(182, 214, SWARM, 34, 36)).jump(AT[1], 250, 336)
            .walkTo(272).waitFor(bat.phaseIn(230, 294, BAT, 20, 22)).jump(AT[2], 360, 416);
    }

    /** Off the ledge A, down on the first snail, along the floor over the bat, the swarm and the second snail, then the rock step and the last two. */
    static CaveHero out(Level level, int delay, int[] shifts) {
        Flyer drop = Flyer.of(level, Bat.class, 440), swarm = Flyer.of(level, MosquitoSwarm.class, 880);
        return descent(level, delay, shifts)
            .walkTo(400).waitFor(drop.phaseIn(324, 388, BAT, 77, 79))
            .walkTo(432).then((hh, held, pressed) -> {
                if (hh.ground() && hh.stepFrames() > 3 && hh.feet() > 470) return true;
                held.add(Input.Keys.D);
                return false;
            })
            .walkTo(AT[3]).jump(AT[3], 740)
            .walkTo(810).waitFor(swarm.phaseIn(416, 448, SWARM, 60, 62)).jumpAgainst(AT[4], 873).walkTo(930);
    }

    /** The climb, the page and the drop: up over the four ledges (a sword blow for the snail on the second), the page on the last, off its end and out. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        Flyer drop = Flyer.of(level, Bat.class, 440), swarm = Flyer.of(level, MosquitoSwarm.class, 880);
        return descent(level, delay, shifts)
            .waitFor(quiet(level, 514)).waitFor(drop.phaseIn(324, 388, BAT, 20, 22)).walkTo(404).jump(404, 495, 352).walkTo(494).swing().stand(30)
            .walkTo(528).jump(534, 625, 288)
            .walkTo(660).jump(660, 755, 224)
            .walkTo(770).waitFor(swarm.phaseIn(416, 448, SWARM, 110, 112)).walkTo(930);
    }

    /**
     * The snail on the ledge over the hero's head has no gob in the air and none coming: it is dead, calm, or reloading with most of the reload left. A hero who
     * looks up at it (one who climbs under its line does) waits for that; the climb takes about a second and its notice and wind-up are longer.
     */
    private static BooleanSupplier quiet(Level level, float x) {
        Snail snail = null;
        for (var o : level.objects) if (o instanceof Snail s && Math.abs(s.position.x - level.ground.bounds().x - x) < 40 && Math.abs(s.position.y - level.ground.bounds().y - 336) < 40) snail = s;
        Snail watched = java.util.Objects.requireNonNull(snail, "no snail over the climb at room x " + x);
        return () -> watched.isDefeated() || !watched.gobActive() && (watched.state() == Snail.State.CRAWL || watched.state() == Snail.State.PAUSE
            || watched.state() == Snail.State.RELOAD && watched.reloadLeft() >= 1.2f);
    }

    /** The floor walker: right all the way. */
    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(930); }
}
