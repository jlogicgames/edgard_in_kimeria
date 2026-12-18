package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.BiFunction;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-nest} of forest-3: the magpies over the pit and the snail (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestNestTest extends Forest3RouteHero {

    private static final float NEST = RoomEdge.x("forest-3", "forest-nest");

    /** A leap over the roots and the step that stops him after it; how far the first bird sees (room x). */
    private static final float LEAP_SECONDS = 1f, SEEN = 572;

    /** The hero who jumps the pit from {@code takeOff} at a run, with no eye for the magpie. */
    private Hero nestLeap(float takeOff) { return script(leap(NEST + 186, NEST + 218), hop(NEST + takeOff, NEST + 1000), walkTo(NEST + 486)); }

    /** The nest hero: {@code stops} he stands while a shadow lies ahead, {@code gob} he hops the gob, {@code root} he waits for the thorn root. */
    private Hero nestHero(Level start, boolean first, boolean second, boolean gob) { return nestHero(start, first, second, gob, 634, 735); }

    private Hero nestHero(Level start, boolean first, boolean second, boolean gob, float takeOff, float land) {
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        ThornTrap root = all(start, ThornTrap.class).stream().filter(t -> t.getX() == NEST + 510).findFirst().orElseThrow();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Cones cones = new Cones(start);
        Predicate<Level> halt = l -> { boolean early = l.player.hitboxBounds().x < NEST + 640; return (early ? first : second) && cones.ahead(l); };
        Predicate<Level> ready = l -> !halt.test(l);
        Magpie bird = cones.magpies.get(0);
        // Before a leap he waits until the first bird has just thrown or has lost him; when it holds its cone and sees him he steps back, so that the cone falls behind him.
        BiFunction<Float, Predicate<Level>, Step> lure = (seconds, safe) -> (l, me) -> {
            if (!first || safe.test(l) && !cones.ahead(l) && (bird.state() == Magpie.State.PLAY || bird.reloadLeft() > seconds)) return true;
            if (bird.state() == Magpie.State.AIM && bird.reloadLeft() <= 0 && right(me) < NEST + SEEN) walk(false);
            return false;
        };
        Step toSnail = (l, me) -> {
            if (right(me) >= NEST + 922) return true;
            if (gob && ScriptedAnswers.gobClose(l, snail)) jump();
            if (!halt.test(l)) walk(true);
            return false;
        };
        Hero route = script(under(cloud), leap(NEST + 186, NEST + 218, ready), walkTo(NEST + 344, halt), lure.apply(.1f, l -> true), hop(NEST + 344, NEST + 430), walkTo(NEST + 486, halt),
            lure.apply(LEAP_SECONDS, l -> root.phase() == ThornTrap.Phase.ARMED), leap(NEST + 510, NEST + 542), walkTo(NEST + takeOff - 4, halt), lure.apply(.1f, l -> true), hop(NEST + takeOff, NEST + land), toSnail,
            hop(NEST + 922, NEST + 944, ready), hop(NEST + 952, NEST + 976, ready), hop(NEST + 984, NEST + 1008, ready), walkTo(NEST + 1120, halt));
        return (l, me) -> {
            cones.look();
            route.act(l, me);
            int side = first && second && h.held.isEmpty() ? cones.sidestep(l) : 0;
            if (side != 0) walk(side > 0);
            sword.answer(l, me);
        };
    }

    @Test void theNestAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-nest", l -> nestHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void nestIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.52f, everyStart("forest-nest", l -> nestHero(l, true, true, true), false, 16.98f), PIN_MARGIN), () -> assertEquals(18.02f, everyStart("forest-nest", l -> nestHero(l, true, true, true), true, 19.48f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void nestPassesFromStartZero() {
        assertAll(() -> assertEquals(15.52f, startZero("forest-nest", l -> nestHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.02f, startZero("forest-nest", l -> nestHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theNestKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, false, true, true)), "no stop for the cone on the lip"),
            () -> { for (int at = 240; at <= 350; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-nest", l -> nestLeap(off)), "the pit jumped at a run from " + off); } },
            () -> { for (int at = 606; at <= 636; at += 6) for (int land = 720; land <= 750; land += 15) { float a = at, b = land; assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, false, true, a, b)), "the gob hopped at a run after the jump from " + a + " to " + b + ": on into the cone"); } },
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, true, false)), "the stop on the snail's line with no hop: the gob"));
    }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-nest", NEST + 112, l -> nestHero(l, true, true, true), 279, 279),
            () -> unanswered("forest-nest", NEST + 186, l -> nestHero(l, true, true, true), 0, 0),
            () -> unanswered("forest-nest", NEST + 510, l -> nestHero(l, true, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-nest"); }
}
