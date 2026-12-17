package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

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
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1200), swarmLow = l -> sink.in(.6f, MosquitoSwarm.SPEED, 200, 284) > 236 || sink.in(.2f, MosquitoSwarm.SPEED, 200, 284) > 236;
        Predicate<Level> clearBat = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 880, B + 928); if (x > B + 920) return false; } return true; };
        Owl owl = find(start, Owl.class);
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;   // whether in its range or not
        Predicate<Level> before = l -> look && right(l.player.hitboxBounds()) > B + 60 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 2 && freeTime(owl) < .25f;
        Hero route = script(walkTo(B + 336, l -> halt.test(l) || before.test(l)), hop(B + 336, B + 436, free.apply(1.9f)), hop(B + 440, B + 540),
            walkTo(B + 644, l -> halt.test(l) || right(l.player.hitboxBounds()) >= B + 532 && right(l.player.hitboxBounds()) < B + 575 && swarmLow.test(l)),
            hop(B + 644, B + 700), hop(B + 706, B + 770),
            hop(B + 780, B + 850), walkTo(B + 868), batWatch ? hop(B + 870, B + 950, clearBat) : walkTo(B + 950), hop(B + 966, B + 1030),
            walkTo(B + 1096, l -> halt.test(l) || shardHalt.test(l)), waitFor(l -> find(l, FallingStone.class).isSpent()), walkTo(B + 1170));
        return (l, me) -> { watch.see(flyer.getX()); sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 1000) sword.answer(l, me); };
    }

    @Sweep
    @Test void eavesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.62f, everyStart("forest-eaves", l -> eavesHero(l, true, true), false, 19.52f, 6, 3), PIN_MARGIN),
            () -> assertEquals(12.83f, everyStart("forest-eaves", l -> eavesHero(l, true, true), true, 19.72f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "eaves: required jumps"),
            () -> assertEquals(3, lastFacts[1], "eaves: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void eavesPassesFromStartZero() {
        assertAll(() -> assertEquals(13.45f, startZero("forest-eaves", l -> eavesHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.87f, startZero("forest-eaves", l -> eavesHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Test void eavesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, false, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, true, false)), "walked into the low bat"));
    }
}
