package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.Watch;

/**
 * How a scripted hero passes under a swarm that rises and sinks (#1105): he walks up to it, sees which way it goes, stands until the way under it
 * stays open for as long as he needs, and goes. World Y grows downward: its highest place is the smaller y.
 */
final class UnderSwarm {
    /** How far a body under it keeps from its box, how long he looks ahead (the way under it takes 0.45 s, and he may set off late), how far from it he stands. */
    private static final float CLEAR = 4, LOOK = .7f, LOOK_STEP = .05f, GAP = 8;

    private final MosquitoSwarm swarm;
    private final Watch watch = new Watch();
    private boolean going;

    UnderSwarm(MosquitoSwarm swarm) { this.swarm = swarm; }

    /** Called once a frame, from the first one on. */
    void look() { watch.see(swarm.getY()); }

    boolean behind(Rectangle me) { return me.x > swarm.getX() + MosquitoSwarm.WIDTH + GAP; }

    /** True while he stands before it: the way under it is not open, or {@code ready} says that something else asks him to stand. */
    boolean stands(Rectangle me, boolean ready) {
        if (going || me.x + me.width < swarm.getX() - MosquitoSwarm.SCATTER_REACH - GAP || behind(me)) return false;
        boolean open = watch.way() != 0 && ready;
        for (float t = 0; open && t <= LOOK; t += LOOK_STEP)
            open = watch.in(t, MosquitoSwarm.SPEED, swarm.rangeNeg(), swarm.rangePos()) + MosquitoSwarm.HEIGHT <= me.y - CLEAR;
        going = open;
        return !open;
    }
}
