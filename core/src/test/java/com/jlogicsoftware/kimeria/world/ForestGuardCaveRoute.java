package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.Set;

/**
 * The learned way out of {@code forest-1-guard-cave} (#960, D260): the hero acts on what he sees, with the ordinary controls. He runs
 * up to the swarm over the lip of the pit and stands there until it is high and the running platform is there or in reach (#1103); then he
 * goes under the swarm on to the platform, or hops after it if it has just left. He rides it, jumps up from it over the first bat and comes
 * down on it again, and further on leaps from it over the second bat and the swarm behind the pit on to the far floor; there he stands until
 * the third bat rises past him, goes under it and jumps the guard. Where he stops on the platform and how
 * far he steers in the air he judges by eye, exactly.
 * <p>His imprecision follows the den sweeps ({@code ForkDenEscapeTest}): the start of every action he times ({@link #ACTIONS}: going
 * for the platform, the jump, the leap, going under the third bat, the jump over the guard) is that many frames early (negative) or late.
 * <p>A rider who is given no jumps stays on the platform and steps off it at the far end; the tests use him to show what the jumps are
 * for and what the sword does instead. World Y grows downward; x are room x.
 */
final class ForestGuardCaveRoute {
    /** Px the platform covers, and the hero walks, in one frame: what one frame of error is worth. */
    private static final float PLANK = 50f / 60f, WALK = Player.MOVE_SPEED / 60f;
    /** Frames from a take-off to the landing at the same height. */
    private static final int AIR_FRAMES = 53;
    /** Where the two flyers he waits for hang, room x. */
    static final float LIP_SWARM_X = 122, THIRD_BAT_X = 476;
    /** Where on the near floor (his body's right edge, room x) he waits, in front of the swarm over the lip, and where he leaves the floor. */
    static final float STAND = 118, LIP = 157;
    /** The far floor's pocket between the swarm he leapt over and the third bat: his right edge there. */
    static final float POCKET = 470;
    /** How high (the top of its box, map y) a swarm's or a bat's box must be for him to walk under it, and px either covers in a frame. */
    static final float SWARM_HIGH = 255, BAT_HIGH = 258, SWARM_PACE = MosquitoSwarm.SPEED / 60f, BAT_PACE = 50f / 60f;
    /** Where the far floor begins, and how near to it a jump off the platform no longer comes down on the platform: it is a leap over to the floor. */
    private static final float FAR_FLOOR = 384, LEAP_WITHIN = 64;
    /** The timed actions, the indices of {@code shifts}. */
    static final int BOARD = 0, FIRST_JUMP = 1, SECOND_JUMP = 2, THIRD_BAT = 3, GUARD = 4, ACTIONS = 5;
    /**
     * The learned numbers, room x. Boarding: the platform's left edge at which he goes for it while it comes ({@code BOARD_AT}) or
     * while it leaves ({@code HOP_AT}), walking on if its edge is at most {@code WALK_ON_AT} and hopping otherwise. Then the platform's
     * centre at which he jumps from it and at which he leaps (the rider without jumps steps off at {@code STEP_OFF_AT}), and his gap to
     * the guard when he jumps it.
     */
    static final float BOARD_AT = 190, HOP_AT = 186, WALK_ON_AT = 164, FIRST_JUMP_AT = 284, SECOND_JUMP_AT = 332, STEP_OFF_AT = 356, GUARD_GAP = 40;

    private enum Stage { WAIT, BOARDING, RIDE, OFF }

    private final int[] shifts;
    private final float[] jumpAt;
    private final float roomX;
    private final Escalator plank;
    private final RedMob guard;
    private final Flyer lipSwarm;
    private final Flyer thirdBat;
    private Stage stage = Stage.WAIT;
    private int delay, jumps, airFrames = -1, frame, boardedAt = -1, atLipAt = -1;
    private boolean released, leaping, jumpedGuard, passedBat;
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
        lipSwarm = Flyer.of(level, MosquitoSwarm.class, LIP_SWARM_X);
        thirdBat = Flyer.of(level, Bat.class, THIRD_BAT_X);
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
            case WAIT -> {   // run up to the swarm; go once it is high and the platform is there or in reach
                if (right < STAND) { held.add(Input.Keys.D); return; }
                if (atLipAt < 0) atLipAt = frame;
                boolean coming = plankVelocity < 0;
                boolean high = lipSwarm.y() <= SWARM_HIGH - shift(BOARD) * SWARM_PACE;
                if (high && (coming ? plankLeft <= BOARD_AT : plankLeft <= HOP_AT)) {
                    stage = Stage.BOARDING;
                    held.add(Input.Keys.D);
                }
            }
            case BOARDING -> {
                if (ground && level.player.currentEscalator() == plank && boardedAt < 0) boardedAt = frame;
                if (centre >= plankCentre) stage = Stage.RIDE;
                else held.add(Input.Keys.D);
                if (boardedAt < 0 && ground && right >= LIP && plankVelocity > 0 && plankLeft > WALK_ON_AT) jump(held, pressed);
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
                if (!passedBat && ground && right >= POCKET) {   // the third bat: he goes as it rises past him
                    passedBat = thirdBat.defeated() || thirdBat.rising() && thirdBat.y() <= BAT_HIGH - shift(THIRD_BAT) * BAT_PACE;
                    if (!passedBat) return;
                }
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
