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
    private static final List<String> FILES = List.of("rooms.list", "stitch-a.tmx", "stitch-b.tmx", "stitch-c.tmx", "gap.tmx");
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
        assertEquals(List.of(10, 11, 12, 13, 14), map.layer("SpawnPoints").stream().map(o -> o.id).toList(), "the order of the single map is kept through level-order");
        assertEquals("40", map.properties.get("fireflies"));
        assertEquals(List.of("far", "floor-decor", "cave"), map.sceneryLayers.stream().map(l -> l.name).toList());
        assertEquals(3, map.foregroundGroups.size());
        assertEquals(List.of("foreground-stitch-a", "foreground-stitch-b", "foreground-near-stitch-a"), map.foregroundGroups.stream().map(g -> g.name).toList());
        assertEquals(200f, map.foregroundGroups.get(1).roomX, "roomx is in level coordinates");
        TiledObject lift = map.layer("Paths").get(0);
        assertEquals(232f, lift.polyline[0]);
        assertEquals(264f, lift.polyline[2]);
        assertTrue(map.layer("SpawnPoints").stream().anyMatch(o -> o.id == 13 && o.x == 166f), "the object that lies in no room keeps its place");
        assertFalse(map.layer("SpawnPoints").get(0).properties.containsKey("level-order"), "level-order is the loader's, not the game's");
        assertFalse(map.sceneryLayers.get(0).properties.containsKey("stitch-column"));
        String single = resource("stitchfix-one.tmx"), roomA = resource("stitchfix/stitch-a.tmx"), roomB = resource("stitchfix/stitch-b.tmx");
        assertTrue(single.contains("source=\"parallax/forest-fg.tsx\"") && roomA.contains("firstgid=\"141\" source=\"../parallax/forest-fg.tsx\"") && single.contains("firstgid=\"685\" source=\"parallax/forest-fg.tsx\""));
        assertTrue(roomB.contains("firstgid=\"141\" source=\"../parallax/forest-far.tsx\""), "another room map numbers the tilesets in another order");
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
        assertTrue(m.contains("stitch-z.tmx is missing") && m.contains("line 9"), m);
    }

    @Test void aMissingTilesetFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("parallax/forest-far.tsx", "parallax/forest-nowhere.tsx"));
        assertTrue(m.contains("stitch-b.tmx") && m.contains("forest-nowhere.tsx"), m);
    }

    @Test void aRoomMapThatDoesNotMatchItsRoomFails() throws IOException {
        String m = loadFails("stitch-b.tmx", t -> t.replace("name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"120\"", "name=\"stitch-b\" type=\"Room\" x=\"8\" y=\"0\" width=\"300\""));
        assertTrue(m.contains("room 'stitch-b'") && m.contains("128x64") && m.contains("300x64"), m);
        String wide = loadFails("stitch-a.tmx", t -> t.replace("width=\"10\" height=\"4\"", "width=\"14\" height=\"4\"").replace("<layer id=\"2\" name=\"floor-decor\" width=\"10\"", "<layer id=\"2\" name=\"floor-decor\" width=\"10\""));
        assertTrue(wide.contains("room 'stitch-a'") && wide.contains("within one tile"), wide);
    }

    @Test void layersThatDisagreeOnParallaxOrOffsetFail() throws IOException {
        String parallax = loadFails("stitch-b.tmx", t -> t.replace("parallaxx=\"0.5\" parallaxy=\"0.5\"", "parallaxx=\"0.25\" parallaxy=\"0.25\""));
        assertTrue(parallax.contains("layer 'far' disagrees") && parallax.contains("parallax 0.25,0.25 against 0.5,0.5"), parallax);
        String offset = loadFails("stitch-b.tmx", t -> t.replace("offsety=\"-16\"", "offsety=\"-32\""));
        assertTrue(offset.contains("layer 'far' disagrees") && offset.contains("offset 0,-32 against 0,-16"), offset);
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
        assertTrue(m.contains("line 8") && m.contains("not a multiple of the tile width 16"), m);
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
        assertTrue(m.contains("line 10") && m.contains("unknown directive 'tower'"), m);
    }

    @Test void aLevelOfRoomMapsIsFoundByItsTmxPath() throws IOException {
        copyFixture(java.util.Map.of());
        assertEquals(26, LevelBaselineDump.loadPath("tiles/bad.tmx").widthTiles);
        assertThrows(RuntimeException.class, () -> LevelBaselineDump.loadPath("tiles/no-such-level.tmx"), "neither layout exists");
    }
}
