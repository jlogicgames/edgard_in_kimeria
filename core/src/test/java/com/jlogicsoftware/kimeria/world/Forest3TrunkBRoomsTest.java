package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.JumpChains;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The two rolling-trunk rooms of forest-3 that #975 reworked for the jump rule (D271) and the shape rule (D272): {@code forest-chimes}
 * (shape ledges) and {@code forest-brow} (descent). A scripted hero who looks before he acts passes each with no charge whenever he sets
 * off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of those starts must pass, in the room's own time,
 * with both settings of the longer-warnings assist. The wrong answers die, from every fourth of those starts ({@link #SAMPLE}); running back
 * from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3TrunkBRoomsTest extends Forest3RouteHero {

    // -- the rolling trunk --

    // -- forest-chimes --

    private static final float CHIMES = RoomEdge.x("forest-3", "forest-chimes"), SWARM_TOP = 236, SWARM_LOW = 268;

    /** The chimes hero: he sends the first trunk while the hive's clock is between {@code from} and {@code to}, the second as the swarm rises ({@code rises}) or sinks; {@code hide1}, {@code hide2} he hides from each. */
    private Hero chimesHero(Level start, float from, float to, boolean hide1, boolean rises, boolean hide2) {
        Sword sword = new Sword();
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        HangingHive hive = find(start, HangingHive.class);
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch watch = new Watch();
        Step none = (l, me) -> true;
        Predicate<Level> dry = l -> hive.cycleTime() > .3f && hive.cycleTime() < hive.period() - hive.curtainSeconds() - .2f;
        float past = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS) + 1.65f; // from the line to the trunk's passing over the hollow
        Predicate<Level> low = l -> watch.now() > 244 && watch.in(.35f, 25, SWARM_TOP, SWARM_LOW) > 248;
        Predicate<Level> sends = l -> fled == 1 ? watch.in(.5f, 25, SWARM_TOP, SWARM_LOW) > 254 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) > 254 : rises ? watch.in(.7f, 25, SWARM_TOP, SWARM_LOW) < 260 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) < 260 : watch.way() > 0 && watch.now() > 254 && watch.now() < 266;
        Predicate<Level> up = l -> !rises || watch.now() < 252 && watch.in(.3f, 25, SWARM_TOP, SWARM_LOW) < 252;
        Hero route = script(walkTo(CHIMES + 100), hop(CHIMES + 106, CHIMES + 200, dry), walkTo(CHIMES + 200), waitFor(l -> hive.cycleTime() > from && hive.cycleTime() < to), send(a), cover(0, a, hide1, hide(CHIMES + 128, 0)), hide1 ? rolledPast(a, CHIMES + 128) : none, hide1 ? out(CHIMES + 188) : none,
            climb(CHIMES + 272, CHIMES + 336, CHIMES + 415, l -> false), drop(CHIMES + 400), hop(CHIMES + 432, CHIMES + 536, low), walkTo(CHIMES + 536), waitFor(sends), send(b), cover(1, b, hide2, hide(CHIMES + 464, 0)),
            hide2 ? rolledPast(b, CHIMES + 464) : none, hide2 ? out(CHIMES + 548, up) : none, hop(CHIMES + 564, CHIMES + 1000), hop(CHIMES + 654, CHIMES + 1000), hop(CHIMES + 744, CHIMES + 1000), walkTo(CHIMES + 1200));
        return (l, me) -> { watch.see(cloud.getY()); route.act(l, me); if (right(me) > CHIMES + 736) sword.answer(l, me); };
    }

    // -- forest-brow --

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

    // -- the assertions --

    // -- tests: forest-chimes --

    @Test void theChimesAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void chimesIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.40f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false, 17.97f), PIN_MARGIN),
            () -> assertEquals(14.18f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true, 18.52f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void chimesPassesFromStartZero() {
        assertAll(() -> assertEquals(17.97f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(17.97f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theChimesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, 1.8f, 2.6f, true, true, true)), "the first trunk sent just before the rain"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, false, true)), "the second trunk sent as the swarm sinks, no look on the way out"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, false)), "no hiding from the second trunk"));
    }

    // -- tests: both rooms --

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-chimes", 0, l -> chimesHero(l, .1f, 1.25f, true, true, true), 49, 70, 96, 160),
            () -> theRunBackFails("forest-chimes", 1, l -> chimesHero(l, .1f, 1.25f, true, true, true), 401, 416, 432, 500, 530),
            () -> theRunBackFails("forest-brow", 0, l -> browHero(l, true, true, true, true, 0, 0), 49, 75, 97, 165),
            () -> theRunBackFails("forest-brow", 1, l -> browHero(l, true, true, true, true, 0, 0), 481, 500, 528, 600));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-chimes", 48), () -> neverClimbed("forest-chimes", 400), () -> neverClimbed("forest-brow", 48), () -> neverClimbed("forest-brow", 480));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-chimes", "forest-brow"); }

    // -- tests: forest-brow --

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

}
