package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #852 (D206, amending D123): in {@code forest-gate} the exit portal is not there until a lever opens it. The portal is dormant at the room's
 * start, the pull grows it from the centre of its oval in {@link PortalFx#GROW_SECONDS}, the exit is live only when it has grown, and a death, a
 * restart or a collection return shuts it again. No state leaks to a room that has no gate.
 */
class ForestGateTest {
    private static final String MAP = "forest-2", ROOM = "forest-gate";
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int GROW_FRAMES = Math.round(PortalFx.GROW_SECONDS / STEP);
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.visualEffects(true); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); harness.restoreGlobals(); }

    private Level gate() { return harness.room(MAP, ROOM); }

    private Player freshPlayer() { return new Player(harness.assets(), harness.game(), 0, 0); }

    private static void standOnExit(Level level) {
        level.player.position.set(level.portal().centreX() - level.player.size.x / 2, level.portal().centreY() - level.player.size.y / 2);
    }

    private static void run(Level level, int frames) { for (int i = 0; i < frames; i++) level.update(STEP); }

    @Test void theExitIsNotThereAtTheStartOfTheRoom() {
        Level level = gate();
        assertTrue(level.exitGated() && level.exitDormant() && !level.exitLive());
        assertTrue(level.portal().placed() && level.portal().dormant(), "the portal has its place and shows nothing");
        run(level, 120);
        assertEquals(0, level.portal().motes().count() + level.portal().light().count(), "a dormant portal spawns no light and no sparks");
        standOnExit(level);
        assertFalse(level.atRoomExit(), "walking onto the bare wall does nothing");
        run(level, 30);
        assertFalse(level.atRoomExit());
        assertEquals(1, level.triggers.size(), "one lever");
    }

    @Test void thePullGrowsThePortalAndTheExitGoesLiveOnlyWhenItIsGrown() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        assertFalse(level.exitDormant());
        assertTrue(level.portal().growing() && !level.exitLive(), "the portal starts from a point");
        assertEquals(PortalFx.GROW_FROM, level.portal().scale(), 1e-4f);
        float last = 0;
        for (int i = 0; i < GROW_FRAMES / 2; i++) {
            level.update(STEP);
            standOnExit(level);
            assertTrue(level.portal().scale() >= last, "the oval only grows");
            last = level.portal().scale();
        }
        assertFalse(level.exitLive(), "half way, the hero standing on the exit is not through yet");
        assertFalse(level.atRoomExit());
        run(level, GROW_FRAMES / 2 + 2);
        assertTrue(level.portal().grown() && level.exitLive(), "a second after the pull the portal is full size and the exit is live");
        assertEquals(1f, level.portal().scale(), 0f);
        standOnExit(level);
        assertTrue(level.atRoomExit());
        assertTrue(level.portal().motes().count() > 0 && level.portal().light().count() > 0, "it shows light once open");
    }

    @Test void theGrowStartsFromTheCentreOfTheOval() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        run(level, 6);
        PortalFx p = level.portal();
        assertTrue(p.scale() < .5f);
        assertTrue(p.motes().count() > 0);
        for (int i = 0; i < p.motes().count(); i++) {
            float u = (p.motes().x(i) - p.centreX()) / (p.radiusX() * 2.2f * p.scale() + 1f), v = (p.motes().y(i) - p.centreY()) / (p.radiusY() * 2.2f * p.scale() + 1f);
            assertTrue(u * u + v * v <= 1.001f, "a mote spawned early in the grow lies round the small oval, not the full one");
        }
    }

    @Test void thePullPlaysItsSoundOnceAndASecondPullDoesNothing() {
        harness.playSounds = true;
        Level level = gate();
        harness.sounds.clear();
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES / 2);
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES);
        assertEquals(1, harness.sounds.stream().filter("portal_open"::equals).count(), "the portal's sound plays once, for the first pull only: " + harness.sounds);
        assertTrue(level.exitLive(), "a second pull does not restart the grow");
    }

    @Test void theLeverIsPulledByTheHeroBesideIt() {
        Level level = gate();
        Lever lever = level.objects.stream().filter(o -> o instanceof Lever).map(o -> (Lever) o).findFirst().orElseThrow();
        assertFalse(lever.isUp(), "the lever starts off");
        level.player.position.set(lever.trigger.centerX() - level.player.size.x / 2, lever.trigger.getY() + lever.trigger.getHeight() - level.player.size.y);
        level.update(STEP); // land and settle beside the lever
        harness.held.add(Input.Keys.W); harness.pressed.add(Input.Keys.W); // Up is read on a fresh press (D126)
        for (int i = 0; i < 30 && level.exitDormant(); i++) { level.update(STEP); harness.pressed.clear(); }
        harness.held.clear();
        assertFalse(level.exitDormant(), "Up beside the lever opens the portal");
        assertTrue(lever.isUp(), "the lever stays down once pulled");
        run(level, GROW_FRAMES + 2);
        assertTrue(level.exitLive());
    }

    @Test void aDeathOrARestartShutsThePortalAgain() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES + 2);
        assertTrue(level.exitLive());
        level.resetCurrentRoom(freshPlayer());
        assertTrue(level.exitDormant() && !level.exitLive() && level.portal().dormant(), "after the reset the portal is dormant again");
        assertEquals(0, level.portal().motes().count() + level.portal().light().count(), "and drops what it had");
        standOnExit(level);
        assertFalse(level.atRoomExit());
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES + 2);
        assertTrue(level.exitLive(), "the lever opens it again on the next try");
    }

    @Test void aDeathDuringTheGrowDoesNotLeaveItHalfOpen() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES / 3);
        level.resetCurrentRoom(freshPlayer());
        assertTrue(level.exitDormant() && !level.portal().growing());
        run(level, GROW_FRAMES * 2);
        assertFalse(level.exitLive(), "the clock of the grow does not run on after the reset");
        assertEquals(PortalFx.GROW_FROM, level.portal().scale(), 1e-4f);
    }

    @Test void nothingLeaksToTheRoomsAround() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES + 2);
        level.enterNextRoom(freshPlayer()); // forest-swing
        assertFalse(level.exitGated() || level.exitDormant(), "the next room has a plain exit or none");
        assertFalse(level.portal().dormant() || level.portal().growing());
        for (String name : new String[]{"forest-canopy", "forest-hollow"}) {
            Level other = harness.room(MAP, name);
            assertFalse(other.exitGated(), name);
            assertTrue(other.exitLive(), name + ": a plain exit is live from the start");
            assertFalse(other.portal().dormant() || other.portal().growing(), name);
        }
    }

    @Test void theLeverStandsBeforeTheExitOnTheRoomsWalk() {
        Level level = gate();
        Lever lever = level.objects.stream().filter(o -> o instanceof Lever).map(o -> (Lever) o).findFirst().orElseThrow();
        assertEquals(96f, level.portal().centreX() - lever.trigger.centerX(), 16f, "the lever stands about 96 px (128 before #947) before the exit (card, D105)");
        assertTrue(lever.trigger.centerX() < level.portal().centreX() - level.portal().radiusX(), "the lever lies before the exit on the walk");
    }
}
