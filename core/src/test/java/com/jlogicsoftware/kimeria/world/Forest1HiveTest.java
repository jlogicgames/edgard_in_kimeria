package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The teaching room of the hanging hive, {@code forest-1-hive} (#365, D90, D72): room 7 of forest-1, after the guard room.
 * A hive over open floor (with a stone, and since D271, #973: a 48 px pit and an exploding stump after the entrance corner and a 32 px rock before the hive), a
 * 48 px pit, then a hive over the ladder up to the exit ledge: six required jumps with the ladder's top. Scripted heroes
 * with the ordinary controls measure the mastered route (D19), sweep every start offset (D26) and the optional knock-downs.
 * World Y grows downward.
 */
class Forest1HiveTest {
    private static final float STEP = 1f / 60f;
    private static final String HIVE_ROOM = "forest-1-hive";
    private static final float LEDGE_TOP = 192f;
    /**
     * D271 (#973): the room was lengthened from 640 to 1088 px. In its floor: a first 48 px pit (x 14160-14208),
     * an exploding stump 96 px past it (x 14304, 16 px wide, floor y 304), a 32 px rock before the floor hive (x 14416-14448) and, after the hive's band, a second rock (x 14576-14608) and a second 48 px pit (x 14704-14752)
     * before the ladder hive's trunk.
     */
    static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-hive"), PIT1_X = ROOM_X + 160, PIT1_W = 48, STUMP_X = ROOM_X + 304, ROCK_X = ROOM_X + 416, ROCK2_X = ROOM_X + 576, PIT_X = ROOM_X + 704, PIT_W = 48;
    /** #1105 (D303): two thorn tufts in one leap on the exit ledge (x 1104-1136), past the spider, on the 192 px the ledge grew by; jumped from about 30 px before them. */
    static final float TUFTS_X = ROOM_X + 1104, TUFTS_TAKE_OFF = 30;
    /** When set, the scripted hero of {@link #route} walks on at the tufts instead of leaping them (the answer left out). */
    private boolean walkIntoTheTufts;
    /** The body's right edge is at most this far short of the rock's or a pit's lip when the scripted hero takes off; the stump is jumped from a window (swept below). */
    static final float ROCK_TAKE_OFF = 2, PIT_TAKE_OFF = 2;
    private float stumpTakeOff = 24;
    private boolean atTheStump(Level level) {
        Rectangle me = level.player.hitboxBounds();
        return level.player.isOnGround() && me.x + me.width >= STUMP_X - stumpTakeOff && me.x < STUMP_X;
    }
    /** When set, the scripted hero of {@link #route} is watched for the jumps he makes (D271). */
    private RouteJumps watch;
    /** The climber's cue: start up the ladder right after a curtain, while the cycle is still this young. */
    private static final float CLIMB_CUE_SECONDS = 1.2f;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;

    @BeforeEach void setUp() throws Exception { h.setUp(); setLonger(false); }

    @AfterEach void restoreGlobals() throws Exception { setLonger(false); h.restoreGlobals(); }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    /** mob, deadfall, traps, lever, bramble, route, guard, then the hive room (#375, #363, #418, #364, #365). */
    private Level room() {
        Level level = h.room("forest-1", HIVE_ROOM);
        assertEquals("forest-1-hive", level.currentRoomName());
        return level;
    }

    private void frame(Level level) { level.update(STEP); pressed.clear(); }
    private void settle(Level level, int frames) { for (int i = 0; i < frames; i++) frame(level); }
    private boolean alive(Level level) { return !level.ground.touchesDeadline(level.player.hitboxBounds()) && !level.player.isGotHit(); }
    private Rectangle body(Level level) { return level.player.hitboxBounds(); }

    private static List<HangingHive> hives(Level level) {
        return level.objects.stream().filter(HangingHive.class::isInstance).map(HangingHive.class::cast)
            .sorted(Comparator.comparingDouble(HangingHive::getX)).toList();
    }

    private static boolean dangerous(HangingHive h) { return h.bandActive() || h.currentPhase() != HangingHive.Phase.CALM; }

    // -- the room --

    @Test void theRoomHoldsTwoHivesALadderAStoneAndNothingElseThatActs() {
        Level level = room();
        List<HangingHive> hives = hives(level);
        assertEquals(2, hives.size());
        HangingHive floor = hives.get(0), ladder = hives.get(1);
        assertEquals(304f, floor.floorY(), 0.01f);
        assertEquals(62f, floor.floorY() - floor.mouthY(), 0.01f, "the floor hive's band");
        assertEquals(304f, ladder.floorY(), 0.01f, "a ladder is not solid: the band runs down it to the floor");
        assertEquals(166f, ladder.floorY() - ladder.mouthY(), 0.01f, "the ladder hive hangs 16 px lower since #973 (y 112: at y 96 its body met the moon at some camera of the lengthened room)");
        Ladder l = level.objects.stream().filter(Ladder.class::isInstance).map(Ladder.class::cast).findFirst().orElseThrow();
        Rectangle band = ladder.columnInto(new Rectangle());
        assertTrue(band.x >= l.getX() && band.x + band.width <= l.getX() + l.getWidth(), "the band runs down the ladder");
        assertEquals(1, level.objects.stream().filter(Carryable.class::isInstance).count(), "one stone");
        Rectangle room = level.ground.bounds();
        float entrance = room.x + 32;
        assertTrue(floor.centerX() - entrance < 600, "the floor hive is in view from the entrance (it stood within 320 px before the room was lengthened, #973)");
        assertTrue(ladder.centerX() - floor.centerX() < 320, "the ladder hive is seen from the floor hive's waiting strip: both are in the same screen there (the lengthened room, #973)");
        ExplosiveTrap stump = level.objects.stream().filter(ExplosiveTrap.class::isInstance).map(ExplosiveTrap.class::cast).findFirst().orElseThrow();
        assertEquals(STUMP_X, stump.getX(), 0.01f);
    }

    // -- the route --

    /** The grounded hero's body edge is at most {@code takeOff} px short of an edge (the rock's left face or the pit's lip) and no more than 8 px past that. */
    private static boolean lipAhead(Level level, float edge, float takeOff) {
        Rectangle me = level.player.hitboxBounds();
        float gap = edge - (me.x + me.width);
        return level.player.isOnGround() && gap <= takeOff && gap > takeOff - 8;
    }

    /** The card's retry cost for the spider: a hero who walks on along the ledge without baiting it is bitten this long after the entrance. */
    static final float SPIDER_DEATH_S = 8.68f;
    private boolean blindOnLedge;
    private float diedAt;

    /**
     * Ordinary play: walk, wait outside each band while it is in the air or about to be, climb right after a curtain, then bait the
     * ledge spider's pounce, step back and strike it in its recovery. Seconds, or -1 on a death.
     */
    private float route(Level level, float delay) {
        held.clear();
        settle(level, Math.round(delay * 60));
        List<HangingHive> hives = hives(level);
        HangingHive floor = hives.get(0), ladder = hives.get(1);
        float floorBand = floor.centerX() - HangingHive.BAND_WIDTH / 2f, ladderBand = ladder.centerX() - HangingHive.BAND_WIDTH / 2f;
        int frames = 0, back = -1;
        boolean climbing = false, committed = false, swung = false;
        Spider spider = level.objects.stream().filter(Spider.class::isInstance).map(Spider.class::cast).findFirst().orElseThrow();
        while (!level.atRoomExit()) {
            held.clear();
            Rectangle b = body(level);
            float right = b.x + b.width;
            if (climbing && !level.player.onLadder() && b.y + b.height <= LEDGE_TOP + 1 && !spider.isDefeated()) {
                if (blindOnLedge) held.add(Input.Keys.D);
                else
                // On the ledge: bait the pounce, step back out of the locked bite, strike it in its recovery (D102).
                if (spider.state() == Spider.State.WINDUP && !committed) { committed = true; back = 12; }
                if (back > 0) { held.add(Input.Keys.A); back--; }
                else if (spider.state() == Spider.State.WINDUP || spider.state() == Spider.State.LEAP || spider.state() == Spider.State.BITE) { /* wait out the miss */ }
                else {
                    held.add(Input.Keys.D);
                    Rectangle e = spider.hitboxBounds();
                    if (committed && spider.state() == Spider.State.RECOVER && e.x >= b.x && e.x - right < 8 && !swung) { pressed.add(Input.Keys.K); swung = true; }
                }
            } else
            if (!climbing && right <= floorBand - 2f) {
                if (!(right >= floorBand - 12f && dangerous(floor))) held.add(Input.Keys.D);
                if (lipAhead(level, PIT1_X, PIT_TAKE_OFF) || atTheStump(level) || lipAhead(level, ROCK_X, ROCK_TAKE_OFF)) ScriptedAnswers.jump(held, pressed);
            } else if (!climbing && right < ladderBand - 6f) {
                held.add(Input.Keys.D);
                if (lipAhead(level, ROCK2_X, ROCK_TAKE_OFF) || lipAhead(level, PIT_X, PIT_TAKE_OFF)) ScriptedAnswers.jump(held, pressed);
            } else if (!climbing) {
                if (!dangerous(ladder) && ladder.cycleTime() <= CLIMB_CUE_SECONDS) { climbing = true; held.add(Input.Keys.D); }
            } else {
                held.add(Input.Keys.W);
                if (!level.player.onLadder()) held.add(Input.Keys.D);
                if (!walkIntoTheTufts && lipAhead(level, TUFTS_X, TUFTS_TAKE_OFF)) ScriptedAnswers.jump(held, pressed);
                if (level.player.position.y + 48 <= LEDGE_TOP + 1 && !level.player.onLadder()) held.remove(Input.Keys.W);
            }
            frame(level);
            if (watch != null) watch.observe(level.player);
            if (!alive(level)) { diedAt = (frames + 1) * STEP + delay; return -1; }
            assertTrue(++frames < 60 * 40, "stuck at " + level.player.position);
        }
        held.clear();
        return frames * STEP;
    }

    /** The mastered route from a fresh start: the room card's beat time (D105). */
    static final float MASTERED_S = 12.18f;

    @Sweep
    @Test void theMasteredRouteIsMeasuredAndEveryStartOffsetReachesTheExitWithAndWithoutTheAssist() throws Exception {
        float first = route(room(), 0f);
        assertTrue(first > 0, "the mastered route from the entrance");
        assertEquals(MASTERED_S, first, 0.1f, "the mastered route from a fresh start (D105's beat time), pinned within 0.1 s");
        float slowest = 0, fastest = Float.MAX_VALUE;
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (float delay = 0f; delay < 9f; delay += 0.1f) {
                float t = route(room(), delay);
                assertTrue(t > 0, "longer=" + longer + " delay " + delay + ": died");
                slowest = Math.max(slowest, t); fastest = Math.min(fastest, t);
            }
        }
        System.out.println("forest-1-hive route: from the entrance " + first + " s; over start offsets 0-9 s " + fastest + " to " + slowest + " s");
        assertTrue(slowest < 20f, "D19: the mastered route stays about 20 s at worst (" + slowest + ")");
    }

    /**
     * D271 (#973): the mastered route asks for seven required jumps (six before #1105): the first 48 px pit (x 14160-14208), the exploding stump 96 px past it (a floor trap), the rock before the
     * floor hive (a 32 px block on the floor), the second rock (x 14576-14608) and the second 48 px pit (x 14704-14752) after the hive's band, the ladder's top onto the ledge and the two tufts of #1105 on the ledge.
     */
    @Test void theMasteredRouteMakesTheRequiredJumps() {
        watch = new RouteJumps();
        Level level = room();
        float t = route(level, 0f);
        assertEquals(MASTERED_S, t, 0.1f, "the same route as the beat time");
        java.util.List<Rectangle> solids = new java.util.ArrayList<>(), floorTraps = new java.util.ArrayList<>();
        for (var b : level.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        floorTraps.add(new Rectangle(STUMP_X, 288, 16, 16));
        floorTraps.add(new Rectangle(TUFTS_X, 176, 32, 16));
        assertEquals(7, watch.required(solids, floorTraps), "jumps");
        watch = null;
    }

    /** The stump is not a knife edge: from 0 to the window's end px before it the jump clears it and never touches the trigger, with either warning (the pit's landing is 49 px short of it). */
    @Test void theStumpIsJumpedFromAWindowAndNeverTouched() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            float lo = Float.NaN, hi = Float.NaN;
            for (float t = 0; t <= 80; t += 1) {
                stumpTakeOff = t;
                Level level = room();
                held.clear();
                int frames = 0;
                while (alive(level) && body(level).x < STUMP_X + 48 && frames < 60 * 10) {
                    held.clear(); held.add(Input.Keys.D);
                    if (lipAhead(level, PIT1_X, PIT_TAKE_OFF) || atTheStump(level)) ScriptedAnswers.jump(held, pressed);
                    frame(level); frames++;
                }
                boolean clean = alive(level) && body(level).x >= STUMP_X + 48 && level.objects.stream().filter(ExplosiveTrap.class::isInstance)
                    .map(ExplosiveTrap.class::cast).allMatch(ExplosiveTrap::isIntact);
                if (clean) { if (Float.isNaN(lo)) lo = t; hi = t; }
            }
            held.clear();
            System.out.printf(java.util.Locale.ROOT, "forest-1-hive: the stump is jumped from %.0f to %.0f px before it (longer=%s)%n", lo, hi, longer);
            assertTrue(hi - lo >= 20, "a take-off window of at least 20 px for the stump: " + lo + " to " + hi);
        }
        stumpTakeOff = 24;
    }

    /** The spider's retry cost: the mastered climb, then walking on along the ledge without baiting it: bitten (measured, the card's worst case). */
    /** The card's retry cost at the tufts of #1105 (D303): a hero who walks on at them dies this long after the entrance, at once and at the latest start offset. */
    static final float TUFTS_DEATH_S = 11.22f, TUFTS_DEATH_LATEST_S = 16.23f;

    /** #1105 (D303): the tufts left out, a hero who plays the hives and the spider and walks on at them dies there at every start offset, with and without the longer-warnings assist. */
    @Test void aHeroWhoWalksOnAtTheTuftsIsHitThereAtEveryStartOffset() throws Exception {
        walkIntoTheTufts = true;
        float latest = 0, first = 0;
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (float delay = 0f; delay < 9f; delay += 0.1f) {
                Level level = room();
                assertEquals(-1f, route(level, delay), "longer=" + longer + " delay " + delay + ": walked through the tufts");
                Rectangle b = body(level);
                assertTrue(b.x + b.width >= TUFTS_X - 8 && b.x <= TUFTS_X + 40, "longer=" + longer + " delay " + delay + ": died at the tufts, not at " + b.x);
                if (!longer && delay == 0f) first = diedAt;
                latest = Math.max(latest, diedAt - delay);
            }
        }
        walkIntoTheTufts = false;
        System.out.printf(java.util.Locale.ROOT, "forest-1-hive tufts death: %.2f s at once, at most %.2f s from the moment he starts%n", first, latest);
        assertEquals(TUFTS_DEATH_S, first, 0.1f, "at once");
        assertEquals(TUFTS_DEATH_LATEST_S, latest, 0.1f, "at the latest start offset");
    }

    @Test void aHeroWhoWalksOnAlongTheLedgeWithoutBaitingTheSpiderIsBitten() {
        blindOnLedge = true;
        Level level = room();
        assertEquals(-1f, route(level, 0f), "bitten");
        Spider spider = level.objects.stream().filter(Spider.class::isInstance).map(Spider.class::cast).findFirst().orElseThrow();
        assertFalse(spider.isDefeated());
        System.out.println("forest-1-hive spider death: " + diedAt + " s after entering");
        assertEquals(SPIDER_DEATH_S, diedAt, 0.1f, "the card's retry cost at the spider");
    }

    @Test void aHeroWhoIgnoresTheHivesDiesSomewhereAndTheRetryCostsAtMostTheRoom() {
        int deaths = 0, atLadder = 0;
        float latest = 0, earliest = Float.MAX_VALUE;
        for (int k = 0; k < 45; k++) {
            float delay = k * 0.1f;
            Level level = room();
            held.clear();
            settle(level, Math.round(delay * 60));
            int frames = 0;
            while (alive(level) && !level.atRoomExit() && frames < 60 * 30) {
                held.clear(); held.add(Input.Keys.D); held.add(Input.Keys.W);
                if (lipAhead(level, PIT1_X, PIT_TAKE_OFF) || atTheStump(level) || lipAhead(level, ROCK_X, ROCK_TAKE_OFF) || lipAhead(level, ROCK2_X, ROCK_TAKE_OFF) || lipAhead(level, PIT_X, PIT_TAKE_OFF)) ScriptedAnswers.jump(held, pressed);
                frame(level); frames++;
            }
            if (!alive(level)) {
                deaths++;
                float at = delay + frames * STEP;   // replayed from the room's entrance
                latest = Math.max(latest, at); earliest = Math.min(earliest, at);
                if (body(level).x + body(level).width > hives(level).get(1).centerX() - HangingHive.BAND_WIDTH) atLadder++;
            }
        }
        held.clear();
        System.out.println("forest-1-hive careless: " + deaths + " deaths in 45 start offsets, " + atLadder + " under the ladder hive, "
            + earliest + " to " + latest + " s after entering");
        assertTrue(deaths > 0, "the hives are lethal");
        assertTrue(latest < 20f, "a death replays at most the room");
    }

    // -- the optional answers --

    @Test void theStoneByTheEntranceKnocksTheFloorHiveDownWithAJumpThrowAndThePassIsFreeAfterwards() {
        int hits = 0;
        float near = Float.MAX_VALUE, far = 0;
        for (float from = ROOM_X + 410; from <= ROOM_X + 520; from += 4) {
            Level level = room();
            HangingHive floor = hives(level).get(0);
            Carryable stone = level.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
            level.player.position.set(stone.getX() - HeroBody.LEFT, 256);
            level.player.velocity().setZero();
            level.player.facingRight = true;
            settle(level, 10);
            held.clear(); frame(level); held.add(Input.Keys.W); frame(level); // Up alone interacts (D126)
            held.clear(); frame(level);
            assertSame(stone, level.player.carriedObject(), "picked up the stone");
            // the rock (x 14416-14448) now stands between the stone and the hive: the thrower is set down at each throw point, carrying it
            level.player.position.set(from - HeroBody.RIGHT, 256);
            level.player.velocity().setZero();
            held.clear(); settle(level, 20);
            assertSame(stone, level.player.carriedObject(), "still carrying the stone at " + from);
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); frame(level); held.clear(); settle(level, 10);
            held.add(Input.Keys.L); pressed.add(Input.Keys.L); frame(level); held.clear();
            settle(level, 60);
            if (!floor.isKnocked() || !alive(level)) continue;
            hits++; near = Math.min(near, from); far = Math.max(far, from);
            settle(level, 120);
            for (int i = 0; i < 60 * 8; i++) { frame(level); assertFalse(floor.bandActive(), "no stinger after the knock-down"); }
        }
        System.out.println("forest-1-hive stone: " + hits + " of 28 jump-throws knock the floor hive down (body right edge " + near + " to " + far + ")");
        assertTrue(hits >= 3, "the stone answer works in the real room (" + hits + ")");
    }

    @Test void aFireballAtTheTopOfAJumpKnocksTheFloorHiveDownForOneCharge() {
        int hits = 0;
        for (int lead = 6; lead <= 30; lead += 2) {
            Level level = room();
            HangingHive floor = hives(level).get(0);
            level.player.position.set(ROOM_X + 480 - HeroBody.RIGHT, 256);   // on the floor past the rock (x 14416-14448), 40 px short of the hive (#973)
            level.player.velocity().setZero();
            level.player.facingRight = true;
            settle(level, 20);
            int ammo = level.rangedStock.count();
            if (ammo == 0) level.rangedStock.refill();
            ammo = level.rangedStock.count();
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); frame(level); held.clear(); settle(level, lead);
            held.add(Input.Keys.L); pressed.add(Input.Keys.L); frame(level); held.clear();
            assertEquals(ammo - 1, level.rangedStock.count(), "one charge is paid");
            settle(level, 60);
            if (floor.isKnocked()) {
                hits++;
                assertTrue(level.objects.stream().noneMatch(Fireball.class::isInstance), "the fireball is spent");
            }
        }
        System.out.println("forest-1-hive fireball: " + hits + " of 13 jump-fires knock the floor hive down");
        assertTrue(hits >= 1, "a jump-fire reaches the floor hive");
    }
}
