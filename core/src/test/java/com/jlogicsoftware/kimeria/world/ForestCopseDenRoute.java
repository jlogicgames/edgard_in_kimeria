package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The learned escape of {@code forest-copse-den} (#855, D205; two screens since #960), with the ordinary controls: on each screen pick up
 * the first stone and throw it at the first crawling beetle from afar, jump the first thorn root, pick up the second stone and throw it at
 * the second beetle, jump the last two roots; then the same on the second screen, and walk into the portal. World Y grows downward; x are map x.
 */
final class ForestCopseDenRoute {
    static final float ROOM_X = 8736;
    /** Take-offs over the six roots, as room-relative frame x: the first screen's root (at 160) and its pair (at 488 and 544), the second screen's three 640 px on. */
    static final float[] JUMPS = {73, 401, 524, 713, 1041, 1164};
    private final List<Beetle> beetles = new ArrayList<>();
    private final List<Object> used = new ArrayList<>();
    final float[] throwFrom;
    float[] jumps = JUMPS.clone();
    private int nextRoot, thrown, grabFrames;

    ForestCopseDenRoute(Level level, float throw1, float throw2) {
        throwFrom = new float[]{throw1, throw2, 60, 60};
        for (var o : level.objects) if (o instanceof Beetle b) beetles.add(b);
        beetles.sort((a, b) -> Float.compare(a.position.x, b.position.x));
    }

    int thrownCount() { return thrown; }

    String debug(Level level) { Beetle b = target(level); return "thrown=" + thrown + " gap=" + (b == null ? "-" : "" + (int) (b.position.x - front(level))); }

    /** The nearest live beetle ahead of the hero. */
    private Beetle target(Level level) {
        Beetle best = null;
        for (Beetle b : beetles) if (!b.isDefeated() && b.position.x > front(level) - 8 && (best == null || b.position.x < best.position.x)) best = b;
        return best;
    }

    private static float front(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width; }

    /** Adds this frame's keys to {@code held} (and {@code pressed}); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        boolean ground = level.player.isOnGround();
        float x = level.player.position.x - ROOM_X;
        boolean carrying = level.player.carriedObject() != null;
        // pick up a stone when one is within reach and none is carried
        Object stone = level.player.selectedCarryable();
        if (!carrying && stone != null && ground && !used.contains(stone)) {
            grabFrames++;
            if (grabFrames == 1) { held.add(Input.Keys.W); pressed.add(Input.Keys.W); used.add(stone); }
            return;
        }
        grabFrames = 0;
        if (carrying) {
            Beetle b = target(level);
            if (b != null && b.position.x - front(level) <= throwFrom[Math.min(thrown, throwFrom.length - 1)]) { held.add(Input.Keys.L); pressed.add(Input.Keys.L); thrown++; return; }
        }
        held.add(Input.Keys.D);
        if (nextRoot < jumps.length && x >= jumps[nextRoot] && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); nextRoot++; }
    }
}
