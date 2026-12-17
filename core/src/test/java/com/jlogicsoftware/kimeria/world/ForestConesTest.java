package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-cones} of forest-3: two magpies' cones, the deadfall and the spider on its thread (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestConesTest extends Forest3RouteHero {

    private static final float CONES = RoomEdge.x("forest-3", "forest-cones");

    /** The hero who runs, and stands wherever he is when a shadow shows. */
    private Hero conesStops(Level start, boolean vine) {
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !cones.ahead(l);
        Hero route = script(under(find(start, MosquitoSwarm.class)), walkTo(CONES + 285, cones::ahead), vine ? hop(CONES + 285, CONES + 1000) : (l, me) -> true, walkTo(CONES + 412, cones::ahead), leap(CONES + 428, CONES + 476, ok), walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 856, cones::ahead), leap(CONES + 884, CONES + 900, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), hop(CONES + 1218, CONES + 1332, ok), walkTo(CONES + 1358, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /** The hero who spends the first cone and trips the vine, and from there runs and stands wherever he is when a shadow shows. */
    private Hero conesStopsInTheTrench(Level start) {
        List<Magpie> birds = all(start, Magpie.class);
        DeadfallTrap trap = find(start, DeadfallTrap.class);
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !cones.ahead(l);
        Hero route = script(under(find(start, MosquitoSwarm.class)), walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spend(birds.get(0)), walkTo(CONES + 342, cones::ahead),
            waitFor(l -> trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), walkTo(CONES + 412, cones::ahead), leap(CONES + 428, CONES + 476, ok), walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 856, cones::ahead), leap(CONES + 884, CONES + 900, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), hop(CONES + 1218, CONES + 1332, ok), walkTo(CONES + 1358, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /** Steps into the column under the lip, back out of it while the spider drops, and strikes it as it hangs on its thread. */
    private Step meetTheThread(Spider spider, float column, Cones cones) {
        int[] t = {0};
        return (l, me) -> {
            if (spider.isDefeated()) return !l.player.isSwinging();
            if (spider.state() == Spider.State.HANG) {
                if (column - right(me) > 18) { walk(true); t[0] = 0; return false; }
                if (t[0]++ == 0) h.pressed.add(Input.Keys.K);
                else if (t[0] < 3) walk(true);
            } else if (spider.state() == Spider.State.SET) { if (right(me) > column - 26) walk(false); }
            else if (spider.state() != Spider.State.REEL && spider.state() != Spider.State.DROP && spider.state() != Spider.State.DANGLE && right(me) < column + 2 && !cones.ahead(l)) walk(true);
            return false;
        };
    }

    /** The cones hero: {@code spendA}, {@code spendB} he spends each magpie's cone, {@code log} he stops past the vine. */
    private Hero conesHero(Level start, boolean spendA, boolean log, boolean spendB) { return conesHero(start, spendA, log, spendB, false); }

    /** {@code sword}: he meets the spider on its thread with the sword, else he runs past it in the magpie's reload. */
    private Hero conesHero(Level start, boolean spendA, boolean log, boolean spendB, boolean sword) {
        List<Magpie> birds = all(start, Magpie.class);
        DeadfallTrap trap = find(start, DeadfallTrap.class);
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !spendB || !cones.ahead(l);
        Step none = (l, me) -> true;
        Hero route = script(under(find(start, MosquitoSwarm.class)), walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spendA ? spend(birds.get(0)) : none, walkTo(CONES + 342, l -> spendA && cones.ahead(l)),
            waitFor(l -> !log || trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), leap(CONES + 428, CONES + 476, l -> !cones.shadow() && !birds.get(0).burstActive()), walkTo(CONES + 640, l -> spendA && right(l.player.hitboxBounds()) < CONES + 540 && cones.ahead(l)),
            waitFor(l -> !spendB || birds.get(1).state() == Magpie.State.AIM), spendB ? spend(birds.get(1)) : none, sword ? meetTheThread(find(start, Spider.class), CONES + 678, cones) : none, walkTo(CONES + 780, l -> spendB && cones.ahead(l)), hop(CONES + 786, CONES + 860), walkTo(CONES + 856, l -> spendB && cones.ahead(l)), leap(CONES + 884, CONES + 900, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), hop(CONES + 1218, CONES + 1332, ok), walkTo(CONES + 1358, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    @Test void theConesAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-cones", l -> conesHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void conesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.08f, everyStart("forest-cones", l -> conesHero(l, true, true, true), false, 16.55f), PIN_MARGIN), () -> assertEquals(17.57f, everyStart("forest-cones", l -> conesHero(l, true, true, true), true, 19.03f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void conesPassesFromStartZero() {
        assertAll(() -> assertEquals(15.08f, startZero("forest-cones", l -> conesHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(17.57f, startZero("forest-cones", l -> conesHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theConesSpiderIsMetWithTheSwordFromEveryStart() {
        assertAll(() -> assertEquals(15.98f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), false, 17.45f), PIN_MARGIN), () -> assertEquals(18.47f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), true, 19.93f), PIN_MARGIN));
    }

    @Sweep
    @Test void theConesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, false, true, true)), "the first cone not spent"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, true, false, true)), "no stop past the vine"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesStops(l, false)), "stops for every shadow"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesStops(l, true)), "stops for every shadow, jumps the vine"),
            () -> assertEquals(0, goodOfSample("forest-cones", this::conesStopsInTheTrench), "the first two knots answered, then stops for every shadow"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, true, true, false)), "the second cone not spent"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-cones"); }
}
