package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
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
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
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
 * The two rolling-trunk rooms of #975 that this class reworks, forest-tumble and forest-ruts (D271 jumps, D272 shapes). Same machinery as Forest3NewRoomsTest:  A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3TrunkARoomsTest extends Forest3RouteHero {

    // -- the rolling trunk --

    // -- forest-tumble --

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
            hop(TUMBLE + 270, TUMBLE + 336), hop(TUMBLE + 336, TUMBLE + 440), hop(TUMBLE + 525, TUMBLE + 952), walkTo(TUMBLE + 648), waitFor(in), (l, me) -> { walk(true); return me.x > TUMBLE + 658; },
            waitFor(l -> feet(l.player.hitboxBounds()) > 340 && l.player.isOnGround()), out(TUMBLE + 712, up), walkTo(TUMBLE + 752), waitFor(send), send(b), cover(1, b, second, hide(TUMBLE + 672, 0)),
            second ? rolledPast(b, TUMBLE + 672) : none, second ? out(TUMBLE + 752, up) : none, hop(TUMBLE + 850, TUMBLE + 1152), walkTo(TUMBLE + 1152));
        // the steps: hop up whatever the walk meets
        float[] last = {Float.NaN};
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    // -- forest-ruts --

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
            far ? hop(RUTS + 258, RUTS + 380) : none, far ? hop(RUTS + 372, RUTS + 470) : climb(RUTS + 352, RUTS + 440), walkTo(RUTS + 584), hop(RUTS + 586, RUTS + 660, cross), walkTo(RUTS + 680), waitFor(sinks), send(b),
            cover(1, b, hideTwice, hide(RUTS + 608, 0)), hideTwice ? rolledPast(b, RUTS + 608) : none, hideTwice ? out(RUTS + 674) : none, hop(RUTS + 786, RUTS + 1000), walkTo(RUTS + 1200));
    }

    // -- the assertions --

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-tumble", 0, l -> tumbleHero(l, true, true, true), 81, 110, 144, 200),
            () -> theRunBackFails("forest-tumble", 1, l -> tumbleHero(l, true, true, true), 465, 480, 600, 640),
            () -> theRunBackFails("forest-ruts", 0, l -> rutsHero(l, true, true, true), 65, 100, 128, 200),
            () -> theRunBackFails("forest-ruts", 1, l -> rutsHero(l, true, true, true), 505, 530, 576, 640));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-tumble", 80), () -> neverClimbed("forest-tumble", 464), () -> neverClimbed("forest-ruts", 64), () -> neverClimbed("forest-ruts", 504));
    }

    // @@TESTS@@

    // -- forest-tumble --

    @Sweep
    @Test void tumbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.82f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), false, 18.60f), PIN_MARGIN),
            () -> assertEquals(16.23f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), true, 19.02f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void tumblePassesFromStartZero() {
        assertAll(() -> assertEquals(18.55f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.55f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), true), PIN_MARGIN));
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

    // -- forest-ruts --

    @Sweep
    @Test void rutsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.33f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), false, 17.60f), PIN_MARGIN),
            () -> assertEquals(15.17f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), true, 18.43f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void rutsPassesFromStartZero() {
        assertAll(() -> assertEquals(14.78f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.20f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), true), PIN_MARGIN));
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
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-tumble", "forest-ruts"); }

}
