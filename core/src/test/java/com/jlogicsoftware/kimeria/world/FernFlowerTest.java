package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.FernFlower;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The fern flower of the Swamp and the log its light wakes (#1267, D350; card: {@code docs/SWAMP_1.md}), in {@code swamp-fern}. World Y grows downward. */
class FernFlowerTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** The longest wait from the press to the log's first move, written out so that a longer one in the game fails (D332). */
    private static final float LONGEST_WAIT = .3f;
    /** The ceiling of the other isolated effects. */
    private static final double CEILING = 8;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();
    private Level level;
    private SunkenLog log;
    private Trigger bud;

    @BeforeEach void setUp() {
        h.setUp();
        h.playSounds = true;
        h.invulnerable = true;
        level = h.room("swamp-1", "swamp-fern", () -> view);
        view.set(level.ground.bounds());
        found();
    }

    @AfterEach void tearDown() { h.restoreGlobals(); }

    private void found() {
        log = (SunkenLog) level.ground.escalators.get(0);
        bud = level.triggers.get(0);
    }

    private FernFlower flower() { return (FernFlower) level.objects.stream().filter(FernFlower.class::isInstance).findFirst().orElseThrow(); }
    private void run(float seconds) { for (int i = 0; i < Math.round(seconds / STEP); i++) level.update(STEP); }

    /** The hero stands at the bud and presses once. */
    private void press() {
        level.player.position.x = bud.centerX() - level.player.getWidth() / 2;
        level.update(STEP);
        h.held.add(Input.Keys.W);
        h.pressed.add(Input.Keys.W);
        level.update(STEP);
        h.held.clear();
        h.pressed.clear();
    }

    @Test void theLightReachesTheLogWithinTheLimitAndBothAreHeardOnce() {
        run(1);
        float asleep = log.getY();
        assertFalse(flower().burns() || log.isRunning());
        h.sounds.clear();
        press();
        assertTrue(log.isSwitchedOn(), "the state changes in the frame of the press");
        int frames = 1;
        while (!log.isRunning()) { level.update(STEP); assertTrue(++frames < 60, "the light never came"); }
        assertTrue(frames * STEP >= FernFlower.FLIGHT_SECONDS && frames * STEP <= LONGEST_WAIT + STEP, frames + " frames");
        assertTrue(flower().burns(), "it burns before the log moves");
        run(SunkenLog.RISE_SECONDS + 2 * STEP);
        assertTrue(log.afloat() && log.getY() == asleep - SunkenLog.SUNK, "it is up");
        run(1);
        assertEquals(List.of("flower_open", "log_rise"), h.sounds.stream().filter(s -> s.equals("flower_open") || s.equals("log_rise")).toList());
    }

    @Test void whatIsLitStaysLitAndASecondPressDoesNothing() {
        press();
        run(2);
        assertTrue(bud.spent());
        h.sounds.clear();
        press();
        run(1);
        assertTrue(log.isRunning() && flower().burns());
        assertFalse(h.sounds.contains("flower_open"), "nothing answers a second press");
    }

    @Test void aDeathGrowsTheBudAgainAndSinksTheLog() {
        float asleep = log.getY();
        press();
        run(3);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        found();
        run(1);
        assertFalse(flower().burns() || bud.spent() || log.isRunning());
        assertEquals(asleep, log.getY());
    }

    /** The label over his head is there at the bud and gone once it burns. */
    @Test void theLabelShowsAtTheBudOnly() {
        run(1);
        assertEquals("", level.player.contextHint(), "none at the entrance");
        level.player.position.x = bud.centerX() - level.player.getWidth() / 2;
        level.update(STEP);
        assertTrue(level.player.contextHint().endsWith("Light - Fern flower"), level.player.contextHint());
        press();
        run(1);
        assertEquals("", level.player.contextHint());
    }

    /** As for a lever (D7): a room left with its flower alight is found so. */
    @Test void aRoomThatWasSecuredKeepsItsFlowerAlight() {
        press();
        run(3);
        level.memory.secure(level.player);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        found();
        level.update(STEP);
        assertTrue(flower().burns() && bud.spent() && log.isRunning(), "alight from the first frame");
    }

    /** The author, 2026-12-31: it hurries only when it is empty; it never runs off under a hero who stands on it or jumps from it. */
    @Test void withTheHeroItKeepsItsCalmPaceInAJumpToo() {
        press();
        run(1);
        Player hero = level.player;
        boolean jumped = false;
        while (log.getX() < 500 || log.riderVelocityX() < 0) level.update(STEP);
        hero.position.set(log.getX() + 20, log.getY() - hero.getHeight());
        for (int f = 0; f < 150; f++) {
            if (f == 40) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            h.pressed.clear();
            if (f == 60) h.held.clear();
            jumped |= f > 40 && !hero.isOnGround();
            if (f > 10) assertEquals(SunkenLog.CALM, Math.abs(log.riderVelocityX()), 2, "frame " + f);
        }
        assertTrue(jumped, "he jumped in this scenario");
    }

    /** Empty in the middle of its way it hurries; a hero who jumps at it from beside slows it before he lands, and once he stands elsewhere it hurries again. */
    @Test void itSlowsForAJumpAtItAndHurriesOnceHeIsGone() {
        press();
        Player hero = level.player;
        float floor = hero.position.y;
        while (Math.abs(log.riderVelocityX()) < SunkenLog.HURRY - 1) level.update(STEP);
        for (int f = 0; f < 30; f++) { // in the air beside it
            hero.position.set(log.getX() - 30, log.getY() - hero.getHeight() - 40);
            hero.velocity.set(0, -60);
            level.update(STEP);
        }
        assertTrue(log.his());
        assertEquals(SunkenLog.CALM, Math.abs(log.riderVelocityX()), 1);
        hero.position.set(424, floor);
        float fastest = 0;
        for (int f = 0; f < 400; f++) { level.update(STEP); fastest = Math.max(fastest, Math.abs(log.riderVelocityX())); }
        assertFalse(log.his());
        assertEquals(SunkenLog.HURRY, fastest, 1);
    }

    @Test void theFlowerTheLightAndTheLogDrawWithoutAllocation() {
        press();
        NoopBatch batch = new NoopBatch();
        FernFlower flower = flower();
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            flower.update(STEP);
            log.update(STEP);
            level.magic.update(STEP);
            flower.render(batch);
            log.render(batch);
            log.renderOverWater(batch);
            level.magic.renderWater(batch, view);
        });
        System.out.println("fern flower and log: " + bytes + " B/frame");
        assertTrue(bytes <= CEILING, bytes + " B/frame");
    }
}
