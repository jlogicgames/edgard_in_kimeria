package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps.Jump;
import com.jlogicsoftware.kimeria.world.RoomLayout;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The two room rules of the seventh playtest (D270): D271 (#971), every room asks for jumps, and D272 (#972), no two rooms in a row share a shape.
 * Both read {@code docs/ROOM_CARDS.md} like {@link RoomCardsTest}. The jump count of a card is pinned by the route test it names
 * ({@link RouteJumps}); the shape is checked against the map where the map can show it. Rooms that were below a rule when it landed stand in
 * {@link #JUMP_RATCHET} and {@link #SHAPE_RATCHET}, which only shrink until the level reworks (#973, #974, #975) land.
 */
class RoomRulesTest {
    // ---- D271: jumps ----

    /** Required jumps and the chain (jumps in a row beside a threat) per level, on the mastered route of every ordinary room (D271). */
    static final Map<String, int[]> JUMP_MINIMUM = Map.of("forest-1", new int[]{3, 0}, "forest-2", new int[]{4, 2}, "forest-3", new int[]{5, 3}, "forest-4", new int[]{6, 3});
    /** Roles outside the rule: nothing is at stake in a lesson, a boss room is the fight, a reward or rest room is calm. */
    static final Set<String> JUMP_EXEMPT_ROLES = Set.of("lesson", "boss", "rest", "reward");
    /**
     * The ordinary rooms that were below D271 when it landed. Rows leave as #973 (forest-1), #974 (forest-2) and #975 (forest-3) rework them; a row
     * may never be added, and a row whose room passes must be removed ({@link #theJumpRatchetOnlyShrinks}).
     */
    static final Set<String> JUMP_RATCHET = Set.of(
        "forest-1-mob", "forest-1-deadfall", "forest-1-escalators", "forest-1-traps", "forest-1-spider", "forest-1-bramble", "forest-1-climb",
        "forest-1-route", "forest-1-guard", "forest-1-hive",
        "forest-entry", "forest-walls", "forest-fissure", "forest-scree", "forest-roost", "forest-ditch", "forest-hollow", "forest-weir", "forest-canopy",
        "forest-sieve", "forest-burrow", "forest-gate", "forest-swing", "forest-verge",
        "forest-nest", "forest-glade", "forest-perch", "forest-burr", "forest-ridge", "forest-quill", "forest-tumble", "forest-copse", "forest-ruts",
        "forest-cones", "forest-teeth", "forest-fork", "forest-chimes", "forest-wolfrun", "forest-thicket", "forest-brow");
    private static final int JUMP_RATCHET_AT_D271 = 40;

    private static final Pattern JUMPS = Pattern.compile("^(\\d+) \\(`(\\w+)`\\)$");
    private static final Pattern CHAIN = Pattern.compile("^(\\d+) beside ([\\w-]+) \\(`(\\w+)`\\)$");

    /** Whether {@code source} asserts {@code n} as the expected value of a call whose line names {@code word} (jumps or chain). */
    static boolean assertsCount(String source, int n, String word) {
        if (source == null) return false;
        return Pattern.compile("assertEquals\\(\\s*" + n + "\\s*,[^;]*(?i:" + word + ")").matcher(source).find();
    }

    /** Whether a card is under the jump rule: an ordinary room of a level with minimums, not a side room. */
    static boolean underJumpRule(Map<String, String> card) {
        return JUMP_MINIMUM.containsKey(level(card)) && !JUMP_EXEMPT_ROLES.contains(card.getOrDefault("Role", "")) && card.getOrDefault("Side of", "").isBlank();
    }

    /** The card-side faults of the jump rule for one room, ignoring the ratchet. */
    static List<String> jumpFaults(Map<String, String> card, java.util.function.Function<String, String> sourceOf) {
        List<String> faults = new ArrayList<>();
        int[] minimum = JUMP_MINIMUM.get(level(card));
        String jumps = card.get("Jumps");
        Matcher m = JUMPS.matcher(jumps == null ? "" : jumps.trim());
        if (!m.matches()) faults.add("field 'Jumps' must read 'N (`TestClass`)': the required jumps of the mastered route, counted by the route test (D271)");
        else {
            int n = Integer.parseInt(m.group(1));
            if (n < minimum[0]) faults.add(n + " required jumps, " + level(card) + " asks for at least " + minimum[0] + " (D271)");
            if (!assertsCount(sourceOf.apply(m.group(2)), n, "jumps"))
                faults.add("'Jumps' " + n + " is not asserted as assertEquals(" + n + ", ... jumps ...) in " + m.group(2) + " (D271)");
        }
        String chain = card.get("Jump chain");
        if (minimum[1] > 0) {
            Matcher c = CHAIN.matcher(chain == null ? "" : chain.trim());
            if (!c.matches()) faults.add("field 'Jump chain' must read 'N beside <element id> (`TestClass`)' (D271)");
            else {
                int n = Integer.parseInt(c.group(1));
                if (n < minimum[1]) faults.add("a jump chain of " + n + ", " + level(card) + " asks for at least " + minimum[1] + " (D271)");
                if (!card.getOrDefault("Beats", "").matches(".*\\b" + Pattern.quote(c.group(2)) + "@.*"))
                    faults.add("the chain's threat '" + c.group(2) + "' is not one of the card's Beats (D271)");
                if (!assertsCount(sourceOf.apply(c.group(3)), n, "chain"))
                    faults.add("'Jump chain' " + n + " is not asserted as assertEquals(" + n + ", ... chain ...) in " + c.group(3) + " (D271)");
            }
        }
        return faults;
    }

    static List<String> jumpProblems(Map<String, Map<String, String>> cards, java.util.function.Function<String, String> sourceOf, Set<String> ratchet) {
        List<String> problems = new ArrayList<>();
        for (var e : cards.entrySet()) {
            if (!underJumpRule(e.getValue())) {
                if (ratchet.contains(e.getKey())) problems.add(e.getKey() + ": in the jump ratchet but not under the rule (D271)");
                continue;
            }
            List<String> faults = jumpFaults(e.getValue(), sourceOf);
            boolean ratcheted = ratchet.contains(e.getKey());
            if (ratcheted && faults.isEmpty()) problems.add(e.getKey() + ": passes the jump rule, remove it from JUMP_RATCHET (D271)");
            if (!ratcheted) for (String f : faults) problems.add(e.getKey() + ": " + f);
        }
        for (String room : ratchet) if (!cards.containsKey(room)) problems.add("JUMP_RATCHET names '" + room + "', which has no card");
        return problems;
    }

    // ---- D272: shape ----

    /** The fixed list, each with the one-line test of what in the map makes a room that shape (docs/ROOMS.md, "A room's shape"). */
    static final Set<String> SHAPES = Set.of("flat", "ledges", "rise", "descent", "pits", "shelves", "bumps", "climb", "shaft", "tunnel", "arena", "cave");
    /** Shapes the card may name for the boss room and for a side room only. */
    static final Set<String> SPECIAL_SHAPES = Set.of("arena", "cave");
    /** No shape more often than this in a level. */
    static final int SHAPE_LIMIT = 2;
    /** Levels where the rule applies (the tutorial is not judged). */
    static final Set<String> SHAPE_LEVELS = Set.of("forest-1", "forest-2", "forest-3", "forest-4");
    /** Levels whose rooms were not yet reworked to the rule; rows leave as #973, #974 and #975 land and may never be added. */
    static final Set<String> SHAPE_RATCHET = Set.of("forest-1", "forest-2", "forest-3");
    private static final int SHAPE_RATCHET_AT_D272 = 3;

    static String level(Map<String, String> card) {
        String level = card.getOrDefault("Level", "");
        int comma = level.indexOf(',');
        return (comma < 0 ? level : level.substring(0, comma)).trim();
    }

    /** The shape of a card, the first word of its {@code Shape} field. */
    static String shape(Map<String, String> card) {
        String value = card.getOrDefault("Shape", "").trim();
        int space = value.indexOf(' ');
        return (space < 0 ? value : value.substring(0, space)).replace(",", "");
    }

    /** Field-level faults: every card names a shape from the list; the special ones only where they belong. */
    static List<String> shapeFieldProblems(Map<String, Map<String, String>> cards) {
        List<String> problems = new ArrayList<>();
        for (var e : cards.entrySet()) {
            Map<String, String> card = e.getValue();
            String shape = shape(card);
            boolean side = !card.getOrDefault("Side of", "").isBlank(), boss = "boss".equals(card.get("Role"));
            if (!SHAPES.contains(shape)) { problems.add(e.getKey() + ": 'Shape' must start with one of " + new TreeSet<>(SHAPES) + ", D272"); continue; }
            if (side != "cave".equals(shape)) problems.add(e.getKey() + ": shape 'cave' belongs to side rooms and only to them, D272");
            if (boss != "arena".equals(shape)) problems.add(e.getKey() + ": shape 'arena' belongs to the boss room and only to it, D272");
        }
        return problems;
    }

    /** The sequence faults of one level in play order: two in a row alike, a shape used more than {@link #SHAPE_LIMIT} times. */
    static List<String> shapeSequenceFaults(String level, List<String> roomsInOrder, Map<String, Map<String, String>> cards) {
        List<String> faults = new ArrayList<>();
        Map<String, Integer> used = new HashMap<>();
        String previous = null, previousRoom = null;
        for (String room : roomsInOrder) {
            Map<String, String> card = cards.get(room);
            if (card == null || !card.getOrDefault("Side of", "").isBlank()) continue;
            String shape = shape(card);
            if (SPECIAL_SHAPES.contains(shape)) { previous = null; continue; }
            if (shape.equals(previous)) faults.add(level + ": " + previousRoom + " and " + room + " are both '" + shape + "', in a row (D272)");
            if (used.merge(shape, 1, Integer::sum) == SHAPE_LIMIT + 1) faults.add(level + ": shape '" + shape + "' is used more than " + SHAPE_LIMIT + " times (D272)");
            previous = shape; previousRoom = room;
        }
        return faults;
    }

    /** The rooms of each level in play order, from the shipped maps, by level name. */
    static Map<String, List<String>> roomsByLevel(Map<String, Map<String, String>> cards) {
        Map<String, List<String>> byLevel = new LinkedHashMap<>();
        for (RoomCardsTest.Room room : RoomCardsTest.shippedRooms()) {
            Map<String, String> card = cards.get(room.name());
            if (card != null) byLevel.computeIfAbsent(level(card), k -> new ArrayList<>()).add(room.name());
        }
        return byLevel;
    }

    static List<String> shapeProblems(Map<String, Map<String, String>> cards, Map<String, List<String>> byLevel, Set<String> ratchet) {
        List<String> problems = new ArrayList<>(shapeFieldProblems(cards));
        for (var e : byLevel.entrySet()) {
            if (!SHAPE_LEVELS.contains(e.getKey())) continue;
            List<String> faults = shapeSequenceFaults(e.getKey(), e.getValue(), cards);
            boolean ratcheted = ratchet.contains(e.getKey());
            if (ratcheted && faults.isEmpty()) problems.add(e.getKey() + ": its shapes pass the rule, remove it from SHAPE_RATCHET (D272)");
            if (!ratcheted) problems.addAll(faults);
        }
        return problems;
    }

    // ---- the ground of a room, for the shapes the map can show ----

    /** The ground of a room: the top of the solid stack joined to the map's bottom per 16 px column, NaN where there is none (a pit). */
    record Ground(int steps, int pits, float biggestStep, float net) {}

    static Ground ground(List<TiledObject> collisions, Rectangle room, float mapBottom) {
        int steps = 0, pits = 0;
        float biggest = 0, previous = Float.NaN, first = Float.NaN, last = Float.NaN;
        boolean inPit = false;
        for (float x = room.x + 24; x < room.x + room.width - 24; x += 16) {
            float top = columnTop(collisions, x + 8, mapBottom);
            if (Float.isNaN(top)) { if (!inPit) pits++; inPit = true; continue; }
            inPit = false;
            if (Float.isNaN(first)) first = top;
            if (!Float.isNaN(previous) && top != previous) { steps++; biggest = Math.max(biggest, Math.abs(top - previous)); }
            previous = top; last = top;
        }
        return new Ground(steps, pits, biggest, Float.isNaN(first) ? 0 : first - last);
    }

    private static float columnTop(List<TiledObject> collisions, float x, float mapBottom) {
        List<float[]> spans = new ArrayList<>();
        for (TiledObject o : collisions)
            if (!"Platform".equals(o.type) && !"Wall".equals(o.type) && x >= o.x && x < o.x + o.width) spans.add(new float[]{o.y, o.y + o.height});
        spans.sort((a, b) -> Float.compare(b[1], a[1]));
        float top = Float.NaN;
        for (float[] s : spans) {
            if (Float.isNaN(top)) { if (s[1] >= mapBottom - 16) top = s[0]; }
            else if (s[1] >= top - 0.5f && s[0] < top) top = s[0];
        }
        return top;
    }

    /** What the map says against a card's shape, or null: only the shapes a ground profile can show are checked. */
    static String mapFault(String shape, Ground g, int oneWayPlatforms) {
        return switch (shape) {
            case "flat" -> g.pits > 0 || g.biggestStep > 16 ? "'flat' needs ground with no pit and no step over 16 px (it has " + g.pits + " pits and a step of " + (int) g.biggestStep + " px)" : null;
            case "ledges" -> g.pits > 0 || g.steps < 1 || g.biggestStep <= 16 || Math.abs(g.net) >= 48 ? "'ledges' needs no pit, a step over 16 px and ground that ends within 48 px of where it starts (steps " + g.steps + ", biggest " + (int) g.biggestStep + " px, net " + (int) g.net + " px)" : null;
            case "pits" -> g.pits < 1 ? "'pits' needs at least one pit in the ground" : null;
            case "bumps" -> g.steps < 6 ? "'bumps' needs at least 6 steps in the ground (it has " + g.steps + ")" : null;
            case "rise" -> g.net < 48 ? "'rise' needs ground that ends at least 48 px higher than it starts (net " + (int) g.net + " px)" : null;
            case "descent" -> g.net > -48 ? "'descent' needs ground that ends at least 48 px lower than it starts (net " + (int) g.net + " px)" : null;
            case "shelves" -> oneWayPlatforms < 2 ? "'shelves' needs at least two one-way platforms" : null;
            default -> null;
        };
    }

    // ---- the shipped rooms ----

    private static Map<String, Map<String, String>> shippedCards() throws IOException {
        return RoomCardsTest.cards(Files.readString(RoomCardsTest.root().resolve("docs/ROOM_CARDS.md")));
    }

    private static java.util.function.Function<String, String> shippedSources() throws IOException {
        Map<String, Path> tests = new HashMap<>();
        try (var files = Files.walk(RoomCardsTest.root().resolve("core/src/test/java"))) {
            files.filter(f -> f.toString().endsWith(".java")).forEach(f -> tests.put(f.getFileName().toString().replace(".java", ""), f));
        }
        return name -> {
            try { return tests.containsKey(name) ? Files.readString(tests.get(name)) : null; } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        };
    }

    @Test void everyOrdinaryRoomAsksForItsJumps() throws IOException {
        List<String> problems = jumpProblems(shippedCards(), shippedSources(), JUMP_RATCHET);
        assertTrue(problems.isEmpty(), "docs/ROOM_CARDS.md breaks the jump rule (D271):\n  " + String.join("\n  ", problems));
    }

    @Test void theJumpRatchetOnlyShrinks() {
        assertTrue(JUMP_RATCHET.size() <= JUMP_RATCHET_AT_D271, "JUMP_RATCHET only shrinks: a room reworked by #973, #974 or #975 leaves it, none joins (D271)");
    }

    @Test void everyCardNamesAShapeAndNoLevelRepeatsOne() throws IOException {
        Map<String, Map<String, String>> cards = shippedCards();
        List<String> problems = shapeProblems(cards, roomsByLevel(cards), SHAPE_RATCHET);
        assertTrue(problems.isEmpty(), "docs/ROOM_CARDS.md breaks the shape rule (D272):\n  " + String.join("\n  ", problems));
    }

    @Test void theShapeRatchetOnlyShrinks() {
        assertTrue(SHAPE_RATCHET.size() <= SHAPE_RATCHET_AT_D272, "SHAPE_RATCHET only shrinks: a level reworked by #973, #974 or #975 leaves it, none joins (D272)");
    }

    /** Where the map can show a shape, it does (D272): the card and the ground agree. */
    @Test void theShapesTheMapCanShowAreTrue() throws IOException {
        Map<String, Map<String, String>> cards = shippedCards();
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        List<String> problems = new ArrayList<>();
        try {
            for (String levelName : KimeriaGame.levelNames()) {
                TiledMapData map = TiledMapData.load("tiles/" + levelName + ".tmx", assets);
                RoomLayout layout = new RoomLayout(map);
                boolean unmarked = map.layer("Rooms").isEmpty();
                float bottom = 0;
                for (TiledObject o : map.layer("Collisions")) bottom = Math.max(bottom, o.y + o.height);
                for (RoomLayout.Room room : layout.rooms) {
                    String name = unmarked ? levelName : room.id();
                    Map<String, String> card = cards.get(name);
                    if (card == null) continue;
                    List<TiledObject> inside = new ArrayList<>();
                    int oneWay = 0;
                    for (TiledObject o : map.layer("Collisions"))
                        if (room.bounds().overlaps(new Rectangle(o.x, o.y, o.width, o.height))) {
                            inside.add(o);
                            if ("Platform".equals(o.type) && room.bounds().contains(o.x + 1, o.y + 1)) oneWay++;
                        }
                    String fault = mapFault(shape(card), ground(inside, room.bounds(), bottom), oneWay);
                    if (fault != null) problems.add(name + ": " + fault + ", D272");
                }
            }
        } finally { Gdx.files = previous; }
        assertTrue(problems.isEmpty(), "a card's shape is not what the map shows:\n  " + String.join("\n  ", problems));
    }

    // ---- each rule fails when it should ----

    private static Map<String, String> card(String level, String role, String extra) {
        return RoomCardsTest.cards("### r\n\n| Field | Value |\n| --- | --- |\n| Level | " + level + ", room 1 |\n| Role | " + role + " |\n" + extra).get("r");
    }

    private static final String SOURCE = "assertEquals(4, tracker.requiredJumps(), \"jumps\"); assertEquals(2, tracker.longestChain(), \"the chain\");";

    @Test void aRoomBelowItsLevelsJumpsFails() {
        Map<String, String> ok = card("forest-2", "variation", "| Jumps | 4 (`T`) |\n| Jump chain | 2 beside swarm (`T`) |\n| Beats | swarm@100 |\n");
        assertEquals(List.of(), jumpFaults(ok, n -> SOURCE));
        Map<String, String> few = card("forest-3", "variation", "| Jumps | 4 (`T`) |\n| Jump chain | 2 beside swarm (`T`) |\n| Beats | swarm@100 |\n");
        List<String> faults = jumpFaults(few, n -> SOURCE);
        assertEquals(2, faults.size(), faults.toString());
        assertTrue(faults.get(0).contains("at least 5"));
        assertTrue(faults.get(1).contains("at least 3"));
    }

    @Test void theJumpCountMustBePinnedByTheNamedTest() {
        Map<String, String> c = card("forest-1", "variation", "| Jumps | 3 (`T`) |\n");
        assertFalse(jumpFaults(c, n -> SOURCE).isEmpty(), "the source asserts 4, not 3");
        assertFalse(jumpFaults(c, n -> null).isEmpty(), "no such test");
        assertEquals(List.of(), jumpFaults(c, n -> "assertEquals(3, jumps.required(), \"jumps\");"));
    }

    @Test void aMissingJumpsFieldFailsOutsideTheRatchetAndAPassingRoomLeavesIt() {
        Map<String, Map<String, String>> cards = new LinkedHashMap<>();
        cards.put("r", card("forest-1", "variation", ""));
        assertEquals(1, jumpProblems(cards, n -> SOURCE, Set.of()).size());
        assertEquals(0, jumpProblems(cards, n -> SOURCE, Set.of("r")).size(), "a ratcheted room is excused");
        cards.put("r", card("forest-1", "variation", "| Jumps | 4 (`T`) |\n"));
        assertEquals(1, jumpProblems(cards, n -> SOURCE, Set.of("r")).size(), "a ratcheted room that passes must leave the ratchet");
    }

    @Test void lessonsBossesSideRoomsAndTheTutorialAreOutsideTheJumpRule() {
        assertFalse(underJumpRule(card("forest-1", "lesson", "")));
        assertFalse(underJumpRule(card("forest-3", "boss", "")));
        assertFalse(underJumpRule(card("forest-1", "variation", "| Side of | forest-1-guard |\n")));
        assertFalse(underJumpRule(card("forest-0", "variation", "")));
        assertTrue(underJumpRule(card("forest-4", "challenge", "")));
    }

    @Test void twoRoomsInARowOfOneShapeAndAThirdUseFail() {
        Map<String, Map<String, String>> cards = new LinkedHashMap<>();
        String[] shapes = {"pits", "pits", "bumps", "pits", "rise", "pits"};
        List<String> order = new ArrayList<>();
        for (int i = 0; i < shapes.length; i++) {
            cards.put("r" + i, RoomCardsTest.cards("### r" + i + "\n\n| Field | Value |\n| --- | --- |\n| Level | forest-2, room " + i + " |\n| Role | variation |\n| Shape | " + shapes[i] + " |\n").get("r" + i));
            order.add("r" + i);
        }
        List<String> faults = shapeSequenceFaults("forest-2", order, cards);
        assertEquals(2, faults.size(), faults.toString());
        assertTrue(faults.get(0).contains("r0 and r1"));
        assertTrue(faults.get(1).contains("more than 2 times"));
    }

    @Test void aShapeOutsideTheListFailsAndTheSpecialOnesBelongToTheirRooms() {
        Map<String, Map<String, String>> cards = new LinkedHashMap<>();
        cards.put("a", card("forest-2", "variation", "| Shape | wobbly |\n"));
        cards.put("b", card("forest-2", "variation", "| Shape | cave |\n"));
        cards.put("c", card("forest-2", "boss", "| Shape | arena, the stone |\n"));
        cards.put("d", card("forest-2", "variation", "| Shape | pits, two gaps |\n"));
        List<String> problems = shapeFieldProblems(cards);
        assertEquals(2, problems.size(), problems.toString());
    }

    @Test void theGroundShowsFlatPitsBumpsRiseAndDescent() {
        Rectangle room = new Rectangle(0, 0, 320, 368);
        List<TiledObject> flat = List.of(box("", 0, 320, 320, 48));
        Ground g = ground(flat, room, 368);
        assertNull(mapFault("flat", g, 0));
        assertNotNull(mapFault("pits", g, 0));
        assertNotNull(mapFault("bumps", g, 0));
        List<TiledObject> pit = List.of(box("", 0, 320, 120, 48), box("", 200, 320, 120, 48));
        assertNull(mapFault("pits", ground(pit, room, 368), 0));
        assertNotNull(mapFault("flat", ground(pit, room, 368), 0));
        List<TiledObject> rise = List.of(box("", 0, 320, 320, 48), box("", 160, 240, 160, 128));
        assertNull(mapFault("rise", ground(rise, room, 368), 0));
        assertNotNull(mapFault("descent", ground(rise, room, 368), 0));
        assertNotNull(mapFault("shelves", ground(flat, room, 368), 1));
        assertNull(mapFault("shelves", ground(flat, room, 368), 2));
    }

    // ---- the jump counter ----

    private static TiledObject box(String type, float x, float y, float w, float h) {
        TiledObject o = new TiledObject();
        o.type = type; o.x = x; o.y = y; o.width = w; o.height = h;
        return o;
    }

    private static Rectangle rect(float x, float y, float w, float h) { return new Rectangle(x, y, w, h); }

    @Test void aJumpIsRequiredOverAPitUpALedgeOrOverAFloorTrapAndNotOnFlatFloor() {
        List<Rectangle> floor = List.of(rect(0, 320, 100, 48), rect(160, 320, 200, 48), rect(360, 272, 100, 96));
        List<Rectangle> trap = List.of(rect(240, 304, 16, 16));
        assertTrue(RouteJumps.isRequired(new Jump(90, 320, 170, 320), floor, trap), "over the pit");
        assertTrue(RouteJumps.isRequired(new Jump(340, 320, 380, 272), floor, List.of()), "up the ledge");
        assertTrue(RouteJumps.isRequired(new Jump(225, 320, 275, 320), floor, trap), "over the trap on floor");
        assertFalse(RouteJumps.isRequired(new Jump(180, 320, 220, 320), floor, trap), "a hop on flat floor");
        List<Rectangle> log = List.of(rect(0, 320, 400, 48), rect(200, 304, 32, 16), rect(0, 0, 400, 200));
        assertTrue(RouteJumps.isRequired(new Jump(180, 320, 260, 320), log, List.of()), "over a log lying on the floor");
        assertFalse(RouteJumps.isRequired(new Jump(20, 320, 100, 320), log, List.of()), "a ceiling above is no obstacle");
    }

    @Test void aChainIsRequiredJumpsInARowBesideAThreat() {
        List<Rectangle> floor = List.of(rect(0, 320, 60, 48), rect(100, 320, 60, 48), rect(200, 320, 60, 48), rect(300, 320, 200, 48));
        List<Jump> three = List.of(new Jump(55, 320, 105, 320), new Jump(125, 320, 205, 320), new Jump(225, 320, 305, 320));
        List<Rectangle> swarm = List.of(rect(150, 200, 32, 32));
        assertEquals(3, RouteJumps.longestChain(three, floor, List.of(), swarm));
        assertEquals(0, RouteJumps.longestChain(three, floor, List.of(), List.of()), "no threat beside the run");
        List<Jump> apart = List.of(new Jump(55, 320, 105, 320), new Jump(125, 320, 205, 320), new Jump(300, 320, 305, 320));
        assertEquals(2, RouteJumps.longestChain(apart, floor, List.of(), swarm), "flat floor between the second and third");
    }
}
