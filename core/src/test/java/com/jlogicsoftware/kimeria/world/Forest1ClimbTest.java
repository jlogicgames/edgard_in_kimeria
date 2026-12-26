package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * forest-1-climb (#484, D72, D103, the author's Option A; reworked under D105 with the snail, #500, D106): the spider climbs to the
 * hero while he must wait, and a snail on the block top makes him jump. An 880 px room (x 6240-7120 since #973: it moved from x 8000
 * into the slot the old hive and spider rooms left empty, and grew 240 px after the lift), seventh in the Rooms list. A 48 px pit (x 6304-6352) and a 32 px ledge beyond it (x 6352-6384, top y 272,
 * #973, D271) open the approach; the falling stone's column (x 6360) is over the ledge; a root hangs from
 * a soil overhang (#1009, x 144-192, y 0-32 of the room) at x 160-176 of the room, from y 32 down to y 192 (D166 review: the snail's 227 px gob splats on it instead of falling on the entrance;
 * the hero walks and jumps under it); one step (since D167 a 64 px one-way step x 6448-6512 at top y 240, a 48 px passage under it,
 * which leaves no room for the second step D166 had at y 224) leads onto a block (x 6528-6672, top y 192); the way to the exit is a running lift (x 6624-6656, its top between y 63 and 128, starting at y 88 on the
 * way down since D169; 68 to 128 from the top with D167, 72 to 144 with D166) beside a shelf (x 6528-6624, top y 80) and, since #973, an exit deck right of the lift (x 6656-7104, top y 112) with two rocks (x 6752, x 6960),
 * a thorn tuft between them (x 6864) and the exit at its far end (x 7072). At its lowest the lift's top is 64 px over the block and
 * its underside 48 px, clear of the spider's leap and the snail; waiting under it is punished at every pause. The snail patrols the block top (x 6576-6592) left of the lift. The spider
 * lives on the floor right of the block (x 6672-6752), climbs the block's right face (x 6672, 112 px) and comes along its top (x
 * 6592-6672). Its pounce on the top reaches x 6544 at most, so the block's left 16 px are out of its reach. Y grows downward.
 * Scripted hero at 60 frames per second.
 */
class Forest1ClimbTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    static final String ROOM = "forest-1-climb";
    private static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-climb"), ROOM_END = ROOM_X + 1184, START_X = ROOM_X + 32, FACE_X = ROOM_X + 432, BLOCK_X = ROOM_X + 288, BLOCK_TOP = 192, FLOOR = 304;
    private static final float VIEW_W = 640, LIFT_X = ROOM_X + 384, LIFT_TOP = 63, LIFT_BOTTOM = 128, EXIT_X = ROOM_X + 1136, PIT_FAR_X = ROOM_X + 736, STONE_X = ROOM_X + 120, SNAIL_X = ROOM_X + 336;
    /**
     * The exit deck (#973, the author's rule that a room grows 2 to 4 s when the added stretch is real work): a solid slab at top y 112 from the lift's right edge to the right wall
     * (x 6656-7104, 16 px thick), two rocks on it (x 6752 and x 6960, 32 px high), a thorn tuft between them (x 6864) and the exit at its far end (x 7072). The scripted hero takes off
     * 30 px before each, by his body's right edge.
     */
    private static final float DECK_TOP = 112, ROCK_A_X = ROOM_X + 512, TUFT_X = ROOM_X + 624, ROCK_B_X = ROOM_X + 720, ROOM_WALL = ROOM_X + 1168;
    /** #1105 (D303): two tufts in one leap 112 px after the second rock, and the two roots ordered for {@code forest-1-route} (no fair floor there) in one leap
     * 112 px after them, the exit 96 px after the roots. */
    private static final float TUFTS_X = ROOM_X + 864, ROOTS_X = ROOM_X + 1008;
    private static final float[] DECK_TAKE_OFFS = {ROCK_A_X - 30, TUFT_X - 30, ROCK_B_X - 30, TUFTS_X - 30, ROOTS_X - 30};
    /** Where the scripted hero waits on the block: under the lift, at the block's left end (out of its reach), and in its reach to bait it. */
    private static final float UNDER_LIFT = ROOM_X + 392, LEFT_END = ROOM_X + 289, BAIT_SPOT = ROOM_X + 320;
    /** Pinned (scripted, 60 fps, pause 0 on the step). */
    static final float BAIT_S = 14.87f, FIREBALL_S = 12.27f, NO_SPIDER_S = 12.27f;
    /**
     * The pause on the step (frames) from which the snail's gob meets him as he lands on the block (D170, D172; accepted by the
     * author on 2026-11-30): 13 of the 31 {@link #PAUSES}. None before it, and none with the assist.
     */
    private static final int FIRST_GOB_PAUSE = 72;
    /** Later pauses (140 to 208 frames, the snail turned away again) from which every surviving plan still reaches the exit. */
    private static final int[] LATER_SAFE_PAUSES = java.util.stream.IntStream.rangeClosed(35, 52).map(i -> 4 * i).toArray();
    /** The gob's death on landing, in frames from the entrance, at each pause from {@link #FIRST_GOB_PAUSE}, the same for every plan. */
    private static final int[] GOB_ON_LANDING_FRAMES = {239, 239, 242, 246, 251, 254, 259, 262, 266, 271, 274, 278, 283};
    /** The fireball route's frames at each pause before {@link #FIRST_GOB_PAUSE}: since D166 he waits for the same lift. */
    private static final int FIREBALL_ROUTE_FRAMES = 736;
    /**
     * The deaths, in frames from the entrance, at each of {@link #PAUSES}, waiting under the lift or walking to it: the spider's
     * bite before {@link #FIRST_GOB_PAUSE} (294 to 358, and up to 479 walking, before D170), the gob on landing from it.
     */
    static final int[] UNDER_LIFT_DEATH_FRAMES = {278, 279, 280, 281, 285, 289, 293, 297, 299, 300, 301, 301, 302, 303, 307, 311, 315, 319,
        239, 239, 242, 246, 251, 254, 259, 262, 266, 271, 274, 278, 283};
    static final int[] WALK_IN_DEATH_FRAMES = UNDER_LIFT_DEATH_FRAMES;
    /** The latest death over the pauses on the step: the room's retry cost (7.98 s before D170, 7.97 s with D167, 6.65 s before D166). */
    static final float RETRY_COST_S = 5.33f;
    /** The deck's tuft walked into (#973): the room's dearest death, pause 0. */
    static final float TUFT_DEATH_S = 10.87f;
    /** Death at the two tufts and at the two roots of #1105 (D303), at once and at the latest of the pauses. */
    static final float TUFTS_DEATH_S = 12.78f, TUFTS_DEATH_LATEST_S = 12.78f, ROOTS_DEATH_S = 13.93f, ROOTS_DEATH_LATEST_S = 13.93f;
    /** The snail's death (a hero who stands at the block's left end on its line) and the stone's (one who stops under it), pause 0. */
    static final float GOB_DEATH_S = 4.22f, STONE_DEATH_S = 1.47f;
    private static final float TOLERANCE = 6 * STEP;
    /** D219: no room takes a mastered hero longer than this, at any start. */
    private static final float MAX_ROOM_S = 20f;
    /** Every pause on the step from 0 to 2 s, 4 frames apart. */
    private static final int[] PAUSES = java.util.stream.IntStream.rangeClosed(0, 30).map(i -> 4 * i).toArray();

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Level room() { return h.room("forest-1", ROOM); }

    private void setLonger(boolean longer) {
        try {
            var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** From {@link #FIRST_GOB_PAUSE} he is hit by the gob as he lands on the block, whatever he meant to do there. */
    private static void assertGobOnLanding(Run r, int pause) {
        assertTrue(r.bitten(), "pause " + pause + ": " + r.why());
        assertEquals("bitten in NOTICE, snail CRAWL", r.why(), "the gob, not the spider, at pause " + pause);
        assertEquals(GOB_ON_LANDING_FRAMES[(pause - FIRST_GOB_PAUSE) / 4], r.frames(), "pause " + pause);
    }
    private static Spider spider(Level l) { return Forest1SpiderTest.spider(l); }
    private static boolean onTopOfTheBlock(Spider s) { return !s.onWall() && s.position.y < BLOCK_TOP; }

    enum Plan { NO_SPIDER, UNDER_LIFT, WALK_IN, BAIT, FIREBALL, LATE_SHOT, STAND_IN_THE_LINE }

    /** Outcome of one scripted run: frames from the entrance, and whether it ended bitten or at the exit. */
    record Run(int frames, boolean bitten, boolean spiderDead, String why) {
        float seconds() { return frames * STEP; }
    }

    /**
     * The scripted hero: up the step onto the block (pausing {@code pause} frames on the step), then {@code plan} on
     * the block, then the lift: stand under it, jump on at its bottom, ride up and walk left along the shelf to the exit.
     */
    /** When set, the scripted hero of {@link #run} is watched for the jumps he makes (D271). */
    private RouteJumps watch;
    /** Whether the falling stone left its rest in the last {@link #run}: the mastered route arms it in the air and is clear of its column. */
    private boolean stoneArmed;
    /** When set, the scripted hero of {@link #run} does not jump the deck's thorn tuft (1), the two tufts (3) or the two roots (4) of #1105: the index in
     * {@link #DECK_TAKE_OFFS}. */
    private int walkInto = -1;

    Run run(Plan plan, int pause) {
        Level l = room();
        Spider s = spider(l);
        if (plan == Plan.NO_SPIDER) s.collidedWithActor(true);
        Escalator lift = l.ground.escalators.get(0);
        com.jlogicsoftware.kimeria.entity.objects.FallingStone stone = (com.jlogicsoftware.kimeria.entity.objects.FallingStone) l.objects.stream()
            .filter(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::isInstance).findFirst().orElseThrow();
        stoneArmed = false;
        com.jlogicsoftware.kimeria.entity.enemy.Snail snail = ScriptedAnswers.snail(l, ROOM_X, ROOM_END);
        boolean snailSwing = false;
        boolean p = false, a = false, c = false, shot = false, committed = false, swung = false, walked = false;
        int paused = 0, back = 0, deckJumped = 0;
        for (int f = 1; f < 60 * 30; f++) {
            held.clear(); pressed.clear();
            Rectangle me = l.player.hitboxBounds();
            float feet = me.y + me.height;
            boolean onBlock = c && l.player.isOnGround() && Math.abs(feet - BLOCK_TOP) < 1.5f;
            boolean riding = l.player.currentEscalator() == lift;
            boolean onDeck = l.player.isOnGround() && Math.abs(feet - DECK_TOP) < 1.5f;
            boolean alive = !s.isDefeated();
            if (!c) {   // the steps: from the floor on to the one-way step, then from its right part on to the block
                boolean onStep = a && l.player.isOnGround() && Math.abs(feet - STEP_TOP) < 1.5f;
                held.add(Input.Keys.D);
                if (onStep && paused < pause) { held.clear(); paused++; }
                else if (!p && me.x + me.width >= PIT_X) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); p = true; }
                else if (p && !a && l.player.isOnGround() && me.x >= JUMP_ON) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); a = true; }
                else if (onStep && me.x >= JUMP_OFF) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); c = true; }
            } else if (riding || onDeck) {   // ride up, step right on to the deck and walk along it to the exit, jumping the rocks and the tuft
                if (onDeck || lift.getY() <= DECK_TOP + 1) {
                    held.add(Input.Keys.D);
                    if (onDeck && deckJumped < DECK_TAKE_OFFS.length && deckJumped != walkInto && me.x + me.width >= DECK_TAKE_OFFS[deckJumped]) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); deckJumped++; }
                }
            } else if (!l.player.isOnGround()) {
                if (me.x < BLOCK_X + 8 || me.x >= LIFT_X + 32) held.add(Input.Keys.D);   // still in the jump onto the block, or in a jump on the deck
            } else if (onBlock && plan == Plan.STAND_IN_THE_LINE) {
                // stands still at the block's left end, on the snail's line: no jump, no swing
            } else if (onBlock && !snail.isDefeated()) {
                // the snail first: jump its gob, finish it with the sword
                snailSwing = ScriptedAnswers.finish(l, snail, snailSwing, held, pressed);
            } else if (onBlock) {
                float spot = UNDER_LIFT;
                boolean board = true;
                if (alive) switch (plan) {
                    case WALK_IN -> { if (!walked && lift.getY() >= LIFT_BOTTOM - 26) walked = true; spot = walked ? UNDER_LIFT : LEFT_END; board = walked; }
                    case BAIT -> {
                        board = false;
                        if (!committed && s.state() == Spider.State.WINDUP) { committed = true; back = 12; }
                        if (back > 0) { held.add(Input.Keys.A); back--; spot = Float.NaN; }
                        else if (s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE) spot = Float.NaN;
                        else if (committed && s.state() == Spider.State.RECOVER) {
                            Rectangle e = s.hitboxBounds();
                            if (e.x - (me.x + me.width) < 8) { if (!swung) { pressed.add(Input.Keys.K); swung = true; } spot = Float.NaN; }
                            else spot = e.x;
                        } else spot = BAIT_SPOT;
                    }
                    case FIREBALL -> {   // walk on to the lift and shoot the moment it tops the block's far edge
                        board = shot;
                        if (onTopOfTheBlock(s) && !shot) { pressed.add(Input.Keys.L); shot = true; spot = Float.NaN; }
                    }
                    case LATE_SHOT -> {   // wait under the lift and shoot only once its leap has begun (turning to it first)
                        board = false;
                        if (s.state() == Spider.State.LEAP && !shot) {
                            if (l.player.facingRight == (s.hitboxBounds().x > me.x)) { pressed.add(Input.Keys.L); shot = true; }
                            else held.add(s.hitboxBounds().x > me.x ? Input.Keys.D : Input.Keys.A);
                        }
                        spot = shot || s.isCommitted() ? Float.NaN : UNDER_LIFT;   // committed, it is shot where the hero stands
                    }
                    default -> { }
                }
                if (!Float.isNaN(spot) && held.isEmpty() && pressed.isEmpty()) {
                    if (Math.abs(me.x - spot) > 2) held.add(me.x < spot ? Input.Keys.D : Input.Keys.A);
                    else if (board && spot == UNDER_LIFT && lift.getY() >= LIFT_BOTTOM - 4) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                }
            }
            l.update(STEP);
            if (watch != null) watch.observe(l.player);
            if (stone.state() != com.jlogicsoftware.kimeria.entity.objects.FallingTrap.State.ARMED) stoneArmed = true;
            if (l.player.isGotHit()) return new Run(f, true, s.isDefeated(), "bitten in " + s.state() + ", snail " + snail.state());
            if (l.atRoomExit()) return new Run(f, false, s.isDefeated(), "exit");
        }
        Rectangle me = l.player.hitboxBounds();
        return new Run(60 * 30, false, s.isDefeated(), "stuck at " + me.x + "," + (me.y + me.height) + " " + s.state());
    }

    @Test void theRoomHoldsTheBlockTheShelfTheLiftTheStepsAndOneSpiderWhoseRouteClimbsTheBlocksFarFace() {
        Level l = room();
        assertEquals(ROOM, l.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), l.ground.bounds());
        assertEquals(START_X, l.player.position.x, 0.01f);
        assertEquals(2, l.objects.stream().filter(o -> o instanceof Enemy<?>).count(), "two monsters, the spider and the snail");
        com.jlogicsoftware.kimeria.entity.enemy.Snail snail = ScriptedAnswers.snail(l, ROOM_X, ROOM_END);
        assertEquals(SNAIL_X, snail.position.x, 0.01f);
        assertEquals(BLOCK_TOP, snail.floorY(), 0.01f, "the snail patrols the block top");
        assertTrue(snail.rangePos() + com.jlogicsoftware.kimeria.entity.enemy.Snail.FRAME_WIDTH <= LIFT_X, "left of the lift's column");
        assertEquals(1, l.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::isInstance).count(), "one falling stone over the approach");
        com.jlogicsoftware.kimeria.entity.objects.FallingStone stone = (com.jlogicsoftware.kimeria.entity.objects.FallingStone) l.objects.stream()
            .filter(com.jlogicsoftware.kimeria.entity.objects.FallingStone.class::isInstance).findFirst().orElseThrow();
        assertEquals(STONE_X, stone.bodyBounds().x, 0.01f, "the stone's column is over the ledge (x 6352-6384)");
        assertTrue(stone.zone().y + stone.zone().height == LEDGE_TOP && stone.zone().x >= PIT_X + 16 - 16, "its zone stands on the ledge, not on the floor");
        assertTrue(l.ground.collisionBlocks.stream().noneMatch(b -> !b.isWall() && b.getY() >= FLOOR && b.getX() < LEDGE_X && b.getX() + b.getWidth() > PIT_X),
            "a 48 px pit: no floor between x 6304 and 6352");
        assertTrue(l.ground.collisionBlocks.stream().anyMatch(b -> b.getX() == LEDGE_X && b.getY() == LEDGE_TOP && b.getWidth() == LEDGE_END - LEDGE_X && b.getHeight() == FLOOR - LEDGE_TOP),
            "a 32 px ledge, 32 px high, beyond it");
        assertEquals(1, l.ground.escalators.size(), "one lift");
        Escalator lift = l.ground.escalators.get(0);
        assertTrue(lift.isVertical && lift.isRunning(), "a running lift (known since forest-1-traps)");
        assertEquals(LIFT_X, lift.getX(), 0.01f);
        Spider.Route r = spider(l).route();
        assertEquals(3, r.legs(), "floor, wall, floor");
        assertFalse(r.isWall(0));
        assertTrue(r.isWall(1));
        assertFalse(r.isWall(2));
        assertEquals(FLOOR, r.line(0), 0.01f);
        assertEquals(FACE_X, r.line(1), 0.01f);
        assertFalse(r.solidRight(1), "it climbs the block's right face, the block on its left");
        assertEquals(BLOCK_TOP, r.line(2), 0.01f);
        assertFalse(r.hasThread(0) || r.hasThread(1), "no thread here: one new ability per room (D103)");
        assertTrue(r.lo(2) - 46 >= BLOCK_X + 16, "its pounce on the block top leaves the block's left 16 px out of reach");
        assertTrue(l.ground.ladders.isEmpty() && l.ground.fallingPlatforms.isEmpty() && l.triggers.isEmpty());
        assertEquals("", l.player.zoneHint(), "no hint for a monster (D100)");
        Vector2 cam = l.player.roomCameraTarget();
        assertTrue(cam.x <= ROOM_X && ROOM_X + 640 <= cam.x + VIEW_W, "from the entrance the first 640 px, the spider's floor and face included, are in view (the deck lies beyond them since #973)");
        l.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals("forest-1-route", l.currentRoomName(), "the route room follows");
    }

    /** The step since D167: one-way, 64 px over the floor and 48 px under the block top. */
    private static final float STEP_X = ROOM_X + 208, STEP_W = 64, STEP_TOP = 240;
    /** The pit (x 8064-8112), the ledge beyond it (x 8112-8144, top y 272) under the stone's column (#973, D271) and the scripted hero's take-offs from them. */
    private static final float PIT_X = ROOM_X + 64, LEDGE_X = ROOM_X + 112, LEDGE_TOP = 272, LEDGE_END = ROOM_X + 144;
    /** The scripted hero's take-offs, by his body's left edge: from the floor on to the step, and from the step on to the block. */
    private static final float JUMP_ON = ROOM_X + 148, JUMP_OFF = ROOM_X + 250;

    /**
     * D167: the step is required. No jump from the floor, standing or running at any frame and at every frame rate the game steps
     * at, lands on the block top (112 px up; the 77 px jump, with a one-way platform's 16 px catch, reaches 93).
     */
    @Sweep
    @Test void noJumpFromTheFloorReachesTheBlock() {
        Level probe = room();
        assertEquals(STEP_TOP, probe.ground.collisionBlocks.stream().filter(b -> b.isPlatform() && b.getX() == STEP_X).findFirst().orElseThrow().getY(), 0f);
        assertEquals(1, probe.ground.collisionBlocks.stream().filter(b -> !b.isPlatform() && b.getY() < LEDGE_TOP && b.getY() > 0 && b.getY() >= BLOCK_TOP).count(),
            "the block is the only solid step up (the ledge of the approach is lower than the step)");
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f, .05f})
            for (float cx = BLOCK_X - 128; cx <= BLOCK_X; cx += 4)   // from the floor beyond the ledge
                for (float jumpAt = 0; jumpAt <= .14f; jumpAt += .07f) {
                    Level l = room();
                    l.objects.clear();
                    l.ground.collisionBlocks.removeIf(b -> b.isPlatform() && b.getX() == STEP_X); // the floor alone under the block
                    stand(l, cx, FLOOR);
                    boolean jumped = false;
                    for (float t = 0; t < 2f; t += dt) {
                        held.clear(); pressed.clear();
                        held.add(Input.Keys.D);
                        if (!jumped && t >= jumpAt) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                        l.update(dt);
                        Rectangle me = l.player.hitboxBounds();
                        assertFalse(l.player.isOnGround() && me.y + me.height <= BLOCK_TOP + 1,
                            "from the floor at " + cx + " (jump " + jumpAt + ", step " + dt + ") up on to " + me);
                    }
                }
    }

    /** Stands the hero still with his body's centre at {@code cx} on a surface whose top is {@code top}. */
    private void stand(Level l, float cx, float top) {
        l.player.position.set(cx - HeroBody.CENTRE, top - HeroBody.FEET);
        l.player.velocity.setZero();
        l.player.setOnGround(true);
        l.player.resetJumpInput();
        held.clear(); pressed.clear();
        l.update(STEP);
    }

    /**
     * D271 (#973): the mastered route asks for nine jumps: over the pit on to the ledge under the stone, the step, the block and on to the lift, then on the
     * exit deck the first rock, the thorn tuft, the second rock, and the two tufts and the two roots of #1105 (one leap each). The snail's gob is jumped on flat floor (a hop is not counted). The tuft is the room's one floor
     * traps; the five jumps of the deck follow each other 80 to 112 px apart (a chain of five, which forest-1 does not ask for).
     */
    @Test void theMasteredRouteMakesNineRequiredJumps() {
        watch = new RouteJumps();
        Run r = run(Plan.BAIT, 0);
        assertFalse(r.bitten(), r.why());
        assertEquals(BAIT_S, r.seconds(), TOLERANCE);
        assertTrue(stoneArmed, "the hero in the air over the ledge arms the stone, and he is clear of its column when it lands");
        Level l = room();
        List<Rectangle> solids = new ArrayList<>();
        for (var b : l.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        List<Rectangle> floorTraps = new ArrayList<>();
        for (var o : l.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap t) floorTraps.add(new Rectangle(t.getX(), t.getY(), t.getWidth(), t.getHeight()));
        assertEquals(5, floorTraps.size(), "the deck's tuft, and the two tufts and the two roots of #1105");
        assertEquals(9, watch.required(solids, floorTraps), "jumps");
        watch = null;
    }

    /** The lift alone, with the spider out of the way: the exit is reached only by riding it from the block and walking the deck. */
    @Test void theLiftRideReachesTheExitOnTheDeck() {
        Run r = run(Plan.NO_SPIDER, 0);
        System.out.println("climb no spider: " + r);
        assertFalse(r.bitten(), r.why());
        assertEquals("exit", r.why());
        assertEquals(NO_SPIDER_S, r.seconds(), TOLERANCE);
    }

    /** Death: a hero who waits under the lift is bitten when the spider comes over the block's far edge and along its top, at every pause. */
    @Test void waitingUnderTheLiftIsBittenAtEveryPause() {
        int[] frames = new int[PAUSES.length];
        for (int i = 0; i < PAUSES.length; i++) {
            Run r = run(Plan.UNDER_LIFT, PAUSES[i]);
            assertTrue(r.bitten(), "pause " + PAUSES[i] + ": " + r.why());
            if (PAUSES[i] < FIRST_GOB_PAUSE) assertTrue(r.why().startsWith("bitten in LEAP"), "the spider's pounce at pause " + PAUSES[i] + ": " + r.why());
            else assertGobOnLanding(r, PAUSES[i]);
            frames[i] = r.frames();
        }
        System.out.println("climb under-lift deaths: " + java.util.Arrays.toString(frames));
        assertArrayEquals(UNDER_LIFT_DEATH_FRAMES, frames);
    }

    /**
     * Death: out of its reach at the block's left end it waits on the face; walking to the lift as it comes down then walks into
     * its reach on the block top, at every pause. The latest of these is the room's retry cost.
     */
    @Test void walkingToTheLiftWhileItHoldsTheBlockTopIsBittenAtEveryPause() {
        int latest = 0;
        int[] frames = new int[PAUSES.length];
        for (int i = 0; i < PAUSES.length; i++) {
            Run r = run(Plan.WALK_IN, PAUSES[i]);
            assertTrue(r.bitten(), "pause " + PAUSES[i] + ": " + r.why());
            frames[i] = r.frames();
            latest = Math.max(latest, r.frames());
        }
        System.out.println("climb walk-in deaths: " + java.util.Arrays.toString(frames));
        assertArrayEquals(WALK_IN_DEATH_FRAMES, frames);
        for (int f : UNDER_LIFT_DEATH_FRAMES) latest = Math.max(latest, f);
        assertEquals(RETRY_COST_S, latest * STEP, TOLERANCE, "the room's retry cost: the latest death");
    }

    /** Survival without a charge: bait its pounce on the block top, step back out of the locked bite, strike in the recovery, ride. */
    @Test void baitItsPounceStepBackAndStrikeThenRideTheLift() {
        for (int pause : PAUSES) {
            Run r = run(Plan.BAIT, pause);
            if (pause >= FIRST_GOB_PAUSE) { assertGobOnLanding(r, pause); continue; }
            assertFalse(r.bitten(), "pause " + pause + ": " + r.why());
            assertTrue(r.spiderDead(), "struck in its recovery");
            assertEquals(BAIT_S, r.seconds(), TOLERANCE, "pause " + pause);
        }
        float slowest = 0;
        for (int pause : LATER_SAFE_PAUSES) {
            Run r = run(Plan.BAIT, pause);
            assertFalse(r.bitten(), "a later pause is safe again, " + pause + ": " + r.why());
            assertTrue(r.spiderDead());
            slowest = Math.max(slowest, r.seconds());
        }
        System.out.println("climb slowest start: " + slowest);
        assertTrue(slowest < MAX_ROOM_S, "D219: the slowest start (the wait for the next lift counts) stays under 20 s: " + slowest);
        assertEquals(run(Plan.BAIT, 0).frames(), run(Plan.BAIT, 0).frames(), "a retry plays the same (D7)");
    }

    /** With the assist (the warnings of before D170) the bait route still lives at every one of the pauses. */
    @Test void withTheAssistTheBaitRouteLivesAtEveryPause() {
        setLonger(true);
        for (int pause : PAUSES) {
            Run r = run(Plan.BAIT, pause);
            assertFalse(r.bitten(), "pause " + pause + ": " + r.why());
            assertEquals(BAIT_S, r.seconds(), TOLERANCE, "pause " + pause);
        }
        setLonger(false);
    }

    /** Survival with one charge: shoot it the moment it tops the block's far edge, then ride. */
    @Test void aShotAsItTopsTheBlockKillsItThenRideTheLift() {
        for (int pause : PAUSES) {
            Run r = run(Plan.FIREBALL, pause);
            if (pause >= FIRST_GOB_PAUSE) { assertGobOnLanding(r, pause); continue; }
            assertFalse(r.bitten(), "pause " + pause + ": " + r.why());
            assertTrue(r.spiderDead());
            assertEquals(FIREBALL_ROUTE_FRAMES, r.frames(), "pause " + pause);
        }
        for (int pause : LATER_SAFE_PAUSES) {
            Run r = run(Plan.FIREBALL, pause);
            assertFalse(r.bitten(), "a later pause is safe again, " + pause + ": " + r.why());
            assertTrue(r.spiderDead());
        }
        assertEquals(FIREBALL_S, run(Plan.FIREBALL, 0).seconds(), TOLERANCE, "pause 0");
    }

    /** A shot is never too late while it is on the block top: fired once its leap has begun, it still kills it before the bite (D102's tie rule). */
    @Test void evenAShotFiredDuringItsLeapWins() {
        for (int pause : PAUSES) {
            Run r = run(Plan.LATE_SHOT, pause);
            if (pause >= FIRST_GOB_PAUSE) { assertGobOnLanding(r, pause); continue; }
            assertFalse(r.bitten(), "pause " + pause + ": " + r.why());
            assertTrue(r.spiderDead());
        }
        for (int pause : LATER_SAFE_PAUSES) {
            Run r = run(Plan.LATE_SHOT, pause);
            assertFalse(r.bitten(), "a later pause is safe again, " + pause + ": " + r.why());
            assertTrue(r.spiderDead());
        }
    }

    /**
     * Lift clearance: a hero riding the lift draws the spider along the block top to the point under him, so it waits under the
     * lift's column while the lift runs. Over two full cycles the spider stays on the block top where it stands, is never moved,
     * crushed or stopped by the lift, never overlaps it, and never reaches the hero. (Waiting, it dithers by up to two chase steps
     * about its target, about 2.8 px, with the same rhythm wherever the lift is: that is the chase, not the lift.)
     */
    @Test void aSpiderWaitingUnderTheRunningLiftIsNeverTouchedByIt() {
        Level l = room();
        Spider s = spider(l);
        Escalator lift = l.ground.escalators.get(0);
        while (lift.getY() < LIFT_BOTTOM - 1) l.update(STEP);   // the lift at its lowest: put the hero on it
        l.player.position.set(LIFT_X + 16 - HeroBody.CENTRE, lift.getY() - 48);
        l.player.velocity.setZero();
        held.clear(); pressed.clear();
        int frames = 0;
        while (!(onTopOfTheBlock(s) && s.state() == Spider.State.CHASE)) { l.update(STEP); assertTrue(++frames < 60 * 10, "it never came up: " + s.state()); }
        for (int i = 0; i < 60; i++) l.update(STEP);   // settle under him
        Rectangle body = s.hitboxBounds(), liftBox = new Rectangle();
        assertTrue(body.x + body.width > LIFT_X && body.x < LIFT_X + 32, "it waits under the lift's column: " + body);
        float x = s.position.x, y = s.position.y, lowestUnderside = 0, highestTop = Float.MAX_VALUE;
        int cycle = (int) Math.ceil(2 * 2 * (LIFT_BOTTOM - LIFT_TOP) / 50f / STEP);   // up and down at 50 px/s, twice
        for (int i = 0; i < cycle; i++) {
            l.update(STEP);
            assertSame(lift, l.player.currentEscalator(), "the hero rides throughout");
            assertFalse(s.isDefeated() || s.isRemoved(), "not crushed");
            // the chase steps 85 px/s about its target, so a waiting spider dithers by under two steps, lift or no lift
            assertEquals(x, s.position.x, 2 * Spider.CHASE_SPEED * STEP, "not pushed sideways");
            assertEquals(y, s.position.y, 0.01f, "not pushed down or up");
            assertEquals(Spider.State.CHASE, s.state(), "it waits; nothing stops or turns it");
            liftBox.set(lift.getX(), lift.getY(), lift.getWidth(), lift.getHeight());
            assertFalse(liftBox.overlaps(s.hitboxBounds()), "the lift never overlaps its body");
            lowestUnderside = Math.max(lowestUnderside, lift.getY() + lift.getHeight());
            highestTop = Math.min(highestTop, lift.getY());
            assertFalse(l.player.isGotHit());
        }
        assertEquals(LIFT_TOP, highestTop, 0.5f, "the lift ran its whole travel: up past the shelf");
        assertEquals(LIFT_BOTTOM + 16, lowestUnderside, 0.5f, "and down to its lowest stop");
        assertTrue(lowestUnderside <= s.hitboxBounds().y, "the lift's lowest underside (y " + lowestUnderside + ") stays above its body (y " + s.hitboxBounds().y + ")");
    }

    /** Death by the snail: a hero who comes up onto the block and stands at its left end, on the snail's line, is hit by the gob. */
    @Test void standingOnTheSnailsLineIsHitByTheGob() {
        Run r = run(Plan.STAND_IN_THE_LINE, 0);
        System.out.println("climb gob death: " + r);
        assertTrue(r.bitten(), r.why());
        assertTrue(r.why().startsWith("bitten in CRAWL"), "the spider never struck; the gob did: " + r.why());
        assertEquals(GOB_DEATH_S, r.seconds(), TOLERANCE, "retry cost of the snail");
    }

    /** Death by the stone: a hero who stops in its column on the approach when the shadow grows. */
    @Test void stoppingUnderTheStoneOnTheApproachIsItsDeath() {
        Level l = room();
        int f = 0;
        boolean jumped = false;
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 10, "never struck");
            held.clear(); pressed.clear();
            Rectangle me = l.player.hitboxBounds();
            if (me.x + 6 < STONE_X) held.add(Input.Keys.D);
            if (!jumped && me.x + me.width >= PIT_X) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }   // over the pit on to the ledge
            l.update(STEP);
        }
        System.out.printf(java.util.Locale.ROOT, "climb stone death: %.2f s%n", f * STEP);
        assertEquals(STONE_DEATH_S, f * STEP, TOLERANCE, "retry cost of the stone");
    }

    /**
     * No soft lock: nothing leads back up from the floor right of the block (it is 112 px high and the lift stands on top of it), so the floor ends in a pit
     * under the deck and a hero who came down there dies walking on, with the spider out of the way, and the room replays.
     */
    @Test void aHeroWhoComesDownBehindTheBlockDiesInThePit() {
        Level l = room();
        spider(l).collidedWithActor(true);
        stand(l, FACE_X + 24, FLOOR);
        int f = 0;
        while (!l.player.isGotHit()) {
            assertTrue(++f < 60 * 10, "stuck behind the block at x " + l.player.hitboxBounds().x);
            held.clear(); pressed.clear();
            held.add(Input.Keys.D);
            l.update(STEP);
        }
        assertTrue(l.player.hitboxBounds().x > PIT_FAR_X - HeroBody.W, "the pit killed him, x " + l.player.hitboxBounds().x);
    }

    /** Death by the deck's tuft (#973): the whole room answered, the lift ridden, and the tuft walked into once it has bristled: the room's dearest retry. */
    @Test void walkingIntoTheDecksTuftIsItsDeath() {
        walkInto = 1;
        Run r = run(Plan.BAIT, 0);
        walkInto = -1;
        System.out.println("climb deck tuft death: " + r);
        assertTrue(r.bitten(), r.why());
        assertEquals(TUFT_DEATH_S, r.seconds(), TOLERANCE, "retry cost of the deck's tuft");
    }

    /** #1105 (D303): a hero who rides up and walks on at the two tufts, or at the two roots, dies there at every pause, with and without the longer-warnings assist. */
    @Test void theNewThornsLeftOutAreNotWalkedThrough() {
        for (int group : new int[]{3, 4})
            for (boolean longer : new boolean[]{false, true}) {
                setLonger(longer);
                walkInto = group;
                for (int pause : PAUSES) assertTrue(run(Plan.BAIT, pause).bitten(), "group " + group + ", pause " + pause + ", longer warnings " + longer);
                walkInto = -1;
            }
        setLonger(false);
    }

    /** What a death at the two tufts and at the two roots of #1105 costs (D105): at once and at the latest of the pauses. */
    @Test void walkingIntoTheNewThornsIsItsDeath() {
        float[][] pinned = {{TUFTS_DEATH_S, TUFTS_DEATH_LATEST_S}, {ROOTS_DEATH_S, ROOTS_DEATH_LATEST_S}};
        for (int i = 0; i < 2; i++) {
            walkInto = 3 + i;
            float first = run(Plan.BAIT, 0).seconds(), latest = 0;
            for (int pause : PAUSES) latest = Math.max(latest, run(Plan.BAIT, pause).seconds());
            walkInto = -1;
            System.out.printf(java.util.Locale.ROOT, "climb new thorns %d death: %.2f s at once, at most %.2f s%n", i, first, latest);
            assertEquals(pinned[i][0], first, TOLERANCE, "at once, group " + i);
            assertEquals(pinned[i][1], latest, TOLERANCE, "at the latest pause, group " + i);
        }
    }

    /** The deck: a solid slab over the block's right face, two rocks, a tuft and the exit at its far end (#973). */
    @Test void theDeckHoldsTwoRocksATuftAndTheExit() {
        Level l = room();
        assertTrue(l.ground.collisionBlocks.stream().anyMatch(b -> !b.isPlatform() && b.getX() == LIFT_X + 32 && b.getY() == DECK_TOP && b.getX() + b.getWidth() == ROOM_WALL),
            "a solid slab from the lift's right edge to the wall, 112 px up");
        for (float rx : new float[]{ROCK_A_X, ROCK_B_X})
            assertTrue(l.ground.collisionBlocks.stream().anyMatch(b -> b.getX() == rx && b.getY() == DECK_TOP - 32 && b.getWidth() == 32 && b.getHeight() == 32), "a 32 px rock at " + rx);
        assertEquals(TUFT_X, ScriptedAnswers.tuft(l).getX(), 0.01f);
        assertEquals(DECK_TOP - 16, ScriptedAnswers.tuft(l).getY(), 0.01f, "on the deck");
        assertTrue(ROCK_A_X + 32 + 80 <= TUFT_X && TUFT_X + 16 + 80 <= ROCK_B_X && ROCK_B_X + 32 + 112 <= TUFTS_X && TUFTS_X + 32 + 112 <= ROOTS_X && ROOTS_X + 32 + 96 <= EXIT_X,
            "80 px of deck between the rocks and the tuft, 112 px before the tufts and the roots of #1105, 96 px before the exit");
        for (float x : new float[]{TUFTS_X, TUFTS_X + 16, ROOTS_X, ROOTS_X + 16})
            assertEquals(1, l.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap t && t.getX() == x && t.getY() + t.getHeight() == DECK_TOP).count(), "a thorn on the deck at " + x);
        assertTrue(l.ground.collisionBlocks.stream().noneMatch(b -> b.isWall() && b.getX() > ROOM_X + 16 && b.getX() < ROOM_WALL), "no wall between the lift and the far wall: the deck is a way, never a trap");
    }

    /** A retry rebuilds it calm on its floor at the block's foot. */
    @Test void aRetryResetsItCalmOnItsFloor() {
        Level l = room();
        Spider s = spider(l);
        float x = s.position.x;
        l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        Spider again = spider(l);
        assertEquals(Spider.State.CRAWL, again.state());
        assertFalse(again.onWall());
        assertEquals(x, again.position.x, 0.01f);
        assertEquals(FLOOR - 16, again.position.y, 0.01f);
    }
}
