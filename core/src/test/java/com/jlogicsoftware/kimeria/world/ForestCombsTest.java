package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-combs} of forest-4: the two lifts and the hive, the leg-hold, the floor spider, the stone and the red mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestCombsTest extends Forest4RouteHero {

    /** True while the band of {@code hive} (which falls {@code depth} px to its floor) is clear at its floor and stays so for {@code spare} more seconds: the stream reaches the floor {@code depth / FALL_SPEED} s after it leaves. */
    private static boolean calmFor(HangingHive hive, float depth, float spare) {
        float fall = depth / HangingHive.FALL_SPEED, c = hive.cycleTime();
        return c > fall + .08f && c + spare < hive.period() - hive.curtainSeconds() + fall;
    }

    /** Walks in until the floor spider commits, steps back out of its bite and strikes it in its recovery (Forest1SpiderTest); done when it lies. */
    private Step baitSpider(Spider s) {
        int[] back = {-1}; boolean[] st = {false, false};
        return (l, me) -> {
            if (s.isDefeated()) return !l.player.isSwinging();
            if (s.state() == Spider.State.WINDUP && !st[0]) { st[0] = true; back[0] = 12; }
            if (back[0] > 0) { walk(false); back[0]--; }
            else if (s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE) { }
            else {
                walk(true);
                Rectangle e = s.hitboxBounds();
                if (st[0] && s.state() == Spider.State.RECOVER && e.x >= me.x && e.x - right(me) < 8 && !st[1]) { h.pressed.add(Input.Keys.K); st[1] = true; }
            }
            return false;
        };
    }

    /** The combs hero: {@code wait} he crosses each hive's band only in its calm, {@code jaws} he waits for the leg-hold to shut, {@code bait} he baits and strikes the spider (else walks on), {@code mob} he strikes the red mob, {@code root} (the leading stone) he waits for it to fall. */
    private Hero combsHero(Level start, boolean wait, boolean jaws, boolean bait, boolean mob) { return combsHero(start, wait, jaws, bait, mob, true); }

    private Hero combsHero(Level start, boolean wait, boolean jaws, boolean bait, boolean mob, boolean root) {
        float B = start.ground.bounds().x;
        List<HangingHive> hives = new ArrayList<>();
        for (var o : start.objects) if (o instanceof HangingHive v) hives.add(v);
        LegHold hold = find(start, LegHold.class);
        Spider spider = find(start, Spider.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone st && st.ahead()) lead = st;
        FallingStone leading = lead;
        Sword sword = new Sword();
        Escalator lift1 = start.ground.escalators.get(0), lift2 = start.ground.escalators.get(1);
        Predicate<Level> clear = l -> !wait || calmFor(hives.get(0), 20, .8f);
        Hero route = script(hop(B + 62, B + 108), hop(B + 112, B + 190), ride(lift1, B + 196, B + 263, 288, 240),
            hop(B + 264, B + 328, l -> lift1.getY() <= 240 + 22 && clear.test(l)), hop(B + 334, B + 392), ride(lift2, B + 392, B + 453, 240, 192),
            hop(B + 460, B + 518, l -> lift2.getY() <= 192 + 22), walkTo(B + 554), hop(B + 630, B + 744),
            bait ? baitSpider(spider) : walkTo(B + 744), walkTo(B + 776), waitFor(l -> !jaws || hold.phase() == LegHold.Phase.SHUT), walkTo(B + 841), walkTo(B + 862, l -> root && shards(l, B, B + 1062)), waitFor(l -> !root || leading.isSpent()), walkTo(B + 938), walkTo(B + 1052));
        return (l, me) -> { route.act(l, me); if (mob && right(me) > B + 938) sword.answer(l, me); };
    }

    @Sweep
    @Test void combsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.52f, everyStart("forest-combs", l -> combsHero(l, true, true, true, true), false, 19.38f, 7, 5), PIN_MARGIN),
            () -> assertEquals(15.18f, everyStart("forest-combs", l -> combsHero(l, true, true, true, true), true, 19.97f, 7, 5), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "combs: required jumps"),
            () -> assertEquals(5, lastFacts[1], "combs: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void combsPassesFromStartZero() {
        assertAll(() -> assertEquals(16.40f, startZero("forest-combs", l -> combsHero(l, true, true, true, true), false, 7, 5), PIN_MARGIN),
            () -> assertEquals(17.07f, startZero("forest-combs", l -> combsHero(l, true, true, true, true), true, 7, 5), PIN_MARGIN));
    }

    @Sweep
    @Test void combsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> { int good = goodOfSample("forest-combs", l -> combsHero(l, false, true, true, true)); assertTrue(good < SAMPLE * 3 / 4, "hopped off the lifts under the hives with no look: it passes " + good + " of " + SAMPLE); },
            () -> { int good = goodOfSample("forest-combs", l -> combsHero(l, true, false, true, true)); assertTrue(good < SAMPLE * 3 / 4, "no wait for the jaws: a rhythm obstacle, it passes " + good + " of " + SAMPLE); },
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, false, true)), "walked on into the spider"),
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, true, false)), "no swing at the red mob"),
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, true, true, false)), "walked on under the leading stone"));
    }
}
