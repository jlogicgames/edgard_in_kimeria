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
        Step landed = (l, me) -> { if (me.x > BROW + 220) { walk(false); return false; } return !cones.shadow() && !bird.burstActive(); };   // at the hollow's lip he lets the cone come down
        Step stompIt = stomp ? (l, me) -> { if (ball.isDefeated()) return true; if (me.x < BROW + 594) walk(true); return false; } : none;
        Hero route = script(walkTo(BROW + 144), hop(BROW + 152, BROW + 1000), spend ? climb(BROW + 304, BROW + 331, BROW + 332, l -> false) : none, waitFor(l -> !spend || bird.state() == Magpie.State.AIM), spend ? spend(bird) : none,
            (l, me) -> { if (a.phase() != RollingTrunk.Phase.REST) return true; if (right(me) > BROW + 284 && l.player.isOnGround()) jump(); walk(true); return false; }, over1 > 0 ? climb(BROW + 304, a.triggerX() + 7 + over1, a.triggerX() + 8 + over1, l -> false) : none, first && spend ? landed : none, cover(0, a, first, hide(BROW + 176, 0)), first ? rolledPast(a, BROW + 176) : none, first ? out(BROW + 250) : none,
            walkTo(BROW + 284, halt), waitFor(l -> !cones.ahead(l)), climb(BROW + 296, BROW + 384, BROW + 543, l -> !longer && cones.ahead(l)), walkTo(BROW + 500, l -> !longer && halt.test(l)), stomp ? none : drop(BROW + 528), stomp ? none : walkTo(BROW + 580, halt), waitFor(l -> stomp || ball.state() == Hedgehog.State.UNROLL && !cones.shadow()), stompIt, stomp ? none : hop(BROW + 584, BROW + 642), walkTo(BROW + 652, halt), (l, me) -> { if (b.phase() != RollingTrunk.Phase.REST) return true; if (!halt.test(l)) walk(true); return false; }, over2 > 0 ? walkTo(b.triggerX() + 7 + over2) : none,
            cover(1, b, second, hide(BROW + 608, 0)), second ? rolledPast(b, BROW + 608) : none, second ? out(BROW + 690) : none, hop(BROW + 702, BROW + 1000, l -> !halt.test(l)), hop(BROW + 812, BROW + 860, l -> !halt.test(l)), walkTo(BROW + 1100, halt));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    @Test void theBrowAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-brow", l -> browHero(l, true, true, true, true, 0, 0));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void browIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(17.22f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false, 17.22f), PIN_MARGIN),
            () -> assertEquals(15.73f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true, 15.73f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void browPassesFromStartZero() {
        assertAll(() -> assertEquals(17.22f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false), PIN_MARGIN),
            () -> assertEquals(15.73f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true), PIN_MARGIN));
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
            () -> theRunBackFails("forest-brow", 1, l -> browHero(l, true, true, true, true, 0, 0), 481, 500, 528, 600));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-brow", 48), () -> neverClimbed("forest-brow", 480));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-brow"); }
}
