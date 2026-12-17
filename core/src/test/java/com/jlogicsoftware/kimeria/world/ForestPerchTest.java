package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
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

    /** The three roots, the three tufts, then the three shelves up to the exit: each jump but the one before the shelves lands within 32 px of the next take-off (D271). */
    private Step perchShelves() {
        return inTurn(leap(PERCH + 1064, PERCH + 1096), leap(PERCH + 1184, PERCH + 1216), hop(PERCH + 1292, PERCH + 1336), hop(PERCH + 1348, PERCH + 1384), hop(PERCH + 1396, PERCH + 1434), walkTo(PERCH + 1462));
    }

    /** Over the first two roots and under the swarm to the lip of the first pit (#1105). */
    private Step toTheEdge(Level start) {
        return inTurn(leap(PERCH + 140, PERCH + 156), under(find(start, MosquitoSwarm.class)), walkTo(PERCH + 300));
    }

    /** Under the pair of swarms on one clock (#1105), which hangs at the end of the magpie's sight: he stands for a shadow ahead as well, with his eye on the swarms. */
    private Step pastThePair(Level start, Predicate<Level> shadow) {
        Step under = inTurn(under(all(start, MosquitoSwarm.class).get(1)), under(all(start, MosquitoSwarm.class).get(2)));
        return (l, me) -> {
            boolean past = under.act(l, me);
            if (shadow.test(l)) h.held.clear();
            return past;
        };
    }

    /** The perch hero: {@code spendA} he spends the cone at the edge, {@code spendB} on the islet, {@code bat} he waits for the bat. */
    private Hero perchHero(Level start, boolean spendA, boolean spendB, boolean bat) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !bat || watch.in(.15f, 50, BAT_TOP, BAT_LOW) < 250 && watch.in(.45f, 50, BAT_TOP, BAT_LOW) < 250;
        Hero route = script(toTheEdge(start), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 340, PERCH + (spendA ? 414 : 500)),
            walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM && high.test(l)), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 580, PERCH + (spendB ? 644 : 740)), walkTo(PERCH + 742, l -> spendB && cones.ahead(l)), hop(PERCH + 742, PERCH + 846, l -> !spendB || !cones.ahead(l)), pastThePair(start, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { cones.look(); watch.see(flyer.getY()); route.act(l, me); };
    }

    /** The hero who runs on to the log and stands there when the shadow shows. */
    private Hero perchStandsOnTheLog(Level start) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Hero route = script(toTheEdge(start), waitFor(l -> bird.state() == Magpie.State.AIM), walkTo(PERCH + 328), waitFor(l -> bird.reloadLeft() > 0 && !cones.ahead(l)), hop(PERCH + 340, PERCH + 414), walkTo(PERCH + 1144));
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
        Hero route = script(toTheEdge(start), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 304 + takeOff, PERCH + 440),
            walkTo(PERCH + 514), cut, walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 544 + takeOff, PERCH + 680), walkTo(PERCH + 742, l -> spendB && cones.ahead(l)), hop(PERCH + 742, PERCH + 846, l -> !spendB || !cones.ahead(l)), pastThePair(start, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { l.ground.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); cones.look(); if (flyer != null) watch.see(flyer.getY()); route.act(l, me); };
    }

    @Test void thePerchAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-perch", l -> perchHero(l, true, true, true));
        assertEquals(9, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void perchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.22f, everyStart("forest-perch", l -> perchHero(l, true, true, true), false, 17.55f), PIN_MARGIN), () -> assertEquals(15.47f, everyStart("forest-perch", l -> perchHero(l, true, true, true), true, 18.72f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void perchPassesFromStartZero() {
        assertAll(() -> assertEquals(14.75f, startZero("forest-perch", l -> perchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.58f, startZero("forest-perch", l -> perchHero(l, true, true, true), true), PIN_MARGIN));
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

    /** Each danger of #1105 not answered (the second of the pair of swarms is passed in one wait with the first and has no case), the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-perch", PERCH + 140, l -> perchHero(l, true, true, true), 0, 0),
            () -> unanswered("forest-perch", PERCH + 232, l -> perchHero(l, true, true, true), 272, 272),
            () -> unanswered("forest-perch", PERCH + 908, l -> perchHero(l, true, true, true), 271, 271),
            () -> unanswered("forest-perch", PERCH + 1064, l -> perchHero(l, true, true, true), 0, 0),
            () -> unanswered("forest-perch", PERCH + 1184, l -> perchHero(l, true, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-perch"); }
}
