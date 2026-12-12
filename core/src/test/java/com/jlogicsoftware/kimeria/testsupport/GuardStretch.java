package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;

/**
 * The stretch after the beetle in {@code forest-1-guard} (#973, D271), as a scripted hero crosses it: a 48 px pit (x 2816-2864), 80 px of floor, then a
 * 256 px pit (x 2944-3200) crossed by two stacked one-way shelves (tops y 240 and 176, 64 px apart; x 2984-3016 and 3056-3088) and the far floor with the
 * exit. The hero jumps the first pit from its lip, the floor to the first shelf from {@link #SHELF_A_TAKE_OFF}, the first shelf to the second from
 * {@link #SHELF_B_TAKE_OFF} and leaves the second from {@link #LEAVE_TAKE_OFF} (body centre x), always with a fresh jump press.
 */
public final class GuardStretch {
    public static final float FLOOR = 304, PIT1_LEFT = 2816, PIT1_TAKE_OFF = 12, PIT2_LEFT = 2944, PIT2_RIGHT = 3200, SHELF_A_TOP = 240, SHELF_B_TOP = 176;
    public static final float SHELF_A_TAKE_OFF = 2908, SHELF_B_TAKE_OFF = 3004, LEAVE_TAKE_OFF = 3078;

    private GuardStretch() {}

    /**
     * Whether the hero should press jump now. {@code leaveFirst} is where he leaves the first shelf (NaN: {@link #SHELF_B_TAKE_OFF}); {@code skipShelves}
     * is a hero who never jumps the second pit.
     */
    public static boolean jump(Rectangle body, boolean onGround, float leaveFirst, boolean skipShelves) {
        if (!onGround) return false;
        float feet = body.y + body.height, centre = body.x + body.width / 2f, right = body.x + body.width;
        if (feet > FLOOR - 1) return right >= PIT1_LEFT - PIT1_TAKE_OFF && body.x < PIT1_LEFT || !skipShelves && centre >= SHELF_A_TAKE_OFF && centre < PIT2_RIGHT;
        if (Math.abs(feet - SHELF_A_TOP) < 1) return centre >= (Float.isNaN(leaveFirst) ? SHELF_B_TAKE_OFF : leaveFirst);
        if (Math.abs(feet - SHELF_B_TOP) < 1) return centre >= LEAVE_TAKE_OFF;
        return false;
    }
}
