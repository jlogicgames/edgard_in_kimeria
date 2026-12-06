package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The falling stones of the two cave side rooms (#873, the author's addition of 2026-12-06): five in {@code forest-copse-den},
 * four in {@code forest-fork-den}, all landing on the floor, none by the start or the portals. Each is driven alone (the monsters
 * and roots are taken out of the room), so a death is the stone's. World Y grows downward: the room top is y 0, the floor top y 304.
 */
class DenFallingStonesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, CAMERA_TOP = 8;
    private static final float CLEAR_OF_START = 48;
    private static final int[] COPSE = {128, 216, 312, 440, 520}, FORK = {128, 216, 352, 496};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level den(String side) {
        RoomLayout layout = h.room("forest-2", "forest-copse").roomLayout;
        RoomLayout.Decoy decoy = layout.decoyNamed(side);
        Level level = h.room("forest-2", layout.rooms.get(decoy.longRoom()).id());
        level.player.position.set(decoy.rect().x + decoy.rect().width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
            decoy.rect().y + decoy.rect().height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals(side, level.currentRoomName());
        return level;
    }

    private static List<FallingStone> stones(Level level) {
        List<FallingStone> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof FallingStone s) found.add(s);
        found.sort(Comparator.comparingDouble(s -> s.bodyBounds().x));
        return found;
    }

    private void check(String side, int[] columns) {
        Level level = den(side);
        Rectangle room = level.currentRoomBounds();
        RoomLayout.Room data = level.roomLayout.rooms.stream().filter(r -> r.id().equals(side)).findFirst().orElseThrow();
        float startRight = data.entrance().x + Player.BODY_OFFSET_X + Player.BODY_WIDTH;
        List<FallingStone> stones = stones(level);
        assertEquals(columns.length, stones.size(), side);
        for (int i = 0; i < columns.length; i++) {
            FallingStone s = stones.get(i);
            String where = side + " stone " + columns[i];
            assertEquals(room.x + columns[i], s.bodyBounds().x, 0.01f, where);
            assertEquals(room.y, s.bodyBounds().y, 0.01f, where + ": from the room top");
            assertEquals(CAMERA_TOP, s.lipBounds().y, 0.01f, where + ": the lip at the camera's top edge");
            assertEquals(FLOOR, s.landingBottom(), 0.01f, where + ": it lands on the floor, never on a platform");
            assertTrue(s.zone().x - startRight >= CLEAR_OF_START - Player.BODY_WIDTH, where + ": the start is outside its zone");
            assertTrue(s.bodyBounds().x - startRight >= CLEAR_OF_START, where + ": it lands clear of the start");
            assertTrue(s.bodyBounds().x + s.bodyBounds().width <= data.exit().x, where + ": it lands short of the portal");
        }
    }

    @Test void theStonesStandWhereTheCardsPutThem() {
        check("forest-copse-den", COPSE);
        check("forest-fork-den", FORK);
    }

    /** The den with the stones alone: nothing else can hit the hero. */
    private Level stonesOnly(String side) {
        Level level = den(side);
        level.objects.removeIf(o -> !(o instanceof FallingStone));
        return level;
    }

    private static void stand(Level level, float centerX) {
        level.player.position.set(centerX - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, FLOOR - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
    }

    @Test void aHeroWhoStandsUnderAStoneIsHitByIt() {
        for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
            for (int i = 0; i < stones(stonesOnly(side)).size(); i++) {
                Level level = stonesOnly(side);
                FallingStone s = stones(level).get(i);
                stand(level, s.bodyBounds().x + s.bodyBounds().width / 2);
                int frames = 0;
                while (!level.player.isGotHit() && frames++ < 180) level.update(STEP);
                String where = side + " stone at x " + s.bodyBounds().x;
                assertTrue(level.player.isGotHit(), where);
                assertNotEquals(FallingTrap.State.ARMED, s.state(), where);
                assertTrue(frames * STEP > 1.0f, where + ": the shadow warns for over a second first, " + frames * STEP + " s");
            }
        }
    }

    /** The recipe's zone starts 16 px before the column, so the stone lands behind a hero who keeps walking. */
    @Test void aHeroWhoKeepsWalkingTriggersEveryStoneAndIsHitByNone() {
        h.held.clear();
        h.pressed.clear();
        for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
            Level level = stonesOnly(side);
            h.held.add(Input.Keys.D);
            for (int f = 0; f < 60 * 10 && !level.atRoomExit(); f++) {
                level.update(STEP);
                assertFalse(level.player.isGotHit(), side + " frame " + f);
            }
            assertTrue(level.atRoomExit(), side);
            for (FallingStone s : stones(level)) assertNotEquals(FallingTrap.State.ARMED, s.state(), side + ": triggered at x " + s.bodyBounds().x);
            h.held.clear();
        }
    }
}
