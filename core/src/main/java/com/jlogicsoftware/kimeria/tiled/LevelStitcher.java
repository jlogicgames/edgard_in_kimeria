package com.jlogicsoftware.kimeria.tiled;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads a level made of one Tiled map per room (#977, D286) and composes the one {@link TiledMapData} in level coordinates that the
 * single-map loader gives for a level in one file, so {@code Level}, {@code RoomLayout}, saves and effects see no difference. The format
 * is described in {@code docs/DEVELOPMENT.md} ("Architecture", "One map per room"); in short:
 *
 * <p>{@code tiles/<level>/rooms.list} is a text file, one directive per line (a line starting with {@code #} is a comment):
 * <pre>
 * property fireflies 240          a level-wide map property (the room maps' own map properties are ignored)
 * layers sky far mid floor-decor  optional: the draw order of the scenery layers (default: first seen)
 * backdrop backdrop.tmx            the one shared map of every layer with a parallax factor below 1, at offset 0 (at most one)
 * room   one.tmx   0              a room map and its x offset in level px (a multiple of the tile width)
 * side   cave.tmx  1712           a side cave (its Rooms group holds a SideRoom)
 * gap    gap-1.tmx 656            content that lies in no room: tiles, scenery, objects
 * </pre>
 * Rooms are in play order, and the list decides it: the objects of a group and the foreground groups come map by map in list order, each
 * map's in file order; the property {@code order-after} moves one right behind another of its group. Every map has its own coordinates from
 * 0; the loader shifts objects, polylines, {@code roomx} and tiles by the offset, renumbers the gids into one tileset table (the play
 * layer's tileset must come first in every map) and pastes the play grid and each factor 1 scenery layer into level-wide grids. A layer with
 * a factor below 1 lives in the backdrop map only, whole, so widening a room never touches it.
 */
final class LevelStitcher {
    /** The file that makes a directory a level, next to which the level's room maps lie. */
    static final String LIST = "rooms.list";
    /**
     * An object property (the id of another object of the group) or a foreground group property (the name of another group): the one
     * is placed right behind that one, instead of where its map stands in the list. Never on a Room or SideRoom: the list orders those.
     */
    static final String ORDER_AFTER = "order-after";
    private static final String ROOMS = "Rooms", ROOM = "Room", SIDE_ROOM = "SideRoom";
    /** The words of a list line: the directive, then the name of a property, or a map file and its x offset. */
    private static final int NAME_WORD = 1, FILE_WORD = 1, OFFSET_WORD = 2, MAP_LINE_WORDS = 3, BACKDROP_LINE_WORDS = 2;
    /** A polyline holds x, y pairs: its x values are the even entries. */
    private static final int XY = 2;

    private LevelStitcher() { }

    /** What a list line makes of its map. */
    private enum Kind { ROOM, SIDE, GAP, BACKDROP }

    /** A map of the list, with the part it loaded as. */
    private static final class Entry {
        Kind kind;
        String file, path;
        int offset;
        int line;
        TiledMapData part;
        /** The Room or SideRoom of the map (null for a gap), in the map's own coordinates. */
        TiledObject room;

        String describe() { return (room != null ? kind.name().toLowerCase() + " '" + room.name + "' (" : kind == Kind.BACKDROP ? "backdrop (" : "map (") + file + ")"; }
    }

    /** The list path of a level when {@code tmxPath} names a level that is split, null when it is a single map (or a missing one). */
    static String listFor(String tmxPath) {
        if (!tmxPath.endsWith(".tmx")) return null;
        String list = tmxPath.substring(0, tmxPath.length() - ".tmx".length()) + "/" + LIST;
        if (!Gdx.files.internal(list).exists()) return null;
        if (Gdx.files.internal(tmxPath).exists())
            throw new IllegalStateException("Level " + levelName(list) + ": both " + tmxPath + " and " + list + " exist; a level has one layout, the single map or the room maps (#977)");
        return list;
    }

    private static String levelName(String listPath) {
        String dir = listPath.substring(0, listPath.length() - LIST.length() - 1);
        return dir.substring(dir.lastIndexOf('/') + 1);
    }

    private static IllegalArgumentException fail(String level, String where, String cause) {
        return new IllegalArgumentException("Level " + level + (where.isEmpty() ? "" : ", " + where) + ": " + cause);
    }

    static TiledMapData load(String listPath, Assets assets) {
        String level = levelName(listPath);
        String dir = listPath.substring(0, listPath.length() - LIST.length() - 1);
        Map<String, String> properties = new HashMap<>();
        List<String> layerOrder = new ArrayList<>();
        List<Entry> entries = readList(level, listPath, dir, properties, layerOrder);
        if (entries.isEmpty()) throw fail(level, listPath, "the list names no map");

        // 1. Every map, checked against its own kind.
        int tw = 0, th = 0, rows = 0;
        for (Entry e : entries) {
            if (!Gdx.files.internal(e.path).exists()) throw fail(level, "line " + e.line + " of the list", "the map " + e.file + " is missing (" + e.path + ")");
            try {
                e.part = TiledMapData.loadSingle(e.path, assets);
            } catch (RuntimeException ex) {
                throw fail(level, "map " + e.file, rootMessage(ex));
            }
            TiledMapData p = e.part;
            if (tw == 0) { tw = p.tileWidth; th = p.tileHeight; rows = p.heightTiles; }
            if (p.tileWidth != tw || p.tileHeight != th) throw fail(level, "map " + e.file, "tiles are " + p.tileWidth + "x" + p.tileHeight + " px, the level's are " + tw + "x" + th);
            if (p.heightTiles != rows) throw fail(level, "map " + e.file, "it is " + p.heightTiles + " tiles high, the level's maps are " + rows);
            if (e.offset % tw != 0) throw fail(level, "line " + e.line + " of the list", "the x offset " + e.offset + " of " + e.file + " is not a multiple of the tile width " + tw);
            findRoom(level, e);
            checkLayers(level, e);
        }

        // 2. The rooms: named once, inside their map, not overlapping.
        Map<String, Entry> byName = new HashMap<>();
        List<Entry> rooms = new ArrayList<>();
        for (Entry e : entries) {
            if (e.room == null) continue;
            Entry twin = byName.put(e.room.name, e);
            if (twin != null) throw fail(level, e.describe(), "the room name is also used by " + twin.file);
            rooms.add(e);
        }
        for (int i = 0; i < rooms.size(); i++) {
            for (int j = i + 1; j < rooms.size(); j++) {
                Entry a = rooms.get(i), b = rooms.get(j);
                float ax = a.room.x + a.offset, bx = b.room.x + b.offset;
                if (ax < bx + b.room.width && bx < ax + a.room.width && a.room.y < b.room.y + b.room.height && b.room.y < a.room.y + a.room.height)
                    throw fail(level, a.describe(), "overlaps room '" + b.room.name + "' (" + b.file + "): x " + fmt(ax) + " to " + fmt(ax + a.room.width) + " and x " + fmt(bx) + " to " + fmt(bx + b.room.width));
            }
        }

        // 3. The level: its size, properties and one tileset table.
        TiledMapData level0 = new TiledMapData();
        level0.assets = assets;
        level0.tileWidth = tw;
        level0.tileHeight = th;
        level0.heightTiles = rows;
        int columns = 0;
        for (Entry e : entries) if (e.kind != Kind.BACKDROP) columns = Math.max(columns, e.offset / tw + e.part.widthTiles);
        level0.widthTiles = columns;
        level0.backgroundGrid = new int[rows][columns];
        level0.properties.putAll(properties);
        Tilesets sets = new Tilesets(level, level0, entries);

        // 4. Objects, the play grid, scenery layers, foreground groups.
        pasteObjects(level, level0, entries);
        pastePlayGrid(level, level0, entries, sets);
        pasteScenery(level, level0, entries, sets, layerOrder);
        pasteForeground(level, level0, entries, sets);
        try {
            level0.validateForegrounds();
        } catch (IllegalArgumentException ex) {
            throw fail(level, "", ex.getMessage());
        }
        return level0;
    }

    private static String rootMessage(Throwable t) {
        String message = t.getMessage();
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
            if (t.getMessage() != null) message = t.getMessage();
        }
        return message == null ? t.getClass().getSimpleName() : message;
    }

    private static String fmt(float v) { return v == (long) v ? Long.toString((long) v) : Float.toString(v); }

    // ---- the list ----

    private static List<Entry> readList(String level, String listPath, String dir, Map<String, String> properties, List<String> layerOrder) {
        List<Entry> out = new ArrayList<>();
        String[] lines = Gdx.files.internal(listPath).readString("UTF-8").split("\n", -1);
        for (int n = 0; n < lines.length; n++) {
            String text = lines[n];
            text = text.trim();
            if (text.isEmpty() || text.startsWith("#")) continue; // a comment is a whole line: a property value may hold '#' (a colour)
            String where = "line " + (n + 1) + " of the list";
            String[] t = text.split("\\s+");
            switch (t[0]) {
                case "property": {
                    if (t.length <= NAME_WORD) throw fail(level, where, "property needs a name and a value");
                    String rest = text.substring("property".length()).trim();
                    String value = rest.substring(t[NAME_WORD].length()).trim();
                    properties.put(t[NAME_WORD], value);
                    break;
                }
                case "layers":
                    for (int i = 1; i < t.length; i++) layerOrder.add(t[i]);
                    break;
                case "room": case "side": case "gap": case "backdrop": {
                    boolean backdrop = t[0].equals("backdrop");
                    if (backdrop ? t.length != BACKDROP_LINE_WORDS : t.length != MAP_LINE_WORDS)
                        throw fail(level, where, backdrop ? "backdrop needs a map file and no x offset (it lies at 0)" : t[0] + " needs a map file and an x offset");
                    Entry e = new Entry();
                    e.kind = backdrop ? Kind.BACKDROP : t[0].equals("room") ? Kind.ROOM : t[0].equals("side") ? Kind.SIDE : Kind.GAP;
                    if (backdrop) for (Entry other : out) if (other.kind == Kind.BACKDROP) throw fail(level, where, "a level has one backdrop map, and " + other.file + " is one already");
                    e.file = t[FILE_WORD];
                    e.path = normalize(dir + "/" + t[FILE_WORD]);
                    e.line = n + 1;
                    if (!backdrop) {
                        try {
                            e.offset = Integer.parseInt(t[OFFSET_WORD]);
                        } catch (NumberFormatException ex) {
                            throw fail(level, where, "the x offset '" + t[OFFSET_WORD] + "' is not a whole number of px");
                        }
                        if (e.offset < 0) throw fail(level, where, "the x offset " + e.offset + " of " + t[FILE_WORD] + " is negative");
                    }
                    for (Entry other : out) if (other.path.equals(e.path)) throw fail(level, where, "the map " + t[FILE_WORD] + " is listed twice");
                    out.add(e);
                    break;
                }
                default:
                    throw fail(level, where, "unknown directive '" + t[0] + "' (property, layers, backdrop, room, side or gap)");
            }
        }
        return out;
    }

    private static String normalize(String path) {
        List<String> parts = new ArrayList<>();
        for (String part : path.split("/")) {
            if (part.equals("..")) {
                if (!parts.isEmpty()) parts.remove(parts.size() - 1);
            } else if (!part.equals(".") && !part.isEmpty()) {
                parts.add(part);
            }
        }
        return String.join("/", parts);
    }

    /** Finds the one Room (or SideRoom) a room map holds, checks it against the map's size and that a gap holds none. */
    private static void findRoom(String level, Entry e) {
        TiledMapData p = e.part;
        TiledObject found = null;
        for (TiledObject o : p.layer(ROOMS)) {
            boolean room = ROOM.equals(o.type), side = SIDE_ROOM.equals(o.type);
            if (!room && !side) continue;
            if (e.kind == Kind.GAP || e.kind == Kind.BACKDROP)
                throw fail(level, "map " + e.file, "it is listed as " + (e.kind == Kind.GAP ? "a gap" : "the backdrop") + " but holds the " + o.type + " '" + o.name + "'");
            if ((e.kind == Kind.ROOM) != room) throw fail(level, "map " + e.file, "it is listed as '" + e.kind.name().toLowerCase() + "' but holds the " + o.type + " '" + o.name + "'");
            if (found != null) throw fail(level, "map " + e.file, "it holds more than one " + o.type + " ('" + found.name + "' and '" + o.name + "')");
            found = o;
        }
        if (e.kind == Kind.GAP || e.kind == Kind.BACKDROP) return;
        if (found == null) throw fail(level, "map " + e.file, "it is listed as '" + e.kind.name().toLowerCase() + "' but holds no " + (e.kind == Kind.ROOM ? ROOM : SIDE_ROOM) + " object in its Rooms group");
        e.room = found;
        float w = p.widthPx(), h = p.heightPx();
        // The map covers the room: whole tile columns, so at most one tile of slack on each side.
        boolean inside = found.x >= 0 && found.y >= 0 && found.x + found.width <= w && found.y + found.height <= h;
        boolean snug = w - found.width < 2 * p.tileWidth && h - found.height < 2 * p.tileHeight;
        if (!inside || !snug)
            throw fail(level, e.describe(), "the map is " + fmt(w) + "x" + fmt(h) + " px but its " + found.type + " is " + fmt(found.width) + "x" + fmt(found.height) + " at " + fmt(found.x) + "," + fmt(found.y)
                + " (the room must lie inside the map, within one tile of its edges)");
    }

    /** True for a layer that does not move with the camera one to one: the distant background. */
    private static boolean distant(SceneryLayer l) { return l.parallaxX < 1 || l.parallaxY < 1; }

    /** The backdrop holds distant scenery layers and nothing else; no other map holds a distant layer. */
    private static void checkLayers(String level, Entry e) {
        TiledMapData p = e.part;
        for (SceneryLayer l : p.sceneryLayers) {
            if (e.kind != Kind.BACKDROP && distant(l))
                throw fail(level, e.describe(), "the layer '" + l.name + "' has a parallax factor of " + l.parallaxX + "," + l.parallaxY + " (below 1): a distant layer lives in the level's backdrop map, listed with 'backdrop'");
            if (e.kind == Kind.BACKDROP && !distant(l))
                throw fail(level, e.describe(), "the layer '" + l.name + "' has a parallax factor of 1: the backdrop holds only layers below 1, the rest stay in the room maps");
        }
        if (e.kind != Kind.BACKDROP) return;
        for (Map.Entry<String, List<TiledObject>> g : p.objectGroups.entrySet())
            if (!g.getValue().isEmpty()) throw fail(level, e.describe(), "it holds " + g.getValue().size() + " objects in the group " + g.getKey() + ": the backdrop holds scenery layers only");
        if (!p.foregroundGroups.isEmpty()) throw fail(level, e.describe(), "it holds the foreground group " + p.foregroundGroups.get(0).name + ": the backdrop holds scenery layers only");
        for (int[] row : p.backgroundGrid) for (int gid : row) if (gid != 0) throw fail(level, e.describe(), "its play layer holds tiles: the backdrop holds scenery layers only");
    }

    // ---- tilesets ----

    /** The level's one tileset table: the play layer's tileset first, the rest in the order the maps first use them, and a gid translation per map. */
    private static final class Tilesets {
        final String level;
        final TiledMapData target;
        final Map<String, TiledMapData.Tileset> bySource = new HashMap<>();
        private final Map<TiledMapData, Map<Integer, Integer>> cache = new HashMap<>();
        private int nextGid = 1;

        Tilesets(String level, TiledMapData target, List<Entry> entries) {
            this.level = level;
            this.target = target;
            String terrain = null;
            for (Entry e : entries) {
                List<TiledMapData.Tileset> sets = e.part.tilesets;
                if (sets.isEmpty()) continue;
                if (terrain == null) terrain = sets.get(0).source;
                else if (!terrain.equals(sets.get(0).source))
                    throw fail(level, e.describe(), "its first tileset is " + sets.get(0).source + ", but the play layer's tileset " + terrain + " must come first in every map");
                for (TiledMapData.Tileset ts : sets) {
                    if (bySource.containsKey(ts.source)) continue;
                    TiledMapData.Tileset copy = new TiledMapData.Tileset();
                    copy.firstGid = nextGid;
                    copy.tileCount = ts.tileCount;
                    copy.columns = ts.columns;
                    copy.tileWidth = ts.tileWidth;
                    copy.tileHeight = ts.tileHeight;
                    copy.sheet = ts.sheet;
                    copy.source = ts.source;
                    copy.images.putAll(ts.images);
                    nextGid += Math.max(1, copy.span());
                    bySource.put(ts.source, copy);
                    target.tilesets.add(copy);
                }
            }
            if (!target.tilesets.isEmpty()) target.useFirstTileset();
        }

        /**
         * A map's gid as the level numbers it; 0 stays 0. The gid is plain: a tile layer cannot hold flip bits (the single-map loader rejects
         * them) and a foreground piece's flips are read apart, into its {@code flipX} and {@code flipY}, which the stitcher copies.
         */
        int map(Entry e, int gid, String where) {
            if (gid == 0) return 0;
            int plain = gid;
            if (plain < 0 || (plain & ~TiledMapData.GID_MASK) != 0) throw fail(level, e.describe(), where + ": the gid " + Integer.toUnsignedLong(gid) + " carries flip bits, which a tile layer cannot hold");
            Map<Integer, Integer> memo = cache.computeIfAbsent(e.part, k -> new HashMap<>());
            Integer hit = memo.get(plain);
            if (hit == null) {
                TiledMapData.Tileset ts = null;
                for (int i = e.part.tilesets.size() - 1; i >= 0; i--) if (plain >= e.part.tilesets.get(i).firstGid) { ts = e.part.tilesets.get(i); break; }
                if (ts == null || plain - ts.firstGid >= Math.max(1, ts.span()))
                    throw fail(level, e.describe(), where + ": the gid " + plain + " belongs to no tileset of the map");
                hit = bySource.get(ts.source).firstGid + (plain - ts.firstGid);
                memo.put(plain, hit);
            }
            return hit;
        }
    }

    // ---- order ----

    /** A thing of a group with where it stands and what it asks for. */
    private record Placed<T>(Entry entry, T thing, String key, String after, String what) { }

    /**
     * The order of a group (#977, D286): the things come map by map in list order, each map's in file order; a thing with {@code order-after}
     * stands right behind the one it names (several behind one: in that natural order, and a chain behind a chain). The list decides, so a
     * new room's things land where the room is listed, and two swapped lines swap their rooms.
     */
    private static <T> List<T> arrange(String level, String group, List<Placed<T>> natural) {
        Map<String, Placed<T>> byKey = new HashMap<>();
        for (Placed<T> p : natural) if (p.key != null) byKey.put(p.key, p);
        Map<Placed<T>, List<Placed<T>>> behind = new java.util.IdentityHashMap<>();
        List<Placed<T>> roots = new ArrayList<>();
        for (Placed<T> p : natural) {
            if (p.after == null) { roots.add(p); continue; }
            Placed<T> anchor = byKey.get(p.after);
            if (anchor == null) throw fail(level, p.entry.describe(), p.what + ": " + ORDER_AFTER + " " + p.after + " names nothing in " + group);
            behind.computeIfAbsent(anchor, k -> new ArrayList<>()).add(p);
        }
        List<T> out = new ArrayList<>(natural.size());
        for (Placed<T> r : roots) emit(r, behind, out);
        if (out.size() != natural.size()) {
            for (Placed<T> p : natural) if (p.after != null && !out.contains(p.thing)) throw fail(level, p.entry.describe(), p.what + ": " + ORDER_AFTER + " " + p.after + " leads back to itself");
        }
        return out;
    }

    private static <T> void emit(Placed<T> p, Map<Placed<T>, List<Placed<T>>> behind, List<T> out) {
        out.add(p.thing);
        List<Placed<T>> next = behind.get(p);
        if (next != null) for (Placed<T> n : next) emit(n, behind, out);
    }

    // ---- objects ----

    private static void pasteObjects(String level, TiledMapData out, List<Entry> entries) {
        Map<String, List<Placed<TiledObject>>> groups = new HashMap<>();
        Map<Integer, String> ids = new HashMap<>();
        for (Entry e : entries) {
            for (Map.Entry<String, List<TiledObject>> g : e.part.objectGroups.entrySet()) {
                List<Placed<TiledObject>> into = groups.computeIfAbsent(g.getKey(), k -> new ArrayList<>());
                for (TiledObject o : g.getValue()) {
                    String what = "group " + g.getKey() + ", " + (o.type.isEmpty() ? "object" : o.type) + " '" + o.name + "' x=" + fmt(o.x);
                    String after = o.properties.remove(ORDER_AFTER);
                    if (after != null) {
                        after = after.trim();
                        if (ROOM.equals(o.type) || SIDE_ROOM.equals(o.type)) throw fail(level, e.describe(), what + ": a " + o.type + " takes its place from the list, not from " + ORDER_AFTER);
                    }
                    if (o.id > 0) {
                        String twin = ids.put(o.id, e.file + " (" + what + ")");
                        if (twin != null) throw fail(level, e.describe(), "the object id " + o.id + " is used twice: in " + twin + " and in " + e.file + " (" + what + ")");
                    }
                    o.x += e.offset;
                    if (o.polyline != null) for (int i = 0; i < o.polyline.length; i += XY) o.polyline[i] += e.offset;
                    into.add(new Placed<>(e, o, o.id > 0 ? Integer.toString(o.id) : null, after, what));
                }
            }
        }
        for (Map.Entry<String, List<Placed<TiledObject>>> g : groups.entrySet()) out.objectGroups.put(g.getKey(), arrange(level, g.getKey(), g.getValue()));
    }

    // ---- tiles ----

    private static void pastePlayGrid(String level, TiledMapData out, List<Entry> entries, Tilesets sets) {
        int tw = out.tileWidth;
        for (Entry e : entries) {
            int c0 = e.offset / tw;
            int[][] grid = e.part.backgroundGrid;
            for (int r = 0; r < grid.length; r++) {
                for (int c = 0; c < grid[r].length; c++) {
                    int gid = sets.map(e, grid[r][c], "the play layer, column " + c + ", row " + r);
                    if (gid == 0) continue;
                    int have = out.backgroundGrid[r][c0 + c];
                    if (have != 0 && have != gid)
                        throw fail(level, e.describe(), "the play layer, column " + c + " (level column " + (c0 + c) + "), row " + r + " is already filled by another map");
                    out.backgroundGrid[r][c0 + c] = gid;
                }
            }
        }
    }

    /** One map's part of a level scenery layer. */
    private record Piece(Entry entry, SceneryLayer layer, int column) { }

    /**
     * The scenery layers of the level: a distant layer (factor below 1) is the backdrop's, whole, at column 0; a factor 1 layer is matched by
     * name over the room maps, each map's window landing at offset / tile width.
     */
    private static void pasteScenery(String level, TiledMapData out, List<Entry> entries, Tilesets sets, List<String> order) {
        Map<String, List<Piece>> byName = new HashMap<>();
        List<String> names = new ArrayList<>();
        int tw = out.tileWidth;
        for (Entry e : entries) {
            for (SceneryLayer l : e.part.sceneryLayers) {
                if (!order.isEmpty() && !order.contains(l.name)) throw fail(level, e.describe(), "the scenery layer '" + l.name + "' is not in the list's layers line");
                int at = e.offset / tw;
                if (!byName.containsKey(l.name)) { byName.put(l.name, new ArrayList<>()); names.add(l.name); }
                List<Piece> pieces = byName.get(l.name);
                if (!pieces.isEmpty()) {
                    SceneryLayer first = pieces.get(0).layer;
                    String why = differs(first, l);
                    if (why != null) throw fail(level, e.describe(), "layer '" + l.name + "' disagrees with " + pieces.get(0).entry.describe() + ": " + why);
                }
                pieces.add(new Piece(e, l, at));
            }
        }
        List<String> sequence = new ArrayList<>(order);
        if (sequence.isEmpty()) sequence.addAll(names);
        for (String name : sequence) {
            List<Piece> pieces = byName.get(name);
            if (pieces == null) continue;
            SceneryLayer first = pieces.get(0).layer, layer = new SceneryLayer();
            layer.name = name;
            layer.rows = first.rows;
            layer.parallaxX = first.parallaxX;
            layer.parallaxY = first.parallaxY;
            layer.offsetX = first.offsetX;
            layer.offsetY = first.offsetY;
            layer.opacity = first.opacity;
            layer.driftX = first.driftX;
            layer.wrapX = first.wrapX;
            layer.properties.putAll(first.properties);
            for (Piece p : pieces) layer.columns = Math.max(layer.columns, p.column + p.layer.columns);
            layer.gids = new int[layer.columns * layer.rows];
            layer.cells = new TextureRegion[layer.gids.length];
            for (Piece p : pieces) {
                for (int r = 0; r < p.layer.rows; r++) {
                    for (int c = 0; c < p.layer.columns; c++) {
                        int gid = sets.map(p.entry, p.layer.gids[r * p.layer.columns + c], "layer '" + name + "', column " + c + ", row " + r);
                        if (gid == 0) continue;
                        int at = r * layer.columns + p.column + c;
                        if (layer.gids[at] != 0 && layer.gids[at] != gid)
                            throw fail(level, p.entry.describe(), "layer '" + name + "', column " + c + " (level column " + (p.column + c) + "), row " + r + " is already filled by another map");
                        layer.gids[at] = gid;
                    }
                }
            }
            for (int i = 0; i < layer.gids.length; i++) if (layer.gids[i] != 0) layer.cells[i] = out.region(layer.gids[i]);
            out.sceneryLayers.add(layer);
        }
    }

    private static String differs(SceneryLayer a, SceneryLayer b) {
        if (a.parallaxX != b.parallaxX || a.parallaxY != b.parallaxY) return "parallax " + b.parallaxX + "," + b.parallaxY + " against " + a.parallaxX + "," + a.parallaxY;
        if (a.offsetX != b.offsetX || a.offsetY != b.offsetY) return "offset " + fmt(b.offsetX) + "," + fmt(b.offsetY) + " against " + fmt(a.offsetX) + "," + fmt(a.offsetY);
        if (a.rows != b.rows) return a.rows + " rows against " + b.rows;
        if (a.opacity != b.opacity || a.driftX != b.driftX || a.wrapX != b.wrapX) return "opacity, drift or wrap differ";
        if (!a.properties.equals(b.properties)) return "properties " + b.properties + " against " + a.properties;
        return null;
    }

    // ---- foreground ----

    private static void pasteForeground(String level, TiledMapData out, List<Entry> entries, Tilesets sets) {
        List<Placed<ForegroundGroup>> all = new ArrayList<>();
        Map<String, Entry> seen = new HashMap<>();
        for (Entry e : entries) {
            for (ForegroundGroup g : e.part.foregroundGroups) {
                Entry twin = seen.put(g.name, e);
                if (twin != null) throw fail(level, e.describe(), "the foreground group " + g.name + " is also in " + twin.file);
                ForegroundGroup copy = new ForegroundGroup();
                copy.name = g.name;
                copy.roomX = g.roomX + e.offset;
                copy.factorX = g.factorX;
                copy.factorY = g.factorY;
                copy.count = g.count;
                copy.gids = new int[g.gids.length];
                copy.regions = new TextureRegion[g.regions.length];
                for (int i = 0; i < g.count; i++) {
                    copy.gids[i] = sets.map(e, g.gids[i], "foreground group " + g.name + ", piece " + i);
                    copy.regions[i] = out.region(copy.gids[i]);
                }
                copy.names = g.names.clone();
                copy.x = g.x.clone(); copy.y = g.y.clone(); copy.width = g.width.clone(); copy.height = g.height.clone();
                copy.flipX = g.flipX.clone(); copy.flipY = g.flipY.clone();
                all.add(new Placed<>(e, copy, g.name, g.orderAfter.isEmpty() ? null : g.orderAfter, "foreground group " + g.name));
            }
        }
        out.foregroundGroups.addAll(arrange(level, "the foreground groups", all));
    }
}
