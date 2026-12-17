package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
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

    /** The dark he needs for one leap. */
    private static final float LEAP = 1.0f;
    /** The dark he needs to walk out from under the swarm, into the owl's sight, and stand. */
    private static final float UNDER_CLOUD = .7f;
    /** The dark he needs to walk off the ledge and land. */
    private static final float OFF_THE_LEDGE = .7f;

    /** The hook hero: {@code look} he moves only in the owl's dark, {@code stone} he waits for the leading stone, {@code hops} he jumps the snare and the puffball. */
    private Hero hookHero(Level start, boolean look, boolean stone, boolean hops) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1286);
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 130 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        List<MosquitoSwarm> clouds = all(start, MosquitoSwarm.class);
        MosquitoSwarm cloud = clouds.get(0).isVertical ? clouds.get(0) : clouds.get(1), low = clouds.get(0).isVertical ? clouds.get(1) : clouds.get(0);
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Hero route = script(walkTo(B + 160, l -> sinking.test(l) || (beforeCloud(cloud, l) ? look && freeTime(owl) < UNDER_CLOUD : halt.test(l))), hop(B + 172, B + 284, dark(look, LEAP)), walkTo(B + 280, gate), (hops ? hop(B + 288, B + 384, dark(look, LEAP)) : walkTo(B + 384)), walkTo(B + 508, halt), hop(B + 508, B + 560, dark(look, LEAP)), walkTo(B + 588, halt), waitFor(dark(look, OFF_THE_LEDGE)), unless(halt, overSwarm(low, B + 620, B + 780, l -> !look || freeTime(owl) >= .6f)), hop(B + 776, B + 890),
            walkTo(B + 918, l -> stone && shardHalt.test(l)), waitFor(l -> !stone || find(l, FallingStone.class).isSpent()), hop(B + 968, B + 1026), hop(B + 1048, B + 1082), hop(B + 1084, B + 1114), hop(B + 1116, B + 1138), walkTo(B + 1276));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 1076) sword.answer(l, me); };
    }

    @Sweep
    @Test void hookIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.47f, everyStart("forest-hook", l -> hookHero(l, true, true, true), false, 19.75f, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.87f, everyStart("forest-hook", l -> hookHero(l, true, true, true), true, 19.97f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "hook: required jumps"),
            () -> assertEquals(4, lastFacts[1], "hook: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void hookPassesFromStartZero() {
        assertAll(() -> assertEquals(17.32f, startZero("forest-hook", l -> hookHero(l, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.90f, startZero("forest-hook", l -> hookHero(l, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void hookKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, false, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, true, false, true)), "walked on under the leading stone"),
            () -> { int good = goodOfSample("forest-hook", l -> hookHero(l, true, true, false)); assertTrue(good < SAMPLE * 3 / 4, "walked into the snare and the puffball: it passes " + good + " of " + SAMPLE); });
    }
}
