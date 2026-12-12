package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;

import java.util.Set;

/**
 * The mastered route of {@code forest-hollow} (#645, D151) with the ordinary controls, one frame at a time, with no ammunition and
 * the stone left where it lies: wait short of the low swarm's line until it comes towards the hero, jump it head on, walk on, jump
 * the thorn root, wait short of the second root (#947) until the rising swarm behind it hangs low, and jump root and swarm together, then climb the two steps to
 * the exit. On a pass where the swarms are gone it jumps the two roots. Shared by {@code ForestHollowTest} and {@code RoomReplayTest} (D19 time). World Y grows
 * downward.
 */
final class ForestHollowRoute {
    /** Hero frame x of the take-off over the thorn root (the body's left edge is 18 px right of it). */
    static final float ROOT_JUMP = 17318f;
    /**
     * Where the hero waits for the low swarm (his body's right edge, short of its line from x 17152), and where the swarm's left
     * edge is, coming towards him, when he jumps.
     */
    static final float LOW_WAIT = 17130f, TAKE_OFF_FROM = 17164f, TAKE_OFF_TO = 17194f;
    /** Hero frame x of the take-off over the second root (x 17580) and the swarm behind it (x 17616 to 17638): the middle of the jump lies over both. */
    static final float KNOT_JUMP = 17526f;
    /** The left edges of the two steps after them (#974, D271), 16 px and 32 px high: he jumps each from its foot. */
    static final float STEP_A = 17712f, STEP_B = 17760f;
    /** The swarm's top from which he jumps it: sinking past the first (it turns at 276), or barely risen past the second. */
    static final float LOW_SINKING = 250f, LOW_RISING = 274f;

    private final MosquitoSwarm low, high;
    private boolean lowJumped, rootJumped, knotJumped, stepAJumped, stepBJumped;
    private float lowBefore = Float.NaN, highBefore = Float.NaN;

    ForestHollowRoute(Level level) {
        MosquitoSwarm first = null, second = null;
        for (var o : level.objects) if (o instanceof MosquitoSwarm s) {
            if (s.isVertical) second = s;
            else first = s;
        }
        low = first;
        high = second;
    }

    private static boolean alive(MosquitoSwarm s) { return s != null && !s.isRemoved() && !s.isDefeated(); }

    /** Adds this frame's keys to {@code held} (and {@code pressed} for a jump); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle b = level.player.hitboxBounds();
        float front = b.x + b.width, x = level.player.position.x;
        boolean ground = level.player.isOnGround();
        boolean coming = alive(low) && low.position.x < lowBefore;
        boolean sinking = alive(high) && high.position.y > highBefore;
        if (alive(low)) lowBefore = low.position.x;
        if (alive(high)) highBefore = high.position.y;
        if (alive(low) && !lowJumped && front >= LOW_WAIT) {
            if (!(ground && coming && low.position.x >= TAKE_OFF_FROM && low.position.x <= TAKE_OFF_TO)) return; // wait for it to come
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); lowJumped = true;
        }
        if (!knotJumped && x >= KNOT_JUMP && ground) {
            if (alive(high) && high.position.y < (sinking ? LOW_SINKING : LOW_RISING)) return; // wait until it is low: the jump goes over root and swarm
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); knotJumped = true;
        }
        boolean landsOnA = stepAJumped && !stepBJumped && !ground && front >= STEP_A + 26, landsOnB = stepBJumped && !ground && front >= STEP_B + 26 && front < STEP_B + 48;
        if (!landsOnA && !landsOnB) held.add(Input.Keys.D);   // he lets go of the key in the air so that each jump comes down on its own step
        if (knotJumped && ground && !stepAJumped && front >= STEP_A - 6) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); stepAJumped = true; }
        else if (stepAJumped && ground && !stepBJumped && front >= STEP_B - 1) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); stepBJumped = true; }
        if (!rootJumped && x >= ROOT_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootJumped = true; }
    }
}
