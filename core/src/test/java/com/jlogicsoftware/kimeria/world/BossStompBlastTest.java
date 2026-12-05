package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;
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
 * The boss's head-stomp blast (D204) in the shipped arena, with the real hero physics: the stomp counter and each way it resets,
 * the tell, the trigger on the fall after the third stomp, the zone, the escape by steering away, the assist, the protected
 * spans and the states that never blast. World Y grows downward.
 */
class BossStompBlastTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304;
    /** The body is 24 x 46: its head's top is this far over the floor, and its centre is at {@code BOSS_CENTRE} from the frame's left. */
    private static final float BODY_HEIGHT = 46, HEAD = FLOOR - BODY_HEIGHT, BODY_HALF = 12, BOSS_CENTRE = 37;
    /**
     * The arena's clear ground is 2688 to 2968 (the entrance's frame ends at 2688, the exit's place starts at 2968): a boss at
     * {@code MIDDLE} has all of the blast's zone on it. The four lifts at rest (x 2688, 2752, 2832 and 2896, 32 wide) are platforms the
     * hero can land on; {@code EDGE} is the gap right of the last one, where he can steer right onto open floor, and 12 px from the
     * exit's span, so its zone is cut off there.
     */
    private static final float MIDDLE = 2880, EDGE = 2948, EXIT_SPAN = 2968;
    private static final float HERO_CENTRE = HeroBody.CENTRE, HERO_FEET = HeroBody.FEET;
    /** The hero starts a fall this far over the head's top. */
    private static final float DROP = 60;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Level level;
    private Boss boss;

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** A woken, walking boss with its body centre at {@code bossX}; the hero stands on the floor 100 px to its left. */
    private void fight(float bossX) {
        level = harness.room("forest-2", "forest-boss");
        frames(40);
        boss = level.boss();
        place(boss.getX() + BOSS_CENTRE - 100, FLOOR);
        frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        boss.position.x = bossX - BOSS_CENTRE;
        place(bossX - 100, FLOOR);
        frames(1);
    }

    private void place(float heroX, float feet) {
        level.player.position.set(heroX - HERO_CENTRE, feet - HERO_FEET);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    /** The hero in the air over {@code heroX}, {@code over} px above the head's top, at rest. */
    private void airborne(float heroX, float over) {
        level.player.position.set(heroX - HERO_CENTRE, HEAD - over - HERO_FEET);
        level.player.velocity.setZero();
        level.player.setOnGround(false);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) { level.update(STEP); harness.pressed.clear(); }
    }

    private float feet() { return level.player.position.y + HERO_FEET; }
    private float heroX() { return level.player.position.x + HERO_CENTRE; }
    private float bossX() { return boss.getX() + BOSS_CENTRE; }
    private boolean hit() { return level.player.isGotHit(); }
    private BossAttacks attacks() { return boss.attacks(); }
    private long count(String sound) { return harness.sounds.stream().filter(sound::equals).count(); }

    /** Runs frames until {@code condition} holds; fails past {@code limit}. Returns the frames run. */
    private int until(java.util.function.BooleanSupplier condition, int limit) {
        int frames = 0;
        while (!condition.getAsBoolean()) {
            frames(1);
            assertTrue(++frames <= limit, "not reached in " + limit + " frames, boss " + boss.getState() + " stomps " + boss.stompCount());
        }
        return frames;
    }

    /** Lets the hero, dropped over the boss's middle, fall and bounce until {@code n} stomps have been made. */
    private void stompsTo(int n) {
        if (boss.stompCount() == 0) airborne(bossX(), DROP);
        until(() -> boss.stompCount() >= n, 600);
    }

    private void longerWarnings() {
        harness.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(
            new FileHandle(directory.resolve("prefs.xml").toFile()))));
        assertTrue(harness.game().trapWarnings().longer());
    }

    private void energy(int value) {
        try {
            var field = Boss.class.getDeclaredField("energy");
            field.setAccessible(true);
            field.setInt(boss, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private void change(Boss.State state) {
        try {
            var method = Boss.class.getDeclaredMethod("change", Boss.State.class);
            method.setAccessible(true);
            method.invoke(boss, state);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    // ---------------------------------------------------------------- the counter

    @Test void onlyHeadStompsAreCounted() {
        harness.invulnerable = true;
        fight(MIDDLE);
        assertEquals(0, boss.stompCount());
        place(bossX() - 40, FLOOR);
        harness.held.add(Input.Keys.D);
        frames(60); // walks into the boss from the side: solid, not a stomp
        harness.held.clear();
        assertEquals(0, boss.stompCount());
        place(bossX(), FLOOR - 120);
        level.player.setOnGround(false);
        stompsTo(1);
        assertEquals(1, boss.stompCount());
        frames(20);
        assertEquals(1, boss.stompCount(), "the flight is not a stomp");
        stompsTo(2);
        assertEquals(2, boss.stompCount());
        assertEquals(Boss.State.WALK, boss.getState(), "two stomps, no tell yet");
    }

    @Test void standingOnTheGroundOrAPlatformEndsTheRun() {
        harness.invulnerable = true;
        fight(MIDDLE);
        stompsTo(2);
        frames(10);
        place(2704, 240); // the lower left platform
        frames(1);
        assertEquals(0, boss.stompCount(), "a platform");
        airborne(bossX(), DROP);
        stompsTo(2);
        place(2780, FLOOR);
        frames(1);
        assertEquals(0, boss.stompCount(), "the floor");
    }

    @Test void landingOffTheHeadByWalkingAwayEndsTheRun() {
        fight(MIDDLE);
        stompsTo(2);
        harness.held.add(Input.Keys.A);
        until(() -> level.player.isOnGround(), 120);
        frames(1);
        harness.held.clear();
        assertEquals(0, boss.stompCount());
        assertFalse(hit());
    }

    @Test void aLandedSwordHitOrFireballEndsTheRunAndTakesTheTellBack() {
        harness.invulnerable = true;
        fight(MIDDLE);
        stompsTo(2);
        boss.collidedWithActor(true);
        assertEquals(0, boss.stompCount());
        assertEquals(Boss.State.HURT, boss.getState());
        fight(MIDDLE);
        stompsTo(3);
        assertEquals(Boss.State.STOMP_TELL, boss.getState());
        boss.hitByFireball();
        assertEquals(0, boss.stompCount());
        assertEquals(Boss.State.HURT, boss.getState());
        assertEquals(BossAttacks.Kind.NONE, attacks().kind(), "the tell is taken back");
        harness.sounds.clear();
        frames(120);
        assertEquals(0, count("boss_stomp_blast"));
    }

    @Test void theBossBeginningAnythingEndsTheRun() {
        harness.invulnerable = true;
        fight(MIDDLE);
        for (Boss.State state : new Boss.State[]{Boss.State.NORMAL, Boss.State.HURT, Boss.State.WARNING, Boss.State.COUNTER,
            Boss.State.ROCKS, Boss.State.ROOTS, Boss.State.BLOW, Boss.State.LIFT, Boss.State.SUMMON}) {
            fight(MIDDLE);
            stompsTo(2);
            change(state);
            assertEquals(0, boss.stompCount(), state.name());
        }
        for (Boss.State state : new Boss.State[]{Boss.State.WALK, Boss.State.IDLE, Boss.State.RECOVERY}) {
            fight(MIDDLE);
            stompsTo(2);
            change(state);
            assertEquals(2, boss.stompCount(), state.name() + " is not a new attack");
        }
    }

    @Test void theBossesDefeatEndsTheRun() {
        harness.invulnerable = true;
        fight(MIDDLE);
        stompsTo(3);
        energy(1);
        boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());
        assertEquals(0, boss.stompCount());
        harness.sounds.clear();
        frames(200);
        assertFalse(hit());
        assertEquals(0, count("boss_stomp_blast"));
    }

    @Test void aRetryStartsWithoutAnyStomps() {
        harness.invulnerable = true;
        fight(MIDDLE);
        stompsTo(3);
        Level again = harness.room("forest-2", "forest-boss");
        assertEquals(0, again.boss().stompCount());
        assertEquals(Boss.State.THRONE, again.boss().getState());
    }

    // ---------------------------------------------------------------- the tell and the blast

    @Test void theThirdStompStartsTheTellAndTheBossStandsStill() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(2);
        assertEquals(0, count("boss_blow_charge"));
        stompsTo(3);
        assertEquals(Boss.State.STOMP_TELL, boss.getState());
        assertEquals(BossAttacks.Kind.STOMP_BLAST, attacks().kind());
        assertEquals(1, count("boss_blow_charge"), "the charge is heard as the tell starts");
        assertFalse(boss.isSpecial(), "no poise: a hit takes the tell back");
        assertFalse(boss.isPoised());
        float x = boss.getX();
        int frames = 0;
        while (boss.isStompTell() && frames < 200) {
            assertEquals(x, boss.getX(), 0f, "the boss stands still in its tell");
            if (frames > 5) assertTrue(level.bossFx().hard().count() > 0, "specks are drawn in");
            frames(1);
            frames++;
        }
    }

    /** The tell lasts the third bounce's flight: the shared warning constant is that flight as the hero's real physics make it. */
    @Test void theTellIsTheThirdBouncesFlight() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        int flight = until(() -> count("boss_stomp_blast") > 0, 200);
        assertEquals(TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS, flight * STEP, 2 * STEP);
    }

    @Test void theFallAfterTheThirdStompSetsItOffNotABounce() {
        harness.invulnerable = true;
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        float previous = feet();
        while (count("boss_stomp_blast") == 0) {
            previous = feet();
            frames(1);
            assertTrue(feet() < HEAD + 1, "never inside the head");
        }
        assertTrue(level.player.velocity.y <= 0 || feet() < HEAD, "no stomp bounce ran in its place");
        assertTrue(previous < HEAD - BossAttacks.STOMP_BLAST_BAND, "not before the band");
        assertTrue(feet() >= HEAD - BossAttacks.STOMP_BLAST_BAND, "feet " + feet());
        assertTrue(feet() <= HEAD - BossAttacks.STOMP_BLAST_BAND + 7f, "within a frame of the band: feet " + feet());
        assertEquals(1, count("boss_stomp_blast"));
        assertEquals(3, count("bounce"), "three stomp bounces and no fourth");
        assertEquals(Boss.State.RECOVERY, boss.getState(), "it recovers like the other specials");
        assertEquals(0, boss.stompCount());
        assertEquals(BossAttacks.Kind.NONE, boss.attacks().kind(), "the tell is over");
        assertTrue(level.bossFx().soft().count() > 0, "the flash");
        assertTrue(level.bossFx().hard().count() > 100, "the burst");
        frames((int) (Boss.RECOVERY_DURATION / STEP) + 2);
        assertEquals(Boss.State.WALK, boss.getState());
    }

    @Test void theBlastKillsAHeroWhoIsOverTheHead() {
        fight(MIDDLE);
        stompsTo(3);
        until(this::hit, 200);
        assertEquals(Boss.State.RECOVERY, boss.getState());
    }

    @Test void theBlastIsHeardAndShakesTheScreenOnlyWhenTheHeroLives() {
        harness.invulnerable = true;
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        until(() -> count("boss_stomp_blast") > 0, 200);
        assertEquals(ScreenShake.STOMP_BLAST_AMPLITUDE_PX, level.fx().shake().currentAmplitude(), .01f);
        assertTrue(ScreenShake.STOMP_BLAST_AMPLITUDE_PX > ScreenShake.BLAST_AMPLITUDE_PX - 1.5f);
        assertTrue(ScreenShake.STOMP_BLAST_AMPLITUDE_PX > 3 * ScreenShake.BOSS_AMPLITUDE_PX);
        harness.invulnerable = false;
        fight(MIDDLE);
        stompsTo(3);
        until(this::hit, 200);
        assertFalse(level.fx().shake().running(), "a kill shakes nothing (shakeAfterBlast)");
    }

    // ---------------------------------------------------------------- the zone

    private static Rectangle hero(float centreX, float feet) {
        return new Rectangle(centreX - HeroBody.HALF, feet - HeroBody.H, HeroBody.W, HeroBody.H);
    }

    @Test void theZoneReachesEveryHeroTheTriggerCanSeeAndNoOneBeyondItsRim() {
        float cx = MIDDLE, cy = HEAD + BODY_HEIGHT / 2f, from = 2688, to = 2968;
        // Every place the trigger can set it off from: over the body, feet from the band down to a frame's fall under the head's top.
        for (float dx = -BODY_HALF - HeroBody.HALF + .1f; dx < BODY_HALF + HeroBody.HALF; dx += 1)
            for (float feet = HEAD - BossAttacks.STOMP_BLAST_BAND; feet <= HEAD + 24; feet += 1)
                assertTrue(BossAttacks.stompBlastReaches(hero(cx + dx, feet), cx, cy, FLOOR, from, to), dx + " " + feet);
        assertTrue(BossAttacks.stompBlastReaches(hero(cx + 70, FLOOR), cx, cy, FLOOR, from, to), "along the floor to the side");
        assertFalse(BossAttacks.stompBlastReaches(hero(cx + 80 + HeroBody.HALF + .5f, FLOOR), cx, cy, FLOOR, from, to),
            "past the rim along the floor (80 px each way)");
        assertTrue(BossAttacks.stompBlastReaches(hero(cx, cy - BossAttacks.STOMP_BLAST_HEIGHT + 1), cx, cy, FLOOR, from, to), "feet in its top");
        assertFalse(BossAttacks.stompBlastReaches(hero(cx, cy - BossAttacks.STOMP_BLAST_HEIGHT - 1), cx, cy, FLOOR, from, to),
            "feet over the zone's top");
        assertFalse(BossAttacks.stompBlastReaches(new Rectangle(cx - 5, FLOOR, 10, 20), cx, cy, FLOOR, from, to), "nothing under the floor");
        assertFalse(BossAttacks.stompBlastReaches(hero(cx + 80 - 1 + HeroBody.HALF + 2, cy - 40), cx, cy, FLOOR, from, to), "the corner is outside an ellipse");
    }

    @Test void theZoneIsCutOffAtAProtectedSpanAndLiesOnOneOnlyUnderTheTrunk() {
        float cx = 2700, cy = HEAD + BODY_HEIGHT / 2f, from = 2688, to = 2968;
        assertTrue(BossAttacks.stompBlastReaches(hero(cx + 40, FLOOR), cx, cy, FLOOR, from, to));
        assertTrue(BossAttacks.stompBlastReaches(hero(cx - 8, FLOOR), cx, cy, FLOOR, from, to), "the part of him on clear ground");
        assertFalse(BossAttacks.stompBlastReaches(hero(2688 - HeroBody.HALF - .5f, FLOOR), cx, cy, FLOOR, from, to), "all of him on the span");
        BossArena arena = attacksOfAFreshFight().arena();
        float[] stretch = new float[2];
        arena.blastStretch(2700, BODY_HALF, stretch);
        assertEquals(2688, stretch[0], .01f);
        assertEquals(2968, stretch[1], .01f);
        arena.blastStretch(2688 + 6, BODY_HALF, stretch);
        assertEquals(2688 + 6 - BODY_HALF, stretch[0], .01f, "the trunk's own columns, over the span's edge, and the ground to the right");
        assertEquals(2968, stretch[1], .01f);
        arena.blastStretch(2968 - 6, BODY_HALF, stretch);
        assertEquals(2688, stretch[0], .01f);
        assertEquals(2968 - 6 + BODY_HALF, stretch[1], .01f);
        arena.blastStretch(2660, BODY_HALF, stretch);
        assertEquals(2660 - BODY_HALF, stretch[0], .01f, "a trunk inside the span has no ground of its own: its columns");
        assertEquals(2660 + BODY_HALF, stretch[1], .01f);
        arena.blastStretch(2980, BODY_HALF, stretch);
        assertEquals(2980 - BODY_HALF, stretch[0], .01f);
        assertEquals(2980 + BODY_HALF, stretch[1], .01f);
        arena.blastStretch(2610, BODY_HALF, stretch);
        assertEquals(arena.left(), stretch[0], .01f, "the ground left of the entrance");
        assertEquals(arena.entranceLeft(), stretch[1], .01f);
    }

    private BossAttacks attacksOfAFreshFight() {
        fight(MIDDLE);
        return attacks();
    }

    @Test void theBlastNearASpanFliesNoParticleOntoIt() {
        harness.invulnerable = true;
        fight(EDGE);
        stompsTo(3);
        assertEquals(Boss.State.STOMP_TELL, boss.getState());
        boolean specks = false;
        while (boss.isStompTell()) {
            for (int i = 0; i < level.bossFx().hard().count(); i++) {
                specks = true;
                assertTrue(level.bossFx().hard().x(i) <= EXIT_SPAN + .01f, "speck on the exit span: " + level.bossFx().hard().x(i));
            }
            frames(1);
        }
        assertTrue(specks);
        float widest = 0;
        for (int frame = 0; frame < 40; frame++) {
            for (int i = 0; i < level.bossFx().hard().count(); i++) {
                widest = Math.max(widest, level.bossFx().hard().x(i));
                assertTrue(level.bossFx().hard().x(i) <= EXIT_SPAN + .01f, "particle on the exit span: " + level.bossFx().hard().x(i));
            }
            frames(1);
        }
        assertTrue(widest > EXIT_SPAN - 4, "the burst reaches the span's edge: " + widest);
    }

    /** The boss stands on the entrance's frame, the exit's place or against the wall: the hero on its head is answered all the same (#851). */
    private static final float ON_ENTRANCE = 2664, ON_EXIT = 2980, AT_THE_LEFT_WALL = 2588;
    /**
     * The arena's walls are x 2576 on the left and 2992 on the right (the wall block that holds the exit's place): the boss's body,
     * 24 wide, stands against the right wall at 2980, so there the wall and the exit's span are one and the boss is on the span.
     * Left of the entrance's frame (2640) is a 64 px stretch of clear ground, the narrowest the blast ever has without a span.
     */
    private static final float ROOM_LEFT = 2576, ROOM_RIGHT = 2992;

    private void fight(float bossX, float heroX) {
        fight(MIDDLE);
        boss.position.x = bossX - BOSS_CENTRE;
        place(heroX, FLOOR);
        frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        assertEquals(bossX, bossX(), 4f, "the boss is where it was put (it walks a pixel a frame)");
    }

    /** The hero pogoes on the head of a boss that stands at {@code at}: the tell starts after the third stomp and the blast kills him. */
    private void theTellComesAndTheBlastKillsAt(float at) {
        harness.playSounds = true;
        fight(at, at > MIDDLE ? at - 100 : at + 100);
        airborne(bossX(), DROP);
        until(() -> boss.stompCount() >= 3, 600);
        assertEquals(Boss.State.STOMP_TELL, boss.getState(), "the tell starts on the span or at the wall too");
        assertEquals(BossAttacks.Kind.STOMP_BLAST, attacks().kind());
        float tellAt = bossX();
        until(this::hit, 200);
        assertEquals(tellAt, bossX(), .01f, "it stands still");
        assertEquals(1, count("boss_stomp_blast"));
        assertEquals(Boss.State.RECOVERY, boss.getState());
        assertEquals(0, boss.stompCount());
    }

    @Test void aBossOnTheEntrancesFrameTellsAndTheBlastKillsTheHeroOnItsHead() { theTellComesAndTheBlastKillsAt(ON_ENTRANCE); }
    @Test void aBossAtTheLeftWallOnTheNarrowGroundTellsAndTheBlastKillsTheHeroOnItsHead() { theTellComesAndTheBlastKillsAt(AT_THE_LEFT_WALL); }
    @Test void aBossOnTheExitsPlaceTellsAndTheBlastKillsTheHeroOnItsHead() { theTellComesAndTheBlastKillsAt(ON_EXIT); }
    @Test void aBossAgainstTheRightWallIsOnTheExitsPlaceAndTellsAndBlasts() {
        theTellComesAndTheBlastKillsAt(ON_EXIT);
        assertEquals(ROOM_RIGHT, bossX() + BODY_HALF, 14f, "its body is against the wall: " + bossX());
        assertEquals(ROOM_RIGHT, attacks().arena().right(), .01f);
        assertEquals(ROOM_LEFT, attacks().arena().left(), .01f);
    }
    @Test void aBossHalfOnASpanTellsAndTheBlastKillsTheHeroOnItsHead() {
        theTellComesAndTheBlastKillsAt(EXIT_SPAN - 6);
    }

    /** Nobody who stands beside the body on a span is in the blast, however it was set off: only the hero on the head and clear ground are. */
    @Test void aHeroBesideTheBossOnASpanIsNotReached() {
        BossAttacks attacks = attacksOfAFreshFight();
        float cy = HEAD + BODY_HEIGHT / 2f, side = BODY_HALF + HeroBody.HALF;
        for (float at : new float[]{ON_ENTRANCE, ON_EXIT, 2672, 2976}) {
            boolean entrance = at < MIDDLE;
            assertFalse(attacks.detonateStomp(at, cy, hero(at - side, FLOOR)), "beside the body, left, " + at);
            assertFalse(attacks.detonateStomp(at, cy, hero(at + side, FLOOR)), "beside the body, right, " + at);
            assertFalse(attacks.detonateStomp(at, cy, hero(at + (entrance ? 2 : -2) * side, FLOOR)), "a body's width away, " + at);
            assertTrue(attacks.detonateStomp(at, cy, hero(at, HEAD)), "on the head, " + at);
            assertTrue(attacks.detonateStomp(at + 8, cy, hero(at + 8 - BODY_HALF - HeroBody.HALF + 1, HEAD - BossAttacks.STOMP_BLAST_BAND)),
                "on the head's edge, " + at);
        }
        // Half on the span, the other half on the ground: the ground side is clear ground, the span side is not.
        float at = 2688 + 6;
        assertFalse(attacks.detonateStomp(at, cy, hero(at - side, FLOOR)), "on the span beside the body");
        assertTrue(attacks.detonateStomp(at, cy, hero(at + side + 10, FLOOR)), "on clear ground beside it");
    }

    /** Holds {@code key} from {@code start} frames after the tell began until he lands; true when he survives, the boss at {@code at}. */
    private boolean steersFrom(int start, float at, int key) {
        harness.invulnerable = false;
        fight(at, at > MIDDLE ? at - 100 : at + 100);
        stompsTo(3);
        harness.held.clear();
        for (int f = 0; f < 300 && boss.isStompTell() && !hit(); f++) {
            if (f >= start) harness.held.add(key);
            frames(1);
        }
        harness.held.clear();
        frames(1);
        return !hit();
    }

    /** Steering away still saves the hero on a span: the same escape as anywhere (measured with the real hero, 0.85 s of flight). */
    @Test void aHeroWhoSteersAwayFromABossOnASpanLivesAndNothingGoesOff() {
        harness.playSounds = true;
        assertTrue(steersFrom(0, ON_EXIT, Input.Keys.A));
        assertEquals(0, count("boss_stomp_blast"), "no blast when the hero leaves");
        assertEquals(0, boss.stompCount());
        assertNotEquals(Boss.State.STOMP_TELL, boss.getState());
        int flight = Math.round(TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS / STEP);
        for (float at : new float[]{ON_ENTRANCE, ON_EXIT}) {
            int key = at < MIDDLE ? Input.Keys.D : Input.Keys.A, latest = -1;
            for (int start = 0; start < 60; start++) if (steersFrom(start, at, key)) latest = start;
            System.out.println("stomp blast escape on a span at " + at + ": latest safe start frame " + latest + " of " + flight);
            assertTrue(latest >= flight - 15, "latest safe start " + latest + " at " + at);
            assertFalse(steersFrom(flight - 2, at, key), "a hero who starts as he arrives is caught, " + at);
        }
    }

    /** The particles alive this frame lie inside the room and over the floor line, and each blob has a size; returns the widest blob and the most dots seen. */
    private float[] seenInTheRoom(float at) {
        float widest = 0;
        for (int i = 0; i < level.bossFx().hard().count(); i++) {
            float x = level.bossFx().hard().x(i), y = level.bossFx().hard().y(i);
            assertTrue(Float.isFinite(x) && Float.isFinite(y) && x >= ROOM_LEFT && x <= ROOM_RIGHT && y <= FLOOR, at + ": a dot outside the room " + x + " " + y);
        }
        for (int i = 0; i < level.bossFx().soft().count(); i++) {
            float w = level.bossFx().soft().drawWidth(i), h = level.bossFx().soft().drawHeight(i), x = level.bossFx().soft().x(i);
            assertTrue(Float.isFinite(w) && w > 0 && Float.isFinite(h) && h > 0, at + ": a blob with no size " + w + " " + h);
            if (level.bossFx().soft().alpha(i) < .2f) continue; // the soft edge of a fading puff is not the place it is seen at
            assertTrue(x - w / 2 >= ROOM_LEFT - .01f && x + w / 2 <= ROOM_RIGHT + .01f, at + ": a blob leaves the room " + x + " " + w);
            widest = Math.max(widest, w);
        }
        return new float[]{widest, level.bossFx().hard().count()};
    }

    /** Where it stands on a span or at a wall the tell's specks and the explosion stay inside the room and are drawn, never empty or NaN. */
    @Test void theTellAndTheExplosionOnASpanStayInsideTheRoomAndAreDrawn() {
        harness.invulnerable = true;
        for (float at : new float[]{AT_THE_LEFT_WALL, ON_ENTRANCE, EXIT_SPAN - 6, ON_EXIT}) {
            fight(at, at > MIDDLE ? at - 100 : at + 100);
            stompsTo(3);
            assertEquals(Boss.State.STOMP_TELL, boss.getState(), "" + at);
            float widest = 0, dots = 0;
            int specks = 0;
            for (int f = 0; f < 400 && boss.isStompTell(); f++) {
                seenInTheRoom(at);
                specks = Math.max(specks, level.bossFx().hard().count());
                frames(1);
            }
            assertTrue(specks > 10, at + ": the tell draws its specks " + specks);
            assertEquals(Boss.State.RECOVERY, boss.getState());
            for (int f = 0; f < 60; f++) {
                float[] seen = seenInTheRoom(at);
                widest = Math.max(widest, seen[0]);
                dots = Math.max(dots, seen[1]);
                frames(1);
            }
            assertTrue(dots > 100, at + ": the burst is an explosion, " + dots + " dots");
            assertTrue(widest >= 30, at + ": the flash is not a dot: " + widest);
        }
    }

    // ---------------------------------------------------------------- escaping

    /**
     * The hero holds right from {@code start} frames after the tell began until he lands; true when he survives. Returns the
     * frames the third bounce took through {@code out[0]}.
     */
    private boolean steersFrom(int start) {
        harness.invulnerable = false;
        fight(EDGE);
        stompsTo(3);
        harness.held.clear();
        for (int f = 0; f < 300 && boss.isStompTell() && !hit(); f++) {
            if (f >= start) harness.held.add(Input.Keys.D);
            frames(1);
        }
        harness.held.clear();
        frames(1);
        return !hit();
    }

    @Test void aHeroWhoSteersAwayDuringTheThirdBounceLivesAndNothingGoesOff() {
        harness.playSounds = true;
        assertTrue(steersFrom(0));
        assertEquals(0, count("boss_stomp_blast"), "no blast when the hero leaves");
        assertEquals(0, boss.stompCount());
        assertNotEquals(Boss.State.STOMP_TELL, boss.getState());
        assertEquals(0, level.bossFx().soft().count());
    }

    /**
     * Measured with the hero's real speed and arc: how long he must steer, and how late he can start. The head is 24 px wide and he
     * 14, so he must move 19 px (0.15 s at 129 px/s) to leave the body's columns; the bounce lasts 0.85 s.
     */
    @Test void theEscapeNeedsAFifthOfASecondAndAllowsAStartAlmostToTheEnd() {
        int latest = -1;
        for (int start = 0; start < 60; start++) if (steersFrom(start)) latest = start;
        int flight = Math.round(TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS / STEP);
        int needed = (int) Math.ceil((BODY_HALF + HeroBody.HALF) / (Player.MOVE_SPEED * STEP));
        System.out.println("stomp blast escape: latest safe start frame " + latest + " of " + flight + ", needs " + needed + " frames of steering");
        assertTrue(latest >= flight - needed - 6, "latest safe start " + latest);
        assertFalse(steersFrom(flight - 2), "a hero who starts as he arrives is caught");
        // The least steering that is enough, held from the tell's start.
        int least = -1;
        for (int hold = 1; hold < 40 && least < 0; hold++) {
            harness.invulnerable = false;
            fight(EDGE);
            stompsTo(3);
            for (int f = 0; f < hold; f++) { harness.held.add(Input.Keys.D); frames(1); }
            harness.held.clear();
            until(() -> level.player.isOnGround() || hit(), 200);
            if (!hit()) least = hold;
        }
        System.out.println("stomp blast escape: least steering " + least + " frames (" + least * STEP + " s)");
        assertTrue(least > 0 && least * STEP <= .25f, "least steering " + least);
        assertTrue(least >= needed - 2, "he cannot leave the body's columns sooner than " + needed + " frames");
    }

    @Test void aHeroWhoLeavesThenComesBackOverTheHeadIsCaught() {
        fight(EDGE);
        stompsTo(3);
        harness.held.add(Input.Keys.D);
        frames(10);
        harness.held.clear();
        harness.held.add(Input.Keys.A);
        frames(10);
        harness.held.clear();
        until(() -> hit() || level.player.isOnGround(), 200);
        assertTrue(hit(), "over the body's columns as he falls through the band: the blast goes off wherever he came from");
    }

    // ---------------------------------------------------------------- the assist

    @Test void theAssistLengthensTheTellToTwoBouncesAndStartsItOneStompEarlier() {
        harness.invulnerable = true;
        harness.playSounds = true;
        longerWarnings();
        fight(MIDDLE);
        stompsTo(2);
        assertEquals(Boss.State.STOMP_TELL, boss.getState(), "the second stomp starts it");
        assertEquals(1, count("boss_blow_charge_long"));
        assertEquals(0, count("boss_blow_charge"));
        stompsTo(3);
        assertEquals(Boss.State.STOMP_TELL, boss.getState(), "the third stomp bounces and the tell goes on");
        assertEquals(0, count("boss_stomp_blast"));
        assertEquals(TrapWarnings.longestDuration(TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS), attacks().warningSeconds(), .001f);
        int rest = until(() -> count("boss_stomp_blast") > 0, 300);
        assertEquals(1, count("boss_stomp_blast"));
        assertTrue(rest * STEP < TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS + 3 * STEP, "the last bounce is one flight");
    }

    @Test void theAssistedTellIsTwiceTheBaseTellFromStartToBlast() {
        harness.invulnerable = true;
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        int base = until(() -> count("boss_stomp_blast") > 0, 200);
        longerWarnings();
        fight(MIDDLE);
        stompsTo(2);
        int assisted = until(() -> count("boss_stomp_blast") > 1, 400);
        assertEquals(2f * base, assisted, 4);
    }

    // ---------------------------------------------------------------- never

    @Test void anAbandonedBossNeverBlasts() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        boss.abandonAttack();
        assertEquals(BossAttacks.Kind.NONE, attacks().kind());
        harness.sounds.clear();
        frames(150);
        assertEquals(0, count("boss_stomp_blast"));
    }

    @Test void aHeroKilledInTheTellBringsNoBlast() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        level.player.collidedWithActor(false); // killed by something else while in the air
        assertTrue(hit());
        harness.sounds.clear();
        frames(150);
        assertEquals(0, count("boss_stomp_blast"));
        assertEquals(BossAttacks.Kind.NONE, attacks().kind());
    }

    @Test void aDefeatedBossNeverBlasts() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        energy(1);
        boss.collidedWithActor(true);
        harness.sounds.clear();
        frames(150);
        assertFalse(hit());
        assertEquals(0, count("boss_stomp_blast"));
    }

    @Test void theSwordHitsTheBossAsNormalAndWhoeverHitsItBeforeTheFallIsSafe() {
        harness.playSounds = true;
        fight(MIDDLE);
        stompsTo(3);
        until(() -> feet() > HEAD - 40, 200);
        boss.collidedWithActor(true); // a sword hit as he falls
        assertEquals(Boss.State.HURT, boss.getState());
        harness.sounds.clear();
        frames(60);
        assertEquals(0, count("boss_stomp_blast"));
    }

    @Test void theBlowKeepsItsOwnDomeAndTheZoneIsTheTrunksWidthAtLeast() {
        assertEquals(96f, BossAttacks.BLOW_WIDTH, "the ordinary blow's dome is as it was (D174)");
        assertEquals(40f, BossAttacks.BLOW_HEIGHT);
        assertTrue(BossAttacks.STOMP_BLAST_WIDTH >= 1.5f * BossAttacks.BLOW_WIDTH);
        assertEquals(BODY_HALF, BossAttacks.STOMP_BLAST_TRUNK_HALF, "the trunk's half width (Boss.BODY_BOX is 24 wide)");
        assertEquals(BODY_HEIGHT / 2f, FLOOR - HEAD - BODY_HEIGHT / 2f, "the body centre is half the body's height over the floor");
    }
}
