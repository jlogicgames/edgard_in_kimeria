package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-scar-den}, in the dark (#960): two owls, each watching about 510 px of the floor, their eyes shut
 * for 2.4 s and the lids lifting for 0.4 s before 1.2 s open, and between them puffballs, brambles and lance roots. He moves only while an
 * owl's eyes are shut or lifting; where the eyes will open he must already stand still, on a place the clouds, the arms and the jets leave alone.
 */
final class Forest4ScarDenRoute {
    /** Where he waits (body-centre room x): before the first puffball, under the first owl, between a bramble's post and a puffball, before a lance root. */
    static float[] STAND = {150, 330, 490, 548, 685, 868, 1074, 1128};
    /** Take-offs over the four brambles. */
    static float[] AT = {210, 396, 756, 972};
    /** The hero walks on to here after the second zone, past the eyes. */
    static float OUT = 1200;
    /** Timed actions of the escape. */
    static final int TIMED = 13;
    /** The coin route has one more hop. */
    static final int TIMED_COIN = 14;

    private Forest4ScarDenRoute() {}

    /** The hero reacts to what he has just seen: an event no older than this many seconds counts (two frames: a hero who arrives later waits for the next one). */
    static final float JUST = .04f;

    /** True while the puffball's cloud has only just gone. */
    static BooleanSupplier cloudEnds(Level level, int index) {
        Puffball p = ForestVergeDenRoute.all(level, Puffball.class).get(index);
        return () -> p.currentPhase() == Puffball.Phase.CALM && p.cycleTime() < JUST;
    }

    /** True while the lance root has only just sunk. */
    static BooleanSupplier lanceSinks(Level level, int index) {
        LanceRoot r = ForestVergeDenRoute.all(level, LanceRoot.class).get(index);
        return () -> r.currentPhase() == EmberFissure.Phase.CALM && r.cycleTime() < JUST;
    }

    /** True while the owl's eyes have only just shut. */
    static BooleanSupplier eyesShut(Level level, int index) {
        Owl o = ForestVergeDenRoute.all(level, Owl.class).get(index);
        return () -> o.state() == Owl.State.SHUT && o.stateClock() < JUST;
    }

    static CaveHero out(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    /** The same, with a visit to the ledge under the second owl on the way: one more hop, in the dark of the second owl's last cycle. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(STAND[0]).waitFor(cloudEnds(level, 0)).jump(AT[0], STAND[1]).walkTo(STAND[1])
            .waitFor(eyesShut(level, 0)).jump(AT[1], STAND[2]).walkTo(STAND[2])
            .waitFor(cloudEnds(level, 1)).walkTo(STAND[3])
            .waitFor(lanceSinks(level, 0)).walkTo(640)
            .waitFor(eyesShut(level, 1)).walkTo(STAND[4])
            .waitFor(cloudEnds(level, 2)).jump(AT[2], STAND[5]).walkTo(STAND[5])
            .waitFor(eyesShut(level, 1));
        if (coin) {
            // up onto the ledge for the coin, along it and off its right end, down to the floor, then the take-off for the second bramble
            hero.hop(LEDGE).walkTo(LEDGE_END).then((me, held, pressed) -> me.ground()).jump(AT[3], STAND[6]);
        } else hero.jump(AT[3], STAND[6]);
        hero.walkTo(STAND[6])
            .waitFor(cloudEnds(level, 3)).walkTo(STAND[7])
            .waitFor(lanceSinks(level, 1)).walkTo(OUT).walkTo(1262);
        return hero;
    }

    /** Where he lands on the ledge (the coin lies at 900) and where he leaves it: its right end is at 932 and his body is 14 px wide. */
    static final float LEDGE = 900, LEDGE_END = 942;

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
