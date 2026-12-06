package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;

import java.util.Set;

/**
 * The mastered route of {@code forest-fork} (#856), with the ordinary controls, one frame at a time, no ammunition and no stone
 * carried: jump the first thorn root, jump the second (a take-off that also lands clear of the snail's line), jump the snail's gob
 * as soon as it rears, rush the spider with the sword once it commits (D170: pressed 30 px short, the blade is out 0.2 s later),
 * and walk on under the falling stone and past the flying beetle to the exit. It never climbs to the decoy's ledge. World Y grows
 * downward; the take-offs are measured from the room's left edge.
 */
final class ForestForkRoute {
    /** Hero frame x (from the room's left edge) of the take-offs over the first and the second thorn root (a window of 190 to 240 and of 476 to 536). */
    static final float ROOT1_JUMP = 200, ROOT2_JUMP = 500;
    /** The gap (body edge to body edge) at which the committed spider is struck: 26 to 45 px win (see {@code Forest1SpiderTest}). */
    static final float SWORD_GAP = 30;

    private final float roomX;
    private final Snail snail;
    private final Spider spider;
    private boolean root1, root2, gob, swung;

    ForestForkRoute(Level level) {
        roomX = level.currentRoomBounds().x;
        Snail s = null;
        Spider p = null;
        for (var o : level.objects) {
            if (o instanceof Snail found) s = found;
            if (o instanceof Spider found) p = found;
        }
        snail = s;
        spider = p;
    }

    /** Adds this frame's keys to {@code held} and {@code pressed}; the caller clears both every frame. */
    void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        float x = level.player.position.x - roomX;
        boolean ground = level.player.isOnGround();
        held.add(Input.Keys.D);
        if (ground && !root1 && x >= ROOT1_JUMP) { jump(held, pressed); root1 = true; }
        else if (ground && root1 && !root2 && x >= ROOT2_JUMP) { jump(held, pressed); root2 = true; }
        else if (ground && root2 && !gob && snail != null && !snail.isDefeated() && snail.getState() == Snail.State.WINDUP) { jump(held, pressed); gob = true; }
        if (!swung && spider != null && !spider.isDefeated() && spider.isCommitted() && withinGap(level)) { pressed.add(Input.Keys.K); swung = true; }
    }

    private static void jump(Set<Integer> held, Set<Integer> pressed) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }

    private boolean withinGap(Level level) {
        Rectangle e = spider.hitboxBounds(), me = level.player.hitboxBounds();
        return e.x >= me.x && e.x - (me.x + me.width) < SWORD_GAP;
    }
}
