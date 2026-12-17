package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-brow} of forest-3, its last room: two rolling trunks, the magpie and the hedgehog (#975, D271, D272).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestBrowTest extends Forest3RouteHero {

    private static final float BROW = RoomEdge.x("forest-3", "forest-brow") - 48;

    /** The brow hero: {@code spend} he spends the cone before he sends the first trunk, {@code stomp} he stomps the hedgehog before he sends the second; {@code first}, {@code second} he hides from each trunk; {@code over1}, {@code over2} px he runs on past each line before he turns. */
    private Hero browHero(Level start, boolean spend, boolean stomp, boolean first, boolean second, float over1, float over2) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        Magpie bird = find(start, Magpie.class);
        Hedgehog ball = find(start, Hedgehog.class);
        Cones cones = new Cones(start);
        Step none = (l, me) -> true;
        boolean longer = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS) > TrapWarnings.DEFAULT_WARNING_SECONDS; // the cone then lands behind a hero who keeps climbing (D220)
        Predicate<Level> halt = l -> (cones.ahead(l) || bird.burstActive()) && bird.spotX() - right(l.player.hitboxBounds()) < 36;
        Predicate<Level> clear = l -> !cones.shadow() && !bird.burstActive();   // a leap is longer than the look ahead: nothing may come down while he is in the air
        Step landed = (l, me) -> { if (me.x > BROW + 220) { walk(false); return false; } return clear.test(l); };   // at the hollow's lip he lets the cone come down
        Step shortOfIt = (l, me) -> {   // with the assist the cone comes down between him and the hollow: he runs up to the place and no farther until it has burst
            if (me.x <= BROW + 200) return true;
            if (clear.test(l) || me.x < bird.spotX() || me.x - bird.spotX() > 30) walk(false);
            return false;
        };
        Step stompIt = stomp ? (l, me) -> { if (ball.isDefeated()) return true; if (me.x < BROW + 626) walk(true); return false; } : none;
        Hero route = script(walkTo(BROW + 144), hop(BROW + 152, BROW + 1032), spend ? climb(BROW + 304, BROW + 363, BROW + 364, l -> false) : none, waitFor(l -> !spend || bird.state() == Magpie.State.AIM), spend ? spend(bird) : none,
            (l, me) -> { if (a.phase() != RollingTrunk.Phase.REST) return true; if (right(me) > BROW + 284 && l.player.isOnGround()) jump(); walk(true); return false; }, over1 > 0 ? climb(BROW + 304, a.triggerX() + 7 + over1, a.triggerX() + 8 + over1, l -> false) : none, first && spend ? longer ? shortOfIt : landed : none, cover(0, a, first, hide(BROW + 176, 0)), first ? rolledPast(a, BROW + 176) : none, first ? out(BROW + 250) : none,
            walkTo(BROW + 284, halt), waitFor(l -> !cones.ahead(l)), climb(BROW + 296, BROW + 384, BROW + 575, l -> !longer && cones.ahead(l)), walkTo(BROW + 532, l -> !longer && halt.test(l)), stomp ? none : drop(BROW + 560), stomp ? none : walkTo(BROW + 612, halt), waitFor(l -> stomp || ball.state() == Hedgehog.State.UNROLL && !cones.shadow()), stompIt, stomp ? none : hop(BROW + 616, BROW + 674), walkTo(BROW + 684, halt), (l, me) -> { if (b.phase() != RollingTrunk.Phase.REST) return true; if (!halt.test(l)) walk(true); return false; }, over2 > 0 ? walkTo(b.triggerX() + 7 + over2) : none,
            cover(1, b, second, hide(BROW + 640, 0)), second ? rolledPast(b, BROW + 640) : none, second ? out(BROW + 722) : none, hop(BROW + 734, BROW + 1032, l -> !halt.test(l)), hop(BROW + 844, BROW + 892, l -> !halt.test(l)), leap(BROW + 960, BROW + 992, clear), walkTo(BROW + 1372, halt));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    @Test void theBrowAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-brow", l -> browHero(l, true, true, true, true, 0, 0));
        assertEquals(8, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void browIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(19.22f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false, 19.22f), PIN_MARGIN),
            () -> assertEquals(17.88f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true, 17.88f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void browPassesFromStartZero() {
        assertAll(() -> assertEquals(19.22f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false), PIN_MARGIN),
            () -> assertEquals(17.88f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, false, true, true, true, over, 0)), "the cone not spent, the turn " + over + " px past the line"); } },
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, false, true, true, 0, over)), "the hedgehog not stomped, the turn " + over + " px past the line"); } },
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, false, true, 0, 0)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, true, false, 0, 0)), "no hiding from the second trunk"));
    }

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-brow", 0, l -> browHero(l, true, true, true, true, 0, 0), 49, 75, 97, 165),
            () -> theRunBackFails("forest-brow", 1, l -> browHero(l, true, true, true, true, 0, 0), 513, 532, 560, 632));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-brow", 48), () -> neverClimbed("forest-brow", 512));
    }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-brow", BROW + 960, l -> browHero(l, true, true, true, true, 0, 0), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-brow"); }

    /** What a death costs him late in the room (D105): the roots on the ledge. */
    @Sweep
    @Test void theLateDeathsComeAtTheCardsTimes() {
        lateDeath("forest-brow", BROW + 960, l -> browHero(l, true, true, true, true, 0, 0), 17.22f, 17.22f);
    }
}
