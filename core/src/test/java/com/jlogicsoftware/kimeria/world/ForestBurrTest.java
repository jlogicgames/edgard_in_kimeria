package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code forest-burr} of forest-3: the hedgehogs, the spores and the falling stone (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestBurrTest extends Forest3RouteHero {

    private static final float BURR = RoomEdge.x("forest-3", "forest-burr"), CALM_LEFT = .7f;

    private Hero burrHero(Level start, boolean spores, boolean soft, boolean shardsStop, float leap) {
        Sword sword = new Sword();
        List<Hedgehog> pigs = all(start, Hedgehog.class);
        Puffball puff = find(start, Puffball.class);
        Predicate<Level> calm = l -> !spores || puff.cycleTime() < CALM_LEFT;
        Hero route = script(walkTo(BURR + 50), hop(BURR + 52, BURR + 112), hop(BURR + 118, BURR + 162), walkTo(BURR + 188), hop(BURR + 190, BURR + 226), walkTo(BURR + 232), hop(BURR + 234, BURR + 298), strike(pigs.get(0), BURR + 340, l -> true),
            soft ? strike(pigs.get(1), spores ? BURR + 526 : BURR + 542, calm) : walkTo(BURR + 600),
            walkTo(BURR + (leap > 0 ? leap : 751), l -> shardsStop && shards(l, BURR, BURR + 1040)), waitFor(l -> !shardsStop || find(l, FallingStone.class).isSpent()), shardsStop ? hop(BURR + 759, BURR + 1040) : leap > 0 ? hop(BURR + leap, BURR + 1040) : walkTo(BURR + 890), walkTo(BURR + 1240));
        return (l, me) -> { route.act(l, me); mob(sword, l, me); };
    }

    /** The sword for the mob only. */
    private void mob(Sword sword, Level l, Rectangle me) { if (right(me) > BURR + 830 && right(me) < BURR + 1192) sword.answer(l, me); }

    @Test void theBurrAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-burr", l -> burrHero(l, true, true, true, 0));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void burrIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.45f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), false, 18.62f), PIN_MARGIN), () -> assertEquals(14.70f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), true, 19.90f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void burrPassesFromStartZero() {
        assertAll(() -> assertEquals(17.73f, startZero("forest-burr", l -> burrHero(l, true, true, true, 0), false), PIN_MARGIN),
            () -> assertEquals(15.63f, startZero("forest-burr", l -> burrHero(l, true, true, true, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBurrKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, false, true, 0)), "run on into the tunnel"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, false, true, true, 0)), "the wait for the soft hedgehog in the spores"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, 0)), "no stop at the far mouth"),
            () -> { for (int at = 660; at <= 780; at += 20) { float off = at; assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, off)), "the far mouth jumped at a run from " + off); } });
    }

    /** #1011: the first hedgehog shuffles a real stretch (48 px, its map range) and pauses at its ends while the hero stands out of its hearing at the entrance. */
    @Test void theFirstHedgehogWalksWhileTheHeroIsOutOfHearing() {
        Level level = room("forest-burr");
        Hedgehog first = all(level, Hedgehog.class).get(0);
        float min = first.position.x, max = min;
        boolean paused = false;
        for (int f = 0; f < 60 * 12; f++) {
            h.held.clear(); h.pressed.clear();
            level.update(HeadlessLevelHarness.STEP);
            min = Math.min(min, first.position.x); max = Math.max(max, first.position.x);
            paused |= first.state() == Hedgehog.State.PAUSE;
            assertTrue(Hedgehog.State.SHUFFLE == first.state() || Hedgehog.State.PAUSE == first.state(), () -> "calm while he is out of hearing: " + first.state());
        }
        assertEquals(48, max - min, .5f, "it walks the 48 px of its range");
        assertTrue(paused, "and pauses at an end before it turns");
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-burr"); }
}
