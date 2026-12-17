package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-hook} of forest-4: the snare and the puffball under the owl, the leading stone and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestHookTest extends Forest4RouteHero {

    /** The hook hero: {@code look} he moves only in the owl's dark, {@code stone} he waits for the leading stone, {@code hops} he jumps the snare and the puffball. */
    private Hero hookHero(Level start, boolean look, boolean stone, boolean hops) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1110);
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 130 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        Hero route = script(walkTo(B + 280, gate), (hops ? hop(B + 288, B + 384, dark(look, HOP)) : walkTo(B + 384)), walkTo(B + 508, halt), hop(B + 508, B + 560, dark(look, HOP)), walkTo(B + 650, halt),
            walkTo(B + 742, l -> stone && shardHalt.test(l)), waitFor(l -> !stone || find(l, FallingStone.class).isSpent()), hop(B + 792, B + 850), hop(B + 872, B + 906), hop(B + 908, B + 938), hop(B + 940, B + 962), walkTo(B + 1100));
        return (l, me) -> { route.act(l, me); if (right(me) > B + 900) sword.answer(l, me); };
    }

    @Sweep
    @Test void hookIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.07f, everyStart("forest-hook", l -> hookHero(l, true, true, true), false, 16.57f, 6, 4), PIN_MARGIN),
            () -> assertEquals(13.48f, everyStart("forest-hook", l -> hookHero(l, true, true, true), true, 17.38f, 6, 4), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "hook: required jumps"),
            () -> assertEquals(4, lastFacts[1], "hook: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void hookPassesFromStartZero() {
        assertAll(() -> assertEquals(15.95f, startZero("forest-hook", l -> hookHero(l, true, true, true), false, 6, 4), PIN_MARGIN),
            () -> assertEquals(17.17f, startZero("forest-hook", l -> hookHero(l, true, true, true), true, 6, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void hookKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, false, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, true, false, true)), "walked on under the leading stone"),
            () -> { int good = goodOfSample("forest-hook", l -> hookHero(l, true, true, false)); assertTrue(good < SAMPLE * 3 / 4, "walked into the snare and the puffball: it passes " + good + " of " + SAMPLE); });
    }
}
