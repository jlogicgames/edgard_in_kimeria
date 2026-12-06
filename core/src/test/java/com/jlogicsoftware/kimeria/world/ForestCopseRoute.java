package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The mastered route of {@code forest-copse} (#855, D205) with the ordinary controls, one frame at a time, with no ammunition and
 * never entering the decoy: jump the first thorn root, walk into the nook under the one-way platform (the flying beetle above it
 * cannot dive through), wait there until the burl's calm has time to cross and cross while the beetle's dive points at where he
 * stood, wait short of the rising swarm until it is high and walk under it, jump the second thorn root, wait short of the second
 * burl's calm and cross it, and walk to the exit. Shared by {@code ForestCopseTest} and {@code RoomReplayTest} (D19 time). World Y
 * grows downward; every x is a map x.
 */
final class ForestCopseRoute {
    /** The hero's frame x at the take-off over each thorn root (the roots stand at 6990 and 8200, 87 px short of their zones' fronts). */
    static final float ROOT_A_JUMP = 6903f, ROOT_B_JUMP = 8113f;
    /** The nook under the one-way platform (x 7200-7264): where the body's right edge stops to wait for the first burl. */
    static final float NOOK_WAIT = 7248f;
    /** The open-ground waiting place of a hero who does not use the nook: 98 px short of it, inside the flying beetle's hearing and its dive's reach. */
    static final float OPEN_WAIT = 7120f;
    /** A burl is crossed from its calm's first part: the cycle time at or under which he goes (the warning starts at 2.1 s). */
    static final float CROSS_BY = 1.3f;
    /** Where he waits short of the swarm (its column's left edge is about 7880) and the swarm's top at or above which he walks under it. */
    static final float SWARM_WAIT = 7860f, SWARM_HIGH_ENOUGH = 256f;
    /** The second burl: the body's right edge waits here, 28 px short of its column. */
    static final float BURL_B_WAIT = 8512f;

    private final List<EmberFissure> burls = new ArrayList<>();
    private MosquitoSwarm swarm;
    private boolean rootA, rootB, passingSwarm, crossedA, crossedB;
    private float swarmBefore = Float.NaN;
    private final float nookWait;

    ForestCopseRoute(Level level) { this(level, true); }

    /** {@code sheltered}: wait for the first burl under the one-way platform (the mastered way), else on open ground short of it. */
    ForestCopseRoute(Level level, boolean sheltered) {
        nookWait = sheltered ? NOOK_WAIT : OPEN_WAIT;
        for (var o : level.objects) {
            if (o instanceof EmberFissure f) burls.add(f);
            if (o instanceof MosquitoSwarm s) swarm = s;
        }
        burls.sort((a, b) -> Float.compare(((com.jlogicsoftware.kimeria.entity.Entity) a).position.x, ((com.jlogicsoftware.kimeria.entity.Entity) b).position.x));
    }

    private static boolean alive(MosquitoSwarm s) { return s != null && !s.isRemoved() && !s.isDefeated(); }

    private boolean calmEnough(EmberFissure burl) {
        return burl.currentPhase() == EmberFissure.Phase.CALM && burl.cycleTime() <= CROSS_BY;
    }

    /** Adds this frame's keys to {@code held} (and {@code pressed} for a jump); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        Rectangle b = level.player.hitboxBounds();
        float front = b.x + b.width, x = level.player.position.x;
        boolean ground = level.player.isOnGround();
        boolean rising = alive(swarm) && swarm.position.y < swarmBefore;
        if (alive(swarm)) swarmBefore = swarm.position.y;
        if (!crossedA && front >= nookWait && ground) {
            if (!calmEnough(burls.get(0))) return; // wait under the platform
            crossedA = true;
        }
        if (alive(swarm) && !passingSwarm && front >= SWARM_WAIT) {
            if (!(rising && swarm.position.y <= SWARM_HIGH_ENOUGH)) return; // wait until it is high and still going up
            passingSwarm = true;
        }
        if (!crossedB && front >= BURL_B_WAIT && ground) {
            if (!calmEnough(burls.get(1))) return;
            crossedB = true;
        }
        held.add(Input.Keys.D);
        if (!rootA && x >= ROOT_A_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootA = true; }
        if (!rootB && x >= ROOT_B_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); rootB = true; }
    }
}
