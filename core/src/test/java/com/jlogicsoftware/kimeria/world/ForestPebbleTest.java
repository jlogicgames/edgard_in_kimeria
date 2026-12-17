package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-pebble} of forest-4: the owl between two falling stones (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestPebbleTest extends Forest4RouteHero {

    /** The pebble hero: {@code look} he moves only in the owl's dark, {@code wait} he waits for the leading stone to land, {@code edge} he stands under the plain stone beside its shards. */
    private Hero pebbleHero(Level start, boolean look, boolean wait, boolean edge) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;
        // stairs outside the sight; the pit, two stones and a root in two spells; the step and the leading stone beyond it
        return script(walkTo(B + 186), hop(B + 186, B + 216), hop(B + 220, B + 250), waitFor(free.apply(2.75f)), hop(B + 252, B + 338), walkTo(B + 530),
            waitFor(free.apply(2.65f)), walkTo(B + 622), hop(B + 622, B + 736), hop(B + 754, wait ? B + 790 : B + 1000), edge ? standAt(B + 862, 70) : walkTo(B + 828),
            waitFor(l -> !wait || leading.isSpent()), walkTo(B + 962), hop(B + 962, B + 1050), walkTo(B + 1090));
    }

    @Sweep
    @Test void pebbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.80f, everyStart("forest-pebble", l -> pebbleHero(l, true, true, false), false, 15.78f, 6, 3), PIN_MARGIN),
            () -> assertEquals(12.20f, everyStart("forest-pebble", l -> pebbleHero(l, true, true, false), true, 16.58f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "pebble: required jumps"),
            () -> assertEquals(3, lastFacts[1], "pebble: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void pebblePassesFromStartZero() {
        assertAll(() -> assertEquals(12.98f, startZero("forest-pebble", l -> pebbleHero(l, true, true, false), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.18f, startZero("forest-pebble", l -> pebbleHero(l, true, true, false), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void pebbleKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, false, true, false)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, true, false, false)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, true, true, true)), "stood under the plain stone beside the shards"));
    }
}
