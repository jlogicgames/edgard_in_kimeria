package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-roots} of forest-4: the owl, the lance roots, the beetle and the bat, and the Mushroom (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestRootsTest extends Forest4RouteHero {

    /** The roots hero: {@code look} the owl, {@code lance} he waits for the lance roots, {@code draw} he draws the beetle, {@code batWatch} he looks at the bat. */
    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch) { return rootsHero(start, look, lance, draw, batWatch, 0); }

    /** As above; without the look at the bat he jumps the pit {@code lag} frames after he stands at its edge. */
    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch, int lag) { return rootsHero(start, look, lance, draw, batWatch, lag, false); }

    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch, int lag, boolean mushroom) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        List<LanceRoot> roots = new ArrayList<>();
        for (var o : start.objects) if (o instanceof LanceRoot r) roots.add(r);
        Beetle bug = find(start, Beetle.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;
                Predicate<Level> second = l -> lance && !calm(roots.get(0), .6f) && right(l.player.hitboxBounds()) > B + 700 && right(l.player.hitboxBounds()) < B + 746;
        int[] lagged = {0};
        Predicate<Level> clear = l -> { if (!batWatch) return ++lagged[0] > lag; for (float t = .25f; t <= .55f; t += .05f) if (watch.in(t, 50, 190, 290) < 262) return false; return true; };
        Step drawIt = (l, me) -> {
            if (!draw || bug.isRemoved() || bug.isDefeated()) return true;
            if (bug.isCommitted()) { if (right(me) > B + 776) walk(false); }
            else if (right(me) < B + 816) walk(true);
            return false;
        };
        List<Step> steps = new ArrayList<>(List.of(hop(B + 60, B + 154), waitFor(free.apply(2.5f)), hop(B + 196, B + 262), hop(B + 294, B + 408), walkTo(B + 412), waitFor(free.apply(2.5f)),
            hop(B + 412, B + 500), hop(B + 504, B + 592), hop(B + 594, B + 690)));
        if (mushroom) {
            // up the tower: back left onto the log, then right onto the two shelves; the Mushroom lies on the upper one
            steps.add(climbLeft(B + 696));
            steps.add(hop(B + 696, B + 752));
            steps.add(hop(B + 772, B + 840));
            steps.add(waitFor(l -> false));
        } else steps.addAll(List.of(walkTo(B + 748, second), drawIt, walkTo(B + 780, second), walkTo(B + 876), hop(B + 876, B + 960, clear), hop(B + 998, B + 1112), walkTo(B + 1150)));
        Hero route = script(steps.toArray(new Step[0]));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    /** On the floor: jumps up and left until the right edge is at {@code rightEdge}, then lands; done on landing. */
    private Step climbLeft(float rightEdge) {
        int[] state = {0, 0};
        return (l, me) -> {
            if (state[0] == 0) { if (!l.player.isOnGround()) return false; if (right(me) <= rightEdge) return true; jump(); walk(false); state[0] = 1; return false; }
            if (++state[1] > 3 && l.player.isOnGround()) return true;
            if (right(me) > rightEdge) walk(false);
            return false;
        };
    }

    /** D26: the Mushroom on the upper shelf is reached from the floor by the log and the two shelves, from every start tried. */
    @Test void rootsMushroomIsReachable() {
        Level level = h.room("forest-4", "forest-roots");
        Collectable mush = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.MUSHROOM) mush = c;
        assertNotNull(mush, "the Mushroom is in the room");
        for (int d = 0; d < 1200; d += 75) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            Collectable item = null;
            for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.MUSHROOM) item = c;
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < d; f++) level.update(STEP);
            Hero script = rootsHero(level, true, true, true, true, 0, true);
            boolean got = false;
            int taken = 0;
            for (int f = 0; f < RUN_FRAMES && !got && !dead(level); f++) {
                h.held.clear(); h.pressed.clear();
                script.act(level, level.player.hitboxBounds());
                level.update(STEP);
                got = item.isCollected();
                if (got) taken = f;
            }
            assertTrue(taken * STEP <= COLLECTION_LIMIT, "the Mushroom is taken within the collection limit (L4, as RoomReplayTest's limit): " + taken * STEP + " s from start " + d);
            Rectangle at = level.player.hitboxBounds();
            assertTrue(got && !dead(level), "the Mushroom is reached from start " + d + ": dead " + dead(level) + " right " + (int) (right(at) - level.ground.bounds().x) + " feet " + (int) feet(at));
        }
    }

    @Sweep
    @Test void rootsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.18f, everyStart("forest-roots", l -> rootsHero(l, true, true, true, true), false, 16.20f, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.18f, everyStart("forest-roots", l -> rootsHero(l, true, true, true, true), true, 19.42f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "roots: required jumps"),
            () -> assertEquals(4, lastFacts[1], "roots: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void rootsPassesFromStartZero() {
        assertAll(() -> assertEquals(15.42f, startZero("forest-roots", l -> rootsHero(l, true, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(19.42f, startZero("forest-roots", l -> rootsHero(l, true, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void rootsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-roots", l -> rootsHero(l, false, true, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-roots", l -> rootsHero(l, true, true, false, true)), "past the beetle undrawn"),
            () -> { int passes = 0; for (int lag = 0; lag < 240; lag += 20) { int at = lag; passes += goodOfSample("forest-roots", l -> rootsHero(l, true, true, true, false, at)); } System.out.println("NEW forest-roots bat unseen passes " + passes + " of " + 12 * SAMPLE); assertTrue(passes < 12 * SAMPLE * 3 / 4, "no look at the bat: it kills about half of the jumps, it passes " + passes); });
    }
}
