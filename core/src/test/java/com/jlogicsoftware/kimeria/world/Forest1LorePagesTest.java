package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The three lore pages of {@code forest-1} (#777, D199), each on an optional ledge at the end of a two-jump chain of one-way steps
 * (the plain 32x16 {@code Platform}, one jump of 64 px each, the 77 px jump of the ladder rooms): page 1 in {@code forest-1-deadfall},
 * page 2 in {@code forest-1-spider}, page 3 in {@code forest-1-hive}. Through the real shipped map and real Level updates with
 * ordinary controls, one frame at a time. World Y grows downward: the floor top is y 304, step A's top y 240, step B's top y 176, and
 * a page stands 16 px over B (box y 160-176). The required routes, their beats and their times are pinned where they always were
 * ({@code DeadfallTrapTest}, {@code Forest1SpiderTest}, {@code Forest1HiveTest}); a page is a pickup, never a beat (D105).
 */
class Forest1LorePagesTest {
    private static final float STEP = HeadlessLevelHarness.STEP, FLOOR = 304, A_TOP = 240, B_TOP = 176, MIN_CLEAR = 96;
    /** DeadfallTrap.SWEEP_HALF_WIDTH (private): the log's swept band either side of the knots. */
    private static final float DEADFALL_SWEEP_HALF = 68;

    /** Each room's chain: {take-off x, steered landing x (body centres), top of the step it ends on}. */
    private static final float[][] DEADFALL_CHAIN = {{9347, 9344, A_TOP}, {9350, 9366, B_TOP}};
    private static final float[][] SPIDER_CHAIN = {{15188, 15190, A_TOP}, {15172, 15158, B_TOP}};
    private static final float[][] HIVE_CHAIN = {{14030, 14030, A_TOP}, {14044, 14056, B_TOP}};
    /** The narrowest take-off strip a hop may have, in px: the hero's body is 14 wide and the walk 2.15 px a frame. */
    private static final float MIN_STRIP = 14;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final List<Rectangle> path = new ArrayList<>();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private static float cx(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2; }
    private static float feet(Level level) { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }

    private static Collectable page(Level level) {
        Collectable found = null;
        for (int i = 0; i < level.objects.size(); i++)
            if (level.objects.get(i) instanceof Collectable c && c.type() == ItemType.PAGE) {
                assertNull(found, "one page in the room");
                found = c;
            }
        assertNotNull(found, "the room has its page");
        return found;
    }

    private void frame(Level level) {
        level.update(STEP);
        h.pressed.clear();
        assertFalse(level.player.isGotHit(), "the hero is never hit on the way to a page or off it");
        path.add(new Rectangle(level.player.hitboxBounds()));
    }

    /**
     * One hop with the ordinary controls: walk to {@code jumpX} (body centre), press jump there, steer to {@code landX} in the air and
     * finish standing on {@code top}.
     */
    private void hop(Level level, float jumpX, float landX, float top) {
        assertTrue(tryHop(level, jumpX, landX, top, 60 * 6), "the hop from x " + jumpX + " did not end standing on y " + top + ": at x " + cx(level) + ", feet " + feet(level));
    }

    private boolean tryHop(Level level, float jumpX, float landX, float top, int frames) {
        boolean airborne = false;
        for (int f = 0; f < frames; f++) {
            h.held.clear();
            boolean ground = level.player.isOnGround();
            float x = cx(level);
            if (!airborne) {
                if (ground && Math.abs(x - jumpX) <= 1.2f) {
                    h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); airborne = true;
                    steer(x, landX);
                } else h.held.add(x < jumpX ? Input.Keys.D : Input.Keys.A);
            } else {
                if (ground && Math.abs(feet(level) - top) <= 0.5f) { h.held.clear(); return true; }
                steer(x, landX);
            }
            frame(level);
        }
        return false;
    }

    /**
     * The take-off positions (body centre x, 1 px steps) from which hop {@code index} of {@code hops} lands on its step with the earlier hops
     * done as authored: the width of the strip is how forgiving the chain is. Every miss ends on the floor, unhurt (frame() asserts it).
     */
    private float[] takeOffStrip(String room, float[][] hops, int index) {
        float lo = Float.NaN, hi = Float.NaN;
        for (float x = hops[index][0] - 40; x <= hops[index][0] + 40; x += 1) {
            Level level = h.room("forest-1", room);
            for (int i = 0; i < index; i++) hop(level, hops[i][0], hops[i][1], hops[i][2]);
            if (tryHop(level, x, hops[index][1], hops[index][2], 60 * 2)) { if (Float.isNaN(lo)) lo = x; hi = x; }
        }
        return new float[]{lo, hi};
    }

    private void steer(float x, float landX) {
        if (Math.abs(x - landX) > 1.2f) h.held.add(x < landX ? Input.Keys.D : Input.Keys.A);
    }

    /** Walks off the ledge's edge towards {@code right} and lets go: he must land on the floor, unhurt, and stay unhurt while he stands. */
    private void fallOffTo(Level level, boolean right) {
        for (int f = 0; f < 60 * 3 && !(level.player.isOnGround() && Math.abs(feet(level) - FLOOR) <= 0.5f); f++) {
            h.held.clear();
            h.held.add(right ? Input.Keys.D : Input.Keys.A);
            frame(level);
        }
        assertEquals(FLOOR, feet(level), 0.5f, "the fall lands on the floor");
        h.held.clear();
        for (int f = 0; f < 60 * 6; f++) frame(level);
        assertEquals(FLOOR, feet(level), 0.5f, "and he stands there, unhurt");
    }

    private void place(Level level, float centre, float top) {
        level.player.position.set(centre - com.jlogicsoftware.kimeria.testsupport.HeroBody.CENTRE, top - 48);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        h.held.clear();
    }

    private static float gap(Rectangle a, Rectangle b) {
        float dx = Math.max(0, Math.max(a.x - (b.x + b.width), b.x - (a.x + a.width)));
        float dy = Math.max(0, Math.max(a.y - (b.y + b.height), b.y - (a.y + a.height)));
        return (float) Math.hypot(dx, dy);
    }

    private void assertPathClearOf(Rectangle lethal, String what) {
        for (Rectangle p : path) assertTrue(gap(p, lethal) >= MIN_CLEAR, "the chain stays " + MIN_CLEAR + " px from " + what + ": " + p + " vs " + lethal);
    }

    private static Rectangle pageBox(Collectable page) { return new Rectangle(page.getX(), page.getY(), page.getWidth(), page.getHeight()); }

    private static boolean overlapsAnyStep(Level level, Rectangle page, float top) {
        return level.staticPlatforms().stream().anyMatch(p -> p.getY() == top && p.getX() < page.x + page.width && p.getX() + p.getWidth() > page.x);
    }

    // -- forest-1-deadfall: page 1 --

    @Test void theDeadfallPageIsReachedByTwoHopsFromTheEntranceAndNothingLethalIsNear() {
        Level level = h.room("forest-1", "forest-1-deadfall");
        Collectable page = page(level);
        assertEquals(new Rectangle(9360, 160, 16, 16), pageBox(page), "page 1 stands on step B (x 9352-9384, top y 176)");
        assertTrue(overlapsAnyStep(level, pageBox(page), B_TOP) && !page.isCollected());
        DeadfallTrap trap = level.objects.stream().filter(DeadfallTrap.class::isInstance).map(DeadfallTrap.class::cast).findFirst().orElseThrow();
        Rectangle lethal = new Rectangle(trap.pivotX() - DEADFALL_SWEEP_HALF, trap.pivotY(), 2 * DEADFALL_SWEEP_HALF, FLOOR - trap.pivotY());
        assertTrue(gap(pageBox(page), lethal) >= MIN_CLEAR, "the page is " + gap(pageBox(page), lethal) + " px from the log's swing");
        for (float[] hop : DEADFALL_CHAIN) hop(level, hop[0], hop[1], hop[2]);
        assertTrue(page.isCollected(), "standing on step B takes the page");
        assertEquals(0b000001, h.game().artifacts().pagesMask(), "page 1");
        assertPathClearOf(lethal, "the swing");
        for (Rectangle p : path) assertTrue(p.x + p.width < DeadfallVineLeft, "the chain never reaches the trip vine");
        fallOffTo(level, true);
    }

    private static final float DeadfallVineLeft = 9444;

    @Test void theDeadfallPageIsLostWithTheRoomOnADeathAndComesBack() {
        Level level = h.room("forest-1", "forest-1-deadfall");
        for (float[] hop : DEADFALL_CHAIN) hop(level, hop[0], hop[1], hop[2]);
        assertEquals(0b000001, h.game().artifacts().pagesMask());
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: a page taken before a checkpoint is lost with the room on a death");
        assertFalse(page(level).isCollected(), "and the retry puts it back");
    }

    // -- forest-1-spider: page 2 --

    @Test void theSpiderPageIsReachedByTwoHopsFromTheEntranceAndTheSpiderNeverReachesIt() {
        Level level = h.room("forest-1", "forest-1-spider");
        Collectable page = page(level);
        assertEquals(new Rectangle(15152, 160, 16, 16), pageBox(page), "page 2 stands on step B (x 15144-15176, top y 176)");
        assertTrue(overlapsAnyStep(level, pageBox(page), B_TOP) && !page.isCollected());
        Spider spider = level.objects.stream().filter(Spider.class::isInstance).map(Spider.class::cast).findFirst().orElseThrow();
        // the fangs reach Spider.POUNCE_REACH past a range end, plus the fang box (24 px is generous): the card gives x 15329
        float reachLeft = spider.rangeNeg() - Spider.POUNCE_REACH - 24, reachRight = spider.rangePos() + Spider.FRAME_WIDTH + Spider.POUNCE_REACH + 24;
        Rectangle reach = new Rectangle(reachLeft, 288, reachRight - reachLeft, 16);
        assertTrue(gap(pageBox(page), reach) >= MIN_CLEAR, "the page is " + gap(pageBox(page), reach) + " px from the spider's reach");
        for (float[] hop : SPIDER_CHAIN) hop(level, hop[0], hop[1], hop[2]);
        assertTrue(page.isCollected(), "standing on step B takes the page");
        assertEquals(0b000010, h.game().artifacts().pagesMask(), "page 2");
        assertPathClearOf(reach, "the spider's reach");
        fallOffTo(level, true);
    }

    // -- forest-1-hive: page 3 --

    @Test void theHivePageIsReachedByTwoHopsFromTheEntranceAndTheHiveIsFarOff() {
        Level level = h.room("forest-1", "forest-1-hive");
        Collectable page = page(level);
        assertEquals(new Rectangle(14048, 160, 16, 16), pageBox(page), "page 3 stands on step B (x 14040-14072, top y 176)");
        assertTrue(overlapsAnyStep(level, pageBox(page), B_TOP) && !page.isCollected());
        HangingHive hive = level.objects.stream().filter(HangingHive.class::isInstance).map(HangingHive.class::cast)
            .min(java.util.Comparator.comparingDouble(HangingHive::getX)).orElseThrow();
        Rectangle lethal = hive.extentInto(new Rectangle());
        assertTrue(gap(pageBox(page), lethal) >= MIN_CLEAR, "the page is " + gap(pageBox(page), lethal) + " px from the floor hive");
        for (float[] hop : HIVE_CHAIN) hop(level, hop[0], hop[1], hop[2]);
        assertTrue(page.isCollected(), "standing on step B takes the page");
        assertEquals(0b000100, h.game().artifacts().pagesMask(), "page 3");
        assertPathClearOf(lethal, "the floor hive");
        fallOffTo(level, true);
    }

    @Test void everyHopHasATakeOffStripAPlayerCanHit() {
        for (var chain : new Object[][]{{"forest-1-deadfall", DEADFALL_CHAIN}, {"forest-1-spider", SPIDER_CHAIN}, {"forest-1-hive", HIVE_CHAIN}})
            for (int i = 0; i < 2; i++) {
                float[][] hops = (float[][]) chain[1];
                float[] strip = takeOffStrip((String) chain[0], hops, i);
                assertTrue(strip[1] - strip[0] >= MIN_STRIP, chain[0] + " hop " + i + " take-off strip " + strip[0] + " to " + strip[1]);
            }
    }
}
