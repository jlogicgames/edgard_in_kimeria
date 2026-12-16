package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The forest boss's special attacks and poise (#625, D157) in the shipped arena. World Y grows downward. */
class BossSpecialsTest {
    private static final float BOSS_ROOM_X = RoomEdge.x("forest-4", "forest-boss");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, PLATFORM = 240;
    /** The hero's body: 11x22, its centre this far right of the frame's left edge and its feet this far under the top. */
    private static final float HERO_CENTRE = HeroBody.CENTRE, HERO_FEET = 48, HERO_HALF = HeroBody.HALF;
    /** The boss's body centre, right of its frame's left edge. */
    private static final float BOSS_CENTRE = 37; // the treant's body centre in its frame (D174)
    /** The centre of the lower left platform, x 224-256 of the room's map at y 240. */
    private static final float LOW_PLATFORM_X = BOSS_ROOM_X + 144;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Level level;
    private Boss boss;

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private void enter() {
        level = harness.room("forest-4", "forest-boss");
        frames(40);
        boss = level.boss();
        assertEquals(Boss.State.THRONE, boss.getState());
    }

    /** A woken, walking boss with its body centred on {@code bossX} and the hero standing at {@code heroX}, no special ready. */
    private void fight(float bossX, float heroX) {
        enter();
        place(boss.getX() + BOSS_CENTRE - 100, FLOOR);
        frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        boss.position.x = bossX - BOSS_CENTRE;
        place(heroX, FLOOR);
    }

    /** {@link #fight} with the special ready, run one frame so the boss has chosen. */
    private Boss.State chosen(float bossX, float heroX, float feet) {
        fight(bossX, heroX);
        place(heroX, feet);
        specialClock(Boss.SPECIAL_COOLDOWN);
        frames(1);
        return boss.getState();
    }

    private void place(float heroX, float feet) {
        level.player.position.set(heroX - HERO_CENTRE, feet - HERO_FEET);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    private void specialClock(float value) {
        try {
            var field = Boss.class.getDeclaredField("specialClock");
            field.setAccessible(true);
            field.setFloat(boss, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) { level.update(STEP); harness.pressed.clear(); }
    }

    private float bossX() { return boss.getX() + BOSS_CENTRE; }
    private float heroX() { return level.player.getX() + HERO_CENTRE; }
    private boolean hit() { return level.player.isGotHit(); }
    private BossAttacks attacks() { return boss.attacks(); }

    private int framesWhile(java.util.function.BooleanSupplier condition, int limit) {
        int frames = 0;
        while (condition.getAsBoolean()) {
            frames(1);
            assertTrue(++frames <= limit, "still true after " + limit + " frames, boss " + boss.getState());
        }
        return frames;
    }

    private void longerWarnings() {
        harness.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(
            new FileHandle(directory.resolve("prefs.xml").toFile()))));
        assertTrue(harness.game().trapWarnings().longer());
    }

    // ---------------------------------------------------------------- the choice

    @Test void aSpecialIsReadyThreeSecondsAfterTheWakeAndAfterTheLast() {
        harness.invulnerable = true;
        fight(BOSS_ROOM_X + 320, BOSS_ROOM_X + 200);
        Runnable hold = () -> { boss.position.x = BOSS_ROOM_X + 320 - BOSS_CENTRE; place(BOSS_ROOM_X + 220, FLOOR); }; // both held in place
        int first = framesWhile(() -> { hold.run(); return !boss.isSpecial(); }, 400);
        assertEquals(Boss.SPECIAL_COOLDOWN, first * STEP, 3 * STEP);
        framesWhile(boss::isSpecial, 300);
        int second = framesWhile(() -> { hold.run(); return !boss.isSpecial(); }, 400);
        assertEquals(Boss.SPECIAL_COOLDOWN, second * STEP, 3 * STEP);
    }

    @Test void theChoiceFollowsWhereTheHeroStands() {
        assertEquals(Boss.State.BLOW, chosen(BOSS_ROOM_X + 300, BOSS_ROOM_X + 300 - Boss.BLOW_DISTANCE + 1, FLOOR));
        assertEquals(Boss.State.ROOTS, chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - Boss.BLOW_DISTANCE - 2, FLOOR));
        assertEquals(Boss.State.ROOTS, chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - Boss.ROCKS_DISTANCE + 2, FLOOR));
        assertEquals(Boss.State.ROCKS, chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - Boss.ROCKS_DISTANCE - 2, FLOOR));
        assertEquals(Boss.State.ROCKS, chosen(LOW_PLATFORM_X + 40, LOW_PLATFORM_X, PLATFORM), "a platform calls rocks even when close");
    }

    @Test void theSameInputsGiveTheSameFight() {
        List<String> first = recordedFight(), second = recordedFight();
        assertEquals(first, second);
        assertTrue(first.stream().anyMatch(line -> line.startsWith("ROOTS") || line.startsWith("BLOW") || line.startsWith("ROCKS")));
    }

    private List<String> recordedFight() {
        harness.invulnerable = true;
        enter();
        List<String> lines = new ArrayList<>();
        harness.held.add(Input.Keys.D);
        for (int i = 0; i < 900; i++) {
            if (i == 90) harness.held.clear();
            frames(1);
            lines.add(boss.getState() + " " + boss.getX() + " " + heroX() + " " + boss.energy());
        }
        harness.held.clear();
        return lines;
    }

    @Test void aHeroInTheAirDelaysTheChoiceUntilTheLanding() {
        fight(BOSS_ROOM_X + 320, BOSS_ROOM_X + 220);
        harness.pressed.add(Input.Keys.J);
        harness.held.add(Input.Keys.J);
        frames(1);
        harness.held.clear();
        frames(5);
        assertFalse(level.player.isOnGround());
        specialClock(Boss.SPECIAL_COOLDOWN);
        while (!level.player.isOnGround()) {
            assertFalse(boss.isSpecial(), "no choice while the hero is in the air");
            frames(1);
        }
        frames(1);
        assertTrue(boss.isSpecial());
    }

    // ---------------------------------------------------------------- warnings and sounds

    private float secondsToAct(Boss.State state) {
        float distance = state == Boss.State.ROCKS ? 200 : state == Boss.State.ROOTS ? 100 : 30;
        harness.invulnerable = true;
        assertEquals(state, chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - distance, FLOOR));
        return framesWhile(() -> switch (state) {
            case ROCKS -> attacks().rockBounds(0).y == 96;
            case ROOTS -> attacks().rootTop() >= FLOOR;
            default -> boss.getState() == Boss.State.BLOW;
        }, 200) * STEP;
    }

    @Test void eachAttackWarnsForItsOwnSharedTimeAndLongerWithTheAssist() {
        assertEquals(TrapWarnings.BOSS_ROCKS_WARNING_SECONDS, secondsToAct(Boss.State.ROCKS), 2 * STEP);
        assertEquals(TrapWarnings.BOSS_ROOTS_WARNING_SECONDS, secondsToAct(Boss.State.ROOTS), 2 * STEP);
        assertEquals(TrapWarnings.BOSS_BLOW_WARNING_SECONDS, secondsToAct(Boss.State.BLOW), 2 * STEP);
        longerWarnings();
        for (Boss.State state : new Boss.State[]{Boss.State.ROCKS, Boss.State.ROOTS, Boss.State.BLOW}) {
            float seconds = secondsToAct(state);
            float base = state == Boss.State.ROCKS ? TrapWarnings.BOSS_ROCKS_WARNING_SECONDS
                : state == Boss.State.ROOTS ? TrapWarnings.BOSS_ROOTS_WARNING_SECONDS : TrapWarnings.BOSS_BLOW_WARNING_SECONDS;
            assertEquals(TrapWarnings.longestDuration(base), seconds, 2 * STEP, state.name());
        }
    }

    @Test void theBossIsBusyForTheCardsTimes() {
        float[] seconds = new float[3];
        Boss.State[] states = {Boss.State.ROCKS, Boss.State.ROOTS, Boss.State.BLOW};
        float[] distances = {200, 100, 30};
        harness.invulnerable = true;
        for (int i = 0; i < states.length; i++) {
            assertEquals(states[i], chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - distances[i], FLOOR));
            seconds[i] = framesWhile(boss::isSpecial, 300) * STEP;
            assertEquals(Boss.State.RECOVERY, boss.getState());
        }
        assertEquals(2.05f, seconds[0], 3 * STEP);
        assertEquals(0.95f, seconds[1], 3 * STEP);
        assertEquals(0.45f, seconds[2], 3 * STEP);
    }

    @Test void everyAttackIsHeardAtItsWindUpAndWhenItActsHitOrMiss() {
        harness.playSounds = true;
        harness.invulnerable = true;
        String[][] cues = {{"boss_call", "stone_impact"}, {"root_creak", "root_thrust"}, {"boss_blow_charge", "boss_blow"}};
        float[] distances = {200, 100, 30};
        int[] acts = {BossAttacks.ROCKS, 1, 1};
        for (int i = 0; i < cues.length; i++) {
            fight(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - distances[i]);
            specialClock(Boss.SPECIAL_COOLDOWN);
            harness.sounds.clear();
            frames(1);
            assertEquals(1, count(cues[i][0]), cues[i][0]);
            place(BOSS_ROOM_X + 80 + HERO_CENTRE, FLOOR); // away from everything: a miss
            framesWhile(boss::isSpecial, 300);
            assertEquals(acts[i], count(cues[i][1]), cues[i][1]);
        }
        longerWarnings();
        fight(BOSS_ROOM_X + 340, BOSS_ROOM_X + 310);
        specialClock(Boss.SPECIAL_COOLDOWN);
        harness.sounds.clear();
        frames(1);
        assertEquals(1, count("boss_blow_charge_long"));
        assertEquals(0, count("boss_blow_charge"));
    }

    private long count(String sound) { return harness.sounds.stream().filter(sound::equals).count(); }

    // ---------------------------------------------------------------- rocks

    @Test void eachRockIsAimedAtTheHeroAsItsShadowAppears() {
        harness.invulnerable = true;
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        assertEquals(1, attacks().rocksLaunched());
        assertEquals(BOSS_ROOM_X + 140, attacks().rockBounds(0).x + 8, .01f);
        int interval = Math.round(BossAttacks.ROCK_INTERVAL / STEP);
        place(BOSS_ROOM_X + 220, FLOOR);
        frames(interval + 1);
        assertEquals(2, attacks().rocksLaunched());
        assertEquals(BOSS_ROOM_X + 220, attacks().rockBounds(1).x + 8, .01f);
        place(BOSS_ROOM_X + 280, FLOOR);
        frames(interval);
        assertEquals(3, attacks().rocksLaunched());
        assertEquals(BOSS_ROOM_X + 280, attacks().rockBounds(2).x + 8, .01f);
        assertEquals(BOSS_ROOM_X + 140, attacks().rockBounds(0).x + 8, .01f, "a launched rock never moves aside");
    }

    @Test void aRockThatLandsThrowsDust() {
        harness.invulnerable = true;
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        framesWhile(() -> {
            if (attacks().rockLanded(0)) return false;
            level.fx.environment.dust().clear(); // what was thrown before the landing is not its dust
            return true;
        }, 200);
        assertTrue(level.fx.environment.dust().count() > 0);
    }

    @Test void aHeroWhoStandsStillIsHitByTheFirstRock() {
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        int frames = framesWhile(() -> !hit(), 200);
        float flight = (float) Math.sqrt(2 * (FLOOR - HERO_FEET / 2 - 96) / 900f);
        assertTrue(frames * STEP > TrapWarnings.BOSS_ROCKS_WARNING_SECONDS, "never before the warning ends");
        assertTrue(frames * STEP < TrapWarnings.BOSS_ROCKS_WARNING_SECONDS + flight + 3 * STEP);
    }

    @Test void aHeroWhoKeepsWalkingIsNeverHit() {
        chosen(BOSS_ROOM_X + 360, BOSS_ROOM_X + 180, FLOOR);
        harness.held.add(Input.Keys.A);
        framesWhile(boss::isSpecial, 300);
        assertFalse(hit());
    }

    @Test void sixteenPixelsOffTheShadowAreSafe() {
        chosen(BOSS_ROOM_X + 360, BOSS_ROOM_X + 180, FLOOR);
        int interval = Math.round(BossAttacks.ROCK_INTERVAL / STEP);
        frames(interval + 2);
        frames(interval);
        assertEquals(3, attacks().rocksLaunched());
        float last = attacks().rockBounds(2).x + 8;
        assertEquals(BOSS_ROOM_X + 180, last, .01f, "the hero has not moved: all three share a column");
        place(last - 16, FLOOR); // the 16 px rock and the 14 px body clear each other from 15 px (D166)
        framesWhile(boss::isSpecial, 300);
        assertFalse(hit());
    }

    @Test void aPlatformIsNoShelterFromARock() {
        chosen(BOSS_ROOM_X + 340, LOW_PLATFORM_X, PLATFORM);
        framesWhile(() -> !hit(), 200);
        assertTrue(level.player.getY() + HERO_FEET <= PLATFORM + 1, "hit while on the platform");
    }

    @Test void aLandedRockIsHarmlessAndThenGone() {
        harness.invulnerable = true;
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        framesWhile(() -> !attacks().rockLanded(0), 200);
        assertEquals(FLOOR, attacks().rockBounds(0).y + BossAttacks.ROCK_SIZE, .01f);
        framesWhile(boss::isSpecial, 300);
        harness.invulnerable = false;
        place(attacks().rockBounds(2).x + 8, FLOOR);
        frames(2);
        assertFalse(hit());
        framesWhile(() -> attacks().kind() != BossAttacks.Kind.NONE, 60);
    }

    // ---------------------------------------------------------------- roots

    private void rootsAt(float heroX) { assertEquals(Boss.State.ROOTS, chosen(heroX + 100, heroX, FLOOR)); }

    @Test void fiveRootsRiseRoundTheHeroAndAStandingHeroIsBitten() {
        rootsAt(BOSS_ROOM_X + 220);
        for (int i = 0; i < BossAttacks.ROOTS; i++) {
            assertTrue(attacks().rootStands(i), "root " + i);
            assertEquals(BOSS_ROOM_X + 220 + (i - 2) * BossAttacks.ROOT_SPACING, attacks().rootX(i), .01f);
        }
        int frames = framesWhile(() -> !hit(), 120);
        assertEquals(TrapWarnings.BOSS_ROOTS_WARNING_SECONDS, frames * STEP, 5 * STEP);
    }

    @Test void theGapsTheOuterSideAndAPlatformAreSafeFromTheRoots() {
        for (float safe : new float[]{BOSS_ROOM_X + 220 - 16, BOSS_ROOM_X + 220 + 16, BOSS_ROOM_X + 220 - 80}) {
            rootsAt(BOSS_ROOM_X + 220);
            place(safe, FLOOR);
            framesWhile(boss::isSpecial, 120);
            assertFalse(hit(), "x " + safe);
        }
        rootsAt(BOSS_ROOM_X + 176);
        place(LOW_PLATFORM_X, PLATFORM);
        framesWhile(boss::isSpecial, 120);
        assertFalse(hit(), "the columns stop " + (FLOOR - PLATFORM - BossAttacks.ROOT_HEIGHT) + " px under the platform");
    }

    @Test void aRootKillsExactlyItsDrawnColumn() {
        float beside = 4 + HERO_HALF;
        rootsAt(BOSS_ROOM_X + 220);
        place(BOSS_ROOM_X + 220 + beside + .5f, FLOOR);
        framesWhile(boss::isSpecial, 120);
        assertFalse(hit());
        rootsAt(BOSS_ROOM_X + 220);
        place(BOSS_ROOM_X + 220 + beside - .5f, FLOOR);
        framesWhile(() -> !hit(), 120);
    }

    // ---------------------------------------------------------------- the blow

    private void blowEnds(float heroX, float feet) {
        assertEquals(Boss.State.BLOW, chosen(BOSS_ROOM_X + 300, BOSS_ROOM_X + 270, FLOOR));
        int almost = (int) (attacks().warningSeconds() / STEP) - 2;
        place(BOSS_ROOM_X + 300 - 80, FLOOR);
        frames(almost);
        assertEquals(Boss.State.BLOW, boss.getState());
        assertFalse(hit(), "the wind-up does not harm");
        for (int i = 0; i < 4 && boss.getState() == Boss.State.BLOW; i++) {
            place(heroX, feet);
            frames(1);
        }
        assertNotEquals(Boss.State.BLOW, boss.getState());
    }

    @Test void theBlowKillsInItsDomeAndNowhereElse() {
        blowEnds(BOSS_ROOM_X + 300 - 30, FLOOR);
        assertTrue(hit());
        blowEnds(BOSS_ROOM_X + 300 - 48 - HERO_HALF + 1, FLOOR);
        assertTrue(hit(), "along the floor it reaches 48 px (the 96 x 40 dome, D174)");
        blowEnds(BOSS_ROOM_X + 300 - 48 - HERO_HALF - 1, FLOOR);
        assertFalse(hit());
        blowEnds(BOSS_ROOM_X + 300 - 20, FLOOR - 42);
        assertFalse(hit(), "a hero over its top is passed");
        blowEnds(BOSS_ROOM_X + 300 - 48, FLOOR - 30);
        assertFalse(hit(), "the box's upper corner is outside the dome");
    }

    @Test void aBlowThatMissesShakesTheScreen() {
        blowEnds(BOSS_ROOM_X + 300 - 80, FLOOR);
        assertTrue(level.fx.boss.soft().count() > 0, "the flash");
        frames(1);
        Vector2 shake = level.cameraShakeOffset(new Rectangle(BOSS_ROOM_X - 96, 0, 640, 360));
        assertNotEquals(Vector2.Zero, shake);
    }

    // ---------------------------------------------------------------- poise

    private void startSweep() {
        fight(BOSS_ROOM_X + 300, BOSS_ROOM_X + 200);
        place(BOSS_ROOM_X + 300 - HeroBody.RIGHT + 0.5f, FLOOR);
        level.player.facingRight = true;
        framesWhile(() -> boss.getState() != Boss.State.NORMAL, 3);
    }

    private float sweepElapsed() {
        try {
            var field = Boss.class.getDeclaredField("elapsed");
            field.setAccessible(true);
            return field.getFloat(boss);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    @Test void theSweepIsPoisedFromTheCrouchToTheEndOfTheStrike() {
        assertEquals(0.1556f, Boss.POISE_FROM, .0001f);
        assertEquals(0.4667f, Boss.POISE_TO, .0001f);
        startSweep();
        place(BOSS_ROOM_X + 200, FLOOR);
        framesWhile(() -> sweepElapsed() + STEP < Boss.POISE_FROM, 20);
        assertFalse(boss.isPoised());
        boss.collidedWithActor(true);
        assertEquals(Boss.State.HURT, boss.getState(), "the first pose can still be interrupted");

        for (float at : new float[]{Boss.POISE_FROM, (Boss.POISE_FROM + Boss.POISE_TO) / 2, Boss.POISE_TO - 1.5f * STEP}) {
            startSweep();
            place(BOSS_ROOM_X + 200, FLOOR);
            framesWhile(() -> sweepElapsed() < at, 40);
            assertTrue(boss.isPoised(), "at " + sweepElapsed());
            boss.collidedWithActor(true);
            assertEquals(Boss.State.NORMAL, boss.getState());
            assertEquals(11, boss.energy(), "the hit lands");
            assertTrue(boss.rejectsHits());
            boss.collidedWithActor(true);
            boss.hitByFireball();
            assertEquals(11, boss.energy(), "only one hit in a poise window");
        }

        startSweep();
        place(BOSS_ROOM_X + 200, FLOOR);
        framesWhile(() -> sweepElapsed() < Boss.POISE_TO, 40);
        assertFalse(boss.isPoised());
        boss.collidedWithActor(true);
        assertEquals(Boss.State.HURT, boss.getState(), "the recovery after the strike can be interrupted");
    }

    /** The frames of the wind-up (#729, D169): a swing started on one frame strikes this many frames later. */
    private static final int WINDUP_FRAMES = Math.round(Player.ATTACK_WINDUP_SECONDS / STEP);

    /** A swing started as the sweep begins lands in the poise, before the axe: the energy goes, the sweep goes on and hits. */
    @Test void swingingIntoTheCommittedSweepCostsAHit() {
        startSweep();
        harness.pressed.add(Input.Keys.K);
        frames(WINDUP_FRAMES);
        assertEquals(12, boss.energy(), "nothing in the wind-up");
        assertFalse(hit());
        frames(1);
        assertTrue(boss.isPoised(), "at " + sweepElapsed());
        assertEquals(11, boss.energy());
        assertEquals(Boss.State.NORMAL, boss.getState());
        framesWhile(() -> !hit(), 20);
    }

    /** D169: swung once the sweep is committed, the axe lands while the blade is still winding up. */
    @Test void aSwingStartedInTheCommittedSweepIsStruckDownBeforeItsBladeIsOut() {
        startSweep();
        framesWhile(() -> sweepElapsed() < Boss.POISE_FROM, 20);
        harness.pressed.add(Input.Keys.K);
        framesWhile(() -> !hit(), WINDUP_FRAMES);
        frames(30);
        assertEquals(12, boss.energy());
    }

    @Test void everySpecialTakesOneHitAndGoesOn() {
        float[] distances = {200, 100, 30};
        Boss.State[] states = {Boss.State.ROCKS, Boss.State.ROOTS, Boss.State.BLOW};
        harness.invulnerable = true;
        for (int i = 0; i < states.length; i++) {
            assertEquals(states[i], chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - distances[i], FLOOR));
            assertTrue(boss.isPoised());
            boss.hitByFireball();
            assertEquals(10, boss.energy(), states[i].name());
            assertEquals(states[i], boss.getState(), "no recoil, no counter");
            boss.collidedWithActor(true);
            boss.hitByFireball();
            assertEquals(10, boss.energy(), "later hits are rejected");
            framesWhile(boss::isSpecial, 300);
            assertFalse(boss.rejectsHits());
        }
    }

    @Test void aRejectedFireballShowsTheLightBurst() {
        assertEquals(Boss.State.ROOTS, chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 240, FLOOR));
        boss.hitByFireball();
        Rectangle body = boss.hitboxBounds();
        Fireball second = harness.fireball(level, body.x - Fireball.BODY_SIZE, body.y, true);
        level.objects.add(second);
        second.update(STEP);
        assertTrue(second.isRemoved());
        assertEquals(10, boss.energy());
    }

    @Test void aLethalSwingIntoTheCommittedSweepWins() {
        startSweep();
        energy(1);
        harness.pressed.add(Input.Keys.K);
        frames(1 + WINDUP_FRAMES);
        assertTrue(boss.isDefeated());
        frames(30);
        assertFalse(hit());
    }

    private void energy(int value) {
        try {
            var field = Boss.class.getDeclaredField("energy");
            field.setAccessible(true);
            field.setInt(boss, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    // ---------------------------------------------------------------- the end of an attack

    @Test void theBossesDefeatRemovesEveryAttack() {
        float[] distances = {200, 100, 30};
        for (float distance : distances) {
            chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 340 - distance, FLOOR);
            energy(1);
            boss.collidedWithActor(true);
            assertTrue(boss.isDefeated());
            assertEquals(BossAttacks.Kind.NONE, attacks().kind());
            frames(150);
            assertFalse(hit());
        }
    }

    /** A root bites with its first pixel: it then rises, so the death is seen to have a cause (D5), and nothing new comes. */
    @Test void theAttackThatKillsPlaysOnAndNoNewRockFollows() {
        rootsAt(BOSS_ROOM_X + 220);
        framesWhile(() -> !hit(), 120);
        float biting = attacks().rootTop();
        float highest = biting;
        for (int i = 0; i < 61; i++) { // the column and its spent frame last 1.0 s after the bite: 60 frames and the one that ends it
            frames(1);
            highest = Math.min(highest, attacks().rootTop());
        }
        assertEquals(FLOOR - BossAttacks.ROOT_HEIGHT, highest, .01f, "bit at " + biting + ", then rose to its full height");
        assertEquals(BossAttacks.Kind.NONE, attacks().kind());

        // Abandoned after the first shadow only: that rock still lands, and the other two never come.
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        frames(12);
        assertEquals(1, attacks().rocksLaunched());
        boss.abandonAttack();
        int interval = Math.round(BossAttacks.ROCK_INTERVAL / STEP);
        frames(2 * interval);
        assertEquals(1, attacks().rocksLaunched(), "no further rock is thrown");
        framesWhile(() -> !attacks().rockLanded(0), 200);
        framesWhile(() -> attacks().kind() != BossAttacks.Kind.NONE, 60);
        assertFalse(hit(), "an abandoned attack harms nobody");
    }

    @Test void aBlowUnderWayStillGoesOffHarmlesslyAfterTheHeroFalls() {
        harness.playSounds = true;
        assertEquals(Boss.State.BLOW, chosen(BOSS_ROOM_X + 300, BOSS_ROOM_X + 270, FLOOR));
        boss.abandonAttack();
        harness.sounds.clear();
        framesWhile(() -> attacks().kind() != BossAttacks.Kind.NONE, 120);
        assertEquals(1, count("boss_blow"));
        assertTrue(level.fx.boss.soft().count() > 0, "the flash");
        assertFalse(hit());
    }

    @Test void aDeathResetsTheBossAndItsAttacks() {
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 140, FLOOR);
        framesWhile(() -> !hit(), 200);
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        Boss rebuilt = level.boss();
        assertNotSame(boss, rebuilt);
        assertEquals(Boss.State.THRONE, rebuilt.getState());
        assertEquals(Boss.MAX_ENERGY, rebuilt.energy());
        assertEquals(BossAttacks.Kind.NONE, rebuilt.attacks().kind());
        assertFalse(rebuilt.specialReady());
        assertEquals(0, level.fx.boss.hard().count());
        boss = rebuilt;
        frames(600);
        assertEquals(Boss.State.THRONE, boss.getState(), "a respawned hero meets a sleeping boss");
        assertFalse(hit());
    }

    // ---------------------------------------------------------------- the protected spans (D59)

    @Test void theShippedArenaKeepsTheEntranceAndTheExit() {
        enter();
        BossArena arena = attacks().arena();
        assertEquals(FLOOR, arena.floor());
        assertEquals(BOSS_ROOM_X + 16, arena.left());
        assertEquals(BOSS_ROOM_X + 432, arena.right());
        assertEquals(BOSS_ROOM_X + 80, arena.entranceLeft());
        assertEquals(BOSS_ROOM_X + 128, arena.entranceRight());
        assertEquals(BOSS_ROOM_X + 408, arena.exitLeft());
        assertEquals(BOSS_ROOM_X + 432, arena.exitRight());
        assertEquals(96, arena.ceilingOver(BOSS_ROOM_X + 140, BOSS_ROOM_X + 156));
    }

    /** Every lethal area of rocks and roots, with the hero at every 4 px of the arena, on the floor. */
    @Test void noRockOrRootEverOverlapsAProtectedSpan() {
        harness.invulnerable = true;
        enter();
        BossArena arena = attacks().arena();
        for (float x = arena.left() + HERO_HALF; x <= arena.right() - HERO_HALF; x += 4) {
            for (BossAttacks.Kind kind : new BossAttacks.Kind[]{BossAttacks.Kind.ROCKS, BossAttacks.Kind.ROOTS}) {
                if (!attacks().start(kind, x, BOSS_ROOM_X + 340)) continue;
                if (kind == BossAttacks.Kind.ROCKS) {
                    Rectangle rock = attacks().rockBounds(0);
                    assertOutside(arena, rock.x, rock.x + rock.width, "rock for a hero at " + x);
                } else for (int i = 0; i < BossAttacks.ROOTS; i++) {
                    if (attacks().rootStands(i))
                        assertOutside(arena, attacks().rootX(i) - 4, attacks().rootX(i) + 4, "root for a hero at " + x);
                }
            }
        }
    }

    private static void assertOutside(BossArena arena, float from, float to, String what) {
        assertTrue(from >= arena.left() && to <= arena.right(), what + " leaves the arena");
        assertFalse(from < arena.entranceRight() && to > arena.entranceLeft(), what + " covers the entrance");
        assertFalse(from < arena.exitRight() && to > arena.exitLeft(), what + " covers the exit");
    }

    @Test void aRockForAHeroAtTheEntranceFallsBesideIt() {
        harness.invulnerable = true;
        chosen(BOSS_ROOM_X + 340, BOSS_ROOM_X + 100, FLOOR);
        assertEquals(BOSS_ROOM_X + 72, attacks().rockBounds(0).x + 8, .01f);
    }

    @Test void noBlowStartsOverAProtectedSpanAndTheSpecialStaysReady() {
        for (float bossX : new float[]{BOSS_ROOM_X + 128 + 47, BOSS_ROOM_X + 408 - 47}) {  // the dome is 96 px wide (D174)
            float heroX = bossX < BOSS_ROOM_X + 240 ? bossX + 30 : bossX - 30;
            assertNotEquals(Boss.State.BLOW, chosen(bossX, heroX, FLOOR), "boss at " + bossX);
            assertTrue(boss.specialReady());
        }
        assertEquals(Boss.State.BLOW, chosen(BOSS_ROOM_X + 128 + 48, BOSS_ROOM_X + 128 + 78, FLOOR));
        assertEquals(Boss.State.BLOW, chosen(BOSS_ROOM_X + 408 - 48, BOSS_ROOM_X + 408 - 78, FLOOR));
    }

    @Test void aBadArenaFailsTheLoad() {
        Rectangle room = new Rectangle(0, 0, 448, 368);
        assertDoesNotThrow(() -> BossArena.of(room, FLOOR, 80, 48, 408, 24, List.of(block(0, FLOOR, 448, 64, ""))));
        assertThrows(IllegalArgumentException.class,
            () -> BossArena.of(room, FLOOR, 80, 48, 408, 24, List.of(block(0, FLOOR, 200, 64, ""), block(232, FLOOR, 216, 64, ""))));
        assertThrows(IllegalArgumentException.class,
            () -> BossArena.of(room, FLOOR, 80, 48, 408, 24, List.of(block(0, FLOOR, 448, 64, ""), block(200, 280, 32, 24, ""))));
        assertThrows(IllegalArgumentException.class,
            () -> BossArena.of(room, FLOOR, 80, 48, 200, 24, List.of(block(0, FLOOR, 448, 64, ""))));
    }

    @Test void aCeilingReachingIntoTheRoomFromAboveStillBoundsTheRocks() {
        Rectangle room = new Rectangle(0, 0, 448, 368);
        BossArena arena = BossArena.of(room, FLOOR, 80, 48, 408, 24,
            List.of(block(0, FLOOR, 448, 64, ""), block(100, -16, 64, 112, "")));
        assertEquals(96, arena.ceilingOver(120, 136));
        assertEquals(0, arena.ceilingOver(300, 316));
    }

    private static TiledObject block(float x, float y, float width, float height, String type) {
        TiledObject o = new TiledObject();
        o.x = x;
        o.y = y;
        o.width = width;
        o.height = height;
        o.type = type;
        return o;
    }
}
