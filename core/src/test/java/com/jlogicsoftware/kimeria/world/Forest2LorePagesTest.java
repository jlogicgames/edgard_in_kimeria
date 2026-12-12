package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The lore pages 4, 5 and 6 of {@code forest-2} (#777, D199: {@code forest-fissure}, {@code forest-canopy}, {@code forest-hollow}; {@code forest-roost} has no fair ledge, see its card)
 * through the real shipped map and real Level updates with ordinary keyboard controls, one frame at a time. Each page lies at the end
 * of a short chain of plain one-way planks (the 32x16 {@code Platform}, one or two jumps of 64 px), off the required route: a page is
 * a pickup, never a beat, so the cards' beats and times stand (pinned where they always were: {@code ForestFissureTest},
 * {@code Forest2TrapsTest}, {@code ForestHollowTest}, {@code RoomReplayTest}). The canopy's page is one plank over the entrance, a
 * single jump (a second plank over it would put a jump from the top within reach of the optional ascent's falling log, and the page
 * at 96 px from the RedMob needs the entrance's 100 px). World Y grows downward: the floor top is y 304, a plank
 * 64 px up has its top at y 240, two planks up at y 176; the hero's body is 14x28, he runs 129 px/s and a jump rises 77 px (D166).
 *
 * <p>Proven here, with the room's hazards running: the hero collects each page by the chain from the entrance, at every phase of the
 * room's clocks; a strip of take-offs reaches each plank (the chain is not a pixel); a miss (a missed jump, a walk off an edge) lands
 * on safe floor, at least as far from the next lethal reach as the card's first-meeting pocket, and never costs a death; no lethal
 * reach of the room lies within 96 px of the page; and no jump from the fissure's plank lands in or past its first column (the plank
 * would otherwise vault a clocked beat).
 */
class Forest2LorePagesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, LOW_PLANK = 240, HIGH_PLANK = 176, BLOCK_TOP = 288;
    /** Seconds of the room's clocks to cover: past the flying beetle's patrol to and fro (11.2 s) and the lances' period (3.5 s). */
    private static final int PHASES = 13;
    private static final float CLEAR = 96;
    private static final String FISSURE = "forest-fissure", HOLLOW = "forest-hollow", CANOPY = "forest-canopy";
    /** The first-meeting pocket of the low swarm (x 17094, the card's safe spot) and the first lance column's left edge. */
    private static final float SWARM_POCKET = 17094, COLUMN_LEFT = 15384, JUMP_ENVELOPE = 64;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** One jump of a chain: the centre the hero walks to before it (the first jump only) and the one he steers to in the air. */
    private record Leg(float takeoff, float target, float surface) { }

    /** The chains: the entrance's centre is the start (fissure 15032, hollow 17016). */
    private static final Leg[] FISSURE_CHAIN = {new Leg(15032, 15008, LOW_PLANK)};
    private static final Leg[] HOLLOW_CHAIN = {new Leg(17000, 17000, LOW_PLANK), new Leg(0, 16992, HIGH_PLANK)};
    /** The canopy's entrance centre is 1336, under the plank (x 1312-1344, against the room's wall): he steps 8 px left and jumps. */
    private static final Leg[] CANOPY_CHAIN = {new Leg(1328, 1328, LOW_PLANK)};
    /** The RedMob (x 1488) walks 4 tiles left and 1 right of its place (offNeg 4, offPos 1): its patrol range starts here, and its hitbox 6 px in, its whip at most to x 1536. */
    private static final float MOB_RANGE_LEFT = 1424, MOB_BODY_LEFT = 1430, MOB_SWEEP_RIGHT = 1536;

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

    @Test void theFissurePageIsTakenByOneJumpAtEveryPhaseOfTheLances() { everyPhaseCollects(FISSURE, FISSURE_CHAIN, 4); }

    @Test void theHollowPageIsTakenByTwoJumpsAtEveryPhaseOfTheSwarms() { everyPhaseCollects(HOLLOW, HOLLOW_CHAIN, 6); }

    @Test void theCanopyPageIsTakenByOneJumpAtEveryPhaseOfTheRedMob() { everyPhaseCollects(CANOPY, CANOPY_CHAIN, 5); }

    /** The pages sit where the cards say: a 16 px box on a plank (its top is the box's bottom). */
    @Test void thePagesLieWhereTheCardsSay() {
        Object[][] expected = {{FISSURE, 15000f, 224f}, {CANOPY, 1320f, 224f}, {HOLLOW, 16984f, 160f}};
        for (Object[] e : expected) {
            Collectable page = page(room((String) e[0], 0));
            assertEquals((float) e[1], page.getX(), 0, e[0] + " page x");
            assertEquals((float) e[2], page.getY(), 0, e[0] + " page y (the top of its 16 px box)");
            assertEquals(16f, page.getWidth(), 0);
            assertEquals(16f, page.getHeight(), 0);
        }
    }

    /**
     * Each room's lethal reaches as its card draws them (map numbers, y grows downward; {@code x0, y0, x1, y1}): no page lies within
     * 96 px of any. Fissure: the two lance columns and the beetle's whole blast. Canopy: the RedMob's whole patrol with its whip, the
     * false fungus's cloud, the thorn vine's sweep, the exploding root and the stone's column (all but the first far off). Hollow: the
     * low swarm's line, the thorn root, the rising swarm's column.
     */
    @Test void noLethalReachLiesWithin96PxOfAPage() {
        float[][] fissure = {{15384, 208, 15400, 304}, {15504, 192, 15520, 304}, {15640, 160, 15752, 192}};
        float[][] hollow = {{17152, 282, 17254, 300}, {17376, 280, 17392, 304}, {17616, 228, 17638, 304}};
        float[][] canopy = {{MOB_BODY_LEFT, 276, 1540, 304}, {1688, 288, 1712, 304}, {1816, 236, 1940, 292}, {2144, 280, 2160, 304}, {2304, 16, 2320, 304}};
        Object[][] rooms = {{FISSURE, fissure}, {CANOPY, canopy}, {HOLLOW, hollow}};
        for (Object[] r : rooms) {
            Rectangle page = box(page(room((String) r[0], 0)));
            for (float[] reach : (float[][]) r[1]) {
                float gap = gap(page, reach[0], reach[1], reach[2], reach[3]);
                assertTrue(gap >= CLEAR, r[0] + ": the page " + page + " is " + gap + " px from the reach " + java.util.Arrays.toString(reach));
            }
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

    @Test void aStripOfTakeoffsReachesTheFirstPlankInEveryRoom() {
        takeoffStrip(FISSURE, FISSURE_CHAIN[0], 14999, 15088, 40);
        takeoffStrip(HOLLOW, HOLLOW_CHAIN[0], 16983, 17074, 40);
        takeoffStrip(CANOPY, CANOPY_CHAIN[0], 1319, 1400, 40);
    }

    /** The second jump of a chain, from every standing place on the lower plank, reaches the upper one. */
    @Test void everyStandingPlaceOnTheLowerPlankReachesTheUpperOne() {
        Object[][] cases = {{HOLLOW, 16983f, 17021f, HOLLOW_CHAIN[1]}};
        for (Object[] c : cases) {
            int ok = 0, total = 0;
            for (float x = (float) c[1]; x <= (float) c[2]; x++) {
                Level level = room((String) c[0], 0);
                stand(level, x, LOW_PLANK);
                float landed = hop(level, ((Leg) c[3]).target());
                assertFalse(Float.isNaN(landed), c[0] + ": hit jumping from the lower plank at " + x);
                assertTrue(landed == HIGH_PLANK || landed == LOW_PLANK || landed == FLOOR, c[0] + ": from " + x + " he lands on a plank or the floor, not at " + landed);
                total++;
                if (landed == HIGH_PLANK) ok++;
            }
            assertEquals(total, ok, c[0] + ": every standing place on the lower plank reaches the upper one");
        }
    }

    /**
     * A walk off either end of a plank lands on safe floor (or the lower plank), alive, at every phase of the room's clocks: the key
     * is held until he is in the air, and let go when he stands again.
     */
    @Test void aWalkOffAnEdgeOfTheChainLandsSafelyAtEveryPhase() {
        Object[][] places = {{FISSURE, 15008f, LOW_PLANK}, {CANOPY, 1328f, LOW_PLANK}, {CANOPY, 1344f, LOW_PLANK}, {HOLLOW, 17000f, LOW_PLANK}, {HOLLOW, 16992f, HIGH_PLANK}};
        for (Object[] p : places)
            for (int delay = 0; delay < PHASES * 60; delay += 45)
                for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
                    Level level = room((String) p[0], delay);
                    stand(level, (float) p[1], (float) p[2]);
                    boolean fell = false;
                    for (int f = 0; f < 240 && !(fell && level.player.isOnGround()); f++) {
                        h.held.clear(); h.pressed.clear();
                        h.held.add(key);
                        level.update(STEP);
                        assertFalse(hit(level), p[0] + ": walking off " + (key == Input.Keys.A ? "left" : "right") + " from y " + p[2]
                            + " at " + p[1] + ", delay " + delay + ", at " + level.player.position);
                        fell |= !level.player.isOnGround();
                    }
                    h.held.clear();
                    idle(level, 30);
                    assertFalse(hit(level), p[0] + ": alive after the walk off, delay " + delay);
                    float feet = feet(level);
                    assertTrue(level.player.isOnGround(), p[0] + ": standing again at " + level.player.position);
                    boolean heldByTheWall = !fell && feet == (float) p[2];   // against the left wall: a walk left cannot leave the plank
                    assertTrue(feet == FLOOR || feet == LOW_PLANK || heldByTheWall || (p[0].equals(CANOPY) && feet == BLOCK_TOP), p[0] + ": on the floor, the lower plank or (canopy) the hurdle block of D271, at " + feet);
                }
    }

    /**
     * A walk off the right end with the key held for the whole fall (the worst, a hero who means to go on) lands no nearer to the next
     * lethal reach than the card's own safe spot: the hollow's first-meeting pocket (x 17094, 40 px short of the low swarm's sweep), and
     * the fissure's jump envelope (64 px of floor short of the first column) and the canopy's RedMob range (a hero who lands is still
     * outside its patrol range, so it never chases him, and short of its body).
     */
    @Test void aWalkOffTheRightEndLandsAsFarShortOfTheNextReachAsTheCardsPocket() {
        Object[][] places = {{FISSURE, 15008f, LOW_PLANK, COLUMN_LEFT - HeroBody.HALF - JUMP_ENVELOPE},
            {CANOPY, 1328f, LOW_PLANK, MOB_RANGE_LEFT}, {CANOPY, 1344f, LOW_PLANK, MOB_RANGE_LEFT},
            {HOLLOW, 17000f, LOW_PLANK, SWARM_POCKET}, {HOLLOW, 16992f, HIGH_PLANK, SWARM_POCKET}};
        for (Object[] p : places) {
            Level level = room((String) p[0], 0);
            stand(level, (float) p[1], (float) p[2]);
            boolean fell = false;
            for (int f = 0; f < 240 && !(fell && level.player.isOnGround()); f++) {
                h.held.clear(); h.pressed.clear();
                h.held.add(Input.Keys.D);
                level.update(STEP);
                fell |= !level.player.isOnGround();
            }
            h.held.clear();
            assertTrue(fell && level.player.isOnGround(), p[0] + ": fell and stands from " + p[2]);
            assertTrue(centre(level) <= (float) p[3], p[0] + ": a walk off the right end of the plank at y " + p[2] + " lands at centre " + centre(level) + ", past " + p[3]);
        }
    }

    /**
     * The fissure's plank is no vault past its first column (x 15384-15400, 96 px high, a clocked beat): the farthest a jump from it
     * lands is a body's width clear of the column, so a jump neither clears it nor lands in it.
     */
    @Test void noJumpFromTheFissurePlankReachesTheFirstColumn() {
        float farthest = 0;
        for (float x = 14994; x <= 15030; x++) {
            Level level = room(FISSURE, 0);
            stand(level, x, LOW_PLANK);
            float landed = leap(level, Input.Keys.D);
            assertFalse(Float.isNaN(landed), "leap from " + x);
            farthest = Math.max(farthest, landed);
        }
        assertTrue(farthest + HeroBody.W < 15384, "the farthest landing centre " + farthest + " keeps the body clear of the column at x 15384");
    }

    // -- forest-canopy: page 5 --

    /** D26: a page taken before a checkpoint or a level change is lost with the room on a death, and the retry puts it back where it was. */
    @Test void theCanopyPageIsLostWithTheRoomOnADeathAndComesBack() {
        Level level = room(CANOPY, 0);
        Collectable first = page(level);
        climb(level, CANOPY, CANOPY_CHAIN, 0);
        idle(level, 10);
        assertEquals(1 << 4, pages(), "page 5 taken");
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
        assertEquals(0, pages(), "D26: lost with the room");
        Collectable back = page(level);
        assertFalse(back.isCollected(), "and the retry puts it back");
        assertEquals(first.getX(), back.getX(), 0);
        assertEquals(first.getY(), back.getY(), 0);
        idle(level, 10);
        climb(level, CANOPY, CANOPY_CHAIN, 0);
        idle(level, 10);
        assertEquals(1 << 4, pages(), "and he takes it again");
    }

    /**
     * The page is clear of the optional coin ascent (the planks at x 1504 and 1664, the falling log at 1584, their coins, the
     * mushroom and the refill at x 1600 to 1760): the nearest piece of it is 100 px or more from the page box, and the step is no
     * way up to it: a jump from anywhere on the step, with the key held for the whole flight (the farthest), neither lands on a plank
     * of the ascent nor on its log (the RedMob is taken out so that it cannot stop a flight), and the farthest it lands is on the
     * floor or the 16 px block under the RedMob, short of the RedMob's whole sweep (x 1536): the step is no vault past it (measured:
     * the farthest centre is x 1482).
     */
    @Test void thePageAndItsStepAreClearOfTheCoinAscentAndNoJumpFromTheStepReachesIt() {
        Level level = room(CANOPY, 0);
        Rectangle page = box(page(level));
        float[][] ascent = {{1504, 240, 1536, 256}, {1584, 224, 1616, 240}, {1664, 176, 1696, 192}, {1600, 192, 1616, 208}, {1664, 160, 1680, 176}, {1744, 176, 1760, 192}, {1712, 112, 1728, 128}};
        for (float[] a : ascent) assertTrue(gap(page, a[0], a[1], a[2], a[3]) >= 100, "the page is clear of the ascent piece " + java.util.Arrays.toString(a));
        float farthest = 0;
        for (float x = 1319; x <= 1351; x++)
            for (float release : new float[]{3f, .6f, .45f, .3f}) {
                Level l = room(CANOPY, 0);
                l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?>);
                stand(l, x, LOW_PLANK);
                for (int f = 0; f < 240; f++) {
                    h.held.clear(); h.pressed.clear();
                    if (f == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                    if (f * STEP < release) h.held.add(Input.Keys.D);
                    l.update(STEP);
                    assertFalse(hit(l), "no hit in a jump from the step at " + x);
                    if (f > 5 && l.player.isOnGround()) break;
                }
                h.held.clear();
                assertTrue(Math.abs(feet(l) - FLOOR) < .6f || Math.abs(feet(l) - BLOCK_TOP) < .6f,
                    "a jump from the step at " + x + " (key held " + release + " s) lands on the floor or the 16 px block, not on the ascent: " + l.player.position);
                farthest = Math.max(farthest, centre(l));
            }
        assertTrue(farthest + HeroBody.HALF < MOB_SWEEP_RIGHT, "the farthest landing centre " + farthest + " is short of the RedMob's whole sweep (x " + MOB_SWEEP_RIGHT + "): the step vaults nothing");
    }

    /**
     * The hero who takes the page (the scripted chain, at the slowest and the fastest phase of the RedMob) never comes nearer to its
     * lethal body than the step's own width allows: 90 px or more from the mob's whole swept hitbox (measured 95.6 px), and the mob never stirs (he is
     * outside its patrol range and at another height).
     */
    @Test void theHeroOnTheChainStaysAwayFromTheRedMobAndItNeverStirs() {
        float nearest = Float.MAX_VALUE;
        for (int delay = 0; delay < PHASES * 60; delay += 30) {
            Level level = room(CANOPY, delay);
            Rectangle sweep = new Rectangle(MOB_BODY_LEFT, 276, 1540 - MOB_BODY_LEFT, 28);
            assertTrue(walkTo(level, CANOPY_CHAIN[0].takeoff()));
            for (int f = 0; f < 180; f++) {
                h.held.clear(); h.pressed.clear();
                if (f == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                float c = centre(level);
                if (c < CANOPY_CHAIN[0].target() - 2) h.held.add(Input.Keys.D); else if (c > CANOPY_CHAIN[0].target() + 2) h.held.add(Input.Keys.A);
                level.update(STEP);
                assertFalse(hit(level), "never hit on the way to the page, delay " + delay);
                var b = level.player.hitboxBounds();
                nearest = Math.min(nearest, gap(new Rectangle(sweep.x, sweep.y, sweep.width, sweep.height), b.x, b.y, b.x + b.width, b.y + b.height));
                if (f > 5 && level.player.isOnGround()) break;
            }
            idle(level, 30);
            for (var o : level.objects)
                if (o instanceof com.jlogicsoftware.kimeria.entity.enemy.RedMob mob) assertTrue(mob.getX() >= MOB_RANGE_LEFT - 24 && !mob.isAttackActive(), "the RedMob stays on its patrol, calm");
        }
        assertTrue(nearest >= 90, "the chain's hero comes no nearer than " + nearest + " px to the RedMob's swept body");
    }
}
