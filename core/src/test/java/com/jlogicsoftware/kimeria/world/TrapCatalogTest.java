package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Gate of the trap design system (D71, #348, docs/TRAPS.md): every object type of {@link Spawner#TYPES} is either a
 * trap with a catalogue row or a listed non-trap type, and every trap row satisfies the visibility rule. A new trap
 * type added to that table without a card and a row fails here. Every trap card also states the consequence of the
 * trap's act once (D93, {@link #consequenceProblems}).
 *
 * <p>It reads the two marked tables of {@code docs/TRAPS.md} as text. What it cannot check: that the art matches the card (a human or a frame test), contrast (#344), read distance.
 */
public class TrapCatalogTest {
    static final String TRAPS = "docs/TRAPS.md";
    static final Set<String> VISIBILITY = Set.of("VISIBLE", "DISGUISED", "HIDDEN");
    static final Set<String> FAMILIES = Set.of("proximity", "position", "touch", "rhythm", "crumble");
    public static final List<String> TRAP_COLUMNS = List.of("Type", "Family", "Visibility", "At-rest cue", "Warning", "Taught in", "Decision");
    /**
     * Catalogue types placed in a map's {@code Rooms} layer, not spawned (D205): the stale-row test cannot ask the spawner for them, so
     * {@link #roomsLayerProblems} asks the shipped maps instead.
     */
    static final Set<String> ROOMS_LAYER_TYPES = Set.of("DecoyPortal", "DenPit"); // DenPit (#995): its row and card come with the first den map
    static final List<String> NON_TRAP_COLUMNS = List.of("Type", "Category", "Why it is not a trap");
    private static final Pattern PENDING = Pattern.compile("pending #\\d+");
    /** D93: the one consequence statement of a card, and its three allowed forms. */
    static final String CONSEQUENCE = "Consequence (D93):";
    private static final Pattern CONSEQUENCE_LINE = Pattern.compile(Pattern.quote(CONSEQUENCE) + "\\s*([^|\\n]*)");
    private static final Pattern NONE_YET = Pattern.compile("^none yet \\(\\[?#\\d+");
    private static final Pattern INTENTIONALLY_NONE = Pattern.compile("^intentionally none \\(D\\d+");
    private static final Pattern SOUNDS = Pattern.compile("^`[a-z0-9_]+`(?:,\\s*`[a-z0-9_]+`)*");
    private static final Pattern SOUND = Pattern.compile("`([a-z0-9_]+)`");

    // ---- the real files ------------------------------------------------------------------------------------------

    @Test
    void everySpawnedTypeHasATrapCardOrANonTrapReasonAndEveryTrapFollowsD71() throws IOException {
        List<String> problems = problems(Spawner.TYPES.keySet(), read(TRAPS));
        assertTrue(problems.isEmpty(), "docs/TRAPS.md and Spawner disagree (D71):\n  " + String.join("\n  ", problems));
    }

    @Test
    void everyTrapCardStatesTheConsequenceOfItsAct() throws IOException {
        Path root = repositoryRoot();
        Set<String> listed = Set.of(com.jlogicsoftware.kimeria.Assets.SOUND_EFFECTS);
        Predicate<String> sound = name -> listed.contains(name) && Files.exists(root.resolve("assets/audio/" + name + ".wav"));
        List<String> problems = consequenceProblems(read(TRAPS), sound);
        assertTrue(problems.isEmpty(), "docs/TRAPS.md cards and D93 disagree:\n  " + String.join("\n  ", problems));
    }

    // ---- the gate's rules, each shown to fire ----------------------------------------------------------------------

    private static final Set<String> SPAWNED = Set.of("Player", "ThornRoot", "ThornTuft");

    /** Card headings for the two fixture traps; the fungus-style shared heading proves a type may share one. */
    private static final String HEADINGS = "## Cards\n\n### Thorn root (`ThornRoot`)\n\n### Thorn tuft and friend (`ThornTuft`, `Other`)\n";

    private static String doc(String trapRows, String nonTrapRows) { return doc(trapRows, nonTrapRows, HEADINGS); }

    private static String doc(String trapRows, String nonTrapRows, String headings) {
        return "<!-- trap-catalogue:start -->\n| Type | Family | Visibility | At-rest cue | Warning | Taught in | Decision |\n| --- | --- | --- | --- | --- | --- | --- |\n"
            + trapRows + "<!-- trap-catalogue:end -->\n<!-- non-trap-types:start -->\n| Type | Category | Why it is not a trap |\n| --- | --- | --- |\n"
            + nonTrapRows + "<!-- non-trap-types:end -->\n\n" + headings;
    }

    @Test
    void aTrapRowWithoutACardHeadingFails() {
        // The type still appears elsewhere (its table row, prose in parentheses), which must not count as a card.
        String noTuftCard = "## Cards\n\n### Thorn root (`ThornRoot`)\n\nThe tuft (`ThornTuft`) is like the root.\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + TUFT_OK, PLAYER, noTuftCard)).stream()
            .anyMatch(p -> p.contains("ThornTuft") && p.contains("card heading")));
        String inAParagraphOnly = "## Cards\n\n### Thorn root (`ThornRoot`)\n\n#### Not a card (`ThornTuft`)\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + TUFT_OK, PLAYER, inAParagraphOnly)).stream()
            .anyMatch(p -> p.contains("ThornTuft") && p.contains("card heading")));
    }

    private static final String ROOT_OK = "| `ThornRoot` | proximity | HIDDEN | pending #1 | 0.8 s | room | D44 |\n";
    private static final String TUFT_OK = "| `ThornTuft` | proximity | VISIBLE | none needed | 0.8 s | room | D44 |\n";
    private static final String PLAYER = "| `Player` | hero | spawn |\n";

    @Test
    void aConsistentFixturePasses() {
        assertEquals(List.of(), problems(SPAWNED, doc(ROOT_OK + TUFT_OK, PLAYER)));
    }

    @Test
    void aSpawnedTypeWithoutARowFails() {
        assertTrue(problems(SPAWNED, doc(ROOT_OK, PLAYER)).stream().anyMatch(p -> p.contains("ThornTuft") && p.contains("no row")));
    }

    @Test
    void aRowForATypeNothingSpawnsFails() {
        String extra = "| `SwingingLog` | rhythm | VISIBLE | none needed | 0.8 s | room | D99 |\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + TUFT_OK + extra, PLAYER)).stream().anyMatch(p -> p.contains("SwingingLog") && p.contains("nothing spawns")));
    }

    @Test
    void aTypeInBothTablesFails() {
        assertTrue(problems(SPAWNED, doc(ROOT_OK + TUFT_OK, PLAYER + "| `ThornTuft` | scenery | x |\n")).stream().anyMatch(p -> p.contains("both tables")));
    }

    @Test
    void anEmptyColumnOrAnUnknownWordFails() {
        String emptyTaught = "| `ThornTuft` | proximity | VISIBLE | none needed | 0.8 s |  | D44 |\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + emptyTaught, PLAYER)).stream().anyMatch(p -> p.contains("empty column 'Taught in'")));
        String badWord = "| `ThornTuft` | proximity | OBVIOUS | none needed | 0.8 s | room | D44 |\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + badWord, PLAYER)).stream().anyMatch(p -> p.contains("visibility 'OBVIOUS'")));
        String badFamily = "| `ThornTuft` | magic | VISIBLE | none needed | 0.8 s | room | D44 |\n";
        assertTrue(problems(SPAWNED, doc(ROOT_OK + badFamily, PLAYER)).stream().anyMatch(p -> p.contains("family 'magic'")));
    }

    @Test
    void aHiddenOrDisguisedTrapNeedsACueOrAnOpenIssue() {
        for (String cue : List.of("none needed", "none", "pending", "pending #ISSUE_X", "-")) {
            String row = "| `ThornRoot` | proximity | HIDDEN | " + cue + " | 0.8 s | room | D44 |\n";
            assertTrue(problems(SPAWNED, doc(row + TUFT_OK, PLAYER)).stream().anyMatch(p -> p.contains("ThornRoot") && p.contains("at-rest cue")),
                "cue '" + cue + "' must be refused");
        }
        String drawn = "| `ThornRoot` | proximity | DISGUISED | bone sliver in the mound | 0.8 s | room | D44 |\n";
        assertEquals(List.of(), problems(SPAWNED, doc(drawn + TUFT_OK, PLAYER)));
    }

    @Test
    void aHiddenOrDisguisedTrapMustBeTaught() {
        String untaught = "| `ThornRoot` | proximity | HIDDEN | pending #1 | 0.8 s | none | D44 |\n";
        assertTrue(problems(SPAWNED, doc(untaught + TUFT_OK, PLAYER)).stream().anyMatch(p -> p.contains("taught")));
    }

    @Test
    void missingMarkersOrChangedColumnsFail() {
        assertThrows(IllegalStateException.class, () -> problems(SPAWNED, "no tables here"));
        String renamed = doc(ROOT_OK + TUFT_OK, PLAYER).replace("| At-rest cue |", "| Cue |");
        assertThrows(IllegalStateException.class, () -> problems(SPAWNED, renamed));
    }

    private static final String ROW_ROOT = "| `ThornRoot` | proximity | VISIBLE | none needed | 0.8 s | room | D44 |\n";
    private static final Predicate<String> FIXTURE_SOUNDS = Set.of("thorn_spring", "stone_impact")::contains;

    private static String consequenceDoc(String rootCard) {
        return doc(ROW_ROOT, PLAYER, "## Cards\n\n### Thorn root (`ThornRoot`)\n\n" + rootCard + "\n\n### Other (`Other`)\n\n"
            + "| Art and sound | x. Consequence (D93): `stone_impact` |\n\n## Maintenance\n");
    }

    @Test
    void aConsequenceIsASoundAnIssueOrADecision() {
        for (String ok : List.of("`thorn_spring`", "`thorn_spring`, `stone_impact`, then dust", "none yet (#446)",
            "none yet ([#446](https://github.com/x/y/issues/446))", "intentionally none (D46: the motion)"))
            assertEquals(List.of(), consequenceProblems(consequenceDoc("| Art and sound | sheet. Consequence (D93): " + ok + " |"), FIXTURE_SOUNDS), ok);
    }

    @Test
    void aCardWithoutAValidConsequenceFails() {
        assertTrue(consequenceProblems(consequenceDoc("| Art and sound | sheet, no sound |"), FIXTURE_SOUNDS).stream()
            .anyMatch(p -> p.contains("ThornRoot") && p.contains("no 'Consequence (D93):'")), "missing statement");
        // The other card's statement must not count for this one.
        for (String bad : List.of("`thorn_snap`", "none", "none yet", "none yet (soon)", "intentionally none", "intentionally none (because)",
            "a rasp", ""))
            assertTrue(consequenceProblems(consequenceDoc("| Art and sound | sheet. Consequence (D93): " + bad + " |"), FIXTURE_SOUNDS).stream()
                .anyMatch(p -> p.contains("ThornRoot")), "'" + bad + "' must be refused");
        String twice = "| Art and sound | Consequence (D93): `thorn_spring` |\n\nConsequence (D93): none yet (#1)";
        assertTrue(consequenceProblems(consequenceDoc(twice), FIXTURE_SOUNDS).stream().anyMatch(p -> p.contains("more than one")));
    }

    /**
     * D205: a shipped map that places a Rooms-layer catalogue type (the decoy portal) needs its row, and a row needs a map that places it. {@code placed} is the set of
     * Rooms-layer catalogue types the shipped maps place.
     */
    static List<String> roomsLayerProblems(Set<String> placed, String trapsDoc) {
        Map<String, List<String>> traps = table(trapsDoc, "trap-catalogue");
        List<String> out = new ArrayList<>();
        for (String type : ROOMS_LAYER_TYPES) {
            if (placed.contains(type) && !traps.containsKey(type))
                out.add(type + ": a shipped map places it, but docs/TRAPS.md has no catalogue row (write the row with the first room that ships it, D205)");
            if (!placed.contains(type) && traps.containsKey(type))
                out.add(type + ": catalogue row, but no shipped map places this type (stale row)");
        }
        return out;
    }

    /** The Rooms-layer catalogue types that the tiles of {@code assets/tiles} place. */
    static Set<String> placedRoomsLayerTypes() throws IOException {
        Set<String> placed = new LinkedHashSet<>();
        try (var files = Files.walk(repositoryRoot().resolve("assets/tiles"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".tmx")).toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                for (String type : ROOMS_LAYER_TYPES) if (text.contains("type=\"" + type + "\"")) placed.add(type);
            }
        }
        return placed;
    }

    @Test
    void aShippedDecoyPortalHasACatalogueRowAndARowHasAShippedDecoyPortal() throws IOException {
        List<String> problems = roomsLayerProblems(placedRoomsLayerTypes(), read(TRAPS));
        assertTrue(problems.isEmpty(), "docs/TRAPS.md and the shipped maps disagree (D205):\n  " + String.join("\n  ", problems));
    }

    @Test
    void aMapThatPlacesADecoyWithNoRowFailsAndTheRowAloneIsStale() {
        String decoyRow = "| `DecoyPortal` | position | VISIBLE | none needed | none | pending #855 | D205 |\n";
        String headings = HEADINGS + "\n### Decoy portal (`DecoyPortal`)\n";
        assertTrue(roomsLayerProblems(Set.of("DecoyPortal"), doc(ROOT_OK + TUFT_OK, PLAYER)).stream().anyMatch(p -> p.contains("DecoyPortal") && p.contains("no catalogue row")));
        assertEquals(List.of(), roomsLayerProblems(Set.of("DecoyPortal"), doc(ROOT_OK + TUFT_OK + decoyRow, PLAYER, headings)));
        assertTrue(roomsLayerProblems(Set.of(), doc(ROOT_OK + TUFT_OK + decoyRow, PLAYER, headings)).stream().anyMatch(p -> p.contains("stale row")));
        assertEquals(List.of(), problems(SPAWNED, doc(ROOT_OK + TUFT_OK + decoyRow, PLAYER, headings)), "nothing spawns it, and that is no stale row");
    }

    // ---- the gate ----------------------------------------------------------------------------------------------------

    static List<String> problems(Set<String> spawned, String trapsDoc) {
        Map<String, List<String>> traps = table(trapsDoc, "trap-catalogue");
        Map<String, List<String>> nonTraps = table(trapsDoc, "non-trap-types");
        List<String> out = new ArrayList<>();
        for (String type : spawned)
            if (!traps.containsKey(type) && !nonTraps.containsKey(type))
                out.add(type + ": spawned but has no row in docs/TRAPS.md (write its trap card, or list it as a non-trap type)");
        for (String type : traps.keySet()) {
            if (!spawned.contains(type) && !ROOMS_LAYER_TYPES.contains(type)) out.add(type + ": catalogue row, but nothing spawns this type (stale row)");
            if (nonTraps.containsKey(type)) out.add(type + ": listed in both tables");
        }
        for (String type : nonTraps.keySet())
            if (!spawned.contains(type)) out.add(type + ": non-trap row, but nothing spawns this type (stale row)");
        for (Map.Entry<String, List<String>> e : traps.entrySet()) {
            String type = e.getKey();
            List<String> row = e.getValue();
            for (int i = 1; i < TRAP_COLUMNS.size(); i++)
                if (row.get(i).isEmpty()) out.add(type + ": empty column '" + TRAP_COLUMNS.get(i) + "'");
            String family = row.get(1), visibility = row.get(2), cue = row.get(3), taught = row.get(5);
            if (!family.isEmpty() && !FAMILIES.contains(family)) out.add(type + ": unknown family '" + family + "' (one of " + FAMILIES + ")");
            if (!visibility.isEmpty() && !VISIBILITY.contains(visibility)) out.add(type + ": unknown visibility '" + visibility + "' (one of " + VISIBILITY + ")");
            if (!hasCardHeading(trapsDoc, type)) out.add(type + ": no card heading '### <Name> (`" + type + "`)' in docs/TRAPS.md");
            if ("DISGUISED".equals(visibility) || "HIDDEN".equals(visibility)) {
                if (!hasCue(cue)) out.add(type + ": " + visibility + " needs an always-drawn at-rest cue or 'pending #NNN' with an issue reference (D71), got '" + cue + "'");
                if (taught.isEmpty() || taught.equalsIgnoreCase("none")) out.add(type + ": " + visibility + " must be taught in a teaching room first (D71)");
            }
        }
        return out;
    }

    /**
     * D93: the card of every catalogue trap holds exactly one {@value #CONSEQUENCE} statement: sound names in backticks
     * (each one accepted by {@code sound}: a file in {@code assets/audio} listed in {@code Assets.SOUND_EFFECTS}),
     * {@code none yet (#NNN)} or {@code intentionally none (Dxx)}. A card shared by two types serves both.
     */
    static List<String> consequenceProblems(String trapsDoc, Predicate<String> sound) {
        List<String> out = new ArrayList<>();
        for (String type : table(trapsDoc, "trap-catalogue").keySet()) {
            String card = cardText(trapsDoc, type);
            if (card == null) continue; // the catalogue gate reports the missing heading
            Matcher m = CONSEQUENCE_LINE.matcher(card);
            if (!m.find()) { out.add(type + ": card has no '" + CONSEQUENCE + "' statement (D93)"); continue; }
            String value = m.group(1).trim();
            if (m.find()) out.add(type + ": card has more than one '" + CONSEQUENCE + "' statement");
            if (value.startsWith("none yet")) {
                if (!NONE_YET.matcher(value).find()) out.add(type + ": 'none yet' must link its issue: none yet (#NNN), got '" + value + "'");
            } else if (value.startsWith("intentionally none")) {
                if (!INTENTIONALLY_NONE.matcher(value).find()) out.add(type + ": 'intentionally none' must name its decision: intentionally none (Dxx), got '" + value + "'");
            } else {
                Matcher list = SOUNDS.matcher(value);
                if (!list.find()) { out.add(type + ": consequence must be sounds in backticks, none yet (#NNN) or intentionally none (Dxx), got '" + value + "'"); continue; }
                Matcher each = SOUND.matcher(list.group());
                while (each.find())
                    if (!sound.test(each.group(1))) out.add(type + ": consequence sound '" + each.group(1) + "' is not in assets/audio and Assets.SOUND_EFFECTS");
            }
        }
        return out;
    }

    /** The card's text: from its heading to the next level-2 or level-3 heading, or null without a heading. */
    static String cardText(String doc, String type) {
        Matcher h = Pattern.compile("^### [^\\n]*\\([^)\\n]*`" + Pattern.quote(type) + "`[^)\\n]*\\)\\s*$", Pattern.MULTILINE).matcher(doc);
        if (!h.find()) return null;
        Matcher next = Pattern.compile("^#{2,3} ", Pattern.MULTILINE).matcher(doc);
        int end = next.find(h.end()) ? next.start() : doc.length();
        return doc.substring(h.end(), end);
    }

    /** A level-3 heading line whose final parenthesised list names the type in backticks: {@code ### Name (`A`, `B`)}. */
    static boolean hasCardHeading(String doc, String type) {
        Pattern heading = Pattern.compile("^### [^\\n]*\\([^)\\n]*`" + Pattern.quote(type) + "`[^)\\n]*\\)\\s*$", Pattern.MULTILINE);
        return heading.matcher(doc).find();
    }

    private static boolean hasCue(String cue) {
        String c = cue.trim().toLowerCase();
        if (c.isEmpty() || c.equals("-") || c.equals("none") || c.startsWith("none ")) return false;
        if (c.startsWith("pending")) return PENDING.matcher(c).find();
        return true;
    }

    /** Rows of the table between {@code <!-- name:start -->} and {@code <!-- name:end -->}, keyed by the backticked type. */
    public static Map<String, List<String>> table(String doc, String name) {
        int start = doc.indexOf("<!-- " + name + ":start -->"), end = doc.indexOf("<!-- " + name + ":end -->");
        if (start < 0 || end < start) throw new IllegalStateException("docs/TRAPS.md: markers for '" + name + "' not found");
        List<String> expected = name.equals("trap-catalogue") ? TRAP_COLUMNS : NON_TRAP_COLUMNS;
        Map<String, List<String>> rows = new LinkedHashMap<>();
        boolean header = false;
        for (String line : doc.substring(start, end).split("\n")) {
            line = line.trim();
            if (!line.startsWith("|")) continue;
            List<String> cells = cells(line);
            if (!header) {
                if (!cells.equals(expected)) throw new IllegalStateException("docs/TRAPS.md '" + name + "': columns " + cells + ", expected " + expected);
                header = true;
                continue;
            }
            if (cells.get(0).startsWith("---")) continue;
            if (cells.size() != expected.size()) throw new IllegalStateException("docs/TRAPS.md '" + name + "': row has " + cells.size() + " cells: " + line);
            String type = cells.get(0).replace("`", "").trim();
            if (rows.put(type, cells) != null) throw new IllegalStateException("docs/TRAPS.md '" + name + "': duplicate row " + type);
        }
        if (!header) throw new IllegalStateException("docs/TRAPS.md '" + name + "': no table between the markers");
        return rows;
    }

    private static List<String> cells(String line) {
        String inner = line.substring(1, line.endsWith("|") ? line.length() - 1 : line.length());
        List<String> out = new ArrayList<>();
        for (String c : inner.split("\\|", -1)) out.add(c.trim());
        return out;
    }

    /** Repository root: the working directory or the nearest parent holding {@code docs/TRAPS.md}. */
    static String read(String relative) throws IOException {
        return Files.readString(repositoryRoot().resolve(relative), StandardCharsets.UTF_8);
    }

    static Path repositoryRoot() throws IOException {
        Path dir = Paths.get("").toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve(TRAPS))) dir = dir.getParent();
        if (dir == null) throw new IOException("repository root with " + TRAPS + " not found above " + Paths.get("").toAbsolutePath());
        return dir;
    }
}
