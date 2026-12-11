package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The four rooms of forest-1 that a blind runner passed too often (#946, {@link BlindRunnerTest}) still have an honest route: a scripted
 * hero who looks before he acts passes each of them with no charge, whenever he sets off, with and without the longer-warnings assist.
 * He stands at the entrance for 0 to {@link #STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. World Y grows downward: the floor top is y 304. Scripted measurements, not playtests.
 */
class Forest1PitRoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    /** Frames of waiting at the entrance that are tried: longer than one cycle of the escalator (7.7 s) and of the mobs' rhythms. */
    private static final int STARTS = 720;
    private static final int RUN_FRAMES = 60 * 30;
    /** The slowest start of each room, pinned within 0.1 s. */
    private static final float SLOWEST_MOB_S = 6.03f, SLOWEST_DEADFALL_S = 4.80f, SLOWEST_ESCALATORS_S = 7.68f, SLOWEST_SPIDER_S = 9.63f, SLOWEST_SPIDER_ASSIST_S = 9.88f, ESCALATORS_PIT_DEATH_S = 3.90f;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** What the hero presses in a frame: the keys go into {@code h.held} and {@code h.pressed}. */
    private interface Hero { void act(Level level, Rectangle body); }

    private void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    private int run(Level level, int delay, java.util.function.Function<Level, Hero> hero) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) { level.update(STEP); if (level.player.isGotHit()) return -1; }
        Hero script = hero.apply(level);
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            if (level.player.isGotHit()) return -1;
            if (level.atRoomExit()) return f;
        }
        return -1;
    }

    /** Runs every start, normally and with the assist: the slowest time, its wait for a good start included, is pinned. */
    private void everyStart(String room, float slowest, float slowestLonger, int minimumGoodStarts, java.util.function.Function<Level, Hero> hero) {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = h.room("forest-1", room);
            level.rangedStock.restore(0);
            int[] frames = new int[STARTS];
            int good = 0, next = -1, worst = 0;
            for (int d = 0; d < STARTS; d++) { frames[d] = run(level, d, hero); if (frames[d] > 0) good++; }
            for (int d = STARTS - 1; d >= 0; d--) {
                if (frames[d] > 0) next = d;
                if (next >= 0) worst = Math.max(worst, next - d + frames[next]);
            }
            System.out.printf(java.util.Locale.ROOT, "PITROOM %s: first %.2f s, slowest %.2f s, %d of %d starts at once (longer=%s)%n",
                room, frames[0] * STEP, worst * STEP, good, STARTS, longer);
            assertTrue(good >= minimumGoodStarts, room + ": " + good + " of " + STARTS + " starts pass at once, longer=" + longer);
            assertEquals(longer ? slowestLonger : slowest, worst * STEP, PIN_MARGIN, room + ": the slowest start, longer=" + longer);
            assertTrue(worst * STEP <= LIMIT_SECONDS, room + ": the slowest start keeps to 20 s");
        }
        setLonger(false);
    }

    private void walk(boolean right) { h.held.add(right ? Input.Keys.D : Input.Keys.A); }
    private void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
    private static float right(Rectangle body) { return body.x + body.width; }
    private static float feet(Rectangle body) { return body.y + body.height; }

    /** One fresh press of the sword at a live monster just ahead of the grounded hero. */
    private final class Sword {
        private boolean swinging;
        void answer(Level level, Rectangle me) {
            boolean ahead = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
                Rectangle b = e.hitboxBounds();
                if (level.player.isOnGround() && b.x >= me.x && b.x - right(me) < 18 && b.y < feet(me) && b.y + b.height > me.y) ahead = true;
            }
            if (ahead && !swinging) h.pressed.add(Input.Keys.K);
            swinging = ahead;
        }
    }

    /** Walks right, jumping once from each of {@code takeOffs} (the body's right edge, rising), and swings at what he meets. */
    private Hero walker(float... takeOffs) {
        Sword sword = new Sword();
        int[] next = {0};
        return (level, me) -> {
            walk(true);
            if (next[0] < takeOffs.length && right(me) >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            sword.answer(level, me);
        };
    }

    // -- forest-1-mob: the log, the pit (x 4032-4080), the stump (x 4144) --

    @Test void theMobRoomIsPassedFromEveryStart() { everyStart("forest-1-mob", SLOWEST_MOB_S, SLOWEST_MOB_S, 690, level -> walker(3691, 3991, 4111)); }

    /** The branch's column ends 16 px short of the pit and the stump stands 64 px past it: a take-off strip and a landing strip. */
    @Test void theMobRoomsPitLeavesATakeOffStripOfAtLeastSixtyPixels() {
        float lo = Float.NaN, hi = Float.NaN;
        Level level = h.room("forest-1", "forest-1-mob");
        for (float x = 3950; x <= 4060; x += 2) {
            float takeOff = x;
            if (run(level, 0, l -> walker(3691, takeOff, 4111)) > 0) { if (Float.isNaN(lo)) lo = x; hi = x; }
        }
        assertTrue(hi - lo >= 60, "the take-off strip of the pit: " + lo + " to " + hi);
    }

    // -- forest-1-deadfall: the vine, the pit (x 5328-5376), the stone, the mob --

    @Test void theDeadfallRoomIsPassedFromEveryStart() { everyStart("forest-1-deadfall", SLOWEST_DEADFALL_S, SLOWEST_DEADFALL_S, 660, level -> walker(5062, 5318)); }

    // -- forest-1-escalators: the lever, the step block, the pit (x 352-416) --

    /**
     * Pulls the lever and sees the wall move, hops onto the step block (x 304-352), jumps the pit from the block's end; carried by the running
     * escalator he jumps from its leading end once the wall is open, and goes back left if it is not.
     */
    private Hero escalatorHero(Level start) {
        Wall wall = (Wall) start.objects.stream().filter(Wall.class::isInstance).findFirst().orElseThrow();
        float shut = wall.getY();
        boolean[] pulled = {false};
        float[] from = {Float.MAX_VALUE};
        return (level, me) -> {
            Player p = level.player;
            boolean open = wall.getY() != shut, ground = p.isOnGround(), up = false;
            Escalator ride = p.currentEscalator() != null && !p.currentEscalator().isVertical ? p.currentEscalator() : null;
            if (!open && p.canInteract()) { if (!pulled[0]) h.held.add(Input.Keys.W); pulled[0] = !pulled[0]; return; }
            boolean back = !open && (me.x >= 289 || ride != null && right(me) > 262);
            boolean overTheBlock = open && !ground && from[0] < 295 && me.x >= 298 && me.x < 330;
            if (!overTheBlock) walk(!back);
            if (ground && !back) {
                up = right(me) >= 150 && right(me) < 160 && feet(me) > FLOOR - 4                      // onto the falling platforms
                    || open && right(me) >= 303 && right(me) <= 305 && feet(me) > FLOOR - 4           // onto the step block
                    || me.x > 290 && right(me) >= 338 && feet(me) > FLOOR - 24 && feet(me) < FLOOR - 4 // off it, over the pit
                    || open && ride != null && right(me) >= ride.getX() + 28;
            }
            if (up) { jump(); from[0] = me.x; }
        };
    }

    @Test void theEscalatorRoomIsPassedFromEveryStart() { everyStart("forest-1-escalators", SLOWEST_ESCALATORS_S, SLOWEST_ESCALATORS_S, STARTS, this::escalatorHero); }

    /** The card's retry cost of the escalator room: working the lever and walking on over the block's end without a jump is the pit. */
    @Test void walkingOnOverTheEscalatorRoomsPitIsItsDeath() {
        Level level = h.room("forest-1", "forest-1-escalators");
        Hero hero = escalatorHero(level);
        int f = 0;
        while (!level.player.isGotHit()) {
            assertTrue(++f < 60 * 20, "never fell");
            h.held.clear(); h.pressed.clear();
            Rectangle me = level.player.hitboxBounds();
            hero.act(level, me);
            if (me.x > 298 && (level.player.isOnGround() || feet(me) > FLOOR - 16)) { h.held.clear(); h.pressed.clear(); walk(true); }
            level.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "PITROOM escalators pit death %.2f s%n", f * STEP);
        assertEquals(ESCALATORS_PIT_DEATH_S, f * STEP, PIN_MARGIN, "the card's retry cost");
    }

    /** A hero who crossed the pit with the wall still down goes back for the lever: a jump to the left from the far bank ends on the near one, by the running escalator or straight. */
    @Test void theEscalatorPitIsJumpedBackToTheLever() {
        Level level = h.room("forest-1", "forest-1-escalators");
        for (float left = 418; left <= 430; left += 4) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            level.player.position.set(left - com.jlogicsoftware.kimeria.testsupport.HeroBody.LEFT, 256);
            boolean jumped = false, landed = false;
            for (int f = 0; f < 600 && !landed; f++) {
                h.held.clear(); h.pressed.clear();
                walk(false);
                Rectangle me = level.player.hitboxBounds();
                if (!jumped && level.player.isOnGround() && me.x <= left) { jump(); jumped = true; }
                level.update(STEP);
                assertFalse(level.player.isGotHit(), "into the pit from x " + left);
                landed = jumped && level.player.isOnGround() && feet(level.player.hitboxBounds()) > FLOOR - 24 && right(level.player.hitboxBounds()) <= 352;
            }
            assertTrue(landed, "back on the near bank from x " + left + ": " + level.player.position);
        }
    }

    // -- forest-1-spider: the spider, the snail, the stone with the rock behind it (x 7760-7792), the tuft --

    /** Baits the spider, strikes it in its recovery, jumps the gob, the rock before the stone's column, and the tuft. */
    private Hero spiderHero(Level start) {
        Spider s = Forest1SpiderTest.spider(start);
        Snail n = Forest1SpiderTest.snail(start);
        var tuft = ScriptedAnswers.tuft(start);
        int[] back = {-1};
        boolean[] committed = {false}, swung = {false};
        Sword sword = new Sword();
        return (level, me) -> {
            if (!s.isDefeated()) {
                boolean acts = s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE;
                if (s.state() == Spider.State.WINDUP && !committed[0]) { committed[0] = true; back[0] = 12; }
                if (back[0] > 0) { walk(false); back[0]--; return; }
                if (acts) return;
                walk(true);
                Rectangle b = s.hitboxBounds();
                if (committed[0] && s.state() == Spider.State.RECOVER && b.x >= me.x && b.x - right(me) < 8 && !swung[0]) { h.pressed.add(Input.Keys.K); swung[0] = true; }
                return;
            }
            walk(true);
            if (ScriptedAnswers.gobClose(level, n) || ScriptedAnswers.tuftAhead(level, tuft) || Forest1SpiderTest.rockAhead(level)) jump();
            sword.answer(level, me);
        };
    }

    @Test void theSpiderRoomIsPassedFromEveryStart() { everyStart("forest-1-spider", SLOWEST_SPIDER_S, SLOWEST_SPIDER_ASSIST_S, 690, this::spiderHero); }

}
