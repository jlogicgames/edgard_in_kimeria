package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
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
    static float[] STAND = {150, 330, 490, 548, 674, 868, 1074, 1128};
    /** Take-offs over the four brambles. */
    static float[] AT = {210, 396, 756, 972};
    /** The hero walks on to here after the second zone, past the eyes. */
    static float OUT = 1200;
    /** Where he waits for the second owl's eyes to shut: past the cloud and the flyers, short of its sight (#1108). */
    static final float CROSSED = 740;
    /** Timed actions of the escape. */
    static final int TIMED = 16;
    /** The coin route has one more hop. */
    static final int TIMED_COIN = 17;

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

    /** True in the first 1.2 s of the owl's shut eyes: time enough left to cross under them. */
    static BooleanSupplier eyesEarly(Level level, int index) {
        Owl o = ForestVergeDenRoute.all(level, Owl.class).get(index);
        return () -> o.state() == Owl.State.SHUT && o.stateClock() < 1.2f;
    }

    /** True while the puffball's cloud stays away long enough for him to cross under it: calm now, and the next swell is a second off. */
    static BooleanSupplier cloudStaysCalm(Level level, int index) {
        Puffball p = ForestVergeDenRoute.all(level, Puffball.class).get(index);
        return () -> p.currentPhase() == Puffball.Phase.CALM && p.cycleTime() + 1f + p.swellSeconds() <= p.period() - p.cloudSeconds();
    }

    /** True while the bramble lies at rest and keeps to it for the take-off and the jump over it (the longer warnings move the owl's cycle against its clock, #1108). */
    static BooleanSupplier brambleRests(Level level, int index) {
        Bramble b = ForestVergeDenRoute.all(level, Bramble.class).get(index);
        return () -> { float t = b.cycleTime(); return t + 1.2f < b.period() && b.phaseAt(t) == Bramble.Phase.REST && b.phaseAt(t + 1.2f) == Bramble.Phase.REST; };
    }

    /** A wait on what he sees, moved by the hero's imprecision like every other timed step: the condition holds, then {@code shift} more frames (never earlier). */
    static CaveHero.Custom timedLook(CaveHero hero, BooleanSupplier condition) {
        int late = Math.max(0, hero.takeShift());
        int[] seen = {-1};
        return (me, held, pressed) -> {
            if (seen[0] < 0) {
                if (!condition.getAsBoolean()) return false;
                seen[0] = 0;
            }
            return seen[0]++ >= late;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    /** The same, with a visit to the coin ledge on the way: one more hop, in the dark of the second owl's last cycle. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        BooleanSupplier swarmHigh = Flyer.swarmHigh(level, 704, 234, 258, 8), batHigh = Flyer.batHigh(level, 716, 232, 262, 30);
        BooleanSupplier brambleRests = Flyer.both(brambleRests(level, 3), eyesEarly(level, 1));
        hero.walkTo(STAND[0]).waitFor(cloudEnds(level, 0)).jump(AT[0], STAND[1]).walkTo(STAND[1])
            .waitFor(eyesShut(level, 0)).jump(AT[1], STAND[2]).walkTo(STAND[2])
            .waitFor(cloudEnds(level, 1)).walkTo(STAND[3])
            .waitFor(lanceSinks(level, 0)).walkTo(STAND[4])
            .waitFor(cloudEnds(level, 2)).then(timedLook(hero, Flyer.both(Flyer.both(swarmHigh, batHigh), cloudStaysCalm(level, 2)))).walkTo(CROSSED).then(timedLook(hero, eyesEarly(level, 1))).jump(AT[2], STAND[5]).walkTo(STAND[5])
            .waitFor(eyesShut(level, 1));
        if (coin) {
            // up onto the ledge for the coin, along it and off its right end, down to the floor, then the take-off for the second bramble
            hero.hop(LEDGE).walkTo(LEDGE_END).then((me, held, pressed) -> me.ground()).then(timedLook(hero, brambleRests)).jump(AT[3], STAND[6]);
        } else hero.walkTo(AT[3] - 24).then(timedLook(hero, brambleRests)).jump(AT[3], STAND[6]);
        hero.walkTo(STAND[6])
            .waitFor(cloudEnds(level, 3)).walkTo(STAND[7])
            .waitFor(lanceSinks(level, 1)).then(timedLook(hero, eyesEarly(level, 1))).walkTo(OUT).walkTo(1262);
        return hero;
    }

    /** Where he lands on the ledge (the coin lies at 900) and where he leaves it: its right end is at 932 and his body is 14 px wide. */
    static final float LEDGE = 900, LEDGE_END = 942;

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
