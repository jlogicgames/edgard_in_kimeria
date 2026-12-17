package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-midges} of forest-4: the two swarms, the snares, the snail and the leg-hold (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestMidgesTest extends Forest4RouteHero {

    /** The midges hero: {@code sinkWatch} he jumps the first loop only while the sinking swarm is low, {@code sweepWatch} he lands clear of the low swarm, {@code loops} he jumps the loops (else he walks into them). */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops) { return midgesHero(start, sinkWatch, sweepWatch, loops, true); }

    /** As above; without {@code sweepJump} he walks into the low swarm. */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops, boolean sweepJump) { return midgesHero(start, sinkWatch, sweepWatch, loops, sweepJump, true); }

    /** As above; without {@code jaws} he does not wait for the jaws to shut. */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops, boolean sweepJump, boolean jaws) {
        float B = start.ground.bounds().x;
        List<MosquitoSwarm> swarms = new ArrayList<>();
        for (var o : start.objects) if (o instanceof MosquitoSwarm m) swarms.add(m);
        MosquitoSwarm sinking = swarms.get(0), sweeping = swarms.get(1);
        Snail snail = find(start, Snail.class);
        Watch sink = new Watch(), sweep = new Watch();
        Predicate<Level> low = l -> { if (!sinkWatch) return true; for (float t = .25f; t <= .75f; t += .05f) if (sink.in(t, MosquitoSwarm.SPEED, 184, 256) < 232) return false; return true; };
        Predicate<Level> clear = l -> { if (!sweepWatch) return true; for (float t = .6f; t <= 1.0f; t += .05f) if (sweep.in(t, MosquitoSwarm.SPEED, B + 820, B + 836) > B + 838) return false; return true; };
        LegHold jawsAt = find(start, LegHold.class);
        Hero route = script(walkTo(B + 92), hop(B + 92, B + 182), walkTo(B + 262), loops ? hop(B + 262, B + 352, low) : walkTo(B + 330), hop(B + 356, B + 446), loops ? hop(B + 448, B + 538) : walkTo(B + 538),
            killSnail(snail, B + 770), sweepJump ? hop(B + 806, B + 896, clear) : walkTo(B + 896), walkTo(B + 940), loops ? hop(B + 940, B + 1030) : walkTo(B + 1030), walkTo(B + 1084), hop(B + 1084, B + 1170),
            walkTo(B + 1204), waitFor(l -> !jaws || jawsAt.phase() == LegHold.Phase.SHUT), walkTo(B + 1285));
        return (l, me) -> { sink.see(sinking.position.y); sweep.see(sweeping.position.x); route.act(l, me); };
    }

    @Sweep
    @Test void midgesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, false)), "walked into the loops (the first under the sinking swarm)"),
            () -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, true, false)), "walked into the low swarm"),
            () -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, true, true, false)), "no wait for the jaws"),
            () -> { int good = goodOfSample("forest-midges", l -> midgesHero(l, false, true, true)); assertTrue(good < SAMPLE * 3 / 4, "no look at the sinking swarm: it passes " + good + " of " + SAMPLE); });
    }

    @Sweep
    @Test void midgesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.77f, everyStart("forest-midges", l -> midgesHero(l, true, true, true), false, 17.07f, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.60f, everyStart("forest-midges", l -> midgesHero(l, true, true, true), true, 17.90f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "midges: required jumps"),
            () -> assertEquals(3, lastFacts[1], "midges: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void midgesPassesFromStartZero() {
        assertAll(() -> assertEquals(12.77f, startZero("forest-midges", l -> midgesHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.60f, startZero("forest-midges", l -> midgesHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }
}
