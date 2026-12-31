package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The Swamp's living decor (D344) through the real {@link Level}: what a passer moves, what a wave of the black water moves, and that nothing moves by itself. */
class SwampDecorTest {
    private static final int HUMMOCK_ROOM = 3; // of the trial level
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;
    private Hummock post;
    private Rectangle water;

    @BeforeEach void setUp() {
        h.setUp();
        level = new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), "swamp-trial", Rectangle::new);
        for (int i = 0; i < HUMMOCK_ROOM; i++) level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        level.roomRipple().clear();
        post = (Hummock) level.ground.fallingPlatforms.stream().filter(Hummock.class::isInstance).findFirst().orElseThrow();
        water = level.bogs.stream().map(b -> new Rectangle(b.position.x, b.position.y, b.size.x, b.size.y)).filter(w -> w.x < post.centerX() && w.x + w.width > post.centerX()).findFirst().orElseThrow();
    }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Decor put(String kind, float x, float bottom, float w, float height) {
        Decor d = new Decor(h.assets(), kind, x, bottom - height, w, height, false);
        level.decor.add(d);
        return d;
    }

    private Decor pad(float x) { return put("lily-pad", x, water.y, 20, 4); }

    /** The hero at rest with his middle over {@code x} and his feet at {@code y}. */
    private void stand(float x, float y) {
        Rectangle b = level.player.hitboxBounds();
        level.player.position.add(x - b.width / 2 - b.x, y - b.y - b.height);
        level.player.velocity.setZero();
    }

    private void run(float seconds) { for (int i = 0; i < seconds / STEP; i++) level.update(STEP); }

    /** Seconds until {@code d} moves, or infinity. */
    private float moves(Decor d, float within) {
        for (int i = 1; i <= within / STEP; i++) { level.update(STEP); if (d.playing()) return i * STEP; }
        return Float.POSITIVE_INFINITY;
    }

    @Test void nothingMovesWithoutAPasserOrAWave() {
        Decor[] all = {pad(water.x + 2), put("duckweed", water.x + 2, water.y, 24, 2), put("cattail", 60, 304, 32, 44), put("cotton-grass", 100, 304, 28, 26), put("ledum", 130, 304, 32, 24)};
        for (int i = 0; i < 300; i++) {
            level.update(STEP);
            for (Decor d : all) { assertFalse(d.playing(), d.kind()); assertEquals(0, d.swayAngle(), 0f, d.kind()); }
        }
    }

    @Test void aLoadedHummockRocksTheLeavesOfItsWaterTheNearerFirstAndTheySettle() {
        Decor near = pad(post.position.x - 22), far = pad(water.x + water.width - 21);
        run(.5f);
        stand(post.centerX(), post.position.y);
        float nearAt = Float.POSITIVE_INFINITY, farAt = nearAt, tilt = 0;
        for (int i = 1; i <= 60; i++) {
            level.update(STEP);
            if (near.playing() && nearAt > i * STEP) nearAt = i * STEP;
            if (far.playing() && farAt > i * STEP) farAt = i * STEP;
            tilt = Math.min(tilt, near.swayAngle());
        }
        assertTrue(nearAt < farAt, near.centerX() + " at " + nearAt + ", " + far.centerX() + " at " + farAt);
        assertTrue(tilt < -5, "the leaf left of the post tilts away from it: " + tilt);
    }

    @Test void theHeroFallingInStrikesTheWaterAndARockedLeafComesToRest() {
        Decor pad = pad(water.x + 2);
        stand(water.x + 40, water.y - 60);
        assertTrue(moves(pad, 2) < 2, "he went through the surface beside it");
        for (int i = 0; i < 5 / STEP; i++) pad.update(STEP);
        assertFalse(pad.playing());
        assertEquals(0, pad.swayAngle(), 0f);
    }

    @Test void aWaveFadesWithDistanceAndStaysInItsWater() {
        Decor dry = pad(water.x - 40);
        stand(post.centerX(), post.position.y);
        assertEquals(Float.POSITIVE_INFINITY, moves(dry, 2), "outside the water");
        Decor a = new Decor(h.assets(), "lily-pad", 100, 0, 20, 4, false), b = new Decor(h.assets(), "lily-pad", 100, 0, 20, 4, false);
        a.rock(80, 1);
        b.rock(80, .5f);
        for (int i = 0; i < 30; i++) { a.update(STEP); b.update(STEP); }
        assertEquals(a.swayAngle() / 2, b.swayAngle(), 1e-3f);
    }

    @Test void aPasserNeverMovesALeafAndAWaveNeverAPlant() {
        Decor pad = pad(water.x + 2), cattail = put("cattail", 60, 304, 32, 44);
        pad.notice(new Rectangle(pad.getX(), pad.getY(), 14, 28), 100);
        assertFalse(pad.playing());
        cattail.rock(50, 1);
        for (int i = 0; i < 60; i++) cattail.update(STEP);
        assertFalse(cattail.playing());
    }

    @Test void theCattailLetsDownGoOnlyWhenShakenOutOfItsRest() {
        Decor d = put("cattail", 60, 304, 32, 44);
        Rectangle hero = new Rectangle(70, 276, 14, 28);
        d.notice(hero, -100);
        assertEquals(-1, d.takeDown(), 0f);
        assertEquals(0, d.takeDown(), 0f, "once");
        for (int i = 0; i < 20; i++) d.update(STEP); // he has left it, and it still leans
        d.notice(hero, 100);
        assertEquals(0, d.takeDown(), 0f, "it is still moving: a hero who runs to and fro makes no cloud");
        assertEquals(0, put("cotton-grass", 100, 304, 28, 26).takeDown(), 0f);
    }

    @Test void theDownIsSixSpecksAndFadesAway() {
        level.fx.environment.clear();
        level.fx.environment.cattailDown(76, 260, 1);
        assertEquals(6, level.fx.environment.grit().count());
        for (int i = 0; i < 3 / STEP; i++) level.fx.environment.update(STEP);
        assertEquals(0, level.fx.environment.grit().count());
    }

    @Test void theWildRosemaryBrushesLikeTheBush() {
        Decor d = put("ledum", 60, 304, 32, 24);
        d.notice(new Rectangle(70, 276, 14, 28), 100);
        assertEquals(1, d.frameIndex());
        for (int i = 0; i < 46; i++) d.update(STEP);
        assertEquals(0, d.frameIndex());
    }
}
