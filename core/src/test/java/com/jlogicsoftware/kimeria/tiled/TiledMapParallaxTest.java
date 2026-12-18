package com.jlogicsoftware.kimeria.tiled;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.world.RoomMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The parser keeps the parallax scenery apart from the play layer (#236): scenery layers are recognised by a parallax attribute or the
 * property {@code scenery}, carry their factors, offsets and drift, never reach {@code backgroundGrid}; the foreground object groups
 * give one group per room of tile objects (top edge, size, flips). Checked on the real forest-1 (the backdrop it shares and the map of each room, #977) and on small XML.
 */
class TiledMapParallaxTest {
    private static final float ESCALATORS_ROOM_X = RoomEdge.x("forest-1", "forest-1-escalators");
    private static final float TRAPS_ROOM_X = RoomEdge.x("forest-1", "forest-1-traps");
    private static final int FOREST_TILE_COUNT = 160;   // the sheet holds the wolf dens' 18 burrow tiles as its eighth row (#995): ids 141 to 158; scenery gids start at 3229
    private static final int BURIED_GIDS_FIRST = 71, BURIED_GIDS_LAST = 73;
    private static final double FOREGROUND_FACTOR = 1.6, NEAR_FACTOR = 2.2;
    private static final float MOB_ROOM_X = RoomEdge.x("forest-1", "forest-1-mob");
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    /** The distant layers every room shares, and the map of the mob room: the layers of a room and its play layer are its own. */
    private TiledMapData map, mobMap;
    private LevelPlan plan;

    @BeforeEach void setUp() {
        harness.setUp();
        plan = LevelPlan.load(harness.assets(), "forest-1");
        map = plan.world;
        mobMap = room("forest-1-mob");
    }

    private TiledMapData room(String name) {
        for (RoomMap r : plan.rooms) if (r.room.id().equals(name)) return r.map;
        throw new AssertionError(name);
    }

    private static String names(TiledMapData map) {
        StringBuilder names = new StringBuilder();
        for (SceneryLayer l : map.sceneryLayers) names.append(l.name).append(' ');
        return names.toString();
    }

    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private SceneryLayer layer(String name) {
        for (SceneryLayer l : map.sceneryLayers) if (l.name.equals(name)) return l;
        for (SceneryLayer l : mobMap.sceneryLayers) if (l.name.equals(name)) return l;
        throw new AssertionError("no scenery layer " + name);
    }

    @Test void sceneryLayersKeepTheirFileOrderWhichIsTheirDrawOrder() {
        assertEquals("sky stars moon clouds far grove mid ", names(map), "the backdrop, drawn first");
        for (RoomMap r : plan.rooms) {   // the old map held every room's layers in one list: each room's own list is read, caves too
            String own = r.room.cave() ? "cave cave-grain cave-far cave-face cave-rock floor-decor play-above play-below " : "floor-decor play-above play-below ";
            assertEquals(own, names(r.map), r.room.id() + ": its own layers, after the backdrop's" + (r.room.cave() ? "; a cave's rock comes before its floor" : ""));
        }
    }

    @Test void factorsOffsetsAndCloudDriftAreRead() {
        assertEquals(0.0, layer("sky").parallaxX); assertEquals(0.0, layer("moon").parallaxY);
        assertEquals(0.15, layer("far").parallaxX, "a double, as the mock's 0.15, not the float 0.15000000596"); assertEquals(0.25, layer("grove").parallaxY);
        assertEquals(0.4, layer("mid").parallaxX); assertEquals(-32f, layer("mid").offsetY);
        assertEquals(-16f, layer("far").offsetY); assertEquals(-16f, layer("grove").offsetY);
        for (RoomMap r : plan.rooms) {
            SceneryLayer above = null, below = null;
            for (SceneryLayer l : r.map.sceneryLayers) { if (l.name.equals("play-above")) above = l; if (l.name.equals("play-below")) below = l; }
            String room = r.room.id() + ": ";
            assertEquals(1.0, above.parallaxX, room + "play-above"); assertEquals(-16f, above.offsetY, room + "play-above");
            assertEquals(r.map.heightPx(), below.offsetY, room + "play-below"); assertEquals(1, below.rows, room + "play-below");
        }
        assertEquals(3f, layer("clouds").driftX); assertEquals(1024f, layer("clouds").wrapX);
        assertEquals(0f, layer("far").driftX);
    }

    @Test void sceneryNeverReachesThePlayLayer() {
        boolean buried = false;   // the level had one map: the buried variant had to be somewhere in it, now it may be in any room
        for (RoomMap r : plan.rooms) {
            TiledMapData map = r.map;
            String room = r.room.id() + ": ";
            for (int[] row : map.backgroundGrid) for (int gid : row) assertTrue(gid <= FOREST_TILE_COUNT, room + "a scenery gid in the play layer: " + gid);
            int bottom = map.heightTiles - 1;
            for (int gid : map.backgroundGrid[bottom]) assertFalse(gid >= 62 && gid <= 64, room + "the bottom ground row is the buried variant, not the plain tile: " + gid);
            for (int gid : map.backgroundGrid[bottom]) buried |= gid >= BURIED_GIDS_FIRST && gid <= BURIED_GIDS_LAST;
            assertEquals(map.widthTiles, map.backgroundGrid[0].length, room + "the grid is as wide as the map");
        }
        assertTrue(buried);
    }

    @Test void everyScenerySizeMatchesItsCells() {
        java.util.Map<String, Boolean> hasTile = new java.util.LinkedHashMap<>();   // a layer by its name: one room may have no tile in an edge layer another has
        java.util.List<TiledMapData> maps = new java.util.ArrayList<>(java.util.List.of(map));
        for (RoomMap r : plan.rooms) maps.add(r.map);
        for (TiledMapData each : maps) for (SceneryLayer l : each.sceneryLayers) {
            assertEquals(l.columns * l.rows, l.cells.length, l.name);
            boolean any = false;
            for (TextureRegion r : l.cells) any |= r != null;
            hasTile.merge(l.name, any, Boolean::logicalOr);
        }
        for (var layer : hasTile.entrySet()) assertTrue(layer.getValue(), layer.getKey() + " has no tile in any room");
    }

    @Test void oneForegroundGroupPerRoomWithTopEdgesAndSizes() {
        assertEquals(12, plan.layout.linearCount, "forest-1 has twelve rooms");
        for (RoomMap r : plan.rooms) if (!r.room.cave()) assertEquals(2, r.map.foregroundGroups.size(), r.room.id() + " has a sharp group and a near one (D143), the sharp one first");
        ForegroundGroup escalators = room("forest-1-escalators").foregroundGroups.get(0), traps = room("forest-1-traps").foregroundGroups.get(0), mob = mobMap.foregroundGroups.get(0);
        assertEquals(ESCALATORS_ROOM_X, escalators.roomX, "each room's group starts at its own x"); assertEquals(TRAPS_ROOM_X, traps.roomX); assertEquals(MOB_ROOM_X, mob.roomX);
        assertEquals(FOREGROUND_FACTOR, mob.factorX); assertEquals(FOREGROUND_FACTOR, mob.factorY);
        int canopy = indexOf(mob, "near-canopy");
        assertEquals(-88f, mob.x[canopy]); assertEquals(0f, mob.y[canopy], "Tiled stores the bottom edge (112), the parser keeps the top (0)");
        assertEquals(224f, mob.width[canopy]); assertEquals(112f, mob.height[canopy]);
        assertNotNull(mob.regions[canopy]);
        assertEquals(-88f, escalators.x[indexOf(escalators, "near-canopy")], "the escalators' canopy is in the start corner");
        assertEquals(1020f, traps.x[indexOf(traps, "near-canopy")], "the traps room's canopy is its own, at the end corner (1120 px wide since #973)");
        assertTrue(indexOf(mob, "vine-curtain") >= 0);
        assertEquals(-1, indexOf(escalators, "vine-curtain"), "the pieces of one room are not in another's group");
        for (int i = 0; i < mob.count; i++) assertNotNull(mob.regions[i], mob.names[i]);
    }

    @Test void everyRoomHasANearerGroupOfGiantLeavesAfterItsSharpOne() {
        int checked = 0;
        for (RoomMap r : plan.rooms) {
            if (r.room.cave()) continue;
            checked++;
            ForegroundGroup sharp = r.map.foregroundGroups.get(0), near = r.map.foregroundGroups.get(1);
            assertEquals(sharp.name.replace("foreground-", "foreground-near-"), near.name, "drawn after every sharp group, so over its room's");
            assertEquals(sharp.roomX, near.roomX);
            assertEquals(NEAR_FACTOR, near.factorX); assertEquals(NEAR_FACTOR, near.factorY);
            assertTrue(near.factorX > sharp.factorX, "the giant leaves are the nearest layer");
            assertTrue(near.count > 0, near.name);
            for (int p = 0; p < near.count; p++) assertTrue(near.names[p].startsWith("edge-giant-"), near.names[p]);
            for (int p = 0; p < sharp.count; p++) assertFalse(sharp.names[p].startsWith("edge-giant-"), sharp.names[p]);
        }
        assertEquals(12, checked);
    }

    private static int indexOf(ForegroundGroup group, String name) {
        for (int i = 0; i < group.count; i++) if (group.names[i].equals(name)) return i;
        return -1;
    }

    @Test void aLayerIsSceneryByAParallaxAttributeOrThePropertyOnly() {
        assertTrue(TiledMapData.isScenery(MiniXml.parse("<layer name=\"a\" parallaxx=\"0.4\"/>")));
        assertTrue(TiledMapData.isScenery(MiniXml.parse("<layer name=\"a\" parallaxy=\"0\"/>")));
        assertTrue(TiledMapData.isScenery(MiniXml.parse("<layer name=\"a\"><properties><property name=\"scenery\" value=\"true\"/></properties></layer>")));
        assertFalse(TiledMapData.isScenery(MiniXml.parse("<layer name=\"Background\" width=\"4\"/>")));
        assertFalse(TiledMapData.isScenery(MiniXml.parse("<layer name=\"b\"><properties><property name=\"scenery\" value=\"false\"/></properties></layer>")));
    }

    private String loadFailure(String map) {
        RuntimeException error = assertThrows(RuntimeException.class, () -> TiledMapData.load("tiles/" + map + ".tmx", harness.assets()));
        return error.getCause().getMessage();
    }

    @Test void aForegroundGroupNeedsItsRoomxAndItsRoom() {
        assertEquals(1, TiledMapData.load("tiles/fg-ok.tmx", harness.assets()).foregroundGroups.size());
        assertEquals(2, TiledMapData.load("tiles/fg-near-ok.tmx", harness.assets()).foregroundGroups.size(), "foreground-near-<room> belongs to <room>");
        assertTrue(loadFailure("fg-near-wrong-room").contains("no Room object is named"), "a near group needs its room too");
        assertTrue(loadFailure("fg-no-roomx").contains("roomx"));
        assertTrue(loadFailure("fg-wrong-room").contains("no Room object is named two"), "the group name is foreground-<room name>");
        assertTrue(loadFailure("fg-wrong-x").contains("is not the x of room one"), "roomx must be the room's x");
    }

    @Test void everyShippedForegroundGroupIsNamedAfterItsRoom() {
        for (RoomMap r : plan.rooms) for (ForegroundGroup g : r.map.foregroundGroups) {
            boolean found = false;
            for (TiledObject room : r.map.objectGroups.get("Rooms")) found |= "Room".equals(room.type) && (g.name.equals("foreground-" + room.name) || g.name.equals("foreground-near-" + room.name)) && room.x == g.roomX;
            assertTrue(found, g.name);
        }
    }

    @Test void aFlippedSceneryCellIsRefusedLoudly() {
        assertTrue(loadFailure("scenery-flipped").contains("flipped"));
    }

    @Test void theForegroundPiecesAreSubRectanglesOfOnePackedSheet() {
        java.util.List<String> asked = new java.util.ArrayList<>();
        com.jlogicsoftware.kimeria.Assets recording = new com.jlogicsoftware.kimeria.Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                asked.add(path + " " + (int) x + " " + (int) y + " " + (int) w + " " + (int) h);
                return new TextureRegion();
            }
        };
        TiledMapData loaded = TiledMapData.load("tiles/forest/forest-1-escalators.tmx", recording);   // the old map's first group, and its first room
        ForegroundGroup traps = TiledMapData.load("tiles/forest/forest-1-traps.tmx", recording).foregroundGroups.get(0);
        for (RoomMap r : plan.rooms) TiledMapData.load("tiles/forest/" + r.room.id() + ".tmx", recording);   // every room of the level, caves too, as the one old map was
        int fern = indexOf(traps, "near-fern");
        assertTrue(fern >= 0);
        long sheetRegions = asked.stream().filter(r -> r.startsWith("images/parallax/forest-fg.png ")).count();
        assertTrue(sheetRegions >= loaded.foregroundGroups.get(0).count, "every piece is a region of the one sheet: " + sheetRegions);
        assertTrue(asked.stream().noneMatch(r -> r.contains("parallax/forest-fg/")), "no per-piece image files");
        assertEquals(224f, traps.width[fern], "the drawn size is the object's, the region is the tile's sub-rectangle");
    }

    @Test void aMapWithoutSceneryHasNone() {
        TiledMapData plain = TiledMapData.load("tiles/bomb-test.tmx", harness.assets());   // every shipped forest map has layers since #236
        assertTrue(plain.sceneryLayers.isEmpty());
        assertTrue(plain.foregroundGroups.isEmpty());
    }
}
