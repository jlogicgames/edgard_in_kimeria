package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-boss} of forest-4: the room itself, its place in the map and its entrance (#261, #572). The way into it is
 * {@link ForestFlightTest}'s, the fight has the {@code Boss...Test} classes.
 */
class ForestBossTest {
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }

    private RangedStock emptyStock() { RangedStock s = new RangedStock(); s.restore(0); return s; }

    @Test void theBossRoomWasOnlyTranslatedBy448() {
        Level l = new Level(h.assets(), h.game(), player(), "forest-4", Rectangle::new, emptyStock());
        while (l.hasNextRoom()) l.enterNextRoom(player()); // the boss is the last linear room (#856 put forest-fork before it)
        assertEquals(96, l.ground.bounds().x, .01f); // the boss's map keeps 96 px of view on the room's left
        assertEquals(448, l.ground.bounds().width, .01f);
        assertEquals(176, l.player.position.x, .01f); // 80 px into the room
        assertEquals(256, l.player.position.y, .01f); // #572: the entrance stands on the 320 floor line (it was authored at 304, 32 px inside the floor)
    }
}
