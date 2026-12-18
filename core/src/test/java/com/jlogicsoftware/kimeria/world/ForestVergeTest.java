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
        assertEquals(6, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-verge --

    private static final float VERGE = RoomEdge.x("forest-2", "forest-verge"), CLOUD_LO = VERGE + 364, CLOUD_HI = VERGE + 434;

    /** The verge hero: {@code draws} he draws the first stone from outside the swarm's line, {@code hops} he jumps the swarm, {@code calm} he waits for the lance root, {@code second} he draws the second stone from the lip. */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = swarm(start, CLOUD_LO);
        LanceRoot root = find(start, LanceRoot.class);
        Watch watch = new Watch();
        FallingStone[] stones = new FallingStone[2];
        for (var o : start.objects) if (o instanceof FallingStone s) stones[s.shardBounds().x < VERGE + 692 ? 0 : 1] = s;
        Predicate<Level> away = l -> watch.in(.1f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI) > VERGE + 376;
        Step draw = (l, me) -> {
            if (!draws || stones[0].isSpent()) return true;
            if (!stones[0].shadowVisible()) walk(right(me) < VERGE + 348 || away.test(l));
            else if (right(me) > VERGE + 348) walk(false);
            return false;
        };
        Predicate<Level> opens = l -> { float at = watch.in(.3f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI), land = watch.in(.88f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI); return at < VERGE + 410 && land < VERGE + 410; };
        Step clear = waitFor(l -> !calm || root.currentPhase() == LanceRoot.Phase.CALM);
        Hero route = script(
            over(VERGE + 128, VERGE + 90, VERGE + 204, l -> true), hop(VERGE + 250, VERGE + 282), hop(VERGE + 288, VERGE + 330), // the false fungus (#1105, D303), the two steps of the entrance (#974)
            draw, walkTo(VERGE + 356), hops ? hop(VERGE + 356, draws ? VERGE + 464 : VERGE + 1384, opens) : walkTo(VERGE + 464),
            calm ? walkTo(VERGE + 480) : walkTo(VERGE + 464), clear,
            hop(VERGE + 536, VERGE + 632), walkTo(VERGE + 702), leap(VERGE + 960, VERGE + 960), // the tuft of #1105 (D303)
            hop(VERGE + 1060, VERGE + 1164, l -> !second || stones[1].isSpent()), walkTo(VERGE + 1312));
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void vergeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.00f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), false, 17.53f), PIN_MARGIN), () -> assertEquals(14.83f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), true, 18.37f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void vergePassesFromStartZero() {
        assertAll(() -> assertEquals(14.02f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.35f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theVergeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, false, true, false, true)), "no stop for the first stone"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, false, true, true)), "the swarm not jumped"),
            () -> assertTrue(goodOfSample("forest-verge", l -> vergeHero(l, true, true, false, true)) < SAMPLE / 3, "no look at the root"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, true, true, false)), "no stop for the second stone"));
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the jump over the false fungus, over the tuft;
     *  in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-verge", VERGE + 128, l -> vergeHero(l, true, true, true, true), 0, 0),
            () -> unanswered("forest-verge", VERGE + 960, l -> vergeHero(l, true, true, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves the tuft out dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-verge", VERGE + 960, l -> vergeHero(l, true, true, true, true), 10.13f, 13.63f));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-verge"); }

    /** Every take-off from the entrance to the steps (x 28 to 340), with a running start from the respawn; since #1105 (D303) the false fungus at x 128 stands
     *  in that stretch and a take-off in its zone is the fungus's death, not a way to the portal, so the take-offs past it run from beyond its zone (x 220). */
    @Test void noRunningJumpFromTheVergesRespawnEntersItsPortal() {
        Level level = room("forest-verge");
        for (float x = VERGE + 28; x <= VERGE + 340; x += 2) {
            if (x > VERGE + 110 && x < VERGE + 226) continue;
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, x <= VERGE + 110 ? VERGE + 32 : VERGE + 220, 304, x, true), "a jump at " + x);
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
