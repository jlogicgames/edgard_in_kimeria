package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The answers to the thorns, false fungi and swarms of #1105 that the room tests of forest-2 and forest-3 share: a leap over a group, the way under a swarm
 * that rises and sinks, and the checks that leave one answer out (D302, D303). */
abstract class ThornRouteHero extends RouteHero {
    private final String level;

    ThornRouteHero(String level) { super(level); this.level = level; }

    ThornRouteHero(String level, int runFrames) { super(level, runFrames); this.level = level; }

    /** The level the room tests play. */
    protected final String levelName() { return level; }

    /** From a jump's take-off (the body's right edge) to the kill column of the first thorn of a group of two or three, and from the last thorn's object to the
     * right edge he holds on to in the air: both lie in the middle of what the jump clears. */
    protected static final float THORN_TAKE_OFF = 26, THORN_LAND = 46;

    /** Jumps the thorns whose objects begin at {@code first} to {@code last} (map x) in one leap. */
    protected final Step leap(float first, float last) { return leap(first, last, l -> true); }

    protected final Step leap(float first, float last, Predicate<Level> ready) { return over(first, first - THORN_TAKE_OFF, last + THORN_LAND, ready); }

    /** Jumps the danger whose object begins at {@code at} (map x); when it is the one {@link #leftOut}, he walks on through it. */
    protected final Step over(float at, float takeOff, float landRight, Predicate<Level> ready) { return at == leftOut ? walkTo(landRight) : hop(takeOff, landRight, ready); }

    /** Map x of the danger the hero does not answer: a thorn group, a fungus or a swarm (#1105); none on the route. */
    private float leftOut = Float.NaN;

    /** The route without its answer to the danger at {@code at} passes from {@code plain} of the sampled starts, and from {@code assisted} with the longer warnings. */
    protected final void unanswered(String room, float at, Function<Level, Hero> hero, int plain, int assisted) {
        leftOut = at;
        passesFrom(room, "nothing done about the danger at " + at, hero, plain, assisted);
        leftOut = Float.NaN;
    }

    /** A hero who answers wrongly ({@code how}) passes from {@code plain} of the sampled starts, and from {@code assisted} with the longer warnings. */
    protected final void passesFrom(String room, String how, Function<Level, Hero> hero, int plain, int assisted) {
        int[] good = new int[2];
        for (int i = 0; i < 2; i++) { setLonger(i == 1); good[i] = goodOfSample(room, hero); }
        setLonger(false);
        System.out.println("LEFT " + room + ", " + how + ": " + good[0] + ", " + good[1]);
        assertArrayEquals(new int[]{plain, assisted}, good, room + ": " + how + "; {without, with longer warnings}");
    }

    /** The route without its answer to the danger at {@code at}: he dies of it {@code atOnce} s after setting off when he does so at once, and after at most {@code latest} s from the sampled starts. */
    protected final void lateDeath(String room, float at, Function<Level, Hero> hero, float atOnce, float latest) {
        leftOut = at;
        lateDeath(room, hero, atOnce, latest);
        leftOut = Float.NaN;
    }

    /** The same for a hero who answers wrongly by himself. */
    protected final void lateDeath(String room, Function<Level, Hero> hero, float atOnce, float latest) {
        Level level = h.room(levelName(), room);
        float first = 0, worst = 0;
        for (int d = 0; d < STARTS; d += STRIDE) {
            int[] frames = {0};
            run(level, d, l -> { Hero route = hero.apply(l); return (at, me) -> { frames[0]++; route.act(at, me); }; });
            assertTrue(dead(level), room + ": start " + d + " " + ended);
            worst = Math.max(worst, frames[0] * STEP);
            if (d == 0) first = worst;
        }
        System.out.printf(Locale.ROOT, "LATE %s: %.2f s at once, at most %.2f s%n", room, first, worst);
        assertEquals(atOnce, first, PIN_MARGIN, room + ": the death of a run begun at once");
        assertEquals(latest, worst, PIN_MARGIN, room + ": the latest death");
    }

    /** Several steps as one. */
    protected static Step inTurn(Step... steps) {
        int[] at = {0};
        return (l, me) -> { while (at[0] < steps.length && steps[at[0]].act(l, me)) at[0]++; return at[0] >= steps.length; };
    }

    /** Walks up to the swarm that rises and sinks, waits there until the way under it stays open, and goes under. */
    protected final Step under(MosquitoSwarm swarm) { return under(swarm, l -> true); }

    /** The same, setting off only when {@code ready} says yes too. */
    protected final Step under(MosquitoSwarm swarm, Predicate<Level> ready) {
        if (swarm.getX() == leftOut) return (l, me) -> { walk(true); return me.x > swarm.getX() + MosquitoSwarm.WIDTH; };
        UnderSwarm way = new UnderSwarm(swarm);
        return (l, me) -> {
            way.look();
            if (way.behind(me)) return true;
            if (!way.stands(me, ready.test(l))) walk(true);
            return false;
        };
    }

    /** Where a hero stands short of a low swarm's line, and how far ahead of him (its near edge) it may be, coming towards him, when he jumps it. */
    /** The swarm of the room whose way begins at {@code lo} (world x). */
    protected static MosquitoSwarm swarm(Level level, float lo) {
        for (MosquitoSwarm s : all(level, MosquitoSwarm.class)) if (s.rangeNeg() == lo) return s;
        throw new AssertionError("no swarm from " + lo);
    }

    protected static final float LOW_WAIT = 22, LOW_JUMP_NEAR = 34, LOW_JUMP_FAR = 64;

    /** Walks up to the low swarm that flies level over the floor, waits there until it comes towards him in reach of a jump, and jumps it head on; when its line
     * begins at {@link #leftOut}, he walks on through it. Done once he is past it. */
    protected final Step overLow(MosquitoSwarm swarm) { return overLow(swarm, l -> true); }

    protected final Step overLow(MosquitoSwarm swarm, Predicate<Level> ready) {
        float lo = swarm.rangeNeg(), hi = swarm.rangePos() + MosquitoSwarm.WIDTH;
        if (lo == leftOut) return (l, me) -> { walk(true); return me.x > hi + 8; };
        Watch watch = new Watch();
        boolean[] jumped = {false};
        return (l, me) -> {
            watch.see(swarm.getX());
            if (me.x > hi + 8 && l.player.isOnGround()) return true;
            if (jumped[0]) { walk(true); return false; }
            if (right(me) < lo - LOW_WAIT) { walk(true); return false; }
            float ahead = swarm.getX() - right(me);
            if (l.player.isOnGround() && watch.way() < 0 && ahead >= LOW_JUMP_NEAR && ahead <= LOW_JUMP_FAR && ready.test(l)) { jump(); walk(true); jumped[0] = true; }
            return false;
        };
    }
}
