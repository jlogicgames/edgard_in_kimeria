package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.LevelMaps;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Map-level structure of the forest-0 tutorial skeleton and of the authored hint zones. */
class TutorialLevelTest {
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
            // Since D48 the four middle rooms also hold one trap and its hint lead; the faster, bigger hero (D166) needs longer approaches: lever 656 px, ladder 1024, wall 944, platform 960, stone 848, traps 800.
            assertEquals(i == 0 ? 656 : i == 1 ? 1024 : i == 2 ? 944 : i == 3 ? 960 : i == 4 ? 848 : 800, room.bounds().width, "A short lesson room");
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

    /** Hints must be readable BEFORE the hero reaches the object they explain (#209). */
    @Test void forestZeroLessonHintsStartWellBeforeTheirObject() {
        var hints = objects("forest-0", "Hints");
        var spawn = objects("forest-0", "SpawnPoints"); // each pair below stands in one room, so in one map
        java.util.function.Function<String, Float> start = name -> hints.stream().filter(o -> name.equals(o.name)).findFirst().orElseThrow().x;
        java.util.function.Function<String, Float> object = prefix -> spawn.stream().filter(o -> o.name.startsWith(prefix)).findFirst().orElseThrow().x;
        assertTrue(object.apply("Lever [41") - start.apply("forest-0-lever-torch") >= 100, "lever message leads the lever");
        assertTrue(object.apply("Ladder") - start.apply("forest-0-ladder-climb") >= 100, "climb message leads the ladder");
        assertTrue(object.apply("Lever [53") - start.apply("forest-0-wall-lever") >= 160, "wall-lever message leads the lever (160 px = 0.9 s of full text, HintLeadTest; D48 puts the branch before the lever)");
        assertTrue(object.apply("Wall [52") - start.apply("forest-0-wall-pass") >= 150, "pass message leads the wall");
        assertTrue(object.apply("Lever [58") - start.apply("forest-0-platform-lever") >= 160, "platform-lever message leads the lever (160 px = 0.9 s of full text, HintLeadTest; D48 puts the stone before the lever)");
        assertTrue(object.apply("Escalator [57") - start.apply("forest-0-platform-ride") >= 150, "ride message leads the platform");
        assertTrue(object.apply("Stone") - start.apply("forest-0-stone-throw") >= 200, "stone message leads the stone");
        java.util.function.BiConsumer<String, String> butt = (first, second) ->
            assertEquals(start.apply(first) + hints.stream().filter(o -> first.equals(o.name)).findFirst().orElseThrow().width,
                start.apply(second), first + " and " + second + " butt against each other");
        butt.accept("forest-0-stone-throw", "forest-0-stone-stump");
        butt.accept("forest-0-stone-stump", "forest-0-stone-exit");
        butt.accept("forest-0-ladder-root", "forest-0-ladder-lever");
        butt.accept("forest-0-ladder-lever", "forest-0-ladder-climb");
        butt.accept("forest-0-ladder-climb", "forest-0-ladder-exit");
        butt.accept("forest-0-wall-branch", "forest-0-wall-lever");
        butt.accept("forest-0-wall-lever", "forest-0-wall-pass");
        butt.accept("forest-0-platform-stone", "forest-0-platform-lever");
        butt.accept("forest-0-platform-lever", "forest-0-platform-ride");
        // D48 trap hints: the message zone starts at least 160 px (about 0.9 s of full text for a walker, HintLeadTest) before the trap's trigger.
        java.util.function.Function<String, TiledObject> trap = type -> spawn.stream().filter(o -> type.equals(o.type)).findFirst().orElseThrow();
        // D48: each trap comes first in its room; its hint covers the whole crossing and the next text starts beyond the trap's column.
        java.util.function.Function<String, Float> endOf = name -> start.apply(name) + hints.stream().filter(o -> name.equals(o.name)).findFirst().orElseThrow().width;
        assertTrue(trap.apply("ThornRoot").x - 64 - start.apply("forest-0-ladder-root") >= 160, "root message leads the root's zone");
        assertTrue(endOf.apply("forest-0-ladder-root") >= trap.apply("ThornRoot").x + 16, "root message lasts past the root");
        assertTrue(endOf.apply("forest-0-wall-branch") >= trap.apply("FallingBranch").x + 32, "branch message lasts past the branch column");
        assertTrue(endOf.apply("forest-0-platform-stone") >= trap.apply("FallingStone").x + 16, "stone message lasts past the stone column");
        assertTrue(endOf.apply("forest-0-stone-stump") >= object.apply("Stone Room Stump") + 16, "stump message lasts past the stump");
        assertTrue(trap.apply("FallingBranch").propFloat("zoneX", 0) - start.apply("forest-0-wall-branch") >= 160, "branch message leads the branch's zone");
        assertTrue(trap.apply("FallingStone").propFloat("zoneX", 0) - start.apply("forest-0-platform-stone") >= 160, "stone-fall message leads the stone's zone");
        assertTrue(object.apply("Stone Room Stump") - start.apply("forest-0-stone-stump") >= 160, "stump message leads the stone-room stump");
        butt.accept("forest-0-stone-exit", "forest-0-stone-across"); // the last one starts at the far lip, where the platform text stops being true
        assertEquals(object.apply("Lever [65"), start.apply("forest-0-stone-across"), "at the lever");
        assertTrue(object.apply("Rotten Log") - start.apply("forest-0-traps-platform") >= 200, "platform-trap message leads the pit");
        assertTrue(object.apply("Exploding Stump") - start.apply("forest-0-traps-stump") >= 190, "stump message leads the stump");
        assertEquals(start.apply("forest-0-traps-platform") + hints.stream().filter(o -> "forest-0-traps-platform".equals(o.name)).findFirst().orElseThrow().width,
            start.apply("forest-0-traps-stump"), "The traps room's message zones butt against each other");
        // Message zones of one room butt against each other without a gap, so a lingering text is always replaced by a true one.
        float end = 0;
        for (String name : List.of("forest-0-walk", "forest-0-lever-torch", "forest-0-lever-exit")) {
            var z = hints.stream().filter(o -> name.equals(o.name)).findFirst().orElseThrow();
            if (end > 0) assertEquals(end, z.x, name);
            end = z.x + z.width;
        }
    }

    /**
     * Not gameplay objects, left out of the per-room object counts: the Decor scenery and vines (#239: no collision, no
     * hazard, no enemy) and the harmless HoneyFungus (D63: a trigger zone and a golden particle burst, no hitbox, nothing reads it;
     * it is counted separately below). The lethal FalseHoneyFungus is a hazard and is not listed.
     */
    private static final Set<String> COSMETIC = Set.of("Decor", "HangingVine", "HoneyFungus");

    @Test void forestZeroHasNoEnemiesHazardsOrLooseObstacles() {
        LevelPlan plan = plan("forest-0");
        // D63 (#295): the harmless honey fungus is scenery that bursts into golden spores; the lethal FalseHoneyFungus must not appear here.
        Set<String> allowed = Set.of("Player", "Checkpoint", "Decor", "HangingVine", "HoneyFungus");
        // D48: one trap in each of rooms 1-4: thorn root, falling branch, falling stone, exploding stump.
        java.util.Map<Integer, String> newTraps = java.util.Map.of(1, "ThornRoot", 2, "FallingBranch", 3, "FallingStone", 4, "ExplosiveStump");
        Set<String> lessonTypes = Set.of("Trigger", "Actionable", "Ladder", "Escalator", "Stone");
        // The wall lesson (#197) adds one Trigger and its Wall Actionable in room 2; the platform lesson (#198) one Trigger and its Escalator in room 3;
        // the stone lesson (#199) a Stone, a throw-activated Trigger and a horizontal Escalator over a chasm in room 4.
        RoomLayout layout = plan.layout;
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
        assertEquals(2, LevelMaps.objects(plan, "SpawnPoints").stream().filter(o -> "HoneyFungus".equals(o.type)).count());
        assertEquals(List.of(0, 2), roomsWith.apply("HoneyFungus"), "one harmless honey fungus in the lever room and one in the wall room, none elsewhere (D63)");
        var room0 = plan.rooms.get(0).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(1, room0.stream().filter(o -> "Trigger".equals(o.type)).count(), "exactly one lever");
        var lifts = room0.stream().filter(o -> "Escalator".equals(o.type)).toList();
        assertEquals(1, lifts.size(), "exactly one linked object: the lift the lever starts and stops (D127)");
        assertFalse(lifts.get(0).propBool("running", true), "The lift starts at rest");
        assertTrue(room0.stream().noneMatch(o -> "Actionable".equals(o.type)), "no torch or wall in the lever room");
        assertTrue(lifts.get(0).y + lifts.get(0).height <= 256, "the lift's deck never reaches the hero's head, so it cannot bar the floor (D26)");
        assertTrue(lifts.get(0).y - lifts.get(0).propFloat("offNeg", 0) * 32 >= 0, "and its travel stays inside the room");
        assertTrue(room0.stream().noneMatch(o -> "Ladder".equals(o.type)), "Room 0 has no ladder");
        var room1 = plan.rooms.get(1).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(1, room1.stream().filter(o -> "Trigger".equals(o.type)).count(), "exactly one lever");
        assertEquals(1, room1.stream().filter(o -> "Ladder".equals(o.type)).count(), "exactly one ladder");
        assertEquals(3, room1.size(), "the ladder room holds only its lever, ladder and thorn root");
        assertEquals(1, room1.stream().filter(o -> "ThornRoot".equals(o.type)).count(), "exactly one thorn root");
        var room2 = plan.rooms.get(2).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(3, room2.size(), "the wall room holds only its lever, wall and falling branch");
        assertEquals(1, room2.stream().filter(o -> "FallingBranch".equals(o.type)).count(), "exactly one falling branch");
        assertEquals(1, room2.stream().filter(o -> "Trigger".equals(o.type)).count(), "exactly one lever");
        var walls = room2.stream().filter(o -> "Actionable".equals(o.type)).toList();
        assertEquals(1, walls.size(), "exactly one linked object");
        assertEquals("Wall", walls.get(0).prop("type", ""));
        assertEquals("vertical", walls.get(0).prop("movement", ""), "The wall is raised and lowered, never removed");
        assertEquals(304, walls.get(0).y + walls.get(0).height, "The wall starts lowered, standing on the floor");
        assertTrue(walls.get(0).height >= 96, "and is taller than a jump");
        var room3 = plan.rooms.get(3).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(3, room3.size(), "the platform room holds only its lever, platform and falling stone");
        assertEquals(1, room3.stream().filter(o -> "FallingStone".equals(o.type)).count(), "exactly one falling stone");
        assertEquals(1, room3.stream().filter(o -> "Trigger".equals(o.type)).count(), "exactly one lever");
        var platforms = room3.stream().filter(o -> "Escalator".equals(o.type)).toList();
        assertEquals(1, platforms.size(), "exactly one linked moving platform");
        assertTrue(platforms.get(0).propBool("isVertical", false), "The platform rises and falls");
        assertFalse(platforms.get(0).propBool("running", true), "The platform starts stopped");
        assertEquals(288, platforms.get(0).y, "and waits at the bottom, 16 px above the floor");
        assertEquals(192 - 32, platforms.get(0).y - platforms.get(0).propFloat("offNeg", 0) * 32, "and rises 32 px above the ledge top so the hero can step off");
        assertTrue(platforms.get(0).propFloat("offNeg", 0) * 32 > 58, "further than a jump");
        var room4 = plan.rooms.get(4).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(4, room4.size(), "the stone room holds only its stone, lever, platform and exploding stump");
        assertEquals(1, room4.stream().filter(o -> "ExplosiveStump".equals(o.type)).count(), "exactly one exploding stump");
        assertEquals(1, room4.stream().filter(o -> "Stone".equals(o.type)).count(), "exactly one stone");
        assertTrue(room4.stream().filter(o -> "Stone".equals(o.type)).findFirst().orElseThrow().propBool("respawn", false), "a lost stone comes home");
        var stoneLevers = room4.stream().filter(o -> "Trigger".equals(o.type)).toList();
        assertEquals(1, stoneLevers.size(), "exactly one lever");
        assertTrue(stoneLevers.get(0).propBool("throwActivated", false), "operated by a thrown stone");
        var stonePlatforms = room4.stream().filter(o -> "Escalator".equals(o.type)).toList();
        assertEquals(1, stonePlatforms.size(), "exactly one linked moving platform, the one already taught");
        assertFalse(stonePlatforms.get(0).propBool("isVertical", true), "it crosses the chasm sideways");
        assertFalse(stonePlatforms.get(0).propBool("running", true), "and starts stopped");
        assertEquals(304, stonePlatforms.get(0).y, "flush with both lips");
        var nearFloor = plan.rooms.get(4).layer("Collisions").stream().filter(o -> o.id == 28).findFirst().orElseThrow();
        float lipNear = nearFloor.x + nearFloor.width, lipFar = stonePlatforms.get(0).x + stonePlatforms.get(0).propFloat("offPos", 0) * 32 + stonePlatforms.get(0).width;
        assertEquals(lipFar, stoneLevers.get(0).x, "the lever stands at the far lip, where the platform ends");
        assertEquals(8, stoneLevers.get(0).propFloat("throwReach", 0), "a thrown stone is caught 8 px in front of it, so a throw from the floor edge still works (D166)");
        assertEquals(112, stoneLevers.get(0).x - lipNear, "a 112 px chasm: wider than the hero's longest jump under the overhang (D166)");
        var room5 = plan.rooms.get(5).layer("SpawnPoints").stream().filter(o -> !COSMETIC.contains(o.type)).toList();
        assertEquals(3, room5.size(), "the traps room holds only its falling platform, exploding stump and the level-end checkpoint");
        assertEquals(1, room5.stream().filter(o -> "FallingPlatform".equals(o.type)).count(), "exactly one falling platform");
        assertEquals(1, room5.stream().filter(o -> "ExplosiveStump".equals(o.type)).count(), "exactly one exploding stump");
        assertTrue(room5.stream().noneMatch(o -> lessonTypes.contains(o.type)), "no lever, no mechanism in the traps room");
        // Each room: exactly one floor strip and the two side walls (lessons add their own geometry).
        for (int i = 0; i < layout.rooms.size(); i++) {
            long inRoom = plan.rooms.get(i).layer("Collisions").size();
            assertEquals(i == 3 ? 6 : i == 1 ? 4 : i == 4 ? 5 : i == 5 ? 4 : i == 0 ? 6 : 3, inRoom, "Room " + i + (i == 3 ? " is a corridor plus its ledge and the two canopy slabs the vines hang from (#550)" : i == 1 ? " is a corridor plus its ledge" : i == 0 ? " is a corridor plus the lift's step and two ledge pieces (D127)" : i == 4 ? " is two floors around a chasm plus the overhang" : i == 5 ? " is two floors around a pit" : " is an empty corridor"));
            var exit = layout.rooms.get(i).exit();
            if (exit != null) assertEquals(i == 1 ? 176 : i == 3 ? 192 : 304, exit.y + exit.height, i == 1 || i == 3 ? "Exit stands on the room's ledge" : "Exit stands on the floor line");
        }
        assertEquals(List.of(layout.rooms.size() - 1), roomsWith.apply("Checkpoint"));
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
