package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The wolf never comes to rest off its floor (#525, D165), through the real maps of both wolf rooms: a jump bite whose arc ends
 * above a one-way perch passes down through it, drawn leaping until it lands, and so does a body killed in the air. World Y grows downward: the floor top is
 * y 304, the ridge's mounds y 288, both perches y 240 (272 before D167).
 */
class WolfFloorTest {
    private static final float GLADE_X = RoomEdge.x("forest-3", "forest-glade");
    private static final float RIDGE_X = RoomEdge.x("forest-3", "forest-ridge");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, MOUND = 288, PERCH = 240, SLACK = .5f;
    private static final int SECOND = 60;
    /** The hero's frame x is his body's left edge less this; his frame's height. */
    private static final float BODY_LEFT = HeroBody.LEFT, HERO_FRAME = 48;
    /** The wolf sheet's recovery and leap frames. */
    private static final int SHAKE_FRAME = 14, LEAP_FRAME = 19;
    /** Each room's sweep starts him standing at these body x, left edge: from its perch to past the near end of it. */
    private static final float GLADE_FROM = GLADE_X + 536, RIDGE_FROM = RIDGE_X + 590, SPAN = 128, X_STEP = 4;
    /**
     * His jump back toward the perch, in frames into its recovery: early returns (18 to 30, the sweep before D166) and the late
     * ones that since D166 (a faster lunge and hero) set off most of the jump bites (54 to 72).
     */
    private static final int[] BACKS = {18, 24, 30, 54, 60, 66, 72};
    /**
     * Since D167 (perches 64 px up) the ridge sweep's jumps back from the floor set off only 18 jump bites, wherever the ledge
     * stands, so on the ridge it also starts him on the ledge: once it bays he waits {@code HOP_WAITS} frames, then leaves it to
     * either side, walking or jumping. The glade needs no such start: its branch reaches far enough toward the trunk.
     */
    private static final float RIDGE_PERCH_FROM = RIDGE_X + 588, PERCH_SPAN = 48, PERCH_STEP = 8;
    private static final int[] HOP_WAITS = {0, 12, 30};
    /** The jumps back of the sweep that kills it; since D167 the glade's jump bites follow the 18-frame one. */
    private static final int[] KILL_BACKS = {18, 24, 60};

    /** His first jump, in frames after the commit, inside the 15-frame wind-up (6 and 18 before D170 halved it). */
    private static final int[] FIRST_JUMPS = {3, 6};

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** The floor line of the wolf's leg: the glade has one floor; the ridge's two upper legs are its mounds. */
    private static float line(String room, Wolf w) { return room.equals("forest-glade") || w.leg() == 0 ? FLOOR : MOUND; }

    /** The scripted hero and what the wolf did before: the frames of its first wind-up and recovery, of his second jump. */
    private final class Script {
        final String room;
        final Level level;
        final Wolf wolf;
        final int jumpAt, back;
        int frame, windup = -1, recovery = -1, jumped = -1;
        /** From the perch (D167): the key he leaves it with (0: the floor script), the frame it first bayed, and whether he jumps. */
        private int hopKey, bayed = -1;
        private boolean hopJump, released;
        private float lastY;
        private Wolf.State last;

        Script(String room, float x, int jumpAt, int back) {
            this.room = room;
            this.jumpAt = jumpAt;
            this.back = back;
            level = h.room("forest-3", room);
            wolf = WolfRoomRuns.wolf(level);
            level.player.position.set(x - BODY_LEFT, FLOOR - HERO_FRAME);
            level.player.velocity().setZero();
            level.player.setOnGround(true);
            lastY = wolf.position.y;
            last = wolf.state();
        }

        /**
         * He stands, jumps {@code jumpAt} frames into its first wind-up, jumps again toward the perch (left) {@code back} frames
         * into its recovery, lets go as it gathers or once he lands, and stands. Then the floor rule is checked.
         */
        /** He stands on the perch at x and, {@code wait} frames after it first bays, leaves it holding {@code key}. */
        Script(String room, float x, int wait, int key, boolean jumps) {
            this(room, x, -1, wait);
            level.player.position.y = PERCH - HERO_FRAME;
            hopKey = key;
            hopJump = jumps;
        }

        void step() {
            h.held.clear(); h.pressed.clear();
            if (hopKey != 0) {
                if (bayed >= 0 && frame >= bayed + back && !released) {
                    h.held.add(hopKey);
                    if (hopJump && jumped < 0) { jumped = frame; jump(); }
                }
            } else {
                if (windup >= 0 && frame == windup + jumpAt) jump();
                if (recovery >= 0 && frame >= recovery + back && !released) {
                    h.held.add(Input.Keys.A);
                    if (jumped < 0) { jumped = frame; jump(); }
                }
            }
            level.update(STEP);
            Wolf.State state = wolf.state();
            if (bayed < 0 && state == Wolf.State.BAY) bayed = frame;
            released |= hopKey != 0 && bayed >= 0 && frame > bayed + back + 5 && level.player.isOnGround() && !heroOnThePerch();
            if (windup < 0 && state == Wolf.State.WINDUP) windup = frame;
            if (windup >= 0 && recovery < 0 && state == Wolf.State.RECOVER) recovery = frame;
            released |= jumped >= 0 && (state == Wolf.State.POUNCE_COIL || frame > jumped + 5 && level.player.isOnGround());
            assertOnItsFloor(state);
            lastY = wolf.position.y;
            last = state;
            frame++;
        }

        private void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }

        /**
         * On its feet it stands on its leg's floor line; biting, recovering or dead it may be in the air, but where it holds still
         * from one frame to the next it is on that line too.
         */
        private void assertOnItsFloor(Wolf.State state) {
            if (wolf.isRemoved() || inFlight(state) || inFlight(last)) return;
            boolean mayFall = state == Wolf.State.BITE || state == Wolf.State.RECOVER || state == Wolf.State.DEAD || state == Wolf.State.BURN;
            if (mayFall && Math.abs(wolf.position.y - lastY) > .001f) return;
            assertEquals(line(room, wolf), wolf.floorY(), SLACK,
                () -> room + ": off its floor in " + state + " at x " + wolf.position.x + ", frame " + frame + ", jumps " + jumpAt + " and " + back);
        }

        private boolean inFlight(Wolf.State state) { return state == Wolf.State.POUNCE || state == Wolf.State.LEAP; }

        boolean heroOnThePerch() {
            Rectangle hero = level.player.hitboxBounds();
            return level.player.isOnGround() && Math.abs(hero.y + hero.height - PERCH) < SLACK;
        }
    }

    /**
     * The case seen in the running game: on the ridge floor at body x 6220 he jumps the first lunge, 1.2 s after its recovery
     * starts jumps back left on to the ledge, lets go as it coils and stands there. Its bite passes under him: it lands on the floor, never winds
     * up at him from the ledge, and gives him up.
     */
    @Test void aJumpBiteOverTheLedgeComesDownToTheFloorAndItDoesNotAttackFromTheLedge() {
        // Before D166 the case came from x 6220 at 22 frames (0.37 s) into the recovery, with D166 at 72; since D167 (the ledge 64 px
        // up) it comes from x 6250 at 18. The sweep below keeps the early returns (BACKS 18 to 30) under the floor rule. Since
        // D170 his first jump is 6 frames after the commit, not 18: the halved wind-up is over after 15.
        Script s = new Script("forest-ridge", RIDGE_X + 658, 6, 18);
        boolean pounced = false, gaveUp = false;
        int onLedge = 0, falling = 0, landed = 0;
        while (s.frame < SECOND * 20 && !gaveUp) {
            s.step();
            assertFalse(s.level.player.isGotHit(), "never bitten: frame " + s.frame);
            pounced |= s.wolf.state() == Wolf.State.POUNCE;
            if (s.heroOnThePerch()) onLedge++;
            if (s.wolf.state() == Wolf.State.RECOVER) {
                boolean inTheAir = s.wolf.floorY() < FLOOR - 2;
                assertEquals(inTheAir ? LEAP_FRAME : SHAKE_FRAME, s.wolf.frameIndex(),
                    "recovering, feet at " + s.wolf.floorY() + ", frame " + s.frame);
                if (inTheAir) falling++;
                else landed++;
            }
            gaveUp = pounced && s.wolf.state() == Wolf.State.TROT;
        }
        assertTrue(pounced && onLedge > SECOND && gaveUp, "it leapt, he stood on the ledge and it gave him up: " + pounced + " " + onLedge + " " + gaveUp);
        assertTrue(falling > 0 && landed > 0, "it recovered both while falling and on the floor: " + falling + " " + landed);
    }

    @Sweep
    @Test void inBothRoomsItNeverRestsAnywhereButItsFloorAfterJumpBitesOffAndOntoThePerch() {
        for (String room : new String[]{"forest-glade", "forest-ridge"}) {
            float from = room.equals("forest-glade") ? GLADE_FROM : RIDGE_FROM;
            int pounces = 0;
            for (float x = from; x <= from + SPAN; x += X_STEP)
                for (int jumpAt : FIRST_JUMPS)
                    for (int back : BACKS)
                        if (runsToAJumpBite(new Script(room, x, jumpAt, back))) pounces++;
            if (room.equals("forest-ridge"))
                for (float x = RIDGE_PERCH_FROM; x <= RIDGE_PERCH_FROM + PERCH_SPAN; x += PERCH_STEP)
                    for (int wait : HOP_WAITS)
                        for (int key : new int[]{Input.Keys.A, Input.Keys.D})
                            for (boolean jumps : new boolean[]{false, true})
                                if (runsToAJumpBite(new Script(room, x, wait, key, jumps))) pounces++;
            assertTrue(pounces > 20, room + ": the sweep does set off jump bites: " + pounces);
        }
    }

    /** Runs the script for 12 s, or until he is hit or leaves; true when the wolf made a jump bite. */
    private boolean runsToAJumpBite(Script s) {
        boolean pounced = false;
        while (s.frame < SECOND * 12 && !s.level.player.isGotHit() && !s.level.atRoomExit()) {
            s.step();
            pounced |= s.wolf.state() == Wolf.State.POUNCE;
        }
        return pounced;
    }

    /** Runs the script and kills the wolf {@code after} frames into its first jump bite; true when it died, its body then checked. */
    private boolean killedInAJumpBite(Script s, int after) {
        int pounce = -1;
        while (s.frame < SECOND * 12 && !s.level.player.isGotHit() && !s.wolf.isDefeated()) {
            s.step();
            if (pounce < 0 && s.wolf.state() == Wolf.State.POUNCE) pounce = s.frame;
            if (pounce >= 0 && s.frame == pounce + after) s.wolf.collidedWithActor(true);
        }
        if (!s.wolf.isDefeated()) return false;
        settle(s);
        return true;
    }

    /** Killed at any quarter of its jump bite or after it, or anywhere along a route leap, the body comes down to a floor of its route. */
    @Sweep
    @Test void aBodyKilledInTheAirComesDownToItsFloorInBothRooms() {
        for (String room : new String[]{"forest-glade", "forest-ridge"}) {
            int killed = 0;
            float from = room.equals("forest-glade") ? GLADE_FROM : RIDGE_FROM;
            for (float x = from; x <= from + SPAN; x += X_STEP / 2)
                for (int after = 0; after <= 30; after += 6) for (int back : KILL_BACKS)
                    if (killedInAJumpBite(new Script(room, x, FIRST_JUMPS[1], back), after)) killed++;
            if (room.equals("forest-ridge"))
                for (float x = RIDGE_PERCH_FROM; x <= RIDGE_PERCH_FROM + PERCH_SPAN; x += PERCH_STEP / 2)
                    for (int after = 0; after <= 30; after += 6) for (int key : new int[]{Input.Keys.A, Input.Keys.D})
                        if (killedInAJumpBite(new Script(room, x, 12, key, false), after)) killed++;
            assertTrue(killed > 20, room + ": bodies were looked at: " + killed);
        }
        for (int leap = 0; leap < 2; leap++)
            for (int after = 0; after < 18; after++) {
                Script s = new Script("forest-ridge", RIDGE_X + 616, -1, SECOND * 60);
                s.level.player.position.y = PERCH - HERO_FRAME; // watching from the ledge while it comes down its two links
                int seen = 0, into = -1;
                while (s.frame < SECOND * 12 && !s.wolf.isDefeated()) {
                    boolean leaping = s.wolf.state() == Wolf.State.LEAP;
                    s.step();
                    if (!leaping && s.wolf.state() == Wolf.State.LEAP && seen++ == leap) into = 0;
                    else if (into >= 0) into++;
                    if (into == after) s.wolf.collidedWithActor(true);
                }
                assertTrue(s.wolf.isDefeated(), "killed in leap " + leap + ", " + after + " frames in");
                settle(s);
            }
    }

    /** Two seconds on, the body lies still on its leg's floor line. */
    private void settle(Script s) {
        for (int f = 0; f < SECOND * 2; f++) s.step();
        assertEquals(Wolf.State.DEAD, s.wolf.state());
        assertEquals(line(s.room, s.wolf), s.wolf.floorY(), SLACK, s.room + ": the body lies at x " + s.wolf.position.x);
    }
}
