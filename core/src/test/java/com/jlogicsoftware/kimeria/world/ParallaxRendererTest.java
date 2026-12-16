package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.tiled.ForegroundGroup;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The parallax maths (docs/ART_DIRECTION.md, "Forest look and parallax layers") and the draw order of a real forest-1 frame (#236). */
class ParallaxRendererTest {
    private static final String CAVE = "forest-1-guard-cave";
    private static final float VIEW_W = 640, VIEW_H = 360, FLOOR_CAMERA_TOP = 8, MOB_X = Forest1MobTest.ROOM_X, CAVE_X = RoomEdge.x("forest-1", CAVE);
    private static final double FOREGROUND = 1.6, NEAR = 2.2, MID = 0.4, FAR = 0.15, GROVE = 0.25;
    private static final int DRAW_LOG = 200_000;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    @Test void theHorizontalOffsetIsTheFactorTimesTheCameraFromTheOriginNotSnapped() {
        assertEquals(0f, screenX(0, 0, 12345.5f, 0), 1e-3f, "factor 0: fixed on screen");
        assertEquals(-48f, screenX(0, FAR, 320, 0), 1e-3f);
        assertEquals(-0.4f, screenX(0, MID, 1, 0), 1e-3f, "not rounded to 0 (#678)");
        assertEquals(-0.8f, screenX(0, MID, 2, 0), 1e-3f, "not rounded to 1");
        assertEquals(-2.5f, screenX(0, GROVE, 10, 0), 1e-3f);
        assertEquals(2.5f, screenX(0, GROVE, -10, 0), 1e-3f);
        assertEquals(-0.48f, screenX(0, FOREGROUND, MOB_X + 0.3f, MOB_X), 1e-3f, "a fraction of a pixel of camera");
    }

    /** Screen x of the layer point {@code x} at the camera's left edge {@code camX}. */
    private static float screenX(float x, double factor, float camX, double originX) { return ParallaxRenderer.worldX(x, factor, camX, originX) - camX; }

    @Test void aFactorOfOneIsThePlayLayerWhateverTheCamera() {
        for (float cam : new float[]{0, 0.3f, 7, 1023.7f, 8000}) {
            assertEquals(100f, ParallaxRenderer.worldX(100, 1, cam, 0));
            assertEquals(MOB_X + 100, ParallaxRenderer.worldX(100, 1, cam, MOB_X), "relative to its room");
        }
        for (int top : new int[]{0, 8}) assertEquals(96f, ParallaxRenderer.worldY(96, 1, top, FLOOR_CAMERA_TOP));
    }

    @Test void screenXAndYFollowTheCardFormulas() {
        // screenX = (x - roomX) - f * (camX - roomX): the foreground of the mob room (x 10560), a camera 80 px into it, an object 120 px into the room
        int camX = (int) MOB_X + 80;
        float screen = ParallaxRenderer.worldX(120, FOREGROUND, camX, MOB_X) - camX;
        assertEquals(120 - 1.6 * (camX - MOB_X), screen, 1e-3);
        assertEquals(-8f, screen);
        // map-wide layers have origin 0: a 0.4 layer at camera 1000 trails by 400
        assertEquals(-400f, ParallaxRenderer.worldX(0, MID, 1000, 0) - 1000);
        // vertical: screenY = (y - originY) - f * (camTop - originY); the steady frame is the authored one, a hero standing high lifts the
        // camera top by up to 8 px (the room is 8 px taller than the view): a 0.4 layer lags 3.2 px
        assertEquals(64f - FLOOR_CAMERA_TOP, ParallaxRenderer.worldY(64, MID, 8, FLOOR_CAMERA_TOP) - 8);
        assertEquals(64f - FLOOR_CAMERA_TOP + 3.2f, ParallaxRenderer.worldY(64, MID, 0, FLOOR_CAMERA_TOP) - 0, 1e-3f, "camera top 0: 0.4 x 8 = 3.2, not snapped (#678)");
    }

    @Test void theFloorCameraTopOfARoomIsItsBottomMinusTheView() {
        assertEquals(8f, ParallaxRenderer.originY(new Rectangle(0, 0, 800, 368), VIEW_H));
        assertEquals(1008f, ParallaxRenderer.originY(new Rectangle(0, 1000, 640, 368), VIEW_H));
    }

    @Test void cloudDriftIsFractionalAndWrapsBelowItsLength() {
        assertEquals(0f, ParallaxRenderer.driftOffset(0f, 1024f));
        assertEquals(2.5f, ParallaxRenderer.driftOffset(2.5f, 1024f), "not snapped to a whole pixel");
        assertEquals(1023.5f, ParallaxRenderer.driftOffset(1023.5f, 1024f));
        assertEquals(0.5f, ParallaxRenderer.driftOffset(1024.5f, 1024f), "wrapped below the length");
        assertEquals(1023.5f, ParallaxRenderer.driftOffset(-0.5f, 1024f), "never negative");
        assertEquals(0f, ParallaxRenderer.driftOffset(12f, 0f), "a layer without wrap does not drift");
        float tiny = ParallaxRenderer.driftOffset(-1e-6f, 1024f);
        assertTrue(tiny >= 0f && tiny < 1024f, "a tiny negative drift stays inside [0, wrap): " + tiny);
    }

    @Test void aNegativeDriftLayerStaysWithinItsWrap() {
        TiledMapData map = forest1();
        int clouds = indexOfLayer(map, "clouds");
        map.sceneryLayers.get(clouds).driftX = -3f;
        ParallaxRenderer renderer = new ParallaxRenderer(map);
        for (int i = 0; i < 5000; i++) {
            renderer.update(0.1f);
            float d = renderer.driftOf(clouds);
            assertTrue(d >= 0f && d < 1024f, "step " + i + ": " + d);
        }
    }

    @Test void theFractionalDriftReachesTheBatchDraw() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        int clouds = indexOfLayer(map, "clouds");
        Set<TextureRegion> cells = regionsOf(map.sceneryLayers.get(clouds));
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368), view = new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        draw(renderer, view, room);
        float before = leftmostScreenX(cells, view.x);
        renderer.update(0.05f);
        draw(renderer, view, room);
        assertEquals(0.15f, leftmostScreenX(cells, view.x) - before, 1e-3f, "3 px/s x 0.05 s = 0.15 px, not snapped");
    }

    /** The level as the game loads it (#977): the shared backdrop is {@code world}, every room has its own map with its own layers and foreground. */
    private LevelPlan plan;

    private TiledMapData forest1() {
        plan = LevelPlan.load(harness.assets(), "forest-1");
        return plan.world;
    }

    private RoomMap room(String name) {
        for (RoomMap r : plan.rooms) if (r.room.id().equals(name)) return r;
        throw new AssertionError(name);
    }

    /** A renderer of the backdrop, standing in the room {@code name}. */
    private ParallaxRenderer rendererIn(String name) {
        ParallaxRenderer renderer = new ParallaxRenderer(plan.world);
        renderer.enter(room(name));
        return renderer;
    }

    /** Where the backdrop's x 0 lies from the room's x 0: the room's own layers have their origin at the room, so a camera x is read from there. */
    private float backdropX() { return room("forest-1-mob").backdropX(); }

    private static SceneryLayer layer(TiledMapData map, String name) {
        for (SceneryLayer l : map.sceneryLayers) if (l.name.equals(name)) return l;
        throw new AssertionError(name);
    }

    private static Set<TextureRegion> regionsOf(SceneryLayer layer) {
        Set<TextureRegion> set = Collections.newSetFromMap(new IdentityHashMap<>());
        for (TextureRegion r : layer.cells) if (r != null) set.add(r);
        return set;
    }

    /** First recorded draw of a region of {@code regions} (its x), or NaN. */
    private float firstX(Set<TextureRegion> regions) {
        for (int i = 0; i < batch.drawnCount(); i++) if (regions.contains(batch.drawnRegion(i))) return batch.drawnX(i);
        return Float.NaN;
    }

    private void draw(ParallaxRenderer renderer, Rectangle view, Rectangle room) {
        batch.record(DRAW_LOG);
        renderer.renderBack(batch, view, ParallaxRenderer.originY(room, VIEW_H));
        renderer.renderFront(batch, view, room, ParallaxRenderer.originY(room, VIEW_H));
    }

    @Test void theMoonStaysAtTheSameScreenPositionAtEveryCamera() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        Set<TextureRegion> moon = regionsOf(layer(map, "moon"));
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368);
        float[] screen = new float[3];
        float[] cameras = {MOB_X, MOB_X + 77.3f, MOB_X + 159.5f};
        for (int i = 0; i < cameras.length; i++) {
            draw(renderer, new Rectangle(cameras[i], FLOOR_CAMERA_TOP, VIEW_W, VIEW_H), room);
            screen[i] = firstX(moon) - cameras[i];
        }
        assertEquals(screen[0], screen[1], 1e-3f); assertEquals(screen[0], screen[2], 1e-3f);
        assertEquals(27 * 16f, screen[0], "the first drawn tile of the moon on screen, the same in every world (the piece's corner tile at column 26 is transparent: no cell, no draw)");
    }

    /** The camera eases up and down slowly (D154): every layer glides with it, never in whole-pixel steps back and forth (#678). */
    @Test void everyLayerGlidesWhileTheCameraMovesVertically() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368), view = new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        TiledMapData own = room("forest-1-mob").map;
        ForegroundGroup sharp = own.foregroundGroups.get(0), near = nearGroupOf(own, sharp);
        for (int tenth = 80; tenth >= 0; tenth--) { // the room's whole vertical travel, in steps far below a world pixel
            view.y = tenth / 10f;
            draw(renderer, view, room);
            float travel = view.y - FLOOR_CAMERA_TOP;
            for (SceneryLayer layer : layersOf(map, own)) {
                if (isCave(layer)) continue;
                int cell = visibleCell(layer, view.x + originOf(layer, map));
                float authored = layer.offsetY + cell / layer.columns * map.tileHeight - FLOOR_CAMERA_TOP;
                assertDrawnAtScreenY(layer.cells[cell], view.y, authored - layer.parallaxY * travel, layer.name);
            }
            for (ForegroundGroup group : new ForegroundGroup[]{sharp, near}) {
                int piece = onScreenPiece(group);
                float top = group.flipY[piece] ? group.y[piece] + group.height[piece] : group.y[piece];
                assertDrawnAtScreenY(group.regions[piece], view.y, top - FLOOR_CAMERA_TOP - group.factorY * travel, group.name);
            }
        }
    }

    /** The camera follows the hero sideways by fractions of a pixel: every layer glides with it, never stepping back and forth (#678). */
    @Test void everyLayerGlidesWhileTheCameraMovesSideways() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368), view = new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        TiledMapData own = room("forest-1-mob").map;
        ForegroundGroup sharp = own.foregroundGroups.get(0), near = nearGroupOf(own, sharp);
        for (int tenth = 0; tenth <= 100; tenth++) { // ten world pixels, in steps far below one
            view.x = MOB_X + 4 + tenth / 10f;   // near the room's first camera, where its edge art (`play-above`) is on screen
            draw(renderer, view, room);
            for (SceneryLayer layer : layersOf(map, own)) {
                if (isCave(layer)) continue;
                float camera = view.x + originOf(layer, map);
                int cell = visibleCell(layer, camera);
                double authored = layer.offsetX + cell % layer.columns * map.tileWidth;
                assertDrawnAtScreenX(layer.cells[cell], view.x, wrapped(layer, authored - layer.parallaxX * camera), layer.name);
            }
            for (ForegroundGroup group : new ForegroundGroup[]{sharp, near}) {
                int piece = onScreenPiece(group);
                float left = group.flipX[piece] ? group.x[piece] + group.width[piece] : group.x[piece];
                assertDrawnAtScreenX(group.regions[piece], view.x, left - group.factorX * (view.x - group.roomX), group.name);
            }
        }
    }

    /** The cave's rock (#960) is drawn only in a cave room, here {@code forest-1-guard-cave}: the same gliding, measured there, both ways at once. */
    @Test void theCaveLayersGlideInTheCave() {
        forest1();
        TiledMapData map = room(CAVE).map;   // its rock is a layer of the cave's own map
        ParallaxRenderer renderer = rendererIn(CAVE);
        Rectangle room = new Rectangle(CAVE_X, 0, 640, 368), view = new Rectangle(CAVE_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        int checked = 0;
        for (int tenth = 0; tenth <= 80; tenth++) {
            view.x = CAVE_X + tenth / 10f;
            view.y = tenth / 10f;
            batch.record(DRAW_LOG);
            renderer.renderBack(batch, view, ParallaxRenderer.originY(room, VIEW_H), null, true); // a cave room draws its rock only
            for (SceneryLayer layer : map.sceneryLayers) {
                if (!isCave(layer)) continue;
                int cell = visibleCell(layer, view.x);
                assertDrawnAtScreenX(layer.cells[cell], view.x, layer.offsetX + cell % layer.columns * map.tileWidth - layer.parallaxX * view.x, layer.name);
                float authored = layer.offsetY + cell / layer.columns * map.tileHeight - FLOOR_CAMERA_TOP;
                assertDrawnAtScreenY(layer.cells[cell], view.y, authored - layer.parallaxY * (view.y - FLOOR_CAMERA_TOP), layer.name);
                checked++;
            }
        }
        assertEquals(81 * 5, checked, "all five cave layers at every step");
    }

    private static boolean isCave(SceneryLayer layer) { return layer.name.startsWith("cave"); }

    /** The backdrop's layers, then the room's own (#977): the order they are drawn in. */
    private static java.util.List<SceneryLayer> layersOf(TiledMapData world, TiledMapData own) {
        java.util.List<SceneryLayer> all = new java.util.ArrayList<>(world.sceneryLayers);
        all.addAll(own.sceneryLayers);
        return all;
    }

    /** What to add to the camera's x to read it from the layer's x 0: the backdrop's own x 0 lies {@code backdropx} left of the room's, a room's layer starts at the room. */
    private float originOf(SceneryLayer layer, TiledMapData world) { return world.sceneryLayers.contains(layer) ? backdropX() : 0; }

    private void assertDrawnAtScreenX(TextureRegion region, float camLeft, double screenX, String what) {
        float closest = Float.POSITIVE_INFINITY;
        for (int i = 0; i < batch.drawnCount(); i++) {
            if (batch.drawnRegion(i) != region) continue;
            float off = (float) (batch.drawnX(i) - camLeft - screenX);
            if (Math.abs(off) < Math.abs(closest)) closest = off;
        }
        assertEquals(0f, closest, 2e-3f, what + " at camera left " + camLeft + " is off its gliding place");
    }

    /** A backdrop layer is one period of a pattern drawn in copies (#977): the screen x of the copy nearest the view's left edge. */
    private static double wrapped(SceneryLayer layer, double screenX) {
        return layer.wrapX <= 0 ? screenX : screenX - layer.wrapX * Math.floor((screenX + 16) / layer.wrapX);
    }

    /** The index of a cell of the layer on screen at the camera x {@code camX}, in a row drawn at every vertical position (a one-row layer's only row). */
    private static int visibleCell(SceneryLayer layer, float camX) {
        for (int i = 0; i < layer.cells.length; i++) {
            int row = i / layer.columns;
            double screenX = wrapped(layer, layer.offsetX + i % layer.columns * 16 - layer.parallaxX * camX);
            if (layer.cells[i] != null && (layer.rows == 1 || row >= 4 && row <= 18) && screenX > -16 && screenX < VIEW_W) return i;   // partly on screen counts
        }
        throw new AssertionError("nothing of " + layer.name + " is on screen at " + camX);
    }

    private void assertDrawnAtScreenY(TextureRegion region, float camTop, double screenY, String what) {
        float closest = Float.POSITIVE_INFINITY;
        for (int i = 0; i < batch.drawnCount(); i++) {
            if (batch.drawnRegion(i) != region) continue;
            float off = (float) (batch.drawnY(i) - camTop - screenY);
            if (Math.abs(off) < Math.abs(closest)) closest = off;
        }
        assertEquals(0f, closest, 1e-3f, what + " at camera top " + camTop + " is off its gliding place");
    }

    private static ForegroundGroup nearGroupOf(TiledMapData map, ForegroundGroup sharp) {
        for (ForegroundGroup g : map.foregroundGroups) if (g.name.equals(sharp.name.replace("foreground-", "foreground-near-"))) return g;
        throw new AssertionError("no near group for " + sharp.name);
    }

    @Test void theNearGroupMovesFasterThanTheSharpForeground() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        TiledMapData own = room("forest-1-mob").map;
        ForegroundGroup sharp = own.foregroundGroups.get(0), near = nearGroupOf(own, sharp);
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368);
        int camera = 100;
        // a piece of each group that stays on screen at both cameras, drawn at the group's own factor: screenX = x - f * (camX - roomX)
        for (ForegroundGroup group : new ForegroundGroup[]{sharp, near}) {
            double factor = group == near ? NEAR : FOREGROUND;
            Set<TextureRegion> first = Collections.newSetFromMap(new IdentityHashMap<>());
            int piece = onScreenPiece(group);
            first.add(group.regions[piece]);
            draw(renderer, new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H), room);
            assertEquals(group.x[piece], firstX(first) - MOB_X, 1e-3f, group.name + " at the room's first camera");
            draw(renderer, new Rectangle(MOB_X + camera, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H), room);
            assertEquals(group.x[piece] - factor * camera, firstX(first) - (MOB_X + camera), 1e-3, group.name + " " + camera + " px along");
        }
    }

    /** The first piece standing 150 to 500 px into the room (none stands at 250 since the pit of #946): on screen at the room's first camera and 100 px along. */
    private static int onScreenPiece(ForegroundGroup group) {
        for (int i = 0; i < group.count; i++) if (group.x[i] >= 150 && group.x[i] <= 500) return i;
        throw new AssertionError("no piece of " + group.name + " in the middle of the room");
    }

    private static int indexOfLayer(TiledMapData map, String name) { return map.sceneryLayers.indexOf(layer(map, name)); }

    /** The smallest on-screen x (from the camera) of any draw of {@code regions}, NaN when none. */
    private float leftmostScreenX(Set<TextureRegion> regions, float camera) {
        float best = Float.NaN;
        for (int i = 0; i < batch.drawnCount(); i++) {
            float x = batch.drawnX(i) - camera;
            if (regions.contains(batch.drawnRegion(i)) && x >= 0 && (Float.isNaN(best) || x < best)) best = x;
        }
        return best;
    }

    @Test void cloudsDriftWithTimeNotWithTheCamera() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        int clouds = indexOfLayer(map, "clouds");
        Set<TextureRegion> cells = regionsOf(map.sceneryLayers.get(clouds));
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368);
        Rectangle view = new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        assertEquals(0f, renderer.driftOf(clouds));
        draw(renderer, view, room);
        float at0 = leftmostScreenX(cells, view.x);
        for (int i = 0; i < 100; i++) renderer.update(0.1f);   // 10 s at 3 px/s
        assertEquals(30f, renderer.driftOf(clouds), 0.01f);
        draw(renderer, view, room);
        float at10 = leftmostScreenX(cells, view.x);
        assertNotEquals(at0, at10, "the clouds moved");
        view.x += 50;   // the camera moves, the clouds do not follow it
        draw(renderer, view, room);
        assertEquals(at10, leftmostScreenX(cells, view.x), "the camera does not move the clouds on screen");
        for (int i = 0; i < 4000; i++) renderer.update(0.1f);   // 400 s: past one wrap (1024 / 3 = 341 s)
        assertTrue(renderer.driftOf(clouds) >= 0 && renderer.driftOf(clouds) < 1024);
        assertEquals(3 * 410f - 1024f, renderer.driftOf(clouds), 0.5f);
        for (int i = 0; i < map.sceneryLayers.size(); i++) if (i != clouds) assertEquals(0f, renderer.driftOf(i), "only the clouds drift");
    }

    @Test void aLevelFrameDrawsSceneryThenPlayThenTheRoomsForeground() {
        Rectangle view = new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        Level level = harness.room("forest-1", "forest-1-mob", () -> view);
        TiledMapData world = level.worldMap(), map = level.map();   // the backdrop's layers, and the room's own map (#977)
        batch.record(DRAW_LOG);
        level.render(batch, view);
        int count = batch.drawnCount();
        assertTrue(count > 0 && count < DRAW_LOG, "the log must hold the whole frame: " + count);
        Set<TextureRegion> sky = regionsOf(layer(world, "sky")), mid = regionsOf(layer(world, "mid"));
        assertTrue(sky.contains(batch.drawnRegion(0)), "the first thing drawn is the sky");
        ForegroundGroup mob = map.foregroundGroups.get(0), near = nearGroupOf(map, mob);
        ForegroundGroup escalators = roomMap(level, "forest-1-escalators").map.foregroundGroups.get(0), traps = roomMap(level, "forest-1-traps").map.foregroundGroups.get(0);
        Set<TextureRegion> front = Collections.newSetFromMap(new IdentityHashMap<>()), giants = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < mob.count; i++) front.add(mob.regions[i]);
        for (int i = 0; i < near.count; i++) { front.add(near.regions[i]); giants.add(near.regions[i]); }
        Set<TextureRegion> other = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < traps.count; i++) if (!front.contains(traps.regions[i])) other.add(traps.regions[i]);
        for (int i = 0; i < escalators.count; i++) if (!front.contains(escalators.regions[i])) other.add(escalators.regions[i]);
        assertTrue(giants.contains(batch.drawnRegion(count - 1)), "the last thing drawn is a giant leaf of this room's near group");
        int lastSharp = -1, firstGiant = count;
        for (int i = 0; i < count; i++) {
            if (giants.contains(batch.drawnRegion(i))) firstGiant = Math.min(firstGiant, i);
            else if (front.contains(batch.drawnRegion(i))) lastSharp = i;
        }
        assertTrue(lastSharp >= 0 && lastSharp < firstGiant, "the sharp pieces first, the giant leaves over them: " + lastSharp + " / " + firstGiant);
        int lastMid = -1, firstPlay = count, firstFront = count;
        TextureRegion terrain = map.tile(map.backgroundGrid[map.heightTiles - 1][(int) (MOB_X / 16) + 1]);
        for (int i = 0; i < count; i++) {
            TextureRegion r = batch.drawnRegion(i);
            if (mid.contains(r)) lastMid = i;
            if (r == terrain && batch.drawnY(i) >= 0 && batch.drawnY(i) < map.heightPx() && firstPlay == count) firstPlay = i;
            if (front.contains(r) && firstFront == count) firstFront = i;
            assertFalse(other.contains(r), "another room's foreground piece was drawn");
        }
        assertTrue(lastMid >= 0 && lastMid < firstPlay, "the back layers come before the play layer");
        assertTrue(firstPlay < firstFront, "the foreground comes after the play layer");
    }

    private static RoomMap roomMap(Level level, String name) {
        for (RoomMap r : level.roomMaps()) if (r.room.id().equals(name)) return r;
        throw new AssertionError(name);
    }

    @Test void everyForestRoomSharesOneFloorCameraTop() {
        // the claim "map-wide layers never jump at a room change" holds only while this does (ParallaxRenderer javadoc)
        forest1();
        float first = Float.NaN;
        int rooms = 0;
        for (RoomLayout.Room room : plan.layout.rooms.subList(0, plan.layout.linearCount)) {   // the straight list, as the old map's Room objects
            float origin = ParallaxRenderer.originY(room.bounds(), VIEW_H);
            if (rooms++ == 0) first = origin;
            assertEquals(first, origin, "room " + room.id() + " has another floor camera top: the scenery would shift on entering it");
        }
        assertTrue(rooms > 1);
    }

    @Test void theCullRectangleHasATileOfSlackSoAShakenCameraNeverShowsAGap() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        Rectangle room = new Rectangle(MOB_X, 0, 800, 368);
        float shaken = ScreenShake.BLAST_AMPLITUDE_PX;   // the largest shake moves the camera after visibleWorldRect was taken: the view is stale by that much
        Rectangle view = new Rectangle(MOB_X + 100, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        draw(renderer, view, room);
        SceneryLayer grove = layer(map, "grove");
        Set<TextureRegion> cells = regionsOf(grove);
        float leftmost = Float.POSITIVE_INFINITY, rightmost = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < batch.drawnCount(); i++) {
            if (!cells.contains(batch.drawnRegion(i))) continue;
            leftmost = Math.min(leftmost, batch.drawnX(i)); rightmost = Math.max(rightmost, batch.drawnX(i) + 16);
        }
        assertTrue(leftmost <= view.x - shaken, "the left edge of the grove reaches past the stale view: " + leftmost);
        assertTrue(rightmost >= view.x + view.width + shaken, "and so does the right edge: " + rightmost);
    }

    @Test void aLayerWithOpacityRestoresTheBatchColourItFound() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        map.sceneryLayers.get(0).opacity = 0.5f;
        com.badlogic.gdx.graphics.Color found = new com.badlogic.gdx.graphics.Color(0.25f, 0.5f, 0.75f, 0.9f);
        batch.setColor(found);
        float packed = batch.getPackedColor();
        draw(renderer, new Rectangle(MOB_X, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H), new Rectangle(MOB_X, 0, 800, 368));
        assertEquals(packed, batch.getPackedColor(), "the colour in force before the layers is the colour after them, not white");
    }

    @Test void aRoomWithoutAForegroundDrawsNoForegroundButKeepsTheScenery() {
        TiledMapData map = forest1();
        ParallaxRenderer renderer = rendererIn("forest-1-mob");
        Rectangle room = new Rectangle(1700, 0, 640, 368), view = new Rectangle(1700, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
        draw(renderer, view, room);
        Set<TextureRegion> front = Collections.newSetFromMap(new IdentityHashMap<>());
        for (RoomMap each : plan.rooms) for (ForegroundGroup g : each.map.foregroundGroups) for (int i = 0; i < g.count; i++) front.add(g.regions[i]);   // every room's pieces, as the old map held them all
        for (int i = 0; i < batch.drawnCount(); i++) assertFalse(front.contains(batch.drawnRegion(i)));
        assertTrue(batch.drawnCount() > 0);
    }
}
