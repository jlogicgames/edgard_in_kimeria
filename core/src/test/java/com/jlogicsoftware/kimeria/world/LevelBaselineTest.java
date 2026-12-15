package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.LevelBaselineDump;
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
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The baseline of #977 (D286): the Forest's maps read through the real loader must match the committed digest, and one room save
 * per room must open its room with the state it had. Every step of the split is compared with it, so the digest changes only on purpose:
 * {@code ./gradlew :core:levelBaseline -Pbaseline.update} rewrites it (and the full text goes to {@code core/build/reports/baseline/}).
 * {@code core/src/test/resources/baseline/README.md} says what each file holds.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LevelBaselineTest {
    private static final Path DIR = Path.of("src/test/resources/baseline"), FULL_DIR = Path.of("build/reports/baseline");
    private static final boolean UPDATE = System.getProperty("baseline.update") != null;
    private static final Set<String> MONSTERS = Set.of("Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Spider", "Snail", "Hedgehog", "Magpie", "Wolf", "Owl", "YellowMob", "RedMob");
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private com.badlogic.gdx.Files previousFiles;

    @BeforeAll void setUp() { harness.setUp(); previousFiles = Gdx.files; Gdx.files = new HeadlessFiles(); }
    @AfterAll void tearDown() { Gdx.files = previousFiles; harness.restoreGlobals(); }

    /** The record of one level in a folder of its own, so two changes to two levels never meet in a file. Adds what differs to {@code failures}. */
    private static void check(String level, String file, String actual, List<String> failures) throws IOException {
        Path path = DIR.resolve(level).resolve(file);
        if (UPDATE) { Files.createDirectories(path.getParent()); Files.writeString(path, actual); return; }
        if (!Files.exists(path)) { failures.add(path + " is missing: run ./gradlew :core:levelBaseline -Pbaseline.update"); return; }
        String expected = Files.readString(path);
        if (expected.equals(actual)) return;
        String[] e = expected.split("\n", -1), a = actual.split("\n", -1);
        List<String> diff = new ArrayList<>();
        for (int i = 0; i < Math.max(e.length, a.length) && diff.size() < 8; i++) {
            String el = i < e.length ? e[i] : "(none)", al = i < a.length ? a[i] : "(none)";
            if (!el.equals(al)) { diff.add("line " + (i + 1) + "\n  baseline: " + el + "\n  now:      " + al); }
        }
        failures.add(path + " differs from the baseline of #977 (a map or the loader changed):\n" + String.join("\n", diff));
    }

    @Test void everyLevelMatchesTheBaselineDigest() throws IOException {
        List<String> failures = new ArrayList<>();
        for (String level : KimeriaGame.levelNames()) {
            StringBuilder digest = new StringBuilder(), full = new StringBuilder();
            for (var part : LevelBaselineDump.load(level).entrySet()) {
                digest.append(LevelBaselineDump.digest(part.getKey(), part.getValue()));
                if (UPDATE) full.append(LevelBaselineDump.full(part.getKey(), part.getValue()));
            }
            if (UPDATE) { Files.createDirectories(FULL_DIR); Files.writeString(FULL_DIR.resolve(level + ".txt"), full); }
            check(level, "map.digest", digest.toString(), failures);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    /** A save names map objects by id and the split keeps every id (D286): an id used twice in a level would name two objects. */
    @Test void everyObjectIdIsUniqueInsideItsLevel() {
        for (String level : KimeriaGame.levelNames()) {
            java.util.Map<Integer, String> seen = new java.util.HashMap<>();
            List<String> repeats = new ArrayList<>();
            for (TiledMapData map : LevelBaselineDump.load(level).values()) new TreeSet<>(map.objectGroups.keySet()).forEach(group -> {
                for (TiledObject o : map.objectGroups.get(group)) {
                    String first = seen.putIfAbsent(o.id, group + " " + o.type + " '" + o.name + "' x=" + o.x);
                    if (first != null) repeats.add("id " + o.id + ": " + first + " and " + group + " " + o.type + " '" + o.name + "' x=" + o.x);
                }
            });
            assertTrue(repeats.isEmpty(), level + " repeats an object id (D286):\n" + String.join("\n", repeats));
        }
    }

    /** A folder of a level that is gone would be a record nothing reads. */
    @Test void everyLevelAndNothingElseHasARecord() throws IOException {
        try (var entries = Files.list(DIR)) {
            assertEquals(new TreeSet<>(KimeriaGame.levelNames()), entries.filter(Files::isDirectory).map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.toCollection(TreeSet::new)));
        }
    }

    @Test void theDumpIsDeterministic() {
        var one = LevelBaselineDump.load("forest-0");
        var two = LevelBaselineDump.load("forest-0");
        one.forEach((part, map) -> assertEquals(LevelBaselineDump.full(part, map), LevelBaselineDump.full(part, two.get(part))));
    }

    @Test void everyRoomSaveOpensItsRoomAsItWas() throws IOException {
        List<String> failures = new ArrayList<>();
        for (String level : KimeriaGame.levelNames()) {
            StringBuilder fixtures = new StringBuilder();
            LevelPlan plan = LevelPlan.load(harness.assets(), level);
            RoomLayout layout = plan.layout;
            for (int room = 0; room < layout.linearCount; room++) {
                RoomSave save = fixture(level, plan, room);
                assertEquals(save, RoomSave.decode(save.encode()), level + " " + save.room());
                Level opened = harness.roomOf(level, 0);
                assertTrue(opened.hasRoom(save.room()), level + " has the room " + save.room());
                opened.restore(save, new Player(harness.assets(), harness.game(), 0, 0));
                assertEquals(save.room(), opened.currentRoomName());
                String state = state(opened);
                Level again = harness.roomOf(level, 0);
                again.restore(save, new Player(harness.assets(), harness.game(), 0, 0));
                assertEquals(state, state(again), level + " " + save.room() + ": the same save opens the same room twice");
                fixtures.append(save.encode()).append('\t').append(LevelBaselineDump.sha(state)).append('\t').append(state.lines().findFirst().orElse("")).append('\n');
            }
            check(level, "room-saves.txt", fixtures.toString(), failures);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    /** The save of a death in {@code room}: the coins and the killed monsters of the rooms before it, and the room's name. */
    private static RoomSave fixture(String level, LevelPlan plan, int room) {
        Set<Integer> taken = new TreeSet<>(), defeated = new TreeSet<>();
        for (int before = 0; before < room; before++) for (TiledObject o : plan.rooms.get(before).layer("SpawnPoints")) {
            if ("Collectable".equals(o.type)) taken.add(o.id);
            else if (MONSTERS.contains(o.type)) defeated.add(o.id);
        }
        String name = plan.rooms.get(room).room.id();
        return new RoomSave(level, name, 0, 0, 3, 3, false, false, taken, defeated, List.of());
    }

    /** What an opened room shows: its name and bounds, where the hero stands, what is alive in it by kind, and what the level keeps. */
    private static String state(Level level) {
        TreeMap<String, Integer> kinds = new TreeMap<>();
        for (var o : level.objects) kinds.merge(o.getClass().getSimpleName(), 1, Integer::sum);
        var b = level.currentRoomBounds();
        return level.currentRoomName() + " bounds=" + b.x + "," + b.y + "," + b.width + "," + b.height + " hero=" + level.player.position.x + "," + level.player.position.y
            + "\nobjects=" + kinds + "\ndefeated=" + new TreeSet<>(level.defeatedIds()) + " coins=" + new TreeSet<>(level.keptCoinIds())
            + " healerMet=" + level.healerMet() + " rooms=" + level.roomCount() + "/" + level.linearRoomCount();
    }
}
