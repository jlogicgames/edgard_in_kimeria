package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;

/**
 * The mastered answer to a low swarm of #1105 (D303), for the routes that are driven key by key: walking on, he stops with his right edge
 * {@link #WAIT} px short of its way, waits until it flies back at him, and jumps it head on when it is {@link #NEAR} to {@link #FAR} px from his
 * body. One per swarm and per run; it keeps the swarm's last x to see which way it flies.
 */
final class LowSwarmAnswer {
    static final float WAIT = 22, NEAR = 34, FAR = 64;
    enum Act { WALK, WAIT, JUMP }

    private final MosquitoSwarm swarm;
    private final Rectangle me = new Rectangle();
    private float before = Float.NaN;
    private boolean done;

    LowSwarmAnswer(MosquitoSwarm swarm) { this.swarm = swarm; }

    /** The swarm of the level whose way begins at {@code lo} (world x). */
    static MosquitoSwarm at(Level level, float lo) {
        for (var o : level.objects) if (o instanceof MosquitoSwarm s && s.rangeNeg() == lo) return s;
        throw new AssertionError("no swarm from " + lo);
    }

    /** What he does this frame: walk on, stand, or jump (and walk on). */
    Act act(Level level) {
        boolean coming = swarm.getX() < before;
        before = swarm.getX();
        if (done || !level.player.isOnGround()) return Act.WALK;
        level.player.hitboxBoundsInto(me);
        float right = me.x + me.width;
        if (right < swarm.rangeNeg() - WAIT) return Act.WALK;
        float gap = swarm.getX() - right;
        if (coming && gap >= NEAR && gap <= FAR) { done = true; return Act.JUMP; }
        return Act.WAIT;
    }
}
