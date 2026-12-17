package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-weir}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWeirTest extends Forest2RouteHero {
    @Test void weirAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-weir", l -> weirHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-weir --

    private static final float WEIR = RoomEdge.x("forest-2", "forest-weir"), SWARM_LO = WEIR + 268, SWARM_HI = WEIR + 332, SHARDS = WEIR + 360;

    /** The weir hero: {@code swarm} he jumps off the step only when the swarm leaves him a place to land, {@code stone} he stops short of the shards. */
    private Hero weirHero(Level start, boolean swarm, boolean stone) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch watch = new Watch();
        Predicate<Level> clear = l -> !swarm || watch.in(.75f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 316 && watch.in(1.7f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 316;
        Hero route = script(
            hop(WEIR + 92, WEIR + 116), walkTo(WEIR + 190), hop(swarm ? WEIR + 254 : WEIR + 190, stone ? SHARDS - 5 : WEIR + 1000, clear),
            walkTo(WEIR + 474, l -> stone && shards(l, WEIR, WEIR + 1000)), hop(WEIR + 474, WEIR + 500),
            hop(WEIR + 700, WEIR + 812), hop(WEIR + 814, WEIR + 848), walkTo(WEIR + 856)); // the two steps before the exit (#974): step A is 112 px, no jump from the floor reaches B
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void weirIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.40f, everyStart("forest-weir", l -> weirHero(l, true, true), false, 11.43f), PIN_MARGIN), () -> assertEquals(8.82f, everyStart("forest-weir", l -> weirHero(l, true, true), true, 11.85f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void weirPassesFromStartZero() {
        assertAll(() -> assertEquals(8.42f, startZero("forest-weir", l -> weirHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(8.83f, startZero("forest-weir", l -> weirHero(l, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theWeirKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-weir", l -> weirHero(l, true, false)), "no stop for the stone"),
            () -> assertTrue(goodOfSample("forest-weir", l -> weirHero(l, false, true)) < SAMPLE / 4, "a stop for the stone, with no look at the swarm"),
            () -> assertEquals(0, goodOfSample("forest-weir", l -> script(hop(WEIR + 92, WEIR + 116), walkTo(WEIR + 880, level -> shards(level, WEIR, WEIR + 1000)))), "the stone waited out on foot: the swarm crawls on to the one who stands"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-weir"); }
}
