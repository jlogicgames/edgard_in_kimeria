package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Who may know the {@link Level} (#977): the files below and nobody else. A monster, a thrown thing or a trap takes {@link RoomGround}, {@link RoomFx} or a
 * callback. The list only shrinks: a file that stops using the level leaves it, and {@link #AT_977} goes down with it.
 */
class LevelUsersTest {
    private static final Path MAIN = Path.of("src/main/java/com/jlogicsoftware/kimeria");
    private static final int AT_977 = 5;
    private static final Map<String, String> USERS = Map.of(
        "KimeriaGame.java", "builds the level, runs it and moves the run from one to the next",
        "entity/player/Player.java", "pulls its levers, reads its hints, keeps its pickups, spends its charges and reports his death and his exit",
        "entity/enemy/Boss.java", "the fight is the level's: it moves the lifts, shakes the room and ends the encounter",
        "ui/HealerDialogueView.java", "lists what the level asks for the elixir and what the run has of it",
        "world/Spawner.java", "fills the level's lists and ties the traps to its sounds");

    /** What is no code: text blocks, strings, characters and comments, whichever starts first. */
    private static final Pattern NO_CODE = Pattern.compile(
        "\"\"\".*?\"\"\"|\"(?:\\\\.|[^\"\\\\])*+\"|'(?:\\\\.|[^'\\\\])++'|/\\*.*?\\*/|//[^\\n]*+", Pattern.DOTALL);
    private static final Pattern LEVEL = Pattern.compile("\\bLevel\\b");

    /** True when the code names the level: by an import, by its full name, or by its bare name inside its package. */
    private static boolean knowsLevel(String source) { return LEVEL.matcher(NO_CODE.matcher(source).replaceAll(" ")).find(); }

    @Test void onlyTheseFilesKnowTheLevel() throws IOException {
        TreeSet<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(MAIN)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList())
                if (knowsLevel(Files.readString(file))) found.add(MAIN.relativize(file).toString().replace('\\', '/'));
        }
        assertTrue(found.remove("world/Level.java"), "the level itself is where this test looks");
        assertEquals(new TreeSet<>(USERS.keySet()), found, "a monster, a thrown thing or a trap takes RoomGround, RoomFx or a callback, never the Level (#977)");
    }

    @Test void theListOnlyShrinks() { assertEquals(AT_977, USERS.size(), "a new file may not take the Level; one that left it lowers this number"); }

    @Test void anImportAFullNameAndABareNameCountAndACommentDoesNot() {
        assertTrue(knowsLevel("import com.jlogicsoftware.kimeria.world.Level;\nclass Bat { }"));
        assertTrue(knowsLevel("class Bat { com.jlogicsoftware.kimeria.world.Level room; }"));
        assertTrue(knowsLevel("class Wind { String s = \"//\"; void blow(Level level) { } }"), "a string does not open a comment");
        assertTrue(knowsLevel("class Wind { char c = '\"'; Level level; }"), "a quote character does not open a string");
        assertFalse(knowsLevel("/** {@link Level} */ class Bat { String s = \"Level\"; LevelFacts facts; } // Level"));
    }
}
