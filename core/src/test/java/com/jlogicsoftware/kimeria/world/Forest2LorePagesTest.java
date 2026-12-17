package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The lore page 2 of {@code forest-2}, in {@code forest-fissure} (#777, D199; #960: page 2 lies where the plan of 2026-12-11 put it, page 4 moved into {@code forest-tumble-cave})
 * through the real shipped map and real Level updates with ordinary keyboard controls, one frame at a time. The page lies on a
 * plain one-way plank (the 32x16 {@code Platform}, one jump of 64 px), off the required route: a page is
 * a pickup, never a beat, so the card's beats and time stand (pinned where they always were: {@code ForestFissureTest},
 * {@code ForestCanopyTest}, {@code RoomReplayTest}). World Y grows downward: the floor top is y 304, the plank
 * 64 px up has its top at y 240; the hero's body is 14x28, he runs 129 px/s and a jump rises 77 px (D166).
 *
 * <p>Proven here, with the room's hazards running: the hero collects the page by the jump from the entrance, at every phase of the
 * room's clocks; a strip of take-offs reaches the plank (the jump is not a pixel); a miss (a missed jump, a walk off an edge) lands
 * on safe floor, at least as far from the next lethal reach as the jump envelope, and never costs a death; no lethal
 * reach of the room lies within 96 px of the page; and no jump from the plank lands in or past the first lance column (the plank
 * would otherwise vault a clocked beat).
 */
class Forest2LorePagesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, LOW_PLANK = 240;
    /** Seconds of the room's clocks to cover: past the flying beetle's patrol to and fro (11.2 s) and the lances' period (3.5 s). */
    private static final int PHASES = 13;
    private static final float CLEAR = 96;
    private static final String FISSURE = "forest-fissure";
    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", FISSURE);
    /** The first lance column's left edge and the jump's envelope short of it. */
    private static final float COLUMN_LEFT = ROOM + 408, JUMP_ENVELOPE = 64;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }


    /** One jump of a chain: the centre the hero walks to before it (the first jump only) and the one he steers to in the air. */
    private record Leg(float takeoff, float target, float surface) { }

    /** The chain: the entrance's centre is the start (15032). */
    private static final Leg[] FISSURE_CHAIN = {new Leg(ROOM + 56, ROOM + 32, LOW_PLANK)};

    private float centre(Level level) { return level.player.position.x + HeroBody.CENTRE; }
    private float feet(Level level) { return level.player.position.y + HeroBody.FEET; }
    private boolean hit(Level level) { return level.player.isGotHit(); }
    private int pages() { return h.game().artifacts().pagesMask(); }

    private void idle(Level level, int frames) {
        for (int f = 0; f < frames && !hit(level); f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); }
    }

    /** Walks along the ground to {@code cx} (within 1 px); false when not reached in 10 s or on a hit. */
    private boolean walkTo(Level level, float cx) {
        for (int f = 0; f < 600; f++) {
            h.held.clear(); h.pressed.clear();
            float c = centre(level);
            if (Math.abs(c - cx) <= 1.1f) return true;
            h.held.add(c < cx ? Input.Keys.D : Input.Keys.A);
            level.update(STEP);
            if (hit(level)) return false;
        }
        return false;
    }

    /**
     * Jumps (the key pressed once) and steers toward the centre {@code target}, letting go of the direction within 2 px of it, until
     * the hero stands again; the feet's y then, NaN on a hit and -1 when he never lands in 3 s.
     */
    private float hop(Level level, float target) {
        for (int f = 0; f < 180; f++) {
            h.held.clear(); h.pressed.clear();
            if (f == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            if (centre(level) < target - 2) h.held.add(Input.Keys.D);
            else if (centre(level) > target + 2) h.held.add(Input.Keys.A);
            level.update(STEP);
            if (hit(level)) return Float.NaN;
            if (f > 5 && level.player.isOnGround()) { h.held.clear(); return feet(level); }
        }
        return -1;
    }

    /** A jump with {@code key} held throughout: the farthest a jump goes. Returns the landing centre, NaN on a hit. */
    private float leap(Level level, int key) {
        for (int f = 0; f < 180; f++) {
            h.held.clear(); h.pressed.clear();
            if (f == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            h.held.add(key);
            level.update(STEP);
            if (hit(level)) return Float.NaN;
            if (f > 5 && level.player.isOnGround()) { h.held.clear(); return centre(level); }
        }
        return Float.NaN;
    }

    /** Puts the hero standing with his centre at {@code cx} on {@code surface} and lets him settle (the world runs). */
    private void stand(Level level, float cx, float surface) {
        level.player.position.set(cx - HeroBody.CENTRE, surface - HeroBody.FEET);
        level.player.velocity().setZero();
        idle(level, 5);
    }

    /** The room entered, the hero standing at the entrance for 10 frames (he cannot jump in the first ones) and then {@code delayFrames} more. */
    private Level room(String name, int delayFrames) {
        Level level = h.room("forest-2", name);
        idle(level, 10 + delayFrames);
        return level;
    }

    /** The one lore page of the room. */
    private static Collectable page(Level level) {
        List<Collectable> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.PAGE) found.add(c);
        assertEquals(1, found.size(), "one lore page in the room");
        return found.get(0);
    }

    private static Rectangle box(Collectable c) { return new Rectangle(c.getX(), c.getY(), c.getWidth(), c.getHeight()); }

    /** The distance between two boxes (0 when they touch or overlap). */
    private static float gap(Rectangle a, float x0, float y0, float x1, float y1) {
        float dx = Math.max(0, Math.max(x0 - (a.x + a.width), a.x - x1)), dy = Math.max(0, Math.max(y0 - (a.y + a.height), a.y - y1));
        return (float) Math.hypot(dx, dy);
    }

    /** Runs the chain in {@code level}, entered and settled: the hero ends on the last plank (a hit or a miss fails). */
    private void climb(Level level, String roomName, Leg[] chain, int delay) {
        for (int i = 0; i < chain.length; i++) {
            Leg leg = chain[i];
            if (i == 0) assertTrue(walkTo(level, leg.takeoff()), roomName + ": walks to the take-off " + leg.takeoff() + " at " + level.player.position);
            float landed = hop(level, leg.target());
            assertFalse(Float.isNaN(landed), roomName + ": hit in jump " + (i + 1) + ", delay " + delay);
            assertEquals(leg.surface(), landed, .6f, roomName + ": jump " + (i + 1) + " lands on its plank, delay " + delay + ", at " + level.player.position);
        }
    }

    private void everyPhaseCollects(String roomName, Leg[] chain, int page) {
        for (int delay = 0; delay < PHASES * 60; delay += 30) {
            Level level = room(roomName, delay);
            Collectable lore = page(level);
            assertFalse(lore.isCollected(), roomName + ": the page waits");
            assertEquals(0, pages(), roomName + ": no page held before the chain");
            climb(level, roomName, chain, delay);
            idle(level, 10);
            assertFalse(hit(level), roomName + ": alive on the page's plank, delay " + delay);
            assertEquals(1 << (page - 1), pages(), roomName + ": page " + page + " taken by the chain, delay " + delay);
            assertTrue(lore.isCollected());
            h.game().artifacts().clear();
        }
    }

    @Test void theFissurePageIsTakenByOneJumpAtEveryPhaseOfTheLances() { everyPhaseCollects(FISSURE, FISSURE_CHAIN, 2); }

    /** The page sits where the card says: a 16 px box on the plank (its top is the box's bottom). */
    @Test void thePageLiesWhereTheCardSays() {
        Collectable page = page(room(FISSURE, 0));
        assertEquals(ROOM + 24, page.getX(), 0, "page x");
        assertEquals(224f, page.getY(), 0, "page y (the top of its 16 px box)");
        assertEquals(16f, page.getWidth(), 0);
        assertEquals(16f, page.getHeight(), 0);
    }

    /** The fissure's lethal reaches as its card draws them (map numbers, y grows downward; {@code x0, y0, x1, y1}): the two lance columns and the beetle's whole blast. No page lies within 96 px of any. */
    @Test void noLethalReachLiesWithin96PxOfThePage() {
        float[][] fissure = {{ROOM + 408, 208, ROOM + 424, 304}, {ROOM + 528, 192, ROOM + 544, 304}, {ROOM + 664, 160, ROOM + 776, 192}};
        Rectangle page = box(page(room(FISSURE, 0)));
        for (float[] reach : fissure) {
            float gap = gap(page, reach[0], reach[1], reach[2], reach[3]);
            assertTrue(gap >= CLEAR, FISSURE + ": the page " + page + " is " + gap + " px from the reach " + java.util.Arrays.toString(reach));
        }
    }

    /** A strip of take-offs reaches the first plank, and every other take-off is a miss that lands on the floor, alive. */
    private void takeoffStrip(String roomName, Leg first, float from, float to, int minStrip) {
        int strip = 0;
        for (float c = from; c <= to; c += 1) {
            Level level = room(roomName, 0);
            stand(level, c, FLOOR);
            float landed = hop(level, first.target());
            assertFalse(Float.isNaN(landed), roomName + ": hit jumping from " + c);
            assertTrue(landed == first.surface() || landed == FLOOR, roomName + ": from " + c + " he lands on the plank or the floor, not at " + landed);
            if (landed == first.surface()) strip++;
        }
        assertTrue(strip >= minStrip, roomName + ": " + strip + " px of take-offs reach the first plank (at least " + minStrip + ")");
    }

    @Test void aStripOfTakeoffsReachesThePlank() {
        takeoffStrip(FISSURE, FISSURE_CHAIN[0], ROOM + 23, ROOM + 112, 40);
    }

    /**
     * A walk off either end of the plank lands on safe floor, alive, at every phase of the room's clocks: the key
     * is held until he is in the air, and let go when he stands again.
     */
    @Test void aWalkOffAnEdgeOfTheChainLandsSafelyAtEveryPhase() {
        for (int delay = 0; delay < PHASES * 60; delay += 45)
            for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
                Level level = room(FISSURE, delay);
                stand(level, ROOM + 32f, LOW_PLANK);
                boolean fell = false;
                for (int f = 0; f < 240 && !(fell && level.player.isOnGround()); f++) {
                    h.held.clear(); h.pressed.clear();
                    h.held.add(key);
                    level.update(STEP);
                    assertFalse(hit(level), FISSURE + ": walking off " + (key == Input.Keys.A ? "left" : "right") + " at delay " + delay + ", at " + level.player.position);
                    fell |= !level.player.isOnGround();
                }
                h.held.clear();
                idle(level, 30);
                assertFalse(hit(level), FISSURE + ": alive after the walk off, delay " + delay);
                float feet = feet(level);
                assertTrue(level.player.isOnGround(), FISSURE + ": standing again at " + level.player.position);
                boolean heldByTheWall = !fell && feet == LOW_PLANK;   // against the left wall: a walk left cannot leave the plank
                assertTrue(feet == FLOOR || feet == LOW_PLANK || heldByTheWall, FISSURE + ": on the floor or the plank, at " + feet);
            }
    }

    /**
     * A walk off the right end with the key held for the whole fall (the worst, a hero who means to go on) lands no nearer to the next
     * lethal reach than the jump envelope: 64 px of floor short of the first column.
     */
    @Test void aWalkOffTheRightEndLandsAsFarShortOfTheNextReachAsTheJumpEnvelope() {
        Level level = room(FISSURE, 0);
        stand(level, ROOM + 32f, LOW_PLANK);
        boolean fell = false;
        for (int f = 0; f < 240 && !(fell && level.player.isOnGround()); f++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            fell |= !level.player.isOnGround();
        }
        h.held.clear();
        assertTrue(fell && level.player.isOnGround(), FISSURE + ": fell and stands");
        float limit = COLUMN_LEFT - HeroBody.HALF - JUMP_ENVELOPE;
        assertTrue(centre(level) <= limit, FISSURE + ": a walk off the right end lands at centre " + centre(level) + ", past " + limit);
    }

    /**
     * The fissure's plank is no vault past its first column (x 15384-15400, 96 px high, a clocked beat): the farthest a jump from it
     * lands is a body's width clear of the column, so a jump neither clears it nor lands in it.
     */
    @Test void noJumpFromTheFissurePlankReachesTheFirstColumn() {
        float farthest = 0;
        for (float x = ROOM + 18; x <= ROOM + 54; x++) {
            Level level = room(FISSURE, 0);
            stand(level, x, LOW_PLANK);
            float landed = leap(level, Input.Keys.D);
            assertFalse(Float.isNaN(landed), "leap from " + x);
            farthest = Math.max(farthest, landed);
        }
        assertTrue(farthest + HeroBody.W < COLUMN_LEFT, "the farthest landing centre " + farthest + " keeps the body clear of the column at x 15384");
    }
}
