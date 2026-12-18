package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-watch} of forest-4: the two owls, the leg-holds, the snares and the slab that hides him from both (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWatchTest extends Forest4RouteHero {

    /** The watch hero: {@code look} he moves in the dark of the owl that sees him and rests under the slab that hides him from both. */
    private Hero watchHero(Level start, boolean look, boolean rest) {
        float B = start.ground.bounds().x;
        Owl first = null, second = null;
        for (var o : start.objects) if (o instanceof Owl w) { if (first == null) first = w; else second = w; }
        Owl a = first, b = second;
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Hero route = script(hop(B + 44, B + 116), waitFor(l -> !look || freeTime(a) >= 2.2f), hop(B + 114, B + 222), hop(B + 216, B + 275), walkTo(B + 628, halt),
            waitFor(l -> !look || !rest || freeTime(b) >= 2.4f), hop(B + 671, B + 730), hop(B + 734, B + 842), hop(B + 854, B + 926, l -> !look || freeTime(b) >= 1.2f), walkTo(B + 940, halt), hop(B + 946, B + 1060, l -> !look || freeTime(b) >= .5f), walkTo(B + 1070, halt));
        return route::act;
    }

    @Sweep
    @Test void watchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.43f, everyStart("forest-watch", l -> watchHero(l, true, true), false, 16.42f, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.17f, everyStart("forest-watch", l -> watchHero(l, true, true), true, 17.55f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "watch: required jumps"),
            () -> assertEquals(3, lastFacts[1], "watch: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void watchPassesFromStartZero() {
        assertAll(() -> assertEquals(16.02f, startZero("forest-watch", l -> watchHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.22f, startZero("forest-watch", l -> watchHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Test void watchKillsAHeroWhoDoesNotLook() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-watch", l -> watchHero(l, false, true)), "no look at the owls"),
            () -> assertTrue(goodOfSample("forest-watch", l -> watchHero(l, true, false)) < SAMPLE / 2, "leaves the slab without a look at the second owl (a rhythm obstacle)"));
    }
}
