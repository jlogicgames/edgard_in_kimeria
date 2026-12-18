package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The second decoy room (#856, D205): {@code forest-fork}, a long room (1792 px, about three screens) with its real exit at the end and a decoy
 * portal on a ledge off the route, and its side room {@code forest-fork-den} (two screens since #1000) where the coin lies on a detour ledge of the second. The route is
 * the scripted hero of {@link ForestForkRoute}: ordinary controls, no ammunition, never the decoy. Times are the author's (mastered) measurements
 * of that hero, not novice playtests. World Y grows downward: the floor top is y 304, the decoy ledge top y 240.
 */
class ForkRoomTest extends Forest3RouteHero {
    /** The zero-charge required route (D105's beat time), from the entrance to the exit, pinned within 0.1 s. */
    static final float REQUIRED_S = 16.50f;
    /** Measured, pinned (2026-12-11, #954): the slowest route over the start delays below, without and with the longer-warnings assist. */
    private static final float SLOWEST_S = 18.92f, SLOWEST_ASSIST_S = 19.05f;
    /** The longest route the room's replay budget allows (D19: about 20 s for the required route). */
    private static final float BUDGET_S = 20f;
    /** Where the last beat, the flying beetle, stands: a death there is the worst retry (D105: about 15 s at most). */
    private static final float LAST_BEAT_X = 1430;
    private static final float WORST_RETRY_LIMIT_S = 15f;
    /** Measured, pinned within 0.1 s: from the entrance to the last beat on the route started at once, as a retry is. */
    private static final float WORST_RETRY_S = 14.18f;
    /** The long room in play order (0-based). */
    private static final int FORK = 11;


    private Level fork() { return h.room("forest-3", "forest-fork"); }


    /** What one run of the route found. */
    private record Run(boolean exited, boolean died, boolean touchedDecoy, int frames, int framesAtLastBeat) { }

    /** Walks the route after {@code delay} idle frames (the beats start in whatever phase the entrance lands in) until the exit, a hit or 60 s. */
    private Run run(int delay) {
        Level level = fork();
        float roomX = level.ground.bounds().x;
        ForestForkRoute route = new ForestForkRoute(level);
        boolean decoy = false;
        int lastBeat = -1;
        for (int f = 0; f < 60 * 60; f++) {
            h.held.clear();
            h.pressed.clear();
            if (f >= delay) route.drive(level, h.held, h.pressed);
            level.update(STEP);
            decoy |= level.atDecoy();
            if (lastBeat < 0 && level.player.position.x - roomX >= LAST_BEAT_X) lastBeat = f + 1 - delay;
            if (level.player.isGotHit()) return new Run(false, true, decoy, f + 1 - delay, lastBeat);
            if (level.atRoomExit()) return new Run(true, false, decoy, f + 1 - delay, lastBeat);
        }
        return new Run(false, false, decoy, -1, lastBeat);
    }

    // ---- the layout ----

    @Test void theRoomsAreWhereTheCardsPutThem() {
        Level level = fork();
        RoomLayout layout = level.roomLayout;
        assertEquals("forest-fork", layout.rooms.get(FORK).id());
        assertEquals("forest-brow", layout.rooms.get(layout.linearCount - 1).id(), "the last room of forest-3: the boss left for forest-4 (#959)");
        assertEquals("forest-fork-den", layout.rooms.get(layout.decoyNamed("forest-fork-den").sideRoom()).id());
        assertTrue(layout.isSide(layout.decoyNamed("forest-fork-den").sideRoom()));
        assertEquals(1792f, level.ground.bounds().width, "about three screens (640 px each)");
        var decoy = layout.decoyNamed("forest-fork-den");
        assertEquals(FORK, decoy.longRoom());
        Rectangle d = decoy.rect(), room = level.ground.bounds(), exit = layout.rooms.get(FORK).exit();
        assertTrue(d.x - room.x > 640, "the decoy lies beyond the first view");
        assertTrue(exit.x - (d.x + d.width) < 320, "the real exit comes into view from the decoy's side");
        assertEquals(240f, d.y + d.height, 0.01f, "the portal stands on a ledge 64 px over the floor (D167)");
    }

    @Test void theDecoyStartIsClearOfEveryLethalObject() {
        Level level = fork();
        var decoy = level.roomLayout.decoyNamed("forest-fork-den");
        Rectangle start = new Rectangle(decoy.start().x - 16, decoy.start().y - 16, 32, 32);
        for (var o : level.objects) {
            if (!(o instanceof Enemy<?> e)) continue;
            assertTrue(Math.abs(e.getX() - start.x) >= 96, e.getClass().getSimpleName() + " within 96 px of the decoy's start");
        }
    }

    // ---- the required route ----

    @Test void theRequiredRouteIsPinnedAndKeepsToTheFloor() {
        Run run = run(0);
        assertTrue(run.exited(), "the scripted route reaches the exit");
        assertFalse(run.touchedDecoy(), "the required route never enters the decoy (D26)");
        float seconds = run.frames() * STEP;
        assertEquals(REQUIRED_S, seconds, 0.1f, "the required route (D105's beat time), pinned within 0.1 s");
        assertTrue(seconds <= BUDGET_S, "inside the 20 s budget (D19)");
        float worstRetry = run.framesAtLastBeat() * STEP;
        System.out.printf(java.util.Locale.ROOT, "FORK route %.2f s (%d frames), the last beat at %.2f s%n", seconds, run.frames(), worstRetry);
        assertEquals(WORST_RETRY_S, worstRetry, 0.1f, "the worst retry, pinned within 0.1 s");
        assertTrue(worstRetry <= WORST_RETRY_LIMIT_S, "a death at the last beat costs " + worstRetry + " s, over D105's limit");
    }

    @Test void theRouteSurvivesEveryStartDelayWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float slowest = 0;
            for (int delay = 0; delay <= 420; delay += 15) {
                Run run = run(delay);
                assertTrue(run.exited(), "the route dies or stalls after waiting " + delay + " frames at the entrance, assist " + longer);
                assertFalse(run.touchedDecoy());
                slowest = Math.max(slowest, run.frames() * STEP);
            }
            assertEquals(longer ? SLOWEST_ASSIST_S : SLOWEST_S, slowest, 0.1f, "slowest, assist " + longer);
        }
    }

    // ---- the side room ----

    private void enterTheDen(Level level) {
        var decoy = level.roomLayout.decoyNamed("forest-fork-den");
        Rectangle r = decoy.rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        assertTrue(level.atDecoy());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertTrue(level.inSideRoom());
    }

    @Test void theMushroomLiesOnTheDetourLedgeOverTheSecondPlatform() {
        Level level = fork();
        enterTheDen(level);
        float roomX = level.ground.bounds().x;
        Collectable denCoin = level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast).filter(c -> c.type() == ItemType.COIN && c.position.y < 128).findFirst().orElseThrow();
        assertEquals(1048f, denCoin.position.x - roomX, 0.01f, "hanging in the air just left of the second screen's detour ledge (x 1072-1136, top y 128), the den's one coin (D305, #1000)");
        assertTrue(denCoin.position.y < 128, "above the ledge");
        Rectangle exit = level.roomLayout.rooms.get(level.roomLayout.decoyNamed("forest-fork-den").sideRoom()).exit();
        assertEquals(1224f, exit.x - roomX, 0.01f, "the portal back is at the far end of the two screens, out of view from the entrance (#1000)");
    }

    // -- the scripted hero who looks before he acts, from every start (D271, D272) --

    private Hero forkHero(Level start) { return forkHero(start, true, true, true); }

    private Hero forkHero(Level start, boolean bird, boolean calm, boolean teeth) {
        ForestForkRoute route = new ForestForkRoute(start);
        route.watchesBird = bird; route.waitsForCalm = calm; route.jumpsTheTeeth = teeth;
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    /** The first root, the leg-hold, the second root and the shelf in front of the gate snail are four jumps in a row, beside the low bat; the two pits make six. */
    @Test void theForkAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-fork", this::forkHero);
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Test void theForkMasteredRouteTakesItsBeatTime() {
        assertAll(() -> assertEquals(16.50f, startZero("forest-fork", this::forkHero, false), 0.02f), () -> assertEquals(17.08f, startZero("forest-fork", this::forkHero, true), 0.02f));
    }

    @Sweep
    @Test void forkIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(16.10f, everyStart("forest-fork", this::forkHero, false, 18.98f), PIN_MARGIN),
            () -> assertEquals(16.67f, everyStart("forest-fork", this::forkHero, true, 19.18f), PIN_MARGIN));
    }

    @Sweep
    @Test void theForkKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, false, false, true)), "an eye for neither"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, false, true, true)) < SAMPLE / 4, "no eye for the magpie"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, true, false, true)) < SAMPLE * 3 / 4, "no wait for the lance root: it burns a third of the time"),
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, true, true, false)), "no jump over the leg-hold"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-fork"); }
}
