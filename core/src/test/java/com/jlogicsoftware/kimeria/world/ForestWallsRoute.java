package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.util.Set;

/**
 * The mastered route of {@code forest-walls} (#545, D116) with the ordinary controls, one frame at a time and no wall jump: climb the
 * three branches of the tree in front of the first wall (A1 x 848-880 y 240, A2 x 800-832 y 208, A3 x 848-880 y 144; the whole climb
 * stands 16 px higher since D167, so a branch over the floor leaves a 48 px passage), then leap from
 * A3's top branch, as the bat that flies up and down between the walls (#947) sinks, across the first wall (x 880-896) on to the second wall's top (x 976-992, y 192), where the Bat lies; walk off its
 * end on to the YellowMob (a stomp) and on to the RedMob and the exit. A second route climbs out of the gap between the walls by tree B
 * (branch B1 x 920-952 y 240). Shared by {@code ForestWallsTest} and {@code RoomReplayTest}. World Y grows downward; positions are
 * the body's centre x and its feet y (the body is 14 x 28 px).
 */
final class ForestWallsRoute {
    /** The left edge of the room (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", "forest-walls");
    /** Where the hero leaves the floor for A1, A1 for A2, A2 for A3 (body centre x), and where the leap leaves A3. */
    static final float FLOOR_JUMP = ROOM + 77f, A1_JUMP = ROOM + 116f, A2_JUMP = ROOM + 90f, LEAP = ROOM + 120f;
    /** Where he steers to in the air for A1, A2, A3 (body centre x). */
    static final float A1_LAND = ROOM + 128f, A2_LAND = ROOM + 80f, A3_LAND = ROOM + 128f;
    /** The platform tops: A1, A2, A3, wall 2, and B1. */
    static final float A1_TOP = 240f, A2_TOP = 208f, A3_TOP = 144f, WALL2_TOP = 192f, B1_TOP = 240f;
    private static final float SLACK = 0.5f, BAT_CLEAR_Y = 75f, BAT_CLEAR_LOW_Y = 135f;

    private final boolean fromGap;
    private final float leap;
    private int step;
    private boolean airborne;
    private float batWas = Float.NaN;
    private boolean batSinks;

    /** {@code fromGap}: the hero stands in the gap between the walls and climbs out by tree B instead. */
    ForestWallsRoute(boolean fromGap) { this(fromGap, LEAP); }

    /** {@code leap}: where the leap leaves A3 (body centre x): a late one (above x 867) overshoots the second wall. */
    ForestWallsRoute(boolean fromGap, float leap) { this.fromGap = fromGap; this.leap = leap; step = fromGap ? 10 : 0; }

    int step() { return step; }

    /** True once the hero has stood on the second wall's top. */
    boolean onWall2() { return step == 4; }

    /** Adds this frame's keys to {@code held} (and {@code pressed} for a jump); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle b = level.player.hitboxBounds();
        float cx = b.x + b.width / 2, feet = b.y + b.height;
        boolean ground = level.player.isOnGround();
        watchTheBat(level);
        switch (step) {
            case 0 -> go(held, pressed, ground, cx, feet, FLOOR_JUMP, A1_LAND, A1_TOP, false);
            case 1 -> go(held, pressed, ground, cx, feet, A1_JUMP, A2_LAND, A2_TOP, false);
            case 2 -> go(held, pressed, ground, cx, feet, A2_JUMP, A3_LAND, A3_TOP, false);
            case 3 -> {
                if (!airborne && ground && cx >= leap && !batSinks) return; // wait on the branch
                go(held, pressed, ground, cx, feet, leap, Float.NaN, WALL2_TOP, true);
            }
            case 10 -> go(held, pressed, ground, cx, feet, ROOM + 176f, ROOM + 200f, B1_TOP, false);
            case 11 -> go(held, pressed, ground, cx, feet, ROOM + 212f, ROOM + 248f, WALL2_TOP, false);
            default -> held.add(Input.Keys.D);
        }
        if (step == 3 && airborne && feet <= WALL2_TOP + SLACK && ground && cx >= ROOM + 234 && cx <= ROOM + 263) step = 4;
        if (step == 11 && airborne && ground && Math.abs(feet - WALL2_TOP) <= SLACK) step = 4;
    }

    /**
     * One hop: walk to {@code jumpX}, jump there, steer to {@code landX} in the air (NaN: keep going right) and finish when he stands
     * on {@code top}. {@code leap}: the last hop, which ends on the second wall's top.
     */
    private void go(Set<Integer> held, Set<Integer> pressed, boolean ground, float cx, float feet, float jumpX, float landX, float top, boolean leap) {
        boolean right = !(step == 1);
        if (!airborne) {
            if (ground && (right ? cx >= jumpX : cx <= jumpX)) {
                held.add(Input.Keys.J); pressed.add(Input.Keys.J); airborne = true;
                if (step != 11) steer(held, cx, landX, right);
            } else held.add(right ? Input.Keys.D : Input.Keys.A);
            return;
        }
        if (ground && Math.abs(feet - top) <= SLACK && !(step == 3 || step == 11)) { airborne = false; step++; return; }
        // Never touch a wall face in the air (it would be a wall grab): hold toward the second wall only once the feet are above its top.
        if (step == 11 && feet > WALL2_TOP) return;
        steer(held, cx, landX, right);
    }

    /** The leap is clear while the bat sinks, through the middle of its flight (from y 48 to 144), and always once it is gone; while it rises it meets him over the gap. */
    private void watchTheBat(Level level) {
        batSinks = true;
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Bat bat && !bat.isDefeated()) {
            batSinks = bat.getY() > batWas && batWas >= BAT_CLEAR_Y && batWas <= BAT_CLEAR_LOW_Y;
            batWas = bat.getY();
        }
    }

    private static void steer(Set<Integer> held, float cx, float landX, boolean right) {
        if (Float.isNaN(landX)) { held.add(Input.Keys.D); return; }
        if (right ? cx < landX : cx > landX) held.add(right ? Input.Keys.D : Input.Keys.A);
    }
}
