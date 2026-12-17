package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-sieve}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestSieveTest extends Forest2RouteHero {
    @Test void sieveAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-sieve", l -> sieveHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-sieve --

    private static final float SIEVE = RoomEdge.x("forest-2", "forest-sieve"), CLOUD_TOP = 176, CLOUD_LOW = 240;

    /** The sieve hero: {@code swarm} he takes off only when the swarm will be high, {@code stops} he lands short of the root and stands until it is up. */
    private Hero sieveHero(Level start, boolean swarm, boolean stops) {
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Beetle beetle = find(start, Beetle.class);
        ThornTrap root = find(start, ThornTrap.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !swarm || watch.in(.45f, MosquitoSwarm.SPEED, CLOUD_TOP, CLOUD_LOW) <= 186 && watch.in(.8f, MosquitoSwarm.SPEED, CLOUD_TOP, CLOUD_LOW) <= 186;
        Step overBeetle = (l, me) -> {
            if (right(me) >= SIEVE + 530 && l.player.isOnGround()) return true;
            float gap = beetle.hitboxBounds().x - right(me);
            if (l.player.isOnGround() && !beetle.isRemoved() && gap > 0 && gap < 40 && right(me) < SIEVE + 440) jump();
            walk(true);
            return false;
        };
        Hero route = script(
            hop(SIEVE + 246, SIEVE + 356, high),
            waitFor(l -> !stops || root.phase() == ThornTrap.Phase.ARMED), stops ? hop(SIEVE + 352, SIEVE + 500) : walkTo(SIEVE + 500), overBeetle,
            hop(SIEVE + 534, SIEVE + 610), hop(SIEVE + 630, SIEVE + 760), walkTo(SIEVE + 928));
        return (l, me) -> { watch.see(cloud.position.y); route.act(l, me); };
    }

    @Sweep
    @Test void sieveIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(7.33f, everyStart("forest-sieve", l -> sieveHero(l, true, true), false, 12.02f), PIN_MARGIN), () -> assertEquals(7.73f, everyStart("forest-sieve", l -> sieveHero(l, true, true), true, 12.42f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void sievePassesFromStartZero() {
        assertAll(() -> assertEquals(10.00f, startZero("forest-sieve", l -> sieveHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(10.40f, startZero("forest-sieve", l -> sieveHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theSieveKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertTrue(goodOfSample("forest-sieve", l -> sieveHero(l, false, true)) < SAMPLE / 3, "no look at the swarm"),
            () -> assertEquals(0, goodOfSample("forest-sieve", l -> sieveHero(l, true, false)), "no stop at the root"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-sieve"); }
}
