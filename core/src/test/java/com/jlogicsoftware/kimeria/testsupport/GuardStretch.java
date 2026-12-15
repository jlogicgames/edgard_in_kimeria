package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.world.Level;

/**
 * The stretch after the beetle in {@code forest-1-guard} (#973, D271), as a scripted hero crosses it: a 48 px pit (x 2816-2864), 80 px of floor, then a
 * 256 px pit (x 2944-3200) crossed by two stacked one-way shelves (tops y 240 and 176, 64 px apart; x 2984-3016 and 3056-3088) and the far floor with the
 * exit. The hero jumps the first pit from its lip, the floor to the first shelf from {@link #SHELF_A_TAKE_OFF}, the first shelf to the second from
 * {@link #SHELF_B_TAKE_OFF} and leaves the second from {@link #LEAVE_TAKE_OFF} (body centre x), always with a fresh jump press. The pit bat (id 5611,
 * bobbing at x 3232 between y 140 and 270, over the landing of the leap) is crossed in its window: the hero waits on the second shelf until {@link BatWatch#clear}.
 */
public final class GuardStretch {
    private static final float GUARD_ROOM_X = RoomEdge.x("forest-1", "forest-1-guard");
    public static final float FLOOR = 304, PIT1_LEFT = GUARD_ROOM_X + 704, PIT1_TAKE_OFF = 12, PIT2_LEFT = GUARD_ROOM_X + 832, PIT2_RIGHT = GUARD_ROOM_X + 1088, SHELF_A_TOP = 240, SHELF_B_TOP = 176;
    public static final float SHELF_A_TAKE_OFF = GUARD_ROOM_X + 796, SHELF_B_TAKE_OFF = GUARD_ROOM_X + 892, LEAVE_TAKE_OFF = GUARD_ROOM_X + 966;

    /**
     * The bat's clear window for the leap from the second shelf (found by sweeping every phase, {@code Forest1CombatTest}): the hero comes down through the bat's
     * column 1.2 s after he leaves the shelf, so the bat must be above his body then. It is when the bat rises (it will be 60 px higher by then) or sinks while
     * its body top is at most {@link #CLEAR_SINKING_Y}. World Y grows downward.
     */
    public static final float CLEAR_SINKING_Y = 160;
    /** How far before the leaving point (body centre x) a hero who waits for the bat stops on the second shelf. */
    public static final float WAIT_BEFORE = 4;

    private GuardStretch() {}

    /** Watches the room's pit bat frame by frame; call {@link #observe} once per frame. */
    public static final class BatWatch {
        private boolean present, sinking;
        private float y = Float.NaN;

        public void observe(Level level) {
            Bat bat = null;
            for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Bat b && !b.isDefeated()) { bat = b; break; }
            present = bat != null;
            if (!present) return;
            float now = bat.hitboxBounds().y;
            if (!Float.isNaN(y) && now != y) sinking = now > y;
            y = now;
        }

        /** The bat's body top y in the last frame observed (NaN before the first). */
        public float y() { return y; }

        /** True while the bat sinks (its y grows). */
        public boolean sinking() { return sinking; }

        /** True when the leap from the second shelf will not meet the bat: it is gone, or it rises or still sinks high ({@link #CLEAR_SINKING_Y}). */
        public boolean clear() { return !present || !sinking || y <= CLEAR_SINKING_Y; }
    }

    /**
     * Whether the hero should press jump now. {@code leaveFirst} is where he leaves the first shelf (NaN: {@link #SHELF_B_TAKE_OFF}); {@code skipShelves}
     * is a hero who never jumps the second pit; {@code batClear} is {@link BatWatch#clear}, which the leap from the second shelf waits for.
     */
    public static boolean jump(Rectangle body, boolean onGround, float leaveFirst, boolean skipShelves, boolean batClear) {
        if (!onGround) return false;
        float feet = body.y + body.height, centre = body.x + body.width / 2f, right = body.x + body.width;
        if (feet > FLOOR - 1) return right >= PIT1_LEFT - PIT1_TAKE_OFF && body.x < PIT1_LEFT || !skipShelves && centre >= SHELF_A_TAKE_OFF && centre < PIT2_RIGHT;
        if (Math.abs(feet - SHELF_A_TOP) < 1) return centre >= (Float.isNaN(leaveFirst) ? SHELF_B_TAKE_OFF : leaveFirst);
        if (Math.abs(feet - SHELF_B_TOP) < 1) return centre >= LEAVE_TAKE_OFF && batClear;
        return false;
    }

    /** True while a hero on the second shelf, at the leaving point, stands still for the bat (he lets go of right). */
    public static boolean holds(Rectangle body, boolean onGround, boolean batClear) {
        float feet = body.y + body.height, centre = body.x + body.width / 2f;
        return onGround && Math.abs(feet - SHELF_B_TOP) < 1 && centre >= LEAVE_TAKE_OFF - WAIT_BEFORE && !batClear;
    }
}
