package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * A scripted hero for a side room (#960, D173): he acts on what he sees, with the ordinary controls, one step after another. A step ends
 * when its own condition holds; the steps that need timing ({@link #jump}, {@link #swing}, {@link #waitFor}) are moved by the hero's
 * imprecision: {@code shifts[k]} frames for the k-th timed step, early (negative) or late (positive). A step that runs to a place
 * ({@code walkTo}, a jump from a place) is moved by that many frames of walking, {@link #WALK} px a frame, so the early hero goes
 * and jumps farther back and the late one farther on; a step that waits for an event is moved in time. Where he steers in the air
 * he judges by eye, exactly. World Y grows downward; x are room x.
 */
final class CaveHero {
    /** Px the hero walks in one frame (D166: 129 px/s). */
    static final float WALK = Player.MOVE_SPEED / 60f;

    private interface Step { /** True when the step is over; may add keys. */ boolean run(CaveHero hero, Set<Integer> held, Set<Integer> pressed); }

    private final List<Step> steps = new ArrayList<>();
    private final int[] shifts;
    private final Level level;
    private final float roomX;
    private int delay, current, timed, frame, stepFrames;
    private boolean fresh = true;

    CaveHero(Level level, int delay, int[] shifts) {
        this.level = level;
        this.delay = delay;
        this.shifts = shifts;
        roomX = level.ground.bounds().x;
    }

    // ---- reading the hero ----

    float centre() { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2 - roomX; }
    float feet() { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }
    boolean ground() { return level.player.isOnGround(); }
    int frame() { return frame; }

    private int shift() { return shifts == null || timed >= shifts.length ? 0 : shifts[timed]; }

    // ---- building the route ----

    /** Holds right until the body's centre is at {@code x}. */
    CaveHero walkTo(float x) {
        steps.add((h, held, pressed) -> {
            if (h.centre() >= x) return true;
            held.add(Input.Keys.D);
            return false;
        });
        return this;
    }

    /** Holds left until the body's centre is at {@code x}. */
    CaveHero walkBackTo(float x) {
        steps.add((h, held, pressed) -> {
            if (h.centre() <= x) return true;
            held.add(Input.Keys.A);
            return false;
        });
        return this;
    }

    /**
     * Runs on right to {@code at} (moved by the shift), jumps there with the right key held and steers: right until the centre has reached
     * {@code target}, then straight down. Over when he stands on the ground again.
     */
    CaveHero jump(float at, float target) { return jump(at, target, true, Float.NaN); }

    /** As {@link #jump(float, float)}; with {@code expectFeet} the hero has missed (see {@link #missed}) when he lands anywhere but at that height. */
    CaveHero jump(float at, float target, float expectFeet) { return jump(at, target, true, expectFeet); }

    /** As {@link #jump(float, float)}, for a jump on to something he can run against: if it stops him short of a late take-off he jumps from there, as a player would. */
    CaveHero jumpAgainst(float at, float target) { return jump(at, target, true, Float.NaN, true); }

    CaveHero jump(float at, float target, boolean timedStep, float expectFeet) { return jump(at, target, timedStep, expectFeet, false); }

    private CaveHero jump(float at, float target, boolean timedStep, float expectFeet, boolean stops) {
        int[] state = {0, -1};   // 0 running, 1 in the air; frames in the air
        float[] last = {Float.NaN};
        int k = timedStep ? timed++ : -1;
        steps.add((h, held, pressed) -> {
            int e = !timedStep || shifts == null || k >= shifts.length ? 0 : shifts[k];
            if (state[0] == 0) {
                boolean stopped = stops && h.centre() >= at && h.centre() - last[0] < WALK / 4;
                last[0] = h.centre();
                if (h.centre() >= at + e * WALK || stopped) {
                    held.add(Input.Keys.J);
                    pressed.add(Input.Keys.J);
                    held.add(Input.Keys.D);
                    state[0] = 1;
                    state[1] = 0;
                } else held.add(Input.Keys.D);
                return false;
            }
            state[1]++;
            if (state[1] > 3 && h.ground()) {
                if (!Float.isNaN(expectFeet) && Math.abs(h.feet() - expectFeet) > 2) h.missed = true;
                return true;
            }
            if (h.centre() < target) held.add(Input.Keys.D);
            return false;
        });
        return this;
    }

    /** True once a jump with an expected landing height came down anywhere else. */
    boolean missed() { return missed; }

    private boolean missed;

    /** A jump straight up from where he stands (or running on, keys {@code run}), steering to {@code target}. */
    CaveHero hop(float target) {
        int[] state = {0, 0};
        timed++;
        int k = timed - 1;
        steps.add((h, held, pressed) -> {
            int e = shifts == null || k >= shifts.length ? 0 : shifts[k];
            if (state[0] == 0) {
                if (h.stepFrames() < Math.max(0, e)) return false;
                held.add(Input.Keys.J);
                pressed.add(Input.Keys.J);
                state[0] = 1;
                return false;
            }
            state[1]++;
            if (state[1] > 3 && h.ground()) return true;
            if (h.centre() < target) held.add(Input.Keys.D);
            return false;
        });
        return this;
    }

    /** Stands until {@code condition} holds, then {@code shift} more frames (a negative shift is treated as zero: he cannot act before he sees it). */
    CaveHero waitFor(BooleanSupplier condition) {
        int k = timed++;
        int[] seen = {-1};
        steps.add((h, held, pressed) -> {
            if (seen[0] < 0) {
                if (!condition.getAsBoolean()) return false;
                seen[0] = 0;
            }
            int e = shifts == null || k >= shifts.length ? 0 : shifts[k];
            return seen[0]++ >= Math.max(0, e);
        });
        return this;
    }

    /** Stands for {@code frames} frames (not timed). */
    CaveHero stand(int frames) {
        steps.add((h, held, pressed) -> h.stepFrames() >= frames);
        return this;
    }

    /** One sword press, moved by the shift in frames (a late shift is a late swing). */
    CaveHero swing() {
        int k = timed++;
        steps.add((h, held, pressed) -> {
            int e = shifts == null || k >= shifts.length ? 0 : shifts[k];
            if (h.stepFrames() < Math.max(0, e)) return false;
            pressed.add(Input.Keys.K);
            return true;
        });
        return this;
    }

    /** A step of the caller's own: it gets this hero and the key sets and says whether it is over. */
    CaveHero then(Custom step) {
        steps.add(step::run);
        return this;
    }

    interface Custom { boolean run(CaveHero hero, Set<Integer> held, Set<Integer> pressed); }

    /** The shift of the next timed step, frames, for custom steps. */
    int nextShift() { return shifts == null || timed >= shifts.length ? 0 : shifts[timed]; }

    /** Marks the next custom step timed and returns its shift. */
    int takeShift() { int s = nextShift(); timed++; return s; }

    int stepFrames() { return stepFrames; }
    Level level() { return level; }
    float roomX() { return roomX; }

    // ---- driving ----

    /** True when the whole route has been played. */
    boolean done() { return current >= steps.size(); }

    /** Adds this frame's keys to {@code held} and {@code pressed}; the caller clears both every frame. */
    void drive(Set<Integer> held, Set<Integer> pressed) {
        frame++;
        if (delay > 0) { delay--; return; }
        if (current >= steps.size()) return;
        if (steps.get(current).run(this, held, pressed)) { current++; stepFrames = 0; } else stepFrames++;
    }

    int stepIndex() { return current; }
}
