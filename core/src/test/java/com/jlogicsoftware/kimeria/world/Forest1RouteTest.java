package com.jlogicsoftware.kimeria.world;

import org.junit.jupiter.api.Nested;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.testsupport.RouteStretch;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest-1 route room (#187, D67): one lever drives a ladder and a lift in opposite states. The lift is the
 * mandatory way to the checkpoint ledge and runs from the start; pulling the lever stops it and lowers the ladder to
 * the optional ledge that holds a fireball refill. Ordinary keyboard input drives the hero through the real shipped
 * map. Times are author (mastered) measurements of a scripted hero, not novice playtests. Recipe: docs/ROOMS.md.
 *
 * <p>Y grows downward: the floor top is y 320, the slab 112 px high has its top at y 208, the one-shot step y 168, the refill pad y 128 and the lift runs between
 * y 304 (bottom) and y 176 (top); the exit ledge's top is y 144, 32 px above the lift's top. Everything below is a map coordinate (see SHIFT).
 */
class Forest1RouteTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /**
     * #973 (D271): a 352 px stretch of three 32 px steps and a thorn tuft lies between the bat and the
     * lift. The numbers below are written as they were measured (room 2 at x 1280); {@link #SHIFT} is what the move added to everything left of the stretch
     * and {@link #SHIFT_R} what it added to the lift, the exit ledge and the exit on the other side of it.
     */
    private static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-route"), STRETCH = 352, SHIFT = ROOM_X - 1280, SHIFT_R = SHIFT + STRETCH, ROOM_END = ROOM_X + 832 + STRETCH, START_X = ROOM_X + 8, FLOOR = 304;
    /** The stretch (room x + 640): step 1 (x 688-736, top 272), step 2 (736-880, top 240) with the tuft in its middle (800-816: 64 px of level floor each side), step 3 (880-928, top 208). */
    private static final float STEP1_X = ROOM_X + 688, STEP2_X = ROOM_X + 736, STEP3_X = ROOM_X + 912, STEP3_END = ROOM_X + 960, TUFT_X = ROOM_X + 832, STEP3_TOP = 208, PIT_START = STEP3_END;
    private static final float LEVER_X = 1440 + SHIFT, LADDER_X = 1536 + SHIFT, SLAB_X = 1552 + SHIFT, SLAB_END = 1632 + SHIFT, SLAB_TOP = 192;
    /** The one-shot step (a falling platform, y 168) and the refill pad above it (x 1696-1744, top y 128, refill at x 1712; old numbers). */
    private static final float STEP_X = 1648 + SHIFT, STEP_END = 1680 + SHIFT, STEP_TOP = 152, PAD_X = 1696 + SHIFT, PAD_END = 1744 + SHIFT, PAD_TOP = 112, REFILL_X = 1712 + SHIFT;
    private static final float LIFT_X = 1936 + SHIFT_R, LIFT_RIGHT = 1968 + SHIFT_R, BOTTOM = 288, TOP = 160, LEDGE_X = 1968 + SHIFT_R, LEDGE_TOP = 128, CHECKPOINT_X = 2048 + SHIFT_R;
    /** The bat's beat (x of the body; the part that hurts is x + 3 .. x + 13): 1856 to 1904 (old numbers). */
    private static final float BAT_X = 1856 + SHIFT, BAT_END = 1904 + SHIFT;
    /** The snail under the slab and the stump that ends its line to the right (#500). */
    private static final float SNAIL_X = 1576 + SHIFT, STUMP_X = 1600 + SHIFT;
    /** The budget for a mastered route (D19, ROOMS.md "Replay budget"): about 20 s. */
    private static final float BUDGET = 20f;
    /** The required route, sword only: the room card's beat time (D105). */
    static final float REQUIRED_S = 13.27f;
    /**
     * #484: the death on the detour, from the entrance. Since D170 (accepted by the author on 2026-11-30) a hero walking on along the
     * slab is bitten before its middle; with the assist, as before D170, he gets there and is bitten once he stops.
     */
    private static final float SLAB_WALK_DEATH_S = 3.57f, ASSIST_MID_SLAB_DEATH_S = 5.50f;
    /** D170: a hero walking on along the slab lives by stepping back this long from each wind-up (9 frames or more do; measured). */
    private static final int SLAB_STEP_BACK_FRAMES = 12;
    /**
     * Since D166 a running jump from the slab's end flies over the 32 px step, so the scripted hero takes off from about here
     * (his body's right edge) and comes down on the step's left half, from where the next running jump comes down on the pad.
     */
    private static final float STEP_TAKE_OFF = SLAB_END - 68;
    /** The scripted rider hops onto the exit ledge once the lift is this high (the ledge is 32 px above its top, a jump is about 77 px). */
    private static final float RIDE_JUMP_Y = 179;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;
    private RangedStock stock;
    /** True while the scripted rider spends a fireball on the bat when it has one (the optional shortcut); false means sword or hop only. */
    private boolean shootTheBat;
    private boolean actionWasDown;

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }

    /** The whole level from a restart, with no charges (the required route needs none), standing at the route room's entrance. */
    private Level room() {
        stock = new RangedStock();
        stock.restore(0);
        Level level = new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new, stock);
        level.enterNextRoom(player()); // forest-1-mob (#375) -> forest-1-deadfall (#363)
        level.enterNextRoom(player()); // -> forest-1-escalators
        level.enterNextRoom(player()); // -> forest-1-traps
        level.enterNextRoom(player()); // -> forest-1-lever (#418)
        level.enterNextRoom(player()); // -> forest-1-spider (#484)
        level.enterNextRoom(player()); // -> forest-1-bramble (#364)
        level.enterNextRoom(player()); // -> forest-1-climb (#484)
        level.enterNextRoom(player()); // -> forest-1-route
        theBat = level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElseThrow();
        return level;
    }

    /** When set, the scripted hero's jumps are counted by D271's rule (the jumps test below). */
    private RouteJumps watch;

    private void frame(Level level) { hopTheStump(level); crossTheStretch(level); level.update(STEP); pressed.clear(); if (watch != null) watch.observe(level.player); }

    /** The scripted hero walking right takes the stretch's three steps and its tuft (#973); it is {@link RouteStretch}'s, one script for every route test. */
    private void crossTheStretch(Level level) {
        if (!held.contains(Input.Keys.D) || held.contains(Input.Keys.A)) return;
        if (RouteStretch.back(level.player.hitboxBounds(), level.player.isOnGround())) { held.remove(Input.Keys.D); held.add(Input.Keys.A); return; }
        if (RouteStretch.jump(level.player.hitboxBounds(), level.player.isOnGround())) jump();
    }

    /** The scripted hero hops the 16 px stump (x 1600-1616, #500) that ends the snail's line, walking either way along the floor. */
    private void hopTheStump(Level level) {
        if (!level.player.isOnGround() || feet(level) < FLOOR - 1) return;
        Rectangle b = level.player.hitboxBounds();
        boolean right = held.contains(Input.Keys.D) && !held.contains(Input.Keys.A), left = held.contains(Input.Keys.A) && !held.contains(Input.Keys.D);
        if ((right && b.x + b.width >= STUMP_X - 6 && b.x + b.width <= STUMP_X)
            || (left && b.x <= STUMP_X + 16 + 6 && b.x >= STUMP_X + 16)) jump();
    }
    private void settle(Level level, int frames) { for (int i = 0; i < frames; i++) frame(level); }
    private Ladder ladder(Level level) { return level.ground.ladders.get(0); }
    private Escalator lift(Level level) { return level.ground.escalators.get(0); }
    private Lever lever(Level level) { return level.objects.stream().filter(Lever.class::isInstance).map(Lever.class::cast).findFirst().orElseThrow(); }
    private float feet(Level level) { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }
    private float centerX(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2; }
    private boolean riding(Level level) { return level.player.currentEscalator() == lift(level); }
    /** Since #104 the route room ends at a RoomExit (the checkpoint moved to the guard room), at the x the checkpoint used to stand at. */
    private boolean won(Level level) { return level.atRoomExit(); }
    private void alive(Level level) { assertFalse(level.player.isGotHit(), "died at " + level.player.position); }
    private boolean refillGone(Level level) { return level.objects.stream().noneMatch(o -> o instanceof FireballRefill && !o.isRemoved()); }
    private void jump() { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
    private Bat theBat;
    /** The room's bat, remembered at load because a slain bat leaves the object list. */
    private Bat bat(Level level) { return level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElse(theBat); }
    /** Geometry sweeps teleport the hero all over the floor; the bat and the snail have their own tests. */
    private void withoutTheBat(Level level) { level.objects.removeIf(o -> o instanceof Bat || o instanceof Snail || o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap); }
    private Snail snail(Level level) { return ScriptedAnswers.snail(level, ROOM_X, ROOM_END); }

    /**
     * The snail under the slab (#500, D106), answered as the scripted (mastered) hero does: walk at it, jump its gob, finish it with
     * the sword. Every route of this room starts with it, since it fires along the floor the lever stands on. Returns the frames used.
     */
    private int finishTheSnail(Level level) {
        Snail s = snail(level);
        int frames = 0;
        boolean swinging = false;
        while (s != null && !s.isDefeated()) {
            held.clear();
            swinging = ScriptedAnswers.finish(level, s, ScriptedAnswers.WALK_SWING_GAP, swinging, held, pressed);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 20, "the snail was never finished: " + s.state() + " at " + level.player.position);
        }
        held.clear();
        return frames;
    }
    private Level roomWithoutTheBat() { Level level = room(); withoutTheBat(level); return level; }

    /** A live enemy on the hero's row, ahead of him and closer than {@code within} px (body to body). */
    private boolean enemyAhead(Level level, float within) {
        Rectangle me = level.player.hitboxBounds();
        for (var o : level.objects) if (o instanceof Enemy<?> e && !e.isDefeated()) {
            Rectangle en = e.hitboxBounds();
            if (level.player.isOnGround() && en.x >= me.x && en.x - (me.x + me.width) < within && en.y < me.y + me.height && en.y + en.height > me.y) return true;
        }
        return false;
    }

    /** A fresh Up, as the hint teaches (D126). */
    private int operate(Level level) {
        held.clear(); frame(level); held.add(Input.Keys.W); frame(level); // Up alone interacts (D126)
        held.clear(); frame(level);
        return 3;
    }

    /** The snail first (it fires along the lever's floor), then to the lever. */
    private int walkToLever(Level level) { return finishTheSnail(level) + walkToLeverPastTheSnail(level); }

    /** To the lever without stopping for the snail: a pull takes three frames, too short for its wind-up. */
    private int walkToLeverPastTheSnail(Level level) {
        int frames = 0;
        while (!level.player.canInteract()) {
            held.clear(); held.add(centerX(level) > LEVER_X + 8 ? Input.Keys.A : Input.Keys.D);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 30, "lever never came into reach at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** From the third step's far edge over the pit onto the lift, wherever it is in its travel. */
    private void boardTheLift(Level level) {
        if (!riding(level) && level.player.isOnGround() && Math.abs(feet(level) - STEP3_TOP) < 1 && bodyRight(level) >= STEP3_END - 4) jump();
    }

    /** From the lever (or anywhere on the floor): to the exit ledge by the lift, with ordinary keys; the lever is not touched. */
    private int rideToCheckpoint(Level level) {
        int frames = 0, lastShot = -99;
        actionWasDown = false;
        while (!won(level)) {
            held.clear(); held.add(Input.Keys.D);
            boolean shooting = shootTheBat && stock.count() > 0 && enemyAhead(level, 160);
            if (shooting) {
                held.remove(Input.Keys.D); // stand and shoot; the fireball flies on the hero's row
                if (frames - lastShot > 45) { pressed.add(Input.Keys.L); lastShot = frames; }
            }
            boolean melee = !shooting && enemyAhead(level, 18);
            if (melee && !actionWasDown) pressed.add(Input.Keys.K);
            actionWasDown = melee;
            boardTheLift(level);
            if (riding(level) && lift(level).getY() <= RIDE_JUMP_Y && level.player.isOnGround()) jump(); // up onto the ledge, 16 px above the lift's top
            frame(level); alive(level);
            assertTrue(++frames < 60 * 40, "checkpoint unreachable from " + level.player.position + " lift y=" + lift(level).getY());
        }
        held.clear();
        return frames;
    }

    /** The mandatory route from a standing start at the entrance: walk, ride, walk. */
    private int mandatory(Level level) { return finishTheSnail(level) + rideToCheckpoint(level); }

    /** Walks Right until the body is over the ladder's rungs. */
    private int walkToLadder(Level level) {
        int frames = 0;
        while (centerX(level) < LADDER_X + 2 || centerX(level) > LADDER_X + 14) {
            held.clear(); held.add(centerX(level) < LADDER_X + 2 ? Input.Keys.D : Input.Keys.A);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 20, "ladder unreachable from " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** Holds Up until the hero stands on the ledge slab. */
    private int climb(Level level) {
        int frames = 0;
        boolean grabbed = false;
        while (!(grabbed && !level.player.onLadder() && feet(level) <= SLAB_TOP + 1)) {
            held.clear(); held.add(Input.Keys.W);
            frame(level); alive(level); // the slab is the spider's (#484): the climb onto it must not be bitten
            grabbed |= level.player.onLadder();
            assertTrue(++frames < 60 * 20, "climb stuck at " + level.player.position + " ladderY=" + ladder(level).getY());
        }
        held.clear(); frame(level);
        return frames;
    }

    /**
     * From the slab: walk right, jump onto the one-shot step past the slab's end and at once on to the pad, take the refill, walk off the
     * pad's right end and drop to the floor. Returns the frames used.
     */
    private int takeTheRefillAndDrop(Level level) {
        int frames = 0;
        slabWindUps = 0;
        var watched = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::cast).findFirst().orElse(null);
        var before = watched == null ? null : watched.state();
        while (!(refillGone(level) && feet(level) > FLOOR - 2)) {
            held.clear(); // after the refill the hero leaves the pad on its left side, away from the bat's beat
            boolean pastIt = centerX(level) > REFILL_X + 8 && feet(level) <= STEP_TOP + 1; // over or beyond it, up by the pad: steer back
            held.add(refillGone(level) || pastIt ? Input.Keys.A : Input.Keys.D);
            boolean ground = level.player.isOnGround();
            if (ground && Math.abs(feet(level) - SLAB_TOP) < 2 && bodyRight(level) >= STEP_TAKE_OFF && !refillGone(level)) jump();
            if (ground && Math.abs(feet(level) - STEP_TOP) < 2 && !refillGone(level)) jump();
            frame(level); alive(level);
            if (watched != null) {
                if (watched.state() == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.WINDUP && before != watched.state()) slabWindUps++;
                before = watched.state();
            }
            assertTrue(++frames < 60 * 20, "refill route stuck at " + level.player.position);
        }
        held.clear(); frame(level);
        return frames;
    }

    /** How many times the slab's spider began a wind-up during the last {@link #takeTheRefillAndDrop} (#497). */
    private int slabWindUps;

    private float bodyRight(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width; }
    private FallingPlatform step(Level level) { return level.ground.fallingPlatforms.get(0); }

    /** The optional detour from a standing start: lever, ladder, refill, back to the lever, lever again; the hero ends by the lever with the lift running. */
    private int detour(Level level) {
        int frames = walkToLeverPastTheSnail(level);
        frames += operate(level);
        frames += finishTheSnail(level);   // on to the snail while the ladder comes down, then back to the ladder
        assertTrue(ladder(level).isLowered() && !lift(level).isSwitchedOn());
        frames += walkToLadder(level);
        frames += climb(level);
        frames += takeTheRefillAndDrop(level);
        frames += walkToLever(level);
        frames += operate(level);
        assertTrue(!ladder(level).isLowered() && lift(level).isSwitchedOn());
        return frames;
    }

    /** From wherever the hero stands (floor, slab or ladder foot) to the checkpoint, flipping the lever back if the lift is stopped. */
    private int recover(Level level) {
        int frames = 0;
        if (level.player.onLadder() || feet(level) < FLOOR - 2) {
            // On the ledge (or its ladder): walk back left off the slab, over the ladder's side. Since D170 walking on to the
            // right along the slab is bitten without the assist (walkingOnAlongTheSlab..., below).
            while (feet(level) < FLOOR - 2 || level.player.onLadder()) {
                held.clear(); held.add(level.player.onLadder() ? Input.Keys.S : Input.Keys.A);
                frame(level); alive(level);
                assertTrue(++frames < 60 * 20, "cannot leave the ledge from " + level.player.position);
            }
            held.clear(); settle(level, 5);
        }
        frames += walkToLever(level);
        if (!lift(level).isSwitchedOn()) frames += operate(level);
        assertTrue(lift(level).isSwitchedOn());
        return frames + rideToCheckpoint(level);
    }

    // ---- census and links ----

    @Test void theRoomOffersOneLeverOneRaisedLadderOneRunningLiftAndOneRefillAndNothingElse() {
        Level level = room();
        assertEquals("forest-1-route", level.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), level.ground.bounds());
        assertEquals(1, level.triggers.size());
        assertEquals(1, level.objects.stream().filter(Lever.class::isInstance).count());
        assertEquals(1, level.ground.ladders.size());
        assertEquals(1, level.ground.escalators.size());
        assertEquals(1, level.objects.stream().filter(FireballRefill.class::isInstance).count());
        assertEquals(1, level.ground.fallingPlatforms.size(), "exactly one one-shot object: the step to the refill pad");
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.Wall));
        assertEquals(3, level.objects.stream().filter(o -> o instanceof Enemy<?>).count(), "three monsters: the snail under the slab (#500), the spider on it (#484) and the bat");
        assertEquals(SNAIL_X, snail(level).position.x, 0.01f);
        assertEquals(SNAIL_X, snail(level).rangeNeg(), 0.01f, "it does not patrol: it turns in place");
        assertEquals(SNAIL_X, snail(level).rangePos(), 0.01f);
        assertEquals(1, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance).count());
        assertEquals(1, level.objects.stream().filter(Bat.class::isInstance).count());
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.LethalHazard), "no hazards in the route room but the stretch's thorn tuft");
        var tufts = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ThornTrap.class::isInstance).map(com.jlogicsoftware.kimeria.entity.objects.ThornTrap.class::cast).toList();
        assertEquals(1, tufts.size(), "one thorn tuft (#973): the stretch's, on step 2");
        assertEquals(TUFT_X, tufts.get(0).getX(), 0.01f);
        assertEquals(STEP2_X, STEP3_X - 176, 0.01f, "step 2 is 176 px wide: the tuft's 64 px either side lie on it");
        assertEquals(0, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.environment.Checkpoint.class::isInstance).count(), "the level checkpoint moved to the guard room (#104)");
        // Authored state: the ladder is raised, the lift runs from the bottom, the lever shows "down".
        assertFalse(ladder(level).isLowered());
        assertTrue(lift(level).isRunning());
        assertTrue(lift(level).isVertical);
        assertEquals(BOTTOM, lift(level).getY(), 0.01f, "the lift starts at its bottom and first rises (#973: that sets when it is next at the floor)");
        assertEquals(LIFT_X, lift(level).getX(), 0.01f);
        assertFalse(lever(level).isUp());
        assertEquals(LADDER_X, ladder(level).getX(), 0.01f);
        assertEquals(80, ladder(level).topY(), 0.01f);
        assertFalse(step(level).isFalling());
        assertEquals(STEP_X, step(level).getX(), 0.01f);
        assertEquals(STEP_TOP, step(level).getY(), 0.01f);
        assertEquals(FallingPlatform.Skin.LOG, step(level).skin(), "the same look as every falling platform: the rotten log");
        assertEquals(192, ladder(level).bottomY(), 0.01f, "raised: its foot hangs 112 px above the floor");
        FireballRefill refill = level.objects.stream().filter(FireballRefill.class::isInstance).map(FireballRefill.class::cast).findFirst().orElseThrow();
        assertEquals(REFILL_X, refill.getX(), 0.01f);
        assertEquals(PAD_TOP, refill.getY() + refill.getHeight(), 0.01f, "the refill sits on the pad");
        assertEquals(START_X, level.player.position.x, 0.01f);
    }

    @Test void theMapKeepsNoHintsAndTheRoomExitStandsOnTheExitLedgeAtTheOldCheckpointsX() {
        Level level = room();
        // The RoomExit is the rectangle x 2048-2096, y 112-144 (D67: the old checkpoint's x, now the way into the guard room, #104).
        level.player.position.set(CHECKPOINT_X - 24 - 12, LEDGE_TOP - 48);
        settle(level, 10);
        assertFalse(level.atRoomExit(), "12 px short of the exit rectangle's left edge");
        assertTrue(feet(level) <= LEDGE_TOP + 1, "standing on the ledge top: " + level.player.position);
        level.player.position.set(CHECKPOINT_X - 24 + 4, LEDGE_TOP - 48);
        settle(level, 10);
        assertTrue(level.atRoomExit(), "inside the exit rectangle on the ledge");
        assertTrue(CHECKPOINT_X - LEDGE_X >= 64, "the exit is well in from the ledge edge");
        assertEquals("", level.player.zoneHint());
    }

    @Test void oneLeverDrivesTheLadderAndTheLiftInOppositeStatesAndShowsIt() {
        Level level = room();
        walkToLever(level);
        for (int pull = 1; pull <= 5; pull++) {
            operate(level);
            boolean odd = pull % 2 == 1;
            assertEquals(odd, ladder(level).isLowered(), "pull " + pull + ": the ladder follows the lever");
            assertEquals(!odd, lift(level).isSwitchedOn(), "pull " + pull + ": the lift is the opposite");
            assertEquals(odd, lever(level).isUp(), "the lever shows the ladder");
            settle(level, 60);
        }
        // The lowered ladder reaches the floor from the ledge's top (about 0.7 s at 160 px/s).
        assertTrue(ladder(level).isLowered());
        settle(level, 60);
        assertEquals(SLAB_TOP, ladder(level).topY(), 0.01f);
        assertEquals(FLOOR, ladder(level).bottomY(), 0.01f);
    }

    @Test void theLeverIsOnlyEverInReachOnTheFloorFarFromTheLadderAndTheLift() {
        for (boolean lowered : new boolean[]{false, true}) {
            Level level = leverRoom(lowered);
            for (float x = ROOM_X + 24; x < CHECKPOINT_X - 24; x += 4) {
                for (float y : new float[]{256, SLAB_TOP - 48, LEDGE_TOP - 48}) {
                    if (x + 8 > LEDGE_X && y + 48 > LEDGE_TOP) continue; // that start would be inside the exit ledge's block
                    level.player.position.set(x - 24, y);
                    settle(level, 2);
                    if (level.player.isGotHit()) { // a dead hero proves nothing: only the pit may kill him, and the next probe gets a fresh room
                        assertTrue(bodyRight(level) > PIT_START && level.player.hitboxBounds().x < LEDGE_X, "died outside the pit at " + level.player.position);
                        level = leverRoom(lowered);
                        continue;
                    }
                    if (level.player.canInteract()) {
                        assertTrue(feet(level) > FLOOR - 4, "the lever is only in reach standing on the floor: x=" + x + " y=" + y);
                        assertTrue(Math.abs(centerX(level) - LEVER_X) < 40 && Math.abs(centerX(level) - LADDER_X) > 48, "x=" + x);
                    }
                }
            }
        }
    }

    /** The geometry alone (the spider would kill the hero), the ladder raised or lowered by the lever. */
    private Level leverRoom(boolean lowered) {
        held.clear(); pressed.clear();
        Level level = geometryRoom();
        if (lowered) { walkToLever(level); operate(level); settle(level, 60); }
        assertEquals(lowered, ladder(level).isLowered());
        return level;
    }

    // ---- the optional route is closed without the lever ----

    @Test void withTheLadderRaisedNeitherWalkingNorJumpingNorTheLiftReachesTheRefillLedge() {
        Level level = geometryRoom();
        for (float x = ROOM_X + 24; x <= PIT_START - 8; x += 8) { // past PIT_START there is no floor to start on
            if (level.player.isGotHit()) level = geometryRoom(); // a run that ended in the pit leaves a dead hero, who proves nothing
            level.player.position.set(x - 24, 256);
            for (int i = 0; i < 60 * 2; i++) {
                held.clear(); held.add(Input.Keys.D); held.add(Input.Keys.W);
                if (i % 30 == 0) jump();
                frame(level);
                if (level.player.getState() == Player.State.DISAPPEARING) break;
                assertFalse(refillGone(level), "refill collected without the lever from x=" + x);
                assertFalse(centerX(level) > SLAB_X && centerX(level) < PAD_END && feet(level) <= SLAB_TOP + 4,
                    "hero got onto the refill ledge unaided from x=" + x + " at " + level.player.position);
            }
        }
    }

    private Level geometryRoom() {
        Level level = roomWithoutTheBat();
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance); // the geometry alone, as the pad checks below (#497); a stomp on the dropping spider is not geometry
        return level;
    }

    @Test void theLiftNeverCarriesTheHeroToTheRefillLedgeEitherWayRound() {
        // From the lift's top the ledge is 192 px away and 32 px lower; from the exit ledge 224 px away at the same height.
        for (float fromX : new float[]{LIFT_X + 4, LIFT_RIGHT + 8, LEDGE_X + 16}) {
            for (float topY : new float[]{TOP, LEDGE_TOP}) {
                Level level = roomWithoutTheBat();
                level.player.position.set(fromX - 24, topY - 48);
                settle(level, 3);
                for (int i = 0; i < 60 * 3; i++) {
                    held.clear(); held.add(Input.Keys.A);
                    if (i % 20 == 0) jump();
                    frame(level);
                    assertFalse(centerX(level) > SLAB_X - 16 && centerX(level) < PAD_END + 16 && feet(level) <= SLAB_TOP + 4,
                        "the hero crossed to the refill ledge from " + fromX + "," + topY);
                    assertFalse(refillGone(level));
                }
            }
        }
    }

    /**
     * The starts are on the floor, which ends at the pit. It says nothing about the third step: from there a lift stopped with its top at y 201 or
     * higher on screen can be boarded and leads to the exit without the lever (so since #973 added the steps).
     */
    @Sweep
    @Test void withTheLiftStoppedAtAnyHeightTheFloorDoesNotLeadToTheExitLedgeWithoutTheLever() {
        for (int step = 0; step <= 52; step++) {
            float delay = step * 0.1f;
            Level level = roomWithTheLiftStoppedAfter(delay);
            float stopped = lift(level).getY();
            assertTrue(stopped >= TOP - 1 && stopped <= BOTTOM + 1);
            for (float x = ROOM_X + 24; x <= PIT_START - 8; x += 12) {
                if (level.player.isGotHit()) level = roomWithTheLiftStoppedAfter(delay); // the same lift height, a living hero
                assertEquals(stopped, lift(level).getY(), 0.01f);
                level.player.position.set(x - 24, 256);
                for (int i = 0; i < 60 * 2; i++) {
                    held.clear(); held.add(Input.Keys.D);
                    if (i % 30 == 0) jump();
                    frame(level);
                    assertFalse(won(level), "stopped lift at y=" + stopped + ": the exit was reached without the lever from x=" + x);
                    assertFalse(centerX(level) >= LEDGE_X && feet(level) <= LEDGE_TOP + 4, "up on the exit ledge unaided, lift y=" + stopped + " x=" + x);
                }
            }
        }
    }

    private Level roomWithTheLiftStoppedAfter(float delay) {
        held.clear(); pressed.clear();
        Level level = roomWithoutTheBat();
        walkToLever(level);
        settle(level, Math.round(delay * 60));
        operate(level); // stops the lift wherever it is
        assertFalse(lift(level).isSwitchedOn());
        settle(level, 60);
        return level;
    }

    /**
     * No soft lock: with the lift stopped, nothing leads back up from below the third step (96 px) to the lever, so the floor ends there in a pit.
     * A hero who walks off the step with the lift stopped high misses it and dies; with the lift stopped low he lands on it, and stepping back off
     * it is the same death.
     */
    @Test void aHeroWhoStepsOffWithTheLiftStoppedDiesInThePit() {
        for (boolean low : new boolean[]{false, true}) {
            held.clear(); pressed.clear();
            Level level = roomWithoutTheBat();
            walkToLever(level);
            for (int i = 0; low ? lift(level).getY() < BOTTOM - 4 : lift(level).getY() > TOP + 16; i++) { frame(level); assertTrue(i < 60 * 10, "the lift never got there"); }
            operate(level);
            level.player.position.set(STEP3_END - 40, STEP3_TOP - 48);
            boolean onTheLift = false;
            for (int i = 0; !level.player.isGotHit(); i++) {
                assertTrue(i < 60 * 10, "stuck before the lift at " + level.player.position);
                onTheLift |= riding(level);
                held.clear(); held.add(onTheLift ? Input.Keys.A : Input.Keys.D);
                level.update(STEP); pressed.clear();
            }
            assertEquals(low, onTheLift, "lands on the lift only when it is low");
            assertTrue(centerX(level) > STEP3_END && centerX(level) < LEDGE_X && feet(level) > FLOOR, "died in the pit: " + level.player.position);
        }
    }

    // ---- the required route ----

    @Test void theRequiredRouteReachesTheCheckpointWithZeroChargesInUnderTwentySecondsAndNeverTouchesTheLever() {
        Level level = room();
        int frames = mandatory(level);
        float seconds = frames * STEP;
        System.out.printf(Locale.ROOT, "forest-1 route room required (sword only): %.2f s%n", seconds);
        assertTrue(won(level));
        assertEquals(0, stock.count(), "no charges used or needed");
        assertTrue(level.objects.stream().noneMatch(Fireball.class::isInstance));
        assertTrue(lift(level).isSwitchedOn() && !ladder(level).isLowered(), "the lever was never touched");
        assertTrue(bat(level).isDefeated(), "the scripted hero beat the bat with the sword, no fireball");
        assertTrue(snail(level).isDefeated(), "and the snail under the slab (#500)");
        assertTrue(seconds <= 14f, "required route " + seconds + " s: the measured value plus the lift's schedule, well inside the 20 s budget");
        assertEquals(REQUIRED_S, seconds, 0.1f, "the required route (D105's beat time), pinned within 0.1 s");
    }

    /**
     * D271 (#973): the mastered route asks for jumps, counted by {@link RouteJumps}: the 16 px stump, the floor onto step 2, the tuft onto step 3, step 3 over the pit onto the lift and the lift onto the ledge.
     */
    @Test void theMasteredRouteMakesTheCountedRequiredJumps() {
        watch = new RouteJumps();
        Level level = room();
        int frames = mandatory(level);
        assertEquals(REQUIRED_S, frames * STEP, 0.1f, "the same route as the beat time");
        java.util.List<Rectangle> solids = new java.util.ArrayList<>(), floorTraps = new java.util.ArrayList<>();
        for (var b : level.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        for (var o : level.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.objects.ThornTrap t) floorTraps.add(new Rectangle(t.getX(), t.getY(), t.getWidth(), t.getHeight()));
        assertEquals(1, floorTraps.size(), "the one thorn tuft");
        assertEquals(5, watch.required(solids, floorTraps), "jumps");
        watch = null;
    }

    @Test void theRequiredRouteTakesTheSameTimeOnThreeAttemptsAfterRetriesAndTheRefillIsLeftBehind() {
        Level level = room();
        float first = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (attempt > 0) { level.resetCurrentRoom(player()); settle(level, 0); }
            held.clear(); pressed.clear();
            float seconds = mandatory(level) * STEP;
            if (attempt == 0) first = seconds; else assertEquals(first, seconds, STEP, "a retry reproduces the route time");
            assertEquals(0, stock.count());
            assertFalse(refillGone(level), "the refill is optional: the required route leaves it where it is");
        }
        System.out.printf(Locale.ROOT, "forest-1 route room required, three identical attempts: %.2f s%n", first);
    }

    /** Pinned (scripted, 60 fps, #500): walking straight in is hit by the snail's gob; the bat, met after the snail, kills at about 5 s. */
    static final float GOB_DEATH_S = 1.58f, BAT_DEATH_S = 4.80f;

    /** The snail's death: a hero who walks straight in along the floor and never jumps or swings is hit by its gob. */
    @Test void walkingStraightInIsHitByTheSnailsGob() {
        Level level = room();
        int frames = 0;
        while (!level.player.isGotHit()) {
            held.clear(); held.add(Input.Keys.D);
            frame(level);
            assertTrue(++frames < 60 * 10, "never hit");
        }
        System.out.printf(Locale.ROOT, "forest-1 route room gob death: %.2f s at x %.0f%n", frames * STEP, level.player.hitboxBounds().x);
        assertTrue(level.player.hitboxBounds().x + HeroBody.W < SNAIL_X, "hit in front of the snail");
        assertEquals(GOB_DEATH_S, frames * STEP, 6 * STEP, "retry cost of the snail");
        level.resetCurrentRoom(player());
        assertFalse(snail(level).isDefeated() || snail(level).gobActive(), "a retry brings it back calm with no gob in the air (D106)");
    }

    /**
     * The bat's first meeting (D105): it is the room's beat 3, so a death at it must replay at most 6 s. A hero who answers the snail
     * and walks on into the bat without a swing or a hop is hit this long after the entrance.
     */
    @Test void theBatIsACheapRetryAfterTheSnail() {
        Level level = room();
        int frames = finishTheSnail(level);
        while (!level.player.isGotHit()) {
            held.clear(); held.add(Input.Keys.D);
            frame(level);
            assertTrue(++frames < 60 * 15, "never hit");
        }
        System.out.printf(Locale.ROOT, "forest-1 route room bat death: %.2f s at x %.0f%n", frames * STEP, level.player.hitboxBounds().x);
        assertTrue(level.player.hitboxBounds().x > STUMP_X + 16, "past the snail and the drop, at the bat");
        assertEquals(BAT_DEATH_S, frames * STEP, 6 * STEP, "the bat's retry");
        assertTrue(frames * STEP <= 6f, "at most 6 s: a cheap first meeting (D105)");
    }

    // ---- the optional route ----

    @Test void theOptionalDetourCollectsTheRefillThenStillReachesTheCheckpointWithinTheBudget() {
        Level level = room();
        int detourFrames = detour(level);
        assertEquals(1, stock.count(), "the refill grants exactly one charge (D27)");
        assertTrue(refillGone(level));
        int rest = rideToCheckpoint(level);
        float detour = detourFrames * STEP, total = (detourFrames + rest) * STEP;
        System.out.printf(Locale.ROOT, "forest-1 route room with the refill: detour (lever, ladder, refill, back, lever) %.2f s, whole room %.2f s%n", detour, total);
        assertTrue(won(level));
        assertEquals(1, stock.count(), "the charge is kept to the checkpoint");
        assertTrue(total <= BUDGET, "even with the refill detour the whole room fits the mastered-route budget: " + total);
    }

    @Test void theRefillCanOnlyBeHadWithTheLeverAndALowerLadderWhileTheLiftStandsStill() {
        Level level = room();
        walkToLever(level);
        operate(level);
        assertFalse(lift(level).isSwitchedOn(), "while the hero is on the ledge the lift is stopped: the way on is closed until the lever is pulled again");
        walkToLadder(level); climb(level);
        assertFalse(lift(level).isSwitchedOn());
        assertTrue(ladder(level).isLowered());
    }

    // ---- D26: every state still reaches the exit ----

    @Test void everyLiftStopHeightAndLeverStateStillReachesTheCheckpointWithoutRestartLevel() {
        // The lever is pulled once at 0.1 s steps from 0 to 5.2 s (a bit over one lift cycle, 5.12 s): the lift stands still anywhere
        // between its ends. From each stopped state the hero flips the lever back and finishes; from the ledge likewise.
        int states = 0;
        float lowestStop = Float.MAX_VALUE, highestStop = -Float.MAX_VALUE;
        for (int step = 0; step <= 52; step++) {
            float delay = step * 0.1f;
            for (boolean onLedge : new boolean[]{false, true}) {
                Level level = room();
                walkToLever(level);
                settle(level, Math.round(delay * 60));
                operate(level);
                settle(level, 60);
                float stopped = lift(level).getY();
                lowestStop = Math.min(lowestStop, stopped); highestStop = Math.max(highestStop, stopped);
                if (onLedge) { walkToLadder(level); climb(level); }
                recover(level);
                assertTrue(won(level), "delay " + delay + " ledge=" + onLedge + " stopped at " + stopped);
                states++;
            }
        }
        assertEquals(106, states);
        assertTrue(highestStop - lowestStop >= 90, "stop heights span the lift's whole travel: " + (highestStop - lowestStop));
    }

    @Test void pullingTheLeverAnyNumberOfTimesAtAnyRhythmNeverTrapsTheHero() {
        for (int delay = 0; delay <= 150; delay += 15) {
            Level level = room();
            walkToLever(level);
            for (int i = 0; i < 5; i++) { operate(level); settle(level, delay); }
            recover(level);
            assertTrue(won(level), "delay " + delay);
        }
    }

    @Test void droppingOffTheLedgeEitherWayOrOffTheLadderLeavesTheLeverWithinWalkingReach() {
        for (boolean toTheRight : new boolean[]{true, false}) {
            Level level = room();
            walkToLever(level); operate(level);
            walkToLadder(level); climb(level);
            // Walk off the slab's right end (toTheRight), stepping back from each wind-up, or back over the ladder's side (left):
            // both drops land on the floor.
            var watched = spider(level);
            var before = watched.state();
            int back = 0;
            for (int i = 0; i < 60 * 12 && (feet(level) < FLOOR - 2 || level.player.onLadder()); i++) {
                held.clear();
                var state = watched.state();
                if (toTheRight && state == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.WINDUP && before != state) back = SLAB_STEP_BACK_FRAMES;
                before = state;
                boolean striking = state == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.WINDUP
                    || state == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.LEAP || state == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.BITE;
                if (back > 0) { held.add(Input.Keys.A); back--; }
                else if (!toTheRight) held.add(Input.Keys.A);
                else if (!striking) held.add(Input.Keys.D);
                frame(level); alive(level);
            }
            held.clear(); settle(level, 30);
            assertTrue(feet(level) > FLOOR - 2, "back on the floor: " + level.player.position);
            walkToLever(level);
            assertTrue(level.player.canInteract());
            if (!lift(level).isSwitchedOn()) operate(level);
            rideToCheckpoint(level);
            assertTrue(won(level));
        }
    }

    @Test void theHeroNeverCanBeOnTheLiftOrTheLadderWhenTheLeverIsPulled() {
        // The lever's reach never includes any support the lever moves, so neither can be taken from under the hero.
        Level level = roomWithoutTheBat();
        for (float y = 96; y <= 272; y += 16)
            for (float x = LADDER_X - 8; x <= LADDER_X + 8; x += 8) {
                level.player.position.set(x - 8, y);
                settle(level, 2);
                assertFalse(level.player.canInteract(), "at the ladder x=" + x + " y=" + y);
            }
        for (float y = TOP - 48; y <= BOTTOM - 48; y += 16)
            for (float x = LIFT_X; x <= LIFT_RIGHT; x += 8) {
                level.player.position.set(x - 24, y);
                settle(level, 2);
                assertFalse(level.player.canInteract(), "at the lift x=" + x + " y=" + y);
            }
    }

    // ---- retry and restart ----

    @Test void deathAndRetryRestartAtTheRoomStartWithTheAuthoredStateAndRollBackTheCharge() {
        Level level = room();
        detour(level);
        assertEquals(1, stock.count());
        withoutTheBat(level); // this test is about the lift and the room state; the bat has its own retry test
        // Part way through the second ride: the hero is on the lift, the lever up again; then he dies.
        for (int i = 0; i < 60 * 40 && !(riding(level) && lift(level).getY() < 250); i++) {
            held.clear(); held.add(Input.Keys.D);
            boardTheLift(level);
            frame(level);
        }
        held.clear();
        assertTrue(riding(level));
        level.resetCurrentRoom(player());
        assertEquals(0, stock.count(), "death rolls the unsecured charge back");
        assertFalse(refillGone(level), "and puts the refill back");
        assertFalse(ladder(level).isLowered());
        assertTrue(lift(level).isRunning());
        assertEquals(BOTTOM, lift(level).getY(), 0.01f);
        assertFalse(lever(level).isUp());
        assertEquals(START_X, level.player.position.x, 0.01f, "the hero restarts at the room's entrance");
        assertEquals("forest-1-route", level.currentRoomName(), "not in the trap course");
        mandatory(level);
        assertTrue(won(level));

        // Retry in the lowered-ladder state (lift stopped): the authored state comes back, the route still works.
        Level lowered = room();
        walkToLever(lowered); operate(lowered); settle(lowered, 100);
        assertTrue(ladder(lowered).isLowered());
        lowered.resetCurrentRoom(player());
        assertFalse(ladder(lowered).isLowered());
        assertTrue(lift(lowered).isRunning());
        mandatory(lowered);
        assertTrue(won(lowered));
    }

    @Test void restartLevelRebuildsRoomOneAndTheRouteRoomFromTheMap() {
        Level level = room();
        detour(level);
        // A restart is a fresh Level: both rooms authored, the stock at the level-entry value.
        Level again = room();
        assertEquals("forest-1-route", again.currentRoomName());
        assertFalse(ladder(again).isLowered());
        assertTrue(lift(again).isRunning());
        assertFalse(refillGone(again));
        assertEquals(0, stock.count());
        mandatory(again);
        assertTrue(won(again));
    }

    @Test void theRouteRoomIsEnteredFromTheTrapCourseExitAndRetriesStayInTheRouteRoom() {
        stock = new RangedStock();
        stock.restore(0);
        Level level = new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new, stock);
        assertEquals("forest-1-mob", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-deadfall", level.currentRoomName(), "the deadfall room (#363) comes between the mob room and the trap course");
        level.enterNextRoom(player());
        assertEquals("forest-1-escalators", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-traps", level.currentRoomName());
        assertTrue(level.hasNextRoom());
        level.enterNextRoom(player());
        assertEquals("forest-1-lever", level.currentRoomName(), "the lever lesson room (#418) comes between the trap course and the route room");
        level.enterNextRoom(player());
        assertEquals("forest-1-spider", level.currentRoomName(), "then the spider's first room (#484)");
        level.enterNextRoom(player());
        assertEquals("forest-1-bramble", level.currentRoomName(), "and the bramble room (#364) after it");
        level.enterNextRoom(player());
        assertEquals("forest-1-climb", level.currentRoomName(), "and the climbing spider's room (#484)");
        level.enterNextRoom(player());
        assertEquals("forest-1-route", level.currentRoomName());
        assertTrue(level.hasNextRoom(), "the guard room (#104) follows the route room; its checkpoint ends the level");
        level.resetCurrentRoom(player());
        assertEquals("forest-1-route", level.currentRoomName());
        assertEquals(START_X, level.player.position.x, 0.01f);
        assertEquals(256, level.player.position.y, 0.01f);
    }

    @Test void theEntranceIsSafeAndFarFromEverythingTheLeverMovesAndFromTheCheckpoint() {
        Level level = room();
        // A safe 48 x 48 area with floor under it, nothing to hurt and nothing in reach to trip over.
        assertEquals(256, level.player.position.y, 0.01f);
        assertFalse(level.player.canInteract());
        assertTrue(LEVER_X - (START_X + 48) >= 40);
        assertTrue(LADDER_X - LEVER_X >= 90, "the lever is well clear of the ladder");
        assertTrue(LIFT_X - PAD_END >= 120, "the refill pad and the lift are far apart");
        assertTrue(ROOM_END - 16 - CHECKPOINT_X >= 16, "the exit rectangle ends at the right wall");
        settle(level, 120);
        alive(level);
    }

    // ---- the one-shot step (D67): spending it loses the refill until Restart Level, never the exit ----

    private void reachTheSlab(Level level) { walkToLever(level); operate(level); walkToLadder(level); climb(level); }

    /** On the slab, walks right and hops onto the step so that it starts to fall, then lets everything settle until it is gone (the hero ends wherever he lands). */
    private void spendTheStep(Level level) {
        FallingPlatform step = step(level);
        for (int i = 0; i < 60 * 10 && !step.isFalling(); i++) {
            held.clear(); held.add(Input.Keys.D);
            if (level.player.isOnGround() && Math.abs(feet(level) - SLAB_TOP) < 2 && bodyRight(level) >= STEP_TAKE_OFF) jump();
            frame(level); alive(level);
        }
        assertTrue(step.isFalling(), "the hero stood on the step");
        held.clear();
        for (int i = 0; i < 60 * 6 && !step.isRemoved(); i++) { frame(level); alive(level); }
        assertTrue(step.isRemoved(), "the step is gone after its warning and fall");
        settle(level, 90);
    }

    /** From the slab, with every kind of key spam, the hero never gets up to the pad while the step is gone. */
    private void assertPadClosed(Level level) {
        for (float x = SLAB_X; x <= SLAB_END + 8; x += 4) {
            for (boolean jumping : new boolean[]{false, true}) {
                level.player.position.set(x - 24, SLAB_TOP - 48);
                settle(level, 3);
                for (int i = 0; i < 90; i++) {
                    held.clear(); held.add(Input.Keys.D);
                    if (jumping && i % 12 == 0) jump();
                    frame(level); alive(level);
                    assertFalse(feet(level) <= PAD_TOP + 4 && centerX(level) > PAD_X, "reached the pad without the step from x=" + x + " at " + level.player.position);
                }
            }
        }
        assertFalse(refillGone(level), "the refill is still there, out of reach");
    }

    @Test void theStepFallsOnceAfterTheSharedWarningAndStaysGone() {
        Level level = room();
        reachTheSlab(level);
        FallingPlatform step = step(level);
        assertFalse(step.isFalling());
        spendTheStep(level);
        assertTrue(step.isRemoved());
        assertTrue(level.ground.fallingPlatforms.isEmpty() || level.ground.fallingPlatforms.stream().allMatch(FallingPlatform::isRemoved));
        settle(level, 60 * 5);
        assertTrue(step.isRemoved(), "a one-shot: nothing brings it back");
    }

    private void setLonger(boolean longer) throws Exception {
        var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    private com.jlogicsoftware.kimeria.entity.enemy.Spider spider(Level level) {
        return level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::cast).findFirst().orElseThrow();
    }

    /**
     * The optional detour meets the spider on its slab (#484): it hears the hero at the ladder's foot, waits at the slab's left
     * end, holding while he climbs (its bite cannot reach the ladder's top, #497), and its pounce lands behind a hero who walks on along the slab. The drop off the pad's left
     * end then stomps it, with and without the assist (#497: without it the spider used to be left on its slab). Never a bite, at
     * every skitter phase over 1.2 s, with and without the assist.
     */
    @Test void theOptionalDetourHoldsTheSpiderWhileClimbingAndWalkingOnMakesItWindUpAndMiss() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
            for (int wait = 0; wait <= 72; wait += 4) {
                Level level = room();
                held.clear();
                settle(level, wait);
                walkToLever(level);
                operate(level);
                walkToLadder(level);
                var s = spider(level);
                boolean committedWhileClimbing = false;
                int frames = 0;
                while (!(level.player.onLadder() || frames > 0) || level.player.onLadder() || feet(level) > SLAB_TOP + 1) {
                    held.clear(); held.add(Input.Keys.W);
                    frame(level); alive(level);
                    committedWhileClimbing |= level.player.onLadder() && s.state() == com.jlogicsoftware.kimeria.entity.enemy.Spider.State.WINDUP;
                    assertTrue(++frames < 60 * 20, "climb stuck");
                }
                assertFalse(committedWhileClimbing, "it holds at the slab's end while he climbs: its bite cannot reach the ladder's top (#497; wait " + wait + ", assist " + longer + ")");
                takeTheRefillAndDrop(level);   // asserts alive on every frame
                assertTrue(slabWindUps >= 1, "a hero who walks on along the slab makes it wind up, and it misses (wait " + wait + ", assist " + longer + ")");
                walkToLever(level);
                operate(level);
                assertEquals(1, stock.count(), "the refill was taken");
                assertTrue(s.isDefeated(), "the drop off the pad stomps it, with and without the assist: it holds at the slab's end now (#497; it was left on its slab without the assist)");
            }
        }
    }

    /**
     * The detour's death and its safe spot. Standing at the ladder's top is never bitten: the leap may leave the range by up to its reach
     * (#497) but only over authored floor, and the ladder's top step is not floor to the spider, so its bite falls short of the ladder
     * and it holds rather than leaping at him. A hero who walks on to the slab's middle and
     * stops there is bitten; pinned from the room's entrance.
     */
    @Test void theLadderTopIsSafeAndWalkingOnAlongTheSlabIsBitten() throws Exception {
        Level level = room();
        walkToLever(level); operate(level); walkToLadder(level); climb(level);
        settle(level, 60 * 5);
        alive(level);
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            level = room();
            int frames = walkToLeverPastTheSnail(level) + operate(level) + finishTheSnail(level) + walkToLadder(level) + climb(level);
            float middle = (SLAB_X + SLAB_END) / 2;
            while (centerX(level) < middle && !level.player.isGotHit()) { held.clear(); held.add(Input.Keys.D); frame(level); frames++; }
            assertEquals(!longer, level.player.isGotHit(), "walking on is bitten short of the middle without the assist, never with it");
            if (!longer) assertTrue(centerX(level) < middle, "bitten before the middle, at " + centerX(level));
            while (!level.player.isGotHit()) {
                held.clear(); frame(level);
                assertTrue(++frames < 60 * 30, "never bitten mid-slab");
            }
            assertEquals(longer ? ASSIST_MID_SLAB_DEATH_S : SLAB_WALK_DEATH_S, frames * STEP, 6 * STEP, "the detour's retry cost (#484), assist " + longer);
        }
        setLonger(false);
    }

    @Test void withTheStepIntactTheSlabReachesThePadAndWithItGoneNothingDoes() {
        // Intact: the detour route is exercised by the optional-route test. Gone: every takeoff from the slab falls short.
        Level level = room();
        withoutTheBat(level);
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance); // the geometry alone: the slab's spider is Forest1RouteTest.LipSpider's (#484)
        reachTheSlab(level);
        spendTheStep(level);
        level.player.position.set(SLAB_X, SLAB_TOP - 48);
        settle(level, 10);
        assertPadClosed(level);
        // ... and the step is not walkable from the ladder foot or the floor either (the pad is 192 px up).
        // Up to the stretch (x ROOM_X + 640): its steps are the hero's own 32 px climbs 450 px right of the pad, and a jump off the top one peaks above the pad's level without any pad near.
        for (float x = ROOM_X + 24; x < ROOM_X + 640; x += 8) {
            level.player.position.set(x - 24, 256);
            for (int i = 0; i < 60; i++) {
                held.clear(); held.add(Input.Keys.D);
                if (i % 20 == 0) jump();
                frame(level);
                assertTrue(feet(level) > PAD_TOP + 60 || level.player.onLadder(), "reached the pad level from the floor at x=" + x);
            }
        }
    }

    @Test void theRefillLostStateStillReachesTheCheckpointAndRestartLevelBringsTheRefillBack() {
        Level level = room();
        reachTheSlab(level);
        spendTheStep(level);
        assertFalse(refillGone(level));
        assertEquals(0, stock.count());
        recover(level);
        assertTrue(won(level), "with the step spent and the refill lost the exit is still reached without Restart Level");
        assertEquals(0, stock.count());
        // Restart Level rebuilds the level from the map: the step is intact and the refill is there to be taken.
        Level again = room();
        assertFalse(step(again).isFalling() || step(again).isRemoved());
        assertFalse(refillGone(again));
        detour(again);
        assertEquals(1, stock.count(), "the authored opportunity is back");
    }

    @Test void deathAndRetryBeforeSecuringRestoreTheStepAndTheRefill() {
        Level level = room();
        reachTheSlab(level);
        spendTheStep(level);
        level.resetCurrentRoom(player());
        assertFalse(step(level).isFalling() || step(level).isRemoved(), "an unsecured one-shot is authored again after a death");
        assertFalse(refillGone(level));
        assertFalse(ladder(level).isLowered());
        detour(level);
        assertEquals(1, stock.count());
    }

    @Test void aSecuredSpentStepStaysSpentOnARevisitAndTheExitStillWorks() {
        // The route room's forward exit (since #104, D68) secures it; this secures it with the same method (secureVisit) and then takes the reset
        // path (resetCurrentRoom): the snapshot is applied there exactly as on a revisit; only the stock bookkeeping of activateRoom(revisit = true)
        // is not exercised, since the test stays in this room.
        Level level = room();
        reachTheSlab(level);
        spendTheStep(level);
        float liftStopped = lift(level).getY();
        level.memory.secure(level.player);
        level.resetCurrentRoom(player());
        assertTrue(level.ground.fallingPlatforms.isEmpty(), "the secured room keeps the step spent");
        assertFalse(refillGone(level), "the refill is still there, out of reach");
        assertTrue(ladder(level).isLowered(), "the ladder stays as left (D26)");
        assertFalse(lift(level).isSwitchedOn(), "the lift stays stopped where it was");
        assertEquals(liftStopped, lift(level).getY(), 1f);
        assertFalse(bat(level).isDefeated(), "the bat was never touched");
        level.player.position.set(SLAB_X, SLAB_TOP - 48);
        settle(level, 10);
        withoutTheBat(level);
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Spider.class::isInstance); // the geometry alone, as above (#497: the slab's spider bites a hero teleported along it)
        assertPadClosed(level);
        level.resetCurrentRoom(player());
        recover(level);
        assertTrue(won(level));
    }

    @Test void everyLeverStateLiftStopAndStepStateStillReachesTheCheckpoint() {
        // States: step intact / step spent, lever pulled once at several moments (lift stopped anywhere), hero on the floor or on the slab.
        int states = 0;
        for (boolean spent : new boolean[]{false, true}) {
            for (int step = 0; step <= 13; step++) {
                for (boolean onSlab : new boolean[]{false, true}) {
                    Level level = room();
                    walkToLever(level);
                    settle(level, Math.round(step * 0.4f * 60));
                    operate(level);
                    settle(level, 60);
                    if (onSlab || spent) { walkToLadder(level); climb(level); }
                    if (spent) spendTheStep(level);
                    recover(level);
                    assertTrue(won(level), "step " + step + " spent=" + spent + " onSlab=" + onSlab);
                    assertEquals(0, stock.count());
                    states++;
                }
            }
        }
        assertEquals(56, states);
    }

    // ---- the bat (author's request, 2026-11-15): a flying patroller on the way to the lift ----

    @Test void theBatPatrolsTheFloorLevelStretchBeforeTheLiftAndNothingElse() {
        Level level = room();
        Bat bat = bat(level);
        assertFalse(bat.isVertical);
        assertEquals(BAT_X, bat.getX(), 0.01f);
        assertEquals(280, bat.getY(), 0.01f, "it hangs at the hero's own height, over the floor");
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 0; i < 60 * 30; i++) { frame(level); min = Math.min(min, bat.getX()); max = Math.max(max, bat.getX()); }
        assertEquals(BAT_X, min, 1.2f); assertEquals(BAT_END, max, 1.2f);
        // Clearances (body 0..16, the part that hurts is x + 3 .. x + 13): the lever's reach, the ladder, the slab, the step, the pad's drop and the lift boarding.
        float hurtLeft = min + 3, hurtRight = max + 13;
        assertTrue(hurtLeft - (LEVER_X + 16 + 40) >= 200, "the lever's reach (about 40 px each side) is far from the bat: " + (hurtLeft - LEVER_X));
        assertTrue(hurtLeft - (LADDER_X + 16) >= 100, "the ladder foot is clear");
        assertTrue(hurtLeft - STEP_END >= 80, "the step and slab are clear");
        assertTrue(hurtLeft - PAD_END >= 90, "a hero who drops off the pad's right edge drifts about 90 px (swept below): " + (hurtLeft - PAD_END));
        assertTrue(hurtLeft - (PAD_X) >= 60, "a drop off the pad's left side lands clear of the bat");
        assertTrue((LIFT_X + 4 - 9) - hurtRight >= 12, "the lift is boarded 12 px past the bat's reach: " + ((LIFT_X + 4 - 9) - hurtRight));
        assertTrue(Math.abs(bat.getY() - FLOOR) < 30);
    }

    @Test void theBatNeverReachesTheLeverOrTheSlabHeroAndNeverChases() {
        Level level = room();
        walkToLever(level); // standing at the lever for a long time: the bat never comes
        for (int i = 0; i < 60 * 30; i++) { frame(level); alive(level); }
        reachTheSlab(level);
        for (int i = 0; i < 60 * 15; i++) { frame(level); alive(level); }
    }

    @Test void theRequiredRouteNeedsNoFireballTheBatFallsToTheSwordAndAHopOverItAlsoWorks() {
        Level level = room();
        mandatory(level);
        assertEquals(0, stock.count());
        assertTrue(bat(level).isDefeated());
        // A hero who never attacks hops over it: some takeoff gaps clear it and carry him to the checkpoint alive.
        int cleared = 0;
        for (float gap = 8; gap <= 90; gap += 2) {
            Level hop = room();
            boolean ok = false, dead = false;
            for (int i = 0; i < 60 * 25 && !dead; i++) {
                held.clear(); held.add(Input.Keys.D);
                // D166: the snail's 227 px gob reaches him before a short gap does, so he jumps the gob too (never a swing).
                if ((enemyAhead(hop, gap) || ScriptedAnswers.gobClose(hop, snail(hop))) && hop.player.isOnGround()) jump();
                boardTheLift(hop);
                if (riding(hop) && lift(hop).getY() <= RIDE_JUMP_Y && hop.player.isOnGround()) jump();
                frame(hop);
                dead = hop.player.isGotHit();
                if (won(hop)) { ok = true; break; }
            }
            if (ok) cleared++;
        }
        assertTrue(cleared >= 30, "hopping the bat works from several takeoff gaps: " + cleared);
        System.out.println("forest-1 route room: hopping the bat clears from " + cleared + " of 42 takeoff gaps");
    }

    @Test void aFireballShotFromAfarKillsTheBatAndTheRouteStillReachesTheCheckpoint() {
        Level level = room();
        stock.restore(1);
        shootTheBat = true;
        int frames = rideToCheckpoint(level);
        shootTheBat = false;
        assertTrue(bat(level).isDefeated(), "the fireball killed the bat");
        assertEquals(0, stock.count(), "one charge spent");
        System.out.printf(Locale.ROOT, "forest-1 route room, one fireball on the bat: %.2f s%n", frames * STEP);
        assertTrue(frames * STEP <= BUDGET);
    }

    @Test void theRefillPaysForTheFireballTheBatCostsAndAFullStockCanBeSpentHere() {
        // Stock 2: shoot the bat (1 left), then the refill detour brings it back up by one. The refill is worth a charge once one is spent.
        Level level = room();
        stock.restore(2);
        shootTheBat = true;
        // The snail first (by the sword: it is no target for a charge here), then shoot the bat from the entrance side of its beat,
        // then do the detour and finish.
        finishTheSnail(level);
        float x0 = 0;
        for (int i = 0; i < 60 * 20 && !bat(level).isDefeated(); i++) {
            held.clear(); held.add(Input.Keys.D);
            boolean shooting = enemyAhead(level, 160);
            if (shooting) { held.remove(Input.Keys.D); if (i % 45 == 0) pressed.add(Input.Keys.L); }
            frame(level); alive(level);
        }
        shootTheBat = false;
        assertTrue(bat(level).isDefeated());
        assertEquals(1, stock.count());
        detour(level);
        assertEquals(2, stock.count(), "the refill returned the spent charge");
        rideToCheckpoint(level);
        assertTrue(won(level));
        // Stock 3 at the start: the refill is wasted unless a charge was spent first, which is exactly why the bat is here.
        Level full = room();
        stock.restore(3);
        full.player.position.set(REFILL_X - 11, PAD_TOP - 48);
        settle(full, 30);
        assertEquals(3, stock.count(), "a full stock gains nothing from the refill");
        assertFalse(refillGone(full), "and the pickup stays where it is (D27)");
    }

    @Test void deathAndRetryBringTheBatBackAndASecuredKillStaysAKill() throws Exception {
        Level level = room();
        mandatory(level);
        assertTrue(bat(level).isDefeated());
        level.resetCurrentRoom(player());
        assertFalse(bat(level).isDefeated(), "an unsecured kill is undone by a death, like every enemy on a first visit");
        assertEquals(BAT_X, bat(level).getX(), 0.01f);
        // Secured (the forward exit into the guard room, #104, or a healer return): the defeated bat stays defeated.
        Level secured = room();
        mandatory(secured);
        secured.memory.secure(secured.player);
        secured.resetCurrentRoom(player());
        assertTrue(secured.objects.stream().noneMatch(o -> o instanceof Bat b && !b.isDefeated()), "no living bat after a secured kill");
    }

    @Test void everyD26StateStillReachesTheCheckpointWithTheBatAndNoFireball() {
        // The recover() sweeps above run with the bat alive and zero charges; this adds the states where the hero left the slab late (step spent) at once.
        for (int delay : new int[]{0, 90, 200, 330}) {
            Level level = room();
            walkToLever(level);
            settle(level, delay);
            operate(level); settle(level, 40);
            walkToLadder(level); climb(level);
            spendTheStep(level);
            recover(level);
            assertTrue(won(level), "delay " + delay);
            assertEquals(0, stock.count());
        }
    }

    @Test void droppingOffEitherPadEdgeWhateverTheBatsPhaseNeverLandsInItsBeat() {
        // A hero who has taken the refill walks off the pad holding Right (or walks or jumps off holding Left) and drifts about 90 px before he lands; the bat's beat starts 99 px past the pad's right edge. A running jump to the right is excluded on purpose: it is a deliberate act.
        int drops = 0;
        float farthest = 0;
        for (int phase = 0; phase < 160; phase += 3) {
            for (boolean right : new boolean[]{true, false}) {
                for (boolean jumping : new boolean[]{false, true}) {
                    if (jumping && right) continue; // a deliberate running jump off the pad towards the lift is an act, not a drift: it can land in the beat
                    Level level = room();
                    held.clear(); // the bat's phase only: the hero stands at the entrance (a key left held would walk him into the snail's line)
                    settle(level, phase);
                    float edgeX = right ? PAD_END : PAD_X;
                    level.player.position.set(edgeX - (right ? 14 : 6) - 20, PAD_TOP - 48);
                    for (int i = 0; i < 150 && feet(level) < FLOOR - 1 || i < 3; i++) {
                        held.clear(); held.add(right ? Input.Keys.D : Input.Keys.A);
                        if (jumping && i == 2) jump();
                        frame(level);
                        assertFalse(level.player.isGotHit(), "hit by the bat dropping " + (right ? "right" : "left") + (jumping ? " with a jump" : "") + " at phase " + phase + " at " + level.player.position);
                    }
                    assertTrue(feet(level) > FLOOR - 2, "landed");
                    farthest = Math.max(farthest, centerX(level));
                    drops++;
                }
            }
        }
        assertEquals(3 * 54, drops);
        assertTrue(farthest < BAT_X + 3, "the farthest landing, centre x " + farthest + ", is left of the bat's reach at " + (BAT_X + 3));
        System.out.println("forest-1 route room: farthest landing of a drop off the pad: x " + farthest + " (bat reach starts at " + (BAT_X + 3) + ")");
    }

    @Test void withTheBatAliveAndTheLiftStoppedAtAnyHeightNeitherAStompNorAJumpGetsTheHeroUpTheExitLedge() {
        // The bat as a springboard: stomping it (or being bounced by it) must not add the missing height. Sweeps lift stops, bat phases and takeoff points.
        float highest = Float.MAX_VALUE;
        for (int step = 0; step <= 52; step += 4) {
            Level level = roomWithTheBatAndTheLiftStoppedAfter(step * 0.1f);
            for (float x = BAT_X - 40; x <= PIT_START - 8; x += 12) {
                if (level.player.isGotHit()) level = roomWithTheBatAndTheLiftStoppedAfter(step * 0.1f); // a dead hero proves nothing
                if (bat(level).isDefeated()) break;
                level.player.position.set(x - 24, 256);
                for (int i = 0; i < 60 * 2; i++) {
                    held.clear(); held.add(Input.Keys.D);
                    if (i % 25 == 0) jump();
                    if (i % 25 == 10 && enemyAhead(level, 18)) pressed.add(Input.Keys.K);
                    frame(level);
                    assertFalse(won(level), "exit reached without the lever, lift y=" + lift(level).getY());
                    if (centerX(level) >= LEDGE_X) highest = Math.min(highest, feet(level));
                    assertFalse(centerX(level) >= LEDGE_X && feet(level) <= LEDGE_TOP + 4, "up on the exit ledge unaided with the bat alive, lift y=" + lift(level).getY() + " x=" + x);
                }
            }
        }
        System.out.println("forest-1 route room: lowest feet over the exit ledge's side with the bat alive: y " + highest + " (ledge top " + LEDGE_TOP + ")");
    }

    private Level roomWithTheBatAndTheLiftStoppedAfter(float delay) {
        held.clear(); pressed.clear();
        Level level = room();
        walkToLever(level);
        settle(level, Math.round(delay * 60));
        operate(level);
        settle(level, 60);
        return level;
    }

    /**
     * forest-1-route's spider (#484, D103): the silk drop's first room. The spider lives on the ladder slab (x 1552-1632, top y 208)
     * and hangs its thread from the slab's right lip (x 1632) down over the mandatory floor (y 320). Those numbers are the room's as it was at x 1280; since #973 the
     * room lies at x 11744 and everything left of its bat is {@link #SHIFT} px further on. The rest of the room is
     * the outer class's. Y grows downward. Scripted hero at 60 frames per second. Since #500 a snail stands under the slab (x 1576)
     * with a 16 px stump right of it (x 1600-1616): the hero meets it first, so each walk here answers it as the mastered route does
     * (jump its gob, finish it with the sword) and hops the stump; the snail's own times are the outer class's.
     */
    @Nested class LipSpider {
        static final String ROOM = "forest-1-route";
        private static final float LIP_X = 1632 + SHIFT, THREAD_X = 1638 + SHIFT, THREAD_END = FLOOR - 4 - 16;
        /** The drop box: 8 px of fang column under the thread (D103). */
        private static final float BOX_LEFT = 1635 + SHIFT, BOX_RIGHT = 1643 + SHIFT;
        /** Pinned (scripted, 60 fps): a hero who stops under the lip is bitten this long after the entrance; the room's other deaths are the outer class's. */
        static final float DEATH_S = 3.28f;
        private static final float TOLERANCE = 6 * STEP;

        @BeforeEach void listen() { h.playSounds = true; }

        private Level room() { return h.room("forest-1", ROOM); }
        private static Spider spider(Level l) { return Forest1SpiderTest.spider(l); }
        private void frame(Level l) { l.update(STEP); pressed.clear(); }
        private float centreX(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width / 2; }
        private boolean snailSwing;

        /** Walking right along the floor: answer the snail (jump its gob, swing when in reach) and hop the stump. */
        private void walkRight(Level l) {
            var snail = ScriptedAnswers.snail(l, 1280 + SHIFT, 2112 + SHIFT);
            snailSwing = ScriptedAnswers.walkRight(l, snail, null, snailSwing, held, pressed);
            Rectangle b = l.player.hitboxBounds();
            if (l.player.isOnGround() && b.x + b.width >= STUMP_X - 6 && b.x + b.width <= STUMP_X) ScriptedAnswers.jump(held, pressed);
        }

        @Test void itLivesOnTheLadderSlabAndHangsItsThreadFromTheSlabsRightLipOverTheFloor() {
            Level l = room();
            assertEquals("forest-1-route", l.currentRoomName());
            Spider s = spider(l);
            Spider.Route r = s.route();
            assertEquals(1, r.legs(), "one floor, the slab: no wall here (one new ability per room, D103)");
            assertEquals(SLAB_TOP, r.line(0), 0.01f);
            assertEquals(SLAB_X + 22, r.lo(0), 0.01f); // the slab leg is 56 px (80 until D166), so it is back at the lip before the faster walker
            assertEquals(LIP_X - 22, r.hi(0), 0.01f);
            assertTrue(r.hasThread(0) && !r.hasThread(1), "the thread is at the route's start");
            assertEquals(THREAD_X, r.threadX(0), 0.01f);
            assertEquals(SLAB_TOP, r.anchorY(0), 0.01f);
            assertEquals(THREAD_END, r.endY(0), 0.01f, "4 px over the floor");
            assertEquals(new Rectangle(BOX_LEFT, SLAB_TOP, BOX_RIGHT - BOX_LEFT, THREAD_END + 16 - SLAB_TOP), r.dropBoxInto(0, new Rectangle()));
            assertEquals(LIP_X - 22, s.position.x, 0.01f, "it starts at the lip");
            assertEquals("", l.player.zoneHint(), "no hint for a monster (D100)");
        }

        /**
         * The first drop is shown safely: a hero who keeps walking along the mandatory floor sets it off and is past the column when it
         * falls, so it is seen and heard missing behind him (D93), at every phase of its skitter and with the assist.
         */
        @Test void aHeroWhoKeepsWalkingSetsOffTheDropAndItMissesBehindHim() throws Exception {
            for (boolean longer : new boolean[]{false, true}) {
                setLonger(longer);
                for (int wait = 0; wait <= 72; wait += 4) {
                    Level l = room();
                    Spider s = spider(l);
                    for (int i = 0; i < wait; i++) frame(l);
                    h.sounds.clear();
                    boolean dropped = false;
                    for (int f = 0; f < 60 * 8 && centreX(l) < 1780 + SHIFT; f++) {
                        held.clear(); walkRight(l);
                        frame(l);
                        assertFalse(l.player.isGotHit(), "bitten walking on (wait " + wait + ", assist " + longer + ")");
                        dropped |= s.state() == Spider.State.DROP;
                    }
                    held.clear();
                    for (int f = 0; f < 60 && !dropped; f++) { frame(l); dropped |= s.state() == Spider.State.DROP; }
                    assertTrue(dropped, "it dropped behind the walker (wait " + wait + ", assist " + longer + ")");
                    assertTrue(h.sounds.contains("spider_drop") && h.sounds.contains("spider_bite"), "the drop and the miss are heard (D93)");
                    assertFalse(l.player.isGotHit());
                }
            }
        }

        private void setLonger(boolean longer) throws Exception {
            var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        }

        /** The retry cost: a hero who walks in and stops under the lip is bitten; a retry brings it back calm on its slab, the thread drawn in. */
        @Test void stoppingUnderTheLipIsTheDeathAndARetryResetsItOnItsSlab() {
            Level l = room();
            Spider s = spider(l);
            int f = 0;
            while (!l.player.isGotHit()) {
                assertTrue(++f < 60 * 10, "never bitten: " + s.state());
                held.clear(); pressed.clear();
                if (centreX(l) < (BOX_LEFT + BOX_RIGHT) / 2) walkRight(l);
                l.update(STEP);
            }
            System.out.printf(java.util.Locale.ROOT, "forest-1-route drop death: %.2f s%n", f * STEP);
            assertEquals(DEATH_S, f * STEP, TOLERANCE, "retry cost");
            l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            Spider again = spider(l);
            assertEquals(Spider.State.CRAWL, again.state(), "calm after a death (D3)");
            assertEquals(SLAB_TOP - 16, again.position.y, 0.01f, "on its slab");
        }

        /** Step aside from the column when it sets, let it miss, and strike it as it hangs at the hero's height. */
        @Test void stepAsideThenTheSwordKillsItHangingAndTheThreadSnaps() {
            Level l = room();
            Spider s = spider(l);
            int f = 0;
            while (s.state() != Spider.State.SET) {
                assertTrue(++f < 60 * 10, "it never set: " + s.state());
                held.clear(); pressed.clear();
                if (centreX(l) < (BOX_LEFT + BOX_RIGHT) / 2) walkRight(l);
                l.update(STEP);
            }
            for (int i = 0; i < 12; i++) { held.clear(); held.add(Input.Keys.A); frame(l); }   // a step back out of the column
            held.clear();
            while (s.state() != Spider.State.HANG) { assertTrue(++f < 60 * 12); frame(l); assertFalse(l.player.isGotHit(), "out of the column: a miss"); }
            held.add(Input.Keys.D); frame(l); held.clear();   // face it
            pressed.add(Input.Keys.K); frame(l);
            for (int i = 0; i < 30 && !s.isDefeated(); i++) frame(l);
            assertTrue(s.isDefeated(), "the blade reaches it hanging low");
            assertTrue(h.sounds.contains("spider_snap"), "the thread is heard snapping");
            for (int i = 0; i < 90; i++) frame(l);
            assertTrue(s.isRemains(), "its body lies on the floor (D101)");
            assertEquals(FLOOR, s.floorY(), 0.5f);
            assertFalse(l.player.isGotHit());
        }
    }
}
