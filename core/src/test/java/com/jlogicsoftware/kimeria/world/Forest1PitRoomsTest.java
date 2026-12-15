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
import com.jlogicsoftware.kimeria.testsupport.EscalatorStretch;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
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
    private static final float DEADFALL_ROOM_X = RoomEdge.x("forest-1", "forest-1-deadfall");
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    /** Frames of waiting at the entrance that are tried: longer than one cycle of the escalator (7.7 s) and of the mobs' rhythms. */
    private static final int STARTS = 720;
    private static final int RUN_FRAMES = 60 * 30;
    /** The slowest start of each room, pinned within 0.1 s. */
    private static final float SLOWEST_MOB_S = 8.98f, SLOWEST_DEADFALL_S = 8.65f, SLOWEST_ESCALATORS_S = 10.53f, SLOWEST_SPIDER_S = 14.25f, SLOWEST_SPIDER_ASSIST_S = 14.92f;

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

    /**
     * The deadfall's hero (#973): jumps the vine, the first pit and the stump, swings at the mob, and crosses the 256 px second pit by its two stacked
     * shelves: the floor to the first shelf (body centre x 9900 on), the first to the second (x 9996 on) and from the second out to the far floor (x 10070 on).
     */
    private Hero deadfallWalker() {
        Sword sword = new Sword();
        float[] takeOffs = {DEADFALL_ROOM_X + 102, DEADFALL_ROOM_X + 358, DEADFALL_ROOM_X + 488};
        int[] next = {0};
        return (level, me) -> {
            boolean ground = level.player.isOnGround(), jump = false;
            float c = me.x + me.width / 2f, f = feet(me);
            if (next[0] < takeOffs.length) { if (right(me) >= takeOffs[next[0]] && ground) { jump = true; next[0]++; } }
            else if (ground) {
                if (f > FLOOR - 1) jump = c >= DEADFALL_ROOM_X + 588 && c < DEADFALL_ROOM_X + 880;
                else if (Math.abs(f - 240) < 1) jump = c >= DEADFALL_ROOM_X + 684;
                else if (Math.abs(f - 176) < 1) jump = c >= DEADFALL_ROOM_X + 758;
            }
            walk(true);
            if (jump) jump();
            sword.answer(level, me);
        };
    }

    // -- forest-1-mob (#973: room x 0 at Forest1MobTest.ROOM_X): the log, pit one (512-560), pit two (736-800), the ledge (864-912), the stump (1008) --

    @Sweep
    @Test void theMobRoomIsPassedFromEveryStart() { everyStart("forest-1-mob", SLOWEST_MOB_S, SLOWEST_MOB_S, 690, level -> walker(Forest1MobTest.ROOM_X + 171, Forest1MobTest.ROOM_X + 471, Forest1MobTest.ROOM_X + 715, Forest1MobTest.ROOM_X + 834, Forest1MobTest.ROOM_X + 975)); }

    /** Pit one has a take-off strip (the mob's floor) and a landing strip of flat floor before pit two: both are at least 60 px. */
    @Test void theMobRoomsPitLeavesATakeOffStripOfAtLeastSixtyPixels() {
        float lo = Float.NaN, hi = Float.NaN;
        Level level = h.room("forest-1", "forest-1-mob");
        for (float x = Forest1MobTest.ROOM_X + 430; x <= Forest1MobTest.ROOM_X + 540; x += 2) {
            float takeOff = x;
            if (run(level, 0, l -> walker(Forest1MobTest.ROOM_X + 171, takeOff, Forest1MobTest.ROOM_X + 715, Forest1MobTest.ROOM_X + 834, Forest1MobTest.ROOM_X + 975)) > 0) { if (Float.isNaN(lo)) lo = x; hi = x; }
        }
        assertTrue(hi - lo >= 60, "the take-off strip of the pit: " + lo + " to " + hi);
    }

    // -- forest-1-deadfall (x 9312-10416): the vine, the pit (x 9680-9728), the stump (9824), the shelves over the 256 px pit (9936-10192), the stone, the mob --

    @Sweep
    @Test void theDeadfallRoomIsPassedFromEveryStart() { everyStart("forest-1-deadfall", SLOWEST_DEADFALL_S, SLOWEST_DEADFALL_S, 660, level -> deadfallWalker()); }

    // -- forest-1-escalators (#973: room x 0 at EscalatorStretch.ROOM_X): the lever, the step block, then the three ledges, the RedMob and the stump --

    /**
     * Pulls the lever and sees the wall move, hops onto the falling platforms and the step block (x 304-352); carried by the running escalator he jumps from its
     * leading end once the wall is open, and goes back left if it is not. Past the wall he takes {@link EscalatorStretch#JUMPS} (ledge 1, ledge 2, the stump's
     * hop, ledge 3 from the floor) and swings at the RedMob. #973 took out the pit (x 352-416) of #946: the RedMob and the ledges stop a blind runner now.
     */
    private Hero escalatorHero(Level start) {
        Wall wall = (Wall) start.objects.stream().filter(Wall.class::isInstance).findFirst().orElseThrow();
        float shut = wall.getY(), x0 = EscalatorStretch.ROOM_X;
        boolean[] pulled = {false};
        int[] next = {2};
        Sword sword = new Sword();
        return (level, me) -> {
            Player p = level.player;
            boolean open = wall.getY() != shut, ground = p.isOnGround(), up = false;
            Escalator ride = p.currentEscalator() != null && !p.currentEscalator().isVertical ? p.currentEscalator() : null;
            float rx = right(me) - x0;
            if (!open && p.canInteract()) { if (!pulled[0]) h.held.add(Input.Keys.W); pulled[0] = !pulled[0]; return; }
            boolean back = !open && (rx >= 289 || ride != null && rx > 262);
            walk(!back);
            if (ground && !back) {
                boolean ledge = open && rx > 490 && next[0] < EscalatorStretch.JUMPS.length && p.position.x >= EscalatorStretch.JUMPS[next[0]]
                    && (next[0] < EscalatorStretch.JUMPS.length - 1 || feet(me) > FLOOR - 1);  // the ledges and the stump's hop; the last from the floor of the gap
                if (ledge) next[0]++;
                up = ledge
                    || rx >= 150 && rx < 160 && feet(me) > FLOOR - 4                      // onto the falling platforms
                    || open && rx >= 303 && rx <= 305 && feet(me) > FLOOR - 4             // onto the step block
                    || open && ride != null && right(me) >= ride.getX() + 28;             // off the escalator
            }
            if (up) jump();
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theEscalatorRoomIsPassedFromEveryStart() { everyStart("forest-1-escalators", SLOWEST_ESCALATORS_S, SLOWEST_ESCALATORS_S, STARTS, this::escalatorHero); }

    // -- forest-1-spider: the spider, the snail, the stone with the rock behind it (x 16000-16032), the tuft, then (#973) the third pit, a second rock and a second tuft --

    /** Baits the spider, strikes it in its recovery, jumps the two pits (the second with the gob), the rock before the stone's column, the tuft, the third pit, the second rock and the second tuft. */
    private Hero spiderHero(Level start) {
        Spider s = Forest1SpiderTest.spider(start);
        Snail n = Forest1SpiderTest.snail(start);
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
            if (!Forest1SpiderTest.waitsAtPitTwo(level, n)) walk(true);
            if (Forest1SpiderTest.pitOneAhead(level) || Forest1SpiderTest.pitThreeAhead(level) || ScriptedAnswers.gobClose(level, n) || Forest1SpiderTest.tuftAhead(level) || Forest1SpiderTest.rockAhead(level)) jump();
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theSpiderRoomIsPassedFromEveryStart() { everyStart("forest-1-spider", SLOWEST_SPIDER_S, SLOWEST_SPIDER_ASSIST_S, 690, this::spiderHero); }

}
