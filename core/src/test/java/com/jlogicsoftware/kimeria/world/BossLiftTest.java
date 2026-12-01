package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest boss's platform lift (#699, D174) in the shipped arena: when it comes, its wind-up, the rise, the hold and the
 * descent, its sound, shake and grit, a hero carried up, platforms out of reach from the floor, and the reset. World Y grows
 * downward: a raised platform has a smaller Y.
 */
class BossLiftTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304;
    private static final float HERO_CENTRE = HeroBody.CENTRE, HERO_FEET = 48;
    private static final float BOSS_CENTRE = 37;
    /** The four platforms' tops at rest (ids 100-103), left to right, and the lower left one's centre. */
    private static final float[] REST_TOPS = {240, 208, 208, 240};
    private static final float LOW_PLATFORM_X = 2704;
    /** A jump reaches about 72 px over the feet (D166); the lowest raised platform is 96 px over the floor. */
    private static final float JUMP_REACH = 72;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Level level;
    private Boss boss;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.playSounds = true;
    }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** A woken, walking boss centred on {@code bossX}, the hero on the floor at {@code heroX}, nothing ready. */
    private void fight(float bossX, float heroX) {
        level = harness.room("forest-2", "forest-boss");
        frames(40);
        boss = level.boss();
        assertEquals(Boss.State.THRONE, boss.getState());
        place(boss.getX() + BOSS_CENTRE - 100, FLOOR);
        frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        boss.position.x = bossX - BOSS_CENTRE;
        place(heroX, FLOOR);
    }

    /** {@link #fight} with the lift and the shared special clock run, one frame on. */
    private Boss.State ready(float bossX, float heroX, float feet) {
        fight(bossX, heroX);
        place(heroX, feet);
        clock("liftClock", Boss.LIFT_COOLDOWN);
        clock("specialClock", Boss.SPECIAL_COOLDOWN);
        frames(1);
        return boss.getState();
    }

    private void place(float heroX, float feet) {
        level.player.position.set(heroX - HERO_CENTRE, feet - HERO_FEET);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    private void clock(String name, float value) {
        try {
            var field = Boss.class.getDeclaredField(name);
            field.setAccessible(true);
            field.setFloat(boss, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) { level.update(STEP); harness.pressed.clear(); }
    }

    private BossLift lift(int i) { return level.bossLifts().get(i); }
    private float heroFeet() { return level.player.getY() + HERO_FEET; }
    private int seconds(float s) { return Math.round(s / STEP); }

    private void assertTops(float rise) {
        for (int i = 0; i < REST_TOPS.length; i++) assertEquals(REST_TOPS[i] - rise, lift(i).getY(), .01f, "platform " + i);
    }

    @Test void theRoomHasFourLiftsAtTheOldPlatformsPlaces() {
        fight(2880, 2760);
        assertEquals(4, level.bossLifts().size());
        float[] xs = {2688, 2752, 2832, 2896};
        for (int i = 0; i < 4; i++) assertEquals(xs[i], lift(i).getX(), .01f);
        assertTops(0);
        assertTrue(level.bossLiftsAtRest());
    }

    @Test void aReadyLiftComesFirstWhenTheHeroStandsOnTheFloor() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR), "before the roots that place would choose");
        assertTrue(harness.sounds.contains("boss_lift_call"));
        assertEquals(0, boss.placeSpecials(), "the lift is not counted in the place-chosen cycle (#713)");
        assertTrue(boss.isSpecial() && boss.isPoised());
    }

    @Test void aHeroOnAPlatformCallsTheRocksNotTheLift() {
        harness.invulnerable = true;
        assertEquals(Boss.State.ROCKS, ready(2880, LOW_PLATFORM_X, REST_TOPS[0]));
        assertEquals(1, boss.placeSpecials());
    }

    @Test void theLiftWaitsForItsOwnClock() {
        harness.invulnerable = true;
        fight(2880, 2760);
        clock("liftClock", Boss.LIFT_COOLDOWN - .5f);
        clock("specialClock", Boss.SPECIAL_COOLDOWN);
        frames(1);
        assertEquals(Boss.State.ROOTS, boss.getState(), "the lift is not ready yet: the place chooses");
    }

    @Test void theWindUpThenTheRiseHoldAndDescentKeepTheCardsTimes() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS) - 2);
        assertTops(0);
        assertTrue(harness.loops.isEmpty(), "nothing moves during the wind-up");
        frames(3); // one frame of slack for the clock's float sum
        assertTrue(lift(0).isRaised(), "the platforms start up as the wind-up ends");
        assertTrue(harness.loops.contains("wall_rumble"));
        assertTrue(harness.sounds.contains("grit_fall"));
        assertTrue(level.fx().shake().running());
        frames(seconds(BossLift.MOVE_SECONDS) + 1);
        assertTops(BossLift.RISE_PX);
        assertTrue(level.bossLiftsFullyRaised());
        frames(2);
        assertFalse(harness.loops.contains("wall_rumble"), "the rumble lasts the move");
        assertEquals(Boss.State.RECOVERY, boss.getState(), "the boss fights on while they are up");
        frames(seconds(Boss.LIFT_HOLD) - 6);
        assertTops(BossLift.RISE_PX);
        frames(7);
        assertFalse(lift(0).isRaised(), "they come down after the hold");
        assertTrue(harness.loops.contains("wall_rumble"), "heard on the way down too");
        assertTrue(level.fx().shake().running());
        frames(seconds(BossLift.MOVE_SECONDS) + 1);
        assertTops(0);
        assertTrue(level.bossLiftsAtRest());
    }

    @Test void theAssistDoublesTheWindUpOnly() {
        harness.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(
            new FileHandle(directory.resolve("prefs.xml").toFile()))));
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(2 * TrapWarnings.BOSS_LIFT_WARNING_SECONDS) - 2);
        assertFalse(lift(0).isRaised());
        frames(3);
        assertTrue(lift(0).isRaised());
        frames(seconds(BossLift.MOVE_SECONDS) + 1);
        assertTops(BossLift.RISE_PX);
    }

    @Test void noLiftStartsWhileThePlatformsAreUpAndItsClockRunsOnlyAtRest() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS + BossLift.MOVE_SECONDS) + 2);
        assertFalse(boss.liftReady());
        clock("liftClock", Boss.LIFT_COOLDOWN);
        clock("specialClock", Boss.SPECIAL_COOLDOWN);
        place(2760, FLOOR);
        frames(1);
        assertNotEquals(Boss.State.LIFT, boss.getState(), "never while they are up");
    }

    @Test void aRaisedPlatformIsOutOfReachFromTheFloorAndAtRestItIsNot() {
        harness.invulnerable = true;
        assertTrue(REST_TOPS[0] - BossLift.RISE_PX < FLOOR - JUMP_REACH, "the lowest raised top is higher than a jump");
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS + BossLift.MOVE_SECONDS) + 2);
        place(LOW_PLATFORM_X, FLOOR);
        float highest = FLOOR;
        for (int frame = 0; frame < 60; frame++) {
            harness.held.add(Input.Keys.SPACE);
            if (frame == 0) harness.pressed.add(Input.Keys.SPACE);
            frames(1);
            highest = Math.min(highest, heroFeet());
        }
        harness.held.clear();
        frames(60);
        assertEquals(FLOOR, heroFeet(), .5f, "back on the floor, never on the raised platform");
        assertTrue(highest > lift(0).getY(), "the feet never rose to its top: " + highest);
    }

    @Test void aHeroOnARisingPlatformIsCarriedUp() {
        harness.invulnerable = true;
        fight(2880, 2760);
        clock("liftClock", Boss.LIFT_COOLDOWN);
        clock("specialClock", Boss.SPECIAL_COOLDOWN);
        frames(1);
        assertEquals(Boss.State.LIFT, boss.getState());
        place(LOW_PLATFORM_X, REST_TOPS[0]);
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS + BossLift.MOVE_SECONDS) + 4);
        assertEquals(REST_TOPS[0] - BossLift.RISE_PX, heroFeet(), .5f, "standing on the raised platform");
        assertTrue(level.player.isOnGround());
    }

    @Test void aRetryAfterADeathFindsThePlatformsAtRestAndTheRumbleStopped() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS) + 5);
        assertTrue(harness.loops.contains("wall_rumble"));
        level.clearCameraEffects();
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        assertFalse(harness.loops.contains("wall_rumble"));
        assertEquals(4, level.bossLifts().size());
        assertTops(0);
        assertTrue(level.bossLiftsAtRest());
    }

    @Test void theBossesDefeatBringsRaisedPlatformsDown() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS + BossLift.MOVE_SECONDS) + 2);
        assertTrue(level.bossLiftsFullyRaised());
        try {
            var energy = Boss.class.getDeclaredField("energy");
            energy.setAccessible(true);
            energy.setInt(boss, 1);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        boss.collidedWithActor(true); // the last sword hit
        assertTrue(boss.isDefeated());
        assertFalse(lift(0).isRaised());
        frames(seconds(BossLift.MOVE_SECONDS) + 1);
        assertTops(0);
    }

    @Test void theLiftTakesOneHitAndGoesOn() {
        harness.invulnerable = true;
        assertEquals(Boss.State.LIFT, ready(2880, 2760, FLOOR));
        boss.hitByFireball();
        assertEquals(Boss.MAX_ENERGY - 2, boss.energy());
        assertEquals(Boss.State.LIFT, boss.getState(), "no recoil, no counter");
        boss.hitByFireball();
        assertEquals(Boss.MAX_ENERGY - 2, boss.energy(), "only one hit per attack");
        frames(seconds(TrapWarnings.BOSS_LIFT_WARNING_SECONDS) + 1);
        assertTrue(lift(0).isRaised(), "the lift goes on");
    }
}
