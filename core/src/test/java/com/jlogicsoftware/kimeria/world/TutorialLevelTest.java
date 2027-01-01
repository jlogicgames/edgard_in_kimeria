package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.LevelMaps;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What holds over the whole forest-0 tutorial and its authored hints. What judges one room (its size, its objects, its hint leads) is
 * in that room's class: {@code LeverLessonTest}, {@code LadderLessonTest}, {@code WallLessonTest}, {@code PlatformLessonTest},
 * {@code StoneLessonTest}, {@code TrapsLessonTest}.
 */
class TutorialLevelTest {
    private final Files previousFiles = Gdx.files;

    @AfterEach void restoreFiles() { Gdx.files = previousFiles; }

    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
    };

    private LevelPlan plan(String name) {
        Gdx.files = new HeadlessFiles();
        return LevelPlan.load(assets, name);
    }
    private List<TiledObject> objects(String level, String layer) { return LevelMaps.objects(plan(level), layer); }

    @Test void forestZeroReservesSixRoomsForTheLessonsInOrder() {
        LevelPlan plan = plan("forest-0");
        RoomLayout layout = plan.layout;
        List<String> lessons = List.of("lever", "ladder-bridge", "wall", "moving-platform", "thrown-stone", "falling-platform");
        assertEquals(lessons.size(), layout.rooms.size());
        var markers = LevelMaps.objects(plan, "Rooms").stream().filter(o -> "Room".equals(o.type)).toList();
        for (int i = 0; i < lessons.size(); i++) {
            var room = layout.rooms.get(i);
            assertEquals(lessons.get(i), markers.get(i).prop("lesson", ""));
            assertEquals(0, room.bounds().width % 16, "Room edges stay on the tile grid");
            assertTrue(room.bounds().contains(room.entrance().x, room.entrance().y));
            assertEquals(i < lessons.size() - 1, room.exit() != null, "Every room but the last has an exit");
            assertEquals(i == lessons.size() - 1, plan.rooms.get(i).levelEnd != null, "the last room's exit ends the level");
        }
    }

    /** Every room has a map of its own (#977) that starts at x 0 and is as wide as the room, with nothing past its edge. */
    @Test void everyMapOfForestZeroIsAsWideAsItsRoomAndEverythingStaysInsideIt() {
        int tiles = 0;
        for (RoomMap room : plan("forest-0").rooms) {
            assertEquals(0, room.room.bounds().x, room.room.id());
            assertEquals(room.map.widthPx(), room.room.bounds().width, room.room.id() + ": the tile layer ends where the room ends");
            tiles += room.map.widthTiles;
            for (String layer : List.of("Hints", "Collisions")) for (var o : room.layer(layer)) assertTrue(o.x >= 0 && o.x + o.width <= room.map.widthPx(), room.room.id() + " " + layer + " " + o.id);
        }
        assertEquals(327, tiles);
    }

    @Test void forestZeroHasNoEnemiesHazardsOrLooseObstacles() {
        LevelPlan plan = plan("forest-0");
        // D63 (#295): the harmless honey fungus is scenery that bursts into golden spores; the lethal FalseHoneyFungus must not appear here.
        Set<String> allowed = Set.of("Player", "Checkpoint", "Decor", "HangingVine", "HoneyFungus");
        // D48: one trap in each of rooms 1-4: thorn root, falling branch, falling stone, exploding stump.
        java.util.Map<Integer, String> newTraps = java.util.Map.of(1, "ThornRoot", 2, "FallingBranch", 3, "FallingStone", 4, "ExplosiveStump");
        Set<String> lessonTypes = Set.of("Trigger", "Actionable", "Ladder", "Escalator", "Stone");
        // The wall lesson (#197) adds one Trigger and its Wall Actionable in room 2; the platform lesson (#198) one Trigger and its Escalator in room 3;
        // the stone lesson (#199) a Stone, a throw-activated Trigger and a horizontal Escalator over a chasm in room 4.
        for (int i = 0; i < plan.rooms.size(); i++) for (var o : plan.rooms.get(i).layer("SpawnPoints")) {
            // The lever lesson (#186) adds one Trigger and its Torch Actionable in room 0; the ladder lesson (#196)
            // one Trigger and its Ladder in room 1.
            boolean lesson = lessonTypes.contains(o.type) && i <= 4;
            // The traps lesson (#200) adds exactly one falling platform and one exploding stump (D47, replacing the bomb) to the last room, no monster anywhere.
            boolean trap = (Set.of("ExplosiveStump", "FallingPlatform").contains(o.type) && i == 5)
                || (newTraps.containsValue(o.type) && o.type.equals(newTraps.get(i)));
            assertTrue(allowed.contains(o.type) || lesson || trap, "Unexpected object: " + o.type);
            assertFalse(Set.of("RedMob", "Boss").contains(o.type), "forest-0 has no monsters");
        }
        java.util.function.Function<String, List<Integer>> roomsWith = type -> java.util.stream.IntStream.range(0, plan.rooms.size())
            .filter(i -> plan.rooms.get(i).layer("SpawnPoints").stream().anyMatch(o -> type.equals(o.type))).boxed().toList();
        assertEquals(5, LevelMaps.objects(plan, "SpawnPoints").stream().filter(o -> "HoneyFungus".equals(o.type)).count());
        assertEquals(List.of(0, 1, 2, 4, 5), roomsWith.apply("HoneyFungus"), "one harmless honey fungus a room; the platform room has no fair place for one (D63, #1182)");
        assertEquals(List.of(plan.rooms.size() - 1), roomsWith.apply("Checkpoint"));
    }

    @Test void onlyForestZeroAndTheForest1LeverRoomAuthorHints() {
        var lever = objects("forest-1", "Hints");
        assertEquals(2, lever.size(), "forest-1 authors two hints: the lever room's (#554, D131) and the sword's key prompt (#979, D282)");
        assertEquals(1, lever.stream().filter(o -> "HINT_LEVER_BOTH".equals(o.properties.get("message"))).count());
        assertEquals(1, lever.stream().filter(o -> "key-sword".equals(o.properties.get("coach"))).count(), "the sword prompt has no message: it names a key, not a zone text (D97)");
        var two = objects("forest-2", "Hints");
        assertEquals(1, two.size(), "#376 removed forest-entry's control zone: forest-0 teaches the controls; the one hint left is the gate room's (#852, D206)");
        assertEquals("HINT_PORTAL_LEVER", two.get(0).properties.get("message"));
        assertFalse(objects("forest-0", "Hints").isEmpty());
    }

    @Test void everyAuthoredHintKeyIsALocalisedMessageInAllLanguages() {
        for (String level : List.of("forest-0", "forest-1", "forest-2", "forest-3"))
            for (var zone : objects(level, "Hints")) {
                String key = zone.prop("message", "");
                if (key.isEmpty()) continue;
                Msg msg = Msg.valueOf(key); // A mistyped key fails the test as it fails the level load.
                for (Language language : Language.values())
                    assertFalse(msg.t(language).isBlank(), level + " " + key + " " + language);
            }
    }
}
