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
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-sieve --

    private static final float SIEVE = RoomEdge.x("forest-2", "forest-sieve"), CLOUD_TOP = 176, CLOUD_LOW = 240;

    /** The sieve hero: {@code swarm} he takes off only when the swarm will be high, {@code stops} he lands short of the root and stands until it is up. */
    private Hero sieveHero(Level start, boolean swarm, boolean stops) {
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Beetle beetle = find(start, Beetle.class);
        java.util.List<ThornTrap> roots = all(start, ThornTrap.class);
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
            waitFor(l -> !stops || roots.stream().filter(t -> t.getX() < SIEVE + 420).allMatch(t -> t.phase() == ThornTrap.Phase.ARMED)), stops ? hop(SIEVE + 352, SIEVE + 500) : walkTo(SIEVE + 500), overBeetle,
            hop(SIEVE + 534, SIEVE + 610), leap(SIEVE + 672, SIEVE + 704), overLow(swarm(start, SIEVE + 936)), over(SIEVE + 1124, SIEVE + 1086, SIEVE + 1200, l -> true), walkTo(SIEVE + 1312));
        return (l, me) -> { watch.see(cloud.position.y); route.act(l, me); };
    }

    @Sweep
    @Test void sieveIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.45f, everyStart("forest-sieve", l -> sieveHero(l, true, true), false, 17.47f), PIN_MARGIN), () -> assertEquals(10.85f, everyStart("forest-sieve", l -> sieveHero(l, true, true), true, 17.47f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void sievePassesFromStartZero() {
        assertAll(() -> assertEquals(13.12f, startZero("forest-sieve", l -> sieveHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(13.52f, startZero("forest-sieve", l -> sieveHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theSieveKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertTrue(goodOfSample("forest-sieve", l -> sieveHero(l, false, true)) < SAMPLE / 3, "no look at the swarm"),
            () -> passesFrom("forest-sieve", "no stop at the three roots", l -> sieveHero(l, true, false), 0, 0));
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the leap over the last three roots, the jump over the low swarm, the
     *  jump over the false fungus; in both settings of the longer-warnings assist, the swarms flying as shipped. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-sieve", SIEVE + 672, l -> sieveHero(l, true, true), 0, 0),
            () -> unanswered("forest-sieve", SIEVE + 936, l -> sieveHero(l, true, true), 0, 0),
            () -> unanswered("forest-sieve", SIEVE + 1124, l -> sieveHero(l, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route without its answer to the last roots, the low swarm or the fungus dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-sieve", SIEVE + 672, l -> sieveHero(l, true, true), 8.33f, 10.33f),
            () -> lateDeath("forest-sieve", SIEVE + 936, l -> sieveHero(l, true, true), 10.65f, 12.78f),
            () -> lateDeath("forest-sieve", SIEVE + 1124, l -> sieveHero(l, true, true), 11.88f, 16.22f));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-sieve"); }
}
