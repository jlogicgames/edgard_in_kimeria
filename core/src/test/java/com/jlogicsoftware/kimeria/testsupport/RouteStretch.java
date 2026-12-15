package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;

/**
 * The stretch between the bat and the lift in {@code forest-1-route} (#973, D271), as a scripted hero crosses it. The room lies at x 11744; the stretch
 * starts at room x 640 (map x 12384): 48 px of floor, step 1 (x 12432-12480, top y 272), step 2 (x 12480-12656, top y 240) with a thorn tuft in its far
 * part (x 12576-12592), step 3 (x 12656-12704, top y 208) and 48 px of floor before the lift. The hero jumps the floor onto step 2 from {@link #STEP_TAKE_OFF}
 * px before step 1's face, or, standing on step 1, onto step 2 from {@link #STEP_1_FAR} to {@link #STEP_1_NEAR} px before step 2's face (a jump is about 100 px
 * long, so that lands 17 px or more before the tuft; from the face itself it would land on it). He crosses the tuft and step 3 in one jump from
 * {@link #TUFT_FAR} to {@link #TUFT_NEAR} px before the tuft (step 3's face is 64 px past the tuft, so 6 to 18 px lands on the step and 24 or more falls
 * short of it). Positions are the body's right edge; every jump is a fresh press.
 */
public final class RouteStretch {
    public static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-route"), FLOOR = 304, TOP_1 = 272, TOP_2 = 240, TOP_3 = 208;
    public static final float STEP_1 = ROOM_X + 688, STEP_2 = ROOM_X + 736, TUFT = ROOM_X + 832, STEP_3 = ROOM_X + 912, STEP_3_END = ROOM_X + 960;
    public static final float STEP_TAKE_OFF = 16, TUFT_FAR = 18, TUFT_NEAR = 6, STEP_1_FAR = 22, STEP_1_NEAR = 10;

    private RouteStretch() {}

    /**
     * Whether the hero, standing too close to a take-off window's end (a hop over the bat landed him on step 1 at its face, or a jump from
     * step 1's face landed him 3 px from the tuft), should step back left first: a hero a few px short of the tuft jumps onto it.
     */
    public static boolean back(Rectangle body, boolean onGround) {
        if (!onGround) return false;
        float feet = body.y + body.height, right = body.x + body.width;
        if (Math.abs(feet - TOP_1) < 1) return right >= STEP_2 - STEP_1_NEAR;
        if (Math.abs(feet - TOP_2) < 1) return right >= TUFT - TUFT_NEAR && right < TUFT;
        return false;
    }

    /** Whether the hero, walking right, should press jump now (up to the step's face itself: a hero who landed at the wall still jumps). */
    public static boolean jump(Rectangle body, boolean onGround) {
        if (!onGround) return false;
        float feet = body.y + body.height, right = body.x + body.width;
        if (feet > FLOOR - 1) return right >= STEP_1 - STEP_TAKE_OFF && right <= STEP_1;
        if (Math.abs(feet - TOP_1) < 1) return right >= STEP_2 - STEP_1_FAR && right < STEP_2 - STEP_1_NEAR;
        if (Math.abs(feet - TOP_2) < 1) return right >= TUFT - TUFT_FAR && right < TUFT - TUFT_NEAR || right >= STEP_3 - STEP_TAKE_OFF && right <= STEP_3;
        return false;
    }
}
