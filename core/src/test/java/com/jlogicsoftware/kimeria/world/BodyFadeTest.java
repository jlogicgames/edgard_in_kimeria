package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Leech;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.BodyEnemy;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What {@code BodyEnemy} does with a body's colour and fade, written with the numbers of D101 and D117 and not with its constants, so that
 * moving the code cannot move the numbers unseen (#977, the faults the review of #1056 found that no monster test saw): a lying body never
 * darkens; the fade starts .3 s after the kill and takes .6 s, for the Owl and the Magpie from the landing and not from the kill; it goes on
 * through a burn (it does not fall to 0); the char runs from white to .15 over the burn's .3 s, and is not there at once.
 */
class BodyFadeTest {
    private static final float STEP = HeadlessLevelHarness.STEP, DELAY = .3f, FADE = .6f, BURN = .3f, CHAR = .15f;
    private static final int WARM_UP = 60;

    private record Mon(String name, String map, Class<? extends Enemy<?>> type, boolean bird) {
        Enemy<?> find(Level level) {
            for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
            throw new AssertionError(map + ": no " + name);
        }
    }

    private static final List<Mon> MONSTERS = List.of(
        new Mon("Beetle", "beetle-test", Beetle.class, false), new Mon("Hedgehog", "hedgehog-test", Hedgehog.class, false),
        new Mon("Snail", "snail-test", Snail.class, false), new Mon("Owl", "owl-test", Owl.class, true),
        new Mon("Magpie", "magpie-test", Magpie.class, true), new Mon("FlyingBeetle", "flying-beetle-test", FlyingBeetle.class, false),
        new Mon("Spider", "spider-test", Spider.class, false), new Mon("Wolf", "wolf-test", Wolf.class, false),
        new Mon("Frog", "frog-test", Frog.class, false), new Mon("Leech", "leech-test", Leech.class, false));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final DrawLog log = new DrawLog();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static float fadeAt(float seconds) { return Math.min(1f, Math.max(0f, (seconds - DELAY) / FADE)); }
    private static float charAt(float seconds) { return 1f - (1f - CHAR) * Math.min(1f, seconds / BURN); }

    private Level killed(Mon mon) {
        Level level = harness.roomOf(mon.map(), 0);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) level.update(STEP);
        mon.find(level).collidedWithActor(true);
        return level;
    }

    private void frame(Level level, Enemy<?> m) {
        level.update(STEP);
        log.clear();
        if (!m.isRemoved()) m.render(log);
    }

    /** Runs until the fade has run for {@code age} frames: from the kill, or for a bird from its landing (a body from the kill on, D291, it starts to fade on the floor). */
    private void runUntilAge(Mon mon, Level level, Enemy<?> m, int age) {
        int landed = -1;
        for (int f = 1; f <= 400; f++) {
            frame(level, m);
            if (landed < 0 && m.isOnGround()) landed = f;
            if ((mon.bird() ? landed < 0 ? 0 : f - landed + 1 : f) >= age) return;
        }
        fail(mon.name() + " never reached age " + age);
    }

    @Test void aLyingBodyNeverDarkensAndFadesFromThirtyHundredthsOverSixTenths() {
        for (Mon mon : MONSTERS) {
            Level level = killed(mon);
            BodyEnemy<?> m = (BodyEnemy<?>) mon.find(level);
            int landed = -1;
            for (int f = 1; f <= 400; f++) {
                frame(level, m);
                if (landed < 0 && m.isOnGround()) landed = f;
                int age = mon.bird() ? (landed < 0 ? 0 : f - landed + 1) : f;
                if (age > 90) break;
                float want = mon.bird() && landed < 0 ? 0 : fadeAt(age * STEP);
                assertEquals(want, m.bodyFade(), 2e-5f, mon.name() + " frame " + f + " (age " + age + "): the fade");
                assertEquals(1f, log.darkest, 0f, mon.name() + " frame " + f + ": a lying body keeps its live colour");
                if (age > 0 && age * STEP < DELAY - 1e-4f) assertEquals(0f, m.bodyFade(), 1e-6f, mon.name() + ": the active frame holds for .3 s");
            }
            assertEquals(1f, m.bodyFade(), 0f, mon.name() + ": settled into the body sheet");
        }
    }

    @Test void aBirdFadesFromItsLandingAndNotFromTheKill() {
        for (Mon mon : MONSTERS) {
            if (!mon.bird()) continue;
            Level level = killed(mon);
            BodyEnemy<?> m = (BodyEnemy<?>) mon.find(level);
            int fell = 0;
            for (int f = 1; f <= 200 && !m.isOnGround(); f++) { frame(level, m); fell++; assertEquals(0f, m.bodyFade(), 0f, mon.name() + " frame " + f + ": nothing fades while it falls"); }
            assertTrue(m.isOnGround() && fell >= 2, mon.name() + ": it lands after falling for a few frames (" + fell + ")");
            assertEquals(0f, m.bodyFade(), 0f, mon.name() + ": at the landing the fade is at 0");
            for (int f = 0; f < (int) Math.ceil(DELAY / STEP) - 1; f++) { frame(level, m); assertEquals(0f, m.bodyFade(), 1e-6f, mon.name() + ": and it holds for .3 s from the landing"); }
        }
    }

    @Test void theFadeGoesOnThroughABurnAndTheCharRunsOverTheBurn() {
        for (Mon mon : MONSTERS) {
            Level level = killed(mon);
            BodyEnemy<?> m = (BodyEnemy<?>) mon.find(level);
            int age = 40;
            runUntilAge(mon, level, m, age);
            float before = m.bodyFade();
            assertTrue(before > 0 && before < 1, mon.name() + ": burnt in the middle of its fade (" + before + ")");
            m.burnUp();
            int last = 0;
            for (int b = 1; b <= 20 && !m.isRemoved(); b++) {
                frame(level, m);
                if (m.isRemoved()) break;
                last = b;
                assertEquals(fadeAt((age + b) * STEP), m.bodyFade(), 3e-5f, mon.name() + " burn frame " + b + ": the fade goes on and does not drop to 0");
                assertTrue(m.bodyFade() >= before, mon.name() + " burn frame " + b + ": it never falls back");
                assertEquals(charAt(b * STEP), log.darkest, 2e-3f, mon.name() + " burn frame " + b + ": the char is " + charAt(b * STEP) + ", not at once");
            }
            assertTrue(last >= 15 && last <= 19, mon.name() + ": it burns for .3 s (" + last + " frames drawn)");
        }
    }

    @Test void aBodyBurntBeforeItsFadeBeginsDarkensFromWhite() {
        for (Mon mon : MONSTERS) {
            Level level = killed(mon);
            BodyEnemy<?> m = (BodyEnemy<?>) mon.find(level);
            for (int f = 0; f < 3; f++) frame(level, m);   // a bird is still in the air here, and burns there too (D291)
            m.burnUp();
            frame(level, m);
            assertEquals(charAt(STEP), log.darkest, 2e-3f, mon.name() + ": the first frame of a burn is nearly white");
            assertTrue(m.bodyFade() < .01f, mon.name() + ": and still the active frame");
        }
    }
}
