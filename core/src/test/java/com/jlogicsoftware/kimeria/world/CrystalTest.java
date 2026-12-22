package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.Crystal;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The watching crystal (#1165, D311), in a test room in place of its owl: the clock, the splinter and what stops it, the load checks. */
class CrystalTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 320;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Level level;
    private Crystal crystal;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.playSounds = true;
        level = harness.roomOf("owl-test", 0);
        level.objects.removeIf(Owl.class::isInstance);
        crystal = new Crystal(harness.assets(), level.player, level.ground, harness.game().trapWarnings(), 496, 64, 0);
        crystal.setListener(new TrapCues(harness.game(), level.fx, level.vines));
        level.objects.add(crystal);
        place(600);
    }

    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private void place(float cx) {
        level.player.position.set(cx - HeroBody.CENTRE, FLOOR - 48);
        level.player.velocity().setZero();
        harness.held.clear();
    }

    private void frame() { level.update(STEP); harness.pressed.clear(); }

    private void until(Watch.Part part) {
        for (int f = 0; f < 720 && crystal.watch().part() != part; f++) frame();
        assertEquals(part, crystal.watch().part());
    }

    private boolean struckWalking(float seconds) {
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < Math.round(seconds / STEP) + 3; f++) { frame(); if (level.player.isGotHit()) return true; }
        return false;
    }

    @Test void itsClockIsTheOwls() {
        float t = 0;
        while (crystal.watch().part() == Watch.Part.SHUT) { frame(); t += STEP; }
        assertEquals(Watch.SHUT_SECONDS, t, STEP * 2);
        until(Watch.Part.OPEN);
        assertTrue(harness.sounds.contains("crystal_hum"), "its own light, never the owl's creak");
        assertTrue(harness.sounds.contains("crystal_chime"));
        assertFalse(harness.sounds.stream().anyMatch(s -> s.startsWith("owl_")));
    }

    @Test void aHeroWhoStandsStillIsNeverShotAndOneWhoWalksIs() {
        until(Watch.Part.OPEN);
        for (int f = 0; f < 30; f++) frame();
        assertFalse(level.player.isGotHit());
        assertFalse(crystal.isShooting());
        assertTrue(struckWalking(Watch.STRIKE_SECONDS));
        assertTrue(harness.sounds.contains("crystal_shot"));
    }

    @Test void walkingInTheDarkIsFree() {
        assertFalse(struckWalking(1f));
    }

    @Test void theShotSpendsTheLightAndABrokenSplinterStrikesNobody() {
        until(Watch.Part.OPEN);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && !crystal.isShooting(); f++) frame();
        assertEquals(Watch.Part.SHUT, crystal.watch().part());
        assertTrue(crystal.isBreakable());
        crystal.breakApart(false);
        harness.held.clear();
        for (int f = 0; f < 30; f++) frame();
        assertFalse(level.player.isGotHit());
        assertTrue(harness.sounds.contains("crystal_burst"));
    }

    /** A slab put across the splinter's way once it has left the crystal. */
    private boolean shotAtASlab(boolean oneWay) {
        until(Watch.Part.OPEN);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && !crystal.isShooting(); f++) frame();
        assertTrue(crystal.isShooting());
        level.ground.collisionBlocks.add(oneWay ? CollisionBlock.platform(384, 176, 384, 16) : CollisionBlock.plain(384, 176, 384, 16));
        harness.held.clear();
        for (int f = 0; f < 40 && !level.player.isGotHit(); f++) frame();
        return level.player.isGotHit();
    }

    @Test void solidRockShattersTheSplinter() {
        assertFalse(shotAtASlab(false));
        assertTrue(harness.sounds.contains("crystal_burst"));
    }

    @Test void aOneWayLedgeDoesNotStopIt() {
        assertTrue(shotAtASlab(true));
    }

    @Test void theLightDrainsBackWhenItGoesDark() {
        until(Watch.Part.OPEN);
        until(Watch.Part.SHUT);
        assertTrue(crystal.isDraining());
        for (int f = 0; f < 20; f++) frame();
        assertFalse(crystal.isDraining());
    }

    @Test void aFireballBreaksItForTheAttempt() {
        Rectangle scratch = new Rectangle();
        assertFalse(crystal.hitByFireball(new Rectangle(0, 0, 8, 8), scratch), "a ball elsewhere");
        assertTrue(crystal.hitByFireball(new Rectangle(crystal.heartX(), crystal.heartY(), 8, 8), scratch));
        assertTrue(crystal.isBroken());
        assertFalse(crystal.hitByFireball(new Rectangle(crystal.heartX(), crystal.heartY(), 8, 8), scratch), "the next ball flies on");
        for (int f = 0; f < 400; f++) frame();
        assertFalse(struckWalking(1f));
    }

    @Test void aRetryGivesAWholeCrystalWithItsClockFromTheStart() {
        Level den = harness.room("forest-4", "forest-scar");
        Rectangle way = den.roomLayout.decoyNamed("forest-scar-den").rect();
        den.player.position.set(way.x + way.width / 2 - HeroBody.CENTRE, way.y);
        den.beginLeaving();
        den.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertTrue(den.inSideRoom());
        Crystal first = firstCrystal(den);
        assertTrue(first.shatter());
        den.resetCurrentRoom(den.player);
        Crystal again = firstCrystal(den);
        assertNotSame(first, again);
        assertFalse(again.isBroken());
        assertEquals(Watch.Part.SHUT, again.watch().part());
        assertEquals(0, again.watch().clock(), STEP);
    }

    private static Crystal firstCrystal(Level room) {
        for (var e : room.objects) if (e instanceof Crystal c) return c;
        throw new AssertionError("no crystal in the room");
    }

    @Test void theLoadChecksHold() {
        Rectangle room = new Rectangle(0, 0, 1024, 368);
        Map<String, Rectangle> standing = new LinkedHashMap<>(Map.of("entrance", new Rectangle(81, 292, 14, 28)));
        List<Rectangle> solids = List.of(new Rectangle(0, FLOOR, 1024, 48)), floors = new ArrayList<>(solids);
        floors.add(new Rectangle(480, 96, 64, 16));
        assertNull(Crystal.problem(496, 64, 32, 32, "", true, floors, solids, room, standing));
        assertTrue(Crystal.problem(496, 64, 32, 32, "", false, floors, solids, room, standing).contains("only in a cave"));
        assertTrue(Crystal.problem(496, 64, 32, 32, "4.0", true, floors, solids, room, standing).contains("phase"));
        assertTrue(Crystal.problem(496, 64, 32, 32, "", true, solids, solids, room, standing).contains("no ledge"));
        assertTrue(Crystal.problem(224, 64, 32, 32, "", true, List.of(new Rectangle(208, 96, 64, 16), solids.get(0)), solids, room, standing)
            .contains("sees the entrance"));
    }

    @Test void theLongerWarningsLengthenTheLighting() throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(harness.game().trapWarnings(), true);
        crystal.watch().restart();
        until(Watch.Part.WARNING);
        assertEquals(.8f, crystal.watch().warningTotal(), 1e-4f);
        until(Watch.Part.OPEN);
        assertTrue(harness.sounds.contains("crystal_hum_long"));
    }
}
