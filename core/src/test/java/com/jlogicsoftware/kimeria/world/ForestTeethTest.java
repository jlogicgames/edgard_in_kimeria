package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-teeth} of forest-3: two bats, two leg-holds and the stone (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestTeethTest extends Forest3RouteHero {

    private static final float TEETH = RoomEdge.x("forest-3", "forest-teeth"), LOW_LEFT = 264, LOW_RIGHT = 304, HIGH_TOP = 196, HIGH_LOW = 256;

    /** Waits where he stands for the bat that comes from the right, and cuts it down. */
    private Step cutBat(Bat bat) {
        int[] rest = {0};
        return (l, me) -> {
            if (bat.isDefeated()) return true;
            if (rest[0]-- <= 0 && bat.hitboxBounds().x - right(me) < 30) { h.pressed.add(Input.Keys.K); rest[0] = 36; }
            return false;
        };
    }

    /** Runs to {@code takeOff} (right edge) and jumps there: the step behind it steers him in the air. */
    private Step off(float takeOff) {
        return (l, me) -> {
            walk(true);
            if (right(me) < takeOff || !l.player.isOnGround()) return false;
            jump();
            return true;
        };
    }

    /** The teeth hero: {@code cut} he cuts the low bat, {@code jaws} he waits for the first jaws to shut, {@code early} for the second across the pit, {@code stands} on them until the stone has landed, {@code look} at the second bat. */
    private Hero teethHero(Level start, boolean cut, boolean jaws, boolean early, boolean stands, boolean look) {
        Sword sword = new Sword();
        List<LegHold> teeth = all(start, LegHold.class);
        List<Bat> bats = all(start, Bat.class);
        FallingStone stone = find(start, FallingStone.class);
        Watch low = new Watch(), high = new Watch();
        Step none = (l, me) -> true;
        Predicate<Level> far = l -> !cut || low.in(.65f, 50, TEETH + LOW_LEFT, TEETH + LOW_RIGHT) > TEETH + 278 && low.in(.95f, 50, TEETH + LOW_LEFT, TEETH + LOW_RIGHT) > TEETH + 276;
        Predicate<Level> under = l -> !look || bats.get(1).isDefeated() || high.in(.24f, 50, HIGH_TOP, HIGH_LOW) > 245 && high.in(.43f, 50, HIGH_TOP, HIGH_LOW) > 236;
        Hero route = script(leap(TEETH + 110, TEETH + 126), hop(TEETH + 206, TEETH + 264, far), cut ? cutBat(bats.get(0)) : none, walkTo(TEETH + 286), waitFor(l -> !jaws || teeth.get(0).phase() == LegHold.Phase.SHUT),
            hop(TEETH + 388, TEETH + 1000), hop(TEETH + 532, early ? TEETH + 592 : TEETH + 1000), waitFor(l -> !early || teeth.get(1).phase() == LegHold.Phase.SHUT), walkTo(TEETH + 660, l -> stands && !stone.isSpent() && right(l.player.hitboxBounds()) > TEETH + 640 ),
            hop(TEETH + 756, TEETH + 838), hop(TEETH + 852, TEETH + 1000, under), walkTo(TEETH + 1054), hop(TEETH + 1062, TEETH + 1128), hop(TEETH + 1142, TEETH + 1200), hop(TEETH + 1214, TEETH + 1272), walkTo(TEETH + 1342));
        return (l, me) -> { low.see(bats.get(0).getX()); high.see(bats.get(1).getY()); route.act(l, me); if (right(me) > TEETH + 918) sword.answer(l, me); };
    }

    @Test void theTeethAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-teeth", l -> teethHero(l, true, true, true, true, true));
        assertEquals(9, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void teethIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(15.25f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), false, 18.53f), PIN_MARGIN),
            () -> assertEquals(16.50f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), true, 19.87f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void teethPassesFromStartZero() {
        assertAll(() -> assertEquals(16.03f, startZero("forest-teeth", l -> teethHero(l, true, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.50f, startZero("forest-teeth", l -> teethHero(l, true, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theTeethKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, false, true, true, true, true)), "the bat not cut"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, false, true, true, true)), "run on into the first jaws"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, false, true, true)), "the second jaws jumped onto open"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, false, true)), "no stand on the shut jaws"),
            () -> assertTrue(goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, true, false)) < SAMPLE / 2, "no look at the second bat"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-teeth"); }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-teeth", TEETH + 110, l -> teethHero(l, true, true, true, true, true), 0, 0));
    }
}
