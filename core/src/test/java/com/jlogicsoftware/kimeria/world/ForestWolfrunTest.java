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
        if (wolf.isDefeated() || !l.player.isOnGround() && me.x < WOLFRUN + 214) return false;   // over the three roots he flies on whatever the wolf does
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
        else if (s == Wolf.State.RECOVER && (right(me) < WOLFRUN + 140 || me.x > WOLFRUN + 214)) walk(true);   // never after it on to the roots
        return true;
    }

    /** The wolfrun hero: {@code stands} he fights the wolf where he stands, else he runs; {@code shards} he stops short of the stone, {@code lip} for the cone over the pit. */
    private Hero wolfrunHero(Level start, boolean stands, boolean shards) {
        Wolf wolf = find(start, Wolf.class);
        FallingStone stone = find(start, FallingStone.class);
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Predicate<Level> halt = l -> cones.ahead(l) || bird.burstActive() && bird.spotX() > l.player.hitboxBounds().x && bird.spotX() - right(l.player.hitboxBounds()) < 36, free = l -> !cones.ahead(l);
        Hero route = script(under(find(start, MosquitoSwarm.class)), walkTo(WOLFRUN + 142, halt), leap(WOLFRUN + 168, WOLFRUN + 200, free), walkTo(WOLFRUN + 656, l -> stands && halt.test(l) && right(l.player.hitboxBounds()) < WOLFRUN + (shards ? 2000 : 540) || shards && shards(l, WOLFRUN, WOLFRUN + 2000)), waitFor(l -> !shards || stone.isSpent()),
            hop(WOLFRUN + 692, WOLFRUN + 774, free), walkTo(WOLFRUN + 788, halt), leap(WOLFRUN + 816, WOLFRUN + 848, free), over(WOLFRUN + 964, WOLFRUN + 926, WOLFRUN + 1040, free), walkTo(WOLFRUN + 1046, halt), hop(WOLFRUN + 1048, WOLFRUN + 1072, free), hop(WOLFRUN + 1080, WOLFRUN + 1104, free), hop(WOLFRUN + 1112, WOLFRUN + 1160, free), walkTo(WOLFRUN + 1180, halt));
        return (l, me) -> { cones.look(); if (stands && fightsWolf(wolf, l, me)) return; route.act(l, me); };
    }

    /** The wolfrun hero on the healer's return: the two logs fell before and stay fallen (D26). */
    private Hero wolfrunWithoutLogs(Level start) {
        Hero route = wolfrunHero(start, true, true);
        return (l, me) -> { l.ground.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); route.act(l, me); };
    }

    @Test void theWolfrunAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-wolfrun", l -> wolfrunHero(l, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void wolfrunIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.78f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), false, 16.15f), PIN_MARGIN),
            () -> assertEquals(14.37f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), true, 18.93f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void wolfrunPassesFromStartZero() {
        assertAll(() -> assertEquals(14.62f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.02f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), true), PIN_MARGIN));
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

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-wolfrun", WOLFRUN + 92, l -> wolfrunHero(l, true, true), 273, 273),
            () -> unanswered("forest-wolfrun", WOLFRUN + 168, l -> wolfrunHero(l, true, true), 0, 0),
            () -> unanswered("forest-wolfrun", WOLFRUN + 816, l -> wolfrunHero(l, true, true), 0, 0),
            () -> unanswered("forest-wolfrun", WOLFRUN + 964, l -> wolfrunHero(l, true, true), 0, 0));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-wolfrun"); }

    /** What a death costs him late in the room (D105): the roots behind the pit, the fungus. */
    @Sweep
    @Test void theLateDeathsComeAtTheCardsTimes() {
        assertAll(
            () -> lateDeath("forest-wolfrun", WOLFRUN + 816, l -> wolfrunHero(l, true, true), 10.07f, 11.60f),
            () -> lateDeath("forest-wolfrun", WOLFRUN + 964, l -> wolfrunHero(l, true, true), 11.27f, 12.80f));
    }
}
