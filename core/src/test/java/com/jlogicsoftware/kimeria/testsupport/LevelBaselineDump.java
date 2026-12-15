package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.tiled.ForegroundGroup;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.world.RoomMap;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The baseline of #977 (D286): one canonical, deterministic text per level, read through the real loader ({@link TiledMapData#load}),
 * so every later step of the split can be compared with what a level was before it. {@link #full} is the text (MBs, regenerated on
 * demand, never committed); {@link #digest} is the compact form that is committed: counts plus sha256 per room and per layer.
 *
 * <p>The text, in the coordinates of the map: the map properties; per object group (sorted by name, objects in file order) one line per object
 * (id, type, name, x, y, w, h, sorted properties, polyline); the play grid and each scenery layer (size, offset, parallax factors,
 * drift, opacity, sorted properties, the grid as gids); each foreground group ({@code roomx}, factors, every piece). A room is every
 * {@code Room} and {@code SideRoom} of the {@code Rooms} group; an object, or a column of a grid, belongs to the room holding its
 * centre (its column), and what lies in no room is a bucket of its own, so a stretch dropped by the split is named, not lost in a total.
 */
public final class LevelBaselineDump {
    /** The bucket of whatever lies in no room (the gaps between rooms). */
    public static final String OUTSIDE = "(outside)";
    private static final String PLAY = "play", NL = "\n";
    private static final int SHORT = 12;

    private LevelBaselineDump() { }

    /**
     * The loader's view of a shipped level, with no textures (a stub {@link Assets}); {@code Gdx.files} must be set. A level that is one long map has one
     * part, named as the level; a list of rooms has the world's backdrop first, then each room and cave under its own name, in room coordinates.
     */
    public static Map<String, TiledMapData> load(String level) {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new Cell(path, x, y, w, h); }
        };
        LevelPlan plan = LevelPlan.load(assets, level);
        Map<String, TiledMapData> parts = new LinkedHashMap<>();
        parts.put(plan.rooms.get(0).map == plan.world ? level : level + " backdrop", plan.world);
        for (RoomMap room : plan.rooms) if (room.map != plan.world) parts.put(level + " " + room.room.id(), room.map);
        return parts;
    }

    /** The empty region the stub gives, which remembers the image and the rectangle it was cut from. */
    private static final class Cell extends TextureRegion {
        final String path;
        final float x, y, w, h;
        Cell(String path, float x, float y, float w, float h) { this.path = path; this.x = x; this.y = y; this.w = w; this.h = h; }
        String text() { return path + "@" + num(x) + "," + num(y) + "," + num(w) + "," + num(h); }
        /** The picture's origin, written as {@code TiledMapData.tileSource} writes it. */
        String source() { return path + "@" + (int) x + "," + (int) y; }
    }

    /** One room: its name, kind and bounds in level coordinates. */
    private record Room(String name, String type, float x, float y, float w, float h) {
        boolean holds(float px, float py) { return px >= x && px < x + w && py >= y && py < y + h; }
        boolean holdsColumn(int column, int tile) { float px = column * tile + tile / 2f; return px >= x && px < x + w; }
    }

    private static List<Room> rooms(TiledMapData map) {
        List<Room> out = new ArrayList<>();
        List<TiledObject> layer = map.objectGroups.get("Rooms");
        if (layer != null) for (TiledObject o : layer) if ("Room".equals(o.type) || "SideRoom".equals(o.type)) out.add(new Room(o.name, o.type, o.x, o.y, o.width, o.height));
        return out;
    }

    private static String ownerOf(List<Room> rooms, TiledObject o) {
        for (Room r : rooms) if (r.holds(o.x + o.width / 2, o.y + o.height / 2)) return r.name;
        return OUTSIDE;
    }

    private static String columnOwner(List<Room> rooms, int column, int tile) {
        for (Room r : rooms) if (r.holdsColumn(column, tile)) return r.name;
        return OUTSIDE;
    }

    private static String num(float v) { return Float.toString(v); }

    private static String objectLine(TiledObject o) {
        StringBuilder s = new StringBuilder();
        s.append("object id=").append(o.id).append(" type=").append(o.type).append(" name=").append(o.name)
            .append(" x=").append(num(o.x)).append(" y=").append(num(o.y)).append(" w=").append(num(o.width)).append(" h=").append(num(o.height));
        s.append(" props={");
        new TreeMap<>(o.properties).forEach((k, v) -> s.append(k).append('=').append(v.replace("\n", "\\n")).append(';'));
        s.append('}');
        if (o.polyline != null) { s.append(" polyline="); for (int i = 0; i < o.polyline.length; i++) s.append(i == 0 ? "" : ",").append(num(o.polyline[i])); }
        return s.toString();
    }

    private static String gridRow(String[] cells, int columns, int row, int from, int to) {
        StringBuilder s = new StringBuilder();
        for (int c = from; c < to; c++) s.append(c == from ? "" : ",").append(cells[row * columns + c]);
        return s.toString();
    }

    /**
     * A grid in row-major cell tokens with its size. A cell is {@code 0} (empty), or the short sha256 of the picture the game draws
     * there (image, x, y): for the play layer ({@code backgroundGrid}) what {@code TiledMapData.tile} gives, for a scenery layer the
     * region in {@code SceneryLayer.cells}, checked against {@code tileSource(gids[i])}; the flip bits come after it (play layer), or
     * {@code none} when no picture is drawn. The gid number never enters the text: a room map that numbers
     * its tilesets differently reads the same when it draws the same pictures. {@code legend} maps each token to its source, sorted.
     */
    private record Grid(String name, int columns, int rows, String[] cells, String header, String legend) { }

    /** Turns the pictures the game draws into tokens; collects the legend of the tokens it gave. */
    private static final class Tokens {
        private final TiledMapData map;
        private final TreeMap<String, String> legend = new TreeMap<>();
        Tokens(TiledMapData map) { this.map = map; }

        private String token(String text, int flags) {
            String token = text == null ? "none" : sha(text).substring(0, SHORT);
            legend.put(token, text == null ? "none" : text);
            return flags == 0 ? token : token + "/f" + Integer.toHexString(flags >>> 28);
        }

        /** The play grid, as the game draws it: {@link TiledMapData#tile} (the first tileset only), flip bits kept after the token. */
        String[] play(int[] gids) {
            String[] out = new String[gids.length];
            for (int i = 0; i < gids.length; i++) {
                int gid = gids[i];
                if (gid == 0) { out[i] = "0"; continue; }
                TextureRegion r = map.tile(gid);
                out[i] = token(r instanceof Cell c ? c.source() : null, gid & ~0x0FFFFFFF);
            }
            return out;
        }

        /**
         * A scenery layer, as the game draws it: the region in {@code cells[i]} (the stub's image and rectangle). It must agree with
         * {@code tileSource(gids[i])}, which {@code WindSpots} reads through {@code gids}; one present without the other, or two pictures, fails.
         */
        String[] scenery(SceneryLayer l) {
            String[] out = new String[l.cells.length];
            for (int i = 0; i < out.length; i++) {
                TextureRegion r = l.cells[i];
                int gid = l.gids[i];
                TiledMapData.TileSource src = gid == 0 ? null : map.tileSource(gid);
                String viaGid = src == null ? null : src.image() + "@" + src.x() + "," + src.y();
                String viaCell = r == null ? null : r instanceof Cell c ? c.source() : "(not a stub region)";
                String at = "layer " + l.name + " cell " + i + " (column " + i % l.columns + ", row " + i / l.columns + ")";
                if (!java.util.Objects.equals(viaGid, viaCell))
                    throw new IllegalStateException(at + ": cells[] holds " + viaCell + " but tileSource(gids[]=" + gid + ") is " + viaGid);
                out[i] = viaCell == null ? "0" : token(viaCell, 0);
            }
            return out;
        }

        String legendText() {
            StringBuilder s = new StringBuilder();
            legend.forEach((k, v) -> s.append("  source ").append(k).append(' ').append(v).append(NL));
            return s.toString();
        }
    }

    private static List<Grid> grids(TiledMapData map) {
        List<Grid> out = new ArrayList<>();
        Tokens play0 = new Tokens(map);
        int[] play = new int[map.widthTiles * map.heightTiles];
        for (int r = 0; r < map.heightTiles; r++) for (int c = 0; c < map.widthTiles; c++) play[r * map.widthTiles + c] = map.backgroundGrid[r][c];
        String[] playCells = play0.play(play);
        out.add(new Grid(PLAY, map.widthTiles, map.heightTiles, playCells, "tilelayer " + PLAY + " size=" + map.widthTiles + "x" + map.heightTiles
            + " tile=" + map.tileWidth + "x" + map.tileHeight, play0.legendText()));
        for (SceneryLayer l : map.sceneryLayers) {
            StringBuilder h = new StringBuilder("tilelayer " + l.name + " size=" + l.columns + "x" + l.rows + " offset=" + num(l.offsetX) + "," + num(l.offsetY)
                + " parallax=" + l.parallaxX + "," + l.parallaxY + " opacity=" + num(l.opacity) + " drift=" + num(l.driftX) + " wrap=" + num(l.wrapX) + " props={");
            new TreeMap<>(l.properties).forEach((k, v) -> h.append(k).append('=').append(v).append(';'));
            Tokens t = new Tokens(map);
            String[] cells = t.scenery(l);
            out.add(new Grid(l.name, l.columns, l.rows, cells, h.append('}').toString(), t.legendText()));
        }
        return out;
    }

    private static String foregroundLine(ForegroundGroup g) {
        StringBuilder s = new StringBuilder("foreground " + g.name + " roomx=" + num(g.roomX) + " factor=" + g.factorX + "," + g.factorY + " count=" + g.count);
        for (int i = 0; i < g.count; i++)
            s.append(NL).append("  piece ").append(g.names[i]).append(" x=").append(num(g.x[i])).append(" y=").append(num(g.y[i])).append(" w=").append(num(g.width[i]))
                .append(" h=").append(num(g.height[i])).append(" flip=").append(g.flipX[i] ? 1 : 0).append(g.flipY[i] ? 1 : 0)
                .append(" region=").append(g.regions[i] instanceof Cell c ? c.text() : "none");
        return s.toString();
    }

    /** The full canonical text of a level, or of one of its parts. */
    public static String full(String level, TiledMapData map) {
        StringBuilder s = new StringBuilder("level " + level + " size=" + map.widthTiles + "x" + map.heightTiles + " tile=" + map.tileWidth + "x" + map.tileHeight + NL);
        new TreeMap<>(map.properties).forEach((k, v) -> s.append("property ").append(k).append('=').append(v).append(NL));
        List<Room> rooms = rooms(map);
        for (Room r : rooms) s.append("room ").append(r.name).append(' ').append(r.type).append(" x=").append(num(r.x)).append(" y=").append(num(r.y)).append(" w=").append(num(r.w)).append(" h=").append(num(r.h)).append(NL);
        for (Map.Entry<String, List<TiledObject>> g : new TreeMap<>(map.objectGroups).entrySet()) {
            s.append("objectgroup ").append(g.getKey()).append(" count=").append(g.getValue().size()).append(NL);
            for (TiledObject o : g.getValue()) s.append(objectLine(o)).append(NL);
        }
        for (Grid g : grids(map)) {
            s.append(g.header).append(NL).append(g.legend);
            for (int r = 0; r < g.rows; r++) s.append("  row ").append(r).append(' ').append(gridRow(g.cells, g.columns, r, 0, g.columns)).append(NL);
        }
        for (ForegroundGroup g : map.foregroundGroups) s.append(foregroundLine(g)).append(NL);
        return s.toString();
    }

    /**
     * The committed digest of a level: counts, then per layer and per room sha256. A room line carries the sha256 of the room's objects
     * and of its tile columns over all layers, and a short sha256 of each layer's columns, so a mismatch names the room and the layer.
     */
    public static String digest(String level, TiledMapData map) {
        List<Room> rooms = rooms(map);
        List<String> names = new ArrayList<>();
        for (Room r : rooms) names.add(r.name);
        names.add(OUTSIDE);
        StringBuilder s = new StringBuilder("level " + level + " size=" + map.widthTiles + "x" + map.heightTiles + " sha256=" + sha(full(level, map)) + NL);
        s.append("  properties n=").append(map.properties.size()).append(" sha256=").append(sha(propertiesText(map))).append(NL);
        for (Map.Entry<String, List<TiledObject>> g : new TreeMap<>(map.objectGroups).entrySet()) {
            StringBuilder t = new StringBuilder();
            for (TiledObject o : g.getValue()) t.append(objectLine(o)).append(NL);
            s.append("  objectgroup ").append(g.getKey()).append(" n=").append(g.getValue().size()).append(" sha256=").append(sha(t.toString())).append(NL);
        }
        List<Grid> grids = grids(map);
        for (Grid g : grids) {
            StringBuilder t = new StringBuilder(g.header).append(NL).append(g.legend);
            for (int r = 0; r < g.rows; r++) t.append(gridRow(g.cells, g.columns, r, 0, g.columns)).append(NL);
            int filled = 0;
            for (String cell : g.cells) if (!cell.equals("0")) filled++;
            s.append("  ").append(g.header.replaceAll(" props=\\{.*", "")).append(" filled=").append(filled).append(" sha256=").append(sha(t.toString())).append(NL);
        }
        for (ForegroundGroup g : map.foregroundGroups) s.append("  ").append(g.name).append(" roomx=").append(num(g.roomX)).append(" n=").append(g.count).append(" sha256=").append(sha(foregroundLine(g))).append(NL);
        for (String name : names) {
            Room room = null;
            for (Room r : rooms) if (r.name.equals(name)) room = r;
            StringBuilder objects = new StringBuilder();
            int n = 0;
            for (Map.Entry<String, List<TiledObject>> g : new TreeMap<>(map.objectGroups).entrySet())
                for (TiledObject o : g.getValue()) if (ownerOf(rooms, o).equals(name)) { objects.append(g.getKey()).append(' ').append(objectLine(o)).append(NL); n++; }
            for (ForegroundGroup g : map.foregroundGroups) if (g.name.endsWith("-" + name) && (g.name.equals("foreground-" + name) || g.name.equals("foreground-near-" + name))) { objects.append(foregroundLine(g)).append(NL); n++; }
            StringBuilder tiles = new StringBuilder(), perLayer = new StringBuilder();
            int cells = 0;
            for (Grid g : grids) {
                StringBuilder t = new StringBuilder();
                for (int c = 0; c < g.columns; c++) {
                    if (!columnOwner(rooms, c, map.tileWidth).equals(name)) continue;
                    t.append(c).append(':');
                    for (int r = 0; r < g.rows; r++) t.append(g.cells[r * g.columns + c]).append(r + 1 < g.rows ? "," : "");
                    t.append(NL);
                    cells += g.rows;
                }
                tiles.append(g.name).append(NL).append(t);
                perLayer.append(' ').append(g.name).append('=').append(sha(t.toString()), 0, SHORT);
            }
            s.append("  room ").append(name).append(room == null ? "" : " " + room.type + " x=" + num(room.x) + " y=" + num(room.y) + " w=" + num(room.w) + " h=" + num(room.h))
                .append(" objects=").append(n).append(':').append(sha(objects.toString())).append(" tilecells=").append(cells).append(':').append(sha(tiles.toString()))
                .append(" layers:").append(perLayer).append(NL);
        }
        return s.toString();
    }

    private static String propertiesText(TiledMapData map) {
        StringBuilder s = new StringBuilder();
        new TreeMap<>(map.properties).forEach((k, v) -> s.append(k).append('=').append(v).append(NL));
        return s.toString();
    }

    public static String sha(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder s = new StringBuilder();
            for (byte b : d) s.append(String.format("%02x", b));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
