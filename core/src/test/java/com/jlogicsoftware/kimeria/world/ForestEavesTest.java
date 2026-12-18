package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-eaves} of forest-4: the owl, the rotten branches, the mosquito swarm, the bat and the falling stone (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestEavesTest extends Forest4RouteHero {

    private Hero eavesHero(Level start, boolean look, boolean batWatch) {
        float B = start.ground.bounds().x;
        Sword sword = new Sword();
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch(), sink = new Watch();
        List<MosquitoSwarm> clouds = all(start, MosquitoSwarm.class);
        MosquitoSwarm cloud = clouds.get(0).isVertical ? clouds.get(0) : clouds.get(1), low = clouds.get(0).isVertical ? clouds.get(1) : clouds.get(0);
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1400), sinking = sinks(cloud, sink, 200, 284, 304);
        Predicate<Level> clearBat = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 1056, B + 1104); if (x > B + 1096) return false; } return true; };
        Owl owl = find(start, Owl.class);
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;   // whether in its range or not
        Hero route = script(hop(B + 70, B + 190, free.apply(1.15f)), hop(B + 193, B + 310, free.apply(LEAP)), walkTo(B + 336, halt), hop(B + 336, B + 436, free.apply(1.75f)), hop(B + 440, B + 540),
            walkTo(B + 644, l -> halt.test(l) || sinking.test(l) || beforeCloud(cloud, l) && !free.apply(UNDER_CLOUD).test(l)),
            hop(B + 644, B + 700), hop(B + 706, B + 770), hop(B + 780, B + 850), overSwarm(low, B + 850, B + 1020), walkTo(B + 1044), batWatch ? hop(B + 1046, B + 1126, clearBat) : walkTo(B + 1126), hop(B + 1142, B + 1206),
            walkTo(B + 1272, l -> halt.test(l) || shardHalt.test(l)), waitFor(l -> find(l, FallingStone.class).isSpent()), walkTo(B + 1346));
        return (l, me) -> { watch.see(flyer.getX()); sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 1176) sword.answer(l, me); };
    }

    /** The owl stays shut while he leaps the thorns, and while he walks from the stand under the sinking swarm out on its far side. */
    private static final float LEAP = 1.0f, UNDER_CLOUD = .6f;


    @Sweep
    @Test void eavesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.78f, everyStart("forest-eaves", l -> eavesHero(l, true, true), false, 19.48f, 7, 3), PIN_MARGIN),
            () -> assertEquals(14.18f, everyStart("forest-eaves", l -> eavesHero(l, true, true), true, 18.98f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "eaves: required jumps"),
            () -> assertEquals(3, lastFacts[1], "eaves: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void eavesPassesFromStartZero() {
        assertAll(() -> assertEquals(14.18f, startZero("forest-eaves", l -> eavesHero(l, true, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(14.97f, startZero("forest-eaves", l -> eavesHero(l, true, true), true, 7, 3), PIN_MARGIN));
    }

    @Test void eavesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, false, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, true, false)), "walked into the low bat"));
    }
}
