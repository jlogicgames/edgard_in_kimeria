package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-verge}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Its decoy portal takes him to the verge den only when he means it (#960). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestVergeTest extends Forest2CaveRouteHero {
    @Test void vergeAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-verge", l -> vergeHero(l, true, true, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-verge --

    private static final float VERGE = RoomEdge.x("forest-2", "forest-verge"), CLOUD_LO = VERGE + 172, CLOUD_HI = VERGE + 242;

    /** The verge hero: {@code draws} he draws the first stone from outside the swarm's line, {@code hops} he jumps the swarm, {@code calm} he waits for the lance root, {@code second} he draws the second stone from the lip. */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        LanceRoot root = find(start, LanceRoot.class);
        Watch watch = new Watch();
        FallingStone[] stones = new FallingStone[2];
        for (var o : start.objects) if (o instanceof FallingStone s) stones[s.shardBounds().x < VERGE + 500 ? 0 : 1] = s;
        Predicate<Level> away = l -> watch.in(.1f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI) > VERGE + 184;
        Step draw = (l, me) -> {
            if (!draws || stones[0].isSpent()) return true;
            if (!stones[0].shadowVisible()) walk(right(me) < VERGE + 156 || away.test(l));
            else if (right(me) > VERGE + 156) walk(false);
            return false;
        };
        Predicate<Level> opens = l -> { float at = watch.in(.3f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI), land = watch.in(.88f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI); return at < VERGE + 218 && land < VERGE + 218; };
        Step clear = waitFor(l -> !calm || root.currentPhase() == LanceRoot.Phase.CALM);
        Hero route = script(
            hop(VERGE + 58, VERGE + 90), hop(VERGE + 96, VERGE + 138), // the two steps of the entrance (#974)
            draw, walkTo(VERGE + 164), hops ? hop(VERGE + 164, draws ? VERGE + 272 : VERGE + 1000, opens) : walkTo(VERGE + 272),
            calm ? walkTo(VERGE + 288) : walkTo(VERGE + 272), clear,
            hop(VERGE + 344, VERGE + 440), walkTo(VERGE + 510), hop(VERGE + 676, VERGE + 780, l -> !second || stones[1].isSpent()), walkTo(VERGE + 928));
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void vergeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.67f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), false, 14.25f), PIN_MARGIN), () -> assertEquals(11.50f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), true, 15.08f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void vergePassesFromStartZero() {
        assertAll(() -> assertEquals(12.02f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(12.43f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theVergeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, false, true, false, true)), "no stop for the first stone"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, false, true, true)), "the swarm not jumped"),
            () -> assertTrue(goodOfSample("forest-verge", l -> vergeHero(l, true, true, false, true)) < SAMPLE / 3, "no look at the root"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, true, true, false)), "no stop for the second stone"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-verge"); }

    @Test void noRunningJumpFromTheVergesRespawnEntersItsPortal() {
        Level level = room("forest-verge");
        for (float x = VERGE + 28; x <= VERGE + 148; x += 2) {
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, VERGE + 32, 304, x, true), "a jump at " + x);
        }
    }

    @Test void aJumpRightFromTheDensDecoyStartDoesNotGoBackIn() {
        Level level = room("forest-verge");
        assertTrue(level.startAtDecoy(DEN, fresh()));
        level.roomRipple().clear();
        float start = level.player.position.x + HeroBody.CENTRE;
        for (float x = start; x <= start + 20; x += 2) {
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, start, 304, x, true), "a jump at " + x);
        }
    }
}
