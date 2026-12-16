package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The long room of the first decoy, {@code forest-copse} (#855, D205), through the real map and real Level updates with ordinary
 * controls. Room x 6816-8736 (three screens, 1920 px), floor top y 304. The decoy portal stands at x 8392 on a ledge (top y 208) 112 px
 * before the real exit, red from the room's first frame; the hero's route never touches it. World Y grows downward.
 */
class ForestCopseTest {
    private static final float COPSE_X = RoomEdge.x("forest-3", "forest-copse");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int LIMIT = 60 * 40;
    /**
     * Measured, pinned (2026-12-11, the pit, the step and the stone that strikes ahead): the slowest and the quickest of the 145 start moments of
     * the mastered route without and with the longer-warnings assist (the wolf is answered differently, the stone warns longer).
     */
    private static final float SLOWEST_S = 19.42f, SLOWEST_ASSIST_S = 19.25f, QUICKEST_S = 15.17f, QUICKEST_ASSIST_S = 16.08f;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level level() { return h.room("forest-3", "forest-copse"); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    /** Seconds from the start to the exit (negative: to the hit) after waiting {@code delay} frames; fails if he ever stands in the decoy. */
    private float route(Level level, int delay, boolean sheltered) {
        ForestCopseRoute route = new ForestCopseRoute(level, sheltered);
        for (int f = 0; f < LIMIT; f++) {
            h.held.clear(); h.pressed.clear();
            if (f >= delay) route.drive(level, h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.atDecoy(), "the route never touches the decoy: frame " + f);
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        fail("the route never reached the exit");
        return 0;
    }

    @Test void theRoomIsThreeScreensWithItsDecoyOnALedgeBesideTheRealExit() {
        Level level = level();
        Rectangle room = level.currentRoomBounds();
        assertEquals(COPSE_X, room.x, 0.01f);
        assertEquals(1920, room.width, 0.01f);
        assertEquals(5, level.roomLayout.decoys.size(), "the copse, the fork (#856), the tumble, the ruts and the thicket (#960) each hold one decoy");
        var decoy = level.roomLayout.decoyNamed("forest-copse-den");
        assertEquals("forest-copse", level.roomLayout.rooms.get(decoy.longRoom()).id(), "the decoy stands in the copse and leads to its den");
        assertEquals("forest-copse-den", level.roomLayout.rooms.get(decoy.sideRoom()).id());
        assertEquals(COPSE_X + 1576, decoy.rect().x, 0.01f);
        var exit = level.roomLayout.rooms.get(decoy.longRoom()).exit();
        assertTrue(exit.x > decoy.rect().x + decoy.rect().width, "the real exit lies beyond the decoy");
        assertTrue(level.decoyPortal().placed() && level.decoyPortal().decoy(), "red from the first frame");
        assertTrue(level.portal().placed() && !level.portal().decoy());
    }

    @Sweep
    @Test void theMasteredRoutePassesFromEveryStartMomentWithAndWithoutTheAssistAndNeverTouchesTheDecoy() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float slowest = 0, quickest = 1000;
            for (int delay = 0; delay <= 720; delay += 5) {
                float seconds = route(level(), delay, true);
                assertTrue(seconds > 0, "never hit: start " + delay / 60f + " s, assist " + longer);
                slowest = Math.max(slowest, seconds - delay * STEP);
                quickest = Math.min(quickest, seconds - delay * STEP);
            }
            assertEquals(longer ? SLOWEST_ASSIST_S : SLOWEST_S, slowest, 0.1f, "slowest, assist " + longer);
            assertEquals(longer ? QUICKEST_ASSIST_S : QUICKEST_S, quickest, 0.1f, "quickest, assist " + longer);
        }
    }

    /**
     * The combination the room teaches (D72): the nook under the one-way platform is where the burl is waited out. A hero who waits in
     * the open short of it is dived on by the flying beetle in some of the start moments; the sheltered one never is.
     */
    @Sweep
    @Test void theNookIsWhatKeepsTheFlyingBeetleOffAHeroWaitingForTheBurl() {
        int hitSheltered = 0, hitOpen = 0;
        for (int delay = 0; delay <= 720; delay += 5) {
            if (route(level(), delay, true) < 0) hitSheltered++;
            if (route(level(), delay, false) < 0) hitOpen++;
        }
        assertEquals(0, hitSheltered);
        assertTrue(hitOpen > 0, "waiting in the open is punished in some starts: " + hitOpen);
    }

    @Test void theReturnFromTheDenStandsBesideTheDecoyOnItsLedge() {
        Level level = level();
        Rectangle decoy = level.roomLayout.decoyNamed("forest-copse-den").rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        var exit = level.roomLayout.rooms.get(level.roomLayout.decoyNamed("forest-copse-den").sideRoom()).exit();
        level.player.position.set(exit.x + exit.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, exit.y + exit.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals("forest-copse", level.currentRoomName());
        assertTrue(level.player.centerX() < decoy.x && decoy.x - level.player.centerX() < 160);
        assertFalse(level.atDecoy());
        for (int i = 0; i < 60; i++) { h.held.clear(); h.pressed.clear(); level.update(STEP); }
        assertFalse(level.atDecoy(), "and does not fall or drift back in");
        assertFalse(level.player.isGotHit());
    }
}
