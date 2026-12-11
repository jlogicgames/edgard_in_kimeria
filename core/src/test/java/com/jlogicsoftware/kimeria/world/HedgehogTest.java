package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest hedgehog (#950, D221), driven headlessly through real Level updates with ordinary keyboard controls.
 *
 * <p>Fixture hedgehog-test.tmx: room 768 wide, floor y 320, hero enters at x 704 (body x 721..735, far out of hearing); the hedgehog
 * spawns at x 320 facing left (hitbox x 323..341, y 307..320), offNeg 3 and offPos 4, so its {@code position.x} stays in 272..384; a
 * resting stone at x 96. It hears 160 px either side of its body from the floor line up 80 px. hedgehog-tunnel.tmx puts a ceiling over
 * x 200..540 at y 224..272, a 48 px tunnel with the hedgehog (range 304..336) in it; hedgehog-step.tmx a 48 px step at x 460..524
 * with the hedgehog standing still at x 320; hedgehog-wall.tmx a wall at x 400..416 between it and the hero. The hero's body is 14x28
 * (D166), the sword reaches 22 px past it in front.
 */
class HedgehogTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 320;
    /** The hero's body left edge when he stands in hearing but far from the hedgehog: 480 against its hearing edge at about 500. */
    private static final float NEAR_HEARD = 480;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private Level level() { return harness.roomOf("hedgehog-test", 0); }

    private static Hedgehog hedgehog(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Hedgehog h) return h;
        return null;
    }

    private void frame(Level level) { level.update(STEP); harness.pressed.clear(); }
    private void settle(Level level, int frames) { for (int i = 0; i < frames; i++) frame(level); }
    private static boolean alive(Level level) { return !level.player.isGotHit(); }

    /** Stands the hero (body left edge at {@code left}) on the floor, still. */
    private void place(Level level, float left, boolean facingRight) {
        level.player.position.set(left - HeroBody.LEFT, FLOOR - HeroBody.FEET);
        level.player.velocity().setZero();
        level.player.facingRight = facingRight;
        harness.held.clear();
    }

    private void place(Level level, float left) { place(level, left, false); }

    /** Holds the hero with his feet {@code lift} px above the floor, still: a jump's height, frame after frame. */
    private void hold(Level level, float left, float lift) {
        level.player.position.set(left - HeroBody.LEFT, FLOOR - HeroBody.FEET - lift);
        level.player.velocity().setZero();
    }

    private void press(Level level, int key) { harness.held.add(key); harness.pressed.add(key); frame(level); harness.held.remove(key); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(harness.game().trapWarnings(), longer);
    }

    private int until(Level level, java.util.function.BooleanSupplier condition, int limit) {
        for (int f = 0; f < limit; f++) {
            if (condition.getAsBoolean()) return f;
            frame(level);
        }
        fail("condition never held in " + limit + " frames");
        return -1;
    }

    private void untilState(Level level, Hedgehog h, Hedgehog.State state) { until(level, () -> h.state() == state, 60 * 12); }

    /** The hero stands in its hearing, far from it, still; it notices. */
    private Hedgehog noticing(Level level) {
        place(level, NEAR_HEARD);
        Hedgehog h = hedgehog(level);
        untilState(level, h, Hedgehog.State.NOTICE);
        return h;
    }

    /** Runs a hedgehog the hero stands near through its cycle to {@code state} (he stays where he is). */
    private Hedgehog inState(Level level, Hedgehog.State state) {
        Hedgehog h = noticing(level);
        untilState(level, h, state);
        return h;
    }

    /** Puts the hero's body over the hedgehog's, as far in as its first 4 px. */
    private void overlap(Level level, Hedgehog h, boolean facingRight) {
        Rectangle body = h.hitboxBounds();
        place(level, body.x + 4, facingRight);
    }

    @Test void itShufflesSlowlyPausesAtEachEndAndIsSilentWhenCalm() {
        Level level = level();
        Hedgehog h = hedgehog(level);
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE, before = h.position.x;
        boolean paused = false;
        frame(level);
        assertEquals(Hedgehog.PATROL_SPEED * STEP, before - h.position.x, .01f, "it shuffles at 20 px/s");
        for (int f = 0; f < 60 * 30; f++) {
            frame(level);
            min = Math.min(min, h.position.x); max = Math.max(max, h.position.x);
            paused |= h.state() == Hedgehog.State.PAUSE;
            assertTrue(h.state() == Hedgehog.State.SHUFFLE || h.state() == Hedgehog.State.PAUSE, h.state().toString());
        }
        assertEquals(272, min, .01f, "reaches its left end");
        assertEquals(384, max, .01f, "reaches its right end");
        assertTrue(paused, "it stops at an end before it turns");
        assertTrue(harness.sounds.isEmpty(), "a calm hedgehog is silent");
    }

    @Test void itPausesForPauseSecondsAtAnEndThenTurns() {
        Level level = level();
        Hedgehog h = hedgehog(level);
        untilState(level, h, Hedgehog.State.PAUSE);
        assertFalse(h.facingRight);
        int frames = until(level, () -> h.state() == Hedgehog.State.SHUFFLE, 120);
        assertEquals(Hedgehog.PAUSE_SECONDS, frames * STEP, STEP * 1.5f);
        assertTrue(h.facingRight, "it turns round");
    }

    @Test void itHearsBothWaysAndNoticesInBodyLanguageWithItsOwnCall() {
        Level level = level();
        Hedgehog h = hedgehog(level);
        place(level, 560);   // out of hearing (its edge is about 500)
        settle(level, 60);
        assertTrue(h.state() == Hedgehog.State.SHUFFLE || h.state() == Hedgehog.State.PAUSE, "out of hearing it is calm");
        assertTrue(harness.sounds.isEmpty());

        Level near = level();
        Hedgehog n = hedgehog(near);
        place(near, NEAR_HEARD);
        frame(near);
        assertEquals(Hedgehog.State.NOTICE, n.state());
        assertEquals(List.of("hedgehog_notice"), harness.sounds, "its own call, no shared alert sound");
        float x = n.position.x;
        int frames = until(near, () -> n.state() != Hedgehog.State.NOTICE, 60);
        assertEquals(Hedgehog.NOTICE_TOTAL, frames * STEP, STEP * 1.5f, "the notice lasts 0.5 s");
        assertEquals(x, n.position.x, .01f, "it does not move while it notices");
        assertEquals(Hedgehog.State.ROLL, n.state());
        assertTrue(n.facingRight, "it faces the hero");

        harness.sounds.clear();
        Level behind = level();   // behind it: to its left the same hearing holds
        Hedgehog b = hedgehog(behind);
        place(behind, 170);
        frame(behind);
        assertEquals(Hedgehog.State.NOTICE, b.state(), "it hears 160 px on either side");
        assertFalse(b.facingRight);
    }

    @Test void theCycleRunsItsTimesWithBothWarningsAndItNeverMoves() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            harness.sounds.clear();
            Level level = level();
            Hedgehog h = noticing(level);
            float x = h.position.x;
            float warning = ExpectedWarnings.of(TrapWarnings.DEFAULT_WARNING_SECONDS, longer);
            int toRoll = until(level, () -> h.state() == Hedgehog.State.ROLL, 60);
            assertEquals(Hedgehog.NOTICE_TOTAL, (toRoll + 1) * STEP, STEP * 1.5f);
            assertEquals(warning, h.warningTotal(), 1e-6f);
            assertTrue(harness.sounds.contains(longer ? "hedgehog_roll_long" : "hedgehog_roll"), harness.sounds.toString());
            int toRolled = until(level, () -> h.state() == Hedgehog.State.ROLLED, 120);
            assertEquals(warning, toRolled * STEP, STEP * 1.5f, "the spines come out when the warning ends");
            int toUnroll = until(level, () -> h.state() == Hedgehog.State.UNROLL, 200);
            assertEquals(Hedgehog.ROLLED_SECONDS, toUnroll * STEP, STEP * 1.5f, "rolled up 1.6 s");
            int toSniff = until(level, () -> h.state() == Hedgehog.State.SNIFF, 60);
            assertEquals(Hedgehog.UNROLL_SECONDS, toSniff * STEP, STEP * 1.5f, "unrolls in 0.3 s");
            int toAgain = until(level, () -> h.state() == Hedgehog.State.ROLL, 120);
            assertEquals(Hedgehog.SNIFF_SECONDS, toAgain * STEP, STEP * 1.5f, "sniffs 1.0 s, then rolls up again while he is near");
            assertEquals(warning, h.warningTotal(), 1e-6f, "a full new roll-up");
            assertEquals(x, h.position.x, .01f, "it never moves from its spot while he is near");
            assertTrue(alive(level), "he stood far away all along");
            assertTrue(Hedgehog.ROLLED_SECONDS + Hedgehog.UNROLL_SECONDS + Hedgehog.SNIFF_SECONDS >= 2.9f);
        }
    }

    @Test void aHeroOutOfHearingIsLostAtTheSniffAndNeverInTheMiddleOfBeingRolledUp() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        place(level, 700);   // far out of hearing, from the first frame of being rolled up
        int rolled = 0;
        while (h.state() == Hedgehog.State.ROLLED) {
            frame(level);
            rolled++;
            assertTrue(rolled < 200);
        }
        assertEquals(Hedgehog.ROLLED_SECONDS, rolled * STEP, STEP * 2, "it finishes being rolled up although he was lost long before");
        assertEquals(Hedgehog.State.UNROLL, h.state());
        until(level, () -> h.state() == Hedgehog.State.SNIFF, 60);
        frame(level);
        assertEquals(Hedgehog.State.SHUFFLE, h.state(), "lost (more than 1.5 s out of hearing), it goes back to its shuffle at the sniff");

        Level again = level();
        Hedgehog a = inState(again, Hedgehog.State.SNIFF);
        place(again, 700);
        until(again, () -> a.state() != Hedgehog.State.SNIFF, 120);
        assertEquals(Hedgehog.State.ROLL, a.state(), "out of hearing less than 1.5 s it rolls up once more");
    }

    @Test void itHearsFromAFortyEightPixelStepThroughAWallAndWithinItsBand() {
        Level step = harness.roomOf("hedgehog-step", 0);
        Hedgehog s = hedgehog(step);
        step.player.position.set(480 - HeroBody.LEFT, 272 - HeroBody.FEET);   // on the 48 px block, body bottom 48 px up
        step.player.velocity().setZero();
        frame(step);
        assertEquals(Hedgehog.State.NOTICE, s.state(), "a hero on a 48 px step is heard (D167)");

        Level wall = harness.roomOf("hedgehog-wall", 0);
        Hedgehog w = hedgehog(wall);
        place(wall, 440);   // behind the wall at x 400..416: a solid does not cut its hearing
        frame(wall);
        assertEquals(Hedgehog.State.NOTICE, w.state(), "it hears through a wall");

        Level high = level();
        Hedgehog hi = hedgehog(high);
        for (int f = 0; f < 30; f++) { hold(high, 440, 82); frame(high); }   // body bottom 82 px up: above the 80 px band
        assertTrue(hi.state() == Hedgehog.State.SHUFFLE || hi.state() == Hedgehog.State.PAUSE, "above its band it hears nothing");
        Level inBand = level();
        Hedgehog ib = hedgehog(inBand);
        hold(inBand, 440, 70);
        frame(inBand);
        assertEquals(Hedgehog.State.NOTICE, ib.state(), "a body within the band is heard");
    }

    @Test void touchIsHarmlessInEveryStateButRolledUp() {
        for (Hedgehog.State state : new Hedgehog.State[]{Hedgehog.State.NOTICE, Hedgehog.State.ROLL, Hedgehog.State.UNROLL, Hedgehog.State.SNIFF}) {
            Level level = level();
            Hedgehog h = inState(level, state);
            overlap(level, h, true);
            for (int f = 0; f < 6; f++) { frame(level); overlap(level, h, true); assertEquals(state, h.state()); }
            assertTrue(alive(level), "touching a soft hedgehog never kills: " + state);
            assertFalse(h.isDefeated(), "and does not kill it either (no stomp, no swing)");
        }
        Level shuffling = level();
        Hedgehog s = hedgehog(shuffling);
        overlap(shuffling, s, true);
        shuffling.player.position.x = s.hitboxBounds().x - HeroBody.LEFT + 4;
        settle(shuffling, 2);
        assertTrue(alive(shuffling));
    }

    @Test void rolledUpAnyTouchKillsAlsoInTheMiddleOfASwingAndALandingToo() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        overlap(level, h, true);
        settle(level, 2);
        assertFalse(alive(level), "touching the spines kills");

        Level swinging = level();
        Hedgehog w = inState(swinging, Hedgehog.State.ROLLED);
        overlap(swinging, w, false);
        press(swinging, Input.Keys.K);
        settle(swinging, 3);
        assertFalse(alive(swinging), "also in the middle of a swing (touchesDuringSwing)");

        Level landing = level();
        Hedgehog l = inState(landing, Hedgehog.State.ROLLED);
        Rectangle body = l.hitboxBounds();
        landing.player.position.set(body.x + 2 - HeroBody.LEFT, body.y - HeroBody.FEET - 24);
        landing.player.velocity().setZero();
        boolean bounced = false;
        for (int f = 0; f < 40 && alive(landing); f++) { frame(landing); bounced |= landing.player.velocity.y < -Player.JUMP_SPEED / 2; }
        assertFalse(alive(landing), "landing on the spines kills");
        assertFalse(bounced, "no stomp, no bounce");
        assertFalse(l.isDefeated());
    }

    @Test void theSwordClinksOnTheSpinesOnceASwingAndAHeroSwingingFromADistanceIsSafe() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        Rectangle body = h.hitboxBounds();
        place(level, body.x + body.width + 10, false);   // 10 px to its right, facing it: the blade (22 px) reaches, his body does not
        harness.sounds.clear();
        press(level, Input.Keys.K);
        int sparks = level.hedgehogFx().hard().count();
        for (int f = 0; f < 40; f++) { frame(level); sparks = Math.max(sparks, level.hedgehogFx().hard().count()); }   // the whole swing: the blade is live for 0.3 s
        assertEquals(List.of("hedgehog_clink"), harness.sounds, "one clink, however many frames the blade is live");
        assertTrue(alive(level), "the spines never touched him");
        assertFalse(h.isDefeated(), "the sword does nothing to the spines");
        assertEquals(Hedgehog.State.ROLLED, h.state());
        assertEquals(0, level.bloodParticles().count(), "no blood");
        assertTrue(sparks > 0, "pale sparks");

        harness.sounds.clear();
        place(level, body.x + body.width + 10, false);
        press(level, Input.Keys.K);
        settle(level, 20);
        assertTrue(h.state() == Hedgehog.State.ROLLED || h.state() == Hedgehog.State.UNROLL);
        assertEquals(List.of("hedgehog_clink"), harness.sounds, "a second swing clinks again, once");
        assertFalse(h.isDefeated());
    }

    @Test void softTheSwordKillsItWithTheUsualBloodAndLeavesItsBody() {
        for (Hedgehog.State state : new Hedgehog.State[]{Hedgehog.State.ROLL, Hedgehog.State.UNROLL, Hedgehog.State.SNIFF}) {
            Level level = level();
            Hedgehog h = inState(level, state);
            Rectangle body = h.hitboxBounds();
            place(level, body.x + body.width + 4, false);
            harness.sounds.clear();
            press(level, Input.Keys.K);
            until(level, h::isDefeated, 30);
            assertTrue(alive(level), "he is not hurt: " + state);
            assertTrue(level.bloodParticles().count() > 0, "the usual light spray (D65): " + state);
            assertTrue(harness.sounds.contains("bounce"), "the shared kill sound");
            settle(level, 60);
            assertTrue(h.isRemains(), "its body stays (D101)");
        }
    }

    /** A snail (always soft, here far from sighting the hero before the blade falls) added to the room of a rolled hedgehog. */
    private com.jlogicsoftware.kimeria.entity.enemy.Snail snailAt(Level level, float x, boolean beforeHedgehog, Hedgehog h) {
        var snail = new com.jlogicsoftware.kimeria.entity.enemy.Snail(harness.assets(), harness.game(), x, 304, 24, 16, 0, 0);
        snail.setPlayer(level.player);
        snail.setLevel(level);
        level.objects.add(snail);
        if (beforeHedgehog) { level.objects.remove(h); level.objects.add(h); }   // the snail now comes first in the map's list
        return snail;
    }

    private Hedgehog rolledStill() {
        Level level = harness.roomOf("hedgehog-wall", 0);   // the hedgehog stands still at x 320; the wall far right of it changes nothing here
        Hedgehog h = hedgehog(level);
        place(level, 480);
        until(level, () -> h.state() == Hedgehog.State.ROLLED, 60 * 5);
        stillLevel = level;
        return h;
    }

    private Level stillLevel;

    @Test void aClinkShieldsOnlyWhatStandsFartherFromTheHeroSoANearSoftMonsterDiesInEitherListOrder() {
        for (boolean snailFirst : new boolean[]{false, true}) {
            Hedgehog h = rolledStill();
            Level level = stillLevel;
            var snail = snailAt(level, 335, snailFirst, h);   // its body 336..356, the ball's 323..341 (hedgehog at x 320, standing still)
            place(level, 358, false);                          // the blade reaches 22 px to 336: both are in it, the snail is nearer
            press(level, Input.Keys.K);
            settle(level, 40);
            assertTrue(snail.isDefeated(), "the nearer soft snail dies, snail listed " + (snailFirst ? "first" : "second"));
            assertTrue(alive(level));
            assertFalse(h.isDefeated());
        }
    }

    @Test void aSoftMonsterBehindTheBallIsShieldedByItsClink() {
        Hedgehog h = rolledStill();
        Level level = stillLevel;
        var snail = snailAt(level, 312, false, h);   // body 313..333, behind the ball (centre 332) as the hero stands to its right
        place(level, 352, false);                    // the blade reaches to 330: it overlaps the ball and 3 px of the snail
        harness.sounds.clear();
        press(level, Input.Keys.K);
        settle(level, 40);
        assertFalse(snail.isDefeated(), "the ball clinked first and shielded the snail behind it");
        assertTrue(harness.sounds.contains("hedgehog_clink"));
        assertTrue(alive(level));
    }

    @Test void softAStompKillsItWithTheNormalBounceAndRolledItDoesNot() {
        for (Hedgehog.State state : new Hedgehog.State[]{Hedgehog.State.NOTICE, Hedgehog.State.ROLL, Hedgehog.State.UNROLL, Hedgehog.State.SNIFF}) {
            Level level = level();
            Hedgehog h = inState(level, state);
            Rectangle body = h.hitboxBounds();
            level.player.position.set(body.x + body.width / 2 - HeroBody.CENTRE, body.y - HeroBody.FEET - 20);
            level.player.velocity().setZero();
            boolean bounced = false;
            for (int f = 0; f < 60 && !h.isDefeated(); f++) { frame(level); bounced |= level.player.velocity.y < 0; }
            assertTrue(h.isDefeated() && bounced, "stomped, with the bounce: " + state);
            assertTrue(h.isRemains(), state.toString());
            assertTrue(alive(level), state.toString());
        }
    }

    @Test void aFireballAStoneAndATorchKillItInEveryState() {
        for (Hedgehog.State state : new Hedgehog.State[]{Hedgehog.State.SHUFFLE, Hedgehog.State.NOTICE, Hedgehog.State.ROLL,
            Hedgehog.State.ROLLED, Hedgehog.State.UNROLL, Hedgehog.State.SNIFF}) {
            for (int weapon = 0; weapon < 3; weapon++) {
                Level level = level();
                if (state == Hedgehog.State.SHUFFLE) settle(level, 90);   // the hero finishes appearing: only then can he fight
                Hedgehog h = state == Hedgehog.State.SHUFFLE ? hedgehog(level) : inState(level, state);
                String name = state + " weapon " + weapon;
                if (weapon == 0) h.hitByFire();   // what Fireball calls on a monster it reaches (a real one flies in the next test)
                else {   // a real thrown stone (collidedWithActor(true)) and a real thrown torch (hitByFire), through Carryable's flight
                    Rectangle body = h.hitboxBounds();
                    var kind = weapon == 1 ? com.jlogicsoftware.kimeria.entity.items.Carryable.Kind.STONE : com.jlogicsoftware.kimeria.entity.items.Carryable.Kind.TORCH;
                    var thrown = new com.jlogicsoftware.kimeria.entity.items.Carryable(level, 9000 + weapon, kind, body.x + 2, body.y - 8);
                    level.objects.add(thrown);
                    thrown.release(body.x + 2, body.y - 8, true, true);
                    for (int f = 0; f < 30 && !h.isDefeated(); f++) frame(level);
                }
                assertTrue(h.isDefeated(), name);
                settle(level, 30);
                assertTrue(h.isRemains(), "body left: " + name);
                assertEquals(0, level.bloodParticles().count(), "no blood from a missile: " + name);
            }
        }
    }

    @Test void aRealFireballKillsItRolledUpFromADistanceAndNothingMovesTheHero() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        Rectangle body = h.hitboxBounds();
        place(level, body.x + body.width + 90, false);
        press(level, Input.Keys.L);
        until(level, h::isDefeated, 120);
        assertTrue(alive(level));
        assertTrue(h.isRemains());
        assertEquals(0, level.bloodParticles().count(), "no blood from fire (D99)");
    }

    @Test void aThrownStoneKillsItInAnyState() {
        Level level = level();
        Hedgehog h = hedgehog(level);
        place(level, 108);
        harness.held.clear(); frame(level); harness.held.add(Input.Keys.W); frame(level);   // Up alone interacts (D126)
        harness.held.clear(); frame(level);
        var stone = level.player.carriedObject();
        assertNotNull(stone, "picked up the stone");
        // point blank: the thrown stone leaves the hand over the hedgehog's box
        Rectangle body = h.hitboxBounds();
        place(level, body.x + body.width + 2, false);
        frame(level);
        press(level, Input.Keys.L);
        until(level, h::isDefeated, 60);
        assertTrue(h.isRemains());
        assertTrue(alive(level));
    }

    @Test void aTouchOfTheLastFrameLandsOnItsNextFrameSoAKillOnThatFrameWins() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        overlap(level, h, true);
        h.collidedWithActor(false);   // the hero's touch, flagged on this frame
        assertTrue(alive(level), "the touch lands on the hedgehog's next frame, not at once");
        h.hitByFire();                // a fireball, a stone or a torch kills it on the same frame
        settle(level, 10);
        assertTrue(alive(level), "the missile wins the tie");

        Level cast = level();
        Hedgehog c = inState(cast, Hedgehog.State.ROLLED);
        Rectangle body = c.hitboxBounds();
        place(cast, body.x + body.width - 6, false);   // his body over the spines from the first frame, a ball cast on that frame
        press(cast, Input.Keys.L);
        settle(cast, 10);
        assertTrue(c.isDefeated(), "the ball cast on the first frame of the touch killed it");
        assertTrue(alive(cast), "and the touch of that frame found it dead");
    }

    @Test void aDeathResetsItCalmAtItsSpawnSoftWithNoPendingTouch() {
        Level level = level();
        Hedgehog h = inState(level, Hedgehog.State.ROLLED);
        overlap(level, h, true);
        h.collidedWithActor(false);
        h.revisit(level.player);
        assertEquals(Hedgehog.State.SHUFFLE, h.state());
        assertEquals(320, h.position.x, .01f);
        assertFalse(h.facingRight);
        place(level, 700);
        settle(level, 5);
        assertTrue(alive(level), "no touch is left pending across the reset");
    }

    // ---- the blind runner and the patient hero ----------------------------------------------------------------------------

    /**
     * A hero who holds left through the 48 px tunnel from the room's far end, starting after {@code delay} frames, jumping and swinging
     * at the frames {@code seed} picks (a negative seed has the same random stream but jumps and swings are off unless the flags say
     * otherwise). A swing holds him still for its length, so a hero who swings a lot waits outside its reach like the patient one: he may
     * arrive while it is soft and pass, or kill it. Returns 0 when he is dead before he is through, 1 when he got through after it was
     * killed, 2 through with it alive, 3 neither within 30 s.
     */
    private int blindRunner(int delay, long seed, boolean jumps, boolean swings, boolean longer) throws Exception {
        setLonger(longer);
        Level level = harness.roomOf("hedgehog-tunnel", 0);
        Hedgehog h = hedgehog(level);
        Random random = new Random(seed);
        harness.held.clear();
        int jumpUntil = -1;
        for (int f = 0; f < 60 * 30; f++) {
            if (f >= delay) {
                harness.held.add(Input.Keys.A);
                if (jumps && f >= jumpUntil && random.nextInt(25) == 0) { jumpUntil = f + 12; harness.pressed.add(Input.Keys.J); }
                if (jumps && f < jumpUntil) harness.held.add(Input.Keys.J); else harness.held.remove(Input.Keys.J);
                if (swings && random.nextInt(20) == 0) harness.pressed.add(Input.Keys.K);
            }
            frame(level);
            if (!alive(level)) return 0;
            if (level.player.position.x + HeroBody.RIGHT < 190) return h.isDefeated() ? 1 : 2;
        }
        return 3;
    }

    @Test void aBlindRunnerDiesInItsFortyEightPixelTunnel() throws Exception {
        int swingingDied = 0, swingingRuns = 0, jumpingDied = 0, jumpingRuns = 0;
        for (boolean longer : new boolean[]{false, true}) {
            for (int delay = 0; delay < 60 * 5; delay += 23) {
                String at = ", start " + delay + (longer ? " (assist)" : "");
                assertEquals(0, blindRunner(delay, -1, false, false, longer), "plain run" + at);
                for (long seed = 1; seed <= 6; seed++) {
                    int r = blindRunner(delay, seed, true, false, longer);
                    if (!longer) assertEquals(0, r, "jumping, seed " + seed + at);
                    else {   // with the assist the soft wind-up (1.3 s) outlasts his run in from its hearing (1.24 s): a hop can land on it, a stomp
                        assertTrue(r == 0 || r == 1, "jumping, seed " + seed + at + ": " + r);
                        jumpingRuns++;
                        if (r == 0) jumpingDied++;
                    }
                }
                // A swing holds him still, so a hero who swings at random is waiting outside its reach: he may arrive while it is soft
                // and pass (or kill it); most of those who arrive while it is rolled up die.
                for (long seed = 0; seed <= 6; seed++) {
                    int r = blindRunner(delay, seed == 0 ? -1 : seed, seed > 0, true, longer);
                    assertNotEquals(3, r, "swinging, seed " + seed + at);
                    swingingRuns++;
                    if (r == 0) swingingDied++;
                }
            }
        }
        // The counts GAME_DESIGN.md quotes, pinned: a change of the cycle or of the hero's swing moves them, and then the card is re-measured.
        assertEquals(84, jumpingRuns);
        assertEquals(74, jumpingDied, "jumping blind runners that die with the assist");
        assertEquals(196, swingingRuns);
        assertEquals(146, swingingDied, "swinging blind runners that die");
    }

    @Test void aPatientHeroWhoWaitsOutsideItsReachPassesWithTheSword() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = harness.roomOf("hedgehog-tunnel", 0);
            Hedgehog h = hedgehog(level);
            harness.held.clear();
            boolean swung = false, waiting = false;
            for (int f = 0; f < 60 * 30 && alive(level); f++) {
                Rectangle body = h.hitboxBounds(), hero = level.player.hitboxBounds();
                float gap = hero.x - (body.x + body.width);
                boolean soft = h.state() == Hedgehog.State.UNROLL || h.state() == Hedgehog.State.SNIFF;
                harness.held.clear();
                if (h.isDefeated()) harness.held.add(Input.Keys.A);   // through
                else if (gap > 40 || waiting && (!soft)) { if (gap > 40) harness.held.add(Input.Keys.A); }
                else if (soft && gap > 14) harness.held.add(Input.Keys.A);
                else if (soft && !swung) { harness.pressed.add(Input.Keys.K); swung = true; }
                waiting |= gap <= 40;
                if (h.state() == Hedgehog.State.ROLL) swung = false;
                frame(level);
                if (level.player.position.x + HeroBody.RIGHT < 190) break;
            }
            assertTrue(alive(level), "the patient hero lives" + (longer ? " (assist)" : ""));
            assertTrue(h.isDefeated(), "and killed it while it was soft" + (longer ? " (assist)" : ""));
            assertTrue(level.player.position.x + HeroBody.RIGHT < 190, "and got through the tunnel" + (longer ? " (assist)" : ""));
        }
    }

    @Test void loadChecksKeepItsRangeInTheRoomOnWholeFloorClearOfSolidsAndOffTheEntrance() {
        IllegalArgumentException entrance = assertThrows(IllegalArgumentException.class, () -> harness.roomOf("hedgehog-entrance", 0));
        assertTrue(entrance.getMessage().contains("entrance"), entrance.getMessage());
        IllegalArgumentException gap = assertThrows(IllegalArgumentException.class, () -> harness.roomOf("hedgehog-gap", 0));
        assertTrue(gap.getMessage().contains("without gaps"), gap.getMessage());
        IllegalArgumentException solid = assertThrows(IllegalArgumentException.class, () -> harness.roomOf("hedgehog-solid", 0));
        assertTrue(solid.getMessage().contains("solid"), solid.getMessage());
        IllegalArgumentException room = assertThrows(IllegalArgumentException.class, () -> harness.roomOf("hedgehog-room", 0));
        assertTrue(room.getMessage().contains("leaving the room"), room.getMessage());
        // An entrance 45 px inside the range's hearing (the body's range ends at 405, the entrance body starts about 450): far more than 16 px away.
        IllegalArgumentException hearing = assertThrows(IllegalArgumentException.class, () -> harness.roomOf("hedgehog-hearing", 0));
        assertTrue(hearing.getMessage().contains("entrance within hearing"), hearing.getMessage());
        assertNotNull(level(), "the fixture itself passes: its entrance stands beyond the hearing");
        assertNotNull(harness.roomOf("hedgehog-tunnel", 0));
        assertNotNull(harness.roomOf("hedgehog-step", 0));
    }
}
