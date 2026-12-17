package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-noose} of forest-4: the snares, the hive, the two leg-holds and the bat (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestNooseTest extends Forest4RouteHero {

    /** The noose hero: {@code hive} waits for the hive's calm before the pit, {@code jaws} stands for the jaws to shut, {@code batWatch} lands clear of the bat. */
    private Hero nooseHero(Level start, boolean hive, boolean jaws, boolean batWatch) {
        float B = start.ground.bounds().x;
        HangingHive nest = find(start, HangingHive.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        List<LegHold> holds = new ArrayList<>();
        for (var o : start.objects) if (o instanceof LegHold t) holds.add(t);
        Predicate<Level> calm = l -> { float c = nest.cycleTime(); return nest.currentPhase() == HangingHive.Phase.CALM && c < nest.period() - nest.curtainSeconds() - nest.warningSeconds() - 1.5f; };
        Predicate<Level> clear = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 1000, B + 1064); if (x > B + 1022 && x < B + 1062) return false; } return true; };
        Hero route = script(hop(B + 194, B + 256), walkTo(B + 394), hop(B + 396, B + 470, calm), hive ? hop(B + 478, B + 534) : walkTo(B + 534), hop(B + 536, B + 600), hop(B + 612, B + 642),
            walkTo(B + 672), waitFor(l -> !jaws || holds.get(0).phase() == LegHold.Phase.SHUT), walkTo(B + 722),
            hop(B + 746, B + 800), walkTo(B + 822), waitFor(l -> !jaws || holds.get(1).phase() == LegHold.Phase.SHUT), walkTo(B + 872),
            walkTo(B + 992), batWatch ? hop(B + 994, B + 1060, clear) : walkTo(B + 1060), hop(B + 1068, B + 1146), walkTo(B + 1220));
        return (l, me) -> { watch.see(flyer.getX()); route.act(l, me); };
    }

    @Sweep
    @Test void nooseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.32f, everyStart("forest-noose", l -> nooseHero(l, true, true, true), false, 17.95f, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.15f, everyStart("forest-noose", l -> nooseHero(l, true, true, true), true, 19.37f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "noose: required jumps"),
            () -> assertEquals(4, lastFacts[1], "noose: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void noosePassesFromStartZero() {
        assertAll(() -> assertEquals(14.35f, startZero("forest-noose", l -> nooseHero(l, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.55f, startZero("forest-noose", l -> nooseHero(l, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void nooseKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, false, true, true)), "walked into the snare under the hive"),
            () -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, true, false, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, true, true, false)), "no look at the bat"));
    }
}
