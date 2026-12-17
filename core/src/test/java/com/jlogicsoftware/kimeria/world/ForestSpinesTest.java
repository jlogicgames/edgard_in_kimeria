package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.ArrayList;
import java.util.List;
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
        Step first = hopA ? hop(B + 286, B + 400) : strike ? strikeSoft(pigs.get(0), B + 292) : walkTo(B + 406);
        Hero route = script(hop(B + 66, B + 156), hop(B + 166, B + 250), first, walkTo(B + 406), hop(B + 410, B + 496),
            strike ? strikeSoft(pigs.get(1), B + 538) : walkTo(B + 676), walkTo(B + 678), hop(B + 682, B + 770), hop(B + 772, B + 866), hop(B + 870, B + 942), walkTo(B + 1061));
        return (l, me) -> { route.act(l, me); if (mob && right(me) > B + 906) sword.answer(l, me); };
    }

    @Sweep
    @Test void spinesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.48f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), false, 14.48f, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.32f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), true, 15.32f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "spines: required jumps"),
            () -> assertEquals(3, lastFacts[1], "spines: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void spinesPassesFromStartZero() {
        assertAll(() -> assertEquals(14.00f, startZero("forest-spines", l -> spinesHero(l, true, false, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.33f, startZero("forest-spines", l -> spinesHero(l, true, false, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void spinesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, false, false, true)), "walked on into the hedgehogs"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, true, true)), "hopped the first hedgehog under the swarm"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, false, false)), "no swing at the yellow mob"));
    }
}
