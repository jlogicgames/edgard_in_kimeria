package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.BuiltLevels;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.objects.OwlBough;
import com.jlogicsoftware.kimeria.entity.objects.PerchBough;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.jlogicsoftware.kimeria.world.RoomChecksTest.object;
import static com.jlogicsoftware.kimeria.world.RoomChecksTest.with;
import static org.junit.jupiter.api.Assertions.*;

/** How {@link Spawner} fills a room and {@link RoomMemory} gives it back (#977): the order of what is made, what is not made again, and what a thing keeps. */
class RoomFillTest {
    private static final int MOB = 7;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    private Player hero() { return new Player(harness.assets(), harness.game(), 0, 0); }

    /** The tested room of {@link RoomChecksTest} with {@code objects}, entered from the one before it. */
    private Level room(String... objects) throws IOException {
        Level level = RoomChecksTest.load(harness, directory, with("SpawnPoints", objects));
        level.enterNextRoom(hero());
        assertEquals("tested", level.currentRoomName());
        return level;
    }

    /** The room left and entered again, as the hero left it. */
    private void leaveAndComeBack(Level level) {
        level.memory.secure(level.player);
        level.resetCurrentRoom(hero());
    }

    private static <T> T only(Level level, Class<T> type) {
        List<T> found = level.objects.stream().filter(type::isInstance).map(type::cast).toList();
        assertEquals(1, found.size(), type.getSimpleName());
        return found.get(0);
    }

    /** A falling hero lands on the first support he meets in the list: the ladder's top goes in front of what stands there already. */
    @Test void aLaddersTopIsTheFirstSupportAfterAWallListedBeforeIt() throws IOException {
        Level level = room(object(4, "gate", "Actionable", 400, 208, 16, 112, "type", "Wall"), object(5, "way", "Ladder", 300, 192, 16, 128));
        assertSame(level.ground.ladders.get(0).topSupport(), level.ground.collisionBlocks.get(0));
        assertSame(only(level, Wall.class), level.ground.collisionBlocks.get(1));
    }

    /** The levers are drawn over all the map holds, in its order. */
    @Test void theLeversComeAfterEverythingElseInTheOrderOfTheMap() throws IOException {
        Level level = room(object(2, "gate", "Trigger", 240, 304, 16, 16), object(3, "fire", "Trigger", 280, 304, 16, 16),
            object(4, "gate", "Actionable", 400, 208, 16, 112, "type", "Wall"), object(5, "fire", "Actionable", 300, 288, 16, 16, "type", "Torch"));
        int count = level.objects.size();
        assertEquals(List.of(2, 3), level.objects.subList(count - 2, count).stream().map(o -> ((Lever) o).trigger.id).toList());
        assertEquals(2, level.objects.stream().filter(Lever.class::isInstance).count());
    }

    @Test void anArtifactTheHeroOwnsIsNotMadeAgainAndACoinIs() throws IOException {
        harness.game().artifacts().collect("checked", new RoomObject("tested", 2), ItemType.BAT);
        harness.game().artifacts().keepRoom();
        Level level = room(object(2, "Bat", "Collectable", 240, 288, 16, 16), object(3, "Coin", "Collectable", 280, 288, 16, 16));
        assertEquals(280, only(level, Collectable.class).position.x, 0f);
    }

    @Test void aWallHalfWayUpGoesOnUpAfterAReturn() throws IOException {
        Level level = room(object(4, "gate", "Actionable", 400, 208, 16, 112, "type", "Wall", "movement", "vertical"));
        Wall wall = only(level, Wall.class);
        wall.performAction();
        wall.update(wall.moveDurationSeconds() / 2);
        leaveAndComeBack(level);
        Wall back = only(level, Wall.class);
        assertNotSame(wall, back);
        assertTrue(back.isRaised());
        assertEquals(152, back.getY(), .01f);
        back.update(back.moveDurationSeconds());
        assertEquals(96, back.getY(), .01f);
    }

    /** Nothing may stand on it, be stopped by it or light it up again. */
    @Test void aWallThatWasOpenedLeavesTheSolids() throws IOException {
        Level level = room(object(4, "gate", "Actionable", 400, 208, 16, 112, "type", "Wall"));
        Wall wall = only(level, Wall.class);
        assertTrue(level.ground.collisionBlocks.contains(wall));
        wall.performAction();
        level.update(HeadlessLevelHarness.STEP);
        assertFalse(level.ground.collisionBlocks.contains(wall));
    }

    /** Each room's own entrance, not the first one's: the side room's is at 100, the others' at 32. */
    @Test void aThingIsPutDownAtTheEntranceOfTheRoomBeingPlayed() throws IOException {
        Level level = room();
        assertEquals(32, level.ground.findSafeCarryablePlacement(12, level.player.size).x, .01f);
        level.memory.room = 3;
        level.resetCurrentRoom(hero());
        assertTrue(level.inSideRoom());
        assertEquals(100, level.ground.findSafeCarryablePlacement(12, level.player.size).x, .01f);
    }

    /** A stone that is still in the air when he dies does no more harm (D106, D119). */
    @Test void aStoneInFlightKillsNothingOnceTheHeroIsDead() throws IOException {
        for (boolean dead : new boolean[]{false, true}) {
            Level level = room(object(2, "Stone", 240, 308, 12, 12), object(MOB, "RedMob", 400, 288, 32, 32, "offNeg", "2", "offPos", "2"));
            RedMob mob = only(level, RedMob.class);
            Carryable stone = only(level, Carryable.class);
            Rectangle body = mob.hitboxBounds();
            stone.restore(new Carryable.Snapshot(body.x + body.width / 2 - 6, body.y + body.height / 2 - 6, 60, 0, true, false));
            if (dead) level.player.collidedWithActor(false);
            assertEquals(dead, !level.player.canFight());
            stone.update(HeadlessLevelHarness.STEP);
            assertEquals(!dead, mob.isDefeated(), "the hero dead: " + dead);
        }
    }

    @Test void aTorchThatWasTakenAwayStaysAway() throws IOException {
        Level level = room(object(2, "", "Torch", 300, 288, 16, 16));
        Torch torch = only(level, Torch.class);
        torch.removeFromParent();
        leaveAndComeBack(level);
        assertTrue(level.objects.stream().noneMatch(Torch.class::isInstance));
    }

    /** What stands in the room beside its monsters, in the order it is drawn. */
    private static List<String> scene(Level level) {
        return level.objects.stream().filter(o -> !(o instanceof Enemy<?>)).map(o -> o.getClass().getSimpleName()).toList();
    }

    /**
     * #1098: the bough of an owl or a magpie was made with the bird, so it was gone when the room gave the bird back. Every room and cave of every level, entered
     * again with its monsters alive and dead, and on Continue: nothing but the monsters depends on what became of them, and a bough lies right behind its bird.
     */
    @Test void aRoomEnteredAgainHasAllItHadWhateverBecameOfItsMonsters() {
        int boughs = 0, rooms = 0;
        for (String name : BuiltLevels.names()) {
            Level level = harness.roomOf(name, 0), continued = harness.roomOf(name, 0);
            for (int room = 0; room < level.roomCount(); room++) {
                level.memory.room = room;
                level.resetCurrentRoom(hero());
                String where = level.currentRoomName();
                List<String> first = scene(level);
                boughs += birdsOnBoughs(level, where);
                rooms++;

                level.memory.secure(level.player);
                Set<Integer> monsters = Set.copyOf(level.memory.enemies.keySet());
                level.activateRoom(room, hero(), true);
                assertEquals(monsters, level.memory.enemies.keySet(), where + ": every monster is given back");
                assertEquals(first, scene(level), where + " with its monsters alive");
                birdsOnBoughs(level, where + " come back to");

                Set<RoomObject> dead = new HashSet<>();
                for (int id : monsters) dead.add(new RoomObject(where, id));
                continued.memory.restore(new RoomSave(name, where, 0, 0, 0, 0, false, false, Set.of(), dead, List.of()));
                continued.memory.room = room;
                continued.resetCurrentRoom(hero());
                assertTrue(continued.memory.enemies.isEmpty(), where + ": all of them are dead");
                assertEquals(first, scene(continued), where + " with its monsters dead");
            }
        }
        assertTrue(rooms > 60, "only " + rooms + " rooms were entered");
        assertTrue(boughs > 12, "only " + boughs + " boughs were met");
    }

    /** How many birds sit on a bough, each straight in front of its own. An owl on a rock perch has none (D209). */
    private static int birdsOnBoughs(Level level, String where) {
        int found = 0;
        for (int i = 0; i < level.objects.size(); i++) {
            if (!(level.objects.get(i) instanceof PerchBough)) continue;
            WorldObject bird = level.objects.get(i + 1);
            assertTrue(bird instanceof Owl || bird instanceof Magpie, where + ": " + bird.getClass().getSimpleName() + " is drawn after a bough");
            found++;
        }
        return found;
    }

    /** The author's way (PLAYTEST_9 F3): into the cave of forest-roots and out again, the owl alive, then killed before the trip. */
    @Test void theOwlsBoughIsThereWhenTheHeroComesOutOfTheCave() {
        for (boolean killed : new boolean[]{false, true}) {
            Level level = harness.room("forest-4", "forest-roots");
            if (killed) { only(level, Owl.class).hitByFire(); assertTrue(only(level, Owl.class).isDefeated()); }
            only(level, OwlBough.class);
            Rectangle portal = level.roomLayout.decoyIn(level.memory.room).rect();
            level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
            level.beginLeaving();
            level.enterNextRoom(hero());
            assertEquals("forest-roots-cave", level.currentRoomName());
            level.enterNextRoom(hero());
            assertEquals("forest-roots", level.currentRoomName());
            only(level, OwlBough.class);
            assertEquals(killed ? 0 : 1, level.objects.stream().filter(Owl.class::isInstance).count());
        }
    }

    /** Its fight starts over on every entry, so the room must not give the old one back. */
    @Test void theBossIsNoMonsterOfTheRoomsMemory() {
        Level level = harness.room("forest-4", "forest-boss");
        Boss boss = level.boss();
        assertFalse(level.memory.enemies.containsValue(boss));
        leaveAndComeBack(level);
        assertNotSame(boss, level.boss());
        assertSame(level.boss(), only(level, Boss.class));
    }

    @Test void aMobWithoutARhythmTakesItsObjectId() throws IOException {
        RedMob own = only(room(object(MOB, "RedMob", 400, 288, 32, 32, "offNeg", "2", "offPos", "2")), RedMob.class);
        RedMob given = only(room(object(MOB, "RedMob", 400, 288, 32, 32, "offNeg", "2", "offPos", "2", "rhythm", "19")), RedMob.class);
        RedMob same = new RedMob(harness.assets(), harness.game(), 400, 288, 32, 32, 2, 2);
        same.setRhythmSeed(MOB);
        assertArrayEquals(rhythm(same), rhythm(own));
        same.setRhythmSeed(19);
        assertArrayEquals(rhythm(same), rhythm(given));
    }

    private static float[] rhythm(WalkingMob mob) {
        float[] walks = new float[WalkingMob.BEATS];
        for (int i = 0; i < walks.length; i++) walks[i] = mob.beatWalkSeconds(i);
        return walks;
    }

    /** What the hero carries belongs to the room: it waits near the entrance, not where his hand was at the cave's portal. */
    @Test void theHeroPutsDownWhatHeCarriesBeforeASideTrip() throws Exception {
        Level level = room(object(2, "Stone", 240, 308, 12, 12));
        Player before = level.player;
        Carryable stone = only(level, Carryable.class);
        stone.pickUp(before);
        var carried = Player.class.getDeclaredField("carried");
        carried.setAccessible(true);
        carried.set(before, stone);
        Rectangle portal = level.roomLayout.decoyIn(level.memory.room).rect();
        before.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        assertTrue(level.atDecoy());
        level.beginLeaving();
        level.enterNextRoom(hero());
        assertNull(before.carriedObject());
        assertTrue(level.inSideRoom());
        level.enterNextRoom(hero());
        WorldObject back = only(level, Carryable.class);
        assertEquals(32, ((Carryable) back).getX(), Player.BOX_SIZE);
        assertEquals(308, ((Carryable) back).getY(), .01f);
    }
}
