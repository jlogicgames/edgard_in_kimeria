package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #852 (D206, amending D123): in {@code forest-gate} the exit portal is not there until a lever opens it. The portal is dormant at the room's
 * start, the pull grows it from the centre of its oval in {@link PortalFx#GROW_SECONDS}, the exit is live only when it has grown, and a death, a
 * restart or a collection return shuts it again. No state leaks to a room that has no gate.
 *
 * <p>Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestGateTest extends Forest2RouteHero {
    ForestGateTest() { super(WAIT_RUN_FRAMES); }

    private static final float FLOOR = 304;

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float GATE = RoomEdge.x("forest-2", "forest-gate");

    private static final String MAP = "forest-2", ROOM = "forest-gate";

    private static final int GROW_FRAMES = Math.round(PortalFx.GROW_SECONDS / STEP);

    private Level gate() { return h.room(MAP, ROOM); }

    private Player freshPlayer() { return new Player(h.assets(), h.game(), 0, 0); }

    private static void standOnExit(Level level) {
        level.player.position.set(level.portal().centreX() - level.player.size.x / 2, level.portal().centreY() - level.player.size.y / 2);
    }

    private static void run(Level level, int frames) { for (int i = 0; i < frames; i++) level.update(STEP); }

    @BeforeEach @Override protected void setUp() { super.setUp(); h.visualEffects(true); }
    @AfterEach @Override protected void tearDown() { Shaders.dispose(); SoftDot.dispose(); super.tearDown(); }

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
        h.playSounds = true;
        Level level = gate();
        h.sounds.clear();
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES / 2);
        level.activateTrigger(level.triggers.get(0));
        run(level, GROW_FRAMES);
        assertEquals(1, h.sounds.stream().filter("portal_open"::equals).count(), "the portal's sound plays once, for the first pull only: " + h.sounds);
        assertTrue(level.exitLive(), "a second pull does not restart the grow");
    }

    @Test void theLeverIsPulledByTheHeroBesideIt() {
        Level level = gate();
        Lever lever = level.objects.stream().filter(o -> o instanceof Lever).map(o -> (Lever) o).findFirst().orElseThrow();
        assertFalse(lever.isUp(), "the lever starts off");
        level.player.position.set(lever.trigger.centerX() - level.player.size.x / 2, lever.trigger.getY() + lever.trigger.getHeight() - level.player.size.y);
        level.update(STEP); // land and settle beside the lever
        h.held.add(Input.Keys.W); h.pressed.add(Input.Keys.W); // Up is read on a fresh press (D126)
        for (int i = 0; i < 30 && level.exitDormant(); i++) { level.update(STEP); h.pressed.clear(); }
        h.held.clear();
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
            Level other = h.room(MAP, name);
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

    // -- forest-gate: the leg-hold (teeth x 9876-9900), then the stone that strikes ahead (x 10004) --

    private static final float GATE_STONE_RIGHT = GATE + 644;

    /** Jumps the thorn root, strikes the RedMob, lets the leg-hold snap empty, stands short of the shards, holds Up by the lever and walks to the portal. */
    private Hero gateHero(boolean looks) {
        Sword sword = new Sword(true);
        float[] takeOffs = {GATE + 61, GATE + 136, GATE + 536, GATE + 711}; // the two blocks before the RedMob, the block after the jaws, the terrace at the portal (#974)
        int[] next = {0};
        return (level, me) -> {
            LegHold trap = level.objects.stream().filter(LegHold.class::isInstance).map(LegHold.class::cast).findFirst().orElseThrow();
            float teeth = trap.openBoxInto(new Rectangle()).x;
            boolean waits = right(me) < teeth && right(me) > teeth - 16 && trap.phase() != LegHold.Phase.SHUT;
            if (!waits && !(looks && ScriptedAnswers.shardsAhead(level))) walk(true);
            if (next[0] < takeOffs.length && me.x >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            if (level.player.canInteract()) h.held.add(Input.Keys.W);
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theGateRoomIsPassedFromEveryStart() { everyStartWaiting("forest-gate", level -> gateHero(true), 8.40f, 9.23f, WAIT_STARTS, GATE_STONE_RIGHT, 3f); }

    @Test void anEvenRunOverTheGatesShutJawsIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-gate");
        for (int delay = 0; delay < WAIT_STARTS; delay += 15) {
            assertEquals(-1, run(level, delay, l -> gateHero(false)), "start " + delay);
            Rectangle me = level.player.hitboxBounds();
            assertTrue(right(me) > GATE + 628 - 16 && me.x < GATE_STONE_RIGHT + 16 || me.x < GATE + 524, "under the column (or caught before it), start " + delay + ": " + me);
        }
    }

    /** He may stop between the snapped jaws and the shards (room for one hero), also on the shut jaws, which never open under a foot; the open jaws kill him. */
    @Test void theGatesSecondStopIsPastTheJaws() {
        Level level = h.room("forest-2", "forest-gate");
        for (float at : new float[]{GATE + 502, GATE + 510, GATE + 554, GATE + 574}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (var o : level.objects) if (o instanceof LegHold trap) trap.snapFromAfar();
            for (int f = 0; f < 12; f++) level.update(STEP);
            place(level, at, FLOOR);
            boolean stoneFell = false;
            for (int f = 0; f < 60 * 5; f++) { level.update(STEP); assertFalse(dead(level), "stopping with the left edge at x " + at + ", frame " + f); stoneFell |= find(level, FallingStone.class).isSpent(); }
            assertTrue(stoneFell, "the stone he waited for has come down, from x " + at);
        }
        for (float at : new float[]{GATE + 502, GATE + 510}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, at, FLOOR);
            level.update(STEP);
            assertTrue(dead(level), "on the open jaws, x " + at);
        }
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        FallingStone stone = find(level, FallingStone.class);
        assertTrue(stone.shardBounds().x - (GATE + 524) >= 2 * HeroBody.W, "room for one between the jaws and the shards");
    }
}
