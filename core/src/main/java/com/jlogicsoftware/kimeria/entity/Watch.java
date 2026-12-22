package com.jlogicsoftware.kimeria.entity;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.List;
import java.util.Map;

/**
 * The eyes of a thing that punishes moving (D250), shared by the forest's owl and the caves' crystal (D311): a clock that starts with
 * the room, shut for {@link #SHUT_SECONDS}, then the shared warning ({@link TrapWarnings#DEFAULT_WARNING_SECONDS}, longer with the
 * assist, sampled afresh every cycle), then open for {@link #OPEN_SECONDS}; its sight, a straight line to the hero that no solid cuts
 * (one-way platforms do not hide him), within {@link #SIGHT_RANGE} px along x; the first time it sees him; and the load checks of the
 * place it watches from. Each owner decides what it looks like, sounds like and does about a hero who moves. World Y grows downward.
 */
public final class Watch {
    public enum Part { SHUT, WARNING, OPEN }

    /** Sight, along x from the eyes to the hero's centre; the same on every try (it must not see farther than the player does, 320 px in view). */
    public static final float SIGHT_RANGE = 256;
    /** The warning is heard this far along x (before it can see him). */
    public static final float HEARING_RANGE = 384;
    public static final float SHUT_SECONDS = 2.4f, OPEN_SECONDS = 1.2f;
    /** The clock's length with the base warning: where {@code phase} wraps (the longer assist only makes the warning longer). */
    public static final float CYCLE_SECONDS = SHUT_SECONDS + TrapWarnings.DEFAULT_WARNING_SECONDS + OPEN_SECONDS;
    /** The first look at the hero (not scaled by the assist). */
    public static final float NOTICE_SECONDS = .5f;
    /** The strike, from the watcher onto the hero (not scaled by the assist: the warning came before he moved). */
    public static final float STRIKE_SECONDS = .35f;
    /** The load check: the floor under the watcher lies at least this far below its feet line. */
    public static final float MIN_HEIGHT = 64;
    /** The load check: a standing place (a spawn) within the sight plus this much, and not hidden by a solid, fails (px). */
    public static final float SPAWN_CLEARANCE = 32;

    /** Sight is traced from the eyes to the hero's head, chest or feet in steps this long (px); the 2 px probe is as the magpie's. */
    private static final float SIGHT_STEP = 4, HEAD_INSET = 3, FEET_INSET = 3, PROBE = 2, PROBE_HALF = 1;

    private final TrapWarnings warnings;
    private final float phase;
    private final Rectangle probeScratch = new Rectangle();
    private Part part;
    private float clock, warning, notice;
    private boolean noticed, looking;

    public Watch(TrapWarnings warnings, float phase) {
        this.warnings = warnings;
        this.phase = phase;
        restart();
    }

    /** As the room starts it (on entry, a retry, a revisit): nobody seen, the clock {@code phase} seconds into its cycle. */
    public void restart() {
        noticed = looking = false;
        notice = 0;
        part = Part.SHUT;
        clock = phase;
        warning = duration();
        if (clock >= SHUT_SECONDS) { part = Part.WARNING; clock -= SHUT_SECONDS; }
        if (part == Part.WARNING && clock >= warning) { part = Part.OPEN; clock -= warning; }
    }

    /** After a strike: shut again, from the start of the cycle. */
    public void shut() {
        part = Part.SHUT;
        clock = 0;
        looking = false;
        warning = duration();
    }

    private float duration() { return warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS); }

    /** One step of the clock, the overshoot of a frame kept. True when the warning begins in it. */
    public boolean tick(float dt) {
        boolean begins = false;
        clock += dt;
        if (part == Part.SHUT && clock >= SHUT_SECONDS) {
            clock -= SHUT_SECONDS;
            part = Part.WARNING;
            warning = duration();
            begins = true;
        }
        if (part == Part.WARNING && clock >= warning) { clock -= warning; part = Part.OPEN; }
        if (part == Part.OPEN && clock >= OPEN_SECONDS) { clock -= OPEN_SECONDS; part = Part.SHUT; }
        return begins;
    }

    public Part part() { return part; }
    /** The time into the current part of the clock. */
    public float clock() { return clock; }
    /** The length of this cycle's warning. */
    public float warningTotal() { return warning; }
    public float phase() { return phase; }

    /** The first look runs out by {@code dt}. */
    public void fade(float dt) { notice = Math.max(0, notice - dt); }

    /** Looks at the hero it can see, or away. True the first time it sees him: the first look begins. */
    public boolean look(boolean inSight) {
        looking = inSight;
        if (!inSight || noticed) return false;
        noticed = true;
        notice = NOTICE_SECONDS;
        return true;
    }

    /** Looks away: a strike is on, or the watcher is dead. */
    public void lookAway() { looking = false; }

    /** True once the hero has been seen in range. */
    public boolean noticed() { return noticed; }
    /** True while it is turned to the hero. */
    public boolean looking() { return looking; }
    /** Seconds of the first look left (0 outside it). */
    public float noticeLeft() { return notice; }

    public static boolean inRange(Rectangle hero, float eyeX) { return Math.abs(hero.x + hero.width / 2f - eyeX) <= SIGHT_RANGE; }

    /** True when a straight line from the eyes to the hero's head, chest or feet is cut by no solid (a missing room is a wall). */
    public boolean sees(RoomGround ground, float eyeX, float eyeY, Rectangle hero) {
        float hx = hero.x + hero.width / 2f;
        return clearLine(ground, eyeX, eyeY, hx, hero.y + hero.height / 2f) || clearLine(ground, eyeX, eyeY, hx, hero.y + HEAD_INSET)
            || clearLine(ground, eyeX, eyeY, hx, hero.y + hero.height - FEET_INSET);
    }

    private boolean clearLine(RoomGround ground, float fromX, float fromY, float toX, float toY) {
        return clearLine(ground, probeScratch, fromX, fromY, toX, toY);
    }

    /**
     * True when no solid of {@code ground} lies on the line between the two points, traced in steps of {@link #SIGHT_STEP} (a missing
     * room is a wall). {@code probe} is overwritten.
     */
    public static boolean clearLine(RoomGround ground, Rectangle probe, float fromX, float fromY, float toX, float toY) {
        if (ground == null) return false;
        int steps = steps(fromX, fromY, toX, toY);
        for (int i = 1; i < steps; i++) if (ground.blocksObject(probeAt(probe, fromX, fromY, toX, toY, i, steps), false)) return false;
        return true;
    }

    private static int steps(float fromX, float fromY, float toX, float toY) {
        return Math.max(1, (int) Math.ceil(Math.max(Math.abs(toX - fromX), Math.abs(toY - fromY)) / SIGHT_STEP));
    }

    private static Rectangle probeAt(Rectangle probe, float fromX, float fromY, float toX, float toY, int i, int steps) {
        return probe.set(fromX + (toX - fromX) * i / steps - PROBE_HALF, fromY + (toY - fromY) * i / steps - PROBE_HALF, PROBE, PROBE);
    }

    // ---- load-time checks (D250) ---------------------------------------------------------------------------------------------

    /**
     * Reads the optional {@code phase} property strictly: empty or missing is 0; otherwise a finite number of seconds from 0 up to
     * (not including) {@link #CYCLE_SECONDS}. NaN when it is anything else.
     */
    public static float parsePhase(String text) {
        if (text == null || text.isEmpty()) return 0;
        try {
            float value = Float.parseFloat(text.trim());
            return Float.isFinite(value) && value >= 0 && value < CYCLE_SECONDS ? value : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    /** Null when {@code phase} can be read, else what is wrong with it. */
    public static String phaseProblem(String phase) {
        return Float.isNaN(parsePhase(phase)) ? "has a phase property that is not a number of seconds from 0 to under " + CYCLE_SECONDS : null;
    }

    /**
     * The checks of the place a watcher stands, its 32 px frame's top left at ({@code x}, {@code y}) and its body {@code bodyX} to
     * {@code bodyX + bodyWidth} across: not inside a solid; on rock ({@code ledge}), a ledge whose top lies on its feet line under its
     * whole body; the first floor under it at least {@link #MIN_HEIGHT} px lower; and no standing place that is a spawn (the entrance
     * body, a checkpoint, the return portal) within {@link #SIGHT_RANGE} plus {@link #SPAWN_CLEARANCE} px along x is in its sight from
     * ({@code eyeX}, {@code eyeY}): the hero is never seen the moment he appears. {@code floors}: every collision box a body can land on;
     * {@code solids}: those that stop a body or a line. Null when the place is fine, else what is wrong.
     */
    public static String placeProblem(Rectangle frame, float bodyX, float bodyWidth, float eyeX, float eyeY, boolean ledge,
                                      List<Rectangle> floors, List<Rectangle> solids, Map<String, Rectangle> standing) {
        for (Rectangle solid : solids) if (solid.overlaps(frame)) return "stands inside a solid";
        float feet = frame.y + frame.height, left = frame.x + bodyX, right = left + bodyWidth, top = Float.MAX_VALUE;
        float ledgeLeft = Float.MAX_VALUE, ledgeRight = -Float.MAX_VALUE;
        for (Rectangle f : floors) {
            if (!(f.x < right && f.x + f.width > left && f.y >= feet - 1f)) continue;
            if (ledge && f.y <= feet + 1f) { ledgeLeft = Math.min(ledgeLeft, f.x); ledgeRight = Math.max(ledgeRight, f.x + f.width); continue; }
            top = Math.min(top, f.y);
        }
        if (ledge && (ledgeLeft > left || ledgeRight < right)) return "has no ledge of rock under its feet for its whole body to stand on";
        if (top == Float.MAX_VALUE) return "has no floor under it, lower than its feet";
        if (top - feet < MIN_HEIGHT) return "must sit at least " + (int) MIN_HEIGHT + " px over its floor, not " + (int) (top - feet);
        float reach = SIGHT_RANGE + SPAWN_CLEARANCE;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            String name = place.getKey();
            if (name.equals("exit")) continue;
            Rectangle box = place.getValue();
            float hx = box.x + box.width / 2f;
            if (Math.abs(hx - eyeX) > reach) continue;
            if (clear(eyeX, eyeY, hx, box.y + box.height / 2f, solids) || clear(eyeX, eyeY, hx, box.y + HEAD_INSET, solids)
                || clear(eyeX, eyeY, hx, box.y + box.height - FEET_INSET, solids)) return "sees the " + name + " (within " + (int) reach + " px, in the open)";
        }
        return null;
    }

    /** The load-time twin of {@link #clearLine}: no solid on the line, traced in the same steps with the same probe. */
    private static boolean clear(float fromX, float fromY, float toX, float toY, List<Rectangle> solids) {
        int steps = steps(fromX, fromY, toX, toY);
        Rectangle probe = new Rectangle();
        for (int i = 1; i < steps; i++) {
            probeAt(probe, fromX, fromY, toX, toY, i, steps);
            for (Rectangle solid : solids) if (solid.overlaps(probe)) return false;
        }
        return true;
    }
}
