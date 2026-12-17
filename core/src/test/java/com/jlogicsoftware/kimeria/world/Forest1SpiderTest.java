package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Nested;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * forest-1-spider (#484, D72, D102; reworked under D105 with the snail, #500, D106): the first room of the spider and of the snail.
 * 1504 px (since #973; sixth in the level's list), flat floor top y 304 (Y grows downward). Beats in route order: the floor spider
 * (a D102 box, x 15424, offNeg and offPos 3 tiles), the snail (x 15840, range 15824-15840) behind a one-way step (x 15680-15712, top
 * y 240) that is its pocket, a falling stone (column x 15984), a thorn tuft (x 16112) and, in the stretch added under #973, a second
 * tuft (x 16496); the exit at x 16576. Scripted hero at 60
 * frames per second: these are author (mastered) measurements, not playtests.
 */
class Forest1SpiderTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    static final String ROOM = "forest-1-spider";
    private static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-spider"), ROOM_END = ROOM_X + 1504, START_X = ROOM_X + 32, SPIDER_X = ROOM_X + 304, EXIT_X = ROOM_X + 1456, VIEW_W = 640;
    private static final float SNAIL_X = ROOM_X + 720, SNAIL_LEFT = ROOM_X + 704, SNAIL_RIGHT = ROOM_X + 720, STEP_X = ROOM_X + 560, STEP_TOP = 288, STONE_X = ROOM_X + 864, TUFT_X = ROOM_X + 992, ROCK_X = ROOM_X + 880, ROCK_TAKE_OFF = 30;
    /** #973 (D271): the stretch added to the room, 384 px: a third pit (48 px), a second rock and a second tuft. */
    static final float PIT_THREE_X = ROOM_X + 1136, PIT_THREE_W = 48, ROCK_TWO_X = ROOM_X + 1264, TUFT_TWO_X = ROOM_X + 1376;
    private static final float RANGE_LEFT = ROOM_X + 256, RANGE_RIGHT = ROOM_X + 352;
    /** Gap from the hero's body to the spider's at which the scripted hero swings once (the blade reaches it from closer than 22 px). */
    private static final float SWORD_GAP = 8;
    private static final int RUSH_SWING_GAP = 30;
    /**
     * Pinned (scripted, 60 fps): the bait-and-punish route, a fireball at the spider from afar, rushing it with the sword (each then
     * answering the snail, the stone and the tuft on foot), and the deaths: the spider's bite, the gob, the stone, the tuft.
     * Re-measured under #973 with the two pits (D271): the bait route 9.13 to 9.28 s (the hero over the first pit is above the snail's
     * sight band, so it notices him a little later, and he stands 8 frames at the second lip for the gob), the two rushes and the fireball,
     * which reach the second pit before the snail has spat, now stand there for it and end together: fireball 7.83 to 8.92 s, rush 8.33 to
     * 8.92 s, assisted rush 8.48 to 9.33 s; the gob death 5.95 to 6.02 s, the stone death 8.58 to 8.73 s, the tuft death 8.55 to 8.70 s.
     * Re-measured again under #973 with the 384 px stretch (a third pit, a second rock and a second tuft; the author decided on 2026-12-12 that a room may
     * grow 2 to 4 s when the added stretch is real work): bait route 9.28 to 12.27 s (+2.99 s, the walk and three more jumps), fireball and rush
     * 8.92 to 11.90 s, assisted rush 9.33 to 12.32 s; the deaths before the stretch are as before (the tuft death 8.70 to 8.68 s, the same tuft, a frame of rounding at the
     * far end of the map), and a hero who answers everything but the second tuft dies at {@link #TUFT_TWO_DEATH_S} s.
     */
    static final float BAIT_S = 12.27f, FIREBALL_S = 11.90f, RUSH_S = 11.90f, ASSIST_RUSH_S = 12.32f, DEATH_S = 1.80f, GOB_DEATH_S = 6.02f, STONE_DEATH_S = 8.73f, TUFT_DEATH_S = 8.68f, TUFT_TWO_DEATH_S = 11.77f;
    private static final float TOLERANCE = 6 * STEP;
    /**
     * Frames the rushing hero stands after his strike before he walks on (D169): the swing is over 0.2 s sooner than before, and a
     * hero who walks on at once meets the snail winding up and walks into it. Measured 2026-11-30: 0 to 24 frames are hit, every
     * wait from 26 frames (0.43 s) to 72 reaches the exit. Since D170 only the assisted close press stands so: pressed from
     * {@value #RUSH_SWING_GAP} px without the assist he walks on at once (every wait of 0 to 80 frames lives, measured).
     */
    private static final int RUSH_BEAT_FRAMES = 26;
    private static final boolean DEBUG = false;
    /**
     * D271 (#973): two pits in the floor between the spider and the snail, x 15584-15632 (48 px, on the heels of the spider's pounce: its
     * fangs reach x 15543) and x 15760-15824 (64 px, ending at the snail's range). The scripted hero jumps the first from
     * {@value #PIT_ONE_TAKE_OFF} px short of its lip (the body's right edge). He stands at the second, his body's right edge
     * {@value #PIT_TWO_STAND} px past its lip (the left edge of the body still 10 px on the floor), until the snail's gob is close, and jumps
     * it then: the take-off of the gob jump of before (a close gob at 15749), so one arc clears the pit, the gob and the snail. Measured: a
     * take-off from the body's right edge 15763 or sooner lands on the snail's back, a stomp that kills it (a hero who jumps the pit before the
     * snail has spat); the standing wait is time the route spends only where the snail is slower than the walk (the rush routes).
     */
    static final float PIT_ONE_X = ROOM_X + 464, PIT_ONE_W = 48, PIT_TWO_X = ROOM_X + 640, PIT_TWO_W = 64, PIT_ONE_TAKE_OFF = 4, PIT_TWO_STAND = -4;

    /** When set, the scripted hero of {@link #baitAndStrike} and {@link #onToTheExit} is watched for the jumps he makes (D271). */
    private static RouteJumps watch;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); watch = null; }

    private Level room() { return h.room("forest-1", ROOM); }
    static Spider spider(Level l) {
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof Spider s) return s;
        return null;
    }
    static Snail snail(Level l) { return ScriptedAnswers.snail(l, ROOM_X, ROOM_END_X); }
    private static final float ROOM_END_X = ROOM_X + 1504;
    static FallingStone stone(Level l) {
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof FallingStone s) return s;
        return null;
    }
    private void frame(Level l) { l.update(STEP); pressed.clear(); }
    private static boolean inSwordReach(Level l, Spider s) {
        Rectangle e = s.hitboxBounds(), me = l.player.hitboxBounds();
        return e.x >= me.x && e.x - (me.x + me.width) < SWORD_GAP;
    }

    @Test void theRoomHoldsTheSpiderTheSnailAStoneATuftTheStepAndTheExit() {
        Level l = room();
        assertEquals("forest-1-spider", l.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), l.ground.bounds());
        assertEquals(START_X, l.player.position.x, 0.01f);
        assertEquals(2, l.objects.stream().filter(o -> o instanceof Enemy<?>).count(), "two monsters, the spider and the snail");
        Spider s = spider(l);
        assertNotNull(s);
        assertEquals(SPIDER_X, s.position.x, 0.01f);
        assertEquals(RANGE_LEFT, s.rangeNeg(), 0.01f);
        assertEquals(RANGE_RIGHT, s.rangePos(), 0.01f);
        assertEquals(1, s.route().legs(), "a floor-only spider (D102): no wall, no thread");
        assertFalse(s.route().hasThread(0) || s.route().hasThread(1));
        Snail n = snail(l);
        assertNotNull(n);
        assertEquals(SNAIL_X, n.position.x, 0.01f);
        assertEquals(SNAIL_LEFT, n.rangeNeg(), 0.01f);
        assertEquals(SNAIL_RIGHT, n.rangePos(), 0.01f);
        assertEquals(STONE_X, stone(l).getX(), 0.01f);
        assertEquals(TUFT_X, ScriptedAnswers.tuft(l).getX(), 0.01f);
        assertEquals(List.of(TUFT_X, TUFT_TWO_X), tufts(l).stream().map(t -> t.getX()).toList(), "two tufts, the second in the stretch of #973");
        assertTrue(l.ground.ladders.isEmpty() && l.ground.escalators.isEmpty() && l.ground.fallingPlatforms.isEmpty() && l.triggers.isEmpty(), "nothing else");
        assertEquals("", l.player.zoneHint(), "no hint for a monster (D100)");
        l.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals("forest-1-bramble", l.currentRoomName(), "the bramble room follows");
    }

    /** The spider is in view, skittering, from the entrance, and it has not heard the hero there; the snail is off screen (D72). */
    @Test void theSpiderIsSeenFromTheEntranceBeforeItHearsTheHeroAndTheSnailIsNot() {
        Level l = room();
        Vector2 cam = l.player.roomCameraTarget();
        assertTrue(cam.x <= RANGE_LEFT && RANGE_RIGHT + Spider.FRAME_WIDTH <= cam.x + VIEW_W, "its whole range is on screen from the entrance");
        assertTrue(cam.x + VIEW_W <= SNAIL_LEFT, "the snail is out of view: one unknown at a time");
        float x0 = spider(l).position.x;
        boolean moved = false;
        for (int f = 0; f < 120; f++) {
            frame(l);
            assertEquals(Spider.State.CRAWL, spider(l).state(), "a hero at the entrance is not heard");
            moved |= spider(l).position.x != x0;
        }
        assertTrue(moved, "it skitters");
    }

    /** While the hero meets the spider (anywhere left of its range's right end) the snail stays out of the camera's view. */
    @Test void theSnailIsOutOfViewWhileTheSpiderIsMet() {
        Level l = room();
        for (float x = START_X; x <= RANGE_RIGHT; x += 8) {
            l.player.position.x = x;
            assertTrue(l.player.roomCameraTarget().x + VIEW_W <= SNAIL_LEFT, "the snail is in view with the hero at x " + x);
        }
    }

    /**
     * On to the exit past the snail, the stone and the tuft, answering each on foot (the spider is dead or never met): the mastered
     * route jumps the snail's gob and walks on past the snail in its reload, without a swing; it is left alive behind him, and its next gob falls short of him. Pinned: the snail spat at him, never hit him, and is alive at the exit.
     */
    static int onToTheExit(Level l, Set<Integer> held, Set<Integer> pressed, int f) {
        Snail n = snail(l);
        boolean spat = false;
        while (!l.atRoomExit()) {
            assertTrue(++f < 60 * 40, "the route never reached the exit at " + l.player.position);
            held.clear(); pressed.clear();
            walkOn(l, n, true, held, pressed);
            l.update(STEP);
            if (watch != null) watch.observe(l.player);
            spat |= n.gobActive();
            assertFalse(l.player.isGotHit(), "the mastered route is never hit (snail " + n.state() + ") at " + l.player.position);
            if (DEBUG && f % 6 == 0) System.out.printf(java.util.Locale.ROOT, "f %d hero %.0f,%.0f snail %s x %.0f gob %b %.0f%n", f, l.player.hitboxBounds().x, l.player.hitboxBounds().y, n.state(), n.position.x, n.gobActive(), n.gobX());
        }
        assertTrue(spat, "the snail saw him and spat");
        assertFalse(n.isDefeated(), "the snail is left alive behind him: he jumped its gob and walked on in its reload");
        return f;
    }

    /** Walk in until it commits, step back out of the locked bite, walk into its recovery and strike; then on to the exit. */
    static int baitAndStrike(Level l, Set<Integer> held, Set<Integer> pressed) {
        Spider s = spider(l);
        int f = 0, back = -1;
        boolean wasCommitted = false, swung = false;
        while (!s.isDefeated()) {
            assertTrue(++f < 60 * 30, "the spider was never struck: " + s.state());
            held.clear(); pressed.clear();
            if (s.state() == Spider.State.WINDUP && !wasCommitted) { wasCommitted = true; back = 12; }
            if (back > 0) { held.add(Input.Keys.A); back--; }
            else if (s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE) { /* wait out the miss */ }
            else {
                held.add(Input.Keys.D);
                if (wasCommitted && s.state() == Spider.State.RECOVER && inSwordReach(l, s) && !swung) { pressed.add(Input.Keys.K); swung = true; }
            }
            l.update(STEP);
            if (watch != null) watch.observe(l.player);
            assertFalse(l.player.isGotHit(), "the mastered route is never bitten (" + s.state() + ")");
        }
        return onToTheExit(l, held, pressed, f);
    }

    @Test void baitThePounceStepBackAndStrikeItWhileItRecoversThenJumpTheGobWalkOnAndJumpTheTuft() {
        Level l = room();
        int f = baitAndStrike(l, held, pressed);
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider bait route: %.2f s%n", f * STEP);
        assertTrue(spider(l).isRemains(), "a quiet kill leaves its body (D101)");
        assertTrue(stone(l).isSpent(), "the stone fell behind the hero");
        assertEquals(BAIT_S, f * STEP, TOLERANCE, "mastered route, bait and strike (D105's beat time)");
        Level again = room();
        assertEquals(f, baitAndStrike(again, held, pressed), "a retry plays the same (D7)");
    }

    /**
     * D271 (#973): the mastered route asks for four jumps: pit one on the heels of the pounce, pit two with the gob (one arc over the pit, the
     * gob and the snail), the rock before the stone's column (a 32 px block on the floor) and the tuft (a floor trap; he lands just past the exit). The room has no
     * ledge to climb: the step (x 15680-15712) is a perch the route walks under.
     */
    @Test void theMasteredRouteMakesFourRequiredJumps() {
        watch = new RouteJumps();
        Level l = room();
        int f = baitAndStrike(l, held, pressed);
        assertEquals(BAIT_S, f * STEP, TOLERANCE, "the same route as the beat time");
        // the tuft's jump is still in the air at the exit (x 16576): let it land, so that the watch sees it
        for (int i = 0; i < 60 && !l.player.isOnGround(); i++) { held.clear(); pressed.clear(); held.add(Input.Keys.D); l.update(STEP); watch.observe(l.player); }
        assertTrue(l.player.isOnGround(), "he lands past the tuft");
        List<Rectangle> solids = new ArrayList<>(), floorTraps = new ArrayList<>();
        for (var b : l.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        for (ThornTrap tuft : tufts(l)) floorTraps.add(new Rectangle(tuft.getX(), tuft.getY(), 16, 16));
        assertEquals(7, watch.required(solids, floorTraps), "jumps");
        assertFalse(snail(l).isDefeated(), "no jump of his was a stomp");
    }

    @Test void aFireballFromAfarKillsTheSpiderBeforeItHears() {
        Level l = room();
        Spider s = spider(l);
        int f = 0;
        boolean shot = false;
        while (!s.isDefeated()) {
            assertTrue(++f < 60 * 30);
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            if (!shot && l.player.hitboxBounds().x >= ROOM_X + 120) { pressed.add(Input.Keys.L); shot = true; }
            l.update(STEP);
            assertFalse(l.player.isGotHit());
        }
        f = onToTheExit(l, held, pressed, f);
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider fireball route: %.2f s%n", f * STEP);
        assertEquals(1, 3 - l.rangedStock.count(), "one charge spent");
        assertEquals(FIREBALL_S, f * STEP, TOLERANCE);
    }

    /**
     * Its range ends where the hero comes in, so a pounce at a hero walking on lands on him: walking past is no answer here. Rushing
     * in with the sword during the wind-up is, and since D170 (accepted by the author on 2026-11-30) he must press with it still
     * {@value #RUSH_SWING_GAP} px away (26 to 45 px win, measured under #732: the spider commits 43 to 46 px away): the blade is out 0.2 s after the press and the wind-up lasts 0.25 s.
     */
    @Test void rushingInWithTheSwordDuringTheWindUpWinsWhenPressedFromFarEnough() {
        Level l = room();
        int f = rush(l, RUSH_SWING_GAP);
        assertTrue(f > 0, "the spider was struck and he was never bitten");
        f = onToTheExit(l, held, pressed, f);
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider rush route: %.2f s%n", f * STEP);
        assertEquals(RUSH_S, f * STEP, TOLERANCE);
    }

    /** The press of before D170, from under {@value #SWORD_GAP} px, is now a bite; with the assist it still wins, after the same stand. */
    @Test void aRushPressedFromUpCloseIsABiteWithoutTheAssist() throws Exception {
        assertTrue(rush(room(), SWORD_GAP) < 0, "pressed up close, the fangs arrive before the blade is out");
        var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), true);
        Level l = room();
        int f = rush(l, SWORD_GAP);
        assertTrue(f > 0, "with the assist the close press still wins");
        for (int i = 0; i < RUSH_BEAT_FRAMES; i++) { held.clear(); pressed.clear(); l.update(STEP); f++; }
        f = onToTheExit(l, held, pressed, f);
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider assisted rush route: %.2f s%n", f * STEP);
        assertEquals(ASSIST_RUSH_S, f * STEP, TOLERANCE);
        field.setBoolean(h.game().trapWarnings(), false);
    }

    /** Walks in and presses the sword once the committed spider is closer than {@code gap}: the frames to its death, or -1 for a bite. */
    private int rush(Level l, float gap) {
        Spider s = spider(l);
        int f = 0;
        boolean swung = false;
        while (!s.isDefeated()) {
            assertTrue(++f < 60 * 30, "never struck: " + s.state());
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            if (!swung && s.isCommitted() && withinGap(l, s, gap)) { pressed.add(Input.Keys.K); swung = true; }
            l.update(STEP);
            if (l.player.isGotHit()) return -1;
        }
        assertTrue(swung, "struck during its wind-up");
        return f;
    }

    private static boolean withinGap(Level l, Spider s, float gap) {
        Rectangle e = s.hitboxBounds(), me = l.player.hitboxBounds();
        return e.x >= me.x && e.x - (me.x + me.width) < gap;
    }

    /** The spider's retry cost: a hero who walks in and stops when it commits is bitten; the room resets it calm at its spawn. */
    @Test void stoppingInItsReachIsTheSpidersDeath() {
        Level l = room();
        Spider s = spider(l);
        int f = 0;
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 10, "never bitten");
            held.clear(); pressed.clear();
            if (s.state() != Spider.State.WINDUP && s.state() != Spider.State.LEAP && s.state() != Spider.State.BITE && !s.isCommitted()) held.add(Input.Keys.D);
            l.update(STEP);
        }
        assertEquals(DEATH_S, f * STEP, TOLERANCE, "retry cost");
        l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        Spider again = spider(l);
        assertEquals(Spider.State.CRAWL, again.state(), "calm after a death (D3)");
        assertEquals(SPIDER_X, again.position.x, 0.01f);
        assertEquals(SNAIL_X, snail(l).position.x, 0.01f, "the snail too");
    }

    /** Past the spider, a hero who walks on along the floor and never jumps or swings is hit by the gob. */
    @Test void walkingIntoTheGobIsTheSnailsDeath() {
        Level l = room();
        baitOnly(l);
        int f = framesSoFar;
        Snail n = snail(l);
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 20, "never hit");
            held.clear(); pressed.clear(); held.add(Input.Keys.D);
            if (pitOneAhead(l)) ScriptedAnswers.jump(held, pressed);
            l.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider gob death: %.2f s at x %.0f, snail %s%n", f * STEP, l.player.hitboxBounds().x, n.state());
        assertTrue(l.player.hitboxBounds().x < SNAIL_LEFT, "hit in front of the snail, short of the stone: " + l.player.position);
        assertEquals(GOB_DEATH_S, f * STEP, TOLERANCE, "retry cost of the snail");
        l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals(Snail.State.CRAWL, snail(l).state(), "calm after a death, no gob in the air (D106)");
        assertFalse(snail(l).gobActive());
    }

    /** A hero who stops in the stone's column when its shadow grows is struck: the room's most expensive death. */
    @Test void stoppingUnderTheStoneIsItsDeath() {
        Level l = room();
        baitOnly(l);
        int f = framesSoFar;
        Snail n = snail(l);
        FallingStone stone = stone(l);
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 20, "never struck");
            held.clear(); pressed.clear();
            if (stone.state() == com.jlogicsoftware.kimeria.entity.objects.FallingTrap.State.ARMED
                || l.player.hitboxBounds().x + 6 < STONE_X) walkOn(l, n, false, held, pressed);
            l.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider stone death: %.2f s%n", f * STEP);
        assertEquals(STONE_DEATH_S, f * STEP, TOLERANCE, "retry cost of the stone");
    }

    /** Everything answered but the tuft, which the hero walks into once it has bristled. */
    @Test void walkingIntoTheTuftIsItsDeath() {
        Level l = room();
        baitOnly(l);
        int f = framesSoFar;
        Snail n = snail(l);
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 20, "never hit");
            held.clear(); pressed.clear();
            walkOn(l, n, false, held, pressed);
            l.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider tuft death: %.2f s at x %.0f%n", f * STEP, l.player.position.x);
        assertTrue(l.player.hitboxBounds().x > STONE_X, "past the stone, at the tuft");
        assertEquals(TUFT_DEATH_S, f * STEP, TOLERANCE, "retry cost of the tuft");
    }

    /** Everything answered, the first tuft too, but the second tuft (#973), which the hero walks into once it has bristled: the room's dearest death. */
    @Test void walkingIntoTheSecondTuftIsItsDeath() {
        Level l = room();
        baitOnly(l);
        int f = framesSoFar;
        Snail n = snail(l);
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 20, "never hit");
            held.clear(); pressed.clear();
            walkOn(l, n, true, held, pressed);
            if (l.player.hitboxBounds().x + l.player.hitboxBounds().width > TUFT_TWO_X - ScriptedAnswers.TUFT_TAKE_OFF - 2) { held.remove(Input.Keys.J); pressed.remove(Input.Keys.J); }
            l.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "forest-1-spider second tuft death: %.2f s at x %.0f%n", f * STEP, l.player.position.x);
        assertTrue(l.player.hitboxBounds().x > TUFT_X, "past the first tuft, at the second");
        assertEquals(TUFT_TWO_DEATH_S, f * STEP, TOLERANCE, "retry cost of the second tuft");
    }

    private int framesSoFar;

    /** The grounded hero is at the rock past the stone (#946, x 16000-16032, 32 px high): he jumps it before the stone's column, without stopping. */
    static boolean rockAhead(Level l) {
        Rectangle me = l.player.hitboxBounds();
        float gap = ROCK_X - (me.x + me.width), gapTwo = ROCK_TWO_X - (me.x + me.width);
        return l.player.isOnGround() && (gap >= 0 && gap <= ROCK_TAKE_OFF || gapTwo >= 0 && gapTwo <= ROCK_TAKE_OFF);
    }

    /** Both tufts of the room, in map order (#973: the second stands in the added stretch). */
    static List<ThornTrap> tufts(Level l) {
        List<ThornTrap> out = new ArrayList<>();
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof ThornTrap t) out.add(t);
        return out;
    }

    /** True while a tuft is {@link ScriptedAnswers#TUFT_TAKE_OFF} px or closer ahead of the grounded hero. */
    static boolean tuftAhead(Level l) {
        for (ThornTrap t : tufts(l)) if (ScriptedAnswers.tuftAhead(l, t)) return true;
        return false;
    }

    /** The grounded hero's body edge is {@value #PIT_ONE_TAKE_OFF} px or less short of the third pit's lip (and no more than 8 px past it). */
    static boolean pitThreeAhead(Level l) {
        Rectangle me = l.player.hitboxBounds();
        float gap = PIT_THREE_X - (me.x + me.width);
        return l.player.isOnGround() && gap <= PIT_ONE_TAKE_OFF && gap > PIT_ONE_TAKE_OFF - 8;
    }

    /** The grounded hero's body edge is {@value #PIT_ONE_TAKE_OFF} px or less short of the first pit's lip (and no more than 8 px past it). */
    static boolean pitOneAhead(Level l) {
        Rectangle me = l.player.hitboxBounds();
        float gap = PIT_ONE_X - (me.x + me.width);
        return l.player.isOnGround() && gap <= PIT_ONE_TAKE_OFF && gap > PIT_ONE_TAKE_OFF - 8;
    }

    /** True while the grounded hero stands at the second pit's lip with the snail alive and its gob not yet close: he waits for it. */
    static boolean waitsAtPitTwo(Level l, Snail n) {
        if (n == null || n.isDefeated() || ScriptedAnswers.gobClose(l, n) || !l.player.isOnGround()) return false;
        Rectangle me = l.player.hitboxBounds();
        float gap = PIT_TWO_X - (me.x + me.width);
        return gap <= PIT_TWO_STAND && gap > PIT_TWO_STAND - 8;
    }

    /** One frame of the mastered walk on past the snail: right, jumping the pits, a close gob (and the tuft, when given); no swing. */
    private static void walkOn(Level l, Snail n, boolean answersTufts, Set<Integer> held, Set<Integer> pressed) {
        if (!waitsAtPitTwo(l, n)) held.add(Input.Keys.D);
        if (pitOneAhead(l) || pitThreeAhead(l) || ScriptedAnswers.gobClose(l, n) || answersTufts && tuftAhead(l) || rockAhead(l)) ScriptedAnswers.jump(held, pressed);
    }

    /** The spider by bait and strike only, leaving the hero just past it. */
    private void baitOnly(Level l) {
        Spider s = spider(l);
        int f = 0, back = -1;
        boolean wasCommitted = false, swung = false;
        while (!s.isDefeated()) {
            assertTrue(++f < 60 * 30);
            held.clear(); pressed.clear();
            if (s.state() == Spider.State.WINDUP && !wasCommitted) { wasCommitted = true; back = 12; }
            if (back > 0) { held.add(Input.Keys.A); back--; }
            else if (s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE) { }
            else {
                held.add(Input.Keys.D);
                if (wasCommitted && s.state() == Spider.State.RECOVER && inSwordReach(l, s) && !swung) { pressed.add(Input.Keys.K); swung = true; }
            }
            l.update(STEP);
        }
        framesSoFar = f;
    }

    /** A blind runner passed this room too often (#946, {@link BlindRunnerTest}): a scripted hero who looks before he acts still passes it from every start, with and without the longer-warnings assist. */
    @Nested class EveryStart extends RouteHero {
        EveryStart() { super("forest-1", WAIT_RUN_FRAMES); }

        /** The slowest start, pinned within 0.1 s. */
        private static final float SLOWEST_SPIDER_S = 14.25f, SLOWEST_SPIDER_ASSIST_S = 14.92f;

        // -- forest-1-spider: the spider, the snail, the stone with the rock behind it (x 16000-16032), the tuft, then (#973) the third pit, a second rock and a second tuft --

        /** Baits the spider, strikes it in its recovery, jumps the two pits (the second with the gob), the rock before the stone's column, the tuft, the third pit, the second rock and the second tuft. */
        private Hero spiderHero(Level start) {
            Spider s = Forest1SpiderTest.spider(start);
            Snail n = Forest1SpiderTest.snail(start);
            int[] back = {-1};
            boolean[] committed = {false}, swung = {false};
            Sword sword = new Sword(true);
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
        @Test void theSpiderRoomIsPassedFromEveryStart() { everyStartWaiting("forest-1-spider", this::spiderHero, SLOWEST_SPIDER_S, SLOWEST_SPIDER_ASSIST_S, 690); }
    }
}
