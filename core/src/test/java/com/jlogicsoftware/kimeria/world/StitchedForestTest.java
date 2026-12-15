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
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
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
}
