package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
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
        assertEquals(3, j[1], "the chain of required jumps beside a threat (D271): the false fungus, the two steps");
    }

    // -- forest-verge --

    private static final float VERGE = RoomEdge.x("forest-2", "forest-verge"), CLOUD_LO = VERGE + 460, CLOUD_HI = VERGE + 530, HOLD = Float.MAX_VALUE;

    /** The verge hero: {@code draws} he draws the first stone from outside the swarm's line, {@code hops} he jumps the swarm, {@code calm} he waits for the lance root, {@code second} he draws the second stone from the lip. He holds right through every jump of the mound (#999). */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = swarm(start, CLOUD_LO);
        LanceRoot root = find(start, LanceRoot.class);
        Watch watch = new Watch();
        FallingStone[] stones = new FallingStone[2];
        for (var o : start.objects) if (o instanceof FallingStone s) stones[s.shardBounds().x < VERGE + 692 ? 0 : 1] = s;
        Predicate<Level> away = l -> watch.in(.1f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI) > VERGE + 472;
        Step draw = (l, me) -> {
            if (!draws || stones[0].isSpent()) return true;
            if (!stones[0].shadowVisible()) walk(right(me) < VERGE + 444 || away.test(l));
            else if (right(me) > VERGE + 444) walk(false);
            return false;
        };
        Predicate<Level> opens = l -> { float at = watch.in(.3f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI), land = watch.in(.88f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI); return at < VERGE + 506 && land < VERGE + 506; };
        Step clear = waitFor(l -> !calm || root.currentPhase() == LanceRoot.Phase.CALM);
        Hero route = script(
            over(VERGE + 128, VERGE + 90, VERGE + 204, l -> true), // the false fungus (#1105, D303)
            hop(VERGE + 212, HOLD), hop(VERGE + 320, HOLD), // the two steps of the entrance (#974, #999): each its own jump, the key held in the air
            draw, walkTo(VERGE + 452), hops ? hop(VERGE + 452, draws ? VERGE + 560 : VERGE + 1384, opens) : walkTo(VERGE + 560),
            calm ? walkTo(VERGE + 576) : walkTo(VERGE + 560), clear,
            hop(VERGE + 632, VERGE + 728), leap(VERGE + 960, VERGE + 960), // the tuft of #1105 (D303)
            hop(VERGE + 1060, VERGE + 1164, l -> !second || stones[1].isSpent()), walkTo(VERGE + 1312));
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void vergeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.80f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), false, 16.42f), PIN_MARGIN), () -> assertEquals(13.63f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), true, 17.23f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void vergePassesFromStartZero() {
        assertAll(() -> assertEquals(13.07f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(13.65f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), true), PIN_MARGIN));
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
            () -> lateDeath("forest-verge", VERGE + 960, l -> vergeHero(l, true, true, true, true), 9.20f, 12.50f));
    }

    /** #999 (D271): the first step of the entrance mound (x 256-368, 16 px) is wider than a running jump carries, so a hero who holds right and jumps at its foot lands on it and not on
     *  the second step or beyond, whatever the take-off in the 96 px before the foot, from rest and from a run, the jump key held through the flight or let go at once. */
    @Test void aRunningJumpAtTheMoundsFootLandsOnTheFirstStep() {
        Level level = room("forest-verge");
        float foot = VERGE + 256, second = VERGE + 368, farthest = 0;
        int landings = 0;
        for (float takeOff = foot - 96; takeOff <= foot; takeOff += 1) for (boolean run : new boolean[]{false, true}) for (boolean held : new boolean[]{false, true}) {
            level.resetCurrentRoom(fresh());
            level.player.position.set((run ? takeOff - 40 : takeOff) - HeroBody.RIGHT, 304 - HeroBody.FEET);
            level.player.velocity().setZero();
            boolean jumped = false;
            for (int f = 0; f < 200; f++) {
                h.held.clear(); h.pressed.clear();
                h.held.add(Input.Keys.D);
                if (!jumped && level.player.hitboxBounds().x + level.player.hitboxBounds().width >= takeOff) { jumped = true; h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                else if (jumped && held && f < 190) h.held.add(Input.Keys.J);
                level.update(STEP);
                var body = level.player.hitboxBounds();
                if (jumped && !level.player.isOnGround()) continue;
                if (jumped && f > 5) {
                    float front = body.x + body.width, feet = body.y + body.height;
                    farthest = Math.max(farthest, front);
                    landings++;
                    assertTrue(feet == 288 || feet == 304, "landed on the first step or short of it, feet " + feet + " from a take-off at " + takeOff + (run ? " running" : " from rest"));
                    assertTrue(front < second, "front " + front + " short of the second step at " + second + " from a take-off at " + takeOff);
                    break;
                }
            }
        }
        assertEquals(97 * 4, landings, "every take-off landed");
        System.out.println("PROBE the farthest front of a jump at the mound's foot: " + (farthest - VERGE) + ", the second step at " + (second - VERGE));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-verge"); }

    /** Every take-off from the entrance to the steps (x 28 to 452), with a running start from the respawn; since #1105 (D303) the false fungus at x 128 stands
     *  in that stretch and a take-off in its zone is the fungus's death, not a way to the portal, so the take-offs past it run from beyond its zone (x 220). */
    @Test void noRunningJumpFromTheVergesRespawnEntersItsPortal() {
        Level level = room("forest-verge");
        for (float x = VERGE + 28; x <= VERGE + 452; x += 2) {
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
