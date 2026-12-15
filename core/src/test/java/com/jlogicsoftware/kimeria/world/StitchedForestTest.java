package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.LevelBaselineDump;
import com.jlogicsoftware.kimeria.testsupport.LevelSlicer;
import com.jlogicsoftware.kimeria.testsupport.OverlayFiles;
import com.jlogicsoftware.kimeria.tiled.ForegroundGroup;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The shipped Forest through the loader of room maps (#977, D286, step B): each level is cut in memory (a temp folder) into one map per room
 * by the test helper {@link LevelSlicer}, laid over the assets, and read through the real loader. The canonical text of
 * {@link LevelBaselineDump} must equal the single map's, and every room save of the baseline must open its room the same way.
 * The production split is step C of #977; this is its proof that the format loses nothing.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StitchedForestTest {
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private com.badlogic.gdx.Files previousFiles;
    private Path root;
    private final Map<String, String> single = new HashMap<>(), singleDigest = new HashMap<>();

    @BeforeAll void setUp() throws Exception {
        harness.setUp();
        previousFiles = Gdx.files;
        Gdx.files = new HeadlessFiles();
        root = Files.createTempDirectory("kimeria-stitch");
        OverlayFiles overlay = new OverlayFiles(Gdx.files, root);
        for (String level : KimeriaGame.levelNames()) {
            TiledMapData map = LevelBaselineDump.load(level);
            single.put(level, LevelBaselineDump.full(level, map));
            singleDigest.put(level, LevelBaselineDump.digest(level, map));
            LevelSlicer.slice(level, root);
            overlay.hide("tiles/" + level + ".tmx");
        }
        Gdx.files = overlay;
    }

    @AfterAll void tearDown() throws IOException {
        Gdx.files = previousFiles;
        harness.restoreGlobals();
        try (Stream<Path> walk = Files.walk(root)) { walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
    }

    private static String firstDifference(String expected, String actual) {
        String[] e = expected.split("\n", -1), a = actual.split("\n", -1);
        for (int i = 0; i < Math.max(e.length, a.length); i++) {
            String el = i < e.length ? e[i] : "(none)", al = i < a.length ? a[i] : "(none)";
            if (!el.equals(al)) return "line " + (i + 1) + "\n  single map: " + abbreviate(el) + "\n  stitched:   " + abbreviate(al);
        }
        return "(equal)";
    }

    private static String abbreviate(String s) { return s.length() > 400 ? s.substring(0, 400) + "..." : s; }

    @Test void everyLevelStitchesToTheTextOfItsSingleMap() {
        for (String level : KimeriaGame.levelNames()) {
            assertTrue(Files.isRegularFile(root.resolve("tiles/" + level + "/rooms.list")), level);
            TiledMapData stitched = LevelBaselineDump.load(level);
            String text = LevelBaselineDump.full(level, stitched);
            if (!single.get(level).equals(text)) fail(level + ": the stitched level differs from its single map, first at " + firstDifference(single.get(level), text));
            assertEquals(singleDigest.get(level), LevelBaselineDump.digest(level, stitched), level);
        }
    }

    @Test void everyRoomSaveOpensItsRoomFromTheStitchedLayout() throws IOException {
        int checked = 0;
        for (String line : Files.readAllLines(Path.of("src/test/resources/baseline/room-saves.txt"))) {
            if (line.isBlank()) continue;
            String[] cells = line.split("\t");
            RoomSave save = RoomSave.decode(cells[0]);
            Level opened = harness.roomOf(save.level(), 0);
            assertTrue(opened.hasRoom(save.room()), save.level() + " has the room " + save.room());
            opened.restore(save, new Player(harness.assets(), harness.game(), 0, 0));
            assertEquals(save.room(), opened.currentRoomName());
            String state = LevelBaselineTest.state(opened);
            assertEquals(cells[1], LevelBaselineDump.sha(state), save.level() + " " + save.room() + " opens differently from the stitched layout:\n" + state);
            checked++;
        }
        assertTrue(checked >= 60, "the baseline holds a save per main-route room: " + checked);
    }

    // ---- the list decides: widening a room, swapping two lines, inserting a room (#977, D286) ----

    /** One map line of a list, with its map file's text. */
    private static final class Line {
        final String kind, file;
        int offset;
        Line(String kind, String file, int offset) { this.kind = kind; this.file = file; this.offset = offset; }
        boolean holdsRoom() { return kind.equals("room") || kind.equals("side"); }
    }

    private static final Pattern MAP_LINE = Pattern.compile("^(room|side|gap)\\s+(\\S+)\\s+(\\d+)\\s*$"), TAG_ROOM = Pattern.compile("<object [^>]*type=\"(Room|SideRoom)\"[^>]*>");

    private Path listOf(String level) { return root.resolve("tiles/" + level + "/rooms.list"); }

    private List<String> rawList(String level) throws IOException { return Files.readAllLines(listOf(level)); }

    private static List<Line> linesOf(List<String> raw) {
        List<Line> out = new ArrayList<>();
        for (String l : raw) {
            Matcher m = MAP_LINE.matcher(l.trim());
            if (m.matches()) out.add(new Line(m.group(1), m.group(2), Integer.parseInt(m.group(3))));
        }
        return out;
    }

    private static String listText(List<String> raw, List<Line> lines) {
        StringBuilder out = new StringBuilder();
        int next = 0;
        for (String l : raw) {
            if (MAP_LINE.matcher(l.trim()).matches()) {
                Line line = lines.get(next++);
                out.append(String.format("%-5s %s %d%n", line.kind, line.file, line.offset));
            } else {
                out.append(l).append('\n');
            }
        }
        return out.toString();
    }

    private String mapText(String level, String file) throws IOException { return Files.readString(root.resolve("tiles/" + level + "/" + file)); }

    /** The map's width in tiles, from its own header. */
    private static int mapTiles(String text) {
        Matcher m = Pattern.compile("<map [^>]*? width=\"(\\d+)\"").matcher(text);
        assertTrue(m.find());
        return Integer.parseInt(m.group(1));
    }

    /** The map with {@code extra} more tile columns on its right: every layer as wide as the map grows, and its Room object grows with it. */
    private static String widen(String text, int extra) {
        int cols = mapTiles(text);
        String out = text.replaceFirst("(<map [^>]*? width=\")" + cols + "\"", "$1" + (cols + extra) + "\"");
        Matcher layers = Pattern.compile("(?s)<layer ([^>]*)>(.*?)</layer>").matcher(out);
        StringBuilder sb = new StringBuilder();
        while (layers.find()) {
            String head = layers.group(1), body = layers.group(2);
            if (!head.contains(" width=\"" + cols + "\"") && !head.contains("width=\"" + cols + "\"")) { layers.appendReplacement(sb, Matcher.quoteReplacement(layers.group())); continue; }
            head = head.replace("width=\"" + cols + "\"", "width=\"" + (cols + extra) + "\"");
            Matcher data = Pattern.compile("(?s)(<data encoding=\"csv\">)(.*?)(</data>)").matcher(body);
            assertTrue(data.find());
            String[] rows = data.group(2).trim().split("\n");
            StringBuilder grid = new StringBuilder("\n");
            for (int r = 0; r < rows.length; r++) {
                String row = rows[r].endsWith(",") ? rows[r].substring(0, rows[r].length() - 1) : rows[r];
                grid.append(row).append(",0".repeat(extra)).append(r + 1 < rows.length ? ",\n" : "\n");
            }
            body = body.substring(0, data.start(2)) + grid + body.substring(data.end(2));
            layers.appendReplacement(sb, Matcher.quoteReplacement("<layer " + head + ">" + body + "</layer>"));
        }
        layers.appendTail(sb);
        out = sb.toString();
        Matcher room = TAG_ROOM.matcher(out);
        assertTrue(room.find(), "a room map holds its Room");
        String tag = room.group(), grown = tag.replaceFirst(" width=\"(\\d+)\"", " width=\"@@\"");
        Matcher w = Pattern.compile(" width=\"(\\d+)\"").matcher(tag);
        assertTrue(w.find());
        grown = grown.replace("@@", Integer.toString(Integer.parseInt(w.group(1)) + extra * 16));
        return out.replace(tag, grown);
    }

    /** Which map file each object id and each foreground group lives in, read off the map files. */
    private Map<String, String> homes(String level, List<Line> lines) throws IOException {
        Map<String, String> home = new HashMap<>();
        Pattern id = Pattern.compile("<object[^>]*? id=\"(\\d+)\""), group = Pattern.compile("<objectgroup [^>]*name=\"(foreground[^\"]*)\"");
        for (Line l : lines) {
            String text = mapText(level, l.file);
            Matcher m = id.matcher(text);
            while (m.find()) home.put("id " + m.group(1), l.file);
            m = group.matcher(text);
            while (m.find()) home.put("group " + m.group(1), l.file);
        }
        return home;
    }

    private static String sig(TiledObject o) { return o.id + " " + o.type + " " + o.name + " " + new java.util.TreeMap<>(o.properties); }

    /** What a widening by {@code d} px of the map at {@code at} may change: the level is wider by d, later maps are d px right, nothing else differs. */
    private void assertMovedOnly(String level, TiledMapData was, TiledMapData now, List<Line> lines, int at, int tiles, int d, String what) throws IOException {
        Map<String, String> home = homes(level, lines);
        Map<String, Integer> offsetOf = new HashMap<>();
        for (Line l : lines) offsetOf.put(l.file, l.offset);
        int moved = offsetOf.get(lines.get(at).file) , dc = d / 16;
        assertEquals(was.widthTiles + dc, now.widthTiles, what + ": the level is wider by the new columns");
        for (Map.Entry<String, List<TiledObject>> g : was.objectGroups.entrySet()) {
            List<TiledObject> a = g.getValue(), b = now.objectGroups.get(g.getKey());
            assertNotNull(b, what + ": group " + g.getKey());
            assertEquals(a.size(), b.size(), what + ": group " + g.getKey() + " keeps its objects");
            for (int i = 0; i < a.size(); i++) {
                TiledObject o = a.get(i), n = b.get(i);
                assertEquals(sig(o), sig(n), what + ": group " + g.getKey() + " object " + i + " keeps its place in the order");
                assertNotNull(home.get("id " + o.id), what + ": no map file holds the object " + sig(o) + " of group " + g.getKey() + "; homes " + home.size());
                int shift = offsetOf.get(home.get("id " + o.id)) > moved ? d : 0;
                boolean grown = o.id == n.id && "Room".equals(o.type) || "SideRoom".equals(o.type);
                assertEquals(o.x + shift, n.x, what + ": " + sig(o) + " x");
                assertEquals(o.y, n.y, what + ": " + sig(o) + " y");
                assertEquals(o.height, n.height, what + ": " + sig(o) + " height");
                if (!(grown && home.get("id " + o.id).equals(lines.get(at).file))) assertEquals(o.width, n.width, what + ": " + sig(o) + " width");
                else assertEquals(o.width + d, n.width, what + ": the widened room's own width");
                if (o.polyline != null) for (int k = 0; k < o.polyline.length; k++) assertEquals(o.polyline[k] + (k % 2 == 0 ? shift : 0), n.polyline[k], what + ": " + sig(o) + " polyline " + k);
            }
        }
        assertEquals(was.foregroundGroups.size(), now.foregroundGroups.size(), what);
        for (int i = 0; i < was.foregroundGroups.size(); i++) {
            ForegroundGroup a = was.foregroundGroups.get(i), b = now.foregroundGroups.get(i);
            assertEquals(a.name, b.name, what + ": foreground order");
            assertEquals(a.roomX + (offsetOf.get(home.get("group " + a.name)) > moved ? d : 0), b.roomX, what + ": " + a.name + " roomx");
            assertArrayEquals(a.gids, b.gids, what + ": " + a.name);
            assertArrayEquals(a.x, b.x, what + ": " + a.name);
        }
        int end = moved / 16 + tiles;
        for (int r = 0; r < was.heightTiles; r++) for (int c = 0; c < was.widthTiles; c++) {
            int to = c < end ? c : c + dc;
            if (was.backgroundGrid[r][c] != now.backgroundGrid[r][to]) fail(what + ": play tile " + c + "," + r + " differs from " + to + "," + r + " of the wider level");
        }
        assertEquals(was.sceneryLayers.size(), now.sceneryLayers.size(), what);
        for (int i = 0; i < was.sceneryLayers.size(); i++) {
            SceneryLayer a = was.sceneryLayers.get(i), b = now.sceneryLayers.get(i);
            assertEquals(a.name, b.name, what);
            if (a.parallaxX < 1 || a.parallaxY < 1) {
                assertArrayEquals(a.gids, b.gids, what + ": the distant layer " + a.name + " is the backdrop's and does not move");
                continue;
            }
            for (int r = 0; r < a.rows; r++) for (int c = 0; c < a.columns; c++) {
                int to = c < end ? c : c + dc;
                int was0 = a.gids[r * a.columns + c], now0 = to < b.columns ? b.gids[r * b.columns + to] : 0;
                if (was0 != now0) fail(what + ": layer " + a.name + " cell " + c + "," + r + " differs from " + to + "," + r + " of the wider level");
            }
        }
    }

    @Test void everyRoomMayBeWidenedAndEveryOtherRoomOnlyMoves() throws IOException {
        long runs = 0, expected = 0;
        for (String level : KimeriaGame.levelNames()) {
            List<String> raw = rawList(level);
            List<Line> lines = linesOf(raw);
            TiledMapData was = LevelBaselineDump.load(level);
            Map<String, String> original = new HashMap<>();
            for (Line l : lines) { original.put(l.file, mapText(level, l.file)); if (l.holdsRoom()) expected += 3; }
            try {
                for (int at = 0; at < lines.size(); at++) {
                    if (!lines.get(at).holdsRoom()) continue;
                    for (int d : new int[] {16, 160, 640}) {
                        List<Line> wider = new ArrayList<>();
                        for (Line l : lines) wider.add(new Line(l.kind, l.file, l.offset > lines.get(at).offset ? l.offset + d : l.offset));
                        Files.writeString(root.resolve("tiles/" + level + "/" + lines.get(at).file), widen(original.get(lines.get(at).file), d / 16));
                        Files.writeString(listOf(level), listText(raw, wider));
                        String what = level + ", " + lines.get(at).file + " +" + d + " px";
                        TiledMapData now;
                        try {
                            now = LevelBaselineDump.load(level);
                        } catch (RuntimeException e) {
                            throw new AssertionError(what + " fails to load: " + e.getMessage(), e);
                        }
                        assertMovedOnly(level, was, now, lines, at, mapTiles(original.get(lines.get(at).file)), d, what);
                        runs++;
                    }
                    Files.writeString(root.resolve("tiles/" + level + "/" + lines.get(at).file), original.get(lines.get(at).file));
                }
            } finally {
                for (Line l : lines) Files.writeString(root.resolve("tiles/" + level + "/" + l.file), original.get(l.file));
                Files.writeString(listOf(level), listText(raw, lines));
            }
        }
        assertEquals(expected, runs, "every room and side cave of every level, in three widths");
        assertTrue(runs >= 3 * 60, "the Forest has dozens of rooms: " + runs);
    }

    private static List<String> names(TiledMapData map) {
        List<String> out = new ArrayList<>();
        RoomLayout layout = new RoomLayout(map);
        for (int i = 0; i < layout.linearCount; i++) out.add(layout.rooms.get(i).id());
        return out;
    }

    @Test void theListDecidesThePlayOrder() throws IOException {
        for (String level : KimeriaGame.levelNames()) {
            List<String> raw = rawList(level);
            List<Line> lines = linesOf(raw);
            List<String> was = names(LevelBaselineDump.load(level));
            List<Integer> rooms = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) if (lines.get(i).kind.equals("room")) rooms.add(i);
            try {
                // Two swapped lines in the middle: the rooms swap, nothing else about the level changes.
                int k = rooms.size() / 2;
                List<Line> swapped = new ArrayList<>();
                for (Line l : lines) swapped.add(new Line(l.kind, l.file, l.offset));
                java.util.Collections.swap(swapped, rooms.get(k), rooms.get(k + 1));
                Files.writeString(listOf(level), listText(raw, swapped));
                List<String> expected = new ArrayList<>(was);
                java.util.Collections.swap(expected, k, k + 1);
                assertEquals(expected, names(LevelBaselineDump.load(level)), level + ": swapping two room lines swaps the rooms");

                // A new room listed in the middle is played in the middle; one listed after the boss is refused, not played last by an old number.
                int height = LevelBaselineDump.load(level).heightTiles, right = (LevelBaselineDump.load(level).widthTiles + 8) * 16;
                String id = "new-" + level;
                Files.writeString(root.resolve("tiles/" + level + "/zz-" + id + ".tmx"), newRoom(id, height));
                for (boolean middle : new boolean[] {true, false}) {
                    List<String> text = new ArrayList<>(raw);
                    int at = middle ? raw.indexOf(raw.stream().filter(l -> l.trim().startsWith("room") && l.contains(lines.get(rooms.get(rooms.size() / 2)).file)).findFirst().orElseThrow()) : raw.size();
                    text.add(at, String.format("room  zz-%s.tmx %d", id, right));
                    Files.writeString(listOf(level), String.join("\n", text) + "\n");
                    if (middle) {
                        List<String> expectedMiddle = new ArrayList<>(was);
                        expectedMiddle.add(rooms.size() / 2, id);
                        assertEquals(expectedMiddle, names(LevelBaselineDump.load(level)), level + ": a room listed in the middle is in the middle");
                    } else {
                        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> names(LevelBaselineDump.load(level)), level + ": a room after the boss");
                        assertTrue(e.getMessage().contains("Every room except the last needs RoomExit"), e.getMessage());
                    }
                }
            } finally {
                Files.deleteIfExists(root.resolve("tiles/" + level + "/zz-new-" + level + ".tmx"));
                Files.writeString(listOf(level), listText(raw, lines));
            }
        }
    }

    /** A room map with the marker objects a room in play order needs, in a level {@code height} tiles high. */
    private static String newRoom(String name, int height) {
        StringBuilder grid = new StringBuilder();
        for (int r = 0; r < height; r++) { grid.append("0,0,0,0,0,0,0,0,0,0"); grid.append(r + 1 < height ? ",\n" : "\n"); }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<map version=\"1.10\" orientation=\"orthogonal\" width=\"10\" height=\"" + height + "\" tilewidth=\"16\" tileheight=\"16\">\n"
            + " <tileset firstgid=\"1\" source=\"../ForestTerrain.tsx\"/>\n <layer id=\"1\" name=\"Background\" width=\"10\" height=\"" + height + "\"><data encoding=\"csv\">\n" + grid + "</data></layer>\n"
            + " <objectgroup name=\"Rooms\">\n <object id=\"990001\" name=\"" + name + "\" type=\"Room\" x=\"0\" y=\"0\" width=\"160\" height=\"" + height * 16 + "\"/>\n"
            + " <object id=\"990002\" name=\"" + name + "\" type=\"RoomStart\" x=\"16\" y=\"16\"/>\n"
            + " <object id=\"990003\" name=\"" + name + "\" type=\"RoomExit\" x=\"128\" y=\"16\" width=\"16\" height=\"48\"/>\n </objectgroup>\n</map>\n";
    }
}
