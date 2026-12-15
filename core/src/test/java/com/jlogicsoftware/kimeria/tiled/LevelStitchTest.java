package com.jlogicsoftware.kimeria.tiled;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.jlogicsoftware.kimeria.testsupport.LevelBaselineDump;
import com.jlogicsoftware.kimeria.testsupport.OverlayFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The loader of a level made of one map per room (#977, D286, {@link LevelStitcher}): the synthetic level {@code stitchfix} in both layouts
 * reads the same through {@code LevelBaselineDump}, and every way a room-map level can be wrong fails with a message that names the level,
 * the room or map and the cause. The shipped Forest through the same loader: {@code StitchedForestTest}.
 */
class LevelStitchTest {
    private static final List<String> FILES = List.of("rooms.list", "stitch-a.tmx", "stitch-b.tmx", "stitch-c.tmx", "gap.tmx", "backdrop.tmx");
    @TempDir Path root;
    private com.badlogic.gdx.Files previous;
    private OverlayFiles overlay;

    @BeforeEach void setUp() {
        previous = Gdx.files;
        overlay = new OverlayFiles(new HeadlessFiles(), root);
        Gdx.files = overlay;
    }

    @AfterEach void tearDown() { Gdx.files = previous; }

    private static String resource(String name) throws IOException {
        try (InputStream in = LevelStitchTest.class.getResourceAsStream("/tiles/" + name)) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    }

    /** The fixture's room maps copied to {@code tiles/bad/}, each file first passed through its edit, if it has one. */
    private void copyFixture(java.util.Map<String, UnaryOperator<String>> edits) throws IOException {
        Path dir = root.resolve("tiles/bad");
        Files.createDirectories(dir);
        for (String f : FILES) {
            String text = resource("stitchfix/" + f);
            UnaryOperator<String> edit = edits.get(f);
            if (edit != null) {
                String edited = edit.apply(text);
                assertNotEquals(text, edited, "the edit of " + f + " changed nothing");
                text = edited;
            }
            Files.writeString(dir.resolve(f), text);
        }
    }

    private String loadFails(String file, UnaryOperator<String> edit) throws IOException {
        copyFixture(java.util.Map.of(file, edit));
        return loadFails();
    }

    private String loadFails() {
        RuntimeException e = assertThrows(RuntimeException.class, () -> LevelBaselineDump.loadPath("tiles/bad.tmx"));
        assertTrue(e.getMessage().startsWith("Level bad"), "the message names the level: " + e.getMessage());
        return e.getMessage();
    }

    // ---- 1. both layouts, one level ----

    @Test void theFixtureInBothLayoutsHasOneCanonicalText() {
        TiledMapData one = LevelBaselineDump.loadPath("tiles/stitchfix-one.tmx"), stitched = LevelBaselineDump.loadPath("tiles/stitchfix.tmx");
        String a = LevelBaselineDump.full("stitchfix", one), b = LevelBaselineDump.full("stitchfix", stitched);
        assertEquals(a, b);
        assertEquals(LevelBaselineDump.digest("stitchfix", one), LevelBaselineDump.digest("stitchfix", stitched));
    }

    /** The fixture exercises what the equality is for: not a text that is trivially empty, and room maps that number their tilesets otherwise. */
    @Test void theFixtureHoldsWhatTheEqualityNeeds() throws IOException {
        TiledMapData map = LevelBaselineDump.loadPath("tiles/stitchfix.tmx");
        assertEquals(26, map.widthTiles);
        assertEquals(List.of("stitch-a", "stitch-b", "stitch-c"), map.layer("Rooms").stream().filter(o -> o.type.equals("Room") || o.type.equals("SideRoom")).map(o -> o.name).toList());
        assertEquals(List.of(10, 11, 12, 13, 14), map.layer("SpawnPoints").stream().map(o -> o.id).toList(), "the order of the single map is kept through order-after");
        assertEquals("40", map.properties.get("fireflies"));
        assertEquals(List.of("far", "floor-decor", "cave"), map.sceneryLayers.stream().map(l -> l.name).toList());
        assertEquals(3, map.foregroundGroups.size());
        assertEquals(List.of("foreground-stitch-a", "foreground-stitch-b", "foreground-near-stitch-a"), map.foregroundGroups.stream().map(g -> g.name).toList());
        assertEquals(200f, map.foregroundGroups.get(1).roomX, "roomx is in level coordinates");
        TiledObject lift = map.layer("Paths").get(0);
        assertEquals(232f, lift.polyline[0]);
        assertEquals(264f, lift.polyline[2]);
        assertTrue(map.layer("SpawnPoints").stream().anyMatch(o -> o.id == 13 && o.x == 166f), "the object that lies in no room keeps its place");
        assertTrue(map.layer("SpawnPoints").stream().noneMatch(o -> o.properties.containsKey("order-after")), "order-after is the loader's, not the game's");
        assertEquals(0.5f, map.sceneryLayers.get(0).opacity, "the backdrop layer keeps its opacity");
        assertEquals(0.75f, map.sceneryLayers.get(1).opacity, "a room layer keeps its opacity");
        assertEquals(14, map.sceneryLayers.get(0).columns, "the distant layer is the backdrop's, whole");
        assertTrue(map.foregroundGroups.get(0).flipX[1] && !map.foregroundGroups.get(0).flipY[1], "a foreground piece keeps its horizontal flip");
        assertTrue(map.foregroundGroups.get(1).flipY[0] && !map.foregroundGroups.get(1).flipX[0], "a foreground piece keeps its vertical flip");
        String single = resource("stitchfix-one.tmx"), roomA = resource("stitchfix/stitch-a.tmx"), roomB = resource("stitchfix/stitch-b.tmx");
        assertTrue(single.contains("source=\"parallax/forest-fg.tsx\"") && roomA.contains("firstgid=\"141\" source=\"../parallax/forest-fg.tsx\"") && single.contains("firstgid=\"685\" source=\"parallax/forest-fg.tsx\""));
        assertTrue(roomB.contains("firstgid=\"685\" source=\"../parallax/forest-floor.tsx\"") && single.contains("firstgid=\"723\" source=\"parallax/forest-floor.tsx\""), "another room map numbers the tilesets in another order");
    }

    // ---- 3. one test per load error ----

    @Test void aRepeatedObjectIdFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("<object id=\"11\"", "<object id=\"10\""));
        assertTrue(m.contains("stitch-b") && m.contains("object id 10 is used twice") && m.contains("stitch-a.tmx"), m);
    }

    @Test void overlappingRoomsFail() throws IOException {
        String m = loadFails("rooms.list", t -> t.replace("stitch-b.tmx 192", "stitch-b.tmx 128"));
        assertTrue(m.contains("overlaps room 'stitch-b'") || m.contains("overlaps room 'stitch-a'"), m);
        assertTrue(m.contains("stitch-a") && m.contains("stitch-b"), m);
    }

    @Test void aMissingRoomMapFails() throws IOException {
        String m = loadFails("rooms.list", t -> t.replace("stitch-c.tmx", "stitch-z.tmx"));
        assertTrue(m.contains("stitch-z.tmx is missing") && m.contains("line 10"), m);
    }

    @Test void aMissingTilesetFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("parallax/forest-floor.tsx", "parallax/forest-nowhere.tsx"));
        assertTrue(m.contains("stitch-b.tmx") && m.contains("forest-nowhere.tsx"), m);
    }

    @Test void aRoomMapThatDoesNotMatchItsRoomFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"120\"", "name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"300\""));
        assertTrue(m.contains("room 'stitch-b'") && m.contains("128x64") && m.contains("300x64"), m);
        String wide = loadFails("stitch-a.tmx", t -> t.replace("width=\"10\" height=\"4\"", "width=\"14\" height=\"4\"").replace("<layer id=\"2\" name=\"floor-decor\" width=\"10\"", "<layer id=\"2\" name=\"floor-decor\" width=\"10\""));
        assertTrue(wide.contains("room 'stitch-a'") && wide.contains("within one tile"), wide);
    }

    @Test void layersThatDisagreeFail() throws IOException {
        String parallax = loadFails("stitch-b.tmx", t -> t.replace("name=\"floor-decor\" opacity=\"0.75\"", "name=\"floor-decor\" opacity=\"0.75\" parallaxx=\"1.5\""));
        assertTrue(parallax.contains("layer 'floor-decor' disagrees") && parallax.contains("parallax 1.5,1.0 against 1.0,1.0"), parallax);
        String offset = loadFails("stitch-b.tmx", t -> t.replace("name=\"floor-decor\" opacity=\"0.75\"", "name=\"floor-decor\" opacity=\"0.75\" offsety=\"-32\""));
        assertTrue(offset.contains("layer 'floor-decor' disagrees") && offset.contains("offset 0,-32 against 0,0"), offset);
    }

    /** The rows, the opacity and the properties of a layer are each checked on their own: a map that differs in only one of them still fails. */
    @Test void layersThatDisagreeOnRowsFail() throws IOException {
        String rows = loadFails("stitch-b.tmx", t -> t.replace("name=\"floor-decor\" opacity=\"0.75\" width=\"8\" height=\"4\"", "name=\"floor-decor\" opacity=\"0.75\" width=\"8\" height=\"5\"")
            .replace("0,702,0,704,0,0,707,0\n", "0,702,0,704,0,0,707,0,\n0,0,0,0,0,0,0,0\n"));
        assertTrue(rows.contains("layer 'floor-decor' disagrees") && rows.contains("4 rows against 5"), rows);
    }

    @Test void layersThatDisagreeOnOpacityFail() throws IOException {
        String opacity = loadFails("stitch-b.tmx", t -> t.replace("opacity=\"0.75\"", "opacity=\"0.5\""));
        assertTrue(opacity.contains("layer 'floor-decor' disagrees") && opacity.contains("opacity, drift or wrap differ"), opacity);
    }

    @Test void layersThatDisagreeOnPropertiesFail() throws IOException {
        String props = loadFails("stitch-b.tmx", t -> t.replace("<property name=\"scenery\" value=\"true\"/>", "<property name=\"scenery\" value=\"true\"/><property name=\"mood\" value=\"dusk\"/>"));
        assertTrue(props.contains("layer 'floor-decor' disagrees") && props.contains("properties") && props.contains("mood"), props);
    }

    @Test void twoMapsOnOneSceneryCellFail() throws IOException {
        // The gap map's decor lies over the room's decor, its play tiles removed: only the scenery layer conflicts.
        copyFixture(java.util.Map.of("rooms.list", t -> t.replace("gap   gap.tmx 160", "gap   gap.tmx 192"), "gap.tmx", t -> t.replace("15,0\n", "0,0\n")));
        String m = loadFails();
        assertTrue(m.contains("layer 'floor-decor'") && m.contains("already filled by another map"), m);
    }

    @Test void aRepeatedForegroundGroupFails() throws IOException {
        // Two maps cannot share one (each group names a Room of its own map, and room names are unique); one map can name a group twice.
        String m = loadFails("stitch-b.tmx", t -> t.replaceAll("(?s)( <objectgroup name=\"foreground-stitch-b\".*?</objectgroup>\n)", "$1$1"));
        assertTrue(m.contains("the foreground group foreground-stitch-b is also in stitch-b.tmx"), m);
    }

    @Test void aMapOfAnotherHeightFails() throws IOException {
        String m = loadFails("stitch-c.tmx", t -> t.replace("width=\"5\" height=\"4\" tilewidth", "width=\"5\" height=\"5\" tilewidth"));
        assertTrue(m.contains("map stitch-c.tmx") && m.contains("5 tiles high") && m.contains("the level's maps are 4"), m);
    }

    // ---- the distant background: one shared map ----

    @Test void aDistantLayerInARoomMapFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("<layer id=\"1\" name=\"floor-decor\" opacity=\"0.75\"", "<layer id=\"1\" name=\"far\" parallaxx=\"0.5\" parallaxy=\"0.5\" opacity=\"0.75\"").replace("<property name=\"scenery\" value=\"true\"/>", ""));
        assertTrue(m.startsWith("Level bad, room 'stitch-b' (stitch-b.tmx): the layer 'far'") && m.contains("below 1") && m.contains("backdrop"), m);
        String y = loadFails("stitch-a.tmx", t -> t.replace("name=\"floor-decor\" opacity=\"0.75\"", "name=\"floor-decor\" opacity=\"0.75\" parallaxy=\"0.9\""));
        assertTrue(y.contains("stitch-a.tmx") && y.contains("the layer 'floor-decor'") && y.contains("below 1"), y);
    }

    @Test void aSecondBackdropFails() throws IOException {
        String m = loadFails("rooms.list", t -> t.replace("side  stitch-c.tmx 336", "side  stitch-c.tmx 336\nbackdrop stitch-c.tmx"));
        assertTrue(m.contains("line 11") && m.contains("one backdrop map") && m.contains("backdrop.tmx"), m);
    }

    @Test void aBackdropHoldsScenerLayersOnly() throws IOException {
        String offset = loadFails("rooms.list", t -> t.replace("backdrop backdrop.tmx", "backdrop backdrop.tmx 0"));
        assertTrue(offset.contains("line 6") && offset.contains("no x offset"), offset);
        String flat = loadFails("backdrop.tmx", t -> t.replace("<layer id=\"1\" name=\"far\" opacity=\"0.5\" width=\"14\" height=\"5\" parallaxx=\"0.5\" parallaxy=\"0.5\"", "<layer id=\"1\" name=\"far\" opacity=\"0.5\" width=\"14\" height=\"5\" parallaxx=\"1\" parallaxy=\"1\""));
        assertTrue(flat.contains("backdrop") && flat.contains("'far'") && flat.contains("factor of 1"), flat);
        String objects = loadFails("backdrop.tmx", t -> t.replace("</map>", " <objectgroup name=\"SpawnPoints\">\n <object id=\"77\" name=\"Coin\" type=\"Collectable\" x=\"4\" y=\"4\" width=\"8\" height=\"8\"/>\n </objectgroup>\n</map>"));
        assertTrue(objects.contains("backdrop") && objects.contains("scenery layers only"), objects);
        String tiles = loadFails("backdrop.tmx", t -> t.replace("0\n</data></layer>\n</map>", "8\n</data></layer>\n</map>"));
        assertTrue(tiles.contains("backdrop") && tiles.contains("play layer holds tiles"), tiles);
    }

    @Test void widenedRoomLeavesTheBackdropAlone() throws IOException {
        copyFixture(java.util.Map.of());
        TiledMapData before = LevelBaselineDump.loadPath("tiles/bad.tmx");
        // stitch-a grows by 2 tiles (32 px) and everything after it moves 32 px right.
        Files.writeString(root.resolve("tiles/bad/rooms.list"), Files.readString(root.resolve("tiles/bad/rooms.list")).replace("gap.tmx 160", "gap.tmx 192").replace("stitch-b.tmx 192", "stitch-b.tmx 224").replace("stitch-c.tmx 336", "stitch-c.tmx 368"));
        Files.writeString(root.resolve("tiles/bad/stitch-a.tmx"), widened(resource("stitchfix/stitch-a.tmx")));
        TiledMapData after = LevelBaselineDump.loadPath("tiles/bad.tmx");
        assertEquals(before.widthTiles + 2, after.widthTiles);
        assertEquals(before.sceneryLayers.get(0).columns, after.sceneryLayers.get(0).columns);
        assertArrayEquals(before.sceneryLayers.get(0).gids, after.sceneryLayers.get(0).gids, "the backdrop is the same");
    }

    /** stitch-a with two more columns on its right, the Room object 32 px wider. */
    private static String widened(String a) {
        return a.replace("width=\"10\" height=\"4\" tilewidth", "width=\"12\" height=\"4\" tilewidth")
            .replace("<layer id=\"1\" name=\"floor-decor\" opacity=\"0.75\" width=\"10\"", "<layer id=\"1\" name=\"floor-decor\" opacity=\"0.75\" width=\"12\"")
            .replace("<layer id=\"2\" name=\"Background\" width=\"10\"", "<layer id=\"2\" name=\"Background\" width=\"12\"")
            .replaceAll("(?m)^([0-9,]*[0-9]),$", "$1,0,0,").replaceAll("(?m)^([0-9,]*[0-9])$", "$1,0,0")
            .replace("width=\"160\" height=\"64\"/>\n <object id=\"2\"", "width=\"192\" height=\"64\"/>\n <object id=\"2\"");
    }

    // ---- the list decides the order ----

    private java.util.List<String> roomNames(String type) {
        return LevelBaselineDump.loadPath("tiles/bad.tmx").layer("Rooms").stream().filter(o -> o.type.equals(type)).map(o -> o.name).toList();
    }

    @Test void twoSwappedListLinesSwapTheirRooms() throws IOException {
        copyFixture(java.util.Map.of());
        assertEquals(List.of("stitch-a", "stitch-b"), roomNames("Room"));
        Files.writeString(root.resolve("tiles/bad/rooms.list"), Files.readString(root.resolve("tiles/bad/rooms.list")).replace("room  stitch-a.tmx 0\ngap   gap.tmx 160\nroom  stitch-b.tmx 192", "room  stitch-b.tmx 192\ngap   gap.tmx 160\nroom  stitch-a.tmx 0"));
        assertEquals(List.of("stitch-b", "stitch-a"), roomNames("Room"), "the list decides the play order, not an old number in the maps");
    }

    @Test void aNewRoomListedInTheMiddleIsInTheMiddle() throws IOException {
        copyFixture(java.util.Map.of());
        Files.writeString(root.resolve("tiles/bad/stitch-n.tmx"), "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<map version=\"1.10\" orientation=\"orthogonal\" width=\"4\" height=\"4\" tilewidth=\"16\" tileheight=\"16\">\n"
            + " <tileset firstgid=\"1\" source=\"../ForestTerrain.tsx\"/>\n <layer id=\"1\" name=\"Background\" width=\"4\" height=\"4\"><data encoding=\"csv\">\n0,0,0,0,\n0,0,0,0,\n0,0,0,0,\n0,0,0,0\n</data></layer>\n"
            + " <objectgroup name=\"Rooms\">\n <object id=\"500\" name=\"stitch-n\" type=\"Room\" x=\"0\" y=\"0\" width=\"64\" height=\"64\"/>\n </objectgroup>\n</map>\n");
        Files.writeString(root.resolve("tiles/bad/rooms.list"), Files.readString(root.resolve("tiles/bad/rooms.list")).replace("gap   gap.tmx 160", "room  stitch-n.tmx 480\ngap   gap.tmx 160"));
        assertEquals(List.of("stitch-a", "stitch-n", "stitch-b"), roomNames("Room"));
    }

    @Test void aRoomMayNotTakeItsPlaceFromAProperty() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("<object id=\"3\" name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"120\" height=\"64\"/>", "<object id=\"3\" name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"120\" height=\"64\"><properties><property name=\"order-after\" value=\"1\"/></properties></object>"));
        assertTrue(m.contains("stitch-b") && m.contains("takes its place from the list"), m);
    }

    @Test void anOrderAfterThatNamesNothingOrLoopsFails() throws IOException {
        String none = loadFails("gap.tmx", t -> t.replace("name=\"order-after\" value=\"12\"", "name=\"order-after\" value=\"4040\""));
        assertTrue(none.contains("gap.tmx") && none.contains("order-after 4040 names nothing in SpawnPoints"), none);
        String loop = loadFails("gap.tmx", t -> t.replace("name=\"order-after\" value=\"12\"", "name=\"order-after\" value=\"13\""));
        assertTrue(loop.contains("order-after 13 leads back to itself"), loop);
    }

    // ---- the other failures the format names ----

    @Test void bothLayoutsOfOneLevelFail() throws IOException {
        copyFixture(java.util.Map.of());
        Files.writeString(root.resolve("tiles/bad.tmx"), resource("stitchfix-one.tmx"));
        String m = loadFails();
        assertTrue(m.contains("both tiles/bad.tmx and tiles/bad/rooms.list"), m);
    }

    @Test void aMapOfTheWrongKindFails() throws IOException {
        String m = loadFails("rooms.list", t -> t.replace("side  stitch-c.tmx", "room  stitch-c.tmx"));
        assertTrue(m.contains("stitch-c.tmx") && m.contains("listed as 'room' but holds the SideRoom 'stitch-c'"), m);
        String gap = loadFails("rooms.list", t -> t.replace("gap   gap.tmx", "gap   stitch-b.tmx").replace("room  stitch-b.tmx 192", "gap   gap.tmx 192"));
        assertTrue(gap.contains("listed as a gap"), gap);
    }

    @Test void anOffsetOffTheTileGridFails() throws IOException {
        String m = loadFails("rooms.list", t -> t.replace("stitch-b.tmx 192", "stitch-b.tmx 195"));
        assertTrue(m.contains("line 9") && m.contains("not a multiple of the tile width 16"), m);
    }

    @Test void twoMapsOnOneTileFail() throws IOException {
        // The gap map's first column holds a tile; a room map pasted over it with another picture is a conflict, not a silent overwrite.
        String m = loadFails("rooms.list", t -> t.replace("gap   gap.tmx 160", "gap   gap.tmx 144"));
        assertTrue(m.contains("already filled by another map") || m.contains("overlaps"), m);
    }

    @Test void aRoomNameUsedTwiceFails() throws IOException {
        copyFixture(java.util.Map.of());
        Files.writeString(root.resolve("tiles/bad/stitch-c.tmx"), resource("stitchfix/stitch-c.tmx").replace("name=\"stitch-c\" type=\"SideRoom\"", "name=\"stitch-a\" type=\"SideRoom\""));
        String m = loadFails();
        assertTrue(m.contains("room name is also used by stitch-a.tmx"), m);
    }

    @Test void aTilesetOtherThanTheTerrainFirstFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace(" <tileset firstgid=\"1\" source=\"../ForestTerrain.tsx\"/>\n", "").replace(" <tileset firstgid=\"141\" source=\"../parallax/forest-far.tsx\"/>", " <tileset firstgid=\"141\" source=\"../parallax/forest-far.tsx\"/>\n <tileset firstgid=\"1\" source=\"../ForestTerrain.tsx\"/>"));
        assertTrue(m.contains("stitch-b") && m.contains("must come first in every map"), m);
    }

    @Test void anUnknownDirectiveFails() throws IOException {
        String m = loadFails("rooms.list", t -> t + "tower stitch-c.tmx 0\n");
        assertTrue(m.contains("line 11") && m.contains("unknown directive 'tower'"), m);
    }

    @Test void aLevelOfRoomMapsIsFoundByItsTmxPath() throws IOException {
        copyFixture(java.util.Map.of());
        assertEquals(26, LevelBaselineDump.loadPath("tiles/bad.tmx").widthTiles);
        assertThrows(RuntimeException.class, () -> LevelBaselineDump.loadPath("tiles/no-such-level.tmx"), "neither layout exists");
    }
}
