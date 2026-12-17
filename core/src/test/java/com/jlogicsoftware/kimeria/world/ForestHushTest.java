package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-hush} of forest-4: the owl, the thorn root, the snail, the leading stone and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestHushTest extends Forest4RouteHero {

    /** Walks to {@code rightEdge}, jumping a close gob and swinging at a snail in reach, standing while {@code halt} says so. */
    private Step pastSnail(Snail snail, float rightEdge, Predicate<Level> halt) {
        boolean[] swinging = {false};
        return (l, me) -> {
            if (right(me) >= rightEdge && (snail == null || snail.isDefeated())) return true;
            if (halt.test(l)) { swinging[0] = false; return false; }
            swinging[0] = ScriptedAnswers.walkRight(l, snail, null, swinging[0], h.held, h.pressed);
            return false;
        };
    }

    private Hero hushHero(Level start, boolean look, boolean stone) {
        float B = start.ground.bounds().x;
        Snail snail = find(start, Snail.class);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1200);
        Owl owl = find(start, Owl.class);
        // outside its sight he waits while the eyes are not shut: stepping into the range with them open is a dive
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 130 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        Hero route = script(walkTo(B + 254, gate), hop(B + 254, B + 290, dark(look, HOP)), walkTo(B + 462, halt), hop(B + 462, B + 550, dark(look, HOP)),
            pastSnail(snail, B + 718, halt), hop(B + 720, B + 745), hop(B + 772, B + 794), hop(B + 820, B + 842),
            walkTo(B + 920, l -> halt.test(l) || stone && shardHalt.test(l)), waitFor(l -> !stone || find(l, FallingStone.class).isSpent()), hop(B + 1032, B + 1080), walkTo(B + 1180));
        return (l, me) -> { route.act(l, me); if (right(me) > B + 950) sword.answer(l, me); };
    }

    @Sweep
    @Test void hushIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.95f, everyStart("forest-hush", l -> hushHero(l, true, true), false, 18.20f, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.37f, everyStart("forest-hush", l -> hushHero(l, true, true), true, 19.02f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "hush: required jumps"),
            () -> assertEquals(3, lastFacts[1], "hush: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void hushPassesFromStartZero() {
        assertAll(() -> assertEquals(17.83f, startZero("forest-hush", l -> hushHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.37f, startZero("forest-hush", l -> hushHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Test void hushKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-hush", l -> hushHero(l, false, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-hush", l -> hushHero(l, true, false)), "walked on under the leading stone"));
    }
}
