package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The wolf never comes to rest off its floor (#525, D165), through the real maps of both wolf rooms: what {@link WolfFloorTest} (alive) and
 * {@link WolfBodyFloorTest} (killed in the air) share, the scripted hero and the floor rule checked in every frame of his run. World Y grows
 * downward: the floor top is y 304, the ridge's mounds y 288, both perches y 240 (272 before D167).
 */
abstract class WolfFloorRuns {
    protected static final float GLADE_X = RoomEdge.x("forest-3", "forest-glade");
    protected static final float RIDGE_X = RoomEdge.x("forest-3", "forest-ridge");
    protected static final float STEP = HeadlessLevelHarness.STEP;
    protected static final float FLOOR = 304, MOUND = 288, PERCH = 240, SLACK = .5f;
    protected static final int SECOND = 60;
    /** The hero's frame x is his body's left edge less this; his frame's height. */
    protected static final float BODY_LEFT = HeroBody.LEFT, HERO_FRAME = 48;
    /** The wolf sheet's recovery and leap frames. */
    protected static final int SHAKE_FRAME = 14, LEAP_FRAME = 19;
    /** Each room's sweep starts him standing at these body x, left edge: from its perch to past the near end of it. */
    protected static final float GLADE_FROM = GLADE_X + 536, RIDGE_FROM = RIDGE_X + 894, SPAN = 128, X_STEP = 4;
    /**
     * Since D167 (perches 64 px up) the ridge sweep's jumps back from the floor set off only 18 jump bites, wherever the ledge
     * stands, so on the ridge it also starts him on the ledge: once it bays he waits {@code HOP_WAITS} frames, then leaves it to
     * either side, walking or jumping. The glade needs no such start: its branch reaches far enough toward the trunk.
     */
    protected static final float RIDGE_PERCH_FROM = RIDGE_X + 892, PERCH_SPAN = 48, PERCH_STEP = 8;
    protected static final int[] HOP_WAITS = {0, 12, 30};
    /** His first jump, in frames after the commit, inside the 15-frame wind-up (6 and 18 before D170 halved it). */
    protected static final int[] FIRST_JUMPS = {3, 6};

    protected final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** The floor line of the wolf's leg: the glade has one floor; the ridge's two upper legs are its mounds. */
    protected static float line(String room, Wolf w) { return room.equals("forest-glade") || w.leg() == 0 ? FLOOR : MOUND; }

    /** The scripted hero and what the wolf did before: the frames of its first wind-up and recovery, of his second jump. */
    protected final class Script {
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

        /** He stands on the perch at x and, {@code wait} frames after it first bays, leaves it holding {@code key}. */
        Script(String room, float x, int wait, int key, boolean jumps) {
            this(room, x, -1, wait);
            level.player.position.y = PERCH - HERO_FRAME;
            hopKey = key;
            hopJump = jumps;
        }

        /**
         * He stands, jumps {@code jumpAt} frames into its first wind-up, jumps again toward the perch (left) {@code back} frames
         * into its recovery, lets go as it gathers or once he lands, and stands. Then the floor rule is checked.
         */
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
}
