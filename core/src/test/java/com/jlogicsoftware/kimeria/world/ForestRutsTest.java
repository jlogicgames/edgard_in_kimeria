package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-ruts} of forest-3: two rolling trunks and the lance root (#954, #975, D244), and the portal of its cave (#960).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestRutsTest extends Forest3RouteHero {

    private static final float RUTS = RoomEdge.x("forest-3", "forest-ruts");

    /** The ruts hero: {@code far} he runs on past the near hollow, {@code watch} he sends the second trunk as the root sinks. */
    private Hero rutsHero(Level start, boolean far, boolean hideTwice, boolean watch) { return rutsHero(start, far, hideTwice, watch, 2.9f, 3.15f); }

    private Hero rutsHero(Level start, boolean far, boolean hideTwice, boolean watch, float sendFrom, float sendTo) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        LanceRoot root = find(start, LanceRoot.class);
        Predicate<Level> cross = l -> root.cycleTime() < 2.4f;
        Predicate<Level> sinks = l -> !watch || root.cycleTime() > sendFrom && root.cycleTime() < sendTo;
        Step none = (l, me) -> true;
        return script(walkTo(RUTS + 132), hop(RUTS + 138, RUTS + 200), hop(RUTS + 234, RUTS + 300), send(a), cover(0, a, true, hide(RUTS + (far ? 160 : 256), far ? RUTS + 276 : 0)), rolledPast(a, RUTS + 160), out(RUTS + 236),
            far ? hop(RUTS + 258, RUTS + 380) : none, far ? inTurn(hop(RUTS + 372, RUTS + 452), under(find(start, MosquitoSwarm.class))) : climb(RUTS + 352, RUTS + 440), walkTo(RUTS + 584), hop(RUTS + 586, RUTS + 660, cross), walkTo(RUTS + 680), waitFor(sinks), send(b),
            cover(1, b, hideTwice, hide(RUTS + 608, 0)), hideTwice ? rolledPast(b, RUTS + 608) : none, hideTwice ? out(RUTS + 674) : none, leap(RUTS + 736, RUTS + 768), hop(RUTS + 834, RUTS + 1048), walkTo(RUTS + 1248));
    }

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-ruts", 0, l -> rutsHero(l, true, true, true), 65, 100, 128, 200),
            () -> theRunBackFails("forest-ruts", 1, l -> rutsHero(l, true, true, true), 505, 530, 576, 640));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-ruts", 64), () -> neverClimbed("forest-ruts", 504));
    }

    @Sweep
    @Test void rutsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.33f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), false, 18.83f), PIN_MARGIN),
            () -> assertEquals(16.18f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), true, 19.67f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void rutsPassesFromStartZero() {
        assertAll(() -> assertEquals(15.53f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(19.47f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theRutsKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, false, true, true)), "the near hollow"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, true, true, 1.2f, 1.8f)), "the trunk sent as the root rises"),
            () -> assertTrue(goodOfSample("forest-ruts", l -> rutsHero(l, true, true, false)) < SAMPLE / 2, "no look at the root"));
    }

    @Test void theRutsAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-ruts", l -> rutsHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    private Level rutsRoom() {
        Level level = room("forest-ruts");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheRutsRespawnLedgeEntersItsPortal() {
        Level level = rutsRoom();
        for (float x = RUTS + 34; x <= RUTS + 64; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, RUTS + 32, 224, x), "a jump from the respawn bank at " + x);
        }
    }

    @Test void noJumpFromTheRutsFloorEntersItsPortal() {
        Level level = rutsRoom();
        for (float x = RUTS + 72; x <= RUTS + 168; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, RUTS + 72, 304, x), "a jump from the floor at " + x);
        }
    }

    @Test void theRutsPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = rutsRoom();
        Rectangle portal = level.roomLayout.decoyNamed("forest-ruts-cave").rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    @Test void theRutsPortalCanBeClimbedToOnPurpose() {
        Level level = rutsRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, RUTS + 38, 224), "three hops up the stacked ledges from the entrance bank");
    }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-ruts", RUTS + 476, l -> rutsHero(l, true, true, true), 258, 244),
            () -> unanswered("forest-ruts", RUTS + 736, l -> rutsHero(l, true, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-ruts"); }

    /** What a death costs him late in the room (D105): the roots before the exit. */
    @Sweep
    @Test void theLateDeathsComeAtTheCardsTimes() {
        lateDeath("forest-ruts", RUTS + 736, l -> rutsHero(l, true, true, true), 13.65f, 16.93f);
    }
}
