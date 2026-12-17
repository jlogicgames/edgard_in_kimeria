package com.jlogicsoftware.kimeria.world;

import java.util.function.Predicate;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-pack} of forest-4: the wolf, the leading stone, the loops and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestPackTest extends Forest4RouteHero {

    /** Stands at {@code stand} (right edge) until the wolf commits, jumps its lunge on the spot (it runs under him into the stump behind) and lands on its back while it recovers (D165); done when it lies. */
    private Step stompWolf(Wolf wolf, float stand, boolean dodge) {
        return (l, me) -> {
            if (wolf.isDefeated()) return true;
            if (l.player.isOnGround() && right(me) < stand) { walk(true); return false; }
            if (dodge && l.player.isOnGround() && wolf.state() == Wolf.State.WINDUP) jump();
            return false;
        };
    }

    /** The pack hero: {@code dodge} he jumps the wolf's lunge by the stump, {@code wait} he stops for the leading stone, {@code loop} he jumps the loops. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop) { return packHero(start, dodge, wait, loop, false); }

    /** As above; {@code run} he never stops for the wolf and runs on past it. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop, boolean run) {
        float B = start.ground.bounds().x;
        Wolf wolf = find(start, Wolf.class);
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        if (!wait) start.objects.remove(cloud);   // the wrong answer is asked of the stone alone: the swarm would hold him until the stone has fallen
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Sword sword = new Sword();
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Hero route = script(loop ? hop(B + 98, B + 212) : walkTo(B + 210), hop(B + 212, B + 296), run ? walkTo(B + 330) : stompWolf(wolf, B + 296, dodge),
            walkTo(B + 460), waitFor(l -> !wait || leading.isSpent()), walkTo(B + 590, l -> wait && sinking.test(l)),
            hop(B + 626, B + 740), hop(B + 754, B + 868), hop(B + 888, B + 914), hop(B + 934, B + 962), hop(B + 982, B + 1008), hop(B + 1030, B + 1056), walkTo(B + 1114));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 902) sword.answer(l, me); };
    }

    @Sweep
    @Test void packIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.27f, everyStart("forest-pack", l -> packHero(l, true, true, true), false, 19.58f, 7, 4), PIN_MARGIN),
            () -> assertEquals(13.68f, everyStart("forest-pack", l -> packHero(l, true, true, true), true, 19.58f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "pack: required jumps"),
            () -> assertEquals(4, lastFacts[1], "pack: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void packPassesFromStartZero() {
        assertAll(() -> assertEquals(13.50f, startZero("forest-pack", l -> packHero(l, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(13.92f, startZero("forest-pack", l -> packHero(l, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void packKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, false, true, true)), "stood and did not jump the lunge"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, true, true)), "ran on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, false, true)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, false)), "walked on under the leading stone"));
    }
}
