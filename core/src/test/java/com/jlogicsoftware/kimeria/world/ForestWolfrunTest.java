package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-wolfrun} of forest-3: the wolf, the stone and the cone over the pit (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWolfrunTest extends Forest3RouteHero {

    private static final float WOLFRUN = RoomEdge.x("forest-3", "forest-wolfrun");

    /** The wolf met standing, with the sword (as {@link ForestCopseRoute} does): true while it holds his keys. */
    private boolean fightsWolf(Wolf wolf, Level l, Rectangle me) {
        if (wolf.isDefeated() || !l.player.isOnGround() && me.x < WOLFRUN + 230) return false;   // over the three roots he flies on whatever the wolf does
        if (right(me) > WOLFRUN + 76 && me.x < WOLFRUN + 122) return false;   // nor does he stop under the swarm
        Rectangle body = wolf.hitboxBounds();
        float gap = body.x - right(me);
        Wolf.State s = wolf.state();
        boolean close = body.x >= me.x && gap < 16;
        boolean engaged = s == Wolf.State.WINDUP || s == Wolf.State.LUNGE || s == Wolf.State.BITE || s == Wolf.State.FLINCH || s == Wolf.State.HOP || s == Wolf.State.RECOVER || s == Wolf.State.HOLD;
        if (!engaged) { if (l.player.isOnGround() && close) h.pressed.add(Input.Keys.K); return s != Wolf.State.TROT && s != Wolf.State.SNIFF && s != Wolf.State.BAY; }
        if (!l.player.isOnGround()) return true;
        if (l.player.isSwinging()) return true;
        if (s == Wolf.State.WINDUP && wolf.warningRemaining() <= .35f || s == Wolf.State.RECOVER && gap <= 16) h.pressed.add(Input.Keys.K);
        else if (s == Wolf.State.RECOVER && (right(me) < WOLFRUN + 156 || me.x > WOLFRUN + 230)) walk(true);   // never after it on to the roots
        return true;
    }

    /** The wolfrun hero: {@code stands} he fights the wolf where he stands, else he runs; {@code shards} he stops short of the stone, {@code lip} for the cone over the pit. */
    private Hero wolfrunHero(Level start, boolean stands, boolean shards) {
        Wolf wolf = find(start, Wolf.class);
        FallingStone stone = find(start, FallingStone.class);
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Predicate<Level> halt = l -> cones.ahead(l) || bird.burstActive() && bird.spotX() > l.player.hitboxBounds().x && bird.spotX() - right(l.player.hitboxBounds()) < 36, free = l -> !cones.ahead(l);
        int[] bay = {0};   // frames the wolf has bayed at him across the roots: he leaps in the middle of it, when it neither has just stopped nor is about to turn away, or once it has gone
        Hero route = script(under(find(start, MosquitoSwarm.class)), walkTo(WOLFRUN + 158, halt), leap(WOLFRUN + 184, WOLFRUN + 216, l -> free.test(l) && (!stands || bay[0] == 0 && wolf.state() != Wolf.State.NOTICE && wolf.hitboxBounds().x > WOLFRUN + 330 || bay[0] > 20 && bay[0] < 50)), walkTo(WOLFRUN + 656, l -> stands && halt.test(l) && right(l.player.hitboxBounds()) < WOLFRUN + (shards ? 2000 : 540) || shards && shards(l, WOLFRUN, WOLFRUN + 2000)), waitFor(l -> !shards || stone.isSpent()),
            hop(WOLFRUN + 692, WOLFRUN + 774, free), walkTo(WOLFRUN + 788, halt), leap(WOLFRUN + 816, WOLFRUN + 848, free), hop(WOLFRUN + 894, WOLFRUN + 1008, free), walkTo(WOLFRUN + 1014, halt), hop(WOLFRUN + 1016, WOLFRUN + 1040, free), hop(WOLFRUN + 1048, WOLFRUN + 1072, free), hop(WOLFRUN + 1080, WOLFRUN + 1128, free), walkTo(WOLFRUN + 1148, halt));
        return (l, me) -> { cones.look(); bay[0] = wolf.state() == Wolf.State.BAY ? bay[0] + 1 : 0; if (stands && fightsWolf(wolf, l, me)) return; route.act(l, me); };
    }

    /** The wolfrun hero on the healer's return: the two logs fell before and stay fallen (D26). */
    private Hero wolfrunWithoutLogs(Level start) {
        Hero route = wolfrunHero(start, true, true);
        return (l, me) -> { l.ground.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); route.act(l, me); };
    }

    @Test void theWolfrunAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-wolfrun", l -> wolfrunHero(l, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(6, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void wolfrunIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.53f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), false, 18.07f), PIN_MARGIN),
            () -> assertEquals(14.12f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), true, 19.63f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void wolfrunPassesFromStartZero() {
        assertAll(() -> assertEquals(16.60f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.17f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theWolfrunKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, false, true)), "runs on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, true, false)), "no stop for the stone"));
    }

    /** D26: the rotten logs stay fallen when the healer sends him back: the floor under them is the way. */
    @Test void theWolfrunIsPassedWithItsLogsGone() {
        assertEquals(SAMPLE, goodOfSample("forest-wolfrun", this::wolfrunWithoutLogs));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-wolfrun"); }
}
