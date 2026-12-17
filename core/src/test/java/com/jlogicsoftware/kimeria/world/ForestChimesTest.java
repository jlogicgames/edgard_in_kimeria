package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-chimes} of forest-3: two rolling trunks, the hive and the swarm (#975, D271, D272).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestChimesTest extends Forest3RouteHero {

    private static final float CHIMES = RoomEdge.x("forest-3", "forest-chimes"), SWARM_TOP = 236, SWARM_LOW = 268;

    /** The chimes hero: he sends the first trunk while the hive's clock is between {@code from} and {@code to}, the second as the swarm rises ({@code rises}) or sinks; {@code hide1}, {@code hide2} he hides from each. */
    private Hero chimesHero(Level start, float from, float to, boolean hide1, boolean rises, boolean hide2) {
        Sword sword = new Sword();
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        HangingHive hive = find(start, HangingHive.class);
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch watch = new Watch();
        Step none = (l, me) -> true;
        Predicate<Level> dry = l -> hive.cycleTime() > .3f && hive.cycleTime() < hive.period() - hive.curtainSeconds() - .2f;
        float past = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS) + 1.65f; // from the line to the trunk's passing over the hollow
        Predicate<Level> low = l -> watch.now() > 244 && watch.in(.35f, 25, SWARM_TOP, SWARM_LOW) > 248;
        Predicate<Level> sends = l -> fled == 1 ? watch.in(.5f, 25, SWARM_TOP, SWARM_LOW) > 254 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) > 254 : rises ? watch.in(.7f, 25, SWARM_TOP, SWARM_LOW) < 260 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) < 260 : watch.way() > 0 && watch.now() > 254 && watch.now() < 266;
        Predicate<Level> up = l -> !rises || watch.now() < 252 && watch.in(.3f, 25, SWARM_TOP, SWARM_LOW) < 252;
        Hero route = script(walkTo(CHIMES + 100), hop(CHIMES + 106, CHIMES + 200, dry), walkTo(CHIMES + 200), waitFor(l -> hive.cycleTime() > from && hive.cycleTime() < to), send(a), cover(0, a, hide1, hide(CHIMES + 128, 0)), hide1 ? rolledPast(a, CHIMES + 128) : none, hide1 ? out(CHIMES + 188) : none,
            climb(CHIMES + 272, CHIMES + 336, CHIMES + 415, l -> false), drop(CHIMES + 400), hop(CHIMES + 432, CHIMES + 536, low), walkTo(CHIMES + 536), waitFor(sends), send(b), cover(1, b, hide2, hide(CHIMES + 464, 0)),
            hide2 ? rolledPast(b, CHIMES + 464) : none, hide2 ? out(CHIMES + 548, up) : none, hop(CHIMES + 564, CHIMES + 1000), hop(CHIMES + 654, CHIMES + 1000), hop(CHIMES + 744, CHIMES + 1000), leap(CHIMES + 920, CHIMES + 952), walkTo(CHIMES + 1360));
        return (l, me) -> { watch.see(cloud.getY()); route.act(l, me); if (right(me) > CHIMES + 736) sword.answer(l, me); };
    }

    @Test void theChimesAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void chimesIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(14.62f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false, 19.27f), PIN_MARGIN),
            () -> assertEquals(15.45f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true, 19.82f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void chimesPassesFromStartZero() {
        assertAll(() -> assertEquals(19.27f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(19.27f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theChimesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, 1.8f, 2.6f, true, true, true)), "the first trunk sent just before the rain"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, false, true)), "the second trunk sent as the swarm sinks, no look on the way out"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, false)), "no hiding from the second trunk"));
    }

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-chimes", 0, l -> chimesHero(l, .1f, 1.25f, true, true, true), 49, 70, 96, 160),
            () -> theRunBackFails("forest-chimes", 1, l -> chimesHero(l, .1f, 1.25f, true, true, true), 401, 416, 432, 500, 530));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-chimes", 48), () -> neverClimbed("forest-chimes", 400));
    }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-chimes", CHIMES + 920, l -> chimesHero(l, .1f, 1.25f, true, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-chimes"); }

    /** What a death costs him late in the room (D105): the roots on the ledge. */
    @Sweep
    @Test void theLateDeathsComeAtTheCardsTimes() {
        lateDeath("forest-chimes", CHIMES + 920, l -> chimesHero(l, .1f, 1.25f, true, true, true), 18.43f, 18.43f);
    }
}
