package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.CrownGlintFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A cave side room (#873, docs/ART_DIRECTION.md "Cave side rooms"): every side room of the forest is a cave and no room of the
 * route is; a cave draws its rock and no forest layer, starts no gust and lights no glint. World Y grows downward.
 */
class CaveSideRoomTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float VIEW_W = 640, VIEW_H = 360, FLOOR_CAMERA_TOP = 8;
    private static final int SECONDS = 30, FRAMES = (int) (SECONDS / STEP), DRAW_LOG = 200_000;
    private static final String[] FOREST_LAYERS = {"sky", "stars", "moon", "clouds", "far", "grove", "mid"};
    private static final String[] ROCK_LAYERS = {"cave", "cave-grain", "cave-far", "cave-face", "cave-rock"};
    /** {map, side room} of every cave of the forest. */
    private static final String[][] CAVES = {{"forest-1", "forest-1-guard-cave"}, {"forest-1", "forest-1-hive-cave"}, {"forest-1", "forest-1-tree-cave"}, {"forest-3", "forest-copse-den"}, {"forest-3", "forest-fork-den"}, {"forest-2", "forest-weir-den"}, {"forest-2", "forest-burrow-cave"}, {"forest-2", "forest-verge-den"}};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.visualEffects(true); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    @Test void everySideRoomOfTheForestIsACaveAndNoRoomOfTheRoute() {
        int sides = 0;
        for (String name : new String[]{"forest-0", "forest-1", "forest-2", "forest-3", "forest-4"}) {
            RoomLayout layout = LevelPlan.load(h.assets(), name).layout;
            for (int i = 0; i < layout.rooms.size(); i++) {
                assertEquals(layout.isSide(i), layout.rooms.get(i).cave(), layout.rooms.get(i).id());
                if (layout.isSide(i)) sides++;
            }
        }
        assertEquals(19, sides, "the guard, hive and tree caves, the copse den, the fork den, the tumble cave, the ruts cave, the thicket cave, the weir den, the burrow cave, the verge den, the two wolf dens (teeth in forest-3, midges in forest-4, #995) and the six of forest-4 (noose, roots, logs, combs, scar, pale)");
    }

    @Test void onlyASideRoomMayBeACave() {
        TiledMapData map = TiledMapData.load("tiles/bomb-rooms-test/bombs.tmx", h.assets());
        for (TiledObject marker : map.layer("Rooms")) if ("Room".equals(marker.type)) {
            marker.properties.put(RoomLayout.CAVE, "true");
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> new RoomLayout(List.of(map), List.of(), List.of("here")));
            assertTrue(refused.getMessage().contains("Only a side room can be a cave"), refused.getMessage());
            return;
        }
        fail("the map has rooms");
    }

    @Test void aCaveInAMapWithoutItsRockLayersFailsTheLoad() {
        TiledMapData map = TiledMapData.load("tiles/forest/forest-copse-den.tmx", h.assets());
        ParallaxRenderer.refuseACaveWithoutRock(map); // as shipped it has its rock
        map.sceneryLayers.removeIf(layer -> Boolean.parseBoolean(layer.properties.get(RoomLayout.CAVE)));
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> ParallaxRenderer.refuseACaveWithoutRock(map));
        assertTrue(refused.getMessage().contains("forest-copse-den"), refused.getMessage());
        h.roomOf("forest-0", 0); // no cave and no rock layer: such a level loads as before
    }

    @Test void aCaveStartsNoGustAndLightsNoGlintAndTheRoomOutsideStillDoes() {
        for (String[] cave : CAVES) {
            String name = cave[0], side = cave[1];
            Rectangle view = new Rectangle(0, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H);
            RoomLayout layout = LevelPlan.load(h.assets(), name).layout;
            RoomLayout.Decoy decoy = layout.decoyNamed(side);
            Level level = h.room(name, layout.rooms.get(decoy.longRoom()).id(), () -> view);

            view.x = decoy.rect().x - VIEW_W / 2; // outside, the wind blows: the control
            int before = level.wind().gust();
            for (int f = 0; f < FRAMES; f++) level.update(STEP);
            assertTrue(level.wind().gust() > before, "the long room of " + side + " has its gusts");

            level.player.position.set(decoy.rect().x + decoy.rect().width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
                decoy.rect().y + decoy.rect().height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
            level.beginLeaving();
            level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
            assertEquals(side, level.currentRoomName());

            view.x = level.ground.bounds().x;
            int entered = level.wind().gust();
            for (int f = 0; f < FRAMES; f++) {
                level.update(STEP);
                for (int d = 0; d < CrownGlintFx.DEPTHS; d++) assertEquals(0, level.glints().particles(d).count(), side + " frame " + f);
            }
            assertEquals(entered, level.wind().gust(), side + ": no gust runs in a cave");
        }
    }

    @Test void aCaveDrawsItsRockAndNoForestLayerAndAForestRoomDrawsNoRock() {
        for (String name : new String[]{"forest-1", "forest-2", "forest-3", "forest-4"}) drawsItsRockOnly(name);
    }

    private void drawsItsRockOnly(String mapName) {
        LevelPlan plan = LevelPlan.load(h.assets(), mapName);
        for (RoomMap cavern : plan.rooms) {
            RoomLayout.Room room = cavern.room;
            if (!room.cave()) continue;
            TiledMapData map = cavern.map;
            RoomMap outside = plan.rooms.get(cavern.decoyTo.longRoom());
            ParallaxRenderer renderer = new ParallaxRenderer(plan.world);
            renderer.enter(outside);
            Set<TextureRegion> forest = drawn(renderer, new Rectangle(outside.room.bounds().x, FLOOR_CAMERA_TOP, VIEW_W, VIEW_H), false);
            renderer.enter(cavern);
            Rectangle view = new Rectangle(room.bounds().x, FallingTrapLayout.floorCameraTop(room.bounds(), VIEW_H), VIEW_W, VIEW_H);   // the camera at the cave's floor: a tall cave (#981) draws its mushrooms down there
            Set<TextureRegion> cave = drawn(renderer, view, true);
            for (String name : ROCK_LAYERS) {
                assertTrue(draws(cave, layer(map, name)), room.id() + " draws " + name);
                assertFalse(draws(forest, layer(map, name)), "a room that is no cave skips " + name);
            }
            for (String name : FOREST_LAYERS) assertFalse(draws(cave, layer(plan.world, name)), room.id() + " draws no " + name);
            for (String name : new String[]{"sky", "mid"}) assertTrue(draws(forest, layer(plan.world, name)), "the control draws " + name);
            assertTrue(draws(cave, layer(map, "floor-decor")), room.id() + " keeps its mushrooms and sticks");
        }
    }

    /** Every region one back pass draws. */
    private Set<TextureRegion> drawn(ParallaxRenderer renderer, Rectangle view, boolean cave) {
        NoopBatch batch = new NoopBatch();
        batch.record(DRAW_LOG);
        renderer.renderBack(batch, view, FLOOR_CAMERA_TOP, null, cave);
        Set<TextureRegion> regions = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < batch.drawnCount(); i++) regions.add(batch.drawnRegion(i));
        return regions;
    }

    private static boolean draws(Set<TextureRegion> drawn, SceneryLayer layer) {
        for (TextureRegion region : layer.cells) if (region != null && drawn.contains(region)) return true;
        return false;
    }

    private static SceneryLayer layer(TiledMapData map, String name) {
        List<SceneryLayer> layers = map.sceneryLayers;
        for (SceneryLayer l : layers) if (l.name.equals(name)) return l;
        throw new AssertionError(name);
    }
}
