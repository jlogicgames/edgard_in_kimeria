package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The rolling trunk (#951, D221), driven headlessly through real {@link Level} updates on the fixture maps {@code rolling-trunk-*.tmx}.
 *
 * <p>{@code rolling-trunk-test}: a room 1024 wide, floor y 304, the hero entering at x 32; a hollow 32 wide and 48 deep at x 256-288; a
 * step up of 16 px at x 144-160 (the wall the trunk breaks on); the trigger line at x 384, 96 px past the hollow; the trunk at x 584-632
 * (centre 608) resting on a bump (top y 288, x 560-656), 224 px past the line; so it hops down 16 px at x 560 and rolls to the wall, where
 * its centre stops at 181. {@code -mirror} is the same room flipped; {@code -pit} has a pit 64 wide at x 144-208 instead of the wall;
 * {@code -steps} a bump 48 high with three steps of 16; {@code -bad} no hollow.
 */
class RollingTrunkTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, HOLLOW_LEFT = 256, HOLLOW_RIGHT = 288, HOLLOW_FLOOR = 352, TRIGGER = 384, CENTRE = 608, BUMP_TOP = 288, WALL_FACE = 160;
    private static final float WIDTH = 1024;
    /** The wall: the front of the circle meets the block's right face (x 160), so the centre stops 22 px (a radius) from it, rounded down to a whole pixel. */
    private static final float WALL_CENTRE = 181;
    /** A view over the whole room, so everything is in the camera's sight (D93), and one far from it. */
    private final Rectangle view = new Rectangle(0, 0, WIDTH, 368), elsewhere = new Rectangle(5000, 0, 640, 368);
    private Rectangle seen = view;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() throws Exception { setLonger(false); h.restoreGlobals(); }

    private Level room(String map) { return h.roomOf(map, 0, () -> seen); }
    private Level room() { return room("rolling-trunk-test"); }
    private RollingTrunk trunk(Level l) { return l.objects.stream().filter(RollingTrunk.class::isInstance).map(RollingTrunk.class::cast).findFirst().orElseThrow(); }
    private void frame(Level l) { l.update(STEP); h.pressed.clear(); }
    private void frames(Level l, int n) { for (int i = 0; i < n; i++) frame(l); }
    private boolean alive(Level l) { return !l.player.isGotHit(); }
    private float centreOf(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width / 2f; }

    /** Stands the hero still on the surface {@code floor} with his body's centre at {@code x}. */
    private void place(Level l, float x, float floor) {
        l.player.position.set(x - HeroBody.CENTRE, floor - 48);
        l.player.velocity().setZero();
        h.held.clear();
    }
    private void place(Level l, float x) { place(l, x, FLOOR); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    /** The hero stands on the hollow's side of the line, then on the other, for one frame each: the trigger, as walking over it does. Leaves the trunk in its warning. */
    private void trigger(Level l, float side) {
        place(l, TRIGGER - side * 30);
        frame(l);
        place(l, TRIGGER + side * 4);
        frame(l);
    }

    /** Frames from now until the trunk is {@code phase} (a limit as a failure). */
    private int until(Level l, RollingTrunk t, RollingTrunk.Phase phase, int limit) {
        for (int f = 0; f < limit; f++) { if (t.phase() == phase) return f; frame(l); }
        fail("the trunk never reached " + phase + ": " + t.phase() + " at " + t.travelled());
        return -1;
    }

    // -- the room and the card --

    @Test void theRoomHoldsOneTrunkAtRestOnItsBumpAndItNeverHarmsAtRest() {
        Level l = room();
        RollingTrunk t = trunk(l);
        assertEquals(RollingTrunk.Phase.REST, t.phase());
        assertEquals(-1, t.direction(), "it rolls towards the trigger line: -x");
        assertEquals(CENTRE, t.centreX(), 0.01f);
        assertEquals(BUMP_TOP, t.bottom(), 0.01f, "its bottom is on the bump's top");
        place(l, CENTRE + 30, BUMP_TOP); // on the bump beside it, never having been on the hollow's side
        frames(l, 120);
        assertTrue(alive(l), "a resting trunk is harmless");
        assertEquals(RollingTrunk.Phase.REST, t.phase(), "a hero who stood on the trunk's side of the line never saw the hollow, so nothing fires");
        for (float x = CENTRE - 20; x <= CENTRE + 20; x += 4) assertFalse(t.lethalTo(new Rectangle(x, BUMP_TOP - 28, 14, 28)), "at rest it kills nothing");
        assertTrue(h.sounds.isEmpty(), h.sounds.toString());
    }

    @Test void theCourseIsTheFloorItRollsOn() {
        RollingTrunk.Course c = trunk(room()).course();
        assertTrue(c.wall && !c.openEnded);
        assertEquals((int) (CENTRE - WALL_CENTRE), c.last, "it breaks 427 px of centre travel on, against the step at x 144-160");
        assertEquals(BUMP_TOP, c.level[0], "on its bump");
        assertEquals(FLOOR, c.level[c.last], "on the floor at the wall");
        assertEquals(FLOOR, c.level[(int) (CENTRE - 559)], "one pixel past the bump's edge it has hopped to the floor");
        assertEquals(1, c.hollows.size());
        assertArrayEquals(new float[] {HOLLOW_LEFT, HOLLOW_RIGHT, 48}, c.hollows.get(0), 0.01f, "the hollow: 32 wide, 48 deep");
        for (int i = (int) (CENTRE - HOLLOW_RIGHT); i < (int) (CENTRE - HOLLOW_LEFT); i++) assertEquals(FLOOR, c.level[i], "it rolls straight over the hollow at " + i);
    }

    @Test void theLethalCircleIs44PxAcrossWithItsCentre24PxOverTheFloor() {
        Level l = room();
        RollingTrunk t = trunk(l);
        place(l, TRIGGER - 30); frame(l); place(l, TRIGGER + 4); frame(l);
        until(l, t, RollingTrunk.Phase.ROLLING, 100);
        place(l, 40);
        frame(l);
        float cx = t.centreX(), cy = t.centreY();
        assertEquals(t.bottom() - 24, cy, 0.01f);
        // A 14x28 box standing so its nearest point is d px from the centre, straight above-right of it on the circle's diagonal.
        assertTrue(t.lethalTo(new Rectangle(cx - 7, cy - 21.9f - 28, 14, 28)), "21.9 px from the centre, straight above: lethal");
        assertFalse(t.lethalTo(new Rectangle(cx - 7, cy - 22.1f - 28, 14, 28)), "22.1 px: clear");
        assertTrue(t.lethalTo(new Rectangle(cx + 21.9f, cy, 14, 28)), "21.9 px to the side");
        assertFalse(t.lethalTo(new Rectangle(cx + 22.1f, cy, 14, 28)));
        assertEquals(22f, RollingTrunk.RADIUS);
        assertEquals(44f, RollingTrunk.LETHAL_DIAMETER);
    }

    // -- trigger and warning --

    @Test void theLineIsCrossedByTheBodysCentreOnceFromTheHollowsSide() {
        Level l = room();
        RollingTrunk t = trunk(l);
        place(l, TRIGGER - 0.5f);
        frames(l, 5);
        assertEquals(RollingTrunk.Phase.REST, t.phase(), "the centre short of the line");
        place(l, TRIGGER);
        frame(l);
        assertEquals(RollingTrunk.Phase.WARNING, t.phase(), "on the line");
        assertTrue(h.sounds.contains("deadfall_creak"), "the stake creaks: " + h.sounds);
    }

    @Test void aHeroFirstSeenPastTheLineDoesNotFireItUntilHeHasBeenOnTheHollowsSide() {
        Level l = room();
        place(l, TRIGGER + 40);
        frames(l, 60);
        assertEquals(RollingTrunk.Phase.REST, trunk(l).phase());
        place(l, TRIGGER - 10);
        frame(l);
        place(l, TRIGGER + 1);
        frame(l);
        assertEquals(RollingTrunk.Phase.WARNING, trunk(l).phase());
    }

    @Test void theWarningIs04sAndTheAssistDoublesItSampledOnce() throws Exception {
        for (boolean longer : new boolean[] {false, true}) {
            setLonger(longer);
            Level l = room();
            RollingTrunk t = trunk(l);
            trigger(l, 1);
            assertEquals(ExpectedWarnings.standard(longer), t.warningTotal(), 0.0001f);
            place(l, 40);
            int n = until(l, t, RollingTrunk.Phase.ROLLING, 200);
            assertEquals(ExpectedWarnings.standard(longer) / STEP, n, 1.5f, "frames of warning, longer=" + longer);
        }
    }

    @Test void theWarningRocksTheTrunkAgainstItsStakeAndTheStakeBendsThenSnaps() {
        Level l = room();
        RollingTrunk t = trunk(l);
        assertEquals(RollingTrunk.STAKE_WHOLE, t.stakeFrame());
        trigger(l, 1);
        place(l, 40);
        boolean rocked = false;
        int strained = -1;
        for (int f = 0; f < 40 && t.phase() == RollingTrunk.Phase.WARNING; f++) {
            if (Math.abs(t.rockOffset()) > 0) { rocked = true; assertEquals(-1f, Math.signum(t.rockOffset()), "it pushes towards the stake: -x"); }
            if (t.stakeFrame() == RollingTrunk.STAKE_STRAIN && strained < 0) strained = f;
            assertEquals(CENTRE, t.centreX(), 0.01f, "it has not moved yet");
            frame(l);
        }
        assertTrue(rocked, "it rocked");
        assertTrue(strained > 0, "the stake bent in the second half");
        assertEquals(RollingTrunk.STAKE_SNAPPED, t.stakeFrame());
        assertTrue(h.sounds.contains("platform_crack"), "the stake snaps: " + h.sounds);
        assertTrue(t.specks().count() > 0, "splinters of the stake");
    }

    // -- the roll --

    @Test void itRollsAt160PxPerSecondAtEveryFrameRate() {
        for (float dt : new float[] {1 / 30f, STEP, 1 / 144f}) {
            Level l = room();
            RollingTrunk t = trunk(l);
            trigger(l, 1);
            place(l, 40);
            while (t.phase() == RollingTrunk.Phase.WARNING) l.update(dt);
            float before = t.travelled();
            int n = (int) (0.5f / dt);
            for (int i = 0; i < n; i++) l.update(dt);
            assertEquals(160f * n * dt, t.travelled() - before, 1.0f, "px in " + n + " frames of " + dt);
        }
    }

    @Test void aHeroStandingInTheHollowIsSafeThroughTheWholeRollAtEveryFrameRate() {
        for (float dt : new float[] {1 / 30f, STEP, 1 / 144f}) {
            Level l = room();
            RollingTrunk t = trunk(l);
            trigger(l, 1);
            float lowest = 9999;
            place(l, (HOLLOW_LEFT + HOLLOW_RIGHT) / 2, HOLLOW_FLOOR);
            int guard = 0;
            while (t.phase() != RollingTrunk.Phase.BROKEN && guard++ < 2000) {
                l.update(dt);
                assertTrue(alive(l), "alive at travel " + t.travelled() + ", dt " + dt);
                assertTrue(l.player.hitboxBounds().y + l.player.hitboxBounds().height >= HOLLOW_FLOOR - 1, "he stands on the hollow's floor");
                lowest = Math.min(lowest, Math.abs(t.centreX() - (HOLLOW_LEFT + HOLLOW_RIGHT) / 2));
            }
            assertEquals(RollingTrunk.Phase.BROKEN, t.phase());
            assertTrue(lowest < 3, "it did roll right over him: " + lowest);
        }
        assertEquals(22f, RollingTrunk.SHELTER_CLEARANCE, "his head stands 22 px under the circle's lowest point");
    }

    @Test void aHeroStandingOnTheFloorBeyondTheHollowIsHit() {
        Level l = room();
        trigger(l, 1);
        place(l, 220);
        for (int f = 0; f < 600 && alive(l); f++) frame(l);
        assertFalse(alive(l), "waiting on the floor does not help");
    }

    @Test void aRunnerWhoKeepsRunningIsHit() {
        Level l = room();
        place(l, TRIGGER - 40);
        frame(l);
        for (int f = 0; f < 600 && alive(l); f++) { h.held.clear(); h.held.add(Input.Keys.D); frame(l); }
        assertFalse(alive(l), "he meets it on open floor");
        assertTrue(trunk(l).travelled() > 0 && trunk(l).phase() == RollingTrunk.Phase.ROLLING || trunk(l).phase() == RollingTrunk.Phase.BROKEN);
    }

    @Test void aRunnerWhoTurnsBackAtTheLineReachesTheHollowInTimeWithBothWarnings() throws Exception {
        for (boolean longer : new boolean[] {false, true}) {
            setLonger(longer);
            Level l = room();
            RollingTrunk t = trunk(l);
            place(l, TRIGGER - 6);
            frame(l);
            place(l, TRIGGER + 1);
            h.held.add(Input.Keys.D);
            frame(l);
            assertEquals(RollingTrunk.Phase.WARNING, t.phase());
            int inHollow = -1;
            for (int f = 0; f < 700 && t.phase() != RollingTrunk.Phase.BROKEN; f++) {
                h.held.clear();
                if (inHollow < 0) h.held.add(Input.Keys.A);
                frame(l);
                assertTrue(alive(l), "alive at frame " + f + ", longer=" + longer);
                Rectangle b = l.player.hitboxBounds();
                if (inHollow < 0 && b.y + b.height >= HOLLOW_FLOOR - 1 && b.x >= HOLLOW_LEFT && b.x + b.width <= HOLLOW_RIGHT) inHollow = f;
            }
            assertTrue(inHollow > 0, "he fell into the hollow, longer=" + longer);
            assertEquals(RollingTrunk.Phase.BROKEN, t.phase());
            // The hollow is 96 px from the line: about 0.75 s of running; the circle needs the warning and then 320 px at 160 px/s = 2 s.
            assertTrue(inHollow * STEP < 1.5f, "in the hollow after " + inHollow * STEP + " s, long before the trunk's " + (ExpectedWarnings.standard(longer) + 2f) + " s");
        }
    }

    /** The jump over it: the hero stands at x 220 on the floor (between the wall and the hollow) and presses jump on frame {@code f} after the stake snapped. */
    private boolean surviveJumpAt(int f) {
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 220);
        until(l, t, RollingTrunk.Phase.ROLLING, 100);
        for (int i = 0; i < f; i++) { place(l, 220); frame(l); }
        place(l, 220);
        h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J);
        for (int i = 0; i < 400 && t.phase() != RollingTrunk.Phase.BROKEN && alive(l); i++) { frame(l); h.held.remove(Input.Keys.J); }
        return alive(l);
    }

    @Test void aLateAndExactJumpClearsItAndTheWindowIsAboutAThirdOfASecond() {
        List<Integer> ok = new ArrayList<>();
        for (int f = 90; f <= 170; f++) if (surviveJumpAt(f)) ok.add(f);
        assertFalse(ok.isEmpty(), "a jump clears it");
        int first = ok.get(0), last = ok.get(ok.size() - 1);
        assertEquals(last - first + 1, ok.size(), "one window, no holes: " + ok);
        float seconds = ok.size() * STEP;
        assertTrue(seconds >= 0.15f && seconds <= 0.45f, "the window is " + ok.size() + " frames, " + seconds + " s (" + first + " to " + last + ")");
        assertFalse(surviveJumpAt(first - 4), "too early");
        assertFalse(surviveJumpAt(last + 4), "too late");
        assertFalse(surviveJumpAt(0), "a jump at the release lands in its path");
    }

    @Test void itHopsDownTheStepsOfItsBumpUnderGravity() {
        Level l = room("rolling-trunk-steps");
        RollingTrunk t = trunk(l);
        assertEquals(256f, t.bottom(), 0.01f);
        trigger(l, 1);
        place(l, 40);
        List<Float> bottoms = new ArrayList<>();
        int airborne = 0;
        for (int f = 0; f < 600 && t.phase() != RollingTrunk.Phase.BROKEN; f++) {
            frame(l);
            if (t.phase() != RollingTrunk.Phase.ROLLING) continue;
            float b = t.bottom();
            if (!bottoms.isEmpty()) assertTrue(b >= bottoms.get(bottoms.size() - 1) - 0.001f, "it only goes down");
            bottoms.add(b);
            if (b != 256f && b != 272f && b != 288f && b != 304f) airborne++;
        }
        assertEquals(304f, bottoms.get(bottoms.size() - 1), 0.001f, "it ends on the floor");
        assertTrue(airborne >= 9, "three drops of 16 px take frames in the air (16 measured): " + airborne);
        RollingTrunk.Course c = t.course();
        assertEquals(256f, c.level[0]); assertEquals(272f, c.level[49]); assertEquals(288f, c.level[65]); assertEquals(304f, c.level[81]);
    }

    @Test void itBreaksAtTheWallSeenAndHeardHitOrMiss() {
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 40);
        h.sounds.clear();
        until(l, t, RollingTrunk.Phase.BROKEN, 400);
        assertEquals(WALL_CENTRE, t.centreX(), 1.01f, "its front meets the block's face at x " + WALL_FACE);
        assertEquals(RollingTrunk.BREAK_CHIPS, t.specks().count(), "bark chips");
        assertTrue(h.sounds.contains("trunk_break"), h.sounds.toString());
        assertTrue(h.sounds.stream().filter("trunk_rumble"::equals).count() >= 6, "a rumble every 0.35 s while it rolled: " + h.sounds);
        assertTrue(l.fx.environment.shake().running(), "a light shake at the break");
        assertTrue(l.fx.environment.shake().currentAmplitude() > 0.75f * ScreenShake.TRUNK_AMPLITUDE_PX && l.fx.environment.shake().currentAmplitude() <= ScreenShake.TRUNK_AMPLITUDE_PX);
        place(l, WALL_CENTRE, FLOOR);
        frames(l, 30);
        assertTrue(alive(l), "the broken trunk leaves nothing lethal");
        assertFalse(t.lethalTo(l.player.hitboxBounds()));
        assertEquals(RollingTrunk.Phase.BROKEN, t.phase());
        for (int f = 0; f < 90; f++) frame(l);
        assertEquals(0, t.specks().count(), "the chips fade");
    }

    @Test void theBreakIsSilentAndStillWhenItIsOutOfView() {
        seen = elsewhere;
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 40);
        until(l, t, RollingTrunk.Phase.BROKEN, 400);
        assertTrue(h.sounds.isEmpty(), "nothing off screen is heard: " + h.sounds);
        assertFalse(l.fx.environment.shake().running(), "or shakes the picture");
        assertEquals(RollingTrunk.BREAK_CHIPS, t.specks().count(), "the chips are there all the same");
    }

    @Test void theShakeObeysTheOption() {
        h.screenShakeDisabled = true;
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 40);
        until(l, t, RollingTrunk.Phase.BROKEN, 400);
        assertEquals(0f, l.fx.environment.shake().offset(l.ground.bounds(), new Rectangle(0, 0, 640, 360)).len(), 0.0001f);
    }

    @Test void atAPitWiderThan32ItDropsAndBreaksOnTheLip() {
        Level l = room("rolling-trunk-pit");
        RollingTrunk t = trunk(l);
        RollingTrunk.Course c = t.course();
        assertFalse(c.wall);
        assertEquals((int) (CENTRE - 207), c.dropFrom, "the lip: the centre crosses x 208");
        assertEquals(c.dropFrom + (int) RollingTrunk.TIP_PX, c.last, "it tips on for 24 px, then breaks");
        trigger(l, 1);
        place(l, 40);
        until(l, t, RollingTrunk.Phase.BROKEN, 400);
        assertEquals(207 - RollingTrunk.TIP_PX, t.centreX(), 1.01f);
        assertTrue(t.bottom() > FLOOR + 5, "it fell off the lip as it broke: " + t.bottom());
        assertEquals(RollingTrunk.BREAK_CHIPS, t.specks().count());
        assertTrue(alive(l));
    }

    @Test void aPitOf32PxIsRolledOverAndOneOf33IsNot() {
        List<float[]> solids = new ArrayList<>(List.of(new float[] {0, 304, 100, 368}, new float[] {200, 304, 400, 368}));
        RollingTrunk.Course wide = RollingTrunk.course(300, 304, -1, solids, 0);
        assertEquals(0, wide.hollows.size(), "a pit 100 px wide is not rolled over");
        assertFalse(wide.wall);
        for (int width : new int[] {16, 32, 33, 48}) {
            List<float[]> two = List.of(new float[] {0, 304, 100, 368}, new float[] {100 + width, 304, 400, 368}, new float[] {100, 352, 100 + width, 368});
            RollingTrunk.Course c = RollingTrunk.course(300, 304, -1, two, 0);
            if (width <= 32) { assertEquals(1, c.hollows.size(), "width " + width + " is rolled over"); assertEquals(width, c.hollows.get(0)[1] - c.hollows.get(0)[0], 0.01f); assertEquals(48f, c.hollows.get(0)[2], 0.01f); }
            else { assertEquals(0, c.hollows.size(), "width " + width + " is a pit"); assertFalse(c.wall); assertEquals(300 - (100 + width - 1), c.dropFrom, "the lip"); }
        }
        List<float[]> tiny = List.of(new float[] {0, 304, 440, 368}, new float[] {460, 304, 1000, 368}, new float[] {440, 320, 460, 368});
        RollingTrunk.Course c = RollingTrunk.course(900, 304, -1, tiny, 0);
        assertEquals(1, c.hollows.size(), "a dip 16 deep and 20 wide is rolled over too");
        assertEquals(16f, c.hollows.get(0)[2], 0.01f);
    }

    @Test void aWallIsAStepUpOf16PxOrMoreAndAStepDownIsNever() {
        List<float[]> up = List.of(new float[] {0, 304, 1000, 368}, new float[] {300, 288, 340, 304});
        assertTrue(RollingTrunk.course(900, 304, -1, up, 0).wall, "16 up is a wall");
        List<float[]> down = List.of(new float[] {0, 320, 500, 368}, new float[] {500, 304, 1000, 368});
        RollingTrunk.Course c = RollingTrunk.course(900, 304, -1, down, 0);
        assertFalse(c.wall); assertTrue(c.openEnded, "a step down (a hop) never breaks it: it rolls to the room's edge");
        List<float[]> tooBig = List.of(new float[] {0, 352, 500, 368}, new float[] {500, 304, 1000, 368});
        RollingTrunk.Course big = RollingTrunk.course(900, 304, -1, tooBig, 0);
        assertFalse(big.wall); assertEquals((int) (900 - 499), big.dropFrom, "a drop of 48 is a pit");
    }

    @Test void itNeverReachesTheEntranceTheExitOrACheckpointAndTheSweepIsCheckedAtLoad() {
        Level l = room();
        RollingTrunk t = trunk(l);
        Rectangle sweep = t.sweptBounds();
        Rectangle entrance = new Rectangle(l.player.position.x + HeroBody.LEFT, l.player.position.y + HeroBody.TOP, HeroBody.W, HeroBody.H);
        assertFalse(sweep.overlaps(entrance), "the entrance " + entrance + " is clear of " + sweep);
        assertTrue(t.everLethalIn(new Rectangle(300, 280, 14, 28)));
        assertFalse(t.everLethalIn(entrance));
        trigger(l, 1);
        place(l, 40);
        float lowest = 9999;
        while (t.phase() != RollingTrunk.Phase.BROKEN) { frame(l); lowest = Math.min(lowest, t.centreX() - RollingTrunk.RADIUS); }
        assertTrue(lowest > entrance.x + entrance.width + 80, "its furthest reach, x " + lowest + ", is far from the entrance");
    }

    @Test void itPassesThroughTheHerosSwordAndFireAndNothingStopsIt() {
        h.invulnerable = true;
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 220);
        float travelled = 0;
        for (int f = 0; f < 600 && t.phase() != RollingTrunk.Phase.BROKEN; f++) {
            place(l, 220);
            h.held.add(Input.Keys.K);
            if (f % 12 == 0) h.pressed.add(Input.Keys.K);
            frame(l);
            if (t.phase() == RollingTrunk.Phase.ROLLING) { assertTrue(t.travelled() >= travelled, "it never slows"); travelled = t.travelled(); }
        }
        assertEquals(RollingTrunk.Phase.BROKEN, t.phase());
        assertEquals(WALL_CENTRE, t.centreX(), 1.01f, "it rolled on through the swings to its wall");
    }

    // -- one roll, reset --

    @Test void oneRollPerAttemptAndARetryRebuildsItAtRest() {
        Level l = room();
        RollingTrunk t = trunk(l);
        trigger(l, 1);
        place(l, 40);
        until(l, t, RollingTrunk.Phase.BROKEN, 400);
        long creaks = h.sounds.stream().filter("deadfall_creak"::equals).count();
        place(l, TRIGGER - 40); frame(l); place(l, TRIGGER + 40); frame(l); place(l, TRIGGER - 40); frame(l); place(l, TRIGGER + 40); frame(l);
        assertEquals(RollingTrunk.Phase.BROKEN, t.phase(), "never again in that attempt");
        assertEquals(creaks, h.sounds.stream().filter("deadfall_creak"::equals).count());
        l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        frame(l);
        RollingTrunk again = trunk(l);
        assertNotSame(t, again);
        assertEquals(RollingTrunk.Phase.REST, again.phase(), "the room rebuild puts it back on its bump");
        assertEquals(CENTRE, again.centreX(), 0.01f);
        assertEquals(BUMP_TOP, again.bottom(), 0.01f);
        assertEquals(RollingTrunk.Phase.REST, trunk(room()).phase(), "Restart Level builds it again");
    }

    @Test void pausingStopsTheWarningAndTheRoll() {
        // KimeriaGame stops calling Level.update while paused, so a pause is a run of frames with no update.
        Level paused = room(), straight = room(), reference = room();
        for (Level l : new Level[] {paused, straight, reference}) { trigger(l, 1); place(l, 40); }
        for (int i = 0; i < 10; i++) { frame(paused); frame(straight); frame(reference); }
        float before = trunk(paused).warningRemaining();
        assertTrue(before > 0 && trunk(paused).phase() == RollingTrunk.Phase.WARNING);
        for (int i = 0; i < 100; i++) frame(straight); // the paused room is simply not updated
        assertEquals(before, trunk(paused).warningRemaining(), 0f, "nothing advanced while paused");
        assertEquals(RollingTrunk.Phase.ROLLING, trunk(straight).phase());
        for (int i = 0; i < 10; i++) { frame(paused); frame(reference); }
        assertEquals(trunk(reference).warningRemaining(), trunk(paused).warningRemaining(), 1e-6f, "resumed exactly where it stopped");
        assertEquals(trunk(reference).phase(), trunk(paused).phase());
    }

    // -- the mirrored room --

    @Test void theMirroredRoomRollsTowardsPlusXAndMeansTheSameThing() {
        Level l = room("rolling-trunk-mirror");
        RollingTrunk t = trunk(l);
        assertEquals(1, t.direction());
        RollingTrunk.Course m = t.course(), c = trunk(room()).course();
        assertEquals(c.last, m.last);
        assertEquals(c.level[c.last], m.level[m.last], "the same floor at its end");
        assertEquals(c.level[0], m.level[0]);
        assertEquals(1, m.hollows.size());
        assertArrayEquals(new float[] {WIDTH - HOLLOW_RIGHT, WIDTH - HOLLOW_LEFT, 48}, m.hollows.get(0), 0.01f);
        float line = WIDTH - TRIGGER;
        place(l, line + 30); frame(l); place(l, line - 4); frame(l); // from the hollow's side (x > line here) across it
        assertEquals(RollingTrunk.Phase.WARNING, t.phase());
        place(l, WIDTH - (HOLLOW_LEFT + HOLLOW_RIGHT) / 2, HOLLOW_FLOOR);
        for (int f = 0; f < 800 && t.phase() != RollingTrunk.Phase.BROKEN; f++) { frame(l); assertTrue(alive(l), "safe in the mirrored hollow at " + t.travelled()); }
        assertEquals(RollingTrunk.Phase.BROKEN, t.phase());
        assertEquals(WIDTH - WALL_CENTRE, t.centreX(), 1.01f);
    }

    @Test void theSpriteTurnsTheWayItRollsOneFramePer9Px() {
        Level l = room();
        RollingTrunk t = trunk(l);
        assertEquals(0, t.trunkFrame());
        trigger(l, 1);
        place(l, 40);
        until(l, t, RollingTrunk.Phase.ROLLING, 100);
        List<Integer> seen = new ArrayList<>();
        for (int f = 0; f < 60; f++) { frame(l); int fr = t.trunkFrame(); if (seen.isEmpty() || seen.get(seen.size() - 1) != fr) seen.add(fr); }
        for (int i = 1; i < seen.size(); i++) assertEquals((seen.get(i - 1) + 1) % 4, seen.get(i), "left: counter-clockwise, frames 0,1,2,3");
        Level r = room("rolling-trunk-mirror");
        RollingTrunk u = trunk(r);
        place(r, WIDTH - TRIGGER + 30); frame(r); place(r, WIDTH - TRIGGER - 4); frame(r);
        place(r, WIDTH - 40);
        until(r, u, RollingTrunk.Phase.ROLLING, 100);
        List<Integer> mirrored = new ArrayList<>();
        for (int f = 0; f < 60; f++) { frame(r); int fr = u.trunkFrame(); if (mirrored.isEmpty() || mirrored.get(mirrored.size() - 1) != fr) mirrored.add(fr); }
        for (int i = 1; i < mirrored.size(); i++) assertEquals((mirrored.get(i - 1) + 3) % 4, mirrored.get(i), "right: clockwise, frames 3,2,1,0");
        assertTrue(seen.size() >= 10, "about 17 frames a second at 160 px/s: " + seen.size() + " changes in a second");
    }

    // -- more rooms and cases --

    @Test void aHeroOnTheFloorOfTheMirroredRoomIsHit() {
        Level l = room("rolling-trunk-mirror");
        float line = WIDTH - TRIGGER;
        place(l, line + 30); frame(l); place(l, line - 4); frame(l);
        place(l, WIDTH - 220);
        for (int f = 0; f < 600 && alive(l); f++) frame(l);
        assertFalse(alive(l), "waiting on the floor does not help, to the right either");
    }

    @Test void aLineCrossedInTheAirFiresIt() {
        Level l = room();
        RollingTrunk t = trunk(l);
        l.player.position.set(TRIGGER - 30 - HeroBody.CENTRE, FLOOR - 48 - 60);
        l.player.velocity().setZero();
        frame(l);
        assertEquals(RollingTrunk.Phase.REST, t.phase());
        l.player.position.set(TRIGGER + 4 - HeroBody.CENTRE, FLOOR - 48 - 60);
        l.player.velocity().setZero();
        frame(l);
        assertEquals(RollingTrunk.Phase.WARNING, t.phase(), "the body's centre crossed the line in the air");
    }

    @Test void twoTrunksInOneRoomEachHaveTheirOwnHollowAndRoll() {
        Level l = room("rolling-trunk-two");
        List<RollingTrunk> trunks = l.objects.stream().filter(RollingTrunk.class::isInstance).map(RollingTrunk.class::cast).toList();
        assertEquals(2, trunks.size());
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        assertEquals(-1, a.direction());
        assertEquals(1, b.direction());
        assertArrayEquals(new float[] {256, 288, 48}, a.course().hollows.get(0), 0.01f);
        assertArrayEquals(new float[] {976, 1008, 48}, b.course().hollows.get(0), 0.01f);
        trigger(l, 1);
        place(l, 272, HOLLOW_FLOOR);
        for (int f = 0; f < 800 && a.phase() != RollingTrunk.Phase.BROKEN; f++) { frame(l); assertTrue(alive(l), "safe in his own hollow at " + a.travelled()); }
        assertEquals(RollingTrunk.Phase.BROKEN, a.phase());
        assertEquals(RollingTrunk.Phase.REST, b.phase(), "the other trunk is not released by this line");
        place(l, 900); frame(l); place(l, 876); frame(l);
        assertEquals(RollingTrunk.Phase.WARNING, b.phase());
        place(l, 992, HOLLOW_FLOOR);
        for (int f = 0; f < 800 && b.phase() != RollingTrunk.Phase.BROKEN; f++) { frame(l); assertTrue(alive(l), "safe in the second hollow at " + b.travelled()); }
        assertEquals(RollingTrunk.Phase.BROKEN, b.phase());
    }

    @Test void aHollowMayHoldALanceRootOrAPuffballAndTheRoomLoads() {
        for (String map : new String[] {"rolling-trunk-lance", "rolling-trunk-puffball"}) {
            Level l = room(map);
            assertEquals(RollingTrunk.Phase.REST, trunk(l).phase(), map);
            assertEquals(1, trunk(l).course().hollows.size(), map);
        }
    }

    @Test void theHollowIsDrawnWithWornLipsOverItsTwoTopCorners() {
        RollingTrunk t = trunk(room());
        assertEquals(1, t.lipCount());
        assertEquals(256 - 6, t.lipLeftX(0), 0.01f, "six columns over the floor, two over the hollow");
        assertEquals(288 - 2, t.lipRightX(0), 0.01f);
        assertEquals(FLOOR, t.lipY(0), 0.01f, "on the floor line");
        RollingTrunk b = trunk(room("rolling-trunk-pit"));
        assertEquals(1, b.lipCount(), "the pit room's hollow too");
    }

    @Test void aStepAtTheHollowsFarLipStopsTheTrunkAtItsFaceInsideTheHollow() {
        List<float[]> solids = new ArrayList<>(List.of(new float[] {0, 304, 256, 368}, new float[] {256, 352, 288, 368}, new float[] {288, 304, 1024, 368}, new float[] {240, 288, 256, 304}));
        RollingTrunk.Course c = RollingTrunk.course(608, 304, -1, solids, 0);
        assertTrue(c.wall);
        assertEquals(331, c.last, "the front of the circle (22 px) meets the step's face at x 256: the centre stops at 277");
        assertEquals(1, c.hollows.size(), "the hollow is still found, but never crossed");
    }

    // -- the load check --

    private static TiledObject box(String type, float x, float y, float w, float h) {
        TiledObject o = new TiledObject();
        o.type = type; o.x = x; o.y = y; o.width = w; o.height = h;
        return o;
    }

    private static List<TiledObject> floor() {
        List<TiledObject> c = new ArrayList<>(List.of(box("", 0, 304, 256, 64), box("", 256, 352, 32, 16), box("", 288, 304, 736, 64), box("", 560, 288, 96, 16),
            box("", 144, 288, 16, 16), box("Wall", 0, 0, 16, 304), box("Wall", 1008, 0, 16, 304)));
        return c;
    }

    private static TiledObject trunkAt(String trigger) {
        TiledObject o = box("RollingTrunk", 584, 240, 48, 48);
        if (trigger != null) o.properties.put("trigger", trigger);
        return o;
    }

    private static final Rectangle ROOM = new Rectangle(0, 0, WIDTH, 368);
    private static Map<String, Rectangle> standing(Rectangle... rects) {
        Map<String, Rectangle> m = new LinkedHashMap<>();
        m.put("entrance", new Rectangle(49, 276, 14, 28));
        for (int i = 0; i < rects.length; i++) m.put(i == 0 ? "exit" : "checkpoint [" + i + "]", rects[i]);
        return m;
    }
    private static String problem(TiledObject o, List<TiledObject> c, Map<String, Rectangle> standing) { return RollingTrunk.problem(o, c, List.of(), ROOM, standing); }

    @Test void theFixtureRoomPassesAndEveryRuleOfTheLoadCheckFires() {
        assertNull(problem(trunkAt("384"), floor(), standing()));
        assertTrue(problem(box("RollingTrunk", 584, 240, 48, 32), floor(), standing()).contains("must be the trunk's own 48x48"));
        assertTrue(problem(trunkAt(null), floor(), standing()).contains("trigger"));
        assertTrue(problem(trunkAt("soon"), floor(), standing()).contains("numeric trigger"));
        assertTrue(problem(trunkAt("500"), floor(), standing()).contains("at least 160"), "the line must stand 160 px from the centre");
        assertNull(problem(trunkAt("448"), floor(), standing()), "exactly 160 px is allowed");
        assertTrue(problem(trunkAt("2000"), floor(), standing()).contains("at most 288"), "so the trunk is in view when the line is crossed");
        assertTrue(problem(trunkAt("319"), floor(), standing()).contains("at most 288"), "289 px is one too many");
        TiledObject nearEdge = box("RollingTrunk", 900, 240, 48, 48);
        nearEdge.properties.put("trigger", "1100");
        assertTrue(problem(nearEdge, floor(), standing()).contains("inside its room"));
        // the floor under it
        TiledObject off = box("RollingTrunk", 584, 200, 48, 48);
        off.properties.put("trigger", "384");
        assertTrue(problem(off, floor(), standing()).contains("solid floor"), "its bottom must lie on a top");
        List<TiledObject> half = floor();
        half.removeIf(b -> b.x == 560);
        half.add(box("", 560, 288, 40, 16));
        assertTrue(problem(trunkAt("384"), half, standing()).contains("solid floor"), "the bump must carry all 48 px");
        List<TiledObject> oneWay = floor();
        oneWay.removeIf(b -> b.x == 560);
        oneWay.add(box("Platform", 560, 288, 96, 16));
        assertTrue(problem(trunkAt("384"), oneWay, standing()).contains("solid floor"), "a one-way platform is no floor for it");
        // the hollow
        List<TiledObject> flat = new ArrayList<>(List.of(box("", 0, 304, 1024, 64), box("", 560, 288, 96, 16), box("", 144, 288, 16, 16), box("Wall", 0, 0, 16, 304)));
        assertTrue(problem(trunkAt("384"), flat, standing()).contains("needs a hollow"), "a flat floor has no shelter");
        List<TiledObject> shallow = floor();
        shallow.removeIf(b -> b.y == 352);
        shallow.add(box("", 256, 336, 32, 32));
        assertTrue(problem(trunkAt("384"), shallow, standing()).contains("needs a hollow"), "32 deep does not shelter");
        List<TiledObject> deep = floor();
        deep.removeIf(b -> b.y == 352);
        deep.add(box("", 256, 368, 32, 16));
        assertTrue(problem(trunkAt("384"), deep, standing()).contains("deeper than 48"), "64 deep is too deep to climb out of");
        List<TiledObject> narrow = floor();
        narrow.removeIf(b -> b.x == 256 || b.x == 288 || b.x == 0 && b.y == 304);
        narrow.addAll(List.of(box("", 0, 304, 272, 64), box("", 272, 352, 16, 16), box("", 288, 304, 736, 64)));
        assertTrue(problem(trunkAt("384"), narrow, standing()).contains("needs a hollow"), "16 wide is no shelter: exactly 32");
        List<TiledObject> thin = floor();
        thin.removeIf(b -> b.x == 256 || b.x == 288 || b.x == 0 && b.y == 304);
        thin.addAll(List.of(box("", 0, 304, 280, 64), box("", 280, 352, 8, 16), box("", 288, 304, 736, 64)));
        assertTrue(problem(trunkAt("384"), thin, standing()).contains("needs a hollow"), "8 wide is no shelter");
        List<TiledObject> wide = floor();
        wide.removeIf(b -> b.x == 256 || b.x == 288 || b.x == 0 && b.y == 304);
        wide.addAll(List.of(box("", 0, 304, 256, 64), box("", 256, 352, 33, 16), box("", 289, 304, 735, 64)));
        assertTrue(problem(trunkAt("384"), wide, standing()).contains("needs a hollow"), "33 wide is a pit: it is not rolled over, and no hollow is left");
        assertTrue(problem(trunkAt("330"), floor(), standing()).contains("needs a hollow"), "the line only 42 px past the hollow");
        assertNull(problem(trunkAt("352"), floor(), standing()), "64 px is the least");
        assertTrue(problem(trunkAt("351"), floor(), standing()).contains("needs a hollow"));
        // the way it ends
        List<TiledObject> unbroken = floor();
        unbroken.removeIf(b -> b.type.equals("Wall") && b.x == 0 || b.x == 144);
        assertTrue(problem(trunkAt("384"), unbroken, standing()).contains("room's edge"), "a roll that never breaks");
        // the standing places
        assertTrue(problem(trunkAt("384"), floor(), standing(new Rectangle(300, 276, 14, 28))).contains("rolls through the room exit"));
        assertTrue(problem(trunkAt("384"), floor(), standing(new Rectangle(1000, 276, 14, 28), new Rectangle(200, 276, 14, 28))).contains("checkpoint"));
        assertNull(problem(trunkAt("384"), floor(), standing(new Rectangle(100, 276, 14, 28))), "left of the wall is out of reach");
        Map<String, Rectangle> under = new LinkedHashMap<>();
        under.put("entrance", new Rectangle(600, 276, 14, 28));
        assertTrue(problem(trunkAt("384"), floor(), under).contains("rolls through the room entrance"));
        // a hollow between the line and the trunk is refused, whatever its width
        List<TiledObject> between = floor();
        between.removeIf(b -> b.x == 288);
        between.addAll(List.of(box("", 288, 304, 200, 64), box("", 488, 352, 32, 16), box("", 520, 304, 504, 64)));
        assertTrue(problem(trunkAt("384"), between, standing()).contains("between its trigger line and the trunk"), "the hollow at x 488 to 520 lies between");
        // a bottomless gap of 32 px is a hollow with no floor: refused with a plain message, never a crash
        List<TiledObject> bottomless = floor();
        bottomless.removeIf(b -> b.y == 352);
        assertTrue(problem(trunkAt("384"), bottomless, standing()).contains("no floor"));
        TiledObject unknown = trunkAt("384");
        unknown.properties.put("speed", "9");
        assertTrue(problem(unknown, floor(), standing()).contains("unknown property 'speed'"));
        assertTrue(problem(trunkAt("NaN"), floor(), standing()).contains("finite"));
        // a step at the hollow's far lip stops the trunk inside the hollow: no shelter is passed
        List<TiledObject> lip = floor();
        lip.add(box("", 240, 288, 16, 16));
        assertTrue(problem(trunkAt("384"), lip, standing()).contains("needs a hollow"), "it would break on the step with the hollow not crossed");
        // movers
        TiledObject platform = box("FallingPlatform", 300, 250, 32, 16);
        assertTrue(RollingTrunk.problem(trunkAt("384"), floor(), List.of(platform), ROOM, standing()).contains("moving solid"));
        assertNull(RollingTrunk.problem(trunkAt("384"), floor(), List.of(box("Stone", 300, 250, 12, 12)), ROOM, standing()));
    }

    /** The stake stands on the side the trunk rolls to, drawn as it is for a trunk that rolls left and mirrored for one that rolls right. */
    @Test void theStakeLeansOnTheTrunksSide() {
        for (boolean left : new boolean[]{true, false}) {
            Level l = room(left ? "rolling-trunk-test" : "rolling-trunk-mirror");
            RollingTrunk t = trunk(l);
            DrawLog log = new DrawLog();
            t.render(log);
            List<float[]> stake = log.drawsOf("rolling-trunk-stake");
            assertEquals(1, stake.size());
            float x = stake.get(0)[0], w = stake.get(0)[2];
            assertEquals(left ? 8 : -8, w, left ? "rolls left" : "rolls right");
            assertEquals(left ? t.getX() : t.getX() + t.getWidth(), x + w / 2, "its middle is on the trunk's edge");
        }
    }

    @Test void aMapWithoutTheHollowFailsAtLoadAndAnUnknownPropertyToo() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> room("rolling-trunk-bad"));
        assertTrue(e.getMessage().contains("RollingTrunk") && e.getMessage().contains("needs a hollow"), e.getMessage());
        TiledObject o = trunkAt("384");
        o.properties.put("speed", "9");
        assertThrows(IllegalArgumentException.class, () -> RollingTrunk.fromMap(h.assets(), h.game().trapWarnings(), o, floor(), List.of(), ROOM, standing(), () -> null,
            new RollingTrunk.Listener() {
                @Override public void warned(RollingTrunk trunk) { }
                @Override public void released(RollingTrunk trunk) { }
                @Override public void rumbled(RollingTrunk trunk) { }
                @Override public void broke(RollingTrunk trunk) { }
            }, "x"));
    }
}
