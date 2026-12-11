package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The falling stone that strikes ahead (#945, D220) in the fixture {@code ahead-stone-test}: the floor top at y 320, the stone under a
 * block at x 400-416, y 64-80, so it drops 240 px in 0.73 s; its zone starts 126 px before the column, which puts the middle of a
 * hero running at 129 px/s in mid-column at the landing. The zone is tall (y 128 to 320): a 32 px one lets a jumping runner fly over
 * it unseen. World Y grows downward.
 */
class AheadStoneTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float ZONE_LEFT = 274, STONE_LEFT = 400, STONE_RIGHT = 416, FLOOR = 320, LIP = 64;
    /** The run-up starts here, the body's left edge; far enough before the zone for the full speed. */
    private static final float START = 100;
    private static final int STOP_FRAMES = 18, RUN_FRAMES = 240, NEVER = -1;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level load(String map) { return new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), map, Rectangle::new); }

    private static FallingStone stone(Level l) {
        return l.objects.stream().filter(FallingStone.class::isInstance).map(FallingStone.class::cast).findFirst().orElseThrow();
    }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    /** Whether the hero of the last {@link #run} was in the air when he set the stone off. */
    private boolean flyingIn;

    /** Runs right, jumping at frame {@code jumpAt} of the run and standing {@code stop} frames once {@code stopAfter} of the warning has run. */
    private Level run(float start, int jumpAt, int stop, int stopAfter) {
        Level l = load("ahead-stone-test");
        FallingStone s = stone(l);
        l.player.position.set(start - HeroBody.LEFT, FLOOR - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
        for (int i = 0; i < 2; i++) l.update(STEP);
        int since = 0;
        for (int i = 0; i < RUN_FRAMES && !l.player.isGotHit(); i++) {
            if (s.state() != FallingTrap.State.ARMED) since++;
            h.held.clear();
            h.pressed.clear();
            if (since <= stopAfter || since > stopAfter + stop) h.held.add(Input.Keys.D);
            if (jumpAt != NEVER && i >= jumpAt) h.held.add(Input.Keys.J); // held: the full jump
            if (i == jumpAt) h.pressed.add(Input.Keys.J);
            l.update(STEP);
            if (since == 0 && s.state() != FallingTrap.State.ARMED) flyingIn = !l.player.isOnGround();
            if (s.isSpent() && l.player.hitboxBounds().x > STONE_RIGHT) break;
        }
        h.held.clear();
        h.pressed.clear();
        assertNotEquals(FallingTrap.State.ARMED, s.state(), "start " + start + " jump " + jumpAt + ": it was triggered");
        return l;
    }

    @Test void anEvenRunIsHitWhereverItStarts() {
        for (float start = START; start < START + 3; start += 0.25f) {
            Level l = run(start, NEVER, 0, 0);
            assertTrue(l.player.isGotHit(), "start " + start);
            float middle = l.player.hitboxBounds().x + HeroBody.W / 2;
            assertTrue(middle > STONE_LEFT - HeroBody.W / 2 && middle < STONE_RIGHT + HeroBody.W / 2, "under the column, not caught early: " + middle);
        }
    }

    /** The zone is tall, so no jump carries a runner over its edge; he flies on at the running speed, so jumping does not answer it. */
    @Test void aJumpOverTheZonesEdgeStillTriggersTheStone() {
        boolean flewIn = false;
        for (int jumpAt = 40; jumpAt < 80; jumpAt += 2) {
            Level l = run(START, jumpAt, 0, 0);
            flewIn |= flyingIn;
            assertTrue(l.player.isGotHit(), "a jump at frame " + jumpAt);
        }
        assertTrue(flewIn, "some jump must cross the zone's edge in the air");
    }

    /** A stop of 0.3 s any time in the warning or the first of the fall: the hero is short of the column at the landing. */
    @Test void aStopOfThreeTenthsOfASecondSparesHim() {
        for (int after = 0; after <= 45; after += 5) {
            Level l = run(START, NEVER, STOP_FRAMES, after);
            assertFalse(l.player.isGotHit(), "a stop " + after + " frames after the trigger");
            assertTrue(l.player.hitboxBounds().x > STONE_RIGHT, "and he runs on past it");
        }
    }

    @Test void withTheLongerWarningsItLandsBehindARunner() throws Exception {
        setLonger(true);
        Level l = load("ahead-stone-test");
        FallingStone s = stone(l);
        l.player.position.set(START - HeroBody.LEFT, FLOOR - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
        for (int i = 0; i < RUN_FRAMES && !s.isSpent(); i++) {
            h.held.add(Input.Keys.D);
            l.update(STEP);
        }
        h.held.clear();
        assertTrue(s.isSpent());
        assertFalse(l.player.isGotHit());
        assertTrue(l.player.hitboxBounds().x > STONE_RIGHT, "the stone lands behind him, he is at " + l.player.hitboxBounds().x);
    }

    @Test void theLookAndTheZoneCannotDisagree() {
        assertTrue(error("falling-bad-ahead-unsaid-test").contains("must say so"), "96 px of lead without the property");
        assertTrue(error("falling-bad-ahead-near-test").contains("cannot carry 'ahead'"), "the property with 95 px of lead");
        assertTrue(error("falling-bad-ahead-flag-test").contains("not true or false"), "a flag that is neither");
        assertFalse(stone(load("falling-traps-test")).ahead(), "a plain stone loads as before");
    }

    private String error(String map) { return assertThrows(IllegalArgumentException.class, () -> load(map), map).getMessage(); }

    @Test void itsLookIsItsOwnAndTheShardsLieWhereItLands() {
        Level l = load("ahead-stone-test");
        FallingStone s = stone(l);
        assertTrue(s.ahead());
        assertEquals(LIP, s.lipBounds().y, 0.01f);
        assertEquals(SpriteSheets.TRAP_AHEAD_ROOTS.width(), s.lipBounds().width, 0.01f);
        Rectangle shards = s.shardBounds();
        assertEquals(FLOOR, shards.y + shards.height, 0.01f, "on the floor line");
        assertEquals((STONE_LEFT + STONE_RIGHT) / 2, shards.x + shards.width / 2, 0.01f);
        assertNull(stone(load("falling-traps-test")).shardBounds(), "a plain stone has none");
    }

    /** Taller than its lethal box, the drawn stone never rises above where it hung, and its point is on the box's bottom when it can hit. */
    @Test void theDrawnStoneLeavesTheRootsAndComesDownWithItsBox() {
        Level l = load("ahead-stone-test");
        FallingStone s = stone(l);
        assertEquals(LIP + FallingStone.ROOTS_STONE_DROP_PX, s.stoneDrawTop(), 0.01f);
        l.player.position.set(ZONE_LEFT - HeroBody.LEFT, FLOOR - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
        float last = s.stoneDrawTop();
        for (int i = 0; i < RUN_FRAMES && !s.isSpent(); i++) {
            l.update(STEP);
            assertTrue(s.stoneDrawTop() >= last, "never upward");
            last = s.stoneDrawTop();
            if (s.bodyBounds().y > LIP + 32) assertEquals(s.bodyBounds().y + 16, last + SpriteSheets.TRAP_AHEAD_STONE.height(), 0.01f, "the point on the box's bottom");
        }
        assertTrue(s.isSpent());
        assertEquals(FLOOR, s.stoneDrawTop() + SpriteSheets.TRAP_AHEAD_STONE.height(), 0.01f);
    }
}
