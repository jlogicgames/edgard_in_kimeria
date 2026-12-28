package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.items.LeverDriven;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest answers a lever (#1228, D332): the lever turns at once, a wave of light runs through the grass, and what it moves sets off, is heard and glows when
 * the light has come. The card is in {@code docs/ART_DIRECTION.md}. World Y grows downward.
 */
class LeverMagicTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** The longest the player waits for the light, written out so that a longer one in the game fails (#1228). */
    private static final float LONGEST_WAIT = .3f;
    /** Measured 0.0 to 0.6 B/frame (2026-12-28); the ceiling is the 8 B of the other isolated effects. */
    private static final double CEILING = 8;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; h.invulnerable = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level room(String map, String name) {
        Level level = h.room(map, name, () -> view);
        view.set(level.ground.bounds());
        return level;
    }

    private Player hero() { return new Player(h.assets(), h.game(), 0, 0); }
    private static void run(Level level, float seconds) { for (int i = 0; i < Math.round(seconds / STEP); i++) level.update(STEP); }

    private static Array<Entity> driven(Level level, Trigger lever) {
        Array<Entity> out = new Array<>();
        level.linkedMechanismsInto(lever, out);
        return out;
    }

    private static boolean commanded(Entity thing) {
        return thing instanceof Ladder ladder ? ladder.isLowered() : thing instanceof Wall wall ? wall.isRaised() : ((Escalator) thing).isSwitchedOn();
    }

    /** Every lever of the game: its thing has the new state in the frame of the pull, stands as it was until the light comes, and that is never longer than 0.3 s. */
    @Test void everyLeverOfTheGameSendsItsLight() {
        TreeMap<String, Integer> frames = new TreeMap<>();
        for (String name : KimeriaGame.levelNames()) {
            Level level = h.roomOf(name, 0, () -> view);
            for (int r = 0; r < level.roomCount(); r++) {
                level.memory.room = r;
                level.resetCurrentRoom(hero());
                for (int t = 0; t < level.triggers.size(); t++) {
                    level.resetCurrentRoom(hero());
                    view.set(level.ground.bounds());
                    frames.put(level.currentRoomName(), waited(level, level.triggers.get(t)));
                }
            }
        }
        System.out.println("frames from the pull to the start: " + frames);
        assertEquals(10, frames.size(), "rooms with a lever: " + frames.keySet());
        for (var room : frames.entrySet()) assertTrue(room.getValue() >= 6 && room.getValue() * STEP <= LONGEST_WAIT + STEP, room + " frames");
        assertTrue(frames.get("forest-0-lever") < frames.get("forest-0-wall"), "a longer way takes longer: " + frames);
    }

    private int waited(Level level, Trigger lever) {
        String where = level.currentRoomName();
        Array<Entity> things = driven(level, lever);
        boolean[] before = new boolean[things.size], moving = new boolean[things.size];
        for (int i = 0; i < things.size; i++) { before[i] = commanded(things.get(i)); moving[i] = ((LeverDriven) things.get(i)).moving(); }
        level.activateTrigger(lever);
        assertTrue(level.magic.wave().running(), where + ": the wave runs from the frame of the pull");
        for (int i = 0; i < things.size; i++) {
            assertNotEquals(before[i], commanded(things.get(i)), where + ": the lever has turned");
            assertTrue(level.magic.tends(things.get(i)), where);
        }
        int frames = 0;
        while (things.size == 0 ? !level.portal().growing() : ((LeverDriven) things.get(0)).moving() == moving[0]) {
            for (int i = 0; i < things.size; i++) assertEquals(moving[i], ((LeverDriven) things.get(i)).moving(), where + ": both set off together");
            level.update(STEP);
            assertTrue(++frames < 60, where + ": the light never came");
        }
        for (int i = 0; i < things.size; i++) assertNotEquals(moving[i], ((LeverDriven) things.get(i)).moving(), where + ": both set off together");
        return frames;
    }

    @Test void theWaitGrowsWithTheWayBetweenItsTwoLimits() {
        assertEquals(.10f, LeverMagic.secondsFor(16), 1e-6);
        assertEquals(.18f, LeverMagic.secondsFor(-144), 1e-6);
        assertEquals(LONGEST_WAIT, LeverMagic.secondsFor(5000), 1e-6);
    }

    @Test void aThingGlowsWhileItMovesAndGoesDarkWhenItStands() {
        Level level = room("forest-0", "forest-0-wall");
        Wall wall = (Wall) driven(level, level.triggers.get(0)).get(0);
        run(level, 1);
        assertEquals(0, level.magic.strength(wall));
        level.activateTrigger(level.triggers.get(0));
        run(level, LONGEST_WAIT + LeverMagic.GLOW_SECONDS + 2 * STEP);
        assertEquals(1, level.magic.strength(wall));
        assertTrue(level.magic.motes().count() > 0, "light rises to it");
        run(level, wall.moveDurationSeconds() + LeverMagic.DARK_SECONDS);
        assertFalse(wall.moving());
        assertEquals(0, level.magic.strength(wall));
        run(level, 2);
        assertTrue(level.magic.motes().count() == 0 && !level.magic.wave().running() && level.magic.wave().sparks().count() == 0, "nothing stays lit");
        assertFalse(level.magic.tends(wall));
    }

    @Test void aLiftThatALeverStartedKeepsItsLightUntilALeverStopsIt() {
        Level level = room("forest-0", "forest-0-lever");
        Entity lift = driven(level, level.triggers.get(0)).get(0);
        level.activateTrigger(level.triggers.get(0));
        run(level, 10);
        assertEquals(1, level.magic.strength(lift));
        level.activateTrigger(level.triggers.get(0));
        assertTrue(((Escalator) lift).isRunning(), "it runs on until the light tells it to stop");
        run(level, 1);
        assertFalse(((Escalator) lift).isRunning());
        assertEquals(0, level.magic.strength(lift));
    }

    /** A lift with no lever has a weaker, steady light from the room's first frame, with no wave and no motes; the boss's lifts have none (D174). */
    @Test void aLiftThatRunsByItselfHasItsOwnSteadyLight() {
        Level level = room("forest-4", "forest-combs");
        for (int i = 0; i < 300; i++) {
            for (Escalator lift : level.ground.escalators) assertEquals(LeverMagic.OWN_LIGHT, level.magic.strength(lift), "a lift without a lever");
            level.update(STEP);
        }
        assertTrue(level.magic.motes().count() == 0 && !level.magic.wave().running());
        assertFalse(level.magic.tends(level.ground.escalators.get(0)));
        Level boss = room("forest-4", "forest-boss");
        assertTrue(boss.ground.escalators.stream().filter(BossLift.class::isInstance).allMatch(l -> boss.magic.strength(l) == 0));
    }

    /** No pull is lost: two within one wave leave the thing where it was, three move it. */
    @Test void pullsWithinOneWaveAllCount() {
        Level level = room("forest-0", "forest-0-ladder");
        Ladder ladder = level.ground.ladders.get(0);
        float raised = ladder.getY();
        for (int pulls = 2; pulls <= 3; pulls++) {
            h.sounds.clear();
            for (int i = 0; i < pulls; i++) { level.activateTrigger(level.triggers.get(0)); run(level, 2 * STEP); }
            run(level, 3);
            assertEquals(pulls == 3, ladder.isLowered());
            assertEquals(pulls == 3, ladder.getY() > raised, pulls + " pulls");
            assertEquals(pulls == 3 ? 1 : 0, h.sounds.stream().filter("ladder_move"::equals).count(), pulls + " pulls");
        }
    }

    /** A wave is never remembered: a room left in the middle of one has obeyed its lever, a room retried has not been pulled, and neither keeps any light. */
    @Test void aRoomLeftOrRetriedDuringAWaveKeepsNoLight() {
        Level level = room("forest-0", "forest-0-ladder");
        level.activateTrigger(level.triggers.get(0));
        run(level, 2 * STEP);
        level.memory.secure(level.player);
        level.resetCurrentRoom(hero());
        assertTrue(level.ground.ladders.get(0).isLowered(), "the pull was made");
        assertTrue(!level.magic.wave().running() && level.magic.wave().sparks().count() == 0);
        run(level, 3);
        assertFalse(level.ground.ladders.get(0).moving(), "and is obeyed with no light to wait for");

        Level retried = room("forest-0", "forest-0-ladder");
        float raised = retried.ground.ladders.get(0).getY();
        retried.activateTrigger(retried.triggers.get(0));
        run(retried, 2 * STEP);
        retried.resetCurrentRoom(hero());
        assertFalse(retried.magic.wave().running());
        run(retried, 2);
        assertEquals(raised, retried.ground.ladders.get(0).getY());
        assertEquals(0, retried.magic.strength(retried.ground.ladders.get(0)));
    }

    /** Every draw of {@code drawing}: x, y, width, height, and 1 for a piece of a picture, 0 for plain light. */
    private static List<float[]> draws(Consumer<Batch> drawing) {
        List<float[]> out = new ArrayList<>();
        drawing.accept((Batch) Proxy.newProxyInstance(LeverMagicTest.class.getClassLoader(), new Class<?>[] {Batch.class}, (self, method, args) -> {
            if (method.getName().equals("draw")) out.add(new float[] {(float) args[1], (float) args[2], (float) args[3], (float) args[4], args.length == 9 ? 1 : 0});
            return null;
        }));
        return out;
    }

    /** The light is on the turf the hero walks on, falls off in the blades under it, stands in the air over it, and is nowhere over a pit, where sparks leap. */
    @Test void theWaveLightsTheTurfAndLeapsAPit() {
        Level level = room("forest-0", "forest-0-stone");
        Trigger lever = level.triggers.get(0);
        Entity lift = driven(level, lever).get(0);
        assertTrue(Float.isNaN(level.ground.turfNear(lift.centerX() + 80, 304, GrassWave.STEP_MAX_PX)), "a pit lies between them");
        level.activateTrigger(lever);
        int crossed = 0, turf = 0, air = 0;
        for (int i = 0; i < 40; i++) {
            level.update(STEP);
            var sparks = level.magic.wave().sparks();
            for (int s = 0; s < sparks.count(); s++) if (sparks.x(s) > lift.getX() + lift.getWidth() && sparks.x(s) < lever.getX() - 16) crossed++;
            for (float[] d : draws(batch -> level.magic.renderGround(batch, level.map(), view))) {
                assertEquals(304f, level.ground.turfNear(d[0] + d[2] / 2, 304, GrassWave.STEP_MAX_PX), "light where no turf is, x " + d[0]);
                if (d[4] == 0) { assertTrue(d[1] < 304 && d[1] >= 280 && d[1] + d[3] <= 304, "the glow stands on the turf: " + d[1]); air++; }
                else if (d[1] == 304) { assertEquals(GrassWave.TURF_PX, d[3]); turf++; }
                else assertTrue(d[1] >= 304 + GrassWave.TURF_PX && d[1] + d[3] <= 320, "only the blades under the turf: " + d[1]);
            }
        }
        assertTrue(crossed > 0, "sparks cross the pit");
        assertTrue(turf > 0 && air > 0, "the turf and the air over it are lit: " + turf + ", " + air);
    }

    @Test void aWallOnItsWayIsDrawnWithItsLightAndADarkOneWithNone() {
        Level level = room("forest-0", "forest-0-wall");
        Entity wall = driven(level, level.triggers.get(0)).get(0);
        run(level, 1);
        assertTrue(draws(level.magic::renderBehind).isEmpty() && draws(level.magic::renderFront).isEmpty(), "dark before the pull");
        level.activateTrigger(level.triggers.get(0));
        run(level, 1);
        assertTrue(draws(level.magic::renderBehind).stream().anyMatch(d -> d[0] < wall.getX() && d[2] > wall.getWidth()), "a soft edge round it");
        List<float[]> front = draws(level.magic::renderFront);
        assertEquals(1, front.stream().filter(d -> d[4] == 1 && d[0] == wall.getX() && Math.abs(d[1] - wall.getY()) < .01f && Math.abs(d[3] - wall.getHeight()) < .01f).count(), "all its grooves");
        assertTrue(front.stream().anyMatch(d -> d[4] == 0 && d[1] == wall.getY() + wall.getHeight() && d[3] == 1), "a line of light under it");
    }

    /** A lift that a lever drives but that runs since the room began has only its own weak light: nothing answers a pull that was not made. */
    @Test void aLiftThatRanBeforeAnyPullHasOnlyItsOwnLight() {
        Level level = room("forest-1", "forest-1-lever");
        Entity lift = level.ground.escalators.get(0);
        run(level, 1);
        assertEquals(LeverMagic.OWN_LIGHT, level.magic.strength(lift));
        assertTrue(level.magic.motes().count() == 0 && !level.magic.tends(lift), "and the fairy still marks it");
    }

    @Test void aLiftSecuredInTheMiddleOfAWaveHasObeyedThePull() {
        Level level = room("forest-0", "forest-0-lever");
        level.activateTrigger(level.triggers.get(0));
        run(level, 2 * STEP);
        assertFalse(level.ground.escalators.get(0).isRunning(), "the light is still on its way");
        level.memory.secure(level.player);
        level.resetCurrentRoom(hero());
        assertTrue(level.ground.escalators.get(0).isSwitchedOn() && level.ground.escalators.get(0).isRunning(), "and is obeyed with no light to wait for");
    }

    /** World Y grows downward and a region is flipped: its v2 is its top. A strip drawn the wrong way round lit the knots of the wall where it has none (seen in the web build, 2026-12-28). */
    @Test void aStripOfAPictureIsDrawnTheRightWayUp() {
        TextureRegion picture = new TextureRegion() {
            @Override public float getU() { return .2f; }
            @Override public float getU2() { return .4f; }
            @Override public float getV() { return .8f; }   // the bottom
            @Override public float getV2() { return .6f; }  // the top
        };
        float[][] drawn = new float[1][];
        Batch batch = (Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Batch.class}, (self, method, args) -> {
            drawn[0] = new float[args.length - 1];
            for (int i = 1; i < args.length; i++) drawn[0][i - 1] = (float) args[i];
            return null;
        });
        GrassWave.strip(batch, picture, 10, 20, 4, 8, .25f, .5f, 0, .5f);
        assertArrayEquals(new float[] {10, 20, 4, 8, .25f, .6f, .3f, .7f}, drawn[0], 1e-6f, "the upper half: its top row at y");
        GrassWave.strip(batch, picture, 10, 20, 4, 8, 0, 1, .5f, 1);
        assertArrayEquals(new float[] {10, 20, 4, 8, .2f, .7f, .4f, .8f}, drawn[0], 1e-6f, "the lower half");
    }

    /** The light must be bright (D332): the first, softer build was refused as pale and hardly seen. */
    @Test void theWaveIsWhiteHotAtItsHeadAndStaysBrightBehindIt() {
        Level level = room("forest-0", "forest-0-wall");
        level.activateTrigger(level.triggers.get(0));
        run(level, 8 * STEP);
        assertEquals(1, level.magic.wave().strongestCore(), .05f, "a white head");
        run(level, LONGEST_WAIT - 8 * STEP + .4f);
        assertTrue(level.magic.wave().running() && level.magic.wave().strongestLight() > .25f, "0.4 s after the head the grass is still lit: " + level.magic.wave().strongestLight());
        Entity wall = driven(level, level.triggers.get(0)).get(0);
        run(level, .4f);
        assertFalse(level.magic.wave().running(), "the wave is over");
        assertTrue(draws(batch -> level.magic.renderGround(batch, level.map(), view)).stream().anyMatch(d -> d[4] == 1 && d[1] == 304 && d[0] >= wall.getX() && d[0] < wall.getX() + wall.getWidth()),
            "the grass under the wall on its way is lit");
    }

    @Test void theTurfIsFollowedOverStepsAndOffALedge() {
        Level gate = room("forest-2", "forest-gate");
        assertEquals(256f, gate.ground.turfNear(1500, 304, GrassWave.STEP_MAX_PX), "up the step to the portal");
        Level ledge = room("forest-1", "forest-1-lever");
        assertEquals(192f, ledge.ground.turfNear(216, 192, GrassWave.STEP_MAX_PX), "along the ledge the lever stands on");
        assertEquals(304f, ledge.ground.turfNear(300, 192, GrassWave.STEP_MAX_PX), "and off it to the floor");
        assertEquals(304f, ledge.ground.turfBelow(300, 200));
    }

    /** What is off the screen: the light runs out of the picture that way and is cut there, and the fairy points (D87). */
    @Test void theWaveToAThingOutOfSightIsCutAtTheEdgeOfThePicture() {
        Level level = room("forest-1", "forest-1-route");
        view.set(0, 0, 640, 368);
        level.activateTrigger(level.triggers.get(0));
        float farthest = 0;
        for (int i = 0; i < 40; i++) {
            level.update(STEP);
            var sparks = level.magic.wave().sparks();
            for (int s = 0; s < sparks.count(); s++) farthest = Math.max(farthest, sparks.x(s));
        }
        assertTrue(farthest > 600 && farthest < 700, "it left the picture at " + farthest);
    }

    @Test void aPullItsWaveItsLightAndTheirDrawingAllocateNothing() {
        pullsAllocateNothing("forest-1", "forest-1-lever");
        pullsAllocateNothing("forest-0", "forest-0-wall"); // its shake, its creak and knock, and the light in its grooves
    }

    private void pullsAllocateNothing(String map, String name) {
        Level level = room(map, name);
        NoopBatch batch = new NoopBatch();
        Trigger lever = level.triggers.get(0);
        Wall wall = driven(level, lever).get(0) instanceof Wall w ? w : null;
        int[] seen = new int[2];
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            if (i % 120 == 0) level.activateTrigger(lever);
            level.magic.update(STEP);
            level.mechanisms.update(STEP);
            for (int n = 0; n < level.ground.ladders.size(); n++) level.ground.ladders.get(n).update(STEP);
            if (wall != null) wall.update(STEP);
            level.fx.environment.shake().update(STEP);
            level.magic.renderGround(batch, level.map(), view);
            level.magic.renderBehind(batch);
            level.magic.renderFront(batch);
            seen[0] = Math.max(seen[0], level.magic.motes().count());
            seen[1] = Math.max(seen[1], level.magic.wave().sparks().count());
        });
        System.out.printf("ALLOCATION a lever's light in %s: %.1f B/frame (ceiling %.1f), at most %d motes and %d sparks%n", name, bytes, CEILING, seen[0], seen[1]);
        assertTrue(seen[0] > 0 && seen[0] < LeverMagic.MOTE_CAPACITY && seen[1] > 0 && seen[1] < GrassWave.SPARK_CAPACITY, "the pools are used and never full");
        assertTrue(bytes <= CEILING, "a pull allocates " + bytes + " B/frame");
    }
}
