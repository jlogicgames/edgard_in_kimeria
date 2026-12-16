package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.Set;

/**
 * The learned way out of {@code forest-1-guard-cave} (#960, D260): the hero acts on what he sees, with the ordinary controls. He runs
 * to the lip of the pit as the running platform comes to meet him and goes straight on to it; if it has already left he hops after it,
 * and if it is out of reach he waits for it to come back. He rides it, jumps up from it over the first bat and comes down on it again,
 * and further on leaps from it over the second bat on to the far floor, where he jumps the guard. Where he stops on the platform and how
 * far he steers in the air he judges by eye, exactly.
 * <p>His imprecision follows the den sweeps ({@code ForkDenEscapeTest}): the start of every action he times ({@link #ACTIONS}: going
 * for the platform, the jump, the leap, the jump over the guard) is that many frames early (negative) or late.
 * <p>A rider who is given no jumps stays on the platform and steps off it at the far end; the tests use him to show what the jumps are
 * for and what the sword does instead. World Y grows downward; x are room x.
 */
final class ForestGuardCaveRoute {
    /** Px the platform covers, and the hero walks, in one frame: what one frame of error is worth. */
    private static final float PLANK = 50f / 60f, WALK = Player.MOVE_SPEED / 60f;
    /** Frames from a take-off to the landing at the same height. */
    private static final int AIR_FRAMES = 53;
    /** Where on the near floor (his body's right edge, room x) he stops if the platform is not there. */
    private static final float LIP = 150;
    /** Where the far floor begins, and how near to it a jump off the platform no longer comes down on the platform: it is a leap over to the floor. */
    private static final float FAR_FLOOR = 384, LEAP_WITHIN = 64;
    /** The timed actions, the indices of {@code shifts}. */
    static final int BOARD = 0, FIRST_JUMP = 1, SECOND_JUMP = 2, GUARD = 3, ACTIONS = 4;
    /**
     * The learned numbers, room x. Boarding: the platform's left edge at which he goes for it while it comes ({@code BOARD_AT}) or
     * while it leaves ({@code HOP_AT}), walking on if its edge is at most {@code WALK_ON_AT} and hopping otherwise. Then the platform's
     * centre at which he jumps from it and at which he leaps (the rider without jumps steps off at {@code STEP_OFF_AT}), and his gap to
     * the guard when he jumps it.
     */
    static final float BOARD_AT = 176, HOP_AT = 210, WALK_ON_AT = 164, FIRST_JUMP_AT = 284, SECOND_JUMP_AT = 332, STEP_OFF_AT = 356, GUARD_GAP = 40;

    private enum Stage { WAIT, BOARDING, RIDE, OFF }

    private final int[] shifts;
    private final float[] jumpAt;
    private final float roomX;
    private final Escalator plank;
    private final RedMob guard;
    private Stage stage = Stage.WAIT;
    private int delay, jumps, airFrames = -1, frame, boardedAt = -1, atLipAt = -1;
    private boolean released, leaping, jumpedGuard;
    private float lastPlankX;

    /** {@code jumpAt}: where he jumps up from the platform, at most two; none for the rider who never jumps. {@code shifts} null: an exact hero. */
    ForestGuardCaveRoute(Level level, int delay, int[] shifts, float... jumpAt) {
        this.delay = delay;
        this.shifts = shifts;
        this.jumpAt = jumpAt;
        roomX = level.ground.bounds().x;
        Escalator found = null;
        for (int i = 0; i < level.ground.escalators.size(); i++) if (level.ground.escalators.get(i).position.x >= roomX) found = level.ground.escalators.get(i);
        plank = found;
        RedMob mob = null;
        for (var o : level.objects) if (o instanceof RedMob m) mob = m;
        guard = mob;
        lastPlankX = plank.position.x;
    }

    private int shift(int action) { return shifts == null ? 0 : shifts[action]; }

    /** The frame he reached the lip, and the frame he first stood on the platform; -1 if never. */
    int atLipAt() { return atLipAt; }
    int boardedAt() { return boardedAt; }

    /** Adds this frame's keys to {@code held} (and {@code pressed}); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        float plankVelocity = Math.signum(plank.position.x - lastPlankX) * 50f;
        lastPlankX = plank.position.x;
        frame++;
        if (delay > 0) { delay--; return; }
        Rectangle body = level.player.hitboxBounds();
        float left = body.x - roomX, right = left + body.width, centre = left + body.width / 2;
        float plankLeft = plank.position.x - roomX, plankCentre = plankLeft + plank.size.x / 2;
        boolean ground = level.player.isOnGround();
        if (airFrames >= 0) {   // in the air over the pit: steer to where the platform will be, or all the way for a leap to the floor
            airFrames++;
            if (ground && airFrames > 5) { airFrames = -1; if (leaping && right >= FAR_FLOOR) stage = Stage.OFF; leaping = false; return; }
            if (leaping) { held.add(Input.Keys.D); return; }
            if (!released && centre >= plankCentre + plankVelocity * Math.max(0, AIR_FRAMES - airFrames) / 60f) released = true;
            if (!released) held.add(Input.Keys.D);
            return;
        }
        switch (stage) {
            case WAIT -> {   // run to the lip; go on if the platform is there or in reach, else stand and wait for it
                if (right < LIP) { held.add(Input.Keys.D); return; }
                if (atLipAt < 0) atLipAt = frame;
                boolean coming = plankVelocity < 0;
                if (coming ? plankLeft <= BOARD_AT - shift(BOARD) * PLANK : plankLeft <= HOP_AT - shift(BOARD) * PLANK) {
                    stage = Stage.BOARDING;
                    held.add(Input.Keys.D);
                    if (!coming && plankLeft > WALK_ON_AT) jump(held, pressed);
                }
            }
            case BOARDING -> {
                if (ground && level.player.currentEscalator() == plank && boardedAt < 0) boardedAt = frame;
                if (centre >= plankCentre) stage = Stage.RIDE;
                else held.add(Input.Keys.D);
            }
            case RIDE -> {
                if (ground && level.player.currentEscalator() == plank && boardedAt < 0) boardedAt = frame;
                if (plankVelocity <= 0) return;
                if (jumps < jumpAt.length && plankCentre >= jumpAt[jumps] + shift(FIRST_JUMP + jumps) * PLANK) {
                    leaping = plankCentre >= FAR_FLOOR - LEAP_WITHIN;
                    jump(held, pressed);
                    jumps++;
                } else if (plankCentre >= STEP_OFF_AT) {
                    stage = Stage.OFF;
                    held.add(Input.Keys.D);
                }
            }
            case OFF -> {
                held.add(Input.Keys.D);
                if (!jumpedGuard && ground && left > FAR_FLOOR && !guard.isDefeated() && guard.position.x - roomX - right <= GUARD_GAP + shift(GUARD) * WALK) {
                    held.add(Input.Keys.J);
                    pressed.add(Input.Keys.J);
                    jumpedGuard = true;
                }
            }
        }
    }

    private void jump(Set<Integer> held, Set<Integer> pressed) {
        held.add(Input.Keys.J);
        pressed.add(Input.Keys.J);
        airFrames = 0;
        released = false;
    }
}
