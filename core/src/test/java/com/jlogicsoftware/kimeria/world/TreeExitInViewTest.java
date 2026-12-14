package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #728: the level's end on the crown of {@code forest-1-tree} is fully in view. The room is 368 px tall and the view 360, so the camera top is
 * at best room y 0 when the hero climbs; the amber portal on the crown's checkpoint (x 3240, y 32, 16 by 32) is an oval of half height 20 whose
 * farthest motes fall in from twice that round its centre. Before D167 the crown stood at y 32 and its portal reached 24 px over the room top.
 * World Y grows downward, so "over the top" is a negative y.
 */
class TreeExitInViewTest {
    /** {@code PortalFx}'s outermost ring (its infall motes start at twice the oval's radius). */
    private static final float OUTER_RHO = 2f;
    private static final int TREE_ROOM = 11;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.visualEffects(true); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }

    @Test void theLevelEndPortalOnTheCrownLiesInsideTheViewAtTheHighestCamera() {
        Level level = new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new);
        for (int i = 0; i < TREE_ROOM; i++) level.enterNextRoom(player());
        PortalFx portal = level.portal();
        assertTrue(portal.placed() && portal.levelEnd(), "the amber portal marks the level's end");
        Rectangle room = level.currentRoomBounds();
        float top = portal.centreY() - OUTER_RHO * portal.radiusY();
        level.player.position.set(portal.centreX() - 24, portal.centreY() + 16 - 40); // standing on the crown: feet at its top (y 64), 40 px figure
        Vector2 camera = level.player.roomCameraTarget();
        assertEquals(room.y, camera.y, 1e-3, "the highest camera top is the room's top");
        assertTrue(top >= camera.y + 4, "the portal's outermost motes (y " + top + ") stay at least 4 px under the screen top (y " + camera.y + ")");
    }
}
