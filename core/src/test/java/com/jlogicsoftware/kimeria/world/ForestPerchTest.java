package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-perch} of forest-3: the magpie over two pits, the bat and the shelves to the exit (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestPerchTest extends Forest3RouteHero {

    private static final float PERCH = RoomEdge.x("forest-3", "forest-perch"), BAT_TOP = 240, BAT_LOW = 288;

    /** The second root, then the three shelves up to the exit: each jump lands within 32 px of the next take-off (D271). */
    private Step perchShelves() {
        Step[] steps = {hop(PERCH + 900, PERCH + 972), hop(PERCH + 1020, PERCH + 1064), hop(PERCH + 1076, PERCH + 1112), hop(PERCH + 1124, PERCH + 1162), walkTo(PERCH + 1190)};
        int[] at = {0};
        return (l, me) -> { while (at[0] < steps.length && steps[at[0]].act(l, me)) at[0]++; return at[0] >= steps.length; };
    }

    /** The perch hero: {@code spendA} he spends the cone at the edge, {@code spendB} on the islet, {@code bat} he waits for the bat. */
    private Hero perchHero(Level start, boolean spendA, boolean spendB, boolean bat) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !bat || watch.in(.15f, 50, BAT_TOP, BAT_LOW) < 250 && watch.in(.45f, 50, BAT_TOP, BAT_LOW) < 250;
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 340, PERCH + (spendA ? 414 : 500)),
            walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM && high.test(l)), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 580, PERCH + (spendB ? 644 : 740)), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 890, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { cones.look(); watch.see(flyer.getY()); route.act(l, me); };
    }

    /** The hero who runs on to the log and stands there when the shadow shows. */
    private Hero perchStandsOnTheLog(Level start) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), walkTo(PERCH + 328), waitFor(l -> bird.reloadLeft() > 0 && !cones.ahead(l)), hop(PERCH + 340, PERCH + 414), walkTo(PERCH + 1000));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /**
     * The perch with both logs gone, as they are on a collection return (D26): each pit is one full jump, taken in the bird's reload, the bat cut down first. {@code spend} false leaves the cone out.
     */
    private Hero perchWithoutLogs(Level start, float takeOff, boolean spendA, boolean spendB) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        int[] rest = {0};
        Step cut = (l, me) -> {
            if (!spendB || flyer == null || flyer.isDefeated()) return true;
            if (rest[0]-- <= 0 && watch.in(.2f, 50, BAT_TOP, BAT_LOW) > 262) { h.pressed.add(Input.Keys.K); rest[0] = 50; }
            return false;
        };
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 304 + takeOff, PERCH + 440),
            walkTo(PERCH + 514), cut, walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 544 + takeOff, PERCH + 680), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 890, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { l.ground.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); cones.look(); if (flyer != null) watch.see(flyer.getY()); route.act(l, me); };
    }

    @Test void thePerchAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-perch", l -> perchHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void perchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.15f, everyStart("forest-perch", l -> perchHero(l, true, true, true), false, 13.98f), PIN_MARGIN), () -> assertEquals(13.40f, everyStart("forest-perch", l -> perchHero(l, true, true, true), true, 15.23f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void perchPassesFromStartZero() {
        assertAll(() -> assertEquals(12.90f, startZero("forest-perch", l -> perchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(13.73f, startZero("forest-perch", l -> perchHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void thePerchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-perch", l -> perchHero(l, false, true, true)), "the cone not spent at the edge"),
            () -> assertEquals(0, goodOfSample("forest-perch", this::perchStandsOnTheLog), "the stop on the log"),
            () -> assertEquals(0, goodOfSample("forest-perch", l -> perchHero(l, true, false, true)), "the cone not spent on the islet"),
            () -> assertTrue(goodOfSample("forest-perch", l -> perchHero(l, true, true, false)) < SAMPLE / 2, "no look at the bat"),
            () -> { for (float off : new float[]{4, 8, 12}) { assertEquals(0, goodOfSample("forest-perch", l -> perchWithoutLogs(l, off, false, true)), "the first pit cleared at one jump, the cone not spent"); assertEquals(0, goodOfSample("forest-perch", l -> perchWithoutLogs(l, off, true, false)), "the second pit cleared at one jump, the cone not spent"); } });
    }

    /** D26: a secured log stays fallen when the healer sends him back, and the room has to let him by all the same: each pit is a jump. */
    @Test void thePerchIsPassedWithItsLogsGone() {
        assertEquals(SAMPLE, goodOfSample("forest-perch", l -> perchWithoutLogs(l, 10, true, true)));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-perch"); }
}
