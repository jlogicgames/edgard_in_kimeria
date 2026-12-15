package com.jlogicsoftware.kimeria.testsupport;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.IdentityHashMap;

/**
 * Test helper of #977 (D286), not the production split script (step C): cuts a shipped single-map level ({@code tiles/<level>.tmx}, from
 * the classpath) into the room-map layout under {@code root/tiles/<level>/}, to prove that {@code TiledMapData.load} stitches it back to
 * the same level. It follows the format of {@code docs/DEVELOPMENT.md}:
 * <ul>
 * <li>a map per {@code Room} and {@code SideRoom}, covering the tile columns its box touches (a straddled column is in both neighbours),
 * its offset the first column's x, the Room object in the map's own coordinates; a {@code gap} map per run of columns in no room;</li>
 * <li>an object goes to the room whose box holds its centre, else to the first gap map (one named {@code gap-outside} is made when
 * there is none); the list's order is the play order, and an object or foreground group the maps' order would put elsewhere carries
 * {@code order-after}, naming the one before it in the single map;</li>
 * <li>every layer with a parallax factor below 1 goes whole into the one {@code backdrop} map (offset 0); a factor 1 layer is cut into
 * windows, one column of the layer per level column; the gids are renumbered per map (the terrain tileset first, the others reversed) to
 * prove the loader does not rely on one numbering.</li>
 * </ul>
 */
public final class LevelSlicer {
    private static final String ORDER_AFTER = "order-after", GAP_OUTSIDE = "gap-outside", BACKDROP = "backdrop";
    private static final long FLAGS = 0xF0000000L, MASK = 0x0FFFFFFFL;

    private LevelSlicer() { }

    /** One output map. */
    private static final class Part {
        String name, kind; // kind: room, side, gap or backdrop
        int c0, c1;        // the level columns it covers
        Element room;      // the source Room or SideRoom object, or null
        final List<Element> objects = new ArrayList<>();      // source objects with a group, in source order
        final List<String> objectGroups = new ArrayList<>();
        final Map<String, int[]> windows = new LinkedHashMap<>(); // scenery layer -> first and last column of its window
        final List<Element> foreground = new ArrayList<>();
        int offset() { return c0 * 16; }
        int cols() { return c1 - c0 + 1; }
    }

    private record OrigSet(int first, String source, int span) { }

    public static void slice(String level, Path root) throws Exception {
        DocumentBuilder db = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        Document src;
        try (InputStream in = LevelSlicer.class.getResourceAsStream("/tiles/" + level + ".tmx")) { src = db.parse(in); }
        Element map = src.getDocumentElement();
        int width = intAttr(map, "width"), height = intAttr(map, "height"), tw = intAttr(map, "tilewidth"), th = intAttr(map, "tileheight");

        List<OrigSet> sets = new ArrayList<>();
        for (Element ts : children(map, "tileset")) sets.add(new OrigSet(intAttr(ts, "firstgid"), ts.getAttribute("source"), span(db, ts.getAttribute("source"))));

        List<Element> layers = children(map, "layer"), groups = children(map, "objectgroup");
        Element play = null;
        List<Element> scenery = new ArrayList<>();
        for (Element l : layers) {
            if (isScenery(l)) scenery.add(l);
            else if (play == null) play = l;
            else throw new IllegalStateException("two play layers: " + l.getAttribute("name"));
        }

        // The parts: one per room in the order of the Rooms group, then the gaps.
        List<Part> parts = new ArrayList<>();
        Element roomsGroup = null;
        for (Element g : groups) if ("Rooms".equals(g.getAttribute("name"))) roomsGroup = g;
        boolean[] covered = new boolean[width];
        for (Element o : children(roomsGroup, "object")) {
            String type = typeOf(o);
            if (!type.equals("Room") && !type.equals("SideRoom")) continue;
            Part p = new Part();
            p.name = o.getAttribute("name");
            p.kind = type.equals("Room") ? "room" : "side";
            p.room = o;
            double x = dbl(o, "x"), w = dbl(o, "width");
            p.c0 = (int) Math.floor(x / tw);
            p.c1 = (int) Math.ceil((x + w) / tw) - 1;
            for (int c = p.c0; c <= p.c1; c++) covered[c] = true;
            parts.add(p);
        }
        int rooms = parts.size();
        int gaps = 0;
        for (int c = 0; c < width; ) {
            if (covered[c]) { c++; continue; }
            int c1 = c;
            while (c1 + 1 < width && !covered[c1 + 1]) c1++;
            Part g = new Part();
            g.name = "gap-" + gaps++;
            g.kind = "gap";
            g.c0 = c;
            g.c1 = c1;
            parts.add(g);
            c = c1 + 1;
        }
        Part outside = null;
        for (Part p : parts) if (p.kind.equals("gap")) { outside = p; break; }
        if (outside == null) {
            outside = new Part();
            outside.name = GAP_OUTSIDE; outside.kind = "gap"; outside.c0 = 0; outside.c1 = 0;
            parts.add(outside);
        }
        List<Part> byColumn = new ArrayList<>(parts);
        byColumn.removeIf(p -> p.name.equals(GAP_OUTSIDE));
        byColumn.sort((a, b) -> Integer.compare(a.c0, b.c0));

        // Objects: the owner of each, then the order the list gives them, then what must say order-after.
        Map<Element, Part> ownerOf = new IdentityHashMap<>();
        Map<Element, Integer> posIn = new IdentityHashMap<>();
        Map<Element, String> orderAfter = new IdentityHashMap<>();
        for (Element g : groups) {
            String name = g.getAttribute("name");
            if (name.startsWith("foreground")) continue;
            double offX = dblOr(g, "offsetx", 0), offY = dblOr(g, "offsety", 0);
            Map<Part, Integer> counts = new IdentityHashMap<>();
            List<Element> sequence = new ArrayList<>();
            for (Element o : children(g, "object")) {
                double cx = dbl(o, "x") + offX + dblOr(o, "width", 0) / 2, cy = dbl(o, "y") + offY + dblOr(o, "height", 0) / 2;
                Part owner = outside;
                for (int i = 0; i < rooms; i++) {
                    Element r = parts.get(i).room;
                    double rx = dbl(r, "x"), ry = dbl(r, "y");
                    if (cx >= rx && cx < rx + dbl(r, "width") && cy >= ry && cy < ry + dbl(r, "height")) { owner = parts.get(i); break; }
                }
                owner.objects.add(o);
                owner.objectGroups.add(name);
                ownerOf.put(o, owner);
                posIn.put(o, counts.merge(owner, 1, Integer::sum));
                sequence.add(o);
            }
            anchors(sequence, parts, ownerOf, posIn, orderAfter, o -> o.getAttribute("id"), name);
        }

        // Foreground groups: to the room they are named for.
        Map<Element, Part> fgOwner = new IdentityHashMap<>();
        Map<Element, Integer> fgPos = new IdentityHashMap<>();
        Map<Part, Integer> fgCount = new IdentityHashMap<>();
        List<Element> fgSequence = new ArrayList<>();
        for (Element g : groups) {
            String name = g.getAttribute("name");
            if (!name.startsWith("foreground")) continue;
            String room = name.startsWith("foreground-near-") ? name.substring("foreground-near-".length()) : name.substring("foreground-".length());
            Part owner = null;
            for (int i = 0; i < rooms; i++) if (parts.get(i).name.equals(room)) owner = parts.get(i);
            if (owner == null) throw new IllegalStateException(level + ": the foreground group " + name + " has no room");
            owner.foreground.add(g);
            fgOwner.put(g, owner);
            fgPos.put(g, fgCount.merge(owner, 1, Integer::sum));
            fgSequence.add(g);
        }
        Map<Element, String> fgAfter = new IdentityHashMap<>();
        anchors(fgSequence, parts, fgOwner, fgPos, fgAfter, g -> g.getAttribute("name"), "the foreground groups");

        // The distant layers: whole, into the backdrop map.
        Part backdrop = new Part();
        backdrop.name = BACKDROP;
        backdrop.kind = BACKDROP;
        backdrop.c0 = 0;
        backdrop.c1 = width - 1;
        for (Element l : scenery) if (distant(l)) backdrop.windows.put(l.getAttribute("name"), new int[] {0, intAttr(l, "width") - 1});

        // Scenery windows of the factor 1 layers: one layer column per level column.
        for (Element l : scenery) {
            if (distant(l)) continue;
            int lw = intAttr(l, "width");
            for (int j = 0; j < lw; j++) {
                int column = Math.min(width - 1, j);
                Part owner = null;
                for (Part cand : byColumn) if (cand.c0 <= column && column <= cand.c1) { owner = cand; break; }
                if (owner == null) throw new IllegalStateException(level + ": layer column " + j + " belongs to no map");
                int[] w = owner.windows.get(l.getAttribute("name"));
                if (w == null) owner.windows.put(l.getAttribute("name"), new int[] {j, j});
                else if (w[1] == j - 1) w[1] = j;
                else throw new IllegalStateException(level + ": the window of " + l.getAttribute("name") + " in " + owner.name + " is not contiguous");
            }
        }

        // Write.
        Path dir = root.resolve("tiles").resolve(level);
        Files.createDirectories(dir);
        StringBuilder list = new StringBuilder("# " + level + ", cut from the single map by the test helper LevelSlicer (#977)\n");
        Element props = firstChild(map, "properties");
        if (props != null) for (Element p : children(props, "property")) list.append("property ").append(p.getAttribute("name")).append(' ').append(p.getAttribute("value")).append('\n');
        StringBuilder names = new StringBuilder("layers");
        for (Element l : scenery) names.append(' ').append(l.getAttribute("name"));
        list.append(names).append('\n');
        List<Part> order = new ArrayList<>(parts.subList(0, rooms));
        order.addAll(parts.subList(rooms, parts.size()));
        order.add(0, backdrop);
        for (Part p : order) {
            writeMap(db, dir.resolve(p.name + ".tmx"), p, map, sets, play, scenery, height, tw, th, orderAfter, fgAfter, groups);
            list.append(p.kind.equals(BACKDROP) ? String.format("%-8s %s.tmx%n", p.kind, p.name) : String.format("%-8s %s.tmx %d%n", p.kind, p.name, p.offset()));
        }
        Files.writeString(dir.resolve("rooms.list"), list.toString(), StandardCharsets.UTF_8);
    }

    private static void writeMap(DocumentBuilder db, Path file, Part p, Element map, List<OrigSet> sets, Element play, List<Element> scenery, int height, int tw, int th,
                                 Map<Element, String> orderAfter, Map<Element, String> fgAfter, List<Element> groups) throws Exception {
        Document out = db.newDocument();
        Element root = out.createElement("map");
        out.appendChild(root);
        root.setAttribute("version", "1.10");
        root.setAttribute("orientation", "orthogonal");
        root.setAttribute("width", Integer.toString(p.cols()));
        root.setAttribute("height", Integer.toString(height));
        root.setAttribute("tilewidth", Integer.toString(tw));
        root.setAttribute("tileheight", Integer.toString(th));
        int offset = p.offset();

        // Which tilesets this map uses, to renumber them.
        TreeSet<Integer> used = new TreeSet<>();
        String[] playCells = cells(play);
        int playWidth = intAttr(play, "width");
        long[] playSlice = new long[p.cols() * height];
        for (int r = 0; r < height; r++) for (int c = 0; c < p.cols(); c++) playSlice[r * p.cols() + c] = (p.kind.equals("gap") && p.name.equals(GAP_OUTSIDE)) || p.kind.equals(BACKDROP) ? 0 : Long.parseLong(playCells[r * playWidth + p.c0 + c].trim());
        Map<String, long[]> windowCells = new LinkedHashMap<>();
        for (Element l : scenery) {
            int[] w = p.windows.get(l.getAttribute("name"));
            if (w == null) continue;
            int lw = intAttr(l, "width"), rows = intAttr(l, "height"), n = w[1] - w[0] + 1;
            String[] all = cells(l);
            long[] cut = new long[n * rows];
            for (int r = 0; r < rows; r++) for (int c = 0; c < n; c++) cut[r * n + c] = Long.parseLong(all[r * lw + w[0] + c].trim());
            windowCells.put(l.getAttribute("name"), cut);
        }
        for (long g : playSlice) markUsed(used, sets, g);
        for (long[] cut : windowCells.values()) for (long g : cut) markUsed(used, sets, g);
        for (Element g : p.foreground) for (Element o : children(g, "object")) if (o.hasAttribute("gid")) markUsed(used, sets, Long.parseLong(o.getAttribute("gid")));
        for (int i = 0; i < p.objects.size(); i++) if (p.objects.get(i).hasAttribute("gid")) markUsed(used, sets, Long.parseLong(p.objects.get(i).getAttribute("gid")));
        // New numbering: the terrain tileset (the first) first, then the rest reversed.
        List<Integer> newOrder = new ArrayList<>();
        newOrder.add(0);
        List<Integer> rest = new ArrayList<>();
        for (int i = 1; i < sets.size(); i++) if (used.contains(i)) rest.add(i);
        java.util.Collections.reverse(rest);
        newOrder.addAll(rest);
        int[] newFirst = new int[sets.size()];
        int next = 1;
        for (int index : newOrder) {
            newFirst[index] = next;
            next += sets.get(index).span();
            Element ts = out.createElement("tileset");
            ts.setAttribute("firstgid", Integer.toString(newFirst[index]));
            ts.setAttribute("source", "../" + sets.get(index).source());
            root.appendChild(ts);
        }

        int layerId = 1;
        for (Element l : scenery) {
            long[] cut = windowCells.get(l.getAttribute("name"));
            if (cut == null) continue;
            int[] w = p.windows.get(l.getAttribute("name"));
            Element e = out.createElement("layer");
            copyAttributes(l, e, "id", "width");
            e.setAttribute("id", Integer.toString(layerId++));
            e.setAttribute("width", Integer.toString(w[1] - w[0] + 1));
            Element lp = out.createElement("properties");
            Element old = firstChild(l, "properties");
            if (old != null) for (Element q : children(old, "property")) lp.appendChild(out.importNode(q, true));
            if (lp.hasChildNodes()) e.appendChild(lp);
            e.appendChild(data(out, renumber(cut, sets, newFirst), w[1] - w[0] + 1));
            root.appendChild(e);
        }
        Element playEl = out.createElement("layer");
        copyAttributes(play, playEl, "id", "width");
        playEl.setAttribute("id", Integer.toString(layerId));
        playEl.setAttribute("width", Integer.toString(p.cols()));
        playEl.appendChild(data(out, renumber(playSlice, sets, newFirst), p.cols()));
        root.appendChild(playEl);

        // Object groups: every group of the level appears in every map that has an object of it.
        for (Element g : groups) {
            String name = g.getAttribute("name");
            if (name.startsWith("foreground")) continue;
            Element ge = out.createElement("objectgroup");
            copyAttributes(g, ge, "id");
            for (int i = 0; i < p.objects.size(); i++) {
                if (!p.objectGroups.get(i).equals(name)) continue;
                Element o = (Element) out.importNode(p.objects.get(i), true);
                o.setAttribute("x", num(dbl(o, "x") - offset));
                if (orderAfter.containsKey(p.objects.get(i))) addProperty(out, o, ORDER_AFTER, orderAfter.get(p.objects.get(i)));
                if (o.hasAttribute("gid")) o.setAttribute("gid", Long.toString(renumber(new long[] {Long.parseLong(o.getAttribute("gid"))}, sets, newFirst)[0]));
                ge.appendChild(o);
            }
            if (ge.hasChildNodes() || groupIsEmptyEverywhere(g)) root.appendChild(ge);
        }
        for (Element g : p.foreground) {
            Element ge = out.createElement("objectgroup");
            copyAttributes(g, ge, "id");
            Element gp = out.createElement("properties");
            Element old = firstChild(g, "properties");
            for (Element q : children(old, "property")) {
                Element c = (Element) out.importNode(q, true);
                if (c.getAttribute("name").equals("roomx")) c.setAttribute("value", num(Double.parseDouble(c.getAttribute("value")) - offset));
                gp.appendChild(c);
            }
            if (fgAfter.containsKey(g)) {
                Element q = out.createElement("property");
                q.setAttribute("name", ORDER_AFTER);
                q.setAttribute("value", fgAfter.get(g));
                gp.appendChild(q);
            }
            ge.appendChild(gp);
            for (Element o : children(g, "object")) {
                Element c = (Element) out.importNode(o, true);
                if (c.hasAttribute("gid")) c.setAttribute("gid", Long.toString(renumber(new long[] {Long.parseLong(c.getAttribute("gid"))}, sets, newFirst)[0]));
                ge.appendChild(c);
            }
            root.appendChild(ge);
        }
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.INDENT, "no");
        StringWriter w = new StringWriter();
        t.transform(new DOMSource(out), new StreamResult(w));
        Files.writeString(file, w.toString(), StandardCharsets.UTF_8);
    }

    /** A layer that moves slower than the camera in x or y: the distant background. */
    private static boolean distant(Element layer) {
        return (layer.hasAttribute("parallaxx") && Double.parseDouble(layer.getAttribute("parallaxx")) < 1)
            || (layer.hasAttribute("parallaxy") && Double.parseDouble(layer.getAttribute("parallaxy")) < 1);
    }

    /**
     * What the single map's order needs from the list's order: walking the things in their single-map order, one whose place in the list
     * (its map's position, then its place in the map) does not come after the last one that stays gets {@code order-after} its predecessor.
     */
    private static void anchors(List<Element> sequence, List<Part> parts, Map<Element, Part> owner, Map<Element, Integer> pos, Map<Element, String> out,
                                java.util.function.Function<Element, String> key, String group) {
        long last = -1;
        Element prev = null;
        for (Element o : sequence) {
            long natural = (long) parts.indexOf(owner.get(o)) * 1_000_000L + pos.get(o);
            if (natural > last) last = natural;
            else if (prev != null) out.put(o, key.apply(prev));
            else throw new IllegalStateException(group + ": the first thing is out of order");
            if (out.containsKey(o) && "Room".equals(typeOf(o)) || out.containsKey(o) && "SideRoom".equals(typeOf(o)))
                throw new IllegalStateException(group + ": the room " + o.getAttribute("name") + " would need order-after");
            prev = o;
        }
    }

    /** A group that holds no object in any room still has to exist in the level (an empty Hints group is in the baseline). */
    private static boolean groupIsEmptyEverywhere(Element g) { return children(g, "object").isEmpty(); }

    private static void markUsed(TreeSet<Integer> used, List<OrigSet> sets, long gid) {
        long plain = gid & MASK;
        if (plain == 0) return;
        used.add(setOf(sets, plain));
    }

    private static int setOf(List<OrigSet> sets, long plain) {
        for (int i = sets.size() - 1; i >= 0; i--) if (plain >= sets.get(i).first()) return i;
        throw new IllegalStateException("gid " + plain + " belongs to no tileset");
    }

    private static long[] renumber(long[] gids, List<OrigSet> sets, int[] newFirst) {
        long[] out = new long[gids.length];
        for (int i = 0; i < gids.length; i++) {
            long plain = gids[i] & MASK;
            if (plain == 0) { out[i] = gids[i]; continue; }
            int s = setOf(sets, plain);
            out[i] = (gids[i] & FLAGS) | (newFirst[s] + (plain - sets.get(s).first()));
        }
        return out;
    }

    private static Element data(Document out, long[] cells, int columns) {
        Element d = out.createElement("data");
        d.setAttribute("encoding", "csv");
        StringBuilder s = new StringBuilder("\n");
        for (int i = 0; i < cells.length; i++) {
            s.append(cells[i]);
            if (i + 1 < cells.length) s.append(',');
            if ((i + 1) % columns == 0) s.append('\n');
        }
        d.setTextContent(s.toString());
        return d;
    }

    private static void addProperty(Document out, Element object, String name, String value) {
        Element props = firstChild(object, "properties");
        if (props == null) {
            props = out.createElement("properties");
            Node first = object.getFirstChild();
            if (first == null) object.appendChild(props); else object.insertBefore(props, first);
        }
        Element q = out.createElement("property");
        q.setAttribute("name", name);
        q.setAttribute("value", value);
        props.appendChild(q);
    }

    private static void copyAttributes(Element from, Element to, String... skip) {
        java.util.Set<String> skipped = new java.util.HashSet<>(java.util.Arrays.asList(skip));
        for (int i = 0; i < from.getAttributes().getLength(); i++) {
            Node a = from.getAttributes().item(i);
            if (!skipped.contains(a.getNodeName())) to.setAttribute(a.getNodeName(), a.getNodeValue());
        }
    }

    private static String[] cells(Element layer) {
        Element data = firstChild(layer, "data");
        return data.getTextContent().trim().split("\\s*,\\s*");
    }

    private static boolean isScenery(Element layer) {
        if (layer.hasAttribute("parallaxx") || layer.hasAttribute("parallaxy")) return true;
        Element props = firstChild(layer, "properties");
        if (props != null) for (Element q : children(props, "property")) if (q.getAttribute("name").equals("scenery") && q.getAttribute("value").equals("true")) return true;
        return false;
    }

    private static int span(DocumentBuilder db, String source) throws Exception {
        try (InputStream in = LevelSlicer.class.getResourceAsStream("/tiles/" + source)) {
            Element ts = db.parse(in).getDocumentElement();
            int span = intAttr(ts, "tilecount");
            for (Element tile : children(ts, "tile")) span = Math.max(span, intAttr(tile, "id") + 1);
            return span;
        }
    }

    private static String typeOf(Element o) { return o.hasAttribute("type") ? o.getAttribute("type") : o.getAttribute("class"); }

    private static int intAttr(Element e, String name) { return Integer.parseInt(e.getAttribute(name)); }

    private static double dbl(Element e, String name) { return Double.parseDouble(e.getAttribute(name)); }

    private static double dblOr(Element e, String name, double fallback) { return e.hasAttribute(name) ? dbl(e, name) : fallback; }

    private static String num(double v) { return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v); }

    private static Element firstChild(Element e, String tag) {
        List<Element> c = children(e, tag);
        return c.isEmpty() ? null : c.get(0);
    }

    private static List<Element> children(Element e, String tag) {
        List<Element> out = new ArrayList<>();
        if (e == null) return out;
        NodeList nodes = e.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) if (nodes.item(i) instanceof Element c && c.getTagName().equals(tag)) out.add(c);
        return out;
    }
}
