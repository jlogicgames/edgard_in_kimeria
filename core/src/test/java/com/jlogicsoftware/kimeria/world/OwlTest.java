package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest owl (#955, D250), driven headlessly through real Level updates with ordinary keyboard controls.
 *
 * <p>Fixture owl-test.tmx: room 1024 wide, floor top y 320, the hero enters at x 64 (body x 81..95, far out of sight); the owl's frame
 * is at x 496, y 64 (32x32, so its feet line is y 96, 224 px over the floor), trunk on the left, its eyes at x 512, y 77. It sees a
 * hero whose centre is within 256 px of x 512, that is x 256 to 768. The clock starts with the room: shut 2.4 s, lids lifting 0.4 s
 * (0.8 s with the assist), open 1.2 s. owl-wall.tmx has a wall at x 560..576 from y 96 to the floor; owl-lift.tmx a belt at x 560 (y 304)
 * and a lift at x 720; owl-ladder.tmx a ladder at x 640..656 from y 224; owl-pair.tmx two owls at x 300 and 700 with phases 0 and 2.8.
 * The hero's body is 14x28 (D166) and walks at 129 px/s.
 */
class OwlTest {
    private static final float FLOOR = 320, EYE_X = 512, EYE_Y = 77, SIGHT = 256, RUN = Player.MOVE_SPEED, STEP = HeadlessLevelHarness.STEP;
    private static final float SHUT = Owl.SHUT_SECONDS, OPEN = Owl.OPEN_SECONDS, DIVE = Owl.DIVE_SECONDS;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private Level level(String map) { return harness.roomOf(map, 0); }

    private static Owl owl(Level level) { return owls(level).get(0); }

    private static List<Owl> owls(Level level) {
        List<Owl> found = new ArrayList<>();
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Owl o) found.add(o);
        return found;
    }

    private static boolean alive(Level level) { return !level.player.isGotHit(); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(harness.game().trapWarnings(), longer);
    }

    /** Stands the hero, body centre at {@code cx}, on the floor, still, and lets him settle for a few frames. */
    private void place(Level level, float cx) {
        level.player.position.set(cx - HeroBody.CENTRE, FLOOR - 48);
        level.player.velocity().setZero();
        harness.held.clear();
    }

    private void frame(Level level) { level.update(STEP); harness.pressed.clear(); }

    private void frames(Level level, int n) { for (int i = 0; i < n; i++) frame(level); }

    /** Steps until the owl enters {@code state}; fails after twelve seconds. */
    private void until(Level level, Owl owl, Owl.State state) {
        for (int f = 0; f < 720 && owl.state() != state; f++) frame(level);
        assertEquals(state, owl.state());
    }

    private void press(int key) { harness.held.add(key); harness.pressed.add(key); }

    /** A hero at {@code cx}, still on the floor, in a room whose owl has just come open. */
    private Level openRoom(String map, float cx) {
        Level level = level(map);
        place(level, cx);
        until(level, owl(level), Owl.State.LIDS);
        harness.sounds.clear();
        until(level, owl(level), Owl.State.OPEN);
        return level;
    }

    /** The hero is struck within the dive's time (and a frame or two) of whatever he does in {@code move}. */
    private boolean struckWithin(Level level, Runnable move, float seconds) {
        move.run();
        for (int f = 0; f < Math.round(seconds / STEP) + 3; f++) { frame(level); if (!alive(level)) return true; }
        return false;
    }

    // ---- the clock ----------------------------------------------------------------------------------------------------------

    @Test void theClockRunsShutLidsOpenAndRoundAgainWithItsCreakAtEachLift() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = level("owl-test");
            Owl o = owl(level);
            place(level, 200);   // heard (312 px), not seen (over 256)
            float lids = ExpectedWarnings.standard(longer);
            assertEquals(Owl.State.SHUT, o.state());
            float t = 0;
            Owl.State last = Owl.State.SHUT;
            float[] at = new float[3];
            int changes = 0;
            harness.sounds.clear();
            while (t < 3 * (SHUT + lids + OPEN) + .01f) {
                frame(level);
                t += STEP;
                if (o.state() != last) {
                    last = o.state();
                    if (changes < 3) at[changes] = t;
                    changes++;
                }
            }
            assertEquals(SHUT, at[0], STEP * 1.5f, "shut for 2.4 s");
            assertEquals(SHUT + lids, at[1], STEP * 3f, "then the lids lift for the shared warning");
            assertEquals(SHUT + lids + OPEN, at[2], STEP * 3f, "then open for 1.2 s");
            long creaks = harness.sounds.stream().filter(s -> s.equals(longer ? "owl_lids_long" : "owl_lids")).count();
            assertEquals(3, creaks, "one creak at each lift, the length of the lids' warning (" + (longer ? "long" : "short") + ")");
            assertFalse(harness.sounds.contains(longer ? "owl_lids" : "owl_lids_long"));
            assertTrue(alive(level));
            harness.sounds.clear();
        }
    }

    @Test void theOwlSitsStillOnItsBoughWhateverItsEyesDo() {
        Level level = level("owl-test");
        Owl o = owl(level);
        place(level, 100);
        float x = o.position.x, y = o.position.y;
        for (int f = 0; f < 60 * 14; f++) { frame(level); assertEquals(x, o.position.x, 0); assertEquals(y, o.position.y, 0); }
        assertEquals(96, o.floorY(), .01f);
        assertTrue(alive(level));
    }

    @Test void thePhaseStartsTheClockThatManySecondsIntoTheCycle() throws Exception {
        Level level = level("owl-phase");   // phase 3.0: shut 2.4 and lids 0.4 are over, open for 0.2 s of its 1.2
        Owl o = owl(level);
        assertEquals(Owl.State.OPEN, o.state());
        assertEquals(.2f, o.stateClock(), .001f);
        Level pair = level("owl-pair");   // phases 0 and 2.9: the second has 0.1 s of its open second left
        List<Owl> two = owls(pair);
        assertEquals(Owl.State.SHUT, two.get(0).state());
        assertEquals(Owl.State.OPEN, two.get(1).state());
        assertEquals(.1f, two.get(1).stateClock(), .001f);
        place(pair, 100);
        float firstOpens = -1, secondShuts = -1;
        for (float t = 0; t < 4.2f; t += STEP) {
            frame(pair);
            if (firstOpens < 0 && two.get(0).state() == Owl.State.OPEN) firstOpens = t;
            if (secondShuts < 0 && two.get(1).state() == Owl.State.SHUT) secondShuts = t;
        }
        assertEquals(OPEN - .1f, secondShuts, STEP * 2, "the second shuts after its open second");
        assertEquals(SHUT + .4f, firstOpens, STEP * 3, "and the first opens in its turn, 2.8 s in");
        // with the assist the lifting is longer and the same phase falls inside it
        setLonger(true);
        assertEquals(Owl.State.LIDS, owl(level("owl-phase")).state());
    }

    @Test void thePhasePropertyIsReadStrictly() {
        assertEquals(0, Owl.parsePhase(""), 0);
        assertEquals(0, Owl.parsePhase(null), 0);
        assertEquals(0, Owl.parsePhase("0"), 0);
        assertEquals(3.9f, Owl.parsePhase("3.9"), 0);
        assertEquals(1.5f, Owl.parsePhase(" 1.5 "), 0);
        for (String bad : new String[]{"4.0", "4.01", "-0.1", "soon", "NaN", "Infinity", "-Infinity", "1,5", "1.5s"})
            assertTrue(Float.isNaN(Owl.parsePhase(bad)), bad);
    }

    // ---- the look ---------------------------------------------------------------------------------------------------------------

    @Test void theFirstSightWithinRangeTurnsItsHeadAndHootsOnceAndTheClockRunsOn() {
        Level level = level("owl-test");
        Owl o = owl(level);
        place(level, 100);
        frames(level, 10);
        assertFalse(o.noticed());
        assertFalse(o.looking());
        harness.sounds.clear();
        place(level, EYE_X - SIGHT + 2);   // 2 px inside its range, on its left
        float shutClock = o.stateClock();
        frame(level);
        assertTrue(o.noticed());
        assertTrue(o.looking());
        assertEquals(Owl.NOTICE_SECONDS, o.lookLeft(), STEP * 2);
        assertEquals(List.of("owl_notice"), harness.sounds, "its own hoot, no shared alert sound");
        assertEquals(Owl.State.SHUT, o.state());
        assertTrue(o.stateClock() > shutClock, "the clock runs on while it looks");
        frames(level, 40);
        assertEquals(0, o.lookLeft(), 0, "the look and hoot last half a second");
        assertTrue(o.looking(), "the head stays turned while he is in range");
        place(level, 100);
        frame(level);
        assertFalse(o.looking(), "and turns back when he leaves");
        harness.sounds.clear();
        place(level, EYE_X + 50);
        frames(level, 30);
        assertFalse(harness.sounds.contains("owl_notice"), "the hoot is only the first time");
        assertTrue(alive(level));
    }

    @Test void itDoesNotLookAtAHeroBeyondItsRangeOrHiddenBehindASolid() {
        Level level = level("owl-test");
        Owl o = owl(level);
        place(level, EYE_X + SIGHT + 2);
        frames(level, 30);
        assertFalse(o.noticed());
        Level wall = level("owl-wall");
        place(wall, 600);
        frames(wall, 30);
        assertFalse(owl(wall).noticed(), "a hero behind the wall is not seen");
    }

    @Test void theLookIsNotScaledByTheAssist() throws Exception {
        setLonger(true);
        Level level = level("owl-test");
        place(level, EYE_X + 100);
        frame(level);
        assertEquals(Owl.NOTICE_SECONDS, owl(level).lookLeft(), STEP * 2);
    }

    // ---- stillness is safe -------------------------------------------------------------------------------------------------------

    @Test void aHeroWhoStandsStillIsNeverStruckOverSeveralCycles() {
        for (float cx : new float[]{EYE_X - 200, EYE_X, EYE_X + 240}) {
            Level level = level("owl-test");
            place(level, cx);
            Owl o = owl(level);
            boolean opened = false;
            for (int f = 0; f < 60 * 14; f++) {
                frame(level);
                opened |= o.state() == Owl.State.OPEN;
                assertNotEquals(Owl.State.DIVE, o.state(), "no dive at " + cx);
                assertTrue(alive(level));
            }
            assertTrue(opened);
        }
    }

    @Test void standingStillFacingEitherWayIsStillStandingStill() {
        for (boolean right : new boolean[]{true, false}) {
            Level level = openRoom("owl-test", 600);
            level.player.facingRight = right;
            frames(level, 40);
            assertTrue(alive(level), "facing " + (right ? "right" : "left"));
            assertFalse(level.player.isMovingOfOwn());
        }
    }

    @Test void aHeroBehindASolidWalkingAboutIsNeverStruck() {
        Level level = level("owl-wall");
        place(level, 600);
        Owl o = owl(level);
        for (int f = 0; f < 60 * 14; f++) {
            if (f % 120 == 0) { harness.held.clear(); harness.held.add(Input.Keys.D); }
            if (f % 120 == 60) { harness.held.clear(); harness.held.add(Input.Keys.A); }
            level.player.facingRight = level.player.facingRight;
            frame(level);
            // keep him behind the wall, 20 to 160 px from it
            if (level.player.position.x + HeroBody.CENTRE < 590) level.player.position.x = 590 - HeroBody.CENTRE;
            assertNotEquals(Owl.State.DIVE, o.state());
            assertTrue(alive(level));
        }
    }

    @Test void aHeroCarriedByABeltOrALiftWhileStandingIsNeverStruck() {
        for (float cx : new float[]{576, 736}) {   // the belt (x 560, y 304, 96 px to the right) and the lift (x 720, 96 px up)
            Level level = level("owl-lift");
            Owl o = owl(level);
            level.player.position.set(cx - HeroBody.CENTRE, (cx < 600 ? 304 : 320) - 48 - 2);
            level.player.velocity().setZero();
            harness.held.clear();
            frames(level, 10);
            float startX = level.player.position.x, startY = level.player.position.y;
            boolean carried = false, opened = false;
            for (int f = 0; f < 60 * 14; f++) {
                frame(level);
                carried |= Math.abs(level.player.position.x - startX) > 8 || Math.abs(level.player.position.y - startY) > 8;
                opened |= o.state() == Owl.State.OPEN;
                assertNotEquals(Owl.State.DIVE, o.state(), "carried at " + cx);
                assertTrue(alive(level));
                assertFalse(level.player.isMovingOfOwn(), "carried standing still is not his movement (frame " + f + ")");
            }
            assertTrue(carried, "the platform really carried him");
            assertTrue(opened);
        }
    }

    @Test void aHeroHangingStillOnALadderIsNotMovingAndClimbingIs() {
        Level level = level("owl-ladder");
        Owl o = owl(level);
        place(level, 648);
        harness.held.add(Input.Keys.W);
        for (int f = 0; f < 40 && !level.player.onLadder(); f++) frame(level);
        assertTrue(level.player.onLadder(), "he took hold of the ladder");
        // climbing during the shut part of the clock is allowed
        assertEquals(Owl.State.SHUT, o.state());
        assertTrue(level.player.isMovingOfOwn(), "climbing is moving");
        frames(level, 10);
        harness.held.clear();
        frame(level);
        assertTrue(level.player.onLadder());
        assertFalse(level.player.isMovingOfOwn(), "hanging still");
        until(level, o, Owl.State.OPEN);
        frames(level, 78);
        assertTrue(alive(level), "hanging still through the open eyes");
        assertEquals(Owl.State.SHUT, o.state());
        until(level, o, Owl.State.OPEN);
        assertTrue(struckWithin(level, () -> harness.held.add(Input.Keys.W), DIVE + .1f), "a step up the ladder in the open eyes");
    }

    // ---- movement is deadly while the eyes are open ----------------------------------------------------------------------------

    @Test void aStepAJumpAFallASwingAndACastEachDrawTheDive() {
        String[] names = {"a step", "a jump", "a fall", "a swing", "a cast"};
        for (int kind = 0; kind < names.length; kind++) {
            Level level = openRoom("owl-test", 600);
            frames(level, 5);
            assertTrue(alive(level));
            int k = kind;
            boolean struck = struckWithin(level, () -> {
                switch (k) {
                    case 0 -> harness.held.add(Input.Keys.D);
                    case 1 -> press(Input.Keys.J);
                    case 2 -> { level.player.position.y -= 80; level.player.velocity().set(0, 60); }
                    case 3 -> press(Input.Keys.K);
                    default -> { level.rangedStock.restore(1); press(Input.Keys.L); }
                }
            }, DIVE + .15f);
            assertTrue(struck || owl(level).isDefeated(), names[kind] + " in the open eyes is answered (struck, or the blade met the dive)");
            if (kind != 3) assertTrue(struck, names[kind] + " kills him");
        }
    }

    @Test void theDiveTakesItsTimeHomesOnHimAndDoesNotMiss() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        harness.sounds.clear();
        harness.held.add(Input.Keys.D);
        float t = 0;
        boolean dived = false;
        for (int f = 0; f < 60 && alive(level); f++) {
            frame(level);
            if (o.state() == Owl.State.DIVE && !dived) { dived = true; t = 0; }
            if (dived) t += STEP;
        }
        assertTrue(dived);
        assertFalse(alive(level), "it does not miss, though he ran on");
        assertEquals(DIVE, t, STEP * 3, "0.35 s from the leap to the hit");
        assertTrue(harness.sounds.contains("owl_dive"));
        assertTrue(level.owlFx().hard().count() > 0, "feathers");
    }

    @Test void theDiveIsNotScaledByTheAssistAndTheLidsAreItsWarning() throws Exception {
        setLonger(true);
        Level level = level("owl-test");
        place(level, 600);
        Owl o = owl(level);
        until(level, o, Owl.State.LIDS);
        assertEquals(.8f, o.warningTotal(), 1e-4);
        until(level, o, Owl.State.OPEN);
        assertTrue(struckWithin(level, () -> harness.held.add(Input.Keys.D), DIVE + .1f));
    }

    @Test void movementDuringTheShutAndLiftingPartsNeverStrikesAndAFreezeBeforeTheEyesOpenSaves() {
        Level level = level("owl-test");
        place(level, 560);
        Owl o = owl(level);
        float release = SHUT + TrapWarnings.DEFAULT_WARNING_SECONDS - 3 * STEP;   // three frames before the eyes are open
        harness.held.add(Input.Keys.D);
        float t = 0;
        while (o.state() != Owl.State.OPEN) {
            frame(level);
            t += STEP;
            assertTrue(alive(level), "walking while shut or lifting at " + t);
            if (t >= release) harness.held.clear();
            if (t > 3.5f) fail("never opened");
        }
        frames(level, 70);
        assertTrue(alive(level), "he stopped before they opened");
        assertNotEquals(Owl.State.DIVE, o.state());
    }

    @Test void aHeroStillWalkingWhenTheEyesOpenIsStruck() {
        Level level = level("owl-test");
        place(level, 560);
        Owl o = owl(level);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 60 * 5 && alive(level); f++) {
            frame(level);
            if (level.player.position.x + HeroBody.CENTRE > 740) { harness.held.clear(); harness.held.add(Input.Keys.A); }
            if (level.player.position.x + HeroBody.CENTRE < 400) { harness.held.clear(); harness.held.add(Input.Keys.D); }
        }
        assertFalse(alive(level));
    }

    @Test void aHeroBeyondTheRangeIsNotStruckAndOneWithinItIs() {
        Level far = openRoom("owl-test", EYE_X + SIGHT + 4);
        assertFalse(struckWithin(far, () -> far.player.velocity().x = 0 , 0));
        harness.held.add(Input.Keys.A);   // he walks in from outside
        boolean struck = false;
        for (int f = 0; f < 60 && !struck; f++) {
            frame(far);
            struck = !alive(far);
            if (!struck) assertTrue(far.player.position.x + HeroBody.CENTRE > EYE_X + SIGHT - 8 || owl(far).state() == Owl.State.DIVE,
                "he is struck as soon as he is in range");
        }
        assertTrue(struck);
        Level out = openRoom("owl-test", EYE_X - SIGHT - 6);
        assertFalse(struckWithin(out, () -> press(Input.Keys.J), 0.6f), "a jump beyond 256 px");
        Level in = openRoom("owl-test", EYE_X - SIGHT + 6);
        assertTrue(struckWithin(in, () -> press(Input.Keys.J), 0.6f), "a jump within 256 px");
    }

    // ---- a dive begun goes on; the weapons --------------------------------------------------------------------------------------

    @Test void aDiveGoesOnWhateverTheHeroDoesAndHarmlesslyWhenHeDiedOfSomethingElse() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && o.state() != Owl.State.DIVE; f++) frame(level);
        assertEquals(Owl.State.DIVE, o.state());
        harness.held.clear();   // he freezes: too late
        level.player.collidedWithActor(false);   // and dies of something else
        for (int f = 0; f < 120; f++) frame(level);
        assertTrue(level.player.isGotHit());
        assertNotEquals(Owl.State.DIVE, o.state(), "the dive ended on its own");
        assertFalse(o.isDefeated());
    }

    @Test void afterADiveItFliesHomeAndTheClockStartsAgainFromShut() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        o.collidedWithActor(false);   // touch is harmless
        assertEquals(Owl.State.OPEN, o.state());
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && o.state() != Owl.State.DIVE; f++) frame(level);
        assertEquals(Owl.State.DIVE, o.state());
        // spare him by hand (he is invulnerable for this test): the dive still ends and the owl returns
        harness.invulnerable = true;
        for (int f = 0; f < 60 && o.state() != Owl.State.RETURN; f++) frame(level);
        assertEquals(Owl.State.RETURN, o.state());
        for (int f = 0; f < 60 && o.state() != Owl.State.SHUT; f++) frame(level);
        assertEquals(Owl.State.SHUT, o.state());
        assertEquals(96, o.floorY(), .01f, "back on its bough");
        assertEquals(496, o.position.x, .01f);
        assertEquals(0, o.stateClock(), STEP * 2);
    }

    @Test void theSwordWhenItsBladeIsLiveMeetsTheDiveAndSomeSwingKillsTheOwlAndLeavesHimAlive() {
        boolean killed = false, died = false;
        for (int swing = 0; swing < 40 && !killed; swing++) {
            Level level = openRoom("owl-test", 600);
            Owl o = owl(level);
            level.player.facingRight = true;
            harness.held.clear();
            // the first movement in the open eyes is the swing itself: some press frames let the live blade meet the owl on arrival
            for (int f = 0; f < 80 && alive(level) && !o.isDefeated(); f++) {
                if (f == swing) press(Input.Keys.K); else harness.held.remove(Input.Keys.K);
                frame(level);
            }
            killed = o.isDefeated() && alive(level);
            died |= !alive(level);
        }
        assertTrue(killed, "some swing meets the dive with a live blade: the hit wins and he lives");
    }

    @Test void aKillingHitOnTheFrameItsTouchIsFoundWinsAndHeLives() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        harness.held.add(Input.Keys.D);
        boolean met = false;
        for (int f = 0; f < 60 && alive(level); f++) {
            frame(level);
            if (o.strikePending() && alive(level)) {
                o.collidedWithActor(true);   // the hit, on the frame the touch was found
                met = true;
                break;
            }
        }
        assertTrue(met, "the owl reached him");
        for (int f = 0; f < 20; f++) frame(level);
        assertTrue(alive(level), "the touch lands on the owl's next frame, and a dead owl lands none");
        assertTrue(o.isDefeated());
    }

    @Test void aFireballAStoneOrATorchKillsItOnItsBoughAndAStompNeverDoes() {
        for (int how = 0; how < 3; how++) {
            Level level = level("owl-test");
            Owl o = owl(level);
            place(level, 100);
            if (how == 0) o.collidedWithActor(true);
            else if (how == 1) o.hitByFire();
            else o.hitBySword(level);
            assertTrue(o.isDefeated(), "kill " + how);
            frames(level, 120);
            assertTrue(o.isRemains(), "it fell to the floor and lies there");
            assertEquals(FLOOR, o.floorY(), .5f);
            Rectangle lying = o.remainsInto(new Rectangle());
            assertTrue(lying.width > lying.height, "one wing spread: wider than tall");
            assertEquals(FLOOR, lying.y + lying.height, .5f);
            o.crumble();
            assertTrue(o.isRemoved());
            assertTrue(alive(level));
        }
        Level level = level("owl-test");
        Owl o = owl(level);
        Rectangle body = o.hitboxBounds();
        level.player.position.set(body.x + body.width / 2f - HeroBody.CENTRE, body.y - 48 - 6);   // feet 6 px over its head
        level.player.velocity().set(0, 240);
        harness.held.clear();
        for (int f = 0; f < 6; f++) frame(level);
        assertFalse(o.isDefeated(), "a stomp never kills it");
        assertTrue(level.player.velocity().y < 0 || level.player.position.y < body.y, "he bounces off it");
        assertTrue(alive(level));
    }

    @Test void aKilledOwlInADiveFallsFromWhereItWasAndTheDiveEnds() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && o.state() != Owl.State.DIVE; f++) frame(level);
        frames(level, 6);
        float y = o.position.y;
        o.collidedWithActor(true);
        harness.held.clear();
        for (int f = 0; f < 180; f++) frame(level);
        assertTrue(o.position.y >= y, "it fell");
        assertTrue(o.isRemains());
        assertEquals(FLOOR, o.floorY(), .5f);
    }

    @Test void touchingTheOwlOnItsPerchIsHarmless() {
        Level level = level("owl-test");
        Owl o = owl(level);
        Rectangle body = o.hitboxBounds();
        level.player.position.set(body.x + body.width / 2f - HeroBody.CENTRE, body.y + 10 - HeroBody.TOP);   // inside it, from the side
        level.player.velocity().setZero();
        o.collidedWithActor(false);
        assertFalse(o.isDefeated());
        assertTrue(alive(level));
    }

    // ---- retry, revisit, pause -------------------------------------------------------------------------------------------------

    @Test void aRoomRetryRestoresItCalmOnItsBoughWithItsClockAtTheStart() {
        Level level = openRoom("owl-test", 600);
        harness.held.add(Input.Keys.D);
        frames(level, 8);
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        Owl fresh = owl(level);
        assertEquals(Owl.State.SHUT, fresh.state());
        assertEquals(0, fresh.stateClock(), 0);
        assertFalse(fresh.noticed());
        assertEquals(496, fresh.position.x, 0);
        assertEquals(64, fresh.position.y, 0);
    }

    @Test void aRevisitStartsTheClockAnewAndPutsTheOwlBack() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && o.state() != Owl.State.DIVE; f++) frame(level);
        harness.invulnerable = true;
        frames(level, 6);
        o.revisit(level.player);
        assertEquals(Owl.State.SHUT, o.state());
        assertEquals(0, o.stateClock(), 0);
        assertEquals(496, o.position.x, 0);
        assertEquals(64, o.position.y, 0);
        assertFalse(o.noticed());
    }

    @Test void aFrameOfNoTimeMovesNothingSoPauseFreezesTheClockAndTheDive() {
        Level level = openRoom("owl-test", 600);
        Owl o = owl(level);
        float clock = o.stateClock();
        for (int f = 0; f < 30; f++) level.update(0);
        assertEquals(clock, o.stateClock(), 0);
        harness.held.add(Input.Keys.D);
        for (int f = 0; f < 10 && o.state() != Owl.State.DIVE; f++) frame(level);
        float x = o.position.x, y = o.position.y, dive = o.stateClock();
        for (int f = 0; f < 30; f++) level.update(0);
        assertEquals(x, o.position.x, 0);
        assertEquals(y, o.position.y, 0);
        assertEquals(dive, o.stateClock(), 0);
    }

    // ---- the load checks -------------------------------------------------------------------------------------------------------------

    private static List<Rectangle> floors() { return List.of(new Rectangle(0, 320, 1024, 48)); }

    private static Map<String, Rectangle> standing(float entranceX) {
        Map<String, Rectangle> standing = new LinkedHashMap<>();
        standing.put("entrance", new Rectangle(entranceX, 292, 14, 28));
        standing.put("exit", new Rectangle(520, 272, 48, 48));
        return standing;
    }

    private static String problem(float x, float y, String trunk, String phase, List<Rectangle> solids, Map<String, Rectangle> standing) {
        return Owl.problem(x, y, 32, 32, trunk, phase, floors(), solids, new Rectangle(0, 0, 1024, 368), standing);
    }

    @Test void theLoadChecksHoldAndNameWhatIsWrong() {
        List<Rectangle> solids = floors();
        assertNull(problem(496, 64, "left", "", solids, standing(81)));
        assertNull(problem(496, 64, "right", "1.6", solids, standing(81)));
        assertTrue(problem(496, 64, "up", "", solids, standing(81)).contains("trunk"));
        assertTrue(problem(496, 64, "", "", solids, standing(81)).contains("trunk"));
        assertTrue(problem(496, 64, "left", "5", solids, standing(81)).contains("phase"));
        assertTrue(problem(496, 64, "left", "x", solids, standing(81)).contains("phase"));
        assertTrue(problem(2, 64, "left", "", solids, standing(81)).contains("room"), "the bough would leave the room");
        assertTrue(problem(496, -4, "left", "", solids, standing(81)).contains("room"), "the eyes above the room");
        assertTrue(problem(496, 270, "left", "", solids, standing(81)).contains("at least 64"), "too low for its body to fall");
        assertNull(problem(496, 224, "left", "", solids, standing(81)), "64 px over the floor is enough");
        assertTrue(problem(496, 64, "left", "", List.of(new Rectangle(500, 70, 16, 16), floors().get(0)), standing(81)).contains("solid"), "inside a solid");
        assertTrue(problem(496, 64, "left", "", solids, standing(300)).contains("entrance"), "the hero is seen the moment he appears");
        assertNull(problem(496, 64, "left", "", solids, standing(512 + 256 + 32 + 4)), "a spawn just beyond its sight and the clearance");
        Map<String, Rectangle> checkpoint = standing(81);
        checkpoint.put("checkpoint [7]", new Rectangle(700, 288, 32, 32));
        assertTrue(problem(496, 64, "left", "", solids, checkpoint).contains("checkpoint"));
        assertNull(problem(496, 64, "left", "", solids, new LinkedHashMap<>(Map.of("exit", new Rectangle(520, 272, 48, 48)))), "an exit in sight is not a spawn");
        assertTrue(Owl.problem(496, 64, 0, 32, "left", "", floors(), solids, new Rectangle(0, 0, 1024, 368), standing(81)).contains("positive"));
        List<Rectangle> none = new ArrayList<>();
        assertTrue(Owl.problem(496, 64, 32, 32, "left", "", none, none, new Rectangle(0, 0, 1024, 368), standing(81)).contains("no floor"));
    }

    /** A cave owl (D209: no tree grows there) stands on a ledge of rock whose top lies on its feet line (y 96) under its whole body; only in a cave. */
    @Test void aCaveOwlPerchesOnALedgeOfRockAndNoWhereElse() {
        Rectangle room = new Rectangle(0, 0, 1024, 368);
        List<Rectangle> floors = new ArrayList<>(floors());
        List<Rectangle> solids = new ArrayList<>(floors());
        floors.add(new Rectangle(480, 96, 64, 16)); // a one-way ledge: a floor for the body, no solid for the sight
        assertNull(Owl.problem(496, 64, 32, 32, "right", "", "rock", true, floors, solids, room, standing(81)), "on its ledge in a cave");
        assertTrue(Owl.problem(496, 64, 32, 32, "right", "", "rock", false, floors, solids, room, standing(81)).contains("only in a cave"), "a forest owl needs a trunk");
        assertTrue(Owl.problem(496, 64, 32, 32, "right", "", "oak", true, floors, solids, room, standing(81)).contains("perch"), "an unknown perch");
        assertTrue(Owl.problem(496, 64, 32, 32, "right", "", "rock", true, floors(), floors(), room, standing(81)).contains("no ledge"), "no ledge under it");
        List<Rectangle> short_ = new ArrayList<>(floors());
        short_.add(new Rectangle(480, 96, 24, 16));
        assertTrue(Owl.problem(496, 64, 32, 32, "right", "", "rock", true, short_, floors(), room, standing(81)).contains("no ledge"), "a ledge that leaves half the body in the air");
        List<Rectangle> high = new ArrayList<>(floors());
        high.add(new Rectangle(480, 90, 64, 16));
        assertTrue(Owl.problem(496, 64, 32, 32, "right", "", "rock", true, high, floors(), room, standing(81)).contains("no ledge"), "a ledge above its feet line is not under its feet");
        assertTrue(Owl.problem(496, 270, 32, 32, "right", "", "rock", true, floors, solids, room, standing(81)).contains("no ledge"), "no ledge at its height");
        assertNull(Owl.problem(2, 64, 32, 32, "right", "", "rock", true, List.of(new Rectangle(0, 96, 64, 16), floors().get(0)), floors(), room,
            standing(900)), "no bough to leave the room, so it may stand at the wall");
    }

    @Test void aSpawnInItsRangeIsFineWhenASolidHidesItAndFailsWhenNot() {
        // the entrance 159 px from its eyes, hidden by a wall from y 96 to the floor at x 152..168 (owl-hidden-entrance.tmx)
        Rectangle wall = new Rectangle(152, 96, 16, 224);
        List<Rectangle> solids = new ArrayList<>(floors());
        assertTrue(Owl.problem(224, 64, 32, 32, "left", "", floors(), solids, new Rectangle(0, 0, 1024, 368), standing(81)).contains("sees the entrance"));
        solids.add(wall);
        assertNull(Owl.problem(224, 64, 32, 32, "left", "", floors(), solids, new Rectangle(0, 0, 1024, 368), standing(81)));
        // a wall that hides only the feet leaves his head in sight
        List<Rectangle> low = new ArrayList<>(floors());
        low.add(new Rectangle(152, 270, 16, 50));
        assertTrue(Owl.problem(224, 64, 32, 32, "left", "", floors(), low, new Rectangle(0, 0, 1024, 368), standing(81)).contains("sees the entrance"));
    }

    @Test void theMapsLoadOrFailWithTheirReason() {
        assertNotNull(owl(level("owl-test")));
        assertNotNull(owl(level("owl-wall")));
        assertNotNull(owl(level("owl-lift")));
        assertNotNull(owl(level("owl-ladder")));
        assertNotNull(owl(level("owl-hidden-entrance")), "its entrance is in range but behind a wall");
        assertEquals(2, owls(level("owl-pair")).size());
        IllegalArgumentException trunk = assertThrows(IllegalArgumentException.class, () -> level("owl-bad-trunk"));
        assertTrue(trunk.getMessage().contains("trunk"), trunk.getMessage());
        IllegalArgumentException phase = assertThrows(IllegalArgumentException.class, () -> level("owl-bad-phase"));
        assertTrue(phase.getMessage().contains("phase"), phase.getMessage());
        IllegalArgumentException sees = assertThrows(IllegalArgumentException.class, () -> level("owl-sees-entrance"));
        assertTrue(sees.getMessage().contains("sees the"), sees.getMessage());
    }
}
