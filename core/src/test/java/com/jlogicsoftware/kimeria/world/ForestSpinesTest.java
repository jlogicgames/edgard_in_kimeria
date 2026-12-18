package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-spines} of forest-4: the two hedgehogs, the swarm and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestSpinesTest extends Forest4RouteHero {

    /** The spines hero: {@code strike} strikes the hedgehogs soft (else walks on); {@code hopA} hops the first hedgehog under the swarm instead of striking it; {@code mob} strikes the yellow mob. */
    private Hero spinesHero(Level start, boolean strike, boolean hopA, boolean mob) {
        float B = start.ground.bounds().x;
        List<Hedgehog> pigs = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Hedgehog g) pigs.add(g);
        Sword sword = new Sword();
        MosquitoSwarm cloud = all(start, MosquitoSwarm.class).stream().filter(m -> m.isVertical).findFirst().orElseThrow();
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Step first = hopA ? hop(B + 606, B + 720) : strike ? strikeSoft(pigs.get(0), B + 612) : walkTo(B + 726);
        Hero route = script(hop(B + 66, B + 156), hop(B + 166, B + 250), walkTo(B + 350, sinking), hop(B + 354, B + 468), hop(B + 490, B + 604), first, walkTo(B + 726), hop(B + 730, B + 816),
            strike ? strikeSoft(pigs.get(1), B + 858) : walkTo(B + 996), walkTo(B + 998), hop(B + 1002, B + 1090), hop(B + 1092, B + 1186), hop(B + 1190, B + 1262), walkTo(B + 1381));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); if (mob && right(me) > B + 1226) sword.answer(l, me); };
    }

    @Sweep
    @Test void spinesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(16.22f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), false, 17.87f, 7, 3), PIN_MARGIN),
            () -> assertEquals(17.05f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), true, 18.20f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "spines: required jumps"),
            () -> assertEquals(3, lastFacts[1], "spines: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void spinesPassesFromStartZero() {
        assertAll(() -> assertEquals(16.23f, startZero("forest-spines", l -> spinesHero(l, true, false, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(17.07f, startZero("forest-spines", l -> spinesHero(l, true, false, true), true, 7, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void spinesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, false, false, true)), "walked on into the hedgehogs"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, true, true)), "hopped the first hedgehog under the swarm"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, false, false)), "no swing at the yellow mob"));
    }
}
