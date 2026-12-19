package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The camera in the first tall cave (#981, D309): {@code forest-burrow-cave} is 544 px high and entered at its top. The camera follows the hero
 * down and up, never leaves the room, and does not jump when he arrives. World Y grows downward: a smaller camera top is higher.
 */
class TallCaveCameraTest extends Forest2CaveRouteHero {
    private static final float VIEW = 360, SHAKE_FREE_STEP = 6;

    private Level tall() {
        Level level = cave("forest-burrow", CAVE);
        assertEquals(544, level.ground.bounds().height, 0f, "the tall cave");
        return level;
    }

    /** The hero's learned way, frame by frame, with the camera's top after each one. */
    private float[] cameraAlong(Level level, CaveHero hero, int frames) {
        float[] top = new float[frames];
        for (int f = 0; f < frames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            top[f] = h.camera.y;
            if (level.atRoomExit()) return java.util.Arrays.copyOf(top, f + 1);
        }
        return top;
    }

    @Test void theHeroArrivesOnTheTopLedgeWithTheCameraAtTheTopOfTheRoom() {
        Level level = tall();
        Rectangle room = level.ground.bounds();
        level.update(STEP);
        Rectangle body = level.player.hitboxBounds();
        assertTrue(level.player.isOnGround(), "he stands on the ledge after one frame, not in the air");
        assertEquals(144, body.y + body.height, 0f, "his feet are on the top ledge (x 16-80 @144)");
        assertTrue(body.x >= 16 && body.x + body.width <= 80, "his body lies over the ledge: x " + body.x);
        assertEquals(room.y, h.camera.y, 0f, "the camera's top is the room's top: the ledge is in the picture");
        float before = h.camera.y;
        for (int f = 0; f < 120; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertEquals(before, h.camera.y, 0f, "no jump while he stands: frame " + f); }
    }

    @Test void theCameraFollowsTheHeroDownTheLeftSideAndStaysInTheRoom() {
        Level level = tall();
        Rectangle room = level.ground.bounds();
        float[] top = cameraAlong(level, ForestBurrowCaveRoute.out(level, 0, null), 60 * 30);
        assertTrue(level.atRoomExit());
        float lowest = 0, previous = top[0];
        for (float t : top) {
            assertTrue(t >= room.y - 1e-3f && t <= room.y + room.height - VIEW + 1e-3f, "camera top " + t + " inside the room");
            assertTrue(Math.abs(t - previous) <= SHAKE_FREE_STEP, "no jump: " + previous + " to " + t);
            lowest = Math.max(lowest, t);
            previous = t;
        }
        assertEquals(room.y + room.height - VIEW, lowest, 0f, "on the floor the camera sits at the room's bottom");
    }

    @Test void theCameraFollowsTheHeroBackUpTheRightSide() {
        Level level = tall();
        Rectangle room = level.ground.bounds();
        CaveHero hero = ForestBurrowCaveRoute.withThePage(level, 0, null);
        float low = 0, onTheLastLedge = Float.NaN, previous = room.y;
        for (int f = 0; f < 60 * 40 && !level.atRoomExit(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            float t = h.camera.y, feet = level.player.hitboxBounds().y + level.player.hitboxBounds().height;
            assertTrue(t >= room.y - 1e-3f && t <= room.y + room.height - VIEW + 1e-3f, "camera top " + t + " inside the room");
            assertTrue(Math.abs(t - previous) <= SHAKE_FREE_STEP, "no jump: " + previous + " to " + t);
            assertTrue(feet > t && feet < t + VIEW + 16, "the hero's feet (" + feet + ") are in the picture (camera top " + t + ")");
            low = Math.max(low, t);
            if (level.player.isOnGround() && Math.abs(feet - 224) < 1 && level.player.hitboxBounds().x + 7 - room.x > 740) onTheLastLedge = t;
            previous = t;
        }
        assertTrue(level.atRoomExit());
        assertTrue(low > room.y + room.height - VIEW - 20, "down on the floor the camera comes (nearly) to the room's bottom (top " + low + ")");
        assertTrue(onTheLastLedge < 60, "on the page's ledge the camera has come back up (top " + onTheLastLedge + ")");
    }

    @Test void aFallStopsWithTheCameraStillInsideTheRoom() {
        Level level = tall();
        Rectangle room = level.ground.bounds();
        CaveHero hero = ForestBurrowCaveRoute.walker(level);
        for (int f = 0; f < 60 * 12; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            assertTrue(h.camera.y >= room.y - 1e-3f && h.camera.y <= room.y + room.height - VIEW + 1e-3f, "camera top " + h.camera.y);
            if (level.player.isGotHit()) break;
        }
    }

    /**
     * D71, D194: a stone is seen at rest before it warns. Along each learned way, frame by frame with the real camera (the follow's rise slack and its ease, not
     * {@code roomCameraTarget}), at the frame a stone starts to warn and at the frame it starts to fall, the stone's lip lies within the
     * {@value FallingTrapLayout#MAX_START_ABOVE_LIP} px a forest room hides of the picture's top. The way out meets the two stones over the second ledge, the way with
     * the page the other five; the load gate holds the same for every stone with the rise slack as the worst case ({@link FallingTrapLayout#lipInView}).
     */
    @Test void everyStoneHangsInTheViewWhenItWarnsAndWhenItFalls() {
        java.util.Map<Float, Float> worst = new java.util.TreeMap<>();   // stone x -> the most its lip lay over the picture's top
        for (boolean page : new boolean[]{false, true}) {
            Level level = tall();
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            CaveHero hero = page ? ForestBurrowCaveRoute.withThePage(level, 0, null) : ForestBurrowCaveRoute.out(level, 0, null);
            java.util.List<FallingStone> stones = new java.util.ArrayList<>();
            for (var o : level.objects) if (o instanceof FallingStone s) stones.add(s);
            FallingStone.State[] before = new FallingStone.State[stones.size()];
            for (int f = 0; f < 60 * 40 && !level.atRoomExit() && !level.player.isGotHit(); f++) {
                h.held.clear();
                h.pressed.clear();
                hero.drive(h.held, h.pressed);
                level.update(STEP);
                for (int k = 0; k < stones.size(); k++) {
                    FallingStone s = stones.get(k);
                    var now = s.state();
                    if (before[k] != null && now != before[k] && (now == FallingStone.State.WARNING || now == FallingStone.State.FALLING))
                        worst.merge(s.position.x, h.camera.y - s.lipBounds().y, Math::max);   // positive: the lip is that far over the picture's top
                    before[k] = now;
                }
            }
        }
        assertEquals(7, worst.size(), "every stone of the cave is met on a learned way");
        for (var e : worst.entrySet())
            assertTrue(e.getValue() <= FallingTrapLayout.MAX_START_ABOVE_LIP, "stone at x " + e.getKey() + " warns or falls with its lip " + e.getValue() + " px over the picture's top");
    }
}
