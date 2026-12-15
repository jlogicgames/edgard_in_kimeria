package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.nio.file.Path;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #240, D171: the RedMob's whip wind-up, the boss's sweep wind-up and its counter warning are 1.5 times longer with the
 * longer-warnings assist, sampled once when they start; the strike and what follows keep their lengths. D170 (#617)
 * halved the other warnings and doubles them with the assist; these three were excluded and keep 1.5.
 */
class EnemyWindupAssistTest {
    private static final float BOSS_ROOM_X = RoomEdge.x("forest-4", "forest-boss");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int[] RATES = {30, 60, 120};
    /** The lengths of D171, written out so a changed constant fails here: default and assisted wind-ups. */
    private static final float WHIP = .4f, WHIP_ASSISTED = .6f, SWEEP = .311111f, SWEEP_ASSISTED = .466667f,
        COUNTER = 1.15f, COUNTER_ASSISTED = 1.725f;
    /** What keeps its length: the whip's frame, the sweep's frame, the counter strike, the recoil and the recovery. */
    private static final float WHIP_FRAME = .2f, SWEEP_FRAME = .155556f, COUNTER_STRIKE = .133333f, RECOIL = .2f, RECOVERY = .3f;
    private static final float FLOOR = 304;
    /** How far above the whip or the axe the hero is parked while an attack is only measured. */
    private static final float PARKED_RISE = 200;

    @TempDir Path directory;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;
    private RedMob mob;
    private Boss boss;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private void toggleAssist() {
        h.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(
            new FileHandle(directory.resolve("prefs.xml").toFile()))));
    }

    private void assist(boolean on) { if (h.game().trapWarnings().longer() != on) toggleAssist(); }

    private int cues(String name) { return Collections.frequency(h.sounds, name); }

    private void step(float dt) { level.update(dt); h.pressed.clear(); }

    // ---------------------------------------------------------------- the multipliers

    @Test void theseThreeKeepTheirOneAndAHalfAssistWhileTheHalvedWarningsDouble() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            assertEquals(assisted ? 1.5f : 1f, h.game().trapWarnings().unhalvedDuration(1f), 0f, "the three of D171, assist " + assisted);
            assertEquals(assisted ? 2f : 1f, h.game().trapWarnings().duration(1f), 0f, "a halved warning (D170), assist " + assisted);
        }
    }

    // ---------------------------------------------------------------- the whip

    private void mobRoom() {
        level = new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), "forest-1", Rectangle::new);
        mob = level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElseThrow();
    }

    /** Puts the hero's body on the whip's box from its far side, whichever way the mob faces, clear of the mob's own body. */
    private void inWhip() {
        Rectangle whip = mob.attackBounds(), hero = level.player.hitboxBoundsInto(new Rectangle());
        float x = mob.facingRight ? whip.x : whip.x + whip.width - hero.width;
        level.player.position.add(x - hero.x, whip.y - hero.y);
        level.player.velocity.setZero();
    }

    /** Runs the room until the mob starts a whip on the hero; its clock is then at zero. */
    private void startWhip() {
        for (int f = 0; f < 600 && mob.getState() != RedMob.State.ATTACK; f++) { inWhip(); step(STEP); }
        assertEquals(RedMob.State.ATTACK, mob.getState());
        assertEquals(0, mob.animationTime(), "the wind-up has just started");
    }

    /** Seconds after the start at which the whip became harmful, stopped being harmful, and the attack ended. */
    private float[] timeWhip(float dt, boolean heroStays) {
        float[] times = {-1, -1, -1};
        for (int f = 1; times[2] < 0 && f * dt < 3; f++) {
            if (!heroStays) {
                inWhip();
                level.player.position.y -= PARKED_RISE;
            }
            mob.update(dt);
            boolean active = mob.isAttackActive(), attacking = mob.getState() == RedMob.State.ATTACK;
            if (active && times[0] < 0) times[0] = f * dt;
            if (!active && times[0] >= 0 && times[1] < 0) times[1] = f * dt;
            if (!attacking) times[2] = f * dt;
            if (attacking) assertEquals(active, (int) (mob.animationTime() / WHIP_FRAME) == 2, "the strike frame is the harmful one, at " + f * dt);
        }
        return times;
    }

    private static void assertWhip(float windup, float[] times, float dt, String what) {
        float slack = dt + .001f;
        assertEquals(windup, times[0], slack, what + ": wind-up");
        assertEquals(windup + WHIP_FRAME, times[1], slack, what + ": end of the strike");
        assertEquals(windup + 2 * WHIP_FRAME, times[2], slack, what + ": end of the recovery");
    }

    @Test void theWhipWindsUpLongerWithTheAssistAndStrikesAndRecoversAsBefore() {
        for (boolean assisted : new boolean[]{false, true}) for (int fps : RATES) {
            assist(assisted);
            mobRoom();
            startWhip();
            h.sounds.clear();
            assertWhip(assisted ? WHIP_ASSISTED : WHIP, timeWhip(1f / fps, false), 1f / fps, "assist " + assisted + ", " + fps + " fps");
            assertEquals(1, cues("whip_crack"), "one crack");
        }
    }

    @Test void theWhipsWindUpFramesAreStretchedEvenlyAndItCracksOnTheStrike() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            mobRoom();
            startWhip();
            h.sounds.clear();
            float windup = assisted ? WHIP_ASSISTED : WHIP, dt = 1f / 120;
            for (int f = 1; f * dt < windup - dt; f++) {
                inWhip();
                level.player.position.y -= PARKED_RISE;
                mob.update(dt);
                if (Math.abs(f * dt - windup / 2) > dt)
                    assertEquals(f * dt < windup / 2 ? 0 : 1, (int) (mob.animationTime() / WHIP_FRAME), "at " + f * dt);
                assertEquals(0, cues("whip_crack"), "silent during the wind-up, at " + f * dt);
            }
            for (int f = 0; f < 3; f++) mob.update(dt);
            assertTrue(mob.isAttackActive());
            assertEquals(1, cues("whip_crack"));
        }
    }

    @Test void theWhipSamplesTheAssistOnceWhenItStarts() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            mobRoom();
            startWhip();
            toggleAssist(); // mid-warning, with the hero in the whip every frame
            h.invulnerable = true;
            inWhip();
            assertWhip(assisted ? WHIP_ASSISTED : WHIP, timeWhip(STEP, true), STEP, "toggled during the wind-up of " + assisted);
            startWhip();
            assertWhip(assisted ? WHIP : WHIP_ASSISTED, timeWhip(STEP, false), STEP, "the next whip reads the new setting");
            h.invulnerable = false;
        }
    }

    /** The hero walks away from the whip {@code delay} seconds into its wind-up; true when he is never hit. */
    private boolean walksAwayFromTheWhip(float delay, int fps) {
        mobRoom();
        startWhip();
        Rectangle body = mob.hitboxBoundsInto(new Rectangle()), hero = level.player.hitboxBoundsInto(new Rectangle());
        int away = hero.x + hero.width / 2 < body.x + body.width / 2 ? Input.Keys.A : Input.Keys.D;
        level.player.setOnGround(true);
        boolean struck = false;
        for (int f = 0; f / (float) fps < delay + 1 && !level.player.isGotHit(); f++) {
            if (f / (float) fps >= delay) h.held.add(away);
            step(1f / fps);
            struck |= mob.isAttackActive();
        }
        h.held.clear();
        assertTrue(struck || level.player.isGotHit(), "the whip struck");
        return !level.player.isGotHit();
    }

    @Test void theHeroCanWalkOutOfTheWhip() {
        for (int fps : RATES) {
            assist(false);
            assertTrue(walksAwayFromTheWhip(0, fps), "at once, " + fps + " fps");
            assertTrue(walksAwayFromTheWhip(.2f, fps), "after a reaction, " + fps + " fps");
            assertFalse(walksAwayFromTheWhip(WHIP + .05f, fps), "too late without the assist, " + fps + " fps");
            assist(true);
            assertTrue(walksAwayFromTheWhip(WHIP + .05f, fps), "the assist leaves that much longer, " + fps + " fps");
        }
    }

    // ---------------------------------------------------------------- the boss

    /** A woken boss walking in the shipped arena, the hero standing out of every reach. */
    private void bossRoom() {
        level = h.room("forest-4", "forest-boss");
        for (int f = 0; f < 40; f++) step(STEP);
        boss = level.boss();
        placeHero(boss.getX() - 84, FLOOR);
        step(STEP);
        assertEquals(Boss.State.WALK, boss.getState());
        boss.position.x = BOSS_ROOM_X + 284;
    }

    private void placeHero(float x, float feet) {
        level.player.position.set(x, feet - 48);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    /** Puts the hero on the floor with his body just inside the far end of the boss's current axe box, on its left. */
    private void atTheAxe() {
        placeHero(level.player.getX(), FLOOR);
        Rectangle axe = boss.attackBounds(), hero = level.player.hitboxBoundsInto(new Rectangle());
        level.player.position.x += axe.x + 1 - (hero.x + hero.width);
    }

    private void startSweep() {
        boss.facingRight = false;
        atTheAxe();
        step(STEP);
        assertEquals(Boss.State.NORMAL, boss.getState());
        assertEquals(0, boss.animationTime(), "the wind-up has just started");
    }

    private void park() { level.player.position.x = boss.getX() - 150; }

    @Test void theSweepsWindUpIsHeardAsItStartsTheLongCueWithTheAssist() {
        h.playSounds = true;
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            startSweep();
            assertEquals(assisted ? 0 : 1, cues("boss_sweep_windup"), "assist " + assisted);
            assertEquals(assisted ? 1 : 0, cues("boss_sweep_windup_long"), "assist " + assisted);
            assertEquals(0, cues("boss_sweep"), "the strike is not heard yet");
        }
    }

    private void bossFrame(float dt) { boss.update(dt); boss.resolveCombat(); }

    /** Seconds after the sweep's start: poised from, poised to, harmful from, harmful to, and the recovery state. */
    private float[] timeSweep(float dt) { return timeSweep(dt, false); }

    /** As {@link #timeSweep(float)}; with {@code hitInPoise} a sword hit lands on the first poised frame. */
    private float[] timeSweep(float dt, boolean hitInPoise) {
        float[] times = {-1, -1, -1, -1, -1};
        for (int f = 1; times[4] < 0 && f * dt < 3; f++) {
            park();
            bossFrame(dt);
            float t = f * dt;
            boolean poised = boss.isPoised(), active = boss.isAttackActive();
            if (poised && times[0] < 0) {
                times[0] = t;
                if (hitInPoise) boss.collidedWithActor(true);
            }
            if (!poised && times[0] >= 0 && times[1] < 0) times[1] = t;
            if (active && times[2] < 0) times[2] = t;
            if (!active && times[2] >= 0 && times[3] < 0) times[3] = t;
            if (boss.getState() == Boss.State.RECOVERY) times[4] = t;
            else assertEquals(active, (int) (boss.animationTime() / Boss.NORMAL_FRAME) == 2, "the strike pose is the harmful one, at " + t);
        }
        return times;
    }

    private static void assertSweep(float windup, float[] times, float dt, String what) {
        float slack = dt + .001f;
        assertEquals(windup / 2, times[0], slack, what + ": poise starts at the second pose");
        assertEquals(windup + SWEEP_FRAME, times[1], slack, what + ": poise ends with the strike");
        assertEquals(windup, times[2], slack, what + ": wind-up");
        assertEquals(windup + SWEEP_FRAME, times[3], slack, what + ": end of the strike");
        assertEquals(windup + 2 * SWEEP_FRAME, times[4], slack, what + ": end of the recovery pose");
    }

    @Test void theSweepWindsUpLongerWithTheAssistWithItsPoisePosesAndSound() {
        for (boolean assisted : new boolean[]{false, true}) for (int fps : RATES) {
            assist(assisted);
            bossRoom();
            startSweep();
            h.sounds.clear();
            assertSweep(assisted ? SWEEP_ASSISTED : SWEEP, timeSweep(1f / fps), 1f / fps, "assist " + assisted + ", " + fps + " fps");
            assertEquals(1, cues("boss_sweep"));
            float recovery = 0;
            while (boss.getState() == Boss.State.RECOVERY && recovery < 2) { park(); bossFrame(1f / fps); recovery += 1f / fps; }
            assertEquals(RECOVERY, recovery, 1f / fps + .001f, "the recovery before pursuit");
        }
    }

    @Test void theSweepIsSilentUntilItsStretchedStrike() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            startSweep();
            h.sounds.clear();
            float windup = assisted ? SWEEP_ASSISTED : SWEEP, dt = 1f / 120;
            for (int f = 1; f * dt < windup - dt; f++) { park(); bossFrame(dt); }
            assertEquals(0, cues("boss_sweep"));
            for (int f = 0; f < 3; f++) { park(); bossFrame(dt); }
            assertEquals(1, cues("boss_sweep"));
        }
    }

    /** Interrupts the walking boss; it stands in the recoil with its clock at zero. */
    private void interrupt() {
        boss.facingRight = false;
        boss.collidedWithActor(true);
        assertEquals(Boss.State.HURT, boss.getState());
    }

    /** Seconds spent in each state of the orange sequence, in order: recoil, warning, strike, recovery. */
    private float[] timeCounter(float dt) {
        Boss.State[] states = {Boss.State.HURT, Boss.State.WARNING, Boss.State.COUNTER, Boss.State.COUNTER_RECOVERY};
        float[] seconds = new float[states.length];
        for (int i = 0; i < states.length; i++) {
            assertEquals(states[i], boss.getState());
            while (boss.getState() == states[i] && seconds[i] < 3) {
                park();
                bossFrame(dt);
                seconds[i] += dt;
                if (boss.getState() != states[i]) break;
                assertEquals(states[i] == Boss.State.COUNTER, boss.isAttackActive(), "harmful only in the strike: " + states[i]);
                if (states[i] == Boss.State.WARNING) {
                    assertEquals(0, cues("boss_sweep_counter"), "silent during the warning");
                    float half = (h.game().trapWarnings().longer() ? COUNTER_ASSISTED : COUNTER) / 2;
                    // The pose changes halfway through the warning.
                    if (Math.abs(seconds[i] - half) > dt)
                        assertEquals(seconds[i] < half ? 0 : 1, (int) (boss.animationTime() / (Boss.WARNING_DURATION / 2)), "at " + seconds[i]);
                }
            }
        }
        return seconds;
    }

    private static void assertCounter(float warning, float[] seconds, float dt, String what) {
        float slack = dt + .001f;
        assertEquals(RECOIL, seconds[0], slack, what + ": recoil");
        assertEquals(warning, seconds[1], slack, what + ": warning");
        assertEquals(COUNTER_STRIKE, seconds[2], slack, what + ": strike");
        assertEquals(RECOVERY, seconds[3], slack, what + ": recovery");
    }

    @Test void theCounterWarnsLongerWithTheAssistAndStrikesAndRecoversAsBefore() {
        for (boolean assisted : new boolean[]{false, true}) for (int fps : RATES) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            interrupt();
            assertCounter(assisted ? COUNTER_ASSISTED : COUNTER, timeCounter(1f / fps), 1f / fps, "assist " + assisted + ", " + fps + " fps");
            assertEquals(1, cues("boss_sweep_counter"));
        }
    }

    /** Runs the warning out with the hero out of reach but for its last frames, which he spends in the counter's box. */
    private void counterThatHitsOnItsFirstFrame() {
        interrupt();
        float warning = h.game().trapWarnings().unhalvedDuration(Boss.WARNING_DURATION), seconds = 0;
        while (boss.getState() != Boss.State.WARNING) { park(); step(STEP); }
        while (boss.getState() == Boss.State.WARNING) {
            if (seconds < warning - 3 * STEP) park(); else atTheAxe();
            step(STEP);
            seconds += STEP;
            assertTrue(seconds < warning + 3 * STEP, "the warning ended");
        }
    }

    /** D93: the counter's cue sounds with its first harmful frame, so a counter that kills on that frame is heard too. */
    @Test void aCounterThatHitsOnItsFirstFrameIsHeardOnce() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            counterThatHitsOnItsFirstFrame();
            assertEquals(Boss.State.COUNTER, boss.getState());
            assertTrue(level.player.isGotHit(), "hit on the counter's first frame");
            assertTrue(boss.isAbandoned());
            assertEquals(1, cues("boss_sweep_counter"), "assist " + assisted);
            for (int f = 0; f < 60; f++) step(STEP);
            assertEquals(1, cues("boss_sweep_counter"), "one cue per counter");
        }
    }

    @Test void aCounterAbandonedInItsWarningIsSilent() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            interrupt();
            while (boss.getState() != Boss.State.WARNING) { park(); step(STEP); }
            level.player.collidedWithActor(false); // another hazard's kill
            for (int f = 0; f < 180; f++) step(STEP);
            assertTrue(boss.isAbandoned());
            assertEquals(0, cues("boss_sweep_counter"), "assist " + assisted);
        }
    }

    @Test void theSweepSamplesTheAssistOnceWhenItStarts() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            startSweep();
            toggleAssist();
            assertSweep(assisted ? SWEEP_ASSISTED : SWEEP, timeSweep(STEP), STEP, "toggled during the sweep of " + assisted);
            for (int f = 0; f < 60 && boss.getState() != Boss.State.WALK; f++) { park(); bossFrame(STEP); }
            startSweep();
            assertSweep(assisted ? SWEEP : SWEEP_ASSISTED, timeSweep(STEP), STEP, "the next sweep reads the new setting");
        }
    }

    @Test void theCounterSamplesTheAssistOnceWhenItsWarningStarts() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            interrupt();
            for (int f = 0; f < 60 && boss.getState() != Boss.State.WARNING; f++) { park(); bossFrame(STEP); }
            toggleAssist();
            float seconds = 0;
            while (boss.getState() == Boss.State.WARNING && seconds < 3) {
                park();
                boss.collidedWithActor(true); // rejected hits do not restart or rescale it
                boss.hitByFireball();
                bossFrame(STEP);
                seconds += STEP;
            }
            assertEquals(assisted ? COUNTER_ASSISTED : COUNTER, seconds, STEP + .001f);
            assertEquals(11, boss.energy());
        }
    }

    /** The warning is sampled when it starts, not at the interruption: a setting changed in the recoil already counts. */
    @Test void theCounterSamplesTheAssistWhenItsWarningStartsNotAtTheInterruption() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            h.sounds.clear();
            interrupt();
            toggleAssist(); // during the recoil
            assertCounter(assisted ? COUNTER : COUNTER_ASSISTED, timeCounter(STEP), STEP, "toggled in the recoil of " + assisted);
        }
    }

    /** A poised hit lands without restarting or rescaling the sweep, even when the setting has changed since its start. */
    @Test void aPoisedHitDoesNotRescaleARunningSweep() {
        for (boolean assisted : new boolean[]{false, true}) {
            assist(assisted);
            bossRoom();
            startSweep();
            toggleAssist();
            assertSweep(assisted ? SWEEP_ASSISTED : SWEEP, timeSweep(STEP, true), STEP, "a poised hit on the sweep of " + assisted);
            assertEquals(11, boss.energy(), "the hit landed");
        }
    }

    /** The hero, at the sweep's far end, walks away {@code delay} seconds into the wind-up; true when he is never hit. */
    private boolean walksAwayFromTheSweep(float delay, int fps) {
        bossRoom();
        startSweep();
        for (int f = 0; boss.getState() == Boss.State.NORMAL; f++) {
            if (f / (float) fps >= delay) h.held.add(Input.Keys.A);
            step(1f / fps);
            if (level.player.isGotHit()) break;
        }
        h.held.clear();
        return !level.player.isGotHit();
    }

    @Test void theHeroCanWalkOutOfTheSweep() {
        for (int fps : RATES) {
            assist(false);
            assertTrue(walksAwayFromTheSweep(0, fps), "at once, " + fps + " fps");
            assertTrue(walksAwayFromTheSweep(.15f, fps), "after a short reaction, " + fps + " fps");
            assertFalse(walksAwayFromTheSweep(SWEEP + .02f, fps), "too late without the assist, " + fps + " fps");
            assist(true);
            assertTrue(walksAwayFromTheSweep(SWEEP + .02f, fps), "the assist leaves that much longer, " + fps + " fps");
        }
    }

    /**
     * The hero swings as the boss is interrupted, so the whole swing locks him, then leaves with a jump {@code delay} seconds
     * after the interruption; true when the counter never hits him.
     */
    private boolean jumpsAwayFromTheCounter(float delay, int fps) {
        bossRoom();
        boss.facingRight = false;
        level.player.facingRight = true;
        h.pressed.add(Input.Keys.K);
        interrupt();
        atTheAxe(); // the counter's box now: it reaches higher than the sweep's
        for (int f = 0; f < fps * 4 && boss.isCounterSequence() && !level.player.isGotHit(); f++) {
            if (f == (int) Math.ceil(delay * fps)) { h.pressed.add(Input.Keys.J); h.held.add(Input.Keys.J); h.held.add(Input.Keys.A); }
            step(1f / fps);
            h.held.remove(Input.Keys.J);
        }
        h.held.clear();
        return !level.player.isGotHit();
    }

    @Test void theHeroCanJumpAwayFromTheCounter() {
        float afterTheSwing = Player.ATTACK_SECONDS + .05f, late = RECOIL + COUNTER + .05f;
        for (int fps : RATES) {
            assist(false);
            assertTrue(jumpsAwayFromTheCounter(afterTheSwing, fps), "after the swing, " + fps + " fps");
            assertFalse(jumpsAwayFromTheCounter(late, fps), "too late without the assist, " + fps + " fps");
            assist(true);
            assertTrue(jumpsAwayFromTheCounter(afterTheSwing, fps), "assisted, after the swing, " + fps + " fps");
            assertTrue(jumpsAwayFromTheCounter(late, fps), "the assist leaves that much longer, " + fps + " fps");
        }
    }
}
