package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-pale} of forest-4: the two brambles, the lance root and the bat (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestPaleTest extends Forest4RouteHero {

    /** True when the arm lies at rest (harmless, before its grow) for the next {@code seconds}, {@code from} seconds from now. */
    private static boolean armRests(Bramble arm, float from, float seconds) {
        float t = (arm.cycleTime() + from) % arm.period();
        return t + seconds < arm.period() - Bramble.RETRACT_SECONDS - arm.hold() - Bramble.GROW_SECONDS;
    }

    /** The pale hero: {@code arms} he reads both arms before he crosses them; {@code lance} he waits for the lance root; {@code batWatch} he looks at the bat. */
    private Hero paleHero(Level start, boolean arms, boolean lance, boolean batWatch) {
        float B = start.ground.bounds().x;
        List<Bramble> canes = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Bramble r) canes.add(r);
        Bramble a = canes.get(0), b = canes.get(1);
        LanceRoot root = find(start, LanceRoot.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> first = l -> !arms || armRests(a, 0, .8f);
        Predicate<Level> second = l -> !arms || armRests(b, 1.7f, 1.0f);
        Predicate<Level> cross = l -> !arms || armRests(b, 0, 1.0f);
        Predicate<Level> calmRoot = l -> !lance || calm(root, .7f);
        Predicate<Level> clear = l -> { if (!batWatch) return true; for (float t = .25f; t <= .55f; t += .05f) if (watch.in(t, 50, 190, 290) < 262) return false; return true; };
        Hero route = script(walkTo(B + 228), waitFor(first), hop(B + 258, B + 330), walkTo(B + 400), hop(B + 404, B + 470, second), hop(B + 472, B + 540), waitFor(cross), hop(B + 566, B + 662),
            walkTo(B + 842), waitFor(calmRoot), walkTo(B + 912), hop(B + 916, B + 954), hop(B + 954, B + 1034, clear), walkTo(B + 1070));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    @Sweep
    @Test void paleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.47f, everyStart("forest-pale", l -> paleHero(l, true, true, true), false, 17.87f, 6, 3), PIN_MARGIN),
            () -> assertEquals(11.47f, everyStart("forest-pale", l -> paleHero(l, true, true, true), true, 17.87f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "pale: required jumps"),
            () -> assertEquals(3, lastFacts[1], "pale: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void palePassesFromStartZero() {
        assertAll(() -> assertEquals(14.30f, startZero("forest-pale", l -> paleHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.30f, startZero("forest-pale", l -> paleHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void paleKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertTrue(goodOfSample("forest-pale", l -> paleHero(l, false, true, true)) < SAMPLE / 3, "no look at the arms (a rhythm obstacle)"),
            () -> assertEquals(0, goodOfSample("forest-pale", l -> paleHero(l, true, false, true)), "no wait for the lance root"),
            () -> assertTrue(goodOfSample("forest-pale", l -> paleHero(l, true, true, false)) < SAMPLE / 2, "no look at the bat (a rhythm obstacle)"));
    }
}
