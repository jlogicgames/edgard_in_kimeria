package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-wake} of forest-4: the owl, the hedgehog, the leg-holds and the bat (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWakeTest extends Forest4RouteHero {

    /** Walks to {@code stand}, waits for the hedgehog to unroll while {@code dark} says the owl's eyes are shut, goes up to it and strikes it once. */
    private Step strikeWake(Hedgehog pig, float stand, Predicate<Level> halt, Predicate<Level> dark) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (pig.isDefeated()) return true;
            float gap = pig.hitboxBounds().x - right(me);
            if (right(me) < stand) { if (!halt.test(l)) walk(true); return false; }
            if (!go[0]) { go[0] = (pig.state() == Hedgehog.State.UNROLL || pig.state() == Hedgehog.State.SNIFF) && dark.test(l); return false; }
            if (gap > 14) { if (!halt.test(l)) walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    /** The dark he needs to walk from his stand out on the far side of the swarm. */
    private static final float UNDER_CLOUD = .6f;

    /** The wake hero: {@code look} he moves in the owl's dark, {@code strike} he strikes the hedgehog soft (else walks on), {@code batWatch} he looks at the bat. */
    private Hero wakeHero(Level start, boolean look, boolean strike, boolean batWatch) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        Hedgehog pig = find(start, Hedgehog.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        List<MosquitoSwarm> clouds = all(start, MosquitoSwarm.class);
        MosquitoSwarm cloud = clouds.get(0).isVertical ? clouds.get(0) : clouds.get(1), low = clouds.get(0).isVertical ? clouds.get(1) : clouds.get(0);
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Predicate<Level> clearBat = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 860, B + 908); if (x > B + 900) return false; } return true; };
        Hero route = script(hop(B + 44, B + 116), waitFor(l -> !look || freeTime(owl) >= 2.2f), hop(B + 114, B + 222), hop(B + 226, B + 285),
            walkTo(B + 366, l -> sinking.test(l) || (beforeCloud(cloud, l) ? look && freeTime(owl) < UNDER_CLOUD : halt.test(l))),
            strike ? strikeWake(pig, B + 544, halt, l -> true) : walkTo(B + 640, halt), walkTo(B + 640, halt), hop(B + 654, B + 742), hop(B + 776, B + 848),
            (batWatch ? hop(B + 850, B + 930, clearBat) : walkTo(B + 930)), hop(B + 934, B + 1042), overSwarm(low, B + 1046, B + 1188), walkTo(B + 1198));
        return (l, me) -> { watch.see(flyer.getX()); sink.see(cloud.position.y); route.act(l, me); };
    }

    @Sweep
    @Test void wakeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.97f, everyStart("forest-wake", l -> wakeHero(l, true, true, true), false, 19.00f, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.05f, everyStart("forest-wake", l -> wakeHero(l, true, true, true), true, 18.70f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "wake: required jumps"),
            () -> assertEquals(3, lastFacts[1], "wake: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void wakePassesFromStartZero() {
        assertAll(() -> assertEquals(17.50f, startZero("forest-wake", l -> wakeHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.18f, startZero("forest-wake", l -> wakeHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void wakeKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertTrue(goodOfSample("forest-wake", l -> wakeHero(l, false, true, true)) < SAMPLE / 20, "no look at the owl (5 of 300 get through the first hops by luck)"),
            () -> assertEquals(0, goodOfSample("forest-wake", l -> wakeHero(l, true, false, true)), "walks on into the hedgehog under the ceiling"),
            () -> assertEquals(0, goodOfSample("forest-wake", l -> wakeHero(l, true, true, false)), "walks into the low bat"));
    }
}
