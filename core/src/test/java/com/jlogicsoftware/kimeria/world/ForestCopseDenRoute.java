package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The learned escape of {@code forest-copse-den} (#855, D205), with the ordinary controls: pick up the first stone beside the start
 * and throw it at the first crawling beetle from afar, jump the first thorn root, pick up the second stone and throw it at the second
 * beetle, jump the last two roots and walk into the portal. World Y grows downward; x are map x.
 */
final class ForestCopseDenRoute {
    static final float ROOM_X = 8736;
    /** Take-offs over the roots, as room-relative frame x: the first root (at 160) and the pair (at 488 and 544). */
    static final float ROOT1_JUMP = 73, ROOT2_JUMP = 401, ROOT3_JUMP = 524;
    private final List<Beetle> beetles = new ArrayList<>();
    final float throw1, throw2;
    private boolean root1, root2, root3, threw1, threw2, grabbing;
    private int grabFrames;

    ForestCopseDenRoute(Level level, float throw1, float throw2) {
        this.throw1 = throw1;
        this.throw2 = throw2;
        for (var o : level.objects) if (o instanceof Beetle b) beetles.add(b);
        beetles.sort((a, b) -> Float.compare(a.position.x, b.position.x));
    }

    private static float front(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width; }

    /** Adds this frame's keys to {@code held} (and {@code pressed}); the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        boolean ground = level.player.isOnGround();
        float x = level.player.position.x - ROOM_X;
        boolean carrying = level.player.carriedObject() != null;
        Beetle b1 = beetles.get(0), b2 = beetles.get(1);
        // pick up a stone when one is within reach and none is carried (the first by the start, the second under the platform gap)
        if (!carrying && level.player.selectedCarryable() != null && ground && (!threw1 || (threw1 && !threw2 && x >= 290))) {
            grabFrames++;
            if (grabFrames == 1) { held.add(Input.Keys.W); pressed.add(Input.Keys.W); }
            return;
        }
        grabFrames = 0;
        if (carrying && !threw1 && !b1.isDefeated() && b1.position.x - front(level) <= throw1) { held.add(Input.Keys.L); pressed.add(Input.Keys.L); threw1 = true; return; }
        if (carrying && threw1 && !threw2 && !b2.isDefeated() && b2.position.x - front(level) <= throw2) { held.add(Input.Keys.L); pressed.add(Input.Keys.L); threw2 = true; return; }
        held.add(Input.Keys.D);
        if (!root1 && x >= ROOT1_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); root1 = true; }
        if (!root2 && x >= ROOT2_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); root2 = true; }
        if (root2 && !root3 && x >= ROOT3_JUMP && ground) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); root3 = true; }
    }
}
