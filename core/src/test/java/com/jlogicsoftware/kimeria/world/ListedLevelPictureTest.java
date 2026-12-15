package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness.CellRegion;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.testsupport.OverlayFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a level that is a list of room maps draws in each room (#977): the shared backdrop from the room's {@code backdropx}, the room's own layer, its
 * play tiles and its foreground, in that order, and in a cave nothing shared. The level {@code picture-1} is written over the assets; every layer is one
 * row of tiles at the top of the view and each has a tile of its own, so a tile drawn says which layer of which map it came from.
 */
class ListedLevelPictureTest {
    private static final int TILE = 16, ROWS = 23, WIDTH = 800, DEN_WIDTH = 640, BACKDROP_COLUMNS = 200, PERIOD = 4, LOG = 4000;
    /** The camera: its left edge lies inside the first copy of the wrapped layer in both rooms, its top is the floor camera's. */
    private static final Rectangle VIEW = new Rectangle(90, 8, 160, 360);
    private static final int FAR = 1, CLOUD = 2; // the cloud's period is the tiles 2 to 5
    private static final int NEAR = 6, END = 9, DEN = 12; // a room's own layer, then its play tile, then its foreground
    private static final int PLAY = 1, FRONT = 2;
    private static final int NEAR_BACKDROP = 400, END_BACKDROP = 800;
    private static final String SHEET = "tiles/picture/sheet.png";

    /** A tile in the view: which one and where its top-left corner is. */
    private record Drawn(int tile, float x, float y) { }

    @TempDir Path folder;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();

    @BeforeEach void setUp() throws IOException {
        harness.setUp();
        Gdx.files = new OverlayFiles(Gdx.files, folder);
        write("picture-1.level", "room near\nroom end\n");
        write("picture/sheet.tsx", "<?xml version=\"1.0\"?><tileset name=\"sheet\" tilewidth=\"16\" tileheight=\"16\" tilecount=\"16\" columns=\"16\"><image source=\"sheet.png\" width=\"256\" height=\"16\"/></tileset>");
        write("picture/backdrop.tmx", map(WIDTH, 0, 0, layer("far", "parallaxx=\"0.25\"", "", BACKDROP_COLUMNS, FAR, 1)
            + layer("clouds", "parallaxx=\"0.5\"", "<property name=\"wrapx\" value=\"" + PERIOD * TILE + "\"/>", PERIOD, CLOUD, PERIOD)));
        write("picture/near.tmx", map(WIDTH, NEAR_BACKDROP, 3, room("near", "Room", WIDTH, 100, NEAR, "", object(1, "", "Player", 32, 256, 48, 48),
            object(2, "den", "DecoyPortal", 500, 256, 32, 48) + object(3, "den", "DecoyStart", 440, 256, 0, 0))));
        write("picture/end.tmx", map(WIDTH, END_BACKDROP, 5, room("end", "Room", WIDTH, 200, END, "", "", "")));
        write("picture/den.tmx", map(DEN_WIDTH, 0, 0, room("den", "SideRoom", DEN_WIDTH, 300, DEN, "<property name=\"cave\" value=\"true\"/>", "", object(4, "den", "ReturnPortal", 320, 256, 32, 48))
            .replaceFirst("(type=\"SideRoom\"[^>]*)/>", "$1><properties><property name=\"cave\" type=\"bool\" value=\"true\"/></properties></object>")));
    }

    @AfterEach void restoreGlobals() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private void write(String name, String text) throws IOException {
        Path file = folder.resolve("tiles").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static String object(int id, String name, String type, int x, int y, int width, int height) {
        return "<object id=\"" + id + "\" name=\"" + name + "\" type=\"" + type + "\" x=\"" + x + "\" y=\"" + y + "\" width=\"" + width + "\" height=\"" + height + "\"/>";
    }

    private static String map(int width, int backdropX, int fireflies, String body) {
        return "<?xml version=\"1.0\"?><map width=\"" + width / TILE + "\" height=\"" + ROWS + "\" tilewidth=\"16\" tileheight=\"16\"><properties><property name=\"backdropx\" value=\"" + backdropX
            + "\"/><property name=\"fireflies\" value=\"" + fireflies + "\"/></properties><tileset firstgid=\"1\" source=\"sheet.tsx\"/>" + body + "</map>";
    }

    /** One row of {@code columns} tiles: {@code period} different ones from {@code tile} on, over and over. */
    private static String layer(String name, String attributes, String properties, int columns, int tile, int period) {
        StringBuilder cells = new StringBuilder();
        for (int c = 0; c < columns; c++) cells.append(c == 0 ? "" : ",").append(tile + c % period);
        return "<layer name=\"" + name + "\" width=\"" + columns + "\" height=\"1\" " + attributes + "><properties>" + properties + "</properties><data encoding=\"csv\">" + cells + "</data></layer>";
    }

    private static String room(String name, String kind, int width, int id, int tile, String ownLayer, String spawns, String markers) {
        int columns = width / TILE;
        return layer("decor", "", "<property name=\"scenery\" value=\"true\"/>" + ownLayer, columns, tile, 1) + layer("Background", "", "", columns, tile + PLAY, 1)
            + "<objectgroup name=\"Rooms\">" + object(id, name, kind, 0, 0, width, ROWS * TILE) + object(id + 1, name, "RoomStart", 64, 256, 0, 0) + object(id + 2, name, "RoomExit", width - 64, 256, 32, 48) + markers + "</objectgroup>"
            + "<objectgroup name=\"SpawnPoints\">" + spawns + "</objectgroup><objectgroup name=\"Collisions\">" + object(id + 3, "", "", 0, 304, width, 64) + "</objectgroup><objectgroup name=\"Hints\"></objectgroup>"
            + "<objectgroup name=\"foreground-" + name + "\" parallaxx=\"1.5\"><properties><property name=\"roomx\" value=\"0\"/></properties><object id=\"" + (id + 4)
            + "\" gid=\"" + (tile + FRONT) + "\" x=\"160\" y=\"100\" width=\"16\" height=\"16\"/></objectgroup>";
    }

    /** The sheet's tiles in the view, in the order the level draws them. */
    private List<Drawn> picture(Level level) {
        batch.record(LOG);
        level.render(batch, VIEW);
        List<Drawn> seen = new ArrayList<>();
        for (int i = 0; i < batch.drawnCount(); i++) {
            float x = batch.drawnX(i), y = batch.drawnY(i);
            if (!(batch.drawnRegion(i) instanceof CellRegion cell) || !SHEET.equals(cell.path)) continue;
            if (x < VIEW.x + VIEW.width && x + TILE > VIEW.x && y < VIEW.y + VIEW.height && y + TILE > VIEW.y) seen.add(new Drawn(Math.round(cell.sheetX / TILE) + 1, x, y));
        }
        return seen;
    }

    /** The whole width of the view in one row: a layer that has its first tile at {@code start} and repeats {@code period} tiles from {@code tile} on. */
    private static List<Drawn> row(float start, int tile, int period) {
        List<Drawn> row = new ArrayList<>();
        for (int n = 0; start + n * TILE < VIEW.x + VIEW.width; n++) if (start + (n + 1) * TILE > VIEW.x) row.add(new Drawn(tile + n % period, start + n * TILE, 0));
        return row;
    }

    /** What stands in the room itself; the foreground piece is at room x 160, seen from the camera at 90 at one and a half times the pace. */
    private static List<Drawn> own(int tile) {
        List<Drawn> own = new ArrayList<>(row(0, tile, 1));
        own.addAll(row(0, tile + PLAY, 1));
        own.add(new Drawn(tile + FRONT, 160 - VIEW.x / 2, 100 - TILE));
        return own;
    }

    /** A room's whole picture: a layer of factor f that starts {@code backdropX} px left of the room begins at f * camera - (its pace) * backdropX. */
    private static List<Drawn> room(int backdropX, int tile) {
        List<Drawn> all = new ArrayList<>(row(.75f * VIEW.x - .25f * backdropX, FAR, 1));
        all.addAll(row(.5f * VIEW.x - .5f * backdropX, CLOUD, PERIOD));
        all.addAll(own(tile));
        return all;
    }

    private void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
    }

    @Test void everyRoomDrawsItsOwnMapOverItsPartOfTheBackdrop() {
        Level level = harness.roomOf("picture-1", 0);
        assertEquals(room(NEAR_BACKDROP, NEAR), picture(level));
        stand(level, level.roomLayout.decoyIn(0).rect());
        assertEquals("den", level.currentRoomName());
        assertEquals(own(DEN), picture(level), "a cave draws its rock and nothing of the forest");
        stand(level, level.roomLayout.rooms.get(2).exit());
        assertEquals("near", level.currentRoomName());
        assertEquals(room(NEAR_BACKDROP, NEAR), picture(level));
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals("end", level.currentRoomName());
        assertEquals(room(END_BACKDROP, END), picture(level));
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(room(END_BACKDROP, END), picture(level), "after a death too");
    }

    @Test void theFirefliesChangeWithTheRoom() throws Exception {
        Level level = harness.roomOf("picture-1", 0);
        assertEquals(3, fireflies(level).size());
        stand(level, level.roomLayout.decoyIn(0).rect());
        assertEquals(0, fireflies(level).size(), "none in the cave");
        stand(level, level.roomLayout.rooms.get(2).exit());
        assertEquals(3, fireflies(level).size());
        level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
        List<?> swarm = List.copyOf(fireflies(level));
        assertEquals(5, swarm.size());
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(swarm, fireflies(level), "a death leaves the swarm as it flies");
    }

    /** The developer's reload opens the level anew and puts the hero back into the room he was in. */
    @Test void aReloadIntoALaterRoomTurnsToItsMap() throws Exception {
        Level level = harness.roomOf("picture-1", 0);
        level.reloadAt("end", new Vector2(200, 256));
        assertEquals("end", level.currentRoomName());
        assertEquals(5, fireflies(level).size());
        assertEquals(room(END_BACKDROP, END), picture(level));
    }

    private static List<?> fireflies(Level level) throws ReflectiveOperationException {
        var ambience = Level.class.getDeclaredField("ambience");
        ambience.setAccessible(true);
        return (List<?>) ambience.get(level);
    }
}
