package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-quill} of forest-3: two hedgehogs and the beetle on its bank (#954, #975).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestQuillTest extends Forest3RouteHero {

    private static final float QUILL = RoomEdge.x("forest-3", "forest-quill");

    private Hero quillHero(Level start, boolean wait1, boolean draw, boolean wait2, float off1, float off2) {
        List<Hedgehog> pigs = all(start, Hedgehog.class);
        Beetle beetle = find(start, Beetle.class);
        boolean[] back = {false};
        Step drawIt = (l, me) -> {
            if (!draw || beetle.isRemoved()) return true;
            if (beetle.isCommitted()) back[0] = true;
            if (back[0]) { if (right(me) > QUILL + 560) { walk(false); if (feet(me) > 273) jump(); } }
            else if (right(me) < QUILL + 592 || feet(me) < 303 && right(me) < QUILL + 607) walk(true);
            else if (feet(me) > 303) walk(true);
            return false;
        };
        Hero route = script(hop(QUILL + 180, QUILL + 252), wait1 ? strike(pigs.get(0), QUILL + 300, l -> true) : hop(QUILL + off1, QUILL + off1 + 130), walkTo(QUILL + 436), hop(QUILL + 438, QUILL + 480), drawIt,
            draw ? walkTo(QUILL + 600) : hop(QUILL + 600, QUILL + 675), wait2 ? strike(pigs.get(1), QUILL + 696, l -> true) : hop(QUILL + off2, QUILL + off2 + 130), walkTo(QUILL + 786), climb(QUILL + 800, QUILL + 1000), walkTo(QUILL + 1040));
        return route;
    }

    @Test void theQuillAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-quill", l -> quillHero(l, true, true, true, 0, 0));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void quillIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.32f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false, 13.33f), PIN_MARGIN), () -> assertEquals(14.15f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true, 14.17f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void quillPassesFromStartZero() {
        assertAll(() -> assertEquals(13.33f, startZero("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false), PIN_MARGIN),
            () -> assertEquals(14.17f, startZero("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theQuillKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int at = 240; at <= 330; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, false, true, true, off, 0)), "a jump over the first hedgehog from " + off); } },
            () -> { for (int at = 630; at <= 720; at += 10) { float off = at; assertTrue(goodOfSample("forest-quill", l -> quillHero(l, true, true, false, 0, off)) < SAMPLE / 20, "a jump over the second hedgehog from " + off); } },
            () -> assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, true, false, true, 0, 0)), "the beetle not drawn from the bank"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-quill"); }
}
