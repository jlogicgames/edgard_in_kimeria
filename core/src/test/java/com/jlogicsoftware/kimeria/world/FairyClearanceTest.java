package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.ui.FairyGuide;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #728: the fairy at the hero's shoulder never sits inside a wall. At the start of {@code forest-1-escalators} the hero stands 20 px from the
 * room's left wall (x 0-16) facing right, so her usual side (his left) put her into it, and at the start of {@code forest-1-traps} (wall x 640-656) as well; she keeps to his other shoulder instead.
 * World Y grows downward; her frame is 16 px square, centred on {@link FairyGuide#x()}, {@link FairyGuide#y()}.
 */
class FairyClearanceTest {
    private static final float STEP = HeadlessLevelHarness.STEP, HALF = 8f;
    private static final int SETTLE = 120, ESCALATORS = 2, ROOMS = 12;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level forest1() { return new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new); }

    private static String solidAt(Level level, FairyGuide fairy) {
        for (CollisionBlock b : level.ground.collisionBlocks) {
            if (!b.isActive() || b.isPlatform() || b.isQuickSand()) continue;
            if (b.getX() < fairy.x() + HALF && b.getX() + b.getWidth() > fairy.x() - HALF
                && b.getY() < fairy.y() + HALF && b.getY() + b.getHeight() > fairy.y() - HALF) return "block x " + b.getX() + ".." + (b.getX() + b.getWidth()) + " y " + b.getY() + ".." + (b.getY() + b.getHeight());
        }
        return null;
    }

    private void settle(Level level) { for (int i = 0; i < SETTLE; i++) level.update(STEP); }

    @Test void atTheEscalatorsStartSheIsClearOfTheLeftWall() {
        Level level = forest1();
        for (int i = 0; i < ESCALATORS; i++) level.enterNextRoom(player()); // forest-1-mob -> deadfall -> escalators
        settle(level);
        FairyGuide fairy = level.fairy();
        assertNotEquals(FairyGuide.Mode.HIDDEN, fairy.mode(), "she is out beside him");
        assertTrue(level.player.facingRight, "he starts facing the room, with the wall behind him");
        assertNull(solidAt(level, fairy), "she is inside a wall at " + fairy.x() + ", " + fairy.y());
        assertTrue(fairy.x() > level.player.centerX(), "she keeps to his right shoulder, the room side");
    }

    @Test void atTheStartOfEveryForest1RoomSheIsClearOfTheWalls() {
        Level level = forest1();
        for (int room = 0; room < ROOMS; room++) {
            settle(level);
            assertNull(solidAt(level, level.fairy()), "room " + room + ": she is inside a solid at " + level.fairy().x() + ", " + level.fairy().y());
            if (room < ROOMS - 1) level.enterNextRoom(player());
        }
    }
}
