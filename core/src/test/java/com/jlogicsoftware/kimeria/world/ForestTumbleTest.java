package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-tumble} of forest-3: two rolling trunks and the bat (#954, #975, D244), and the portal of its cave (#960).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestTumbleTest extends Forest3RouteHero {

    private static final float TUMBLE = RoomEdge.x("forest-3", "forest-tumble"), FLIT_TOP = 220, FLIT_LOW = 290;

    /** The tumble hero: {@code first}, {@code second} he hides from each trunk; {@code bat} he looks at the bat before he goes under it. */
    private Hero tumbleHero(Level start, boolean first, boolean second, boolean bat) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> in = l -> !bat || flyer.isDefeated() || watch.in(.05f, 50, FLIT_TOP, FLIT_LOW) < 256 && watch.in(.3f, 50, FLIT_TOP, FLIT_LOW) < 258;
        Predicate<Level> up = l -> !bat || flyer.isDefeated() || watch.in(0, 50, FLIT_TOP, FLIT_LOW) < 262 && watch.in(.2f, 50, FLIT_TOP, FLIT_LOW) < 258;
        Predicate<Level> send = l -> !bat || flyer.isDefeated() || watch.in(.8f, 50, FLIT_TOP, FLIT_LOW) < 250 && watch.in(1.2f, 50, FLIT_TOP, FLIT_LOW) < 250;
        Step none = (l, me) -> true;
        Hero route = script(walkTo(TUMBLE + 146), hop(TUMBLE + 152, TUMBLE + 214), send(a), cover(0, a, first, hide(TUMBLE + 176, 0)), first ? rolledPast(a, TUMBLE + 176) : none, first ? out(TUMBLE + 268) : none,
            hop(TUMBLE + 270, TUMBLE + 336), hop(TUMBLE + 336, TUMBLE + 412), leap(TUMBLE + 568, TUMBLE + 608), walkTo(TUMBLE + 680), waitFor(in), (l, me) -> { walk(true); return me.x > TUMBLE + 690; },
            waitFor(l -> feet(l.player.hitboxBounds()) > 340 && l.player.isOnGround()), out(TUMBLE + 744, up), walkTo(TUMBLE + 784), waitFor(send), send(b), cover(1, b, second, hide(TUMBLE + 704, 0)),
            second ? rolledPast(b, TUMBLE + 704) : none, second ? out(TUMBLE + 784, up) : none, under(find(start, MosquitoSwarm.class)), hop(TUMBLE + 882, TUMBLE + 1184), walkTo(TUMBLE + 1184));
        // the steps: hop up whatever the walk meets
        float[] last = {Float.NaN};
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-tumble", 0, l -> tumbleHero(l, true, true, true), 81, 110, 144, 200),
            () -> theRunBackFails("forest-tumble", 1, l -> tumbleHero(l, true, true, true), 465, 480, 568, 672));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-tumble", 80), () -> neverClimbed("forest-tumble", 464));
    }

    @Sweep
    @Test void tumbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(16.77f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), false, 19.55f), PIN_MARGIN),
            () -> assertEquals(17.18f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), true, 19.97f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void tumblePassesFromStartZero() {
        assertAll(() -> assertEquals(19.07f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(19.07f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theTumbleKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, true, false)), "no look at the bat"));
    }

    @Test void theTumbleAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-tumble", l -> tumbleHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    private Level tumbleRoom() {
        Level level = room("forest-tumble");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheTumblesRespawnEntersItsPortal() {
        Level level = tumbleRoom();
        for (float x = TUMBLE + 36; x <= TUMBLE + 92; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, TUMBLE + 32, 224, x), "a jump from the respawn ledge at " + x);
        }
    }

    @Test void noJumpOverTheTumblesHollowEntersItsPortal() {
        Level level = tumbleRoom();
        for (float x = TUMBLE + 82; x <= TUMBLE + 172; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, TUMBLE + 88, 304, x), "a jump from the floor at " + x);
        }
    }

    @Test void theTumblesPortalCanBeClimbedToOnPurpose() {
        Level level = tumbleRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, TUMBLE + 42, 224), "two hops up the stacked ledges from the entrance ledge");
    }

    @Test void theTumblesPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = tumbleRoom();
        Rectangle portal = level.roomLayout.decoyNamed("forest-tumble-cave").rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-tumble", TUMBLE + 568, l -> tumbleHero(l, true, true, true), 0, 0),
            () -> unanswered("forest-tumble", TUMBLE + 824, l -> tumbleHero(l, true, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-tumble"); }
}
