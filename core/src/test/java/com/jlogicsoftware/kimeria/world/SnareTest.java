package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The snare (#956, D251) on the fixtures snare-test.tmx (floor top y 320; a left-bend snare whose loop is x 224..248, y 314..320, a
 * right-bend one at x 416, a stone at x 96), snare-bat.tmx (a bat over the hanging body), snare-owl.tmx (an owl at x 208 whose eyes
 * open from 0.5 s to 1.7 s) and the bad maps. The hero hangs with his feet 64 px over the floor (body y 228..256) and is let down at 3 s.
 */
class SnareTest {
    private static final float FLOOR = 320, STEP = HeadlessLevelHarness.STEP, LOOP_CX = 236, HANG_BODY_TOP = FLOOR - 92, HANG_BODY_FEET = FLOOR - Snare.HANG_FEET;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle(0, 0, 640, 368);

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level room(String map) { return h.room(map, map, () -> view); }
    private void frame(Level level) { level.update(STEP); h.pressed.clear(); }
    private void frames(Level level, int n) { for (int i = 0; i < n; i++) frame(level); }
    private void frames(Level level, float seconds) { frames(level, Math.round(seconds / STEP)); }
    private static Snare snare(Level level, int n) {
        int seen = 0;
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Snare s && seen++ == n) return s;
        throw new AssertionError("no snare " + n);
    }
    private static Rectangle body(Level level) { return level.player.hitboxBounds(); }
    private static boolean alive(Level level) { return !level.player.isGotHit(); }

    private void place(Level level, float cx) {
        level.player.position.set(cx - HeroBody.CENTRE, FLOOR - 48);
        level.player.velocity().setZero();
        h.held.clear();
    }

    /** The hero walks into the loop and is lifted; returns once hanging. */
    private Level caught(String map) {
        Level level = room(map);
        place(level, LOOP_CX);
        frames(level, 4);
        assertTrue(level.player.isSnared(), "feet in the loop catch him");
        frames(level, Snare.LIFT_SECONDS + .05f);
        return level;
    }

    private void swing(Level level) { h.held.add(Input.Keys.K); h.pressed.add(Input.Keys.K); frame(level); h.held.clear(); }

    @Test void standingInTheLoopHangsHimAtTheRightHeightAndHarmless() {
        Level level = caught("snare-test");
        Rectangle b = body(level);
        assertEquals(HANG_BODY_TOP, b.y, .6f);
        assertEquals(HANG_BODY_FEET, b.y + b.height, .6f);
        assertEquals(LOOP_CX, b.x + b.width / 2, .6f);
        assertEquals(Snare.Phase.HELD, snare(level, 0).phase());
        frames(level, 1.5f);
        assertTrue(alive(level), "the snare kills nothing by itself");
        assertEquals(HANG_BODY_FEET, body(level).y + body(level).height, .6f, "he hangs still");
    }

    @Test void theLiftTakesAboutTwoTenthsAndItIsMovementButHangingStillIsNot() {
        Level level = room("snare-test");
        place(level, LOOP_CX);
        frames(level, 4);
        assertTrue(level.player.isSnared());
        assertTrue(level.player.isMovingOfOwn(), "the lift is movement (owl)");
        frames(level, Snare.LIFT_SECONDS + .05f);
        assertFalse(level.player.isMovingOfOwn(), "hanging still is not movement");
    }

    @Test void heCannotWalkJumpClimbOrThrowButCanTurnAndSwing() {
        Level level = caught("snare-test");
        float x = level.player.position.x, y = level.player.position.y;
        h.held.add(Input.Keys.D); h.held.add(Input.Keys.J); h.held.add(Input.Keys.W);
        frames(level, 10);
        assertEquals(x, level.player.position.x, .01f);
        assertEquals(y, level.player.position.y, .01f);
        h.held.clear();
        assertTrue(level.player.isSnared());
        h.held.add(Input.Keys.A); frames(level, 3);
        assertFalse(level.player.facingRight, "he can turn");
        h.held.clear();
    }

    @Test void theHangingPictureSwaysToBothSidesAndHisBoxStaysStill() {
        Level level = room("snare-test");
        Snare snare = snare(level, 0);
        Carryable stone = null;
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Carryable c) stone = c;
        // He picks the stone up and walks into the loop with it in his hand.
        level.player.position.set(108 - HeroBody.RIGHT, 272);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        frame(level); h.held.add(Input.Keys.W); frame(level); h.held.clear(); frame(level);
        for (int f = 0; !level.player.isSnared() && f < 600; f++) { h.held.clear(); h.held.add(Input.Keys.D); frame(level); }
        h.held.clear();
        assertTrue(level.player.isSnared());
        assertEquals(stone, level.player.carriedObject());

        DrawLog log = new DrawLog();
        String stoneSheet = ((HeadlessLevelHarness.CellRegion) SpriteSheets.STONE.frame(h.assets())).path;
        String cordSheet = ((HeadlessLevelHarness.CellRegion) SpriteSheets.TRAP_SNARE_CORD.frame(h.assets(), 0, 0)).path;
        float heroFromRest = Float.NaN, stoneFromBox = Float.NaN, ringFromRest = Float.NaN;
        float least = 0f, most = 0f, first = 0f;
        for (int i = Math.round((Snare.LIFT_SECONDS + Snare.SWAY_SECONDS) / STEP); i > 0; i--) {
            frame(level);
            float restX = level.player.position.x, stoneX = stone.position.x, sway = snare.swayX();
            log.clear();
            level.player.render(log);
            assertEquals(restX, level.player.position.x, 0f, "drawing leaves his box where it was");
            assertEquals(stoneX, stone.position.x, 0f, "and the thing in his hand");
            float[] hero = log.drawsOf("hero").get(0), ring = log.drawsOf("trap-snare-ring").get(0), held = log.drawsOf(stoneSheet).get(0);
            if (snare.heldSeconds() <= Snare.LIFT_SECONDS) continue;
            java.util.List<float[]> cord = log.drawsOf(cordSheet);
            float tied = snare.hangX() - Snare.CORD_WIDTH / 2;
            assertEquals(tied, cord.get(0)[0], .001f, "the cord stays tied to the tip");
            if (!snare.fraying()) assertEquals(tied + sway, cord.get(cord.size() - 1)[0], .001f, "and its end leans after him");
            if (first == 0f) first = sway;
            least = Math.min(least, sway);
            most = Math.max(most, sway);
            if (Float.isNaN(heroFromRest)) {
                heroFromRest = hero[0] - level.player.frameX() - sway;
                ringFromRest = ring[0] - snare.hangX() - sway;
                stoneFromBox = held[0] - stone.position.x - sway;
            }
            assertEquals(level.player.frameX() + sway + heroFromRest, hero[0], .001f, "the hero is drawn swung");
            assertEquals(snare.hangX() + sway + ringFromRest, ring[0], .001f, "the ring swings with him");
            assertEquals(stone.position.x + sway + stoneFromBox, held[0], .001f, "and the stone in his hand");
        }
        assertEquals(0f, heroFromRest, .001f);
        assertEquals(-Snare.SWAY_PX, least, 0f);
        assertEquals(Snare.SWAY_PX, most, 0f);
        assertTrue(first > 0f, "a tree on the left: he swings away from its root first");
        swing(level);
        frames(level, Player.ATTACK_WINDUP_SECONDS + STEP);
        assertEquals(0f, snare.swayX(), 0f, "a cut snare does not sway");
    }

    @Test void theRightBendSwaysTheOtherWayFirst() {
        Level level = room("snare-test");
        place(level, 428);
        frames(level, 4);
        Snare snare = snare(level, 1);
        for (int i = 0; i < 60 && snare.swayX() == 0f; i++) frame(level);
        assertTrue(snare.swayX() < 0f);
    }

    @Test void aSwingCutsTheCordWhenTheBladeGoesLiveAndHeFallsWithControlBack() {
        Level level = caught("snare-test");
        h.sounds.clear();
        h.held.add(Input.Keys.K); h.pressed.add(Input.Keys.K); frame(level); h.held.clear();
        int f = 0;
        while (level.player.isSnared() && f++ < 60) { assertFalse(level.player.isBladeLive()); frame(level); }
        assertFalse(level.player.isSnared(), "cut");
        assertTrue(f >= 2, "not at the press itself, at the live frame");
        assertTrue(h.sounds.contains("snare_cut"), h.sounds.toString());
        frames(level, 1.0f);
        assertEquals(FLOOR, body(level).y + body(level).height, .6f, "he fell to the floor");
        assertTrue(alive(level));
        float x = level.player.position.x;
        h.held.add(Input.Keys.D); frames(level, 10);
        assertTrue(level.player.position.x > x, "control is back");
        h.held.clear();
        frames(level, 4);
        assertEquals(Snare.Phase.SPRUNG, snare(level, 0).phase());
        assertFalse(level.player.isSnared(), "a sprung snare never catches again");
    }

    @Test void doingNothingFraysTheCordAndLetsHimDownAtThreeSeconds() {
        Level level = caught("snare-test");
        h.sounds.clear();
        float t = Snare.LIFT_SECONDS + .05f;
        while (level.player.isSnared() && t < 5) { frame(level); t += STEP; }
        assertEquals(Snare.HANG_SECONDS, snare(level, 0).heldSeconds() >= Snare.HANG_SECONDS ? t - .05f : -1, .1f);
        assertFalse(level.player.isSnared());
        assertEquals(1, h.sounds.stream().filter("snare_fray"::equals).count(), h.sounds.toString());
        assertTrue(alive(level));
    }

    @Test void aJumpClearsTheLoop() {
        Level level = room("snare-test");
        place(level, LOOP_CX - 50);
        frames(level, 4);
        h.held.add(Input.Keys.D); h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J);
        for (int i = 0; i < 90 && level.player.position.x + HeroBody.CENTRE < LOOP_CX + 40; i++) {
            frame(level);
            assertFalse(level.player.isSnared(), "a jump clears the loop");
        }
        h.held.clear();
        assertTrue(level.player.position.x + HeroBody.CENTRE >= LOOP_CX + 40, "he got across");
    }

    @Test void aThrownStoneSpringsItEmptyAndTheStoneIsNotConsumed() {
        Level level = room("snare-test");
        Snare s = snare(level, 0);
        Carryable stone = null;
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Carryable c) stone = c;
        assertNotNull(stone);
        h.sounds.clear();
        int hits = 0;
        for (float from = 120; from <= 220 && hits == 0; from += 2) {
            Level l = room("snare-test");
            Snare sn = snare(l, 0);
            l.player.position.set(108 - HeroBody.RIGHT, 272);
            l.player.velocity().setZero(); l.player.facingRight = true;
            h.held.clear(); frame(l); h.held.add(Input.Keys.W); frame(l); h.held.clear(); frame(l);
            for (int f = 0; body(l).x + body(l).width < from && f < 600; f++) { h.held.clear(); h.held.add(Input.Keys.D); frame(l); }
            h.held.clear(); frames(l, 20);
            h.held.add(Input.Keys.L); h.pressed.add(Input.Keys.L); frame(l); h.held.clear();
            for (int i = 0; i < 90 && sn.phase() == Snare.Phase.SET; i++) frame(l);
            if (sn.phase() == Snare.Phase.SPRUNG) { hits++; assertFalse(l.player.isSnared()); assertTrue(alive(l)); assertTrue(h.sounds.contains("snare_whip")); }
        }
        assertTrue(hits > 0, "a stone thrown at the loop springs it empty");
        assertEquals(Snare.Phase.SET, s.phase());
    }

    @Test void sprungItStaysUpUntilARetryRebuildsIt() {
        Level level = room("snare-test");
        Snare s = snare(level, 0);
        assertTrue(s.springFromAfar());
        assertFalse(s.springFromAfar(), "only once");
        frames(level, 30);
        assertEquals(Snare.Phase.SPRUNG, s.phase());
        place(level, LOOP_CX); frames(level, 5);
        assertFalse(level.player.isSnared());
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals(Snare.Phase.SET, snare(level, 0).phase(), "a retry rebuilds it set");
    }

    @Test void somethingElseCanStillKillHimWhileHeHangsAndHeIsReleased() {
        Level level = caught("snare-bat");
        for (int i = 0; i < 240 && alive(level); i++) frame(level);
        assertFalse(alive(level), "the bat over the hanging body kills him");
        assertFalse(level.player.isSnared(), "death releases the snare");
    }

    @Test void theOwlDoesNotStrikeAHangingHero() {
        Level level = room("snare-owl");
        place(level, LOOP_CX); frames(level, 4);
        assertTrue(level.player.isSnared());
        Owl owl = null;
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Owl o) owl = o;
        assertNotNull(owl);
        boolean seenOpen = false;
        for (int f = 0; f < 120; f++) { frame(level); if (owl.state() == Owl.State.OPEN) seenOpen = true; if (level.player.isSnared() && seenOpen) assertTrue(alive(level), "hanging still is not movement"); }
        assertTrue(seenOpen, "the owl opened its eyes while he hung");
        assertTrue(alive(level));
    }

    @Test void aHeldPressDoesNotCutOnItsOwnAndAFreshOneDoes() {
        Level level = room("snare-test");
        h.held.add(Input.Keys.K);
        place(level, LOOP_CX); h.held.add(Input.Keys.K);
        frames(level, Snare.LIFT_SECONDS + .5f);
        assertTrue(level.player.isSnared(), "a key held down from before the catch is not a fresh press");
        h.held.clear(); frames(level, 2);
        swing(level);
        frames(level, 30);
        assertFalse(level.player.isSnared());
    }

    @Test void gamepadAndTouchActionCutToo() {
        for (int device = 0; device < 2; device++) {
            Level level = caught("snare-test");
            if (device == 0) h.padAction = true; else h.touchAction = true;
            frame(level);
            h.padAction = false; h.touchAction = false;
            frames(level, 30);
            assertFalse(level.player.isSnared(), device == 0 ? "gamepad" : "touch");
        }
    }

    @Test void theRightBendWorksTheSame() {
        Level level = room("snare-test");
        place(level, 428); frames(level, 4);
        assertTrue(level.player.isSnared());
        assertFalse(snare(level, 1).bendsLeft());
    }

    @Test void theLoadRulesFail() {
        assertThrows(IllegalArgumentException.class, () -> room("snare-bad-bend"));
        assertThrows(IllegalArgumentException.class, () -> room("snare-no-floor"));
        assertThrows(IllegalArgumentException.class, () -> room("snare-on-entrance"));
    }
}
