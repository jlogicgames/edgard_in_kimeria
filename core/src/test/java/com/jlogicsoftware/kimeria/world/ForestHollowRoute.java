package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.util.Set;

/**
 * The mastered route of {@code forest-hollow} (#645, D151) with the ordinary controls, one frame at a time, with no ammunition and
 * the stone left where it lies: wait short of the low swarm's line until it comes towards the hero, jump it head on, walk on, jump
 * the thorn root, wait short of the second root (#947) until the rising swarm behind it hangs low, and jump root and swarm together, then climb the two steps to
 * the exit, jumping the thorn tuft on the first if he has landed short of it. On a pass where the swarms are gone it jumps the two roots. Shared by {@code ForestHollowTest} and {@code RoomReplayTest} (D19 time). World Y grows
 * downward.
 */
final class ForestHollowRoute {
    /** The left edge of the room (#977): every x below is it plus the distance inside the room. */
    private static final float ROOM = RoomEdge.x("forest-2", "forest-hollow");
    /** Hero frame x of the take-off over the thorn root (the body's left edge is 18 px right of it). */
    static final float ROOT_JUMP = ROOM + 358f;
    /**
     * Where the hero waits for the low swarm (his body's right edge, short of its line from x 17152), and where the swarm's left
     * edge is, coming towards him, when he jumps.
     */
    static final float LOW_WAIT = ROOM + 170f, TAKE_OFF_FROM = ROOM + 204f, TAKE_OFF_TO = ROOM + 234f;
    /** Hero frame x of the take-off over the second root (x 17580) and the swarm behind it (x 17616 to 17638): the middle of the jump lies over both. */
    static final float KNOT_JUMP = ROOM + 566f;
    /** The first of the two roots before the first swarm, and of the two before the rising one. */
    static final float ROOTS = ROOM + 416f, KNOT_ROOTS = ROOM + 604f;
    /** The left edges of the two steps after them (#974, D271), 16 px and 32 px high, and of the thorn tuft on step A (the review of #974): he jumps
     * each from its foot. Step A is 176 px wide, wider than a jump carries from its foot, so no jump from the floor reaches step B. */
    static final float STEP_A = ROOM + 1088f, TUFT = ROOM + 1168f, STEP_B = ROOM + 1264f, ON_A = 288f;
    /** The swarm's top from which he jumps it: sinking past the first (it turns at 276), or barely risen past the second. */
    static final float LOW_SINKING = 250f, LOW_RISING = 274f;

    /** The lines of the two low swarms between the rising swarm and the steps (#1105, D303): he answers each head on ({@link LowSwarmAnswer}). */
    static final float MID_A = ROOM + 752f, MID_B = ROOM + 928f;

    private final MosquitoSwarm low, high;
    private final LowSwarmAnswer[] mids;
    private boolean lowJumped, rootJumped, knotJumped, stepAJumped, tuftJumped, stepBJumped;
    private float lowBefore = Float.NaN, highBefore = Float.NaN;

    ForestHollowRoute(Level level) { this(level, Float.NaN); }

    /** The same route, which does not jump the thorn group whose first object stands at {@code skip} (map x; #1105, D303): {@link #ROOTS}, {@link #KNOT_ROOTS} or {@link #TUFT}; with {@link #MID_A} or {@link #MID_B} it walks on through that low swarm. */
    ForestHollowRoute(Level level, float skip) {
        rootJumped = skip == ROOTS;
        knotJumped = skip == KNOT_ROOTS;
        tuftJumped = skip == TUFT;
        MosquitoSwarm first = null, second = null;
        for (var o : level.objects) if (o instanceof MosquitoSwarm s) {
            if (s.isVertical) second = s;
            else if (s.rangeNeg() < MID_A) first = s;
        }
        low = first;
        high = second;
        mids = new LowSwarmAnswer[]{skip == MID_A ? null : new LowSwarmAnswer(LowSwarmAnswer.at(level, MID_A)),
            skip == MID_B ? null : new LowSwarmAnswer(LowSwarmAnswer.at(level, MID_B))};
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
        if (knotJumped) for (LowSwarmAnswer a : mids) if (a != null) {
            LowSwarmAnswer.Act act = a.act(level);
            if (act == LowSwarmAnswer.Act.WAIT) return;
            if (act == LowSwarmAnswer.Act.JUMP) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); held.add(Input.Keys.D); return; }
        }
        held.add(Input.Keys.D);   // he holds right all the way: no jump reaches step B from the floor, and B stands against the wall
        boolean onA = ground && Math.abs(b.y + b.height - ON_A) < 1f && front > STEP_A;
        if (onA) stepAJumped = true;
        if (onA && front > TUFT + 32) tuftJumped = true;   // a jump on to step A that came down past the tuft has cleared it
        if (knotJumped && ground && !stepAJumped && front >= STEP_A - 72) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); stepAJumped = true; }
        else if (onA && !tuftJumped && front >= TUFT - 30) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); tuftJumped = true; }
        else if (onA && tuftJumped && !stepBJumped && front >= STEP_B - 1) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); stepBJumped = true; }
        if (!rootJumped && x >= ROOT_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootJumped = true; }
    }
}
